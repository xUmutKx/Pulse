package com.umutk.pulse.extras.maps

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.umutk.pulse.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pictures of a place: the photos on Wikimedia Commons taken within a few dozen metres of it (free, keyless, by location),
 * the way Organic Maps and Wikipedia's "nearby" find them. Only small thumbnails are fetched.
 */
object MapPhotos {
    class Photo(val thumb: String, val page: String)
    // Wikimedia turns away a User-Agent with no way to reach its maker, so it names the project's page
    private const val UA = "Pulse-Maps/1.0 (https://github.com/xUmutKx/Pulse; place photos) Android"
    private val cache = HashMap<String, List<Photo>>()
    private val bitmaps = LruCache<String, ImageBitmap>(40)

    private fun open(u: String): HttpURLConnection = (URL(u).openConnection() as HttpURLConnection).apply {
        setRequestProperty("User-Agent", UA); connectTimeout = 10000; readTimeout = 20000
    }

    suspend fun near(lat: Double, lon: Double, radius: Int = 120): List<Photo> = withContext(Dispatchers.IO) {
        val key = "%.5f,%.5f".format(java.util.Locale.US, lat, lon)
        synchronized(cache) { cache[key] }?.let { return@withContext it }
        // close to the place first; a place with no picture that close gets the ones a little further away
        val out = query(lat, lon, radius).ifEmpty { query(lat, lon, 400) }
        if (out.isNotEmpty()) synchronized(cache) { cache[key] = out }
        out
    }

    private fun query(lat: Double, lon: Double, radius: Int): List<Photo> =
        runCatching {
            val u = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=geosearch" +
                "&ggscoord=" + "%.6f%%7C%.6f".format(java.util.Locale.US, lat, lon) +
                "&ggsradius=$radius&ggsnamespace=6&ggslimit=16&prop=imageinfo&iiprop=url&iiurlwidth=330"   // 330: one of Wikimedia's standard thumbnail widths (others are refused)
            val c = open(u)
            val txt = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
            val pages = JSONObject(txt).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching emptyList<Photo>()
            pages.keys().asSequence().mapNotNull { k ->
                val pg = pages.getJSONObject(k)
                val title = pg.optString("title").lowercase()
                if (listOf(".pdf", ".djvu", ".ogg", ".oga", ".webm", ".mp3", ".wav", ".ogv", ".stl").any { title.endsWith(it) }) return@mapNotNull null
                val ii = pg.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@mapNotNull null
                val th = ii.optString("thumburl"); if (th.isBlank()) null else Photo(th, ii.optString("descriptionurl").ifBlank { th })
            }.toList()
        }.getOrDefault(emptyList())

    suspend fun bitmap(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        bitmaps.get(url)?.let { return@withContext it }
        runCatching {
            // a Google Places photo: ask for its address first (the key goes in a header), then load the picture itself
            val real = if (url.startsWith("https://places.googleapis.com/") && url.contains("/media")) {
                val key = android.net.Uri.parse(url).getQueryParameter("key").orEmpty()
                val ask = url.substringBefore("&key=").substringBefore("?key=") + (if (url.contains("?")) "&" else "?") + "skipHttpRedirect=true"
                val c = open(ask).apply { setRequestProperty("X-Goog-Api-Key", key) }
                val txt = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
                JSONObject(txt).optString("photoUri").ifBlank { null } ?: return@runCatching null
            } else url
            var u = real
            // follow a moved picture by hand, also from http to https and back
            repeat(4) {
                val c = open(u).apply { instanceFollowRedirects = false }
                try {
                    val code = c.responseCode
                    if (code in 300..399) { u = URL(URL(u), c.getHeaderField("Location") ?: return@runCatching null).toString(); return@repeat }
                    if (code !in 200..299) return@runCatching null
                    return@runCatching c.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally { c.disconnect() }
            }
            null
        }.getOrNull()?.asImageBitmap()?.also { bitmaps.put(url, it) }
    }
}

/** A picture from the network (sent with Pulse's own User-Agent, as Wikimedia asks). */
@Composable
fun NetPhoto(url: String, modifier: Modifier) {
    val img by produceState<ImageBitmap?>(null, url) { value = MapPhotos.bitmap(url) }
    val b = img
    if (b != null) Image(b, null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(T.sub.copy(alpha = .18f)))
}
