package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.SystemClock

/**
 * The Material and AMOLED launcher looks are Supernova Launcher (AGPL-3.0, github.com/tanujnotes/Supernova, in the :supernova module):
 * Pulse keeps the home role and hands the screen to Supernova's own activity. The Windows looks stay Pulse's. Supernova needs Android 9;
 * on an older phone (or a build without the module) Pulse's own Material look draws the home.
 *
 * Supernova is started INSIDE the home task (no new task): it sits on top of Pulse's home activity, so a home press brings the home
 * task back with Supernova already drawn (no black or wallpaper-only frame in between), and the home task is never listed in recents.
 * Supernova finishes itself when the look is no longer Material / AMOLED (SupernovaBridge.stillHome), which shows Pulse's own look.
 */
object SupernovaHome {
    private const val CLS = "com.supernova.launcher.LauncherActivity"
    private val present by lazy { runCatching { Class.forName(CLS); true }.getOrDefault(false) }
    private var lastOpen = 0L

    /** This look is drawn by Supernova here. */
    fun on(look: String): Boolean = (look == "material" || look == "amoled" || (look in WINDOWS_LOOKS && LauncherPrefs.novaWin)) && Build.VERSION.SDK_INT >= 28 && present

    /** Brings Supernova's home to the front (no animation, same task). True when it was opened. */
    fun open(a: Activity): Boolean {
        if (!on(LauncherPrefs.look)) return false
        // onCreate and onResume can both ask within one frame: one start is enough
        val now = SystemClock.uptimeMillis()
        if (now - lastOpen < 700) return true
        return runCatching {
            a.startActivity(Intent().setClassName(a.packageName, CLS).setAction(Intent.ACTION_MAIN)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            @Suppress("DEPRECATION") a.overridePendingTransition(0, 0)
            lastOpen = now
            true
        }.getOrDefault(false)
    }
}
