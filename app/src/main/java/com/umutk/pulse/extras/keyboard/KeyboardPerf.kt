package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.os.SystemClock

/** What the keyboard costs: how long the suggestion bar and a field opening take (average and worst), counted where they happen and kept for the settings page. */
object KbPerf {
    private class Probe { var n = 0L; var sum = 0L; var worst = 0L; var slow = 0L }
    private val probes = HashMap<String, Probe>()
    private var sinceSave = 0
    private const val SLOW_MS = 16L

    inline fun <T> time(c: Context?, what: String, block: () -> T): T {
        val t0 = SystemClock.elapsedRealtimeNanos()
        try { return block() } finally { record(c, what, (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000L) }
    }

    @Synchronized fun record(c: Context?, what: String, ms: Long) {
        val p = probes.getOrPut(what) { Probe() }
        p.n++; p.sum += ms; if (ms > p.worst) p.worst = ms; if (ms > SLOW_MS) p.slow++
        if (c != null && ++sinceSave >= 40) { sinceSave = 0; save(c) }
    }

    @Synchronized private fun save(c: Context) {
        val sp = c.getSharedPreferences("kbd_perf", Context.MODE_PRIVATE).edit()
        probes.forEach { (k, p) ->
            sp.putLong("$k.n", p.n).putLong("$k.sum", p.sum).putLong("$k.worst", p.worst).putLong("$k.slow", p.slow)
        }
        sp.apply()
    }

    /** One line per measured step: count, average ms, worst ms, how many took longer than a frame. */
    data class Row(val what: String, val n: Long, val avg: Float, val worst: Long, val slow: Long)

    fun rows(c: Context): List<Row> {
        val sp = c.getSharedPreferences("kbd_perf", Context.MODE_PRIVATE)
        return sp.all.keys.filter { it.endsWith(".n") }.map { it.removeSuffix(".n") }.sorted().mapNotNull { k ->
            val n = sp.getLong("$k.n", 0L); if (n <= 0) null else Row(k, n, sp.getLong("$k.sum", 0L).toFloat() / n, sp.getLong("$k.worst", 0L), sp.getLong("$k.slow", 0L))
        }
    }

    fun reset(c: Context) { synchronized(this) { probes.clear() }; c.getSharedPreferences("kbd_perf", Context.MODE_PRIVATE).edit().clear().apply() }

    /** The memory (MB) and the processor time (s) of this process. */
    fun memoryMb(): Int = runCatching { android.os.Debug.MemoryInfo().also { android.os.Debug.getMemoryInfo(it) }.totalPss / 1024 }.getOrDefault(0)
    fun cpuSeconds(): Float = android.os.Process.getElapsedCpuTime() / 1000f

    /** What Android counted for the keyboard since the last charge (needs root or Shizuku). */
    fun batteryLines(c: Context): String? {
        val P = com.umutk.pulse.extras.blackout.Privilege
        if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { P.detect() }
        if (P.mode == com.umutk.pulse.extras.blackout.Privilege.Mode.None) return null
        return runCatching { P.run("dumpsys batterystats --charged ${c.packageName} | grep -iE 'Estimated power|Uid u0a|Wake lock|Foreground service|Cpu:' | head -20").text }.getOrNull()
            ?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.joinToString("\n")?.ifBlank { null }
    }
}
