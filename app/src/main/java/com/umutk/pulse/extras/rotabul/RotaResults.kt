package com.umutk.pulse.extras.rotabul

import android.Manifest
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PCheck
import com.umutk.pulse.PProgress
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.temporal.ChronoUnit
import java.util.Locale

internal class ResultState {
    val offers = mutableStateListOf<Offer>()
    val states = mutableStateMapOf<String, SrcState>()
    val combos = mutableStateListOf<Combo>()
    val tips = mutableStateListOf<Tip>()
    var smartMsg by mutableStateOf("")
    var smartRunning by mutableStateOf(false)
    var verifying by mutableStateOf<Combo?>(null)
    var done by mutableStateOf(false)
    var started = false
    var extras = false
    fun add(q: Query, list: List<Offer>) {
        val have = offers.mapTo(HashSet()) { okey(it) }
        list.forEach { if (have.add(okey(it))) offers.add(it) }
        list.minOfOrNull { it.price }?.let { Store.record(q, it) }
    }
}

/** The searches go on while other pages are open. */
internal object AppScope { val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main) }

internal object ResultCache {
    /** The searches of this run, the last ones used at the end. */
    val map = LinkedHashMap<String, ResultState>(16, .75f, true)
    fun get(q: Query): ResultState {
        val st = map.getOrPut(q.searchKey()) { ResultState() }
        if (map.size > 24) map.keys.toList().take(map.size - 24).forEach { k -> if (map[k]?.done == true) map.remove(k) }
        return st
    }
}

/** Starts (once) the search of [q] in every source; it survives navigation. */
internal fun runSearch(ctx: Context, q: Query): ResultState {
    val st = ResultCache.get(q)
    if (st.started) return st
    st.started = true
    val app = ctx.applicationContext
    AppScope.scope.launch {
        // whatever still loads after this long will not come: the search ends with what there is
        try { withTimeoutOrNull(Store.settings.timeout * 1000L + 16_000) { Engine.search(app, q, onOffers = { st.add(q, it) }, onState = { id, s -> st.states[id] = s }) } } catch (_: Exception) {}
        st.states.filterValues { it.state <= 1 }.keys.forEach { st.states[it] = SrcState(3) }
        st.done = true
        Store.save()
    }
    return st
}

/** The tips and the separate-ticket chains of a search whose page was opened. */
private fun runExtras(ctx: Context, q: Query, st: ResultState) {
    if (st.extras) return
    st.extras = true
    val app = ctx.applicationContext
    AppScope.scope.launch { st.tips.addAll(runCatching { Suggest.build(app, q) }.getOrDefault(emptyList())) }
    if (q.mode == Mode.FLIGHT && q.smart && q.maxStops > 0 && q.ret.isEmpty()) {
        st.smartRunning = true
        AppScope.scope.launch {
            st.combos.addAll(runCatching { Smart.find(q) { m -> st.smartMsg = m } }.getOrDefault(emptyList()))
            st.smartRunning = false
        }
    }
}

internal fun okey(o: Offer) = "${o.src}|${o.price}|${o.dep}|${o.arr}|${o.title}|${o.sub}"
private fun hourOf(o: Offer): Int = o.dep.substringBefore(':').toIntOrNull()?.takeIf { it in 0..23 } ?: -1
private fun two(n: Int) = String.format(Locale.US, "%02d", n)

@Composable
internal fun ResultsScreen(q: Query, run: Int) {
    val ctx = LocalContext.current
    val st = remember { runSearch(ctx, q) }
    var sort by rememberSaveable { mutableIntStateOf(0) } // 0 price, 1 early first, 2 with fees, 3 late first
    var hourF by rememberSaveable { mutableIntStateOf(-1) }
    var airF by rememberSaveable { mutableStateOf<String?>(null) }
    var stopF by rememberSaveable { mutableIntStateOf(-1) }
    var srcF by rememberSaveable { mutableStateOf<String?>(null) }
    var alarm by rememberSaveable { mutableStateOf(false) }
    var mapView by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { runExtras(ctx, q, st); Rail.warm(ctx) }
    LaunchedEffect(Rail.reads) { val l = Rail.offers(q); if (l.isNotEmpty()) { st.offers.removeAll { it.src == "tcdd" }; st.offers.addAll(l); st.states["tcdd"] = SrcState(2, l.size, l.minOf { it.price }) } }
    fun open(o: Offer) = Nav.go(Screen.OfferS(o, q))
    fun retry(id: String) {
        val src = Sources.byId(id)
        // the direct APIs have no page to load again: the whole search is run once more
        if (src == null || src.parser < 0 || st.states[id]?.state == 1) return
        val app = ctx.applicationContext
        st.states[id] = SrcState(1)
        AppScope.scope.launch {
            val r = runCatching { Engine.scrapeSource(app, src, q) }.getOrDefault(emptyList())
            st.add(q, r)
            st.states[id] = SrcState(if (r.isEmpty()) 3 else 2, r.size, r.minOfOrNull { it.price } ?: 0.0)
        }
    }

    val merged = remember(st.offers.size, srcF) { Fast.merge(st.offers.filter { srcF == null || it.src == srcF }) }
    val also = merged.associate { okey(it.first) to it.second }
    val shown = merged.map { it.first }
        .filter { stopF < 0 || it.stops == stopF || (stopF == 2 && it.stops >= 2) }
        .filter { hourF < 0 || hourOf(it) == hourF }
        .filter { airF == null || it.title == airF }
        .let { l -> when (sort) { 1 -> l.sortedBy { it.dep.ifEmpty { "99" } }; 3 -> l.sortedByDescending { it.dep }; 2 -> l.sortedBy { it.total }; else -> l.sortedBy { it.price } } }
    val airlines = st.offers.map { it.title }.filter { it.isNotEmpty() && it != "—" }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(12)
    val best = st.offers.filter { !it.cached }.ifEmpty { st.offers }.minByOrNull { it.total }
    val loading = st.states.values.count { it.state <= 1 }
    val total = st.states.size
    val hotel = q.mode == Mode.HOTEL
    val who = if (hotel) tr("${q.adults} guests", "${q.adults} kişi") else tr("${q.adults} travellers", "${q.adults} yolcu")
    val days = if (hotel) "${longDate(q.date)} – ${longDate(q.ret)}" else longDate(q.date) + if (q.ret.isNotEmpty()) " ⇄ ${longDate(q.ret)}" else ""

    RPage(if (hotel) q.toName else "${q.fromName} → ${q.toName}", "$days · $who", actions = {
        if (hotel) RIconBtn(if (mapView) "list" else "map", if (mapView) tr("List", "Liste") else tr("Map", "Harita")) { mapView = !mapView }
        RIconBtn(if (Store.isFav(q)) "starOn" else "star", tr("Save the route", "Rotayı kaydet")) { Store.toggleFav(q) }
        RIconBtn("notifications", tr("Price alarm", "Fiyat alarmı")) { alarm = true }
        RIconBtn("refresh", tr("Refresh", "Yenile")) { ResultCache.map.remove(q.searchKey()); Nav.back(); Nav.go(Screen.Results(q, run + 1)) }
    }) {
        AnimatedVisibility(loading > 0) { PProgress(if (total == 0) 0f else (total - loading).toFloat() / total, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) }
        if (mapView && hotel) HotelMap(st.offers.toList(), q, Modifier.weight(1f).fillMaxWidth()) { open(it) }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "best") {
                RCard(onClick = best?.let { b -> { open(b) } }) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Tx(tr("Cheapest", "En ucuz"), size = 12, color = T.sub)
                        if (best == null && !st.done) SearchingAnim(q.mode, total - loading, total)
                        else Tx(if (best == null) tr("No results", "Sonuç yok") else money(best.total), size = 34, bold = true)
                        if (best != null) Tx("${best.srcName} · ${best.title}", color = T.sub, lines = 1)
                        if (best != null && best.fee > 0) Tx(tr("ticket ${money(best.price)} + fee ${money(best.fee)}", "bilet ${money(best.price)} + ücret ${money(best.fee)}"), size = 12, color = T.sub)
                        if (best != null && best.cached) Tx(tr("Saved price, not live", "Kayıtlı fiyat, canlı değil"), size = 12, color = bad())
                    }
                }
            }
            if (hotel && st.offers.isNotEmpty()) item(key = "minimap") {
                Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(if (T.material) 18.dp else T.radius))) {
                    HotelMap(st.offers.toList(), q, Modifier.fillMaxSize(), compact = true) { open(it) }
                    Box(Modifier.align(Alignment.BottomEnd).padding(10.dp)) { MapBtn("full", tr("Full screen map", "Tam ekran harita")) { mapView = true } }
                }
            }
            item(key = "srcs") { SourceRow(st, srcF, { retry(it) }) { srcF = if (srcF == it) null else it } }
            if (st.tips.isNotEmpty()) item(key = "tips") { TipsCard(st.tips) }
            if (!hotel && st.offers.any { it.dep.isNotEmpty() }) item(key = "hours") { HourStrip(st.offers, hourF) { hourF = if (hourF == it) -1 else it } }
            if (q.mode == Mode.FLIGHT && (st.smartRunning || st.combos.isNotEmpty())) item(key = "smart") {
                SmartCard(st, q) { c ->
                    st.verifying = c
                    val app = ctx.applicationContext
                    AppScope.scope.launch {
                        val v = runCatching { Smart.verify(app, c, q) }.getOrNull()
                        val i = st.combos.indexOf(c)
                        if (i >= 0) { if (v != null) st.combos[i] = v else st.combos.removeAt(i) }
                        if (v == null) Toast.makeText(app, tr("The live times do not fit", "Canlı saatler uymuyor"), Toast.LENGTH_SHORT).show()
                        st.verifying = null
                    }
                }
            }
            item(key = "filters") {
                Column {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { RChip(tr("Price", "Fiyat"), "money", sort == 0) { sort = 0 } }
                        item { RChip(tr("With fees", "Ücretlerle"), "calc", sort == 2) { sort = 2 } }
                        if (!hotel) item { RChip(tr("Early first", "Erken → geç"), "clock", sort == 1) { sort = 1 } }
                        if (!hotel) item { RChip(tr("Late first", "Geç → erken"), "history", sort == 3) { sort = 3 } }
                        if (q.mode == Mode.FLIGHT) items(3) { n -> RChip(when (n) { 0 -> tr("Direct", "Direkt"); 1 -> tr("1 stop", "1 aktarma"); else -> "2+" }, null, stopF == n) { stopF = if (stopF == n) -1 else n } }
                    }
                    if (airlines.size > 1 && !hotel) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(airlines, key = { it }) { a -> RChip(a, modeIcon(q.mode), airF == a) { airF = if (airF == a) null else a } } }
                    Tx(tr("${shown.size} results", "${shown.size} sonuç"), Modifier.padding(start = 4.dp, top = 4.dp), size = 12, color = T.sub)
                }
            }
            if (shown.isEmpty() && !st.done) items(4, key = { "sk$it" }) { SkeletonCard() }
            if (shown.isEmpty() && st.done) item(key = "none") { REmpty("nosearch", tr("Nothing found", "Sonuç bulunamadı")) }
            if (sort == 1 || sort == 3) shown.groupBy { hourOf(it) }.forEach { (h, list) ->
                item(key = "h$h") { Tx(if (h < 0) tr("Time unknown", "Saat bilinmiyor") else "${two(h)}:00 – ${two(h)}:59", Modifier.animateItem().padding(start = 6.dp, top = 6.dp), size = 13, color = T.sub, bold = true) }
                items(list, key = { okey(it) }) { o -> OfferCard(o, q, also[okey(o)] ?: 0, Modifier.animateItem()) { open(o) } }
            } else items(shown, key = { okey(it) }) { o -> OfferCard(o, q, also[okey(o)] ?: 0, Modifier.animateItem()) { open(o) } }
            val rail = if (Store.sourceOn["tcdd"] != false) Rail.link(q) else null
            if (rail != null) item(key = "rail") { RailRow(q, rail) }
        }
    }
    if (alarm) AlarmDialog(q, best?.price ?: 0.0) { alarm = false }
}

/** The trains between the two towns, on TCDD's own page; the cheapest seen there before stands beside it with its day. */
@Composable
private fun RailRow(q: Query, link: String) {
    val last = Rail.last(q)
    RCard(onClick = { Nav.web(link, "TCDD") }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RIcon("train", T.text, 24.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Tx(tr("TCDD trains", "TCDD trenleri"), size = 15, bold = true, lines = 1)
                Tx(listOf(longDate(q.date), if (last != null) tr("price of ${last.day}", "${last.day} fiyatı") else "").filter { it.isNotEmpty() }.joinToString(" · "), size = 12, color = T.sub, lines = 1)
            }
            if (last != null) Tx(money(last.price), size = 18, bold = true) else RIcon("openNew", T.sub, 18.dp)
        }
    }
}

private fun srcName(id: String): String = Sources.byId(id)?.name ?: when (id) {
    "avs-cal" -> tr("Aviasales cache", "Aviasales önbellek"); "pgs-api" -> tr("Pegasus calendar", "Pegasus takvim"); "gf-http" -> tr("Google Flights direct", "Google Flights direkt")
    "kk" -> "Kamil Koç"; "tp" -> "Travelpayouts"; "serp" -> "Google API"; "serph" -> "Google Hotels API"; else -> id
}

@Composable
private fun SourceRow(st: ResultState, sel: String?, onRetry: (String) -> Unit, onSel: (String) -> Unit) {
    val ids = st.states.filter { it.value.state != 4 }.keys.sortedWith(compareBy({ st.states[it]?.state == 3 }, { it }))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(ids, key = { it }) { id ->
            val s = st.states[id] ?: SrcState()
            RChip(if (s.state == 2 && s.min > 0) "${srcName(id)} · ${money(s.min)}" else srcName(id), if (s.state == 2) "check" else "retry", sel == id, busy = s.state <= 1, modifier = Modifier.animateItem()) { if (s.state == 3) onRetry(id) else onSel(id) }
        }
    }
}

@Composable
private fun SmartCard(st: ResultState, q: Query, onVerify: (Combo) -> Unit) {
    var open by rememberSaveable { mutableStateOf(true) }
    val rot by animateFloatAsState(if (open) 90f else 0f, label = "o")
    val tone = if (T.id == "amoled") T.text.copy(alpha = .08f) else T.text.copy(alpha = .05f)
    RCard(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            RIcon("split", T.text, 24.dp)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Tx(tr("Smart separate tickets", "Akıllı ayrı bilet"), size = 15, bold = true)
                Tx(if (st.smartRunning) st.smartMsg.ifEmpty { tr("Checking the connections…", "Aktarma noktaları taranıyor…") } else tr("${st.combos.size} combinations · you change planes yourself", "${st.combos.size} kombinasyon · kendi aktarman"), size = 12, color = T.sub)
            }
            if (st.smartRunning) RSpin(18.dp)
            Box(Modifier.padding(start = 8.dp).rotate(rot)) { RIcon("chevronRight", T.sub, 18.dp) }
        }
        if (open) {
            st.combos.forEachIndexed { i, c ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(T.line))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Tx("via ${c.via}", bold = true, lines = 1)
                        if (c.save > 0) Tx(tr("${money(c.save)} cheaper than direct", "Direkte göre ${money(c.save)} ucuz"), size = 12, color = good())
                        else if (c.direct != null) Tx(tr("Direct ${money(c.direct)}", "Direkt ${money(c.direct)}"), size = 12, color = T.sub)
                    }
                    Tx(money(c.total), size = 20, bold = true)
                }
                c.legs.forEach { l ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.material) 12.dp else T.radius.coerceAtMost(4.dp))).background(tone).clickable {
                        startLeg(q.copy(from = l.from, to = l.to, fromName = Places.get(l.from)?.city ?: l.from, toName = Places.get(l.to)?.city ?: l.to, date = l.date, ret = "", maxStops = 0, smart = false))
                    }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RIcon("plane", T.text, 16.dp)
                        Tx("${l.from} → ${l.to}", Modifier.padding(horizontal = 8.dp), bold = true)
                        Tx(listOf(short(l.date), if (l.dep.isNotEmpty()) "${l.dep}–${l.arr}" else "", l.airline).filter { it.isNotEmpty() }.joinToString(" · "), Modifier.weight(1f), size = 12, color = T.sub, lines = 1)
                        Tx(money(l.price), bold = true)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (c.verified) { RIcon("verified", good(), 16.dp); Tx(tr("Times fit · at least ${mctText()} between flights", "Saatler uygun · en az ${mctText()} aktarma"), Modifier.padding(start = 6.dp), size = 12, color = good()) }
                    else if (st.verifying == c) { RSpin(16.dp); Tx(tr("Checking the live times…", "Canlı saatler kontrol ediliyor…"), Modifier.padding(start = 8.dp), size = 12) }
                    else RChip(tr("Check live price and times", "Canlı fiyat + saat doğrula"), "clock") { if (st.verifying == null) onVerify(c) }
                }
            }
            Tx(tr("Separate tickets: delays and baggage are at your own risk. Check the visa and transit rules.", "Ayrı biletlerde rötar ve bagaj senin sorumluluğunda. Vize ve transit kurallarını kontrol et."), size = 12, color = T.sub)
        }
    }
}
private fun startLeg(q: Query) = Nav.go(Screen.Results(q))
internal fun mctText(): String { val m = Store.settings.mct; return if (m % 60 == 0) tr("${m / 60} h", "${m / 60} sa") else tr("${m / 60} h ${m % 60} min", "${m / 60} sa ${m % 60} dk") }

@Composable
private fun LegLine(dep: String, arr: String, fa: String, ta: String, dur: String, stops: Int) = Row(verticalAlignment = Alignment.CenterVertically) {
    Tx(dep, size = 16, bold = true)
    if (fa.isNotEmpty()) Tx(" $fa", size = 11, color = T.sub)
    if (arr.isNotEmpty()) {
        Box(Modifier.padding(horizontal = 5.dp)) { RIcon("arrowRight", T.sub, 16.dp) }
        Tx(arr, size = 16, bold = true)
        if (ta.isNotEmpty()) Tx(" $ta", size = 11, color = T.sub)
    } else Tx("  " + tr("departure", "kalkış"), size = 11, color = T.sub)
    Tx(listOfNotNull(dur.ifEmpty { null }, when (stops) { 0 -> tr("direct", "direkt"); -1 -> null; 1 -> tr("1 stop", "1 aktarma"); else -> tr("$stops stops", "$stops aktarma") }).joinToString(" · "),
        Modifier.padding(start = 8.dp), size = 12, color = if (stops == 0) good() else T.sub, lines = 1)
}

@Composable
private fun OfferCard(o: Offer, q: Query, also: Int, modifier: Modifier, onClick: () -> Unit) {
    RCard(modifier, onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (o.img.isNotEmpty()) NetImage(o.img, Modifier.size(64.dp).clip(RoundedCornerShape(if (T.material) 14.dp else T.radius.coerceAtMost(4.dp)))) { RIcon(modeIcon(q.mode), T.sub, 24.dp) }
            else RMark { Tx(o.title.take(1).uppercase(), size = 16, bold = true) }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Tx(o.title, size = 15, bold = true, lines = 1)
                if (o.sub.isNotEmpty()) Tx(o.sub, size = 12, color = T.sub, lines = 2)
            }
            Column(horizontalAlignment = Alignment.End) { Tx(money(o.total), size = 20, bold = true); Tx(o.srcName, size = 11, color = T.sub, lines = 1) }
        }
        if (o.dep.isNotEmpty()) {
            LegLine(o.dep, o.arr, o.fa, o.ta, o.dur, o.stops)
            if (o.dep2.isNotEmpty()) LegLine(o.dep2, o.arr2, o.ta, o.fa, o.dur2, o.stops2)
        }
        val extra = listOfNotNull(o.bag.ifEmpty { null }?.let { bagText(it) }, if (o.fee > 0) tr("${money(o.fee)} fee included", "${money(o.fee)} ücret dahil") else null, if (o.cached) tr("not live", "canlı değil") else null, if (also > 0) tr("+$also more sellers", "+$also satıcı daha") else null)
        if (extra.isNotEmpty()) Tx(extra.joinToString(" · "), size = 11, color = T.sub)
    }
}

private fun sameTrip(a: Offer, b: Offer): Boolean =
    a.dep.isNotEmpty() && a.dep == b.dep && a.arr == b.arr && a.dep2 == b.dep2 && (a.title.equals(b.title, true) || a.title.contains(b.title, true) || b.title.contains(a.title, true))

/** One offer: its times, what it costs in all, the same trip on the other sites, and the way to buy it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OfferScreen(o: Offer, q: Query) {
    val ctx = LocalContext.current
    val same = ResultCache.get(q).offers.filter { it.src != o.src && sameTrip(o, it) }.sortedBy { it.total }.distinctBy { it.src }
    val cheapest = (same + o).minByOrNull { it.total } ?: o
    val st = Store.settings
    val hotel = q.mode == Mode.HOTEL
    var alarm by rememberSaveable { mutableStateOf(false) }
    RPage(o.title, o.srcName, actions = {
        RIconBtn("notifications", tr("Price alarm", "Fiyat alarmı")) { alarm = true }
        RIconBtn("saveAdd", tr("Save to my tickets", "Biletlerime kaydet")) {
            Store.tickets.add(0, Ticket(kind = q.mode, company = o.title, date = q.date, time = o.dep, from = if (hotel) "" else o.fa.ifEmpty { q.fromName }, to = if (hotel) q.toName else o.ta.ifEmpty { q.toName },
                note = "${o.srcName} ${money(o.total)} — " + tr("draft", "taslak")))
            Store.saveVault(); Toast.makeText(ctx, tr("Added to my tickets", "Biletlerime eklendi"), Toast.LENGTH_SHORT).show()
        }
    }) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (o.img.isNotEmpty()) NetImage(o.img, Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(if (T.material) 18.dp else T.radius))) { RIcon(modeIcon(q.mode), T.sub, 40.dp) }
                    else RMark(56.dp) { RIcon(modeIcon(q.mode), T.text, 28.dp) }
                    if (o.sub.isNotEmpty()) Tx(o.sub, Modifier.padding(top = 8.dp), color = T.sub, center = true)
                    Tx(money(o.total), Modifier.padding(top = 4.dp), size = 34, bold = true)
                    val nights = if (hotel) parseDate(q.ret)?.let { ChronoUnit.DAYS.between(parseDate(q.date), it) } else null
                    Tx((if (hotel) tr("${q.adults} guests", "${q.adults} kişi") else tr("${q.adults} travellers", "${q.adults} yolcu")) + if (nights != null) tr(" · $nights nights", " · $nights gece") else "", size = 12, color = T.sub)
                }
            }
            if (o.dep.isNotEmpty()) item {
                RSection(tr("Trip", "Yolculuk"))
                RCard {
                    val fl = q.mode == Mode.FLIGHT
                    Tx((if (q.ret.isNotEmpty()) tr("Outbound", "Gidiş") else tr("Departure", "Sefer")) + " · ${longDate(q.date)}", size = 12, color = T.sub)
                    LegLine(o.dep, o.arr, o.fa.ifEmpty { if (fl) q.from else "" }, o.ta.ifEmpty { if (fl) q.to else "" }, o.dur, o.stops)
                    if (o.dep2.isNotEmpty()) {
                        Tx(tr("Return", "Dönüş") + " · ${longDate(q.ret)}", size = 12, color = T.sub)
                        LegLine(o.dep2, o.arr2, o.ta.ifEmpty { if (fl) q.to else "" }, o.fa.ifEmpty { if (fl) q.from else "" }, o.dur2, o.stops2)
                    }
                }
            }
            item {
                RSection(tr("Price", "Fiyat"))
                RCard {
                    PriceRow(tr("Ticket", "Bilet"), o.price)
                    if (o.fee > 0) PriceRow(tr("Service fee / commission", "Hizmet bedeli / komisyon"), o.fee)
                    if (q.adults > 1) PriceRow(tr("Per person", "Kişi başı"), o.total / q.adults)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
                    PriceRow(tr("Total", "Toplam"), o.total, true)
                    if (q.mode == Mode.FLIGHT) {
                        val warn = st.bag > 0 && o.bag == BAG_CABIN
                        Tx(if (warn) tr("Cabin bag only; ${BAGS[st.bag]} costs extra", "Sadece kabin; ${BAGS[st.bag]} bagaj ek ücretli")
                            else tr("Baggage: ${if (o.bag.isEmpty()) "shown on the site" else bagText(o.bag)}", "Bagaj: ${if (o.bag.isEmpty()) "sitede belirtilecek" else bagText(o.bag)}"), size = 12, color = if (warn) bad() else T.sub)
                    }
                    if (o.cached) Tx(tr("Saved price: it can differ when you buy", "Kayıtlı fiyat: satın alırken değişebilir"), size = 12, color = bad())
                }
            }
            if (same.isNotEmpty()) item {
                RSection(tr("The same trip on other sites", "Aynı yolculuk diğer sitelerde"))
                RCard {
                    (listOf(o) + same).sortedBy { it.total }.forEach { x ->
                        val win = x == cheapest
                        Row(Modifier.fillMaxWidth().clickable { Nav.web(x.url, x.srcName) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RIcon(if (win) "verified" else "shop", if (win) good() else T.sub, 18.dp)
                            Tx(x.srcName, Modifier.weight(1f).padding(horizontal = 10.dp), bold = x == o)
                            Tx(money(x.total), color = if (win) good() else T.text, bold = true)
                        }
                    }
                    if (cheapest != o) Tx(tr("${cheapest.srcName} is ${money(o.total - cheapest.total)} cheaper", "${cheapest.srcName} ${money(o.total - cheapest.total)} daha ucuz"), size = 12, color = good())
                }
            }
            if (!hotel) item {
                RSection(tr("Your choices", "Tercihlerin"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val set = { Nav.go(Screen.SettingsS) }
                    if (q.mode == Mode.FLIGHT) {
                        RChip(SEATS[st.seat], "seat", onClick = set); RChip(MEALS[st.meal], "food", onClick = set); RChip(BAGS[st.bag], "luggage", onClick = set)
                    } else { RChip(BUS_SEATS[st.busSeat], "seat", onClick = set); RChip(if (q.gender == "K") tr("Woman", "Kadın yolcu") else tr("Man", "Erkek yolcu"), "person", onClick = set) }
                    Store.defaultPax()?.let { p -> RChip("${p.first} ${p.last}", "idcard") { Nav.go(Screen.Passengers) } }
                }
            }
        }
        RButton(tr("Buy", "Satın al") + " · ${cheapest.srcName} ${money(cheapest.total)}", Modifier.fillMaxWidth().padding(14.dp)) { Nav.web(cheapest.url, cheapest.srcName) }
    }
    if (alarm) AlarmDialog(q, ResultCache.get(q).offers.minOfOrNull { it.price } ?: o.price) { alarm = false }
}

@Composable
private fun PriceRow(label: String, v: Double, bold: Boolean = false) = Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
    Tx(label, Modifier.weight(1f), color = if (bold) T.text else T.sub, bold = bold); Tx(money(v), bold = bold)
}

@Composable
internal fun AlarmDialog(q: Query, current: Double, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var target by remember { mutableStateOf(if (current > 0) (current * 0.9).toInt().toString() else "") }
    var rise by remember { mutableStateOf(true) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDismiss() }
    RDialog(tr("Price alarm", "Fiyat alarmı"), tr("Set", "Kur"), {
        Store.alarms.add(Alarm(q = q, target = target.toDoubleOrNull() ?: 0.0, last = current, rise = rise, hist = if (current > 0) listOf(current) else emptyList()))
        Store.save(); AlarmJob.schedule(ctx)
        // the pop-up closes with the answer: its launcher lives as long as it does
        if (Build.VERSION.SDK_INT >= 33) runCatching { perm.launch(Manifest.permission.POST_NOTIFICATIONS) }.onFailure { onDismiss() } else onDismiss()
    }, onDismiss) {
        Tx(q.label(), color = rt().sub)
        if (current > 0) Tx(tr("Cheapest now: ${money(current)}", "Şu an en ucuz: ${money(current)}"), color = rt().sub)
        RField(target, tr("Target price (₺)", "Hedef fiyat (₺)"), "tag", KeyboardType.Number) { target = it.filter { c -> c.isDigit() }.take(9) }
        Row(Modifier.fillMaxWidth().clickable { rise = !rise }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { PCheck(rise, { rise = it }); Tx(tr("Also when it rises", "Yükselirse de bildir"), Modifier.padding(start = 10.dp)) }
        Tx(tr("Checked every ${Store.settings.alarmHours} hours", "Her ${Store.settings.alarmHours} saatte kontrol edilir"), size = 12, color = rt().sub)
    }
}

@Composable
private fun TipsCard(tips: List<Tip>) = RCard(Modifier.animateContentSize()) {
    Row(verticalAlignment = Alignment.CenterVertically) { RIcon("sparkle", T.text, 22.dp); Tx(tr("Suggestions", "Akıllı öneriler"), Modifier.padding(start = 10.dp), size = 15, bold = true) }
    tips.forEach { t ->
        Row(Modifier.fillMaxWidth().then(if (t.q != null) Modifier.clickable { Nav.go(Screen.Results(t.q)) } else Modifier).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RIcon(when (t.kind) { 0 -> "dateOk"; 1 -> "plane"; 2 -> "location"; else -> "bulb" }, if (t.q != null) good() else T.sub, 18.dp)
            Tx(t.text, Modifier.weight(1f).padding(horizontal = 10.dp))
            if (t.price > 0) Tx(money(t.price), color = good(), bold = true)
        }
    }
}

/** The cheapest price of every hour with a departure, as bars: the higher the bar, the better the price. */
@Composable
private fun HourStrip(offers: List<Offer>, sel: Int, onSel: (Int) -> Unit) {
    val byH = offers.filter { hourOf(it) >= 0 }.groupBy { hourOf(it) }.mapValues { e -> e.value.minOf { it.total } }
    if (byH.isEmpty()) return
    val mn = byH.values.minOrNull()!!; val mx = byH.values.maxOrNull()!!; val r = (mx - mn).takeIf { it > 0 } ?: 1.0
    Column {
        Tx(tr("Cheapest by hour", "Saat saat en ucuz"), Modifier.padding(start = 6.dp, bottom = 6.dp), size = 12, color = T.sub)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items((0..23).filter { byH.containsKey(it) }, key = { it }) { h ->
                val p = byH[h] ?: return@items
                val col = when { p <= mn + r * 0.33 -> good(); p >= mn + r * 0.66 -> bad(); else -> T.sub }
                val tall by animateFloatAsState((0.25 + 0.75 * (1 - (p - mn) / r)).toFloat(), label = "bar")
                Column(Modifier.width(52.dp).clip(RoundedCornerShape(if (T.material) 14.dp else T.radius.coerceAtMost(4.dp))).background(if (sel == h) acc().copy(alpha = .25f) else T.text.copy(alpha = .05f)).clickable { onSel(h) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Tx(compact(p), size = 10, color = col, lines = 1)
                    Box(Modifier.height(48.dp), contentAlignment = Alignment.BottomCenter) { Box(Modifier.width(10.dp).fillMaxHeight(tall).background(col, RoundedCornerShape(if (T.material) 5.dp else 0.dp))) }
                    Tx(two(h), size = 11)
                }
            }
        }
    }
}

/** The plane, the bus or the bed goes along its line as the sources answer. */
@Composable
private fun SearchingAnim(mode: Mode, done: Int, total: Int) {
    val target = if (total == 0) 0.05f else 0.06f + 0.88f * done / total
    val prog by animateFloatAsState(target, tween(1200, easing = FastOutSlowInEasing), label = "p")
    val bob: Float; val glow: Float
    if (Store.settings.anim) {
        val t = rememberInfiniteTransition(label = "s")
        bob = t.animateFloat(-1f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b").value
        glow = t.animateFloat(0.25f, 0.6f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g").value
    } else { bob = 0f; glow = .4f }
    val c = T.text
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp)) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            val u = 1.dp.toPx(); val y = size.height / 2; val x0 = 4 * u; val x1 = size.width - 4 * u; val xp = x0 + (x1 - x0) * prog
            drawLine(c.copy(alpha = 0.12f), Offset(x0, y), Offset(x1, y), 1.5f * u, StrokeCap.Round)
            drawLine(c.copy(alpha = 0.55f), Offset(x0, y), Offset(xp, y), 1.5f * u, StrokeCap.Round)
            drawCircle(c, 2.5f * u, Offset(x0, y)); drawCircle(c.copy(alpha = glow), 4f * u, Offset(x1, y))
        }
        Box(Modifier.offset(x = (w - 28.dp) * prog, y = 14.dp + (3 * bob).dp)) { RIcon(modeIcon(mode), c, 28.dp, if (mode == Mode.FLIGHT) Modifier.rotate(90f) else Modifier) }
    }
    Tx(tr("Searching · $done / $total", "Aranıyor · $done / $total"), color = T.sub)
}

@Composable
private fun SkeletonCard() {
    val a = if (Store.settings.anim) rememberInfiniteTransition(label = "sk").animateFloat(0.05f, 0.12f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a").value else .08f
    val c = T.text.copy(alpha = a); val s = RoundedCornerShape(if (T.material) 7.dp else 0.dp)
    RCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(c, s))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Box(Modifier.fillMaxWidth(0.6f).height(14.dp).background(c, s)); Spacer(Modifier.height(8.dp)); Box(Modifier.fillMaxWidth(0.4f).height(12.dp).background(c, s))
            }
            Box(Modifier.width(70.dp).height(22.dp).background(c, s))
        }
    }
}
