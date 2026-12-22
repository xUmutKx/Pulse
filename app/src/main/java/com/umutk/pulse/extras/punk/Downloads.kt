// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/** A site's file can only be had through its page (a check made for people): the page is opened in the store's browser instead. */
class BrowserNeeded(val url: String, msg: String) : Exception(msg)

enum class DlState { QUEUED, DOWNLOADING, PAUSED, VERIFYING, INSTALLING, DONE, FAILED }

/** Tek bir indirme işinin anlık durumu (Compose bu nesneyi izler; her değişimde yeni kopya yazılır). */
data class DlTask(
    val pkg: String,
    val name: String,
    val icon: String? = null,
    val source: String = "FDROID",
    val state: DlState = DlState.QUEUED,
    val bytes: Long = 0,
    val total: Long = 0,
    val speed: Long = 0,
    val error: String? = null,
    val attempt: Int = 0,
    val created: Long = System.currentTimeMillis(),
    /** The size of the APKs once unpacked (when the download is compressed it is smaller than this). */
    val unpacked: Long = 0,
) {
    val progress: Float get() = if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
    val active: Boolean get() = state == DlState.QUEUED || state == DlState.DOWNLOADING || state == DlState.VERIFYING || state == DlState.INSTALLING
    /** Kalan süre (sn); hız bilinmiyorsa -1 */
    val eta: Long get() = if (speed > 0 && total > bytes) (total - bytes) / speed else -1
}

/** İndirilecek tek dosya (F-Droid'de 1, Play'de base + split'ler). */
/** One file to fetch: [size] and [sha256] are those of the APK itself; [gzUrl] / [gzSize] a gzip-compressed copy to fetch instead (Play's own, much smaller). */
class DlFile(val url: String, val name: String, val size: Long, val sha256: String, val gzUrl: String = "", val gzSize: Long = 0) {
    val packed get() = gzUrl.isNotBlank() && gzSize > 0
    /** What comes over the network. */
    val netSize get() = if (packed) gzSize else size
}

/**
 * Uzun ömürlü indirme kuyruğu:
 * - aynı anda en fazla 2 uygulama, diğerleri sırada bekler
 * - `.part` dosyası + HTTP Range ile kaldığı yerden devam (duraklat / ağ kopması / uygulama kapanması)
 * - ağ hatasında üstel bekleme ile 4 kez yeniden deneme
 * - boş alan denetimi, boyut + SHA-256 doğrulaması
 * - kurulum sonucu (başarılı / hata) PackageInstaller'dan geri okunur
 * - yarım kalan işler kalıcı; sonraki açılışta "Duraklatıldı" olarak geri gelir
 */
class DownloadQueue(private val s: Store) {
    val tasks = mutableStateMapOf<String, DlTask>()
    private val jobs = mutableMapOf<String, Job>()
    private val cancelled = mutableSetOf<String>()
    /** Apps asked for as a file in Downloads (not installed). */
    private val saveOnly = mutableSetOf<String>()
    fun wasSave(pkg: String) = synchronized(saveOnly) { pkg in saveOnly }
    // how many download at once comes from the settings (1..5); a change takes effect for the next downloads
    private var semN = 0
    private var semV = Semaphore(2)
    private val sem: Semaphore get() { val n = DlLimit.parallel(ctx); if (n != semN) { semN = n; semV = Semaphore(n) }; return semV }
    private val ctx: Context get() = s.getApplication()
    private val prefs get() = ctx.getSharedPreferences("punk", Context.MODE_PRIVATE)

    init { instance = this }

    operator fun get(pkg: String) = tasks[pkg]
    val activeCount: Int get() = tasks.values.count { it.active }

    private fun put(t: DlTask) {
        tasks[t.pkg] = t
        if (t.active) s.busy[t.pkg] = if (t.state == DlState.INSTALLING || t.state == DlState.VERIFYING) -1f else t.progress else s.busy.remove(t.pkg)
    }
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    /** [tasks] and the store's busy map are Compose state read by the UI: they are only changed on the UI thread. Progress comes from two
     *  downloads' IO threads at once, and writing the maps from there crashed the store during queued updates (issue #6). */
    private fun upd(pkg: String, f: (DlTask) -> DlTask) {
        val go = { if (!synchronized(cancelled) { pkg in cancelled }) tasks[pkg]?.let { put(f(it)) } }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) go() else main.post { runCatching { go() } }
    }

    /** Kuyruğa al (zaten sürüyorsa bir şey yapmaz; duraklatılmış / hatalıysa devam ettirir). */
    fun enqueue(a: AppItem, save: Boolean = false) {
        val cur = tasks[a.pkg]
        if (cur != null && cur.active) return
        synchronized(saveOnly) { if (save) saveOnly.add(a.pkg) else saveOnly.remove(a.pkg) }
        synchronized(cancelled) { cancelled.remove(a.pkg) }
        put(DlTask(a.pkg, a.name, a.icon, a.source, DlState.QUEUED, cur?.bytes ?: 0, cur?.total ?: a.apkSize))
        // the very item is kept (its source, version and address), so a pause or a restart resumes that file and not another source's
        runCatching { prefs.edit().putString("dli_" + a.pkg, json.encodeToString(AppItem.serializer(), a.copy(description = "", screenshots = emptyList()))).apply() }
        persist()
        runCatching { DownloadService.start(ctx) }
        s.viewModelScope.launch { DownloadService.loadIcon(ctx, a) }
        jobs[a.pkg] = s.viewModelScope.launch {
            try {
                // the download holds one of the two places; the install (which can wait for the person's confirmation) does not, so the queue goes on
                val ready = sem.withPermit { run(a) }
                if (ready != null) install(a, ready.first, ready.second)
            } catch (e: CancellationException) {
                // duraklatma / iptal: durum pause()/cancel() içinde ayarlandı
            } catch (e: BrowserNeeded) {
                // the site wants a person (a check, Cloudflare): its page opens in the store's browser, and the APK it gives goes into this queue
                tasks.remove(a.pkg); s.busy.remove(a.pkg); DownloadService.clear(ctx, a.pkg)
                withContext(Dispatchers.Main) { Browser.open(e.url) }
                s.report(e.message ?: e.url)
            } catch (e: Throwable) {
                if (synchronized(cancelled) { cancelled.remove(a.pkg) }) return@launch
                val msg = friendly(e)
                upd(a.pkg) { it.copy(state = DlState.FAILED, error = msg, speed = 0) }
                s.report("${a.name}: $msg")
                DownloadService.done(ctx, a.pkg, a.name, msg)
            } finally {
                jobs.remove(a.pkg); persist()
                if (activeCount == 0) DownloadService.stop(ctx)
            }
        }
    }

    fun pause(pkg: String) {
        val t = tasks[pkg] ?: return
        if (t.state != DlState.DOWNLOADING && t.state != DlState.QUEUED) return
        put(t.copy(state = DlState.PAUSED, speed = 0)); jobs[pkg]?.cancel(); persist()
        DownloadService.clear(ctx, pkg)
    }

    /** The item that was queued (kept on disk), else what the store knows under that name. */
    private fun saved(pkg: String): AppItem? = runCatching { prefs.getString("dli_$pkg", null)?.let { json.decodeFromString(AppItem.serializer(), it) } }.getOrNull()
    fun resume(pkg: String) { (saved(pkg) ?: s.resolve(pkg))?.let { enqueue(it) } ?: tasks.remove(pkg) }

    /** İptal: işi durdurur, yarım dosyaları siler, listeden kaldırır. */
    fun cancel(pkg: String) {
        synchronized(cancelled) { cancelled.add(pkg) }
        runCatching { jobs[pkg]?.cancel(); tasks.remove(pkg); s.busy.remove(pkg); persist(); prefs.edit().remove("dli_$pkg").apply() }
        InstallBus.forget(pkg)
        // dosya silme + bildirim temizliği ana iş parçacığını tutmasın, hata verirse uygulamayı düşürmesin
        s.viewModelScope.launch(Dispatchers.IO) {
            delay(300) // indirme iş parçacığı bağlantıyı bıraksın
            runCatching { File(ctx.cacheDir, "apk/$pkg").deleteRecursively() }
            synchronized(cancelled) { cancelled.remove(pkg) }
        }
        runCatching { DownloadService.clear(ctx, pkg) }
        if (activeCount == 0) DownloadService.stop(ctx)
    }

    fun pauseAll() = tasks.keys.toList().forEach { pause(it) }
    fun resumeAll() = tasks.values.filter { it.state == DlState.PAUSED || it.state == DlState.FAILED }.forEach { resume(it.pkg) }
    fun clearFinished() = tasks.values.filter { it.state == DlState.DONE || it.state == DlState.FAILED }.forEach { tasks.remove(it.pkg) }

    // ---------------- iş akışı ----------------
    /** Fetches and checks the files of [a]; null when there is nothing left to install (saved to Downloads). */
    private suspend fun run(a: AppItem): Pair<List<File>, File>? {
        upd(a.pkg) { it.copy(state = DlState.DOWNLOADING, error = null) }
        DownloadService.progress(ctx, a.pkg, a.name, 0)
        val files = withContext(Dispatchers.IO) { resolveFiles(a) }
        val total = files.sumOf { it.netSize }.takeIf { it > 0 } ?: a.apkSize
        val dir = File(ctx.cacheDir, "apk/${a.pkg}/${dirKey(a)}").apply { mkdirs() }
        // eski sürümlerin yarım dosyaları
        dir.parentFile?.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        val have = files.withIndex().sumOf { (i, f) -> fileFor(dir, i, f).let { if (it.exists()) f.netSize else File(it.path + (if (f.packed) ".gz.part" else ".part")).length() } }
        check(dir.usableSpace > (total - have) * 2 + 20_000_000L) { t("Yeterli boş alan yok (${sizeText(total * 2)} gerekiyor)", "Not enough free space (${sizeText(total * 2)} needed)") }
        upd(a.pkg) { it.copy(total = total, bytes = have, unpacked = files.sumOf { it.size }) }

        // hız ölçümü (üstel ortalama) + bildirimi seyrek güncelle
        var lastT = System.currentTimeMillis(); var lastB = have; var speed = 0.0; var lastUi = 0L
        var doneBefore = 0L
        val out = files.mapIndexed { i, f ->
            val dest = fileFor(dir, i, f)
            // Play's compressed copy is fetched and unpacked here; when it cannot be (not gzip, broken), the plain file is fetched
            val gz = File(dest.path + ".gz")
            val packedOk = f.packed && !dest.exists() && runCatching {
                fetch(f.gzUrl, gz, f.gzSize, onRetry = { n -> upd(a.pkg) { it.copy(attempt = n) } }) { b ->
                    val now = System.currentTimeMillis(); val cur = doneBefore + b
                    if (now - lastT >= 500) { val inst = (cur - lastB) * 1000.0 / (now - lastT); speed = if (speed == 0.0) inst else speed * .7 + inst * .3; lastT = now; lastB = cur }
                    if (now - lastUi >= 300 || cur >= total) {
                        lastUi = now
                        upd(a.pkg) { it.copy(bytes = cur, speed = speed.toLong(), attempt = 0) }
                        DownloadService.progress(ctx, a.pkg, a.name, (cur * 100 / total.coerceAtLeast(1)).toInt(), speed.toLong(), tasks[a.pkg]?.eta ?: -1)
                    }
                }
                withContext(Dispatchers.IO) { unpack(gz, dest) }
            }.getOrDefault(false)
            gz.delete()
            if (packedOk) { doneBefore += f.gzSize; return@mapIndexed dest }
            if (f.packed && !dest.exists()) dest.delete()
            fetch(f.url, dest, f.size, onRetry = { n -> upd(a.pkg) { it.copy(attempt = n) } }) { b ->
                val now = System.currentTimeMillis(); val cur = doneBefore + b
                if (now - lastT >= 500) { val inst = (cur - lastB) * 1000.0 / (now - lastT); speed = if (speed == 0.0) inst else speed * .7 + inst * .3; lastT = now; lastB = cur }
                if (now - lastUi >= 300 || cur >= total) {
                    lastUi = now
                    upd(a.pkg) { it.copy(bytes = cur, speed = speed.toLong(), attempt = 0) }
                    DownloadService.progress(ctx, a.pkg, a.name, (cur * 100 / total.coerceAtLeast(1)).toInt(), speed.toLong(), tasks[a.pkg]?.eta ?: -1)
                }
            }
            doneBefore += f.netSize
            dest
        }

        upd(a.pkg) { it.copy(state = DlState.VERIFYING, bytes = total, speed = 0) }
        withContext(Dispatchers.IO) {
            files.zip(out).forEach { (f, file) ->
                if (f.size > 0 && file.length() != f.size) { file.delete(); error(t("Dosya eksik indi, tekrar deneyin", "File is incomplete, try again")) }
                if (!verify(file, f.sha256)) { file.delete(); error(t("Doğrulama başarısız (SHA-256 uyuşmuyor)", "Verification failed (SHA-256 mismatch)")) }
            }
        }

        // an XAPK / APKS / APKM bundle (APKCombo, APKMirror, the mod sites): its APKs are taken out, only those this phone needs
        val apks = withContext(Dispatchers.IO) { if (out.size == 1) Bundles.expand(ctx, out[0], dir) ?: out else out }
        check(abiOk(apks)) { noAbi() }
        // a site that answered with a web page, or a file cut short, made Android say "There was a problem parsing the package":
        // it is caught here, the bad file is removed (the next try fetches it again) and the reason is told
        withContext(Dispatchers.IO) {
            apks.firstOrNull { !apkOk(it) }?.let { bad ->
                dir.deleteRecursively()
                error(t("İndirilen dosya geçerli bir APK değil (${bad.name}); tekrar deneyin", "The downloaded file is not a valid APK (${bad.name}); try again"))
            }
        }
        return finish(a, apks, dir)
    }

    private suspend fun finish(a: AppItem, out: List<File>, dir: File): Pair<List<File>, File>? {
        if (wasSave(a.pkg)) {
            // only the file is wanted: it goes to the Downloads folder (one APK as it is, several as a .apks zip) and nothing is installed
            val where = withContext(Dispatchers.IO) { exportToDownloads(ctx, a, out) }
            withContext(Dispatchers.IO) { dir.parentFile?.deleteRecursively() }
            tasks[a.pkg]?.let { put(it.copy(state = DlState.DONE, speed = 0)) }
            s.report(t("${a.name}: Downloads klasörüne kaydedildi ($where)", "${a.name}: saved to Downloads ($where)"))
            DownloadService.done(ctx, a.pkg, a.name, null)
            delay(4000)
            if (tasks[a.pkg]?.state == DlState.DONE) tasks.remove(a.pkg)
            return null
        }
        return out to dir
    }

    private suspend fun install(a: AppItem, out: List<File>, dir: File) {
        // GitHub sürümlerinde paket adı bilinmez: indirilen APK'dan okunup eşlenir (kurulu durumu için)
        if (isForgePkg(a.pkg)) runCatching { ctx.packageManager.getPackageArchiveInfo(out.first().path, 0)?.packageName }.getOrNull()?.let { s.setGhReal(a.pkg, it) }
        upd(a.pkg) { it.copy(state = DlState.INSTALLING) }
        DownloadService.installing(ctx, a.pkg, a.name)
        val wait = InstallBus.expect(a.pkg)
        withContext(Dispatchers.IO) { Installer.installMany(ctx, out, a.pkg) }
        val res: String = when (Cfg.method(ctx)) {
            // the confirmation can wait while the store is closed (a notification asks for it); not forever: the file stays, Get tries again
            InstallMethod.SESSION -> withTimeoutOrNull(30 * 60_000L) { wait.await() } ?: t("Kurulum onaylanmadı; tekrar dokun", "The install was not confirmed; tap again")
            else -> ""
        }
        InstallBus.forget(a.pkg)
        if (res.isNotEmpty() && res != InstallBus.OK) error(res)
        if (Cfg.deleteApk(ctx)) dir.parentFile?.deleteRecursively()
        tasks[a.pkg]?.let { put(it.copy(state = DlState.DONE, speed = 0)) }
        prefs.edit().remove("dli_" + a.pkg).apply()
        s.onInstalled(a)
        DownloadService.done(ctx, a.pkg, a.name, null)
        delay(4000)
        if (tasks[a.pkg]?.state == DlState.DONE) tasks.remove(a.pkg)
    }

    private fun exportToDownloads(c: Context, a: AppItem, files: List<File>): String {
        val base = (a.name.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { a.pkg } + "-" + a.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")).trim('-')
        val single = files.size == 1
        val fname = base + if (single) ".apk" else ".apks"
        val mime = if (single) "application/vnd.android.package-archive" else "application/octet-stream"
        val cv = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fname); put(android.provider.MediaStore.Downloads.MIME_TYPE, mime)
            if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "Download/")
        }
        fun write(os: java.io.OutputStream) {
            if (single) files[0].inputStream().use { it.copyTo(os) }
            else java.util.zip.ZipOutputStream(os).use { z -> files.forEachIndexed { i, f -> z.putNextEntry(java.util.zip.ZipEntry(if (i == 0) "base.apk" else f.name.substringAfter('-'))); f.inputStream().use { it.copyTo(z) }; z.closeEntry() } }
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val uri = c.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: error("MediaStore")
            c.contentResolver.openOutputStream(uri)!!.use { write(it) }
        } else {
            val dir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
            File(dir, fname).outputStream().use { write(it) }
        }
        return fname
    }

    /** The folder of one version from one source (two sources of the same version are not the same file). */
    private fun dirKey(a: AppItem) = a.versionCode.toString() + "-" + Integer.toHexString((a.source + a.versionName + a.apkUrl.substringBefore('?') + a.extra["ver"].orEmpty()).hashCode())

    private fun fileFor(dir: File, i: Int, f: DlFile) = File(dir, "$i-${f.name.ifBlank { "base" }.replace('/', '_').removeSuffix(".apk")}.apk")

    private suspend fun resolveFiles(a: AppItem): List<DlFile> = if (a.source == "PLAY") {
        playFiles(ctx, a)
    } else if (Mirrors.isMirror(a.source)) {
        // an APK site: its (short-lived) file address is asked for now; a site that wants a person opens its page instead (BrowserNeeded)
        listOf(DlFile(Mirrors.resolve(a), "base", 0L, ""))
    } else {
        // An entry from a source list may only name the project: resolve its newest APK-bearing release at download time.
        var item = a
        if (item.apkUrl.isBlank()) {
            val project = forgeOf(item.web) ?: forgeOfPkg(item.pkg)
            if (project != null) {
                val resolved = if (project.first == Forge.GITHUB) GitHubRepo.item(project.second, item.categories.firstOrNull().orEmpty())
                    else ForgeRepo.item(project.first, project.second, item.categories.firstOrNull().orEmpty())
                if (resolved != null) {
                    item = resolved.copy(source = item.source)
                    s.rememberSourceItem(item)
                }
            }
        }
        // an Aptoide app remembered without its file (after a restart): its current file is asked for
        if (item.source == "APTOIDE" && item.apkUrl.isBlank()) item = AptoideRepo.byPackage(item.pkg) ?: item
        check(item.apkUrl.isNotBlank()) { t("Bu depoda APK içeren bir sürüm yok", "This repository has no release with an APK") }
        listOf(DlFile(item.apkUrl, "base", item.apkSize, item.apkSha256))
    }

    /** Kalıcılık: yarım işlerin paket adları */
    private fun persist() = prefs.edit().putString("dlq", tasks.values.filter { it.state != DlState.DONE }.joinToString(",") { it.pkg }).apply()

    /** Açılışta: önceki oturumdan kalan işler "duraklatıldı" olarak listeye döner (otomatik inmez, kota yemez). */
    fun restore() {
        (prefs.getString("dlq", "") ?: "").split(',').filter { it.isNotBlank() && it !in tasks }.forEach { p ->
            val a = saved(p) ?: s.resolve(p) ?: return@forEach
            val part = File(ctx.cacheDir, "apk/$p").walk().filter { it.isFile }.sumOf { it.length() }
            if (part > 0) put(DlTask(p, a.name, a.icon, a.source, DlState.PAUSED, part, a.apkSize))
        }
    }

    companion object {
        var instance: DownloadQueue? = null

        fun friendly(e: Throwable): String = when (e) {
            is java.net.UnknownHostException -> t("İnternet bağlantısı yok", "No internet connection")
            is java.net.SocketTimeoutException -> t("Bağlantı zaman aşımına uğradı", "Connection timed out")
            is IOException -> t("Ağ hatası: ", "Network error: ") + (e.message ?: e.javaClass.simpleName)
            else -> e.message?.let { m ->
                if (m.contains("NO_MATCHING_ABI", true) || m.contains("-113")) noAbi() else m
            } ?: e.javaClass.simpleName
        }

        fun noAbi(): String = t("Bu uygulamanın cihazının işlemcisi (${android.os.Build.SUPPORTED_ABIS.firstOrNull()}) için derlemesi yok", "This app has no build for your device's CPU (${android.os.Build.SUPPORTED_ABIS.firstOrNull()})")

        /** A readable APK: a zip with a manifest inside (what the package installer needs to parse it). */
        fun apkOk(f: File): Boolean = f.isFile && f.length() > 0 && runCatching {
            java.util.zip.ZipFile(f).use { z -> z.getEntry("AndroidManifest.xml") != null }
        }.getOrDefault(false)

        /** APK'ların içindeki lib/<abi> klasörlerine bakar; yerel kütüphane var ama cihaz ABI'si yoksa false. */
        fun abiOk(files: List<File>): Boolean {
            val found = mutableSetOf<String>()
            files.forEach { f -> runCatching { java.util.zip.ZipFile(f).use { z -> z.entries().asSequence().forEach { en -> if (en.name.startsWith("lib/") && en.name.count { it == '/' } >= 2) found.add(en.name.split('/')[1]) } } } }
            return found.isEmpty() || found.any { it in android.os.Build.SUPPORTED_ABIS }
        }

        /**
         * The Play files to fetch for this phone: the base and the splits of its own processor (only the first one it supports), screen density and
         * languages, each with Play's compressed copy when there is one. Used by the download queue and by the updates in the background.
         */
        suspend fun playFiles(ctx: Context, a: AppItem): List<DlFile> {
            val abis = android.os.Build.SUPPORTED_ABIS.map { it.replace('-', '_').lowercase() }
            val abiRe = Regex("(?<![a-z0-9])(arm64_v8a|armeabi_v7a|x86_64|x86)(?![a-z0-9])", RegexOption.IGNORE_CASE)
            val packed = PlayRepo.filesPacked(ctx, a)
                .filter { it.file.type == com.aurora.gplayapi.data.models.PlayFile.Type.BASE || it.file.type == com.aurora.gplayapi.data.models.PlayFile.Type.SPLIT }
            // only the phone's own processor: a 64-bit phone also lists the 32-bit one, and both libraries came down (twice the size for apps with native code)
            val offered = packed.mapNotNull { abiRe.find(it.file.name)?.value?.lowercase() }.toSet()
            val bestAbi = abis.firstOrNull { it in offered }
            // only other processors' libraries (a 32-bit-only app on a 64-bit-only phone): installing the base alone gives a broken app
            check(offered.isEmpty() || bestAbi != null) { noAbi() }
            val l = packed.filter { p -> val m = abiRe.find(p.file.name)?.value?.lowercase(); m == null || m == bestAbi }
                .let { ps -> val kept = lean(ctx, ps.map { it.file }).toSet(); ps.filter { it.file in kept } }
            check(l.isNotEmpty()) { t("İndirilebilir dosya yok (ücretli ya da bölgeye kapalı olabilir)", "Nothing to download (may be paid or region-locked)") }
            return l.map { DlFile(it.file.url, it.file.name, it.file.size, it.file.sha256, it.gzUrl, it.gzSize) }
        }

        /** Fetches [f] to [dest]: Play's compressed copy unpacked when there is one (the plain file when it cannot be used). */
        suspend fun fetchFile(f: DlFile, dest: File, onBytes: (Long) -> Unit = {}) {
            if (f.packed && !dest.exists()) {
                val gz = File(dest.path + ".gz")
                val ok = runCatching { fetch(f.gzUrl, gz, f.gzSize) { onBytes(it) }; withContext(Dispatchers.IO) { unpack(gz, dest) } }.getOrDefault(false)
                gz.delete()
                if (ok) return
                dest.delete()
            }
            fetch(f.url, dest, f.size) { onBytes(it) }
        }

        /**
         * What Play itself puts on a phone: the splits of this screen's density and of the phone's languages only. Without this every density and
         * every language came down, and the download was far larger than the one from Play.
         */
            fun lean(c: Context, l: List<com.aurora.gplayapi.data.models.PlayFile>): List<com.aurora.gplayapi.data.models.PlayFile> {
            val dens = listOf("ldpi", "mdpi", "tvdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi")
            val dpi = c.resources.displayMetrics.densityDpi
            val want = when { dpi <= 120 -> "ldpi"; dpi <= 160 -> "mdpi"; dpi <= 213 -> "tvdpi"; dpi <= 240 -> "hdpi"; dpi <= 320 -> "xhdpi"; dpi <= 480 -> "xxhdpi"; else -> "xxxhdpi" }
            val densRe = Regex("(?<![a-z0-9])(" + dens.joinToString("|") + ")(?![a-z0-9])", RegexOption.IGNORE_CASE)
            val langs = buildSet {
                val ll = c.resources.configuration.locales
                for (i in 0 until ll.size()) add(ll[i].language.lowercase())
                add("en")
            }
            val langRe = Regex("config\\.([a-z]{2,3})(?:[_-][A-Za-z0-9]{2,4})?(?![A-Za-z0-9_])")
            val withDensity = l.filter { densRe.containsMatchIn(it.name) }
            val keepDensity = if (withDensity.isEmpty()) null else (withDensity.firstOrNull { densRe.find(it.name)?.value.equals(want, true) }?.let { densRe.find(it.name)!!.value.lowercase() }
                ?: withDensity.mapNotNull { densRe.find(it.name)?.value?.lowercase() }.minByOrNull { Math.abs(dens.indexOf(it) - dens.indexOf(want)) })
            val out = l.filter { f ->
                val d = densRe.find(f.name)?.value?.lowercase()
                if (d != null) return@filter d == keepDensity
                val lg = langRe.find(f.name.lowercase())?.groupValues?.get(1)
                lg == null || lg in langs
            }
            return if (out.any { it.type == com.aurora.gplayapi.data.models.PlayFile.Type.BASE }) out else l
        }

        /** Unpacks a gzip file into [dest] (through a temporary file); false when it is not gzip (then the plain file is fetched instead). */
        fun unpack(gz: File, dest: File): Boolean {
            val magic = gz.inputStream().use { val b = ByteArray(2); if (it.read(b) == 2) b else null } ?: return false
            if (magic[0] != 0x1f.toByte() || magic[1] != 0x8b.toByte()) return false
            val tmp = File(dest.path + ".tmp")
            java.util.zip.GZIPInputStream(gz.inputStream().buffered(256 * 1024)).use { i -> tmp.outputStream().buffered(256 * 1024).use { o -> i.copyTo(o, 256 * 1024) } }
            return tmp.renameTo(dest)
        }

        /** sha256 hex ya da base64 (Play) olabilir; tanınmayan biçimde doğrulama atlanır. */
        fun verify(f: File, want: String): Boolean {
            val w = want.trim(); if (w.isEmpty()) return true
            val wantBytes: ByteArray = when {
                w.length == 64 && w.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' } -> ByteArray(32) { w.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
                else -> runCatching { Base64.decode(w, Base64.URL_SAFE or Base64.NO_WRAP) }.getOrNull()?.takeIf { it.size == 32 } ?: return true
            }
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { i -> val b = ByteArray(256 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
            return md.digest().contentEquals(wantBytes)
        }

        /**
         * Tek dosyayı `.part` üzerinden indirir; varsa kaldığı yerden (Range) devam eder.
         * Ağ hatasında 1-2-4-8 sn bekleyerek 4 kez yeniden dener. İptal edilirse bağlantıyı hemen keser.
         */
        suspend fun fetch(url: String, dest: File, expect: Long, onRetry: (Int) -> Unit = {}, onBytes: (Long) -> Unit) = withContext(Dispatchers.IO) {
            if (dest.exists() && (expect <= 0 || dest.length() == expect)) { onBytes(dest.length()); return@withContext }
            dest.delete()
            // a file already on the phone (handed back by Helper for Morphe): moved in place, nothing to fetch
            if (url.startsWith("file://")) {
                val src = File(url.removePrefix("file://"))
                check(src.exists()) { t("Dosya artık yok, tekrar isteyin", "The file is gone, ask for it again") }
                if (!src.renameTo(dest)) { src.copyTo(dest, overwrite = true); src.delete() }
                onBytes(dest.length()); return@withContext
            }
            val part = File(dest.path + ".part")
            var attempt = 0
            var had = part.length()
            while (true) {
                coroutineContext.ensureActive()
                try { once(url, part, expect, onBytes); break }
                catch (e: CancellationException) { throw e }
                catch (e: IOException) {
                    // only tries that brought nothing count: a long download on a weak line drops many times and still gets there
                    if (part.length() > had) { had = part.length(); attempt = 0 }
                    if (++attempt > 8) throw e
                    onRetry(attempt); delay((1000L shl (attempt - 1)).coerceAtMost(30_000L))
                }
            }
            check(part.renameTo(dest)) { "rename failed" }
        }

        private suspend fun once(url: String, part: File, expect: Long, onBytes: (Long) -> Unit) {
            var have = if (part.exists()) part.length() else 0L
            if (expect > 0 && have > expect) { part.delete(); have = 0 }
            if (expect > 0 && have == expect) { onBytes(have); return }
            val rb = Request.Builder().url(url).header("Accept-Encoding", "identity")
            if (have > 0) rb.header("Range", "bytes=$have-")
            val call = http.newCall(rb.build())
            val job = coroutineContext[Job]
            val h = job?.invokeOnCompletion { if (it != null) call.cancel() }
            try {
                call.execute().use { r ->
                    when {
                        r.code == 416 -> { part.delete(); throw IOException("HTTP 416") }
                        // the server must continue exactly where the part file ends, else the pieces do not fit and the APK is broken
                        r.code == 206 -> if (r.header("Content-Range")?.let { Regex("bytes\\s+(\\d+)-").find(it)?.groupValues?.get(1)?.toLongOrNull() } != have) {
                            part.delete(); throw IOException("HTTP 206 range mismatch")
                        }
                        r.isSuccessful -> have = 0 // sunucu devam etmeyi desteklemiyor: baştan
                        r.code == 429 || r.code >= 500 -> throw IOException("HTTP ${r.code}")
                        else -> error(t("İndirilemedi: HTTP ${r.code}", "Download failed: HTTP ${r.code}"))
                    }
                    FileOutputStream(part, have > 0).use { o ->
                        r.body!!.byteStream().use { i ->
                            val buf = ByteArray(128 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val n = i.read(buf); if (n < 0) break
                                o.write(buf, 0, n); have += n; onBytes(have); DlLimit.take(n)
                            }
                        }
                    }
                }
            } catch (e: IOException) {
                coroutineContext.ensureActive(); throw e   // iptalden kaynaklanan IOException'ı iptal olarak yay
            } finally { h?.dispose() }
            if (expect > 0 && have < expect) throw IOException(t("Bağlantı yarıda kesildi", "Connection dropped"))
        }
    }
}

/** PackageInstaller oturumlarının sonucunu bekleyen indirme işine iletir. */
object InstallBus {
    const val OK = "\u0000ok"
    private val waits = mutableMapOf<String, CompletableDeferred<String>>()
    /** Confirmation screens Android asked for that could not be shown yet (the store was not on screen), oldest first. */
    private val confirms = LinkedHashMap<String, Intent>()
    /** Packages whose confirmation screen is waiting: the download list says so. */
    val waiting = androidx.compose.runtime.mutableStateListOf<String>()
    @Synchronized fun expect(pkg: String) = CompletableDeferred<String>().also { waits[pkg] = it }
    @Synchronized fun forget(pkg: String) { waits.remove(pkg); confirms.remove(pkg); runCatching { waiting.remove(pkg) } }
    @Synchronized fun result(pkg: String, ok: Boolean, msg: String?) {
        confirms.remove(pkg); runCatching { waiting.remove(pkg) }
        waits[pkg]?.complete(if (ok) OK else msg?.ifBlank { null } ?: t("Kurulum başarısız", "Install failed"))
    }

    /** Android wants the person to confirm the install of [pkg]: shown now when the store is open, otherwise kept and announced. */
    fun needConfirm(c: Context, pkg: String, i: Intent) {
        synchronized(this) { confirms[pkg] = i; if (pkg !in waiting) runCatching { waiting.add(pkg) } }
        val a = AppState.activity
        if (AppState.foreground && a != null) a.runOnUiThread { showNext(a) } else announce(c, pkg)
    }

    /** One confirmation at a time (several screens at once hid each other); the next one comes when the store is back on screen. */
    fun showNext(a: android.app.Activity) {
        val i = synchronized(this) { confirms.entries.firstOrNull()?.also { confirms.remove(it.key); lastShown = it.key }?.value } ?: return
        val pkg = synchronized(this) { lastShown }
        runCatching { a.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        a.getSystemService(android.app.NotificationManager::class.java).let { nm -> nm.cancel(3); if (pkg != null) nm.cancel(pkg.hashCode()) }
    }
    @Volatile private var lastShown: String? = null

    /** The app's own download notification turns into "tap to install" (one notification per app, no extra one); a tap opens the store, which shows the installer. */
    private fun announce(c: Context, pkg: String) {
        val name = DownloadQueue.instance?.get(pkg)?.name ?: pkg
        DownloadService.ready(c, pkg, name)
    }
}

/** Bildirimdeki "Duraklat" / "İptal" düğmeleri. */
class DlActionReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val pkg = i.getStringExtra("pkg") ?: return
        val q = DownloadQueue.instance ?: run { DownloadService.clear(c, pkg); return }
        when (i.action) { "punk.PAUSE" -> q.pause(pkg); "punk.CANCEL" -> q.cancel(pkg) }
    }
}
