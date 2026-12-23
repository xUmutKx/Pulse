package com.umutk.pulse.features

import android.content.Context
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell

/**
 * After an update Android runs Pulse's code interpreted (and JIT-compiled bit by bit) until the phone compiles it at night while charging. Pulse is updated
 * several times a day, so that night-time compile rarely came. With Shizuku or root, Pulse asks Android to compile it with its profile
 * (src/main/baseline-prof.txt) once per version. The compile itself is a minute of full CPU, so it runs only while the screen is off: never while the
 * phone is being used. Without Shizuku or root it stays as Android leaves it.
 */
object ArtCompile {
    private const val PREFS = "art_compile"
    private const val KEY = "done_version"
    @Volatile private var armed = false
    @Volatile private var running = false

    /** Called at the start of the main process: when this version is not compiled yet, it waits for the screen to go off. */
    fun afterUpdate(ctx: Context) {
        if (!BuildConfig.ROOT_ALLOWED || armed) return
        val app = ctx.applicationContext
        val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (sp.getInt(KEY, 0) >= BuildConfig.VERSION_CODE) return
        armed = true
        val born = android.os.SystemClock.uptimeMillis()
        val rx = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context, i: android.content.Intent) {
                // the profile is written a few seconds after the first start: a screen off sooner than a minute after it waits for the next one
                if (running || android.os.SystemClock.uptimeMillis() - born < 60_000L) return
                running = true
                val self = this
                Thread({
                    try {
                        Thread.sleep(5_000L)
                        val pm = app.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                        if (pm.isInteractive) return@Thread
                        // heavy: on the charger (as set), and not beside another heavy job; else at a later screen off
                        if (!Lean.mayRunHeavy(app)) return@Thread
                        var answer: String? = null
                        if (!HeavyGate.tryRun(app) { answer = compile(app.packageName) }) return@Thread
                        val out = answer ?: return@Thread
                        android.util.Log.i("Pulse", "ART compile after update: ${out.take(300)}")
                        if (out.contains("Success", ignoreCase = true)) {
                            sp.edit().putInt(KEY, BuildConfig.VERSION_CODE).apply()
                            runCatching { app.unregisterReceiver(self) }
                        }
                    } catch (_: Throwable) {
                    } finally { running = false }
                }, "pulse-art-compile").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
            }
        }
        runCatching { androidx.core.content.ContextCompat.registerReceiver(app, rx, android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED) }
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
