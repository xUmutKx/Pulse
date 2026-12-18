// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Aptoide: a public catalogue with a plain JSON API (no account). A search gives each app's own APK address, size and version,
 * so an Aptoide app is fetched and installed like an F-Droid one. Its file has an MD5 (not a SHA-256): the size is what is checked.
 */
object AptoideRepo {
    private const val API = "https://ws75.aptoide.com/api/7"

    private fun get(u: String): JSONObject? = runCatching {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 12000; c.setRequestProperty("User-Agent", "PunkStore")
        try { if (c.responseCode == 200) JSONObject(c.inputStream.bufferedReader().readText()) else null } finally { c.disconnect() }
    }.getOrNull()

    private fun toItem(o: JSONObject): AppItem? {
        val pkg = o.optString("package").ifBlank { return null }
        val f = o.optJSONObject("file") ?: return null
        val path = f.optString("path").ifBlank { f.optString("path_alt") }.ifBlank { return null }
        // a file Aptoide itself flags as malware is never offered
        if (f.optJSONObject("malware")?.optString("rank").equals("CRITICAL", true)) return null
        val stats = o.optJSONObject("stats")
        val downloads = stats?.optLong("pdownloads")?.takeIf { it > 0 } ?: stats?.optLong("downloads") ?: 0L
        val rating = (stats?.optJSONObject("prating") ?: stats?.optJSONObject("rating"))?.optDouble("avg", 0.0)?.toFloat() ?: 0f
        val store = o.optJSONObject("store")?.optString("name").orEmpty()
        // the app page's pictures and text (only the full app record has them; a search row does not)
        val media = o.optJSONObject("media")
        val shots = media?.optJSONArray("screenshots")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("url")?.takeIf { u -> u.startsWith("http") } } }.orEmpty()
        return AppItem(
            screenshots = shots.take(12), description = media?.optString("description").orEmpty(),
            pkg = pkg, name = o.optString("name").ifBlank { pkg },
            summary = listOf("Aptoide", store.takeIf { it.isNotBlank() && it != "apps" }).filterNotNull().joinToString(" · "),
            icon = o.optString("icon").ifBlank { null }, banner = o.optString("graphic"),
            apkUrl = path, apkSize = o.optLong("size").takeIf { it > 0 } ?: f.optLong("filesize"),
            versionName = f.optString("vername"), versionCode = f.optLong("vercode"),
            source = "APTOIDE", rating = rating, installs = if (downloads > 0) "$downloads+" else "",
            developer = o.optJSONObject("developer")?.optString("name").orEmpty(),
            web = "https://${o.optString("uname").ifBlank { pkg }}.en.aptoide.com/app",
        )
    }

    /** The apps a search finds on Aptoide (best first, as Aptoide orders them). */
    suspend fun search(q: String, limit: Int = 25): List<AppItem> = withContext(Dispatchers.IO) {
        if (!Mirrors.on("APTOIDE")) return@withContext emptyList()
        val o = get("$API/apps/search?query=${URLEncoder.encode(q, "UTF-8")}&limit=$limit") ?: return@withContext emptyList()
        val l = o.optJSONObject("datalist")?.optJSONArray("list") ?: return@withContext emptyList()
        (0 until l.length()).mapNotNull { toItem(l.getJSONObject(it)) }
    }

    /** The app with this package name on Aptoide, or null when Aptoide has none. */
    suspend fun byPackage(pkg: String): AppItem? = withContext(Dispatchers.IO) {
        if (!Mirrors.on("APTOIDE")) return@withContext null
        get("$API/app/getMeta?package_name=${URLEncoder.encode(pkg, "UTF-8")}")?.optJSONObject("data")?.let { toItem(it) }
    }
}

/**
 * The stores whose pages are opened in the browser for an app (their downloads sit behind a check made for people: a captcha or
 * Cloudflare), with the address of their search for it.
 */
object WebStores {
    class W(val name: String, val host: String, val url: (AppItem) -> String)
    val all = listOf(
        W("Uptodown", "uptodown.com") { "https://en.uptodown.com/android/search/" + URLEncoder.encode(it.name, "UTF-8") },
        W("APKPure", "apkpure.com") { "https://apkpure.com/search?q=" + URLEncoder.encode(it.pkg, "UTF-8") },
        W("APKMirror", "apkmirror.com") { "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=" + URLEncoder.encode(it.pkg, "UTF-8") },
        W("APKCombo", "apkcombo.com") { "https://apkcombo.com/search/" + URLEncoder.encode(it.pkg, "UTF-8") },
        W("TapTap", "taptap.io") { "https://www.taptap.io/search/" + URLEncoder.encode(it.name, "UTF-8") },
    )
}

/** The short name of a source, as shown beside a result and in the list of sources. */
fun sourceName(s: String) = when (s) {
    "PLAY" -> "Google Play"; "FDROID" -> "F-Droid"; "STEAM" -> "Steam"; "APTOIDE" -> "Aptoide"; "GITHUB" -> "GitHub"; "GITLAB" -> "GitLab"; "CODEBERG" -> "Codeberg"; "OBTAINIUM" -> "Obtainium"; "LOCAL" -> t("Cihaz", "Device"); "WEB" -> t("Web", "Web"); "SITES" -> t("APK siteleri", "APK sites"); "MORPHE" -> "Helper for Morphe"
    else -> Mirrors.site(s)?.name ?: s.lowercase().replaceFirstChar { it.uppercase() }
}

/** The colour of a source's mark. */
fun sourceColor(s: String) = androidx.compose.ui.graphics.Color(when (s) {
    "PLAY" -> 0xFF34A853; "FDROID" -> 0xFF1976D2; "STEAM" -> 0xFF66C0F4; "APTOIDE" -> 0xFFFF6600; "GITHUB" -> 0xFF8B949E; "GITLAB" -> 0xFFFC6D26; "CODEBERG" -> 0xFF2185D0; "OBTAINIUM" -> 0xFF8BC34A; "MORPHE" -> 0xFFFF8A00
    else -> Mirrors.site(s)?.color ?: 0xFF9E9E9E
})
