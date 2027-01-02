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
    // the other chat models of the Gallery's lists (1.0.9 and later), at the same pinned files
    AiModel("qwen25-15b-lrt", "chat", "Qwen 2.5 1.5B", "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm", hfAt("litert-community/Qwen2.5-1.5B-Instruct", "19edb84c69a0212f29a6ef17ba0d6f278b6a1614", "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm"), 1_597_931_520, "Apache 2.0",
        note = "Quick, many languages · LiteRT-LM", context = 4096),
    AiModel("deepseek-r1-15b-lrt", "chat", "DeepSeek R1 Distill 1.5B", "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm", hfAt("litert-community/DeepSeek-R1-Distill-Qwen-1.5B", "e34bb88632342d1f9640bad579a45134eb1cf988", "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm"), 1_833_451_520, "MIT",
        note = "Thinks before it answers · LiteRT-LM", context = 4096),
    AiModel("phi4-mini-lrt", "chat", "Phi-4 mini", "Phi-4-mini-instruct_multi-prefill-seq_q8_ekv4096.litertlm", hfAt("litert-community/Phi-4-mini-instruct", "054f4e2694a86f81a129a40596e08b8d74770a9d", "Phi-4-mini-instruct_multi-prefill-seq_q8_ekv4096.litertlm"), 3_910_090_752, "MIT",
        note = "Strong at reasoning and code · LiteRT-LM", context = 4096),
)

/** The catalog: only LiteRT-LM models (llama.cpp and its GGUF models were taken out: one engine, the faster one). */
val CHAT_MODELS = LITERT_MODELS

/** Whisper (whisper.cpp ggml files): voice typing on a phone where no speech engine answers. */
val SPEECH_MODELS = listOf(
    AiModel("whisper-base", "speech", "Whisper base", "ggml-base-q5_1.bin", hf("ggerganov/whisper.cpp", "ggml-base-q5_1.bin"), 59_707_625, "MIT", note = "Fast, rough with music"),
    AiModel("whisper-small", "speech", "Whisper small", "ggml-small-q5_1.bin", hf("ggerganov/whisper.cpp", "ggml-small-q5_1.bin"), 190_085_487, "MIT"),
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
    fun recommended(c: Context, list: List<AiModel>): AiModel? = list.filter { !it.uncensored && fit(c, it) == 2 && (!it.litert || Lrt.available) }
        // the Gemma models that see and hear come first; the larger text-only ones (Phi-4 mini) only when none of them fits
        .let { ok -> ok.filter { it.seesItself }.maxByOrNull { it.bytes } ?: ok.maxByOrNull { it.bytes } } ?: list.minByOrNull { it.bytes }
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
        val found = runCatching { homes().asSequence().map { File(it, m.file) }.firstOrNull { it.isFile && it.length() >= m.bytes * 98 / 100 } }.getOrNull() ?: return main
        // a model left in an older folder (or put in Download by hand) moves into the one model folder, unless it is still being written
        val busy = com.umutk.pulse.features.Downloads.tasks.value.any { it.file.path == found.path && it.state.value == com.umutk.pulse.features.DlState.RUNNING }
        if (!busy && runCatching { main.parentFile?.mkdirs(); found.renameTo(main) }.getOrDefault(false)) return main
        return found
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

    /** The space the model's files take on the phone (the main file and its vision part). */
    fun sizeOnPhone(m: AiModel): Long = (fileOf(m).takeIf { it.isFile }?.length() ?: 0L) + (m.projector?.let { p -> projectorFile(p).takeIf { it.isFile }?.length() } ?: 0L)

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
        .filter { (kind != "chat" || it.litert) && (!it.litert || Lrt.available) } // chat runs on LiteRT-LM only; the lite build has none

    /** What the LiteRT-LM models run on: "auto" (GPU, then CPU), "gpu", "cpu" or "npu" (falls back to GPU, then CPU). The GPU is the default. */
    fun accel(c: Context): String = sp(c).getString("accel", "auto") ?: "auto"
    fun setAccel(c: Context, v: String) { sp(c).edit().putString("accel", v).apply() }
    /** The tokens a LiteRT-LM chat holds: as much as the model takes and the phone's memory allows (long code and long chats fit). */
    fun contextFor(c: Context, m: AiModel): Int {
        val ram = Device.ramBytes(c) / 1_000_000_000.0
        val cap = when { ram >= 11 -> 16384; ram >= 7 -> 8192; ram >= 5 -> 4096; else -> 2048 }
        // the owner's own choice goes past the careful limit for the phone's memory, never past what the model file takes
        val want = AiTune.context(c).takeIf { it > 0 } ?: cap
        return if (m.context > 0) minOf(m.context, want) else want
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

private fun hfGet(u: String): String = (URL(u).openConnection() as HttpURLConnection).run { connectTimeout = 10000; readTimeout = 20000; inputStream.bufferedReader().use { it.readText() } }

/** Repos that hold no chat model (speech, voices, pictures, embeddings, the Gallery's one-task models). */
private val NOT_CHAT = Regex("tts|asr|whisper|parakeet|moonshine|kokoro|phonon|embedding|image|flux|bonsai|diffusion|segment|depth|yolo|siglip|clip|garden|mobile-actions|magic", RegexOption.IGNORE_CASE)
/** Model files built for one chip (Snapdragon / Dimensity NPU builds) or for the web: the plain file runs everywhere. */
private val ONE_CHIP = Regex("(sm\\d{4}|mt\\d{4}|qualcomm|mediatek|npu|qnn|tensor_?g\\d|[_-]web)", RegexOption.IGNORE_CASE)

/** The LiteRT-LM model files of a repo's file list (names only), the ones that run on any phone. */
private fun litertFiles(sib: JSONArray?): List<String> = if (sib == null) emptyList() else (0 until sib.length()).map { sib.getJSONObject(it).optString("rfilename") }
    .filter { it.endsWith(".litertlm", true) && !ONE_CHIP.containsMatchIn(it.substringAfterLast('/')) }

/**
 * The chat model of a Hugging Face repo as a row: its plain .litertlm file (the 4096-token build when there are several, else the smallest),
 * pinned to the repo's commit, with its size. Null for a repo with none, or a gated one (it needs a Hugging Face sign-in to download).
 */
private fun litertOf(id: String): AiModel? {
    val info = runCatching { JSONObject(hfGet("https://huggingface.co/api/models/$id?blobs=true")) }.getOrNull() ?: return null
    val gated = info.opt("gated")
    if (gated is String && gated != "false") return null
    val sib = info.optJSONArray("siblings") ?: return null
    val files = (0 until sib.length()).map { sib.getJSONObject(it) }.filter { o -> o.optString("rfilename").let { it.endsWith(".litertlm", true) && !ONE_CHIP.containsMatchIn(it.substringAfterLast('/')) } }
    val pick = files.filter { it.optString("rfilename").contains("4096") }.minByOrNull { it.optLong("size") } ?: files.minByOrNull { it.optLong("size") } ?: return null
    val f = pick.getString("rfilename")
    val sha = info.optString("sha").ifEmpty { "main" }
    val lic = info.optJSONObject("cardData")?.optString("license").orEmpty().ifEmpty { "?" }
    val ctx = Regex("ekv(\\d+)").find(f)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val name = id.substringAfter('/').replace(Regex("[-_]?litert[-_]?lm", RegexOption.IGNORE_CASE), "").replace('_', ' ')
    return AiModel("hf:$id/$f", "chat", name, f.substringAfterLast('/'), "https://huggingface.co/$id/resolve/$sha/$f?download=true", pick.optLong("size"), lic,
        uncensored = Regex("abliterat|uncensor", RegexOption.IGNORE_CASE).containsMatchIn(id), note = "LiteRT-LM", context = ctx)
}

/** The repos of a Hugging Face model list (with their file names) that hold a LiteRT-LM chat model, in the list's order. */
private fun litertRepos(listUrl: String, want: Int): List<AiModel> {
    val repos = JSONArray(hfGet(listUrl))
    val out = ArrayList<AiModel>()
    for (i in 0 until repos.length()) {
        if (out.size >= want) break
        val r = repos.getJSONObject(i)
        val id = r.getString("id")
        if (NOT_CHAT.containsMatchIn(id)) continue
        // the list carries the file names (full=true); a repo with no .litertlm file is skipped without a second request
        val sib = r.optJSONArray("siblings")
        if (sib != null && litertFiles(sib).isEmpty()) continue
        litertOf(id)?.takeIf { m -> CHAT_MODELS.none { it.file == m.file } }?.let { out += it }
    }
    return out
}

/**
 * Any LiteRT-LM model on Hugging Face, by words (the idea of Pumpkin's model search): the most downloaded repos for [q] that hold a .litertlm file,
 * with its size so the phone's fit can be shown. Pulse AI chats on LiteRT-LM only, so GGUF repos are not listed. Runs on the network; call it off the main thread.
 */
fun searchHf(q: String, limit: Int = 12): List<AiModel> =
    litertRepos("https://huggingface.co/api/models?search=" + java.net.URLEncoder.encode(q, "UTF-8") + "&sort=downloads&direction=-1&limit=80&full=true", limit)

/**
 * More models: the chat models that Google's litert-community publishes on Hugging Face for LiteRT-LM (Qwen, Llama, SmolLM, Gemma, Phi and the rest),
 * most downloaded first, without the ones already in the catalog. Read live, so new ones show up without an update. Runs on the network.
 */
fun communityModels(limit: Int = 24): List<AiModel> =
    litertRepos("https://huggingface.co/api/models?author=litert-community&sort=downloads&direction=-1&limit=200&full=true", limit)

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
