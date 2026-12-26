package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.Locale

/** The trip being planned: from where, over which stops, to where, and when it leaves. */
class Trip(val from: Pair<Double, Double>, val via: List<Place>, val to: Place, val leave: Calendar?, val noTolls: Boolean)

/** The routes of a trip by each way of going, found once: the row shows their times and a press on one draws it at once. */
object RouteWays {
    private class Found(val r: Route, val at: Long)
    /** One ask at a time for the same way: the second finds what the first brought. */
    private val asking = HashMap<String, kotlinx.coroutines.sync.Mutex>()
    val all = listOf("car", "transit", "foot", "bike")
    private var found by mutableStateOf<Map<String, Found>>(emptyMap())

    private fun key(t: Trip, way: String): String {
        fun r(v: Double) = Math.round(v * 1000)
        return listOf(way, r(t.from.first), r(t.from.second), t.to.lat, t.to.lon, t.via.joinToString { "${it.lat},${it.lon}" }, if (way == "transit") t.leave?.timeInMillis ?: 0L else 0L,
            if (way == "car") "${t.noTolls} ${RouteAvoid.ferries} ${RouteAvoid.highways}" else "", if (way == "foot") RouteAvoid.wheelchair else "", if (way == "bike") RouteAvoid.bikeLanes else "").joinToString("|")
    }
    private fun kept(t: Trip, way: String) = found[key(t, way)]?.takeIf { System.currentTimeMillis() - it.at < 180_000L }
    fun of(t: Trip, way: String): Route? = kept(t, way)?.r

    /** The route of [t] by [way]; [fresh]: planned again even when one is known (off the route while navigating). */
    suspend fun route(t: Trip, way: String, heading: Float?, fresh: Boolean): Route? {
        if (!fresh) kept(t, way)?.let { return it.r }
        val key = key(t, way); val one = synchronized(asking) { if (asking.size > 60) asking.clear(); asking.getOrPut(key) { kotlinx.coroutines.sync.Mutex() } }
        return one.withLock { (if (fresh) null else kept(t, way)?.r) ?: plan(t, way, heading, key) }
    }

    private suspend fun plan(t: Trip, way: String, heading: Float?, key: String): Route? {
        val r = if (t.via.isEmpty()) MapNav.route(t.from.first, t.from.second, t.to.lat, t.to.lon, way, heading, t.leave, t.noTolls)
            else MapNav.chain(listOf(t.from) + t.via.map { it.lat to it.lon } + (t.to.lat to t.to.lon), way, heading, t.leave, t.noTolls)
        if (r != null) found = found.filterValues { System.currentTimeMillis() - it.at < 180_000L } + (key to Found(r, System.currentTimeMillis()))
        return r
    }

    /** The ways not known yet, one after another (the free routing services want one ask at a time). */
    suspend fun load(t: Trip, first: String) {
        val far = MapNav.meters(t.from.first, t.from.second, t.to.lat, t.to.lon)
        for (w in listOf(first) + (all - first)) {
            if (w == "foot" && far > 30_000 || w == "bike" && far > 90_000 || kept(t, w) != null) continue
            runCatching { route(t, w, null, false) }
        }
    }
}

/**
 * How to go, in the place's own sheet and only here: car, transit, on foot and by bike side by side, each with its time once known; a press draws that route.
 */
@Composable
internal fun RouteWaysRow(trip: Trip?, now: String, shown: Route?, busy: Boolean, stops: Int, leaveAt: Calendar?, ink: Color, noTolls: Boolean, noFerries: Boolean, noMotorways: Boolean, go: (String) -> Unit) {
    val t = T; val shape = RoundedCornerShape(if (t.radius > 12.dp) 12.dp else t.radius)
    // the times of the other ways come in one by one (from anew when the start, a stop or a switch changes)
    if (trip != null) LaunchedEffect(Math.round(trip.from.first * 1000), Math.round(trip.from.second * 1000), trip.to, stops, leaveAt, noTolls, noFerries, noMotorways) { RouteWays.load(trip, now) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        RouteWays.all.forEach { id ->
            val on = now == id
            val r = if (shown?.profile == id) shown else trip?.let { RouteWays.of(it, id) }
            val c = if (on) t.accent else ink
            Column(Modifier.weight(1f).clip(shape).background(if (on) t.accent.copy(alpha = .16f) else ink.copy(alpha = .06f)).border(1.dp, if (on) t.accent else Color.Transparent, shape)
                .clickable { go(id) }.padding(vertical = 6.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MapGlyph(id, c, 22.dp)
                // (its name until the time is there, never a row of dots)
                Text((if (busy && on) null else r)?.let { MapNav.timeText(it.seconds) } ?: name(id), color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** The trip's details, folded away behind the clock: where it starts and its stops, when transit leaves, what a car keeps off, step-free, bike lanes. */
@Composable
internal fun RouteOptions(
    now: String, start: Place?, stops: List<Place>, ink: Color, noTolls: Boolean, noFerries: Boolean, noMotorways: Boolean,
    tolls: (Boolean) -> Unit, ferries: (Boolean) -> Unit, motorways: (Boolean) -> Unit,
    pickStart: () -> Unit, addStop: () -> Unit, resetStart: () -> Unit, removeStop: (Int) -> Unit, again: () -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RouteEnds(start, stops, ink, pickStart, addStop, resetStart, removeStop)
        if (now == "car") {
            Keep(tr("No toll roads", "Paralı yol yok"), noTolls, ink, tolls)
            Keep(tr("No ferries", "Feribot yok"), noFerries, ink, ferries)
            Keep(tr("No motorways", "Otoyol yok"), noMotorways, ink, motorways)
        }
        val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("maps", android.content.Context.MODE_PRIVATE) }
        if (now == "foot") { var wc by remember { mutableStateOf(RouteAvoid.wheelchair) }
            Keep(tr("Step-free", "Engelsiz"), wc, ink) { wc = it; RouteAvoid.wheelchair = it; sp.edit().putBoolean("wheelchair", it).apply(); again() } }
        if (now == "bike") { var bl by remember { mutableStateOf(RouteAvoid.bikeLanes) }
            Keep(tr("Prefer bike lanes", "Bisiklet yolu öncelikli"), bl, ink) { bl = it; RouteAvoid.bikeLanes = it; sp.edit().putBoolean("bike_lanes", it).apply(); again() } }
    }
}

private fun name(id: String) = when (id) { "car" -> tr("Car", "Araba"); "transit" -> tr("Transit", "Toplu"); "foot" -> tr("Walk", "Yürü"); else -> tr("Bike", "Bisiklet") }

@Composable
private fun Keep(name: String, on: Boolean, ink: Color, set: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(name, color = ink.copy(alpha = .85f), fontSize = 13.sp, modifier = Modifier.weight(1f)); PSwitch(on, set)
    }

/**
 * Transit: when to leave (now, a little later, or any day and hour), read in the clock of the place where the trip starts ([zone]). A chosen time is written whole
 * and scrolled to; "Leave now" takes it away.
 */
@Composable
internal fun LeaveRow(at: Calendar?, zone: java.util.TimeZone, ink: Color, set: (Calendar?) -> Unit) {
    val ctx = LocalContext.current; val scroll = rememberScrollState()
    val fmt = remember(zone) { java.text.SimpleDateFormat("EEE d MMM HH:mm", if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.getDefault()).apply { timeZone = zone } }
    var later by remember { mutableStateOf(0) }   // which of the two quick ones it was
    LaunchedEffect(at) { if (at == null) later = 0 else if (later == 0) { kotlinx.coroutines.delay(60); scroll.animateScrollTo(scroll.maxValue) } }
    fun soon(min: Int) { later = min; set(Calendar.getInstance(zone).apply { add(Calendar.MINUTE, min) }) }
    Row(Modifier.horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("stopwatch", ink.copy(alpha = .7f), 18.dp)
        PChip(at == null, tr("Leave now", "Şimdi çık")) { later = 0; set(null) }
        PChip(at != null && later == 30, "+30 " + tr("min", "dk")) { soon(30) }
        PChip(at != null && later == 60, "+1 " + tr("h", "sa")) { soon(60) }
        PChip(at != null && later == 0, at?.let { fmt.format(it.time) } ?: tr("Pick a time", "Saat seç")) {
            val c = Calendar.getInstance(zone).apply { if (at != null) timeInMillis = at.timeInMillis }
            val days = android.app.DatePickerDialog(ctx, { _, y, mo, d ->
                // a moment that is over already is now
                android.app.TimePickerDialog(ctx, { _, h, mi -> later = 0; set(Calendar.getInstance(zone).apply { clear(); set(y, mo, d, h, mi, 0) }.takeIf { it.timeInMillis > System.currentTimeMillis() }) },
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(ctx)).show()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
            days.datePicker.minDate = System.currentTimeMillis() - 1000L; days.show()
        }
    }
}
