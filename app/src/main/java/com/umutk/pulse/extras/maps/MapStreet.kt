package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.umutk.pulse.PIcon
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

/**
 * The street as it looks from the ground, over the map: Google's Street View through its public Maps URL (no key; the panorama
 * nearest the point, with the street names on it), the same streets as a game (StreetGame), or Mapillary's open street photos. Inside the map, closed with the cross or back.
 */
object MapStreet {
    /** Google Maps' own Street View at the point (the app, no web page): false when the phone has no Google Maps, then the view below stands in. */
    fun openApp(c: android.content.Context, lat: Double, lon: Double): Boolean = runCatching {
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("google.streetview:cbll=%.6f,%.6f".format(java.util.Locale.US, lat, lon)))
            .setPackage("com.google.android.apps.maps").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(i); true
    }.getOrDefault(false)
    fun mapillary(lat: Double, lon: Double) = "https://www.mapillary.com/app/?lat=%.6f&lng=%.6f&z=18&focus=map".format(java.util.Locale.US, lat, lon)

    /** The little person while it is carried: where it is, on the whole screen. */
    private var held by mutableStateOf<Offset?>(null)

    /** The little person on the map's buttons: a finger takes it along at once and it lands on the street where it is let go; a mere touch asks which picture of the street it opens (Google, the game, and Mapillary when it is switched on; the one in use stands in its corner), and brought back to its button nothing opens. */
    @Composable
    fun Person(glass: Color, shape: androidx.compose.ui.graphics.Shape, ink: Color, map: org.maplibre.android.maps.MapLibreMap?, drop: (Pair<Double, Double>) -> Unit) {
        val root = remember { arrayOf(Offset.Zero) }; val m by androidx.compose.runtime.rememberUpdatedState(map); val put by androidx.compose.runtime.rememberUpdatedState(drop)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current; val hop = remember { androidx.compose.animation.core.Animatable(0f) }; val scope = androidx.compose.runtime.rememberCoroutineScope()
        val away by remember { androidx.compose.runtime.derivedStateOf { held != null } }
        val c0 = androidx.compose.ui.platform.LocalContext.current; val src = StreetPick.shown(c0); var asks by remember { mutableStateOf(false) }
        // back from the street, where another source may have been picked
        val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
        androidx.compose.runtime.DisposableEffect(life) { val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) StreetPick.look(c0) }; life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) } }
        Box(Modifier.size(46.dp).onGloballyPositioned { root[0] = it.positionInRoot() }.clip(shape).background(glass)
            .pointerInput(Unit) { awaitEachGesture {
                val first = awaitFirstDown(); first.consume(); val slop = 5.dp.toPx(); var at = first.position; var taken = false; var up = false; var far = 0f
                while (true) { val c = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break; at = c.position; far = maxOf(far, (at - first.position).getDistance()); if (!c.pressed) { c.consume(); up = true; break }
                    if (!taken && (at - first.position).getDistance() > slop) { taken = true; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); m?.let { q -> cover(q, true) } }
                    if (taken) held = root[0] + at; c.consume() }
                held = null; if (taken) m?.let { q -> cover(q, false)
                    val home = at.x > -size.width * .5f && at.x < size.width * 1.5f && at.y > -size.height * .5f && at.y < size.height * 1.5f
                    if (up && !home) { val f = root[0] + at - base; val l = q.projection.fromScreenLocation(android.graphics.PointF(f.x, f.y)); put(l.latitude to l.longitude) } }
                // (a finger that trembled a little on the button meant to touch it, not to take the person along)
                if (up && (!taken || far < 16.dp.toPx())) { asks = true; scope.launch { hop.animateTo(1f, androidx.compose.animation.core.tween(130)); hop.animateTo(0f, androidx.compose.animation.core.spring(.45f, 500f)) } } } }, contentAlignment = Alignment.Center) { if (away) PIcon("close", ink, 19.dp) else Box(Modifier.graphicsLayer { translationX = -4.dp.toPx(); translationY = -hop.value * 9.dp.toPx() }) { Figure(30.dp) }
            if (asks) StreetPick.Menu(src, ink, shape, { StreetPick.set(c0, it); asks = false }) { asks = false }
            // which street view it opens: Google's, our own streets as a game, or Mapillary
            if (!away) { val dark = ink.luminance() > .5f; val face = if (dark) Color.Black else Color.White
                Box(Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 5.dp).size(17.dp).background(face, androidx.compose.foundation.shape.CircleShape).border(1.dp, ink.copy(alpha = .55f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) { MapGlyph(StreetPick.glyph(src), ink, 11.dp) } } }
    }
    /** Where the map starts on the screen. */
    private var base = Offset.Zero

    /** The person in the air over the map, its feet at the finger. Only its place changes while it moves, so it is never behind. */
    @Composable
    fun Carried(map: org.maplibre.android.maps.MapLibreMap?) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { base = it.positionInRoot() }) {
            val on by remember { androidx.compose.runtime.derivedStateOf { held != null } }; if (!on || map == null) return@Box
            Box(Modifier.size(64.dp).graphicsLayer { val at = held ?: return@graphicsLayer; translationX = at.x - base.x - 32.dp.toPx(); translationY = at.y - base.y - 58.dp.toPx() }) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val f = Offset(size.width / 2, 58.dp.toPx()); drawOval(Color(0x55000000), f - Offset(14.dp.toPx(), 5.dp.toPx()), androidx.compose.ui.geometry.Size(28.dp.toPx(), 10.dp.toPx())); drawOval(Color(0xFF1A73E8), f - Offset(6.dp.toPx(), 2.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 4.dp.toPx())) }
                Box(Modifier.align(Alignment.TopCenter)) { Figure(58.dp, true) } }
        }
    }
    /** The yellow person; [hang] when it is carried. */
    @Composable
    private fun Figure(size: androidx.compose.ui.unit.Dp, hang: Boolean = false) = androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f; val y = Color(0xFFFBBC04); val dark = Color(0xFFE09A00)
        fun part(x0: Float, y0: Float, x1: Float, y1: Float, w: Float, c: Color = y) = drawLine(c, Offset(x0 * u, y0 * u), Offset(x1 * u, y1 * u), w * u, androidx.compose.ui.graphics.StrokeCap.Round)
        if (hang) { part(8.8f, 9.5f, 5.2f, 6.2f, 2.3f, dark); part(15.2f, 9.5f, 18.8f, 6.2f, 2.3f, dark); part(10.6f, 15f, 9.2f, 21.5f, 2.9f, dark); part(13.4f, 15f, 15.4f, 21f, 2.9f, dark) }
        else { part(8.3f, 9.6f, 7.4f, 14.6f, 2.3f, dark); part(15.7f, 9.6f, 16.6f, 14.6f, 2.3f, dark); part(10.6f, 15f, 10.6f, 21.6f, 3f, dark); part(13.4f, 15f, 13.4f, 21.6f, 3f, dark) }
        drawRoundRect(y, Offset(8f * u, 8f * u), androidx.compose.ui.geometry.Size(8f * u, 8.6f * u), androidx.compose.ui.geometry.CornerRadius(3f * u)); drawCircle(y, 3.3f * u, Offset(12f * u, 4.4f * u)); drawCircle(dark, 3.3f * u, Offset(12f * u, 4.4f * u), style = androidx.compose.ui.graphics.drawscope.Stroke(.5f * u))
    }
    /** The streets that have pictures, drawn blue on the map while the person is carried. */
    private fun cover(m: org.maplibre.android.maps.MapLibreMap, on: Boolean) { val st = m.style ?: return; runCatching {
        if (on && st.getSource("sv-lines") == null) {
            st.addSource(org.maplibre.android.style.sources.RasterSource("sv-lines", org.maplibre.android.style.sources.TileSet("2.2.0", "https://mts0.google.com/vt?hl=en&lyrs=svv%7Ccb_client:apiv3&style=40,18&x={x}&y={y}&z={z}", "https://mts1.google.com/vt?hl=en&lyrs=svv%7Ccb_client:apiv3&style=40,18&x={x}&y={y}&z={z}"), 256))
            st.addLayer(org.maplibre.android.style.layers.RasterLayer("sv-lines", "sv-lines"))
        } else if (!on) { st.removeLayer("sv-lines"); st.removeSource("sv-lines") } } }

    /** Google's panorama in a frame that fills the view (no key): only the street itself, so no web page stands over it. */
    private fun frame(src: String) = "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><style>html,body,iframe{margin:0;border:0;width:100%;height:100%;background:#000;overflow:hidden}</style>" +
        "<iframe allow='accelerometer; gyroscope; fullscreen' src='$src'></iframe>"
    private fun hl() = com.umutk.pulse.tr("en", "tr")
    /** The ways to the same street, in order: the embedded panorama itself, its older address (which leads to it), then Google Maps' own page. */
    private const val WAYS = 3
    /** How long each way may take before the next one is tried. */
    private val LIMIT = longArrayOf(14_000, 14_000, 22_000)
    private fun load(w: WebView, way: Int, at: Spot) {
        val here = "%.6f,%.6f".format(java.util.Locale.US, at.lat, at.lon)
        // Google Maps' page asks a phone to open its app first; a computer gets the street at once
        w.settings.userAgentString = if (way == 2) DESK else null
        when (way) {
            0 -> w.loadDataWithBaseURL("https://maps.google.com/", frame("https://www.google.com/maps/embed?origin=mfe&hl=${hl()}&pb=!6m7!1m6!2m2!1d%.6f!2d%.6f!3f%d!4f0!5f1".format(java.util.Locale.US, at.lat, at.lon, at.heading)), "text/html", "utf-8", null)
            1 -> w.loadDataWithBaseURL("https://maps.google.com/", frame("https://maps.google.com/maps?q=&layer=c&cbll=$here&cbp=11,${at.heading},0,0,0&hl=${hl()}&output=svembed"), "text/html", "utf-8", null)
            else -> w.loadUrl("https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=$here&heading=${at.heading}&hl=${hl()}")
        }
    }
    private const val DESK = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36"

    /** Where the panorama is asked for, and which way it looks. */
    private class Spot(val lat: Double, val lon: Double, val heading: Int)

    /**
     * Google's frame only shows a panorama when the point is a few metres from one (a shop set back from the road came up empty):
     * the nearest covered street is read off the same blue lines the map draws, and the view looks back at the point.
     * Null when no street near by has pictures; the point itself when the lines cannot be read.
     */
    private suspend fun nearest(lat: Double, lon: Double): Spot? {
        val near = look(lat, lon, 17)
        // nothing within about 170 m: the same look four times as wide
        return if (near.first != null || !near.second) near.first ?: Spot(lat, lon, 0) else look(lat, lon, 15).first
    }

    /** The nearest blue point in the coverage pictures round a place at one zoom, and whether any picture could be read. All are read at once. */
    private suspend fun look(lat: Double, lon: Double, z: Int): Pair<Spot?, Boolean> = kotlinx.coroutines.coroutineScope {
        val n = 256.0 * (1 shl z); val sn = Math.sin(Math.toRadians(lat)); val reach = 190.0
        val px = (lon + 180) / 360 * n; val py = (0.5 - Math.log((1 + sn) / (1 - sn)) / (4 * Math.PI)) * n
        val tiles = (((px - reach) / 256).toInt()..((px + reach) / 256).toInt()).flatMap { x -> (((py - reach) / 256).toInt()..((py + reach) / 256).toInt()).map { x to it } }
        val got = tiles.map { (tx, ty) -> async(kotlinx.coroutines.Dispatchers.IO) { runCatching {
            val c = java.net.URL("https://mts${(tx + ty) and 1}.google.com/vt?hl=en&lyrs=svv%7Ccb_client:apiv3&style=40,18&x=$tx&y=$ty&z=$z").openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 3000; c.readTimeout = 3500
            val bmp = try { c.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } } finally { c.disconnect() }
            val w = bmp.width; val dots = IntArray(w * bmp.height); bmp.getPixels(dots, 0, w, 0, 0, w, bmp.height); val k = 256.0 / w; bmp.recycle()
            var best = reach * reach; var bx = 0.0; var by = 0.0
            for (i in dots.indices) { if ((dots[i] ushr 24) <= 100) continue
                val gx = tx * 256 + (i % w) * k; val gy = ty * 256 + (i / w) * k; val d = (gx - px) * (gx - px) + (gy - py) * (gy - py)
                if (d < best) { best = d; bx = gx; by = gy } }
            doubleArrayOf(best, bx, by)
        }.getOrNull() } }.awaitAll().filterNotNull()
        val b = got.minByOrNull { it[0] }?.takeIf { it[1] != 0.0 } ?: return@coroutineScope null to got.isNotEmpty()
        val heading = if (b[0] < 9) 0 else ((Math.toDegrees(Math.atan2(px - b[1], b[2] - py)) + 360) % 360).toInt()
        Spot(Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * b[2] / n)))), b[1] / n * 360 - 180, heading) to true
    }

    /** The panorama's page can say two things: the street it stands in, and that its picture is there. */
    /** Where a Google Maps address stands and which way it looks (north when it does not say): "@41.03,28.98,3a,75y,120h", or "cbll=" and "cbp=". */
    private fun placeOf(u: String): Spot? = runCatching { val t = android.net.Uri.decode(u)
        Regex("@(-?\\d+\\.\\d+),(-?\\d+\\.\\d+),\\d+a(?:,[\\d.]+y)?(?:,(-?[\\d.]+)h)?").find(t)?.let { m -> Spot(m.groupValues[1].toDouble(), m.groupValues[2].toDouble(), (m.groupValues[3].toFloatOrNull() ?: 0f).toInt()) }
            ?: Regex("cbll=(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").find(t)?.let { m -> Spot(m.groupValues[1].toDouble(), m.groupValues[2].toDouble(), Regex("cbp=[\\d.]*,(-?[\\d.]+)").find(t)?.groupValues?.get(1)?.toFloatOrNull()?.toInt() ?: 0) } }.getOrNull()

    private class Teller(val on: (String) -> Unit, val there: () -> Unit, val at: (String) -> Unit) {
        @android.webkit.JavascriptInterface fun place(u: String?) = at(u.orEmpty().take(600))
        @android.webkit.JavascriptInterface fun road(t: String?) = on(t.orEmpty().take(80))
        @android.webkit.JavascriptInterface fun ready() = there()
    }
    private const val BARE = "(function(){if(top===self)return;setInterval(function(){if(!document.getElementById('pgs')&&document.head){var s=document.createElement('style');s.id='pgs';" +
        "s.textContent='.gm-iv-address{opacity:0!important;pointer-events:none!important}.gm-bundled-control,.gm-compass,.gm-iv-back,.gm-fullscreen-control,.gm-style-cc button{display:none!important}';document.head.appendChild(s)}" +
        "var a=document.querySelector('.gm-iv-address');if(a&&!window.__k&&innerHeight>50&&document.querySelector('canvas')){window.__k=1;try{PulseStreet.ready()}catch(e){}}var t=a?(a.innerText||a.textContent||'').trim().split(/\\n|\\s{3,}/).map(function(x){return x.trim()}).filter(Boolean):[];" +
        "var r=t[0]||'';if(r&&r!==window.__r){window.__r=r;try{PulseStreet.road(r)}catch(e){}}" +
        // the picture's own link to Google Maps says where it stands and which way it looks: for the small map
        "var l=document.querySelectorAll('a[href]');for(var i=0;i<l.length;i++){var h=l[i].href;if(/@-?[0-9.]+,-?[0-9.]+,[0-9]+a|cbll=/.test(h)){if(h!==window.__h){window.__h=h;try{PulseStreet.place(h)}catch(e){}}break}}},600)})()"

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun View(at: Pair<Double, Double>, close: () -> Unit) {
        val c = androidx.compose.ui.platform.LocalContext.current
        // Google's panorama first; the choice is kept
        var src by remember(at) { mutableStateOf(StreetPick.get(c)) }
        // what the view was last asked to show, so it loads once per choice
        var way by remember(at, src) { androidx.compose.runtime.mutableIntStateOf(0) }
        val key = "$src ${at.first} ${at.second} $way"
        var road by remember(at, src) { mutableStateOf("") }
        var spot by remember(at) { mutableStateOf<Spot?>(null) }; var looked by remember(at) { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(at, src) { if (src == "google" && !looked) { spot = nearest(at.first, at.second); looked = true } }
        // where one has walked to since, and which way one looks
        var now by remember(at) { mutableStateOf<Spot?>(null) }
        // Google's own page: the only place where Google lets the pictures of earlier years be chosen ("See more dates"); it has its small map of its own
        val years = src == "google" && way == 2
        // the way whose picture is there; until it is the one asked for, a wheel stands over the black. Google's outer page is "finished" long before
        // the street in it is drawn, so the panorama itself says when it is there; one that stays silent is asked for another way, and after the
        // last way the view says so (it stood black for ever before)
        var shown by remember(at) { mutableStateOf("") }
        val told = remember { androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT) }
        var gone by remember { androidx.compose.runtime.mutableIntStateOf(0) }   // the web engine died (the phone needed the memory): a new view takes its place
        androidx.compose.runtime.LaunchedEffect(key, spot) {
            if (src != "google" || spot == null || way >= WAYS) return@LaunchedEffect
            kotlinx.coroutines.delay(LIMIT[way]); if (shown != key) way++
        }
        // over everything the map draws (the search bar and the bus lines stood on top of the street)
        Box(Modifier.fillMaxSize().zIndex(30f).background(Color.Black)) {
            if (src == "game") StreetGame.View(at) { id -> if (id == "open") openApp(c, at.first, at.second) else { src = id; StreetPick.set(c, id) } } else androidx.compose.runtime.key(gone, src, at) { AndroidView({ ctx ->
                WebView(ctx).apply {
                    // without a size of its own the web view lays pages out with no height at all: Google's frame (100% high) stood black and Mapillary never came
                    layoutParams = android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    // Google's own boxes over the picture go (its name and terms stay); the address is told to the bar above
                    addJavascriptInterface(Teller({ t -> post { road = t } }, { post { shown = tag as? String ?: "" } }, { u -> post { placeOf(u)?.let { now = it } } }), "PulseStreet")
                    if (told) androidx.webkit.WebViewCompat.addDocumentStartJavaScript(this, BARE, setOf("https://www.google.com", "https://maps.google.com"))
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                    webChromeClient = WebChromeClient()
                    // Google opens its own app for some links: everything stays in this view, and other apps' links are left alone
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http")
                        override fun onPageFinished(v: WebView, url: String?) { val k = v.tag as? String ?: return; if (!told || k.startsWith("mapillary") || k.endsWith(" 2")) shown = k }
                        // (its address follows every step and turn)
                        override fun doUpdateVisitedHistory(v: WebView, url: String?, again: Boolean) { url?.let { placeOf(it) }?.let { now = it } }
                        override fun onReceivedError(v: WebView, r: WebResourceRequest, e: android.webkit.WebResourceError) { if (r.isForMainFrame && src == "google" && way < WAYS) way++ }
                        override fun onRenderProcessGone(v: WebView, d: android.webkit.RenderProcessGoneDetail?): Boolean { shown = ""; gone++; return true }
                    }
                }
            }, Modifier.fillMaxSize(), onRelease = { it.destroy() }, update = { w ->
                val to = spot
                if (w.tag != key && (src != "google" || (to != null && way < WAYS))) {
                    w.tag = key
                    if (src == "google" && to != null) load(w, way, now ?: to) else { w.settings.userAgentString = null; w.loadUrl(mapillary(at.first, at.second)) }
                }
            }) }
            val bare = src == "google" && looked && spot == null
            val stuck = src == "google" && way >= WAYS
            if (src != "game" && !bare && !stuck && shown != key) Box(Modifier.fillMaxSize().background(Color.Black))
            if (src != "game" && !bare && !stuck && shown != key) androidx.compose.material3.CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            if (bare) Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { Text(com.umutk.pulse.tr("No Street View here", "Burada Sokak Görünümü yok"), color = Color.White, fontSize = 14.sp) }
            if (stuck) Row(Modifier.fillMaxSize().background(Color.Black), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(com.umutk.pulse.tr("Street View did not load", "Sokak Görünümü yüklenemedi"), color = Color.White, fontSize = 14.sp)
                Box(Modifier.padding(start = 10.dp).size(46.dp).clip(RoundedCornerShape(23.dp)).background(Color(0xFF24262B)).clickable { shown = ""; way = 0 }, contentAlignment = Alignment.Center) { PIcon("refresh", Color.White, 20.dp) }
            }
            val stands = now ?: spot
            if (src == "google" && !years && !bare && !stuck && stands != null) StreetMini(stands.lat, stands.lon, stands.heading.toFloat(), Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 12.dp, top = 10.dp))
            if (src == "google" && !years && road.isNotBlank()) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(start = 150.dp, end = 66.dp, top = 12.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xE6000000)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PIcon("location", Color.White, 18.dp); Text(road, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            // the way out, in the very top right corner (the game's own buttons sit under it)
            val clear = src != "game" || !StreetGame.covered
            if (clear) Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 10.dp).size(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xD9101214)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(22.dp)).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) }
            // Google's page has its dates and its small map at the foot: only the way back to the plain picture stands over it, under the cross
            if (years) Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 12.dp, top = 62.dp).size(44.dp).clip(RoundedCornerShape(22.dp)).background(Color.White).clickable { shown = ""; way = 0 }, contentAlignment = Alignment.Center) { PIcon("clock", Color.Black, 20.dp) }
            // one bar at the bottom: the three pictures of the street, the Google Maps app (in the game they are on its telephone)
            if ((src != "game" || StreetGame.broken) && !years) Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xD9101214)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(28.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(Triple("game", com.umutk.pulse.tr("Game", "Oyun"), "game"), Triple("google", "Street View", "google"), Triple("mapillary", "Mapillary", "street")).filter { it.first in StreetPick.ids(c) }.forEach { (id, n, glyph) ->
                    val on = src == id
                    Row(Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).background(if (on) Color.White else Color.Transparent).clickable { src = id; StreetPick.set(c, id) }.animateContentSize().padding(horizontal = if (on) 15.dp else 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MapGlyph(glyph, if (on) Color.Black else Color.White, 21.dp)
                        if (on) Text(n, color = Color.Black, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Box(Modifier.size(1.dp, 22.dp).background(Color(0x33FFFFFF)))
                // the pictures of earlier years
                if (src == "google" && !bare) Row(Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).clickable { shown = ""; way = 2 }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PIcon("clock", Color.White, 20.dp); Text(com.umutk.pulse.tr("Years", "Yıllar"), color = Color.White, fontSize = 14.sp, maxLines = 1) }
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).clickable { openApp(c, now?.lat ?: at.first, now?.lon ?: at.second) }, contentAlignment = Alignment.Center) { PIcon("open", Color.White, 20.dp) }
            }
        }
    }
}
