package com.umutk.pulse.extras.cts

import android.content.Context
import org.json.JSONObject
import java.io.File

/** The words given to a screenshot from its toolbar (#): kept by file name in a small file that Pulse Photos' search reads too (another process, so no preferences). */
object ShotTags {
    private var at = -1L
    private var map: Map<String, String> = emptyMap()
    private fun file(c: Context) = File(c.filesDir, "shot_tags.json")

    @Synchronized private fun all(c: Context): Map<String, String> {
        val f = file(c); val t = f.lastModified()
        if (t != at) { map = runCatching { val o = JSONObject(f.readText()); o.keys().asSequence().associateWith { o.getString(it) } }.getOrDefault(emptyMap()); at = t }
        return map
    }

    fun of(c: Context, name: String): String = all(c)[name].orEmpty()

    /** The words used before, the most used first. */
    fun known(c: Context): List<String> = all(c).values.flatMap { it.split(' ') }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(8)

    @Synchronized fun set(c: Context, name: String, tags: String) {
        val m = LinkedHashMap(all(c))
        val clean = tags.split(' ', ',', '\n').map { it.trim().trimStart('#') }.filter { it.isNotEmpty() }.distinct().joinToString(" ") { "#$it" }
        if (clean.isEmpty()) m.remove(name) else m[name] = clean
        runCatching { val t = File(c.filesDir, "shot_tags.tmp"); t.writeText(JSONObject(m as Map<*, *>).toString()); t.renameTo(file(c)) }
        at = -1L
    }
}
