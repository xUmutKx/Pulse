package com.umutk.pulse.extras.notes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Same type as [PulseSaves.PulseSave], usable without the object prefix. */
typealias PulseSave = PulseSaves.PulseSave

/**
 * Pulse's shared bookmark/notes saver. CTS, the keyboard, Pulse Notes and the local AI all write and read the same
 * list (SharedPreferences "pulse_saves", one JSON array). Newest first.
 */
object PulseSaves {
    data class PulseSave(val id: Long, val text: String, val source: String, val url: String?, val time: Long)

    private const val PREFS = "pulse_saves"
    private const val KEY = "items"
    /** The list is capped so the preference stays small. */
    private const val MAX = 2000
    private val lock = Any()

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Saves [text] from [source] (e.g. "cts", "keyboard", "notes", "ai"); the same text+url again only moves it to the top. */
    fun add(c: Context, text: String, source: String, url: String? = null) {
        val t = text.trim()
        val u = url?.trim()?.takeIf { it.isNotEmpty() }
        if (t.isEmpty() && u == null) return
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val old = all(c).filterNot { it.text == t && it.url == u }
            val id = maxOf(now, (old.maxOfOrNull { it.id } ?: 0L) + 1)
            write(c, (listOf(PulseSave(id, t, source, u, now)) + old).take(MAX))
        }
    }

    fun all(c: Context): List<PulseSave> {
        val raw = prefs(c).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PulseSave(
                    o.getLong("id"), o.optString("text"), o.optString("source"),
                    if (o.isNull("url")) null else o.optString("url").takeIf { it.isNotEmpty() }, o.optLong("time"),
                )
            }.sortedByDescending { it.time }
        }.getOrDefault(emptyList())
    }

    fun remove(c: Context, id: Long) {
        synchronized(lock) { write(c, all(c).filterNot { it.id == id }) }
    }

    /** Saves matching [q] in text, url or source, ignoring case; blank matches all. */
    fun search(c: Context, q: String): List<PulseSave> = all(c).filter {
        q.isBlank() || it.text.contains(q, true) || it.url?.contains(q, true) == true || it.source.contains(q, true)
    }

    private fun write(c: Context, list: List<PulseSave>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().put("id", s.id).put("text", s.text).put("source", s.source)
                .put("url", s.url ?: JSONObject.NULL).put("time", s.time))
        }
        prefs(c).edit().putString(KEY, arr.toString()).apply()
    }
}
