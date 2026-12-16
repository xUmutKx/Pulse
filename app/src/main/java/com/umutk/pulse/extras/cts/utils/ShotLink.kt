package com.umutk.pulse.extras.cts.utils

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightshot-style sharing: the picked part (or the whole capture) is put on a public picture host and its link comes back,
 * to be copied. catbox.moe keeps it; 0x0.st is the second place when catbox does not answer.
 */
object ShotLink {
    private fun png(b: Bitmap): ByteArray = ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    private fun multipart(url: String, fields: List<Pair<String, String>>, fileField: String, data: ByteArray): String? {
        val boundary = "----pulse" + System.nanoTime()
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 60000
            c.setRequestProperty("User-Agent", "Pulse/1.0")
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            c.outputStream.use { o ->
                fun w(s: String) = o.write(s.toByteArray())
                for ((k, v) in fields) w("--$boundary\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n")
                w("--$boundary\r\nContent-Disposition: form-data; name=\"$fileField\"; filename=\"shot.png\"\r\nContent-Type: image/png\r\n\r\n")
                o.write(data)
                w("\r\n--$boundary--\r\n")
            }
            if (c.responseCode !in 200..299) return null
            c.inputStream.bufferedReader().readText().trim().takeIf { it.startsWith("https://") && !it.contains(' ') }
        } catch (_: Exception) { null } finally { c.disconnect() }
    }

    /** Uploads [b] and returns its public link, or null when no host took it. Runs on the caller's (background) thread. */
    fun upload(b: Bitmap): String? {
        val data = png(b)
        return multipart("https://catbox.moe/user/api.php", listOf("reqtype" to "fileupload"), "fileToUpload", data)
            ?: multipart("https://0x0.st", emptyList(), "file", data)
    }
}
