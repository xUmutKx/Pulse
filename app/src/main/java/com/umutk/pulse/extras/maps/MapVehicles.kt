package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where a live vehicle stands on its line and which way it points. The operator's service often sends no direction at all for a bus on the road
 * (every such bus used to point north, across its street), and a GPS direction swings about at a stop: the road under the bus is what tells.
 * The point is moved onto the line's road and the vehicle lies along it; the reported direction, else the way it moved between its last places,
 * else the road that is nearest, only tells which of the two ways along the road it drives. Far from its line a vehicle keeps its own direction.
 */
object OnLine {
    /** A place on a road in metres driven, so that every car of a long vehicle can be put on the road by itself. */
    class Spot(val lat: Double, val lon: Double, val heading: Float, val sure: Boolean, private val track: Track?, private val along: Double, private val back: Boolean, private val right: Double) {
        /** The point [f] metres ahead of the vehicle's middle (behind it when negative), as latitude, longitude, heading. */
        fun ahead(f: Double): Triple<Double, Double, Double> {
            if (track == null) { val a = Math.toRadians(heading.toDouble())
                return Triple(lat + cos(a) * f / KY, lon + sin(a) * f / kx(lat), heading.toDouble()) }
            return track.at(along + if (back) -f else f, back, right)
        }
    }

    /** One way of a line as a road: its points ([lon, lat]) and the metres driven up to each. */
    class Track(val path: List<DoubleArray>) {
        val cum = DoubleArray(path.size).also { c -> for (i in 1 until path.size) c[i] = c[i - 1] + Tekulas.m(path[i - 1][1], path[i - 1][0], path[i][1], path[i][0]) }
        private fun raw(s: Double): DoubleArray {
            val i = java.util.Arrays.binarySearch(cum, s).let { if (it >= 0) it else -it - 2 }.coerceIn(0, path.size - 2)
            val len = cum[i + 1] - cum[i]; val t = if (len <= 0) 0.0 else ((s - cum[i]) / len).coerceIn(0.0, 1.0)
            return doubleArrayOf(path[i][1] + (path[i + 1][1] - path[i][1]) * t, path[i][0] + (path[i + 1][0] - path[i][0]) * t)
        }
        /** The road's bearing at [s] metres, taken over a bus's own wheelbase so a small kink does not turn it. */
        fun bearing(s: Double): Double {
            var r = 4.0
            while (r < 40) { val a = raw(maxOf(0.0, s - r)); val b = raw(minOf(cum.last(), s + r))
                if (Tekulas.m(a[0], a[1], b[0], b[1]) > 1.5) return bear(a[0], a[1], b[0], b[1]); r *= 2 }
            return 0.0
        }
        fun at(s: Double, back: Boolean, right: Double): Triple<Double, Double, Double> {
            val q = s.coerceIn(0.0, cum.last()); val p = raw(q); val h = (bearing(q) + if (back) 180.0 else 0.0) % 360
            // past either end of the road the way goes straight on
            val over = abs(s - q); val a = Math.toRadians(h); val fwd = if (over == 0.0) 0.0 else if ((s > q) != back) over else -over
            val e = sin(a) * fwd + cos(a) * right; val n = cos(a) * fwd - sin(a) * right
            return Triple(p[0] + n / KY, p[1] + e / kx(p[0]), h)
        }
    }

    private const val KY = 110540.0
    private fun kx(lat: Double) = cos(Math.toRadians(lat)) * 111320.0
    fun bear(aLat: Double, aLon: Double, bLat: Double, bLon: Double) = (Math.toDegrees(atan2((bLon - aLon) * kx(aLat), (bLat - aLat) * KY)) + 360) % 360
    fun turn(a: Double, b: Double): Double { val d = abs(a - b) % 360; return if (d > 180) 360 - d else d }

    private class Seen(val lat: Double, val lon: Double, val heading: Double?, val way: Int)
    private val seen = java.util.concurrent.ConcurrentHashMap<String, Seen>()
    private val tracks = java.util.Collections.synchronizedMap(object : LinkedHashMap<List<DoubleArray>, Track>(16, .75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<List<DoubleArray>, Track>?) = size > 400
    })
    // the lists are kept by their operator's object: the same list is the same road
    private fun track(p: List<DoubleArray>): Track = tracks.getOrPut(p) { Track(p) }

    /** How far from its line a vehicle still counts as on it. */
    private const val REACH = 70.0

    /** Where [v] is drawn, on one of the ways [paths] of its line. */
    fun place(v: Tekulas.Vehicle, paths: List<List<DoubleArray>>): Spot {
        val was = seen[v.plate]
        val moved = was != null && Tekulas.m(was.lat, was.lon, v.lat, v.lon) > 12
        // a bus standing at a stop drifts by a few metres: only a real move tells the direction
        val move = if (moved && Tekulas.m(was!!.lat, was.lon, v.lat, v.lon) < 3000) bear(was.lat, was.lon, v.lat, v.lon) else was?.heading
        val ref = if (v.known && (v.speed > 3 || move == null)) v.heading.toDouble() else move ?: if (v.known) v.heading.toDouble() else null
        val lx = kx(v.lat)
        var best = Double.MAX_VALUE; var bw = -1; var bs = 0.0; var flip = false
        for ((w, p) in paths.withIndex()) {
            if (p.size < 2) continue
            val tr = track(p)
            for (i in 0 until p.size - 1) {
                val ax = (p[i][0] - v.lon) * lx; val ay = (p[i][1] - v.lat) * KY; val bx = (p[i + 1][0] - v.lon) * lx; val by = (p[i + 1][1] - v.lat) * KY
                if (minOf(ax, bx) > REACH || maxOf(ax, bx) < -REACH || minOf(ay, by) > REACH || maxOf(ay, by) < -REACH) continue
                val dx = bx - ax; val dy = by - ay; val len = dx * dx + dy * dy; if (len == 0.0) continue
                val t = (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0)
                val d = sqrt((ax + t * dx) * (ax + t * dx) + (ay + t * dy) * (ay + t * dy)); if (d > REACH) continue
                // the nearest road, driven the way the bus goes: a road that runs the other way counts as far off
                val off = if (ref == null) 0.0 else turn(ref, (Math.toDegrees(atan2(dx, dy)) + 360) % 360)
                // no way of the line runs the bus's way here (only one is known): it still lies along this road, turned round
                val back = off > 125
                val cost = d + (if (back) 45.0 + (180 - off) * .5 else off * .5) + if (ref == null && was != null && was.way >= 0 && was.way != w) 15.0 else 0.0
                if (cost < best) { best = cost; bw = w; bs = tr.cum[i] + sqrt(len) * t; flip = back }
            }
        }
        if (bw < 0) {
            if (was == null || moved) keep(v, Seen(v.lat, v.lon, move, -1))
            return Spot(v.lat, v.lon, (ref ?: 0.0).toFloat(), ref != null, null, 0.0, false, 0.0)
        }
        if (was == null || moved || was.way != bw) keep(v, Seen(if (was == null || moved) v.lat else was.lat, if (was == null || moved) v.lon else was.lon, move, bw))
        val tr = track(paths[bw]); val c = tr.at(bs, flip, 0.0)
        // both ways drawn on one middle line: the vehicle keeps to its right-hand lane
        val shared = flip || paths.withIndex().any { (w, p) -> w != bw && against(p, c, lx) }
        val lane = if (shared) 1.9 else 0.0
        val at = tr.at(bs, flip, lane)
        return Spot(at.first, at.second, at.third.toFloat(), true, tr, bs, flip, lane)
    }

    private fun keep(v: Tekulas.Vehicle, s: Seen) { if (v.plate.isNotBlank()) { if (seen.size > 3000) seen.clear(); seen[v.plate] = s } }

    /** True when [p] runs the other way within 3 m of [c]. */
    private fun against(p: List<DoubleArray>, c: Triple<Double, Double, Double>, lx: Double): Boolean {
        for (i in 0 until p.size - 1) {
            val ax = (p[i][0] - c.second) * lx; val ay = (p[i][1] - c.first) * KY; val bx = (p[i + 1][0] - c.second) * lx; val by = (p[i + 1][1] - c.first) * KY
            if (minOf(ax, bx) > 3 || maxOf(ax, bx) < -3 || minOf(ay, by) > 3 || maxOf(ay, by) < -3) continue
            val dx = bx - ax; val dy = by - ay; val len = dx * dx + dy * dy; if (len == 0.0) continue
            val t = (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0)
            if (sqrt((ax + t * dx) * (ax + t * dx) + (ay + t * dy) * (ay + t * dy)) < 3 && turn(c.third, (Math.toDegrees(atan2(dx, dy)) + 360) % 360) > 150) return true
        }
        return false
    }
}

/**
 * The vehicles of the 3D map, each kind with its own shape, in metres and at its real size: a low-floor city bus with big windows, doors on the kerb
 * side and its line's sign, the long metrobus that bends in the middle, a minibus, a tram or metro train of several cars that follows the bend
 * of the rails, a ferry with its decks and funnel.
 */
object VehicleShapes {
    private class Box(val poly: List<Pair<Double, Double>>, val base: Double, val top: Double, val col: String)
    private const val GLASS = "#16202A"
    private const val PANE = "#2C4152"
    private const val TYRE = "#15181B"

    private fun rect(f0: Double, f1: Double, r0: Double, r1: Double, b: Double, h: Double, c: String) = Box(listOf(f0 to r0, f1 to r0, f1 to r1, f0 to r1), b, h, c)
    /** A body outline with its nose (and its tail) cut at the corners. */
    private fun hull(f0: Double, f1: Double, w: Double, nose: Double, tail: Double) = listOf(f1 - nose to -w, f1 to -w + nose * .8, f1 to w - nose * .8, f1 - nose to w, f0 + tail to w, f0 to w - tail * .8, f0 to -w + tail * .8, f0 + tail to -w)

    private fun bus(l: Double, w: Double, body: String, first: Boolean, last: Boolean): List<Box> {
        val h = l / 2; val o = ArrayList<Box>(); val nose = if (first) .45 else .05; val tail = if (last) .25 else .05
        for (f in if (first && last) listOf(h - 2.6, -h + 3.1) else listOf(if (first) h - 2.6 else -h + 2.4)) for (r in listOf(-w + .12, w - .12)) o += rect(f - .5, f + .5, r - .16, r + .16, 0.0, .95, TYRE)
        o += Box(hull(-h, h, w, nose, tail), .28, 1.05, body)                                     // the low floor
        o += Box(hull(-h + .04, h - .04, w - .04, nose, tail), 1.05, 2.45, GLASS)                 // the band of glass all round
        // the posts between the big windows, and the doors on the right
        var f = -h + 1.1; while (f < h - 1.6) { o += rect(f - .07, f + .07, -w, -w + .1, 1.05, 2.45, body); o += rect(f - .07, f + .07, w - .1, w, 1.05, 2.45, body); f += 1.75 }
        for (d in if (first && last) listOf(h - 1.25, -.4) else listOf(if (first) h - 1.25 else 0.0)) o += rect(d - .62, d + .62, w - .03, w + .05, .32, 2.4, PANE)
        o += Box(hull(-h, h, w, nose, tail), 2.45, 2.85, body)
        o += Box(hull(-h + .15, h - .2, w - .12, nose, tail), 2.85, 2.98, "#EEF2F4")              // the roof
        o += rect(-h + 1.2, -h + 3.6, -.7, .7, 2.98, 3.22, "#C9D1D6"); if (first) o += rect(h - 4.4, h - 2.4, -.7, .7, 2.98, 3.2, "#C9D1D6")
        if (first) { o += rect(h - .02, h + .05, -w + .45, w - .45, 2.5, 2.8, "#FFB21A")          // the sign with the line
            for (r in listOf(-w + .3, w - .55)) o += rect(h - .02, h + .04, r, r + .28, .6, .85, "#FFF7DC")
            for (r in listOf(-w - .28, w + .06)) o += rect(h - .5, h - .3, r, r + .22, 1.7, 2.3, TYRE) }   // the mirrors
        if (last) for (r in listOf(-w + .1, w - .35)) o += rect(-h - .04, -h + .02, r, r + .25, .7, 1.1, "#E02B2B")
        return o
    }

    private fun mini(body: String): List<Box> {
        val o = ArrayList<Box>(); val h = 3.4; val w = 1.0
        for (f in listOf(h - 1.3, -h + 1.4)) for (r in listOf(-w + .1, w - .1)) o += rect(f - .38, f + .38, r - .13, r + .13, 0.0, .74, TYRE)
        o += Box(hull(-h, h, w, .4, .15), .35, 1.2, body)
        o += rect(h - .95, h - .05, -w + .12, w - .12, 1.2, 1.32, body)                            // the short bonnet
        o += Box(hull(-h + .05, h - .8, w - .05, .3, .1), 1.2, 2.05, GLASS)
        for (f in listOf(-h + .15, -1.7, -.2, 1.2)) { o += rect(f, f + .13, -w, -w + .1, 1.2, 2.05, body); o += rect(f, f + .13, w - .1, w, 1.2, 2.05, body) }
        o += rect(.2, 1.15, w - .03, w + .04, .4, 2.0, PANE)
        o += Box(hull(-h, h - .95, w, .3, .15), 2.05, 2.35, body); o += rect(-.9, .7, -.5, .5, 2.35, 2.5, "#D5DBDF")
        o += rect(h - 1.35, h - 1.1, -.55, .55, 2.35, 2.6, "#FFB21A")
        for (r in listOf(-w + .1, w - .35)) o += rect(h - .02, h + .04, r, r + .25, .7, .95, "#FFF7DC")
        for (r in listOf(-w + .05, w - .25)) o += rect(-h - .04, -h + .02, r, r + .2, .8, 1.2, "#E02B2B")
        return o
    }

    private fun railCar(l: Double, w: Double, body: String, first: Boolean, last: Boolean): List<Box> {
        val h = l / 2; val o = ArrayList<Box>(); val n = if (first) 1.1 else .1; val t = if (last) 1.1 else .1
        for (f in listOf(h - 2.2, -h + 2.2)) o += rect(f - 1.0, f + 1.0, -w + .15, w - .15, .05, .5, TYRE)
        o += Box(hull(-h, h, w, n, t), .35, 1.2, "#EDF0F2"); o += Box(hull(-h, h, w + .01, n, t), 1.2, 1.45, body)
        o += Box(hull(-h + .05, h - .05, w - .05, n, t), 1.45, 2.7, GLASS)
        var f = -h + 1.4; while (f < h - 1.0) { for (r in listOf(-w to -w + .1, w - .1 to w)) o += rect(f - .55, f + .55, r.first - .02, r.second + .02, .45, 2.65, body); f += 3.1 }
        o += Box(hull(-h, h, w, n, t), 2.7, 3.2, "#EDF0F2"); o += rect(-h + 2.0, h - 2.0, -.6, .6, 3.2, 3.45, "#B9C2C8")
        return o
    }

    private fun ship(): List<Box> {
        val o = ArrayList<Box>(); val h = 29.0; val w = 5.2
        fun deck(a: Double, b: Double, r: Double, n: Double) = listOf(b - n to -r, b - n * .35 to -r * .62, b to 0.0, b - n * .35 to r * .62, b - n to r, a + 3.0 to r, a to r * .7, a to -r * .7, a + 3.0 to -r)
        o += Box(deck(-h, h, w, 12.0), 0.0, 2.4, "#F6F7F8"); o += Box(deck(-h + .2, h - .2, w + .06, 12.0), .9, 1.3, "#C8272D")
        o += Box(deck(-h + 3, h - 9, w - .5, 6.0), 2.4, 4.7, GLASS); o += Box(deck(-h + 2, h - 8, w - .2, 6.0), 4.7, 5.0, "#F6F7F8")
        o += Box(deck(-h + 6, h - 14, w - 1.1, 4.0), 5.0, 7.1, GLASS); o += Box(deck(-h + 5, h - 13, w - .8, 4.0), 7.1, 7.4, "#F6F7F8")
        o += rect(h - 21.0, h - 16.5, -2.4, 2.4, 7.4, 9.5, "#F6F7F8"); o += rect(h - 17.0, h - 16.3, -2.1, 2.1, 8.2, 9.2, GLASS)   // the bridge
        o += rect(-3.6, -.6, -1.2, 1.2, 7.4, 11.6, "#F2B705"); o += rect(-3.7, -.5, -1.3, 1.3, 11.0, 11.9, "#1B1B1F")            // the funnel
        for (r in listOf(-w + .3, w - .9)) for (f in listOf(-16.0, -10.0)) o += rect(f, f + 3.6, r, r + .6, 5.4, 6.4, "#F47B20")
        return o
    }

    /** The cars of a vehicle: their middle in metres along the way, and their boxes. */
    private fun cars(kind: String, body: String): List<Pair<Double, List<Box>>> = when (kind) {
        "minibus", "share_taxi", "dolmus" -> listOf(0.0 to mini(body))
        "metrobus" -> listOf(4.75 to bus(9.3, 1.27, body, true, false), 0.0 to listOf(rect(-.35, .35, -1.1, 1.1, .4, 2.8, "#3A4046")), -4.75 to bus(9.3, 1.27, body, false, true))
        "tram", "light_rail" -> listOf(10.2 to railCar(9.8, 1.3, body, true, false), 0.0 to railCar(9.8, 1.3, body, false, false), -10.2 to railCar(9.8, 1.3, body, false, true))
        "subway", "train", "monorail", "funicular" -> listOf(30.0 to railCar(19.4, 1.5, body, true, false), 10.0 to railCar(19.4, 1.5, body, false, false), -10.0 to railCar(19.4, 1.5, body, false, false), -30.0 to railCar(19.4, 1.5, body, false, true))
        "ferry" -> listOf(0.0 to ship())
        else -> listOf(0.0 to bus(12.0, 1.27, body, true, true))
    }
    /** Half the length of a kind, for the arrow ahead of it. */
    private fun half(kind: String) = when (kind) { "minibus", "share_taxi", "dolmus" -> 3.4; "metrobus" -> 9.4; "tram", "light_rail" -> 15.1; "subway", "train", "monorail", "funicular" -> 39.7; "ferry" -> 29.0; else -> 6.0 }

    /** The boxes of a [kind] of vehicle at [at], as map features: c its colour, b and h from and to which height. */
    fun features(kind: String, at: OnLine.Spot, body: String): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        fun put(car: Triple<Double, Double, Double>, bx: Box) {
            val a = Math.toRadians(car.third); val fx = sin(a); val fy = cos(a); val kx = cos(Math.toRadians(car.first)) * 111320.0
            fun pt(p: Pair<Double, Double>) = JSONArray().put(car.second + (fx * p.first + fy * p.second) / kx).put(car.first + (fy * p.first - fx * p.second) / 110540.0)
            out += JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", bx.base).put("h", bx.top).put("c", bx.col))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().apply { (bx.poly + bx.poly.first()).forEach { put(pt(it)) } })))
        }
        for ((f, boxes) in cars(kind, body)) { val c = at.ahead(f); boxes.forEach { put(c, it) } }
        // the arrow lying on the road just ahead, so where it goes shows at a glance
        if (at.sure && kind != "ferry") put(at.ahead(half(kind) + 2.6), Box(listOf(1.5 to 0.0, -.6 to 1.05, -.6 to .35, -1.5 to .35, -1.5 to -.35, -.6 to -.35, -.6 to -1.05), .02, .2, "#FFFFFF"))
        return out
    }
}

/** The vehicles of one line, ready to be drawn. */
class Fleet(val vehicles: List<Tekulas.Vehicle>, val color: String, val label: String, val kind: String, val paths: List<List<DoubleArray>>, val body: String = CityBus.TEK_BLUE) {
    companion object {
        /** The live buses of a route's rides: Tekirdağ's lines and İETT's, each on its own whole road (a bus still on its way to the stop too). */
        suspend fun ofRides(c: android.content.Context, legs: List<Leg>): List<Fleet> = withContext(Dispatchers.IO) {
            val out = ArrayList<Fleet>()
            for (lg in legs.filter { it.mode == "bus" || it.mode == "minibus" || it.mode == "share_taxi" || it.mode == "metrobus" }.distinctBy { it.line }.take(4)) {
                val p = lg.coords.firstOrNull() ?: continue
                if (Tekulas.inArea(p[1], p[0])) runCatching {
                    Tekulas.init(c); val l = Tekulas.lines().firstOrNull { it.short.equals(lg.line, true) } ?: return@runCatching
                    val r = Tekulas.route(l); val v = Tekulas.live(Tekulas.detail(l)?.code.orEmpty())
                    if (v.isNotEmpty()) out += Fleet(v, transitHex(transitColor(l.kind)), l.short, l.kind, listOfNotNull(r?.go?.path, r?.back?.path).ifEmpty { listOf(lg.coords) })
                } else if (Iett.inArea(p[1], p[0])) runCatching {
                    Iett.init(c); val l = Iett.ILine(lg.line.trim().uppercase(java.util.Locale("tr", "TR")), "")
                    val r = Iett.route(l)?.let { Iett.roads(l) ?: it } ?: return@runCatching; val v = Iett.live(l)
                    if (v.isNotEmpty()) out += Fleet(v, transitHex(transitColor(l.kind)), l.code, l.kind, listOf(r.go.path, r.back.path), "#F5C518")
                }
            }
            out
        }
    }
}

/**
 * The road through a line's stops, for the operators that publish only the stops (İETT): asked for in parts of 24 stops from the OpenStreetMap
 * routing service, checked against the stops (a part that strays or doubles its length stays a straight line) and kept on the phone.
 */
object LineRoads {
    /** Points as whole hundred-thousandths of a degree, each after the first as its step from the one before. */
    fun pack(l: List<DoubleArray>): String { var x = 0L; var y = 0L
        return l.joinToString(" ") { val a = Math.round(it[0] * 1e5); val b = Math.round(it[1] * 1e5); "${a - x} ${b - y}".also { x = a; y = b } } }
    fun unpack(s: String): List<DoubleArray> { var x = 0L; var y = 0L
        return s.split(' ').chunked(2).map { x += it[0].toLong(); y += it[1].toLong(); doubleArrayOf(x / 1e5, y / 1e5) } }

    suspend fun through(f: File?, stops: List<DoubleArray>): List<DoubleArray>? = withContext(Dispatchers.IO) {
        if (stops.size < 2) return@withContext null
        val sum = stops.fold(17L) { a, p -> a * 31 + (p[0] * 1e5).toLong() * 7 + (p[1] * 1e5).toLong() }.toString()
        f?.takeIf { it.exists() }?.let { Kept.read(it) }?.let { s -> runCatching {
            val o = JSONObject(s); if (o.optString("k") == sum) return@withContext unpack(o.getString("p")) } }
        val out = ArrayList<DoubleArray>(); var good = true; var i = 0
        while (i < stops.size - 1) {
            val part = stops.subList(i, minOf(stops.size, i + 24)); if (i > 0) delay(700)
            val got = runCatching { ask(part) }
            if (got.isFailure) good = false
            val road = got.getOrNull()?.takeIf { fits(it, part) } ?: part
            out += if (out.isEmpty()) road else road.drop(1); i += part.size - 1
        }
        if (good) f?.let { Kept.write(it, JSONObject().put("k", sum).put("p", pack(out)).toString()) }
        out
    }

    private fun ask(p: List<DoubleArray>): List<DoubleArray>? {
        val u = "https://routing.openstreetmap.de/routed-car/route/v1/driving/" + p.joinToString(";") { "%.5f,%.5f".format(java.util.Locale.US, it[0], it[1]) } +
            "?overview=full&geometries=geojson&continue_straight=true"
        val o = JSONObject(MapNav.get(u)); val c = o.optJSONArray("routes")?.optJSONObject(0)?.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
        return (0 until c.length()).map { c.getJSONArray(it).let { q -> doubleArrayOf(q.getDouble(0), q.getDouble(1)) } }.takeIf { it.size > 1 }
    }

    private fun fits(road: List<DoubleArray>, stops: List<DoubleArray>): Boolean {
        fun len(l: List<DoubleArray>) = l.zipWithNext { a, b -> Tekulas.m(a[1], a[0], b[1], b[0]) }.sum()
        return len(road) < len(stops) * 1.9 + 600 && stops.all { s -> MapNav.offRoute(s[1], s[0], road) < 130 }
    }
}
