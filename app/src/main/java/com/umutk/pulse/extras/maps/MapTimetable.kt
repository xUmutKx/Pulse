package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.zip.ZipFile

/**
 * Timetables from the operators' own GTFS files: İZBAN, İzmir Metro and İzmir's trams. Each file is kept on the phone a week; the next
 * departures of a station are read from it, by the day of the week (a timetable past its end date is still used, as its days repeat).
 */
object MapTimetable {
    class Feed(val id: String, val name: String, val url: String)
    val feeds = listOf(
        Feed("izban", "İZBAN", "https://www.izban.com.tr/gtfs/rail-izban-gtfs.zip"),
        Feed("izmetro", "İzmir Metro", "https://www.izmirmetro.com.tr/gtfs/rail-metro-gtfs.zip"),
        Feed("iztram", "Tram İzmir", "https://www.tramizmir.com/gtfs/rail-tramizmir-gtfs.zip"),
    )
    class Stop(val id: String, val name: String, val lat: Double, val lon: Double, val parent: String)
    class Dep(val at: Int, val line: String, val toward: String, val colour: String, val feed: String)

    private val stops = HashMap<String, List<Stop>>()

    /** İzmir and its surroundings, where these feeds run */
    fun covers(lat: Double, lon: Double) = lat in 38.0..39.1 && lon in 26.6..27.6

    private fun file(c: Context, f: Feed) = File(c.filesDir, "gtfs/${f.id}.zip")

    private fun fetch(c: Context, f: Feed): File? {
        val out = file(c, f)
        if (out.exists() && System.currentTimeMillis() - out.lastModified() < 7 * 86_400_000L) return out
        runCatching {
            out.parentFile?.mkdirs()
            val con = URL(f.url).openConnection() as HttpURLConnection
            con.connectTimeout = 15000; con.readTimeout = 60000; con.instanceFollowRedirects = true
            if (con.responseCode == 200) { val tmp = File(out.path + ".part"); con.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }; ZipFile(tmp).close(); tmp.renameTo(out) }
        }
        return out.takeIf { it.exists() }
    }

    /** one CSV line into its fields (quotes kept apart) */
    private fun split(l: String): List<String> {
        if ('"' !in l) return l.split(',')
        val r = ArrayList<String>(); val b = StringBuilder(); var q = false; var i = 0
        while (i < l.length) { val ch = l[i]
            when { ch == '"' && q && i + 1 < l.length && l[i + 1] == '"' -> { b.append('"'); i++ }; ch == '"' -> q = !q; ch == ',' && !q -> { r += b.toString(); b.clear() }; else -> b.append(ch) }
            i++ }
        r += b.toString(); return r
    }
    private inline fun rows(z: ZipFile, name: String, each: (Map<String, Int>, List<String>) -> Unit) {
        val e = z.getEntry(name) ?: return
        z.getInputStream(e).bufferedReader().use { rd ->
            val head = split(rd.readLine()?.removePrefix("\uFEFF") ?: return).mapIndexed { i, h -> h.trim() to i }.toMap()
            while (true) { val l = rd.readLine() ?: break; if (l.isNotBlank()) each(head, split(l)) }
        }
    }
    private fun List<String>.at(h: Map<String, Int>, k: String) = h[k]?.let { getOrNull(it)?.trim() }.orEmpty()

    private fun stopsOf(z: ZipFile, f: Feed): List<Stop> = stops.getOrPut(f.id) {
        val l = ArrayList<Stop>()
        rows(z, "stops.txt") { h, r -> val la = r.at(h, "stop_lat").toDoubleOrNull(); val lo = r.at(h, "stop_lon").toDoubleOrNull()
            if (la != null && lo != null) l += Stop(r.at(h, "stop_id"), r.at(h, "stop_name"), la, lo, r.at(h, "parent_station")) }
        l
    }

    /** the station near (lat, lon) and its next departures, within the next two hours (soonest first) */
    suspend fun near(c: Context, lat: Double, lon: Double): Pair<String, List<Dep>>? = withContext(Dispatchers.IO) {
        if (!covers(lat, lon)) return@withContext null
        val now = Calendar.getInstance(); val nowS = now.get(Calendar.HOUR_OF_DAY) * 3600 + now.get(Calendar.MINUTE) * 60
        val day = listOf("sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday")[now.get(Calendar.DAY_OF_WEEK) - 1]
        val ymd = "%04d%02d%02d".format(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
        var name = ""; val deps = ArrayList<Dep>()
        for (f in feeds) {
            val zf = fetch(c, f) ?: continue
            runCatching { ZipFile(zf).use { z ->
                val all = stopsOf(z, f)
                val hit = all.filter { MapNav.meters(lat, lon, it.lat, it.lon) < 220 }
                if (hit.isEmpty()) return@use
                if (name.isBlank()) name = hit.minBy { MapNav.meters(lat, lon, it.lat, it.lon) }.name
                val ids = HashSet<String>(); hit.forEach { s -> ids += s.id; all.filter { it.parent == s.id }.forEach { ids += it.id } }
                // services running today: by the weekday (and calendar_dates' added or removed days)
                val svc = HashSet<String>(); val anyCal = HashMap<String, Boolean>()
                rows(z, "calendar.txt") { h, r -> anyCal[r.at(h, "service_id")] = true; if (r.at(h, day) == "1") svc += r.at(h, "service_id") }
                rows(z, "calendar_dates.txt") { h, r -> if (r.at(h, "date") == ymd) { if (r.at(h, "exception_type") == "1") svc += r.at(h, "service_id") else svc -= r.at(h, "service_id") } }
                val routes = HashMap<String, Pair<String, String>>()
                rows(z, "routes.txt") { h, r -> routes[r.at(h, "route_id")] = r.at(h, "route_short_name").ifBlank { r.at(h, "route_long_name") } to r.at(h, "route_color") }
                val trips = HashMap<String, Pair<String, String>>()
                rows(z, "trips.txt") { h, r -> if (svc.isEmpty() || r.at(h, "service_id") in svc) trips[r.at(h, "trip_id")] = r.at(h, "route_id") to r.at(h, "trip_headsign") }
                rows(z, "stop_times.txt") { h, r ->
                    if (r.at(h, "stop_id") !in ids) return@rows
                    val t = trips[r.at(h, "trip_id")] ?: return@rows
                    val tm = r.at(h, "departure_time").ifBlank { r.at(h, "arrival_time") }.split(':').mapNotNull { it.toIntOrNull() }
                    if (tm.size < 2) return@rows
                    val s = tm[0] * 3600 + tm[1] * 60
                    val sNow = if (s >= 86400 && nowS < 4 * 3600) s - 86400 else s
                    if (sNow in nowS..(nowS + 2 * 3600)) {
                        val ro = routes[t.first]
                        deps += Dep(sNow, ro?.first?.ifBlank { f.name } ?: f.name, t.second, ro?.second.orEmpty(), f.name)
                    }
                }
            } }
        }
        if (name.isBlank()) null else name to deps.sortedBy { it.at }.distinctBy { "${it.at}|${it.line}|${it.toward}" }.take(12)
    }

    /** the place card's list: line, where it goes, and in how many minutes */
    @Composable
    fun Departures(p: Place, ink: Color) {
        if (!covers(p.lat, p.lon)) return
        val ctx = LocalContext.current
        var d by remember(p) { mutableStateOf<Pair<String, List<Dep>>?>(null) }
        LaunchedEffect(p) { d = runCatching { near(ctx, p.lat, p.lon) }.getOrNull() }
        val v = d ?: return
        if (v.second.isEmpty()) return
        val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 3600 + it.get(Calendar.MINUTE) * 60 }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Next departures (timetable)", "Sonraki seferler (tarife)"), color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            v.second.forEach { x ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val col = runCatching { Color(android.graphics.Color.parseColor("#" + x.colour.removePrefix("#"))) }.getOrDefault(ink.copy(alpha = .8f))
                    Text(x.line, color = col, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(end = 8.dp))
                    Text(x.toward, color = ink.copy(alpha = .8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    val m = (x.at - now) / 60
                    Text(if (m <= 0) tr("now", "şimdi") else "%02d:%02d · %s".format(x.at / 3600 % 24, x.at / 60 % 60, tr("$m min", "$m dk")), color = ink, fontSize = 13.sp)
                }
            }
        }
    }
}
