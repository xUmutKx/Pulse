package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import java.util.Calendar
import java.util.TimeZone

/**
 * The finger on a sheet's list also moves the sheet: up until it is at its tallest and only then through the list, down again once the list is back at its top.
 * [room]: how many pixels it may still grow; [by]: moves it (down is positive); [now]: how far it has been moved; [rest]: the finger is off.
 */
internal class SheetScroll(private val room: () -> Float, private val now: () -> Float, private val by: (Float) -> Unit, private val rest: () -> Unit) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val y = if (available.y < 0) maxOf(available.y, -room()) else if (now() < 0) minOf(available.y, -now()) else 0f
        if (y == 0f) return Offset.Zero
        by(y); return Offset(0f, y)
    }
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0) return Offset.Zero
        by(available.y); return Offset(0f, available.y)
    }
    override suspend fun onPreFling(available: Velocity): Velocity { if (now() == 0f) return Velocity.Zero; rest(); return available }
}

/**
 * A way by public transport, in one scrolling sheet: the trip's head and when to leave, then every way there as a full row (the lines, leaving and arriving, how long,
 * how much of it on foot). A row opens in place: its steps, one under the other. Nothing scrolls inside anything else, and the start button stays below it all.
 */
@Composable
internal fun ColumnScope.TripSheet(r: Route?, busy: Boolean, leaveAt: Calendar?, zone: TimeZone, ink: Color, scroll: NestedScrollConnection, again: () -> Unit, pick: (Route) -> Unit,
    options: (@Composable () -> Unit)?, other: @Composable (Route) -> Unit, head: @Composable () -> Unit) {
    // while a new time is planned the old answer is not left standing under it
    val all = if (busy || r == null) emptyList() else r.choices.ifEmpty { if (r.profile == "transit" && r.legs.any { it.mode != "walk" }) listOf(r) else emptyList() }
    val marks = remember(all) { TripRank.marks(all.map { it.facts(leaveAt?.timeInMillis ?: it.leaves) }) }
    var open by remember(all) { mutableStateOf(all.singleOrNull()) }
    val list = rememberLazyListState(); val first = 1 + (if (options != null) 1 else 0)
    // what was opened begins at its top
    LaunchedEffect(open) { if (open != null && all.size > 1) list.scrollToItem(0) }
    LaunchedEffect(all) { if (all.size > 1 && list.firstVisibleItemIndex >= first) list.scrollToItem(0) }
    // one way chosen out of several: it stands alone in the sheet until it is closed again
    val alone = open != null && all.size > 1
    androidx.activity.compose.BackHandler(alone) { open = null }
    LazyColumn(Modifier.fillMaxWidth().weight(1f).nestedScroll(scroll), list, contentPadding = PaddingValues(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!alone) item("head") { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { head() } }
        if (options != null && !alone) item("options") { options() }
        if (busy) items(3) { Box(Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = .06f)), contentAlignment = Alignment.Center) { if (it == 0) Text("…", color = ink.copy(alpha = .6f), fontSize = 18.sp) } }
        else if (all.isEmpty()) item("none") { if (r != null) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { other(r) }
            else Row(Modifier.fillMaxWidth().clickable { again() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { PIcon("refresh", ink, 18.dp); Text(tr("No connection found", "Bağlantı bulunamadı"), color = ink.copy(alpha = .75f), fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp)) } }
        itemsIndexed(all) { i, c ->
            if (alone && c !== open) return@itemsIndexed
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (c === r) T.accent.copy(alpha = .16f) else ink.copy(alpha = .06f))) {
                TripRow(c, if (alone) emptySet() else marks.getOrNull(i).orEmpty(), c === r, open === c, ink, zone) { if (c !== r) pick(c); open = if (open === c && all.size > 1) null else c }
                if (open === c) Column(Modifier.padding(horizontal = 10.dp).padding(bottom = 10.dp)) { FareBlock(c, ink); TripSteps(c, ink) }
            }
        }
        if (all.isNotEmpty() && !alone) item("fares") { FareSetting(ink) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripRow(c: Route, best: Set<String>, on: Boolean, open: Boolean, ink: Color, zone: TimeZone, click: () -> Unit) {
    val soft = ink.copy(alpha = .75f); val walk = c.legs.filter { it.mode == "walk" }.sumOf { it.seconds }
    Column(Modifier.fillMaxWidth().clickable { click() }.padding(horizontal = 10.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            // the lines go on in a second row when one is not enough: none is ever cut
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                c.legs.filter { it.mode != "walk" }.forEach { l -> Row(verticalAlignment = Alignment.CenterVertically) { MapGlyph(glyphOf(l.mode), ink, 16.dp); Spacer(Modifier.width(5.dp)); LineBadge(l.line.ifBlank { MapProviders.kindName(l.mode) }, l.mode, color = l.color) } }
            }
            Spacer(Modifier.width(10.dp)); Text(MapNav.timeText(c.seconds), color = if (on) T.accent else ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (c.leaves > 0) Text(day(c.leaves, zone) + (if (c.about) "~" else "") + c.clock(c.leaves) + " – " + c.clock(c.arrives), color = soft, fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.width(12.dp)); MapGlyph("walk", soft, 15.dp); Spacer(Modifier.width(3.dp)); Text(MapNav.timeText(walk), color = soft, fontSize = 13.sp, maxLines = 1)
            FareTag(c, ink); Spacer(Modifier.weight(1f)); PIcon(if (open) "close" else "down", ink.copy(alpha = .55f), 15.dp)
        }
        if (best.isNotEmpty()) Text(best.joinToString(" · ") { when (it) { "fast" -> tr("Fastest", "En hızlı"); "direct" -> tr("Fewest changes", "En az aktarma"); else -> tr("Least walking", "En az yürüme") } }, color = T.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** The day before the hour, when it is not today there. */
private fun day(t: Long, zone: TimeZone): String {
    fun of(x: Long) = Calendar.getInstance(zone).apply { timeInMillis = x }.let { it.get(Calendar.YEAR) * 400 + it.get(Calendar.DAY_OF_YEAR) }
    if (of(t) == of(System.currentTimeMillis())) return ""
    return java.text.SimpleDateFormat("EEE d MMM", if (tr("en", "tr") == "tr") java.util.Locale("tr", "TR") else java.util.Locale.getDefault()).apply { timeZone = zone }.format(java.util.Date(t)) + "  "
}
