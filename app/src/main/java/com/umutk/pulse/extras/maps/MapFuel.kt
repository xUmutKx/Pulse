package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** The pumps of one brand (or of a whole country): a litre of petrol, diesel and LPG, null when it is not known. */
internal class PumpPrice(val brand: String, val petrol: Double?, val diesel: Double?, val lpg: Double?) { fun of(kind: Int) = when (kind) { 0 -> petrol; 1 -> diesel; else -> lpg } }
internal class Pumps(val list: List<PumpPrice>, val currency: String, val source: String, val date: String)

/**
 * What the fuel of a drive costs. The price of a litre is that of the province one starts in, brand by brand (doviz.com, today's), in the European Union the Commission's weekly
 * bulletin, in Britain the government's weekly figures; one's own price goes before all of them and is the only one where nothing is published.
 */
internal object Fuel {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private var read = false
    var on by mutableStateOf(true); private set
    /** 0 petrol, 1 diesel, 2 LPG. */ var kind by mutableStateOf(0); private set
    /** Litres for a hundred kilometres. */ var uses by mutableStateOf(7.0); private set
    /** One's own price of a litre, 0 for the published one. */ var own by mutableStateOf(0.0); private set
    var brand by mutableStateOf(""); private set
    fun init(c: Context) { if (read) return; read = true; val s = sp(c); on = s.getBoolean("fuel_on", true); kind = s.getInt("fuel_kind", 0).coerceIn(0, 2); uses = s.getFloat("fuel_uses", 7f).toDouble(); own = s.getFloat("fuel_own", 0f).toDouble(); brand = s.getString("fuel_brand", "") ?: "" }
    fun set(c: Context, on: Boolean = this.on, kind: Int = this.kind, uses: Double = this.uses, own: Double = this.own, brand: String = this.brand) { init(c); this.on = on; this.kind = kind; this.uses = uses; this.own = own; this.brand = brand
        sp(c).edit().putBoolean("fuel_on", on).putInt("fuel_kind", kind).putFloat("fuel_uses", uses.toFloat()).putFloat("fuel_own", own.toFloat()).putString("fuel_brand", brand).apply() }
    fun name(k: Int) = when (k) { 0 -> tr("Petrol", "Benzin"); 1 -> tr("Diesel", "Motorin"); else -> "LPG" }

    private class Kept(val p: Pumps?, val at: Long); private val kept = HashMap<String, Kept>()
    private fun get(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 20_000; setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)") }
    private fun page(url: String): String { val q = get(url); return try { if (q.responseCode != 200) "" else q.inputStream.bufferedReader().use { it.readText() } } finally { q.disconnect() } }

    /** The prices where a drive begins; only the name of the province goes out. Asked for again after twelve hours. */
    suspend fun at(c: Context, lat: Double, lon: Double): Pumps? = withContext(Dispatchers.IO) { runCatching { val (land, prov) = Pharmacy.province(c, lat, lon); if (land.isBlank()) return@runCatching null
        val town = if (land != "tr") "" else Pharmacy.slug(prov).let { if (it == "istanbul") (if (lon > 29.005 + (lat - 41.02) * .6) "istanbul-anadolu" else "istanbul-avrupa") else it }
        val key = if (land == "tr") "tr/$town" else if (land in EU) "eu/$land" else land
        synchronized(kept) { kept[key] }?.takeIf { System.currentTimeMillis() - it.at < 12 * 3600_000L }?.let { return@runCatching it.p }
        val p = when { land == "tr" -> turkey(town); land in EU -> europe(land); land == "gb" -> britain(); else -> null }
        if (p != null) synchronized(kept) { kept[key] = Kept(p, System.currentTimeMillis()) }; p }.getOrNull() }

    private val ROW = Regex("<tr[^>]*>(.*?)</tr>", RegexOption.DOT_MATCHES_ALL); private val CELL = Regex("<td[^>]*>(.*?)</td>", RegexOption.DOT_MATCHES_ALL); private val TAG = Regex("<[^>]+>")
    private fun turkey(town: String): Pumps? { val s = page("https://www.doviz.com/akaryakit-fiyatlari/$town"); val i = s.indexOf("Dağıtıcı</th>"); if (i < 0) return null; val end = s.indexOf("</table>", i).let { if (it < 0) s.length else it }; var date = ""
        fun num(t: String): Double? = t.replace("₺", "").replace(".", "").replace(',', '.').trim().toDoubleOrNull()?.takeIf { it in 5.0..2000.0 }
        val l = ROW.findAll(s.substring(i, end)).mapNotNull { r -> val q = CELL.findAll(r.groupValues[1]).map { TAG.replace(it.groupValues[1], " ").trim() }.toList(); if (q.size < 4) return@mapNotNull null; if (date.isEmpty()) date = Regex("\\d\\d\\.\\d\\d\\.\\d{4}").find(q.getOrElse(4) { "" })?.value.orEmpty()
            PumpPrice(q[0], num(q[1]), num(q[2]), num(q[3])).takeIf { it.petrol != null || it.diesel != null || it.lpg != null } }.toList()
        return if (l.isEmpty() || date.isEmpty()) null else Pumps(l, "TRY", "doviz.com", date) }

    private val EU = mapOf("at" to "Austria", "be" to "Belgium", "bg" to "Bulgaria", "hr" to "Croatia", "cy" to "Cyprus", "cz" to "Czechia", "dk" to "Denmark", "ee" to "Estonia", "fi" to "Finland", "fr" to "France", "de" to "Germany", "gr" to "Greece", "hu" to "Hungary", "ie" to "Ireland", "it" to "Italy",
        "lv" to "Latvia", "lt" to "Lithuania", "lu" to "Luxembourg", "mt" to "Malta", "nl" to "Netherlands", "pl" to "Poland", "pt" to "Portugal", "ro" to "Romania", "sk" to "Slovakia", "si" to "Slovenia", "es" to "Spain", "se" to "Sweden")
    /** The Commission's weekly oil bulletin, prices with taxes: euros for a thousand litres, a row for each country. */
    private fun europe(land: String): Pumps? { val q = get("https://energy.ec.europa.eu/document/download/264c2d0f-f161-4ea3-a777-78faae59bea0_en"); var words = ""; var sheet = ""
        try { if (q.responseCode != 200) return null; java.util.zip.ZipInputStream(q.inputStream).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.name == "xl/sharedStrings.xml") words = z.readBytes().toString(Charsets.UTF_8) else if (e.name == "xl/worksheets/sheet1.xml") sheet = z.readBytes().toString(Charsets.UTF_8) } } } finally { q.disconnect() }
        val names = Regex("<si>(.*?)</si>", RegexOption.DOT_MATCHES_ALL).findAll(words).map { TAG.replace(it.groupValues[1], "") }.toList(); var date = ""
        for (r in Regex("<row [^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL).findAll(sheet)) { val cells = HashMap<Char, String>()
            for (m in Regex("<c r=\"([A-Z]+)\\d+\"([^>]*?)(?:/>|>(.*?)</c>)", RegexOption.DOT_MATCHES_ALL).findAll(r.groupValues[1])) { val v = Regex("<v>(.*?)</v>").find(m.groupValues[3])?.groupValues?.get(1) ?: continue; if (m.groupValues[1].length == 1) cells[m.groupValues[1][0]] = if ("t=\"s\"" in m.groupValues[2]) names.getOrNull(v.toIntOrNull() ?: -1).orEmpty() else v }
            val a = cells['A'].orEmpty().trim(); if (date.isEmpty()) Regex("(\\d{4})-(\\d\\d)-(\\d\\d)").find(a)?.let { date = it.groupValues[3] + "." + it.groupValues[2] + "." + it.groupValues[1] }
            if (date.isEmpty() && a.toDoubleOrNull()?.let { it in 40000.0..70000.0 } == true) date = java.text.SimpleDateFormat("dd.MM.yyyy", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(((a.toDouble() - 25569) * 86400_000).toLong()))
            if (a == EU[land]) { val n = { k: Char -> cells[k]?.toDoubleOrNull()?.div(1000)?.takeIf { it in .3..6.0 } }; val p = PumpPrice("", n('B'), n('C'), null); return if (date.isEmpty() || p.petrol == null) null else Pumps(listOf(p), "EUR", tr("European Commission", "Avrupa Komisyonu"), date) } }
        return null }
    /** The week's average in Britain, pence a litre. */
    private fun britain(): Pumps? { val u = Regex("https://assets[^\"]*\\.csv").find(page("https://www.gov.uk/government/statistics/weekly-road-fuel-prices"))?.value ?: return null; val f = page(u).trim().lines().last().split(','); val a = f.getOrNull(1)?.toDoubleOrNull() ?: return null
        return Pumps(listOf(PumpPrice("", a / 100, f.getOrNull(2)?.toDoubleOrNull()?.div(100), null)), "GBP", "GOV.UK", f[0].replace('/', '.')) }

    /** The brand one has chosen, else the middle of all that are known. */
    fun litre(p: Pumps?): Double? { if (own > 0) return own; val l = p?.list ?: return null; return l.firstOrNull { it.brand == brand }?.of(kind) ?: l.mapNotNull { it.of(kind) }.sorted().let { if (it.isEmpty()) null else it[it.size / 2] } }
    fun cost(metres: Double, litre: Double) = metres / 100_000 * uses * litre
}

/** The fuel of a drive, one line; a touch opens the brands and what one's own car takes. */
@Composable
internal fun FuelRow(r: Route, ink: Color) { val c = LocalContext.current; Fuel.init(c); if (!Fuel.on || r.profile != "car") return
    val a = r.coords.firstOrNull() ?: return; var p by remember { mutableStateOf<Pumps?>(null) }; var asked by remember { mutableStateOf(false) }; var open by remember { mutableStateOf(false) }
    LaunchedEffect((a[0] * 5).toInt(), (a[1] * 5).toInt()) { p = Fuel.at(c, a[1], a[0]); asked = true }
    val litre = Fuel.litre(p); if (litre == null && !asked) return; val money = p?.currency ?: ""
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { MapGlyph("fuel", ink, 18.dp)
        Text(if (litre == null) tr("Fuel", "Yakıt") else Fares.money(Fuel.cost(r.meters, litre), money).trim(), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        if (litre != null) Text(listOf(Fuel.name(Fuel.kind) + " " + Fares.money(litre, money).trim(), if (Fuel.own > 0) "" else p?.source.orEmpty(), if (Fuel.own > 0) "" else p?.date.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "), color = ink.copy(alpha = .7f), fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp)) }
    if (open) FuelSheet(r, p) { open = false } }

@Composable
private fun FuelSheet(r: Route, p: Pumps?, close: () -> Unit) { val c = LocalContext.current; val box = RoundedCornerShape(minOf(T.radius, 22.dp)); val money = p?.currency ?: ""
    var uses by remember { mutableStateOf(Fuel.uses.toString()) }; var own by remember { mutableStateOf(if (Fuel.own > 0) Fuel.own.toString() else "") }
    fun num(s: String): Double? { return s.replace(',', '.').trim().toDoubleOrNull() }
    androidx.compose.ui.window.Dialog(close) { Column(Modifier.fillMaxWidth().clip(box).background(T.panel.copy(alpha = 1f)).border(1.dp, T.line, box).heightIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (k in 0..2) PChip(Fuel.kind == k, Fuel.name(k)) { Fuel.set(c, kind = k) } }
        @Composable fun field(name: String, v: String, set: (String) -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(name, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f)); PField(v, set, "", Modifier.width(110.dp), icon = null) }
        field(tr("Litres / 100 km", "Litre / 100 km"), uses) { uses = it; num(it)?.takeIf { n -> n in .5..80.0 }?.let { n -> Fuel.set(c, uses = n) } }
        field(tr("Own price", "Kendi fiyatım"), own) { own = it; Fuel.set(c, own = num(it)?.takeIf { n -> n > 0 } ?: 0.0) }
        if (p != null) for (q in p.list) { val v = q.of(Fuel.kind) ?: continue; val picked = Fuel.own <= 0 && Fuel.brand == q.brand && q.brand.isNotEmpty()
            Row(Modifier.fillMaxWidth().clickable(enabled = q.brand.isNotEmpty()) { own = ""; Fuel.set(c, own = 0.0, brand = if (picked) "" else q.brand) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (q.brand.isNotEmpty()) PRadio(picked) { own = ""; Fuel.set(c, own = 0.0, brand = if (picked) "" else q.brand) }
                Text(q.brand.ifEmpty { tr("Average", "Ortalama") }, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp)); Text(Fares.money(v, money), color = T.sub, fontSize = 12.5.sp)
                Text(Fares.money(Fuel.cost(r.meters, v), money), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp)) } }
        if (p != null) Text(p.source + " · " + p.date, color = T.sub, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } }

/** Whether the fuel of a drive is shown. */
@Composable
internal fun FuelSwitch(ink: Color) { val c = LocalContext.current; Fuel.init(c)
    Row(Modifier.fillMaxWidth().clickable { Fuel.set(c, on = !Fuel.on) }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { MapGlyph("fuel", ink, 22.dp); Text(tr("Fuel cost", "Yakıt ücreti"), color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp).weight(1f)); PSwitch(Fuel.on, { Fuel.set(c, on = it) }) } }
