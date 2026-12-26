package com.umutk.pulse.extras.cts.utils

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.umutk.pulse.ai.Ocr
import com.umutk.pulse.ai.OcrWordBox
import java.io.File
import java.net.URL
import java.util.concurrent.locks.ReentrantLock
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * The alphabets the phone's own reader does not know (it reads Latin letters only), each downloaded on request: PaddleOCR's PP-OCRv5 line readers and
 * its text finder (Apache-2.0). What they read takes the place of the Latin guesses made of the same lines.
 */
object WorldOcr {
    /** [mb]: what the reader weighs; the text finder (5 MB, once) and the runtime (28 MB, once, shared with the handwriting reader) come with the first. */
    class Script(val id: String, val en: String, val tr: String, val sample: String, val mb: Int, internal val model: String)
    val ALL = listOf(
        Script("cyr", "Cyrillic", "Kiril", "Привет", 8, "cyrillic_PP-OCRv5_mobile_rec_onnx"), Script("ara", "Arabic, Persian, Urdu", "Arapça, Farsça, Urduca", "مرحبا", 8, "arabic_PP-OCRv5_mobile_rec_onnx"),
        Script("cjk", "Chinese, Japanese", "Çince, Japonca", "你好 こんにちは", 17, "PP-OCRv5_mobile_rec_onnx"), Script("kor", "Korean", "Korece", "안녕하세요", 13, "korean_PP-OCRv5_mobile_rec_onnx"),
        Script("ell", "Greek", "Yunanca", "Γειά σου", 8, "el_PP-OCRv5_mobile_rec_onnx"), Script("tha", "Thai", "Tayca", "สวัสดี", 8, "th_PP-OCRv5_mobile_rec_onnx"))
    private const val HOST = "https://huggingface.co/PaddlePaddle/"
    private fun dir(c: Context) = File(c.filesDir, "worldocr")
    private fun model(c: Context, id: String) = File(dir(c), "$id.onnx")
    private fun keys(c: Context, id: String) = File(dir(c), "$id.yml")

    fun has(c: Context, id: String) = model(c, id).length() > 1_000_000 && keys(c, id).length() > 1000
    fun any(c: Context) = ALL.any { has(c, it.id) }
    fun on(c: Context) = model(c, "det").length() > 1_000_000 && any(c) && HandwritingOcr.runtime(c)
    fun delete(c: Context, id: String) { shut(true); model(c, id).delete(); keys(c, id).delete(); if (!any(c)) model(c, "det").delete() }

    private fun fetch(url: String, to: File, onProgress: (Float) -> Unit) {
        val part = File(to.path + ".part"); val con = URL(url).openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }; val total = con.contentLengthLong
        con.getInputStream().use { i -> part.outputStream().use { o -> val buf = ByteArray(65536); var done = 0L; while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; if (total > 0) onProgress(done / total.toFloat()) }; check(total <= 0 || done == total) } }
        check(part.renameTo(to))
    }
    /** True when the alphabet is ready to read. */
    suspend fun download(c: Context, s: Script, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) { runCatching {
        dir(c).mkdirs(); val lib = !HandwritingOcr.runtime(c); val det = model(c, "det").length() < 1_000_000; val all = s.mb + (if (det) 5f else 0f) + (if (lib) 28f else 0f); var done = 0f
        if (lib) { HandwritingOcr.fetchRuntime(c) { onProgress(it * 28f / all) }; done += 28f }
        if (det) { fetch(HOST + "PP-OCRv5_mobile_det_onnx/resolve/main/inference.onnx", model(c, "det")) { onProgress((done + it * 5f) / all) }; done += 5f }
        fetch(HOST + s.model + "/resolve/main/inference.yml", keys(c, s.id)) {}
        if (LineReader.dict(keys(c, s.id).readText()).size < 50) { keys(c, s.id).delete(); error("no character list") }
        fetch(HOST + s.model + "/resolve/main/inference.onnx", model(c, s.id)) { onProgress((done + it * s.mb) / all) }
        has(c, s.id) }.getOrDefault(false) }

    private val lock = ReentrantLock(); private val open = HashMap<String, OrtSession>(); private var finder: LineFinder? = null; private val readers = HashMap<String, LineReader>()
    /** The alphabet that read the last line: the next one is most likely of it too. */
    private var last = ""
    private fun session(c: Context, id: String) = open.getOrPut(id) { HandwritingOcr.loadLibs(c.applicationContext); OrtEnvironment.getEnvironment().createSession(model(c, id).absolutePath, OrtSession.SessionOptions().apply { setIntraOpNumThreads(min(4, max(2, Runtime.getRuntime().availableProcessors() / 2))) }) }
    private fun shut(wait: Boolean) { if (wait) lock.lock() else if (!lock.tryLock()) return; try { open.values.forEach { runCatching { it.close() } }; open.clear(); readers.clear(); finder = null } finally { lock.unlock() } }
    /** Lets the readers go (each takes tens of MB); not while they read. */
    fun release() = shut(false)

    /** The words of a picture in every alphabet that is on the phone. */
    suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? { val a = runCatching { Ocr.words(c.applicationContext, bmp) }.getOrNull(); return if (on(c)) merge(c, bmp, a.orEmpty()) ?: a else a }
    /** The text of a picture, line by line. */
    suspend fun text(c: Context, bmp: Bitmap): String? { if (!on(c)) return Ocr.read(c.applicationContext, bmp); return words(c, bmp)?.groupBy { it.line }?.values?.sortedBy { l -> l.minOf { it.box.top } }?.joinToString("\n") { line(it) }?.ifBlank { null } ?: Ocr.read(c.applicationContext, bmp) }
    /** The words of one line as they are written: from the right for right-to-left ones, no spaces between Chinese and Japanese letters. */
    fun line(l: List<OcrWordBox>): String { val o = if (l.any { w -> w.text.any(LineReader::rtl) }) l.sortedByDescending { it.box.right } else l.sortedBy { it.box.left }; val sb = StringBuilder(); for (w in o) { val t = w.text.trim(); if (t.isEmpty()) continue; if (sb.isNotEmpty() && !LineReader.joins(sb.last(), t[0])) sb.append(' '); sb.append(t) }; return sb.toString() }

    /** [first], what the phone read, with the lines of other alphabets put in; null when there is none of them. */
    suspend fun merge(c: Context, bmp: Bitmap, first: List<OcrWordBox>): List<OcrWordBox>? = withContext(Dispatchers.Default) {
        if (!on(c)) return@withContext null
        val ctx = currentCoroutineContext(); val soft = if (bmp.config == Bitmap.Config.ARGB_8888) bmp else bmp.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext null
        lock.lock(); try {
            val px = IntArray(soft.width * soft.height); soft.getPixels(px, 0, soft.width, 0, 0, soft.width, soft.height); val pix = Pix(px, soft.width, soft.height); val ids = ALL.map { it.id }.filter { has(c, it) }
            val find = finder ?: LineFinder(session(c, "det")).also { finder = it }; val out = ArrayList(first); var no = (first.maxOfOrNull { it.line } ?: 0) + 1; var changed = false; val until = System.nanoTime() + 20_000_000_000L
            for (b in find.find(pix)) { ctx.ensureActive(); if (System.nanoTime() > until) break
                val box = RectF(b[0], b[1], b[2], b[3]); if (box.width() < 8 || box.height() < 8) continue
                val under = out.filter { box.contains(it.box.centerX(), it.box.centerY()) }
                // read surely as Latin, with the whole line covered: nothing to look for
                if (under.isNotEmpty() && under.all { it.conf >= .93f } && under.sumOf { it.box.width().toDouble() } > box.width() * .6) continue
                var best: ReadLine? = null
                for (id in ids.sortedByDescending { it == last }) { val r = (readers.getOrPut(id) { LineReader(session(c, id), LineReader.chars(keys(c, id).readText())) }).read(pix, box.left.toInt(), box.top.toInt(), box.right.toInt(), box.bottom.toInt()) ?: continue
                    val other = LineReader.share(r.text) > .3f; if (best == null || r.conf > best.conf) best = r; if (r.conf > (if (other) .94f else .97f)) { if (other) last = id; break } }
                val got = best ?: continue; val other = LineReader.share(got.text) > .3f
                if (!(if (other) got.conf > .72f else under.isEmpty() && got.conf > .92f)) continue
                out.removeAll(under.toSet()); for (w in got.words) out += OcrWordBox(w.text, RectF(box.left + box.width() * w.from, box.top, box.left + box.width() * w.to, box.bottom), no, max(got.conf, .92f)); no++; changed = true }
            if (changed) out else null
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Throwable) { android.util.Log.w("WorldOcr", "not read", e); null } finally { lock.unlock() }
    }
}
