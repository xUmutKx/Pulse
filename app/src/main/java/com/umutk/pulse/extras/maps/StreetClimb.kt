package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A tower one can go up: a stair winds along the inside of its wall from the [foot] to the [top], where doors lead out to the gallery. In the frame of its mark:
 *  the middle [cx], [cy], the room's radius [r], the wall's outer one [out] (and [outTop] where the gallery is), the gallery's edge [rim]; [door]: which way the way in looks, radians. */
internal class SClimb(val cx: Float, val cy: Float, val r: Float, val out: Float, val foot: Float, val top: Float, val outTop: Float, val rim: Float, val door: Float, val c: Int = 0xCFC4AE) {
    val band = min(1.5f, r * .55f)
    /** How much one rises in a turn: as steep as a stair may be, but room for a head under the next turn. */
    val rise = (2f * PI.toFloat() * (r - band / 2) * .62f).coerceIn(2.7f, 7f)
    private val hole = (2.2f / rise * TAU).coerceAtMost(4.6f)
    private fun turn(a: Float): Float { var t = a - door - .6f; while (t < 0) t += TAU; while (t >= TAU) t -= TAU; return t }
    /** The end of the stair, as an angle from its beginning. */
    private val end = ((top - foot) / rise * TAU).let { it - (it / TAU).toInt() * TAU }
    /** What one stands on at a place and height, all in the mark's own measure; far below when nothing is there. */
    fun floor(lx: Float, ly: Float, z: Float): Float { val x = lx - cx; val y = ly - cy; val d = hypot(x, y); val up = z + .6f; var h = -1e6f
        if (d < r + .02f) { if (foot <= up) h = foot; if (d > r - band - .1f) { val t = turn(atan2(y, x)); var k = 0; while (true) { val q = foot + rise * (t / TAU + k); if (q > top + .02f || q > up) break; h = max(h, q); k++ } }
            if (top <= up && !(d > r - band - .1f && gap(turn(atan2(y, x))))) h = max(h, top) }
        else if (d < out + .05f && z < foot + 2.5f) h = if (foot <= up) foot else h
        else if (d < rim + .1f && top <= up) h = top
        else { val dx = x * cos(door) + y * sin(door); val lat = abs(-x * sin(door) + y * cos(door)); if (dx > 0 && lat < 1.5f && d < out + 9f) { val q = foot - (d - out - .8f).coerceAtLeast(0f) * .55f; if (q <= up) h = q } }
        if (d in r..(out + .05f) && z > top - .7f) h = top
        return h }
    /** Whether the stair comes up through the topmost floor at this angle. */
    private fun gap(t: Float): Boolean { var b = end - t; while (b < 0) b += TAU; return b in .03f..hole }
    /** Keeps a body of radius [q] at o, high up, inside the wall or on the gallery. */
    fun keep(o: FloatArray, z: Float, q: Float) { val x = o[0] - cx; val y = o[1] - cy; val d = hypot(x, y); if (d < .01f) return; val upper = z > top - .7f; val wall = if (upper) outTop else out; if (d > max(rim, out) + 1f) return
        val open = if (upper) min(abs(x), abs(y)) < .7f else false; var n = d; if (!open) { val mid = (r + wall) / 2; if (d < mid) n = min(d, r - q) else if (d < wall + q) n = wall + q }; if (upper && n > rim - q) n = rim - q; if (n != d) { o[0] = cx + x / d * n; o[1] = cy + y / d * n } }
    /** Whether the eye may stand at a place when the body is at (bx, by). */
    fun sees(bx: Float, by: Float, ex: Float, ey: Float): Boolean { val b = hypot(bx - cx, by - cy); val e = hypot(ex - cx, ey - cy); return if (b < (r + min(out, outTop)) / 2) e < r - .2f else e > min(out, outTop) + .15f }
    fun near(lx: Float, ly: Float) = hypot(lx - cx, ly - cy) < max(rim, out) + 1.2f
    /** The walls on the ground, as pieces with a gap at the door. */
    fun walls(add: (Float, Float, Float, Float) -> Unit) { val n = 20; val g = .8f; for (q in floatArrayOf(r, out)) { val w = g / q; val span = TAU - 2 * w; for (i in 0 until n) { val a = door + w + span * i / n; val b = door + w + span * (i + 1) / n; add(cx + cos(a) * q, cy + sin(a) * q, cx + cos(b) * q, cy + sin(b) * q) } }
        for (e in floatArrayOf(-g, g)) { val a = door + e / r; val b = door + e / out; add(cx + cos(a) * r, cy + sin(a) * r, cx + cos(b) * out, cy + sin(b) * out) } }
    /** All of it that is seen from inside, and the dark of the open doors. */
    fun draw(k: MarkMaker) { val m = k.m; val n = 24; val high = top + 2.9f
        fun ring(q: Float, z0: Float, z1: Float, col: Int, kd: Float) { for (i in 0 until n) { val a = i * TAU / n; val b = (i + 1) * TAU / n; m.quad(cx + cos(b) * q, cy + sin(b) * q, z0, cx + cos(a) * q, cy + sin(a) * q, z0, cx + cos(a) * q, cy + sin(a) * q, z1, cx + cos(b) * q, cy + sin(b) * q, z1, col, kd, 0f, 0f, TAU * q / n, z1 - z0) } }
        var z = foot; while (z < high) { val z1 = min(high, z + 6f); ring(r, z, z1, c, K.ASHLAR); z = z1 }
        fun disc(q: Float, zz: Float, col: Int, kd: Float, up: Boolean, skip: Boolean) { val g = 48; for (i in 0 until g) { val a = i * TAU / g; val b = (i + 1) * TAU / g; val s = if (skip && gap(turn((a + b) / 2))) r - band else q; val p = if (up) floatArrayOf(a, b) else floatArrayOf(b, a); m.v(cx, cy, zz, 0f, 0f, if (up) 1f else -1f, col, 0f, 0f, kd); for (t in p) m.v(cx + cos(t) * s, cy + sin(t) * s, zz, 0f, 0f, if (up) 1f else -1f, col, cos(t) * s, sin(t) * s, kd) } }
        disc(r, foot, 0xB4A88F, K.SLAB, true, false); disc(r, top, 0x8A6A48, K.WOOD, true, true); disc(r, top - .22f, 0x6E5238, K.WOOD, false, true); disc(r, high, 0xE4DCC8, K.PLASTER, false, false)
        // the steps, a rail on their inner side, a lamp at every half turn, light through narrow windows
        val steps = ((top - foot) / .24f).toInt(); for (i in 0 until steps) { val h = (top - foot) / steps; val a = door + .6f + (i + .5f) * h / rise * TAU; val w = h / rise * TAU * (r - band / 2) * 1.12f; val zz = foot + (i + 1) * h; m.block(cx + cos(a) * (r - band / 2), cy + sin(a) * (r - band / 2), cos(a), sin(a), band, w, zz - .3f, zz, 0xC2B598, K.SLAB)
            if (i % 3 == 0) { val q = r - band + .06f; val b = a + 3 * h / rise * TAU; m.post(cx + cos(a) * q, cy + sin(a) * q, .022f, zz, zz + .95f, 0x2A2D30, K.FLAT, 5); if (i + 3 < steps) m.limb(cx + cos(a) * q, cy + sin(a) * q, zz + .95f, cx + cos(b) * q, cy + sin(b) * q, zz + .95f + 3 * h, .03f, .03f, .03f, .03f, 5, 0x6A4A30, K.WOOD, false) }
            if (i % 16 == 8) { m.ball(cx + cos(a) * (r - .16f), cy + sin(a) * (r - .16f), zz + 2.3f, .13f, .13f, .17f, 0xFFE2A8, K.GLOW, 8, 5); val b = a + .5f; m.quad(cx + cos(b + .06f) * (r - .04f), cy + sin(b + .06f) * (r - .04f), zz + 1.3f, cx + cos(b - .06f) * (r - .04f), cy + sin(b - .06f) * (r - .04f), zz + 1.3f, cx + cos(b - .06f) * (r - .04f), cy + sin(b - .06f) * (r - .04f), zz + 2.8f, cx + cos(b + .06f) * (r - .04f), cy + sin(b + .06f) * (r - .04f), zz + 2.8f, 0xD6E6F0, K.GLOW) } }
        // doorways: seen from outside and from inside
        fun way(a: Float, q: Float, zz: Float, inward: Boolean, col: Int, kd: Float) { val s = if (inward) -1f else 1f; val x = cx + cos(a) * q; val y = cy + sin(a) * q; val tx = -sin(a) * .72f * s; val ty = cos(a) * .72f * s; val nx = cos(a) * .1f * s; val ny = sin(a) * .1f * s; m.quad(x - tx + nx, y - ty + ny, zz, x + tx + nx, y + ty + ny, zz, x + tx + nx, y + ty + ny, zz + 2.4f, x - tx + nx, y - ty + ny, zz + 2.4f, col, kd); m.block(x + nx * 1.6f, y + ny * 1.6f, -sin(a), cos(a), 1.9f, .2f, zz + 2.4f, zz + 2.65f, MarkMaker.PALE, K.MARBLE); for (e in floatArrayOf(-1.25f, 1.25f)) m.block(x + tx * e + nx, y + ty * e + ny, -sin(a), cos(a), .24f, .2f, zz, zz + 2.4f, MarkMaker.PALE, K.MARBLE) }
        way(door, r, foot, true, 0xDDE8F0, K.GLOW); way(door, out, foot, false, 0x120E0A, K.FLAT); for (i in 0..3) { val a = i * PI.toFloat() / 2; way(a, r, top, true, 0xDDE8F0, K.GLOW); way(a, outTop, top, false, 0x120E0A, K.FLAT) } }
    private companion object { const val TAU = 6.2831853f }
}

/** What one can stand on over the ground: level or sloping plates (middle, the way they lie, half sides, the height at both ends along it). */
internal class SPlates { private val grid = HashMap<Long, ArrayList<FloatArray>>(); var n = 0; private set
    private fun key(x: Int, y: Int) = (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL); private fun cell(v: Float) = kotlin.math.floor(v / 16).toInt()
    fun add(x: Float, y: Float, ux: Float, uy: Float, hx: Float, hy: Float, z0: Float, z1: Float = z0) { val p = floatArrayOf(x, y, ux, uy, hx, hy, z0, z1); n++; val e = hypot(hx, hy); for (i in cell(x - e)..cell(x + e)) for (j in cell(y - e)..cell(y + e)) grid.getOrPut(key(i, j)) { ArrayList() } += p }
    fun all() = grid.values.flatten().distinct()
    /** The highest one under a foot at [z] that may step up a little; 0 is the ground. */
    fun under(x: Float, y: Float, z: Float): Float { var h = 0f; val l = grid[key(cell(x), cell(y))] ?: return h; for (p in l) { val dx = x - p[0]; val dy = y - p[1]; val u = dx * p[2] + dy * p[3]; val v = dx * p[3] - dy * p[2]; if (abs(u) > p[4] || abs(v) > p[5]) continue; val q = p[6] + (p[7] - p[6]) * (u + p[4]) / (2 * p[4]); if (q <= z + .6f && q > h) h = q }; return h }
}
