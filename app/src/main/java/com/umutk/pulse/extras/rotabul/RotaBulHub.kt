package com.umutk.pulse.extras.rotabul

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.Look
import com.umutk.pulse.PProgress
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal sealed class Screen {
    /** [run] counts the refreshes: the same search again is a new page. */
    data class Results(val q: Query, val run: Int = 0) : Screen()
    data class OfferS(val o: Offer, val q: Query) : Screen()
    data class Web(val url: String, val title: String) : Screen()
    data class Pick(val mode: Mode, val from: Boolean) : Screen()
    data class MapPick(val mode: Mode, val from: Boolean) : Screen()
    data class Cal(val mode: Mode, val phase: Int) : Screen()
    data class PaxEdit(val p: Passenger) : Screen()
    data class TicketEdit(val t: Ticket) : Screen()
    data class Qr(val t: Ticket) : Screen()
    data object Passengers : Screen()
    data object Tickets : Screen()
    data object Alarms : Screen()
    data object Accounts : Screen()
    data object SettingsS : Screen()
    data object SourcesS : Screen()
    data object All : Screen()
}

/** The pages above the four tabs; every opening gets its own number, so a page keeps its place in a list while another one lies on it. */
internal object Nav {
    class Entry(val id: Int, val s: Screen)
    val stack = mutableStateListOf<Entry>()
    var tab by mutableIntStateOf(0)
    // never the number of an earlier run: the system may give back what a page of that run had saved under it
    private var n = (System.currentTimeMillis() % 1_000_000_000L).toInt()
    fun go(s: Screen) { stack.add(Entry(++n, s)) }
    fun back(): Boolean { if (stack.isEmpty()) return false; stack.removeAt(stack.lastIndex); return true }
    fun web(url: String, title: String) { go(Screen.Web(url, title)) }
}

internal tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

/** Rota Bul: flight, bus and hotel prices of many sites side by side, tickets, passengers and price alarms. Follows the look of its window. */
@Composable
fun RotaBulHub(back: () -> Unit) {
    val ctx = LocalContext.current
    remember { Store.init(ctx); true }
    val act = remember(ctx) { ctx.activity() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(act) {
        val root = act?.window?.decorView as? ViewGroup
        WebEngine.host = root?.let { java.lang.ref.WeakReference(it) }
        WebEngine.seeThrough = act?.intent?.getStringExtra("frame") != null
        onDispose {
            if (WebEngine.host?.get() === root) WebEngine.host = null
            Store.save(); Store.flush()
            if (act?.isChangingConfigurations != true) Nav.stack.clear()
        }
    }
    // the app's own accent is on only while this page is in front: Pulse itself and the other apps keep theirs
    val own = Store.settings.accent
    DisposableEffect(own, owner) {
        val c = if (own == 0) null else Color(own)
        fun off() { if (c != null && Look.accentOverride == c) Look.accentOverride = null }
        val o = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> if (c != null) Look.accentOverride = c
                Lifecycle.Event.ON_PAUSE -> off()
                Lifecycle.Event.ON_STOP -> { Store.save(); Store.flush() }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o); off() }
    }
    LaunchedEffect(Unit) {
        // opened by the notification of a price alarm
        if (act?.intent?.getStringExtra("notif_open") == "alarms") { act.intent.removeExtra("notif_open"); if (Nav.stack.lastOrNull()?.s != Screen.Alarms) Nav.go(Screen.Alarms) }
        AlarmJob.schedule(ctx)
        if (!Store.vaultFailed) withContext(Dispatchers.IO) { TicketPics.sweep(ctx) }
    }
    BackHandler { if (!Nav.back()) back() }

    val holder = rememberSaveableStateHolder()
    val anim = Store.settings.anim
    AnimatedContent(Nav.stack.lastOrNull(), Modifier.fillMaxSize(), transitionSpec = {
        if (anim) (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { it / 8 }) togetherWith fadeOut(tween(120)) else fadeIn(snap()) togetherWith fadeOut(snap())
    }, contentKey = { it?.id ?: 0 }, label = "rota") { e ->
        holder.SaveableStateProvider(e?.id ?: 0) {
            when (val s = e?.s) {
                null -> Tabs(back)
                is Screen.Results -> ResultsScreen(s.q, s.run)
                is Screen.OfferS -> OfferScreen(s.o, s.q)
                is Screen.Web -> WebScreen(s.url, s.title)
                is Screen.Pick -> PlacePicker(s.mode, s.from)
                is Screen.MapPick -> MapPickScreen(s.mode, s.from)
                is Screen.Cal -> CalendarScreen(s.mode, s.phase)
                is Screen.PaxEdit -> PassengerEditor(s.p)
                is Screen.TicketEdit -> TicketEditor(s.t)
                is Screen.Qr -> QrScreen(s.t)
                Screen.Passengers -> PassengersScreen()
                Screen.Tickets -> TicketsScreen()
                Screen.Alarms -> AlarmsScreen()
                Screen.Accounts -> AccountsScreen()
                Screen.SettingsS -> SettingsScreen()
                Screen.SourcesS -> SourcesScreen()
                Screen.All -> AllScreen()
            }
        }
    }
}

@Composable
private fun Tabs(back: () -> Unit) {
    val holder = rememberSaveableStateHolder()
    val anim = Store.settings.anim
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(Nav.tab, Modifier.fillMaxSize(), transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                if (anim) (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { dir * it / 8 }) togetherWith fadeOut(tween(120)) else fadeIn(snap()) togetherWith fadeOut(snap())
            }, label = "tab") { t ->
                holder.SaveableStateProvider(t) {
                    when (t) { 0 -> SearchScreen(Mode.FLIGHT, back); 1 -> SearchScreen(Mode.BUS, back); 2 -> SearchScreen(Mode.HOTEL, back); else -> AccountScreen(back) }
                }
            }
        }
        RTabs(listOf("plane" to modeName(Mode.FLIGHT), "bus" to modeName(Mode.BUS), "bed" to modeName(Mode.HOTEL), "person" to tr("Account", "Hesap")), Nav.tab) { Nav.tab = it }
    }
}

// ---------------------------------------------------------------- everything at once

/** The route of the flight tab as a flight, a bus and a place to stay. */
internal fun allQueries(): List<Pair<Mode, Query?>> {
    val f = Forms.flight
    val date = f.date
    val ret = if (f.round && f.ret > date) f.ret else parseDate(date)!!.plusDays(2).toString()
    val bFrom = Places.busData.firstOrNull { Places.norm(it.city) == Places.norm(f.fromName) }
    val bTo = Places.busData.firstOrNull { Places.norm(it.city) == Places.norm(f.toName) }
    val bq = if (bFrom != null && bTo != null && bFrom.code != bTo.code)
        Query(Mode.BUS, bFrom.code, bTo.code, bFrom.city, bTo.city, date, "", f.adults, gender = Forms.bus.gender) else null
    val hq = Query(Mode.HOTEL, "", Places.slug(f.toName), "", f.toName, date, ret, f.adults, hostel = Forms.hotel.hostel)
    return listOf(Mode.FLIGHT to f.query(), Mode.BUS to bq, Mode.HOTEL to hq)
}

@Composable
internal fun AllScreen() {
    val ctx = LocalContext.current
    val qs = remember { allQueries() }
    val states = remember { qs.map { (_, q) -> q?.let { runSearch(ctx, it) } } }
    LaunchedEffect(Unit) { qs.forEach { (_, q) -> if (q != null) Store.addRecent(q) } }
    RPage("${Forms.flight.fromName} → ${Forms.flight.toName}", longDate(Forms.flight.date)) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            qs.forEachIndexed { i, (mode, q) ->
                item(key = mode.name) {
                    val st = states[i]
                    val best = st?.offers?.minByOrNull { it.total }
                    val loading = st != null && !st.done
                    RCard(onClick = if (q != null) ({ Nav.go(Screen.Results(q)) }) else null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RMark(46.dp) { RIcon(modeIcon(mode), T.text, 24.dp) }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Tx(modeName(mode), size = 15, bold = true)
                                Tx(when {
                                    q == null -> tr("No bus on this route", "Bu rotada otobüs yok")
                                    best != null -> best.title + (if (best.dep.isNotEmpty()) " · ${best.dep}" else "") + " · ${best.srcName}"
                                    loading -> tr("Searching…", "Aranıyor…")
                                    else -> tr("No results", "Sonuç yok")
                                }, size = 12, color = T.sub, lines = 1)
                                if (st != null) Tx(tr("${st.offers.size} results", "${st.offers.size} sonuç"), size = 11, color = T.sub)
                            }
                            if (loading && best == null) RSpin(20.dp) else Tx(money(best?.total ?: 0.0), size = 20, bold = true)
                        }
                        if (st != null && loading) PProgress(st.progress)
                    }
                }
            }
            item {
                val f = states[0]?.offers?.minOfOrNull { it.total }
                val b = states[1]?.offers?.minOfOrNull { it.total }
                val h = states[2]?.offers?.minOfOrNull { it.total }
                val way = listOfNotNull(f, b).minOrNull()
                if (way != null && h != null) RCard {
                    Tx(tr("Cheapest package", "En ucuz paket"), Modifier.fillMaxWidth(), size = 12, color = T.sub, center = true)
                    Tx(money(way + h), Modifier.fillMaxWidth(), size = 32, bold = true, center = true)
                    Tx(modeName(if (way == b) Mode.BUS else Mode.FLIGHT) + " ${money(way)} + " + tr("stay", "konaklama") + " ${money(h)}", Modifier.fillMaxWidth(), color = T.sub, center = true)
                }
            }
        }
    }
}
