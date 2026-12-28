package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * A lecture theatre whose floor climbs in steps from the board to the back: one comes in beside the board. Where the plan gives it two storeys ("amfi") it is a hall of cream walls and pilasters with two rows of
 * windows high up, panels of birch behind the last row and rafts of lamps under the ceiling; within a single storey ("amphi") the steps are lower. The player, the seats and whoever sits in them stand on the steps.
 */
internal object StreetAmfi {
    private const val CREAM = 0xE2D0AA; private const val BIRCH = 0xD6B27E; private const val TUBE = 0x3E4246; private const val INK = 0x1F2124; private const val PITCH = 1f; private const val FRONT = 4f
    private val mix = StreetShapes::mix

    /** [k0] is the room's own kit at its door's wall, [la] wide and [de] deep; [door] is the door's middle, [top] the ceiling. */
    fun room(o: StreetStudy, k0: SKit, la: Float, de: Float, n: Int, door: Float, top: Float, tall: Boolean, free: Boolean, line: Int, rises: ArrayList<SRise>) {
        val m = k0.m; val k = SKit(m, k0.q, k0.x(la / 2, 0f), k0.y(la / 2, 0f), -k0.ux, -k0.uy); val hw = la / 2 - .07f; val len = de - .07f; val lean = m.lean; m.lean = false
        val rows = max(2, ((len - FRONT - 1.35f) / PITCH).toInt() + 1); val rise = if (tall) .21f else min(.1f, .62f / rows); val back = (rows - 1) * rise; val dr = la / 2 - door
        // ---- the shell: cream over a dark skirting, birch at the back, the way in beside the board
        fun wall(s: SKit, a0: Float, a1: Float, z0: Float, z1: Float, c: Int, birch: Boolean = false) { if (a1 - a0 < .03f || z1 - z0 < .03f) return; m.style = if (birch) 62 else 255; if (birch) m.wall(s.x(a0, -.015f), s.y(a0, -.015f), s.x(a1, -.015f), s.y(a1, -.015f), z0, z1, c, K.FLAT, 0f, (a1 - a0) * .6f, z0 * .6f, z1 * .6f) else s.face(a0, a1, -.015f, z0, z1, c, K.PLASTER); m.style = 255 }
        val f = k.at(0f, -.05f); wall(f, -hw, dr - .6f, 0f, top, CREAM); wall(f, dr + .6f, hw, 0f, top, CREAM); wall(f, dr - .6f, dr + .6f, 2.2f, top, CREAM)
        val l = k.at(-hw, 0f, 1); val r = k.at(hw, 0f, 3); val b = k.at(0f, -len, 2); wall(l, -len, 0f, 0f, top, CREAM); wall(r, 0f, len, 0f, top, CREAM); wall(b, -hw, hw, 0f, top, BIRCH, true)
        for (i in 1 until (hw * 2 / 1.25f).toInt()) b.box(-hw + i * 1.25f, -.022f, .02f, .012f, back, top, 0x8A6236, K.PANEL); for (z in floatArrayOf(back + 1.3f, back + 2.6f)) if (z < top - .3f) b.box(0f, -.022f, hw * 2, .012f, z - .01f, z + .01f, 0x8A6236, K.PANEL)
        val bays = max(2, (len / 3.4f).toInt()); for (i in 0..bays) { val e = .3f + (len - .6f) * i / bays; l.box(-e, -.1f, .42f, .2f, 0f, top, 0xD2BE94, K.PLASTER); r.box(e, -.1f, .42f, .2f, 0f, top, 0xD2BE94, K.PLASTER) }
        // windows in two rows, on the side where nothing else of the house is in the way
        if (tall || free) for (i in 0 until bays) { val e0 = .3f + (len - .6f) * i / bays + .42f; val e1 = .3f + (len - .6f) * (i + 1) / bays - .42f; for ((z0, z1) in if (tall) listOf(top - 3.5f to top - 2.2f, top - 1.9f to top - .55f) else listOf(high(back, top) to top - .35f)) { r.face(e0, e1, -.03f, z0, z1, 0xFFFFFF, K.WINDOW); for (g in 0..2) r.box(e0 + (e1 - e0) * g / 2, -.05f, .06f, .07f, z0, z1, 0xF4F1E8, K.PANEL); for (z in floatArrayOf(z0, z1)) r.box((e0 + e1) / 2, -.06f, e1 - e0 + .08f, .1f, z - .03f, z + .03f, 0xF4F1E8, K.PANEL) } }
        // the upper door, a green sign over it
        run { val a = hw - 1.3f; b.box(a, -.03f, 1.16f, .05f, back, back + 2.16f, 0xC49A62, K.WOOD); m.style = 62; b.box(a, -.06f, 1f, .03f, back + .02f, back + 2.08f, 0x6E4628, K.FLAT); m.style = 255; b.box(a - .38f, -.09f, .12f, .03f, back + 1f, back + 1.03f, 0xC9CED0, K.PANEL); b.box(a, -.05f, .5f, .04f, back + 2.24f, back + 2.42f, 0x1E8A4A, K.GLOW) }
        // ---- the ceiling: dark, before it rafts of square panels, every other row with lamps in a grid
        m.quad(k.x(-hw, 0f), k.y(-hw, 0f), top, k.x(hw, 0f), k.y(hw, 0f), top, k.x(hw, -len), k.y(hw, -len), top, k.x(-hw, -len), k.y(-hw, -len), top, 0x4A4138, K.PLASTER)
        val drop = if (tall) .42f else .06f; val nx = max(2, (hw * 2 / 1.9f).toInt()); val ny = max(2, (len / 1.9f).toInt()); for (i in 0 until nx) for (j in 0 until ny) { val a = -hw + hw * 2 * (i + .5f) / nx; val e = -len * (j + .5f) / ny; val lamp = (i + j) % 2 == 0; k.box(a, e, 1.34f, 1.34f, top - drop - .05f, top - drop, if (lamp) 0xD8D2C2 else 0xB9AF9B, K.PANEL); if (lamp) { k.box(a, e, .96f, .96f, top - drop - .06f, top - drop - .045f, 0xFFF2D6, K.GLOW); for (g in -1..1) { k.box(a + g * .24f, e, .025f, .98f, top - drop - .085f, top - drop - .055f, 0xE6E2D8, K.PANEL); k.box(a, e + g * .24f, .98f, .025f, top - drop - .085f, top - drop - .055f, 0xE6E2D8, K.PANEL) } } }
        // ---- the floor and its steps
        k.top(-hw, hw, -FRONT - PITCH + .24f, 0f, .004f, 0x6E4F38, K.WOOD); val mid = 1.5f; val edge = 1f; val wide = (hw * 2 - mid - edge * 2) / 2
        for (j in 1 until rows) { val e = -FRONT - j * PITCH + .24f; val z = j * rise; k.at(0f, e, 2).face(-hw, hw, 0f, z - rise, z, 0x574A40, K.PLASTER); k.top(-hw, hw, if (j == rows - 1) -len else e - PITCH, e, z, 0x6A5444, K.CLOTH); k.box(0f, e - .02f, hw * 2, .05f, z - .012f, z + .006f, 0xB98E58, K.WOOD)
            for ((a, w) in listOf(0f to mid, -hw + edge / 2 to edge, hw - edge / 2 to edge)) { k.box(a, e + PITCH / 4, w - .04f, PITCH / 2, z - rise, z - rise / 2, 0x7A604C, K.CLOTH); k.box(a, e + PITCH / 2 - .02f, w - .04f, .04f, z - rise / 2 - .01f, z - rise / 2 + .006f, 0xB98E58, K.WOOD) } }
        fun strip(a0: Float, a1: Float, first: Float, pitch: Float, up: Float, many: Int) { val xs = floatArrayOf(k.x(a0, 0f), k.x(a1, -len)); val ys = floatArrayOf(k.y(a0, 0f), k.y(a1, -len)); rises += SRise(min(xs[0], xs[1]), min(ys[0], ys[1]), max(xs[0], xs[1]), max(ys[0], ys[1]), k.ox, k.oy, -k.ix, -k.iy, first, pitch, up, many) }
        val at0 = FRONT + PITCH - .24f; for ((a0, a1) in listOf(-hw to -hw + edge, -mid / 2 to mid / 2, hw - edge to hw)) strip(a0, a1, at0 - PITCH / 2, PITCH / 2, rise / 2, (rows - 1) * 2); strip(-hw + edge, -mid / 2, at0, PITCH, rise, rows - 1); strip(mid / 2, hw - edge, at0, PITCH, rise, rows - 1)
        // ---- the board, the desk, whoever teaches
        o.flip = true; o.teach(k, n, hw - 1.6f, hw, len, true); o.flip = false; k.box(-hw + .5f, -.45f, .34f, .3f, 1.9f, 2.7f, INK, K.PANEL); k.box(hw - .5f, -.45f, .34f, .3f, 2.4f, 3.1f.coerceAtMost(top - .3f), INK, K.PANEL)
        // one projector on its white pole, the other under the ceiling
        run { val a = mid / 2 + .35f; val e = -FRONT + .75f; k.rod(a, e, 0f, .2f, .03f, .2f, 0xF4F4F1, K.PANEL, 12); k.rod(a, e, .03f, .03f, 1.12f, .03f, 0xF4F4F1, K.PANEL, 8); k.box(a, e, .34f, .28f, 1.12f, 1.24f, 0xF6F6F3, K.PANEL); k.disc(a + .08f, e + .142f, 1.18f, .04f, INK, K.PANEL); k.stop(a, e, .4f, .4f); val z = min(top - .9f, 4.6f).coerceAtLeast(top - 2.2f); k.bar(0f, -FRONT - 2.2f, z + .15f, 0f, -FRONT - 2.2f, top - .05f, .03f, 0xF4F4F1, K.PANEL, 8); k.box(0f, -FRONT - 2.2f, .42f, .36f, z, z + .16f, 0xF6F6F3, K.PANEL) }
        // ---- the rows: long white tops on frames of dark tube, seats of black mesh; the first closed with perforated sheet
        val seats = max(3, (wide / .6f).toInt()); for (j in 0 until rows) for (g in floatArrayOf(-1f, 1f)) { val s = k.at(g * (mid / 2 + wide / 2), -FRONT - j * PITCH, 0, j * rise); s.box(0f, 0f, wide, .38f, .71f, .745f, 0xEFECE4, K.PANEL); s.box(0f, .12f, wide - .1f, .03f, .62f, .66f, TUBE, K.PANEL); s.stop(0f, 0f, wide, .36f)
            val legs = max(2, (wide / 1.8f).toInt() + 1); for (i in 0 until legs) { val a = -wide / 2 + .08f + (wide - .16f) * i / (legs - 1); s.box(a, .1f, .04f, .04f, .03f, .71f, TUBE, K.PANEL); s.box(a, -.12f, .045f, .5f, 0f, .035f, TUBE, K.PANEL) }
            if (j == 0) { s.box(0f, .17f, wide, .02f, .08f, .69f, 0x8C9297, K.PANEL); val p = s.at(0f, .185f, 2); var a = -wide / 2 + .1f; while (a < wide / 2 - .06f) { for (z in 0..4) p.face(a - .022f, a + .022f, 0f, .16f + z * .11f, .2f + z * .11f, 0x33373B, K.PANEL); a += .13f } }
            s.box(0f, -.74f, wide - .06f, .04f, .3f, .35f, TUBE, K.PANEL)
            for (i in 0 until seats) { val a = -wide / 2 + (i + .5f) * wide / seats; val v = mix(o.s + n * 31, j * 60 + i + (if (g > 0) 30 else 0)); s.box(a, -.53f, .43f, .4f, .42f, .455f, 0x26282C, K.CLOTH); s.box(a, -.74f, .43f, .03f, .5f, .92f, 0x2C2F33, K.CLOTH); if (i % 2 == 0) s.box(a, -.72f, .04f, .04f, 0f, .42f, TUBE, K.PANEL); o.place(s, a, -.5f, true, n * 500 + j * 60 + i + (if (g > 0) 30 else 0), 36, false)
                when (v % 9) { 0 -> { s.rod(a + .17f, .06f, .745f, .032f, .93f, .032f, intArrayOf(0xA9D4E6, 0x3E8AC0, 0xD8E8EE)[v / 9 % 3], K.GLASS, 7); s.rod(a + .17f, .06f, .93f, .016f, .955f, .016f, 0x2F6EA5, K.PANEL, 6) }; 1 -> { val c = intArrayOf(0x2A3A5A, 0x8E3A44, 0x3A3E46, 0x5A7A6A, 0xC98A3A)[v / 9 % 5]; s.box(a, .02f, .34f, .2f, .745f, 1.06f, c, K.CLOTH); s.box(a, -.09f, .24f, .03f, .78f, .93f, StreetWorld.shade(c, .8f), K.CLOTH) }; 2, 3 -> s.box(a, -.03f, .21f, .28f, .745f, .755f + v / 9 % 3 * .01f, intArrayOf(0xFDFCF6, 0xF2C84A, 0x8CC4E0, 0xE88A7A)[v / 27 % 4], K.PLASTER); 4 -> { s.box(a, -.02f, .3f, .2f, .745f, .757f, 0x3A3E44, K.PANEL); s.face(a - .14f, a + .14f, .08f, .76f, .95f, 0x9CC4E6, K.GLOW) }; 5 -> s.box(a + .1f, -.42f, .28f, .18f, 0f, .4f, intArrayOf(0x3A3E46, 0x7A3A2A, 0x2F5A4A)[v / 9 % 3], K.CLOTH) } } }
        m.lean = lean }
    private fun high(back: Float, top: Float) = min(top - 1.1f, back + 1.2f)
}
