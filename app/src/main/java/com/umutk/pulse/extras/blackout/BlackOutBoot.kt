package com.umutk.pulse.extras.blackout

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** After a restart the screen filter (Dark pages) and the force-dark property are gone: switch them on again if they were on. Overlays and the LSPosed module survive a restart by themselves. */
class BlackOutBoot : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        val sp = c.getSharedPreferences("blackout", Context.MODE_PRIVATE)
        val pages = sp.getBoolean("pg_on", false); val fd = sp.getBoolean("fdsys_on", false) || sp.getBoolean("fdsys_inv", false); val dark = sp.getBoolean("sysdark_on", false)
        val watch = watcherNeeded(sp) && !AppWatch.enabled(c)
        if (!pages && !fd && !dark && !watch) return
        val pending = goAsync()
        Thread {
            try {
                Thread.sleep(25_000)   // root is not ready right at boot
                if (Privilege.detect(sp.getString("prefer", "auto") ?: "auto") != Privilege.Mode.None) {
                    // the per-app effects' accessibility service: root switches it back on, nothing to tap
                    if (watch) AppWatch.ensure(c)
                    if (pages) PageDark.apply(PageDark.fromPrefs(sp))
                    if (dark) Privilege.run("cmd uimode night yes")
                    if (fd) {
                        // some phones set debug.hwui.force_dark back once more after boot (their own settings service starts late): check twice
                        SysForceDark.apply(c, true, deep = true)
                        Thread.sleep(30_000)
                        SysForceDark.keep(c, sp, force = true)
                    }
                } else if (sp.getBoolean("fdsys_inv", false)) SysForceDark.applyInvert(c, true)
            } finally { pending.finish() }
        }.start()
    }
}
