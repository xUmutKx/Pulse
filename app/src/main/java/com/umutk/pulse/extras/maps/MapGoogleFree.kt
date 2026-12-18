package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * A place's photos (outside and in), stars, reviews, hours and menu link from Google Maps' own web pages, with no key and no
 * account, the way Kite Maps reads them (github.com/MatteoFX1/kite-maps, GPL-3.0; its search template and the paths in the
 * answer are ported from there). Asked only when the person has no Google key of their own (that path is MapProviders.details).
 */
object MapGoogleFree {
    private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36"
    private const val SEC_UA = "\"Not:A-Brand\";v=\"8\", \"Chromium\";v=\"156\", \"Google Chrome\";v=\"156\""

    // Kite's (Vela's) search template: {QUERY}, {LAT}, {LNG}; !1d is the span in metres
    private const val TEMPLATE = "!1s{QUERY}!4m8!1m3!1d25229.167291701906!2d{LNG}!3d{LAT}!3m2!1i1024!2i768!4f13.1!7i20!10b1!" +
        "12m52!1m5!18b1!30b1!31m1!1b1!34e1!2m4!5m1!6e2!20e3!39b1!6m25!32i1!49b1!63m0!66b1!85b1!114b" +
        "1!149b1!206b1!209b1!212b1!216b1!222b1!223b1!232b1!234b1!235b1!244b1!246b1!250b1!253b1!260b" +
        "1!266b1!273b1!281b1!291m0!10b1!12b1!13b1!14b1!16b1!17m1!3e1!20m3!5e2!6b1!14b1!46m1!1b0!96b" +
        "1!99b1!19m4!2m3!1i360!2i120!4i8!20m57!2m2!1i203!2i100!3m2!2i4!5b1!6m6!1m2!1i86!2i86!1m2!1i" +
        "408!2i240!7m33!1m3!1e1!2b0!3e3!1m3!1e2!2b1!3e2!1m3!1e2!2b0!3e3!1m3!1e8!2b0!3e3!1m3!1e10!2b" +
        "0!3e3!1m3!1e10!2b1!3e2!1m3!1e10!2b0!3e4!1m3!1e9!2b1!3e2!2b1!9b0!15m8!1m7!1m2!1m1!1e2!2m2!1" +
        "i195!2i195!3i20!15i9937!24m107!1m25!13m9!2b1!3b1!4b1!6i1!8b1!9b1!14b1!20b1!25b1!18m14!3b1!" +
        "4b1!5b1!6b1!13b1!14b1!17b1!21b1!22b1!32b1!33m1!1b1!34b1!36e2!10m1!8e3!11m1!3e1!17b1!20m2!1" +
        "e3!1e6!24b1!25b1!26b1!27b1!29b1!30m1!2b1!36b1!37b1!39m3!2m2!2i1!3i1!43b1!52b1!54m1!1b1!55b" +
        "1!56m1!1b1!61m2!1m1!1e1!65m5!3m4!1m3!1m2!1i224!2i298!72m22!1m8!2b1!5b1!7b1!12m4!1b1!2b1!4m" +
        "1!1e1!4b1!8m10!1m6!4m1!1e1!4m1!1e3!4m1!1e4!3sother_user_google_review_posts__and__hotel_an" +
        "d_vr_partner_review_posts!6m1!1e1!9b1!89b1!90m2!1m1!1e2!98m3!1b1!2b1!3b1!103b1!113b1!114m3" +
        "!1b1!2m1!1b1!117b1!122m1!1b1!126b1!127b1!128m1!1b0!26m4!2m3!1i80!2i92!4i8!30m28!1m6!1m2!1i" +
        "0!2i0!2m2!1i530!2i768!1m6!1m2!1i974!2i0!2m2!1i1024!2i768!1m6!1m2!1i0!2i0!2m2!1i1024!2i20!1" +
        "m6!1m2!1i0!2i748!2m2!1i1024!2i768!34m19!2b1!3b1!4b1!6b1!8m6!1b1!3b1!4b1!5b1!6b1!7b1!9b1!12" +
        "b1!14b1!20b1!23b1!25b1!26b1!31b1!37m1!1e81!42b1!49m10!3b1!6m2!1b1!2b1!7m2!1e3!2b1!8b1!9b1!" +
        "10e2!50m3!2e2!3m1!3b1!61b1!67m5!7b1!10b1!14b1!15m1!1b0!69i782!77b1"

    private val cookies = linkedMapOf("SOCS" to "CAESHAgBEhIaAB", "CONSENT" to "YES+")
    private val warmLock = Mutex()
    @Volatile private var warmed = false
    private val mem = java.util.concurrent.ConcurrentHashMap<String, MapProviders.Details>()

    private fun hl() = if (tr("en", "tr") == "tr") "tr" else Locale.getDefault().language.ifBlank { "en" }
    private fun gl() = Locale.getDefault().country.ifBlank { "TR" }.lowercase()

    private fun get(u: String, xhr: Boolean = true): String {
        val c = (URL(u).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000; readTimeout = 20000
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", if (xhr) "*/*" else "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            setRequestProperty("Accept-Language", hl() + ",en;q=0.8")
            setRequestProperty("Sec-CH-UA", SEC_UA)
            setRequestProperty("Sec-CH-UA-Mobile", "?0")
            setRequestProperty("Sec-CH-UA-Platform", "\"Windows\"")
            setRequestProperty("Sec-Fetch-Dest", if (xhr) "empty" else "document")
            setRequestProperty("Sec-Fetch-Mode", if (xhr) "cors" else "navigate")
            setRequestProperty("Sec-Fetch-Site", if (xhr) "same-origin" else "none")
            if (xhr) setRequestProperty("Referer", "https://www.google.com/")
            synchronized(cookies) { setRequestProperty("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }) }
        }
        try {
            c.headerFields["Set-Cookie"]?.forEach { line ->
                val kv = line.substringBefore(';'); val n = kv.substringBefore('=').trim()
                if (n.isNotEmpty() && kv.contains('=')) synchronized(cookies) { cookies[n] = kv.substringAfter('=') }
            }
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    private suspend fun warm() = warmLock.withLock {
        if (warmed) return@withLock
        runCatching { get("https://www.google.com/maps?hl=${hl()}&gl=${gl()}", xhr = false); warmed = true }
    }

    /** Google's answers start with a guard line, and some come wrapped in {"d": "..."}. */
    private fun parse(body: String): Any? {
        var b = body.trim()
        if (b.startsWith("{")) b = runCatching { JSONObject(b).optString("d") }.getOrDefault(b).trim()
        for (g in listOf(")]}'\n", ")]}',", ")]}'", ")]}")) if (b.startsWith(g)) { b = b.substring(g.length).trim(); break }
        b = b.removeSuffix("/*\"\"*/").trim()
        return runCatching { JSONArray(b) }.getOrNull()
    }

    private fun at(v: Any?, vararg path: Int): Any? {
        var cur = v
        for (i in path) cur = (cur as? JSONArray)?.takeIf { i in 0 until it.length() }?.opt(i)?.takeIf { it != JSONObject.NULL } ?: return null
        return cur
    }
    private fun s(v: Any?) = (v as? String)?.takeIf { it.isNotBlank() }
    private fun d(v: Any?) = (v as? Number)?.toDouble()
    private fun i(v: Any?) = (v as? Number)?.toInt()
    private fun arr(v: Any?) = (v as? JSONArray)?.let { a -> (0 until a.length()).map { a.opt(it) } } ?: emptyList()

    private fun fold(t: String) = java.text.Normalizer.normalize(t.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").replace('ı', 'i')

    /** The place on the map as Google knows it: the nearest answer within 300 m, a name match first. */
    suspend fun details(p: Place): MapProviders.Details? = withContext(Dispatchers.IO) {
        if (p.name.isBlank()) return@withContext null
        val key = "%.5f,%.5f,%s".format(Locale.US, p.lat, p.lon, p.name)
        mem[key]?.let { return@withContext it }
        runCatching {
            warm()
            val q = p.name.replace("!", " ").trim()
            val pb = TEMPLATE.replace("{QUERY}", q).replace("{LNG}", "%.7f".format(Locale.US, p.lon)).replace("{LAT}", "%.7f".format(Locale.US, p.lat))
                .replaceFirst(Regex("!1d[0-9.]+"), "!1d3000")
            val root = parse(get("https://www.google.com/search?tbm=map&authuser=0&hl=${hl()}&gl=${gl()}&q=${enc(q)}&pb=${enc(pb)}"))
                ?: return@runCatching null
            val entries = arr(at(root, 64)).ifEmpty { at(root, 0, 1, 0, 14)?.let { listOf(JSONArray().put(JSONObject.NULL).put(it)) } ?: emptyList() }
            val want = fold(p.name)
            val pick = entries.mapNotNull { e ->
                val la = d(at(e, 1, 9, 2)) ?: return@mapNotNull null
                val lo = d(at(e, 1, 9, 3)) ?: return@mapNotNull null
                val m = MapNav.meters(p.lat, p.lon, la, lo)
                if (m > 300) return@mapNotNull null
                val n = fold(s(at(e, 1, 11)).orEmpty())
                val named = n.isNotEmpty() && (n.contains(want) || want.contains(n))
                Triple(e, m, named)
            }.sortedWith(compareBy({ !it.third }, { it.second })).firstOrNull()?.first ?: return@runCatching null
            read(pick, p)
        }.getOrNull()?.also { mem[key] = it }
    }

    private suspend fun read(e: Any?, p: Place): MapProviders.Details {
        val photos = LinkedHashSet<String>()
        fun add(u: String?) { if (u != null && u.contains("googleusercontent")) photos.add(u.replace(Regex("=w\\d+-h\\d+.*$"), "=w800-h600")) }
        arr(at(e, 1, 72, 0)).forEach { add(s(at(it, 6, 0))) }
        arr(at(e, 1, 204, 0)).forEach { add(s(at(it, 1, 2, 0, 0))) }
        val status = s(at(e, 1, 203, 1, 4, 0)) ?: s(at(e, 1, 118, 0, 3, 1, 4, 0)) ?: s(at(e, 1, 203, 1, 8, 0))
        val featureId = s(at(e, 1, 10))
        val placeId = s(at(e, 1, 78))
        val address = s(at(e, 1, 39)).orEmpty()
        val hours = arr(at(e, 1, 203, 0)).ifEmpty { arr(at(e, 1, 118, 0, 3, 0)) }.mapNotNull { day ->
            val name = s(at(day, 0)) ?: return@mapNotNull null
            val ranges = arr(at(day, 3)).mapNotNull { s(at(it, 0)) }
            if (ranges.isEmpty()) null else "$name: ${ranges.joinToString(", ")}"
        }
        val featured = s(at(e, 1, 142, 1, 0, 1, 0, 0))?.trim('"', '“', '”', ' ', '\n')
        val reviews = featureId?.let { runCatching { reviews(it) }.getOrNull() }.orEmpty()
            .ifEmpty { featured?.let { listOf(Triple("", 0, it)) } ?: emptyList() }
        val page = "https://www.google.com/maps/search/?api=1&query=" + enc(listOf(p.name, address).filter { it.isNotBlank() }.joinToString(", ")) +
            (placeId?.let { "&query_place_id=" + enc(it) } ?: "")
        return MapProviders.Details(
            d(at(e, 1, 4, 7)) ?: 0.0, i(at(e, 1, 4, 8)) ?: 0, openNow(status), photos.take(16), reviews, "Google",
            status = status.orEmpty(), price = s(at(e, 1, 4, 2)).orEmpty(), hours = hours, menu = menu(at(e, 1)).orEmpty(), page = page,
            summary = s(at(e, 1, 32, 1, 1)).orEmpty())
    }

    /** "Closed", "Opens 9 AM" mean closed; "Open", "Closes 11 PM" open (Turkish words too). */
    private fun openNow(st: String?): Boolean? {
        val t = st?.trim()?.lowercase(Locale.ROOT) ?: return null
        if (listOf("closed", "opens", "opening", "temporarily", "permanently", "kapalı", "açılış", "açılacak", "geçici", "kalıcı").any { t.startsWith(it) }) return false
        if (listOf("open", "closes", "closing", "açık", "kapanış", "kapanacak").any { t.startsWith(it) }) return true
        return null
    }

    /** The place's own menu page, when Google lists one: a link out (not Google's) whose address speaks of a menu. */
    private fun menu(node: Any?, depth: Int = 0): String? {
        if (depth > 9) return null
        if (node is String) {
            val l = node.lowercase(Locale.ROOT)
            return node.takeIf { l.startsWith("http") && !l.contains("google.") && !l.contains("gstatic") && !l.contains("googleusercontent") &&
                listOf("menu", "menü", "menu.", "/carte", "qrmenu", "qr-menu").any { l.contains(it) } }
        }
        if (node is JSONArray) for (k in 0 until node.length()) menu(node.opt(k), depth + 1)?.let { return it }
        return null
    }

    /** The reviews Google Maps shows first (author, stars, words); empty when Google did not answer as expected. */
    private suspend fun reviews(featureId: String, count: Int = 20): List<Triple<String, Int, String>> {
        val parts = featureId.split(":").map { it.removePrefix("0x") }
        if (parts.size != 2) return emptyList()
        val a = parts[0].toULongOrNull(16) ?: return emptyList()
        val b = parts[1].toULongOrNull(16) ?: return emptyList()
        warm()
        val pb = "!1m2!1y$a!2y$b!2m2!1i0!2i$count!3e1!4m5!3b1!4b1!5b1!6b1!7b1"
        val root = parse(get("https://www.google.com/maps/preview/review/listentitiesreviews?authuser=0&hl=${hl()}&gl=${gl()}&pb=$pb")) ?: return emptyList()
        return arr(at(root, 2)).mapNotNull { r ->
            val text = s(at(r, 3))?.trim() ?: return@mapNotNull null
            Triple(s(at(r, 0, 1)).orEmpty(), i(at(r, 4))?.takeIf { it in 1..5 } ?: 0, text)
        }
    }

    private fun enc(t: String) = URLEncoder.encode(t, "UTF-8").replace("+", "%20").replace("%21", "!")
}
