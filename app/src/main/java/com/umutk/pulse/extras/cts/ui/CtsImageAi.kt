package com.umutk.pulse.extras.cts.ui

import androidx.compose.foundation.horizontalScroll
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebView
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.extras.cts.data.SearchEngine
import com.umutk.pulse.extras.cts.utils.ImageSearchUploader
import com.umutk.pulse.tr
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

/**
 * The drawn part of the screen, answered like Google's AI Mode with a picture: the picture goes to Lens, and the Lens page is turned into
 * the AI answer for a question the person does not see (solve it when it is a question or a problem, else say what it is), plus what they typed
 * on the line above. Under it, Lens's own visual matches for the same picture.
 */
internal class LensMatch(val img: String, val href: String, val title: String, val host: String, val bmp: Bitmap?)

/** Reads Lens's visual matches: each linked picture to another site (Google's own /url?q= links unwrapped). */
private const val LENS_JS = "(function(){var r=[];function out(h){try{var u=new URL(h);if(/google\\./.test(u.host)){var q=u.searchParams.get('url')||u.searchParams.get('q')||u.searchParams.get('imgrefurl');return q&&q.indexOf('http')===0?q:''}return h}catch(e){return ''}}" +
    "document.querySelectorAll('a[href]').forEach(function(a){var im=a.querySelector('img');if(!im)return;var h=out(a.href||'');if(!h)return;var s=im.currentSrc||im.src||im.getAttribute('data-src')||'';if(!s||s.length<20)return;" +
    "var w=im.naturalWidth||im.width;if(w&&w<48)return;var t=((a.innerText||'')+'\\n'+(a.getAttribute('aria-label')||'')+'\\n'+(im.alt||'')).split('\\n').map(function(x){return x.trim()}).filter(function(x){return x.length>2&&x.indexOf('http')!==0&&x.indexOf('www.')!==0&&x.indexOf('\u203A')<0&&!/^[\\w.-]+\\.[a-z]{2,}(\\/\\S*)?$/i.test(x)});" +
    "t.sort(function(a,b){return b.length-a.length});r.push({i:s,h:h,t:t[0]||'',s:new URL(h).host.replace('www.','')})});return JSON.stringify(r.slice(0,80))})()"

/** Reads Bing's visual search: its picture cards carry their page and title in the m attribute; other linked pictures to outside sites too. */
private const val BING_JS = "(function(){var r=[];document.querySelectorAll('a[m]').forEach(function(a){try{var m=JSON.parse(a.getAttribute('m'));var h=m.purl||'';if(h.indexOf('http')!==0)return;" +
    "r.push({i:m.turl||m.murl||'',h:h,t:(m.t||'').replace(/[\\ue000\\ue001]/g,''),s:new URL(h).host.replace('www.','')})}catch(e){}});" +
    "document.querySelectorAll('a[href]').forEach(function(a){var im=a.querySelector('img');if(!im)return;var h=a.href||'';try{var u=new URL(h);if(/bing\\.|microsoft\\.|msn\\./.test(u.host)||h.indexOf('http')!==0)return;" +
    "var s=im.currentSrc||im.src||'';if(!s||s.length<20)return;r.push({i:s,h:h,t:(a.innerText||im.alt||'').trim().split('\\n')[0],s:u.host.replace('www.','')})}catch(e){}});return JSON.stringify(r.slice(0,80))})()"

/** The visual matches of the Lens page in [w]: each linked picture with its title and site (null while the page still loads). */
@Composable
internal fun rememberLensMatches(w: WebView?, js: String = LENS_JS, key: Int = 0): List<LensMatch>? {
    var out by remember(w, key) { mutableStateOf<List<LensMatch>?>(null) }
    LaunchedEffect(w, key) {
        val wv = w ?: return@LaunchedEffect
        // the page only hands over the matches it has not given yet (a thumbnail is read and decoded once, not on every look);
        // the reading stops as soon as no new match comes, and the hidden page then stops drawing
        val onlyNew = "(function(){var a=JSON.parse(" + js + ");var s=window.__pseen||(window.__pseen={});var o=[];a.forEach(function(x){if(!s[x.h]){s[x.h]=1;o.push(x)}});return JSON.stringify(o)})()"
        wv.visibility = android.view.View.VISIBLE
        var best = emptyList<LensMatch>()
        try {
            // a slow line gets time: up to about a minute, and the empty answer only after the page has really loaded for a while
            val t0 = android.os.SystemClock.uptimeMillis(); var fresh0 = t0
            while (true) {
                delay(if (best.isEmpty()) 350 else 600)
                // the page lists more matches as it is scrolled: the hidden page is scrolled on so they all come
                runCatching { wv.evaluateJavascript("window.scrollBy(0,2400)", null) }
                val raw = kotlinx.coroutines.withTimeoutOrNull(4000) { kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                    runCatching { wv.evaluateJavascript(onlyNew) { r -> if (cont.isActive) cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + r + "]").getString(0) }.getOrDefault("[]"))) } }
                        .onFailure { if (cont.isActive) cont.resumeWith(Result.success("[]")) }
                } } ?: "[]"
                val fresh = withContext(Dispatchers.Default) {
                    val arr = runCatching { org.json.JSONArray(raw) }.getOrNull() ?: org.json.JSONArray()
                    (0 until arr.length()).mapNotNull { k -> arr.optJSONObject(k)?.let { o ->
                        val img = o.optString("i")
                        // Lens gives its thumbnails as data: pictures: decoded here, small
                        val b = if (img.startsWith("data:")) runCatching {
                            val by = android.util.Base64.decode(img.substringAfter(","), android.util.Base64.DEFAULT)
                            android.graphics.BitmapFactory.decodeByteArray(by, 0, by.size, android.graphics.BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 })
                        }.getOrNull() else null
                        LensMatch(if (b != null) "" else img, o.optString("h"), o.optString("t"), o.optString("s"), b)
                    } }.filter { it.img.isNotBlank() || it.bmp != null }
                }
                val add = fresh.filter { f -> best.none { it.href == f.href } }
                if (add.isNotEmpty()) { best = best + add; fresh0 = android.os.SystemClock.uptimeMillis(); out = best }
                val now = android.os.SystemClock.uptimeMillis()
                if (best.isNotEmpty() && now - fresh0 >= 5000) break
                val loaded = wv.progress >= 100 && wv.url?.startsWith("http") == true
                if (best.isEmpty() && ((loaded && now - t0 >= 22_000) || now - t0 >= 55_000) || now - t0 >= 65_000) break
            }
        } finally {
            if (out == null) out = best
            // done: the hidden page no longer draws (it was a full Lens page painted behind the results the whole time)
            runCatching { wv.visibility = android.view.View.INVISIBLE }
        }
    }
    return out
}

/**
 * The light way to the visual matches: the picture goes once to Yandex's picture search over plain HTTP and its "sites with this
 * picture" list (server-made HTML) is read, with no hidden browser page drawing and scrolling behind the results. The links lose
 * their tracking tails. Pages after the first come from the same search (p=1, 2, ...).
 */
internal object CtsYandexMatches {
    private val http by lazy { okhttp3.OkHttpClient.Builder().callTimeout(20, java.util.concurrent.TimeUnit.SECONDS).followRedirects(true).build() }
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    private val ids = java.util.WeakHashMap<Bitmap, Pair<String, String>>()

    /** The line to the search is opened while the part is still being drawn (nothing of the picture goes): the upload starts at once after it. */
    fun warm() { Thread { runCatching { http.newCall(okhttp3.Request.Builder().url("https://yandex.com/favicon.ico").header("User-Agent", UA).build()).execute().close() } }.apply { isDaemon = true }.start() }

    private fun clean(s: String) = android.text.Html.fromHtml(s, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
    /** utm_* and Yandex's own marks taken off the address. */
    fun untrack(u: String): String = runCatching {
        val uri = Uri.parse(u); val b = uri.buildUpon().clearQuery()
        uri.queryParameterNames.filter { !it.startsWith("utm_") && it != "yclid" && it != "from" }.forEach { k -> uri.getQueryParameters(k).forEach { v -> b.appendQueryParameter(k, v) } }
        b.build().toString()
    }.getOrDefault(u)

    private fun upload(bmp: Bitmap): Pair<String, String>? {
        synchronized(ids) { ids[bmp] }?.let { return it }
        // enough to tell what is in it; a bigger one only made the upload slow
        val small = com.umutk.pulse.extras.cts.utils.ImageUtils.resizeBitmap(bmp, 640)
        val out = java.io.ByteArrayOutputStream(); small.compress(Bitmap.CompressFormat.JPEG, 78, out)
        val body = out.toByteArray().toRequestBody("image/jpeg".toMediaType())
        val req = okhttp3.Request.Builder().url("https://yandex.com/images-apphost/image-download?cbird=111&images_avatars_size=preview&images_avatars_namespace=images-cbir")
            .header("User-Agent", UA).post(body).build()
        val j = http.newCall(req).execute().use { org.json.JSONObject(it.body?.string().orEmpty()) }
        val id = j.optString("cbir_id"); val path = j.optJSONObject("sizes")?.optJSONObject("orig")?.optString("path").orEmpty()
        if (id.isEmpty() || path.isEmpty()) return null
        return (id to path).also { synchronized(ids) { ids[bmp] = it } }
    }

    /** What the picture search knows at once: the name of the thing (null when it has none) and every match. */
    class Found(val name: String?, val matches: List<LensMatch>)

    private fun https(u: String) = if (u.startsWith("//")) "https:$u" else u

    /**
     * The search's overview page holds all of it as data: every site showing the picture (far more than the twenty its list draws),
     * pictures that look like it, and the names of what is in it. Null when it could not be read.
     */
    fun about(bmp: Bitmap, turkish: Boolean): Found? = runCatching {
        val (id, path) = upload(bmp) ?: return null
        val url = "https://yandex.com/images/touch/search?rpt=imageview&cbir_page=about&url=" + Uri.encode(path) + "&cbir_id=" + Uri.encode(id) + (if (turkish) "&lang=tr" else "&lang=en")
        val html = http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", UA).header("Accept-Language", if (turkish) "tr-TR,tr;q=0.9" else "en-US,en;q=0.9").build())
            .execute().use { it.body?.string().orEmpty() }
        val state = Regex("data-state=\"([^\"]{2000,})\"").findAll(html).map { it.groupValues[1] }.firstOrNull { it.contains("cbirSites") } ?: return null
        val j = org.json.JSONObject(state.replace("&quot;", "\"").replace("&amp;", "&")).getJSONObject("initialState")
        // the first name in Latin letters (a Russian one says nothing here and finds Russian shops only)
        val tags = j.optJSONObject("cbirTags")?.optJSONArray("tags")
        val name = (0 until (tags?.length() ?: 0)).mapNotNull { tags?.optJSONObject(it)?.optString("text") }
            .firstOrNull { t -> t.isNotBlank() && t.none { it in '\u0400'..'\u04FF' } }
        val seen = HashSet<String>(); val out = ArrayList<LensMatch>()
        val sites = j.optJSONObject("cbirSites")?.optJSONArray("sites")
        for (i in 0 until (sites?.length() ?: 0)) {
            val o = sites?.optJSONObject(i) ?: continue
            val href = untrack(o.optString("url")); val img = https(o.optJSONObject("thumb")?.optString("url").orEmpty())
            if (!href.startsWith("http") || img.isEmpty() || !seen.add(href)) continue
            out += LensMatch(img, href, clean(o.optString("title")), o.optString("domain").removePrefix("www."), null)
        }
        // few pages show this very picture (a photo just taken of a thing): the ones that look like it follow
        if (out.size < 30) {
            val like = j.optJSONObject("cbirSimilar")?.optJSONArray("thumbs")
            for (i in 0 until (like?.length() ?: 0)) {
                val o = like?.optJSONObject(i) ?: continue
                val img = https(o.optString("imageUrl")); val link = o.optString("linkUrl"); val title = clean(o.optString("title"))
                if (img.isEmpty() || link.isEmpty() || title.isEmpty() || !seen.add(img)) continue
                val host = runCatching { Uri.parse(Uri.parse("https://yandex.com$link").getQueryParameter("img_url")).host.orEmpty().removePrefix("www.") }.getOrDefault("")
                out += LensMatch(img, "https://yandex.com$link", title, host, null)
            }
        }
        Found(name, out)
    }.getOrNull()

    class Size(val w: Int, val h: Int, val url: String)
    /** The same picture in the other sizes the web has it in, the largest first. */
    fun sizes(bmp: Bitmap): List<Size> = runCatching {
        val (id, path) = upload(bmp) ?: return emptyList()
        val url = "https://yandex.com/images/touch/search?rpt=imageview&cbir_page=about&url=" + Uri.encode(path) + "&cbir_id=" + Uri.encode(id) + "&lang=en"
        val html = http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", UA).build()).execute().use { it.body?.string().orEmpty() }
        val state = Regex("data-state=\"([^\"]{2000,})\"").findAll(html).map { it.groupValues[1] }.firstOrNull { it.contains("cbirOtherSizes") } ?: return emptyList()
        val groups = org.json.JSONObject(state.replace("&quot;", "\"").replace("&amp;", "&")).getJSONObject("initialState").optJSONObject("cbirOtherSizes")?.optJSONObject("items") ?: return emptyList()
        val out = ArrayList<Size>()
        for (k in groups.keys()) {
            val g = groups.optJSONArray(k) ?: continue
            for (i in 0 until g.length()) {
                val o = g.optJSONObject(i) ?: continue
                val wh = Regex("(\\d+)\\D+(\\d+)").find(o.optString("text")) ?: continue
                val u = https(o.optString("url"))
                if (u.startsWith("http")) out += Size(wh.groupValues[1].toInt(), wh.groupValues[2].toInt(), u)
            }
        }
        out.distinctBy { it.url }.sortedByDescending { it.w.toLong() * it.h }
    }.getOrDefault(emptyList())

    /** One page (0, 1, ...) of the sites showing the picture; null when the search could not be made. */
    fun page(bmp: Bitmap, n: Int, turkish: Boolean): List<LensMatch>? = runCatching {
        val (id, path) = upload(bmp) ?: return null
        val url = "https://yandex.com/images/touch/search?rpt=imageview&cbir_page=sites&url=" + Uri.encode(path) + "&cbir_id=" + Uri.encode(id) +
            (if (n > 0) "&p=$n" else "") + (if (turkish) "&lang=tr" else "&lang=en")
        val html = http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", UA).header("Accept-Language", if (turkish) "tr-TR,tr;q=0.9" else "en-US,en;q=0.9").build())
            .execute().use { it.body?.string().orEmpty() }
        Regex("""<li class="CbirSites-Item">(.*?)</li>""", RegexOption.DOT_MATCHES_ALL).findAll(html).mapNotNull { m ->
            val b = m.groupValues[1]
            val img = Regex("""<img[^>]+src="([^"]+)"""").find(b)?.groupValues?.get(1)?.let { if (it.startsWith("//")) "https:$it" else it } ?: return@mapNotNull null
            val a = Regex("""CbirSites-ItemTitle"><a href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL).find(b) ?: return@mapNotNull null
            val href = untrack(clean(a.groupValues[1]))
            if (!href.startsWith("http")) return@mapNotNull null
            val host = runCatching { Uri.parse(href).host.orEmpty().removePrefix("www.") }.getOrDefault("")
            LensMatch(clean(img), href, clean(a.groupValues[2]), host, null)
        }.toList()
    }.getOrNull()
}

/** [now] with what was already shown kept in its place: a source that answers later adds under it and moves nothing from under a finger. */
internal fun keepOrder(shown: List<LensMatch>, now: List<LensMatch>): List<LensMatch> {
    if (shown.isEmpty()) return now
    val left = now.associateByTo(LinkedHashMap()) { it.href }
    return shown.mapNotNull { left.remove(it.href) } + left.values
}

/** Lens's and Bing's matches woven together, one of each in turn, with no page twice. */
internal fun weaveMatches(a: List<LensMatch>?, b: List<LensMatch>?): List<LensMatch>? {
    if (a == null && b == null) return null
    val x = a.orEmpty(); val y = b.orEmpty(); val seen = HashSet<String>(); val r = ArrayList<LensMatch>()
    for (i in 0 until maxOf(x.size, y.size)) listOfNotNull(x.getOrNull(i), y.getOrNull(i)).forEach { m ->
        if (seen.add(m.href.substringAfter("://").removePrefix("www.").trimEnd('/').lowercase())) r += m
    }
    // still waiting for one of the two with nothing yet from the other: keep loading
    return if (r.isEmpty() && (a == null || b == null)) null else r
}

internal object CtsImageAsk {
    /** The built-in instruction (English whatever the phone's language; the answer's language is asked for apart). */
    const val DEFAULT_PROMPT = "First work out what this picture shows: identify the thing, product, place, game, app, meme, document or screen in it and search the web for it. " +
        "Then say what it is and explain it briefly. If it is a question, problem or exercise, solve it step by step and give the answer; if it is an error or a setting, say what to do. " +
        "Give links to the most useful pages you found (official site, sources, where to get it). Use ## headings, **bold** key terms and short bullets. " +
        "Do not repeat these instructions and do not copy the picture's text back."

    /**
     * The instruction that goes with the picture (never shown: the answer's lines that repeat it are dropped): the one set in the settings, else
     * [DEFAULT_PROMPT]; the answer's language, the phone when that is switched on, and what the person typed are added.
     */
    fun prompt(extra: String, turkish: Boolean): String {
        val base = CtsOpt.aiPrompt.trim().ifEmpty { DEFAULT_PROMPT }
        val dev = if (CtsOpt.aiDeviceInfo) " The user's phone: " + android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + android.os.Build.MODEL + ", Android " + android.os.Build.VERSION.RELEASE + "." else ""
        val lang = if (turkish) " Answer in Turkish." else ""
        val e = extra.trim()
        // a question was typed: it leads and only it is answered (put behind "say what this picture is", the answer described the picture instead)
        if (e.isNotEmpty()) return "Look at the attached picture and answer this question about it: \"" + e + "\". Use what is seen and written in the picture; search the web when the answer needs it. " +
            "Answer only the question, directly and briefly, in the language the question is written in. If the picture does not show enough to answer, say so instead of guessing." +
            (if (CtsOpt.aiPrompt.isBlank()) "" else " " + CtsOpt.aiPrompt.trim()) + dev
        return base + dev + lang
    }

    /** The Lens results page (google.com/search with the picture's session) made into the AI Mode answer for [q]; null for any other page. */
    fun toAi(url: String?, q: String): String? {
        val u = runCatching { Uri.parse(url ?: return null) }.getOrNull() ?: return null
        if (u.host?.contains("google.") != true || u.path != "/search" || u.getQueryParameter("vsrid") == null) return null
        if (u.getQueryParameter("udm") == "50" && u.getQueryParameter("q") == q) return null
        val b = u.buildUpon().clearQuery()
        u.queryParameterNames.filter { it != "udm" && it != "q" && it != "lns_mode" && it != "vit" }.forEach { k -> u.getQueryParameters(k).forEach { v -> b.appendQueryParameter(k, v) } }
        // "mu" + "img": the picture and the words together (as Chrome asks it); left at "un" Google answered the words alone and never saw the picture
        return b.appendQueryParameter("lns_mode", "mu").appendQueryParameter("vit", "img").appendQueryParameter("udm", "50").appendQueryParameter("q", q).build().toString()
    }
}

/** Indices of the words read from the picture that the answer uses (words of three letters or more, common ones left out). */
internal fun ctsLitWords(words: List<com.umutk.pulse.ai.OcrWordBox>?, answer: String): Set<Int> {
    if (words.isNullOrEmpty() || answer.isBlank()) return emptySet()
    val stop = setOf("the", "and", "for", "with", "that", "this", "are", "is", "was", "from", "ve", "ile", "bir", "bu", "için", "olan", "olarak", "gibi", "daha", "çok", "var", "yok", "da", "de", "ki", "mi", "ama", "veya")
    val toks = answer.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 && it !in stop }.toSet()
    if (toks.isEmpty()) return emptySet()
    return words.indices.filter { i ->
        val w = words[i].text.lowercase().filter { it.isLetterOrDigit() }
        w.length >= 3 && toks.any { t -> t == w || (w.length >= 5 && t.startsWith(w)) }
    }.toSet()
}

@androidx.compose.runtime.Composable
internal fun CtsImageAi(bmp: Bitmap, onOpen: ((String) -> Unit)? = null, makeWeb: (android.content.Context) -> WebView) {
    val ink = Color.White; val sub = Color(0xFFB0B0B0); val card = Color(0xFF111111); val line = Color(0xFF262626); val link = Color.White
    val ctx = LocalContext.current
    // the answer comes in the picture's language: a phone in Turkish, or Turkish text read in the picture, asks and answers in Turkish
    val phoneTr = remember { java.util.Locale.getDefault().language == "tr" }
    var turkish by remember(bmp) { mutableStateOf(phoneTr) }
    var ask by remember(bmp) { mutableStateOf("") }
    // the question sent last (empty: none yet); one typed on the bottom line is there from the start, so the plain "what is this" is not asked first
    var sent by remember(bmp) { mutableStateOf("") }
    var q by remember(bmp) { mutableStateOf(CtsImageAsk.prompt(CtsAsk.pending, turkish)) }
    var aiTall by remember(bmp) { mutableStateOf(false) }
    // Lens-like tabs: everything (the AI folded on top), only the visual matches, only the web
    var tab by remember(bmp) { mutableStateOf(0) }
    val dead0 = remember(bmp) { CtsDead.count }
    var aiView by remember { mutableStateOf<WebView?>(null) }
    var lensView by remember { mutableStateOf<WebView?>(null) }
    var bingView by remember { mutableStateOf<WebView?>(null) }
    // the picture itself (JPEG), given to whichever AI is asked
    var shot by remember(bmp) { mutableStateOf<String?>(null) }
    var retry by remember(q) { mutableStateOf(0) }
    // 0: the picture is added on Google's AI page; 1: that gave nothing, so it goes through Lens
    var alt by remember(bmp, q, retry) { mutableStateOf(0) }
    // the question and its picture are sent: only then is the page read (its suggestions before that are not an answer)
    var asked by remember(bmp, q, retry, alt) { mutableStateOf(false) }
    var page by remember(bmp) { mutableStateOf<Pair<String, String>?>(null) }
    var bingPage by remember(bmp) { mutableStateOf<Pair<String, String>?>(null) }
    var again by remember(bmp) { mutableStateOf(0) }
    var moreMatches by remember(bmp) { mutableStateOf(false) }
    // the visual matches the light way (Yandex over plain HTTP, page by page); the hidden Lens/Bing pages only when it gives nothing
    var yx by remember(bmp) { mutableStateOf<List<LensMatch>?>(null) }
    var yFailed by remember(bmp) { mutableStateOf(false) }
    var yPage by remember(bmp) { mutableStateOf(0) }
    var yEnd by remember(bmp) { mutableStateOf(false) }
    var yBusy by remember(bmp) { mutableStateOf(false) }
    val scopeY = androidx.compose.runtime.rememberCoroutineScope()
    var slow by remember(bmp) { mutableStateOf(false) }
    var thing by remember(bmp) { mutableStateOf<String?>(null) }
    LaunchedEffect(bmp, again) {
        yx = null; yFailed = false; yPage = 0; yEnd = false
        slow = false
        // a search that does not answer at once is not waited for: Lens and Bing start beside it
        val timer = launch { delay(1100); slow = true }
        val all = withContext(Dispatchers.IO) { CtsYandexMatches.about(bmp, turkish) }
        timer.cancel()
        thing = all?.name
        val r = all?.matches?.takeIf { it.isNotEmpty() } ?: withContext(Dispatchers.IO) { CtsYandexMatches.page(bmp, 0, turkish) }
        if (r == null) { yFailed = true; yx = emptyList() } else { yx = r; yEnd = r.isEmpty() }
    }
    fun nextPage() {
        if (yBusy || yEnd) return
        yBusy = true
        scopeY.launch {
            val n = yPage + 1
            val r = withContext(Dispatchers.IO) { CtsYandexMatches.page(bmp, n, turkish) }.orEmpty()
            val have = yx.orEmpty().map { it.href }.toHashSet()
            val add = r.filter { have.add(it.href) }
            if (add.isEmpty()) yEnd = true else { yx = yx.orEmpty() + add; yPage = n; moreMatches = true }
            yBusy = false
        }
    }
    // Yandex alone often gives only a few sites: Lens and Bing are read too then and woven in
    val useWeb = slow || yFailed || (yx?.size ?: 99) < 12
    LaunchedEffect(bmp) {
        // the picture is made ready while its words are read for their language; only the AI's question waits for that, and not for long
        val made = async(Dispatchers.Default) { ImageSearchUploader.encode(bmp) }
        if (!turkish) {
            val read = kotlinx.coroutines.withTimeoutOrNull(900) { runCatching { com.umutk.pulse.ai.Ocr.read(ctx, bmp) }.getOrNull() }.orEmpty()
            if (read.isNotBlank() && CtsOwnData.isTurkish(read)) { turkish = true; q = CtsImageAsk.prompt(sent, true) }
        }
        val enc = made.await()
        shot = enc.base64
        page = withContext(Dispatchers.Default) { ImageSearchUploader.uploadPage(SearchEngine.Google, enc, if (turkish) "tr" else "en") }
        // Bing's visual search too: it finds pages Lens leaves out (forums, Reddit and the like)
        bingPage = withContext(Dispatchers.Default) { runCatching { ImageSearchUploader.uploadPage(SearchEngine.Bing, enc, if (turkish) "tr" else "en") }.getOrNull() }
    }
    // a retry sends the picture again to both
    LaunchedEffect(again) {
        if (again == 0) return@LaunchedEffect
        page?.let { pg -> lensView?.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null) }
        bingPage?.let { pg -> bingView?.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null) }
    }
    DisposableEffect(Unit) { onDispose { CtsSpeak.stop() } }
    // Google: the picture and the question go in together on its AI page; when it does not take them, the picture's Lens page is turned into the AI answer
    LaunchedEffect(aiView, q, shot, page, CtsOpt.aiSource, retry, alt) {
        val w = aiView ?: return@LaunchedEffect
        // another AI chosen: this page is not used
        if (!CtsOpt.googleAi() || asked) return@LaunchedEffect
        val pic = shot ?: return@LaunchedEffect
        val pg = page ?: return@LaunchedEffect
        if (alt == 0) { if (CtsWebAi.askGoogle(w, q, pic, turkish)) asked = true else alt = 1; return@LaunchedEffect }
        runCatching { w.onResume(); w.visibility = android.view.View.VISIBLE }
        // the page before is left first: its address and its words belong to the last question
        ctsLeave(w); w.loadUrl("about:blank"); delay(300)
        w.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null)
        repeat(120) {
            delay(200)
            val to = CtsImageAsk.toAi(w.url, q)
            if (to != null) { ctsLeave(w); w.loadUrl(to); asked = true; return@LaunchedEffect }
            if (w.url?.contains("/sorry/") == true) { asked = true; return@LaunchedEffect }
        }
        asked = true
    }
    val lensMatches = rememberLensMatches(if (useWeb) lensView else null, key = again)
    val bingMatches = rememberLensMatches(if (useWeb) bingView else null, BING_JS, again)
    val matchesNow = if (!useWeb) yx else weaveMatches(yx?.takeIf { it.isNotEmpty() }, weaveMatches(lensMatches, if (bingPage == null) emptyList() else bingMatches))
    fun open(u: String) { onOpen?.invoke(u) ?: ctsOpenInBrowser(ctx, u) }
    val order = remember(bmp, again) { arrayOf(emptyList<LensMatch>()) }
    val matches = remember(matchesNow) { matchesNow?.let { m -> keepOrder(order[0], m).also { order[0] = it } } }
    fun send() { if (ask.isNotBlank()) { sent = ask.trim(); q = CtsImageAsk.prompt(ask, turkish || CtsOwnData.isTurkish(ask)); aiTall = true; tab = 0 } }
    // a question typed on CTS's bottom line is asked about this picture at once
    LaunchedEffect(CtsAsk.pending) { val p = CtsAsk.pending; if (p.isNotBlank()) { CtsAsk.pending = ""; ask = p; if (CtsOwnData.isTurkish(p)) turkish = true; send() } }

    // the AI answer's state lives here, outside the list: a row scrolled away and back never asks again
    val ans0 = rememberCtsAnswer(if (asked) aiView else null, "img:" + q + "#" + retry + "#" + alt + "#" + CtsOpt.aiSource, q)
    LaunchedEffect(ans0.failed, asked) { if (ans0.failed && asked && alt == 0 && CtsOpt.googleAi() && aiView?.url?.contains("/sorry/") != true) alt = 1 }
    // ChatGPT or DeepSeek chosen: the question goes to its site unseen and its reply is shown here
    val webAns = rememberWebAiAnswer(CtsOpt.aiSource, q, retry, shot, shot == null)
    // the words read from the picture (empty when none): the picture sits beside the answer
    val pictureWords by androidx.compose.runtime.produceState<List<com.umutk.pulse.ai.OcrWordBox>?>(null, bmp) {
        value = withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.extras.cts.utils.WorldOcr.words(ctx.applicationContext, bmp) }.getOrNull() } ?: emptyList()
    }
    // Pulse AI chosen: it starts once the picture's words and the matches are in (it cannot search, so they are what the web found)
    var pulseWaited by remember(bmp) { mutableStateOf(false) }
    LaunchedEffect(bmp) { delay(3500); pulseWaited = true }
    val pulseReady = CtsOpt.pulseAi() && pictureWords != null && (matchesNow != null || pulseWaited)
    val pulseFound = remember(pulseReady) {
        if (!pulseReady) "" else buildString {
            val w = pictureWords.orEmpty().joinToString(" ") { it.text }.take(1500)
            if (w.isNotBlank()) append("Text read from the picture: ").append(w).append("\n")
            val m = matchesNow.orEmpty().take(10)
            if (m.isNotEmpty()) append("Pages showing the same picture:\n").append(m.joinToString("\n") { "- " + it.title.ifBlank { it.host } + (if (it.href.length < 160) " (" + it.href + ")" else "") })
        }
    }
    val pulseAns = rememberPulseAiAnswer(pulseReady, q, bmp, pulseFound, matchesNow.orEmpty().take(6).map { it.href to it.title.ifBlank { it.host } }, retry)
    val ans = when { CtsWebAi.isWeb(CtsOpt.aiSource) -> webAns; CtsOpt.pulseAi() -> pulseAns; else -> ans0 }
    // the pages' process died and took the unseen pages with it: they were made again below, and the question goes once more (not for ever)
    LaunchedEffect(CtsDead.count) { if (CtsDead.count != dead0 && CtsDead.count - dead0 <= 2 && ans0.text.isEmpty()) retry++ }
    // a picture full of words (a chat, a page, a document) is no thing with a name and a price: what the picture search calls it is a guess at its layout
    val wordy = pictureWords?.let { it.size >= 40 }
    // the web about what the picture shows: the best match's title searched on Google, DuckDuckGo, Brave and Mojeek, woven together
    // the thing's own name when the search knows it (searched with "price", so shops come up), else the best match's title
    val title = thing ?: matches?.firstOrNull { it.title.length > 3 }?.title
    // a typed question is looked up itself, with the thing's name beside it; until the words are read nothing is guessed
    val about = when {
        sent.isNotEmpty() -> if (wordy == false && thing != null) "$thing $sent" else sent
        wordy == null && !pulseWaited -> null
        wordy == true -> null
        else -> title
    }
    var web by remember(about) { mutableStateOf<CtsOwnData.Page?>(null) }
    LaunchedEffect(about) { if (about != null) web = runCatching { CtsOwnData.load(if (thing != null && sent.isEmpty()) about + (if (turkish) " fiyat" else " price") else about) { web = it } }.getOrNull() ?: web }
    val thumbBmp = remember(bmp) { bmp.asImageBitmap() }

    // a quick flick back to the top stops there: what is left of the fling never pulls the sheet down (it closed while the options were looked for);
    // a slow drag at the top still lowers and closes it
    val keepFling = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) =
                if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) available else androidx.compose.ui.geometry.Offset.Zero
            override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity) = available
        }
    }
    // the whole view is one layer: dragging the sheet moves it without drawing every card again
    Box(Modifier.fillMaxSize().background(Color.Black).graphicsLayer()) {
        // the pages that work unseen sit outside the list (a list row scrolled away would destroy them); they fetch no pictures and are never drawn
        // the AI's own page is drawn in a 1 dp corner: a page that is never drawn stops its animation frames, and the picture's upload with them
        val drop = { w: WebView -> runCatching { w.stopLoading(); w.destroy() }; Unit }
        Box(Modifier.size(1.dp).clipToBounds()) {
            androidx.compose.runtime.key(CtsDead.count) { AndroidView(onRelease = drop, factory = { c -> makeWeb(c).also { it.settings.blockNetworkImage = true; aiView = it } }, modifier = Modifier.requiredSize(412.dp, 760.dp).graphicsLayer { alpha = 0.01f }) }
        }
        Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
            // only made when the light way found nothing
            val pg = page
            if (useWeb && pg != null) androidx.compose.runtime.key(CtsDead.count) { AndroidView(onRelease = drop, factory = { c -> makeWeb(c).also { lensView = it; it.settings.blockNetworkImage = true; it.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null) } },
                modifier = Modifier.fillMaxWidth().requiredHeight(900.dp).graphicsLayer { alpha = 0f }) }
            val bp = bingPage
            if (useWeb && bp != null) androidx.compose.runtime.key(CtsDead.count) { AndroidView(onRelease = drop, factory = { c -> makeWeb(c).also { bingView = it; it.settings.blockNetworkImage = true; it.loadDataWithBaseURL(bp.first, bp.second, "text/html", "utf-8", null) } },
                modifier = Modifier.fillMaxWidth().requiredHeight(900.dp).graphicsLayer { alpha = 0f }) }
        }
        // a list: only the rows on screen are drawn (a long column of picture cards made every frame of the sheet's drag heavy)
        LazyColumn(Modifier.fillMaxSize().nestedScroll(keepFling)) {
        item(key = "ask") {
        // the line to ask about the picture (the picture itself is shown above the sheet)
        Row(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(24.dp)).background(card).border(1.dp, line, RoundedCornerShape(24.dp)).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CIc("search", sub, 18.dp)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).heightIn(min = 32.dp), contentAlignment = Alignment.CenterStart) {
                if (ask.isEmpty()) Text(tr("Ask about this", "Bununla ilgili sor"), color = sub, fontSize = 15.sp)
                BasicTextField(ask, { ask = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(link),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(); defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }), modifier = Modifier.fillMaxWidth())
            }
            if (ask.isNotBlank()) Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(link).clickable { send() }, contentAlignment = Alignment.Center) { CIc("send", Color.Black, 16.dp) }
        }
        }
        item(key = "tabs") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            listOf(tr("All", "Tümü"), tr("Visual matches", "Görsel eşleşmeler"), tr("Web", "Web")).forEachIndexed { i, t ->
                Text(t, color = if (tab == i) Color.Black else ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (tab == i) link else card).border(1.dp, if (tab == i) link else line, RoundedCornerShape(16.dp)).clickable { tab = i }.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        }
        // the AI answer (folded to a few lines until opened), in "All" only; its hidden page and its state keep working in every tab
        if (tab == 0) item(key = "ai") {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).border(1.dp, line, RoundedCornerShape(18.dp)).animateContentSize()) {
            Row(Modifier.fillMaxWidth().clickable { aiTall = !aiTall }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CtsSparkle(Modifier.size(18.dp), true)
                Spacer(Modifier.width(8.dp))
                var srcMenu by remember { mutableStateOf(false) }
                Box(Modifier.weight(1f)) {
                    // which AI answers: Google AI Mode, Pulse AI, and the others switched on in the settings
                    Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable { srcMenu = true }.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(CtsWebAi.title(CtsOpt.aiSource), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.width(4.dp)); CIc("down", sub, 14.dp)
                    }
                    androidx.compose.material3.DropdownMenu(srcMenu, { srcMenu = false }, containerColor = Color(0xFF111111),
                        border = androidx.compose.foundation.BorderStroke(1.dp, line), tonalElevation = 0.dp) {
                        CtsOpt.sources().forEach { (id, name) ->
                            androidx.compose.material3.DropdownMenuItem(
                                trailingIcon = { if (CtsOpt.aiSource == id) CIc("check", ink, 18.dp) },
                                text = { Text(name, color = ink) },
                                onClick = { CtsOpt.aiSource = id; CtsOpt.save(ctx); if (id == "google") CtsOpt.googleBlockedUntil = 0L; srcMenu = false },
                            )
                        }
                    }
                }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable {
                    val w = aiView
                    if (CtsSpeak.speaking) CtsSpeak.stop()
                    else if (!CtsOpt.googleAi() || w == null) CtsSpeak.say(ctx, ans.text, turkish)
                    else w.evaluateJavascript("(function(){var m=document.querySelector('main,#rcnt')||document.body;return m.innerText.slice(0,4000);})()") { raw ->
                        val t = runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault("")
                        CtsSpeak.say(w.context, t, turkish)
                    }
                }, contentAlignment = Alignment.Center) { CIc(if (CtsSpeak.speaking) "stop" else "volume", sub, 18.dp) }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { aiView?.url?.takeIf { it.startsWith("http") }?.let { ctsOpenInBrowser(ctx, it) } }, contentAlignment = Alignment.Center) { CIc("globe", sub, 18.dp) }
                // the same picture to Google Lens, only on purpose
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable {
                    runCatching {
                        val path = com.umutk.pulse.extras.cts.utils.ImageUtils.saveBitmap(ctx, bmp)
                        com.umutk.pulse.extras.cts.ui.components.searchWithGoogleLens(android.net.Uri.fromFile(java.io.File(path)), ctx)
                    }
                }, contentAlignment = Alignment.Center) { CIc("image", sub, 18.dp) }
                Spacer(Modifier.width(4.dp))
                CIc(if (aiTall) "up" else "down", sub, 16.dp)
            }
            // the picture is a small photo at the answer's top left (the answer's lines run beside it)
            CtsAiBody(ans, q, "", aiTall, thumbBmp) { retry++ }
        }
        }
        // the thing found, with the prices the web names for it
        if (tab == 0 && thing != null && wordy != true) item(key = "thing") {
            val prices = web?.hits.orEmpty().mapNotNull { h -> ctsPrice(h.title + " " + h.snippet)?.let { it to h } }.distinctBy { it.second.host }.take(6)
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp)) {
                Text(thing.orEmpty(), color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp))
                if (prices.isNotEmpty()) Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    prices.forEach { (price, h) ->
                        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(card).clickable { open(h.url) }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(price, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(h.host, color = sub, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        // what the picture search finds for the same picture
        if (tab != 2) item(key = "vmhead") {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CIc("image", sub, 18.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Visual matches", "Görsel eşleşmeler"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { lensView?.url?.takeIf { it.startsWith("http") }?.let { ctsOpenInBrowser(ctx, it) } }, contentAlignment = Alignment.Center) { CIc("globe", sub, 18.dp) }
        }
        }
        if (tab == 2) Unit
        else if (matches == null) item(key = "vmload") { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), color = link, trackColor = line) }
        else if (matches.isEmpty()) item(key = "vmnone") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("No visual matches", "Görsel eşleşme yok"), color = sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
                // the line may have been slow: the picture goes again
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(card).clickable { again++ }, contentAlignment = Alignment.Center) { CIc("redo", ink, 18.dp) }
            }
        }
        else {
            // six at first (the visual matches tab shows all); the rest under More
            val shownM = if (tab == 1 || moreMatches) matches else matches.take(24)
            val rows = shownM.chunked(2)
            items(rows.size, key = { i -> "vm:" + i + ":" + rows[i].first().href }) { i ->
                val row = rows[i]
                Row(Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    row.forEach { m ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(card).clickable { open(m.href) }) {
                            val img = remember(m) { m.bmp?.asImageBitmap() }
                            if (img != null) Image(img, null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop)
                            else coil.compose.AsyncImage(remember(m.img) { coil.request.ImageRequest.Builder(ctx).data(m.img).size(360).crossfade(false).build() }, null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop)
                            Row(Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/${m.host.removePrefix("www.")}.ico", null, Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)))
                                Spacer(Modifier.width(6.dp))
                                Text(m.host, color = sub, fontSize = 11.sp, maxLines = 1)
                            }
                            // the page's own title: from the match when it gives one, else read from the page itself (never the bare address)
                            val title = rememberPageTitle(m.href, m.title)
                            Text(title.ifBlank { m.host }, color = ink, fontSize = 13.sp, maxLines = 2, lineHeight = 17.sp, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp))
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (tab != 1 && !moreMatches && matches.size > 24) item(key = "vmmore") {
                Row(Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card).clickable { moreMatches = true }.padding(vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("More", "Daha fazla"), color = ink, fontSize = 14.sp); Spacer(Modifier.width(6.dp)); CIc("down", ink, 16.dp)
                }
            }
            // the next page of matches, added under these
            if ((tab == 1 || moreMatches || matches.size <= 24) && yx?.isNotEmpty() == true && !yEnd) item(key = "vmnext") {
                Row(Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card).clickable { nextPage() }.padding(vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (yBusy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), color = ink, strokeWidth = 2.dp)
                    else { Text(tr("Continue", "Devam et"), color = ink, fontSize = 14.sp); Spacer(Modifier.width(6.dp)); CIc("next", ink, 16.dp) }
                }
            }
        }
        if (about != null && tab != 1) {
            item(key = "webhead") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CIc("globe", sub, 18.dp); Spacer(Modifier.width(8.dp))
                    Text(tr("On the web", "Web'de"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            val hits = web?.hits.orEmpty().take(12)
            if (web == null) item(key = "webload") { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), color = link, trackColor = line) }
            items(hits.size, key = { i -> "web:" + i + ":" + hits[i].url }) { i ->
                val h = hits[i]
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(card).clickable { open(h.url) }.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        coil.compose.AsyncImage("https://icons.duckduckgo.com/ip3/${h.host}.ico", null, Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(h.host, color = sub, fontSize = 12.sp, maxLines = 1)
                    }
                    Text(h.title, color = link, fontSize = 15.sp, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                    if (h.snippet.isNotBlank()) Text(h.snippet, color = sub, fontSize = 13.sp, maxLines = 3, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        item(key = "end") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** The first price written in [s] (₺ / TL, $, €, £), or null. */
internal fun ctsPrice(s: String): String? =
    Regex("""(?:[₺$€£]\s?\d[\d.,]*\d|\d[\d.,]*\s?(?:TL\b|₺|€)|\d[\d.,]*\s?(?:USD|EUR)\b)""").find(s)?.value

private val ctsTitles = java.util.concurrent.ConcurrentHashMap<String, String>()

/** A page's title: [given] when it is a real title, else the page's <title> (read once, from the first 64 KB, and kept). */
@Composable
internal fun rememberPageTitle(url: String, given: String): String {
    val good = given.isNotBlank() && !given.startsWith("http") && !Regex("""^[\w.-]+\.[a-z]{2,}(/\S*)?$""", RegexOption.IGNORE_CASE).matches(given)
    var t by remember(url) { mutableStateOf(if (good) given else ctsTitles[url].orEmpty()) }
    if (!good && t.isEmpty()) LaunchedEffect(url) {
        t = withContext(Dispatchers.IO) {
            runCatching {
                val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 6000; readTimeout = 6000; instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
                }
                try {
                    val buf = ByteArray(65536); var n = 0
                    c.inputStream.use { ins -> while (n < buf.size) { val r = ins.read(buf, n, buf.size - n); if (r <= 0) break; n += r } }
                    val html = String(buf, 0, n, Charsets.UTF_8)
                    val raw = Regex("""<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)""", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
                        ?: Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)?.groupValues?.get(1)
                    androidx.core.text.HtmlCompat.fromHtml(raw.orEmpty(), androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim().replace(Regex("\\s+"), " ")
                } finally { c.disconnect() }
            }.getOrDefault("")
        }.also { if (it.isNotEmpty()) ctsTitles[url] = it }
    }
    return t
}
