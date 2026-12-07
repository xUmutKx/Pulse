package com.umutk.pulse

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfDocument
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Decodes a camera photo (EXIF rotation applied), downsampled so the longest side is at most [maxSide] px. */
fun docScanDecode(f: File, maxSide: Int = 1800): Bitmap = if (android.os.Build.VERSION.SDK_INT < 28) docScanDecodeOld(f, maxSide) else ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ ->
    val s = maxOf(info.size.width, info.size.height) / maxSide.toFloat()
    if (s > 1f) d.setTargetSize((info.size.width / s).toInt(), (info.size.height / s).toInt())
    d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE) // software pixels, so getPixels works
}

/** The same for Android 5 to 8: the factory decodes at a smaller size and the EXIF turn is applied by hand. */
private fun docScanDecodeOld(f: File, maxSide: Int): Bitmap {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(f.path, o)
    var step = 1
    while (maxOf(o.outWidth, o.outHeight) / (step * 2) >= maxSide) step *= 2
    val raw = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = step }) ?: throw IOException("Could not read the picture")
    val deg = when (runCatching { android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    if (deg == 0f) return raw
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, android.graphics.Matrix().apply { postRotate(deg) }, true)
}

/** Grayscale, then a levels stretch: the 2nd..98th percentile of luminance becomes 0..255 (paper goes white, ink dark). */
fun docScanEnhance(src: Bitmap): Bitmap {
    val w = src.width; val h = src.height
    val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    val gray = IntArray(px.size) { i -> val c = px[i]; ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000 }
    val hist = IntArray(256).also { hh -> gray.forEach { hh[it]++ } }
    fun level(p: Double): Int {
        var acc = 0; val cut = gray.size * p
        for (v in 0..255) { acc += hist[v]; if (acc >= cut) return v }
        return 255
    }
    val lo = level(0.02); val hi = level(0.98).coerceAtLeast(lo + 1)
    val lut = IntArray(256) { v -> ((v - lo) * 255 / (hi - lo)).coerceIn(0, 255) }
    val out = IntArray(px.size) { i -> val g = lut[gray[i]]; (0xFF shl 24) or (g shl 16) or (g shl 8) or g }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

/** Colour scan: one levels stretch on the brightness (paper goes white, ink dark) applied to all three channels, so colours stay true, then a little more colour. */
fun docScanColor(src: Bitmap): Bitmap {
    val w = src.width; val h = src.height
    val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    val hist = IntArray(256)
    for (c in px) hist[((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000]++
    fun level(p: Double): Int { var acc = 0; val cut = px.size * p; for (v in 0..255) { acc += hist[v]; if (acc >= cut) return v }; return 255 }
    val lo = level(0.02); val hi = level(0.97).coerceAtLeast(lo + 1)
    val lut = IntArray(256) { v -> ((v - lo) * 255 / (hi - lo)).coerceIn(0, 255) }
    val out = IntArray(px.size) { i ->
        val c = px[i]
        val r = lut[c shr 16 and 0xFF]; val g = lut[c shr 8 and 0xFF]; val b = lut[c and 0xFF]
        val l = (r * 299 + g * 587 + b * 114) / 1000
        fun sat(v: Int) = (l + (v - l) * 1.18f).toInt().coerceIn(0, 255)
        (0xFF shl 24) or (sat(r) shl 16) or (sat(g) shl 8) or sat(b)
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

/** Black and white scan: the stretched grey, pushed to clean white paper and solid ink. */
fun docScanBw(src: Bitmap): Bitmap {
    val g = docScanEnhance(src)
    val w = g.width; val h = g.height
    val px = IntArray(w * h).also { g.getPixels(it, 0, w, 0, 0, w, h) }
    for (i in px.indices) { val v = px[i] and 0xFF; val o = if (v > 175) 255 else if (v < 95) 0 else (v - 95) * 255 / 80; px[i] = (0xFF shl 24) or (o shl 16) or (o shl 8) or o }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/** The looks a scanned page can have. */
enum class DocFilter(val en: String, val tr: String) {
    COLOUR("Colour", "Renkli"), ORIGINAL("Original", "Orijinal"), GREY("Grey", "Gri"), CLEAN("Clean", "Temiz"), BW("Black & white", "Siyah beyaz"), LIGHT("Light", "Aydınlık")
}

/** Applies [f] to a flattened page. */
fun docScanFilter(src: Bitmap, f: DocFilter): Bitmap = when (f) {
    DocFilter.COLOUR -> docScanColor(src)
    DocFilter.ORIGINAL -> src
    DocFilter.GREY -> docScanEnhance(src)
    DocFilter.CLEAN -> docScanClean(src)
    DocFilter.BW -> docScanBw(src)
    DocFilter.LIGHT -> docScanLight(src)
}

/** Light: the colours stay, shadows are lifted and the paper goes white (a gamma and a gain on every channel). */
fun docScanLight(src: Bitmap): Bitmap {
    val w = src.width; val h = src.height
    val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    val lut = IntArray(256) { v -> (255.0 * Math.pow(v / 255.0, 0.62) * 1.08).toInt().coerceIn(0, 255) }
    for (i in px.indices) { val c = px[i]; px[i] = (0xFF shl 24) or (lut[c shr 16 and 0xFF] shl 16) or (lut[c shr 8 and 0xFF] shl 8) or lut[c and 0xFF] }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Clean: each pixel is compared with the average of the area around it (an integral image), so an uneven light or a shadow across the page does not turn
 * part of it grey or black. Paper goes white, writing keeps its grey strokes (not the hard black and white of the B&W look).
 */
fun docScanClean(src: Bitmap): Bitmap {
    val w = src.width; val h = src.height
    val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    val g = IntArray(px.size) { i -> val c = px[i]; ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000 }
    val iw = w + 1
    val integ = LongArray(iw * (h + 1))
    for (y in 0 until h) { var row = 0L; for (x in 0 until w) { row += g[y * w + x]; integ[(y + 1) * iw + x + 1] = integ[y * iw + x + 1] + row } }
    val r = (maxOf(w, h) / 24).coerceAtLeast(6)
    for (y in 0 until h) {
        val y0 = (y - r).coerceAtLeast(0); val y1 = (y + r + 1).coerceAtMost(h)
        for (x in 0 until w) {
            val x0 = (x - r).coerceAtLeast(0); val x1 = (x + r + 1).coerceAtMost(w)
            val area = (x1 - x0) * (y1 - y0)
            val mean = (integ[y1 * iw + x1] - integ[y0 * iw + x1] - integ[y1 * iw + x0] + integ[y0 * iw + x0]) / area
            val v = g[y * w + x]
            // at or above 92% of the local average: paper. Below it: darker the further it falls.
            val o = if (v >= mean * 0.92) 255 else (255 - (mean * 0.92 - v) * 255 / (mean * 0.5 + 1)).toInt().coerceIn(0, 255)
            px[y * w + x] = (0xFF shl 24) or (o shl 16) or (o shl 8) or o
        }
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/** Cuts [pct] percent from every side of a flattened page (the rim of the table or a shadow the corner search left in). */
fun docScanTrim(src: Bitmap, pct: Int): Bitmap {
    if (pct <= 0) return src
    val dx = (src.width * pct / 100f).toInt(); val dy = (src.height * pct / 100f).toInt()
    if (src.width - 2 * dx < 100 || src.height - 2 * dy < 100) return src
    return Bitmap.createBitmap(src, dx, dy, src.width - 2 * dx, src.height - 2 * dy)
}

/**
 * Finds the page in the photo and straightens it: the bright paper area is cut out from a small copy (a brightness threshold, the biggest connected
 * region), its four corners are the extremes along both diagonals, and a perspective warp turns that quadrilateral into a flat rectangle.
 * A photo where no clear page is found (the page fills the frame, or sits on a light table) is returned as it is.
 */
fun docScanCrop(src: Bitmap): Bitmap = docScanCorners(src)?.let { docScanWarp(src, it) } ?: src

/** The whole photo as a quadrilateral (top-left, top-right, bottom-right, bottom-left), the start when no page was found. */
fun docScanFullQuad(src: Bitmap) = floatArrayOf(0f, 0f, src.width.toFloat(), 0f, src.width.toFloat(), src.height.toFloat(), 0f, src.height.toFloat())

/** Turns the quadrilateral [q] (tl, tr, br, bl in photo pixels) into a flat rectangle. */
fun docScanWarp(src: Bitmap, q: FloatArray): Bitmap {
    fun dist(i: Int, j: Int) = kotlin.math.hypot((q[i] - q[j]).toDouble(), (q[i + 1] - q[j + 1]).toDouble()).toFloat()
    val ow = ((dist(0, 2) + dist(6, 4)) / 2f).toInt(); val oh = ((dist(0, 6) + dist(2, 4)) / 2f).toInt()
    if (ow < 50 || oh < 50) return src
    val out = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
    val m = android.graphics.Matrix()
    m.setPolyToPoly(q, 0, floatArrayOf(0f, 0f, ow.toFloat(), 0f, ow.toFloat(), oh.toFloat(), 0f, oh.toFloat()), 0, 4)
    android.graphics.Canvas(out).drawBitmap(src, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    return out
}

/** The four corners of the page found in [src] (tl, tr, br, bl in photo pixels), or null when no clear page is there. */
fun docScanCorners(src: Bitmap): FloatArray? {
    val sc = 480f / maxOf(src.width, src.height)
    if (sc >= 1f) return null
    val sw = (src.width * sc).toInt().coerceAtLeast(8); val sh = (src.height * sc).toInt().coerceAtLeast(8)
    val small = Bitmap.createScaledBitmap(src, sw, sh, true)
    val px = IntArray(sw * sh).also { small.getPixels(it, 0, sw, 0, 0, sw, sh) }
    val lum = IntArray(px.size) { i -> val c = px[i]; ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000 }
    // Otsu threshold
    val hist = IntArray(256).also { hh -> lum.forEach { hh[it]++ } }
    var sum = 0L; for (v in 0..255) sum += v.toLong() * hist[v]
    var wB = 0L; var sB = 0L; var best = 0.0; var thr = 128
    for (v in 0..255) { wB += hist[v]; if (wB == 0L) continue; val wF = lum.size - wB; if (wF == 0L) break; sB += v.toLong() * hist[v]
        val mB = sB.toDouble() / wB; val mF = (sum - sB).toDouble() / wF; val bt = wB.toDouble() * wF * (mB - mF) * (mB - mF); if (bt > best) { best = bt; thr = v } }
    // biggest connected bright region (4-neighbour flood fill)
    val seen = BooleanArray(px.size); var bestRegion = IntArray(0)
    val stack = IntArray(px.size)
    for (start in px.indices) {
        if (seen[start] || lum[start] <= thr) continue
        var sp = 0; stack[sp++] = start; seen[start] = true; val region = ArrayList<Int>()
        while (sp > 0) {
            val i = stack[--sp]; region.add(i); val x = i % sw; val y = i / sw
            if (x > 0 && !seen[i - 1] && lum[i - 1] > thr) { seen[i - 1] = true; stack[sp++] = i - 1 }
            if (x < sw - 1 && !seen[i + 1] && lum[i + 1] > thr) { seen[i + 1] = true; stack[sp++] = i + 1 }
            if (y > 0 && !seen[i - sw] && lum[i - sw] > thr) { seen[i - sw] = true; stack[sp++] = i - sw }
            if (y < sh - 1 && !seen[i + sw] && lum[i + sw] > thr) { seen[i + sw] = true; stack[sp++] = i + sw }
        }
        if (region.size > bestRegion.size) bestRegion = region.toIntArray()
    }
    val frac = bestRegion.size.toFloat() / px.size
    if (frac < .2f || frac > .96f) return null
    var tl = 0; var br = 0; var tr = 0; var bl = 0
    var mnS = Int.MAX_VALUE; var mxS = Int.MIN_VALUE; var mnD = Int.MAX_VALUE; var mxD = Int.MIN_VALUE
    for (i in bestRegion) { val x = i % sw; val y = i / sw; val s = x + y; val d = x - y
        if (s < mnS) { mnS = s; tl = i }; if (s > mxS) { mxS = s; br = i }; if (d > mxD) { mxD = d; tr = i }; if (d < mnD) { mnD = d; bl = i } }
    fun pt(i: Int) = floatArrayOf((i % sw) / sc, (i / sw) / sc)
    val a = pt(tl); val b = pt(tr); val c = pt(br); val d = pt(bl)
    fun dist(p: FloatArray, q: FloatArray) = kotlin.math.hypot((p[0] - q[0]).toDouble(), (p[1] - q[1]).toDouble()).toFloat()
    val ow = ((dist(a, b) + dist(d, c)) / 2f).toInt(); val oh = ((dist(a, d) + dist(b, c)) / 2f).toInt()
    if (ow < 200 || oh < 200) return null
    return floatArrayOf(a[0], a[1], b[0], b[1], c[0], c[1], d[0], d[1])
}

/** The photo with the four corner handles of the page: drag a handle to fix a corner the search missed. */
@Composable
fun DocCornerEditor(photo: Bitmap, quad: FloatArray, onQuad: (FloatArray) -> Unit) {
    val img = remember(photo) { photo.asImageBitmap() }
    val accent = com.umutk.pulse.Look.accent
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wPx = constraints.maxWidth.toFloat()
        val k = wPx / photo.width
        val hDp = with(androidx.compose.ui.platform.LocalDensity.current) { (photo.height * k).toDp() }
        var drag by remember { mutableIntStateOf(-1) }
        val cur by androidx.compose.runtime.rememberUpdatedState(quad)
        val set by androidx.compose.runtime.rememberUpdatedState(onQuad)
        androidx.compose.foundation.Canvas(
            Modifier.fillMaxWidth().height(hDp).pointerInput(photo) {
                detectDragGestures(
                    onDragStart = { p ->
                        // the nearest corner follows the finger
                        drag = (0..3).minByOrNull { i -> kotlin.math.hypot((cur[i * 2] * k - p.x).toDouble(), (cur[i * 2 + 1] * k - p.y).toDouble()) } ?: -1
                    },
                    onDragEnd = { drag = -1 }, onDragCancel = { drag = -1 },
                ) { ch, d ->
                    ch.consume()
                    if (drag >= 0) {
                        val q = cur.copyOf()
                        q[drag * 2] = (q[drag * 2] + d.x / k).coerceIn(0f, photo.width.toFloat())
                        q[drag * 2 + 1] = (q[drag * 2 + 1] + d.y / k).coerceIn(0f, photo.height.toFloat())
                        set(q)
                    }
                }
            }
        ) {
            drawImage(img, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()))
            val pts = (0..3).map { androidx.compose.ui.geometry.Offset(quad[it * 2] * k, quad[it * 2 + 1] * k) }
            val path = androidx.compose.ui.graphics.Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }
            // outside the page is dimmed, the edge is drawn in the accent
            drawPath(androidx.compose.ui.graphics.Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)); addPath(path); fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd }, androidx.compose.ui.graphics.Color.Black.copy(alpha = .45f))
            drawPath(path, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
            pts.forEachIndexed { i, p ->
                drawCircle(androidx.compose.ui.graphics.Color.White, radius = (if (i == drag) 16 else 12).dp.toPx(), center = p)
                drawCircle(accent, radius = (if (i == drag) 12 else 8).dp.toPx(), center = p)
            }
        }
    }
}

/** One PDF page per scan, each page sized to its bitmap (pixels as points). */
fun docScanWritePdf(pages: List<Bitmap>, out: OutputStream, o: OtOut? = null) {
    val doc = PdfDocument()
    try {
        pages.forEachIndexed { i, b ->
            if (o != null) { doc.addPicturePage(b, i + 1, o); return@forEachIndexed }
            val page = doc.startPage(PdfDocument.PageInfo.Builder(b.width, b.height, i + 1).create())
            page.canvas.drawBitmap(b, 0f, 0f, null)
            doc.finishPage(page)
        }
        doc.writeTo(out)
    } finally { doc.close() }
}

/** Writes [name] into Download/Pulse through MediaStore (minSdk 29); returns the name. */
suspend fun docScanSave(ctx: Context, name: String, mime: String, write: (OutputStream) -> Unit): String = withContext(Dispatchers.IO) {
    if (android.os.Build.VERSION.SDK_INT < 29) {
        // before Android 10 the public Download folder is written to directly
        val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Pulse").apply { mkdirs() }
        File(dir, name).outputStream().use(write)
        return@withContext name
    }
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, name)
        put(MediaStore.Downloads.MIME_TYPE, mime)
        put(MediaStore.Downloads.RELATIVE_PATH, "Download/Pulse/")
        put(MediaStore.Downloads.IS_PENDING, 1)
    }
    val resolver = ctx.contentResolver
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IOException("Could not create $name")
    try {
        resolver.openOutputStream(uri)?.use(write) ?: throw IOException("Could not open $name for writing")
        resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
    name
}

/** Scan document: camera pages (system camera, FileProvider target) -> enhanced pages -> PDF or PNG in Download/Pulse. */
@Composable
fun DocScanPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pages = remember { mutableStateListOf<Bitmap>() }
    var shotFile by remember { mutableStateOf<File?>(null) }
    var finished by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    // the pages are kept as the straightened photo; the look (colour, grey, black and white) is applied to the preview and when saving
    var mode by remember { mutableIntStateOf(OtPrefs.filter(ctx).coerceIn(0, DocFilter.entries.size - 1)) }
    var autoCrop by remember { mutableStateOf(OtPrefs.autoCrop(ctx)) }
    val trimPct = remember { OtPrefs.trim(ctx) }
    fun shape(b: Bitmap): Bitmap = docScanFilter(b, DocFilter.entries[mode])
    // a new photo waits here with its found corners (the handles) until it is accepted
    var editPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var editQuad by remember { mutableStateOf(FloatArray(8)) }

    // a camera photo or a picture from the gallery: both become a page the same way
    fun addPage(f: File) {
        busy = true
        scope.launch {
            val photo = withContext(Dispatchers.IO) { runCatching { docScanDecode(f) }.getOrNull() }
            f.delete()
            if (photo == null) { busy = false; status = tr("Could not read the photo", "Fotoğraf okunamadı"); return@launch }
            if (autoCrop) {
                editQuad = withContext(Dispatchers.Default) { docScanCorners(photo) ?: docScanFullQuad(photo) }
                editPhoto = photo; busy = false
            } else { busy = false; pages.add(photo); status = tr("Page ${pages.size} added", "${pages.size}. sayfa eklendi") }
        }
    }
    fun acceptEdit() {
        val p = editPhoto ?: return
        val q = editQuad
        busy = true
        scope.launch {
            val page = withContext(Dispatchers.Default) { docScanTrim(docScanWarp(p, q), trimPct) }
            editPhoto = null; busy = false
            pages.add(page); status = tr("Page ${pages.size} added", "${pages.size}. sayfa eklendi")
        }
    }

    val shoot = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = shotFile
        shotFile = null
        if (f == null) return@rememberLauncherForActivityResult
        if (!ok) { f.delete(); status = tr("Cancelled", "İptal edildi"); return@rememberLauncherForActivityResult }
        addPage(f)
    }

    // the system picker (no storage permission needed): the picked picture is copied to the cache, then handled like a photo
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.GetContent()) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        scope.launch {
            val f = withContext(Dispatchers.IO) {
                runCatching {
                    File(ctx.cacheDir, "scan-pick-${System.currentTimeMillis()}.img").also { out ->
                        ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { i.copyTo(it) } } ?: error("cannot open")
                    }
                }.getOrNull()
            }
            if (f == null) status = tr("Could not read the picture", "Görsel okunamadı") else addPage(f)
        }
    }

    fun rotateLast(deg: Float) {
        val i = pages.lastIndex; if (i < 0) return
        val b = pages[i]
        pages[i] = Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(deg) }, true)
    }

    fun startShot() {
        if (busy) return
        // the photo goes to the app's own external files dir, which the "files" FileProvider already serves
        val uri = runCatching {
            val f = File(ctx.getExternalFilesDir(null) ?: error("no app storage"), "scan-${System.currentTimeMillis()}.jpg")
            shotFile = f
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        }.getOrNull()
        if (uri == null) { status = tr("No storage for the photo", "Fotoğraf için depolama yok"); return }
        try { shoot.launch(uri) } catch (e: Exception) { shotFile = null; status = tr("No camera app", "Kamera uygulaması yok") }
    }

    fun save(pdf: Boolean) {
        val raw = pages.toList()
        if (raw.isEmpty() || busy) return
        busy = true
        scope.launch {
            val list = withContext(Dispatchers.Default) { raw.map { shape(it) } }
            val last = list.last()
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
            val base = OtPrefs.prefix(ctx).ifEmpty { "scan" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val name = "$base-$stamp.${if (pdf) "pdf" else "png"}"
            status = try {
                withContext(Dispatchers.IO) {
                    docScanSave(ctx, name, if (pdf) "application/pdf" else "image/png") { out ->
                        if (pdf) docScanWritePdf(list, out, otOut(ctx)) else last.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
                tr("Saved to Download/Pulse: $name", "Download/Pulse içine kaydedildi: $name")
            } catch (e: Exception) {
                tr("Could not save", "Kaydedilemedi") + ": " + (e.message ?: e.javaClass.simpleName)
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            Text(tr("Scan document", "Belge tara"), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        editPhoto?.let { ph ->
            // the corners: found by themselves, moved by hand where they are off; then the page is flattened
            PCard {
                DocCornerEditor(ph, editQuad) { editQuad = it }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PButton(tr("Auto", "Otomatik"), Modifier.weight(1f), compact = true) { editQuad = docScanCorners(ph) ?: docScanFullQuad(ph) }
                    PButton(tr("Whole photo", "Tüm fotoğraf"), Modifier.weight(1f), compact = true) { editQuad = docScanFullQuad(ph) }
                    PButton(tr("Retake", "Yeniden"), Modifier.weight(1f), compact = true, danger = true) { editPhoto = null }
                }
                PButton(tr("Flatten", "Düzleştir"), Modifier.fillMaxWidth()) { acceptEdit() }
            }
            return@Column
        }
        PCard {
            val last = pages.lastOrNull()
            val shown by produceState<Bitmap?>(null, last, mode) { value = last?.let { withContext(Dispatchers.Default) { shape(it) } } }
            // the page sits on a soft shadow with rounded corners, like paper on a desk
            shown?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(6.dp).shadow(6.dp, androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)), contentScale = ContentScale.Fit) }
            if (last == null) Text(tr("No pages yet", "Henüz sayfa yok"), color = T.sub, fontSize = 13.sp)
            if (pages.isNotEmpty()) Text(tr("${pages.size} page(s)", "${pages.size} sayfa"), color = T.sub, fontSize = 12.sp)
            if (busy) Text(tr("Working...", "İşleniyor..."), color = T.sub, fontSize = 12.sp)
            if (status.isNotEmpty()) Text(status, color = T.text, fontSize = 13.sp)
        }
        // how the page looks, and whether the page is cut out of the photo
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DocFilter.entries.forEachIndexed { i, f -> PChip(mode == i, tr(f.en, f.tr)) { mode = i } }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Cut out and flatten the paper", "Kağıdı kes ve düzleştir"), color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
            PSwitch(autoCrop, { autoCrop = it })
        }
        // the last page: turn it, or throw it away
        if (pages.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Turn left", "Sola çevir"), Modifier.weight(1f), compact = true) { rotateLast(270f) }
            PButton(tr("Turn right", "Sağa çevir"), Modifier.weight(1f), compact = true) { rotateLast(90f) }
            PButton(tr("Remove page", "Sayfayı sil"), Modifier.weight(1f), compact = true, danger = true) { pages.removeAt(pages.lastIndex) }
        }
        if (!finished) {
            if (pages.isNotEmpty()) Text(tr("Add another page or finish?", "Başka sayfa eklensin mi, bitirilsin mi?"), color = T.sub, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(if (pages.isEmpty()) tr("Scan page", "Sayfa tara") else tr("Add page", "Sayfa ekle"), Modifier.weight(1f)) { startShot() }
                PButton(tr("From gallery", "Galeriden"), Modifier.weight(1f)) { if (!busy) pick.launch("image/*") }
                if (pages.isNotEmpty()) PButton(tr("Finish", "Bitir"), Modifier.weight(1f)) { finished = true }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PButton(tr("Save PDF", "PDF kaydet"), Modifier.weight(1f)) { save(true) }
                PButton(tr("Save PNG (this page)", "PNG kaydet (bu sayfa)"), Modifier.weight(1f)) { save(false) }
            }
            PButton(tr("Add page", "Sayfa ekle"), Modifier.fillMaxWidth()) { finished = false; startShot() }
        }
    }
}
