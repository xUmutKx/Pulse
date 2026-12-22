package com.umutk.pulse.extras.rotabul

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.T
import com.umutk.pulse.onAccent
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** What is typed in one of the three search tabs. */
internal class Form(val mode: Mode) {
    var from by mutableStateOf(""); var fromName by mutableStateOf("")
    var to by mutableStateOf(""); var toName by mutableStateOf("")
    var date by mutableStateOf(LocalDate.now().plusDays(7).toString())
    var ret by mutableStateOf(LocalDate.now().plusDays(9).toString())
    var round by mutableStateOf(mode == Mode.HOTEL)
    var adults by mutableIntStateOf(1)
    var stops by mutableIntStateOf(2)
    var smart by mutableStateOf(true)
    var hostel by mutableStateOf(false)
    var female by mutableStateOf(false)
    var gender by mutableStateOf("E")

    fun query() = Query(mode, from, to, fromName, toName, date, if (round) ret else "", adults, stops, smart, hostel, female, gender)
    fun load(q: Query) {
        from = q.from; fromName = q.fromName; to = q.to; toName = q.toName; adults = q.adults; stops = q.maxStops; smart = q.smart
        hostel = q.hostel; female = q.femaleDorm; gender = q.gender
        val today = LocalDate.now().toString()
        date = if (q.date >= today) q.date else LocalDate.now().plusDays(7).toString()
        round = q.ret.isNotEmpty(); if (round) ret = if (q.ret > date) q.ret else parseDate(date)!!.plusDays(2).toString()
    }
    /** The app stayed in memory past the chosen day: the dates move on. */
    fun freshen() {
        val today = LocalDate.now()
        if (date < today.toString()) { date = today.plusDays(7).toString(); ret = today.plusDays(9).toString() }
    }
    fun valid() = when (mode) { Mode.HOTEL -> toName.isNotBlank() && ret > date; else -> from.isNotBlank() && to.isNotBlank() && from != to && (!round || ret >= date) }
    fun set(isFrom: Boolean, code: String, name: String) { if (isFrom && mode != Mode.HOTEL) { from = code; fromName = name } else { to = code; toName = name } }
}

internal object Forms {
    val flight = Form(Mode.FLIGHT).apply { from = "IST"; fromName = "İstanbul"; to = "AMS"; toName = "Amsterdam" }
    val bus = Form(Mode.BUS).apply { from = "istanbul"; fromName = "İstanbul"; to = "ankara"; toName = "Ankara" }
    val hotel = Form(Mode.HOTEL).apply { toName = "Amsterdam"; to = "amsterdam" }
    fun of(m: Mode) = when (m) { Mode.FLIGHT -> flight; Mode.BUS -> bus; Mode.HOTEL -> hotel }
}

internal fun modeIcon(m: Mode): String = when (m) { Mode.FLIGHT -> "plane"; Mode.BUS -> "bus"; Mode.HOTEL -> "bed" }

internal fun startSearch(q: Query) { Store.addRecent(q); Nav.go(Screen.Results(q)) }

@Composable
internal fun SearchScreen(mode: Mode, back: () -> Unit) {
    val f = Forms.of(mode)
    LaunchedEffect(Unit) { f.freshen() }
    val recents = Store.recents.filter { it.mode == mode }
    val favs = Store.favs.filter { it.mode == mode }
    RPage(when (mode) { Mode.FLIGHT -> tr("Flight tickets", "Uçak bileti"); Mode.BUS -> tr("Bus tickets", "Otobüs bileti"); Mode.HOTEL -> tr("Hotel & hostel", "Otel & hostel") }, onBack = back, actions = {
        if (mode == Mode.FLIGHT) RIconBtn("gridView", tr("Flight, bus and hotel together", "Uçak, otobüs ve otel birlikte")) { if (Forms.flight.valid()) Nav.go(Screen.All) }
        ExtraLookIcon()
    }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            if (favs.isNotEmpty() || recents.isNotEmpty()) LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                items(favs, key = { "f" + Store.favKey(it) }) { q -> RChip(routeName(q), "starOn", true) { f.load(q); startSearch(f.query()) } }
                items(recents, key = { it.key() }) { q -> RChip(routeName(q), "history", onClose = { Store.recents.remove(q); Store.save() }) { f.load(q) } }
            }
            SearchCard(f)
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun routeName(q: Query) = if (q.mode == Mode.HOTEL) q.toName else "${q.fromName} → ${q.toName}"

@Composable
private fun SearchCard(f: Form) {
    val hotel = f.mode == Mode.HOTEL; val flight = f.mode == Mode.FLIGHT
    var spin by remember { mutableFloatStateOf(0f) }
    val rot by animateFloatAsState(spin, tween(380, easing = FastOutSlowInEasing), label = "swap")
    RCard(Modifier.animateContentSize()) {
        if (!hotel) {
            Box(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlaceBox(if (flight) "takeoff" else "location", tr("From", "Nereden"), f.fromName, if (flight) f.from else "") { Nav.go(Screen.Pick(f.mode, true)) }
                    PlaceBox(if (flight) "landing" else "flag", tr("To", "Nereye"), f.toName, if (flight) f.to else "") { Nav.go(Screen.Pick(f.mode, false)) }
                }
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(40.dp).background(if (T.dark) Color.Black else Color.White, if (T.material) CircleShape else RoundedCornerShape(T.radius.coerceAtMost(4.dp))).face(false), contentAlignment = Alignment.Center) {
                    Box(Modifier.rotate(rot)) { RIconBtn("swapV", tr("Swap", "Yön değiştir"), faceInk(false)) {
                        spin += 180f
                        val a = f.from; val an = f.fromName; f.from = f.to; f.fromName = f.toName; f.to = a; f.toName = an
                    } }
                }
            }
            RSeg(listOf(tr("One way", "Tek yön"), tr("Return", "Gidiş-dönüş")), if (f.round) 1 else 0) { f.round = it == 1; if (f.round && f.ret < f.date) f.ret = parseDate(f.date)!!.plusDays(2).toString() }
        } else PlaceBox("city", tr("City / area", "Şehir / bölge"), f.toName, "") { Nav.go(Screen.Pick(f.mode, false)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateBox(Modifier.weight(1f), if (hotel) tr("Check-in", "Giriş") else tr("Departure", "Gidiş"), f.date) { Nav.go(Screen.Cal(f.mode, 0)) }
            if (f.round) DateBox(Modifier.weight(1f), if (hotel) tr("Check-out", "Çıkış") else tr("Return", "Dönüş"), f.ret) { Nav.go(Screen.Cal(f.mode, 1)) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RIcon("people", T.sub, 20.dp)
            RIconBtn("minus", tr("Fewer", "Azalt"), size = 18.dp, enabled = f.adults > 1) { f.adults-- }
            Tx("${f.adults}", Modifier.width(22.dp), size = 16, bold = true, center = true)
            RIconBtn("add", tr("More", "Artır"), size = 18.dp, enabled = f.adults < 9) { f.adults++ }
            if (f.mode == Mode.BUS) RSeg(listOf(tr("Man", "Erkek"), tr("Woman", "Kadın")), if (f.gender == "K") 1 else 0, Modifier.padding(start = 8.dp)) { f.gender = if (it == 1) "K" else "E" }
        }
        if (flight) {
            RSeg(listOf(tr("Direct", "Direkt"), tr("1 stop", "1 aktarma"), tr("2 stops", "2 aktarma")), f.stops) { f.stops = it }
            if (f.stops > 0) RToggle("split", tr("Smart separate tickets", "Akıllı ayrı bilet"), on = f.smart) { f.smart = it }
        }
        if (hotel) RToggle("bed", tr("Hostels only", "Sadece hostel"), on = f.hostel) { f.hostel = it; if (!it) f.female = false }
        if (hotel && f.hostel) RToggle("people", tr("Female dorm", "Kadın yatakhanesi"), on = f.female) { f.female = it }
        RButton(tr("Find the cheapest", "En ucuzu bul"), Modifier.fillMaxWidth(), f.valid()) { startSearch(f.query()) }
    }
}

@Composable
private fun PlaceBox(icon: String, label: String, name: String, code: String, onClick: () -> Unit) {
    val w = well()
    Row(Modifier.fillMaxWidth().then(w.mod).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        RIcon(icon, w.sub, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Tx(label, size = 11, color = w.sub)
            Tx(name.ifEmpty { tr("Choose", "Seç") }, size = 16, color = w.ink, bold = true, lines = 1)
        }
        if (code.isNotEmpty()) Tx(code, Modifier.padding(end = 50.dp), size = 15, color = w.sub)
    }
}

@Composable
private fun DateBox(modifier: Modifier, label: String, date: String, onClick: () -> Unit) {
    val w = well()
    Row(modifier.then(w.mod).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        RIcon("date", w.sub, 20.dp)
        Column(Modifier.padding(start = 10.dp)) { Tx(label, size = 11, color = w.sub); Tx(longDate(date), size = 14, color = w.ink, bold = true, lines = 1) }
    }
}

/** Choosing a place: the list of airports or cities, a search in the map data, the phone's own place, or a point on the map. */
@Composable
internal fun PlacePicker(mode: Mode, isFrom: Boolean) {
    var q by rememberSaveable { mutableStateOf("") }
    var locating by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val geo = remember { mutableStateListOf<GeoHit>() }
    val kb = LocalSoftwareKeyboardController.current
    // only while this page is on top: an answer that comes late must not close another page
    fun pick(code: String, name: String) { if (Nav.stack.lastOrNull()?.s is Screen.Pick) { Forms.of(mode).set(isFrom, code, name); kb?.hide(); Nav.back() } }
    fun pickGeo(g: GeoHit) = pick(Places.slug(g.name), if (mode == Mode.HOTEL && g.detail.isNotEmpty()) "${g.name}, ${g.detail.substringBefore(',')}" else g.name)
    fun useLocation() {
        if (locating) return
        locating = true
        scope.launch {
            val p = Loc.current(ctx)
            if (p == null) { locating = false; Toast.makeText(ctx, tr("Location not available", "Konum alınamadı"), Toast.LENGTH_SHORT).show(); return@launch }
            val here = Place("", "", "", "", p.first, p.second)
            when (mode) {
                Mode.FLIGHT -> Places.all.minByOrNull { Places.km(it, here) }?.let { pick(it.code, it.city) }
                Mode.BUS -> Places.busData.minByOrNull { Places.km(it, here) }?.let { pick(it.code, it.city) }
                Mode.HOTEL -> {
                    val h = Geo.reverse(p.first, p.second, 14)
                    val name = h?.let { g -> listOf(g.name, g.detail.substringBefore(',')).filter { it.isNotEmpty() }.distinct().joinToString(", ") }
                    if (name.isNullOrEmpty()) Toast.makeText(ctx, tr("Location not available", "Konum alınamadı"), Toast.LENGTH_SHORT).show() else pick(Places.slug(name), name)
                }
            }
            locating = false
        }
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r.values.any { it }) useLocation() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); runCatching { focus.requestFocus() }; kb?.show() }
    LaunchedEffect(q) {
        geo.clear()
        if (mode != Mode.FLIGHT && q.trim().length >= 3) { delay(450); geo.addAll(Geo.search(q, mode == Mode.BUS)) }
    }
    val n = Places.norm(q)
    val airports = remember(q) { if (mode == Mode.FLIGHT) Places.search(q) else emptyList() }
    val cities = remember(q) {
        when (mode) {
            Mode.BUS -> Places.busCities.filter { n.isEmpty() || Places.norm(it.first).contains(n) }.distinctBy { it.second }
            Mode.HOTEL -> (Places.all.map { it.city } + Places.busCities.map { it.first }).distinct().filter { n.isEmpty() || Places.norm(it).contains(n) }.map { it to Places.slug(it) }.distinctBy { it.second }
            else -> emptyList()
        }
    }
    fun pickFirst() {
        when {
            airports.isNotEmpty() -> pick(airports[0].code, airports[0].city)
            cities.isNotEmpty() -> pick(cities[0].second, cities[0].first)
            geo.isNotEmpty() -> pickGeo(geo[0])
            q.isNotBlank() && mode != Mode.FLIGHT -> pick(Places.slug(q), q.trim())
        }
    }
    RPage(if (mode == Mode.HOTEL) tr("Where will you stay?", "Nerede kalacaksın?") else if (isFrom) tr("From", "Nereden") else tr("To", "Nereye"), actions = {
        RIconBtn("mylocation", tr("My location", "Konumum"), enabled = !locating) {
            kb?.hide()
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) useLocation()
            else perm.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
        RIconBtn("map", tr("Choose on the map", "Haritadan seç")) { kb?.hide(); Nav.go(Screen.MapPick(mode, isFrom)) }
    }) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            RField(q, when (mode) { Mode.FLIGHT -> tr("City, airport or code", "Şehir, havalimanı ya da kod"); Mode.BUS -> tr("City or district", "İl ya da ilçe"); Mode.HOTEL -> tr("City, district, area, place", "Şehir, ilçe, semt, mekan") },
                "search", modifier = Modifier.focusRequester(focus), onDone = { pickFirst() }) { q = it }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
            if (locating) item { Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { RSpin(20.dp); Tx(tr("Getting the location…", "Konum alınıyor…"), Modifier.padding(start = 14.dp), color = T.sub) } }
            if (mode == Mode.FLIGHT) items(airports, key = { it.code }) { p -> RRow("plane", "${p.city} · ${p.code}", "${p.name}, ${p.country}", trailing = {}) { pick(p.code, p.city) } }
            else {
                items(cities.take(30), key = { "c" + it.second }) { c -> RRow("city", c.first, trailing = {}) { pick(c.second, c.first) } }
                if (geo.isNotEmpty()) item { RSection(tr("Districts, areas and places", "İlçe, semt ve yerler")) }
                items(geo) { g -> RRow("location", g.name, g.detail, trailing = {}) { pickGeo(g) } }
                if (q.isNotBlank()) item { RRow("edit", tr("Use \"${q.trim()}\"", "\"${q.trim()}\" kullan"), trailing = {}) { pick(Places.slug(q), q.trim()) } }
            }
        }
    }
}

// ------------------------------------------------------------- price calendar

internal object CalCache {
    val prices = mutableStateMapOf<String, Double>() // route|date
    val campaign = mutableStateMapOf<String, Boolean>()
    val loaded = HashSet<String>()
    fun clear() { prices.clear(); campaign.clear(); loaded.clear() }
}

/** Twelve months with the cheapest known price under each day: the cheap third green, the dear third red. */
@Composable
internal fun CalendarScreen(mode: Mode, startPhase: Int) {
    val ctx = LocalContext.current
    val f = Forms.of(mode)
    val hotel = mode == Mode.HOTEL
    val range = f.round
    var phase by rememberSaveable { mutableIntStateOf(if (f.round) startPhase else 0) }
    val today = LocalDate.now()
    val months = remember { (0 until 12).map { YearMonth.from(today).plusMonths(it.toLong()) } }
    val state = rememberLazyListState((parseDate(if (startPhase == 1 && f.round) f.ret else f.date)?.let { ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(it)).toInt() } ?: 0).coerceIn(0, 11))
    val rf = if (phase == 1 && !hotel) f.to else f.from
    val rt = if (phase == 1 && !hotel) f.from else f.to
    // the stops are part of the price: another choice has its own prices
    val cache = "${mode.name}|$rf|$rt|${f.stops}"
    val route = "${mode.name}|$rf|$rt"
    val inName = if (hotel) tr("Check-in", "Giriş") else tr("Departure", "Gidiş")
    val outName = if (hotel) tr("Check-out", "Çıkış") else tr("Return", "Dönüş")
    RPage(if (range) (if (phase == 0) inName else outName) else tr("Choose a date", "Tarih seç")) {
        Column(Modifier.padding(horizontal = 12.dp)) {
            if (range) RSeg(listOf("$inName: ${short(f.date)}", "$outName: ${short(f.ret)}"), phase) { phase = it }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Legend(good(), tr("Cheap", "Ucuz")); Legend(T.sub, tr("Normal", "Normal")); Legend(bad(), tr("Dear", "Pahalı"))
                Tx("• " + tr("campaign", "kampanya"), size = 11, color = T.sub)
            }
            Row(Modifier.fillMaxWidth()) {
                (0L until 7L).forEach { Tx(DayOfWeek.MONDAY.plus(it).getDisplayName(java.time.format.TextStyle.SHORT, dateLocale()), Modifier.weight(1f), size = 11, color = T.sub, lines = 1, center = true) }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state, contentPadding = PaddingValues(12.dp)) {
            items(months, key = { it.toString() }) { ym ->
                LaunchedEffect(cache, ym) {
                    if (mode != Mode.FLIGHT || rf.isEmpty() || rt.isEmpty()) return@LaunchedEffect
                    val k = "$cache|$ym"
                    if (!CalCache.loaded.add(k)) return@LaunchedEffect
                    var full = false
                    try {
                        fun put(date: String, price: Double) { val key = "$cache|$date"; val old = CalCache.prices[key]; if (old == null || price < old) CalCache.prices[key] = price }
                        val first = ym.atDay(1).let { if (it.isBefore(today)) today else it }
                        runCatching { Api.pegasusMonth(ctx, rf, rt, first.toString()) }.getOrDefault(emptyList()).forEach { c -> put(c.date, c.price); if (c.campaign) CalCache.campaign["$cache|${c.date}"] = true }
                        for (day in listOf(1, 15)) {
                            val dd = ym.atDay(day).let { if (it.isBefore(today)) today else it }
                            Api.calendar(rf, rt, dd.toString()).forEach { c -> if (c.changes <= f.stops) put(c.date, c.price) }
                        }
                        full = true
                    } finally { if (!full) CalCache.loaded.remove(k) } // scrolled away in the middle: it is asked for again
                }
                Month(ym, today, f, phase, cache, route) { picked ->
                    val s = picked.toString()
                    if (!range) { f.date = s; Nav.back() }
                    else if (phase == 0) {
                        f.date = s
                        if (f.ret < f.date || (hotel && f.ret == f.date)) f.ret = picked.plusDays(if (hotel) 1 else 3).toString()
                        phase = 1
                    } else { f.ret = s; Nav.back() }
                }
            }
        }
    }
}

@Composable
private fun Legend(c: Color, t: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(c)); Tx(t, Modifier.padding(start = 4.dp), size = 11, color = T.sub)
}

@Composable
private fun Month(ym: YearMonth, today: LocalDate, f: Form, phase: Int, cache: String, route: String, onPick: (LocalDate) -> Unit) {
    val title = ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", dateLocale())).replaceFirstChar { it.uppercase(dateLocale()) }
    val days = (1..ym.lengthOfMonth()).map { ym.atDay(it) }
    fun priceOf(d: LocalDate): Double? = CalCache.prices["$cache|$d"] ?: Store.history["$route|$d"]
    val known = days.mapNotNull { d -> if (d.isBefore(today)) null else priceOf(d) }.sorted()
    val p33 = known.getOrNull(known.size / 3); val p66 = known.getOrNull(known.size * 2 / 3)
    val start = parseDate(f.date); val end = if (f.round) parseDate(f.ret) else null
    val minDay = if (phase == 1 && f.round) start?.let { if (f.mode == Mode.HOTEL) it.plusDays(1) else it } ?: today else today
    val shape = if (T.material) RoundedCornerShape(14.dp) else RoundedCornerShape(T.radius.coerceAtMost(6.dp))
    val green = good(); val red = bad(); val accent = acc(); val ink = T.text; val grey = T.sub
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Tx(title, Modifier.fillMaxWidth().padding(vertical = 8.dp), size = 16, bold = true, center = true)
        val cells: List<LocalDate?> = List(ym.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value) { null } + days
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) Box(Modifier.weight(1f).height(54.dp).padding(2.dp), contentAlignment = Alignment.Center) {
                    val d = week.getOrNull(i) ?: return@Box
                    val past = d.isBefore(minDay)
                    val sel = d == start || d == end
                    val inRange = start != null && end != null && d.isAfter(start) && d.isBefore(end)
                    val p = if (past) null else priceOf(d)
                    val pc = when { p == null || p33 == null || p66 == null || known.size < 3 -> grey; p <= p33 -> green; p <= p66 -> grey; else -> red }
                    val bg by animateColorAsState(when { sel -> accent; inRange -> accent.copy(alpha = .18f); else -> Color.Transparent }, label = "d")
                    Column(Modifier.fillMaxSize().clip(shape).background(bg).clickable(enabled = !past) { onPick(d) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Tx("${d.dayOfMonth}", size = 14, color = when { sel -> onAccent(accent); past -> ink.copy(alpha = .3f); else -> ink }, bold = sel)
                        if (p != null) Tx(compact(p) + if (CalCache.campaign["$cache|$d"] == true) "•" else "", size = 10, color = if (sel) onAccent(accent) else pc, bold = pc == green, lines = 1)
                    }
                }
            }
        }
    }
}
