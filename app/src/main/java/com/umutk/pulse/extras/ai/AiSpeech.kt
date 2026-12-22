package com.umutk.pulse.extras.ai

import android.content.Context
import android.net.Uri
import com.umutk.pulse.ai.stt.AudioDecode
import com.umutk.pulse.ai.stt.Segment
import com.umutk.pulse.ai.stt.toLrc
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Speech to text with the Pulse AI model that hears (Gemma 4 / Gemma 3n on LiteRT-LM, Google's engine): a song becomes timed lyrics (LRC),
 * a dictation becomes text. One engine for chat and speech (the separate whisper.cpp engine was taken out to keep the app small).
 */
object Transcriber {
    /** The Whisper model on the phone (the bigger one when both are there), or null. */
    fun whisperModel(c: Context): AiModel? = if (!aiSupported || !com.umutk.pulse.ai.stt.Whisper.available) null else Store.known(c, "speech").filter { Store.has(c, it) }.maxByOrNull { it.bytes }

    /** Something on the phone can write down a dictation: Whisper, else a model that hears. */
    fun dictates(c: Context): Boolean = whisperModel(c) != null || ready(c)

    /** A dictation (16 kHz mono floats) in [lang] ("tr", "en"…) as text, or null without a model. */
    suspend fun dictation(c: Context, pcm: FloatArray, lang: String): String? {
        val m = whisperModel(c) ?: return text(c, pcm)
        return withContext(Dispatchers.Default) {
            runCatching { com.umutk.pulse.ai.stt.Whisper.open(Store.fileOf(m).path).use { w -> w.transcribe(pcm, lang).joinToString(" ") { it.text.trim() }.trim() } }.getOrNull()
        }
    }

    /** The model that listens: the chat model when it hears, else the smallest hearing model on the phone. */
    fun hearingModel(c: Context): AiModel? =
        AiEngine.chosenModel(c)?.takeIf { it.hears && Store.has(c, it) } ?: Store.known(c, "chat").filter { it.hears && Store.has(c, it) }.minByOrNull { it.bytes }

    /** A model that hears is on the phone. */
    fun ready(c: Context): Boolean = aiSupported && Lrt.available && hearingModel(c) != null

    /** Set by [stop]: the song being listened to is left at once. */
    @Volatile private var stopped = false

    private const val SYSTEM = "You transcribe audio. Write exactly the words that are spoken or sung, in their own language, one line per sung or spoken line. No comments, no translation, no timestamps."

    /** 16 kHz mono floats as a WAV file (16-bit PCM), what the model's audio part reads. */
    fun wav(pcm: FloatArray): ByteArray {
        val n = pcm.size; val out = java.io.ByteArrayOutputStream(44 + n * 2)
        val b = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + n * 2).put("WAVE".toByteArray()).put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(16000).putInt(32000).putShort(2).putShort(16).put("data".toByteArray()).putInt(n * 2)
        out.write(b.array())
        val d = java.nio.ByteBuffer.allocate(n * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (v in pcm) d.putShort((v.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
        out.write(d.array()); return out.toByteArray()
    }

    /** What the model hears in one clip (at most 30 seconds), as text; "" when nothing. */
    private suspend fun hear(c: Context, pcm: FloatArray, hint: String?): String {
        val ask = "Transcribe this audio." + (hint?.let { " It is \"$it\"." } ?: "")
        val sb = StringBuilder()
        AiEngine.askMedia(c, ask, emptyList(), listOf(wav(pcm)), 1024).collect { if (stopped) throw Stopped(); sb.append(it) }
        return sb.toString().trim()
    }

    /** A dictation (16 kHz mono floats) as text, or null without a model. */
    suspend fun text(c: Context, pcm: FloatArray): String? = withContext(Dispatchers.Default) {
        val m = hearingModel(c) ?: return@withContext null
        if (!AiEngine.start(c, SYSTEM, m)) return@withContext null
        stopped = false
        try {
            val parts = ArrayList<String>(); var i = 0; val step = 16000 * CLIP_SEC
            while (i < pcm.size) { parts += hear(c, pcm.copyOfRange(i, minOf(pcm.size, i + step)), null).replace('\n', ' '); i += step }
            parts.joinToString(" ").trim()
        } catch (e: Exception) { null }
    }

    /**
     * [stage] gets the step and 0..1 while it works. Returns the LRC text, or null without a model or when stopped. The song is read in clips
     * of 30 seconds; each line the model writes gets a time spread over its clip.
     */
    suspend fun lrc(c: Context, audio: Uri, lang: String, title: String?, artist: String?, stage: (String, Float) -> Unit, onLines: (String) -> Unit = {}): String? = withContext(Dispatchers.Default) {
        if (!ready(c)) return@withContext null
        stopped = false
        try {
            stage(tr("Loading the model", "Model yükleniyor"), 0f)
            val m = hearingModel(c) ?: return@withContext null
            if (!AiEngine.start(c, SYSTEM, m)) return@withContext null
            val hint = listOfNotNull(title, artist).filter { it.isNotBlank() }.joinToString(" - ").ifEmpty { null }
            val segs = ArrayList<Segment>()
            var offsetMs = 0L
            doneChunks = 0; totalChunks = 1
            AudioDecode.pcm16kChunks(c, audio, CLIP_SEC, { }, { ms -> totalChunks = kotlin.math.ceil(ms / (CLIP_SEC * 1000.0)).toInt().coerceAtLeast(1) }) { chunk ->
                if (stopped) throw Stopped()
                stage(LISTENING, progress())
                val lines = kotlinx.coroutines.runBlocking { hear(c, chunk, hint) }.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val len = chunk.size * 1000L / 16000
                lines.forEachIndexed { i, t -> val a = offsetMs + len * i / lines.size; segs += Segment(a, a + len / lines.size, t) }
                offsetMs += len
                doneChunks++
                onLines(toLrc(segs, title, artist))
            }
            if (stopped) null else toLrc(segs, title, artist)
        } catch (e: Stopped) { null }
    }

    private class Stopped : Exception("stopped")

    val LISTENING get() = tr("Listening", "Dinleniyor")
    private const val CLIP_SEC = 30
    @Volatile private var doneChunks = 0
    @Volatile private var totalChunks = 1
    /** 0..1 of the whole song. */
    fun progress(): Float = (doneChunks.toFloat() / totalChunks).coerceIn(0f, 1f)
    fun stop() { stopped = true; runCatching { Lrt.stop() } }
}
