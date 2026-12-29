package com.umutk.pulse.extras.music

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

/**
 * Which song a few seconds of sound are. The sound is boiled down to its loudest points (where, how high, how strong: SongRec's signature, GPL-3.0),
 * only these points are sent, never the sound itself, and the answer names the song and the second of it that was heard.
 */
internal object SongPrint {
    const val RATE = 16_000
    class Hit(val title: String, val artist: String, val cover: String?, /** Where in the song the piece begins, in milliseconds. */ val atMs: Long, val key: String)

    private class Peak(val pass: Int, val mag: Int, val bin: Int)
    private val window = FloatArray(2048) { (.5 - .5 * cos(2 * PI * (it + 1) / 2049)).toFloat() }

    /** The signature of [pcm] (one channel, [RATE] a second), as the address the service takes. */
    fun uri(pcm: ShortArray): String {
        val ring = FloatArray(2048); var at = 0
        val plain = Array(256) { FloatArray(1025) }; val wide = Array(256) { FloatArray(1025) }; var n = 0
        val bands = Array(4) { ArrayList<Peak>() }
        val re = FloatArray(2048); val im = FloatArray(2048)
        var from = 0
        while (from + 128 <= pcm.size) {
            for (i in 0 until 128) ring[(at + i) and 2047] = pcm[from + i].toFloat()
            at = (at + 128) and 2047; from += 128
            for (i in 0 until 2048) { re[i] = ring[(i + at) and 2047] * window[i]; im[i] = 0f }
            fft(re, im)
            val now = plain[n and 255]; for (i in 0..1024) now[i] = max((re[i] * re[i] + im[i] * im[i]) / 131072f, 1e-10f)
            val w = wide[n and 255]; System.arraycopy(now, 0, w, 0, 1025)
            for (i in 0..1022) w[i] = max(w[i], max(w[i + 1], w[i + 2]))
            for (i in 0..1024) { var m = w[i]; for (b in intArrayOf(1, 3, 6)) { val q = wide[(n - b) and 255]; q[i] = max(q[i], m); m = q[i] } }
            n++
            if (n < 46) continue
            val a = plain[(n - 46) and 255]; val b = wide[(n - 49) and 255]
            for (bin in 10..1014) {
                if (a[bin] < 1f / 64 || a[bin] < b[bin - 1]) continue
                var m = 0f; for (o in NEAR) m = max(m, b[bin + o]); if (a[bin] <= m) continue
                for (o in FAR) m = max(m, wide[(n + o) and 255][bin - 1]); if (a[bin] <= m) continue
                fun mag(v: Float) = ln(max(1f / 64, v)) * 1477.3f + 6144f
                val p = mag(a[bin]); val p0 = mag(a[bin - 1]); val p1 = mag(a[bin + 1]); val v = p * 2 - p0 - p1; if (v <= 0f) continue
                val fine = bin * 64 + ((p1 - p0) * 32 / v).toInt(); val hz = fine * (RATE / 2f / 1024f / 64f)
                val band = when (hz.toInt()) { in 250..519 -> 0; in 520..1449 -> 1; in 1450..3499 -> 2; in 3500..5500 -> 3; else -> continue }
                bands[band] += Peak(n - 46, p.toInt().coerceIn(0, 65535), fine.coerceIn(0, 65535))
            }
        }
        val body = ByteArrayOutputStream()
        fun ByteArrayOutputStream.i32(v: Int) { write(v); write(v shr 8); write(v shr 16); write(v ushr 24) }
        fun ByteArrayOutputStream.i16(v: Int) { write(v); write(v shr 8) }
        for ((k, l) in bands.withIndex()) {
            if (l.isEmpty()) continue
            val o = ByteArrayOutputStream(); var last = 0
            for (p in l) { if (p.pass - last >= 255) { o.write(255); o.i32(p.pass); last = p.pass }; o.write(p.pass - last); o.i16(p.mag); o.i16(p.bin); last = p.pass }
            body.i32(0x60030040 + k); body.i32(o.size()); body.write(o.toByteArray()); repeat((4 - o.size() % 4) % 4) { body.write(0) }
        }
        val size = body.size() + 8
        val rest = ByteArrayOutputStream().apply { i32(size); i32(0x94119c00.toInt()); repeat(3) { i32(0) }; i32(3 shl 27); repeat(2) { i32(0) }; i32((pcm.size + RATE * .24f).toInt()); i32((15 shl 19) + 0x40000); i32(0x40000000); i32(size); write(body.toByteArray()) }.toByteArray()
        val all = ByteArrayOutputStream().apply { i32(0xcafe2580.toInt()); i32(java.util.zip.CRC32().apply { update(rest) }.value.toInt()); write(rest) }.toByteArray()
        return "data:audio/vnd.shazam.sig;base64," + java.util.Base64.getEncoder().encodeToString(all)
    }
    private val NEAR = intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)
    private val FAR = intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)

    /** The song of [pcm], or null when nobody knows it. Blocking; throws when there is no connection. */
    fun ask(pcm: ShortArray): Hit? {
        val now = System.currentTimeMillis(); val a = java.util.UUID.randomUUID().toString().uppercase(); val b = java.util.UUID.randomUUID().toString().uppercase()
        val sent = JSONObject().put("geolocation", JSONObject().put("altitude", 300).put("latitude", 45).put("longitude", 2))
            .put("signature", JSONObject().put("samplems", pcm.size * 1000L / RATE).put("timestamp", now).put("uri", uri(pcm))).put("timestamp", now).put("timezone", "Europe/Paris")
        val c = URL("https://amp.shazam.com/discovery/v5/en/US/android/-/tag/$a/$b?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&video=v3").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 12000; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("Content-Language", "en_US"); c.setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 10)")
            c.outputStream.use { it.write(sent.toString().toByteArray()) }
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() }); val t = j.optJSONObject("track") ?: return null
            val title = t.optString("title"); if (title.isBlank()) return null
            return Hit(title, t.optString("subtitle"), t.optJSONObject("images")?.optString("coverart")?.ifBlank { null }, ((j.optJSONArray("matches")?.optJSONObject(0)?.optDouble("offset", 0.0) ?: 0.0) * 1000).toLong(), t.optString("key", title))
        } finally { c.disconnect() }
    }

    /** In place, the length a power of two. */
    fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size; var j = 0
        for (i in 1 until n) { var b = n shr 1; while (j and b != 0) { j = j xor b; b = b shr 1 }; j = j xor b; if (i < j) { val r = re[i]; re[i] = re[j]; re[j] = r; val q = im[i]; im[i] = im[j]; im[j] = q } }
        val t = turns(n); var len = 2
        while (len <= n) { val h = len / 2; val s = n / len; var i = 0
            while (i < n) { for (k in 0 until h) { val c = t[k * s * 2]; val d = t[k * s * 2 + 1]; val x = re[i + k + h] * c - im[i + k + h] * d; val y = re[i + k + h] * d + im[i + k + h] * c; re[i + k + h] = re[i + k] - x; im[i + k + h] = im[i + k] - y; re[i + k] += x; im[i + k] += y }; i += len }
            len = len shl 1 }
    }
    private val turn = java.util.concurrent.ConcurrentHashMap<Int, FloatArray>()
    private fun turns(n: Int) = turn.getOrPut(n) { FloatArray(n) { val a = -2 * PI * (it / 2) / n; if (it % 2 == 0) cos(a).toFloat() else sin(a).toFloat() } }
}
