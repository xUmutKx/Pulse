package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Roofs drawn by Pulse on the small houses of the buildings in view: a pitched roof (a ridge on top of two or three stepped tiers, so the
 * silhouette peaks), a flat parapet on some, and a chimney on some of them. Not every house: the pick is by the building's id, so a street
 * mixes plain flat roofs, gables, hips and chimneys. Rebuilt when the camera stops, close up only.
 */
object MapRoofs {
    private const val SRC = "pulse-roofs"
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    private const val MAX = 400

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer("pulse-roofs") == null) s.addLayer(FillExtrusionLayer("pulse-roofs", SRC).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))),
            PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = 14.4f })
    }

    fun clear(s: Style) { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) }

    private val tiles = intArrayOf(0xFF873F2B.toInt(), 0xFF5B382B.toInt(), 0xFF676B70.toInt(), 0xFF46525E.toInt(), 0xFF7E5938.toInt(), 0xFF525F46.toInt(), 0xFF74373D.toInt(), 0xFF393B41.toInt())
    // the same tiles under the moon: dimmed, but a red tile roof still reads as red on the dark map
    private val tilesNight = intArrayOf(0xFF52261B.toInt(), 0xFF43271C.toInt(), 0xFF373A3F.toInt(), 0xFF2B343F.toInt(), 0xFF463324.toInt(), 0xFF2E3A28.toInt(), 0xFF432125.toInt(), 0xFF27292E.toInt())

    /** A place of worship on the map: where it is and what it is ("mosque" or "church"). */
    private class Holy(val lon: Double, val lat: Double, val kind: String, val name: String = "") { var used = false }

    /** Places of worship (14 m round) and castles (40 m) in view as lon, lat, metres: their buildings keep their own look. */
    @Volatile var sacred: List<DoubleArray> = emptyList(); private set

    /** The mosques, churches and castles of a city Pulse draws itself (see [MapCustom3d]). */
    internal suspend fun update(s: Style, area: LatLngBounds, night: Boolean, city: CityTiles.City) {
        val json = withContext(Dispatchers.Default) {
            val pois = city.layer("poi").filter { it.kind == 1 }
            fun at(f: CityTiles.Shape) = f.parts[0][0]
            val places = pois.filter { it.text("class") == "place_of_worship" }.map { f -> val n = f.text("name"); Holy(at(f)[0], at(f)[1], worship(n.lowercase(java.util.Locale("tr", "TR")), at(f)[1], at(f)[0]), n.lowercase(java.util.Locale("tr", "TR"))) } +
                pois.filter { it.text("class") == "castle" || it.text("subclass") in setOf("castle", "fort", "city_walls") }.map { Holy(at(it)[0], at(it)[1], "castle") }
            sacred = places.map { doubleArrayOf(it.lon, it.lat, if (it.kind == "castle") 40.0 else 14.0, if (it.kind == "church") 1.0 else 0.0) }
            val kx = cos(Math.toRadians(area.center.latitude)) * 111320.0
            val near = city.buildings.filter { b -> !b.outline && places.any { abs(it.lat - b.ring[1]) * 110540 < 80 && abs(it.lon - b.ring[0]) * kx < 80 } }.map { b ->
                fun ring(r: DoubleArray) = JSONArray().apply { for (i in 0 until r.size / 2) put(JSONArray().put(r[i * 2]).put(r[i * 2 + 1])) }
                JSONObject().put("properties", JSONObject().put("render_height", if (b.height <= 0) 5.0 else b.height).put("render_min_height", b.min))
                    .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring(b.ring)).apply { b.holes.forEach { put(ring(it)) } })).toString()
            }
            build(near, area, night, places, true)
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }
    private fun worship(n: String, lat: Double, lon: Double) = when {
        Regex("cami|mescid|mescit|mosque|cem ?evi").containsMatchIn(n) -> "mosque"
        Regex("kilise|church|katedral|cathedral|şapel|chapel|bazilika|basilica|manastır").containsMatchIn(n) -> "church"
        // a place of worship with no telling name: in Turkey most are mosques
        lat in 35.8..42.2 && lon in 25.6..44.9 -> "mosque"
        else -> "church"
    }

    /** From what the map has loaded, where [CityTiles] has nothing. */
    suspend fun update(s: Style, area: LatLngBounds, night: Boolean) {
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        val feats = runCatching { vs.querySourceFeatures(arrayOf("building"), null) }.getOrDefault(emptyList())
        // the mosques and churches among the places (by name: "Camii", "Mescit", "Kilise", "Church"...), to give their buildings domes,
        // minarets and bell towers
        val pois = runCatching { vs.querySourceFeatures(arrayOf("poi"), Expression.eq(Expression.get("class"), Expression.literal("place_of_worship"))) }.getOrDefault(emptyList())
        // castles, forts and city walls: their buildings get battlements and round towers
        val forts = runCatching { vs.querySourceFeatures(arrayOf("poi"), Expression.any(
            Expression.eq(Expression.get("class"), Expression.literal("castle")),
            Expression.eq(Expression.get("subclass"), Expression.literal("castle")),
            Expression.eq(Expression.get("subclass"), Expression.literal("fort")),
            Expression.eq(Expression.get("subclass"), Expression.literal("city_walls")))) }.getOrDefault(emptyList())
        val json = withContext(Dispatchers.Default) {
            val castles = forts.mapNotNull { f ->
                val pt = runCatching { f.geometry() as? org.maplibre.geojson.Point }.getOrNull() ?: return@mapNotNull null
                Holy(pt.longitude(), pt.latitude(), "castle")
            }
            val holy = pois.mapNotNull { f ->
                val pt = runCatching { f.geometry() as? org.maplibre.geojson.Point }.getOrNull() ?: return@mapNotNull null
                val n = (runCatching { f.getStringProperty("name") }.getOrNull() ?: "").lowercase(java.util.Locale("tr", "TR"))
                Holy(pt.longitude(), pt.latitude(), worship(n, pt.latitude(), pt.longitude()), n)
            }
            val places = holy + castles
            sacred = places.map { doubleArrayOf(it.lon, it.lat, if (it.kind == "castle") 40.0 else 14.0, if (it.kind == "church") 1.0 else 0.0) }
            build(feats.mapNotNull { runCatching { it.toJson() }.getOrNull() }, area, night, places)
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    private fun build(raw: List<String>, area: LatLngBounds, night: Boolean, holy: List<Holy> = emptyList(), only: Boolean = false): String {
        val out = JSONArray(); val seen = HashSet<String>()
        // nearest the middle of the view first, and the mosques and churches before all: the roof budget was used up by the first
        // buildings the tiles happened to list, so most of the street (and the mosque's dome) had no roof at all
        val cLat = (area.latitudeSouth + area.latitudeNorth) / 2; val cLon = (area.longitudeWest + area.longitudeEast) / 2
        val kc = cos(Math.toRadians(cLat)) * 111320.0
        fun firstPt(o: JSONObject): DoubleArray? {
            val g = o.optJSONObject("geometry") ?: return null
            val r = when (g.optString("type")) { "Polygon" -> g.optJSONArray("coordinates")?.optJSONArray(0); "MultiPolygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)?.optJSONArray(0); else -> null } ?: return null
            val p0 = r.optJSONArray(0) ?: return null; return doubleArrayOf(p0.optDouble(0), p0.optDouble(1))
        }
        val parsed = raw.mapNotNull { t -> runCatching { JSONObject(t) }.getOrNull()?.let { o -> firstPt(o)?.let { p0 ->
            val near = holy.any { hp -> abs(hp.lat - p0[1]) * 110540 < 80 && abs(hp.lon - p0[0]) * kc < 80 }
            Triple(o, (if (near) -1e7 else 0.0) + hypot((p0[0] - cLon) * kc, (p0[1] - cLat) * 110540.0), Unit)
        } } }.sortedBy { it.second }
        var done = 0
        for ((f, _, _) in parsed) {
            if (done >= MAX || out.length() >= MAX * 10) break
            val pr = f.optJSONObject("properties") ?: continue
            val h = pr.optDouble("render_height", 6.0).let { if (it.isNaN()) 6.0 else it }
            if (h > 60.0 || pr.optDouble("render_min_height", 0.0) > 0.5) continue
            val g = f.optJSONObject("geometry") ?: continue
            val ring = when (g.optString("type")) {
                "Polygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)
                "MultiPolygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)?.optJSONArray(0)
                else -> null
            } ?: continue
            if (ring.length() < 4) continue
            // nothing is put on a building a famous one's own model stands for
            var mx = 0.0; var my = 0.0
            for (i in 0 until ring.length()) { val q = ring.getJSONArray(i); mx += q.getDouble(0) / ring.length(); my += q.getDouble(1) / ring.length() }
            if (MapMarks.covered(mx, my)) continue
            val id = f.opt("id")?.toString() ?: (pr.optString("osm_id").ifBlank { ring.optJSONArray(0)?.toString().orEmpty() })
            if (!seen.add(id)) continue
            val hash = (id.hashCode() and 0x7fffffff)
            val lon0 = ring.getJSONArray(0).getDouble(0); val lat0 = ring.getJSONArray(0).getDouble(1)
            if (lat0 !in area.latitudeSouth..area.latitudeNorth || lon0 !in area.longitudeWest..area.longitudeEast) continue
            val kx = cos(Math.toRadians(lat0)) * 111320.0; val ky = 110540.0
            val pts = (0 until ring.length()).map { val p = ring.getJSONArray(it); doubleArrayOf((p.getDouble(0) - lon0) * kx, (p.getDouble(1) - lat0) * ky) }
            // a mosque or a church: its place stands inside the building (or right by it)
            val sacred = holy.firstOrNull { hp -> !hp.used && run {
                val x = (hp.lon - lon0) * kx; val y = (hp.lat - lat0) * ky
                inside(x, y, pts) || run { val cx = pts.sumOf { it[0] } / pts.size; val cy = pts.sumOf { it[1] } / pts.size; hypot(x - cx, y - cy) < (if (hp.kind == "castle") 40.0 else 14.0) }
            } }
            done++
            if (sacred != null && sacred.kind == "castle") { castleBuilding(out, pts, lon0, lat0, kx, ky, h, night); continue }
            if (sacred != null) { sacred.used = true; holyBuilding(out, sacred.kind, pts, lon0, lat0, kx, ky, h, night, hash, sacred.name, only); continue }
            if (only) continue
            // a fifth keep their flat roof (offices, shops and flat-roof blocks): an apartment block's roof gets its stair and lift
            // house, water tanks and a parapet; a low one stays bare
            val flat = hash % 8 == 0
            if (flat && h < 9.0) continue
            // taller blocks (old apartment buildings up to about ten floors): a cornice or a mansard roof, as in Beyoğlu and Galata
            val mid = h > 11.0
            // the longest edge sets the ridge direction
            var best = 0.0; var ang = 0.0
            for (i in 0 until pts.size - 1) { val d = hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]); if (d > best) { best = d; ang = atan2(pts[i + 1][1] - pts[i][1], pts[i + 1][0] - pts[i][0]) } }
            val ca = cos(ang); val sa = sin(ang)
            var u0 = 1e9; var u1 = -1e9; var v0 = 1e9; var v1 = -1e9
            for (q in pts) { val u = q[0] * ca + q[1] * sa; val v = -q[0] * sa + q[1] * ca; u0 = minOf(u0, u); u1 = maxOf(u1, u); v0 = minOf(v0, v); v1 = maxOf(v1, v) }
            val len = u1 - u0; val wid = v1 - v0
            // how much of its box the footprint fills: an L, a U or a courtyard building fills little of it, and a roof drawn over the whole box
            // covered its neighbours and the yards and flickered against them (the Topkapı Palace's wings)
            val area = abs((pts.indices).sumOf { i -> val q = pts[i]; val r = pts[(i + 1) % pts.size]; q[0] * r[1] - r[0] * q[1] }) / 2
            val fill = if (len * wid > 1) area / (len * wid) else 0.0
            // a big building (a mall, a market hall, a school, a factory) or an odd-shaped one gets a flat roof on its real outline, with the
            // machines a flat roof carries: air conditioners, vents and skylights; no orange tiles over a whole shopping centre
            if (len >= 4 && wid >= 4 && (area > 650 || fill < 0.78 || g.optString("type") == "MultiPolygon" || len * wid > (if (mid) 1500 else 600))) {
                flatTop(out, (if (g.optString("type") == "MultiPolygon") g.optJSONArray("coordinates")?.optJSONArray(0) else g.optJSONArray("coordinates")) ?: JSONArray().put(ring), pts, u0, u1, v0, v1, ca, sa, lon0, lat0, kx, ky, h, night, hash, area); continue
            }
            if (len < 5 || wid < 4) continue
            val uc = (u0 + u1) / 2; val vc = (v0 + v1) / 2
            val roof = hex((if (night) tilesNight else tiles)[(hash / 3) % tiles.size])
            fun quad(uA: Double, uB: Double, vA: Double, vB: Double, b: Double, top: Double, c: String) {
                fun at(u: Double, v: Double) = JSONArray().put(lon0 + (u * ca - v * sa) / kx).put(lat0 + (u * sa + v * ca) / ky)
                out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", top).put("c", c))
                    .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().put(at(uA, vA)).put(at(uB, vA)).put(at(uB, vB)).put(at(uA, vB)).put(at(uA, vA))))))
            }
            val dark = night
            if (flat) { apartmentTop(out, ::quad, u0, u1, v0, v1, h, night, hash, lon0, lat0, ca, sa, kx, ky); continue }
            // 0-1: gable, 2: hip (ends pulled in), 3: gable with a dormer-like step, 4: low parapet, 5: Ottoman house (wide eaves, a bay
            // window over the street), 6: baroque mansard with dormers, 7: rococo mansard with a round corner turret, 8: tiled hip
            val style = if (mid) (if (hash % 3 == 1) 9 else if (hash % 2 == 0) 6 else 7) else hash % 9
            when (style) {
                4 -> { if (h > 9.0) apartmentTop(out, ::quad, u0, u1, v0, v1, h, night, hash, lon0, lat0, ca, sa, kx, ky) else quad(u0, u1, v0, v1, h, h + 0.5, roof); continue }   // a flat roof with a raised rim
                9 -> {
                    // a stone cornice that sticks out round the top of an old block, and a low attic above it
                    quad(u0 - 0.45, u1 + 0.45, v0 - 0.45, v1 + 0.45, h - 0.7, h, if (dark) "#4A4640" else "#E9E1D2")
                    quad(u0 + 0.6, u1 - 0.6, v0 + 0.6, v1 - 0.6, h, h + 1.2, roof); continue
                }
                5 -> {
                    // Ottoman timber house: a low hipped roof with deep eaves and a closed bay window (cumba) on the long side
                    val eave = 0.7
                    quad(u0 - eave, u1 + eave, v0 - eave, v1 + eave, h, h + 0.35, roof)
                    for (k in 1..3) { val f2 = 1.0 - k / 3.5; quad(uc - len / 2 * f2, uc + len / 2 * f2, vc - wid / 2 * f2, vc + wid / 2 * f2, h + 0.35 + (k - 1) * 0.55, h + 0.35 + k * 0.55, roof) }
                    val wall = listOf("#D9B48F", "#C98E6B", "#E6D3A3", "#B7C4B1", "#D8A7A0")[(hash / 7) % 5]
                    val cw = minOf(len * 0.45, 4.5)
                    quad(uc - cw / 2, uc + cw / 2, v1, v1 + 0.9, maxOf(2.6, h * 0.45), h - 0.2, if (dark) "#3A3028" else wall)
                    continue
                }
                6, 7 -> {
                    // mansard: a steep lower roof, a flat top, and dormer windows along both long sides
                    val slate = if (dark) "#3A424C" else listOf("#4B5563", "#5B6470", "#3F4A55")[(hash / 5) % 3]
                    quad(u0 + 0.2, u1 - 0.2, v0 + 0.2, v1 - 0.2, h, h + 1.4, slate)
                    quad(u0 + 0.7, u1 - 0.7, v0 + 0.7, v1 - 0.7, h + 1.4, h + 2.6, slate)
                    quad(u0 + 1.4, u1 - 1.4, v0 + 1.4, v1 - 1.4, h + 2.6, h + 2.9, slate)
                    val n = ((len - 2) / 3.2).toInt().coerceIn(1, 6)
                    for (i in 0 until n) {
                        val du = u0 + 1.2 + (len - 2.4) * (i + 0.5) / n
                        val dormer = if (dark) "#6B5A3A" else "#EDE6DA"
                        quad(du - 0.55, du + 0.55, v0 + 0.25, v0 + 1.1, h + 0.6, h + 2.0, dormer)
                        quad(du - 0.55, du + 0.55, v1 - 1.1, v1 - 0.25, h + 0.6, h + 2.0, dormer)
                    }
                    if (style == 7) {
                        // a round turret with a pointed cap on one corner (rococo and Art Nouveau corner buildings)
                        val tu = if (hash % 2 == 0) u0 + 1.4 else u1 - 1.4; val tv = if ((hash / 2) % 2 == 0) v0 + 1.4 else v1 - 1.4
                        circle(out, tu, tv, 1.6, h - 3.0, h + 2.4, if (dark) "#3A3530" else "#E8DCC8", lon0, lat0, ca, sa, kx, ky)
                        for (k in 0 until 4) circle(out, tu, tv, 1.7 * (1 - k / 4.0), h + 2.4 + k * 0.8, h + 2.4 + (k + 1) * 0.8, slate, lon0, lat0, ca, sa, kx, ky)
                    }
                    continue
                }
            }
            // a real pitch: the ridge rises about 0.45 of the house's width (steeper on narrow houses), in thin tiers that narrow to a
            // sharp ridge; a squarish house gets a pyramid roof that comes to a point, and some get a steep spire-like hip
            val square = len / wid < 1.35
            val pyramid = square && hash % 3 != 2
            val rise = (wid * (if (hash % 4 == 1) 0.62 else 0.45)).coerceIn(1.6, 5.5)
            val tiers = (rise / 0.45).toInt().coerceIn(4, 10)
            val step = rise / tiers
            for (k in 0 until tiers) {
                val f2 = 1.0 - k.toDouble() / tiers            // each tier is narrower: the ridge peaks
                val half = wid / 2 * f2
                val endIn = when {
                    pyramid -> (len / 2) * k / tiers
                    style == 2 || style == 8 -> k * (len * 0.35 / tiers)
                    else -> 0.0
                }
                quad(u0 + endIn, u1 - endIn, vc - half, vc + half, h + k * step, h + (k + 1) * step, roof)
            }
            // a chimney on some roofs: a small brick stack near one end of the ridge, taller than the ridge
            if (hash % 7 < 3) {
                val cu = uc + len * (if (hash % 2 == 0) 0.28 else -0.28)
                quad(cu - 0.5, cu + 0.5, vc - 0.5, vc + 0.5, h + 0.4, h + rise + 0.8, if (night) "#2A1A16" else "#8A4B3C")
            }
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }

    /**
     * An apartment block's flat roof, each one a little different: a parapet round the edge, the stair and lift house (one or two,
     * sometimes with a tiled cap), round or square water tanks, solar heaters on the sunny side, and on some a set-back top floor.
     */
    private fun apartmentTop(out: JSONArray, quad: (Double, Double, Double, Double, Double, Double, String) -> Unit,
                             u0: Double, u1: Double, v0: Double, v1: Double, h: Double, night: Boolean, hash: Int,
                             lon0: Double, lat0: Double, ca: Double, sa: Double, kx: Double, ky: Double) {
        val len = u1 - u0; val wid = v1 - v0; val uc = (u0 + u1) / 2; val vc = (v0 + v1) / 2
        val v = (hash / 11) % 6
        val deck = if (night) listOf("#3A3A3E", "#403A36", "#34383C")[hash % 3] else listOf("#9C9A96", "#B4A99A", "#8F969C", "#A89F8F", "#7E8A86")[(hash / 3) % 5]
        val rim = if (night) "#4A4846" else listOf("#E7E1D6", "#D8CDBB", "#CFCAC2", "#E3D3C0")[(hash / 5) % 4]
        // parapet: four thin walls round the deck
        val t = 0.3; val ph = h + 0.9
        quad(u0, u1, v0, v0 + t, h, ph, rim); quad(u0, u1, v1 - t, v1, h, ph, rim)
        quad(u0, u0 + t, v0, v1, h, ph, rim); quad(u1 - t, u1, v0, v1, h, ph, rim)
        quad(u0 + t, u1 - t, v0 + t, v1 - t, h, h + 0.15, deck)
        var top = h
        // a set-back top floor (penthouse) on some
        if (v == 3 && len > 10 && wid > 8) {
            val wall = if (night) "#4C4A48" else listOf("#EFE9DE", "#DCD2C2", "#C9D3D6")[(hash / 7) % 3]
            quad(u0 + 2.2, u1 - 2.2, v0 + 2.0, v1 - 2.0, h, h + 2.9, wall)
            quad(u0 + 1.9, u1 - 1.9, v0 + 1.7, v1 - 1.7, h + 2.9, h + 3.15, rim)
            top = h + 2.9
        }
        // stair / lift house: a box near the middle, a second one on long blocks
        val box = if (night) "#55524E" else listOf("#D9D2C6", "#C7BFB2", "#E6DFD3", "#BFC5C8")[(hash / 13) % 4]
        val bw = minOf(3.2, len * 0.28); val bd = minOf(2.6, wid * 0.4)
        val boxes = if (len > 24) listOf(u0 + len * 0.28, u1 - len * 0.28) else listOf(uc + (if (hash % 2 == 0) len * 0.12 else -len * 0.12))
        for (bu in boxes) {
            quad(bu - bw / 2, bu + bw / 2, vc - bd / 2, vc + bd / 2, top, top + 2.7, box)
            if (v == 1) quad(bu - bw / 2 - 0.2, bu + bw / 2 + 0.2, vc - bd / 2 - 0.2, vc + bd / 2 + 0.2, top + 2.7, top + 2.95, if (night) "#5A3026" else "#B5543A")
        }
        // water tanks: round white or blue drums, or square steel ones
        val nTanks = 1 + (hash / 17) % 3
        for (i in 0 until nTanks) {
            val tu = u0 + 1.4 + (len - 2.8) * ((i + 1.0) / (nTanks + 1)) ; val tv = if ((hash / 19 + i) % 2 == 0) v0 + 1.3 else v1 - 1.3
            val col = if (night) "#5C6068" else listOf("#F1F1EE", "#5B8FC9", "#C9CDD2", "#2E2E30")[(hash / 23 + i) % 4]
            if ((hash / 29) % 2 == 0) circle(out, tu, tv, 0.65, top + 0.15, top + 1.5, col, lon0, lat0, ca, sa, kx, ky)
            else quad(tu - 0.6, tu + 0.6, tv - 0.6, tv + 0.6, top + 0.15, top + 1.3, col)
        }
        // solar water heaters (common on Turkish roofs): a dark panel with a white drum on top
        if (v == 2 || v == 4) {
            val n = ((len - 3) / 3.0).toInt().coerceIn(1, 4)
            for (i in 0 until n) {
                val su = u0 + 1.5 + (len - 3.0) * (i + 0.5) / n
                quad(su - 0.8, su + 0.8, v1 - 2.4, v1 - 1.2, top + 0.15, top + 0.9, if (night) "#1E2836" else "#26364D")
                quad(su - 0.8, su + 0.8, v1 - 1.2, v1 - 0.7, top + 0.9, top + 1.5, if (night) "#6A6A6A" else "#EDEDEA")
            }
        }
        // satellite dishes and aerials as thin posts on some
        if (v == 5) for (i in 0 until 3) { val au = u0 + 1 + (len - 2) * i / 3.0; quad(au, au + 0.12, v0 + 0.8, v0 + 0.92, top, top + 2.2, if (night) "#777" else "#555") }
    }

    /**
     * A castle, fort or city wall: the building's outline becomes a stone curtain wall with battlements (merlons along every edge),
     * a walk behind them, and a round tower with its own crown of merlons at each corner; a big one gets a square keep in the middle.
     */
    private fun castleBuilding(out: JSONArray, pts: List<DoubleArray>, lon0: Double, lat0: Double, kx: Double, ky: Double, h0: Double, night: Boolean) {
        val stone = if (night) "#4A4740" else "#B8A88A"
        val dark = if (night) "#3A3832" else "#9C8D72"
        val h = maxOf(h0, 9.0)
        fun ll(x: Double, y: Double) = JSONArray().put(lon0 + x / kx).put(lat0 + y / ky)
        fun box(x0: Double, y0: Double, x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, b: Double, t: Double, c: String) {
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", t).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().put(ll(x0, y0)).put(ll(x1, y1)).put(ll(x2, y2)).put(ll(x3, y3)).put(ll(x0, y0))))))
        }
        // the building itself becomes stone up to the wall walk
        out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", 0.0).put("h", h).put("c", stone))
            .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().apply { pts.forEach { put(ll(it[0], it[1])) } }))))
        var cx = 0.0; var cy = 0.0; pts.forEach { cx += it[0]; cy += it[1] }; cx /= pts.size; cy /= pts.size
        // merlons along each edge, on the outer side
        for (i in 0 until pts.size - 1) {
            val ax = pts[i][0]; val ay = pts[i][1]; val bx = pts[i + 1][0]; val by = pts[i + 1][1]
            val d = hypot(bx - ax, by - ay); if (d < 1.5) continue
            val ux = (bx - ax) / d; val uy = (by - ay) / d
            // inward normal (towards the middle)
            var nx = -uy; var ny = ux; if ((cx - ax) * nx + (cy - ay) * ny < 0) { nx = -nx; ny = -ny }
            val n = (d / 1.6).toInt().coerceAtMost(60)
            for (k in 0 until n) {
                val s0 = k * 1.6 + 0.2; val s1 = s0 + 0.9; if (s1 > d) break
                val x0 = ax + ux * s0; val y0 = ay + uy * s0; val x1 = ax + ux * s1; val y1 = ay + uy * s1
                box(x0, y0, x1, y1, x1 + nx * 0.7, y1 + ny * 0.7, x0 + nx * 0.7, y0 + ny * 0.7, h, h + 1.2, stone)
            }
        }
        // round towers at the corners, higher than the wall, each with its own ring of merlons
        val ca = 1.0; val sa = 0.0
        var towers = 0
        for (i in 0 until pts.size - 1) {
            if (towers >= 12) break
            val p = pts[i]; val prev = pts[if (i == 0) pts.size - 2 else i - 1]; val next = pts[i + 1]
            val a1 = atan2(p[1] - prev[1], p[0] - prev[0]); val a2 = atan2(next[1] - p[1], next[0] - p[0])
            var turn = abs(a2 - a1); if (turn > Math.PI) turn = 2 * Math.PI - turn
            if (turn < 0.6) continue
            towers++
            val r = 2.6
            circle(out, p[0], p[1], r, 0.0, h + 4.0, dark, lon0, lat0, ca, sa, kx, ky)
            for (m in 0 until 8) {
                val a = m * Math.PI / 4
                val mx = p[0] + cos(a) * (r - 0.35); val my = p[1] + sin(a) * (r - 0.35)
                box(mx - 0.35, my - 0.35, mx + 0.35, my - 0.35, mx + 0.35, my + 0.35, mx - 0.35, my + 0.35, h + 4.0, h + 5.1, dark)
            }
        }
        // a big enclosure gets a keep in the middle
        val area = abs(pts.indices.sumOf { val a = pts[it]; val b = pts[(it + 1) % pts.size]; a[0] * b[1] - b[0] * a[1] } / 2)
        if (area > 900 && inside(cx, cy, pts)) {
            val k = minOf(7.0, sqrt(area) * 0.18)
            box(cx - k, cy - k, cx + k, cy - k, cx + k, cy + k, cx - k, cy + k, 0.0, h + 9.0, stone)
            for (m in 0 until 4) for (j in 0 until 4) {
                val e = -k + (2 * k) * (j + 0.25) / 4; val w = (2 * k) / 8
                val (x0, y0) = when (m) { 0 -> e to -k; 1 -> k to e; 2 -> e to k - 0.6; else -> -k + 0.0 to e }
                box(x0, y0, x0 + w, y0, x0 + w, y0 + 0.6, x0, y0 + 0.6, h + 9.0, h + 10.1, stone)
            }
        }
    }

    /** Mosques with a look of their own: words of their name (lower case, Turkish), minaret count, wall colour by day and night. */
    private enum class Famous(val keys: List<String>, val minarets: Int, val wall: Pair<String, String>? = null, val buttress: Boolean = false) {
        SULTANAHMET(listOf("sultan ahmet", "sultanahmet", "blue mosque"), 6),
        HAGIA_SOPHIA(listOf("ayasofya", "hagia sophia"), 4, "#D9A27E" to "#7A5A46", buttress = true),
        SULEYMANIYE(listOf("süleymaniye"), 4),
        SELIMIYE(listOf("selimiye"), 4),
        KOCATEPE(listOf("kocatepe"), 4),
        CAMLICA(listOf("çamlıca"), 6),
        FATIH(listOf("fatih camii"), 2),
        YENI(listOf("yeni cami", "valide sultan"), 2),
        EYUP(listOf("eyüp sultan"), 2),
        ORTAKOY(listOf("ortaköy", "büyük mecidiye"), 2),
        HACI_BAYRAM(listOf("hacı bayram"), 1),
        RUSTEM(listOf("rüstem paşa"), 1),
    }

    private fun inside(x: Double, y: Double, p: List<DoubleArray>): Boolean {
        var c = false; var j = p.size - 1
        for (i in p.indices) { val a = p[i]; val b = p[j]; if ((a[1] > y) != (b[1] > y) && x < (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) + a[0]) c = !c; j = i }
        return c
    }

    /**
     * A flat roof on the building's own outline (not its box), a hair above the walls and a little different for each building so two that
     * touch never share a height and flicker: a grey deck, air-conditioning units with their round fans, vents, and on big ones rows of
     * skylights, each placed only where the roof really is.
     */
    private fun flatTop(out: JSONArray, rings: JSONArray, pts: List<DoubleArray>, u0: Double, u1: Double, v0: Double, v1: Double,
                        ca: Double, sa: Double, lon0: Double, lat0: Double, kx: Double, ky: Double, h: Double, night: Boolean, hash: Int, area: Double) {
        // above the style's own roof slab (which reaches up to 0.7 m over the walls) so its colour never shows through
        val e = 0.55 + (hash % 9) * 0.035
        val deck = if (night) listOf("#3C3D40", "#38393C", "#414145")[hash % 3] else listOf("#A7A9AC", "#B9B6AF", "#9DA3A8", "#C4C2BC")[(hash / 3) % 4]
        out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", h).put("h", h + e + 0.22).put("c", deck))
            .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", rings)))   // with its courtyards left open
        val top = h + e + 0.22
        fun xy(u: Double, v: Double) = doubleArrayOf(u * ca - v * sa, u * sa + v * ca)
        fun on(u: Double, v: Double, r: Double) = listOf(0.0 to 0.0, r to 0.0, -r to 0.0, 0.0 to r, 0.0 to -r).all { (du, dv) -> val p = xy(u + du, v + dv); inside(p[0], p[1], pts) }
        fun box(uA: Double, uB: Double, vA: Double, vB: Double, b: Double, t: Double, c: String) {
            fun at(u: Double, v: Double) = JSONArray().put(lon0 + (u * ca - v * sa) / kx).put(lat0 + (u * sa + v * ca) / ky)
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", t).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().put(at(uA, vA)).put(at(uB, vA)).put(at(uB, vB)).put(at(uA, vB)).put(at(uA, vA))))))
        }
        val unit = if (night) "#5A5C60" else "#E4E5E2"
        val fan = if (night) "#26272A" else "#4A4D52"
        val glass = if (night) "#22324A" else "#7FA6C8"
        val big = area > 650
        // skylights down the middle of a big roof (a mall's atrium, a hall's light strips)
        if (big && v1 - v0 > 14) {
            val vc = (v0 + v1) / 2; var u = u0 + 6.0; var n = 0
            while (u < u1 - 6 && n < 10) { if (on(u, vc, 3.0)) { box(u - 2.4, u + 2.4, vc - 1.6, vc + 1.6, top, top + 0.7, glass); n++ }; u += 9.0 }
        }
        // air conditioners in a loose grid, never on the skylights' line
        val step = if (big) 7.0 else 4.5
        val most = if (big) 18 else 3
        var count = 0; var i = 0
        var u = u0 + 3.0
        while (u < u1 - 2.5 && count < most) {
            var v = v0 + 3.0
            while (v < v1 - 2.5 && count < most) {
                i++
                val midLine = big && abs(v - (v0 + v1) / 2) < 3.2
                if (!midLine && (hash / 7 + i * 5) % 3 != 0 && on(u, v, 1.6)) {
                    box(u - 0.8, u + 0.8, v - 0.55, v + 0.55, top, top + 1.0, unit)
                    circle(out, u, v, 0.38, top + 1.0, top + 1.12, fan, lon0, lat0, ca, sa, kx, ky, 10)
                    count++
                }
                v += step
            }
            u += step
        }
        // a vent pipe or two
        if (on(u0 + 1.8, v1 - 1.8, 0.6)) circle(out, u0 + 1.8, v1 - 1.8, 0.25, top, top + 1.6, if (night) "#6A6C70" else "#8C9096", lon0, lat0, ca, sa, kx, ky, 8)
    }

    /** A round piece (a dome tier, a minaret, a turret) of [r] m round its centre (u, v), in the building's own turned axes. */
    private fun circle(out: JSONArray, u: Double, v: Double, r: Double, b: Double, top: Double, c: String,
                       lon0: Double, lat0: Double, ca: Double, sa: Double, kx: Double, ky: Double, n: Int = 14) {
        if (r <= 0.05 || top <= b) return
        val ring = JSONArray()
        for (i in 0..n) {
            val a = 2 * Math.PI * (i % n) / n
            val uu = u + r * cos(a); val vv = v + r * sin(a)
            ring.put(JSONArray().put(lon0 + (uu * ca - vv * sa) / kx).put(lat0 + (uu * sa + vv * ca) / ky))
        }
        out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", top).put("c", c))
            .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
    }

    /**
     * A mosque: a great lead dome on a drum with half domes round it and one, two or four slender minarets with their balconies and
     * pointed caps. A church: a pitched roof over the nave and a bell tower with a spire at one end.
     */
    private fun holyBuilding(out: JSONArray, kind: String, pts: List<DoubleArray>, lon0: Double, lat0: Double, kx: Double, ky: Double,
                             h0: Double, night: Boolean, hash: Int, name: String = "", city: Boolean = false) {
        var best = 0.0; var ang = 0.0
        for (i in 0 until pts.size - 1) { val d = hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]); if (d > best) { best = d; ang = atan2(pts[i + 1][1] - pts[i][1], pts[i + 1][0] - pts[i][0]) } }
        val ca = cos(ang); val sa = sin(ang)
        var u0 = 1e9; var u1 = -1e9; var v0 = 1e9; var v1 = -1e9
        for (q in pts) { val u = q[0] * ca + q[1] * sa; val v = -q[0] * sa + q[1] * ca; u0 = minOf(u0, u); u1 = maxOf(u1, u); v0 = minOf(v0, v); v1 = maxOf(v1, v) }
        val len = u1 - u0; val wid = v1 - v0
        if (len < 4 || wid < 4) return
        val uc = (u0 + u1) / 2; val vc = (v0 + v1) / 2
        fun c(u: Double, v: Double, r: Double, b: Double, t: Double, col: String) = circle(out, u, v, r, b, t, col, lon0, lat0, ca, sa, kx, ky)
        fun quad(uA: Double, uB: Double, vA: Double, vB: Double, b: Double, top: Double, col: String) {
            fun at(u: Double, v: Double) = JSONArray().put(lon0 + (u * ca - v * sa) / kx).put(lat0 + (u * sa + v * ca) / ky)
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", top).put("c", col))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().put(at(uA, vA)).put(at(uB, vA)).put(at(uB, vB)).put(at(uA, vB)).put(at(uA, vA))))))
        }
        // the great mosques as they really stand: how many minarets, and Hagia Sophia's rose-ochre walls and buttresses
        val known = Famous.entries.firstOrNull { f -> f.keys.any { name.contains(it) } }
        val stone = known?.wall?.let { if (night) it.second else it.first } ?: if (night) "#7A746A" else "#E6DFD1"
        if (kind == "mosque") {
            val h = h0.coerceIn(6.0, 22.0)
            val lead = if (night) "#5E6873" else "#8E979F"
            val gold = if (night) "#C9A23C" else "#D4AF37"
            val R = (minOf(len, wid) * 0.42).coerceIn(2.5, 18.0)
            // the drum, then the dome as stacked rings that narrow like a half sphere, and the crescent finial on top
            c(uc, vc, R * 1.02, h, h + R * 0.22, stone)
            val base = h + R * 0.22; val tiers = 6
            for (k in 0 until tiers) {
                val a0 = Math.PI / 2 * k / tiers; val a1 = Math.PI / 2 * (k + 1) / tiers
                c(uc, vc, R * cos((a0 + a1) / 2), base + R * sin(a0), base + R * sin(a1), lead)
            }
            c(uc, vc, 0.25, base + R, base + R + 1.6, gold)
            // half domes on the long axis of a big mosque
            if (len > 18) for (sg in listOf(-1.0, 1.0)) {
                val hu = uc + sg * R * 1.05; val r2 = R * 0.55
                for (k in 0 until 4) { val a0 = Math.PI / 2 * k / 4; val a1 = Math.PI / 2 * (k + 1) / 4; c(hu, vc, r2 * cos((a0 + a1) / 2), h + r2 * sin(a0), h + r2 * sin(a1), lead) }
            }
            // the minarets: one on a small mosque, two on a larger one, four on a great one; tall, thin, with a balcony and a pointed cap
            val area = len * wid
            val corners = when {
                // Sultanahmet's six: four at the prayer hall's corners and two at the far corners of its courtyard
                known?.minarets == 6 -> listOf(u0 to v0, u1 to v0, u0 to v1, u1 to v1, u0 - len * 0.9 to v0, u0 - len * 0.9 to v1)
                known?.minarets == 4 -> listOf(u0 to v0, u1 to v0, u0 to v1, u1 to v1)
                known?.minarets == 2 -> listOf(u0 to v0, u0 to v1)
                known?.minarets == 1 -> listOf(u0 to v0)
                area > 1400 -> listOf(u0 to v0, u1 to v0, u0 to v1, u1 to v1)
                area > 420 -> listOf(u0 to v0, u0 to v1)
                else -> listOf((if (hash % 2 == 0) u0 else u1) to v0)
            }
            val mh = maxOf(24.0, h * 2.4).coerceAtMost(72.0)
            // a great mosque's courtyard (avlu): a low arcade round a square on its entrance side, domed along the top, a fountain
            // (şadırvan) in the middle
            if (known != null && area > 1400) {
                val cu0 = u0 - len * 0.9; val cu1 = u0 - 0.5; val cv0 = v0; val cv1 = v1
                val arc = if (night) "#6A645A" else "#D9D0BE"
                quad(cu0, cu1, cv0, cv0 + 3.0, 0.0, 6.0, arc); quad(cu0, cu1, cv1 - 3.0, cv1, 0.0, 6.0, arc)
                quad(cu0, cu0 + 3.0, cv0, cv1, 0.0, 6.0, arc)
                var du = cu0 + 2.0
                while (du < cu1 - 1.0) { c(du, cv0 + 1.5, 1.4, 6.0, 6.9, lead); c(du, cv1 - 1.5, 1.4, 6.0, 6.9, lead); du += 3.6 }
                val fu = (cu0 + cu1) / 2
                c(fu, vc, 3.0, 0.0, 3.2, stone); for (k in 0 until 3) c(fu, vc, 3.4 * (1 - k / 3.0), 3.2 + k * 0.7, 3.9 + k * 0.7, lead)
            }
            if (known?.buttress == true) for (sg in listOf(-1.0, 1.0)) for (k in 0 until 3) {
                val bu = u0 + len * (0.25 + k * 0.25)
                quad(bu - 2.0, bu + 2.0, vc + sg * wid / 2, vc + sg * (wid / 2 + 3.5), 0.0, h * 0.8, stone)
            }
            for ((mu, mv) in corners) {
                val r = (if (area > 1400) 1.4 else 1.0)
                c(mu, mv, r * 1.25, 0.0, 3.0, stone)                   // the base
                c(mu, mv, r, 3.0, mh, stone)                            // the shaft
                c(mu, mv, r * 1.7, mh * 0.72, mh * 0.72 + 0.6, stone)   // the balcony (şerefe)
                if (area > 1400) c(mu, mv, r * 1.6, mh * 0.86, mh * 0.86 + 0.5, stone)
                for (k in 0 until 4) c(mu, mv, r * (1 - k / 4.0), mh + k * 1.6, mh + (k + 1) * 1.6, lead)   // the pointed lead cap
                c(mu, mv, 0.15, mh + 6.4, mh + 7.6, gold)
            }
        } else if (city && MapHeritage.on) {
            // in brick with its bands of stone, as the walls the city plan gives it
            var ar = 0.0; for (i in 0 until pts.size - 1) ar += pts[i][0] * pts[i + 1][1] - pts[i + 1][0] * pts[i][1]
            val shut = pts.size > 1 && pts[0][0] == pts.last()[0] && pts[0][1] == pts.last()[1]; val n = if (shut) pts.size - 1 else pts.size
            MapHeritage.steeple(DoubleArray(n * 2) { pts[it / 2][it % 2] }, MapHeritage.churchHeight(h0, abs(ar) / 2), hash and 0x7fffffff) { r, b, t, col, pane ->
                val v = if (!night) col else if (pane != MapHeritage.WALL) 0x141B24 else MapHeritage.shade(col, .5)
                for (q in r) { val ring = JSONArray(); for (i in 0..q.size / 2) { val k = i % (q.size / 2) * 2; ring.put(JSONArray().put(lon0 + q[k] / kx).put(lat0 + q[k + 1] / ky)) }
                    out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", t).put("c", hex(v))).put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring)))) } }
        } else {
            val h = h0.coerceIn(6.0, 25.0)
            val roofC = if (night) "#5A2F28" else "#7A3E34"
            // the nave's steep roof along the long side
            for (k in 0 until 4) { val f2 = 1.0 - k / 4.0; quad(u0, u1, vc - wid / 2 * f2, vc + wid / 2 * f2, h + k * 1.4, h + (k + 1) * 1.4, roofC) }
            // the bell tower at the front end, and its spire
            val ts = (minOf(wid, len) * 0.32).coerceIn(2.5, 7.0)
            val tu = u0 + ts / 2 + 0.3
            val th = h * 1.7 + 6
            quad(tu - ts / 2, tu + ts / 2, vc - ts / 2, vc + ts / 2, 0.0, th, stone)
            for (k in 0 until 6) { val f2 = 1.0 - k / 6.0; c(tu, vc, ts * 0.6 * f2, th + k * 2.2, th + (k + 1) * 2.2, if (night) "#2D3B3A" else "#5E8C7E") }
            c(tu, vc, 0.15, th + 13.2, th + 15.0, if (night) "#8C7330" else "#D4AF37")
        }
    }
}
