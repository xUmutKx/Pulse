package com.umutk.pulse.extras.cts.ui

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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
        var best = emptyList<LensMatch>(); var same = 0
        try {
            // a slow line gets time: up to about a minute, and the empty answer only after the page has really loaded for a while
            for (n in 0 until 70) {
                delay(if (n == 0) 2000 else 900)
                // the page lists more matches as it is scrolled: the hidden page is scrolled on so they all come
                runCatching { wv.evaluateJavascript("window.scrollBy(0,2400)", null) }
                val raw = kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                    runCatching { wv.evaluateJavascript(onlyNew) { r -> if (cont.isActive) cont.resumeWith(Result.success(runCatching { org.json.JSONArray("[" + r + "]").getString(0) }.getOrDefault("[]"))) } }
                        .onFailure { if (cont.isActive) cont.resumeWith(Result.success("[]")) }
                }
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
                if (add.isNotEmpty()) { best = best + add; same = 0; out = best } else same++
                if (best.isNotEmpty() && same >= 7) break
                val loaded = wv.progress >= 100 && wv.url?.startsWith("http") == true
                if (best.isEmpty() && ((loaded && n >= 25) || n >= 60)) break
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

    private fun clean(s: String) = android.text.Html.fromHtml(s, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
    /** utm_* and Yandex's own marks taken off the address. */
    fun untrack(u: String): String = runCatching {
        val uri = Uri.parse(u); val b = uri.buildUpon().clearQuery()
        uri.queryParameterNames.filter { !it.startsWith("utm_") && it != "yclid" && it != "from" }.forEach { k -> uri.getQueryParameters(k).forEach { v -> b.appendQueryParameter(k, v) } }
        b.build().toString()
    }.getOrDefault(u)

    private fun upload(bmp: Bitmap): Pair<String, String>? {
        synchronized(ids) { ids[bmp] }?.let { return it }
        val small = com.umutk.pulse.extras.cts.utils.ImageUtils.resizeBitmap(bmp, 900)
        val out = java.io.ByteArrayOutputStream(); small.compress(Bitmap.CompressFormat.JPEG, 85, out)
        val body = out.toByteArray().toRequestBody("image/jpeg".toMediaType())
        val req = okhttp3.Request.Builder().url("https://yandex.com/images-apphost/image-download?cbird=111&images_avatars_size=preview&images_avatars_namespace=images-cbir")
            .header("User-Agent", UA).post(body).build()
        val j = http.newCall(req).execute().use { org.json.JSONObject(it.body?.string().orEmpty()) }
        val id = j.optString("cbir_id"); val path = j.optJSONObject("sizes")?.optJSONObject("orig")?.optString("path").orEmpty()
        if (id.isEmpty() || path.isEmpty()) return null
        return (id to path).also { synchronized(ids) { ids[bmp] = it } }
    }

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
    /**
     * A short instruction goes with the picture (never shown: the answer's lines that repeat it are dropped): solve and explain it to the person,
     * set out with headings and bullets; the phone it came from is named, for a screenshot of a setting or an error.
     */
    fun prompt(extra: String, turkish: Boolean): String {
        val dev = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + android.os.Build.MODEL + ", Android " + android.os.Build.VERSION.RELEASE
        val base = if (turkish) "Talimat (tekrar etme): bu görseli kullanıcıya açıkla. Soru, problem veya ödevse adım adım çöz ve cevabı açıkla; ekran görüntüsüyse ne gösterdiğini anlat. Önce kısa cevabı ver, sonra ## başlıklar, **kalın** önemli terimler, maddeler ve numaralı adımlarla açıkla. Çoktan seçmeli soruda doğru şıkkı **kalın** yaz ve diğerlerinin neden yanlış olduğunu söyle. Yalnızca emin olduğunu yaz, sonda öneri ekleme. Kullanıcının telefonu: $dev."
            else "Instruction (do not repeat): explain this picture to the user. If it is a question, problem or exercise, solve it step by step and explain the answer; if it is a screenshot, tell what it shows. Give the short answer first, then explain with ## headings, key terms in **bold**, bullets and numbered steps. For a multiple-choice question put the correct option in **bold** and say why the others are wrong. Only state what you are sure of; no suggestions at the end. The user's phone: $dev."
        val e = extra.trim()
        return if (e.isEmpty()) base else base + (if (turkish) " Kullanıcının sorusu: " else " The user asks: ") + e
    }

    @Suppress("unused") private fun oldPrompt(extra: String, turkish: Boolean): String {
        val base = if (turkish) "Bu görselde ne var? Bir soru, problem veya ödevse adım adım doğru şekilde çöz; değilse ne olduğunu kısaca açıkla."
        else "What is in this image? If it is a question, problem or exercise, solve it correctly step by step; otherwise briefly explain what it is. Answer in the language of the text in the image."
        val e = extra.trim()
        return if (e.isEmpty()) base else base + (if (turkish) " Kullanıcının sorusu: " else " The user asks: ") + e
    }

    /** The Lens results page (google.com/search with the picture's session) made into the AI Mode answer for [q]; null for any other page. */
    fun toAi(url: String?, q: String): String? {
        val u = runCatching { Uri.parse(url ?: return null) }.getOrNull() ?: return null
        if (u.host?.contains("google.") != true || u.path != "/search" || u.getQueryParameter("vsrid") == null) return null
        if (u.getQueryParameter("udm") == "50" && u.getQueryParameter("q") == q) return null
        val b = u.buildUpon().clearQuery()
        u.queryParameterNames.filter { it != "udm" && it != "q" }.forEach { k -> u.getQueryParameters(k).forEach { v -> b.appendQueryParameter(k, v) } }
        return b.appendQueryParameter("udm", "50").appendQueryParameter("q", q).build().toString()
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
    var q by remember(bmp) { mutableStateOf(CtsImageAsk.prompt("", turkish)) }
    var aiTall by remember(bmp) { mutableStateOf(false) }
    // Lens-like tabs: everything (the AI folded on top), only the visual matches, only the web
    var tab by remember(bmp) { mutableStateOf(0) }
    var aiView by remember { mutableStateOf<WebView?>(null) }
    var lensView by remember { mutableStateOf<WebView?>(null) }
    var bingView by remember { mutableStateOf<WebView?>(null) }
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
    LaunchedEffect(bmp, again) {
        yx = null; yFailed = false; yPage = 0; yEnd = false
        val r = withContext(Dispatchers.IO) { CtsYandexMatches.page(bmp, 0, turkish) }
        if (r == null) { yFailed = true; yx = emptyList() } else { yx = r; yEnd = r.size < 10 }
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
    val useWeb = yFailed || yx?.isEmpty() == true
    LaunchedEffect(bmp) {
        if (!turkish) {
            val read = kotlinx.coroutines.withTimeoutOrNull(2500) { runCatching { com.umutk.pulse.ai.Ocr.read(ctx, bmp) }.getOrNull() }.orEmpty()
            if (read.isNotBlank() && CtsOwnData.isTurkish(read)) { turkish = true; q = CtsImageAsk.prompt(ask, true) }
        }
        val enc = withContext(Dispatchers.Default) { ImageSearchUploader.encode(bmp) }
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
    DisposableEffect(Unit) { onDispose { CtsSpeak.stop(); aiView?.destroy(); lensView?.destroy(); bingView?.destroy() } }
    // the Lens page the picture lands on is turned into the AI answer (once per question); a new question asks again with the same picture
    LaunchedEffect(aiView, q, page, CtsOpt.aiSource) {
        val w = aiView ?: return@LaunchedEffect
        // Pulse's own AI chosen (or Google refused for a while): the picture is not sent to Google at all
        if (!CtsOpt.googleAi()) return@LaunchedEffect
        val pg = page ?: return@LaunchedEffect
        val cur = w.url
        if (cur != null && cur.contains("vsrid=")) { CtsImageAsk.toAi(cur, q)?.let { w.loadUrl(it) } }
        else if (cur == null || !cur.startsWith("http")) w.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null)
        repeat(60) {
            delay(400)
            val to = CtsImageAsk.toAi(w.url, q)
            if (to != null) { w.loadUrl(to); return@LaunchedEffect }
            if (w.url?.contains("udm=50") == true) return@LaunchedEffect
        }
    }
    val lensMatches = rememberLensMatches(if (useWeb) lensView else null, key = again)
    val bingMatches = rememberLensMatches(if (useWeb) bingView else null, BING_JS, again)
    val matchesNow = if (!useWeb) yx else weaveMatches(lensMatches, if (bingPage == null) emptyList() else bingMatches)
    fun open(u: String) { onOpen?.invoke(u) ?: ctsOpenInBrowser(ctx, u) }
    val matches = matchesNow
    fun send() { if (ask.isNotBlank()) { q = CtsImageAsk.prompt(ask, turkish || CtsOwnData.isTurkish(ask)); aiTall = true; tab = 0 } }
    // a question typed on CTS's bottom line is asked about this picture at once
    LaunchedEffect(CtsAsk.pending) { val p = CtsAsk.pending; if (p.isNotBlank()) { CtsAsk.pending = ""; ask = p; if (CtsOwnData.isTurkish(p)) turkish = true; send() } }

    // a quick flick back to the top stops there: what is left of the fling never pulls the sheet down (it closed while the options were looked for);
    // a slow drag at the top still lowers and closes it
    val keepFling = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource) =
                if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput) available else androidx.compose.ui.geometry.Offset.Zero
            override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity) = available
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black).then(Modifier.nestedScroll(keepFling)).verticalScroll(rememberScrollState())) {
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            listOf(tr("All", "Tümü"), tr("Visual matches", "Görsel eşleşmeler"), tr("Web", "Web")).forEachIndexed { i, t ->
                Text(t, color = if (tab == i) Color.Black else ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (tab == i) link else card).border(1.dp, if (tab == i) link else line, RoundedCornerShape(16.dp)).clickable { tab = i }.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        // the AI answer (folded to a few lines until opened), in "All" only; its hidden page keeps working in every tab
        Column(Modifier.fillMaxWidth().then(if (tab == 0) Modifier.padding(horizontal = 12.dp) else Modifier.height(0.dp).clipToBounds()).clip(RoundedCornerShape(18.dp)).border(1.dp, line, RoundedCornerShape(18.dp)).animateContentSize()) {
            Row(Modifier.fillMaxWidth().clickable { aiTall = !aiTall }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CtsSparkle(Modifier.size(18.dp), true)
                Spacer(Modifier.width(8.dp))
                var srcMenu by remember { mutableStateOf(false) }
                Box(Modifier.weight(1f)) {
                    // the name is a menu only when another AI is switched on in the settings
                    val others = CtsOpt.extraAis()
                    Row(Modifier.clip(RoundedCornerShape(12.dp)).then(if (others.isNotEmpty()) Modifier.clickable { srcMenu = true } else Modifier).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(CtsWebAi.title(CtsOpt.aiSource), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (others.isNotEmpty()) { Spacer(Modifier.width(4.dp)); CIc("down", sub, 14.dp) }
                    }
                    androidx.compose.material3.DropdownMenu(srcMenu, { srcMenu = false }, containerColor = Color(0xFF111111),
                        border = androidx.compose.foundation.BorderStroke(1.dp, line), tonalElevation = 0.dp) {
                        listOf("google" to CtsWebAi.title("google")).forEach { (id, name) ->
                            androidx.compose.material3.DropdownMenuItem(
                                trailingIcon = { if (CtsOpt.aiSource == id) CIc("check", ink, 18.dp) },
                                text = { Text(name, color = ink) },
                                onClick = { CtsOpt.aiSource = id; CtsOpt.save(ctx); if (id == "google") CtsOpt.googleBlockedUntil = 0L; srcMenu = false },
                            )
                        }
                        // the same question (and picture) to another AI, in its app or on its page
                        androidx.compose.material3.HorizontalDivider(color = line)
                        CtsOpt.extraAis().forEach { t ->
                            androidx.compose.material3.DropdownMenuItem(
                                trailingIcon = { if (CtsOpt.aiSource == t.id) CIc("check", ink, 18.dp) },
                                text = { Text(t.name, color = ink) },
                                onClick = { CtsOpt.aiSource = t.id; CtsOpt.save(ctx); srcMenu = false },
                            )
                        }
                    }
                }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable {
                    val w = aiView ?: return@clickable
                    if (CtsSpeak.speaking) CtsSpeak.stop() else w.evaluateJavascript("(function(){var m=document.querySelector('main,#rcnt')||document.body;return m.innerText.slice(0,4000);})()") { raw ->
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
            // the answer page works unseen; its answer text is shown in Pulse's own letters (the page shows only when no text could be read)
            var retry by remember(q) { mutableStateOf(0) }
            // 1: the picture's answer was slow, so the question goes to another source: the AI asked in words (the text read from the picture
            // and what the visual matches are), which needs no upload and answers in a few seconds
            var alt by remember(q) { mutableStateOf(0) }
            val ans0 = rememberCtsAnswer(aiView, "img:" + q + "#" + retry + "#" + alt + "#" + CtsOpt.aiSource, q)
            // ChatGPT, DeepSeek or Gemini chosen: the question goes to its site unseen and its reply is shown here
            val webAns = rememberWebAiAnswer(CtsOpt.aiSource, q, retry)
            val ans = if (CtsWebAi.isWeb(CtsOpt.aiSource)) webAns else ans0
            // Google's page is never shown: only the text read from it, else Pulse's own answer
            Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
                AndroidView(factory = { c -> makeWeb(c).also { it.settings.blockNetworkImage = true; aiView = it } }, modifier = Modifier.fillMaxWidth().requiredHeight(760.dp).graphicsLayer { alpha = 0f })
            }
            val seen = matchesNow?.take(8)?.joinToString("\n") { it.title + " (" + it.host + ")" }.orEmpty()
            // the words read from the picture: when there are some, the picture sits beside the answer and the words the answer uses are lit on it
            val pictureWords by androidx.compose.runtime.produceState<List<com.umutk.pulse.ai.OcrWordBox>?>(null, bmp) {
                value = withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.ai.Ocr.words(ctx.applicationContext, bmp) }.getOrNull() }
            }
            val lit = remember(pictureWords, ans.text) { ctsLitWords(pictureWords, ans.text) }
            val ansNow by androidx.compose.runtime.rememberUpdatedState(ans)
            val wordsNow by androidx.compose.runtime.rememberUpdatedState(pictureWords)
            val matchesLatest by androidx.compose.runtime.rememberUpdatedState(matchesNow)
            LaunchedEffect(q, retry) {
                if (alt > 0 || !CtsOpt.googleAi()) return@LaunchedEffect
                // a few seconds for the picture's own answer; nothing yet: the other source
                delay(8000)
                repeat(10) {
                    if (ansNow.text.isNotEmpty()) return@LaunchedEffect
                    // the whole text read from the picture (the matches' titles are left out: the answer is about the photo itself)
                    val words = wordsNow?.joinToString(" ") { it.text }?.take(1500).orEmpty()
                    val titles = ""
                    if (words.isNotBlank()) {
                        val tr = turkish
                        val ctxLine = buildString {
                            // ask for the meaning, never the text back: a summary of what it says and what to do
                            append(if (tr) "\n\nBu metni tekrar yazma; ne anlama geldiğini kısaca açıkla ve ne yapmam gerektiğini söyle." else "\n\nDo not repeat the text; briefly explain what it means and what I should do.")
                            if (words.isNotBlank()) append(if (tr) "\n\nResimdeki yazı: " else "\n\nText in the picture: ").append(words)
                            if (titles.isNotBlank()) append(if (tr) "\n\nResim şunlara benziyor: " else "\n\nThe picture looks like: ").append(titles)
                        }
                        aiView?.loadUrl("https://www.google.com/search?udm=50&hl=" + (if (tr) "tr" else "en") + "&q=" + Uri.encode((q + ctxLine).take(1800)))
                        alt = 1
                        return@LaunchedEffect
                    }
                    delay(1500)
                }
            }
            // the picture is a small photo at the answer's top left (the answer's lines run beside it); no second big picture here
            val thumbBmp = remember(bmp) { bmp.asImageBitmap() }
            CtsAiBody(ans, q, pictureWords?.joinToString(" ") { it.text }?.take(2500)?.let { if (it.isBlank()) "" else (if (turkish) "Resimdeki yazının tamamı: " else "All the text in the picture: ") + it + "\n" }.orEmpty(), aiTall, thumbBmp) { retry++; aiView?.url?.let { u -> aiView?.loadUrl(u) } }
        }
        // what Lens finds for the same picture
        if (tab != 2) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CIc("image", sub, 18.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Visual matches", "Görsel eşleşmeler"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { lensView?.url?.takeIf { it.startsWith("http") }?.let { ctsOpenInBrowser(ctx, it) } }, contentAlignment = Alignment.Center) { CIc("globe", sub, 18.dp) }
        }
        // Lens works unseen too: its matches are read out and drawn as Pulse's own cards
        Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
            // only made when the light way found nothing; they fetch no pictures (the addresses are read, not drawn)
            val pg = page
            if (useWeb && pg != null) AndroidView(factory = { c -> makeWeb(c).also { lensView = it; it.settings.blockNetworkImage = true; it.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null) } },
                modifier = Modifier.fillMaxWidth().requiredHeight(900.dp).graphicsLayer { alpha = 0f })
            val bp = bingPage
            if (useWeb && bp != null) AndroidView(factory = { c -> makeWeb(c).also { bingView = it; it.settings.blockNetworkImage = true; it.loadDataWithBaseURL(bp.first, bp.second, "text/html", "utf-8", null) } },
                modifier = Modifier.fillMaxWidth().requiredHeight(900.dp).graphicsLayer { alpha = 0f })
        }
        if (tab == 2) Unit
        else if (matches == null) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), color = link, trackColor = line)
        else if (matches.isEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("No visual matches", "Görsel eşleşme yok"), color = sub, fontSize = 14.sp, modifier = Modifier.weight(1f))
            // the line may have been slow: the picture goes again
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(card).clickable { again++ }, contentAlignment = Alignment.Center) { CIc("redo", ink, 18.dp) }
        }
        else Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            // six at first (the visual matches tab shows all); the rest under More
            val shownM = if (tab == 1 || moreMatches) matches else matches.take(6)
            shownM.chunked(2).forEach { row ->
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    row.forEach { m ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(card).clickable { open(m.href) }) {
                            m.bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop) }
                                ?: coil.compose.AsyncImage(coil.request.ImageRequest.Builder(ctx).data(m.img).size(360).crossfade(false).build(), null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop)
                            Text(m.host, color = sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp))
                            // the page's own title: from the match when Lens gives one, else read from the page itself (never the bare address)
                            val title = rememberPageTitle(m.href, m.title)
                            Text(title.ifBlank { m.host }, color = ink, fontSize = 13.sp, maxLines = 2, lineHeight = 17.sp, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 10.dp))
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (tab != 1 && !moreMatches && matches.size > 6) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card).clickable { moreMatches = true }.padding(vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("More", "Daha fazla"), color = ink, fontSize = 14.sp); Spacer(Modifier.width(6.dp)); CIc("down", ink, 16.dp)
            }
            // the next page of matches, added under these
            if ((tab == 1 || moreMatches || matches.size <= 6) && !useWeb && !yEnd) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card).clickable { nextPage() }.padding(vertical = 10.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (yBusy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), color = ink, strokeWidth = 2.dp)
                else { Text(tr("Continue", "Devam et"), color = ink, fontSize = 14.sp); Spacer(Modifier.width(6.dp)); CIc("next", ink, 16.dp) }
            }
        }
        // the web about what the picture shows: the best match's title searched on Google, DuckDuckGo, Brave and Mojeek, woven together
        val about = matches?.firstOrNull { it.title.length > 3 }?.title
        if (about != null && tab != 1) {
            var web by remember(about) { mutableStateOf<CtsOwnData.Page?>(null) }
            LaunchedEffect(about) { web = runCatching { CtsOwnData.load(about) }.getOrNull() }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                CIc("globe", sub, 18.dp); Spacer(Modifier.width(8.dp))
                Text(tr("On the web", "Web'de"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            val hits = web?.hits.orEmpty().take(12)
            if (web == null) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), color = link, trackColor = line)
            hits.forEach { h ->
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
        Spacer(Modifier.height(24.dp))
    }
}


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
