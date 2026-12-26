/*
 *  Copyright (C) 2025 AKS-Labs (original author); Pulse port.
 *  GNU General Public License v3 or later. The clean-up and reading order follow TextGrab (MIT, see THIRD_PARTY.md).
 */

package com.umutk.pulse.extras.cts.utils

import android.content.Context
import android.graphics.Bitmap
import com.umutk.pulse.ai.Ocr
import com.umutk.pulse.extras.cts.ocr.DetectedRegions
import com.umutk.pulse.extras.cts.ocr.ImageWordSelection
import com.umutk.pulse.extras.cts.ocr.OcrBox
import com.umutk.pulse.extras.cts.ocr.RawLine
import com.umutk.pulse.extras.cts.ocr.ReadingOrder

/** A completed instant-OCR scan over a screenshot. */
internal data class InstantOcrScan(
    val words: ImageWordSelection,
    val regions: DetectedRegions?,
    /** How far the text leans, in degrees (0 when straight or unknown): a leaning photo is turned straight and read again. */
    val skewDeg: Float = 0f,
)

/**
 * Reads the words of a capture with the phone's own text reading (Pulse's Ocr: ML Kit in the Play build). The FOSS build has
 * no word boxes: null, and the screen keeps circle drawing only (Copy text still reads the circled part).
 */
internal object InstantOcrScanner {
    /** Loads the text model before the first capture (TextGrab's warm-up), so the first scan does not pay for it. */
    fun warmUp() { runCatching { Ocr.warmUp() } }

    /** Lets the text model go (tens of MB held by the always-on service); the next capture loads it again. */
    fun release() { runCatching { Ocr.release() }; runCatching { WorldOcr.release() } }

    suspend fun scan(
        context: Context,
        bmp: Bitmap,
        onRegions: (DetectedRegions) -> Unit = {},
    ): InstantOcrScan? {
        val first = runCatching { Ocr.words(context.applicationContext, bmp) }.getOrNull() ?: if (WorldOcr.on(context)) emptyList() else return null
        // the downloaded line reader (handwriting) reads each line again when it is switched on
        val boxes = if (HandwritingOcr.enabled(context)) runCatching { HandwritingOcr.improve(context.applicationContext, bmp, first) }.getOrDefault(first) else first
        return built(bmp, boxes, onRegions).also { read = java.lang.ref.WeakReference(bmp) to boxes }
    }

    /** What the phone read of the last picture, for [more]. */
    @Volatile private var read: Pair<java.lang.ref.WeakReference<Bitmap>, List<com.umutk.pulse.ai.OcrWordBox>>? = null

    /** The same picture with the lines of the other alphabets read too; null when there is none (or none is on the phone). */
    suspend fun more(context: Context, bmp: Bitmap): InstantOcrScan? {
        if (!WorldOcr.on(context)) return null
        val first = read?.takeIf { it.first.get() === bmp }?.second ?: runCatching { Ocr.words(context.applicationContext, bmp) }.getOrNull().orEmpty()
        return WorldOcr.merge(context.applicationContext, bmp, first)?.let { built(bmp, it) {} }
    }

    private fun built(bmp: Bitmap, boxes: List<com.umutk.pulse.ai.OcrWordBox>, onRegions: (DetectedRegions) -> Unit): InstantOcrScan? {
        // TextGrab's clean-up: specks and icon glyphs are dropped, side-by-side lines share a row, words go in reading order
        val lines = boxes.groupBy { it.line }.values.mapNotNull { ws ->
            val kept = ws.mapNotNull { w ->
                val t = w.text.trim()
                val conf = w.conf.takeIf { it > 0f }
                if (ReadingOrder.isNoise(t, conf)) null
                else (t to OcrBox(w.box.centerX(), w.box.centerY(), w.box.width(), w.box.height())) to (conf ?: 0.7f)
            }
            if (kept.isEmpty()) return@mapNotNull null
            val conf = kept.sumOf { it.second.toDouble() }.toFloat() / kept.size
            val words = kept.map { it.first }
            if (ReadingOrder.isIconRow(words, conf)) null else RawLine(words, conf)
        }
        val words = ReadingOrder.build(lines)
        if (words.isEmpty()) return null
        val regions = DetectedRegions(bmp.width, bmp.height, words.map { it.bounds })
        onRegions(regions)
        return InstantOcrScan(ImageWordSelection(bmp.width, bmp.height, words), regions, skewOf(boxes.groupBy { it.line }.values.map { ws -> ws.map { it.box.centerX() to it.box.centerY() } }))
    }

    /** The lean of the text: the slope through the word centres of each line with three or more words, the median of them all. */
    private fun skewOf(lines: List<List<Pair<Float, Float>>>): Float {
        val angles = lines.filter { it.size >= 3 }.mapNotNull { pts ->
            val mx = pts.sumOf { it.first.toDouble() } / pts.size; val my = pts.sumOf { it.second.toDouble() } / pts.size
            var num = 0.0; var den = 0.0
            pts.forEach { (x, y) -> num += (x - mx) * (y - my); den += (x - mx) * (x - mx) }
            if (den < 1.0) null else Math.toDegrees(kotlin.math.atan(num / den)).toFloat()
        }
        if (angles.size < 2) return 0f
        return angles.sorted()[angles.size / 2]
    }

    /** The picture turned by [deg] degrees around its centre (the corners that come in are black). */
    fun rotated(bmp: Bitmap, deg: Float): Bitmap {
        val m = android.graphics.Matrix().apply { postRotate(deg) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }
}

/**
 * Hands the capture-time scan (started by the accessibility service the moment the screenshot lands) to the overlay screen,
 * keyed by the exact [Bitmap] instance of the capture.
 */
internal object InstantOcrStore {
    class ScanState internal constructor(val bitmap: Bitmap, internal val langGeneration: Int) {
        @Volatile var regions: DetectedRegions? = null
        @Volatile var words: ImageWordSelection? = null
        @Volatile var done: Boolean = false
    }

    @Volatile private var current: ScanState? = null
    @Volatile private var generation: Int = 0

    fun beginScan(bitmap: Bitmap): ScanState = ScanState(bitmap, generation).also { current = it }
    fun invalidateScansForLanguageChange() { generation++ }
    fun stateFor(bitmap: Bitmap): ScanState? = current?.takeIf { it.bitmap === bitmap && it.langGeneration == generation }
    fun clear() { current = null }
}
