package com.umutk.pulse.extras.maps

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * The person's own keys for map services (Settings > Map > Keys). Nothing is built in: each service is used with the person's
 * own key, under that service's own terms, and only when its key is filled in. With no key, Pulse uses the free OpenStreetMap services.
 */
object MapKeys {
    /** The services, in the order they are tried. */
    val ids = listOf("google", "mapbox", "yandex", "apple", "tomtom")
    @Volatile private var app: Context? = null
    fun init(c: Context) { app = c.applicationContext }
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun get(c: Context, id: String): String = if (id == "tomtom") MapSources.tomtomKey(c) else (sp(c).getString("key_$id", "") ?: "").trim()
    fun set(c: Context, id: String, v: String) { if (id == "tomtom") MapSources.setTomtomKey(c, v) else sp(c).edit().putString("key_$id", v.trim()).apply() }
    /** A key, read without a context (the app's own, set when Maps opens). */
    fun of(id: String): String = app?.let { get(it, id) }.orEmpty()
    fun has(id: String) = of(id).isNotBlank()
    fun name(id: String) = when (id) { "google" -> "Google Maps Platform"; "mapbox" -> "Mapbox"; "yandex" -> "Yandex"; "apple" -> "Apple Maps (MapKit)"; else -> "TomTom" }
}

/**
 * The keyed map services: search, driving routes with traffic and tolls, and transit with times. Each answers only with its own key
 * (the person's), the first one that gives an answer wins, and the free OpenStreetMap services are the fallback.
 */
object MapProviders {
    private const val UA = "Pulse-Maps/1.0 (Android)"
    private val TZ: TimeZone = TimeZone.getDefault()
    private fun lang() = if (tr("en", "tr") == "tr") "tr" else Locale.getDefault().language.ifBlank { "en" }

    private fun http(url: String, body: String? = null, headers: Map<String, String> = emptyMap()): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", if (lang() == "tr") "tr,en" else "en")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        c.connectTimeout = 12000; c.readTimeout = 20000
        try {
            if (body != null) {
                c.requestMethod = "POST"; c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            if (code !in 200..299) error("HTTP $code " + (c.errorStream?.bufferedReader()?.use { it.readText() }?.take(200) ?: ""))
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** The last service that answered, for the small "via" line ("" for OpenStreetMap). */
    @Volatile var lastVia = ""

    // ---------------- place details ----------------

    /** What people say about a place: its stars, how many rated it, open now or not, photos and a few reviews (author, stars, text). */
    class Details(val rating: Double, val count: Int, val openNow: Boolean?, val photos: List<String>, val reviews: List<Triple<String, Int, String>>, val via: String,
        // from Google Maps' own pages (MapGoogleFree): its status line, price level, hours, menu link, the place's page and its short summary
        val status: String = "", val price: String = "", val hours: List<String> = emptyList(), val menu: String = "", val page: String = "", val summary: String = "")
    private val detailMem = java.util.concurrent.ConcurrentHashMap<String, Details>()

    /**
     * The place's stars, photos and reviews from Google Places with the person's own key, whatever map is on screen (the map style
     * only draws the map; this is asked separately). Null with no key or nothing found; the free photos (Wikimedia) still show.
     */
    suspend fun details(p: Place): Details? = withContext(Dispatchers.IO) {
        if (!MapKeys.has("google") || p.name.isBlank()) return@withContext null
        val k = "%.5f,%.5f,%s".format(Locale.US, p.lat, p.lon, p.name)
        detailMem[k]?.let { return@withContext it }
        runCatching {
            val body = JSONObject().put("textQuery", p.name).put("languageCode", lang()).put("maxResultCount", 1)
                .put("locationBias", JSONObject().put("circle", JSONObject().put("center", JSONObject().put("latitude", p.lat).put("longitude", p.lon)).put("radius", 120.0)))
            val key = MapKeys.of("google")
            val o = JSONObject(http("https://places.googleapis.com/v1/places:searchText", body.toString(), mapOf("X-Goog-Api-Key" to key,
                "X-Goog-FieldMask" to "places.location,places.rating,places.userRatingCount,places.currentOpeningHours.openNow,places.photos.name,places.reviews.rating,places.reviews.text.text,places.reviews.authorAttribution.displayName")))
            val g = o.optJSONArray("places")?.optJSONObject(0) ?: return@runCatching null
            // the answer must be the place on the map, not a namesake across town
            val loc = g.optJSONObject("location")
            if (loc != null && MapNav.meters(p.lat, p.lon, loc.optDouble("latitude"), loc.optDouble("longitude")) > 250) return@runCatching null
            val ph = g.optJSONArray("photos")
            val photos = (0 until minOf(8, ph?.length() ?: 0)).mapNotNull { i -> ph!!.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() } }
                .map { "https://places.googleapis.com/v1/$it/media?maxWidthPx=480&key=${enc(key)}" }
            val rv = g.optJSONArray("reviews")
            val reviews = (0 until minOf(5, rv?.length() ?: 0)).mapNotNull { i -> rv!!.optJSONObject(i)?.let { r ->
                val t = r.optJSONObject("text")?.optString("text").orEmpty(); if (t.isBlank()) null
                else Triple(r.optJSONObject("authorAttribution")?.optString("displayName").orEmpty(), r.optInt("rating"), t) } }
            Details(g.optDouble("rating", 0.0).let { if (it.isNaN()) 0.0 else it }, g.optInt("userRatingCount"),
                g.optJSONObject("currentOpeningHours")?.let { if (it.has("openNow")) it.optBoolean("openNow") else null }, photos, reviews, "Google")
        }.getOrNull()?.also { detailMem[k] = it }
    }

    // ---------------- search ----------------

    /** Places for [q] near the person: Google, then Mapbox, Yandex, Apple (whichever has a key), then Photon and Nominatim (free). */
    suspend fun search(q: String, lat: Double?, lon: Double?): List<Place> = withContext(Dispatchers.IO) {
        val keyed = listOf<Pair<String, () -> List<Place>>>(
            "google" to { google(q, lat, lon) }, "mapbox" to { mapbox(q, lat, lon) }, "yandex" to { yandex(q, lat, lon) }, "apple" to { apple(q, lat, lon) })
        for ((id, f) in keyed) if (MapKeys.has(id)) {
            val r = runCatching { f() }.getOrNull()
            if (!r.isNullOrEmpty()) { lastVia = MapKeys.name(id); return@withContext if (r.size > 3) r else r + free(q, lat, lon).filter { p -> r.none { o -> MapNav.meters(o.lat, o.lon, p.lat, p.lon) < 120 } } }
        }
        lastVia = ""
        // a whole address with its quarter, building and door: taken apart, the services find nothing for it as it is
        val at = TrAddress.parse(q)?.let { p -> runCatching { TrAddress.find(p, lat, lon) }.getOrNull() }
        if (!at.isNullOrEmpty()) return@withContext at
        free(q, lat, lon)
    }

    private fun google(q: String, lat: Double?, lon: Double?): List<Place> {
        val body = JSONObject().put("textQuery", q).put("languageCode", lang()).put("maxResultCount", 10)
        if (lat != null && lon != null) body.put("locationBias", JSONObject().put("circle", JSONObject()
            .put("center", JSONObject().put("latitude", lat).put("longitude", lon)).put("radius", 30000.0)))
        val o = JSONObject(http("https://places.googleapis.com/v1/places:searchText", body.toString(), mapOf(
            "X-Goog-Api-Key" to MapKeys.of("google"),
            "X-Goog-FieldMask" to "places.displayName,places.formattedAddress,places.location,places.primaryTypeDisplayName")))
        val a = o.optJSONArray("places") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val p = a.getJSONObject(i); val loc = p.optJSONObject("location") ?: return@mapNotNull null
            val kind = p.optJSONObject("primaryTypeDisplayName")?.optString("text").orEmpty()
            Place(p.optJSONObject("displayName")?.optString("text").orEmpty().ifBlank { p.optString("formattedAddress") },
                listOf(kind, p.optString("formattedAddress")).filter { it.isNotBlank() }.joinToString(" · "),
                loc.getDouble("latitude"), loc.getDouble("longitude"))
        }
    }

    private fun mapbox(q: String, lat: Double?, lon: Double?): List<Place> {
        var u = "https://api.mapbox.com/search/searchbox/v1/forward?q=${enc(q)}&language=${lang()}&limit=10&access_token=${enc(MapKeys.of("mapbox"))}"
        if (lat != null && lon != null) u += "&proximity=$lon,$lat"
        val a = JSONObject(http(u)).optJSONArray("features") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val f = a.getJSONObject(i); val pr = f.optJSONObject("properties") ?: return@mapNotNull null
            val c = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            Place(pr.optString("name"), pr.optString("full_address").ifBlank { pr.optString("place_formatted") }, c.getDouble(1), c.getDouble(0))
        }
    }

    private fun yandex(q: String, lat: Double?, lon: Double?): List<Place> {
        var u = "https://search-maps.yandex.ru/v1/?text=${enc(q)}&lang=${if (lang() == "tr") "tr_TR" else "en_US"}&results=10&apikey=${enc(MapKeys.of("yandex"))}"
        if (lat != null && lon != null) u += "&ll=$lon,$lat&spn=0.6,0.6"
        val a = JSONObject(http(u)).optJSONArray("features") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val f = a.getJSONObject(i); val pr = f.optJSONObject("properties") ?: return@mapNotNull null
            val c = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            Place(pr.optString("name"), pr.optString("description"), c.getDouble(1), c.getDouble(0))
        }
    }

    // Apple's Maps Server API: the person's MapKit token is traded for a short access token (kept until it runs out)
    private var appleToken = ""; private var appleUntil = 0L
    private fun appleAccess(): String {
        if (appleToken.isNotBlank() && System.currentTimeMillis() < appleUntil) return appleToken
        val o = JSONObject(http("https://maps-api.apple.com/v1/token", headers = mapOf("Authorization" to "Bearer " + MapKeys.of("apple"))))
        appleToken = o.getString("accessToken"); appleUntil = System.currentTimeMillis() + (o.optLong("expiresInSeconds", 1800) - 60) * 1000
        return appleToken
    }
    private fun apple(q: String, lat: Double?, lon: Double?): List<Place> {
        var u = "https://maps-api.apple.com/v1/search?q=${enc(q)}&lang=${if (lang() == "tr") "tr-TR" else "en-US"}"
        if (lat != null && lon != null) u += "&searchLocation=$lat,$lon"
        val a = JSONObject(http(u, headers = mapOf("Authorization" to "Bearer " + appleAccess()))).optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val r = a.getJSONObject(i); val c = r.optJSONObject("coordinate") ?: return@mapNotNull null
            val lines = r.optJSONArray("formattedAddressLines")
            Place(r.optString("name"), (0 until (lines?.length() ?: 0)).joinToString(", ") { lines!!.optString(it) }, c.getDouble("latitude"), c.getDouble("longitude"))
        }
    }

    /**
     * The free search: Photon (it finds shops, cafés and stops by name near the person, which Nominatim alone often missed,
     * as in Tekirdağ) together with Nominatim; one place found by both is listed once.
     */
    private suspend fun free(q: String, lat: Double?, lon: Double?): List<Place> {
        val photon = runCatching {
            var u = "https://photon.komoot.io/api/?q=${enc(q)}&limit=10"
            if (lat != null && lon != null) u += "&lat=$lat&lon=$lon"
            val a = JSONObject(http(u)).optJSONArray("features") ?: JSONArray()
            (0 until a.length()).mapNotNull { i ->
                val f = a.getJSONObject(i); val p = f.optJSONObject("properties") ?: return@mapNotNull null
                val c = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
                val street = listOf(p.optString("street"), p.optString("housenumber")).filter { it.isNotBlank() }.joinToString(" ")
                val detail = listOf(street, p.optString("district"), p.optString("city").ifBlank { p.optString("county") }, p.optString("state"))
                    .filter { it.isNotBlank() }.distinct().joinToString(", ")
                Place(p.optString("name").ifBlank { street }, detail, c.getDouble(1), c.getDouble(0))
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
        val nomi = MapNav.search(q, lat, lon)
        val out = ArrayList<Place>()
        (photon + nomi).forEach { p -> if (out.none { o -> o.name.equals(p.name, true) && MapNav.meters(o.lat, o.lon, p.lat, p.lon) < 150 }) out += p }
        // nearest first when the person's place is known (the services sort by fame, not by distance)
        return if (lat != null && lon != null) out.sortedBy { MapNav.meters(lat, lon, it.lat, it.lon) * (if (out.indexOf(it) < 3) 0.6 else 1.0) } else out
    }

    // ---------------- driving with traffic ----------------

    /** A car route with live traffic and tolls from the first keyed service that answers; null with no key (Valhalla then). */
    suspend fun drive(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, avoidTolls: Boolean): Route? = withContext(Dispatchers.IO) {
        if (MapKeys.has("google")) runCatching { googleDrive(fromLat, fromLon, toLat, toLon, avoidTolls) }.getOrNull()?.let { return@withContext it }
        if (MapKeys.has("mapbox")) runCatching { mapboxDrive(fromLat, fromLon, toLat, toLon, avoidTolls) }.getOrNull()?.let { return@withContext it }
        if (MapKeys.has("tomtom")) runCatching { tomtomDrive(fromLat, fromLon, toLat, toLon, avoidTolls) }.getOrNull()?.let { return@withContext it }
        null
    }

    private fun secs(s: String?): Double = s?.removeSuffix("s")?.toDoubleOrNull() ?: 0.0
    private fun ll(lat: Double, lon: Double) = JSONObject().put("location", JSONObject().put("latLng", JSONObject().put("latitude", lat).put("longitude", lon)))

    private fun googleDrive(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, avoidTolls: Boolean): Route? {
        val body = JSONObject().put("origin", ll(fromLat, fromLon)).put("destination", ll(toLat, toLon))
            .put("travelMode", "DRIVE").put("routingPreference", "TRAFFIC_AWARE_OPTIMAL")
            .put("extraComputations", JSONArray().put("TOLLS").put("TRAFFIC_ON_POLYLINE"))
            .put("languageCode", lang()).put("units", "METRIC")
            .put("routeModifiers", JSONObject().put("avoidTolls", avoidTolls).put("avoidFerries", RouteAvoid.ferries).put("avoidHighways", RouteAvoid.highways))
        val o = JSONObject(http("https://routes.googleapis.com/directions/v2:computeRoutes", body.toString(), mapOf(
            "X-Goog-Api-Key" to MapKeys.of("google"),
            "X-Goog-FieldMask" to "routes.duration,routes.staticDuration,routes.distanceMeters,routes.polyline.encodedPolyline," +
                "routes.legs.steps.navigationInstruction,routes.legs.steps.startLocation,routes.travelAdvisory.tollInfo,routes.travelAdvisory.speedReadingIntervals")))
        val r = o.optJSONArray("routes")?.optJSONObject(0) ?: return null
        val coords = polyline(r.getJSONObject("polyline").getString("encodedPolyline"), 1e5)
        if (coords.size < 2) return null
        val steps = ArrayList<RouteStep>(); var from = 0
        r.optJSONArray("legs")?.let { legs -> for (l in 0 until legs.length()) legs.getJSONObject(l).optJSONArray("steps")?.let { st ->
            for (i in 0 until st.length()) {
                val s = st.getJSONObject(i)
                val text = s.optJSONObject("navigationInstruction")?.optString("instructions").orEmpty().replace('\n', ' ')
                val loc = s.optJSONObject("startLocation")?.optJSONObject("latLng") ?: continue
                val la = loc.getDouble("latitude"); val lo = loc.getDouble("longitude")
                val at = MapNav.nearest(la, lo, coords, from).also { from = it }
                if (text.isNotBlank()) steps += RouteStep(text, la, lo, if (steps.isEmpty()) "depart" else "turn", "", at)
            }
        } }
        steps += RouteStep(tr("You have arrived", "Vardınız"), toLat, toLon, "arrive", "", coords.size - 1)
        val adv = r.optJSONObject("travelAdvisory")
        val jams = ArrayList<IntArray>()
        adv?.optJSONArray("speedReadingIntervals")?.let { a -> for (i in 0 until a.length()) {
            val v = a.getJSONObject(i); val lvl = when (v.optString("speed")) { "SLOW" -> 1; "TRAFFIC_JAM" -> 3; else -> 0 }
            if (lvl > 0) jams += intArrayOf(v.optInt("startPolylinePointIndex"), v.optInt("endPolylinePointIndex"), lvl)
        } }
        val toll = adv?.optJSONObject("tollInfo")?.let { ti ->
            val pr = ti.optJSONArray("estimatedPrice")
            if (pr != null && pr.length() > 0) (0 until pr.length()).joinToString(" + ") { k ->
                val m = pr.getJSONObject(k); val v = m.optString("units", "0").toDoubleOrNull()?.plus(m.optLong("nanos") / 1e9) ?: 0.0
                "%.2f %s".format(v, m.optString("currencyCode"))
            } else tr("Toll roads", "Paralı yol")
        }.orEmpty()
        return Route(coords, r.optDouble("distanceMeters", 0.0), secs(r.optString("duration")), steps, "car",
            jams = jams, toll = toll, usual = secs(r.optString("staticDuration")), via = "Google")
    }

    private fun mapboxDrive(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, avoidTolls: Boolean): Route? {
        val u = "https://api.mapbox.com/directions/v5/mapbox/driving-traffic/$fromLon,$fromLat;$toLon,$toLat?geometries=polyline6&overview=full&steps=true" +
            "&annotations=congestion&language=${lang()}" + (listOfNotNull("toll".takeIf { avoidTolls }, "ferry".takeIf { RouteAvoid.ferries }, "motorway".takeIf { RouteAvoid.highways }).takeIf { it.isNotEmpty() }?.joinToString(",", "&exclude=") ?: "") + "&access_token=${enc(MapKeys.of("mapbox"))}"
        val r = JSONObject(http(u)).optJSONArray("routes")?.optJSONObject(0) ?: return null
        val coords = polyline(r.getString("geometry"), 1e6)
        if (coords.size < 2) return null
        val steps = ArrayList<RouteStep>(); val jams = ArrayList<IntArray>(); var from = 0; var tolls = false; var off = 0
        val legs = r.optJSONArray("legs") ?: JSONArray()
        for (l in 0 until legs.length()) {
            val leg = legs.getJSONObject(l)
            leg.optJSONObject("annotation")?.optJSONArray("congestion")?.let { c -> for (i in 0 until c.length()) {
                val lvl = when (c.optString(i)) { "moderate" -> 1; "heavy" -> 2; "severe" -> 3; else -> 0 }
                if (lvl > 0) { val last = jams.lastOrNull(); if (last != null && last[2] == lvl && last[1] == off + i) last[1] = off + i + 1 else jams += intArrayOf(off + i, off + i + 1, lvl) }
            }; off += c.length() }
            leg.optJSONArray("steps")?.let { st -> for (i in 0 until st.length()) {
                val s = st.getJSONObject(i); val m = s.optJSONObject("maneuver") ?: continue
                val loc = m.optJSONArray("location") ?: continue
                val la = loc.getDouble(1); val lo = loc.getDouble(0)
                val at = MapNav.nearest(la, lo, coords, from).also { from = it }
                val type = when (m.optString("type")) { "depart" -> "depart"; "arrive" -> "arrive"; else -> "turn" }
                steps += RouteStep(m.optString("instruction"), la, lo, type, "", at)
                s.optJSONArray("intersections")?.let { xs -> for (k in 0 until xs.length()) xs.getJSONObject(k).optJSONArray("classes")?.let { cl -> for (j in 0 until cl.length()) if (cl.optString(j) == "toll") tolls = true } }
            } }
        }
        return Route(coords, r.optDouble("distance"), r.optDouble("duration"), steps, "car", jams = jams,
            toll = if (tolls) tr("Toll roads", "Paralı yol") else "", usual = r.optDouble("duration_typical", 0.0), via = "Mapbox")
    }

    private fun tomtomDrive(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, avoidTolls: Boolean): Route? {
        val u = "https://api.tomtom.com/routing/1/calculateRoute/$fromLat,$fromLon:$toLat,$toLon/json?traffic=true&instructionsType=text" +
            "&language=${if (lang() == "tr") "tr-TR" else "en-GB"}&sectionType=traffic&sectionType=tollRoad" + listOfNotNull("tollRoads".takeIf { avoidTolls }, "ferries".takeIf { RouteAvoid.ferries }, "motorways".takeIf { RouteAvoid.highways }).joinToString("") { "&avoid=$it" } +
            "&key=${enc(MapKeys.of("tomtom"))}"
        val r = JSONObject(http(u)).optJSONArray("routes")?.optJSONObject(0) ?: return null
        val coords = ArrayList<DoubleArray>()
        r.optJSONArray("legs")?.let { legs -> for (l in 0 until legs.length()) legs.getJSONObject(l).optJSONArray("points")?.let { pts ->
            for (i in 0 until pts.length()) pts.getJSONObject(i).let { coords += doubleArrayOf(it.getDouble("longitude"), it.getDouble("latitude")) }
        } }
        if (coords.size < 2) return null
        val sum = r.getJSONObject("summary")
        val steps = ArrayList<RouteStep>()
        r.optJSONObject("guidance")?.optJSONArray("instructions")?.let { a -> for (i in 0 until a.length()) {
            val g = a.getJSONObject(i); val pt = g.optJSONObject("point") ?: continue
            val msg = g.optString("message"); if (msg.isBlank()) continue
            steps += RouteStep(msg, pt.getDouble("latitude"), pt.getDouble("longitude"),
                when (g.optString("instructionType")) { "LOCATION_DEPARTURE" -> "depart"; "LOCATION_ARRIVAL" -> "arrive"; else -> "turn" }, "",
                g.optInt("pointIndex").coerceIn(0, coords.size - 1))
        } }
        if (steps.none { it.type == "arrive" }) steps += RouteStep(tr("You have arrived", "Vardınız"), toLat, toLon, "arrive", "", coords.size - 1)
        val jams = ArrayList<IntArray>(); var tolls = false
        r.optJSONArray("sections")?.let { a -> for (i in 0 until a.length()) {
            val sct = a.getJSONObject(i)
            when (sct.optString("sectionType")) {
                "TRAFFIC" -> { val mag = sct.optInt("magnitudeOfDelay", 1); jams += intArrayOf(sct.optInt("startPointIndex"), sct.optInt("endPointIndex"), if (mag >= 3) 3 else if (mag == 2) 2 else 1) }
                "TOLL_ROAD" -> tolls = true
            }
        } }
        return Route(coords, sum.optDouble("lengthInMeters"), sum.optDouble("travelTimeInSeconds"), steps, "car", jams = jams,
            toll = if (tolls) tr("Toll roads", "Paralı yol") else "", usual = sum.optDouble("noTrafficTravelTimeInSeconds", 0.0), via = "TomTom")
    }

    // ---------------- transit with times (Google) ----------------

    /**
     * Transit from Google's Routes API with the person's key: buses, metro, Marmaray, metrobüs, trams and ferries with their times,
     * leaving at [at] (now when null). The other ways it found become the transit choices.
     */
    suspend fun transit(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: Calendar?): List<Route> = withContext(Dispatchers.IO) {
        if (!MapKeys.has("google")) return@withContext emptyList()
        runCatching {
            val body = JSONObject().put("origin", ll(fromLat, fromLon)).put("destination", ll(toLat, toLon))
                .put("travelMode", "TRANSIT").put("computeAlternativeRoutes", true).put("languageCode", lang()).put("units", "METRIC")
            if (at != null) body.put("departureTime", rfc(at))
            body.put("transitPreferences", JSONObject().put("routingPreference", "LESS_WALKING"))
            val o = JSONObject(http("https://routes.googleapis.com/directions/v2:computeRoutes", body.toString(), mapOf(
                "X-Goog-Api-Key" to MapKeys.of("google"),
                "X-Goog-FieldMask" to "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,routes.travelAdvisory.transitFare,routes.legs.steps.travelMode," +
                    "routes.legs.steps.staticDuration,routes.legs.steps.distanceMeters,routes.legs.steps.polyline.encodedPolyline," +
                    "routes.legs.steps.startLocation,routes.legs.steps.transitDetails")))
            val a = o.optJSONArray("routes") ?: return@runCatching emptyList<Route>()
            (0 until a.length()).mapNotNull { i -> runCatching { googleTransit(a.getJSONObject(i), fromLat, fromLon, toLat, toLon) }.getOrNull() }
        }.getOrDefault(emptyList())
    }

    private fun rfc(c: Calendar): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(c.time)
    private fun moment(s: String): Long = runCatching { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.take(19))!!.time }.getOrDefault(0L)
    private fun clock(s: String, z: TimeZone): String = moment(s).let { t -> if (t == 0L) "" else SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = z }.format(java.util.Date(t)) }

    /** Google's vehicle types as Pulse's kinds (a metrobüs in Istanbul is a bus numbered 34...). */
    fun kindOf(type: String, short: String, name: String): String = when (type) {
        "SUBWAY", "METRO_RAIL" -> "subway"
        "TRAM" -> "tram"; "MONORAIL" -> "monorail"; "LIGHT_RAIL" -> "light_rail"
        "HEAVY_RAIL", "COMMUTER_TRAIN", "HIGH_SPEED_TRAIN", "LONG_DISTANCE_TRAIN", "RAIL" -> "train"
        "FERRY" -> "ferry"; "CABLE_CAR", "GONDOLA_LIFT", "FUNICULAR" -> "funicular"
        "SHARE_TAXI" -> "share_taxi"; "TROLLEYBUS" -> "bus"
        else -> if (Regex("^34[A-Z]{0,2}$").matches(short.trim().uppercase(Locale.US)) || name.contains("metrob", true)) "metrobus"
            else if (name.contains("minib", true) || name.contains("dolmu", true)) "minibus" else "bus"
    }
    fun kindName(k: String): String = when (k) {
        "subway", "light_rail", "monorail" -> "Metro"; "tram" -> NavVoice.t("Tram", "Tramvay"); "train" -> NavVoice.t("Train", "Tren"); "ferry" -> NavVoice.t("Ferry", "Vapur")
        "funicular" -> NavVoice.t("Funicular", "Füniküler"); "metrobus" -> "Metrobüs"; "minibus" -> NavVoice.t("Minibus", "Minibüs"); "share_taxi" -> "Dolmuş"
        "coach" -> NavVoice.t("Intercity bus", "Şehirlerarası otobüs"); "car" -> NavVoice.t("Taxi", "Taksi")
        else -> NavVoice.t("Bus", "Otobüs")
    }

    private fun googleTransit(r: JSONObject, fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Route? {
        val legs = ArrayList<Leg>(); val steps = ArrayList<RouteStep>(); val zone = TripZone.at(fromLat, fromLon); var first = 0L; var last = 0L; var before = 0.0
        var walkC = ArrayList<DoubleArray>(); var walkS = 0.0; var walkM = 0.0
        fun flushWalk(to: String) {
            if (walkC.size < 2) { walkC = ArrayList(); walkS = 0.0; walkM = 0.0; return }
            legs += Leg("walk", walkC, to = to, seconds = walkS)
            walkC = ArrayList(); walkS = 0.0; walkM = 0.0
        }
        val st = ArrayList<JSONObject>()
        r.optJSONArray("legs")?.let { ls -> for (l in 0 until ls.length()) ls.getJSONObject(l).optJSONArray("steps")?.let { a -> for (i in 0 until a.length()) st += a.getJSONObject(i) } }
        for (s in st) {
            val pts = s.optJSONObject("polyline")?.optString("encodedPolyline")?.let { polyline(it, 1e5) }.orEmpty()
            val td = s.optJSONObject("transitDetails")
            if (s.optString("travelMode") != "TRANSIT" || td == null) {
                walkC.addAll(pts); walkS += secs(s.optString("staticDuration")); walkM += s.optDouble("distanceMeters", 0.0); continue
            }
            val sd = td.optJSONObject("stopDetails") ?: JSONObject()
            val dep = sd.optJSONObject("departureStop"); val arr = sd.optJSONObject("arrivalStop")
            val tl = td.optJSONObject("transitLine") ?: JSONObject()
            val short = tl.optString("nameShort").ifBlank { tl.optString("name") }
            val kind = kindOf(tl.optJSONObject("vehicle")?.optString("type").orEmpty(), short, tl.optString("name"))
            val depT = clock(sd.optString("departureTime"), zone); val arrT = clock(sd.optString("arrivalTime"), zone)
            if (first == 0L) { first = moment(sd.optString("departureTime")); before = walkS }; last = moment(sd.optString("arrivalTime"))
            val depName = dep?.optString("name").orEmpty(); val arrName = arr?.optString("name").orEmpty()
            if (walkC.size >= 2) {
                val wl = walkS
                steps += RouteStep(tr("Walk ${MapNav.timeText(wl)} to $depName", "$depName durağına ${MapNav.timeText(wl)} yürü"),
                    walkC.first()[1], walkC.first()[0], if (steps.isEmpty()) "depart" else "turn", "", leg = legs.size)
                flushWalk(depName)
            }
            val headsign = td.optString("headsign"); val n = td.optInt("stopCount")
            val c = pts.ifEmpty { listOf(doubleArrayOf(fromLon, fromLat), doubleArrayOf(toLon, toLat)) }
            legs += Leg(kind, c, short, depName, arrName, secs(s.optString("staticDuration")), tl.optString("color"), depT, arrT, headsign, n)
            steps += RouteStep((if (depT.isNotBlank()) "$depT · " else "") +
                NavVoice.t("${kindName(kind)} $short towards $headsign; get off at $arrName" + (if (arrT.isNotBlank()) " ($arrT)" else ""),
                    "${kindName(kind)} $short ($headsign yönü); $arrName durağında in" + (if (arrT.isNotBlank()) " ($arrT)" else "")),
                c.first()[1], c.first()[0], "turn", "", leg = legs.size - 1)
        }
        if (legs.none { it.mode != "walk" }) return null
        // the whole trip's price, where the agencies tell Google theirs
        r.optJSONObject("travelAdvisory")?.optJSONObject("transitFare")?.let { m -> val v = (m.optString("units").toDoubleOrNull() ?: 0.0) + m.optLong("nanos") / 1e9
            if (v > 0.0) legs.first { it.mode != "walk" }.fare = RideFare(v, null, null, m.optString("currencyCode"), "Google", "", whole = true) }
        val after = walkS
        if (walkC.size >= 2) { steps += RouteStep(tr("Walk ${MapNav.timeText(walkS)}", "${MapNav.timeText(walkS)} yürü"), walkC.first()[1], walkC.first()[0], "turn", "", leg = legs.size); flushWalk("") }
        val coords = ArrayList<DoubleArray>(); val start = IntArray(legs.size)
        legs.forEachIndexed { i, lg -> start[i] = coords.size; coords += lg.coords }
        val fixed = steps.map { s -> RouteStep(s.text, s.lat, s.lon, s.type, "", start.getOrElse(s.leg) { coords.size - 1 }.coerceIn(0, maxOf(0, coords.size - 1)), s.text, s.leg) } +
            RouteStep(tr("You arrive", "Varış"), toLat, toLon, "arrive", "", maxOf(0, coords.size - 1))
        if (coords.size < 2) return null
        return Route(coords, r.optDouble("distanceMeters", 0.0), secs(r.optString("duration")), fixed, "transit", legs, via = "Google")
            .let { if (first > 0L && last > first) it.timed(first - (before * 1000).toLong(), last + (after * 1000).toLong(), zone, false) else it }
    }

    /** An encoded polyline (precision 1e5 for Google, 1e6 for Mapbox's polyline6) as lon, lat points. */
    fun polyline(e: String, f: Double): List<DoubleArray> {
        val out = ArrayList<DoubleArray>(); var i = 0; var lat = 0L; var lon = 0L
        while (i < e.length) {
            for (k in 0..1) {
                var r = 0L; var sh = 0; var b: Int
                do { b = e[i++].code - 63; r = r or ((b and 0x1f).toLong() shl sh); sh += 5 } while (b >= 0x20 && i < e.length)
                val d = if (r and 1L != 0L) (r shr 1).inv() else r shr 1
                if (k == 0) lat += d else lon += d
            }
            out += doubleArrayOf(lon / f, lat / f)
        }
        return out
    }
}

/**
 * Plain words in the search box: "Beyoğlu'na gideceğim", "Kadıköy'e nasıl giderim", "otobüsle Taksim'e", "directions to the airport"
 * give the place and, when said, how to go; the route is then planned at once.
 */
object MapAsk {
    class Ask(val place: String, val profile: String?)
    private val TR = Locale("tr", "TR")
    fun parse(q0: String): Ask? {
        val q = q0.trim().replace(Regex("\\s+"), " ")
        val l = q.lowercase(TR)
        val profile = when {
            Regex("otobüs|metro|marmaray|metrobüs|toplu taşıma|vapur|tramvay|dolmuş|by bus|by metro|by transit|by train|by ferry").containsMatchIn(l) -> "transit"
            Regex("yürüyerek|yürüye|yaya|on foot|walking|walk to").containsMatchIn(l) -> "foot"
            Regex("bisiklet|by bike|cycling").containsMatchIn(l) -> "bike"
            Regex("arabayla|araçla|arabam|by car|driving|drive to").containsMatchIn(l) -> "car"
            else -> null
        }
        // English: "go to X", "directions to X", "how do I get to X", "take me to X", "route to X"
        Regex("(?:go(?:ing)? to|directions to|get to|take me to|route to|navigate to|drive to|walk to)\\s+(.+)$", RegexOption.IGNORE_CASE).find(q)?.let {
            return Ask(clean(it.groupValues[1]), profile)
        }
        // Turkish: the place carries the "to" ending (-(y)a/-(y)e, after an apostrophe or not) before a verb of going
        val verbs = "gideceğim|gidicem|gidecem|gitmek istiyorum|gitmem lazım|gidiyorum|nasıl giderim|nasıl gidilir|nasıl gidebilirim|yol tarifi|rota|götür|git|gidelim"
        val m = Regex("^(.*?)\\s*(?:$verbs)\\b.*$", RegexOption.IGNORE_CASE).find(q) ?: return null
        var place = m.groupValues[1].replace(Regex("(?i)\\b(otobüsle|metroyla|metro ile|marmarayla|metrobüsle|vapurla|tramvayla|dolmuşla|toplu taşımayla|yürüyerek|bisikletle|arabayla|araçla|bana|beni|en hızlı|hemen)\\b"), " ").trim()
        if (place.isBlank()) return null
        place = place.replace(Regex("['’](n?[ae]|y[ae])$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("(?<=[a-zçğıöşü]{3})(ya|ye|na|ne)$", RegexOption.IGNORE_CASE), "")
        return Ask(clean(place), profile)
    }
    private fun clean(s: String) = s.trim().trimEnd('.', '?', '!', ',').trim()
}
