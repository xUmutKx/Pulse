package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The signs of the roads as the Vienna convention has them (Turkey's too), and a place where the road is dug up, with its fences, cones and lamps. */
internal class StreetSigns(private val m: SMesh, private val w: SWalls, private val x: Float, private val y: Float, private val ux: Float, private val uy: Float) {
    /** A point on the face: [a] to the right of who reads it, [z] up, [o] towards them. */
    private fun px(a: Float, o: Float) = x + uy * a - ux * o
    private fun py(a: Float, o: Float) = y - ux * a - uy * o
    private var o = .05f
    private fun four(a0: Float, z0: Float, a1: Float, z1: Float, a2: Float, z2: Float, a3: Float, z3: Float, c: Int, k: Float = K.PANEL) = m.quad(px(a0, o), py(a0, o), z0, px(a1, o), py(a1, o), z1, px(a2, o), py(a2, o), z2, px(a3, o), py(a3, o), z3, c, k)
    private fun rect(a: Float, z: Float, sa: Float, sz: Float, c: Int) = four(a - sa / 2, z - sz / 2, a + sa / 2, z - sz / 2, a + sa / 2, z + sz / 2, a - sa / 2, z + sz / 2, c)
    private fun shape(n: Int, turn: Float, z: Float, r: Float, c: Int) { for (i in 0 until n) { val p = turn + i * 2 * PI.toFloat() / n; val q = p + 2 * PI.toFloat() / n; four(0f, z, cos(p) * r, z + sin(p) * r, cos(q) * r, z + sin(q) * r, 0f, z, c) } }
    private fun line(a0: Float, z0: Float, a1: Float, z1: Float, t: Float, c: Int) { val l = hypot(a1 - a0, z1 - z0).coerceAtLeast(.001f); val na = -(z1 - z0) / l * t / 2; val nz = (a1 - a0) / l * t / 2; four(a0 - na, z0 - nz, a1 - na, z1 - nz, a1 + na, z1 + nz, a0 + na, z0 + nz, c) }
    private fun arrow(a0: Float, z0: Float, a1: Float, z1: Float, t: Float, c: Int) { val l = hypot(a1 - a0, z1 - z0); val da = (a1 - a0) / l; val dz = (z1 - z0) / l; val h = t * 2.4f; line(a0, z0, a1 - da * h * .8f, z1 - dz * h * .8f, t, c); four(a1, z1, a1 - da * h - dz * h * .8f, z1 - dz * h + da * h * .8f, a1 - da * h * .8f, z1 - dz * h * .8f, a1 - da * h + dz * h * .8f, z1 - dz * h - da * h * .8f, c) }
    /** One figure or letter of seven strokes, [h] high. */
    private fun sign(ch: Char, a: Float, z: Float, h: Float, c: Int) { val t = h * .17f; val b = h * .27f; val q = h / 2 - t / 2; val on = when (ch) { '0', 'O' -> "abcdef"; '1' -> "bc"; '2' -> "abged"; '3' -> "abgcd"; '5', 'S' -> "afgcd"; '7' -> "abc"; 'P' -> "abfge"; 'T' -> "au"; else -> "" }
        for (e in on) when (e) { 'a' -> rect(a, z + q, b * 2 + t, t, c); 'd' -> rect(a, z - q, b * 2 + t, t, c); 'g' -> rect(a, z, b * 2 + t, t, c); 'b' -> rect(a + b, z + q / 2, t, q + t, c); 'c' -> rect(a + b, z - q / 2, t, q + t, c); 'f' -> rect(a - b, z + q / 2, t, q + t, c); 'e' -> rect(a - b, z - q / 2, t, q + t, c); 'u' -> rect(a, z, t, h, c) } }
    private fun word(s: String, z: Float, h: Float, c: Int) { val d = h * .82f; for ((i, e) in s.withIndex()) sign(e, (i - (s.length - 1) / 2f) * d, z, h, c) }
    private fun man(a: Float, z: Float, s: Float, c: Int, digs: Boolean = false) { shapeAt(a + (if (digs) .05f * s else 0f), z + .20f * s, .045f * s, c); line(a, z + .15f * s, a - .02f * s, z - .02f * s, .075f * s, c); line(a - .02f * s, z, a + .09f * s, z - .19f * s, .045f * s, c); line(a - .02f * s, z, a - .09f * s, z - .19f * s, .045f * s, c); line(a, z + .12f * s, a + .12f * s, z + .03f * s, .035f * s, c)
        if (digs) { line(a + .16f * s, z + .10f * s, a + .10f * s, z - .14f * s, .022f * s, c); four(a + .10f * s, z - .20f * s, a + .28f * s, z - .20f * s, a + .20f * s, z - .10f * s, a + .16f * s, z - .10f * s, c) } else line(a, z + .12f * s, a - .10f * s, z + .02f * s, .035f * s, c) }
    private fun shapeAt(a: Float, z: Float, r: Float, c: Int) { for (i in 0 until 12) { val p = i * PI.toFloat() / 6; val q = p + PI.toFloat() / 6; four(a, z, a + cos(p) * r, z + sin(p) * r, a + cos(q) * r, z + sin(q) * r, a, z, c) } }

    /** A sign on its post, [kind] from 0 to 14, read by who comes along +u. */
    fun post(kind: Int) { val z = 2.38f; m.post(x, y, .032f, 0f, 2.72f, 0x9AA0A5, K.PANEL); m.post(x, y, .07f, 0f, .05f, 0x6A7076, K.PANEL); w.box(x, y, .15f, .15f); val red = 0xC8201E; val blue = 0x1C57A8; val pale = 0xF6F4F0; val ink = 0x17191C
        // the back of the plate, bare metal
        o = .034f; if (kind == 5 || kind == 6 || kind == 11) rect(0f, z, .62f, .62f, 0x8A9096) else if (kind == 1 || kind in 7..9 || kind == 12) shape(3, if (kind == 1) -PI.toFloat() / 2 else PI.toFloat() / 2, z - (if (kind == 1) -.06f else .06f), .42f, 0x8A9096) else shape(if (kind == 0) 8 else 24, PI.toFloat() / 8, z, .33f, 0x8A9096)
        fun up(c: Int, r: Float) { shape(3, PI.toFloat() / 2, z - .06f, r, c) }; fun warn() { o = .046f; up(red, .41f); o = .050f; up(pale, .30f); o = .054f }
        when (kind) {
            0 -> { o = .046f; shape(8, PI.toFloat() / 8, z, .33f, pale); o = .050f; shape(8, PI.toFloat() / 8, z, .305f, red); o = .054f; word("STOP", z, .15f, pale) }
            1 -> { o = .046f; shape(3, -PI.toFloat() / 2, z + .06f, .41f, red); o = .050f; shape(3, -PI.toFloat() / 2, z + .06f, .27f, pale) }
            2 -> { o = .046f; shape(24, 0f, z, .32f, red); o = .050f; rect(0f, z, .44f, .10f, pale) }
            3, 13, 14 -> { o = .046f; shape(24, 0f, z, .32f, red); o = .050f; shape(24, 0f, z, .25f, pale); o = .054f; word(if (kind == 3) "50" else if (kind == 13) "30" else "70", z, .26f, ink) }
            4 -> { o = .046f; shape(24, 0f, z, .32f, red); o = .050f; shape(24, 0f, z, .26f, blue); o = .054f; line(-.19f, z + .19f, .19f, z - .19f, .06f, red) }
            5 -> { o = .046f; rect(0f, z, .60f, .60f, pale); o = .050f; rect(0f, z, .56f, .56f, blue); o = .054f; sign('P', 0f, z, .40f, pale) }
            6 -> { o = .046f; rect(0f, z, .60f, .60f, pale); o = .050f; rect(0f, z, .56f, .56f, blue); o = .054f; shape(3, PI.toFloat() / 2, z - .06f, .28f, pale); o = .058f; man(0f, z - .03f, .9f, ink); for (i in -1..1) rect(i * .09f, z - .175f, .05f, .025f, ink) }
            7 -> { warn(); man(-.06f, z - .06f, .95f, ink, true) }
            8 -> { warn(); man(-.07f, z - .07f, .85f, ink); man(.08f, z - .09f, .70f, ink) }
            9 -> { warn(); line(-.04f, z - .20f, -.04f, z - .08f, .05f, ink); arrow(-.05f, z - .10f, .09f, z + .08f, .05f, ink) }
            10 -> { o = .046f; shape(24, 0f, z, .32f, pale); o = .050f; shape(24, 0f, z, .30f, blue); o = .054f; line(-.10f, z - .19f, -.10f, z + .02f, .065f, pale); arrow(-.12f, z, .20f, z, .065f, pale) }
            11 -> { o = .046f; rect(0f, z, .60f, .60f, pale); o = .050f; rect(0f, z, .56f, .56f, blue); o = .054f; arrow(0f, z - .22f, 0f, z + .23f, .10f, pale) }
            else -> { warn(); for (i in -1..1 step 2) shapeAt(i * .08f, z - .13f, .07f, ink); rect(0f, z - .17f, .34f, .07f, ink) }
        } }

    /** The road dug up at its side: a pit with a pipe in it, the earth beside it, fences in red and white, cones, lamps and the digging man on his triangle. [word] writes a line on the yellow board. */
    fun works(s: Int, word: ((Float, Float, Float, Float, Float) -> Unit)?) { fun bx(a: Float, b: Float): Float { return x + ux * a - uy * b }; fun by(a: Float, b: Float): Float { return y + uy * a + ux * b }
        m.block(bx(0f, 0f), by(0f, 0f), ux, uy, 2.7f, 1.0f, 0f, .012f, 0x1E1914, K.EARTH); m.block(bx(0f, 0f), by(0f, 0f), ux, uy, 2.9f, .16f, 0f, .05f, 0x5A4632, K.EARTH); val pipe = intArrayOf(0x2F6FB8, 0xE0A020, 0x3A3E44)[s % 3]; m.limb(bx(-1.3f, .12f), by(-1.3f, .12f), .06f, bx(1.3f, .12f), by(1.3f, .12f), .06f, .10f, .10f, .10f, .10f, 9, pipe, K.PANEL)
        m.ball(bx(1.0f, -.85f), by(1.0f, -.85f), 0f, .85f, .55f, .48f, 0x7A6248, K.EARTH, 12, 6, .5f); m.ball(bx(.2f, -.9f), by(.2f, -.9f), 0f, .55f, .42f, .30f, 0x6E583F, K.EARTH, 10, 5, .5f); m.limb(bx(.6f, -.7f), by(.6f, -.7f), .30f, bx(.35f, -.5f), by(.35f, -.5f), 1.25f, .018f, .018f, .018f, .018f, 6, 0xB08A5E, K.WOOD)
        // the fences round it: boards in red and white on feet
        fun fence(a0: Float, b0: Float, a1: Float, b1: Float) { val l = hypot(a1 - a0, b1 - b0); val n = (l / .24f).toInt().coerceAtLeast(2); val da = (a1 - a0) / l; val db = (b1 - b0) / l; val vx = ux * da - uy * db; val vy = uy * da + ux * db; for (z in floatArrayOf(.46f, .86f)) for (i in 0 until n) { val t = (i + .5f) / n; m.block(bx(a0 + (a1 - a0) * t, b0 + (b1 - b0) * t), by(a0 + (a1 - a0) * t, b0 + (b1 - b0) * t), vx, vy, l / n, .035f, z, z + .18f, if (i % 2 == 0) 0xD0302A else 0xF4F2EC, K.PANEL) }
            for (t in floatArrayOf(.04f, .96f)) { val qx = bx(a0 + (a1 - a0) * t, b0 + (b1 - b0) * t); val qy = by(a0 + (a1 - a0) * t, b0 + (b1 - b0) * t); m.block(qx, qy, vx, vy, .05f, .05f, 0f, 1.08f, 0x9AA0A5, K.PANEL); m.block(qx, qy, vx, vy, .09f, .5f, 0f, .06f, 0x2A2D30, K.PANEL) }; w.block(bx((a0 + a1) / 2, (b0 + b1) / 2), by((a0 + a1) / 2, (b0 + b1) / 2), vx, vy, l, .1f) }
        fence(-1.75f, .85f, 1.75f, .85f); fence(-1.75f, -1.35f, -1.75f, .85f); fence(1.75f, -1.35f, 1.75f, .85f)
        for (e in floatArrayOf(-1.75f, 1.75f)) { m.ball(bx(e, .85f), by(e, .85f), 1.16f, .075f, .075f, .085f, 0xFFB02A, K.GLOW, 9, 6) }
        for (i in 0..3) { val a = -3.4f + i * .5f; val b = .85f - (3 - i) * .16f; val qx = bx(a, b); val qy = by(a, b); m.box(qx, qy, .32f, .32f, 0f, .03f, 0x24262A); m.limb(qx, qy, .03f, qx, qy, .28f, .11f, .11f, .075f, .075f, 10, 0xE8501E); m.limb(qx, qy, .28f, qx, qy, .42f, .075f, .075f, .05f, .05f, 10, 0xF4F2EC); m.limb(qx, qy, .42f, qx, qy, .58f, .05f, .05f, .02f, .02f, 10, 0xE8501E) }
        // the yellow board with its words, looking along the road both ways
        if (word != null) { m.block(bx(1.86f, -.25f), by(1.86f, -.25f), ux, uy, .05f, 1.5f, .95f, 1.42f, 0xF2C21E, K.PANEL); for (b in floatArrayOf(-.85f, .35f)) m.block(bx(1.86f, b), by(1.86f, b), ux, uy, .05f, .05f, 0f, .95f, 0x9AA0A5, K.PANEL); word(bx(1.90f, -.25f), by(1.90f, -.25f), ux, uy, 1.01f); m.block(bx(-1.86f, -.25f), by(-1.86f, -.25f), ux, uy, .05f, 1.5f, .95f, 1.42f, 0xF2C21E, K.PANEL); word(bx(-1.90f, -.25f), by(-1.90f, -.25f), -ux, -uy, 1.01f); for (b in floatArrayOf(-.85f, .35f)) m.block(bx(-1.86f, b), by(-1.86f, b), ux, uy, .05f, .05f, 0f, .95f, 0x9AA0A5, K.PANEL) }
        StreetSigns(m, w, bx(-4.3f, .55f), by(-4.3f, .55f), ux, uy).post(7) }
}
