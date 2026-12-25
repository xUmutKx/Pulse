package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** Something people have come together for: a concert, buskers, dancers, a guided tour, friends in a ring. [head] is where those who play look. */
internal class SGig(val kind: Int, val x: Float, val y: Float, val head: Float, val seed: Int) {
    private val s = sin(head * .017453292f); private val c = cos(head * .017453292f)
    /** A place [a] to the right of the middle and [e] before it. */
    fun px(a: Float, e: Float) = x + a * c + e * s
    fun py(a: Float, e: Float) = y - a * s + e * c
}

/** Where the town gathers. One thing at the most in each piece of the town, always the same one, where there is room for it: off the road, out of the water, away from walls. */
internal object StreetGig {
    const val CONCERT = 0; const val BUSK = 1; const val DANCE = 2; const val TOUR = 3; const val RING = 4
    private const val CELL = 210f
    private val mix = StreetShapes::mix
    /** One who stands there: the job, right of the middle, before it, which way they look (degrees from the players' own way), which shade. */
    class Part(val job: Int, val a: Float, val e: Float, val turn: Float, val shade: Int = -1)
    private fun room(kind: Int) = when (kind) { CONCERT -> 8.5f; BUSK -> 4f; DANCE -> 4.5f; TOUR -> 3.2f; else -> 2.2f }

    private val known = HashMap<Long, SGig?>()
    fun forget() = known.clear()

    /** What goes on round the middle of [o]. */
    fun near(o: SWorld): List<SGig> { val out = ArrayList<SGig>(); val i0 = floor(o.cx / CELL).toInt(); val j0 = floor(o.cy / CELL).toInt()
        for (i in i0 - 1..i0 + 1) for (j in j0 - 1..j0 + 1) { val mx = (i + .5f) * CELL; val my = (j + .5f) * CELL; if (hypot(mx - o.cx, my - o.cy) > 165f) continue; val k = (i.toLong() shl 32) xor (j.toLong() and 0xffffffffL)
            if (k !in known) known[k] = find(o, mx, my, mix(i * 7919 + 13, j * 104729 + 7)); known[k]?.let { if (hypot(it.x - o.cx, it.y - o.cy) < 165f) out += it } }
        return out }

    private fun find(o: SWorld, mx: Float, my: Float, seed: Int): SGig? { if (o.buildings.size < 25 || seed % 100 >= 82) return null
        // the big one first; where it finds no room, something smaller
        val first = intArrayOf(CONCERT, CONCERT, BUSK, DANCE, TOUR, BUSK, RING, TOUR)[seed / 100 % 8]; val cars = o.roads.filter { it.cars && StreetShapes.near(it.p, mx, my) < CELL }; val walks = o.roads.filter { it.walk && StreetShapes.near(it.p, mx, my) < CELL }; val at = FloatArray(2)
        for (kind in listOf(first, if (seed / 900 % 2 == 0) BUSK else DANCE, TOUR, RING).distinct()) { val r = room(kind); var best: SGig? = null; var bs = 1e9f
            for (g in 0 until 46) { val x = mx + (mix(seed, g * 2) % 1000 / 1000f - .5f) * CELL * .92f; val y = my + (mix(seed, g * 2 + 1) % 1000 / 1000f - .5f) * CELL * .92f; if (hypot(x - o.cx, y - o.cy) > 160f) continue
                if (cars.any { StreetShapes.near(it.p, x, y) < it.w / 2 + r + .6f }) continue; var w = 1e9f; var wr: SRoad? = null; for (q in walks) { val d = StreetShapes.near(q.p, x, y); if (d < w) { w = d; wr = q } }; if (w > r + 12f || wr == null || w < (if (kind == CONCERT) 5f else 1.6f)) continue; if (w >= bs) continue
                var ok = o.free(x, y) && !o.wet(x, y); var k = 0; while (ok && k < 16) { val a = k * PI.toFloat() / 8; val rr = if (k % 2 == 0) r else r * .55f; val qx = x + cos(a) * rr; val qy = y + sin(a) * rr; ok = o.free(qx, qy) && !o.wet(qx, qy); if (ok) { at[0] = qx; at[1] = qy; if (o.walls.push(at, .35f)) ok = false }; k++ }
                if (!ok) continue
                // they look towards the way people come along
                var bx = 0f; var by = 0f; var bd = 1e9f; val p = wr.p; for (i in 0 until p.size / 2 - 1) for (t in 0..6) { val qx = p[i * 2] + (p[i * 2 + 2] - p[i * 2]) * t / 6f; val qy = p[i * 2 + 1] + (p[i * 2 + 3] - p[i * 2 + 1]) * t / 6f; val d = hypot(qx - x, qy - y); if (d < bd) { bd = d; bx = qx; by = qy } }
                bs = w; best = SGig(kind, x, y, Math.toDegrees(kotlin.math.atan2(bx - x, by - y).toDouble()).toFloat(), mix(seed, 77)) }
            best?.let { return it } }
        return null }

    /** Who is there. [most] is how many onlookers the phone can carry. */
    fun parts(g: SGig, most: Int): List<Part> { val l = ArrayList<Part>(); fun r(k: Int, m: Int) = mix(g.seed, k) % m
        /** Onlookers in half rings before the players, each a little out of line. */
        fun crowd(n: Int, from: Float, wide: Float, mid: Float, job: Int) { var i = 0; var row = 0; while (i < n) { val d = from + row * .95f; val m = ((wide * PI.toFloat() / 180f * d) / .78f).toInt().coerceAtLeast(2); for (k in 0 until m) { if (i >= n) break; val a = ((k + (if (row % 2 == 0) 0f else .5f)) / m - .5f) * wide * PI.toFloat() / 180f + (r(400 + i, 100) - 50) / 900f; val dd = d + (r(500 + i, 100) - 50) / 260f; if (r(600 + i, 9) != 0) l += Part(if (r(700 + i, 11) == 0) StreetJobs.CAMERA else if (r(700 + i, 7) == 1) StreetJobs.TALK else job, sin(a) * dd, mid + cos(a) * dd, 180f + Math.toDegrees(a.toDouble()).toFloat()); i++ }; row++ } }
        when (g.kind) {
            CONCERT -> { l += Part(StreetJobs.DRUMS, 0f, -5.4f, 0f, r(1, 4)); l += Part(StreetJobs.AXE, -2.1f, -3.7f, 12f, r(2, 2)); l += Part(StreetJobs.AXE, 2.1f, -3.8f, -12f, 2 + r(3, 2)); l += Part(StreetJobs.SINGER, 0f, -3.1f, 0f, r(4, 4)); if (r(5, 4) != 0) l += Part(StreetJobs.KEYS, 3.5f, -4.9f, -28f, r(6, 4)); if (r(7, 3) == 0) l += Part(StreetJobs.SAX, -3.4f, -4.6f, 24f, r(8, 4)); crowd(most.coerceIn(8, 30), 3.4f, 96f, -3.6f, StreetJobs.CHEER) }
            BUSK -> { l += Part(StreetJobs.GUITAR, -.5f, -1.2f, 6f); if (r(1, 3) != 0) l += Part(if (r(2, 2) == 0) StreetJobs.SAX else StreetJobs.VIOLIN, .9f, -1.3f, -10f, r(3, 4)); crowd((most / 3).coerceIn(3, 9), 2.9f, 120f, -1.2f, StreetJobs.CHEER) }
            DANCE -> { val n = 5 + r(1, 3); for (i in 0 until n) l += Part(StreetJobs.DANCER, (i % 3 - 1) * 1.35f + (if (i / 3 % 2 == 0) 0f else .6f), -2.4f + i / 3 * 1.3f, 0f, if (i == 0) 0 else 1 + i % 3); crowd((most / 3).coerceIn(3, 9), 3.3f, 110f, -.6f, StreetJobs.CHEER) }
            TOUR -> { l += Part(StreetJobs.GUIDE, 0f, -1.1f, 0f, r(1, 4)); val n = (most / 3).coerceIn(4, 9); for (i in 0 until n) { val a = (i - (n - 1) / 2f) * .42f; val d = 1.75f + i % 2 * .75f; l += Part(if (r(20 + i, 3) == 0) StreetJobs.CAMERA else if (r(20 + i, 5) == 1) StreetJobs.PACK else StreetJobs.LISTEN, sin(a) * d, -1.1f + cos(a) * d, 180f + Math.toDegrees(a.toDouble()).toFloat()) } }
            else -> { val n = 3 + r(1, 4); val d = .62f + n * .07f; for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n + r(2, 60) / 10f; l += Part(if (r(30 + i, 3) == 0) StreetJobs.COFFEE else if (r(30 + i, 2) == 0) StreetJobs.TALK else StreetJobs.LISTEN, sin(a) * d, cos(a) * d, 180f + Math.toDegrees(a.toDouble()).toFloat()) } }
        }
        return l }

    /** How somebody there moves: up and down in time with the music, a dancer turning; gives how far off the ground. */
    fun sway(m: SWalker, dt: Float): Float { val beat = m.phase * PI.toFloat() * 2 * .98f
        return when (m.job) { StreetJobs.CHEER -> { val k = (m.tint * 31 + m.tint2 and 0xffff) % 10; if (k < 4) abs(sin(beat * .5f)) * .055f else if (k < 7) abs(sin(beat)) * .012f else 0f }
            StreetJobs.DANCER -> { val bar = (m.phase * .49f) % 4f; if (bar > 3f) m.head += dt * 176f; abs(sin(beat * .5f)) * .05f }
            StreetJobs.SINGER, StreetJobs.AXE, StreetJobs.SAX, StreetJobs.VIOLIN -> { m.head += cos(beat * .25f + m.tint2) * dt * 9f; 0f } else -> 0f } }
}
