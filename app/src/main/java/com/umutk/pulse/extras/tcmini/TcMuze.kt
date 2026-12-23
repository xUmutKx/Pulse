package com.umutk.pulse.extras.tcmini

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PProgress
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.rotabul.NetImage
import com.umutk.pulse.extras.ucuzbul.PkChoice
import com.umutk.pulse.extras.ucuzbul.PkEmpty
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkHead
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.extras.ucuzbul.PkNote
import com.umutk.pulse.extras.ucuzbul.pkGood
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal class Museum(val name: String, val path: String, val pic: String, val about: String)
internal class MuseumInfo(val hours: List<Pair<String, String>>, val closed: String, val address: String, val phones: List<String>, val card: Boolean, val open: Boolean?, val pic: String, val text: List<Pair<Boolean, String>>, val near: List<Museum>)

/** The open pages of the museums' site, read by the app itself: no account and no browser. */
internal object Muze {
    const val ROOT = "https://muze.gov.tr"
    private val jar = HashMap<String, String>()
    private var token = ""
    var provinces: List<Pair<String, String>> = emptyList()
        private set
    private val lists = HashMap<String, List<Museum>>()
    private val infos = HashMap<String, MuseumInfo>()

    private fun ask(path: String, form: Map<String, String>? = null): String? = try {
        val c = URL(ROOT + path).openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 25_000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
            c.setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9")
            synchronized(jar) { if (jar.isNotEmpty()) c.setRequestProperty("Cookie", jar.entries.joinToString("; ") { it.key + "=" + it.value }) }
            if (form != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("X-Requested-With", "XMLHttpRequest")
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                c.outputStream.use { o -> o.write(form.entries.joinToString("&") { it.key + "=" + URLEncoder.encode(it.value, "UTF-8") }.toByteArray()) }
            }
            val code = c.responseCode
            c.headerFields.forEach { (k, v) -> if (k.equals("Set-Cookie", true)) v.forEach { l -> val x = l.substringBefore(';'); synchronized(jar) { jar[x.substringBefore('=').trim()] = x.substringAfter('=', "").trim() } } }
            if (code in 300..399) "" else if (code == 200) c.inputStream.use { String(it.readBytes(), Charsets.UTF_8) } else null
        } finally { c.disconnect() }
    } catch (e: Exception) { null }

    fun plain(h: String): String {
        @Suppress("DEPRECATION") val s = if (android.os.Build.VERSION.SDK_INT >= 24) android.text.Html.fromHtml(h, 0) else android.text.Html.fromHtml(h)
        return s.toString().replace('\u00A0', ' ').replace(Regex("[ \t\r]+"), " ").replace(Regex(" ?\n ?"), "\n").replace(Regex("\n{2,}"), "\n").trim()
    }
    private fun one(h: String) = plain(h).replace(Regex("\\s+"), " ")
    /** Names come in capitals or not: all in one way. */
    private fun name(h: String): String = one(h).split(' ').joinToString(" ") { w -> if (w.length > 1 && w == w.uppercase(TR)) w.lowercase(TR).replaceFirstChar { it.titlecase(TR) } else w }

    /** The provinces, and the number the site wants back with a question. */
    private fun start(): Boolean {
        if (token.isNotEmpty()) return true
        ask("/Language/Index/TR?url=%2Fmuzeler")
        val h = ask("/muzeler") ?: return false
        token = Regex("__RequestVerificationToken[^>]*value=\"([^\"]+)\"").find(h)?.groupValues?.get(1).orEmpty()
        val sel = h.substringAfter("id=\"ProvinceId\"", "").substringBefore("</select>")
        provinces = Regex("<option value=\"(\\d+)\"[^>]*>(.*?)</option>").findAll(sel).map { it.groupValues[1] to one(it.groupValues[2]) }.toList()
        return token.isNotEmpty() && provinces.isNotEmpty()
    }

    fun parseList(h: String): List<Museum> = h.split("<article").drop(1).mapNotNull { a ->
        val path = Regex("href=\"(/muze-detay[^\"]+)\"").find(a)?.groupValues?.get(1)?.replace("&amp;", "&") ?: return@mapNotNull null
        val n = Regex("<h1[^>]*>(.*?)</h1>", RegexOption.DOT_MATCHES_ALL).find(a)?.groupValues?.get(1) ?: return@mapNotNull null
        Museum(name(n), path, Regex("data-progressive=\"([^\"]+)\"").find(a)?.groupValues?.get(1)?.let { ROOT + it }.orEmpty(),
            Regex("<p>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).find(a)?.groupValues?.get(1)?.let { one(it) }.orEmpty())
    }.distinctBy { it.path }

    suspend fun list(province: String?): List<Museum>? = withContext(Dispatchers.IO) {
        if (!start()) return@withContext null
        val id = provinces.firstOrNull { it.second == province }?.first ?: return@withContext emptyList()
        lists[id] ?: run {
            fun get() = ask("/Museums/GetSections", mapOf("__RequestVerificationToken" to token, "provinceId" to id, "sections" to ""))
            // an old session is refused: once more with a new one
            (get() ?: run { token = ""; synchronized(jar) { jar.clear() }; if (start()) get() else null })?.let { parseList(it) }?.also { lists[id] = it }
        }
    }

    fun parseInfo(h: String): MuseumInfo {
        val box = h.substringAfter("museum-info", "").substringBefore("<hr")
        val parts = box.split("divider").drop(1).map { plain(it.substringAfter('>').replace(Regex("<[^>]*$"), "")) }
        val all = parts.joinToString("\n")
        val times = Regex("(?m)^([^:\n]*(?:Saati|Gişe)[^:\n]*):\\s*(\\d\\d[:.]\\d\\d)").findAll(all).map { it.groupValues[1].trim() to it.groupValues[2] }.toList()
        val closed = parts.firstOrNull { "Kapalı Günler" in it }?.substringAfter("Kapalı Günler")?.trim().orEmpty()
        val card = parts.firstOrNull { "MüzeKart" in it }.orEmpty()
        val desc = h.substringAfter("class=\"museum-description\"", "").substringAfter('>').substringBefore("</article>")
        val text = Regex("<(h[1-6]|p|li)[^>]*>(.*?)</\\1>", RegexOption.DOT_MATCHES_ALL).findAll(desc.substringBefore("<div class=\"row")).mapNotNull { x ->
            val s = plain(x.groupValues[2])
            if (s.length < 3) null else (x.groupValues[1][0] == 'h' || (x.groupValues[2].trim().startsWith("<strong") && s.length < 90)) to s
        }.toList()
        val near = Regex("<a href=\"(?:https://muze\\.gov\\.tr)?(/muze-detay[^\"]+)\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL).findAll(desc).mapNotNull { x -> name(x.groupValues[2]).takeIf { it.length > 2 }?.let { Museum(it, x.groupValues[1].replace("&amp;", "&"), "", "") } }.distinctBy { it.path }.toList()
        return MuseumInfo(times, closed, Regex("Adres:\\s*(.+)").find(all)?.groupValues?.get(1)?.trim().orEmpty(),
            Regex("Tel \\d:\\s*([\\d ()+-]{7,})").findAll(all).map { it.groupValues[1].trim() }.distinct().toList(),
            "MüzeKart Geçerlidir" in card, if (card.isEmpty()) null else if (Regex("(?i)kapalı").containsMatchIn(card)) false else if ("Açık" in card) true else null,
            Regex("/s3/SectionPicture/[^\"')]+").find(h.substringAfter("slider-figure", ""))?.value?.let { ROOT + it }.orEmpty(), text, near)
    }

    suspend fun info(path: String): MuseumInfo? = withContext(Dispatchers.IO) { infos[path] ?: ask(path)?.takeIf { "museum-info" in it }?.let { parseInfo(it) }?.also { infos[path] = it } }
}

private val picShape get() = RoundedCornerShape(if (T.material) 14.dp else T.radius.coerceAtMost(4.dp))

/** The museums: the user's own card, buying one, and every museum of a province with its hours. */
@Composable
internal fun MuseumPage(m: TcModel) {
    val prefs = remember { m.app.getSharedPreferences("tcmini_muze", 0) }
    var city by remember { mutableStateOf(prefs.getString("il", null) ?: "İstanbul") }
    var list by remember { mutableStateOf<List<Museum>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var turn by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }
    LaunchedEffect(city, turn) { list = null; failed = false; val l = Muze.list(city); list = l; failed = l == null }
    val shown = list?.filter { q.isBlank() || q.trim().lowercase(TR) in it.name.lowercase(TR) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            TileRow(listOf(
                TileFace(tr("My card", "Kartım"), R.drawable.tcmini_ic_card) { m.portal.open(Muze.ROOT + "/", name = tr("My card", "Kartım"), step = listOf("kartlarım", "müzekartlarım", "hesabım", "profilim", "üyelik bilgilerim", "giriş yap")) },
                TileFace(tr("Get a card", "Kart al"), R.drawable.tcmini_ic_money) { m.portal.open(Muze.ROOT + "/MuseumPass", name = "MüzeKart") },
                TileFace(tr("At night", "Gece müzesi"), R.drawable.tcmini_ic_star) { m.portal.open(Muze.ROOT + "/NightMuseum", name = tr("Museums at night", "Gece müzeciliği")) },
            ))
        }
        item {
            PCard(Modifier.clickable(enabled = Muze.provinces.isNotEmpty()) { pick = true }) {
                InfoRow(R.drawable.tcmini_ic_place, city, true) { PkIcon(R.drawable.tcmini_ic_down, T.sub, 18.dp) }
            }
        }
        if ((list?.size ?: 0) > 6) item { PkField(q, { q = it }, tr("Museum", "Müze"), Modifier.fillMaxWidth(), icon = "search") }
        when {
            failed -> item { PkEmpty(tr("The list did not come", "Liste gelmedi")); PButton(tr("Try again", "Tekrar dene"), Modifier.fillMaxWidth()) { turn++ } }
            shown == null -> item { PProgress(null) }
            shown.isEmpty() -> item { PkEmpty(tr("No museum", "Müze yok")) }
            else -> items(shown, key = { it.path }) { x ->
                PCard(Modifier.clickable { m.openMuseum(x) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NetImage(x.pic, Modifier.size(84.dp).clip(picShape)) { PkIcon(R.drawable.tcmini_ic_museum, T.sub, 28.dp) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(x.name, color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (x.about.isNotEmpty()) Text(x.about, color = T.sub, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
            }
        }
    }
    if (pick) {
        val names = Muze.provinces.map { it.second }
        PkChoice(tr("Province", "İl"), names, names.indexOf(city), { pick = false }) { i -> q = ""; city = names[i]; prefs.edit().putString("il", names[i]).apply() }
    }
}

/** One museum: its picture, hours, whether the card is accepted, the way there, and what it is. */
@Composable
internal fun MuseumView(m: TcModel) {
    val x = m.museum ?: return
    val ctx = LocalContext.current
    var info by remember { mutableStateOf<MuseumInfo?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { info = Muze.info(x.path); failed = info == null }
    fun go(i: Intent) { runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { m.toast(tr("It could not be opened", "Açılamadı")) } }
    Page {
        val pic = info?.pic?.ifEmpty { x.pic } ?: x.pic
        if (pic.isNotEmpty()) NetImage(pic, Modifier.fillMaxWidth().height(200.dp).clip(picShape)) { PkIcon(R.drawable.tcmini_ic_museum, T.sub, 40.dp) }
        Text(x.name, color = T.text, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        val i = info
        if (i == null) { if (failed) { PkEmpty(tr("The page could not be read", "Sayfa okunamadı")); PButton(tr("Try again", "Tekrar dene"), Modifier.fillMaxWidth()) { m.tick++ } } else PProgress(null); return@Page }
        if (i.card || i.open != null) PCard {
            if (i.card) InfoRow(R.drawable.tcmini_ic_card, tr("MüzeKart is accepted", "MüzeKart geçerli"), true, pkGood)
            i.open?.let { o -> InfoRow(if (o) R.drawable.tcmini_ic_ok else R.drawable.tcmini_ic_no, if (o) tr("Open to visitors", "Ziyarete açık") else tr("Closed to visitors", "Ziyarete kapalı"), tint = if (o) pkGood else waitInk) }
        }
        if (i.hours.isNotEmpty() || i.closed.isNotEmpty()) PCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                i.hours.take(3).forEach { (k, v) -> Column(Modifier.weight(1f)) { Text(v, color = T.text, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(k.replace(" Saati", ""), color = T.sub, fontSize = 12.sp) } }
            }
            if (i.closed.isNotEmpty()) InfoRow(R.drawable.tcmini_ic_event, i.closed)
        }
        if (i.address.isNotEmpty()) PCard(Modifier.clickable { go(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(x.name + ", " + i.address)))) }) { InfoRow(R.drawable.tcmini_ic_place, i.address, tint = Look.accent.copy(alpha = 1f)) { PkIcon(R.drawable.tcmini_ic_next, T.sub, 18.dp) } }
        i.phones.forEach { n -> PCard(Modifier.clickable { go(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + n.filter { it.isDigit() || it == '+' }))) }) { InfoRow(R.drawable.tcmini_ic_call, n, tint = Look.accent.copy(alpha = 1f)) } }
        if (i.text.isNotEmpty()) PCard { i.text.forEach { (h, s) -> Text(s, color = T.text, fontSize = if (h) 15.sp else 14.sp, lineHeight = 20.sp, fontWeight = if (h) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(bottom = 6.dp)) } }
        if (i.near.isNotEmpty()) {
            PkHead(tr("Nearby", "Yakındakiler"))
            PCard { i.near.forEach { n -> Row(Modifier.fillMaxWidth().clickable { m.openMuseum(n) }.padding(vertical = 8.dp)) { InfoRow(R.drawable.tcmini_ic_museum, n.name, tint = T.text) { PkIcon(R.drawable.tcmini_ic_next, T.sub, 18.dp) } } } }
        }
    }
}
