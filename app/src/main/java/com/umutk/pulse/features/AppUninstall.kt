package com.umutk.pulse.features

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import com.umutk.pulse.extras.blackout.Privilege

/**
 * Removes an app. With root (or Shizuku) it goes straight away with "pm uninstall", with no question from Android; without them Android's own uninstall window
 * opens and the result comes when the system reports the app gone. [done] is called on the main thread with true when the app is no longer on the phone.
 */
object AppUninstall {
    fun run(ctx: Context, pkg: String, done: (Boolean) -> Unit) {
        val app = ctx.applicationContext
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        Thread {
            var mode = Privilege.mode
            if (mode == Privilege.Mode.None) mode = runCatching { Privilege.detect() }.getOrDefault(Privilege.Mode.None)
            var ok = false
            var res = Result.FAILED
            if (mode != Privilege.Mode.None) {
                // an app Game Hub hid (pm hide) is not found by the package manager until it is shown again: it is shown first, and leaves Game Hub's hidden list
                val gh = app.getSharedPreferences("gamehub", Context.MODE_PRIVATE)
                val hid = gh.getStringSet("hidden", emptySet()).orEmpty()
                if (pkg in hid) gh.edit().putStringSet("hidden", hid - pkg).apply()
                // hidden by anything (Game Hub, a shell, another tool): shown again first, or "pm uninstall" does not find it
                if (pkg in hid || hiddenOnPhone(app, pkg)) Privilege.run("pm unhide $pkg")
                res = forceRemove(pkg, false)
                ok = res != Result.FAILED
            }
            main.post {
                // what happened is said: a system app is often only removed for this user, or switched off
                if (mode != Privilege.Mode.None) android.widget.Toast.makeText(app, when (res) {
                    Result.REMOVED -> com.umutk.pulse.tr("Uninstalled", "Kaldırıldı")
                    Result.REMOVED_FOR_USER -> com.umutk.pulse.tr("Removed for this user", "Bu kullanıcıdan kaldırıldı")
                    Result.DISABLED -> com.umutk.pulse.tr("Could not be removed: disabled", "Kaldırılamadı: devre dışı bırakıldı")
                    Result.FAILED -> com.umutk.pulse.tr("Root could not remove it", "Root ile kaldırılamadı")
                }, android.widget.Toast.LENGTH_SHORT).show()
                if (ok) done(true) else system(app, pkg, done)
            }
        }.start()
    }

    enum class Result { REMOVED, REMOVED_FOR_USER, DISABLED, FAILED }

    /**
     * Removes [pkg] through root or Shizuku (call off the main thread, with [Privilege.mode] already found): a full "pm uninstall" first; a system app (Google, a
     * carrier app ...) has no full removal, so it is removed for this user ("pm uninstall -k --user 0", then without -k), and when even that is refused it is switched off.
     */
    fun forceRemove(pkg: String, hidden: Boolean): Result {
        if (hidden) Privilege.run("pm unhide $pkg")
        if (Privilege.run("pm uninstall $pkg").text.contains("Success", true)) return Result.REMOVED
        if (Privilege.run("pm uninstall -k --user 0 $pkg").text.contains("Success", true)) return Result.REMOVED_FOR_USER
        if (Privilege.run("pm uninstall --user 0 $pkg").text.contains("Success", true)) return Result.REMOVED_FOR_USER
        val off = Privilege.run("pm disable-user --user 0 $pkg").text
        if (off.contains("disabled", true) && !off.contains("Error", true)) return Result.DISABLED
        return Result.FAILED
    }

    /** Removes [pkg] for this user only (pm uninstall --user 0; the system copy stays and can be put back). */
    fun removeForUser(pkg: String, hidden: Boolean): Result {
        if (hidden) Privilege.run("pm unhide $pkg")
        if (Privilege.run("pm uninstall -k --user 0 $pkg").text.contains("Success", true)) return Result.REMOVED_FOR_USER
        if (Privilege.run("pm uninstall --user 0 $pkg").text.contains("Success", true)) return Result.REMOVED_FOR_USER
        return Result.FAILED
    }

    /** Switches [pkg] off for this user (pm disable-user); it stays installed and can be switched on again. */
    fun disable(pkg: String): Result {
        val off = Privilege.run("pm disable-user --user 0 $pkg").text
        return if (off.contains("disabled", true) && !off.contains("Error", true)) Result.DISABLED else Result.FAILED
    }

    private fun hiddenOnPhone(c: Context, pkg: String) = runCatching { c.packageManager.getPackageInfo(pkg, 0); false }.getOrDefault(true) &&
        runCatching { c.packageManager.getPackageInfo(pkg, android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES); true }.getOrDefault(false)

    private fun installed(c: Context, pkg: String) = runCatching { c.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false)

    /** Android's own window; the callback comes when the package is removed, or false when the window was left with the app still there. */
    private fun system(app: Context, pkg: String, done: (Boolean) -> Unit) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, i: Intent) {
                if (i.data?.schemeSpecificPart == pkg) { runCatching { app.unregisterReceiver(this) }; done(true) }
            }
        }
        val f = IntentFilter(Intent.ACTION_PACKAGE_REMOVED).apply { addDataScheme("package") }
        runCatching { if (android.os.Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_EXPORTED) else app.registerReceiver(r, f) }
        runCatching { app.startActivity(systemIntent(app, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { runCatching { app.unregisterReceiver(r) }; done(false) }
    }

    /** Android's own uninstall screen for [pkg], named by its component: Pulse can be the uninstall handler itself, and the request must not come back here. */
    fun systemIntent(c: Context, pkg: String): Intent {
        val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        c.packageManager.queryIntentActivities(i, 0).firstOrNull { it.activityInfo.packageName != c.packageName }?.let { i.setClassName(it.activityInfo.packageName, it.activityInfo.name) }
        return i
    }
}
