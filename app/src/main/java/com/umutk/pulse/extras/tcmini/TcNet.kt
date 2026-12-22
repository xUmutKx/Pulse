package com.umutk.pulse.extras.tcmini

import android.util.Base64
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/* The requests to the three services, and the readers of their answers, whose key names change from page to page. */

internal const val GSB = "https://gsbbizapi.gsb.gov.tr"
internal const val MUSEUM = "https://mysapi.muze.gov.tr/api/"
internal const val HEALTH = "https://enabizservis.saglik.gov.tr/api/"

internal val TR: Locale = Locale.forLanguageTag("tr")

internal class Resp(val code: Int, val body: String) {
    val ok get() = code in 200..299
    val json: Any? by lazy { runCatching { JSONTokener(body).nextValue() }.getOrNull() }
    /** The object under "data", or the answer itself. */
    val data: JSONObject? get() = (json as? JSONObject)?.let { it.optJSONObject("data") ?: it }
    fun brief(n: Int = 200) = tr("(code $code) ", "(kod $code) ") + body.take(n)
}

/** Tokens and passwords are in these requests: only https, and a redirect is followed on the same host only, with its method and body kept. */
internal suspend fun http(url: String, method: String, body: String?, headers: Map<String, String> = emptyMap()): Resp = withContext(Dispatchers.IO) { once(URL(url), method, body, headers, 0) }

private fun once(url: URL, method: String, body: String?, headers: Map<String, String>, hop: Int): Resp {
    if (url.protocol != "https") return Resp(-1, "https")
    var c: HttpURLConnection? = null
    return try {
        c = url.openConnection() as HttpURLConnection
        c.instanceFollowRedirects = false
        c.requestMethod = method
        c.connectTimeout = 20_000
        c.readTimeout = 30_000
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) MuzeKart/2.1.4")
        c.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9")
        for ((k, v) in headers) c.setRequestProperty(k, v)
        if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
        val code = c.responseCode
        if (code in intArrayOf(301, 302, 307, 308) && hop < 3) {
            val to = c.getHeaderField("Location")?.let { URL(url, it) }
            if (to != null && to.host == url.host) return once(to, method, body, headers, hop + 1)
        }
        Resp(code, (if (code >= 400) c.errorStream else c.inputStream)?.use { String(it.readBytes(), Charsets.UTF_8) } ?: "")
    } catch (e: Exception) { Resp(-1, e.message ?: e.javaClass.simpleName) } finally { c?.disconnect() }
}

/** The first plain value of a key, upper or lower case, in the object or the ones inside it. */
internal fun find(o: Any?, key: String, depth: Int = 0): String? {
    if (depth > 4 || o !is JSONObject) return null
    val keys = o.keys().asSequence().toList()
    for (k in keys) if (k.equals(key, true)) { val v = o.opt(k); if (v != null && v != JSONObject.NULL && v !is JSONObject && v !is JSONArray) return v.toString() }
    return keys.firstNotNullOfOrNull { find(o.opt(it), key, depth + 1) }
}

internal fun findInt(o: Any?, key: String): Int = find(o, key)?.toDoubleOrNull()?.toInt() ?: -1

/** The list of an answer: itself, under "data", or the first one there is. */
internal fun rowsOf(o: Any?, depth: Int = 0): JSONArray? {
    if (o is JSONArray) return o
    if (o !is JSONObject || depth >= 4) return null
    rowsOf(o.opt("data"), depth + 1)?.let { return it }
    return o.keys().asSequence().firstNotNullOfOrNull { o.opt(it) as? JSONArray }
}

/** The list whose key contains [part]. */
internal fun listNamed(o: Any?, part: String, depth: Int = 0): JSONArray? {
    if (depth > 4 || o !is JSONObject) return null
    val keys = o.keys().asSequence().toList()
    return keys.firstNotNullOfOrNull { k -> if (part in k.lowercase(Locale.ROOT)) o.opt(k) as? JSONArray else null } ?: keys.firstNotNullOfOrNull { listNamed(o.opt(it), part, depth + 1) }
}

internal fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

/** A value of these services, "" when it is missing or null; the first key that has one. */
internal fun JSONObject.str(vararg keys: String): String = keys.firstNotNullOfOrNull { k -> optString(k).takeIf { it.isNotBlank() && it != "null" } } ?: ""

private val DATE = Regex("^\\d{4}-\\d\\d-\\d\\d.*", RegexOption.DOT_MATCHES_ALL)
internal fun dmy(s: String?): String = if (s == null || !DATE.matches(s)) s.orEmpty() else s.substring(8, 10) + "." + s.substring(5, 7) + "." + s.substring(0, 4)

private val UUIDS = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F-]{27}$")

/** What a person can read in an answer: name and value, without the numbers the server keeps for itself. */
internal fun fields(o: Any?): List<Pair<String, String>> {
    if (o !is JSONObject) return emptyList()
    val out = ArrayList<Pair<String, String>>()
    for (k in o.keys()) {
        val v = o.opt(k)
        if (v == null || v == JSONObject.NULL || v is JSONArray) continue
        if (v is JSONObject) { out.addAll(fields(v)); continue }
        val t = v.toString().trim()
        val n = k.lowercase(Locale.ROOT)
        if (t.isEmpty() || t == "0" || t == "0.0" || UUIDS.matches(t) || n.endsWith("id") || n.endsWith("pk") || ("ip" in n && n.length < 8)) continue
        if (listOf("kod", "silindi", "kullanici", "donem", "batch", "zaman", "resulttype", "success").any { it in n }) continue
        out.add(k to dmy(t))
    }
    return out
}

/** A value inside a session token. */
internal fun jwt(token: String, key: String): String = runCatching {
    JSONObject(String(Base64.decode(token.split(".")[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP), Charsets.UTF_8)).str(key)
}.getOrDefault("")

/** A number as a number, anything else as it is: the services want ids that way. */
internal fun idValue(s: String?): Any? = s?.toLongOrNull() ?: s
