package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A station under the ground: an island platform with a track on each side, moving stairs up to a hall with ticket gates, and the way out to the
 * street. In its own measure the platform is at 0 and runs along y, the outward track (dir 0) lies on the right and is driven towards +y.
 */
internal object StreetSub {
    const val EDGE = 4.9f; const val TRACK = 6.42f; const val HALL = 6.3f; const val PACE = .75f
    private const val GATE = 26f
    /** Half the length of the platform for each kind of line. */
    fun reach(kind: Int): Float = StreetHulls.form(kind).let { it.l * it.cars / 2 + 3f }
    /** Where the stairs begin and end, the hall ends and the way out begins, along y. */
    fun foot(kind: Int) = -reach(kind) + 5f; fun head(kind: Int) = foot(kind) - 11.5f; fun back(kind: Int) = head(kind) - GATE
    /** Which way the moving stairs carry one who stands at [x], [y]: along y, metres a second. */
    fun carry(kind: Int, x: Float, y: Float): Float = if (y < head(kind) - .1f || y > foot(kind) + .1f) 0f else if (x in -2.15f..-1.05f) -PACE else if (x in 1.05f..2.15f) PACE else 0f

    private val decks = arrayOfNulls<SDeck>(5)
    fun deck(kind: Int): SDeck = decks[kind] ?: make(kind).also { decks[kind] = it }
    private fun make(kind: Int): SDeck { val r = reach(kind); val f = foot(kind); val h = head(kind); val b = back(kind); val e = EDGE - .32f; val bl = ArrayList<Float>(); val st = ArrayList<Float>()
        val fl = arrayListOf(-e, f, e, r - .3f, 0f, 0f, -e, -r + .3f, -2.95f, f + .5f, 0f, 0f, 2.95f, -r + .3f, e, f + .5f, 0f, 0f,
            -2.05f, h, -1.15f, f, HALL, 0f, 1.15f, h, 2.05f, f, HALL, 0f, -.62f, h, .62f, f, HALL, 0f, -8.7f, b, 8.7f, h, HALL, HALL, -2.2f, b - 7.4f, 2.2f, b + .2f, HALL + 4f, HALL)
        for (y in pillars(kind)) bl += listOf(-.42f, y - .42f, .42f, y + .42f, 0f, 4f); for (y in benches(kind)) { bl += listOf(-.55f, y - 1.05f, .55f, y + 1.05f, 0f, .9f); for (i in -1..1) { st += listOf(.34f, y + i * .62f, 0f, 90f, -.34f, y + i * .62f, 0f, 270f) } }
        // the gates: posts across the hall, ways through between them
        val g = h - 9f; for (i in 0..8) { val x = -4f + i; bl += listOf(x - .1f, g - .6f, x + .1f, g + .6f, HALL, HALL + 1.1f) }; bl += listOf(-8.9f, g - .1f, -4f, g + .1f, HALL, HALL + 1.2f, 4f, g - .1f, 8.9f, g + .1f, HALL, HALL + 1.2f)
        for (e2 in floatArrayOf(-1f, 1f)) bl += listOf(if (e2 > 0) 8f else -8.9f, b + 5f, if (e2 > 0) 8.9f else -8f, b + 10f, HALL, HALL + 2f); bl += listOf(-7.4f, g + 1.2f, -5.4f, g + 3f, HALL, HALL + 2.4f)
        return SDeck(r, 9f, fl.toFloatArray(), bl.toFloatArray(), st.toFloatArray(), floatArrayOf(-9f, h - 1f, 9f, r, 4.3f, -9f, b, 9f, h, HALL + 3.4f, -2.4f, b - 8f, 2.4f, b, HALL + 7f)) }
    fun pillars(kind: Int): List<Float> { val r = reach(kind); val o = ArrayList<Float>(); var y = foot(kind) + 7f; while (y < r - 4f) { o += y; y += 9f }; return o }
    fun benches(kind: Int): List<Float> = pillars(kind).let { p -> (0 until p.size - 1).filter { it % 2 == 0 }.map { (p[it] + p[it + 1]) / 2 } }

    /** The station's own colours: the walls' tiles by [seed], the line's in [K.TINT]. The names stand on the picture rows [NAME] and on. */
    const val ROWS = 8; const val NAME = 0; const val OUT = 1; const val BACK = 2; const val EXIT = 3; const val LINE = 4; const val TICKETS = 5
    private fun SMesh.text(ax: Float, ay: Float, bx: Float, by: Float, z0: Float, z1: Float, row: Int) = wall(ax, ay, bx, by, z0, z1, 0xFFFFFF, K.SIGN, .002f, .998f, (row + .97f) / ROWS, (row + .03f) / ROWS)

    /** How a station is dressed: its walls and what they are made of, floor, pillars (0 square and tiled, 1 square and smooth, 2 round), ceiling, and what else its land builds. */
    class Dress(val wall: Int, val kind: Float, val floor: Int, val pillar: Int, val roof: Int, val band: Int, val bands: List<FloatArray> = emptyList(), /** How far in the vault's curve reaches; 0 for a flat ceiling. */ val arch: Float = 0f, val vault: Int = wall, val vaultKind: Float = kind, val ribs: Boolean = false, val beams: Boolean = false, val pipes: Boolean = false, val disc: Boolean = false, val gates: Boolean = false)
    private fun b(z0: Float, z1: Float, c: Int = -1) = floatArrayOf(z0, z1, c.toFloat())
    private val HERE = arrayOf(Dress(0xE9E6DD, K.TILES, 0xC9C4BA, 0, 0xE6E6E2, 0x7A8A92), Dress(0xB9A98F, K.MARBLE, 0xB6B9BA, 2, 0xDAD6CC, 0x6A4A34, listOf(b(.6f, 1.0f, 0x5A4636))), Dress(0x8F969A, K.PLASTER, 0x9A9EA0, 1, 0x34383D, 0xB5402A, beams = true, pipes = true), Dress(0x2F5D7A, K.TILES, 0xC9C4BA, 2, 0xE6E6E2, 0xE9E6DD, listOf(b(3.2f, 3.5f), b(.6f, .9f))),
        Dress(0xD8D2C2, K.ASHLAR, 0xD4CCBE, 0, 0xE0DCD0, 0x8A6A3A, arch = 2.6f, ribs = true), Dress(0xCED8D6, K.PANEL, 0xB6B9BA, 1, 0x3A3E44, 0x1F8A8A, listOf(b(2.95f, 3.1f)), gates = true), Dress(0xA24A34, K.BRICK, 0x9A958A, 0, 0xD9D4C8, 0x3A2A24, arch = 2.2f), Dress(0xE4DACB, K.TILES, 0xD4CCBE, 2, 0xE6E6E2, 0x2F7A6A, listOf(b(1.2f, 1.45f), b(2.9f, 3.05f, 0xB5402A))))
    private val BRITISH = arrayOf(Dress(0xEFEBDD, K.TILES, 0x8E9092, 2, 0xE4E0D4, 0x7A1F2A, listOf(b(.6f, 1.15f), b(2.95f, 3.05f)), 2.9f, 0xE8E4D8, K.PLASTER, disc = true), Dress(0xE8E2CC, K.TILES, 0x8E9092, 2, 0xE4E0D4, 0x1F5A3C, listOf(b(.6f, 1.0f), b(1.2f, 1.27f), b(2.9f, 3.0f)), 2.9f, ribs = true, disc = true), Dress(0x9AA0A4, K.PLASTER, 0x7E8284, 1, 0x4A4E54, 0x2F5FA8, beams = true, pipes = true, disc = true), Dress(0xA8503A, K.BRICK, 0x8A8A84, 1, 0x3A3E44, 0x2A3A34, beams = true, disc = true), Dress(0xE6E9EA, K.PANEL, 0xA9ADB0, 1, 0x9AA0A5, 0x1F3F8F, listOf(b(2.9f, 3.0f)), 2.2f, gates = true, disc = true))
    private val FRENCH = arrayOf(Dress(0xF1EFE6, K.TILES, 0x4A4C4E, 0, 0xEEECE2, 0x2F5D8A, listOf(b(1.0f, 1.08f)), 3.3f), Dress(0xF1EFE6, K.TILES, 0x55575A, 2, 0xEEECE2, 0x8A5A2A, listOf(b(.6f, .8f), b(2.95f, 3.1f)), 3.3f, ribs = true), Dress(0xE07A2A, K.TILES, 0x4A4C4E, 1, 0xEEECE2, 0xF1EFE6, listOf(b(2.6f, 2.95f)), 3.3f, 0xF1EFE6), Dress(0xD9D2C0, K.ASHLAR, 0x6A6C6E, 0, 0xE4DECE, 0x7A6A4A, arch = 3.3f), Dress(0xA9B0B4, K.PANEL, 0x8A8E90, 1, 0x5A5F64, 0x5A2D91, beams = true, gates = true))
    private val JAPANESE = arrayOf(Dress(0xEEF0EE, K.TILES, 0xD4D6D2, 0, 0xF0F1EE, 0x2F8A5A, listOf(b(2.95f, 3.1f)), gates = true), Dress(0xE4E8EA, K.PANEL, 0xC9CCCA, 1, 0xEDEEEC, 0xE0803A, listOf(b(.6f, .9f)), gates = true, beams = true), Dress(0xD8CDB8, K.TILES, 0xC4BCA8, 0, 0xEDEBE4, 0x9A3A3A, listOf(b(1.1f, 1.25f)), pipes = true))
    private val AMERICAN = arrayOf(Dress(0xE6E4DA, K.TILES, 0x8A8A86, 1, 0x6A6E70, 0x2A5A3E, listOf(b(3.0f, 3.35f), b(2.9f, 2.95f, 0x9A6A2A)), beams = true, pipes = true), Dress(0xDEDCD0, K.TILES, 0x7E7E7A, 1, 0x5A5E60, 0x2F4A8A, listOf(b(3.0f, 3.35f)), beams = true, pipes = true), Dress(0xA9A69C, K.PLASTER, 0x8A4A3A, 2, 0x9A978E, 0x6A6862, arch = 3.3f, ribs = true))
    private val GERMANS = arrayOf(Dress(0xE0B83A, K.TILES, 0x8E9092, 1, 0x9AA0A5, 0x24272B, listOf(b(2.95f, 3.05f)), beams = true), Dress(0x3E7A5A, K.TILES, 0x9A9C9A, 0, 0xE0E0DA, 0xEDEBE4, listOf(b(3.0f, 3.2f))), Dress(0xB5563A, K.TILES, 0x9A9C9A, 1, 0x4A4E54, 0xE0D8C8, beams = true), Dress(0xC9CCCE, K.PANEL, 0xA9ADB0, 1, 0x34383D, 0x2F5FA8, listOf(b(1.0f, 1.3f))))
    private val EASTERN = arrayOf(Dress(0xE2D8C4, K.MARBLE, 0xA8432F, 2, 0xF0ECE0, 0xB08A3A, listOf(b(3.0f, 3.15f), b(.6f, 1.0f, 0x6A5A48)), 3.0f, 0xF1EDE2, K.PLASTER, ribs = true), Dress(0xE9ECEC, K.PANEL, 0xCFD2D2, 1, 0xEDEFEE, 0xC0202A, listOf(b(2.95f, 3.1f)), gates = true))
    private fun dress(seed: Int): Dress { val l = when (StreetCulture.land) { StreetCulture.Land.BRITAIN -> BRITISH; StreetCulture.Land.FRANCE -> FRENCH; StreetCulture.Land.JAPAN -> JAPANESE; StreetCulture.Land.AMERICA -> AMERICAN; StreetCulture.Land.GERMAN, StreetCulture.Land.NORTH -> GERMANS; StreetCulture.Land.EASTASIA, StreetCulture.Land.OTHER -> EASTERN; else -> HERE }; return l[seed % l.size] }

    fun station(kind: Int, seed: Int): SMesh = SMesh(1 shl 16).apply { val r = reach(kind); val f = foot(kind); val h = head(kind); val b = back(kind); val g = h - 9f; val top = 4.3f; val low = -StreetHulls.form(kind).f
        val d = dress(seed); val tile = d.wall; val wk = d.kind; val floor = d.floor; val dark = 0x2C3036; val style0 = d.pillar
        // ---- the platform and its edges: the warning strip, the line one stands behind
        flat(-EDGE, f, EDGE, r, 0f, floor, K.TILES, EDGE * 2, r - f); for (e in floatArrayOf(-1f, 1f)) { val a = min(e * 2.75f, e * EDGE); flat(a, -r, a + EDGE - 2.75f, f, 0f, floor, K.TILES, 2.1f, f + r); flat(min(e * (EDGE - .42f), e * (EDGE - .02f)), -r, max(e * (EDGE - .42f), e * (EDGE - .02f)), r, .008f, 0xE8C22E, K.TILES, .4f, r * 2); if (e > 0) wall(EDGE, -r, EDGE, r, low, 0f, 0x8A8E90, K.PLASTER) else wall(-EDGE, r, -EDGE, -r, low, 0f, 0x8A8E90, K.PLASTER) }
        // ---- the tracks, the walls behind them with the station's name, the ceiling
        for (e in floatArrayOf(-1f, 1f)) { bed(this, e * TRACK, -r, r, low); val x = e * 8.7f; fun w(a: Float, c: Float, z0: Float, z1: Float, col: Int, k: Float, o: Float = 0f) { if (e > 0) wall(x - o, c, x - o, a, z0, z1, col, k, 0f, c - a, 0f, z1 - z0) else wall(x + o, a, x + o, c, z0, z1, col, k, 0f, c - a, 0f, z1 - z0) }
            w(-r, r, low, .6f, 0x5A5E60, K.PLASTER); w(-r, r, .6f, top, tile, wk); w(-r, r, 2.72f, 2.86f, 0xFFFFFF, K.TINT, .01f); w(-r, r, 1.02f, 1.1f, 0xFFFFFF, K.TINT, .01f)
            var y = -r + 9f; var i = 0; while (y < r - 5f) { if (i % 2 == 0) { box(e * 8.64f, y, .06f, 6.4f, 1.55f, 2.45f, 0x14181C, K.PANEL); if (e > 0) text(8.6f, y + 3.1f, 8.6f, y - 3.1f, 1.61f, 2.39f, NAME) else text(-8.6f, y - 3.1f, -8.6f, y + 3.1f, 1.61f, 2.39f, NAME) } else picture(e, y, seed + i * 7); y += 11f; i++ } }
        // the ceiling: panels between two rows of lamps
        quad(-8.7f, r, top, 8.7f, r, top, 8.7f, h, top, -8.7f, h, top, d.roof, K.PANEL, 0f, 0f, 17f, r - h); for (x in floatArrayOf(-3.4f, 3.4f)) { box(x, (r + f) / 2, .3f, r - f - 2f, top - .12f, top - .02f, 0xFFFFFF, K.GLOW) }; for (x in floatArrayOf(-7.9f, 7.9f)) box(x, 0f, .12f, r * 2 - 1f, top - .3f, top - .22f, 0xF4F8FF, K.GLOW)
        // over the tracks the ceiling comes down to the wall in a curve, with ribs on it where the land builds so; a band of the wall's second colour, beams, pipes
        if (d.arch > 0f) for (e in floatArrayOf(-1f, 1f)) { val n = 6; for (q in 0 until n) { fun ax(g: Int): Float { val t = g / n.toFloat() * PI.toFloat() / 2; return e * (8.7f - d.arch * (1 - cos(t))) }; fun az(g: Int): Float { val t = g / n.toFloat() * PI.toFloat() / 2; return top - .02f - 1.35f + 1.33f * sin(t) }
            val x0 = ax(q); val x1 = ax(q + 1); val z0 = az(q); val z1 = az(q + 1); if (e > 0) quad(x0, r, z0, x0, -r, z0, x1, -r, z1, x1, r, z1, d.vault, d.vaultKind, 0f, 0f, r * 2, .5f) else quad(x0, -r, z0, x0, r, z0, x1, r, z1, x1, -r, z1, d.vault, d.vaultKind, 0f, 0f, r * 2, .5f)
            if (d.ribs) { var y = -r + 3f; while (y < r) { val o = .05f; if (e > 0) quad(x0 - o, y + .14f, z0 - o, x0 - o, y - .14f, z0 - o, x1 - o, y - .14f, z1 - o, x1 - o, y + .14f, z1 - o, d.band, K.PANEL) else quad(x0 + o, y - .14f, z0 - o, x0 + o, y + .14f, z0 - o, x1 + o, y + .14f, z1 - o, x1 + o, y - .14f, z1 - o, d.band, K.PANEL); y += 6f } } } }
        for (e in floatArrayOf(-1f, 1f)) for (q in d.bands) box(e * 8.68f, 0f, .05f, r * 2, q[0], q[1], if (q[2] < 0f) d.band else q[2].toInt(), K.TILES)
        if (d.beams) { var y = f + 2.5f; while (y < r) { box(0f, y, 17.2f, .28f, top - .34f, top, d.band, K.PANEL); y += 4.5f } }; if (d.pipes) for ((x, q) in listOf(-1.1f to .09f, 1.2f to .06f, 1.5f to .045f)) limb(x, f + 1f, top - .22f, x, r, top - .22f, q, q, q, q, 7, 0x6A7076, K.PANEL)
        // the round sign of the line on the wall, as some lands have it, with the name's bar over it
        if (d.disc) for (e in floatArrayOf(-1f, 1f)) { var y = -r + 14.5f; while (y < r - 5f) { limb(e * 8.66f, y, 2.0f, e * 8.60f, y, 2.0f, .62f, .62f, .62f, .62f, 22, 0xC8202E, K.PANEL); limb(e * 8.60f, y, 2.0f, e * 8.585f, y, 2.0f, .42f, .42f, .42f, .42f, 20, 0xF4F4F0, K.PANEL); box(e * 8.57f, y, .03f, 1.7f, 1.87f, 2.13f, 0x1F3F8F, K.PANEL); y += 22f } }
        if (d.gates) for (e in floatArrayOf(-1f, 1f)) { var y = -r + 1f; var g0 = 0; while (y < r - 1f) { box(e * (EDGE - .16f), y + .6f, .12f, 1.2f, 0f, 1.25f, 0xD9DDDF, K.PANEL); box(e * (EDGE - .16f), y + .6f, .13f, 1.0f, 1.0f, 1.12f, 0xFFFFFF, K.TINT); y += if (g0 % 2 == 0) 2.5f else 2.5f; g0++ } }
        for (y in pillars(kind)) { if (style0 == 2) { post(0f, y, .42f, 0f, top, if (d.arch > 0f) tile else 0xF1EFE9, if (d.arch > 0f) wk else K.TILES, 14); post(0f, y, .44f, 2.5f, 2.62f, 0xFFFFFF, K.TINT, 14) } else { box(0f, y, .8f, .8f, 0f, top, if (style0 == 0) tile else 0xC9CDD0, if (style0 == 0) wk else K.PANEL); box(0f, y, .84f, .84f, 2.5f, 2.62f, 0xFFFFFF, K.TINT) }; box(0f, y, .9f, .9f, 0f, .12f, dark) }
        for (y in benches(kind)) { box(0f, y, 1f, 2.1f, .4f, .46f, 0xB08A5E, K.WOOD); box(0f, y, .06f, 2.1f, .46f, .86f, 0xB08A5E, K.WOOD); for (e in floatArrayOf(-.8f, .8f)) box(0f, y + e, .8f, .06f, 0f, .4f, 0x6A7076) }
        // boards that hang over the platform, one for each way, and bins
        for (y in listOf(-r * .35f, r * .3f, r * .78f)) { for (e in floatArrayOf(-1f, 1f)) { box(e * 3f, y, 3.3f, .14f, 2.75f, 3.2f, 0x14181C, K.PANEL); for (d in floatArrayOf(-1.4f, 1.4f)) box(e * 3f + d, y, .03f, .03f, 3.2f, top, 0x6A7076); val row = if (e > 0) OUT else BACK; text(e * 3f - 1.62f, y - .075f, e * 3f + 1.62f, y - .075f, 2.77f, 3.18f, row); text(e * 3f + 1.62f, y + .075f, e * 3f - 1.62f, y + .075f, 2.77f, 3.18f, row) } }
        for (y in pillars(kind).filterIndexed { i, _ -> i % 3 == 1 }) { box(.7f, y, .34f, .5f, .1f, .95f, 0x7E858A, K.PANEL); box(.7f, y, .36f, .52f, .95f, 1f, dark) }
        // ---- the ends of the platform: a wall with the two tunnels' mouths beside it
        for (y in floatArrayOf(-r, r)) { val s = if (y > 0) 1f else -1f; fun across(x0: Float, x1: Float, z0: Float, z1: Float, c: Int, k: Float) { if (s > 0) wall(x1, y, x0, y, z0, z1, c, k, 0f, x1 - x0, 0f, z1 - z0) else wall(x0, y, x1, y, z0, z1, c, k, 0f, x1 - x0, 0f, z1 - z0) }
            if (y > 0) { across(-4.75f, 4.75f, 0f, top, tile, wk); box(0f, y - .04f, 1f, .06f, 0f, 2.1f, 0x8A9298, K.PANEL) } else for (e in floatArrayOf(-1f, 1f)) across(min(e * 2.75f, e * 4.75f), max(e * 2.75f, e * 4.75f), 0f, top, tile, wk)
            across(-8.7f, -4.6f, 3.45f, top, tile, wk); across(4.6f, 8.7f, 3.45f, top, tile, wk); for (e in floatArrayOf(-1f, 1f)) { box(e * 4.72f, y - s * .04f, .3f, .1f, low, 3.45f, 0x4A4E52, K.PLASTER); box(e * 8.5f, y - s * .04f, .4f, .1f, low, 3.45f, 0x4A4E52, K.PLASTER) } }
        // ---- the stairs: two that move, one that does not, in a shaft that opens into the hall
        val z = HALL; val sl = z / (f - h)
        for ((x, k) in listOf(-1.6f to K.STEPS, 1.6f to K.STEPS, 0f to K.SLAB)) { val w = if (k == K.SLAB) .68f else .5f; if (k == K.STEPS) { if (x < 0) quad(x + w, f, .02f, x - w, f, .02f, x - w, h, z + .02f, x + w, h, z + .02f, 0x6A6E72, k, 0f, 0f, 1f, 13f) else quad(x + w, f, .02f, x - w, f, .02f, x - w, h, z + .02f, x + w, h, z + .02f, 0x6A6E72, k, 0f, 13f, 1f, 0f) } else { val n = 38; for (i in 0 until n) { val y0 = f - (f - h) * i / n; val y1 = f - (f - h) * (i + 1) / n; val z1 = z * (i + 1) / n; quad(w, y0, z1 - z / n, -w, y0, z1 - z / n, -w, y0, z1, w, y0, z1, 0xA9A69E, K.PLASTER); quad(w, y0, z1, -w, y0, z1, -w, y1, z1, w, y1, z1, 0xC9C5BB, K.PLASTER) } } }
        for (x in floatArrayOf(-2.2f, -1f, 1f, 2.2f)) { quad(x + .08f, f + .4f, .95f, x - .08f, f + .4f, .95f, x - .08f, h - .1f, z + .95f, x + .08f, h - .1f, z + .95f, 0x17191C); quad(x + .06f, f + .4f, 0f, x + .06f, f + .4f, .9f, x + .06f, h - .05f, z + .9f, x + .06f, h - .05f, z, 0x9AA2A8, K.PANEL); quad(x + .06f, h - .05f, z, x + .06f, h - .05f, z + .9f, x + .06f, f + .4f, .9f, x + .06f, f + .4f, 0f, 0x9AA2A8, K.PANEL); quad(x - .06f, h - .05f, z, x - .06f, h - .05f, z + .9f, x - .06f, f + .4f, .9f, x - .06f, f + .4f, 0f, 0x9AA2A8, K.PANEL); quad(x - .06f, f + .4f, 0f, x - .06f, f + .4f, .9f, x - .06f, h - .05f, z + .9f, x - .06f, h - .05f, z, 0x9AA2A8, K.PANEL) }
        for (e in floatArrayOf(-1f, 1f)) { val x = e * 2.75f; if (e > 0) { wall(x, f, x, h - .02f, 0f, z + 3.4f, tile, wk, 0f, f - h, 0f, 9.7f); wall(x + .01f, -r, x + .01f, f, 0f, top, tile, wk, 0f, 5f, 0f, top) } else { wall(x, h - .02f, x, f, 0f, z + 3.4f, tile, wk, 0f, f - h, 0f, 9.7f); wall(x - .01f, f, x - .01f, -r, 0f, top, tile, wk, 0f, 5f, 0f, top) } }
        // seen from the side: the shaft's cheeks, the slope over the stairs with its lamps
        quad(-2.75f, f + .1f, 4.29f, 2.75f, f + .1f, 4.29f, 2.75f, h, z + 3.4f, -2.75f, h, z + 3.4f, 0xE6E6E2, K.PANEL); quad(2.75f, f + .1f, 4.29f, -2.75f, f + .1f, 4.29f, -2.75f, h, z + 3.4f, 2.75f, h, z + 3.4f, 0xE6E6E2, K.PANEL); for (x in floatArrayOf(-2f, 2f)) quad(x + .1f, f, 4.22f, x - .1f, f, 4.22f, x - .1f, h, z + 3.33f, x + .1f, h, z + 3.33f, 0xFFFFFF, K.GLOW)
        for (i in 0..4) { val y = f - 1.4f - i * 2.1f; val zz = (f - y) * sl; for (e in floatArrayOf(-1f, 1f)) poster(this, e * 2.73f, y, zz + 1.25f, 1.05f, 1.45f, -e, seed + i * 3 + (if (e > 0) 40 else 0)) }
        // ---- the hall: floor, walls, ceiling with round lamps
        flat(-9f, b, 9f, h, z, floor, K.TILES, 18f, h - b); wall(9f, h, 9f, b, z, z + 3.4f, tile, wk, 0f, h - b, 0f, 3.4f); wall(-9f, b, -9f, h, z, z + 3.4f, tile, wk, 0f, h - b, 0f, 3.4f); for (e in floatArrayOf(-1f, 1f)) wall(max(e * 2.75f, e * 9f), h, min(e * 2.75f, e * 9f), h, z, z + 3.4f, tile, wk, 0f, 6.2f, 0f, 3.4f).also { quad(max(e * 2.75f, e * 9f), h - .01f, z + 2.2f, min(e * 2.75f, e * 9f), h - .01f, z + 2.2f, min(e * 2.75f, e * 9f), h - .01f, z + 2.36f, max(e * 2.75f, e * 9f), h - .01f, z + 2.36f, 0xFFFFFF, K.TINT) }
        for (e in floatArrayOf(-1f, 1f)) wall(min(e * 2.4f, e * 9f), b, max(e * 2.4f, e * 9f), b, z, z + 3.4f, tile, wk, 0f, 6.6f, 0f, 3.4f); quad(-9f, h, z + 3.4f, 9f, h, z + 3.4f, 9f, b, z + 3.4f, -9f, b, z + 3.4f, 0xECECE8, K.PANEL, 0f, 0f, 18f, h - b); for (i in 0 until 5) for (x in floatArrayOf(-6f, 0f, 6f)) { val y = b + 3f + i * 5f; post(x, y, .62f, z + 3.28f, z + 3.39f, 0xFFFFFF, K.GLOW, 14) }
        // the gates
        for (i in 0..8) { val x = -4f + i; box(x, g, .2f, 1.2f, z, z + 1.02f, 0xB9C0C5, K.PANEL); box(x, g, .22f, 1.22f, z + 1.02f, z + 1.06f, dark); if (i < 8) { box(x + .28f, g + .1f, .34f, .02f, z + .35f, z + .95f, 0xD0402E, K.GLASS); box(x + .72f, g + .1f, .34f, .02f, z + .35f, z + .95f, 0xD0402E, K.GLASS) }; box(x, g - .56f, .12f, .06f, z + .78f, z + .92f, if (i % 2 == 0) 0x46D06A else 0x46A0F0, K.GLOW) }
        for (e in floatArrayOf(-1f, 1f)) { box(e * 6.5f, g, 5f, .05f, z + .1f, z + 1.15f, 0xA9C4CC, K.GLASS); box(e * 6.5f, g, 5f, .08f, z + 1.15f, z + 1.2f, 0x9AA2A8, K.PANEL) }
        box(-6.4f, g + 2.1f, 2f, 1.8f, z, z + 1f, 0xFFFFFF, K.TINT); box(-6.4f, g + 2.1f, 1.96f, 1.76f, z + 1f, z + 2.3f, 0x9FB8C0, K.GLASS); box(-6.4f, g + 2.1f, 2.1f, 1.9f, z + 2.3f, z + 2.42f, 0xF1F0EC, K.PANEL)
        // ticket machines, a plan of the line, the kiosk
        for (e in floatArrayOf(-1f, 1f)) for (i in 0 until 4) { val y = b + 5.6f + i * 1.25f; box(e * 8.6f, y, .7f, .95f, z, z + 1.9f, if (e > 0) 0xF2C230 else 0x3A6EA5, K.PANEL); box(e * 8.24f, y, .02f, .6f, z + 1.05f, z + 1.55f, 0x8FD0F0, K.GLOW); box(e * 8.24f, y, .03f, .5f, z + .55f, z + .75f, dark) }; text(8.98f, b + 10.2f, 8.98f, b + 5.4f, z + 2.15f, z + 2.75f, TICKETS); text(-8.98f, b + 5.4f, -8.98f, b + 10.2f, z + 2.15f, z + 2.75f, TICKETS)
        box(0f, h - 2.4f, 4.6f, .14f, z + 2.35f, z + 2.95f, 0x14181C, K.PANEL); text(-2.25f, h - 2.48f, 2.25f, h - 2.48f, z + 2.37f, z + 2.93f, LINE); text(2.25f, h - 2.32f, -2.25f, h - 2.32f, z + 2.37f, z + 2.93f, EXIT); for (i in 0 until 3) { val y = g - 4f - i * 3.4f; for (e in floatArrayOf(-1f, 1f)) if (i > 0 || e > 0) poster(this, e * 8.98f, if (y < b + 11f) h - 3.5f else y, z + 1f, 1.2f, 1.7f, -e, seed + 60 + i) }
        // ---- the way out: broad steps up into the daylight
        val n = 24; for (i in 0 until n) { val y0 = b - 7.4f * i / n; val y1 = b - 7.4f * (i + 1) / n; val z0 = z + 4f * i / n; val z1 = z + 4f * (i + 1) / n; quad(2.4f, y0, z0, -2.4f, y0, z0, -2.4f, y0, z1, 2.4f, y0, z1, 0xA9A69E, K.PLASTER); quad(2.4f, y0, z1, -2.4f, y0, z1, -2.4f, y1, z1, 2.4f, y1, z1, 0xC9C5BB, K.PLASTER) }
        wall(2.4f, b, 2.4f, b - 8f, z, z + 7.2f, tile, wk, 0f, 8f, 0f, 7f); wall(-2.4f, b - 8f, -2.4f, b, z, z + 7.2f, tile, wk, 0f, 8f, 0f, 7f); quad(2.4f, b, z + 3f, -2.4f, b, z + 3f, -2.4f, b - 8f, z + 7f, 2.4f, b - 8f, z + 7f, 0xE6E6E2, K.PANEL); quad(-2.4f, b, z + 3f, 2.4f, b, z + 3f, 2.4f, b - 8f, z + 7f, -2.4f, b - 8f, z + 7f, 0xE6E6E2, K.PANEL); wall(-2.4f, b - 7.9f, 2.4f, b - 7.9f, z + 3.9f, z + 7.1f, 0xF4FAFF, K.WINDOW); quad(-2.4f, b + .005f, z + 3f, 2.4f, b + .005f, z + 3f, 2.4f, b + .005f, z + 3.4f, -2.4f, b + .005f, z + 3.4f, tile, wk); box(0f, b + .06f, 4.6f, .1f, z + 2.42f, z + 2.98f, 0x14181C, K.PANEL); text(2.25f, b + .12f, -2.25f, b + .12f, z + 2.44f, z + 2.96f, EXIT); for (x in floatArrayOf(-2.3f, 0f, 2.3f)) limb(x, b, z + .95f, x, b - 7.4f, z + 4.95f, .03f, .03f, .03f, .03f, 6, 0xB9C0C5, 0f, false) }
    /** Something big to look at on the wall across the track: tiles in patterns, no maker's name. */
    private fun SMesh.picture(e: Float, y: Float, s: Int) { if (StreetShapes.mix(s, 9) % 5 < 4) { StreetMurals.put(this, e * 8.68f, y + e * 2.3f, 1.2f, 0f, -e, 4.6f, 1.45f, s, 0xD8DADC); return }; val a = intArrayOf(0x2F6B8A, 0xB5402A, 0xE0A63A, 0x3E7A5A, 0x6A4A7A, 0x1F3A5A); for (i in -4..4) for (j in 0 until 5) { val q = StreetShapes.mix(s + abs(i) * 3, j); if (q % 4 == 0) continue; box(e * 8.66f, y + i * .5f, .05f, .46f, 1.35f + j * .27f, 1.35f + j * .27f + .25f, a[(q / 5 + s) % 6], K.PANEL) } }
    private fun poster(m: SMesh, x: Float, y: Float, z: Float, w: Float, h: Float, e: Float, s: Int) { if (s % 2 == 0) { StreetMurals.put(m, x + e * .02f, y - e * w / 2, z, 0f, e, w, h, s, 0x9AA2A8); return }; val c = intArrayOf(0xE9E4D8, 0x1F3A5A, 0xF2C230, 0xB5402A, 0x2F7A6A, 0xF4F4F2)[s % 6]; val c2 = intArrayOf(0xB5402A, 0xF2C230, 0x1F3A5A, 0xF4F4F2, 0xF2C230, 0x2F6B8A)[s % 6]; m.box(x, y, .05f, w + .08f, z - .04f, z + h + .04f, 0x9AA2A8); m.box(x + e * .02f, y, .03f, w, z, z + h, c, K.PANEL); m.box(x + e * .035f, y + (s % 3 - 1) * .15f, .02f, w * .5f, z + h * .4f, z + h * .8f, c2, K.PANEL); for (i in 0 until 3) m.box(x + e * .035f, y, .02f, w * (.7f - i * .12f), z + h * (.28f - i * .09f), z + h * (.31f - i * .09f), if (s % 6 == 0 || s % 6 == 5) 0x33373C else 0xF4F4F2) }

    /** The bed of a track: slab, sleepers, two rails, the third one at the side. */
    private fun bed(m: SMesh, x: Float, y0: Float, y1: Float, low: Float) { m.flat(x - 2.1f, y0, x + 2.4f, y1, low - .2f, 0x55585A, K.PLASTER, 4.5f, y1 - y0); for (e in floatArrayOf(-.72f, .72f)) { m.box(x + e, (y0 + y1) / 2, .07f, y1 - y0, low - .12f, low, 0x9A9EA2, K.PANEL) }; var y = y0 + .4f; while (y < y1) { m.box(x, y, 2.3f, .26f, low - .2f, low - .12f, 0x7A7C7C, K.PLASTER); y += 1.2f } }
    const val TILE = 24f
    /** A stretch of the two tunnels, [TILE] metres long from 0 on. */
    fun tunnel(kind: Int): SMesh = SMesh(1 shl 12).apply { val low = -StreetHulls.form(kind).f; for (e in floatArrayOf(-1f, 1f)) { bed(this, e * TRACK, 0f, TILE, low); val a = e * TRACK - 1.98f; val b = e * TRACK + 1.98f; val up = 3.3f; val c = 0x74777A
        for (i in 0 until 8) { val y0 = i * 3f; val y1 = y0 + 3f - .06f; wall(b, y1, b, y0, low - .2f, 2.5f, c, K.PLASTER, 0f, 3f, 0f, 3.6f); wall(a, y0, a, y1, low - .2f, 2.5f, c, K.PLASTER, 0f, 3f, 0f, 3.6f); quad(b, y1, 2.5f, b, y0, 2.5f, b - .8f, y0, up, b - .8f, y1, up, c, K.PLASTER); quad(a, y0, 2.5f, a, y1, 2.5f, a + .8f, y1, up, a + .8f, y0, up, c, K.PLASTER); quad(a + .8f, y1, up, b - .8f, y1, up, b - .8f, y0, up, a + .8f, y0, up, c, K.PLASTER) }
        for (z in floatArrayOf(.9f, 1.15f, 1.4f)) { box(b - .05f, TILE / 2, .07f, TILE, z, z + .06f, 0x2A2C2E); box(a + .05f, TILE / 2, .07f, TILE, z, z + .06f, 0x2A2C2E) }; for (y in floatArrayOf(6f, 18f)) box(b - .08f, y, .1f, .9f, 2.2f, 2.32f, 0xFFF2D8, K.GLOW) } }
}

/** Someone drawn on the way: which figure, its colours, where, how it moves. */
internal class SFig { var who = 0; var top = 0; var low = 0; var x = 0f; var y = 0f; var z = 0f; var head = 0f; var phase = 0f; var pace = 0f; var pose = 0; var size = 1f }

/** The player under the ground: which line, at or between which stations, on the platform or in a train. Its y runs along the outward track, counted from [base]. */
internal class SHall(val way: SWay, stop: Int) {
    val kind = way.kind; val deck = StreetSub.deck(kind); val train = StreetHulls.train(kind); private val form = StreetHulls.form(kind); private val go = way.go; private val back = way.back
    /** For every stop on the way back, the same station's place on the way out. */
    private val turned = IntArray(back.stops.size) { j -> val i = go.names.indexOf(back.names[j]); if (i >= 0) i else (go.stops.size - 1 - j).coerceIn(0, go.stops.size - 1) }
    var stop = stop; private set; var base = go.stops[stop]; private set
    val name get() = go.names[stop]
    /** The player: along x, y, z of the station, or in the train [on]'s own measure. */
    val at = floatArrayOf(0f, StreetSub.back(kind) + 2f, StreetSub.HALL); var on: SRun? = null; val seat = floatArrayOf(-1f)
    /** Where the train is, counted from [base]; its nose looks to +y on the way out and to -y on the way back. */
    fun place(r: SRun): Float = (if (r.dir == 0) r.s else { val s = r.s; var j = 0; while (j < back.stops.size - 2 && s > back.stops[j + 1]) j++; val a = back.stops[j]; val b = back.stops[j + 1]; val t = (s - a) / (b - a).coerceAtLeast(1f); go.stops[turned[j]] + (go.stops[turned[j + 1]] - go.stops[turned[j]]) * t }) - base
    fun side(r: SRun) = if (r.dir == 0) 1f else -1f
    fun x(r: SRun, lx: Float) = side(r) * (StreetSub.TRACK + lx); fun y(r: SRun, ly: Float) = place(r) + side(r) * ly
    /** The stop's number on the way back. */
    val other: Int get() = turned.indexOf(stop).coerceAtLeast(0)
    /** The player's place in the hall's measure, wherever they are. */
    fun px() = on?.let { x(it, at[0]) } ?: at[0]
    fun py() = on?.let { y(it, at[1]) } ?: at[1]
    fun pz() = on?.let { at[2] - form.f } ?: at[2]
    private var was = 0
    /** Follows the train to the next station. True when the station is another one. */
    private fun follow(r: SRun): Boolean { val s = place(r) + base; val n = go.stops.indices.minByOrNull { abs(go.stops[it] - s) } ?: stop; if (n == stop) return false; stop = n; base = go.stops[n]; return true }

    /** One step of [dx], [dy] (metres, as the hall lies). Returns true when the station has changed. */
    fun step(dx: Float, dy: Float, dt: Float): Boolean { val r = on
        if (r != null) { if (r.dir != was) { at[0] = -at[0]; at[1] = -at[1]; was = r.dir }; val e = side(r); val lx = dx * e; val ly = dy * e; val moved = follow(r)
            if (seat[0] < 0) { train.step(at, lx, ly); if (r.door > .7f && at[0] < -train.hw + .42f && lx < -.0005f && doorway(at[1])) { val px = x(r, at[0]); val py = y(r, at[1]); on = null; at[0] = px - e * .75f; at[1] = py; at[2] = 0f; deck.settle(at) } }
            return moved }
        val c = StreetSub.carry(kind, at[0], at[1]); deck.step(at, dx, dy + c * dt)
        // through an open door
        if (at[2] < .5f && abs(at[0]) > StreetSub.EDGE - .5f && dx * at[0] > 0f) for (q in way.runs2) if (q.stop >= 0 && q.door > .7f && side(q) * at[0] > 0f && abs(place(q)) < 1f) { val ly = (at[1] - place(q)) * side(q); if (doorway(ly)) { on = q; was = q.dir; at[0] = -train.hw + .5f; at[1] = ly; at[2] = form.f; train.settle(at); seat[0] = -1f; break } }
        return false }
    private fun doorway(ly: Float): Boolean { val c = kotlin.math.floor((ly + train.half) / form.l); val o = ly + train.half - c * form.l - form.l / 2; for (i in 0 until form.doors) if (abs(o - StreetHulls.doorAt(form, i)) < StreetHulls.DOOR / 2) return true; return false }
    /** Gets in at once, for one who comes in the train from above. */
    fun aboard(r: SRun, lx: Float, ly: Float) { on = r; was = r.dir; at[0] = lx; at[1] = ly; at[2] = form.f; train.settle(at); follow(r) }

    /** Whether a place is open air to the eye: not in a wall, under the ceiling. */
    fun clear(x: Float, y: Float, z: Float): Boolean { val r = on; if (r != null) { val e = side(r); val lx = (x - e * StreetSub.TRACK) * e; val ly = (y - place(r)) * e; val lz = z + form.f; return abs(lx) < train.hw - .16f && abs(ly) < train.half - .4f && lz > form.f + .2f && lz < form.h - .32f }
        val f = StreetSub.foot(kind); val h = StreetSub.head(kind); val b = StreetSub.back(kind); if (y > f) return abs(x) < 8.5f && z in .15f..4.15f && y < deck.half - .2f && !(abs(x) < .55f && StreetSub.pillars(kind).any { abs(it - y) < .55f }) && !(abs(x) > StreetSub.EDGE && way.runs2.any { it.dir == (if (x > 0) 0 else 1) && abs(place(it) - y) < train.half + 2f })
        if (y > h) { val g = StreetSub.HALL * (f - y) / (f - h); return if (abs(x) < 2.6f) z > g + .2f && z < 4.2f + (StreetSub.HALL - .9f) * (f - y) / (f - h) else abs(x) > 2.9f && abs(x) < 8.5f && z in .15f..4.15f && y > -deck.half }
        if (y > b) return abs(x) < 8.85f && z > StreetSub.HALL + .15f && z < StreetSub.HALL + 3.25f; return abs(x) < 2.25f && y > b - 7.6f && z > StreetSub.HALL + 4f * (b - y) / 7.4f + .2f && z < StreetSub.HALL + 2.9f + 4f * (b - y) / 8f }

    /** The people of the station: some wait on the benches, some walk up and down, some come for the next train and get in. All of it from the clock. */
    fun people(clock: Double, put: (SFig) -> Unit) { val q = SFig(); val seed = StreetShapes.mix(stop * 31, way.name.hashCode() and 0xffff); val t = clock % 100000.0; val r = deck.half
        fun dress(i: Int) { val h = StreetShapes.mix(seed, i * 7 + 1); q.who = h % 8; q.top = StreetRooms.TOPS[h / 8 % StreetRooms.TOPS.size]; q.low = StreetRooms.LOWS[h / 97 % StreetRooms.LOWS.size]; q.size = .95f + h % 11 / 100f; q.z = 0f; q.pose = 0; q.pace = 0f; q.phase = (t * 1.2 + i * 1.7).toFloat() % 1000f }
        for (i in 0 until deck.seats.size / 4) { if (StreetShapes.mix(seed + i, 5) % 5 > 1) continue; dress(i + 200); q.x = deck.seats[i * 4]; q.y = deck.seats[i * 4 + 1]; q.head = deck.seats[i * 4 + 3]; q.pose = 1; put(q) }
        // up and down the platform, and through the hall above
        for (i in 0 until 7) { dress(i + 40); val up = i >= 4; val a = if (up) StreetSub.back(kind) + 1.5f else StreetSub.foot(kind) + 3f; val b = if (up) StreetSub.head(kind) - 10.4f else r - 3f; val l = (b - a) * (.5f + StreetShapes.rnd(seed, i + 3) * .5f); val v = 1.05f + StreetShapes.rnd(seed, i) * .35f; val u = ((t * v + i * 23) % (2.0 * l)).toFloat(); q.y = a + (if (u < l) u else 2 * l - u); q.x = (if (i % 2 == 0) -1f else 1f) * (if (up) 1.2f + i % 3 * 2.2f else 1.35f + i % 3 * .6f) + (if (u < l) .3f else -.3f); q.head = if (u < l) 0f else 180f; q.pace = v; q.phase = (u * 4.6f) % 1000f; if (up) q.z = StreetSub.HALL; put(q) }
        for (d in 0..1) { val e = if (d == 0) 1f else -1f; val st = if (d == 0) stop else other; val near = way.soonest(d, st, clock); val here = way.runs2.firstOrNull { it.dir == d && it.stop == st } ?: way.runs2.firstOrNull { it.stop >= 0 && abs(place(it)) < 1f && side(it) == e }; val open = here?.door ?: 0f
            for (i in 0 until 9) { dress(i + 90 + d * 30 + near.first.k * 5); val car = StreetShapes.mix(seed + i, d) % form.cars; val dr = StreetShapes.mix(seed + i * 3, d + 7) % form.doors; val y = (-train.half + form.l * (car + .5f) + StreetHulls.doorAt(form, dr)) * e; val wx = e * (3.1f + i % 3 * .45f); val wy = y + (i % 5 - 2) * .42f
                if (here != null) { // the doors are open: in they go, one after another; others come out and walk to the stairs
                    val gone = way.rest(here.stop, here.dir) - here.left - 2f - i % 3 * 1.1f; val g = (gone / 3.2f).coerceIn(0f, 1f); if (open > 0f || gone > 0) { if (g >= 1f) continue; q.x = wx + (e * 5.6f - wx) * g; q.y = wy + (y - wy) * min(1f, g * 2.2f); q.head = e * 90f; q.pace = if (g > 0f) 1.1f else 0f; q.phase = g * 14f; put(q); if (i < 5 && gone > 1f) { dress(i + 160 + here.k * 11); val o = gone - 1f; val x1 = e * 1.9f; val a = min(1f, o / 2.6f); q.x = e * 5.2f + (x1 - e * 5.2f) * a; q.y = y + .5f - max(0f, o - 2.6f) * 1.25f; if (q.y > StreetSub.foot(kind) + 1.5f) { q.head = if (a < 1f) -e * 90f else 180f; q.pace = 1.2f; q.phase = o * 5.5f % 1000f; put(q) } } } else { q.x = wx; q.y = wy; q.head = e * 90f; put(q) } }
                else { val come = near.second - 6f - i * 2.2f; val far = abs(wy - StreetSub.foot(kind)) / 1.35f; if (come > far) continue; q.x = wx; q.y = wy; q.head = e * 90f; if (come > 0f) { q.y = wy + (StreetSub.foot(kind) - wy) * (come / far); q.x = e * 1.9f + (wx - e * 1.9f) * (1f - come / far); q.head = 0f; q.pace = 1.3f; q.phase = (far - come) * 6f % 1000f }; put(q) } } } }
}
