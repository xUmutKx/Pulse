package com.umutk.pulse.extras.maps

import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Where one goes and the way there. While one is under way ([on]) neither can be lost: whatever is opened on the map (a building, a stop, a pharmacy, a search)
 * is only looked at ([peek]), and the way stays until it is ended or a new one is found.
 */
internal class NavHold {
    private var under by mutableStateOf(false); private var to by mutableStateOf<Place?>(null); private var way by mutableStateOf<Route?>(null)
    /** A place that was touched on the way. */ var peek by mutableStateOf<Place?>(null)
    var on: Boolean get() = under; set(v) { under = v; if (!v) peek = null }
    var place: Place? get() = to; set(v) { if (under && to != null) { if (v !== to) peek = v } else to = v }
    var route: Route? get() = way; set(v) { if (v != null || !under) way = v }
}

/** The stops on the way and the place looked at, as dots on the map. */
internal object NavStops {
    private const val ID = "pulse-nav-stops"
    fun show(s: Style, stops: List<Place>, peek: Place?) { runCatching {
        val f = JSONArray(); for (p in stops + listOfNotNull(peek)) f.put(JSONObject().put("type", "Feature").put("properties", JSONObject()).put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(p.lon).put(p.lat))))
        val j = JSONObject().put("type", "FeatureCollection").put("features", f).toString(); val src = s.getSource(ID) as? GeoJsonSource
        if (src != null) src.setGeoJson(j) else if (f.length() > 0) { s.addSource(GeoJsonSource(ID, j)); s.addLayer(CircleLayer(ID, ID).withProperties(PropertyFactory.circleRadius(8f), PropertyFactory.circleColor("#FF7A1A"), PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(3f))) } } }
}

/** Under the turn card: the places on the way in their order and the last one, each with its cross. A touch on a later one brings it to the front. Nothing when there is no stop. */
@Composable
internal fun NavStopsRow(stops: List<Place>, dest: Place?, amoled: Boolean, first: (Int) -> Unit, off: (Int) -> Unit) {
    if (stops.isEmpty()) return
    Row(Modifier.padding(top = 6.dp).fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        stops.forEachIndexed { i, s -> Row(Modifier.clip(RoundedCornerShape(17.dp)).background(if (amoled) Color.Black else Color(0xFF0B5D3B)).clickable(enabled = i > 0) { first(i) }.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            MapGlyph("pinplus", Color(0xFFFFB067), 16.dp); Text(s.name, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp).padding(start = 5.dp))
            Box(Modifier.size(34.dp).clickable { off(i) }, contentAlignment = Alignment.Center) { PIcon("close", Color.White.copy(alpha = .8f), 13.dp) } } }
        if (dest != null) Row(Modifier.clip(RoundedCornerShape(17.dp)).background(if (amoled) Color.Black else Color(0xFF0B5D3B)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { MapGlyph("flag", Color.White, 16.dp); Text(dest.name, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp).padding(start = 5.dp)) }
    }
}

/**
 * A place touched while under way, over the time card: its name, how far it is, how much longer the trip gets, and the button that puts it on the way first.
 * Opened (a touch or a pull up) it also has its stars, pictures and hours.
 */
@Composable
internal fun NavPeek(p: Place, me: Location?, stops: List<Place>, dest: Place?, r: Route, left: Double, profile: String, tolls: Boolean, ink: Color, glass: Color, shape: Shape, accent: Color, street: () -> Unit, close: () -> Unit, add: () -> Unit) {
    var open by remember(p) { mutableStateOf(false) }; var more by remember(p) { mutableStateOf<Double?>(null) }; val on = stops.any { it === p }
    val h = LocalConfiguration.current.screenHeightDp
    // how much longer it takes by way of this place
    LaunchedEffect(p) { val a = me ?: return@LaunchedEffect; val d = dest ?: return@LaunchedEffect; if (profile == "transit") return@LaunchedEffect
        more = RouteWays.route(Trip(a.latitude to a.longitude, listOf(p) + stops, d, null, tolls), profile, null, false)?.let { (it.seconds - left).coerceAtLeast(0.0) } }
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).heightIn(max = (h * .5f).dp).clip(shape).background(glass).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.pointerInput(p) { var dy = 0f; detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = { if (dy < -30) open = true else if (dy > 30) { if (open) open = false else close() } }) { _, d -> dy += d } }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.name, color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = if (open) 3 else 1, overflow = TextOverflow.Ellipsis)
                val far = me?.let { MapNav.distText(MapNav.meters(it.latitude, it.longitude, p.lat, p.lon)) }
                Row(verticalAlignment = Alignment.CenterVertically) { Text(listOfNotNull(far, p.detail.takeIf { it.isNotBlank() }).joinToString(" · "), color = ink.copy(alpha = .65f), fontSize = 12.5.sp, maxLines = if (open) 3 else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false)); more?.let { Text("+" + MapNav.timeText(it), color = Color(0xFFFF7A1A), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 8.dp)) } }
            }
            if (!on) Box(Modifier.padding(start = 8.dp).size(46.dp).clip(RoundedCornerShape(14.dp)).background(accent).clickable { add() }, contentAlignment = Alignment.Center) { MapGlyph("pinplus", Color.White, 25.dp) }
            Box(Modifier.size(40.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 16.dp) }
        }
        if (open) Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlaceRating(p, ink); PlaceGoogle(p, ink, street)
            var info by remember(p) { mutableStateOf<PlaceInfo?>(null) }; LaunchedEffect(p) { info = MapPlaceInfo.load(p) }
            info?.takeIf { MapGoogleWeb.of(p) == null }?.let { i -> for (t in listOf(i.hours, i.phone)) if (t.isNotBlank()) Text(t, color = ink.copy(alpha = .8f), fontSize = 13.sp) }
            Spacer(Modifier.size(2.dp))
        }
    }
}
