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
import com.umutk.pulse.PIcon

/**
 * The street as it looks from the ground, over the map: Google's Street View through its public Maps URL (no key; the panorama
 * nearest the point, with the street names on it), or Mapillary's open street photos. Inside the map, closed with the cross or back.
 */
object MapStreet {
    fun google(lat: Double, lon: Double) = "https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=%.6f,%.6f".format(java.util.Locale.US, lat, lon)
    /** Google Maps' own Street View at the point (the app, no web page): false when the phone has no Google Maps, then the view below stands in. */
    fun openApp(c: android.content.Context, lat: Double, lon: Double): Boolean = runCatching {
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("google.streetview:cbll=%.6f,%.6f".format(java.util.Locale.US, lat, lon)))
            .setPackage("com.google.android.apps.maps").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(i); true
    }.getOrDefault(false)
    fun mapillary(lat: Double, lon: Double) = "https://www.mapillary.com/app/?lat=%.6f&lng=%.6f&z=18&focus=photo".format(java.util.Locale.US, lat, lon)

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    fun View(at: Pair<Double, Double>, close: () -> Unit) {
        var src by remember(at) { mutableStateOf("google") }
        val url = if (src == "google") google(at.first, at.second) else mapillary(at.first, at.second)
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView({ c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                    settings.useWideViewPort = true; settings.loadWithOverviewMode = true
                    webChromeClient = WebChromeClient()
                    // Google opens its own app for some links: everything stays in this view, and other apps' links are left alone
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = !r.url.scheme.orEmpty().startsWith("http")
                    }
                    loadUrl(url)
                }
            }, Modifier.fillMaxSize(), update = { w -> if (w.url?.contains(if (src == "google") "google." else "mapillary") != true) w.loadUrl(url) })
            Row(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xE6000000)).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 20.dp) }
                listOf("google" to "Google", "mapillary" to "Mapillary").forEach { (id, n) ->
                    Text(n, color = if (src == id) Color.Black else Color.White, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (src == id) Color.White else Color(0xE6000000)).clickable { src = id }.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
    }
}

