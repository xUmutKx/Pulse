package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.content.Intent
import android.os.Build

/**
 * The Material and AMOLED launcher looks are Supernova Launcher (AGPL-3.0, github.com/tanujnotes/Supernova, in the :supernova module):
 * Pulse keeps the home role and hands the screen to Supernova's own activity. The Windows looks stay Pulse's. Supernova needs Android 9;
 * on an older phone (or a build without the module) Pulse's own Material look draws the home.
 */
object SupernovaHome {
    private const val CLS = "com.supernova.launcher.LauncherActivity"
    private val present by lazy { runCatching { Class.forName(CLS); true }.getOrDefault(false) }

    /** This look is drawn by Supernova here. */
    fun on(look: String): Boolean = (look == "material" || look == "amoled") && Build.VERSION.SDK_INT >= 28 && present

    /** Brings Supernova's home to the front (no animation). True when it was opened. */
    fun open(a: Activity): Boolean {
        if (!on(LauncherPrefs.look)) return false
        return runCatching {
            a.startActivity(Intent().setClassName(a.packageName, CLS).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
            @Suppress("DEPRECATION") a.overridePendingTransition(0, 0)
            true
        }.getOrDefault(false)
    }
}
