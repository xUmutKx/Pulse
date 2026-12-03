/*
 *  Copyright (C) 2025 AKS-Labs (original author); Pulse port.
 *  GNU General Public License v3 or later.
 */

package com.umutk.pulse.extras.cts.utils

import android.content.Context
import android.graphics.Bitmap
import com.umutk.pulse.ai.Ocr
import com.umutk.pulse.extras.cts.ocr.DetectedRegions
import com.umutk.pulse.extras.cts.ocr.ImageWordSelection
import com.umutk.pulse.extras.cts.ocr.OcrBox
import com.umutk.pulse.extras.cts.ocr.OcrWord

/** A completed instant-OCR scan over a screenshot. */
internal data class InstantOcrScan(
    val words: ImageWordSelection,
    val regions: DetectedRegions?,
)

/**
 * Reads the words of a capture with the phone's own text reading (Pulse's Ocr: ML Kit in the Play build). The FOSS build has
 * no word boxes: null, and the screen keeps circle drawing only (Copy text still reads the circled part).
 */
internal object InstantOcrScanner {
    suspend fun scan(
        context: Context,
        bmp: Bitmap,
        onRegions: (DetectedRegions) -> Unit = {},
    ): InstantOcrScan? {
        val boxes = runCatching { Ocr.words(context.applicationContext, bmp) }.getOrNull() ?: return null
        val words = boxes.map { w ->
            OcrWord(w.text, OcrBox(w.box.centerX(), w.box.centerY(), w.box.width(), w.box.height()), w.line)
        }
        val regions = DetectedRegions(bmp.width, bmp.height, words.map { it.bounds })
        onRegions(regions)
        return InstantOcrScan(ImageWordSelection(bmp.width, bmp.height, words), regions)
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
