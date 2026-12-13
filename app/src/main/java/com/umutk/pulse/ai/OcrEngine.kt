package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap

/** A text reader a build can bring along (the full build: ML Kit's bundled Latin model, as TextGrab uses), found by name so other builds need none. */
interface OcrEngine {
    suspend fun read(c: Context, bmp: Bitmap): String?
    suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>?
    fun warmUp()
    /** Frees the loaded text model (it holds tens of MB of native memory); the next read loads it again. */
    fun release() {}
}
