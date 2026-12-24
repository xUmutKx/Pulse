package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr

/*
 * A transit trip told step by step, the way one makes it: walk there (its turns unfold), get on this line at this stop at this time, the stops on
 * the way (they unfold), get off here, change... Every ride has its own colour down the side; a walk is dotted.
 */

/** The picture of what a step of a transit trip is: walking, or the vehicle to take. */
@Composable
internal fun TripGlyph(r: Route, st: RouteStep, tint: Color, size: Dp) {
    val mode = r.legs.getOrNull(st.leg)?.mode ?: "walk"
    MapGlyph(glyphOf(mode), tint, size)
}

internal fun glyphOf(mode: String) = when (mode) {
    "walk" -> "walk"; "car" -> "car"; "ferry" -> "ferry"
    "subway", "light_rail", "monorail", "marmaray", "train", "tram", "funicular" -> "rail"
    else -> "bus"
}

private fun colorOf(l: Leg): Color = runCatching { Color(android.graphics.Color.parseColor(legHex(l))) }.getOrDefault(transitColor(l.mode))
private fun metres(l: Leg): Double = l.coords.zipWithNext { a, b -> Tekulas.m(a[1], a[0], b[1], b[0]) }.sum()

/** The line down the side: solid in the ride's colour, dotted for a walk. */
@Composable
private fun Rail(color: Color, dotted: Boolean, modifier: Modifier) = Canvas(modifier) {
    val x = size.width / 2
    if (dotted) drawLine(color, Offset(x, 2.dp.toPx()), Offset(x, size.height), 4.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(.1f, 9.dp.toPx())))
    else drawLine(color, Offset(x, 0f), Offset(x, size.height), 6.dp.toPx())
}

/** A stop where one gets on or off: its time, its dot on the line and its name. */
@Composable
private fun StopRow(time: String, name: String, color: Color, ink: Color, icon: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(time, color = ink.copy(alpha = .75f), fontSize = 12.sp, maxLines = 1, modifier = Modifier.width(50.dp))
        Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
            if (icon != null) PIcon(icon, ink, 18.dp)
            else Box(Modifier.size(14.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) { Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White)) }
        }
        Spacer(Modifier.width(10.dp))
        Text(name, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

/** What happens between two stops, beside the line. */
@Composable
private fun Between(color: Color, dotted: Boolean, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Spacer(Modifier.width(50.dp))
        Rail(color, dotted, Modifier.width(22.dp).fillMaxHeight())
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

/** The ways there by transit, one under the other: the lines ridden, when it leaves and arrives, how long it takes. Three are shown, the rest on a tap; a tap on one draws it. */
@Composable
internal fun TripChoices(all: List<Route>, now: Route, ink: Color, pick: (Route) -> Unit) {
    if (all.size < 2) return
    var open by remember(all) { mutableStateOf(false) }
    val shown = if (open) all else all.take(3).let { l -> if (all.any { it === now } && l.none { it === now }) l.take(2) + now else l }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shown.forEach { c ->
            val on = c === now; val rides = c.legs.filter { it.mode != "walk" }
            val dep = rides.firstOrNull()?.dep.orEmpty(); val arr = rides.lastOrNull()?.arr.orEmpty()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (on) T.accent.copy(alpha = .16f) else ink.copy(alpha = .06f)).clickable { pick(c) }.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rides.take(3).forEach { l -> MapGlyph(glyphOf(l.mode), ink, 16.dp); LineBadge(l.line.ifBlank { MapProviders.kindName(l.mode) }, l.mode, color = l.color) }
                        if (rides.size > 3) Text("+${rides.size - 3}", color = ink.copy(alpha = .7f), fontSize = 12.sp)
                    }
                    if (dep.isNotBlank()) Text(if (arr.isNotBlank()) "$dep – $arr" else dep, color = ink.copy(alpha = .75f), fontSize = 12.sp, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp)); Text(MapNav.timeText(c.seconds), color = if (on) T.accent else ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
        if (all.size > 3) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 4.dp), contentAlignment = Alignment.Center) { PIcon(if (open) "up" else "down", ink.copy(alpha = .6f), 16.dp) }
    }
}

@Composable
internal fun TripSteps(r: Route, ink: Color) {
    Column(Modifier.fillMaxWidth()) {
        // when one sets off: written on the first step ("14:05 · Walk...")
        val start = remember(r) { r.steps.firstOrNull()?.text?.substringBefore(" · ", "")?.takeIf { it.length <= 7 && ':' in it }.orEmpty() }
        val end = remember(r) { r.steps.lastOrNull()?.text?.substringBefore(" · ", "")?.takeIf { it.length <= 7 && ':' in it }.orEmpty() }
        StopRow(start, tr("Start", "Başlangıç"), ink, ink, "location")
        r.legs.forEachIndexed { i, l ->
            if (l.mode == "walk" || l.mode == "car") {
                // a change on the same platform is no walk worth a line
                val m = metres(l)
                if (m < 25 && i > 0 && i < r.legs.size - 1) { Between(ink.copy(alpha = .35f), true) { Text(tr("Change here", "Burada aktarma"), color = ink.copy(alpha = .7f), fontSize = 12.sp) } }
                else {
                    var open by remember(r, i) { mutableStateOf(false) }
                    Between(ink.copy(alpha = .45f), true) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (l.walk.size > 1) Modifier.clickable { open = !open } else Modifier), verticalAlignment = Alignment.CenterVertically) {
                            MapGlyph(glyphOf(l.mode), ink, 18.dp); Spacer(Modifier.width(8.dp))
                            Text((if (l.mode == "car") tr("Taxi", "Taksi") else tr("Walk", "Yürü")) + " " + MapNav.timeText(l.seconds) + " · " + MapNav.distText(m), color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            if (l.walk.size > 1) PIcon(if (open) "up" else "down", ink.copy(alpha = .6f), 16.dp)
                        }
                        if (open) l.walk.forEach { st ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (st.type == "arrive") PIcon("location", ink.copy(alpha = .7f), 15.dp) else PIcon("back", ink.copy(alpha = .7f), 15.dp, Modifier.rotate(MapNav.turnAngle(st)))
                                Spacer(Modifier.width(8.dp)); Text(st.text, color = ink.copy(alpha = .8f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                val c = colorOf(l); var open by remember(r, i) { mutableStateOf(false) }
                val mid = l.stopPts.drop(1).dropLast(1).map { it.first }.filter { it.isNotBlank() }
                StopRow(l.dep, l.from.ifBlank { tr("Stop", "Durak") }, c, ink)
                Between(c, false) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MapGlyph(glyphOf(l.mode), ink, 18.dp); Spacer(Modifier.width(8.dp))
                        LineBadge(l.line.ifBlank { MapProviders.kindName(l.mode) }, l.mode, color = l.color)
                        if (l.headsign.isNotBlank()) { Spacer(Modifier.width(8.dp)); Text("→ " + l.headsign, color = ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                    val n = if (l.stops > 0) l.stops else mid.size + 1
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (mid.isNotEmpty()) Modifier.clickable { open = !open } else Modifier), verticalAlignment = Alignment.CenterVertically) {
                        Text((if (l.stops > 0 || mid.isNotEmpty()) tr(if (n == 1) "1 stop" else "$n stops", "$n durak") + " · " else "") + MapNav.timeText(l.seconds), color = ink.copy(alpha = .7f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if (mid.isNotEmpty()) PIcon(if (open) "up" else "down", ink.copy(alpha = .6f), 16.dp)
                    }
                    if (open) mid.forEach { s -> Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(5.dp).clip(CircleShape).background(c)); Spacer(Modifier.width(8.dp)); Text(s, color = ink.copy(alpha = .8f), fontSize = 12.sp) } }
                }
                StopRow(l.arr, tr("Get off: ", "İn: ") + l.to.ifBlank { tr("Stop", "Durak") }, c, ink)
            }
        }
        StopRow(end, tr("Arrive", "Varış"), ink, ink, "flag")
    }
}
