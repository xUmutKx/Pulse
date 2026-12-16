/*
 * Pulse AI's LiteRT-LM runner. The way the engine and its conversation are opened, the accelerator order, the multimodal content
 * (TGA pictures, audio clips, then the text) and the cancel/close order follow Google AI Edge Gallery's LlmChatModelHelper
 * (https://github.com/google-ai-edge/gallery, Copyright 2025 Google LLC, Apache License 2.0). See THIRD_PARTY.md.
 */
package com.umutk.pulse.extras.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** LiteRT-LM (".litertlm" models: Gemma 4, Gemma 3n…): one engine and one conversation at a time. */
object Lrt {
    const val available = true
    private var engine: Engine? = null
    private var convo: Conversation? = null
    private val lock = Any()
    /** The file that is loaded, and what it runs on ("GPU", "CPU" or "NPU"). */
    var loadedPath: String? = null; private set
    var backend: String = ""; private set
    var maxTokens: Int = 4096; private set
    var vision = false; private set
    var audio = false; private set

    private fun backendOf(c: Context, k: String): Backend = when (k) {
        "cpu" -> Backend.CPU()
        "npu" -> Backend.NPU(nativeLibraryDir = c.applicationInfo.nativeLibraryDir)
        else -> Backend.GPU()
    }

    /** The accelerators to try, in order: the one picked first, then the others down to the CPU (auto: GPU, then CPU; the NPU when picked). */
    fun order(pick: String): List<String> = when (pick) {
        "npu" -> listOf("npu", "gpu", "cpu")
        "cpu" -> listOf("cpu")
        "gpu" -> listOf("gpu", "cpu")
        else -> listOf("gpu", "cpu")
    }

    /** Opens [path] (the vision and audio parts too when asked). Returns null when it opened, else the last error. */
    fun load(c: Context, path: String, pick: String, wantVision: Boolean, wantAudio: Boolean, tokens: Int): String? = synchronized(lock) {
        if (loadedPath == path && engine != null && vision == wantVision && audio == wantAudio && maxTokens == tokens) return null
        closeLocked()
        val cache = File(c.cacheDir, "litertlm").apply { mkdirs() }.absolutePath
        var err: String? = null
        for (k in order(pick)) {
            // the picture part runs on the GPU when it can (it is much slower on the CPU); the audio part always on the CPU (as in the Gallery)
            val tries = if (wantVision && k != "cpu") listOf(true, false) else listOf(false)
            for (visionOnGpu in tries) {
                val e = runCatching {
                    Engine(EngineConfig(
                        modelPath = path,
                        backend = backendOf(c, k),
                        visionBackend = if (wantVision) (if (visionOnGpu) Backend.GPU() else Backend.CPU()) else null,
                        audioBackend = if (wantAudio) Backend.CPU() else null,
                        maxNumTokens = tokens,
                        cacheDir = cache,
                    )).also { it.initialize() }
                }
                val en = e.getOrNull()
                if (en != null) {
                    engine = en; loadedPath = path; backend = k.uppercase(); maxTokens = tokens; vision = wantVision; audio = wantAudio
                    return null
                }
                err = e.exceptionOrNull()?.message ?: e.exceptionOrNull()?.javaClass?.simpleName
            }
        }
        err ?: "LiteRT-LM"
    }

    /** A new conversation with [system] as its instructions (the engine stays loaded). */
    fun newChat(system: String, temperature: Double = 1.0, topK: Int = 64, topP: Double = .95): Boolean = synchronized(lock) {
        val en = engine ?: return false
        convo?.let { old -> runCatching { old.cancelProcess() }; runCatching { old.close() } }
        convo = null
        convo = runCatching {
            en.createConversation(ConversationConfig(
                // the NPU builds sample on their own
                samplerConfig = if (backend == "NPU") null else SamplerConfig(topK = topK, topP = topP, temperature = temperature),
                systemInstruction = system.takeIf { it.isNotBlank() }?.let { Contents.of(listOf<Content>(Content.Text(it))) },
            ))
        }.getOrNull()
        convo != null
    }

    /** How many tokens the conversation holds now (its instructions, the questions and the answers). */
    fun tokens(): Int = runCatching { convo?.getTokenCount() ?: 0 }.getOrDefault(0)

    /** The answer to [text] (with [pictures] as JPEG/PNG bytes and [clips] as WAV audio), as it streams. */
    fun ask(text: String, pictures: List<ByteArray> = emptyList(), clips: List<ByteArray> = emptyList(), max: Int? = null): Flow<String> = callbackFlow {
        val cv = convo
        if (cv == null) { close(IllegalStateException("No model")); return@callbackFlow }
        val parts = mutableListOf<Content>()
        pictures.forEach { b -> BitmapFactory.decodeByteArray(b, 0, b.size)?.let { parts += Content.ImageBytes(tga(it)) } }
        clips.forEach { parts += Content.AudioBytes(it) }
        if (text.isNotBlank()) parts += Content.Text(text)
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        cv.sendMessageAsync(Contents.of(parts), object : MessageCallback {
            override fun onMessage(message: Message) { trySend(message.toString()) }
            override fun onDone() { finished.set(true); close() }
            override fun onError(throwable: Throwable) {
                finished.set(true)
                if (throwable is java.util.concurrent.CancellationException) close() else close(throwable)
            }
        }, mapOf<String, Any>("enable_thinking" to false), maxOutputToken = max)
        // the chat stopped (Stop, a new question, the screen closed): the engine stops writing too
        awaitClose { if (!finished.get()) synchronized(lock) { runCatching { cv.cancelProcess() } } }
    }

    fun stop() = synchronized(lock) { runCatching { convo?.cancelProcess() }; Unit }

    private fun closeLocked() {
        convo?.let { runCatching { it.cancelProcess() }; runCatching { it.close() } }
        convo = null
        engine?.let { runCatching { it.close() } }
        engine = null; loadedPath = null; backend = ""; vision = false; audio = false
    }

    fun close() = synchronized(lock) { closeLocked() }

    /** A picture as uncompressed 32-bit TGA, the form the Gallery hands to LiteRT-LM (Google AI Edge Gallery, ImageUtils.encodeTga). */
    private fun tga(src: Bitmap): ByteArray {
        // big photos are brought down first: the vision encoder sees a few hundred pixels a side anyway
        val k = (1024f / maxOf(src.width, src.height)).coerceAtMost(1f)
        val b = if (k < 1f) Bitmap.createScaledBitmap(src, (src.width * k).toInt().coerceAtLeast(1), (src.height * k).toInt().coerceAtLeast(1), true) else src
        val w = b.width; val h = b.height
        val px = IntArray(w * h)
        val soft = if (b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) else b
        soft.getPixels(px, 0, w, 0, 0, w, h)
        val out = ByteArray(20 + w * h * 4)
        out[0] = 2; out[2] = 2
        out[12] = (w and 0xFF).toByte(); out[13] = ((w shr 8) and 0xFF).toByte()
        out[14] = (h and 0xFF).toByte(); out[15] = ((h shr 8) and 0xFF).toByte()
        out[16] = 32; out[17] = 0x28
        val buf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        buf.position(20); buf.asIntBuffer().put(px)
        return out
    }
}
