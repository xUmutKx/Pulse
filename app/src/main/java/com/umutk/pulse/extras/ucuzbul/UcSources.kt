package com.umutk.pulse.extras.ucuzbul

import android.content.Context
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder
import java.util.Locale

/* The shops, and the matching that finds the same product in each of them. */

private const val AKAKCE = "https://www.akakce.com"
private const val AKAKCE_API = "https://api6.akakce.com"
private const val AKAKCE_OLD = "https://api.akakce.com"
private val HTML = mapOf("Accept" to "text/html,application/xhtml+xml", "Accept-Language" to "tr-TR,tr")

/** One shop: [web] is its search page. Migros answers with JSON, the others are read from the page in the hidden browser. */
internal class Shop(val name: String, val host: String, val web: (String) -> String)

internal val SHOPS = listOf(
    Shop("Cimri", "cimri.com") { "https://www.cimri.com/arama?q=$it" },
    Shop("Migros", "migros.com.tr") { "https://www.migros.com.tr/arama?q=$it" },
    Shop("A101", "a101.com.tr") { "https://www.a101.com.tr/arama?k=$it" },
    Shop("Şok", "sokmarket.com.tr") { "https://www.sokmarket.com.tr/arama?q=$it" },
    Shop("Hepsiburada", "hepsiburada.com") { "https://www.hepsiburada.com/ara?q=$it" },
    Shop("n11", "n11.com") { "https://www.n11.com/arama?q=$it" },
    Shop("PTT AVM", "pttavm.com") { "https://www.pttavm.com/arama?q=$it" },
    Shop("Çiçeksepeti", "ciceksepeti.com") { "https://www.ciceksepeti.com/arama?query=$it" },
    Shop("Teknosa", "teknosa.com") { "https://www.teknosa.com/arama/?s=$it" },
    Shop("MediaMarkt", "mediamarkt.com.tr") { "https://www.mediamarkt.com.tr/tr/search.html?query=$it" },
    Shop("Vatan", "vatanbilgisayar.com") { "https://www.vatanbilgisayar.com/arama/$it/" },
    Shop("Trendyol", "trendyol.com") { "https://www.trendyol.com/sr?q=$it" },
)

private fun favicon(host: String) = "https://www.google.com/s2/favicons?domain=$host&sz=64"
private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
internal fun akakceSearch(title: String) = "$AKAKCE/arama/?q=" + enc(title)

// ---------------------------------------------------------------- Akakçe

private fun absImg(u: String?): String? = when {
    u.isNullOrBlank() -> null
    u.startsWith("http") -> u
    u.startsWith("//") -> "https:$u"
    u.startsWith("/") -> "https://cdn.akakce.com$u"
    else -> "https://cdn.akakce.com/$u"
}

private fun products(n: Any?, out: MutableList<JSONObject>) {
    if (n is JSONObject) {
        if (n.has("name") && n.opt("price") is Number) out.add(n)
        else { val k = n.keys(); while (k.hasNext()) products(n.opt(k.next()), out) }
    } else if (n is JSONArray) for (i in 0 until n.length()) products(n.opt(i), out)
}

private fun akakce(q: String): List<UcItem> {
    val txt = String(http("$AKAKCE_API/search/query?phrase=" + enc(q)), Charsets.UTF_8).trim()
    if (!txt.startsWith("{") && !txt.startsWith("[")) throw Exception(tr("Unexpected answer: ", "Beklenmeyen yanıt: ") + txt.take(60))
    val found = ArrayList<JSONObject>()
    products(JSONTokener(txt).nextValue(), found)
    val seen = HashSet<String>()
    val out = ArrayList<UcItem>()
    for (o in found) {
        val code = o.optInt("code", 0)
        var u = o.optString("url").ifBlank { if (code > 0) "$AKAKCE_OLD/p/?$code" else "" }
        if (u.startsWith("/")) u = AKAKCE + u
        val t = o.optString("name").trim()
        if (u.isBlank() || t.isBlank() || !seen.add(u)) continue
        val p = o.optDouble("price", Double.NaN)
        out.add(UcItem(t, u, if (p.isNaN() || p <= 0) null else p, absImg(o.optString("imageUrl")), o.optString("vdName").ifBlank { "Akakçe" }, absImg(o.optString("sellerLogoUrl"))))
    }
    return out // Akakçe's own order: what was meant comes first
}

/** What an Akakçe product page gives: the sellers, its price graph picture, the page itself (to save it when it could not be read) and the error. */
internal class AkakcePage(val offers: List<Offer> = emptyList(), val graph: String? = null, val html: String? = null, val error: String? = null)

/** ul#PL > li; price .pt_v8, shop .v_v8 img[alt], delivery .n_uk_v8 / .uk_v8, campaign .vdcam_v8. */
private fun akakcePage(url: String): AkakcePage {
    if (!url.contains("akakce")) return AkakcePage()
    val html = try { String(http(url, HTML), Charsets.UTF_8) } catch (e: Exception) {
        UcStatus.put("Akakçe+", tr("error: ", "hata: ") + (e.message ?: "").take(110))
        return AkakcePage(error = e.message ?: e.toString())
    }
    val out = ArrayList<Offer>()
    for (li in Jsoup.parse(html, "$AKAKCE/").select("ul#PL > li")) {
        val shop = li.selectFirst(".v_v8 img[alt]")?.attr("alt")?.trim().orEmpty()
        val price = prices(li.selectFirst(".pt_v8")?.text().orEmpty()).firstOrNull() ?: continue
        if (shop.isBlank()) continue
        fun part(css: String) = li.selectFirst(css)?.text()?.trim().orEmpty()
        out.add(Offer(shop, price, url, li.selectFirst(".v_v8 img")?.absUrl("src")?.ifBlank { null },
            listOf(part(".n_uk_v8, .uk_v8"), part(".vdcam_v8"), part(".pn_v8")).filter { it.isNotBlank() }.joinToString(" • ")))
    }
    UcStatus.put("Akakçe+", tr("${out.size} results", "${out.size} sonuç"))
    return AkakcePage(out, Regex("https://akakce-g\\.akamaized\\.net/[^\"&)\\s]+").find(html)?.value, html)
}

/** The chains whose leaflets Akakçe shows: name to the page's address. */
internal val LEAFLETS = listOf("BİM" to "bim", "A101" to "a101", "Şok" to "sok", "Migros" to "migros", "CarrefourSA" to "carrefoursa", "Metro" to "metro-tr", "Hakmar" to "hakmarexpress")

internal class Leaflet(val items: List<UcItem>, val html: String)

/** The products of a chain's leaflet page: every small box with a picture and a price. */
internal fun leaflet(slug: String, shop: String): Leaflet {
    var doc: Document? = null
    var err = ""
    for (h in listOf(AKAKCE, AKAKCE_OLD)) {
        try { doc = Jsoup.parse(String(http("$h/brosurler/$slug", HTML), Charsets.UTF_8), "$h/"); break } catch (e: Exception) { err = e.message ?: "" }
    }
    val dd = doc ?: throw Exception(tr("The leaflet page did not open: ", "Broşür sayfası açılmadı: ") + err)
    val out = LinkedHashMap<String, UcItem>()
    for (el in dd.select("li, article, a, div")) {
        if (el.select("li, article, div").size > 8) continue
        val img = el.selectFirst("img") ?: continue
        val p = prices(el.text()).firstOrNull() ?: continue
        val name = img.attr("alt").ifBlank { el.text().replace(Regex("[0-9.,]+\\s*(TL|₺).*"), "") }.trim()
        if (name.length < 3 || name in out) continue
        val a = if (el.tagName() == "a") el else el.selectFirst("a[href]")
        out[name] = UcItem(name, a?.absUrl("href")?.takeIf { it.startsWith("http") } ?: "$AKAKCE/brosurler/$slug", p,
            img.absUrl("src").ifBlank { img.absUrl("data-src") }.ifBlank { null }, shop)
    }
    return Leaflet(out.values.toList(), dd.outerHtml())
}

// ---------------------------------------------------------------- reading prices out of unknown JSON

private val NAMES = listOf("name", "title", "displayName", "productName")
private val PRICES = listOf("salePrice", "discountedPrice", "sellingPrice", "shownPrice", "currentPrice", "price", "regularPrice", "amount", "value", "prices")
private val PICTURE = Regex("""^((https?:)?//|/)\S+\.(jpg|jpeg|png|webp)(\?\S*)?$""", RegexOption.IGNORE_CASE)

private fun num(v: Any?): Double? = when (v) {
    is Number -> v.toDouble().takeIf { it > 0 }
    is String -> {
        val s = v.replace("TL", "").replace("₺", "").trim()
        (if (s.contains(',')) s.replace(".", "").replace(',', '.') else s).toDoubleOrNull()?.takeIf { it > 0 }
    }
    is JSONObject -> priceOf(v)
    else -> null
}

private fun priceOf(o: JSONObject): Double? = PRICES.firstNotNullOfOrNull { num(o.opt(it)) }
private fun nameOf(o: JSONObject): String? = NAMES.firstNotNullOfOrNull { k -> (o.opt(k) as? String)?.trim()?.takeIf { it.length >= 3 } }

private fun priced(n: Any?, out: MutableList<JSONObject>, depth: Int = 0) {
    if (depth > 14) return
    if (n is JSONObject) {
        if (nameOf(n) != null && priceOf(n) != null) out.add(n)
        else { val k = n.keys(); while (k.hasNext()) priced(n.opt(k.next()), out, depth + 1) }
    } else if (n is JSONArray) for (i in 0 until n.length()) priced(n.opt(i), out, depth + 1)
}

private fun imgIn(n: Any?, base: String, depth: Int = 0): String? {
    if (depth > 4) return null
    when (n) {
        is String -> if (PICTURE.matches(n)) return if (n.startsWith("//")) "https:$n" else if (n.startsWith("/")) base + n else n
        is JSONObject -> { val k = n.keys(); while (k.hasNext()) imgIn(n.opt(k.next()), base, depth + 1)?.let { return it } }
        is JSONArray -> for (i in 0 until minOf(n.length(), 3)) imgIn(n.opt(i), base, depth + 1)?.let { return it }
    }
    return null
}

private fun linkOf(s: Shop, o: JSONObject, q: String): String {
    for (k in listOf("url", "link", "slug", "seoUrl", "path", "productUrl", "pdpUrl")) {
        val v = o.optString(k)
        if (v.isNotBlank()) return if (v.startsWith("http")) v else "https://www." + s.host + (if (v.startsWith("/")) v else "/$v")
    }
    return s.web(q)
}

/** Migros answers its search as JSON, with prices in kuruş. */
private fun migros(s: Shop, q: String): List<UcItem> {
    val txt = String(http("https://rest.migros.com.tr/product-bff/products/search?query=$q&page=1", mapOf("Referer" to "https://www.${s.host}/")), Charsets.UTF_8).trim()
    val c = ArrayList<JSONObject>()
    priced(JSONTokener(txt).nextValue(), c)
    val seen = HashSet<String>()
    val out = ArrayList<UcItem>()
    for (o in c) {
        val t = nameOf(o) ?: continue
        val p = (priceOf(o) ?: continue) / 100.0
        if (!seen.add(t + p)) continue
        out.add(UcItem(t, linkOf(s, o, q), p, imgIn(o, "https://images.migrosone.com"), s.name, favicon(s.host)))
        if (out.size >= 30) break
    }
    return out
}

/** The shops whose search page comes with its products in it. */
private val PLAIN = setOf("Şok", "Hepsiburada", "n11", "Trendyol", "Vatan", "PTT AVM", "Çiçeksepeti")
/** The markets' price list already holds these two: their slow pages are not opened for a search it answered. */
private val IN_LIST = setOf("A101", "Şok")

/** What has not answered by then does not hold the others up. */
private const val PATIENCE = 18_000L

private fun searchShop(s: Shop, q: String): List<UcItem> {
    val e = enc(q)
    if (s.name == "Migros") return migros(s, e)
    // the page itself first: it often holds the products already, and is there in a second
    if (s.name in PLAIN) {
        val l = runCatching { cards(Jsoup.parse(String(http(s.web(e), HTML), Charsets.UTF_8), s.web(e))) }.getOrDefault(emptyList())
        if (l.size >= 3) return l.map { it.copy(shop = s.name, logo = favicon(s.host)) }
    }
    val raw = render(s.web(e), CARDS_JS, 11_000)
    if (raw.isBlank()) return emptyList()
    val a = JSONArray(raw)
    return (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        UcItem(o.getString("n"), o.getString("u"), o.getDouble("p"), o.optString("i").ifBlank { null }, s.name, favicon(s.host))
    }
}

/** One quick look: the price list, then the shops that answer without a browser, until there is enough. */
internal fun quickSearch(q: String): List<UcItem> { val o = ArrayList<UcItem>(); fun some() = o.count { it.price != null && it.img != null } >= 12
    runCatching { o += akakce(q) }; for (n in listOf("Trendyol", "n11", "Hepsiburada")) { if (some()) break; val s = SHOPS.first { it.name == n }; val e = enc(q); runCatching { o += cards(Jsoup.parse(String(http(s.web(e), HTML), Charsets.UTF_8), s.web(e))).map { it.copy(shop = n) } } }
    return o }

internal fun migrosDeals(): List<UcItem> = runCatching { searchShop(SHOPS.first { it.name == "Migros" }, "indirim") }.getOrDefault(emptyList())

/** Searches every shop at once; [onPart] gets the list so far each time one answers. */
internal suspend fun searchAll(q: String, onPart: (List<UcItem>) -> Unit = {}): List<UcItem> {
    val so = ArrayList<Pair<Int, UcItem>>()
    fun emit(l: List<UcItem>) { if (l.isNotEmpty()) { val r = synchronized(so) { l.forEachIndexed { i, x -> so.add(i to x) }; ranked(q, so.toList()) }; if (r.isNotEmpty()) onPart(r) } }
    var err: Exception? = null
    withTimeoutOrNull(PATIENCE) {
        coroutineScope {
            val market = async(Dispatchers.IO) { runInterruptible { tracked(MARKET) { markets(q).map { it.item } } }.also { emit(it) }.size }
            launch(Dispatchers.IO) { emit(runInterruptible { tracked("Akakçe") { try { akakce(q) } catch (e: Exception) { err = e; throw e } } }) }
            for (s in SHOPS) launch(Dispatchers.IO) {
                if (s.name in IN_LIST && market.await() >= 5) return@launch
                emit(runInterruptible { tracked(s.name) { searchShop(s, q) } })
            }
        }
    }
    val e = err
    val r = synchronized(so) { ranked(q, so.toList()) }
    if (r.isEmpty() && e != null) throw e
    return r
}

// ---------------------------------------------------------------- the same product in another shop

internal fun fold(s: String): String = s.lowercase(Locale.forLanguageTag("tr-TR"))
    .replace('ç', 'c').replace('ş', 's').replace('ğ', 'g').replace('ı', 'i')
    .replace('ö', 'o').replace('ü', 'u').replace('â', 'a').replace('î', 'i').replace('û', 'u')

internal fun toks(s: String): List<String> = fold(s).replace(Regex("[^a-z0-9]+"), " ").split(" ").filter { it.isNotEmpty() }

/** How much of [a] is in [b], 0..1; 0 when a word with a digit (a model, a size) is missing. */
private fun score(a: List<String>, b: List<String>): Double {
    val sa = a.toSet()
    val sb = b.toSet()
    if (sa.isEmpty()) return 0.0
    if (!sa.filter { t -> t.any { it.isDigit() } }.all { it in sb }) return 0.0
    return sa.count { it in sb }.toDouble() / sa.size
}

private fun shortQ(t: String) = t.split(" ").filter { it.isNotBlank() }.take(6).joinToString(" ")

private fun bestOf(items: List<UcItem>, title: String): UcItem? {
    val tt = toks(title)
    val sc = items.filter { it.price != null }.map { it to score(tt, toks(it.title)) }.filter { it.second >= 0.6 }
    if (sc.isEmpty()) return null
    val top = sc.maxOf { it.second }
    return sc.filter { it.second >= top - 0.15 }.minByOrNull { it.first.price ?: Double.MAX_VALUE }?.first
}

private fun cimriOffers(url: String): List<Offer> {
    val raw = render(url, CIMRI_JS)
    if (raw.isBlank()) return emptyList()
    val a = JSONArray(raw)
    return (0 until a.length()).map { a.getJSONObject(it) }.sortedBy { it.getDouble("p") }.distinctBy { it.getString("n").lowercase() }
        .map { Offer(it.getString("n"), it.getDouble("p"), url, null, it.optString("s")) }
}

internal class Compared(val offers: List<Offer>, val akakce: AkakcePage)

/** The product's price at the markets, Akakçe's sellers and every shop, cheapest first; [onPart] gets what is known so far. [base] is the search result it was opened from (null for a followed product). */
internal suspend fun compare(title: String, base: UcItem?, onPart: (Compared) -> Unit = {}): Compared {
    val other = tr("Other seller", "Diğer satıcı")
    val basePrice = base?.price
    val baseShop = base?.shop
    val grocery = base?.url?.startsWith("https://marketfiyati.org.tr") == true
    val fromAkakce = base != null && "akakce.com" in base.url && basePrice != null
    val lock = Any()
    val list = ArrayList<Offer>()
    var page = AkakcePage()
    // Akakçe is a source of its own: its cheapest price gets its own row
    if (base != null && basePrice != null && !grocery) list.add(if (fromAkakce) Offer("Akakçe", basePrice, base.url, null) else Offer(baseShop ?: tr("Shop", "Mağaza"), basePrice, base.url, base.logo))
    fun now() = synchronized(lock) {
        val real = if (page.offers.isNotEmpty()) list.filter { it.shop != other } else list.toList()
        Compared(real.sortedBy { it.price }.distinctBy { fold(it.shop) }, page)
    }
    fun add(l: List<Offer>) { if (l.isNotEmpty()) { synchronized(lock) { list.addAll(l) }; onPart(now()) } }
    onPart(now())
    withTimeoutOrNull(PATIENCE) {
        coroutineScope {
            launch(Dispatchers.IO) {
                add(runInterruptible {
                    var l: List<MarketItem> = emptyList()
                    tracked(MARKET) { l = markets(shortQ(title)); l.map { it.item } }
                    val m = bestOf(l.map { it.item }, title)
                    l.firstOrNull { it.item === m }?.offers.orEmpty()
                })
            }
            if (fromAkakce) launch(Dispatchers.IO) { val p = runInterruptible { akakcePage(base!!.url) }; synchronized(lock) { page = p }; add(p.offers); onPart(now()) }
            else launch(Dispatchers.IO) { add(runInterruptible { runCatching { bestOf(akakce(shortQ(title)), title)?.let { listOf(Offer("Akakçe", it.price!!, it.url, null)) } }.getOrNull().orEmpty() }) }
            // what a market's shelf holds is not looked for in the electronics shops
            for (s in SHOPS) if (s.name != baseShop && !(grocery && s.name in listOf("Teknosa", "MediaMarkt", "Vatan"))) launch(Dispatchers.IO) {
                val best = runInterruptible { bestOf(tracked(s.name) { searchShop(s, shortQ(title)) }, title) } ?: return@launch
                add(listOf(Offer(s.name, best.price!!, best.url, favicon(s.host))))
                // Cimri's own page lists more sellers
                if (s.name == "Cimri") add(runInterruptible { tracked("Cimri+") { cimriOffers(best.url) } })
            }
        }
    }
    return now()
}

// ---------------------------------------------------------------- food: restaurants and menus of Trendyol Go and Yemeksepeti

internal data class Rest(val name: String, val img: String?, val sub: String, val src: String, val id: String, val link: String, val dish: String? = null, val dishPrice: Double? = null)
internal data class Dish(val item: UcItem, val other: Double?, val otherSrc: String?)

private const val TGO = "Trendyol Go"
private const val YS = "Yemeksepeti"

/** "exact words" and -without: döner -tavuk "iskender" gives the plain query, the words that must be there and the ones that must not. */
internal fun parseQ(q: String): Triple<String, List<String>, List<String>> {
    val must = Regex("\"([^\"]+)\"").findAll(q).map { toks(it.groupValues[1]).joinToString(" ") }.toList()
    val rest = q.replace(Regex("\"[^\"]*\""), " ")
    val not = Regex("(?:^|\\s)-(\\S+)").findAll(rest).map { fold(it.groupValues[1]) }.toList()
    val clean = (rest.replace(Regex("(?:^|\\s)-\\S+"), " ") + " " + must.joinToString(" ")).trim().replace(Regex("\\s+"), " ")
    return Triple(clean, must, not)
}

private fun okQ(text: String, must: List<String>, not: List<String>): Boolean {
    val t = toks(text).joinToString(" ")
    return must.all { t.contains(it) } && not.none { t.contains(it) }
}

private fun pageDoc(u: String): Document {
    val sel = when {
        u.contains("tgoyemek.com/restoranlar/") -> "h6"
        u.contains("tgoyemek.com") -> "a[href*=\"restoranlar/\"]"
        u.contains("/restaurant/") -> "[data-testid*=product],[class*=product]"
        else -> "a[data-testid^=bds-c-vendor-tile__link]"
    }
    return Jsoup.parse(render(u, "var n=document.querySelectorAll('$sel').length;return n+'\\u0001'+document.documentElement.outerHTML"), u)
}

/** The texts of the innermost elements, in order. */
private fun leaves(e: Element): List<String> = e.select("*").filter { it.children().isEmpty() }.map { it.text().trim() }.filter { it.isNotEmpty() }

private fun tgoRestaurants(q: String): List<Rest> {
    val doc = pageDoc(if (q.isBlank()) "https://tgoyemek.com/restoranlar" else "https://tgoyemek.com/arama?searchQuery=" + enc(q))
    return doc.select("a[href*=/restoranlar/]").mapNotNull { a ->
        val href = a.absUrl("href")
        val id = Regex("/restoranlar/(\\d+)").find(href)?.groupValues?.get(1) ?: return@mapNotNull null
        val name = a.attr("title").ifBlank { a.selectFirst("img[alt]")?.attr("alt").orEmpty() }.trim()
        if (name.isBlank()) return@mapNotNull null
        val t = leaves(a)
        val rate = t.firstOrNull { Regex("^\\d(\\.\\d)?$").matches(it) }
        val time = t.firstOrNull { Regex("\\d+-\\d+\\s?dk").containsMatchIn(it) }
        val min = t.firstOrNull { it.startsWith("Min.") }
        val cuisine = t.lastOrNull { it.contains(",") || it.contains("&") }
        Rest(name, a.selectFirst("img")?.absUrl("src")?.ifBlank { null }, listOfNotNull(rate?.let { "★ $it" }, time, min, cuisine).joinToString(" • "), TGO, id, href)
    }.distinctBy { it.id }
}

/** Yemeksepeti's restaurant cards; when the search page gives none, the list of the address is used and filtered by name and cuisine. */
private fun ysRestaurants(q: String, lat: Double, lon: Double): List<Rest> {
    val at = "lat=$lat&lng=$lon"
    val base = "https://www.yemeksepeti.com"
    val urls = (if (q.isBlank()) emptyList() else listOf("$base/restaurants?$at&query=" + enc(q), "$base/restaurants/new?$at&query=" + enc(q))) + listOf("$base/?$at", "$base/restaurants?$at")
    var last: Exception? = null
    for (u in urls) try {
        val l = pageDoc(u).select("a[data-testid^=bds-c-vendor-tile__link]").mapNotNull { a ->
            val href = a.absUrl("href")
            val code = Regex("/restaurant/([a-z0-9]+)/").find(href)?.groupValues?.get(1) ?: return@mapNotNull null
            val name = a.selectFirst(".bds-c-vendor-tile__name")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val t = leaves(a).filter { it != "•" && !it.startsWith("A11Y") }
            val rate = t.firstOrNull { Regex("^\\d\\.\\d$").matches(it) }
            val time = t.firstOrNull { Regex("^\\d+-\\d+ min$").matches(it) }
            val min = t.firstOrNull { it.startsWith("Min.") }?.removePrefix("Min. sepet tutarı ")
            val cuisine = t.firstOrNull { it.startsWith("Mutfak") }?.removePrefix("Mutfak ")
            val promo = t.firstOrNull { it.contains("indirim", true) }
            Rest(name, a.selectFirst("img.bds-c-vendor-tile__vendor-image")?.absUrl("src")?.ifBlank { null } ?: a.selectFirst("img")?.absUrl("src")?.ifBlank { null },
                listOfNotNull(rate?.let { "★ $it" }, time, min?.let { "Min. $it" }, cuisine, promo).joinToString(" • "), YS, code, href)
        }.distinctBy { it.id }
        if (l.isNotEmpty()) return l
    } catch (e: Exception) { last = e }
    throw last ?: Exception(tr("no restaurant card found", "restoran kartı bulunamadı"))
}

/** The restaurants of the place from both services at once; [onPart] gets each answer as it comes. */
internal suspend fun restaurants(q: String, lat: Double, lon: Double, onPart: (List<Rest>) -> Unit = {}): List<Rest> {
    UcStatus.clearFood()
    val (clean, must, not) = parseQ(q)
    val words = toks(clean)
    val so = ArrayList<Rest>()
    fun now() = synchronized(so) { so.distinctBy { it.src + it.id }.sortedWith(compareBy({ words.isNotEmpty() && it.dishPrice == null }, { it.dishPrice ?: 0.0 })) }
    fun add(l: List<Rest>) {
        val ok = l.filter { r -> okQ(r.name + " " + r.sub + " " + r.dish.orEmpty(), must, not) }
        if (ok.isNotEmpty()) { synchronized(so) { so.addAll(ok) }; onPart(now()) }
    }
    withTimeoutOrNull(PATIENCE) {
        coroutineScope {
            // the services' own lists answer in a second; their pages are opened only when that fails
            launch(Dispatchers.IO) { add(runInterruptible { tracked(UcStatus.FOOD + TGO) { runCatching { tgoFast(clean, lat, lon, TGO) }.getOrDefault(emptyList()).ifEmpty { tgoRestaurants(clean) } } }) }
            launch(Dispatchers.IO) { add(runInterruptible { tracked(UcStatus.FOOD + YS) { runCatching { ysFast(clean, lat, lon, YS) }.getOrElse { ysRestaurants(clean, lat, lon) } } }) }
        }
    }
    return now()
}

private val TL_PRICE = Regex("""(\d[\d.]*(?:,\d{1,2})?)\s*TL""")

private fun menuOf(r: Rest): List<UcItem> {
    if (r.src == TGO) Uc.app?.let { c -> runCatching { tgoMenu(r, Uc.lat(c), Uc.lon(c)) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it } }
    val doc = pageDoc(r.link)
    val out = ArrayList<UcItem>()
    if (r.src == TGO) {
        for (h in doc.select("h6")) {
            var box: Element? = h.parent()
            var k = 0
            while (box != null && k < 3 && !TL_PRICE.containsMatchIn(box.text())) { box = box.parent(); k++ }
            val b = box ?: continue
            val p = TL_PRICE.findAll(b.text()).lastOrNull()?.let { num(it.groupValues[1].replace(".", "").replace(',', '.')) } ?: continue
            var card: Element = b
            var up = 0
            while (card.selectFirst("img") == null && up < 2) { card = card.parent() ?: break; up++ }
            out.add(UcItem(h.text(), r.link, p, card.selectFirst("img")?.absUrl("src")?.ifBlank { null }, r.src))
        }
        if (out.isNotEmpty()) return out.distinctBy { it.title }
    }
    // the JSON inside the page, when there is one
    for (sc in doc.select("script")) {
        val t = sc.data()
        if (t.length < 200 || !(t.startsWith("{") || t.startsWith("["))) continue
        runCatching {
            val c = ArrayList<JSONObject>()
            priced(JSONTokener(t).nextValue(), c)
            for (o in c) {
                val n = nameOf(o) ?: continue
                val p = priceOf(o) ?: continue
                if (p in 1.0..5000.0) out.add(UcItem(n, r.link, p, null, r.src))
            }
        }
    }
    // else the small boxes that hold a price
    fun hasPrice(s: String) = prices(s.replace("₺", " TL")).isNotEmpty()
    if (out.isEmpty()) for (el in doc.select("li, article, div")) {
        if (el.select("li, article, div").size > 6) continue
        val p = prices(el.text().replace("₺", " TL").replace(Regex("(\\d)TL"), "$1 TL")).firstOrNull() ?: continue
        if (p > 5000) continue
        val name = el.select("h3, h4, h5, [class*=name], [class*=title], b, strong").map { it.text().trim() }.firstOrNull { it.length in 3..80 && !hasPrice(it) }
            ?: leaves(el).firstOrNull { it.length in 3..80 && !hasPrice(it) } ?: continue
        out.add(UcItem(name, r.link, p, el.selectFirst("img")?.absUrl("src")?.ifBlank { null }, r.src))
    }
    return out.distinctBy { it.title + it.price }.sortedBy { it.price }
}

/** The menu of [r], with the price of the same dish at the same restaurant on the other service when it is there too. */
internal fun menuCompared(r: Rest, all: List<Rest>, q: String): List<Dish> {
    val (_, must, not) = parseQ(q)
    val base = menuOf(r).filter { okQ(it.title, must, not) }
    val twin = all.firstOrNull { it.src != r.src && fold(it.name) == fold(r.name) }
    val other = if (twin != null) runCatching { menuOf(twin) }.getOrDefault(emptyList()) else emptyList()
    return base.map { d -> bestOf(other, d.title).let { m -> Dish(d, m?.price, if (m != null) twin?.src else null) } }
        .sortedBy { minOf(it.item.price ?: 1e9, it.other ?: 1e9) }
}

/** The dishes in reading order: those with the searched words first, sauces and drinks last, then by price. */
internal fun List<Dish>.ordered(q: String): List<Dish> {
    val words = toks(q.replace(Regex("-\\S+"), ""))
    val side = Regex("sos|ketcap|mayonez|hardal|jalapeno|^su$|ayran|kola")
    return sortedWith(compareBy<Dish>({ d -> val t = fold(d.item.title); !words.all { it in t } }, { d -> side.containsMatchIn(fold(d.item.title)) }, { d -> d.item.price ?: Double.MAX_VALUE }))
}

/** An address to its place: OpenStreetMap first, then the phone's own geocoder. */
internal fun geocode(c: Context, addr: String): Pair<Double, Double>? {
    runCatching {
        val j = JSONArray(String(httpRaw("https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=tr&q=" + enc(addr), mapOf("User-Agent" to "UcuzBul/1.0", "Accept" to "application/json")), Charsets.UTF_8))
        if (j.length() > 0) return j.getJSONObject(0).let { it.getString("lat").toDouble() to it.getString("lon").toDouble() }
    }
    return runCatching {
        @Suppress("DEPRECATION")
        android.location.Geocoder(c, Locale.forLanguageTag("tr-TR")).getFromLocationName(addr, 1)?.firstOrNull()?.let { it.latitude to it.longitude }
    }.getOrNull()
}

/** What one market has for [q] today, with pictures and prices (the shelves of the street game). */
internal fun migrosSearch(q: String): List<UcItem> = runCatching { migros(SHOPS.first { it.name == "Migros" }, enc(q)) }.getOrDefault(emptyList())

/** Dishes with pictures from the menus of the kitchens near by that cook [what]. */
internal fun dishes(what: String, lat: Double, lon: Double): List<UcItem> {
    val near = kotlinx.coroutines.runBlocking { restaurants(what, lat, lon) }
    var best = emptyList<UcItem>()
    for (r in near.take(4)) {
        val l = runCatching { menuOf(r) }.getOrDefault(emptyList()).filter { it.img != null && it.price != null }.distinctBy { it.title }
        if (l.size > best.size) best = l
        if (best.size >= 9) break
    }
    return best
}
