package com.umutk.pulse

import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.CircularProgressIndicator
import com.umutk.pulse.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.ColorMatrix as CMatrix
import androidx.compose.ui.graphics.Path as CPath

/** One pen stroke; points and width are relative to the picture (0..1, width as a fraction of the picture width). */
internal class ImgStroke(val color: Int, val w: Float, val pts: List<Offset>)

internal class ImgSnap(val bmp: Bitmap, val br: Float, val ct: Float, val sat: Float, val fx: Int, val strokes: List<ImgStroke>)

/** The editor's document: a bitmap with committed transforms, live colour settings and pen strokes, plus an undo history. */
internal class ImgEditState(val original: Bitmap) {
    var bmp by mutableStateOf(original)
    var br by mutableFloatStateOf(0f)
    var ct by mutableFloatStateOf(1f)
    var sat by mutableFloatStateOf(1f)
    var fx by mutableIntStateOf(0)
    var strokes by mutableStateOf<List<ImgStroke>>(emptyList())
    val history = mutableStateListOf<ImgSnap>()
    private var tweaking = false

    fun push() { history.add(ImgSnap(bmp, br, ct, sat, fx, strokes)); if (history.size > 12) history.removeAt(0) }
    fun undo() {
        if (history.isEmpty()) return
        val s = history.removeAt(history.lastIndex)
        bmp = s.bmp; br = s.br; ct = s.ct; sat = s.sat; fx = s.fx; strokes = s.strokes; tweaking = false
    }
    fun reset() { bmp = original; br = 0f; ct = 1f; sat = 1f; fx = 0; strokes = emptyList(); history.clear(); tweaking = false }
    /** A slider moves: the state before the first change goes into the history once per drag. */
    fun tweak(block: () -> Unit) { if (!tweaking) { push(); tweaking = true }; block() }
    fun endTweak() { tweaking = false }

    private fun baked(): Bitmap = if (strokes.isEmpty()) bmp else imgBake(bmp, strokes)
    fun transform(m: android.graphics.Matrix) {
        val b = baked()
        val nb = runCatching { Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true) }.getOrNull() ?: return
        push(); bmp = nb; strokes = emptyList()
    }
    fun rotate(deg: Float) = transform(android.graphics.Matrix().apply { postRotate(deg) })
    fun flip(horizontal: Boolean) = transform(android.graphics.Matrix().apply { if (horizontal) postScale(-1f, 1f) else postScale(1f, -1f) })
    fun crop(r: Rect) {
        val b = baked()
        val x = (r.left * b.width).roundToInt().coerceIn(0, b.width - 1)
        val y = (r.top * b.height).roundToInt().coerceIn(0, b.height - 1)
        val w = (r.width * b.width).roundToInt().coerceIn(1, b.width - x)
        val h = (r.height * b.height).roundToInt().coerceIn(1, b.height - y)
        val nb = runCatching { Bitmap.createBitmap(b, x, y, w, h) }.getOrNull() ?: return
        push(); bmp = nb; strokes = emptyList()
    }
    fun addStroke(s: ImgStroke) { push(); strokes = strokes + s }
    /** The picture with its strokes drawn in (what an effect works on). */
    fun current(): Bitmap = baked()
    /** An effect's result replaces the picture (the strokes are in it); the undo history keeps what was before. */
    fun applyBitmap(nb: Bitmap) { push(); bmp = nb; strokes = emptyList() }
}

private fun imgDrawStrokes(c: android.graphics.Canvas, strokes: List<ImgStroke>, w: Int, h: Int) {
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.strokeCap = android.graphics.Paint.Cap.ROUND; p.strokeJoin = android.graphics.Paint.Join.ROUND
    strokes.forEach { s ->
        if (s.pts.isEmpty()) return@forEach
        p.color = s.color; p.strokeWidth = max(1f, s.w * w)
        if (s.pts.size == 1) {
            p.style = android.graphics.Paint.Style.FILL
            c.drawCircle(s.pts[0].x * w, s.pts[0].y * h, p.strokeWidth / 2f, p)
        } else {
            p.style = android.graphics.Paint.Style.STROKE
            val path = android.graphics.Path()
            s.pts.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x * w, o.y * h) else path.lineTo(o.x * w, o.y * h) }
            c.drawPath(path, p)
        }
    }
}

private fun imgBake(b: Bitmap, strokes: List<ImgStroke>): Bitmap =
    runCatching { b.copy(Bitmap.Config.ARGB_8888, true).also { imgDrawStrokes(android.graphics.Canvas(it), strokes, it.width, it.height) } }.getOrDefault(b)

/** Brightness (-0.5..0.5), contrast (0.5..1.5), saturation (0..2) and a filter (0 none, 1 mono, 2 sepia, 3 warm, 4 cool, 5 vivid) as one colour matrix. */
internal fun imgMatrix(br: Float, ct: Float, sat: Float, fx: Int): android.graphics.ColorMatrix {
    val m = android.graphics.ColorMatrix()
    m.setSaturation(sat)
    val t = (0.5f - 0.5f * ct + br) * 255f
    m.postConcat(android.graphics.ColorMatrix(floatArrayOf(ct, 0f, 0f, 0f, t, 0f, ct, 0f, 0f, t, 0f, 0f, ct, 0f, t, 0f, 0f, 0f, 1f, 0f)))
    when (fx) {
        1 -> m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(0f) })
        2 -> m.postConcat(android.graphics.ColorMatrix(floatArrayOf(.393f, .769f, .189f, 0f, 0f, .349f, .686f, .168f, 0f, 0f, .272f, .534f, .131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
        3 -> m.postConcat(android.graphics.ColorMatrix().apply { setScale(1.1f, 1.0f, .86f, 1f) })
        4 -> m.postConcat(android.graphics.ColorMatrix().apply { setScale(.88f, 1.0f, 1.12f, 1f) })
        5 -> {
            m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(1.5f) })
            m.postConcat(android.graphics.ColorMatrix(floatArrayOf(1.1f, 0f, 0f, 0f, -12f, 0f, 1.1f, 0f, 0f, -12f, 0f, 0f, 1.1f, 0f, -12f, 0f, 0f, 0f, 1f, 0f)))
        }
    }
    return m
}

/** The finished picture: colours applied to the bitmap, strokes on top. */
private fun imgRender(s: ImgEditState): Bitmap? = runCatching {
    val b = s.bmp
    val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(out)
    val p = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    p.colorFilter = android.graphics.ColorMatrixColorFilter(imgMatrix(s.br, s.ct, s.sat, s.fx))
    c.drawBitmap(b, 0f, 0f, p)
    imgDrawStrokes(c, s.strokes, out.width, out.height)
    out
}.getOrNull()

/** Saves as "<name> edited.jpg" beside the original, or over the original (same format) when [overwrite] and the format allows it. Null on failure. */
private fun imgSave(ctx: android.content.Context, src: ImgSrc, s: ImgEditState, overwrite: Boolean): File? = runCatching {
    val out = imgRender(s) ?: return@runCatching null
    val orig = src.file
    val canOver = overwrite && orig != null && orig.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")
    val f: File = if (canOver && orig != null) orig else {
        val dir = orig?.parentFile ?: File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Pulse")
        dir.mkdirs()
        val base = src.name.substringBeforeLast('.')
        var n = File(dir, "$base edited.jpg"); var i = 2
        while (n.exists()) { n = File(dir, "$base edited $i.jpg"); i++ }
        n
    }
    val fmt = when (f.extension.lowercase()) {
        "png" -> Bitmap.CompressFormat.PNG
        "webp" -> if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        else -> Bitmap.CompressFormat.JPEG
    }
    f.outputStream().use { out.compress(fmt, 95, it) }
    MediaScannerConnection.scanFile(ctx, arrayOf(f.absolutePath), null, null)
    f
}.getOrNull()

private fun imgFit(cw: Float, ch: Float, bw: Int, bh: Int): Rect {
    val s = min(cw / bw, ch / bh)
    val w = bw * s; val h = bh * s
    return Rect((cw - w) / 2f, (ch - h) / 2f, (cw + w) / 2f, (ch + h) / 2f)
}

/** Largest centred crop with pixel ratio [r] (width / height), as a rectangle relative to the picture. */
private fun imgRatioRect(r: Float, bw: Int, bh: Int): Rect {
    var w = 1f; var h = (bw / r) / bh
    if (h > 1f) { h = 1f; w = (bh * r) / bw }
    return Rect((1f - w) / 2f, (1f - h) / 2f, (1f + w) / 2f, (1f + h) / 2f)
}

/** Moves the dragged corner (px, py) so that the box with the fixed corner (ax, ay) keeps width / height = [r] (relative units) and stays inside 0..1. */
private fun imgLock(ax: Float, ay: Float, px: Float, py: Float, r: Float): Offset {
    val sx = if (px >= ax) 1f else -1f; val sy = if (py >= ay) 1f else -1f
    var w = abs(px - ax); var h = abs(py - ay)
    if (w / max(h, 1e-4f) > r) w = h * r else h = w / r
    val mw = if (sx > 0) 1f - ax else ax; val mh = if (sy > 0) 1f - ay else ay
    val k = min(1f, min(mw / max(w, 1e-4f), mh / max(h, 1e-4f)))
    return Offset(ax + sx * w * k, ay + sy * h * k)
}

private fun DrawScope.imgStrokeLine(pts: List<Offset>, color: Color, wPx: Float, fit: Rect) {
    if (pts.isEmpty()) return
    val d = pts.map { Offset(fit.left + it.x * fit.width, fit.top + it.y * fit.height) }
    if (d.size == 1) { drawCircle(color, wPx / 2f, d[0]); return }
    val path = CPath()
    d.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
    drawPath(path, color, style = Stroke(wPx, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * Where the picture's content changes sharply across its whole width or height (the edge of a bar, a card, a photo inside a page), as
 * fractions 0..1, and a suggested crop: flat borders trimmed and, for a whole-screen screenshot, the status and navigation bars left out.
 * Worked out on a small copy, so it takes a few milliseconds.
 */
internal class ImgEdges(val rows: FloatArray, val cols: FloatArray, val suggest: Rect?)

/** [topBar] and [bottomBar] are the system bars as fractions of the screen's height; they count only when the picture has the screen's shape. */
internal fun imgEdges(b: Bitmap, screenAspect: Float = 0f, topBar: Float = 0f, bottomBar: Float = 0f): ImgEdges = runCatching {
    val sw = min(360, b.width).coerceAtLeast(8)
    val sh = (b.height.toLong() * sw / b.width).toInt().coerceIn(8, 4000)
    val small = Bitmap.createScaledBitmap(b, sw, sh, true)
    val px = IntArray(sw * sh)
    small.getPixels(px, 0, sw, 0, 0, sw, sh)
    if (small !== b) small.recycle()
    val lum = IntArray(px.size) { val c = px[it]; ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000 }
    fun rowFlat(y: Int): Boolean { var lo = 255; var hi = 0; val o = y * sw; for (x in 0 until sw) { val v = lum[o + x]; if (v < lo) lo = v; if (v > hi) hi = v }; return hi - lo <= 10 }
    fun colFlat(x: Int): Boolean { var lo = 255; var hi = 0; for (y in 0 until sh) { val v = lum[y * sw + x]; if (v < lo) lo = v; if (v > hi) hi = v }; return hi - lo <= 10 }
    // a line: most of the row (column) differs from the one before it
    val rowScore = FloatArray(sh)
    for (y in 1 until sh) { var n = 0; val a = y * sw; val p = a - sw; for (x in 0 until sw) if (abs(lum[a + x] - lum[p + x]) > 22) n++; rowScore[y] = n.toFloat() / sw }
    val colScore = FloatArray(sw)
    for (x in 1 until sw) { var n = 0; for (y in 0 until sh) if (abs(lum[y * sw + x] - lum[y * sw + x - 1]) > 22) n++; colScore[x] = n.toFloat() / sh }
    fun peaks(sc: FloatArray, len: Int): FloatArray {
        val out = ArrayList<Float>()
        for (i in 1 until len) {
            val v = sc[i]
            if (v < .55f) continue
            if ((i > 1 && sc[i - 1] > v) || (i + 1 < len && sc[i + 1] >= v)) continue
            out.add(i.toFloat() / len)
        }
        return out.toFloatArray()
    }
    var t = 0; while (t < sh / 3 && rowFlat(t)) t++
    var bt = sh - 1; while (bt > sh * 2 / 3 && rowFlat(bt)) bt--
    var l = 0; while (l < sw / 3 && colFlat(l)) l++
    var r = sw - 1; while (r > sw * 2 / 3 && colFlat(r)) r--
    var top = t.toFloat() / sh; var bottom = (bt + 1).toFloat() / sh
    val left = l.toFloat() / sw; val right = (r + 1).toFloat() / sw
    val shape = b.width.toFloat() / b.height
    if (screenAspect > 0f && abs(shape - screenAspect) / screenAspect < .02f) {
        top = max(top, topBar.coerceIn(0f, .2f)); bottom = min(bottom, 1f - bottomBar.coerceIn(0f, .2f))
    }
    val sug = Rect(left, top, right, bottom)
    val same = sug.left < .004f && sug.top < .004f && sug.right > .996f && sug.bottom > .996f
    ImgEdges(peaks(rowScore, sh), peaks(colScore, sw), if (same || sug.width < .2f || sug.height < .2f) null else sug)
}.getOrDefault(ImgEdges(FloatArray(0), FloatArray(0), null))

/** [v] moved to the nearest of [lines] (and the suggestion's edges) when one is within [reach]. */
private fun imgSnap(v: Float, lines: FloatArray, extra: List<Float>, reach: Float): Float {
    var best = v; var d = reach
    for (x in lines) { val e = abs(x - v); if (e < d) { d = e; best = x } }
    for (x in extra) { val e = abs(x - v); if (e < d) { d = e; best = x } }
    return best
}

/** What the editor does for a screenshot: the system bars to leave out of the suggested crop, and sharing (with the original deleted after). */
internal class ShotOpts(val screenAspect: Float, val topBar: Float, val bottomBar: Float, val onShare: (Bitmap, Boolean) -> Unit)

/** The editor: a full-screen overlay. [onSaved] gets the written file and whether it replaced the original. */
@Composable
internal fun ImageEditor(src: ImgSrc, onClose: () -> Unit, startTab: Int = 0, shot: ShotOpts? = null, onSaved: (File, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val loaded by produceState<Pair<Boolean, Bitmap?>>(false to null, src) { value = true to withContext(Dispatchers.IO) { imgDecode(ctx, src, 2560) } }
    BackHandler(true) { onClose() }
    Column(Modifier.fillMaxSize().background(T.bg).pointerInput(Unit) {}.statusBarsPadding().navigationBarsPadding().imePadding()) {
        val b = loaded.second
        if (b != null) ImgEditBody(src, b, onClose, startTab, shot, onSaved)
        else {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                ImgIcBtn(onClose) { ImgIc("close", Icons.Outlined.Close, T.text) }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (!loaded.first) CircularProgressIndicator(Modifier.size(28.dp), color = Look.accent, strokeWidth = 2.dp)
                else Icon(Icons.Outlined.BrokenImage, null, Modifier.size(48.dp), T.sub)
            }
        }
    }
}

private val ImgRatios = listOf(0f, 1f, 4f / 3f, 16f / 9f, 3f / 4f, 9f / 16f)
private val ImgRatioNames get() = listOf(tr("Free", "Serbest"), "1:1", "4:3", "16:9", "3:4", "9:16")
private val ImgPenColors = listOf(0xFFFFFFFFL, 0xFF000000L, 0xFFE53935L, 0xFFFB8C00L, 0xFFFDD835L, 0xFF43A047L, 0xFF1E88E5L, 0xFF8E24AAL).map { it.toInt() }
private val ImgPenSizes = listOf(.006f, .012f, .024f)

@Composable
private fun ColumnScope.ImgEditBody(src: ImgSrc, b0: Bitmap, onClose: () -> Unit, startTab: Int, shot: ShotOpts?, onSaved: (File, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = remember(b0) { ImgEditState(b0) }
    var tab by remember { mutableIntStateOf(startTab) }
    var ratio by remember { mutableIntStateOf(0) }
    var crop by remember { mutableStateOf(Rect(0f, 0f, 1f, 1f)) }
    var color by remember { mutableIntStateOf(ImgPenColors[2]) }
    var pen by remember { mutableFloatStateOf(ImgPenSizes[1]) }
    var live by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragMode by remember { mutableIntStateOf(0) }
    var saveAsk by remember { mutableStateOf(false) }
    var overAsk by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val acc = Look.accent.copy(alpha = 1f)

    var edges by remember { mutableStateOf(ImgEdges(FloatArray(0), FloatArray(0), null)) }
    var firstSuggest by remember { mutableStateOf(shot != null && startTab == 0) }
    LaunchedEffect(st.bmp) {
        crop = if (ratio > 0) imgRatioRect(ImgRatios[ratio], st.bmp.width, st.bmp.height) else Rect(0f, 0f, 1f, 1f)
        val b = st.bmp
        val orig = b === st.original
        val e = withContext(Dispatchers.Default) {
            if (orig && shot != null) imgEdges(b, shot.screenAspect, shot.topBar, shot.bottomBar) else imgEdges(b)
        }
        if (b !== st.bmp) return@LaunchedEffect
        edges = e
        // a screenshot opened for cropping starts on the suggestion; ✓ takes it, a drag changes it
        if (firstSuggest) { firstSuggest = false; e.suggest?.let { if (ratio == 0) crop = it } }
    }
    val img = remember(st.bmp) { st.bmp.asImageBitmap() }
    // the text tool: the lines read from the picture, the tapped one and the picture as it will be with what is typed
    var lines by remember { mutableStateOf<List<ImgLine>?>(null) }
    var picked by remember { mutableStateOf<ImgLine?>(null) }
    var typed by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(st.bmp, tab == 4) {
        picked = null; preview = null; lines = null
        if (tab != 4) return@LaunchedEffect
        val b = st.bmp
        val found = withContext(Dispatchers.Default) { imgLines(runCatching { com.umutk.pulse.ai.Ocr.words(ctx, b) }.getOrNull()) }
        if (b === st.bmp) lines = found
    }
    LaunchedEffect(picked, typed) {
        val line = picked ?: run { preview = null; return@LaunchedEffect }
        kotlinx.coroutines.delay(120)
        preview = withContext(Dispatchers.Default) { imgRetype(st.current(), line, typed) }
    }
    /** What is on screen becomes the picture (also before saving, sharing or changing the tool). */
    fun commitText() {
        preview?.let { st.applyBitmap(it) }
        preview = null; picked = null
    }
    val cf = remember(st.br, st.ct, st.sat, st.fx) { ColorFilter.colorMatrix(CMatrix(imgMatrix(st.br, st.ct, st.sat, st.fx).array)) }

    fun doSave(over: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            val f = withContext(Dispatchers.IO) { imgSave(ctx, src, st, over) }
            busy = false
            if (f == null) Toast.makeText(ctx, tr("Could not save", "Kaydedilemedi"), Toast.LENGTH_SHORT).show()
            else {
                Toast.makeText(ctx, tr("Saved: ${f.name}", "Kaydedildi: ${f.name}"), Toast.LENGTH_SHORT).show()
                onSaved(f, over && f.absolutePath == src.file?.absolutePath)
            }
        }
    }

    val craftCtx = androidx.compose.ui.platform.LocalContext.current
    fun shareNow(delete: Boolean) {
        val sh = shot ?: return
        if (busy) return
        commitText()
        busy = true
        scope.launch {
            // an uncommitted crop box counts too: what is shared is what is seen
            val full = crop.left <= .001f && crop.top <= .001f && crop.right >= .999f && crop.bottom >= .999f
            val out = withContext(Dispatchers.Default) {
                val r = imgRender(st) ?: return@withContext null
                if (tab != 0 || full) r else runCatching {
                    val x = (crop.left * r.width).roundToInt().coerceIn(0, r.width - 1); val y = (crop.top * r.height).roundToInt().coerceIn(0, r.height - 1)
                    Bitmap.createBitmap(r, x, y, (crop.width * r.width).roundToInt().coerceIn(1, r.width - x), (crop.height * r.height).roundToInt().coerceIn(1, r.height - y))
                }.getOrDefault(r)
            }
            busy = false
            if (out == null) Toast.makeText(ctx, tr("Could not share", "Paylaşılamadı"), Toast.LENGTH_SHORT).show() else sh.onShare(out, delete)
        }
    }
    ImgEditTop(onClose, st.history.isNotEmpty(), { st.undo() }, { st.reset() }, {
        // a screenshot is saved in place at once (as Samsung's toolbar does); an uncommitted crop is applied first
        commitText()
        if (shot != null) {
            val full = crop.left <= .001f && crop.top <= .001f && crop.right >= .999f && crop.bottom >= .999f
            if (tab == 0 && !full) st.crop(crop)
            doSave(src.file != null)
        } else saveAsk = true
    }, onCraft = if (shot != null) null else ({
        runCatching {
            val u = if (src.file != null) android.net.Uri.fromFile(src.file) else src.uri
            com.umutk.pulse.extras.studio.studioLaunch(craftCtx, u)
        }
        onClose()
    }), onShare = if (shot == null) null else ({ del -> shareNow(del) }))

    // the crop frame's corners sit at the screen's edges, where a drag was taken for Android's back: no back gesture around them. Android gives an app 200 dp
    // of each edge for this, so it is the two corners; where the gesture still comes, one that starts by a corner does nothing
    var area by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    fun corner(size: IntSize, bottom: Boolean, half: Float): Rect {
        val fit = imgFit(size.width.toFloat(), size.height.toFloat(), st.bmp.width, st.bmp.height)
        val y = fit.top + (if (bottom) crop.bottom else crop.top) * fit.height
        return Rect(-40f, y - half, size.width + 40f, y + half)
    }
    val half = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    androidx.activity.compose.PredictiveBackHandler(tab == 0) { ev ->
        var from: androidx.activity.BackEventCompat? = null
        ev.collect { if (from == null) from = it }
        val e = from; val a = area?.takeIf { it.isAttached }
        val y = if (e != null && a != null) e.touchY - a.positionInWindow().y else null
        val held = y != null && e != null && e.swipeEdge != 2 && listOf(false, true).any { b -> val c = corner(a!!.size, b, half * 1.5f); y in c.top..c.bottom }
        if (!held) onClose()
    }
    Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp)) {
        Canvas(Modifier.fillMaxSize().onGloballyPositioned { area = it }
            .then(if (tab == 0) Modifier.systemGestureExclusion { corner(it.size, false, half) }.systemGestureExclusion { corner(it.size, true, half) } else Modifier)
            .pointerInput(tab, st.bmp) {
            val fit = imgFit(size.width.toFloat(), size.height.toFloat(), st.bmp.width, st.bmp.height)
            fun toN(p: Offset) = Offset(((p.x - fit.left) / fit.width).coerceIn(0f, 1f), ((p.y - fit.top) / fit.height).coerceIn(0f, 1f))
            if (tab == 0) {
                detectDragGestures(
                    onDragStart = { p ->
                        val cs = listOf(Offset(crop.left, crop.top), Offset(crop.right, crop.top), Offset(crop.left, crop.bottom), Offset(crop.right, crop.bottom))
                        val dist = cs.map { (Offset(fit.left + it.x * fit.width, fit.top + it.y * fit.height) - p).getDistance() }
                        val idx = dist.indices.minByOrNull { dist[it] } ?: 0
                        // a corner, else a side (6 left, 7 top, 8 right, 9 bottom; free shape only), else the whole frame
                        val near = 30.dp.toPx()
                        val l = fit.left + crop.left * fit.width; val r = fit.left + crop.right * fit.width
                        val t = fit.top + crop.top * fit.height; val bt = fit.top + crop.bottom * fit.height
                        val side = if (ratio > 0) 0 else listOf(6 to (if (p.y in t..bt) abs(p.x - l) else 9e9f), 7 to (if (p.x in l..r) abs(p.y - t) else 9e9f),
                            8 to (if (p.y in t..bt) abs(p.x - r) else 9e9f), 9 to (if (p.x in l..r) abs(p.y - bt) else 9e9f)).filter { it.second < near * .8f }.minByOrNull { it.second }?.first ?: 0
                        dragMode = if (dist[idx] < near) idx + 2 else if (side > 0) side else if (crop.contains(toN(p))) 1 else 0
                    },
                    onDragEnd = { dragMode = 0 }, onDragCancel = { dragMode = 0 },
                    onDrag = { ch, d ->
                        ch.consume()
                        val dn = Offset(d.x / fit.width, d.y / fit.height)
                        if (dragMode == 1) {
                            crop = crop.translate(dn.x.coerceIn(-crop.left, 1f - crop.right), dn.y.coerceIn(-crop.top, 1f - crop.bottom))
                        } else if (dragMode >= 6) {
                            val flat = dragMode == 6 || dragMode == 8
                            val old = when (dragMode) { 6 -> crop.left; 7 -> crop.top; 8 -> crop.right; else -> crop.bottom }
                            val sg = edges.suggest
                            val ex = listOf(0f, 1f) + (if (sg == null) emptyList() else if (flat) listOf(sg.left, sg.right) else listOf(sg.top, sg.bottom))
                            val v = imgSnap((old + if (flat) dn.x else dn.y).coerceIn(0f, 1f), if (flat) edges.cols else edges.rows, ex, 4.dp.toPx() / (if (flat) fit.width else fit.height))
                            crop = when (dragMode) {
                                6 -> crop.copy(left = min(v, crop.right - .04f)); 7 -> crop.copy(top = min(v, crop.bottom - .04f))
                                8 -> crop.copy(right = max(v, crop.left + .04f)); else -> crop.copy(bottom = max(v, crop.top + .04f))
                            }
                        } else if (dragMode >= 2) {
                            val mv = when (dragMode) { 2 -> Offset(crop.left, crop.top); 3 -> Offset(crop.right, crop.top); 4 -> Offset(crop.left, crop.bottom); else -> Offset(crop.right, crop.bottom) }
                            val fx = when (dragMode) { 2 -> Offset(crop.right, crop.bottom); 3 -> Offset(crop.left, crop.bottom); 4 -> Offset(crop.right, crop.top); else -> Offset(crop.left, crop.top) }
                            var np = Offset((mv.x + dn.x).coerceIn(0f, 1f), (mv.y + dn.y).coerceIn(0f, 1f))
                            if (ratio > 0) np = imgLock(fx.x, fx.y, np.x, np.y, ImgRatios[ratio] * st.bmp.height / st.bmp.width)
                            else {
                                // corners stick to the picture's own edges (bars, cards) and to the suggestion
                                val sg = edges.suggest
                                val ex = listOf(0f, 1f) + (if (sg != null) listOf(sg.left, sg.right) else emptyList())
                                val ey = listOf(0f, 1f) + (if (sg != null) listOf(sg.top, sg.bottom) else emptyList())
                                np = Offset(imgSnap(np.x, edges.cols, ex, 14.dp.toPx() / fit.width), imgSnap(np.y, edges.rows, ey, 14.dp.toPx() / fit.height))
                            }
                            if (abs(np.x - fx.x) >= .04f && abs(np.y - fx.y) >= .04f) crop = Rect(min(fx.x, np.x), min(fx.y, np.y), max(fx.x, np.x), max(fx.y, np.y))
                        }
                    })
            } else if (tab == 3) {
                detectDragGestures(
                    onDragStart = { p -> live = listOf(toN(p)) },
                    onDragEnd = { if (live.isNotEmpty()) st.addStroke(ImgStroke(color, pen, live)); live = emptyList() },
                    onDragCancel = { live = emptyList() },
                    onDrag = { ch, _ -> ch.consume(); live = live + toN(ch.position) })
            } else if (tab == 4) {
                detectTapGestures { p ->
                    val n = toN(p)
                    val x = n.x * st.bmp.width; val y = n.y * st.bmp.height
                    val grow = 10.dp.toPx() * st.bmp.width / fit.width
                    val hit = lines?.filter { x >= it.box.left - grow && x <= it.box.right + grow && y >= it.box.top - grow && y <= it.box.bottom + grow }
                        ?.minByOrNull { abs(it.box.centerY() - y) } ?: return@detectTapGestures
                    // a changed line is kept first; the picture is then read again and the next tap picks from it
                    if (preview != null) commitText() else { typed = hit.text; picked = hit }
                }
            }
        }) {
            val fit = imgFit(size.width, size.height, st.bmp.width, st.bmp.height)
            drawImage(preview?.takeIf { tab == 4 }?.asImageBitmap() ?: img, dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()), dstSize = IntSize(fit.width.roundToInt(), fit.height.roundToInt()), colorFilter = cf, filterQuality = FilterQuality.Medium)
            st.strokes.forEach { imgStrokeLine(it.pts, Color(it.color), max(1f, it.w * fit.width), fit) }
            if (live.isNotEmpty()) imgStrokeLine(live, Color(color), max(1f, pen * fit.width), fit)
            if (tab == 4) lines?.forEach { l ->
                val s = fit.width / st.bmp.width
                val on = l === picked
                if (!on || preview == null) drawRect(acc.copy(alpha = if (on) 1f else .55f), Offset(fit.left + l.box.left * s, fit.top + l.box.top * s),
                    Size(l.box.width() * s, l.box.height() * s), style = Stroke((if (on) 2.dp else 1.dp).toPx()))
            }
            if (tab == 0) {
                val l = fit.left + crop.left * fit.width; val r = fit.left + crop.right * fit.width
                val t = fit.top + crop.top * fit.height; val bt = fit.top + crop.bottom * fit.height
                val dim = Color.Black.copy(alpha = .55f)
                drawRect(dim, Offset(fit.left, fit.top), Size(fit.width, t - fit.top))
                drawRect(dim, Offset(fit.left, bt), Size(fit.width, fit.bottom - bt))
                drawRect(dim, Offset(fit.left, t), Size(l - fit.left, bt - t))
                drawRect(dim, Offset(r, t), Size(fit.right - r, bt - t))
                val thin = Color.White.copy(alpha = .4f)
                for (i in 1..2) {
                    drawLine(thin, Offset(l + (r - l) * i / 3f, t), Offset(l + (r - l) * i / 3f, bt), 1.dp.toPx())
                    drawLine(thin, Offset(l, t + (bt - t) * i / 3f), Offset(r, t + (bt - t) * i / 3f), 1.dp.toPx())
                }
                drawRect(Color.White, Offset(l, t), Size(r - l, bt - t), style = Stroke(2.dp.toPx()))
                // square corners (an L in each) and a short bar in the middle of every side, as a lens draws its frame
                val arm = min(22.dp.toPx(), min(r - l, bt - t) / 3f); val thick = 5.dp.toPx(); val o = thick / 2f - 1.dp.toPx()
                fun bar(x0: Float, y0: Float, x1: Float, y1: Float) = drawRect(Color.White, Offset(x0, y0), Size(x1 - x0, y1 - y0))
                for ((cx, sx) in listOf(l - o to 1f, r + o to -1f)) for ((cy, sy) in listOf(t - o to 1f, bt + o to -1f)) {
                    bar(min(cx - sx * thick / 2f, cx + sx * arm), cy - thick / 2f, max(cx - sx * thick / 2f, cx + sx * arm), cy + thick / 2f)
                    bar(cx - thick / 2f, min(cy, cy + sy * arm), cx + thick / 2f, max(cy, cy + sy * arm))
                }
                if (r - l > arm * 3.4f) for (y in listOf(t - o, bt + o)) bar((l + r) / 2f - arm / 2f, y - thick / 2f, (l + r) / 2f + arm / 2f, y + thick / 2f)
                if (bt - t > arm * 3.4f) for (x in listOf(l - o, r + o)) bar(x - thick / 2f, (t + bt) / 2f - arm / 2f, x + thick / 2f, (t + bt) / 2f + arm / 2f)
            }
        }
        if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center).size(32.dp), color = acc, strokeWidth = 3.dp)
    }

    Column(Modifier.fillMaxWidth().background(T.panel).padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 92.dp), verticalArrangement = Arrangement.Center) {
        when (tab) {
            0 -> {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    edges.suggest?.let { sg -> PChip(ratio == 0 && crop == sg, tr("Auto", "Otomatik")) { ratio = 0; crop = sg } }
                    ImgRatioNames.forEachIndexed { i, n ->
                        PChip(ratio == i, n) { ratio = i; crop = if (i == 0) crop else imgRatioRect(ImgRatios[i], st.bmp.width, st.bmp.height) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    ImgIcBtn({ st.rotate(-90f) }) { Icon(Icons.Outlined.RotateLeft, null, Modifier.size(24.dp), T.text) }
                    ImgIcBtn({ st.rotate(90f) }) { Icon(Icons.Outlined.RotateRight, null, Modifier.size(24.dp), T.text) }
                    ImgIcBtn({ st.flip(true) }) { Icon(Icons.Outlined.Flip, null, Modifier.size(24.dp), T.text) }
                    ImgIcBtn({ st.flip(false) }) { Icon(Icons.Outlined.Flip, null, Modifier.size(24.dp).rotate(90f), T.text) }
                    val full = crop.left <= .001f && crop.top <= .001f && crop.right >= .999f && crop.bottom >= .999f
                    ImgIcBtn({ if (!full) st.crop(crop) }, bg = if (full) Color.Transparent else acc.copy(alpha = .25f)) { Icon(Icons.Outlined.Check, null, Modifier.size(24.dp), if (full) T.sub.copy(alpha = .4f) else T.text) }
                }
            }
            1 -> {
                val sc = SliderDefaults.colors(thumbColor = acc, activeTrackColor = acc)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WbSunny, null, Modifier.size(22.dp), T.text); Spacer(Modifier.width(10.dp))
                    Slider(st.br, { v -> st.tweak { st.br = v } }, Modifier.weight(1f), valueRange = -.5f..0.5f, onValueChangeFinished = { st.endTweak() }, colors = sc)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Contrast, null, Modifier.size(22.dp), T.text); Spacer(Modifier.width(10.dp))
                    Slider(st.ct, { v -> st.tweak { st.ct = v } }, Modifier.weight(1f), valueRange = .5f..1.5f, onValueChangeFinished = { st.endTweak() }, colors = sc)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Palette, null, Modifier.size(22.dp), T.text); Spacer(Modifier.width(10.dp))
                    Slider(st.sat, { v -> st.tweak { st.sat = v } }, Modifier.weight(1f), valueRange = 0f..2f, onValueChangeFinished = { st.endTweak() }, colors = sc)
                }
            }
            2 -> {
                val names = listOf(tr("Original", "Orijinal"), tr("Mono", "Siyah beyaz"), tr("Sepia", "Sepya"), tr("Warm", "Sıcak"), tr("Cool", "Soğuk"), tr("Vivid", "Canlı"))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    names.forEachIndexed { i, n -> PChip(st.fx == i, n) { if (st.fx != i) { st.push(); st.fx = i } } }
                }
                // effects that change the picture itself (shadow, dots, miniature, pixels, grain, blur); each one can be undone
                Spacer(Modifier.height(6.dp))
                val effects = listOf(tr("Shadow", "Gölge"), tr("Dots", "Nokta"), "Tilt-shift", tr("Pixels", "Piksel"), tr("Grain", "Tane"), tr("Blur", "Bulanık"))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    effects.forEachIndexed { i, n ->
                        PChip(false, n) {
                            if (!busy) {
                                busy = true
                                scope.launch {
                                    val nb = withContext(Dispatchers.Default) { runCatching { com.umutk.pulse.features.PhotoToolsCore.effect(st.current(), i) }.getOrNull() }
                                    busy = false
                                    if (nb != null) st.applyBitmap(nb) else Toast.makeText(ctx, tr("Could not apply it", "Uygulanamadı"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
            4 -> ImgTextBar(lines, if (picked == null) null else typed, { typed = it }, { commitText() }, { picked = null; preview = null })
            else -> {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ImgPenColors.forEach { c ->
                        val on = c == color
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color(c)).border(if (on) 3.dp else 1.dp, if (on) acc else T.line, CircleShape).clickable { color = c })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    ImgPenSizes.forEachIndexed { i, s ->
                        val on = s == pen
                        Box(Modifier.size(40.dp).clip(CircleShape).background(if (on) acc.copy(alpha = .22f) else Color.Transparent).clickable { pen = s }, contentAlignment = Alignment.Center) {
                            Box(Modifier.size((6 + i * 6).dp).clip(CircleShape).background(T.text))
                        }
                    }
                }
            }
        }
    }
    ImgToolStrip(tab) { if (it != tab) { commitText(); tab = it } }

    if (saveAsk) WinAlert(onDismissRequest = { saveAsk = false },
        title = { Text(tr("Save", "Kaydet")) },
        text = { Text("${src.name.substringBeforeLast('.')} edited.jpg", color = T.sub, fontSize = 13.sp) },
        confirmButton = {
            Row {
                TextButton({ saveAsk = false; doSave(false) }) { Text(tr("Save copy", "Kopya kaydet")) }
                if (src.file != null) TextButton({ saveAsk = false; overAsk = true }) { Text(tr("Overwrite", "Üzerine yaz")) }
            }
        },
        dismissButton = { TextButton({ saveAsk = false }) { Text(tr("Cancel", "İptal")) } })
    if (overAsk) WinAlert(onDismissRequest = { overAsk = false },
        title = { Text(tr("Overwrite the original?", "Orijinal üzerine yazılsın mı?")) },
        text = { Text(src.name, color = T.sub, fontSize = 13.sp) },
        confirmButton = { TextButton({ overAsk = false; doSave(true) }) { Text(tr("Overwrite", "Üzerine yaz")) } },
        dismissButton = { TextButton({ overAsk = false }) { Text(tr("Cancel", "İptal")) } })
}
