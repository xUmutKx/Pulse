package com.umutk.pulse.extras.maps

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Where a train under the ground is, from the pushes of its own starts and stops alone: no satellite, no mast. It knows the lines at the station one went down into, sees which way the first
 * push goes, runs along that track as such a train does and stands at the next station when the train has braked. Nothing here is Android's.
 */
internal class TubeRide(private val roads: List<Road>, private val start: Start) {
    /** One line, one way: its track, its stations as metres along it, how fast its trains go (m/s) and how hard they pull (m/s²). [sure]: the trip planned goes this way. */
    class Road(val track: STrack, val line: String, val color: Int, val top: Float, val pull: Float, val sure: Boolean = false)
    /** Where it was last seen (metres), and how fast it went then: speed over 5 m/s means aboard already. */
    class Start(val x: Float, val y: Float, val speed: Float = 0f, val head: Float = 0f)

    var road: Road? = null; private set
    /** Metres along the track, the station one stands at (-1 while it runs), the next one. */
    var s = 0f; private set
    var stop = -1; private set
    var next = -1; private set
    /** How many stations have gone by on the push alone. */
    var blind = 0; private set
    val v get() = if (stop >= 0) 0f else speed
    private var speed = 0f; private var lx = 0f; private var ly = 0f; private var fx = 0f; private var fy = 0f; private var shake = 0f
    private var push = 0f; private var calm = 0f; private var vx = 0f; private var vy = 0f; private var run = -1f; private var from = 0f; private var brake = 0f; private var braked = false; private var stand = 0f; private var foot = 0f
    private val o = FloatArray(3)

    init { if (start.speed > 5f) aboard() }
    private fun way(r: Road, at: Float, o: FloatArray): Pair<Float, Float> { r.track.at(at, o); val h = Math.toRadians(o[2].toDouble()); return Math.sin(h).toFloat() to Math.cos(h).toFloat() }
    /** Lost while moving along a track: it goes on from there. */
    private fun aboard() { val h = Math.toRadians(start.head.toDouble()); val hx = Math.sin(h).toFloat(); val hy = Math.cos(h).toFloat(); val at = FloatArray(1)
        val r = roads.filter { it.track.near(start.x, start.y, at) < 70f && way(it, at[0], o).let { w -> w.first * hx + w.second * hy > .7f } }.minByOrNull { (if (it.sure) -1000f else 0f) + it.track.near(start.x, start.y, at) } ?: return
        r.track.near(start.x, start.y, at); road = r; s = at[0]; from = s; next = r.track.stops.indexOfFirst { it > s + 30f }; if (next < 0) { road = null; return }; speed = start.speed; run = 0f }

    /** How long such a train needs for [d] metres. */
    private fun time(r: Road, d: Float) = if (d < r.top * r.top / r.pull) 2f * sqrt(d / r.pull) else d / r.top + r.top / r.pull
    /** How far it has come after [t] seconds of a run of [d] metres, never quite there. */
    private fun gone(r: Road, d: Float, t: Float): Float { val top = min(r.top, sqrt(d * r.pull)); val up = top / r.pull; val all = time(r, d)
        speed = if (t < up) r.pull * t else if (t < all - up) top else max(1f, r.pull * (all - t))
        return min(d * .96f, if (t < up) r.pull * t * t / 2 else if (t < all - up) top * up / 2 + top * (t - up) else d - r.pull * (all - min(t, all)) * (all - min(t, all)) / 2) }

    /** The stations one may be standing at: where the ride has come to, or round the place last seen; as road and stop. */
    private fun here(): List<Pair<Road, Int>> { val r = road; val (x, y) = if (r != null) { r.track.at(s, o); o[0] to o[1] } else start.x to start.y
        return roads.flatMap { q -> q.track.stops.indices.filter { i -> i < q.track.stops.size - 1 && (q.track.at(q.track.stops[i], o)).let { hypot(o[0] - x, o[1] - y) < if (r != null) 260f else 380f } }.map { q to it } } }

    /** One reading: the push on the phone towards the east and the north in m/s², its own weight taken off, and the seconds since the last one. True when the place has changed enough to be told. */
    fun feel(ax: Float, ay: Float, dt: Float): Boolean {
        val k = dt / (1.1f + dt); lx += (ax - lx) * k; ly += (ay - ly) * k; val j = dt / (2f + dt); val e = hypot(ax - lx, ay - ly); shake += (e * e - shake) * j
        // the slow part of the push is the train's, the quick part one's own steps
        val walking = sqrt(shake) > 1.25f; val a = hypot(lx, ly); foot = if (walking) foot + dt else max(0f, foot - dt)
        push = if (a > .33f && !walking) push + dt else 0f; calm = if (a < .16f) calm + dt else 0f
        val r = road
        if (run < 0f) { // standing at a station, or still looking for the first train
            stand += dt; if (push > 0f) { vx += lx * dt; vy += ly * dt } else { vx = 0f; vy = 0f; fx = 0f; fy = 0f }
            if (push < 4f || hypot(vx, vy) < 2.4f) return false
            val g = hypot(vx, vy); val same = r != null && foot <= 0f && stand < 90f
            // the way of the push against the way of each track that leaves from here; the compass is not trusted much under the ground
            val best = here().map { (q, i) -> val w = way(q, min(q.track.stops[i] + 60f, q.track.len), o); Triple(q, i, (w.first * vx + w.second * vy) / g + (if (q.sure) .8f else 0f) + (if (same && q === r) 1.3f else 0f)) }.maxByOrNull { it.third }
            if (best == null || best.third < .45f) { vx = 0f; vy = 0f; push = 0f; return false }
            road = best.first; from = best.first.track.stops[best.second]; s = from; stop = -1; next = best.second + 1; run = push; brake = 0f; braked = false; vx = 0f; vy = 0f; return true
        }
        r ?: return false; run += dt; val d = r.track.stops[next] - from; val left = blindTime(r, d)
        s = from + if (from in r.track.stops.asIterable()) gone(r, d, run) else min(d * .96f, speed0(r) * run)
        val late = run > left * .5f
        // the train slows down, then all is still: a station
        if (late && a > .3f && !walking) { brake += dt; if (brake > 2f) braked = true }
        val here = braked && calm > 1.6f && run > left * .6f || late && walking && foot > 5f && run > left * .8f || run > left * 1.7f && calm > 6f || run > left * 2.4f
        if (here) { stop = next; s = r.track.stops[next]; from = s; run = -1f; blind++; stand = 0f; push = 0f; vx = 0f; vy = 0f; foot = 0f; speed = 0f; if (next < r.track.stops.size - 1) next++; return true }
        return true
    }
    private fun speed0(r: Road) = max(6f, min(r.top, start.speed)).also { speed = it }
    private fun blindTime(r: Road, d: Float) = if (from in r.track.stops.asIterable()) time(r, d) else d / speed0(r) + 6f
    /** Where that is, in metres, and the way it looks (degrees). */
    fun place(o: FloatArray) { road?.track?.at(s, o) }
    val name: String get() = road?.track?.names?.getOrNull(if (stop >= 0) stop else next).orEmpty()
}
