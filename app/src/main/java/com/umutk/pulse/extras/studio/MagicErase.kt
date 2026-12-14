package com.umutk.pulse.extras.studio

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The magic eraser: what is painted over is filled in from around it, on the phone. MI-GAN (Picsart AI Research, MIT), the pipeline file
 * its author publishes on Hugging Face (about 28 MB; the same model FFmpegGUI uses for its quick eraser). It works on a 512 × 512 square
 * cut around the painted part, and only the painted part (softly edged) is put back, so the rest of the picture stays as it was.
 * The ONNX runtime is the one Remove background downloads.
 */
object MagicErase {
    private const val URL_MODEL = "https://huggingface.co/andraniksargsyan/migan/resolve/main/migan_pipeline_v2.onnx?download=true"
    private const val SIDE = 512
    private fun file(c: Context) = File(c.filesDir, "erase/migan_pipeline_v2.onnx")
    fun installed(c: Context) = file(c).length() > 20_000_000 && BgRemove.runtimeOk(c)

    suspend fun download(c: Context, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val tmp = File(c.filesDir, "erase/model.part")
        runCatching {
            tmp.parentFile?.mkdirs()
            if (file(c).length() <= 20_000_000) {
                val conn = URL(URL_MODEL).openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                conn.getInputStream().use { i -> tmp.outputStream().use { o ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; onProgress(.6f * (done.toFloat() / total).coerceIn(0f, 1f)) }
                } }
                check(tmp.length() > 20_000_000 && tmp.renameTo(file(c)))
            }
            if (!BgRemove.runtimeOk(c)) BgRemove.fetchRuntime(c) { onProgress(.6f + .4f * it) }
            onProgress(1f)
            true
        }.getOrElse { tmp.delete(); false }
    }

    @Volatile private var session: OrtSession? = null
    private fun open(c: Context): OrtSession? = session ?: runCatching {
        BgRemove.loadRuntime(c)
        OrtEnvironment.getEnvironment().createSession(file(c).absolutePath, OrtSession.SessionOptions().apply { setIntraOpNumThreads(4) })
    }.getOrNull()?.also { session = it }

    /**
     * [src] with the stroke ([pts], [width] in picture pixels) filled in. Null when the model cannot run. A new bitmap; [src] is untouched.
     */
    fun erase(c: Context, src: Bitmap, pts: List<android.graphics.PointF>, width: Float): Bitmap? {
        if (pts.isEmpty()) return null
        val s = open(c) ?: return null
        val w = src.width; val h = src.height
        // the painted part, as a mask the size of the picture
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        val path = Path().apply { moveTo(pts[0].x, pts[0].y); if (pts.size == 1) lineTo(pts[0].x + .1f, pts[0].y); for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y) }
        Canvas(mask).drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = width * 1.15f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; color = android.graphics.Color.WHITE })
        // a square around it, three times its size (what is around tells the model what to draw), inside the picture
        var l = w; var t = h; var r = 0; var b = 0
        for (p in pts) { l = min(l, p.x.toInt()); t = min(t, p.y.toInt()); r = max(r, p.x.toInt()); b = max(b, p.y.toInt()) }
        val pad = width.roundToInt() + 2
        l -= pad; t -= pad; r += pad; b += pad
        val side = (max(r - l, b - t) * 3).coerceAtLeast(SIDE / 2).coerceAtMost(max(w, h))
        val cx = (l + r) / 2; val cy = (t + b) / 2
        val box = Rect((cx - side / 2).coerceIn(0, max(0, w - side)), (cy - side / 2).coerceIn(0, max(0, h - side)), 0, 0).apply { right = min(w, left + side); bottom = min(h, top + side) }
        val crop = Bitmap.createScaledBitmap(Bitmap.createBitmap(src.copy(Bitmap.Config.ARGB_8888, false), box.left, box.top, box.width(), box.height()), SIDE, SIDE, true)
        val mcrop = Bitmap.createScaledBitmap(Bitmap.createBitmap(mask, box.left, box.top, box.width(), box.height()), SIDE, SIDE, true)
        val px = IntArray(SIDE * SIDE); crop.getPixels(px, 0, SIDE, 0, 0, SIDE, SIDE)
        val mp = IntArray(SIDE * SIDE); mcrop.copy(Bitmap.Config.ARGB_8888, false).getPixels(mp, 0, SIDE, 0, 0, SIDE, SIDE)
        val hole = BooleanArray(SIDE * SIDE) { (mp[it] ushr 24) > 20 }
        val plane = SIDE * SIDE
        val env = OrtEnvironment.getEnvironment()
        val img = ByteBuffer.allocateDirect(3 * plane).order(ByteOrder.nativeOrder())
        for (ch in 0 until 3) { val sh = 16 - 8 * ch; for (i in 0 until plane) img.put(((px[i] shr sh) and 0xFF).toByte()) }
        img.rewind()
        val known = ByteBuffer.allocateDirect(plane).order(ByteOrder.nativeOrder())
        for (i in 0 until plane) known.put((if (hole[i]) 0 else 255).toByte())
        known.rewind()
        val names = s.inputNames.toList()
        val maskName = names.firstOrNull { it.contains("mask", true) } ?: names.last()
        val imgName = names.firstOrNull { it != maskName } ?: names.first()
        val made = OnnxTensor.createTensor(env, img, longArrayOf(1, 3, SIDE.toLong(), SIDE.toLong()), OnnxJavaType.UINT8).use { ti ->
            OnnxTensor.createTensor(env, known, longArrayOf(1, 1, SIDE.toLong(), SIDE.toLong()), OnnxJavaType.UINT8).use { tm ->
                s.run(mapOf(imgName to ti, maskName to tm)).use { res ->
                    val o = res.get(0) as OnnxTensor
                    val v: FloatArray = if (o.info.type == OnnxJavaType.UINT8) { val bb = o.byteBuffer; FloatArray(bb.remaining()) { (bb.get(it).toInt() and 0xFF).toFloat() } }
                    else { val fb = o.floatBuffer; FloatArray(fb.remaining()).also { fb.get(it) }.also { a -> if ((a.maxOrNull() ?: 0f) <= 1.5f) for (i in a.indices) a[i] *= 255f } }
                    if (v.size < 3 * plane) return null
                    IntArray(plane) { i -> (0xFF shl 24) or (v[i].toInt().coerceIn(0, 255) shl 16) or (v[plane + i].toInt().coerceIn(0, 255) shl 8) or v[2 * plane + i].toInt().coerceIn(0, 255) }
                }
            }
        }
        // back to the box's size, then only the painted part (with a soft edge) goes into a copy of the picture; the alpha of the picture is kept
        val back = Bitmap.createScaledBitmap(Bitmap.createBitmap(made, SIDE, SIDE, Bitmap.Config.ARGB_8888), box.width(), box.height(), true)
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val bw = box.width(); val bh = box.height()
        val orig = IntArray(bw * bh); out.getPixels(orig, 0, bw, box.left, box.top, bw, bh)
        val fill = IntArray(bw * bh); back.getPixels(fill, 0, bw, 0, 0, bw, bh)
        val soft = Bitmap.createBitmap(mask, box.left, box.top, bw, bh).let { m -> android.graphics.Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(m, max(1, bw / 4), max(1, bh / 4), true), bw, bh, true) }
        val hard = IntArray(bw * bh); Bitmap.createBitmap(mask, box.left, box.top, bw, bh).copy(Bitmap.Config.ARGB_8888, false).getPixels(hard, 0, bw, 0, 0, bw, bh)
        val sm = IntArray(bw * bh); soft.copy(Bitmap.Config.ARGB_8888, false).getPixels(sm, 0, bw, 0, 0, bw, bh)
        for (i in orig.indices) {
            val a = max(hard[i] ushr 24, min(255, (sm[i] ushr 24) * 2)) / 255f
            if (a <= 0f) continue
            val o = orig[i]; val f = fill[i]
            fun mix(sh: Int) = (((o shr sh) and 0xFF) * (1 - a) + ((f shr sh) and 0xFF) * a).toInt().coerceIn(0, 255)
            orig[i] = (o and 0xFF000000.toInt()) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
        }
        out.setPixels(orig, 0, bw, box.left, box.top, bw, bh)
        return out
    }
}
