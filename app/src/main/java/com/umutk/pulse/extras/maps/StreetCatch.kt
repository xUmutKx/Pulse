package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** A place in the street that gives beads: a station's totem, a bus stop, or a house that has a name. [up]: how high its sign floats. */
internal class SPost(val key: String, val name: String, val x: Float, val y: Float, val up: Float, /** What stands there: see [StreetPosts]. */ val look: Int = 0, /** Which way it looks. */ val head: Float = 0f, /** The creature it shows. */ val id: Int = 0)

/** The catching of the creatures out in the streets: where beads are had, what has been taken there, and the signs over those places. */
internal object StreetCatch {
    /** A place gives again after so long. */
    private const val REST = 300_000L
    private val taken = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile var posts: List<SPost> = emptyList(); private set
    private var next = 0f; private var at: SWorld? = null

    fun open(p: SPost) = System.currentTimeMillis() - (taken[p.key] ?: 0L) > REST
    /** How much of the wait is over, 0 to 1. */
    fun ready(p: SPost) = ((System.currentTimeMillis() - (taken[p.key] ?: 0L)) / REST.toFloat()).coerceIn(0f, 1f)
    /** The one the player stands by. */
    fun near(x: Float, y: Float) = posts.minByOrNull { hypot(it.x - x, it.y - y) }?.takeIf { hypot(it.x - x, it.y - y) < 7f }

    fun step(g: StreetPlay, w: SWorld, x: Float, y: Float, dt: Float, mouths: List<SMouth>, room: (Float, Float) -> Boolean) {
        next -= dt; if (next > 0f && at === w) return; next = 2f; at = w; val l = ArrayList<SPost>()
        fun add(name: String, px: Float, py: Float, up: Float, gap: Float, look: Int = 0, head: Float = 0f, id: Int = 0) { if (hypot(px - x, py - y) > 260f || l.any { hypot(it.x - px, it.y - py) < gap }) return
            l += SPost("%.4f,%.4f".format(java.util.Locale.ROOT, g.lat0 + py / g.ky, g.lon0 + px / g.kx), name, px, py, up, look, head, id) }
        val o = FloatArray(2); for (d in mouths) if (d.ready || d.none) { StreetStops.totemAt(d, o); add(StreetStops.name(d).trim(), o[0], o[1], StreetStops.HIGH + .75f, 12f) }
        for (s in w.stops) add(s.name, s.x, s.y, 3.6f, 30f)
        // the things of the hunt: before houses, by what people know by name, and along the ways; each with a creature of its own
        fun thing(name: String, px: Float, py: Float, nx: Float, ny: Float, seed: Int, gap: Float) { if (!room(px, py) || !room(px + nx * .7f, py + ny * .7f) || !room(px - ny * 1.1f, py + nx * 1.1f) || !room(px + ny * 1.1f, py - nx * 1.1f) || w.stops.any { hypot(it.x - px, it.y - py) < 6f }) return
            val look = 1 + StreetShapes.mix(seed, 14) % StreetPosts.KINDS; val id = StreetShapes.mix(seed, 15) % StreetImps.COUNT; add(name.ifBlank { StreetImps.name(id) }, px, py, StreetPosts.high(look), gap, look, Math.toDegrees(kotlin.math.atan2(nx, ny).toDouble()).toFloat(), id) }
        for (d in w.doors) { val known = d.name.isNotBlank() && d.kind != "home"; if (StreetShapes.mix(d.seed, 5) % (if (known) 2 else 6) != 0) continue; val e = if (d.seed % 2 == 0) 1f else -1f; val a = 2.9f + StreetShapes.mix(d.seed, 12) % 12 / 10f; thing(d.name, d.x + d.nx * 1.0f - d.ny * a * e, d.y + d.ny * 1.0f + d.nx * a * e, d.nx, d.ny, d.seed, 42f) }
        for (r in w.roads) { if (!r.walk || r.p.size < 4) continue; for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val c = hypot(dx, dy); if (c < 14f || hypot(x0 - x, y0 - y) > 300f + c) continue; val s = StreetShapes.mix(r.id + i * 13, 71); val e = if (s % 2 == 0) 1f else -1f; val u = .3f + s % 40 / 100f; val o = r.w / 2 + 2.3f
            thing(r.name, x0 + dx * u - dy / c * o * e, y0 + dy * u + dx / c * o * e, dy / c * e, -dx / c * e, s, 60f) } }
        posts = l }

    /** What a place gives: beads, and now and then something sweet. */
    fun take(set: StreetSet, p: SPost): IntArray? { if (!open(p)) return null; taken[p.key] = System.currentTimeMillis(); val r = kotlin.random.Random; val b = 3 + r.nextInt(4); val s = if (r.nextInt(3) == 0) 1 else 0; val m = 5 + r.nextInt(4) * 5; set.beads += b; set.sweets += s; set.errands.earn(m); set.keepBeads(); set.giftIn(1 + s, 1); return intArrayOf(b, s, m) }

    /** The sign over such a place: a ring with a bead in it, blue while it has something to give. */
    fun sign(on: Boolean): SMesh = SMesh(1 shl 13).apply { val c = if (on) 0x39A8FF else 0x8A7BB8; val n = 28; val t = 2 * PI.toFloat() / n
        for (i in 0 until n) { val a = i * t; val b = a + t; limb(cos(a) * .52f, 0f, sin(a) * .52f, cos(b) * .52f, 0f, sin(b) * .52f, .035f, .035f, .035f, .035f, 6, c, K.GLOW, false) }
        for (i in 0 until 4) { val a = i * PI.toFloat() / 2 + PI.toFloat() / 4; limb(cos(a) * .52f, 0f, sin(a) * .52f, cos(a) * .30f, 0f, sin(a) * .30f, .02f, .02f, .012f, .012f, 5, c, K.GLOW, false) }
        if (on) { ball(0f, 0f, 0f, .24f, .09f, .24f, 0x1F55C8, K.FLAT, 16, 10); for (e in floatArrayOf(-1f, 1f)) { ball(0f, e * .055f, 0f, .15f, .045f, .15f, 0xF4F7FA, K.FLAT, 14, 8); ball(0f, e * .078f, 0f, .09f, .028f, .09f, 0x58B4EE, K.FLAT, 12, 7); ball(0f, e * .092f, 0f, .042f, .018f, .042f, 0x101218, K.FLAT, 9, 5) } } else ball(0f, 0f, 0f, .10f, .05f, .10f, c, K.GLOW, 10, 6) }

    /** How a throw begins, from how the finger left the glass: [ux] and [uy] in picture heights a second, up being more. Forward, sideways and up, in metres a second. */
    fun throwOf(ux: Float, uy: Float): FloatArray { val u = 1.55f + (uy.coerceIn(.3f, 7f) - 2.2f) * .30f; return floatArrayOf(2f + 1.9f * u, (ux / uy.coerceAtLeast(.3f)).coerceIn(-1.2f, 1.2f) * (2f + 1.9f * u) * .9f, 1.6f + .9f * u) }
    /** The ring that draws together round a creature: 1 wide, small is worth more. */
    fun ring(t: Float) = 1f - (t / 1.7f % 1f) * .78f
    /** 0 none, 1 nice, 2 great, 3 excellent: how small the ring was, if the bead went through it. */
    fun rate(ring: Float, off: Float) = if (off > ring) 0 else if (ring < .42f) 3 else if (ring < .70f) 2 else 1
    /** How likely it holds. */
    fun chance(m: SImp, rate: Int, sweet: Boolean) = min(.96f, floatArrayOf(.52f, .36f, .22f)[m.id % 3] + rate * .11f + (if (sweet) .20f else 0f) + min(4, m.tries) * .05f)
}
