package com.umutk.pulse.extras.convert

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.umutk.pulse.extras.mediatools.transform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.math.ceil
import kotlin.math.max

/**
 * File conversion on the phone, with no network. [targetsOf] lists what each kind of file can become; [run] writes the result into a folder.
 * Pictures use the phone's own codecs, documents are read as paragraphs (Word, Open Document and rich text keep their tables and styles on the way to
 * DOCX), slides are drawn page by page, sheets go through the Office reader, archives are taken out and packed again. Any other file can become a ZIP.
 */
object Converter {
    private val pics = setOf("png", "jpg", "webp", "bmp", "gif", "heic", "heif", "avif")
    private val videos = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v")
    private val sounds = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac", "opus", "amr")
    private val archives = setOf("7z", "rar", "tar", "tgz", "tbz2", "txz", "gz", "bz2", "xz")
    /** Documents that are read as paragraphs. */
    private val texts = setOf("txt", "md", "log", "html", "rtf", "doc", "docx", "odt", "epub", "pdf")

    /** The kind of a file by its name, one word for the spellings of the same kind ("jpeg" is "jpg", ".tar.gz" is "tgz"). */
    fun typeOf(name: String): String {
        val n = name.lowercase(java.util.Locale.ROOT)
        return when {
            n.endsWith(".tar.gz") -> "tgz"
            n.endsWith(".tar.bz2") || n.endsWith(".tbz") -> "tbz2"
            n.endsWith(".tar.xz") -> "txz"
            else -> when (val e = n.substringAfterLast('.', "")) { "jpeg", "jfif" -> "jpg"; "htm", "xhtml" -> "html"; "markdown" -> "md"; else -> e }
        }
    }

    fun isPicture(type: String) = type in pics
    fun isVideo(type: String) = type in videos
    fun isSound(type: String) = type in sounds
    fun isArchive(type: String) = type in archives || type == "zip"

    /** What a kind of file can become, the likeliest first. Never empty: every file can at least go into a ZIP. */
    fun targetsOf(type: String): List<String> = when (type) {
        in pics -> listOf("jpg", "png", "webp", "pdf", "bmp")
        "pdf" -> listOf("docx", "jpg", "png", "txt", "epub", "html")
        "doc", "odt", "rtf" -> listOf("docx", "pdf", "txt", "epub", "html")
        in texts -> listOf("pdf", "docx", "txt", "epub", "html")
        "ppt" -> listOf("pdf", "pptx", "jpg", "png")
        "pptx" -> listOf("pdf", "jpg", "png")
        "xls" -> listOf("xlsx", "csv", "json")
        "xlsx" -> listOf("csv", "json")
        "csv", "tsv" -> listOf("xlsx", "json")
        "json" -> listOf("csv", "xlsx")
        in videos -> listOf("mp4", "m4a", "wav")
        in sounds -> listOf("m4a", "wav")
        in archives -> listOf("zip")
        "zip" -> listOf("tgz", "tar")
        else -> emptyList()
    }.filter { it != type }.let { if (isArchive(type)) it else it + "zip" }

    /** Converts [src] into [target] in [dir] and returns what was written: one file, or one for every page or sheet. Throws when it cannot. [w] hears how far it is and can stop it. */
    suspend fun run(c: Context, src: File, target: String, dir: File, w: Work = Work()): List<File> {
        val from = typeOf(src.name)
        require(target in targetsOf(from)) { "unsupported" }
        dir.mkdirs()
        if ((from in videos || from in sounds) && target != "zip") {
            val out = free(dir, base(src), target)
            try { media(c, src, from, target, out, w) } catch (e: Throwable) { out.delete(); throw e }
            return listOf(out)
        }
        return withContext(Dispatchers.IO) { convert(c, src, from, target, dir, w) }
    }

    private suspend fun media(c: Context, src: File, from: String, target: String, out: File, w: Work) {
        // the pictures of most AVI films need a decoder that newer phones no longer have: they are decoded in Pulse
        if (from == "avi" && withContext(Dispatchers.IO) { Film.knows(src) }) {
            val own = withContext(Dispatchers.IO) { runCatching { cleaned(out) { if (target == "mp4") Film.toMp4(src, out, File(c.cacheDir, "convert"), w) else Film.toSound(src, out, target, w) } } }
            val e = own.exceptionOrNull() ?: return
            if (e is java.util.concurrent.CancellationException) throw e
            android.util.Log.w("Converter", "own AVI decoder", e)
            w.part = 0f; w.mute = false
        }
        if (target == "wav") { withContext(Dispatchers.IO) { cleaned(out) { Sound.toWav(src, out, w) } }; return }
        // a video to M4A keeps only its sound; a sound file has no picture to drop
        val only = target == "m4a" && from in videos
        val lack = withContext(Dispatchers.IO) { missing(src) }
        lack.firstOrNull { it.startsWith("video/") }?.let { if (!only) throw IllegalStateException(lacks(it)) }
        val noSound = lack.any { it.startsWith("audio/") }
        if (noSound && (only || from in sounds)) throw IllegalStateException(lacks(lack.first { it.startsWith("audio/") }))
        w.mute = noSound
        val err = transform(c, android.net.Uri.fromFile(src), out, 0, 6_000_000, 0, audioOnly = only, mute = noSound) { w.part = it }
        if (err != null || out.length() == 0L) throw IllegalStateException(err ?: "empty")
    }

    private fun lacks(mime: String) = com.umutk.pulse.tr("This phone has no decoder for ${mime.substringAfter('/')}", "Bu telefonda ${mime.substringAfter('/')} çözücüsü yok")

    /** The tracks of a film or a song for which the phone has no decoder. Empty when the file cannot be looked into here: then the conversion itself says what is wrong. */
    private fun missing(src: File): List<String> = runCatching {
        val ex = android.media.MediaExtractor()
        try {
            ex.setDataSource(src.path)
            val list = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.filter { !it.isEncoder }.flatMap { it.supportedTypes.toList() }.map { it.lowercase(java.util.Locale.ROOT) }.toSet()
            (0 until ex.trackCount).mapNotNull { ex.getTrackFormat(it).getString(android.media.MediaFormat.KEY_MIME)?.lowercase(java.util.Locale.ROOT) }
                .filter { m -> (m.startsWith("video/") || m.startsWith("audio/")) && m != "audio/raw" && m != "audio/eac3-joc" && m != "video/dolby-vision" && m !in list }
        } finally { ex.release() }
    }.getOrDefault(emptyList())

    private fun convert(c: Context, src: File, from: String, target: String, dir: File, w: Work): List<File> {
        w.at(0f)
        val name = base(src)
        fun one(write: (File) -> Unit): List<File> { val out = free(dir, name, target); cleaned(out) { write(out) }; return listOf(out) }
        return when {
            from in archives || from == "zip" -> one { repack(c, src, it, target) }
            target == "zip" -> one { out -> ZipOutputStream(out.outputStream().buffered()).use { z -> z.putNextEntry(ZipEntry(src.name)); src.inputStream().use { it.copyTo(z) }; z.closeEntry() } }
            from in pics -> one { if (target == "pdf") picturesToPdf(listOf(src), it) else picture(src, it, target) }
            from == "pdf" && (target == "jpg" || target == "png") -> pages(src, name, target, dir, w)
            from == "ppt" || from == "pptx" -> {
                val pptx = if (from == "ppt") com.umutk.pulse.OfPptBin.toPptx(src) else src
                when (target) {
                    "pptx" -> one { pptx.copyTo(it, true) }
                    "pdf" -> one { out -> out.outputStream().use { com.umutk.pulse.PptPdf.write(pptx, it) } }
                    else -> {
                        val mid = File(c.cacheDir, "convert/slides_${System.nanoTime()}.pdf").apply { parentFile?.mkdirs() }
                        try { mid.outputStream().use { com.umutk.pulse.PptPdf.write(pptx, it) }; pages(mid, name, target, dir, w) } finally { mid.delete() }
                    }
                }
            }
            from == "xls" && target == "xlsx" -> one { com.umutk.pulse.OfXls.toXlsx(src).copyTo(it, true) }
            from == "xls" || from == "xlsx" -> {
                val book = com.umutk.pulse.xLoad(src, src.name)
                // every sheet that holds something is a file of its own
                val full = book.sheets.filter { it.cells.isNotEmpty() }.ifEmpty { book.sheets.take(1) }
                full.map { sh ->
                    val text = com.umutk.pulse.xCsvText(book, sh)
                    val out = free(dir, if (full.size == 1) name else name + " - " + sh.name.replace(Regex("[\\\\/:*?\"<>|]"), "_"), target)
                    cleaned(out) { out.writeText(if (target == "csv") text else JSONArray(csvRows(text)).toString(2)) }
                    out
                }
            }
            from == "csv" || from == "tsv" -> {
                val text = src.readText().removePrefix("\uFEFF")
                val mark = if (from == "tsv") '\t' else marker(text)
                one { if (target == "json") it.writeText(JSONArray(csvRows(text, mark)).toString(2)) else writeXlsx(parseCsv(text, mark), it) }
            }
            from == "json" -> { val csv = jsonToCsv(src.readText()); one { if (target == "csv") it.writeText(csv) else writeXlsx(parseCsv(csv), it) } }
            // Word's older format, Open Document and rich text go to DOCX through the Office reader: tables, headings and bold stay
            target == "docx" && from in setOf("doc", "odt", "rtf") -> one { com.umutk.pulse.WDoc.open(src).writer()(it) }
            else -> {
                val paras = paragraphsOf(c, src, from)
                if (paras.isEmpty()) throw IllegalStateException("no text")
                one { out -> when (target) {
                    "txt" -> out.writeText(paras.joinToString("\n\n"))
                    "pdf" -> textToPdf(paras, out)
                    "epub" -> writeEpub(name, paras, out)
                    "docx" -> writeDocx(paras, out)
                    else -> writeHtml(name, paras, from == "md", out)
                } }
            }
        }
    }

    private fun paragraphsOf(c: Context, src: File, from: String): List<String> = when (from) {
        "docx" -> docxParagraphs(src)
        "epub" -> epubText(src)
        "pdf" -> pdfText(c, src)
        "html" -> htmlParagraphs(src.readText())
        "doc", "odt", "rtf" -> com.umutk.pulse.WDoc.open(src).plain().lines().map { it.trim() }.filter { it.isNotEmpty() }
        // a log is one line to an entry: joining them would make one long paragraph
        "log" -> src.readLines().filter { it.isNotBlank() }
        else -> paragraphs(src.readText().replace("\r\n", "\n"))
    }

    private fun base(f: File): String {
        val l = f.name.lowercase(java.util.Locale.ROOT)
        val b = if (l.endsWith(".tar.gz") || l.endsWith(".tar.xz")) f.name.dropLast(7) else if (l.endsWith(".tar.bz2")) f.name.dropLast(8) else f.nameWithoutExtension
        return b.ifBlank { "file" }
    }

    /** A half written file never stays behind, and an empty one counts as a failure. */
    private inline fun cleaned(out: File, write: () -> Unit) {
        try { write() } catch (e: Throwable) { out.delete(); throw e }
        if (!out.isFile || out.length() == 0L) { out.delete(); throw IllegalStateException("empty") }
    }

    fun free(dir: File, base: String, target: String): File {
        val ext = if (target == "tgz") "tar.gz" else target
        var f = File(dir, "$base.$ext")
        var n = 1
        while (f.exists()) { f = File(dir, "${base}_$n.$ext"); n++ }
        return f
    }

    // ---- archives ----

    /** Takes an archive out into the cache and packs what was in it again as [target]. */
    private fun repack(c: Context, src: File, out: File, target: String) {
        val dir = File(c.cacheDir, "convert/arc_${System.nanoTime()}")
        try {
            val got = com.umutk.pulse.features.archiveExtractOutcome(src, dir)
            if (!got.succeeded) throw IllegalStateException(got.message)
            val all = dir.walkTopDown().filter { it != dir }.toList()
            // a file the archive holds but that could not be read would be missing from the new one without a word
            val held = com.umutk.pulse.features.archiveEntries(src).filter { !it.dir }.map { it.path }.distinct().size
            if (all.isEmpty() || all.count { it.isFile } < held) throw IllegalStateException("incomplete")
            fun path(f: File) = f.relativeTo(dir).path.replace(File.separatorChar, '/') + if (f.isDirectory) "/" else ""
            if (target == "zip") ZipOutputStream(out.outputStream().buffered()).use { z ->
                for (f in all) { z.putNextEntry(ZipEntry(path(f)).apply { time = f.lastModified() }); if (f.isFile) f.inputStream().use { it.copyTo(z) }; z.closeEntry() }
            } else {
                val raw = out.outputStream().buffered()
                val packed = if (target == "tgz") java.util.zip.GZIPOutputStream(raw) else raw
                org.apache.commons.compress.archivers.tar.TarArchiveOutputStream(packed, "UTF-8").use { t ->
                    t.setLongFileMode(org.apache.commons.compress.archivers.tar.TarArchiveOutputStream.LONGFILE_POSIX)
                    t.setBigNumberMode(org.apache.commons.compress.archivers.tar.TarArchiveOutputStream.BIGNUMBER_POSIX)
                    for (f in all) {
                        val e = org.apache.commons.compress.archivers.tar.TarArchiveEntry(path(f))
                        e.size = if (f.isFile) f.length() else 0L
                        e.setModTime(f.lastModified())
                        t.putArchiveEntry(e); if (f.isFile) f.inputStream().use { it.copyTo(t) }; t.closeArchiveEntry()
                    }
                }
            }
        } finally { dir.deleteRecursively() }
    }

    // ---- pictures ----

    /** How good a JPG or WEBP is written (1..100), and the longest side a picture may have (0: as it is). */
    @Volatile var quality = 92
    @Volatile var longest = 0

    private fun picture(src: File, out: File, target: String) {
        val full = decode(src) ?: throw IllegalStateException("picture")
        val k = if (longest > 0) longest / max(full.width, full.height).toFloat() else 1f
        val bmp = if (k < 1f) Bitmap.createScaledBitmap(full, (full.width * k).toInt().coerceAtLeast(1), (full.height * k).toInt().coerceAtLeast(1), true).also { if (it !== full) full.recycle() } else full
        try {
            if (target == "bmp") writeBmp(bmp, out) else {
                val format = when (target) {
                    "png" -> Bitmap.CompressFormat.PNG
                    "webp" -> if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                    else -> Bitmap.CompressFormat.JPEG
                }
                // a JPEG has no transparency: the picture goes on white
                val flat = if (format == Bitmap.CompressFormat.JPEG) onWhite(bmp) else bmp
                out.outputStream().use { flat.compress(format, if (format == Bitmap.CompressFormat.PNG) 100 else quality, it) }
                if (flat !== bmp) flat.recycle()
            }
        } finally {
            bmp.recycle()
        }
    }

    /** A picture decoded at most 4096 pixels on its longest side, so a large photo cannot run the phone out of memory. */
    private fun decode(src: File): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(src.path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var s = 1
        while (max(o.outWidth, o.outHeight) / s > 4096) s *= 2
        val raw = BitmapFactory.decodeFile(src.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
        // a phone photo lies on its side with a mark that says how to turn it: the mark is lost in the new file, so the picture is turned here (HEIC is turned by its decoder)
        val turn = if (typeOf(src.name) != "jpg") 0f else when (runCatching { android.media.ExifInterface(src.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        if (turn == 0f) return raw
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, android.graphics.Matrix().apply { postRotate(turn) }, true).also { if (it !== raw) raw.recycle() }
    }

    /** One page for each picture: as wide as an A4 and as tall as the picture needs. */
    fun picturesToPdf(files: List<File>, out: File, w: Work? = null) {
        val doc = PdfDocument()
        try {
            files.forEachIndexed { i, f ->
                w?.at(i / files.size.toFloat())
                val b = decode(f) ?: throw IllegalStateException(f.name)
                // 2000 pixels across a page are more than a printer uses, and the page keeps a pixel copy of the picture
                val k = minOf(1f, 2000f / max(b.width, b.height))
                val fit = if (k < 1f) Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true) else b
                val h = (595f * b.height / b.width).toInt().coerceAtLeast(1)
                val page = doc.startPage(PdfDocument.PageInfo.Builder(595, h, i + 1).create())
                page.canvas.drawColor(Color.WHITE)
                page.canvas.drawBitmap(fit, null, android.graphics.Rect(0, 0, 595, h), Paint(Paint.FILTER_BITMAP_FLAG))
                doc.finishPage(page)
                if (fit !== b) fit.recycle()
                b.recycle()
            }
            out.outputStream().use { doc.writeTo(it) }
        } finally { doc.close() }
    }

    /** Every page of a PDF as a picture of its own. */
    private fun pages(src: File, name: String, target: String, dir: File, w: Work): List<File> {
        val made = ArrayList<File>()
        try {
            android.os.ParcelFileDescriptor.open(src, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                val r = android.graphics.pdf.PdfRenderer(fd)
                try {
                    for (i in 0 until r.pageCount) {
                        w.at(i / r.pageCount.toFloat())
                        val p = r.openPage(i)
                        val k = minOf(2.5f, 3000f / max(p.width, p.height))
                        val b = Bitmap.createBitmap((p.width * k).toInt().coerceAtLeast(1), (p.height * k).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                        b.eraseColor(Color.WHITE)
                        p.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        p.close()
                        val out = free(dir, if (r.pageCount == 1) name else name + "_" + (i + 1).toString().padStart(r.pageCount.toString().length, '0'), target)
                        made += out
                        out.outputStream().use { b.compress(if (target == "png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, if (target == "png") 100 else quality, it) }
                        b.recycle()
                    }
                } finally { r.close() }
            }
        } catch (e: Throwable) { made.forEach { it.delete() }; throw e }
        if (made.isEmpty()) throw IllegalStateException("empty")
        return made
    }

    private fun onWhite(bmp: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bmp, 0f, 0f, null)
        return out
    }

    /** A 24-bit Windows bitmap: the header, then the rows from the bottom up, each padded to 4 bytes. */
    private fun writeBmp(bmp: Bitmap, out: File) {
        val w = bmp.width
        val h = bmp.height
        val row = ((w * 3 + 3) / 4) * 4
        val size = 54 + row * h
        val head = java.nio.ByteBuffer.allocate(54).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        head.put('B'.code.toByte()).put('M'.code.toByte()).putInt(size).putInt(0).putInt(54)
        head.putInt(40).putInt(w).putInt(h).putShort(1).putShort(24).putInt(0).putInt(row * h).putInt(2835).putInt(2835).putInt(0).putInt(0)
        out.outputStream().buffered().use { o ->
            o.write(head.array())
            val pixels = IntArray(w)
            val line = ByteArray(row)
            for (y in h - 1 downTo 0) {
                bmp.getPixels(pixels, 0, w, 0, y, w, 1)
                for (x in 0 until w) {
                    val p = pixels[x]
                    line[x * 3] = (p and 0xFF).toByte()
                    line[x * 3 + 1] = ((p shr 8) and 0xFF).toByte()
                    line[x * 3 + 2] = ((p shr 16) and 0xFF).toByte()
                }
                o.write(line)
            }
        }
    }

    // ---- text ----

    /** Paragraphs are the blocks between blank lines; the lines inside one are joined. */
    private fun paragraphs(text: String): List<String> =
        text.split(Regex("\\n\\s*\\n")).map { it.replace('\n', ' ').replace(Regex("\\s+"), " ").trim() }.filter { it.isNotEmpty() }

    private fun textToPdf(paras: List<String>, out: File) {
        val pageW = 595
        val pageH = 842
        val margin = 48
        val w = pageW - 2 * margin
        val contentH = pageH - 2 * margin
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; color = Color.BLACK }
        @Suppress("DEPRECATION")
        val layout = StaticLayout(paras.joinToString("\n\n"), paint, w, Layout.Alignment.ALIGN_NORMAL, 1.3f, 0f, false)
        val pages = max(1, ceil(layout.height / contentH.toDouble()).toInt())
        val doc = PdfDocument()
        try {
            for (p in 0 until pages) {
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, p + 1).create())
                val cv = page.canvas
                cv.save()
                cv.translate(margin.toFloat(), margin - p * contentH.toFloat())
                cv.clipRect(0f, p * contentH.toFloat(), w.toFloat(), (p + 1) * contentH.toFloat())
                layout.draw(cv)
                cv.restore()
                doc.finishPage(page)
            }
            out.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }

    private fun esc(s: String): String = com.umutk.pulse.ofXmlEsc(s)

    /** An EPUB 2: the stored mimetype first, the container, the package, a table of contents and the chapters (about 60 paragraphs each). */
    private fun writeEpub(title: String, paras: List<String>, out: File) {
        val chapters = paras.chunked(60).ifEmpty { listOf(emptyList()) }
        val id = "pulse-" + System.currentTimeMillis()
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            stored(z, "mimetype", "application/epub+zip")
            deflated(z, "META-INF/container.xml", """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""")
            chapters.forEachIndexed { i, ps ->
                val body = ps.joinToString("\n") { "<p>${esc(it)}</p>" }
                deflated(z, "OEBPS/ch$i.xhtml", """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html><html xmlns="http://www.w3.org/1999/xhtml"><head><title>${esc(title)}</title><meta charset="utf-8"/></head><body>
$body
</body></html>""")
            }
            val manifest = chapters.indices.joinToString("\n") { """<item id="c$it" href="ch$it.xhtml" media-type="application/xhtml+xml"/>""" }
            val spine = chapters.indices.joinToString("\n") { """<itemref idref="c$it"/>""" }
            deflated(z, "OEBPS/content.opf", """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="2.0" unique-identifier="bookid">
<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>${esc(title)}</dc:title><dc:language>tr</dc:language><dc:identifier id="bookid">$id</dc:identifier></metadata>
<manifest><item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
$manifest</manifest>
<spine toc="ncx">
$spine</spine>
</package>""")
            val nav = chapters.indices.joinToString("\n") { """<navPoint id="n$it" playOrder="${it + 1}"><navLabel><text>${esc(title)} ${it + 1}</text></navLabel><content src="ch$it.xhtml"/></navPoint>""" }
            deflated(z, "OEBPS/toc.ncx", """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1"><head><meta name="dtb:uid" content="$id"/></head>
<docTitle><text>${esc(title)}</text></docTitle><navMap>
$nav
</navMap></ncx>""")
        }
    }

    private fun writeHtml(title: String, paras: List<String>, md: Boolean, out: File) {
        val body = paras.joinToString("\n") { p ->
            val h = if (md) p.takeWhile { it == '#' }.length else 0
            if (h in 1..6 && p.getOrNull(h) == ' ') "<h$h>${esc(p.drop(h + 1))}</h$h>" else "<p>${esc(p).replace("\n", "<br>")}</p>"
        }
        out.writeText("<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\"><title>${esc(title)}</title></head>\n<body>\n$body\n</body></html>\n")
    }

    /** A workbook of one sheet: numbers as numbers, everything else as text (a phone number or a code that starts with 0 keeps its 0). */
    private fun writeXlsx(rows: List<List<String>>, out: File) {
        val number = Regex("-?(0|[1-9]\\d{0,14})(\\.\\d+)?")
        val sb = StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        rows.forEachIndexed { r, row ->
            sb.append("<row r=\"").append(r + 1).append("\">")
            row.forEachIndexed { i, v ->
                if (v.isNotEmpty()) {
                    val ref = com.umutk.pulse.xRef(r, i)
                    if (number.matches(v)) sb.append("<c r=\"$ref\"><v>$v</v></c>")
                    else sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(com.umutk.pulse.ofXmlEsc(v)).append("</t></is></c>")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        // a fresh blank workbook gives the styles and the links between the parts; only its sheet is replaced
        val blank = File(out.parentFile, ".blank_${System.nanoTime()}.xlsx")
        try {
            com.umutk.pulse.ofNewXlsx(blank)
            ZipFile(blank).use { z ->
                ZipOutputStream(out.outputStream().buffered()).use { o ->
                    for (e in z.entries()) {
                        o.putNextEntry(ZipEntry(e.name))
                        if (e.name == "xl/worksheets/sheet1.xml") o.write(sb.toString().toByteArray(Charsets.UTF_8)) else z.getInputStream(e).use { it.copyTo(o) }
                        o.closeEntry()
                    }
                }
            }
        } finally { blank.delete() }
    }

    private fun stored(z: ZipOutputStream, name: String, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val e = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            crc = CRC32().apply { update(bytes) }.value
        }
        z.putNextEntry(e)
        z.write(bytes)
        z.closeEntry()
    }

    private fun deflated(z: ZipOutputStream, name: String, text: String) {
        z.putNextEntry(ZipEntry(name))
        z.write(text.toByteArray(Charsets.UTF_8))
        z.closeEntry()
    }

    /** A minimal Word document: one paragraph per block of text. */
    private fun writeDocx(paras: List<String>, out: File) {
        val body = paras.joinToString("") { "<w:p><w:r><w:t xml:space=\"preserve\">${esc(it)}</w:t></w:r></w:p>" }
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            deflated(z, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>""")
            deflated(z, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>""")
            deflated(z, "word/document.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body<w:sectPr/></w:body></w:document>""")
        }
    }

    /** The paragraphs of a Word document: the text runs, tabs and line breaks inside each paragraph. */
    private fun docxParagraphs(src: File): List<String> {
        ZipFile(src).use { zip ->
            val entry = zip.getEntry("word/document.xml") ?: throw IllegalStateException("docx")
            val out = ArrayList<String>()
            val cur = StringBuilder()
            val p = android.util.Xml.newPullParser().apply { setInput(zip.getInputStream(entry), "UTF-8") }
            var inText = false
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                when (ev) {
                    XmlPullParser.START_TAG -> when (p.name) {
                        "w:t" -> inText = true
                        "w:tab" -> cur.append('\t')
                        "w:br" -> cur.append('\n')
                    }
                    XmlPullParser.TEXT -> if (inText) cur.append(p.text)
                    XmlPullParser.END_TAG -> when (p.name) {
                        "w:t" -> inText = false
                        "w:p" -> { out += cur.toString().trim(); cur.setLength(0) }
                    }
                }
                ev = p.next()
            }
            return out.filter { it.isNotEmpty() }
        }
    }

    /** The text of an EPUB, chapter by chapter in reading order: the package's spine, tags taken out, paragraphs kept. */
    private fun epubText(src: File): List<String> {
        ZipFile(src).use { zip ->
            val container = read(zip, "META-INF/container.xml")
            val opfPath = Regex("full-path=\"([^\"]+)\"").find(container)?.groupValues?.get(1) ?: throw IllegalStateException("epub")
            val opf = read(zip, opfPath)
            val dir = opfPath.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }
            val manifest = Regex("<item\\b[^>]*>").findAll(opf).mapNotNull { m ->
                val id = Regex("id=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1)
                val href = Regex("href=\"([^\"]+)\"").find(m.value)?.groupValues?.get(1)
                if (id != null && href != null) id to href else null
            }.toMap()
            val order = Regex("<itemref\\b[^>]*idref=\"([^\"]+)\"").findAll(opf).map { it.groupValues[1] }.toList()
            return order.mapNotNull { id ->
                val href = manifest[id] ?: return@mapNotNull null
                val entry = zip.getEntry(dir + href) ?: return@mapNotNull null
                val html = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                htmlParagraphs(html)
            }.flatten()
        }
    }

    private fun read(zip: ZipFile, name: String): String =
        zip.getEntry(name)?.let { zip.getInputStream(it).bufferedReader(Charsets.UTF_8).use { r -> r.readText() } } ?: throw IllegalStateException(name)

    private fun htmlParagraphs(html: String): List<String> {
        val body = html.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|h[1-6]|li|tr)>"), "\n\n")
            .replace(Regex("(?is)<title[^>]*>.*?</title>"), "")
            .replace(Regex("<[^>]+>"), "")
        return decodeEntities(body).split(Regex("\\n\\s*\\n")).map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.isNotEmpty() }
    }

    private fun decodeEntities(s: String): String = s
        .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: "" }
        .replace(Regex("&#x([0-9a-fA-F]+);")) { m -> m.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: "" }

    /** The text of a PDF that has text in it (scanned pages give nothing here). */
    private fun pdfText(c: Context, src: File): List<String> {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(c.applicationContext)
        val text = src.inputStream().use { input ->
            com.tom_roush.pdfbox.pdmodel.PDDocument.load(input).use { doc -> com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc) }
        }
        return paragraphs(text.replace(Regex("-\\n(?=\\p{Ll})"), ""))
    }

    // ---- tables ----

    /** CSV rows as objects, the first line gives the names. Quoted fields may hold commas and line breaks. */
    private fun csvRows(text: String, mark: Char = ','): List<JSONObject> {
        val rows = parseCsv(text, mark)
        if (rows.isEmpty()) return emptyList()
        val head = rows.first()
        return rows.drop(1).filter { it.any { cell -> cell.isNotEmpty() } }.map { cells ->
            JSONObject().also { o -> head.forEachIndexed { i, name -> o.put(name.ifBlank { "column${i + 1}" }, cells.getOrElse(i) { "" }) } }
        }
    }

    /** What stands between the cells: Turkish Excel writes ";" because "," is its decimal sign. */
    private fun marker(text: String): Char = text.lineSequence().firstOrNull().orEmpty().let { l -> listOf(',', ';', '\t').maxByOrNull { m -> l.count { it == m } } ?: ',' }

    private fun parseCsv(text: String, mark: Char = ','): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                quoted && ch == '"' && i + 1 < text.length && text[i + 1] == '"' -> { cell.append('"'); i++ }
                ch == '"' -> quoted = !quoted
                !quoted && ch == mark -> { row += cell.toString(); cell.setLength(0) }
                !quoted && (ch == '\n' || ch == '\r') -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row += cell.toString(); cell.setLength(0)
                    rows += row; row = ArrayList()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) { row += cell.toString(); rows += row }
        return rows
    }

    /** A JSON array of objects as CSV: the names of all the objects, in the order they first appear. */
    private fun jsonToCsv(text: String): String {
        // one object alone is a table of one row
        val t = text.trim().removePrefix("\uFEFF")
        val arr = if (t.startsWith("{")) JSONArray().put(JSONObject(t)) else JSONArray(t)
        val names = LinkedHashSet<String>()
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.keys()?.forEach { names += it }
        fun cell(s: String): String = if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val sb = StringBuilder()
        sb.append(names.joinToString(",") { cell(it) }).append('\n')
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            sb.append(names.joinToString(",") { cell(o.optString(it, "")) }).append('\n')
        }
        return sb.toString()
    }
}
