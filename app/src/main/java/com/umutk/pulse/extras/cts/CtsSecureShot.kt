package com.umutk.pulse.extras.cts

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * A protected app (banking, Instagram's stories, DRM video) hands the accessibility screenshot back black. The search then showed a
 * black screen. Instead: with root the real screen is taken with `screencap` (it sees protected windows on most phones); without root
 * (or when that is black too) the search opens with no picture, so its window stays clear and the app itself shows underneath.
 */
internal object CtsSecureShot {
    /**
     * Nothing at all is drawn between the status and navigation bars: the capture was blanked. A dark (AMOLED) page with a few lines of
     * writing is mostly black too and was taken for a protected app, so the search opened with no picture and its words could not be read:
     * every fourth row is read whole, and one bright pixel is enough to keep the picture (a blanked window is black to the last pixel).
     */
    fun looksBlank(b: Bitmap): Boolean {
        val w = b.width; val h = b.height
        if (w < 4 || h < 4) return true
        val row = IntArray(w)
                for (y in h * 8 / 100 until h * 92 / 100 step 4) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w step 2) {
                val p = row[x]
                if (((p shr 16) and 0xFF) + ((p shr 8) and 0xFF) + (p and 0xFF) >= 24) return false
            }
        }
        return true
    }

    /** The screen through root's screencap, or null (no root, refused, or blank too). Blocking: call off the main thread. */
    fun viaRoot(): Bitmap? {
        if (!com.umutk.pulse.BuildConfig.ROOT_ALLOWED) return null
        return runCatching {
            // the raw pixels: making a PNG of them takes a loaded phone longer than the capture itself
            val p = ProcessBuilder(com.umutk.pulse.Shell.su, "-c", "screencap").redirectErrorStream(false).start()
            // a root question nobody answers would hold the reading for good
            val stop = java.util.Timer(true).apply { schedule(object : java.util.TimerTask() { override fun run() { p.destroy() } }, 4_000L) }
            val bytes = try { p.inputStream.use { it.readBytes() } } finally { stop.cancel() }
            decode(bytes)?.let { if (looksBlank(it)) { it.recycle(); null } else it }
        }.getOrNull()
    }

    /** screencap's plain output: width, height, pixel format (and, on newer phones, the colour space), then four bytes a pixel. A PNG is read as one. */
    private fun decode(d: ByteArray): Bitmap? {
        if (d.size < 64) return null
        val b = java.nio.ByteBuffer.wrap(d).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val w = b.getInt(0); val h = b.getInt(4); val f = b.getInt(8)
        if (w !in 1..20_000 || h !in 1..20_000) return BitmapFactory.decodeByteArray(d, 0, d.size)
        val need = w.toLong() * h * 4
        val head = d.size - need
        if (f !in 1..2 || head !in 12L..64L) return null
        b.position(head.toInt())
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(b) }
    }
}
