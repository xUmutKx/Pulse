package com.umutk.pulse.extras.maps

import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.tr
import java.util.Calendar
import java.util.Locale

/** The points of a route in their order: null is the person's own place. Kept apart from the drawing, so that turning and moving is one thing. */
internal object RoutePoints {
    /** The person's own place, once it stands anywhere but at the start: there it has to be a point like the others. */
    private var mine: Place? = null
    fun isMine(p: Place?) = p == null || p === mine
    private fun point(p: Place?, me: Location?): Place? = p ?: mine?.takeIf { me == null || it.lat == me.latitude && it.lon == me.longitude } ?: me?.let { Place(tr("My location", "Konumum"), "", it.latitude, it.longitude).also { n -> mine = n } }

    /** [l] as start, stops and end; null when the own place is needed and not known. */
    fun split(l: List<Place?>, me: Location?): Triple<Place?, List<Place>, Place>? {
        if (l.size < 2) return null
        val rest = l.drop(1).map { point(it, me) ?: return null }
        return Triple(l[0].takeIf { !isMine(it) }, rest.dropLast(1), rest.last())
    }
}

/**
 * Where from, over which stops, where to, on top of the map: a press on a row changes it, the handle (or holding the row) moves it to another place in the order,
 * the arrows turn the whole way round and + adds a stop before the end.
 */
@Composable
internal fun RouteCard(start: Place?, stops: List<Place>, end: Place, ink: Color, glass: Color, shape: Shape, pick: (Int) -> Unit, add: () -> Unit, order: (List<Place?>) -> Unit) {
    val all: List<Place?> = listOf(start) + stops + end; val now by rememberUpdatedState(all); val put by rememberUpdatedState(order)
    val rowH = 44.dp; val px = with(LocalDensity.current) { rowH.toPx() }
    var held by remember { mutableIntStateOf(-1) }; var moved by remember { mutableFloatStateOf(0f) }
    fun to(): Int = if (held < 0) -1 else (held + Math.round(moved / px)).coerceIn(0, now.size - 1)
    fun drop() { val a = held; val b = to(); held = -1; moved = 0f; if (a >= 0 && b >= 0 && a != b) put(now.toMutableList().also { it.add(b, it.removeAt(a)) }) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clip(shape).background(glass).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).clickable { put(now.reversed()) }, contentAlignment = Alignment.Center) { MapGlyph("swap", ink, 22.dp) }
            Column(Modifier.weight(1f).heightIn(max = rowH * 5).verticalScroll(rememberScrollState(), enabled = held < 0)) {
                all.forEachIndexed { i, p ->
                    val aim = to()
                    // the others make room for the one that is held
                    val slide = if (held < 0) 0f else if (i == held) moved.coerceIn(-held * px, (all.size - 1 - held) * px) else if (i in (held + 1)..aim) -px else if (i in aim until held) px else 0f
                    Row(Modifier.fillMaxWidth().height(rowH).zIndex(if (i == held) 1f else 0f).graphicsLayer { translationY = slide }
                        .then(if (i == held) Modifier.clip(RoundedCornerShape(10.dp)).background(if (T.dark) Color(0xFF26282C) else Color(0xFFE9EBEE)) else Modifier)
                        .pointerInput(i) { detectDragGesturesAfterLongPress({ held = i; moved = 0f }, { drop() }, { held = -1; moved = 0f }) { c, d -> c.consume(); moved += d.y } }
                        .clickable { pick(i) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            if (i == 0) PIcon(if (RoutePoints.isMine(p)) "myLocation" else "location", T.accent, 19.dp)
                            else if (i == all.size - 1) PIcon(if (RoutePoints.isMine(p)) "myLocation" else "location", Color(0xFFE5484D), 20.dp)
                            else Box(Modifier.size(19.dp).border(1.5.dp, ink.copy(alpha = .7f), CircleShape), contentAlignment = Alignment.Center) { Text("$i", color = ink, fontSize = 10.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                        Text(if (RoutePoints.isMine(p)) tr("My location", "Konumum") else p!!.name, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (i in 1 until all.size - 1) Box(Modifier.size(34.dp).clickable { put(now.filterIndexed { k, _ -> k != i }) }, contentAlignment = Alignment.Center) { PIcon("close", ink.copy(alpha = .7f), 15.dp) }
                        Box(Modifier.size(38.dp, rowH).pointerInput(i) { detectVerticalDragGestures({ held = i; moved = 0f }, { drop() }, { held = -1; moved = 0f }) { c, d -> c.consume(); moved += d } }, contentAlignment = Alignment.Center) { MapGlyph("grip", ink.copy(alpha = .6f), 20.dp) }
                    }
                    if (i < all.size - 1) Box(Modifier.fillMaxWidth().padding(start = 34.dp).height(1.dp).background(ink.copy(alpha = .1f)))
                }
            }
        }
        Box(Modifier.size(44.dp).clip(if (T.material) CircleShape else shape).background(glass).clickable { add() }, contentAlignment = Alignment.Center) { PIcon("add", ink, 21.dp) }
    }
}

/** When to leave, as one small button beside the trip's length; its menu has now, half an hour, an hour and any other moment. */
@Composable
internal fun LeaveChip(at: Calendar?, zone: java.util.TimeZone, ink: Color, set: (Calendar?) -> Unit) {
    val ctx = LocalContext.current; var open by remember { mutableStateOf(false) }
    val fmt = remember(zone) { java.text.SimpleDateFormat("EEE d MMM HH:mm", if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.getDefault()).apply { timeZone = zone } }
    fun soon(min: Int) { set(Calendar.getInstance(zone).apply { add(Calendar.MINUTE, min) }) }
    fun other() {
        val c = Calendar.getInstance(zone).apply { if (at != null) timeInMillis = at.timeInMillis }
        val days = android.app.DatePickerDialog(ctx, { _, y, mo, d ->
            // a moment that is over already is now
            android.app.TimePickerDialog(ctx, { _, h, mi -> set(Calendar.getInstance(zone).apply { clear(); set(y, mo, d, h, mi, 0) }.takeIf { it.timeInMillis > System.currentTimeMillis() }) },
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(ctx)).show()
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        days.datePicker.minDate = System.currentTimeMillis() - 1000L; days.show()
    }
    Box {
        Row(Modifier.clip(RoundedCornerShape(if (T.radius > 10.dp) 10.dp else T.radius)).background(if (at != null) T.accent.copy(alpha = .18f) else ink.copy(alpha = .08f)).clickable { open = true }.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            PIcon("stopwatch", ink.copy(alpha = .8f), 15.dp)
            Text(at?.let { fmt.format(it.time) } ?: tr("Leave now", "Şimdi çık"), color = ink, fontSize = 13.sp, maxLines = 1, softWrap = false)
            PIcon("down", ink.copy(alpha = .7f), 12.dp)
        }
        ThemedMenu(open, { open = false }) {
            ThemedMenuItem(tr("Leave now", "Şimdi çık"), { open = false; set(null) }, checked = at == null)
            ThemedMenuItem("+30 " + tr("min", "dk"), { open = false; soon(30) })
            ThemedMenuItem("+1 " + tr("h", "sa"), { open = false; soon(60) })
            ThemedMenuItem(tr("Pick a time", "Saat seç"), { open = false; other() }, iconKey = "stopwatch")
        }
    }
}
