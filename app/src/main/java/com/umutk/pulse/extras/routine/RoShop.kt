package com.umutk.pulse.extras.routine

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** The store of ready routines: a small list inside the app, renewed from Pulse's own repository so new ones arrive without an update. */
internal object RoShop {
    class Item(val id: String, val group: String, val note: String, val r: Routine)
    class Group(val id: String, val name: String)
    val items = MutableStateFlow<List<Item>>(emptyList())
    val groups = MutableStateFlow<List<Group>>(emptyList())
    private const val FROM = "https://raw.githubusercontent.com/xUmutKx/pulse/main/app/src/main/assets/routines.json"
    private var version = 0

    /** Texts are kept as "English¦Türkçe". */
    fun say(t: String): String { val i = t.indexOf('¦'); return if (i < 0) t else tr(t.substring(0, i), t.substring(i + 1)) }
    private fun said(o: JSONObject): JSONObject = JSONObject().also { n -> for (k in o.keys()) n.put(k, when (val v = o.get(k)) { is String -> say(v); is JSONObject -> said(v); is JSONArray -> JSONArray().also { a -> for (i in 0 until v.length()) a.put((v.opt(i) as? JSONObject)?.let { said(it) } ?: v.opt(i)) }; else -> v }) }

    fun parse(text: String): Triple<Int, List<Group>, List<Item>> { val o = JSONObject(text); val g = o.getJSONArray("groups"); val l = o.getJSONArray("items")
        return Triple(o.optInt("version"), (0 until g.length()).map { g.getJSONObject(it) }.map { Group(it.getString("id"), say(it.getString("name"))) },
            (0 until minOf(l.length(), 2000)).mapNotNull { i -> runCatching { val x = l.getJSONObject(i); val r = Routine.of(said(x), x.getString("id")); Item(r.id, x.getString("group"), say(x.optString("note")), r.copy(from = r.id)).takeIf { r.steps.size == (x.optJSONArray("steps")?.length() ?: 0) } }.getOrNull() }) }
    private fun take(t: Triple<Int, List<Group>, List<Item>>) { version = t.first; groups.value = t.second; items.value = t.third }

    suspend fun load(c: Context) = withContext(Dispatchers.IO) {
        val own = runCatching { parse(c.assets.open("routines.json").use { it.readBytes().toString(Charsets.UTF_8) }) }.getOrNull(); val f = File(c.filesDir, "routines/shop.json")
        val kept = if (f.exists()) runCatching { parse(f.readText()) }.getOrNull() else null
        (if (kept != null && kept.first > (own?.first ?: 0)) kept else own)?.let { take(it) }
        if (System.currentTimeMillis() - f.lastModified() < 24 * 3600_000L) return@withContext
        runCatching { val h = URL(FROM).openConnection() as HttpURLConnection; try { h.connectTimeout = 10_000; h.readTimeout = 15_000; if (h.responseCode != 200) return@runCatching
            val b = h.inputStream.use { s -> val o = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192); while (true) { val n = s.read(buf); if (n < 0) break; o.write(buf, 0, n); require(o.size() < 2_000_000) }; o.toString("UTF-8") }
            val t = parse(b); f.parentFile?.mkdirs(); f.writeText(b); if (t.first > version) take(t) } finally { h.disconnect() } }
        Unit
    }

    /** A routine as a text to hand on, and back. It never arrives switched on. */
    fun pack(r: Routine): String = JSONObject().put("pulse", "routine").put("routine", r.json().apply { remove("id"); remove("on"); remove("from") }).toString(1)
    fun unpack(t: String): Routine? = runCatching { val o = JSONObject(t.trim()); if (o.optString("pulse") != "routine") null else Routine.of(o.getJSONObject("routine"), Routine.newId()).copy(on = false, from = "").takeIf { it.name.isNotBlank() && it.steps.isNotEmpty() } }.getOrNull()
}
