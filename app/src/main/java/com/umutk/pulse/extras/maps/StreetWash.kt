package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Washing on a line: every piece cut as it is worn, pegged as one pegs it, in folds, and moving softly in the wind from the pegs down. */
internal object StreetWash {
    private val mix = StreetShapes::mix
    private val GAY = intArrayOf(0xF1EEE6, 0xE9E6DC, 0x5D7FA6, 0xA9554F, 0xD9BC7A, 0x7E9A86, 0x2E3440, 0xC9D3DA, 0x8A6E8E, 0xD98E6A, 0x44566E, 0xE8D9C6)
    private val PEG = intArrayOf(0xC79A5E, 0xC79A5E, 0x3A7AC0, 0xD0463A, 0x46A060, 0xE8C040)

    /** One hanging piece of cloth between two edges, [a0]..[a1] above and [b0]..[b1] below; [from] is how far its upper edge already hangs under the line. */
    private fun SKit.cloth(a0: Float, a1: Float, z0: Float, b0: Float, b1: Float, z1: Float, from: Float, c: Int, s: Int, band: Int = -1) { val rows = max(2, ((z0 - z1) / .14f).toInt()).coerceAtMost(7); val cols = max(2, ((a1 - a0) / .075f).toInt()).coerceAtMost(16); val p1 = s % 63 / 10f; val deep = .010f + s / 7 % 10 * .0016f
        fun e(a: Float, down: Float): Float { val t = (down * 2.2f).coerceAtMost(1f); return deep * (.35f + t) * (sin(a * 31f + p1 + down * 1.7f) + .6f * sin(a * 17f - p1 * 2f - down * 2.3f)) }
        fun at(i: Int, j: Int): FloatArray { val v = j / rows.toFloat(); val u = i / cols.toFloat(); val l = a0 + (b0 - a0) * v; val r = a1 + (b1 - a1) * v; val a = l + (r - l) * u; val down = from + (z0 - z1) * v; val sag = if (from == 0f && j == 0) .012f * sin(u * PI.toFloat()) else 0f; return floatArrayOf(a, e(a, down), z0 + (z1 - z0) * v - sag, down) }
        fun put(q: FloatArray, side: Float) { val h = .012f; val d = (e(q[0] + h, q[3]) - e(q[0] - h, q[3])) / (2 * h); val l = kotlin.math.sqrt(1f + d * d); val na = -d / l * side; val ne = side / l; m.v(x(q[0], q[1]), y(q[0], q[1]), z + q[2], ux * na - uy * ne, uy * na + ux * ne, 0f, now, q[0], q[3], K.WASH) }
        for (j in 0 until rows) { now = if (band >= 0 && (j == rows - 1 || j == rows - 2 && rows > 4)) band else c; for (i in 0 until cols) { val q0 = at(i, j); val q1 = at(i + 1, j); val q2 = at(i + 1, j + 1); val q3 = at(i, j + 1); for (o in arrayOf(q3, q2, q1, q3, q1, q0)) put(o, -1f); for (o in arrayOf(q3, q0, q1, q3, q1, q2)) put(o, 1f) } } }
    private var now = 0
    private fun SKit.peg(a: Float, h: Float, s: Int) { for (e in floatArrayOf(-.009f, .009f)) box(a, e, .012f, .010f, h - .045f, h + .028f, PEG[s % PEG.size], K.WOOD) }

    /** A piece at [a] of the line at height [h]; returns how wide it is. */
    fun piece(k: SKit, a: Float, h: Float, s: Int): Float { val c = GAY[s / 11 % GAY.size]; val z = h - .012f; return with(k) { when (s % 9) {
        // a shirt by its hem, the sleeves hanging past the shoulders
        0, 1 -> { val w = .46f; val b = z - .60f; cloth(a, a + w, z, a + .01f, a + w - .01f, z - .44f, 0f, c, s); cloth(a + .01f, a + w - .01f, z - .44f, a + .07f, a + w - .07f, b, .44f, c, s); val l = if (s / 5 % 2 == 0) .26f else .56f; cloth(a - .03f, a + .11f, z - .46f, a - .06f, a + .05f, z - .46f - l, .46f, c, s + 3); cloth(a + w - .11f, a + w + .03f, z - .46f, a + w - .05f, a + w + .06f, z - .46f - l, .46f, c, s + 5); peg(a + .04f, h, s); peg(a + w - .04f, h, s + 1); w + .12f }
        // trousers by the waist
        2, 3 -> { val d = intArrayOf(0x33475E, 0x4A6078, 0x2B2E34, 0x9A8A6E)[s / 11 % 4]; val w = .40f; cloth(a, a + w, z, a - .01f, a + w + .01f, z - .26f, 0f, d, s); for (i in 0..1) cloth(a - .01f + i * .215f, a + .20f + i * .215f, z - .26f, a + .01f + i * .215f, a + .175f + i * .215f, z - .98f, .26f, d, s + i); peg(a + .03f, h, s); peg(a + w - .03f, h, s); w + .08f }
        // a towel with a woven band
        4 -> { val w = .48f; cloth(a, a + w, z, a, a + w, z - .84f, 0f, c, s, StreetWorld.shade(c, .72f)); peg(a + .03f, h, s); peg(a + w - .03f, h, s); w + .06f }
        // a sheet laid over the line
        5 -> { val w = 1.35f; val d = if (c == 0x2E3440) 0xF1EEE6 else c; cloth(a, a + w, z + .012f, a, a + w, z - .92f, 0f, d, s); k.at(0f, .02f).cloth(a, a + w, z + .012f, a + .02f, a + w - .02f, z - .55f, 0f, StreetWorld.shade(d, .96f), s + 4); for (i in 0..3) peg(a + .06f + i * (w - .12f) / 3, h, s + i); w + .08f }
        // socks, two and two
        6 -> { val d = if (s / 13 % 2 == 0) 0x2E3440 else c; for (i in 0..1) { val o = a + i * .13f; cloth(o, o + .085f, z, o + .005f, o + .082f, z - .24f, 0f, d, s + i); cloth(o + .004f, o + .15f, z - .20f, o + .01f, o + .155f, z - .275f, .20f, d, s + i); peg(o + .04f, h, s + i) }; .34f }
        // a frock by its shoulders
        7 -> { cloth(a + .06f, a + .34f, z, a + .05f, a + .35f, z - .36f, 0f, c, s); cloth(a + .05f, a + .35f, z - .36f, a - .10f, a + .50f, z - .95f, .36f, c, s + 2); peg(a + .09f, h, s); peg(a + .31f, h, s); .56f }
        // a pillow case and a small thing beside it
        else -> { cloth(a, a + .50f, z, a, a + .50f, z - .68f, 0f, if (c == 0x2E3440) 0xE8D9C6 else c, s); peg(a + .03f, h, s); peg(a + .47f, h, s); .56f } } } }
    /** As much as goes on a line from [a0] to [a1] at height [h]; [low] keeps to what is short. */
    fun fill(k: SKit, a0: Float, a1: Float, h: Float, s: Int, low: Boolean = false) { var a = a0; var i = 0; while (i < 14) { var q = mix(s, i * 7 + 1); if (low && q % 9 in setOf(2, 3, 5, 7)) q += if (q % 9 == 5) 1 else 3; val w = when (q % 9) { 5 -> 1.43f; 0, 1 -> .58f; 7, 8 -> .56f; 4 -> .54f; 6 -> .34f; else -> .48f }; if (a + w > a1) { i++; if (a1 - a < .34f) break; continue }; if (mix(s, i) % 8 == 0) a += .22f; if (a + w <= a1) a += piece(k, a, h, q); i++ } }
    /** A line between two points, hanging a little. */
    fun line(m: SMesh, x0: Float, y0: Float, x1: Float, y1: Float, z: Float) { val n = 6; for (i in 0 until n) { val t0 = i / n.toFloat(); val t1 = (i + 1) / n.toFloat(); fun g(t: Float): Float { return z - .05f * 4f * t * (1f - t) + .05f }; m.limb(x0 + (x1 - x0) * t0, y0 + (y1 - y0) * t0, g(t0), x0 + (x1 - x0) * t1, y0 + (y1 - y0) * t1, g(t1), .004f, .004f, .004f, .004f, 4, 0xDADDE0, K.PLASTER, false) } }
}
