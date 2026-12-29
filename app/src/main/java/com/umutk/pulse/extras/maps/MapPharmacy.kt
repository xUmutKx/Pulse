package com.umutk.pulse.extras.maps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.maps.Style
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * On-duty pharmacies (nöbetçi eczaneler) around the person, as their own layer with a pharmacy pin, nearest first.
 *
 * The list of tonight's pharmacies comes from the person's CollectAPI key when they typed one (Maps settings > Keys), else from the
 * public duty list of the province (eczaneler.gen.tr, which copies the chambers of pharmacists' lists). Those lists give names and
 * addresses only, so each pharmacy is found on OpenStreetMap by its name near its district, or by its address. Outside Turkey (or when
 * no list answers) the pharmacies that OpenStreetMap marks as open around the clock stand in.
 */
object Pharmacy {
    private const val UA = "Pulse-Maps/1.0 (Android)"
    const val KEY_ID = "collectapi"

    class Duty(val name: String, val address: String, val phone: String, val district: String, val lat: Double, val lon: Double,
               val meters: Double, val exact: Boolean, val allDay: Boolean = false)

    /** a search that only asks for a pharmacy: "eczane", "nöbetçi eczane", "pharmacy", "en yakın eczane" */
    fun isPharmacyWord(q: String): Boolean {
        val t = q.lowercase(java.util.Locale("tr")).replace('ç', 'c').replace('ö', 'o').replace('ı', 'i').replace('ş', 's').replace('ü', 'u').replace('ğ', 'g').trim()
        return Regex("^(en yakin |yakin(daki)? )?(nobetci )?(eczane(ler|si)?|pharmac(y|ies)|chemist)( nerede| acik)?$").matches(t)
    }

    /** Turkish pharmacies keep 9:00 to 19:00 on weekdays and Saturdays; outside that only the on-duty ones are open */
    fun normalHours(now: java.util.Calendar = java.util.Calendar.getInstance()): Boolean {
        if (now.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY) return false
        val m = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        return m in (9 * 60)..(19 * 60)
    }

    fun radiusKm(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getInt("pharm_km", 30)
    fun setRadiusKm(c: Context, km: Int) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putInt("pharm_km", km).apply()

    private fun http(url: String, headers: Map<String, String> = emptyMap(), post: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "tr,en")
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        c.connectTimeout = 12000; c.readTimeout = 30000
        try {
            if (post != null) { c.requestMethod = "POST"; c.doOutput = true; c.outputStream.use { it.write(post.toByteArray()) } }
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    fun meters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val r = 6371000.0; val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
        val h = sin(dLat / 2).let { it * it } + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * sin(dLon / 2).let { it * it }
        return 2 * r * asin(sqrt(h))
    }

    /** Turkish letters to plain ones, lower case: "Şişli" -> "sisli". */
    fun fold(s: String): String {
        val t = s.replace('İ', 'i').replace('I', 'ı').lowercase()
            .replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ü', 'u').replace('ö', 'o').replace('ç', 'c').replace('â', 'a').replace('î', 'i').replace('û', 'u')
        return Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
    }
    /** A pharmacy's name without "Eczanesi", dots and spaces, to compare a list's name with the map's. */
    fun key(name: String) = fold(name).replace(Regex("\\b(eczanesi|eczanes|eczane|ecz|eczacilik|pharmacy|apotheke)\\b\\.?"), " ")
        .replace(Regex("[^a-z0-9]+"), "")

    private class Cache(val at: Long, val prov: String, val list: List<Duty>, val cLat: Double, val cLon: Double)
    @Volatile private var cache: Cache? = null
    @Volatile var lastSource: String = ""

    /** Tonight's pharmacies within [km] of the point, nearest first. */
    suspend fun near(c: Context, lat: Double, lon: Double, km: Int = radiusKm(c)): List<Duty> = withContext(Dispatchers.IO) {
        cache?.let { ch ->
            if (System.currentTimeMillis() - ch.at < 20 * 60_000L && meters(lat, lon, ch.cLat, ch.cLon) < 3000)
                return@withContext ch.list.map { d -> Duty(d.name, d.address, d.phone, d.district, d.lat, d.lon, meters(lat, lon, d.lat, d.lon), d.exact, d.allDay) }
                    .filter { it.meters <= km * 1000.0 }.sortedBy { it.meters }
        }
        val (country, prov) = province(c, lat, lon)
        val osm = runCatching { osmPharmacies(lat, lon, km) }.getOrDefault(emptyList())
        var list: List<Duty> = emptyList()
        if (country == "tr" && prov.isNotBlank()) {
            // one list after another until one answers: the person's own CollectAPI key, then the public duty pages
            val raw = runCatching { collect(c, prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "CollectAPI" }
                ?: runCatching { mapsPage("https://www.posta.com.tr/nobetci-eczaneler/${slug(prov)}/", prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "Posta" }
                ?: runCatching { mapsPage("https://www.gazetevatan.com/nobetci-eczaneler/${slug(prov)}/", prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "Vatan" }
                ?: runCatching { genTr(prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "eczaneler.gen.tr" }
                ?: runCatching { byNames(http("https://www.haberturk.com/nobetci-eczaneler/${slug(prov)}"), prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "Habertürk" }
                ?: emptyList()
            list = place(raw, prov, osm, lat, lon)
        }
        if (list.isEmpty()) {
            // no duty list here: the pharmacies OpenStreetMap marks as open day and night
            lastSource = "OpenStreetMap"
            list = osm.filter { it.allDay }
        }
        val out = list.map { d -> Duty(d.name, d.address, d.phone, d.district, d.lat, d.lon, meters(lat, lon, d.lat, d.lon), d.exact, d.allDay) }
        cache = Cache(System.currentTimeMillis(), prov, out, lat, lon)
        out.filter { it.meters <= km * 1000.0 }.sortedBy { it.meters }
    }

    /** A pharmacy from a duty list, before it has a place. */
    private class Raw(val name: String, val district: String, val address: String, val phone: String, val lat: Double? = null, val lon: Double? = null)

    /** CollectAPI's duty pharmacies, with the person's own key. */
    private fun collect(c: Context, prov: String): List<Raw> {
        val k = MapKeys.get(c, KEY_ID).takeIf { it.isNotBlank() } ?: return emptyList()
        val auth = if (k.startsWith("apikey", true)) k else "apikey $k"
        val o = JSONObject(http("https://api.collectapi.com/health/dutyPharmacy?il=" + URLEncoder.encode(prov, "UTF-8"),
            mapOf("authorization" to auth, "content-type" to "application/json")))
        val a = o.optJSONArray("result") ?: return emptyList()
        return (0 until a.length()).map { i ->
            val p = a.getJSONObject(i)
            val loc = p.optString("loc").split(',').mapNotNull { it.trim().toDoubleOrNull() }
            Raw(p.optString("name"), p.optString("dist"), p.optString("address"), p.optString("phone"), loc.getOrNull(0), loc.getOrNull(1))
        }.filter { it.name.isNotBlank() }
    }

    internal fun slug(prov: String) = fold(prov).replace(Regex("[^a-z0-9]+"), "-").trim('-')

    /** Country code and province of a point: the phone's own geocoder, then Nominatim, then (in Turkey) the nearest province seat. */
    internal fun province(c: Context, lat: Double, lon: Double): Pair<String, String> {
        val clean = { s: String? -> s.orEmpty().replace(Regex("(?i)(\\s+(ili|il)|\\s*province)$"), "").trim() }
        runCatching {
            @Suppress("DEPRECATION")
            val a = android.location.Geocoder(c, java.util.Locale("tr", "TR")).getFromLocation(lat, lon, 1)?.firstOrNull()
            if (a != null && !a.countryCode.isNullOrBlank() && !a.adminArea.isNullOrBlank()) return a.countryCode.lowercase() to clean(a.adminArea)
        }
        runCatching {
            val a = JSONObject(http("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=10&addressdetails=1&lat=$lat&lon=$lon")).optJSONObject("address")
            val p = a?.let { x -> listOf("province", "state", "city").map { x.optString(it) }.firstOrNull { it.isNotBlank() } }
            if (a != null && !p.isNullOrBlank()) return a.optString("country_code") to clean(p)
        }
        // offline: inside Turkey's box, the nearest of the 81 province seats
        if (lat in 35.8..42.2 && lon in 25.6..44.9)
            return "tr" to SEATS.minBy { meters(lat, lon, it.second, it.third) }.first
        return "" to ""
    }

    private val SEATS = listOf(
        Triple("Adana", 37.00, 35.32), Triple("Adıyaman", 37.76, 38.28), Triple("Afyonkarahisar", 38.76, 30.54), Triple("Ağrı", 39.72, 43.05),
        Triple("Amasya", 40.65, 35.83), Triple("Ankara", 39.93, 32.86), Triple("Antalya", 36.89, 30.71), Triple("Artvin", 41.18, 41.82),
        Triple("Aydın", 37.85, 27.85), Triple("Balıkesir", 39.65, 27.88), Triple("Bilecik", 40.14, 29.98), Triple("Bingöl", 38.88, 40.50),
        Triple("Bitlis", 38.40, 42.11), Triple("Bolu", 40.74, 31.61), Triple("Burdur", 37.72, 30.29), Triple("Bursa", 40.19, 29.06),
        Triple("Çanakkale", 40.15, 26.41), Triple("Çankırı", 40.60, 33.62), Triple("Çorum", 40.55, 34.95), Triple("Denizli", 37.78, 29.09),
        Triple("Diyarbakır", 37.91, 40.24), Triple("Edirne", 41.68, 26.56), Triple("Elazığ", 38.67, 39.22), Triple("Erzincan", 39.75, 39.49),
        Triple("Erzurum", 39.90, 41.27), Triple("Eskişehir", 39.78, 30.52), Triple("Gaziantep", 37.07, 37.38), Triple("Giresun", 40.91, 38.39),
        Triple("Gümüşhane", 40.46, 39.48), Triple("Hakkari", 37.57, 43.74), Triple("Hatay", 36.20, 36.16), Triple("Isparta", 37.76, 30.55),
        Triple("Mersin", 36.81, 34.64), Triple("İstanbul", 41.01, 28.98), Triple("İzmir", 38.42, 27.14), Triple("Kars", 40.60, 43.10),
        Triple("Kastamonu", 41.38, 33.78), Triple("Kayseri", 38.73, 35.48), Triple("Kırklareli", 41.73, 27.22), Triple("Kırşehir", 39.15, 34.16),
        Triple("Kocaeli", 40.77, 29.92), Triple("Konya", 37.87, 32.48), Triple("Kütahya", 39.42, 29.98), Triple("Malatya", 38.35, 38.31),
        Triple("Manisa", 38.61, 27.43), Triple("Kahramanmaraş", 37.58, 36.94), Triple("Mardin", 37.31, 40.74), Triple("Muğla", 37.22, 28.36),
        Triple("Muş", 38.75, 41.49), Triple("Nevşehir", 38.62, 34.71), Triple("Niğde", 37.97, 34.68), Triple("Ordu", 40.98, 37.88),
        Triple("Rize", 41.03, 40.52), Triple("Sakarya", 40.78, 30.40), Triple("Samsun", 41.29, 36.33), Triple("Siirt", 37.93, 41.94),
        Triple("Sinop", 42.03, 35.15), Triple("Sivas", 39.75, 37.02), Triple("Tekirdağ", 40.98, 27.51), Triple("Tokat", 40.31, 36.55),
        Triple("Trabzon", 41.00, 39.72), Triple("Tunceli", 39.11, 39.55), Triple("Şanlıurfa", 37.17, 38.79), Triple("Uşak", 38.68, 29.41),
        Triple("Van", 38.50, 43.38), Triple("Yozgat", 39.82, 34.81), Triple("Zonguldak", 41.45, 31.79), Triple("Aksaray", 38.37, 34.03),
        Triple("Bayburt", 40.26, 40.23), Triple("Karaman", 37.18, 33.22), Triple("Kırıkkale", 39.85, 33.51), Triple("Batman", 37.89, 41.13),
        Triple("Şırnak", 37.52, 42.46), Triple("Bartın", 41.63, 32.34), Triple("Ardahan", 41.11, 42.70), Triple("Iğdır", 39.92, 44.04),
        Triple("Yalova", 40.66, 29.27), Triple("Karabük", 41.20, 32.62), Triple("Kilis", 36.72, 37.12), Triple("Osmaniye", 37.07, 36.25),
        Triple("Düzce", 40.84, 31.16))

    private val PHONE = Regex("0\\s*\\(?\\d{3}\\)?\\s*\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}")
    private val GENERIC = setOf("nobetci eczane", "eczane", "nobetci eczanesi", "en yakin nobetci eczane")
    private val NAME = Regex("(?i)^.{2,70}ecz(\\.|ane(si)?)?$")

    /** A page's text as lines, tags and entities gone. */
    private fun lines(html: String) = strip(html.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        .replace(Regex("(?i)<br\\s*/?>|</div>|</p>|</span>|</td>|</li>|</h\\d>|</a>|</strong>|</b>"), "\n"))
        .lines().map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.isNotBlank() }

    /** One pharmacy's name, district, address and phone out of its lines. */
    private fun record(ls: List<String>, prov: String, lat: Double? = null, lon: Double? = null, last: Boolean = false): Raw? {
        val names = ls.filter { NAME.matches(fold(it)) && fold(it) !in GENERIC }
        val name = (if (last) names.lastOrNull() else names.firstOrNull()) ?: return null
        val rest = ls.dropWhile { it != name }.drop(1)
        val ph = rest.firstNotNullOfOrNull { PHONE.find(it)?.value }.orEmpty()
        val pf = fold(prov)
        val address = rest.filter { !PHONE.matches(it) && it.length > 10 && !NAME.matches(fold(it)) }
            .maxByOrNull { (if (fold(it).contains("/ $pf") || fold(it).contains("mah")) 1000 else 0) + it.length }.orEmpty()
        // "… Ceyhan / Adana": the word before the province is the district
        val dist = Regex("([^,/]+?)\\s*/\\s*\\S+\\s*$").find(address)?.groupValues?.get(1)?.trim()?.split(' ')?.lastOrNull()
            ?.takeIf { fold(it) != pf } ?: rest.firstOrNull { it.length in 3..24 && it.none(Char::isDigit) && !NAME.matches(fold(it)) && fold(it) != pf }.orEmpty()
        return Raw(name, dist, address, ph, lat, lon)
    }

    /** A duty page whose every pharmacy has a "show on the map" link with its coordinates (posta.com.tr, gazetevatan.com). */
    private fun mapsPage(url: String, prov: String): List<Raw> {
        val html = http(url)
        val pin = Regex("(?i)(?:query=|[?&]q=|/@|ll=|destination=)(-?\\d{1,2}\\.\\d{3,})(?:,|%2C)\\s*(-?\\d{1,3}\\.\\d{3,})")
        val hits = pin.findAll(html).toList()
        if (hits.isEmpty()) return byNames(html, prov)
        val out = ArrayList<Raw>()
        var from = 0
        var lastAt = ""
        for (m in hits) {
            val at = m.groupValues[1] + "," + m.groupValues[2]
            val seg = html.substring(from, m.range.first)
            from = m.range.last + 1
            // the same pharmacy's second map link: nothing new in between
            if (at == lastAt && lines(seg).none { NAME.matches(fold(it)) }) continue
            lastAt = at
            val la = m.groupValues[1].toDoubleOrNull(); val lo = m.groupValues[2].toDoubleOrNull()
            record(lines(seg), prov, la?.takeIf { it in 35.0..43.0 }, lo?.takeIf { it in 25.0..45.5 }, last = true)?.let { out += it }
        }
        return out.distinctBy { key(it.name) + "|" + fold(it.district) }
    }

    /** A duty page with names, addresses and phones but no places: one pharmacy from each name to the next. */
    private fun byNames(html: String, prov: String): List<Raw> {
        val ls = lines(html)
        val starts = ls.indices.filter { NAME.matches(fold(ls[it])) }
        return starts.mapIndexedNotNull { i, s -> record(ls.subList(s, if (i + 1 < starts.size) starts[i + 1] else minOf(ls.size, s + 12)), prov) }
            .filter { it.phone.isNotBlank() || it.address.isNotBlank() }
            .distinctBy { key(it.name) + "|" + fold(it.district) }
    }

    /** The province's public duty list (eczaneler.gen.tr/nobetci-<il>): each pharmacy's name, district, address and phone. */
    private fun genTr(prov: String): List<Raw> {
        val slug = fold(prov).replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val html = http("https://www.eczaneler.gen.tr/nobetci-$slug")
        return parseGenTr(html, slug)
    }

    private fun parseGenTr(html: String, slug: String): List<Raw> {
        // only today's list: the page also carries tomorrow's (and yesterday's) in other tabs
        val body = Regex("(?is)id=\"nav-bugun\"(.*?)(id=\"nav-yarin\"|id=\"nav-dun\"|$)").find(html)?.groupValues?.get(1) ?: html
        val link = Regex("(?is)<a[^>]+href=\"(?:https?://[^\"]*)?/eczane/([^\"]+)\"[^>]*>(.*?)</a>")
        val hits = link.findAll(body).toList()
        val phone = Regex("0\\s*\\(?\\d{3}\\)?\\s*\\d{3}[\\s-]?\\d{2}[\\s-]?\\d{2}")
        val out = ArrayList<Raw>()
        hits.forEachIndexed { i, m ->
            val name = strip(m.groupValues[2]).trim()
            if (name.isBlank()) return@forEachIndexed
            val end = if (i + 1 < hits.size) hits[i + 1].range.first else minOf(body.length, m.range.last + 3000)
            val chunk = body.substring(m.range.last + 1, end)
            val lines = strip(chunk.replace(Regex("(?i)<br\\s*/?>|</div>|</p>|</span>|</td>"), "\n")).lines().map { it.trim() }.filter { it.isNotBlank() }
            val ph = phone.find(chunk.replace(Regex("<[^>]+>"), " "))?.value.orEmpty()
            val address = lines.firstOrNull { it.length > 8 && !phone.matches(it) && !it.startsWith("→") }.orEmpty()
            // the link holds the district: /eczane/<il>-<ilçe>-<name>
            val path = m.groupValues[1].removePrefix("$slug-")
            val dist = lines.firstOrNull { it.contains("/") || it.contains(" - ") }?.let { l -> l.substringAfterLast('/').substringBefore(" - ").trim() }
                ?.takeIf { it.isNotBlank() && it.length < 30 && fold(it).replace(Regex("[^a-z]"), "") != slug.replace("-", "") }
                ?: path.substringBefore('-').replaceFirstChar { it.uppercase() }
            out += Raw(name, dist, address, ph)
        }
        return out.distinctBy { key(it.name) + "|" + fold(it.district) }
    }
    private fun strip(s: String) = s.replace(Regex("<[^>]+>"), "").replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"").replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { r -> r.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }

    /** Every pharmacy OpenStreetMap knows within [km]: its name, place and whether it is open day and night. */
    private fun osmPharmacies(lat: Double, lon: Double, km: Int): List<Duty> {
        val q = "[out:json][timeout:40];nwr[\"amenity\"=\"pharmacy\"](around:${km * 1000},$lat,$lon);out center tags;"
        val txt = Overpass.query(q, 45000)
        val a = JSONObject(txt).optJSONArray("elements") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val e = a.getJSONObject(i); val t = e.optJSONObject("tags") ?: JSONObject()
            val la = if (e.has("lat")) e.getDouble("lat") else e.optJSONObject("center")?.optDouble("lat") ?: return@mapNotNull null
            val lo = if (e.has("lon")) e.getDouble("lon") else e.optJSONObject("center")?.optDouble("lon") ?: return@mapNotNull null
            val name = t.optString("name").ifBlank { return@mapNotNull null }
            val addr = listOf(t.optString("addr:street"), t.optString("addr:housenumber")).filter { it.isNotBlank() }.joinToString(" ")
            Duty(name, addr, t.optString("phone").ifBlank { t.optString("contact:phone") }, t.optString("addr:district").ifBlank { t.optString("addr:city") },
                la, lo, 0.0, true, t.optString("opening_hours").contains("24/7"))
        }
    }

    private val centres = HashMap<String, Pair<Double, Double>?>()
    private fun geocode(q: String): Pair<Double, Double>? = synchronized(centres) { if (centres.containsKey(q)) return centres[q] }.let {
        val r = runCatching {
            Thread.sleep(1100)   // Nominatim: one ask a second
            val a = JSONArray(http("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&countrycodes=tr&q=" + URLEncoder.encode(q, "UTF-8")))
            if (a.length() == 0) null else a.getJSONObject(0).let { it.getString("lat").toDouble() to it.getString("lon").toDouble() }
        }.getOrNull()
        synchronized(centres) { centres[q] = r }; r
    }

    /** Each listed pharmacy on the map: its own coordinates, its namesake on OpenStreetMap near its district, its address, its district. */
    private fun place(raw: List<Raw>, prov: String, osm: List<Duty>, lat: Double, lon: Double): List<Duty> {
        val byKey = osm.groupBy { key(it.name) }
        var lookups = 0
        return raw.mapNotNull { r ->
            if (r.lat != null && r.lon != null) return@mapNotNull Duty(r.name, r.address, r.phone, r.district, r.lat, r.lon, 0.0, true)
            val centre = if (r.district.isNotBlank()) geocode("${r.district}, $prov") else null
            val k = key(r.name)
            val cands = byKey[k].orEmpty().ifEmpty { if (k.length >= 5) osm.filter { o -> key(o.name).let { it.length >= 5 && (it.contains(k) || k.contains(it)) } } else emptyList() }
            val ref = centre ?: (lat to lon)
            val best = cands.minByOrNull { meters(ref.first, ref.second, it.lat, it.lon) }?.takeIf { meters(ref.first, ref.second, it.lat, it.lon) < 9000 }
            if (best != null) return@mapNotNull Duty(r.name, r.address.ifBlank { best.address }, r.phone.ifBlank { best.phone }, r.district, best.lat, best.lon, 0.0, true)
            // not on the map by name: its address (a few at a time, the geocoder is slow by rule), else the middle of its district
            val byAddr = if (lookups < 12 && r.address.isNotBlank()) { lookups++; geocode("${r.address}, ${r.district}, $prov") } else null
            val at = byAddr ?: centre ?: return@mapNotNull null
            Duty(r.name, r.address, r.phone, r.district, at.first, at.second, 0.0, byAddr != null)
        }
    }

    fun geoJson(list: List<Duty>): String = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply {
        list.forEachIndexed { i, d ->
            put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("n", d.name.removeSuffix(" Eczanesi")).put("i", i))
                .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(d.lon).put(d.lat))))
        }
    }).toString()

    /** The pharmacy pin: a red rounded sign with a white "E" (as on Turkish pharmacies' signs) and a point at the bottom. */
    fun pin(dens: Float): Bitmap {
        val w = (30 * dens).toInt(); val h = (38 * dens).toInt()
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val cv = android.graphics.Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0x55000000; cv.drawOval(RectF(w * .3f, h * .9f, w * .7f, h * 1f), p)
        val path = android.graphics.Path().apply { moveTo(w * .36f, h * .74f); lineTo(w * .5f, h * .93f); lineTo(w * .64f, h * .74f); close() }
        p.color = 0xFFFFFFFF.toInt(); cv.drawRoundRect(RectF(0f, 0f, w.toFloat(), w.toFloat()), w * .26f, w * .26f, p); cv.drawPath(path, p)
        p.color = 0xFFE30A17.toInt(); cv.drawRoundRect(RectF(w * .08f, w * .08f, w * .92f, w * .92f), w * .2f, w * .2f, p)
        val path2 = android.graphics.Path().apply { moveTo(w * .4f, h * .72f); lineTo(w * .5f, h * .86f); lineTo(w * .6f, h * .72f); close() }
        cv.drawPath(path2, p)
        p.color = 0xFFFFFFFF.toInt(); p.textAlign = Paint.Align.CENTER; p.textSize = w * .62f; p.typeface = android.graphics.Typeface.DEFAULT_BOLD
        cv.drawText("E", w / 2f, w * .5f - (p.descent() + p.ascent()) / 2, p)
        return b
    }

    const val SRC = "pulse-pharm"
    const val LAYER = "pulse-pharm-pin"
    fun install(s: Style, dens: Float, dark: Boolean) {
        runCatching {
            s.addImage("pulse-pharm-icon", pin(dens))
            s.addSource(GeoJsonSource(SRC, JSONObject().put("type", "FeatureCollection").put("features", JSONArray()).toString()))
            s.addLayer(SymbolLayer(LAYER, SRC).withProperties(
                PropertyFactory.iconImage("pulse-pharm-icon"), PropertyFactory.iconAnchor(org.maplibre.android.style.layers.Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.textField(Expression.step(Expression.zoom(), Expression.literal(""), Expression.stop(13.5, Expression.get("n")))),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(12f), PropertyFactory.textAnchor("top"),
                PropertyFactory.textOffset(arrayOf(0f, 0.3f)), PropertyFactory.textOptional(true),
                PropertyFactory.textColor(if (dark) "#FFFFFF" else "#7A0610"), PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.textHaloWidth(1.6f)))
        }
    }
    fun show(s: Style?, list: List<Duty>) { runCatching { (s?.getSource(SRC) as? GeoJsonSource)?.setGeoJson(geoJson(list)) } }
    fun clear(s: Style?) = show(s, emptyList())
}

/** The pharmacy button's own sign: the red rounded "E" sign. */
@Composable
fun PharmGlyph(size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawRoundRect(Color(0xFFE30A17), Offset(w * .1f, w * .1f), Size(w * .8f, w * .8f), CornerRadius(w * .2f, w * .2f))
        val c = Color.White; val t = w * .11f
        drawRect(c, Offset(w * .33f, w * .27f), Size(t, w * .46f))
        drawRect(c, Offset(w * .33f, w * .27f), Size(w * .36f, t))
        drawRect(c, Offset(w * .33f, w * .445f), Size(w * .3f, t))
        drawRect(c, Offset(w * .33f, w * .62f), Size(w * .36f, t))
    }
}

/** Tonight's pharmacies, nearest first: a tap shows it on the map and opens it as the place (its route), the phone icon calls it. */
@Composable
fun PharmacySheet(style: Style?, amoled: Boolean, me: Pair<Double, Double>?, centre: Pair<Double, Double>?, visible: Boolean, modifier: Modifier = Modifier,
                  onList: (List<Pharmacy.Duty>) -> Unit = {}, open: (Place) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val bg = if (amoled) Color.Black else T.panel
    var km by remember { mutableIntStateOf(Pharmacy.radiusKm(ctx)) }
    var list by remember { mutableStateOf<List<Pharmacy.Duty>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val at = me ?: centre
    LaunchedEffect(km, tick, at?.first?.let { (it * 100).toInt() }, at?.second?.let { (it * 100).toInt() }) {
        val p = at ?: return@LaunchedEffect
        failed = false; list = null
        val r = runCatching { Pharmacy.near(ctx, p.first, p.second, km) }.getOrNull()
        if (r == null) failed = true
        list = r.orEmpty()
        Pharmacy.show(style, list.orEmpty()); onList(list.orEmpty())
    }
    DisposableEffect(style) { onDispose { runCatching { Pharmacy.clear(style) } } }
    // the list is asked again every 20 minutes while it is open (the duty changes in the morning)
    LaunchedEffect(Unit) { while (true) { delay(20 * 60_000L); tick++ } }
    // a pharmacy opened as the place: its pins stay on the map, the list waits under the place card
    if (!visible) return

    // the same bar as the place card: a tap or a drag moves it between three heights, a drag down from the lowest leaves only the name
    val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    var level by remember { mutableIntStateOf(0) }
    Column(modifier.fillMaxWidth().heightIn(max = (screenH * when (level) { -1, 0 -> 0.42f; 1 -> 0.62f; else -> 0.86f }).dp)
        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(bg)
        .navigationBarsPadding().padding(horizontal = 14.dp).padding(bottom = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(22.dp).clickable { level = (level + 1) % 3 }.pointerInput(Unit) {
            var dy = 0f
            detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = {
                if (dy < -30) level = minOf(2, level + if (dy < -220) 2 else 1) else if (dy > 30) { level = maxOf(-1, level - if (dy > 220) 2 else 1) }
            }) { _, d -> dy += d }
        }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(T.sub.copy(alpha = .45f)))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PharmGlyph(26.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("On-duty pharmacies", "Nöbetçi eczaneler"), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(list?.let { l -> tr("${l.size} within $km km", "$km km içinde ${l.size}") + (Pharmacy.lastSource.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "") }
                    ?: tr("Looking…", "Bakılıyor…"), color = T.sub, fontSize = 12.sp)
            }
            // the radius: 10, 30 (the default) or 50 km
            Text("$km km", color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { km = when (km) { 10 -> 30; 30 -> 50; else -> 10 }; Pharmacy.setRadiusKm(ctx, km) }.padding(8.dp))
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { tick++ }, contentAlignment = Alignment.Center) { PIcon("refresh", T.sub, 20.dp) }
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 20.dp) }
        }
        if (level < 0) return@Column
        Spacer(Modifier.size(6.dp))
        val l = list
        when {
            at == null -> Text(tr("Location is off", "Konum kapalı"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
            l == null -> Text(tr("Looking…", "Bakılıyor…"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
            l.isEmpty() -> Text(if (failed) tr("The list could not be loaded", "Liste alınamadı") else tr("None found", "Bulunamadı"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(12.dp))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(l) { d ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { open(Place(d.name, listOf(d.address, d.district, d.phone).filter { it.isNotBlank() }.joinToString(" · "), d.lat, d.lon)) }
                        .padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOf(d.district, d.address).filter { it.isNotBlank() }.joinToString(" · "), color = T.sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(MapNav.distText(d.meters) + if (d.exact) "" else " ~", color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (d.allDay) Text("24/7", color = T.sub, fontSize = 11.sp)
                        }
                        if (d.phone.isNotBlank()) Box(Modifier.padding(start = 6.dp).size(38.dp).clip(RoundedCornerShape(10.dp)).clickable {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + d.phone.filter { it.isDigit() || it == '+' })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }, contentAlignment = Alignment.Center) { PIcon("call", T.accent, 20.dp) }
                    }
                }
            }
        }
    }
}
