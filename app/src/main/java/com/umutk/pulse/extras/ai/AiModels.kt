package com.umutk.pulse.extras.ai

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.launch
import android.os.Environment
import android.os.ParcelFileDescriptor
import java.io.File
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL


/** A model that can be downloaded: a chat model (GGUF, llama.cpp) or a speech model (ggml, whisper.cpp). */
class AiModel(
    val id: String, val kind: String, val name: String, val file: String, val url: String, val bytes: Long,
    val license: String, val uncensored: Boolean = false, val note: String = "",
    /** A file found on the phone or from a search: its path or URI, not in the catalog. */
    val path: String? = null,
    /** A vision model: the file that lets it see pictures (llama.cpp's mmproj), downloaded with the model. */
    val projector: Projector? = null,
    /** A LiteRT-LM model (Gemma 4, Gemma 3n): it sees pictures / hears audio by itself, without a projector file. */
    val seesItself: Boolean = false, val hears: Boolean = false,
    /** The context it can hold (LiteRT-LM models), in tokens. */
    val context: Int = 0,
) {
    /** Runs on LiteRT-LM (the engine of Google AI Edge Gallery), not on llama.cpp. */
    val litert: Boolean get() = file.endsWith(".litertlm", true)
    /** Can be asked about a picture. */
    val sees: Boolean get() = projector != null || seesItself
}

/** The vision part of a vision model: its file, where it comes from and its size. */
class Projector(val file: String, val url: String, val bytes: Long)

private fun hf(repo: String, file: String) = "https://huggingface.co/$repo/resolve/main/$file"
/** A file at a fixed commit of its repo (the way Google AI Edge Gallery pins its models). */
private fun hfAt(repo: String, commit: String, file: String) = "https://huggingface.co/$repo/resolve/$commit/$file?download=true"

/**
 * The LiteRT-LM models of Google AI Edge Gallery's list (model_allowlist 1.0.24): ready for Android, quantized by Google, GPU by default.
 * Gemma 4 E2B / E4B see pictures and video frames, hear audio and hold 32K tokens.
 */
val LITERT_MODELS = listOf(
    AiModel("gemma4-e2b-lrt", "chat", "Gemma 4 E2B", "gemma-4-E2B-it.litertlm", hfAt("litert-community/gemma-4-E2B-it-litert-lm", "6e5c4f1e395deb959c494953478fa5cec4b8008f", "gemma-4-E2B-it.litertlm"), 2_588_147_712, "Gemma 4 (Apache 2.0)",
        note = "Sees, hears, 32K context · LiteRT-LM", seesItself = true, hears = true, context = 32000),
    AiModel("gemma4-e4b-lrt", "chat", "Gemma 4 E4B", "gemma-4-E4B-it.litertlm", hfAt("litert-community/gemma-4-E4B-it-litert-lm", "28299f30ee4d43294517a4ac93abd6163412f07f", "gemma-4-E4B-it.litertlm"), 3_659_530_240, "Gemma 4 (Apache 2.0)",
        note = "Best answers, 12 GB phones · LiteRT-LM", seesItself = true, hears = true, context = 32000),
    AiModel("gemma3n-e2b-lrt", "chat", "Gemma 3n E2B", "gemma-3n-E2B-it-int4.litertlm", hfAt("google/gemma-3n-E2B-it-litert-lm", "ba9ca88da013b537b6ed38108be609b8db1c3a16", "gemma-3n-E2B-it-int4.litertlm"), 3_655_827_456, "Gemma terms (Hugging Face sign-in)",
        note = "Sees, hears · LiteRT-LM", seesItself = true, hears = true, context = 4096),
    AiModel("gemma3n-e4b-lrt", "chat", "Gemma 3n E4B", "gemma-3n-E4B-it-int4.litertlm", hfAt("google/gemma-3n-E4B-it-litert-lm", "297ed75955702dec3503e00c2c2ecbbf475300bc", "gemma-3n-E4B-it-int4.litertlm"), 4_919_541_760, "Gemma terms (Hugging Face sign-in)",
        note = "Sees, hears · LiteRT-LM", seesItself = true, hears = true, context = 4096),
    AiModel("gemma3-1b-lrt", "chat", "Gemma 3 1B (LiteRT)", "gemma3-1b-it-int4.litertlm", hfAt("litert-community/Gemma3-1B-IT", "42d538a932e8d5b12e6b3b455f5572560bd60b2c", "gemma3-1b-it-int4.litertlm"), 584_417_280, "Gemma terms",
        note = "Small, quick on the GPU · LiteRT-LM", context = 1024),
)

/** The catalog: small to large. Uncensored ones are "abliterated" builds (the refusal direction removed from the weights). */
val CHAT_MODELS = LITERT_MODELS + listOf(
    AiModel("qwen25-05b", "chat", "Qwen 2.5 0.5B", "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf", hf("bartowski/Qwen2.5-0.5B-Instruct-GGUF", "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf"), 397_808_192, "Apache 2.0",
        note = "Very small, quick on any phone"),
    AiModel("gemma3-1b", "chat", "Gemma 3 1B", "google_gemma-3-1b-it-Q4_K_M.gguf", hf("bartowski/google_gemma-3-1b-it-GGUF", "google_gemma-3-1b-it-Q4_K_M.gguf"), 806_058_496, "Gemma terms"),
    AiModel("gemma3-1b-abl", "chat", "Gemma 3 1B abliterated", "gemma-3-1b-it-abliterated.q4_k_m.gguf", hf("mlabonne/gemma-3-1b-it-abliterated-GGUF", "gemma-3-1b-it-abliterated.q4_k_m.gguf"), 806_057_920, "Gemma terms", uncensored = true),
    AiModel("llama32-1b", "chat", "Llama 3.2 1B", "Llama-3.2-1B-Instruct-Q4_K_M.gguf", hf("bartowski/Llama-3.2-1B-Instruct-GGUF", "Llama-3.2-1B-Instruct-Q4_K_M.gguf"), 807_694_464, "Llama 3.2 Community License"),
    AiModel("qwen3-17b", "chat", "Qwen 3 1.7B", "Qwen_Qwen3-1.7B-Q4_K_M.gguf", hf("bartowski/Qwen_Qwen3-1.7B-GGUF", "Qwen_Qwen3-1.7B-Q4_K_M.gguf"), 1_282_439_584, "Apache 2.0",
        note = "Good Turkish for its size"),
    AiModel("llama32-3b", "chat", "Llama 3.2 3B", "Llama-3.2-3B-Instruct-Q4_K_M.gguf", hf("bartowski/Llama-3.2-3B-Instruct-GGUF", "Llama-3.2-3B-Instruct-Q4_K_M.gguf"), 2_019_377_696, "Llama 3.2 Community License"),
    AiModel("llama32-3b-abl", "chat", "Llama 3.2 3B abliterated", "Llama-3.2-3B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Llama-3.2-3B-Instruct-abliterated-GGUF", "Llama-3.2-3B-Instruct-abliterated.Q4_K_M.gguf"), 2_241_004_512, "Llama 3.2 Community License", uncensored = true),
    AiModel("gemma3-4b", "chat", "Gemma 3 4B", "google_gemma-3-4b-it-Q4_K_M.gguf", hf("bartowski/google_gemma-3-4b-it-GGUF", "google_gemma-3-4b-it-Q4_K_M.gguf"), 2_489_758_112, "Gemma terms",
        note = "Best Turkish of the 4B ones"),
    AiModel("gemma3-4b-abl", "chat", "Gemma 3 4B abliterated", "gemma-3-4b-it-abliterated.q4_k_m.gguf", hf("mlabonne/gemma-3-4b-it-abliterated-GGUF", "gemma-3-4b-it-abliterated.q4_k_m.gguf"), 2_489_894_016, "Gemma terms", uncensored = true),
    AiModel("qwen3-4b", "chat", "Qwen 3 4B", "Qwen_Qwen3-4B-Q4_K_M.gguf", hf("bartowski/Qwen_Qwen3-4B-GGUF", "Qwen_Qwen3-4B-Q4_K_M.gguf"), 2_497_280_960, "Apache 2.0"),
    AiModel("qwen3-4b-abl", "chat", "Qwen 3 4B abliterated", "Qwen3-4B-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen3-4B-abliterated-GGUF", "Qwen3-4B-abliterated.Q4_K_M.gguf"), 2_497_280_704, "Apache 2.0", uncensored = true),
    AiModel("qwen25-7b", "chat", "Qwen 2.5 7B", "Qwen2.5-7B-Instruct-Q4_K_M.gguf", hf("bartowski/Qwen2.5-7B-Instruct-GGUF", "Qwen2.5-7B-Instruct-Q4_K_M.gguf"), 4_683_074_240, "Apache 2.0",
        note = "12 GB phones and up"),
    // small uncensored (abliterated) chat models, from the smallest up; the same chat as the others
    AiModel("qwen25-05b-abl", "chat", "Qwen 2.5 0.5B abliterated", "Qwen2.5-0.5B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen2.5-0.5B-Instruct-abliterated-GGUF", "Qwen2.5-0.5B-Instruct-abliterated.Q4_K_M.gguf"), 397_808_512, "Apache 2.0", uncensored = true,
        note = "Very small, quick on any phone"),
    AiModel("qwen25-15b-abl", "chat", "Qwen 2.5 1.5B abliterated", "Qwen2.5-1.5B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen2.5-1.5B-Instruct-abliterated-GGUF", "Qwen2.5-1.5B-Instruct-abliterated.Q4_K_M.gguf"), 986_049_088, "Apache 2.0", uncensored = true),
    AiModel("smollm2-17b-abl", "chat", "SmolLM2 1.7B abliterated", "smollm2-1.7b-abliterated.Q4_K_M.gguf", hf("mradermacher/smollm2-1.7b-abliterated-GGUF", "smollm2-1.7b-abliterated.Q4_K_M.gguf"), 1_055_610_464, "Apache 2.0", uncensored = true),
    AiModel("qwen25-3b-abl", "chat", "Qwen 2.5 3B abliterated", "Qwen2.5-3B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen2.5-3B-Instruct-abliterated-GGUF", "Qwen2.5-3B-Instruct-abliterated.Q4_K_M.gguf"), 1_929_903_520, "Qwen research licence", uncensored = true),
    AiModel("qwen3-4b-2507-abl", "chat", "Qwen 3 4B 2507 abliterated", "Huihui-Qwen3-4B-Instruct-2507-abliterated.Q4_K_M.gguf", hf("mradermacher/Huihui-Qwen3-4B-Instruct-2507-abliterated-GGUF", "Huihui-Qwen3-4B-Instruct-2507-abliterated.Q4_K_M.gguf"), 2_497_281_312, "Apache 2.0", uncensored = true),
    // small but strong (2025 generation): general ones and their uncensored (abliterated) builds, for phones with little RAM
    AiModel("gemma3-270m", "chat", "Gemma 3 270M", "google_gemma-3-270m-it-Q4_K_M.gguf", hf("bartowski/google_gemma-3-270m-it-GGUF", "google_gemma-3-270m-it-Q4_K_M.gguf"), 253_115_168, "Gemma terms",
        note = "Tiniest, simple tasks"),
    AiModel("smollm2-360m", "chat", "SmolLM2 360M", "SmolLM2-360M-Instruct-Q4_K_M.gguf", hf("bartowski/SmolLM2-360M-Instruct-GGUF", "SmolLM2-360M-Instruct-Q4_K_M.gguf"), 270_590_880, "Apache 2.0",
        note = "Tiny, English"),
    AiModel("qwen3-06b", "chat", "Qwen 3 0.6B", "Qwen_Qwen3-0.6B-Q4_K_M.gguf", hf("bartowski/Qwen_Qwen3-0.6B-GGUF", "Qwen_Qwen3-0.6B-Q4_K_M.gguf"), 484_220_320, "Apache 2.0",
        note = "Best under 1 GB"),
    AiModel("qwen3-06b-abl", "chat", "Qwen 3 0.6B abliterated", "Qwen3-0.6B-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen3-0.6B-abliterated-GGUF", "Qwen3-0.6B-abliterated.Q4_K_M.gguf"), 396_704_896, "Apache 2.0", uncensored = true,
        note = "Very small, quick on any phone"),
    AiModel("lfm2-12b", "chat", "LFM2 1.2B", "LFM2-1.2B-Q4_K_M.gguf", hf("LiquidAI/LFM2-1.2B-GGUF", "LFM2-1.2B-Q4_K_M.gguf"), 730_893_248, "LFM Open License",
        note = "Built for phones, fast"),
    AiModel("llama32-1b-abl", "chat", "Llama 3.2 1B abliterated", "Llama-3.2-1B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Llama-3.2-1B-Instruct-abliterated-GGUF", "Llama-3.2-1B-Instruct-abliterated.Q4_K_M.gguf"), 955_445_792, "Llama 3.2 Community License", uncensored = true),
    AiModel("qwen25-15b", "chat", "Qwen 2.5 1.5B", "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf", hf("bartowski/Qwen2.5-1.5B-Instruct-GGUF", "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf"), 986_048_768, "Apache 2.0"),
    AiModel("smollm2-17b", "chat", "SmolLM2 1.7B", "SmolLM2-1.7B-Instruct-Q4_K_M.gguf", hf("bartowski/SmolLM2-1.7B-Instruct-GGUF", "SmolLM2-1.7B-Instruct-Q4_K_M.gguf"), 1_055_609_824, "Apache 2.0",
        note = "English"),
    AiModel("qwen3-17b-abl", "chat", "Qwen 3 1.7B abliterated", "Huihui-Qwen3-1.7B-abliterated-v2.Q4_K_M.gguf", hf("mradermacher/Huihui-Qwen3-1.7B-abliterated-v2-GGUF", "Huihui-Qwen3-1.7B-abliterated-v2.Q4_K_M.gguf"), 1_107_405_408, "Apache 2.0", uncensored = true,
        note = "Best small uncensored"),
    // vision: these see pictures (the picture goes in with the question); the small one answers quickest
    AiModel("smolvlm-500m-vision", "chat", "SmolVLM 500M vision", "SmolVLM-500M-Instruct-Q8_0.gguf", hf("ggml-org/SmolVLM-500M-Instruct-GGUF", "SmolVLM-500M-Instruct-Q8_0.gguf"), 436_806_912, "Apache 2.0",
        note = "Sees pictures, quickest", projector = Projector("mmproj-SmolVLM-500M-Instruct-Q8_0.gguf", hf("ggml-org/SmolVLM-500M-Instruct-GGUF", "mmproj-SmolVLM-500M-Instruct-Q8_0.gguf"), 108_783_360)),
    AiModel("gemma3-4b-vision", "chat", "Gemma 3 4B vision", "gemma-3-4b-it-Q4_K_M.gguf", hf("ggml-org/gemma-3-4b-it-GGUF", "gemma-3-4b-it-Q4_K_M.gguf"), 2_489_757_856, "Gemma terms",
        note = "Sees pictures, better answers", projector = Projector("mmproj-gemma-3-4b-it-f16.gguf", hf("ggml-org/gemma-3-4b-it-GGUF", "mmproj-model-f16.gguf"), 851_251_104)),
    // uncensored vision models: they see pictures and answer without the usual refusals
    AiModel("qwen3vl-4b-abl", "chat", "Qwen 3 VL 4B abliterated", "Qwen3-VL-4B-Instruct-c_abliterated-v2.Q4_K_M.gguf", hf("mradermacher/Qwen3-VL-4B-Instruct-c_abliterated-v2-GGUF", "Qwen3-VL-4B-Instruct-c_abliterated-v2.Q4_K_M.gguf"), 2_497_282_848, "Apache 2.0", uncensored = true,
        note = "Sees pictures, uncensored", projector = Projector("Qwen3-VL-4B-Instruct-c_abliterated-v2.mmproj-Q8_0.gguf", hf("mradermacher/Qwen3-VL-4B-Instruct-c_abliterated-v2-GGUF", "Qwen3-VL-4B-Instruct-c_abliterated-v2.mmproj-Q8_0.gguf"), 453_974_944)),
    AiModel("qwen25vl-7b-abl", "chat", "Qwen 2.5 VL 7B abliterated", "Qwen2.5-VL-7B-Instruct-abliterated.Q4_K_M.gguf", hf("mradermacher/Qwen2.5-VL-7B-Instruct-abliterated-GGUF", "Qwen2.5-VL-7B-Instruct-abliterated.Q4_K_M.gguf"), 4_683_073_952, "Apache 2.0", uncensored = true,
        note = "Sees pictures, 12 GB phones and up", projector = Projector("Qwen2.5-VL-7B-Instruct-abliterated.mmproj-Q8_0.gguf", hf("mradermacher/Qwen2.5-VL-7B-Instruct-abliterated-GGUF", "Qwen2.5-VL-7B-Instruct-abliterated.mmproj-Q8_0.gguf"), 853_119_712)),
)

/** Speech to text (whisper.cpp ggml files): for timed lyrics and voice. */
val SPEECH_MODELS = listOf(
    AiModel("whisper-base", "speech", "Whisper base", "ggml-base-q5_1.bin", hf("ggerganov/whisper.cpp", "ggml-base-q5_1.bin"), 59_707_625, "MIT", note = "Fast, rough with music"),
    AiModel("whisper-small", "speech", "Whisper small", "ggml-small-q5_1.bin", hf("ggerganov/whisper.cpp", "ggml-small-q5_1.bin"), 190_085_487, "MIT"),
    AiModel("whisper-medium", "speech", "Whisper medium", "ggml-medium-q5_0.bin", hf("ggerganov/whisper.cpp", "ggml-medium-q5_0.bin"), 539_212_467, "MIT", note = "Good with singing"),
    AiModel("whisper-turbo", "speech", "Whisper large v3 turbo", "ggml-large-v3-turbo-q5_0.bin", hf("ggerganov/whisper.cpp", "ggml-large-v3-turbo-q5_0.bin"), 574_041_195, "MIT", note = "Best lyrics, slowest"),
)

object Device {
    fun ramBytes(c: Context): Long = ActivityManager.MemoryInfo().also { (c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }.totalMem
    fun cores(): Int = Runtime.getRuntime().availableProcessors()
    /** How a model fits this phone: 2 recommended, 1 runs, 0 too big. A loaded model takes about its file size plus a fifth in memory. */
    fun fit(c: Context, m: AiModel): Int {
        val ram = ramBytes(c).toDouble()
        val need = (m.bytes + (m.projector?.bytes ?: 0L)) * 1.25
        return when { need <= ram * .28 -> 2; need <= ram * .45 -> 1; else -> 0 }
    }
    /** The best model this phone runs well. */
    fun recommended(c: Context, list: List<AiModel>): AiModel? = list.filter { !it.uncensored && fit(c, it) == 2 && (!it.litert || Lrt.available) }.maxByOrNull { it.bytes } ?: list.minByOrNull { it.bytes }
}

/** Where the models live: Download/PulseAI (shared, they survive a reinstall and other apps can use them). */
object Store {
    private fun sp(c: Context) = c.getSharedPreferences("models", Context.MODE_PRIVATE)
    val dir: File get() = com.umutk.pulse.PulseDirs.ai()
    /** The folders a model may already be in: the current one, the older names of it and the usual download folders. */
    private fun homes(): List<File> {
        val root = Environment.getExternalStorageDirectory()
        return listOf(dir, File(root, "Pulse/Pulse AI"), File(root, "Pulse/AI"), File(root, "Download/Pulse/Pulse AI"), File(root, "Download/Pulse AI"), File(root, "Download/PulseAI"), File(root, "Download/Pulse/AI"), File(root, "Pulse AI"), File(root, "Download"), File(root, "Models"))
            .distinctBy { it.path }
    }
    /** The model's file: where it is saved, or, when it is not there, the copy found in another of the usual folders (so a model put in by hand or by an older version is found). */
    fun fileOf(m: AiModel): File {
        val main = File(dir, m.file)
        if (main.isFile) return main
        return runCatching { homes().asSequence().map { File(it, m.file) }.firstOrNull { it.isFile && it.length() >= m.bytes * 98 / 100 } }.getOrNull() ?: main
    }

    /**
     * The model downloads run in Pulse's own downloader (the engine of the Downloads page): they go on when the app is closed, show on the
     * Downloads page while they run, and the file is kept in Download/PulseAI.
     */
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Job>()
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    /** Starts a download of the model. */
    fun download(c: Context, m: AiModel) {
        val app = c.applicationContext
        val file = fileOf(m)
        file.parentFile?.mkdirs()
        jobs.remove(m.id)?.cancel()
        jobs[m.id] = scope.launch {
            runCatching { com.umutk.pulse.features.Downloads.fetchFile(app, m.url, file, m.bytes) {} }
            m.projector?.let { p -> runCatching { com.umutk.pulse.features.Downloads.fetchFile(app, p.url, projectorFile(p), p.bytes) {} } }
        }
    }

    /** The vision part of a vision model, in the same folder. */
    fun projectorFile(p: Projector) = File(dir, p.file)

    /** 0..1 while downloading, 1 when the file is there, -1 when not started or failed. A vision model's projector is the second part. */
    fun progress(c: Context, m: AiModel): Float {
        if (has(c, m)) return 1f
        val p = m.projector
        val mainDone = fileOf(m).isFile && fileOf(m).length() >= m.bytes * 98 / 100
        val second = p != null && mainDone
        val file = if (second) projectorFile(p!!) else fileOf(m)
        val total = if (second) p!!.bytes else m.bytes
        val t = com.umutk.pulse.features.Downloads.tasks.value.firstOrNull { it.file.path == file.path } ?: return if (second) 0f else -1f
        return when (t.state.value) {
            com.umutk.pulse.features.DlState.DONE -> 1f
            com.umutk.pulse.features.DlState.FAILED -> -1f
            else -> (t.done.value.toFloat() / (t.total.value.takeIf { it > 0 } ?: total)).coerceIn(0f, .999f)
        }
    }

    /** The file is there whole: its size is right and no download of it is still running. */
    fun has(c: Context, m: AiModel): Boolean {
        m.path?.let { return File(it).isFile }
        val f = fileOf(m)
        if (!f.isFile || f.length() < m.bytes * 98 / 100) return false
        m.projector?.let { p -> projectorFile(p).let { pf -> if (!pf.isFile || pf.length() < p.bytes * 98 / 100) return false } }
        return com.umutk.pulse.features.Downloads.tasks.value.none { it.file.path == f.path && it.state.value == com.umutk.pulse.features.DlState.RUNNING }
    }

    fun delete(c: Context, m: AiModel) {
        jobs.remove(m.id)?.cancel()
        com.umutk.pulse.features.Downloads.tasks.value.firstOrNull { it.file.path == fileOf(m).path }?.let { com.umutk.pulse.features.Downloads.remove(it) }
        runCatching { fileOf(m).delete() }
        m.projector?.let { p -> runCatching { projectorFile(p).delete() } }
        sp(c).edit().remove("dl_${m.id}").apply()
    }

    /** A path the native code can open: the model file itself (Pulse has all-files access, the same as its downloads). */
    fun openPath(c: Context, m: AiModel, hold: (ParcelFileDescriptor) -> Unit): String? {
        m.path?.let { return it }
        return fileOf(m).takeIf { it.isFile }?.path
    }

    /** A model file picked by hand (any GGUF or ggml file on the phone). */
    fun openUri(c: Context, uri: Uri, hold: (ParcelFileDescriptor) -> Unit): String? {
        val pfd = runCatching { c.contentResolver.openFileDescriptor(uri, "r") }.getOrNull() ?: return null
        hold(pfd)
        return "/proc/self/fd/${pfd.fd}"
    }

    /** Models from a search or found on the phone, kept so they stay in the list once picked or downloaded. */
    fun remember(c: Context, m: AiModel) {
        val o = JSONObject().put("id", m.id).put("kind", m.kind).put("name", m.name).put("file", m.file).put("url", m.url).put("bytes", m.bytes).put("license", m.license).put("unc", m.uncensored).put("path", m.path ?: "")
        sp(c).edit().putString("extra_${m.id}", o.toString()).apply()
    }
    fun forget(c: Context, m: AiModel) { sp(c).edit().remove("extra_${m.id}").apply() }
    fun extras(c: Context): List<AiModel> = sp(c).all.filterKeys { it.startsWith("extra_") }.values.mapNotNull { v -> runCatching {
        val o = JSONObject(v as String)
        AiModel(o.getString("id"), o.getString("kind"), o.getString("name"), o.getString("file"), o.getString("url"), o.getLong("bytes"), o.getString("license"), o.optBoolean("unc"), path = o.optString("path").ifEmpty { null })
    }.getOrNull() }
    /** Every model of a kind this phone knows: the catalog and the remembered ones. */
    fun known(c: Context, kind: String): List<AiModel> = ((if (kind == "chat") CHAT_MODELS else SPEECH_MODELS) + extras(c).filter { it.kind == kind })
        .filter { !it.litert || Lrt.available } // the lite build has no LiteRT-LM

    /** What the LiteRT-LM models run on: "auto" (GPU, then CPU), "gpu", "cpu" or "npu" (falls back to GPU, then CPU). The GPU is the default. */
    fun accel(c: Context): String = sp(c).getString("accel", "auto") ?: "auto"
    fun setAccel(c: Context, v: String) { sp(c).edit().putString("accel", v).apply() }
    /** The tokens a LiteRT-LM chat holds: as much as the model takes and the phone's memory allows (long code and long chats fit). */
    fun contextFor(c: Context, m: AiModel): Int {
        val ram = Device.ramBytes(c) / 1_000_000_000.0
        val cap = when { ram >= 11 -> 16384; ram >= 7 -> 8192; ram >= 5 -> 4096; else -> 2048 }
        return if (m.context > 0) minOf(m.context, cap) else cap
    }
    fun active(c: Context, kind: String): String? = sp(c).getString("active_$kind", null)
    fun setActive(c: Context, kind: String, id: String) { sp(c).edit().putString("active_$kind", id).apply() }
    fun customUri(c: Context, kind: String): Uri? = sp(c).getString("custom_$kind", null)?.let(Uri::parse)
    /** The folder searched for models; null = the whole phone, starting with Download. */
    fun scanDir(c: Context): String? = sp(c).getString("scan_dir", null)?.takeIf { it.isNotBlank() }
    fun setScanDir(c: Context, path: String?) { sp(c).edit().putString("scan_dir", path).apply() }
    fun setCustomUri(c: Context, kind: String, u: Uri?) { sp(c).edit().putString("custom_$kind", u?.toString()).putString("active_$kind", if (u != null) "custom" else null).apply() }
}

fun gb(bytes: Long): String = if (bytes >= 1_000_000_000) "%.1f GB".format(bytes / 1e9) else "%d MB".format(bytes / 1_000_000)


/** Pulse AI runs on arm64 phones with Android 9 or newer (its engines are built for those). */
val aiSupported: Boolean get() = android.os.Build.VERSION.SDK_INT >= 28 && android.os.Build.SUPPORTED_ABIS.firstOrNull() == "arm64-v8a"

/**
 * Any GGUF on Hugging Face, by words (the idea of Pumpkin's model search): the most downloaded repos for [q], and in each the Q4_K_M file
 * (else the smallest Q4 one), with its size so the phone's fit can be shown. Runs on the network; call it off the main thread.
 */
fun searchHf(q: String, limit: Int = 12): List<AiModel> {
    fun get(u: String): String = (URL(u).openConnection() as HttpURLConnection).run { connectTimeout = 10000; readTimeout = 20000; inputStream.bufferedReader().use { it.readText() } }
    val repos = JSONArray(get("https://huggingface.co/api/models?search=" + java.net.URLEncoder.encode(q, "UTF-8") + "&filter=gguf&sort=downloads&direction=-1&limit=$limit"))
    val out = ArrayList<AiModel>()
    for (i in 0 until repos.length()) {
        val id = repos.getJSONObject(i).getString("id")
        val info = runCatching { JSONObject(get("https://huggingface.co/api/models/$id?blobs=true")) }.getOrNull() ?: continue
        val files = info.optJSONArray("siblings") ?: continue
        val ggufs = (0 until files.length()).map { files.getJSONObject(it) }.filter { it.getString("rfilename").endsWith(".gguf", true) && !it.getString("rfilename").contains("mmproj", true) }
        val pick = ggufs.firstOrNull { it.getString("rfilename").contains("q4_k_m", true) } ?: ggufs.filter { it.getString("rfilename").contains("q4", true) }.minByOrNull { it.optLong("size") } ?: continue
        val f = pick.getString("rfilename")
        val lic = info.optJSONObject("cardData")?.optString("license").orEmpty().ifEmpty { "?" }
        out += AiModel("hf:" + id + "/" + f, "chat", id.substringAfter('/'), f.substringAfterLast('/'), "https://huggingface.co/$id/resolve/main/$f", pick.optLong("size"), lic,
            uncensored = Regex("abliterat|uncensor", RegexOption.IGNORE_CASE).containsMatchIn(id))
    }
    return out
}

/** GGUF and whisper files already on the phone: in the chosen folder, or (default) all over the phone starting with Download. Used in place, nothing is copied. */
fun phoneModels(c: Context): List<AiModel> {
    if (!Environment.isExternalStorageManager()) return emptyList()
    val root = Environment.getExternalStorageDirectory()
    val chosen = Store.scanDir(c)?.let { File(it) }?.takeIf { it.isDirectory }
    val dirs = if (chosen != null) listOf(chosen) else listOf(File(root, "Download"), Store.dir, root)
    val seen = HashSet<String>()
    fun skip(f: File) = f.name.startsWith(".") || (f.parentFile?.name == "Android" && (f.name == "data" || f.name == "obb"))
    return dirs.flatMap { d -> d.walkTopDown().maxDepth(8).onEnter { !skip(it) }.filter { it.isFile && (it.name.endsWith(".gguf", true) || it.name.endsWith(".litertlm", true) || (it.name.startsWith("ggml-") && it.name.endsWith(".bin"))) }.toList() }
        .filter { seen.add(it.canonicalPath) && CHAT_MODELS.none { m -> m.file == it.name } && SPEECH_MODELS.none { m -> m.file == it.name } }
        .map { f -> AiModel("file:" + f.path, if (f.name.endsWith(".bin")) "speech" else "chat", f.nameWithoutExtension, f.name, "", f.length(), "?", path = f.path) }
}
