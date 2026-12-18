// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * The APK sites (the stores MultiStore reads: github.com/FedeFluork/multistore): searched, listed on an app's page with their versions, and
 * fetched straight into the download queue, so nothing has to be done in a browser. APKCombo, APKMirror, APKMODY, AN1, MODYOLO and LiteAPKs
 * give their files directly; Uptodown, PDALIFE, APKPure and TapTap keep theirs behind a check made for people, so their pages open in the
 * store's own browser and the APK they hand out goes into the same queue. When a site puts a check in front of a direct one too (Cloudflare),
 * its page opens the same way.
 *
 * Five of them (APKMODY, AN1, MODYOLO, LiteAPKs, PDALIFE) give out modified builds ("MOD"): they are marked so, and such a file is signed by
 * somebody else than the developer, so it does not update over the original app.
 */
object Mirrors {
    class Site(val id: String, val name: String, val color: Long, val mod: Boolean, val direct: Boolean, val search: (String) -> String)

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    val sites = listOf(
        Site("APKCOMBO", "APKCombo", 0xFF1FB37A, false, true) { "https://apkcombo.com/search/" + enc(it).replace("+", "%20") },
        Site("APKMIRROR", "APKMirror", 0xFFFF8A00, false, true) { "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=" + enc(it) },
        Site("APKMODY", "APKMODY", 0xFF43A047, true, true) { "https://apkmody.mobi/?s=" + enc(it) },
        Site("AN1", "AN1", 0xFF7CB342, true, true) { "https://an1.com/index.php?do=search&subaction=search&story=" + enc(it) },
        Site("MODYOLO", "MODYOLO", 0xFFE91E63, true, true) { "https://modyolo.com/?s=" + enc(it) },
        Site("LITEAPKS", "LiteAPKs", 0xFF00ACC1, true, true) { "https://liteapks.com/?s=" + enc(it) },
        Site("UPTODOWN", "Uptodown", 0xFF1F8BEF, false, true) { "https://en.uptodown.com/android/search/" + enc(it).replace("+", "%20") },
        Site("APKPURE", "APKPure", 0xFF24CD77, false, true) { "https://apkpure.com/search?q=" + enc(it) },
        Site("PDALIFE", "PDALIFE", 0xFFE53935, true, false) { "https://pdalife.com/search/" + enc(it).replace("+", "%20") + "/" },
        Site("TAPTAP", "TapTap", 0xFF14D9C5, false, false) { "https://www.taptap.io/search/" + enc(it).replace("+", "%20") },
        // browser-only sites added in 1.01: their search opens in the phone's own browser
        Site("APKFAB", "APKFab", 0xFF2E7D32, false, false) { "https://apkfab.com/search?q=" + enc(it) },
        Site("APKSUPPORT", "APK Support", 0xFF3949AB, false, false) { "https://apk.support/search?q=" + enc(it) },
        Site("HAPPYMOD", "HappyMod", 0xFFFFC107, true, false) { "https://happymod.com/search.html?q=" + enc(it) },
        Site("APKDONE", "APKDone", 0xFF00897B, true, false) { "https://apkdone.com/?s=" + enc(it) },
        Site("FIVEPLAY", "5Play", 0xFF8E24AA, true, false) { "https://5play.org/en/index.php?do=search&subaction=search&story=" + enc(it) },
    )
    /** Sites whose search finds an app by its package name (so the browser lands on the right app). */
    val byPackage = setOf("APKCOMBO", "APKMIRROR", "APKPURE", "APKFAB", "APKSUPPORT")
    fun site(id: String) = sites.firstOrNull { it.id == id }
    fun isMirror(source: String) = sites.any { it.id == source }

    /** Which sites are on (all of them unless switched off in the settings). Set by the Store. */
    var prefs: android.content.SharedPreferences? = null
    /** Off until switched on in the settings. */
    private val offByDefault = setOf("TAPTAP", "APTOIDE")  // Aptoide answers most phones with 403 now: off until switched on
    fun on(id: String) = prefs?.getBoolean("src_$id", id !in offByDefault) ?: (id !in offByDefault)
    fun set(id: String, v: Boolean) { prefs?.edit()?.putBoolean("src_$id", v)?.apply() }

    private const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private val jar = object : CookieJar {
        private val m = HashMap<String, MutableList<Cookie>>()
        @Synchronized override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) { val l = m.getOrPut(url.host) { mutableListOf() }; cookies.forEach { c -> l.removeAll { it.name == c.name }; l.add(c) } }
        @Synchronized override fun loadForRequest(url: HttpUrl): List<Cookie> = m[url.host].orEmpty().filter { it.expiresAt > System.currentTimeMillis() }
    }
    private val client: OkHttpClient by lazy { http.newBuilder().cookieJar(jar).connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build() }
    private val noRedirect: OkHttpClient by lazy { client.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    /** The site answered with its check for people (Cloudflare) instead of the page. */
    class Blocked(val url: String) : Exception(t("Site bir doğrulama istiyor", "The site asks for a check"))

    private fun req(url: String, referer: String? = null) = Request.Builder().url(url).header("User-Agent", UA)
        .header("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8").header("Accept-Language", "en-US,en;q=0.8")
        .apply { if (referer != null) header("Referer", referer) }

    private fun text(url: String, referer: String? = null): String = client.newCall(req(url, referer).build()).execute().use { r ->
        val body = r.body?.string().orEmpty()
        if (r.code == 403 || r.code == 503 || r.code == 429 || body.contains("<title>Just a moment", true) || body.contains("cf-chl", false)) throw Blocked(url)
        if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
        body
    }
    private fun page(url: String, referer: String? = null): Document = Jsoup.parse(text(url, referer), url)

    private fun Element.txt(sel: String) = selectFirst(sel)?.text()?.trim().orEmpty()
    private fun Element.img(sel: String = "img") = selectFirst(sel)?.let { i -> listOf("data-src", "data-lazy-src", "src").map { i.absUrl(it) }.firstOrNull { it.startsWith("http") && !it.contains("default.png") && !it.endsWith(".gif") } }

    /** "52.55 MB", "350.9Mb", "1.2 GB" -> bytes. */
    fun bytes(s: String?): Long {
        val m = Regex("""([\d.,]+)\s*([KMG])i?b""", RegexOption.IGNORE_CASE).find(s ?: return 0) ?: return 0
        val n = m.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return 0
        return (n * when (m.groupValues[2].uppercase()) { "K" -> 1024.0; "M" -> 1024.0 * 1024; else -> 1024.0 * 1024 * 1024 }).toLong()
    }

    private val PKG = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$""")

    /** An item of site [id]: under its package name when the site gives it, else under "m:SITE:ref" (the real one is read from the APK later). */
    private fun item(id: String, ref: String, name: String, pkg: String? = null, icon: String? = null, version: String = "", size: Long = 0, dev: String = "", web: String = "", summary: String = "", rating: Float = 0f, ver: String = "") =
        AppItem(
            pkg = pkg?.takeIf { PKG.matches(it) } ?: "m:$id:$ref", name = name.ifBlank { ref }, icon = icon, versionName = version, apkSize = size, developer = dev, web = web,
            summary = summary.ifBlank { site(id)?.name.orEmpty() + if (site(id)?.mod == true) " · MOD" else "" }, source = id, rating = rating,
            tags = listOfNotNull(site(id)?.name, "MOD".takeIf { site(id)?.mod == true }), extra = buildMap { put("ref", ref); if (ver.isNotBlank()) put("ver", ver) },
        )

    // ---------------- searching ----------------

    /** One site's results for [q]; an empty list when it does not answer or blocks (a search never fails because of one site). */
    suspend fun search(id: String, q: String): List<AppItem> = withContext(Dispatchers.IO) {
        runCatching {
            when (id) {
                "APKCOMBO" -> comboSearch(q)
                "APKMIRROR" -> mirrorSearch(q)
                "APKMODY" -> modySearch(q)
                "AN1" -> an1Search(q)
                "MODYOLO" -> yoloSearch(q)
                "LITEAPKS" -> liteSearch(q)
                "UPTODOWN" -> utdSearch(q)
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    /** Every site that is switched on and gives files directly, asked at once; a slow site is left out after 12 seconds. */
    suspend fun searchAll(q: String): List<AppItem> = coroutineScope {
        sites.filter { it.direct && on(it.id) }.map { s -> async { withTimeoutOrNull(12_000L) { search(s.id, q) }.orEmpty() } }.awaitAll().flatten()
    }

    /** The words of a query all appear in [name] (the WordPress searches of some sites return loosely related posts). */
    private fun fits(name: String, q: String): Boolean {
        val n = name.lowercase()
        return q.lowercase().split(Regex("\\s+")).filter { it.length > 1 }.all { n.contains(it) }
    }

    private fun comboSearch(q: String): List<AppItem> {
        val d = page(site("APKCOMBO")!!.search(q))
        val re = Regex("""^https://apkcombo\.com/([^/]+)/([A-Za-z0-9_.]+)/$""")
        val rows = d.select(".akx-best, .akx-row").ifEmpty { d.select("a[href]").mapNotNull { it.parent() } }
        val seen = HashSet<String>()
        return rows.mapNotNull { r ->
            val a = r.select("a[href]").firstOrNull { re.matches(it.absUrl("href")) } ?: return@mapNotNull null
            val m = re.find(a.absUrl("href"))!!
            val pkg = m.groupValues[2]
            if (!seen.add(pkg)) return@mapNotNull null
            val name = r.txt(".akx-best__n, .akx-row__n").ifBlank { a.text() }.ifBlank { return@mapNotNull null }
            val dev = r.txt(".akx-best__dev, .akx-row__m").substringBefore('·').trim()
            item("APKCOMBO", "${m.groupValues[1]}/$pkg", name, pkg, r.img(), dev = dev, web = a.absUrl("href"),
                size = bytes(r.text()), version = Regex("""\bv(\d[\w.\-]*)""").find(r.text())?.groupValues?.get(1).orEmpty())
        }
    }

    private fun mirrorSearch(q: String): List<AppItem> {
        val d = page(site("APKMIRROR")!!.search(q))
        val seen = HashSet<String>()
        return d.select("div.appRow").mapNotNull { r ->
            val a = r.selectFirst("h5.appRowTitle a[href]") ?: return@mapNotNull null
            // /apk/<developer>/<app>/<release>/ -> one entry per app (the newest release comes first)
            val segs = a.absUrl("href").substringAfter("apkmirror.com/").trim('/').split('/')
            if (segs.size < 3 || segs[0] != "apk") return@mapNotNull null
            val app = segs.take(3).joinToString("/")
            if (!seen.add(app)) return@mapNotNull null
            val title = a.text().trim()
            val ver = Regex("""\s(\d[\w.\-]*)(\s|$)""").find(title)?.groupValues?.get(1).orEmpty()
            item("APKMIRROR", segs.take(4).joinToString("/"), title.substringBefore(" $ver").ifBlank { title }, null, r.img(), version = ver,
                dev = r.txt("a.byDeveloper").removePrefix("by ").trim(), web = a.absUrl("href"))
        }
    }

    private fun modySearch(q: String): List<AppItem> {
        val d = page(site("APKMODY")!!.search(q))
        return d.select(".flex-container article.card > a[href]").mapNotNull { a ->
            val path = a.absUrl("href").substringAfter("apkmody.mobi/").trim('/')
            if (!Regex("""(apps|games)/[a-z0-9-]+""").matches(path)) return@mapNotNull null
            val name = a.txt(".card-title .truncate").ifBlank { return@mapNotNull null }
            val ex = a.txt("p.card-excerpt")
            item("APKMODY", path, name, null, a.img(), version = Regex("""v(\d[\w.\-]*)""").find(ex)?.groupValues?.get(1).orEmpty(),
                web = "https://apkmody.mobi/$path", summary = "APKMODY · MOD" + ex.substringAfter('•', "").trim().let { if (it.isNotBlank()) " · $it" else "" })
        }.filter { fits(it.name, q) || fits(it.summary, q) }.take(10)
    }

    private fun an1Search(q: String): List<AppItem> {
        val d = page(site("AN1")!!.search(q))
        return d.select("div.item_app").mapNotNull { r ->
            val a = r.selectFirst(".cont .data .name a[href]") ?: return@mapNotNull null
            val stem = a.absUrl("href").substringAfter("an1.com/").removeSuffix(".html")
            if (!Regex("""\d+-[a-z0-9-]+""").matches(stem)) return@mapNotNull null
            item("AN1", stem, a.text().trim(), null, r.img(".img img[src]"), dev = r.txt(".cont .data .developer"), web = a.absUrl("href"),
                rating = r.txt(".meta li.current-rating").toFloatOrNull() ?: 0f)
        }
    }

    private fun yoloSearch(q: String): List<AppItem> {
        val url = "https://modyolo.com/wp-json/wp/v2/posts?per_page=20&_embed=wp%3Afeaturedmedia&_fields=id,slug,link,title,_links,_embedded&search=" + enc(q) +
            "&categories_exclude=5410,10637,10638,10639,10640,10644"
        val arr = org.json.JSONArray(text(url))
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val name = Jsoup.parse(o.optJSONObject("title")?.optString("rendered").orEmpty()).text()
            val icon = o.optJSONObject("_embedded")?.optJSONArray("wp:featuredmedia")?.optJSONObject(0)?.optString("source_url")
            item("MODYOLO", o.optString("slug") + "-" + o.optLong("id"), name, null, icon?.ifBlank { null }, web = o.optString("link"))
        }.filter { fits(it.name, q) }.take(10)
    }

    private fun liteSearch(q: String): List<AppItem> {
        val d = page(site("LITEAPKS")!!.search(q))
        return d.select("div#apps-grid > article").mapNotNull { r ->
            val a = r.selectFirst("a[href]") ?: return@mapNotNull null
            val slug = a.absUrl("href").substringAfter("liteapks.com/").removeSuffix(".html").trim('/')
            if (!Regex("""[a-z0-9][a-z0-9-]*""").matches(slug)) return@mapNotNull null
            item("LITEAPKS", slug, r.txt("h2").ifBlank { return@mapNotNull null }, null, r.img("figure img"),
                version = r.selectFirst("p span[aria-label]")?.text()?.trim()?.removePrefix("v").orEmpty(), web = a.absUrl("href"))
        }
    }

    /**
     * Uptodown has no search page without a browser, but every app lives at "<name>.en.uptodown.com/android": the name is tried as it is
     * written and without spaces. Its page gives the app's number, which lists every old version.
     */
    private fun utdSearch(q: String): List<AppItem> {
        val words = q.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty() || PKG.matches(q.trim())) return emptyList()
        return listOf(words.joinToString("-"), words.joinToString("")).distinct().firstNotNullOfOrNull { slug ->
            runCatching {
                val u = "https://$slug.en.uptodown.com/android"
                val d = page(u)
                val code = d.selectFirst("[data-code]")?.attr("data-code")?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val name = d.txt("h1#detail-app-name").ifBlank { d.txt("h1") }.ifBlank { return@runCatching null }
                // the page names no package (its Play link can be another edition): the real one is read from the APK
                item("UPTODOWN", "$slug|$code", name, null, d.img("#detail-app-icon img, img#detail-app-icon, .detail img"), version = d.txt(".version").trim(),
                    dev = d.txt(".author a, .author"), web = u)
            }.getOrNull()
        }?.let(::listOf).orEmpty()
    }

    /**
     * The entries of the direct sites for an app already known by [name] and [pkg] (for its page): APKCombo by its package name, the
     * others by name (only results whose name starts with it). Each site gets 12 seconds.
     */
    suspend fun findFor(name: String, pkg: String?, each: (List<AppItem>) -> Unit = {}): List<AppItem> = coroutineScope {
        val base = name.substringBefore(':').substringBefore(" - ").substringBefore(" (").trim()
        if (base.length < 2) return@coroutineScope emptyList()
        fun same(a: AppItem) = a.name.lowercase().let { n -> n == base.lowercase() || n.startsWith(base.lowercase() + " ") || n.startsWith(base.lowercase() + " (") || n.startsWith(base.lowercase() + ":") }
        sites.filter { it.direct && on(it.id) }.map { s ->
            async {
                withTimeoutOrNull(12_000L) {
                    when {
                        // APKPure: its download host answers by package name alone, no page needed
                        s.id == "APKPURE" -> if (pkg != null) listOf(item("APKPURE", pkg, base, pkg, web = "https://apkpure.com/search?q=$pkg")) else emptyList()
                        s.id == "APKCOMBO" && pkg != null -> search(s.id, pkg).filter { it.pkg == pkg }
                        s.id == "APKMIRROR" && pkg != null -> search(s.id, pkg).filter(::same).take(1)
                        else -> search(s.id, base).filter(::same).take(1)
                    }
                }.orEmpty().also(each)
            }
        }.awaitAll().flatten()
    }

    // ---------------- versions ----------------

    /** The versions a site offers for [a], newest first, each as its own item (a tap fetches that one); empty when it lists none. */
    suspend fun versions(a: AppItem): List<AppItem> = withContext(Dispatchers.IO) {
        val ref = a.extra["ref"] ?: return@withContext emptyList()
        runCatching {
            when (a.source) {
                "UPTODOWN" -> {
                    val slug = ref.substringBefore('|'); val code = ref.substringAfter('|', "")
                    (1..4).flatMap { n ->
                        val o = runCatching { Json.parseToJsonElement(text("https://$slug.en.uptodown.com/android/apps/$code/versions/$n")).jsonObject }.getOrNull()
                        o?.get("data")?.jsonArray.orEmpty().mapNotNull { e ->
                            val v = e.jsonObject; val id = v["fileID"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                            a.copy(versionName = v["version"]?.jsonPrimitive?.contentOrNull.orEmpty(), versionCode = 0, apkSize = 0, apkUrl = "",
                                extra = a.extra + ("ver" to id))
                        }.also { if (it.isEmpty()) return@flatMap it }
                    }.distinctBy { it.extra["ver"] }
                }
                // the app's own page lists its recent releases ("All versions"): each one is a release page of its own
                "APKMIRROR" -> {
                    val app = ref.split('/').take(3).joinToString("/")
                    val d = page("https://www.apkmirror.com/$app/")
                    d.select("a[href]").mapNotNull { l ->
                        val path = l.absUrl("href").substringAfter("apkmirror.com/", "").trimEnd('/')
                        if (!path.startsWith("$app/") || !path.endsWith("-release") || path.count { it == '/' } != 3) return@mapNotNull null
                        val v = Regex("""\d+(?:[.\-]\d+)+(?:[.\-](?:alpha|beta|rc)\d*)?""", RegexOption.IGNORE_CASE).findAll(l.text()).lastOrNull()?.value
                            ?: Regex("""(\d+(?:-\d+)+)-release$""").find(path)?.groupValues?.get(1)?.replace('-', '.') ?: return@mapNotNull null
                        a.copy(versionName = v, versionCode = 0, apkSize = 0, pkg = a.pkg, extra = a.extra + ("ref" to path))
                    }.distinctBy { it.extra["ref"] }.take(40)
                }
                "APKCOMBO" -> {
                    val d = page("https://apkcombo.com/$ref/download/apk")
                    val latest = d.selectFirst("#download-button")
                    val first = listOfNotNull(latest?.let { b ->
                        val n = d.selectFirst(".ak-dlrow__n bdi")?.text()?.trim() ?: d.txt(".ak-dlrow__n"); val v = Regex("""\d+(\.\d+)+[\w\-]*""").find(n)?.value?.removeSuffix("XAPK")?.removeSuffix("APK").orEmpty()
                        a.copy(versionName = v.ifBlank { a.versionName }, apkSize = bytes(b.attr("aria-label")), extra = a.extra + ("ver" to "apk"))
                    })
                    first + d.select("a.ak-var[href]").mapNotNull { v ->
                        val seg = v.absUrl("href").trimEnd('/').substringAfterLast("/old-versions/", "").ifBlank { return@mapNotNull null }
                        val m = v.txt(".ak-var__m").split('·').map { it.trim() }
                        a.copy(versionName = m.firstOrNull().orEmpty().ifBlank { seg }, apkSize = bytes(m.getOrNull(1)), extra = a.extra + ("ver" to "old-versions/$seg"))
                    }
                }
                "MODYOLO" -> {
                    val d = page("https://modyolo.com/download/$ref/1")
                    d.select("#accordion-versions > div").mapNotNull { it ->
                        val tg = it.selectFirst("a.toggler[href^=#version-]") ?: return@mapNotNull null
                        val n = tg.attr("href").removePrefix("#version-").toIntOrNull() ?: return@mapNotNull null
                        a.copy(versionName = tg.text().trim().removePrefix("v"), apkSize = bytes(it.txt(".collapse a[href] .ml-auto")), extra = a.extra + ("ver" to n.toString()))
                    }.ifEmpty { listOf(a.copy(versionName = d.txt("h1.h5").substringAfter(" - ").removePrefix("v"))) }
                }
                "APKMODY" -> {
                    val d = page("https://apkmody.mobi/$ref/history")
                    d.select(".historyListRows .historyItem a[href]").mapNotNull { h ->
                        a.copy(versionName = h.txt(".top .font18").removePrefix("Ver ").removePrefix("v").trim().ifBlank { return@mapNotNull null }, apkSize = bytes(h.txt(".bottom .grayColor")),
                            extra = a.extra + ("ver" to h.absUrl("href")))
                    }.ifEmpty { listOf(modyLatest(a)) }
                }
                "AN1" -> {
                    val d = page("https://an1.com/$ref.html")
                    listOf(a.copy(versionName = d.txt("[itemprop=softwareVersion]"), apkSize = bytes(d.txt("[itemprop=fileSize]")),
                        developer = a.developer.ifBlank { d.txt("[itemprop=publisher] [itemprop=name]") }))
                }
                "LITEAPKS" -> {
                    val det = page("https://liteapks.com/$ref.html")
                    val dl = det.selectFirst(".app-cta a[href]")?.absUrl("href") ?: return@runCatching emptyList()
                    page(dl, det.location()).select("a.dl-item[href]").mapNotNull { x ->
                        val label = x.txt("div.min-w-0 > span:nth-of-type(2)")
                        val head = x.closest("div.border-border")?.child(0)?.text()?.trim().orEmpty()
                        val v = (if (Regex("""v?\d[\d.]*.*""").matches(label)) label else listOf(head, label).filter { it.isNotBlank() }.joinToString(" ")).removePrefix("v")
                        a.copy(versionName = v.ifBlank { return@mapNotNull null }, apkSize = bytes(x.txt("span.ml-auto")), extra = a.extra + ("ver" to x.absUrl("href")))
                    }
                }
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    private fun modyLatest(a: AppItem): AppItem {
        val d = page("https://apkmody.mobi/${a.extra["ref"]}")
        val rows = d.select("figure.wp-block-table table tr").associate { it.txt("th") to it.txt("td") }
        return a.copy(versionName = rows["Version"].orEmpty(), apkSize = bytes(rows["Size"]), developer = rows["Publisher"].orEmpty())
    }

    // ---------------- the file ----------------

    /**
     * The address of [a]'s file (the version picked, else the newest), asked for now: the sites' links expire. A site that shows its check
     * for people raises [BrowserNeeded] with its page, which then opens in the store's browser.
     */
    suspend fun resolve(a: AppItem): String = withContext(Dispatchers.IO) {
        val ref = a.extra["ref"] ?: error(t("Kaynak bilgisi eksik", "The source details are missing"))
        val ver = a.extra["ver"].orEmpty()
        val pageUrl = a.web.ifBlank { site(a.source)?.search?.invoke(a.name).orEmpty() }
        try {
            when (a.source) {
                // Uptodown puts a browser check in front of every download: its page for that version opens in the store's browser
                // APKPure's download host turns a package name into the signed file URL with one redirect (APK, else the XAPK bundle)
                "APKPURE" -> listOf("APK", "XAPK").firstNotNullOfOrNull { kind ->
                    val u = "https://d.apkpure.com/b/$kind/$ref?version=" + (ver.ifBlank { "latest" })
                    runCatching {
                        noRedirect.newCall(req(u).build()).execute().use { r ->
                            if (r.code == 403 || r.code == 503 || r.code == 429) throw Blocked(u)
                            r.header("Location")?.takeIf { it.startsWith("https://") && !it.contains("apkpure.com/search") && !it.trimEnd('/').endsWith("apkpure.com") }
                        }
                    }.getOrElse { if (it is Blocked) throw it else null }
                } ?: throw BrowserNeeded("https://apkpure.com/search?q=$ref", t("APKPure dosyayı vermedi; sayfası açılıyor", "APKPure gave no file; opening its page"))
                "UPTODOWN" -> throw BrowserNeeded("https://${ref.substringBefore('|')}.en.uptodown.com/android/download" + (if (ver.isNotBlank()) "/$ver" else ""),
                    t("Uptodown doğrulama istiyor; sayfası açılıyor", "Uptodown asks for a check; opening its page"))
                "APKCOMBO" -> {
                    val u = "https://apkcombo.com/$ref/" + (if (ver.startsWith("old-versions/")) "$ver/" else "download/apk")
                    val d = page(u)
                    val token = d.selectFirst("form#nu-download-request input[name=soqplay_download_file]")?.attr("value") ?: throw BrowserNeeded(u, t("APKCombo dosyayı vermedi; sayfası açılıyor", "APKCombo gave no file; opening its page"))
                    noRedirect.newCall(req(u, u).post(FormBody.Builder().add("soqplay_download_file", token).build()).build()).execute().use { r ->
                        r.header("Location")?.takeIf { it.startsWith("https://") } ?: throw BrowserNeeded(u, t("APKCombo dosyayı vermedi; sayfası açılıyor", "APKCombo gave no file; opening its page"))
                    }
                }
                "AN1" -> {
                    val id = ref.substringBefore('-')
                    page("https://an1.com/file_$id-dw.html", "https://an1.com/$ref.html").selectFirst("a#pre_download[href]")?.absUrl("href")?.takeIf { it.startsWith("https://") }
                        ?: throw BrowserNeeded("https://an1.com/$ref.html", t("AN1 dosyayı vermedi; sayfası açılıyor", "AN1 gave no file; opening its page"))
                }
                "MODYOLO" -> {
                    val v = ver.toIntOrNull() ?: 1
                    val referer = "https://modyolo.com/download/$ref/$v"
                    runCatching { text(referer) }   // the page first: the site hands the file to the visitor of that page
                    val html = client.newCall(req("https://modyolo.com/wp-admin/admin-ajax.php", referer).header("X-Requested-With", "XMLHttpRequest")
                        .post(FormBody.Builder().add("action", "k_get_download").build()).build()).execute().use { it.body?.string().orEmpty() }
                    Jsoup.parse(html, referer).selectFirst("a.download[href]")?.absUrl("href")?.replace(" ", "%20")?.takeIf { it.startsWith("https://") }
                        ?: throw BrowserNeeded(referer, t("MODYOLO dosyayı vermedi; sayfası açılıyor", "MODYOLO gave no file; opening its page"))
                }
                "APKMODY" -> {
                    val u = if (ver.startsWith("https://")) ver else "https://apkmody.mobi/$ref/download"
                    val d = page(u)
                    (d.select("a#download-button[href]") + d.select(".download-list a[href]")).map { it.absUrl("href") }
                        .firstOrNull { it.startsWith("https://") && it.contains("topmongo.com") && !it.contains("/apkfile/apkmody") }
                        ?: throw BrowserNeeded(u, t("APKMODY dosyayı vermedi; sayfası açılıyor", "APKMODY gave no file; opening its page"))
                }
                "LITEAPKS" -> {
                    val slot = if (ver.startsWith("https://")) ver else {
                        val det = page("https://liteapks.com/$ref.html")
                        val dl = det.selectFirst(".app-cta a[href]")?.absUrl("href") ?: throw BrowserNeeded(det.location(), t("LiteAPKs dosyayı vermedi; sayfası açılıyor", "LiteAPKs gave no file; opening its page"))
                        page(dl, det.location()).selectFirst("a.dl-item[href]")?.absUrl("href") ?: throw BrowserNeeded(dl, t("LiteAPKs dosyayı vermedi; sayfası açılıyor", "LiteAPKs gave no file; opening its page"))
                    }
                    if (!slot.contains("liteapks.com/download/")) slot
                    else {
                        val enc = page(slot).selectFirst("div#download[data-link]")?.attr("data-link") ?: throw BrowserNeeded(slot, t("LiteAPKs dosyayı vermedi; sayfası açılıyor", "LiteAPKs gave no file; opening its page"))
                        String(java.util.Base64.getMimeDecoder().decode(enc)).trim().replace(" ", "%20").takeIf { it.startsWith("https://") }
                            ?: throw BrowserNeeded(slot, t("LiteAPKs dosyayı vermedi; sayfası açılıyor", "LiteAPKs gave no file; opening its page"))
                    }
                }
                "APKMIRROR" -> {
                    // release -> the variant for this phone -> its download page -> the file
                    val rel = page("https://www.apkmirror.com/$ref/")
                    val abis = android.os.Build.SUPPORTED_ABIS.map { it.lowercase() }
                    val rows = rel.select(".variants-table .table-row").filter { it.selectFirst("a.accent_color[href]") != null }
                    val row = rows.firstOrNull { r -> val c = r.text().lowercase(); abis.any { c.contains(it) } && !c.contains("bundle") }
                        ?: rows.firstOrNull { r -> val c = r.text().lowercase(); (c.contains("universal") || c.contains("noarch")) && !c.contains("bundle") }
                        ?: rows.firstOrNull { r -> abis.any { r.text().lowercase().contains(it) } } ?: rows.firstOrNull()
                    val variant = row?.selectFirst("a.accent_color[href]")?.absUrl("href") ?: throw BrowserNeeded(rel.location(), t("APKMirror: sayfası açılıyor", "APKMirror: opening its page"))
                    val inter = page(variant).selectFirst("a.downloadButton[href]")?.absUrl("href") ?: throw BrowserNeeded(variant, t("APKMirror: sayfası açılıyor", "APKMirror: opening its page"))
                    page(inter, variant).selectFirst("a#download-link[href]")?.absUrl("href") ?: throw BrowserNeeded(inter, t("APKMirror: sayfası açılıyor", "APKMirror: opening its page"))
                }
                else -> throw BrowserNeeded(pageUrl, t("${sourceName(a.source)} sayfası açılıyor", "Opening ${sourceName(a.source)}"))
            }
        } catch (e: Blocked) {
            throw BrowserNeeded(pageUrl.ifBlank { e.url }, t("${sourceName(a.source)} bir doğrulama istiyor; sayfası tarayıcıda açılıyor, indirme oradan kuyruğa gelir", "${sourceName(a.source)} asks for a check; its page opens in the browser and the download comes back to the queue"))
        }
    }
}
