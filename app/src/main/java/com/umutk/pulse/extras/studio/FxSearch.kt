package com.umutk.pulse.extras.studio

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A sound or video effect found online: its name, the file, a picture, the length, licence and maker. */
internal class FxHit(val title: String, val url: String, val thumb: String?, val ms: Long, val license: String, val by: String, val ext: String, val video: Boolean)

/**
 * Free sound and video effects (explosion, fire, whoosh…): sounds from Openverse (Creative Commons audio, Freesound and others),
 * sounds and videos from Wikimedia Commons. No key; only the search words are sent.
 */
internal object FxSearch {
    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "PulseStudio/1.0 (Android)")
        return c.inputStream.bufferedReader().use { it.readText() }.also { c.disconnect() }
    }
    private fun q(s: String) = URLEncoder.encode(s.trim(), "UTF-8")

    suspend fun sounds(query: String): List<FxHit> = withContext(Dispatchers.IO) {
        val out = ArrayList<FxHit>()
        runCatching {
            val a = JSONObject(get("https://api.openverse.org/v1/audio/?q=${q(query)}&page_size=30")).optJSONArray("results")
            if (a != null) for (i in 0 until a.length()) {
                val o = a.getJSONObject(i); val url = o.optString("url"); if (url.isBlank()) continue
                out += FxHit(o.optString("title").ifBlank { query }, url, o.optString("thumbnail").takeIf { it.isNotBlank() }, o.optLong("duration", 0L),
                    ("CC " + o.optString("license").uppercase() + " " + o.optString("license_version")).trim(), o.optString("creator"), o.optString("filetype").ifBlank { url.substringAfterLast('.', "mp3").take(4) }, false)
            }
        }
        out += commons(query, "audio")
        out
    }

    suspend fun videos(query: String): List<FxHit> = withContext(Dispatchers.IO) { commons(query, "video") }

    private fun commons(query: String, kind: String): List<FxHit> = runCatching {
        val u = "https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=30" +
            "&gsrsearch=" + q("filetype:$kind $query") + "&prop=imageinfo&iiprop=url%7Cmime%7Cextmetadata&iiurlwidth=240"
        val pages = JSONObject(get(u)).optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching emptyList()
        pages.keys().asSequence().mapNotNull { k ->
            val p = pages.getJSONObject(k); val ii = p.optJSONArray("imageinfo")?.optJSONObject(0) ?: return@mapNotNull null
            val url = ii.optString("url"); if (url.isBlank()) return@mapNotNull null
            val meta = ii.optJSONObject("extmetadata")
            fun m(n: String) = meta?.optJSONObject(n)?.optString("value").orEmpty().replace(Regex("<[^>]*>"), "").trim()
            FxHit(p.optString("title").removePrefix("File:").substringBeforeLast('.'), url, ii.optString("thumburl").takeIf { it.isNotBlank() }, 0L,
                m("LicenseShortName").ifBlank { "Commons" }, m("Artist").take(40), url.substringAfterLast('.').lowercase(), kind == "video")
        }.toList()
    }.getOrDefault(emptyList())

    /** Downloads [h] into the cache; the file, or null. */
    suspend fun fetch(c: Context, h: FxHit): File? = withContext(Dispatchers.IO) {
        runCatching {
            val name = h.title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(40).ifBlank { "effect" }
            val f = File(File(c.cacheDir, "fx").apply { mkdirs() }, "$name.${h.ext.ifBlank { if (h.video) "webm" else "mp3" }}")
            val conn = URL(h.url).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "PulseStudio/1.0 (Android)"); conn.instanceFollowRedirects = true
            conn.inputStream.use { i -> f.outputStream().use { i.copyTo(it) } }
            f.takeIf { it.length() > 0 }
        }.getOrNull()
    }
}

/**
 * The effects search window: Sounds or Videos, a search line, the results with a preview; one tap on the arrow downloads.
 * [onFile] gets the downloaded file (FilmCraft adds a video as a clip; otherwise it is saved and can be opened in the Studio).
 */
@Composable
internal fun FxSearchDialog(pal: CraftPal, startVideo: Boolean, dismiss: () -> Unit, onFile: (File, Boolean) -> Unit) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var video by remember { mutableStateOf(startVideo) }
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<FxHit>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<String?>(null) }
    var getting by remember { mutableStateOf<String?>(null) }
    val player = remember { ExoPlayer.Builder(c).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }
    fun run() {
        if (query.isBlank()) return
        focus.clearFocus(); busy = true; hits = null
        scope.launch { hits = if (video) FxSearch.videos(query) else FxSearch.sounds(query); busy = false }
    }
    CrDialog(pal, tr("Effects", "Efektler"), dismiss) {
        Column(Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CrText(pal, tr("Sounds", "Sesler"), on = !video, icon = "volume") { if (video) { video = false; run() } }
                CrText(pal, tr("Videos", "Videolar"), on = video, icon = "film") { if (!video) { video = true; run() } }
            }
            androidx.compose.material3.OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true,
                placeholder = { Text(tr("explosion, fire, whoosh…", "patlama, ateş, whoosh…"), color = pal.faint, fontSize = 13.sp) },
                trailingIcon = { CrBtn(pal, "zoom-in", size = 32.dp) { run() } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { run() }),
                textStyle = androidx.compose.ui.text.TextStyle(color = pal.text, fontSize = 14.sp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = pal.accent, unfocusedBorderColor = pal.border, cursorColor = pal.accent))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (if (video) listOf("explosion", "fire", "smoke", "rain", "lightning", "sparks") else listOf("explosion", "gunshot", "whoosh", "fire", "applause", "laugh", "door", "glass")).forEach { k ->
                    Text(k, color = pal.dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, pal.border, RoundedCornerShape(10.dp)).clickable { query = k; run() }.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            when {
                busy -> Text(tr("Searching…", "Aranıyor…"), color = pal.dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
                hits?.isEmpty() == true -> Text(tr("Nothing found", "Bir şey bulunamadı"), color = pal.dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp).padding(top = 8.dp)) {
                items(hits.orEmpty(), key = { it.url }) { h ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(4.dp)).background(if (playing == h.url) pal.sel else Color.Transparent)
                        .clickable {
                            if (playing == h.url) { player.stop(); playing = null }
                            else { player.setMediaItem(MediaItem.fromUri(h.url)); player.prepare(); player.play(); playing = h.url }
                        }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val pic by produceState<ImageBitmap?>(null, h.thumb) {
                            value = h.thumb?.let { t -> withContext(Dispatchers.IO) { runCatching { URL(t).openStream().use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull() } }
                        }
                        Box(Modifier.size(width = if (h.video) 64.dp else 40.dp, height = 40.dp).clip(RoundedCornerShape(3.dp)).background(pal.field), contentAlignment = Alignment.Center) {
                            pic?.let { Image(it, null, Modifier.size(width = if (h.video) 64.dp else 40.dp, height = 40.dp), contentScale = ContentScale.Crop) }
                                ?: CrIcon(if (playing == h.url) "pause" else if (h.video) "film" else "music", pal.icon, 18.dp)
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(h.title, color = pal.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(h.ms.takeIf { it > 0 }?.let { mmss(it) }, h.license, h.by.takeIf { it.isNotBlank() }).joinToString(" · "), color = pal.dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        CrBtn(pal, if (getting == h.url) "clock" else "save", enabled = getting == null) {
                            getting = h.url
                            scope.launch {
                                val f = FxSearch.fetch(c, h); getting = null
                                if (f == null) android.widget.Toast.makeText(c, tr("Could not download", "İndirilemedi"), android.widget.Toast.LENGTH_SHORT).show()
                                else { player.stop(); onFile(f, h.video) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A downloaded effect kept in Downloads (Pulse Studio), and its address to open in the Studio. */
internal suspend fun keepFx(c: Context, f: File, video: Boolean): Uri? {
    val mime = when (f.extension.lowercase()) { "webm" -> if (video) "video/webm" else "audio/webm"; "ogg", "oga" -> "audio/ogg"; "ogv" -> "video/ogg"; "wav" -> "audio/wav"; "flac" -> "audio/flac"; "mp4" -> "video/mp4"; else -> if (video) "video/*" else "audio/mpeg" }
    runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, f.name, mime, f) }
    return Uri.fromFile(f)
}
