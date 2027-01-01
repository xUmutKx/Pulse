package com.umutk.pulse.extras.cts.ui

import android.webkit.WebView
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pulse's own results page (AMOLED): the question line on top, Google's AI answer under it (in the language of the question),
 * then the pictures (a row and a half, the rest one tap away) and the web results drawn by Pulse itself, not a site's page.
 */
internal object CtsOwnData {
    class Hit(val title: String, val url: String, val snippet: String, val host: String, val src: MutableSet<String> = linkedSetOf())
    class Pic(val thumb: String, val full: String, val page: String, val title: String = "", val source: String = "")
    class Page(val hits: List<Hit>, val pics: List<Pic>, val abstract: String, val abstractSrc: String, val by: Map<String, List<Hit>> = emptyMap())

    private val http by lazy { okhttp3.OkHttpClient.Builder().callTimeout(12, java.util.concurrent.TimeUnit.SECONDS).build() }
    // Google's own client: no cookies kept or sent, and redirects are not followed (a consent or sign-in page is not walked into)
    private val googleHttp by lazy { http.newBuilder().cookieJar(okhttp3.CookieJar.NO_COOKIES).followRedirects(false).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Page>()

    private fun get(url: String, ref: String? = null): String = runCatching {
        val b = okhttp3.Request.Builder().url(url).header("User-Agent", UA).header("Accept-Language", if (turkish(url)) "tr-TR,tr;q=0.9" else "en-US,en;q=0.9")
        if (ref != null) b.header("Referer", ref)
        http.newCall(b.build()).execute().use { it.body?.string().orEmpty() }
    }.getOrDefault("")

    private fun turkish(s: String) = s.contains("kl=tr") || s.contains("hl=tr")

    /** What the AI box asks for a search: a lone word or two is asked to be explained, a longer text goes as it is. */
    fun explainAsk(q: String): String = explainAsk0(q) + CtsQuiz.formatNote(q)

    private fun explainAsk0(q: String): String {
        val t = q.trim()
        val words = t.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 3 || t.endsWith("?")) return t
        return if (isTurkish(t) || java.util.Locale.getDefault().language == "tr") "\"$t\" nedir, ne anlama gelir? Kısaca açıkla" else "What is \"$t\"? Explain briefly"
    }

    /** The question is Turkish (its letters or its common words): the answers come in Turkish too. */
    fun isTurkish(q: String): Boolean {
        if (q.any { it in "çğıöşüÇĞİÖŞÜ" }) return true
        val w = q.lowercase().split(Regex("\\W+")).toSet()
        return w.intersect(setOf("ne", "nedir", "nasıl", "neden", "kim", "nerede", "hangi", "bu", "ve", "ile", "için", "mi", "mı", "fiyat", "anlamı")).isNotEmpty()
    }

    private fun clean(s: String) = android.text.Html.fromHtml(s, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()

    /** The sources the page can show alone (with their logos); "All" weaves them together. Google is the default. */
    val SOURCES = listOf("Google" to "google.com", "DuckDuckGo" to "duckduckgo.com", "Brave" to "search.brave.com", "Mojeek" to "mojeek.com")

    /**
     * Every source at once: Google, DuckDuckGo, Brave and Mojeek; the lists are woven together by rank, a page found by several is shown once with all
     * their marks. [part] gets the page as it fills (it used to wait for the slowest source, up to twelve seconds): from Google's answer on, or from
     * 700 ms on with whatever is there; what is shown keeps its place and later finds go under it.
     */
    suspend fun load(q0: String, part: ((Page) -> Unit)? = null): Page {
        val q = CtsLinkFix.fix(q0)
        cache[q]?.let { return it }
        return withContext(Dispatchers.IO) {
            coroutineScope {
                val scope = this
                val tr = isTurkish(q)
                val enc = URLEncoder.encode(q, "UTF-8")
                val lock = Any()
                val got = HashMap<String, List<Hit>>()
                var pics = emptyList<Pic>(); var abs = "" to ""; var shown = emptyList<Hit>(); var open = false
                fun build(): Page {
                    val lists = listOf("Google", "DuckDuckGo", "Brave", "Mojeek").map { it to got[it].orEmpty() }
                    val all = weave(lists)
                    val now = all.associateBy { key(it.url) }
                    val have = shown.map { key(it.url) }.toHashSet()
                    shown = shown.map { now[key(it.url)] ?: it } + all.filter { key(it.url) !in have }
                    return Page(shown, pics, abs.first, abs.second, lists.associate { (n, l) -> n to l.onEach { it.src += n } })
                }
                fun show() { if (part != null && open && scope.coroutineContext[kotlinx.coroutines.Job]?.isActive != false && got.values.any { it.isNotEmpty() }) part(build()) }
                fun put(name: String, l: List<Hit>) = synchronized(lock) { got[name] = l; if (name == "Google" && l.isNotEmpty()) open = true; show() }
                val timer = launch { kotlinx.coroutines.delay(700); synchronized(lock) { if (!open) { open = true; show() } } }
                listOf(
                    async { put("Google", googleHits(enc, tr)) },
                    async { put("DuckDuckGo", webHits(enc, tr)) },
                    async { put("Brave", braveHits(enc)) },
                    async { put("Mojeek", mojeekHits(enc)) },
                    async { val p = pictures(enc, tr); synchronized(lock) { pics = p; show() } },
                    async { val a = instant(enc); synchronized(lock) { abs = a; show() } },
                ).forEach { it.await() }
                timer.cancel()
                synchronized(lock) { build() }.also { if (it.hits.isNotEmpty() || it.pics.isNotEmpty()) cache[q] = it }
            }
        }
    }

    /** The page made again with Bing and Yahoo too, for a search the other sources gave nothing for. */
    suspend fun more(q0: String, base: Page): Page = withContext(Dispatchers.IO) {
        val q = CtsLinkFix.fix(q0)
        val enc = URLEncoder.encode(q, "UTF-8")
        coroutineScope {
            val b = async { bingHits(enc, isTurkish(q)) }
            val y = async { yahooHits(enc) }
            val lists = base.by.toList() + listOf("Bing" to b.await(), "Yahoo" to y.await())
            Page(weave(lists), base.pics, base.abstract, base.abstractSrc, lists.associate { (n, l) -> n to l.onEach { if (!it.src.contains(n)) it.src += n } })
                .also { if (it.hits.isNotEmpty()) cache[q] = it }
        }
    }

    /**
     * Page [n] (1, 2, ...) of the same search from Google, DuckDuckGo, Brave and Mojeek, woven the same way (Google leading) and
     * added under [base]; a page already shown is not listed again. Null when no source had anything more.
     */
    suspend fun next(q0: String, n: Int, base: Page): Page? = withContext(Dispatchers.IO) {
        val q = CtsLinkFix.fix(q0)
        val tr = isTurkish(q)
        val enc = URLEncoder.encode(q, "UTF-8")
        coroutineScope {
            val g = async { googleHits(enc, tr, n) }
            val web = async { webHits(enc, tr, n) }
            val br = async { braveHits(enc, n) }
            val mj = async { mojeekHits(enc, n) }
            val lists = listOf("Google" to g.await(), "DuckDuckGo" to web.await(), "Brave" to br.await(), "Mojeek" to mj.await())
            val seen = base.hits.map { key(it.url) }.toHashSet()
            val fresh = weave(lists).filter { seen.add(key(it.url)) }
            if (fresh.isEmpty()) null
            else Page(base.hits + fresh, base.pics, base.abstract, base.abstractSrc,
                (base.by.keys + lists.map { it.first }).associateWith { name -> base.by[name].orEmpty() + lists.firstOrNull { it.first == name }?.second.orEmpty().onEach { it.src += name } })
        }
    }

    /** Tracking tails (utm_*, click ids) taken off a result's address, so the page opened does not learn where the click came from. */
    fun untrack(u: String): String = runCatching {
        val uri = android.net.Uri.parse(u)
        if (uri.query.isNullOrEmpty()) return u
        val drop = setOf("gclid", "fbclid", "yclid", "msclkid", "ved", "usg", "sa", "ei", "oq", "gs_lcp", "sca_esv", "_ga", "mc_cid", "mc_eid")
        val b = uri.buildUpon().clearQuery()
        uri.queryParameterNames.filter { !it.startsWith("utm_") && it !in drop }.forEach { k -> uri.getQueryParameters(k).forEach { v -> b.appendQueryParameter(k, v) } }
        b.build().toString()
    }.getOrDefault(u)

    // Bing: each result a b_algo item, its link (sometimes Bing's own redirect, with the address inside it) and the text under it
    private fun bingHits(enc: String, tr: Boolean): List<Hit> {
        val html = get("https://www.bing.com/search?q=$enc&setlang=" + (if (tr) "tr" else "en") + "&cc=" + (if (tr) "TR" else "US"))
        val out = ArrayList<Hit>()
        Regex("""<li class="b_algo"[^>]*>(.*?)</li>""", RegexOption.DOT_MATCHES_ALL).findAll(html).forEach { m ->
            val b = m.groupValues[1]
            val a = Regex("""<h2[^>]*>\s*<a[^>]+href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL).find(b) ?: return@forEach
            var u = a.groupValues[1].replace("&amp;", "&")
            if (u.contains("bing.com/ck/")) Regex("""[?&]u=a1([^&]+)""").find(u)?.let { r ->
                u = runCatching { String(android.util.Base64.decode(r.groupValues[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP)) }.getOrDefault(u)
            }
            if (!u.startsWith("http") || u.contains("bing.com/")) return@forEach
            val snip = Regex("""<p[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL).find(b)?.groupValues?.get(1).orEmpty()
            out += Hit(clean(a.groupValues[2]), u, clean(snip).take(300), hostOf(u))
        }
        return out.distinctBy { key(it.url) }.take(15)
    }

    // Yahoo: the title links go through Yahoo's redirect, the real address sits in its RU= part
    private fun yahooHits(enc: String): List<Hit> {
        val html = get("https://search.yahoo.com/search?p=$enc")
        val out = ArrayList<Hit>()
        Regex("""<h3[^>]*class="[^"]*title[^"]*"[^>]*>.*?<a[^>]+href="([^"]+)"[^>]*>(.*?)</a>(.*?)(?=<h3[^>]*class="[^"]*title|$)""", RegexOption.DOT_MATCHES_ALL).findAll(html).forEach { m ->
            var u = m.groupValues[1].replace("&amp;", "&")
            Regex("""/RU=([^/]+)/R[KS]=""").find(u)?.let { u = runCatching { URLDecoder.decode(it.groupValues[1], "UTF-8") }.getOrDefault(u) }
            if (!u.startsWith("http") || u.contains("yahoo.com")) return@forEach
            val snip = Regex("""<div class="[^"]*compText[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(m.groupValues[3])?.groupValues?.get(1).orEmpty()
            out += Hit(clean(m.groupValues[2]), u, clean(snip).take(300), hostOf(u))
        }
        return out.distinctBy { key(it.url) }.take(15)
    }

    private fun hostOf(u: String) = runCatching { android.net.Uri.parse(u).host.orEmpty().removePrefix("www.") }.getOrDefault("")
    private fun key(u: String) = u.substringAfter("://").removePrefix("www.").trimEnd('/').substringBefore('#').lowercase()

    /** Rank 1 of every source, then rank 2 of every source ...; one page found by several sources is kept once with each source's mark. */
    private fun weave(lists: List<Pair<String, List<Hit>>>): List<Hit> {
        val out = LinkedHashMap<String, Hit>()
        val n = lists.maxOfOrNull { it.second.size } ?: 0
        // Google leads: two of its results for each one of the others
        for (i in 0 until n) for ((name, l) in lists) for (h in (if (name == "Google") listOfNotNull(l.getOrNull(2 * i), l.getOrNull(2 * i + 1)) else listOfNotNull(l.getOrNull(i)))) {
            val k = key(h.url)
            val have = out[k]
            if (have != null) { have.src += name; if (have.snippet.isBlank() && h.snippet.isNotBlank()) out[k] = Hit(have.title, have.url, h.snippet, have.host, have.src) }
            else out[k] = Hit(h.title, untrack(h.url), h.snippet, h.host, linkedSetOf(name))
        }
        return out.values.take(60)
    }

    // Google's plain page (the one it serves to simple browsers): each result is a /url?q= link with its title and a text under it
    // Google gets the words and nothing else: no cookie (the client keeps none), no account, no personal results (pws=0),
    // a common old browser name shared by many phones, and the links are read out of its /url?q= wrappers so a tap never passes through Google
    private fun googleHits(enc: String, tr: Boolean, n: Int = 0): List<Hit> {
        val html = runCatching {
            val req = okhttp3.Request.Builder().url("https://www.google.com/search?q=$enc&hl=" + (if (tr) "tr" else "en") + "&gbv=1&num=20&pws=0&safe=off" + (if (n > 0) "&start=${n * 20}" else ""))
                .header("User-Agent", "Mozilla/5.0 (Linux; U; Android 4.0.3; en-us) AppleWebKit/534.30 (KHTML, like Gecko) Version/4.0 Mobile Safari/534.30")
                .header("Accept-Language", if (tr) "tr-TR,tr;q=0.9" else "en-US,en;q=0.9").header("DNT", "1").build()
            googleHttp.newCall(req).execute().use { it.body?.string().orEmpty() }
        }.getOrDefault("")
        val out = ArrayList<Hit>()
        val a = Regex("""<a href="/url\?q=([^&"]+)[^"]*"[^>]*>(.*?)</a>(.*?)(?=<a href="/url\?q=|$)""", RegexOption.DOT_MATCHES_ALL)
        a.findAll(html).forEach { m ->
            val u = runCatching { URLDecoder.decode(m.groupValues[1], "UTF-8") }.getOrDefault("")
            if (!u.startsWith("http") || u.contains("google.com/") || u.contains("accounts.google")) return@forEach
            val inner = m.groupValues[2]
            val title = Regex("""<h3[^>]*>(.*?)</h3>""", RegexOption.DOT_MATCHES_ALL).find(inner)?.groupValues?.get(1)
                ?: Regex("""<div class="[^"]*vvjwJb[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(inner)?.groupValues?.get(1) ?: return@forEach
            val snip = Regex("""<div class="[^"]*s3v9rd[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(m.groupValues[3])?.groupValues?.get(1).orEmpty()
            out += Hit(clean(title), u, clean(snip).take(300), hostOf(u))
        }
        return out.distinctBy { key(it.url) }.take(20)
    }

    // Brave Search: each web result is a snippet block with its link, title and description
    private fun braveHits(enc: String, n: Int = 0): List<Hit> {
        val html = get("https://search.brave.com/search?q=$enc&source=web" + (if (n > 0) "&offset=$n" else ""))
        val out = ArrayList<Hit>()
        Regex("""<div class="snippet[^"]*"[^>]*data-type="web"[^>]*>(.*?)(?=<div class="snippet[^"]*"[^>]*data-type=|$)""", RegexOption.DOT_MATCHES_ALL).findAll(html).forEach { m ->
            val b = m.groupValues[1]
            val u = Regex("""<a[^>]+href="(https?://[^"]+)"""").find(b)?.groupValues?.get(1) ?: return@forEach
            if (u.contains("brave.com")) return@forEach
            val title = Regex("""class="[^"]*title[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(b)?.groupValues?.get(1) ?: return@forEach
            val snip = Regex("""class="[^"]*snippet-description[^"]*"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL).find(b)?.groupValues?.get(1).orEmpty()
            out += Hit(clean(title), u, clean(snip).take(300), hostOf(u))
        }
        return out.take(15)
    }

    // Mojeek: a list of results, each with a title link and a text paragraph
    private fun mojeekHits(enc: String, n: Int = 0): List<Hit> {
        val html = get("https://www.mojeek.com/search?q=$enc" + (if (n > 0) "&s=${n * 10 + 1}" else ""))
        val out = ArrayList<Hit>()
        Regex("""<a class="title" href="(https?://[^"]+)"[^>]*>(.*?)</a>.*?<p class="s">(.*?)</p>""", RegexOption.DOT_MATCHES_ALL).findAll(html).forEach { m ->
            out += Hit(clean(m.groupValues[2]), m.groupValues[1], clean(m.groupValues[3]).take(300), hostOf(m.groupValues[1]))
        }
        return out.take(15)
    }

    // DuckDuckGo's plain HTML page: title, link and the text under each result
    private fun webHits(enc: String, tr: Boolean, n: Int = 0): List<Hit> {
        val html = get("https://html.duckduckgo.com/html/?q=$enc&kl=" + (if (tr) "tr-tr" else "us-en") + (if (n > 0) "&s=${n * 30 - 5}&dc=${n * 30 - 4}" else ""))
        val out = ArrayList<Hit>()
        val block = Regex("""<a[^>]+class="result__a"[^>]+href="([^"]+)"[^>]*>(.*?)</a>.*?(?:<a[^>]+class="result__snippet"[^>]*>(.*?)</a>|</div>)""", RegexOption.DOT_MATCHES_ALL)
        block.findAll(html).forEach { m ->
            var u = m.groupValues[1]
            Regex("uddg=([^&]+)").find(u)?.let { u = URLDecoder.decode(it.groupValues[1], "UTF-8") }
            if (u.startsWith("//")) u = "https:$u"
            if (u.contains("duckduckgo.com/y.js")) return@forEach
            val host = runCatching { android.net.Uri.parse(u).host.orEmpty().removePrefix("www.") }.getOrDefault("")
            out += Hit(clean(m.groupValues[2]), u, clean(m.groupValues[3]), host)
        }
        return out.distinctBy { it.url }.take(25)
    }

    // DuckDuckGo images: a token from the search page, then the picture list as JSON
    private fun pictures(enc: String, tr: Boolean): List<Pic> {
        val page = get("https://duckduckgo.com/?q=$enc&iax=images&ia=images")
        val vqd = Regex("""vqd=["']?([\d-]+)""").find(page)?.groupValues?.get(1) ?: return emptyList()
        val js = get("https://duckduckgo.com/i.js?l=" + (if (tr) "tr-tr" else "us-en") + "&o=json&q=$enc&vqd=$vqd&f=,,,&p=1", "https://duckduckgo.com/")
        return runCatching {
            val a = JSONObject(js).getJSONArray("results")
            (0 until minOf(a.length(), 30)).map { i -> a.getJSONObject(i).let { Pic(it.optString("thumbnail"), it.optString("image"), it.optString("url"), clean(it.optString("title")), it.optString("source").ifEmpty { hostOf(it.optString("url")) }) } }.filter { it.thumb.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    // the short answer of an encyclopaedia, when there is one
    private fun instant(enc: String): Pair<String, String> = runCatching {
        val o = JSONObject(get("https://api.duckduckgo.com/?q=$enc&format=json&no_html=1&skip_disambig=1"))
        o.optString("AbstractText") to o.optString("AbstractSource")
    }.getOrDefault("" to "")
}

@Composable
internal fun CtsOwnResults(query: String, makeWeb: (android.content.Context) -> WebView, onOpen: (String) -> Unit) {
    // the search on top can be changed: what is typed there is searched in place of the picked words
    var cur by remember(query) { mutableStateOf(query) }
    // picked text (more than a few words) is not written into the box: the AI answers it by itself, and what is typed there ("summarise", "translate")
    // is asked about that text; a word or two stays in the box as the search
    val picked = remember(query) { query.trim().split(Regex("\\s+")).size > 3 }
    var edit by remember(query) { mutableStateOf(if (picked) "" else query) }
    val ctxH = androidx.compose.ui.platform.LocalContext.current
    remember { CtsOpt.load(ctxH) }
    LaunchedEffect(cur) { if (cur.isNotBlank()) CtsHistory.add(ctxH, cur) }
    // Material 3 on AMOLED: black page, tonal surface cards, Google-blue links
    val ink = Color(0xFFE8EAED); val sub = Color(0xFF9AA0A6); val card = Color(0xFF16181B); val line = Color(0xFF2A2D31); val link = Color.White
    // which source's results are listed: all of them woven by default (Google leading), or one picked
    var source by remember(cur) { mutableStateOf("All") }
    // the pages after the first, added under the list one at a time
    var pageNo by remember(cur) { mutableStateOf(0) }
    var pageBusy by remember(cur) { mutableStateOf(false) }
    var pageEnd by remember(cur) { mutableStateOf(false) }
    val pageScope = androidx.compose.runtime.rememberCoroutineScope()
    // what the AI box answers: the search itself, or the question asked about it on the line above
    // a word or two alone: the AI is asked what it is (the search below stays the plain words)
    var aiQ by remember(cur) { mutableStateOf(CtsOwnData.explainAsk(cur) + CtsOpt.aiNote(ctxH, CtsOwnData.isTurkish(cur))) }
    var page by remember(cur) { mutableStateOf<CtsOwnData.Page?>(null) }
    var picsOpen by remember(cur) { mutableStateOf(true) }
    // Lens-like tabs: everything, only the pictures (visual matches), only the web
    var tab by remember(cur) { mutableStateOf(0) }
    var aiTall by remember(cur) { mutableStateOf(false) }
    // the AI box is shut until its name is tapped: only then is the answer asked for (one search line on the page, the AI's own line inside the box)
    val aiOpen = tab == 0
    var aiView by remember { mutableStateOf<WebView?>(null) }
    val ctxNow = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { CtsSpeak.stop() } }
    // a source that answered with nothing (blocked for a moment, a slow line) is asked once more before the page gives up
    var retryN by remember(cur) { mutableStateOf(0) }
    LaunchedEffect(cur, retryN) {
        val grow: (CtsOwnData.Page) -> Unit = { if (pageNo == 0) page = it }
        var p = CtsOwnData.load(cur, grow)
        // nothing read: asked again (the sources often answer the second time), then Bing and Yahoo are added
        if (p.hits.isEmpty() && p.pics.isEmpty()) { kotlinx.coroutines.delay(300); p = CtsOwnData.load(cur, grow) }
        if (p.hits.isEmpty()) p = CtsOwnData.more(cur, p)
        if (pageNo == 0) page = p
    }
    val tr = remember(aiQ) { CtsOwnData.isTurkish(aiQ) }
    val aiUrl = "https://www.google.com/search?udm=50&hl=" + (if (tr) "tr" else "en") + "&q=" + URLEncoder.encode(aiQ, "UTF-8")

    // no connection: the offline page (the words, what can be done with them here), back to the results as soon as the phone is online
    val online = rememberCtsOnline()
    LaunchedEffect(online) { if (online && page == null) page = CtsOwnData.load(cur) }
    if (!online) { CtsOfflinePage(cur) { cur = it; edit = it }; return }
    // the AI answer's page lives outside the list: it was inside a list row, so scrolling the row away destroyed it and scrolling back loaded Google's
    // whole page again (the stutter); here it loads once per question, fetches no pictures, and only its text is read
    var aiRetry by remember(aiUrl) { mutableStateOf(0) }
    val ans0 = rememberCtsAnswer(aiView, aiUrl + "#" + aiRetry + "#" + CtsOpt.aiSource, aiQ)
    // ChatGPT, DeepSeek or Gemini chosen: the question goes to its site unseen and its reply is shown here
    val webAns = rememberWebAiAnswer(CtsOpt.aiSource, aiQ, aiRetry)
    // Pulse AI chosen: the model on the phone answers (the results' first pages are what the web found)
    val pulseHits = page?.hits.orEmpty().take(8)
    val pulseAns = rememberPulseAiAnswer(CtsOpt.pulseAi() && page != null, aiQ, null,
        pulseHits.joinToString("\n") { "- " + it.title + " (" + it.url + "): " + it.snippet.take(200) }, pulseHits.take(6).map { it.url to it.title }, aiRetry)
    val ans = when { CtsWebAi.isWeb(CtsOpt.aiSource) -> webAns; CtsOpt.pulseAi() -> pulseAns; else -> ans0 }
    Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
        AndroidView(factory = { c -> makeWeb(c).apply { settings.blockNetworkImage = true; tag = aiUrl; if (CtsOpt.googleAi()) loadUrl(aiUrl); aiView = this } }, update = { w -> if (w.tag != aiUrl && CtsOpt.googleAi()) { w.tag = aiUrl; w.loadUrl(aiUrl) } },
            onRelease = { w -> runCatching { w.stopLoading(); w.destroy() } },
            modifier = Modifier.fillMaxWidth().requiredHeight(760.dp).graphicsLayer { alpha = 0f })
    }
    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        // the search itself, on top of everything (the tabs sit under it)
        item(key = "q") {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp).clip(RoundedCornerShape(26.dp)).background(card).border(1.dp, line, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CIc("search", sub, 18.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (edit.isEmpty()) Text(if (picked && cur == query) tr("Ask about it", "Bunu sor") else tr("Search", "Ara"), color = sub, fontSize = 15.sp, maxLines = 1)
                    BasicTextField(edit, { edit = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(link),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (edit.isNotBlank()) {
                                if (picked && cur == query) { aiQ = edit.trim() + ":\n\n\"" + query.trim() + "\"" + CtsQuiz.formatNote(edit) + CtsOpt.aiNote(ctxH, CtsOwnData.isTurkish(edit + " " + query)); tab = 0; aiTall = true }
                                else cur = edit.trim()
                            }
                            defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }),
                        modifier = Modifier.fillMaxWidth())
                }
                if (edit.isNotEmpty()) Box(Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).clickable { edit = "" }, contentAlignment = Alignment.Center) { CIc("close", sub, 16.dp) }
            }
        }
        item(key = "tabs") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tr("All", "Tümü"), tr("Visual matches", "Görsel eşleşmeler"), tr("Web", "Web")).forEachIndexed { i, t ->
                    Text(t, color = if (tab == i) Color.Black else ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (tab == i) link else card).border(1.dp, if (tab == i) link else line, RoundedCornerShape(16.dp)).clickable { tab = i }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
        // "Search with": the same words in another place, each a big plain line icon (off by default)
        if (CtsOpt.searchWith) item(key = "with") {
            androidx.compose.foundation.lazy.LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                items(CTS_PLACES, key = { "with_" + it.id }) { pl ->
                    Box(Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)).background(card).clickable { ctsOpenPlace(ctxH, pl.id, cur, onOpen) }, contentAlignment = Alignment.Center) {
                        CtsLineIcon(pl.id, ink, 30.dp)
                    }
                }
            }
        }
        // the AI answer, on top of "All" (folded to a few lines until tapped)
        if (tab == 0) item(key = "ai") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).border(1.dp, line, RoundedCornerShape(18.dp)).animateContentSize()) {
                Row(Modifier.fillMaxWidth().clickable { aiTall = !aiTall }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CtsSparkle(Modifier.size(20.dp), true)
                    Spacer(Modifier.width(8.dp))
                    // the name opens the sources: the results below come from the one picked (Google by default, or all of them woven)
                    var srcMenu by remember { mutableStateOf(false) }
                    Box(Modifier.weight(1f)) {
                        // which AI answers: Google AI Mode, Pulse AI, and the others switched on in the settings
                        Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { srcMenu = true }.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(CtsWebAi.label(CtsOpt.aiSource, ans.via), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(4.dp)); CIc("down", sub, 14.dp)
                        }
                        androidx.compose.material3.DropdownMenu(srcMenu, { srcMenu = false }, containerColor = Color(0xFF111111),
                            border = androidx.compose.foundation.BorderStroke(1.dp, line), tonalElevation = 0.dp) {
                            listOf("google" to CtsWebAi.title("google"), "pulse" to CtsWebAi.title("pulse")).forEach { (id, name) ->
                                androidx.compose.material3.DropdownMenuItem(
                                    leadingIcon = { CtsSparkle(Modifier.size(18.dp), true) },
                                    trailingIcon = { if (CtsOpt.aiSource == id) CIc("check", ink, 18.dp) },
                                    text = { Text(name, color = ink) },
                                    onClick = {
                                        CtsOpt.aiSource = id; CtsOpt.save(ctxH); srcMenu = false; if (id == "pulse") aiRetry++
                                        if (id == "google") { CtsOpt.googleBlockedUntil = 0L; aiView?.let { w -> w.tag = aiUrl; w.loadUrl(aiUrl) } }
                                    },
                                )
                            }
                            // the same question (and picture) to another AI, in its app or on its page
                            androidx.compose.material3.HorizontalDivider(color = line)
                            CtsOpt.extraAis().forEach { t ->
                                androidx.compose.material3.DropdownMenuItem(
                                    trailingIcon = { if (CtsOpt.aiSource == t.id) CIc("check", ink, 18.dp) },
                                    text = { Text(t.name, color = ink) },
                                    onClick = { CtsOpt.aiSource = t.id; CtsOpt.save(ctxH); srcMenu = false; aiRetry++ },
                                )
                            }
                        }
                    }
                    if (aiOpen) {
                    // read the answer aloud
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable {
                        if (!CtsSpeak.speaking && !CtsOpt.googleAi()) { CtsSpeak.say(ctxH, ans.text, tr); return@clickable }
                        val w = aiView ?: return@clickable
                        if (CtsSpeak.speaking) CtsSpeak.stop() else w.evaluateJavascript("(function(){var m=document.querySelector('[data-container-id],[jsname],main,#rcnt')||document.body;return m.innerText.slice(0,4000);})()") { raw ->
                            val t = runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault("")
                            CtsSpeak.say(w.context, t, tr)
                        }
                    }, contentAlignment = Alignment.Center) { CIc(if (CtsSpeak.speaking) "stop" else "volume", sub, 18.dp) }
                    Spacer(Modifier.width(10.dp))
                    // the same search in the browser
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { ctsOpenInBrowser(ctxNow, aiUrl) }, contentAlignment = Alignment.Center) { CIc("globe", sub, 18.dp) }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { aiTall = !aiTall }, contentAlignment = Alignment.Center) { CIc(if (aiTall) "up" else "down", sub, 16.dp) }
                    }
                }
                if (aiOpen) {
                // the answer page works unseen outside the list (see above the list); only its answer text is shown, in Pulse's own letters
                val found = page?.let { pg -> (listOf(pg.abstract) + pg.hits.take(6).map { it.title + ": " + it.snippet }).filter { it.isNotBlank() }.joinToString("\n") }.orEmpty()
                // an answer that is a test (numbered questions, lettered choices, the answers): played as a quiz, right and wrong shown
                val quiz = remember(ans.text, ans.done) { if (ans.done || ans.text.length > 200) CtsQuiz.parse(ans.text) else emptyList() }
                if (quiz.isNotEmpty()) CtsQuizView(quiz, ink, sub, line, link)
                else CtsAiBody(ans, aiQ, found, aiTall) { aiRetry++; aiView?.loadUrl(aiUrl) }
                if (ans.text.isNotEmpty()) CtsFollowUps(aiQ, ans.text, tr, makeWeb)
                }
            }
        }
        val p = page
        if (p == null) item(key = "wait") { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = link, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) } }
        else {
            if (p.abstract.isNotBlank() && tab == 0) item(key = "abs") {
                Column(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(16.dp)).background(card).padding(14.dp)) {
                    Text(p.abstract, color = ink, fontSize = 14.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    if (p.abstractSrc.isNotBlank()) Text(p.abstractSrc, color = sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            val shownHits = if (source == "All") p.hits else p.by[source].orEmpty().ifEmpty { p.hits }
            if (tab == 0 || tab == 2) items(shownHits, key = { "h_" + it.url }) { h ->
                // each result a tonal card (Material 3), the link opens inside CTS
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(card).clickable { onOpen(h.url) }.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/${h.host}.ico", null, Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(h.host, color = sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(h.title, color = link, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    if (h.snippet.isNotBlank()) Text(h.snippet, color = sub, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                }
            }
            // the next page of the same search, added under these (Google leading again)
            if ((tab == 0 || tab == 2) && shownHits.isNotEmpty() && !pageEnd) item(key = "next_$pageNo") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clip(RoundedCornerShape(20.dp)).background(card).clickable(enabled = !pageBusy) {
                    val base = page ?: return@clickable
                    pageBusy = true
                    pageScope.launch {
                        val nx = runCatching { CtsOwnData.next(cur, pageNo + 1, base) }.getOrNull()
                        if (nx == null) pageEnd = true else { page = nx; pageNo++ }
                        pageBusy = false
                    }
                }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (pageBusy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), color = ink, strokeWidth = 2.dp)
                    else { Text(tr("Continue", "Devam et") + " · " + (pageNo + 2), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.width(6.dp)); CIc("next", ink, 18.dp) }
                }
            }
            // the pictures come after the text results (AI, then the web, then pictures)
            // the pictures: a row and a half, all of them once opened
            // the pictures as Google Lens shows its visual matches: two columns of rounded cards, the picture over its site and title;
            // in "All" a row and a half, the rest on a tap; their own tab shows them all
            if (p.pics.isNotEmpty() && (tab == 0 || tab == 1)) item(key = "pics") {
                val all = tab == 1 || picsOpen
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).animateContentSize()) {
                    if (tab == 0) Row(Modifier.fillMaxWidth().clickable { picsOpen = !picsOpen }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CIc("image", sub, 18.dp); Spacer(Modifier.width(8.dp))
                        Text(tr("Visual matches", "Görsel eşleşmeler"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        CIc(if (picsOpen) "up" else "down", sub, 16.dp)
                    }
                    val rows = p.pics.chunked(2).let { if (all) it else it.take(2) }
                    Box(Modifier.fillMaxWidth().then(if (all) Modifier else Modifier.height(300.dp)).clip(RoundedCornerShape(0.dp))) {
                        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { pic ->
                                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(card).clickable { onOpen(pic.page.ifEmpty { pic.full }) }) {
                                            coil.compose.AsyncImage(coil.request.ImageRequest.Builder(ctxH).data(pic.thumb).size(360).crossfade(false).build(), null, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Crop)
                                            Row(Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/${pic.source.removePrefix("www.")}.ico", null, Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)))
                                                Spacer(Modifier.width(6.dp))
                                                Text(pic.source, color = sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            // the picture's own title; the page is fetched for one only when the source gave none
                                            val pt = if (pic.title.isBlank() && pic.page.startsWith("http")) rememberPageTitle(pic.page, pic.title) else pic.title
                                            Text(pt.ifBlank { pic.source }, color = ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp))
                                        }
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            // nothing came back from any source (each was asked twice, Bing and Yahoo too): a short note and a try-again
            if (p.hits.isEmpty() && p.pics.isEmpty()) item(key = "none") {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text(tr("No results", "Sonuç yok"), color = sub, fontSize = 14.sp)
                    Text(tr("Try again", "Yeniden dene"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, line, RoundedCornerShape(16.dp)).clickable { page = null; retryN++ }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
    }
    }
}


private fun srcColor(s: String) = when (s) { "Google" -> Color(0xFF8AB4F8); "DuckDuckGo" -> Color(0xFFFF8A65); "Brave" -> Color(0xFFFFB74D); else -> Color(0xFF81C784) }

/** Reads the AI answer aloud in the language of the question. */
internal object CtsSpeak {
    var speaking by mutableStateOf(false)
    private var tts: android.speech.tts.TextToSpeech? = null
    fun say(c: android.content.Context, text: String, turkish: Boolean) {
        if (text.isBlank()) return
        stop()
        val app = c.applicationContext
        tts = com.umutk.pulse.Voice.make(app) { ok ->
            val t = tts ?: return@make
            if (ok != android.speech.tts.TextToSpeech.SUCCESS) return@make
            com.umutk.pulse.Voice.prepare(app, t, if (turkish) java.util.Locale("tr", "TR") else java.util.Locale.US)
            t.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(id: String?) { speaking = true }
                override fun onDone(id: String?) { speaking = false }
                @Deprecated("old") override fun onError(id: String?) { speaking = false }
            })
            text.chunked(3500).forEachIndexed { i, part -> t.speak(part, if (i == 0) android.speech.tts.TextToSpeech.QUEUE_FLUSH else android.speech.tts.TextToSpeech.QUEUE_ADD, null, "cts$i") }
            speaking = true
        }
    }
    fun stop() { runCatching { tts?.stop(); tts?.shutdown() }; tts = null; speaking = false }
}


/** A plain black web view for the boxes of the own results page when it is shown outside the search sheet (the search line of the Lens home). */
internal fun ctsPlainWeb(c: android.content.Context): WebView = WebView(c).apply {
    setBackgroundColor(android.graphics.Color.BLACK)
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    runCatching { ctsDarkStart(this); applyCtsDark(this, true, reload = false) }
    webViewClient = android.webkit.WebViewClient()
}


/** The AI answer read out of its page: the text so far, and whether no text could be read (then the page is shown as it is). */
internal class CtsAnswer(val text: String, val failed: Boolean, val sources: List<Pair<String, String>> = emptyList(), val done: Boolean = false, val via: String = "")

private val ctsUiWords = setOf("AI Mode", "All", "Images", "Videos", "News", "Shopping", "More", "Sign in", "Tools", "Share", "Short videos", "Forums", "Web", "Maps", "Books",
    "Yapay Zeka Modu", "Yapay zeka modu", "Tümü", "Görseller", "Videolar", "Haberler", "Alışveriş", "Diğer", "Oturum aç", "Araçlar", "Paylaş", "Kısa videolar", "Forumlar", "Haritalar",
    // the text-selection menu Google's answer page draws over a held word, and its reading marks
    "Copy", "Select all", "Search", "Listen", "Kopyala", "Tümünü seç", "Ara", "Dinle", "Show more", "Show all", "Daha fazla göster", "Tümünü göster",
    "AI Mode conversation", "AI Modu Sohbeti", "AI Mode chat", "Yapay Zeka Modu Sohbeti", "Thank you", "Teşekkürler", "Good response", "Bad response", "Iyi yanıt", "Kötü yanıt")

private val CTS_BLOCK = Regex("(unusual traffic|olağan ?dışı trafik|not a robot|robot olmad[ıi][ğg]|automated queries|otomatik sorgu)", RegexOption.IGNORE_CASE)

private val CTS_FAIL = Regex("(olu[şs]turulamad|olu[şs]turam[ıi]yor|kullan[ıi]lam[ıi]yor|bir [şs]eyler ters|bir hata olu[şs]tu|couldn.t (generate|create)|can.t (generate|create)|unable to (generate|create)|not available (right now|for this)|something went wrong|an error occurred|try again later|tekrar deneyin|no response (is )?available|try asking something else|yan[ıi]t (yok|mevcut de[ğg]il)|ba[şs]ka bir [şs]ey sormay[ıi])", RegexOption.IGNORE_CASE)

/** Reads the answer from [w] (loaded with [url]) every moment until it stops growing; gives up (failed) after about 20 seconds with nothing. */
@Composable
internal fun rememberCtsAnswer(w: WebView?, url: String, q: String): CtsAnswer {
    var text by remember(url) { mutableStateOf("") }
    var failed by remember(url) { mutableStateOf(false) }
    var sources by remember(url) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var done by remember(url) { mutableStateOf(false) }
    LaunchedEffect(w, url) {
        // another AI is the chosen one: it answers instead (Google's page is not read)
        if (!CtsOpt.googleAi()) { failed = true; done = true; return@LaunchedEffect }
        val wv = w ?: return@LaunchedEffect
        runCatching { wv.onResume(); wv.visibility = android.view.View.VISIBLE }
        // once the answer is read the unseen page sleeps and stops drawing (its scripts and animations stop), so the sheet and the keyboard stay smooth
        fun finish() { done = true; runCatching { wv.stopLoading(); wv.onPause(); wv.visibility = android.view.View.INVISIBLE } }
        val qs = org.json.JSONObject.quote(q.trim())
        val stops = org.json.JSONArray(listOf("Ask anything", "Ask a follow-up", "Bir şey sor", "AI responses may", "Yapay zekâ yanıtları", "Yapay zeka yanıtları", "AI can make mistakes", "Yapay zeka hata", "Here are top web results", "Here are some top web results", "İşte bu konuyu keşfetmek", "İşte en iyi web sonuçları", "Konuyu keşfetmek için",
            "Visual matches", "Görsel eşleşmeler", "Similar images", "Benzer görseller", "Bu görsel şunlara", "This image looks", "Looks similar to", "Şunlara benziyor", "People also ask", "Diğer kullanıcılar şunları da sordu", "Related searches", "İlgili aramalar", "Frequently asked questions", "Sık sorulan sorular", "Related questions", "İlgili sorular", "Follow-up questions", "Devam soruları", "Sıkça sorulan sorular", "FAQ", "SSS", "Suggested questions", "Önerilen sorular", "Daha fazla soru", "More questions"))
        val ui = org.json.JSONArray(ctsUiWords.toList())
        val js = "(function(){if(window.__ctsOld)return '';var q=$qs;var SRC=[];" + CTS_TEXT_JS + "var r=document.querySelector('[data-container-id=\"main-col\"]')||document.querySelector('main')||document.querySelector('#rcnt')||document.body;" +
            "var t=(r?tx(r):'').replace(/[ \\t]*\\n[ \\t]*/g,'\\n').replace(/\\s*\\[\\s*(?:Highlight start|Vurgu ba[şs]lang[ıi]c[ıi])\\s*\\]\\s*/gi,' \u27E6').replace(/\\s*\\[\\s*(?:Highlight end|Vurgu sonu|Vurgu biti[şs][ıi]?)\\s*\\]\\s*/gi,'\u27E7 ');var st=$stops;var i=1e9;st.forEach(function(s){var k=t.indexOf(s);if(k>0&&k<i)i=k});if(i<1e9)t=t.slice(0,i);var ui=$ui;" +
            "var qn=q.replace(/\\s+/g,' ');return t.split('\\n').map(function(l){return l.trim()}).filter(function(l){return l.length>1&&l!==q&&!(l.length>14&&qn.indexOf(l.replace(/\\s+/g,' '))>=0)&&!(l.length>30&&qn.indexOf(l.replace(/\\s+/g,' ').replace(/(\u2026|\\.\\.\\.)$/,'').slice(0,40))>=0)&&!/(Önceki (soru|cevap):|Earlier (question|answer):|Şimdi bunu cevapla:|Now answer this:|tekrar etme|tekrar yazma|do not repeat|^(Resimdeki yazı|Text (read from|in) the picture)|^First work out what this picture shows|^AI Mod(e|u) (Sohbeti|conversation|chat)$|^Yapay Zeka Modu Sohbeti$|^\\(?(Biçim|Format|Cihaz|Device):)/i.test(l)&&ui.indexOf(l)<0&&!/(Explain briefly|Kısaca açıkla|Answer briefly|Kısa ve doğru)/.test(l)}).join('\\n').slice(0,8000)+'\\u0001'+JSON.stringify(SRC.slice(0,20))})()"
        var same = 0; var last = ""; var rawSame = 0; var lastRaw = ""
        var askedAgain = false
        // looked at twice a second (the same patience as before, counted in looks)
        repeat(110) { n ->
            kotlinx.coroutines.delay(if (n == 0) 500 else 420)
            // a page whose process died never answers: the wait ends after 3 s instead of hanging
            val got0 = kotlinx.coroutines.withTimeoutOrNull(3000) { kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                runCatching { wv.evaluateJavascript(js) { raw -> if (cont.isActive) cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault(""))) } }
                    .onFailure { if (cont.isActive) cont.resumeWith(Result.success("")) }
            } }.orEmpty()
            // the question's own words and the page's chrome are dropped; the rest is the answer as it grows
            // the links of the page (the sources' cards) come apart from the text: they are shown as chips, never as lines
            // "unusual traffic" (Google's robot check): this answer stops; the retry asks Google again
            if (CTS_BLOCK.containsMatchIn(got0) || wv.url?.contains("/sorry/") == true) {
                CtsOpt.googleBlockedUntil = System.currentTimeMillis() + 20 * 60_000L
                if (text.isEmpty()) failed = true
                finish(); return@LaunchedEffect
            }
            val parts = got0.split('\u0001')
            runCatching {
                val a = org.json.JSONArray(parts.getOrElse(1) { "[]" })
                val l = (0 until a.length()).mapNotNull { k -> a.optJSONObject(k)?.let { o -> o.optString("h").takeIf { it.startsWith("http") }?.let { it to o.optString("t") } } }.distinctBy { it.first }
                if (l.isNotEmpty()) sources = l
            }
            val (raw, got0c) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { val r = ctsJoinBits(parts[0]); r to ctsCleanAnswer(r) }
            // Google sometimes writes the answer and then swaps it for "couldn't create an answer": the failure lines never replace
            // an answer already read, and a page with only that line keeps waiting (the other source takes over)
            val clean = got0c.split('\n').filterNot { CTS_FAIL.containsMatchIn(it) && it.length < 160 }.joinToString("\n").trim()
            // the question sent, said back by the page, is no answer
            val got = ctsDropEcho(clean, q)
            if (got.length < 40 && CTS_FAIL.containsMatchIn(got0c) && text.isNotEmpty()) { finish(); return@LaunchedEffect }
            // while Google is still thinking (only its short steps on the page, no full sentence yet) the box keeps loading; a short answer
            // that stays the same for a few reads is the answer
            if (raw == lastRaw) rawSame++ else rawSame = 0; lastRaw = raw
            // only the question came back and the page stands still: a search is asked once more by itself, else the next source takes over
            if (text.isEmpty() && got.length < 40 && clean.length - got.length >= 40 && rawSame >= 7) {
                if (!askedAgain && !url.startsWith("img:") && wv.url?.contains("q=") == true) { askedAgain = true; rawSame = 0; lastRaw = ""; wv.reload() }
                else { failed = true; finish(); return@LaunchedEffect }
            }
            val real = got.split('\n').any { it.length >= 60 } || rawSame >= 7
            // an answer already shown is only ever grown: when the page swaps it for something else (web results, a different text for a
            // random photo) the first answer stays and the reading stops
            if (text.length >= 40 && got.length >= 40 && !got.startsWith(text.take(40)) && !text.startsWith(got.take(40))) { finish(); return@LaunchedEffect }
            if (got.length >= 40 && real) { if (text != got) text = got; if (got == last) same++ else same = 0; last = got; if (same >= 9) { finish(); return@LaunchedEffect } }
            if (n >= 62 && text.isEmpty()) { failed = true; finish(); return@LaunchedEffect }
        }
        finish()
    }
    return CtsAnswer(text, failed, sources, done)
}

/**
 * The answer's lines without what is not the answer: the steps Google shows while it thinks (short lines, or ones ending in an ellipsis,
 * before the answer starts) and lines repeated (a source's name said six times).
 */
internal fun ctsCleanAnswer(t: String): String {
    // the page ends with a list of other questions (frequently asked, people also ask, related …): it is not the answer, it is cut at its heading
    val tail = Regex("^[#*\\s]*(frequently asked questions|sık(ça)? sorulan sorular|people also ask|related questions|ilgili sorular|follow-?up questions|devam soruları|suggested questions|önerilen sorular|more questions|daha fazla soru|diğer kullanıcılar şunları da sordu|faq|sss)[?:*\\s]*$", RegexOption.IGNORE_CASE)
    val cut = t.split('\n').let { all -> val i = all.indexOfFirst { tail.matches(it.trim()) }; if (i > 0) all.take(i) else all }
    val lines = cut
    val firstReal = lines.indexOfFirst { it.length >= 60 && !it.trimEnd().endsWith("…") && !it.trimEnd().endsWith("...") }.let { if (it < 0) lines.size else it }
    val seen = HashSet<String>()
    return lines.filterIndexed { i, l ->
        val x = l.trim()
        val thinking = i < firstReal && !x.startsWith("#") && (x.endsWith("…") || x.endsWith("...") || x.length < 40)
        val dup = x.length < 90 && !seen.add(x.lowercase())
        !thinking && !dup
    }.joinToString("\n")
}

/**
 * The page's text as it reads (not innerText): block elements break lines, inline ones do not, a short formula box inside running text stays
 * inline, sub- and superscripts become ₃ and ⁻, and math (MathML, KaTeX, LaTeX in alt text) becomes plain letters (HCO₃⁻, CO₂).
 */
private const val CTS_TEXT_JS = "var SB={'0':'₀','1':'₁','2':'₂','3':'₃','4':'₄','5':'₅','6':'₆','7':'₇','8':'₈','9':'₉','+':'₊','-':'₋','−':'₋','=':'₌','(':'₍',')':'₎','a':'ₐ','e':'ₑ','o':'ₒ','x':'ₓ','i':'ᵢ','n':'ₙ','m':'ₘ','k':'ₖ','p':'ₚ','t':'ₜ'};" +
    "var SP={'0':'⁰','1':'¹','2':'²','3':'³','4':'⁴','5':'⁵','6':'⁶','7':'⁷','8':'⁸','9':'⁹','+':'⁺','-':'⁻','−':'⁻','=':'⁼','(':'⁽',')':'⁾','n':'ⁿ','i':'ⁱ'};" +
    "function mp(t,M){return t.split('').map(function(c){return M[c]||c}).join('')}" +
    "function ltx(s){s=s.replace(/\\\\(text|mathrm|mathbf|operatorname|textbf|mathit)\\{([^}]*)\\}/g,'$2').replace(/\\\\frac\\{([^}]*)\\}\\{([^}]*)\\}/g,'($1)/($2)');" +
    "var R=[['\\\\rightleftharpoons','⇌'],['\\\\leftrightarrow','↔'],['\\\\rightarrow','→'],['\\\\leftarrow','←'],['\\\\uparrow','↑'],['\\\\downarrow','↓'],['\\\\cdot','·'],['\\\\times','×'],['\\\\approx','≈'],['\\\\leq','≤'],['\\\\geq','≥'],['\\\\neq','≠'],['\\\\le','≤'],['\\\\ge','≥'],['\\\\pm','±'],['\\\\to','→'],['\\\\Delta','Δ'],['\\\\alpha','α'],['\\\\beta','β'],['\\\\gamma','γ'],['\\\\mu','µ'],['\\\\pi','π'],['\\\\%','%'],['\\\\,',' '],['\\\\;',' '],['\\\\ ',' ']];" +
    "R.forEach(function(k){s=s.split(k[0]).join(k[1])});" +
    "s=s.replace(/_\\{([^}]*)\\}/g,function(a,b){return mp(b,SB)}).replace(/_(\\S)/g,function(a,b){return mp(b,SB)}).replace(/\\^\\{([^}]*)\\}/g,function(a,b){return mp(b,SP)}).replace(/\\^(\\S)/g,function(a,b){return mp(b,SP)});" +
    "return s.replace(/\\\\[a-zA-Z]+/g,'').replace(/[{}$]/g,'')}" +
    "function inRun(n){var p=n.parentNode;if(!p)return false;var c=p.childNodes;for(var i=0;i<c.length;i++){if(c[i]!==n&&c[i].nodeType==3&&c[i].nodeValue.trim())return true}return false}" +
    "function tx(n){if(n.nodeType==3)return n.nodeValue;if(n.nodeType!=1)return '';var tg=n.tagName.toUpperCase();" +
    "if(/^(SCRIPT|STYLE|NOSCRIPT|SVG|TEMPLATE|BUTTON|ANNOTATION)$/.test(tg))return '';if(tg=='BR')return '\\n';" +
    "if(tg=='IMG'){var al=n.getAttribute('alt')||'';return al.length<60?ltx(al):''}" +
    "if(tg=='A'&&typeof SRC!=='undefined'){var hr=n.getAttribute('href')||'';try{var U=new URL(hr,location.href);if(/google\\./.test(U.host)&&U.pathname=='/url')U=new URL(U.searchParams.get('q')||U.searchParams.get('url')||'');" +
    "if(/^https?:/.test(U.href)&&!/(^|\\.)google\\./.test(U.host)&&!/gstatic|googleusercontent/.test(U.host)){var tt=(n.innerText||'').trim().split('\\n').filter(function(z){return z.trim().length>2})[0]||U.host;SRC.push({h:U.href,t:tt.slice(0,80)});return ''}}catch(e){}}" +
    "if(tg=='MATH'){var an=n.querySelector('annotation');return ltx(n.getAttribute('alttext')||(an&&an.textContent)||n.textContent)}" +
    "var cl=n.getAttribute('class')||'';if(/(^|\\s)katex(\\s|$)/.test(cl)){var a2=n.querySelector('annotation');if(a2)return ltx(a2.textContent)}" +
    "var cs=getComputedStyle(n);if(cs.display=='none'||cs.visibility=='hidden')return '';" +
    "var s='';for(var c=n.firstChild;c;c=c.nextSibling)s+=tx(c);" +
    "if(tg=='SUB')return mp(s.trim(),SB);if(tg=='SUP')return mp(s.trim(),SP);" +
    "var blk=/^(block|list-item|flex|grid|table|table-row|table-caption)$/.test(cs.display);" +
    "if(blk&&s.replace(/\\s/g,'').length<=10&&inRun(n))blk=false;" +
    "var hl=/^H[1-6]$/.test(tg)?+tg[1]:(n.getAttribute('role')=='heading'?+(n.getAttribute('aria-level')||2):0);if(hl&&s.trim()&&s.trim().length<140)return '\\n'+'###'.slice(0,Math.min(3,hl))+' '+s.trim().replace(/\\s+/g,' ')+'\\n';" +
    "if((tg=='STRONG'||tg=='B')&&s.trim()&&s.trim().length<140&&s.indexOf('\\n')<0)return (s.match(/^\\s*/)[0])+'**'+s.trim()+'**'+(s.match(/\\s*$/)[0]);" +
    "if(tg=='LI')return '\\n• '+s.trim()+'\\n';if(tg=='TD'||tg=='TH')return s.trim()+'  ';" +
    "return blk?'\\n'+s+'\\n':s}"

/** Bits a page split onto their own lines ("Total (", "CO₂", ")") put back into the line they belong to. */
internal fun ctsJoinBits(t: String): String {
    val out = ArrayList<String>()
    for (l in t.split('\n')) {
        val prev = out.lastOrNull()
        val bit = l.length <= 6 && !l.contains(' ') && !l.endsWith(':') && !l.startsWith("•")
        if (prev != null && (prev.endsWith("(") || l.startsWith(")") || l.startsWith(",") || l.startsWith(".") || (bit && prev.length > 0 && !prev.endsWith(":") && !prev.endsWith(".")))) {
            out[out.size - 1] = prev + (if (prev.endsWith("(") || l.startsWith(")") || l.startsWith(",") || l.startsWith(".")) "" else " ") + l
        } else if (prev != null && prev.length <= 6 && !prev.contains(' ') && !prev.endsWith(":") && !prev.endsWith(".") && out.size > 1) {
            out[out.size - 1] = prev + " " + l
        } else out.add(l)
    }
    return out.joinToString("\n")
}

/** The answer in Pulse's own letters on black: a loading bar until the first words come, paragraphs after; long answers fold until opened. */
@Composable
internal fun CtsAnswerText(text: String, tall: Boolean, thumb: androidx.compose.ui.graphics.ImageBitmap? = null) {
    if (text.isEmpty()) {
        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp), color = Color.White, trackColor = Color(0xFF262626))
        return
    }
    var open by remember(text.take(60), tall) { mutableStateOf(tall) }
    val shown = remember(text) { ctsHighlighted(text) }
    // the picture asked about: a small photo at the top left, the first lines of the answer run beside it, the lines under it take the whole width
    if (thumb != null) {
        val style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
        val tm = androidx.compose.ui.text.rememberTextMeasurer()
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
            val d = androidx.compose.ui.platform.LocalDensity.current
            val tw = 76.dp
            val th = (tw * (thumb.height.toFloat() / thumb.width.coerceAtLeast(1))).coerceIn(52.dp, 110.dp)
            val gap = 10.dp
            val sideW = with(d) { (maxWidth - tw - gap).roundToPx() }.coerceAtLeast(1)
            val thPx = with(d) { th.toPx() }
            val cut = remember(shown, sideW, thPx) {
                val r = tm.measure(shown, style, constraints = androidx.compose.ui.unit.Constraints(maxWidth = sideW))
                var last = -1
                for (i in 0 until r.lineCount) if (r.getLineTop(i) < thPx - 4f) last = i
                (if (last < 0) 0 else r.getLineEnd(last)).coerceIn(0, shown.length) to (last + 1)
            }
            val head = shown.subSequence(0, cut.first)
            var restStart = cut.first
            while (restStart < shown.length && shown[restStart].isWhitespace()) restStart++
            val rest = shown.subSequence(restStart, shown.length)
            // a new answer, or the same one cut elsewhere, starts without the old marking: a marking that points past the end of the new text crashed the drawing
            androidx.compose.runtime.key(shown, cut.first, open) { androidx.compose.foundation.text.selection.SelectionContainer {
                Column {
                    Row {
                        androidx.compose.foundation.Image(thumb, null, Modifier.width(tw).height(th).clip(RoundedCornerShape(10.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        Spacer(Modifier.width(gap))
                        Text(head, style = style, modifier = Modifier.weight(1f))
                    }
                    if (rest.isNotEmpty()) Text(rest, style = style, maxLines = if (open) Int.MAX_VALUE else (10 - cut.second).coerceAtLeast(2), overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                }
            } }
        }
        return
    }
    androidx.compose.runtime.key(shown, open) { androidx.compose.foundation.text.selection.SelectionContainer {
        Text(shown, color = Color.White, fontSize = 15.sp, lineHeight = 22.sp, maxLines = if (open) Int.MAX_VALUE else 10, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 14.dp).padding(bottom = 14.dp))
    } }
}

private val ctsBold = Regex("""\*\*(.+?)\*\*""")

// Google's reading marks, in English or in the page's language ("[Vurgu başlangıcı]" / "[Vurgu sonu]" in Turkish)
private val ctsHlStart = Regex("""\s*\[\s*(?:Highlight\s+start|Vurgu\s+ba[şs]lang[ıi]c[ıi]|Vurgu\s+ba[şs]la(?:ng[ıi]c[ıi])?)\s*]\s*""", RegexOption.IGNORE_CASE)
private val ctsHlEnd = Regex("""\s*\[\s*(?:Highlight\s+end|Vurgu\s+sonu|Vurgu\s+biti[şs][ıi]?)\s*]\s*""", RegexOption.IGNORE_CASE)

/**
 * The answer with Google's reading marks turned into a real highlight (the marks themselves are never shown), set out like a chat answer:
 * headings ("# …", "Title:" or a short line before a list) in bold and a little bigger, bullets and numbered steps with a hanging indent,
 * **bold** words bold, and a gap between the parts.
 */
internal fun ctsHighlighted(raw: String): androidx.compose.ui.text.AnnotatedString {
    // **bold** stays bold (its own marks), Google's reading marks become the highlight
    val md = ctsBold.replace(raw) { "\uE000" + it.groupValues[1] + "\uE001" }
    val t = ctsHlEnd.replace(ctsHlStart.replace(md, " \u27E6"), "\u27E7 ").trim()
    val hl = androidx.compose.ui.text.SpanStyle(background = Color(0x40FFFFFF), color = Color.White, fontWeight = FontWeight.SemiBold)
    val head = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
    val lines = t.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    val bulletRe = Regex("""^(?:[*•·\-–]|\d{1,2}[.)])\s+""")
    return androidx.compose.ui.text.buildAnnotatedString {
        var on = false; var bold = false
        val boldSt = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)
        fun inline(s0: String) {
            val sb = StringBuilder()
            fun flush() {
                if (sb.isEmpty()) return
                val x = sb.toString()
                when { on -> withStyle(hl) { append(x) }; bold -> withStyle(boldSt) { append(x) }; else -> append(x) }
                sb.clear()
            }
            for (ch in s0) when (ch) { '\u27E6' -> { flush(); on = true }; '\u27E7' -> { flush(); on = false }; '\uE000' -> { flush(); bold = true }; '\uE001' -> { flush(); bold = false }; else -> sb.append(ch) }
            flush(); bold = false
        }
        lines.forEachIndexed { k, l0 ->
            val next = lines.getOrNull(k + 1).orEmpty()
            val hashes = Regex("^#{1,4}\\s+").find(l0)
            val bullet = bulletRe.find(l0)
            val plain = l0.replace("\u27E6", "").replace("\u27E7", "").replace("\uE000", "").replace("\uE001", "")
            val isHead = hashes != null || (bullet == null && plain.length in 3..64 && !plain.trimEnd().let { it.endsWith(".") || it.endsWith(",") || it.endsWith(";") } &&
                (plain.endsWith(":") || bulletRe.containsMatchIn(next)) && k < lines.size - 1)

            when {
                isHead -> withStyle(androidx.compose.ui.text.ParagraphStyle(lineHeight = when (hashes?.value?.trim()?.length) { 1 -> 28.sp; 2 -> 26.sp; else -> 24.sp })) {
                    // "#" the biggest, "##" a section, "###" or a "Title:" line a little bigger than the text
                    withStyle(head.copy(fontSize = when (hashes?.value?.trim()?.length) { 1 -> 21.sp; 2 -> 19.sp; else -> 17.sp })) { inline((hashes?.let { l0.substring(it.range.last + 1) } ?: l0).removeSuffix(":")) }
                }
                bullet != null -> withStyle(androidx.compose.ui.text.ParagraphStyle(textIndent = androidx.compose.ui.text.style.TextIndent(firstLine = 0.sp, restLine = 18.sp), lineHeight = 22.sp)) {
                    val mark = bullet.value.trim().let { if (it.first().isDigit()) it.trimEnd(')', '.') + "." else "•" }
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) { append(mark.padEnd(3, ' ')) }
                    inline(l0.substring(bullet.range.last + 1))
                }
                else -> withStyle(androidx.compose.ui.text.ParagraphStyle(lineHeight = 22.sp)) { inline(l0) }
            }
            // a little air before a heading and after a list
            if (k < lines.size - 1 && (bulletRe.containsMatchIn(next).not() && bullet != null || isHead.not() && bullet == null)) withStyle(androidx.compose.ui.text.ParagraphStyle(lineHeight = 8.sp)) { append(" ") }
        }
    }
}

/** Web addresses the text recognition misread ("reddit.cCom", "site.c0m", "x,com", "www .y.com") are put right before they are shown, searched or opened. */
internal object CtsLinkFix {
    private val com = Regex("""([A-Za-z0-9-]{2,})\s?[.,]\s?[cC][cC]?\s?[oO0][mMn]{1,2}\b""")
    private val corn = Regex("""([A-Za-z0-9-]{2,})[.,]corn\b""")
    private val org = Regex("""([A-Za-z0-9-]{2,})\s?[.,]\s?[oO0][rR][gGq]\b""")
    private val net = Regex("""([A-Za-z0-9-]{2,})\s?[.,]\s?[nN][eE3][tT]\b""")
    private val www = Regex("""\b[wW]{3,4}\s?[.,]\s?""")
    private val scheme = Regex("""\b(https?)\s?:\s?/\s?/\s?""", RegexOption.IGNORE_CASE)
    fun fix(s: String): String {
        if (s.isBlank()) return s
        var t = scheme.replace(s) { it.groupValues[1].lowercase() + "://" }
        t = www.replace(t, "www.")
        t = corn.replace(t) { it.groupValues[1] + ".com" }
        t = com.replace(t) { it.groupValues[1] + ".com" }
        t = org.replace(t) { it.groupValues[1] + ".org" }
        t = net.replace(t) { it.groupValues[1] + ".net" }
        return t
    }
}

/** What was searched in CTS, newest first (on by default, can be turned off in settings): kept to look back at and search again. */
internal object CtsHistory {
    data class Entry(val text: String, val at: Long)
    private const val MAX = 300
    private fun p(c: android.content.Context) = c.getSharedPreferences("cts_history", android.content.Context.MODE_PRIVATE)
    fun on(c: android.content.Context) = p(c).getBoolean("on", true)
    fun setOn(c: android.content.Context, v: Boolean) { p(c).edit().putBoolean("on", v).apply() }
    fun all(c: android.content.Context): List<Entry> = runCatching {
        val a = org.json.JSONArray(p(c).getString("list", "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Entry(o.optString("t"), o.optLong("at")) } }
    }.getOrDefault(emptyList())
    private fun save(c: android.content.Context, l: List<Entry>) {
        val a = org.json.JSONArray(); l.take(MAX).forEach { a.put(JSONObject().put("t", it.text).put("at", it.at)) }
        p(c).edit().putString("list", a.toString()).apply()
    }
    fun add(c: android.content.Context, text: String) {
        val t = text.trim().take(500); if (t.isEmpty() || !on(c)) return
        save(c, listOf(Entry(t, System.currentTimeMillis())) + all(c).filter { !it.text.equals(t, true) })
    }
    fun remove(c: android.content.Context, text: String) = save(c, all(c).filter { it.text != text })
    fun clear(c: android.content.Context) = save(c, emptyList())
}

/** The history page: the searches, newest first, with when they were made; a tap searches again, the cross forgets one. */
@Composable
internal fun CtsHistoryPage(onPick: (String) -> Unit, onClose: () -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val ink = Color(0xFFE8EAED); val sub = Color(0xFF9AA0A6); val card = Color(0xFF16181B)
    var list by remember { mutableStateOf(CtsHistory.all(c)) }
    var q by remember { mutableStateOf("") }
    androidx.activity.compose.BackHandler { onClose() }
    val fmt = remember { java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.getDefault()) }
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { CIc("back", ink, 22.dp) }
            Text(tr("History", "Geçmiş"), color = ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            if (list.isNotEmpty()) Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { CtsHistory.clear(c); list = emptyList() }, contentAlignment = Alignment.Center) { CIc("delete", sub, 20.dp) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(24.dp)).background(card).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CIc("search", sub, 18.dp); Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Text(tr("Search", "Ara"), color = sub, fontSize = 15.sp)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(ink), modifier = Modifier.fillMaxWidth())
            }
        }
        val shown = list.filter { q.isBlank() || it.text.contains(q.trim(), true) }
        if (shown.isEmpty()) Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CIc("history", sub, 40.dp) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            items(shown, key = { it.text + it.at }) { e ->
                Row(Modifier.animateItem().fillMaxWidth().clickable { onPick(e.text) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CIc("history", sub, 18.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.text, color = ink, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(fmt.format(java.util.Date(e.at)), color = sub, fontSize = 12.sp)
                    }
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable {
                        runCatching { (c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("CTS", e.text)) }
                        android.widget.Toast.makeText(c, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                    }, contentAlignment = Alignment.Center) { CIc("copy", sub, 16.dp) }
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { CtsHistory.remove(c, e.text); list = CtsHistory.all(c) }, contentAlignment = Alignment.Center) { CIc("close", sub, 16.dp) }
                }
            }
        }
    }
}


/** Where a model's answer started repeating itself (the last 40 characters already written twice before), or -1. */
internal fun ctsLoopStart(sb: CharSequence): Int {
    if (sb.length < 160) return -1
    val tail = sb.substring(sb.length - 40)
    if (tail.isBlank()) return -1
    val first = sb.indexOf(tail)
    if (first < 0 || first >= sb.length - 40) return -1
    val second = sb.indexOf(tail, first + 1)
    return if (second in 0 until sb.length - 40) second else -1
}

/** The AI box's body: the read answer, else a quiet "no answer" with a retry (no other AI answers in its place). */
@Composable
internal fun CtsAiBody(ans: CtsAnswer, q: String, found: String, tall: Boolean, thumb: androidx.compose.ui.graphics.ImageBitmap? = null, onRetry: () -> Unit) {
    when {
        !ans.failed -> {
            CtsAnswerText(ans.text, tall, thumb)
            // still writing: a thin bar under the words until the answer stops growing
            if (ans.text.isNotEmpty() && !ans.done) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp).height(2.dp), color = Color.White, trackColor = Color(0xFF262626))
            CtsSources(ans.sources)
        }
        else -> Row(Modifier.fillMaxWidth().clickable { onRetry() }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("No answer", "Cevap yok"), color = Color(0xFF9AA0A6), fontSize = 14.sp, modifier = Modifier.weight(1f))
            CIc("redo", Color(0xFF9AA0A6), 18.dp)
        }
    }
}


/** The answer's sources as chips: the site's icon and its name or title; a tap opens it. */
@Composable
internal fun CtsSources(src: List<Pair<String, String>>) {
    if (src.isEmpty()) return
    val c = androidx.compose.ui.platform.LocalContext.current
    Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        src.forEach { (u, t) ->
            val host = runCatching { android.net.Uri.parse(u).host.orEmpty().removePrefix("www.") }.getOrDefault("")
            Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF16181B)).border(1.dp, Color(0xFF2A2D31), RoundedCornerShape(16.dp)).clickable { ctsOpenInBrowser(c, u) }
                .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/$host.ico", null, Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                Spacer(Modifier.width(6.dp))
                Text(t.ifBlank { host }.take(34), color = Color(0xFFE8EAED), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** True while the phone has a connection; follows it as it comes and goes. */
@Composable
internal fun rememberCtsOnline(): Boolean {
    val c = androidx.compose.ui.platform.LocalContext.current
    var on by remember { mutableStateOf(ctsOnline(c)) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val cm = c.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        val cb = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(n: android.net.Network) { main.post { on = true } }
            override fun onLost(n: android.net.Network) { main.post { on = ctsOnline(c) } }
        }
        runCatching { cm.registerDefaultNetworkCallback(cb) }
        onDispose { runCatching { cm.unregisterNetworkCallback(cb) } }
    }
    return on
}

/** The page with no connection: a pull bar, the search line (kept for when the phone is online), and the words themselves to copy, keep or share. */
@Composable
internal fun CtsOfflinePage(q: String, onSearch: (String) -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val ink = Color(0xFFE8EAED); val sub = Color(0xFF9AA0A6); val card = Color(0xFF16181B); val line = Color(0xFF2A2D31); val link = Color.White
    var edit by remember(q) { mutableStateOf(q) }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 12.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(sub.copy(alpha = .5f)))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(card).border(1.dp, line, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CIc("search", sub, 18.dp)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (edit.isEmpty()) Text(tr("Search", "Ara"), color = sub, fontSize = 15.sp)
                BasicTextField(edit, { edit = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(link),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { if (edit.isNotBlank()) onSearch(edit.trim()); defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }),
                    modifier = Modifier.fillMaxWidth())
            }
            CIc("offline", sub, 18.dp)
        }
        Row(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            CIc("offline", sub, 20.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Offline", "Çevrimdışı"), color = sub, fontSize = 14.sp)
        }
        if (q.isNotBlank()) {
            androidx.compose.runtime.key(q) { androidx.compose.foundation.text.selection.SelectionContainer {
                Text(q, color = ink, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).padding(16.dp))
            } }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("copy" to { (c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("cts", q)) },
                    "save" to { ctsSave(c, q) },
                    "share" to { runCatching { c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, q), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                ).forEach { (k, act) ->
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(card).border(1.dp, line, RoundedCornerShape(24.dp)).clickable { act() }, contentAlignment = Alignment.Center) { CIc(k, ink, 22.dp) }
                }
            }
        }
    }
}


/** One follow-up of the AI chat: the question asked and the address its answer page loads. */
internal class CtsTurn(val ask: String, val url: String)

/** The AI chat under the first answer: its follow-ups, their answers as they come, and whether it is open full screen. */
internal class CtsChat {
    val turns = androidx.compose.runtime.mutableStateListOf<CtsTurn>()
    val answers = androidx.compose.runtime.mutableStateMapOf<Int, String>()
    var full by mutableStateOf(false)
}

/** The question for Google's AI with what came before, so the chat goes on from it (the earlier answers shortened). */
private fun ctsChatPrompt(q: String, first: String, chat: CtsChat, ask: String, turkish: Boolean): String {
    // the new question leads (a search engine's AI answers what it reads first; a long instruction ahead of it was answered instead, which read as nonsense),
    // then a short context: the first question, the last answer, the last turns' questions
    val sb = StringBuilder(ask.trim())
    sb.append(if (turkish) "\n\n(Bağlam — önceki soru: " else "\n\n(Context — earlier question: ").append(q.take(240))
    val lastAns = chat.answers.entries.maxByOrNull { it.key }?.value?.takeIf { it.isNotBlank() } ?: first
    if (lastAns.isNotBlank()) sb.append(if (turkish) "; önceki cevap: " else "; earlier answer: ").append(lastAns.replace('\n', ' ').take(420))
    chat.turns.takeLast(3).forEach { t -> if (t.ask != ask) sb.append(if (turkish) "; sorulan: " else "; asked: ").append(t.ask.take(120)) }
    sb.append(")")
    return sb.toString().take(1500)
}

/**
 * The follow-up line under an AI answer: a question typed there goes to Google's AI with the chat so far, and its answer comes under it
 * in Pulse's own letters; the chat opens full screen too. The answer pages load unseen, as the first one does.
 */
@Composable
internal fun CtsFollowUps(q: String, first: String, turkish: Boolean, makeWeb: (android.content.Context) -> WebView) {
    val chat = remember(q) { CtsChat() }
    // the unseen answer pages of the follow-ups, one each; their text is kept in the chat (the full-screen view shows it too)
    chat.turns.forEachIndexed { i, t ->
        androidx.compose.runtime.key(t.url) {
            var view by remember { mutableStateOf<WebView?>(null) }
            Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
                AndroidView(factory = { c -> makeWeb(c).apply { settings.blockNetworkImage = true; loadUrl(t.url); view = this } }, onRelease = { w -> runCatching { w.stopLoading(); w.destroy() } }, modifier = Modifier.fillMaxWidth().requiredHeight(760.dp).graphicsLayer { alpha = 0f })
            }
            // the whole of what was sent, so that none of it comes back as the answer
            val a = rememberCtsAnswer(view, t.url, remember(t.url) { runCatching { java.net.URLDecoder.decode(t.url.substringAfter("&q="), "UTF-8") }.getOrDefault(t.ask) })
            LaunchedEffect(a.text, a.failed) { chat.answers[i] = if (a.failed && a.text.isEmpty()) tr("No answer", "Cevap yok") else a.text }
        }
    }
    CtsChatTurns(chat)
    CtsAskLine(chat, q, first, turkish)
    if (chat.full) androidx.compose.ui.window.Dialog(onDismissRequest = { chat.full = false },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).padding(top = 28.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CtsSparkle(Modifier.padding(start = 8.dp).size(20.dp), true)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(22.dp)).clickable { chat.full = false }, contentAlignment = Alignment.Center) { CIc("fullscreenExit", Color(0xFF9AA0A6), 22.dp) }
            }
            val scroll = androidx.compose.foundation.rememberScrollState()
            LaunchedEffect(chat.turns.size) { scroll.animateScrollTo(scroll.maxValue) }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)) {
                CtsAskBubble(q)
                CtsAnswerText(first, true)
                CtsChatTurns(chat)
            }
            CtsAskLine(chat, q, first, turkish, inFull = true)
        }
    }
}

@Composable
private fun CtsAskBubble(text: String) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.CenterEnd) {
        Text(text, color = Color.White, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF1F1F1F)).padding(horizontal = 14.dp, vertical = 9.dp))
    }
}

/** The follow-ups asked so far, each with its answer (a loading bar until it comes). */
@Composable
private fun CtsChatTurns(chat: CtsChat) {
    chat.turns.forEachIndexed { i, t ->
        CtsAskBubble(t.ask)
        CtsAnswerText(chat.answers[i].orEmpty(), true)
    }
}

/** The line a follow-up question is typed in, with send and full screen. */
@Composable
private fun CtsAskLine(chat: CtsChat, q: String, first: String, turkish: Boolean, inFull: Boolean = false) {
    var ask by remember { mutableStateOf("") }
    val sub = Color(0xFF9AA0A6)
    fun send() {
        val a = ask.trim(); if (a.isEmpty()) return
        val prompt = ctsChatPrompt(q, first, chat, a, turkish)
        chat.turns.add(CtsTurn(a, "https://www.google.com/search?udm=50&hl=" + (if (turkish) "tr" else "en") + "&q=" + URLEncoder.encode(prompt, "UTF-8")))
        ask = ""
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF16181B))
        .border(1.dp, Color(0xFF2A2D31), RoundedCornerShape(24.dp)).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (ask.isEmpty()) Text(tr("Ask a follow-up", "Devamını sor"), color = sub, fontSize = 15.sp)
            BasicTextField(ask, { ask = it }, singleLine = false, maxLines = 4, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(); defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }), modifier = Modifier.fillMaxWidth())
        }
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable(enabled = ask.isNotBlank()) { send() }, contentAlignment = Alignment.Center) { CIc("send", if (ask.isNotBlank()) Color.White else sub, 20.dp) }
        if (!inFull) Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { chat.full = true }, contentAlignment = Alignment.Center) { CIc("fullscreen", sub, 20.dp) }
    }
}
