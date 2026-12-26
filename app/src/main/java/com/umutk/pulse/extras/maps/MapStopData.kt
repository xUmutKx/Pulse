package com.umutk.pulse.extras.maps

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

/** A stop on the map. [kind] "bus", "tram", "rail" or "ferry"; [tid] its name at Transitous, [code] İETT's number of it, [tek] one of Tekulaş's. */
internal class MStop(val name: String, val lat: Double, val lon: Double, val kind: String, val tid: String = "", val code: String = "", val tek: Boolean = false) {
    /** One of the few that stand for the others from further off. */
    var few = false
    val key: String get() = "%.5f,%.5f".format(Locale.US, lat, lon)
}

/** A line that passes a stop. [src]: "i" İETT, "t" Tekulaş, "m" Transitous (one of its trips: [trip]), "r" the rail network, "f" a ferry, "o" OpenStreetMap; [every] minutes, 0 not known. */
internal class MLine(val src: String, val id: String, val short: String, val name: String, val kind: String, val color: String = "", val trip: String = "", val operator: String = "", val every: Int = 0)

/** A vehicle on its way to the stop: when it comes ([at], the clock of the phone) and whether the operator sees it on the road ([live]) or only its timetable says so. */
internal class StopSoon(val line: MLine, val toward: String, val at: Long, val live: Boolean)

/** One direction of a line: where it goes, its stops in order and the road it drives (lon, lat). */
internal class LineWay(val label: String, val stops: List<MStop>, val path: List<DoubleArray>)

/** What the services answer about stops, read; and the stops of several of them made one. Nothing here is Android's or asks the net. */
internal object StopData {
    private val TR = Locale("tr", "TR")

    fun m(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val dx = (bLon - aLon) * cos(Math.toRadians((aLat + bLat) / 2)) * 111320.0; val dy = (bLat - aLat) * 110540.0
        return sqrt(dx * dx + dy * dy)
    }

    // ---------------------------------------------------------------- the squares of the map (level 14)

    const val N = 16384
    fun tx(lon: Double) = floor((lon + 180) / 360 * N).toInt().coerceIn(0, N - 1)
    fun ty(lat: Double): Int { val r = Math.toRadians(lat.coerceIn(-85.0, 85.0)); return floor((1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * N).toInt().coerceIn(0, N - 1) }
    private fun latOf(y: Int) = Math.toDegrees(atan(sinh(PI * (1 - 2.0 * y / N))))
    /** south, west, north, east of a square */
    fun box(x: Int, y: Int) = doubleArrayOf(latOf(y + 1), x * 360.0 / N - 180, latOf(y), (x + 1) * 360.0 / N - 180)
    fun key(x: Int, y: Int) = (x.toLong() shl 32) or y.toLong()

    /** The squares under a view, the ones nearest its middle first, at most [most]. */
    fun squares(s: Double, w: Double, n: Double, e: Double, midLat: Double, midLon: Double, most: Int): List<Pair<Int, Int>> {
        val gx = (midLon + 180) / 360 * N; val r = Math.toRadians(midLat.coerceIn(-85.0, 85.0)); val gy = (1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * N
        // a tilted view runs to the horizon: only what is round its middle is looked at
        val x0 = maxOf(tx(w), gx.toInt() - 3); val x1 = minOf(tx(e), gx.toInt() + 3); val y0 = maxOf(ty(n), gy.toInt() - 3); val y1 = minOf(ty(s), gy.toInt() + 3)
        val out = ArrayList<Pair<Int, Int>>()
        for (x in x0..x1) for (y in y0..y1) out += x to y
        return out.sortedBy { (it.first + .5 - gx) * (it.first + .5 - gx) + (it.second + .5 - gy) * (it.second + .5 - gy) }.take(most)
    }

    // ---------------------------------------------------------------- names

    private val CALLED = Regex("\\b(duragi|durak|istasyonu|bus stop|stop)\\b"); private val SIGNS = Regex("[^\\p{L}\\p{N}]"); private val ACCENT = Regex("\\p{Mn}+")
    /** A stop's name for comparing: no case, no dots, no "durağı". */
    fun norm(s: String): String = java.text.Normalizer.normalize(s.lowercase(TR).replace('ı', 'i'), java.text.Normalizer.Form.NFD).replace(ACCENT, "").replace(CALLED, "").replace(SIGNS, "")

    /** İETT writes everything in capitals: "ŞİŞLİ CAMİİ" is shown as "Şişli Camii". A name that is not all capitals stays. */
    fun nice(s: String): String {
        val t = s.replace(Regex("\\s+"), " ").trim()
        if (t.length < 4 || t.any { it.isLowerCase() }) return t
        val b = StringBuilder(); var start = true
        for (c in t) { b.append(if (start) c else c.toString().lowercase(TR)); start = !(c.isLetter() || c == '\'' || c == '’') }
        return b.toString()
    }

    fun unescape(s: String): String = s.replace(Regex("&#(\\d+);")) { r -> r.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: "" }
        .replace(Regex("&#x([0-9A-Fa-f]+);")) { r -> r.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: "" }
        .replace("&quot;", "\"").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&amp;", "&")
    private fun bare(s: String) = unescape(s.replace(Regex("<[^>]*>"), " ")).replace(Regex("\\s+"), " ").trim()

    // ---------------------------------------------------------------- one list out of several

    /**
     * The map's own stops ([osm]) and the timetables' ([more]) as one list: the same pole in both (the same name within 60 m, or any name within 15 m, the
     * nearest pairs first) becomes one stop that keeps the map's name and place and knows the other's numbers; what only one of them has stays as it is.
     */
    fun merge(osm: List<MStop>, more: List<MStop>): List<MStop> {
        fun group(k: String) = if (k == "tram" || k == "rail") "rail" else k
        val a = alone(osm); val b = alone(more)
        val na = a.map { norm(it.name) }; val nb = b.map { norm(it.name) }
        val pairs = ArrayList<Triple<Double, Int, Int>>()
        for (i in a.indices) for (j in b.indices) {
            if (Math.abs(a[i].lat - b[j].lat) > .0007 || group(a[i].kind) != group(b[j].kind)) continue
            val d = m(a[i].lat, a[i].lon, b[j].lat, b[j].lon)
            val same = na[i].isNotEmpty() && nb[j].isNotEmpty() && (na[i] == nb[j] || na[i].length > 4 && nb[j].contains(na[i]) || nb[j].length > 4 && na[i].contains(nb[j]))
            if (d < 15 || same && d < 60) pairs += Triple(if (same) d else d + 30, i, j)
        }
        val gotA = arrayOfNulls<MStop>(a.size); val usedB = BooleanArray(b.size)
        for ((_, i, j) in pairs.sortedBy { it.first }) {
            if (gotA[i] != null || usedB[j]) continue
            usedB[j] = true; val p = a[i]; val q = b[j]
            gotA[i] = MStop(p.name.ifBlank { q.name }, p.lat, p.lon, p.kind, q.tid.ifBlank { p.tid }, q.code.ifBlank { p.code }, p.tek || q.tek)
        }
        return a.indices.map { gotA[it] ?: a[it] } + b.indices.filter { !usedB[it] }.map { b[it] }
    }

    /** The same pole listed twice, and the many platforms of one station, once. */
    private fun alone(l: List<MStop>): List<MStop> {
        val grid = HashMap<Long, ArrayList<Pair<String, MStop>>>(); val out = ArrayList<MStop>()
        for (s in l) {
            val x = floor(s.lon / .002).toInt(); val y = floor(s.lat / .002).toInt(); val n = norm(s.name); val near = if (s.kind == "rail") 150.0 else 8.0
            var twin = false
            for (dx in -1..1) for (dy in -1..1) grid[key(x + dx + 200_000, y + dy + 200_000)]?.forEach { (on, o) -> if (!twin && o.kind == s.kind && m(o.lat, o.lon, s.lat, s.lon) < near && on == n) twin = true }
            if (twin) continue
            grid.getOrPut(key(x + 200_000, y + 200_000)) { ArrayList() }.add(n to s); out += s
        }
        return out
    }

    /** Marks one stop in each stretch of about 400 m: those are what is seen from further off. */
    fun thin(l: List<MStop>) {
        val best = HashMap<Long, Pair<Double, MStop>>()
        for (s in l) {
            s.few = false
            val cx = s.lon / .0048; val cy = s.lat / .0036; val x = floor(cx); val y = floor(cy)
            val d = (cx - x - .5) * (cx - x - .5) + (cy - y - .5) * (cy - y - .5) - (if (s.kind == "bus") 0.0 else 1.0)
            val k = key(x.toInt() + 200_000, y.toInt() + 200_000); val o = best[k]
            if (o == null || d < o.first) best[k] = d to s
        }
        best.values.forEach { it.second.few = true }
    }

    fun toJson(l: List<MStop>): String = JSONArray().apply { l.forEach { s -> put(JSONObject().put("n", s.name).put("a", s.lat).put("o", s.lon).put("k", s.kind).apply {
        if (s.tid.isNotEmpty()) put("t", s.tid); if (s.code.isNotEmpty()) put("c", s.code) }) } }.toString()
    fun fromJson(t: String): List<MStop> = JSONArray(t).let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { MStop(it.optString("n"), it.getDouble("a"), it.getDouble("o"), it.optString("k", "bus"), it.optString("t"), it.optString("c")) } }

    /** Of a line's two directions the ones that stop at this pole: the other side of the street is not this stop, unless both are as near (the end of a line, one pole for both). */
    fun sides(go: Double, back: Double): Pair<Boolean, Boolean> {
        val g = go < 60; val b = back < 60
        if (!g || !b) return g to b
        val low = minOf(go, back); val gap = Math.abs(go - back)
        return if (low < 25 && gap > 9) (go < back) to (back < go) else true to true
    }

    /**
     * What is seen on the road and what the timetable says, as one list by the clock: a planned one is left out when a seen one of its line stands for it
     * (within 12 minutes) or when it would come before the first seen one of its line.
     */
    fun mix(live: List<StopSoon>, plan: List<StopSoon>, now: Long): List<StopSoon> {
        val seen = live.filter { it.at > now - 45_000L }
        // a time further off than the coming night reads like today's, so it is left out
        val left = plan.filter { p -> p.at > now - 45_000L && p.at < now + 15 * 3_600_000L && seen.none { it.line.short.equals(p.line.short, true) && (Math.abs(it.at - p.at) < 12 * 60_000L || p.at < it.at) } }
        return (seen + left).sortedBy { it.at }.distinctBy { it.line.short + "|" + it.toward + "|" + it.at / 60_000L }
    }

    /** The next times at a stop from a line's departures at its first stop ([deps], minutes after midnight of the day that began at [day]) and the seconds from there. */
    fun planned(line: MLine, toward: String, deps: List<Int>, day: Long, ride: Double, now: Long, most: Int = 2): List<StopSoon> =
        deps.map { day + it * 60_000L + (ride * 1000).toLong() }.filter { it > now - 30_000L }.sorted().take(most).map { StopSoon(line, toward, it, false) }

    fun wayJson(l: List<LineWay>): String = JSONArray().apply { l.forEach { w -> put(JSONObject().put("l", w.label).put("s", JSONArray(toJson(w.stops)))
        .put("p", JSONArray().apply { w.path.forEach { put(Math.round(it[0] * 1e6)); put(Math.round(it[1] * 1e6)) } })) } }.toString()
    fun wayFrom(t: String): List<LineWay> = JSONArray(t).let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { o -> val p = o.getJSONArray("p")
        LineWay(o.optString("l"), fromJson(o.getJSONArray("s").toString()), (0 until p.length() / 2).map { doubleArrayOf(p.getLong(it * 2) / 1e6, p.getLong(it * 2 + 1) / 1e6) }) } }

    // ---------------------------------------------------------------- Transitous

    /** German railways write the train's own number behind the line's: "RE1 (73745)". */
    private val TRAIN = Regex("\\s*\\(\\d+\\)$")

    private fun iso(s: String): Long = runCatching { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.take(19))!!.time }.getOrDefault(0L)
    fun kindOfMode(mode: String, line: String = ""): String = when {
        mode == "TRAM" -> "tram"; mode == "SUBWAY" || mode == "METRO" -> "subway"; mode == "FERRY" -> "ferry"
        mode == "FUNICULAR" || mode == "CABLE_CAR" || mode == "AERIAL_LIFT" -> "funicular"
        mode.contains("RAIL") || mode == "SUBURBAN" || mode == "LONG_DISTANCE" -> "train"
        Regex("^34[A-ZÇĞİÖŞÜ]{0,2}$").matches(line) -> "metrobus"
        else -> "bus"
    }

    fun transitousStops(t: String): List<MStop> {
        val a = JSONArray(t); val out = ArrayList<MStop>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue; val id = o.optString("stopId"); if (id.isEmpty()) continue
            val modes = o.optJSONArray("modes"); val mode = (0 until (modes?.length() ?: 0)).map { modes!!.optString(it) }
            if ("AIRPLANE" in mode && mode.size == 1) continue
            val kind = when { mode.any { it == "BUS" || it == "COACH" || it == "ODM" || it == "FLEX" } || mode.isEmpty() -> "bus"; "TRAM" in mode -> "tram"; mode.all { it == "FERRY" } -> "ferry"; else -> "rail" }
            val lat = o.optDouble("lat"); val lon = o.optDouble("lon"); if (lat.isNaN() || lon.isNaN()) continue
            // the number a stop carries on its pole is only used where İETT's own service can be asked with it
            out += MStop(nice(o.optString("name")), lat, lon, kind, id, if (id.startsWith("tr-istanbul-iett")) o.optString("stopCode") else "")
        }
        return out
    }

    /** The next departures of a stop, and the lines they belong to (each direction of a line once). */
    fun transitousTimes(t: String, now: Long): Pair<List<StopSoon>, List<MLine>> {
        val a = JSONObject(t).optJSONArray("stopTimes") ?: return emptyList<StopSoon>() to emptyList()
        val soon = ArrayList<StopSoon>(); val lines = LinkedHashMap<String, MLine>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue; val p = o.optJSONObject("place") ?: continue
            val short = o.optString("routeShortName").ifBlank { o.optString("displayName") }.ifBlank { o.optString("routeLongName") }.replace(TRAIN, "").trim(); if (short.isEmpty() || short == "?") continue
            val col = o.optString("routeColor").removePrefix("#").let { if (Regex("[0-9A-Fa-f]{6}").matches(it) && !it.equals("ffffff", true) && it != "000000") "#$it" else "" }
            val head = nice(o.optString("headsign").ifBlank { o.optJSONObject("tripTo")?.optString("name").orEmpty() }.ifBlank { o.optString("routeLongName") })
            val iett = o.optString("agencyName").equals("IETT", true)
            val l = lines.getOrPut(short + "|" + o.optString("directionId").ifBlank { head }) {
                MLine(if (iett) "i" else "m", if (iett) short else o.optString("routeId"), short, head, kindOfMode(o.optString("mode"), if (iett) short else ""), col, o.optString("tripId"), o.optString("agencyName")) }
            if (o.optBoolean("cancelled") || o.optBoolean("tripCancelled") || p.optBoolean("cancelled")) continue
            val at = iso(p.optString("departure").ifBlank { p.optString("arrival") }); if (at < now - 30_000L) continue
            soon += StopSoon(l, head, at, o.optBoolean("realTime"))
        }
        return soon to lines.values.sortedWith(byNumber)
    }

    val byNumber: Comparator<MLine> = compareBy({ it.short.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 9999 }, { it.short })

    /** A trip of a line from its first stop to its last. */
    fun transitousTrip(t: String): LineWay? {
        val l = JSONObject(t).optJSONArray("legs")?.optJSONObject(0) ?: return null
        val kind = kindOfMode(l.optString("mode")).let { if (it == "subway" || it == "train" || it == "funicular") "rail" else it }
        fun stop(o: JSONObject?) = o?.let { s -> MStop(nice(s.optString("name")), s.optDouble("lat"), s.optDouble("lon"), kind, s.optString("stopId")) }?.takeIf { !it.lat.isNaN() && !it.lon.isNaN() }
        val mid = l.optJSONArray("intermediateStops")
        val stops = listOfNotNull(stop(l.optJSONObject("from"))) + (0 until (mid?.length() ?: 0)).mapNotNull { stop(mid!!.optJSONObject(it)) } + listOfNotNull(stop(l.optJSONObject("to")))
        if (stops.size < 2) return null
        val g = l.optJSONObject("legGeometry"); val pts = g?.optString("points").orEmpty()
        val path = if (pts.isEmpty()) emptyList() else runCatching { polyline(pts, g!!.optInt("precision", 6).coerceIn(5, 7)) }.getOrDefault(emptyList())
        return LineWay(stops.first().name + " → " + stops.last().name, stops, if (path.size > 1) path else stops.map { doubleArrayOf(it.lon, it.lat) })
    }

    fun polyline(s: String, precision: Int): List<DoubleArray> {
        val f = Math.pow(10.0, precision.toDouble()); val out = ArrayList<DoubleArray>(); var i = 0; var lat = 0L; var lon = 0L
        while (i < s.length) {
            for (k in 0..1) {
                var shift = 0; var r = 0L; var b: Int
                do { b = s[i++].code - 63; r = r or ((b and 0x1f).toLong() shl shift); shift += 5 } while (b >= 0x20 && i < s.length)
                val d = if (r and 1L != 0L) (r shr 1).inv() else r shr 1
                if (k == 0) lat += d else lon += d
            }
            out += doubleArrayOf(lon / f, lat / f)
        }
        return out
    }

    // ---------------------------------------------------------------- İETT's public stop pages

    private fun iettKind(code: String) = if (Regex("^34[A-ZÇĞİÖŞÜ]{0,2}$").matches(code)) "metrobus" else "bus"

    /** What comes to a stop: "(23:40) 17 dk"; a time with a B is one that has not set out or sends no place, so it is the timetable's. */
    fun iettSoon(html: String, now: Long): List<StopSoon> =
        Regex("<div class=\"content\">\\s*<span>(.*?)</span>\\s*<p>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).findAll(html).mapNotNull { r ->
            val code = bare(r.groupValues[1]); val told = Regex("<b>(.*?)</b>", RegexOption.DOT_MATCHES_ALL).find(r.groupValues[2])?.groupValues?.get(1)?.let { bare(it) } ?: return@mapNotNull null
            if (code.isEmpty()) return@mapNotNull null
            val min = Regex("(\\d+)\\s*(dk|min)").find(told)?.groupValues?.get(1)?.toIntOrNull() ?: if (told.any { it.isDigit() }) return@mapNotNull null else 0
            val name = bare(r.groupValues[2].substringBefore("<b>"))
            val to = nice(name.split(Regex("\\s+-\\s+")).last())
            StopSoon(MLine("i", code, code, nice(name), iettKind(code)), to, now + min * 60_000L, !Regex("(^|[^\\p{L}])B([^\\p{L}]|$)").containsMatchIn(told))
        }.toList()

    /** The lines of a stop (the answer is a piece of page in a JSON field, or the piece itself). */
    fun iettLines(t: String): List<MLine> {
        val h = runCatching { JSONObject(t).optString("html") }.getOrNull()?.takeIf { it.isNotBlank() } ?: t
        return Regex("hkod=([^&\"]+)[^>]*>\\s*<span>(.*?)</span>\\s*<p>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).findAll(h).map { r ->
            val c = bare(r.groupValues[2]); MLine("i", c, c, nice(bare(r.groupValues[3])), iettKind(c)) }.filter { it.short.isNotEmpty() }.distinctBy { it.short }.toList()
    }

    /** İETT's stops of a name with their numbers: the ones whose name is the asked one first. */
    fun iettFound(t: String, name: String): List<String> {
        val a = JSONObject(t).optJSONArray("list") ?: return emptyList(); val want = norm(name)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optInt("Stationcode") > 0 }.map { o ->
            // "HARBİYE ASKERİ MÜZE  - Şişli - TAKSİM Yönü"
            val p = o.optString("Name").split(Regex("\\s+-\\s+")); val n = norm(p.take((p.size - 2).coerceAtLeast(1)).joinToString(" "))
            (if (n == want) 0 else if (n.startsWith(want) || want.startsWith(n)) 1 else 2) to o.optInt("Stationcode").toString()
        }.filter { it.first < 2 }.sortedBy { it.first }.map { it.second }
    }

    /** Where a stop's own page says it is. */
    fun iettWhere(html: String): Pair<Double, Double>? {
        fun v(id: String) = Regex("<input[^>]*value=\"([^\"]*)\"[^>]*id=\"$id\"").find(html)?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
        return (v("slat") ?: return null) to (v("slng") ?: return null)
    }

    /** The ways a line is driven, "500T_D_D6074": its code, G there or D back, and the way's own number. */
    fun iettWays(t: String): List<String> = JSONArray(t).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("GUZERGAH_GUZERGAH_KODU")?.takeIf { c -> c.isNotBlank() } } }.distinct()

    fun iettWay(t: String): LineWay? {
        val o = JSONArray(t).optJSONObject(0) ?: return null; val sp = o.optJSONArray("stationPlaces") ?: return null
        val stops = (0 until sp.length()).mapNotNull { sp.optJSONObject(it) }.mapNotNull { s ->
            val la = s.optString("lat").replace(',', '.').toDoubleOrNull(); val lo = s.optString("lng").replace(',', '.').toDoubleOrNull()
            if (la == null || lo == null) null else MStop(nice(s.optString("stationName")), la, lo, "bus") }
        if (stops.size < 2) return null
        // one piece of road from each stop to the next
        val path = ArrayList<DoubleArray>()
        Regex("\\(([^()]+)\\)").findAll(o.optString("line")).forEach { p -> p.groupValues[1].split(',').forEach { c -> val q = c.trim().split(Regex("\\s+"))
            val lo = q.getOrNull(0)?.toDoubleOrNull(); val la = q.getOrNull(1)?.toDoubleOrNull(); if (la != null && lo != null) path += doubleArrayOf(lo, la) } }
        return LineWay(stops.first().name + " → " + stops.last().name, stops, if (path.size > 1) path else stops.map { doubleArrayOf(it.lon, it.lat) })
    }

    // ---------------------------------------------------------------- OpenStreetMap

    fun osmLines(t: String): List<MLine> {
        val a = JSONObject(t).optJSONArray("elements") ?: return emptyList(); val out = ArrayList<MLine>()
        for (i in 0 until a.length()) {
            val e = a.optJSONObject(i) ?: continue; if (e.optString("type") != "relation") continue
            val g = e.optJSONObject("tags") ?: continue; val ref = g.optString("ref").trim(); val name = g.optString("name").trim(); if (ref.isEmpty() && name.isEmpty()) continue
            val to = g.optString("to").trim(); val from = g.optString("from").trim()
            val kind = when (val r = g.optString("route")) { "trolleybus", "" -> "bus"; "light_rail", "monorail" -> "subway"; else -> r }
            val col = g.optString("colour").takeIf { Regex("#[0-9A-Fa-f]{6}").matches(it) }.orEmpty()
            out += MLine("o", e.optLong("id").toString(), ref.ifEmpty { name.take(8) }, if (from.isNotEmpty() && to.isNotEmpty()) "$from → $to" else name.ifEmpty { ref }, kind, col, operator = g.optString("operator"), every = every(g.optString("interval")))
        }
        return out.distinctBy { it.short + "|" + it.name }.sortedWith(byNumber)
    }
    /** "15", "00:15" or "00:15:00" in minutes. */
    private fun every(s: String): Int { val p = s.trim().split(':').map { it.trim().toIntOrNull() ?: return 0 }; return when (p.size) { 1 -> p[0]; 2, 3 -> p[0] * 60 + p[1]; else -> 0 }.coerceIn(0, 600) }

    fun osmWay(t: String): LineWay? {
        val a = JSONObject(t).optJSONArray("elements") ?: return null
        val names = HashMap<String, String>(); var rel: JSONObject? = null
        for (i in 0 until a.length()) { val e = a.optJSONObject(i) ?: continue
            if (e.optString("type") == "relation") rel = e else e.optJSONObject("tags")?.optString("name")?.takeIf { it.isNotBlank() }?.let { names[e.optString("type") + e.optLong("id")] = it } }
        val r = rel ?: return null; val mem = r.optJSONArray("members") ?: return null
        val stops = ArrayList<MStop>(); val spare = ArrayList<MStop>(); val ways = ArrayList<List<DoubleArray>>()
        val kind = when (r.optJSONObject("tags")?.optString("route")) { "tram" -> "tram"; "ferry" -> "ferry"; "subway", "light_rail", "train", "monorail", "funicular" -> "rail"; else -> "bus" }
        for (i in 0 until mem.length()) {
            val x = mem.optJSONObject(i) ?: continue; val role = x.optString("role"); val g = x.optJSONArray("geometry")
            val pts = (0 until (g?.length() ?: 0)).mapNotNull { g!!.optJSONObject(it) }.map { doubleArrayOf(it.optDouble("lon"), it.optDouble("lat")) }
            val n = names[x.optString("type") + x.optLong("ref")].orEmpty()
            if (x.optString("type") == "node") { val s = MStop(n, x.optDouble("lat"), x.optDouble("lon"), kind); if (s.lat.isNaN()) continue; if (role.startsWith("platform")) spare += s else stops += s }
            else if (role.startsWith("platform")) { if (pts.isNotEmpty()) spare += MStop(n, pts[pts.size / 2][1], pts[pts.size / 2][0], kind) }
            else if (pts.size > 1) ways += pts
        }
        // the poles beside the road carry the names more often than the points on it
        val best = if (spare.size > stops.size || spare.size >= stops.size && spare.count { it.name.isNotEmpty() } > stops.count { it.name.isNotEmpty() }) spare else stops
        val path = chain(ways)
        if (best.size < 2 && path.size < 2) return null
        val tags = r.optJSONObject("tags"); val label = listOf(tags?.optString("from").orEmpty(), tags?.optString("to").orEmpty()).filter { it.isNotBlank() }.joinToString(" → ").ifEmpty { tags?.optString("name").orEmpty() }
        return LineWay(label, best, if (path.size > 1) path else best.map { doubleArrayOf(it.lon, it.lat) })
    }

    /** Pieces of road joined into one, each turned to carry on from the last. */
    fun chain(ways: List<List<DoubleArray>>): List<DoubleArray> {
        if (ways.isEmpty()) return emptyList()
        fun d(a: DoubleArray, b: DoubleArray) = m(a[1], a[0], b[1], b[0])
        val out = ArrayList<DoubleArray>(); var first = ways[0]
        if (ways.size > 1) { val n = ways[1]; if (minOf(d(first.first(), n.first()), d(first.first(), n.last())) < minOf(d(first.last(), n.first()), d(first.last(), n.last()))) first = first.reversed() }
        out += first
        for (k in 1 until ways.size) { val w = ways[k]; val e = out.last(); out += if (d(e, w.first()) <= d(e, w.last())) w else w.reversed() }
        return out
    }
}
