package com.umutk.pulse.extras.maps

import com.umutk.pulse.extras.maps.StreetShapes.leaves
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The gardens of the great palaces: gravel walks between clipped box, beds of flowers, pools, statues, lamps and old trees. Laid by hand over what the map has there. */
internal object StreetGardens {
    /** What the town lets the gardener do. */
    interface Site : StreetPlace.Site {
        /** Whether a point is on no road and in no water, a hand's breadth beside a walk included. */ fun open(x: Float, y: Float, but: SRoad?, pad: Float): Boolean
        fun fine(x: Float, y: Float): SMesh
        fun wide(x: Float, y: Float): SMesh
        fun light(x: Float, y: Float, r: Float)
        fun lay(p: FloatArray, c: Int, k: Float, grows: Int)
        fun solid(x: Float, y: Float, ux: Float, uy: Float, sx: Float, sy: Float)
    }

    /** Middle, half width in metres, which way the axis runs in degrees, how the houses in the grounds are painted. */
    private class Estate(val lat: Double, val lon: Double, val r: Float, val turn: Float, val wash: Int = 0xEFE7D6)

    private val ESTATES = listOf(
        Estate(41.0402, 29.0010, 135f, 28f), Estate(41.0388, 28.9985, 130f, 28f), Estate(41.0415, 29.0040, 110f, 28f), Estate(41.0405, 29.0030, 110f, 28f),   // Dolmabahçe
        Estate(41.0441, 29.0160, 120f, 27f, 0xEDE6DA), Estate(41.0497, 29.0113, 190f, 10f, 0xEFE3C4), Estate(41.0427, 29.0403, 175f, -78f), Estate(41.0789, 29.0650, 80f, 0f),   // Çırağan, Yıldız, Beylerbeyi, Küçüksu
        Estate(41.0125, 28.9840, 330f, 12f, 0xE3D8C0), Estate(41.0305, 29.0745, 90f, 0f),   // Topkapı
        Estate(48.8060, 2.1150, 620f, -22f, 0xE4D3A8), Estate(48.8462, 2.3372, 330f, 0f, 0xE6DEC8), Estate(48.8635, 2.3275, 330f, 28f, 0xE6DEC8), Estate(51.5008, -.1428, 230f, 45f, 0xE4DFD2),
        Estate(48.1830, 16.3122, 480f, 26f, 0xF0D080), Estate(48.1935, 16.3805, 300f, 60f, 0xF1EDE2), Estate(52.4042, 13.0385, 380f, 5f, 0xF0D27A), Estate(59.8845, 29.9085, 450f, 0f, 0xF0CE70),
        Estate(37.1765, -3.5860, 260f, 0f, 0xC99A72), Estate(51.4036, -.3375, 340f, 0f, 0xA8634B), Estate(40.4200, -3.7143, 250f, 0f, 0xE8E2D4), Estate(27.1735, 78.0421, 230f, 0f, 0xEFEAE0))

    private fun find(lat: Double, lon: Double): Estate? { val k = 111320.0 * cos(Math.toRadians(lat)); return ESTATES.firstOrNull { hypot((lat - it.lat) * 110540, (lon - it.lon) * k) < it.r } }
    /** The colour of the houses in a palace's grounds there, or -1 where there is none. */
    fun wash(lat: Double, lon: Double): Int = find(lat, lon)?.wash ?: -1

    private const val BOX = 0x35562A; private const val MARBLE = 0xE9E5DC; private const val IRON = 0x23302B; private const val PATH = 0xF6E0AC
    private val mix = StreetShapes::mix
    private const val TAU = (PI * 2).toFloat()
    private val BLOOM = arrayOf(intArrayOf(0xD8283A, 0xF2C230), intArrayOf(0xE86AA8, 0xF7F3EE), intArrayOf(0x7A4FC0, 0xF2C230), intArrayOf(0xF08428, 0xF7F3EE), intArrayOf(0xC81E5A, 0xF4B6CC))

    fun make(lat0: Double, lon0: Double, cx: Float, cy: Float, roads: List<SRoad>, waters: List<SBuilding>, s: Site) {
        val kx = (111320.0 * cos(Math.toRadians(lat0))).toFloat(); val la = lat0 + cy / 110540.0; val lo = lon0 + cx / kx
        val mine = ESTATES.filter { hypot((la - it.lat) * 110540, (lo - it.lon) * kx) < it.r + 260 }; if (mine.isEmpty()) return
        fun at(x: Float, y: Float): Estate? = mine.firstOrNull { hypot(x - ((it.lon - lon0) * kx).toFloat(), y - ((it.lat - lat0) * 110540).toFloat()) < it.r }
        for (w in waters) if (w.area in 12f..2600f && at(w.mx, w.my) != null && s.near(w.mx, w.my)) basin(w, s)
        for (r in roads) if (!r.cars && r.w < 7f && r.p.size >= 4) walk(r, s) { x, y -> at(x, y) != null }
        // the places that are left, the roomiest first: a parterre, then round beds, then single things
        val spots = ArrayList<FloatArray>()
        for (e in mine) { val ex = ((e.lon - lon0) * kx).toFloat(); val ey = ((e.lat - lat0) * 110540).toFloat(); val n = (e.r / 7f).toInt()
            for (i in -n..n) for (j in -n..n) { val x = ex + i * 7f; val y = ey + j * 7f; if (at(x, y) !== e || !s.near(x, y) || !s.room(x, y, 3f)) continue; var r = 3f; while (r < 25f && s.room(x, y, r + 2f)) r += 2f; spots += floatArrayOf(x, y, r, i * 31f + j) } }
        spots.sortByDescending { it[2] * 1000 + (mix(it[3].toInt(), 3) % 997) }
        var great = 0
        for (q in spots) { val x = q[0]; val y = q[1]; var r = q[2]; while (r >= 3f && !s.room(x, y, r)) r -= 2f; if (r < 3f) continue; val e = at(x, y) ?: continue; val a = Math.toRadians(e.turn.toDouble()).toFloat(); val ux = cos(a); val uy = sin(a); val h = mix(q[3].toInt() + 900, 17)
            when { r >= 15f && great < 5 -> { parterre(x, y, ux, uy, min(r, 23f) * .98f, h, s, great % 2 == 0); s.claim(x, y, min(r, 23f) + 1f); great++ }
                r >= 7f && h % 3 != 0 -> { round(x, y, min(r - 1.5f, 6.5f), h / 3, s); s.claim(x, y, min(r, 8f)) }
                r >= 5f && h % 4 != 0 -> { tree(x, y, h / 4, s); s.claim(x, y, 4f) }
                h % 5 == 0 -> { urn(s.props(x, y).m, x, y, h); s.solid(x, y, 1f, 0f, .8f, .8f); s.claim(x, y, 2f) }
                h % 5 < 3 -> { ball(x, y, .75f, h, s); s.claim(x, y, 2f) }
                else -> { tree(x, y, h / 5, s); s.claim(x, y, 3f) } } }
    }

    /** What such a garden has for trees: old planes, cypresses, pines, limes, a magnolia here and there. */
    private fun tree(x: Float, y: Float, h: Int, s: Site) { val v = intArrayOf(StreetTrees.PLANE, StreetTrees.PLANE, StreetTrees.CYPRESS, 2, StreetTrees.PINE, 5)[h % 6]; s.plant(x, y, v, (if (v == StreetTrees.PLANE) .95f else 1.1f) + h / 6 % 40 / 100f, h) }

    /** Clipped box from one point to another: low, square, with leaves standing out of it close by. */
    private fun box(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, h: Float, s: Site, seed: Int) { val l = hypot(x1 - x0, y1 - y0); if (l < .1f) return; val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val n = max(1, (l / 4f).toInt())
        for (i in 0 until n) { val a = l * (i + .5f) / n; val x = x0 + ux * a; val y = y0 + uy * a; s.props(x, y).m.block(x, y, ux, uy, l / n + .02f, w, 0f, h, BOX, K.LEAF); val f = s.fine(x, y); var o = -l / n / 2 + .3f; while (o < l / n / 2) { StreetShapes.sprig(f, x + ux * o, y + uy * o, h - .16f, w * .62f, seed + (o * 9).toInt() + i * 7, 0x4A7236); o += .62f } } }

    /** A ribbon of flowers in two colours. */
    private fun ribbon(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, s: Site, seed: Int) { val l = hypot(x1 - x0, y1 - y0); if (l < .3f) return; val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val c = BLOOM[seed % BLOOM.size]; val hx = -uy * w / 2; val hy = ux * w / 2; s.lay(floatArrayOf(x0 - hx, y0 - hy, x1 - hx, y1 - hy, x1 + hx, y1 + hy, x0 + hx, y0 + hy), 0x4B3626, K.EARTH, G.NONE)
        val rows = max(2, (w / .3f).toInt()); var a = .15f; var i = 0; while (a < l) { for (j in 0 until rows) bloom(x0 + ux * a, y0 + uy * a, -uy, ux, (j + .5f) / rows * w - w / 2, if (j == 0 || j == rows - 1) c[1] else c[0], mix(seed + i, j), s); a += .34f; i++ } }
    private fun bloom(x: Float, y: Float, nx: Float, ny: Float, o: Float, c: Int, h: Int, s: Site) { val px = x + nx * o + (h % 11 - 5) * .012f; val py = y + ny * o + (h / 11 % 11 - 5) * .012f; val z = .16f + h % 7 * .015f; val m = s.fine(px, py); m.limb(px, py, 0f, px, py, z, .13f, .13f, .07f, .07f, 4, 0x3F7030, K.LEAF, false); m.limb(px, py, z, px, py, z + .09f, .05f, .05f, .12f, .12f, 5, StreetWorld.shade(c, .85f + h % 4 * .07f), K.FLAT, true) }

    /** Box cut to a ball or a cone. */
    private fun ball(x: Float, y: Float, r: Float, h: Int, s: Site) { val m = s.props(x, y).m; if (h % 2 == 0) { m.limb(x, y, 0f, x, y, r * 2.9f, r * .8f, r * .8f, .04f, .04f, 10, BOX, K.LEAF, false); val f = s.fine(x, y); for (i in 0 until 12) { val a = i * 2.4f; val t = i / 12f; val q = r * .78f * (1 - t); StreetShapes.sprig(f, x + cos(a) * q, y + sin(a) * q, t * r * 2.7f, .24f, h + i, 0x42692F) } } else { m.post(x, y, .06f, 0f, r, 0x5A4636, K.BARK); m.ball(x, y, r * 1.35f, r * .72f, r * .72f, r * .72f, BOX, K.LEAF, 12, 7); m.leaves(x, y, r * 1.35f, r * .74f, r * .74f, 26, r * .3f, 0x4A7236, h) }; s.solid(x, y, 1f, 0f, r, r) }

    /** A marble vase on a foot, full of geraniums. */
    private fun urn(m: SMesh, x: Float, y: Float, h: Int, z: Float = 0f) { m.box(x, y, .8f, .8f, z, z + .12f, MARBLE, K.MARBLE); m.box(x, y, .58f, .58f, z + .12f, z + .82f, MARBLE, K.MARBLE); m.box(x, y, .72f, .72f, z + .82f, z + .9f, MARBLE, K.MARBLE); val p = floatArrayOf(.9f, .16f, 1.0f, .1f, 1.12f, .28f, 1.32f, .36f, 1.42f, .3f, 1.5f, .4f); for (i in 0 until p.size / 2 - 1) m.limb(x, y, z + p[i * 2], x, y, z + p[i * 2 + 2], p[i * 2 + 1], p[i * 2 + 1], p[i * 2 + 3], p[i * 2 + 3], 12, MARBLE, K.MARBLE, false)
        m.leaves(x, y, z + 1.56f, .36f, .22f, 14, .2f, 0x4F8038, h); val c = BLOOM[h % BLOOM.size][0]; for (i in 0 until 9) { val a = i * 2.4f; val q = .08f + i * .032f; m.ball(x + cos(a) * q, y + sin(a) * q, z + 1.78f - q * .45f, .07f, .07f, .06f, c, K.FLAT, 5, 3) } }

    /** The iron lamp of the palaces: a fluted post on a foot with three globes. */
    private fun lamp(x: Float, y: Float, s: Site) { val m = s.props(x, y).m; m.box(x, y, .5f, .5f, 0f, .18f, MARBLE, K.MARBLE); m.limb(x, y, .18f, x, y, .75f, .2f, .2f, .09f, .09f, 8, IRON, K.PANEL, false); m.limb(x, y, .75f, x, y, 3f, .07f, .07f, .045f, .045f, 8, IRON, K.PANEL); for (z in floatArrayOf(.78f, 1.7f, 2.55f)) m.ball(x, y, z, .1f, .1f, .06f, 0xB8933C, K.GILT, 8, 4)
        for (e in floatArrayOf(-1f, 1f)) { m.limb(x, y, 2.5f, x + e * .42f, y, 2.72f, .03f, .03f, .03f, .03f, 5, IRON, K.PANEL); m.ball(x + e * .42f, y, 2.92f, .17f, .17f, .2f, 0xFFF0CF, K.GLOW, 9, 6); m.post(x + e * .42f, y, .1f, 2.7f, 2.75f, 0xB8933C, K.GILT) }; m.ball(x, y, 3.22f, .2f, .2f, .23f, 0xFFF0CF, K.GLOW, 9, 6); m.limb(x, y, 3.44f, x, y, 3.62f, .05f, .05f, .01f, .01f, 6, 0xB8933C, K.GILT); s.light(x, y, 12f); s.solid(x, y, 1f, 0f, .4f, .4f) }

    /** A lion of marble lying on a high foot, looking along [ux], [uy]. */
    private fun lion(x: Float, y: Float, ux: Float, uy: Float, s: Site) { val m = s.props(x, y).m; val c = 0xDDD8CC; val z = 1.1f; fun px(a: Float, b: Float) = x + ux * a - uy * b
        fun py(a: Float, b: Float) = y + uy * a + ux * b
        m.block(x, y, ux, uy, 2.3f, 1.1f, 0f, .14f, MARBLE, K.MARBLE); m.block(x, y, ux, uy, 2.05f, .88f, .14f, z - .12f, MARBLE, K.MARBLE); m.block(x, y, ux, uy, 2.25f, 1.05f, z - .12f, z, MARBLE, K.MARBLE)
        m.limb(px(-.75f, 0f), py(-.75f, 0f), z + .33f, px(.35f, 0f), py(.35f, 0f), z + .42f, .3f, .3f, .32f, .34f, 12, c, K.MARBLE); m.ball(px(-.72f, 0f), py(-.72f, 0f), z + .34f, .32f, .32f, .33f, c, K.MARBLE, 12, 7)
        for (e in floatArrayOf(-.2f, .2f)) { m.limb(px(.3f, e), py(.3f, e), z + .12f, px(1f, e), py(1f, e), z + .1f, .12f, .12f, .1f, .1f, 8, c, K.MARBLE); m.ball(px(1f, e), py(1f, e), z + .1f, .13f, .13f, .1f, c, K.MARBLE, 8, 5); m.limb(px(-.6f, e * 1.5f), py(-.6f, e * 1.5f), z + .3f, px(-.2f, e * 1.7f), py(-.2f, e * 1.7f), z + .1f, .17f, .17f, .1f, .1f, 8, c, K.MARBLE) }
        m.ball(px(.5f, 0f), py(.5f, 0f), z + .78f, .36f, .36f, .4f, StreetWorld.shade(c, .93f), K.MARBLE, 12, 8); for (i in 0 until 14) { val a = i * TAU / 14; m.ball(px(.52f, cos(a) * .32f), py(.52f, cos(a) * .32f), z + .8f + sin(a) * .34f, .12f, .12f, .13f, StreetWorld.shade(c, .88f), K.MARBLE, 6, 4) }
        m.ball(px(.74f, 0f), py(.74f, 0f), z + .84f, .22f, .22f, .23f, c, K.MARBLE, 10, 7); m.ball(px(.93f, 0f), py(.93f, 0f), z + .76f, .12f, .12f, .11f, c, K.MARBLE, 8, 5); m.ball(px(1.04f, 0f), py(1.04f, 0f), z + .8f, .035f, .035f, .03f, 0x5A544A, K.FLAT, 6, 4); for (e in floatArrayOf(-.1f, .1f)) { m.ball(px(.92f, e), py(.92f, e), z + .92f, .028f, .028f, .028f, 0x3A362F, K.FLAT, 6, 4); m.ball(px(.66f, e * 1.9f), py(.66f, e * 1.9f), z + 1.06f, .07f, .07f, .08f, c, K.MARBLE, 6, 4) }
        m.limb(px(-1f, 0f), py(-1f, 0f), z + .2f, px(-.8f, .42f), py(-.8f, .42f), z + .06f, .05f, .05f, .05f, .05f, 6, c, K.MARBLE); s.solid(x, y, ux, uy, 2.3f, 1.1f) }

    /** Water that falls from one bowl into the next, and swans round the foot of it. */
    private fun jet(x: Float, y: Float, k: Float, s: Site, swans: Boolean) { val m = s.props(x, y).m; m.limb(x, y, 0f, x, y, .7f * k, .8f * k, .8f * k, .45f * k, .45f * k, 12, MARBLE, K.MARBLE, false); var z = .7f * k
        for (i in 0..1) { val r = (1.5f - i * .75f) * k; m.limb(x, y, z, x, y, z + .3f * k, .16f * k, .16f * k, r, r, 20, MARBLE, K.MARBLE, false); m.limb(x, y, z + .3f * k, x, y, z + .36f * k, r, r, r * .97f, r * .97f, 20, MARBLE, K.MARBLE, false); m.limb(x, y, z + .3f * k, x, y, z + .31f * k, r * .95f, r * .95f, r * .95f, r * .95f, 20, 0x5E9DB0, K.SEA); m.limb(x, y, z + .3f * k, x, y, z + 1f * k, .17f * k, .17f * k, .11f * k, .11f * k, 10, MARBLE, K.MARBLE)
            val n = 18 - i * 6; for (j in 0 until n) { val a = j * TAU / n; m.limb(x + cos(a) * r, y + sin(a) * r, z + .34f * k, x + cos(a) * (r + .16f), y + sin(a) * (r + .16f), max(.1f, z - (.45f + (1 - i) * .1f) * k), .012f, .012f, .035f, .035f, 4, 0xDCEEF4, K.GLASS, false) }; z += .95f * k }
        for (j in 0 until 7) { val a = j * TAU / 7; var ox = x; var oy = y; var oz = z; for (t in 1..4) { val u = t / 4f; val nx = x + cos(a) * .5f * k * u; val ny = y + sin(a) * .5f * k * u; val nz = z + (1.5f * u - 2.1f * u * u) * k; m.limb(ox, oy, oz, nx, ny, nz, .03f, .03f, .025f, .025f, 4, 0xE8F4F8, K.GLASS, false); ox = nx; oy = ny; oz = nz } }
        if (swans) for (j in 0 until 4) { val a = j * TAU / 4 + .4f; val r = 2.2f * k; swan(m, x + cos(a) * r, y + sin(a) * r, cos(a), sin(a), .12f) } }
    private fun swan(m: SMesh, x: Float, y: Float, ux: Float, uy: Float, z: Float) { val c = 0xF6F4EE; m.ball(x, y, z + .16f, .3f, .3f, .2f, c, K.FLAT, 10, 6); m.limb(x - ux * .1f, y - uy * .1f, z + .2f, x - ux * .46f, y - uy * .46f, z + .34f, .22f, .16f, .04f, .03f, 8, c); var ox = x + ux * .22f; var oy = y + uy * .22f; var oz = z + .2f; val p = floatArrayOf(.36f, .36f, .4f, .54f, .32f, .72f, .36f, .84f); for (i in 0 until 4) { val nx = x + ux * p[i * 2]; val ny = y + uy * p[i * 2]; val nz = z + p[i * 2 + 1]; m.limb(ox, oy, oz, nx, ny, nz, .055f, .055f, .05f, .05f, 7, c); ox = nx; oy = ny; oz = nz }; m.ball(ox, oy, oz, .075f, .075f, .06f, c, K.FLAT, 8, 5); m.limb(ox + ux * .05f, oy + uy * .05f, oz, ox + ux * .17f, oy + uy * .17f, oz - .04f, .03f, .03f, .012f, .012f, 5, 0xE0832A) }

    /** A pool the map has: a kerb of marble round it, a fountain in its middle, swans. */
    private fun basin(w: SBuilding, s: Site) { val p = w.p; val n = p.size / 2; for (i in 0 until n) { val j = (i + 1) % n; val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[j * 2]; val y1 = p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue; val x = (x0 + x1) / 2; val y = (y0 + y1) / 2; val m = s.props(x, y).m; m.block(x, y, (x1 - x0) / l, (y1 - y0) / l, l + .34f, .5f, -.3f, .42f, MARBLE, K.MARBLE); m.block(x, y, (x1 - x0) / l, (y1 - y0) / l, l + .4f, .62f, .42f, .5f, 0xF3F0E8, K.MARBLE) }
        if (w.has(w.mx, w.my)) { val r = (0 until n).minOf { hypot(p[it * 2] - w.mx, p[it * 2 + 1] - w.my) }; if (r > 2.6f) jet(w.mx, w.my, (r / 4.2f).coerceIn(.6f, 1.5f), s, r > 4.5f); if (r > 6f) for (i in 0 until 3) { val a = i * 2.1f + w.seed; swan(s.props(w.mx, w.my).m, w.mx + cos(a) * r * .7f, w.my + sin(a) * r * .7f, -sin(a), cos(a), 0f) } } }

    /** A walk the map has: fine gravel, box along both sides, flowers behind it, lamps, seats and cut trees by turns. */
    private fun walk(r: SRoad, s: Site, mine: (Float, Float) -> Boolean) { var run = 0f
        for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val l = hypot(r.p[i * 2 + 2] - x0, r.p[i * 2 + 3] - y0); if (l < .2f) continue; val ux = (r.p[i * 2 + 2] - x0) / l; val uy = (r.p[i * 2 + 3] - y0) / l; val w = max(r.w, 2.4f) / 2; var a = 0f
            while (a < l - .3f) { val b = min(l, a + 3f); val mid = (a + b) / 2; val x = x0 + ux * mid; val y = y0 + uy * mid; val part = ((run + mid) / 3f).toInt(); if (s.near(x, y) && mine(x, y)) { s.lay(floatArrayOf(x0 + ux * a + uy * w, y0 + uy * a - ux * w, x0 + ux * b + uy * w, y0 + uy * b - ux * w, x0 + ux * b - uy * w, y0 + uy * b + ux * w, x0 + ux * a - uy * w, y0 + uy * a + ux * w), PATH, K.GRAVEL, G.NONE)
                    for (e in floatArrayOf(-1f, 1f)) { fun px(t: Float, o: Float) = x0 + ux * t - uy * o * e
                        fun py(t: Float, o: Float) = y0 + uy * t + ux * o * e
                        fun ok(o: Float) = s.open(px(a, o), py(a, o), r, .5f) && s.open(px(b, o), py(b, o), r, .5f) && s.free(px(mid, o), py(mid, o)) && s.free(px(a, o + .4f), py(a, o + .4f)) && s.free(px(b, o + .4f), py(b, o + .4f))
                        if (!ok(w + .3f)) continue; val h = mix(r.id + part, if (e > 0) 5 else 11); box(px(a, w + .3f), py(a, w + .3f), px(b, w + .3f), py(b, w + .3f), .36f, .42f, s, h); val k = (part + (if (e > 0) 0 else 3)) % 7
                        if (!ok(w + 1.5f)) continue; when { k < 3 -> ribbon(px(a, w + .95f), py(a, w + .95f), px(b, w + .95f), py(b, w + .95f), .8f, s, (r.id and 0xffff) + part / 7); k == 3 -> lamp(px(mid, w + 1f), py(mid, w + 1f), s); k == 5 -> ball(px(mid, w + 1.3f), py(mid, w + 1.3f), .62f, part / 7, s) } } }; a = b }; run += l } }

    /** A round bed: a kerb, rings of flowers, something tall in the middle. */
    private fun round(x: Float, y: Float, r: Float, h: Int, s: Site) { val n = 20; val q = min(r, 3.4f); val m = s.props(x, y).m; s.lay(FloatArray(n * 2) { val a = it / 2 * TAU / n; if (it % 2 == 0) x + cos(a) * q else y + sin(a) * q }, 0x4B3626, K.EARTH, G.NONE)
        for (i in 0 until n) { val a = i * TAU / n; val b = a + TAU / n; box(x + cos(a) * q, y + sin(a) * q, x + cos(b) * q, y + sin(b) * q, .3f, .3f, s, h + i) }
        val c = BLOOM[h % BLOOM.size]; var t = q - .45f; var j = 0; while (t > .9f) { val k = (t * TAU / .36f).toInt(); for (i in 0 until k) { val a = i * TAU / k; bloom(x + cos(a) * t, y + sin(a) * t, 0f, 0f, 0f, c[j / 2 % 2], mix(h + i, j), s) }; t -= .34f; j++ }
        when (h % 4) { 0 -> { urn(m, x, y, h); s.solid(x, y, 1f, 0f, .9f, .9f) }; 1 -> { m.box(x, y, 1.1f, 1.1f, 0f, .2f, MARBLE, K.MARBLE); s.props(x, y).statue(x, y) }; 2 -> s.plant(x, y, StreetTrees.CYPRESS, .75f, h); else -> ball(x, y, 1f, h, s) } }

    /** The great square of the garden: four lawns between crossing walks, edged with box and flowers, a pool where they meet. */
    private fun parterre(x: Float, y: Float, ux: Float, uy: Float, reach: Float, h: Int, s: Site, pool: Boolean) { val g = reach * .705f; fun px(a: Float, b: Float) = x + ux * a - uy * b
        fun py(a: Float, b: Float) = y + uy * a + ux * b
        fun rect(a0: Float, b0: Float, a1: Float, b1: Float) = floatArrayOf(px(a0, b0), py(a0, b0), px(a1, b0), py(a1, b0), px(a1, b1), py(a1, b1), px(a0, b1), py(a0, b1))
        s.lay(rect(-g, -g, g, g), PATH, K.GRAVEL, G.NONE); val c0 = 1.7f; val hub = min(5.6f, g * .42f); val c1 = g - 1.5f
        for (e in floatArrayOf(-1f, 1f)) for (f in floatArrayOf(-1f, 1f)) { val k = h + (e * 2 + f).toInt() + 5; fun q(a: Float, b: Float) = floatArrayOf(px(a * e, b * f), py(a * e, b * f))
            // the lawn, its inner corner cut round the pool
            val cut = max(c0, hub * .82f); val o = ArrayList<FloatArray>(); o += q(hub + .6f, c0); o += q(c1, c0); o += q(c1, c1); o += q(c0, c1); o += q(c0, hub + .6f); o += q(cut * .62f + c0 * .55f, cut * .62f + c0 * .55f + hub * .18f); o += q(cut * .62f + c0 * .55f + hub * .18f, cut * .62f + c0 * .55f)
            // (cut in two so that each piece is without a hollow corner)
            s.lay(floatArrayOf(o[6][0], o[6][1], o[0][0], o[0][1], o[1][0], o[1][1], o[2][0], o[2][1]), 0x6F9C45, K.GRASS, G.LAWN); s.lay(floatArrayOf(o[5][0], o[5][1], o[6][0], o[6][1], o[2][0], o[2][1], o[3][0], o[3][1]), 0x6F9C45, K.GRASS, G.LAWN); s.lay(floatArrayOf(o[5][0], o[5][1], o[3][0], o[3][1], o[4][0], o[4][1]), 0x6F9C45, K.GRASS, G.LAWN)
            for (i in o.indices) { val a = o[i]; val b = o[(i + 1) % o.size]; box(a[0], a[1], b[0], b[1], .38f, .45f, s, k + i) }
            // flowers inside the box, a round bed in the middle, something cut or carved at the corners
            val i0 = c0 + 1f; val i1 = c1 - 1f; val hb = hub + 1.6f; if (i1 - hb > 1.5f) { val a = q(hb, i0); val b = q(i1, i0); ribbon(a[0], a[1], b[0], b[1], 1f, s, k); val c = q(i0, hb); val d = q(i0, i1); ribbon(c[0], c[1], d[0], d[1], 1f, s, k); val t = q(i1, i0 + 1f); val u = q(i1, i1); ribbon(t[0], t[1], u[0], u[1], 1f, s, k + 1); val v = q(i0 + 1f, i1); val w = q(i1 - .6f, i1); ribbon(v[0], v[1], w[0], w[1], 1f, s, k + 1) }
            val mid = (c0 + c1) / 2 + hub * .16f; if (g > 9f) { val m = q(mid, mid); round(m[0], m[1], min(2.4f, (c1 - c0) * .2f), (k and 0xffff) * 4 + (if (g > 12f) 2 else 3), s) }
            val v = q(c1 + .75f, c1 + .75f); urn(s.props(v[0], v[1]).m, v[0], v[1], k); s.solid(v[0], v[1], ux, uy, .8f, .8f); val l = q(c1 + .75f, c0 + .6f); lamp(l[0], l[1], s)
            val b = q(c0 + .1f, (hub + c1) / 2 + .8f) }
        for (e in floatArrayOf(-1f, 1f)) { lion(px(e * (g + .4f), -2.6f), py(e * (g + .4f), -2.6f), ux * e, uy * e, s); lion(px(e * (g + .4f), 2.6f), py(e * (g + .4f), 2.6f), ux * e, uy * e, s) }
        // the pool, with seats round it
        if (pool) { val n = 28; val r = hub - 1.7f; val m = s.props(x, y).m; s.lay(FloatArray(n * 2) { val a = it / 2 * TAU / n; if (it % 2 == 0) x + cos(a) * r else y + sin(a) * r }, 0x3A7A94, K.SEA, G.NONE); for (i in 0 until n) { val a = (i + .5f) * TAU / n; val l = TAU * r / n; m.block(x + cos(a) * r, y + sin(a) * r, -sin(a), cos(a), l + .12f, .5f, 0f, .46f, MARBLE, K.MARBLE); m.block(x + cos(a) * r, y + sin(a) * r, -sin(a), cos(a), l + .16f, .64f, .46f, .54f, 0xF3F0E8, K.MARBLE); if (i % 2 == 0) s.solid(x + cos(a) * r, y + sin(a) * r, -sin(a), cos(a), l * 2, .5f) }; jet(x, y, (r / 3.6f).coerceIn(.7f, 1.2f), s, true) } else round(x, y, hub - 2f, (h and 0xffff) * 4 + 1, s)
        for (i in 0 until 4) { val a = i * TAU / 4 + TAU / 8 + kotlin.math.atan2(uy, ux); val r = hub - .5f; if (abs(r) > 2f) s.props(x, y).bench(x + cos(a) * r, y + sin(a) * r, sin(a), -cos(a)) } }
}
