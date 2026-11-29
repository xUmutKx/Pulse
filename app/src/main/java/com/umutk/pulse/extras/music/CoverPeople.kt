package com.umutk.pulse.extras.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * People from the net for the drawn covers (Settings > Notification > Cover, off by default): pictures of people with no background (transparent PNG),
 * free to use (CC0, found through Openverse). A few are kept on the phone and reused; a picture with no transparent background is never used.
 */
object CoverPeople {
    private val queries = mapOf(
        CoverArt.Genre.ROCK to listOf("guitarist transparent background", "rock musician png transparent", "man transparent background"),
        CoverArt.Genre.JAZZ to listOf("saxophone player transparent background", "singer transparent background", "man transparent background"),
        CoverArt.Genre.POP to listOf("woman transparent background", "dancer transparent background", "singer transparent background"),
        CoverArt.Genre.HIPHOP to listOf("man transparent background", "rapper transparent background", "streetwear transparent background"),
        CoverArt.Genre.ELECTRONIC to listOf("dancer transparent background", "woman transparent background", "dj transparent background"),
        CoverArt.Genre.CLASSICAL to listOf("violinist transparent background", "pianist transparent background", "woman transparent background"),
        CoverArt.Genre.OTHER to listOf("woman transparent background", "man transparent background"),
    )

    private fun dir(c: Context) = File(c.cacheDir, "cover_people").apply { mkdirs() }

    /** A person for [seed] (the same song, the same person), from the ones kept or fetched now; null offline or when nothing fits. Not on the main thread. */
    fun get(c: Context, genre: CoverArt.Genre, seed: Long): Bitmap? = runCatching {
        val d = File(dir(c), genre.name.lowercase()).apply { mkdirs() }
        var files = d.listFiles { f -> f.extension == "png" }?.sortedBy { it.name }.orEmpty()
        if (files.size < 6) { fetch(genre, d, seed); files = d.listFiles { f -> f.extension == "png" }?.sortedBy { it.name }.orEmpty() }
        if (files.isEmpty()) return null
        BitmapFactory.decodeFile(files[((seed % files.size) + files.size).toInt() % files.size].path)
    }.getOrNull()

    private fun fetch(genre: CoverArt.Genre, d: File, seed: Long) {
        val qs = queries.getValue(genre)
        val q = qs[((seed % qs.size) + qs.size).toInt() % qs.size]
        val url = "https://api.openverse.org/v1/images/?q=" + URLEncoder.encode(q, "UTF-8") + "&extension=png&license=cc0&page_size=20&mature=false"
        val res = JSONObject(read(url)).optJSONArray("results") ?: return
        var got = 0
        for (i in 0 until res.length()) {
            if (got >= 4) break
            val o = res.getJSONObject(i)
            val id = o.optString("id").filter { it.isLetterOrDigit() }.take(24)
            if (id.isEmpty()) continue
            val out = File(d, "$id.png"); if (out.exists()) continue
            val bytes = runCatching { readBytes(o.getString("url")) }.getOrNull()
            if (bytes == null) continue
            // only a cut-out: the corners must be see-through, and the person must fill a fair part of it
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 2 })
            if (bmp == null) continue
            val clear = listOf(0 to 0, bmp.width - 1 to 0, 0 to bmp.height - 1, bmp.width - 1 to bmp.height - 1).all { (x, y) -> (bmp.getPixel(x, y) ushr 24) < 16 }
            if (!clear || bmp.height < 200) { bmp.recycle(); continue }
            val trimmed = trim(bmp)
            out.outputStream().use { trimmed.compress(Bitmap.CompressFormat.PNG, 100, it) }
            got++
        }
    }

    /** The picture cut down to the person (the see-through edges taken off), so its height is the person's. */
    private fun trim(b: Bitmap): Bitmap {
        var top = b.height; var bottom = 0; var left = b.width; var right = 0
        val step = maxOf(1, b.width / 200)
        for (y in 0 until b.height step step) for (x in 0 until b.width step step) if ((b.getPixel(x, y) ushr 24) > 40) { if (y < top) top = y; if (y > bottom) bottom = y; if (x < left) left = x; if (x > right) right = x }
        if (bottom <= top || right <= left) return b
        return Bitmap.createBitmap(b, left, top, (right - left + step).coerceAtMost(b.width - left), (bottom - top + step).coerceAtMost(b.height - top))
    }

    private fun conn(u: String) = (URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 15000; setRequestProperty("User-Agent", "Pulse") }
    private fun read(u: String) = conn(u).let { c -> try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() } }
    private fun readBytes(u: String) = conn(u).let { c -> try { c.inputStream.use { it.readBytes() } } finally { c.disconnect() } }
}
