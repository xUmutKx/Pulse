package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Marmaray's trains at each of its 43 stations. The first and the last train of every station, both ways, are those of
 * marmaray.istanbul/marmaray-saatleri (read again once a week, built in for when there is no network); the ones between follow the
 * line's intervals as that page gives them: every 15 minutes from end to end, one more between each two from Ataköy to Pendik,
 * 30 minutes before the last one, and four more trains, 30 minutes apart, in the nights after Friday and Saturday.
 */
internal object MarmarayTimes {
    /** station | first and last to Halkalı | first and last to Gebze, from Halkalı eastwards */
    private const val BUILT_IN =
        "Halkalı|--:--|--:--|05:58|23:28;Mustafa Kemal|06:22|01:05|06:01|23:31;Küçükçekmece|06:19|01:02|06:03|23:33;Florya|06:16|00:59|06:06|23:36;" +
        "Florya Akvaryum|06:14|00:57|06:08|23:38;Yeşilköy|06:11|00:54|06:11|23:41;Yeşilyurt|06:09|00:52|06:13|23:43;Ataköy|06:06|00:49|06:02|23:46;" +
        "Bakırköy|06:04|00:47|06:05|23:49;Yenimahalle|06:02|00:45|06:07|23:51;Zeytinburnu|06:05|00:42|06:01|23:54;Kazlıçeşme|06:03|00:40|06:03|23:56;" +
        "Yenikapı|05:59|00:36|06:00|00:00;Sirkeci|06:03|00:33|06:03|00:03;Üsküdar|05:59|00:29|06:00|00:07;Ayrılık Çeşmesi|06:03|00:25|06:04|00:11;" +
        "Söğütlüçeşme|06:00|00:22|06:00|00:14;Feneryolu|06:04|00:19|06:02|00:16;Göztepe|06:02|00:17|06:04|00:18;Erenköy|06:00|00:15|06:06|00:20;" +
        "Suadiye|06:05|00:12|06:01|00:23;Bostancı|06:03|00:10|06:03|00:25;Küçükyalı|06:00|00:07|06:06|00:28;İdealtepe|06:06|00:05|06:00|00:30;" +
        "Süreyya Plajı|06:04|00:03|06:02|00:32;Maltepe|06:02|00:01|06:04|00:34;Cevizli|06:06|23:58|06:00|00:37;Atalar|06:04|23:56|06:04|00:39;" +
        "Başak|06:02|23:54|06:04|00:41;Kartal|06:00|23:52|06:06|00:43;Yunus|06:05|23:49|06:02|00:46;Pendik|06:02|23:46|06:05|00:49;" +
        "Kaynarca|06:14|23:43|06:08|00:52;Tersane|06:12|23:41|06:10|00:54;Güzelyalı|06:10|23:39|06:12|00:56;Aydıntepe|06:08|23:37|06:14|00:58;" +
        "İçmeler|06:06|23:35|06:16|01:00;Tuzla|06:03|23:32|06:19|01:03;Çayırova|06:13|23:28|06:22|01:06;Fatih|06:11|23:26|06:25|01:09;" +
        "Osmangazi|06:09|23:24|06:27|01:11;Darıca|06:07|23:22|06:29|01:13;Gebze|06:05|23:20|--:--|--:--"
    /** One station: minutes of the day (past midnight they go on over 1440), -1 where no train goes that way. */
    class Stn(val name: String, val h0: Int, val h1: Int, val g0: Int, val g1: Int)
    /** A train: when, and whether it goes only as far as [end] (null: the whole way). */
    class Train(val at: Int, val end: String?)

    private fun min(s: String, late: Boolean): Int { val p = s.split(':').mapNotNull { it.trim().toIntOrNull() }; return if (p.size != 2) -1 else (p[0] * 60 + p[1]).let { if (late && it < 240) it + 1440 else it } }
    private fun row(n: String, a: String, b: String, c: String, d: String) = Stn(n, min(a, false), min(b, true), min(c, false), min(d, true))
    @Volatile var rows: List<Stn> = BUILT_IN.split(';').map { it.split('|').let { q -> row(q[0], q[1], q[2], q[3], q[4]) } }
        private set
    private val ATAKOY = 7; private val ZEYTINBURNU = 10; private val PENDIK = 31

    /** The trains of one service day (it ends past midnight) at station [i]; [night]: the day is a Friday or a Saturday. */
    fun day(i: Int, toGebze: Boolean, night: Boolean): List<Train> {
        val r = rows.getOrNull(i) ?: return emptyList(); val first = if (toGebze) r.g0 else r.h0; val last = if (toGebze) r.g1 else r.h1
        if (first < 0 || last < 0) return emptyList()
        val out = ArrayList<Train>()
        // the whole way: every 15 minutes back from the last one, before which one is left out
        var t = last; while (t >= first - 3) { if (t != last - 15) out += Train(t, null); t -= 15 }
        // from Ataköy to Pendik one more between each two; it goes no farther than those (in the evening to Zeytinburnu, for those that leave Pendik after 20:50)
        if (i in ATAKOY..PENDIK && i != (if (toGebze) PENDIK else ATAKOY)) {
            val pendik = rows[PENDIK].h1 - last
            var s = last - 37; while (s >= first - 3) { val short = !toGebze && s + pendik > 20 * 60 + 50
                if (!short || i > ZEYTINBURNU) out += Train(s, rows[if (toGebze) PENDIK else if (short) ZEYTINBURNU else ATAKOY].name); s -= 15 } }
        // the first one at the page's own minute (its first trains stop a little shorter or longer on the way)
        out.sortBy { it.at }; if (out.isNotEmpty() && out[0].at - first in -3..3) out[0] = Train(first, out[0].end)
        if (night) for (k in 1..4) out += Train(last + 30 * k, null)
        return out.sortedBy { it.at }
    }

    /** What time it is there: minutes since the service day began at midnight, and whether its night has the extra trains (before four it is still the day before). */
    class Now(val minute: Int, val night: Boolean, val nightNext: Boolean)
    fun now(): Now { val c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")); val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE); val early = m < 240; val d = c.get(Calendar.DAY_OF_WEEK).let { if (early) (it + 5) % 7 + 1 else it }
        fun late(w: Int): Boolean { return w == Calendar.FRIDAY || w == Calendar.SATURDAY }
        return Now(if (early) m + 1440 else m, late(d), late(d % 7 + 1)) }
    /** The next [n] trains, tomorrow's first ones when today's are gone; their minutes count from the same midnight as [Now.minute]. */
    fun next(i: Int, toGebze: Boolean, n: Int, now: Now = now()): List<Train> { val a = day(i, toGebze, now.night).filter { it.at >= now.minute }; return if (a.size >= n) a.take(n) else (a + day(i, toGebze, now.nightNext).map { Train(it.at + 1440, it.end) }).take(n) }
    fun hm(m: Int) = "%02d:%02d".format(Locale.US, m / 60 % 24, m % 60)

    private fun norm(s: String) = s.lowercase(Locale("tr", "TR")).replace(Regex("\\b(marmaray|istasyonu|istasyon|durağı|tren|garı|station)\\b"), "").replace(Regex("[^\\p{L}]"), "").let { if (it == "akvaryum") "floryaakvaryum" else it }
    /** Which station of the line a chosen place is, or -1. */
    fun of(p: Place): Int { val l = IstRail.marmarayStops; if (l.size != rows.size) return -1; val k = l.indices.minByOrNull { MapNav.meters(p.lat, p.lon, l[it].lat, l[it].lon) } ?: return -1; val d = MapNav.meters(p.lat, p.lon, l[k].lat, l[k].lon)
        if (d > 700) return -1
        return if (norm(p.name) == norm(l[k].name) || (p.name + " " + p.detail).contains("Marmaray", true)) k else -1 }
    fun nearest(lat: Double, lon: Double): Int = IstRail.marmarayStops.let { l -> l.indices.minByOrNull { MapNav.meters(lat, lon, l[it].lat, l[it].lon) } ?: 0 }

    // ---------------------------------------------------------------- the page itself, once a week
    @Volatile private var asked = false
    private val LINE = Regex("\"([^\"]+)\":\\s*\\{\\s*h_ilk:\\s*\"([^\"]*)\",\\s*h_hi:\\s*\"([^\"]*)\",\\s*h_hs:\\s*\"[^\"]*\",\\s*g_ilk:\\s*\"([^\"]*)\",\\s*g_hi:\\s*\"([^\"]*)\"")
    /** The stations of the page's own table, in our order; null when it is not all there. */
    fun parse(page: String): List<Stn>? { val got = LINE.findAll(page).associate { m -> norm(m.groupValues[1]) to m.groupValues }
        val l = rows.map { r -> val g = got[norm(r.name)] ?: return null; row(r.name, g[2], g[3], g[4], g[5]) }
        return l.takeIf { a -> a.indices.all { i -> (i == 0 || a[i].h0 in 300..480 && a[i].h1 in 1300..1560) && (i == a.lastIndex || a[i].g0 in 300..480 && a[i].g1 in 1300..1560) } } }
    suspend fun refresh(c: Context) = withContext(Dispatchers.IO) {
        if (asked) return@withContext; asked = true
        val f = File(c.filesDir, "rail/marmaray.txt")
        runCatching { if (f.exists()) parse(f.readText())?.let { rows = it } }
        if (f.exists() && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) return@withContext
        runCatching {
            val con = URL("https://marmaray.istanbul/marmaray-saatleri/").openConnection() as HttpURLConnection
            try { con.connectTimeout = 10000; con.readTimeout = 20000; con.setRequestProperty("User-Agent", "Mozilla/5.0")
                if (con.responseCode == 200) { val page = con.inputStream.use { it.bufferedReader().readText() }; parse(page)?.let { l -> rows = l; f.parentFile?.mkdirs(); f.writeText(LINE.findAll(page).joinToString("\n") { it.value }) } }
            } finally { con.disconnect() }
        }
        Unit
    }

    // ---------------------------------------------------------------- on the screen
    private val BLUE = Color(0xFF2B6CB0)

    /** The clock beside the share button of a station: the whole day's trains. Nothing for any other place. */
    @Composable
    fun Clock(p: Place, ink: Color) { val i = remember(p) { of(p) }; if (i < 0) return; Button(i, ink) }
    @Composable
    fun Button(i: Int, ink: Color) { var open by remember(i) { mutableStateOf(false) }
        Box(Modifier.size(36.dp).clickable { open = true }, contentAlignment = Alignment.Center) { PIcon("clock", ink, 20.dp) }
        if (open) Day(i) { open = false } }

    /** The next trains of a station, both ways, by the phone's clock. */
    @Composable
    fun Next(p: Place, ink: Color) { val i = remember(p) { of(p) }; if (i < 0) return; val c = LocalContext.current
        var t by remember(p) { mutableStateOf(now()) }; LaunchedEffect(Unit) { refresh(c) }; LaunchedEffect(p) { while (true) { t = now(); delay(5_000) } }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (g in listOf(true, false)) { val l = next(i, g, 4, t); if (l.isEmpty()) continue
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(BLUE)); Text(tr("To ", "") + (if (g) "Gebze" else "Halkalı") + tr("", " yönü"), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp)) }
                    for (x in l) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { val m = x.at - t.minute
                        Text(hm(x.at), color = ink, fontSize = 14.sp, modifier = Modifier.width(54.dp))
                        Text(x.end?.let { "→ $it" }.orEmpty(), color = ink.copy(alpha = .65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(if (m <= 0) tr("now", "şimdi") else if (m < 60) tr("$m min", "$m dk") else tr("${m / 60} h ${m % 60} min", "${m / 60} sa ${m % 60} dk"), color = if (x === l[0]) BLUE else ink.copy(alpha = .8f), fontSize = 13.sp, fontWeight = if (x === l[0]) FontWeight.SemiBold else FontWeight.Normal) } } } } }

    /** The day's trains hour by hour, one way at a time; the arrows go along the line. */
    @Composable
    private fun Day(start: Int, close: () -> Unit) { var i by remember { mutableIntStateOf(start) }; var east by remember { mutableStateOf(start < rows.lastIndex) }; val c = LocalContext.current
        var t by remember { mutableStateOf(now()) }; LaunchedEffect(Unit) { refresh(c) }; LaunchedEffect(Unit) { while (true) { t = now(); delay(5_000) } }
        // at either end there is one way only
        val g = if (i == 0) true else if (i == rows.lastIndex) false else east
        val l = remember(i, g, t.night, rows) { day(i, g, t.night) }; val coming = l.firstOrNull { it.at >= t.minute }
        WinAlert(onDismissRequest = close, title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clickable { if (i > 0) i-- }, contentAlignment = Alignment.Center) { PIcon("back", if (i > 0) T.text else T.sub.copy(alpha = .4f), 18.dp) }
                Text(rows[i].name, color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clickable { if (i < rows.lastIndex) i++ }, contentAlignment = Alignment.Center) { PIcon("forward", if (i < rows.lastIndex) T.text else T.sub.copy(alpha = .4f), 18.dp) } }
        }, text = {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (w in listOf(false, true)) if (if (w) i < rows.lastIndex else i > 0)
                    PChip(w == g, (if (w) "Gebze" else "Halkalı") + tr("", " yönü")) { east = w } }
                Column(Modifier.padding(top = 8.dp).heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    for ((h, some) in l.groupBy { it.at / 60 }) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("%02d".format(Locale.US, h % 24), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                        // four trains to a row: an hour of the middle part has eight
                        Column(Modifier.weight(1f)) { for (part in some.chunked(4)) Row { for (x in part) { val on = x === coming; val gone = x.at < t.minute
                            Text("%02d".format(Locale.US, x.at % 60) + (if (x.end != null) "*" else ""), color = if (on) Color.White else if (gone) T.sub.copy(alpha = .5f) else T.text, fontSize = 15.sp, textAlign = TextAlign.Center,
                                modifier = Modifier.width(44.dp).clip(RoundedCornerShape(8.dp)).background(if (on) BLUE else Color.Transparent).padding(vertical = 3.dp)) } } } }
                    // where those marked with a star end
                    val ends = l.mapNotNull { it.end }.distinct(); if (ends.isNotEmpty()) Text("* → " + ends.joinToString(" / "), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    Text(tr("Calculated from the first and last trains", "İlk ve son trenlerden hesaplandı") + " · marmaray.istanbul", color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)) } }
        }, confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { close() } }) }
}
