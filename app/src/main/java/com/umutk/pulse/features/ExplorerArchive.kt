package com.umutk.pulse.features

import com.umutk.pulse.fadingEdges

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.Guard
import com.umutk.pulse.InfoRows
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PCheck
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.text.DateFormat
import java.util.Date
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

// Archives in the file manager: zip / apk / jar (and apkm, xapk...), tar, tar.gz / tgz and a lone .gz, all read by hand with java.util.zip.
// 7z and rar are NOT supported (no library offline); they get no archive menu.

/** One entry of an archive; [path] has no leading "./" or "/", folders have no trailing slash. [packed] is the stored size. */
internal class AEntry(val path: String, val dir: Boolean, val size: Long, val packed: Long, val time: Long)

internal enum class ArchiveDeletePolicy { NONE, EACH_SUCCESS, ALL_SUCCESS }

/** What the file manager asks the archive screens to do: kind is open, apk, here, named, each, destination, test, info or add. */
internal class ArcReq(
    val kind: String,
    val file: File,
    val files: List<File> = listOf(file),
    val deletePolicy: ArchiveDeletePolicy = ArchiveDeletePolicy.NONE,
    val destination: File? = null,
)

private val ZIP_EXT = setOf("zip", "apk", "jar", "xapk", "apks", "apkm", "aar", "poweramp-backup")

/** Files the person chose "Open as > Archive" for: read as a zip whatever their extension, when they really start with the zip signature. */
internal object ArcForce { val paths = HashSet<String>() }
private fun zipMagic(f: File) = runCatching { f.inputStream().use { i -> val b = ByteArray(4); i.read(b) == 4 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte() && b[2] == 3.toByte() && b[3] == 4.toByte() } }.getOrDefault(false)

private fun kindOf(f: File): String {
    val n = f.name.lowercase()
    // the volumes of a split archive: the first one stands for the whole (the others are not archives of their own)
    if (Regex("""\.\d{3}$""").containsMatchIn(n)) return if (n.endsWith(".001")) kindOf(File(f.parentFile, f.name.dropLast(4))) else ""
    return when {
        n.endsWith(".tar.gz") || n.endsWith(".tgz") -> "tgz"
        n.endsWith(".tar") -> "tar"
        n.endsWith(".tar.bz2") || n.endsWith(".tbz2") || n.endsWith(".tbz") -> "tbz"
        n.endsWith(".tar.xz") || n.endsWith(".txz") -> "txz"
        n.endsWith(".bz2") -> "bz2"
        n.endsWith(".xz") -> "xz"
        n.endsWith(".7z") -> "7z"
        n.endsWith(".rar") -> "rar"
        n.endsWith(".gz") -> "gz"
        n.substringAfterLast('.', "") in ZIP_EXT -> "zip"
        f.path in ArcForce.paths && zipMagic(f) -> "zip"
        else -> ""
    }
}

internal fun isArchiveFile(f: File) = f.isFile && kindOf(f).isNotEmpty()

private fun baseName(f: File): String {
    val n = f.name
    val l = n.lowercase()
    return when { l.endsWith(".tar.gz") -> n.dropLast(7); l.endsWith(".tgz") -> n.dropLast(4); else -> f.nameWithoutExtension }
}

private fun uniqueFile(dir: File, name: String): File {
    var t = File(dir, name)
    val stem = name.substringBeforeLast('.', name)
    val ext = if (name.contains('.')) "." + name.substringAfterLast('.') else ""
    var n = 1
    while (t.exists()) t = File(dir, "$stem ($n)$ext").also { n++ }
    return t
}

private object Stop : RuntimeException()

private class Lim(val src: InputStream, var left: Long) : InputStream() {
    override fun read(): Int { if (left <= 0) return -1; val b = src.read(); if (b >= 0) left--; return b }
    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (left <= 0) return -1
        val n = src.read(b, off, minOf(len.toLong(), left).toInt()); if (n > 0) left -= n; return n
    }
    override fun close() {} // the tar stream goes on to the next entry
}

private fun skipFully(i: InputStream, n: Long) {
    var r = n
    while (r > 0) { val s = i.skip(r); if (s > 0) r -= s else if (i.read() >= 0) r-- else break }
}

private fun readFull(i: InputStream, b: ByteArray): Boolean {
    var o = 0
    while (o < b.size) { val n = i.read(b, o, b.size - o); if (n < 0) return false; o += n }
    return true
}

private fun tarStr(h: ByteArray, off: Int, len: Int): String {
    var e = off
    while (e < off + len && h[e].toInt() != 0) e++
    return String(h, off, e - off, Charsets.UTF_8)
}

private fun tarNum(h: ByteArray, off: Int, len: Int): Long {
    if (h[off].toInt() and 0x80 != 0) { var v = 0L; for (k in 1 until len) v = (v shl 8) or (h[off + k].toLong() and 0xff); return v }
    return tarStr(h, off, len).trim().toLongOrNull(8) ?: 0L
}

private fun norm(p: String) = p.removePrefix("./").trimStart('/').trimEnd('/')

/** Walks a tar stream; GNU long names and pax paths are honoured. Links and special files are skipped. */
private fun tarWalk(input: InputStream, body: (AEntry, () -> InputStream) -> Unit) {
    val h = ByteArray(512)
    var longName: String? = null
    var pax: String? = null
    while (readFull(input, h)) {
        if (h.all { it.toInt() == 0 }) break
        var name = tarStr(h, 0, 100)
        if (tarStr(h, 257, 5) == "ustar") tarStr(h, 345, 155).let { if (it.isNotEmpty()) name = "$it/$name" }
        val size = tarNum(h, 124, 12)
        val type = h[156].toInt().toChar()
        val data = Lim(input, size)
        val pad = (512 - size % 512) % 512
        when (type) {
            'L' -> { longName = String(data.readBytes(), Charsets.UTF_8).trimEnd('\u0000', '\n') }
            'x' -> pax = String(data.readBytes(), Charsets.UTF_8).lines().firstNotNullOfOrNull { l ->
                l.substringAfter(' ', "").takeIf { it.startsWith("path=") }?.removePrefix("path=")
            }
            '0', '\u0000', '5' -> {
                val dir = type == '5' || name.endsWith("/")
                val p = norm(longName ?: pax ?: name)
                longName = null; pax = null
                if (p.isNotEmpty()) body(AEntry(p, dir, if (dir) 0 else size, size, tarNum(h, 136, 12) * 1000)) { data }
            }
            else -> {}
        }
        skipFully(input, data.left + pad)
    }
}

/** Calls [body] for every entry; the stream lambda may be used once (tar entries come in order). Throws on unreadable or unsupported files. */
/** The volumes name.ext.001, .002, ... joined into one file of the temporary folder (named name.ext so its type is known). */
private fun joinVolumes(first: File): File {
    val base = first.name.dropLast(4)
    val out = File(System.getProperty("java.io.tmpdir") ?: first.parent, "vol_" + System.nanoTime() + "_" + base)
    out.outputStream().buffered(256 * 1024).use { o ->
        var i = 1
        while (true) {
            val part = File(first.parentFile, base + "." + i.toString().padStart(3, '0'))
            if (!part.exists()) break
            part.inputStream().use { it.copyTo(o) }
            i++
        }
    }
    return out
}

/** The passwords typed for encrypted zips, kept while the app runs. */
internal object ArchiveKeys {
    private val keys = HashMap<String, String>()
    fun get(f: File): String? = synchronized(keys) { keys[f.path] }
    fun put(f: File, pw: String) { synchronized(keys) { keys[f.path] = pw } }
}

internal class NeedPassword : IOException("password needed")

internal fun isEncryptedZip(f: File): Boolean = kindOf(f) == "zip" && runCatching { net.lingala.zip4j.ZipFile(f).isEncrypted }.getOrDefault(false)

/** An encrypted zip: its entries are read through zip4j with the password that was typed (NeedPassword when there is none, an error when it is wrong). */
private fun zip4jWalk(f: File, body: (AEntry, () -> InputStream) -> Unit) {
    val pw = ArchiveKeys.get(f) ?: throw NeedPassword()
    val zf = net.lingala.zip4j.ZipFile(f, pw.toCharArray())
    try {
        for (h in zf.fileHeaders.toList()) {
            val p = norm(h.fileName)
            if (p.isNotEmpty()) body(AEntry(p, h.isDirectory, maxOf(h.uncompressedSize, 0), maxOf(h.compressedSize, 0), maxOf(h.lastModifiedTimeEpoch, 0))) { zf.getInputStream(h) }
        }
    } finally {
        zf.close()
    }
}

@androidx.compose.runtime.Composable
internal fun ArchivePasswordDialog(f: File, onDismiss: () -> Unit, onPassword: (String) -> Unit) {
    var pw by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(com.umutk.pulse.tr("Password", "Parola")) },
        text = { androidx.compose.foundation.layout.Column {
            androidx.compose.material3.Text(f.name, color = com.umutk.pulse.T.sub, fontSize = 13.sp)
            com.umutk.pulse.PField(pw, { pw = it }, com.umutk.pulse.tr("Password", "Parola"), androidx.compose.ui.Modifier.fillMaxWidth())
        } },
        confirmButton = { androidx.compose.material3.TextButton({ if (pw.isNotEmpty()) onPassword(pw) }) { androidx.compose.material3.Text(com.umutk.pulse.tr("Open", "Aç")) } },
        dismissButton = { androidx.compose.material3.TextButton(onDismiss) { androidx.compose.material3.Text(com.umutk.pulse.tr("Cancel", "İptal")) } })
}

private fun walk(f: File, body: (AEntry, () -> InputStream) -> Unit) {
    if (f.name.lowercase().endsWith(".001")) {
        val joined = joinVolumes(f)
        try { walk(joined, body) } finally { joined.delete() }
        return
    }
    when (kindOf(f)) {
        "zip" -> if (ArchiveKeys.get(f) != null || isEncryptedZip(f)) zip4jWalk(f, body) else {
            // the phone's own zip reader first (fast, as before 2.7.6); the wider reader only for a zip it refuses (code-page names, Deflate64, LZMA...)
            val plain = runCatching { ZipFile(f).use { z -> z.entries().toList().also { list -> list.forEach { it.name } } } }.getOrNull()
            if (plain != null) ZipFile(f).use { z ->
                for (e in z.entries().toList()) {
                    val p = norm(e.name)
                    if (p.isNotEmpty()) body(AEntry(p, e.isDirectory, maxOf(e.size, 0), if (e.compressedSize >= 0) e.compressedSize else maxOf(e.size, 0), maxOf(e.time, 0))) { z.getInputStream(e) }
                }
            } else ZipX.open(f).use { z ->
                for (e in ZipX.entries(z)) {
                    val p = norm(ZipX.name(e))
                    if (p.isNotEmpty()) body(AEntry(p, e.isDirectory, maxOf(e.size, 0), if (e.compressedSize >= 0) e.compressedSize else maxOf(e.size, 0), maxOf(e.time, 0))) { ZipX.stream(z, e) }
                }
            }
        }
        "tar" -> f.inputStream().buffered().use { tarWalk(it, body) }
        "tgz" -> GZIPInputStream(f.inputStream().buffered()).use { tarWalk(it, body) }
        "tbz" -> org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream(f.inputStream().buffered()).use { tarWalk(it, body) }
        "txz" -> org.tukaani.xz.XZInputStream(f.inputStream().buffered()).use { tarWalk(it, body) }
        "bz2" -> org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream(f.inputStream().buffered()).use { g -> body(AEntry(f.name.dropLast(4), false, 0, f.length(), f.lastModified())) { g } }
        "xz" -> org.tukaani.xz.XZInputStream(f.inputStream().buffered()).use { g -> body(AEntry(f.name.dropLast(3), false, 0, f.length(), f.lastModified())) { g } }
        "7z" -> org.apache.commons.compress.archivers.sevenz.SevenZFile(f).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val p = norm(e.name)
                if (p.isNotEmpty()) body(AEntry(p, e.isDirectory, maxOf(e.size, 0), maxOf(e.size, 0), if (e.hasLastModifiedDate) e.lastModifiedDate.time else 0)) { z.getInputStream(e) }
            }
        }
        "rar" -> com.github.junrar.Archive(f).use { a ->
            for (h in a.fileHeaders.toList()) {
                val p = norm(h.fileName.replace('\\', '/'))
                if (p.isNotEmpty()) body(AEntry(p, h.isDirectory, h.fullUnpackSize, h.fullPackSize, h.mTime?.time ?: 0)) { a.getInputStream(h) }
            }
        }
        "gz" -> {
            // the last four bytes of a gzip file hold the original size (modulo 4 GB)
            val size = java.io.RandomAccessFile(f, "r").use { r -> r.seek(maxOf(r.length() - 4, 0)); val b = ByteArray(4); r.readFully(b); (0..3).sumOf { (b[it].toLong() and 0xff) shl (8 * it) } }
            GZIPInputStream(f.inputStream().buffered()).use { g -> body(AEntry(f.name.dropLast(3), false, size, f.length(), f.lastModified())) { g } }
        }
        else -> throw IOException("Unsupported archive")
    }
}

internal fun archiveEntries(f: File): List<AEntry> { val l = ArrayList<AEntry>(); walk(f) { e, _ -> l += e }; return l }

/** Unpacks everything into [dest]; entries that would leave it are skipped. Returns a note for the user. */
internal data class ArchiveExtractOutcome(val message: String, val succeeded: Boolean)

/**
 * A plain zip (an APK, a jar, an ordinary zip) taken out fast: the entries are split over a few threads, each with its own ZipFile (so the
 * inflating and the many small file creations on the phone's storage overlap), one reused buffer per thread, each folder made once, and
 * no path or date system call per file. A 100 MB APK of thousands of small files took half an hour one by one.
 */
private fun zipExtractFast(f: File, dest: File, job: FileJob?): Pair<Int, Int> =
    // the phone's own zip reader, as before 2.7.6 (fast, and it does not freeze the phone); the wider one only for a zip it refuses
    // (a zip it opens but with entries packed in ways it does not know, Deflate64 or LZMA, goes to the wide one at once)
    if (runCatching { ZipFile(f).use { z -> z.entries().asSequence().all { it.method == ZipEntry.STORED || it.method == ZipEntry.DEFLATED } } }.getOrDefault(false))
        try { zipExtractFastWith(f, dest, job, wide = false) } catch (x: java.util.zip.ZipException) { zipExtractFastWith(f, dest, job, wide = true) }
    else zipExtractFastWith(f, dest, job, wide = true)

private fun zipExtractFastWith(f: File, dest: File, job: FileJob?, wide: Boolean): Pair<Int, Int> {
    // the entries by their place in the zip's list: every thread opens the zip itself and finds the same list in the same order
    val names = if (wide) ZipX.open(f).use { z -> ZipX.entries(z).map { (ZipX.name(it) to it.isDirectory) } }
        else ZipFile(f).use { z -> z.entries().toList().map { it.name to it.isDirectory } }
    val made = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    fun dir(d: File) { if (made.add(d.path)) d.mkdirs() }
    dir(dest)
    val parents = java.util.concurrent.ConcurrentHashMap<String, File>()
    val files = ArrayList<Int>()
    names.forEachIndexed { ix, (name, isDir) ->
        val p = norm(name)
        // no way out of the destination: ".." parts and absolute paths are dropped
        if (p.isEmpty() || p.split('/').any { it == ".." }) return@forEachIndexed
        if (isDir || name.endsWith("/")) dir(safeOut(dest, p)) else files += ix
    }
    val count = java.util.concurrent.atomic.AtomicInteger()
    val skipped = java.util.concurrent.atomic.AtomicInteger()
    // a few threads, not six: more only fought over the storage, and the rest of the phone waited behind them
    val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
    val chunks = files.indices.groupBy { it % threads }.values.map { ix -> ix.map { files[it] } }
    val errors = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
    fun write(p: String, time: Long, few: Boolean, buf: ByteArray, open: () -> InputStream) {
        // the folder part is worked out once per folder (no storage check for every file in it)
        val cut = p.lastIndexOf('/')
        val parent = if (cut < 0) dest else parents.getOrPut(p.substring(0, cut)) { safeOut(dest, p.substring(0, cut)).also { dir(it) } }
        var out = File(parent, p.substring(cut + 1).map { if (it < ' ' || it in "\\:*?\"<>|") '_' else it }.joinToString("").trimEnd('.', ' ').ifEmpty { "_" }.take(200))
        val o = try { java.io.FileOutputStream(out) } catch (x: java.io.FileNotFoundException) { out = safeOut(dest, p); out.parentFile?.let { dir(it) }; java.io.FileOutputStream(out) }
        o.use { os -> open().use { i -> while (true) { val k = i.read(buf); if (k < 0) break; os.write(buf, 0, k); job?.done?.addAndGet(k.toLong()) } } }
        if (few && time > 0) out.setLastModified(time)
    }
    val pool = chunks.map { part ->
        Thread {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            runCatching {
                val buf = ByteArray(128 * 1024)
                fun each(body: (Int) -> Unit) {
                    for (ix in part) {
                        if (job?.cancelled == true || errors.get() != null) break
                        while (job?.paused == true && !job.cancelled) Thread.sleep(150)
                        // one entry that can not be read or written (a packing not known here, a name the storage refuses, a file where a folder is) is skipped, not the whole archive
                        try { body(ix) } catch (x: Exception) { skipped.incrementAndGet() }
                    }
                }
                if (wide) ZipX.open(f).use { z ->
                    val all = ZipX.entries(z)
                    each { ix ->
                        val e = all[ix]
                        if (!ZipX.canRead(z, e)) { skipped.incrementAndGet(); return@each }
                        write(norm(names[ix].first), e.time, part.size < 400, buf) { ZipX.stream(z, e) }
                        count.incrementAndGet()
                    }
                } else ZipFile(f).use { z ->
                    val all = z.entries().toList()
                    each { ix ->
                        val e = all[ix]
                        write(norm(names[ix].first), e.time, part.size < 400, buf) { z.getInputStream(e) }
                        count.incrementAndGet()
                    }
                }
            }.onFailure { errors.compareAndSet(null, it) }
        }.apply { start() }
    }
    pool.forEach { it.join() }
    errors.get()?.let { throw it }
    if (count.get() == 0 && skipped.get() > 0) throw IOException("nothing written")
    return count.get() to skipped.get()
}

/**
 * Where an entry goes inside [dest]: each part of its path is made a name the phone's storage takes (no \ : * ? " < > |, no control
 * characters, no trailing dot or space), and a part that meets a file where a folder should be (or the other way) gets "_" added.
 * APKs hold such names (obfuscated resources): writing them as they are failed the whole extraction.
 */
private fun safeOut(dest: File, p: String): File {
    var cur = dest
    val parts = p.split('/').filter { it.isNotEmpty() && it != "." && it != ".." }
    parts.forEachIndexed { i, raw ->
        var n = raw.map { if (it < ' ' || it in "\\:*?\"<>|") '_' else it }.joinToString("").trimEnd('.', ' ').ifEmpty { "_" }
        if (n.length > 200) n = n.take(200)
        val last = i == parts.lastIndex
        var f = File(cur, n)
        while ((last && f.isDirectory) || (!last && f.isFile)) { n += "_"; f = File(cur, n) }
        cur = f
    }
    return cur
}

/** A zip that Java's ZipFile will not open (an APK with a damaged or tampered directory): read front to back instead, entry by entry. */
private fun zipExtractStream(f: File, dest: File, job: FileJob?): Int {
    var n = 0
    val buf = ByteArray(128 * 1024)
    org.apache.commons.compress.archivers.zip.ZipArchiveInputStream(f.inputStream().buffered(), "UTF-8", true, true).use { zin ->
        while (true) {
            val e = try { zin.nextEntry } catch (x: Exception) { null } ?: break
            if (job?.cancelled == true) break
            val p = norm(e.name)
            if (p.isEmpty()) continue
            try {
                if (e.isDirectory) { safeOut(dest, p).mkdirs(); continue }
                if (!zin.canReadEntryData(e)) continue
                val out = safeOut(dest, p)
                out.parentFile?.mkdirs()
                java.io.FileOutputStream(out).use { o -> while (true) { val k = zin.read(buf); if (k < 0) break; o.write(buf, 0, k); job?.done?.addAndGet(k.toLong()) } }
                n++
            } catch (x: java.io.IOException) {}
        }
    }
    if (n == 0) throw IOException("nothing written")
    return n
}

internal fun archiveExtractOutcome(f: File, dest: File, job: FileJob? = null): ArchiveExtractOutcome = try {
    if (kindOf(f) == "zip" && !f.name.lowercase().endsWith(".001") && ArchiveKeys.get(f) == null && !isEncryptedZip(f)) {
        val (n, bad) = try { zipExtractFast(f, dest, job) } catch (x: Exception) { zipExtractStream(f, dest, job) to 0 }
        val more = if (bad > 0) tr(" · $bad could not be read", " · $bad dosya okunamadı") else ""
        ArchiveExtractOutcome(tr("Extracted $n files to ${dest.name}", "$n dosya ${dest.name} içine çıkarıldı") + more, job?.cancelled != true)
    } else archiveExtractSlow(f, dest, job)
} catch (x: Exception) { ArchiveExtractOutcome(tr("Could not extract ${f.name}", "${f.name} çıkarılamadı"), false) }

private fun archiveExtractSlow(f: File, dest: File, job: FileJob? = null): ArchiveExtractOutcome = try {
    dest.mkdirs()
    val root = dest.canonicalPath + File.separator
    var n = 0
    val buf = ByteArray(256 * 1024)
    val made = HashSet<String>()
    walk(f) { e, open ->
        if (job?.cancelled == true) return@walk
        if (e.path.split('/').any { it == ".." }) return@walk
        val out = safeOut(dest, e.path)
        if (!out.canonicalPath.startsWith(root)) return@walk
        if (e.dir) { if (made.add(out.path)) out.mkdirs() } else try {
            out.parentFile?.let { if (made.add(it.path)) it.mkdirs() }
            // copied in blocks, so the bar of the job moves and a cross stops it between blocks
            open().use { i -> out.outputStream().use { o -> while (job?.cancelled != true) { while (job?.paused == true && !job.cancelled) Thread.sleep(150); val k = i.read(buf); if (k < 0) break; o.write(buf, 0, k); job?.done?.addAndGet(k.toLong()) } } }
            if (e.time > 0) out.setLastModified(e.time)
            n++
        } catch (x: java.io.IOException) {}
    }
    ArchiveExtractOutcome(tr("Extracted $n files to ${dest.name}", "$n dosya ${dest.name} içine çıkarıldı"), job?.cancelled != true)
} catch (x: Exception) { ArchiveExtractOutcome(tr("Could not extract ${f.name}", "${f.name} çıkarılamadı"), false) }

private fun treeRoot(tree: Uri): Uri =
    DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

private fun treeChild(ctx: android.content.Context, tree: Uri, parent: Uri, name: String): Uri? {
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(
        tree,
        DocumentsContract.getDocumentId(parent),
    )
    return ctx.contentResolver.query(
        children,
        arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        while (cursor.moveToNext()) {
            if (cursor.getString(nameColumn) == name) {
                return@use DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(idColumn))
            }
        }
        null
    }
}

private fun treeIsDirectory(ctx: android.content.Context, uri: Uri): Boolean? {
    return ctx.contentResolver.query(
        uri,
        arrayOf(DocumentsContract.Document.COLUMN_MIME_TYPE),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) == DocumentsContract.Document.MIME_TYPE_DIR else null
    }
}

private fun treeDirectory(ctx: android.content.Context, tree: Uri, parent: Uri, name: String): Uri {
    var candidate = name
    var number = 2
    while (true) {
        val found = treeChild(ctx, tree, parent, candidate)
        if (found != null) {
            when (treeIsDirectory(ctx, found)) {
                true -> return found
                false -> Unit
                null -> throw IOException("Could not inspect existing item $candidate")
            }
            candidate = "$name ($number)"
            number++
        } else {
            return DocumentsContract.createDocument(
                ctx.contentResolver,
                parent,
                DocumentsContract.Document.MIME_TYPE_DIR,
                candidate,
            ) ?: throw IOException("Could not create folder $candidate")
        }
    }
}

private fun uniqueTreeDirectory(ctx: android.content.Context, tree: Uri, parent: Uri, wanted: String): Uri {
    var name = wanted
    var number = 2
    while (treeChild(ctx, tree, parent, name) != null) {
        name = "$wanted ($number)"
        number++
    }
    return treeDirectory(ctx, tree, parent, name)
}

private fun treeFile(ctx: android.content.Context, tree: Uri, parent: Uri, wanted: String): Uri {
    val dot = wanted.lastIndexOf('.').takeIf { it > 0 } ?: wanted.length
    val stem = wanted.substring(0, dot)
    val ext = wanted.substring(dot)
    var name = wanted
    var number = 2
    while (treeChild(ctx, tree, parent, name) != null) {
        name = "$stem ($number)$ext"
        number++
    }
    return DocumentsContract.createDocument(ctx.contentResolver, parent, "application/octet-stream", name)
        ?: throw IOException("Could not create file $name")
}

private fun archiveExtractTreeOutcome(
    f: File,
    ctx: android.content.Context,
    tree: Uri,
    destination: Uri,
    job: FileJob? = null,
): ArchiveExtractOutcome = try {
    var count = 0
    walk(f) { entry, open ->
        if (job?.cancelled == true) return@walk
        val parts = norm(entry.path).split('/').filter { it.isNotBlank() }
        if (parts.isEmpty() || parts.any { it == "." || it == ".." }) return@walk
        var parent = destination
        parts.dropLast(1).forEach { parent = treeDirectory(ctx, tree, parent, it) }
        val leaf = parts.last()
        if (entry.dir) {
            treeDirectory(ctx, tree, parent, leaf)
        } else {
            val outUri = treeFile(ctx, tree, parent, leaf)
            try {
                val output = ctx.contentResolver.openOutputStream(outUri, "wt")
                    ?: throw IOException("Could not write ${entry.path}")
                open().use { input -> output.buffered(256 * 1024).use { out ->
                    val buffer = ByteArray(256 * 1024)
                    while (job?.cancelled != true) {
                        while (job?.paused == true && !job.cancelled) Thread.sleep(150)
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        job?.done?.addAndGet(read.toLong())
                    }
                } }
                if (job?.cancelled == true) {
                    DocumentsContract.deleteDocument(ctx.contentResolver, outUri)
                    return@walk
                }
            } catch (e: Exception) {
                DocumentsContract.deleteDocument(ctx.contentResolver, outUri)
                throw e
            }
            count++
        }
    }
    ArchiveExtractOutcome(tr("Extracted $count files", "$count dosya çıkarıldı"), job?.cancelled != true)
} catch (x: Exception) {
    ArchiveExtractOutcome(tr("Could not extract ${f.name}: ${x.message}", "${f.name} çıkarılamadı: ${x.message}"), false)
}

internal fun archiveExtract(f: File, dest: File, job: FileJob? = null): String = archiveExtractOutcome(f, dest, job).message

/** Writes one entry to [out]. */
/** The entries picked in an archive ([sel] are entry paths; a picked folder brings everything under it) written into [dest].
 *  Each file keeps its path from the picked item's parent, so a folder comes out whole with its name. Returns the files written.
 *  shortcut: each file is read out with its own pass over the archive, a single pass per archive is the upgrade. */
internal fun archiveExtractSel(f: File, sel: Set<String>, all: List<AEntry>, dest: File, job: FileJob? = null): List<File> {
    val out = ArrayList<File>()
    val parents = sel.associateWith { it.substringBeforeLast('/', "") }
    // the targets are fixed first, then the archive is read once for all of them (a tar or 7z was read again from the start for every file)
    val targets = HashMap<String, File>()
    all.filter { !it.dir }.forEach { e ->
        val pick = sel.firstOrNull { e.path == it || e.path.startsWith("$it/") } ?: return@forEach
        val want = File(dest, e.path.removePrefix(parents.getValue(pick)).trimStart('/'))
        val parentDir = want.parentFile ?: dest
        parentDir.mkdirs()
        targets[e.path] = uniqueFile(parentDir, want.name).also { t -> t.parentFile?.mkdirs() }
    }
    if (targets.isEmpty()) return out
    var left = targets.size
    try {
        walk(f) { e, open ->
            val t = targets[e.path]
            if (t != null && !e.dir) {
                if (job?.cancelled == true) throw Stop
                open().use { i -> t.outputStream().buffered(256 * 1024).use { o ->
                    // counted into the job as it goes (the notification and the bar in Files show it)
                    val buf = ByteArray(256 * 1024)
                    while (true) { while (job?.paused == true && !job.cancelled) Thread.sleep(150); if (job?.cancelled == true) break; val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); job?.done?.addAndGet(n.toLong()) }
                } }
                out += t
                if (--left <= 0) throw Stop
            }
        }
    } catch (s: Stop) { }
    return out
}

/** The file entries covered by a pick ([sel] entry paths; a picked folder covers everything under it). */
internal fun archivePicked(sel: Set<String>, all: List<AEntry>): List<AEntry> =
    all.filter { e -> !e.dir && sel.any { e.path == it || e.path.startsWith("$it/") } }

/** Takes [paths] (and everything under the folders among them) out of a zip-family archive by writing a new copy without them,
 *  then replacing the old file, so the space comes back. An APK loses its signature this way; that is accepted.
 *  shortcut: the whole archive is rewritten once per cut, not per file. Returns "" on success, else the reason. */
internal fun archiveRemove(f: File, paths: Set<String>): String {
    // an APK loses its signature when entries leave it; that is accepted
    if (kindOf(f) != "zip") return "unsupported"
    val tmp = File(f.parentFile, f.name + ".tmp")
    return try {
        ZipFile(f).use { z ->
            ZipOutputStream(tmp.outputStream().buffered()).use { zo ->
                z.entries().asSequence().forEach { e ->
                    val name = e.name.trimEnd('/')
                    if (paths.any { name == it || name.startsWith("$it/") }) return@forEach
                    zo.putNextEntry(ZipEntry(e.name))
                    if (!e.isDirectory) z.getInputStream(e).use { it.copyTo(zo) }
                    zo.closeEntry()
                }
            }
        }
        if (!f.delete() || !tmp.renameTo(f)) { tmp.delete(); "write" } else ""
    } catch (e: Exception) {
        tmp.delete()
        e.message ?: "write"
    }
}

/** Puts [files] (archive path to local file, a folder as its own path with a trailing slash in the archive) into a zip-family archive by writing a new copy, as [archiveRemove] does.
 *  A path already in the archive is replaced, with everything under it. Returns "" on success, else the reason.
 *  shortcut: zip only; 7z and rar are not written here yet. */
internal fun archiveAddZip(f: File, files: List<Pair<String, File>>): String {
    if (f.extension.lowercase() in setOf("apk", "apks", "xapk", "apkm")) return "apk"
    if (kindOf(f) != "zip") return "unsupported"
    val names = files.map { it.first.trimEnd('/') }.toSet()
    val tmp = File(f.parentFile, f.name + ".tmp")
    return try {
        ZipFile(f).use { z ->
            ZipOutputStream(tmp.outputStream().buffered()).use { zo ->
                z.entries().asSequence().forEach { e ->
                    val name = e.name.trimEnd('/')
                    if (names.any { name == it || name.startsWith("$it/") }) return@forEach
                    zo.putNextEntry(ZipEntry(e.name))
                    if (!e.isDirectory) z.getInputStream(e).use { it.copyTo(zo) }
                    zo.closeEntry()
                }
                files.forEach { (path, src) ->
                    if (src.isDirectory) zo.putNextEntry(ZipEntry("${path.trimEnd('/')}/"))
                    else { zo.putNextEntry(ZipEntry(path)); src.inputStream().use { it.copyTo(zo) } }
                    zo.closeEntry()
                }
            }
        }
        if (!f.delete() || !tmp.renameTo(f)) { tmp.delete(); "write" } else ""
    } catch (e: Exception) {
        tmp.delete()
        e.message ?: "write"
    }
}

internal fun archiveExtractOne(f: File, path: String, out: File): Boolean {
    var ok = false
    try {
        walk(f) { e, open ->
            if (e.path == path && !e.dir) {
                out.parentFile?.mkdirs()
                open().use { i -> out.outputStream().use { i.copyTo(it) } }
                ok = true
                throw Stop
            }
        }
    } catch (s: Stop) { }
    return ok
}

/** Reads every byte of every entry: the zip and gzip checksums are verified on the way. */
internal fun archiveTest(f: File): String = try {
    var n = 0
    var bytes = 0L
    val buf = ByteArray(65536)
    walk(f) { e, open ->
        if (!e.dir) { open().use { i -> while (true) { val r = i.read(buf); if (r < 0) break; bytes += r } }; n++ }
    }
    tr("OK: $n files, ${Guard.gb(bytes)}", "Sağlam: $n dosya, ${Guard.gb(bytes)}")
} catch (x: Exception) { tr("Damaged: ${x.message.orEmpty()}", "Bozuk: ${x.message.orEmpty()}") }

private fun archiveInfo(f: File): List<Pair<String, String>> {
    val es = archiveEntries(f)
    val total = es.sumOf { it.size }
    val packed = if (kindOf(f) == "zip") es.sumOf { it.packed } else f.length()
    return listOf(
        tr("Type", "Tür") to kindOf(f).uppercase(),
        tr("File size", "Dosya boyutu") to Guard.gb(f.length()),
        tr("Unpacked", "Açılmış") to Guard.gb(total),
        tr("Packed", "Sıkıştırılmış") to Guard.gb(packed),
        tr("Files", "Dosya") to es.count { !it.dir }.toString(),
        tr("Folders", "Klasör") to es.count { it.dir }.toString(),
        tr("Ratio", "Oran") to if (total > 0) "%.0f%%".format(packed * 100.0 / total) else "-",
    )
}

/** Zips [files] into [dir] as [name] at [level] (0 store, 1 fast, 6 normal, 9 max). Returns a note. */
private fun archiveAdd(files: List<File>, dir: File, name: String, level: Int): String {
    val target = uniqueFile(dir, name.trim().removeSuffix(".zip").ifBlank { "Archive" } + ".zip")
    return runCatching {
        ZipOutputStream(target.outputStream().buffered()).use { zos ->
            zos.setLevel(level)
            for (f in files) {
                val base = f.parentFile ?: dir
                for (e in f.walkTopDown()) {
                    if (e == target) continue
                    val rel = e.relativeTo(base).path
                    if (e.isDirectory) zos.putNextEntry(ZipEntry("$rel/")) else { zos.putNextEntry(ZipEntry(rel)); e.inputStream().use { it.copyTo(zos) } }
                    zos.closeEntry()
                }
            }
        }
        tr("Created ${target.name}", "${target.name} oluşturuldu")
    }.getOrElse { target.delete(); tr("Could not create the archive", "Arşiv oluşturulamadı") }
}

private class ApkMeta(val label: String, val pkg: String, val ver: String, val min: Int, val target: Int, val perms: List<String>, val icon: ImageBitmap?, val sig: String = "", val installed: String? = null)

private fun apkMeta(ctx: android.content.Context, f: File): ApkMeta? = try {
    val pm = ctx.packageManager
    if (!f.extension.equals("apk", true)) bundleMeta(ctx, f) else {
        val info = pm.getPackageArchiveInfo(f.path, PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES)
        val app = info?.applicationInfo
        if (info == null || app == null) null else {
            app.sourceDir = f.path; app.publicSourceDir = f.path
            val sig = runCatching { java.security.MessageDigest.getInstance("SHA-256").digest(com.umutk.pulse.Compat.signers(info)!![0].toByteArray()).take(6).joinToString("") { "%02x".format(it) } }.getOrDefault("")
            val ver = "${info.versionName.orEmpty()} (${com.umutk.pulse.Compat.longVersion(info)})"
            ApkMeta(app.loadLabel(pm).toString(), info.packageName, ver, if (android.os.Build.VERSION.SDK_INT >= 24) app.minSdkVersion else 0, app.targetSdkVersion,
                info.requestedPermissions?.toList().orEmpty(), runCatching { app.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull(), sig, installedOf(pm, info.packageName))
        }
    }
} catch (e: Exception) { null }

private fun installedOf(pm: PackageManager, pkg: String): String? = runCatching { pm.getPackageInfo(pkg, 0).let { "${it.versionName.orEmpty()} (${com.umutk.pulse.Compat.longVersion(it)})" } }.getOrNull()

/** .xapk: the name, package and version from its manifest.json (icon.png as icon); .apks / .apkm: null, the dialog shows the file name and size. */
private fun bundleMeta(ctx: android.content.Context, f: File): ApkMeta? = java.util.zip.ZipFile(f).use { z ->
    val en = z.getEntry("manifest.json") ?: return null
    val j = org.json.JSONObject(z.getInputStream(en).use { it.readBytes().decodeToString() })
    val pkg = j.optString("package_name")
    val icon = z.getEntry("icon.png")?.let { e -> runCatching { z.getInputStream(e).use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull() }
    ApkMeta(j.optString("name", f.name), pkg, "${j.optString("version_name")} (${j.optString("version_code")})", j.optString("min_sdk_version").toIntOrNull() ?: 0,
        j.optString("target_sdk_version").toIntOrNull() ?: 0, (j.optJSONArray("permissions")?.let { a -> List(a.length()) { a.optString(it) } }).orEmpty(), icon, "", installedOf(ctx.packageManager, pkg))
}

/** The archive entries of the ⋮ menu as (label, icon key, request kind). */
private fun shortName(f: File): String = baseName(f).let { if (it.length > 14) it.take(13) + "…" else it }

internal fun archiveMenu(f: File): List<Triple<String, String, String>> = listOf(
    Triple(tr("Open archive", "Arşivi aç"), "zip", "open"),
    Triple(tr("Extract to ${shortName(f)}/", "${shortName(f)}/ içine çıkar"), "extract", "named"),
    Triple(tr("Add to archive…", "Arşive ekle…"), "zip", "add"),
    Triple(tr("Archive info", "Arşiv bilgisi"), "info", "info"),
)

/** Source volumes for a split archive; the first volume is the archive's visible entry in Files. */
private fun archiveSources(f: File): List<File> {
    if (!f.name.endsWith(".001") || !isFirstPart(f)) return listOf(f)
    val stem = f.name.dropLast(4)
    return generateSequence(1) { it + 1 }
        .map { File(f.parentFile, "$stem.${it.toString().padStart(3, '0')}") }
        .takeWhile { it.isFile }
        .toList()
}

private fun deleteArchiveSources(f: File): List<File> =
    archiveSources(f).filterNot { it.delete() }

/** Runs one archive request: a browser, a dialog, or a quick job whose result goes to [onNote]. [onChanged] fires after files were written. */
@Composable
internal fun ArchiveHost(req: ArcReq, onClose: () -> Unit, onNote: (String) -> Unit, onChanged: () -> Unit, onView: (File) -> Unit) {
    val ctx = LocalContext.current
    val f = req.file
    val parent = f.parentFile ?: f
    var kind by remember(req) { mutableStateOf(req.kind) }
    LaunchedEffect(req) {
        File(ctx.cacheDir, "arc").deleteRecursively()
        if (kind == "here" || kind == "named" || kind == "each" || kind == "destination" || kind == "test") FileJobs.scope.launch {
            // extracting shows a bar in the Files screen (FileJobLines) instead of a "Working" text
            val job = if (kind == "test") null else FileJobs.begin(
                ctx,
                if (kind == "each" || (kind == "destination" && req.files.size > 1)) tr("Extracting archives", "Arşivler çıkarılıyor") else tr("Extracting ${f.name}", "${f.name} çıkarılıyor"),
                withContext(Dispatchers.IO) {
                    runCatching {
                        (if (kind == "each" || kind == "destination") req.files else listOf(f)).sumOf { archive ->
                            archiveEntries(archive).filter { !it.dir }.sumOf { it.size }
                        }
                    }.getOrDefault(0L)
                }.coerceAtLeast(1L),
            )
            val note = withContext(Dispatchers.IO) {
                fun extract(archive: File, destination: File): String {
                    val outcome = archiveExtractOutcome(archive, destination, job)
                    if (!outcome.succeeded || req.deletePolicy == ArchiveDeletePolicy.NONE) return outcome.message
                    job?.finalizing = true
                    val failed = deleteArchiveSources(archive)
                    return if (failed.isEmpty()) outcome.message
                    else outcome.message + " · " + tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
                }
                when (kind) {
                    "here" -> extract(f, parent)
                    "named" -> extract(f, uniqueFile(parent, baseName(f)))
                    "each" -> archiveExtractEach(req.files, deletePolicy = req.deletePolicy, job = job)
                    "destination" -> {
                        val target = req.destination
                        when {
                            target == null -> tr("No destination folder was selected", "Hedef klasör seçilmedi")
                            req.files.size > 1 -> archiveExtractEach(req.files, target, req.deletePolicy, job)
                            else -> extract(f, target)
                        }
                    }
                    else -> archiveTest(f)
                }
            }
            job?.let { FileJobs.end(ctx, it, if (it.cancelled) tr("Cancelled", "İptal edildi") else note) }
            onNote(if (job?.cancelled == true) "" else note); onChanged(); onClose()
        }
    }
    when (kind) {
        "open" -> ArcBrowser(f, onClose, onNote, onChanged, onView)
        "apk" -> ApkInfo(f, onClose) { kind = "open" }
        "info" -> {
            val rows by produceRows(f)
            WinAlert(onDismissRequest = onClose, title = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = { rows?.let { InfoRows(it) } ?: Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp) },
                confirmButton = { TextButton(onClose) { Text(tr("Close", "Kapat")) } })
        }
        "add" -> AddDialog(req.files, parent, onClose, onNote, onChanged)
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ExtractOptionsDialog(files: List<File>, onClose: () -> Unit, onNote: (String) -> Unit, onChanged: () -> Unit, onDelete: (List<File>) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val archives = remember(files) { files.filter(::isArchiveFile) }
    var deletePolicy by remember { mutableStateOf(ArchiveDeletePolicy.NONE) }
    var pendingSeparateFolders by remember { mutableStateOf(false) }
    var extracting by remember { mutableStateOf(false) }

    fun startExtract(destination: File?, intoSeparateFolders: Boolean) {
        if (extracting) return
        extracting = true
        FileJobs.scope.launch {
            val total = withContext(Dispatchers.IO) {
                archives.sumOf { archive ->
                    try { archiveEntries(archive).filter { !it.dir }.sumOf { it.size } }
                    catch (_: Exception) { 0L }
                }.coerceAtLeast(1L)
            }
            val job = FileJobs.begin(ctx, tr("Extracting archives", "Arşivler çıkarılıyor"), total)
            val result = withContext(Dispatchers.IO) {
                if (intoSeparateFolders) archiveExtractEach(archives, destination, deletePolicy, job)
                else {
                    val archive = archives.single()
                    val target = destination ?: archive.parentFile ?: File(".")
                    val outcome = archiveExtractOutcome(archive, target, job)
                    when {
                        !outcome.succeeded -> outcome.message
                        deletePolicy != ArchiveDeletePolicy.NONE -> {
                            job.finalizing = true
                            val failed = deleteArchiveSources(archive)
                            if (failed.isEmpty()) outcome.message
                            else outcome.message + " · " + tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
                        }
                        else -> outcome.message
                    }
                }
            }
            val finalNote = if (job.cancelled) tr("Extraction cancelled", "Çıkarma iptal edildi") else result
            FileJobs.end(ctx, job, finalNote)
            onClose()
            onNote(finalNote)
            onChanged()
        }
    }

    val folderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        com.umutk.pulse.PulsePick.PickFolder(),
    ) { path ->
        if (!path.isNullOrBlank()) {
            startExtract(File(path), pendingSeparateFolders)
        }
    }

    WinAlert(
        onDismissRequest = { if (!extracting) onClose() },
        title = { Text(tr("Extract archive", "Arşivi çıkar")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (archives.size == 1) archives.first().name
                    else tr("${archives.size} archives selected", "${archives.size} arşiv seçildi"),
                    color = T.sub,
                    fontSize = 13.sp,
                )
                if (extracting) {
                    Text(tr("Extracting…", "Çıkarılıyor…"), color = T.sub, fontSize = 13.sp)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Delete originals", "Arşivleri sil"), Modifier.weight(1f), color = T.text, fontSize = 13.sp)
                        Box(
                            Modifier.size(42.dp).combinedClickable(
                                onClick = { deletePolicy = if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) ArchiveDeletePolicy.NONE else ArchiveDeletePolicy.EACH_SUCCESS },
                                onLongClick = {
                                    android.widget.Toast.makeText(ctx, tr("Toggle deleting these archives after a successful extraction", "Başarılı çıkarma sonrası bu arşivleri silmeyi aç/kapat"), android.widget.Toast.LENGTH_SHORT).show()
                                },
                            ).semantics { contentDescription = tr("Delete after extraction", "Çıkarma sonrası sil") },
                            contentAlignment = Alignment.Center,
                        ) {
                            FilesIc("delete", if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) Look.accent else T.sub, 23.dp)
                        }
                        Box(
                            Modifier.size(42.dp).combinedClickable(
                                onClick = { deletePolicy = if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) ArchiveDeletePolicy.NONE else ArchiveDeletePolicy.ALL_SUCCESS },
                                onLongClick = {
                                    android.widget.Toast.makeText(ctx, tr("Delete all selected archives only after every extraction succeeds", "Seçili arşivlerin tümünü yalnızca hepsi başarıyla çıkarılırsa sil"), android.widget.Toast.LENGTH_SHORT).show()
                                },
                            ).semantics { contentDescription = tr("Delete selected archives after all extractions succeed", "Tüm çıkarma işlemleri başarılı olunca seçili arşivleri sil") },
                            contentAlignment = Alignment.Center,
                        ) {
                            FilesIc("history", if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) Look.accent else T.sub, 23.dp)
                            if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS) Box(Modifier.align(Alignment.BottomEnd).size(17.dp).background(T.panel, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                                FilesIc("delete", Look.accent, 11.dp)
                            }
                        }
                    }
                    if (archives.size == 1) {
                        PButton(tr("Extract into its own folder", "Kendi klasörüne çıkar"), Modifier.fillMaxWidth()) {
                            val archive = archives.first()
                            startExtract(uniqueFile(archive.parentFile ?: File("."), baseName(archive)), false)
                        }
                    } else {
                        PButton(tr("Extract all into separate folders", "Tümünü ayrı klasörlere çıkar"), Modifier.fillMaxWidth()) {
                            pendingSeparateFolders = true
                            folderPicker.launch(Unit)
                        }
                    }
                    PButton(tr("Choose destination…", "Hedef klasör seç…"), Modifier.fillMaxWidth()) {
                        pendingSeparateFolders = archives.size > 1
                        folderPicker.launch(Unit)
                    }
                }
            }
        },
        confirmButton = { TextButton({ if (!extracting) onClose() }, enabled = !extracting) { Text(tr("Close", "Kapat")) } },
    )
}

@Composable
private fun produceRows(f: File) = androidx.compose.runtime.produceState<List<Pair<String, String>>?>(null, f) {
    value = withContext(Dispatchers.IO) { runCatching { archiveInfo(f) }.getOrElse { listOf(tr("Error", "Hata") to it.message.orEmpty()) } }
}

@Composable
private fun AddDialog(files: List<File>, dir: File, onClose: () -> Unit, onNote: (String) -> Unit, onChanged: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(if (files.size == 1) files[0].nameWithoutExtension else "Archive") }
    var level by remember { mutableStateOf(6) }
    WinAlert(onDismissRequest = onClose, title = { Text(tr("Add to archive", "Arşive ekle")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to tr("Store", "Sıkıştırma yok"), 1 to tr("Fast", "Hızlı"), 6 to tr("Normal", "Normal"), 9 to tr("Max", "En iyi")).forEach { (l, t) -> PChip(level == l, t) { level = l } }
                }
                Text("ZIP", color = T.sub, fontSize = 11.sp)
            }
        },
        confirmButton = { TextButton({
            scope.launch { onNote(tr("Working…", "Çalışıyor…")); onClose(); onNote(withContext(Dispatchers.IO) { archiveAdd(files, dir, name, level) }); onChanged() }
        }) { Text(tr("Add", "Ekle")) } },
        dismissButton = { TextButton(onClose) { Text(tr("Cancel", "Vazgeç")) } })
}

private val ARC_IMG = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
private val arcThumbGate = kotlinx.coroutines.sync.Semaphore(2)

/** A small picture of one image inside an archive: a plain zip is read straight at that entry, other kinds (7z, rar, tar, a locked zip) are walked to it. */
private suspend fun arcThumb(ctx: android.content.Context, f: File, path: String, size: Long): androidx.compose.ui.graphics.ImageBitmap? = withContext(Dispatchers.IO) {
    if (size > (60L shl 20)) return@withContext null
    arcThumbGate.acquire()
    try {
        runCatching {
            val out = File(ctx.cacheDir, "arc/t/${(f.path + "|" + path).hashCode().toUInt()}.${path.substringAfterLast('.', "img")}")
            if (!out.isFile || out.length() == 0L) {
                out.parentFile?.mkdirs()
                val fast = kindOf(f) == "zip" && !isEncryptedZip(f) && runCatching {
                    java.util.zip.ZipFile(f).use { z -> val e = z.getEntry(path); if (e == null) false else { z.getInputStream(e).use { i -> out.outputStream().use { i.copyTo(it) } }; true } }
                }.getOrDefault(false) || kindOf(f) == "zip" && !isEncryptedZip(f) && runCatching {
                    ZipX.open(f).use { z -> val e = ZipX.entries(z).firstOrNull { norm(ZipX.name(it)) == path }; if (e == null) false else { ZipX.stream(z, e).use { i -> out.outputStream().use { i.copyTo(it) } }; true } }
                }.getOrDefault(false)
                if (!fast && !archiveExtractOne(f, path, out)) return@runCatching null
            }
            // not a picture: the preview Files makes for that kind of file
            if (out.extension.lowercase() !in ARC_IMG) return@runCatching Thumbs.load(ctx, out)
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(out.path, o)
            var k = 1; while (o.outWidth / (k * 2) >= 96 && o.outHeight / (k * 2) >= 96) k *= 2
            val b = android.graphics.BitmapFactory.decodeFile(out.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = k })
                ?: if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(out)) { d, info, _ ->
                    d.setTargetSampleSize(maxOf(1, maxOf(info.size.width, info.size.height) / 128)); d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE } else null
            b?.asImageBitmap()
        }.getOrNull()
    } finally { arcThumbGate.release() }
}

/** A file inside an archive: a picture shows its own thumbnail. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ArcFileRow(f: File, path: String, size: Long, name: String, sub: String, onClick: () -> Unit, onLong: () -> Unit) {
    val ctx = LocalContext.current
    val img = name.substringAfterLast('.', "").lowercase() in ARC_IMG
    // a PDF, a document, an app, a song or code inside the archive gets its preview too, as outside it
    val prev = img || (canPreview(File(name)) && size in 1..(60L shl 20))
    // keyed on the entry: a row reused for another entry (a folder opened, or back out of one) drops the last entry's picture at once
    val thumb by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f, path) { value = null; if (prev && FilesPrefs.thumbs) value = arcThumb(ctx, f, path, size) }
    Row(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLong).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            val t = thumb
            if (t != null) Image(t, null, Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            else FilesIc(if (img) "image" else exKindIcon(File(name)), Look.accent, 20.dp)
        }
        Spacer(Modifier.width(10.dp))
        Text(name, Modifier.weight(1f), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 11.sp)
    }
}

@Composable
private fun ArcRow(icon: String, name: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        FilesIc(icon, Look.accent, 20.dp)
        Spacer(Modifier.width(10.dp))
        Text(name, Modifier.weight(1f), color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 11.sp)
    }
}

/** Tap on an APK / bundle: the whole file name, what is inside (app, package, versions, SDK, signature, parts), then Install, Browse and, for bundles, Save as APKs. */
@Composable
internal fun ApkInfo(f: File, onClose: () -> Unit, onView: () -> Unit) {
    val ctx = LocalContext.current
    val bundle = !f.extension.equals("apk", true)
    val meta by androidx.compose.runtime.produceState<ApkMeta?>(null, f) { value = withContext(Dispatchers.IO) { runCatching { apkMeta(ctx, f) }.getOrNull() } }
    val parts by androidx.compose.runtime.produceState<List<AEntry>>(emptyList(), f) {
        value = if (bundle) withContext(Dispatchers.IO) { runCatching { archiveEntries(f).filter { !it.dir && it.path.endsWith(".apk", true) } }.getOrDefault(emptyList()) } else emptyList()
    }
    val scope = rememberCoroutineScope()
    val m = meta
    val abis = parts.map { it.path.substringAfterLast('/') }.mapNotNull { Regex("(arm64_v8a|armeabi_v7a|x86_64|x86|armeabi)", RegexOption.IGNORE_CASE).find(it)?.value?.replace('_', '-') }.distinct()
    val titleC: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically) {
            m?.icon?.let { Image(it, null, Modifier.size(40.dp)); Spacer(Modifier.width(12.dp)) }
            Text(m?.label?.takeIf { it.isNotBlank() } ?: f.name, Modifier.weight(1f))
        } }
    val textC: @Composable () -> Unit = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // the file name in full, wrapped, and selectable
            androidx.compose.foundation.text.selection.SelectionContainer { Text(f.name, color = T.text, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium) }
            val rows = buildList {
                add(tr("Type", "Tür") to if (bundle) f.extension.uppercase() + tr(" bundle", " paketi") else "APK")
                add(tr("File size", "Dosya boyutu") to Guard.gb(f.length()))
                add(tr("Folder", "Klasör") to (f.parentFile?.path ?: ""))
                if (m != null) {
                    if (m.pkg.isNotBlank()) add(tr("Package", "Paket") to m.pkg)
                    add(tr("Version", "Sürüm") to m.ver)
                    add(tr("Installed", "Kurulu") to (m.installed ?: tr("not installed", "kurulu değil")))
                    if (m.min > 0 || m.target > 0) add("SDK" to "min ${m.min}, target ${m.target}")
                    if (m.sig.isNotBlank()) add(tr("Signature", "İmza") to m.sig)
                    if (m.perms.isNotEmpty()) add(tr("Permissions", "İzinler") to m.perms.size.toString())
                }
                if (bundle) {
                    add(tr("Parts", "Parça") to parts.size.toString())
                    if (abis.isNotEmpty()) add("ABI" to abis.joinToString(", "))
                }
                add(tr("Modified", "Değiştirilme") to DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(f.lastModified())))
            }
            InfoRows(rows)
            if (bundle && parts.isNotEmpty()) {
                Text(tr("Parts", "Parçalar"), color = T.sub, fontSize = 12.sp)
                parts.sortedByDescending { it.size }.forEach { e ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(e.path.substringAfterLast('/'), Modifier.weight(1f), color = T.text, fontSize = 12.sp)
                        Text(Guard.gb(e.size), color = T.sub, fontSize = 12.sp)
                    }
                }
            }
        } }
    val save: () -> Unit = {
        scope.launch {
            val note = withContext(Dispatchers.IO) { runCatching { apkExport(f) }.getOrElse { tr("Could not save", "Kaydedilemedi") } }
            android.widget.Toast.makeText(ctx, note, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    if (T.material) {
        // Material: a rounded card in the window's own colours, a filled Install, tonal Browse / Save APKs, a plain Cancel
        val w = com.umutk.pulse.LocalWindowLook.current
        androidx.compose.ui.window.Dialog(onClose) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(w.panel).border(1.dp, w.line, RoundedCornerShape(28.dp)).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp)) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides w.text, androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(color = w.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) { titleC() }
                Spacer(Modifier.height(14.dp))
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides w.text) { textC() }
                Spacer(Modifier.height(18.dp))
                @Composable fun pill(label: String, fill: Color, ink: Color, go: () -> Unit) =
                    Text(label, Modifier.clip(RoundedCornerShape(20.dp)).background(fill).clickable(onClick = go).padding(horizontal = 14.dp, vertical = 10.dp), color = ink, fontSize = 14.sp, maxLines = 1, softWrap = false, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Cancel", "İptal"), Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClose).padding(horizontal = 12.dp, vertical = 10.dp), color = w.text.copy(alpha = .75f), fontSize = 14.sp, maxLines = 1, softWrap = false, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
                    pill(tr("Browse", "Gözat"), w.text.copy(alpha = .09f), w.text, onView)
                    if (bundle) pill(tr("Save APKs", "APK'ları kaydet"), w.text.copy(alpha = .09f), w.text, save)
                    pill(tr("Install", "Yükle"), w.accent.copy(alpha = 1f), com.umutk.pulse.onAccent(w.accent.copy(alpha = 1f))) { onClose(); apkInstall(ctx, f) }
                }
            }
        }
        return
    }
    WinAlert(onDismissRequest = onClose, title = titleC, text = textC,
        confirmButton = { Row {
            TextButton(onView) { Text(tr("Browse", "Gözat")) }
            if (bundle) TextButton(save) { Text(tr("Save APKs", "APK'ları kaydet")) }
            TextButton({ onClose(); apkInstall(ctx, f) }) { Text(tr("Install", "Yükle")) }
        } },
        dismissButton = { TextButton(onClose) { Text(tr("Cancel", "İptal")) } })
}

/** The .apk files of a bundle (not OBB data) go into their own folder under Download, ready for any installer. */
private fun apkExport(f: File): String {
    val out = uniqueDir(File(android.os.Environment.getExternalStorageDirectory(), "Download"), baseName(f))
    out.mkdirs()
    var n = 0
    java.util.zip.ZipFile(f).use { z ->
        val en = z.entries()
        while (en.hasMoreElements()) {
            val e = en.nextElement()
            val name = e.name.substringAfterLast('/')
            if (e.isDirectory || !name.endsWith(".apk", true)) continue
            val dst = File(out, name).canonicalFile
            if (dst.parentFile != out.canonicalFile) continue
            z.getInputStream(e).use { i -> dst.outputStream().buffered(1 shl 20).use { o -> i.copyTo(o, 1 shl 20) } }
            n++
        }
    }
    if (n == 0) { out.delete(); return tr("No APK inside", "İçinde APK yok") }
    return tr("Saved $n APKs to Download/${out.name}", "$n APK Download/${out.name} içine kaydedildi")
}

/** The system's package installer that can take [i] (Google's or AOSP's), or null. */
internal fun systemInstaller(ctx: android.content.Context, i: android.content.Intent): String? = runCatching {
    ctx.packageManager.queryIntentActivities(i, 0).map { it.activityInfo }
        .filter { (it.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0 }
        .sortedBy { if (it.packageName.contains("packageinstaller")) 0 else 1 }
        .firstOrNull()?.packageName
}.getOrNull()

private fun uniqueDir(dir: File, name: String): File {
    var d = File(dir, name); var n = 2
    while (d.exists()) { d = File(dir, "$name ($n)"); n++ }
    return d
}

/** Whether a tap can go straight to installing [f]: not in the Play build (it installs nothing), and a bundle only where Pulse's own installer is (the phone's takes single APKs). */
internal fun apkDirect(f: File) = com.umutk.pulse.BuildConfig.APK_INSTALL && (com.umutk.pulse.BuildConfig.LOCAL_AI || f.extension.equals("apk", true))

/** Starts the existing installer window; from the standalone Files app it is told to use the Files look. */
internal fun apkInstall(ctx: android.content.Context, f: File) {
    // lite, mini and the apps on their own have no installer of Pulse (its window stayed empty there): the phone's own installer opens the APK
    if (!com.umutk.pulse.BuildConfig.LOCAL_AI) {
        val sys = android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(com.umutk.pulse.PulsePick.uriOf(ctx, f), "application/vnd.android.package-archive")
            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        // straight to the phone's own installer: no chooser, and no third-party installer (SAI) picked up instead
        systemInstaller(ctx, sys)?.let { sys.setPackage(it) }
        runCatching { ctx.startActivity(sys) }.onFailure { android.widget.Toast.makeText(ctx, tr("No installer found", "Yükleyici bulunamadı"), android.widget.Toast.LENGTH_SHORT).show() }
        return
    }
    if (ctx is com.umutk.pulse.FilesActivity) {
        Installer.load(ctx); InstallShow.load(ctx)
        Thread { com.umutk.pulse.Shell.detectRoot() }.start()
        FilesInstall.file = f
        return
    }
    val i = android.content.Intent(ctx, com.umutk.pulse.features.InstallActivity::class.java).setDataAndType(com.umutk.pulse.PulsePick.uriOf(ctx, f), "application/vnd.android.package-archive")
        .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    if (ctx is com.umutk.pulse.FilesActivity) i.putExtra("look", FilesLook.theme)
    runCatching { ctx.startActivity(i) }
}

internal class ARow(val name: String, val dir: Boolean, var size: Long, var time: Long)

/** The entries one level below [cwd] ("" or "a/b/"): folders are made up from the paths, with the size of what they hold. */
internal fun childrenOf(all: List<AEntry>, cwd: String): List<ARow> {
    val m = LinkedHashMap<String, ARow>()
    for (e in all) {
        if (!e.path.startsWith(cwd)) continue
        val rest = e.path.substring(cwd.length)
        if (rest.isEmpty()) continue
        val seg = rest.substringBefore('/')
        val isDir = e.dir && !rest.contains('/') || rest.contains('/')
        val r = m.getOrPut(seg) { ARow(seg, isDir, 0, 0) }
        if (!e.dir) r.size += e.size
        if (!isDir || e.time > r.time) r.time = maxOf(r.time, e.time)
    }
    return m.values.sortedWith(compareBy<ARow> { !it.dir }.thenBy { it.name.lowercase() })
}

@Composable
private fun ArcBrowser(f: File, onClose: () -> Unit, onNote: (String) -> Unit, onChanged: () -> Unit, onView: (File) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var all by remember(f) { mutableStateOf<List<AEntry>?>(null) }
    var err by remember(f) { mutableStateOf("") }
    var cwd by remember(f) { mutableStateOf("") }
    var pick by remember(f) { mutableStateOf<String?>(null) }
    var apk by remember(f) { mutableStateOf<File?>(null) }
    var inner by remember(f) { mutableStateOf<File?>(null) }
    var mf by remember(f) { mutableStateOf(false) }
    val isApk = f.extension.equals("apk", true)
    val meta by androidx.compose.runtime.produceState<ApkMeta?>(null, f) { value = if (isApk) withContext(Dispatchers.IO) { apkMeta(ctx, f) } else null }
    LaunchedEffect(f) {
        try { all = withContext(Dispatchers.IO) { archiveEntries(f) } } catch (e: Exception) { all = emptyList(); err = e.message ?: "?" }
    }
    val list = all
    val rows = remember(list, cwd) { childrenOf(list.orEmpty(), cwd) }
    val fmt = remember { DateFormat.getDateInstance(DateFormat.SHORT) }
    // one entry out of the archive into the cache; the callback runs on the main thread with null when it failed
    fun toCache(path: String, then: (File?) -> Unit) {
        scope.launch {
            val out = File(ctx.cacheDir, "arc/${System.nanoTime()}/${path.substringAfterLast('/')}")
            val ok = withContext(Dispatchers.IO) { runCatching { archiveExtractOne(f, path, out) }.getOrDefault(false) }
            then(if (ok) out else null)
        }
    }
    WinAlert(onDismissRequest = { if (cwd.isNotEmpty()) cwd = cwd.dropLast(1).substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" } else onClose() },
        title = { Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.heightIn(max = 420.dp)) {
                val parts = cwd.trimEnd('/').split('/').filter { it.isNotEmpty() }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("/", Modifier.clickable { cwd = "" }.padding(end = 4.dp), color = Look.accent, fontSize = 13.sp)
                    parts.forEachIndexed { i, p ->
                        Text("$p /", Modifier.clickable { cwd = parts.take(i + 1).joinToString("/") + "/" }.padding(end = 4.dp), color = Look.accent, fontSize = 13.sp, maxLines = 1)
                    }
                }
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (isApk && cwd.isEmpty()) {
                        ArcRow("info", "AndroidManifest", meta?.pkg.orEmpty()) { mf = !mf }
                        meta?.takeIf { mf }?.let { m ->
                            InfoRows(listOf(tr("App", "Uygulama") to m.label, tr("Package", "Paket") to m.pkg, tr("Version", "Sürüm") to m.ver, "SDK" to "min ${m.min}, target ${m.target}"))
                            m.perms.forEach { Text(it.substringAfterLast('.'), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 30.dp)) }
                        }
                    }
                    when {
                        list == null -> Text(tr("Reading…", "Okunuyor…"), color = T.sub, fontSize = 13.sp)
                        err.isNotEmpty() -> Text(tr("Cannot read: $err", "Okunamadı: $err"), color = T.sub, fontSize = 13.sp)
                        rows.isEmpty() -> Text(tr("Empty", "Boş"), color = T.sub, fontSize = 13.sp)
                        // shortcut: only the first 400 rows of a folder are drawn, a lazy list is the upgrade
                        else -> rows.take(400).forEach { r ->
                            val sub = (if (r.dir) "" else Guard.gb(r.size) + "  ") + (if (r.time > 0) fmt.format(Date(r.time)) else "")
                            val p = cwd + r.name
                            if (r.dir) ArcRow("folder", r.name, sub.trim()) { cwd = "$p/" }
                            // a file opens straight away (a picture, a text, a video in the viewer); holding it offers View / Extract
                            else ArcFileRow(f, p, r.size, r.name, sub.trim(), onClick = {
                                if (r.name.endsWith(".apk", true)) toCache(p) { out -> if (out == null) onNote(tr("Could not read the entry", "Öğe okunamadı")) else if (apkDirect(out)) apkInstall(ctx, out) else apk = out }
                                else toCache(p) { out -> if (out != null) onView(out) else onNote(tr("Could not read the entry", "Öğe okunamadı")) }
                            }, onLong = { pick = p })
                        }
                    }
                    if (rows.size > 400) Text("+${rows.size - 400}", color = T.sub, fontSize = 11.sp)
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(tr("Close", "Kapat")) } })

    pick?.let { p ->
        val e = list?.firstOrNull { it.path == p }
        WinAlert(onDismissRequest = { pick = null }, title = { Text(p.substringAfterLast('/'), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text(Guard.gb(e?.size ?: 0), color = T.sub, fontSize = 13.sp) },
            confirmButton = { TextButton({ pick = null; toCache(p) { out -> if (out != null) { if (out.name.endsWith(".apk", true)) apk = out else onView(out) } else onNote(tr("Could not read the entry", "Öğe okunamadı")) } }) { Text(tr("View", "Göster")) } },
            dismissButton = { TextButton({
                pick = null
                scope.launch {
                    val out = uniqueFile(f.parentFile ?: f, p.substringAfterLast('/'))
                    val ok = withContext(Dispatchers.IO) { runCatching { archiveExtractOne(f, p, out) }.getOrDefault(false) }
                    onNote(if (ok) tr("Extracted ${out.name}", "${out.name} çıkarıldı") else tr("Could not extract", "Çıkarılamadı")); onChanged()
                }
            }) { Text(tr("Extract", "Çıkar")) } })
    }
    apk?.let { a -> ApkInfo(a, { apk = null }) { inner = a; apk = null } }
    inner?.let { a -> ArcBrowser(a, { inner = null }, onNote, onChanged, onView) }
}

/** The file manager's own look ("app" follows the app theme): its dialogs, menus and full-screen window use it. Saved as files_theme. */
object FilesLook {
    var theme by mutableStateOf("material")
    // Files-only colours and language: stored as files_*, applied to the process-wide Look / Opt only while Files is on screen (FilesActivity restores Pulse's own on stop)
    var dynamic by mutableStateOf(true)
    var accentIdx by mutableStateOf(-1)
    var lang by mutableStateOf("auto")
    private var loaded = false
    private fun sp(c: android.content.Context) = com.umutk.pulse.ownPrefs(c, "files_look") { it.startsWith("files_") }
    fun applyGlobal() { com.umutk.pulse.Look.dynamic = dynamic; com.umutk.pulse.Look.accentIdx = accentIdx; com.umutk.pulse.Opt.lang = lang }
    fun setDynamic(c: android.content.Context, v: Boolean) { dynamic = v; sp(c).edit().putBoolean("files_dyn", v).apply(); applyGlobal() }
    // picking a colour turns Material You off, so the chosen accent is the one shown
    fun setAccent(c: android.content.Context, i: Int) { accentIdx = i; dynamic = false; sp(c).edit().putInt("files_accent", i).putBoolean("files_dyn", false).apply(); applyGlobal() }
    fun setLang(c: android.content.Context, v: String) { lang = v; sp(c).edit().putString("files_lang", v).apply(); applyGlobal() }
    fun load(c: android.content.Context) {
        if (loaded) return
        loaded = true
        val q = sp(c)
        // no Files choice saved yet: Pulse's own colours / language are the fallback (read from Pulse's settings file, not "p")
        val pulse = com.umutk.pulse.ownPrefs(c, "pulse_settings")
        dynamic = q.getBoolean("files_dyn", pulse.getBoolean("dynamic", true)); accentIdx = q.getInt("files_accent", pulse.getInt("accent2", -1)); lang = q.getString("files_lang", pulse.getString("lang", "auto")) ?: "auto"
        // once: with no colour picked, Material goes back to the phone's palette (an old "off" from Pulse's settings had left it black and white)
        if (!q.getBoolean("files_dyn_v2", false)) { if (accentIdx == -1) dynamic = true; q.edit().putBoolean("files_dyn_v2", true).putBoolean("files_dyn", dynamic).apply() }
        // Files has a look of its own: Material when nothing was picked, never the Pulse / launcher look by itself. A saved "app" came from turning the
        // AMOLED switch off (it wrote "app", so a Windows 11 launcher look put its Fluent icons into Files): taken back to Material once.
        if (!q.getBoolean("files_theme_own", false)) {
            if (q.getString("files_theme", null) == "app") q.edit().putString("files_theme", "material").apply()
            q.edit().putBoolean("files_theme_own", true).apply()
        }
        theme = (q.getString("files_theme", "material") ?: "material")
            .takeIf { it == "app" || it == "amoled" || com.umutk.pulse.Themes.any { t -> t.id == it } } ?.takeIf { it != "oneui" && it != "coloros" } ?: "material"
        colourIcons = q.getBoolean("files_colour_icons", true)
    }
    /** Windows 11: the coloured Fluent pictures (off: the thin line glyphs). Windows 10 has the line glyphs only. */
    var colourIcons by mutableStateOf(true)
    fun setColourIcons(c: android.content.Context, v: Boolean) { colourIcons = v; sp(c).edit().putBoolean("files_colour_icons", v).apply() }
    fun set(c: android.content.Context, v: String) { theme = v; sp(c).edit().putString("files_theme", v).apply() }
}

/** The window look the file manager provides to its content, or null to leave the app's look. */
@Composable
internal fun filesLook(): com.umutk.pulse.PTheme? {
    FilesLook.load(LocalContext.current)
    val id = FilesLook.theme
    if (id == "app") return null
    return when (id) {
        "amoled" -> com.umutk.pulse.PTheme("amoled", "AMOLED", true, androidx.compose.ui.graphics.Color(0xFF000000), androidx.compose.ui.graphics.Color(0xFF000000), androidx.compose.ui.graphics.Color(0xFFFFFFFF),
            androidx.compose.ui.graphics.Color(0xFFB0B0B0), androidx.compose.ui.graphics.Color(0xFFFFFFFF), androidx.compose.ui.graphics.Color(0xFF222222), 16.dp, material = true)
        in com.umutk.pulse.winButtonLooks -> com.umutk.pulse.effective(com.umutk.pulse.Themes.first { it.id == id })
        // Material: the phone's own palette (Material You), or the picked accent over neutral surfaces
        else -> com.umutk.pulse.effective(com.umutk.pulse.Themes.first { it.id == "material" })
    }
}

/** File manager options, kept in the shared "p" preferences (ex_* keys; the sort order is the explorer's own ex_sort_all). */
object FilesPrefs {
    var start by mutableStateOf("")          // default start folder, "" = internal storage
    var hidden by mutableStateOf(false)      // show hidden files
    var grid by mutableStateOf(false)        // list or grid
    /** With files picked, every action (compress, rename, archive ...) is an icon in the bar; off, they are in the ⋮ menu as words. */
    var selIcons by mutableStateOf(true)
    var columns by mutableStateOf(true)      // a wide screen shows columns (a folder per column and the picked file's details at the right)
    /** Columns on every screen (an upright phone too), not only on a tablet. */
    var columnsAll by mutableStateOf(false)
    var icon by mutableStateOf(2)            // 0 tiny, 1 small, 2 medium, 3 large, 4 huge
    var confirm by mutableStateOf(true)      // ask before delete
    var ext by mutableStateOf(true)          // show file extensions
    var stdFolders by mutableStateOf(true)   // drawer: standard folders
    var bookmarks by mutableStateOf(true)    // drawer: bookmarks
    var barMarks by mutableStateOf(false)    // the bookmarked folders as chips above the list (off by default)
    /** The ⋮ menu of a file: its actions in order, each "key" (an icon), "key:w" (a word in the list under the icons); an action not in the list is hidden. */
    var menuActs by mutableStateOf(MENU_DEFAULT)
    // three rows of six icons, the rest as words under them
    const val MENU_DEFAULT = "cut,copy,rename,delete,archive,info,share,openWith,convert,code,hide,moveLocked,private,lock,shortcut,bookmark,secure,newTab"
    /** Every action the menu can hold: the defaults above and ten more that are off at first (Settings > File menu). */
    val MENU_ALL = listOf("cut", "copy", "rename", "delete", "archive", "info", "shortcut", "bookmark", "share", "openWith", "convert", "saveAs", "secure", "code",
        "copyPath", "copyName", "duplicate", "hide", "lock", "moveLocked", "checksum", "touch", "intoFolder", "useAs", "calcSize", "openParent", "private",
        "newTab", "verify", "chmod", "never")
    val MENU_DEFAULT_V3 = setOf("cut", "copy", "rename", "delete", "archive", "info", "code", "share", "openWith", "saveAs", "hide", "lock", "moveLocked", "shortcut", "bookmark", "secure")
    fun menuName(k: String): String = when (k) {
        "cut" -> tr("Cut", "Kes"); "copy" -> tr("Copy", "Kopyala"); "rename" -> tr("Rename", "Yeniden adlandır"); "delete" -> tr("Delete", "Sil")
        "archive" -> tr("Archive", "Arşiv"); "info" -> tr("Properties", "Özellikler"); "shortcut" -> tr("Create shortcut", "Kısayol oluştur"); "bookmark" -> tr("Bookmark", "Yer imi")
        "share" -> tr("Share", "Paylaş"); "openWith" -> tr("Open with", "Birlikte aç"); "convert" -> tr("Convert", "Dönüştür"); "saveAs" -> tr("Save as", "Farklı kaydet"); "secure" -> tr("Move to Secure Folder", "Güvenli Klasör'e taşı")
        "code" -> tr("Code editor", "Kod düzenleyici"); "copyPath" -> tr("Copy path", "Yolu kopyala"); "copyName" -> tr("Copy name", "Adı kopyala"); "duplicate" -> tr("Duplicate", "Çoğalt")
        "hide" -> tr("Hide", "Gizle"); "lock" -> tr("Lock folder", "Klasörü kilitle"); "moveLocked" -> tr("Move to locked folder", "Kilitli klasöre taşı"); "checksum" -> tr("SHA-256", "SHA-256"); "touch" -> tr("Date to now", "Tarihi şimdi yap"); "intoFolder" -> tr("Into a new folder", "Yeni klasöre koy")
        "useAs" -> tr("Use as", "Farklı kullan"); "calcSize" -> tr("Size", "Boyut"); "openParent" -> tr("Open its folder", "Klasörünü aç"); "private" -> tr("Private folder", "Özel klasör")
        "newTab" -> tr("Open in a new tab", "Yeni sekmede aç"); "verify" -> tr("Compare and checksums", "Karşılaştır ve doğrula"); "chmod" -> tr("Permissions", "İzinler"); "never" -> tr("Never clean", "Asla temizleme"); else -> k
    }
    /** The picture of each action (ExIcon keys). */
    fun menuIcon(k: String): String = when (k) {
        "cut" -> "move"; "rename" -> "rename"; "archive" -> "zip"; "shortcut" -> "link"; "saveAs" -> "save"; "secure" -> "lock"; "copyPath" -> "link"; "copyName" -> "ext"
        "duplicate" -> "dupes"; "hide" -> "eyeOff"; "lock" -> "lock"; "moveLocked" -> "lock"; "checksum" -> "check"; "touch" -> "sortDate"; "intoFolder" -> "newFolder"; "useAs" -> "useAs"; "calcSize" -> "sizes"; "openParent" -> "openFolder"; "private" -> "shield"; "newTab" -> "add"; "verify" -> "compare"; "chmod" -> "key"; "never" -> "shield"; else -> k
    }
    var sort by mutableStateOf(0)            // 0..5: name/size/date x asc/desc
    var previews by mutableStateOf(true)     // PDF / Office / video / audio / APK previews and type badges
    var thumbs by mutableStateOf(true)       // image thumbnails in the list
    var binary by mutableStateOf(false)      // sizes in KiB/MiB (1024) instead of KB/MB (1000)
    var openRecent by mutableStateOf(false)  // opening page: false = start folder, true = recent files
    var dateFmt by mutableStateOf(0)         // 0 short, 1 long, 2 ISO, 3 always the day and the time
    // what a folder row and a file row show under the name, each on its own
    var folderSize by mutableStateOf(true)
    var folderDate by mutableStateOf(true)
    var fileSize by mutableStateOf(true)
    var fileDate by mutableStateOf(true)
    var infoCount by mutableStateOf(true)    // the number of items inside a folder row
    var foldersFirst by mutableStateOf(true)
    /** Move to Secure Folder in the ⋮ menu: off until asked for (it needs root or Shizuku). */
    var secure by mutableStateOf(false)
    var openAsk by mutableStateOf(false)     // files open through the system chooser instead of Pulse's viewers
    var storageInfo by mutableStateOf(true)  // drawer: storage bar and free space
    var cards by mutableStateOf(true)        // standalone app: each row is its own card
    var rowSep by mutableStateOf(false)      // a thin line between list rows
    var folderCards by mutableStateOf(false) // a card behind each folder (Material looks start without it)
    var alt by mutableStateOf(false)         // alternate row colours
    var startBrowse by mutableStateOf(true) // the standalone app opens on the Browse page (in the folder last open), not the Home page
    /** The search looks through the folders under this one too (off: only this folder; a long press on the search does it once). */
    var searchDeep by mutableStateOf(false)
    /** The folder that was open last, kept across starts: Files opens there. */
    var lastDir by mutableStateOf("")
    /** How see-through the glass window is, 10..95 %; -1 = the look's own amount (the default, unchanged). */
    var glassAmt by mutableStateOf(-1)
    /** Deleted files go to the bin first (off by default: deleted for good). Files keeps its own switch: the standalone app never loads Pulse's settings, so it always deleted for good. */
    var recycle by mutableStateOf(false)
    var glass by mutableStateOf(true)        // the standalone app is see-through (blurred behind) in the glass looks (Windows 11); off: opaque
    var analysis by mutableStateOf(false)    // the folder sizes / file types / cleanup icons in the header (the menu and the home page reach them anyway)
    var radius by mutableStateOf(1)          // card corner radius: small / medium / large
    // the Library folders of internal storage (drawer), by relative path; the ones in libHidden are not shown
    val libFolders = listOf("DCIM", "Download", "Movies", "Music", "Pictures", "Documents", "DCIM/Screenshots")
    var libHidden by mutableStateOf(emptySet<String>())
    /** Files and folders hidden in Pulse's file manager only (their names are not changed; other apps still see them); shown again with "Hidden files". */
    var appHidden by mutableStateOf(emptySet<String>())
    /** Hide / show renames with a dot in front instead (hidden for every app on the phone). Off: Pulse-only hiding. */
    var hideSystem by mutableStateOf(false)
    /** With [hideSystem]: hide for every app without a dot (a folder gets a ".nomedia", a file goes into a ".nomedia" folder beside it; names unchanged). */
    var hideNoDot by mutableStateOf(false)
    private var loaded = false
    private fun sp(c: android.content.Context) = com.umutk.pulse.filesPrefs(c)
    fun load(c: android.content.Context) {
        if (loaded) return
        loaded = true
        val p = sp(c)
        recycle = com.umutk.pulse.ownPrefs(c, "pulse_settings").getBoolean("files_recycle2", false)
        start = p.getString("ex_start", "") ?: ""; hidden = p.getBoolean("ex_hidden", false); grid = p.getBoolean("ex_grid", false); columnsAll = p.getBoolean("ex_columns_all", false); if (!p.getBoolean("ex_columns_v2", false)) p.edit().putBoolean("ex_columns", true).putBoolean("ex_columns_v2", true).apply(); columns = p.getBoolean("ex_columns", true); selIcons = p.getBoolean("ex_selicons", true)
        icon = p.getInt("ex_icon", 1); confirm = p.getBoolean("ex_confirm", true); ext = p.getBoolean("ex_ext", true); sort = p.getInt("ex_sort_all", 0)
        stdFolders = p.getBoolean("ex_std", true); bookmarks = p.getBoolean("ex_bm", true); barMarks = p.getBoolean("ex_barmarks", false); menuActs = (p.getString("ex_menuacts", MENU_DEFAULT) ?: MENU_DEFAULT).let { m ->
            // once: the code editor becomes an icon in the second row, and lock / move-to-locked join the icons
            if (p.getBoolean("ex_menu_v3", false)) m else {
                val l = m.split(',').filter { it.isNotBlank() && it.substringBefore(':') != "code" }.toMutableList()
                l.add((l.indexOfFirst { it.startsWith("info") }.takeIf { it >= 0 } ?: (l.size.coerceAtMost(5) - 1).coerceAtLeast(0)) + 1, "code")
                if (l.none { it.startsWith("lock") }) l.add("lock"); if (l.none { it.startsWith("moveLocked") }) l.add("moveLocked")
                if (l.none { it.startsWith("hide") }) l.add("hide")
                l.joinToString(",").also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v3", true).apply() }
            }
        }.let { m ->
            // once: the menu becomes two rows of six icons; the private (locked) folder fills the last place, the rest of the old icons become words
            if (p.getBoolean("ex_menu_v4", false)) m else {
                val old = m.split(',').filter { it.isNotBlank() }
                val out = if (old.map { it.substringBefore(':') }.toSet() == FilesPrefs.MENU_DEFAULT_V3) MENU_DEFAULT
                    else (old + if (old.none { it.substringBefore(':') == "private" }) listOf("private") else emptyList()).joinToString(",")
                out.also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v4", true).apply() }
            }
        }.let { m ->
            // once: "Save as" leaves the menu (the user adds it back in Settings > File menu)
            if (p.getBoolean("ex_menu_v5", false)) m else m.split(',').filter { it.isNotBlank() && it.substringBefore(':') != "saveAs" }.joinToString(",")
                .also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v5", true).apply() }
        }.let { m ->
            // once: Convert joins the second row, after "Open with"
            if (p.getBoolean("ex_menu_v6", false)) m else {
                val l = m.split(',').filter { it.isNotBlank() }.toMutableList()
                if (l.none { it.substringBefore(':') == "convert" }) l.add((l.indexOfFirst { it.substringBefore(':') == "openWith" } + 1).takeIf { it > 0 } ?: l.size.coerceAtMost(8), "convert")
                l.joinToString(",").also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v6", true).apply() }
            }
        }.let { m ->
            // once: no words by default, every action is an icon (holding one shows its name); the words stay a choice in Settings > File menu
            if (p.getBoolean("ex_menu_v6", false)) m else m.split(',').filter { it.isNotBlank() }.joinToString(",") { it.removeSuffix(":w") }
                .also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v6", true).apply() }
        }.let { m ->
            // once: the storage tools join the menu as words (each can be hidden in Settings > File menu)
            val tools = listOf("newTab", "verify", "chmod", "never")
            if (p.getBoolean("ex_menu_v7", false)) m else (m.split(',').filter { it.isNotBlank() && it.substringBefore(':') !in tools } + tools.map { "$it:w" }).joinToString(",")
                .also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v7", true).apply() }
        }.let { m ->
            // once: Compare and checksums is an icon of the second row, Permissions and Never clean are off (Settings > File menu turns them on)
            if (p.getBoolean("ex_menu_v8", false)) m else m.split(',').filter { it.isNotBlank() && it.substringBefore(':') !in setOf("verify", "chmod", "never") }.toMutableList()
                .also { l -> l.add((l.indexOfFirst { it.substringBefore(':') == "private" } + 1).takeIf { it > 0 } ?: l.indexOfFirst { it.endsWith(":w") }.takeIf { it >= 0 } ?: l.size, "verify") }.joinToString(",")
                .also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v8", true).apply() }
        }.let { m ->
            // once: Convert takes the place of Compare and checksums, which opens by holding the shield from here on (it stays an icon where there is no shield)
            if (p.getBoolean("ex_menu_v9", false)) m else {
                val l = m.split(',').filter { it.isNotBlank() }.toMutableList(); fun at(k: String) = l.indexOfFirst { it.substringBefore(':') == k }
                if (at("convert") < 0) { val i = at("verify"); if (i >= 0) l.add(i, "convert") else l.add((at("openWith") + 1).takeIf { it > 0 } ?: l.size.coerceAtMost(8), "convert") }
                if (at("private").let { it >= 0 && !l[it].endsWith(":w") } && at("verify") >= 0) l.removeAt(at("verify"))
                l.joinToString(",").also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v9", true).apply() }
            }
        }.let { m ->
            // once: "Open in a new tab" leaves its own line and is an icon of the third row
            if (p.getBoolean("ex_menu_v10", false)) m else m.split(',').filter { it.isNotBlank() }.joinToString(",") { if (it == "newTab:w") "newTab" else it }
                .also { p.edit().putString("ex_menuacts", it).putBoolean("ex_menu_v10", true).apply() }
        }
        thumbs = p.getBoolean("ex_thumbs", true); previews = p.getBoolean("ex_prev", true); binary = p.getBoolean("ex_bin", false); dateFmt = p.getInt("ex_datefmt", 0); folderSize = p.getBoolean("ex_fold_size", true); folderDate = p.getBoolean("ex_fold_date", true); fileSize = p.getBoolean("ex_file_size", true); fileDate = p.getBoolean("ex_file_date", true); infoCount = p.getBoolean("ex_info_count", true)
        foldersFirst = p.getBoolean("ex_ff", true); openAsk = p.getBoolean("ex_ask", false); secure = p.getBoolean("ex_secure", false); openRecent = p.getBoolean("ex_openrecent", false); storageInfo = p.getBoolean("ex_sinfo", true)
        cards = p.getBoolean("ex_cards", true); folderCards = p.getBoolean("ex_fcards", false); rowSep = p.getBoolean("ex_rowsep", false); alt = p.getBoolean("ex_alt", false); radius = p.getInt("ex_rad", 1)
        analysis = p.getBoolean("ex_analysis", false); startBrowse = p.getBoolean("ex_startbrowse", true); searchDeep = p.getBoolean("ex_search_deep", false); lastDir = p.getString("ex_last_dir", "") ?: ""; glass = p.getBoolean("ex_glass", true); glassAmt = p.getInt("ex_glass_amt", -1)
        libHidden = p.getStringSet("ex_lib_off", emptySet())?.toSet() ?: emptySet()
        appHidden = p.getStringSet("ex_app_hidden", emptySet())?.toSet() ?: emptySet(); hideSystem = p.getBoolean("ex_hide_system", false); hideNoDot = p.getBoolean("ex_hide_nodot", false)
    }
    fun save(c: android.content.Context) {
        sp(c).edit().putStringSet("ex_lib_off", libHidden).putBoolean("ex_glass", glass).putInt("ex_glass_amt", glassAmt).putStringSet("ex_app_hidden", appHidden).putBoolean("ex_hide_system", hideSystem).putBoolean("ex_hide_nodot", hideNoDot).apply()
        sp(c).edit().putString("ex_start", start).putBoolean("ex_hidden", hidden).putBoolean("ex_search_deep", searchDeep).putBoolean("ex_grid", grid).putBoolean("ex_columns", columns).putBoolean("ex_columns_all", columnsAll).putBoolean("ex_selicons", selIcons).putInt("ex_icon", icon)
            .putBoolean("ex_confirm", confirm).putBoolean("ex_ext", ext).putInt("ex_sort_all", sort).putBoolean("ex_std", stdFolders).putBoolean("ex_bm", bookmarks).putBoolean("ex_barmarks", barMarks).putString("ex_menuacts", menuActs)
            .putBoolean("ex_thumbs", thumbs).putBoolean("ex_prev", previews).putBoolean("ex_bin", binary).putInt("ex_datefmt", dateFmt).putBoolean("ex_fold_size", folderSize).putBoolean("ex_fold_date", folderDate).putBoolean("ex_file_size", fileSize).putBoolean("ex_file_date", fileDate).putBoolean("ex_info_count", infoCount).putBoolean("ex_ff", foldersFirst).putBoolean("ex_rowsep", rowSep).putBoolean("ex_ask", openAsk).putBoolean("ex_secure", secure).putBoolean("ex_openrecent", openRecent).putBoolean("ex_sinfo", storageInfo).putBoolean("ex_cards", cards).putBoolean("ex_fcards", folderCards).putBoolean("ex_alt", alt).putInt("ex_rad", radius).putBoolean("ex_analysis", analysis).putBoolean("ex_startbrowse", startBrowse).apply()
    }
}

/** The folders of the Files tab whose item count is set for that folder alone (path -> 0 off, 1 on); the rest follow the settings. */
internal fun exReadCountMap(c: android.content.Context): Map<String, Int> = com.umutk.pulse.filesPrefs(c).getString("ex_count_dirs", "").orEmpty().lines().mapNotNull { line ->
    val i = line.lastIndexOf('|'); if (i < 0) null else line.substring(i + 1).toIntOrNull()?.let { line.substring(0, i) to it }
}.toMap()

internal fun exWriteCountMap(c: android.content.Context, m: Map<String, Int>) =
    com.umutk.pulse.filesPrefs(c).edit().putString("ex_count_dirs", m.map { "${it.key}|${it.value}" }.joinToString("\n")).apply()

/** The line under a name in the rows: the item count of a folder, then its size and its date when those are switched on. */
/** [all]: the detailed list, which always shows the size and the date, whatever the switches say. */
internal fun exInfoParts(dir: Boolean, items: Int, size: Long?, ms: Long, count: Boolean = FilesPrefs.infoCount, all: Boolean = false): String {
    val p = mutableListOf<String>()
    val showSize = all || (if (dir) FilesPrefs.folderSize else FilesPrefs.fileSize)
    val showDate = all || (if (dir) FilesPrefs.folderDate else FilesPrefs.fileDate)
    if (dir && count) p += "$items ${tr("items", "öğe")}"
    if (showSize) size?.let { p += exSize(it) }
    if (showDate) p += exDate(ms, FilesPrefs.dateFmt)
    return p.joinToString("  ·  ")
}

/** Settings > Files: a list of sections, each opening as its own page (look, colours, language, files), every header and row with an icon of the look's pack. */
@Composable
fun FilesSettings() {
    val ctx = LocalContext.current
    FilesLook.load(ctx); FilesPrefs.load(ctx)
    val fp = FilesPrefs
    val openTool = com.umutk.pulse.LocalOpenTool.current
    // the chips above only change the values: store them, or the choice is lost on the next start
    androidx.compose.runtime.LaunchedEffect(fp.grid, fp.sort, fp.icon, fp.start, fp.cards, fp.folderCards, fp.rowSep) { fp.save(ctx) }
    // the search line on top: with words in it only the settings whose names hold them are shown, sections opened out
    var find by remember { mutableStateOf("") }
    val q = find.trim().lowercase()
    fun hit(vararg names: String?) = q.isEmpty() || names.any { it != null && it.lowercase().contains(q) }
    // page by page: the list of sections, and one section's settings on a page of its own (back returns to the list)
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    if (page != null) androidx.activity.compose.BackHandler { page = null }
    if (page == null) com.umutk.pulse.PField(find, { find = it }, tr("Search settings", "Ayarlarda ara"), Modifier.fillMaxWidth())
    if (page == null) com.umutk.pulse.AppIconRow(T.text)
    @Composable
    fun Ic(k: String) = FilesIc(k, T.text, 22.dp)
    @Composable
    fun Sec(title: String, k: String, @Suppress("UNUSED_PARAMETER") open: Boolean = false, c: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
        when {
            q.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = c)
            page == null -> Row(Modifier.fillMaxWidth().clickable { page = title }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.runtime.key(T.id) { FilesIc(k, Look.accent, 24.dp) }
                Text(title, Modifier.weight(1f).padding(start = 14.dp), color = T.text, fontSize = 16.sp)
                FilesIc("chevronRight", T.sub, 18.dp)
            }
            page == title -> Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clickable { page = null }, contentAlignment = Alignment.Center) { FilesIc("back", T.text, 22.dp) }
                    Text(title, Modifier.weight(1f).padding(start = 8.dp), color = T.text, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                }
                Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = c)
            }
        }
    }
    @Composable
    fun SwRow(title: String, k: String, on: Boolean, desc: String? = null, f: (Boolean) -> Unit) { if (hit(title, desc)) Row(verticalAlignment = Alignment.CenterVertically) {
        Ic(k)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = T.text, fontSize = 15.sp)
            if (desc != null) Text(desc, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        com.umutk.pulse.PSwitch(on, { f(it); fp.save(ctx) })
    } }
    @Composable
    fun Chips(title: String, k: String, opts: List<String>, sel: Int, f: (Int) -> Unit) {
        if (hit(title, *opts.toTypedArray())) FilesPickRow(k, title, opts, sel, null) { f(it); fp.save(ctx) }
    }
    fun sp(c: android.content.Context) = com.umutk.pulse.filesPrefs(c)
    val top = android.os.Environment.getExternalStorageDirectory().path
    val folders = listOf("" to tr("Storage", "Depolama")) + listOf("DCIM", "Download", "Documents", "Pictures", "Music", "Movies").filter { java.io.File(top, it).isDirectory }.map { "$top/$it" to it }
    // a detailed example: what a root folder, a folder, a folder shown by name only and files show under their names with these choices
    // the preview is a closed section of its own (it took the whole top of the page before)
    if (q.isEmpty() && (page == null || page == tr("Preview", "Önizleme"))) com.umutk.pulse.PCard { Sec(tr("Preview", "Önizleme"), "view") {
        val now = System.currentTimeMillis()
        // one example row: an icon, the name, what the row shows under it, and the kind of place it stands for
        @Composable fun Example(icon: String, name: String, sub: String, caption: String) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(caption, color = Look.accent, fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(icon); Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (sub.isNotEmpty()) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Example("folder", "Internal storage", exInfoParts(true, 19, 19_300_000_000L, now - 3_600_000L), tr("Root folder", "Kök klasör"))
        Example("folder", "Photos", exInfoParts(true, 115, 124_000_000L, now - 86_400_000L * 2), tr("A folder", "Bir klasör"))
        Example("folder", "Download", "", tr("A folder with names only (set per folder)", "Yalnızca isim (klasöre özel)"))
        Example("office", if (fp.ext) "Notes.txt" else "Notes", exInfoParts(false, 0, 2_300_000L, now - 86_400_000L * 2), tr("A file changed earlier", "Daha önce değişmiş dosya"))
        Example("office", if (fp.ext) "Photo.jpg" else "Photo", exInfoParts(false, 0, 1_100_000L, now - 3_600_000L), tr("A file changed today", "Bugün değişmiş dosya"))
    } }
    com.umutk.pulse.PCard {
        Sec(tr("Look", "Görünüm"), "palette") {
        val looks = listOf("app" to tr("App theme", "Uygulama teması"), "material" to "Material You", "amoled" to "AMOLED black", "win11" to "Windows 11",
            "win10" to "Windows 10", "win7" to "Windows 7", "xp" to "Windows XP", "win95" to "Windows 95")
        if (hit(tr("Bottom bar", "Alt çubuk"))) com.umutk.pulse.files.home.FilesNavSettingsRow()
        if (hit(tr("Look", "Görünüm"), *looks.map { it.second }.toTypedArray())) FilesPickRow("palette", tr("Look", "Görünüm"), looks.map { it.second }, looks.indexOfFirst { it.first == FilesLook.theme }.coerceAtLeast(0),
            { n -> val id = looks[n].first; Box(Modifier.width(64.dp)) { com.umutk.pulse.ThemePreview(if (id == "app") Look.theme else com.umutk.pulse.Themes.first { it.id == id }) } }) { FilesLook.set(ctx, looks[it].first) }
        }
        if (FilesLook.theme == "win11") Sec(tr("Icons", "Simgeler"), "palette") { SwRow(tr("Colour icons", "Renkli simgeler"), "palette", FilesLook.colourIcons) { FilesLook.setColourIcons(ctx, it) } }
        // Windows 11: the Pulse Launcher's glass (its desktop picture, blurred) behind Files only
        if (FilesLook.theme == "win11") Sec(tr("Launcher glass", "Başlatıcı camı"), "image") {
            var lg by remember { mutableStateOf(com.umutk.pulse.filesPrefs(ctx).getBoolean("launcher_glass", false)) }
            SwRow(tr("Launcher glass (Windows 11)", "Başlatıcı camı (Windows 11)"), "image", lg) { v ->
                lg = v; com.umutk.pulse.filesPrefs(ctx).edit().putBoolean("launcher_glass", v).apply()
                com.umutk.pulse.features.Backdrop.forceLauncher = v
                Thread { com.umutk.pulse.features.Backdrop.load(ctx.applicationContext) }.start()
            }
        }
        // tab and folder animations; off: everything appears at once
        if (hit(tr("Animations", "Animasyonlar"))) Sec(tr("Animations", "Animasyonlar"), "sparkle") {
            var an by remember { mutableStateOf(FilesAnim.on(ctx)) }
            SwRow(tr("Animations", "Animasyonlar"), "sparkle", an) { v -> an = v; FilesAnim.set(ctx, v) }
        }
        Sec(tr("Colours", "Renkler"), "light") {
            val canDyn = android.os.Build.VERSION.SDK_INT >= 31
            if (canDyn && hit("Material You")) Row(verticalAlignment = Alignment.CenterVertically) {
                Ic("palette"); Text("Material You", Modifier.weight(1f).padding(start = 12.dp), color = T.text, fontSize = 15.sp)
                com.umutk.pulse.PSwitch(FilesLook.dynamic, { FilesLook.setDynamic(ctx, it) })
            }
            if (hit(tr("Accent", "Vurgu"))) run {
                var dots by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().clickable { dots = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Ic("palette"); Text(tr("Accent", "Vurgu"), Modifier.weight(1f).padding(start = 12.dp), color = T.text, fontSize = 15.sp)
                    Box(Modifier.size(22.dp).background(Look.accent, androidx.compose.foundation.shape.CircleShape))
                }
                if (dots) WinAlert(onDismissRequest = { dots = false }, title = { Text(tr("Accent", "Vurgu")) },
                    text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { com.umutk.pulse.accentsFor(T.material).chunked(5).forEachIndexed { r, row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEachIndexed { k, c ->
                        val i = r * 5 + k
                        Box(Modifier.size(38.dp).background(c, androidx.compose.foundation.shape.CircleShape)
                            .border(if (Look.accentIdx == i) 3.dp else 1.dp, if (Look.accentIdx == i) T.text else T.line, androidx.compose.foundation.shape.CircleShape)
                            .clickable { FilesLook.setAccent(ctx, i); dots = false })
                    } } } } },
                    confirmButton = { TextButton({ dots = false }) { Text(tr("Close", "Kapat")) } })
            }
            if (hit("AMOLED")) Row(verticalAlignment = Alignment.CenterVertically) {
                Ic("light"); Text("AMOLED", Modifier.weight(1f).padding(start = 12.dp), color = T.text, fontSize = 15.sp)
                com.umutk.pulse.PSwitch(FilesLook.theme == "amoled", { FilesLook.set(ctx, if (it) "amoled" else "material") })
            }
        }
        Sec(tr("Language", "Dil"), "globe") {
            if (hit(tr("Language", "Dil"), "English", "Türkçe")) FilesPickRow("globe", tr("Language", "Dil"), listOf("English", "Türkçe"), if (com.umutk.pulse.Opt.lang == "tr") 1 else 0, null) { FilesLook.setLang(ctx, if (it == 1) "tr" else "en") }
        }
        Sec(tr("Files", "Dosyalar"), "folder") {
            // locked folders: hidden from the lists (five quick taps on the path open them), and a simple password instead of the phone's lock
            FilesLock.load(ctx)
            SwRow(tr("Hide locked folders", "Kilitli klasörleri gizle"), "lock", FilesLock.hideLocked, tr("5 taps on the path", "Yola 5 dokunuş")) { FilesLock.setHidden(ctx, it) }
            var pinEdit by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
            if (hit(tr("Locked folder password", "Kilitli klasör şifresi"))) Row(Modifier.fillMaxWidth().clickable { pinEdit = "" }, verticalAlignment = Alignment.CenterVertically) {
                Ic("lock")
                Text(tr("Locked folder password", "Kilitli klasör şifresi"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                Text(if (FilesLock.hasPin) "••••" else tr("Phone lock", "Telefon kilidi"), color = T.sub, fontSize = 13.sp)
            }
            pinEdit?.let { v ->
                com.umutk.pulse.WinAlert(onDismissRequest = { pinEdit = null }, title = { Text(tr("Locked folder password", "Kilitli klasör şifresi")) }, iconKey = "lock", text = {
                    com.umutk.pulse.PField(v, { pinEdit = it.filter { c -> !c.isWhitespace() }.take(32) }, tr("Password", "Şifre"), icon = "lock")
                }, confirmButton = { com.umutk.pulse.PButton(tr("Save", "Kaydet")) { FilesLock.setPin(ctx, v); pinEdit = null } },
                    dismissButton = { if (FilesLock.hasPin) com.umutk.pulse.PButton(tr("Phone lock", "Telefon kilidi")) { FilesLock.setPin(ctx, ""); pinEdit = null } else com.umutk.pulse.PButton(tr("Cancel", "İptal")) { pinEdit = null } })
            }
            Chips(tr("Start folder", "Başlangıç klasörü"), "folder", folders.map { it.second }, folders.indexOfFirst { it.first == fp.start }.coerceAtLeast(0)) { fp.start = folders[it].first }
            Chips(tr("Sort by", "Sıralama"), "sort", listOf(tr("Name", "Ad"), tr("Size", "Boyut"), tr("Date", "Tarih")), fp.sort / 2) { fp.sort = it * 2 + fp.sort % 2 }
            Chips(tr("Order", "Düzen"), "sort", listOf(tr("Ascending", "Artan"), tr("Descending", "Azalan")), fp.sort % 2) { fp.sort = fp.sort / 2 * 2 + it }
            // the three views as small pictures: the picked one has the accent edge
            val detail0 = com.umutk.pulse.filesPrefs(ctx).getInt("ex_detail", 0) == 1
            var viewPick by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(if (fp.grid) 1 else if (detail0) 2 else 0) }
            if (hit(tr("View", "Görünüm"), tr("List", "Liste"), tr("Grid", "Izgara"), tr("Detailed list", "Detaylı liste"))) ViewStylePicker(viewPick) { m ->
                viewPick = m; fp.grid = m == 1
                com.umutk.pulse.filesPrefs(ctx).edit().putInt("ex_detail", if (m == 2) 1 else 0).apply()
            }
            Chips(tr("Icon size", "Simge boyutu"), "image", listOf(tr("Tiny", "En küçük"), tr("Small", "Küçük"), tr("Medium", "Orta"), tr("Large", "Büyük"), tr("Huge", "En büyük")), fp.icon / 2) { fp.icon = it * 2 + 1 }
            // files taken out of an archive for a copy or cut wait in the app's data until they are pasted; this is how long
            val ttl = listOf(15 to "15 min", 60 to "1 h", 360 to "6 h", 1440 to "1 day", 0 to tr("Never", "Hiç"))
            Chips(tr("Delete temporary copies after", "Geçici kopyalar şu süre sonra silinsin"), "delete", ttl.map { it.second }, ttl.indexOfFirst { it.first == TempCopies.minutes(ctx) }.coerceAtLeast(1)) { TempCopies.setMinutes(ctx, ttl[it].first) }
            SwRow(tr("Show hidden files", "Gizli dosyaları göster"), "search", fp.hidden) { fp.hidden = it }
            // Hide in the ⋮ menu: only in Pulse (names unchanged), or for every app (a dot in front of the name)
            Chips(tr("Hide", "Gizle"), "eyeOff", listOf(tr("In Pulse", "Pulse'ta"), tr("Every app, dot", "Her uygulama, noktalı"), tr("Every app, no dot", "Her uygulama, noktasız")),
                if (!fp.hideSystem) 0 else if (fp.hideNoDot) 2 else 1) { fp.hideSystem = it > 0; fp.hideNoDot = it == 2 }
            run { var sysShare by remember { mutableStateOf(ShareMenuPref.system(ctx)) }
                SwRow(tr("Use the phone's own Share menu", "Telefonun kendi paylaş menüsünü kullan"), "share", sysShare) { sysShare = it; ShareMenuPref.set(ctx, it) } }
            run { var quick by remember { mutableStateOf(ShareMenuPref.people(ctx)) }
                SwRow(tr("Quick share to people", "Kişilere hızlı paylaşım"), "contacts", quick) { quick = it; ShareMenuPref.setPeople(ctx, it) } }
            SwRow(tr("Open on the Browse page", "Gözat sayfasında aç"), "folder", fp.startBrowse) { fp.startBrowse = it }
            SwRow(tr("Search subfolders", "Alt klasörlerde ara"), "search", fp.searchDeep) { fp.searchDeep = it; fp.save(ctx) }
            // root: Pulse's picker in place of the phone's own one (every app's "choose a file")
            run { var take by remember { mutableStateOf(PickerTakeover.on(ctx)) }
                val sc = androidx.compose.runtime.rememberCoroutineScope()
                var why by remember { mutableStateOf("") }
                // an update can add screens to take over (the photo picker): put on again, quietly, while it is on
                LaunchedEffect(Unit) { if (take) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.files.root.RootFs.ensureChecked(); PickerTakeover.set(ctx, true) } }
                // the phone's picker stays off while this is on: it is turned back on here, before Pulse is removed
                SwRow(tr("Replace the system file picker (root)", "Sistem dosya seçicisinin yerine geç (root)"), "folder", take,
                    why.ifEmpty { if (take) tr("Turn off before removing Pulse", "Pulse'u kaldırmadan önce kapat") else null }) { v ->
                    PickerTakeover.chosen(ctx)
                    sc.launch { val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.umutk.pulse.files.root.RootFs.ensureChecked(); PickerTakeover.set(ctx, v) }; why = r; if (r.isEmpty()) take = v }
                } }
            SwRow(tr("Size, type and cleanup icons in the header", "Başlıkta boyut, tür ve temizlik simgeleri"), "disk", fp.analysis) { fp.analysis = it }
            SwRow(tr("Show file extensions", "Dosya uzantılarını göster"), "notes", fp.ext) { fp.ext = it }
            SwRow(tr("Confirm before delete", "Silmeden önce sor"), "delete", fp.confirm) { fp.confirm = it }
            // the recycle bin switch: same Opt.recycle and "recycle" pref as before, written without Opt.save (that would write Pulse's other settings)
            SwRow(tr("Recycle bin", "Çöp kutusu"), "recycle", FilesPrefs.recycle, tr("Deleted files wait there; off deletes for good", "Silinen dosyalar orada bekler; kapalıyken kalıcı silinir")) {
                FilesPrefs.recycle = it; com.umutk.pulse.ownPrefs(ctx, "pulse_settings").edit().putBoolean("files_recycle2", it).apply()
            }
            if (FilesPrefs.recycle && hit(tr("Open Recycle bin", "Çöp kutusunu aç"))) Row(Modifier.fillMaxWidth().clickable { openTool("recycle") }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic("recycle")
                Text(tr("Open Recycle bin", "Çöp kutusunu aç"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                FilesIc("chevron", T.sub, 18.dp)
            }
            SwRow(tr("Thumbnails", "Küçük resimler"), "image", fp.thumbs) { fp.thumbs = it }
            SwRow(tr("Previews and type badges", "Önizleme ve tür rozetleri"), "image", fp.previews) { fp.previews = it }
            SwRow(tr("Folders first", "Önce klasörler"), "folder", fp.foldersFirst) { fp.foldersFirst = it }
            SwRow(tr("Folders: item count", "Klasörler: öğe sayısı"), "folder", fp.infoCount) { fp.infoCount = it }
            SwRow(tr("Folders: size", "Klasörler: boyut"), "sizes", fp.folderSize) { fp.folderSize = it }
            SwRow(tr("Folders: date", "Klasörler: tarih"), "history", fp.folderDate) { fp.folderDate = it }
            SwRow(tr("Files: size", "Dosyalar: boyut"), "sizes", fp.fileSize) { fp.fileSize = it }
            SwRow(tr("Files: date", "Dosyalar: tarih"), "history", fp.fileDate) { fp.fileDate = it }
            Chips(tr("Size units", "Boyut birimi"), "sizes", listOf("KB · MB", "KiB · MiB"), if (fp.binary) 1 else 0) { fp.binary = it == 1 }
            Chips(tr("Date format", "Tarih biçimi"), "history", listOf(tr("Smart", "Akıllı"), exDate(1_700_000_000_000L, 1), exDate(1_700_000_000_000L, 2), exDate(1_700_000_000_000L, 3)), fp.dateFmt) { fp.dateFmt = it }
            Chips(tr("Start page", "Açılış sayfası"), "folder", listOf(tr("Home", "Ana ekran"), tr("Recent", "Son")), if (fp.openRecent) 1 else 0) { fp.openRecent = it == 1 }
            SwRow(tr("Move to Secure Folder", "Güvenli Klasöre taşı"), "lock", fp.secure) { fp.secure = it }
            Chips(tr("Open files", "Dosyaları aç"), "openFolder", listOf(tr("Pulse viewers", "Pulse görüntüleyiciler"), tr("Ask", "Sor")), if (fp.openAsk) 1 else 0) { fp.openAsk = it == 1 }
        }
        Sec(tr("Cleaning and storage tools", "Temizlik ve depolama araçları"), "clean") { StorageCareSettings { hit(it) } }
        Sec(tr("Swipe on files", "Dosyada kaydırma"), "move") {
            // what a swipe to the left and to the right does to a file in the lists of a file type
            val ps = ctx.getSharedPreferences("pulse_types", 0)
            val acts = listOf("delete", "open", "pick", "none")
            var swL by remember { mutableStateOf(ps.getString("swL", "delete") ?: "delete") }
            var swR by remember { mutableStateOf(ps.getString("swR", "delete") ?: "delete") }
            if (hit(tr("Swipe left", "Sola kaydır"))) FilesPickRow("back", tr("Swipe left", "Sola kaydır"), acts.map { swipeLabel(it) }, acts.indexOf(swL).coerceAtLeast(0), null) { swL = acts[it]; ps.edit().putString("swL", swL).apply() }
            if (hit(tr("Swipe right", "Sağa kaydır"))) FilesPickRow("chevron", tr("Swipe right", "Sağa kaydır"), acts.map { swipeLabel(it) }, acts.indexOf(swR).coerceAtLeast(0), null) { swR = acts[it]; ps.edit().putString("swR", swR).apply() }
        }
        Sec(tr("Appearance of rows", "Satır görünümü"), "gridView") {
            SwRow(tr("Transparency", "Şeffaflık"), "light", fp.glass, tr("See-through Files window in Windows 11 (next time it opens)", "Windows 11'de şeffaf Dosyalar penceresi (bir sonraki açılışta)")) { fp.glass = it }
            if (fp.glass && hit(tr("See-through amount", "Saydamlık miktarı"), tr("Transparency", "Şeffaflık"))) {
                // a chosen amount between clear and solid (the look's own until one is picked)
                Text(tr("See-through amount: ", "Saydamlık miktarı: ") + (if (fp.glassAmt < 0) tr("look's own", "temanınki") else "${fp.glassAmt}%"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 44.dp, top = 2.dp))
                com.umutk.pulse.PSlider((if (fp.glassAmt < 0) 80 else fp.glassAmt).toFloat(), { fp.glassAmt = it.toInt().coerceIn(10, 95) }, 10f..95f, onDone = { fp.save(ctx) })
            }
            SwRow(tr("Separate rows (cards)", "Ayrı satırlar (kartlar)"), "gridView", fp.cards, tr("Each file in its own card", "Her dosya kendi kartında")) { fp.cards = it }
            SwRow(tr("Folder cards", "Klasör kartları"), "folder", fp.folderCards, tr("A card behind each folder", "Her klasörün arkasında kart")) { fp.folderCards = it }
            SwRow(tr("Row separators", "Satır çizgileri"), "folder", fp.rowSep, tr("A thin line between list rows", "Liste satırları arasında ince çizgi")) { fp.rowSep = it }
            if (fp.cards) {
                SwRow(tr("Alternate row colours", "Dönüşümlü satır renkleri"), "light", fp.alt, tr("Every second row slightly different", "Her ikinci satır biraz farklı")) { fp.alt = it }
                Chips(tr("Row corner radius", "Satır köşe yarıçapı"), "gridView", listOf(tr("Small", "Küçük"), tr("Medium", "Orta"), tr("Large", "Büyük")), fp.radius) { fp.radius = it }
            }
        }
        Sec(tr("File menu", "Dosya menüsü"), "more") { if (hit(tr("File menu", "Dosya menüsü"))) ExMenuEditor() }
        Sec(tr("Drawer", "Çekmece"), "bookmark") {
            SwRow(tr("Standard folders", "Standart klasörler"), "folder", fp.stdFolders, tr("DCIM, Downloads, Movies… in the menu", "DCIM, İndirilenler, Filmler… menüde")) { fp.stdFolders = it }
            SwRow(tr("Bookmarks", "Yer imleri"), "bookmark", fp.bookmarks, tr("Your saved folders in the menu", "Kayıtlı klasörlerin menüde")) { fp.bookmarks = it }
            SwRow(tr("Column view everywhere", "Her ekranda sütun görünümü"), "gridView", fp.columnsAll, tr("Columns on a phone too, not only on a tablet", "Yalnızca tablette değil telefonda da sütunlar")) { fp.columnsAll = it; if (it) fp.columns = true }
            SwRow(tr("Bookmarks above the list", "Yer imleri listenin üstünde"), "star", fp.barMarks, tr("Your bookmarked folders as chips at the top of Browse", "Yer imli klasörlerin Gözat'ın en üstünde")) { fp.barMarks = it }
            SwRow(tr("Storage info", "Depolama bilgisi"), "disk", fp.storageInfo, tr("Used and free space in the menu", "Menüde kullanılan ve boş alan")) { fp.storageInfo = it }
            // Library: each standard folder can be shown or hidden in the menu's Library section
            if (q.isEmpty()) Text(tr("Library", "Kütüphane"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            fp.libFolders.forEach { rel ->
                SwRow(File(rel).name, "folder", rel !in fp.libHidden, rel) { on ->
                    fp.libHidden = if (on) fp.libHidden - rel else fp.libHidden + rel
                    fp.save(ctx)
                }
            }
            // Manage bookmarks: the folders starred in the file manager, each with a trash icon
            var marks by remember { mutableStateOf(sp(ctx).getString("ex_marks", "").orEmpty().lines().filter { it.isNotBlank() }) }
            marks.filter { hit(java.io.File(it).name, it) }.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic("bookmark"); Text(java.io.File(m).name.ifEmpty { "/" }, Modifier.weight(1f).padding(start = 12.dp), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.size(36.dp).clickable { marks = marks - m; sp(ctx).edit().putString("ex_marks", marks.joinToString("\n")).apply() }, contentAlignment = Alignment.Center) { FilesIc("delete", T.sub, 20.dp) }
                }
            }
        }
    }
}

/** A full-width row (icon, title, current value) that opens a radio list; [thumb] draws a small preview before each name. */
@Composable
private fun FilesPickRow(k: String, title: String, opts: List<String>, sel: Int, thumb: (@Composable (Int) -> Unit)?, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        FilesIc(k, T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = T.text, fontSize = 15.sp)
            Text(opts.getOrElse(sel) { "" }, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (open) WinAlert(onDismissRequest = { open = false }, title = { Text(title) },
        text = { val sc = rememberScrollState(); Column(Modifier.heightIn(max = 420.dp).then(if (thumb != null) Modifier.fadingEdges(sc, true) else Modifier).verticalScroll(sc)) {
            opts.forEachIndexed { i, n ->
                // the look's own radio and a soft accent band on the chosen row (the stock Material radio kept its own colours in every look)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (sel == i) Look.accent.copy(alpha = .14f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onPick(i); open = false }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PRadio(sel == i) { onPick(i); open = false }
                    Spacer(Modifier.width(10.dp))
                    thumb?.let { it(i); Spacer(Modifier.width(10.dp)) }
                    Text(n, color = T.text, fontSize = 14.sp)
                }
            }
        } },
        confirmButton = { TextButton({ open = false }) { Text(tr("Close", "Kapat")) } })
}


/** The files an archive cut / copy writes into the app's data (arcclip) and cache (arcsel) so they can be pasted later: swept after a time the user sets (an hour at first). */
object TempCopies {
    fun minutes(c: android.content.Context): Int = com.umutk.pulse.filesPrefs(c).getInt("tmp_copy_min", 60)
    fun setMinutes(c: android.content.Context, m: Int) { com.umutk.pulse.filesPrefs(c).edit().putInt("tmp_copy_min", m).apply(); sweep(c) }
    /** Deletes the temporary copy folders older than the chosen time. Cheap: call it whenever the app or Files opens. */
    fun sweep(c: android.content.Context) {
        val m = minutes(c); if (m <= 0) return
        val limit = System.currentTimeMillis() - m * 60_000L
        listOf(java.io.File(c.filesDir, "arcclip"), java.io.File(c.cacheDir, "arcsel"), java.io.File(c.cacheDir, "pa_import"), java.io.File(c.cacheDir, "restore")).forEach { root ->
            root.listFiles()?.filter { it.lastModified() < limit }?.forEach { runCatching { it.deleteRecursively() } }
        }
    }
}

/** "x.zip.001": the first part of a split archive; the parts "x.zip.002", … sit beside it. */
internal fun isFirstPart(f: File): Boolean = f.isFile && f.name.endsWith(".001")

/** Puts the parts of a split archive together into "x.zip" next to the first part. Returns a note. */
internal fun joinParts(f: File, ctx: android.content.Context? = null): String {
    val stem = f.name.dropLast(4)
    val dir = f.parentFile ?: return tr("Could not join", "Birleştirilemedi")
    val parts = generateSequence(1) { it + 1 }.map { File(dir, stem + ".%03d".format(it)) }.takeWhile { it.isFile }.toList()
    val out = uniqueFile(dir, stem)
    return runCatching {
        out.outputStream().buffered().use { o -> parts.forEach { p -> p.inputStream().use { it.copyTo(o) } } }
        ctx?.let { c -> runCatching { android.media.MediaScannerConnection.scanFile(c, arrayOf(out.path), null, null) } }
        tr("Joined ${parts.size} parts into ${out.name}", "${parts.size} parça ${out.name} olarak birleştirildi")
    }.getOrElse { out.delete(); tr("Could not join", "Birleştirilemedi") }
}

/** Cuts [f] as it is (an APK, XAPK, zip, video…) into parts of [part] bytes: name.001, name.002, … beside it; Join parts puts them back.
 *  Every part is handed to the media index at once, so Recent, the Files home and the keyboard see all of them, not only the first. Returns a note. */
internal fun splitFile(f: File, part: Long, ctx: android.content.Context? = null, into: File? = null): String {
    val dir = into ?: f.parentFile ?: return tr("Could not split", "Bölünemedi")
    if (part <= 0L || f.length() <= part) return tr("The file is smaller than one part", "Dosya bir parçadan küçük")
    val made = ArrayList<File>()
    return runCatching {
        // parts of an earlier split of the same file are cleared first, so a shorter new split does not leave an old .004 behind
        generateSequence(1) { it + 1 }.map { File(dir, f.name + ".%03d".format(it)) }.takeWhile { it.exists() }.toList().forEach { it.delete() }
        f.inputStream().buffered(1 shl 20).use { inp ->
            val buf = ByteArray(1 shl 20)
            var n = 1
            while (true) {
                val out = File(dir, f.name + ".%03d".format(n))
                var left = part; var wrote = 0L
                java.io.FileOutputStream(out).use { fo ->
                    val o = fo.buffered(1 shl 20)
                    while (left > 0) {
                        val r = inp.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                        if (r < 0) break
                        o.write(buf, 0, r); left -= r; wrote += r
                    }
                    o.flush(); runCatching { fo.fd.sync() }
                }
                if (wrote == 0L) { out.delete(); break }
                made += out; n++
                if (left > 0) break
            }
        }
        // every part really is on the disk with the size it should have; a short write is an error, not "split into 1 part"
        val total = made.sumOf { it.length() }
        if (total != f.length() || made.any { !it.isFile }) error("short")
        ctx?.let { c -> runCatching { android.media.MediaScannerConnection.scanFile(c, made.map { it.path }.toTypedArray(), null, null) } }
        tr("Split into ${made.size} parts", "${made.size} parçaya bölündü")
    }.getOrElse { made.forEach { it.delete() }; tr("Could not split", "Bölünemedi") }
}

/** Several files at once: the parts of each go into a folder of its own, named after the file. One smaller than a part is left as it is. */
internal suspend fun splitEach(files: List<File>, part: Long, ctx: android.content.Context, onStep: (Int) -> Unit): String {
    var done = 0; var small = 0; var bad = 0
    files.forEachIndexed { i, f ->
        onStep(i)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (f.length() <= part) { small++; return@withContext }
            val parent = f.parentFile ?: run { bad++; return@withContext }
            var dir = File(parent, f.nameWithoutExtension); var n = 2
            // a folder that holds something else is not mixed with the parts
            while (dir.exists() && !(dir.isDirectory && dir.list().orEmpty().all { it.startsWith(f.name + ".") })) dir = File(parent, f.nameWithoutExtension + " ($n)").also { n++ }
            dir.mkdirs()
            splitFile(f, part, ctx, dir)
            if (File(dir, f.name + ".001").isFile) done++ else { bad++; if (dir.list().isNullOrEmpty()) dir.delete() }
        }
    }
    return listOfNotNull(
        tr("$done files split, each in its own folder", "$done dosya bölündü, her biri kendi klasöründe").takeIf { done > 0 },
        tr("$small smaller than a part", "$small tanesi bir parçadan küçük").takeIf { small > 0 },
        tr("$bad failed", "$bad tanesi bölünemedi").takeIf { bad > 0 },
    ).joinToString(" · ")
}

/** Asks the size of one part, then cuts the file. The common choices are a tap (a number of parts or a size); the keyboard opens only when a size of one's own is asked for. */
@Composable
internal fun SplitAskDialog(files: List<File>, onDismiss: () -> Unit, onStart: (Long) -> Unit) {
    val f = files.first()
    val lens = remember(files) { files.map { it.length() } }
    val len = lens.sum()
    val mb = 1024L * 1024
    // no presets: the size of a part is typed straight away (the keyboard comes up with the dialog)
    val choices = emptyList<Pair<String, Long>>()
    var picked by remember(f) { mutableStateOf(-1L) }
    var custom by remember(f) { mutableStateOf(true) }
    var amount by remember(f) { mutableStateOf("") }
    var unit by remember(f) { mutableStateOf("MB") }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val fm = androidx.compose.ui.platform.LocalFocusManager.current
    // the dialog never opens with the keyboard up: whatever had the focus before gives it back
    LaunchedEffect(f) { kotlinx.coroutines.delay(120); runCatching { focus.requestFocus() } }
    com.umutk.pulse.WinAlert(onDismissRequest = onDismiss, title = { Text(tr("Split into parts", "Parçalara böl")) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
            Text((if (files.size == 1) f.name else tr("${files.size} files", "${files.size} dosya")) + "  ·  " + exSizeText(len), color = T.sub, fontSize = 12.sp, maxLines = 1)
            if (custom) Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                com.umutk.pulse.PField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }.take(7) }, tr("Size of a part (100)", "Parça boyutu (100)"), Modifier.weight(1f).focusRequester(focus), icon = null)
                listOf("MB", "GB").forEach { u -> com.umutk.pulse.PChip(unit == u, u) { unit = u } }
            }
            // how many parts that makes, as it is typed
            val partBytes = ((amount.toDoubleOrNull() ?: 0.0) * (if (unit == "GB") 1024.0 * 1024 * 1024 else 1024.0 * 1024)).toLong()
            if (partBytes > 0) Text(lens.sumOf { (it + partBytes - 1) / partBytes }.let { n -> tr("$n parts", "$n parça") }, color = T.sub, fontSize = 12.sp)
        } },
        confirmButton = { androidx.compose.material3.TextButton({
            val v = (amount.toDoubleOrNull() ?: 100.0).coerceAtLeast(0.01)
            onStart((v * (if (unit == "GB") 1024.0 * 1024 * 1024 else 1024.0 * 1024)).toLong())
        }) { Text(tr("Split", "Böl")) } },
        dismissButton = { androidx.compose.material3.TextButton(onDismiss) { Text(tr("Cancel", "İptal")) } })
}

private fun exSizeText(b: Long): String = when {
    b >= 1L shl 30 -> "%.2f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
    else -> "${b / 1024} KB"
}

/** Settings > Files > View: list, grid and detailed list drawn as miniatures. */
@Composable
private fun ViewStylePicker(picked: Int, onPick: (Int) -> Unit) {
    val names = listOf(tr("List", "Liste"), tr("Grid", "Izgara"), tr("Detailed list", "Detaylı liste"))
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
        names.forEachIndexed { i, n ->
            val on = i == picked
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).border(if (on) 2.dp else 1.dp, if (on) Look.accent else T.sub.copy(alpha = .35f), RoundedCornerShape(12.dp)).clickable { onPick(i) }.padding(8.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                    val ink = T.text.copy(alpha = .75f); val dim = T.sub.copy(alpha = .55f); val box = Look.accent.copy(alpha = .8f)
                    val w = size.width; val h = size.height
                    when (i) {
                        0 -> repeat(4) { r -> val y = h * (0.06f + r * 0.24f)
                            drawRoundRect(box, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(h * 0.16f, h * 0.16f), androidx.compose.ui.geometry.CornerRadius(3f))
                            drawRoundRect(ink, androidx.compose.ui.geometry.Offset(h * 0.24f, y + h * 0.05f), androidx.compose.ui.geometry.Size(w * 0.55f, h * 0.06f), androidx.compose.ui.geometry.CornerRadius(3f)) }
                        1 -> repeat(2) { r -> repeat(3) { c -> val sz = h * 0.4f; val gap = (w - 3 * sz) / 2f
                            drawRoundRect(box, androidx.compose.ui.geometry.Offset(c * (sz + gap), r * (sz + h * 0.1f)), androidx.compose.ui.geometry.Size(sz, sz), androidx.compose.ui.geometry.CornerRadius(5f)) } }
                        else -> repeat(3) { r -> val y = h * (0.04f + r * 0.32f)
                            drawRoundRect(box, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Size(h * 0.24f, h * 0.24f), androidx.compose.ui.geometry.CornerRadius(3f))
                            drawRoundRect(ink, androidx.compose.ui.geometry.Offset(h * 0.32f, y + h * 0.02f), androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.07f), androidx.compose.ui.geometry.CornerRadius(3f))
                            drawRoundRect(dim, androidx.compose.ui.geometry.Offset(h * 0.32f, y + h * 0.13f), androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.05f), androidx.compose.ui.geometry.CornerRadius(3f)) }
                    }
                }
                androidx.compose.material3.Text(n, color = T.text, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
            }
        }
    }
}

/** One archive from a pick: the file itself, or the first part when the pick is parts (x.zip.001, .002, ...) of one split archive. */
internal fun arcPick(picked: List<File>): File? {
    picked.singleOrNull()?.let { return it.takeIf { f -> isArchiveFile(f) } }
    if (picked.size < 2 || !picked.all { it.isFile && Regex("""\.\d{3}$""").containsMatchIn(it.name) }) return null
    val stems = picked.map { it.name.dropLast(4) }.toSet()
    if (stems.size != 1) return null
    val first = File(picked[0].parentFile, stems.first() + ".001")
    return first.takeIf { isFirstPart(it) && isArchiveFile(it) }
}


/** Several archives picked: each goes into a folder of its own name next to it (nothing is spread into the folder they are in). */
internal fun archiveExtractEach(
    files: List<File>,
    destination: File? = null,
    deletePolicy: ArchiveDeletePolicy = ArchiveDeletePolicy.NONE,
    job: FileJob? = null,
): String {
    val archives = files.filter(::isArchiveFile)
    if (archives.isEmpty()) return tr("No archives to extract", "Çıkarılacak arşiv yok")
    var succeeded = 0
    val errors = mutableListOf<String>()
    for (archive in archives) {
        if (job?.cancelled == true) break
        val parent = destination ?: archive.parentFile ?: File(".")
        val target = uniqueFile(parent, baseName(archive))
        val result = archiveExtractOutcome(archive, target, job)
        if (result.succeeded) {
            succeeded++
            if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) {
                job?.finalizing = true
                val failed = deleteArchiveSources(archive)
                if (failed.isNotEmpty()) errors += tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
            }
        } else {
            errors += "${archive.name}: ${result.message}"
        }
    }
    if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS && succeeded == archives.size && !job?.cancelled.orFalse()) {
        job?.finalizing = true
        archives.flatMap(::deleteArchiveSources).takeIf { it.isNotEmpty() }?.let { failed ->
            errors += tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
        }
    }
    val summary = tr("Extracted $succeeded of ${archives.size} archives", "$succeeded/${archives.size} arşiv çıkarıldı")
    return if (errors.isEmpty()) summary else "$summary · ${errors.take(3).joinToString("; ")}"
}

private fun Boolean?.orFalse() = this == true

private fun archiveExtractEachTree(
    ctx: android.content.Context,
    files: List<File>,
    tree: Uri,
    deletePolicy: ArchiveDeletePolicy,
    job: FileJob,
): String {
    val archives = files.filter(::isArchiveFile)
    if (archives.isEmpty()) return tr("No archives to extract", "Çıkarılacak arşiv yok")
    val root = treeRoot(tree)
    var succeeded = 0
    val errors = mutableListOf<String>()
    for (archive in archives) {
        if (job.cancelled) break
        val target = uniqueTreeDirectory(ctx, tree, root, baseName(archive))
        val result = archiveExtractTreeOutcome(archive, ctx, tree, target, job)
        if (result.succeeded) {
            succeeded++
            if (deletePolicy == ArchiveDeletePolicy.EACH_SUCCESS) {
                job.finalizing = true
                val failed = deleteArchiveSources(archive)
                if (failed.isNotEmpty()) errors += tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
            }
        } else errors += "${archive.name}: ${result.message}"
    }
    if (deletePolicy == ArchiveDeletePolicy.ALL_SUCCESS && succeeded == archives.size && !job.cancelled) {
        job.finalizing = true
        archives.flatMap(::deleteArchiveSources).takeIf { it.isNotEmpty() }?.let { failed ->
            errors += tr("Could not delete ${failed.joinToString { it.name }}", "${failed.joinToString { it.name }} silinemedi")
        }
    }
    val summary = tr("Extracted $succeeded of ${archives.size} archives", "$succeeded/${archives.size} arşiv çıkarıldı")
    return if (errors.isEmpty()) summary else "$summary · ${errors.take(3).joinToString("; ")}"
}

/** The editor of a file's ⋮ menu (Settings > File menu): each action as an icon, a word or hidden, and its place. */
@Composable
internal fun ExMenuEditor() {
    val fp = FilesPrefs
    val ctx = androidx.compose.ui.platform.LocalContext.current
    @Composable fun Ic(k: String) = FilesIc(k, T.text, 22.dp)
        val list = fp.menuActs.split(',').filter { it.isNotBlank() }
        fun modeOf(k: String) = list.firstOrNull { it.substringBefore(':') == k }?.let { if (it.endsWith(":w")) 1 else 0 } ?: 2
        val order = list.map { it.substringBefore(':') } + FilesPrefs.MENU_ALL.filter { k -> list.none { it.substringBefore(':') == k } && (k != "chmod" || com.umutk.pulse.BuildConfig.ROOT_ALLOWED) }
        var editing by remember { mutableStateOf<String?>(null) }
        order.forEach { k ->
            val m = modeOf(k)
            Row(Modifier.fillMaxWidth().clickable { editing = k }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.alpha(if (m == 2) .4f else 1f)) { Ic(FilesPrefs.menuIcon(k)) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(FilesPrefs.menuName(k), color = if (m == 2) T.sub else T.text, fontSize = 15.sp)
                    Text(listOf(tr("Icon", "Simge"), tr("Word", "Yazı"), tr("Hidden", "Gizli"))[m], color = T.sub, fontSize = 12.sp)
                }
            }
        }
        editing?.let { k ->
            fun write(mode: Int, move: Int = 0) {
                val cur = fp.menuActs.split(',').filter { it.isNotBlank() }.toMutableList()
                var at = cur.indexOfFirst { it.substringBefore(':') == k }
                val entry = when (mode) { 0 -> k; 1 -> "$k:w"; else -> null }
                if (at >= 0) { if (entry == null) cur.removeAt(at) else cur[at] = entry } else if (entry != null) { cur.add(entry); at = cur.lastIndex }
                if (move != 0 && at >= 0 && entry != null) { val to = (at + move).coerceIn(0, cur.lastIndex); cur.add(to, cur.removeAt(at)) }
                fp.menuActs = cur.joinToString(","); fp.save(ctx)
            }
            val m = modeOf(k)
            WinAlert(onDismissRequest = { editing = null }, title = { Text(FilesPrefs.menuName(k)) },
                text = { Column {
                    listOf(tr("Icon", "Simge"), tr("Word", "Yazı"), tr("Hidden", "Gizli")).forEachIndexed { i, n ->
                        Row(Modifier.fillMaxWidth().clickable { write(i); editing = null }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.umutk.pulse.PRadio(m == i) { write(i); editing = null }; Spacer(Modifier.width(10.dp)); Text(n, color = T.text, fontSize = 14.sp)
                        }
                    }
                    if (m != 2) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.umutk.pulse.PButton(tr("Earlier", "Öne"), compact = true) { write(m, -1) }
                        com.umutk.pulse.PButton(tr("Later", "Sona"), compact = true) { write(m, 1) }
                    }
                } },
                confirmButton = { TextButton({ editing = null }) { Text(tr("Close", "Kapat")) } })
        }
        Row(Modifier.fillMaxWidth().clickable { fp.menuActs = FilesPrefs.MENU_DEFAULT; fp.save(ctx) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic("restore"); Text(tr("Back to the first set", "İlk hâline döndür"), Modifier.padding(start = 12.dp), color = T.text, fontSize = 15.sp)
        }
}
