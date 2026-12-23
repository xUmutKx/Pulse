package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.umutk.pulse.PIcon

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
    fun mapillary(lat: Double, lon: Double) = "https://www.mapillary.com/app/?lat=%.6f&lng=%.6f&z=18&focus=photo".format(java.util.Locale.US, lat, lon)

    /** The little person while it is carried: where it is, on the whole screen. */
    private var held by mutableStateOf<Offset?>(null)

    /** The little person on the map's buttons: held and moved it leaves its button and lands on the street under it. */
    @Composable
    fun Person(glass: Color, shape: androidx.compose.ui.graphics.Shape, ink: Color, map: org.maplibre.android.maps.MapLibreMap?, drop: (Pair<Double, Double>) -> Unit, tap: () -> Unit) {
        var root by remember { mutableStateOf(Offset.Zero) }; val m by androidx.compose.runtime.rememberUpdatedState(map); val put by androidx.compose.runtime.rememberUpdatedState(drop); val touch by androidx.compose.runtime.rememberUpdatedState(tap)
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Box(Modifier.size(46.dp).onGloballyPositioned { root = it.positionInRoot() }.clip(shape).background(glass)
            .pointerInput(Unit) { detectTapGestures { touch() } }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(onDragStart = { held = root + it; haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); m?.let { q -> cover(q, true) } },
                    onDragEnd = { val at = held; held = null; m?.let { q -> cover(q, false); if (at != null) { val f = at - base - Offset(0f, LIFT * density); val l = q.projection.fromScreenLocation(android.graphics.PointF(f.x, f.y)); put(l.latitude to l.longitude) } } },
                    onDragCancel = { held = null; m?.let { q -> cover(q, false) } }) { c, d -> c.consume(); held = held?.plus(d) }
            }, contentAlignment = Alignment.Center) { if (held == null) Figure(30.dp) }
    }
    private const val LIFT = 34f
    /** Where the map starts on the screen. */
    private var base = Offset.Zero

    /** The person in the air over the map, its feet's place marked on the ground. */
    @Composable
    fun Carried(map: org.maplibre.android.maps.MapLibreMap?) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { base = it.positionInRoot() }) {
            val at = held ?: return@Box; if (map == null) return@Box
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val f = at - base - Offset(0f, LIFT.dp.toPx()); drawOval(Color(0x55000000), f - Offset(12.dp.toPx(), 5.dp.toPx()), androidx.compose.ui.geometry.Size(24.dp.toPx(), 10.dp.toPx())); drawOval(Color(0xFF1A73E8), f - Offset(5.dp.toPx(), 2.dp.toPx()), androidx.compose.ui.geometry.Size(10.dp.toPx(), 4.dp.toPx())) }
            Box(Modifier.offset { androidx.compose.ui.unit.IntOffset((at.x - base.x - 22.dp.toPx()).toInt(), (at.y - base.y - (LIFT + 52).dp.toPx()).toInt()) }) { Figure(44.dp, true) }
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

    /** Google's embedded panorama (no key): only the street itself, inside a frame that fills the view, so no web page stands over it. */
    private fun pano(at: Spot) = "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><style>html,body,iframe{margin:0;border:0;width:100%;height:100%;background:#000;overflow:hidden}</style>" +
        "<iframe allow='accelerometer; gyroscope; fullscreen' src='https://maps.google.com/maps?q=&layer=c&cbll=%.6f,%.6f&cbp=11,%d,0,0,0&output=svembed'></iframe>".format(java.util.Locale.US, at.lat, at.lon, at.heading)

    /** Where the panorama is asked for, and which way it looks. */
    private class Spot(val lat: Double, val lon: Double, val heading: Int)

    /**
     * Google's frame only shows a panorama when the point is a few metres from one (a shop set back from the road came up empty):
     * the nearest covered street is read off the same blue lines the map draws, and the view looks back at the point.
     * Null when no street near by has pictures; the point itself when the lines cannot be read.
     */
    private fun nearest(lat: Double, lon: Double): Spot? {
        val z = 17; val n = 256.0 * (1 shl z); val sn = Math.sin(Math.toRadians(lat)); val reach = 190.0
        val px = (lon + 180) / 360 * n; val py = (0.5 - Math.log((1 + sn) / (1 - sn)) / (4 * Math.PI)) * n
        var best = reach * reach; var bx = 0.0; var by = 0.0; var read = 0; var found = false
        for (tx in ((px - reach) / 256).toInt()..((px + reach) / 256).toInt()) for (ty in ((py - reach) / 256).toInt()..((py + reach) / 256).toInt()) {
            val bmp = runCatching {
                val c = java.net.URL("https://mts0.google.com/vt?hl=en&lyrs=svv%7Ccb_client:apiv3&style=40,18&x=$tx&y=$ty&z=$z").openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 5000; c.readTimeout = 5000
                try { c.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } } finally { c.disconnect() }
            }.getOrNull() ?: continue
            read++
            val w = bmp.width; val dots = IntArray(w * bmp.height); bmp.getPixels(dots, 0, w, 0, 0, w, bmp.height); val k = 256.0 / w
            for (i in dots.indices) { if ((dots[i] ushr 24) <= 100) continue
                val gx = tx * 256 + (i % w) * k; val gy = ty * 256 + (i / w) * k; val d = (gx - px) * (gx - px) + (gy - py) * (gy - py)
                if (d < best) { best = d; bx = gx; by = gy; found = true } }
            bmp.recycle()
        }
        if (!found) return if (read == 0) Spot(lat, lon, 0) else null
        val heading = if (best < 9) 0 else ((Math.toDegrees(Math.atan2(px - bx, by - py)) + 360) % 360).toInt()
        return Spot(Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * by / n)))), bx / n * 360 - 180, heading)
    }

    /** The panorama's page can say one thing: the street it stands in. */
    private class Teller(val on: (String) -> Unit) { @android.webkit.JavascriptInterface fun road(t: String?) = on(t.orEmpty().take(80)) }
    private const val BARE = "(function(){if(top===self)return;setInterval(function(){if(!document.getElementById('pgs')&&document.head){var s=document.createElement('style');s.id='pgs';" +
        "s.textContent='.gm-iv-address{opacity:0!important;pointer-events:none!important}.gm-bundled-control,.gm-compass,.gm-iv-back,.gm-fullscreen-control,.gm-style-cc button{display:none!important}';document.head.appendChild(s)}" +
        "var a=document.querySelector('.gm-iv-address');var t=a?(a.innerText||a.textContent||'').trim().split(/\\n|\\s{3,}/).map(function(x){return x.trim()}).filter(Boolean):[];" +
        "var r=t[0]||'';if(r&&r!==window.__r){window.__r=r;try{PulseStreet.road(r)}catch(e){}}},600)})()"

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun View(at: Pair<Double, Double>, close: () -> Unit) {
        val c = androidx.compose.ui.platform.LocalContext.current
        val sp = remember { c.getSharedPreferences("map3d", android.content.Context.MODE_PRIVATE) }
        // Google's panorama first; the choice is kept
        var src by remember(at) { mutableStateOf(sp.getString("street_view", "google") ?: "google") }
        // what the view was last asked to show, so it loads once per choice
        val key = "$src ${at.first} ${at.second}"
        var road by remember(at, src) { mutableStateOf("") }
        var spot by remember(at) { mutableStateOf<Spot?>(null) }; var looked by remember(at) { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(at, src) { if (src == "google" && !looked) { spot = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { nearest(at.first, at.second) }; looked = true } }
        // the page that has finished loading; until it is the one asked for, a wheel stands over the black
        var shown by remember(at) { mutableStateOf("") }
        // over everything the map draws (the search bar and the bus lines stood on top of the street)
        Box(Modifier.fillMaxSize().zIndex(30f).background(Color.Black)) {
            if (src == "game") StreetGame.View(at) else AndroidView({ ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    // Google's own boxes over the picture go (its name and terms stay); the address is told to the bar above
                    addJavascriptInterface(Teller { t -> post { road = t } }, "PulseStreet")
                    if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT)) androidx.webkit.WebViewCompat.addDocumentStartJavaScript(this, BARE, setOf("https://www.google.com", "https://maps.google.com"))
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                    webChromeClient = WebChromeClient()
                    // Google opens its own app for some links: everything stays in this view, and other apps' links are left alone
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http")
                        override fun onPageFinished(v: WebView, url: String?) { shown = v.tag as? String ?: "" }
                    }
                }
            }, Modifier.fillMaxSize(), onRelease = { it.destroy() }, update = { w ->
                val to = spot
                if (w.tag != key && (src != "google" || to != null)) {
                    w.tag = key
                    if (src == "google" && to != null) w.loadDataWithBaseURL("https://maps.google.com/", pano(to), "text/html", "utf-8", null) else w.loadUrl(mapillary(at.first, at.second))
                }
            })
            val bare = src == "google" && looked && spot == null
            if (src != "game" && !bare && shown != key) androidx.compose.material3.CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            if (bare) Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { Text(com.umutk.pulse.tr("No Street View here", "Burada Sokak Görünümü yok"), color = Color.White, fontSize = 14.sp) }
            if (src == "google" && road.isNotBlank()) Row(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xE6000000)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PIcon("location", Color.White, 18.dp); Text(road, color = Color.White, fontSize = 14.sp, maxLines = 1) }
            // one bar at the bottom: leave, the three pictures of the street, the Google Maps app
            Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xD9101214)).border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(28.dp)).padding(5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) }
                Box(Modifier.size(1.dp, 22.dp).background(Color(0x33FFFFFF)))
                listOf(Triple("game", com.umutk.pulse.tr("Game", "Oyun"), "game"), Triple("google", "Google", "google"), Triple("mapillary", "Mapillary", "street")).forEach { (id, n, glyph) ->
                    val on = src == id
                    Row(Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(23.dp)).background(if (on) Color.White else Color.Transparent).clickable { src = id; sp.edit().putString("street_view", id).apply() }.animateContentSize().padding(horizontal = if (on) 15.dp else 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MapGlyph(glyph, if (on) Color.Black else Color.White, 21.dp)
                        if (on) Text(n, color = Color.Black, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
                    }
                }
                Box(Modifier.size(1.dp, 22.dp).background(Color(0x33FFFFFF)))
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).clickable { openApp(c, at.first, at.second) }, contentAlignment = Alignment.Center) { PIcon("open", Color.White, 20.dp) }
            }
        }
    }
}
