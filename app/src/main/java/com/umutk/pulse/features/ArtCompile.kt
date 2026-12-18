package com.umutk.pulse.features

import android.content.Context
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell

/**
 * After an update Android runs Pulse's code interpreted (and JIT-compiled bit by bit) until the phone compiles it at night while charging. Pulse is updated
 * several times a day, so that night-time compile rarely came: YTXTube's feed and player, the keyboard and the looks ran slow after every update, which no
 * change to the screens could fix. With Shizuku or root, Pulse asks Android to compile it ahead of time with its profile (src/main/baseline-prof.txt)
 * once per version, a little after the first start, in the background. Without either it stays as Android leaves it.
 */
object ArtCompile {
    private const val PREFS = "art_compile"
    private const val KEY = "done_version"
    private const val WAIT_MS = 45_000L

    /** Called at the start of the main process: once per version, on a thread of its own. */
    fun afterUpdate(ctx: Context) {
        if (!BuildConfig.ROOT_ALLOWED) return
        val app = ctx.applicationContext
        val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (sp.getInt(KEY, 0) >= BuildConfig.VERSION_CODE) return
        Thread({
            runCatching {
                // the profile is written by the profile installer a few seconds after the first start; Shizuku's binder and the root check come in that time too
                Thread.sleep(WAIT_MS)
                val out = compile(app.packageName) ?: return@runCatching
                android.util.Log.i("Pulse", "ART compile after update: ${out.take(300)}")
                if (out.contains("Success", ignoreCase = true)) sp.edit().putInt(KEY, BuildConfig.VERSION_CODE).apply()
            }
        }, "pulse-art-compile").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    /** The compile's answer, or null when neither Shizuku nor root is there (nothing is asked: no root prompt is started from here). */
    private fun compile(pkg: String): String? {
        val cmd = "cmd package compile -m speed-profile -f $pkg"
        Shell.refreshShizuku()
        if (Shell.shizukuOk()) return Shell.run(cmd)
        // root only when this process already knows it works (the main window checks it at its start)
        if (Shell.root == true) return Shell.runRoot(cmd)
        return null
    }
}
