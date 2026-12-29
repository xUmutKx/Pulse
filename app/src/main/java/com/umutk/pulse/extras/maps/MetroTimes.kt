package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * When the trains leave a station: İstanbul's metros, trams, funiculars and cable cars from Metro İstanbul's own timetable (İBB Açık Veri, no key),
 * Marmaray from [MarmarayTimes]. Where that service does not answer: the departures of the ends of each line as seferleri.net lists them (working days,
 * Saturday, Sunday), carried on to the station by the way there; M11 from its first and last trains and its interval.
 */
internal object MetroTimes {
    private const val BASE = "https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2"
    /** A station of one line as the timetable knows it. */
    class St(val id: Int, val lineId: Int, val line: String, val name: String, val lat: Double, val lon: Double)
    /** One way from a station: where to, and its trains (minutes of the service day, past midnight over 1440). [about]: worked out from the end of the line. */
    class Way(val id: Int, val toward: String, val trains: List<MarmarayTimes.Train>, val about: Boolean = false)
    /** A line at the chosen place, on the map at [name]; Marmaray's station is [mar]. */
    class Here(val ref: String, val kind: String, val colour: Color, val name: String, val lat: Double, val lon: Double, val mar: Int = -1)

    // ---------------------------------------------------------------- the service
    private val gate = Mutex()
    /** One question at a time; the gateway answers 503 when many come at once, then it is asked twice more. */
    private suspend fun ask(path: String, body: JSONObject?): Any? = gate.withLock { withContext(Dispatchers.IO) {
        for (k in 0..2) { val con = URL("$BASE/$path").openConnection() as HttpURLConnection
            try { con.connectTimeout = 12_000; con.readTimeout = 25_000; con.setRequestProperty("Accept", "application/json"); con.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)")
                if (body != null) { con.requestMethod = "POST"; con.doOutput = true; con.setRequestProperty("Content-Type", "application/json; charset=utf-8"); con.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) } }
                val code = con.responseCode
                if (code == 200) { val j = JSONObject(con.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }); return@withContext if (j.optBoolean("Success", true)) j.opt("Data") else null }
                if (code != 503 && code != 429 || k == 2) throw java.io.IOException("HTTP $code")
            } finally { con.disconnect() }
            delay(2_000L * (k + 1)) }
        null } }

    @Volatile private var known: List<St>? = null
    private fun read(a: JSONArray) = (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { x -> val d = x.optJSONObject("DetailInfo") ?: return@mapNotNull null
        val la = d.optString("Latitude").replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null; val lo = d.optString("Longitude").replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
        if (x.optInt("Id", -1) < 0 || x.optInt("LineId", -1) < 0) null else St(x.optInt("Id"), x.optInt("LineId"), x.optString("LineName"), x.optString("Description").ifBlank { x.optString("Name") }, la, lo) }
    /** Every station, kept for a month. */
    private suspend fun stations(c: Context): List<St> { known?.let { return it }
        val f = File(c.filesDir, "rail/metro-stations.json"); val old = withContext(Dispatchers.IO) { runCatching { read(JSONArray(f.readText())) }.getOrDefault(emptyList()) }
        if (old.size > 50 && System.currentTimeMillis() - f.lastModified() < 30 * 86_400_000L) { known = old; return old }
        val a = try { ask("GetStations", null) as? JSONArray } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
        val now = a?.let { read(it) }.orEmpty()
        if (now.size > 50) { withContext(Dispatchers.IO) { runCatching { f.parentFile?.mkdirs(); f.writeText(a.toString()) } }; known = now; return now }
        return old }

    private val CLOCK = Regex("^\\s*(\\d{1,2}):(\\d{2})")
    /** The "HH:MM"s of an answer as minutes of the service day, in order. */
    fun times(l: List<String>): List<Int> = l.mapNotNull { s -> CLOCK.find(s)?.let { it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() } }.map { if (it < 240) it + 1440 else it }.distinct().sorted()
    private fun timesOf(d: Any?): List<Int> { val row = (if (d is JSONArray) d.optJSONObject(0) else d as? JSONObject) ?: return emptyList(); val i = row.opt("TimeInfos")
        val t = (if (i is JSONArray) i.optJSONObject(0) else i as? JSONObject)?.optJSONArray("Times") ?: return emptyList(); return times((0 until t.length()).map { t.optString(it) }) }

    private val kept = java.util.concurrent.ConcurrentHashMap<String, List<Way>>()
    /** The service day the timetable is of: before four in the morning it is still the day before. */
    private fun day(): String { val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Istanbul")); c.add(java.util.Calendar.HOUR_OF_DAY, -4); return "%04d%02d%02d".format(java.util.Locale.US, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH)) }
    /** Both ways from a station with the day's trains; null when nobody answered. Kept on the phone for the day, so it opens at once and without a network. */
    private suspend fun ways(c: Context, s: St): List<Way>? { val key = day() + "-" + s.id; kept[key]?.let { return it }
        val dir = File(c.filesDir, "rail/times"); val f = File(dir, "$key.txt")
        withContext(Dispatchers.IO) { runCatching { f.readLines().map { val p = it.split('|'); Way(p[0].toInt(), p[1], p[2].split(',').filter { t -> t.isNotBlank() }.map { t -> MarmarayTimes.Train(t.toInt(), null) }) } }.getOrNull() }?.takeIf { it.isNotEmpty() }?.let { kept[key] = it; return it }
        val got = try {
            val d = ask("GetDirectionsByLineIdAndStationId", JSONObject().put("lineId", s.lineId).put("stationId", s.id)) as? JSONArray ?: return null
            (0 until d.length()).mapNotNull { d.optJSONObject(it) }.mapNotNull { x -> val id = x.optInt("DirectionId", -1); val to = x.optString("DirectionName").substringAfterLast(">").trim(); if (id < 0) return@mapNotNull null
                // at the end of a line the way that would go on has no trains
                val t = timesOf(ask("GetTimeTable", JSONObject().put("boardingStationId", s.id).put("directionId", id))); if (t.isEmpty()) null else Way(id, to, t.map { MarmarayTimes.Train(it, null) }) }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { return null }
        if (got.isNotEmpty()) { kept[key] = got; withContext(Dispatchers.IO) { runCatching { dir.mkdirs(); dir.listFiles()?.filter { !it.name.startsWith(day()) }?.forEach { it.delete() }
            f.writeText(got.joinToString("\n") { w -> w.id.toString() + "|" + w.toward.replace('|', ' ') + "|" + w.trains.joinToString(",") { it.at.toString() } }) } } }
        return got }

    // ---------------------------------------------------------------- the second source: what leaves the ends of the lines
    /** Departures from one end of a line: [days] working days, Saturday, Sunday. */
    class End(val from: String, val to: String, val days: List<List<Int>>)
    private val TABLE = Regex("<h3 class=\"saat-bas\">(.*?)<small>(.*?)</small>.*?<table[^>]*>(.*?)</table>", RegexOption.DOT_MATCHES_ALL); private val DAY = Regex("data-gun=\"(\\w)\""); private val ROW = Regex("<tr>(.*?)</tr>", RegexOption.DOT_MATCHES_ALL); private val CELL = Regex("<td[^>]*>(.*?)</td>", RegexOption.DOT_MATCHES_ALL); private val HM = Regex("\\d\\d:\\d\\d")
    /** The tables of a line's page. */
    fun ends(page: String): List<End> = TABLE.findAll(page).mapNotNull { m -> val at = DAY.findAll(m.groupValues[3]).map { it.groupValues[1] }.toList(); val got = List(3) { ArrayList<String>() }
        for (w in ROW.findAll(m.groupValues[3])) CELL.findAll(w.groupValues[1]).forEachIndexed { i, q -> val k = "ICP".indexOf(at.getOrNull(i) ?: "-"); if (k >= 0) HM.findAll(q.groupValues[1]).forEach { got[k] += it.value } }
        val from = m.groupValues[1].replace("KALKIŞ", "").trim(); val to = m.groupValues[2].replace("→", "").replace("&rarr;", "").trim()
        if (from.isEmpty() || to.isEmpty() || got.all { it.isEmpty() }) null else End(from, to, got.map { times(it) }) }.toList()
    private val pages = java.util.concurrent.ConcurrentHashMap<String, List<End>>()
    private suspend fun table(c: Context, ref: String): List<End> { val r = ref.uppercase(java.util.Locale.ROOT).let { if (it == "M1") "M1A" else it }; if (!Regex("M\\d+[AB]?|T\\d+").matches(r)) return emptyList(); pages[r]?.let { return it }
        return withContext(Dispatchers.IO) { val f = File(c.filesDir, "rail/ends-$r.txt")
            val old = runCatching { f.readLines().map { val p = it.split('|'); End(p[0], p[1], p.subList(2, 5).map { d -> d.split(',').filter { t -> t.isNotEmpty() }.map { t -> t.toInt() } }) } }.getOrDefault(emptyList())
            if (old.isNotEmpty() && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) { pages[r] = old; return@withContext old }
            val now = runCatching { val con = URL(if (r[0] == 'T') "https://tramvay.seferleri.net/istanbul/${r.lowercase(java.util.Locale.ROOT)}" else "https://metro.seferleri.net/${r.lowercase(java.util.Locale.ROOT)}").openConnection() as HttpURLConnection
                try { con.connectTimeout = 10_000; con.readTimeout = 20_000; con.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)"); if (con.responseCode == 200) ends(con.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }) else emptyList() } finally { con.disconnect() } }.getOrDefault(emptyList())
            if (now.isNotEmpty()) { runCatching { f.parentFile?.mkdirs(); f.writeText(now.joinToString("\n") { e -> e.from.replace('|', ' ') + "|" + e.to.replace('|', ' ') + "|" + e.days.joinToString("|") { it.joinToString(",") } }) }; pages[r] = now; now } else old } }
    /** Working day 0, Saturday 1, Sunday 2: of the service day, and of the one after it. */
    private fun dayOf(next: Int): Int { val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Istanbul")); c.add(java.util.Calendar.HOUR_OF_DAY, -4 + 24 * next); return when (c.get(java.util.Calendar.DAY_OF_WEEK)) { java.util.Calendar.SATURDAY -> 1; java.util.Calendar.SUNDAY -> 2; else -> 0 } }
    /** The trains at a station by when they leave the end of the line, today's and tomorrow's. */
    private suspend fun plan(c: Context, h: Here): List<Way> {
        fun way(i: Int, d: Tekulas.TDir, start: Int, today: List<Int>, tomorrow: List<Int>): Way? { val k = at(d, h.lat, h.lon); if (k == d.stops.lastIndex || Tekulas.m(h.lat, h.lon, d.stops[k].lat, d.stops[k].lon) > 500) return null
            val off = if (k >= start) ride(h, d, start, k) else -ride(h, d, k, start); return Way(i, d.stops.last().name, (today.map { it + off } + tomorrow.map { it + off + 1440 }).map { MarmarayTimes.Train(it, null) }, true) }
        if (h.ref.equals("M11", true)) { val l = lineOf("M11") ?: return emptyList()
            // its first and last trains at the airport, a quarter of an hour apart (marmaray.istanbul)
            return l.dirs.distinctBy { key(it.stops.last().name) }.mapIndexedNotNull { i, d -> val s = d.stops.indices.firstOrNull { key(d.stops[it].name).startsWith("istanbulhavaliman") } ?: return@mapIndexedNotNull null
                val t = if (key(d.stops.last().name).startsWith("gayrettepe")) (370..1461 step 15).toList() else (374..1469 step 15).toList(); way(i, d, s, t, t) } }
        // the funicular of Taksim runs every five minutes from six to midnight, by its operator's page
        if (h.ref.equals("F1", true)) { val l = lineOf("F1") ?: return emptyList(); val t = (360..1440 step 5).toList(); return l.dirs.distinctBy { key(it.stops.last().name) }.mapIndexedNotNull { i, d -> way(i, d, 0, t, t) } }
        return table(c, h.ref).mapIndexedNotNull { i, e -> val d = track(h, e.to) ?: return@mapIndexedNotNull null; val f = key(e.from)
            val s = d.stops.indices.firstOrNull { val q = key(d.stops[it].name); q.isNotEmpty() && f.isNotEmpty() && (q.startsWith(f) || f.startsWith(q)) } ?: 0
            way(i, d, s, e.days[dayOf(0)], e.days[dayOf(1)]) } }

    // ---------------------------------------------------------------- which lines stop here
    private val RAIL = setOf("subway", "tram", "funicular", "light_rail", "marmaray")
    private fun colour(s: String, kind: String) = runCatching { Color(android.graphics.Color.parseColor(s)) }.getOrNull() ?: transitColor(kind)
    private fun key(s: String) = TrAddress.fold(s).replace(Regex("\\b(metro|tramvay|marmaray|istasyonu|istasyon|duragi|durak|station)\\b"), "").replace(" ", "")
    /** The map's own line of that name; the timetable's M1A may be the map's M1. */
    private fun lineOf(ref: String): IstRail.RLine? { val l = IstRail.lines().filter { it.kind in RAIL }; return l.firstOrNull { it.ref.equals(ref, true) } ?: l.firstOrNull { ref.trimEnd('A', 'B').equals(it.ref, true) } }
    private fun same(a: String, b: String): Boolean { val x = key(a); val y = key(b); return x.isNotEmpty() && y.isNotEmpty() && (x.startsWith(y) || y.startsWith(x)) }
    /** The lines at a place, or none when it is no station: the station itself was tapped, or a place bearing its name. */
    private fun here(p: Place): List<Here> {
        if (!IstRail.inArea(p.lat, p.lon)) return emptyList(); val out = ArrayList<Here>()
        val on = IstRail.stationNear(p.lat, p.lon, 260.0)?.takeIf { s -> Tekulas.m(p.lat, p.lon, s.lat, s.lon) < 25 || same(s.name, p.name) }; val mar = MarmarayTimes.of(p)
        for (l in on?.lines.orEmpty()) if (on != null && l.kind in RAIL && l.kind != "marmaray" && l.ref.isNotBlank() && !l.ref.equals("B1", true) && out.none { it.ref.equals(l.ref, true) }) out += Here(l.ref, l.kind, colour(l.color, l.kind), on.name, on.lat, on.lon)
        if (mar >= 0) out += Here("Marmaray", "marmaray", colour(IstRail.MARMARAY_COLOR, "marmaray"), p.name, p.lat, p.lon, mar)
        return out }
    /** The timetable's own station for a line here. */
    private suspend fun station(c: Context, h: Here): St? = stations(c).filter { it.line.equals(h.ref, true) || it.line.trimEnd('A', 'B').equals(h.ref, true) }.map { it to Tekulas.m(h.lat, h.lon, it.lat, it.lon) }
        .filter { (s, d) -> d < 160 || d < 450 && same(s.name, h.name) }.minByOrNull { it.second }?.first

    /** The stops of a line in the order a train to [toward] meets them. */
    private fun track(h: Here, toward: String): Tekulas.TDir? { val l = (if (h.kind == "marmaray") IstRail.lines().firstOrNull { it.kind == "marmaray" } else lineOf(h.ref)) ?: return null; val t = key(toward)
        fun hit(n: String): Boolean { val k = key(n); return k.isNotEmpty() && t.isNotEmpty() && (k.startsWith(t) || t.startsWith(k)) }
        return l.dirs.filter { d -> hit(d.stops.last().name) }.maxByOrNull { it.stops.size } ?: l.dirs.filter { d -> !hit(d.stops.first().name) }.maxByOrNull { d -> d.stops.indexOfLast { hit(it.name) } }?.takeIf { d -> d.stops.any { hit(it.name) } } }
    private fun at(d: Tekulas.TDir, lat: Double, lon: Double) = d.stops.indices.minByOrNull { Tekulas.m(lat, lon, d.stops[it].lat, d.stops[it].lon) } ?: 0
    /** Minutes from stop [i] to stop [j]: Marmaray's from its own table, the others' by the track's length and a halt at each stop. */
    private fun ride(h: Here, d: Tekulas.TDir, i: Int, j: Int): Int { if (i == j) return 0
        if (h.kind == "marmaray") { val r = MarmarayTimes.rows; val a = MarmarayTimes.nearest(d.stops[i].lat, d.stops[i].lon); val b = MarmarayTimes.nearest(d.stops[j].lat, d.stops[j].lon); val east = b > a
            fun last(k: Int): Int = if (east) { if (k == r.lastIndex) r[k - 1].g1 + 4 else r[k].g1 } else { if (k == 0) r[1].h1 + 3 else r[k].h1 }
            return (last(b) - last(a)).coerceAtLeast(1) }
        val v = when (h.kind) { "tram" -> 6.0; "funicular" -> 5.0; "subway" -> 12.0; else -> 14.0 }; return Math.round((d.metres(i, j) / v + (j - i) * 28.0) / 60.0).toInt().coerceAtLeast(1) }

    // ---------------------------------------------------------------- my direction
    private var spot: Pair<Double, Double>? = null; private var before: Pair<Double, Double>? = null
    /** Where I am now; where I was is kept once I have moved on some way. */
    private fun moved(p: Pair<Double, Double>) { val s = spot; if (s == null) { spot = p; return }; if (Tekulas.m(s.first, s.second, p.first, p.second) > 500) { before = s; spot = p } }
    /** Whether a train this way goes where I am going: on from me to the station that is open, or on the way I have come. */
    private fun mine(h: Here, w: Way, p: Place, me: Pair<Double, Double>?): Boolean { val d = track(h, w.toward) ?: return false; val s = at(d, p.lat, p.lon)
        for (q in listOf(me, before)) { q ?: continue; val k = at(d, q.first, q.second); if (k == s || Tekulas.m(q.first, q.second, d.stops[k].lat, d.stops[k].lon) > 3000) continue; return k < s }
        return false }
    private fun save(c: Context) = c.getSharedPreferences("maps_rail", Context.MODE_PRIVATE)

    // ---------------------------------------------------------------- on the screen
    /** A station's trains: its lines above, the one before and the next ones, and the way they go at the foot. Nothing for any other place. */
    @Composable
    fun Card(p: Place, ink: Color, me: Pair<Double, Double>?) { val c = LocalContext.current; var lines by remember(p) { mutableStateOf<List<Here>>(emptyList()) }; var pick by remember(p) { mutableIntStateOf(0) }
        LaunchedEffect(p) { MarmarayTimes.refresh(c); lines = withContext(Dispatchers.Default) { here(p) } }
        LaunchedEffect(me) { if (me != null) moved(me) }
        val h = lines.getOrNull(pick) ?: lines.firstOrNull() ?: return
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { lines.forEachIndexed { i, x -> val on = x === h
                Text(x.ref, color = if (on) Color.White else ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) x.colour else ink.copy(alpha = .1f)).clickable { pick = i }.padding(horizontal = 10.dp, vertical = 4.dp)) } }
            Trains(p, h, ink, me) } }

    @Composable
    private fun Trains(p: Place, h: Here, ink: Color, me: Pair<Double, Double>?) { val c = LocalContext.current; val soft = ink.copy(alpha = .65f)
        var now by remember { mutableStateOf(MarmarayTimes.now()) }; LaunchedEffect(Unit) { while (true) { now = MarmarayTimes.now(); delay(5_000) } }
        var ways by remember(p, h) { mutableStateOf<List<Way>?>(null) }; var gone by remember(p, h) { mutableStateOf(false) }; var again by remember(p, h) { mutableIntStateOf(0) }
        var side by remember(p, h) { mutableIntStateOf(-1) }; var open by remember(p, h) { mutableStateOf<Int?>(null) }
        LaunchedEffect(p, h, again, now.minute / 1440, now.night) { gone = false
            if (h.mar >= 0) { fun two(east: Boolean) = Way(if (east) 1 else 0, if (east) "Gebze" else "Halkalı", (MarmarayTimes.day(h.mar, east, now.night) + MarmarayTimes.day(h.mar, east, now.nightNext).map { MarmarayTimes.Train(it.at + 1440, it.end) }))
                ways = listOf(two(true), two(false)).filter { it.trains.isNotEmpty() }
            } else { var exact = false
                // both are asked at once: the ends of the line are mostly there first, the station's own times take their place
                val quick = launch { val w = withContext(Dispatchers.Default) { plan(c, h) }; if (!exact && w.isNotEmpty()) ways = w }
                val own = station(c, h)?.let { ways(c, it) }.orEmpty()
                if (own.isNotEmpty()) { exact = true; val was = ways?.getOrNull(side)?.toward; ways = own.map { x -> Way(x.id, x.toward, x.trains + x.trains.map { MarmarayTimes.Train(it.at + 1440, null) }) }; if (was != null) side = own.indexOfFirst { same(it.toward, was) } }
                quick.join(); if (ways.isNullOrEmpty()) gone = true } }
        val w = ways
        if (w.isNullOrEmpty()) { if (gone || w != null) Row(Modifier.fillMaxWidth().clickable { again++ }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("refresh", ink, 18.dp); Text(tr("No times now", "Saatler alınamadı"), color = soft, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp)) }
            else Text("…", color = soft, fontSize = 14.sp); return }
        // the way I am going, else the one looked at last on this line
        val key = "way|" + h.ref; val first = remember(w.map { it.toward }, me == null) { w.indices.firstOrNull { mine(h, w[it], p, me) } ?: save(c).getString(key, null)?.let { s -> w.indexOfFirst { it.toward == s } }?.takeIf { it >= 0 } ?: 0 }
        val at = (if (side >= 0) side else first).coerceIn(w.indices); val way = w[at]
        val last = way.trains.lastOrNull { it.at < now.minute && now.minute - it.at <= 60 }; val next = way.trains.filter { it.at >= now.minute }.take(5)
        fun far(m: Int) = if (m < 60) tr("$m min", "$m dk") else tr("${m / 60} h ${m % 60} min", "${m / 60} sa ${m % 60} dk")
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (last != null) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text((if (way.about) "≈" else "") + MarmarayTimes.hm(last.at), color = ink.copy(alpha = .45f), fontSize = 14.sp, modifier = Modifier.width(64.dp)); Text(last.end?.let { "→ $it" }.orEmpty(), color = ink.copy(alpha = .45f), fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Text(far(now.minute - last.at) + tr(" ago", " önce geçti"), color = ink.copy(alpha = .45f), fontSize = 13.sp) }
            next.forEachIndexed { i, x -> val m = x.at - now.minute; val lead = i == 0
                Row(Modifier.fillMaxWidth().clickable { open = if (open == x.at) null else x.at }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text((if (way.about) "≈" else "") + MarmarayTimes.hm(x.at), color = ink, fontSize = if (lead) 16.sp else 14.sp, fontWeight = if (lead) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.width(64.dp))
                    Text(x.end?.let { "→ $it" }.orEmpty(), color = soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(if (m <= 0) tr("now", "şimdi") else far(m), color = if (lead) h.colour else ink.copy(alpha = .8f), fontSize = if (lead) 15.sp else 13.sp, fontWeight = if (lead) FontWeight.Bold else FontWeight.Normal)
                    PIcon(if (open == x.at) "up" else "down", ink.copy(alpha = .4f), 12.dp, Modifier.padding(start = 8.dp)) }
                if (open == x.at) Stops(p, h, way, x, ink) }
            if (next.isEmpty()) Text(tr("No more trains today", "Bugün başka sefer yok"), color = soft, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        // the way they go; a tap turns it round
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ink.copy(alpha = .07f)).clickable(enabled = w.size > 1) { side = (at + 1) % w.size; open = null; save(c).edit().putString(key, w[(at + 1) % w.size].toward).apply() }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(h.colour))
            Text(tr("To ", "") + way.toward + tr("", " yönü"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 9.dp))
            if (w.size > 1) PIcon("sort", T.accent, 18.dp) } }

    /** When a train is at each stop from here on. */
    @Composable
    private fun Stops(p: Place, h: Here, w: Way, x: MarmarayTimes.Train, ink: Color) {
        val l = remember(p, h, w.toward, x.at) { val d = track(h, w.toward) ?: return@remember emptyList<Pair<String, Int>>(); val i = at(d, p.lat, p.lon)
            // no farther than where this train or this way ends
            val to = key(x.end ?: w.toward); val e = d.stops.indices.firstOrNull { it > i && key(d.stops[it].name).let { k -> k.isNotEmpty() && to.isNotEmpty() && (k.startsWith(to) || to.startsWith(k)) } } ?: d.stops.lastIndex
            (i + 1..e).map { d.stops[it].name to x.at + ride(h, d, i, it) } }
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 6.dp)) { for ((n, t) in l) Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(h.colour)); Text(n, color = ink.copy(alpha = .85f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 9.dp))
            Text((if (h.kind == "marmaray") "" else "≈ ") + MarmarayTimes.hm(t), color = ink.copy(alpha = .75f), fontSize = 13.sp) } } }
}
