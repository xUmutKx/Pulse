package com.umutk.pulse.extras.camera

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * The optional AI alignment of Pulse Camera: Photon camera's FlowNet-v2 (eszdman/photoncamera, GPL-3) run with ncnn on the CPU.
 * Nothing of it is in the APK: the library and the model (a 39 MB download) come from Pulse's release flow-1 only when the person downloads them in the
 * camera's settings, are checked against the sums below and can be deleted there again. Built by .github/workflows/flownet.yml.
 */
object FlowPack {
    // SHA-256 of the unpacked files of release flow-1 (from its notes and the build log); a rebuilt release needs new sums here
    private const val SHA_SO = "36579d5e78f3c51ac10cc44526b820d7e3304fda29cc666c5e04515f2de23c6f"
    /** the same library for 32-bit phones (armeabi-v7a) */
    private const val SHA_SO32 = "a0a824bda84b7f3adb54aaa8595150496af7a916faee0cee87f35cb5156b1ce0"
    private const val SHA_PARAM = "05262ed1bc68a3551ef5ddde9322f687d18e36d01f3c8b5bb04181b31c375e8f"
    private const val SHA_BIN = "aff91364cbb5a31ef18784a301a8f1a789357c19b86f3b7fd891a44c9989f16d"
    private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/flow-1/"
    /** asset name to (file on the phone, SHA-256 of the unpacked file) */
    private val is64 get() = Build.VERSION.SDK_INT >= 23 && android.os.Process.is64Bit()
    private val FILES = listOf(
        if (is64) Triple("pulseflow-arm64-v8a.so.gz", "libpulseflow.so", SHA_SO) else Triple("pulseflow-armeabi-v7a.so.gz", "libpulseflow.so", SHA_SO32),
        Triple("flownet.param", "flownet.param", SHA_PARAM),
        Triple("flownet.bin.gz", "flownet.bin", SHA_BIN),
    )
    /** what the download weighs (the model unpacks to 43 MB) */
    const val SIZE_MB = 39

    /** ARM phones, 64-bit and 32-bit (a build of its own for each). */
    val supported get() = Build.VERSION.SDK_INT >= 24 && Build.SUPPORTED_ABIS.contains(if (is64) "arm64-v8a" else "armeabi-v7a")

    fun dir(c: Context) = File(c.filesDir, "flownet")
    fun file(c: Context, name: String) = File(dir(c), name)
    fun installed(c: Context) = File(dir(c), "ok").isFile && FILES.all { file(c, it.second).length() > 0 }

    fun delete(c: Context) { FlowNet.close(); dir(c).deleteRecursively() }

    private fun sha(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n <= 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Downloads and checks the three files; [progress] goes 0..1 over the whole download. False when anything failed (nothing half is kept). */
    suspend fun download(c: Context, progress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val d = dir(c).apply { mkdirs() }
        File(d, "ok").delete()
        runCatching {
            // the sizes first, so the bar covers all three files
            var done = 0L
            val sizes = FILES.map { it.first }.map { a -> runCatching { (URL(BASE + a).openConnection() as HttpURLConnection).run { requestMethod = "HEAD"; instanceFollowRedirects = true; connectTimeout = 15_000; contentLengthLong.also { disconnect() } } }.getOrDefault(-1L) }
            val total = sizes.filter { it > 0 }.sum().coerceAtLeast(1)
            for ((asset, name, want) in FILES) {
                val out = File(d, name)
                if (out.isFile && sha(out) == want) { done += sizes[FILES.indexOfFirst { it.first == asset }].coerceAtLeast(0); continue }
                val tmp = File(d, "$name.part")
                val conn = URL(BASE + asset).openConnection() as HttpURLConnection
                conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
                try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    val counted = object : java.io.FilterInputStream(conn.inputStream.buffered(256 * 1024)) {
                        override fun read(b: ByteArray, off: Int, len: Int): Int { val n = super.read(b, off, len); if (n > 0) { done += n; progress((done.toFloat() / total).coerceIn(0f, 1f)) }; return n }
                    }
                    val src = if (asset.endsWith(".gz")) GZIPInputStream(counted, 64 * 1024) else counted
                    src.use { i -> tmp.outputStream().use { o -> i.copyTo(o, 256 * 1024) } }
                } finally { conn.disconnect() }
                if (sha(tmp) != want) { tmp.delete(); error("$name is not the expected file") }
                out.delete(); if (!tmp.renameTo(out)) { tmp.copyTo(out, true); tmp.delete() }
            }
            File(d, "ok").writeText("1")
            progress(1f)
            true
        }.getOrElse { android.util.Log.w("FlowPack", "download failed", it); false }
    }
}

/** FlowNet-v2: the motion between two frames, pixel by pixel. The model sees both at 512 x 384. */
object FlowNet {
    const val W = 512
    const val H = 384
    @Volatile private var handle = 0L

    @JvmStatic private external fun nOpen(param: String, bin: String, threads: Int): Long
    @JvmStatic private external fun nFlow(h: Long, a: FloatArray, b: FloatArray, out: FloatArray): Boolean
    @JvmStatic private external fun nClose(h: Long)

    /** Loads the downloaded library and model once (slow the first time: call it off the main thread). Null when it is not downloaded or did not load. */
    @Synchronized fun get(c: Context): FlowNet? {
        if (handle != 0L) return this
        if (!FlowPack.supported || !FlowPack.installed(c)) return null
        return runCatching {
            System.load(FlowPack.file(c, "libpulseflow.so").absolutePath)
            handle = nOpen(FlowPack.file(c, "flownet.param").absolutePath, FlowPack.file(c, "flownet.bin").absolutePath, Runtime.getRuntime().availableProcessors().coerceIn(2, 8))
            if (handle != 0L) this else null
        }.getOrElse { android.util.Log.w("FlowNet", "could not load", it); null }
    }

    @Synchronized fun close() { if (handle != 0L) runCatching { nClose(handle) }; handle = 0L }

    /**
     * The model's picture of a frame: planar B, G, R in 0..255. A portrait frame is turned on its side (the model is 512 wide, 384 high),
     * so its long side is the model's long side.
     */
    fun input(px: IntArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(W * H * 3); val plane = W * H
        val portrait = h > w
        for (my in 0 until H) for (mx in 0 until W) {
            val fx: Int; val fy: Int
            if (!portrait) { fx = ((mx + .5f) * w / W).toInt().coerceIn(0, w - 1); fy = ((my + .5f) * h / H).toInt().coerceIn(0, h - 1) }
            else { fy = ((mx + .5f) * h / W).toInt().coerceIn(0, h - 1); fx = ((my + .5f) * w / H).toInt().coerceIn(0, w - 1) }
            val c = px[fy * w + fx]; val i = my * W + mx
            out[i] = (c and 255).toFloat(); out[plane + i] = (c shr 8 and 255).toFloat(); out[2 * plane + i] = (c shr 16 and 255).toFloat()
        }
        return out
    }

    /** The flow from [ref] to [alt] (both from [input]): channel 0 is x, channel 1 is y, in model pixels; null when the model failed. */
    @Synchronized fun flow(ref: FloatArray, alt: FloatArray): FloatArray? {
        val h = handle; if (h == 0L) return null
        val out = FloatArray(W * H * 2)
        return if (runCatching { nFlow(h, ref, alt, out) }.getOrDefault(false)) out else null
    }
}
