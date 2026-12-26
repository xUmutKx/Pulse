package com.umutk.pulse.extras.maps

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * İstiklal, the great street of Pera: houses of stone from wall to wall, a pavement of granite with the rails of the little red tram in the middle, its wire above,
 * lace of lights hung across, long banners on the fronts and lanterns between them.
 */
internal object StreetGrand {
    /** The way of the tram from Tünel to Taksim, as the map has it. */
    private val LINE = doubleArrayOf(41.02772, 28.97434, 41.02848, 28.97449, 41.02884, 28.97477, 41.02909, 28.975, 41.0292, 28.97509, 41.02937, 28.9752, 41.02956, 28.97528, 41.02995, 28.97542, 41.03039, 28.97558, 41.03063, 28.97566, 41.03126, 28.97588, 41.03164, 28.97604, 41.03199, 28.97615, 41.03229, 28.97628, 41.03256, 28.97641, 41.03288, 28.97658, 41.03318, 28.97672, 41.03331, 28.97683, 41.03337, 28.97691, 41.03347, 28.9771, 41.03355, 28.97729,
        41.03366, 28.97759, 41.03379, 28.97792, 41.03405, 28.97862, 41.0346, 28.97996, 41.03487, 28.98065, 41.03518, 28.9814, 41.03562, 28.98251, 41.03591, 28.98324, 41.03623, 28.9844, 41.03632, 28.98455, 41.03659, 28.98489)
    private const val HALF = 7.4f
    fun here(lat: Double, lon: Double) = lat in 41.0180..41.0460 && lon in 28.9640..28.9960
    /** The old town round the street, where new blocks are the exception. */
    fun pera(lat: Double, lon: Double) = lat in 41.0225..41.0372 && lon in 28.9705..28.9850
    /** How far a place lies from the street, in metres. */
    fun off(lat: Double, lon: Double): Float { if (!here(lat, lon)) return 1e6f; val kx = 111320.0 * cos(Math.toRadians(lat)); var d = 1e6f; for (j in 0 until LINE.size / 2 - 1) d = min(d, StreetShapes.dist(0f, 0f, ((LINE[j * 2 + 1] - lon) * kx).toFloat(), ((LINE[j * 2] - lat) * 110540).toFloat(), ((LINE[j * 2 + 3] - lon) * kx).toFloat(), ((LINE[j * 2 + 2] - lat) * 110540).toFloat())); return d }

    /** The fronts that stand there: limestone, marble, a few in brick or in the lines of the thirties. */
    private val STONE = arrayOf("İstiklal grand", "Botter", "Pera grey", "Teşvikiye palace", "Galata stone", "Nişantaşı pearl", "Levantine ivory", "Vakıf han", "Paris", "Art nouveau", "Gümüşsuyu", "Akaretler terrace", "Han of the traders", "Beşiktaş brick", "Maçka deco", "Levantine pink", "Moda brick", "Talimhane grey", "Bosphorus white", "Armenian stone")
    fun name(s: Int) = STONE[StreetShapes.mix(s, 41) % STONE.size]
    /** Its floors where the map says nothing. */
    fun floors(s: Int, area: Float) = if (area < 45f) 3 + s % 2 else 4 + StreetShapes.mix(s, 9) % 3

    private fun line(lat0: Double, lon0: Double): FloatArray { val kx = 111320.0 * cos(Math.toRadians(lat0)); return FloatArray(LINE.size) { if (it % 2 == 0) ((LINE[it + 1] - lon0) * kx).toFloat() else ((LINE[it - 1] - lat0) * 110540).toFloat() } }
    /** Steps along the street: place, direction, number. */
    private inline fun walk(p: FloatArray, step: Float, first: Float, f: (Float, Float, Float, Float, Int) -> Unit) { var a = first; var k = 0; for (i in 0 until p.size / 2 - 1) { val dx = p[i * 2 + 2] - p[i * 2]; val dy = p[i * 2 + 3] - p[i * 2 + 1]; val l = hypot(dx, dy); if (l < .05f) continue; while (a < l) { f(p[i * 2] + dx / l * a, p[i * 2 + 1] + dy / l * a, dx / l, dy / l, k); a += step; k++ }; a -= l } }

    /** The pavement: slabs of granite from house to house, a darker band under the tram, its four rails and the gutters beside. */
    fun pave(lat0: Double, lon0: Double, cx: Float, cy: Float, g: SMesh) { if (!here(lat0, lon0)) return; val p = line(lat0, lon0); val n = p.size / 2
        fun band(a: Float, b: Float, c: Int, k: Float, r: Float) { for (i in 0 until n - 1) { if (StreetShapes.dist(cx, cy, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]) > r) continue; val e = FloatArray(8); for (j in 0..1) { val v = i + j; val q = maxOf(0, v - 1); val w = min(n - 1, v + 1); val dx = p[w * 2] - p[q * 2]; val dy = p[w * 2 + 1] - p[q * 2 + 1]; val l = hypot(dx, dy).coerceAtLeast(.01f); e[j * 4] = p[v * 2] + dy / l * b; e[j * 4 + 1] = p[v * 2 + 1] - dx / l * b; e[j * 4 + 2] = p[v * 2] + dy / l * a; e[j * 4 + 3] = p[v * 2 + 1] - dx / l * a }
                g.quad(e[0], e[1], 0f, e[4], e[5], 0f, e[6], e[7], 0f, e[2], e[3], 0f, c, k) } }
        band(-HALF, HALF, 0xA7A39B, K.SLAB, 420f); band(-1.55f, 1.55f, 0x8E8A84, K.COBBLE, 420f)
        for (e in floatArrayOf(-3.9f, 3.9f)) band(e - .16f, e + .16f, 0x77736D, K.SLAB, 200f)
        for (e in floatArrayOf(-.5f, .5f)) { band(e - .11f, e + .11f, 0x6A6863, K.FLAT, 260f); band(e - .045f, e + .03f, 0xB9BDC1, K.PANEL, 260f); band(e + .055f, e + .08f, 0x26282B, K.FLAT, 120f) } }

    interface Site { fun near(x: Float, y: Float): Boolean; fun free(x: Float, y: Float): Boolean; fun high(x: Float, y: Float): SMesh; fun hang(m: SMesh, from: Int, x0: Float, y0: Float, x1: Float, y1: Float) }

    private val CLOTHS = arrayOf(intArrayOf(0x7E2028, 0xEAD9B0), intArrayOf(0x2C4F52, 0xE6D8B4), intArrayOf(0xB98A34, 0x4A2A1A), intArrayOf(0x5A5E38, 0xEADDB8), intArrayOf(0x2E3850, 0xD8BE84))
    private val BOARDS = arrayOf(intArrayOf(0x17181A, 0xD9B45A), intArrayOf(0x5E1820, 0xF0DDB0), intArrayOf(0x1E3A2C, 0xE2C274), intArrayOf(0x1F2C46, 0xF0E6CC), intArrayOf(0xE9DCC0, 0x5A2A1A), intArrayOf(0x4A2C1A, 0xE8CC8C), intArrayOf(0xEFE6D2, 0x1F3A5A), intArrayOf(0x2F4A4E, 0xF0DDB0), intArrayOf(0x7A4A1E, 0xF6E6C0))
    /** A shop's board as it hung there long ago. */
    fun sign(s: SSign, seed: Int): SSign { val c = BOARDS[StreetShapes.mix(seed, 71) % BOARDS.size]; return SSign(s.text, c[0], c[1], s.icon, false, true) }
    fun dress(lat0: Double, lon0: Double, o: Site) { if (!here(lat0, lon0)) return; val p = line(lat0, lon0)
        /** How far the wall is on one side. */
        fun wall(x: Float, y: Float, nx: Float, ny: Float): Float { var d = 3.4f; while (d < 13f) { if (!o.free(x + nx * d, y + ny * d)) return d; d += .2f }; return -1f }
        fun wire(m: SMesh, x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, sag: Float, r: Float = .012f, c: Int = 0x24262A, n: Int = 8) { val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.1f); val nx = -(y1 - y0) / l * r; val ny = (x1 - x0) / l * r; for (i in 0 until n) { val t = i / n.toFloat(); val u = (i + 1f) / n; val za = z0 + (z1 - z0) * t - sag * 4 * t * (1 - t); val zb = z0 + (z1 - z0) * u - sag * 4 * u * (1 - u); val ax = x0 + (x1 - x0) * t; val ay = y0 + (y1 - y0) * t; val bx = x0 + (x1 - x0) * u; val by = y0 + (y1 - y0) * u; m.quad(ax - nx, ay - ny, za, bx - nx, by - ny, zb, bx + nx, by + ny, zb + r * 1.6f, ax + nx, ay + ny, za + r * 1.6f, c) } }
        // ---- the tram's own wire, held by thin ones from house to house
        var was: FloatArray? = null
        walk(p, 26f, 8f) { x, y, ux, uy, k -> val a = wall(x, y, -uy, ux); val b = wall(x, y, uy, -ux); val here = o.near(x, y); if (here) { val m = o.high(x, y); val f = m.n; if (a > 0 && b > 0) wire(m, x - uy * a, y + ux * a, 7.1f, x + uy * b, y - ux * b, 7.1f, .75f); was?.let { wire(m, it[0], it[1], 6.35f, x, y, 6.35f, .12f, .016f, 0x2A2622, 4) }; o.hang(m, f, x, y, x, y) }; was = if (here) floatArrayOf(x, y) else null }
        // ---- curtains of light across the street
        walk(p, 21f, 15f) { x, y, ux, uy, k -> if (o.near(x, y)) { val a = wall(x, y, -uy, ux); val b = wall(x, y, uy, -ux); if (a > 0 && b > 0) { val m = o.high(x, y); val f = m.n; val x0 = x - uy * (a - .1f); val y0 = y + ux * (a - .1f); val x1 = x + uy * (b - .1f); val y1 = y - ux * (b - .1f); val w = a + b - .2f; val top = 9.6f; val dx = (x1 - x0) / w; val dy = (y1 - y0) / w
            fun at(q: Float) = top - .5f * 4 * (q / w) * (1 - q / w)
            wire(m, x0, y0, top, x1, y1, top, .5f, .014f, 0x1E2024, 8)
            fun bulb(q: Float, z: Float, r: Float, c: Int) { val px = x0 + dx * q; val py = y0 + dy * q; m.quad(px - dx * r, py - dy * r, z, px, py, z - r, px + dx * r, py + dy * r, z, px, py, z + r, c, K.GLOW); m.quad(px + dx * r, py + dy * r, z, px, py, z - r, px - dx * r, py - dy * r, z, px, py, z + r, c, K.GLOW) }
            /** A line of light in the plane of the curtain. */
            fun ray(q0: Float, z0: Float, q1: Float, z1: Float, r: Float, c: Int) { val l = hypot(q1 - q0, z1 - z0).coerceAtLeast(.01f); val a0 = -(z1 - z0) / l * r; val b0 = (q1 - q0) / l * r; for (s in 0..1) { val e = if (s == 0) 1f else -1f; m.quad(x0 + dx * (q0 - a0 * e), y0 + dy * (q0 - a0 * e), z0 - b0 * e, x0 + dx * (q1 - a0 * e), y0 + dy * (q1 - a0 * e), z1 - b0 * e, x0 + dx * (q1 + a0 * e), y0 + dy * (q1 + a0 * e), z1 + b0 * e, x0 + dx * (q0 + a0 * e), y0 + dy * (q0 + a0 * e), z0 + b0 * e, c, K.GLOW) } }
            val warm = 0xFFE2A8; val cold = 0xEAF2FF
            if (k % 2 == 0) { // strings that hang down, longer and shorter, as a lace edge
                val n = (w / .55f).toInt(); for (i in 1 until n) { val q = w * i / n; val z = at(q); val long = .45f + .75f * kotlin.math.abs(sin(i * .55f)); var e = .16f; while (e < long) { bulb(q, z - e, .032f, if (i % 3 == 0) cold else warm); e += .2f } } }
            else { // rosettes of light, a big one in the middle
                for (g in -1..1) { val q = w / 2 + g * w * .28f; val r = if (g == 0) .95f else .62f; val z = at(q) - r - .12f; for (i in 0 until 8) { val h = i * .7854f; val c = cos(h); val s = sin(h); ray(q + c * r * .18f, z + s * r * .18f, q + c * r, z + s * r, .016f, warm); for (e in floatArrayOf(-.42f, .42f)) ray(q + c * r * .62f, z + s * r * .62f, q + cos(h + e) * r * .88f, z + sin(h + e) * r * .88f, .012f, cold); bulb(q + c * r, z + s * r, .05f, cold) }
                    for (i in 0 until 16) { val h = i * .3927f; val h1 = h + .3927f; ray(q + cos(h) * r * .3f, z + sin(h) * r * .3f, q + cos(h1) * r * .3f, z + sin(h1) * r * .3f, .014f, warm) } }
                val n = (w / .8f).toInt(); for (i in 1 until n) { val q = w * i / n; bulb(q, at(q) - .06f, .034f, warm) } }
            o.hang(m, f, x, y, x, y) } } }
        // ---- banners and lanterns on the fronts
        walk(p, 11f, 5f) { x, y, ux, uy, k -> if (o.near(x, y)) for (e in floatArrayOf(-1f, 1f)) { val s = StreetShapes.mix(k * 2 + (if (e > 0) 1 else 0), 613); val nx = -uy * e; val ny = ux * e; val d = wall(x, y, nx, ny); if (d < 0f) continue; val m = o.high(x, y); val f = m.n; fun px(t: Float): Float { return x + nx * (d - t) }; fun py(t: Float): Float { return y + ny * (d - t) }
            if ((k + (if (e > 0) 1 else 0)) % 2 == 0) { val c = CLOTHS[(k / 6) % CLOTHS.size]; val z1 = 8.3f; val z0 = 5.1f
                for (z in floatArrayOf(z1 + .04f, z0 - .04f)) m.limb(px(-.1f), py(-.1f), z, px(1.12f), py(1.12f), z, .02f, .02f, .02f, .02f, 5, 0x202226, K.PANEL)
                fun cloth(t0: Float, t1: Float, a: Float, b: Float, col: Int, lift: Float, k1: Float) { for (g in 0..1) { val r = if (g == 0) lift else -lift; val q0 = if (g == 0) t0 else t1; val q1 = if (g == 0) t1 else t0; m.quad(px(q0) + ux * r, py(q0) + uy * r, a, px(q1) + ux * r, py(q1) + uy * r, a, px(q1) + ux * r, py(q1) + uy * r, b, px(q0) + ux * r, py(q0) + uy * r, b, col, k1) } }
                cloth(.2f, 1.05f, z0, z1, c[0], .004f, K.CLOTH); cloth(.27f, .98f, z0 + .1f, z0 + .13f, c[1], .009f, K.CLOTH); cloth(.27f, .98f, z1 - .13f, z1 - .1f, c[1], .009f, K.CLOTH)
                // a tulip, or a diamond and stars, woven into the middle
                val mid = .625f; val zc = (z0 + z1) / 2; for (g in 0..1) { val r = if (g == 0) .009f else -.009f; fun v(t: Float, z: Float): FloatArray { return floatArrayOf(px(mid + (if (g == 0) t else -t)) + ux * r, py(mid + (if (g == 0) t else -t)) + uy * r, z) }
                    fun leaf(a0: Float, b0: Float, a1: Float, b1: Float, a2: Float, b2: Float, a3: Float, b3: Float) { val q = arrayOf(v(a0, zc + b0), v(a1, zc + b1), v(a2, zc + b2), v(a3, zc + b3)); m.quad(q[0][0], q[0][1], q[0][2], q[1][0], q[1][1], q[1][2], q[2][0], q[2][1], q[2][2], q[3][0], q[3][1], q[3][2], c[1], K.CLOTH) }
                    if (k / 6 % 2 == 0) { leaf(0f, -.35f, .1f, 0f, 0f, .62f, -.1f, 0f); leaf(0f, -.35f, .24f, -.1f, .3f, .5f, .12f, .1f); leaf(0f, -.35f, -.12f, .1f, -.3f, .5f, -.24f, -.1f); leaf(-.012f, -1f, .012f, -1f, .012f, -.35f, -.012f, -.35f); leaf(0f, -.95f, .16f, -.72f, .22f, -.45f, .05f, -.75f) }
                    else for (i in -2..2) { val h = if (i % 2 == 0) .2f else .1f; leaf(0f, i * .42f - h, h * .8f, i * .42f, 0f, i * .42f + h, -h * .8f, i * .42f) } } }
            else { // a lantern on a curled iron arm
                val z = 4.6f + s % 3 * .1f; val iron = 0x1F2326; m.limb(px(-.05f), py(-.05f), z, px(.85f), py(.85f), z + .12f, .025f, .025f, .02f, .02f, 6, iron, K.IRON); var a0 = px(0f); var b0 = py(0f); var z0 = z - .55f; for (i in 1..6) { val h = i * .26f; val t = sin(h) * .72f; val zz = z - .55f + (1 - cos(h)) * .55f; m.limb(a0, b0, z0, px(t), py(t), zz, .016f, .016f, .016f, .016f, 5, iron, K.IRON, false); a0 = px(t); b0 = py(t); z0 = zz }
                val lx = px(.85f); val ly = py(.85f); m.limb(lx, ly, z + .1f, lx, ly, z - .02f, .02f, .02f, .02f, .02f, 5, iron, K.IRON); m.limb(lx, ly, z - .14f, lx, ly, z - .02f, .2f, .2f, .03f, .03f, 8, iron, K.IRON); m.limb(lx, ly, z - .52f, lx, ly, z - .14f, .1f, .1f, .165f, .165f, 8, 0xFFE9BE, K.GLOW); m.limb(lx, ly, z - .58f, lx, ly, z - .52f, .04f, .04f, .11f, .11f, 8, iron, K.IRON) }
            o.hang(m, f, x, y, x, y) } }
    }
}
