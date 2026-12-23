package com.umutk.pulse.extras.maps

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** How the street lies in the light of its own lamps at night: one small picture seen from above, laid over ground and walls alike. */
internal class SGlow(val cx: Float, val cy: Float) {
    private val a = FloatArray(N * N * 3)
    private val shut = BooleanArray(N * N)
    private val x0 = cx - SIDE / 2
    private val y0 = cy - SIDE / 2
    private fun px(i: Int) = x0 + (i + .5f) * CELL
    private fun py(j: Int) = y0 + (j + .5f) * CELL

    /** Houses keep the light from what lies behind them. */
    fun houses(all: List<SBuilding>) {
        for (b in all) {
            val i0 = max(0, ((b.x0 - x0) / CELL).toInt()); val i1 = min(N - 1, ((b.x1 - x0) / CELL).toInt())
            val j0 = max(0, ((b.y0 - y0) / CELL).toInt()); val j1 = min(N - 1, ((b.y1 - y0) / CELL).toInt())
            for (j in j0..j1) for (i in i0..i1) if (b.has(px(i), py(j))) shut[j * N + i] = true
        }
    }

    /** A light at [x],[y] that reaches [r] metres, of the colour [c]. */
    fun add(x: Float, y: Float, r: Float, c: Int, power: Float) {
        val i0 = max(0, floor((x - r - x0) / CELL).toInt()); val i1 = min(N - 1, floor((x + r - x0) / CELL).toInt())
        val j0 = max(0, floor((y - r - y0) / CELL).toInt()); val j1 = min(N - 1, floor((y + r - y0) / CELL).toInt())
        val cr = (c shr 16 and 255) / 255f * power; val cg = (c shr 8 and 255) / 255f * power; val cb = (c and 255) / 255f * power
        for (j in j0..j1) for (i in i0..i1) {
            val dx = px(i) - x; val dy = py(j) - y; val d = hypot(dx, dy)
            if (d >= r) continue
            // the last two steps are left out, so that a wall that faces the lamp is lit
            val n = (d / CELL).toInt() - 2; var free = true
            for (s in 1..n) { val t = s / (n + 2f); val u = floor((x + dx * t - x0) / CELL).toInt(); val v = floor((y + dy * t - y0) / CELL).toInt(); if (u in 0 until N && v in 0 until N && shut[v * N + u]) { free = false; break } }
            if (!free) continue
            val f = 1f - d / r; val k = f * f * (.35f + .65f * exp(-d * d / (r * r * .12f))); val o = (j * N + i) * 3
            a[o] += cr * k; a[o + 1] += cg * k; a[o + 2] += cb * k
        }
    }

    fun lit(x: Float, y: Float): Boolean { val i = floor((x - x0) / CELL).toInt(); val j = floor((y - y0) / CELL).toInt(); return i !in 0 until N || j !in 0 until N || a[(j * N + i) * 3] > .1f }

    /** The picture as it goes to the graphics chip: roots, so that the dark keeps its steps. */
    fun bytes(): ByteArray {
        val o = ByteArray(N * N * 4)
        for (j in 0 until N) for (i in 0 until N) { val edge = i == 0 || j == 0 || i == N - 1 || j == N - 1
            for (c in 0..2) o[(j * N + i) * 4 + c] = if (edge) 0 else (sqrt(min(1f, a[(j * N + i) * 3 + c] / 2f)) * 255f).toInt().toByte()
            o[(j * N + i) * 4 + 3] = -1 }
        return o
    }

    companion object { const val N = 256; const val CELL = 1.5f; const val SIDE = N * CELL }
}
