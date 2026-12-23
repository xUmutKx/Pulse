package com.umutk.pulse.extras.ytx

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * DeArrow (sponsor.ajay.app): the titles and thumbnails people suggested in place of clickbait ones. Off by default.
 * Titles are looked up by the first 4 characters of the video id's SHA-256, so the server does not learn which video was asked. A thumbnail people
 * picked is drawn by DeArrow's thumbnail service, which does get that video's id; a video without one gets a frame of the video from YouTube itself.
 */
object DeArrow {
    @Immutable
    data class Brand(val title: String?, val thumbTime: Double?, val keepThumb: Boolean)

    private fun settings() = YTXTubeApplication.appContext.getSharedPreferences("ytx_dearrow_prefs", Context.MODE_PRIVATE)
    private fun store() = YTXTubeApplication.appContext.getSharedPreferences("ytx_dearrow", Context.MODE_PRIVATE)

    private val titlesState by lazy { mutableStateOf(settings().getBoolean("titles", false)) }
    val titles: Boolean get() = titlesState.value
    fun updateTitles(v: Boolean) { titlesState.value = v; settings().edit().putBoolean("titles", v).apply() }

    private val thumbsState by lazy { mutableStateOf(settings().getBoolean("thumbs", false)) }
    val thumbs: Boolean get() = thumbsState.value
    fun updateThumbs(v: Boolean) { thumbsState.value = v; settings().edit().putBoolean("thumbs", v).apply() }

    // one state for each video: an answer redraws only the cards of that video
    private val brands = ConcurrentHashMap<String, MutableState<Brand?>>()
    private val asked = ConcurrentHashMap.newKeySet<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gate = Semaphore(3)
    private const val DAY = 86_400_000L

    private fun state(id: String) = brands.getOrPut(id) { mutableStateOf(null) }

    private fun load(id: String) {
        if (!asked.add(id)) return
        scope.launch {
            val kept = runCatching { store().getString(id, null)?.let { JSONObject(it) } }.getOrNull()
            if (kept != null && System.currentTimeMillis() - kept.optLong("at") < DAY) { state(id).value = fromJson(kept); return@launch }
            val fresh = gate.withPermit { runCatching { request(id) }.getOrNull() }
            if (fresh == null) {
                // no answer: the kept one stays, and it may be asked again later
                if (kept != null) state(id).value = fromJson(kept)
                asked.remove(id)
                return@launch
            }
            state(id).value = fresh
            val p = store()
            val edit = p.edit()
            if (p.all.size > 3000) edit.clear()
            edit.putString(id, toJson(fresh).toString()).apply()
        }
    }

    private fun toJson(b: Brand) = JSONObject().put("at", System.currentTimeMillis()).put("t", b.title ?: "").put("ts", b.thumbTime ?: -1.0).put("k", b.keepThumb)

    private fun fromJson(o: JSONObject) = Brand(o.optString("t").ifBlank { null }, o.optDouble("ts", -1.0).takeIf { it >= 0 }, o.optBoolean("k"))

    private val none = Brand(null, null, false)

    private fun request(id: String): Brand {
        val prefix = MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString("") { "%02x".format(it) }.take(4)
        val request = Request.Builder().url("https://sponsor.ajay.app/api/branding/$prefix").header("User-Agent", "YTXTube/$YTX_VERSION").build()
        Net.client.newCall(request).execute().use { r ->
            if (r.code == 404) return none
            if (!r.isSuccessful) throw java.io.IOException("DeArrow ${r.code}")
            val video = JSONObject(r.body?.string().orEmpty()).optJSONObject(id) ?: return none
            fun first(key: String) = video.optJSONArray(key)?.optJSONObject(0)?.takeIf { it.optBoolean("locked") || it.optInt("votes", -1) >= 0 }
            // ">" before a word tells the DeArrow extension not to re-case it: not part of the title
            val title = first("titles")?.takeIf { !it.optBoolean("original") }?.optString("title")
                ?.replace(Regex("(^|\\s)>(?=\\S)"), "$1")?.trim()?.ifBlank { null }
            val thumb = first("thumbnails")
            val keep = thumb?.optBoolean("original") == true
            val time = thumb?.takeIf { !keep && !it.isNull("timestamp") }?.optDouble("timestamp", -1.0)?.takeIf { it >= 0 }
            return Brand(title, time, keep)
        }
    }

    private fun usable(id: String) = id.length == 11

    /** The title to show for the video [id]; [original] until (and unless) a better one is known. */
    @Composable
    fun title(id: String, original: String): String {
        if (!titles || !usable(id)) return original
        LaunchedEffect(id) { load(id) }
        return state(id).value?.title ?: original
    }

    /** The pictures to try before the video's own one; empty when thumbnails are left as they are. */
    @Composable
    fun pictures(id: String?): List<String> {
        if (id == null || !thumbs || !usable(id)) return emptyList()
        LaunchedEffect(id) { load(id) }
        val b = state(id).value ?: return emptyList()
        if (b.keepThumb) return emptyList()
        val frames = listOf("https://i.ytimg.com/vi/$id/hq720_2.jpg", "https://i.ytimg.com/vi/$id/hq2.jpg")
        return b.thumbTime?.let { listOf("https://dearrow-thumb.ajay.app/api/v1/getThumbnail?videoID=$id&time=$it") + frames } ?: frames
    }
}
