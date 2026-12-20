package com.umutk.pulse.extras.maps

import android.content.Context
import java.io.File

/**
 * The map engine's native library (libmaplibre.so, about 3.7 MB packed) is not in the APK: it is downloaded once, the first time Maps opens, from Pulse's own
 * release (maplibre-lib-13.8.0), checked by its SHA-256 and loaded by path (the same way as ML Kit's text library). Other CPUs keep it inside.
 */
object MapNative {
    private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/maplibre-lib-13.8.0/"
    private const val ASSET = "maplibre-arm64-v8a.so.gz"
    private const val SHA = "afc899b956c15b17b88f238d893914349114235f27457265b3acaa5a0c50b8fb"
    @Volatile var ready = false
    @Volatile private var failedAt = 0L
    @Volatile var progress = -1f

    private fun sha256(f: File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n <= 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Null when the library is loaded, else why not. Blocking (the first time it downloads): off the main thread. */
    @Synchronized fun ensure(c: Context): String? {
        if (ready) return null
        // the library inside the APK (other CPUs, an older build) needs nothing
        if (runCatching { System.loadLibrary("maplibre") }.isSuccess) { ready = true; return null }
        if (android.os.Build.SUPPORTED_ABIS.none { it == "arm64-v8a" }) return "The map engine is missing"
        if (System.currentTimeMillis() - failedAt < 30_000L) return "The map engine could not be downloaded. Check the connection and try again."
        val dir = File(c.filesDir, "maplib").apply { mkdirs() }
        val so = File(dir, "libmaplibre.so")
        return runCatching {
            if (!so.isFile || sha256(so) != SHA) {
                val tmp = File(dir, "lib.part")
                val conn = java.net.URL(BASE + ASSET).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 15_000; conn.readTimeout = 30_000; conn.instanceFollowRedirects = true
                try {
                    if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
                    val total = conn.contentLengthLong
                    var got = 0L
                    java.util.zip.GZIPInputStream(object : java.io.FilterInputStream(conn.inputStream.buffered()) {
                        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) { got += it; if (total > 0) progress = got.toFloat() / total } }
                    }).use { z -> tmp.outputStream().use { o -> z.copyTo(o) } }
                } finally { conn.disconnect() }
                if (sha256(tmp) != SHA) { tmp.delete(); error("not the expected library") }
                so.delete(); if (!tmp.renameTo(so)) { tmp.copyTo(so, true); tmp.delete() }
            }
            so.setReadOnly()
            addLibraryDir(MapNative::class.java.classLoader!!, dir)
            System.load(so.absolutePath)
            ready = true; progress = -1f
            null
        }.getOrElse { android.util.Log.w("Maps", "map library", it); failedAt = System.currentTimeMillis(); progress = -1f; "The map engine could not be loaded: ${it.message}" }
    }

    /** Puts [dir] first in the class loader's library folders, so the map's own System.loadLibrary finds the downloaded library. */
    private fun addLibraryDir(cl: ClassLoader, dir: File) {
        val plField = dalvik.system.BaseDexClassLoader::class.java.getDeclaredField("pathList").apply { isAccessible = true }
        val pl = plField.get(cl)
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
}
