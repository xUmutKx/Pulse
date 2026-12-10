package com.supernova.launcher.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp

/**
 * Picked apps removed together: one sheet lists them (icon and name) with a single Uninstall. With root they go silently one after the other;
 * without it the system's own confirmations follow each other at once (no going back to the drawer between them).
 */
object BulkUninstall {
    fun ask(act: Activity, apps: List<LaunchableApp>, intentOf: (LaunchableApp) -> Intent) {
        if (apps.isEmpty()) return
        // inside Pulse: its uninstaller lists them and removes them with root or Shizuku (main profile apps)
        if (apps.all { it.userSerial == 0L }) {
            val i = Intent().setClassName(act.packageName, "com.umutk.pulse.features.UninstallActivity")
                .putStringArrayListExtra("com.umutk.pulse.UNINSTALL_PACKAGES", ArrayList(apps.map { it.packageName }.distinct()))
            if (i.resolveActivity(act.packageManager) != null && runCatching { act.startActivity(i) }.isSuccess) return
        }
        val d = act.resources.displayMetrics.density
        fun px(v: Int) = (v * d).toInt()
        val list = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(px(20), px(4), px(20), px(4)) }
        val pm = act.packageManager
        apps.forEach { a ->
            val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, px(6), 0, px(6)) }
            row.addView(ImageView(act).apply { runCatching { setImageDrawable(pm.getApplicationIcon(a.packageName)) } }, LinearLayout.LayoutParams(px(36), px(36)))
            row.addView(TextView(act).apply {
                text = a.label.ifBlank { a.packageName }
                textSize = 15f; setPadding(px(14), 0, 0, 0)
            })
            list.addView(row)
        }
        val scroll = ScrollView(act).apply { addView(list) }
        com.google.android.material.dialog.MaterialAlertDialogBuilder(act)
            .setTitle(act.getString(R.string.bulk_uninstall_title, apps.size))
            .setView(scroll)
            .setPositiveButton(R.string.uninstall) { _, _ -> run(act, apps, intentOf) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun run(act: Activity, apps: List<LaunchableApp>, intentOf: (LaunchableApp) -> Intent) {
        Thread {
            // root: "pm uninstall" for each, no dialogs; what is left (no root, or refused) goes to the system's confirmations
            val left = apps.filterNot { a -> rootUninstall(a.packageName, a.userSerial) }
            val done = apps.size - left.size
            act.runOnUiThread {
                if (done > 0) android.widget.Toast.makeText(act, act.getString(R.string.bulk_uninstall_done, done), android.widget.Toast.LENGTH_SHORT).show()
                if (left.isNotEmpty()) runCatching { act.startActivities(left.map(intentOf).reversed().toTypedArray()) }
            }
        }.start()
    }

    @Volatile private var noRoot = false
    private fun rootUninstall(pkg: String, userSerial: Long): Boolean {
        // the main profile only (a work profile's app keeps the system's confirmation)
        if (noRoot || userSerial != 0L) return false
        return runCatching {
            val p = ProcessBuilder("su", "-c", "pm uninstall --user 0 $pkg").redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (!p.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)) { p.destroy(); false } else out.contains("Success")
        }.getOrElse { noRoot = true; false }
    }
}
