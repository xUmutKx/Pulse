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
class RouteStep(val text: String, val lat: Double, val lon: Double, val type: String, val modifier: String, val idx: Int = 0, val voice: String = text, val leg: Int = -1) {
    /** the lanes before this turn (empty: not known), and the exit to take: a roundabout's count or a motorway exit's number ("" none) */
    @Volatile var lanes: List<Lane> = emptyList()
    @Volatile var exit: String = ""
    /** what Valhalla calls this turn (its own number for it); -1 from any other service */
    var kind: Int = -1
}

/**
 * A route. [jams]: the stretches of the line with traffic (first point, last point, level 1 slow, 2 heavy, 3 standing);
 * [toll]: what the toll roads on it cost, or that there are some ("" for none); [usual]: the time it takes with no traffic (0: unknown);
 * [via]: where the route came from (Google, Mapbox, TomTom...).
 */
class Route(val coords: List<DoubleArray>, val meters: Double, val seconds: Double, val steps: List<RouteStep>, val profile: String, val legs: List<Leg> = emptyList(),
            val jams: List<IntArray> = emptyList(), val toll: String = "", val usual: Double = 0.0, val via: String = "") {
    /** By public transport: the moments of leaving and of arriving (0: not known), the clock they are read in, and whether they are only reckoned (no timetable). */
    var leaves = 0L; var arrives = 0L; var zone: java.util.TimeZone = java.util.TimeZone.getDefault(); var about = false
    /** The ways this one was found among, itself included: they travel with the route, so a late answer never puts its list under another one. */
    @Volatile var choices: List<Route> = emptyList()

    /** The same route with its two moments; the time it takes is the time between them, to the minute as they are shown. */
    fun timed(from: Long, to: Long, z: java.util.TimeZone, reckoned: Boolean): Route {
        val a = Math.floorDiv(from, 60_000L) * 60_000L; val b = maxOf(a + 60_000L, Math.floorDiv(to + 30_000L, 60_000L) * 60_000L)
        return Route(coords, meters, (b - a) / 1000.0, steps, profile, legs, jams, toll, usual, via).also { it.leaves = a; it.arrives = b; it.zone = z; it.about = reckoned }
    }
    fun clock(t: Long): String = if (t == 0L) "" else java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).apply { timeZone = zone }.format(java.util.Date(t))
    /** What the ways are compared by; [asked]: when leaving was wanted. */
    internal fun facts(asked: Long): TripFacts {
        val rides = legs.filter { it.mode != "walk" }; val w = legs.filter { it.mode == "walk" }
        return TripFacts(IstRail.rideKey(this), asked, if (leaves > 0) leaves else asked, if (leaves > 0) arrives else asked + (seconds * 1000).toLong(), w.sumOf { it.seconds }.toInt(), w.maxOfOrNull { it.seconds }?.toInt() ?: 0,
            rides.size, rides.count { it.mode in OFF_ROAD })
    }
    companion object { private val OFF_ROAD = setOf("subway", "marmaray", "tram", "light_rail", "monorail", "funicular", "train", "ferry") }
}

/**
 * One part of a transit trip: a walk (drawn dotted) or a ride on a line from one stop to another. [color]: the line's own colour ("#RRGGBB", "" for
 * the kind's colour); [dep]/[arr]: the times it leaves and arrives as shown ("" when unknown); [headsign]: where it goes; [stops]: stops ridden.
 */
class Leg(val mode: String, val coords: List<DoubleArray>, val line: String = "", val from: String = "", val to: String = "", val seconds: Double = 0.0,
          val color: String = "", val dep: String = "", val arr: String = "", val headsign: String = "", val stops: Int = 0,
          /** the stops ridden, in order (name, lat, lon): the voice says each one as the bus reaches it */
          val stopPts: List<Triple<String, Double, Double>> = emptyList(),
          /** a walk's own turns, in order ("" none known) */
          val walk: List<RouteStep> = emptyList()) {
    /** What the ride costs when its timetable says so, who runs it and where its tickets are sold ("" not known); see [Fares]. */
    internal var fare: RideFare? = null; internal var agency = ""; internal var tickets = ""
}

/**
 * Search (OpenStreetMap's Nominatim) and routing: Valhalla on valhalla1.openstreetmap.de first (it picks the right side of the road
 * from the heading and speaks the turns in the app's language), OSRM on routing.openstreetmap.de when Valhalla gives no route.
 * Both are free public services with fair-use rules: one request at a time, a real User-Agent, no bulk use.
 */
object MapNav {
    private const val UA = "Pulse-Maps/1.0 (Android)"

    internal fun get(url: String): String {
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
            // no connection: the street names kept with the saved areas
            .ifEmpty { runCatching { OfflineRoads.search(q, nearLat, nearLon) }.getOrDefault(emptyList()) }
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
    /**
     * [at]: when to leave (transit; now when null). [avoidTolls]: a car route off the toll roads. With the person's keys the car route
     * comes with live traffic and tolls (Google, Mapbox or TomTom) and transit with real times (Google); the free services follow.
     */
    suspend fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String, heading: Float? = null,
                      at: java.util.Calendar? = null, avoidTolls: Boolean = false): Route? =
        (if (profile == "car") MapProviders.drive(fromLat, fromLon, toLat, toLon, avoidTolls) else null)
            ?: (if (profile == "transit") google(fromLat, fromLon, toLat, toLon, at) else null)
            ?: (if (profile == "transit") istanbul(fromLat, fromLon, toLat, toLon, at) else null)
            ?: (if (profile == "transit") tekirdag(fromLat, fromLon, toLat, toLon, at) else null)
            // abroad: the agencies' own timetables, with changes between metro, bus and train
            ?: (if (profile == "transit") abroad(fromLat, fromLon, toLat, toLon, at) else null)
            ?: (if (profile == "transit") intercity(fromLat, fromLon, toLat, toLon, heading, at) else null)
            ?: (if (profile == "transit") transit(fromLat, fromLon, toLat, toLon, heading, at) else null)
            ?: valhalla(fromLat, fromLon, toLat, toLon, profile, heading)
            // transit: where the server has no timetables it is the walk to and between the stops
            ?: (if (profile == "transit") valhalla(fromLat, fromLon, toLat, toLon, "foot", heading) else null)
            ?: osrm(fromLat, fromLon, toLat, toLon, if (profile == "transit") "foot" else profile, heading)
            // no connection: the roads kept with a saved area, on the phone
            ?: withContext(Dispatchers.IO) { runCatching { OfflineRoads.route(fromLat, fromLon, toLat, toLon, if (profile == "transit") "foot" else profile) }.getOrNull() }

    /**
     * A route through stops: each stretch is planned on its own and the stretches are joined. The arrivals at the stops in between
     * become ordinary steps, so navigation goes on to the end.
     */
    suspend fun chain(pts: List<Pair<Double, Double>>, profile: String, heading: Float? = null, at: java.util.Calendar? = null, avoidTolls: Boolean = false): Route? {
        val coords = ArrayList<DoubleArray>(); val steps = ArrayList<RouteStep>(); val legs = ArrayList<Leg>()
        var meters = 0.0; var seconds = 0.0; var from = at; val parts = ArrayList<Route>()
        for (i in 0 until pts.size - 1) {
            val r = route(pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second, profile, if (i == 0) heading else null, from, avoidTolls) ?: return null
            // the next stretch leaves when this one arrives
            parts += r; if (r.arrives > 0) from = java.util.Calendar.getInstance().apply { timeInMillis = r.arrives }
            val off = if (coords.isEmpty()) 0 else coords.size - 1
            coords += if (coords.isEmpty()) r.coords else r.coords.drop(1)
            val last = i == pts.size - 2
            r.steps.forEach { s ->
                val type = if (!last && s.type == "arrive") "turn" else if (i > 0 && s.type == "depart") "turn" else s.type
                steps += RouteStep(s.text, s.lat, s.lon, type, s.modifier, (s.idx + off).coerceIn(0, maxOf(0, coords.size - 1)), s.voice, s.leg).also { it.kind = s.kind; it.lanes = s.lanes; it.exit = s.exit }
            }
            legs += r.legs; meters += r.meters; seconds += r.seconds
        }
        if (coords.size < 2) return null
        val all = Route(coords, meters, seconds, steps, profile, legs)
        return if (parts.first().leaves > 0 && parts.last().arrives > 0) all.timed(parts.first().leaves, parts.last().arrives, parts.first().zone, parts.any { it.about }) else all
    }

    /** Tekirdağ: the operator's own lines, stops and timetables (Tekulas); its choices are the transit choices. */
    private suspend fun google(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: java.util.Calendar?): Route? {
        val gs = MapProviders.transit(fromLat, fromLon, toLat, toLon, at)
        if (gs.isEmpty()) return null
        // it gives three or four ways at most: in Istanbul the other metro, Marmaray and boat ways join them
        val more = if (!IstRail.inArea(fromLat, fromLon) || !IstRail.inArea(toLat, toLon)) emptyList() else runCatching { IstRail.first(); IstRail.plan(fromLat, fromLon, toLat, toLon, at) }.getOrDefault(emptyList())
        val had = gs.mapTo(HashSet()) { IstRail.rideKey(it) }
        return offer(gs + more.filter { IstRail.rideKey(it) !in had }, at)
    }

    /** İstanbul: trips with transfers between metro, Marmaray, tram, funicular and metrobüs (Transitous, then Pulse's own planner). */
    private suspend fun istanbul(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: java.util.Calendar?): Route? {
        if (!IstRail.inArea(fromLat, fromLon) || !IstRail.inArea(toLat, toLon)) return null
        runCatching { IstRail.first() }
        val rs = runCatching { IstRail.plan(fromLat, fromLon, toLat, toLon, at) }.getOrDefault(emptyList())
        return offer(rs, at)
    }

    /** The ways of a trip in the order they are offered; the first is the route, and all of them know each other. */
    private fun offer(all: List<Route>, at: java.util.Calendar?): Route? {
        val asked = at?.timeInMillis ?: System.currentTimeMillis()
        // a planner that knows no clock: from the moment asked for, reckoned
        val known = all.map { if (it.leaves > 0) it else it.timed(asked, asked + (it.seconds * 1000).toLong(), TripZone.at(it.coords.first()[1], it.coords.first()[0]), true) }
        val rs = TripRank.pick(known) { it.facts(asked) }
        rs.forEach { it.choices = rs }
        return rs.firstOrNull()
    }

    private suspend fun tekirdag(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: java.util.Calendar?): Route? {
        if (!Tekulas.inArea(fromLat, fromLon) || !Tekulas.inArea(toLat, toLon)) return null
        val rs = runCatching { Tekulas.plan(fromLat, fromLon, toLat, toLon, at) }.getOrDefault(emptyList())
        return offer(rs, at)
    }

    /** A walk between two points (Valhalla on foot). */
    suspend fun walk(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Route? = valhalla(fromLat, fromLon, toLat, toLon, "foot", null)

    private suspend fun valhalla(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String, heading: Float?): Route? = withContext(Dispatchers.IO) {
        runCatching {
            val start = JSONObject().put("lat", fromLat).put("lon", fromLon).put("radius", 30)
            if (heading != null) start.put("heading", heading.roundToInt()).put("heading_tolerance", 45)
            val req = JSONObject()
                .put("locations", JSONArray().put(start).put(JSONObject().put("lat", toLat).put("lon", toLon)))
                .put("costing", when (profile) { "bike" -> "bicycle"; "foot" -> "pedestrian"; "transit" -> "multimodal"; else -> "auto" })
                // car: the roads the person keeps off (tolls, ferries, motorways), on the free route too
                .apply { if (profile == "car" && (RouteAvoid.tolls || RouteAvoid.ferries || RouteAvoid.highways)) put("costing_options", JSONObject().put("auto", JSONObject().apply {
                    if (RouteAvoid.tolls) put("use_tolls", 0.0); if (RouteAvoid.ferries) put("use_ferry", 0.0); if (RouteAvoid.highways) put("use_highways", 0.0)
                })) }
                // on foot in a wheelchair: Valhalla's wheelchair walk (no steps, kerbs kept low, gentle slopes)
                .apply { if (profile == "foot" && RouteAvoid.wheelchair) put("costing_options", JSONObject().put("pedestrian", JSONObject().put("type", "wheelchair").put("step_penalty", 600).put("max_grade", 8))) }
                // by bike: keep to the bike lanes and the quiet streets
                .apply { if (profile == "bike" && RouteAvoid.bikeLanes) put("costing_options", JSONObject().put("bicycle", JSONObject().put("use_roads", 0.15).put("avoid_bad_surfaces", 0.4))) }
                .put("directions_options", JSONObject().put("language", NavVoice.t("en-US", "tr-TR")).put("units", "kilometers")).put("turn_lanes", profile == "car")
            val o = JSONObject(get("https://valhalla1.openstreetmap.de/route?json=" + URLEncoder.encode(req.toString(), "UTF-8")))
            tripRoute(o.getJSONObject("trip"), profile)
        }.getOrNull()
    }

    /** A Valhalla trip as a route: its line, its turns (with exits) and its length and time; null for a trip with no answer. */
    internal fun tripRoute(trip: JSONObject, profile: String): Route? {
            if (trip.optInt("status", 0) != 0) return null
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
                    val kind = m.optInt("type"); val (type, side) = NavLanes.turn(kind)
                    val text = m.optString("instruction")
                    val voice = m.optString("verbal_pre_transition_instruction").ifBlank { text }
                    steps += RouteStep(text, coords[at][1], coords[at][0], type, side, at, voice).also { rs ->
                        rs.kind = kind; if (profile == "car") rs.lanes = NavLanes.read(m.optJSONArray("lanes"), kind)
                        // the exit: how many exits round a roundabout, or the number on a motorway exit's sign
                        val n = m.optInt("roundabout_exit_count", 0)
                        rs.exit = if (n > 0) n.toString() else m.optJSONObject("sign")?.optJSONArray("exit_number_elements")?.optJSONObject(0)?.optString("text").orEmpty()
                    }
                }
            }
            if (coords.size < 2) return null
            val sum = trip.getJSONObject("summary")
            return Route(coords, sum.getDouble("length") * 1000, sum.getDouble("time"), steps, profile,
                toll = if (sum.optBoolean("has_toll")) tr("yes", "var") else "")
    }

    private fun overpass(q: String): String = Overpass.query(q, 30000)

    private fun dist(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val r = 6371000.0; val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val h = kotlin.math.sin(dLat / 2).let { it * it } + kotlin.math.cos(Math.toRadians(aLat)) * kotlin.math.cos(Math.toRadians(bLat)) * kotlin.math.sin(dLon / 2).let { it * it }
        return 2 * r * kotlin.math.asin(sqrt(h))
    }

    /** A stop of a bus line, in the line's order. */
    class Stop(val id: Long, val name: String, val lat: Double, val lon: Double)
    /** A bus (or tram / minibus) line from OpenStreetMap: its number, name and its stops in order. */
    class Line(val ref: String, val name: String, val operator: String, val kind: String, val stops: List<Stop>)

    /** The bus lines that stop within [r] m of a point (OpenStreetMap route relations), with their stops. */
    suspend fun linesNear(lat: Double, lon: Double, r: Int = 600): List<Line> = withContext(Dispatchers.IO) {
        runCatching {
            val q = "[out:json][timeout:25];node(around:$r,$lat,$lon)[~\"^(highway|public_transport|railway|amenity)$\"~\"^(bus_stop|platform|stop_position|station|halt|ferry_terminal)$\"]->.a;" +
                "rel(bn.a)[type=route][route~\"^(bus|minibus|trolleybus|tram|share_taxi|subway|light_rail|train|monorail|ferry|funicular)$\"]->.r;.r out body;node(r.r);out body;"
            linesOf(JSONObject(overpass(q)).getJSONArray("elements"))
        }.getOrDefault(emptyList())
    }

    private val cityCache = HashMap<String, List<Line>>()
    /** Where a city's whole network is kept on the phone (set by the transit sheet): a big city's lines come once, then open at once. */
    @Volatile var cityDir: java.io.File? = null
    suspend fun linesIn(id: String, s: Double, w: Double, n: Double, e: Double,
                        routes: String = "bus|minibus|trolleybus|tram|share_taxi|subway|light_rail|train|monorail|ferry|funicular"): List<Line> = withContext(Dispatchers.IO) {
        synchronized(cityCache) { cityCache[id] }?.let { return@withContext it }
        val f = cityDir?.let { java.io.File(it, "city_$id.tsv.gz") }
        // the older builds kept the server's whole answer (Ankara: about 6 MB of JSON): it is read once more, kept in the small form and deleted
        cityDir?.let { java.io.File(it, "city_$id.json") }?.takeIf { it.isFile }?.let { old ->
            runCatching { linesOf(JSONObject(old.readText()).getJSONArray("elements")) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { l ->
                if (f != null && !f.isFile) runCatching { writeCity(f, l); f.setLastModified(old.lastModified()) } }
            old.delete()
        }
        val kept = f?.takeIf { it.isFile && it.length() > 20 }
        // a kept copy younger than ten days is used as it is
        if (kept != null && System.currentTimeMillis() - kept.lastModified() < 10 * 86_400_000L)
            runCatching { readCity(kept) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { l ->
                synchronized(cityCache) { cityCache[id] = l }; return@withContext l }
        // a whole city is big: the server gets two minutes, and the stops come with their names only
        val q = "[out:json][timeout:150];rel[type=route][route~\"^($routes)$\"]($s,$w,$n,$e)->.r;" +
            ".r out body;node(r.r);out body qt;"
        val fresh = runCatching { Overpass.query(q, 170000) }.getOrNull()
        val l = fresh?.let { txt -> runCatching { linesOf(JSONObject(txt).getJSONArray("elements")) }.getOrNull() }?.takeIf { it.isNotEmpty() }
        if (l != null) {
            runCatching { f?.let { writeCity(it, l) } }
            synchronized(cityCache) { cityCache[id] = l }
            return@withContext l
        }
        // no answer now: an older kept copy is still better than nothing
        kept?.let { k -> runCatching { readCity(k) }.getOrNull() } ?: emptyList()
    }

    /**
     * A city's network kept small: only what the lines need (each stop once, with its id, place and name; each line with its number, name,
     * operator, kind and the numbers of its stops), as gzipped text. Ankara's 6 MB answer becomes a few hundred KB.
     */
    private fun clean(t: String) = t.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
    private fun writeCity(f: java.io.File, lines: List<Line>) {
        f.parentFile?.mkdirs()
        val idx = LinkedHashMap<Long, Int>(); val stops = ArrayList<Stop>()
        lines.forEach { l -> l.stops.forEach { st -> if (st.id !in idx) { idx[st.id] = stops.size; stops += st } } }
        val tmp = java.io.File(f.path + ".part")
        java.util.zip.GZIPOutputStream(tmp.outputStream().buffered()).bufferedWriter(Charsets.UTF_8).use { o ->
            o.write("v1\n")
            stops.forEach { st -> o.write("S\t${st.id}\t${"%.6f".format(java.util.Locale.ROOT, st.lat)}\t${"%.6f".format(java.util.Locale.ROOT, st.lon)}\t${clean(st.name)}\n") }
            lines.forEach { l -> o.write("L\t${clean(l.ref)}\t${clean(l.name)}\t${clean(l.operator)}\t${clean(l.kind)}\t${l.stops.joinToString(",") { idx[it.id].toString() }}\n") }
        }
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
    }
    private fun readCity(f: java.io.File): List<Line> {
        val stops = ArrayList<Stop>(); val out = ArrayList<Line>()
        java.util.zip.GZIPInputStream(f.inputStream().buffered()).bufferedReader(Charsets.UTF_8).useLines { seq ->
            seq.forEach { ln ->
                val p = ln.split('\t')
                when (p[0]) {
                    "S" -> if (p.size >= 5) stops += Stop(p[1].toLong(), p[4], p[2].toDouble(), p[3].toDouble())
                    "L" -> if (p.size >= 6) out += Line(p[1], p[2], p[3], p[4], p[5].split(',').mapNotNull { it.toIntOrNull()?.let { i -> stops.getOrNull(i) } })
                }
            }
        }
        return out
    }

    private fun linesOf(el: JSONArray): List<Line> {
        val nodes = HashMap<Long, JSONObject>()
        for (i in 0 until el.length()) el.getJSONObject(i).let { if (it.optString("type") == "node") nodes[it.getLong("id")] = it }
        val out = ArrayList<Line>()
        for (i in 0 until el.length()) {
            val e = el.getJSONObject(i); if (e.optString("type") != "relation") continue
            val t = e.optJSONObject("tags") ?: JSONObject()
            val ms = e.optJSONArray("members") ?: continue
            val stops = ArrayList<Stop>()
            for (k in 0 until ms.length()) {
                val m = ms.getJSONObject(k)
                if (m.optString("type") != "node" || !m.optString("role").startsWith("stop") && !m.optString("role").startsWith("platform")) continue
                val n = nodes[m.getLong("ref")] ?: continue
                val nm = n.optJSONObject("tags")?.optString("name").orEmpty()
                // a stop and its platform are the same stop: one of them is kept
                if (stops.isNotEmpty() && dist(stops.last().lat, stops.last().lon, n.getDouble("lat"), n.getDouble("lon")) < 40) continue
                stops += Stop(n.getLong("id"), nm, n.getDouble("lat"), n.getDouble("lon"))
            }
            if (stops.size >= 2) out += Line(t.optString("ref"), t.optString("name"), t.optString("operator"), t.optString("route"), stops)
        }
        return out
    }

    /**
     * Walk - ride - walk with the bus lines of OpenStreetMap (no timetables are needed): the lines that stop near both ends, the one whose stops in its own
     * direction give the shortest walk at both ends wins. The walks come from Valhalla on foot, the ride follows the road between the two stops.
     */
    private suspend fun transit(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?, at: java.util.Calendar?): Route? = withContext(Dispatchers.IO) {
        runCatching {
            if (dist(fromLat, fromLon, toLat, toLon) < 700) return@runCatching null // a short way is walked
            val q = "[out:json][timeout:25];" +
                "node(around:700,$fromLat,$fromLon)[~\"^(highway|public_transport|railway|amenity)$\"~\"^(bus_stop|platform|stop_position|station|halt|ferry_terminal)$\"]->.a;" +
                "node(around:700,$toLat,$toLon)[~\"^(highway|public_transport|railway|amenity)$\"~\"^(bus_stop|platform|stop_position|station|halt|ferry_terminal)$\"]->.b;" +
                "rel(bn.a)[type=route][route~\"^(bus|minibus|trolleybus|tram|share_taxi|subway|light_rail|train|monorail|ferry|funicular)$\"]->.ra;rel(bn.b)[type=route][route~\"^(bus|minibus|trolleybus|tram|share_taxi|subway|light_rail|train|monorail|ferry|funicular)$\"]->.rb;" +
                "rel.ra.rb->.r;.r out body;node(r.r);out body;"
            val lines = linesOf(JSONObject(overpass(q)).getJSONArray("elements"))
            // the lines whose nearest stop to the start comes before their nearest stop to the end; the walking metres count most
            class Cand(val l: Line, val ia: Int, val ib: Int, val cost: Double)
            val cands = ArrayList<Cand>()
            for (l in lines) {
                val ia = l.stops.indices.minByOrNull { dist(fromLat, fromLon, l.stops[it].lat, l.stops[it].lon) } ?: continue
                val ib = l.stops.indices.filter { it > ia }.minByOrNull { dist(toLat, toLon, l.stops[it].lat, l.stops[it].lon) } ?: continue
                val wa = dist(fromLat, fromLon, l.stops[ia].lat, l.stops[ia].lon); val wb = dist(toLat, toLon, l.stops[ib].lat, l.stops[ib].lon)
                if (wa > 900 || wb > 900) continue
                // rail and ferries are quicker per stop than a bus
                val perStop = if (l.kind in setOf("subway", "light_rail", "train", "monorail", "ferry", "funicular")) 70 else 120
                cands += Cand(l, ia, ib, (wa + wb) * 3 + (ib - ia) * perStop)
            }
            // one choice per line number (the two directions and variants of one line count once)
            val picked = cands.sortedBy { it.cost }.distinctBy { it.l.ref.ifBlank { it.l.name } }.take(6)
            val routes = picked.mapNotNull { c -> runCatching { ride(c.l, c.ia, c.ib, fromLat, fromLon, toLat, toLon, heading) }.getOrNull() }
            offer(routes, at)
        }.getOrNull()
    }

    /**
     * Going to another city (over 35 km): trains, long-distance coaches and ferries of OpenStreetMap that stop near both ends
     * (a station up to 6 km away), and the intercity bus from the bus station (otogar) nearest the start to the one nearest the end.
     * All of them become the transit choices, quickest first.
     */
    private suspend fun abroad(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: java.util.Calendar?): Route? = withContext(Dispatchers.IO) {
        fun turkey(a: Double, o: Double) = a in 35.8..42.2 && o in 25.6..44.9
        if ((turkey(fromLat, fromLon) && turkey(toLat, toLon)) || dist(fromLat, fromLon, toLat, toLon) < 700) return@withContext null
        offer(runCatching { Transitous.plan(fromLat, fromLon, toLat, toLon, at) }.getOrDefault(emptyList()), at)
    }

    private suspend fun intercity(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?, at: java.util.Calendar?): Route? = withContext(Dispatchers.IO) {
        if (dist(fromLat, fromLon, toLat, toLon) < 35_000) return@withContext null
        val out = ArrayList<Route>()
        runCatching {
            val q = "[out:json][timeout:40];" +
                "node(around:6000,$fromLat,$fromLon)[~\"^(public_transport|railway|amenity)$\"~\"^(station|halt|stop_position|platform|ferry_terminal|bus_station)$\"]->.a;" +
                "node(around:6000,$toLat,$toLon)[~\"^(public_transport|railway|amenity)$\"~\"^(station|halt|stop_position|platform|ferry_terminal|bus_station)$\"]->.b;" +
                "rel(bn.a)[type=route][route~\"^(train|coach|ferry|bus)$\"]->.ra;rel(bn.b)[type=route][route~\"^(train|coach|ferry|bus)$\"]->.rb;" +
                "rel.ra.rb->.r;.r out body;node(r.r);out body;"
            val lines = linesOf(JSONObject(overpass(q)).getJSONArray("elements"))
            class Cand(val l: Line, val ia: Int, val ib: Int, val cost: Double)
            val cands = ArrayList<Cand>()
            for (l in lines) {
                val ia = l.stops.indices.minByOrNull { dist(fromLat, fromLon, l.stops[it].lat, l.stops[it].lon) } ?: continue
                val ib = l.stops.indices.filter { it > ia }.minByOrNull { dist(toLat, toLon, l.stops[it].lat, l.stops[it].lon) } ?: continue
                val wa = dist(fromLat, fromLon, l.stops[ia].lat, l.stops[ia].lon); val wb = dist(toLat, toLon, l.stops[ib].lat, l.stops[ib].lon)
                if (wa > 6000 || wb > 6000) continue
                // a city bus that happens to run far is not an intercity trip: its ride must cover most of the way
                val ride = dist(l.stops[ia].lat, l.stops[ia].lon, l.stops[ib].lat, l.stops[ib].lon)
                if (ride < dist(fromLat, fromLon, toLat, toLon) * 0.6) continue
                cands += Cand(l, ia, ib, wa + wb + (ib - ia) * 200.0)
            }
            cands.sortedBy { it.cost }.distinctBy { it.l.ref.ifBlank { it.l.name } }.take(3)
                .mapNotNullTo(out) { c -> runCatching { ride(c.l, c.ia, c.ib, fromLat, fromLon, toLat, toLon, heading) }.getOrNull() }
        }
        runCatching { otogar(fromLat, fromLon, toLat, toLon, heading)?.let { out += it } }
        offer(out, at)
    }

    /** The intercity bus: to the nearest bus station, the coach on the roads (about 1.25x a car), and on from the bus station at the end. */
    private suspend fun otogar(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?): Route? {
        fun near(lat: Double, lon: Double): Triple<Double, Double, String>? {
            val q = "[out:json][timeout:25];nwr(around:20000,$lat,$lon)[amenity=bus_station];out center tags;"
            val el = JSONObject(overpass(q)).getJSONArray("elements")
            return (0 until el.length()).map { el.getJSONObject(it) }.mapNotNull { o ->
                val la = o.optDouble("lat", o.optJSONObject("center")?.optDouble("lat") ?: Double.NaN)
                val lo = o.optDouble("lon", o.optJSONObject("center")?.optDouble("lon") ?: Double.NaN)
                if (la.isNaN() || lo.isNaN()) null else Triple(la, lo, o.optJSONObject("tags")?.optString("name").orEmpty())
            }.sortedWith(compareBy({ t -> if (t.third.contains("otogar", true) || t.third.contains("terminal", true)) 0 else 1 }, { t -> dist(lat, lon, t.first, t.second) })).firstOrNull()
        }
        val a = near(fromLat, fromLon) ?: return null
        val b = near(toLat, toLon) ?: return null
        if (dist(a.first, a.second, b.first, b.second) < 20_000) return null
        val aName = a.third.ifBlank { tr("Bus station", "Otogar") }; val bName = b.third.ifBlank { tr("Bus station", "Otogar") }
        // to and from the stations: on foot when close, else by car (taxi or the city's own lines)
        suspend fun reach(la: Double, lo: Double, lb: Double, ob: Double, h: Float?): Leg {
            val far = dist(la, lo, lb, ob) > 1500
            val r = valhalla(la, lo, lb, ob, if (far) "car" else "foot", h)
            return Leg(if (far) "car" else "walk", r?.coords ?: listOf(doubleArrayOf(lo, la), doubleArrayOf(ob, lb)), seconds = (r?.seconds ?: 0.0) * (if (far) 1.4 else 1.0))
        }
        val l1 = reach(fromLat, fromLon, a.first, a.second, heading)
        val coach = valhalla(a.first, a.second, b.first, b.second, "car", null) ?: return null
        val l3 = reach(b.first, b.second, toLat, toLon, null)
        val name = tr("Intercity bus", "Şehirlerarası otobüs")
        val legs = listOf(
            Leg(l1.mode, l1.coords, to = aName, seconds = l1.seconds),
            Leg("coach", coach.coords, name, aName, bName, coach.seconds * 1.25),
            Leg(l3.mode, l3.coords, from = bName, seconds = l3.seconds))
        val coords = ArrayList<DoubleArray>(); legs.forEach { coords += it.coords }
        val i1 = legs[0].coords.size; val i2 = i1 + legs[1].coords.size
        val steps = listOf(
            RouteStep(tr("Go to ", "Şuraya git: ") + aName, fromLat, fromLon, "depart", "", 0),
            RouteStep(tr("Take the intercity bus to ", "Şehirlerarası otobüse bin: ") + bName, a.first, a.second, "turn", "", i1.coerceAtMost(coords.size - 1)),
            RouteStep(tr("Get off at ", "İn: ") + bName, b.first, b.second, "turn", "", i2.coerceAtMost(coords.size - 1)),
            RouteStep(tr("You have arrived", "Vardınız"), toLat, toLon, "arrive", "", coords.size - 1))
        val meters = legs.sumOf { lg -> lg.coords.zipWithNext { p, q -> dist(p[1], p[0], q[1], q[0]) }.sum() }
        return Route(coords, meters, legs.sumOf { it.seconds } + 1800, steps, "transit", legs)
    }

    private suspend fun ride(l: Line, ia: Int, ib: Int, fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?): Route {
            val a = l.stops[ia]; val b = l.stops[ib]
            val w1 = valhalla(fromLat, fromLon, a.lat, a.lon, "foot", heading)
            val rail = l.kind in setOf("subway", "light_rail", "train", "monorail", "ferry", "funicular")
            // a train or a ferry does not follow the roads: its ride is the line between its stops
            val ride = if (rail) null else valhalla(a.lat, a.lon, b.lat, b.lon, "car", null)
            val w2 = valhalla(b.lat, b.lon, toLat, toLon, "foot", null)
            val rideC = ride?.coords ?: l.stops.subList(ia, ib + 1).map { doubleArrayOf(it.lon, it.lat) }
            val name = l.ref.ifBlank { l.name }
            val stopsN = ib - ia
            val rideM = ride?.meters ?: l.stops.subList(ia, ib + 1).zipWithNext { p, q -> dist(p.lat, p.lon, q.lat, q.lon) }.sum()
            // the bus is slower than a car: stops and traffic (about 1.6x the driving time, at least a minute a stop); a train about 40 km/h with its stops
            val rideS = if (rail) maxOf(rideM / 11.0, stopsN * 90.0) else maxOf((ride?.seconds ?: 0.0) * 1.6, stopsN * 60.0)
            val legs = listOf(
                Leg("walk", w1?.coords ?: listOf(doubleArrayOf(fromLon, fromLat), doubleArrayOf(a.lon, a.lat)), to = a.name, seconds = w1?.seconds ?: 0.0, walk = w1?.steps.orEmpty()),
                Leg(l.kind.ifBlank { "bus" }, rideC, name, a.name, b.name, rideS),
                Leg("walk", w2?.coords ?: listOf(doubleArrayOf(b.lon, b.lat), doubleArrayOf(toLon, toLat)), from = b.name, seconds = w2?.seconds ?: 0.0, walk = w2?.steps.orEmpty()))
            val coords = ArrayList<DoubleArray>(); legs.forEach { coords += it.coords }
            val steps = ArrayList<RouteStep>()
            steps += RouteStep(tr("Walk to the stop ", "Durağa yürü: ") + a.name.ifBlank { tr("the stop", "durak") }, fromLat, fromLon, "depart", "", 0)
            val i1 = legs[0].coords.size
            steps += RouteStep(tr("Take line $name to ", "$name hattına bin, in: ") + b.name.ifBlank { tr("the stop", "durak") } + tr(" ($stopsN stops)", " ($stopsN durak)"), a.lat, a.lon, "turn", "", i1.coerceAtMost(coords.size - 1))
            val i2 = i1 + legs[1].coords.size
            steps += RouteStep(tr("Get off and walk", "İn ve yürü"), b.lat, b.lon, "turn", "", i2.coerceAtMost(coords.size - 1))
            steps += RouteStep(tr("You have arrived", "Vardınız"), toLat, toLon, "arrive", "", coords.size - 1)
            val meters = (w1?.meters ?: 0.0) + rideM + (w2?.meters ?: 0.0)
            return Route(coords, meters, legs.sumOf { it.seconds } + 300, steps, "transit", legs)
    }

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
                    steps += RouteStep(say(type, mod, st.optString("name"), m.optInt("exit", 0)), loc.getDouble(1), loc.getDouble(0), type, mod, at).also { rs ->
                        rs.exit = if (type == "roundabout" || type == "rotary") m.optInt("exit", 0).takeIf { it > 0 }?.toString().orEmpty() else st.optString("exits").substringBefore(';')
                    }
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

    /**
     * The same while a route is followed: from [from] on only as far as the line runs near the place. Once a point close by is found and the line has
     * gone well away from it the rest is not looked at, so a long route costs no more than a short one, and a way that comes back past here later is not mistaken for now.
     */
    fun onWay(lat: Double, lon: Double, coords: List<DoubleArray>, from: Int): Int {
        var best = from.coerceIn(0, maxOf(0, coords.size - 1)); var bd = Double.MAX_VALUE; val k = cos(Math.toRadians(lat)) * 111320.0; val m = 110540.0
        for (i in best until coords.size) {
            val dx = (coords[i][0] - lon) * k; val dy = (coords[i][1] - lat) * m; val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = i } else if (bd < 6400.0 && d > 640_000.0) break
        }
        return best
    }

    /** How far a point is from the route line (metres, to the nearest segment, flat-earth within a segment). */
    fun offRoute(lat: Double, lon: Double, coords: List<DoubleArray>, from: Int = -1): Double {
        if (coords.size < 2) return 0.0
        val k = cos(Math.toRadians(lat)) * 111320.0; val m = 110540.0
        var best = Double.MAX_VALUE
        for (i in maxOf(0, from) until coords.size - 1) {
            val ax = (coords[i][0] - lon) * k; val ay = (coords[i][1] - lat) * m
            val bx = (coords[i + 1][0] - lon) * k; val by = (coords[i + 1][1] - lat) * m
            val dx = bx - ax; val dy = by - ay; val len = dx * dx + dy * dy
            val t = if (len == 0.0) 0.0 else (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0)
            val px = ax + t * dx; val py = ay + t * dy
            val d = px * px + py * py; if (d < best) best = d else if (from >= 0 && best < 900.0 && d > 640_000.0) break
        }
        best = sqrt(best)
        // nothing near from there on: the whole line is asked before anyone is called lost
        return if (from > 0 && best > 45) minOf(best, offRoute(lat, lon, coords)) else best
    }

    fun lineJson(coords: List<DoubleArray>): String {
        val a = JSONArray(); coords.forEach { a.put(JSONArray().put(it[0]).put(it[1])) }
        return JSONObject().put("type", "Feature").put("properties", JSONObject())
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", a)).toString()
    }

    /** Several lines in one feature (the bus rides or the walks of a transit trip). */
    fun multiLineJson(parts: List<List<DoubleArray>>): String {
        val a = JSONArray(); parts.forEach { p -> val l = JSONArray(); p.forEach { l.put(JSONArray().put(it[0]).put(it[1])) }; a.put(l) }
        return JSONObject().put("type", "Feature").put("properties", JSONObject())
            .put("geometry", JSONObject().put("type", "MultiLineString").put("coordinates", a)).toString()
    }

    fun pointJson(lat: Double, lon: Double, props: JSONObject = JSONObject()): JSONObject =
        JSONObject().put("type", "Feature").put("properties", props)
            .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(lon).put(lat)))

    /** How far one step of a route goes: along the route line to the next step, or straight there when the steps carry no place on the line. */
    fun stepMeters(r: Route, i: Int): Double {
        val a = r.steps.getOrNull(i) ?: return 0.0; val b = r.steps.getOrNull(i + 1) ?: return 0.0
        if (b.idx > a.idx && b.idx < r.coords.size) {
            var d = 0.0
            for (k in a.idx until b.idx) d += meters(r.coords[k][1], r.coords[k][0], r.coords[k + 1][1], r.coords[k + 1][0])
            return d
        }
        return meters(a.lat, a.lon, b.lat, b.lon)
    }

    /** Which way a step turns, as the angle of a left-pointing arrow: 0 left, 90 ahead, 180 right, 270 back. */
    fun turnAngle(st: RouteStep): Float {
        val k = (st.modifier + " " + st.type + " " + st.text).lowercase(java.util.Locale("tr", "TR"))
        return when {
            k.contains("uturn") || k.contains("u-turn") || k.contains("geri dön") -> 270f
            (k.contains("slight") || k.contains("hafif")) && (k.contains("left") || k.contains("sol")) -> 45f
            (k.contains("slight") || k.contains("hafif")) && (k.contains("right") || k.contains("sağ")) -> 135f
            k.contains("left") || k.contains("sola") || k.contains("solda") -> 0f
            k.contains("right") || k.contains("sağa") || k.contains("sağda") -> 180f
            else -> 90f
        }
    }

    fun distText(m: Double): String = if (m >= 1000) "%.1f km".format(m / 1000) else "${(m / 10).roundToInt() * 10} m"
    fun timeText(s: Double): String { val min = (s / 60).roundToInt(); return if (min >= 60) tr("${min / 60} h ${min % 60} min", "${min / 60} sa ${min % 60} dk") else tr("$min min", "$min dk") }
}

/** The roads a car route keeps off; set from the route card, read by every routing service. */
object RouteAvoid {
    @Volatile var tolls = false
    @Volatile var ferries = false
    @Volatile var highways = false
    @Volatile var wheelchair = false
    @Volatile var bikeLanes = false
    fun load(c: android.content.Context) { val sp = c.getSharedPreferences("maps", android.content.Context.MODE_PRIVATE); tolls = sp.getBoolean("avoid_tolls", false); ferries = sp.getBoolean("avoid_ferries", false); highways = sp.getBoolean("avoid_highways", false)
        wheelchair = sp.getBoolean("wheelchair", false); bikeLanes = sp.getBoolean("bike_lanes", false) }
}
