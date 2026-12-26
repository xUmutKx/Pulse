package com.umutk.pulse.extras.maps

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/** The streets of one piece of town as a net of corners, for races through them and for those who chase somebody. */
internal class SWays(val w: SWorld, private val foot: Boolean) {
    private val px = ArrayList<Float>(); private val py = ArrayList<Float>(); private val pw = ArrayList<Float>()
    private val links = ArrayList<ArrayList<Int>>(); private val cells = HashMap<Long, Int>()
    val n get() = px.size
    fun x(i: Int) = px[i]
    fun y(i: Int) = py[i]
    fun wide(i: Int) = pw[i]
    fun arms(i: Int) = links[i].size
    fun next(i: Int): List<Int> = links[i]

    private fun key(x: Int, y: Int) = (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL)
    private fun corner(x: Float, y: Float, w: Float): Int {
        val cx = Math.round(x); val cy = Math.round(y)
        for (i in -1..1) for (j in -1..1) cells[key(cx + i, cy + j)]?.let { if (hypot(px[it] - x, py[it] - y) < .7f) { pw[it] = max(pw[it], w); return it } }
        px += x; py += y; pw += w; links += ArrayList<Int>(4); cells[key(cx, cy)] = px.size - 1
        return px.size - 1
    }

    init {
        for (r in w.roads) {
            if (if (foot) !r.walk else !r.cars || r.rank < 2) continue
            var was = -1
            for (i in 0 until r.p.size / 2) {
                val x = r.p[i * 2]; val y = r.p[i * 2 + 1]
                if (hypot(x - w.cx, y - w.cy) > 290f) { was = -1; continue }
                val c = corner(x, y, r.w)
                if (was >= 0 && was != c) { if (c !in links[was]) links[was] += c; if (was !in links[c]) links[c] += was }
                was = c
            }
        }
    }

    /** The corner nearest to a place, or -1. */
    fun near(x: Float, y: Float, reach: Float = 60f): Int { var b = -1; var bd = reach; for (i in px.indices) { if (links[i].isEmpty()) continue; val d = hypot(px[i] - x, py[i] - y); if (d < bd) { bd = d; b = i } }; return b }

    /** How far every corner is from [a] along the streets, and which one comes before it. */
    class Tree(val far: FloatArray, val before: IntArray)
    fun tree(a: Int, worn: Set<Long> = emptySet()): Tree {
        val far = FloatArray(n) { Float.MAX_VALUE }; val before = IntArray(n) { -1 }; val q = PriorityQueue<Long>()
        far[a] = 0f; q += a.toLong()
        while (q.isNotEmpty()) {
            val e = q.poll()!!; val i = (e and 0xffffffffL).toInt(); val d = Float.fromBits((e ushr 32).toInt())
            if (d > far[i]) continue
            for (j in links[i]) {
                val step = hypot(px[j] - px[i], py[j] - py[i]) * (if (worn.isNotEmpty() && key(min(i, j), max(i, j)) in worn) 5f else 1f) * (if (!foot && min(pw[i], pw[j]) < 7f) 1.3f else 1f)
                if (d + step < far[j]) { far[j] = d + step; before[j] = i; q += (far[j].toRawBits().toLong() shl 32) or j.toLong() }
            }
        }
        return Tree(far, before)
    }
    private fun back(t: Tree, to: Int): ArrayList<Int> { val l = ArrayList<Int>(); var i = to; while (i >= 0) { l += i; i = t.before[i] }; l.reverse(); return l }

    /** A way of about [len] metres that begins at the corner [a]; one that comes back to it when [round]. Null when the town is too small there. */
    fun route(a: Int, len: Float, round: Boolean, rnd: Random): SRoute? {
        val t = tree(a); val lo = if (round) len * .36f else len * .75f; val hi = if (round) len * .6f else len * 1.15f
        val may = (0 until n).filter { t.far[it] in lo..hi && hypot(px[it] - w.cx, py[it] - w.cy) < 270f }
        val far = if (may.isNotEmpty()) may[rnd.nextInt(may.size)] else (0 until n).filter { t.far[it] < hi }.maxByOrNull { t.far[it] } ?: return null
        if (t.far[far] < lo * .55f) return null
        val l = back(t, far)
        if (round) { val worn = HashSet<Long>(); for (i in 1 until l.size) worn += key(min(l[i - 1], l[i]), max(l[i - 1], l[i])); val u = tree(far, worn); if (u.far[a] < Float.MAX_VALUE) { val home = back(u, a)
            // no turning round on the spot: where only the same street leads back, one ends out there
            fun bend(i: Int, j: Int, k: Int) = abs(StreetShapes.turn(Math.toDegrees(atan2(px[j] - px[i], py[j] - py[i]).toDouble()).toFloat(), Math.toDegrees(atan2(px[k] - px[j], py[k] - py[j]).toDouble()).toFloat()))
            val all = l + home.drop(1); if ((1 until all.size - 1).none { bend(all[it - 1], all[it], all[it + 1]) > 140f }) { l.clear(); l += all } } }
        return SRoute.of(FloatArray(l.size) { px[l[it]] }, FloatArray(l.size) { py[l[it]] }, FloatArray(l.size) { pw[l[it]] })
    }
}

/** One way through the streets: its corners, how wide the street is there, and how many metres each lies from the start. */
internal class SRoute(val x: FloatArray, val y: FloatArray, val w: FloatArray) {
    val s = FloatArray(x.size).also { for (i in 1 until x.size) it[i] = it[i - 1] + hypot(x[i] - x[i - 1], y[i] - y[i - 1]) }
    val end get() = s.last()
    private fun piece(q: Float): Int { var lo = 0; var hi = x.size - 2; while (lo < hi) { val m = (lo + hi + 1) / 2; if (s[m] <= q) lo = m else hi = m - 1 }; return lo }
    /** The place [q] metres on, into [o]: x, y and which way it goes (as a step of one metre). */
    fun at(q: Float, o: FloatArray) { val i = piece(q); val l = (s[i + 1] - s[i]).coerceAtLeast(.01f); val t = ((q - s[i]) / l).coerceIn(0f, 1f); o[0] = x[i] + (x[i + 1] - x[i]) * t; o[1] = y[i] + (y[i + 1] - y[i]) * t; o[2] = (x[i + 1] - x[i]) / l; o[3] = (y[i + 1] - y[i]) / l }
    fun wide(q: Float) = w[piece(q)]
    fun head(q: Float): Float { val i = piece(q); return Math.toDegrees(atan2(x[i + 1] - x[i], y[i + 1] - y[i]).toDouble()).toFloat() }
    /** How far along somebody at [px], [py] is who was [from] metres along before. */
    fun along(px: Float, py: Float, from: Float): Float { var b = from; var bd = 1e9f; for (i in 0 until x.size - 1) { if (s[i + 1] < from - 10f || s[i] > from + 34f) continue; val dx = x[i + 1] - x[i]; val dy = y[i + 1] - y[i]; val l2 = (dx * dx + dy * dy).coerceAtLeast(.01f); val t = (((px - x[i]) * dx + (py - y[i]) * dy) / l2).coerceIn(0f, 1f); val d = hypot(px - x[i] - dx * t, py - y[i] - dy * t) + max(0f, s[i] + sqrt(l2) * t - from) * .12f; if (d < bd) { bd = d; b = s[i] + sqrt(l2) * t } }; return b }
    /** What has to be driven through: at the corners and wherever the way was straight for long. Each: x, y, heading, half its width. */
    fun gates(foot: Boolean): List<FloatArray> {
        val l = ArrayList<FloatArray>(); val o = FloatArray(4); val every = if (foot) 34f else 72f; val rest = if (foot) 16f else 34f; var last = 0f
        fun set(q: Float) { at(q, o); l += floatArrayOf(o[0], o[1], head(q), if (foot) 1.9f else (wide(q) / 2 + 1.2f).coerceIn(4.2f, 9f)); last = q }
        for (i in 1 until x.size) {
            while (s[i] - last > every && end - last > every * 1.4f) set(last + every)
            if (i < x.size - 1 && end - s[i] > rest) { val a = StreetShapes.turn(head((s[i] - .1f).coerceAtLeast(0f)), head(s[i] + .1f)); val q = min(end, s[i] + (if (foot) 3f else 7f)); if (abs(a) > 34f && q - last > rest) set(q) }
        }
        set(end - .2f); return l
    }
    companion object {
        /** Corners that lie on one another are one. */
        fun of(x: FloatArray, y: FloatArray, w: FloatArray): SRoute? { val k = x.indices.filter { it == 0 || hypot(x[it] - x[it - 1], y[it] - y[it - 1]) > .3f }; return if (k.size < 3) null else SRoute(FloatArray(k.size) { x[k[it]] }, FloatArray(k.size) { y[k[it]] }, FloatArray(k.size) { w[k[it]] }) }
    }
}
