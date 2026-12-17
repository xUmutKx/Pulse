package com.umutk.pulse.extras.cts

import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * A protected app (banking, Instagram's stories, DRM video) hands the accessibility screenshot back black. The search then showed a
 * black screen. Instead: with root the real screen is taken with `screencap` (it sees protected windows on most phones); without root
 * (or when that is black too) the search opens with no picture, so its window stays clear and the app itself shows underneath.
 */
internal object CtsSecureShot {
    /** Almost every sampled pixel is (near) black: the capture was blanked. */
    fun looksBlank(b: Bitmap): Boolean {
        val w = b.width; val h = b.height
        if (w < 4 || h < 4) return true
        var dark = 0; var n = 0
        val step = 24
        for (yi in 1 until step) for (xi in 1 until step) {
            val p = b.getPixel(w * xi / step, h * yi / step)
            val l = ((p shr 16) and 0xFF) + ((p shr 8) and 0xFF) + (p and 0xFF)
            if (l < 24) dark++
            n++
        }
        return dark >= n * 0.985
    }

    /** The screen through root's screencap, or null (no root, refused, or blank too). Blocking: call off the main thread. */
    fun viaRoot(): Bitmap? {
        if (!com.umutk.pulse.BuildConfig.ROOT_ALLOWED) return null
        return runCatching {
            val p = ProcessBuilder("su", "-c", "screencap -p").redirectErrorStream(false).start()
            val bytes = p.inputStream.use { it.readBytes() }
            val done = p.waitFor(4, java.util.concurrent.TimeUnit.SECONDS)
            if (!done) { p.destroy(); return null }
            if (bytes.size < 64) return null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { if (looksBlank(it)) { it.recycle(); null } else it }
        }.getOrNull()
    }
}
