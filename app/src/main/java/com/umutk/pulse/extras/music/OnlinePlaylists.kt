package com.umutk.pulse.extras.music

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Playlists of online songs (YouTube Music), kept by the song's id and not by its stream address (that one runs out within hours), so a list still plays days later.
 * One JSON file in the app's files: name → songs, in the order they were added.
 */
object OnlinePlaylists {
    private fun file(c: Context) = File(c.filesDir, "online_playlists.json")
    private val lock = Any()

    private fun read(c: Context): JSONObject = runCatching { JSONObject(file(c).readText()) }.getOrDefault(JSONObject())
    private fun write(c: Context, o: JSONObject) { runCatching { val f = file(c); val t = File(f.path + ".tmp"); t.writeText(o.toString()); t.renameTo(f) } }

    fun names(c: Context): List<String> = synchronized(lock) { read(c).keys().asSequence().toList().sortedBy { it.lowercase() } }

    fun load(c: Context, name: String): List<OnlineMusic.Hit> = synchronized(lock) {
        val a = read(c).optJSONArray(name) ?: return emptyList()
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { o ->
            OnlineMusic.Hit(o.optString("t"), o.optString("a"), o.optString("p").ifBlank { null }, o.optString("s", "yt"), o.optString("id").ifBlank { null })
        } }
    }

    /** Adds [hits] to the end of [name] (made when it doesn't exist); a song already in the list isn't added twice. Returns how many were added. */
    fun add(c: Context, name: String, hits: List<OnlineMusic.Hit>): Int = synchronized(lock) {
        val n = name.trim().take(80); if (n.isEmpty()) return 0
        val o = read(c); val a = o.optJSONArray(n) ?: JSONArray()
        val have = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let { e -> e.optString("id").ifBlank { e.optString("t") + "|" + e.optString("a") } } }.toHashSet()
        var added = 0
        hits.forEach { h ->
            val key = h.ytId ?: (h.title + "|" + h.artist)
            if (have.add(key)) { a.put(JSONObject().put("t", h.title).put("a", h.artist).put("p", h.thumb ?: "").put("s", h.source).put("id", h.ytId ?: "")); added++ }
        }
        o.put(n, a); write(c, o); added
    }

    fun remove(c: Context, name: String, h: OnlineMusic.Hit) { synchronized(lock) {
        val o = read(c); val a = o.optJSONArray(name) ?: return
        val keep = JSONArray()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { e -> if (!(e.optString("id") == (h.ytId ?: "\u0000") || (e.optString("t") == h.title && e.optString("a") == h.artist))) keep.put(e) }
        o.put(name, keep); write(c, o)
    } }

    fun delete(c: Context, name: String) { synchronized(lock) { val o = read(c); o.remove(name); write(c, o) } }
}
