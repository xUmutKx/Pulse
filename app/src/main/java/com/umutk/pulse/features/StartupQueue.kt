package com.umutk.pulse.features

import android.os.SystemClock
import java.util.concurrent.LinkedBlockingQueue

/**
 * The background work that Pulse used to start all at once when a process came up (the walk of the whole storage for Files' folder sizes, the App manager's list
 * of every installed app, Game Hub's tool check with the shell, the lyrics and folder moves, the icon packs, the old update files): together they loaded the CPU
 * and the storage for several seconds just as the keyboard, the music player or YTXTube opened, which is when everything stuttered. They now wait here and run one
 * at a time on one low-priority thread: the first 20 seconds after the process started, then each 5 seconds after the one before, and never while the keyboard has
 * just opened ([quiet]).
 */
object StartupQueue {
    private const val FIRST_MS = 20_000L
    private const val GAP_MS = 5_000L

    private val born = SystemClock.uptimeMillis()
    private val jobs = LinkedBlockingQueue<Pair<String, () -> Unit>>()
    @Volatile private var quietUntil = 0L
    private val once = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    private val runner: Thread by lazy {
        Thread({ loop() }, "pulse-startup").apply { isDaemon = true; priority = Thread.MIN_PRIORITY; start() }
    }

    /** Queues [job] (it runs on the queue's thread; work that starts a thread of its own only starts it later). */
    fun later(name: String, job: () -> Unit) {
        jobs.put(name to job)
        runner
    }

    /** As [later], once per process for [name]. */
    fun laterOnce(name: String, job: () -> Unit) { if (once.add(name)) later(name, job) }

    /** Holds the queue for [ms]: the keyboard calls it when it comes up, so nothing heavy starts under the first keys. */
    fun quiet(ms: Long = 8_000L) { quietUntil = maxOf(quietUntil, SystemClock.uptimeMillis() + ms) }

    private fun loop() {
        runCatching { android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND) }
        sleepTill(born + FIRST_MS)
        while (true) {
            val (name, job) = runCatching { jobs.take() }.getOrNull() ?: continue
            while (quietUntil > SystemClock.uptimeMillis()) sleepTill(quietUntil)
            val t0 = SystemClock.uptimeMillis()
            runCatching(job).onFailure { android.util.Log.w("Pulse", "start-up job $name failed", it) }
            android.util.Log.i("Pulse", "start-up job $name: ${SystemClock.uptimeMillis() - t0} ms")
            sleepTill(SystemClock.uptimeMillis() + GAP_MS)
        }
    }

    private fun sleepTill(t: Long) {
        val d = t - SystemClock.uptimeMillis()
        if (d > 0) runCatching { Thread.sleep(d) }
    }
}
