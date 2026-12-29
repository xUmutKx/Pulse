package com.umutk.pulse.extras.maps

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.rotabul.Places
import com.umutk.pulse.extras.rotabul.Rail
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * What a ride costs: [full], [student] and [reduced] (null: not known). [average]: of the coaches on offer, [full] being the cheapest then.
 * [date]: since when the tariff holds, or the day it was asked for. [whole]: the price of the entire trip, not of this ride alone. [url]: where it is sold.
 */
internal class RideFare(val full: Double?, val student: Double?, val reduced: Double?, val currency: String, val source: String, val date: String,
    val url: String = "", val average: Double? = null, val whole: Boolean = false, val note: String = "",
    /** What the card is charged on the way in, the rest coming back at the refund machine: the dearest ride from there. */ val held: RideFare? = null)

/**
 * The fares of public transport. Only prices with a source are shown: the agencies' own (they come with Transitous' timetables), Google's with the person's key,
 * the published tariffs of a few Turkish cities and of the high-speed trains with the day they came into force, and the intercity coaches' as Enuygun's public
 * page of that very journey gives them today. Where nothing is known nothing is said.
 */
internal object Fares {
    // ---------------------------------------------------------------- the two switches
    private var read = false
    private var cityOn by mutableStateOf(false); private var farOn by mutableStateOf(true)
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private fun init(c: Context) { if (!read) { read = true; Rail.warm(c); cityOn = sp(c).getBoolean("fares_city", false); farOn = sp(c).getBoolean("fares_far", true) } }
    fun city(c: Context): Boolean { init(c); return cityOn }
    fun far(c: Context): Boolean { init(c); return farOn }
    fun setCity(c: Context, on: Boolean) { init(c); cityOn = on; sp(c).edit().putBoolean("fares_city", on).apply() }
    fun setFar(c: Context, on: Boolean) { init(c); farOn = on; sp(c).edit().putBoolean("fares_far", on).apply() }

    /** Whose price is shown: full, student or reduced. */
    private var card by mutableStateOf("")
    fun who(c: Context): String { if (card.isEmpty()) card = sp(c).getString("fares_who", "full") ?: "full"; return card }
    fun setWho(c: Context, w: String) { card = w; sp(c).edit().putString("fares_who", w).apply() }
    fun whoName(w: String) = when (w) { "student" -> tr("Student", "Öğrenci"); "reduced" -> tr("Reduced", "İndirimli"); else -> tr("Full", "Tam") }
    /** The price for that card; the full one where no other is known. */
    fun mine(c: Context, f: RideFare): Double? = when (who(c)) { "student" -> f.student; "reduced" -> f.reduced; else -> null } ?: f.full

    // ---------------------------------------------------------------- which ride is which
    fun turkey(lat: Double, lon: Double) = lat in 35.8..42.2 && lon in 25.6..44.9
    private fun ends(l: Leg): DoubleArray? { val a = l.coords.firstOrNull() ?: return null; val b = l.coords.last(); return doubleArrayOf(a[1], a[0], b[1], b[0]) }
    /** A ride from one town to another; the long lines of a great city are none. */
    fun between(l: Leg): Boolean { if (l.mode == "walk" || l.mode == "car") return false; if (l.mode == "coach") return true; val e = ends(l) ?: return false; if (l.mode == "marmaray" || l.mode == "subway" || l.mode == "metrobus" || l.mode == "tram") return false
        return MapNav.meters(e[0], e[1], e[2], e[3]) > 60_000 && !(IstRail.inArea(e[0], e[1]) && IstRail.inArea(e[2], e[3])) }
    fun wanted(c: Context, l: Leg): Boolean { if (l.mode == "walk" || l.mode == "car") return false; return if (between(l)) far(c) else city(c) }

    // ---------------------------------------------------------------- the published tariffs (checked 27 December 2026)
    private const val IST = "20.07.2026"
    private class Step(val upTo: Int, val full: Double, val student: Double, val reduced: Double)
    /** The metrobüs by the stops ridden, Marmaray by its stations. */
    private val METROBUS = listOf(Step(1, 33.08, 14.58, 20.47), Step(2, 39.57, 15.87, 24.46), Step(3, 46.20, 18.48, 28.35), Step(9, 52.81, 21.09, 33.08), Step(15, 58.00, 22.55, 33.54),
        Step(21, 60.69, 22.55, 35.66), Step(27, 62.67, 22.55, 35.66), Step(33, 64.03, 22.55, 37.61), Step(99, 68.59, 22.55, 37.61))
    private val MARMARAY = listOf(Step(7, 37.40, 18.13, 26.58), Step(14, 47.74, 22.32, 32.92), Step(21, 55.11, 26.58, 38.72), Step(28, 63.56, 30.23, 45.08), Step(35, 74.24, 35.53, 53.03), Step(99, 82.17, 37.13, 57.29))
    /** The first boarding and the changes after it, within two hours. */
    private val CHANGES = listOf(Step(0, 46.20, 22.55, 33.08), Step(1, 34.40, 11.21, 21.16), Step(2, 26.42, 10.62, 16.50), Step(9, 17.18, 9.26, 11.21))
    /** The high-speed trains, economy, one way. */
    private val YHT = listOf(Triple("ankara", "istanbul", 990.0), Triple("ankara", "eskişehir", 511.0), Triple("ankara", "konya", 458.0), Triple("ankara", "sivas", 1001.0), Triple("eskişehir", "istanbul", 639.0),
        Triple("eskişehir", "konya", 708.0), Triple("eskişehir", "sivas", 1597.0), Triple("konya", "istanbul", 1442.0))
    private val IST_HALTS = listOf("istanbul", "söğütlüçeşme", "bostancı", "pendik", "halkalı", "bakırköy")
    private const val TCDD = "https://ebilet.tcddtasimacilik.gov.tr/"
    private val TURKISH = Locale("tr", "TR")

    private fun lira(s: Step, source: String, date: String) = RideFare(s.full, s.student, s.reduced, "TRY", source, date)
    private fun flat(full: Double, student: Double, reduced: Double?, source: String, date: String) = RideFare(full, student, reduced, "TRY", source, date)
    private fun held(s: Step, most: Step?) = RideFare(s.full, s.student, s.reduced, "TRY", "İstanbulkart", IST, held = most?.takeIf { it.full > s.full }?.let { lira(it, "İstanbulkart", IST) })
    /** The stations ridden on Marmaray: as the timetable counts them, or by where one gets on and off. */
    private fun ridden(l: Leg): Int { if (l.stops > 0) return l.stops; val e = ends(l) ?: return 0; val st = IstRail.marmarayStops; fun at(a: Double, o: Double): Int { return st.indices.minByOrNull { MapNav.meters(a, o, st[it].lat, st[it].lon) } ?: 0 }; return kotlin.math.abs(at(e[0], e[1]) - at(e[2], e[3])) }
    /** Marmaray takes the fare to the station farthest from the one boarded at. */
    private fun longest(l: Leg): Step? { val a = ends(l) ?: return null; val st = IstRail.marmarayStops; val i = st.indices.minByOrNull { MapNav.meters(a[0], a[1], st[it].lat, st[it].lon) } ?: return null; if (MapNav.meters(a[0], a[1], st[i].lat, st[i].lon) > 900) return null; val n = maxOf(i, st.lastIndex - i); return MARMARAY.first { n <= it.upTo } }
    /** Whether a ride goes by İstanbul's ordinary tariff: no airport, express or night bus, no M11, no minibus. */
    private fun plain(l: Leg): Boolean { val n = l.line.trim().uppercase(Locale.US); return when (l.mode) {
        "bus" -> n.isNotEmpty() && !Regex("^(H-?\\d+|HV.*|SG-?\\d+|E-?(3|10))$").matches(n) && l.dep.substringBefore(':').toIntOrNull() !in 0..5
        "subway" -> Regex("^M\\d+[AB]?$").matches(n) && n != "M11"; "tram" -> n in setOf("T1", "T4", "T5"); "funicular" -> Regex("^F\\d$").matches(n); else -> false } }
    /** What the tariffs say of one ride by itself, null when they say nothing. */
    fun known(l: Leg): RideFare? { val e = ends(l) ?: return l.fare
        // the feed adds the price of the card itself to İstanbul's rides (₺212.17 on Marmaray): there the published tariff goes first
        if (IstRail.inArea(e[0], e[1]) && IstRail.inArea(e[2], e[3])) return tariff(l, e) ?: l.fare?.takeIf { (it.full ?: 0.0) < 130 }
        return l.fare ?: tariff(l, e) }
    private fun tariff(l: Leg, e: DoubleArray): RideFare? { if (!turkey(e[0], e[1]) || !turkey(e[2], e[3])) return null
        fun both(a: ClosedFloatingPointRange<Double>, o: ClosedFloatingPointRange<Double>) = e[0] in a && e[2] in a && e[1] in o && e[3] in o
        if (l.mode == "train") { if (!l.line.contains("YHT", true) && !l.headsign.contains("YHT", true) && !l.line.contains("hızlı", true)) return null
            val a = l.from.lowercase(TURKISH); val b = l.to.lowercase(TURKISH); fun at(s: String, town: String) = if (town == "istanbul") IST_HALTS.any { it in s } else town in s
            val page = Rail.link(e[0], e[1], e[2], e[3]) ?: TCDD
            // what TCDD's own page last showed in Rota Bul is newer than the tariff written here
            fun plain(s: String) = Places.norm(s)
            fun by(s: String, town: String) = if (town == "istanbul") IST_HALTS.any { plain(it) in plain(s) } else town in plain(s)
            Rail.fastTowns().firstOrNull { (x, y) -> by(a, x) && by(b, y) || by(a, y) && by(b, x) }?.let { (x, y) -> Rail.fast(x, y) }?.let { return RideFare(it.price, null, null, "TRY", "TCDD", it.day, page, average = 0.0) }
            return YHT.firstOrNull { (x, y, _) -> at(a, x) && at(b, y) || at(a, y) && at(b, x) }?.let { RideFare(it.third, null, null, "TRY", "TCDD", "17.08.2026", page, note = tr("Economy", "Ekonomi")) } }
        return when {
            both(40.80..41.45, 28.30..29.40) -> when { plain(l) -> lira(CHANGES[0], "İstanbulkart", IST)
                l.mode == "metrobus" && l.stops > 0 -> held(METROBUS.first { l.stops <= it.upTo }, METROBUS.last()); l.mode == "marmaray" -> ridden(l).let { n -> if (n > 0) held(MARMARAY.first { n <= it.upTo }, longest(l)) else null }; else -> null }
            both(39.78..40.08, 32.48..33.02) && l.mode in setOf("bus", "subway") -> flat(40.0, 20.0, 30.0, "EGO", "23.08.2026")
            both(38.30..38.56, 26.95..27.28) && l.mode in setOf("bus", "subway", "tram") -> flat(35.0, 17.5, 23.5, "ESHOT", "01.04.2026")
            both(40.15..40.27, 28.80..29.20) && l.mode == "subway" -> flat(50.0, 12.5, 44.5, "BursaRay", "09.2026")
            else -> null } }

    /** The rides of a trip with what each costs; İstanbul's changes are cheaper than the first boarding when the whole trip is by the ordinary tariff. */
    fun of(c: Context, r: Route): List<Pair<Leg, RideFare>> { val rides = r.legs.filter { it.mode != "walk" && it.mode != "car" }
        val l = rides.mapNotNull { q -> if (wanted(c, q)) known(q)?.let { q to it } else null }
        if (l.size < 2 || l.size != rides.size || l.any { it.second.source != "İstanbulkart" || !plain(it.first) } || r.seconds > 7000) return l
        return l.mapIndexed { i, (q, _) -> q to lira(CHANGES.first { i <= it.upTo }, "İstanbulkart", IST) } }
    /** All of it added up, when every ride's price is known. */
    fun sum(r: Route, l: List<Pair<Leg, RideFare>>): RideFare? { l.firstOrNull { it.second.whole }?.let { return it.second }; if (l.isEmpty() || l.size != r.legs.count { it.mode != "walk" && it.mode != "car" }) return null
        val f = l.first().second; if (l.any { it.second.currency != f.currency || it.second.average != null }) return null
        // the metrobüs and Marmaray change by rules of their own: no sum is made up for them
        if (l.size > 1 && f.source == "İstanbulkart" && l.any { !plain(it.first) } || l.size > 1 && f.source in setOf("EGO", "ESHOT", "BursaRay")) return null
        fun all(v: (RideFare) -> Double?): Double? { return if (l.all { v(it.second) != null }) l.sumOf { v(it.second)!! } else null }
        return RideFare(all { it.full }, all { it.student }, all { it.reduced }, f.currency, f.source, f.date) }

    // ---------------------------------------------------------------- what the agencies send with their timetables
    private val STUDENT = Regex("student|pupil|youth|schüler|étudiant|öğrenci|genç", RegexOption.IGNORE_CASE)
    private val LESS = Regex("senior|reduced|disab|concession|lift|65|medicare|elder|indirimli", RegexOption.IGNORE_CASE)
    private val PASS = Regex("pass\\b|month|week|\\bday\\b|\\d+-day|round.?trip|abonman", RegexOption.IGNORE_CASE)
    private class Product(val name: String, val who: String, val usual: Boolean, val amount: Double, val currency: String)
    /** One ride's choice of tickets; null when the feed names several fares for it and does not say which one holds. */
    private fun pick(sets: JSONArray): RideFare? { val all = ArrayList<Product>()
        for (i in 0 until sets.length()) { val s = sets.optJSONArray(i) ?: continue; if (s.length() == 0) continue
            for (k in 0 until s.length()) { val p = s.optJSONObject(k) ?: continue; val w = p.optJSONObject("riderCategory"); val a = p.optDouble("amount", -1.0); if (a < 0) continue
                all += Product(p.optString("name"), w?.optString("riderCategoryName").orEmpty(), w?.optBoolean("isDefaultFareCategory") == true, Math.round(a * 100) / 100.0, p.optString("currency")) } }
        val one = all.filter { !PASS.containsMatchIn(it.name) }; if (one.isEmpty() || one.map { it.currency }.distinct().size != 1) return null
        fun kind(p: Product): Int { val t = p.who.ifBlank { p.name }; return if (p.usual) 0 else if (STUDENT.containsMatchIn(t)) 1 else if (LESS.containsMatchIn(t)) 2 else if (p.who.isBlank() || t.contains("adult", true)) 0 else 3 }
        val full = one.filter { kind(it) == 0 }; if (full.isEmpty() || full.map { it.name }.distinct().size != 1 || full.map { it.amount }.distinct().size != 1 || full[0].amount <= 0.0) return null
        fun only(k: Int) = one.filter { kind(it) == k }.map { it.amount }.distinct().singleOrNull()
        return RideFare(full[0].amount, only(1), only(2), one[0].currency, "", "", note = full[0].name) }
    /** The fares of one of Transitous' ways, put on its rides ([rides]: the ride's place among the answer's legs, and the ride). */
    fun read(o: JSONObject, rides: List<Pair<Int, Leg>>) { runCatching { val legs = o.getJSONArray("legs"); val groups = o.optJSONArray("fareTransfers"); val done = HashSet<Pair<Int, Int>>()
        for ((i, l) in rides) { val j = legs.getJSONObject(i); l.agency = j.optString("agencyName"); l.tickets = listOf("agencyFareUrl", "routeUrl", "agencyUrl").map { j.optString(it) }.firstOrNull { it.startsWith("http") }.orEmpty()
            val g = j.optInt("fareTransferIndex", -1); val n = j.optInt("effectiveFareLegIndex", -1); val t = groups?.optJSONObject(g) ?: continue; val f = t.optJSONArray("effectiveFareLegProducts")?.optJSONArray(n)?.let { pick(it) } ?: continue
            val free = !done.add(g to n) || n > 0 && t.optString("rule") == "A_AB" && (t.optJSONArray("transferProducts")?.length() ?: 0) == 0
            if (n > 0 && !free && t.optString("rule") != "A_AB_B" || t.optString("rule") == "AB") continue
            l.fare = RideFare(if (free) 0.0 else f.full, f.student?.let { if (free) 0.0 else it }, f.reduced?.let { if (free) 0.0 else it }, f.currency, l.agency, "", l.tickets, note = f.note) } } }

    // ---------------------------------------------------------------- the coaches between the provinces, today
    private class Kept(val fare: RideFare?, val at: Long); private val coaches = HashMap<String, Kept>()
    private val SAID = Regex("itibar[ıi]yla ([\\d.]+) TL.{1,8}den başlıyor(?:; ortalama bilet fiyatı ([\\d.]+) TL)?")
    private fun number(s: String?) = s?.replace(".", "")?.toDoubleOrNull()
    /** The cheapest and the average seat of a coach ride inside Türkiye, asked for once in twelve hours. Only the names of the two provinces are sent. */
    suspend fun coach(c: Context, l: Leg): RideFare? = withContext(Dispatchers.IO) { val e = ends(l) ?: return@withContext null; if (!turkey(e[0], e[1]) || !turkey(e[2], e[3])) return@withContext null
        runCatching { val a = Pharmacy.province(c, e[0], e[1]); val b = Pharmacy.province(c, e[2], e[3]); if (a.first != "tr" || b.first != "tr" || a.second.isBlank() || b.second.isBlank()) return@runCatching null
            val way = Pharmacy.slug(a.second) + "-" + Pharmacy.slug(b.second); if (a.second == b.second) return@runCatching null
            synchronized(coaches) { coaches[way] }?.takeIf { System.currentTimeMillis() - it.at < 12 * 3600_000L }?.let { return@runCatching it.fare }
            val url = "https://www.enuygun.com/otobus-bileti/$way/"; val q = URL(url).openConnection() as HttpURLConnection
            q.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36"); q.connectTimeout = 10_000; q.readTimeout = 15_000
            // no such journey there: nothing to show, nothing to open
            val found = try { if (q.responseCode != 200) { if (q.responseCode == 404) synchronized(coaches) { coaches[way] = Kept(null, System.currentTimeMillis()) }; return@runCatching null }
                // the sentence stands near the top: the rest of the page is not fetched
                q.inputStream.bufferedReader().use { r -> val t = StringBuilder(); val buf = CharArray(8192); var m: MatchResult? = null; while (m == null && t.length < 1_500_000) { val n = r.read(buf); if (n < 0) break; val from = (t.length - 300).coerceAtLeast(0); t.append(buf, 0, n); m = SAID.find(t, from)
                    // the end of the sentence may still be on its way
                    if (m != null && m.range.last > t.length - 60) { val k = r.read(buf); if (k > 0) t.append(buf, 0, k); m = SAID.find(t, from) } }; m } } finally { q.disconnect() }
            val day = java.text.SimpleDateFormat("dd.MM.yyyy", Locale.US).format(java.util.Date())
            RideFare(number(found?.groupValues?.get(1)), null, null, "TRY", "Enuygun", if (found == null) "" else day, url, number(found?.groupValues?.getOrNull(2)) ?: 0.0).also { synchronized(coaches) { coaches[way] = Kept(it, System.currentTimeMillis()) } } }.getOrNull() }

    /** Where a ride between towns is sold when its price is not known: the operator's own page. */
    fun shop(l: Leg): String { if (!between(l)) return ""; if (l.tickets.isNotEmpty()) return l.tickets; val e = ends(l) ?: return ""; return if (l.mode == "train" && turkey(e[0], e[1]) && turkey(e[2], e[3])) Rail.link(e[0], e[1], e[2], e[3]) ?: TCDD else "" }

    fun money(v: Double, currency: String): String { val whole = v == Math.floor(v); val turkish = tr("en", "tr") == "tr"; val n = String.format(if (turkish) TURKISH else Locale.US, if (whole) "%,.0f" else "%,.2f", v)
        val s = when (currency) { "TRY" -> "₺"; "EUR" -> "€"; "USD" -> "$"; "GBP" -> "£"; "JPY" -> "¥"; else -> "" }; return if (v == 0.0) tr("Free", "Ücretsiz") else if (s.isEmpty()) "$n $currency" else s + n }
}

/** The price beside a way in the list, when all of it is known. */
@Composable
internal fun FareTag(r: Route, ink: Color) { val c = LocalContext.current; if (!Fares.city(c) && !Fares.far(c)) return
    val f = remember(r, Fares.city(c), Fares.far(c)) { Fares.sum(r, Fares.of(c, r)) } ?: return; val v = Fares.mine(c, f) ?: return
    Spacer(Modifier.width(12.dp)); Text(Fares.money(v, f.currency), color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }

/** What a way costs, above its steps, in one line: the total for the person's own card, or each ride's price when there is no total. */
@Composable
internal fun FareBlock(r: Route, ink: Color) { val c = LocalContext.current; val city = Fares.city(c); val far = Fares.far(c); if (!city && !far) return
    val l = remember(r, city, far) { Fares.of(c, r) }; val sum = remember(l) { Fares.sum(r, l) }
    val rides = remember(r, city, far) { r.legs.filter { Fares.wanted(c, it) } }; val who = Fares.who(c)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val text = if (sum != null) Fares.mine(c, sum)?.let { Fares.money(it, sum.currency) } else l.filter { it.second.average == null && it.second.url.isEmpty() }.mapNotNull { (q, f) -> Fares.mine(c, f)?.let { (q.line.ifBlank { MapProviders.kindName(q.mode) }) + " " + Fares.money(it, f.currency) } }.joinToString(" + ").takeIf { it.isNotEmpty() }
        if (text != null) Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("money", ink, 18.dp); Text(Fares.whoName(who), color = ink.copy(alpha = .7f), fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp, end = 8.dp)); Text(text, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        // a journey between towns keeps its own row: it opens the page it is sold on
        for (q in rides) { val f = l.firstOrNull { it.first === q }?.second; if (f == null) { if (Fares.between(q)) CoachLine(q, ink) } else if (f.url.isNotEmpty()) FareLine(q, f, ink) } } }

/** A ride between towns whose price is not in any tariff: the coaches' of today, or the page it is sold on. */
@Composable
private fun CoachLine(l: Leg, ink: Color) { val c = LocalContext.current; var f by remember(l) { mutableStateOf<RideFare?>(null) }
    if (l.mode == "coach" || l.mode == "bus") LaunchedEffect(l) { f = Fares.coach(c, l) }
    val q = f; if (q != null) FareLine(l, q, ink) else { val u = Fares.shop(l); if (u.isNotEmpty()) FareLine(l, RideFare(null, null, null, "", l.agency, "", u), ink) } }

@Composable
private fun FareLine(l: Leg?, f: RideFare, ink: Color) { val c = LocalContext.current; val soft = ink.copy(alpha = .7f)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (f.url.isNotEmpty()) Modifier.clickable { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(f.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } else Modifier).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        if (l == null) PIcon("money", ink, 18.dp) else MapGlyph(glyphOf(l.mode), ink, 18.dp)
        Column(Modifier.weight(1f).padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val v = Fares.mine(c, f); val name = l?.line?.takeIf { it.isNotBlank() } ?: l?.agency?.takeIf { it.isNotBlank() }; if (name != null) Text(name, color = soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                Text(if (v == null) tr("Tickets", "Biletler") else Fares.money(v, f.currency) + if (f.average != null) "+" else "", color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) } }
        if (f.url.isNotEmpty()) PIcon("open", ink.copy(alpha = .6f), 16.dp) } }

/** The two switches: what a ride in the city costs, what one between cities costs. */
@Composable
internal fun FareRows(ink: Color) { val c = LocalContext.current
    @Composable fun row(glyph: String, name: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().clickable { set(!on) }.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        MapGlyph(glyph, ink, 22.dp); Text(name, color = ink, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp).weight(1f)); PSwitch(on, set) }
    row("bus", tr("City fares", "Şehir içi ücretler"), Fares.city(c)) { Fares.setCity(c, it) }
    if (Fares.city(c) || Fares.far(c)) Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) { listOf("full", "student", "reduced").forEach { w -> Row(Modifier.clickable { Fares.setWho(c, w) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { com.umutk.pulse.PRadio(Fares.who(c) == w) { Fares.setWho(c, w) }; Text(Fares.whoName(w), color = ink, fontSize = 13.5.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp)) } } }
    row("ticket", tr("Intercity fares", "Şehirler arası ücretler"), Fares.far(c)) { Fares.setFar(c, it) }
    FuelSwitch(ink) }

/** The same two at the end of the list of ways, one row that opens them. */
@Composable
internal fun FareSetting(ink: Color) { val c = LocalContext.current; var open by remember { mutableStateOf(false) }; val on = listOfNotNull(tr("City", "Şehir içi").takeIf { Fares.city(c) }, tr("Intercity", "Şehirler arası").takeIf { Fares.far(c) })
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = true }.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("money", ink, 19.dp); Text(tr("Fares", "Ücretler"), color = ink, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f)); Text(if (on.isEmpty()) tr("Off", "Kapalı") else on.joinToString(", "), color = ink.copy(alpha = .65f), fontSize = 13.sp, maxLines = 1) }
    if (open) { val box = RoundedCornerShape(minOf(T.radius, 22.dp)); androidx.compose.ui.window.Dialog({ open = false }) { Column(Modifier.fillMaxWidth().clip(box).background(T.panel.copy(alpha = 1f)).border(1.dp, T.line, box).padding(vertical = 8.dp)) { FareRows(T.text) } } } }
