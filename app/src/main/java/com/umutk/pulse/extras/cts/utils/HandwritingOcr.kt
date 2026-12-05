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
 * A better reader for handwriting and hard text, downloaded on request (about 8 MB: PaddleOCR's PP-OCRv5 Latin line reader, ONNX).
 * The phone's own reader still finds where the text is; this one reads each line again, and its reading replaces the first one when it is surer of it.
 */
object HandwritingOcr {
    private const val BASE = "https://huggingface.co/PaddlePaddle/latin_PP-OCRv5_mobile_rec_onnx/resolve/main/"
    private fun dir(c: Context) = File(c.filesDir, "hwocr")
    private fun model(c: Context) = File(dir(c), "rec.onnx")
    private fun keys(c: Context) = File(dir(c), "keys.txt")
    private fun sp(c: Context) = c.getSharedPreferences("cts_ui", Context.MODE_PRIVATE)

    fun installed(c: Context) = model(c).length() > 1_000_000 && keys(c).length() > 100
    fun enabled(c: Context) = sp(c).getBoolean("hw_on", true) && installed(c)
    fun setEnabled(c: Context, v: Boolean) = sp(c).edit().putBoolean("hw_on", v).apply()
    fun delete(c: Context) { dir(c).deleteRecursively(); session = null }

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
                while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; onProgress((done.toFloat() / total).coerceIn(0f, 1f)) }
            } }
            check(tmp.renameTo(model(c)))
            keys(c).writeText(chars.joinToString("\n"))
            session = null
            true
        }.getOrElse { dir(c).deleteRecursively(); false }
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
    private fun open(c: Context): Pair<OrtSession, List<String>>? = session ?: runCatching {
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
