package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The kıraathane in five ways of being one: the old one with its stove, the one with blue boards and tin cans of basil, the one full of books, the one round the television, the one under coloured lamps. Tables for two,
 * four and six stand about as chance has it, with cards, okey, backgammon or chess on them; at each of them Pulse's own table games are played.
 */
internal object StreetTea {
    private val mix = StreetShapes::mix; private const val DARK = 0x2A2D31; private const val STEEL = 0xB9C1C6
    /** One way: walls below and above, floor, table top, chairs, wood. */
    class Look(val low: Int, val up: Int, val floor: Int, val floorK: Float, val top: Int, val topK: Float, val seat: Int, val wood: Int, val ceiling: Int, val boards: Boolean)
    val LOOKS = listOf(
        Look(0x6B4428, 0xCDB58A, 0x7E5A3C, K.BOARDS, 0x2F6B46, K.CLOTH, 0x5A3820, 0x5A3820, 0xB8A888, true),
        Look(0x3E7A92, 0xE4DAC0, 0xA2603E, K.TILES, 0xE6E2DA, K.MARBLE, 0xC9A050, 0x7FA8B4, 0xD8D0BC, true),
        Look(0x3A2E28, 0x7A5A44, 0x5E4230, K.BOARDS, 0x8A5C36, K.WOOD, 0x6E2E28, 0x4A3020, 0x4A3E36, true),
        Look(0x4A5A50, 0xC4BC9E, 0x8A8274, K.TILES, 0x2A5E8A, K.CLOTH, 0x8A3A2E, 0x6A5038, 0xC8C2B2, false),
        Look(0x5E2430, 0xB87E5A, 0x6A3E2E, K.TILES, 0xB0743C, K.PANEL, 0x7A2A3E, 0x4A2A1C, 0x5A3A34, true))

    class Out(val who: ArrayList<SActor>, val sits: ArrayList<SSpot>, val tables: ArrayList<FloatArray>, val stands: ArrayList<FloatArray>, val open: Boolean, val luck: Int, val most: Int, val sign: (SKit, Float, Float, Float, Float, String, Int, Int) -> Unit)
    private fun hd(k: SKit, h: Float) = h - Math.toDegrees(kotlin.math.atan2(k.uy.toDouble(), k.ux.toDouble())).toFloat()
    private fun mark(o: Out, k: SKit, a: Float, e: Float, sa: Float, se: Float) { val xs = floatArrayOf(k.x(a - sa / 2, e - se / 2), k.x(a + sa / 2, e + se / 2)); val ys = floatArrayOf(k.y(a - sa / 2, e - se / 2), k.y(a + sa / 2, e + se / 2)); o.stands += floatArrayOf(xs.min(), xs.max(), ys.min(), ys.max()) }
    private fun man(o: Out, k: SKit, a: Float, e: Float, h: Float, pose: Int, trade: Int, n: Int, vararg more: SSpot) { val v = mix(o.luck, n + 71); o.who += SActor(v % 7, StreetRooms.TOPS[v / 7 % StreetRooms.TOPS.size], StreetRooms.LOWS[v / 91 % StreetRooms.LOWS.size], listOf(SSpot(k.x(a, e), k.y(a, e), h, pose)) + more).also { it.trade = trade; it.wait = 3f + v % 9; it.near = true } }

    /** Fills a room whose kit [k] stands at the wall one comes in by, [la] wide, [de] deep, [door] the middle of its door. */
    fun furnish(k: SKit, la: Float, de: Float, high: Float, door: Float, way: Int, seed: Int, o: Out) { val l = LOOKS[way]; val back = k.at(0f, de); val to = hd(k, 180f)
        // ---- the hearth of it: the counter with the urns, glasses upside down, sugar, the board with the prices
        val cw = min(3.4f, la * .42f); val ca = la - cw / 2 - .35f; val ce = de - 1.55f; k.solid(ca, ce, cw, .6f, 0f, 1.02f, l.wood, K.WOOD); for (i in 0 until (cw / .42f).toInt()) k.box(ca - cw / 2 + .25f + i * .42f, ce - .31f, .3f, .02f, .16f, .86f, StreetWorld.shade(l.wood, 1.25f), K.WOOD); k.box(ca, ce, cw + .1f, .72f, 1.02f, 1.07f, if (way == 1) 0xE6E2DA else 0xC9A26A, if (way == 1) K.MARBLE else K.WOOD); mark(o, k, ca, ce, cw, .7f)
        for (i in 0..1) { val u = k.at(ca - cw * .22f + i * .52f, ce + .04f); u.rod(0f, 0f, 1.07f, .13f, 1.12f, .13f, DARK, K.PANEL, 12); u.rod(0f, 0f, 1.12f, .17f, 1.5f, .19f, if (way == 0 || way == 4) 0xC98A3A else 0xC6CED2, K.PANEL, 16); u.rod(0f, 0f, 1.5f, .19f, 1.6f, .07f, if (way == 0 || way == 4) 0xB87A30 else 0xAEB8BE, K.PANEL, 16); u.ball(0f, 0f, 1.68f, .1f, 0xE9E4DA, K.PLASTER, .085f, 10, 6); u.bar(0f, -.18f, 1.2f, 0f, -.27f, 1.19f, .013f, 0xD8B25A, K.PANEL, 6) }
        for (i in 0..11) k.rod(ca + cw * .2f + i % 4 * .085f, ce - .14f + i / 4 * .09f, 1.07f, .03f, 1.155f, .024f, 0xDDECEE, K.GLASS, 7); for (r in 0..1) { back.box(ca, -.14f, cw * .9f, .24f, 1.45f + r * .42f, 1.48f + r * .42f, l.wood, K.WOOD); for (i in 0 until (cw * .9f / .16f).toInt()) { val v = mix(seed, r * 40 + i); back.rod(ca - cw * .45f + .1f + i * .16f, -.14f, 1.48f + r * .42f, .045f, 1.6f + r * .42f + v % 4 * .02f, .045f, intArrayOf(0xC0402E, 0xE8D8B0, 0x3E7A5A, 0xD8A23A, 0x7A4A2A, 0x3A6A9A)[v / 4 % 6], K.PANEL, 7) } }
        back.box(ca - cw / 2 - .75f, -.03f, 1.1f, .04f, 1.35f, 2.2f, 0x26332C, K.PLASTER); val price = listOf(tr("Tea", "Çay") to 15, tr("Coffee", "Kahve") to 45, tr("Oralet", "Oralet") to 20); for ((i, q) in price.withIndex()) o.sign(back, ca - cw / 2 - .75f, -.056f, 1.94f - i * .24f, .5f, q.first, 0x26332C, 0xF4EED8)
        if (o.open) { man(o, k, ca, ce + .6f, to, 3, 6, 1, SSpot(k.x(ca - cw * .3f, ce + .6f), k.y(ca - cw * .3f, ce + .6f), to, 3)); man(o, k, ca - cw / 2 - .7f, ce - 1f, to, 0, 6, 2, SSpot(k.x(la * .3f, de * .45f), k.y(la * .3f, de * .45f), to), SSpot(k.x(la * .72f, de * .3f), k.y(la * .72f, de * .3f), hd(k, 90f))) }
        // ---- what makes it this one and no other
        val room = ArrayList<FloatArray>(); room += floatArrayOf(ca, ce, cw / 2 + .9f, 1.35f)
        val left = k.at(0f, 0f, 1); val right = k.at(la, 0f, 3)
        fun picture(s: SKit, a: Float, z: Float, w: Float, h: Float, c: Int, d: Int) { s.box(a, -.03f, w + .1f, .035f, z - .05f, z + h + .05f, 0x5A3A20, K.WOOD); s.face(a - w / 2, a + w / 2, -.05f, z, z + h, c, K.PLASTER); s.face(a - w / 2, a + w / 2, -.052f, z, z + h * .38f, d, K.PLASTER); s.ball(a + w * .22f, -.05f, z + h * .72f, w * .07f, 0xF6E2A0, K.PLASTER, w * .07f, 8, 4) }
        when (way) {
            0 -> { val a = .75f; val e = de * .5f; k.rod(a, e, .12f, .27f, .95f, .24f, 0x26282B, K.PANEL, 14); for (t in 0..2) k.bar(a + cos(t * 2.1f) * .2f, e + sin(t * 2.1f) * .2f, 0f, a + cos(t * 2.1f) * .18f, e + sin(t * 2.1f) * .18f, .14f, .025f, DARK, K.PANEL, 5); k.box(a, e - .25f, .2f, .05f, .35f, .55f, 0xFF7A2A, K.GLOW); k.rod(a, e, .95f, .075f, high - .35f, .075f, 0x3A3D40, K.PANEL, 10); k.bar(a, e, high - .35f, 0f, e, high - .3f, .075f, 0x3A3D40, K.PANEL, 10); k.rod(a, e, .95f, .1f, 1.12f, .13f, 0xB4BCC0, K.PANEL, 12); k.stop(a, e, .7f, .7f); room += floatArrayOf(a, e, .8f, .8f); mark(o, k, a, e, .8f, .8f)
                for (i in 0 until max(2, (de / 2.6f).toInt())) { picture(right, 1.4f + i * 2.4f, 1.5f, .8f, .55f, intArrayOf(0xC8B88E, 0x9AB0B4, 0xD0A878)[i % 3], intArrayOf(0x5A7A4A, 0x3A5A7A, 0x7A5A3A)[i % 3]) } }
            1 -> { for (s in listOf(left, right)) { val n = max(2, (de / 1.3f).toInt()); for (i in 0 until n) { val a = de * (i + .5f) / n * if (s === left) 1f else -1f; s.box(a, -.14f, .9f, .22f, 1.95f, 1.98f, 0x7FA8B4, K.WOOD); for (g in -1..1) { val v = mix(seed, i * 5 + g); s.rod(a + g * .28f, -.14f, 1.98f, .08f, 2.14f, .085f, intArrayOf(0xC0402E, 0xE0A83A, 0x4A7A9A)[v % 3], K.PANEL, 9); s.ball(a + g * .28f, -.14f, 2.24f, .13f, if (v % 4 == 0) 0xD8344A else 0x4E8A3E, K.PLASTER, .12f, 7, 4) } } } }
            2 -> { val n = (de - 3.4f).toInt(); for (i in 0 until n) { val s = left; val a = .9f + i * 1f; s.box(a, -.18f, .98f, .3f, 0f, .06f, l.wood, K.WOOD); for (r in 0..4) { s.box(a, -.18f, .96f, .28f, .45f + r * .42f, .48f + r * .42f, l.wood, K.WOOD); var x = a - .46f; var j = 0; while (x < a + .4f) { val v = mix(seed + i, r * 20 + j); val t = .05f + v % 4 * .018f; s.box(x + t / 2, -.17f, t - .004f, .2f, .06f + r * .42f, .3f + r * .42f + v / 4 % 4 * .02f, intArrayOf(0x7A2E2A, 0x2F4A6E, 0x3E6A4A, 0xC9A24E, 0x5A3A5E, 0xD8D0BE)[v / 16 % 6], K.PLASTER); x += t; j++ } }; for (g in floatArrayOf(-.49f, .49f)) s.box(a + g, -.18f, .03f, .3f, 0f, 2.2f, l.wood, K.WOOD); s.stop(a, -.18f, 1f, .32f, true) }; room += floatArrayOf(.2f, .9f + n / 2f, .55f, n / 2f + .6f) }
            3 -> { val s = back.at(la * .26f, -.06f); s.box(0f, 0f, 1.9f, .08f, 1.5f, 2.55f, 0x14161A, K.PANEL); s.tube(-.9f, .9f, -.05f, 1.55f, 2.5f); s.face(-.9f, .9f, -.045f, 1.55f, 2.5f, 0x2A6A3A, K.GLOW); for (i in 0..5) { val c = intArrayOf(0xC0392B, 0xF2C230, 0x2F6EA5, 0xF4F4F0, 0x2F7A4A, 0x26282C); right.box(-(1.2f + i * .5f), -.03f, .2f, .02f, 1.5f, 2.3f, c[i], K.CLOTH); right.box(-(1.2f + i * .5f), -.032f, .2f, .02f, 1.75f, 1.95f, c[(i + 3) % 6], K.CLOTH) } }
            else -> { for (i in 0 until max(3, (la * de / 7f).toInt())) { val v = mix(seed, i + 600); val a = .8f + (la - 1.6f) * (v % 97 / 97f); val e = .8f + (de - 1.6f) * (v / 97 % 89 / 89f); val z = high - .55f - v % 5 * .1f; k.rod(a, e, z + .1f, .006f, high, .006f, DARK, K.PANEL, 4); k.ball(a, e, z, .13f, intArrayOf(0xE05A3A, 0x3AA0C0, 0xE8B83A, 0x9A4AC0, 0x4ABF7A)[v / 5 % 5], K.GLOW, .15f, 9, 6) }; for (i in 0 until max(2, (de / 1.6f).toInt())) { val e = 1f + i * 1.6f; left.ring(e, -.03f, 1.75f, .3f, .03f, 0xC9983F, true, 14); left.disc(e, -.03f, 1.75f, .27f, intArrayOf(0x2F6A8A, 0x9A3A2E, 0x2F7A5A)[i % 3], K.TILES, 16) } }
        }
        // ---- lamps
        if (way != 4) { val nx = max(1, (la / 3.2f).toInt()); val ny = max(1, (de / 3f).toInt()); for (i in 0 until nx) for (j in 0 until ny) { val a = la * (i + .5f) / nx; val e = de * (j + .5f) / ny; if (way == 3) k.box(a, e, 1.2f, .16f, high - .06f, high - .02f, 0xFFF9EC, K.GLOW) else { k.rod(a, e, high - .7f, .01f, high, .01f, DARK, K.PANEL, 4); k.rod(a, e, high - .92f, .24f, high - .7f, .07f, intArrayOf(0x2F5E46, 0xE4DAC0, 0x1E1C1A)[way], K.PANEL, 12); k.ball(a, e, high - .87f, .08f, 0xFFE9BE, K.GLOW, .06f, 8, 4) } } }
        // ---- the tables: two, four or six chairs, each turned a little, none in the way from the door
        val placed = ArrayList<FloatArray>(); var n = 0; for (t in 0 until 260) { val v = mix(seed * 3 + 11, t); val sort = intArrayOf(4, 2, 4, 4, 2, 6, 4, 2)[v % 8]; val r = when (sort) { 2 -> .95f; 4 -> 1.22f; else -> 1.42f }; val a = r * .82f + .08f + (la - r * 1.64f - .16f) * (v / 8 % 101 / 100f); val e = 1.25f + r * .6f + (de - 2.6f - r) * (v / 808 % 97 / 96f)
            if (abs(a - door) < r + .15f && e < 2.1f + r || placed.any { hypot(it[0] - a, it[1] - e) < it[2] + r + .12f } || room.any { abs(it[0] - a) < it[2] + r - .35f && abs(it[1] - e) < it[3] + r - .35f }) continue; placed += floatArrayOf(a, e, r)
            val turn = v / 7 % 4; table(k.at(a, e, turn), k, sort, l, way, seed + t, n++, o); if (placed.size > la * de / 5.2f) break }
    }

    private fun table(k: SKit, room: SKit, sort: Int, l: Look, way: Int, seed: Int, n: Int, o: Out) { val w = if (sort == 6) 1.5f else if (sort == 2) .66f else .86f; val d = if (sort == 2) .66f else .86f; val h = .74f
        if (sort == 2 && way == 1 || way == 4 && sort < 6) { val r = w * .52f; k.rod(0f, 0f, h - .03f, r, h, r, l.top, l.topK, 18); k.rod(0f, 0f, 0f, .2f, .03f, .18f, DARK, K.PANEL, 10); k.rod(0f, 0f, .03f, .035f, h - .03f, .035f, DARK, K.PANEL, 6) } else { k.box(0f, 0f, w, d, h - .05f, h - .004f, l.wood, K.WOOD); k.top(-w / 2 + .05f, w / 2 - .05f, -d / 2 + .05f, d / 2 - .05f, h, l.top, l.topK); for (a in floatArrayOf(-1f, 1f)) for (e in floatArrayOf(-1f, 1f)) k.box(a * (w / 2 - .06f), e * (d / 2 - .06f), .05f, .05f, 0f, h - .05f, l.wood, K.WOOD) }
        k.stop(0f, 0f, w, d); mark(o, k, 0f, 0f, w + .7f, d + .7f); o.tables += floatArrayOf(k.x(0f, 0f), k.y(0f, 0f))
        val at = when (sort) { 2 -> listOf(Triple(0f, -1f, 0), Triple(0f, 1f, 2)); 4 -> listOf(Triple(0f, -1f, 0), Triple(0f, 1f, 2), Triple(-1f, 0f, 3), Triple(1f, 0f, 1)); else -> listOf(Triple(-.38f, -1f, 0), Triple(.38f, -1f, 0), Triple(-.38f, 1f, 2), Triple(.38f, 1f, 2), Triple(-1f, 0f, 3), Triple(1f, 0f, 1)) }
        val busy = o.open && mix(o.luck, n * 7 + 3) % 100 < 62
        for ((i, q) in at.withIndex()) { val (a, e, t) = q; val x = if (t % 2 == 0) a else a * (w / 2 + .34f); val y = if (t % 2 == 0) e * (d / 2 + .34f) else e; /* the seat's own kit: its back away from the table */ val s = k.at(x, y, t); chair(s, l, way); val hd = Math.toDegrees(kotlin.math.atan2(s.ix, s.iy).toDouble()).toFloat(); s.stop(0f, -.12f, .36f, .3f)
            if (busy && mix(o.luck, n * 40 + i) % 100 < 74 && o.who.size < o.most) man(o, s, 0f, .02f, hd, 1, -1, n * 10 + i + 5) else o.sits += SSpot(s.x(0f, .02f), s.y(0f, .02f), hd, 1)
            // a glass of tea on its saucer for each of them
            if (busy) { val g = k.at(if (t % 2 == 0) x + .16f else a * (w / 2 - .16f), if (t % 2 == 0) e * (d / 2 - .15f) else .16f); g.rod(0f, 0f, h, .055f, h + .012f, .06f, 0xF2EEE6, K.PANEL, 9); g.rod(0f, 0f, h + .012f, .02f, h + .1f, .028f, if (mix(seed, i) % 5 == 0) 0xDDECEE else 0xA8401E, K.GLASS, 7) } }
        game(k, sort, seed, h) }

    private fun chair(k: SKit, l: Look, way: Int) { val c = l.seat; when (way) {
        1 -> { k.box(0f, 0f, .38f, .38f, .41f, .45f, 0xD8B468, K.CLOTH); for (a in floatArrayOf(-.17f, .17f)) for (e in floatArrayOf(-.17f, .17f)) k.box(a, e, .04f, .04f, 0f, if (e < 0) .84f else .42f, 0x5E94A4, K.WOOD); for (z in floatArrayOf(.58f, .74f)) k.box(0f, -.17f, .34f, .025f, z, z + .07f, 0x5E94A4, K.WOOD) }
        2, 4 -> { k.box(0f, 0f, .46f, .44f, .32f, .46f, c, K.CLOTH); k.box(0f, -.2f, .48f, .09f, .46f, .9f, c, K.CLOTH); for (a in floatArrayOf(-.18f, .18f)) for (e in floatArrayOf(-.16f, .16f)) k.box(a, e, .04f, .04f, 0f, .32f, l.wood, K.WOOD) }
        3 -> { k.box(0f, 0f, .4f, .4f, .43f, .47f, c, K.PANEL); k.box(0f, -.2f, .4f, .03f, .58f, .86f, c, K.PANEL); for (a in floatArrayOf(-.18f, .18f)) { k.box(a, -.19f, .025f, .025f, 0f, .86f, STEEL, K.PANEL); k.box(a, .17f, .025f, .025f, 0f, .43f, STEEL, K.PANEL) } }
        else -> { k.rod(0f, 0f, .42f, .2f, .455f, .2f, 0xB98A4E, K.WOOD, 12); for (a in floatArrayOf(-.15f, .15f)) { k.bar(a, -.16f, 0f, a * .9f, -.19f, .88f, .016f, c, K.WOOD, 5); k.bar(a, .15f, 0f, a * .9f, .13f, .42f, .016f, c, K.WOOD, 5) }; k.bar(-.135f, -.19f, .87f, .135f, -.19f, .87f, .018f, c, K.WOOD, 5); k.bar(-.14f, -.185f, .64f, .14f, -.185f, .64f, .012f, c, K.WOOD, 5) } } }

    /** What lies on a table: a hand of cards, racks with tiles, a board of backgammon or of chess. */
    fun game(k: SKit, sort: Int, seed: Int, h: Float) { val kind = if (sort == 2) mix(seed, 9) % 3 + 1 else if (sort == 6) 0 else intArrayOf(0, 2, 0, 2, 1)[mix(seed, 9) % 5]
        when (kind) {
            0 -> { for (s in 0..3) { val q = k.at(0f, 0f, s); for (i in 0..4) { val v = mix(seed, s * 9 + i); val a = -.12f + i * .055f; val e = -.2f - (if (i == 2) .02f else 0f); q.top(a, a + .062f, e, e + .09f, h + .004f + i * .001f, 0xFAF8F2, K.PLASTER); q.top(a + .012f, a + .03f, e + .06f, e + .08f, h + .005f + i * .001f, if (v % 2 == 0) 0xC0202A else 0x1A1A1E) } }; k.box(.02f, .02f, .062f, .09f, h, h + .02f, 0x2F4A8A, K.PANEL) }
            1 -> { k.box(0f, 0f, .5f, .4f, h, h + .03f, 0x6A3E20, K.WOOD); k.top(-.23f, -.01f, -.18f, .18f, h + .031f, 0xC99A5E, K.WOOD); k.top(.01f, .23f, -.18f, .18f, h + .031f, 0xC99A5E, K.WOOD); for (i in 0..11) for (g in floatArrayOf(-1f, 1f)) { val a = -.215f + i * .039f; k.top(a - .012f, a + .012f, if (g < 0) -.175f else .05f, if (g < 0) -.05f else .175f, h + .033f, if ((i % 2 == 0) == (g > 0)) 0x4A2412 else 0xEBD6A8, K.WOOD) }; for (i in 0..9) { val v = mix(seed, i); k.rod(-.215f + v % 12 * .039f, (if (i % 2 == 0) -1f else 1f) * (.16f - v / 12 % 3 * .034f), h + .033f, .016f, h + .045f, .016f, if (i % 3 == 0) 0x2A1A12 else 0xF2E8D0, K.PANEL, 7) } }
            2 -> { for (s in 0 until if (sort == 2) 2 else 4) { val q = k.at(0f, 0f, if (sort == 2) s * 2 else s); q.box(0f, -.28f, .44f, .07f, h, h + .035f, 0x7A4A24, K.WOOD); q.box(0f, -.265f, .44f, .02f, h + .035f, h + .075f, 0x7A4A24, K.WOOD); for (i in 0..10) q.box(-.2f + i * .04f, -.285f, .035f, .012f, h + .035f, h + .085f, 0xF6F0E0, K.PANEL) }; for (i in 0..5) k.box(-.09f + i % 3 * .05f, -.03f + i / 3 * .07f, .035f, .05f, h, h + .02f + i % 2 * .02f, 0xF6F0E0, K.PANEL) }
            else -> { k.box(0f, 0f, .42f, .42f, h, h + .02f, 0x5A3A22, K.WOOD); for (i in 0..63) if ((i / 8 + i % 8) % 2 == 0) k.top(-.2f + i % 8 * .05f, -.15f + i % 8 * .05f, -.2f + i / 8 * .05f, -.15f + i / 8 * .05f, h + .022f, 0xE6D2A6, K.WOOD); for (i in 0..15) if (mix(seed, i) % 4 > 0) k.rod(-.175f + i % 8 * .05f, (if (i < 8) -1f else 1f) * (.125f + mix(seed, i + 20) % 2 * .05f), h + .02f, .015f, h + .075f, .006f, if (i < 8) 0xF2EAD6 else 0x1E1A18, K.PANEL, 6) }
        } }

    // ------------------------------------------------------------ one in the street
    private var last: Pair<SDoor, Boolean>? = null
    /** Whether tables for games stand behind this door. */
    fun fits(d: SDoor, floor: Int): Boolean { if (floor != 0 || d.kind != "cafe" && d.kind != "restaurant") return false; last?.let { if (it.first === d) return it.second }; val r = StreetTrades.door(d).id == "teahouse"; last = d to r; return r }
    /** The whole house: a shell in its colours, windows to the street, the tables. */
    fun house(d: SDoor, night: Float, luck: Int): SRoom { val s = mix((d.x * 10).toInt() + 7, (d.y * 10).toInt() * 31 + d.name.hashCode()) ; val way = s % LOOKS.size; val l = LOOKS[way]; val w = 7.6f + s / 5 % 5 * .7f; val de = 9.5f + s / 25 % 5 * .9f; val high = 3.2f; val floors = max(1, d.b.levels)
        val sh = SShell(w, de, high, Triple(l.up, K.PLASTER, 255), l.floor to l.floorK, 0, floors, StreetWorld.shade(l.wood, .8f)); sh.dado = l.low; sh.stripe = StreetWorld.shade(l.wood, 1.2f); val m = sh.m; val signs = ArrayList<SSign>(); val who = ArrayList<SActor>(); val sits = ArrayList<SSpot>(); val tables = ArrayList<FloatArray>()
        val said = HashMap<String, Int>(); fun sign(k: SKit, a: Float, e: Float, z: Float, half: Float, t: String, bg: Int, fg: Int) { val id = said.getOrPut("$t|$bg") { if (signs.size >= StreetBoards.WITHIN) return; signs += SSign(t, bg, fg); signs.size - 1 }; val p = signs[id].part; StreetBoards.hang(m, k.x(a, e), k.y(a, e), k.uy, -k.ux, half * p, k.z + z, half * .25f, id, p) }
        val door = w / 2; val glass = ArrayList<FloatArray>(); glass += floatArrayOf(.5f, door - 1f, .8f, 2.6f); if (floors < 2) glass += floatArrayOf(door + 1f, w - .5f, .8f, 2.6f) else if (w - 2.2f - door - 1f > .8f) glass += floatArrayOf(door + 1f, w - 2.2f, .8f, 2.6f)
        sh.holed(true, 0f, w, 1f, glass, if (way == 0 || way == 2) 0x7A2E2A else -1, if (way == 1) 0x5E94A4 else 0x4A3020); sh.side(0f, 0f, 0f, de, 0f, high); sh.side(0f, de, w, de, 0f, high); sh.side(w, de, w, 0f, 0f, high); sh.ring(); val solid = sh.q.n
        val hour = StreetEvents.hour; val open = hour >= 7f || hour < 1.5f; furnish(SKit(m, sh.q, 0f, 0f, 1f, 0f), w, de, high, door, way, s and 0xffff, Out(who, sits, tables, sh.stands, open, luck, 34, ::sign)); for (a in who) a.near = false; sh.ways(true); sh.close(l.ceiling)
        return SRoom(m, sh.q, who, w, de, 0, floors, 0, sh.panes.toFloatArray(), if (floors > 1) sh.lx else -99f, high, signs = signs).also { it.solid = solid; it.seats = sits; it.tables += tables } }
}
