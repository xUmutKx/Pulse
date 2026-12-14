package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.weight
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * Live buses without a key or the app's native signature: Pulse opens the transit operator's OWN public
 * "where is my bus" web map inside the app, so their own page does the line pick and draws the live vehicles.
 * The address is a setting (so any city's operator works); it starts on Tekirdağ's public tracker.
 */
object MapsBus {
    // Tekirdağ (Tekulaş / Akıllı Biletim) public live-bus and line page — no login needed to watch the map
    const val DEFAULT = "https://www.akillibiletim.com/tBKY_SRG-01.aspx"
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun url(c: Context): String = sp(c).getString("bus_url", DEFAULT)?.ifBlank { DEFAULT } ?: DEFAULT
    fun setUrl(c: Context, u: String) = sp(c).edit().putString("bus_url", u.trim().ifBlank { DEFAULT }).apply()
}

/** A small, friendly blue bus — the Otobüs button and the live view's mark. */
@Composable
fun BusGlyph(color: Color = Color(0xFF2E7DF6), size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float, c: Color) =
            drawRoundRect(c, Offset(l, t), Size(r - l, b - t), androidx.compose.ui.geometry.CornerRadius(rad, rad))
        // body
        rr(w * .12f, h * .12f, w * .88f, h * .78f, w * .16f, color)
        // windscreen + windows (white)
        rr(w * .2f, h * .24f, w * .8f, h * .46f, w * .06f, Color.White.copy(alpha = .92f))
        // headlights hint (a thin darker band at the bottom of the body)
        rr(w * .12f, h * .66f, w * .88f, h * .78f, 0f, color.copy(alpha = .0f))
        // wheels
        drawCircle(Color(0xFF1B1B1F), w * .1f, Offset(w * .3f, h * .82f))
        drawCircle(Color(0xFF1B1B1F), w * .1f, Offset(w * .7f, h * .82f))
        drawCircle(Color.White, w * .045f, Offset(w * .3f, h * .82f))
        drawCircle(Color.White, w * .045f, Offset(w * .7f, h * .82f))
    }
}

/** The operator's public live-bus map, shown inside Pulse. Top bar: back, title, and a gear to change the city address. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BusTracker(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val amoled = T.id == "amoled"
    val bar = if (amoled) Color.Black else T.panel
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(MapsBus.url(ctx)) }
    var loaded by remember { mutableStateOf(MapsBus.url(ctx)) }
    var loading by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().background(if (amoled) Color.Black else T.bg)) {
        Row(Modifier.fillMaxWidth().background(bar).statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            BusGlyph(size = 22.dp)
            Spacer(Modifier.size(8.dp))
            Text(tr("Live buses", "Canlı otobüsler"), color = T.text, fontSize = 17.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { editing = true }, contentAlignment = Alignment.Center) { PIcon("settings", T.sub, 20.dp) }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            AndroidView(factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(v: WebView?, u: String?) { loading = false }
                    }
                    loadUrl(loaded)
                }
            }, update = { if (it.url != loaded) { loading = true; it.loadUrl(loaded) } }, modifier = Modifier.fillMaxSize())
            if (loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = T.accent) }
        }
    }
    if (editing) com.umutk.pulse.WinAlert(onDismissRequest = { editing = false },
        title = { Text(tr("Transit page", "Toplu taşıma sayfası"), color = T.text) },
        text = { Column {
            Text(tr("Your city's operator live-bus web page.", "Şehrinin operatörünün canlı otobüs web sayfası."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
            PField(draft, { draft = it }, "https://…", Modifier.fillMaxWidth())
        } },
        confirmButton = { androidx.compose.material3.TextButton({ MapsBus.setUrl(ctx, draft); loaded = MapsBus.url(ctx); loading = true; editing = false }) { Text(tr("Open", "Aç"), color = T.accent) } },
        dismissButton = { androidx.compose.material3.TextButton({ draft = MapsBus.DEFAULT }) { Text(tr("Tekirdağ", "Tekirdağ"), color = T.sub) } })
}

private fun Modifier.clickable(onClick: () -> Unit): Modifier = this.then(androidx.compose.foundation.clickable(onClick = onClick))
