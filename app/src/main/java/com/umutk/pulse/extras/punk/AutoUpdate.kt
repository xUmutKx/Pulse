// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Arka planda otomatik güncelleme: JobScheduler ile periyodik çalışır, uygulama kapalıyken de güncellemeleri indirip kurar. */
object AutoUpdate {
    private const val JOB = PunkInfo.JOB_UPDATES
    private fun prefs(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)
    fun bg(c: Context) = prefs(c).getBoolean("bgUpdate", false)
    /** The job runs for background updates, and for the sale alarm of the wishlist. */
    fun enabled(c: Context) = bg(c) || PriceAlarm.on(c)

    fun apply(c: Context) {
        val js = c.getSystemService(JobScheduler::class.java)
        if (!enabled(c)) { js.cancel(JOB); return }
        // night updates: hourly, only while charging on Wi-Fi; the hour itself is checked in run()
        val night = bg(c) && NightUpdate.on(c)
        val hours = if (night) 1 else prefs(c).getInt("intervalH", 3).coerceAtLeast(1)
        js.schedule(JobInfo.Builder(JOB, ComponentName(c, UpdateJobService::class.java))
            .setRequiredNetworkType(if (night || Cfg.wifiOnly(c)) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(!night).setRequiresCharging(night).setPersisted(true)
            .setPeriodic(maxOf(hours * 3600_000L, JobInfo.getMinPeriodMillis())).build())
    }

    suspend fun run(c: Context) {
        DlLimit.load(c)
        if (bg(c) && NightUpdate.nowOk(c)) runCatching { updates(c) }
        runCatching { PriceAlarm.check(c) }
    }

    /** Katalogla karşılaştırıp kurulu ama eskimiş uygulamaları güncelle. */
    private suspend fun updates(c: Context) {
        val pm = c.packageManager
        var selfLast: AppItem? = null
        val queryFlags = PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS
        val installedPackages = pm.getInstalledPackages(queryFlags)
            .filter { it.appInfo.flags and android.content.pm.ApplicationInfo.FLAG_INSTALLED != 0 }
            .associateBy { it.packageName }
        val installed = installedPackages.mapValues { it.value.longVersionCode }
        val ignored = (prefs(c).getString("ignored", "") ?: "").split(',').toSet()
        val fd = (listOf(MAIN_REPO) + EXTRA_REPOS)
            .flatMap { FdroidRepo.cached(c, it).orEmpty() }
            .distinctBy { it.pkg }
        val todo = fd.filter { a ->
            val current = installedPackages[a.pkg]
            a.pkg !in ignored && current != null &&
                hasCatalogUpdate(current.longVersionCode, current.versionName.orEmpty(), a.versionCode, a.versionName)
        }.toMutableList()
        // Play'den kurulanlar (F-Droid'de olmayan, sistem dışı)
        runCatching {
            val rest = installed.keys.filter { pkg ->
                val info = installedPackages[pkg] ?: return@filter false
                fd.none { it.pkg == pkg } && pkg !in ignored && pkg != c.packageName &&
                    (info.appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 || !info.appInfo.enabled)
            }
            rest.chunked(40).forEach { chunk ->
                PlayRepo.details(c, chunk).filter { app ->
                    val current = installedPackages[app.pkg]
                    current != null && app.price.isBlank() &&
                        hasCatalogUpdate(current.longVersionCode, current.versionName.orEmpty(), app.versionCode, app.versionName)
                }.let { todo.addAll(it) }
            }
        }
        // Check the configured GitHub/GitLab release sources, then the developer's own apps.
        runCatching {
            val pkgName = c.packageName
            val extra = (prefs(c).getString("ghExtra", "") ?: "").split(',').filter { it.isNotBlank() }
            val mine = GitHubRepo.mine()
            PunkWidgets.save(c, mine)
            (GitHubRepo.curatedItems(extra) + mine).forEach { a ->
                if (a.source !in setOf("GITHUB", "GITLAB", "CODEBERG", "OBTAINIUM")) return@forEach
                val real = GitHubRepo.knownReal(a.pkg.removePrefix("gh:"))
                    ?: prefs(c).getString("ghreal_${a.pkg}", null)
                    ?: a.pkg.takeUnless(::isForgePkg)
                    ?: return@forEach
                if (a.pkg in ignored || real in ignored) return@forEach
                val existing = todo.any { it.pkg == a.pkg || it.pkg == real }
                val installedSource = prefs(c).getString("installed_source_$real", null)
                    ?: prefs(c).getString("wm_$real", null)?.split('\u0001')?.getOrNull(4)
                val preferGithub = installedSource == null || isForgeReleaseSource(installedSource.orEmpty())
                val cur = installedPackages[real]?.versionName ?: return@forEach
                if (Updater.isNewer(a.versionName, cur)) {
                    if (real == pkgName) selfLast = a
                    else if (!existing || preferGithub) {
                        if (preferGithub) todo.removeAll { it.pkg == a.pkg || it.pkg == real }
                        todo.add(a)
                    }
                }
            }
        }
        selfLast?.let { todo.add(it) }
        // disabled apps are left alone unless the setting says otherwise
        if (!Cfg.updateDisabled(c)) {
            val off = installedPackages.filter { !it.value.appInfo.enabled }.keys
            todo.removeAll { a -> a.pkg in off || (prefs(c).getString("ghreal_${a.pkg}", null) ?: GitHubRepo.knownReal(a.pkg.removePrefix("gh:"))) in off }
        }
        // root modules (Magisk, KernelSU, Zygisk, LSPosed and their zips) are never touched by the background updates: a wrong module can stop the phone from booting
        todo.removeAll { a -> isRootModule(a) }
        var done = 0
        todo.take(15).forEach { a -> if (runCatching { update(c, a) }.isSuccess) done++ }
        if (done > 0) DownloadService.done(c, "autoupdate", "Punk Store", null, t("$done uygulama arka planda güncellendi", "$done apps updated in the background"))
    }

    private val MODULE_WORDS = Regex("magisk|kernelsu|ksu|apatch|zygisk|lsposed|riru|xposed|module", RegexOption.IGNORE_CASE)
    fun isRootModule(a: AppItem): Boolean {
        val url = a.apkUrl.substringBefore('?').lowercase()
        if (url.isNotEmpty() && !url.endsWith(".apk") && !url.endsWith(".apks") && !url.endsWith(".xapk") && a.source != "PLAY") return true
        val repo = a.extra["repo"].orEmpty()
        return MODULE_WORDS.containsMatchIn(repo) || (a.source != "PLAY" && MODULE_WORDS.containsMatchIn(a.name))
    }

    private suspend fun update(c: Context, a: AppItem) {
        check(!isRootModule(a)) { "root module" }
        val dir = File(c.cacheDir, "auto/${a.pkg}").apply { deleteRecursively(); mkdirs() }
        // the same small files as the download queue: Play's compressed copies, the phone's own processor only
        val files: List<DlFile> = if (a.source == "PLAY") {
            DownloadQueue.playFiles(c, a)
        } else listOf(DlFile(a.apkUrl, "base", a.apkSize, a.apkSha256))
        check(files.isNotEmpty())
        val out = files.mapIndexed { i, f ->
            val dest = File(dir, "$i.apk")
            DownloadQueue.fetchFile(f, dest)
            check(DownloadQueue.verify(dest, f.sha256)) { "sha" }
            dest
        }
        check(DownloadQueue.abiOk(out))
        if (Cfg.method(c) == InstallMethod.ROOT || Cfg.method(c) == InstallMethod.SHIZUKU) Installer.installMany(c, out, a.pkg)
        else {
            // Android 12+: kurucu biz isek kullanıcı onayı gerekmeden güncellenir; değilse sistem onay ister
            val pi = c.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            if (android.os.Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            val id = pi.createSession(params)
            pi.openSession(id).use { s ->
                out.forEachIndexed { n, apk -> apk.inputStream().use { i -> s.openWrite("$n.apk", 0, apk.length()).use { o -> i.copyTo(o); s.fsync(o) } } }
                val pend = android.app.PendingIntent.getBroadcast(c, id, android.content.Intent(c, InstallReceiver::class.java).putExtra("pkg", a.pkg), android.app.PendingIntent.FLAG_MUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
                s.commit(pend.intentSender)
            }
        }
        val real = if (isForgePkg(a.pkg)) {
            GitHubRepo.knownReal(a.pkg.removePrefix("gh:")) ?: prefs(c).getString("ghreal_${a.pkg}", null) ?: a.pkg
        } else a.pkg
        prefs(c).edit().putString("installed_source_$real", a.source).apply()
        if (Cfg.deleteApk(c)) dir.deleteRecursively()
    }
}

class UpdateJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    override fun onStartJob(p: JobParameters): Boolean {
        job = scope.launch { runCatching { AutoUpdate.run(applicationContext) }; jobFinished(p, false) }
        return true
    }
    override fun onStopJob(p: JobParameters): Boolean { job?.cancel(); return true }
}

/** Cihaz açılınca periyodik işi yeniden kurar (setPersisted yeterli; yine de uygulama açılışında apply çağrılır). */
