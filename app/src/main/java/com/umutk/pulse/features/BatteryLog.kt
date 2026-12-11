package com.umutk.pulse.features

import android.content.Context
import android.os.BatteryManager

/**
 * Battery wear from what flows in and out, the way AccuBattery works it out: the charge counter (µAh) moves with the percentage, so a stretch of 10 percent
 * of charging (or of draining) says how much the battery holds in all. Each stretch is one estimate; the middle one of the last twenty is shown.
 * Called with every sample the app takes; it needs no root.
 */
object BatteryLog {
    private fun p(c: Context) = c.getSharedPreferences("battery_log", Context.MODE_PRIVATE)
    private var lastCall = 0L

    fun sample(c: Context, charging: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastCall < 20_000) return
        lastCall = now
        val bm = c.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val counter = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        if (pct <= 0 || counter <= 0L || counter == Long.MIN_VALUE) return
        val s = p(c)
        val mode = if (charging) 1 else -1
        val m0 = s.getInt("mode", 0); val p0 = s.getInt("pct", -1); val c0 = s.getLong("counter", 0L)
        if (m0 != mode || p0 < 0) { s.edit().putInt("mode", mode).putInt("pct", pct).putLong("counter", counter).apply(); return }
        val dPct = (pct - p0) * mode
        if (dPct < 0) { s.edit().putInt("pct", pct).putLong("counter", counter).apply(); return }   // the percentage went the other way: start again here
        if (dPct < 10) return
        val dCount = (counter - c0) * mode
        s.edit().putInt("pct", pct).putLong("counter", counter).apply()
        if (dCount <= 0L) return
        val est = dCount * 100L / dPct
        val design = designUah(c)
        // a believable figure only: between 40 percent and 130 percent of the design capacity (when that is known), or 800 to 12000 mAh
        val ok = if (design > 0) est in (design * 4 / 10)..(design * 13 / 10) else est in 800_000L..12_000_000L
        if (!ok) return
        val list = (s.getString("est", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() } + est).takeLast(20)
        s.edit().putString("est", list.joinToString(",")).apply()
    }

    /** The middle one of the estimates in mAh and how many there are, or null while there is none. */
    fun estimate(c: Context): Pair<Long, Int>? {
        val list = p(c).getString("est", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }.sorted()
        if (list.isEmpty()) return null
        return list[list.size / 2] / 1000 to list.size
    }

    fun clear(c: Context) = p(c).edit().clear().apply()

    /**
     * The time-left model: how many percent an hour the phone loses (or gains), learnt from when the percentage really moved, smoothed over the past
     * (each new step counts a fifth). It does not jump with the current of the moment as the old estimate did.
     */
    fun rateSample(c: Context, pct: Int, charging: Boolean) {
        if (pct <= 0) return
        val s = p(c); val now = System.currentTimeMillis()
        val mode = if (charging) 1 else -1
        val m0 = s.getInt("r_mode", 0); val p0 = s.getInt("r_pct", -1); val t0 = s.getLong("r_t", 0L)
        if (m0 != mode || p0 < 0 || now - t0 > 6 * 3_600_000L || now < t0) { s.edit().putInt("r_mode", mode).putInt("r_pct", pct).putLong("r_t", now).apply(); return }
        if (pct == p0) return
        val d = (pct - p0) * mode
        if (d <= 0) { s.edit().putInt("r_pct", pct).putLong("r_t", now).apply(); return }
        val h = (now - t0) / 3_600_000.0
        s.edit().putInt("r_pct", pct).putLong("r_t", now).apply()
        if (h < 30.0 / 3600) return
        // charging slows down above 80 percent: those steps are kept apart so the time to full is right on both sides
        val key = if (charging) (if (p0 >= 80) "r_chg_hi" else "r_chg") else "r_dis"
        val rate = d / h
        if (rate !in .2..300.0) return
        val old = s.getFloat(key, 0f)
        s.edit().putFloat(key, if (old <= 0f) rate.toFloat() else (old * .8 + rate * .2).toFloat()).apply()
    }

    /** Minutes until empty (on battery) or full (charging) from the learnt rates; -1 while nothing is learnt yet. */
    fun minutesLeft(c: Context, pct: Int, charging: Boolean): Int {
        val s = p(c)
        if (!charging) { val r = s.getFloat("r_dis", 0f); return if (r > 0f) (pct / r * 60).toInt() else -1 }
        val lo = s.getFloat("r_chg", 0f); val hi = s.getFloat("r_chg_hi", 0f).takeIf { it > 0f } ?: (lo / 2.5f)
        if (lo <= 0f) return -1
        val below = (80 - pct).coerceAtLeast(0); val above = 100 - maxOf(pct, 80)
        return (below / lo * 60 + above / hi * 60).toInt()
    }

    /** The health the user typed in, in percent; null = none, the measured figure is shown. */
    fun manualPct(c: Context): Int? = p(c).getInt("manual_pct", -1).takeIf { it in 1..150 }

    fun setManualPct(c: Context, pct: Int?) {
        p(c).edit().apply { if (pct == null) remove("manual_pct") else putInt("manual_pct", pct) }.apply()
    }

    /** The health in percent from the measured capacity and the design capacity, or null while either is unknown. */
    fun measuredPct(c: Context): Int? {
        val est = estimate(c) ?: return null
        val design = designUah(c) / 1000
        return if (design > 0) (100 * est.first / design).toInt() else null
    }

    /** The capacity the battery had when new in µAh: the phone's own file, else the figure of the power profile, else 0. */
    fun designUah(c: Context): Long {
        runCatching { java.io.File("/sys/class/power_supply/battery/charge_full_design").readText().trim().toLong() }.getOrNull()?.takeIf { it > 0 }?.let { return it }
        return runCatching {
            val cls = Class.forName("com.android.internal.os.PowerProfile")
            val pp = cls.getConstructor(Context::class.java).newInstance(c)
            ((cls.getMethod("getBatteryCapacity").invoke(pp) as Number).toDouble() * 1000).toLong()
        }.getOrDefault(0L)
    }
}
