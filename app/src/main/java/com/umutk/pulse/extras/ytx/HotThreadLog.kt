package com.umutk.pulse.extras.ytx

import android.util.Log
import java.io.File

/**
 * Finds the thread that eats the processor: every 5 s it reads the CPU time of each thread of this process, and one that used more than 60 % of the
 * last interval gets its Java stack written to the log (tag "YtxHot"), so a busy loop can be named instead of guessed.
 */
internal object HotThreadLog {
    private var started = false
    fun start() {
        if (started) return
        started = true
        Thread({
            val tck = 100L // clock ticks per second on Android
            var last = HashMap<String, Long>()
            while (true) {
                try { Thread.sleep(5000) } catch (_: InterruptedException) { return@Thread }
                val now = HashMap<String, Long>()
                val names = HashMap<String, String>()
                runCatching {
                    File("/proc/self/task").listFiles()?.forEach { d ->
                        val st = runCatching { File(d, "stat").readText() }.getOrNull() ?: return@forEach
                        val name = st.substringAfter('(').substringBeforeLast(')')
                        val f = st.substringAfterLast(')').trim().split(' ')
                        val ticks = (f.getOrNull(11)?.toLongOrNull() ?: 0L) + (f.getOrNull(12)?.toLongOrNull() ?: 0L)
                        now[d.name] = ticks; names[d.name] = name
                    }
                }
                val hot = now.filter { (id, t) -> (t - (last[id] ?: t)) > tck * 5 * 6 / 10 }.keys
                if (hot.isNotEmpty()) {
                    val all = Thread.getAllStackTraces()
                    hot.forEach { id ->
                        val n = names[id].orEmpty()
                        val t = all.keys.firstOrNull { it.name.startsWith(n.take(15)) && n.isNotEmpty() }
                        Log.w("YtxHot", "thread $id ($n) is above 60% CPU: " + (t?.let { all[it]?.take(14)?.joinToString(" <- ") } ?: "(no Java stack: native thread)"))
                    }
                }
                last = now
            }
        }, "ytx-hot-log").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }
}
