package com.umutk.pulse.extras.lyrics

import java.io.File
import java.io.RandomAccessFile

/**
 * Writes the lyrics into a FLAC's own tag (its Vorbis comment, as LYRICS=), keeping every other block and comment. The file is written to a temp copy
 * beside it and swapped in only when the copy is complete; a file that does not read as a plain FLAC is left alone (false).
 */
object FlacTags {
    private class Block(val type: Int, val data: ByteArray)

    fun putLyrics(path: String, text: String): Boolean = rewrite(path) { blocks ->
        val i = blocks.indexOfFirst { it.type == 4 }
        val comment = vorbisWith(if (i >= 0) blocks[i].data else null, text) ?: return@rewrite false
        if (i >= 0) blocks[i] = Block(4, comment) else blocks.add(1, Block(4, comment))
        true
    }

    /** Puts [jpg] in as the front cover (a PICTURE block of type 3); any other front cover goes, other pictures stay. */
    fun putCover(path: String, jpg: ByteArray): Boolean = rewrite(path) { blocks ->
        blocks.removeAll { it.type == 6 && it.data.size >= 4 && pictureType(it.data) == 3 }
        val o = java.io.ByteArrayOutputStream()
        fun be(v: Int) { o.write(v shr 24 and 255); o.write(v shr 16 and 255); o.write(v shr 8 and 255); o.write(v and 255) }
        val png = jpg.size > 8 && jpg[0] == 0x89.toByte() && jpg[1] == 'P'.code.toByte()
        val mime = (if (png) "image/png" else "image/jpeg").toByteArray()
        val o2 = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(jpg, 0, jpg.size, o2)
        be(3); be(mime.size); o.write(mime); be(0)
        be(maxOf(o2.outWidth, 0)); be(maxOf(o2.outHeight, 0)); be(24); be(0)
        be(jpg.size); o.write(jpg)
        // the cover sits right after the stream info and the comment, where players look first
        val at = (blocks.indexOfFirst { it.type == 4 }.takeIf { it >= 0 } ?: 0) + 1
        blocks.add(at.coerceAtMost(blocks.size), Block(6, o.toByteArray()))
        true
    }

    private fun pictureType(d: ByteArray) = ((d[0].toInt() and 255) shl 24) or ((d[1].toInt() and 255) shl 16) or ((d[2].toInt() and 255) shl 8) or (d[3].toInt() and 255)

    /** Reads the metadata blocks, lets [change] edit them, and writes the file again through a temp copy. */
    private inline fun rewrite(path: String, change: (MutableList<Block>) -> Boolean): Boolean = runCatching {
        val src = File(path)
        if (!src.isFile || !path.endsWith(".flac", true)) return false
        val blocks = ArrayList<Block>()
        var audioAt = 0L
        RandomAccessFile(src, "r").use { r ->
            val head = ByteArray(4); r.readFully(head)
            if (String(head, Charsets.ISO_8859_1) != "fLaC") return false
            while (true) {
                val h = r.read(); if (h < 0) return false
                val len = (r.read() shl 16) or (r.read() shl 8) or r.read()
                if (len < 0 || len > 16_000_000) return false
                val b = ByteArray(len); r.readFully(b)
                blocks += Block(h and 0x7F, b)
                if (h and 0x80 != 0) break
            }
            audioAt = r.filePointer
        }
        if (blocks.isEmpty() || blocks[0].type != 0) return false
        if (!change(blocks)) return false
        if (blocks.any { it.data.size > 0xFFFFFF }) return false
        // the padding goes last, so the tag can grow there next time
        blocks.removeAll { it.type == 1 }
        blocks += Block(1, ByteArray(4096))
        val tmp = File(src.parentFile, "." + src.name + ".pulse-tmp")
        tmp.outputStream().buffered(1 shl 16).use { o ->
            o.write("fLaC".toByteArray(Charsets.ISO_8859_1))
            blocks.forEachIndexed { k, b ->
                o.write((if (k == blocks.lastIndex) 0x80 else 0) or b.type)
                o.write(b.data.size shr 16 and 255); o.write(b.data.size shr 8 and 255); o.write(b.data.size and 255)
                o.write(b.data)
            }
            src.inputStream().use { inp -> var skip = audioAt; while (skip > 0) { val s = inp.skip(skip); if (s <= 0) error("skip"); skip -= s }; inp.copyTo(o, 1 shl 16) }
        }
        if (tmp.length() < src.length() - audioAt) { tmp.delete(); return false }
        if (!tmp.renameTo(src)) { val ok = runCatching { tmp.copyTo(src, overwrite = true); true }.getOrDefault(false); tmp.delete(); if (!ok) return false }
        true
    }.getOrDefault(false)

    /** The Vorbis comment [old] (or a new one) with every lyrics field taken out and LYRICS=[text] added. */
    private fun vorbisWith(old: ByteArray?, text: String): ByteArray? {
        var vendor = "Pulse".toByteArray()
        val keep = ArrayList<ByteArray>()
        if (old != null) {
            fun le(o: Int) = (old[o].toInt() and 255) or ((old[o + 1].toInt() and 255) shl 8) or ((old[o + 2].toInt() and 255) shl 16) or ((old[o + 3].toInt() and 255) shl 24)
            if (old.size < 8) return null
            val vl = le(0); if (vl < 0 || 4 + vl + 4 > old.size) return null
            vendor = old.copyOfRange(4, 4 + vl)
            var p = 4 + vl
            val n = le(p); p += 4
            repeat(n) {
                if (p + 4 > old.size) return null
                val l = le(p); p += 4
                if (l < 0 || p + l > old.size) return null
                val kv = old.copyOfRange(p, p + l); p += l
                val k = String(kv, Charsets.UTF_8).substringBefore('=').uppercase()
                if (k != "LYRICS" && k != "UNSYNCEDLYRICS" && k != "SYNCEDLYRICS") keep += kv
            }
        }
        keep += ("LYRICS=" + text).toByteArray(Charsets.UTF_8)
        val out = java.io.ByteArrayOutputStream()
        fun w(v: Int) { out.write(v and 255); out.write(v shr 8 and 255); out.write(v shr 16 and 255); out.write(v shr 24 and 255) }
        w(vendor.size); out.write(vendor)
        w(keep.size); keep.forEach { w(it.size); out.write(it) }
        return out.toByteArray()
    }
}
