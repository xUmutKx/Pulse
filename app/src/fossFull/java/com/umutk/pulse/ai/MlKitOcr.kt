package com.umutk.pulse.ai

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * ML Kit's bundled Latin text model, on the phone (the reader TextGrab uses): found by [Ocr] by name. Its native library (10 MB) is not in the APK:
 * it is downloaded once from Pulse's own release (no Play services needed), checked, and added to the app's library path.
 */
@Keep
class MlKitOcr : OcrEngine {
    // made on first use and closed again by [release], so an idle Circle to Search does not keep the model in memory
    @Volatile private var client: com.google.mlkit.vision.text.TextRecognizer? = null
    private val rec: com.google.mlkit.vision.text.TextRecognizer
        @Synchronized get() = client ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also { client = it }

    private val busy = java.util.concurrent.atomic.AtomicInteger(0)
    /** Not while a read is running (a closed recognizer fails it). */
    @Synchronized override fun release() { if (busy.get() > 0) return; client?.let { runCatching { it.close() } }; client = null }

    private object Native {
        private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/ocr-lib-17/"
        private val SHA = mapOf(
            "arm64-v8a" to "fa41d509a661e8aa8b3e3ac1a28541f8823f308414fcad733fe26d61feea2646",
            "armeabi-v7a" to "06b9e2f587e401c6446aa0db344bb31b622957a2d04aa4eac03cde8b3a6ed78a",
            "x86_64" to "3ddffb498b60f7f9512e341d4ee3abe4e1580c4fd65ef9b2c8ce9e490de467d8",
        )
        @Volatile var ready = false
        @Volatile private var failedAt = 0L

        private fun sha256(f: java.io.File): String {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n <= 0) break; md.update(b, 0, n) } }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        /** The library is on the phone and loaded (downloads it the first time; blocking, so off the main thread). */
        @Synchronized fun ensure(c: Context): Boolean {
            if (ready) return true
            // the library the system put in the APK's own folder (an older build) needs nothing
            if (runCatching { System.loadLibrary("mlkit_google_ocr_pipeline") }.isSuccess) { ready = true; return true }
            if (System.currentTimeMillis() - failedAt < 10 * 60_000L) return false
            val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull { it in SHA } ?: return false
            val dir = java.io.File(c.filesDir, "ocrlib").apply { mkdirs() }
            val so = java.io.File(dir, "libmlkit_google_ocr_pipeline.so")
            return runCatching {
                if (!so.isFile || sha256(so) != SHA[abi]) {
                    val tmp = java.io.File(dir, "lib.part")
                    val conn = java.net.URL(BASE + "ocr-$abi.so.gz").openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
                    try {
                        if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                        java.util.zip.GZIPInputStream(conn.inputStream.buffered()).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                    } finally { conn.disconnect() }
                    if (sha256(tmp) != SHA[abi]) { tmp.delete(); error("not the expected library") }
                    so.delete(); if (!tmp.renameTo(so)) { tmp.copyTo(so, true); tmp.delete() }
                }
                so.setReadOnly()
                addLibraryDir(MlKitOcr::class.java.classLoader!!, dir)
                System.load(so.absolutePath)
                ready = true
                true
            }.getOrElse { android.util.Log.w("Ocr", "text library", it); failedAt = System.currentTimeMillis(); false }
        }

        /** Puts [dir] first in the class loader's library folders, so ML Kit's own System.loadLibrary finds the downloaded library. */
        private fun addLibraryDir(cl: ClassLoader, dir: java.io.File) {
            val plField = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }
            val pl = plField.get(cl)
            val cls = pl.javaClass
            val dirsF = cls.getDeclaredField("nativeLibraryDirectories").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val dirs = (dirsF.get(pl) as List<java.io.File>).toMutableList()
            if (dirs.none { it == dir }) dirs.add(0, dir)
            dirsF.set(pl, dirs)
            val sysF = cls.getDeclaredField("systemNativeLibraryDirectories").apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST") val all = ArrayList(dirs).apply { addAll(sysF.get(pl) as List<java.io.File>) }
            val elements = if (android.os.Build.VERSION.SDK_INT >= 26) {
                cls.getDeclaredMethod("makePathElements", List::class.java).apply { isAccessible = true }.invoke(null, all)
            } else {
                cls.getDeclaredMethod("makePathElements", List::class.java, java.io.File::class.java, List::class.java).apply { isAccessible = true }.invoke(null, all, null, ArrayList<java.io.IOException>())
            }
            cls.getDeclaredField("nativeLibraryPathElements").apply { isAccessible = true }.set(pl, elements)
        }
    }

    override suspend fun read(c: Context, bmp: Bitmap): String? {
        if (!kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Native.ensure(c.applicationContext) }) return null
        return readNow(bmp)
    }

    private suspend fun readNow(bmp: Bitmap): String? = suspendCancellableCoroutine { k ->
        runCatching {
            busy.incrementAndGet()
            rec.process(InputImage.fromBitmap(bmp, 0))
                .addOnCompleteListener { busy.decrementAndGet() }
                .addOnSuccessListener { if (k.isActive) k.resume(it.text.takeIf { t -> t.isNotBlank() }) }
                .addOnFailureListener { if (k.isActive) k.resume(null) }
        }.onFailure { if (k.isActive) k.resume(null) }
    }

    override fun warmUp() {
        // the first warm-up fetches the library in the background, so the first search has it
        if (!Native.ready) {
            val app = runCatching { Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as Context }.getOrNull() ?: return
            Thread { Native.ensure(app) }.start()
            return
        }
        runCatching {
            val b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
            rec.process(InputImage.fromBitmap(b, 0)).addOnCompleteListener { b.recycle() }
        }
    }

    override suspend fun words(c: Context, bmp: Bitmap): List<OcrWordBox>? {
        if (!kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Native.ensure(c.applicationContext) }) return null
        return wordsNow(bmp)
    }

    private suspend fun wordsNow(bmp: Bitmap): List<OcrWordBox>? = suspendCancellableCoroutine { k ->
        runCatching {
            busy.incrementAndGet()
            rec.process(InputImage.fromBitmap(bmp, 0))
                .addOnCompleteListener { busy.decrementAndGet() }
                .addOnSuccessListener { res ->
                    val out = ArrayList<OcrWordBox>()
                    var line = 0
                    res.textBlocks.forEach { b -> b.lines.forEach { l ->
                        l.elements.forEach { e -> e.boundingBox?.let { r -> out.add(OcrWordBox(e.text, android.graphics.RectF(r), line, e.confidence)) } }
                        line++
                    } }
                    if (k.isActive) k.resume(out.takeIf { it.isNotEmpty() })
                }
                .addOnFailureListener { if (k.isActive) k.resume(null) }
        }.onFailure { if (k.isActive) k.resume(null) }
    }
}
