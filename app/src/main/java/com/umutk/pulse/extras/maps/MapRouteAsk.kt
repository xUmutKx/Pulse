package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.util.Calendar
import java.util.Locale

/** The trip being planned: from where, over which stops, to where, and when it leaves. */
class Trip(val from: Pair<Double, Double>, val via: List<Place>, val to: Place, val leave: Calendar?, val noTolls: Boolean)

/** The routes of a trip by each way of going, found once: the row shows their times and a press on one draws it at once. */
object RouteWays {
    private class Found(val r: Route, val choices: List<Route>, val at: Long)
    val all = listOf("car", "transit", "foot", "bike")
    private var found by mutableStateOf<Map<String, Found>>(emptyMap())

    private fun key(t: Trip, way: String): String {
        fun r(v: Double) = Math.round(v * 1000)
        return listOf(way, r(t.from.first), r(t.from.second), t.to.lat, t.to.lon, t.via.joinToString { "${it.lat},${it.lon}" }, t.leave?.timeInMillis ?: 0L,
            if (way == "car") "${t.noTolls} ${RouteAvoid.ferries} ${RouteAvoid.highways}" else "", if (way == "foot") RouteAvoid.wheelchair else "", if (way == "bike") RouteAvoid.bikeLanes else "").joinToString("|")
    }
    private fun kept(t: Trip, way: String) = found[key(t, way)]?.takeIf { System.currentTimeMillis() - it.at < 180_000L }
    fun of(t: Trip, way: String): Route? = kept(t, way)?.r

    /** The route of [t] by [way]; [fresh]: planned again even when one is known (off the route while navigating). */
    suspend fun route(t: Trip, way: String, heading: Float?, fresh: Boolean): Route? {
        if (!fresh) kept(t, way)?.let { if (way == "transit") MapNav.transitChoices = it.choices; return it.r }
        val r = if (t.via.isEmpty()) MapNav.route(t.from.first, t.from.second, t.to.lat, t.to.lon, way, heading, t.leave, t.noTolls)
            else MapNav.chain(listOf(t.from) + t.via.map { it.lat to it.lon } + (t.to.lat to t.to.lon), way, heading, t.leave, t.noTolls)
        if (r != null) found = found.filterValues { System.currentTimeMillis() - it.at < 180_000L } + (key(t, way) to Found(r, if (way == "transit") MapNav.transitChoices else emptyList(), System.currentTimeMillis()))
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
 * How to go, in the place's own sheet: car, transit, on foot and by bike side by side, each with its time and distance once known; a press draws that
 * route. What fits the chosen way (a car keeps off tolls, ferries and motorways; when transit leaves; step-free, bike lanes) and the start and the
 * stops are folded away under it.
 */
@Composable
internal fun RouteWaysRow(
    trip: Trip?, now: String, shown: Route?, busy: Boolean, start: Place?, stops: List<Place>, ink: Color,
    noTolls: Boolean, noFerries: Boolean, noMotorways: Boolean,
    go: (String) -> Unit, tolls: (Boolean) -> Unit, ferries: (Boolean) -> Unit, motorways: (Boolean) -> Unit,
    pickStart: () -> Unit, addStop: () -> Unit, resetStart: () -> Unit, removeStop: (Int) -> Unit, leaveAt: Calendar?, leave: (Calendar?) -> Unit, again: () -> Unit,
) {
    val t = T; val shape = RoundedCornerShape(if (t.radius > 12.dp) 12.dp else t.radius)
    // the times of the other ways come in one by one (from anew when the start, a stop or a switch changes)
    if (trip != null) LaunchedEffect(Math.round(trip.from.first * 1000), Math.round(trip.from.second * 1000), trip.to, stops.size, leaveAt, noTolls, noFerries, noMotorways) { RouteWays.load(trip, now) }
    var open by remember(trip?.to) { mutableStateOf(start != null || stops.isNotEmpty() || leaveAt != null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RouteWays.all.forEach { id ->
                val on = shown?.profile == id || shown == null && busy && now == id
                val r = if (shown?.profile == id) shown else trip?.let { RouteWays.of(it, id) }
                val c = if (on) t.accent else ink
                Column(Modifier.weight(1f).clip(shape).background(if (on) t.accent.copy(alpha = .16f) else ink.copy(alpha = .06f)).border(1.dp, if (on) t.accent else Color.Transparent, shape)
                    .clickable { go(id) }.padding(vertical = 7.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MapGlyph(id, c, 24.dp)
                    Text(if (busy && now == id) "…" else r?.let { MapNav.timeText(it.seconds) } ?: name(id), color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(r?.let { MapNav.distText(it.meters) } ?: "", color = ink.copy(alpha = .6f), fontSize = 10.sp, maxLines = 1)
                }
            }
        }
        val count = (if (start != null) 1 else 0) + stops.size + (if (now == "transit" && leaveAt != null) 1 else 0) +
            (if (now == "car") listOf(noTolls, noFerries, noMotorways).count { it } else 0)
        Row(Modifier.fillMaxWidth().clip(shape).clickable { open = !open }.padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("stopwatch", ink.copy(alpha = .7f), 18.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Start, stops and time", "Başlangıç, duraklar ve saat") + if (count > 0) "  ·  $count" else "", color = ink.copy(alpha = .8f), fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
            PIcon(if (open) "up" else "down", ink.copy(alpha = .7f), 18.dp)
        }
        if (open) Column(Modifier.fillMaxWidth().heightIn(max = 230.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RouteEnds(start, stops, ink, pickStart, addStop, resetStart, removeStop)
            if (now == "transit") LeaveRow(leaveAt, ink, leave)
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
}

private fun name(id: String) = when (id) { "car" -> tr("Car", "Araba"); "transit" -> tr("Transit", "Toplu"); "foot" -> tr("Walk", "Yürü"); else -> tr("Bike", "Bisiklet") }

@Composable
private fun Keep(name: String, on: Boolean, ink: Color, set: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(name, color = ink.copy(alpha = .85f), fontSize = 13.sp, modifier = Modifier.weight(1f)); PSwitch(on, set)
    }

/** Transit: when to leave (now, a little later, or any day and hour); late at night the next bus of the next day is found. */
@Composable
private fun LeaveRow(at: Calendar?, ink: Color, set: (Calendar?) -> Unit) {
    val ctx = LocalContext.current
    val fmt = remember { java.text.SimpleDateFormat("d MMM HH:mm", if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.getDefault()) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("stopwatch", ink.copy(alpha = .7f), 18.dp)
        PChip(at == null, tr("Leave now", "Şimdi çık")) { set(null) }
        PChip(false, "+30 " + tr("min", "dk")) { set(Calendar.getInstance().apply { add(Calendar.MINUTE, 30) }) }
        PChip(false, "+1 " + tr("h", "sa")) { set(Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }) }
        PChip(at != null, at?.let { fmt.format(it.time) } ?: tr("Pick a time", "Saat seç")) {
            val c = at?.clone() as? Calendar ?: Calendar.getInstance()
            android.app.DatePickerDialog(ctx, { _, y, mo, d ->
                android.app.TimePickerDialog(ctx, { _, h, mi -> set(Calendar.getInstance().apply { set(y, mo, d, h, mi, 0) }) },
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(ctx)).show()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }
    }
}
