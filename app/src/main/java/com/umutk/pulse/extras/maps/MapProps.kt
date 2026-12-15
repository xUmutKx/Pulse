package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Street lamps and trees in the 3D view, built from the streets and parks of the map's own tiles: a lamp every 35 m on
 * town streets (a soft light under it at night), trees along small streets and in parks and woods. They are small
 * extruded shapes, so they stand up in 3D like the buildings.
 */
/** A water area on screen with its bounding box (a quick test first, the polygon only when inside the box). */
internal class Wet(val poly: JSONArray, val w: Double, val e: Double, val s: Double, val n: Double)

object MapProps {
    /** The water areas the last rebuild found on screen (the fish swim in them). */
    @Volatile internal var lastWater: List<Wet> = emptyList()
    private const val SRC = "pulse-props"
    private const val LIGHT_SRC = "pulse-lamps"
    private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""
    private const val MAX_LAMPS = 450
    private const val MAX_TREES = 700   // fewer than before: thousands of little 3D shapes made crowded streets stutter while panning
    private val lampRoads = setOf("primary", "secondary", "tertiary", "minor")
    private val treeRoads = setOf("tertiary", "minor")

    /** The layers, added once after a style loads (under the 3D buildings' level, above the roads). */
    fun install(s: Style, night: Boolean) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getSource(LIGHT_SRC) == null) s.addSource(GeoJsonSource(LIGHT_SRC, EMPTY))
        if (s.getLayer("pulse-lamp-light") == null) s.addLayer(CircleLayer("pulse-lamp-light", LIGHT_SRC).withProperties(
            PropertyFactory.circleColor("#FFD27A"), PropertyFactory.circleBlur(1f),
            PropertyFactory.circleOpacity(if (night) 0.55f else 0f), PropertyFactory.circlePitchAlignment("map"),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.exponential(2), Expression.zoom(),
                Expression.stop(16, 4), Expression.stop(20, 60)))))
        if (s.getLayer("pulse-props") == null) {
            val layer = FillExtrusionLayer("pulse-props", SRC).withProperties(
                PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
                PropertyFactory.fillExtrusionHeight(Expression.get("h")),
                PropertyFactory.fillExtrusionBase(Expression.get("b")),
                PropertyFactory.fillExtrusionOpacity(1f))
            if (s.getLayer("pulse-3d") != null) s.addLayerBelow(layer, "pulse-3d") else s.addLayer(layer)
        }
    }

    fun clear(s: Style) {
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
    }

    /** Rebuild the lamps and trees for what is on screen (call on the main thread, when the camera stops). */
    suspend fun update(s: Style, area: LatLngBounds, night: Boolean) {
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        // the features are read on the main thread (MapLibre wants that), turned into text and built on a worker, so the map keeps moving
        val roadsF = runCatching { vs.querySourceFeatures(arrayOf("transportation"), null) }.getOrDefault(emptyList())
        val parkF = runCatching { vs.querySourceFeatures(arrayOf("park"), null) }.getOrDefault(emptyList())
        val coverF = runCatching { vs.querySourceFeatures(arrayOf("landcover"), null) }.getOrDefault(emptyList())
        // the sea, lakes and rivers: no tree or lamp stands in them (parks and woods that run into the water planted trees on it)
        val waterF = runCatching { vs.querySourceFeatures(arrayOf("water"), null) }.getOrDefault(emptyList())
        val (props, lights) = withContext(Dispatchers.Default) {
            val roads = roadsF.mapNotNull { runCatching { it.toJson() }.getOrNull() }
            val green = parkF.mapNotNull { runCatching { it.toJson() }.getOrNull() } +
                coverF.mapNotNull { runCatching { it.toJson() }.getOrNull() }.filter { it.contains("\"wood\"") || it.contains("\"forest\"") }
            val water = waterF.mapNotNull { runCatching { it.toJson() }.getOrNull() }
            build(roads, green, area, night, water)
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(props)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(lights)
    }

    private fun build(roads: List<String>, green: List<String>, area: LatLngBounds, night: Boolean, water: List<String> = emptyList()): Pair<String, String> {
        val out = JSONArray(); val lights = JSONArray()
        // the water areas on screen with their bounding boxes (a quick test first, the polygon only when inside the box)
        val wet = ArrayList<Wet>()
        for (j in water) {
            val g = runCatching { JSONObject(j).optJSONObject("geometry") }.getOrNull() ?: continue
            val polys = when (g.optString("type")) {
                "Polygon" -> listOf(g.getJSONArray("coordinates"))
                "MultiPolygon" -> g.getJSONArray("coordinates").let { a -> (0 until a.length()).map { a.getJSONArray(it) } }
                else -> emptyList()
            }
            for (poly in polys) {
                val outer = poly.optJSONArray(0) ?: continue
                var w = 180.0; var e = -180.0; var so = 90.0; var n = -90.0
                for (i in 0 until outer.length()) { val p = outer.getJSONArray(i); w = minOf(w, p.getDouble(0)); e = maxOf(e, p.getDouble(0)); so = minOf(so, p.getDouble(1)); n = maxOf(n, p.getDouble(1)) }
                if (e < area.longitudeWest || w > area.longitudeEast || n < area.latitudeSouth || so > area.latitudeNorth) continue
                wet += Wet(poly, w, e, so, n)
            }
        }
        lastWater = wet
        fun inWater(lon: Double, lat: Double) = wet.any { lon >= it.w && lon <= it.e && lat >= it.s && lat <= it.n && inPoly(lon, lat, it.poly) }
        val lat0 = area.center.latitude
        val mx = cos(Math.toRadians(lat0)) * 111320.0; val my = 110540.0
        fun inside(lon: Double, lat: Double) = lat in area.latitudeSouth..area.latitudeNorth && lon in area.longitudeWest..area.longitudeEast
        val seen = HashSet<Long>()   // tiles repeat the same street; one prop per 4 m cell
        fun fresh(lon: Double, lat: Double): Boolean = seen.add(((lon * mx / 4).toLong() shl 32) xor (lat * my / 4).toLong())
        var lamps = 0; var trees = 0
        val pole = if (night) "#3A3A3A" else "#5B6066"
        val head = if (night) "#FFE3A3" else "#C9CDD2"

        fun box(lon: Double, lat: Double, w: Double, d: Double, rot: Double, b: Double, h: Double, c: String) {
            val ring = JSONArray()
            val cr = cos(rot); val sr = sin(rot)
            listOf(-1.0 to -1.0, 1.0 to -1.0, 1.0 to 1.0, -1.0 to 1.0, -1.0 to -1.0).forEach { (a, e) ->
                val x = a * w / 2; val y = e * d / 2
                ring.put(JSONArray().put(lon + (x * cr - y * sr) / mx).put(lat + (x * sr + y * cr) / my))
            }
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", h).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
        }
        fun disc(lon: Double, lat: Double, r: Double, b: Double, h: Double, c: String) {
            val ring = JSONArray()
            for (i in 0..8) { val a = i * PI / 4; ring.put(JSONArray().put(lon + r * cos(a) / mx).put(lat + r * sin(a) / my)) }
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", h).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
        }
        fun tree(lon: Double, lat: Double, seed: Int) {
            if (trees >= MAX_TREES || !inside(lon, lat) || inWater(lon, lat) || !fresh(lon, lat)) return
            trees++
            val big = 1.0 + (seed and 3) * 0.18
            val crown = listOf("#2F6B34", "#3B7A3A", "#285E2E", "#4C8A3F")[seed and 3].let { if (night) "#1C3A20" else it }
            disc(lon, lat, 0.35, 0.0, 2.6 * big, if (night) "#2A1E14" else "#6B4A2E")
            disc(lon, lat, 2.4 * big, 2.2 * big, 7.5 * big, crown)
            disc(lon, lat, 1.5 * big, 7.5 * big, 9.2 * big, crown)
        }

        for (j in roads) {
            if (lamps >= MAX_LAMPS && trees >= MAX_TREES) break
            val f = runCatching { JSONObject(j) }.getOrNull() ?: continue
            val cls = f.optJSONObject("properties")?.optString("class") ?: continue
            if (cls !in lampRoads) continue
            val brunnel = f.optJSONObject("properties")?.optString("brunnel") ?: ""
            if (brunnel == "tunnel" || brunnel == "bridge") continue
            val g = f.optJSONObject("geometry") ?: continue
            val lines = when (g.optString("type")) {
                "LineString" -> listOf(g.getJSONArray("coordinates"))
                "MultiLineString" -> g.getJSONArray("coordinates").let { a -> (0 until a.length()).map { a.getJSONArray(it) } }
                else -> emptyList()
            }
            val half = when (cls) { "primary" -> 9.0; "secondary" -> 8.0; "tertiary" -> 6.5; else -> 5.0 }
            for (line in lines) {
                var carry = 17.5; var side = 1
                for (i in 0 until line.length() - 1) {
                    val a = line.getJSONArray(i); val b = line.getJSONArray(i + 1)
                    val ax = a.getDouble(0); val ay = a.getDouble(1); val bx = b.getDouble(0); val by = b.getDouble(1)
                    val dx = (bx - ax) * mx; val dy = (by - ay) * my; val len = sqrt(dx * dx + dy * dy)
                    if (len < 0.5) continue
                    val nx = -dy / len; val ny = dx / len; val rot = kotlin.math.atan2(dy, dx)
                    var t = carry
                    while (t < len) {
                        val px = ax + dx * t / len / mx; val py = ay + dy * t / len / my
                        if (lamps < MAX_LAMPS) {
                            val lx = px + nx * half * side / mx; val ly = py + ny * half * side / my
                            if (inside(lx, ly) && fresh(lx, ly)) {
                                lamps++
                                box(lx, ly, 0.45, 0.45, rot, 0.0, 6.5, pole)
                                // the arm and the lamp head reach over the street
                                box(lx - nx * side * 0.9 / mx, ly - ny * side * 0.9 / my, 0.4, 2.0, rot, 6.3, 6.6, pole)
                                box(lx - nx * side * 1.7 / mx, ly - ny * side * 1.7 / my, 0.9, 0.5, rot, 6.0, 6.35, head)
                                lights.put(MapNav.pointJson(ly - ny * side * 1.7 / my, lx - nx * side * 1.7 / mx))
                            }
                        }
                        if (cls in treeRoads) {
                            // trees on the other side, between the lamps
                            val tx = px + dx * 8 / len / mx - nx * (half + 1.5) * side / mx; val ty = py + dy * 8 / len / my - ny * (half + 1.5) * side / my
                            tree(tx, ty, (abs(tx * 1e5).toInt() + abs(ty * 1e5).toInt()))
                        }
                        side = -side; t += 35.0
                    }
                    carry = t - len
                }
            }
        }

        // parks and woods: trees on a loose grid inside each area
        for (j in green) {
            if (trees >= MAX_TREES) break
            val f = runCatching { JSONObject(j) }.getOrNull() ?: continue
            val g = f.optJSONObject("geometry") ?: continue
            val polys = when (g.optString("type")) {
                "Polygon" -> listOf(g.getJSONArray("coordinates"))
                "MultiPolygon" -> g.getJSONArray("coordinates").let { a -> (0 until a.length()).map { a.getJSONArray(it) } }
                else -> emptyList()
            }
            for (poly in polys) {
                val outer = poly.optJSONArray(0) ?: continue
                var w = 180.0; var e = -180.0; var so = 90.0; var n = -90.0
                for (i in 0 until outer.length()) { val p = outer.getJSONArray(i); w = minOf(w, p.getDouble(0)); e = maxOf(e, p.getDouble(0)); so = minOf(so, p.getDouble(1)); n = maxOf(n, p.getDouble(1)) }
                w = maxOf(w, area.longitudeWest); e = minOf(e, area.longitudeEast); so = maxOf(so, area.latitudeSouth); n = minOf(n, area.latitudeNorth)
                if (w >= e || so >= n) continue
                val step = 14.0
                var y = so; var row = 0
                while (y < n && trees < MAX_TREES) {
                    var x = w + (if (row % 2 == 0) 0.0 else step / 2 / mx)
                    while (x < e && trees < MAX_TREES) {
                        val jx = x + (((x * 7e5).toInt() % 5) - 2) / mx; val jy = y + (((y * 7e5).toInt() % 5) - 2) / my
                        if (inPoly(jx, jy, poly)) tree(jx, jy, (abs(jx * 1e5).toInt() xor abs(jy * 1e5).toInt()))
                        x += step / mx
                    }
                    y += step / my; row++
                }
            }
        }
        fun fc(a: JSONArray) = JSONObject().put("type", "FeatureCollection").put("features", a).toString()
        return fc(out) to fc(lights)
    }

    /** Even-odd test against the outer ring and its holes. */
    internal fun inPoly(x: Double, y: Double, poly: JSONArray): Boolean {
        var inside = false
        for (r in 0 until poly.length()) {
            val ring = poly.getJSONArray(r); var j = ring.length() - 1
            for (i in 0 until ring.length()) {
                val pi = ring.getJSONArray(i); val pj = ring.getJSONArray(j)
                val xi = pi.getDouble(0); val yi = pi.getDouble(1); val xj = pj.getDouble(0); val yj = pj.getDouble(1)
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
                j = i
            }
        }
        return inside
    }
}
