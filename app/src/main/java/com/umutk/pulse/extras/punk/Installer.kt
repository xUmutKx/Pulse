// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

enum class InstallMethod { SESSION, NATIVE, ROOT, SHIZUKU }

/** Aurora Store tarzı ayarlar (SharedPreferences "punk"). */
object Cfg {
    private fun sp(c: Context) = c.getSharedPreferences("punk", Context.MODE_PRIVATE)
    // the saved choice is used as it is, root included: it used to be turned back into the session installer here, so a root choice never lasted
    // one-time: installs that saved the native system installer go back to the session installer (the default)
    fun method(c: Context): InstallMethod {
        val p = sp(c)
        if (!p.getBoolean("methodMig2", false)) p.edit().putString("method", "SESSION").putBoolean("methodMig2", true).apply()
        return runCatching { InstallMethod.valueOf(sp(c).getString("method", "SESSION")!!) }.getOrDefault(InstallMethod.SESSION)
    }
    fun deleteApk(c: Context) = sp(c).getBoolean("delApk", true)
    fun wifiOnly(c: Context) = sp(c).getBoolean("wifiOnly", false)
    /** Disabled apps are updated like the others unless this is switched off (on by default; turned on once for those who had it off before). */
    fun updateDisabled(c: Context): Boolean {
        val p = sp(c)
        if (!p.getBoolean("updDisabledOn", false)) p.edit().putBoolean("updDisabled", true).putBoolean("updDisabledOn", true).apply()
        return p.getBoolean("updDisabled", true)
    }
    fun wifiOk(c: Context): Boolean {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

object Installer {
    // İndirme: Downloads.kt (DownloadQueue — kuyruk, devam ettirme, doğrulama)

    fun canInstall(c: Context) = c.packageManager.canRequestPackageInstalls()

    fun askPermission(c: Context) {
        runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun install(c: Context, apk: File) = installMany(c, listOf(apk))

    /** Kurulum yöntemi: SESSION (PackageInstaller), NATIVE (sistem kurucusu), ROOT (su + pm). */
    fun installMany(c: Context, apks: List<File>, pkg: String? = null) {
        when (Cfg.method(c)) {
            InstallMethod.ROOT -> {
                // Root başarısız olursa kurulum elle (sistem kurucusu) devam eder; APK silinmez
                try { installRoot(c, apks) } catch (e: Throwable) { sessionInstall(c, apks, pkg) }
            }
            InstallMethod.SHIZUKU -> {
                // Shizuku's shell installs with no question; if Shizuku is not ready the session installer takes over
                try { installShizuku(c, apks) } catch (e: Throwable) { sessionInstall(c, apks, pkg) }
            }
            InstallMethod.NATIVE -> {
                val apk = apks.firstOrNull() ?: return
                val uri = androidx.core.content.FileProvider.getUriForFile(c, "${c.packageName}.punkfiles", apk)
                c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
                return
            }
            else -> sessionInstall(c, apks, pkg)
        }
        // APK'lar indirme kuyruğu tarafından kurulum BAŞARILI olunca silinir (iptal/hata durumunda yeniden indirmeden tekrar denenebilsin)
    }

    private fun sessionInstall(c: Context, apks: List<File>, pkg: String?) {
        val pi = c.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        // an update of an app the store put on goes in without Android's confirmation screen (Android 12+); a new app still asks
        if (android.os.Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = pi.createSession(params)
        pi.openSession(id).use { s ->
            apks.forEachIndexed { n, apk -> apk.inputStream().use { i -> s.openWrite("$n.apk", 0, apk.length()).use { o -> i.copyTo(o); s.fsync(o) } } }
            val pend = PendingIntent.getBroadcast(c, id, Intent(c, InstallReceiver::class.java).putExtra("pkg", pkg), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            s.commit(pend.intentSender)
        }
    }

    // ---- ROOT ----
    /** su ile komut çalıştırır; başarısızsa fırlatır, çıktıyı döndürür. */
    fun su(vararg cmds: String): String {
        val p = ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
        p.outputStream.bufferedWriter().use { w -> cmds.forEach { w.write(it + "\n") }; w.write("exit\n") }
        val out = p.inputStream.bufferedReader().readText()
        val code = p.waitFor()
        check(code == 0) { t("Root komutu başarısız: ", "Root command failed: ") + out.trim().take(200) }
        return out
    }

    fun hasRoot(): Boolean = runCatching { su("id").contains("uid=0") }.getOrDefault(false)

    /**
     * With root, Google Play links open in Punk Store: its link entry is switched on and, through su, Android is told to hand play.google.com pages to it
     * (Google Play itself claims them as verified links, so no app could take them without root). Each step is tried on its own; an older Android without the command skips it.
     */
    fun claimPlayLinks(c: Context) {
        runCatching { c.packageManager.setComponentEnabledSetting(android.content.ComponentName(c, "com.umutk.pulse.PunkLinks"), android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, android.content.pm.PackageManager.DONT_KILL_APP) }
        if (android.os.Build.VERSION.SDK_INT < 31) return
        val me = c.packageName
        runCatching { su("u=\$(am get-current-user); pm set-app-links-allowed --user \$u --package com.android.vending false; pm set-app-links-user-selection --user \$u --package $me true play.google.com") }
    }

    private fun installRoot(c: Context, apks: List<File>) {
        val total = apks.sumOf { it.length() }
        val out = su("pm install-create -r -d -S $total")
        val id = Regex("\\[(\\d+)]").find(out)?.groupValues?.get(1) ?: error(t("Root oturumu açılamadı: ", "Could not open root session: ") + out.trim())
        apks.forEachIndexed { n, f -> su("pm install-write -S ${f.length()} $id $n.apk '${f.absolutePath}'") }
        val res = su("pm install-commit $id")
        check(res.contains("Success", true)) { res.trim() }
    }

    /** Silent install through Shizuku: the files are copied where the shell can read them, then pm writes and commits a session. */
    private fun installShizuku(c: Context, apks: List<File>) {
        val priv = com.umutk.pulse.extras.blackout.Privilege
        if (priv.detect("shizuku") != com.umutk.pulse.extras.blackout.Privilege.Mode.Shizuku) error(t("Shizuku hazır değil", "Shizuku is not ready"))
        val dir = File(c.externalCacheDir ?: c.cacheDir, "shz").apply { deleteRecursively(); mkdirs() }
        try {
            val copies = apks.mapIndexed { n, f -> File(dir, "$n.apk").also { f.copyTo(it, true); it.setReadable(true, false) } }
            dir.setReadable(true, false); dir.setExecutable(true, false)
            val total = copies.sumOf { it.length() }
            val out = priv.run("pm install-create -r -d -S $total").text
            val id = Regex("\\[(\\d+)]").find(out)?.groupValues?.get(1) ?: error(out.trim())
            copies.forEachIndexed { n, f -> priv.run("pm install-write -S ${f.length()} $id $n.apk '${f.absolutePath}'") }
            val res = priv.run("pm install-commit $id").text
            check(res.contains("Success", true)) { res.trim() }
        } finally { dir.deleteRecursively() }
    }

    fun uninstall(c: Context, pkg: String) {
        if (Cfg.method(c) == InstallMethod.ROOT) { su("pm uninstall $pkg"); return }
        c.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun open(c: Context, pkg: String) {
        runCatching { c.packageManager.getLaunchIntentForPackage(pkg)?.let { c.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
    }
}

/** Whether a screen of the store is visible (set by PunkActivity). */
object AppState {
    @Volatile var foreground = false
    @Volatile var activity: android.app.Activity? = null
}

class InstallReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, i: Intent) {
        val pkg = i.getStringExtra("pkg") ?: i.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)
        when (val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            // Android shows the confirmation only while the store is on screen: from the background the screen was blocked without a word and the
            // download sat at "Installing…" for good. It is kept, shown at once when the store is open, else by a notification and on the next open.
            PackageInstaller.STATUS_PENDING_USER_ACTION -> i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)?.let { InstallBus.needConfirm(c, pkg ?: "?", it) }
            PackageInstaller.STATUS_SUCCESS -> pkg?.let { InstallBus.result(it, true, null) }
            else -> pkg?.let { InstallBus.result(it, false, when (st) {
                PackageInstaller.STATUS_FAILURE_ABORTED -> t("Kurulum iptal edildi", "Install cancelled")
                PackageInstaller.STATUS_FAILURE_STORAGE -> t("Yetersiz depolama", "Not enough storage")
                PackageInstaller.STATUS_FAILURE_CONFLICT -> t("Kurulu sürümle imza çakışması (önce kaldırın)", "Signature conflict with installed version (uninstall first)")
                PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> t("Cihazla uyumsuz", "Incompatible with this device")
                else -> i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: t("Kurulum başarısız", "Install failed")
            }) }
        }
    }
}
