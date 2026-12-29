package com.umutk.pulse.extras.maps

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.maps.Style
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.PriorityQueue
import java.util.TimeZone

/**
 * Istanbul's rail and metrobüs network on the map, and trips across it: metro (M1…M14), tram (T1…T5), funiculars, Marmaray and the
 * metrobüs, each line in its own colour with its stations; a tap on a line lists its stops, a tap on a station shows the lines there.
 *
 * The lines and their stations come from OpenStreetMap (one Overpass query, kept on the phone for a month). Marmaray's 43 stations and its
 * first and last trains are also built in, from the free Marmaroty app (github.com/egdmte/marmaroty, AGPL-3.0), so Marmaray shows even
 * before anything is downloaded.
 *
 * Trips: Transitous (transitous.org, free, keyless, real timetables) first; where it has no answer, Pulse plans on its own network:
 * walk to a stop, ride, change (rail, metrobüs and the buses that stop near both ends), get off, walk, with every change spelled out.
 */
object IstRail {
    private const val UA = "Pulse-Maps/1.0 (Android)"
    private const val DAY = 24 * 3600_000L
    private val TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")
    @Volatile private var dir: File? = null
    @Volatile private var app: Context? = null
    fun init(c: Context) { app = c.applicationContext; if (dir == null) dir = File(c.applicationContext.filesDir, "rail").apply { mkdirs() } }

    /**
     * İstanbul's metros, trams, funiculars and the metrobüs as they came with the app (map3d/lines.txt): there from the first moment and whenever OpenStreetMap does not answer.
     * Before, a line was only as good as that answer, and the metrobüs was missing from the map and from every trip on a day its servers were busy.
     */
    @Volatile private var baseMem: List<RLine>? = null
    internal val base: List<RLine> get() = baseMem ?: app?.let { c -> built(c).also { baseMem = it } }.orEmpty()
    private fun built(c: Context): List<RLine> = runCatching {
        class Got(val kind: String, val ref: String, val name: String, val color: String, val dirs: List<Tekulas.TDir>)
        val got = ArrayList<Got>()
        c.assets.open("map3d/lines.txt").bufferedReader().useLines { all -> for (l in all) { val f = l.split('\t'); if (f.size < 7) continue
            val kind = when (f[0]) { "metro" -> "subway"; "tram", "nostalgic" -> "tram"; "funicular" -> "funicular"; "metrobus" -> "metrobus"; else -> continue }; if (f[1].isBlank()) continue
            fun dir(i: Int): Tekulas.TDir? { val o = SLines.open(f[i + 1]); if (o.size < 4 || !inArea(o[0], o[1])) return null
                val p = List(o.size / 2) { doubleArrayOf(o[it * 2 + 1], o[it * 2]) }; val cum = DoubleArray(p.size); for (k in 1 until p.size) cum[k] = cum[k - 1] + Tekulas.m(p[k - 1][1], p[k - 1][0], p[k][1], p[k][0])
                val named = f[i].split(';').map { it.substringBefore(',').toDouble() to it.substringAfter(',') }; val scale = cum.last() / named.last().first.coerceAtLeast(1.0)
                val st = named.map { (m, n) -> val at = m * scale; val k = (1 until cum.size).firstOrNull { cum[it] >= at } ?: cum.lastIndex; val t = ((at - cum[k - 1]) / (cum[k] - cum[k - 1]).coerceAtLeast(1e-6)).coerceIn(0.0, 1.0)
                    Tekulas.TStop(n, p[k - 1][1] + (p[k][1] - p[k - 1][1]) * t, p[k - 1][0] + (p[k][0] - p[k - 1][0]) * t) }
                // the stops are points of the track themselves: a ride begins and ends at its stop
                val full = (p.indices.map { cum[it] to p[it] } + named.indices.map { named[it].first * scale to doubleArrayOf(st[it].lon, st[it].lat) }).sortedBy { it.first }.map { it.second }
                return Tekulas.TDir(st.first().name + " → " + st.last().name, st, full) }
            val go = dir(4) ?: continue; val back = (if (f.size >= 10) dir(7) else null) ?: Tekulas.TDir(go.stops.last().name + " → " + go.stops.first().name, go.stops.reversed(), go.path.reversed())
            got += Got(kind, f[1], f[2], "#" + f[3], listOf(go, back)) } }
        got.groupBy { it.kind + "|" + it.ref }.map { (k, g) -> RLine(if (g[0].kind == "metrobus") "metrobus|main" else k, if (g[0].kind == "metrobus") "34" else g[0].ref, g[0].name, g[0].kind, g[0].color, g.flatMap { it.dirs }) }
    }.getOrDefault(emptyList())
    private val behind by lazy { kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO) }
    /** What is known of the network within a moment: a slow server goes on answering behind it and never holds a trip back. */
    private suspend fun soonest(): List<RLine> { mem?.let { if (full) return it }; val j = behind.async { runCatching { load() }.getOrNull() }
        return kotlinx.coroutines.withTimeoutOrNull(2_000) { j.await() } ?: mem ?: withContext(Dispatchers.IO) { base + builtInMarmaray() } }
    /** Puts the built-in lines in place at once; true when nothing was there before. */
    internal suspend fun first(): Boolean = withContext(Dispatchers.IO) { if (mem != null) return@withContext false; val l = (base + builtInMarmaray()).sortedBy { order(it.kind) }; val st = buildStations(l); if (mem != null) return@withContext false; mem = l; stationsMem = st; true }

    /** Istanbul, both sides, with Gebze (Marmaray's end). */
    fun inArea(lat: Double, lon: Double) = lat in 40.70..41.45 && lon in 28.30..29.60

    /** A line: its short code ("M2", "T1", "Marmaray", "34AS"), its name, its kind and colour, and its directions (stops in order with the track). */
    class RLine(val id: String, val ref: String, val name: String, val kind: String, val color: String, val dirs: List<Tekulas.TDir>, val operator: String = "") {
        val label: String get() = ref.ifBlank { if (kind == "ferry") dirs.first().stops.let { it.first().name + "–" + it.last().name } else name.take(12) }
    }
    /** A station: every line that stops there (stops of different lines within a short walk with one name are one station). */
    class Station(val name: String, val lat: Double, val lon: Double, val lines: List<RLine>)

    // ---------------------------------------------------------------- built-in Marmaray (Marmaroty, AGPL-3.0)

    private val MARMARAY = listOf(
        "Halkalı" to doubleArrayOf(41.018265, 28.766780), "Mustafa Kemal" to doubleArrayOf(41.006111, 28.773806), "Küçükçekmece" to doubleArrayOf(40.988683, 28.772968),
        "Florya" to doubleArrayOf(40.972751, 28.787516), "Florya Akvaryum" to doubleArrayOf(40.967762, 28.796904), "Yeşilköy" to doubleArrayOf(40.962639, 28.824950),
        "Yeşilyurt" to doubleArrayOf(40.965495, 28.837359), "Ataköy" to doubleArrayOf(40.980216, 28.856108), "Bakırköy" to doubleArrayOf(40.980337, 28.872709),
        "Yenimahalle" to doubleArrayOf(40.981710, 28.880979), "Zeytinburnu" to doubleArrayOf(40.985853, 28.905516), "Kazlıçeşme" to doubleArrayOf(40.992647, 28.916972),
        "Yenikapı" to doubleArrayOf(41.005164, 28.950632), "Sirkeci" to doubleArrayOf(41.014835, 28.977240), "Üsküdar" to doubleArrayOf(41.025755, 29.015106),
        "Ayrılık Çeşmesi" to doubleArrayOf(41.000320, 29.030469), "Söğütlüçeşme" to doubleArrayOf(40.990837, 29.037679), "Feneryolu" to doubleArrayOf(40.978754, 29.048884),
        "Göztepe" to doubleArrayOf(40.979156, 29.062649), "Erenköy" to doubleArrayOf(40.971663, 29.076403), "Suadiye" to doubleArrayOf(40.960491, 29.088300),
        "Bostancı" to doubleArrayOf(40.954058, 29.094781), "Küçükyalı" to doubleArrayOf(40.946206, 29.107002), "İdealtepe" to doubleArrayOf(40.937847, 29.114191),
        "Süreyya Plajı" to doubleArrayOf(40.926836, 29.124189), "Maltepe" to doubleArrayOf(40.920748, 29.133641), "Cevizli" to doubleArrayOf(40.910540, 29.155635),
        "Atalar" to doubleArrayOf(40.898740, 29.169292), "Başak" to doubleArrayOf(40.890352, 29.177471), "Kartal" to doubleArrayOf(40.888632, 29.191054),
        "Yunus" to doubleArrayOf(40.884707, 29.210505), "Pendik" to doubleArrayOf(40.880234, 29.231618), "Kaynarca" to doubleArrayOf(40.871414, 29.256163),
        "Tersane" to doubleArrayOf(40.861096, 29.273336), "Güzelyalı" to doubleArrayOf(40.856940, 29.283470), "Aydıntepe" to doubleArrayOf(40.852477, 29.293211),
        "İçmeler" to doubleArrayOf(40.845823, 29.300118), "Tuzla" to doubleArrayOf(40.830057, 29.322325), "Çayırova" to doubleArrayOf(40.810946, 29.347258),
        "Fatih" to doubleArrayOf(40.807842, 29.364046), "Osmangazi" to doubleArrayOf(40.799346, 29.379850), "Darıca" to doubleArrayOf(40.791597, 29.391888),
        "Gebze" to doubleArrayOf(40.783937, 29.410729),
    )
    const val MARMARAY_COLOR = "#2B6CB0"

    /** Marmaray's stations from Halkalı to Gebze. */
    internal val marmarayStops by lazy { MARMARAY.map { Tekulas.TStop(it.first, it.second[0], it.second[1]) } }
    private fun builtInMarmaray(): RLine {
        val st = marmarayStops
        val go = Tekulas.TDir("Halkalı → Gebze", st, st.map { doubleArrayOf(it.lon, it.lat) })
        val back = st.reversed().let { r -> Tekulas.TDir("Gebze → Halkalı", r, r.map { doubleArrayOf(it.lon, it.lat) }) }
        return RLine("marmaray", "Marmaray", "Marmaray Halkalı - Gebze", "marmaray", MARMARAY_COLOR, listOf(go, back))
    }

    /** Marmaray runs from about 06:00 until after midnight (Marmaroty's first and last trains): a station's last train, minutes after midnight. */
    private fun marmarayRuns(minuteOfDay: Int): Boolean = minuteOfDay >= 6 * 60 - 5 || minuteOfDay <= 45

    // ---------------------------------------------------------------- the network (OpenStreetMap, kept for a month)

    /** Official colours where OpenStreetMap gives none. */
    private val REF_COLOR = mapOf(
        "M1" to "#E32726", "M1A" to "#E32726", "M1B" to "#E32726", "M2" to "#009944", "M3" to "#00A0E2", "M4" to "#E4007F", "M5" to "#6F2C91",
        "M6" to "#C4A11E", "M7" to "#F29AC1", "M8" to "#1F78B4", "M9" to "#F9C400", "M10" to "#3FB8AF", "M11" to "#A2559D", "M12" to "#3E8E41",
        "M14" to "#8DC63F", "T1" to "#0072BC", "T3" to "#8B5E3C", "T4" to "#F58220", "T5" to "#8E44AD", "F1" to "#6B7280", "F2" to "#6B7280",
        "F4" to "#6B7280", "B1" to MARMARAY_COLOR,
    )

    private fun kindOf(route: String, ref: String, name: String): String = when {
        name.contains("Marmaray", true) || ref.equals("B1", true) -> "marmaray"
        route == "bus" -> "metrobus"
        route == "subway" || route == "monorail" -> "subway"
        route == "light_rail" -> if (ref.uppercase(Locale.US).startsWith("T")) "tram" else "subway"
        else -> route
    }

    private fun colorOf(tag: String, ref: String, kind: String): String {
        val t = tag.trim()
        if (Regex("^#?[0-9A-Fa-f]{6}$").matches(t)) return (if (t.startsWith("#")) t else "#$t").uppercase(Locale.US)
        REF_COLOR[ref.uppercase(Locale.US)]?.let { return it }
        return when (kind) {
            "marmaray" -> MARMARAY_COLOR; "metrobus" -> "#9B1C31"; "tram" -> "#8E44AD"; "funicular" -> "#6B7280"; "train" -> "#0F766E"; else -> "#D7263D"
        }
    }

    private fun overpass(q: String): String = Overpass.query(q, 180000)

    private const val BOX = "(40.70,28.30,41.45,29.60)"
    /** The running lines: metro, tram, funiculars, Marmaray and the metrobüs, with their stops' names. */
    private const val QUERY = "[out:json][timeout:170];(" +
        "rel[type=route][route~\"^(subway|light_rail|tram|monorail|funicular)$\"]$BOX;" +
        "rel[type=route][route=train][name~\"Marmaray\",i]$BOX;" +
        "rel[type=route][route=bus][network~\"^metrob\",i]$BOX;" +
        ")->.r;.r out geom;node(r.r);out body;"
    /** Lines still being built (their route relations and the tracks under construction): a query of its own, so a slow answer here never costs the running lines. */
    private const val SOON_QUERY = "[out:json][timeout:120];" +
        "rel[\"construction:route\"~\"^(subway|light_rail|tram|monorail)$\"]$BOX->.cr;" +
        "way[railway=construction][construction~\"^(subway|light_rail|tram|monorail)$\"]$BOX->.w;" +
        ".cr out geom;.w out tags geom;"

    /** A line still being built ("opening soon"): its code and name and its track, in pieces; drawn dashed, not planned on. */
    class Soon(val ref: String, val name: String, val color: String, val parts: List<List<DoubleArray>>)

    private val SOON_STATES = setOf("construction", "proposed", "planned", "under_construction")

    /** Whether a relation's tags say it is not running yet: still being built, or its opening date is ahead. */
    private fun notOpen(t: JSONObject): Boolean {
        if (t.has("construction:route") || t.optString("state") in SOON_STATES || t.optString("status") in SOON_STATES) return true
        if (Regex("inşaat|yapım aşama|under construction", RegexOption.IGNORE_CASE).containsMatchIn(t.optString("name"))) return true
        val od = t.optString("opening_date").take(10)
        if (od.length >= 4) {
            val now = Calendar.getInstance(TZ); val today = "%04d-%02d-%02d".format(Locale.US, now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
            if (od > today.take(od.length)) return true
        }
        return false
    }

    /** "M12 Göztepe - Ümraniye Metro Hattı" → "M12". */
    private fun refFrom(t: JSONObject): String =
        t.optString("ref").ifBlank { Regex("\\b([MTF]\\d{1,2}[A-Z]?)\\b").find(t.optString("name"))?.groupValues?.get(1).orEmpty() }.trim().uppercase(Locale.US)

    /** OpenStreetMap's answer, reduced to what is drawn and planned on: one small file. */
    private fun fetchNetwork(query: String = QUERY, soonQuery: String? = SOON_QUERY): String? {
        val el = JSONObject(overpass(query)).getJSONArray("elements")
        if (soonQuery != null) runCatching { JSONObject(overpass(soonQuery)).getJSONArray("elements") }.getOrNull()?.let { extra -> for (i in 0 until extra.length()) el.put(extra.get(i)) }
        val names = HashMap<Long, String>()
        for (i in 0 until el.length()) el.getJSONObject(i).let { if (it.optString("type") == "node") it.optJSONObject("tags")?.optString("name")?.takeIf { n -> n.isNotBlank() }?.let { n -> names[it.getLong("id")] = n } }
        val out = JSONArray()
        for (i in 0 until el.length()) runCatching {
            val e = el.getJSONObject(i); if (e.optString("type") != "relation") return@runCatching
            val t = e.optJSONObject("tags") ?: JSONObject()
            val ms = e.optJSONArray("members") ?: return@runCatching
            val ways = ArrayList<List<DoubleArray>>(); val stops = JSONArray()
            var lastLat = Double.NaN; var lastLon = Double.NaN
            for (k in 0 until ms.length()) {
                val m = ms.getJSONObject(k); val role = m.optString("role")
                if (m.optString("type") == "way" && (role.isEmpty() || role == "forward" || role == "backward")) {
                    val g = m.optJSONArray("geometry") ?: continue
                    ways += (0 until g.length()).mapNotNull { j -> g.optJSONObject(j)?.let { p -> doubleArrayOf(p.optDouble("lon"), p.optDouble("lat")) } }.filter { !it[0].isNaN() }
                } else if (m.optString("type") == "node" && (role.startsWith("stop") || role.startsWith("platform"))) {
                    val lat = m.optDouble("lat"); val lon = m.optDouble("lon"); if (lat.isNaN()) continue
                    val name = names[m.optLong("ref")].orEmpty()
                    // a stop and its platform are one stop
                    if (!lastLat.isNaN() && Tekulas.m(lastLat, lastLon, lat, lon) < 60) continue
                    lastLat = lat; lastLon = lon
                    stops.put(JSONObject().put("n", name).put("a", lat).put("o", lon))
                }
            }
            if (notOpen(t)) {
                // not running yet: only its track, as it is, drawn dashed
                val parts = JSONArray()
                ways.filter { it.size >= 2 }.forEach { w -> parts.put(JSONArray().apply { w.forEach { put(JSONArray().put(round5(it[0])).put(round5(it[1]))) } }) }
                if (parts.length() > 0) out.put(JSONObject().put("soon", true).put("ref", refFrom(t)).put("name", t.optString("name"))
                    .put("route", t.optString("route").ifBlank { t.optString("construction:route") }).put("colour", t.optString("colour")).put("parts", parts))
                return@runCatching
            }
            if (stops.length() < 2) return@runCatching
            val path = chain(ways)
            val pa = JSONArray(); path.forEach { pa.put(JSONArray().put(round5(it[0])).put(round5(it[1]))) }
            out.put(JSONObject().put("ref", t.optString("ref")).put("name", t.optString("name")).put("route", t.optString("route"))
                .put("colour", t.optString("colour")).put("stops", stops).put("path", pa))
        }
        // the tracks under construction, one entry per line (by its code, else its name)
        val built = HashMap<String, Pair<JSONObject, JSONArray>>()
        for (i in 0 until el.length()) runCatching {
            val e = el.getJSONObject(i); if (e.optString("type") != "way") return@runCatching
            val t = e.optJSONObject("tags") ?: return@runCatching
            val g = e.optJSONArray("geometry") ?: return@runCatching
            if (g.length() < 2) return@runCatching
            val key = refFrom(t).ifBlank { t.optString("name").ifBlank { "?" } }
            val slot = built.getOrPut(key) { JSONObject().put("soon", true).put("ref", refFrom(t)).put("name", t.optString("name"))
                .put("route", t.optString("construction")).put("colour", t.optString("colour")) to JSONArray() }
            slot.second.put(JSONArray().apply { for (j in 0 until g.length()) g.optJSONObject(j)?.takeIf { p -> !p.optDouble("lat").isNaN() }?.let { p -> put(JSONArray().put(round5(p.optDouble("lon"))).put(round5(p.optDouble("lat")))) } })
        }
        built.values.forEach { (o, parts) -> out.put(o.put("parts", parts)) }
        // "[]" is an answer too (a place with no rail lines); in İstanbul an empty one is not believed (see usable)
        return out.toString()
    }
    private fun round5(d: Double) = Math.round(d * 1e5) / 1e5

    /** The ways of a route relation joined into one line, each turned to carry on from the last. */
    private fun chain(ways: List<List<DoubleArray>>): List<DoubleArray> {
        val ws = ways.filter { it.size >= 2 }; if (ws.isEmpty()) return emptyList()
        val out = ArrayList<DoubleArray>()
        fun d(a: DoubleArray, b: DoubleArray) = Tekulas.m(a[1], a[0], b[1], b[0])
        var first = ws[0]
        if (ws.size > 1) { val nx = ws[1]; if (minOf(d(first.first(), nx.first()), d(first.first(), nx.last())) < minOf(d(first.last(), nx.first()), d(first.last(), nx.last()))) first = first.reversed() }
        out += first
        for (k in 1 until ws.size) {
            val w = ws[k]; val end = out.last()
            out += if (d(end, w.first()) <= d(end, w.last())) w else w.reversed()
        }
        return out
    }

    @Volatile private var mem: List<RLine>? = null
    /** Whether the whole network came (not only the built-in Marmaray); until it has, a later load asks again. */
    @Volatile private var full = false
    @Volatile private var triedAt = 0L
    @Volatile private var soonMem: List<Soon> = emptyList()

    /** The lines being built. */
    fun soon(): List<Soon> = soonMem

    /**
     * A route's track cut to its first and last stop, and checked: a track with a jump of more than 1.5 km between two points (OpenStreetMap's
     * pieces joined in the wrong order) is not drawn; the stops, in order, are used instead.
     */
    private fun trimmed(path: List<DoubleArray>, stops: List<Tekulas.TStop>): List<DoubleArray> {
        if (path.size < 2 || stops.size < 2) return path
        for (i in 1 until path.size) if (Tekulas.m(path[i - 1][1], path[i - 1][0], path[i][1], path[i][0]) > 1500) return stops.map { doubleArrayOf(it.lon, it.lat) }
        fun at(s: Tekulas.TStop) = path.indices.minBy { Tekulas.m(s.lat, s.lon, path[it][1], path[it][0]) }
        val a = at(stops.first()); val b = at(stops.last())
        val cut = if (a <= b) path.subList(a, b + 1) else path.subList(b, a + 1).reversed()
        // the track must pass near every stop, else it is the wrong track
        val far = stops.count { s -> cut.minOf { Tekulas.m(s.lat, s.lon, it[1], it[0]) } > 400 }
        return if (cut.size < 2 || far > stops.size / 5) stops.map { doubleArrayOf(it.lon, it.lat) } else cut
    }
    @Volatile private var stationsMem: List<Station> = emptyList()

    /** The network: kept a month on the phone; with no network the kept copy (or Marmaray alone) is used. */
    suspend fun load(): List<RLine> = withContext(Dispatchers.IO) {
        first()
        mem?.let { m -> if (full || System.currentTimeMillis() - triedAt < 90_000) return@withContext m }
        triedAt = System.currentTimeMillis()
        // the metrobüs is asked by its network: by name, any bus that ends at a metrobüs stop (36AS) came as the metrobüs itself; so a new file, "network3".
        // a fortnight on the phone (new lines open often); it holds the lines being built too. A kept copy is never thrown away:
        // when OpenStreetMap does not answer, the last good copy (or the older "network2" file) is used, however old.
        val f = dir?.let { File(it, "network3.json") }
        val old = dir?.let { File(it, "network2.json") }
        fun usable(t: String?) = t != null && t.length > 2000
        var raw = f?.takeIf { it.exists() && System.currentTimeMillis() - it.lastModified() < 14 * DAY }?.let { Kept.read(it) }?.takeIf { usable(it) }
        if (raw == null) {
            raw = runCatching { fetchNetwork() }.getOrNull()?.takeIf { usable(it) }
            raw?.let { r -> f?.let { Kept.write(it, r) } }
            if (raw == null) raw = listOfNotNull(f, old).firstNotNullOfOrNull { k -> k.takeIf { it.exists() }?.let { Kept.read(it) }?.takeIf { usable(it) } }
        }
        val lines = ArrayList<RLine>()
        val soon = ArrayList<Soon>()
        if (raw != null) runCatching { lines += linesFrom(raw, soon) }
        // the metrobüs is one road with many services (34, 34AS, 34BZ, 34C, 34Z...): only its whole line is kept, from its real ends,
        // Beylikdüzü Sondurak and Söğütlüçeşme (the service between those two, either way), not whichever service came first
        val mb = lines.filter { it.kind == "metrobus" }
        if (mb.isNotEmpty()) {
            val all = mb.flatMap { it.dirs }
            fun westEnd(s: Tekulas.TStop) = norm(s.name).let { n -> n.contains("beylikd") && (n.contains("sondurak") || n.contains("tüyap") || n.contains("tuyap")) }
            fun eastEnd(s: Tekulas.TStop) = norm(s.name).contains("söğütlüçeşme")
            fun whole(d: Tekulas.TDir) = (westEnd(d.stops.first()) && eastEnd(d.stops.last())) || (eastEnd(d.stops.first()) && westEnd(d.stops.last()))
            val best = all.filter { whole(it) }.ifEmpty { all.filter { d -> d.stops.any { westEnd(it) } && d.stops.any { eastEnd(it) } } }.ifEmpty { all }
            val go = best.filter { westEnd(it.stops.first()) || (!eastEnd(it.stops.first()) && it.stops.first().lon < it.stops.last().lon) }.maxByOrNull { it.stops.size }
                ?: best.maxBy { it.stops.size }.let { d -> Tekulas.TDir(d.stops.last().name + " → " + d.stops.first().name, d.stops.reversed(), d.path.reversed()) }
            val back = best.filter { it !== go && it.stops.first().lon > it.stops.last().lon }.maxByOrNull { it.stops.size }
                ?: Tekulas.TDir(go.stops.last().name + " → " + go.stops.first().name, go.stops.reversed(), go.path.reversed())
            val main = mb.firstOrNull { l -> l.dirs.any { it === go } } ?: mb.first()
            lines.removeAll { it.kind == "metrobus" }
            lines += RLine("metrobus|main", main.ref.ifBlank { "34" }, go.stops.first().name + " – " + go.stops.last().name, "metrobus", main.color, listOf(go, back))
        }
        val whole = lines.any { it.kind == "subway" }
        // what the answer left out is taken from the lines that came with the app; the metrobüs too when it came cut short
        for (b in base) if (b.kind == "metrobus") { val m = lines.firstOrNull { it.kind == "metrobus" }; if (m == null || m.dirs.minOf { it.stops.size } < b.dirs[0].stops.size - 4) { lines.removeAll { it.kind == "metrobus" }; lines += b } }
            else if (lines.none { it.ref.equals(b.ref, true) }) lines += b
        // a line being built whose code already runs (an extension) keeps only its new track; one that runs already in full is left out
        val running = lines.filter { it.ref.isNotBlank() }.associateBy { it.ref.uppercase(Locale.US) }
        soonMem = soon.mapNotNull { s ->
            val run = running[s.ref.uppercase(Locale.US)] ?: return@mapNotNull s
            val track = run.dirs.flatMap { d -> d.path.filterIndexed { i, _ -> i % 3 == 0 } }
            val fresh = s.parts.filter { part -> part[part.size / 2].let { mid -> track.none { Tekulas.m(mid[1], mid[0], it[1], it[0]) < 80 } } }
            if (fresh.isEmpty()) null else Soon(s.ref, s.name, s.color, fresh)
        }.groupBy { it.ref.ifBlank { it.name } }.map { (_, g) -> Soon(g.first().ref, g.first().name, g.first().color, g.flatMap { it.parts }) }
        // Marmaray is always there: OpenStreetMap's when it came, otherwise the built-in one
        if (lines.none { it.kind == "marmaray" }) lines += builtInMarmaray()
        val sorted = lines.sortedWith(compareBy({ order(it.kind) }, { it.ref.filter { c -> c.isDigit() }.toIntOrNull() ?: 99 }, { it.ref }))
        mem = sorted; stationsMem = buildStations(sorted)
        // the ferries come on their own: a slow answer about them never holds the metro back
        val withSea = sorted + runCatching { Ferries.load(dir) }.getOrDefault(emptyList())
        mem = withSea; stationsMem = buildStations(withSea)
        full = whole && withSea.size > sorted.size
        withSea
    }

    /** The kept (or fetched) network as lines; the ones still being built go to [soon]. */
    private fun linesFrom(raw: String, soon: MutableList<Soon>, abroad: Boolean = false): List<RLine> {
        val a = JSONArray(raw)
        class Rel(val ref: String, val name: String, val kind: String, val color: String, val dir: Tekulas.TDir)
        // İstanbul's own colours and names mean nothing elsewhere: a "B1" abroad is not Marmaray
        fun kind(route: String, ref: String, name: String) = kindOf(route, ref, name).let { if (abroad && it == "marmaray") "train" else it }
        fun colour(tag: String, ref: String, kind: String) = colorOf(tag, if (abroad) "" else ref, kind)
        val rels = (0 until a.length()).mapNotNull { i -> runCatching {
            val o = a.getJSONObject(i)
            if (o.optBoolean("soon")) {
                val ps = o.optJSONArray("parts") ?: return@mapNotNull null
                val parts = (0 until ps.length()).map { k -> ps.getJSONArray(k).let { q -> (0 until q.length()).map { j -> q.getJSONArray(j).let { p -> doubleArrayOf(p.getDouble(0), p.getDouble(1)) } } } }
                val ref = o.optString("ref").trim()
                soon += Soon(ref, cleanName(o.optString("name").trim(), ref), colour(o.optString("colour"), ref, kind(o.optString("route"), ref, o.optString("name"))), parts)
                return@mapNotNull null
            }
            val ref = o.optString("ref").trim(); val name = o.optString("name").trim()
            val kind = kind(o.optString("route"), ref, name)
            val sa = o.getJSONArray("stops"); val pa = o.optJSONArray("path") ?: JSONArray()
            val stops = (0 until sa.length()).map { k -> sa.getJSONObject(k).let { s -> Tekulas.TStop(s.optString("n"), s.getDouble("a"), s.getDouble("o")) } }
            val path = trimmed((0 until pa.length()).map { k -> pa.getJSONArray(k).let { p -> doubleArrayOf(p.getDouble(0), p.getDouble(1)) } }, stops)
            if (stops.size < 2) null else Rel(if (kind == "marmaray") "Marmaray" else ref, name, kind, colour(o.optString("colour"), ref, kind),
                Tekulas.TDir(stops.first().name + " → " + stops.last().name, stops, if (path.size > 1) path else stops.map { doubleArrayOf(it.lon, it.lat) }))
        }.getOrNull() }
        return rels.groupBy { it.kind + "|" + it.ref.ifBlank { it.name } }.map { (k, g) ->
            val r0 = g.first()
            RLine(k, r0.ref, cleanName(r0.name, r0.ref), r0.kind, r0.color, g.map { it.dir })
        }
    }

    // ---------------------------------------------------------------- the rest of the world

    /** Lines of the places looked at outside İstanbul, a cell of 0.4° each; nothing ships in the app, they are fetched and kept. */
    private val world = LinkedHashMap<String, Pair<List<RLine>, List<Station>>>()
    private val asking = HashSet<String>()
    @Volatile private var shownStations: List<Station> = emptyList()

    private fun worldLines() = synchronized(world) { world.values.flatMap { it.first } }

    /** The rail lines round a point anywhere; true when new ones came and the map should draw again. */
    suspend fun loadWorld(lat: Double, lon: Double): Boolean = withContext(Dispatchers.IO) {
        val y = Math.floor(lat / .4).toInt(); val x = Math.floor(lon / .4).toInt()
        val key = "world_${y}_$x"
        synchronized(world) { if (key in world || !asking.add(key)) return@withContext false }
        try {
            val f = dir?.let { File(it, "$key.json") }
            val box = "(%.2f,%.2f,%.2f,%.2f)".format(Locale.US, y * .4 - .1, x * .4 - .1, y * .4 + .5, x * .4 + .5)
            var raw = f?.takeIf { it.exists() && System.currentTimeMillis() - it.lastModified() < 30 * DAY }?.let { Kept.read(it) }
            if (raw == null) {
                // metro, light rail, tram, monorail, funicular, and the city trains (Japan's and Europe's are mapped as trains)
                val q = "[out:json][timeout:170];(rel[type=route][route~\"^(subway|light_rail|tram|monorail|funicular)$\"]$box;" +
                    "rel[type=route][route=train][service~\"^(commuter|regional)$\"]$box;" +
                    "rel[type=route][route=train][network~\"JR|S-Bahn|RER|Overground|Elizabeth|Metro\"]$box;);->.r;.r out geom;node(r.r);out body;"
                raw = runCatching { fetchNetwork(q, null) }.getOrNull()
                val fresh = raw
                if (fresh != null) { f?.let { Kept.write(it, fresh) } } else { raw = f?.takeIf { it.exists() }?.let { Kept.read(it) } }
            }
            val got = raw ?: return@withContext false
            val lines = linesFrom(got, ArrayList(), abroad = true).map { RLine("$key|${it.id}", it.ref, it.name, it.kind, it.color, it.dirs, it.operator) }
            val stations = buildStations(lines)
            synchronized(world) {
                world[key] = lines to stations
                // the last few places are enough to hold
                while (world.size > 4) world.remove(world.keys.first())
            }
            lines.isNotEmpty()
        } finally { synchronized(world) { asking.remove(key) } }
    }

    /** Whether the network is on the phone already (then the map shows at once, without a download). */
    fun ready() = mem != null

    /** Whether the whole network is on the phone (metro lines too), not only the built-in Marmaray. */
    fun full() = full

    private fun order(kind: String) = when (kind) { "subway" -> 0; "marmaray" -> 1; "tram" -> 2; "funicular" -> 3; "metrobus" -> 4; else -> 5 }

    /** "M2: Yenikapı - Hacıosman" says its line twice: the name without the code. */
    private fun cleanName(name: String, ref: String): String {
        var n = name
        if (ref.isNotBlank()) n = n.replace(Regex("^(Metro|Tramvay|Metrobüs|Füniküler)?\\s*" + Regex.escape(ref) + "\\s*[:\\-–]?\\s*", RegexOption.IGNORE_CASE), "")
        return n.ifBlank { name }.trim()
    }

    private fun norm(s: String) = s.lowercase(Locale("tr", "TR")).replace(Regex("\\b(istasyonu|durağı|metro|tramvay|metrobüs|marmaray)\\b"), "").replace(Regex("[^\\p{L}\\p{N}]"), "")

    private fun buildStations(lines: List<RLine>): List<Station> {
        class Acc(val name: String, var lat: Double, var lon: Double, var n: Int, val lines: LinkedHashSet<RLine>)
        val acc = ArrayList<Acc>()
        for (l in lines) for (d in l.dirs) for (s in d.stops) {
            val key = norm(s.name)
            val hit = acc.firstOrNull { a -> val dd = Tekulas.m(a.lat, a.lon, s.lat, s.lon); (dd < 450 && key.isNotEmpty() && norm(a.name) == key) || dd < 90 }
            if (hit != null) { hit.lines += l; if (hit.n < 50) { hit.lat = (hit.lat * hit.n + s.lat) / (hit.n + 1); hit.lon = (hit.lon * hit.n + s.lon) / (hit.n + 1); hit.n++ } }
            else acc += Acc(s.name.ifBlank { l.label }, s.lat, s.lon, 1, linkedSetOf(l))
        }
        return acc.map { Station(it.name, it.lat, it.lon, it.lines.toList()) }
    }

    fun stations(): List<Station> = stationsMem

    /** The station at a place (a station opened as a place). */
    fun stationNear(lat: Double, lon: Double, r: Double = 120.0): Station? =
        stationsMem.filter { Tekulas.m(lat, lon, it.lat, it.lon) < r }.minByOrNull { Tekulas.m(lat, lon, it.lat, it.lon) }

    /** The lines that are on the phone. */
    internal fun lines(): List<RLine> = mem.orEmpty()
    fun byId(id: String): RLine? = mem?.firstOrNull { it.id == id } ?: worldLines().firstOrNull { it.id == id }

    // ---------------------------------------------------------------- on the map

    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    const val LINE_LAYER = "pulse-rail-line"
    const val ST_LAYER = "pulse-rail-st"

    /** The rail layers (under the route and the pins): each line in its colour, white stations, names close up. */
    fun install(s: Style, dark: Boolean) {
        if (s.getSource("pulse-rail") != null) return
        s.addSource(GeoJsonSource("pulse-rail", EMPTY)); s.addSource(GeoJsonSource("pulse-rail-sts", EMPTY))
        val w = Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 1.2f), Expression.stop(12, 2.6f), Expression.stop(15, 4.5f), Expression.stop(18, 7f))
        val wc = Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 2.4f), Expression.stop(12, 4.6f), Expression.stop(15, 7.5f), Expression.stop(18, 11f))
        // a soft glow of the line's own colour under it, then a thin edge, then the line: it reads like a transit map over any style
        s.addLayer(LineLayer("pulse-rail-glow", "pulse-rail").withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 5f), Expression.stop(12, 10f), Expression.stop(15, 16f), Expression.stop(18, 24f))),
            PropertyFactory.lineBlur(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 2f), Expression.stop(12, 4f), Expression.stop(15, 7f), Expression.stop(18, 10f))),
            PropertyFactory.lineOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, 0f), Expression.stop(13, if (dark) 0.32f else 0.2f))), PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)).apply { setFilter(Expression.neq(Expression.get("k"), "ferry")) })
        s.addLayer(LineLayer("pulse-rail-casing", "pulse-rail").withProperties(PropertyFactory.lineColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.lineWidth(wc),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineOpacity(0.9f)).apply { setFilter(Expression.neq(Expression.get("k"), "ferry")) })
        // the boats' ways stay faint (there are many of them over the sea); they are still there to be tapped
        s.addLayer(LineLayer(LINE_LAYER, "pulse-rail").withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))), PropertyFactory.lineWidth(w),
            PropertyFactory.lineOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, Expression.match(Expression.get("k"), Expression.literal(.45f), Expression.stop("ferry", 0f))), Expression.stop(12.5, Expression.match(Expression.get("k"), Expression.literal(1f), Expression.stop("ferry", 0f))))),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        // the metrobüs runs on the road: drawn dashed over its own colour, so it reads apart from the metro
        s.addLayer(LineLayer("pulse-rail-bus", "pulse-rail").withProperties(PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 0.45f), Expression.stop(12, 0.9f), Expression.stop(15, 1.6f), Expression.stop(18, 2.5f))),
            PropertyFactory.lineDasharray(arrayOf(2f, 2f)), PropertyFactory.lineOpacity(0.8f)).apply { setFilter(Expression.eq(Expression.get("k"), "metrobus")) })
        // a ferry's way at sea: dashes with the water between them
        s.addLayer(LineLayer("pulse-rail-sea", "pulse-rail").withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9, 0.6f), Expression.stop(12, 1.1f), Expression.stop(15, 2f), Expression.stop(18, 3f))),
            PropertyFactory.lineDasharray(arrayOf(2.2f, 2.4f)), PropertyFactory.lineOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, .12f), Expression.stop(13, .4f)))).apply { setFilter(Expression.eq(Expression.get("k"), "ferry")) })
        // the line's name along it now and then (M4, T1, B1): white letters on its own colour
        s.addLayer(SymbolLayer("pulse-rail-ref", "pulse-rail").withProperties(PropertyFactory.textField(Expression.get("r")),
            PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE), PropertyFactory.symbolSpacing(320f), PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
            PropertyFactory.textSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11, 9.5f), Expression.stop(16, 12f))),
            PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textHaloColor(Expression.toColor(Expression.get("c"))), PropertyFactory.textHaloWidth(2.6f),
            PropertyFactory.textKeepUpright(true), PropertyFactory.textOptional(true)).apply { minZoom = 11f })
        // lines being built: dashed, faint, with "M12 · opening soon" along them
        s.addSource(GeoJsonSource("pulse-rail-soon", EMPTY))
        s.addLayer(LineLayer("pulse-rail-soon-line", "pulse-rail-soon").withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))), PropertyFactory.lineWidth(w),
            PropertyFactory.lineDasharray(arrayOf(1.2f, 1.2f)), PropertyFactory.lineOpacity(0.7f)))
        s.addLayer(SymbolLayer("pulse-rail-soon-name", "pulse-rail-soon").withProperties(PropertyFactory.textField(Expression.get("t")),
            PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE), PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(11f),
            PropertyFactory.textColor(Expression.toColor(Expression.get("c"))), PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.textHaloWidth(1.8f),
            PropertyFactory.textOffset(arrayOf(0f, -0.9f))).apply { minZoom = 11f })
        // a station: a white dot in its line's colour; a change between lines: bigger, with a dark ring
        val xr = Expression.toBool(Expression.get("x"))
        s.addLayer(CircleLayer(ST_LAYER, "pulse-rail-sts").withProperties(PropertyFactory.circleColor("#FFFFFF"),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.zoom(),
                Expression.stop(11.5, Expression.switchCase(xr, Expression.literal(1.3f), Expression.literal(.9f))),
                Expression.stop(13, Expression.switchCase(xr, Expression.literal(2.8f), Expression.literal(2f))),
                Expression.stop(14.5, Expression.switchCase(xr, Expression.literal(5.5f), Expression.literal(4.2f))),
                Expression.stop(17, Expression.switchCase(xr, Expression.literal(9f), Expression.literal(7f))))),
            PropertyFactory.circleStrokeColor(Expression.switchCase(xr, Expression.toColor(Expression.literal(if (dark) "#E6E6E6" else "#1B1B1F")), Expression.toColor(Expression.get("c")))),
            // from far the lines alone are read: the stations come faint and small with the zoom
            PropertyFactory.circleOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.5, 0f), Expression.stop(12.3, .45f), Expression.stop(14, 1f))),
            PropertyFactory.circleStrokeOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.5, 0f), Expression.stop(12.3, .45f), Expression.stop(14, 1f))),
            PropertyFactory.circleStrokeWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.5, .5f), Expression.stop(13, 1f), Expression.stop(14.5, 2.3f)))).apply { minZoom = 11.5f })
        s.addLayer(SymbolLayer("pulse-rail-name", "pulse-rail-sts").withProperties(PropertyFactory.textField(Expression.get("n")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(11.5f),
            PropertyFactory.textColor(if (dark) "#E6E6E6" else "#1B1B1F"), PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.textHaloWidth(1.6f),
            PropertyFactory.textOffset(arrayOf(0f, 1.25f)), PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP), PropertyFactory.textOptional(true)).apply { minZoom = 13.6f })
    }

    /** One line drawn wide and bright over the others (none with null). */
    fun light(s: Style?, line: RLine?) {
        s ?: return
        val path = line?.dirs?.maxByOrNull { it.path.size }?.path.orEmpty()
        val data = if (line == null || path.size < 2) EMPTY else JSONObject().put("type", "Feature").put("properties", JSONObject().put("c", line.color))
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", JSONArray().apply { path.forEach { put(JSONArray().put(it[0]).put(it[1])) } })).toString()
        val src = s.getSource("pulse-rail-pick") as? GeoJsonSource
        if (src != null) { src.setGeoJson(data); return }
        s.addSource(GeoJsonSource("pulse-rail-pick", data))
        s.addLayer(LineLayer("pulse-rail-pick-edge", "pulse-rail-pick").withProperties(PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(11f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        s.addLayer(LineLayer("pulse-rail-pick-line", "pulse-rail-pick").withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))), PropertyFactory.lineWidth(7f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
    }

    /** Puts the network on the map (or takes it off). */
    fun show(s: Style?, on: Boolean) {
        s ?: return
        val lines = if (on) mem.orEmpty() + worldLines() else emptyList()
        val fs = JSONArray()
        for (l in lines) {
            // both directions run on the same track: one is drawn (the longest)
            val d = l.dirs.maxByOrNull { it.path.size } ?: continue
            if (d.path.size < 2) continue
            fs.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("c", l.color).put("id", l.id).put("k", l.kind).put("r", l.ref))
                .put("geometry", JSONObject().put("type", "LineString").put("coordinates", JSONArray().apply { d.path.forEach { put(JSONArray().put(it[0]).put(it[1])) } })))
        }
        (s.getSource("pulse-rail") as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", fs).toString())
        val sf = JSONArray()
        if (on) for (l in soonMem) {
            val label = listOf(l.ref, tr("opening soon", "yakında")).filter { it.isNotBlank() }.joinToString(" · ")
            sf.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("c", l.color).put("t", label))
                .put("geometry", JSONObject().put("type", "MultiLineString").put("coordinates", JSONArray().apply {
                    l.parts.forEach { part -> put(JSONArray().apply { part.forEach { put(JSONArray().put(it[0]).put(it[1])) } }) } })))
        }
        (s.getSource("pulse-rail-soon") as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", sf).toString())
        val ss = JSONArray()
        shownStations = stationsMem + synchronized(world) { world.values.flatMap { it.second } }
        if (on) shownStations.forEachIndexed { i, st ->
            ss.put(MapNav.pointJson(st.lat, st.lon, JSONObject().put("n", st.name).put("i", i).put("c", st.lines.first().color).put("x", st.lines.map { it.ref }.distinct().size > 1)))
        }
        (s.getSource("pulse-rail-sts") as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", ss).toString())
        listOf("pulse-rail-glow", "pulse-rail-casing", LINE_LAYER, "pulse-rail-ref", "pulse-rail-bus", "pulse-rail-sea", "pulse-rail-soon-line", "pulse-rail-soon-name", ST_LAYER, "pulse-rail-name").forEach { id ->
            s.getLayer(id)?.setProperties(PropertyFactory.visibility(if (on) Property.VISIBLE else Property.NONE))
        }
    }

    private fun hits(m: MapLibreMap, x: Float, y: Float, r: Float, layer: String) =
        m.queryRenderedFeatures(android.graphics.RectF(x - r, y - r, x + r, y + r), layer)

    /** The station under the finger. */
    fun stationAt(m: MapLibreMap, x: Float, y: Float, r: Float): Station? =
        hits(m, x, y, r, ST_LAYER).firstNotNullOfOrNull { f -> f.getNumberProperty("i")?.toInt()?.let { shownStations.getOrNull(it) } }

    /** The line under the finger. */
    fun lineAt(m: MapLibreMap, x: Float, y: Float, r: Float): RLine? =
        hits(m, x, y, r, LINE_LAYER).firstNotNullOfOrNull { f -> f.getStringProperty("id")?.let { byId(it) } }

    /** The lines that stop at a stop of a line (the changes), the line itself left out. */
    fun linesAt(st: Tekulas.TStop, except: RLine?): List<RLine> =
        stationNear(st.lat, st.lon, 160.0)?.lines?.filter { it !== except }.orEmpty()

    // ---------------------------------------------------------------- trips

    private fun hm(c: Calendar) = "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))

    private fun kindName(k: String) = when (k) {
        "subway" -> "Metro"; "tram" -> tr("Tram", "Tramvay"); "funicular" -> tr("Funicular", "Füniküler"); "marmaray" -> "Marmaray"
        "metrobus" -> "Metrobüs"; "ferry" -> tr("Ferry", "Vapur"); "train" -> tr("Train", "Tren"); "minibus" -> tr("Minibus", "Minibüs")
        "share_taxi" -> "Dolmuş"; else -> tr("Bus", "Otobüs")
    }
    /** "Metro M2", "Metrobüs 34AS", "Marmaray". */
    fun lineText(kind: String, line: String) = if (kind == "marmaray" || line.equals("Marmaray", true)) "Marmaray" else (kindName(kind) + " " + line).trim()

    /** Trips from one point to another: Transitous first, Pulse's own network plan when it has none. */
    suspend fun plan(fLat: Double, fLon: Double, tLat: Double, tLon: Double, at: Calendar?): List<Route> {
        if (Tekulas.m(fLat, fLon, tLat, tLon) < 500) return emptyList()
        // about ten minutes on foot to the first stop and from the last; further only when nothing else is there
        val easy = found(fLat, fLon, tLat, tLon, at, TripRank.WALK, 700.0); val t0 = at?.timeInMillis ?: System.currentTimeMillis()
        return if (easy.any { TripRank.near(it.facts(t0)) }) easy else (easy + found(fLat, fLon, tLat, tLon, at, 1500, 1300.0)).distinctBy { rideKey(it) + it.leaves }
    }

    private suspend fun found(fLat: Double, fLon: Double, tLat: Double, tLon: Double, at: Calendar?, walk: Int, reach: Double): List<Route> =
        coroutineScope {
            val asked = async { runCatching { Transitous.plan(fLat, fLon, tLat, tLon, at, walk) }.getOrDefault(emptyList()) }
            // its timetables hold the buses but no metro, few Marmaray trains and no boats: Pulse's own network (rails, boats, and the buses near both ends) is planned beside it.
            // the buses near the ends are asked from OpenStreetMap; when that is slow the rails alone are planned
            val own = async {
                runCatching { kotlinx.coroutines.withTimeoutOrNull(12_000) { own(fLat, fLon, tLat, tLon, at, reach) } }.getOrNull()
                    ?: runCatching { own(fLat, fLon, tLat, tLon, at, reach, false) }.getOrDefault(emptyList())
            }
            // the intercity trains that pass through the city (a five-digit number, a ticket of their own) are no way across it
            val t = asked.await().filter { r -> r.legs.none { it.mode == "train" && Regex("\\d{4,6}").matches(it.line) } }
            val had = t.mapTo(HashSet()) { rideKey(it) }
            t + own.await().filter { rideKey(it) !in had }
        }

    /** The lines of a trip in order: two trips with the same key are the same way at other times. */
    internal fun rideKey(r: Route) = r.legs.filter { it.mode != "walk" }.joinToString("+") { it.mode + it.line }

    private val NIGHT = setOf("M1A", "M2", "M4", "M5", "M6", "M7")

    /** One way a line can be taken: a direction of a line with its kind, speed and how long one waits for it. */
    private class Pat(val line: RLine, val dir: Tekulas.TDir) {
        val kind = line.kind
        val wait = when (kind) { "subway" -> 150.0; "marmaray" -> 330.0; "metrobus" -> 60.0; "tram" -> 200.0; "funicular" -> 180.0; "train" -> 600.0; "ferry" -> 900.0; "minibus", "share_taxi" -> 300.0; else -> 420.0 }
        private val speed = when (kind) { "subway" -> 12.0; "marmaray" -> 15.0; "metrobus" -> 10.5; "tram" -> 6.0; "funicular" -> 5.0; "train" -> 16.0; "ferry" -> 6.2; else -> 5.5 }
        private val dwell = when (kind) { "marmaray" -> 45.0; "ferry" -> 150.0; "bus", "minibus", "share_taxi" -> 22.0; else -> 28.0 }
        /** The metro, tram and Marmaray sleep from about 00:45 to 06:00 (some metro lines run through the nights to Saturday and Sunday), the boats stop about 23:30, the day buses about 1; the metrobüs never does. */
        fun runs(c: Calendar): Boolean {
            val min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE); val day = c.get(Calendar.DAY_OF_WEEK)
            return if (rail) marmarayRuns(min) || kind == "subway" && line.ref.uppercase() in NIGHT && (day == Calendar.SATURDAY || day == Calendar.SUNDAY)
                else if (kind == "ferry") min in 390..1410 else if (kind == "metrobus") true else min !in 60 until 350
        }
        fun ride(i: Int, j: Int) = dir.metres(i, j) / speed + (j - i) * dwell
        val rail get() = kind in setOf("subway", "marmaray", "tram", "funicular", "train")
    }

    private fun walkS(m: Double) = m * 1.3 / 1.25

    /** Pulse's own plan on its network and the buses near both ends (no timetables: waits are each line's usual gap). When most of it sleeps at the hour asked for, the first ways of the morning are planned too. */
    private suspend fun own(fLat: Double, fLon: Double, tLat: Double, tLon: Double, at: Calendar?, reach: Double, withBuses: Boolean = true): List<Route> = coroutineScope {
        val net = soonest()
        val busA = async(Dispatchers.IO) { if (!withBuses) emptyList() else runCatching { MapNav.linesNear(fLat, fLon, 650) }.getOrDefault(emptyList()) }
        val busB = async(Dispatchers.IO) { if (!withBuses) emptyList() else runCatching { MapNav.linesNear(tLat, tLon, 650) }.getOrDefault(emptyList()) }
        val buses = (busA.await() + busB.await()).filter { it.kind !in setOf("subway", "light_rail", "train", "monorail", "funicular") && (it.kind != "ferry" || net.none { n -> n.kind == "ferry" }) }
            .distinctBy { it.ref + "|" + it.stops.first().id + "|" + it.stops.last().id }
            .map { b ->
                val st = b.stops.map { Tekulas.TStop(it.name, it.lat, it.lon) }
                val kind = if (Regex("^34[A-ZÇĞİÖŞÜ]{0,2}$").matches(b.ref)) "metrobus" else when (b.kind) { "tram" -> "tram"; "minibus" -> "minibus"; "share_taxi" -> "share_taxi"; "ferry" -> "ferry"; else -> "bus" }
                RLine("osm:" + b.ref + b.stops.first().id, b.ref.ifBlank { b.name.take(10) }, b.name, kind, "", listOf(Tekulas.TDir(st.first().name + " → " + st.last().name, st, st.map { doubleArrayOf(it.lon, it.lat) })))
            }
        val cal = Calendar.getInstance(TZ).apply { if (at != null) timeInMillis = at.timeInMillis }
        val night = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE) in 20 until 355
        val early = if (!night) null else (cal.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 6); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }
        val l = listOfNotNull(cal, early).map { c -> async { ownAt(net + buses, fLat, fLon, tLat, tLon, c, reach) } }.awaitAll().flatten()
        // late in the evening the last ones may have gone: the next morning's then
        if (l.isEmpty() && cal.get(Calendar.HOUR_OF_DAY) >= 22) ownAt(net + buses, fLat, fLon, tLat, tLon, (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 6); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }, reach) else l
    }

    private suspend fun ownAt(lines: List<RLine>, fLat: Double, fLon: Double, tLat: Double, tLon: Double, cal: Calendar, reach: Double): List<Route> = coroutineScope {
        val pats = lines.flatMap { l -> l.dirs.filter { it.stops.size >= 2 }.map { Pat(l, it) } }.filter { it.runs(cal) }
        // the nodes: a stop of a pattern
        val base = IntArray(pats.size + 1); for (i in pats.indices) base[i + 1] = base[i] + pats[i].dir.stops.size
        val n = base[pats.size]; if (n == 0) return@coroutineScope emptyList()
        val pOf = IntArray(n); val sOf = IntArray(n)
        for (p in pats.indices) for (s in pats[p].dir.stops.indices) { pOf[base[p] + s] = p; sOf[base[p] + s] = s }
        fun stop(v: Int) = pats[pOf[v]].dir.stops[sOf[v]]
        // changes: stops of other patterns within a short walk (a grid of about 400 m cells)
        val grid = HashMap<Long, MutableList<Int>>()
        fun cell(lat: Double, lon: Double, dx: Int = 0, dy: Int = 0) = (((lat / 0.0036).toLong() + dy) shl 32) xor ((lon / 0.0048).toLong() + dx)
        for (v in 0 until n) stop(v).let { grid.getOrPut(cell(it.lat, it.lon)) { ArrayList() } += v }
        val near = HashMap<Int, List<Pair<Int, Double>>>()
        fun changes(v: Int): List<Pair<Int, Double>> = near.getOrPut(v) {
            val s = stop(v); val out = ArrayList<Pair<Int, Double>>()
            for (dx in -2..2) for (dy in -2..2) grid[cell(s.lat, s.lon, dx, dy)]?.forEach { u ->
                if (pOf[u] == pOf[v]) return@forEach
                val d = Tekulas.m(s.lat, s.lon, stop(u).lat, stop(u).lon); if (d <= (if (pats[pOf[u]].kind == "metrobus" || pats[pOf[v]].kind == "metrobus") 520 else 380)) out += u to d
            }
            out
        }
        val starts = (0 until n).mapNotNull { v -> val s = stop(v); val d = Tekulas.m(fLat, fLon, s.lat, s.lon); if (d <= reach && sOf[v] < pats[pOf[v]].dir.stops.size - 1) v to d else null }
        val ends = HashMap<Int, Double>(); for (v in 0 until n) { val s = stop(v); val d = Tekulas.m(tLat, tLon, s.lat, s.lon); if (d <= reach && sOf[v] > 0) ends[v] = d }
        if (starts.isEmpty() || ends.isEmpty()) return@coroutineScope emptyList()

        class Plan(val rides: List<IntArray>, val walkA: Double, val walkB: Double, val cost: Double)  // each ride: pattern, from stop, to stop
        val plans = ArrayList<Plan>()
        val direct = walkS(Tekulas.m(fLat, fLon, tLat, tLon))
        /** One search with some lines left out; the way found is added to [plans]. */
        fun search(banned: Set<String>) {
            // Dijkstra over "on board at this stop"; walks count a little more than rides, each change costs 3 minutes more
            val dist = DoubleArray(n) { Double.MAX_VALUE }; val prev = IntArray(n) { -1 }; val how = IntArray(n)   // 1 ride, 2 change, 3 start
            val pq = PriorityQueue<Pair<Double, Int>>(compareBy { it.first })
            for ((v, d) in starts) {
                val p = pats[pOf[v]]; if (p.line.id in banned) continue
                val c = walkS(d) * 1.2 + p.wait
                if (c < dist[v]) { dist[v] = c; how[v] = 3; pq += c to v }
            }
            var best = Double.MAX_VALUE; var bestV = -1
            while (pq.isNotEmpty()) {
                val (c, v) = pq.poll()!!; if (c > dist[v] || c >= best) continue
                ends[v]?.let { d -> val tot = c + walkS(d) * 1.2; if (tot < best) { best = tot; bestV = v } }
                val p = pats[pOf[v]]; val s = sOf[v]
                if (s + 1 < p.dir.stops.size) {
                    val u = v + 1; val nc = c + p.ride(s, s + 1)
                    if (nc < dist[u]) { dist[u] = nc; prev[u] = v; how[u] = 1; pq += nc to u }
                }
                if (how[v] != 2) for ((u, d) in changes(v)) {
                    val q = pats[pOf[u]]; if (q.line.id in banned || q.line === p.line || sOf[u] >= q.dir.stops.size - 1) continue
                    val nc = c + walkS(d) * 1.2 + q.wait + 180
                    if (nc < dist[u]) { dist[u] = nc; prev[u] = v; how[u] = 2; pq += nc to u }
                }
            }
            if (bestV < 0 || best > direct * 1.1) return
            // the rides, from the end back to the start
            val rides = ArrayList<IntArray>(); var v = bestV; var endS = sOf[v]
            while (true) {
                val pv = prev[v]
                if (how[v] == 3 || pv < 0) { rides.add(0, intArrayOf(pOf[v], sOf[v], endS)); break }
                if (how[v] == 2) { rides.add(0, intArrayOf(pOf[v], sOf[v], endS)); v = pv; endS = sOf[v]; continue }
                v = pv
            }
            val first = rides.first(); val last = rides.last()
            val s0 = pats[first[0]].dir.stops[first[1]]; val s1 = pats[last[0]].dir.stops[last[2]]
            plans += Plan(rides, Tekulas.m(fLat, fLon, s0.lat, s0.lon), Tekulas.m(tLat, tLon, s1.lat, s1.lon), best)
        }
        fun key(p: Plan) = p.rides.joinToString("+") { pats[it[0]].line.id }
        fun ids(p: Plan) = p.rides.map { pats[it[0]].line.id }
        // the quickest way, the quickest on rails and boats alone, and then the ways left when a line of those is taken out (another line, another change)
        val road = pats.filter { !it.rail && it.kind != "ferry" }.mapTo(HashSet()) { it.line.id }
        search(emptySet())
        if (road.isNotEmpty()) search(road)
        val asked = HashSet<Set<String>>(); var from = 0; var left = 14
        while (from < plans.size && left > 0) {
            val p = plans[from++]
            val base0 = if (ids(p).none { it in road }) road else emptySet()
            for (id in ids(p).distinct()) for (b in listOf(setOf(id), base0 + id).distinct()) if (left > 0 && asked.add(b)) { left--; search(b) }
            if (plans.distinctBy { key(it) }.size >= 9) break
        }
        val least = plans.minOfOrNull { it.cost } ?: return@coroutineScope emptyList()
        // trains first: a way on rails and boats alone is counted a fifth shorter
        fun rank(p: Plan) = p.cost * (if (ids(p).none { it in road }) .8 else if (p.rides.any { pats[it[0]].rail }) .92 else 1.0)
        val uniq = plans.distinctBy { key(it) }.filter { it.cost <= least * 1.7 + 600 }.sortedBy { rank(it) }.take(8)
        // the same walk (to the same station) is asked for once
        val walks = HashMap<String, kotlinx.coroutines.Deferred<Route?>>()
        fun walk(w: DoubleArray) = walks.getOrPut(w.joinToString { "%.5f".format(Locale.US, it) }) {
            async(Dispatchers.IO) { if (Tekulas.m(w[0], w[1], w[2], w[3]) > 70) runCatching { MapNav.walk(w[0], w[1], w[2], w[3]) }.getOrNull() else null }
        }
        uniq.map { p -> async { build(p.rides.map { Triple(pats[it[0]], it[1], it[2]) }, fLat, fLon, tLat, tLon, cal, ::walk) } }.awaitAll().filterNotNull()
    }

    private suspend fun build(rides: List<Triple<Pat, Int, Int>>, fLat: Double, fLon: Double, tLat: Double, tLon: Double, cal: Calendar, walk: (DoubleArray) -> kotlinx.coroutines.Deferred<Route?>): Route? = coroutineScope {
        // the walks (on the streets where Valhalla answers), all asked at once
        val pts = ArrayList<DoubleArray>()   // walk ends: from lat, lon, to lat, lon
        pts += doubleArrayOf(fLat, fLon, rides.first().let { it.first.dir.stops[it.second] }.let { it.lat }, rides.first().let { it.first.dir.stops[it.second] }.lon)
        for (k in 1 until rides.size) {
            val a = rides[k - 1].let { it.first.dir.stops[it.third] }; val b = rides[k].let { it.first.dir.stops[it.second] }
            pts += doubleArrayOf(a.lat, a.lon, b.lat, b.lon)
        }
        rides.last().let { it.first.dir.stops[it.third] }.let { pts += doubleArrayOf(it.lat, it.lon, tLat, tLon) }
        val walks = pts.map { walk(it) }.awaitAll()
        val legs = ArrayList<Leg>(); val said = ArrayList<Pair<Int, RouteStep>>()
        val clock = cal.clone() as Calendar
        fun add(sec: Double) = clock.add(Calendar.SECOND, sec.toInt())
        fun walkLeg(k: Int, from: String, to: String): Leg {
            val w = pts[k]; val r = walks[k]
            val sec = r?.seconds ?: walkS(Tekulas.m(w[0], w[1], w[2], w[3]))
            return Leg("walk", r?.coords ?: listOf(doubleArrayOf(w[1], w[0]), doubleArrayOf(w[3], w[2])), from = from, to = to, seconds = sec, walk = r?.steps.orEmpty()).also { legs += it }
        }
        fun say(text: String, lat: Double, lon: Double, leg: Int, type: String = "turn") { said += leg to RouteStep(text, lat, lon, type, "", 0, text, leg) }
        for ((k, rd) in rides.withIndex()) {
            val (p, i, j) = rd
            val a = p.dir.stops[i]; val b = p.dir.stops[j]
            val name = lineText(p.kind, p.line.label)
            val w = walkLeg(k, if (k == 0) "" else rides[k - 1].let { it.first.dir.stops[it.third].name }, a.name)
            if (k == 0) say("~" + hm(clock) + " · " + tr("Walk ${MapNav.timeText(w.seconds)} to ${a.name} ($name)", "${a.name} ($name) durağına ${MapNav.timeText(w.seconds)} yürü"), fLat, fLon, -1, "depart")
            else say(tr("Change: walk ${MapNav.timeText(w.seconds)} to $name at ${a.name}", "Aktarma: ${a.name}'de $name'a geç, ${MapNav.timeText(w.seconds)} yürü"), w.coords.first()[1], w.coords.first()[0], -1)
            add(w.seconds + p.wait)
            if (!p.runs(clock)) return@coroutineScope null   // its last one has gone by then
            val dep = hm(clock)
            val ride = p.ride(i, j)
            val towards = p.dir.stops.last().name
            val color = p.line.color
            legs += Leg(p.kind, p.dir.slice(i, j), p.line.label, a.name, b.name, ride, color, "~$dep", "~" + hm((clock.clone() as Calendar).apply { add(Calendar.SECOND, ride.toInt()) }), towards, j - i,
                (i..j).map { k -> p.dir.stops[k].let { Triple(it.name, it.lat, it.lon) } })
            add(ride)
            say("~$dep · " + NavVoice.t("Take $name towards $towards; ${MapNav.timeText(ride)}, get off at ${b.name}",
                "$name'a bin ($towards yönü); ${MapNav.timeText(ride)} sonra ${b.name}'de in"), a.lat, a.lon, legs.size - 1)
        }
        val lastStop = rides.last().let { it.first.dir.stops[it.third] }
        val wz = walkLeg(rides.size, lastStop.name, "")
        say("~" + hm(clock) + " · " + tr("Get off and walk ${MapNav.timeText(wz.seconds)}", "İn ve ${MapNav.timeText(wz.seconds)} yürü"), lastStop.lat, lastStop.lon, -1)
        add(wz.seconds)
        assemble(legs, said, "~" + hm(clock), tLat, tLon, 0.0).timed(cal.timeInMillis, clock.timeInMillis, TZ, true)
    }

    /** The legs joined into one route, each step at the first point of its leg. */
    internal fun assemble(legs: List<Leg>, said: List<Pair<Int, RouteStep>>, arriveText: String, tLat: Double, tLon: Double, seconds: Double): Route {
        val coords = ArrayList<DoubleArray>(); val start = IntArray(legs.size)
        legs.forEachIndexed { i, lg -> start[i] = coords.size; coords += lg.coords }
        // a step that belongs to no ride starts the walk that follows it
        var walkIx = 0
        val steps = said.map { (li, st) ->
            val legIx = if (li >= 0) li else legs.indices.filter { legs[it].mode == "walk" }.getOrElse(walkIx++) { 0 }
            RouteStep(st.text, st.lat, st.lon, st.type, "", start.getOrElse(legIx) { 0 }.coerceIn(0, maxOf(0, coords.size - 1)), st.voice, li)
        } + RouteStep("$arriveText · " + tr("You arrive", "Varış"), tLat, tLon, "arrive", "", maxOf(0, coords.size - 1))
        val metres = legs.sumOf { lg -> lg.coords.zipWithNext { u, v -> Tekulas.m(u[1], u[0], v[1], v[0]) }.sum() }
        return Route(coords, metres, seconds, steps.sortedBy { it.idx }, "transit", legs)
    }
}

/**
 * Transitous (transitous.org): free public-transit trips worldwide from the agencies' own timetables, with live delays where they are sent.
 * Keyless; as Kite Maps uses it. Its lines keep their own colours and names.
 */
object Transitous {
    private const val BASE = "https://api.transitous.org"
    private val TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)"); c.connectTimeout = 12000; c.readTimeout = 30000
        try { if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}"); return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun iso(c: Calendar): String = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(c.time)
    private fun parse(s: String): Calendar? = runCatching {
        val d = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.take(19))!!
        Calendar.getInstance(TimeZone.getDefault()).apply { time = d }
    }.getOrNull()

    /** An encoded polyline at the given precision, as [lon, lat] points. */
    fun decode(s: String, precision: Int): List<DoubleArray> {
        val f = Math.pow(10.0, precision.toDouble()); val out = ArrayList<DoubleArray>()
        var i = 0; var lat = 0L; var lon = 0L
        while (i < s.length) {
            for (k in 0..1) {
                var shift = 0; var result = 0L; var b: Int
                do { b = s[i++].code - 63; result = result or ((b and 0x1f).toLong() shl shift); shift += 5 } while (b >= 0x20 && i < s.length)
                val d = if (result and 1L != 0L) (result shr 1).inv() else result shr 1
                if (k == 0) lat += d else lon += d
            }
            out += doubleArrayOf(lon / f, lat / f)
        }
        return out
    }

    private fun kind(mode: String, line: String, name: String): String = when {
        // a bus that ends at a Marmaray station has the word in its name too: only a train is one
        (mode.contains("RAIL") || mode == "SUBURBAN" || mode == "SUBWAY" || mode == "METRO") && (line.contains("Marmaray", true) || name.contains("Marmaray", true)) -> "marmaray"
        mode == "SUBWAY" || mode == "METRO" -> "subway"
        mode == "TRAM" -> "tram"
        mode in setOf("FUNICULAR", "CABLE_CAR", "AERIAL_LIFT") -> "funicular"
        mode == "FERRY" -> "ferry"
        mode.contains("RAIL") || mode == "SUBURBAN" || mode == "LONG_DISTANCE" -> "train"
        Regex("^34[A-ZÇĞİÖŞÜ]{0,2}$").matches(line) || name.contains("Metrob", true) -> "metrobus"
        else -> "bus"
    }

    suspend fun plan(fLat: Double, fLon: Double, tLat: Double, tLon: Double, at: Calendar?, walk: Int = 0): List<Route> = withContext(Dispatchers.IO) {
        // [walk]: seconds on foot to the first stop and from the last at most; without a word of it ten minutes first, the planner's own measure when that finds nothing
        if (walk == 0) return@withContext plan(fLat, fLon, tLat, tLon, at, TripRank.WALK).ifEmpty { plan(fLat, fLon, tLat, tLon, at, 1500) }
        var u = "$BASE/api/v1/plan?fromPlace=$fLat,$fLon&toPlace=$tLat,$tLon&numItineraries=12&maxPreTransitTime=$walk&maxPostTransitTime=$walk&withFares=true"
        if (at != null) u += "&time=" + iso(at)
        val its = JSONObject(get(u)).optJSONArray("itineraries") ?: return@withContext emptyList()
        val out = ArrayList<Route>()
        for (k in 0 until its.length()) {
            val it = its.getJSONObject(k); val la = it.optJSONArray("legs") ?: continue
            val legs = ArrayList<Leg>(); val said = ArrayList<Pair<Int, RouteStep>>(); val rides = ArrayList<Pair<Int, Leg>>()
            // the clock on the wall there, not the phone's: a trip abroad is planned from home too
            val zone = (0 until la.length()).firstNotNullOfOrNull { q -> la.optJSONObject(q)?.optJSONObject("from")?.optString("tz")?.takeIf { it.isNotBlank() } }?.let { TimeZone.getTimeZone(it) }?.also { TripZone.keep(fLat, fLon, it) } ?: TripZone.at(fLat, fLon)
            fun hm(c: Calendar?) = c?.let { x -> x.timeZone = zone; "%02d:%02d".format(x.get(Calendar.HOUR_OF_DAY), x.get(Calendar.MINUTE)) } ?: ""
            for (q in 0 until la.length()) {
                val l = la.getJSONObject(q); val mode = l.optString("mode")
                val from = l.optJSONObject("from") ?: JSONObject(); val to = l.optJSONObject("to") ?: JSONObject()
                val g = l.optJSONObject("legGeometry")
                var coords = g?.optString("points")?.takeIf { it.isNotEmpty() }?.let { decode(it, g.optInt("precision", 6).coerceIn(5, 7)) }.orEmpty()
                if (coords.size < 2) coords = listOf(doubleArrayOf(from.optDouble("lon"), from.optDouble("lat")), doubleArrayOf(to.optDouble("lon"), to.optDouble("lat")))
                val dur = l.optDouble("duration", 0.0)
                val st = parse(l.optString("startTime")); val en = parse(l.optString("endTime"))
                val fromN = from.optString("name"); val toN = to.optString("name")
                if (mode == "WALK" || mode == "BIKE" || mode == "CAR") {
                    legs += Leg("walk", coords, from = if (fromN == "START") "" else fromN, to = if (toN == "END") "" else toN, seconds = dur)
                    val txt = if (q == 0) tr("Walk ${MapNav.timeText(dur)} to $toN", "$toN durağına ${MapNav.timeText(dur)} yürü")
                        else if (q == la.length() - 1) tr("Get off and walk ${MapNav.timeText(dur)}", "İn ve ${MapNav.timeText(dur)} yürü")
                        else tr("Change: walk ${MapNav.timeText(dur)} to $toN", "Aktarma: $toN durağına ${MapNav.timeText(dur)} yürü")
                    said += -1 to RouteStep(hm(st) + " · " + txt, coords.first()[1], coords.first()[0], if (q == 0) "depart" else "turn", "")
                    continue
                }
                val line = l.optString("routeShortName").ifBlank { l.optString("displayName") }.ifBlank { l.optString("routeLongName") }
                val kd = kind(mode, line, l.optString("routeLongName") + " " + l.optString("agencyName"))
                val col = l.optString("routeColor").trim().let { if (Regex("^#?[0-9A-Fa-f]{6}$").matches(it)) (if (it.startsWith("#")) it else "#$it") else "" }
                val stops = (l.optJSONArray("intermediateStops")?.length() ?: 0) + 1
                val head = l.optString("headsign")
                val label = if (kd == "marmaray") "Marmaray" else line
                legs += Leg(kd, coords, label, fromN, toN, dur, col, hm(st), hm(en), head, stops, listOf(Triple(fromN, from.optDouble("lat"), from.optDouble("lon"))) +
                    (l.optJSONArray("intermediateStops")?.let { a -> (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { s -> Triple(s.optString("name"), s.optDouble("lat"), s.optDouble("lon")) } } }.orEmpty()) +
                    Triple(toN, to.optDouble("lat"), to.optDouble("lon")))
                rides += q to legs.last()
                val name = IstRail.lineText(kd, label)
                said += (legs.size - 1) to RouteStep(hm(st) + " · " + NavVoice.t("Take $name" + (if (head.isNotBlank()) " towards $head" else "") + "; get off at $toN",
                    "$name'a bin" + (if (head.isNotBlank()) " ($head yönü)" else "") + "; $toN'de in"), coords.first()[1], coords.first()[0], "turn", "", 0, "", legs.size - 1)
            }
            if (legs.none { it.mode != "walk" }) continue
            Fares.read(it, rides)
            val begin = parse(it.optString("startTime")) ?: continue; val end = parse(it.optString("endTime")) ?: continue
            out += IstRail.assemble(legs, said, hm(end), tLat, tLon, 0.0).timed(begin.timeInMillis, end.timeInMillis, zone, false)
        }
        // the same lines again at a later time are a choice of their own, up to three times each
        val seen = HashMap<String, Int>()
        out.distinctBy { r -> r.legs.filter { it.mode != "walk" }.joinToString("+") { it.line + it.dep } }
            .filter { r -> val k = IstRail.rideKey(r); val n = seen[k] ?: 0; seen[k] = n + 1; n < 3 }
    }
}
