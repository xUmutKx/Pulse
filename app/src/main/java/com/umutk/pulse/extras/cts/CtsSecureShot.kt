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
     * every fourth row is read whole, and a page with any writing has far more than the few bright pixels allowed here.
     */
    fun looksBlank(b: Bitmap): Boolean {
        val w = b.width; val h = b.height
        if (w < 4 || h < 4) return true
        val row = IntArray(w)
        var bright = 0; var n = 0
        for (y in h * 8 / 100 until h * 92 / 100 step 4) {
            b.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w step 2) {
                val p = row[x]
                if (((p shr 16) and 0xFF) + ((p shr 8) and 0xFF) + (p and 0xFF) >= 24) bright++
                n++
            }
        }
        return bright <= n / 1000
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
