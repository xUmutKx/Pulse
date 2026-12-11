package com.umutk.pulse.features

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Meal menu: a canteen, school or hospital web page with its food list is read and shown as Pulse's own menu, a picture of each dish
 * found online. Days are read from the page (dates, month names, weekdays, a week table); a notice comes twice a day (11:30 for the day,
 * 18:30 for the next day by default), and a day can be put in the calendar.
 */
object MealMenu {
    class Dish(val name: String, val note: String = "", val kcal: Int = 0)
    class Day(val key: String, val label: String, val dishes: List<Dish>) // key yyyy-MM-dd, or "" when the page names no day
    /** The same text twice ("Ayran" and "ayran ") is shown once: the first one is kept. */
    fun uniq(ds: List<Dish>): List<Dish> = ds.distinctBy { it.name.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale("tr")) }

    private fun p(c: Context) = c.getSharedPreferences("meal_menu", Context.MODE_PRIVATE)
    fun url(c: Context) = p(c).getString("url", "").orEmpty()
    fun setUrl(c: Context, u: String) { p(c).edit().putString("url", u.trim()).apply() }
    fun notifyOn(c: Context) = p(c).getBoolean("notify", true)
    fun setNotify(c: Context, v: Boolean) { p(c).edit().putBoolean("notify", v).apply(); schedule(c) }
    /** The two notice times in minutes of the day: noon (the day's menu) and evening (the next day's). */
    fun noon(c: Context) = p(c).getInt("noon", 11 * 60 + 30)
    fun eve(c: Context) = p(c).getInt("eve", 18 * 60 + 30)
    fun setTimes(c: Context, noon: Int, eve: Int) { p(c).edit().putInt("noon", noon).putInt("eve", eve).apply(); schedule(c) }

    private val http by lazy { okhttp3.OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).followRedirects(true).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"
    private fun get(u: String, ref: String? = null): String = runCatching {
        val b = okhttp3.Request.Builder().url(u).header("User-Agent", UA).header("Accept-Language", "tr,en;q=0.8")
        if (ref != null) b.header("Referer", ref)
        http.newCall(b.build()).execute().use { r -> if (r.isSuccessful) r.body?.string().orEmpty() else "" }
    }.getOrDefault("")

    // ---- the menu last read, kept so the tool and the notice open at once ----
    fun cached(c: Context): List<Day> = runCatching { fromJson(JSONArray(p(c).getString("menu", "[]"))) }.getOrDefault(emptyList()).let { ds ->
        val sc = school(c).lowercase(java.util.Locale("tr")).trim()
        ds.map { d -> Day(d.key, d.label, uniq(d.dishes).filterNot { x -> val n = x.name.lowercase(java.util.Locale("tr")); placeWords.containsMatchIn(n) || (sc.length > 3 && (n.contains(sc) || sc.contains(n))) }) }.filter { it.dishes.isNotEmpty() }
    }
    private fun keep(c: Context, days: List<Day>) { p(c).edit().putString("menu", toJson(days).toString()).putLong("at", System.currentTimeMillis()).apply() }
    private fun toJson(days: List<Day>) = JSONArray().also { a -> days.forEach { d -> a.put(JSONObject().put("k", d.key).put("l", d.label).put("d", JSONArray().also { x -> d.dishes.forEach { x.put(JSONObject().put("n", it.name).put("o", it.note).put("c", it.kcal)) } })) } }
    private fun fromJson(a: JSONArray) = (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
        val d = o.getJSONArray("d"); Day(o.optString("k"), o.optString("l"), (0 until d.length()).map { j -> d.getJSONObject(j).let { Dish(it.optString("n"), it.optString("o"), it.optInt("c")) } })
    } }

    /** Reads the page (and, when it holds no menu, the menu links on it, a few of them), keeps and returns the days found. */
    suspend fun load(c: Context, u0: String = url(c)): List<Day> = withContext(Dispatchers.IO) {
        val u = u0.trim().let { if (it.isNotEmpty() && !it.startsWith("http")) "https://$it" else it }
        if (u.isEmpty()) return@withContext emptyList()
        val html = get(u)
        site(c, html, u)
        runCatching { keepLogo(c, html, u) }
        var days = parse(html, school(c))
        if (days.isEmpty()) {
            // the menu is often one link further: "Yemek listesi", "Menü", an iframe
            val links = menuLinks(html, u).take(4)
            for (l in links) { days = parse(get(l, u), school(c)); if (days.isNotEmpty()) break }
        }
        if (days.isNotEmpty()) keep(c, days)
        days
    }

    /**
     * A page that builds its menu with scripts: it is opened in an unseen WebView, given a moment to fill in, and its finished page
     * is read the same way (on the main thread; the tool uses it when the plain read finds nothing).
     */
    suspend fun loadRendered(c: Context, u0: String = url(c)): List<Day> {
        val u = u0.trim().let { if (it.isNotEmpty() && !it.startsWith("http")) "https://$it" else it }
        if (u.isEmpty()) return emptyList()
        val html = withContext(Dispatchers.Main) {
            kotlinx.coroutines.withTimeoutOrNull(30_000) {
                kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                    val w = android.webkit.WebView(c.applicationContext)
                    w.settings.javaScriptEnabled = true
                    w.settings.domStorageEnabled = true
                    w.settings.userAgentString = UA
                    var done = false
                    w.webViewClient = object : android.webkit.WebViewClient() {
                        override fun onPageFinished(v: android.webkit.WebView, url: String?) {
                            if (done) return
                            v.postDelayed({
                                if (done) return@postDelayed
                                done = true
                                v.evaluateJavascript("document.documentElement.outerHTML") { raw ->
                                    val h = runCatching { JSONArray("[$raw]").getString(0) }.getOrDefault("")
                                    runCatching { v.destroy() }
                                    if (cont.isActive) cont.resumeWith(Result.success(h))
                                }
                            }, 3000)
                        }
                    }
                    cont.invokeOnCancellation { runCatching { w.post { w.destroy() } } }
                    w.loadUrl(u)
                }
            }
        }.orEmpty()
        if (school(c).isEmpty()) site(c, html, u)
        val days = withContext(Dispatchers.Default) { parse(html, school(c)) }
        if (days.isNotEmpty()) keep(c, days)
        return days
    }

    // ---- the school (or canteen) of the page: its name and logo, shown at the top left, never as a dish ----
    fun school(c: Context) = p(c).getString("school", "").orEmpty()
    fun logo(c: Context) = p(c).getString("logo", "").orEmpty()
    private val placeWords = Regex("""üniversite|universit|okulu?\b|okul |lise(si)?\b|kolej|fakülte|faculty|college|school|akademi|enstitü|institute|hastane|hospital|belediye|müdürlüğü|başkanlığı|daire|sks\b|yemekhane|kafeterya|cafeteria|mensa|kampüs|campus|rektörlük""", RegexOption.IGNORE_CASE)

    private fun site(c: Context, html: String, base: String) {
        if (html.isBlank()) return
        fun meta(name: String) = Regex("""<meta\b[^>]*(?:property|name)\s*=\s*["']$name["'][^>]*content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
            ?: Regex("""<meta\b[^>]*content\s*=\s*["']([^"']+)["'][^>]*(?:property|name)\s*=\s*["']$name["']""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
        val title = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1)?.let { decode(it).replace(Regex("\\s+"), " ").trim() }.orEmpty()
        val parts = title.split(Regex("""\s+[|–—\-:»]\s+""")).map { it.trim() }.filter { it.length > 2 }
        val name = (meta("og:site_name")?.let { decode(it).trim() }
            ?: parts.firstOrNull { placeWords.containsMatchIn(it) } ?: parts.lastOrNull() ?: "").take(70)
        fun abs(h: String) = runCatching { java.net.URL(java.net.URL(base), decode(h)).toString() }.getOrNull()
        // the school's logo: an image named "logo", else the touch icon, else the largest icon, else /favicon.ico
        val img = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html).map { it.value }.firstOrNull { Regex("logo", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            ?.let { Regex("""\bsrc\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
        val touch = Regex("""<link\b[^>]*rel\s*=\s*["'][^"']*apple-touch-icon[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE).find(html)?.value
            ?.let { Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
        val icon = Regex("""<link\b[^>]*rel\s*=\s*["'](?:shortcut )?icon["'][^>]*>""", RegexOption.IGNORE_CASE).findAll(html).map { it.value }.toList()
            .maxByOrNull { Regex("""sizes\s*=\s*["'](\d+)""").find(it)?.groupValues?.get(1)?.toIntOrNull() ?: 0 }
            ?.let { Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
        val logo = listOfNotNull(img, touch, icon, "/favicon.ico").firstNotNullOfOrNull { h -> abs(h)?.takeIf { it.startsWith("http") && !it.endsWith(".svg", true) } }.orEmpty()
        p(c).edit().putString("school", name).putString("logo", logo).apply()
    }

    // ---- calories: the page's own number, else an estimate for a usual portion of the dish ----
    private val kcalTable = listOf(
        "mercimek çorba" to 150, "ezogelin" to 140, "tarhana" to 110, "yayla çorba" to 130, "domates çorba" to 110, "işkembe" to 160, "çorba" to 120, "soup" to 120,
        "bulgur pilav" to 300, "pilav" to 350, "rice" to 350, "mantı" to 400, "makarna" to 330, "spagetti" to 330, "erişte" to 330, "pasta" to 330, "lazanya" to 420,
        "kuru fasulye" to 300, "taze fasulye" to 160, "nohut" to 280, "barbunya" to 260, "bezelye" to 180, "ıspanak" to 150, "pırasa" to 160, "kabak" to 140, "türlü" to 180, "sebze" to 160,
        "karnıyarık" to 330, "musakka" to 320, "imam bayıldı" to 250, "dolma" to 220, "sarma" to 200, "güveç" to 350, "kebap" to 400, "döner" to 380, "köfte" to 320, "kavurma" to 380,
        "haşlama" to 280, "hamburger" to 450, "pizza" to 500, "lahmacun" to 280, "pide" to 450, "börek" to 300, "gözleme" to 300, "menemen" to 220, "omlet" to 200, "yumurta" to 150,
        "tavuk sote" to 250, "tavuk" to 280, "chicken" to 280, "hindi" to 260, "balık" to 300, "fish" to 300, "et sote" to 330, "biftek" to 350, "beef" to 350,
        "patates kızartma" to 330, "patates püre" to 200, "püre" to 200, "patates" to 250, "potato" to 250, "kızartma" to 280,
        "cacık" to 80, "yoğurt" to 110, "yogurt" to 110, "ayran" to 70, "salata" to 90, "salad" to 90, "turşu" to 20, "zeytin" to 60, "ekmek" to 140, "bread" to 140,
        "sütlaç" to 260, "kazandibi" to 280, "puding" to 220, "muhallebi" to 230, "helva" to 400, "baklava" to 430, "şekerpare" to 380, "kemalpaşa" to 300, "revani" to 330,
        "tulumba" to 400, "kek" to 300, "kurabiye" to 250, "dondurma" to 200, "tatlı" to 330, "dessert" to 330, "komposto" to 120, "hoşaf" to 120, "meyve suyu" to 110,
        "meyve" to 80, "fruit" to 80, "elma" to 80, "portakal" to 70, "muz" to 100, "limonata" to 110, "çay" to 2, "kahve" to 5)
    /** The calories of a dish and whether they are an estimate. */
    fun kcalOf(d: Dish): Pair<Int, Boolean> {
        if (d.kcal > 0) return d.kcal to false
        val n = d.name.lowercase(java.util.Locale("tr"))
        return (kcalTable.firstOrNull { n.contains(it.first) }?.second ?: 0) to true
    }

    private fun menuLinks(html: String, base: String): List<String> {
        val out = LinkedHashSet<String>()
        val word = Regex("yemek|men[üu]|food|meal|mensa|cafeteria|kafeterya|beslenme|diyet|lunch|dinner", RegexOption.IGNORE_CASE)
        Regex("""<(?:a|iframe)\b[^>]*?(?:href|src)\s*=\s*["']([^"'#]+)["'][^>]*>(.*?)(?:</a>|</iframe>|$)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).findAll(html).forEach { m ->
            val href = m.groupValues[1]; val text = m.groupValues[2].replace(Regex("<[^>]+>"), " ")
            if (word.containsMatchIn(href) || word.containsMatchIn(text)) {
                val abs = runCatching { java.net.URL(java.net.URL(base), href).toString() }.getOrNull() ?: return@forEach
                if (abs.startsWith("http") && !abs.endsWith(".pdf", true) && abs != base) out += abs
            }
        }
        return out.toList()
    }

    // ---- reading the page ----
    private val trMonths = listOf("ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık")
    private val enMonths = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
    private val weekdays = listOf("pazartesi", "salı", "çarşamba", "perşembe", "cuma", "cumartesi", "pazar", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
        "pzt", "sal", "çar", "per", "cum", "cmt", "paz", "mon", "tue", "wed", "thu", "fri", "sat", "sun")
    private val mealWords = Regex("""^(öğle(\s+yemeği)?|akşam(\s+yemeği)?|kahvaltı|ara öğün|lunch|dinner|breakfast|supper|bugün|today|yarın|tomorrow|menü|menu|yemek listesi|günün menüsü|restoran|restaurant|seçenek(ler)?|alternatif|ana yemek|yan yemek|diyet menü|vegan menü)[:\s]*$""", RegexOption.IGNORE_CASE)
    private val junk = Regex("""@|https?://|www\.|©|telefon|phone|fax|faks|adres|address|mahalle|cadde|sokak|no:|kvkk|çerez|cookie|copyright|tüm hakları|all rights|giriş|login|ara$|search""", RegexOption.IGNORE_CASE)
    private val foodHint = Regex("""çorba|pilav|makarna|salata|tatlı|yoğurt|ayran|köfte|tavuk|kebap|döner|börek|fasulye|nohut|mercimek|patates|sebze|meyve|pide|güveç|sote|kızartma|dolma|sarma|helva|puding|komposto|cacık|turşu|ekmek|soup|rice|pasta|salad|dessert|chicken|beef|fish|balık|yogurt|fruit|bread|beans|potato|vegetable|kcal|kalori|\bsu\b""", RegexOption.IGNORE_CASE)

    private class DateHit(val y: Int, val m: Int, val d: Int)

    /** The page as plain lines (scripts, styles and the head left out; block tags end a line). */
    private fun lines(html: String): List<String> {
        var s = html.replace(Regex("""<(script|style|noscript|svg|head|template)\b.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        s = s.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), " ")
        s = s.replace(Regex("""<\s*br\s*/?>|</?\s*(p|div|li|ul|ol|td|th|tr|table|tbody|thead|h[1-6]|dt|dd|section|article|header|footer|nav|main|aside|option|label)\b[^>]*>""", RegexOption.IGNORE_CASE), "\n")
        s = s.replace(Regex("<[^>]+>"), " ")
        s = decode(s)
        return s.split('\n').map { it.replace(Regex("[\\s\\u00A0]+"), " ").trim() }.filter { it.isNotEmpty() }
    }

    private fun decode(s: String): String {
        var t = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"").replace("&#039;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">")
        t = Regex("&#(x?)([0-9a-fA-F]+);").replace(t) { m -> runCatching { String(Character.toChars(m.groupValues[2].toInt(if (m.groupValues[1].isEmpty()) 10 else 16))) }.getOrDefault("") }
        val named = mapOf("ccedil" to "ç", "Ccedil" to "Ç", "ouml" to "ö", "Ouml" to "Ö", "uuml" to "ü", "Uuml" to "Ü", "rsquo" to "’", "lsquo" to "‘", "ndash" to "–", "mdash" to "—", "hellip" to "…", "rdquo" to "”", "ldquo" to "“")
        return Regex("&([a-zA-Z]+);").replace(t) { m -> named[m.groupValues[1]] ?: m.value }
    }

    /** A date in the line, if the line is short enough to be a day's heading. */
    private fun dateOf(line: String, today: Calendar): DateHit? {
        val l = line.lowercase(java.util.Locale("tr"))
        if (l.length > 48) return null
        fun near(m: Int, d: Int): DateHit {
            // no year: the one that puts the day nearest to today
            val y0 = today.get(Calendar.YEAR)
            val best = listOf(y0 - 1, y0, y0 + 1).minByOrNull { y -> kotlin.math.abs(Calendar.getInstance().apply { clear(); set(y, m - 1, d) }.timeInMillis - today.timeInMillis) } ?: y0
            return DateHit(best, m, d)
        }
        Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""").find(l)?.let { val (y, m, d) = it.destructured; return DateHit(y.toInt(), m.toInt(), d.toInt()).takeIf { h -> h.m in 1..12 && h.d in 1..31 } }
        Regex("""\b(\d{1,2})[./-](\d{1,2})[./-](\d{2,4})\b""").find(l)?.let { val (d, m, y) = it.destructured
            val yy = y.toInt().let { v -> if (v < 100) 2000 + v else v }
            return DateHit(yy, m.toInt(), d.toInt()).takeIf { h -> h.m in 1..12 && h.d in 1..31 } }
        val months = trMonths + enMonths
        Regex("""\b(\d{1,2})\.?\s+([a-zçğıöşü]+)(?:\s+(\d{4}))?""").find(l)?.let { m ->
            val mi = months.indexOfFirst { mn -> m.groupValues[2].startsWith(mn.take(3)) && mn.startsWith(m.groupValues[2].take(3)) }
            if (mi >= 0) { val mo = mi % 12 + 1; val d = m.groupValues[1].toInt()
                return if (m.groupValues[3].isNotEmpty()) DateHit(m.groupValues[3].toInt(), mo, d) else near(mo, d) }
        }
        Regex("""\b([a-z]+)\s+(\d{1,2})(?:,?\s+(\d{4}))?""").find(l)?.let { m ->
            val mi = enMonths.indexOfFirst { mn -> m.groupValues[1].length >= 3 && mn.startsWith(m.groupValues[1]) }
            if (mi >= 0) { val d = m.groupValues[2].toInt(); return if (m.groupValues[3].isNotEmpty()) DateHit(m.groupValues[3].toInt(), mi + 1, d) else near(mi + 1, d) }
        }
        return null
    }

    private fun weekdayOnly(line: String): Int {
        val w = line.lowercase(java.util.Locale("tr")).trim().trim(',', '.', ':', '-', '–')
        val i = weekdays.indexOf(w)
        return if (i < 0) -1 else i % 7
    }

    private fun key(h: DateHit) = "%04d-%02d-%02d".format(h.y, h.m, h.d)

    /** A dish line made clean: calories and notes in brackets taken aside, numbering, prices and stray marks dropped, first letter up. */
    private fun dishOf(raw: String): Dish? {
        var s = raw.trim().trimStart('•', '-', '*', '·', '–', '—', '►', '▪', '○', '●').trim()
        s = s.replace(Regex("""^\d{1,2}[.)]\s+"""), "")
        var kcal = 0
        val cal = Regex("""\(?\s*(\d{2,4})\s*(kcal|kkal|cal|kalori)\s*\)?""", RegexOption.IGNORE_CASE).findAll(s).toList()
        cal.firstOrNull()?.let { kcal = it.groupValues[1].toInt() }
        cal.forEach { s = s.replace(it.value, " ") }
        s = s.replace(Regex("""\d+[.,]?\d*\s*(₺|tl|try)\b""", RegexOption.IGNORE_CASE), " ")
        var note = ""
        // notes in brackets ("vejetaryen", "etsiz"); allergen numbers ("1,3,4") are dropped
        Regex("""\(([^)]{1,30})\)""").findAll(s).toList().forEach { m ->
            val t = m.groupValues[1].trim()
            if (!t.matches(Regex("[\\d,\\s]+"))) note = (if (note.isEmpty()) "" else "$note, ") + t
            s = s.replace(m.value, " ")
        }
        s = s.replace(Regex("\\s+"), " ").trim().trim(',', ';', ':', '/', '-')
        if (s.endsWith(".") || s.endsWith("!") || s.endsWith("?")) return null
        if (s.length < 2 || s.length > 60 || junk.containsMatchIn(s) || mealWords.matches(s)) return null
        if (s.count { it.isDigit() } > 4 || s.count { it.isLetter() } < 2) return null
        if (s.split(' ').size > 8) return null
        return Dish(s.replaceFirstChar { it.titlecase(java.util.Locale("tr")) }, note, kcal)
    }

    /** All the days of the menu on the page, in their order (empty when the page shows no menu). */
    fun parse(html: String, school: String = ""): List<Day> {
        if (html.isBlank()) return emptyList()
        val schoolL = school.lowercase(java.util.Locale("tr")).trim()
        fun place(d: Dish): Boolean { val n = d.name.lowercase(java.util.Locale("tr")); return placeWords.containsMatchIn(n) || (schoolL.length > 3 && (n.contains(schoolL) || schoolL.contains(n))) }
        val ls = lines(html)
        val today = Calendar.getInstance()
        class Run(val key: String, val label: String, val items: MutableList<Dish> = ArrayList())
        val runs = ArrayList<Run>()
        var cur: Run? = null
        // a week table: several day headings in a row, then the dishes row by row (one cell per day)
        var header = ArrayList<Run>(); var col = 0
        var lastWasDate = false
        for (line in ls) {
            val h = dateOf(line, today)
            if (h != null) {
                val r = Run(key(h), line); runs += r
                if (lastWasDate) header.add(r) else { header = arrayListOf(r) }
                cur = r; col = 0; lastWasDate = true
                continue
            }
            if (weekdayOnly(line) >= 0 || mealWords.matches(line)) continue
            val target = cur ?: continue
            // a note line under a dish: "(vejetaryen)"
            if (line.startsWith("(") && line.endsWith(")") && target.items.isNotEmpty() && line.length < 32) {
                val last = target.items.removeAt(target.items.size - 1)
                target.items += Dish(last.name, (if (last.note.isEmpty()) "" else last.note + ", ") + line.trim('(', ')').trim(), last.kcal)
                continue
            }
            val d = dishOf(line)
            if (d == null) {
                // the page goes on with something else (an address, a long text): the day is closed
                if (line.length > 60 || junk.containsMatchIn(line)) { cur = null; header = ArrayList() }
                lastWasDate = false; continue
            }
            if (place(d)) { lastWasDate = false; continue }
            if (header.size >= 3) { header[col % header.size].items += d; col++ }
            else if (target.items.size < 14) target.items += d
            lastWasDate = false
        }
        // a name twice in one day that is not food is a label of the page ("Restaurant", "Seçenek"); a dish written twice is shown once
        runs.forEach { r -> val names = r.items.map { it.name.lowercase() }; r.items.retainAll { d -> foodHint.containsMatchIn(d.name) || names.count { it == d.name.lowercase() } < 2 } }
        var days = runs.filter { it.items.isNotEmpty() }.groupBy { it.key }.map { (k, rs) -> Day(k, rs.first().label, uniq(rs.flatMap { it.items })) }.sortedBy { it.key }
        // a line on most days that is not food is a button or heading of the page ("Seçili menüyü değerlendir")
        if (days.size >= 3) {
            val cnt = HashMap<String, Int>()
            days.forEach { d -> d.dishes.map { it.name.lowercase() }.toSet().forEach { cnt[it] = (cnt[it] ?: 0) + 1 } }
            val bad = cnt.filter { (n, c) -> c >= maxOf(3.0, days.size * .6) && !foodHint.containsMatchIn(n) }.keys
            if (bad.isNotEmpty()) days = days.map { d -> Day(d.key, d.label, d.dishes.filter { it.name.lowercase() !in bad }) }.filter { it.dishes.isNotEmpty() }
        }
        // the last day can run into the page's foot: it keeps no more dishes than the longest other day
        if (days.size >= 2) {
            val most = days.dropLast(1).maxOf { it.dishes.size }
            val last = days.last()
            if (last.dishes.size > most) days = days.dropLast(1) + Day(last.key, last.label, last.dishes.take(most))
        }
        if (days.isNotEmpty()) return days.sortedBy { it.key }
        // no days named: the longest run of food lines is today's menu
        var best = emptyList<Dish>(); var run = ArrayList<Dish>(); var hits = 0; var bestHits = 0
        for (line in ls) {
            val d = dishOf(line)
            if (d != null && line.length <= 60 && !place(d)) { run += d; if (foodHint.containsMatchIn(line)) hits++ }
            else { if (hits >= 2 && hits > bestHits) { best = run.toList(); bestHits = hits }; run = ArrayList(); hits = 0 }
        }
        if (hits >= 2 && hits > bestHits) best = run.toList()
        best = uniq(best)
        return if (best.size >= 2) listOf(Day("", tr("Menu", "Menü"), best.take(14))) else emptyList()
    }

    fun todayKey(offset: Int = 0): String = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.let { "%04d-%02d-%02d".format(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)) }

    /** The day to show now: today until the evening time, then the next day (or the next day the page has). */
    fun dayNow(c: Context, days: List<Day>): Day? {
        if (days.isEmpty()) return null
        val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
        val want = if (now >= eve(c)) todayKey(1) else todayKey(0)
        return days.firstOrNull { it.key == want } ?: days.firstOrNull { it.key > want } ?: days.firstOrNull { it.key.isEmpty() } ?: days.last()
    }

    fun dayTitle(d: Day): String {
        if (d.key.isEmpty()) return d.label
        if (d.key == todayKey(0)) return tr("Today", "Bugün")
        if (d.key == todayKey(1)) return tr("Tomorrow", "Yarın")
        val (y, m, dd) = d.key.split('-').map { it.toInt() }
        val cal = Calendar.getInstance().apply { clear(); set(y, m - 1, dd) }
        val wd = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sunday
        val trW = listOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")[wd - 1]
        val enW = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")[wd - 1]
        return tr("$enW, ${enMonths[m - 1].replaceFirstChar { it.uppercase() }} $dd", "$dd ${trMonths[m - 1].replaceFirstChar { it.titlecase(java.util.Locale("tr")) }} $trW")
    }

    /** The school's own logo (the page's touch icon or favicon, from the menu's own site), kept as a file for the notification. */
    private fun logoFile(c: Context) = java.io.File(c.filesDir, "meal_logo.png")
    private fun keepLogo(c: Context, html: String, page: String) {
        val f = logoFile(c)
        if (f.isFile && System.currentTimeMillis() - f.lastModified() < 7L * 86_400_000L) return
        val base = java.net.URL(page)
        val links = Regex("""<link[^>]+rel=["'][^"']*(apple-touch-icon|icon)[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE).findAll(html)
            .mapNotNull { Regex("""href=["']([^"']+)["']""").find(it.value)?.groupValues?.get(1) }.toList()
        val tries = links.sortedByDescending { it.contains("apple") || it.contains("192") || it.contains("180") } + listOf("/apple-touch-icon.png", "/favicon.ico")
        for (t in tries) {
            val bmp = runCatching {
                val u = java.net.URL(base, t).toString()
                val body = http.newCall(okhttp3.Request.Builder().url(u).header("User-Agent", UA).build()).execute().use { r -> if (r.isSuccessful) r.body?.bytes() else null }
                body?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
            }.getOrNull() ?: continue
            if (bmp.width < 16) continue
            f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            return
        }
    }
    private fun logoBitmap(c: Context): android.graphics.Bitmap? = logoFile(c).takeIf { it.isFile }?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }

    // ---- a picture for each dish (DuckDuckGo images, Bing when it refuses), kept by name ----
    private val picMem = java.util.concurrent.ConcurrentHashMap<String, String>()
    // one search at a time: many at once (a whole week) made the image search refuse the later days
    private val picLock = kotlinx.coroutines.sync.Mutex()
    private val drinkWords = listOf("ayran", "şalgam", "salgam", "limonata", "meyve suyu", "kola", "gazoz", "soda", "maden suyu", "çay", "kahve", "komposto", "hoşaf", "hosaf",
        "şerbet", "serbet", "boza", "süt", "kefir", "smoothie", "milkshake", "juice", "lemonade", "içecek", "icecek", "su ")
    /** A drink, not a dish: searched as a drink (an "ayran" is a glass, not a plate). */
    fun isDrink(dish: String): Boolean {
        val d = dish.lowercase(java.util.Locale("tr")); val words = d.split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        return drinkWords.map { it.trim() }.any { w -> if (' ' in w) d.contains(w) else words.any { t -> if (w.length <= 3) t == w || t == w + "yu" else t.startsWith(w) } }
    }

    // a result is kept only when its title or address speaks of food or drink: never logos, drawings, shops, animals, fields or people
    private fun fold(s: String) = s.lowercase(java.util.Locale("tr")).replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i').replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
    private fun tokens(s: String) = fold(s).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    private val notFoodExact = setOf("logo", "icon", "ikon", "vector", "vektor", "clipart", "cartoon", "illustration", "drawing", "svg", "font", "map", "book", "toy", "shirt",
        "tshirt", "poster", "sticker", "emoji", "meme", "farm", "animal", "field", "tree", "seed", "store", "shop", "market", "supermarket", "garden", "person", "actor", "singer")
    private val notFoodRoot = listOf("cizim", "harita", "kitap", "oyuncak", "tisort", "ciftlik", "hayvan", "tarla", "agac", "tohum", "fidan", "magaza", "bahce", "oyuncu",
        "sarkici", "boyama", "coloring", "cartoon", "vektor", "illustrat", "clipart", "wallpaper")
    private fun notFood(s: String): Boolean { val t = tokens(s); return t.any { it in notFoodExact || notFoodRoot.any { r -> it.startsWith(r) } } }
    private val foodRoot = listOf("yemek", "tarif", "recipe", "food", "mutfak", "kitchen", "cuisine", "dish", "lezzet", "nefis", "lokanta", "restoran", "corba", "soup", "tatli",
        "dessert", "icecek", "drink", "beverage", "bardak", "tabak", "plate", "kahvalti", "breakfast", "salata", "salad", "pilav", "kebap", "kebab", "menu", "meal", "ogun",
        "homemade", "pisir", "cook", "baked", "firin", "izgara", "grill", "sauce", "meze")
    private fun foodHit(s: String): Boolean { val t = tokens(s); return t.any { w -> foodRoot.any { w.startsWith(it) } } || foodHint.containsMatchIn(s) }
    /** The dish's own words in the result's title or address ("çorbası" counts for "çorba"). */
    private fun dishHit(dish: String, s: String): Boolean {
        val t = tokens(s)
        return tokens(dish).filter { it.length >= 2 }.any { w -> val stem = if (w.length <= 4) w else w.take(maxOf(4, w.length - 2)); t.any { if (w.length <= 3) it == w || it.startsWith(w) && it.length <= w.length + 3 else it.startsWith(stem) } }
    }
    /** The best food or drink picture among the results (title and address of each), or null when none of them is food or drink. */
    private fun bestFood(dish: String, results: List<Triple<String, String, String>>): String? = results
        .filter { (img, title, page) -> img.startsWith("http") && !notFood("$title $page $img") }
        .map { r -> val s = "${r.second} ${r.third} ${r.first}"; val d = dishHit(dish, s); val f = foodHit(s); r.first to (if (d && f) 3 else if (d) 2 else if (f) 1 else 0) }
        .filter { it.second > 0 }.maxByOrNull { it.second }?.first

    suspend fun picture(c: Context, dish: String): String? = withContext(Dispatchers.IO) {
        val k = dish.lowercase()
        picMem[k]?.let { return@withContext it.ifEmpty { null } }
        // a new store: pictures found before this change could be logos or fields, so they are searched again
        val sp = c.getSharedPreferences("meal_pics2", Context.MODE_PRIVATE)
        sp.getString(k, null)?.let { v ->
            // a miss is tried again after a day (it may have been a refused search, not a dish with no picture)
            if (v.isNotEmpty() || System.currentTimeMillis() - sp.getLong("$k#t", 0) < 86_400_000L) { picMem[k] = v; return@withContext v.ifEmpty { null } }
        }
        picLock.withLock {
            picMem[k]?.let { return@withLock it.ifEmpty { null } }
            // only food and drink: the dish on a plate (a drink in a glass), never logos, drawings or shops
            val q = URLEncoder.encode(if (isDrink(dish)) "$dish içecek bardak -logo -vektör -çizim" else "$dish yemeği tabak -logo -vektör -çizim", "UTF-8")
            var img: String? = null
            var answered = false
            repeat(2) { n ->
                if (img != null || answered) return@repeat
                if (n > 0) kotlinx.coroutines.delay(1500)
                val page = runCatching { get("https://duckduckgo.com/?q=$q&iax=images&ia=images") }.getOrDefault("")
                val vqd = Regex("""vqd=["']?([\d-]+)""").find(page)?.groupValues?.get(1) ?: return@repeat
                img = runCatching {
                    val a = JSONObject(get("https://duckduckgo.com/i.js?l=tr-tr&o=json&q=$q&vqd=$vqd&f=,,,&p=1", "https://duckduckgo.com/")).getJSONArray("results")
                    answered = true
                    bestFood(dish, (0 until minOf(a.length(), 20)).map { a.getJSONObject(it) }.map { o -> Triple(o.optString("thumbnail"), o.optString("title"), o.optString("url") + " " + o.optString("image")) })
                }.getOrNull()
            }
            if (img == null) img = runCatching {
                val page = get("https://www.bing.com/images/search?q=$q&form=HDRSC2&first=1")
                if (page.isNotEmpty()) answered = true
                // each result's own data (picture, title, page): only one whose words are food or drink is taken
                val rs = Regex("""\sm="(\{[^"]*?\})"""").findAll(page).mapNotNull { m ->
                    runCatching { JSONObject(decode(m.groupValues[1])) }.getOrNull()?.let { o -> Triple(o.optString("turl").ifEmpty { o.optString("murl") }, o.optString("t") + " " + o.optString("desc"), o.optString("purl") + " " + o.optString("murl")) }
                }.take(20).toList()
                bestFood(dish, rs)
            }.getOrNull()
            // a miss is kept for a day only when a search really answered (a refused one is not remembered)
            if (img != null || answered) sp.edit().putString(k, img.orEmpty()).putLong("$k#t", System.currentTimeMillis()).apply()
            if (img != null) picMem[k] = img!!
            kotlinx.coroutines.delay(400)
            img
        }
    }

    // ---- the calendar ----
    /**
     * Puts the day straight into the phone's calendar (no calendar screen in between): an all-day event on the calendar chosen as default in
     * Pulse's Calendar, else the first one that can be written. A day already there is not added twice. False without the calendar permission.
     */
    fun toCalendarDirect(c: Context, d: Day): Boolean {
        if (c.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        return runCatching {
            val cals = com.umutk.pulse.CalData.calendars(c).filter { it.writable }
            runCatching { com.umutk.pulse.CalPrefs.load(c) }
            val cal = cals.firstOrNull { it.id == com.umutk.pulse.CalPrefs.defCal } ?: cals.firstOrNull() ?: return@runCatching false
            val day = if (d.key.isEmpty()) Calendar.getInstance() else d.key.split('-').map { it.toInt() }.let { (y, m, dd) -> Calendar.getInstance().apply { clear(); set(y, m - 1, dd, 0, 0) } }
            val s = day.timeInMillis; val e = s + 24 * 60 * 60_000L
            val title = tr("Menu", "Yemek") + ": " + d.dishes.take(3).joinToString(", ") { it.name }
            if (com.umutk.pulse.CalData.events(c, s, e).any { it.title == title }) return@runCatching true
            val desc = d.dishes.joinToString("\n") { "• " + it.name + (if (it.note.isNotEmpty()) " (${it.note})" else "") + (if (it.kcal > 0) " · ${it.kcal} kcal" else "") }
            com.umutk.pulse.CalData.save(c, 0L, cal.id, title, "", desc, true, s, e, null, emptyList())
        }.getOrDefault(false)
    }

    fun toCalendar(c: Context, d: Day) {
        val cal = if (d.key.isEmpty()) Calendar.getInstance() else d.key.split('-').map { it.toInt() }.let { (y, m, dd) -> Calendar.getInstance().apply { clear(); set(y, m - 1, dd, 12, 0) } }
        val i = Intent(Intent.ACTION_INSERT).setData(android.provider.CalendarContract.Events.CONTENT_URI)
            .putExtra(android.provider.CalendarContract.Events.TITLE, tr("Menu", "Yemek") + ": " + d.dishes.take(3).joinToString(", ") { it.name })
            .putExtra(android.provider.CalendarContract.Events.DESCRIPTION, d.dishes.joinToString("\n") { "• " + it.name + (if (it.note.isNotEmpty()) " (${it.note})" else "") + (if (it.kcal > 0) " · ${it.kcal} kcal" else "") })
            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, cal.timeInMillis + 60 * 60_000L)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { c.startActivity(i) }.onFailure { android.widget.Toast.makeText(c, tr("No calendar app", "Takvim uygulaması yok"), android.widget.Toast.LENGTH_SHORT).show() }
    }

    // ---- the twice-a-day notice ----
    private const val CH = "meal_menu"
    private fun pi(c: Context, flags: Int) = PendingIntent.getBroadcast(c, 4417, Intent(c, MealMenuReceiver::class.java).setAction("com.umutk.pulse.MEAL"), flags or PendingIntent.FLAG_IMMUTABLE)

    /** Sets the next notice (the nearer of the two times); off or without a page, nothing is set. */
    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        pi(c, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
        if (!notifyOn(c) || url(c).isEmpty()) return
        val now = Calendar.getInstance()
        val next = listOf(noon(c), eve(c)).flatMap { t -> listOf(0, 1).map { add -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, add); set(Calendar.HOUR_OF_DAY, t / 60); set(Calendar.MINUTE, t % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) } } }
            .filter { it.after(now) }.minByOrNull { it.timeInMillis } ?: return
        val pending = pi(c, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
    }

    // ---- the weekly refresh: Monday 09:00 the page is read again; when it holds no day of this week yet, it is tried
    // again the next morning at 09:00, at most 5 mornings, then it waits for the next Monday ----
    private fun wpi(c: Context, flags: Int) = PendingIntent.getBroadcast(c, 4419, Intent(c, MealMenuReceiver::class.java).setAction("com.umutk.pulse.MEAL_WEEK"), flags or PendingIntent.FLAG_IMMUTABLE)
    fun tries(c: Context) = p(c).getInt("week_tries", 0)

    /** Sets the next weekly read: the next morning while retries are left, else the next Monday 09:00. */
    fun scheduleWeek(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        wpi(c, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
        if (url(c).isEmpty()) return
        val now = Calendar.getInstance()
        val at = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val t = tries(c)
        if (t in 1..4) { if (!at.after(now)) at.add(Calendar.DAY_OF_YEAR, 1) }
        else while (at.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY || !at.after(now)) at.add(Calendar.DAY_OF_YEAR, 1)
        val pending = wpi(c, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.timeInMillis, pending) }
    }

    /** True when the menu holds a day of this week from today on (the new week's menu is out). */
    fun hasThisWeek(days: List<Day>): Boolean {
        val today = todayKey(0); val end = todayKey(7)
        return days.any { it.key.isNotEmpty() && it.key >= today && it.key < end }
    }

    /** One weekly read (background thread). Never throws. */
    fun weekRun(c: Context) {
        val days = runCatching { kotlinx.coroutines.runBlocking { load(c) } }.getOrDefault(emptyList())
        val ok = hasThisWeek(days)
        val t = tries(c)
        p(c).edit().putInt("week_tries", if (ok || t >= 5) 0 else t + 1).apply()
    }

    fun show(c: Context, d: Day) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, tr("Meal menu", "Yemek menüsü"), NotificationManager.IMPORTANCE_DEFAULT))
        val open = c.packageManager.getLaunchIntentForPackage(c.packageName)?.apply { putExtra("start", "toolkit:meal"); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val tap = open?.let { PendingIntent.getActivity(c, 4418, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        val body = d.dishes.joinToString("\n") { "• " + it.name + (if (it.note.isNotEmpty()) " (${it.note})" else "") }
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle(tr("Menu", "Yemek") + " · " + dayTitle(d)).setContentText(d.dishes.joinToString(", ") { it.name })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setAutoCancel(true).apply { logoBitmap(c)?.let { setLargeIcon(it) } }.apply { if (tap != null) setContentIntent(tap) }.build()
        try { NotificationManagerCompat.from(c).notify(4417, n) } catch (_: SecurityException) { }
    }
}

/** The notice: the page is read again, the day due is shown, and the next notice is set (after a reboot too). */
class MealMenuReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) { runCatching { MealMenu.schedule(c); MealMenu.scheduleWeek(c); Kyk.schedule(c) }; return }
        if (i.action == "com.umutk.pulse.KYK") { runCatching { Kyk.fire(c) }; return }
        val done = goAsync()
        if (i.action == "com.umutk.pulse.MEAL_WEEK") {
            Thread {
                try { runCatching { MealMenu.weekRun(c) } } finally { runCatching { MealMenu.scheduleWeek(c) }; done.finish() }
            }.start()
            return
        }
        Thread {
            try {
                val days = runCatching { kotlinx.coroutines.runBlocking { MealMenu.load(c) } }.getOrDefault(emptyList()).ifEmpty { MealMenu.cached(c) }
                val now = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
                // the evening notice is for the next day; the noon one for today
                val want = MealMenu.todayKey(if (now >= MealMenu.eve(c) - 5) 1 else 0)
                days.firstOrNull { it.key == want }?.let { MealMenu.show(c, it) }
            } finally { MealMenu.schedule(c); done.finish() }
        }.start()
    }
}

/** Two menus: the school's (its web page) and KYK's (pasted from an AI's reading of the photo). */
@Composable
internal fun MealMenuTool() {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(ctx.getSharedPreferences("meal_menu", Context.MODE_PRIVATE).getString("tab", "school") ?: "school") }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("school" to tr("School", "Okul"), "kyk" to "KYK").forEach { (k, n) ->
                val on = tab == k
                Row(Modifier.clip(RoundedCornerShape(T.radius)).background(if (on) T.accent else T.panel).border(1.dp, if (on) T.accent else T.line, RoundedCornerShape(T.radius))
                    .clickable { tab = k; ctx.getSharedPreferences("meal_menu", Context.MODE_PRIVATE).edit().putString("tab", k).apply() }.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (k == "kyk") { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.umutk.pulse.R.drawable.gsb_logo), null, Modifier.size(20.dp)); Spacer(Modifier.width(6.dp)) }
                    Text(n, color = if (on) androidx.compose.ui.graphics.Color.White else T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (tab == "kyk") KykMenuTool() else SchoolMenuTool()
    }
}

@Composable
private fun SchoolMenuTool() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf(MealMenu.url(ctx)) }
    var days by remember { mutableStateOf(MealMenu.cached(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(MealMenu.dayNow(ctx, days)?.key) }
    var notify by remember { mutableStateOf(MealMenu.notifyOn(ctx)) }
    var noon by remember { mutableStateOf(MealMenu.noon(ctx)) }
    var eve by remember { mutableStateOf(MealMenu.eve(ctx)) }
    fun go() {
        if (url.isBlank()) return
        MealMenu.setUrl(ctx, url); busy = true; failed = false
        scope.launch {
            val got = MealMenu.load(ctx, url).ifEmpty { MealMenu.loadRendered(ctx, url) }
            busy = false; failed = got.isEmpty()
            if (got.isNotEmpty()) { days = got; pick = MealMenu.dayNow(ctx, got)?.key; MealMenu.schedule(ctx) }
            MealMenu.scheduleWeek(ctx)
        }
    }
    LaunchedEffect(Unit) { if (url.isNotBlank()) go() }
    // the menu goes into the calendar directly; the permission is asked once, without it the calendar's own screen opens
    var waiting by remember { mutableStateOf<List<MealMenu.Day>>(emptyList()) }
    fun put(list: List<MealMenu.Day>) {
        scope.launch {
            val n = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { list.count { MealMenu.toCalendarDirect(ctx, it) } }
            if (n > 0) android.widget.Toast.makeText(ctx, tr("Added to the calendar", "Takvime eklendi") + if (list.size > 1) " ($n)" else "", android.widget.Toast.LENGTH_SHORT).show()
            else list.firstOrNull()?.let { MealMenu.toCalendar(ctx, it) }
        }
    }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { put(waiting) }
    fun addDays(list: List<MealMenu.Day>) {
        if (list.isEmpty()) return
        if (ctx.checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) put(list)
        else { waiting = list; perm.launch(arrayOf(android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR)) }
    }
    fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    fun askTime(cur: Int, set: (Int) -> Unit) {
        android.app.TimePickerDialog(ctx, { _, h, mi -> set(h * 60 + mi) }, cur / 60, cur % 60, true).show()
    }
    var school by remember { mutableStateOf(MealMenu.school(ctx)) }
    var logo by remember { mutableStateOf(MealMenu.logo(ctx)) }
    LaunchedEffect(days) { school = MealMenu.school(ctx); logo = MealMenu.logo(ctx) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (school.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(T.radius)).background(androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
                if (logo.isNotEmpty()) coil.compose.AsyncImage(logo, school, Modifier.size(36.dp), contentScale = ContentScale.Fit) else PIcon("school", T.sub, 22.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text(school, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        // folded at first: only today's menu shows; the chevron opens the page address, the other days and the notification times
        var expanded by remember { mutableStateOf(ctx.getSharedPreferences("meal_menu", Context.MODE_PRIVATE).getBoolean("expanded", false)) }
        val showAll = expanded || days.isEmpty()
        if (days.isNotEmpty()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).clickable {
            expanded = !expanded; ctx.getSharedPreferences("meal_menu", Context.MODE_PRIVATE).edit().putBoolean("expanded", expanded).apply()
        }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (expanded) tr("All days", "Tüm günler") else tr("Today", "Bugün"), color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            val turn by androidx.compose.animation.core.animateFloatAsState(if (expanded) 180f else 0f, label = "mealFold")
            Box(Modifier.graphicsLayer { rotationZ = turn }) { PIcon("down", T.sub, 20.dp) }
        }
        if (showAll) PCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PIcon("globe", T.sub, 20.dp)
                PField(url, { url = it }, tr("Menu page address", "Menü sayfasının adresi"), Modifier.weight(1f), onDone = { go() })
                PButton(if (busy) "…" else tr("Show", "Göster"), compact = true) { go() }
            }
            if (failed) Text(tr("No menu found on this page", "Bu sayfada menü bulunamadı"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
        val day = (if (showAll) days.firstOrNull { it.key == pick } else null) ?: MealMenu.dayNow(ctx, days)
        if (!showAll) Unit
        else if (days.count { it.key.isNotEmpty() } > 1) MiniCal(days.map { it.key }.filter { it.isNotEmpty() }.toSet(), day?.key) { pick = it }
        else if (days.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days, key = { it.key + it.label }) { d ->
                val on = d === day
                Text(MealMenu.dayTitle(d), color = if (on) androidx.compose.ui.graphics.Color.White else T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(T.radius)).background(if (on) T.accent else T.panel).border(1.dp, if (on) T.accent else T.line, RoundedCornerShape(T.radius))
                        .clickable { pick = d.key }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
        if (day != null) PCard(Modifier.animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(MealMenu.dayTitle(day), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                val ks = day.dishes.map { MealMenu.kcalOf(it) }
                val kcal = ks.sumOf { it.first }
                if (kcal > 0) Text((if (ks.any { it.second && it.first > 0 }) "~" else "") + "$kcal kcal", color = T.sub, fontSize = 13.sp)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { addDays(listOf(day)) }, contentAlignment = Alignment.Center) { PIcon("calendar", T.text, 20.dp) }
                // every day of the menu at once
                if (days.size > 1) Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { addDays(days.filter { it.key.isNotEmpty() }) }, contentAlignment = Alignment.Center) { PIcon("selectAll", T.text, 20.dp) }
            }
            day.dishes.forEach { d -> DishRow(d) }
        }
        if (showAll) PCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon("bell", T.sub, 20.dp); Spacer(Modifier.width(10.dp))
                Text(tr("Notify", "Bildir"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                PSwitch(notify, { notify = it; MealMenu.setNotify(ctx, it) })
            }
            if (notify) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PButton(tr("Today", "Bugün") + "  " + hm(noon), Modifier.weight(1f), compact = true) { askTime(noon) { noon = it; MealMenu.setTimes(ctx, noon, eve) } }
                PButton(tr("Tomorrow", "Yarın") + "  " + hm(eve), Modifier.weight(1f), compact = true) { askTime(eve) { eve = it; MealMenu.setTimes(ctx, noon, eve) } }
            }
        }
    }
}

@Composable
internal fun DishRow(d: MealMenu.Dish) {
    val ctx = LocalContext.current
    var pic by remember(d.name) { mutableStateOf<String?>(null) }
    LaunchedEffect(d.name) { pic = MealMenu.picture(ctx, d.name) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(T.radius)).background(T.panel), contentAlignment = Alignment.Center) {
            val u = pic
            if (u != null) coil.compose.AsyncImage(u, d.name, Modifier.size(64.dp), contentScale = ContentScale.Crop)
            else PIcon("image", T.sub, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(d.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val (k, est) = MealMenu.kcalOf(d)
            val meta = listOfNotNull(d.note.takeIf { it.isNotEmpty() }, k.takeIf { it > 0 }?.let { (if (est) "~" else "") + "$it kcal" }).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, color = T.sub, fontSize = 13.sp)
        }
    }
}
