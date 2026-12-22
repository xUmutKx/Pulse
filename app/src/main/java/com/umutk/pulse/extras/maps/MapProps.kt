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
    /** Footways, squares and side streets the last rebuild found on screen (lon, lat, lon, lat, sidewalk offset m): people walk on them. */
    @Volatile internal var lastWalks: List<DoubleArray> = emptyList()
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
        // the pools of light lie on the street under the buildings' level: a building in front hides them (they showed through the
        // walls and over the roofs before, as loose yellow blobs)
        if (s.getLayer("pulse-lamp-light") == null) CircleLayer("pulse-lamp-light", LIGHT_SRC).withProperties(
            // the warm, saturated amber of a sodium street lamp (the usual light of a Turkish street at night), brighter than before
            PropertyFactory.circleColor("#FFB347"), PropertyFactory.circleBlur(1f),
            PropertyFactory.circleOpacity(if (night) 0.68f else 0f), PropertyFactory.circlePitchAlignment("map"),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.exponential(2), Expression.zoom(),
                Expression.stop(16, 4), Expression.stop(20, 60)))).let { l ->
            val under = s.layers.firstOrNull { it is FillExtrusionLayer }?.id
            if (under != null) s.addLayerBelow(l, under) else s.addLayer(l)
        }
        if (s.getLayer("pulse-props") == null) {
            val layer = FillExtrusionLayer("pulse-props", SRC).withProperties(
                PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
                PropertyFactory.fillExtrusionHeight(Expression.get("h")),
                PropertyFactory.fillExtrusionBase(Expression.get("b")),
                PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = 15f }   // too small to see from farther
            if (s.getLayer("pulse-3d") != null) s.addLayerBelow(layer, "pulse-3d") else s.addLayer(layer)
        }
    }

    fun clear(s: Style) {
        lastWalks = emptyList()
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(EMPTY)
    }

    /** The lamps, trees and terraces of a city Pulse draws itself, in [area]; none of them stands in or on a building. */
    internal suspend fun update(s: Style, area: LatLngBounds, night: Boolean, city: CityTiles.City) {
        (s.getLayer("pulse-lamp-light") as? CircleLayer)?.setProperties(PropertyFactory.circleOpacity(if (night) 0.68f else 0f))
        val (props, lights) = withContext(Dispatchers.Default) {
            fun near(r: DoubleArray): Boolean { var w = 999.0; var e = -999.0; var so = 999.0; var n = -999.0
                for (i in 0 until r.size / 2) { val x = r[i * 2]; val y = r[i * 2 + 1]; if (x < w) w = x; if (x > e) e = x; if (y < so) so = y; if (y > n) n = y }
                return e > area.longitudeWest && w < area.longitudeEast && n > area.latitudeSouth && so < area.latitudeNorth }
            fun ring(r: DoubleArray) = JSONArray().apply { for (i in 0 until r.size / 2) put(JSONArray().put(r[i * 2]).put(r[i * 2 + 1])) }
            fun text(l: String, keep: (CityTiles.Shape) -> Boolean = { true }) = city.layer(l).filter(keep).mapNotNull { f ->
                val ps = f.parts.filter { near(it[0]) }; if (ps.isEmpty() || f.kind == 1) return@mapNotNull null
                val g = JSONArray(); ps.forEach { p -> if (f.kind == 2) g.put(ring(p[0])) else g.put(JSONArray().apply { p.forEach { put(ring(it)) } }) }
                JSONObject().put("properties", JSONObject().put("class", f.text("class")).put("brunnel", f.text("brunnel")))
                    .put("geometry", JSONObject().put("type", if (f.kind == 2) "MultiLineString" else "MultiPolygon").put("coordinates", g)).toString() }
            val eats = setOf("cafe", "restaurant", "fast_food", "bar", "pub", "beer", "ice_cream", "bakery")
            build(text("transportation"), text("park") + text("landcover") { it.text("class").let { c -> c == "wood" || c == "forest" } }, area, night, text("water"),
                city.layer("poi").filter { it.kind == 1 && it.text("class") in eats }.map { it.parts[0][0] }) { x, y, pad -> city.built(x, y, pad) }
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(props)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(lights)
    }

    /** Rebuild the lamps and trees for what is on screen (call on the main thread, when the camera stops). */
    suspend fun update(s: Style, area: LatLngBounds, night: Boolean) {
        // the glow's own opacity is a paint property, not part of the data: without this it stayed at whatever it was when the style first
        // loaded, so switching night on or off later never actually turned the street lights on or off
        (s.getLayer("pulse-lamp-light") as? CircleLayer)?.setProperties(PropertyFactory.circleOpacity(if (night) 0.68f else 0f))
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        // the features are read on the main thread (MapLibre wants that), turned into text and built on a worker, so the map keeps moving
        val roadsF = runCatching { vs.querySourceFeatures(arrayOf("transportation"), null) }.getOrDefault(emptyList())
        val parkF = runCatching { vs.querySourceFeatures(arrayOf("park"), null) }.getOrDefault(emptyList())
        val coverF = runCatching { vs.querySourceFeatures(arrayOf("landcover"), null) }.getOrDefault(emptyList())
        // the sea, lakes and rivers: no tree or lamp stands in them (parks and woods that run into the water planted trees on it)
        val waterF = runCatching { vs.querySourceFeatures(arrayOf("water"), null) }.getOrDefault(emptyList())
        // cafés, restaurants and bars: tables, chairs and umbrellas or an awning out on the pavement
        val poiF = runCatching { vs.querySourceFeatures(arrayOf("poi"), Expression.match(Expression.get("class"), Expression.literal(false),
            Expression.stop("cafe", true), Expression.stop("restaurant", true), Expression.stop("fast_food", true), Expression.stop("bar", true),
            Expression.stop("pub", true), Expression.stop("beer", true), Expression.stop("ice_cream", true), Expression.stop("bakery", true))) }.getOrDefault(emptyList())
        val (props, lights) = withContext(Dispatchers.Default) {
            val roads = roadsF.mapNotNull { runCatching { it.toJson() }.getOrNull() }
            val green = parkF.mapNotNull { runCatching { it.toJson() }.getOrNull() } +
                coverF.mapNotNull { runCatching { it.toJson() }.getOrNull() }.filter { it.contains("\"wood\"") || it.contains("\"forest\"") }
            val water = waterF.mapNotNull { runCatching { it.toJson() }.getOrNull() }
            val eat = poiF.mapNotNull { f -> runCatching { (f.geometry() as? org.maplibre.geojson.Point)?.let { doubleArrayOf(it.longitude(), it.latitude()) } }.getOrNull() }
            build(roads, green, area, night, water, eat)
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(props)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(lights)
    }

    private fun build(roads: List<String>, green: List<String>, area: LatLngBounds, night: Boolean, water: List<String> = emptyList(),
                      eat: List<DoubleArray> = emptyList(), built: (Double, Double, Double) -> Boolean = { _, _, _ -> false }): Pair<String, String> {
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
        val pole = if (night) "#8A8D93" else "#5B6066"   // a pole you can see at night too (only the lamp heads showed, floating)
        val segs = ArrayList<DoubleArray>()   // street pieces (lon, lat, lon, lat, half width) for the terraces to face
        val head = if (night) "#FFC24D" else "#C9CDD2"   // a more saturated amber: more visible, closer to a real sodium lamp
        // the small shop signs that line a Turkish shopping street: a backlit board in a few local colours (bakkal/eczane/banka style)
        val signPalette = listOf(0xC8372D to 0xFFFFFF, 0x2E8B57 to 0xFFFFFF, 0x1F5FA8 to 0xFFE9A8, 0xE0A030 to 0x3A2A10, 0xB03060 to 0xFFF4E0)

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
            if (trees >= MAX_TREES || !inside(lon, lat) || inWater(lon, lat) || built(lon, lat, 1.8) || !fresh(lon, lat)) return
            trees++
            val big = 1.0 + (seed and 3) * 0.18
            val crown = listOf("#2F6B34", "#3B7A3A", "#285E2E", "#4C8A3F")[seed and 3].let { if (night) "#1C3A20" else it }
            disc(lon, lat, 0.35, 0.0, 2.6 * big, if (night) "#2A1E14" else "#6B4A2E")
            disc(lon, lat, 2.4 * big, 2.2 * big, 7.5 * big, crown)
            disc(lon, lat, 1.5 * big, 7.5 * big, 9.2 * big, crown)
        }
        fun sign(lon: Double, lat: Double, rot: Double, seed: Int) {
            if (!inside(lon, lat) || inWater(lon, lat) || built(lon, lat, .8) || !fresh(lon, lat)) return
            val (base, glow) = signPalette[((seed % signPalette.size) + signPalette.size) % signPalette.size]
            val board = String.format("#%06X", 0xFFFFFF and base)
            val lit = if (night) String.format("#%06X", 0xFFFFFF and glow) else board
            // a pole and, up on it, a lit shop sign of the kind a small Turkish street has every few doors
            box(lon, lat, 0.12, 0.12, rot, 0.0, 2.6, pole)
            box(lon, lat, 1.6, 0.18, rot, 2.5, 3.3, board)
            box(lon, lat, 1.3, 0.1, rot, 2.65, 3.15, lit)
        }

        // where people walk: footways and squares down the middle, streets on the pavement beside them
        val walks = ArrayList<DoubleArray>()
        for (j in roads) {
            if (walks.size >= 3000) break
            val f = runCatching { JSONObject(j) }.getOrNull() ?: continue
            val pr = f.optJSONObject("properties") ?: continue
            val off = when (pr.optString("class")) { "path", "pedestrian", "footway" -> 0.0; "minor", "service" -> 4.0; "tertiary" -> 6.0; "secondary" -> 8.5; else -> continue }
            if (pr.optString("brunnel") == "tunnel") continue
            val g = f.optJSONObject("geometry") ?: continue
            val lines = when (g.optString("type")) {
                "LineString" -> listOf(g.getJSONArray("coordinates"))
                "MultiLineString" -> g.getJSONArray("coordinates").let { a -> (0 until a.length()).map { a.getJSONArray(it) } }
                else -> emptyList()
            }
            for (line in lines) for (i in 0 until line.length() - 1) {
                val a = line.getJSONArray(i); val b = line.getJSONArray(i + 1)
                if (!inside(a.getDouble(0), a.getDouble(1))) continue
                walks += doubleArrayOf(a.getDouble(0), a.getDouble(1), b.getDouble(0), b.getDouble(1), off)
            }
        }
        lastWalks = walks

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
            if (segs.size < 6000) for (line in lines) for (i in 0 until line.length() - 1) {
                val a = line.getJSONArray(i); val b = line.getJSONArray(i + 1)
                segs += doubleArrayOf(a.getDouble(0), a.getDouble(1), b.getDouble(0), b.getDouble(1), half)
            }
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
                            if (inside(lx, ly) && !built(lx, ly, .5) && fresh(lx, ly)) {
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
                        if (cls == "tertiary" || cls == "secondary") {
                            // a shop sign now and then, a bit further out than the lamp, where a shopfront would stand
                            val h2 = (abs(px * 1e5).toInt() xor abs(py * 1e5).toInt() * 7)
                            if (((h2 % 5) + 5) % 5 == 1) { val sx = px + nx * (half + 2.4) * side / mx; val sy = py + ny * (half + 2.4) * side / my; sign(sx, sy, rot, h2) }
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
        // terraces: a café's tables on the pavement in front of it, between the place and its street
        var terraces = 0
        for (pt in eat) {
            if (terraces >= 70) break
            val px = pt[0]; val py = pt[1]
            if (!inside(px, py)) continue
            var bd = 30.0; var best: DoubleArray? = null; var bt = 0.0
            for (sg in segs) {
                val dx = (sg[2] - sg[0]) * mx; val dy = (sg[3] - sg[1]) * my; val l2 = dx * dx + dy * dy
                if (l2 < 0.25) continue
                val qx = (px - sg[0]) * mx; val qy = (py - sg[1]) * my
                val t = ((qx * dx + qy * dy) / l2).coerceIn(0.0, 1.0)
                val d = kotlin.math.hypot(qx - dx * t, qy - dy * t)
                if (d < bd) { bd = d; best = sg; bt = t }
            }
            val sg = best ?: continue
            val dx = (sg[2] - sg[0]) * mx; val dy = (sg[3] - sg[1]) * my; val len = sqrt(dx * dx + dy * dy)
            val fx = sg[0] + (sg[2] - sg[0]) * bt; val fy = sg[1] + (sg[3] - sg[1]) * bt
            // which side of the street the place is on, and the pavement on that side
            var nx = -dy / len; var ny = dx / len
            if (((px - fx) * mx) * nx + ((py - fy) * my) * ny < 0) { nx = -nx; ny = -ny }
            val off = minOf(sg[4] + 2.2, maxOf(bd - 1.5, sg[4] + 0.8))
            val cx = fx + nx * off / mx; val cy = fy + ny * off / my
            if (built(cx, cy, 1.6) || !fresh(cx, cy) || inWater(cx, cy)) continue
            terraces++
            val rot = kotlin.math.atan2(dy, dx); val ux = dx / len; val uy = dy / len
            val seed = (abs(px * 1e6).toLong() xor abs(py * 1e6).toLong()).toInt() and 0x7fffffff
            val canopy = listOf("#C8372D", "#F2EDE4", "#2F6B4A", "#2B4C7E", "#E0A030", "#7A2E4A")[seed % 6].let { if (night) "#8A6A50" else it }
            val wood = if (night) "#5A4636" else "#8B6A4A"; val chair = if (night) "#6A6A70" else listOf("#3A3A3A", "#B5552E", "#6B8E5A")[seed % 3]
            fun at(along: Double, across: Double) = doubleArrayOf(cx + (ux * along + nx * across) / mx, cy + (uy * along + ny * across) / my)
            val n = 2 + seed % 3
            if (seed % 4 == 0) {
                // an awning (gölgelik) on four posts over the whole terrace, striped
                val w = n * 2.6
                for ((a, b) in listOf(-w / 2 to -1.2, w / 2 to -1.2, -w / 2 to 1.2, w / 2 to 1.2)) at(a, b).let { box(it[0], it[1], 0.15, 0.15, rot, 0.0, 2.5, wood) }
                var k = 0; var a = -w / 2
                while (a < w / 2) { at(a + 0.4, 0.0).let { box(it[0], it[1], 0.8, 2.8, rot, 2.5, 2.65, if (k % 2 == 0) canopy else (if (night) "#9A948A" else "#FFFFFF")) }; a += 0.8; k++ }
            }
            for (i in 0 until n) {
                val c = at((i - (n - 1) / 2.0) * 2.6, 0.0)
                disc(c[0], c[1], 0.07, 0.0, 0.72, wood)                    // the table leg
                disc(c[0], c[1], 0.45, 0.72, 0.78, if (night) "#7A7066" else "#EDE6DA")   // the table top
                for (sgn in listOf(-1.0, 1.0)) {
                    val ch = at((i - (n - 1) / 2.0) * 2.6 + sgn * 0.75, 0.0)
                    box(ch[0], ch[1], 0.42, 0.42, rot, 0.0, 0.45, chair)  // the seat
                    at((i - (n - 1) / 2.0) * 2.6 + sgn * 0.98, 0.0).let { box(it[0], it[1], 0.06, 0.42, rot, 0.45, 0.95, chair) }   // the back
                }
                if (seed % 4 != 0) {
                    // a parasol: its pole and a round canopy that slopes down to the edge
                    disc(c[0], c[1], 0.05, 0.78, 2.3, if (night) "#8A8D93" else "#DDDDDD")
                    disc(c[0], c[1], 1.25, 2.1, 2.2, canopy)
                    disc(c[0], c[1], 0.8, 2.2, 2.35, canopy)
                    disc(c[0], c[1], 0.3, 2.35, 2.45, canopy)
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
