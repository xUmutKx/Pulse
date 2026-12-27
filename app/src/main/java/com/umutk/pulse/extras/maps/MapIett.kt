package com.umutk.pulse.extras.maps

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Istanbul's İETT buses and metrobüs from İBB's open data (İBB Açık Veri, free, no key): every line, each line's stops in order for both
 * directions, the planned departures and where the line's buses are now. These are İETT's own public services, called the way they are
 * documented; nothing is read from a web page. Lines, stops and timetables are kept on the phone for days, so a line opens at once.
 */
object Iett {
    private const val BASE = "https://api.ibb.gov.tr/iett"
    private const val DAY = 24 * 3600_000L
    private val TZ: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")
    @Volatile private var dir: File? = null
    fun init(c: Context) { if (dir == null) dir = File(c.applicationContext.filesDir, "iett").apply { mkdirs() } }

    /** A line as İETT lists it: its code ("500T", "34AS") and name. Metrobüs lines are the 34s. */
    class ILine(val code: String, val name: String) {
        val kind = if (Regex("^34[A-ZÇĞİÖŞÜ]{0,2}$").matches(code)) "metrobus" else "bus"
    }

    /** Istanbul, roughly (both sides, from Silivri to Şile). */
    fun inArea(lat: Double, lon: Double) = lat in 40.78..41.62 && lon in 27.95..29.95

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun unesc(s: String) = s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")

    /** One SOAP call; the answer's body as text. */
    private fun soap(path: String, method: String, args: Map<String, String>): String {
        val body = "<?xml version=\"1.0\" encoding=\"utf-8\"?><soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>" +
            "<$method xmlns=\"http://tempuri.org/\">" + args.entries.joinToString("") { "<${it.key}>${esc(it.value)}</${it.key}>" } + "</$method></soap:Body></soap:Envelope>"
        val c = URL("$BASE/$path").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 12000; c.readTimeout = 30000
        c.setRequestProperty("Content-Type", "text/xml; charset=utf-8")
        c.setRequestProperty("SOAPAction", "\"http://tempuri.org/$method\"")
        c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)")
        try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { c.disconnect() }
    }

    /** The JSON a "…_json" method returns (inside its Result element). */
    private fun jsonOf(xml: String, method: String): JSONArray? {
        val m = Regex("<${method}Result>(.*?)</${method}Result>", RegexOption.DOT_MATCHES_ALL).find(xml) ?: return null
        val t = unesc(m.groupValues[1]).trim()
        return runCatching { if (t.startsWith("[")) JSONArray(t) else JSONArray().put(JSONObject(t)) }.getOrNull()
    }

    /** The rows of a DataSet answer (<Table> elements) as maps of their fields. */
    private fun tables(xml: String): List<Map<String, String>> =
        Regex("<Table[^>]*>(.*?)</Table>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { t ->
            Regex("<([A-Za-z_0-9]+)>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL).findAll(t.groupValues[1]).associate { it.groupValues[1].uppercase(Locale.US) to unesc(it.groupValues[2]).trim() }
        }.toList()

    private fun cached(name: String, maxAge: Long, fetch: () -> String?): String? {
        val f = dir?.let { File(it, name) }
        if (f != null && f.exists() && System.currentTimeMillis() - f.lastModified() < maxAge) return Kept.read(f)
        val s = runCatching { fetch() }.getOrNull()
        if (s != null && f != null) Kept.write(f, s)
        return s ?: f?.takeIf { it.exists() }?.let { Kept.read(it) }
    }
    private fun safe(code: String) = code.replace(Regex("[^A-Za-z0-9ÇĞİÖŞÜçğıöşü]"), "_")

    @Volatile private var linesMem: List<ILine>? = null
    suspend fun lines(): List<ILine> = withContext(Dispatchers.IO) {
        linesMem?.let { return@withContext it }
        val raw = cached("lines.json", 7 * DAY) {
            val a = jsonOf(soap("UlasimAnaVeri/HatDurakGuzergah.asmx", "GetHat_json", mapOf("HatKodu" to "")), "GetHat_json") ?: return@cached null
            val out = JSONArray()
            for (i in 0 until a.length()) { val o = a.optJSONObject(i) ?: continue; val c = o.optString("SHATKODU").trim(); if (c.isNotEmpty()) out.put(JSONObject().put("c", c).put("n", o.optString("SHATADI").trim())) }
            if (out.length() == 0) null else out.toString()
        } ?: return@withContext emptyList()
        runCatching { val a = JSONArray(raw); (0 until a.length()).map { a.getJSONObject(it).let { o -> ILine(o.getString("c"), o.optString("n")) } } }
            .getOrDefault(emptyList()).sortedWith(compareBy({ it.code.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 9999 }, { it.code })).also { if (it.isNotEmpty()) linesMem = it }
    }

    private val routeMem = java.util.concurrent.ConcurrentHashMap<String, Tekulas.TRoute>()
    /** The line's stops in order, both ways (İETT gives the stops, not the road between them: the bus is drawn on the stop line). */
    suspend fun route(l: ILine): Tekulas.TRoute? = withContext(Dispatchers.IO) {
        routeMem[l.code]?.let { return@withContext it }
        val raw = cached("r_${safe(l.code)}.json", 7 * DAY) {
            val rows = tables(soap("ibb/ibb.asmx", "DurakDetay_GYY", mapOf("hat_kodu" to l.code)))
            if (rows.isEmpty()) return@cached null
            val o = JSONObject()
            for (yon in listOf("G", "D")) {
                val a = JSONArray()
                rows.filter { (it["YON"] ?: "").startsWith(yon) }.sortedBy { it["SIRANO"]?.toIntOrNull() ?: 0 }.forEach { r ->
                    val x = r["XKOORDINATI"]?.replace(',', '.')?.toDoubleOrNull(); val y = r["YKOORDINATI"]?.replace(',', '.')?.toDoubleOrNull()
                    if (x != null && y != null) {
                        // the two columns are named X and Y; in Istanbul the latitude is the one near 41
                        val (lat, lon) = if (x in 39.0..43.0 && y !in 39.0..43.0) x to y else y to x
                        a.put(JSONObject().put("n", r["DURAKADI"].orEmpty()).put("lat", lat).put("lon", lon))
                    }
                }
                o.put(yon, a)
            }
            o.toString()
        } ?: return@withContext null
        runCatching {
            val o = JSONObject(raw)
            fun dirOf(k: String): Tekulas.TDir {
                val a = o.optJSONArray(k) ?: JSONArray()
                val st = (0 until a.length()).map { a.getJSONObject(it).let { s -> Tekulas.TStop(s.optString("n"), s.getDouble("lat"), s.getDouble("lon")) } }
                val label = if (st.size >= 2) st.first().name + " → " + st.last().name else ""
                return Tekulas.TDir(label, st, st.map { doubleArrayOf(it.lon, it.lat) })
            }
            Tekulas.TRoute(Tekulas.TLine(0, l.code + " " + l.name), dirOf("G"), dirOf("D")).takeIf { it.go.stops.size >= 2 || it.back.stops.size >= 2 }
        }.getOrNull()?.also { routeMem[l.code] = it }
    }

    private val roadMem = java.util.concurrent.ConcurrentHashMap<String, Tekulas.TRoute>()
    /** The line with the road it drives between its stops (looked up once and kept): the line and its buses then lie on the streets. */
    suspend fun roads(l: ILine): Tekulas.TRoute? = withContext(Dispatchers.IO) {
        roadMem[l.code]?.let { return@withContext it }
        val r = route(l) ?: return@withContext null
        suspend fun on(d: Tekulas.TDir, k: String) = LineRoads.through(dir?.let { File(it, "w_${safe(l.code)}_$k.json") }, d.path)?.let { Tekulas.TDir(d.label, d.stops, it) } ?: d
        Tekulas.TRoute(r.line, on(r.go, "G"), on(r.back, "D")).also { roadMem[l.code] = it; routeMem[l.code] = it }
    }

    private val planMem = java.util.concurrent.ConcurrentHashMap<String, JSONArray>()
    private fun plan(l: ILine): JSONArray? = planMem[l.code] ?: cached("p_${safe(l.code)}.json", 3 * DAY) {
        jsonOf(soap("UlasimAnaVeri/PlanlananSeferSaati.asmx", "GetPlanlananSeferSaati_json", mapOf("HatKodu" to l.code)), "GetPlanlananSeferSaati_json")?.toString()
    }?.let { runCatching { JSONArray(it) }.getOrNull() }?.also { planMem[l.code] = it }

    /** The planned departures from the line's first stop in direction [dir] on the day of [on], in minutes after midnight. */
    suspend fun departures(l: ILine, dir: Int, on: Calendar): List<Int> = withContext(Dispatchers.IO) {
        val a = plan(l) ?: return@withContext emptyList(); val yon = if (dir == 0) "G" else "D"
        val type = when (on.get(Calendar.DAY_OF_WEEK)) { Calendar.SATURDAY -> "C"; Calendar.SUNDAY -> "P"; else -> "I" }
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.optString("SYON").startsWith(yon) && it.optString("SGUNTIPI") == type }
            .mapNotNull { r -> val p = r.optString("DT").split(':'); val h = p.getOrNull(0)?.trim()?.toIntOrNull(); val m = p.getOrNull(1)?.trim()?.take(2)?.toIntOrNull(); if (h == null || m == null) null else h * 60 + m }
            .distinct().sorted()
    }

    /** The next planned departures from the line's first stop in direction [dir] (0 = G, 1 = D), as "HH:MM", rolling to tomorrow. */
    suspend fun nextTimes(l: ILine, dir: Int, n: Int = 5): List<String> = withContext(Dispatchers.IO) {
        val a = plan(l) ?: return@withContext emptyList()
        val yon = if (dir == 0) "G" else "D"
        val out = ArrayList<String>(); val now = Calendar.getInstance(TZ)
        for (ahead in 0..2) {
            val c = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, ahead) }
            val type = when (c.get(Calendar.DAY_OF_WEEK)) { Calendar.SATURDAY -> "C"; Calendar.SUNDAY -> "P"; else -> "I" }
            val from = if (ahead == 0) now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) else -1
            val mins = (0 until a.length()).mapNotNull { a.optJSONObject(it) }
                .filter { it.optString("SYON").startsWith(yon) && it.optString("SGUNTIPI") == type }
                .mapNotNull { r -> r.optString("DT").split(':').takeIf { it.size >= 2 }?.let { p -> p[0].trim().toIntOrNull()?.let { h -> p[1].trim().take(2).toIntOrNull()?.let { m -> h * 60 + m } } } }
                .filter { it > from }.distinct().sorted()
            for (m in mins) { if (out.size >= n) break; out += (if (ahead == 0) "" else Tekulas.dayName(ahead, c) + " ") + "%02d:%02d".format(m / 60, m % 60) }
            if (out.size >= n) break
        }
        out
    }

    /** Where the line's buses are now. İETT sends a position about every half minute and no direction (OnLine works it out from the road). */
    suspend fun live(l: ILine): List<Tekulas.Vehicle> = withContext(Dispatchers.IO) {
        val a = runCatching { jsonOf(soap("FiloDurum/SeferGerceklesme.asmx", "GetHatOtoKonum_json", mapOf("HatKodu" to l.code)), "GetHatOtoKonum_json") }.getOrNull()
            ?: return@withContext emptyList()
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TZ }
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            fun f(vararg k: String) = k.firstNotNullOfOrNull { key -> o.keys().asSequence().firstOrNull { it.equals(key, true) }?.let { o.optString(it) } }.orEmpty()
            val lat = f("enlem").replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            val lon = f("boylam").replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            if (lat == 0.0 || !inArea(lat, lon)) return@mapNotNull null
            val id = f("kapino")
            val at = runCatching { fmt.parse(f("son_konum_zamani").replace('T', ' ').take(19))!!.time }.getOrDefault(0L)
            Tekulas.Vehicle(id, lat, lon, 0f, 0, at, known = false)
        }
    }
}

/** Cities whose whole network (buses, metro, tram, dolmuş) is fetched from OpenStreetMap when the map is over them. */
object TransitCities {
    class City(val id: String, val en: String, val tr: String, val s: Double, val w: Double, val n: Double, val e: Double) {
        fun has(lat: Double, lon: Double) = lat in s..n && lon in w..e
    }
    val all = listOf(
        City("adana", "Adana", "Adana", 36.88, 35.15, 37.12, 35.52),
        City("ankara", "Ankara", "Ankara", 39.78, 32.55, 40.08, 33.05),
        City("izmir", "İzmir", "İzmir", 38.28, 26.95, 38.62, 27.35),
        City("bursa", "Bursa", "Bursa", 40.12, 28.85, 40.30, 29.25),
        City("antalya", "Antalya", "Antalya", 36.82, 30.55, 37.02, 30.85),
        City("konya", "Konya", "Konya", 37.80, 32.38, 38.00, 32.62),
        City("mersin", "Mersin", "Mersin", 36.72, 34.45, 36.88, 34.75),
        City("gaziantep", "Gaziantep", "Gaziantep", 36.98, 37.25, 37.15, 37.50),
        City("kayseri", "Kayseri", "Kayseri", 38.65, 35.35, 38.80, 35.62),
        City("eskisehir", "Eskişehir", "Eskişehir", 39.72, 30.42, 39.82, 30.62),
    )
    fun at(lat: Double, lon: Double) = all.firstOrNull { it.has(lat, lon) }
    /** The city group a place belongs to: "ist", "tek", a city id, or "" for anywhere else. */
    fun group(lat: Double, lon: Double) = when { lat > 41.2 && lon in 26.5..28.1 && Tekulas.inArea(lat, lon) -> "tek" /* Çerkezköy and Kapaklı lie inside Istanbul's box */; Iett.inArea(lat, lon) -> "ist"; Tekulas.inArea(lat, lon) -> "tek"; else -> at(lat, lon)?.id ?: "" }
    fun name(g: String) = when (g) { "ist" -> tr("Istanbul", "İstanbul"); "tek" -> "Tekirdağ"; "" -> tr("Other", "Diğer"); else -> all.firstOrNull { it.id == g }?.let { tr(it.en, it.tr) } ?: g }
}

/**
 * The city whose starred lines stand under the search box, read again each time the map comes to rest ([tick]): the row was read once when the map opened,
 * so Tekirdağ's buses stayed on top after the person had come to Istanbul. Null until the map is there. Lines of another city held open are let go.
 */
@androidx.compose.runtime.Composable
internal fun rememberFavCity(map: org.maplibre.android.maps.MapLibreMap?, tick: () -> Int): String? {
    val t = tick()
    val city = androidx.compose.runtime.remember(map, t) { map?.cameraPosition?.target?.let { TransitCities.group(it.latitude, it.longitude) } }
    androidx.compose.runtime.LaunchedEffect(city) { if (city != null) ExtraLines.on.values.map { it.first }.filter { it.city != city }.forEach { ExtraLines.on.remove(ExtraLines.id(it)) } }
    return city
}

/** Transit lines the person stars: kept on the phone per city; under the search box only the city the map is over shows its own. */
object TransitFavs {
    class Fav(val src: String, val key: String, val short: String, val name: String, val kind: String, val city: String = when (src) { "i" -> "ist"; "t" -> "tek"; else -> "" })
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun all(c: Context): List<Fav> = runCatching {
        val a = JSONArray(sp(c).getString("transit_favs", "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o ->
            val src = o.getString("s")
            Fav(src, o.getString("k"), o.optString("sh"), o.optString("n"), o.optString("kd", "bus"), o.optString("c").ifBlank { when (src) { "i" -> "ist"; "t" -> "tek"; else -> "" } })
        } }
    }.getOrDefault(emptyList())
    /** The favourites of one city group. */
    fun of(c: Context, city: String) = all(c).filter { it.city == city }
    fun has(c: Context, src: String, key: String) = all(c).any { it.src == src && it.key == key }
    fun toggle(c: Context, f: Fav): Boolean {
        val l = all(c); val on = l.none { it.src == f.src && it.key == f.key }
        val n = if (on) l + f else l.filterNot { it.src == f.src && it.key == f.key }
        val a = JSONArray(); n.forEach { a.put(JSONObject().put("s", it.src).put("k", it.key).put("sh", it.short).put("n", it.name).put("kd", it.kind).put("c", it.city)) }
        sp(c).edit().putString("transit_favs", a.toString()).apply()
        return on
    }
    /** The order of one city's favourites changed: they take their places among the others in the new order. */
    fun reorder(c: Context, ordered: List<Fav>) {
        val keys = ordered.map { it.src + "|" + it.key }.toSet()
        val it2 = ordered.iterator()
        val n = all(c).map { f -> if (f.src + "|" + f.key in keys && it2.hasNext()) it2.next() else f }
        val a = JSONArray(); n.forEach { a.put(JSONObject().put("s", it.src).put("k", it.key).put("sh", it.short).put("n", it.name).put("kd", it.kind).put("c", it.city)) }
        sp(c).edit().putString("transit_favs", a.toString()).apply()
    }
    /** A favourite tapped under the search box: the transit panel opens on it. */
    @Volatile var pending: Fav? = null
}
