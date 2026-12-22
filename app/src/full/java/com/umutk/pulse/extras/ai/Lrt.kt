/*
 * Pulse AI's LiteRT-LM runner. The way the engine and its conversation are opened, the accelerator order, the multimodal content
 * (TGA pictures, audio clips, then the text) and the cancel/close order follow Google AI Edge Gallery's LlmChatModelHelper
 * (https://github.com/google-ai-edge/gallery, Copyright 2025 Google LLC, Apache License 2.0). See THIRD_PARTY.md.
 */
// renderMessageIntoString and getTokenCount are marked experimental by the engine
@file:OptIn(com.google.ai.edge.litertlm.ExperimentalApi::class)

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

/**
 * The engine's two big native libraries (liblitertlm_jni.so, libLiteRt.so: about 7 MB packed) are not in the APK. They are downloaded once, on the
 * first use of a model, from Pulse's own release (litertlm-lib-0.20.1), checked by their SHA-256, then loaded by path (the same way as ML Kit's text library).
 */
private object LrtNative {
    private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/litertlm-lib-0.20.1/"
    // (file in the release, the name it is loaded as, SHA-256 of the unpacked library); libLiteRt first: the jni library needs it
    private val LIBS = listOf(
        Triple("litert-arm64-v8a.so.gz", "libLiteRt.so", "5ec8af1570c2e9e150e0489f3bcdd15e1398ffa73999c3daa2eb5959dd5e5e88"),
        Triple("litertlm-arm64-v8a.so.gz", "liblitertlm_jni.so", "eea384a7433931094053a2a7c62d53c074e5caf25a5036e41c94e37e50f8860b"),
    )
    @Volatile var ready = false
    @Volatile private var failedAt = 0L
    /** 0..1 while the libraries come in (for a screen that wants to show it), else -1. */
    @Volatile var progress = -1f

    private fun sha256(f: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n <= 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Null when the libraries are loaded, else why not. Blocking: the first time it downloads. */
    @Synchronized fun ensure(c: Context): String? {
        if (ready) return null
        // a build or an older install that still carries them in its own library folder needs nothing
        if (runCatching { System.loadLibrary("LiteRt"); System.loadLibrary("litertlm_jni") }.isSuccess) { ready = true; return null }
        if (android.os.Build.SUPPORTED_ABIS.none { it == "arm64-v8a" }) return "The AI engine needs a 64-bit phone"
        if (System.currentTimeMillis() - failedAt < 60_000L) return "The AI engine could not be downloaded. Check the connection and try again."
        val dir = File(c.filesDir, "litertlm").apply { mkdirs() }
        return runCatching {
            var i = 0
            for ((asset, name, sha) in LIBS) {
                val so = File(dir, name)
                if (!so.isFile || sha256(so) != sha) {
                    val tmp = File(dir, "lib.part")
                    val conn = java.net.URL(BASE + asset).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
                    try {
                        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                        val total = conn.contentLengthLong
                        var got = 0L
                        java.util.zip.GZIPInputStream(object : java.io.FilterInputStream(conn.inputStream.buffered()) {
                            override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) { got += it; if (total > 0) progress = (i + got.toFloat() / total) / LIBS.size } }
                        }).use { z -> tmp.outputStream().use { o -> z.copyTo(o) } }
                    } finally { conn.disconnect() }
                    if (sha256(tmp) != sha) { tmp.delete(); error("not the expected library") }
                    so.delete(); if (!tmp.renameTo(so)) { tmp.copyTo(so, true); tmp.delete() }
                }
                so.setReadOnly()
                i++
            }
            addLibraryDir(LrtNative::class.java.classLoader!!, dir)
            for ((_, name, _) in LIBS) System.load(File(dir, name).absolutePath)
            ready = true; progress = -1f
            null
        }.getOrElse { android.util.Log.w("Lrt", "engine libraries", it); failedAt = System.currentTimeMillis(); progress = -1f; "The AI engine could not be loaded: ${it.message}" }
    }

    /** Puts [dir] first in the class loader's library folders, so the engine's own System.loadLibrary finds the downloaded library. */
    private fun addLibraryDir(cl: ClassLoader, dir: File) {
        val plField = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }
        val pl = plField.get(cl)
        val cls = pl.javaClass
        val dirsF = cls.getDeclaredField("nativeLibraryDirectories").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") val dirs = (dirsF.get(pl) as List<File>).toMutableList()
        if (dirs.none { it == dir }) dirs.add(0, dir)
        dirsF.set(pl, dirs)
        val sysF = cls.getDeclaredField("systemNativeLibraryDirectories").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") val all = ArrayList(dirs).apply { addAll(sysF.get(pl) as List<File>) }
        val elements = if (android.os.Build.VERSION.SDK_INT >= 26) {
            cls.getDeclaredMethod("makePathElements", List::class.java).apply { isAccessible = true }.invoke(null, all)
        } else {
            cls.getDeclaredMethod("makePathElements", List::class.java, File::class.java, List::class.java).apply { isAccessible = true }.invoke(null, all, null, ArrayList<java.io.IOException>())
        }
        cls.getDeclaredField("nativeLibraryPathElements").apply { isAccessible = true }.set(pl, elements)
    }
}

/** Chat templates (Jinja) for the families of the list, used when the one inside a model file cannot read a message that is a list of parts. */
private object LrtTemplate {
    /** [user], [model] and [system] open a turn, the matching ends close it; a family with no system turn (null) reads the instructions before the first question. */
    private class Turns(val bos: Boolean, val user: String, val userEnd: String, val model: String, val modelEnd: String, val system: String?, val systemEnd: String = "",
        val image: String = "<image_soft_token>", val audio: String = "<audio_soft_token>")

    private fun q(s: String) = "'" + s.replace("\n", "\\n") + "'"

    private fun body(m: String, t: Turns) = "{%- if $m['content'] is string -%}{{ $m['content'] }}{%- else -%}{%- for item in $m['content'] -%}" +
        "{%- if item['type'] == 'image' -%}{{ ${q(t.image)} }}{%- elif item['type'] == 'audio' -%}{{ ${q(t.audio)} }}{%- elif item['type'] == 'text' -%}{{ item['text'] }}{%- endif -%}{%- endfor -%}{%- endif -%}"

    private fun jinja(t: Turns): String = buildString {
        if (t.bos) append("{{ bos_token }}")
        append("{%- for message in messages -%}{%- if message['role'] == 'system' -%}")
        if (t.system != null) append("{{ ${q(t.system)} }}" + body("message", t) + "{{ ${q(t.systemEnd)} }}")
        append("{%- elif message['role'] == 'assistant' or message['role'] == 'model' -%}{{ ${q(t.model)} }}" + body("message", t) + "{{ ${q(t.modelEnd)} }}")
        append("{%- else -%}{{ ${q(t.user)} }}")
        if (t.system == null) append("{%- if loop.index0 == 1 and messages[0]['role'] == 'system' -%}" + body("messages[0]", t) + "{{ '\\n\\n' }}{%- endif -%}")
        append(body("message", t) + "{{ ${q(t.userEnd)} }}{%- endif -%}{%- endfor -%}")
        append("{%- if add_generation_prompt -%}{{ ${q(t.model)} }}{%- endif -%}")
    }

    fun of(path: String): String {
        val n = path.substringAfterLast('/').lowercase()
        return jinja(when {
            "deepseek" in n -> Turns(true, "<｜User｜>", "", "<｜Assistant｜>", "<｜end▁of▁sentence｜>", "")
            "qwen" in n -> Turns(false, "<|im_start|>user\n", "<|im_end|>\n", "<|im_start|>assistant\n", "<|im_end|>\n", "<|im_start|>system\n", "<|im_end|>\n")
            "phi" in n -> Turns(false, "<|user|>", "<|end|>", "<|assistant|>", "<|end|>", "<|system|>", "<|end|>")
            "gemma-4" in n || "gemma4" in n -> Turns(true, "<|turn>user\n", "<turn|>\n", "<|turn>model\n", "<turn|>\n", "<|turn>system\n", "<turn|>\n", "<|image|>", "<|audio|>")
            else -> Turns(true, "<start_of_turn>user\n", "<end_of_turn>\n", "<start_of_turn>model\n", "<end_of_turn>\n", null)
        })
    }
}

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
        // the engine's libraries come first (downloaded once, the first time)
        LrtNative.ensure(c)?.let { return it }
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
        open = { template ->
            convo?.let { old -> runCatching { old.cancelProcess() }; runCatching { old.close() } }
            convo = null
            ownTemplate = template != null
            convo = runCatching {
                en.createConversation(ConversationConfig(
                    // the NPU builds sample on their own
                    samplerConfig = if (backend == "NPU") null else SamplerConfig(topK = topK, topP = topP, temperature = temperature),
                    systemInstruction = system.takeIf { it.isNotBlank() }?.let { Contents.of(listOf<Content>(Content.Text(it))) },
                    chatTemplate = template,
                ))
            }.getOrNull()
        }
        open?.invoke(null)
        // the chat template inside some model files joins the text with "+", as if a message were one string; the engine hands it a list of parts and every question
        // failed ("tried to use + operator on unsupported types string and sequence"). A trial rendering tells, and such a model gets Pulse's template of its family.
        if (convo == null || templateFails()) open?.invoke(LrtTemplate.of(loadedPath.orEmpty()))
        convo != null
    }

    private var open: ((String?) -> Unit)? = null
    /** The conversation runs on Pulse's own chat template, not on the model file's. */
    private var ownTemplate = false

    private fun aboutTemplate(t: Throwable): Boolean = t.message.orEmpty().let { "template" in it || "unsupported types" in it }

    private fun templateFails(): Boolean =
        runCatching { convo?.renderMessageIntoString(Message.user("Hi"), mapOf<String, Any>("enable_thinking" to false)) }.exceptionOrNull()?.let { aboutTemplate(it) } ?: false

    /** How many tokens the conversation holds now (its instructions, the questions and the answers). */
    fun tokens(): Int = runCatching { convo?.getTokenCount() ?: 0 }.getOrDefault(0)

    /** The answer to [text] (with [pictures] as JPEG/PNG bytes and [clips] as WAV audio), as it streams. */
    fun ask(text: String, pictures: List<ByteArray> = emptyList(), clips: List<ByteArray> = emptyList(), max: Int? = null): Flow<String> = callbackFlow {
        var cv = convo
        if (cv == null) { close(IllegalStateException("No model")); return@callbackFlow }
        val parts = mutableListOf<Content>()
        pictures.forEach { b -> BitmapFactory.decodeByteArray(b, 0, b.size)?.let { parts += Content.ImageBytes(tga(it)) } }
        clips.forEach { parts += Content.AudioBytes(it) }
        if (text.isNotBlank()) parts += Content.Text(text)
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val heard = object : MessageCallback {
            override fun onMessage(message: Message) { trySend(message.toString()) }
            override fun onDone() { finished.set(true); close() }
            override fun onError(throwable: Throwable) {
                finished.set(true)
                if (throwable is java.util.concurrent.CancellationException) close() else close(throwable)
            }
        }
        fun send(to: Conversation) = to.sendMessageAsync(Contents.of(parts), heard, mapOf<String, Any>("enable_thinking" to false), maxOutputToken = max)
        try { send(cv) } catch (e: Exception) {
            // the file's template failed on this message after all: the same question goes once more, on Pulse's template
            if (ownTemplate || !aboutTemplate(e)) throw e
            cv = synchronized(lock) { open?.invoke(LrtTemplate.of(loadedPath.orEmpty())); convo } ?: throw e
            send(cv)
        }
        val asked = cv
        // the chat stopped (Stop, a new question, the screen closed): the engine stops writing too
        awaitClose { if (!finished.get()) synchronized(lock) { runCatching { asked.cancelProcess() } } }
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
