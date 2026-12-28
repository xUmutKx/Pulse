package com.umutk.pulse.extras.maps

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A hospital from within: the hall with its desk and waiting rows, then along the corridors consulting rooms, wards, theatres, scanners, laboratories and the nursery, another set on every floor. */
internal object StreetHospital {
    private const val STEEL = 0xC4CCD0; private const val WHITE = 0xF4F7F8; private const val GREEN = 0x3E8C7E; private const val BLUE = 0x5AA6C8; private const val DARK = 0x2B2E32
    private val mix = StreetShapes::mix
    /** What lies left and right of the corridor, floor by floor. */
    private val FLOORS = listOf(listOf("exam", "exam", "bandage", "eye", "exam", "tooth"), listOf("ward", "ward", "nurse", "ward", "single", "ward"), listOf("theatre", "theatre", "scrub", "care", "care", "store"), listOf("tube", "xray", "lab", "lab", "xray", "exam"), listOf("babies", "single", "ward", "nurse", "single", "babies"), listOf("gym", "ward", "single", "lab", "nurse", "store"))

    fun make(door: SDoor, floor: Int, night: Float, luck: Int): SRoom {
        val b = door.b; val s = mix(b.seed, floor * 31 + 7); fun r(n: Int, of: Int): Int { return mix(s, n) % of }; val side = sqrt(b.area.coerceAtLeast(60f)); val w = (side * .75f).coerceIn(12.5f, 17f); val d = (side * 1.1f).coerceIn(17f, 29f); val floors = max(2, b.levels); val high = 3f
        val wallC = intArrayOf(0xEEF4F4, 0xE4EFEA, 0xF3EEE2, 0xE6ECF4, 0xF6E9EA, 0xE8F0E0)[floor % 6]; val line = intArrayOf(BLUE, GREEN, 0xD98A3C, 0x7A6AB8, 0xD87A94, 0x5E9A48)[floor % 6]
        val sh = SShell(w, d, high, Triple(wallC, K.PLASTER, 255), 0xD5DFE1 to K.TILES, floor, floors, 0xB9C6CA); val m = sh.m; val q = sh.q; val who = ArrayList<SActor>(); val c0 = w / 2 - 1.35f; val c1 = w / 2 + 1.35f; val start = if (floor == 0) min(9f, d * .36f) else 2.7f; val n = max(2, ((d - start) / 4.7f).toInt()); val len = (d - start) / n
        val left = ArrayList<FloatArray>(); val right = ArrayList<FloatArray>(); for (i in 0 until n) { val y = start + len * (i + .5f); left += floatArrayOf(y - 1.1f, y + 1.1f, 1.72f, 2.65f); right += floatArrayOf(y - 1.1f, y + 1.1f, 1.72f, 2.65f) }; if (floor == 0) { left += floatArrayOf(2f, 6f.coerceAtMost(start - 1f), .5f, 2.5f); right += floatArrayOf(2.6f, 6f.coerceAtMost(start - 1f), .5f, 2.5f) }
        sh.holed(true, 0f, w, 1f, if (floor == 0) listOf(floatArrayOf(.5f, w / 2 - 1f, .4f, 2.5f)) else listOf(floatArrayOf(w * .2f, w * .2f + 2f, .9f, 2.3f)), -1); sh.holed(false, 0f, d, 1f, left); sh.holed(false, w, d, -1f, right); sh.holed(true, d, w, -1f, listOf(floatArrayOf(w / 2 - .8f, w / 2 + .8f, .9f, 2.3f))); sh.ring(); sh.ways(floor == 0)
        val o = StreetWard(m, q, sh.stands, who, s, line, high); with(o) {
        // the rooms on both sides of the corridor; plates beside their doors, a rail along the walls, lines on the floor that lead the way
        val set = FLOORS[floor % FLOORS.size]; for (i in 0 until n) { val y0 = start + len * i; val y1 = y0 + len; sh.part(c0, y0, c0, y1, y0 + .95f, 2.15f, 1.15f); sh.part(c1, y0, c1, y1, y1 - .95f, 2.15f, 1.15f); if (i > 0 || floor == 0) { sh.part(0f, y0, c0, y0, -9f); sh.part(c1, y0, w, y0, -9f) }
            room(set[(i * 2) % set.size], SKit(m, q, c0, y0, 0f, 1f), len, c0, mix(s, i)); room(set[(i * 2 + 1) % set.size], SKit(m, q, c1, y1, 0f, -1f), len, w - c1, mix(s, i + 50))
            for ((x, g, y) in listOf(Triple(c0 + .07f, 1f, y0 + 1.75f), Triple(c1 - .07f, -1f, y1 - 1.75f))) { m.box(x, y, .02f, .34f, 1.5f, 1.68f, line, K.PANEL); m.box(x + g * .012f, y, .01f, .2f, 1.56f, 1.6f, 0xFFFFFF); m.box(x + g * .04f, (y0 + y1) / 2 + g * .55f, .05f, len - 2.3f, .86f, .98f, 0xC9B089, K.WOOD) } }
        if (floor > 0) { sh.part(0f, start, c0, start, -9f); sh.part(c1, start, w, start, -9f) }
        for ((i, c) in intArrayOf(line, 0xD8483E, 0xE8B23A).withIndex()) { val x = w / 2 - .16f + i * .16f; m.quad(x - .04f, 1.4f, .012f, x + .04f, 1.4f, .012f, x + .04f, d - 1f, .012f, x - .04f, d - 1f, .012f, c, K.PLASTER) }
        var y = start + 1.4f; while (y < d - .6f) { m.box(w / 2, y, .3f, 1.2f, high - .05f, high - .02f, 0xFFFFFF, K.GLOW); y += 2.9f }
        // a stretcher and a wheelchair left in the corridor
        val hallK = SKit(m, q, c1 - .1f, start + len * 1.1f, 0f, 1f); hallK.box(.9f + len * .3f, .32f, 1.9f, .56f, .7f, .8f, 0xF2F6F6); hallK.box(.9f + len * .3f, .32f, 1.96f, .6f, .62f, .7f, STEEL, K.PANEL); for (a in floatArrayOf(-.8f, .8f)) for (e in floatArrayOf(-.22f, .22f)) { hallK.rod(.9f + len * .3f + a, .32f + e, .08f, .018f, .62f, .018f, STEEL, K.PANEL, 6); hallK.ball(.9f + len * .3f + a, .32f + e, .07f, .06f, DARK) }; hallK.stop(.9f + len * .3f, .32f, 1.96f, .6f)
        one(null, w / 2 - .5f, start + 1f, 0f, 0, 0, SSpot(w / 2 - .5f, d - 1.4f, 180f), SSpot(w / 2 - .4f, start + len, 90f, 3)); one(null, w / 2 + .4f, d - 2f, 180f, 2, 0, SSpot(w / 2 + .3f, start + .6f, 0f)); one(null, w / 2 + .1f, start + len, 200f, 3, 0, SSpot(w / 2 + .2f, d - 1.8f, 0f))
        if (floor == 0) { // the hall: the desk with its sign, rows of seats, tickets, a machine with drinks
            val k = SKit(m, q, 0f, start - .1f, 1f, 0f); val a = c0 * .5f; k.solid(a, -1.5f, c0 - .9f, .55f, 0f, 1.06f, WHITE, K.PANEL); k.box(a, -1.5f, c0 - .8f, .68f, 1.06f, 1.11f, 0xD8C8A8, K.WOOD); k.face(a - (c0 - .9f) / 2, a + (c0 - .9f) / 2, -1.79f, .3f, .42f, line, K.PLASTER); mark(k, a, -1.5f, c0 - .8f, .68f); for (g in floatArrayOf(-.28f, .28f)) { val o = a + g * c0; k.box(o, -1.45f, .42f, .04f, 1.2f, 1.48f, DARK); k.box(o, -1.45f, .06f, .06f, 1.1f, 1.22f, DARK); one(k, o, -.75f, 180f, 2, 3) }
            k.box(a, -.06f, c0 - .5f, .06f, 1.75f, 2.5f, line, K.PLASTER); k.box(a, -.11f, .16f, .03f, 1.85f, 2.4f, 0xFFFFFF, K.GLOW); k.box(a, -.11f, .55f, .03f, 2.04f, 2.21f, 0xFFFFFF, K.GLOW)
            val x0 = c1 + .5f; val cw = ((w - x0 - .4f) / .56f).toInt().coerceIn(2, 7); for (row in 0..1) { val e = 3.6f + row * 1.7f; if (e > start - 1.2f) continue; val rk = SKit(m, q, 0f, e, 1f, 0f); for (i in 0 until cw) { val sx = x0 + .3f + i * .56f; seat(rk, sx, 0f, if (i % 3 == 0) line else 0x4A7F98, if (row == 0) -1f else 1f); if (mix(s, row * 9 + i) % 5 < 2) one(null, sx, e, if (row == 0) 0f else 180f, 9, 1) }; q.box(x0 + cw * .28f, e, cw * .56f, .5f); sh.stands += floatArrayOf(x0, x0 + cw * .56f, e - .3f, e + .3f) }
            val v = SKit(m, q, c1, start - .1f, 1f, 0f); v.solid(.7f, -.4f, .9f, .72f, 0f, 1.95f, 0xC8322E, K.PANEL); v.face(.3f, .88f, -.77f, .6f, 1.8f, 0x20282E, K.GLOW); for (i in 0..3) for (j in 0..3) v.rod(.39f + j * .13f, -.79f, .66f + i * .28f, .045f, .84f + i * .28f, .045f, intArrayOf(0xE8443A, 0x4AA0D8, 0xF2C84A, 0x58B070)[(i + j) % 4], K.GLOW, 7); v.box(1.02f, -.77f, .14f, .02f, 1.2f, 1.5f, 0xD8E2E6); mark(v, .7f, -.4f, .9f, .72f)
            StreetGoods.put(v, StreetGoods.of("bigplant"), 1.7f, -.5f, 0f, 3, 1.2f); v.stop(1.7f, -.5f, .5f, .5f); val wk = v.at(2.7f, -.8f); wk.box(0f, 0f, .46f, .44f, .46f, .5f, DARK); wk.box(0f, .23f, .46f, .04f, .5f, .95f, DARK); for (g in floatArrayOf(-.28f, .28f)) { val t = wk.at(g, .05f, 1); t.ring(0f, 0f, .3f, .28f, .018f, DARK, true, 18); t.ring(0f, 0f, .3f, .24f, .008f, STEEL, true, 18, K.PANEL); wk.ball(g * .85f, -.35f, .08f, .07f, DARK) }; wk.stop(0f, 0f, .6f, .7f); one(null, w / 2 - .3f, 2.6f, 0f, 9, 0, SSpot(c0 * .5f, start - 2.6f, 0f, 3), SSpot(w / 2 + .3f, start + 1f, 0f)) }
        }
        sh.close(); return SRoom(m, q, who, w, d, floor, floors, 0, sh.panes.toFloatArray(), sh.lx, high)
    }
}
