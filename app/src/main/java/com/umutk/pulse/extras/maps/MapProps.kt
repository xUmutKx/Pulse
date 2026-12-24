package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
internal class Wet(val poly: List<DoubleArray>, val w: Double, val e: Double, val s: Double, val n: Double)

/**
 * One street, park or water area as plain numbers: [parts] are its lines (one array of lon, lat, lon, lat each) or its areas (the outer ring, then the holes).
 * It used to go through JSON text and back, twice: near the sea and the woods (Helsinki) one look at the map made close to half a gigabyte of rubbish, and Maps ran out of memory.
 */
internal class Lay(val cls: String, val brunnel: String, val parts: List<List<DoubleArray>>)

object MapProps {
    /** Trees, parks and fields are drawn (Maps > layers > Parks, fields); off: only the streets and the buildings. */
    @Volatile var greens = false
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
    private val roadsUsed = lampRoads + setOf("path", "pedestrian", "footway", "service")

    /** A shape of the map's own tiles as plain numbers. */
    private fun lay(f: org.maplibre.geojson.Feature): Lay? = runCatching {
        fun ring(l: List<org.maplibre.geojson.Point>) = DoubleArray(l.size * 2) { i -> l[i / 2].let { p -> if (i % 2 == 0) p.longitude() else p.latitude() } }
        val parts = when (val g = f.geometry()) {
            is org.maplibre.geojson.LineString -> listOf(listOf(ring(g.coordinates()))); is org.maplibre.geojson.MultiLineString -> g.coordinates().map { listOf(ring(it)) }
            is org.maplibre.geojson.Polygon -> listOf(g.coordinates().map(::ring)); is org.maplibre.geojson.MultiPolygon -> g.coordinates().map { p -> p.map(::ring) }
            else -> return null }
        fun s(k: String) = if (f.hasNonNullValueForProperty(k)) f.getStringProperty(k) else ""
        Lay(s("class"), s("brunnel"), parts)
    }.getOrNull()

    /** The layers, added once after a style loads (under the 3D buildings' level, above the roads). */
    /** [night]: the lamps' pools of light show; they are off with the city's lights off (a black ground alone does not light them). */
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
            // from farther out the pools are a few pixels wide and lie about as loose yellow dots: street level only
            l.minZoom = 15.6f
            val under = s.layers.firstOrNull { it is FillExtrusionLayer }?.id
            if (under != null) s.addLayerBelow(l, under) else s.addLayer(l)
        }
        (s.getLayer("pulse-lamp-light") as? CircleLayer)?.setProperties(PropertyFactory.circleOpacity(if (night) 0.68f else 0f))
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
    internal suspend fun update(s: Style, area: LatLngBounds, night: Boolean, city: CityTiles.City, lit: Boolean = night) {
        (s.getLayer("pulse-lamp-light") as? CircleLayer)?.setProperties(PropertyFactory.circleOpacity(if (lit) 0.68f else 0f))
        val (props, lights) = withContext(Dispatchers.Default) {
            fun near(r: DoubleArray): Boolean { var w = 999.0; var e = -999.0; var so = 999.0; var n = -999.0
                for (i in 0 until r.size / 2) { val x = r[i * 2]; val y = r[i * 2 + 1]; if (x < w) w = x; if (x > e) e = x; if (y < so) so = y; if (y > n) n = y }
                return e > area.longitudeWest && w < area.longitudeEast && n > area.latitudeSouth && so < area.latitudeNorth }
            fun lay(l: String, kind: Int, keep: (String) -> Boolean) = city.layer(l).mapNotNull { f -> val c = f.text("class")
                if (f.kind != kind || !keep(c)) null else f.parts.filter { near(it[0]) }.takeIf { it.isNotEmpty() }?.let { Lay(c, f.text("brunnel"), it) } }
            val eats = setOf("cafe", "restaurant", "fast_food", "bar", "pub", "beer", "ice_cream", "bakery")
            build(lay("transportation", 2) { it in roadsUsed }, if (!greens) emptyList() else lay("park", 3) { true } + lay("landcover", 3) { it == "wood" || it == "forest" }, area, night, lay("water", 3) { true },
                city.layer("poi").filter { it.kind == 1 && it.text("class") in eats }.map { it.parts[0][0] }, lit) { x, y, pad -> city.built(x, y, pad) }
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(props)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(lights)
    }

    /** Rebuild the lamps and trees for what is on screen (call on the main thread, when the camera stops). */
    suspend fun update(s: Style, area: LatLngBounds, night: Boolean, lit: Boolean = night) {
        // the glow's own opacity is a paint property, not part of the data: without this it stayed at whatever it was when the style first
        // loaded, so switching night on or off later never actually turned the street lights on or off
        (s.getLayer("pulse-lamp-light") as? CircleLayer)?.setProperties(PropertyFactory.circleOpacity(if (lit) 0.68f else 0f))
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
            val roads = roadsF.mapNotNull(::lay).filter { it.cls in roadsUsed }
            val green = if (!greens) emptyList() else parkF.mapNotNull(::lay) + coverF.mapNotNull(::lay).filter { it.cls == "wood" || it.cls == "forest" }
            val water = waterF.mapNotNull(::lay)
            val eat = poiF.mapNotNull { f -> runCatching { (f.geometry() as? org.maplibre.geojson.Point)?.let { doubleArrayOf(it.longitude(), it.latitude()) } }.getOrNull() }
            build(roads, green, area, night, water, eat, lit)
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(props)
        (s.getSource(LIGHT_SRC) as? GeoJsonSource)?.setGeoJson(lights)
    }

    private fun build(roads: List<Lay>, green: List<Lay>, area: LatLngBounds, night: Boolean, water: List<Lay> = emptyList(),
                      eat: List<DoubleArray> = emptyList(), lit: Boolean = night, built: (Double, Double, Double) -> Boolean = { _, _, _ -> false }): Pair<String, String> {
        val out = StringBuilder(1 shl 18); val lights = StringBuilder(1 shl 14)
        // the water areas on screen with their bounding boxes (a quick test first, the polygon only when inside the box)
        val wet = ArrayList<Wet>()
        for (l in water) for (poly in l.parts) {
            val o = poly[0]; var w = 180.0; var e = -180.0; var so = 90.0; var n = -90.0
            for (i in 0 until o.size / 2) { val x = o[i * 2]; val y = o[i * 2 + 1]; if (x < w) w = x; if (x > e) e = x; if (y < so) so = y; if (y > n) n = y }
            if (e < area.longitudeWest || w > area.longitudeEast || n < area.latitudeSouth || so > area.latitudeNorth) continue
            wet += Wet(poly, w, e, so, n)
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
        val head = if (lit) "#FFC24D" else if (night) "#6A6D73" else "#C9CDD2"   // a saturated sodium amber, only with the city's lights on
        // the small shop signs that line a Turkish shopping street: a backlit board in a few local colours (bakkal/eczane/banka style)
        val signPalette = listOf(0xC8372D to 0xFFFFFF, 0x2E8B57 to 0xFFFFFF, 0x1F5FA8 to 0xFFE9A8, 0xE0A030 to 0x3A2A10, 0xB03060 to 0xFFF4E0)

        fun round(v: Double) = Math.round(v * 1e7) / 1e7   // a centimetre
        fun open() { if (out.isNotEmpty()) out.append(','); out.append("{\"type\":\"Feature\",\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[") }
        fun at(first: Boolean, lon: Double, lat: Double) { if (!first) out.append(','); out.append('[').append(round(lon)).append(',').append(round(lat)).append(']') }
        fun shut(b: Double, h: Double, c: String) { out.append("]]},\"properties\":{\"b\":").append(Math.round(b * 100) / 100.0).append(",\"h\":").append(Math.round(h * 100) / 100.0).append(",\"c\":\"").append(c).append("\"}}") }
        fun box(lon: Double, lat: Double, w: Double, d: Double, rot: Double, b: Double, h: Double, c: String) {
            val cr = cos(rot); val sr = sin(rot); open()
            for (i in 0..4) { val x = (if (i == 1 || i == 2) w else -w) / 2; val y = (if (i == 2 || i == 3) d else -d) / 2; at(i == 0, lon + (x * cr - y * sr) / mx, lat + (x * sr + y * cr) / my) }
            shut(b, h, c)
        }
        fun disc(lon: Double, lat: Double, r: Double, b: Double, h: Double, c: String) {
            open(); for (i in 0..8) { val a = (i % 8) * PI / 4; at(i == 0, lon + r * cos(a) / mx, lat + r * sin(a) / my) }
            shut(b, h, c)
        }
        // the trees already standing, by 8 m cell: a new one too close to another is left out, or their crowns ran into one lump
        val stood = HashMap<Long, MutableList<DoubleArray>>()
        fun crowded(x: Double, y: Double): Boolean {
            val cx = Math.floor(x / 8).toLong(); val cy = Math.floor(y / 8).toLong()
            for (i in -1L..1L) for (j in -1L..1L) stood[((cx + i) shl 32) xor ((cy + j) and 0xFFFFFFFFL)]?.forEach { if (Math.hypot(it[0] - x, it[1] - y) < 6.5) return true }
            stood.getOrPut((cx shl 32) xor (cy and 0xFFFFFFFFL)) { ArrayList() }.add(doubleArrayOf(x, y)); return false
        }
        fun tree(lon: Double, lat: Double, seed: Int) {
            if (trees >= MAX_TREES || !inside(lon, lat) || inWater(lon, lat) || built(lon, lat, 3.0) || crowded(lon * mx, lat * my) || !fresh(lon, lat)) return
            trees++
            val big = 1.0 + (seed and 3) * 0.18
            val crown = listOf("#1F4A24", "#27552A", "#1B411F", "#32602C")[seed and 3].let { if (night) "#122816" else it }
            disc(lon, lat, 0.35, 0.0, 2.6 * big, if (night) "#2A1E14" else "#6B4A2E")
            disc(lon, lat, 2.4 * big, 2.2 * big, 7.5 * big, crown)
            disc(lon, lat, 1.5 * big, 7.5 * big, 9.2 * big, crown)
        }
        fun sign(lon: Double, lat: Double, rot: Double, seed: Int) {
            if (!inside(lon, lat) || inWater(lon, lat) || built(lon, lat, .8) || !fresh(lon, lat)) return
            val (base, glow) = signPalette[((seed % signPalette.size) + signPalette.size) % signPalette.size]
            val board = String.format("#%06X", 0xFFFFFF and base)
            val glowing = if (lit) String.format("#%06X", 0xFFFFFF and glow) else board
            // a pole and, up on it, a lit shop sign of the kind a small Turkish street has every few doors
            box(lon, lat, 0.12, 0.12, rot, 0.0, 2.6, pole)
            box(lon, lat, 1.6, 0.18, rot, 2.5, 3.3, board)
            box(lon, lat, 1.3, 0.1, rot, 2.65, 3.15, glowing)
        }

        // where people walk: footways and squares down the middle, streets on the pavement beside them
        val walks = ArrayList<DoubleArray>()
        for (f in roads) {
            if (walks.size >= 3000) break
            val off = when (f.cls) { "path", "pedestrian", "footway" -> 0.0; "minor", "service" -> 4.0; "tertiary" -> 6.0; "secondary" -> 8.5; else -> continue }
            if (f.brunnel == "tunnel") continue
            for (p in f.parts) { val l = p[0]; for (i in 0 until l.size / 2 - 1) if (inside(l[i * 2], l[i * 2 + 1])) walks += doubleArrayOf(l[i * 2], l[i * 2 + 1], l[i * 2 + 2], l[i * 2 + 3], off) }
        }
        lastWalks = walks

        for (f in roads) {
            if (lamps >= MAX_LAMPS && trees >= MAX_TREES) break
            val cls = f.cls
            if (cls !in lampRoads || f.brunnel == "tunnel" || f.brunnel == "bridge") continue
            val half = when (cls) { "primary" -> 9.0; "secondary" -> 8.0; "tertiary" -> 6.5; else -> 5.0 }
            if (segs.size < 6000) for (p in f.parts) { val l = p[0]; for (i in 0 until l.size / 2 - 1) segs += doubleArrayOf(l[i * 2], l[i * 2 + 1], l[i * 2 + 2], l[i * 2 + 3], half) }
            for (part in f.parts) {
                val line = part[0]
                var carry = 17.5; var side = 1
                for (i in 0 until line.size / 2 - 1) {
                    val ax = line[i * 2]; val ay = line[i * 2 + 1]; val bx = line[i * 2 + 2]; val by = line[i * 2 + 3]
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
                                if (lights.isNotEmpty()) lights.append(',')
                                lights.append("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[").append(round(lx - nx * side * 1.7 / mx)).append(',').append(round(ly - ny * side * 1.7 / my)).append("]}}")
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
        for (f in green) {
            if (trees >= MAX_TREES) break
            for (poly in f.parts) {
                val outer = poly[0]
                var w = 180.0; var e = -180.0; var so = 90.0; var n = -90.0
                for (i in 0 until outer.size / 2) { val x = outer[i * 2]; val y = outer[i * 2 + 1]; if (x < w) w = x; if (x > e) e = x; if (y < so) so = y; if (y > n) n = y }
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
            fun spot(along: Double, across: Double) = doubleArrayOf(cx + (ux * along + nx * across) / mx, cy + (uy * along + ny * across) / my)
            val n = 2 + seed % 3
            if (seed % 4 == 0) {
                // an awning (gölgelik) on four posts over the whole terrace, striped
                val w = n * 2.6
                for ((a, b) in listOf(-w / 2 to -1.2, w / 2 to -1.2, -w / 2 to 1.2, w / 2 to 1.2)) spot(a, b).let { box(it[0], it[1], 0.15, 0.15, rot, 0.0, 2.5, wood) }
                var k = 0; var a = -w / 2
                while (a < w / 2) { spot(a + 0.4, 0.0).let { box(it[0], it[1], 0.8, 2.8, rot, 2.5, 2.65, if (k % 2 == 0) canopy else (if (night) "#9A948A" else "#FFFFFF")) }; a += 0.8; k++ }
            }
            for (i in 0 until n) {
                val c = spot((i - (n - 1) / 2.0) * 2.6, 0.0)
                disc(c[0], c[1], 0.07, 0.0, 0.72, wood)                    // the table leg
                disc(c[0], c[1], 0.45, 0.72, 0.78, if (night) "#7A7066" else "#EDE6DA")   // the table top
                for (sgn in listOf(-1.0, 1.0)) {
                    val ch = spot((i - (n - 1) / 2.0) * 2.6 + sgn * 0.75, 0.0)
                    box(ch[0], ch[1], 0.42, 0.42, rot, 0.0, 0.45, chair)  // the seat
                    spot((i - (n - 1) / 2.0) * 2.6 + sgn * 0.98, 0.0).let { box(it[0], it[1], 0.06, 0.42, rot, 0.45, 0.95, chair) }   // the back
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
        fun fc(a: StringBuilder) = "{\"type\":\"FeatureCollection\",\"features\":[" + a + "]}"
        return fc(out) to fc(lights)
    }

    /** Even-odd test against the outer ring and its holes. */
    internal fun inPoly(x: Double, y: Double, poly: List<DoubleArray>): Boolean {
        var inside = false
        for (ring in poly) { val n = ring.size / 2; var j = n - 1
            for (i in 0 until n) {
                val yi = ring[i * 2 + 1]; val yj = ring[j * 2 + 1]
                if ((yi > y) != (yj > y) && x < (ring[j * 2] - ring[i * 2]) * (y - yi) / (yj - yi) + ring[i * 2]) inside = !inside
                j = i
            }
        }
        return inside
    }
}
