package com.umutk.pulse.extras.maps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.hypot

/** A scooter hired in the street: unlocked for [OPEN], then so much for the time; its battery goes down with the way. It stays where it was left and can be taken again. */
internal class StreetHire {
    /** One is under the feet now. */ var on by mutableStateOf(false); private set
    /** Its battery in hundredths, the price so far, the seconds and metres of this ride. */
    var charge by mutableIntStateOf(100); private set; var due by mutableIntStateOf(0); private set; var secs by mutableIntStateOf(0); private set; var metres by mutableIntStateOf(0); private set
    /** Where the player left theirs: x, y, which way it looks, its battery. */ @Volatile var left: List<FloatArray> = emptyList(); private set
    /** The one that was chosen on the telephone, for the little map. */ @Volatile var want: FloatArray? = null
    private var time = 0f; private var way = 0f; private var paid = 0; private var full = 100f

    /** Those that stand round [x], [y], the nearest first. */
    fun near(w: SWorld?, x: Float, y: Float, reach: Float): List<FloatArray> = (left + w?.hires.orEmpty()).filter { abs(it[0] - x) < reach && abs(it[1] - y) < reach && hypot(it[0] - x, it[1] - y) < reach }.sortedBy { hypot(it[0] - x, it[1] - y) }
    /** What is in its battery; the same one always shows the same. */
    fun battery(q: FloatArray) = if (q.size > 3) q[3].toInt() else 46 + StreetShapes.mix((q[0] * 7).toInt(), (q[1] * 7).toInt()) % 54

    fun start(q: FloatArray?, price: Int) { full = (q?.let { battery(it) } ?: 100).toFloat(); if (q != null) left = left.filter { it !== q }; on = true; want = null; time = 0f; way = 0f; paid = 1; charge = full.toInt(); due = price; secs = 0; metres = 0 }
    /** [v] metres a second for [dt]; [pay] takes the money. False when the ride is over: nothing left in the battery or the purse. */
    fun step(v: Float, dt: Float, pay: (Int) -> Boolean): Boolean { time += dt; way += v * dt; if (time.toInt() != secs) secs = time.toInt(); if (way.toInt() / 10 * 10 != metres) metres = way.toInt() / 10 * 10; val c = (full - way / 90f).toInt().coerceAtLeast(0); if (c != charge) charge = c
        if (time > paid * EACH) { paid++; if (!pay(1)) return false; due++ }; return c > 0 }
    fun stop(x: Float, y: Float, head: Float, stays: Boolean) { on = false; if (stays && charge > 0) left = (listOf(floatArrayOf(x, y, head, charge.toFloat())) + left).take(8) }

    companion object { const val OPEN = 5; /** For one that is brought to the player. */ const val BROUGHT = 15; /** Seconds one lira lasts. */ const val EACH = 12f }
}
