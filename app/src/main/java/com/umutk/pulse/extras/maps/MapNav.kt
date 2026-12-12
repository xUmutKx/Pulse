package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A place found by search. */
class Place(val name: String, val detail: String, val lat: Double, val lon: Double)

/** One turn of a route: what to do, where, and the road it leads onto. */
class RouteStep(val text: String, val lat: Double, val lon: Double, val type: String, val modifier: String, val idx: Int = 0, val voice: String = text)

class Route(val coords: List<DoubleArray>, val meters: Double, val seconds: Double, val steps: List<RouteStep>, val profile: String)

/**
 * Search (OpenStreetMap's Nominatim) and routing: Valhalla on valhalla1.openstreetmap.de first (it picks the right side of the road
 * from the heading and speaks the turns in the app's language), OSRM on routing.openstreetmap.de when Valhalla gives no route.
 * Both are free public services with fair-use rules: one request at a time, a real User-Agent, no bulk use.
 */
object MapNav {
    private const val UA = "Pulse-Maps/1.0 (Android)"

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", if (tr("en", "tr") == "tr") "tr,en" else "en")
        c.connectTimeout = 12000; c.readTimeout = 20000
        try { return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    suspend fun search(q: String, nearLat: Double?, nearLon: Double?): List<Place> = withContext(Dispatchers.IO) {
        runCatching {
            var u = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=8&q=" + URLEncoder.encode(q, "UTF-8")
            // results near the person come first (a box around them is a preference, not a limit)
            if (nearLat != null && nearLon != null)
                u += "&viewbox=${nearLon - 0.6},${nearLat + 0.6},${nearLon + 0.6},${nearLat - 0.6}"
            val a = JSONArray(get(u))
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                val full = o.optString("display_name")
                Place(o.optString("name").ifBlank { full.substringBefore(',') }, full.substringAfter(", ", ""),
                    o.getString("lat").toDouble(), o.getString("lon").toDouble())
            }
        }.getOrDefault(emptyList())
    }

    /** The address under a point (a long press on the map). */
    suspend fun reverse(lat: Double, lon: Double): Place? = withContext(Dispatchers.IO) {
        runCatching {
            val o = JSONObject(get("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&lat=$lat&lon=$lon"))
            val full = o.optString("display_name")
            Place(o.optString("name").ifBlank { full.substringBefore(',') }, full.substringAfter(", ", ""), lat, lon)
        }.getOrNull()
    }

    /** [profile]: car, bike or foot. [heading]: the way the person is moving (degrees), so the route starts on their side of the road. */
    suspend fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String, heading: Float? = null): Route? =
        valhalla(fromLat, fromLon, toLat, toLon, profile, heading)
            // transit: where the server has no timetables it is the walk to and between the stops
            ?: (if (profile == "transit") valhalla(fromLat, fromLon, toLat, toLon, "foot", heading) else null)
            ?: osrm(fromLat, fromLon, toLat, toLon, if (profile == "transit") "foot" else profile, heading)

    private suspend fun valhalla(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String, heading: Float?): Route? = withContext(Dispatchers.IO) {
        runCatching {
            val start = JSONObject().put("lat", fromLat).put("lon", fromLon).put("radius", 30)
            if (heading != null) start.put("heading", heading.roundToInt()).put("heading_tolerance", 45)
            val req = JSONObject()
                .put("locations", JSONArray().put(start).put(JSONObject().put("lat", toLat).put("lon", toLon)))
                .put("costing", when (profile) { "bike" -> "bicycle"; "foot" -> "pedestrian"; "transit" -> "multimodal"; else -> "auto" })
                .put("directions_options", JSONObject().put("language", tr("en-US", "tr-TR")).put("units", "kilometers"))
            val o = JSONObject(get("https://valhalla1.openstreetmap.de/route?json=" + URLEncoder.encode(req.toString(), "UTF-8")))
            val trip = o.getJSONObject("trip")
            if (trip.optInt("status", 0) != 0) return@runCatching null
            val coords = ArrayList<DoubleArray>(); val steps = ArrayList<RouteStep>()
            val legs = trip.getJSONArray("legs")
            for (l in 0 until legs.length()) {
                val leg = legs.getJSONObject(l)
                val off = coords.size
                coords += polyline6(leg.getString("shape"))
                val ms = leg.getJSONArray("maneuvers")
                for (i in 0 until ms.length()) {
                    val m = ms.getJSONObject(i)
                    val at = (off + m.optInt("begin_shape_index", 0)).coerceIn(0, coords.size - 1)
                    val type = when (m.optInt("type")) { 1, 2, 3 -> "depart"; 4, 5, 6 -> "arrive"; else -> "turn" }
                    val text = m.optString("instruction")
                    val voice = m.optString("verbal_pre_transition_instruction").ifBlank { text }
                    steps += RouteStep(text, coords[at][1], coords[at][0], type, "", at, voice)
                }
            }
            if (coords.size < 2) return@runCatching null
            val sum = trip.getJSONObject("summary")
            Route(coords, sum.getDouble("length") * 1000, sum.getDouble("time"), steps, profile)
        }.getOrNull()
    }

    /** Valhalla's line: Google's encoded polyline with six decimals. */
    private fun polyline6(e: String): List<DoubleArray> {
        val out = ArrayList<DoubleArray>(); var i = 0; var lat = 0L; var lon = 0L
        while (i < e.length) {
            for (k in 0..1) {
                var r = 0L; var sh = 0; var b: Int
                do { b = e[i++].code - 63; r = r or ((b and 0x1f).toLong() shl sh); sh += 5 } while (b >= 0x20 && i < e.length)
                val d = if (r and 1L != 0L) (r shr 1).inv() else r shr 1
                if (k == 0) lat += d else lon += d
            }
            out += doubleArrayOf(lon / 1e6, lat / 1e6)
        }
        return out
    }

    private suspend fun osrm(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String, heading: Float?): Route? = withContext(Dispatchers.IO) {
        runCatching {
            val o = JSONObject(get("https://routing.openstreetmap.de/routed-$profile/route/v1/driving/" +
                "$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson&steps=true&radiuses=30;unlimited" +
                (if (heading != null) "&bearings=${heading.roundToInt() % 360},45;" else "")))
            if (o.optString("code") != "Ok") return@runCatching null
            val r = o.getJSONArray("routes").getJSONObject(0)
            val g = r.getJSONObject("geometry").getJSONArray("coordinates")
            val coords = (0 until g.length()).map { val p = g.getJSONArray(it); doubleArrayOf(p.getDouble(0), p.getDouble(1)) }
            val steps = ArrayList<RouteStep>()
            val legs = r.getJSONArray("legs")
            for (l in 0 until legs.length()) {
                val s = legs.getJSONObject(l).getJSONArray("steps")
                for (i in 0 until s.length()) {
                    val st = s.getJSONObject(i); val m = st.getJSONObject("maneuver"); val loc = m.getJSONArray("location")
                    val type = m.optString("type"); val mod = m.optString("modifier")
                    val at = nearest(loc.getDouble(1), loc.getDouble(0), coords, steps.lastOrNull()?.idx ?: 0)
                    steps += RouteStep(say(type, mod, st.optString("name"), m.optInt("exit", 0)), loc.getDouble(1), loc.getDouble(0), type, mod, at)
                }
            }
            Route(coords, r.getDouble("distance"), r.getDouble("duration"), steps, profile)
        }.getOrNull()
    }

    private fun dir(mod: String) = when (mod) {
        "uturn" -> tr("make a U-turn", "geri dönün")
        "sharp right" -> tr("turn sharp right", "keskin sağa dönün"); "right" -> tr("turn right", "sağa dönün"); "slight right" -> tr("keep right", "hafif sağa dönün")
        "sharp left" -> tr("turn sharp left", "keskin sola dönün"); "left" -> tr("turn left", "sola dönün"); "slight left" -> tr("keep left", "hafif sola dönün")
        else -> tr("go straight", "düz devam edin")
    }

    /** OSRM's maneuver as a sentence, in the app's language. */
    fun say(type: String, mod: String, road: String, exit: Int): String {
        val onto = if (road.isNotBlank()) tr(" onto $road", ", $road") else ""
        return when (type) {
            "depart" -> tr("Head out$onto", "Yola çıkın$onto")
            "arrive" -> tr("You have arrived", "Varış noktasına ulaştınız")
            "roundabout", "rotary" -> if (exit > 0) tr("At the roundabout take exit $exit$onto", "Dönel kavşakta $exit. çıkıştan çıkın$onto")
                else tr("Enter the roundabout$onto", "Dönel kavşağa girin$onto")
            "exit roundabout", "exit rotary" -> tr("Leave the roundabout$onto", "Dönel kavşaktan çıkın$onto")
            "merge" -> tr("Merge$onto", "Şeride katılın$onto")
            "on ramp" -> tr("Take the ramp$onto", "Rampaya girin$onto")
            "off ramp" -> tr("Take the exit$onto", "Çıkışa girin$onto")
            "fork" -> (if (mod.contains("left")) tr("Keep left at the fork", "Ayrımda soldan devam edin") else tr("Keep right at the fork", "Ayrımda sağdan devam edin")) + onto
            "continue", "new name" -> if (mod == "straight" || mod.isBlank()) tr("Continue$onto", "Devam edin$onto") else dir(mod).replaceFirstChar { it.uppercase() } + onto
            else -> dir(mod).replaceFirstChar { it.uppercase() } + onto
        }
    }

    /** Metres between two points (haversine). */
    fun meters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0; val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    /** The route point nearest to a place, looking from [from] on (the route's own order). */
    fun nearest(lat: Double, lon: Double, coords: List<DoubleArray>, from: Int = 0): Int {
        var best = from.coerceIn(0, maxOf(0, coords.size - 1)); var bd = Double.MAX_VALUE
        val k = cos(Math.toRadians(lat))
        for (i in best until coords.size) {
            val dx = (coords[i][0] - lon) * k; val dy = coords[i][1] - lat; val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    /** How far a point is from the route line (metres, to the nearest segment, flat-earth within a segment). */
    fun offRoute(lat: Double, lon: Double, coords: List<DoubleArray>): Double {
        if (coords.size < 2) return 0.0
        val k = cos(Math.toRadians(lat)) * 111320.0; val m = 110540.0
        var best = Double.MAX_VALUE
        for (i in 0 until coords.size - 1) {
            val ax = (coords[i][0] - lon) * k; val ay = (coords[i][1] - lat) * m
            val bx = (coords[i + 1][0] - lon) * k; val by = (coords[i + 1][1] - lat) * m
            val dx = bx - ax; val dy = by - ay; val len = dx * dx + dy * dy
            val t = if (len == 0.0) 0.0 else (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0)
            val px = ax + t * dx; val py = ay + t * dy
            best = minOf(best, sqrt(px * px + py * py))
        }
        return best
    }

    fun lineJson(coords: List<DoubleArray>): String {
        val a = JSONArray(); coords.forEach { a.put(JSONArray().put(it[0]).put(it[1])) }
        return JSONObject().put("type", "Feature").put("properties", JSONObject())
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", a)).toString()
    }

    fun pointJson(lat: Double, lon: Double, props: JSONObject = JSONObject()): JSONObject =
        JSONObject().put("type", "Feature").put("properties", props)
            .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(lon).put(lat)))

    fun distText(m: Double): String = if (m >= 1000) "%.1f km".format(m / 1000) else "${(m / 10).roundToInt() * 10} m"
    fun timeText(s: Double): String { val min = (s / 60).roundToInt(); return if (min >= 60) tr("${min / 60} h ${min % 60} min", "${min / 60} sa ${min % 60} dk") else tr("$min min", "$min dk") }
}
