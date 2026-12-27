package com.umutk.pulse.extras.rotabul

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONTokener
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

/**
 * The trains of TCDD, by its own ticket site. The list of its stations is public and is fetched again every week; the site's own address opens the trains of a day
 * between two of them. Its search asks for a check that a person is there, so nothing is searched behind the user's back: the page is shown, and the fares that stand
 * on it are read then and kept with their day, for the results here and for the high-speed trains in Maps.
 */
internal object Rail {
    const val HOME = "https://ebilet.tcddtasimacilik.gov.tr/"
    private const val HOST = "ebilet.tcddtasimacilik.gov.tr"
    private const val LIST = "https://cdn-api-prod-ytp.tcddtasimacilik.gov.tr/datas/station-pairs-INTERNET.json?environment=dev&userId=1"
    private const val WEEK = 7 * 86_400_000L

    class Station(val id: Int, val city: String, val name: String, val lat: Double, val lon: Double, val pairs: Set<Int>)
    /** The cheapest train seen between two towns: [day] it was seen on. */
    class Seen(val price: Double, val day: String)

    private var stations by mutableStateOf<List<Station>>(emptyList())
    private var seen by mutableStateOf<Map<String, Seen>>(emptyMap())
    @Volatile private var warm = false

    /** Reads what is kept and asks for the stations again when they are a week old. */
    fun warm(ctx: Context) {
        if (warm) return
        warm = true
        val app = ctx.applicationContext
        AppScope.scope.launch {
            val f = File(app.filesDir, "tcdd_stations.tsv")
            val (old, fares) = withContext(Dispatchers.IO) { load(f) to fares(app) }
            seen = fares + seen
            if (old.isNotEmpty()) stations = old
            if (old.isNotEmpty() && System.currentTimeMillis() - f.lastModified() < WEEK) return@launch
            val new = withContext(Dispatchers.IO) { Http.get(LIST, 20_000)?.let { b -> runCatching { parse(b) }.getOrNull() }?.takeIf { it.size > 20 }?.also { l -> runCatching { keep(f, l) } } }
            // no answer now: asked again when a page needs it next
            if (new != null) stations = new else warm = false
        }
    }
    private fun parse(body: String): List<Station> {
        val a = JSONArray(body)
        return (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val p = o.optJSONArray("pairs")
            if (!o.optBoolean("domestic") || p == null || p.length() == 0) return@mapNotNull null
            Station(o.getInt("id"), o.optJSONObject("city")?.optString("name").orEmpty(), o.optString("name"), o.optDouble("latitude", 0.0), o.optDouble("longitude", 0.0), (0 until p.length()).mapTo(HashSet()) { p.getInt(it) })
        }
    }
    private fun keep(f: File, l: List<Station>) {
        val t = File(f.path + ".new")
        t.writeText(l.joinToString("\n") { s -> listOf(s.id, s.city, s.name, s.lat, s.lon, s.pairs.joinToString(",")).joinToString("\t") })
        if (!t.renameTo(f)) { f.delete(); t.renameTo(f) }
    }
    private fun load(f: File): List<Station> = runCatching {
        if (!f.exists()) emptyList() else f.readLines().map { it.split('\t') }.filter { it.size == 6 }
            .map { p -> Station(p[0].toInt(), p[1], p[2], p[3].toDouble(), p[4].toDouble(), p[5].split(',').mapNotNullTo(HashSet()) { it.toIntOrNull() }) }
    }.getOrDefault(emptyList())

    // ---------------------------------------------------------------- which stations
    /** The chief station of a town stands first: the one bearing its name, with the most trains. Söğütlüçeşme before Pendik. */
    private fun of(town: String): List<Station> {
        val n = Places.norm(town.substringBefore(',').substringBefore('('))
        if (n.isEmpty()) return emptyList()
        return stations.filter { Places.norm(it.city) == n }.sortedByDescending { it.pairs.size + (if (Places.norm(it.name).startsWith(n)) 1000 else 0) + if (it.id == 1325) 500 else 0 }
    }
    private fun join(a: List<Station>, b: List<Station>): Pair<Station, Station>? {
        for (x in a) b.firstOrNull { it.id in x.pairs && it.id != x.id }?.let { return x to it }
        return null
    }
    private fun near(lat: Double, lon: Double): List<Station> = stations.filter { it.lat != 0.0 }.map { it to km(lat, lon, it.lat, it.lon) }.filter { it.second < 4.0 }.sortedBy { it.second }.map { it.first }
    private fun km(a: Double, b: Double, c: Double, d: Double): Double {
        val x = Math.toRadians(d - b) * Math.cos(Math.toRadians((a + c) / 2)); val y = Math.toRadians(c - a)
        return Math.sqrt(x * x + y * y) * 6371
    }
    private fun url(a: Int, b: Int, day: String, back: String, n: Int) = HOME + "sefer-listesi-yonlendirme?binisIstasyonId=$a&inisIstasyonId=$b&gidisTarih=$day&seyahatTuru=" + (if (back.isEmpty()) "1" else "0&donusTarih=$back") + "&yolcuSayisi=$n"

    /** The page with the trains of this trip; null when no train joins the two towns (or the stations are not known yet). */
    fun link(q: Query): String? = if (q.mode == Mode.HOTEL) null else join(of(q.fromName), of(q.toName))?.let { (a, b) -> url(a.id, b.id, q.date, q.ret, q.adults) }
    fun link(lat: Double, lon: Double, lat2: Double, lon2: Double): String? = join(near(lat, lon), near(lat2, lon2))?.let { (a, b) -> url(a.id, b.id, LocalDate.now().toString(), "", 1) }

    // ---------------------------------------------------------------- the fares that were seen
    private fun fares(c: Context): Map<String, Seen> = c.getSharedPreferences("tcdd_fares", Context.MODE_PRIVATE).all.mapNotNull { (k, v) ->
        val p = (v as? String)?.split('|') ?: return@mapNotNull null
        val d = p[0].toDoubleOrNull() ?: return@mapNotNull null
        k to Seen(d, p.getOrElse(1) { "" })
    }.toMap()
    private fun key(a: String, b: String, fast: Boolean) = Places.norm(a) + "|" + Places.norm(b) + if (fast) "|yht" else ""
    fun last(q: Query): Seen? = seen[key(q.fromName.substringBefore(','), q.toName.substringBefore(','), false)]
    /** The high-speed trains between two towns, whichever way they were looked at. */
    fun fast(a: String, b: String): Seen? = seen[key(a, b, true)] ?: seen[key(b, a, true)]
    /** The towns whose high-speed trains were seen. */
    fun fastTowns(): List<Pair<String, String>> = seen.keys.filter { it.endsWith("|yht") }.map { it.split('|') }.map { it[0] to it[1] }

    fun site(url: String) = runCatching { Uri.parse(url).host }.getOrNull() == HOST
    /** The trains on the page: times, price, whether it is a high-speed one. A sold-out train has no price and is left out. */
    const val READ = "(function(){var r=[];document.querySelectorAll('#accordionSefer .card-header').forEach(function(h){var t=[].map.call(h.querySelectorAll('time'),function(e){return e.innerText.trim()})" +
        ".filter(function(x){return /^\\d{1,2}:\\d{2}$/.test(x)});var p=h.querySelector('p.price');if(t.length<2||!p||!/\\d/.test(p.innerText))return;r.push({d:t[0],a:t[1],p:p.innerText,y:/YHT|h\\u0131zl\\u0131/i.test(h.innerText)})});return JSON.stringify(r)})()"
    private fun number(s: String): Double { val n = Regex("\\d[\\d.,]*").find(s)?.value ?: return 0.0; return (if (Regex("[.,]\\d{1,2}$").containsMatchIn(n)) n.dropLast(n.length - n.lastIndexOfAny(charArrayOf('.', ','))).filter { it.isDigit() } + "." + n.substring(n.lastIndexOfAny(charArrayOf('.', ',')) + 1) else n.filter { it.isDigit() }).toDoubleOrNull() ?: 0.0 }

    /** Counts the readings, for what shows them. */
    var reads by mutableIntStateOf(0); private set

    /**
     * What [READ] found on the page [asked] opened. True when there were trains: the page is read only once, for the user may turn to another day on it afterwards.
     * Only a one-way trip of one person says what a ticket costs.
     */
    fun take(ctx: Context, asked: String, answer: String?): Boolean {
        val a = runCatching { JSONArray(JSONTokener(answer ?: "").nextValue() as String) }.getOrNull() ?: return false
        if (a.length() == 0) return false
        val u = Uri.parse(asked)
        fun id(k: String) = u.getQueryParameter(k)?.toIntOrNull().let { n -> stations.firstOrNull { it.id == n } }
        val from = id("binisIstasyonId") ?: return true; val to = id("inisIstasyonId") ?: return true
        val day = u.getQueryParameter("gidisTarih") ?: return true
        if (u.getQueryParameter("seyahatTuru") != "1" || u.getQueryParameter("yolcuSayisi") != "1") return true
        val trains = (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            val p = number(o.optString("p")); val quick = o.optBoolean("y")
            Offer("tcdd", "TCDD", p, Store.fee("tcdd", p, 1), if (quick) "YHT" else "TCDD", "${from.name} → ${to.name}", o.optString("d"), o.optString("a"), url = asked)
        }.filter { it.price > 0 }
        if (trains.isEmpty()) return true
        val now = SimpleDateFormat("dd.MM.yyyy", Locale.US).format(Date())
        val found = HashMap<String, Seen>()
        found[key(from.city, to.city, false)] = Seen(trains.minOf { it.price }, now)
        trains.filter { it.title == "YHT" }.minOfOrNull { it.price }?.let { found[key(from.city, to.city, true)] = Seen(it, now) }
        seen = seen + found
        ctx.applicationContext.getSharedPreferences("tcdd_fares", Context.MODE_PRIVATE).edit().apply { found.forEach { (k, v) -> putString(k, "${v.price}|${v.day}") } }.apply()
        // the search the page was opened from shows them among the coaches
        fresh = Triple(key(from.city, to.city, false) + "|" + day, trains, now); reads++
        return true
    }
    private var fresh: Triple<String, List<Offer>, String>? = null
    fun offers(q: Query): List<Offer> = fresh?.takeIf { q.mode == Mode.BUS && q.ret.isEmpty() && q.adults == 1 && it.first == key(q.fromName.substringBefore(','), q.toName.substringBefore(','), false) + "|" + q.date }?.second.orEmpty()
}
