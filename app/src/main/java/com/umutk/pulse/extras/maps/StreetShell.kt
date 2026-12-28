package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The empty room: floor, walls with their openings, ceiling, the ways out. What stands in it is told to [stands], so the floor, laid last, is darker
 * under and beside it, and in the corners.
 */
internal class SShell(val w: Float, val d: Float, val high: Float, /** Colour, kind and style of the walls. */ val wall: Triple<Int, Float, Int>, val floor: Pair<Int, Float>, val level: Int, val floors: Int, /** Boards along the foot of the walls. */ val skirt: Int = 0xF4F1EA) {
    val m = SMesh(1 shl 16)
    val q = SWalls()
    val panes = ArrayList<Float>()
    val stands = ArrayList<FloatArray>()
    val lift = floors > 1
    /** Doorways of a common width: the hinge, 1 when the wall runs along x, how far open, how wide. */ val doors = ArrayList<FloatArray>()
    /** Where the floor (or the ceiling) is left open for stairs: x0, x1, y0, y1. */ var pit: FloatArray? = null; var hatch: FloatArray? = null
    val lx = w - 1.1f
    /** The lower part of the walls in a colour that can be wiped, with a stripe over it; none when below 0. */ var dado = -1; var stripe = 0; /** How high that part goes and what it is made of. */ var dadoTop = 1.08f; var dadoKind = K.PANEL
    val dark = 0x2B2E32

    /** How much of the lamps' light reaches a place [a] from one wall and [b] from the next. */
    private fun soft(a: Float): Float { val t = (a / .9f).coerceIn(0f, 1f); return .78f + .22f * t * (2 - t) }
    private fun lay(x0: Float, y0: Float, z0: Float, ux: Float, uy: Float, uz: Float, vx: Float, vy: Float, vz: Float, lu: Float, lv: Float, step: Float, c: Int, k: Float, u0: Float, v0: Float, light: (Float, Float) -> Float) {
        val nu = max(1, (lu / step + .5f).toInt()); val nv = max(1, (lv / step + .5f).toInt()); val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx
        val col = Array(nu + 1) { i -> IntArray(nv + 1) { j -> StreetWorld.shade(c, light(lu * i / nu, lv * j / nv)) } }
        fun p(i: Int, j: Int) { val a = lu * i / nu; val b = lv * j / nv; m.v(x0 + ux * a + vx * b, y0 + uy * a + vy * b, z0 + uz * a + vz * b, nx, ny, nz, col[i][j], u0 + a, v0 + b, k) }
        for (i in 0 until nu) for (j in 0 until nv) { p(i, j); p(i + 1, j); p(i + 1, j + 1); p(i, j); p(i + 1, j + 1); p(i, j + 1) }
    }
    /** A piece of wall from one ground point to another, looking to the right of its way as [SMesh.wall] does. */
    fun side(x0: Float, y0: Float, x1: Float, y1: Float, z0: Float, z1: Float, s: Triple<Int, Float, Int> = wall) {
        val l = abs(x1 - x0) + abs(y1 - y0); if (l < .02f || z1 - z0 < .02f) return; m.style = s.third
        val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val along = x0 * ux + y0 * uy
        lay(x0, y0, z0, ux, uy, 0f, 0f, 0f, 1f, l, z1 - z0, if (w * d > 500f) 1.6f else .8f, s.first, s.second, along, z0) { a, b -> val x = x0 + ux * a; val y = y0 + uy * a; val e = if (abs(ux) > .5f) min(x, w - x) else min(y, d - y); min(soft(e + .1f), min(soft(z0 + b + .25f), soft(high - z0 - b + .15f))) }
        m.style = 255; if (dado >= 0 && dadoTop > 1.5f && z0 < dadoTop) { val o = .008f; val t = min(z1, dadoTop); m.wall(x0 + uy * o, y0 - ux * o, x1 + uy * o, y1 - ux * o, z0, t, dado, dadoKind, 0f, l * .6f, z0 * .6f, t * .6f); /* the joints between the boards */ val p = 1.25f; var a = if (l > p * 1.5f) p - along.mod(p) else 9e9f; while (a < l - .1f) { val gx = x0 + ux * a; val gy = y0 + uy * a; m.wall(gx - ux * .008f + uy * .012f, gy - uy * .008f - ux * .012f, gx + ux * .008f + uy * .012f, gy + uy * .008f - ux * .012f, z0, t, stripe, K.PLASTER); a += p }; for (z in floatArrayOf(.72f, 1.62f, dadoTop - .015f)) if (z in z0..z1) m.wall(x0 + uy * .012f, y0 - ux * .012f, x1 + uy * .012f, y1 - ux * .012f, z - .008f, z + .008f, stripe, K.PLASTER) } else if (dado >= 0 && dadoTop < 1.5f && z0 < 1.1f && z1 > .3f) { val o = .008f; m.wall(x0 + uy * o, y0 - ux * o, x1 + uy * o, y1 - ux * o, z0, min(z1, 1.08f), dado, K.PANEL, 0f, l, z0, 1.08f); if (z1 > 1.13f) m.wall(x0 + uy * o, y0 - ux * o, x1 + uy * o, y1 - ux * o, 1.08f, 1.13f, stripe, K.PANEL, 0f, l, 0f, .05f) }; if (z0 == 0f && skirt >= 0) m.box((x0 + x1) / 2, (y0 + y1) / 2, if (abs(ux) > .5f) l else .05f, if (abs(ux) > .5f) .05f else l, 0f, .1f, skirt)
    }
    /** A window from [a] to [e] on the wall at [f], the street beyond it. */
    fun window(alongX: Boolean, f: Float, a: Float, e: Float, z0: Float, z1: Float, inward: Float, drapes: Int = -1, bars: Int = 0xF7F6F2) {
        fun bx(p0: Float, p1: Float, o0: Float, o1: Float, za: Float, zb: Float, c: Int, k: Float = 0f) { val pc = (p0 + p1) / 2; val oc = f + inward * (o0 + o1) / 2; if (alongX) m.box(pc, oc, p1 - p0, abs(o1 - o0), za, zb, c, k) else m.box(oc, pc, abs(o1 - o0), p1 - p0, za, zb, c, k) }
        panes += listOf(if (alongX) 1f else 0f, f, a, e, z0, z1); val o = f - inward * .12f
        if (alongX) m.wall(a, o, e, o, z0, z1, 0xFFFFFF, K.WINDOW) else m.wall(o, a, o, e, z0, z1, 0xFFFFFF, K.WINDOW)
        val n = max(1, ((e - a) / 1.1f + .5f).toInt()); for (i in 0..n) { val p = a + (e - a) * i / n; bx(p - .03f, p + .03f, -.12f, .04f, z0, z1, bars) }
        bx(a - .06f, e + .06f, -.12f, .04f, z1, z1 + .06f, bars); bx(a - .1f, e + .1f, -.12f, if (z0 > .6f) .16f else .06f, z0 - .05f, z0, bars)
        if (drapes >= 0) { bx(a - .3f, e + .3f, .1f, .13f, z1 + .14f, z1 + .17f, dark); for ((p, g) in listOf(a - .28f to a + .16f, e - .16f to e + .28f)) for (i in 0 until 6) { val x0 = p + (g - p) * i / 6; bx(x0, x0 + (g - p) / 6 * .95f, .06f + i % 2 * .04f, .1f + i % 2 * .05f, .06f, z1 + .15f, if (i % 2 == 0) drapes else StreetWorld.shade(drapes, .88f), K.PLASTER) } }
    }
    /** A whole wall with openings: each a, e, z0, z1. */
    fun holed(alongX: Boolean, f: Float, len: Float, inward: Float, holes: List<FloatArray>, drapes: Int = -1, bars: Int = 0xF7F6F2) {
        var cur = 0f; fun pc(a: Float, e: Float, z0: Float, z1: Float) { val turn = alongX == (inward > 0); if (alongX) (if (turn) side(e, f, a, f, z0, z1) else side(a, f, e, f, z0, z1)) else (if (inward > 0) side(f, a, f, e, z0, z1) else side(f, e, f, a, z0, z1)) }
        for (h in holes.sortedBy { it[0] }) { pc(cur, h[0], 0f, high); pc(h[0], h[1], 0f, h[2]); pc(h[0], h[1], h[3], high); window(alongX, f, h[0], h[1], h[2], h[3], inward, drapes, bars); cur = h[1] }; pc(cur, len, 0f, high)
    }
    fun ring() { q.add(0f, 0f, w, 0f); q.add(w, 0f, w, d); q.add(w, d, 0f, d); q.add(0f, d, 0f, 0f) }
    /** A wall within, with a doorway at [gap] unless that lies outside it. */
    fun part(x0: Float, y0: Float, x1: Float, y1: Float, gap: Float, top: Float = 2.1f, wide: Float = .9f) {
        val along = abs(x1 - x0) > abs(y1 - y0); val a = if (along) min(x0, x1) else min(y0, y1); val z = if (along) max(x0, x1) else max(y0, y1); val f = if (along) y0 else x0; val h = wide / 2
        fun bit(p: Float, e: Float, z0: Float, z1: Float = high) { if (e - p < .02f || z1 - z0 < .02f) return; if (along) { side(p, f - .06f, e, f - .06f, z0, z1); side(e, f + .06f, p, f + .06f, z0, z1) } else { side(f + .06f, p, f + .06f, e, z0, z1); side(f - .06f, e, f - .06f, p, z0, z1) }; if (z0 == 0f) { if (along) q.box((p + e) / 2, f, e - p, .12f) else q.box(f, (p + e) / 2, .12f, e - p) } }
        if (gap < a) { bit(a, z, 0f); return }
        bit(a, gap - h, 0f); bit(gap - h, gap + h, top); bit(gap + h, z, 0f); fun trim(p: Float, l: Float, z0: Float, z1: Float) { if (along) m.box(p, f, l, .18f, z0, z1, skirt) else m.box(f, p, .18f, l, z0, z1, skirt) }
        for (e in floatArrayOf(-h - .02f, h + .02f)) trim(gap + e, .07f, 0f, top); trim(gap, wide + .11f, top, top + .07f); if (wide in .85f..1f) doors += if (along) floatArrayOf(gap - h, f, 1f, 0f, wide) else floatArrayOf(f, gap - h, 0f, 0f, wide); val r = if (along) floatArrayOf(gap - h - .2f, gap + h + .2f, f - .75f, f + .75f) else floatArrayOf(f - .75f, f + .75f, gap - h - .2f, gap + h + .2f); keep += r
    }
    /** What has to stay free: doorways and the way in. */
    val keep = ArrayList<FloatArray>()
    fun ways(glassy: Boolean, wood: Int = 0x7A4A2A) {
        if (level == 0) { m.box(w / 2, .02f, 1.3f, .1f, 0f, 2.25f, if (glassy) dark else skirt.coerceAtLeast(0)); m.box(w / 2, .06f, 1.06f, .06f, .02f, 2.12f, if (glassy) 0x9FC2CC else wood, if (glassy) K.GLASS else K.WOOD); if (!glassy) for (z in floatArrayOf(.2f, 1.15f)) for (e in floatArrayOf(-.25f, .25f)) m.box(w / 2 + e, .095f, .38f, .015f, z, z + .8f, StreetWorld.shade(wood, 1.15f), K.WOOD); m.box(w / 2 + .44f, .12f, .05f, .05f, .95f, 1.15f, 0xD8C07A, K.PANEL)
            m.quad(w / 2 - .6f, .25f, .012f, w / 2 + .6f, .25f, .012f, w / 2 + .6f, .95f, .012f, w / 2 - .6f, .95f, .012f, 0x5A5046, K.EARTH); keep += floatArrayOf(w / 2 - .85f, w / 2 + .85f, 0f, 1.7f) }
        if (lift) { m.box(lx, .03f, 1.4f, .08f, 0f, 2.25f, 0x6E757C, K.PANEL); for (e in floatArrayOf(-.29f, .29f)) m.box(lx + e, .07f, .55f, .06f, .02f, 2.12f, 0xC4CACF, K.PANEL); m.box(lx - .85f, .04f, .1f, .04f, 1.05f, 1.28f, dark); m.box(lx - .85f, .065f, .05f, .02f, 1.18f, 1.23f, 0xFFC44D, K.GLOW); m.box(lx, .06f, .4f, .04f, 2.3f, 2.44f, 0xFF6A3D, K.GLOW); keep += floatArrayOf(lx - .95f, lx + .95f, 0f, 1.5f) }
    }
    /** The floor, once it is known what stands on it, and the ceiling. */
    fun close(ceiling: Int = 0xF6F4EF, floorOf: ((Float, Float) -> Triple<Int, Float, Int>)? = null) {
        fun light(x: Float, y: Float): Float { var f = soft(min(min(x, w - x), min(y, d - y)) + .15f); for (r in stands) { val dx = max(0f, max(r[0] - x, x - r[1])); val dy = max(0f, max(r[2] - y, y - r[3])); val g = dx + dy; if (g < .38f) f = min(f, .58f + .42f * g / .38f) }; return f }
        val step = if (w * d > 500f) 1.3f else if (w * d > 260f) .6f else .4f
        fun parts(h: FloatArray?) = if (h == null) listOf(floatArrayOf(0f, w, 0f, d)) else listOf(floatArrayOf(0f, w, 0f, h[2]), floatArrayOf(0f, w, h[3], d), floatArrayOf(0f, h[0], h[2], h[3]), floatArrayOf(h[1], w, h[2], h[3])).filter { it[1] - it[0] > .01f && it[3] - it[2] > .01f }
        for (q in parts(pit)) lay(q[0], q[2], 0f, 1f, 0f, 0f, 0f, 1f, 0f, q[1] - q[0], q[3] - q[2], step, floor.first, floor.second, q[0], q[2]) { a, b -> light(q[0] + a, q[2] + b) }
        if (ceiling >= 0) for (q in parts(hatch)) lay(q[0], q[3], high, 1f, 0f, 0f, 0f, -1f, 0f, q[1] - q[0], q[3] - q[2], 1f, ceiling, K.PLASTER, q[0], d - q[3]) { a0, b0 -> val a = q[0] + a0; val b = d - q[3] + b0; soft(min(min(a, w - a), min(b, d - b)) + .2f) }
    }
}
