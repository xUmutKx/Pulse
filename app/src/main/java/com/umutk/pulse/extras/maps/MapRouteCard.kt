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
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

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
 * the arrows turn the whole way round and the + between the last two rows adds a stop there.
 */
@Composable
internal fun RouteCard(start: Place?, stops: List<Place>, end: Place, ink: Color, glass: Color, shape: Shape, pick: (Int) -> Unit, add: () -> Unit, tight: Boolean = false, order: (List<Place?>) -> Unit) {
    val all: List<Place?> = listOf(start) + stops + end; val now by rememberUpdatedState(all); val put by rememberUpdatedState(order)
    val rowH = if (tight) 36.dp else 44.dp; val px = with(LocalDensity.current) { rowH.toPx() }
    var held by remember { mutableIntStateOf(-1) }; var moved by remember { mutableFloatStateOf(0f) }
    fun to(): Int = if (held < 0) -1 else (held + Math.round(moved / px)).coerceIn(0, now.size - 1)
    fun drop() { val a = held; val b = to(); held = -1; moved = 0f; if (a >= 0 && b >= 0 && a != b) put(now.toMutableList().also { it.add(b, it.removeAt(a)) }) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Row(Modifier.fillMaxWidth().clip(shape).background(glass).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Box(Modifier.size(42.dp, if (tight) rowH else 42.dp).clip(CircleShape).clickable { put(now.reversed()) }, contentAlignment = Alignment.Center) { MapGlyph("swap", ink, 22.dp) }
            }
            Column(Modifier.weight(1f).heightIn(max = rowH * (if (tight) 3 else 5)).verticalScroll(rememberScrollState(), enabled = held < 0)) {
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
                    // + rides on the line above the destination, between where from and where to: the new stop goes in right there
                    if (i < all.size - 1) Box(Modifier.fillMaxWidth().padding(start = 34.dp).height(1.dp).zIndex(if (i == all.size - 2) 2f else 0f).background(ink.copy(alpha = .1f)), contentAlignment = Alignment.Center) {
                        if (i == all.size - 2 && held < 0) Box(Modifier.requiredSize(28.dp).clip(if (T.material) CircleShape else shape).background(if (T.dark) Color(0xFF1C1D20) else Color(0xFFF4F5F7)).border(1.dp, ink.copy(alpha = .18f), if (T.material) CircleShape else shape).clickable { add() }, contentAlignment = Alignment.Center) { PIcon("add", ink, 16.dp) }
                    }
                }
            }
        }
    }
}

/** When to leave, as one small button beside the trip's length; it opens the day and the hour at once. */
@Composable
internal fun LeaveChip(at: Calendar?, zone: java.util.TimeZone, ink: Color, set: (Calendar?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val fmt = remember(zone) { java.text.SimpleDateFormat("EEE d MMM HH:mm", dateTongue()).apply { timeZone = zone } }
    Row(Modifier.clip(RoundedCornerShape(minOf(10.dp, T.radius))).background(if (at != null) T.accent.copy(alpha = .18f) else ink.copy(alpha = .08f)).clickable { open = true }.padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        PIcon("stopwatch", ink.copy(alpha = .8f), 15.dp)
        Text(at?.let { fmt.format(it.time) } ?: tr("Leave now", "Şimdi çık"), color = ink, fontSize = 13.sp, maxLines = 1, softWrap = false)
    }
    if (open) LeaveDialog(at, zone, { open = false }) { open = false; set(it) }
}
private fun dateTongue(): Locale = if (tr("en", "tr") == "tr") Locale("tr", "TR") else Locale.getDefault()

/** The days to come in a row, the hour and the minute on two wheels under them. */
@Composable
private fun LeaveDialog(at: Calendar?, zone: java.util.TimeZone, close: () -> Unit, set: (Calendar?) -> Unit) {
    val first = remember { Calendar.getInstance(zone).apply { if (at != null && at.timeInMillis > timeInMillis) timeInMillis = at.timeInMillis } }
    val days = remember { List(30) { i -> Calendar.getInstance(zone).apply { add(Calendar.DAY_OF_MONTH, i) } } }
    var day by remember { mutableIntStateOf(days.indexOfFirst { it.get(Calendar.DAY_OF_YEAR) == first.get(Calendar.DAY_OF_YEAR) }.coerceAtLeast(0)) }
    var hour by remember { mutableIntStateOf(first.get(Calendar.HOUR_OF_DAY)) }; var min by remember { mutableIntStateOf(first.get(Calendar.MINUTE)) }
    val name = remember(zone) { java.text.SimpleDateFormat("EEE", dateTongue()).apply { timeZone = zone } }; val month = remember(zone) { java.text.SimpleDateFormat("MMM", dateTongue()).apply { timeZone = zone } }
    val box = RoundedCornerShape(minOf(T.radius, 22.dp)); val cell = RoundedCornerShape(minOf(T.radius, 12.dp)); val on = com.umutk.pulse.onAccent(T.accent)
    androidx.compose.ui.window.Dialog(close) {
        Column(Modifier.fillMaxWidth().clip(box).background(T.panel.copy(alpha = 1f)).border(1.dp, T.line, box).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val row = androidx.compose.foundation.lazy.rememberLazyListState((day - 1).coerceAtLeast(0))
            androidx.compose.foundation.lazy.LazyRow(state = row, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(days.size) { i -> val d = days[i]; val lit = i == day
                    Column(Modifier.size(58.dp, 66.dp).clip(cell).background(if (lit) T.accent else T.text.copy(alpha = .06f)).clickable { day = i }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val c = if (lit) on else T.text
                        Text(if (i == 0) tr("Today", "Bugün") else name.format(d.time), color = c.copy(alpha = .85f), fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1)
                        Text("${d.get(Calendar.DAY_OF_MONTH)}", color = c, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text(month.format(d.time), color = c.copy(alpha = .75f), fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1)
                    }
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(170.dp, 46.dp).clip(cell).background(T.accent.copy(alpha = .16f)))
                Row(verticalAlignment = Alignment.CenterVertically) { Wheel(24, hour) { hour = it }; Text(":", color = T.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold); Wheel(60, min) { min = it } }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                com.umutk.pulse.PButton(tr("Now", "Şimdi")) { set(null) }
                com.umutk.pulse.PButton(tr("OK", "Tamam")) { set((days[day].clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, min); set(Calendar.SECOND, 0) }.takeIf { it.timeInMillis > System.currentTimeMillis() }) }
            }
        }
    }
}

/** Numbers from 0 to [n] - 1 that go round without an end; the one in the middle is the choice. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Wheel(n: Int, start: Int, pick: (Int) -> Unit) {
    val list = androidx.compose.foundation.lazy.rememberLazyListState(n * 500 + start - 1); val now by rememberUpdatedState(pick); val go = androidx.compose.runtime.rememberCoroutineScope()
    val mid by remember { androidx.compose.runtime.derivedStateOf { val l = list.layoutInfo; val m = (l.viewportStartOffset + l.viewportEndOffset) / 2; l.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - m) }?.index ?: (n * 500 + start) } }
    androidx.compose.runtime.LaunchedEffect(mid) { now(mid % n) }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.size(78.dp, 138.dp), list, flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(list)) {
        items(n * 1000) { i ->
            Box(Modifier.fillMaxWidth().height(46.dp).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { go.launch { list.animateScrollToItem((i - 1).coerceAtLeast(0)) } }, contentAlignment = Alignment.Center) {
                Text("%02d".format(i % n), color = T.text.copy(alpha = if (i == mid) 1f else .38f), fontSize = if (i == mid) 26.sp else 20.sp, fontWeight = if (i == mid) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}
