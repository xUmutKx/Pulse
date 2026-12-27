package com.umutk.pulse.extras.maps

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PIcon
import java.util.Locale

/** The ships at sea now, worldwide: VesselFinder's own map as it is offered for embedding (no key), opened where the map behind it was looking. */
@Composable
internal fun ShipsMap(lat: Double, lon: Double, zoom: Int, onBack: () -> Unit) {
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(enabled = false) {}.statusBarsPadding().navigationBarsPadding()) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
            WebView(c).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true; settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                val page = "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><style>html,body{margin:0;height:100%;background:#000}iframe{border:0}</style></head><body>" +
                    "<script>var width='100%%';var height=window.innerHeight;var latitude='%.4f';var longitude='%.4f';var zoom='%d';var names=true;</script>".format(Locale.US, lat, lon, zoom.coerceIn(3, 14)) +
                    "<script src='https://www.vesselfinder.com/aismap.js'></script></body></html>"
                loadDataWithBaseURL("https://appassets.androidplatform.net/", page, "text/html", "utf-8", null)
            }
        }, onRelease = { it.destroy() })
        Box(Modifier.align(Alignment.TopStart).padding(10.dp).size(40.dp).background(Color.Black.copy(alpha = .7f), CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", Color.White, 22.dp) }
    }
}
