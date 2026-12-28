package com.umutk.pulse.extras.lucid.receiver

import android.content.Context
import com.umutk.pulse.extras.lucid.data.AppDatabase

/**
 * "Turn back on for Friday": a repeating alarm that was switched off for its next ring and is switched on again keeps that one ring skipped.
 * The moment of the skipped ring is kept with the alarm itself (the "skipRingAt" of its data, written in the same file as its on/off state, so the two can never part);
 * scheduling and the countdown move past it, and it clears itself once that moment is over.
 */
object AlarmSkip {
    fun set(c: Context, id: Int, at: Long) { AppDatabase.getDatabase(c).editAlarms { l -> l.map { if (it.id == id && it.skipRingAt != at) it.copy(skipRingAt = at) else it } } }
    fun clear(c: Context, id: Int) = set(c, id, 0L)
    fun get(c: Context, id: Int): Long = AppDatabase.getDatabase(c).alarms.value.firstOrNull { it.id == id }?.skipRingAt ?: 0L
}
