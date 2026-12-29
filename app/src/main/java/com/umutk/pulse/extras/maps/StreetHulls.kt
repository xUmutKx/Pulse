package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * What one can walk on aboard or underground, in its own measure (x to the right, y ahead): [floors] of x0, y0, x1, y1 and the height at y0 and at y1,
 * [blocks] in the way (x0, y0, x1, y1, from and to height), [seats] of x, y, height and the way one looks.
 */
internal class SDeck(val half: Float, val hw: Float, val floors: FloatArray, val blocks: FloatArray, val seats: FloatArray, /** Ceilings: x0, y0, x1, y1, height. */ val roofs: FloatArray = FloatArray(0)) {
    /** The height of the floor under a place, for one whose feet are at [z]; NaN where there is none. */
    fun floor(x: Float, y: Float, z: Float): Float { var b = Float.NaN; var bd = .6f; var i = 0; while (i < floors.size) { if (x >= floors[i] && x <= floors[i + 2] && y >= floors[i + 1] && y <= floors[i + 3]) { val t = (y - floors[i + 1]) / (floors[i + 3] - floors[i + 1]).coerceAtLeast(1e-3f); val h = floors[i + 4] + (floors[i + 5] - floors[i + 4]) * t; val d = abs(h - z); if (d < bd) { bd = d; b = h } }; i += 6 }; return b }
    private fun shut(x: Float, y: Float, z: Float): Boolean { var i = 0; while (i < blocks.size) { if (x > blocks[i] - R && x < blocks[i + 2] + R && y > blocks[i + 1] - R && y < blocks[i + 3] + R && z + 1.2f > blocks[i + 4] && z + .3f < blocks[i + 5]) return true; i += 6 }; return false }
    fun ok(x: Float, y: Float, z: Float): Float { val h = floor(x, y, z); return if (h.isNaN() || shut(x, y, h)) Float.NaN else h }
    /** One step from at[0], at[1], at[2]: along the wall where the straight way is shut. True when it moved. */
    fun step(at: FloatArray, dx: Float, dy: Float): Boolean {
        val n = max(1, (max(abs(dx), abs(dy)) / .12f).toInt() + 1); val ux = dx / n; val uy = dy / n; var moved = false
        for (i in 0 until n) { var h = ok(at[0] + ux, at[1] + uy, at[2]); if (!h.isNaN()) { at[0] += ux; at[1] += uy; at[2] = h; moved = true; continue }
            h = ok(at[0] + ux, at[1], at[2]); if (!h.isNaN() && abs(ux) > 1e-5f) { at[0] += ux; at[2] = h; moved = true; continue }
            h = ok(at[0], at[1] + uy, at[2]); if (!h.isNaN() && abs(uy) > 1e-5f) { at[1] += uy; at[2] = h; moved = true } }
        return moved }
    /** The nearest place one can stand, for one who is somewhere else. */
    fun settle(at: FloatArray) { if (!ok(at[0], at[1], at[2]).isNaN()) return; var b = 1e9f; val o = at.copyOf(); var i = 0
        while (i < floors.size) { var u = 0; while (u <= 8) { var v = 0; while (v <= 24) { val x = floors[i] + (floors[i + 2] - floors[i]) * u / 8f; val y = floors[i + 1] + (floors[i + 3] - floors[i + 1]) * v / 24f; val h = floors[i + 4] + (floors[i + 5] - floors[i + 4]) * v / 24f; val d = (x - o[0]) * (x - o[0]) + (y - o[1]) * (y - o[1]) + (h - o[2]) * (h - o[2]) * 6f; if (d < b && !ok(x, y, h).isNaN()) { b = d; at[0] = x; at[1] = y; at[2] = h }; v++ }; u++ }; i += 6 } }
    fun roof(x: Float, y: Float, z: Float): Float { var b = 99f; var i = 0; while (i < roofs.size) { if (x >= roofs[i] && x <= roofs[i + 2] && y >= roofs[i + 1] && y <= roofs[i + 3] && roofs[i + 4] > z + .5f) b = min(b, roofs[i + 4]); i += 5 }; return b }
    fun seat(x: Float, y: Float, z: Float, taken: (Int) -> Boolean): Int { var b = -1; var bd = 1.25f; for (i in 0 until seats.size / 4) { if (abs(seats[i * 4 + 2] - z) > .8f || taken(i)) continue; val dx = seats[i * 4] - x; val dy = seats[i * 4 + 1] - y; val d = hypot(dx, dy); if (d < bd) { bd = d; b = i } }; return b }
    companion object { const val R = .2f }
}

/** A boat to go aboard: how it looks and where one walks on it. [doors] are where the gangway meets it: x, y. */
internal class SBoat(val mesh: SMesh, val deck: SDeck, val high: Float, val floor: Float, /** A second look from afar, plainer. */ val far: SMesh, val cars: FloatArray = FloatArray(0))

/** The bodies of what runs on rails and at sea. All look to +y; rails or water are at 0. No operator's marks are on them. */
internal object StreetHulls {
    private const val WHITE = 0xF1EFE8; private const val STEEL = 0xB9BEC2; private const val DARK = 0x23262A

    // ------------------------------------------------------------ on rails

    /** How a car of each kind is built: length, width, floor, height, doors on a side, cars in a train. */
    class SForm(val l: Float, val w: Float, val f: Float, val h: Float, val doors: Int, val cars: Int, val nose: Float)
    val FORMS = arrayOf(SForm(20f, 2.84f, 1.1f, 3.7f, 4, 4, 1.7f), SForm(22f, 2.9f, 1.1f, 3.9f, 3, 5, 2.4f), SForm(9.8f, 2.65f, .36f, 3.4f, 2, 3, 1.5f), SForm(9.2f, 2.2f, .72f, 3.3f, 0, 1, .4f), SForm(14f, 2.7f, 1.1f, 3.5f, 3, 2, 1.2f))
    fun form(kind: Int) = FORMS[kind.coerceIn(0, 4)]
    const val DOOR = 1.3f
    /** Where the middle of door [i] of a car lies along it. */
    fun doorAt(f: SForm, i: Int) = -f.l / 2 + f.l * (i + .5f) / f.doors

    /** The body of a car, walked through from end to end: line's colour in [K.TINT], seats in [K.TINT2]. */
    fun car(kind: Int): SMesh = SMesh(1 shl 14).apply { val q = form(kind); val hw = q.w / 2; val l = q.l / 2 - .12f; val f = q.f; val h = q.h; val train = kind == SWay.TRAIN; val skin = if (kind == SWay.TRAM) 0xF4F3EF else if (train) 0xF2F3F4 else 0xD5D9DC
        // the skin, piece by piece between the doors
        val cuts = ArrayList<FloatArray>(); var y = -l; for (i in 0 until q.doors) { val d = doorAt(q, i); cuts += floatArrayOf(y, d - DOOR / 2); y = d + DOOR / 2 }; cuts += floatArrayOf(y, l)
        fun side(e: Float, x: Float, a: Float, b: Float, z0: Float, z1: Float, c: Int, k: Float, inn: Boolean) { if ((e > 0) != inn) wall(e * x, a, e * x, b, z0, z1, c, k, 0f, b - a, 0f, z1 - z0) else wall(e * x, b, e * x, a, z0, z1, c, k, 0f, b - a, 0f, z1 - z0) }
        val sill = f + .92f; val lintel = min(f + 2.02f, h - .45f)
        for (e in floatArrayOf(-1f, 1f)) { for (c in cuts) { val a = c[0]; val b = c[1]; if (b - a < .15f) continue; val wide = b - a > 1.1f
                side(e, hw, a, b, .28f, f + .12f, 0x3A3E44, K.PANEL, false); side(e, hw, a, b, f + .12f, f + .5f, 0xFFFFFF, K.TINT, false); side(e, hw, a, b, f + .5f, sill, skin, K.PAINT0, false); side(e, hw, a, b, lintel, h - .2f, skin, K.PAINT0, false); side(e, hw + .004f, a, b, lintel + .16f, lintel + .28f, 0xFFFFFF, K.TINT, false)
                style = 70; side(e, hw - .07f, a, b, f, sill, 0xE8E9E6, K.CABIN, true); side(e, hw - .07f, a, b, lintel, h - .22f, 0xF0F0EC, K.CABIN, true); style = 255
                // window posts, dark glass above the seats
                if (wide) { side(e, hw - .02f, a + .22f, b - .22f, sill, lintel, 0x2A3036, K.GLASS_SEE, false); side(e, hw - .03f, a + .22f, b - .22f, sill, lintel, 0x9FB4BE, K.GLASS_SEE, true) }
                for (g in if (wide) floatArrayOf(a + .11f, b - .11f) else floatArrayOf((a + b) / 2)) box(e * (hw - .035f), g, .07f, if (wide) .22f else b - a, sill, lintel, 0x2B2F34, K.PANEL)
                // a bench along the wall with its back
                if (b - a > 1.3f) { val m = (a + b) / 2; val n = b - a - .3f; box(e * (hw - .33f), m, .46f, n, f + .28f, f + .43f, 0xFFFFFF, K.TINT2); box(e * (hw - .1f), m, .07f, n, f + .43f, f + .9f, 0xFFFFFF, K.TINT2); box(e * (hw - .3f), m, .3f, n - .2f, f, f + .28f, 0x50555B, K.PLASTER); for (g in floatArrayOf(a + .13f, b - .13f)) { limb(e * (hw - .58f), g, f, e * (hw - .58f), g, h - .3f, .018f, .018f, .018f, .018f, 5, 0xE6B422, 0f, false) } } }
            // over the doors
            // the underground's sign on the car's flank, between the first two doors and the last two
            if (kind == SWay.METRO || kind == SWay.CABLE) for (i in 0 until q.doors - 1) if (i == 0 || i == q.doors - 2) StreetSub.badge(this, e * hw, (doorAt(q, i) + doorAt(q, i + 1)) / 2, f + .52f, e, 0f, .30f)
            for (i in 0 until q.doors) { val d = doorAt(q, i); side(e, hw, d - DOOR / 2, d + DOOR / 2, lintel + .1f, h - .2f, skin, K.PAINT0, false); style = 120; side(e, hw - .07f, d - DOOR / 2, d + DOOR / 2, lintel + .1f, h - .22f, 0xF0F0EC, K.CABIN, true); style = 255; box(e * (hw - .04f), d, .1f, DOOR, f - .1f, f + .005f, 0x8A8F94, K.PANEL); side(e, hw, d - DOOR / 2, d + DOOR / 2, .28f, f - .1f, 0x3A3E44, K.PANEL, false) }
            limb(e * .62f, -l + .4f, f + 1.92f, e * .62f, l - .4f, f + 1.92f, .014f, .014f, .014f, .014f, 4, 0xD0D3D6, 0f, false); box(e * .62f, 0f, .03f, l * 2 - .8f, f + 1.905f, f + 1.935f, 0xD8DBDE)
            var g = -l + 1f; while (g < l - .8f) { box(e * .62f, g, .02f, .08f, f + 1.68f, f + 1.9f, 0xE6B422); g += .75f } }
        flat(-hw + .06f, -l, hw - .06f, l, f, if (kind == SWay.TRAM) 0x6E7276 else 0x5C6268, K.CABIN, q.w, l * 2)
        quad(-hw + .06f, l, h - .22f, hw - .06f, l, h - .22f, hw - .06f, -l, h - .22f, -hw + .06f, -l, h - .22f, 0xF2F2EF, K.CABIN); for (e in floatArrayOf(-.5f, .5f)) quad(e - .1f, l - .3f, h - .23f, e + .1f, l - .3f, h - .23f, e + .1f, -l + .3f, h - .23f, e - .1f, -l + .3f, h - .23f, 0xFFFFFF, K.GLOW)
        // roof, frame, wheels
        quad(-hw, -l, h - .2f, -hw + .3f, -l, h, -hw + .3f, l, h, -hw, l, h - .2f, 0xC9CDD0, K.PANEL); quad(hw - .3f, -l, h, hw, -l, h - .2f, hw, l, h - .2f, hw - .3f, l, h, 0xC9CDD0, K.PANEL); flat(-hw + .3f, -l, hw - .3f, l, h, 0xBFC4C8, K.PANEL, q.w, l * 2); box(0f, -q.l * .22f, 1.5f, q.l * .22f, h, h + .22f, 0xAEB3B7, K.PANEL); box(0f, q.l * .22f, 1.5f, q.l * .22f, h, h + .22f, 0xAEB3B7, K.PANEL)
        for (e in floatArrayOf(-1f, 1f)) { box(0f, e * q.l * .32f, 1.9f, 2.3f, .16f, min(.7f, f - .06f), 0x2A2C2F); for (g in floatArrayOf(-.75f, .75f)) for (x in floatArrayOf(-.72f, .72f)) wheel(x, e * q.l * .32f + g, .36f, .12f, 0x6A6E72) }
        // the ends, with the way through to the next car
        for (e in floatArrayOf(-1f, 1f)) { for (x in floatArrayOf(-1f, 1f)) { val a = min(x * .65f, x * hw); val b = max(x * .65f, x * hw); if (e > 0) wall(b, l, a, l, .28f, h - .1f, skin, K.PAINT0) else wall(a, -l, b, -l, .28f, h - .1f, skin, K.PAINT0); style = 90; if (e > 0) wall(a, l - .06f, b, l - .06f, f, h - .22f, 0xE4E6E4, K.CABIN) else wall(b, -l + .06f, a, -l + .06f, f, h - .22f, 0xE4E6E4, K.CABIN); style = 255; box(x * .68f, e * (l + .06f), .06f, .14f, f, h - .4f, 0x1C1E21) }; box(0f, e * (l + .06f), 1.42f, .14f, h - .46f, h - .34f, 0x1C1E21); box(0f, e * (l + .06f), 1.4f, .16f, f - .06f, f + .01f, 0x4A4E53) }
        if (kind == SWay.TRAM || train) { val z = h + .1f; box(0f, .3f, 1.1f, .08f, z, z + .25f, DARK); for (x in floatArrayOf(-.5f, .5f)) { limb(x, .3f, z + .2f, x * .8f, -.9f, z + .85f, .03f, .03f, .025f, .025f, 4, 0x8A2A22, 0f, false); limb(x * .8f, -.9f, z + .85f, x * .9f, .2f, z + 1.45f, .025f, .025f, .02f, .02f, 4, 0x8A2A22, 0f, false) }; box(0f, .2f, 1.6f, .2f, z + 1.45f, z + 1.5f, 0x2A2C2F) } }

    /** The two leaves of all the doors on a car's right side that slide towards [way]. */
    fun leaves(kind: Int, way: Float): SMesh = SMesh(1 shl 11).apply { val q = form(kind); val hw = q.w / 2; val f = q.f; val top = min(f + 2.02f, q.h - .45f) + .12f; for (i in 0 until q.doors) { val y = doorAt(q, i) + way * DOOR / 4; val w = DOOR / 2 - .015f; fun leaf(z0: Float, z1: Float, c: Int, k: Float) = box(hw - .005f, y, .05f, w, z0, z1, c, k)
        leaf(f, f + .85f, 0xFFFFFF, K.TINT); leaf(top - .16f, top, 0xFFFFFF, K.TINT); for (e in floatArrayOf(-1f, 1f)) box(hw - .005f, y + e * (w / 2 - .05f), .05f, .1f, f + .85f, top - .16f, 0xFFFFFF, K.TINT); wall(hw + .002f, y - w / 2 + .1f, hw + .002f, y + w / 2 - .1f, f + .85f, top - .16f, 0x2A3036, K.GLASS_SEE); wall(hw - .012f, y + w / 2 - .1f, hw - .012f, y - w / 2 + .1f, f + .85f, top - .16f, 0x9FB4BE, K.GLASS_SEE) } }

    /** The driver's end, put on the front of the first car and, turned, on the back of the last. */
    fun nose(kind: Int): SMesh = SMesh(1 shl 11).apply { val q = form(kind); val hw = q.w / 2; val f = q.f; val h = q.h; val n = q.nose; val z1 = f + .95f; val c = 0xF1F2F2
        // seen from above its corners are drawn in, seen from the side it leans back
        val x1 = hw * .82f; val low = floatArrayOf(-hw, 0f, -x1, n, x1, n, hw, 0f); val up = floatArrayOf(-hw + .06f, 0f, -x1 + .16f, n * .34f, x1 - .16f, n * .34f, hw - .06f, 0f)
        for (i in 0 until 3) { val a = 3 - i; val b = a - 1; fun p(z: Float, t: Float, j: Int, o: Int) = low[j * 2 + o] * (1 - t) + up[j * 2 + o] * t
            fun band(za: Float, zb: Float, ta: Float, tb: Float, col: Int, k: Float) = quad(p(za, ta, a, 0), p(za, ta, a, 1), za, p(za, ta, b, 0), p(za, ta, b, 1), za, p(zb, tb, b, 0), p(zb, tb, b, 1), zb, p(zb, tb, a, 0), p(zb, tb, a, 1), zb, col, k)
            band(.25f, f - .1f, 0f, 0f, 0x34383D, K.PANEL); band(f - .1f, z1, 0f, .06f, 0xFFFFFF, K.TINT); band(z1, h - .55f, .06f, .72f, 0x1B2126, K.GLASS); band(h - .55f, h, .72f, 1f, c, K.PAINT0) }
        quad(up[0], up[1], h, up[2], up[3], h, up[4], up[5], h, up[6], up[7], h, 0xC9CDD0, K.PANEL); quad(low[6], low[7], .25f, low[4], low[5], .25f, low[2], low[3], .25f, low[0], low[1], .25f, DARK)
        for (e in floatArrayOf(-1f, 1f)) { box(e * x1 * .74f, n + .01f, .34f, .06f, f + .28f, f + .46f, 0xFFF6DC, K.LAMP); box(e * x1 * .74f, n + .012f, .22f, .06f, f + .1f, f + .2f, 0xC0201A, K.TAIL) }; box(0f, n + .05f, .7f, .3f, .35f, .62f, DARK)
        // the wall behind the driver
        style = 90; wall(hw - .1f, .05f, -hw + .1f, .05f, f, h - .22f, 0xDADCDA, K.CABIN); style = 255 }

    /** The little red tram of İstiklal: two axles, open ends, varnished windows. */
    fun oldTram(): SMesh = SMesh(1 shl 14).apply { val hw = 1.08f; val l = 4.6f; val f = .72f; val s = 3.15f; val red = 0x9E1B20; val cream = 0xEFE4CB; val wood = 0x7A4A28
        for (e in floatArrayOf(-1f, 1f)) { fun side(x: Float, a: Float, b: Float, z0: Float, z1: Float, c: Int, k: Float, inn: Boolean) { if ((e > 0) != inn) wall(e * x, a, e * x, b, z0, z1, c, k, 0f, b - a, 0f, z1 - z0) else wall(e * x, b, e * x, a, z0, z1, c, k, 0f, b - a, 0f, z1 - z0) }
            side(hw, -s, s, .5f, f + .82f, red, K.PAINT0, false); side(hw + .005f, -s, s, f + .74f, f + .8f, 0xD9B45A, K.PAINT0, false); side(hw + .005f, -s, s, f + .1f, f + .14f, 0xD9B45A, K.PAINT0, false); side(hw, -s, s, 2.42f, 2.75f, cream, K.PAINT0, false); side(hw - .06f, -s, s, f, f + .82f, wood, K.WOOD, true); side(hw - .06f, -s, s, 2.42f, 2.75f, wood, K.WOOD, true)
            for (i in 0..6) box(e * (hw - .03f), -s + s * 2 * i / 6, .08f, .1f, f + .8f, 2.45f, if (i % 2 == 0) wood else 0x8A5632, K.WOOD); for (i in 0 until 6) { val a = -s + s * 2 * i / 6 + .06f; val b = a + s / 3 - .12f; side(hw - .02f, a, b, f + .84f, 2.42f, 0x59646A, K.GLASS_SEE, false) }
            box(e * (hw - .3f), 0f, .44f, s * 2 - .4f, f + .32f, f + .44f, 0x8A5632, K.WOOD); box(e * (hw - .1f), 0f, .05f, s * 2 - .4f, f + .44f, f + .84f, 0x8A5632, K.WOOD); box(e * (hw - .28f), 0f, .3f, s * 2 - .6f, f, f + .32f, 0x5A3820, K.WOOD)
            // a brass rail one holds on to by each open end
            for (g in floatArrayOf(-1f, 1f)) { limb(e * (hw - .04f), g * (s + .1f), f - .2f, e * (hw - .04f), g * (s + .1f), 2.4f, .022f, .022f, .022f, .022f, 6, 0xC9A24A, K.GILT, false); box(e * (hw - .1f), g * (s + .72f), .34f, .9f, .28f, .34f, 0x3A3E42) } }
        flat(-hw + .04f, -l + .15f, hw - .04f, l - .15f, f, 0x8A6A48, K.BOARDS, 2.1f, 9f); box(0f, 0f, hw * 1.7f, l * 1.7f, .42f, .52f, DARK); for (g in floatArrayOf(-1f, 1f)) for (x in floatArrayOf(-.72f, .72f)) wheel(x, g * 1.35f, .4f, .12f, 0x7A7E82)
        for (g in floatArrayOf(-1f, 1f)) { // the curved dash, the lamp, the front window, the wall with its opening
            val n = 6; for (i in 0 until n) { fun px(j: Int) = -hw + hw * 2 * j / n
            fun py(j: Int) = g * (l - .32f * (px(j) / hw).let { it * it })
            val a = if (g > 0) i + 1 else i; val b = if (g > 0) i else i + 1; quad(px(a), py(a), .5f, px(b), py(b), .5f, px(b), py(b), f + .95f, px(a), py(a), f + .95f, red, K.PAINT0); quad(px(b), py(b) - g * .05f, .7f, px(a), py(a) - g * .05f, .7f, px(a), py(a) - g * .05f, f + .95f, px(b), py(b) - g * .05f, f + .95f, wood, K.WOOD); quad(px(a), py(a), 2.42f, px(b), py(b), 2.42f, px(b), py(b), 2.75f, px(a), py(a), 2.75f, cream, K.PAINT0); if (i in 1..4) quad(px(a), py(a), f + .95f, px(b), py(b), f + .95f, px(b), py(b), 2.42f, px(a), py(a), 2.42f, 0x59646A, K.GLASS_SEE) }
            for (x in floatArrayOf(-hw + .05f, hw - .05f, -.62f, .62f)) limb(x, g * (l - .3f * (x / hw) * (x / hw) - .03f), f + .9f, x, g * (l - .3f * (x / hw) * (x / hw) - .03f), 2.5f, .035f, .035f, .035f, .035f, 5, wood, K.WOOD, false)
            limb(0f, g * (l - .02f), 1.18f, 0f, g * (l + .16f), 1.18f, .01f, .01f, .01f, .01f, 4, DARK); ball(0f, g * (l + .06f), 1.18f, .15f, .1f, .15f, 0xFFF2CC, K.LAMP, 10, 6); box(0f, g * (l + .08f), .5f, .22f, .5f, .6f, DARK); for (x in floatArrayOf(-1f, 1f)) box(x * .74f, g * s, .62f, .06f, f, 2.75f, wood, K.WOOD)
            limb(.42f, g * (l - .55f), f, .42f, g * (l - .55f), f + 1.02f, .05f, .05f, .04f, .04f, 7, 0xC9A24A, K.GILT) }
        // the roof with its raised middle, the bow that takes the current
        box(0f, 0f, hw * 2 + .1f, l * 2 - .1f, 2.75f, 2.84f, cream, K.PAINT0); box(0f, 0f, 1.3f, s * 2 + .4f, 2.84f, 3.1f, 0xE4D8BC, K.PAINT0); box(0f, 0f, 1.42f, s * 2 + .6f, 3.1f, 3.16f, 0xD0C5AC, K.PAINT0); style = 200; quad(-hw + .06f, l - .3f, 2.74f, hw - .06f, l - .3f, 2.74f, hw - .06f, -l + .3f, 2.74f, -hw + .06f, -l + .3f, 2.74f, 0xF3E9D2, K.CABIN); style = 255; for (i in -1..1) ball(0f, i * 1.9f, 2.7f, .09f, .09f, .07f, 0xFFE6AE, K.GLOW, 7, 4)
        for (x in floatArrayOf(-.45f, .45f)) limb(x, .1f, 3.16f, x, -1.1f, 4.75f, .025f, .025f, .02f, .02f, 4, DARK, 0f, false); limb(-.7f, -1.1f, 4.75f, .7f, -1.1f, 4.75f, .02f, .02f, .02f, .02f, 4, DARK, 0f, false); box(0f, -1.1f, 1.4f, .05f, 4.73f, 4.78f, DARK) }

    /** Where one walks and sits in a whole train of [kind], its middle at 0; a car's own floor at its height over the rails. */
    fun train(kind: Int): SDeck { val q = form(kind); val hw = q.w / 2; val f = q.f; val half = q.l * q.cars / 2; if (kind == SWay.OLD) return oldDeck()
        val fl = ArrayList<Float>(); val st = ArrayList<Float>(); val end = half - .35f; fun floor(x0: Float, y0: Float, x1: Float, y1: Float) { fl += listOf(x0, y0, x1, y1, f, f) }
        floor(-hw + .84f, -end, hw - .84f, end); for (c in 0 until q.cars) { val cy = -half + q.l * (c + .5f); for (i in 0 until q.doors) { val d = cy + doorAt(q, i); floor(-hw + .3f, d - DOOR / 2 + .12f, hw - .3f, d + DOOR / 2 - .12f) }
            for (i in 0..q.doors) { val a = if (i == 0) -q.l / 2 + .3f else doorAt(q, i - 1) + DOOR / 2 + .3f; val b = if (i == q.doors) q.l / 2 - .3f else doorAt(q, i) - DOOR / 2 - .3f; var y = a + .3f; while (y < b - .15f) { for (e in floatArrayOf(-1f, 1f)) st += listOf(e * (hw - .36f), cy + y, f, if (e > 0) 270f else 90f); y += .56f } } }
        return SDeck(half, hw, fl.toFloatArray(), FloatArray(0), st.toFloatArray(), floatArrayOf(-hw, -half, hw, half, q.h - .22f)) }
    private fun oldDeck(): SDeck { val f = .72f; val st = ArrayList<Float>(); for (i in 0 until 10) for (e in floatArrayOf(-1f, 1f)) st += listOf(e * .76f, -2.65f + i * .59f, f, if (e > 0) 270f else 90f)
        return SDeck(4.6f, 1.08f, floatArrayOf(-.4f, -4.1f, .4f, 4.1f, f, f, -.85f, -4.1f, .85f, -3.35f, f, f, -.85f, 3.35f, .85f, 4.1f, f, f), floatArrayOf(.34f, 4f, .5f, 4.1f, f, f + 1f, .34f, -4.1f, .5f, -4f, f, f + 1f), st.toFloatArray(), floatArrayOf(-1.08f, -4.6f, 1.08f, 4.6f, 2.74f)) }

    // ------------------------------------------------------------ at sea

    /** Half the width of a hull at [y], full from [aft] to [fore] of its half length and drawn in to the bow and, less, to the stern. */
    private fun beam(y: Float, l: Float, w: Float, fore: Float, aft: Float, stern: Float): Float { val t = y / l; return w * if (t > fore) { val q = (t - fore) / (1 - fore); (1 - q.pow(2.2f)).coerceAtLeast(0f).pow(.72f) } else if (t < -aft) { val q = (-t - aft) / (1 - aft); 1 - (1 - stern) * q * q } else 1f }
    /** A hull from ring to ring: [zs] are heights with a colour and how much narrower than the deck it is there. */
    private fun SMesh.hull(l: Float, w: Float, fore: Float, aft: Float, stern: Float, n: Int, deck: Int, deckK: Float, top: Float, bow: Float, bands: List<Triple<Float, Float, Pair<Int, Float>>>) {
        // the sides rise towards the bow
        fun lift(y: Float) = if (y > l * .35f) bow * ((y / l - .35f) / .65f).pow(2f) else 0f
        val ys = FloatArray(n + 1) { i -> val t = i / n.toFloat(); -l + 2 * l * (if (t > .5f) 1 - (1 - t) * (1 - t) * 2 * .9f - (1 - t) * .1f else t) }.also { it.sort(); it[n] = l }
        for (i in 0 until n) { val y0 = ys[i]; val y1 = ys[i + 1]; for (b in 0 until bands.size - 1) { val (z0, s0, c) = bands[b]; val (z1, s1, _) = bands[b + 1]
            fun x(y: Float, s: Float) = beam(y, l, w, fore, aft, stern) * s
            fun z(z: Float, y: Float) = if (z > 0f) z + lift(y) * z / top else z
            fun yy(y: Float, s: Float) = if (y > 0) y * (1 - (1 - s) * .10f) else y
                quad(x(y0, s0), yy(y0, s0), z(z0, y0), x(y1, s0), yy(y1, s0), z(z0, y1), x(y1, s1), yy(y1, s1), z(z1, y1), x(y0, s1), yy(y0, s1), z(z1, y0), c.first, c.second, y0, z0, y1, z1); quad(-x(y1, s0), yy(y1, s0), z(z0, y1), -x(y0, s0), yy(y0, s0), z(z0, y0), -x(y0, s1), yy(y0, s1), z(z1, y0), -x(y1, s1), yy(y1, s1), z(z1, y1), c.first, c.second, y0, z0, y1, z1) }
            val a = beam(y0, l, w, fore, aft, stern); val b = beam(y1, l, w, fore, aft, stern); quad(-a, y0, 0f + deckZ, a, y0, deckZ, b, y1, deckZ, -b, y1, deckZ, deck, deckK, 0f, 0f, a * 2, y1 - y0)
            if (i == 0) for (k in 0 until bands.size - 1) { val (z0, s0, c) = bands[k]; val (z1, s1, _) = bands[k + 1]; wall(-a * s0, y0, a * s1, y0, z0, z1, c.first, c.second, 0f, a * 2, 0f, z1 - z0) } } }
    private var deckZ = 0f

    private fun rail(m: SMesh, x0: Float, y0: Float, x1: Float, y1: Float, z: Float, c: Int = WHITE) { val l = hypot(x1 - x0, y1 - y0); val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; for (h in floatArrayOf(.38f, .72f, 1.06f)) m.block((x0 + x1) / 2, (y0 + y1) / 2, ux, uy, l, .045f, z + h - .02f, z + h + .02f, c); val n = max(1, (l / 1.7f).toInt()); for (i in 0..n) m.block(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, ux, uy, .05f, .05f, z, z + 1.06f, c) }
    /** A cabin with a row of windows one sees through; its ends are open in the middle. */
    private fun cabin(m: SMesh, x: Float, y0: Float, y1: Float, z: Float, h: Float, pane: Float, door: Float, near: Boolean, c: Int = WHITE, inn: Int = 0xE9E2D2) { val sill = z + .95f; val lin = z + h - .42f; val n = max(1, ((y1 - y0) / pane).toInt())
        for (e in floatArrayOf(-1f, 1f)) { fun side(xx: Float, a: Float, b: Float, za: Float, zb: Float, col: Int, k: Float, i: Boolean) { if ((e > 0) != i) m.wall(e * xx, a, e * xx, b, za, zb, col, k, 0f, b - a, 0f, zb - za) else m.wall(e * xx, b, e * xx, a, za, zb, col, k, 0f, b - a, 0f, zb - za) }
            side(x, y0, y1, z, sill, c, K.SIDING, false); side(x, y0, y1, lin, z + h, c, K.PLASTER, false); if (!near) { side(x, y0, y1, sill, lin, 0x2A3A44, K.WINDOWS, false); continue }
            m.style = 60; side(x - .1f, y0, y1, z, sill, inn, K.CABIN, true); side(x - .1f, y0, y1, lin, z + h, inn, K.CABIN, true); m.style = 255
            for (i in 0..n) m.box(e * (x - .05f), y0 + (y1 - y0) * i / n, .1f, .24f, sill, lin, c, K.PLASTER); for (i in 0 until n) { val a = y0 + (y1 - y0) * i / n + .12f; val b = y0 + (y1 - y0) * (i + 1) / n - .12f; side(x - .03f, a, b, sill, lin, 0x33434C, K.GLASS_SEE, false); side(x - .05f, a, b, sill, lin, 0x8FA5AE, K.GLASS_SEE, true) } }
        for (g in floatArrayOf(-1f, 1f)) { val y = if (g > 0) y1 else y0; for (e in floatArrayOf(-1f, 1f)) { val a = min(e * door, e * x); val b = max(e * door, e * x); m.box((a + b) / 2, y - g * .05f, b - a, .1f, z, z + h, c, K.PLASTER) }; m.box(0f, y - g * .05f, door * 2, .1f, z + 2.1f, z + h, c, K.PLASTER) } }
    private fun bench(m: SMesh, st: ArrayList<Float>, x: Float, y: Float, w: Float, z: Float, head: Float, near: Boolean, c: Int = 0x9A6A3C) { // [head] 0 or 180 looks along the boat, 90 or 270 across it
        val across = head == 90f || head == 270f; val a = head * PI.toFloat() / 180f; val ux = cos(a); val uy = -sin(a); val bx = -sin(a) * .24f; val by = -cos(a) * .24f; if (near) { m.block(x, y, ux, uy, w, .44f, z + .38f, z + .44f, c, K.WOOD); m.block(x + bx, y + by, ux, uy, w, .05f, z + .44f, z + .92f, c, K.WOOD); for (e in floatArrayOf(-1f, 1f)) m.block(x + ux * e * (w / 2 - .1f), y + uy * e * (w / 2 - .1f), ux, uy, .06f, .4f, z, z + .38f, 0x5A6066) } else m.block(x, y, ux, uy, w, .5f, z, z + .8f, c)
        val n = max(1, (w / .6f).toInt()); for (i in 0 until n) { val o = (i - (n - 1) / 2f) * .6f; st += listOf(x + ux * o, y + uy * o, z, head) }; if (across && w < 0) st.clear() }
    private fun ring(m: SMesh, x: Float, y: Float, z: Float, e: Float) { val n = 8; for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n; val b = a + 2 * PI.toFloat() / n; m.limb(x + e * .04f, y + cos(a) * .3f, z + sin(a) * .3f, x + e * .04f, y + cos(b) * .3f, z + sin(b) * .3f, .06f, .06f, .06f, .06f, 5, if (i % 2 == 0) 0xE8501E else 0xF4F1EA, 0f, false) } }

    val boats: Array<SBoat> by lazy { arrayOf(vapur(), motor(), carFerry()) }
    /** Which boat sails a line of [kind]. */
    fun boat(kind: Int): SBoat = boats[(kind - SWay.FERRY).coerceIn(0, 2)]

    /** The Bosphorus steamer of old: white, two decks, wooden benches, a buff funnel. */
    private fun vapur(): SBoat { val fl = ArrayList<Float>(); val bl = ArrayList<Float>(); val st = ArrayList<Float>(); val l = 28f; val w = 5.6f; val d = 1.55f; val up = 4.15f
        fun build(near: Boolean): SMesh = SMesh(1 shl 15).apply { st.clear(); fl.clear(); bl.clear(); deckZ = d
            hull(l, w, .30f, .55f, .55f, if (near) 22 else 14, 0x9A7A54, K.BOARDS, 2.65f, 1.1f, listOf(Triple(-1.8f, .72f, 0x7A2420 to K.PAINT0), Triple(.12f, .93f, 0x16202A to K.PAINT0), Triple(.95f, .97f, 0xF4F2EC to K.PAINT0), Triple(2.52f, 1f, 0x9A6A3C to K.WOOD), Triple(2.65f, 1f, WHITE to 0f)))
            // inside of the bulwark
            for (e in floatArrayOf(-1f, 1f)) { var y = -l + .3f; while (y < l - 3f) { if (y < -15f || y > 14f) { val a = beam(y, l, w, .3f, .55f, .55f) - .06f; val b = beam(y + 1.5f, l, w, .3f, .55f, .55f) - .06f; if (e > 0) wall(a, min(y + 1.5f, l), a, y, d, 2.6f, WHITE, K.PLASTER) else wall(-a, y, -b, y + 1.5f, d, 2.6f, WHITE, K.PLASTER) }; y += 1.5f } }
            cabin(this, 5.35f, -15f, 14f, d, 2.5f, 1.45f, 1.1f, near)
            // benches in rows on both sides of the way through, some along the windows
            var y = -12.6f; var i = 0; while (y < 12.6f) { for (e in floatArrayOf(-1f, 1f)) { bench(this, st, e * 3.3f, y, 3.4f, d, if (i % 2 == 0) 0f else 180f, near); if (near && i % 2 == 0) box(e * 3.3f, y + .95f, 1.6f, .5f, d + .68f, d + .72f, 0x7A4A28, K.WOOD) }; bl += listOf(1.6f, y - .28f, 5.2f, y + .28f, d, d + .9f, -5.2f, y - .28f, -1.6f, y + .28f, d, d + .9f); y += if (i % 2 == 0) 1.9f else 1.35f; i++ }
            // the upper deck, its floor and the ceiling under it
            box(0f, -1.5f, 11.1f, 33f, up - .14f, up, 0xEDEAE2, K.PLASTER); flat(-5.45f, -18f, 5.45f, 15f, up + .01f, 0xA58058, K.BOARDS, 10.9f, 33f); if (near) { style = 210; for (e in floatArrayOf(-2.6f, 2.6f)) quad(e - .07f, 13f, up - .15f, e + .07f, 13f, up - .15f, e + .07f, -14f, up - .15f, e - .07f, -14f, up - .15f, 0xFFF3D8, K.GLOW); style = 255 }
            cabin(this, 3.5f, -5f, 9f, up, 2.45f, 1.4f, .9f, near); y = -3.6f; i = 0; while (y < 8.2f) { for (e in floatArrayOf(-1f, 1f)) bench(this, st, e * 2.3f, y, 1.9f, up, if (i % 2 == 0) 0f else 180f, near); bl += listOf(1.35f, y - .26f, 3.3f, y + .26f, up, up + .9f, -3.3f, y - .26f, -1.35f, y + .26f, up, up + .9f); y += if (i % 2 == 0) 1.8f else 1.3f; i++ }
            // along the rail one sits looking out to sea; aft, rows under the awning
            for (e in floatArrayOf(-1f, 1f)) { y = -3.4f; while (y < 9f) { bench(this, st, e * 3.86f, y, 2.2f, up, if (e > 0) 90f else 270f, near); y += 2.6f }; bl += listOf(if (e > 0) 3.45f else -4.12f, -4.6f, if (e > 0) 4.12f else -3.45f, 9f, up, up + .9f) }
            y = -14.8f; while (y < -6f) { for (e in floatArrayOf(-1f, 1f)) bench(this, st, e * (if (y < -12f && e > 0) 1.2f else 2.6f), y, if (y < -12f && e > 0) 1.2f else 3.6f, up, 180f, near); if (y < -12f) bl += listOf(.6f, y - .28f, 1.8f, y + .28f, up, up + .9f) else bl += listOf(.8f, y - .28f, 4.4f, y + .28f, up, up + .9f); bl += listOf(-4.4f, y - .28f, -.8f, y + .28f, up, up + .9f); y += 1.45f }
            box(0f, -10.6f, 10f, 11.6f, 6.72f, 6.8f, 0xF2EEE2, K.PLASTER); for (e in floatArrayOf(-1f, 1f)) for (k in 0..3) limb(e * 4.8f, -16f + k * 3.6f, up, e * 4.8f, -16f + k * 3.6f, 6.72f, .05f, .05f, .05f, .05f, 5, WHITE, 0f, false)
            if (near) { for (e in floatArrayOf(-1f, 1f)) rail(this, e * 5.45f, -18f, e * 5.45f, 15f, up); rail(this, -5.45f, 15f, 5.45f, 15f, up); rail(this, -5.45f, -18f, 1.6f, -18f, up); for (e in floatArrayOf(-1f, 1f)) for (g in floatArrayOf(-11f, -2f, 7f)) ring(this, e * 5.5f, g, up + .62f, e) } else for (e in floatArrayOf(-1f, 1f)) box(e * 5.45f, -1.5f, .05f, 33f, up + .95f, up + 1.06f, WHITE)
            // stairs up from the open stern
            for (k in 0 until 10) box(3.1f, -24.2f + k * .66f, 1.3f, .66f, d + (up - d) * k / 10f, d + (up - d) * (k + 1) / 10f, 0x8A9298, K.PANEL); if (near) for (x in floatArrayOf(2.42f, 3.78f)) limb(x, -24.2f, d + .95f, x, -17.8f, up + .95f, .03f, .03f, .03f, .03f, 5, WHITE, 0f, false)
            // roof, wheelhouse with its windows all round, wings, mast, funnel, boats
            box(0f, 2f, 7.4f, 14.6f, 6.6f, 6.72f, 0xE6E2D8, K.PLASTER); cabin(this, 1.9f, 5.4f, 9f, 6.72f, 2.2f, .95f, .5f, near, WHITE, 0x8A6A48); wall(1.9f, 9.02f, -1.9f, 9.02f, 7.55f, 8.6f, 0x24323A, K.GLASS); wall(-1.9f, 5.38f, 1.9f, 5.38f, 7.6f, 8.5f, 0x24323A, K.GLASS); box(0f, 7.2f, 4.2f, 4f, 8.9f, 9f, 0xE6E2D8, K.PLASTER); box(0f, 8f, 9.6f, 1.2f, 6.62f, 6.74f, 0xE6E2D8, K.PLASTER)
            limb(0f, -1.6f, 6.7f, 0f, -2.1f, 10.4f, 1.02f, 1.3f, .95f, 1.2f, 14, 0xD9A441, K.PAINT0, false); limb(0f, -2.1f, 10.4f, 0f, -2.24f, 11.4f, .96f, 1.22f, .92f, 1.16f, 14, 0x17191C, K.PAINT0, false); limb(0f, -2.24f, 11.38f, 0f, -2.24f, 11.4f, .9f, 1.14f, .9f, 1.14f, 14, 0x0B0C0E)
            limb(0f, 6.6f, 9f, 0f, 6.2f, 13.6f, .11f, .11f, .06f, .06f, 6, 0xD9A441); limb(-1.1f, 6.4f, 11.8f, 1.1f, 6.4f, 11.8f, .03f, .03f, .03f, .03f, 4, 0xD9A441); box(0f, 6.75f, 1.5f, .2f, 10.2f, 10.35f, 0xF4F4F0); limb(0f, 25.4f, 2.9f, 0f, 25.8f, 6.4f, .07f, .07f, .04f, .04f, 5, 0xD9A441)
            for (e in floatArrayOf(-1f, 1f)) for (g in floatArrayOf(-1f, 3f)) { limb(e * 3f, g, 7.05f, e * 3f, g + 1.5f, 7.05f, .3f, .3f, .3f, .3f, 8, 0xF4F1EA); box(e * 3f, g + .75f, .7f, .8f, 6.72f, 6.85f, STEEL) }
            limb(0f, -27.2f, 2.4f, 0f, -28.4f, 5.6f, .05f, .05f, .03f, .03f, 5, WHITE); quad(0f, -28.3f, 4.4f, 0f, -29.95f, 4.3f, 0f, -29.95f, 5.4f, 0f, -28.4f, 5.5f, 0xD8101C, K.FLAG); quad(0f, -29.95f, 4.3f, 0f, -28.3f, 4.4f, 0f, -28.4f, 5.5f, 0f, -29.95f, 5.4f, 0xD8101C, K.FLAG, 1f, 0f, 0f, 1f)
            // seats on the open bow and stern
            for (e in floatArrayOf(-1f, 1f)) { bench(this, st, e * 2.6f, 16.4f, 2.6f, d, 0f, near); bench(this, st, e * 1.9f, 19.4f, 1.8f, d, 0f, near); bl += listOf(if (e > 0) 1.3f else -3.9f, 16.1f, if (e > 0) 3.9f else -1.3f, 16.7f, d, d + .9f, if (e > 0) 1f else -2.8f, 19.1f, if (e > 0) 2.8f else -1f, 19.7f, d, d + .9f) }
            box(0f, 23.6f, .9f, .9f, d, d + .7f, 0x2A3238, K.PANEL); bl += listOf(-.45f, 23.1f, .45f, 24f, d, d + .9f)
            val s = SDeck.R + .1f; fl += listOf(-5.2f + s, -14.9f, 5.2f - s, 13.9f, d, d, -.85f, -15.6f, .85f, 14.6f, d, d); // the saloon and its two doors
            fl += listOf(-4.9f, -23.6f, 4.9f, -15.2f, d, d, -3.8f, -26.4f, 3.8f, -23.6f, d, d, -5f, 14.2f, 5f, 17.6f, d, d, -4.2f, 17.6f, 4.2f, 20.6f, d, d, -2.9f, 20.6f, 2.9f, 23.8f, d, d)
            bl += listOf(2.45f, -23.3f, 3.75f, -17.6f, d, up - .5f)
            fl += listOf(2.6f, -24.2f, 3.6f, -17.6f, d, up); fl += listOf(-5.15f, -17.7f, 5.15f, 14.7f, up, up)
            // the cabin on top is entered by its two ends; the walls of both cabins
            for (e in floatArrayOf(-1f, 1f)) bl += listOf(if (e > 0) 3.4f else -3.5f, -5f, if (e > 0) 3.5f else -3.4f, 9f, up, up + 2.4f); for (g in floatArrayOf(-5f, 9f)) bl += listOf(-3.5f, g - .05f, -.9f, g + .05f, up, up + 2.4f, .9f, g - .05f, 3.5f, g + .05f, up, up + 2.4f) }
        val m = build(true); val f = floatArrayOf(-5.35f, -15f, 5.35f, 14f, up - .15f, -3.5f, -5f, 3.5f, 9f, 6.55f, -5f, -16.4f, 5f, -4.8f, 6.7f); val dk = SDeck(l, w, fl.toFloatArray(), bl.toFloatArray(), st.toFloatArray(), f); return SBoat(m, dk, 13f, d, build(false)) }

    /** A small motor boat of the short crossings: one saloon, benches on its roof. */
    private fun motor(): SBoat { val fl = ArrayList<Float>(); val bl = ArrayList<Float>(); val st = ArrayList<Float>(); val l = 13.5f; val w = 3.5f; val d = 1f; val up = 3.35f
        fun build(near: Boolean): SMesh = SMesh(1 shl 14).apply { st.clear(); fl.clear(); bl.clear(); deckZ = d
            hull(l, w, .25f, .6f, .72f, if (near) 18 else 12, 0xA58058, K.BOARDS, 1.9f, 1.2f, listOf(Triple(-1.2f, .7f, 0x7A2420 to K.PAINT0), Triple(.1f, .93f, 0x1F5FAE to K.PAINT0), Triple(.62f, .97f, 0xF4F2EC to K.PAINT0), Triple(1.78f, 1f, 0x9A6A3C to K.WOOD), Triple(1.9f, 1f, WHITE to 0f)))
            cabin(this, 3.25f, -7f, 7f, d, 2.25f, 1.3f, .8f, near); var y = -5.8f; var i = 0; while (y < 6.2f) { for (e in floatArrayOf(-1f, 1f)) bench(this, st, e * 2f, y, 2f, d, 0f, near, 0x2F5F9A); bl += listOf(1f, y - .26f, 3.1f, y + .26f, d, d + .9f, -3.1f, y - .26f, -1f, y + .26f, d, d + .9f); y += 1.25f; i++ }
            box(0f, -.6f, 6.8f, 16f, up - .12f, up, 0xEDEAE2, K.PLASTER); flat(-3.3f, -8.5f, 3.3f, 7.3f, up + .01f, 0xB9BDBF, K.BOARDS, 6.6f, 15.8f); if (near) quad(-.1f, 6.4f, up - .13f, .1f, 6.4f, up - .13f, .1f, -6.4f, up - .13f, -.1f, -6.4f, up - .13f, 0xFFF3D8, K.GLOW)
            y = -5.6f; while (y < 2.6f) { for (e in floatArrayOf(-1f, 1f)) bench(this, st, e * 1.9f, y, 2f, up, 0f, near, 0x2F5F9A); bl += listOf(.9f, y - .26f, 2.9f, y + .26f, up, up + .9f, -2.9f, y - .26f, -.9f, y + .26f, up, up + .9f); y += 1.3f }
            cabin(this, 1.5f, 3.9f, 6.6f, up, 2.05f, .85f, .4f, near, WHITE, 0x8A6A48); wall(1.5f, 6.62f, -1.5f, 6.62f, up + .85f, up + 1.8f, 0x24323A, K.GLASS); wall(-1.5f, 3.88f, 1.5f, 3.88f, up + .1f, up + 1.8f, 0xE6E2D8, K.PLASTER); box(0f, 5.2f, 3.6f, 3.4f, up + 2.05f, up + 2.15f, 0xE6E2D8, K.PLASTER); bl += listOf(-1.5f, 3.8f, 1.5f, 6.7f, up, up + 2f)
            box(0f, -1.6f, 6.2f, 9.6f, up + 2.2f, up + 2.26f, 0x2F6FB0, K.PLASTER); for (e in floatArrayOf(-1f, 1f)) for (k in 0..2) limb(e * 3f, -6.2f + k * 4.6f, up, e * 3f, -6.2f + k * 4.6f, up + 2.2f, .035f, .035f, .035f, .035f, 5, WHITE, 0f, false)
            if (near) { for (e in floatArrayOf(-1f, 1f)) { rail(this, e * 3.3f, -8.5f, e * 3.3f, 7.3f, up); ring(this, e * 3.36f, -3f, up + .6f, e); ring(this, e * 3.36f, 2f, up + .6f, e) }; rail(this, -3.3f, 7.3f, 3.3f, 7.3f, up); rail(this, -3.3f, -8.5f, .9f, -8.5f, up) }
            for (k in 0 until 8) box(1.7f, -12f + k * .52f, 1f, .52f, d + (up - d) * k / 8f, d + (up - d) * (k + 1) / 8f, 0x8A9298, K.PANEL)
            limb(0f, 4.6f, up + 2.1f, 0f, 4.3f, up + 4.6f, .06f, .06f, .04f, .04f, 5, WHITE); limb(0f, -13f, 1.8f, 0f, -13.8f, 4.2f, .04f, .04f, .03f, .03f, 5, WHITE); quad(0f, -13.6f, 3.3f, 0f, -14.8f, 3.25f, 0f, -14.8f, 4.05f, 0f, -13.75f, 4.1f, 0xD8101C, K.FLAG); quad(0f, -14.8f, 3.25f, 0f, -13.6f, 3.3f, 0f, -13.75f, 4.1f, 0f, -14.8f, 4.05f, 0xD8101C, K.FLAG, 1f, 0f, 0f, 1f)
            for (e in floatArrayOf(-1f, 1f)) for (g in -2..2) limb(e * 3.52f, g * 2.6f - .3f, .9f, e * 3.52f, g * 2.6f + .3f, .9f, .16f, .3f, .16f, .3f, 7, 0x17181A)
            fl += listOf(-2.9f, -6.9f, 2.9f, 6.9f, d, d, -.55f, -7.6f, .55f, 7.6f, d, d, -2.9f, -11.8f, 2.9f, -7.2f, d, d, -2.9f, 7.2f, 2.9f, 8.4f, d, d, -1.9f, 8.4f, 1.9f, 10.2f, d, d, 1.35f, -12.2f, 2.05f, -8.1f, d, up, -3f, -8.2f, 3f, 7f, up, up); bl += listOf(1.25f, -11.4f, 2.15f, -7.9f, d, up - .5f) }
        val m = build(true); return SBoat(m, SDeck(l, w, fl.toFloatArray(), bl.toFloatArray(), st.toFloatArray(), floatArrayOf(-3.25f, -7f, 3.25f, 7f, up - .13f, -3.1f, -6.4f, 3.1f, 3.2f, up + 2.2f)), 8f, d, build(false)) }

    /** A ferry for cars, the same at both ends, its bridge standing over the deck. */
    private fun carFerry(): SBoat { val l = 36f; val w = 8f; val d = 1.5f; val st = ArrayList<Float>(); val slots = ArrayList<Float>(); for (x in floatArrayOf(-3.6f, 0f, 3.6f)) for (i in -4..4) if (StreetShapes.mix(i * 7, (x * 10).toInt()) % 5 != 0) slots += listOf(x, i * 5.9f, (StreetShapes.mix(i, x.toInt() + 9) % 6).toFloat())
        val bl = ArrayList<Float>(); for (i in 0 until slots.size / 3) bl += listOf(slots[i * 3] - 1f, slots[i * 3 + 1] - 2.4f, slots[i * 3] + 1f, slots[i * 3 + 1] + 2.4f, d, d + 1.5f); for (e in floatArrayOf(-1f, 1f)) bl += listOf(if (e > 0) 6.2f else -7.9f, -9f, if (e > 0) 7.9f else -6.2f, 9f, d, d + 6f)
        fun build(near: Boolean) = SMesh(1 shl 14).apply { st.clear(); deckZ = d
            for (e in floatArrayOf(-1f, 1f)) { val ends = floatArrayOf(-l, -l * .82f, l * .82f, l); for (i in 0 until 3) { val a = ends[i]; val b = ends[i + 1]; val wa = if (i == 0) w * .72f else w; val wb = if (i == 2) w * .72f else w; fun s(z0: Float, z1: Float, k0: Float, k1: Float, c: Int) { if (e > 0) quad(wa * k0, a, z0, wb * k0, b, z0, wb * k1, b, z1, wa * k1, a, z1, c, K.PAINT0) else quad(-wb * k0, b, z0, -wa * k0, a, z0, -wa * k1, a, z1, -wb * k1, b, z1, c, K.PAINT0) }; s(-1.4f, .15f, .8f, .96f, 0x7A2420); s(.15f, d + 1.1f, .96f, 1f, 0x1C3A5E); if (e > 0) wall(wb - .12f, b, wa - .12f, a, d, d + 1.1f, 0xE8E6E0, K.PLASTER) else wall(-wa + .12f, a, -wb + .12f, b, d, d + 1.1f, 0xE8E6E0, K.PLASTER) }
                // the ramp, drawn up
                quad(-w * .6f * e, e * (l - .3f), d, w * .6f * e, e * (l - .3f), d, w * .6f * e, e * (l + 1.6f), d + 2.9f, -w * .6f * e, e * (l + 1.6f), d + 2.9f, 0x8A9298, K.PANEL); quad(w * .6f * e, e * (l - .3f), d, -w * .6f * e, e * (l - .3f), d, -w * .6f * e, e * (l + 1.6f), d + 2.9f, w * .6f * e, e * (l + 1.6f), d + 2.9f, 0x6A7278, K.PANEL)
                box(e * 7f, 0f, 1.7f, 18f, d, 6.6f, WHITE, K.PLASTER); wall(if (e > 0) 7.87f else -7.87f, if (e > 0) -8f else 8f, if (e > 0) 7.87f else -7.87f, if (e > 0) 8f else -8f, 3f, 5.4f, 0x2A3A44, K.WINDOWS, 0f, 16f, 0f, 2.4f); if (near) for (g in floatArrayOf(-6f, 0f, 6f)) ring(this, e * 7.9f, g, 2.6f, e)
                bench(this, st, e * 5.7f, -5f, 3f, d, if (e > 0) 270f else 90f, near); bench(this, st, e * 5.7f, 5f, 3f, d, if (e > 0) 270f else 90f, near) }
            quad(-w * .72f, -l, d, w * .72f, -l, d, w, -l * .82f, d, -w, -l * .82f, d, 0x5E7A62, K.PLASTER); flat(-w, -l * .82f, w, l * .82f, d, 0x5E7A62, K.PLASTER, 16f, 60f); quad(-w, l * .82f, d, w, l * .82f, d, w * .72f, l, d, -w * .72f, l, d, 0x5E7A62, K.PLASTER); for (x in floatArrayOf(-1.8f, 1.8f)) flat(x - .06f, -27f, x + .06f, 27f, d + .01f, 0xF2F2EA, K.PLASTER)
            box(0f, 0f, 15.6f, 11f, 6.6f, 6.9f, 0xEDEAE2, K.PLASTER); cabin(this, 6.2f, -4.4f, 4.4f, 6.9f, 2.5f, 1.4f, .8f, false); box(0f, 0f, 13.2f, 9.6f, 9.4f, 9.55f, 0xE6E2D8, K.PLASTER); cabin(this, 2.2f, -1.9f, 1.9f, 9.55f, 2.2f, .9f, .2f, false); for (e in floatArrayOf(-1f, 1f)) { if (e > 0) wall(2.2f, 1.92f, -2.2f, 1.92f, 10.4f, 11.5f, 0x24323A, K.GLASS) else wall(-2.2f, -1.92f, 2.2f, -1.92f, 10.4f, 11.5f, 0x24323A, K.GLASS); limb(e * 5.4f, 0f, 9.5f, e * 5.4f, 0f, 12.6f, .55f, .8f, .5f, .7f, 10, 0xD9A441, K.PAINT0) }; box(0f, 0f, 4.9f, 4.4f, 11.75f, 11.85f, 0xE6E2D8, K.PLASTER); limb(0f, 0f, 11.8f, 0f, 0f, 15.4f, .1f, .1f, .05f, .05f, 5, WHITE) }
        val m = build(true); return SBoat(m, SDeck(l, w, floatArrayOf(-7.4f, -28.5f, 7.4f, 28.5f, d, d, -5f, -34f, 5f, 34f, d, d), bl.toFloatArray(), st.toFloatArray(), floatArrayOf(-7.8f, -5.5f, 7.8f, 5.5f, 6.5f)), 15f, d, build(false), slots.toFloatArray()) }

    /** The ships that pass: 0 a bulk carrier with cranes, 1 a container ship, 2 a tanker, 3 a small coaster, 4 a fishing boat. Their hull takes the tint. */
    const val SHIPS = 5
    fun halfShip(i: Int) = floatArrayOf(92f, 110f, 84f, 46f, 8f)[i]
    fun ship(i: Int): SMesh = SMesh(1 shl 13).apply { val l = halfShip(i); val w = floatArrayOf(14f, 16f, 13.5f, 6.8f, 2.4f)[i]; val d = floatArrayOf(7f, 8f, 5.5f, 3.2f, 1.2f)[i]; deckZ = d
        hull(l, w, .72f, .8f, if (i == 4) .7f else .82f, 18, intArrayOf(0x7A3A2E, 0x5A6A5E, 0x8A3A30, 0x4E6A56, 0xA58058)[i], K.PLASTER, d + (if (i == 4) .5f else 1f), d * .55f, listOf(Triple(-3f.coerceAtLeast(-d * .5f), .92f, 0x8A2A24 to K.PLASTER), Triple(d * .16f, .99f, 0xFFFFFF to K.TINT), Triple(d + (if (i == 4) .5f else 1f), 1f, WHITE to 0f)))
        if (i == 4) { box(0f, -2.6f, 2.6f, 3f, d, d + 2.2f, WHITE, K.PLASTER); box(0f, -2.6f, 2.64f, 2.4f, d + 1.2f, d + 1.8f, 0x24323A, K.GLASS); box(0f, -2.6f, 3f, 3.5f, d + 2.2f, d + 2.3f, 0x2F6FB0, K.PLASTER); limb(0f, 1f, d, 0f, 1f, d + 5f, .08f, .08f, .05f, .05f, 5, 0x9A6A3C); limb(0f, 1f, d + 1.2f, 0f, 5.6f, d + 4.2f, .05f, .05f, .04f, .04f, 4, 0x9A6A3C); ball(0f, 4f, d + .2f, 1.4f, 1.6f, .7f, 0x2F7A5A, K.PLASTER, 8, 4); return@apply }
        // the house aft, with its rows of cabins, the bridge right across, the funnel
        val hy = -l * .74f; val hh = floatArrayOf(17f, 20f, 15f, 8f)[i]; val hd = l * .13f; box(0f, hy, w * 1.5f, hd, d, d + hh, WHITE, K.PLASTER); for (e in floatArrayOf(-1f, 1f)) { val x = e * w * .751f; if (e > 0) wall(x, hy - hd * .45f, x, hy + hd * .45f, d + 2.4f, d + hh - 3f, 0xF1EFE8, K.WINDOWS, 0f, hd * .9f, 0f, hh - 5.4f) else wall(x, hy + hd * .45f, x, hy - hd * .45f, d + 2.4f, d + hh - 3f, 0xF1EFE8, K.WINDOWS, 0f, hd * .9f, 0f, hh - 5.4f) }; wall(w * .7f, hy + hd / 2 + .1f, -w * .7f, hy + hd / 2 + .1f, d + 2.4f, d + hh - 3f, 0xF1EFE8, K.WINDOWS, 0f, w * 1.4f, 0f, hh - 5.4f)
        box(0f, hy + hd * .3f, w * 2f, hd * .4f, d + hh, d + hh + 2.6f, WHITE, K.PLASTER); box(0f, hy + hd * .3f, w * 2f + .1f, hd * .4f + .1f, d + hh + 1f, d + hh + 2f, 0x1C2A32, K.GLASS); box(0f, hy - hd * .25f, w * .5f, hd * .35f, d + hh, d + hh + 4.5f, 0xFFFFFF, K.TINT); box(0f, hy - hd * .25f, w * .5f + .1f, hd * .35f + .1f, d + hh + 4.5f, d + hh + 5.4f, DARK); limb(0f, hy + hd * .3f, d + hh + 2.6f, 0f, hy + hd * .3f, d + hh + 9f, .3f, .3f, .15f, .15f, 5, 0xE8E6E0); limb(0f, l * .88f, d + 2f, 0f, l * .88f, d + 13f * hh / 17f, .3f, .3f, .15f, .15f, 5, 0xE8E6E0)
        when (i) { 0, 3 -> { val n = if (i == 0) 5 else 2; for (k in 0 until n) { val y = -l * .5f + l * 1.25f * (k + .5f) / n; box(0f, y, w * 1.3f, l * 1.25f / n * .72f, d, d + 2f, 0x9AA39A, K.PANEL); if (i == 0 && k > 0) { val cy = y - l * .625f / n; limb(0f, cy, d, 0f, cy, d + 17f, 1.2f, 1.2f, 1f, 1f, 8, 0xE0B93A); box(0f, cy, 3f, 3f, d + 14f, d + 18f, 0xE0B93A, K.PANEL); limb(0f, cy + 1f, d + 15f, 0f, cy + 19f, d + 11f, .6f, .6f, .35f, .35f, 5, 0xE0B93A) } } }
            1 -> { val cs = intArrayOf(0xB5402A, 0x2B5F8A, 0x3E7A4E, 0xD8872E, 0x8A8F94, 0xC9B79A, 0x6A2A3A); for (b in 0 until 9) { val y = -l * .56f + b * l * .145f; val hi = 2 + StreetShapes.mix(b, 3) % 4; for (c in -2..2) for (z in 0 until max(1, hi - StreetShapes.mix(b * 5, c) % 2)) box(c * w * .36f, y, w * .345f, l * .135f, d + 1.2f + z * 2.9f, d + 1.2f + (z + 1) * 2.9f - .1f, cs[StreetShapes.mix(b * 11 + c, z) % cs.size], K.PANEL) } }
            2 -> { box(0f, 0f, 1.6f, l * 1.3f, d + 1f, d + 2.1f, 0x9A4A3A, K.PANEL); for (k in 0 until 5) { val y = -l * .45f + k * l * .24f; for (e in floatArrayOf(-1f, 1f)) limb(e * w * .5f, y, d, e * w * .5f, y, d + 1.8f, 1.3f, 1.3f, 1.3f, 1.3f, 8, 0xB0A89A, K.PANEL) }; limb(0f, l * .1f, d, 0f, l * .1f, d + 11f, .7f, .7f, .5f, .5f, 7, 0xE8E6E0); limb(0f, l * .1f, d + 9f, w * .5f, l * .1f + 8f, d + 11f, .3f, .3f, .2f, .2f, 5, 0xE8E6E0) } } }
}
