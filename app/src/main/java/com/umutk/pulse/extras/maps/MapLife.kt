package com.umutk.pulse.extras.maps

import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Life on the 3D map close up: fish of many kinds in the sea and lakes on screen, a few birds over the streets, people on the
 * pavements and cars that drive along the streets. They are small extruded shapes like the trees, moved a few times a second.
 */
object MapLife {
    private const val SRC = "pulse-life"
    private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""
    private const val MAX_FISH = 28
    private const val MAX_CARS = 14

    private class Fish(var lon: Double, var lat: Double, var dir: Double, val speed: Double, val size: Double, val kind: Int, val wet: Wet)
    private class Bird(val cx: Double, val cy: Double, val r: Double, var a: Double, val w: Double, val alt: Double, val size: Double, val kind: Int, val phase: Double)

    // a person walking along a street piece (a to b), on the pavement [side] m off its middle, turning back at its ends
    private class Walker(val ax: Double, val ay: Double, val bx: Double, val by: Double, val side: Double, var s: Double, var dir: Double,
                         val speed: Double, val shirt: String, val legs: String, val tall: Double, val phase: Double, val model: Map3d.Model?)
    private const val MAX_PEOPLE = 18
    /** A car on its street piece [on], [s] m along it in direction [dir], on the right-hand side. */
    private class Drive(var on: DoubleArray, var s: Double, var dir: Int, val speed: Double, val model: Map3d.Model?, val paint: String, val type: Int) { var x = 0.0; var y = 0.0; var turn = Double.NaN }
    private var cars = ArrayList<Drive>()
    private var ends = HashMap<Long, ArrayList<DoubleArray>>()
    private fun node(lon: Double, lat: Double) = (Math.round(lon * 2e5) shl 32) xor (Math.round(lat * 2e5) and 0xffffffffL)
    private var people = ArrayList<Walker>()
    private var fish = ArrayList<Fish>()
    private var birds = ArrayList<Bird>()
    private var area: LatLngBounds? = null
    private var t = 0.0

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer(SRC) == null) {
            val layer = FillExtrusionLayer(SRC, SRC).withProperties(
                PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
                PropertyFactory.fillExtrusionHeight(Expression.get("h")),
                PropertyFactory.fillExtrusionBase(Expression.get("b")),
                PropertyFactory.fillExtrusionOpacity(1f))
            if (s.getLayer("pulse-3d") != null) s.addLayerBelow(layer, "pulse-3d") else s.addLayer(layer)
        }
    }

    @Synchronized fun clear(s: Style) {
        fish = ArrayList(); birds = ArrayList(); people = ArrayList(); cars = ArrayList(); area = null
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
    }

    /** New fish and birds for what is on screen (after the lamps and trees were rebuilt, so the water is known). */
    @Volatile private var nightNow = false

    @Synchronized fun seed(on: LatLngBounds, night: Boolean) {
        area = on; nightNow = night
        val rnd = Random(System.nanoTime())
        val w = on.longitudeWest; val e = on.longitudeEast; val so = on.latitudeSouth; val n = on.latitudeNorth
        fun inside(lon: Double, lat: Double) = lat in so..n && lon in w..e
        val nf = ArrayList<Fish>()
        val water = MapProps.lastWater
        if (water.isNotEmpty()) {
            var tries = 0
            while (nf.size < MAX_FISH && tries < 600) {
                tries++
                val wt = water[rnd.nextInt(water.size)]
                val lon = wt.w + rnd.nextDouble() * (wt.e - wt.w); val lat = wt.s + rnd.nextDouble() * (wt.n - wt.s)
                if (!inside(lon, lat) || !MapProps.inPoly(lon, lat, wt.poly)) continue
                // a small pond holds only a few fish (about one per 60 m²), and no fish starts on top of another
                val mx0 = cos(Math.toRadians(lat)) * 111320.0
                val areaM2 = (wt.e - wt.w) * mx0 * (wt.n - wt.s) * 110540.0 * 0.6
                val cap = (areaM2 / 60.0).toInt().coerceIn(0, 12)
                if (nf.count { it.wet === wt } >= cap) continue
                if (nf.any { kotlin.math.hypot((it.lon - lon) * mx0, (it.lat - lat) * 110540.0) < 2.4 }) continue
                // the big ones need room: a dolphin or a turtle only in open water
                val kind = if (areaM2 > 9000 && nf.none { it.kind == 7 } && rnd.nextInt(5) == 0) 7 else if (areaM2 > 2500 && rnd.nextInt(9) == 0) 6 else rnd.nextInt(6)
                val size = when (kind) { 7 -> 3.4; 6 -> 1.6; 1 -> 2.0 + rnd.nextDouble(); 4 -> 1.8; else -> 1.2 + rnd.nextDouble() * .9 }
                nf += Fish(lon, lat, rnd.nextDouble() * 2 * PI, when (kind) { 7 -> 4.0; 6 -> .6; 4 -> .9; 1 -> 2.8; else -> 1.2 + rnd.nextDouble() * 1.4 }, size, kind, wt)
            }
        }
        fish = nf
        val nb = ArrayList<Bird>()
        // two small flocks and a loner, each of one kind; the kinds are listed at [bird]
        for (flock in 0..2) {
            val cx = w + rnd.nextDouble() * (e - w); val cy = so + rnd.nextDouble() * (n - so)
            val kind = when { water.isNotEmpty() && flock == 0 -> 0; flock == 2 -> listOf(4, 5, 4)[rnd.nextInt(3)]; else -> listOf(1, 2, 3, 6)[rnd.nextInt(4)] }
            val alt = when (kind) { 4, 5 -> 48.0; 3 -> 26.0; else -> 30.0 } + rnd.nextDouble() * 12
            repeat(if (flock == 2) 1 else 2 + rnd.nextInt(2)) {
                nb += Bird(cx, cy, (if (kind >= 4 && kind < 6) 55.0 else 25.0) + rnd.nextDouble() * 35, rnd.nextDouble() * 2 * PI, (0.10 + rnd.nextDouble() * 0.10) * (if (rnd.nextBoolean()) 1 else -1),
                    alt + rnd.nextDouble() * 8, when (kind) { 4 -> 3.2; 5 -> 2.6; 0 -> 2.0; 2, 3, 6 -> 1.1; else -> 1.5 } * (.9 + rnd.nextDouble() * .2), kind, rnd.nextDouble() * 2 * PI)
            }
        }
        birds = nb
        // people on the footways, squares and pavements, most of them near the middle of the screen
        val np = ArrayList<Walker>(); val folk = Map3d.of("person") + Map3d.stockOf("person").filter { it.group != "guard" }
        val walks = MapProps.lastWalks
        if (walks.isNotEmpty()) {
            val cLon = (w + e) / 2; val cLat = (so + n) / 2
            val near = walks.sortedBy { kotlin.math.hypot(it[0] - cLon, (it[1] - cLat) * 1.3) }.take(400)
            var tries = 0
            while (np.size < 52 && tries < 400) {
                tries++
                val sg = near[rnd.nextInt(near.size)]
                val mx0 = cos(Math.toRadians(sg[1])) * 111320.0
                val len = kotlin.math.hypot((sg[2] - sg[0]) * mx0, (sg[3] - sg[1]) * 110540.0)
                if (len < 6) continue
                val side = if (sg[4] == 0.0) (rnd.nextDouble() - 0.5) * 3 else sg[4] * (if (rnd.nextBoolean()) 1 else -1)
                val shirt = if (night) listOf("#8A7F9E", "#7E9A8A", "#9E8A6E", "#6E7E9E")[rnd.nextInt(4)]
                    else listOf("#E5484D", "#2F80ED", "#F2C94C", "#27AE60", "#FFFFFF", "#9B51E0", "#F2994A", "#333333", "#56CCF2")[rnd.nextInt(9)]
                val legs = if (night) "#2A2C34" else listOf("#2C3E50", "#34495E", "#5D4037", "#1B1B1B", "#7F8C8D")[rnd.nextInt(5)]
                np += Walker(sg[0], sg[1], sg[2], sg[3], side, rnd.nextDouble() * len, if (rnd.nextBoolean()) 1.0 else -1.0,
                    1.0 + rnd.nextDouble() * 0.6, shirt, legs, 1.55 + rnd.nextDouble() * 0.3, rnd.nextDouble() * 6.28, folk.randomOrNull(rnd))
            }
        }
        people = if (Map3d.enabled["person"] == false) ArrayList() else ArrayList(np.take(MAX_PEOPLE * (Map3d.density["person"] ?: 35) / 35))
        // cars on the streets (not on the footways), each with a street of its own to start from
        val nc = ArrayList<Drive>(); val net = HashMap<Long, ArrayList<DoubleArray>>()
        val streets = walks.filter { it[4] > 0 }
        for (sg in streets) { net.getOrPut(node(sg[0], sg[1])) { ArrayList(3) }.add(sg); net.getOrPut(node(sg[2], sg[3])) { ArrayList(3) }.add(sg) }
        ends = net
        if (streets.isNotEmpty() && Map3d.enabled["car"] != false) {
            val cLon = (w + e) / 2; val cLat = (so + n) / 2
            val near = streets.sortedBy { kotlin.math.hypot(it[0] - cLon, (it[1] - cLat) * 1.3) }.take(260)
            val models = Map3d.of("car") + Map3d.stockOf("car")
            val paints = listOf("#D9DCDF", "#F5F5F2", "#22262B", "#C22E2E", "#2A5DB0", "#E8B21E", "#5E6B75", "#3E8E5A", "#E9742B", "#7A4FA3", "#7FC8C0")
            var tries = 0
            while (nc.size < MAX_CARS && tries < 120) {
                tries++
                val sg = near[rnd.nextInt(near.size)]
                if (nc.any { it.on === sg }) continue
                val type = if (sg[4] >= 6 && rnd.nextInt(6) == 0) 1 else if (rnd.nextInt(9) == 0) 2 else 0      // a bus on the wider streets, a lorry now and then
                nc += Drive(sg, rnd.nextDouble() * 10, if (rnd.nextBoolean()) 1 else -1, if (type == 0) 7.0 + rnd.nextDouble() * 4 else 6.0, if (type == 0 && models.isNotEmpty()) models[rnd.nextInt(models.size)] else null, paints[rnd.nextInt(paints.size)], type)
            }
        }
        cars = nc
    }

    /** Move everything [dt] seconds on and draw it (the shapes are worked out off the main thread; only the hand-over is on it). */
    suspend fun tick(s: Style, dt: Double) {
        val json = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { frame(dt) } ?: return
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }

    @Synchronized private fun frame(dt: Double): String? {
        val on = area ?: return null
        if (fish.isEmpty() && birds.isEmpty() && people.isEmpty() && cars.isEmpty()) return null
        t += dt
        val lat0 = on.center.latitude
        val mx = cos(Math.toRadians(lat0)) * 111320.0; val my = 110540.0
        val out = JSONArray()
        fun poly(pts: List<Pair<Double, Double>>, lon: Double, lat: Double, rot: Double, b: Double, h: Double, c: String) {
            val cr = cos(rot); val sr = sin(rot)
            val ring = JSONArray()
            (pts + pts.first()).forEach { (x, y) -> ring.put(JSONArray().put(lon + (x * cr - y * sr) / mx).put(lat + (x * sr + y * cr) / my)) }
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", h).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
        }
        for (f in fish) {
            // swim on, wander a little, and turn back at the shore
            f.dir += (sin(t * 0.7 + f.size * 3) * 0.6) * dt
            // keep apart: a fish close to another turns away from it (they swam through each other in small ponds)
            for (o in fish) if (o !== f && o.wet === f.wet) {
                val ddx = (f.lon - o.lon) * mx; val ddy = (f.lat - o.lat) * my; val dd = kotlin.math.hypot(ddx, ddy)
                if (dd < (f.size + o.size) * 0.9 && dd > 1e-6) { val away = kotlin.math.atan2(ddy, ddx); var diff = away - f.dir; while (diff > PI) diff -= 2 * PI; while (diff < -PI) diff += 2 * PI; f.dir += diff * kotlin.math.min(1.0, dt * 4) }
            }
            val nx = f.lon + cos(f.dir) * f.speed * dt / mx; val ny = f.lat + sin(f.dir) * f.speed * dt / my
            if (nx in f.wet.w..f.wet.e && ny in f.wet.s..f.wet.n && MapProps.inPoly(nx, ny, f.wet.poly)) { f.lon = nx; f.lat = ny } else f.dir += PI * (0.6 + 0.4 * sin(t + f.size))
            val L = f.size; val wag = sin(t * 9 + f.size * 7) * 0.25
            fishShape(f.kind, L, wag) { pts, turn, b, h, c -> poly(pts, f.lon, f.lat, f.dir + turn, b, h, if (nightNow) dim(c) else c) }
        }
        for (d in cars) {
            fun len() = kotlin.math.hypot((d.on[2] - d.on[0]) * mx, (d.on[3] - d.on[1]) * my)
            d.s += d.speed * dt
            var hops = 0
            while (d.s > len() && hops++ < 6) {
                // at the end of a piece: on into another street that starts there, back only from a dead end
                d.s -= len()
                val lon = if (d.dir > 0) d.on[2] else d.on[0]; val lat = if (d.dir > 0) d.on[3] else d.on[1]
                val next = ends[node(lon, lat)]?.filter { it !== d.on }?.randomOrNull()
                if (next == null) d.dir = -d.dir else { d.dir = if (node(next[0], next[1]) == node(lon, lat)) 1 else -1; d.on = next }
            }
            val l = len(); if (l < 1e-3) continue
            val ux = (d.on[2] - d.on[0]) * mx / l * d.dir; val uy = (d.on[3] - d.on[1]) * my / l * d.dir
            val s0 = d.s.coerceIn(0.0, l); val lane = when { d.on[4] >= 8 -> 2.6; d.on[4] >= 6 -> 1.8; else -> .8 }
            val sx = if (d.dir > 0) d.on[0] else d.on[2]; val sy = if (d.dir > 0) d.on[1] else d.on[3]
            val lon = sx + (ux * s0 + uy * lane) / mx; val lat = sy + (uy * s0 - ux * lane) / my
            // the nose turns into a corner, it does not jump round
            val want = kotlin.math.atan2(uy, ux)
            if (d.turn.isNaN()) d.turn = want else { var diff = want - d.turn; while (diff > PI) diff -= 2 * PI; while (diff < -PI) diff += 2 * PI; d.turn += diff * (dt * 6).coerceAtMost(1.0) }
            val centre = kotlin.math.hypot((lon - on.center.longitude) * mx, (lat - lat0) * my)
            if (d.model != null && centre < 90) { for (sh in Map3d.shapes(d.model, 4.5, 1.9, 0.0, 0.0, if (nightNow) .5f else 1f, 8, 3)) poly(sh.pts, lon, lat, d.turn, sh.b, sh.h, hex(sh.color)) }
            else carShape(d.type, d.model?.let { hex(it.tones[1]) } ?: d.paint) { x0, x1, hw, b, h, c -> poly(listOf(x0 to -hw, x1 to -hw, x1 to hw, x0 to hw), lon, lat, d.turn, b, h, if (nightNow && c != LAMP) dim(c) else c) }
            if (nightNow) { val x = if (d.type == 1) 5.4 else if (d.type == 2) 3.6 else 2.2; for (y in listOf(-.6, .6)) poly(listOf(x to y - .2, x + .12 to y - .2, x + .12 to y + .2, x to y + .2), lon, lat, d.turn, .55, .8, LAMP) }
        }
        for (p in people) {
            val kx = cos(Math.toRadians(p.ay)) * 111320.0
            val dx = (p.bx - p.ax) * kx; val dy = (p.by - p.ay) * my; val len = kotlin.math.hypot(dx, dy)
            if (len < 1e-3) continue
            p.s += p.dir * p.speed * dt
            if (p.s > len) { p.s = len; p.dir = -1.0 } else if (p.s < 0) { p.s = 0.0; p.dir = 1.0 }
            val ux = dx / len; val uy = dy / len
            val x = ux * p.s - uy * p.side; val y = uy * p.s + ux * p.side
            val lon = p.ax + x / kx; val lat = p.ay + y / my
            val head = kotlin.math.atan2(uy, ux) + (if (p.dir < 0) PI else 0.0)
            val stride = sin(t * p.speed * 5 + p.phase) * 0.18
            val near = kotlin.math.hypot((lon - on.center.longitude) * mx, (lat - lat0) * my)
            // close by, one of the 3D people walks: its front is y = 0, so it is turned to look ahead, and what is below the hips steps
            val folk = if (near < 70 && p.model != null) p.model else null
            if (folk != null) {
                val top = folk.parts.maxOf { it.h }; val k = p.tall / 1.75
                for (sh in Map3d.shapes(folk, 0.6, 0.4, 0.0, 0.0, if (nightNow) .6f else 1f, 8, 3)) {
                    val step = if (sh.h < top * .56) stride * (if (sh.pts.sumOf { it.first } < 0) 1 else -1) else 0.0
                    poly(sh.pts.map { (-it.second + step) to it.first }, lon, lat, head, sh.b * k, sh.h * k, hex(sh.color))
                }
                continue
            }
            // two legs that step, a body, and a round head
            poly(listOf(stride + 0.09 to 0.12, stride - 0.09 to 0.12, stride - 0.09 to 0.02, stride + 0.09 to 0.02), lon, lat, head, 0.0, p.tall * 0.5, p.legs)
            poly(listOf(-stride + 0.09 to -0.02, -stride - 0.09 to -0.02, -stride - 0.09 to -0.12, -stride + 0.09 to -0.12), lon, lat, head, 0.0, p.tall * 0.5, p.legs)
            poly(listOf(0.13 to 0.2, -0.13 to 0.2, -0.13 to -0.2, 0.13 to -0.2), lon, lat, head, p.tall * 0.5, p.tall * 0.85, p.shirt)
            poly((0 until 8).map { val a = it * PI / 4; 0.12 * cos(a) to 0.12 * sin(a) }, lon, lat, head, p.tall * 0.86, p.tall, if (nightNow) "#8C7A6A" else "#E0B48C")
        }
        for (b in birds) {
            b.a += b.w * dt
            val lon = b.cx + cos(b.a) * b.r / mx; val lat = b.cy + sin(b.a) * b.r / my
            val head = b.a + (if (b.w > 0) PI / 2 else -PI / 2)
            val flap = sin(t * 7 + b.phase)
            val alt = b.alt + flap * 0.4
            birdShape(b.kind, b.size, flap) { pts, lo, hi, c -> poly(pts, lon, lat, head, alt + lo, alt + hi, if (nightNow) dim(c) else c) }
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }

    private const val LAMP = "#FFF3C4"
    private fun hex(c: Int): String { val s = Integer.toHexString(c and 0xFFFFFF); return "#" + "000000".substring(s.length) + s }
    private fun dim(c: String): String { val v = c.drop(1).toInt(16); return hex(((v shr 16 and 255) * 55 / 100 shl 16) or ((v shr 8 and 255) * 55 / 100 shl 8) or ((v and 255) * 60 / 100)) }

    /** A car (0), a bus (1) or a lorry (2) as boxes: from x to x, half its width, bottom, top, colour. */
    private fun carShape(type: Int, paint: String, box: (Double, Double, Double, Double, Double, String) -> Unit) = when (type) {
        1 -> { box(-5.0, 5.0, 1.22, .05, .6, "#1B1D1F"); box(-5.5, 5.5, 1.25, .4, 1.3, paint); box(-5.4, 5.4, 1.2, 1.3, 2.5, "#2F4350"); box(-5.5, 5.5, 1.25, 2.5, 2.95, "#F2F2EE"); box(-3.0, 1.0, .8, 2.95, 3.2, "#C9CDD0") }
        2 -> { box(-3.4, 3.4, 1.05, .05, .7, "#1B1D1F"); box(-3.6, 1.7, 1.15, .7, 3.0, "#F2F0EA"); box(1.9, 3.6, 1.1, .5, 1.4, paint); box(1.9, 3.4, 1.05, 1.4, 2.1, "#2F4350"); box(1.9, 3.3, 1.1, 2.1, 2.35, paint) }
        else -> { box(-1.75, 1.75, .93, .02, .5, "#1B1D1F"); box(-2.2, 2.2, .9, .3, .85, paint); box(-1.6, .9, .78, .85, 1.35, "#2F4350"); box(-1.4, .55, .72, 1.35, 1.45, paint) }
    }

    /** The fish: 0 goldfish, 1 bonito, 2 clownfish, 3 blue tang, 4 ray, 5 koi, 6 sea turtle, 7 dolphin. */
    private fun fishShape(kind: Int, L: Double, wag: Double, put: (List<Pair<Double, Double>>, Double, Double, Double, String) -> Unit) {
        fun body(w: Double) = listOf(L to 0.0, L * .55 to L * w * .75, 0.0 to L * w, -L * .7 to L * .05, -L * .7 to -L * .05, 0.0 to -L * w, L * .55 to -L * w * .75)
        fun tail(w: Double, r: Double) = listOf(-L * .6 to 0.0, -L * r to L * w, -L * (r - .2) to 0.0, -L * r to -L * w)
        fun band(x: Double, w: Double) = listOf(L * (x + .08) to -L * w, L * (x + .08) to L * w, L * (x - .08) to L * w, L * (x - .08) to -L * w)
        when (kind) {
            0 -> { put(body(.36), 0.0, 0.0, .35, "#FF8A3D"); put(tail(.45, 1.25), wag, 0.0, .3, "#FFC46B") }
            1 -> { put(body(.2), 0.0, 0.0, .4, "#C9D3DC"); put(listOf(L * .9 to 0.0, 0.0 to L * .09, -L * .7 to 0.0, 0.0 to -L * .09), 0.0, .4, .5, "#2C5A86"); put(tail(.3, 1.0), wag, 0.0, .35, "#2C5A86") }
            2 -> { put(body(.32), 0.0, 0.0, .35, "#FF6A1A"); for (x in listOf(.45, 0.0, -.4)) put(band(x, if (x == 0.0) .32 else .2), 0.0, .35, .4, "#FFFFFF"); put(tail(.25, .95), wag, 0.0, .3, "#FF6A1A") }
            3 -> { put(body(.42), 0.0, 0.0, .35, "#1F5FE0"); put(listOf(L * .4 to 0.0, -L * .1 to L * .2, -L * .6 to 0.0, -L * .1 to -L * .2), 0.0, .35, .4, "#14204A"); put(tail(.28, .95), wag, 0.0, .3, "#FFD43B") }
            4 -> { put(listOf(L * .7 to 0.0, 0.0 to L * (.9 + wag), -L * .5 to 0.0, 0.0 to -L * (.9 + wag)), 0.0, 0.0, .3, "#6E7F8E"); put(listOf(-L * .4 to L * .04, -L * 1.5 to 0.0, -L * .4 to -L * .04), wag * .5, 0.0, .25, "#4A5864") }
            5 -> { put(body(.27), 0.0, 0.0, .35, "#F7F3EA"); put(band(.35, .2), 0.0, .35, .42, "#E03A24"); put(band(-.2, .2), 0.0, .35, .42, "#E03A24"); put(tail(.32, 1.05), wag, 0.0, .3, "#F2D9CF") }
            6 -> { put((0 until 8).map { val a = it * PI / 4; L * .62 * cos(a) to L * .5 * sin(a) }, 0.0, 0.0, .4, "#4F7A3A"); put((0 until 6).map { val a = it * PI / 3; L * .36 * cos(a) to L * .28 * sin(a) }, 0.0, .4, .55, "#7A5C34")
                put(listOf(L * .95 to L * .1, L * .55 to L * .16, L * .55 to -L * .16, L * .95 to -L * .1), 0.0, 0.0, .35, "#8FB36A")
                for (y in listOf(1.0, -1.0)) { put(listOf(L * .45 to y * L * .35, L * (.15 + wag) to y * L * 1.0, L * .1 to y * L * .4), 0.0, 0.0, .25, "#8FB36A"); put(listOf(-L * .35 to y * L * .3, -L * .75 to y * L * .5, -L * .5 to y * L * .15), 0.0, 0.0, .25, "#8FB36A") } }
            else -> { // a dolphin leaps now and then
                val up = maxOf(0.0, sin(t * 1.1)) * 1.8
                put(body(.19), 0.0, up, up + .7, "#6F8798"); put(listOf(L * 1.2 to L * .04, L * .85 to L * .09, L * .85 to -L * .09, L * 1.2 to -L * .04), 0.0, up, up + .3, "#8FA5B3"); put(listOf(L * .1 to L * .03, -L * .25 to L * .03, -L * .25 to -L * .03, L * .1 to -L * .03), 0.0, up + .7, up + 1.3, "#566B7A"); put(tail(.32, 1.0), wag * .4, up + .1, up + .35, "#566B7A") }
        }
    }

    /** The birds: 0 gull, 1 crow, 2 pigeon, 3 parrot, 4 stork, 5 hawk, 6 swallow. [flap] -1..1 lifts the wings. */
    private fun birdShape(kind: Int, L: Double, flap: Double, put: (List<Pair<Double, Double>>, Double, Double, String) -> Unit) {
        val body = listOf("#F7F7F5", "#1E2024", "#8E98A6", "#2FA84F", "#F7F5EF", "#7A5230", "#1F2C52")[kind]
        val wing = listOf("#C5CCD3", "#2A2D33", "#A9B2BE", "#2F7BD8", "#F2EFE6", "#93683E", "#2C3E70")[kind]
        val tip = listOf("#2B2B2B", "#15171A", "#4A5360", "#E8C22E", "#1B1B1B", "#4A3220", "#1A2546")[kind]
        val beak = listOf("#F2B21E", "#15171A", "#E8A0A0", "#E8622E", "#D9361E", "#F2C230", "#C2452E")[kind]
        val soar = kind == 4 || kind == 5; val f = if (soar) flap * .25 else flap
        val span = L * (if (soar) 1.15 else .95) * (.72 + .28 * kotlin.math.abs(f)); val w = L * (if (kind == 6) .16 else .26); val up = f * L * .22
        put(listOf(L * .5 to 0.0, L * .2 to L * .13, -L * .45 to L * .05, -L * .45 to -L * .05, L * .2 to -L * .13), 0.0, .3, body)
        put(listOf(L * .62 to L * .07, L * .42 to L * .09, L * .42 to -L * .09, L * .62 to -L * .07), .05, .36, if (kind == 3) "#E03A2E" else body)
        put(listOf(L * (if (kind == 4) .95 else .78) to 0.0, L * .6 to L * .04, L * .6 to -L * .04), .1, .22, beak)
        // the tail: forked on a swallow, long on a parrot; a stork's red legs trail behind
        if (kind == 6) for (y in listOf(1.0, -1.0)) put(listOf(-L * .4 to 0.0, -L * .95 to y * L * .22, -L * .5 to y * L * .08), .1, .18, wing)
        else put(listOf(-L * .4 to L * .05, -L * (if (kind == 3) 1.0 else .68) to L * .14, -L * (if (kind == 3) 1.0 else .68) to -L * .14, -L * .4 to -L * .05), .1, .2, if (kind == 3) "#E03A2E" else tip)
        if (kind == 4) put(listOf(-L * .4 to L * .03, -L * 1.0 to L * .03, -L * 1.0 to -L * .03, -L * .4 to -L * .03), .0, .08, "#D9361E")
        for (y in listOf(1.0, -1.0)) {
            put(listOf(L * .22 to y * L * .08, L * .25 to y * span * .5, L * .25 - w to y * span * .5, -L * .15 to y * L * .08), .15 + up * .5, .27 + up * .5, wing)
            put(listOf(L * .25 to y * span * .5, L * (if (soar) .1 else -.02) to y * span, L * .1 - w to y * span * .92, L * .25 - w to y * span * .5), .15 + up, .27 + up, tip)
        }
    }
}
