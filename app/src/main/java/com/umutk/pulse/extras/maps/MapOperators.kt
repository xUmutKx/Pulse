package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer

/**
 * The transit operators' own marks: each operator's short name on its own colours (İETT, Metro İstanbul, Tekulaş, Adana, EGO, ESHOT...),
 * on its lines in the transit sheet and on the stops of an open line. Drawn here (a name on a colour), no company artwork is copied.
 */
object Operators {
    /** [wiki]: Turkish Wikipedia titles tried in order for the real logo (the operator's own, then its municipality's). */
    class Op(val id: String, val short: String, val bg: Long, val fg: Long = 0xFFFFFFFF, val wiki: List<String> = emptyList())

    private val known = listOf(
        Regex("metro ?istanbul|istanbul ulasim") to Op("metroist", "M", 0xFFE30613, wiki = listOf("Metro İstanbul", "İstanbul Büyükşehir Belediyesi")),
        Regex("\\biett\\b|istanbul elektrik") to Op("iett", "İETT", 0xFF00519E, wiki = listOf("İETT", "İstanbul Elektrik Tramvay ve Tünel İşletmeleri", "İstanbul Büyükşehir Belediyesi")),
        Regex("turyol") to Op("turyol", "TRY", 0xFF1565C0, wiki = listOf("Turyol")),
        Regex("dentur") to Op("dentur", "DNT", 0xFF00838F, wiki = listOf("Dentur Avrasya", "Dentur")),
        Regex("\\bido\\b") to Op("ido", "İDO", 0xFFE65100, wiki = listOf("İDO", "İstanbul Deniz Otobüsleri")),
        Regex("sehir hatlari") to Op("ferry", "ŞH", 0xFF0B5EA8, wiki = listOf("Şehir Hatları", "İstanbul Şehir Hatları", "İstanbul Büyükşehir Belediyesi")),
        Regex("marmaray|tcdd") to Op("tcdd", "TCDD", 0xFF1B3D8F, wiki = listOf("TCDD Taşımacılık", "Türkiye Cumhuriyeti Devlet Demiryolları")),
        Regex("otobus a\\.?s|ozel halk otobus|\\boho\\b") to Op("oho", "ÖHO", 0xFF3A5BA9, wiki = listOf("İstanbul Otobüs AŞ", "İstanbul Büyükşehir Belediyesi")),
        Regex("tekula") to Op("tekulas", "TKL", 0xFF0072BC, wiki = listOf("Tekulaş", "Tekirdağ Büyükşehir Belediyesi")),
        Regex("adana") to Op("adana", "ADN", 0xFF0A7A3E, wiki = listOf("Adana Büyükşehir Belediyesi")),
        Regex("\\bego\\b|ankaray|ankara") to Op("ego", "EGO", 0xFF1A4E8F, wiki = listOf("EGO Genel Müdürlüğü", "EGO", "Ankara Büyükşehir Belediyesi")),
        Regex("eshot|izban|izdeniz|izmir") to Op("izmir", "İZM", 0xFF0067B1, wiki = listOf("ESHOT Genel Müdürlüğü", "ESHOT", "İzmir Büyükşehir Belediyesi")),
        Regex("burula|bursa") to Op("burulas", "BRL", 0xFFD71920, wiki = listOf("Burulaş", "Bursa Büyükşehir Belediyesi")),
        Regex("antalya|antray") to Op("antalya", "ANT", 0xFFE87511, wiki = listOf("Antalya Büyükşehir Belediyesi")),
        Regex("konya") to Op("konya", "KNY", 0xFF7E2B8F, wiki = listOf("Konya Büyükşehir Belediyesi")),
        Regex("mersin") to Op("mersin", "MRS", 0xFF00838F, wiki = listOf("Mersin Büyükşehir Belediyesi")),
        Regex("gaziula|gaziantep") to Op("gaziantep", "GZU", 0xFFB71C1C, wiki = listOf("Gaziulaş", "Gaziantep Büyükşehir Belediyesi")),
        Regex("kayseray|kayseri") to Op("kayseri", "KYS", 0xFF00695C, wiki = listOf("Kayseray", "Kayseri Büyükşehir Belediyesi")),
        Regex("estram|eskisehir") to Op("eskisehir", "EST", 0xFF283593, wiki = listOf("Estram", "Eskişehir Büyükşehir Belediyesi")),
    )
    private val cityOp = mapOf("adana" to "adana", "ankara" to "ego", "izmir" to "izmir", "bursa" to "burulas", "antalya" to "antalya", "konya" to "konya",
        "mersin" to "mersin", "gaziantep" to "gaziantep", "kayseri" to "kayseri", "eskisehir" to "eskisehir", "ist" to "iett", "tek" to "tekulas")

    /** The AMOLED / dark map: operator marks have no white plate behind them. */
    @Volatile var dark = false

    fun byId(id: String) = known.firstOrNull { it.second.id == id }?.second

    /** The operator of a line: from its operator's name, else from its kind and the city it runs in. */
    fun of(operator: String, kind: String = "", city: String = ""): Op? {
        val f = Pharmacy.fold(operator)
        known.firstOrNull { it.first.containsMatchIn(f) }?.second?.let { return it }
        if (city == "ist" && kind in setOf("subway", "light_rail", "tram", "funicular", "monorail")) return byId("metroist")
        if (city == "ist" && kind == "ferry") return byId("ferry")
        // a city's own buses, metro and tram are its municipality's (a minibus or dolmuş with no operator is a private line: no mark)
        cityOp[city]?.let { id -> if (kind in setOf("", "bus", "metrobus", "trolleybus", "subway", "light_rail", "tram")) return byId(id) }
        if (operator.isBlank()) return null
        // an operator Pulse does not know: its initials on a grey
        val ini = operator.split(Regex("[\\s.-]+")).filter { it.isNotBlank() && it[0].isLetter() }.take(3).joinToString("") { it.take(1).uppercase() }
        return if (ini.isBlank()) null else Op("x_$ini", ini, 0xFF546E7A, wiki = listOf(operator))
    }

    @Composable
    fun Mark(op: Op?, modifier: Modifier = Modifier) {
        if (op == null) return
        // the operator's real logo (fetched once from Wikidata, kept on the phone); its short name on its colour until then or when there is none
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val logo by androidx.compose.runtime.produceState(OpLogos.cached(ctx, op), op.id) { if (value == null) value = OpLogos.fetch(ctx, op) }
        val l = logo
        if (l != null) {
            Box(modifier.height(20.dp).clip(RoundedCornerShape(5.dp)).background(if (dark) Color.Transparent else Color.White).padding(horizontal = 2.dp, vertical = 1.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Image(l.asImageBitmap(), op.short, Modifier.height(18.dp).widthIn(max = 54.dp), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            }
            return
        }
        Box(modifier.height(20.dp).widthIn(min = 20.dp).clip(RoundedCornerShape(5.dp)).background(Color(op.bg)).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            Text(op.short, color = Color(op.fg), fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }

    fun bitmap(op: Op, dens: Float, ctx: android.content.Context? = null): Bitmap {
        ctx?.let { OpLogos.cached(it, op) }?.let { l ->
            val h = 18 * dens; val w = (h * l.width / l.height.coerceAtLeast(1)).coerceIn(h, h * 3)
            val b = Bitmap.createBitmap(w.toInt() + 4, h.toInt() + 4, Bitmap.Config.ARGB_8888); val c = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); p.color = 0xFFFFFFFF.toInt()
            if (!dark) c.drawRoundRect(RectF(0f, 0f, w + 4, h + 4), 5 * dens, 5 * dens, p)
            c.drawBitmap(l, null, RectF(2f, 2f, w + 2, h + 2), p)
            return b
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f * dens; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val h = 17 * dens; val w = maxOf(h, p.measureText(op.short) + 8 * dens)
        val b = Bitmap.createBitmap(w.toInt() + 2, h.toInt() + 2, Bitmap.Config.ARGB_8888); val c = Canvas(b)
        p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(RectF(0f, 0f, w + 2, h + 2), 5 * dens, 5 * dens, p)
        p.color = op.bg.toInt(); c.drawRoundRect(RectF(1.5f, 1.5f, w + .5f, h + .5f), 4 * dens, 4 * dens, p)
        p.color = op.fg.toInt(); c.drawText(op.short, (w + 2) / 2, (h + 2) / 2 - (p.descent() + p.ascent()) / 2, p)
        return b
    }

    const val LAYER = "pulse-tstops-op"
    /** The open line's operator mark beside each of its stops on the map (none: no mark). */
    fun showOnStops(s: Style?, op: Op?, dens: Float) {
        val st = s ?: return
        runCatching {
            if (st.getLayer(LAYER) == null) st.addLayerAbove(SymbolLayer(LAYER, "pulse-tstops").withProperties(
                PropertyFactory.iconImage("pulse-op-cur"), PropertyFactory.iconAllowOverlap(false), PropertyFactory.iconOptional(true),
                PropertyFactory.iconOffset(arrayOf(0f, -14f)), PropertyFactory.iconSize(0.9f)), "pulse-tstops-dot")
            if (op != null) st.addImage("pulse-op-cur", bitmap(op, dens))
            (st.getLayer(LAYER) as? SymbolLayer)?.setProperties(PropertyFactory.visibility(if (op != null) "visible" else "none"))
        }
    }
}

/**
 * The operators' real logos: a Wikipedia title (redirects followed) gives the Wikidata item, its "logo image" (P154) the file,
 * and Commons renders it as a small PNG. Kept in the app's files; a miss is remembered for a week so the phone does not ask again and again.
 */
object OpLogos {
    private val mem = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()
    private fun dir(c: android.content.Context) = java.io.File(c.filesDir, "op_logos").apply { mkdirs() }
    private fun key(op: Operators.Op) = op.id.replace(Regex("[^A-Za-z0-9_]"), "_") + "_v2"

    /** Ankara's EGO logo is a long word: only its last letter (the O with the emblem) stays, so it is a mark as short as the other cities'. A wide picture only (the cut one is not cut twice). */
    private fun shorten(op: Operators.Op, b: Bitmap): Bitmap {
        if (op.id != "ego" || b.width < b.height * 1.3f) return b
        return runCatching {
            val w = (b.width * .36f).toInt().coerceAtLeast(8)
            val part = Bitmap.createBitmap(b, b.width - w, 0, w, b.height)
            // the empty margin round the letter goes (clear or white pixels)
            var l = part.width; var t = part.height; var r = 0; var bt = 0
            val px = IntArray(part.width * part.height); part.getPixels(px, 0, part.width, 0, 0, part.width, part.height)
            for (y in 0 until part.height) for (x in 0 until part.width) {
                val p = px[y * part.width + x]; val a = p ushr 24
                val white = (p shr 16 and 0xff) > 240 && (p shr 8 and 0xff) > 240 && (p and 0xff) > 240
                if (a > 24 && !white) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bt) bt = y }
            }
            if (r > l && bt > t) Bitmap.createBitmap(part, l, t, r - l + 1, bt - t + 1) else part
        }.getOrDefault(b)
    }

    fun cached(c: android.content.Context, op: Operators.Op): Bitmap? {
        mem[op.id]?.let { return it }
        // a logo that comes with the app (res/drawable-nodpi/oplogo_<id>) is used first: no download, the same on every phone
        val own = c.resources.getIdentifier("oplogo_" + op.id, "drawable", c.packageName)
        if (own != 0) runCatching { android.graphics.BitmapFactory.decodeResource(c.resources, own) }.getOrNull()?.let { mem[op.id] = it; return it }
        val f = java.io.File(dir(c), key(op) + ".png")
        if (!f.exists()) return null
        return runCatching { android.graphics.BitmapFactory.decodeFile(f.path) }.getOrNull()?.let { shorten(op, it) }?.also { mem[op.id] = it }
    }

    suspend fun fetch(c: android.content.Context, op: Operators.Op): Bitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (op.wiki.isEmpty()) return@withContext null
        val miss = java.io.File(dir(c), key(op) + ".miss")
        if (miss.exists() && System.currentTimeMillis() - miss.lastModified() < 7L * 86_400_000L) return@withContext null
        for (t in op.wiki) {
            val b = runCatching { logoFor(t) }.getOrNull()?.let { shorten(op, it) } ?: continue
            runCatching { java.io.File(dir(c), key(op) + ".png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            miss.delete(); mem[op.id] = b
            return@withContext b
        }
        runCatching { miss.writeText("") ; miss.setLastModified(System.currentTimeMillis()) }
        null
    }

    private fun get(url: String): String {
        val con = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        con.setRequestProperty("User-Agent", "PulseMaps/1.0 (Android)"); con.connectTimeout = 8000; con.readTimeout = 10000
        return try { con.inputStream.bufferedReader().readText() } finally { con.disconnect() }
    }

    /** A title on Turkish Wikipedia, else on English Wikipedia, else a Wikidata search by name: the item's id, or null. */
    private fun itemOf(title: String): String? {
        val enc = java.net.URLEncoder.encode(title, "UTF-8")
        for (lang in listOf("tr", "en")) {
            val wp = runCatching { org.json.JSONObject(get("https://$lang.wikipedia.org/w/api.php?action=query&format=json&redirects=1&prop=pageprops&ppprop=wikibase_item&titles=$enc")) }.getOrNull() ?: continue
            val pages = wp.optJSONObject("query")?.optJSONObject("pages") ?: continue
            pages.keys().asSequence().mapNotNull { pages.optJSONObject(it)?.optJSONObject("pageprops")?.optString("wikibase_item") }.firstOrNull { it.isNotBlank() }?.let { return it }
        }
        val se = runCatching { org.json.JSONObject(get("https://www.wikidata.org/w/api.php?action=wbsearchentities&format=json&language=tr&limit=1&search=$enc")) }.getOrNull()
        return se?.optJSONArray("search")?.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }

    private fun logoFor(title: String): Bitmap? {
        val qid = itemOf(title) ?: return null
        val wd = org.json.JSONObject(get("https://www.wikidata.org/w/api.php?action=wbgetclaims&format=json&entity=$qid"))
        // the logo image, else the small logo, the emblem, the seal or the icon: whichever the item has first
        val claims = wd.optJSONObject("claims")
        val file = listOf("P154", "P8972", "P94", "P158", "P2910").firstNotNullOfOrNull { pr ->
            claims?.optJSONArray(pr)?.optJSONObject(0)?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.optString("value")?.takeIf { it.isNotBlank() }
        }
        if (file.isNullOrBlank()) return null
        val url = "https://commons.wikimedia.org/wiki/Special:FilePath/" + java.net.URLEncoder.encode(file.replace(' ', '_'), "UTF-8").replace("+", "%20") + "?width=160"
        val con = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        con.setRequestProperty("User-Agent", "PulseMaps/1.0 (Android)"); con.instanceFollowRedirects = true; con.connectTimeout = 8000; con.readTimeout = 15000
        return try { con.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } } finally { con.disconnect() }
    }
}
