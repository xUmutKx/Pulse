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
    /** How high the house on a square is, and how much of the sky the ground there sees. */
    private val high = FloatArray(N * N)
    private val open = FloatArray(N * N) { 1f }
    private val x0 = cx - SIDE / 2
    private val y0 = cy - SIDE / 2
    private fun px(i: Int) = x0 + (i + .5f) * CELL
    private fun py(j: Int) = y0 + (j + .5f) * CELL

    /** Houses keep the light from what lies behind them. */
    fun houses(all: List<SBuilding>) {
        for (b in all) {
            val i0 = max(0, ((b.x0 - x0) / CELL).toInt()); val i1 = min(N - 1, ((b.x1 - x0) / CELL).toInt())
            val j0 = max(0, ((b.y0 - y0) / CELL).toInt()); val j1 = min(N - 1, ((b.y1 - y0) / CELL).toInt())
            for (j in j0..j1) for (i in i0..i1) if (b.has(px(i), py(j))) { shut[j * N + i] = true; high[j * N + i] = max(high[j * N + i], b.height) }
        }
        sky()
    }

    /** In narrow streets and yards less of the sky is seen: looked for in eight directions, as far as houses still matter. */
    private fun sky() {
        for (j in 1 until N - 1) for (i in 1 until N - 1) { val o = j * N + i; if (shut[o]) continue
            var sum = 0f
            for (d in 0 until 8) { val dx = DX[d]; val dy = DY[d]; val l = if (d % 2 == 0) CELL else CELL * 1.4142f; var t = 0f
                for (s in STEPS) { val u = i + dx * s; val v = j + dy * s; if (u < 0 || v < 0 || u >= N || v >= N) break; val h = high[v * N + u]; if (h > 0f) t = max(t, h / (s * l - CELL * .4f)) }
                sum += 1f / (1f + t * t) }
            open[o] = sum / 8 }
        // a wall is lit as the ground before it
        val was = shut.copyOf(); val told = ArrayList<Int>(); for (pass in 0..1) { told.clear(); for (j in 1 until N - 1) for (i in 1 until N - 1) { val o = j * N + i; if (!was[o]) continue; var n = 0; var t = 0f; for (d in 0 until 8) { val q = o + DY[d] * N + DX[d]; if (!was[q]) { n++; t += open[q] } }; if (n > 0) { open[o] = t / n; told += o } }; for (o in told) was[o] = false }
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

    /** The picture as it goes to the graphics chip: roots, so that the dark keeps its steps; the fourth part of it is the open sky. */
    fun bytes(): ByteArray {
        val o = ByteArray(N * N * 4)
        for (j in 0 until N) for (i in 0 until N) { val edge = i == 0 || j == 0 || i == N - 1 || j == N - 1
            for (c in 0..2) o[(j * N + i) * 4 + c] = if (edge) 0 else (sqrt(min(1f, a[(j * N + i) * 3 + c] / 2f)) * 255f).toInt().toByte()
            o[(j * N + i) * 4 + 3] = if (edge) -1 else (open[j * N + i] * 255f).toInt().coerceIn(0, 255).toByte() }
        return o
    }

    companion object { const val N = 256; const val CELL = 1.5f; const val SIDE = N * CELL; private val DX = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1); private val DY = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1); private val STEPS = intArrayOf(1, 2, 3, 4, 6, 8, 11, 15, 20, 27)
        /** No lamps, and the sky open everywhere. */
        fun none() = ByteArray(N * N * 4) { if (it % 4 == 3) -1 else 0 } }
}
