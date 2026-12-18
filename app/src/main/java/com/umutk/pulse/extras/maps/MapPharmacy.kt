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
        val addr = runCatching { JSONObject(http("https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=10&addressdetails=1&lat=$lat&lon=$lon")).optJSONObject("address") }.getOrNull()
        val country = addr?.optString("country_code").orEmpty()
        val prov = addr?.let { a -> listOf("province", "state", "city").map { a.optString(it) }.firstOrNull { it.isNotBlank() } }.orEmpty()
            .replace(Regex("(?i)\\s*(ili|province)$"), "").trim()
        val osm = runCatching { osmPharmacies(lat, lon, km) }.getOrDefault(emptyList())
        var list: List<Duty> = emptyList()
        if (country == "tr" && prov.isNotBlank()) {
            val raw = runCatching { collect(c, prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "CollectAPI" }
                ?: runCatching { genTr(prov) }.getOrNull()?.takeIf { it.isNotEmpty() }?.also { lastSource = "eczaneler.gen.tr" }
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
        val txt = http("https://overpass-api.de/api/interpreter", mapOf("Content-Type" to "application/x-www-form-urlencoded"), "data=" + URLEncoder.encode(q, "UTF-8"))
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
    fun show(s: Style?, list: List<Duty>) { (s?.getSource(SRC) as? GeoJsonSource)?.setGeoJson(geoJson(list)) }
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
    DisposableEffect(style) { onDispose { Pharmacy.clear(style) } }
    // the list is asked again every 20 minutes while it is open (the duty changes in the morning)
    LaunchedEffect(Unit) { while (true) { delay(20 * 60_000L); tick++ } }
    // a pharmacy opened as the place: its pins stay on the map, the list waits under the place card
    if (!visible) return

    Column(modifier.fillMaxWidth().heightIn(max = 420.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(bg)
        .navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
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
