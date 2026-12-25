package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.net.URLEncoder

/**
 * A car route's other ways, as Google Maps shows them: the fastest, the one with no toll roads and up to two more, each drawn grey on
 * the map with its time on it. A tap on a grey line (or its chip under the time) makes it the route. They come from Valhalla next to the
 * route already found (two requests: with and without toll roads, each with its alternates).
 */
object RouteAlts {
    class Choice(val label: String, val route: Route)

    private const val SRC = "pulse-alts"
    private const val CASING = "pulse-alts-casing"
    private const val LINE = "pulse-alts-line"
    private const val LABEL = "pulse-alts-label"

    /** The choices of the route on screen (the route itself among them); empty when it has none. */
    var choices by mutableStateOf<List<Choice>>(emptyList())
    /** The ferry and motorway switches are open under the row of ways to go. */
    var moreAvoid by mutableStateOf(false)
    private var job: Job? = null

    fun clear() { job?.cancel(); choices = emptyList() }

    /** Asks for the other ways next to [main] (a car route between two points); [choices] fills when they come. */
    fun load(scope: CoroutineScope, fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?, main: Route) {
        job?.cancel(); choices = emptyList()
        job = scope.launch {
            val found = withContext(Dispatchers.IO) {
                val out = ArrayList<Route>()
                out += ask(fromLat, fromLon, toLat, toLon, heading, noTolls = false)
                out += ask(fromLat, fromLon, toLat, toLon, heading, noTolls = true)
                out
            }
            choices = label(main, found)
        }
    }

    private fun ask(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, heading: Float?, noTolls: Boolean): List<Route> = runCatching {
        val start = JSONObject().put("lat", fromLat).put("lon", fromLon).put("radius", 30)
        if (heading != null) start.put("heading", heading.toInt()).put("heading_tolerance", 45)
        val auto = JSONObject()
        if (noTolls) auto.put("use_tolls", 0.0)
        if (RouteAvoid.ferries) auto.put("use_ferry", 0.0)
        if (RouteAvoid.highways) auto.put("use_highways", 0.0)
        val req = JSONObject()
            .put("locations", JSONArray().put(start).put(JSONObject().put("lat", toLat).put("lon", toLon)))
            .put("costing", "auto")
            .put("costing_options", JSONObject().put("auto", auto))
            .put("alternates", 2)
            .put("directions_options", JSONObject().put("language", tr("en-US", "tr-TR")).put("units", "kilometers")).put("turn_lanes", true)
        val o = JSONObject(MapNav.get("https://valhalla1.openstreetmap.de/route?json=" + URLEncoder.encode(req.toString(), "UTF-8")))
        val out = ArrayList<Route>()
        MapNav.tripRoute(o.getJSONObject("trip"), "car")?.let { out += it }
        o.optJSONArray("alternates")?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.optJSONObject("trip")?.let { t -> MapNav.tripRoute(t, "car")?.let { out += it } } }
        out
    }.getOrDefault(emptyList())

    /** Two routes are the same way when they share most of their line. */
    private fun same(a: Route, b: Route): Boolean {
        val step = maxOf(1, b.coords.size / 40)
        var n = 0; var near = 0
        var i = 0
        while (i < b.coords.size) {
            val p = b.coords[i]; n++
            val k = MapNav.nearest(p[1], p[0], a.coords, 0)
            if (MapNav.meters(p[1], p[0], a.coords[k][1], a.coords[k][0]) < 45) near++
            i += step
        }
        return n > 0 && near >= n * 0.9
    }

    private fun label(main: Route, found: List<Route>): List<Choice> {
        val all = ArrayList<Route>(); all += main
        found.forEach { r -> if (all.none { same(it, r) } && r.seconds < main.seconds * 1.8) all += r }
        if (all.size < 2) return emptyList()
        val keep = all.sortedBy { it.seconds }.take(4)
        val fastest = keep.first()
        val anyToll = keep.any { it.toll.isNotBlank() }
        val free = if (anyToll) keep.firstOrNull { it.toll.isBlank() } else null
        // the route already on screen stays in, even when it is the slowest
        val list = if (keep.any { it === main }) keep else (keep.take(3) + main).sortedBy { it.seconds }
        return list.map { r ->
            val name = when {
                r === fastest && r === free -> tr("Fastest, no tolls", "En hızlı, ücretsiz")
                r === fastest -> tr("Fastest", "En hızlı")
                r === free -> tr("No tolls", "Ücretsiz")
                else -> tr("Other way", "Alternatif")
            }
            Choice(name, r)
        }
    }

    /** The grey lines, under the route and over the map; called once with the route's own layers. */
    fun install(s: Style) {
        runCatching {
            s.addSource(GeoJsonSource(SRC, "{\"type\":\"FeatureCollection\",\"features\":[]}"))
            s.addLayerBelow(LineLayer(CASING, SRC).withProperties(PropertyFactory.lineColor("#5F6B7A"), PropertyFactory.lineWidth(9f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)), "pulse-route-casing")
            s.addLayerBelow(LineLayer(LINE, SRC).withProperties(PropertyFactory.lineColor("#AEB8C4"), PropertyFactory.lineWidth(5.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)), "pulse-route-casing")
            s.addLayer(SymbolLayer(LABEL, SRC).withProperties(
                PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE_CENTER),
                PropertyFactory.textField(Expression.get("t")), PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(13f),
                PropertyFactory.textColor("#1F2933"), PropertyFactory.textHaloColor("#FFFFFF"), PropertyFactory.textHaloWidth(2.5f),
                PropertyFactory.textAllowOverlap(false)))
        }
    }

    /** Draws the choices other than [current]; nothing while navigating or with no route. */
    fun show(s: Style?, current: Route?, navigating: Boolean) {
        val src = s?.getSource(SRC) as? GeoJsonSource ?: return
        val cs = choices
        val fs = JSONArray()
        if (current != null && !navigating && cs.any { it.route === current }) cs.forEachIndexed { i, c ->
            if (c.route === current) return@forEachIndexed
            val diff = c.route.seconds - current.seconds
            val t = MapNav.timeText(c.route.seconds) + if (kotlin.math.abs(diff) >= 60) "  (" + (if (diff > 0) "+" else "−") + MapNav.timeText(kotlin.math.abs(diff)) + ")" else ""
            fs.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("i", i).put("t", t))
                .put("geometry", JSONObject().put("type", "LineString").put("coordinates", JSONArray().apply { c.route.coords.forEach { p -> put(JSONArray().put(p[0]).put(p[1])) } })))
        }
        runCatching { src.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", fs).toString()) }
    }

    /** The choice whose grey line is under the finger. */
    fun hit(m: MapLibreMap, x: Float, y: Float, dens: Float): Route? = runCatching {
        val r = 16 * dens
        m.queryRenderedFeatures(android.graphics.RectF(x - r, y - r, x + r, y + r), LINE, CASING, LABEL)
            .firstOrNull()?.getNumberProperty("i")?.toInt()?.let { choices.getOrNull(it)?.route }
    }.getOrNull()

    /** The choices as chips under the route's time: each its name and time, the route on screen filled. */
    @Composable
    fun Chips(current: Route, ink: Color, pick: (Route) -> Unit) {
        val cs = choices
        if (cs.size < 2 || cs.none { it.route === current }) return
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cs.forEach { c ->
                PChip(c.route === current, c.label + " · " + MapNav.timeText(c.route.seconds) + if (c.route.toll.isNotBlank()) " · ₺" else "") { pick(c.route) }
            }
        }
    }

    /** The toll road glyph: a booth and its barrier; struck through while toll roads are avoided. */
    @Composable
    fun TollIcon(avoid: Boolean, tint: Color, size: Dp = 22.dp) {
        Canvas(Modifier.size(size)) {
            val u = this.size.width / 24f
            val w = 1.8f * u
            fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), w, androidx.compose.ui.graphics.StrokeCap.Round)
            l(4f, 21f, 4f, 7f); l(4f, 7f, 9f, 7f); l(9f, 7f, 9f, 21f); l(2.5f, 21f, 21.5f, 21f)
            l(9f, 12f, 21f, 12f); l(13f, 12f, 13f, 14.5f); l(17f, 12f, 17f, 14.5f)
            l(5.5f, 10f, 7.5f, 10f)
            if (avoid) l(3f, 3f, 21f, 21f)
        }
    }
}

/**
 * The place's photos on the whole screen: swipe between them, pinch or double-tap to look closer, a tap or the cross closes it.
 * [big]: each photo's large address (the small one is shown while it comes, and stays if the large one can't be had).
 */
@Composable
fun PhotoViewer(small: List<String>, big: List<String>, start: Int, close: () -> Unit) {
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val pager = rememberPagerState(start.coerceIn(0, maxOf(0, small.size - 1))) { small.size }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                var scale by remember { mutableFloatStateOf(1f) }
                var off by remember { mutableStateOf(Offset.Zero) }
                val img by produceState<ImageBitmap?>(null, i) {
                    value = MapPhotos.bitmap(small[i])
                    MapPhotos.bitmap(big.getOrElse(i) { small[i] })?.let { value = it }
                }
                Box(Modifier.fillMaxSize()
                    .pointerInput(i) { detectTapGestures(onTap = { if (scale <= 1.01f) close() }, onDoubleTap = { if (scale > 1.01f) { scale = 1f; off = Offset.Zero } else scale = 2.5f }) }
                    .pointerInput(i) { detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        off = if (scale <= 1.01f) Offset.Zero else off + pan
                    } }, contentAlignment = Alignment.Center) {
                    img?.let { b -> Image(b, null, Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }, contentScale = ContentScale.Fit) }
                }
            }
            if (small.size > 1) Text("${pager.currentPage + 1} / ${small.size}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(20.dp))
            Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp).size(48.dp).clickable { close() }, contentAlignment = Alignment.Center) {
                PIcon("close", Color.White, 26.dp)
            }
        }
    }
}

/** A photo's large address: Google's own pictures at 1600 px, a Places photo at its biggest width. */
fun bigPhoto(u: String): String = when {
    u.contains("places.googleapis.com") -> u.replace(Regex("maxWidthPx=\\d+"), "maxWidthPx=1600")
    u.contains("googleusercontent") -> u.replace(Regex("=w\\d+-h\\d+.*$"), "=w1600-h1200")
    else -> u
}
