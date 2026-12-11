package com.umutk.pulse.extras.studio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

/**
 * One saved picture of an undo step: the whole picture, or only the part of it that changed (at [x],[y] in a
 * [fullW] × [fullH] picture). It sits in memory, or squeezed into a file of the editor's cache when memory is short.
 * A step keeps only the changed part, so a brush stroke costs a few kilobytes and 300 steps fit.
 */
internal class UPic(bmp: Bitmap?, val x: Int, val y: Int, val w: Int, val h: Int, val fullW: Int, val fullH: Int) {
    var bmp: Bitmap? = bmp; private set
    private var file: File? = null
    val whole get() = x == 0 && y == 0 && w == fullW && h == fullH
    val memBytes: Long get() = bmp?.allocationByteCount?.toLong() ?: 0L
    val diskBytes: Long get() = file?.length() ?: 0L
    val inMemory get() = bmp != null

    fun load(): Bitmap? {
        bmp?.let { return it }
        val f = file ?: return null
        return runCatching {
            DataInputStream(InflaterInputStream(f.inputStream().buffered(1 shl 16))).use { s ->
                val bw = s.readInt(); val bh = s.readInt()
                val bytes = ByteArray(bw * bh * 4); s.readFully(bytes)
                Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(ByteBuffer.wrap(bytes)) }
            }
        }.getOrNull()
    }

    /** moves the picture out of memory into a file in [dir] */
    fun spill(dir: File): Boolean {
        val b = bmp ?: return false
        return runCatching {
            dir.mkdirs()
            val f = File.createTempFile("u", ".px", dir)
            val buf = ByteBuffer.allocate(b.width * b.height * 4); b.copyPixelsToBuffer(buf)
            DataOutputStream(DeflaterOutputStream(f.outputStream().buffered(1 shl 16), Deflater(Deflater.BEST_SPEED), 1 shl 16)).use { o ->
                o.writeInt(b.width); o.writeInt(b.height); o.write(buf.array())
            }
            file = f; bmp = null; true
        }.getOrDefault(false)
    }

    fun drop() { file?.delete(); file = null; bmp = null }
}

internal object PixelUndo {
    const val STEPS = 300
    private val src = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }

    /** a whole copy of [b], taken just before it changes */
    fun save(b: Bitmap): UPic = UPic(b.copy(Bitmap.Config.ARGB_8888, false), 0, 0, b.width, b.height, b.width, b.height)

    /**
     * After the change: [p] (the whole picture as it was) shrinks to the rectangle that differs from [now].
     * Null when nothing changed. A picture of another size (crop, turn, new size) stays whole.
     */
    fun shrink(p: UPic, now: Bitmap): UPic? {
        if (!p.whole || p.fullW != now.width || p.fullH != now.height) return p
        val old = p.load() ?: return p
        val w = now.width; val h = now.height
        val a = IntArray(w); val b = IntArray(w)
        var top = -1; var bottom = -1; var left = w; var right = -1
        for (y in 0 until h) {
            old.getPixels(a, 0, w, 0, y, w, 1); now.getPixels(b, 0, w, 0, y, w, 1)
            var l = -1
            for (x in 0 until w) if (a[x] != b[x]) { l = x; break }
            if (l < 0) continue
            var r = l
            for (x in w - 1 downTo l) if (a[x] != b[x]) { r = x; break }
            if (top < 0) top = y
            bottom = y
            if (l < left) left = l
            if (r > right) right = r
        }
        if (top < 0) { p.drop(); return null }
        val pw = right - left + 1; val ph = bottom - top + 1
        // a change over nearly the whole picture keeps the whole copy
        if (pw.toLong() * ph > w.toLong() * h * 85 / 100) return p
        val part = UPic(Bitmap.createBitmap(old, left, top, pw, ph), left, top, pw, ph, w, h)
        p.drop()
        return part
    }

    /**
     * Puts [p] back. Returns the bitmap to use from now on ([cur] itself, patched, for a part; the saved one for a whole
     * picture) and the step for the other direction (redo after an undo, undo after a redo). Null when [p] can't be read.
     */
    fun restore(p: UPic, cur: Bitmap): Pair<Bitmap, UPic>? {
        val saved = p.load() ?: return null
        if (p.whole || cur.width != p.fullW || cur.height != p.fullH) {
            val back = UPic(cur, 0, 0, cur.width, cur.height, cur.width, cur.height)
            p.drop()
            return (if (saved.isMutable && saved.config == Bitmap.Config.ARGB_8888) saved else saved.copy(Bitmap.Config.ARGB_8888, true)) to back
        }
        val back = UPic(Bitmap.createBitmap(cur, p.x, p.y, p.w, p.h), p.x, p.y, p.w, p.h, p.fullW, p.fullH)
        val t = if (cur.isMutable && cur.config == Bitmap.Config.ARGB_8888) cur else cur.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(t).drawBitmap(saved, p.x.toFloat(), p.y.toFloat(), src)
        p.drop()
        return t to back
    }

    /**
     * Keeps the steps' pictures in memory under [budget] bytes: the oldest go to files in [dir] (the newest stay
     * in memory, so a quick undo needs no file). Returns the bytes kept in files.
     */
    fun fit(oldestFirst: List<UPic>, dir: File?, budget: Long): Long {
        var mem = oldestFirst.sumOf { it.memBytes }
        if (dir != null) for (p in oldestFirst) {
            if (mem <= budget) break
            if (!p.inMemory || p.memBytes < 256 * 1024) continue
            val m = p.memBytes
            if (p.spill(dir)) mem -= m
        }
        return oldestFirst.sumOf { it.diskBytes }
    }

    /** the cache folder of one editor, emptied at the start (old steps of a closed editor are of no use) */
    fun dir(cache: File, name: String): File = File(cache, "undo/$name").apply { deleteRecursively(); mkdirs() }

    /** files may hold at most this much */
    const val DISK_MAX = 1_536L * 1024 * 1024
}
