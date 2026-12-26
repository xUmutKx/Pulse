package com.umutk.pulse.extras.cts.utils

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.umutk.pulse.ai.OcrWordBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.nio.FloatBuffer

/**
 * A better reader for handwriting and hard text, downloaded on request (about 8 MB model + the 18 MB runtime: PaddleOCR's PP-OCRv5 Latin line reader, ONNX).
 * The phone's own reader still finds where the text is; this one reads each line again, and its reading replaces the first one when it is surer of it.
 */
object HandwritingOcr {
    private const val BASE = "https://huggingface.co/PaddlePaddle/latin_PP-OCRv5_mobile_rec_onnx/resolve/main/"
    private fun dir(c: Context) = File(c.filesDir, "hwocr")
    private fun model(c: Context) = File(dir(c), "rec.onnx")
    private fun keys(c: Context) = File(dir(c), "keys.txt")
    private fun libDir(c: Context) = File(dir(c), "lib")
    // the ONNX runtime's native part is not in the APK either: it comes from its own Maven package (Microsoft), only this phone's ABI is unpacked
    private const val ORT_AAR = "https://repo1.maven.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.19.2/onnxruntime-android-1.19.2.aar"
    private fun sp(c: Context) = c.getSharedPreferences("cts_ui", Context.MODE_PRIVATE)

    fun installed(c: Context) = model(c).length() > 1_000_000 && keys(c).length() > 100 && File(libDir(c), "libonnxruntime.so").length() > 1_000_000
    fun enabled(c: Context) = sp(c).getBoolean("hw_on", true) && installed(c)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("hw_on", v).apply()
    /** The runtime stays while another alphabet uses it. */
    fun delete(c: Context) { session = null; if (WorldOcr.any(c)) { model(c).delete(); keys(c).delete() } else dir(c).deleteRecursively() }

    /** Downloads the model and its character list; [onProgress] gets 0..1. Returns true when it is ready. */
    suspend fun download(c: Context, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            dir(c).mkdirs()
            // the character list is the "character_dict" of the model's yml, written one character a line
            val yml = URL(BASE + "inference.yml").openStream().use { it.readBytes().toString(Charsets.UTF_8) }
            val chars = parseDict(yml)
            check(chars.size > 100) { "no character list" }
            val tmp = File(dir(c), "rec.part")
            val conn = URL(BASE + "inference.onnx").openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            conn.getInputStream().use { i -> tmp.outputStream().use { o ->
                val buf = ByteArray(64 * 1024); var done = 0L
                while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; onProgress(.25f * (done.toFloat() / total).coerceIn(0f, 1f)) }
            } }
            check(tmp.renameTo(model(c)))
            fetchRuntime(c) { onProgress(.25f + .75f * it) }
            keys(c).writeText(chars.joinToString("\n"))
            session = null
            true
        }.getOrElse { delete(c); false }
    }

    /** The runtime is on the phone (the other alphabets' readers use it too). */
    internal fun runtime(c: Context) = File(libDir(c), "libonnxruntime.so").length() > 1_000_000 && File(libDir(c), "libonnxruntime4j_jni.so").length() > 10_000

    /** The runtime library: about 28 MB to fetch, 18 MB kept; nothing when it is there already. */
    internal fun fetchRuntime(c: Context, onProgress: (Float) -> Unit) {
        if (runtime(c)) return
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it in setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86") } ?: error("abi")
        libDir(c).mkdirs()
        val ac = URL(ORT_AAR).openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }
        val at = ac.contentLengthLong.coerceAtLeast(1L)
        var got = 0L
        val counting = object : java.io.FilterInputStream(ac.getInputStream()) {
            override fun read(b: ByteArray, off: Int, len: Int): Int { val n = super.read(b, off, len); if (n > 0) { got += n; onProgress((got.toFloat() / at).coerceIn(0f, 1f)) }; return n }
        }
        java.util.zip.ZipInputStream(counting.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                // each file gets its name only when it is whole
                if (e.name.startsWith("jni/$abi/") && e.name.endsWith(".so")) { val f = File(libDir(c), e.name.substringAfterLast('/')); val part = File(f.path + ".part"); part.outputStream().use { z.copyTo(it) }; check(part.renameTo(f)) }
            }
        }
        check(runtime(c)) { "runtime" }
    }

    private fun parseDict(yml: String): List<String> {
        val out = ArrayList<String>(); var inDict = false
        for (raw in yml.lines()) {
            if (!inDict) { if (raw.trim().startsWith("character_dict:")) inDict = true; continue }
            val t = raw.trimStart()
            if (!t.startsWith("-")) { if (raw.isNotBlank() && !raw.startsWith(" ")) break else continue }
            var v = t.removePrefix("-").removePrefix(" ")
            if (v.length >= 2 && ((v.first() == '\'' && v.last() == '\'') || (v.first() == '"' && v.last() == '"'))) v = v.substring(1, v.length - 1).replace("''", "'")
            out.add(if (v.isEmpty()) " " else v)
        }
        return out
    }

    @Volatile private var session: Pair<OrtSession, List<String>>? = null
    @Volatile private var libsReady = false
    @Synchronized internal fun loadLibs(c: Context) {
        if (libsReady) return
        addLibraryDir(HandwritingOcr::class.java.classLoader!!, libDir(c))
        System.load(File(libDir(c), "libonnxruntime.so").absolutePath)
        System.load(File(libDir(c), "libonnxruntime4j_jni.so").absolutePath)
        libsReady = true
    }

    /** Puts [dir] first in the class loader's library folders, so the runtime's own System.loadLibrary finds the downloaded library (as MlKitOcr does). */
    private fun addLibraryDir(cl: ClassLoader, dir: File) {
        val pl = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }.get(cl)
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

    private fun open(c: Context): Pair<OrtSession, List<String>>? = session ?: runCatching {
        loadLibs(c)
        val env = OrtEnvironment.getEnvironment()
        val s = env.createSession(model(c).absolutePath, OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) })
        // index 0 is the blank of the CTC output, then the characters, and a space at the end
        Pair(s, listOf("") + keys(c).readLines() + listOf(" "))
    }.getOrNull()?.also { session = it }

    /** Reads one line picture; the text and the mean certainty of its characters. */
    private fun readLine(c: Context, line: Bitmap): Pair<String, Float>? {
        val (s, chars) = open(c) ?: return null
        val h = 48
        val w = ((line.width.toFloat() / line.height) * h).toInt().coerceIn(16, 3200)
        val img = Bitmap.createScaledBitmap(line, w, h, true)
        val px = IntArray(w * h); img.getPixels(px, 0, w, 0, 0, w, h)
        val f = FloatArray(3 * h * w)
        for (i in px.indices) {
            val p = px[i]
            // BGR planes, (x / 255 - 0.5) / 0.5
            f[i] = ((p and 0xFF) / 255f - .5f) / .5f
            f[h * w + i] = (((p shr 8) and 0xFF) / 255f - .5f) / .5f
            f[2 * h * w + i] = (((p shr 16) and 0xFF) / 255f - .5f) / .5f
        }
        val env = OrtEnvironment.getEnvironment()
        OnnxTensor.createTensor(env, FloatBuffer.wrap(f), longArrayOf(1, 3, h.toLong(), w.toLong())).use { t ->
            s.run(mapOf(s.inputNames.first() to t)).use { r ->
                @Suppress("UNCHECKED_CAST")
                val out = (r[0].value as Array<Array<FloatArray>>)[0]
                val sb = StringBuilder(); var last = 0; var sum = 0f; var n = 0
                for (step in out) {
                    var bi = 0; var bv = step[0]
                    for (k in 1 until step.size) if (step[k] > bv) { bv = step[k]; bi = k }
                    if (bi != 0 && bi != last && bi < chars.size) { sb.append(chars[bi]); sum += bv; n++ }
                    last = bi
                }
                return if (n == 0) null else sb.toString().trim() to (sum / n)
            }
        }
    }

    /** The words of [boxes] with each line read again; a line stays as it was unless this reading is surer of it. */
    suspend fun improve(c: Context, bmp: Bitmap, boxes: List<OcrWordBox>): List<OcrWordBox> = withContext(Dispatchers.Default) {
        if (!enabled(c) || boxes.isEmpty()) return@withContext boxes
        val out = ArrayList<OcrWordBox>()
        for ((lineNo, ws) in boxes.groupBy { it.line }) {
            val u = RectF(ws.minOf { it.box.left }, ws.minOf { it.box.top }, ws.maxOf { it.box.right }, ws.maxOf { it.box.bottom })
            val oldConf = ws.map { it.conf }.filter { it > 0f }.average().let { if (it.isNaN()) 0.7f else it.toFloat() }
            val padY = u.height() * .12f; val padX = u.height() * .2f
            val l = (u.left - padX).toInt().coerceAtLeast(0); val t = (u.top - padY).toInt().coerceAtLeast(0)
            val r = (u.right + padX).toInt().coerceAtMost(bmp.width); val b = (u.bottom + padY).toInt().coerceAtMost(bmp.height)
            val got = if (r - l < 8 || b - t < 8) null else runCatching { readLine(c, Bitmap.createBitmap(bmp, l, t, r - l, b - t)) }.getOrNull()
            if (got == null || got.second <= oldConf || got.first.isBlank()) { out.addAll(ws); continue }
            // the new words get their places from the line's box, by the share of letters each has
            val words = got.first.split(' ').filter { it.isNotBlank() }
            val letters = words.sumOf { it.length }.coerceAtLeast(1)
            var x = u.left
            for (w in words) {
                val wd = u.width() * w.length / letters
                out.add(OcrWordBox(w, RectF(x, u.top, x + wd, u.bottom), lineNo, got.second))
                x += wd
            }
        }
        out
    }
}
