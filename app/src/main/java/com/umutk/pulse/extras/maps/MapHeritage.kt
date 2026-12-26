package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** What OpenStreetMap knows of one old (or surely new) building: its middle, its age (1 old, -1 newer, 0 not told), its style, its roof and its own wall colour (-1 unknown). */
internal class OldTag(val lat: Double, val lon: Double, val age: Int, val style: String, val roof: String, val wall: Int, val church: Boolean)

/**
 * The buildings of the 19th century on the 3D map: which ones they are, and their stone fronts made of plain blocks. A front is one sheet of dark
 * glass with piers and floor bands set before it, so every window lies deep in the wall and has its frame while the whole front costs a few dozen
 * blocks; on it come the shops' arches, cornices, hoods, iron balconies, a bay window, and over it a tiled roof, a mansard or a terrace.
 * No Android in here, so it can be tried on a computer.
 */
internal object MapHeritage {
    /** One group of same coloured blocks from [b] to [h] metres: each ring as x, y, x, y... */
    fun interface Out { fun put(rings: List<DoubleArray>, b: Double, h: Double, colour: Int, pane: Int) }
    /** What a block is made of, for its light: a wall, a window that may be lit, a window that is lit when it is dark, a shop window. */
    const val WALL = 0; const val PANE = 1; const val LIT = 2; const val SHOP = 3

    // ---------------------------------------------------------------- which buildings are old

    /** Quarters whose old houses still stand nearly shoulder to shoulder: south, north, west, east, and how many in a hundred are old. */
    private val CORES = arrayOf(
        doubleArrayOf(41.0218, 41.0398, 28.9695, 28.9880, 90.0),   // Galata, Pera, İstiklal, Cihangir, Taksim
        doubleArrayOf(41.0265, 41.0372, 28.9440, 28.9560, 88.0),   // Balat, Fener
        doubleArrayOf(41.0110, 41.0180, 28.9640, 28.9790, 80.0),   // Eminönü, Sirkeci
        doubleArrayOf(41.0345, 41.0395, 29.0270, 29.0330, 85.0),   // Kuzguncuk
        doubleArrayOf(41.0400, 41.0495, 28.9930, 29.0060, 60.0),   // Akaretler, Beşiktaş
        doubleArrayOf(41.0735, 41.0800, 29.0400, 29.0460, 80.0),   // Arnavutköy, Bebek
        doubleArrayOf(40.9935, 41.0010, 29.0240, 29.0330, 70.0),   // Yeldeğirmeni
        doubleArrayOf(40.9830, 40.9925, 29.0210, 29.0300, 55.0),   // Moda, Kadıköy market
        doubleArrayOf(40.8715, 40.8790, 29.1230, 29.1350, 85.0),   // Büyükada
        doubleArrayOf(38.4150, 38.4225, 27.1290, 27.1400, 60.0),   // Kemeraltı
        doubleArrayOf(38.4330, 38.4410, 27.1390, 27.1480, 45.0),   // Alsancak
        doubleArrayOf(39.3130, 39.3230, 26.6900, 26.7000, 88.0),   // Ayvalık
        doubleArrayOf(39.3300, 39.3360, 26.6560, 26.6640, 88.0),   // Cunda
        doubleArrayOf(37.0310, 37.0380, 27.4240, 27.4330, 40.0),   // Bodrum
        doubleArrayOf(41.2430, 41.2520, 32.6780, 32.6920, 90.0),   // Safranbolu
        doubleArrayOf(39.9360, 39.9430, 32.8610, 32.8680, 80.0))   // Ankara castle
    fun core(lat: Double, lon: Double): Int = CORES.firstOrNull { lat in it[0]..it[1] && lon in it[2]..it[3] }?.get(4)?.toInt() ?: 0

    // ---------------------------------------------------------------- how they look

    /** The kinds of house: its walls (day colours), its trims, what it has. */
    private const val PERA = 0; private const val BAY = 1; private const val BRICK = 2; private const val NOUVEAU = 3; private const val SMALL = 4
    private val WALLS = arrayOf(
        intArrayOf(0xD8CBB0, 0xCDBD9C, 0xE2D6BC, 0xC4B596, 0xD9C6A0, 0xBFB6A3, 0xE6DCC6, 0xCBB489),
        intArrayOf(0xD9B27A, 0xE0C592, 0xD6A590, 0xE3D3B4, 0xCF9A82, 0xC9B48E, 0xDDBE8A, 0xD3B7A6),
        intArrayOf(0xA9563F, 0x9C4B39, 0xB5654A, 0xA4604A, 0x8F4535, 0xB87158),
        intArrayOf(0xE4D8BF, 0xDBB9A6, 0xD8C49A, 0xE1C7A2, 0xCDC3AE, 0xD9A891),
        intArrayOf(0xD69F52, 0xCF8B76, 0xB65E45, 0xE0C088, 0xD9B0A0, 0xA9563F, 0xE2D2B2, 0xC97F5A, 0xB7B08A))
    private val TRIM = intArrayOf(0xEFE7D6, 0xE8DDC6, 0xF1EBDE, 0xDFD2B8)
    private val STONE = intArrayOf(0xBDB09A, 0xCFC4AE, 0xA99E8B, 0xC6B89C)
    private val SIGNS = intArrayOf(0x2A2C30, 0x7A2430, 0x20503D, 0x26406A, 0x8A5A2B, 0x3A2E2A, 0xA83A2C, 0x4A4F57)
    private val AWNINGS = intArrayOf(0xA8322E, 0x2F6B4A, 0xE3DAC4, 0x2F4F7A, 0xC98A2E)
    private val WOOD = intArrayOf(0x6E4A31, 0x3F5A4C, 0x7B3B2E, 0x4B5E70, 0x8A6A48)
    private val TILES = intArrayOf(0xB25A3C, 0xA8543A, 0xBC6645, 0x9C4D36, 0xB4694C)
    private const val GLASS = 0x34445E; private const val IRON = 0x25282C

    /** What was decided for one house. */
    class Look(val kind: Int, val wall: Int, val trim: Int, val stone: Int, val ground: Double, val floors: Int, val storey: Double, val roof: Int, val cover: Int)
    const val FLAT = 0; const val TILED = 1; const val MANSARD = 2

    fun look(s: Int, h: Double, front: Double, tag: OldTag?): Look {
        val low = h < 11.5; val st = tag?.style.orEmpty(); val r = tag?.roof.orEmpty()
        val kind = when {
            "nouveau" in st || "secession" in st || "jugend" in st -> NOUVEAU
            "brick" in st || "goth" in st -> BRICK
            "neoclass" in st || "baroque" in st || "renaissance" in st || "eclectic" in st || "neo" in st -> PERA
            low && front < 11 -> intArrayOf(SMALL, SMALL, SMALL, BRICK, BAY)[s / 7 % 5]
            else -> intArrayOf(PERA, BAY, NOUVEAU, PERA, BRICK, BAY, PERA, NOUVEAU)[s / 7 % 8]
        }
        val walls = WALLS[kind]; val wall = tag?.wall?.takeIf { it >= 0 } ?: walls[s / 3 % walls.size]
        val ground = if (h < 6.5) h * .5 else if (low) 3.1 else min(4.3, h * .28)
        val floors = max(1, ((h - ground - .7) / 3.25).roundToInt()); val storey = (h - ground - (if (h < 6.5) .35 else .85)) / floors
        val roof = when {
            "mansard" in r -> MANSARD; "flat" in r -> FLAT; r.isNotEmpty() -> TILED
            front > 17 -> if (s / 11 % 2 == 0) MANSARD else FLAT
            low -> if (s / 11 % 10 < 8) TILED else FLAT
            kind == NOUVEAU || kind == PERA -> intArrayOf(MANSARD, FLAT, TILED, MANSARD, FLAT)[s / 11 % 5]
            else -> intArrayOf(TILED, FLAT, TILED)[s / 11 % 3]
        }
        val cover = when (roof) { TILED -> TILES[s / 17 % TILES.size]; MANSARD -> if (s / 17 % 3 == 0) 0x9AA09F else intArrayOf(0x59626B, 0x4E565F, 0x666C70)[s / 19 % 3]; else -> intArrayOf(0xA9A498, 0xB0A48F, 0x9F9A90)[s / 17 % 3] }
        return Look(kind, wall, TRIM[s / 23 % TRIM.size], if (kind == BRICK) 0xD8CDB8 else STONE[s / 29 % STONE.size], ground, floors, storey, roof, cover)
    }

    /** One wall of a house to the street, seen from outside from its left end: blocks by metres along it, out of it and up. */
    private class Side(val x: Double, val y: Double, val ux: Double, val uy: Double, val l: Double, val out: Out) {
        val held = ArrayList<DoubleArray>()
        fun add(e0: Double, e1: Double, o: Double, from: Double = -.05) { if (e1 - e0 < .02) return
            held += doubleArrayOf(x + ux * e0 + uy * o, y + uy * e0 - ux * o, x + ux * e1 + uy * o, y + uy * e1 - ux * o, x + ux * e1 + uy * from, y + uy * e1 - ux * from, x + ux * e0 + uy * from, y + uy * e0 - ux * from) }
        fun end(b: Double, h: Double, c: Int, pane: Int = WALL) { if (held.isNotEmpty() && h - b > .01) out.put(ArrayList(held), b, h, c, pane); held.clear() }
        fun box(e0: Double, e1: Double, o: Double, b: Double, h: Double, c: Int, pane: Int = WALL, from: Double = -.05) { add(e0, e1, o, from); end(b, h, c, pane) }
    }

    /**
     * A front from (px, py) to (qx, qy), the building on its left. [lod] 0 all of it, 1 without the fine work, 2 windows, bands and shops only.
     * [openA], [openB]: the front goes round the corner there; [shop] whether the ground floor has shops; [plain] a side street or yard wall.
     */
    fun front(px: Double, py: Double, qx: Double, qy: Double, h: Double, k: Look, s: Int, lod: Int, shop: Boolean, openA: Boolean, openB: Boolean, plain: Boolean, night: Boolean, out: Out) {
        val l = hypot(qx - px, qy - py); if (l < 2.2) return
        val w = Side(px, py, (qx - px) / l, (qy - py) / l, l, out); val gf = k.ground; val fl = k.floors; val fh = k.storey
        val a = { o: Double -> if (openA) -o else 0.0 }; val e = { o: Double -> l + (if (openB) o else 0.0) }
        fun band(o: Double, b: Double, t: Double, c: Int) = w.box(a(o), e(o), o, b, t, c)
        // the windows stand on axes, tall and narrow
        val m = if (l > 6 && (k.kind == PERA || k.kind == BRICK)) .75 else .4
        val n = max(1, ((l - 2 * m) / (2.0 + s % 4 * .16)).roundToInt()); val ax = (l - 2 * m) / n; val ww = min(1.2, ax * .56).coerceAtLeast(.5)
        val mid = { i: Int -> m + (i + .5) * ax }
        val low = { f: Int -> gf + f * fh + (if (f == 0 && k.kind != SMALL && !plain) .32 else .72) }; val high = { f: Int -> gf + (f + 1) * fh - .55 }
        val top = gf + fl * fh; val deep = .17
        if (lod == 3) { // far off: a strip of glass at each floor, cut by the piers between the windows
            for (f in 0 until fl) w.box(m, l - m, .12, low(f), high(f), GLASS, if (s / 13 % 100 < 40 && f == s % fl) LIT else PANE); val c = min(n, max(2, (l / 2.6).roundToInt())); if (c > 1) { val cx = (l - 2 * m) / c; for (i in 1 until c) w.add(m + i * cx - cx * .24, m + i * cx + cx * .24, .24); w.end(gf, h - .3, k.wall) }
            w.box(.4, l - .4, .16, .1, gf - .8, GLASS, if (shop) SHOP else PANE); band(.55, h - .35, h + .1, k.trim); return }
        // glass behind everything, then the frames, then the wall itself with its openings
        w.box(m, l - m, .04, gf + .1, top, GLASS, PANE)
        if (lod == 0 || night) run { val r = java.util.Random(s * 31L + n); for (f in 0 until fl) { for (i in 0 until n) if (r.nextInt(100) < 30) w.add(mid(i) - ww / 2, mid(i) + ww / 2, .06); w.end(low(f), high(f), GLASS, LIT) } }
        if (lod < 2) {
            if (lod == 0) { for (i in 0 until n) w.add(mid(i) - .035, mid(i) + .035, .08); w.end(gf + .1, top, k.trim)
                for (f in 0 until fl) { val z = low(f) + (high(f) - low(f)) * .68; w.box(m, l - m, .08, z, z + .07, k.trim) } }
            for (i in 0..n) w.add(if (i == 0) 0.0 else mid(i - 1) + ww / 2 - .09, if (i == n) l else mid(i) - ww / 2 + .09, .12); w.end(gf, top, k.trim)
            for (f in 0..fl) { val b = if (f == 0) gf else high(f - 1) - .1; val t = if (f == fl) top + .02 else low(f) + .1; if (t > b) w.box(0.0, l, .12, b, t, k.trim) }
        }
        for (i in 0..n) w.add(if (i == 0) a(deep) else mid(i - 1) + ww / 2 + (if (lod < 2) .05 else 0.0), if (i == n) e(deep) else mid(i) - ww / 2 - (if (lod < 2) .05 else 0.0), deep); w.end(gf, h, k.wall)
        for (f in 0..fl) { val b = if (f == 0) gf else high(f - 1) + (if (lod < 2) .06 else 0.0); val t = if (f == fl) h else low(f) - (if (lod < 2) .08 else 0.0); band(deep, b, t, k.wall) }
        // round-headed windows: the wall steps in at both upper corners
        if (lod == 0 && !plain && (k.kind == NOUVEAU || k.kind == BRICK)) for (f in 0 until fl) for (j in 0..2) { val g = ww / 2 * doubleArrayOf(.18, .42, .72)[j]
            for (i in 0 until n) { w.add(mid(i) - ww / 2 - .02, mid(i) - ww / 2 + g, deep); w.add(mid(i) + ww / 2 - g, mid(i) + ww / 2 + .02, deep) }; w.end(high(f) - .42 + j * .14, high(f) - .28 + j * .14 + .06, k.wall) }

        ground(w, k, s, lod, shop && !plain, a, e, gf)
        if (plain) { band(.3, h - .28, h + .02, k.trim); return }

        // the bay window (cumba) over the door: a box of its own on brackets, the balcony of the floor above on its top
        val wide = l > 5.2 && fl >= 2 && (k.kind == BAY || k.kind == SMALL && s / 5 % 2 == 0 || k.kind == NOUVEAU && s / 5 % 3 == 0)
        val bays = if (!wide) emptyList() else if (n >= 7) listOf(n / 4, n - 1 - n / 4) else if (n % 2 == 1) listOf(n / 2) else listOf(if (s % 2 == 0) 0 else n - 1)
        val upTo = if (fl > 2 && s / 3 % 3 > 0) fl - 1 else fl; val timber = k.kind == SMALL && s / 9 % 3 > 0; val skin = if (timber) WOOD[s / 13 % WOOD.size] else if (k.kind == BAY && s % 3 == 0) k.trim else k.wall
        for (c in bays) bay(w, k, mid(c), min(ax * 1.25, 3.1).coerceAtLeast(1.9), gf, gf + upTo * fh, upTo, fh, skin, timber, lod, l)
        fun bayed(i: Int, f: Int) = f < upTo && bays.any { abs(mid(it) - mid(i)) < min(ax * 1.25, 3.1).coerceAtLeast(1.9) / 2 + ww / 2 }

        // hoods over the windows: flat caps, and small gables on the first floor
        if (lod == 0 && k.kind != SMALL) for (f in 0 until fl) { val z = high(f) + .06; fun row(half: Double, o: Double, b: Double, t: Double) { for (i in 0 until n) if (!bayed(i, f)) w.add(mid(i) - half, mid(i) + half, o); w.end(b, t, k.trim) }
            row(ww / 2 + .16, .3, z + .08, z + .2); if (k.kind == PERA && f == 0) { row(ww / 2 + .02, .28, z + .2, z + .31); row(ww / 2 - .2, .28, z + .31, z + .42) } else if (k.kind != PERA) row(.13, .27, z - .14, z + .3)
            row(ww / 2 + .12, .28, low(f) - .16, low(f) - .05) }
        // a string course at each floor, a deeper one over the shops
        if (lod < 2) for (f in 1 until fl) if (k.kind == PERA || k.kind == BRICK || f == 1) band(.22, gf + f * fh - .08, gf + f * fh + .1, k.trim)
        band(.34, gf - .1, gf + .12, k.trim)
        // pilasters or corner stones at both ends
        if (lod < 2 && l > 6) { if (k.kind == PERA) { w.add(a(.26), .5, .26); w.add(l - .5, e(.26), .26); if (n >= 5) for (i in listOf(n / 3, n - n / 3)) w.add(m + i * ax - .17, m + i * ax + .17, .26); w.end(gf + .12, h - .5, k.trim) }
            else if (k.kind == BRICK) { if (lod == 0) { var z = gf + .2; var j = 0; val u = ArrayList<Double>(); while (z < h - .8) { u += z; z += .62 }
                for (z0 in u) { val g = if (j++ % 2 == 0) .55 else .32; w.add(a(.23), g, .23); w.add(l - g, e(.23), .23); w.end(z0, z0 + .36, k.trim) } } else { w.add(a(.23), .42, .23); w.add(l - .42, e(.23), .23); w.end(gf + .12, h - .5, k.trim) } } }
        // balconies with iron rails
        if (lod < 2 && k.kind != SMALL) for (f in 0 until fl) { val some = when (k.kind) { PERA -> f == 0 || f == fl - 1 && fl > 3; NOUVEAU -> true; else -> f == upTo && bays.isNotEmpty() || f == 1 }; if (!some) continue
            if (k.kind == PERA && n >= 4) { balcony(w, mid(1) - ww, mid(n - 2) + ww, low(f) - .12, lod, k.trim); continue }
            for (i in 0 until n) if (!bayed(i, f) && (n < 3 || i % 2 == (if (n % 2 == 1) n / 2 % 2 else s % 2))) balcony(w, max(.1, mid(i) - ww * .85), min(l - .1, mid(i) + ww * .85), low(f) - .12, lod, k.trim) }
        // the main cornice in three steps, on small blocks
        band(.26, h - .62, h - .4, k.trim)
        if (lod < 2) { band(.42, h - .24, h - .1, k.trim); if (lod == 0) { val d = max(2, (l / .62).toInt()); for (i in 0 until d) w.add(l * (i + .5) / d - .1, l * (i + .5) / d + .1, .46); w.end(h - .4, h - .24, k.trim) } }
        band(.62, h - .1, h + .1, k.trim)
        // a curved gable over the middle, with an oval in it
        if (lod < 2 && k.kind == NOUVEAU && l > 6 && k.roof != TILED) { val c = l / 2; val g = min(l * .22, 2.6); for (j in 0..3) w.box(c - g * doubleArrayOf(1.0, .86, .62, .3)[j], c + g * doubleArrayOf(1.0, .86, .62, .3)[j], .3, h + .1 + j * .42, h + .54 + j * .42, k.wall, from = -.35); w.box(c - g * .4, c + g * .4, .36, h + .3, h + .42, k.trim); w.box(c - .32, c + .32, .34, h + .55, h + 1.2, GLASS, PANE) }
        // the balustrade of a terrace roof
        else if (lod < 2 && k.roof == FLAT) { band(.1, h + .1, h + .25, k.trim); val d = max(2, (l / (if (lod == 0) .5 else 2.4)).toInt()); val t = if (lod == 0) .07 else .16; for (i in 0..d) w.add((l * i / d - t).coerceAtLeast(0.0), (l * i / d + t).coerceAtMost(l), .06, -.1); w.end(h + .25, h + .85, k.trim); w.box(0.0, l, .1, h + .85, h + .98, k.trim, from = -.14) }
    }

    /** The ground floor: stone piers with round arches and shops between them, or a house door and two windows. */
    private fun ground(w: Side, k: Look, s: Int, lod: Int, shop: Boolean, a: (Double) -> Double, e: (Double) -> Double, gf: Double) {
        val l = w.l; val head = gf - .62; val o = .24; val stone = k.stone
        if (!shop) {
            // a door with its steps and a window or two beside it
            val n = max(1, (l / 2.5).roundToInt()); val ax = l / n; val at = s / 7 % n; val hw = min(.52, ax * .28); val wh = min(head, 2.6)
            w.box(.3, l - .3, .04, .1, wh, GLASS, PANE)
            if (lod < 2) { w.box(ax * (at + .5) - hw, ax * (at + .5) + hw, .07, 0.0, wh - .35, WOOD[s / 13 % WOOD.size]); w.box(ax * (at + .5) - .8, ax * (at + .5) + .8, .75, 0.0, .18, 0xA9A294) }
            for (i in 0..n) w.add(if (i == 0) a(o) else ax * (i - .5) + hw, if (i == n) e(o) else ax * (i + .5) - hw, o); w.end(0.0, gf, stone)
            for (i in 0 until n) if (i != at) w.add(ax * i, ax * (i + 1), o); w.end(0.0, .95, stone)
            w.box(a(o), e(o), o, wh, gf, stone); return
        }
        val n = max(1, (l / (3.0 + s % 3 * .3)).roundToInt()); val ax = l / n; val p = if (n == 1) .3 else .34; val arch = s / 19 % 5 < 3; val door = s / 7 % n
        w.box(.1, l - .1, .04, .02, head, GLASS, SHOP)
        val frame = WOOD[s / 31 % WOOD.size]
        if (lod < 2) { // the wooden shop fronts: a sill board, posts, a transom
            w.box(.1, l - .1, .1, 0.0, .5, frame); for (i in 0 until n) { val c = ax * (i + .5); val g = (ax - 2 * p) / 2; if (lod == 0) { w.add(c - g / 3 - .04, c - g / 3 + .04, .1); w.add(c + g / 3 - .04, c + g / 3 + .04, .1); w.add(c - g - .02, c - g + .09, .1); w.add(c + g - .09, c + g + .02, .1) } else w.add(c - .04, c + .04, .1) }; w.end(.5, head, frame)
            w.box(.1, l - .1, .1, head - 1.02, head - .92, frame) }
        for (i in 0..n) w.add(if (i == 0) a(o) else ax * i - p, if (i == n) e(o) else ax * i + p, o); w.end(0.0, gf, stone)
        w.box(a(o), e(o), o, head, gf, stone)
        if (lod < 2) { if (lod == 0) for (i in 0..n) w.add(if (i == 0) a(.32) else ax * i - p - .07, if (i == n) e(.32) else ax * i + p + .07, .32); w.end(0.0, .55, stone) }
        // the arches: the stone steps in towards their crown, and a keystone
        val g = (ax - 2 * p) / 2; if (arch) { val t = if (lod == 0) 5 else if (lod == 1) 2 else 0; val r = min(1.0, g * .8)
            for (j in 0 until t) { val y = (j + .5) / t; val x = g * (1 - kotlin.math.sqrt(1 - y * y * .96)); for (i in 0 until n) { val c = ax * (i + .5); w.add(c - g - .02, c - g + x, o); w.add(c + g - x, c + g + .02, o) }; w.end(head - r + r * j / t, head - r + r * (j + 1) / t + .01, stone) }
            if (lod == 0) { for (i in 0 until n) w.add(ax * (i + .5) - .15, ax * (i + .5) + .15, .36); w.end(head - .12, head + .32, k.trim) } }
        // each shop's own board, and here and there an awning
        if (lod < 2) for (i in 0 until n) { val q = StreetShapes.mix(s, i + 3); val c = ax * (i + .5); if (i == door && n > 2) continue
            if (!arch || q % 3 == 0) w.box(c - g - .1, c + g + .1, .33, head + (if (arch) .06 else -.02), head + .46, SIGNS[q / 5 % SIGNS.size])
            if (lod == 0 && !arch && q / 3 % 5 < 2) { val aw = AWNINGS[q / 11 % AWNINGS.size]; for (j in 0..2) w.box(c - g, c + g, 1.35 - j * .36, head - .42 + j * .13, head - .29 + j * .13, aw, from = .02) } }
    }

    private fun bay(w: Side, k: Look, c0: Double, wide: Double, b: Double, t: Double, fl: Int, fh: Double, skin: Int, timber: Boolean, lod: Int, l: Double) {
        val g = wide / 2; val c = c0.coerceIn(g + .05, max(g + .05, l - g - .05)); val o = .95
        w.box(c - g, c + g, o - .08, b + .05, t, GLASS, PANE)
        // the wall round its windows: posts at the corners and the middle, a band at each floor
        for (x in doubleArrayOf(-g, 0.0, g)) { val h = if (x == 0.0) .13 else .2; w.add((c + x - h).coerceAtLeast(c - g - .02), (c + x + h).coerceAtMost(c + g + .02), o, o - .22) }; w.add(c - g - .02, c - g + .1, .3); w.add(c + g - .1, c + g + .02, .3); w.end(b, t, skin)
        for (f in 0..fl) { val z0 = if (f == 0) b - .12 else b + f * fh - .5; val z1 = if (f == fl) t + .06 else b + f * fh + .72; w.box(c - g - .02, c + g + .02, o, z0, z1, skin); if (lod < 2) w.box(c - g - .08, c + g + .08, o + .07, z1 - .02, z1 + .07, k.trim) }
        w.box(c - g - .14, c + g + .14, o + .14, t + .06, t + .24, k.trim)
        if (timber && lod < 2) for (j in 0..2) w.box(c - g + j * .22, c + g - j * .22, o - .2 - j * .22, t + .24 + j * .16, t + .4 + j * .16, 0xA8543A)
        else if (lod == 0) rail(w, c - g, c + g, o, t + .24, true)
        // it stands on brackets
        if (lod == 0) for (j in 1..3) { w.add(c - g + .15, c - g + .45, o - j * .24); w.add(c + g - .45, c + g - .15, o - j * .24); w.end(b - .12 - j * .16, b - .12 - (j - 1) * .16, k.trim) }
    }
    private fun balcony(w: Side, e0: Double, e1: Double, z: Double, lod: Int, stone: Int) { w.box(e0, e1, .85, z - .16, z, stone); rail(w, e0, e1, .85, z, lod == 0) }
    private fun rail(w: Side, e0: Double, e1: Double, o: Double, z: Double, fine: Boolean) {
        w.add(e0, e1, o, o - .05); if (fine) { w.add(e0, e0 + .05, o); w.add(e1 - .05, e1, o) }; w.end(z + .86, z + .94, IRON)
        w.add(e0, e1, o - .01, o - .04); w.end(z + .1, z + .15, IRON)
        val n = if (fine) max(1, ((e1 - e0) / .27).toInt()) else 2; val t = if (fine) .018 else .035; for (i in 0..n) { val x = e0 + .03 + (e1 - e0 - .06) * i / n; w.add(x - t, x + t, o - .01, o - .04) }; w.end(z, z + .86, IRON)
    }

    // ---------------------------------------------------------------- the roofs

    /** The roof on the outline [ring] (x, y...), from [h] up; false where the outline cannot be drawn in, and a flat roof is wanted instead. */
    fun roof(ring: FloatArray, h: Double, k: Look, short: Double, lod: Int, out: Out): Boolean {
        fun lay(r: FloatArray, b: Double, t: Double, c: Int) = out.put(listOf(DoubleArray(r.size) { r[it].toDouble() }), b, t, c, WALL)
        if (k.roof == MANSARD) { if (StreetMansard.inset(ring, .6f) == null) return false
            var z = h + .1; val n = if (lod == 0) 6 else if (lod == 1) 3 else 2; for (j in 0 until n) { val r = StreetMansard.inset(ring, .1f + j * 1.2f / n) ?: break; lay(r, z, z + 2.6 / n, k.cover); z += 2.6 / n }
            (StreetMansard.inset(ring, 1.25f) ?: StreetMansard.inset(ring, .5f))?.let { lay(it, z, z + .16, 0x8E9497) }
            StreetMansard.inset(ring, 2.7f)?.let { lay(it, z + .16, z + .5, 0x9AA09F) }; return true }
        if (k.roof == TILED) { val run = min(short * .46, 5.5); val n = if (lod == 0) 9 else if (lod == 1) 5 else if (lod == 2) 3 else 2; val step = run / n; val up = min(run * .52, 2.6) / n; var z = h + .1; var any = false
            for (j in 0 until n) { val r = StreetMansard.inset(ring, (if (j == 0) .02 else j * step).toFloat()) ?: break; lay(r, z, z + up, if (j % 2 == 0) k.cover else shade(k.cover, .965)); z += up; any = true }
            return any }
        return false
    }

    /** A dormer on a mansard at [t] metres along the wall (px, py) - (qx, qy). */
    fun dormers(px: Double, py: Double, qx: Double, qy: Double, h: Double, k: Look, s: Int, lod: Int, out: Out) {
        val l = hypot(qx - px, qy - py); if (l < 3) return; val w = Side(px, py, (qx - px) / l, (qy - py) / l, l, out); val n = max(1, (l / (2.7 + s % 3 * .3)).toInt()); val at = { i: Int -> l * (i + .5) / n }
        for (i in 0 until n) w.add(at(i) - .58, at(i) + .58, -.12, -1.3); w.end(h + .2, h + 1.85, k.trim)
        for (i in 0 until n) w.add(at(i) - .38, at(i) + .38, -.06, -.5); w.end(h + .5, h + 1.62, GLASS, PANE)
        if (lod == 0) { for (i in 0 until n) w.add(at(i) - .03, at(i) + .03, -.03, -.5); w.end(h + .5, h + 1.62, k.trim) }
        for (i in 0 until n) w.add(at(i) - .7, at(i) + .7, 0.0, -1.35); w.end(h + 1.85, h + 1.97, k.trim)
        if (lod < 2) { for (i in 0 until n) w.add(at(i) - .42, at(i) + .42, -.04, -1.35); w.end(h + 1.97, h + 2.15, k.cover) }
    }

    // ---------------------------------------------------------------- churches

    /** The long wall of a brick church: buttresses, tall pointed windows with stone round them, and bands of stone. */
    fun church(px: Double, py: Double, qx: Double, qy: Double, h: Double, s: Int, lod: Int, brick: Int, out: Out) {
        val l = hypot(qx - px, qy - py); if (l < 2.4) return; val w = Side(px, py, (qx - px) / l, (qy - py) / l, l, out); val stone = 0xD9CFBB
        val n = max(1, (l / 4.2).roundToInt()); val ax = l / n; val g = min(.75, ax * .24); val z0 = min(1.8, h * .22); val z1 = h * .8
        for (i in 0 until n) w.add(ax * (i + .5) - g - .2, ax * (i + .5) + g + .2, .1); w.end(z0 - .2, z1 - g, stone)
        for (i in 0 until n) w.add(ax * (i + .5) - g, ax * (i + .5) + g, .16); w.end(z0, z1 - g, 0x34445E, PANE)
        val t = if (lod == 0) 5 else if (lod == 1) 3 else 1
        for (j in 0 until t) { val x = kotlin.math.cos((j + .5) / t * Math.PI / 2.15); for (i in 0 until n) w.add(ax * (i + .5) - g * x - .2, ax * (i + .5) + g * x + .2, .1); w.end(z1 - g + g * 1.6 * j / t, z1 - g + g * 1.6 * (j + 1) / t, stone)
            for (i in 0 until n) w.add(ax * (i + .5) - g * x, ax * (i + .5) + g * x, .16); w.end(z1 - g + g * 1.6 * j / t, z1 - g + g * 1.6 * (j + 1) / t - (if (j == t - 1) .12 else 0.0), 0x34445E, PANE) }
        if (lod < 2) { for (i in 0 until n) w.add(ax * (i + .5) - .05, ax * (i + .5) + .05, .2); w.end(z0, z1, stone)
            for (i in 0..n) w.add((ax * i - .38).coerceAtLeast(0.0), (ax * i + .38).coerceAtMost(l), .75); w.end(0.0, h * .62, brick); for (i in 0..n) w.add((ax * i - .42).coerceAtLeast(0.0), (ax * i + .42).coerceAtMost(l), .8); w.end(h * .62, h * .62 + .22, stone)
            for (i in 0..n) w.add((ax * i - .34).coerceAtLeast(0.0), (ax * i + .34).coerceAtMost(l), .42); w.end(h * .62 + .22, h * .86, brick) }
        w.box(0.0, l, .22, 0.0, .6, 0xA99E8B); w.box(0.0, l, .14, h * .9, h * .9 + .2, stone); w.box(0.0, l, .4, h - .25, h + .05, stone)
    }
    /** The roof and the bell tower of a brick church on the outline [p] (x, y...): a steep tiled roof along the nave, the tower at one end with its openings and a copper spire. */
    fun steeple(p: DoubleArray, h: Double, s: Int, out: Out) {
        val n = p.size / 2; var best = 0.0; var ang = 0.0
        for (i in 0 until n) { val j = (i + 1) % n; val d = hypot(p[j * 2] - p[i * 2], p[j * 2 + 1] - p[i * 2 + 1]); if (d > best) { best = d; ang = kotlin.math.atan2(p[j * 2 + 1] - p[i * 2 + 1], p[j * 2] - p[i * 2]) } }
        val ca = kotlin.math.cos(ang); val sa = kotlin.math.sin(ang); var u0 = 1e9; var u1 = -1e9; var v0 = 1e9; var v1 = -1e9; var area = 0.0
        for (i in 0 until n) { val j = (i + 1) % n; val u = p[i * 2] * ca + p[i * 2 + 1] * sa; val v = -p[i * 2] * sa + p[i * 2 + 1] * ca; u0 = min(u0, u); u1 = max(u1, u); v0 = min(v0, v); v1 = max(v1, v); area += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }
        val len = u1 - u0; val wid = v1 - v0; if (len < 4 || wid < 4) return
        val brick = brick(s); val stone = 0xD9CFBB; val tile = 0x8E4636; val vc = (v0 + v1) / 2
        fun box(ua: Double, ub: Double, va: Double, vb: Double, b: Double, t: Double, c: Int, pane: Int = WALL) {
            fun x(u: Double, v: Double) = u * ca - v * sa
            fun y(u: Double, v: Double) = u * sa + v * ca
            out.put(listOf(doubleArrayOf(x(ua, va), y(ua, va), x(ub, va), y(ub, va), x(ub, vb), y(ub, vb), x(ua, vb), y(ua, vb))), b, t, c, pane) }
        if (abs(area) / 2 / (len * wid) > .74) { val run = min(wid / 2, 9.0); val up = run * .95 / 9; for (j in 0 until 9) box(u0, u1, vc - wid / 2 * (1 - j / 9.0), vc + wid / 2 * (1 - j / 9.0), h + j * up, h + (j + 1) * up, if (j % 2 == 0) tile else shade(tile, .96)) }
        else { val f = FloatArray(p.size) { p[it].toFloat() }; for (j in 0 until 7) { val r = StreetMansard.inset(f, .02f + j * min(len, wid).toFloat() * .05f) ?: break; out.put(listOf(DoubleArray(r.size) { r[it].toDouble() }), h + j * .75, h + (j + 1) * .75, if (j % 2 == 0) tile else shade(tile, .96), WALL) } }
        // the tower, on whichever end lies in the building
        val t = (min(wid, len) * .3).coerceIn(2.6, 6.4); val g = t / 2; val th = h * 1.75 + 5
        fun has(u: Double, v: Double): Boolean { val x = u * ca - v * sa; val y = u * sa + v * ca; var c = false; var j = n - 1; for (i in 0 until n) { if ((p[i * 2 + 1] > y) != (p[j * 2 + 1] > y) && x < (p[j * 2] - p[i * 2]) * (y - p[i * 2 + 1]) / (p[j * 2 + 1] - p[i * 2 + 1]) + p[i * 2]) c = !c; j = i }; return c }
        val at = listOf(u0 + g + .2 to vc, u1 - g - .2 to vc, u0 + g + .2 to v0 + g + .2, u0 + g + .2 to v1 - g - .2, u1 - g - .2 to v0 + g + .2, u1 - g - .2 to v1 - g - .2).firstOrNull { has(it.first, it.second) } ?: ((u0 + u1) / 2 to vc)
        fun cube(o: Double, b: Double, z: Double, c: Int) = box(at.first - o, at.first + o, at.second - o, at.second + o, b, z, c)
        cube(g, 0.0, th, brick); for (a in intArrayOf(-1, 1)) for (e in intArrayOf(-1, 1)) box(at.first + a * g - .35, at.first + a * g + .35, at.second + e * g - .35, at.second + e * g + .35, 0.0, th + .9, stone)
        for (z in doubleArrayOf(h + .4, th * .72, th - .5)) cube(g + .22, z, z + .4, stone)
        val z0 = th * .72 + .9; val z1 = th - 1.6
        if (z1 > z0) for (e in intArrayOf(-1, 1)) for (k in 0..2) { val w = g * doubleArrayOf(.52, .4, .2)[k]; val lo = if (k == 0) z0 else z1 + (k - 1) * .35; val hi = z1 + k * .35
            box(at.first - w, at.first + w, at.second + e * (g + .06) - .06, at.second + e * (g + .06) + .06, lo, hi, 0x34445E, PANE); box(at.first + e * (g + .06) - .06, at.first + e * (g + .06) + .06, at.second - w, at.second + w, lo, hi, 0x34445E, PANE) }
        cube(g + .4, th, th + .35, stone); for (k in 0 until 9) cube(g * (1.02 - k / 9.0), th + .35 + k * t * .24, th + .35 + (k + 1) * t * .24, 0x6E9585); val e = th + .35 + 9 * t * .24
        cube(.07, e - .2, e + 1.7, 0xD4AF37); box(at.first - .45, at.first + .45, at.second - .07, at.second + .07, e + .95, e + 1.1, 0xD4AF37)
    }
    private val BRICKS = intArrayOf(0xA5523C, 0x9A4A37, 0xB0604A, 0xA85A45)
    /** How tall a church is: a height nobody recorded comes from how large it is. */
    fun churchHeight(h: Double, area: Double) = if (abs(h - 5.0) < .01) (kotlin.math.sqrt(area) * .5).coerceIn(7.0, 16.0) else h.coerceIn(6.0, 25.0)
    fun brick(s: Int) = BRICKS[s % BRICKS.size]

    fun shade(c: Int, k: Double) = (min(255.0, (c shr 16 and 255) * k).toInt() shl 16) or (min(255.0, (c shr 8 and 255) * k).toInt() shl 8) or min(255.0, (c and 255) * k).toInt()

    // ---------------------------------------------------------------- made once

    /** Houses already made, as they are written into the map's data: moving on builds only the ones that are new. */
    private val made = object : LinkedHashMap<String, Pair<String, Int>>(256, .75f, true) {}
    private var size = 0
    /** The old houses in stone and the churches in brick; off, everything looks as it did before. */
    @Volatile var on = true
    @Volatile var room = 5_000_000
    fun kept(key: String): Pair<String, Int>? = synchronized(made) { made[key] }
    fun keep(key: String, text: String, pieces: Int) = synchronized(made) {
        made.put(key, text to pieces)?.let { size -= it.first.length }; size += text.length
        val i = made.entries.iterator(); while (size > room && i.hasNext()) { size -= i.next().value.first.length; i.remove() }
    }
}
