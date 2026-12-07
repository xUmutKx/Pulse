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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.cts.data.SearchEngine
import com.umutk.pulse.extras.cts.utils.ImageSearchUploader
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The drawn part of the screen, answered like Google's AI Mode with a picture: the picture goes to Lens, and the Lens page is turned into
 * the AI answer for a question the person does not see (solve it when it is a question or a problem, else say what it is), plus what they typed
 * on the line above. Under it, Lens's own visual matches for the same picture.
 */
internal object CtsImageAsk {
    fun prompt(extra: String, turkish: Boolean): String {
        val base = if (turkish) "Bu görselde ne var? Bir soru, problem veya ödevse adım adım doğru şekilde çöz; değilse ne olduğunu kısaca açıkla."
        else "What is in this image? If it is a question, problem or exercise, solve it correctly step by step; otherwise briefly explain what it is."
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

@Composable
internal fun CtsImageAi(bmp: Bitmap, makeWeb: (android.content.Context) -> WebView) {
    val ink = Color.White; val sub = Color(0xFFB0B0B0); val card = Color(0xFF111111); val line = Color(0xFF262626); val link = Color(0xFF8AB4F8)
    val ctx = LocalContext.current
    val turkish = remember { java.util.Locale.getDefault().language == "tr" }
    val lang = if (turkish) "tr" else "en"
    var ask by remember(bmp) { mutableStateOf("") }
    var q by remember(bmp) { mutableStateOf(CtsImageAsk.prompt("", turkish)) }
    var aiTall by remember(bmp) { mutableStateOf(true) }
    var aiView by remember { mutableStateOf<WebView?>(null) }
    var lensView by remember { mutableStateOf<WebView?>(null) }
    var page by remember(bmp) { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(bmp) { page = withContext(Dispatchers.Default) { ImageSearchUploader.uploadPage(SearchEngine.Google, ImageSearchUploader.encode(bmp), lang) } }
    DisposableEffect(Unit) { onDispose { CtsSpeak.stop(); aiView?.destroy(); lensView?.destroy() } }
    // the Lens page the picture lands on is turned into the AI answer (once per question); a new question asks again with the same picture
    LaunchedEffect(aiView, q, page) {
        val w = aiView ?: return@LaunchedEffect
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
    fun send() { if (ask.isNotBlank()) { q = CtsImageAsk.prompt(ask, turkish || CtsOwnData.isTurkish(ask)); aiTall = true } }

    Column(Modifier.fillMaxSize().background(Color.Black).verticalScroll(rememberScrollState())) {
        // the drawn part, small, and the line to ask about it
        Row(Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(24.dp)).background(card).border(1.dp, line, RoundedCornerShape(24.dp)).padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Image(bmp.asImageBitmap(), null, Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (ask.isEmpty()) Text(tr("Ask about this", "Bununla ilgili sor"), color = sub, fontSize = 15.sp)
                BasicTextField(ask, { ask = it }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(link),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }), modifier = Modifier.fillMaxWidth())
            }
            if (ask.isNotBlank()) Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(link).clickable { send() }, contentAlignment = Alignment.Center) { PIcon("send", Color.Black, 16.dp) }
        }
        // the AI answer
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).border(1.dp, line, RoundedCornerShape(18.dp)).animateContentSize()) {
            Row(Modifier.fillMaxWidth().clickable { aiTall = !aiTall }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CtsSparkle(Modifier.size(18.dp), true)
                Spacer(Modifier.width(8.dp))
                Text(tr("AI answer", "Yapay zekâ cevabı"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable {
                    val w = aiView ?: return@clickable
                    if (CtsSpeak.speaking) CtsSpeak.stop() else w.evaluateJavascript("(function(){var m=document.querySelector('main,#rcnt')||document.body;return m.innerText.slice(0,4000);})()") { raw ->
                        val t = runCatching { org.json.JSONArray("[" + raw + "]").getString(0) }.getOrDefault("")
                        CtsSpeak.say(w.context, t, turkish)
                    }
                }, contentAlignment = Alignment.Center) { PIcon(if (CtsSpeak.speaking) "stop" else "volume", sub, 18.dp) }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { aiView?.url?.takeIf { it.startsWith("http") }?.let { ctsOpenInBrowser(ctx, it) } }, contentAlignment = Alignment.Center) { PIcon("globe", sub, 18.dp) }
                Spacer(Modifier.width(4.dp))
                PIcon(if (aiTall) "up" else "down", sub, 16.dp)
            }
            Box(Modifier.fillMaxWidth().height(if (aiTall) 520.dp else 300.dp)) {
                AndroidView(factory = { c -> makeWeb(c).also { aiView = it } }, modifier = Modifier.fillMaxSize())
            }
        }
        // what Lens finds for the same picture
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("image", sub, 18.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Visual matches", "Görsel eşleşmeler"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).clickable { lensView?.url?.takeIf { it.startsWith("http") }?.let { ctsOpenInBrowser(ctx, it) } }, contentAlignment = Alignment.Center) { PIcon("globe", sub, 18.dp) }
        }
        Box(Modifier.fillMaxWidth().height(640.dp).padding(horizontal = 4.dp).clip(RoundedCornerShape(14.dp))) {
            val pg = page
            if (pg != null) AndroidView(factory = { c -> makeWeb(c).also { lensView = it; it.loadDataWithBaseURL(pg.first, pg.second, "text/html", "utf-8", null) } }, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(24.dp))
    }
}
