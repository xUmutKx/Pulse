package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** One way a line runs: its track in metres of the town, its stops along it, and from where to where it lies under the ground. */
internal class STrack(val p: FloatArray, stops: FloatArray, val names: List<String>, under: FloatArray) {
    private val cum = FloatArray(p.size / 2).also { c -> for (i in 1 until c.size) c[i] = c[i - 1] + hypot(p[i * 2] - p[i * 2 - 2], p[i * 2 + 1] - p[i * 2 - 1]) }
    val len = cum.last()
    /** The stops as metres along the track, the track's own length being the measure. */
    val stops = FloatArray(stops.size) { stops[it] * len / stops.last().coerceAtLeast(1f) }
    private val under = FloatArray(under.size) { under[it] * len / stops.last().coerceAtLeast(1f) }
    private var hint = 0

    /** Where the track is [s] metres on, and which way it goes there. */
    fun at(s0: Float, o: FloatArray) {
        val s = s0.coerceIn(0f, len); var i = hint.coerceIn(0, cum.size - 2)
        if (s < cum[i] || s > cum[i + 1]) { var a = 0; var b = cum.size - 1; while (b - a > 1) { val m = (a + b) / 2; if (cum[m] <= s) a = m else b = m }; i = a; hint = i }
        val l = (cum[i + 1] - cum[i]).coerceAtLeast(1e-3f); val t = (s - cum[i]) / l; val dx = p[i * 2 + 2] - p[i * 2]; val dy = p[i * 2 + 3] - p[i * 2 + 1]
        o[0] = p[i * 2] + dx * t; o[1] = p[i * 2 + 1] + dy * t; o[2] = Math.toDegrees(atan2(dx, dy).toDouble()).toFloat()
        // past an end it goes straight on
        if (s0 != s) { o[0] += dx / l * (s0 - s); o[1] += dy / l * (s0 - s) }
    }
    /** The stretches under the ground as one meets them the other way round. */
    fun mirrored() = FloatArray(under.size) { len - under[under.size - 1 - it] }
    fun sunk(s: Float): Boolean { var i = 0; while (i < under.size) { if (s >= under[i] - 1f && s <= under[i + 1] + 1f) return true; i += 2 }; return false }
    /** How far the track is from a place, and where along it. */
    fun near(x: Float, y: Float, o: FloatArray? = null): Float { var b = 1e18f; var bs = 0f
        for (i in 0 until cum.size - 1) { val dx = p[i * 2 + 2] - p[i * 2]; val dy = p[i * 2 + 3] - p[i * 2 + 1]; val q = dx * dx + dy * dy; val t = if (q < 1e-6f) 0f else (((x - p[i * 2]) * dx + (y - p[i * 2 + 1]) * dy) / q).coerceIn(0f, 1f); val ex = x - p[i * 2] - dx * t; val ey = y - p[i * 2 + 1] - dy * t; val d = ex * ex + ey * ey; if (d < b) { b = d; bs = cum[i] + sqrt(q) * t } }
        o?.set(0, bs); return sqrt(b) }
    val box = floatArrayOf(1e9f, 1e9f, -1e9f, -1e9f).also { b -> for (i in 0 until p.size / 2) { b[0] = min(b[0], p[i * 2]); b[1] = min(b[1], p[i * 2 + 1]); b[2] = max(b[2], p[i * 2]); b[3] = max(b[3], p[i * 2 + 1]) } }
    fun within(x: Float, y: Float, r: Float) = x > box[0] - r && x < box[2] + r && y > box[1] - r && y < box[3] + r
}

/** Where one vehicle of a line is now. */
internal class SRun(val way: SWay, val k: Int) {
    /** 0 on its way out, 1 on its way back; metres along that way; metres a second. */
    var dir = 0; var s = 0f; var v = 0f
    /** The stop it stands at (-1: under way), how long it still stands, the next stop and how long until it is there. */
    var stop = -1; var left = 0f; var next = 0; var eta = 0f
    val track get() = way.dir(dir)
    /** How far its doors are open. */
    val door: Float get() = if (stop < 0) 0f else min(1f, min((way.rest(stop, dir) - left) / 1.4f, (left - 1.2f) / 1.4f)).coerceIn(0f, 1f)
}

/** A line: where each of its vehicles is comes from the clock alone, as a timetable would have it. These are not live positions. */
internal class SWay(val kind: Int, val ref: String, val name: String, val color: Int, val go: STrack, back: STrack?) {
    val back: STrack = back ?: STrack(FloatArray(go.p.size) { i -> go.p[go.p.size - 2 - i / 2 * 2 + i % 2] }, FloatArray(go.stops.size) { go.len - go.stops[go.stops.size - 1 - it] }, go.names.reversed(), go.mirrored())
    fun dir(d: Int) = if (d == 0) go else back
    val sea get() = kind >= FERRY; val rail get() = kind < FERRY; val top = TOP[kind]; private val pull = PULL[kind]; private val wait = REST[kind]
    private val n0 = go.stops.size; private val n1 = this.back.stops.size
    private val legs = n0 + n1 - 2
    /** When each leg begins (with the rest at its stop) and how long it runs. */
    private val from = DoubleArray(legs + 1); private val runs = FloatArray(legs)
    init { for (i in 0 until legs) { runs[i] = time(length(i)); from[i + 1] = from[i] + rest(stopOf(i), dirOf(i)) + runs[i] } }
    private fun dirOf(i: Int) = if (i < n0 - 1) 0 else 1
    private fun stopOf(i: Int) = if (i < n0 - 1) i else i - (n0 - 1)
    private fun length(i: Int) = dir(dirOf(i)).stops.let { it[stopOf(i) + 1] - it[stopOf(i)] }
    /** At its ends a vehicle rests longer, before it turns back. */
    fun rest(stop: Int, dir: Int) = if (stop == 0) wait * 1.6f else wait
    private fun time(d: Float): Float = if (d < top * top / pull) 2f * sqrt(d / pull) else d / top + top / pull
    /** One round, there and back. */
    val round = from[legs]
    val count = if (kind == SHIP) 0 else max(1, (round / GAP[kind]).toInt()).coerceAtMost(if (sea) 4 else 40)
    val runs2 = Array(count) { SRun(this, it) }; private val shift = DoubleArray(count); private val seed = StreetShapes.mix(name.hashCode(), ref.hashCode()) % 100_000

    private fun phase(k: Int, clock: Double): Double { val t = (clock + seed + shift[k] + round * k / count) % round; return if (t < 0) t + round else t }
    /** Puts [r] where the clock says it is. */
    fun set(r: SRun, clock: Double) { val t = phase(r.k, clock); var a = 0; var b = legs; while (b - a > 1) { val m = (a + b) / 2; if (from[m] <= t) a = m else b = m }
        val d = dirOf(a); val st = stopOf(a); val rest = rest(st, d); val q = (t - from[a]).toFloat(); val tr = dir(d); r.dir = d
        if (q < rest) { r.stop = st; r.left = rest - q; r.s = tr.stops[st]; r.v = 0f; r.next = st; r.eta = 0f; return }
        r.stop = -1; r.left = 0f; val u = q - rest; val l = length(a); val all = runs[a]; val top = min(top, sqrt(l * pull)); val up = top / pull
        r.v = if (u < up) pull * u else if (u > all - up) pull * (all - u) else top
        r.s = tr.stops[st] + when { u < up -> pull * u * u / 2; u > all - up -> l - pull * (all - u) * (all - u) / 2; else -> top * up / 2 + top * (u - up) }; r.next = st + 1; r.eta = all - u }
    fun step(clock: Double) { for (r in runs2) set(r, clock) }
    /** How many seconds until vehicle [k] comes to stand at [stop] going [dir]; 0 while it stands there. */
    fun until(k: Int, dir: Int, stop: Int, clock: Double): Float { val t = phase(k, clock); val last = stop == dir(dir).stops.size - 1
        // the last stop of a way is the first of the other
        val i = if (last) (if (dir == 0) n0 - 1 else 0) else if (dir == 0) stop else n0 - 1 + stop; val a = from[i % legs]; val rest = rest(stopOf(i % legs), dirOf(i % legs)); val d = a - t; return if (d <= 0 && -d < rest) 0f else (if (d < 0) d + round else d).toFloat() }
    /** The vehicle that comes there next, and when. */
    fun soonest(dir: Int, stop: Int, clock: Double): Pair<SRun, Float> { var b = runs2[0]; var bt = Float.MAX_VALUE; for (r in runs2) { val t = until(r.k, dir, stop, clock); if (t < bt) { bt = t; b = r } }; return b to bt }
    /** Lets time run on by [by] seconds for one vehicle, so it is there sooner. */
    fun hurry(k: Int, by: Double) { shift[k] = (shift[k] + by) % round }
    fun near(x: Float, y: Float, r: Float) = go.within(x, y, r) && go.near(x, y) < r || back.within(x, y, r) && back.near(x, y) < r

    companion object {
        const val METRO = 0; const val TRAIN = 1; const val TRAM = 2; const val OLD = 3; const val CABLE = 4; const val FERRY = 5; const val MOTOR = 6; const val CARS = 7; const val SHIP = 8
        private val TOP = floatArrayOf(19f, 25f, 11f, 3.6f, 9f, 7f, 7.8f, 6.6f, 5.5f); private val PULL = floatArrayOf(1f, .8f, .9f, .5f, .7f, .22f, .35f, .2f, .1f); private val REST = floatArrayOf(21f, 26f, 17f, 20f, 40f, 48f, 34f, 60f, 0f); private val GAP = floatArrayOf(240f, 420f, 300f, 420f, 600f, 900f, 700f, 900f, 1f)
        fun kind(k: String) = when (k) { "metro" -> METRO; "train" -> TRAIN; "tram" -> TRAM; "nostalgic" -> OLD; "funicular" -> CABLE; "ferry" -> FERRY; "motor" -> MOTOR; "car ferry" -> CARS; else -> -1 }
    }
}

/** A stop near the player: of which line and which way, and where one gets on. */
internal class SHalt(val way: SWay, val dir: Int, val stop: Int, val x: Float, val y: Float, val head: Float, val name: String, val sunk: Boolean)
/** A way down to a station under the ground: where it stands in the street and which way it opens. */
internal class SMouth(val x: Float, val y: Float, val halts: List<SHalt>) { var px = x; var py = y; var head = 0f; var ready = false; /** No free place was found for its house. */ var none = false }

/**
 * The lines round a place: metro, city rail, trams, funiculars and ferries, with their stops and the stations' entrances (map3d/lines.txt, made from
 * OpenStreetMap by scripts/streetlines.py). Everything here is plain reckoning, so it can be tried on a desk.
 */
internal class SLines(text: String, lat0: Double, lon0: Double) {
    private val kx = 111320.0 * cos(Math.toRadians(lat0)); private val ky = 110540.0
    val ways: List<SWay>; private val mouths: FloatArray
    init { val w = ArrayList<SWay>(); var e = FloatArray(0)
        for (l in text.lineSequence()) { val f = l.split('\t'); if (f.size < 2) continue
            fun line(t: String): FloatArray { val o = open(t); return FloatArray(o.size) { i -> if (i % 2 == 0) ((o[i + 1] - lon0) * kx).toFloat() else ((o[i - 1] - lat0) * ky).toFloat() } }
            if (f[0] == "E") { val a = line(f[1]); var n = 0; val b = FloatArray(a.size); for (i in 0 until a.size / 2) if (abs(a[i * 2]) < FAR && abs(a[i * 2 + 1]) < FAR) { b[n++] = a[i * 2]; b[n++] = a[i * 2 + 1] }; e = b.copyOf(n); continue }
            val kind = SWay.kind(f[0]); if (kind < 0 || f.size < 7) continue
            fun track(i: Int): STrack? { val st = f[i].split(';').map { it.split(',') }; val p = line(f[i + 1]); if (p.size < 4 || st.size < 2) return null; if ((0 until p.size / 2).none { abs(p[it * 2]) < FAR && abs(p[it * 2 + 1]) < FAR }) return null
                return STrack(p, FloatArray(st.size) { st[it][0].toFloat() }, st.map { it.getOrElse(1) { "" } }, f[i + 2].split(',').filter { '-' in it }.flatMap { q -> q.split('-').map { it.toFloat() } }.toFloatArray()) }
            val go = track(4) ?: continue; w += SWay(kind, f[1], f[2], f[3].toInt(16), go, if (f.size >= 10) track(7) else null) }
        ways = w; mouths = e }

    /** The lines that pass near by. */
    var near: List<SWay> = emptyList(); private set
    var halts: List<SHalt> = emptyList(); private set
    var doors: List<SMouth> = emptyList(); private set
    private var ax = 1e9f; private var ay = 0f; private val o = FloatArray(3)
    /** Looks again for what is near, once the player has gone some way. True when it is not the same as before. */
    fun around(x: Float, y: Float): Boolean { if (hypot(x - ax, y - ay) < 60f) return false; ax = x; ay = y; near = ways.filter { it.near(x, y, if (it.sea) 1900f else 700f) }
        val l = ArrayList<SHalt>(); for (w in near) for (d in 0..1) { val t = w.dir(d); for (i in t.stops.indices) { t.at(t.stops[i], o); if (hypot(o[0] - x, o[1] - y) < 620f) l += SHalt(w, d, i, o[0], o[1], o[2], t.names[i], w.rail && t.sunk(t.stops[i])) } }
        halts = l; doors = mouths(l); return true }
    /** The entrances of the stations under the ground: each line its nearest, those left over to the line nearest them; a station the map has none for gets one by its middle. */
    private fun mouths(l: List<SHalt>): List<SMouth> { val st = l.filter { it.sunk && it.dir == 0 }; if (st.isEmpty()) return emptyList(); val out = ArrayList<SMouth>(); val free = ArrayList<FloatArray>()
        for (i in 0 until mouths.size / 2) { val x = mouths[i * 2]; val y = mouths[i * 2 + 1]; if (st.any { hypot(it.x - x, it.y - y) < REACH }) free += floatArrayOf(x, y) }
        fun make(x: Float, y: Float, h: SHalt) { out += SMouth(x, y, (listOf(h) + st.filter { it !== h && hypot(it.x - h.x, it.y - h.y) < REACH }.sortedBy { hypot(it.x - h.x, it.y - h.y) }).distinctBy { it.way }) }
        for (h in st) { val q = free.minByOrNull { hypot(it[0] - h.x, it[1] - h.y) }?.takeIf { hypot(it[0] - h.x, it[1] - h.y) < REACH }; if (q != null) { free.remove(q); make(q[0], q[1], h) } else { val a = (h.head + 90f) * PI.toFloat() / 180f; make(h.x + sin(a) * 24f, h.y + cos(a) * 24f, h) } }
        for (q in free) { if (out.any { hypot(it.x - q[0], it.y - q[1]) < 18f }) continue; make(q[0], q[1], st.minByOrNull { hypot(it.x - q[0], it.y - q[1]) } ?: continue) }
        return out }

    /** The trams' ways through the streets round a place, cut to what lies near. */
    fun tracks(x: Float, y: Float, r: Float): List<FloatArray> { val out = ArrayList<FloatArray>(); val q = FloatArray(3); val g = FloatArray(1); for (w in ways) if (w.kind == SWay.OLD || w.kind == SWay.TRAM) for (d in 0..1) { val t = w.dir(d); if (!t.within(x, y, r) || t.near(x, y, g) > r) continue; var s = maxOf(0f, g[0] - r * 1.5f); val end = min(t.len, g[0] + r * 1.5f); val p = ArrayList<Float>(); while (s < end) { if (!t.sunk(s)) { t.at(s, q); p += q[0]; p += q[1] }; s += 6f }; if (p.size >= 4) out += p.toFloatArray() }; return out }

    companion object { private const val FAR = 45_000f; private const val REACH = 260f
        /** The track packed as a polyline: latitude and longitude in turn. */
        fun open(t: String): DoubleArray { val o = DoubleArray(t.length); var n = 0; var i = 0; val v = IntArray(2); var a = 0; while (i < t.length) { var r = 0; var s = 0; while (true) { val b = t[i++].code - 63; r = r or ((b and 31) shl s); s += 5; if (b < 32 || i >= t.length) break }; v[a] += if (r and 1 != 0) (r shr 1).inv() else r shr 1; o[n++] = v[a] / 1e6; a = 1 - a }; return o.copyOf(n / 2 * 2) }
    }
}

// ------------------------------------------------------------ where a boat lies

/** How a boat comes to lie at a pier: where its middle is, which way it points, and the gangway from the quay to its side. */
internal class SBerth(val x: Float, val y: Float, val head: Float, val lx: Float, val ly: Float, /** It lies with its bow to the quay. */ val bow: Boolean, /** Where the gangway meets the boat, in the boat's own measure. */ val gx: Float, val gy: Float) {
    companion object {
        /** Finds a place for a boat [hl] by [hw] (half its length and width) where its track ends at [x],[y] coming from [from] degrees; [wet] tells water from land, null where nobody knows yet. */
        fun find(x: Float, y: Float, from: Float, hl: Float, hw: Float, wet: (Float, Float) -> Boolean): SBerth? {
            var bd = 1e9f; var qx = 0f; var qy = 0f
            // the nearest dry ground one can step on
            var r = 0f; while (r < 70f && bd > 1e8f) { val n = max(1, (r * 2.2f).toInt()); for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n; val px = x + cos(a) * r; val py = y + sin(a) * r; if (!wet(px, py) && !wet(px + cos(a) * 1.2f, py + sin(a) * 1.2f)) { val d = r + (if (cos(a) * sin(from * RAD) + sin(a) * cos(from * RAD) < 0) .6f else 0f); if (d < bd) { bd = d; qx = px; qy = py } } }; r += 1.2f }
            if (bd > 1e8f) return null
            // which way the open water lies from there
            var nx = 0f; var ny = 0f; for (i in 0 until 32) for (d in floatArrayOf(6f, 14f, 26f, 44f)) { val a = i * 2 * PI.toFloat() / 32; if (wet(qx + cos(a) * d, qy + sin(a) * d)) { nx += cos(a); ny += sin(a) } }
            if (hypot(nx, ny) < 4f) { nx = -sin(from * RAD); ny = -cos(from * RAD) }; val l = hypot(nx, ny); nx /= l; ny /= l
            var best: SBerth? = null; var bs = 1e9f
            fun dry(cx: Float, cy: Float, h: Float): Int { var n = 0; val s = sin(h * RAD); val c = cos(h * RAD); for (i in -5..5) for (e in -1..1) if (!wet(cx + s * hl * i / 5 + c * hw * e, cy + c * hl * i / 5 - s * hw * e)) n++; return n }
            for (turn in intArrayOf(0, 15, -15, 30, -30, 45, -45, 65, -65)) { val a = turn * RAD; val ux = nx * cos(a) - ny * sin(a); val uy = nx * sin(a) + ny * cos(a); val out = Math.toDegrees(atan2(ux, uy).toDouble()).toFloat()
                for (gap in floatArrayOf(1.6f, 4f, 8f, 13f)) for (way in 0..2) { val bow = way == 2; val h = if (bow) out + 180f else out + (if (way == 0) 90f else -90f); val o = (if (bow) hl else hw) + gap
                    val cx = qx + ux * o; val cy = qy + uy * o; val n = dry(cx, cy, h); val turnBy = abs(StreetShapes.turn(from, h)); val score = n * 6f + gap * .8f + abs(turn) * .08f + turnBy * .03f + (if (bow) 5f else 0f)
                    if (score < bs) { bs = score; best = SBerth(cx, cy, h, qx, qy, bow, if (bow) 0f else if (way == 0) hw else -hw, if (bow) hl else 0f) } } }
            return best?.takeIf { bs < 60f } }
        private const val RAD = PI.toFloat() / 180f
    }
}

/** Takes a boat from its track to its berth and back out: a curve that leaves the one the way it runs and meets the other the way the boat lies. */
internal object SPilot {
    const val REACH = 190f
    /** [o] is a place on the track and its heading; [d] how far it still is from the stop along the track; [leaving] once it sails away. The place where the track enters the curve is [px],[py],[ph]. */
    fun steer(b: SBerth, d: Float, leaving: Boolean, px: Float, py: Float, ph: Float, reach: Float, o: FloatArray) {
        val t = (1f - d / reach).coerceIn(0f, 1f); val side = leaving
        // a boat with its bow to the quay goes out backwards and turns off it
        val into = if (side) (if (b.bow) b.head else b.head + 180f) else b.head
        val hp = if (side) ph + 180f else ph; val m = reach * .9f
        val t2 = t * t; val t3 = t2 * t; val a = 2 * t3 - 3 * t2 + 1; val c = t3 - 2 * t2 + t; val e = -2 * t3 + 3 * t2; val f = t3 - t2
        val x0 = sin(hp * R) * m; val y0 = cos(hp * R) * m; val x1 = sin(into * R) * m * .7f; val y1 = cos(into * R) * m * .7f
        o[0] = a * px + c * x0 + e * b.x + f * x1; o[1] = a * py + c * y0 + e * b.y + f * y1
        val a1 = 6 * t2 - 6 * t; val c1 = 3 * t2 - 4 * t + 1; val e1 = -a1; val f1 = 3 * t2 - 2 * t; val dx = a1 * px + c1 * x0 + e1 * b.x + f1 * x1; val dy = a1 * py + c1 * y0 + e1 * b.y + f1 * y1
        val h = if (hypot(dx, dy) < 1e-3f) into else Math.toDegrees(atan2(dx, dy).toDouble()).toFloat()
        o[2] = if (!side) h else if (!b.bow) h + 180f else { val q = ((1f - t - .3f) / .6f).coerceIn(0f, 1f); val w = q * q * (3 - 2 * q); h + 180f * w } }
    private const val R = PI.toFloat() / 180f
}
