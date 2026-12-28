package com.umutk.pulse.extras.maps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

private fun lineColour(l: MLine): Color = l.color.takeIf { it.isNotBlank() }?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: transitColor(l.kind)

/** The stop that is open, and whether the stops are on the map (a switch among the layers). */
internal class StopHold(private val sp: android.content.SharedPreferences) {
    var at by mutableStateOf<MStop?>(null); private var shown by mutableStateOf(sp.getBoolean("stops", true))
    var on: Boolean get() = shown; set(v) { shown = v; sp.edit().putBoolean("stops", v).apply(); if (!v) at = null }
}

/**
 * A stop that was tapped: what is coming on top (its line, where it goes, in how many minutes; green while it is seen on the road, a clock when only the timetable
 * says so), under it every line that stops there. A line opens in the same card: the whole of it on the map with its stops and its vehicles, and the arrow leads back.
 */
@Composable
internal fun StopCard(stop: MStop, map: MapLibreMap?, style: Style?, glass: Color, ink: Color, modifier: Modifier, go: (Place) -> Unit, open: (MStop) -> Unit, close: () -> Unit) {
    val ctx = LocalContext.current; val dens = LocalDensity.current.density; val high = LocalConfiguration.current.screenHeightDp
    var soon by remember(stop) { mutableStateOf<List<StopSoon>>(emptyList()) }; var lines by remember(stop) { mutableStateOf<List<MLine>>(emptyList()) }; var done by remember(stop) { mutableStateOf(false) }
    var line by remember(stop) { mutableStateOf<MLine?>(null) }; var again by remember(stop) { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val soft = ink.copy(alpha = .65f)
    LaunchedEffect(stop, again) { done = false; StopNet.follow(ctx, stop) { a, b, d -> soon = a; if (b.isNotEmpty()) lines = b; done = d; now = System.currentTimeMillis() } }
    LaunchedEffect(stop) { while (true) { delay(10_000); now = System.currentTimeMillis() } }
    DisposableEffect(style, stop) { MapStops.mark(style, stop, dens); onDispose { MapStops.mark(style, null, dens) } }
    BackHandler { if (line != null) line = null else close() }
    Column(modifier.fillMaxWidth().padding(12.dp).heightIn(max = (high * .46f).dp).clip(RoundedCornerShape(T.radius.coerceAtMost(22.dp))).background(glass).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {}.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val l = line
        if (l != null) { LineView(l, stop, map, style, ink, { line = null }, open, close); return@Column }
        Row(verticalAlignment = Alignment.CenterVertically) {
            when (stop.kind) { "bus" -> BusGlyph(size = 26.dp); "ferry" -> MapGlyph("ferry", transitColor("ferry"), 26.dp); else -> MapGlyph("rail", transitColor(if (stop.kind == "tram") "tram" else "subway"), 26.dp) }
            Text(stop.name.ifBlank { tr("Stop", "Durak") }, color = ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            Box(Modifier.size(38.dp).clickable { go(Place(stop.name.ifBlank { tr("Stop", "Durak") }, "", stop.lat, stop.lon)) }, contentAlignment = Alignment.Center) { MapGlyph("road", ink, 21.dp) }
            Box(Modifier.size(38.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
        }
        var all by remember(stop) { mutableStateOf(false) }
        // what has gone by since the last answer leaves the list on its own
        val coming = soon.filter { it.at > now - 30_000L }
        LazyColumn(Modifier.fillMaxWidth().weight(1f, false)) {
            if (coming.isEmpty()) item("none") { Text(if (done) tr("Nothing is coming now", "Şu an yaklaşan araç yok") else "…", color = soft, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)) }
            items(if (all) coming.take(40) else coming.take(5)) { x -> SoonRow(x, now, ink) { line = x.line } }
            if (coming.size > 5) item("more") { Box(Modifier.fillMaxWidth().height(28.dp).clickable { all = !all }, contentAlignment = Alignment.Center) { PIcon(if (all) "up" else "down", soft, 16.dp) } }
            if (lines.isNotEmpty()) item("rule") { Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(ink.copy(alpha = .14f))) }
            items(lines, key = { it.src + it.id + it.short + it.name }) { x ->
                Row(Modifier.fillMaxWidth().clickable { line = x }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    LineBadge(x.short, x.kind, Modifier.widthIn(max = 110.dp), x.color)
                    Text(x.name, color = ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                    if (x.every > 0) Text(tr("every ${x.every} min", "${x.every} dk'da bir"), color = soft, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(end = 6.dp))
                    PIcon("chevron", soft, 14.dp, Modifier.rotate(-90f))
                }
            }
            if (done && lines.isEmpty()) item("again") { Row(Modifier.fillMaxWidth().clickable { again++ }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("refresh", ink, 18.dp); Text(tr("No lines found", "Hat bulunamadı"), color = soft, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp)) } }
        }
    }
}

@Composable
private fun SoonRow(x: StopSoon, now: Long, ink: Color, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { click() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        LineBadge(x.line.short, x.line.kind, Modifier.widthIn(max = 110.dp), x.line.color)
        Text(x.toward, color = ink.copy(alpha = .85f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        val m = ((x.at - now) / 60_000L).toInt(); val green = Color(0xFF1E9E5A)
        if (x.live) Box(Modifier.size(8.dp).clip(CircleShape).background(green)) else PIcon("stopwatch", ink.copy(alpha = .55f), 14.dp)
        val clock = remember(x.at / 60_000L) { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(x.at)) }
        Text(if (m <= 0) tr("now", "geldi") else if (m < 60) tr("$m min", "$m dk") else clock, color = if (x.live) green else ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
    }
}

/** A line in the stop's card: drawn whole on the map, both ways to choose from, its vehicles where somebody sends them, and its stops. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.LineView(l: MLine, stop: MStop, map: MapLibreMap?, style: Style?, ink: Color, back: () -> Unit, open: (MStop) -> Unit, close: () -> Unit) {
    val ctx = LocalContext.current; val dens = LocalDensity.current.density; val col = remember(l) { lineColour(l) }; val soft = ink.copy(alpha = .65f)
    var ways by remember(l) { mutableStateOf<List<LineWay>?>(null) }; var side by remember(l) { mutableIntStateOf(0) }; var buses by remember(l) { mutableStateOf<List<Tekulas.Vehicle>?>(null) }
    // where the map was: it goes back there with the arrow
    val before = remember(l) { map?.cameraPosition }
    LaunchedEffect(l) { ways = StopNet.ways(ctx, l, stop) }
    val way = ways?.getOrNull(side) ?: ways?.firstOrNull()
    fun whole(w: LineWay) { val dm = map; if (dm != null && MapDock.side > 0) { MapDock.fit(dm, w.path.ifEmpty { w.stops.map { doubleArrayOf(it.lon, it.lat) } }.map { LatLng(it[1], it[0]) }, 900); return }; val b = LatLngBounds.Builder(); (w.path.ifEmpty { w.stops.map { doubleArrayOf(it.lon, it.lat) } }).forEach { b.include(LatLng(it[1], it[0])) }
        val pad = (44 * dens).toInt(); val low = (ctx.resources.displayMetrics.heightPixels * .5f).toInt()
        runCatching { map?.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), pad, pad * 2, pad, low), 900) } }
    LaunchedEffect(style, way) { val w = way ?: return@LaunchedEffect
        runCatching { TransitMap.line(style, w.path, w.stops.map { Triple(it.name, it.lat, it.lon) }, col); MapStops.faint(style, true) } }
    LaunchedEffect(way) { way?.let { whole(it) } }
    LaunchedEffect(l, style, ways == null) { val all = ways ?: return@LaunchedEffect
        var none = 0
        while (true) { val got = StopNet.vehicles(ctx, l) ?: break
            // an answer that comes empty right after there were some is not believed at once
            none = if (got.isEmpty()) none + 1 else 0; val v = if (got.isEmpty() && none < 3) buses.orEmpty() else got
            buses = v; runCatching { TransitMap.vehicles(style, v, col, l.short, all.map { it.path }, kind = l.kind) }; delay(if (l.src == "t") 8_000 else 15_000) } }
    DisposableEffect(style) { onDispose { TransitMap.clear(style); MapStops.faint(style, false) } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clickable { before?.let { c -> runCatching { map?.animateCamera(CameraUpdateFactory.newCameraPosition(c), 700) } }; back() }, contentAlignment = Alignment.Center) { PIcon("back", ink, 20.dp) }
        Spacer(Modifier.size(6.dp)); LineBadge(l.short, l.kind, Modifier.widthIn(max = 130.dp), l.color)
        Text(l.name, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        if (way != null) Box(Modifier.size(36.dp).clickable { whole(way) }, contentAlignment = Alignment.Center) { PIcon("fullscreen", ink, 20.dp) }
        Box(Modifier.size(36.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 18.dp) }
    }
    if (way == null) { Text(if (ways == null) "…" else tr("The line could not be read", "Hat alınamadı"), color = soft, fontSize = 13.sp); return }
    if ((ways?.size ?: 0) > 1) Row(Modifier.fillMaxWidth().clickable { side = (side + 1) % (ways?.size ?: 1) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("sort", T.accent, 18.dp); Text(way.label, color = ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp)) }
    buses?.let { b -> if (b.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF1E9E5A))); Text(tr("${b.size} live", "${b.size} araç canlı"), color = soft, fontSize = 12.sp, modifier = Modifier.padding(start = 7.dp)) } }
    val here = remember(way, stop) { way.stops.indices.minByOrNull { StopData.m(stop.lat, stop.lon, way.stops[it].lat, way.stops[it].lon) }?.takeIf { StopData.m(stop.lat, stop.lon, way.stops[it].lat, way.stops[it].lon) < 120 } ?: -1 }
    val list = rememberLazyListState(); LaunchedEffect(way) { if (here > 1) list.scrollToItem(here - 1) }
    LazyColumn(Modifier.fillMaxWidth().weight(1f, false), list) {
        itemsIndexed(way.stops) { i, s ->
            Row(Modifier.fillMaxWidth().clickable { if (i != here) { val n = MapStops.near(s.name, s.lat, s.lon, s.kind); runCatching { map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(n.lat, n.lon), 16.5), 700) }; open(n) } else { before?.let { c -> runCatching { map?.animateCamera(CameraUpdateFactory.newCameraPosition(c), 700) } }; back() } }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(if (i == here) 15.dp else 9.dp).clip(CircleShape).background(col)); if (i == here) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White)) }
                Text(s.name.ifBlank { "•" }, color = ink, fontSize = 14.sp, fontWeight = if (i == here) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp))
            }
        }
    }
}
