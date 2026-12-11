package com.umutk.pulse.extras.store

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.umutk.pulse.features.Downloads
import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/*
 * More places the store finds apps in: F-Droid (its search and its repository), GitHub (the APKs of a project's releases), Obtainium (its exported
 * list comes in; an app goes on to Obtainium when it is installed) and a Steam library (a public profile, no key needed; a person's own Web API key
 * is used only when they gave one). Nothing here needs a library: plain HTTPS and org.json.
 */

/** One app one of the sources can install. [apk] is filled once the file to fetch is known; [page] opens in the browser. */
data class SrcApp(
    val source: String,          // "fdroid" or "github"
    val id: String,              // the package name (F-Droid) or owner/repo (GitHub)
    val name: String,
    val summary: String = "",
    val icon: String? = null,
    val page: String = "",
    val version: String = "",
    val apk: String? = null,
    val size: Long = 0L,
    val pkg: String? = null,     // the package name, when it is known (F-Droid always; GitHub once installed)
)

/** One APK of a GitHub release. */
data class GhAsset(val name: String, val url: String, val size: Long)

/** One game of a Steam library. */
data class SteamGame(val appId: Long, val name: String, val minutes: Long)

object StoreSources {
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36 Pulse"

    private fun prefs(c: Context) = c.getSharedPreferences("store_sources", Context.MODE_PRIVATE)

    /** A page's text, or an IOException naming what went wrong (the HTTP code or the network). */
    private fun get(url: String, accept: String? = null, max: Int = 6 * 1024 * 1024): String {
        val con = URL(url).openConnection() as HttpURLConnection
        try {
            con.connectTimeout = 10_000; con.readTimeout = 20_000
            con.setRequestProperty("User-Agent", UA)
            if (accept != null) con.setRequestProperty("Accept", accept)
            val code = con.responseCode
            if (code == 404) throw IOException(tr("Not found", "Bulunamadı"))
            if (code == 403 || code == 429) throw IOException(tr("The site asks to wait a little (too many requests)", "Site biraz beklemeyi istiyor (çok fazla istek)"))
            if (code !in 200..299) throw IOException("HTTP $code")
            val b = con.inputStream.use { s ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (true) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n); if (out.size() > max) throw IOException(tr("Answer too big", "Yanıt çok büyük")) }
                out.toByteArray()
            }
            return String(b, Charsets.UTF_8)
        } finally { con.disconnect() }
    }

    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")

    // ---------- F-Droid ----------

    /** F-Droid's own search: name, summary, icon and the package name from the page address. */
    fun fdroidSearch(q: String): List<SrcApp> {
        val body = get("https://search.f-droid.org/api/search_apps?q=" + enc(q), "application/json")
        val arr = JSONObject(body).optJSONArray("apps") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val page = o.optString("url")
            val pkg = page.substringAfter("/packages/", "").trim('/').substringBefore('/').ifEmpty { return@mapNotNull null }
            SrcApp("fdroid", pkg, o.optString("name").ifEmpty { pkg }, o.optString("summary"), o.optString("icon").ifEmpty { null }, page, pkg = pkg)
        }
    }

    /** The version F-Droid suggests for [pkg] and its APK in the main repository. */
    fun fdroidResolve(pkg: String, name: String = pkg, icon: String? = null, summary: String = ""): SrcApp {
        val o = JSONObject(get("https://f-droid.org/api/v1/packages/" + pkg.trim(), "application/json"))
        val vc = o.optLong("suggestedVersionCode")
        val list = o.optJSONArray("packages") ?: JSONArray()
        var vn = ""
        for (i in 0 until list.length()) { val p = list.optJSONObject(i) ?: continue; if (p.optLong("versionCode") == vc) { vn = p.optString("versionName"); break } }
        if (vc <= 0L) throw IOException(tr("F-Droid lists no version of this app", "F-Droid bu uygulamanın sürümünü listelemiyor"))
        return SrcApp("fdroid", pkg, name, summary, icon, "https://f-droid.org/packages/$pkg/", vn.ifEmpty { vc.toString() },
            "https://f-droid.org/repo/${pkg}_$vc.apk", 0L, pkg)
    }

    /** The version code F-Droid suggests now, for the update check. */
    fun fdroidCode(pkg: String): Long = JSONObject(get("https://f-droid.org/api/v1/packages/$pkg", "application/json")).optLong("suggestedVersionCode")

    // ---------- GitHub ----------

    /** "owner/repo" out of what was typed: the pair itself or any github.com address of the project; null when it is a search. */
    fun ghRepo(input: String): String? {
        val s = input.trim().removeSuffix("/").removeSuffix(".git")
        Regex("""github\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)""").find(s)?.let { return it.groupValues[1] + "/" + it.groupValues[2] }
        return if (Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""").matches(s)) s else null
    }

    fun ghSearch(q: String): List<SrcApp> {
        val o = JSONObject(get("https://api.github.com/search/repositories?per_page=25&q=" + enc("$q android"), "application/vnd.github+json"))
        val arr = o.optJSONArray("items") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { i ->
            val r = arr.optJSONObject(i) ?: return@mapNotNull null
            val full = r.optString("full_name").ifEmpty { return@mapNotNull null }
            val stars = r.optInt("stargazers_count")
            SrcApp("github", full, r.optString("name"), listOf(r.optString("description").takeIf { it != "null" }.orEmpty(), "★ $stars").filter { it.isNotBlank() }.joinToString("  ·  "),
                r.optJSONObject("owner")?.optString("avatar_url"), r.optString("html_url"))
        }
    }

    /** The newest release of [repo] that has an APK (a pre-release only when no full release has one): its tag and its APK files. */
    fun ghRelease(repo: String): Pair<String, List<GhAsset>> {
        val arr = JSONArray(get("https://api.github.com/repos/$repo/releases?per_page=15", "application/vnd.github+json"))
        var fallback: Pair<String, List<GhAsset>>? = null
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            if (r.optBoolean("draft")) continue
            val a = r.optJSONArray("assets") ?: continue
            val apks = (0 until a.length()).mapNotNull { j ->
                val x = a.optJSONObject(j) ?: return@mapNotNull null
                val n = x.optString("name")
                if (!n.lowercase(Locale.ROOT).endsWith(".apk")) null else GhAsset(n, x.optString("browser_download_url"), x.optLong("size"))
            }
            if (apks.isEmpty()) continue
            val tag = r.optString("tag_name")
            if (!r.optBoolean("prerelease")) return tag to apks
            if (fallback == null) fallback = tag to apks
        }
        return fallback ?: throw IOException(tr("No release of this project has an APK", "Bu projenin hiçbir sürümünde APK yok"))
    }

    /** The APK that fits this phone: its processor type in the name first, then one that names none (universal), then the first. */
    fun ghPick(list: List<GhAsset>): GhAsset? {
        if (list.isEmpty()) return null
        val abis = android.os.Build.SUPPORTED_ABIS.map { it.lowercase(Locale.ROOT) }
        val all = listOf("arm64", "armeabi", "armv7", "x86_64", "x86", "aarch64")
        for (abi in abis) {
            val keys = when { abi.startsWith("arm64") -> listOf("arm64", "aarch64"); abi.startsWith("armeabi") -> listOf("armeabi", "armv7"); else -> listOf(abi) }
            list.firstOrNull { a -> val n = a.name.lowercase(Locale.ROOT); keys.any { it in n } }?.let { return it }
        }
        return list.firstOrNull { a -> val n = a.name.lowercase(Locale.ROOT); "universal" in n || all.none { it in n } } ?: list.first()
    }

    // ---------- the apps installed from a source (kept so updates can be found) ----------

    data class Tracked(val source: String, val id: String, val name: String, val version: String, val pkg: String?)

    fun tracked(c: Context): List<Tracked> = runCatching {
        val arr = JSONArray(prefs(c).getString("tracked", "[]"))
        (0 until arr.length()).map { i -> arr.getJSONObject(i).let { Tracked(it.getString("s"), it.getString("id"), it.optString("n"), it.optString("v"), it.optString("p").ifEmpty { null }) } }
    }.getOrDefault(emptyList())

    fun saveTracked(c: Context, list: List<Tracked>) {
        val arr = JSONArray()
        list.distinctBy { it.source + ":" + it.id.lowercase(Locale.ROOT) }.forEach { arr.put(JSONObject().put("s", it.source).put("id", it.id).put("n", it.name).put("v", it.version).put("p", it.pkg ?: "")) }
        prefs(c).edit().putString("tracked", arr.toString()).apply()
    }

    fun track(c: Context, t: Tracked) = saveTracked(c, listOf(t) + tracked(c).filterNot { it.source == t.source && it.id.equals(t.id, true) })
    fun untrack(c: Context, t: Tracked) = saveTracked(c, tracked(c).filterNot { it.source == t.source && it.id.equals(t.id, true) })

    /** The tracked apps that have a newer version now: F-Droid by the version code, GitHub by the release tag that was installed. */
    fun updates(c: Context): List<Tracked> = tracked(c).filter { t ->
        runCatching {
            when (t.source) {
                "fdroid" -> { val now = installedCode(c, t.pkg ?: t.id); now != null && fdroidCode(t.id) > now }
                "github" -> t.version.isNotEmpty() && ghRelease(t.id).first != t.version
                else -> false
            }
        }.getOrDefault(false)
    }

    fun installedCode(c: Context, pkg: String): Long? = runCatching {
        val i = c.packageManager.getPackageInfo(pkg, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) i.longVersionCode else @Suppress("DEPRECATION") i.versionCode.toLong()
    }.getOrNull()

    // ---------- fetching and installing ----------

    /** The build can install an APK itself (not the Play one and not the safe one); otherwise the app's page opens. */
    val canInstall get() = com.umutk.pulse.BuildConfig.APK_INSTALL && !com.umutk.pulse.BuildConfig.SAFE

    /** Downloads [url] into the installer cache and hands it to Pulse's install window. [onProgress] gets 0..1. */
    suspend fun install(c: Context, key: String, url: String, size: Long, onProgress: (Float) -> Unit) {
        require(url.startsWith("https://")) { "https only" }
        val f = File(c.cacheDir, "installer/src-" + key.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".apk")
        f.parentFile?.mkdirs(); f.delete()
        Downloads.fetchFile(c, url, f, size, onProgress)
        if (f.length() < 1024) { f.delete(); throw IOException(tr("The file is not an APK", "Dosya APK değil")) }
        val uri = androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)
        c.startActivity(Intent(Intent.ACTION_VIEW).setClassName(c.packageName, "com.umutk.pulse.features.InstallActivity")
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---------- Obtainium ----------

    private val OBTAINIUM = listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid")
    fun obtainiumPkg(c: Context): String? = OBTAINIUM.firstOrNull { installedCode(c, it) != null }

    /** Hands a project's address to Obtainium, which then keeps it up to date. */
    fun toObtainium(c: Context, url: String): Boolean = runCatching {
        c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("obtainium://add/$url")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    /** One app of an Obtainium export: its address and name; [repo]/[pkg] are filled when the address is GitHub or F-Droid, which Pulse can install from. */
    data class ObtApp(val name: String, val url: String, val id: String, val repo: String?, val fdroid: String?)

    /** Reads an Obtainium export (Obtainium > Import/Export > Export): {"apps":[{"id","url","name","author"}...]}. */
    fun readObtainium(c: Context, uri: Uri): List<ObtApp> {
        val text = c.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: throw IOException(tr("Cannot read the file", "Dosya okunamıyor"))
        val root = text.trim()
        val arr = if (root.startsWith("[")) JSONArray(root) else JSONObject(root).optJSONArray("apps") ?: throw IOException(tr("Not an Obtainium export", "Obtainium dışa aktarımı değil"))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val url = o.optString("url").ifEmpty { return@mapNotNull null }
            val id = o.optString("id")
            val fd = Regex("""f-droid\.org/(?:[a-z_A-Z-]+/)?packages/([A-Za-z0-9_.]+)""").find(url)?.groupValues?.get(1)
            ObtApp(o.optString("name").ifEmpty { id.ifEmpty { url } }, url, id, ghRepo(url), fd)
        }
    }

    fun saveObtainium(c: Context, list: List<ObtApp>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("n", it.name).put("u", it.url).put("i", it.id)) }
        prefs(c).edit().putString("obtainium", arr.toString()).apply()
    }

    fun obtainium(c: Context): List<ObtApp> = runCatching {
        val arr = JSONArray(prefs(c).getString("obtainium", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i); val url = o.getString("u")
            ObtApp(o.optString("n"), url, o.optString("i"), ghRepo(url), Regex("""f-droid\.org/(?:[a-z_A-Z-]+/)?packages/([A-Za-z0-9_.]+)""").find(url)?.groupValues?.get(1))
        }
    }.getOrDefault(emptyList())

    // ---------- Steam ----------

    fun steamProfile(c: Context) = prefs(c).getString("steam_profile", "").orEmpty()
    fun steamKey(c: Context) = prefs(c).getString("steam_key", "").orEmpty()
    fun setSteam(c: Context, profile: String, key: String) = prefs(c).edit().putString("steam_profile", profile.trim()).putString("steam_key", key.trim()).apply()

    private fun steamCache(c: Context) = File(c.filesDir, "store_sources/steam.json")

    /** The SteamID64 of what was typed: the number itself, a /profiles/ address, or a custom name (/id/name) asked of Steam. */
    fun steamId(input: String): String {
        val s = input.trim().removeSuffix("/")
        Regex("""(7656\d{13})""").find(s)?.let { return it.groupValues[1] }
        val name = Regex("""/id/([^/?#]+)""").find(s)?.groupValues?.get(1) ?: s
        if (name.isEmpty()) throw IOException(tr("Type a profile", "Bir profil yaz"))
        val xml = get("https://steamcommunity.com/id/" + enc(name) + "/?xml=1")
        return Regex("""<steamID64>(\d+)</steamID64>""").find(xml)?.groupValues?.get(1) ?: throw IOException(tr("No Steam profile has this name", "Bu adla Steam profili yok"))
    }

    /** The games of a public Steam library: the person's own Web API key when given, else the profile's public games list. */
    fun steamGames(c: Context, input: String, key: String): List<SteamGame> {
        val id = steamId(input)
        val list = if (key.isNotBlank()) steamByKey(id, key) else steamPublic(id)
        if (list.isEmpty()) throw IOException(tr("No games are shown: the profile or its game details may be private", "Oyun görünmüyor: profil ya da oyun ayrıntıları gizli olabilir"))
        val sorted = list.distinctBy { it.appId }.sortedByDescending { it.minutes }
        runCatching {
            val arr = JSONArray(); sorted.forEach { arr.put(JSONObject().put("a", it.appId).put("n", it.name).put("m", it.minutes)) }
            steamCache(c).apply { parentFile?.mkdirs() }.writeText(arr.toString())
        }
        return sorted
    }

    fun steamCached(c: Context): List<SteamGame> = runCatching {
        val arr = JSONArray(steamCache(c).readText())
        (0 until arr.length()).map { i -> arr.getJSONObject(i).let { SteamGame(it.getLong("a"), it.optString("n"), it.optLong("m")) } }
    }.getOrDefault(emptyList())

    private fun steamByKey(id: String, key: String): List<SteamGame> {
        val o = JSONObject(get("https://api.steampowered.com/IPlayerService/GetOwnedGames/v1/?include_appinfo=1&include_played_free_games=1&format=json&steamid=$id&key=" + enc(key)))
        val arr = o.optJSONObject("response")?.optJSONArray("games") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { SteamGame(it.optLong("appid"), it.optString("name"), it.optLong("playtime_forever")) } }
    }

    /** The public games page: its XML form, else the list the page carries for its own script. */
    private fun steamPublic(id: String): List<SteamGame> {
        runCatching {
            val xml = get("https://steamcommunity.com/profiles/$id/games/?tab=all&xml=1")
            val games = Regex("""<game>(.*?)</game>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).mapNotNull { m ->
                val g = m.groupValues[1]
                val app = Regex("""<appID>(\d+)</appID>""").find(g)?.groupValues?.get(1)?.toLongOrNull() ?: return@mapNotNull null
                val name = Regex("""<name>(?:<!\[CDATA\[)?(.*?)(?:]]>)?</name>""", RegexOption.DOT_MATCHES_ALL).find(g)?.groupValues?.get(1)?.trim().orEmpty()
                val hours = Regex("""<hoursOnRecord>([\d.,]+)</hoursOnRecord>""").find(g)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                SteamGame(app, name, (hours * 60).toLong())
            }.toList()
            if (games.isNotEmpty()) return games
        }
        val html = get("https://steamcommunity.com/profiles/$id/games/?tab=all")
        val attr = Regex("""data-profile-gameslist="([^"]*)"""").find(html)?.groupValues?.get(1)
        val json = attr?.let { androidx.core.text.HtmlCompat.fromHtml(it, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString() }
            ?.let { runCatching { JSONObject(it).optJSONArray("rgGames") }.getOrNull() }
            ?: Regex("""var rgGames = (\[.*?]);""", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1)?.let { runCatching { JSONArray(it) }.getOrNull() }
            ?: return emptyList()
        return (0 until json.length()).mapNotNull { i -> json.optJSONObject(i)?.let { SteamGame(it.optLong("appid"), it.optString("name"), it.optLong("playtime_forever")) } }
    }

    fun steamCover(appId: Long) = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/library_600x900.jpg"
    fun steamHeader(appId: Long) = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/header.jpg"
    fun steamPage(appId: Long) = "https://store.steampowered.com/app/$appId/"
}
