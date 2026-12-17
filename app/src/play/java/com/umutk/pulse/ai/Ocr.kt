package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.umutk.pulse.extras.ai.AiOcr
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Reads the text of a picture on the phone: ML Kit's bundled Latin model (the Play build), else Pulse AI's vision model when one is chosen. Nothing is sent anywhere. */
object Ocr {
    // made on first use and closed again by [release], so an idle Circle to Search does not keep the model in memory
    @Volatile private var client: com.google.mlkit.vision.text.TextRecognizer? = null
    private val rec: com.google.mlkit.vision.text.TextRecognizer
        @Synchronized get() = client ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also { client = it }

    private val busy = java.util.concurrent.atomic.AtomicInteger(0)
    /** Not while a read is running (a closed recognizer fails it). */
    @Synchronized fun release() { if (busy.get() > 0) return; client?.let { runCatching { it.close() } }; client = null }

    suspend fun read(c: Context, bmp: Bitmap): String? {
        val kit = suspendCancellableCoroutine<String?> { k ->
            runCatching {
                busy.incrementAndGet()
                rec.process(InputImage.fromBitmap(bmp, 0))
                    .addOnCompleteListener { busy.decrementAndGet() }
                    .addOnSuccessListener { if (k.isActive) k.resume(it.text.takeIf { t -> t.isNotBlank() }) }
                    .addOnFailureListener { if (k.isActive) k.resume(null) }
            }.onFailure { if (k.isActive) k.resume(null) }
        }
        return kit ?: AiOcr.read(c, bmp)
    }

    /** Loads the text model ahead of the first capture (a tiny blank picture), so Circle to Search's words appear at once. */
    fun warmUp() {
        runCatching {
            val b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
            rec.process(InputImage.fromBitmap(b, 0)).addOnCompleteListener { b.recycle() }
        }
    }

    /** The words of a picture with their boxes (picture pixels), line by line: Circle to Search's tappable text. Null when nothing could be read. */
    suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? = suspendCancellableCoroutine { k ->
        runCatching {
            busy.incrementAndGet()
            rec.process(InputImage.fromBitmap(bmp, 0))
                .addOnCompleteListener { busy.decrementAndGet() }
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
