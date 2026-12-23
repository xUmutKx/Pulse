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

    /**
     * İstanbul's boats, after the real ones: 0 the big old city ferry (black hull, white bow that rises, a yellow line along the deck, open stern
     * decks hung with lifebuoys, the raked funnel with its mark, yellow masts), 1 a smaller old one with a plain yellow funnel, 2 a newer one with a
     * blue hull and two funnels side by side, 3 a small two-deck passenger motor, 4 a fishing boat.
     */
    private fun boat(v: Int): List<Box> {
        val o = ArrayList<Box>(); val white = "#F7F6F1"; val cream = "#E6E1D3"; val wood = "#8A5A33"; val steel = "#BFC6CA"; val gold = "#F2AE00"; val ink = "#17191C"; val ring = "#F0561D"
        val h = when (v) { 0 -> 33.0; 1 -> 24.0; 2 -> 30.0; 3 -> 15.5; else -> 4.2 }; val w = when (v) { 0 -> 6.0; 1 -> 5.0; 2 -> 6.4; 3 -> 3.6; else -> 1.35 }
        // an outline from [a] to [b]: a fine bow of length [n], a round stern of length [t]
        fun deck(a: Double, b: Double, r: Double, n: Double, t: Double = 3.0) = listOf(b - n to -r, b - n * .6 to -r * .84, b - n * .28 to -r * .5, b to -.12, b to .12, b - n * .28 to r * .5, b - n * .6 to r * .84, b - n to r,
            a + t to r, a + t * .3 to r * .82, a to r * .45, a to -r * .45, a + t * .3 to -r * .82, a + t to -r)
        fun both(f0: Double, f1: Double, r0: Double, r1: Double, b: Double, t: Double, c: String) { o += rect(f0, f1, r0, r1, b, t, c); o += rect(f0, f1, -r1, -r0, b, t, c) }
        fun oval(c: Double, rx: Double, ry: Double, y: Double = 0.0) = (0 until 12).map { val a = it * Math.PI / 6; c + rx * cos(a) to y + ry * sin(a) }
        // the edge of an outline as a thin wall, from [from] metres forward (the bulwark round the bow, a rail round the stern)
        fun wall(p: List<Pair<Double, Double>>, from: Double, to: Double, b: Double, t: Double, c: String, k: Double = .16) {
            for (i in p.indices) { val a = p[i]; val z = p[(i + 1) % p.size]
                if (minOf(a.first, z.first) < from - .01 || maxOf(a.first, z.first) > to + .01) continue
                val dx = z.first - a.first; val dy = z.second - a.second; val l = sqrt(dx * dx + dy * dy); if (l < .05) continue; val nx = -dy / l * k; val ny = dx / l * k
                o += Box(listOf(a.first to a.second, z.first to z.second, z.first + nx to z.second + ny, a.first + nx to a.second + ny), b, t, c) }
        }
        // a lifebuoy hung on a rail at the side: an orange ring with its hole
        fun buoy(f: Double, r: Double, z: Double) { both(f - .4, f + .4, r, r + .1, z + .16, z + .64, ring); both(f - .24, f + .24, r, r + .1, z, z + .8, ring); both(f - .17, f + .17, r + .09, r + .13, z + .23, z + .57, cream) }
        fun windows(f0: Double, f1: Double, wide: Double, step: Double, r: Double, b: Double, t: Double) { var f = f0; while (f + wide <= f1) { both(f, f + wide, r - .02, r + .06, b, t, GLASS); f += step } }
        // the raked mast, leaning aft, with its yards
        fun mast(f: Double, b: Double, t: Double, r: Double, lean: Double, c: String) { val n = 14; for (i in 0 until n) { val z = b + (t - b) * i / n; val x = f - lean * i / n; val k = r * (1 - .04 * i)
            o += rect(x - k, x + k, -k, k, z, b + (t - b) * (i + 1) / n, if (i >= n - 2) ink else c) } }

        // the flag, flying aft from its pole at [f]: the white crescent and star are cut in thin layers from the flag's own drawing (its height is 1)
        fun flag(f: Double, z: Double, g: Double) {
            o += rect(f - 1.5 * g, f, -.03, .03, z, z + g, "#E30A17"); val n = if (g > 1.0) 18 else 12
            val star = (0 until 10).map { val a = Math.PI + it * Math.PI / 5; val r = if (it % 2 == 0) .125 else .125 * .382; .8375 + r * cos(a) to .5 + r * sin(a) }
            for (i in 0 until n) { val y = (i + .5) / n; val b = z + g * i / n; val t = z + g * (i + 1) / n
                fun bar(x0: Double, x1: Double) { if (x1 - x0 > .008) o += rect(f - x1 * g, f - x0 * g, -.05, .05, b, t, "#FFFFFF") }
                val p = .0625 - (y - .5) * (y - .5); if (p > 0) { val a = sqrt(p); val q = .04 - (y - .5) * (y - .5); if (q <= 0) bar(.5 - a, .5 + a) else { val c = sqrt(q); bar(.5 - a, .5625 - c); bar(maxOf(.5625 + c, .5 - a), .5 + a) } }
                val xs = star.indices.mapNotNull { j -> val c = star[j]; val d = star[(j + 1) % 10]; if ((c.second > y) != (d.second > y)) c.first + (d.first - c.first) * (y - c.second) / (d.second - c.second) else null }.sorted()
                var j = 0; while (j + 1 < xs.size) { bar(xs[j], xs[j + 1]); j += 2 } }
        }

        if (v == 4) {
            o += Box(deck(-h + .3, h - .5, w - .15, 2.8, .7), 0.0, .35, "#8E2F22"); o += Box(deck(-h, h - .2, w, 2.9, .7), .35, .75, white); o += Box(deck(-h, h, w + .04, 3.0, .7), .75, .9, "#1F6FB0"); o += Box(deck(-h + .15, h - .3, w - .16, 2.9, .6), .9, .93, wood)
            wall(deck(-h, h, w + .02, 3.0, .7), -9.0, 9.0, .9, 1.2, white, .1)
            o += rect(-1.9, .5, -.85, .85, .93, 1.5, white); o += rect(-1.85, .45, -.8, .8, 1.5, 2.1, GLASS); for (x in listOf(-1.9, -.75, .4)) both(x, x + .12, .74, .86, 1.5, 2.1, white); o += rect(-2.3, .7, -1.0, 1.0, 2.1, 2.2, "#1F6FB0")
            o += rect(1.6, 1.68, -.05, .05, .93, 3.2, wood); o += rect(-h + .3, -h + .36, -.03, .03, .9, 2.3, steel); flag(-h + .3, 1.75, .52); return o
        }
        if (v == 3) {
            o += Box(deck(-h + .5, h - 1.4, w - .2, 6.5, 1.0), 0.0, .3, "#7A2A22"); o += Box(deck(-h + .2, h - .9, w - .08, 6.6, 1.0), .3, 1.0, white); o += Box(deck(-h, h - .3, w, 6.8, 1.0), 1.0, 1.35, "#1B5FA8"); o += Box(deck(-h, h, w, 7.0, 1.0), 1.35, 1.6, white); o += Box(deck(-h + .1, h - .2, w - .15, 7.0, 1.0), 1.6, 1.65, wood)
            wall(deck(-h, h, w, 7.0, 1.0), h - 7.1, h + 1, 1.6, 2.3, white)
            o += Box(deck(-h + 2, h - 5.2, w - .25, 2.6, .3), 1.65, 3.9, white); windows(-h + 2.8, h - 8.4, 1.15, 1.5, w - .25, 2.4, 3.5); o += rect(h - 5.7, h - 5.12, -1.0, 1.0, 2.5, 3.5, GLASS)
            o += Box(deck(-h + .8, h - 4.7, w, 2.8, .6), 3.9, 4.1, "#1B5FA8"); wall(deck(-h + .8, h - 4.7, w, 2.8, .6), -40.0, h - 7.0, 4.1, 5.0, white, .08); for (k in 0..4) buoy(-h + 3.2 + k * 3.0, w - .02, 4.15)
            for (k in 0..6) for (r in listOf(-1.7, 1.7)) o += rect(-h + 2.6 + k * 1.9, -h + 3.1 + k * 1.9, r - 1.15, r + 1.15, 4.1, 4.6, wood)
            var f = -h + 1.6; while (f < h - 9.5) { both(f, f + .1, w - .2, w - .1, 4.1, 6.3, white); f += 3.0 }
            o += rect(-h + 1.3, h - 9.8, -w - .05, w + .05, 6.3, 6.45, white); o += rect(-h + 1.25, h - 9.75, -w * .96, w * .96, 6.45, 6.5, "#1B5FA8")
            o += Box(deck(h - 9.6, h - 6.0, 1.9, 1.2, .2), 4.1, 5.0, white); o += Box(deck(h - 9.5, h - 6.1, 1.84, 1.2, .2), 5.0, 6.0, GLASS); o += Box(deck(h - 9.8, h - 5.6, 2.1, 1.3, .2), 6.0, 6.2, white)
            mast(h - 9.4, 6.2, 9.4, .08, .5, gold); both(-h + 1.4, -h + 1.9, 1.6, 2.0, 6.5, 7.4, ink); o += rect(-h + .3, -h + .36, -.04, .04, 1.6, 4.6, steel); flag(-h + .3, 3.7, .85); return o
        }
        val hull = if (v == 2) "#1C3F70" else ink; val boot = if (v == 0) "#2E5A45" else "#7E2B22"; val up = if (v == 1) 4.3 else 4.7
        // the hull, layer by layer: the bow leans out and rises, the stern is round
        o += Box(deck(-h + 1.5, h - 4.6, w - .45, 15.0, 4.0), 0.0, .3, boot); o += Box(deck(-h + 1.0, h - 4.1, w - .25, 15.0, 4.0), .3, .7, hull); o += Box(deck(-h + .5, h - 3.5, w - .1, 15.0, 4.0), .7, 1.15, hull); o += Box(deck(-h + .2, h - 2.9, w, 15.0, 4.0), 1.15, 1.6, hull)
        o += Box(deck(-h, h - 2.5, w + .06, 15.0, 4.0), 1.6, 1.78, if (v == 2) gold else white); o += Box(deck(-h + .1, h - 2.6, w - .05, 15.0, 4.0), 1.78, 1.86, wood)
        // the white fore hull with its portholes, and the bulwark that climbs to the tip
        val fore = h - h * .62
        for (i in 0..3) { val z = 1.7 + (up - 1.7) * i / 4; o += Box(deck(fore, h - 2.5 + i * .5, w + .02, 14.5, .1), z, 1.7 + (up - 1.7) * (i + 1) / 4, white) }
        wall(deck(fore, h - .5, w, 14.5, .1), h - 15.1, h + 1, up, up + .6, white); wall(deck(fore, h - .2, w, 14.3, .1), h - 9.0, h + 1, up + .6, up + 1.05, white); wall(deck(fore, h, w, 14.2, .1), h - 4.2, h + 1, up + 1.05, up + 1.45, white)
        o += rect(h - 5.6, h - 4.6, -.7, .7, up, up + .5, steel); windows(h - 15.0, h - 11.8, .42, 1.35, w - .02, 3.1, 3.52)
        // the main deck: open at the stern behind its rail and posts, then closed with its windows, a dark way in amidships
        o += Box(deck(-h + 5.5, fore + .5, w - 1.7, 1.0, 2.0), 1.86, up, white); windows(-h + 8.5, fore - 9.0, 1.1, 1.65, w - 1.7, 2.7, 3.9)
        o += rect(fore - 8.6, fore + .3, -w + .05, w - .05, 1.86, up, white); windows(fore - 8.0, fore - .2, .95, 1.4, w - .05, 2.75, 3.85)
        windows(fore + .7, h - 16.0, .95, 1.4, w + .02, 2.75, 3.75)
        both(fore - 11.8, fore - 9.0, w - 1.72, w - 1.6, 1.9, 4.2, "#2A2622")
        wall(deck(-h, h - 2.5, w, 15.0, 4.0), -40.0, -h + 4.2, 1.86, 2.75, white, .1); for (z in listOf(2.2, 2.7)) both(-h + 4.0, fore - 11.6, w - .12, w - .02, z, z + .08, steel)
        var f = -h + 4.0; while (f < fore - 9.0) { both(f, f + .14, w - .18, w - .04, 1.86, up, white); f += 2.7 }
        both(-h + 9, fore - 12.4, w - 1.55, w - 1.05, 1.86, 2.35, wood)
        // the yellow line all along under the upper deck
        val house = h - h * .5
        o += Box(deck(-h + .4, h - 14.6, w + .1, 3.0, 4.0), up, up + .16, gold); o += Box(deck(-h + .4, h - 14.6, w + .08, 3.0, 4.0), up + .16, up + .32, white)
        // the upper deck: a long saloon with close windows, the open stern deck under its roof, lifebuoys side by side
        val z1 = up + .32; val z2 = z1 + 2.35; val open = -h + h * (if (v == 2) .3 else .62)
        o += Box(deck(open, house + .4, w - .25, 2.4, .2), z1, z2, white); windows(open + .7, house - 2.2, .8, 1.3, w - .25, z1 + .75, z1 + 1.85); for (r in listOf(-2.6, -.7, 1.2)) o += rect(house - .3, house + .46, r, r + 1.3, z1 + .8, z1 + 1.8, GLASS)
        wall(deck(-h + .5, h - 14.6, w, 3.0, 4.0), -40.0, -h + 4.7, z1, z1 + .95, white, .08); both(-h + 4.5, open, w - .1, w - .02, z1, z1 + .5, white); both(-h + 4.5, open, w - .1, w - .02, z1 + .85, z1 + .95, steel)
        f = -h + 5.2; while (f < open - .3) { buoy(f, w - .02, z1 + .12); f += 1.15 }
        f = -h + 4.2; while (f < open) { both(f, f + .14, w - .35, w - .2, z1, z2, white); f += 3.1 }
        f = -h + 5.0; while (f < open - 1.2) { for (r in listOf(-3.4, 0.0, 3.4)) o += rect(f, f + .5, r - 1.35, r + 1.35, z1, z1 + .5, wood); f += 2.0 }
        o += Box(deck(-h + 2.6, house + 1.2, w - .02, 2.8, 3.0), z2, z2 + .2, white); o += Box(deck(-h + 3.0, house + .8, w - .4, 2.6, 3.0), z2 + .2, z2 + .24, cream)
        // the top: the bridge with its wings, rails, lifebuoys, lifeboats, yellow ventilators
        val top = z2 + .24; val b1 = house - 1.6; val b0 = b1 - (if (v == 1) 5.0 else 7.0)
        o += Box(deck(b0, b1, w * .56, 1.8, .2), top, top + .95, white); o += Box(deck(b0 + .1, b1 - .1, w * .56 - .07, 1.8, .2), top + .95, top + 1.85, GLASS); o += Box(deck(b0 - .3, b1 + .5, w * .56 + .25, 2.0, .2), top + 1.85, top + 2.05, white)
        f = b0 + .4; while (f < b1 - 2.0) { both(f, f + .16, w * .56 - .08, w * .56, top + .95, top + 1.85, white); f += 1.3 }
        for (r in listOf(-1.5, -.08, 1.34)) o += rect(b1 - .5, b1 - .05, r, r + .16, top + .95, top + 1.85, white); both(b1 - 3.4, b1 - 1.9, w * .5, w - .15, top, top + .95, white)
        for (z in listOf(top + .45, top + .9)) both(-h + 6.5, b0, w - .5, w - .43, z, z + .07, steel); f = -h + 6.5; while (f < b0) { both(f, f + .08, w - .5, w - .42, top, top + .95, steel); f += 2.2 }
        for (k in 0..3) buoy(b0 - 1.0 - k * 1.2, w - .44, top + .1)
        both(-h + 9.0, -h + 13.4, w - 2.2, w - .9, top + .25, top + 1.0, ring); both(-h + 9.2, -h + 13.2, w - 2.1, w - 1.0, top + 1.0, top + 1.2, white)
        for (x in listOf(-h + 15.5, -h + 17.2)) for (r in listOf(-1.6, 1.6)) { o += Box(oval(x, .28, .28, r), top, top + 1.3, gold); o += Box(oval(x + .12, .42, .42, r), top + 1.3, top + 1.75, gold) }
        // the funnel, leaning aft and narrowing: yellow, a white band with the red mark, the black top
        fun funnel(c: Double, y: Double, k: Double, plain: Boolean) {
            o += Box(oval(c, 3.0 * k, 1.9 * k, y), top, top + .5, white); val n = 14; val tall = 6.2 * k
            for (i in 0 until n) { val z = top + .5 + tall * i / n; val s = 1 - .022 * i; val x = c - .13 * k * i
                val col = if (i >= 11) ink else if (plain) (if (i == 10) white else gold) else if (i in 5..9) white else gold
                o += Box(oval(x, 2.55 * k * s, 1.55 * k * s, y), z, top + .5 + tall * (i + 1) / n, col) }
            if (!plain) for (side in listOf(-1.0, 1.0)) { fun em(f0: Double, f1: Double, b: Double, t: Double) { val r0 = side * 1.2 * k; val r1 = side * 1.52 * k; val x = c - .9 * k
                o += rect(x + f0 * k, x + f1 * k, minOf(r0, r1) + y, maxOf(r0, r1) + y, top + .5 + b * k, top + .5 + t * k, "#CF2A20") }
                em(-.12, .12, 2.55, 4.15); em(-.42, .42, 3.6, 3.8); em(-.62, .62, 2.4, 2.62); em(-.78, -.55, 2.55, 3.0); em(.55, .78, 2.55, 3.0) }
            o += Box(oval(c - 1.9 * k, 1.5 * k, .9 * k, y), top + .5 + tall, top + .62 + tall, "#33363A")
        }
        val fc = b0 - (if (v == 1) 3.0 else 3.8)
        if (v == 2) { funnel(fc, 2.3, .62, true); funnel(fc, -2.3, .62, true) } else funnel(fc, 0.0, if (v == 1) .78 else 1.0, v == 1)
        // the masts: the tall one on the fore deck, the one with the radar behind the funnel
        mast(h - 13.6, up, top + (if (v == 1) 6.0 else 9.5), .2, 1.6, gold); o += rect(h - 14.7, h - 14.58, -1.5, 1.5, top + 4.0, top + 4.14, gold)
        if (v != 1) { val m = if (v == 2) b0 + 2.0 else fc - 4.2; val mb = if (v == 2) top + 2.05 else top; mast(m, mb, top + 10.5, .26, 1.0, gold); for ((z, r) in listOf(6.4 to 1.5, 7.6 to 1.0, 8.6 to .7)) o += rect(m - .9, m - .7, -r, r, top + z, top + z + .14, gold)
            o += rect(m - .3, m + .5, -1.1, 1.1, top + 5.4, top + 5.65, white); o += rect(m - 1.1, m + .4, -.7, .7, top + 5.1, top + 5.25, ink) }
        // doors of wood in the saloons, the ways in at the side with their thresholds, the open bay on the upper deck hung with lifebuoys
        for (x in listOf(-h + 7.0, fore - 13.4)) { both(x, x + 1.0, w - 1.7, w - 1.6, 1.86, 3.95, wood); both(x + .28, x + .72, w - 1.6, w - 1.57, 2.9, 3.6, GLASS) }
        both(fore - 11.6, fore - 9.2, w - .06, w + .05, 1.5, 1.86, steel); both(open + .02, open + .1, w - 2.6, w - 1.5, z1, z1 + 2.0, wood)
        both(house - 8.2, house - 4.4, w - .24, w - .16, z1 + .1, z1 + 1.95, "#1D1B19"); both(house - 8.2, house - 4.4, w - .16, w - .1, z1 + .1, z1 + .75, steel); for (k in 0..2) buoy(house - 7.4 + k * 1.15, w - .1, z1 + .15)
        for (x in listOf(house - 8.35, house - 6.35, house - 4.4)) both(x, x + .15, w - .24, w - .1, z1, z1 + 2.1, white)
        // on the bow, along its curve: the anchor in its pocket and the dark line of the name
        fun bow(t0: Double, t1: Double, b: Double, t: Double, c: String, out: Double, tip: Double) { val f0 = tip - 14.5 * .6; val f1 = tip - 14.5 * .28; val r0 = (w + .02) * .84; val r1 = (w + .02) * .5
            for (side in listOf(-1.0, 1.0)) { val xa = f0 + (f1 - f0) * t0; val xb = f0 + (f1 - f0) * t1; val ya = (r0 + (r1 - r0) * t0) * side; val yb = (r0 + (r1 - r0) * t1) * side
                o += Box(listOf(xa to ya, xb to yb, xb to yb + side * out, xa to ya + side * out), b, t, c) } }
        bow(.42, .72, 2.45, 3.3, white, .12, h - 1.75); bow(.47, .67, 2.6, 3.15, ink, .16, h - 1.75); bow(.54, .6, 2.5, 3.0, steel, .24, h - 1.75)
        for (k in 0..7) if (k != 3) bow(-.12 + k * .09, -.06 + k * .09, up + .2, up + .46, ink, .06, h - .5)
        // the flag at the stern
        o += rect(-h + .5, -h + .6, -.05, .05, z1, z1 + 3.6, steel); flag(-h + .5, z1 + 1.95, 1.6)
        return o
    }
    private val boats = arrayOfNulls<List<Box>>(5)
    private fun ship(v: Int): List<Box> = boats[v] ?: boat(v).also { boats[v] = it }

    /** The cars of a vehicle: their middle in metres along the way, and their boxes. */
    private fun cars(kind: String, body: String): List<Pair<Double, List<Box>>> = when (kind) {
        "minibus", "share_taxi", "dolmus" -> listOf(0.0 to mini(body))
        "metrobus" -> listOf(4.75 to bus(9.3, 1.27, body, true, false), 0.0 to listOf(rect(-.35, .35, -1.1, 1.1, .4, 2.8, "#3A4046")), -4.75 to bus(9.3, 1.27, body, false, true))
        "tram", "light_rail" -> listOf(10.2 to railCar(9.8, 1.3, body, true, false), 0.0 to railCar(9.8, 1.3, body, false, false), -10.2 to railCar(9.8, 1.3, body, false, true))
        "subway", "train", "monorail", "funicular" -> listOf(30.0 to railCar(19.4, 1.5, body, true, false), 10.0 to railCar(19.4, 1.5, body, false, false), -10.0 to railCar(19.4, 1.5, body, false, false), -30.0 to railCar(19.4, 1.5, body, false, true))
        "ferry" -> listOf(0.0 to ship(0))
        else -> listOf(0.0 to bus(12.0, 1.27, body, true, true))
    }
    /** Half the length of a kind, for the arrow ahead of it. */
    private fun half(kind: String) = when (kind) { "minibus", "share_taxi", "dolmus" -> 3.4; "metrobus" -> 9.4; "tram", "light_rail" -> 15.1; "subway", "train", "monorail", "funicular" -> 39.7; "ferry" -> 33.0; else -> 6.0 }

    /** A boat of kind [v] (see [boat]) as plain boxes: outline (ahead, right), bottom, top, colour. [fine] false leaves out what is too small to see from afar. */
    fun boatBoxes(v: Int, fine: Boolean, put: (List<Pair<Double, Double>>, Double, Double, String) -> Unit) = ship(v).forEach { b ->
        if (fine || (b.poly.maxOf { it.first } - b.poly.minOf { it.first }).let { l -> l > 2.0 || (b.top - b.base > 1.6 && l > .3) || (l > .7 && b.col == GLASS) }) put(b.poly, b.base, b.top, b.col) }
    fun boatHalf(v: Int) = when (v) { 0 -> 33.0; 1 -> 24.0; 2 -> 30.0; 3 -> 15.5; else -> 4.2 }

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
