package com.umutk.pulse.extras.goodlock

import android.content.Context
import android.content.Intent
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads a Good Lock module inside Pulse from Samsung's own store server (the same service the version check reads,
 * which also names the APK of its newest build), then hands the file to Pulse's installer. Null when the store gives no link
 * or the file is not that module; the caller then opens the module's APKMirror page in the browser.
 */
internal object ModuleDownload {
    /** Blocking: call off the main thread. [onProgress] gets 0..1, or -1 while the size is unknown. */
    fun fetch(c: Context, pkg: String, onProgress: (Float) -> Unit): File? {
        val dir = File(c.externalCacheDir ?: c.cacheDir, "goodlock").apply { mkdirs() }
        dir.listFiles()?.forEach { if (it.name.startsWith("$pkg-")) it.delete() }
        val url = runCatching { link(pkg) }.getOrNull() ?: return null
        val f = File(dir, "$pkg-${System.currentTimeMillis()}.apk")
        val ok = runCatching { download(url, f, onProgress) }.getOrDefault(false) &&
            runCatching { c.packageManager.getPackageArchiveInfo(f.path, 0)?.packageName == pkg }.getOrDefault(false)
        if (!ok) { f.delete(); return null }
        return f
    }

    /** Opens Pulse's installer (root installs quietly, otherwise the system asks). */
    fun install(c: Context, f: File) {
        runCatching {
            c.startActivity(Intent().setClassName(c, "com.umutk.pulse.features.InstallActivity")
                .putStringArrayListExtra("apks", arrayListOf(f.path)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun link(pkg: String): String? {
        val model = if (android.os.Build.MANUFACTURER.equals("samsung", true)) android.os.Build.MODEL else "SM-S918B"
        val cn = URL("https://vas.samsungapps.com/stub/stubDownload.as?appId=$pkg&deviceId=$model&mcc=450&mnc=11&csc=TUR&sdkVer=${android.os.Build.VERSION.SDK_INT}&pd=0&systemId=1&callerId=com.sec.android.app.samsungapps&abiType=64&extuk=0191d6627f38685f")
            .openConnection() as HttpURLConnection
        cn.connectTimeout = 10_000; cn.readTimeout = 15_000
        val xml = try { if (cn.responseCode != 200) return null; cn.inputStream.bufferedReader().use { it.readText() } } finally { cn.disconnect() }
        if (Regex("<resultCode>(\\d+)</resultCode>").find(xml)?.groupValues?.get(1) != "1") return null
        return Regex("<downloadURI>\\s*(?:<!\\[CDATA\\[)?(.*?)(?:]]>)?\\s*</downloadURI>", RegexOption.DOT_MATCHES_ALL).find(xml)
            ?.groupValues?.get(1)?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
    }

    private fun download(url: String, f: File, onProgress: (Float) -> Unit): Boolean {
        val cn = URL(url).openConnection() as HttpURLConnection
        cn.connectTimeout = 15_000; cn.readTimeout = 30_000; cn.instanceFollowRedirects = true
        try {
            if (cn.responseCode != 200 || cn.contentType.orEmpty().startsWith("text/")) return false
            val total = cn.contentLengthLong
            var got = 0L; var last = 0L
            onProgress(if (total > 0) 0f else -1f)
            cn.inputStream.use { inp ->
                f.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = inp.read(buf); if (n < 0) break
                        out.write(buf, 0, n); got += n
                        if (total > 0 && got - last > 256 * 1024) { last = got; onProgress(got.toFloat() / total) }
                    }
                }
            }
            return got > 0 && (total <= 0 || got == total)
        } finally { cn.disconnect() }
    }
}
