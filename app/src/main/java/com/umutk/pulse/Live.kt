package com.umutk.pulse

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.umutk.pulse.extras.store.openHttps
import com.umutk.pulse.extras.store.sha256Hex
import dalvik.system.PathClassLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataInputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.CRC32
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Small updates: only what changed in Pulse's code (a few megabytes), without a new APK and without the install screen.
 *
 * The branch "live" of the project holds live.json and, for each APK that is out, one patch made against exactly that APK (scripts/livepatch.py). It is signed with Pulse's own key:
 * the phone checks it against the certificate Pulse was installed with, so nobody else can make one. The new code is worked out on the phone from the installed one and kept in Pulse's
 * private folder; from the next start on Pulse runs on it ([LiveFactory]). A new APK leaves it behind, and code that does not start three times running is dropped by itself.
 * Android 10 and newer; not in the Google Play build, which updates through Play alone.
 */
object Live {
    private const val BASE = "https://raw.githubusercontent.com/xUmutKx/Pulse/live/"
    private const val MAX = 40_000_000

    /** One small update: [n] counts up, [v] is the version it belongs to. */
    data class Patch(val n: Int, val v: String, val file: String, val size: Long, val notes: List<String>)

    val on: Boolean get() = BuildConfig.APK_INSTALL && BuildConfig.LIVE_BASE.isNotEmpty() && BuildConfig.STANDALONE.isEmpty() && Build.VERSION.SDK_INT >= 29
    /** True once a patch lies ready and Pulse only has to start again. */
    val ready = MutableStateFlow(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var busy = false

    internal fun dir(dataDir: String) = File(dataDir, "files/live")
    private fun dir(c: Context) = dir(c.applicationInfo.dataDir)

    /** The number of the small update that is in place (0 = the APK as it was installed). */
    fun number(c: Context): Int = if (!on) 0 else runCatching { State.read(dir(c), c.applicationInfo.sourceDir)?.n }.getOrNull() ?: 0

    /** The newest small update for this very APK; null when there is none, or nothing could be asked. */
    suspend fun look(c: Context): Patch? = if (!on) null else withContext(Dispatchers.IO) {
        runCatching {
            val cn = openHttps(BASE + "live.json")
            val o = try { cn.useCaches = false; JSONObject(cn.inputStream.bufferedReader().use { it.readText().take(400_000) }) } finally { cn.disconnect() }
            val p = o.getJSONObject("patches").optJSONObject(BuildConfig.LIVE_BASE) ?: return@runCatching null
            val a = p.optJSONArray(tr("en", "tr"))
            Patch(p.getInt("n"), p.getString("v"), p.getString("file"), p.getLong("size"), (0 until (a?.length() ?: 0)).map { a!!.getString(it) }.take(14))
                .takeIf { it.n > number(c) && it.n != bad(c) && Regex("[A-Za-z0-9._-]+").matches(it.file) }
        }.getOrNull()
    }

    /** The notes of the small update that is in place, kept from when it was fetched; empty when there is none. */
    suspend fun notes(c: Context): List<String> = if (!on) emptyList() else withContext(Dispatchers.IO) {
        val n = number(c); if (n == 0) return@withContext emptyList<String>()
        val f = File(dir(c), "notes.json")
        fun read() = runCatching { JSONObject(f.readText()).takeIf { it.getInt("n") == n }?.getJSONArray(tr("en", "tr"))?.let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull()
        read() ?: runCatching {
            val cn = openHttps(BASE + "live.json")
            val p = try { JSONObject(cn.inputStream.bufferedReader().use { it.readText().take(400_000) }).getJSONObject("patches").getJSONObject(BuildConfig.LIVE_BASE) } finally { cn.disconnect() }
            if (p.getInt("n") == n) f.writeText(p.toString()); read()
        }.getOrNull() ?: emptyList()
    }

    private fun bad(c: Context) = runCatching { File(dir(c), "bad").readText().trim().toInt() }.getOrDefault(-1)

    /** Fetches [p] and puts it in place; the progress and any trouble go where those of a whole update go. */
    fun start(c: Context, p: Patch) {
        val app = c.applicationContext
        if (busy || SelfUpdate.running) return
        busy = true
        scope.launch {
            try {
                SelfUpdate.message.value = ""; SelfUpdate.progress.value = 0f
                val cn = openHttps(BASE + p.file)
                val b = try {
                    val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(32_768)
                    cn.inputStream.use { s -> while (true) { val k = s.read(buf); if (k < 0) break; out.write(buf, 0, k); require(out.size() <= MAX) { "too big" }; SelfUpdate.progress.value = (out.size().toFloat() / p.size.coerceAtLeast(1)).coerceIn(0f, .95f) } }
                    out.toByteArray()
                } finally { cn.disconnect() }
                require(b.size.toLong() == p.size) { tr("the download was cut off", "indirme yarım kaldı") }
                put(app, b)
                SelfUpdate.progress.value = null
                finish(app)
            } catch (e: Throwable) {
                SelfUpdate.message.value = tr("Update failed: ", "Güncelleme olmadı: ") + (e.message ?: e.javaClass.simpleName)
                tell(app, SelfUpdate.message.value)
            } finally { SelfUpdate.progress.value = null; busy = false }
        }
    }

    /** The same from a file one was given. */
    fun fromFile(c: Context, uri: android.net.Uri) {
        val app = c.applicationContext
        if (busy || !on) return
        busy = true
        scope.launch {
            try {
                SelfUpdate.message.value = ""
                val b = app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                put(app, b); finish(app)
            } catch (e: Throwable) {
                SelfUpdate.message.value = tr("Update failed: ", "Güncelleme olmadı: ") + (e.message ?: e.javaClass.simpleName)
                withContext(Dispatchers.Main) { runCatching { android.widget.Toast.makeText(app, SelfUpdate.message.value, android.widget.Toast.LENGTH_LONG).show() } }
            } finally { busy = false }
        }
    }

    /** With a screen of Pulse in front one is asked; in the background Pulse just starts again. */
    private suspend fun finish(c: Context) {
        ready.value = true
        val me = ActivityManager.RunningAppProcessInfo().also { ActivityManager.getMyMemoryState(it) }
        if (me.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) { done(c); kotlinx.coroutines.delay(1200); quit(c) }
    }

    /** Trouble is said aloud too: the page of the updates may be closed by then. */
    private fun tell(c: Context, text: String) = note(c, 2054, R.drawable.ic_notif_download_done, tr("Pulse was not updated", "Pulse güncellenmedi"), text)

    private fun done(c: Context) = note(c, 2053, R.drawable.ic_notif_download_done, tr("Pulse is up to date", "Pulse güncellendi"), null)

    @android.annotation.SuppressLint("MissingPermission")
    private fun note(c: Context, id: Int, icon: Int, title: String, text: String?) = runCatching {
        val open = PendingIntent.getActivity(c, 2053, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(QuietChannel("pulse_app_updates", tr("App updates", "Uygulama güncellemeleri"), NotificationManager.IMPORTANCE_DEFAULT))
        NotificationManagerCompat.from(c).notify(id, NotificationCompat.Builder(c, "pulse_app_updates").setSmallIcon(icon)
            .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).setSilent(true).build())
    }

    /** Ends every process of Pulse: Android brings back the home screen and the services, on the new code. */
    private fun quit(c: Context) {
        val am = c.getSystemService(ActivityManager::class.java); val uid = Process.myUid()
        am.runningAppProcesses.orEmpty().filter { it.uid == uid && it.pid != Process.myPid() }.forEach { runCatching { Process.killProcess(it.pid) } }
        Process.killProcess(Process.myPid())
    }

    fun restart(c: Context) {
        runCatching { c.startActivity(Intent.makeRestartActivityTask(android.content.ComponentName(c, MainActivity::class.java))) }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ quit(c.applicationContext) }, 250)
    }

    /** The small update before this one, when it is still there: its number, else 0 (then one goes back to the APK as it was installed). */
    fun before(c: Context): Int = runCatching { State.read(dir(c), c.applicationInfo.sourceDir, "spare")?.takeIf { it.n < number(c) && whole(File(it.path)) }?.n }.getOrNull() ?: 0

    /** Opens and reads to its end: a kept file that went bad is no way back. */
    private fun whole(f: File) = runCatching { ZipFile(f).use { z -> val b = ByteArray(65_536); z.entries().asSequence().all { e -> z.getInputStream(e).use { s -> val crc = CRC32(); while (true) { val k = s.read(b); if (k < 0) break; crc.update(b, 0, k) }; crc.value == e.crc } } } }.getOrDefault(false)

    /** One step back: to the small update before this one, or to the APK as it was installed. The one left is not offered again; the next one is. */
    fun undo(c: Context) {
        val went = runCatching { val d = dir(c); val n = number(c); val to = if (before(c) > 0) State.read(d, c.applicationInfo.sourceDir, "spare") else null
            File(d, "bad").writeText("$n"); File(d, "undone").writeText("1"); File(d, "boot").delete()
            if (to != null) to.write(d) else File(d, "cur").delete()
            File(d, "spare").delete() }
        if (went.isSuccess) restart(c) else tell(c, went.exceptionOrNull()?.message ?: "")
    }

    // ---------------------------------------------------------------- the patch itself
    private fun put(c: Context, b: ByteArray) {
        val info = c.applicationInfo; val d = dir(c); d.mkdirs()
        val s = DataInputStream(b.inputStream())
        require(s.readInt() == 0x504C5031) { tr("not an update of Pulse", "Pulse güncellemesi değil") }
        val sig = ByteArray(s.readInt().also { require(it in 32..2048) }).also { s.readFully(it) }
        val at = 8 + sig.size
        require(signed(c, b, at, sig)) { tr("the signature is not Pulse's", "imza Pulse'ın değil") }
        val head = JSONObject(String(ByteArray(s.readInt().also { require(it in 2..4_000_000) }).also { s.readFully(it) }))
        require(head.getString("base") == BuildConfig.LIVE_BASE) { tr("made for another version", "başka bir sürüm için") }
        val n = head.getInt("n"); require(n > number(c)) { tr("already in place", "zaten kurulu") }
        val z = Inflater(); z.setInput(b, at + 4 + head0(b, at), b.size - at - 4 - head0(b, at))
        fun take(k: Int): ByteArray { val o = ByteArray(k); var i = 0; while (i < k) { val r = z.inflate(o, i, k - i); require(r > 0 || !z.finished() && !z.needsInput()) { "cut off" }; i += r }; return o }
        val out = File(d, "p$n.tmp"); out.delete()
        val l = head.getJSONArray("parts"); val need = (0 until l.length()).sumOf { l.getJSONObject(it).getLong("size") }
        require(d.usableSpace > need + 60_000_000L) { tr("not enough free space", "yeterli boş alan yok") }
        try {
        java.io.FileOutputStream(out).use { raw -> ZipFile(info.sourceDir).use { apk -> val zip = ZipOutputStream(raw.buffered(1 shl 16))
            fun store(name: String, data: ByteArray) { zip.putNextEntry(ZipEntry(name).apply { method = ZipEntry.STORED; size = data.size.toLong(); compressedSize = size; crc = CRC32().apply { update(data) }.value }); zip.write(data); zip.closeEntry() }
            for (i in 0 until l.length()) {
                val p = l.getJSONObject(i); val name = p.getString("name"); val size = p.getInt("size"); require(size in 0..60_000_000)
                require(Regex("classes[0-9]*\\.dex").matches(name) || name.startsWith("assets/") && ".." !in name)
                val data = if (p.has("ctrl")) {
                    val old = apk.getInputStream(apk.getEntry(name)!!).use { it.readBytes() }
                    val ctrl = ByteBuffer.wrap(take(p.getInt("ctrl") * 12)).asIntBuffer(); val diff = take(p.getInt("diff")); val extra = take(p.getInt("extra"))
                    join(old, size, ctrl, diff, extra)
                } else take(size)
                require(sha256Hex(data) == p.getString("sha")) { "$name: sha" }
                store(name, data)
            }
            // Android reads classes.dex, classes2.dex, ... and stops at the first number that is missing: a gap is filled with the APK's own one,
            // or the new classes.dex would run against the old classes2.dex and up (small update 8 for 2.8.55 never started)
            val dexN = (0 until l.length()).mapNotNull { Regex("classes([0-9]*)\\.dex").matchEntire(l.getJSONObject(it).getString("name"))?.groupValues?.get(1)?.let { s -> if (s.isEmpty()) 1 else s.toInt() } }.toSet()
            if (dexN.isNotEmpty()) for (k in 1..dexN.max()) if (k !in dexN) {
                val name = if (k == 1) "classes.dex" else "classes$k.dex"
                apk.getEntry(name)?.let { e -> store(name, apk.getInputStream(e).use { it.readBytes() }) }
            }
            zip.finish(); zip.flush(); raw.fd.sync()
        } }
        // read back from the phone's storage: every file must be what was signed, and the code must open, before anything points to it
        ZipFile(out).use { f -> for (i in 0 until l.length()) { val p = l.getJSONObject(i); val name = p.getString("name"); val e = requireNotNull(f.getEntry(name)) { "$name: " + tr("missing", "eksik") }
            require(sha256Hex(f.getInputStream(e).use { it.readBytes() }) == p.getString("sha")) { "$name: " + tr("not written right", "doğru yazılmadı") } } }
        } catch (e: Throwable) { out.delete(); throw e } finally { z.end() }
        val done = File(d, "p$n.zip"); done.delete()
        // Android 14 runs no code from a file that could still be written to
        out.setReadOnly(); require(out.renameTo(done))
        // the small update that runs now is known to be good: it stays as the spare one
        val was = State.read(d, info.sourceDir)?.takeIf { it.path == State.running && it.path != done.path }
        if (was != null) was.write(d, "spare") else if (State.running == null) File(d, "spare").delete()
        val spare = State.read(d, info.sourceDir, "spare")?.path
        State(done.path, info.sourceDir, n).write(d)
        d.listFiles()?.filter { Regex("p[0-9]+\\.(zip|tmp)").matches(it.name) && it != done && it.path != State.running && it.path != spare }?.forEach { it.delete() }
        listOf("boot", "bad", "told", "undone").forEach { File(d, it).delete() }
    }

    private fun head0(b: ByteArray, at: Int) = ByteBuffer.wrap(b, at, 4).int

    /** What bsdiff does: stretches of the old file with small differences added, and new bytes between them. */
    private fun join(old: ByteArray, size: Int, ctrl: java.nio.IntBuffer, diff: ByteArray, extra: ByteArray): ByteArray {
        val o = ByteArray(size); var op = 0; var np = 0; var dp = 0; var ep = 0
        while (ctrl.hasRemaining()) {
            val x = ctrl.get(); val y = ctrl.get(); val sk = ctrl.get()
            for (i in 0 until x) { val v = if (op + i in old.indices) old[op + i].toInt() else 0; o[np + i] = (v + diff[dp + i]).toByte() }
            np += x; op += x; dp += x
            System.arraycopy(extra, ep, o, np, y); np += y; ep += y; op += sk
        }
        require(np == size) { "size" }; return o
    }

    private fun signed(c: Context, b: ByteArray, at: Int, sig: ByteArray): Boolean {
        val si = c.packageManager.getPackageInfo(c.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo ?: return false
        val certs = if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        return certs.orEmpty().any { s -> runCatching {
            val key = java.security.cert.CertificateFactory.getInstance("X.509").generateCertificate(s.toByteArray().inputStream()).publicKey
            java.security.Signature.getInstance(if (key.algorithm == "EC") "SHA256withECDSA" else "SHA256withRSA").run { initVerify(key); update(b, at, b.size - at); verify(sig) }
        }.getOrDefault(false) }
    }

    // ---------------------------------------------------------------- at every start
    private var loader: ResourcesLoader? = null

    /** Called by each process once it stands: the code that runs is good. Files changed along with the code lie over those of the APK. */
    fun up(app: android.app.Application) {
        if (BuildConfig.APK_INSTALL) Versions.stood(app) { tell(app, it) }
        if (Build.VERSION.SDK_INT < 29) return
        val path = State.running
        // an update that did not start was taken back: said once
        runCatching { val d = dir(app); if (File(d, "bad").isFile && !File(d, "told").exists() && !File(d, "undone").exists()) { File(d, "told").writeText("1"); tell(app, tr("The new code did not start; Pulse went back to the one before.", "Yeni kod açılmadı, Pulse önceki haline döndü."))
            // the crashes may have made Android switch off Pulse's accessibility services (the side panel stopped opening after small update 8)
            Thread { runCatching { Thread.sleep(3000); com.umutk.pulse.features.A11yRepair.restore(app) } }.start() } }
        if (path == null) { // left over from the APK before this one
            val d = dir(app); if (File(d, "cur").isFile && State.read(d, app.applicationInfo.sourceDir) == null) d.deleteRecursively()
            return
        }
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { File(dir(app), "boot").delete() } }, 4000)
        if (Build.VERSION.SDK_INT >= 30) runCatching {
            if (ZipFile(path).use { z -> z.entries().asSequence().none { it.name.startsWith("assets/") } }) return
            val l = ResourcesLoader().apply { addProvider(ResourcesProvider.loadFromApk(ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY))) }
            loader = l; app.resources.addLoaders(l)
            app.registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
                override fun onActivityPreCreated(a: android.app.Activity, b: android.os.Bundle?) { runCatching { a.resources.addLoaders(l) } }
                override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}
                override fun onActivityStarted(a: android.app.Activity) {}
                override fun onActivityResumed(a: android.app.Activity) {}
                override fun onActivityPaused(a: android.app.Activity) {}
                override fun onActivityStopped(a: android.app.Activity) {}
                override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
                override fun onActivityDestroyed(a: android.app.Activity) {}
            })
        }
    }

    /** What is in place: the file with the new code, the APK it was made from (its folder changes with every install), its number. */
    internal class State(val path: String, val source: String, val n: Int) {
        fun write(d: File, name: String = "cur") { val t = File(d, "$name.tmp"); t.writeText("$path\n$source\n$n"); require(t.renameTo(File(d, name))) }
        companion object {
            /** The patch this very process runs on; told through a property, since the code that started the process is not the code that runs in it. */
            val running: String? get() = System.getProperty("pulse.live")
            fun read(d: File, source: String, name: String = "cur"): State? { val l = File(d, name).takeIf { it.isFile }?.readLines() ?: return null; return if (l.size >= 3 && l[1] == source && File(l[0]).isFile) State(l[0], l[1], l[2].toInt()) else null }
        }
    }

    /** The loader for a small update that is in place, or null. Never throws: without it Pulse is the APK that was installed. */
    internal fun loader(cl: ClassLoader, info: ApplicationInfo): ClassLoader? = try {
        val d = dir(info.dataDir); val s = State.read(d, info.sourceDir)
        if (s == null) null else {
            val boot = File(d, "boot"); val tries = if (boot.isFile) boot.length() else 0L
            // it is counted before the start and forgotten once a process stands: what fails to start again and again is not tried any more
            // back to the small update before it when that one is still there, else to the APK
            if (tries >= 14) {
                File(d, "bad").writeText("${s.n}"); File(d, "told").delete(); boot.delete()
                val spare = State.read(d, info.sourceDir, "spare"); File(d, "spare").delete()
                if (spare != null && spare.n != s.n) { spare.write(d); loader(cl, info) } else { File(d, "cur").delete(); null }
            }
            else {
                boot.appendText("x")
                val abi = info.nativeLibraryDir?.let { File(it).name }; val libs = buildList { info.nativeLibraryDir?.let { add(it) }; val a = when (abi) { "arm64" -> "arm64-v8a"; "arm" -> "armeabi-v7a"; else -> abi }; if (a != null) add(info.sourceDir + "!/lib/" + a) }
                PathClassLoader(s.path + File.pathSeparator + info.sourceDir, libs.joinToString(File.pathSeparator), cl.parent).also { it.loadClass("com.umutk.pulse.PulseApp"); System.setProperty("pulse.live", s.path) }
            }
        }
    } catch (_: Throwable) { null }
}

/** Android asks this class for the loader of Pulse's code before anything else of Pulse runs. */
class LiveFactory : androidx.core.app.CoreComponentFactory() {
    override fun instantiateClassLoader(cl: ClassLoader, aInfo: ApplicationInfo): ClassLoader = Live.loader(cl, aInfo) ?: cl
}
