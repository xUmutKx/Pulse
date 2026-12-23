package com.umutk.pulse.extras.music

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** The name a song is remembered by: an online song by its YouTube id (its stream address changes), a song of the phone by its path. */
internal fun trackKey(path: String): String {
    val id = OnlineMusic.ofUrl(Chapters.real(path))?.second ?: return path
    return "yt:" + id + path.substring(Chapters.real(path).length)
}

/** Where long tracks (audiobooks, mixes, podcasts) were left. */
object LongPosition {
    private const val LONG_MS = 10 * 60_000L
    private fun sp(c: Context) = c.getSharedPreferences("music_positions", Context.MODE_PRIVATE)
    fun isLong(durationMs: Long) = durationMs >= LONG_MS

    fun save(c: Context, path: String, positionMs: Long, durationMs: Long) {
        if (!MusicSettings.rememberLong(c) || !isLong(durationMs)) return
        val k = trackKey(path)
        // at the very start or the very end there is nothing to come back to
        if (positionMs < 30_000L || positionMs > durationMs - 30_000L) sp(c).edit().remove(k).apply()
        else sp(c).edit().putLong(k, positionMs).apply()
    }

    fun forget(c: Context, path: String) = sp(c).edit().remove(trackKey(path)).apply()
    fun get(c: Context, path: String): Long = sp(c).getLong(trackKey(path), 0L)
}

/** Places marked in a song. */
object Bookmarks {
    class Mark(val ms: Long, val note: String)
    private fun sp(c: Context) = c.getSharedPreferences("music_bookmarks", Context.MODE_PRIVATE)

    fun all(c: Context, path: String): List<Mark> = runCatching {
        val a = JSONArray(sp(c).getString(trackKey(path), "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Mark(o.getLong("t"), o.optString("n")) } }
    }.getOrDefault(emptyList())

    private fun write(c: Context, path: String, list: List<Mark>) {
        val a = JSONArray()
        list.sortedBy { it.ms }.forEach { a.put(JSONObject().put("t", it.ms).put("n", it.note)) }
        sp(c).edit().putString(trackKey(path), a.toString()).apply()
    }

    fun add(c: Context, path: String, ms: Long, note: String = "") = write(c, path, all(c, path).filter { kotlin.math.abs(it.ms - ms) > 1000L } + Mark(ms, note))
    fun remove(c: Context, path: String, ms: Long) = write(c, path, all(c, path).filter { it.ms != ms })
}

/** Repeating a chosen part of the playing song. The engine watches the position; the range is kept per song for the next time. */
object AbRepeat {
    class Range(val path: String, val a: Long, val b: Long)
    var active by mutableStateOf<Range?>(null)
        private set

    private fun sp(c: Context) = c.getSharedPreferences("music_ab", Context.MODE_PRIVATE)

    /** The range used last for this song, or null. */
    fun saved(c: Context, path: String): Pair<Long, Long>? = sp(c).getString(trackKey(path), null)?.split(':')?.let { p ->
        val a = p.getOrNull(0)?.toLongOrNull(); val b = p.getOrNull(1)?.toLongOrNull()
        if (a != null && b != null && b > a) a to b else null
    }

    fun on(c: Context, path: String, a: Long, b: Long) {
        sp(c).edit().putString(trackKey(path), "$a:$b").apply()
        active = Range(path, a, b)
        MusicPlayerEngine.get(c).watchRange()
    }

    fun off() { active = null }

    fun isOn(path: String?) = path != null && active?.path == path
}
