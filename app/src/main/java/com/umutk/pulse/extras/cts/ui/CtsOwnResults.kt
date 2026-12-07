package com.umutk.pulse.extras.cts.ui

import android.webkit.WebView
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Pulse's own results page (AMOLED): the question line on top, Google's AI answer under it (in the language of the question),
 * then the pictures (a row and a half, the rest one tap away) and the web results drawn by Pulse itself, not a site's page.
 */
internal object CtsOwnData {
    class Hit(val title: String, val url: String, val snippet: String, val host: String)
    class Pic(val thumb: String, val full: String, val page: String)
    class Page(val hits: List<Hit>, val pics: List<Pic>, val abstract: String, val abstractSrc: String)

    private val http by lazy { okhttp3.OkHttpClient.Builder().callTimeout(12, java.util.concurrent.TimeUnit.SECONDS).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Page>()

    private fun get(url: String, ref: String? = null): String = runCatching {
        val b = okhttp3.Request.Builder().url(url).header("User-Agent", UA).header("Accept-Language", if (turkish(url)) "tr-TR,tr;q=0.9" else "en-US,en;q=0.9")
        if (ref != null) b.header("Referer", ref)
        http.newCall(b.build()).execute().use { it.body?.string().orEmpty() }
    }.getOrDefault("")

    private fun turkish(s: String) = s.contains("kl=tr") || s.contains("hl=tr")

    /** The question is Turkish (its letters or its common words): the answers come in Turkish too. */
    fun isTurkish(q: String): Boolean {
        if (q.any { it in "çğıöşüÇĞİÖŞÜ" }) return true
        val w = q.lowercase().split(Regex("\\W+")).toSet()
        return w.intersect(setOf("ne", "nedir", "nasıl", "neden", "kim", "nerede", "hangi", "bu", "ve", "ile", "için", "mi", "mı", "fiyat", "anlamı")).isNotEmpty()
    }

    private fun clean(s: String) = android.text.Html.fromHtml(s, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()

    suspend fun load(q: String): Page = cache[q] ?: withContext(Dispatchers.IO) {
        coroutineScope {
            val tr = isTurkish(q)
            val enc = URLEncoder.encode(q, "UTF-8")
            val web = async { webHits(enc, tr) }
            val pics = async { pictures(enc, tr) }
            val abs = async { instant(enc) }
            val (a, src) = abs.await()
            Page(web.await(), pics.await(), a, src).also { if (it.hits.isNotEmpty() || it.pics.isNotEmpty()) cache[q] = it }
        }
    }

    // DuckDuckGo's plain HTML page: title, link and the text under each result
    private fun webHits(enc: String, tr: Boolean): List<Hit> {
        val html = get("https://html.duckduckgo.com/html/?q=$enc&kl=" + if (tr) "tr-tr" else "us-en")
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
            (0 until minOf(a.length(), 30)).map { i -> a.getJSONObject(i).let { Pic(it.optString("thumbnail"), it.optString("image"), it.optString("url")) } }.filter { it.thumb.isNotEmpty() }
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
    val ink = Color.White; val sub = Color(0xFFB0B0B0); val card = Color(0xFF111111); val line = Color(0xFF262626); val link = Color(0xFF8AB4F8)
    var ask by remember(query) { mutableStateOf("") }
    // what the AI box answers: the search itself, or the question asked about it on the line above
    var aiQ by remember(query) { mutableStateOf(query) }
    var page by remember(query) { mutableStateOf<CtsOwnData.Page?>(null) }
    var picsOpen by remember(query) { mutableStateOf(false) }
    var aiTall by remember(query) { mutableStateOf(false) }
    LaunchedEffect(query) { page = CtsOwnData.load(query) }
    val tr = remember(aiQ) { CtsOwnData.isTurkish(aiQ) }
    val aiUrl = "https://www.google.com/search?udm=50&hl=" + (if (tr) "tr" else "en") + "&q=" + URLEncoder.encode(aiQ, "UTF-8")

    LazyColumn(Modifier.fillMaxSize().background(Color.Black), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        // the question line: ask about the picture or the drawn part
        item(key = "ask") {
            Row(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(24.dp)).background(card).border(1.dp, line, RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon("chat", sub, 18.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (ask.isEmpty()) Text(tr("Ask about this", "Bununla ilgili sor"), color = sub, fontSize = 15.sp)
                    BasicTextField(ask, { ask = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(link),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { if (ask.isNotBlank()) { aiQ = "$query — ${ask.trim()}"; aiTall = true } }),
                        modifier = Modifier.fillMaxWidth())
                }
                if (ask.isNotBlank()) Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(link).clickable { aiQ = "$query — ${ask.trim()}"; aiTall = true }, contentAlignment = Alignment.Center) { PIcon("send", Color.Black, 16.dp) }
            }
        }
        // Google's AI answer, in a box of its own on top
        item(key = "ai") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).border(1.dp, line, RoundedCornerShape(18.dp)).animateContentSize()) {
                Row(Modifier.fillMaxWidth().clickable { aiTall = !aiTall }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CtsSparkle(Modifier.size(18.dp), true)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("AI answer", "Yapay zekâ cevabı"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    PIcon(if (aiTall) "up" else "down", sub, 16.dp)
                }
                Box(Modifier.fillMaxWidth().height(if (aiTall) 520.dp else 260.dp)) {
                    AndroidView(factory = { c -> makeWeb(c).apply { tag = aiUrl; loadUrl(aiUrl) } }, update = { w -> if (w.tag != aiUrl) { w.tag = aiUrl; w.loadUrl(aiUrl) } }, modifier = Modifier.fillMaxSize())
                }
            }
        }
        val p = page
        if (p == null) item(key = "wait") { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = link, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) } }
        else {
            if (p.abstract.isNotBlank()) item(key = "abs") {
                Column(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(16.dp)).background(card).padding(14.dp)) {
                    Text(p.abstract, color = ink, fontSize = 14.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    if (p.abstractSrc.isNotBlank()) Text(p.abstractSrc, color = sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            // the pictures: a row and a half, all of them once opened
            if (p.pics.isNotEmpty()) item(key = "pics") {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp).animateContentSize()) {
                    Row(Modifier.fillMaxWidth().clickable { picsOpen = !picsOpen }.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("image", sub, 18.dp); Spacer(Modifier.width(8.dp))
                        Text(tr("Images", "Görseller"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        PIcon(if (picsOpen) "up" else "down", sub, 16.dp)
                    }
                    val rows = p.pics.chunked(3).let { if (picsOpen) it else it.take(2) }
                    Box(Modifier.fillMaxWidth().then(if (picsOpen) Modifier else Modifier.height(170.dp)).clip(RoundedCornerShape(0.dp))) {
                        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { pic ->
                                        coil.compose.AsyncImage(pic.thumb, null, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(card).clickable { onOpen(pic.page.ifEmpty { pic.full }) }, contentScale = ContentScale.Crop)
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
            items(p.hits, key = { "h_" + it.url }) { h ->
                Column(Modifier.fillMaxWidth().clickable { onOpen(h.url) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/${h.host}.ico", null, Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(h.host, color = sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(h.title, color = link, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    if (h.snippet.isNotBlank()) Text(h.snippet, color = sub, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                }
            }
            if (p.hits.isEmpty() && p.pics.isEmpty()) item(key = "none") { Text(tr("No results", "Sonuç yok"), color = sub, fontSize = 14.sp, modifier = Modifier.padding(24.dp)) }
        }
    }
}
