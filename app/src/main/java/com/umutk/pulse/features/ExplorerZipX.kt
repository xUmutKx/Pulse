package com.umutk.pulse.features

import org.apache.commons.compress.archivers.zip.UnicodePathExtraField
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Zip reading that takes what Java's own ZipFile refuses: names written in the old Windows code pages (Turkish ones included, which made
 * the whole zip fail), and the newer ways of packing an entry: Deflate64 (Windows' compressed folders over 2 GB, 7-Zip), BZip2, LZMA and XZ
 * (7-Zip, WinRAR), and the old Implode and Shrink. Each entry stands alone: one that can not be read is skipped, not the whole zip.
 */
internal object ZipX {
    fun open(f: File): org.apache.commons.compress.archivers.zip.ZipFile =
        org.apache.commons.compress.archivers.zip.ZipFile(f, "ISO-8859-1", false, true)   // no local header read per entry on opening (thousands of seeks in a big APK)

    fun entries(z: org.apache.commons.compress.archivers.zip.ZipFile): List<ZipArchiveEntry> = java.util.Collections.list(z.entries)

    private val oem: java.nio.charset.Charset by lazy {
        val tr = java.util.Locale.getDefault().language == "tr"
        runCatching { java.nio.charset.Charset.forName(if (tr) "IBM857" else "IBM437") }.getOrDefault(Charsets.ISO_8859_1)
    }

    private fun utf8(b: ByteArray): String? = runCatching {
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString()
    }.getOrNull()

    /** The entry's name as it was meant: UTF-8 when the zip says so or the bytes are UTF-8, else the Windows code page of DOS. */
    fun name(e: ZipArchiveEntry): String {
        val n = when {
            e.generalPurposeBit.usesUTF8ForNames() -> e.name
            else -> (e.getExtraField(UnicodePathExtraField.UPATH_ID) as? UnicodePathExtraField)?.unicodeName?.let { utf8(it) }
                ?: e.rawName?.let { raw -> utf8(raw) ?: String(raw, oem) } ?: e.name
        }
        return n.replace('\\', '/')
    }

    /** True when this entry's packing can be read here. */
    fun canRead(z: org.apache.commons.compress.archivers.zip.ZipFile, e: ZipArchiveEntry): Boolean =
        !e.generalPurposeBit.usesEncryption() && (e.method == 14 || e.method == 95 || z.canReadEntryData(e))

    fun stream(z: org.apache.commons.compress.archivers.zip.ZipFile, e: ZipArchiveEntry): InputStream = when (e.method) {
        // LZMA: a 4-byte header (version, size of the properties), then the 5 properties bytes, then the data
        14 -> {
            val raw = z.getRawInputStream(e) ?: throw java.io.IOException("no data")
            val h = ByteArray(4); readFully(raw, h)
            val ps = (h[2].toInt() and 0xff) or ((h[3].toInt() and 0xff) shl 8)
            val props = ByteArray(ps); readFully(raw, props)
            if (ps < 5) throw java.io.IOException("bad LZMA header")
            val dict = (1..4).fold(0) { acc, i -> acc or ((props[i].toInt() and 0xff) shl (8 * (i - 1))) }
            org.tukaani.xz.LZMAInputStream(raw, if (e.size >= 0) e.size else -1L, props[0], dict)
        }
        95 -> org.tukaani.xz.XZInputStream(z.getRawInputStream(e) ?: throw java.io.IOException("no data"))
        else -> z.getInputStream(e)
    }

    private fun readFully(i: InputStream, b: ByteArray) {
        var o = 0
        while (o < b.size) { val k = i.read(b, o, b.size - o); if (k < 0) throw java.io.EOFException(); o += k }
    }
}
