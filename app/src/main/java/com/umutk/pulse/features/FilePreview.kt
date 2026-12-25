package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import com.umutk.pulse.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** Previews of PDF / Office / video / audio / APK files for the Files list: lazy (produceState dies when the row scrolls away), memory capped at 16 MB, plus a PNG disk cache. */
object FilePreviews {
    private const val PX = 400
    private val mem = object : LruCache<String, Bitmap>(MemCaches.sized(32 shl 20)) { override fun sizeOf(k: String, v: Bitmap) = v.byteCount }.also { MemCaches.add(it) }
    private val miss = HashSet<String>()
    fun trim() { mem.evictAll() }
    @OptIn(ExperimentalCoroutinesApi::class) private val io: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(2)

    val OFFICE = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp", "dotx", "docm", "xlsm", "pptm", "potx", "ppsx")
    /** App bundles that carry their icon as a picture inside (XAPK, APKM, SAI's APKS). */
    val BUNDLES = setOf("xapk", "apkm", "apks")
    /** Comic archives: their first picture. */
    val COMICS = setOf("cbz")
    /** Plain text kinds: their first lines drawn on a small page. */
    val TEXTS = setOf("txt", "md", "markdown", "log", "csv", "tsv", "rtf", "srt", "vtt", "ass", "lrc", "ini", "conf", "cfg", "properties", "nfo", "tex", "rst", "adoc", "org")
    fun supports(e: String) = e == "pdf" || e in OFFICE || e == "apk" || e in BUNDLES || e in VIDEO || e in AUDIO || e == "epub" || e in COMICS || e in TEXTS
    val VIDEO = setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "3g2", "m4v", "mts", "m2ts", "flv", "wmv", "mpg", "mpeg", "ogv")
    val AUDIO = setOf("mp3", "m4a", "m4b", "aac", "flac", "ogg", "oga", "opus", "wav", "wma", "alac", "aiff", "aif", "ape", "wv", "dsf", "mka")

    private val PIC = Regex("""\.(jpe?g|png|webp|gif|bmp)$""", RegexOption.IGNORE_CASE)

    /** The same picture as [load], waited for (the documents provider answers the phone's picker from a worker thread). */
    fun loadNow(ctx: Context, f: File): Bitmap? = if (f.isDirectory || !supports(f.extension.lowercase())) null else kotlinx.coroutines.runBlocking { load(ctx, f) }

    private fun key(f: File) = MessageDigest.getInstance("MD5").digest("v4|${com.umutk.pulse.T.dark}|${f.path}|${f.lastModified()}|${f.length()}".toByteArray()).joinToString("") { "%02x".format(it) }
    fun cached(f: File): Bitmap? = mem.get(key(f))

    suspend fun load(ctx: Context, f: File): Bitmap? = withContext(io) {
        val k = key(f)
        mem.get(k)?.let { return@withContext it }
        synchronized(miss) { if (k in miss) return@withContext null }
        val disk = File(File(ctx.cacheDir, "prev").apply { mkdirs() }, "$k.png")
        val bmp = (if (disk.exists()) runCatching { android.graphics.BitmapFactory.decodeFile(disk.path) }.getOrNull() else null)
            ?: runCatching { render(ctx, f) }.getOrNull()?.also { b -> runCatching { disk.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } } }
        if (bmp != null) mem.put(k, bmp) else synchronized(miss) { miss.add(k) }
        bmp
    }

    private fun scaled(b: Bitmap): Bitmap {
        val s = PX.toFloat() / maxOf(b.width, b.height)
        return if (s >= 1f) b else Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true)
    }

    private fun render(ctx: Context, f: File): Bitmap? {
        val e = f.extension.lowercase()
        return when {
            e == "pdf" -> pdfFirstPage(f, PX)
            e in OFFICE -> java.util.zip.ZipFile(f).use { z ->
                val en = listOf("docProps/thumbnail.jpeg", "docProps/thumbnail.jpg", "docProps/thumbnail.png", "Thumbnails/thumbnail.png").firstNotNullOfOrNull { z.getEntry(it) } ?: return null
                z.getInputStream(en).use { android.graphics.BitmapFactory.decodeStream(it) }?.let { scaled(it) }
            }
            // a bundle's own icon picture (XAPK), else the icon of its base APK (APKS / APKM have only the APKs inside)
            e in BUNDLES -> java.util.zip.ZipFile(f).use { z ->
                listOf("icon.png", "icon.webp", "icon.jpg").firstNotNullOfOrNull { z.getEntry(it) }?.let { en -> z.getInputStream(en).use { android.graphics.BitmapFactory.decodeStream(it) }?.let { return scaled(it) } }
                val apks = z.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".apk", true) }.toList()
                val base = apks.firstOrNull { it.name.substringAfterLast('/').equals("base.apk", true) }
                    ?: apks.filterNot { val n = it.name.substringAfterLast('/').lowercase(); n.startsWith("split_") || n.startsWith("config.") || ".config." in n }.maxByOrNull { it.size }
                    ?: apks.maxByOrNull { it.size } ?: return null
                val tmp = File(File(ctx.cacheDir, "prev_apk").apply { mkdirs() }, "b_" + System.nanoTime() + ".apk")
                try {
                    z.getInputStream(base).use { i -> tmp.outputStream().use { i.copyTo(it) } }
                    apkIcon(ctx, tmp.path)
                } finally { tmp.delete() }
            }
            e in TEXTS -> textPage(f)
            e == "epub" -> java.util.zip.ZipFile(f).use { z -> epubCover(z)?.let { en -> z.getInputStream(en).use { small(it.readBytes()) } } }
            e in COMICS -> java.util.zip.ZipFile(f).use { z ->
                val en = z.entries().asSequence().filter { !it.isDirectory && PIC.containsMatchIn(it.name) && !it.name.substringAfterLast('/').startsWith(".") }.minByOrNull { it.name.lowercase() } ?: return null
                z.getInputStream(en).use { small(it.readBytes()) }
            }
            e == "apk" -> apkIcon(ctx, f.path)
            e in VIDEO || e in AUDIO -> {
                val m = android.media.MediaMetadataRetriever()
                try {
                    m.setDataSource(f.path)
                    (if (e in AUDIO) m.embeddedPicture?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) } else m.getFrameAtTime(1_000_000))?.let { scaled(it) }
                } finally { runCatching { m.release() } }
            }
            else -> null
        }
    }

    /** The icon of the APK at [path]: its own icon resource read at a high density (loadIcon gave the grey default for some), else loadIcon. */
    fun apkIcon(ctx: Context, path: String): Bitmap? {
        val pm = ctx.packageManager
        val pi = pm.getPackageArchiveInfo(path, 0) ?: return null
        val ai = pi.applicationInfo ?: return null
        ai.sourceDir = path; ai.publicSourceDir = path
        val d = runCatching { if (ai.icon != 0) pm.getResourcesForApplication(ai).getDrawableForDensity(ai.icon, android.util.DisplayMetrics.DENSITY_XXXHIGH, null) else null }.getOrNull()
            ?: runCatching { ai.loadIcon(pm) }.getOrNull() ?: return null
        val b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, 256, 256); d.draw(Canvas(b)); return b
    }

    /** The first lines of a text file on a small page, black in a dark look (RTF without its control words). */
    private fun textPage(f: File): Bitmap? {
        if (f.length() <= 0) return null
        var raw = f.inputStream().use { i -> val buf = ByteArray(6000); val n = i.read(buf); if (n <= 0) "" else String(buf, 0, n, Charsets.UTF_8) }
        if (f.extension.equals("rtf", true)) raw = raw.replace(Regex("""\\[a-z]+-?\d* ?|[{}]"""), "")
        val src = raw.lines().map { it.replace("\t", "  ").trimEnd() }.dropWhile { it.isEmpty() }.dropLastWhile { it.isEmpty() }.take(30)
        if (src.isEmpty()) return null
        // a short text is written larger, with free lines above it; its long lines go on in the next one
        val k = previewScale(src.count { it.isNotEmpty() }, 1, 48).let { if (src.sumOf { l -> 1 + l.length / 26 } > 14) 1f else it }
        val w = 450; val h = 600; val dark = com.umutk.pulse.T.dark
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); b.eraseColor(if (dark) AColor.BLACK else AColor.WHITE)
        val c = Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0xFFEDEDED.toInt() else 0xFF222222.toInt(); textSize = 19f * k }
        val step = 25f * k; var y = 38f + (if (k > 1.2f) step * 2.5f else 0f)
        for (l in src) {
            var rest = l
            do {
                val n = p.breakText(rest, true, w - 42f, null).coerceAtLeast(1).coerceAtMost(rest.length)
                val cut = if (n < rest.length) rest.lastIndexOf(' ', n).takeIf { it > n / 2 } ?: n else n
                c.drawText(rest, 0, cut, 21f, y, p); y += step; rest = rest.substring(cut).trimStart()
            } while (rest.isNotEmpty() && y < h + step)
            if (y > h + step) break
        }
        return b
    }

    /** A picture read at about the preview's size (a book cover or a comic page can be many megapixels). */
    private fun small(bytes: ByteArray): Bitmap? {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        var ss = 1
        while (maxOf(o.outWidth, o.outHeight) / (ss * 2) >= PX) ss *= 2
        return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })?.let { scaled(it) }
    }

    /** An EPUB's cover: the picture its package file names as the cover, else the first picture whose name says cover. */
    private fun epubCover(z: java.util.zip.ZipFile): java.util.zip.ZipEntry? {
        val container = z.getEntry("META-INF/container.xml")?.let { en -> z.getInputStream(en).use { String(it.readBytes()) } }
        val opfPath = container?.let { Regex("""full-path\s*=\s*"([^"]+)"""").find(it)?.groupValues?.get(1) }
        val opf = opfPath?.let { z.getEntry(it) }?.let { en -> z.getInputStream(en).use { String(it.readBytes()) } }
        if (opf != null && opfPath != null) {
            val base = opfPath.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
            val items = Regex("""<item\b[^>]*>""").findAll(opf).map { it.value }.toList()
            fun attr(tag: String, n: String) = Regex("""\b$n\s*=\s*"([^"]*)"""").find(tag)?.groupValues?.get(1)
            // EPUB 3: properties="cover-image"; EPUB 2: <meta name="cover" content="the item's id">
            val coverId = Regex("""<meta\b[^>]*name\s*=\s*"cover"[^>]*>""").find(opf)?.value?.let { attr(it, "content") }
            val item = items.firstOrNull { attr(it, "properties")?.split(' ')?.contains("cover-image") == true }
                ?: coverId?.let { id -> items.firstOrNull { attr(it, "id") == id } }
            item?.let { attr(it, "href") }?.let { href ->
                val path = java.net.URLDecoder.decode(base + href, "UTF-8")
                val norm = java.io.File("/" + path).normalize().path.removePrefix("/")
                (z.getEntry(norm) ?: z.getEntry(path))?.let { return it }
            }
        }
        return z.entries().asSequence().filter { !it.isDirectory && PIC.containsMatchIn(it.name) && it.name.contains("cover", true) }.firstOrNull()
    }
}

/** The preview of a non-image file (null until decoded, or when there is none). */
@Composable
fun exPreview(f: File): ImageBitmap? {
    if (!FilesPrefs.previews || f.isDirectory || !FilePreviews.supports(f.extension.lowercase())) return null
    val ctx = LocalContext.current
    val first = remember(f.path) { FilePreviews.cached(f)?.asImageBitmap() }
    return produceState(first, f.path) { if (value == null) value = FilePreviews.load(ctx, f)?.asImageBitmap() }.value
}

private class Badge(val color: Color, val glyph: ImageVector)

/** The colour and glyph of a file type (the same as the badges of Files), for other places that show files (the keyboard's file suggestion). Null for a type with none. */
fun exBadgeOf(ext: String): Pair<Color, ImageVector>? = badgeOf(File("x." + ext.lowercase()))?.let { it.color to it.glyph }

private fun badgeOf(f: File): Badge? {
    if (f.isDirectory) return null
    return when (f.extension.lowercase()) {
        "pdf" -> Badge(Color(0xFFD93025), Icons.Outlined.PictureAsPdf)
        "doc", "docx", "odt", "rtf", "dotx" -> Badge(Color(0xFF2B579A), Icons.Outlined.Description)
        "xls", "xlsx", "ods", "csv", "tsv" -> Badge(Color(0xFF1E7145), Icons.Outlined.TableChart)
        "ppt", "pptx", "odp" -> Badge(Color(0xFFD24726), Icons.Outlined.Slideshow)
        "txt", "md", "log", "lrc" -> Badge(Color(0xFF757575), Icons.Outlined.Notes)
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "jar", "zst", "lz4", "tgz", "cab" -> Badge(Color(0xFF8D6E63), Icons.Outlined.FolderZip)
        "mp3", "m4a", "m4b", "aac", "wav", "flac", "ogg", "oga", "opus", "wma", "alac", "aiff", "aif", "ape", "wv", "dsf", "mka", "amr", "mid", "midi" -> Badge(Color(0xFF8E44AD), Icons.Outlined.MusicNote)
        "mp4", "mkv", "webm", "avi", "mov", "3gp", "3g2", "m4v", "mts", "m2ts", "flv", "wmv", "mpg", "mpeg", "ogv" -> Badge(Color(0xFFE91E63), Icons.Outlined.PlayArrow)
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif", "svg", "ico", "tif", "tiff", "dng", "raw" -> Badge(Color(0xFF00897B), Icons.Outlined.Image)
        "apk", "apks", "xapk", "apkm" -> Badge(Color(0xFF3DDC84), Icons.Outlined.Android)
        "json", "xml", "html", "htm", "js", "ts", "kt", "kts", "java", "py", "sh", "css", "yml", "yaml", "c", "cpp", "h", "rs", "go", "toml", "ini", "conf", "gradle", "sql", "php", "rb", "lua", "bat", "ps1" -> Badge(Color(0xFF455A64), Icons.Outlined.Code)
        "epub", "mobi", "azw", "azw3", "fb2", "djvu", "cbz", "cbr" -> Badge(Color(0xFF6D4C41), Icons.Outlined.Book)
        "ttf", "otf", "woff", "woff2" -> Badge(Color(0xFF5E35B1), Icons.Outlined.TextFields)
        "iso", "img" -> Badge(Color(0xFF546E7A), Icons.Outlined.Album)
        "vcf" -> Badge(Color(0xFF1E88E5), Icons.Outlined.Person)
        "ics" -> Badge(Color(0xFF1E88E5), Icons.Outlined.Event)
        "torrent" -> Badge(Color(0xFF43A047), Icons.Outlined.Download)
        else -> null
    }
}

/** [content] with a small file-type badge at its bottom-right corner (files only; round in Material, square in the Windows looks). */
@Composable
fun ExBadged(f: File, size: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    val b = if (FilesPrefs.previews) badgeOf(f) else null
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        content()
        if (b != null) Box(Modifier.align(Alignment.BottomEnd).size(17.dp).clip(if (com.umutk.pulse.T.material) RoundedCornerShape(50) else RoundedCornerShape(2.dp)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .4f), if (com.umutk.pulse.T.material) RoundedCornerShape(50) else RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
            Icon(b.glyph, null, Modifier.size(12.dp), Color.White)
        }
        // a locked folder carries a padlock
        if (f.isDirectory) LockBadge(f, (size.value * .42f).coerceIn(12f, 20f).dp, Modifier.align(Alignment.BottomEnd))
        // locked against deletion
        KeepBadge(f, (size.value * .36f).coerceIn(12f, 18f).dp, Modifier.align(Alignment.TopStart))
    }
}
