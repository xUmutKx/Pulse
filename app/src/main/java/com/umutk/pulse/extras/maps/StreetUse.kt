package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What the furniture in one's own house does: cupboards, drawers and chests open and hold what one has bought, lamps go out, the television changes its channel, a radio plays. */
internal object StreetUse {
    /** The front that opens: 0 doors, 1 a drawer that comes out, 2 a lid, 3 always open. [a] its middle, [w] its width, [e] how far before the middle of the piece it lies. */
    class Front(val sort: Int, val a: Float, val w: Float, val e: Float, val z0: Float, val z1: Float)
    private val FRONTS = mapOf("media" to Front(0, 0f, 1.76f, -.2f, .13f, .45f), "robe" to Front(0, 0f, 1.58f, -.3f, .06f, 2.11f), "robem" to Front(0, 0f, 1.78f, -.31f, .06f, 2.16f), "side0" to Front(0, 0f, 1.48f, -.22f, .18f, .8f), "kitch" to Front(0, 0f, 1.18f, -.26f, .1f, .86f), "ksink" to Front(0, 0f, 1.18f, -.26f, .1f, .86f), "island" to Front(0, 0f, 1.58f, -.2f, .09f, .86f),
        "night" to Front(1, 0f, .44f, -.2f, .3f, .47f), "dresser" to Front(1, 0f, 1.08f, -.23f, .61f, .84f), "vanity" to Front(1, 0f, .98f, -.23f, .61f, .73f), "desk" to Front(1, .44f, .35f, -.25f, .57f, .7f))
    fun front(f: SFurn): Front? = FRONTS[f.id] ?: when (f.id) { "g_fridge" -> Front(0, 0f, f.w - .05f, -f.d / 2 + .08f, .07f, f.h - .04f); "g_chest", "g_case", "g_case2" -> Front(2, 0f, f.w, -f.d / 2, 0f, f.h); "s_woodcrate", "s_crate", "s_barrel" -> Front(3, 0f, f.w * .84f, 0f, 0f, f.top); else -> null }

    private val lit = HashMap<String, Boolean>()
    /** "hold", "lamp", "tv", "tune", or "" when it only stands there. */
    fun sort(f: SFurn): String = if (front(f) != null) "hold" else when (f.id) { "tvset" -> "tv"; "g_washer", "g_hoover" -> ""; "g_radio", "g_gramo", "g_speaker", "g_amp", "piano" -> "tune"; else -> if (synchronized(lit) { lit.getOrPut(f.id) { f.room != 7 && glows(f) || f.id == "game" } }) "lamp" else "" }
    private fun glows(f: SFurn): Boolean { val m = SMesh(1 shl 12); f.build?.invoke(SPiece(f, 0f, 0f, 0).kit(m, null), f.c); var o = 7; while (o < m.n) { if (Float.fromBits(m.a[o]) == K.GLOW) return true; o += SMesh.STRIDE }; return false }

    private fun shelves(q: Front) = if (q.sort == 0) max(1, ((q.z1 - q.z0) / .36f).toInt()) else 1
    private fun across(q: Front) = max(2, (q.w / .21f).toInt())
    /** How many things go into it. */
    fun room(f: SFurn): Int { val q = front(f) ?: return 0; return (shelves(q) * across(q) * (if (q.sort == 0) 1 else 2)).coerceIn(4, 30) }

    /** What is different from how it was built: its light out, another picture, its front open. [from] is where its corners begin. */
    fun change(p: SPiece, m: SMesh, from: Int) { when (sort(p.f)) { "lamp" -> if (p.on == 1) dark(m, from); "tv" -> if (p.on > 0) picture(p.kit(m, null), p.on); "hold" -> { val q = front(p.f)!!; if (p.open || q.sort == 3) open(p, q, m, from) } } }
    private fun dark(m: SMesh, from: Int) { var o = from; while (o < m.n) { if (Float.fromBits(m.a[o + 7]) == K.GLOW) { m.a[o + 7] = K.PANEL.toRawBits(); val c = m.a[o + 4]; m.a[o + 4] = (c and 0xff000000.toInt()) or ((c shr 1) and 0x7f7f7f) }; o += SMesh.STRIDE } }
    /** Football, the news, a cartoon; the fourth is a black screen. */
    private fun picture(k: SKit, n: Int) { val f = -.009f; val x = .6f; val z0 = .1f; val z1 = .75f; fun bit(a: Float, b: Float, c: Float, d: Float, col: Int, i: Int) = k.face(a, b, f - i * .002f, c, d, col, K.GLOW)
        when (n) { 1 -> { for (i in 0 until 6) bit(-x + i * .2f, -x + i * .2f + .2f, z0, .6f, if (i % 2 == 0) 0x3E9A4C else 0x358A43, 0); bit(-x, x, .6f, z1, 0x5A6C86, 0); bit(-.004f, .004f, z0, .6f, 0xF4F6F4, 1); for (i in 0 until 7) { val a = -.5f + i * 37 % 20 * .05f; val z = .16f + i * 23 % 9 * .043f; bit(a, a + .025f, z, z + .07f, if (i % 2 == 0) 0xD8322E else 0xF6D23C, 2) }; bit(-.56f, -.3f, .67f, .72f, 0x16181C, 1) }
            2 -> { bit(-x, x, z0, z1, 0x1F4A8C, 0); bit(-.55f, -.08f, .32f, .7f, 0x7FB2DC, 1); k.disc(.26f, f - .003f, .53f, .075f, 0xE8BC98, K.GLOW, 18); bit(.12f, .4f, .24f, .45f, 0x2B2F3A, 1); bit(-x, x, .15f, .24f, 0xC8262C, 2); bit(-.5f, .3f, .183f, .207f, 0xFFFFFF, 3) }
            3 -> { bit(-x, x, z0, z1, 0x8FD4F2, 0); bit(-x, x, z0, .28f, 0x86C95A, 1); k.disc(.4f, f - .003f, .62f, .07f, 0xFFD84A, K.GLOW, 18); k.disc(-.1f, f - .004f, .38f, .13f, 0xF08A3C, K.GLOW, 20); for (s in floatArrayOf(-.15f, -.05f)) { k.disc(s, f - .006f, .42f, .03f, 0xFFFFFF, K.GLOW, 12); k.disc(s, f - .008f, .42f, .013f, 0x17181B, K.GLOW, 10) } }
            else -> k.face(-x, x, f, z0, z1, 0x0B0C0E, K.PANEL) } }

    /** The front taken away from the corners already laid, and the inside built. */
    private fun open(p: SPiece, q: Front, m: SMesh, from: Int) { val k = p.kit(m, null); val c = p.col; val inner = StreetWorld.shade(if (p.f.id == "g_fridge") 0xF2F5F6 else c, if (p.f.id == "g_fridge") 1f else .72f); val wood = if (p.f.id == "g_fridge") K.PANEL else K.WOOD
        when (q.sort) {
            0 -> { cutFront(k, q, m, from); val h = q.w / 2; val back = p.f.d / 2 - .025f; val e0 = q.e + .004f; val a0 = q.a - h; val a1 = q.a + h
                k.face(a0, a1, back, q.z0, q.z1, inner, wood); k.top(a0, a1, e0, back, q.z0, inner, wood); m.wall(k.x(a0, e0), k.y(a0, e0), k.x(a0, back), k.y(a0, back), k.z + q.z0, k.z + q.z1, inner, wood); m.wall(k.x(a1, back), k.y(a1, back), k.x(a1, e0), k.y(a1, e0), k.z + q.z0, k.z + q.z1, inner, wood)
                val n = shelves(q); val hh = (q.z1 - q.z0) / n; for (i in 1 until n) k.box(q.a, (e0 + back) / 2 + .02f, q.w - .01f, back - e0 - .05f, q.z0 + i * hh - .018f, q.z0 + i * hh, inner, wood)
                // the edge all round it, and a leaf at each side
                for (s in floatArrayOf(-1f, 1f)) { k.box(q.a + s * (h + .008f), q.e + .012f, .03f, .03f, q.z0 - .03f, q.z1 + .03f, c, wood); val l = min(.42f, q.w / 2 - .01f); if (p.f.id != "g_fridge" || s > 0) k.at(q.a + s * (h + .01f), q.e - .01f).let { d -> val w = if (p.f.id == "g_fridge") q.w * .9f else l; d.bar(0f, 0f, 0f, 0f, 0f, .001f, .001f, c); d.box(s * w * .1f, -w / 2, .022f, w, q.z0, q.z1, StreetWorld.shade(c, 1.07f), wood) } }
                for (z in floatArrayOf(q.z0 - .015f, q.z1 + .015f)) k.box(q.a, q.e + .012f, q.w + .04f, .03f, z - .015f, z + .015f, c, wood)
                goods(k, p, q, e0 + .1f) { i -> q.z0 + i * hh } }
            1 -> { val out = .27f; val z = q.z0 + .015f; val mid = q.e - out / 2; k.top(q.a - q.w / 2, q.a + q.w / 2, q.e - out, q.e, z, inner, wood); for (s in floatArrayOf(-1f, 1f)) k.box(q.a + s * (q.w / 2 - .01f), mid, .016f, out, q.z0, q.z1 - .03f, c, wood); k.box(q.a, q.e - out, q.w, .02f, q.z0 - .01f, q.z1, StreetWorld.shade(c, 1.07f), wood); k.box(q.a, q.e - out - .016f, .14f, .015f, (q.z0 + q.z1) / 2, (q.z0 + q.z1) / 2 + .016f, 0xB8BCC0, K.PANEL); k.face(q.a - q.w / 2 + .01f, q.a + q.w / 2 - .01f, q.e - .016f, q.z0 + .02f, q.z1, 0x1C1A18); goods(k, p, q, q.e - out + .08f) { z } }
            2 -> { val t = p.f.h + .004f; k.top(-q.w / 2 + .03f, q.w / 2 - .03f, -p.f.d / 2 + .03f, p.f.d / 2 - .03f, t, 0x2A2320, wood); k.box(0f, p.f.d / 2, q.w, .03f, p.f.h - .01f, p.f.h + p.f.d * .9f, c, wood); goods(k, p, q, -p.f.d * .18f) { t - .03f } }
            else -> goods(k, p, q, -p.f.d * .1f) { p.f.top } } }
    /** Every triangle that lies wholly in the front goes. */
    private fun cutFront(k: SKit, q: Front, m: SMesh, from: Int) { val st = SMesh.STRIDE; var w = from; var o = from; while (o + st * 3 <= m.n) { var all = true
            for (i in 0..2) { val dx = Float.fromBits(m.a[o + i * st]) - k.ox; val dy = Float.fromBits(m.a[o + i * st + 1]) - k.oy; val z = Float.fromBits(m.a[o + i * st + 2]) - k.z; val a = dx * k.ux + dy * k.uy; val e = -dx * k.uy + dy * k.ux; if (e > q.e + .012f || z < q.z0 - .075f || z > q.z1 + .06f || abs(a - q.a) > q.w / 2 + .06f) all = false }
            if (!all) { if (w != o) System.arraycopy(m.a, o, m.a, w, st * 3); w += st * 3 }; o += st * 3 }
        m.n = w }
    /** What lies in it, each thing with its own picture when the shops still have it, else as a parcel or a bottle. */
    private fun goods(k: SKit, p: SPiece, q: Front, e: Float, z: (Int) -> Float) { val n = across(q); val rows = shelves(q); val deep = if (q.sort == 0) 1 else 2; for ((i, name) in p.goods.withIndex()) { val row = i / n; val a = q.a - q.w / 2 + q.w * (i % n + .5f) / n; val lay = if (deep == 1) 0 else row % 2; val shelf = if (deep == 1) row % rows else 0; val y = e + lay * .11f; val foot = z(shelf); val h = StreetShapes.mix(name.hashCode(), 7); val tall = .13f + h % 5 * .018f
            val it = item(name); if (it != null) StreetMarket.stand(k, it, a, y, foot, min(tall + .03f, .17f * it.h / it.w), 1, true)
            else { val c = StreetFurnish.TINTS[1 + h / 5 % (StreetFurnish.TINTS.size - 1)]; if (h % 3 == 0) { k.rod(a, y, foot, .035f, foot + tall * .75f, .035f, c, K.PANEL, 10); k.rod(a, y, foot + tall * .75f, .016f, foot + tall, .014f, StreetWorld.shade(c, .7f), K.PANEL, 8) } else { k.box(a, y, .13f, .1f, foot, foot + tall * .8f, c, K.PAPER); k.box(a, y, .03f, .102f, foot, foot + tall * .802f, StreetWorld.shade(c, .7f), K.PAPER) } } } }
    /** The product of that name on the sheet that is out now. */
    fun item(name: String) = StreetMarket.stock.values.firstNotNullOfOrNull { l -> l.firstOrNull { it.name == name } }

    /** The piece before one's hands that does something; looking along [yaw]. */
    fun at(l: List<SPiece>, x: Float, y: Float, yaw: Float): SPiece? { val r = yaw * Math.PI.toFloat() / 180f; val sx = sin(r); val sy = cos(r); var best: SPiece? = null; var b = 9f
        for (p in l) { if (sort(p.f).isEmpty()) continue; val dx = x - p.x; val dy = y - p.y; val c = cos(p.a); val s = sin(p.a); val a = dx * c + dy * s; val e = -dx * s + dy * c; val na = a.coerceIn(-p.f.w / 2, p.f.w / 2); val ne = e.coerceIn(-p.f.d / 2, p.f.d / 2); val d = kotlin.math.hypot(a - na, e - ne); if (d > (if (p.f.way == 4) 1.3f else 1.15f)) continue
            val q = front(p.f); if (q != null && q.sort < 2 && e > q.e) continue
            // towards its nearest point
            val tx = p.x + na * c - ne * s - x; val ty = p.y + na * s + ne * c - y; val t = max(.05f, kotlin.math.hypot(tx, ty)); val see = (tx * sx + ty * sy) / t; if (d > .3f && see < .4f) continue; val v = d + (1f - see) * .6f - (if (p.f.way == 3) .25f else 0f); if (v < b) { b = v; best = p } }
        return best }
}
