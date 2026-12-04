package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap
import com.umutk.pulse.extras.ai.AiOcr

/** The FOSS build has no text-reading model of its own: Pulse AI's vision model (the full build, when one is chosen in the Models tab) reads the picture instead. */
object Ocr {
    suspend fun read(c: Context, bmp: Bitmap): String? = AiOcr.read(c, bmp)

    /** No word boxes without a text-reading model: Circle to Search reads the circled part with [read] instead. */
    @Suppress("UNUSED_PARAMETER")
    suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? = null

    /** Nothing to load ahead in the FOSS build. */
    fun warmUp() {}
}
