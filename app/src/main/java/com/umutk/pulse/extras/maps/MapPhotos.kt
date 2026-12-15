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
    private const val UA = "Pulse-Maps/1.0 (Android; place photos)"
    private val cache = HashMap<String, List<Photo>>()
    private val bitmaps = LruCache<String, ImageBitmap>(40)

    private fun open(u: String): HttpURLConnection = (URL(u).openConnection() as HttpURLConnection).apply {
        setRequestProperty("User-Agent", UA); connectTimeout = 10000; readTimeout = 20000
    }

    suspend fun near(lat: Double, lon: Double, radius: Int = 120): List<Photo> = withContext(Dispatchers.IO) {
        val key = "%.5f,%.5f".format(java.util.Locale.US, lat, lon)
        synchronized(cache) { cache[key] }?.let { return@withContext it }
        val out = runCatching {
            val u = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=geosearch" +
                "&ggscoord=" + "%.6f%%7C%.6f".format(java.util.Locale.US, lat, lon) +
                "&ggsradius=$radius&ggsnamespace=6&ggslimit=16&prop=imageinfo&iiprop=url&iiurlwidth=360"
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
        synchronized(cache) { cache[key] = out }
        out
    }

    suspend fun bitmap(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        bitmaps.get(url)?.let { return@withContext it }
        runCatching {
            val c = open(url)
            try { c.inputStream.use { BitmapFactory.decodeStream(it) } } finally { c.disconnect() }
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
