package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Keeps Pulse the phone's home app once it was chosen (issue #49: on some phones, a Doogee for one, the system's own launcher takes the home
 * back by itself, again and again). When Pulse is no longer the home app though it was, and root or Shizuku is there, Pulse makes itself the
 * home app again (the home role, or the home activity on older Android). Off in the launcher's System settings for a person who changes launcher.
 */
object HomeKeeper {
    private fun sp(c: Context) = c.getSharedPreferences("home_keeper", Context.MODE_PRIVATE)

    /** On by default. */
    fun enabled(c: Context) = sp(c).getBoolean("on", true)
    fun setEnabled(c: Context, on: Boolean) { sp(c).edit().putBoolean("on", on).apply(); if (!on) sp(c).edit().putBoolean("was", false).apply() }

    fun isHome(c: Context): Boolean = runCatching {
        c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == c.packageName
    }.getOrDefault(false)

    @Volatile private var lastTry = 0L

    /** Notes that Pulse is the home app now, or puts it back when it was and was lost. Cheap; runs its shell work on a thread of its own. */
    fun check(c: Context) {
        val app = c.applicationContext
        if (!enabled(app)) return
        if (isHome(app)) { if (!sp(app).getBoolean("was", false)) sp(app).edit().putBoolean("was", true).apply(); return }
        if (!sp(app).getBoolean("was", false)) return
        val now = System.currentTimeMillis()
        if (now - lastTry < 20_000) return
        lastTry = now
        Thread {
            runCatching {
                val P = com.umutk.pulse.extras.blackout.Privilege
                if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None && P.detect() == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return@runCatching
                val comp = app.packageName + "/" + LauncherActivity::class.java.name
                if (android.os.Build.VERSION.SDK_INT >= 29) P.run("cmd role add-role-holder --user 0 android.app.role.HOME ${app.packageName} 0 || cmd role add-role-holder android.app.role.HOME ${app.packageName}")
                if (!isHome(app)) P.run("cmd package set-home-activity --user 0 $comp || cmd package set-home-activity $comp")
            }
        }.start()
    }
}
