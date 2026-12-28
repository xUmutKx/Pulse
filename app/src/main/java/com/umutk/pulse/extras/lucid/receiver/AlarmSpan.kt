package com.umutk.pulse.extras.lucid.receiver

import com.umutk.pulse.extras.lucid.data.AlarmEntity
import java.util.Calendar

/** An alarm that rings again and again between two times of the day ("06:30 to 23:30, every 30 minutes") as one entry of the list. An end before the start is on the next day. */
object AlarmSpan {
    val STEPS = listOf(0, 5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240)

    fun on(a: AlarmEntity) = a.everyMinutes > 0

    /** Minutes from the first ring to the end. */
    private fun length(a: AlarmEntity): Int = length(a.hour * 60 + a.minute, a.untilMinute)
    private fun length(start: Int, until: Int): Int = if (until < 0) 0 else ((until - start) % 1440 + 1440) % 1440
    /** How many rings one day has. */
    fun rings(start: Int, until: Int, every: Int): Int = if (every <= 0) 1 else length(start, until) / every + 1

    /** The first ring after [after]; 0 when a one-time span of a chosen day is over. The days are those the span starts on. */
    fun next(a: AlarmEntity, after: Long = System.currentTimeMillis()): Long {
        val days = a.daysOfWeek; val start = a.hour * 60 + a.minute; val count = length(a) / a.everyMinutes
        val dated = days.isEmpty() && a.onDate > 0L
        // yesterday's span may still go on past midnight
        for (d in (if (dated) 0..0 else -1..(if (days.isEmpty()) 8 else 7 * a.weekInterval.coerceIn(1, 52) + 8))) {
            val day = Calendar.getInstance().apply { timeInMillis = if (dated) a.onDate else after; set(Calendar.HOUR_OF_DAY, 12); add(Calendar.DAY_OF_YEAR, d) }
            if (days.isNotEmpty() && (day.get(Calendar.DAY_OF_WEEK) !in days || !AlarmScheduler.weekActive(java.time.LocalDate.of(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH)), a.weekInterval, a.anchorWeekStartEpochDay))) continue
            for (k in 0..count) {
                val m = start + k * a.everyMinutes
                val t = (day.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, m / 1440); set(Calendar.HOUR_OF_DAY, m % 1440 / 60); set(Calendar.MINUTE, m % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                if (t > after) return t
            }
        }
        return 0L
    }


    /** Is [at] the first ring of a day's span? */
    fun first(a: AlarmEntity, at: Long): Boolean = Calendar.getInstance().apply { timeInMillis = at }.let { it.get(Calendar.HOUR_OF_DAY) == a.hour && it.get(Calendar.MINUTE) == a.minute }

    /** A span without days ends with its last ring of the day. */
    fun over(a: AlarmEntity, now: Long = System.currentTimeMillis()): Boolean {
        if (a.daysOfWeek.isNotEmpty()) return false
        if (a.onDate > 0L) return next(a, now) == 0L
        val c = Calendar.getInstance().apply { timeInMillis = now }; val gone = length(a.hour * 60 + a.minute, c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
        return gone + a.everyMinutes - gone % a.everyMinutes > length(a)
    }
}
