package com.umutk.pulse.extras.maps

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** What grows in and between the houses of a campus: troughs of flowers, birches, a court open to the sky a storey below the street. */
internal object StreetGreen {
    private val mix = StreetShapes::mix
    private val LEAF = intArrayOf(0x3F6E34, 0x557F3C, 0x6A9446, 0x4A7A48); private val BLOOM = intArrayOf(0xD8344A, 0xF2B632, 0xF07FA2, 0xF6F1E6, 0x8A5AB8, 0xEE7A2E, 0xE8566A)
    /** A trough of dark wood [l] long, full of leaves and flowers; [z] lifts it, on a rail for one. */
    fun trough(k: SKit, l: Float, seed: Int, h: Float = .46f, deep: Float = .4f, c: Int = 0x5E4028, solid: Boolean = true) { k.box(0f, 0f, l, deep, 0f, h, c, K.WOOD); k.top(-l / 2 + .03f, l / 2 - .03f, -deep / 2 + .03f, deep / 2 - .03f, h + .004f, 0x2E2218, K.EARTH); if (solid) k.stop(0f, 0f, l, deep)
        val n = max(1, (l / .42f).toInt()); for (i in 0 until n) { val v = mix(seed, i); val a = -l / 2 + l * (i + .5f) / n; val t = .12f + v % 5 * .035f; k.ball(a, (v / 5 % 3 - 1) * .05f, h + t * .55f, .2f + v % 3 * .03f, LEAF[v / 7 % 4], K.PLASTER, t, 6, 3); for (g in 0..2) { val w = mix(v, g + 3); k.ball(a + (w % 9 - 4) * .035f, (w / 9 % 5 - 2) * .05f, h + t * 1.35f + w / 45 % 3 * .03f, .045f, BLOOM[(seed + v / 11 % 2 * 3) % 7], K.PLASTER, .035f, 4, 2) } } }
    /** A young birch, [h] tall: the street's own. */
    fun birch(k: SKit, a: Float, e: Float, h: Float, seed: Int) { val t = mix(seed, 5) % 628 / 100f; SKit(k.m, null, k.x(a, e), k.y(a, e), cos(t), sin(t), k.z).model(StreetTrees.all[StreetTrees.BIRCH * 2], 0f, 0f, 0f, 0xFFFFFF, h / StreetTrees.height(StreetTrees.BIRCH)); k.stop(a, e, .3f, .3f) }

    /**
     * A court a storey below the street: [o] its walls (x0, y0, x1, y1). Grass and birches, a path of slabs, boards of birch and windows on the house's upper storeys all round, the sky above. It is entered from the passage
     * at its eastern end, through the posts of steel.
     */
    fun court(m: SMesh, q: SWalls, o: FloatArray, high: Float, night: Float, seed: Int, seats: ArrayList<SSpot>) { val x0 = o[0]; val y0 = o[1]; val x1 = o[2]; val y1 = o[3]; val top = high * 2 + 1.6f; val k = SKit(m, q, 0f, 0f, 1f, 0f); val lean = m.lean; m.lean = false
        m.quad(x0, y0, .006f, x1, y0, .006f, x1, y1, .006f, x0, y1, .006f, 0x5E8038, K.GRASS, x0, y0, x1, y1)
        // the walls: boards of birch from the ground up, windows of the storeys above, a dark cap
        for ((i, w) in listOf(floatArrayOf(x0, y0, x1, y0), floatArrayOf(x1, y0, x1, y1), floatArrayOf(x1, y1, x0, y1), floatArrayOf(x0, y1, x0, y0)).withIndex()) { val l = hypot(w[2] - w[0], w[3] - w[1]); val s = SKit(m, null, w[2], w[3], (w[0] - w[2]) / l, (w[1] - w[3]) / l); val from = if (i == 1) high - .35f else 0f
            m.style = 62; m.wall(s.x(0f, -.08f), s.y(0f, -.08f), s.x(l, -.08f), s.y(l, -.08f), from, top, if (i % 2 == 0) 0xC99E66 else 0xBE925A, K.FLAT, 0f, l * .6f, from * .6f, top * .6f); m.style = 255; s.box(l / 2, -.1f, l, .16f, top - .1f, top + .1f, 0x2E2C2A, K.PANEL)
            for (f in (if (i == 1) 1 else 0)..1) { val z = f * (high + .35f); val n = max(1, (l / 2.9f).toInt()); for (g in 0 until n) { val a = l * (g + .5f) / n; val wide = if ((g + f + i) % 3 == 0) 1.9f else 1.2f; s.face(a - wide / 2, a + wide / 2, -.095f, z + .8f, z + 2.75f, if (night > .5f && mix(seed, g * 7 + f + i * 31) % 3 == 0) 0xFFD890 else 0x3E545E, if (night > .5f && mix(seed, g * 7 + f + i * 31) % 3 == 0) K.GLOW else K.GLASS); s.box(a, -.12f, wide + .06f, .1f, z + 2.75f, z + 2.97f, 0x97A01A, K.PANEL); for (e in floatArrayOf(-wide / 2, 0f, wide / 2)) s.box(a + e, -.11f, .05f, .07f, z + .8f, z + 2.75f, 0x26282A, K.PANEL) }; s.box(l / 2, -.09f, l, .05f, z - .03f, z + .03f, 0x6E5030, K.PANEL) } }
        m.quad(x0 - 9f, y1 + 9f, top + 9f, x1 + 9f, y1 + 9f, top + 9f, x1 + 9f, y0 - 9f, top + 9f, x0 - 9f, y0 - 9f, top + 9f, if (night > .5f) 0x141C2C else 0xA9CDE8, K.GLOW); for ((a, b, c, d) in listOf(floatArrayOf(x0 - 9f, y0 - 9f, x1 + 9f, y0 - 9f), floatArrayOf(x1 + 9f, y0 - 9f, x1 + 9f, y1 + 9f), floatArrayOf(x1 + 9f, y1 + 9f, x0 - 9f, y1 + 9f), floatArrayOf(x0 - 9f, y1 + 9f, x0 - 9f, y0 - 9f))) m.wall(c, d, a, b, top, top + 9f, if (night > .5f) 0x1A2436 else 0xC2DCEE, K.GLOW)
        // the front to the passage: posts, a beam, troughs between them but for the way through
        val mid = (y0 + y1) / 2; val n = max(2, ((y1 - y0) / 2f).toInt()); for (i in 0..n) k.solid(x1 - .1f, y0 + (y1 - y0) * i / n, .12f, .12f, 0f, high, 0x26282A, K.PANEL); k.box(x1 - .1f, mid, .16f, y1 - y0, high - .4f, high, 0x2E2C2A, K.PANEL); for (i in 0 until n) { val y = y0 + (y1 - y0) * (i + .5f) / n; if (kotlin.math.abs(y - mid) > 1.2f) trough(k.at(x1 - .35f, y, 1), (y1 - y0) / n - .3f, seed + i) }
        // the path, the trees, the beds, two benches
        var x = x1 - .9f; var i = 0; while (x > x0 + 4f) { m.flat(x - .42f, mid - .8f + i % 2 * .1f, x + .42f, mid + .8f - i % 3 * .1f, .014f, if (i % 2 == 0) 0xA39A86 else 0x938A78, K.SLAB); x -= .95f; i++ }
        val nx = max(2, ((x1 - x0) / 4.4f).toInt()); for (j in 0 until nx) for (g in floatArrayOf(-1f, 1f)) { val v = mix(seed, j * 5 + (if (g > 0) 2 else 0)); birch(k, x0 + 1.6f + (x1 - x0 - 4f) * j / (nx - 1) + (v % 9 - 4) * .1f, mid + g * ((y1 - y0) * .30f + v / 9 % 5 * .15f), 4.6f + v % 6 * .35f, v) }
        for (j in 0 until nx) { val a = x0 + 2.6f + (x1 - x0 - 6f) * j / nx; trough(k.at(a, y0 + .45f), 2.4f, seed + j * 3 + 40, .3f, .5f, 0x6E6A60); trough(k.at(a + 1f, y1 - .45f), 2.4f, seed + j * 3 + 41, .3f, .5f, 0x6E6A60) }
        for ((bx, by, t) in listOf(Triple(x0 + (x1 - x0) * .42f, mid + 1.55f, 0), Triple(x0 + (x1 - x0) * .62f, mid - 1.55f, 2), Triple(x0 + 2.2f, mid, 3))) { val b = k.at(bx, by, t); for (e in -1..1) b.box(0f, e * .14f, 1.8f, .11f, .42f, .46f, 0x9A6A3E, K.WOOD); b.box(0f, .24f, 1.8f, .04f, .56f, .82f, 0x9A6A3E, K.WOOD); for (a in floatArrayOf(-.75f, .75f)) b.box(a, .04f, .06f, .44f, 0f, .42f, 0x2E3134, K.PANEL); b.stop(0f, .1f, 1.8f, .4f); val h = Math.toDegrees(kotlin.math.atan2(-b.ix, -b.iy).toDouble()).toFloat(); for (a in floatArrayOf(-.45f, .45f)) seats += SSpot(b.x(a, -.02f), b.y(a, -.02f), h, 1) }
        m.lean = lean }
}
