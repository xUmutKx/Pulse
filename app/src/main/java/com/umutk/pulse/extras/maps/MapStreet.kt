package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

    /** Google's embedded panorama (no key): only the street itself, inside a frame that fills the view, so no web page stands over it. */
    private fun pano(lat: Double, lon: Double) = "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><style>html,body,iframe{margin:0;border:0;width:100%;height:100%;background:#000;overflow:hidden}</style>" +
        "<iframe allow='accelerometer; gyroscope; fullscreen' src='https://maps.google.com/maps?q=&layer=c&cbll=%.6f,%.6f&cbp=11,0,0,0,0&output=svembed'></iframe>".format(java.util.Locale.US, lat, lon)

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun View(at: Pair<Double, Double>, close: () -> Unit) {
        val c = androidx.compose.ui.platform.LocalContext.current
        val sp = remember { c.getSharedPreferences("map3d", android.content.Context.MODE_PRIVATE) }
        // the game first; the choice is kept
        var src by remember(at) { mutableStateOf(sp.getString("street_src", "game") ?: "game") }
        // what the view was last asked to show, so it loads once per choice
        val key = "$src ${at.first} ${at.second}"
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (src == "game") StreetGame.View(at) else AndroidView({ ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                    webChromeClient = WebChromeClient()
                    // Google opens its own app for some links: everything stays in this view, and other apps' links are left alone
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http")
                    }
                }
            }, Modifier.fillMaxSize(), onRelease = { it.destroy() }, update = { w ->
                if (w.tag != key) {
                    w.tag = key
                    if (src == "google") w.loadDataWithBaseURL("https://maps.google.com/", pano(at.first, at.second), "text/html", "utf-8", null) else w.loadUrl(mapillary(at.first, at.second))
                }
            })
            // at the bottom: the panorama's own address card stands top left
            Row(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 34.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xE6000000)).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) }
                listOf("game" to com.umutk.pulse.tr("Game", "Oyun"), "google" to "Google", "mapillary" to "Mapillary").forEach { (id, n) ->
                    Text(n, color = if (src == id) Color.Black else Color.White, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (src == id) Color.White else Color(0xE6000000)).clickable { src = id; sp.edit().putString("street_src", id).apply() }.padding(horizontal = 12.dp, vertical = 7.dp))
                }
                // the Google Maps app, where the phone has it
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xE6000000)).clickable { openApp(c, at.first, at.second) }, contentAlignment = Alignment.Center) { PIcon("open", Color.White, 20.dp) }
            }
        }
    }
}
