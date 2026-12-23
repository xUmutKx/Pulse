package com.umutk.pulse.extras.ucuzbul

import com.umutk.pulse.tr
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

/* The sources that answer without a browser, and the order of what was found. */

private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

// ---------------------------------------------------------------- what fits a search

/** One letter wrong, missing or too many. */
private fun near(a: String, b: String): Boolean {
    if (abs(a.length - b.length) > 1) return false
    var i = 0
    while (i < a.length && i < b.length && a[i] == b[i]) i++
    var x = a.length; var y = b.length
    while (x > i && y > i && a[x - 1] == b[y - 1]) { x--; y-- }
    return x - i <= 1 && y - i <= 1
}

/** The word of a search in a title: with an ending ("süt" in "sütü"), written together ("5000 mah", "5000mah") or with one letter wrong. */
internal fun hasWord(w: String, t: List<String>, glued: String): Boolean {
    val digits = w.any { it.isDigit() }
    if (t.any { it == w }) return true
    if (digits) return w.length >= 3 && w.any { it.isLetter() } && glued.contains(w)
    if (w.length <= 3) return t.any { it.startsWith(w) && it.length - w.length <= 2 }
    return t.any { it.startsWith(w) || w.startsWith(it) && it.length >= 4 && w.length - it.length <= 2 } || w.length >= 5 && (glued.contains(w) || t.any { it.length >= 4 && near(w, it) })
}

/** How many of the searched words a title has, 0..1; a number of the search (a model, a size) must be there. */
internal fun fits(words: List<String>, title: String): Double {
    if (words.isEmpty()) return 1.0
    val t = toks(title); val glued = t.joinToString("")
    val hit = words.count { hasWord(it, t, glued) }
    if (words.any { w -> w.any { it.isDigit() } && !hasWord(w, t, glued) }) return 0.0
    return hit.toDouble() / words.size
}

/** What a title says about the product: its words, its numbers and sizes, its model codes and its colours, each written in one way. */
private class Sign(title: String) {
    private val t = toks(title.replace(JOIN, "$1$2").replace(Regex("(\\d),(\\d)"), "$1.$2").replace(Regex("(\\d)\\.(\\d)"), "$1p$2"))
        .map { x -> SIZE.matchEntire(x)?.let { m -> size(m.groupValues[1], m.groupValues[2]) } ?: x }.filter { it.length > 1 || it[0].isDigit() }.filter { it !in FILLER }
    val codes = t.filter { x -> x.length >= 5 && x.any { it.isDigit() } && x.count { it.isLetter() } >= 2 && !SIZED.matches(x) }.toSet()
    val sizes = t.filter { SIZED.matches(it) || it.all { c -> c.isDigit() || c == 'p' } }.toSet()
    val colours = t.filter { it in COLOURS }.toSet()
    val words = t.filter { w -> w.none { it.isDigit() } && w !in COLOURS }.toSet()

    /** The same product, written another way by another shop. */
    fun isSame(o: Sign): Boolean {
        if (colours != o.colours) return false
        if (codes.isNotEmpty() && o.codes.isNotEmpty()) return codes.any { it in o.codes } && (sizes.isEmpty() || o.sizes.isEmpty() || sizes.any { it in o.sizes })
        if (sizes != o.sizes) return false
        val both = words.count { it in o.words }
        return both > 0 && both >= .8 * (words + o.words).size
    }

    private companion object {
        val JOIN = Regex("(\\d)\\s+(gr|g|kg|ml|cl|lt|litre|l|gb|tb|mah|w|watt)\\b", RegexOption.IGNORE_CASE)
        val SIZE = Regex("([\\dp]+)(gr|g|kg|ml|cl|lt|litre|l|gb|tb|mah|w|watt|li|lu|adet)")
        val SIZED = Regex("[\\dp]+(g|ml|gb|tb|mah|w)")
        val FILLER = setOf("adet", "li", "lu", "lik", "luk", "pet", "paket", "ve", "ile", "yeni", "orijinal", "yagsiz", "fritoz", "cep", "telefon", "telefonu", "akilli", "apple", "turkiye", "garantili", "ithalatci", "distributor", "uht", "boy", "serisi", "seri")
        val COLOURS = setOf("siyah", "beyaz", "mavi", "kirmizi", "yesil", "sari", "pembe", "mor", "gri", "gumus", "altin", "turuncu", "lacivert", "krem", "bej", "kahverengi", "titanyum", "naturel", "black", "white", "blue", "pink", "green")
        /** Grams and millilitres, so that "1 kg" and "1000 g" are one size. */
        fun size(n: String, u: String): String {
            val v = n.replace('p', '.').toDoubleOrNull() ?: return n + u
            fun s(x: Double) = if (x == Math.floor(x)) x.toLong().toString() else x.toString().replace('.', 'p')
            return when (u) { "kg" -> s(v * 1000) + "g"; "gr", "g" -> s(v) + "g"; "l", "lt", "litre" -> s(v * 1000) + "ml"; "cl" -> s(v * 10) + "ml"; "watt" -> s(v) + "w"; "li", "lu", "adet" -> s(v); else -> s(v) + u }
        }
    }
}

/** Every product once: the shops' different ways of writing it are put together. */
private fun <X> together(l: List<X>, title: (X) -> String): List<List<X>> {
    val groups = ArrayList<Pair<Sign, ArrayList<X>>>()
    for (x in l) {
        val s = Sign(title(x))
        val g = groups.firstOrNull { it.first.isSame(s) }
        if (g != null) g.second.add(x) else groups.add(s to arrayListOf(x))
    }
    return groups.map { it.second }
}

private val UNIT = Regex("\\d.*|gr?|kg|ml|lt?|adet|li|lu|pet|teneke|paket|cam|poset")
/** The thing itself stands last in Turkish: "yarım yağlı süt" is milk, "domates salçası" is not a tomato. */
private fun isThe(word: String, title: String) = toks(title).lastOrNull { !UNIT.matches(it) }?.let { hasWord(word, listOf(it), "") } == true

private val PART = Regex("\\b(uyumlu|icin|kilif|kilifi|kapak|kablo|kablosu|sarj|aksesuar|yedek|koruyucu|cam|filtre|kagidi|sepet|sepeti|tutucu|canta|cantasi|stand)\\b")
private val SWEET = Regex("surpriz|cikolata|oyuncak|aromali")
/** Something made for the searched thing, not the thing itself. */
private fun partOf(q: String, t: String) = fold(t).let { f -> PART.containsMatchIn(f) && !PART.containsMatchIn(fold(q)) }

/**
 * The found products in order: only what fits the search, each product once with its cheapest shop, the cheapest first.
 * A phone's case is not a cheap phone: what costs a small part of the usual price of the first results comes after the real ones.
 */
internal fun ranked(q: String, all: List<Pair<Int, UcItem>>): List<UcItem> {
    val words = toks(q)
    val score = all.map { (at, x) -> Triple(at, x, fits(words, x.title)) }
    val good = score.filter { it.third >= .999 }.ifEmpty { score.filter { it.third >= .6 } }
    if (good.isEmpty()) return emptyList()
    val usual = good.filter { it.first < 8 }.mapNotNull { it.second.price }.sorted().let { if (it.size < 3) 0.0 else it[it.size / 2] }
    val once = together(good) { it.second.title }.map { g ->
        val m = g.minBy { it.second.price ?: Double.MAX_VALUE }.second
        val shops = g.mapNotNull { it.second.shop }.distinct().size
        m.copy(img = m.img ?: g.firstNotNullOfOrNull { it.second.img }, more = maxOf(m.more, shops - 1))
    }
    // for one word of the market's shelf ("domates") the thing itself comes before what is made of it
    val shelf = words.size == 1 && usual <= 300 && once.count { isThe(words[0], it.title) } >= 4
    return once.sortedWith(compareBy({ x -> x.price == null }, { x -> shelf && (!isThe(words[0], x.title) || SWEET.containsMatchIn(fold(x.title)) && !SWEET.containsMatchIn(fold(q))) }, { x -> usual > 300 && ((x.price ?: 0.0) < usual * .22 || partOf(q, x.title)) }, { x -> x.price ?: Double.MAX_VALUE }))
}

// ---------------------------------------------------------------- the markets near the user (marketfiyati.org.tr, the state's own price list)

internal val CHAINS = mapOf("bim" to "BİM", "a101" to "A101", "sok" to "Şok", "migros" to "Migros", "carrefour" to "CarrefourSA", "tarim_kredi" to "Tarım Kredi", "hakmar" to "Hakmar")
internal const val MARKET = "Market"
private const val MARKET_PAGE = "https://marketfiyati.org.tr/"

private fun post(path: String, body: String): String = String(Uc.cached(path + body) {
    val c = URL("https://api.marketfiyati.org.tr/api/v2/$path").openConnection() as HttpURLConnection
    try {
        c.connectTimeout = 7_000; c.readTimeout = 9_000
        c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Origin", "https://marketfiyati.org.tr")
        c.setRequestProperty("Referer", MARKET_PAGE)
        c.outputStream.use { it.write(body.toByteArray()) }
        if (c.responseCode >= 400) throw Exception("HTTP " + c.responseCode)
        c.inputStream.use { it.readBytes() }
    } finally { c.disconnect() }
}, Charsets.UTF_8)

/** A product of the markets with the price of every chain near the user. */
internal class MarketItem(val item: UcItem, val offers: List<Offer>)

/** The shop's own search page for [title]; the state's page for the chains that sell nothing on the web. */
private fun marketLink(chain: String, title: String) = SHOPS.firstOrNull { it.name == chain }?.web?.invoke(enc(title))
    ?: if (chain == "CarrefourSA") "https://www.carrefoursa.com/search/?text=" + enc(title) else MARKET_PAGE

internal fun markets(q: String): List<MarketItem> {
    val c = Uc.app ?: return emptyList()
    // one kilometre more or less changes no price: a rounded place keeps the answers usable for longer
    val la = Math.round(Uc.lat(c) * 1000) / 1000.0; val lo = Math.round(Uc.lon(c) * 1000) / 1000.0
    val near = JSONArray(post("nearest", """{"latitude":$la,"longitude":$lo,"distance":10}"""))
    val ids = JSONArray(); for (i in 0 until near.length()) ids.put(near.getJSONObject(i).getString("id"))
    if (ids.length() == 0) return emptyList()
    // the list comes in pieces of 25
    val a = ArrayList<JSONObject>()
    for (page in 0..1) {
        val o = JSONObject(post("search", JSONObject().put("keywords", q).put("pages", page).put("size", 25).put("latitude", la).put("longitude", lo).put("distance", 10).put("depots", ids).toString()))
        if (o.optInt("searchResultType", 1) == 3) break // nothing of that name: only guesses
        val l = o.optJSONArray("content").list()
        a.addAll(l)
        if (l.size < 25) break
    }
    return a.distinctBy { it.optString("id") }.mapNotNull { p ->
        val title = p.optString("title").trim()
        val d = p.optJSONArray("productDepotInfoList") ?: return@mapNotNull null
        val offers = (0 until d.length()).mapNotNull { k ->
            val x = d.getJSONObject(k); val price = x.optDouble("price", 0.0)
            val chain = CHAINS[x.optString("marketAdi")] ?: x.optString("marketAdi")
            if (price <= 0 || chain.isBlank()) null else Offer(chain, price, marketLink(chain, title), logoOf(chain),
                listOf(x.optString("depotName"), x.optString("unitPrice"), x.optString("promotionText").takeIf { it != "null" }.orEmpty()).filter { it.isNotBlank() }.joinToString(" • "))
        }.sortedBy { it.price }.distinctBy { it.shop }
        val best = offers.firstOrNull() ?: return@mapNotNull null
        MarketItem(UcItem(title, MARKET_PAGE + "#" + p.optString("id"), best.price, p.optString("imageUrl").takeIf { it.startsWith("http") }, best.shop, best.logo, offers.size - 1), offers)
    }
}

private fun logoOf(chain: String): String? = when (chain) {
    "BİM" -> "bim.com.tr"; "CarrefourSA" -> "carrefoursa.com"; "Tarım Kredi" -> "tarimkredi.org.tr"; "Hakmar" -> "hakmar.com.tr"
    else -> SHOPS.firstOrNull { it.name == chain }?.host
}?.let { "https://www.google.com/s2/favicons?domain=$it&sz=64" }

// ---------------------------------------------------------------- a shop's page read without a browser

private val HREF_NOT = Regex("kampanya|sepet|giris|login|uyelik|yardim|iletisim|/ara\\b|/arama|javascript:|#", RegexOption.IGNORE_CASE)
private val OLD_PRICE = Regex("eski|old|original|before|strike|list-?price|line-?through", RegexOption.IGNORE_CASE)

/** The product cards of a page that already holds them: a link with a picture and a price around it. */
internal fun cards(doc: Document): List<UcItem> {
    val out = LinkedHashMap<String, UcItem>()
    for (a in doc.select("a[href]")) {
        if (out.size >= 40) break
        val h = a.absUrl("href")
        if (!h.startsWith("https://") || h in out || HREF_NOT.containsMatchIn(h.substringAfter("://").substringAfter('/', ""))) continue
        var box: Element = a
        var up = 0
        while (up < 4 && (box.selectFirst("img") == null || prices(box.text()).isEmpty())) {
            val p = box.parent() ?: break
            if (p.select("a[href]").any { it.absUrl("href") != h }) break
            box = p; up++
        }
        val img = box.select("img").firstOrNull { !Regex("rozet|badge|kampanya|logo|damga|icon", RegexOption.IGNORE_CASE).containsMatchIn(it.attr("alt") + " " + it.className()) } ?: continue
        val copy = box.clone()
        copy.select("s, del, strike").remove()
        copy.select("[class]").filter { OLD_PRICE.containsMatchIn(it.className()) }.forEach { it.remove() }
        val p = prices(copy.text().replace(Regex("[\\d.,]+\\s*(?:TL|₺)['’]?(?:ye|ya)?\\s*(?:kupon|üzeri|indirim|kazan|puan)", RegexOption.IGNORE_CASE), "")).minOrNull() ?: continue
        val name = listOfNotNull(box.selectFirst("h2, h3")?.text(), a.attr("title"), img.attr("alt"), box.selectFirst("[class*=name], [class*=title], [class*=Name], [class*=Title]")?.text())
            .map { it.trim().replace(Regex("\\s+"), " ") }.firstOrNull { it.length > 5 && prices(it).isEmpty() } ?: continue
        val src = listOf(img.absUrl("src"), img.absUrl("data-src"), img.attr("srcset").substringBefore(' ')).firstOrNull { it.startsWith("http") }
        out[h] = UcItem(name, h, p, src)
    }
    return out.values.toList()
}

// ---------------------------------------------------------------- food without a browser

private const val TGO_API = "https://api.tgoapis.com/web-"
private val TGO_HEAD = mapOf("Origin" to "https://tgoyemek.com", "Accept" to "application/json")
private fun json(u: String, h: Map<String, String>) = JSONObject(String(http(u, h), Charsets.UTF_8))

/** Trendyol Go's restaurants of the place; with a dish searched, each one tells the cheapest dish that fits. */
internal fun tgoFast(q: String, lat: Double, lon: Double, src: String): List<Rest> {
    val at = "latitude=$lat&longitude=$lon&page=1&pageSize=50"
    val o = json(if (q.isBlank()) TGO_API + "discovery-apidiscovery-santral/restaurants/filters?$at" else TGO_API + "restaurant-apirestaurant-santral/restaurants/in/search?searchQuery=${enc(q)}&$at", TGO_HEAD)
    val a = o.optJSONArray("restaurants") ?: return emptyList()
    val words = toks(q)
    return (0 until a.length()).mapNotNull { i ->
        val r = a.getJSONObject(i)
        if (r.optBoolean("isClosed") || r.optBoolean("closed") || r.optBoolean("tempClosed")) return@mapNotNull null
        val id = r.opt("id")?.toString() ?: return@mapNotNull null
        val dishes = r.optJSONArray("products").list().mapNotNull { p -> p.optJSONObject("price")?.optDouble("salePrice", 0.0)?.takeIf { it > 0 }?.let { p.optString("name") to it } }
        val best = if (words.isEmpty()) null else dishes.filter { fits(words, it.first) >= .999 }.minByOrNull { it.second }
        val min = r.optInt("minBasketPrice")
        Rest(r.optString("name"), r.optString("imageUrl").ifBlank { null },
            listOfNotNull(r.optDouble("rating", 0.0).takeIf { it > 0 }?.let { "★ $it" }, r.optString("averageDeliveryInterval").ifBlank { null }, if (min > 0) "Min. $min ₺" else null, r.optString("kitchen").ifBlank { null }).joinToString(" • "),
            src, id, "https://tgoyemek.com/restoranlar/$id", best?.first, best?.second)
    }
}

internal fun tgoMenu(r: Rest, lat: Double, lon: Double): List<UcItem> {
    val o = json(TGO_API + "restaurant-apirestaurant-santral/restaurants/${r.id}?latitude=$lat&longitude=$lon", TGO_HEAD).optJSONObject("restaurant") ?: return emptyList()
    val out = LinkedHashMap<String, UcItem>()
    for (s in o.optJSONArray("sections").list()) for (p in s.optJSONArray("products").list()) {
        val price = p.optJSONObject("price")?.optDouble("salePrice", 0.0) ?: 0.0
        val n = p.optString("name").trim()
        if (price > 0 && n.isNotEmpty() && p.optBoolean("active", true)) out.getOrPut(n) { UcItem(n, r.link, price, p.optString("imageUrl").ifBlank { null }, r.src) }
    }
    return out.values.toList()
}

/** Yemeksepeti's own list of the place. It knows names and kitchens, not dishes. */
internal fun ysFast(q: String, lat: Double, lon: Double, src: String): List<Rest> {
    val o = json("https://disco.deliveryhero.io/listing/api/v1/pandora/vendors?latitude=$lat&longitude=$lon&language_id=2&include=characteristics&country=tr&customer_type=regular&limit=400&offset=0&vertical=restaurants", mapOf("x-disco-client-id" to "web"))
    val words = toks(q)
    return o.optJSONObject("data")?.optJSONArray("items").list().mapNotNull { r ->
        val kitchens = r.optJSONArray("cuisines").list().map { it.optString("name") }
        val name = r.optString("name").trim()
        if (words.isNotEmpty() && words.none { w -> hasWord(w, toks(name + " " + kitchens.joinToString(" ")), "") }) return@mapNotNull null
        if (!r.optBoolean("is_active", true) || r.optJSONObject("metadata")?.optBoolean("is_temporary_closed") == true) return@mapNotNull null
        val code = r.optString("code")
        val min = r.optDouble("minimum_order_amount", 0.0).toInt(); val fee = r.optDouble("minimum_delivery_fee", 0.0)
        Rest(name, r.optString("hero_listing_image").ifBlank { r.optString("logo") }.ifBlank { null },
            listOfNotNull(r.optDouble("rating", 0.0).takeIf { it > 0 }?.let { "★ $it" }, r.optInt("minimum_delivery_time").takeIf { it > 0 }?.let { tr("$it min", "$it dk") }, if (min > 0) "Min. $min ₺" else null,
                if (fee > 0) tr("Delivery ", "Teslimat ") + tl(fee) else null, kitchens.take(2).joinToString(", ").ifBlank { null }).joinToString(" • "),
            src, code, "https://www.yemeksepeti.com/restaurant/$code/" + r.optString("url_key"))
    }
}

private fun JSONArray?.list(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
