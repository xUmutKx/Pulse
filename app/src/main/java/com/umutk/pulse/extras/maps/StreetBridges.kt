package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** The way over a great bridge: from one end to the other in the bridge's own frame (y along it), [half] wide to each side, [mid] metres over the sea in its middle; it climbs there from the land over [ramp]; within [sea] of the middle there is nothing but water under it. */
internal class SSpan(val long: Float, val half: Float, val mid: Float, val ramp: Float, val sea: Float) {
    private fun s(t: Float): Float { val q = t.coerceIn(0f, 1f); return q * q * (3 - 2 * q) }
    /** How high the road lies at [y], with the land [g0] and [g1] high at the ends and [g] right under it. */
    fun high(y: Float, g0: Float, g1: Float, g: Float) = max(g + .12f, mid + (g0 - mid) * (1 - s((y + long) / ramp)) + (g1 - mid) * (1 - s((long - y) / ramp)))
}

/** The great bridges, measured on the map: where they stand, how high their towers are, how wide the road is. */
internal object StreetBridges {
    /** A bridge between two points. [y0], [y1]: its towers along it; [hang]: what the cable carries besides the middle; [glow]: the light of the cables; [flood]: that of the towers. */
    private class Plan(val name: String, val la0: Double, val lo0: Double, val la1: Double, val lo1: Double, val t0: Double, val u0: Double, val t1: Double, val u1: Double, val half: Float, val mid: Float, val ramp: Float, val top: Float, val lanes: Int, val glow: Int, val flood: Int, val kind: Int)
    private val plans = listOf(
        Plan("15 Temmuz Şehitler Köprüsü", 41.050985, 29.028665, 41.039995, 29.04011, 41.04958, 29.03045, 41.04193, 29.0384, 16.7f, 66f, 300f, 165f, 3, 0xFFE2B8, 0xE8E2D8, 0),
        Plan("Fatih Sultan Mehmet Köprüsü", 41.090985, 29.05427, 41.09162, 29.068065, 41.0910, 29.054945, 41.0916, 29.067855, 19.7f, 66f, 60f, 156f, 4, 0xE9F0FF, 0xDCE6F5, 0),
        Plan("Yavuz Sultan Selim Köprüsü", 41.20768, 29.10166, 41.198495, 29.121865, 41.20629, 29.10466, 41.19976, 29.11906, 29.4f, 74f, 260f, 322f, 4, 0xF4F6FF, 0xE8EEFF, 1),
        Plan("Osmangazi Köprüsü", 40.770145, 29.518315, 40.741855, 29.513705, 40.761695, 29.51699, 40.74786, 29.51471, 18f, 68f, 700f, 252f, 3, 0xF2F4FF, 0xFF3B2A, 2),
        Plan("1915 Çanakkale Köprüsü", 40.35031, 26.615485, 40.32752, 26.66076, 40.34484, 26.62696, 40.33483, 26.64684, 22.5f, 72f, 600f, 318f, 3, 0xFFFFFF, 0xFF2A1C, 3))
    val all: List<SFamed> by lazy { plans.map(::made) + galata }
    /** A great bridge's towers, for a plain drawing of it: where they stand along it, how high they are, their colour and that of the cables. */
    class Towers(val a: Float, val b: Float, val top: Float, val stone: Int, val glow: Int)
    fun towers(name: String): Towers? { val p = plans.firstOrNull { it.name == name } ?: return null
        val la = (p.la0 + p.la1) / 2; val lo = (p.lo0 + p.lo1) / 2; val kx = 111320.0 * cos(Math.toRadians(la)); val dx = ((p.lo1 - p.lo0) * kx).toFloat(); val dy = ((p.la1 - p.la0) * 110540.0).toFloat(); val l = hypot(dx, dy)
        fun along(at: Double, o: Double) = (((o - lo) * kx).toFloat() * dx + ((at - la) * 110540.0).toFloat() * dy) / l
        return Towers(along(p.t0, p.u0), along(p.t1, p.u1), p.top, p.flood, p.glow) }
    private fun made(p: Plan): SFamed { val la = (p.la0 + p.la1) / 2; val lo = (p.lo0 + p.lo1) / 2; val kx = 111320.0 * cos(Math.toRadians(la)); val dx = ((p.lo1 - p.lo0) * kx).toFloat(); val dy = ((p.la1 - p.la0) * 110540.0).toFloat(); val l = hypot(dx, dy)
        fun along(a: Double, o: Double) = (((o - lo) * kx).toFloat() * dx + ((a - la) * 110540.0).toFloat() * dy) / l
        val a = along(p.t0, p.u0); val b = along(p.t1, p.u1); val span = SSpan(l / 2, p.half, p.mid, p.ramp, min(abs(a), abs(b)) - 60f)
        return SFamed(p.name, la, lo, Math.toDegrees(atan2(dx, dy).toDouble()).toFloat(), l / 2 + 60f, emptyList(), listOf(a, b).flatMap { y -> listOf(-1f, 1f).map { floatArrayOf(it * (p.half + 1.6f), y, 3.6f, 4.6f) } }, true, span) { bridge(p, span, a, b) } }
    private fun MarkMaker.road(s: SSpan, step: Float, lanes: Int, thick: Float, rail: Boolean) { val g0 = ground(0f, -s.long); val g1 = ground(0f, s.long); fun z(y: Float) = s.high(y, g0, g1, ground(0f, y))
                val n = max(8, (s.long * 2 / step).toInt()); val h = s.half; m.style = lanes * 10 + (if (rail) 1 else 0)
        for (i in 0 until n) { val a = -s.long + s.long * 2 * i / n; val b = -s.long + s.long * 2 * (i + 1) / n; val za = z(a); val zb = z(b)
            m.quad(-h, a, za, h, a, za, h, b, zb, -h, b, zb, 0x54575C, K.DECK, -h, a, h, b) }
        m.style = 255; for (i in 0 until n) { val a = -s.long + s.long * 2 * i / n; val b = -s.long + s.long * 2 * (i + 1) / n; val za = z(a); val zb = z(b); val c = 0xB4BABD; val e = h * .62f; val w = h + 1.5f
            // the box under the road: a sharp edge into the wind, a flat belly
            for (q in floatArrayOf(-1f, 1f)) { fun strip(x0: Float, d0: Float, x1: Float, d1: Float) { if (q > 0) m.quad(x0, a, za - d0, x1, a, za - d1, x1, b, zb - d1, x0, b, zb - d0, c, K.CABLE) else m.quad(-x0, b, zb - d0, -x1, b, zb - d1, -x1, a, za - d1, -x0, a, za - d0, c, K.CABLE) }
                strip(e, thick, w, thick * .45f); strip(w, thick * .45f, h, 0f)
                if (fine) { val x = q * (h - .25f); m.quad(x, a, za, x, b, zb, x, b, zb + 1.15f, x, a, za + 1.15f, 0x8E969B, K.RAIL, 0f, 0f, (b - a) * .55f, 1f); m.quad(x, b, zb, x, a, za, x, a, za + 1.15f, x, b, zb + 1.15f, 0x8E969B, K.RAIL, 0f, 0f, (b - a) * .55f, 1f) } }
            m.quad(-e, b, zb - thick, e, b, zb - thick, e, a, za - thick, -e, a, za - thick, 0x8A9195, K.CABLE)
            // lamps over the road
            if (fine && i % 3 == 0) for (q in floatArrayOf(-1f, 1f)) { val x = q * (h - .5f); m.limb(x, a, za, x, a, za + 9.5f, .11f, .11f, .07f, .07f, 5, 0x9BA3A8, K.CABLE, false); m.limb(x, a, za + 9.4f, x - q * 2.6f, a, za + 9.9f, .06f, .06f, .06f, .06f, 4, 0x9BA3A8, K.CABLE, false); m.box(x - q * 2.4f, a, .3f, .9f, za + 9.78f, za + 9.9f, 0xFFE3B0, K.GLOW) } } }
    /** One leg or beam of a tower, square in section. */
    private fun MarkMaker.leg(x0: Float, y: Float, z0: Float, x1: Float, z1: Float, wx: Float, wy: Float, t: Float, c: Int, y1: Float = y) { val s = floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f); val n = if (fine) 6 else 2
        for (k in 0 until n) { val a = k.toFloat() / n; val b = (k + 1f) / n; fun px(f: Float, i: Int) = x0 + (x1 - x0) * f + s[i * 2] * wx / 2 * (1 - (1 - t) * f)
                fun py(f: Float, i: Int) = y + (y1 - y) * f + s[i * 2 + 1] * wy / 2 * (1 - (1 - t) * f)
                val za = z0 + (z1 - z0) * a; val zb = z0 + (z1 - z0) * b
            for (i in 0 until 4) { val j = (i + 1) % 4; m.quad(px(a, i), py(a, i), za, px(a, j), py(a, j), za, px(b, j), py(b, j), zb, px(b, i), py(b, i), zb, c, K.TOWER, 0f, za, 1f, zb) } }
        m.quad(x1 - wx / 2 * t, y1 - wy / 2 * t, z1, x1 + wx / 2 * t, y1 - wy / 2 * t, z1, x1 + wx / 2 * t, y1 + wy / 2 * t, z1, x1 - wx / 2 * t, y1 + wy / 2 * t, z1, c, K.TOWER) }
    private fun MarkMaker.rope(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, r: Float, c: Int, sides: Int = 6) = m.limb(x0, y0, z0, x1, y1, z1, r, r, r, r, sides, c, K.ROPE, false)

    private fun MarkMaker.bridge(p: Plan, s: SSpan, ta: Float, tb: Float) { val g0 = ground(0f, -s.long); val g1 = ground(0f, s.long); fun z(y: Float) = s.high(y, g0, g1, ground(0f, y))
                val selim = p.kind == 1
        road(s, if (fine) 12f else 48f, p.lanes, if (selim) 5.5f else 3.4f, selim); val side = p.half + (if (p.kind == 0) .6f else 1.6f); val top = p.top
        m.style = if (p.kind == 3) 2 else if (p.kind == 2) 1 else 0
        for (y in floatArrayOf(ta, tb)) { val foot = min(ground(-side, y), ground(side, y)) - 6f; val deck = z(y)
            if (selim) { // two legs that lean together over the road, a steel head on each
                for (q in floatArrayOf(-1f, 1f)) { leg(q * (p.half + 9f), y, foot, q * (p.half + 3.4f), deck + 6f, 14f, 15f, .8f, p.flood); leg(q * (p.half + 3.4f), y, deck + 6f, q * 9.5f, top - 14f, 11f, 12f, .62f, p.flood); m.box(q * 9.3f, y, 7f, 7.6f, top - 14f, top, 0xDDE3E6, K.CABLE) }
                m.box(0f, y, 14f, 6f, top - 18f, top - 13.5f, 0xDDE3E6, K.CABLE); m.box(0f, y, p.half * 2 + 8f, 7f, deck - 10f, deck - 5.6f, p.flood, K.TOWER) }
            else { val lean = if (p.kind == 0) .1f else 3.4f; val w = if (p.kind == 0) 5.2f else 7.4f; val d = if (p.kind == 0) 7f else 8.4f; for (q in floatArrayOf(-1f, 1f)) { leg(q * (side + w * .3f + lean), y, foot, q * (side + w * .3f), top, w, d, .82f, p.flood); if (ground(q * side, y) < 2f) block(q * (side + 1f), y, w * 2.4f, d * 2.6f, -4f, 4.5f, 0xB9B4A9, K.PLASTER) }
                val beams = when (p.kind) { 0 -> listOf(top - 5f to 6f, deck + (top - deck) * .47f to 5f, deck - 9f to 5f); 2 -> listOf(top - 7f to 8f, deck + (top - deck) * .38f to 7f, deck - 11f to 6f); else -> listOf(top - 8f to 8f, deck + (top - deck) * .62f to 7f, deck + (top - deck) * .26f to 7f, deck - 12f to 7f) }
                for ((b, h) in beams) m.box(0f, y, side * 2 + w * .6f, d * .72f, b, b + h, if (p.kind == 3) 0xF1EFEA else p.flood, if (p.kind == 3) K.CABLE else K.TOWER) }
            // the lamps that warn aeroplanes
            for (q in floatArrayOf(-1f, 1f)) { val x = q * (if (selim) 9.3f else side + 1.5f); m.ball(x, y, top + .7f, .55f, .55f, .7f, 0xFF2A20, K.GLOW, 6, 4) } }
        // the cables: a parabola between the towers, a slack line to each end; ropes every twenty metres
        val mid = (ta + tb) / 2; val hw = (tb - ta) / 2; val low = z(mid) + (if (selim) 9f else 3.2f); val head = top - 2f; val r = if (fine) .55f else .95f; val cx = if (selim) 9.3f else side; val steps = if (fine) 44 else 14
        fun cable(y: Float) = low + (head - low) * ((y - mid) / hw) * ((y - mid) / hw)
        /** Where the cable runs across: over the edge of the road, or drawn together towards the head of a leaning tower. */
        fun cross(y: Float) = if (selim) cx + (p.half - .5f - cx) * (1 - abs((y - mid) / hw)).coerceIn(0f, 1f).let { it * (2 - it) } else side
        for (q in floatArrayOf(-1f, 1f)) { for (i in 0 until steps) { val a = ta + (tb - ta) * i / steps; val b = ta + (tb - ta) * (i + 1) / steps; rope(q * cross(a), a, cable(a), q * cross(b), b, cable(b), r, p.glow) }
            for ((t, e) in listOf(ta to -s.long, tb to s.long)) { val ez = z(e) + 1f; val hung = p.kind >= 2 && abs(t - e) > 300f; val far = if (hung) t + (e - t) * .84f else e; val fz = if (hung) z(far) + 1f else ez; val sag = if (hung) .10f else .03f; val m0 = if (fine) 14 else 4; val l = abs(far - t); fun c(f: Float) = head + (fz - head) * f - 4 * sag * l * f * (1 - f) * .5f
                for (i in 0 until m0) { val a = i.toFloat() / m0; val b = (i + 1f) / m0; rope(q * cx.let { if (selim) it + (p.half - it) * a else it }, t + (far - t) * a, c(a), q * cx.let { if (selim) it + (p.half - it) * b else it }, t + (far - t) * b, c(b), r, p.glow) }
                if (hung) { val n = (l / (if (fine) 24f else 72f)).toInt(); for (i in 1 until n) { val f = i.toFloat() / n; val y = t + (far - t) * f; if (c(f) > z(y) + 2f) rope(q * side, y, z(y), q * side, y, c(f), if (fine) .22f else .34f, p.glow, 4) } } }
            val gap = if (fine) (if (selim) 24f else 18f) else 54f; val n = ((tb - ta) / gap).toInt(); for (i in 1 until n) { val y = ta + (tb - ta) * i / n; if (selim && abs(y - mid) > hw * .56f) continue; rope(q * (if (selim) p.half - .5f else side), y, z(y), q * cross(y), y, cable(y), if (fine) .22f else .34f, p.glow, 4) }
            // the third bridge is held by straight stays too, fanned out from the heads of the towers
            if (selim) for (t in floatArrayOf(ta, tb)) for (d in floatArrayOf(-1f, 1f)) { val out = if ((d < 0) == (t == ta)) min(s.long - abs(t) - 6f, 300f) else hw * .82f; val k = if (fine) 22 else 8; for (i in 1..k) { val f = i.toFloat() / k; val y = t + d * (26f + (out - 26f) * f); rope(q * (p.half - 1f), y, z(y), q * 8f, t + d * 2f, top - 78f + 60f * f, .16f, 0xDDE3E6, 4) } } }
        // piers under what lies over the land
        for ((t, e) in listOf(ta to -s.long, tb to s.long)) { val n = (abs(t - e) / 62f).toInt(); for (i in 1..n) { val y = t + (e - t) * i / (n + .4f); val g = ground(0f, y); if (z(y) - g > 7f) for (q in floatArrayOf(-1f, 1f)) m.box(q * p.half * .55f, y, 4.2f, 2.6f, g - 6f, z(y) - 3.2f, 0xC4C1B8, K.PLASTER) } }
        m.style = 255 }

    /** The bridge over the Golden Horn: low, broad, with the tram in its middle, restaurants under it, and four towers where it opens. */
    private val galata: SFamed by lazy { val la = 41.02004; val lo = 28.973185; val kx = 111320.0 * cos(Math.toRadians(la)); val dx = ((28.97450 - 28.97187) * kx).toFloat(); val dy = ((41.02186 - 41.01823) * 110540.0).toFloat(); val span = SSpan(hypot(dx, dy) / 2, 21f, 7.2f, 95f, hypot(dx, dy) / 2 - 50f)
        SFamed("Galata Köprüsü", la, lo, Math.toDegrees(atan2(dx, dy).toDouble()).toFloat(), 250f, emptyList(), emptyList(), true, span) { val g0 = ground(0f, -span.long); val g1 = ground(0f, span.long); fun z(y: Float) = span.high(y, g0, g1, ground(0f, y))
                road(span, if (fine) 10f else 40f, 3, 1.1f, true); m.style = 255
            for (d in floatArrayOf(-1f, 1f)) for (q in floatArrayOf(-1f, 1f)) { val a = d * 42f; val b = d * 165f; val n = 12; val x = q * 17.6f; val y0 = min(a, b); val y1 = max(a, b); val fl = 1.5f; val top = min(z(a), z(b)) - 1.1f
                m.box(x, (y0 + y1) / 2, 7.4f, y1 - y0, fl - .5f, fl, 0xA79A86, K.BOARDS); m.box(q * 15.4f, (y0 + y1) / 2, .3f, y1 - y0, fl, top, 0xE6DFD0, K.PLASTER)
                for (i in 0 until n) { val y = y0 + (y1 - y0) * (i + .5f) / n; val c = intArrayOf(0xB3282D, 0x1F6A8A, 0xE3A02C, 0x2E7D54, 0x7A2C52, 0x23395B)[i % 6]; val h = (y1 - y0) / n; arch(q * 15.6f, y, q, 0f, h * .72f, (top - fl) * .86f, fl + .1f, 0x3A4650, K.LATTICE); m.box(q * 20.4f, y, 2.4f, h * .9f, top - .5f, top - .3f, c, K.PLASTER); m.box(q * 21.2f, y, .16f, h * .8f, fl + .02f, fl + 1f, 0x6B747A, K.CABLE); if (fine) for (e in -1..1) { m.box(q * 18.6f, y + e * h * .28f, .8f, .8f, fl + .7f, fl + .76f, 0xF2EEE6); m.post(q * 18.6f, y + e * h * .28f, .05f, fl, fl + .7f, 0x444A4E) } } }
            for (d in floatArrayOf(-1f, 1f)) for (q in floatArrayOf(-1f, 1f)) { val x = q * 23.2f; val y = d * 39f; m.box(x, y, 5f, 6.4f, -3f, z(y) + 7f, 0xD9D5CB, K.PLASTER); m.box(x, y, 5.8f, 7.2f, z(y) + 7f, z(y) + 7.6f, 0x3E5F78, K.PLASTER); rows(x, y, 5f, 6.4f, 1, 2, 1.4f, 2.2f, z(y) + 3f, rim = 0) }
            var y = -190f; while (y <= 190f) { if (abs(y) > 34f) for (q in floatArrayOf(-1f, 1f)) m.post(q * 14f, y, 1.1f, -5f, z(y) - 1f, 0x9A9C9B, K.PLASTER, 10); y += 38f }
            // those who fish from the railing, summer and winter: their rods over the water
            if (fine) for (i in 0 until 46) { val q = if (i % 2 == 0) 1f else -1f; val v = -205f + i * 9.1f; if (abs(v) < 40f) continue; m.limb(q * 20.6f, v, z(v) + 1.1f, q * 24.4f, v + (i % 3 - 1) * .4f, z(v) + 3.2f, .025f, .025f, .012f, .012f, 3, 0x2A2E30, K.FLAT, false) } } }
}
