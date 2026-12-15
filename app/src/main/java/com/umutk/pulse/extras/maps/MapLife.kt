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
 * Life on the 3D map close up: fish that swim just under the surface of the sea and lakes on screen, and birds that fly
 * in slow circles over the streets, flapping their wings. They are small extruded shapes like the trees, moved a few
 * times a second.
 */
object MapLife {
    private const val SRC = "pulse-life"
    private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""
    private const val MAX_FISH = 28
    private const val MAX_BIRDS = 18

    private class Fish(var lon: Double, var lat: Double, var dir: Double, val speed: Double, val size: Double, val c: String, val wet: Wet)
    private class Bird(val cx: Double, val cy: Double, val r: Double, var a: Double, val w: Double, val alt: Double, val size: Double, val c: String, val phase: Double)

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
        fish = ArrayList(); birds = ArrayList(); area = null
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
    }

    /** New fish and birds for what is on screen (after the lamps and trees were rebuilt, so the water is known). */
    @Synchronized fun seed(on: LatLngBounds, night: Boolean) {
        area = on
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
                val c = listOf("#FF8A3D", "#C9D3DC", "#5FA8D3", "#FFC94A")[rnd.nextInt(4)]
                nf += Fish(lon, lat, rnd.nextDouble() * 2 * PI, 1.2 + rnd.nextDouble() * 1.6, 1.4 + rnd.nextDouble() * 1.4, c, wt)
            }
        }
        fish = nf
        val nb = ArrayList<Bird>()
        // a few flocks, each a handful of birds on circles around one point
        repeat(3) {
            val cx = w + rnd.nextDouble() * (e - w); val cy = so + rnd.nextDouble() * (n - so)
            val alt = 22.0 + rnd.nextDouble() * 30
            repeat(MAX_BIRDS / 3) {
                val c = if (night) "#9AA3AD" else listOf("#2B2B2B", "#3A3F45", "#F2F2F2")[rnd.nextInt(3)]
                nb += Bird(cx, cy, 25.0 + rnd.nextDouble() * 45, rnd.nextDouble() * 2 * PI, (0.12 + rnd.nextDouble() * 0.12) * (if (rnd.nextBoolean()) 1 else -1),
                    alt + rnd.nextDouble() * 8, 1.6 + rnd.nextDouble() * 0.8, c, rnd.nextDouble() * 2 * PI)
            }
        }
        birds = nb
    }

    /** Move everything [dt] seconds on and draw it (the shapes are worked out off the main thread; only the hand-over is on it). */
    suspend fun tick(s: Style, dt: Double) {
        val json = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { frame(dt) } ?: return
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }

    @Synchronized private fun frame(dt: Double): String? {
        val on = area ?: return null
        if (fish.isEmpty() && birds.isEmpty()) return null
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
            // the body (a long diamond) and the tail fin that wags
            poly(listOf(L to 0.0, 0.0 to L * 0.28, -L * 0.7 to 0.0, 0.0 to -L * 0.28), f.lon, f.lat, f.dir, 0.0, 0.35, f.c)
            poly(listOf(-L * 0.6 to 0.0, -L * 1.05 to L * 0.3, -L * 1.05 to -L * 0.3), f.lon, f.lat, f.dir + wag, 0.0, 0.3, f.c)
        }
        for (b in birds) {
            b.a += b.w * dt
            val lon = b.cx + cos(b.a) * b.r / mx; val lat = b.cy + sin(b.a) * b.r / my
            val head = b.a + (if (b.w > 0) PI / 2 else -PI / 2)
            val flap = sin(t * 7 + b.phase)
            val span = b.size * (0.55 + 0.45 * kotlin.math.abs(flap))
            val alt = b.alt + flap * 0.6
            // a small body and two wings swept back
            poly(listOf(b.size * 0.5 to 0.0, -b.size * 0.4 to b.size * 0.12, -b.size * 0.4 to -b.size * 0.12), lon, lat, head, alt, alt + 0.3, b.c)
            poly(listOf(0.1 to 0.0, -b.size * 0.35 to span, -b.size * 0.15 to 0.0), lon, lat, head, alt + 0.05, alt + 0.15, b.c)
            poly(listOf(0.1 to 0.0, -b.size * 0.15 to 0.0, -b.size * 0.35 to -span), lon, lat, head, alt + 0.05, alt + 0.15, b.c)
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }


}
