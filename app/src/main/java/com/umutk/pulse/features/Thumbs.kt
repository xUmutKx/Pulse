package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import java.security.MessageDigest

private const val PX = 320

/** Small picture previews for the file list: memory cache, then a disk cache in cacheDir/thumbs, then a sampled decode. */
object Thumbs {
    // 320 px: sharp enough for the list and the grid, a little over twice cheaper to decode, store and draw than 480 (the viewer itself decodes the original)
    // a byte budget, not a count: 480 px previews are ~0.9 MB each in memory
    private val mem = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 10).toInt().coerceAtLeast(8 shl 20)) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun trim() { mem.evictAll() }

    // a few decodes at a time, so a folder like DCIM/Camera does not swamp the IO pool
    @OptIn(ExperimentalCoroutinesApi::class)
    private val io = Dispatchers.IO.limitedParallelism(4)
    // videos, PDFs and the like decode a big frame: one at a time, so a folder of hundreds of clips cannot run the phone out of memory
    @OptIn(ExperimentalCoroutinesApi::class)
    private val heavy = Dispatchers.IO.limitedParallelism(1)

    @Volatile private var trimmed = false
    private const val MAX_BYTES = 96L shl 20

    /** The disk cache had no limit: once per run the oldest previews go until it is under 96 MB. */
    private fun trim(dir: File) = runCatching {
        val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return@runCatching
        var total = files.sumOf { it.length() }
        for (f in files) { if (total <= MAX_BYTES) break; total -= f.length(); f.delete() }
    }

    private fun key(f: File): String {
        val raw = "v4|${f.path}|${f.lastModified()}|${f.length()}"
        return MessageDigest.getInstance("MD5").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    /** The dark copy of a document's small picture, from memory. */
    fun cachedDark(f: File): ImageBitmap? = mem.get("d1" + key(f))
    /** The same, from the disk or made now. */
    suspend fun loadDark(ctx: Context, f: File): ImageBitmap? = withContext(heavy) {
        val k = "d1" + key(f)
        mem.get(k)?.let { return@withContext it }
        val disk = File(File(ctx.cacheDir, "thumbs").apply { mkdirs() }, "$k.webp")
        val bmp = runCatching { if (disk.exists()) BitmapFactory.decodeFile(disk.path) else null }.getOrNull()
            ?: runCatching { darkPage(f, if (f.extension.equals("pdf", true)) null else previewOf(ctx, f)) }.getOrNull()?.also { b ->
                runCatching { disk.outputStream().use { b.compress(if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP, 85, it) } } }
        bmp?.asImageBitmap()?.also { mem.put(k, it) }
    }

    /** The cached preview, or null while it is not decoded yet. */
    fun cached(f: File): ImageBitmap? = mem.get(key(f))

    /** Decodes (or reads back) a preview that keeps the picture's aspect ratio. Null when the device cannot decode it. */
    suspend fun load(ctx: Context, f: File): ImageBitmap? = withContext(if (f.extension.lowercase() in PV_IMAGE) io else heavy) {
        val k = key(f)
        mem.get(k)?.let { return@withContext it }
        val dir = File(ctx.cacheDir, "thumbs").apply { mkdirs() }
        if (!trimmed) { trimmed = true; trim(dir) }
        val disk = File(dir, "$k.webp")
        val bmp = runCatching { if (disk.exists()) BitmapFactory.decodeFile(disk.path) else null }.getOrNull()
            ?: runCatching {
                // keeps the aspect ratio and reads the EXIF rotation; HEIC included
                (previewOf(ctx, f) ?: if (f.extension.lowercase() !in PV_IMAGE) throw java.io.IOException("no preview") else if (android.os.Build.VERSION.SDK_INT >= 29) ThumbnailUtils.createImageThumbnail(f, Size(PX, PX), null) else decodeSmall(ctx, f)).also { b ->
                    runCatching { disk.outputStream().use { b.compress(if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP, 80, it) } }
                }
            }.getOrNull()
        bmp?.asImageBitmap()?.also { mem.put(k, it) }
    }
}

/** Older Android versions need the app decoder to apply EXIF orientation to thumbnails. */
private fun decodeSmall(ctx: Context, f: File): Bitmap =
    com.umutk.pulse.imgDecode(ctx, com.umutk.pulse.ImgSrc(android.net.Uri.fromFile(f), f, f.name), PX)
        ?: throw java.io.IOException("unreadable")

private val PV_IMAGE = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
private val PV_VIDEO = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v")
private val PV_AUDIO = setOf("mp3", "m4a", "flac", "ogg", "opus", "wav", "aac")
private val PV_ZIPDOC = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp")

/** Whether a preview can be made for [f]: pictures, video frames, the first page of a PDF, the cover of a song, an APK's icon, the thumbnail inside an Office / Open Document file. */
fun canPreview(f: File): Boolean = f.extension.lowercase().let { it in PV_IMAGE || it in PV_VIDEO || it in PV_AUDIO || it in PV_ZIPDOC || it == "pdf" || it == "apk" || (it in PV_CODE && f.length() in 1..(8L shl 20)) }

private val PV_CODE = setOf("js", "mjs", "ts", "json", "kt", "kts", "java", "py", "sh", "css", "html", "htm", "xml", "c", "cpp", "h", "cs", "go", "rs", "lua", "php", "rb", "swift", "dart", "yml", "yaml", "toml", "gradle", "sql")
private val CODE_KW = Regex("\\b(function|var|let|const|return|if|else|for|while|do|switch|case|break|continue|new|class|extends|import|export|from|this|true|false|null|undefined|typeof|try|catch|finally|throw|async|await|fun|val|private|public|static|void|int|def|package|object|when|in|of)\\b")
private val CODE_TOK = Regex("(//.*|/\\*.*?\\*/|#.*)|(\"(?:\\\\.|[^\"])*\"|'(?:\\\\.|[^'])*'|`[^`]*`)|(\\b\\d+(?:\\.\\d+)?\\b)|(\\b[A-Za-z_]\\w*(?=\\())")

/** How much larger the writing of a preview gets when the file has only a few lines ([n], the longest of [wide] letters, [fit] letters fit a line at the plain size). */
internal fun previewScale(n: Int, wide: Int, fit: Int): Float = minOf(if (n <= 3) 2.3f else if (n <= 8) 1.6f else 1f, (fit.toFloat() / wide.coerceAtLeast(1)).coerceAtLeast(if (n <= 3) 1.6f else 1f))

/** The first page of a PDF [w] pixels wide on white paper; null when it cannot be opened (a locked one). */
internal fun pdfFirstPage(f: File, w: Int): Bitmap? = runCatching {
    android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> android.graphics.pdf.PdfRenderer(fd).use { r -> r.openPage(0).use { pg ->
        val h = (w.toLong() * pg.height / pg.width.coerceAtLeast(1)).toInt().coerceIn(1, w * 5 / 2)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b -> b.eraseColor(android.graphics.Color.WHITE); pg.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) }
    } } }
}.getOrNull()

/**
 * The dark copy of a document's page, made as Office makes it: at the size Office shows it, where its photos and its text can be told apart
 * (in a small picture a photo is a few squares, and half of them were turned), and only then made small.
 */
internal fun darkPage(f: File, small: Bitmap?, w: Int = PX): Bitmap? {
    val pdf = f.extension.equals("pdf", true)
    val big = (if (pdf) pdfFirstPage(f, 1000) else small?.let { Bitmap.createScaledBitmap(it, 1000, (1000L * it.height / it.width.coerceAtLeast(1)).toInt().coerceIn(1, 2500), true).let { s -> if (s === it || s.config != Bitmap.Config.ARGB_8888 || !s.isMutable) s.copy(Bitmap.Config.ARGB_8888, true) else s } }) ?: return null
    com.umutk.pulse.smartInvert(big)
    return if (w >= 1000) big else Bitmap.createScaledBitmap(big, w, (w.toLong() * big.height / big.width).toInt().coerceIn(1, w * 3), true)
}

/** The first lines of a code file drawn small in its syntax colours on black (strings green, keywords pink, numbers blue, comments grey, calls yellow). */
private fun codePreview(f: File): Bitmap? {
    val lines = f.bufferedReader().use { r -> generateSequence { r.readLine() }.take(26).map { it.replace("\t", "  ").take(60) }.toList() }.dropLastWhile { it.isBlank() }
    if (lines.isEmpty()) return null
    val w = 320; val h = 320
    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(0xFF000000.toInt())
    val cv = android.graphics.Canvas(b)
    // a short file is written larger, with free lines above it, so its little picture is not an empty square
    val k = previewScale(lines.size, lines.maxOf { it.length }, 38)
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = android.graphics.Typeface.MONOSPACE; textSize = 11.5f * k }
    val plain = 0xFFE6EDF3.toInt(); val kw = 0xFFFF7B72.toInt(); val str = 0xFFA5D6A7.toInt(); val num = 0xFF79C0FF.toInt(); val com = 0xFF8B949E.toInt(); val call = 0xFFFFD580.toInt()
    val cw = p.measureText("m"); val top = if (k > 1.2f) 2.5f else 0f
    lines.forEachIndexed { i, line ->
        val y = (14f + (i + top) * 12.5f) * k
        if (y > h) return@forEachIndexed
        val col = IntArray(line.length) { plain }
        CODE_KW.findAll(line).forEach { m -> for (k in m.range) col[k] = kw }
        CODE_TOK.findAll(line).forEach { m ->
            val c = when { m.groups[1] != null -> com; m.groups[2] != null -> str; m.groups[3] != null -> num; else -> call }
            for (k in m.range) col[k] = c
        }
        var x = 0
        while (x < line.length) {
            var e = x; while (e < line.length && col[e] == col[x]) e++
            p.color = col[x]; cv.drawText(line, x, e, 8f + x * cw, y, p); x = e
        }
    }
    return b
}

/** A preview for the kinds that are not plain pictures; null for a picture (the caller decodes it) or when nothing could be made. */
private fun previewOf(ctx: Context, f: File): Bitmap? {
    val e = f.extension.lowercase()
    return when {
        e in PV_CODE -> runCatching { codePreview(f) }.getOrNull()
        e == "pdf" -> runCatching {
            pdfFirstPage(f, PX)
        }.getOrNull()
        e in PV_VIDEO -> runCatching {
            val m = android.media.MediaMetadataRetriever()
            try { m.setDataSource(f.path); ((if (android.os.Build.VERSION.SDK_INT >= 27) m.getScaledFrameAtTime(1_000_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320) else null) ?: m.getFrameAtTime(1_000_000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: m.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: m.getFrameAtTime(-1L))?.let { Bitmap.createScaledBitmap(it, 320, (320 * it.height / it.width.toFloat()).toInt().coerceAtLeast(1), true) } } finally { m.release() }
        }.getOrNull()
        e in PV_AUDIO -> runCatching {
            val m = android.media.MediaMetadataRetriever()
            try { m.setDataSource(f.path); m.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } } finally { m.release() }
        }.getOrNull()
        e == "apk" -> runCatching { FilePreviews.apkIcon(ctx, f.path) }.getOrNull()
        e in PV_ZIPDOC -> runCatching {
            java.util.zip.ZipFile(f).use { z ->
                val en = listOf("docProps/thumbnail.jpeg", "docProps/thumbnail.png", "Thumbnails/thumbnail.png").firstNotNullOfOrNull { z.getEntry(it) }
                en?.let { z.getInputStream(it).use { i -> BitmapFactory.decodeStream(i) } }
            }
        }.getOrNull()
        else -> null
    }
}

/** The key of the line icon for a kind of file. */
fun fileTypeKey(f: File): String = when (f.extension.lowercase()) {
    in PV_IMAGE -> "image"
    in PV_VIDEO -> "video"
    in PV_AUDIO -> "volume"
    "zip", "rar", "7z", "tar", "gz", "bz2", "xz" -> "archive"
    "xls", "xlsx", "ods", "csv" -> "table"
    "apk", "xapk", "apks" -> "apps"
    else -> "document"
}

/** The small type mark of a file: white line icon on pure black. */
@androidx.compose.runtime.Composable
fun FileTypeBadge(f: File, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, size: androidx.compose.ui.unit.Dp = 22.dp) {
    androidx.compose.foundation.layout.Box(
        modifier.size(size).clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).background(androidx.compose.ui.graphics.Color.Black)
            .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = .35f), androidx.compose.foundation.shape.RoundedCornerShape(6.dp)),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { com.umutk.pulse.PIcon(fileTypeKey(f), androidx.compose.ui.graphics.Color.White, size * 0.62f) }
}
