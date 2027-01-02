package com.umutk.pulse.extras.ytx

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.util.Log
import java.io.File

/**
 * The phone logged the ytx process using more than a whole core while it was in the background with nothing playing. While it is idle like that, its own processor
 * time is looked at once a minute: only when something really spins (a quarter of a core for two minutes running) is the process ended, after the busiest
 * threads are written to files/ytx-cpu.txt. A quiet process is left alone, so coming back still finds the page where it was.
 */
object CpuGuard {
    private const val EVERY = 60_000L
    private const val BUSY_MS = 15_000L
    private val thread by lazy { HandlerThread("ytx-cpu", Process.THREAD_PRIORITY_BACKGROUND).apply { start() } }
    private val handler by lazy { Handler(thread.looper) }
    private var last = 0L
    private var strikes = 0
    private var watching: Runnable? = null

    /** Starts looking; [busy] says whether the process has work it was asked to do (playing, a picture in picture, a download). */
    @Synchronized fun watch(c: Context, busy: () -> Boolean) {
        stop()
        val app = c.applicationContext
        last = Process.getElapsedCpuTime(); strikes = 0
        val r = object : Runnable {
            override fun run() {
                val now = Process.getElapsedCpuTime(); val used = now - last; last = now
                strikes = if (used > BUSY_MS && !busy() && unseen(app)) strikes + 1 else 0
                if (strikes >= 2) {
                    val report = "cpu ${used} ms in ${EVERY} ms\n" + busiest()
                    Log.w("YtxCpu", report)
                    runCatching { File(app.filesDir, "ytx-cpu.txt").writeText(report) }
                    Process.killProcess(Process.myPid())
                }
                handler.postDelayed(this, EVERY)
            }
        }
        watching = r
        handler.postDelayed(r, EVERY)
    }

    @Synchronized fun stop() { watching?.let { handler.removeCallbacks(it) }; watching = null }

    /** Nothing of this process is on screen and no sound is coming out of the phone (the sound may be ours, playing on without the window). */
    private fun unseen(c: Context): Boolean = runCatching {
        val me = android.app.ActivityManager.RunningAppProcessInfo().also { android.app.ActivityManager.getMyMemoryState(it) }
        me.importance > android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE && !(c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).isMusicActive
    }.getOrDefault(false)

    /** The five threads that have used the most processor time, by name (from /proc, in clock ticks). */
    private fun busiest(): String = runCatching {
        File("/proc/self/task").listFiles().orEmpty().mapNotNull { t ->
            runCatching {
                val s = File(t, "stat").readText()
                val name = s.substringAfter('(').substringBeforeLast(')')
                val f = s.substringAfterLast(')').trim().split(' ')
                name to f[11].toLong() + f[12].toLong()
            }.getOrNull()
        }.sortedByDescending { it.second }.take(5).joinToString("\n") { "${it.first} ${it.second}" }
    }.getOrDefault("")
}
