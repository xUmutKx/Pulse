package com.umutk.pulse.extras.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import java.io.ByteArrayInputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The picture processing of Pulse Camera, done on the phone without an AI model:
 * - [Stack]: many frames aligned and averaged (Night, Unlimited, Astro): noise falls with the square root of the frame count.
 * - [Trails]: the brightest value of every pixel over all frames (star trails, light trails).
 * - [fuse]: exposure fusion of a bracket (HDR): each pixel takes most from the frame where it is best exposed.
 * - [double]: two pictures laid on each other (dual exposure).
 * - [panorama]: frames joined side by side, overlapping by the measured shift.
 */
object Merge {
    /** A JPEG as a bitmap no larger than [maxPx] pixels, turned the way the camera meant (EXIF). */
    fun decode(jpeg: ByteArray, maxPx: Int): Bitmap {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, o)
        var s = 1; while (o.outWidth.toLong() * o.outHeight / (s * s) > maxPx) s *= 2
        val b = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, BitmapFactory.Options().apply { inSampleSize = s; inMutable = true })
        val deg = if (Build.VERSION.SDK_INT >= 24) runCatching {
            when (android.media.ExifInterface(ByteArrayInputStream(jpeg)).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                6 -> 90; 3 -> 180; 8 -> 270; else -> 0 }
        }.getOrDefault(0) else 0
        return if (deg == 0) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(deg.toFloat()) }, true).also { if (it !== b) b.recycle() }
    }

    /** A small grey copy for alignment (every [step]th pixel). */
    private fun luma(px: IntArray, w: Int, h: Int, step: Int): Triple<IntArray, Int, Int> {
        val sw = w / step; val sh = h / step; val o = IntArray(sw * sh)
        for (y in 0 until sh) for (x in 0 until sw) { val c = px[(y * step) * w + x * step]; o[y * sw + x] = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8 }
        return Triple(o, sw, sh)
    }

    /** How far [b] is shifted from [a] (in small-image pixels), searched within ±[r]. */
    private fun shift(a: IntArray, b: IntArray, w: Int, h: Int, r: Int): Pair<Int, Int> {
        var best = Long.MAX_VALUE; var bx = 0; var by = 0
        for (dy in -r..r) for (dx in -r..r) {
            var s = 0L; var y = r
            while (y < h - r) { var x = r; while (x < w - r) { s += abs(a[y * w + x] - b[(y + dy) * w + x + dx]); x += 2 }; y += 2 }
            if (s < best) { best = s; bx = dx; by = dy }
        }
        return bx to by
    }

    /** Aligned average of frames. Feed with [add], read with [result]. Holds 16-bit sums, so up to 128 frames. */
    class Stack(val w: Int, val h: Int, private val align: Boolean = true) {
        private val r = ShortArray(w * h); private val g = ShortArray(w * h); private val b = ShortArray(w * h)
        private var ref: Triple<IntArray, Int, Int>? = null
        var count = 0; private set
        private val px = IntArray(w * h)
        private val step = max(1, min(w, h) / 270)

        fun add(f: Bitmap) {
            if (count >= 128) return
            val bm = if (f.width == w && f.height == h) f else Bitmap.createScaledBitmap(f, w, h, true)
            bm.getPixels(px, 0, w, 0, 0, w, h)
            var dx = 0; var dy = 0
            if (align) {
                val l = luma(px, w, h, step)
                val rf = ref
                if (rf == null) ref = l else { val s = shift(rf.first, l.first, l.second, l.third, 10); dx = s.first * step; dy = s.second * step }
            }
            for (y in 0 until h) {
                val sy = y + dy; if (sy < 0 || sy >= h) continue
                for (x in 0 until w) {
                    val sx = x + dx; if (sx < 0 || sx >= w) continue
                    val c = px[sy * w + sx]; val i = y * w + x
                    r[i] = (r[i] + (c shr 16 and 255)).toShort(); g[i] = (g[i] + (c shr 8 and 255)).toShort(); b[i] = (b[i] + (c and 255)).toShort()
                }
            }
            count++
        }

        /** The average; [gain] brightens it (Astro and Night lift the shadows a little after the noise is gone). */
        fun result(gain: Float = 1f): Bitmap {
            val n = max(1, count); val out = IntArray(w * h)
            for (i in 0 until w * h) {
                val rr = min(255, (r[i] * gain / n).toInt()); val gg = min(255, (g[i] * gain / n).toInt()); val bb = min(255, (b[i] * gain / n).toInt())
                out[i] = (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
            }
            return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
        }
    }

    /** Lighten blend over all frames: every pixel keeps its brightest value. */
    class Trails(val w: Int, val h: Int) {
        private val m = IntArray(w * h); private val px = IntArray(w * h)
        fun add(f: Bitmap) {
            val bm = if (f.width == w && f.height == h) f else Bitmap.createScaledBitmap(f, w, h, true)
            bm.getPixels(px, 0, w, 0, 0, w, h)
            for (i in 0 until w * h) {
                val a = m[i]; val c = px[i]
                m[i] = (0xFF shl 24) or (max(a shr 16 and 255, c shr 16 and 255) shl 16) or (max(a shr 8 and 255, c shr 8 and 255) shl 8) or max(a and 255, c and 255)
            }
        }
        fun result(): Bitmap = Bitmap.createBitmap(m, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Exposure fusion of a bracket (dark, normal, bright): well-exposed and colourful pixels weigh most. */
    fun fuse(frames: List<Bitmap>): Bitmap {
        val w = frames[0].width; val h = frames[0].height
        val px = frames.map { f -> IntArray(w * h).also { (if (f.width == w && f.height == h) f else Bitmap.createScaledBitmap(f, w, h, true)).getPixels(it, 0, w, 0, 0, w, h) } }
        val out = IntArray(w * h)
        for (i in 0 until w * h) {
            var ws = 0.0; var rs = 0.0; var gs = 0.0; var bs = 0.0
            for (p in px) {
                val c = p[i]; val r = (c shr 16 and 255) / 255.0; val g = (c shr 8 and 255) / 255.0; val b = (c and 255) / 255.0
                val l = 0.299 * r + 0.587 * g + 0.114 * b
                val mu = (r + g + b) / 3; val sat = sqrt(((r - mu) * (r - mu) + (g - mu) * (g - mu) + (b - mu) * (b - mu)) / 3)
                val wt = exp(-(l - 0.5) * (l - 0.5) / 0.08) * (0.2 + sat) + 1e-6
                ws += wt; rs += r * wt; gs += g * wt; bs += b * wt
            }
            out[i] = (0xFF shl 24) or ((rs / ws * 255).toInt().coerceIn(0, 255) shl 16) or ((gs / ws * 255).toInt().coerceIn(0, 255) shl 8) or (bs / ws * 255).toInt().coerceIn(0, 255)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Dual exposure: the second picture screened over the first ([mix] 0..1 is how strong the second is). */
    fun double(a: Bitmap, b: Bitmap, mix: Float): Bitmap {
        val w = a.width; val h = a.height
        val pa = IntArray(w * h).also { a.getPixels(it, 0, w, 0, 0, w, h) }
        val pb = IntArray(w * h).also { (if (b.width == w && b.height == h) b else Bitmap.createScaledBitmap(b, w, h, true)).getPixels(it, 0, w, 0, 0, w, h) }
        fun ch(x: Int, y: Int): Int { val s = 255 - (255 - x) * (255 - y) / 255; return (x + (s - x) * mix).toInt().coerceIn(0, 255) }
        for (i in 0 until w * h) {
            val c = pa[i]; val d = pb[i]
            pa[i] = (0xFF shl 24) or (ch(c shr 16 and 255, d shr 16 and 255) shl 16) or (ch(c shr 8 and 255, d shr 8 and 255) shl 8) or ch(c and 255, d and 255)
        }
        return Bitmap.createBitmap(pa, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Joins frames taken while turning left to right: each next frame is placed where it matches the end of the strip. */
    fun panorama(frames: List<Bitmap>): Bitmap {
        val h = frames[0].height
        val xs = ArrayList<Int>(); xs += 0
        for (k in 1 until frames.size) {
            val a = frames[k - 1]; val b = frames[k]
            // search the horizontal overlap on a thin grey middle band
            val step = max(1, h / 200); val band = h / 3
            var best = Long.MAX_VALUE; var bestOff = a.width / 2
            var off = a.width / 5
            while (off < a.width * 9 / 10) {
                var s = 0L; var n = 0; var y = band
                while (y < h - band) { var x = 0; while (x < a.width - off) {
                    val p = a.getPixel(off + x, y); val q = b.getPixel(x, y)
                    s += abs((p shr 8 and 255) - (q shr 8 and 255)); n++; x += step * 4 }; y += step * 6 }
                if (n > 0 && s / n < best) { best = s / n; bestOff = off }
                off += max(4, a.width / 120)
            }
            xs += xs.last() + bestOff
        }
        val w = xs.last() + frames.last().width
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out); val p = Paint(Paint.FILTER_BITMAP_FLAG)
        frames.forEachIndexed { i, f -> c.drawBitmap(f, xs[i].toFloat(), 0f, p) }
        return out
    }

    /** A filter applied to a finished picture (the same colour matrix the preview shows). */
    fun filter(b: Bitmap, m: ColorMatrix?): Bitmap {
        if (m == null) return b
        val out = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(b, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(m) })
        return out
    }
}
