package com.umutk.pulse.extras.ucuzbul

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/*
 * Ucuz Bul: the cheapest price of a product across shops, ported from the owner's own app of the same name.
 * This file: requests with a disk cache, the price reader, pictures and the settings.
 */

internal data class UcItem(val title: String, val url: String, val price: Double?, val img: String?, val shop: String? = null, val logo: String? = null, val more: Int = 0)
internal data class Offer(val shop: String, val price: Double, val link: String, val logo: String?, val note: String = "")

internal fun tl(d: Double): String = String.format(Locale.forLanguageTag("tr-TR"), "%,.2f", d) + " ₺"

/** The app's own settings and its application context (the hidden browser needs one outside the screen too). */
@SuppressLint("StaticFieldLeak") // the application context
internal object Uc {
    const val PREFS = "ucuzbul"
    const val DEF_LAT = 39.93f
    const val DEF_LON = 32.86f
    @Volatile var app: Context? = null
    @Volatile var ttlMin = 30L

    fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(c: Context) {
        app = c.applicationContext
        ttlMin = prefs(c).getLong("ttl", 30L)
    }

    fun lat(c: Context) = prefs(c).getFloat("lat", here(c)?.first ?: DEF_LAT).toDouble()
    fun lon(c: Context) = prefs(c).getFloat("lon", here(c)?.second ?: DEF_LON).toDouble()

    private var place: Pair<Float, Float>? = null
    /** Where the phone last was, when Pulse may know it (nothing is asked for here); used until an address is given. */
    private fun here(c: Context): Pair<Float, Float>? {
        place?.let { return it }
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
        return runCatching {
            val lm = c.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }?.let { it.latitude.toFloat() to it.longitude.toFloat() }
        }.getOrNull()?.also { place = it }
    }

    private fun dir(): File? = app?.let { File(it.cacheDir, "ucuzbul").apply { mkdirs() } }

    /** The answer of [f], kept on disk for [ttl] minutes. */
    fun cached(key: String, ttl: Long = ttlMin, f: () -> ByteArray): ByteArray {
        val dir = dir() ?: return f()
        val name = MessageDigest.getInstance("MD5").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(dir, name)
        if (file.exists() && System.currentTimeMillis() - file.lastModified() < ttl * 60_000) runCatching { return file.readBytes() }
        val b = f()
        runCatching { file.writeBytes(b) }
        return b
    }

    fun clearCache() { dir()?.listFiles()?.forEach { it.delete() } }

    /** Pages and pictures older than a day go, so the cache does not grow for ever. */
    fun trimCache() {
        val old = System.currentTimeMillis() - 86_400_000L
        dir()?.listFiles()?.forEach { if (it.lastModified() < old) it.delete() }
    }
}

internal const val UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

/** Akakçe's own cookie for a visitor without an account: a random number, new each time the app starts. */
private val visitor: String = java.util.UUID.randomUUID().toString().replace("-", "")

internal fun http(u: String, extra: Map<String, String> = emptyMap()): ByteArray = Uc.cached(u + extra.toString()) { httpRaw(u, extra) }

internal fun httpRaw(u: String, extra: Map<String, String> = emptyMap()): ByteArray {
    val c = URL(u.replace("http://", "https://")).openConnection() as HttpURLConnection
    try {
        c.connectTimeout = 7_000
        c.readTimeout = 9_000
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9")
        for ((k, v) in extra) c.setRequestProperty(k, v)
        val host = URL(u).host
        if (host == "akakce.com" || host.endsWith(".akakce.com")) {
            c.setRequestProperty("Accept", "application/json, text/html, */*")
            c.setRequestProperty("Cookie", "AAUSERAPPID=$visitor")
        }
        val code = try { c.responseCode } catch (e: Exception) { throw Exception(e.javaClass.simpleName + ": " + (e.message ?: "").take(80)) }
        if (code >= 400) {
            val body = runCatching { c.errorStream?.use { String(it.readBytes()).take(160) } }.getOrNull()
            throw Exception("HTTP $code " + (body ?: "").replace(Regex("\\s+"), " ").take(60))
        }
        return c.inputStream.use { it.readBytes() }
    } finally { c.disconnect() }
}

private val PRICE = Regex("""(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{1,2}))?\s*(?:TL|₺)""")

/** Every "1.234,56 TL" in a text. */
internal fun prices(t: String): List<Double> = PRICE.findAll(t).map { m ->
    val frac = if (m.groupValues[2].isNotEmpty()) "." + m.groupValues[2] else ""
    (m.groupValues[1].replace(".", "") + frac).toDouble()
}.toList()

/** How each source did: name to "N results" or the error; shown under the results. */
internal object UcStatus {
    const val FOOD = "food:"
    private val map = ConcurrentHashMap<String, String>()

    fun put(k: String, v: String) { map[k] = v }
    fun clear() = map.clear()
    fun clearFood() { map.keys.filter { it.startsWith(FOOD) }.forEach { map.remove(it) } }
    fun text(): String = map.entries.filter { !it.key.startsWith(FOOD) }.sortedBy { it.key }.joinToString("\n") { it.key + ": " + it.value }
    fun foodText(): String = map.entries.filter { it.key.startsWith(FOOD) }.sortedBy { it.key }.joinToString("\n") { it.key.removePrefix(FOOD) + ": " + it.value }
}

/** Runs one source; its failure is written down and gives an empty list, so the others go on. */
internal fun <X> tracked(name: String, f: () -> List<X>): List<X> = try {
    val r = f()
    UcStatus.put(name, com.umutk.pulse.tr("${r.size} results", "${r.size} sonuç"))
    r
} catch (e: Exception) {
    UcStatus.put(name, com.umutk.pulse.tr("error: ", "hata: ") + (e.message ?: e.javaClass.simpleName).take(110))
    emptyList()
}

// ---------------------------------------------------------------- pictures

internal object UcImg {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    /** A product picture, at most about 500 px wide, its white background made see-through. Null when it cannot be read. */
    fun get(url: String): Bitmap? {
        cache.get(url)?.let { return it }
        return try {
            val b = http(url)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(b, 0, b.size, o)
            var s = 1
            while (o.outWidth / s > 500) s *= 2
            val bm = BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s })
            bm?.let { unwhite(it) }?.also { cache.put(url, it) }
        } catch (e: Exception) { null }
    }
}

/** Makes the white area joined to the picture's edges see-through. */
private fun unwhite(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)
    fun white(c: Int) = ((c ushr 16) and 255) > 238 && ((c ushr 8) and 255) > 238 && (c and 255) > 238 || (c ushr 24) < 20
    val seen = BooleanArray(w * h)
    val q = IntArray(w * h)
    var qs = 0
    var qe = 0
    fun push(i: Int) { if (!seen[i] && white(px[i])) { seen[i] = true; q[qe++] = i } }
    for (x in 0 until w) { push(x); push((h - 1) * w + x) }
    for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
    while (qs < qe) {
        val i = q[qs++]
        val x = i % w
        val y = i / w
        if (x > 0) push(i - 1)
        if (x < w - 1) push(i + 1)
        if (y > 0) push(i - w)
        if (y < h - 1) push(i + w)
    }
    if (qe < w * h / 20) return src
    for (i in 0 until qe) px[q[i]] = 0
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

// ---------------------------------------------------------------- tracked products and the cart

internal data class Tracked(
    val url: String,
    val title: String,
    val img: String?,
    val target: Double,
    val last: Double,
    val prev: Double,
    val hist: List<Pair<Long, Double>>,
)

/** The followed products with their price history (the screen and the background check both write it, so each change is one step). */
internal object UcStore {
    fun load(c: Context): List<Tracked> = runCatching {
        val a = JSONArray(Uc.prefs(c).getString("t", "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val h = o.getJSONArray("h")
            Tracked(o.getString("u"), o.getString("t"), if (o.has("i")) o.getString("i") else null, o.optDouble("g", 0.0), o.optDouble("l", 0.0), o.optDouble("p", 0.0),
                (0 until h.length()).map { j -> h.getJSONArray(j).let { it.getLong(0) to it.getDouble(1) } })
        }
    }.getOrDefault(emptyList())

    private fun save(c: Context, l: List<Tracked>) {
        val a = JSONArray()
        for (t in l) {
            val o = JSONObject().put("u", t.url).put("t", t.title).put("g", t.target).put("l", t.last).put("p", t.prev)
            if (t.img != null) o.put("i", t.img)
            val h = JSONArray()
            for (p in t.hist) h.put(JSONArray().put(p.first).put(p.second))
            a.put(o.put("h", h))
        }
        Uc.prefs(c).edit().putString("t", a.toString()).apply()
    }

    fun find(c: Context, url: String): Tracked? = load(c).firstOrNull { it.url == url }

    @Synchronized fun upsert(c: Context, t: Tracked) {
        val l = load(c).toMutableList()
        val i = l.indexOfFirst { it.url == t.url }
        if (i >= 0) l[i] = t else l.add(0, t)
        save(c, l)
    }

    @Synchronized fun remove(c: Context, url: String) = save(c, load(c).filter { it.url != url })

    /** Adds a price to the product's history; the same price within an hour is not written again. Null when it is not followed. */
    @Synchronized fun record(c: Context, url: String, p: Double): Tracked? {
        val l = load(c).toMutableList()
        val i = l.indexOfFirst { it.url == url }
        if (i < 0) return null
        val t = l[i]
        val now = System.currentTimeMillis()
        val last = t.hist.lastOrNull()
        val h = if (last != null && last.second == p && now - last.first < 3_600_000L) t.hist else (t.hist + (now to p)).takeLast(120)
        val n = t.copy(prev = if (p != t.last) t.last else t.prev, last = p, hist = h)
        l[i] = n
        save(c, l)
        return n
    }
}

internal data class CartLine(val title: String, val shop: String, val price: Double, val link: String, val qty: Int)

internal object UcCart {
    fun load(c: Context): List<CartLine> = runCatching {
        val a = JSONArray(Uc.prefs(c).getString("cart", "[]"))
        (0 until a.length()).map { val o = a.getJSONObject(it); CartLine(o.getString("t"), o.getString("s"), o.getDouble("p"), o.getString("l"), o.getInt("q")) }
    }.getOrDefault(emptyList())

    fun save(c: Context, l: List<CartLine>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("t", it.title).put("s", it.shop).put("p", it.price).put("l", it.link).put("q", it.qty)) }
        Uc.prefs(c).edit().putString("cart", a.toString()).apply()
    }

    fun add(c: Context, title: String, shop: String, price: Double, link: String) {
        val l = load(c).toMutableList()
        val i = l.indexOfFirst { it.title == title && it.shop == shop }
        if (i >= 0) l[i] = l[i].copy(qty = l[i].qty + 1) else l.add(CartLine(title, shop, price, link, 1))
        save(c, l)
    }
}
