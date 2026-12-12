package com.umutk.pulse.features

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

/**
 * Song recognition with no key: the audio fingerprint is made on the phone (the open SongRec algorithm: 16 kHz, 2048-point FFT every 128 samples,
 * spread peaks in four frequency bands) and only that signature, a few KB, is sent to the public recognition service. No audio leaves the phone.
 */
object ShazamSig {
    private const val RATE = 16_000
    private val HANNING = FloatArray(2048) { (0.5 - 0.5 * cos(2 * PI * (it + 1) / 2049.0)).toFloat() }

    private class Peak(val pass: Int, val mag: Int, val bin: Int)

    /** The signature of [pcm] (16 kHz mono samples) as the service's data URI. */
    fun signature(pcm: ShortArray): String {
        val samples = ShortArray(2048); var sPos = 0
        val fft = Array(256) { FloatArray(1025) }; var fPos = 0
        val spread = Array(256) { FloatArray(1025) }; var spPos = 0; var spWritten = 0
        val bands = sortedMapOf<Int, MutableList<Peak>>()
        val re = DoubleArray(2048); val im = DoubleArray(2048)
        var i = 0
        while (i + 128 <= pcm.size) {
            // the newest 128 samples into the ring, then the FFT of the last 2048 (oldest first, Hann window)
            for (k in 0 until 128) samples[(sPos + k) and 2047] = pcm[i + k]
            sPos = (sPos + 128) and 2047
            for (k in 0 until 2048) { re[k] = samples[(sPos + k) and 2047] * HANNING[k].toDouble(); im[k] = 0.0 }
            fftInPlace(re, im)
            val out = fft[fPos]
            for (k in 0..1024) out[k] = max(((re[k] * re[k] + im[k] * im[k]) / (1 shl 17)).toFloat(), 1e-10f)
            fPos = (fPos + 1) and 255
            // spreading over frequency, then over time (1, 3 and 6 passes back)
            val sp = out.copyOf()
            for (p in 0..1022) sp[p] = max(sp[p], max(sp[p + 1], sp[p + 2]))
            // (as SongRec: the earlier frames take this one's peak; this frame keeps its own values, it does not take theirs back)
            // (as SongRec: the maximum carries on from pass to pass, 1 then 3 then 6 back)
            for (p in 0..1024) { var mv = sp[p]; for (back in intArrayOf(1, 3, 6)) {
                val former = spread[(spPos - back) and 255]
                mv = max(former[p], mv); former[p] = mv
            } }
            System.arraycopy(sp, 0, spread[spPos], 0, 1025)
            spPos = (spPos + 1) and 255; spWritten++
            if (spWritten >= 46) recognise(fft[(fPos - 46) and 255], spread, spPos, spWritten, bands)
            i += 128
        }
        return "data:audio/vnd.shazam.sig;base64," + android.util.Base64.encodeToString(encode(bands, pcm.size), android.util.Base64.NO_WRAP)
    }

    private fun recognise(f46: FloatArray, spread: Array<FloatArray>, spPos: Int, written: Int, bands: MutableMap<Int, MutableList<Peak>>) {
        val f49 = spread[(spPos - 49) and 255]
        for (b in 10..1014) {
            if (f46[b] < 1f / 64f || f46[b] < f49[b - 1]) continue
            var mx = 0f
            for (o in intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)) mx = max(mx, f49[b + o])
            if (f46[b] <= mx) continue
            for (o in intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)) mx = max(mx, spread[(spPos + o) and 255][b - 1])
            if (f46[b] <= mx) continue
            // log of the magnitude, the magnitude held at 1/64 first (it was the log that was held, which flattened every quiet peak and broke the match)
            fun m(v: Float) = ln(max(v, 1f / 64f)) * 1477.3f + 6144f
            val mag = m(f46[b]); val before = m(f46[b - 1]); val after = m(f46[b + 1])
            val v1 = mag * 2 - before - after
            if (v1 <= 0f) continue
            val v2 = (after - before) * 32f / v1
            val bin = b * 64 + v2.toInt()
            val hz = bin * (RATE / 2f / 1024f / 64f)
            val band = when (hz.toInt()) { in 250..519 -> 0; in 520..1449 -> 1; in 1450..3499 -> 2; in 3500..5500 -> 3; else -> continue }
            bands.getOrPut(band) { mutableListOf() }.add(Peak(written - 46, mag.toInt(), bin))
        }
    }

    private fun encode(bands: Map<Int, MutableList<Peak>>, samples: Int): ByteArray {
        val contents = ByteArrayOutputStream()
        fun u32(o: ByteArrayOutputStream, v: Int) = o.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        fun u16(o: ByteArrayOutputStream, v: Int) = o.write(ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array())
        for ((band, peaks) in bands) {
            val pb = ByteArrayOutputStream(); var pass = 0
            for (p in peaks) {
                if (p.pass - pass >= 255) { pb.write(0xff); u32(pb, p.pass); pass = p.pass }
                pb.write(p.pass - pass); u16(pb, p.mag); u16(pb, p.bin); pass = p.pass
            }
            u32(contents, 0x60030040 + band); u32(contents, pb.size()); contents.write(pb.toByteArray())
            repeat((4 - pb.size() % 4) % 4) { contents.write(0) }
        }
        val body = contents.toByteArray()
        val h = ByteBuffer.allocate(48 + 8 + body.size).order(ByteOrder.LITTLE_ENDIAN)
        h.putInt(0xcafe2580.toInt()); h.putInt(0); h.putInt(body.size + 8); h.putInt(0x94119c00.toInt())
        h.putInt(0); h.putInt(0); h.putInt(0)
        h.putInt(3 shl 27) // 16 kHz
        h.putInt(0); h.putInt(0)
        h.putInt((samples + RATE * 0.24).toInt())
        h.putInt((15 shl 19) + 0x40000)
        h.putInt(0x40000000); h.putInt(body.size + 8); h.put(body)
        val all = h.array()
        val crc = CRC32().apply { update(all, 8, all.size - 8) }.value.toInt()
        ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN).putInt(4, crc)
        return all
    }

    /** Radix-2 in-place FFT (size 2048). */
    private fun fftInPlace(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t }
        }
        var len = 2
        while (len <= n) {
            val ang = -2 * PI / len
            val wr = cos(ang); val wi = sin(ang)
            var i = 0
            while (i < n) {
                var cr = 1.0; var ci = 0.0
                for (k in 0 until len / 2) {
                    val a = i + k; val b = a + len / 2
                    val tr = re[b] * cr - im[b] * ci; val ti = re[b] * ci + im[b] * cr
                    re[b] = re[a] - tr; im[b] = im[a] - ti; re[a] += tr; im[a] += ti
                    val nr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = nr
                }
                i += len
            }
            len = len shl 1
        }
    }

    class Song(val title: String, val artist: String, val album: String, val cover: String, val link: String)

    /** Asks the recognition service about [pcm]; the song, or null when nothing matched. Runs on the calling thread. */
    fun identify(pcm: ShortArray, turkish: Boolean): Song? {
        val uri = signature(pcm)
        val now = System.currentTimeMillis()
        // the path SongRec uses (language/country); the reply's language follows Content-Language
        val lang = "en/US"
        val url = "https://amp.shazam.com/discovery/v5/$lang/android/-/tag/${UUID.randomUUID().toString().uppercase()}/${UUID.randomUUID().toString().uppercase()}" +
            "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&video=v3"
        val body = org.json.JSONObject()
            .put("geolocation", org.json.JSONObject().put("altitude", 300).put("latitude", 45).put("longitude", 2))
            .put("signature", org.json.JSONObject().put("samplems", pcm.size * 1000L / RATE).put("timestamp", now).put("uri", uri))
            .put("timestamp", now).put("timezone", java.util.TimeZone.getDefault().id)
        val con = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 12_000; readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Content-Language", if (turkish) "tr_TR" else "en_US")
            setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 14)")
        }
        try {
            con.outputStream.use { it.write(body.toString().toByteArray()) }
            val txt = (if (con.responseCode in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.readText().orEmpty()
            val j = org.json.JSONObject(txt)
            val t = j.optJSONObject("track") ?: return null
            var album = ""
            t.optJSONArray("sections")?.let { s ->
                for (k in 0 until s.length()) s.optJSONObject(k)?.optJSONArray("metadata")?.let { md ->
                    for (m in 0 until md.length()) md.optJSONObject(m)?.let { if (album.isEmpty() && it.optString("title").lowercase() in setOf("album", "albüm")) album = it.optString("text") }
                }
            }
            val img = t.optJSONObject("images")
            return Song(t.optString("title"), t.optString("subtitle"), album, img?.optString("coverarthq")?.ifBlank { null } ?: img?.optString("coverart").orEmpty(), t.optString("url"))
        } finally { con.disconnect() }
    }
}
