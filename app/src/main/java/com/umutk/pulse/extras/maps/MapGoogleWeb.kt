package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

/**
 * A place's Google Maps page inside Pulse: a web view that nobody sees opens the place's own page (no key, no account), reads its stars,
 * hours, address, phone, photos and reviews (assets/map3d/gplace.js) and closes; the place sheet draws them in Pulse's look. The page
 * itself can be opened over the map too. What was read stays on the phone for a day.
 */
object MapGoogleWeb {
    class Review(val who: String, val face: String, val stars: Int, val ago: String, val text: String, val photos: List<String>)
    class Info(val j: JSONObject) {
        private fun s(k: String) = j.optString(k).trim()
        val name get() = s("name"); val rating get() = j.optDouble("rating", 0.0); val count get() = j.optInt("count"); val kind get() = s("kind")
        val address get() = s("address"); val floor get() = s("floor"); val phone get() = s("phone"); val web get() = s("web"); val order get() = s("order"); val menu get() = s("menuUrl"); val about get() = s("about")
        /** The pictures Google files under "Menu" (what people photographed of it), where the page shows them. */
        val menuPics: List<String> by lazy { val a = j.optJSONArray("menuPics"); (0 until (a?.length() ?: 0)).map { a!!.getString(it) } }
        /** "Open · closes 23:00": only while it is fresh, later the hours speak. */
        val status get() = if (System.currentTimeMillis() - j.optLong("at") < 20 * 60_000L) s("status") else ""
        val hours: List<Pair<String, String>> by lazy { j.optJSONArray("hours").rows { a -> a.optString(0) to a.optString(1).replace("\n", ", ") } }
        val photos: List<String> by lazy { val a = j.optJSONArray("album") ?: j.optJSONArray("photos"); (0 until (a?.length() ?: 0)).map { a!!.getString(it) } }
        val reviews: List<Review> by lazy { val a = j.optJSONArray("reviews"); (0 until (a?.length() ?: 0)).map { val r = a!!.getJSONObject(it); val p = r.optJSONArray("photos")
            Review(r.optString("who"), r.optString("face"), r.optInt("stars"), r.optString("ago"), r.optString("text"), (0 until (p?.length() ?: 0)).map { i -> p!!.getString(i) }) } }
        private fun <A> JSONArray?.rows(f: (JSONArray) -> A): List<A> = (0 until (this?.length() ?: 0)).mapNotNull { this!!.optJSONArray(it)?.let(f) }
    }

    /** What is known, by place: read by the sheet, filled step by step while the page is read. */
    private val known = mutableStateMapOf<String, Info>()
    private val missing = HashMap<String, Long>()
    private fun key(p: Place) = "%.5f,%.5f,%s".format(Locale.US, p.lat, p.lon, p.name)
    fun of(p: Place): Info? = known[key(p)]
    private fun file(c: Context, p: Place) = File(File(c.cacheDir, "gplace").apply { mkdirs() }, Integer.toHexString(key(p).hashCode()) + ".json")

    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/146.0.0.0 Safari/537.36"
    private fun lang() = if (tr("en", "tr") == "tr") "tr" else Locale.getDefault().language.ifBlank { "en" }
    private fun url(p: Place) = "https://www.google.com/maps/search/" + Uri.encode(p.name) + "/@%.6f,%.6f,17z?hl=%s".format(Locale.US, p.lat, p.lon, lang())
    /** A photo of Google's at a size of ours. */
    fun sized(u: String, w: Int) = u.replace(Regex("=[^=/]*$"), "") + "=w$w-h${w * 3 / 4}-k-no"

    @SuppressLint("SetJavaScriptEnabled")
    private fun web(c: Context, light: Boolean) = WebView(c).apply {
        layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT) // else pages that ask for the full height get none
        settings.javaScriptEnabled = true; settings.domStorageEnabled = true; settings.userAgentString = UA; settings.useWideViewPort = false; settings.loadWithOverviewMode = false
        settings.textZoom = 100; settings.cacheMode = WebSettings.LOAD_DEFAULT; settings.setSupportMultipleWindows(false)
        CookieManager.getInstance().apply { setAcceptCookie(true); setCookie("https://www.google.com", "SOCS=CAESHAgBEhIaAB; path=/; secure") }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url; val h = u.host.orEmpty()
                if (u.scheme.orEmpty().startsWith("http") && (h.endsWith("google.com") || h.endsWith("google.com.tr"))) return false
                if (!light && r.hasGesture()) runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return true
            }
            // the reader needs no map under the page: its tiles are left out
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? { val s = r.url.path.orEmpty()
                return if (light && (s.startsWith("/maps/vt") || s.startsWith("/vt") || s.startsWith("/kh"))) WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))) else null }
        }
    }
    private suspend fun WebView.js(code: String): String = suspendCancellableCoroutine { k -> runCatching { evaluateJavascript(code) { v -> if (k.isActive) k.resume(v ?: "null") } }.onFailure { if (k.isActive) k.resume("null") } }
    private suspend fun WebView.obj(code: String): Any? = runCatching { JSONTokener(js("JSON.stringify($code)")).nextValue() as? String }.getOrNull()?.let { runCatching { JSONTokener(it).nextValue() }.getOrNull() }

    /** Reads the page in [w]; each step is shown as soon as it is there. */
    private suspend fun read(c: Context, w: WebView, p: Place) {
        val code = c.assets.open("map3d/gplace.js").bufferedReader().use { it.readText() }
        fun q(t: String) = JSONObject.quote(t)
        w.loadUrl(url(p)); var open = false
        for (i in 0 until 36) { delay(550); w.js(code)
            val s = w.js("window.PG?(PG.place()&&PG.main()?'place':(PG.pick(${q(p.name)},${p.lat},${p.lon})?'picked':'wait')):'no'").trim('"')
            if (s == "place") { open = true; break } }
        if (!open) { missing[key(p)] = System.currentTimeMillis(); return }
        // the page of another branch far away is not this place
        (w.obj("PG.at()") as? JSONArray)?.let { a -> if (MapNav.meters(p.lat, p.lon, a.getDouble(0), a.getDouble(1)) > 450) { missing[key(p)] = System.currentTimeMillis(); return } }
        delay(900)
        var j = w.obj("PG.over()") as? JSONObject ?: return
        if (j.optDouble("rating", 0.0) == 0.0 && j.optString("address").isBlank()) { delay(1300); j = w.obj("PG.over()") as? JSONObject ?: j }
        j.put("at", System.currentTimeMillis()); known[key(p)] = Info(j)
        fun show(k: String, v: Any) { j = JSONObject(j.toString()).put(k, v); known[key(p)] = Info(j) }
        if (w.js("PG.go(/yorum|review/i)") == "true") {
            var got = JSONArray(); for (i in 0 until 4) { delay(1100); val r = w.obj("PG.reviews()") as? JSONArray ?: continue; w.js("PG.down()"); if (r.length() > got.length() || i == 1) { got = r; show("reviews", got) } }
            delay(300); (w.obj("PG.reviews()") as? JSONArray)?.takeIf { it.length() > 0 }?.let { show("reviews", it) }
            w.js("PG.go(/genel|overview/i)"); delay(900)
        }
        // the menu as people photographed it: its own tab on the place's page, where Google gives one
        if (w.js("PG.menuTab()") == "true") { delay(1600); w.js("PG.down()"); delay(900)
            (w.obj("PG.photos().filter(function(k){return (PG.first||[]).indexOf(k)<0})") as? JSONArray)?.takeIf { it.length() > 0 }?.let { show("menuPics", it) }
            w.js("PG.go(/genel|overview/i)"); delay(900) }
        if (w.js("PG.gallery()") == "true") { var n = 0; for (i in 0 until 4) { delay(1000); val a = w.obj("PG.album()") as? JSONArray ?: continue; if (a.length() > n) { n = a.length(); show("album", a) } else if (n > 0) break; w.js("PG.down()") }
            // or as a group of the gallery
            if ((j.optJSONArray("menuPics")?.length() ?: 0) == 0 && w.js("PG.menuTab()") == "true") { delay(1800); (w.obj("PG.album()") as? JSONArray)?.takeIf { it.length() > 0 }?.let { show("menuPics", it) } } }
        withContext(Dispatchers.IO) { runCatching { file(c, p).writeText(j.toString()) } }
    }

    /** The unseen reader; it is laid out at a phone's width behind a one-dot window and goes away when it has read the page. */
    @Composable
    fun Reader(p: Place) {
        val c = LocalContext.current; var w by remember(p) { mutableStateOf<WebView?>(null) }; var run by remember(p) { mutableStateOf(false) }
        LaunchedEffect(p) {
            if (p.name.isBlank() || of(p) != null || System.currentTimeMillis() - (missing[key(p)] ?: 0L) < 600_000L) return@LaunchedEffect
            val old = withContext(Dispatchers.IO) { runCatching { file(c, p).takeIf { it.exists() && System.currentTimeMillis() - it.lastModified() < 86_400_000L }?.let { JSONObject(it.readText()) } }.getOrNull() }
            if (old != null) { known[key(p)] = Info(old); return@LaunchedEffect }
            delay(350); run = true
        }
        if (!run) return
        androidx.compose.runtime.key(p) {
            Box(Modifier.size(1.dp).clipToBounds().alpha(.01f)) {
                AndroidView({ ctx -> web(ctx, true).also { w = it } }, Modifier.requiredSize(412.dp, 1500.dp), onRelease = { v -> v.stopLoading(); v.destroy() })
            }
            val v = w
            LaunchedEffect(v) { if (v != null) { try { read(c, v, p) } finally { run = false } } }
        }
    }

    // ---------------------------------------------------------------- the sheet

    private val STAR = Color(0xFFF2B705)
    private fun go(c: Context, i: Intent) = runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    @Composable
    fun Stars(v: Double, size: Int = 14) = Row(verticalAlignment = Alignment.CenterVertically) { for (i in 1..5) PIcon("star", if (v >= i - .3) STAR else STAR.copy(alpha = .25f), size.dp) }

    /** The place as Google Maps shows it: what it is, open or shut with the week's hours, address, phone, site, menu, photos and reviews. */
    @Composable
    fun Card(p: Place, d: Info, ink: Color, street: () -> Unit) {
        val c = LocalContext.current; val dim = ink.copy(alpha = .7f); val red = Color(0xFFE05A4E); val green = Color(0xFF2FA866)
        var tab by remember(p) { mutableStateOf(0) }; var week by remember(p) { mutableStateOf(false) }; var page by remember(p) { mutableStateOf<String?>(null) }
        var view by remember(p) { mutableStateOf<Pair<List<String>, Int>?>(null) }
        val food = Regex("restoran|kafe|kahve|lokanta|cafe|coffee|restaurant|bar|pastane|fırın|bakery|burger|pizza|döner|kebap|food|yemek|büfe", RegexOption.IGNORE_CASE).containsMatchIn(d.kind)
        val menu = d.menu.ifBlank { if (food) d.web else "" }
        @Composable fun Photo(u: String, m: Modifier, on: () -> Unit) = coil.compose.AsyncImage(sized(u, 500), null, m.clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = .08f)).clickable(onClick = on), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        @Composable fun Line(icon: String, text: String, sub: String = "", colour: Color = ink, end: String? = null, on: (() -> Unit)? = null) =
            Row(Modifier.fillMaxWidth().then(if (on != null) Modifier.clickable(onClick = on) else Modifier).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(icon, T.accent, 20.dp); Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Text(text, color = colour, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis); if (sub.isNotBlank()) Text(sub, color = dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                if (end != null) PIcon(end, dim, 16.dp)
            }
        Column {
            if (d.kind.isNotBlank()) Text(d.kind, color = dim, fontSize = 13.sp)
            PlaceLayout.load(c); var options by remember { mutableStateOf(false) }
            fun has(k: Char) = when (k) { 'o' -> true; 'h' -> d.hours.isNotEmpty() || d.status.isNotBlank(); 'm' -> menu.isNotBlank() || d.menuPics.isNotEmpty(); 'p' -> d.photos.isNotEmpty(); else -> d.reviews.isNotEmpty() || d.count > 0 }
            // the tabs as the person put them together (Place page settings); a part this place does not have is left out
            val tabs = PlaceLayout.groups.map { g -> g.filter { has(it) } }.filter { it.isNotEmpty() }
            val at = tab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) { if (tabs.size > 1) tabs.forEachIndexed { i, g ->
                    Column(Modifier.clickable { tab = i }.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(PlaceLayout.title(g), color = if (at == i) T.accent else dim, fontSize = 14.sp, fontWeight = FontWeight.Medium); Box(Modifier.padding(top = 6.dp).size(36.dp, 2.5.dp).clip(RoundedCornerShape(2.dp)).background(if (at == i) T.accent else Color.Transparent)) } } }
                Box(Modifier.size(36.dp).clip(CircleShape).clickable { options = true }, contentAlignment = Alignment.Center) { PIcon("settings", dim, 18.dp) }
            }
            if (options) PlaceLayout.Options { options = false }
            Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = .12f)))
            val shown = tabs.getOrNull(at).orEmpty()
            shown.forEach { part -> when (part) {
                'o' -> {
                    if (d.photos.isNotEmpty()) Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.photos.forEachIndexed { i, u -> Photo(u, Modifier.size(if (i == 0) 210.dp else 132.dp, 140.dp)) { view = d.photos to i } } }
                    if (d.about.isNotBlank()) Text(d.about.lines().first(), color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (d.address.isNotBlank()) Line("location", d.address, d.floor) { go(c, Intent(Intent.ACTION_VIEW, Uri.parse("geo:${p.lat},${p.lon}?q=" + Uri.encode(d.name + ", " + d.address)))) }
                    if (d.phone.isNotBlank()) Line("phone", d.phone) { go(c, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + d.phone.filter { it.isDigit() || it == '+' }))) }
                    if (d.web.startsWith("http")) Line("globe", Uri.parse(d.web).host.orEmpty().removePrefix("www.")) { page = d.web }
                    // a taste of the reviews when they are not on this page
                    if ('r' !in shown) d.reviews.take(2).forEach { ReviewRow(it, ink, 4) { l, i -> view = l to i } }
                }
                'h' -> {
                    if (d.hours.isNotEmpty() || d.status.isNotBlank()) {
                        val st = d.status; val shut = Regex("^(kapalı|closed|geçici|kalıcı)", RegexOption.IGNORE_CASE).containsMatchIn(st); val today = today(d.hours)
                        Line("clock", st.ifBlank { today }, if (st.isNotBlank()) today else "", if (st.isBlank()) ink else if (shut) red else green, if (d.hours.size > 1) (if (week) "up" else "down") else null) { week = !week }
                        if (week) Column(Modifier.padding(start = 34.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { d.hours.forEach { (a, b) -> Row(Modifier.fillMaxWidth()) { Text(a, color = ink, fontSize = 13.sp, modifier = Modifier.width(110.dp)); Text(b, color = ink, fontSize = 13.sp) } } }
                    }
                }
                'm' -> Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    d.menuPics.chunked(3).forEachIndexed { r, row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEachIndexed { i, u -> Photo(u, Modifier.weight(1f).aspectRatio(.75f)) { view = d.menuPics to r * 3 + i } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } }
                    if (menu.isNotBlank()) Line("globe", tr("Website", "Web sitesi"), Uri.parse(menu).host.orEmpty().removePrefix("www.")) { page = menu }
                }
                'r' -> { Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text("%.1f".format(d.rating), color = ink, fontSize = 34.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.width(12.dp)); Column { Stars(d.rating, 18); if (d.count > 0) Text("%,d".format(d.count), color = dim, fontSize = 12.sp) } }
                    d.reviews.forEach { ReviewRow(it, ink, if (shown == "r") 30 else 6) { l, i -> view = l to i } } }
                // the strip on top already has the photos: the grid only where they have their own tab
                'p' -> if (shown == "p") Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { d.photos.chunked(3).forEachIndexed { r, row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { i, u -> Photo(u, Modifier.weight(1f).aspectRatio(1f)) { view = d.photos to r * 3 + i } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } } }
            } }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                @Composable fun Big(icon: String?, text: String, on: () -> Unit) = Row(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).background(ink.copy(alpha = .09f)).clickable(onClick = on), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (icon == null) MapGlyph("street", T.accent, 18.dp) else PIcon(icon, T.accent, 18.dp); Spacer(Modifier.width(8.dp)); Text(text, color = ink, fontSize = 13.sp, maxLines = 1) }
                Big(null, tr("Street View", "Sokak görünümü"), street); Big("globe", "Google") { page = url(p) }
            }
        }
        view?.let { (l, i) -> PhotoViewer(l.map { sized(it, 500) }, l.map { sized(it, 1600) }, i) { view = null } }
        page?.let { u -> Page(u) { page = null } }
    }

    @Composable
    private fun ReviewRow(r: Review, ink: Color, lines: Int, open: (List<String>, Int) -> Unit) {
        var all by remember(r) { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().clickable { all = !all }.padding(vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(ink.copy(alpha = .12f)), contentAlignment = Alignment.Center) { Text(r.who.take(1).uppercase(), color = ink, fontSize = 14.sp); if (r.face.startsWith("http")) coil.compose.AsyncImage(r.face, null, Modifier.fillMaxSize()) }
                Column(Modifier.padding(start = 10.dp)) { Text(r.who, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Row(verticalAlignment = Alignment.CenterVertically) { Stars(r.stars.toDouble(), 12); Text("  " + r.ago, color = ink.copy(alpha = .6f), fontSize = 11.sp) } }
            }
            if (r.text.isNotBlank()) Text(r.text, color = ink.copy(alpha = .85f), fontSize = 13.sp, maxLines = if (all) 200 else lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            if (r.photos.isNotEmpty()) Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.photos.forEachIndexed { i, u ->
                coil.compose.AsyncImage(sized(u, 300), null, Modifier.size(84.dp).clip(RoundedCornerShape(8.dp)).clickable { open(r.photos, i) }, contentScale = androidx.compose.ui.layout.ContentScale.Crop) } }
        }
    }

    private fun today(h: List<Pair<String, String>>): String {
        val i = Calendar.getInstance(); val names = listOf(Locale(lang()), Locale.ENGLISH).map { java.text.SimpleDateFormat("EEEE", it).format(i.time).lowercase(it) }
        return h.firstOrNull { d -> names.any { d.first.lowercase(Locale(lang())).startsWith(it) } }?.let { it.first + "  " + it.second } ?: h.firstOrNull()?.let { it.first + "  " + it.second }.orEmpty()
    }

    /** A page over the map, closed with the cross or back: Google's own page of the place (without its bars), a menu or the place's site. */
    @Composable
    fun Page(u: String, close: () -> Unit) = Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val google = u.startsWith("https://www.google.com/maps"); var view by remember { mutableStateOf<WebView?>(null) }; var ready by remember { mutableStateOf(false) }
        androidx.activity.compose.BackHandler { val v = view; if (v != null && v.canGoBack()) v.goBack() else close() }
        Box(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding()) {
            AndroidView({ c -> web(c, false).apply {
                if (!google) { settings.userAgentString = WebSettings.getDefaultUserAgent(c); settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                    webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http")
                        override fun onPageFinished(v: WebView, url: String?) { ready = true } } }
                else { val inner = webViewClient; webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = inner.shouldOverrideUrlLoading(v, r)
                    override fun onPageFinished(v: WebView, url: String?) { v.evaluateJavascript(CLEAN, null); ready = true }
                    override fun doUpdateVisitedHistory(v: WebView, url: String?, again: Boolean) { v.evaluateJavascript(CLEAN, null) } } }
                loadUrl(u); view = this } }, Modifier.fillMaxSize(), onRelease = { it.stopLoading(); it.destroy() })
            if (!ready) Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = Color.White) }
            Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(40.dp).clip(CircleShape).background(Color(0xCC000000)).clickable(onClick = close), contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) }
        }
    }
    /** Google's own search bar, sign-in button and footer stand over the place's page on a phone: gone. */
    private const val CLEAN = "(function(){if(document.getElementById('pgc'))return;var s=document.createElement('style');s.id='pgc';s.textContent='#omnibox-container,#gb,#gbwa,.scene-footer-container,#minimap,.app-viewcard-strip,#searchbox,.gb_T{display:none!important}';document.head.appendChild(s)})()"
}
