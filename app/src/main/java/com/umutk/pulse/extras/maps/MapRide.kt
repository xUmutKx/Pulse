package com.umutk.pulse.extras.maps

import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/** Where one stands on a trip by public transport, from the place of the phone alone. */
internal object Rides {
    /** The ride (its place among the legs) one waits at the first stop of, or already rides along; null when neither. */
    fun at(r: Route, lat: Double, lon: Double, after: Int): Int? = r.legs.indices.filter { it > after && r.legs[it].mode != "walk" && r.legs[it].mode != "car" && r.legs[it].coords.size > 1 }.firstOrNull { i -> val c = r.legs[i].coords
        MapNav.meters(lat, lon, c[0][1], c[0][0]) < 60 || along(r.legs[i], lat, lon) }
    /** On the ride's own road and well away from its two ends. */
    fun along(l: Leg, lat: Double, lon: Double): Boolean { val c = l.coords; return MapNav.meters(lat, lon, c[0][1], c[0][0]) > 150 && MapNav.meters(lat, lon, c.last()[1], c.last()[0]) > 80 && MapNav.offRoute(lat, lon, c) < 45 }
    /** The place of the next stop in the ride's list, -1 without a list. */
    fun next(l: Leg, lat: Double, lon: Double): Int { val s = l.stopPts; if (s.size < 2) return -1; val here = MapNav.onWay(lat, lon, l.coords, 0)
        return s.indices.firstOrNull { MapNav.onWay(s[it].second, s[it].third, l.coords, 0) > here } ?: s.lastIndex }
}

/** The ride one sits in now, known to all that tells the way: the card at the top, the small window, the notification and the voice. */
internal object RideNow {
    private var trip by mutableStateOf(""); private var leg by mutableIntStateOf(-1); var since by mutableLongStateOf(0L); private set
    /** By the lines ridden, not the object: a way found again underway is the same trip. */
    fun key(r: Route) = r.legs.filter { it.mode != "walk" }.joinToString { it.line + it.from }
    fun of(r: Route): Int = if (leg >= 0 && trip == key(r) && leg < r.legs.size) leg else -1
    fun set(r: Route, i: Int) { trip = key(r); leg = i; since = System.currentTimeMillis() }
    fun off() { leg = -1 }
    /** The ride (its place among the legs) one is on: said by the person or by the speed, or plain from the way itself, the boarding stop well behind and the last stop still ahead. -1: on none. */
    fun riding(r: Route?, stepIdx: Int, me: Location?): Int { if (r == null || r.profile != "transit") return -1; val i = of(r); if (i >= 0) return i; if (me == null) return -1
        val k = r.steps.getOrNull(stepIdx - 1)?.leg ?: return -1; val l = r.legs.getOrNull(k) ?: return -1; if (l.mode == "walk" || l.mode == "car" || l.coords.size < 2) return -1
        return if (Rides.along(l, me.latitude, me.longitude)) k else -1 }
    /** The step after which that ride is over, so that what follows is told as the next thing. */
    fun step(r: Route, i: Int, stepIdx: Int): Int = r.steps.indexOfLast { it.leg == i }.takeIf { it >= 0 } ?: stepIdx
    /** Stops still to go, the one to get off at included; -1 when they are not known. */
    fun left(l: Leg, me: Location?): Int { if (me == null) return -1; val n = Rides.next(l, me.latitude, me.longitude); return if (n < 0) -1 else l.stopPts.size - n }
    fun out(l: Leg) = tr("Get off at ${l.to}", "${l.to} durağında in")
    /** "4 stops left · 14:52". */
    fun line(l: Leg, me: Location?): String { val n = left(l, me); return listOfNotNull(if (n == 1) tr("Next stop", "Sıradaki durak") else if (n > 1) tr("$n stops left", "$n durak kaldı") else null, l.arr.takeIf { it.isNotBlank() }).joinToString(" · ") }
}

/** What the card is charged for one ride, in the card one has; with the student's price beside the full one, where there is one. */
internal fun rideFare(c: android.content.Context, r: Route, l: Leg): String? = Fares.of(c, r).firstOrNull { it.first === l }?.second?.let { f -> Fares.mine(c, f)?.let { v -> Fares.money(v, f.currency) + (if (Fares.who(c) == "full" && f.student != null && f.student < v) " · " + Fares.whoName("student") + " " + Fares.money(f.student, f.currency) else "") } }

/**
 * Over the map, on a way by public transport: at the first stop of a ride, or as soon as the phone moves along its road, it asks whether one is on it, with the line,
 * where it goes and what the card is charged. With the yes it is gone: from then on the card at the top says where to get off ([RideNow]). A yes also starts the way.
 */
@Composable
internal fun RideWatch(r: Route?, going: Boolean, me: Location?, ink: Color, glass: Color, shape: Shape, start: () -> Unit) {
    if (r == null || r.profile != "transit" || me == null) return
    val c = LocalContext.current
    // by the lines ridden, not the object: a way found again underway is the same trip
    val trip = RideNow.key(r)
    val on = RideNow.of(r); val since = RideNow.since; var done by remember(trip) { mutableIntStateOf(-1) }
    var ask by remember(trip) { mutableIntStateOf(-1) }; var fast by remember(trip) { mutableIntStateOf(0) }; var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun board(i: Int) { if (!going) start(); ask = -1; RideNow.set(r, i); now = System.currentTimeMillis() }
    LaunchedEffect(me.time, trip) {
        val la = me.latitude; val lo = me.longitude
        if (on >= 0) { val l = r.legs.getOrNull(on); if (l == null || MapNav.meters(la, lo, l.coords.last()[1], l.coords.last()[0]) < 50) { done = on; RideNow.off() } }
        else { val i = Rides.at(r, la, lo, done) ?: -1; ask = i
            // three fixes in a row at a vehicle's speed on the ride's road: nobody has to answer
            fast = if (i >= 0 && me.hasSpeed() && me.speed > 5f && Rides.along(r.legs[i], la, lo)) fast + 1 else 0
            if (fast >= 3 && going) board(i) }
    }
    if (on >= 0) LaunchedEffect(on) { while (true) { delay(20_000); now = System.currentTimeMillis() } }
    if (on >= 0 && going) return
    val i = if (on >= 0) on else ask; val l = r.legs.getOrNull(i) ?: return
    val fare = remember(r, i, Fares.city(c), Fares.far(c), Fares.who(c)) { rideFare(c, r, l) }
    // the live vehicle right here: its number on the door
    val here by androidx.compose.runtime.rememberUpdatedState(me)
    var plate by remember(trip, i) { mutableStateOf("") }
    LaunchedEffect(trip, i) { while (plate.isEmpty()) { plate = runCatching { Fleet.ofRides(c, listOf(l)) }.getOrDefault(emptyList()).flatMap { it.vehicles }.filter { !LiveAge.old(it, System.currentTimeMillis()) }.map { it to MapNav.meters(here.latitude, here.longitude, it.lat, it.lon) }.filter { it.second < 90 }.minByOrNull { it.second }?.first?.plate.orEmpty(); delay(20_000) } }
    Column(Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(shape).background(glass.copy(alpha = 1f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineBadge(l.line.ifBlank { MapProviders.kindName(l.mode) }, l.mode, color = l.color)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(if (on < 0) tr("Are you on it?", "Bindin mi?") else { val n = Rides.next(l, me.latitude, me.longitude); if (n < 0) "→ " + l.to else if (n == l.stopPts.lastIndex) tr("Get off: ", "İn: ") + l.to else l.stopPts[n].first }, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val left = if (on < 0) -1 else Rides.next(l, me.latitude, me.longitude).let { if (it < 0) -1 else l.stopPts.size - it }
                Text(listOfNotNull(if (on < 0) "→ " + l.headsign.ifBlank { l.to } else if (left > 0) tr("$left stops left", "$left durak kaldı") else null, if (on >= 0) tr("${(now - since) / 60000} min on board", "${(now - since) / 60000} dk oldu") else null, plate.takeIf { it.isNotBlank() }, fare).joinToString(" · "), color = ink.copy(alpha = .7f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (on < 0) Box(Modifier.size(42.dp).clip(shape).background(T.accent).clickable { board(i) }, contentAlignment = Alignment.Center) { PIcon("check", com.umutk.pulse.onAccent(T.accent), 20.dp) }
            Box(Modifier.size(42.dp).clickable { done = i; RideNow.off(); ask = -1 }, contentAlignment = Alignment.Center) { PIcon("close", ink, 16.dp) }
        }
    }
}
