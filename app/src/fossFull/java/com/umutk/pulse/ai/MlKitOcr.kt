package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** ML Kit's bundled Latin text model, on the phone (the reader TextGrab uses): found by [Ocr] by name. */
@Keep
class MlKitOcr : OcrEngine {
    private val rec by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun read(c: Context, bmp: Bitmap): String? = suspendCancellableCoroutine { k ->
        runCatching {
            rec.process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener { if (k.isActive) k.resume(it.text.takeIf { t -> t.isNotBlank() }) }
                .addOnFailureListener { if (k.isActive) k.resume(null) }
        }.onFailure { if (k.isActive) k.resume(null) }
    }

    override fun warmUp() {
        runCatching {
            val b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
            rec.process(InputImage.fromBitmap(b, 0)).addOnCompleteListener { b.recycle() }
        }
    }

    override suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? = suspendCancellableCoroutine { k ->
        runCatching {
            rec.process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener { res ->
                    val out = ArrayList<OcrWordBox>()
                    var line = 0
                    res.textBlocks.forEach { b -> b.lines.forEach { l ->
                        l.elements.forEach { e -> e.boundingBox?.let { r -> out.add(OcrWordBox(e.text, android.graphics.RectF(r), line, e.confidence)) } }
                        line++
                    } }
                    if (k.isActive) k.resume(out.takeIf { it.isNotEmpty() })
                }
                .addOnFailureListener { if (k.isActive) k.resume(null) }
        }.onFailure { if (k.isActive) k.resume(null) }
    }
}
