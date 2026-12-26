package com.umutk.pulse.extras.cts.ui

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.extras.cts.CtsTranslate
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Translate as Google Lens does: the screen's text is read with its places, translated, and each line is painted over the
 * original on the spot (its own background colour, the translation in its place), so the original words are no longer seen.
 * A small bar at the bottom: "Detect language ➜ English", the target picked there (English at first). Nothing pops up.
 */
internal object CtsLive {
    class Line(val box: RectF, val text: String, val bg: Int, val ink: Int)

    private fun prefs(c: android.content.Context) = c.getSharedPreferences("cts_prefs", android.content.Context.MODE_PRIVATE)
    fun target(c: android.content.Context): String = prefs(c).getString("cts_live_lang", "en") ?: "en"
    fun setTarget(c: android.content.Context, l: String) { prefs(c).edit().putString("cts_live_lang", l).apply() }

    /** The lines of the picture with their boxes (null when this build reads no word boxes). */
    suspend fun lines(c: android.content.Context, bmp: Bitmap): List<Line>? {
        val words = runCatching { com.umutk.pulse.extras.cts.utils.WorldOcr.words(c.applicationContext, bmp) }.getOrNull() ?: return null
        // a line is cut where its words stand far apart (two buttons, two keys, a frame between them): each part is its own line,
        // so words of separate boxes are never glued into one sentence; key rows (single letters) are left as they are
        return words.groupBy { it.line }.values.flatMap { ws0 ->
            val ws = ws0.sortedBy { it.box.left }
            val h = ws.map { it.box.height() }.sorted().let { it[it.size / 2] }.coerceAtLeast(1f)
            val runs = ArrayList<MutableList<com.umutk.pulse.ai.OcrWordBox>>()
            ws.forEach { w -> val last = runs.lastOrNull()?.lastOrNull(); if (last == null || w.box.left - last.box.right > h * 1.3f) runs += mutableListOf(w) else runs.last() += w }
            runs
        }.mapNotNull { ws ->
            val t = com.umutk.pulse.extras.cts.utils.WorldOcr.line(ws); val dense = t.any(com.umutk.pulse.extras.cts.utils.LineReader::dense)
            if (t.length < 2 || t.count { it.isLetter() } < 2) return@mapNotNull null
            if (!dense && ws.size >= 3 && ws.all { it.text.trim().length <= 1 }) return@mapNotNull null
            // keys, icons and stray marks (no word of three letters) are not text to translate: they stay as they are
            if (!dense && ws.none { w -> w.text.count { it.isLetter() } >= 3 }) return@mapNotNull null
            val r = RectF(ws.minOf { it.box.left }, ws.minOf { it.box.top }, ws.maxOf { it.box.right }, ws.maxOf { it.box.bottom })
            val (bg, ink) = colours(bmp, r)
            Line(r, t, bg, ink)
        }.sortedWith(compareBy({ it.box.top }, { it.box.left }))
    }

    /** The background of a line (the edge just around its box, the most common shade) and an ink that stands on it. */
    private fun colours(bmp: Bitmap, r: RectF): Pair<Int, Int> {
        val pts = ArrayList<Int>()
        // sampled clear of the letters (their tops and tails reach past the read box)
        val pad = (r.height() * .3f).toInt().coerceAtLeast(3)
        val l = (r.left.toInt() - pad).coerceIn(0, bmp.width - 1); val rr = (r.right.toInt() + pad).coerceIn(0, bmp.width - 1)
        val t = (r.top.toInt() - pad).coerceIn(0, bmp.height - 1); val b = (r.bottom.toInt() + pad).coerceIn(0, bmp.height - 1)
        val step = maxOf(1, (rr - l) / 24)
        var x = l
        while (x <= rr) { runCatching { pts += bmp.getPixel(x, t); pts += bmp.getPixel(x, b) }; x += step }
        val ys = maxOf(1, (b - t) / 6)
        var y = t
        while (y <= b) { runCatching { pts += bmp.getPixel(l, y); pts += bmp.getPixel(rr, y) }; y += ys }
        // the most common shade, in coarse steps so noise does not split it
        val bg = pts.groupBy { (it shr 4) and 0x0F0F0F }.maxByOrNull { it.value.size }?.value?.let { avg(it) } ?: 0xFFFFFFFF.toInt()
        val lum = lum(bg)
        // the text's own colour: the pixel inside the box furthest from the background, when it is clear enough; else black or white
        var best = if (lum > .5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(); var far = 0f
        val sx = maxOf(1, (r.width() / 30).toInt()); val sy = maxOf(1, (r.height() / 6).toInt())
        var yy = r.top.toInt(); while (yy < r.bottom.toInt()) { var xx = r.left.toInt(); while (xx < r.right.toInt()) {
            val p = runCatching { bmp.getPixel(xx.coerceIn(0, bmp.width - 1), yy.coerceIn(0, bmp.height - 1)) }.getOrDefault(bg)
            val d = kotlin.math.abs(lum(p) - lum); if (d > far) { far = d; best = p }; xx += sx }; yy += sy }
        val ink = if (far > .35f) (best or 0xFF000000.toInt()) else if (lum > .5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        return (bg or 0xFF000000.toInt()) to ink
    }
    private fun avg(l: List<Int>): Int { var r = 0L; var g = 0L; var b = 0L; l.forEach { r += it shr 16 and 255; g += it shr 8 and 255; b += it and 255 }; val n = l.size; return (0xFF shl 24) or ((r / n).toInt() shl 16) or ((g / n).toInt() shl 8) or (b / n).toInt() }
    private fun lum(c: Int) = (0.2126f * (c shr 16 and 255) + 0.7152f * (c shr 8 and 255) + 0.0722f * (c and 255)) / 255f

    /**
     * Better sense and mixed languages: the lines that belong together (one paragraph: close below each other, same size, same left edge) are translated
     * as one sentence each paragraph on its own (so every paragraph's language is found by itself), and the translation is shared back over the lines
     * by their length. Falls back to one request of all lines.
     */
    fun translateBlocks(lines: List<Line>, to: String): Pair<List<String>, String>? {
        if (lines.isEmpty()) return null
        val blocks = ArrayList<MutableList<Int>>()
        lines.forEachIndexed { i, ln ->
            val last = blocks.lastOrNull()?.last()?.let { lines[it] }
            val h = ln.box.height()
            val joins = last != null && ln.box.top - last.box.bottom < h * .9f && ln.box.top >= last.box.top &&
                kotlin.math.abs(ln.box.left - last.box.left) < h * 2.5f && kotlin.math.abs(h - last.box.height()) < h * .45f
            if (joins) blocks.last() += i else blocks += mutableListOf(i)
        }
        // every block from its own language (Google finds each one's); many blocks are still sent one by one, never as one text
        if (blocks.size > 40 && !CtsOpt.translateAll) return translate(lines.map { it.text }, to)
        val out = arrayOfNulls<String>(lines.size)
        var src = ""
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        try {
            val jobs = blocks.map { b -> pool.submit<Pair<String, String>?> {
                val text = b.joinToString(" ") { lines[it].text }.replace(Regex("-\\s+(?=\\p{Ll})"), "")
                translate(listOf(text), to)?.let { it.first.joinToString(" ") to it.second }
            } }
            blocks.forEachIndexed { k, b ->
                // a block that did not come back keeps its own words (the rest are still translated each from its language)
                val r = runCatching { jobs[k].get(12, java.util.concurrent.TimeUnit.SECONDS) }.getOrNull() ?: return@forEachIndexed
                if (src.isEmpty()) src = r.second
                val words = r.first.split(Regex("\\s+")).filter { it.isNotBlank() }
                val total = b.sumOf { lines[it].text.length }.coerceAtLeast(1)
                var at = 0
                b.forEachIndexed { j, li ->
                    val take = if (j == b.lastIndex) words.size - at else ((lines[li].text.length.toFloat() / total) * words.size).toInt().coerceAtLeast(1).coerceAtMost(words.size - at)
                    out[li] = words.subList(at, (at + take).coerceAtMost(words.size)).joinToString(" ")
                    at = (at + take).coerceAtMost(words.size)
                }
            }
        } finally { pool.shutdown() }
        if (out.all { it == null }) return null
        return out.mapIndexed { i, t -> t ?: lines[i].text } to src
    }

    /** English and Turkish are left alone: a quick look at the letters and the common words says whether the text is anything else. */
    private val EN = setOf("the", "and", "of", "to", "is", "you", "for", "with", "this", "that", "are", "on", "in", "it", "your", "be", "or", "not", "can", "from")
    private val TR = setOf("ve", "bir", "bu", "için", "ile", "da", "de", "ne", "mi", "çok", "daha", "olarak", "gibi", "var", "yok", "ben", "sen")
    fun guess(text: String): String {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return "en"
        val latin = letters.count { it.code < 0x250 }
        if (latin < letters.length * .6f) return "x"
        if (letters.count { it in "çğıöşüÇĞİÖŞÜ" } >= 2) return "tr"
        val words = text.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "en"
        val en = words.count { it in EN }; val trn = words.count { it in TR }
        return when { en >= words.size * .05f -> "en"; trn >= words.size * .05f -> "tr"; else -> "?" }
    }

    /**
     * The picture with its text in another language painted over by the phone's language (Turkish phones Turkish, else English), block by block;
     * English and Turkish blocks are never touched. Null when nothing needed it. On the phone with the packs when chosen (online when a pack is missing).
     */
    fun autoTranslate(c: android.content.Context, bmp: Bitmap): Bitmap? {
        val lines = kotlinx.coroutines.runBlocking { lines(c, bmp) } ?: return null
        if (lines.isEmpty()) return null
        val all = lines.joinToString(" ") { it.text }.take(1500)
        val g = CtsLocalTr.identify(all) ?: guess(all)
        if (g == "en" || g == "tr") return null
        val to = if (java.util.Locale.getDefault().language == "tr") "tr" else "en"
        // the whole text in one language the phone can translate on its own
        if (CtsLocalTr.engine(c) == "local" && g != "x" && g != "?") CtsLocalTr.translate(lines.map { it.text }, g, to)?.let { return paint(bmp, lines, it) }
        val out = arrayOfNulls<String>(lines.size)
        val blocks = ArrayList<MutableList<Int>>()
        lines.forEachIndexed { i, ln ->
            val last = blocks.lastOrNull()?.last()?.let { lines[it] }
            val h = ln.box.height()
            val joins = last != null && ln.box.top - last.box.bottom < h * .9f && ln.box.top >= last.box.top && kotlin.math.abs(ln.box.left - last.box.left) < h * 2.5f
            if (joins) blocks.last() += i else blocks += mutableListOf(i)
        }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        var any = false
        try {
            val jobs = blocks.map { b -> pool.submit<Pair<String, String>?> {
                val text = b.joinToString(" ") { lines[it].text }.replace(Regex("-\\s+(?=\\p{Ll})"), "")
                // a block plainly English or Turkish is not sent at all
                if (guess(text).let { it == "en" || it == "tr" }) null else translate(listOf(text), to)?.let { it.first.joinToString(" ") to it.second }
            } }
            blocks.forEachIndexed { k, b ->
                val r = runCatching { jobs[k].get(12, java.util.concurrent.TimeUnit.SECONDS) }.getOrNull() ?: return@forEachIndexed
                if (r.second.startsWith("en") || r.second.startsWith("tr")) return@forEachIndexed
                any = true
                val words = r.first.split(Regex("\\s+")).filter { it.isNotBlank() }
                val total = b.sumOf { lines[it].text.length }.coerceAtLeast(1)
                var at = 0
                b.forEachIndexed { j, li ->
                    val take = if (j == b.lastIndex) words.size - at else ((lines[li].text.length.toFloat() / total) * words.size).toInt().coerceAtLeast(1).coerceAtMost(words.size - at)
                    out[li] = words.subList(at, (at + take).coerceAtMost(words.size)).joinToString(" ")
                    at = (at + take).coerceAtMost(words.size)
                }
            }
        } finally { pool.shutdown() }
        if (!any) return null
        return paint(bmp, lines, out.mapIndexed { i, t -> t ?: lines[i].text })
    }

    /** A copy of [bmp] with each line covered in its own colours and written again with its translation (lines that read the same are left). */
    fun paint(bmp: Bitmap, l: List<Line>, tr: List<String>): Bitmap {
        val out = bmp.copy(Bitmap.Config.ARGB_8888, true)
        val c = android.graphics.Canvas(out)
        val bgP = android.graphics.Paint()
        val tp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        fun same(a: String, b: String) = a.filter { it.isLetterOrDigit() }.equals(b.filter { it.isLetterOrDigit() }, ignoreCase = true)
        l.forEachIndexed { i, line ->
            val txt = tr.getOrNull(i).orEmpty().ifEmpty { line.text }
            if (same(txt, line.text)) return@forEachIndexed
            val h = line.box.bottom - line.box.top
            val r = RectF(line.box.left - h * .22f, line.box.top - h * .2f, line.box.right + h * .22f, line.box.bottom + h * .2f)
            bgP.color = line.bg
            c.drawRoundRect(r, h * .18f, h * .18f, bgP)
            tp.color = line.ink
            var ts = h * .9f; tp.textSize = ts
            val room = r.width() - h * .3f
            while (ts > 7f && tp.measureText(txt) > room) { ts *= .92f; tp.textSize = ts }
            val fm = tp.fontMetrics
            c.save(); c.clipRect(r)
            c.drawText(txt, r.left + h * .15f, r.centerY() - (fm.ascent + fm.descent) / 2f, tp)
            c.restore()
        }
        return out
    }

    /** All lines in one request (one line each), so the sentences keep their sense; returns the lines translated and the language found. */
    fun translate(lines: List<String>, to: String): Pair<List<String>, String>? = runCatching {
        val q = lines.joinToString("\n")
        val u = java.net.URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=" + android.net.Uri.encode(to) + "&q=" + android.net.Uri.encode(q.take(4800)))
        val con = (u.openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 9000; setRequestProperty("User-Agent", "Mozilla/5.0") }
        val root = org.json.JSONArray(con.inputStream.bufferedReader().use { it.readText() })
        val parts = root.getJSONArray(0)
        val all = buildString { for (i in 0 until parts.length()) parts.optJSONArray(i)?.optString(0)?.let { append(it) } }
        val out = all.split("\n").map { it.trim() }
        val src = root.optString(2, "")
        (if (out.size == lines.size) out else lines.map { l -> CtsTranslate.auto(l, to) ?: l }) to src
    }.getOrNull()
}

@Composable
internal fun CtsLiveTranslate(bmp: Bitmap, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var to by remember { mutableStateOf(CtsLive.target(ctx)) }
    var lines by remember(bmp) { mutableStateOf<List<CtsLive.Line>?>(null) }
    var done by remember(bmp, to) { mutableStateOf<List<String>?>(null) }
    var src by remember { mutableStateOf("") }
    var showOriginal by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf(1f) }; var zx by remember { mutableStateOf(0f) }; var zy by remember { mutableStateOf(0f) }
    val barY = remember { androidx.compose.animation.core.Animatable(0f) }; var barH by remember { mutableStateOf(0) }; var allH by remember { mutableStateOf(0) }; val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.activity.compose.BackHandler { if (pick) pick = false else onClose() }
    LaunchedEffect(bmp) {
        val l = withContext(Dispatchers.Default) { CtsLive.lines(ctx, bmp) }
        // this build reads no word boxes: the old way (the whole text, translated in a card)
        if (l == null) { onClose(); CtsTranslate.screen(ctx, bmp, kotlinx.coroutines.MainScope()); return@LaunchedEffect }
        lines = l
    }
    LaunchedEffect(lines, to) {
        val l = lines ?: return@LaunchedEffect
        if (l.isEmpty()) { failed = true; return@LaunchedEffect }
        val r = withContext(Dispatchers.IO) { CtsLive.translateBlocks(l, to) }
        if (r == null) failed = true else { done = r.first; src = r.second }
    }
    Box(Modifier.fillMaxSize().zIndex(4500f).onSizeChanged { allH = it.height }.pointerInput(Unit) { }) {
        // the picture itself, with each line painted over by its translation
        Canvas(Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, z, _ ->
                    zoom = (zoom * z).coerceIn(1f, 6f)
                    val mx = size.width * (zoom - 1f) / 2f; val my = size.height * (zoom - 1f) / 2f
                    zx = (zx + pan.x).coerceIn(-mx, mx); zy = (zy + pan.y).coerceIn(-my, my)
                }
            }
            .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = zx; translationY = zy }) {
            val sx = size.width / bmp.width; val sy = size.height / bmp.height
            val c = drawContext.canvas.nativeCanvas
            c.drawBitmap(bmp, null, android.graphics.RectF(0f, 0f, size.width, size.height), null)
            val tr = done
            val l = lines
            if (l != null && tr != null && !showOriginal) {
                val bgP = android.graphics.Paint()
                val tp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                fun same(a: String, b: String) = a.filter { it.isLetterOrDigit() }.equals(b.filter { it.isLetterOrDigit() }, ignoreCase = true)
                l.forEachIndexed { i, line ->
                    val txt = tr.getOrNull(i).orEmpty().ifEmpty { line.text }
                    // a line that reads the same translated (a name, a number, a word of the target language) keeps its own pixels: nothing is painted over it
                    if (same(txt, line.text)) return@forEachIndexed
                    // the cover reaches past the read box, so no accent, tail or edge of the original letters is left beside the translation
                    val h = (line.box.bottom - line.box.top) * sy
                    val r = android.graphics.RectF(line.box.left * sx - h * .22f, line.box.top * sy - h * .2f, line.box.right * sx + h * .22f, line.box.bottom * sy + h * .2f)
                    bgP.color = line.bg
                    c.drawRoundRect(r, h * .18f, h * .18f, bgP)
                    tp.color = line.ink
                    // the largest size that fits the box's height and width (on one line, as the original sat)
                    var ts = h * .9f
                    tp.textSize = ts
                    val room = r.width() - h * .3f
                    while (ts > 7f && tp.measureText(txt) > room) { ts *= .92f; tp.textSize = ts }
                    val fm = tp.fontMetrics
                    c.save(); c.clipRect(r)
                    c.drawText(txt, r.left + h * .15f, r.centerY() - (fm.ascent + fm.descent) / 2f, tp)
                    c.restore()
                }
            }
        }
        // a thin line of light runs while it reads and translates
        if (done == null && !failed) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Color.White, trackColor = Color.Transparent)
        // the small bar at the bottom: detected language ➜ target, original on/off, copy, close
        Column(Modifier.align(Alignment.BottomCenter).offset { androidx.compose.ui.unit.IntOffset(0, barY.value.toInt()) }.onSizeChanged { barH = it.height }.pointerInput(Unit) {
            // up and down only (sideways it went out of the screen), and let go it runs on and slows down, inside the screen
            val speed = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectVerticalDragGestures(onDragStart = { speed.resetTracking(); scope.launch { barY.stop() } }, onDragEnd = {
                val v = speed.calculateVelocity().y; barY.updateBounds(-(allH - barH).coerceAtLeast(0).toFloat(), 0f)
                scope.launch { barY.animateDecay(v, androidx.compose.animation.core.exponentialDecay(frictionMultiplier = 1.3f)) }
            }) { ch, dy -> ch.consume(); speed.addPosition(ch.uptimeMillis, androidx.compose.ui.geometry.Offset(0f, barY.value + dy)); scope.launch { barY.snapTo((barY.value + dy).coerceIn(-(allH - barH).coerceAtLeast(0).toFloat(), 0f)) } }
        }.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.10f).dp)) {
            if (pick) Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black).border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(18.dp)).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                CtsTranslate.LANGS.forEach { (code, name) ->
                    Row(Modifier.fillMaxWidth().clickable { to = code; CtsLive.setTarget(ctx, code); pick = false; done = null; failed = false }.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (code == to) CIc("check", Color.White, 18.dp)
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.Black).border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(26.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { CIc("close", Color.White, 22.dp) }
                val srcName = tr("Detect language", "Dili algıla")
                Row(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable { pick = !pick }.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text(srcName, color = Color(0xFFB0B0B0), fontSize = 14.sp, maxLines = 1)
                    Text("  ➜  ", color = Color(0xFFB0B0B0), fontSize = 14.sp)
                    Text(CtsTranslate.LANGS.firstOrNull { it.first == to }?.second ?: to, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { showOriginal = !showOriginal }, contentAlignment = Alignment.Center) { CIc(if (showOriginal) "eyeOff" else "eyeOn", Color.White, 22.dp) }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable {
                    val t = done?.joinToString("\n") ?: return@clickable
                    (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("translation", t))
                }, contentAlignment = Alignment.Center) { CIc("copy", Color.White, 22.dp) }
            }
            if (failed) Text(tr("No text to translate, or no connection", "Çevrilecek yazı yok ya da bağlantı yok"), color = Color(0xFFB0B0B0), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp).align(Alignment.CenterHorizontally))
        }
    }
}
