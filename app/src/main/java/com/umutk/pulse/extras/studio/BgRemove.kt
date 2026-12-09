package com.umutk.pulse.extras.studio

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * PhotoCraft's Remove Background, on the phone: U²-Net (the small u2netp, about 4.6 MB, Apache 2.0, from the rembg project) finds the subject,
 * and its mask becomes the layer's transparency. The model and the ONNX runtime's native part are downloaded on first use
 * (the runtime is shared with Circle to Search's handwriting reader).
 */
object BgRemove {
    private const val MODEL = "https://github.com/danielgatis/rembg/releases/download/v0.0.0/u2netp.onnx"
    private const val ORT_AAR = "https://repo1.maven.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.19.2/onnxruntime-android-1.19.2.aar"
    private const val S = 320
    private fun dir(c: Context) = File(c.filesDir, "bgremove")
    private fun model(c: Context) = File(dir(c), "u2netp.onnx")
    // the same folder as the handwriting reader's runtime: a library is loaded once per process from one place
    private fun libDir(c: Context) = File(c.filesDir, "hwocr/lib")

    private fun libOk(c: Context) = File(libDir(c), "libonnxruntime.so").length() > 1_000_000 && File(libDir(c), "libonnxruntime4j_jni.so").length() > 10_000
    fun installed(c: Context) = model(c).length() > 1_000_000 && libOk(c)
    fun delete(c: Context) { dir(c).deleteRecursively(); session = null }

    suspend fun download(c: Context, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            dir(c).mkdirs()
            if (model(c).length() < 1_000_000) {
                val tmp = File(dir(c), "model.part")
                val conn = URL(MODEL).openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                conn.getInputStream().use { i -> tmp.outputStream().use { o ->
                    val buf = ByteArray(64 * 1024); var done = 0L
                    while (true) { val n = i.read(buf); if (n < 0) break; o.write(buf, 0, n); done += n; onProgress(.2f * (done.toFloat() / total).coerceIn(0f, 1f)) }
                } }
                check(tmp.length() > 1_000_000 && tmp.renameTo(model(c)))
            }
            if (!libOk(c)) {
                val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it in setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86") } ?: error("abi")
                libDir(c).mkdirs()
                val ac = URL(ORT_AAR).openConnection().apply { connectTimeout = 20000; readTimeout = 30000 }
                val at = ac.contentLengthLong.coerceAtLeast(1L)
                var got = 0L
                val counting = object : java.io.FilterInputStream(ac.getInputStream()) {
                    override fun read(b: ByteArray, off: Int, len: Int): Int { val n = super.read(b, off, len); if (n > 0) { got += n; onProgress(.2f + .8f * (got.toFloat() / at).coerceIn(0f, 1f)) }; return n }
                }
                java.util.zip.ZipInputStream(counting.buffered()).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        if (e.name.startsWith("jni/$abi/") && e.name.endsWith(".so")) File(libDir(c), e.name.substringAfterLast('/')).outputStream().use { z.copyTo(it) }
                    }
                }
                check(libOk(c)) { "runtime" }
            }
            onProgress(1f); session = null
            true
        }.getOrElse { File(dir(c), "model.part").delete(); false }
    }

    @Volatile private var session: OrtSession? = null
    @Volatile private var libsReady = false
    private fun loadLibs(c: Context) {
        if (libsReady) return
        addLibraryDir(BgRemove::class.java.classLoader!!, libDir(c))
        System.load(File(libDir(c), "libonnxruntime.so").absolutePath)
        System.load(File(libDir(c), "libonnxruntime4j_jni.so").absolutePath)
        libsReady = true
    }
    private fun addLibraryDir(cl: ClassLoader, dir: File) {
        val pl = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }.get(cl)
        val cls = pl.javaClass
        val dirsF = cls.getDeclaredField("nativeLibraryDirectories").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") val dirs = (dirsF.get(pl) as List<File>).toMutableList()
        if (dirs.none { it == dir }) dirs.add(0, dir) else return
        dirsF.set(pl, dirs)
        val sysF = cls.getDeclaredField("systemNativeLibraryDirectories").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") val all = ArrayList(dirs).apply { addAll(sysF.get(pl) as List<File>) }
        val elements = if (android.os.Build.VERSION.SDK_INT >= 26) cls.getDeclaredMethod("makePathElements", List::class.java).apply { isAccessible = true }.invoke(null, all)
        else cls.getDeclaredMethod("makePathElements", List::class.java, File::class.java, List::class.java).apply { isAccessible = true }.invoke(null, all, null, ArrayList<java.io.IOException>())
        cls.getDeclaredField("nativeLibraryPathElements").apply { isAccessible = true }.set(pl, elements)
    }
    private fun open(c: Context): OrtSession? = session ?: runCatching {
        loadLibs(c)
        OrtEnvironment.getEnvironment().createSession(model(c).absolutePath, OrtSession.SessionOptions().apply { setIntraOpNumThreads(4) })
    }.getOrNull()?.also { session = it }

    /** The subject's mask of [src] (0..1 per pixel, at the picture's own size), or null when the model cannot run. */
    fun mask(c: Context, src: Bitmap): FloatArray? {
        val s = open(c) ?: return null
        val small = Bitmap.createScaledBitmap(src.copy(Bitmap.Config.ARGB_8888, false), S, S, true)
        val px = IntArray(S * S); small.getPixels(px, 0, S, 0, 0, S, S)
        val mean = floatArrayOf(.485f, .456f, .406f); val std = floatArrayOf(.229f, .224f, .225f)
        var mx = 1f; for (p in px) mx = max(mx, max((p shr 16) and 0xff, max((p shr 8) and 0xff, p and 0xff)).toFloat())
        val buf = FloatBuffer.allocate(3 * S * S)
        for (ch in 0..2) for (i in 0 until S * S) { val v = ((px[i] shr (16 - 8 * ch)) and 0xff) / mx; buf.put((v - mean[ch]) / std[ch]) }
        buf.rewind()
        val env = OrtEnvironment.getEnvironment()
        val out = OnnxTensor.createTensor(env, buf, longArrayOf(1, 3, S.toLong(), S.toLong())).use { t ->
            s.run(mapOf(s.inputNames.first() to t)).use { r ->
                @Suppress("UNCHECKED_CAST") val a = (r[0].value as Array<Array<Array<FloatArray>>>)[0][0]
                FloatArray(S * S) { a[it / S][it % S] }
            }
        }
        var lo = Float.MAX_VALUE; var hi = -Float.MAX_VALUE; for (v in out) { lo = min(lo, v); hi = max(hi, v) }
        val k = if (hi - lo > 1e-6f) 1f / (hi - lo) else 1f
        // the 320 × 320 mask stretched back over the picture (bilinear)
        val w = src.width; val h = src.height; val m = FloatArray(w * h)
        for (y in 0 until h) { val fy = (y + .5f) * S / h - .5f; val y0 = fy.toInt().coerceIn(0, S - 1); val y1 = (y0 + 1).coerceAtMost(S - 1); val ty = (fy - y0).coerceIn(0f, 1f)
            for (x in 0 until w) { val fx = (x + .5f) * S / w - .5f; val x0 = fx.toInt().coerceIn(0, S - 1); val x1 = (x0 + 1).coerceAtMost(S - 1); val tx = (fx - x0).coerceIn(0f, 1f)
                val a = out[y0 * S + x0] + (out[y0 * S + x1] - out[y0 * S + x0]) * tx; val b = out[y1 * S + x0] + (out[y1 * S + x1] - out[y1 * S + x0]) * tx
                m[y * w + x] = ((a + (b - a) * ty - lo) * k).coerceIn(0f, 1f) } }
        return m
    }

    /** [src] with everything but the subject made transparent (the edge stays soft). */
    fun cut(c: Context, src: Bitmap): Bitmap? {
        val m = mask(c, src) ?: return null
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.copy(Bitmap.Config.ARGB_8888, false).getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) { val a = (px[i] ushr 24) * ((m[i] - .1f) / .8f).coerceIn(0f, 1f); px[i] = (a.toInt() shl 24) or (px[i] and 0xffffff) }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }
}
