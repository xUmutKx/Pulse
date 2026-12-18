package com.umutk.pulse.extras.maps

import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * The transit data kept on the phone besides the cities (Tekulaş's and İETT's lines, stops and timetables, the rail network), packed: the text is
 * kept gzipped, about a tenth of its size. An older unpacked copy is still read, and packed in place the first time it is read.
 */
object Kept {
    private fun packed(f: File) = runCatching { f.inputStream().use { it.read() == 0x1f && it.read() == 0x8b } }.getOrDefault(false)

    fun read(f: File): String? = runCatching {
        if (packed(f)) GZIPInputStream(f.inputStream().buffered()).bufferedReader().use { it.readText() }
        else f.readText().also { t -> if (f.length() > 4096) { val at = f.lastModified(); write(f, t); f.setLastModified(at) } }
    }.getOrNull()

    fun write(f: File, s: String) {
        runCatching {
            f.parentFile?.mkdirs()
            val tmp = File(f.path + ".tmp")
            GZIPOutputStream(tmp.outputStream().buffered()).bufferedWriter().use { it.write(s) }
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        }
    }
}
