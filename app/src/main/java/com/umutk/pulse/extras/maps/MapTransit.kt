package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Tekirdağ's buses straight in Pulse Maps, with no web page shown: the operator's (Tekulaş) own public site publishes every line,
 * each line's route with its stops, its timetable and where its buses are now. Pulse reads those public pages itself and draws them on the map;
 * nothing is taken from the operator's app. Everything is kept on the phone for days, so the lines also show offline.
 * Elsewhere the lines come from OpenStreetMap (as Organic Maps does): bus, minibus and share_taxi (dolmuş) route relations.
 */
object Tekulas {
    private const val BASE = "https://www.tekulas.com.tr"
    private const val AJAX = "$BASE/wp-admin/admin-ajax.php"
    private const val UA = "Mozilla/5.0 (Linux; Android) Pulse-Maps/1.0"
    private const val DAY = 24 * 3600_000L
    private val TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")
    @Volatile private var dir: File? = null
    fun init(c: Context) { if (dir == null) dir = com.umutk.pulse.BigFiles.dir(c.applicationContext, "transit").apply { mkdirs() } }

    /** A line as the operator lists it. [kind]: "bus" (a town's numbered lines) or "minibus" (between towns and villages). */
    class TLine(val id: Int, val name: String) { val kind = kindOf(name); val short = shortOf(name) }
    class TStop(val name: String, val lat: Double, val lon: Double)
    /** One direction of a line: its stops in order and the road it drives ([lon, lat] points). */
    class TDir(val label: String, val stops: List<TStop>, val path: List<DoubleArray>) {
        /** The path point at each stop and the metres driven up to each path point. */
        val at: IntArray by lazy { var from = 0; IntArray(stops.size) { i -> MapNav.nearest(stops[i].lat, stops[i].lon, path, from).also { from = it } } }
        val cum: DoubleArray by lazy { val c = DoubleArray(path.size); for (i in 1 until path.size) c[i] = c[i - 1] + m(path[i - 1][1], path[i - 1][0], path[i][1], path[i][0]); c }
        fun metres(i: Int, j: Int): Double {
            val d = if (path.size > 1) cum[at[j]] - cum[at[i]] else -1.0
            return if (d > 0) d else (i until j).sumOf { m(stops[it].lat, stops[it].lon, stops[it + 1].lat, stops[it + 1].lon) } * 1.25
        }
        fun slice(i: Int, j: Int): List<DoubleArray> =
            if (path.size > 1 && at[j] > at[i]) path.subList(at[i], at[j] + 1) else stops.subList(i, j + 1).map { doubleArrayOf(it.lon, it.lat) }
    }
    class TRoute(val line: TLine, val go: TDir, val back: TDir) { fun dir(d: Int) = if (d == 0) go else back }
    class TDetail(val code: String, val times: JSONObject?)
    /** [known]: the operator said which way it heads ([heading], a compass bearing); it often says nothing for a bus on the road. */
    class Vehicle(val plate: String, val lat: Double, val lon: Double, val heading: Float, val speed: Int, val at: Long, val known: Boolean = true,
        /** [at]'s time zone is proven (StampClock). */ val sure: Boolean = true, /** When this report was first read here. */ val told: Long = 0L,
        /** Since when it stands where it is, as far as it was watched. */ val here: Long = 0L, /** When it was last seen here in a new place (0: never). */ val moved: Long = 0L)

    /** Tekirdağ province, roughly. */
    fun inArea(lat: Double, lon: Double) = lat in 40.45..41.65 && lon in 26.5..28.35

    fun kindOf(n: String): String {
        val u = n.trim().uppercase(Locale("tr", "TR"))
        if (Regex("ŞEH[İI]R[İI]Ç[İI]|SEH[İI]R[İI]Ç[İI]|SARAY İÇİ|^R[İI]NG").containsMatchIn(u)) return "bus"
        if (Regex("KIRSAL|M[İI]N[İI]BÜS|DOLMUŞ|DOLMUS").containsMatchIn(u)) return "minibus"
        // a numbered line is one of the operator's buses (32 and others were shown as minibuses when their name did not end
        // with a town); only lines named rural, minibus or dolmuş are minibuses
        val numbered = Regex("^\\d+[A-ZÇĞİÖŞÜ]?\\s*([/-]|\\s|$)").containsMatchIn(u)
        // a three-digit number (100 and up) is a dolmuş line between towns, as the map shows it: the route said "bus 101" for them
        val n = Regex("^\\d+").find(u)?.value?.toIntOrNull() ?: 0
        return if (numbered && n < 100) "bus" else "minibus"
    }
    fun shortOf(n: String): String = Regex("^\\d+[A-ZÇĞİÖŞÜa-z]?(/\\d+)?").find(n.trim())?.value
        ?: n.trim().substringBefore('-').substringBefore('/').trim().take(10)

    fun m(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val k = cos(Math.toRadians((aLat + bLat) / 2)) * 111320.0
        val dx = (bLon - aLon) * k; val dy = (bLat - aLat) * 110540.0
        return sqrt(dx * dx + dy * dy)
    }

    private fun http(url: String, form: Map<String, String>? = null, page: Boolean = false): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA); c.connectTimeout = 8000; c.readTimeout = 20000
        // the same ask as the operator's own page makes it
        if (page) { c.setRequestProperty("Referer", "$BASE/ulasim/"); c.setRequestProperty("X-Requested-With", "XMLHttpRequest"); c.setRequestProperty("Accept", "application/json, */*") }
        if (form != null) {
            c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            val body = form.entries.joinToString("&") { URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8") }
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        try { return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    /** A kept copy younger than [maxAge], else fetched again (and kept); with no network the old copy is used. [offline]: never fetched. */
    private fun cached(name: String, maxAge: Long, offline: Boolean = false, fetch: () -> String?): String? {
        val f = dir?.let { File(it, name) }
        if (f != null && f.exists() && (offline || System.currentTimeMillis() - f.lastModified() < maxAge)) return Kept.read(f)
        if (offline) return null
        val s = runCatching { fetch() }.getOrNull()
        if (s != null && f != null) Kept.write(f, s)
        return s ?: f?.takeIf { it.exists() }?.let { Kept.read(it) }
    }

    private fun unescape(s: String) = androidx.core.text.HtmlCompat.fromHtml(s, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()

    @Volatile private var linesMem: List<TLine>? = null
    suspend fun lines(): List<TLine> = withContext(Dispatchers.IO) {
        linesMem?.let { return@withContext it }
        val raw = cached("lines.json", 7 * DAY) {
            val h = http("$BASE/ulasim/")
            val a = JSONArray()
            Regex("class=\"tekulas-line\" data-line-no=\"(\\d+)\" data-line-name=\"([^\"]*)\"").findAll(h).forEach { mt ->
                a.put(JSONObject().put("id", mt.groupValues[1].toInt()).put("n", unescape(mt.groupValues[2])))
            }
            if (a.length() == 0) null else a.toString()
        } ?: return@withContext emptyList()
        runCatching { val a = JSONArray(raw); (0 until a.length()).map { a.getJSONObject(it).let { o -> TLine(o.getInt("id"), o.getString("n")) } } }
            .getOrDefault(emptyList()).also { if (it.isNotEmpty()) linesMem = it }
    }

    private val routeMem = java.util.concurrent.ConcurrentHashMap<Int, TRoute>()
    suspend fun route(l: TLine, offline: Boolean = false): TRoute? = withContext(Dispatchers.IO) {
        routeMem[l.id]?.let { return@withContext it }
        val raw = cached("r_${l.id}.json", 14 * DAY, offline) {
            http(AJAX, mapOf("action" to "tekulas_guzergah_data", "line_no" to l.id.toString(), "line_name" to ""))
        } ?: return@withContext null
        runCatching {
            val o = JSONObject(raw); if (!o.optBoolean("success")) return@runCatching null
            val d = o.getJSONObject("data")
            fun dirOf(k: String, label: String): TDir {
                val x = d.optJSONObject(k) ?: JSONObject()
                val sa = x.optJSONArray("stops") ?: JSONArray(); val pa = x.optJSONArray("path") ?: JSONArray()
                val stops = (0 until sa.length()).mapNotNull { i -> sa.optJSONObject(i)?.let { s -> TStop(s.optString("name").trim(), s.optDouble("lat"), s.optDouble("lng")) } }
                    .filter { !it.lat.isNaN() && !it.lon.isNaN() }
                val path = (0 until pa.length()).mapNotNull { i -> pa.optJSONArray(i)?.let { p -> doubleArrayOf(p.optDouble(1), p.optDouble(0)) } }
                    .filter { !it[0].isNaN() && !it[1].isNaN() }
                return TDir(label, stops, if (path.size > 1) path else stops.map { doubleArrayOf(it.lon, it.lat) })
            }
            TRoute(l, dirOf("gidis", d.optString("gidisLabel")), dirOf("donus", d.optString("donusLabel")))
                .takeIf { it.go.stops.size >= 2 || it.back.stops.size >= 2 }
        }.getOrNull()?.also { routeMem[l.id] = it }
    }

    private val detailMem = java.util.concurrent.ConcurrentHashMap<Int, TDetail>()
    /** Lines whose page told no code, and when: they are not asked for again for ten minutes (a page that did not come: a quarter of a minute). */
    private val noCode = java.util.concurrent.ConcurrentHashMap<Int, Pair<Long, TDetail?>>()
    /** The line's code for the live buses and its timetable (both on the line's public page). A page without the code (a door page, half an answer) is not
     *  kept: the line then had "no bus" for the three days the page is kept for. */
    suspend fun detail(l: TLine): TDetail? = withContext(Dispatchers.IO) {
        detailMem[l.id]?.let { return@withContext it }
        noCode[l.id]?.takeIf { System.currentTimeMillis() - it.first < if (it.second == null) 15_000L else 600_000L }?.let { return@withContext it.second }
        fun read(s: String) = runCatching { JSONObject(s).let { TDetail(it.optString("code"), it.optJSONObject("times")) } }.getOrNull()
        val f = dir?.let { File(it, "d_${l.id}.json") }
        if (f != null && f.exists() && Kept.read(f)?.let { read(it) }?.code.isNullOrBlank()) f.setLastModified(0L)
        var part: String? = null
        val raw = cached("d_${l.id}.json", 3 * DAY) {
            val h = http("$BASE/ulasim/${l.id}/")
            val code = Regex("data-line-code=\"([^\"]*)\"").find(h)?.groupValues?.get(1)?.let { unescape(it) }.orEmpty()
            val times = Regex("<script id=\"tekulas-data\" type=\"application/json\">(.*?)</script>", RegexOption.DOT_MATCHES_ALL).find(h)?.groupValues?.get(1)
            val o = JSONObject().put("code", code).put("times", times?.let { runCatching { JSONObject(it) }.getOrNull() } ?: JSONObject()).toString()
            if (code.isBlank()) { part = o; null } else o
        } ?: part
        val d = raw?.let { read(it) }
        if (d != null && d.code.isNotBlank()) detailMem[l.id] = d else noCode[l.id] = System.currentTimeMillis() to d
        d
    }

    /** The operator refreshes its buses about every 30 s: a line is asked for at most every 8 s, all lines together at most 40 times a minute. */
    val feed = LiveFeed(share = 8_000L, perMinute = 40, parallel = 3)
    private val track = LiveTrack(StampClock())
    /** Which clock the operator writes is kept from the last time, so that the first answer can be read at once. */
    private fun clockFile() = dir?.let { File(it, "clock.txt") }
    @Volatile private var clockRead = false

    /**
     * Where the line's buses were last told to be; how old that is, LiveAge says, and why it is not newer, [feed]. One answer serves every place that shows the line.
     * It is asked for once, the way the operator's own page does it: a refusal used to be asked round in two more ways, which only made three asks of one.
     */
    suspend fun live(code: String, force: Boolean = false, aside: Boolean = false): List<Vehicle> = withContext(Dispatchers.IO) {
        if (code.isBlank()) return@withContext emptyList()
        if (!clockRead) { clockRead = true; clockFile()?.takeIf { it.exists() }?.let { f -> runCatching { track.clock.local = f.readText().trim().toBooleanStrictOrNull() } } }
        val was = track.clock.local
        feed.ask(code, force, aside) { now -> track.see(parseLive(askLive(code)) ?: throw LiveOdd(), now) }
            .also { track.clock.local.let { l -> if (l != null && l != was) runCatching { clockFile()?.writeText(l.toString()) } } }
    }

    private fun askLive(code: String): String {
        val c = URL(AJAX).openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.useCaches = false; c.connectTimeout = 8000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", UA); c.setRequestProperty("Cache-Control", "no-cache")
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
        try {
            c.outputStream.use { it.write(("action=tekulas_get_bus_locations&line_code=" + URLEncoder.encode(code, "UTF-8")).toByteArray()) }
            return LiveFeed.body(c)
        } finally { c.disconnect() }
    }

    private fun parseLive(text: String): List<LiveRaw>? = runCatching {
        val o = JSONObject(text)
        val a = o.optJSONArray("data") ?: o.optJSONObject("data")?.optJSONArray("data") ?: return null
        (0 until a.length()).mapNotNull { i ->
            val b = a.getJSONObject(i); val lat = b.optDouble("latitude"); val lon = b.optDouble("longitude")
            if (lat.isNaN() || lon.isNaN() || lat == 0.0) null
            // only where the bus is: the driver, passengers and takings the service also sends are not read
            else LiveRaw(b.optString("plate"), lat, lon, b.optDouble("direction", 0.0).toFloat(), b.optInt("speed"), StampClock.utc(b.optString("date")), known = !b.optDouble("direction").isNaN())
        }
    }.getOrNull()

    /** Every line's route (fetched six at a time the first time, then kept for two weeks). */
    suspend fun allRoutes(progress: (Int, Int) -> Unit = { _, _ -> }): List<TRoute> = coroutineScope {
        val ls = lines(); val sem = Semaphore(6); var done = 0
        ls.map { l -> async(Dispatchers.IO) { sem.withPermit { route(l) }.also { synchronized(this@Tekulas) { done++; progress(done, ls.size) } } } }.awaitAll().filterNotNull()
    }

    /** The lines kept on the phone that stop within [r] m of a point, nearest first (no network). */
    suspend fun linesAt(lat: Double, lon: Double, r: Double = 450.0): List<Pair<TLine, Double>> = withContext(Dispatchers.IO) {
        val ls = linesMem ?: run { if (dir?.let { File(it, "lines.json").exists() } == true) lines() else emptyList() }
        ls.mapNotNull { l ->
            val rt = route(l, offline = true) ?: return@mapNotNull null
            val d = (rt.go.stops + rt.back.stops).minOfOrNull { m(lat, lon, it.lat, it.lon) } ?: return@mapNotNull null
            if (d <= r) l to d else null
        }.sortedBy { it.second }
    }

    private fun now(): Calendar = Calendar.getInstance(TZ)

    /** The departures from the line's first stop on the day of [cal], in minutes after midnight. */
    fun departures(d: TDetail?, dir: Int, cal: Calendar = now()): List<Int> {
        val t = d?.times ?: return emptyList()
        val key = when (cal.get(Calendar.DAY_OF_WEEK)) { Calendar.SATURDAY -> "6"; Calendar.SUNDAY -> "7"; else -> "8" }
        val g = t.optJSONObject(if (dir == 0) "G" else "D")?.optJSONObject(key) ?: return emptyList()
        val out = ArrayList<Int>()
        g.keys().forEach { h ->
            val a = g.optJSONArray(h) ?: return@forEach
            for (i in 0 until a.length()) {
                val p = a.optString(i).split(':'); if (p.size != 2) continue
                val hh = p[0].trim().toIntOrNull(); val mm = p[1].trim().toIntOrNull()
                if (hh != null && mm != null) out += hh * 60 + mm
            }
        }
        return out.sorted()
    }

    /**
     * The next few departures of a direction from its first stop from [from] on, as "12:59". When none is left that day
     * (late at night), the first ones of the next day it runs are given, as "Tomorrow 06:10" (or the day's name).
     */
    fun nextTimes(d: TDetail?, dir: Int, n: Int = 4, from: Calendar = now()): List<String> {
        val nowMin = from.get(Calendar.HOUR_OF_DAY) * 60 + from.get(Calendar.MINUTE)
        val today = departures(d, dir, from).filter { it >= nowMin }
        if (today.isNotEmpty()) return today.take(n).map { hm(it * 60.0) }
        for (k in 1..7) {
            val c = (from.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, k) }
            val deps = departures(d, dir, c)
            if (deps.isNotEmpty()) return deps.take(n).mapIndexed { i, m -> (if (i == 0) dayName(k, c) + " " else "") + hm(m * 60.0) }
        }
        return emptyList()
    }

    /** "Tomorrow", or the weekday's name further on. */
    fun dayName(daysAhead: Int, c: Calendar): String = if (daysAhead == 1) tr("Tomorrow", "Yarın") else
        java.text.SimpleDateFormat("EEEE", if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.getDefault()).apply { timeZone = TZ }.format(c.time)

    fun hm(secOfDay: Double): String { val s = secOfDay.toInt().mod(24 * 3600); return "%02d:%02d".format(s / 3600, (s / 60) % 60) }

    /** A time in seconds after the planning day's midnight: a time on a later day says which day. */
    fun whenText(sec: Double, base: Calendar): String {
        val days = kotlin.math.floor(sec / 86400.0).toInt()
        if (days <= 0) return hm(sec)
        val c = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, days) }
        return dayName(days, c) + " " + hm(sec)
    }

    // ---------- the trip planner: walk, take a line (at a time from its timetable), maybe change once, walk ----------

    /** The walk as a short line: its metres (nothing to walk: "at the stop"). */
    private fun wtxt(w: Leg): String {
        val d = w.coords.zipWithNext { u, v -> m(u[1], u[0], v[1], v[0]) }.sum()
        return if (d < 40) tr("At the stop", "Durakta") else if (d < 1000) tr("Walk ${(d / 10).toInt() * 10} m", "${(d / 10).toInt() * 10} m yürü") else tr("Walk ${"%.1f".format(Locale.US, d / 1000)} km", "${"%.1f".format(Locale.US, d / 1000)} km yürü")
    }
    private fun walkS(metres: Double) = metres * 1.3 / 1.3          // straight metres with the street detours, at 1.3 m/s
    private fun rideS(d: TDir, i: Int, j: Int) = d.metres(i, j) / 5.0 + (j - i) * 12.0   // about 18 km/h with the stops

    private class Ride(val r: TRoute, val d: Int, val i: Int, val j: Int)
    private class Plan(val rides: List<Ride>, val wa: Double, val wb: Double, val change: Double, val cost: Double)

    /** Stops about ten minutes on foot from both ends; further ones when none is that near. */
    suspend fun plan(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: Calendar? = null): List<Route> { val t0 = at?.timeInMillis ?: System.currentTimeMillis()
        val easy = plan(fromLat, fromLon, toLat, toLon, at, 600.0)
        return if (easy.any { TripRank.near(it.facts(t0)) }) easy else (easy + plan(fromLat, fromLon, toLat, toLon, at, 1100.0)).distinctBy { IstRail.rideKey(it) + it.leaves } }

    private suspend fun plan(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, at: Calendar?, reach: Double): List<Route> = withContext(Dispatchers.IO) {
        if (m(fromLat, fromLon, toLat, toLon) < 600) return@withContext emptyList()
        val routes = allRoutes(); if (routes.isEmpty()) return@withContext emptyList()
        val plans = ArrayList<Plan>()
        class End(val r: TRoute, val d: Int, val k: Int, val w: Double)
        val starts = ArrayList<End>(); val ends = ArrayList<End>()
        for (r in routes) for (d in 0..1) {
            val st = r.dir(d).stops; if (st.size < 2) continue
            st.indices.minByOrNull { m(fromLat, fromLon, st[it].lat, st[it].lon) }?.let { k -> val w = m(fromLat, fromLon, st[k].lat, st[k].lon); if (w <= reach) starts += End(r, d, k, w) }
            st.indices.minByOrNull { m(toLat, toLon, st[it].lat, st[it].lon) }?.let { k -> val w = m(toLat, toLon, st[k].lat, st[k].lon); if (w <= reach) ends += End(r, d, k, w) }
        }
        // one line all the way
        for (s in starts) {
            val dir = s.r.dir(s.d); val st = dir.stops
            var best: Plan? = null
            for (j in s.k + 1 until st.size) {
                val wb = m(toLat, toLon, st[j].lat, st[j].lon); if (wb > reach) continue
                val c = walkS(s.w) + rideS(dir, s.k, j) + walkS(wb)
                if (best == null || c < best.cost) best = Plan(listOf(Ride(s.r, s.d, s.k, j)), s.w, wb, 0.0, c)
            }
            best?.let { plans += it }
        }
        // one change, where the two lines stop within 300 m of each other
        if (plans.size < 6) for (s in starts) for (e in ends) {
            if (s.r === e.r) continue
            val A = s.r.dir(s.d); val B = e.r.dir(e.d)
            var best: Plan? = null
            for (a in s.k + 1 until A.stops.size) for (b in 0 until e.k) {
                val w = m(A.stops[a].lat, A.stops[a].lon, B.stops[b].lat, B.stops[b].lon); if (w > 300) continue
                val c = walkS(s.w) + rideS(A, s.k, a) + walkS(w) + 420 + rideS(B, b, e.k) + walkS(e.w)
                if (best == null || c < best.cost) best = Plan(listOf(Ride(s.r, s.d, s.k, a), Ride(e.r, e.d, b, e.k)), s.w, e.w, w, c)
            }
            best?.let { plans += it }
        }
        val direct = m(fromLat, fromLon, toLat, toLon)
        val picked = plans.filter { it.cost < walkS(direct * 1.25) }.sortedBy { it.cost }
            .distinctBy { p -> p.rides.joinToString("+") { it.r.line.short } }.take(8)
        // the clock: each line is caught at its next time from the timetable (a line with no timetable: about every 15 minutes)
        // from the chosen time (or now); late at night the line is caught on the next day it runs, never "no route"
        val cal = now().apply { if (at != null) timeInMillis = at.timeInMillis }; val t0 = (cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)).toDouble()
        val dayDeps = HashMap<String, List<Int>>()
        fun depsOn(l: TLine, d: Int, day: Int): List<Int> = dayDeps.getOrPut("${l.id}/$d/$day") {
            departures(detailMem[l.id], d, (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, day) })
        }
        class Timed(val p: Plan, val board: List<Double>, val known: List<Boolean>, val arrive: Double)
        suspend fun timing(p: Plan, from: Double): Timed? {
            var t = from + walkS(p.wa); val boards = ArrayList<Double>(); val known = ArrayList<Boolean>()
            for ((n, rd) in p.rides.withIndex()) {
                if (n > 0) t += walkS(p.change) + 60
                val dir = rd.r.dir(rd.d)
                val off = rideS(dir, 0, rd.i)
                detail(rd.r.line)
                val any = (0..7).any { depsOn(rd.r.line, rd.d, it).isNotEmpty() }
                // no timetable: about every quarter of an hour, but not in the night
                val b = if (!any) (t.mod(86400.0)).let { h -> if (h in 3600.0..21600.0) t - h + 21600.0 else t + 450 } else (0..7).asSequence().flatMap { day -> depsOn(rd.r.line, rd.d, day).asSequence().map { day * 86400.0 + it * 60.0 + off } }
                    .firstOrNull { it >= t } ?: return null
                boards += b; known += any
                t = b + rideS(dir, rd.i, rd.j)
            }
            return Timed(p, boards, known, t + walkS(p.wb))
        }
        // each way at its next three departures (a line without a timetable has only the one guess)
        val timed = picked.flatMap { p ->
            val l = ArrayList<Timed>(); var from = t0
            while (l.size < 3) { val tm = timing(p, from) ?: break; l += tm; if (!tm.known[0]) break; from = tm.board[0] + 60 - walkS(p.wa) }
            l
        }.sortedBy { it.arrive }.take(12)
        timed.mapNotNull { tm -> build(tm.p, tm.board, tm.known, t0, tm.arrive, fromLat, fromLon, toLat, toLon, cal) }
    }

    private fun kindName(k: String) = if (k == "bus") tr("Bus", "Otobüs") else tr("Minibus / dolmuş", "Minibüs / dolmuş")

    private suspend fun build(p: Plan, board: List<Double>, known: List<Boolean>, t0: Double, arrive: Double,
                              fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, base: Calendar): Route? {
        fun hm(sec: Double) = whenText(sec, base)
        // the legs in order; each step belongs to the leg it starts
        val legs = ArrayList<Leg>(); val said = ArrayList<Pair<Int, RouteStep>>()
        suspend fun walk(aLat: Double, aLon: Double, bLat: Double, bLon: Double, from: String, to: String): Leg {
            val w = if (m(aLat, aLon, bLat, bLon) > 40) MapNav.walk(aLat, aLon, bLat, bLon) else null
            return Leg("walk", w?.coords ?: listOf(doubleArrayOf(aLon, aLat), doubleArrayOf(bLon, bLat)), from = from, to = to,
                seconds = w?.seconds ?: walkS(m(aLat, aLon, bLat, bLon)), walk = w?.steps.orEmpty()).also { legs += it }
        }
        fun say(text: String, lat: Double, lon: Double, type: String = "turn", voice: String = text) { said += legs.size - 1 to RouteStep(text, lat, lon, type, "", 0, voice) }
        val first = p.rides.first(); val fs = first.r.dir(first.d).stops[first.i]
        val w0 = walk(fromLat, fromLon, fs.lat, fs.lon, "", fs.name)
        if ((board.firstOrNull() ?: t0) < t0 + w0.seconds - 90) return null   // the streets are longer than the straight way: it has gone by then
        say(hm(maxOf(t0, (board.firstOrNull() ?: t0) - w0.seconds)) + " · " + wtxt(w0), fromLat, fromLon, "depart",
            voice = NavVoice.t("Walk ${NavVoice.time(w0.seconds)} to ${fs.name}", "${fs.name} durağına ${NavVoice.time(w0.seconds)} yürü"))
        var t = t0
        for ((n, rd) in p.rides.withIndex()) {
            val dir = rd.r.dir(rd.d); val a = dir.stops[rd.i]; val b = dir.stops[rd.j]
            if (n > 0) {
                val prev = p.rides[n - 1]; val ps = prev.r.dir(prev.d).stops[prev.j]
                val w = walk(ps.lat, ps.lon, a.lat, a.lon, ps.name, a.name)
                say(wtxt(w), ps.lat, ps.lon,
                    voice = NavVoice.t("Get off at ${ps.name}, walk ${NavVoice.time(w.seconds)} to ${a.name}", "${ps.name} durağında in, ${a.name} durağına ${NavVoice.time(w.seconds)} yürü"))
            }
            val l = rd.r.line; val ride = rideS(dir, rd.i, rd.j)
            val sure = if (known[n]) "" else "~"
            legs += Leg(l.kind, dir.slice(rd.i, rd.j), l.short, a.name, b.name, ride, dep = sure + hm(board[n]), arr = "~" + hm(board[n] + ride),
                headsign = dir.label.substringAfterLast('→').trim().ifBlank { dir.stops.last().name }, stops = rd.j - rd.i, stopPts = (rd.i..rd.j).map { k -> dir.stops[k].let { Triple(it.name, it.lat, it.lon) } })
            val at = sure + hm(board[n])
            val towards = dir.label.substringAfterLast('→').trim().ifBlank { dir.stops.last().name }
            say(at + " · " + tr("${kindName(l.kind)} ${l.short}", "${kindName(l.kind)} ${l.short}"), a.lat, a.lon,
                voice = NavVoice.t("Take ${NavVoice.kind(l.kind)} ${l.short} towards $towards; ${rd.j - rd.i} stops, get off at ${b.name}",
                    "${NavVoice.kind(l.kind)} ${l.short} hattına bin, $towards yönü; ${rd.j - rd.i} durak, ${b.name} durağında in"))
            t = board[n] + ride
        }
        val last = p.rides.last(); val ls = last.r.dir(last.d).stops[last.j]
        val wz = walk(ls.lat, ls.lon, toLat, toLon, ls.name, "")
        say(hm(t) + " · " + wtxt(wz), ls.lat, ls.lon,
            voice = NavVoice.t("Get off at ${ls.name}, walk ${NavVoice.time(wz.seconds)}", "${ls.name} durağında in, ${NavVoice.time(wz.seconds)} yürü"))
        val coords = ArrayList<DoubleArray>(); val start = IntArray(legs.size)
        legs.forEachIndexed { i, lg -> start[i] = coords.size; coords += lg.coords }
        val steps = said.map { (li, st) -> RouteStep(st.text, st.lat, st.lon, st.type, "", start[li.coerceIn(0, legs.size - 1)].coerceIn(0, maxOf(0, coords.size - 1)), voice = st.voice,
            leg = if (legs.getOrNull(li)?.let { it.mode != "walk" } == true) li else -1) } +
            RouteStep(hm(t + wz.seconds) + " · " + tr("You arrive", "Varış"), toLat, toLon, "arrive", "", maxOf(0, coords.size - 1))
        val metres = legs.sumOf { lg -> lg.coords.zipWithNext { u, v -> m(u[1], u[0], v[1], v[0]) }.sum() }
        // the time it takes is counted from the walk to the stop; a long wait for the first bus (at night) is not travel time
        val leave = (board.firstOrNull() ?: t0) - (legs.firstOrNull()?.seconds ?: 0.0)
        val day = (base.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        // the walks as the streets really go: both ends move with them
        return Route(coords, metres, 0.0, steps, "transit", legs).timed(day + (maxOf(t0, leave) * 1000).toLong(), day + ((t + wz.seconds) * 1000).toLong(), TZ, known.any { !it })
    }

    /** A line opened from elsewhere (a place card) for the transit panel to show. */
    @Volatile var pending: TLine? = null
}

/** The colour of each kind of line on the map and in the lists. */
/** The stops of an open line, shut: the first and the last; a tap on the arrow opens the whole chain. */
@Composable
private fun StopsChain(names: List<String>, modifier: Modifier = Modifier) {
    if (names.isEmpty()) return
    var open by remember(names.firstOrNull(), names.size) { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.Top) {
        val txt = if (open || names.size < 3) names.joinToString("  ›  ") else names.first() + "  ›  …" + names.size + "  ›  " + names.last()
        Text(txt, color = T.sub, fontSize = 11.sp, maxLines = if (open) 60 else 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).let { if (open) it.verticalScroll(rememberScrollState()) else it })
        if (names.size >= 3) PIcon(if (open) "up" else "down", T.sub, 16.dp)
    }
}

fun transitColor(kind: String): Color = when (kind) {
    "minibus", "share_taxi", "dolmus" -> Color(0xFFF59E0B)
    "subway", "light_rail", "monorail" -> Color(0xFFD7263D)
    "metrobus" -> Color(0xFF9B1C31)
    "tram" -> Color(0xFF8E44AD)
    "train" -> Color(0xFF0F766E)
    "ferry" -> Color(0xFF0891B2)
    "funicular" -> Color(0xFF6B7280)
    else -> Color(0xFF2E7DF6)
}
/** A leg's own line colour as "#RRGGBB" (from the service), else its kind's colour. */
fun legHex(l: Leg): String = l.color.trim().let { c -> if (Regex("^#?[0-9A-Fa-f]{6}$").matches(c)) (if (c.startsWith("#")) c else "#$c").uppercase() else hex(transitColor(l.mode)) }
internal fun transitHex(c: Color) = hex(c)
private fun hex(c: Color) = String.format("#%06X", 0xFFFFFF and android.graphics.Color.argb((c.alpha * 255).toInt(), (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()))

/** The line's number on its own colour. */
@Composable
fun LineBadge(short: String, kind: String, modifier: Modifier = Modifier, color: String = "", tekirdag: Boolean = false) {
    val city = if (tekirdag) CityBus.TEK_BLUE else CityBus.here
    val bg = remember(color, kind, city) { runCatching { Color(android.graphics.Color.parseColor(if (color.startsWith("#")) color else "#$color")) }.getOrNull()?.takeIf { color.isNotBlank() }
        ?: (if (kind == "bus") city?.let { Color(android.graphics.Color.parseColor(it)) } else null) ?: transitColor(kind) }
    val ink = if (bg.red * .3f + bg.green * .59f + bg.blue * .11f > .7f) Color(0xFF111111) else Color.White
    Box(modifier.widthIn(min = 34.dp).clip(RoundedCornerShape(7.dp)).background(bg).border(if (ink != Color.White) 1.dp else 0.dp, Color(0x33000000), RoundedCornerShape(7.dp)).padding(horizontal = 6.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
        Text(short, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * The colour of a city's buses, by where they are (the province, roughly): Tekirdağ turquoise-blue, İstanbul yellow, Ankara red, Adana green,
 * İzmir white. [here] is the city of the place being looked at (set from the person's place or the map), used by the line badges.
 */
object CityBus {
    const val TEK_BLUE = "#0FB5B8"
    var here: String? by androidx.compose.runtime.mutableStateOf(null)
    fun bodyAt(lat: Double, lon: Double): String? = when {
        lat in 40.80..41.60 && lon in 28.05..29.95 -> "#F5C518"      // İstanbul
        lat in 40.45..41.65 && lon in 26.50..28.35 -> TEK_BLUE      // Tekirdağ
        lat in 38.70..40.75 && lon in 31.00..33.90 -> "#D7263D"      // Ankara
        lat in 36.55..38.45 && lon in 34.75..36.35 -> "#2E9E44"      // Adana
        lat in 37.80..39.40 && lon in 26.20..28.50 -> "#F4F4F4"      // İzmir
        else -> null
    }
    fun at(lat: Double?, lon: Double?) { if (lat != null && lon != null) here = bodyAt(lat, lon) }
}

/** The transit layers of the map: a picked line, its stops and its buses (drawn under Pulse's pins). */
object TransitMap {
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    /** From this zoom on a vehicle is drawn as itself instead of its marker. */
    private const val NEAR = 16.6f
    /** From here on the marker is a bus sign, before it a dot. */
    private const val SIGN = 13f
    fun install(s: Style) {
        s.addSource(GeoJsonSource("pulse-tbus", EMPTY))
        s.addSource(GeoJsonSource("pulse-tline", EMPTY)); s.addSource(GeoJsonSource("pulse-tstops", EMPTY)); s.addSource(GeoJsonSource("pulse-tveh", EMPTY))
        val col = Expression.toColor(Expression.get("c"))
        s.addLayer(LineLayer("pulse-tline-casing", "pulse-tline").withProperties(PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(9f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineOpacity(0.85f)))
        s.addLayer(LineLayer("pulse-tline-line", "pulse-tline").withProperties(PropertyFactory.lineColor(col), PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        s.addLayer(CircleLayer("pulse-tstops-dot", "pulse-tstops").withProperties(PropertyFactory.circleColor("#FFFFFF"), PropertyFactory.circleRadius(5f),
            PropertyFactory.circleStrokeColor(col), PropertyFactory.circleStrokeWidth(2.5f)))
        s.addLayer(SymbolLayer("pulse-tstops-name", "pulse-tstops").withProperties(PropertyFactory.textField(Expression.get("n")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")), PropertyFactory.textSize(11f), PropertyFactory.textColor("#1B1B1F"),
            PropertyFactory.textHaloColor("#FFFFFF"), PropertyFactory.textHaloWidth(1.6f), PropertyFactory.textOffset(arrayOf(0f, 1.3f)),
            PropertyFactory.textOptional(true)).apply { minZoom = 14.5f })
        // the vehicles themselves in 3D at their real size, lying along their road; from further off, where they would be a few points long, their marker stands for them
        s.addLayer(org.maplibre.android.style.layers.FillExtrusionLayer("pulse-tbus-body", "pulse-tbus").withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))), PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))), PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))), PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = NEAR })
        val bmp = android.graphics.Bitmap.createBitmap(80, 80, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).apply {
            val pa = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            drawPath(android.graphics.Path().apply { moveTo(40f, 2f); lineTo(54f, 22f); lineTo(26f, 22f); close() }, pa)
        }
        s.addImage("pulse-tarrow", bmp)
        if (s.getImage("pulse-tbusicon") == null) s.addImage("pulse-tbusicon", busSign())
        // from far off a small dot; nearer the bus sign with its line's number under it; from close by the vehicle itself in 3D, or its sign where there is no model of it ("m" 0)
        s.addLayer(CircleLayer("pulse-tveh-far", "pulse-tveh").withProperties(PropertyFactory.circleColor(col),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(8, 2.5f), Expression.stop(SIGN, 6f))), PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.4f),
            PropertyFactory.circleOpacity(Expression.toNumber(Expression.get("o"))), PropertyFactory.circleStrokeOpacity(Expression.toNumber(Expression.get("o")))).apply { maxZoom = SIGN })
        for (near in listOf(false, true)) {
            val x = if (near) "2" else ""
            fun <L : org.maplibre.android.style.layers.Layer> L.stage(): L { if (near) minZoom = NEAR else { minZoom = SIGN; maxZoom = NEAR }; return this }
            val none = Expression.eq(Expression.toNumber(Expression.get("m")), Expression.literal(0))
            s.addLayer(CircleLayer("pulse-tveh-dot$x", "pulse-tveh").withProperties(PropertyFactory.circleColor(col), PropertyFactory.circleRadius(12f),
                PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.4f),
                PropertyFactory.circleOpacity(Expression.toNumber(Expression.get("o"))), PropertyFactory.circleStrokeOpacity(Expression.toNumber(Expression.get("o")))).stage().apply { if (near) setFilter(none) })
            s.addLayer(SymbolLayer("pulse-tveh-arrow$x", "pulse-tveh").withProperties(PropertyFactory.iconImage("pulse-tarrow"), PropertyFactory.iconRotate(Expression.toNumber(Expression.get("h"))),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconOpacity(Expression.toNumber(Expression.get("a")))).stage().apply { if (near) setFilter(none) })
            s.addLayer(SymbolLayer("pulse-tveh-t$x", "pulse-tveh").withProperties(PropertyFactory.iconImage("pulse-tbusicon"), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.textField(Expression.get("t")), PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(11f), PropertyFactory.textColor("#FFFFFF"),
                PropertyFactory.textHaloColor(col), PropertyFactory.textHaloWidth(2.4f), PropertyFactory.textOffset(arrayOf(0f, 2f)), PropertyFactory.textOptional(true),
                PropertyFactory.textAllowOverlap(false), PropertyFactory.textIgnorePlacement(true)).stage().apply { if (near) setFilter(none) })
        }
        // over the 3D vehicle: its line's number, in the line's colour
        s.addLayer(SymbolLayer("pulse-tveh-n", "pulse-tveh").withProperties(PropertyFactory.textField(Expression.get("t")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(14f), PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textHaloColor(col), PropertyFactory.textHaloWidth(3f),
            PropertyFactory.textOffset(arrayOf(0f, -2.2f)), PropertyFactory.textAllowOverlap(true), PropertyFactory.textIgnorePlacement(true)).apply { minZoom = NEAR; setFilter(Expression.eq(Expression.toNumber(Expression.get("m")), Expression.literal(1))) })
    }

    /** A bus from the front, white: roof, windscreen, lamps and wheels. */
    private fun busSign(): android.graphics.Bitmap {
        val b = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        c.drawRoundRect(android.graphics.RectF(11f, 8f, 37f, 37f), 6f, 6f, p); c.drawRoundRect(android.graphics.RectF(13f, 34f, 19f, 42f), 2f, 2f, p); c.drawRoundRect(android.graphics.RectF(29f, 34f, 35f, 42f), 2f, 2f, p)
        c.drawRoundRect(android.graphics.RectF(7f, 16f, 10f, 24f), 1.5f, 1.5f, p); c.drawRoundRect(android.graphics.RectF(38f, 16f, 41f, 24f), 1.5f, 1.5f, p)
        p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        c.drawRoundRect(android.graphics.RectF(14.5f, 13f, 33.5f, 26f), 2.5f, 2.5f, p); c.drawCircle(17f, 31f, 2.2f, p); c.drawCircle(31f, 31f, 2.2f, p)
        return b
    }

    private fun fc(features: List<JSONObject>) = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply { features.forEach { put(it) } }).toString()

    fun line(s: Style?, path: List<DoubleArray>, stops: List<Triple<String, Double, Double>>, color: Color) {
        val c = hex(color)
        val line = if (path.size > 1) listOf(JSONObject().put("type", "Feature").put("properties", JSONObject().put("c", c))
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", JSONArray().apply { path.forEach { put(JSONArray().put(it[0]).put(it[1])) } }))) else emptyList()
        (s?.getSource("pulse-tline") as? GeoJsonSource)?.setGeoJson(fc(line))
        (s?.getSource("pulse-tstops") as? GeoJsonSource)?.setGeoJson(fc(stops.map { MapNav.pointJson(it.second, it.third, JSONObject().put("n", it.first).put("c", c)) }))
    }

    /** A bus that is not live any more: grey, with the time it was last seen beside its line's number. */
    private const val PAST = "#8A8F98"
    fun shade(v: Tekulas.Vehicle, c: String, now: Long) = if (LiveAge.old(v, now)) PAST else c
    fun tag(v: Tekulas.Vehicle, label: String, now: Long) = if (LiveAge.old(v, now) && LiveAge.seen(v) > 0) label + " · " + LiveAge.clock(LiveAge.seen(v), now) else label
    private fun faint(v: Tekulas.Vehicle, now: Long) = if (LiveAge.old(v, now)) 0.75 else 1.0
    /** The marker's arrow is left out ("a" 0) for a vehicle nobody knows the direction of. */
    private fun mark(p: OnLine.Spot, c: String, label: String, o: Double, model: Boolean = true) =
        MapNav.pointJson(p.lat, p.lon, JSONObject().put("c", c).put("t", label).put("h", p.heading.toDouble()).put("o", o).put("a", if (p.sure) o else 0.0).put("m", if (model) 1 else 0))

    /** The live vehicles of the lines shown, on their roads: a marker each, and from close by the vehicle itself in 3D (one that is not live any more is grey, with the time it was last seen). */
    fun fleet(s: Style?, l: List<Fleet>) {
        val now = System.currentTimeMillis(); val marks = ArrayList<JSONObject>(); val boxes = ArrayList<JSONObject>()
        for (g in l) for (v in g.vehicles) {
            val p = OnLine.place(v, g.paths)
            marks += mark(p, shade(v, g.color, now), tag(v, g.label, now), faint(v, now))
            // each bus in its own city's colour (a dolmuş keeps its line's)
            boxes += VehicleShapes.features(g.kind, p, if (LiveAge.old(v, now)) PAST else if (g.kind == "bus" || g.kind == "metrobus") CityBus.bodyAt(p.lat, p.lon) ?: g.body else if (g.kind == "minibus") g.body else g.color)
        }
        (s?.getSource("pulse-tbus") as? GeoJsonSource)?.setGeoJson(fc(boxes))
        (s?.getSource("pulse-tveh") as? GeoJsonSource)?.setGeoJson(fc(marks))
    }
    fun vehicles(s: Style?, v: List<Tekulas.Vehicle>, color: Color, label: String, paths: List<List<DoubleArray>>, body: String = CityBus.TEK_BLUE, kind: String = "bus") =
        fleet(s, listOf(Fleet(v, hex(color), label, kind, paths, body)))

    /** Every bus of every line at once: one marker each on its own line's road, in its line's colour with the line's number (the 3D models stay off: there are too many). */
    fun allVehicles(s: Style?, v: List<Pair<Tekulas.TLine, Tekulas.Vehicle>>, roads: (Tekulas.TLine) -> List<List<DoubleArray>>) {
        val now = System.currentTimeMillis()
        (s?.getSource("pulse-tbus") as? GeoJsonSource)?.setGeoJson(EMPTY)
        (s?.getSource("pulse-tveh") as? GeoJsonSource)?.setGeoJson(fc(v.map { (l, b) -> mark(OnLine.place(b, roads(l)), shade(b, hex(transitColor(l.kind)), now), tag(b, l.short, now), faint(b, now), model = false) }))
    }

    fun clear(s: Style?) {
        // a newer style may already be loading (satellite picked): the old Style throws on getSource, so each one is guarded
        listOf("pulse-tline", "pulse-tstops", "pulse-tveh", "pulse-tbus").forEach { runCatching { (s?.getSource(it) as? GeoJsonSource)?.setGeoJson(EMPTY) } }
    }
}

/**
 * The transit panel over the bottom of the map: Bus / Minibus / Dolmuş, the lines nearest the map first; a line picked is drawn
 * with its stops and its buses (asked for every 10 s; live only while their own report is fresh), with its next departures and its other direction.
 */
@Composable
fun TransitSheet(map: MapLibreMap?, style: Style?, amoled: Boolean, me: Pair<Double, Double>? = null, modifier: Modifier = Modifier, onClose: () -> Unit) {
    val ctx = LocalContext.current
    remember { Tekulas.init(ctx); Iett.init(ctx); MapNav.cityDir = com.umutk.pulse.BigFiles.dir(ctx, "transit"); 0 }
    // the city whose bus colour the line badges wear: where the person is, else where the map looks
    LaunchedEffect(me) { val t = runCatching { map?.cameraPosition?.target }.getOrNull(); CityBus.at(me?.first ?: t?.latitude, me?.second ?: t?.longitude) }
    // pure black on the AMOLED look
    val bg = if (amoled) Color.Black else T.panel
    Operators.dark = amoled
    val center = remember { map?.cameraPosition?.target }
    val inTekirdag = center == null || Tekulas.inArea(center.latitude, center.longitude)
    val inIstanbul = center != null && Iett.inArea(center.latitude, center.longitude)
    // every city can be picked by hand (Tekirdağ, Istanbul, the lines on OpenStreetMap); the one the map is over opens first
    // a big city with no live feed (Adana, Ankara, İzmir...): its whole network (buses, metro, tram, dolmuş) from OpenStreetMap
    val here = center?.let { TransitCities.at(it.latitude, it.longitude) }
    var cityPick by remember { mutableStateOf(here) }
    var cLines by remember { mutableStateOf<List<MapNav.Line>?>(null) }
    var tab by remember { mutableStateOf(if (inIstanbul) "ist" else if (here != null) "city" else if (inTekirdag) "bus" else "osm") }
    var favs by remember { mutableStateOf(TransitFavs.all(ctx)) }
    // the favourites shown: one city's at a time (the city the map is over first); the other cities are a tap away
    var favGroup by remember { mutableStateOf(center?.let { TransitCities.group(it.latitude, it.longitude) } ?: "tek") }
    var pendO by remember { mutableStateOf<String?>(null) }
    var iLines by remember { mutableStateOf<List<Iett.ILine>?>(null) }
    // Istanbul's metro, Marmaray, tram, funicular and suburban rail (OpenStreetMap), listed above İETT's buses
    var iRail by remember { mutableStateOf<List<MapNav.Line>?>(null) }
    var selI by remember { mutableStateOf<Iett.ILine?>(null) }
    var q by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf<List<Tekulas.TLine>>(emptyList()) }
    var routes by remember { mutableStateOf<Map<Int, Tekulas.TRoute>>(emptyMap()) }
    var prog by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var osm by remember { mutableStateOf<List<MapNav.Line>?>(null) }
    var selT by remember { mutableStateOf<Tekulas.TLine?>(null) }
    var selO by remember { mutableStateOf<MapNav.Line?>(null) }
    var dirN by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        Tekulas.pending?.let { selT = it; Tekulas.pending = null }
        // a favourite tapped under the search box
        TransitFavs.pending?.let { f -> TransitFavs.pending = null
            favGroup = f.city
            when (f.src) {
                "i" -> { tab = "ist"; selI = Iett.ILine(f.key, f.name) }
                "o" -> { val cc = TransitCities.all.firstOrNull { it.id == f.city }; if (cc != null) { cityPick = cc; tab = "city" } else tab = if (f.city == "ist") "ist" else "osm"; pendO = f.key }
                else -> { tab = "bus"; selT = Tekulas.TLine(f.key.toIntOrNull() ?: 0, f.name) }
            } }
        lines = Tekulas.lines(); loaded = true
        if (lines.isNotEmpty()) { val all = Tekulas.allRoutes { d, n -> prog = d to n }; prog = null; routes = all.associateBy { it.line.id } }
    }
    LaunchedEffect(tab) {
        if (tab == "ist" && iLines == null) iLines = Iett.lines()
        if (tab == "ist" && iRail == null) {
            iRail = Ferries.forSheet().ifEmpty { null }
            val rail = MapNav.linesIn("ist_rail2", 40.78, 27.95, 41.62, 29.95, "subway|light_rail|tram|train|monorail|funicular|ferry")
            IstRail.init(ctx); if (Ferries.lines().isEmpty()) runCatching { IstRail.load() }
            iRail = Ferries.forSheet().let { sea -> if (sea.isEmpty()) rail else rail.filter { it.kind != "ferry" } + sea }
        }
        if ((tab == "bus" || tab == "osm") && osm == null && center != null)
            osm = MapNav.linesNear(center.latitude, center.longitude, 3000)
    }
    LaunchedEffect(tab, cityPick) {
        val cc = cityPick ?: return@LaunchedEffect
        if (tab == "city") { cLines = null; cLines = MapNav.linesIn(cc.id, cc.s, cc.w, cc.n, cc.e) }
    }
    // a starred OpenStreetMap line opens once its city's lines are in
    LaunchedEffect(pendO, cLines, osm, iRail) {
        val k = pendO ?: return@LaunchedEffect
        (cLines.orEmpty() + osm.orEmpty() + iRail.orEmpty()).firstOrNull { it.ref + "|" + it.name == k }?.let { selO = it; pendO = null }
    }
    DisposableEffect(style) { onDispose { runCatching { TransitMap.clear(style) }; runCatching { Operators.showOnStops(style, null, 1f) } } }

    val near = remember(routes, center) {
        if (center == null) emptyMap() else routes.mapValues { (_, r) -> (r.go.stops + r.back.stops).minOfOrNull { Tekulas.m(center.latitude, center.longitude, it.lat, it.lon) } ?: 1e9 }
    }
    // the camera stays where the person is (or where the map is looking): a line shows only its part within about 1.2 km, never the whole route
    fun home(zoom: Double = 15.0) {
        val m = map ?: return
        val c = me?.let { LatLng(it.first, it.second) } ?: m.cameraPosition.target ?: return
        runCatching { m.animateCamera(CameraUpdateFactory.newLatLngZoom(c, maxOf(zoom, m.cameraPosition.zoom.coerceAtMost(16.5))), 700) }
    }
    // a line far from where the map is looking (a Tekirdağ line picked over İstanbul): the map stays where it is
    fun farFrom(pts: List<DoubleArray>): Boolean { val c = center ?: return false; val p = pts.firstOrNull() ?: return false; return Tekulas.m(c.latitude, c.longitude, p[1], p[0]) > 60_000.0 }
    fun fit(pts: List<DoubleArray>) { if (!farFrom(pts)) home() }

    // a Tekulaş line: drawn, then its buses every 10 s (the operator renews them about every 30 s)
    var info by remember { mutableStateOf<Tekulas.TRoute?>(null) }
    var det by remember { mutableStateOf<Tekulas.TDetail?>(null) }
    var buses by remember { mutableStateOf<List<Tekulas.Vehicle>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var refreshN by remember { mutableIntStateOf(0) }   // the refresh button: the buses are fetched again at once
    var tracking by remember { mutableStateOf(true) }   // live tracking on or off (off: the buses are not fetched and are taken off the map)
    var allLive by remember { mutableStateOf(false) }   // every bus of every line, live, together
    var allBuses by remember { mutableStateOf<List<Tekulas.Vehicle>>(emptyList()) }
    var liveState by remember { mutableStateOf<LiveFeed.State?>(null) }   // how the last ask for the open line's (or all) buses went
    var asked by remember { mutableIntStateOf(0) }   // the last press of the refresh button that was answered
    var fitted by remember { mutableIntStateOf(-1) }   // the line the camera was fitted to: a direction change or a refresh does not zoom again
    LaunchedEffect(selT, selI) { liveState = null }
    LaunchedEffect(selT, dirN, style, tracking) {
        val l = selT ?: return@LaunchedEffect
        selI = null
        val r = Tekulas.route(l); info = r
        val d = r?.dir(dirN)?.takeIf { it.stops.size >= 2 } ?: r?.dir(1 - dirN)
        if (d != null) { TransitMap.line(style, d.path, d.stops.map { Triple(it.name, it.lat, it.lon) }, transitColor(l.kind)); if (fitted != l.id) { fitted = l.id; fit(d.path) } }
        det = Tekulas.detail(l)
        if (!tracking) { buses = emptyList(); TransitMap.vehicles(style, emptyList(), transitColor(l.kind), l.short, emptyList()); return@LaunchedEffect }
        // a steady rhythm; the refresh button asks at once. When the operator does not answer, the feed waits longer by itself and says why
        while (true) {
            val seen = refreshN
            if (det?.code.isNullOrBlank()) det = Tekulas.detail(l)
            buses = Tekulas.live(det?.code.orEmpty(), force = seen != asked); asked = seen
            liveState = det.let { d -> if (d == null) LiveFeed.State(LiveFeed.Why.DOWN) else if (d.code.isBlank()) LiveFeed.State(LiveFeed.Why.ODD) else Tekulas.feed.state(d.code) }
            TransitMap.vehicles(style, buses, transitColor(l.kind), l.short, listOfNotNull(r?.go?.path, r?.back?.path), kind = l.kind)
            val until = System.currentTimeMillis() + 10_000L
            while (System.currentTimeMillis() < until && refreshN == seen) { tick = ((until - System.currentTimeMillis() + 999) / 1000).toInt(); delay(250) }
        }
    }
    // all the buses at once: only the lines that run through the part of the map in view, a few at a time, those asked longest ago first and never faster than
    // the feed allows (every line of the province used to be asked every quarter of a minute); opening a line turns this off
    LaunchedEffect(selT, selI, selO) { if (selT != null || selI != null || selO != null) allLive = false }
    LaunchedEffect(allLive, style) {
        if (!allLive) { allBuses = emptyList(); if (selT == null && selI == null && selO == null) TransitMap.clear(style); return@LaunchedEffect }
        TransitMap.clear(style)
        val ls = Tekulas.lines()
        val idle = HashMap<Int, Int>(); val at = HashMap<Int, Long>(); val seen = HashMap<Int, List<Pair<Tekulas.TLine, Tekulas.Vehicle>>>()
        while (true) {
            // turned away: the buses stay (and grow old on the map), nothing is asked, not even a line's page
            if (Tekulas.feed.resting()) { liveState = Tekulas.feed.state("")
                TransitMap.allVehicles(style, seen.values.flatten()) { l -> routes[l.id]?.let { listOf(it.go.path, it.back.path) }.orEmpty() }; delay(5_000); continue }
            val b = runCatching { map?.projection?.visibleRegion?.latLngBounds }.getOrNull()
            fun inView(l: Tekulas.TLine): Boolean { val r = routes[l.id] ?: return false; if (b == null) return true
                return (r.go.path.asSequence() + r.back.path.asSequence()).any { it[1] in b.latitudeSouth..b.latitudeNorth && it[0] in b.longitudeWest..b.longitudeEast } }
            val now = System.currentTimeMillis()
            // a line with no bus on the road twice in a row is asked every three minutes only
            val part = withContext(Dispatchers.Default) { ls.filter { inView(it) && now - (at[it.id] ?: 0L) > if ((idle[it.id] ?: 0) < 2) 15_000L else 180_000L } }.sortedBy { at[it.id] ?: 0L }.take(3)
            coroutineScope { part.map { l -> async(Dispatchers.IO) { val c = Tekulas.detail(l)?.code.orEmpty(); Triple(l, c, runCatching { Tekulas.live(c, aside = true) }.getOrDefault(emptyList())) } }.awaitAll() }
                .forEach { (l, c, v) -> at[l.id] = System.currentTimeMillis(); if (Tekulas.feed.state(c)?.why == LiveFeed.Why.FINE) idle[l.id] = if (v.all { LiveAge.old(it, now) }) (idle[l.id] ?: 0) + 1 else 0; seen[l.id] = v.map { l to it }; liveState = Tekulas.feed.state(c) ?: liveState }
            if (part.isEmpty() && liveState == null && routes.isNotEmpty()) liveState = LiveFeed.State(LiveFeed.Why.FINE)
            val all = seen.values.flatten().sortedByDescending { it.second.told }.distinctBy { it.second.plate.ifBlank { it.second } }
            TransitMap.allVehicles(style, all) { l -> routes[l.id]?.let { listOf(it.go.path, it.back.path) }.orEmpty() }; allBuses = all.map { it.second }
            delay(if (part.isEmpty()) 3_000 else 5_500)
        }
    }
    // an Istanbul (İETT) line: its stops both ways, the planned departures and its buses live. İETT updates a bus about every
    // half minute and allows a limited number of asks an hour, so the buses are asked for every 15 s (the refresh button asks at once)
    var iNext by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(selI, dirN, style, tracking) {
        val l = selI ?: return@LaunchedEffect
        selT = null; selO = null
        buses = emptyList()
        var r = Iett.route(l); info = r
        fun way() = r?.dir(dirN)?.takeIf { it.stops.size >= 2 } ?: r?.dir(1 - dirN)
        val d = way()
        if (d != null) { TransitMap.line(style, d.path, d.stops.map { Triple(it.name, it.lat, it.lon) }, transitColor(l.kind)); if (fitted != -2) { fitted = -2; fit(d.path) } }
        // then the streets between the stops, the first time from the net
        launch { Iett.roads(l)?.let { x -> r = x; info = x; way()?.let { w -> TransitMap.line(style, w.path, w.stops.map { Triple(it.name, it.lat, it.lon) }, transitColor(l.kind)) } } }
        iNext = Iett.nextTimes(l, dirN)
        if (!tracking) { buses = emptyList(); TransitMap.vehicles(style, emptyList(), transitColor(l.kind), l.code, emptyList()); return@LaunchedEffect }
        while (true) {
            val seen = refreshN
            // an ask that fails or is limited answers nothing: the buses already shown stay, and age
            buses = Iett.live(l, force = seen != asked); asked = seen; liveState = Iett.feed.state(l.code)
            TransitMap.vehicles(style, buses, transitColor(l.kind), l.code, listOfNotNull(r?.go?.path, r?.back?.path), body = "#F5C518", kind = l.kind)
            val until = System.currentTimeMillis() + 15_000L
            while (System.currentTimeMillis() < until && refreshN == seen) { tick = ((until - System.currentTimeMillis() + 999) / 1000).toInt(); delay(250) }
        }
    }
    // an OpenStreetMap line (a dolmuş, or any line outside Tekirdağ): its stops joined up
    LaunchedEffect(selO, style) {
        if (selO != null) { selT = null; selI = null }
        val o = selO ?: return@LaunchedEffect
        val pts = Ferries.track(o) ?: o.stops.map { doubleArrayOf(it.lon, it.lat) }
        TransitMap.line(style, pts, o.stops.map { Triple(it.name, it.lat, it.lon) }, transitColor(o.kind)); TransitMap.vehicles(style, emptyList(), Color.White, "", emptyList()); fit(pts)
    }

    // at most about a third of the screen, so the map with the line and its buses stays in view; the handle opens it taller
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val dens = androidx.compose.ui.platform.LocalDensity.current.density
    // small at first, also once a line is picked; only dragging the handle up (or a tap on it) makes it taller
    var grow by remember { mutableStateOf(0f) }
    val farT = selT != null && center != null && !Tekulas.inArea(center.latitude, center.longitude)
    val open = (selT != null || selO != null || selI != null) && !farT
    LaunchedEffect(open, selT, selO, selI) { grow = 0f }
    val tall = grow > screenH * 0.12f
    // an open line has room for the second line under its buses (why nothing newer came): the stops below were cut in half by it
    val maxH = ((if (open) 0.22f * screenH + 24f else 0.42f * screenH) + grow).coerceIn(screenH * 0.16f, screenH * 0.82f)
    val dragH = androidx.compose.foundation.gestures.rememberDraggableState { d -> grow = (grow - d / dens).coerceIn(-screenH * 0.1f, screenH * 0.6f) }
    Column(modifier.fillMaxWidth().heightIn(max = maxH.dp)
        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(bg)
        .clickable(remember { MutableInteractionSource() }, null) {}.navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(22.dp).draggable(dragH, androidx.compose.foundation.gestures.Orientation.Vertical)
            .clickable { grow = if (tall) 0f else screenH * 0.45f }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(T.sub.copy(alpha = .45f)))
        }
        val t = selT; val o = selO; val il = selI
        // the open line as a favourite (Tekulaş or İETT)
        val fav = when {
            t != null -> TransitFavs.Fav("t", t.id.toString(), t.short, t.name, t.kind)
            il != null -> TransitFavs.Fav("i", il.code, il.code, il.name, il.kind)
            o != null -> TransitFavs.Fav("o", o.ref + "|" + o.name, o.ref.ifBlank { "•" }, o.name.ifBlank { o.ref }, o.kind,
                if (tab == "city") cityPick?.id ?: "" else if (tab == "ist") "ist" else o.stops.firstOrNull()?.let { TransitCities.group(it.lat, it.lon) } ?: "")
            else -> null
        }
        // the open line's operator: its mark beside the line's number and on each of its stops on the map
        val lineOp = when {
            t != null -> Operators.byId("tekulas")
            il != null -> Operators.of("", il.kind, "ist")
            o != null -> Operators.of(o.operator, o.kind, if (tab == "city") cityPick?.id.orEmpty() else o.stops.firstOrNull()?.let { TransitCities.group(it.lat, it.lon) }.orEmpty())
            else -> null
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (t != null || o != null || il != null) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { selT = null; selO = null; selI = null; dirN = 0; buses = emptyList(); TransitMap.clear(style) }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 20.dp) }
            else BusGlyph(size = 24.dp)
            Spacer(Modifier.size(8.dp))
            when {
                t != null -> { LineBadge(t.short, t.kind, tekirdag = true); Spacer(Modifier.size(6.dp)); Operators.Mark(lineOp); Spacer(Modifier.size(8.dp)); Text(t.name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)) }
                o != null -> { LineBadge(o.ref.ifBlank { if (o.kind == "ferry") tr("Ferry", "Vapur") else "•" }, o.kind); Spacer(Modifier.size(6.dp)); Operators.Mark(lineOp); Spacer(Modifier.size(8.dp)); Text(o.name.ifBlank { o.ref }, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)) }
                il != null -> { LineBadge(il.code, il.kind); Spacer(Modifier.size(6.dp)); Operators.Mark(lineOp); Spacer(Modifier.size(8.dp)); Text(il.name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)) }
                else -> Text(tr("Transit", "Toplu taşıma"), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            if (fav != null) { val on = favs.any { it.src == fav.src && it.key == fav.key }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { TransitFavs.toggle(ctx, fav); favs = TransitFavs.all(ctx) }, contentAlignment = Alignment.Center) {
                    PIcon("star", if (on) Color(0xFFF5B301) else T.sub, 20.dp) } }
            // a line is open: refresh its buses now (in place of the location button); the list: back to where the person is
            if (t != null || il != null) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { if (!tracking) tracking = true; refreshN++ }, contentAlignment = Alignment.Center) { PIcon("refresh", T.accent, 20.dp) }
            else Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { home() }, contentAlignment = Alignment.Center) { PIcon("location", T.accent, 20.dp) }
            // every bus of every line, live at once (Tekirdağ)
            if (t == null && o == null && il == null && inTekirdag) {
                Box(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (allLive) T.accent.copy(alpha = .2f) else Color.Transparent).clickable { allLive = !allLive }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BusGlyph(size = 20.dp)
                        if (allLive && allBuses.isNotEmpty()) Text("${allBuses.size}", color = T.text, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            if (t != null || il != null) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { tracking = !tracking }, contentAlignment = Alignment.Center) { PIcon(if (tracking) "pause" else "play", if (tracking) T.text else T.sub, 20.dp) }
            if (t != null) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable {
                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.tekulas.com.tr/ulasim/${t.id}/")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }, contentAlignment = Alignment.Center) { PIcon("globe", T.sub, 18.dp) }
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { TransitMap.clear(style); onClose() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 18.dp) }
        }

        if (il != null) {
            val r = info; val d = r?.dir(dirN)
            if (r != null && r.back.stops.size >= 2 && r.go.stops.size >= 2) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { dirN = 1 - dirN }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("sort", T.accent, 18.dp); Spacer(Modifier.size(8.dp))
                Text(d?.label.orEmpty(), color = T.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("stopwatch", T.sub, 16.dp); Spacer(Modifier.size(6.dp))
                Text(when { iNext == null -> "…"; iNext!!.isEmpty() -> tr("No timetable for this line", "Bu hattın sefer saatleri yok"); else -> iNext!!.joinToString("  ·  ") },
                    color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LiveRow(buses, liveState, "İETT", T.text, T.sub, if (tracking) tick else -1)
            if (d != null) StopsChain(d.stops.map { it.name }, Modifier.weight(1f, fill = false))
            else if (info == null) Text("…", color = T.sub, fontSize = 12.sp)
            return@Column
        }
        if (t != null) {
            val r = info; val d = r?.dir(dirN)
            if (r != null && r.back.stops.size >= 2 && r.go.stops.size >= 2) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { dirN = 1 - dirN }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("sort", T.accent, 18.dp); Spacer(Modifier.size(8.dp))
                Text(d?.label?.ifBlank { null } ?: (d?.stops?.firstOrNull()?.name.orEmpty() + " → " + d?.stops?.lastOrNull()?.name.orEmpty()), color = T.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val next = remember(det, dirN) { Tekulas.nextTimes(det, dirN, 5) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("stopwatch", T.sub, 16.dp); Spacer(Modifier.size(6.dp))
                Text(when { det == null -> "…"; next.isEmpty() -> tr("No timetable for this line", "Bu hattın sefer saatleri yok"); else -> next.joinToString("  ·  ") },
                    color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LiveRow(buses, liveState, "Tekulaş", T.text, T.sub, if (tracking) tick else -1)
            if (d != null) StopsChain(d.stops.map { it.name }, Modifier.weight(1f, fill = false))
            return@Column
        }
        if (o != null) {
            Text(o.stops.joinToString("  ›  ") { it.name.ifBlank { "•" } }, color = T.sub, fontSize = 12.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (o.operator.isNotBlank()) Text(o.operator, color = T.sub, fontSize = 12.sp)
            // the sailing times are the operator's own
            if (o.kind == "ferry" && tab == "ist") Row(Modifier.clip(RoundedCornerShape(10.dp)).background(T.accent.copy(alpha = .16f)).clickable {
                runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(Ferries.site(o.operator.substringBefore(',')))).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("stopwatch", T.accent, 16.dp); Spacer(Modifier.size(8.dp)); Text(tr("Sailing times", "Sefer saatleri"), color = T.text, fontSize = 13.sp)
            }
            return@Column
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // the city the map is over comes first; the others can always be picked
            // İstanbul: İETT's buses and minibuses; Tekirdağ: its name; a city with its own picture (Adana's kebab, İzmir's clock tower): the picture alone
            // each city with its transit operator's mark (a name on its colour) and the city's name
            val ist = @Composable { CityChip(tab == "ist", amoled, { Operators.Mark(Operators.byId("iett")) }, tr("Istanbul", "İstanbul")) { tab = "ist" } }
            // every big city can be picked (Adana, Ankara, İzmir...): the one the map is over first
            val cityChip = @Composable { (listOfNotNull(here) + TransitCities.all.filter { it.id != here?.id }).forEach { cc ->
                val on = tab == "city" && cityPick?.id == cc.id
                val op = Operators.of("", "bus", cc.id)
                CityChip(on, amoled, { Operators.Mark(op) }, tr(cc.en, cc.tr)) { cityPick = cc; tab = "city" } } }
            val tek = @Composable { CityChip(tab == "bus", amoled, { Operators.Mark(Operators.byId("tekulas")) }, "Tekirdağ") { tab = "bus" } }
            if (inIstanbul) ist()
            if (here != null) cityChip()
            if (inTekirdag) tek()
            if (!inIstanbul) ist()
            if (here == null) cityChip()
            if (!inTekirdag) tek()
            CityChip(tab == "osm", amoled, { PIcon("location", T.text, 18.dp) }, tr("Nearby", "Yakın")) { tab = "osm" }
        }
        if (allLive) LiveRow(allBuses, liveState, "Tekulaş", T.text, T.sub, -1)
        // the starred lines are under the search box at the top; the sheet keeps its room for the list (they still come first in it)
        PField(q, { q = it }, tr("Line or stop", "Hat veya durak"), Modifier.fillMaxWidth())
        prog?.let { (d, n) -> Text(tr("Getting the lines $d/$n", "Hatlar alınıyor $d/$n"), color = T.sub, fontSize = 12.sp) }
        val ql = q.trim().lowercase(Locale("tr", "TR"))
        if (tab == "ist") {
            val all = iLines
            val shown = all.orEmpty().filter { ql.isEmpty() || (it.code + " " + it.name).lowercase(Locale("tr", "TR")).contains(ql) }
                .sortedBy { l -> if (favs.any { it.src == "i" && it.key == l.code }) 0 else 1 }
            when {
                all == null -> Text("…", color = T.sub, fontSize = 13.sp)
                all.isEmpty() -> Text(tr("İETT's lines could not be fetched.", "İETT hatları alınamadı."), color = T.sub, fontSize = 13.sp)
            }
            val railShown = iRail.orEmpty().filter { ql.isEmpty() || (it.ref + " " + it.name).lowercase(Locale("tr", "TR")).contains(ql) || it.stops.any { s -> s.name.lowercase(Locale("tr", "TR")).contains(ql) } }
                .distinctBy { it.ref + "|" + it.name }
                .sortedWith(compareBy({ listOf("subway", "light_rail", "monorail", "train", "tram", "funicular", "ferry").indexOf(it.kind).let { i -> if (i < 0) 99 else i } }, { it.ref.filter(Char::isDigit).toIntOrNull() ?: 9999 }, { it.ref }))
            // buses come first: the rail lines are on the map already (and are tapped there); a search looks through all of them
            var sort by remember { mutableStateOf("bus") }
            if (ql.isEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.umutk.pulse.PChip(sort == "bus", tr("Bus", "Otobüs")) { sort = "bus" }
                com.umutk.pulse.PChip(sort == "ferry", tr("Ferry", "Vapur")) { sort = "ferry" }
                com.umutk.pulse.PChip(sort == "rail", tr("Metro and tram", "Metro ve tramvay")) { sort = "rail" }
            }
            val buses = if (ql.isNotEmpty() || sort == "bus") shown else emptyList()
            val others = if (ql.isNotEmpty()) railShown.sortedBy { if (it.kind == "ferry") 0 else 1 } else railShown.filter { sort != "bus" && (it.kind == "ferry") == (sort == "ferry") }
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(buses, key = { it.code }) { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { dirN = 0; selI = l }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineBadge(l.code, l.kind); Spacer(Modifier.size(6.dp)); Operators.Mark(Operators.of("", l.kind, "ist")); Spacer(Modifier.size(8.dp))
                        Text(l.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (favs.any { it.src == "i" && it.key == l.code }) PIcon("star", Color(0xFFF5B301), 14.dp)
                    }
                }
                items(others) { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { selO = l }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineBadge(l.ref.ifBlank { if (l.kind == "ferry") tr("Ferry", "Vapur") else "•" }, l.kind); Spacer(Modifier.size(6.dp)); Operators.Mark(Operators.of(l.operator, l.kind, "ist")); Spacer(Modifier.size(8.dp))
                        Text(l.name.ifBlank { l.ref }, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (favs.any { it.src == "o" && it.key == l.ref + "|" + l.name }) PIcon("star", Color(0xFFF5B301), 14.dp)
                    }
                }
            }
        } else if (tab == "bus") {
            // buses, minibuses and dolmuş lines in one list, nearest first
            val shown = lines.filter { l ->
                ql.isEmpty() || l.name.lowercase(Locale("tr", "TR")).contains(ql) ||
                    routes[l.id]?.let { r -> (r.go.stops + r.back.stops).any { it.name.lowercase(Locale("tr", "TR")).contains(ql) } } == true
            }.sortedWith(compareBy({ l -> if (favs.any { it.src == "t" && it.key == l.id.toString() }) 0 else 1 }, { near[it.id] ?: 1e9 }))
            if (loaded && lines.isEmpty()) Text(tr("The lines could not be fetched.", "Hatlar alınamadı."), color = T.sub, fontSize = 13.sp)
            val extra = osm.orEmpty().filter { it.kind == "share_taxi" || it.kind == "minibus" }
                .filter { ql.isEmpty() || (it.ref + " " + it.name).lowercase(Locale("tr", "TR")).contains(ql) }.distinctBy { it.ref + "|" + it.name }
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(extra) { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { selO = l }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineBadge(l.ref.ifBlank { if (l.kind == "ferry") tr("Ferry", "Vapur") else "•" }, l.kind); Spacer(Modifier.size(10.dp))
                        Text(l.name.ifBlank { l.ref }, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
                items(shown, key = { it.id }) { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { dirN = 0; selT = l }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineBadge(l.short, l.kind, tekirdag = true); Spacer(Modifier.size(6.dp)); Operators.Mark(Operators.byId("tekulas")); Spacer(Modifier.size(8.dp))
                        Text(l.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        near[l.id]?.takeIf { it < 1e8 }?.let { Text(MapNav.distText(it), color = T.sub, fontSize = 12.sp) }
                    }
                }
            }
        } else {
            val list = if (tab == "city") cLines else osm
            // buses by number first, then the ferries, then the rail lines (those are on the map already)
            val order = listOf("bus", "trolleybus", "share_taxi", "minibus", "ferry", "subway", "light_rail", "monorail", "tram", "train", "funicular")
            val shown = list.orEmpty()
                .filter { ql.isEmpty() || (it.ref + " " + it.name).lowercase(Locale("tr", "TR")).contains(ql) || it.stops.any { s -> s.name.lowercase(Locale("tr", "TR")).contains(ql) } }
                .distinctBy { it.ref + "|" + it.name }
                .sortedWith(compareBy({ order.indexOf(it.kind).let { i -> if (i < 0) 99 else i } }, { it.ref.filter(Char::isDigit).toIntOrNull() ?: 9999 }, { it.ref }))
            when {
                list == null -> Text(if (tab == "city") tr("Getting the lines…", "Hatlar alınıyor…") else "…", color = T.sub, fontSize = 13.sp)
                shown.isEmpty() && tab == "city" -> Text(tr("The lines could not be fetched.", "Hatlar alınamadı."), color = T.sub, fontSize = 13.sp)
                shown.isEmpty() -> Text(tr("No dolmuş line on OpenStreetMap here.", "Burada OpenStreetMap'te dolmuş hattı yok."), color = T.sub, fontSize = 13.sp)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                items(shown) { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { selO = l }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        LineBadge(l.ref.ifBlank { if (l.kind == "ferry") tr("Ferry", "Vapur") else "•" }, l.kind); Spacer(Modifier.size(6.dp))
                        Operators.Mark(Operators.of(l.operator, l.kind, if (tab == "city") cityPick?.id.orEmpty() else center?.let { TransitCities.group(it.latitude, it.longitude) }.orEmpty())); Spacer(Modifier.size(8.dp))
                        Text(l.name.ifBlank { l.ref }, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** One city in the transit sheet's row: its picture, its name, or both, on a small pill (the open one in the accent). */
@Composable
private fun CityChip(on: Boolean, amoled: Boolean, icon: (@Composable () -> Unit)?, label: String?, click: () -> Unit) {
    val bg = if (on) T.accent.copy(alpha = .22f) else if (amoled) Color.White.copy(alpha = .08f) else T.text.copy(alpha = .07f)
    Box(Modifier.heightIn(min = 40.dp).clickable(onClick = click), contentAlignment = Alignment.Center) {
        Row(Modifier.clip(RoundedCornerShape(50)).background(bg)
            .border(1.dp, if (on) T.accent else Color.Transparent, RoundedCornerShape(50))
            .padding(horizontal = if (label == null) 10.dp else 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.invoke()
            if (icon != null && label != null) Spacer(Modifier.size(6.dp))
            if (label != null) Text(label, color = T.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}
