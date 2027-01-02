package com.umutk.pulse.extras.ai

import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import android.content.Context
import android.os.ParcelFileDescriptor
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import com.arm.aichat.isModelLoaded
import com.umutk.pulse.tr
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The chat model in use (llama.cpp through llama.cpp's own Android JNI). One model and one conversation at a time. */
object AiEngine {
    private var held: ParcelFileDescriptor? = null
    var loadedId: String? = null; private set
    /** The loaded model can see pictures (its vision part is in). */
    var vision = false; private set
    /** The loaded model runs on LiteRT-LM (Gemma 4 and the other Gallery models), not on llama.cpp. */
    var onLrt = false; private set
    /** Why the last model did not open (shown in the chat). */
    var lastError: String? = null; private set
    /** What the model runs on, for the chat's header: "GPU", "CPU", "NPU" (LiteRT-LM) or "" (llama.cpp, the CPU). */
    val runsOn: String get() = if (onLrt) Lrt.backend else ""
    private val lock = Mutex()
    private val answering = java.util.concurrent.atomic.AtomicInteger()
    private fun <T> Flow<T>.counted(): Flow<T> = onStart { answering.incrementAndGet() }.onCompletion { answering.decrementAndGet() }

    /** A loaded model holds hundreds of megabytes to gigabytes: a while after Pulse leaves the screen it is closed (the next question opens it again). */
    fun rest() {
        if (answering.get() > 0 || !lock.tryLock()) return
        try {
            if (onLrt) { Lrt.close(); onLrt = false; loadedId = null }
            else if (loadedId != null) runCatching { llama?.let { if (it.state.value.isModelLoaded) it.cleanUp() }; loadedId = null; vision = false }
        } finally { lock.unlock() }
    }

    private var llama: InferenceEngine? = null
    fun engine(c: Context): InferenceEngine = AiChat.getInferenceEngine(c.applicationContext).also { llama = it }

    /** The chat model picked in the Models tab, as a model (its files), or null when none is there. */
    fun chosenModel(c: Context): AiModel? = chosenId(c)?.let { id -> Store.known(c, "chat").firstOrNull { it.id == id } }

    /** The model picked in the Models tab (or a file picked by hand): its id and path, or null when none is there. */
    fun chosenPath(c: Context): Pair<String, String>? {
        val all = Store.known(c, "chat")
        val id = Store.active(c, "chat") ?: Device.recommended(c, all.filter { Store.has(c, it) })?.id ?: return null
        if (id == "custom") { val u = Store.customUri(c, "chat") ?: return null; return Store.openUri(c, u) { keep(it) }?.let { id to it } }
        val m = all.firstOrNull { it.id == id && Store.has(c, it) } ?: all.firstOrNull { Store.has(c, it) } ?: return null
        return Store.openPath(c, m) { keep(it) }?.let { m.id to it }
    }

    /** The id of the chosen chat model, without opening its file. */
    fun chosenId(c: Context): String? {
        val all = Store.known(c, "chat")
        val id = Store.active(c, "chat") ?: Device.recommended(c, all.filter { Store.has(c, it) })?.id ?: return null
        if (id == "custom") return Store.customUri(c, "chat")?.let { "custom" }
        return (all.firstOrNull { it.id == id && Store.has(c, it) } ?: all.firstOrNull { Store.has(c, it) })?.id
    }

    private fun keep(p: ParcelFileDescriptor) { held?.let { runCatching { it.close() } }; held = p }

    /** The model a vision question should use: [chosenModel] when it can see, else a vision model already on the phone (null when there is none). */
    fun visionModel(c: Context): AiModel? {
        chosenModel(c)?.takeIf { it.sees && Store.has(c, it) }?.let { return it }
        Store.known(c, "chat").firstOrNull { it.seesItself && Store.has(c, it) }?.let { return it }
        return Store.known(c, "chat").firstOrNull { it.projector != null && Store.has(c, it) && Store.projectorFile(it.projector).isFile }
    }

    /** The name of the model in use (or about to be used), as the Models page shows it. */
    fun modelName(c: Context): String? = (loadedId ?: chosenId(c))?.let { id -> Store.known(c, "chat").firstOrNull { it.id == id }?.name }

    /**
     * Starts a new conversation with [system] as its instructions. The model stays loaded when it is the same one: only the conversation is
     * forgotten (loading a model takes seconds, forgetting a chat a moment). [use] picks a model other than the chosen one (a vision model
     * for a picture).
     */
    suspend fun start(c: Context, system: String, use: AiModel? = null): Boolean = lock.withLock {
        if (!aiSupported) return false
        lastError = null
        val want = use?.id ?: chosenId(c) ?: return false
        val model = use ?: Store.known(c, "chat").firstOrNull { it.id == want }
        // a LiteRT-LM model: llama.cpp lets go of its model first (two big models at once do not fit), then LiteRT-LM opens it on the GPU (else the CPU)
        if (model != null && model.litert) {
            if (!Lrt.available) { lastError = tr("LiteRT-LM is not in this build", "LiteRT-LM bu sürümde yok"); return false }
            if (!onLrt) runCatching { val e0 = engine(c); if (e0.state.value.isModelLoaded) e0.cleanUp() }
            val path = Store.openPath(c, model) { keep(it) } ?: return false
            val err = Lrt.load(c, path, Store.accel(c), model.sees, model.hears, Store.contextFor(c, model))
            if (err != null) { lastError = err; onLrt = false; loadedId = null; return false }
            if (!Lrt.newChat(system, AiTune.temperature(c).takeIf { it >= 0f }?.toDouble() ?: 1.0, AiTune.topK(c).takeIf { it > 0 } ?: 64, AiTune.topP(c).takeIf { it >= 0f }?.toDouble() ?: .95)) { lastError = "LiteRT-LM"; return false }
            onLrt = true; loadedId = model.id; vision = model.sees
            return true
        }
        if (onLrt) { Lrt.close(); onLrt = false; loadedId = null }
        val e = engine(c)
        e.state.first { it !is InferenceEngine.State.Uninitialized && it !is InferenceEngine.State.Initializing }
        if (want == loadedId && e.state.value is InferenceEngine.State.ModelReady && system.isNotBlank() &&
            runCatching { e.restartConversation(system) }.isSuccess) return true
        if (e.state.value.isModelLoaded || e.state.value is InferenceEngine.State.Error) runCatching { e.cleanUp() }
        loadedId = null; vision = false
        val (id, path) = (if (use != null) Store.openPath(c, use) { keep(it) }?.let { use.id to it } else chosenPath(c)) ?: return false
        e.loadModel(path)
        loadedId = id
        // a vision model: its vision part goes in right after the model (only when its file is there)
        val llamaModel = use ?: chosenModel(c)
        vision = llamaModel?.projector?.let { p -> Store.projectorFile(p).isFile && runCatching { e.loadProjector(Store.projectorFile(p).path) }.getOrDefault(false) } ?: false
        if (system.isNotBlank()) e.setSystemPrompt(system)
        true
    }

    private fun loadedName(c: Context): String = loadedId?.let { id -> Store.known(c, "chat").firstOrNull { it.id == id }?.let { it.name + " " + it.file } } ?: ""

    /** The question as the model gets it: a Qwen 3 that would think gets its "/no_think" switch unless [think]. */
    private fun question(c: Context, text: String, think: Boolean): String =
        if (!think && canSkipThinking(loadedName(c))) "$text /no_think" else text

    /**
     * The answer to [text] as it streams. Without [think] a reasoning model is told not to think (when it can be told). With [raw] the stream
     * is the model's own, thinking included (the chat shows it folded); without it whatever the model thinks never reaches the caller.
     */
    fun ask(c: Context, text: String, max: Int = 2048, think: Boolean = false, raw: Boolean = think): Flow<String> =
        (if (onLrt) Lrt.ask(text, max = max) else engine(c).sendUserPrompt(question(c, text, think), max)).let { if (raw) it else answerOnly(it) }.counted()

    /** A question with pictures (JPEG/PNG bytes: a photo or a video's frames) and audio clips (WAV): LiteRT-LM models only. */
    fun askMedia(c: Context, text: String, pictures: List<ByteArray>, clips: List<ByteArray>, max: Int = 4096): Flow<String> =
        if (onLrt) answerOnly(Lrt.ask(text, pictures.filter { Lrt.vision }, clips.filter { Lrt.audio }, max)).counted() else ask(c, text, max)

    /** The loaded model hears audio clips. */
    val hears: Boolean get() = onLrt && Lrt.audio

    /** How full the conversation is, 0..1 (LiteRT-LM counts its tokens; for llama.cpp [chars] of text are guessed at about 3.5 a token in 4096). */
    fun fullness(chars: Int): Float = if (onLrt) Lrt.tokens().toFloat() / Lrt.maxTokens.coerceAtLeast(1) else chars / 3.5f / 4096f

    /** The longest answer worth asking for: long enough for a whole file of code. */
    fun answerRoom(c: Context): Int = AiTune.answer(c).takeIf { it > 0 }?.let { if (onLrt) it.coerceAtMost(Lrt.maxTokens) else it }
        ?: if (onLrt) (Lrt.maxTokens / 2).coerceIn(1024, 8192) else 2048

    /** A question about a picture (JPEG bytes): only for a model that can see (see [vision]). */
    fun askPicture(c: Context, text: String, picture: ByteArray, max: Int = 2048, think: Boolean = false, raw: Boolean = think): Flow<String> =
        (if (onLrt) Lrt.ask(text, listOf(picture), max = max) else engine(c).sendUserPromptWithImage(question(c, text, think), picture, max)).let { if (raw) it else answerOnly(it) }.counted()

    /** One answer to one question in a fresh conversation (the text tools): the answer only, never the thinking. */
    suspend fun once(c: Context, system: String, text: String, max: Int = 512): String? {
        if (!start(c, system)) return null
        val sb = StringBuilder()
        ask(c, text, max).collect { sb.append(it) }
        return stripThinking(sb.toString()).trim()
    }

    /** The keyboard's AI fix: spelling, typos, punctuation, capitals and the Turkish letters mended, nothing else changed. */
    suspend fun fix(c: Context, text: String): String? = once(c,
        "You correct text. Fix spelling, typos, punctuation, capital letters and Turkish characters (ı ş ğ ü ö ç) in the user's message. " +
            "Keep its language, words, meaning and tone. Reply with the corrected text only, no quotes, no notes.", text.take(4000), (text.length / 2 + 64).coerceAtMost(1024))
}

/** What the person told Pulse AI to remember about them (the idea of Pumpkin's memory): every chat starts knowing it. Kept on the phone, editable. */
object AiMemory {
    private fun sp(c: Context) = c.getSharedPreferences("ai_memory", Context.MODE_PRIVATE)
    fun facts(c: Context): List<String> = sp(c).getString("facts", "").orEmpty().split('\n').filter { it.isNotBlank() }
    fun set(c: Context, list: List<String>) { sp(c).edit().putString("facts", list.filter { it.isNotBlank() }.joinToString("\n")).apply() }
    fun on(c: Context) = sp(c).getBoolean("on", true)
    fun setOn(c: Context, v: Boolean) { sp(c).edit().putBoolean("on", v).apply() }
}

/** The instructions a chat starts with: the base one, the person's own, which model it is, how to lay out an answer, and what Pulse AI remembers. */
fun systemPrompt(c: Context, model: String? = AiEngine.modelName(c)): String {
    val base = c.getSharedPreferences("ai_chat", Context.MODE_PRIVATE).getString("system", null)
        ?: tr("You are Pulse AI, a helpful assistant running offline on this phone. Answer in the user's language, clearly and briefly.",
            "Sen Pulse AI'sın, bu telefonda çevrimdışı çalışan yardımcı bir asistansın. Kullanıcının dilinde, açık ve kısa yanıt ver.")
    // "Pulse AI" is the app's name for the assistant, not a model: asked which model it is, it names the real one
    val who = model?.let {
        tr("Pulse AI is the name of the app. The language model you run on is $it; when asked which model you are, say that.",
            "Pulse AI uygulamanın adıdır. Çalıştığın dil modeli $it; hangi model olduğun sorulursa bunu söyle.")
    }
    val layout = tr("Format answers in Markdown: code in ``` blocks with the language name, steps as a numbered list, other lists with -, headings with ##.",
        "Yanıtları Markdown ile biçimlendir: kodu dil adıyla ``` blokları içine yaz, adımları numaralı liste, diğer listeleri - ile, başlıkları ## ile yaz.")
    val mem = if (AiMemory.on(c)) AiMemory.facts(c) else emptyList()
    return listOfNotNull(base, who, layout,
        mem.takeIf { it.isNotEmpty() }?.let { tr("What you know about the user:", "Kullanıcı hakkında bildiklerin:") + "\n" + it.joinToString("\n") { f -> "- $f" } }
    ).joinToString("\n\n")
}
