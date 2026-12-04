package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap
import com.umutk.pulse.extras.ai.AiOcr

/**
 * The FOSS builds: the full one brings ML Kit's bundled text model (the fast reader TextGrab uses, nothing sent anywhere) as [OcrEngine];
 * lite and mini have none, and Pulse AI's vision model reads the picture instead.
 */
object Ocr {
    private val engine: OcrEngine? by lazy {
        runCatching { Class.forName("com.umutk.pulse.ai.MlKitOcr").getDeclaredConstructor().newInstance() as OcrEngine }.getOrNull()
    }

    suspend fun read(c: Context, bmp: Bitmap): String? = engine?.read(c, bmp) ?: AiOcr.read(c, bmp)

    /** Word boxes for Circle to Search's tappable text; null without a text model. */
    suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? = engine?.words(c, bmp)

    fun warmUp() { engine?.warmUp() }
}
