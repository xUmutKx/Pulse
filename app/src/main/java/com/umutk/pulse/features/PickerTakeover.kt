package com.umutk.pulse.features

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Pulse Files in place of the phone's own file picker (DocumentsUI), through root:
 * the system picker's activities are turned off for user 0 and Pulse's open-document alias is turned on,
 * so "choose a file" in every app opens Pulse's picker. Turned off, everything is put back.
 */
object PickerTakeover {
    private val PKGS = listOf("com.google.android.documentsui", "com.android.documentsui")
    private val ACTS = listOf("com.android.documentsui.picker.PickActivity", "com.android.documentsui.picker.ActionCreateDocument")
    private const val ALIAS = "com.umutk.pulse.FilePickOpenDoc"
    private const val KEY = "picker_takeover"

    fun on(c: Context): Boolean = com.umutk.pulse.filesPrefs(c).getBoolean(KEY, false)

    /** Runs the root commands; returns "" on success or the reason it failed. Call off the main thread. */
    fun set(c: Context, enable: Boolean): String {
        if (com.umutk.pulse.Shell.root != true) return com.umutk.pulse.tr("Needs root", "Root gerekir")
        val pm = c.packageManager
        val present = PKGS.filter { runCatching { pm.getPackageInfo(it, 0) }.isSuccess }
        val verb = if (enable) "disable" else "enable"
        val cmds = present.flatMap { p -> ACTS.take(1).map { a -> "pm $verb --user 0 $p/$a" } }
        val out = cmds.joinToString("\n") { com.umutk.pulse.Shell.runRoot(it) }
        runCatching {
            pm.setComponentEnabledSetting(ComponentName(c, ALIAS),
                if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
        val failed = out.contains("Exception") || out.contains("Error", ignoreCase = false)
        if (!failed) com.umutk.pulse.filesPrefs(c).edit().putBoolean(KEY, enable).apply()
        return if (failed) out.lines().firstOrNull { it.contains("Exception") || it.contains("Error") }.orEmpty() else ""
    }
}
