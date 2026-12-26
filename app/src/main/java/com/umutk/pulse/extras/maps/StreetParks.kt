package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** What people do on the grass of a park: they have a picnic, throw or kick a ball about, read, take pictures of each other. */
internal object StreetParks {
    private const val TAU = (2 * PI).toFloat()
    /** A round of players: its middle, how far they stand from it, how many, how high the ball goes. */
    class Game(val x: Float, val y: Float, val r: Float, val n: Int, val up: Float, val c: Int) {
        private fun turn(k: Int): Int { var i = 0; if (n < 2) return 0; i = (StreetShapes.mix(k / 2, n) % n + k) % n; return i }
        /** Which player has it at [t], who gets it, and how far it is on its way. */
        fun at(t: Float, o: FloatArray): FloatArray { val beat = if (up > 1f) 1.5f else 1.15f; val s = t / beat; val k = floor(s).toInt(); val f = min(1f, (s - k) * 1.18f); val a = turn(k); var b = turn(k + 1); if (b == a) b = (a + 1) % n; val a0 = a * TAU / n; val a1 = b * TAU / n; val low = if (up > 1f) 1.25f else .12f; val q = r - .42f
            // the next throw starts where this one ends
            val from = if (turn(k) == turn(k - 1)) (turn(k - 1) + 1) % n else a; val a9 = from * TAU / n; o[0] = x + (cos(a9) + (cos(a1) - cos(a9)) * f) * q; o[1] = y + (sin(a9) + (sin(a1) - sin(a9)) * f) * q; o[2] = low + 4f * up * f * (1 - f); o[3] = b.toFloat(); return o }
    }
    private fun deg(x: Float, y: Float) = Math.toDegrees(atan2(x, y).toDouble()).toFloat()

    /** A cloth on the grass with a basket, plates, bread, fruit and a flask on it. */
    fun cloth(m: SMesh, x: Float, y: Float, ux: Float, uy: Float, s: Int) { val k = SKit(m, null, x, y, ux, uy); val c = intArrayOf(0xC23A3A, 0x3A6EA5, 0x4E8A5A, 0xD9A03A)[s % 4]; val pale = 0xF4F0E6
        k.item(0f, 0f, 2.1f, 1.7f, .012f, .028f, pale, K.CLOTH); for (i in 0 until 5) { k.top(-1.05f + i * .42f, -.84f + i * .42f, -.85f, .85f, .030f, c, K.CLOTH); if (i < 4) k.top(-1.05f, 1.05f, -.85f + .17f + i * .42f, -.85f + .34f + i * .42f, .032f, StreetWorld.shade(c, 1.25f), K.CLOTH) }
        k.item(.62f, .42f, .46f, .32f, .03f, .26f, 0xB08A52, K.WOOD); k.item(.62f, .42f, .48f, .34f, .26f, .29f, 0x9A7444, K.WOOD); k.ring(.62f, .42f, .29f, .19f, .012f, 0x8A6438, true, 12)
        for (i in 0 until 3) { val a = i * 2.1f + s % 5; val px = cos(a) * .42f - .15f; val py = sin(a) * .38f; k.rod(px, py, .034f, .10f, .05f, .13f, 0xFAFAF6, K.PANEL, 12); if (i == 0) StreetGoods.put(k, StreetGoods.of("cake"), px, py, .05f, s, .6f) else if (i == 1) for (j in 0 until 4) k.ball(px + cos(j * 1.6f) * .04f, py + sin(j * 1.6f) * .04f, .085f, .032f, intArrayOf(0xC8302A, 0xE0A030, 0x6FA03A)[j % 3], K.FLAT, .032f, 7, 4) else StreetGoods.put(k, StreetGoods.of("bun"), px, py, .05f, s) }
        StreetGoods.put(k, StreetGoods.of("loaf"), -.55f, .45f, .03f, s); StreetGoods.put(k, StreetGoods.of("flask"), .2f, .5f, .03f, s); StreetGoods.put(k, StreetGoods.of("bottle"), .34f, .55f, .03f, s + 1); for (i in 0..2) StreetGoods.put(k, StreetGoods.of("cup"), -.1f + i * .16f, -.52f + i % 2 * .1f, .03f, s + i, .8f) }

    /** One group round [x],[y]; false where there was no room for it. [posts] gets the people. */
    fun group(x: Float, y: Float, s: Int, m: SMesh, posts: MutableList<SSpot>, games: MutableList<Game>, room: (Float, Float, Float) -> Boolean, claim: (Float, Float, Float) -> Unit) {
        val d = s / 100 % 628 / 100f; val ux = cos(d); val uy = sin(d); val q = s % 100
        when { q < 34 && room(x, y, 2.6f) -> { cloth(m, x, y, ux, uy, s); val n = 2 + s / 7 % 3; for (i in 0 until n) { val a = d + i * TAU / n + .5f; val r = 1.45f; val px = x + cos(a) * r; val py = y + sin(a) * r; posts += SSpot(px, py, deg(x - px, y - py), StreetJobs.LAWN) }; claim(x, y, 2.4f) }
            q < 52 && room(x, y, 5f) -> { val tall = s / 13 % 2 == 0; val g = Game(x, y, 3.6f, 3 + s / 7 % 3, if (tall) 1.9f else .18f, if (tall) intArrayOf(0xF2D13A, 0xE8552A, 0xF4F2EC)[s % 3] else 0xF4F2EC); games += g; for (i in 0 until g.n) { val a = i * TAU / g.n; val px = x + cos(a) * g.r; val py = y + sin(a) * g.r; posts += SSpot(px, py, deg(x - px, y - py), StreetJobs.PLAYER) }; claim(x, y, 4.8f) }
            q < 66 && room(x, y, 2.2f) -> { posts += SSpot(x, y, deg(ux, uy), StreetJobs.CAMERA); posts += SSpot(x + ux * 2.4f, y + uy * 2.4f, deg(-ux, -uy), StreetJobs.CHEER); if (s % 3 == 0) posts += SSpot(x + ux * 2.4f - uy * .7f, y + uy * 2.4f + ux * .7f, deg(-ux, -uy), StreetJobs.TALK); claim(x + ux, y + uy, 1.8f) }
            q < 88 && room(x, y, 1.2f) -> { posts += SSpot(x, y, deg(ux, uy), StreetJobs.LAWN); if (s / 9 % 2 == 0) posts += SSpot(x - uy * .8f, y + ux * .8f, deg(ux, uy) + 20f, StreetJobs.LAWN); claim(x, y, 1.2f) } } }

    /** People who stand before the sight at [mx],[my] with a camera, or before the camera with the sight behind them. */
    fun sightseers(mx: Float, my: Float, reach: Float, s: Int, posts: MutableList<SSpot>, free: (Float, Float) -> Boolean) { var left = 7; for (i in 0 until 40) { if (left <= 0) return; val h = StreetShapes.mix(s, i * 7 + 3); val a = h % 628 / 100f; val r = reach + 6f + h / 628 % 60; val x = mx + cos(a) * r; val y = my + sin(a) * r; val ux = -cos(a); val uy = -sin(a); if (!free(x, y) || !free(x + ux * 2.4f, y + uy * 2.4f) || posts.any { abs(it.x - x) + abs(it.y - y) < 4f }) continue; left--; posts += SSpot(x, y, deg(ux, uy), StreetJobs.CAMERA); if (h % 3 != 0) { posts += SSpot(x + ux * 2.4f, y + uy * 2.4f, deg(-ux, -uy), StreetJobs.CHEER); if (h % 2 == 0) posts += SSpot(x + ux * 2.4f - uy * .65f, y + uy * 2.4f + ux * .65f, deg(-ux, -uy), StreetJobs.TALK) } } }

    /** The ball itself, in white and dark patches. */
    fun ball(c: Int): SMesh = SMesh(1 shl 9).also { m -> m.ball(0f, 0f, 0f, .125f, .125f, .125f, c, K.PANEL, 12, 8); for (i in 0 until 8) { val a = i * 2.4f; val z = 1f - (i + .5f) / 4f; val r = kotlin.math.sqrt(1 - z * z); m.ball(cos(a) * r * .085f, sin(a) * r * .085f, z * .085f, .048f, .048f, .048f, if (c == 0xF4F2EC) 0x1E2024 else StreetWorld.shade(c, .7f), K.PANEL, 7, 5) } }
    /** Moves a player about their place, towards the ball when it comes to them. */
    fun play(m: SWalker, g: Game, t: Float, dt: Float, o: FloatArray) { g.at(t, o); val i = ((atan2(m.hy - g.y, m.hx - g.x) / TAU + 1f) * g.n + .5f).toInt() % g.n; val mine = o[3].toInt() == i; val w = t * .9f + i * 2.1f; val tx = m.hx + sin(w) * .35f; val ty = m.hy + cos(w * .8f) * .35f; val ox = m.x; val oy = m.y; val f = min(1f, dt * 2.2f); m.x += (tx - m.x) * f; m.y += (ty - m.y) * f; val v = if (dt > 0f) hypot(m.x - ox, m.y - oy) / dt else 0f
        m.head = deg(o[0] - m.x, o[1] - m.y).let { h -> var k = (h - m.head) % 360f; if (k > 180f) k -= 360f; if (k < -180f) k += 360f; m.head + k * min(1f, dt * 6f) }; m.pace = if (mine) 1.1f else .35f + v; m.phase += dt * (3f + m.pace * 3.5f); m.pose = if (g.up > 1f && hypot(o[0] - m.x, o[1] - m.y) < 1.3f) 6 else 0; if (m.pose == 6) m.pace = 0f }
}
