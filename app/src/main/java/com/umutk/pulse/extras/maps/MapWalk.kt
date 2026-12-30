package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.sin

/**
 * Walking in the 3D city like in a block game: a little person built of blocks stands where the person is, and a stick that
 * opens under the finger, wherever it touches, walks them; the camera follows. Two fingers turn and zoom the view. The picture at the
 * bottom left picks who walks (one of the 3D people); a bodyguard arrives in a black SUV and gets out.
 */
@Composable
fun WalkMode(map: MapLibreMap?, style: Style?, start: LatLng?) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    var knob by remember { mutableStateOf(Offset.Zero) }   // -1..1 each way
    var pos by remember { mutableStateOf(start) }
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("map3d", android.content.Context.MODE_PRIVATE) }
    var folk by remember { mutableStateOf<List<Map3d.Model>>(emptyList()) }
    var who by remember { mutableStateOf(sp.getString("walker", "").orEmpty()) }
    var choose by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { folk = withContext(Dispatchers.Default) { Map3d.loadStock(ctx); Map3d.stockOf("person").sortedBy { it.group != "guard" } + Map3d.of("person") } }
    val model = folk.firstOrNull { it.name == who }
    LaunchedEffect(map, style, model) {
        val m = map ?: return@LaunchedEffect
        val s = style ?: return@LaunchedEffect
        runCatching { BlockPerson.install(s) }
        runCatching { m.setMaxPitchPreference(80.0) }
        val first = pos ?: m.cameraPosition.target ?: return@LaunchedEffect
        pos = first
        runCatching { m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(m.cameraPosition).target(first).zoom(20.0).tilt(65.0).build()), 700) }
        var heading = m.cameraPosition.bearing
        BlockPerson.model = model; BlockPerson.car = null
        if (model?.group == "guard") {
            // the black SUV rolls up beside the spot, then the bodyguard steps out of it
            val suv = Map3d.stockOf("car").firstOrNull { it.name == "Black SUV" }
            val h = Math.toRadians(heading); val kx = 111320.0 * cos(Math.toRadians(first.latitude))
            fun off(ahead: Double, left: Double) = LatLng(first.latitude + (cos(h) * ahead + sin(h) * left) / 110540.0, first.longitude + (sin(h) * ahead - cos(h) * left) / kx)
            if (suv != null) {
                val t0 = withFrameNanos { it }
                while (true) {
                    val t = ((withFrameNanos { it } - t0) / 1.8e9).coerceAtMost(1.0); val ease = 1 - (1 - t) * (1 - t)
                    BlockPerson.car = Triple(suv, off(-26.0 * (1 - ease), 1.0), heading)
                    BlockPerson.show(s, null, heading, 0.0)
                    if (t >= 1.0) break
                }
                kotlinx.coroutines.delay(350)
                val t1 = withFrameNanos { it }
                while (true) {
                    val t = ((withFrameNanos { it } - t1) / 0.9e9).coerceAtMost(1.0)
                    pos = off(0.0, 1.0 - 3.2 * t)
                    BlockPerson.show(s, pos, heading + 90, sin(t * 12))
                    if (t >= 1.0) break
                }
                heading += 90
            }
        }
        BlockPerson.show(s, pos ?: first, heading, 0.0)
        kotlinx.coroutines.delay(if (BlockPerson.car == null) 750L else 100L)
        var last = 0L
        var phase = 0.0
        var walkingNow = false
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.0 else ((now - last) / 1e9).coerceAtMost(0.05)
            last = now
            val k = knob
            val push = hypot(k.x, k.y).coerceAtMost(1f)
            val at = pos ?: first
            if (push > 0.08f) {
                // up on the stick is away from the camera
                val want = m.cameraPosition.bearing + Math.toDegrees(atan2(k.x.toDouble(), -k.y.toDouble()))
                var turn = (want - heading) % 360.0
                if (turn > 180) turn -= 360.0
                if (turn < -180) turn += 360.0
                heading += turn * (dt * 14).coerceAtMost(1.0)
                val step = 5.0 * push * dt
                val b = Math.toRadians(want)
                val next = LatLng(at.latitude + cos(b) * step / 110540.0, at.longitude + sin(b) * step / (111320.0 * cos(Math.toRadians(at.latitude))))
                pos = next
                phase += dt * (5 + 7 * push)
                walkingNow = true
                BlockPerson.show(s, next, heading, sin(phase))
                m.moveCamera(CameraUpdateFactory.newLatLng(next))
            } else if (walkingNow) {
                walkingNow = false
                BlockPerson.show(s, at, heading, 0.0)
            }
        }
    }
    DisposableEffect(style) { onDispose { style?.let { runCatching { BlockPerson.clear(it) } } } }
    Canvas(Modifier.fillMaxSize().pointerInput(map) {
        val reach = 56.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            var base: Offset? = down.position
            origin = base
            var spread = 0f
            var angle = 0.0
            while (true) {
                val e = awaitPointerEvent()
                val held = e.changes.filter { it.pressed }
                e.changes.forEach { it.consume() }
                if (held.isEmpty()) break
                val m = map
                if (held.size >= 2 && m != null) {
                    // two fingers: turn and zoom; the stick is put away
                    base = null; origin = null; knob = Offset.Zero
                    val d = held[1].position - held[0].position
                    val len = d.getDistance(); val a = Math.toDegrees(atan2(d.y.toDouble(), d.x.toDouble()))
                    if (spread > 0f && len > 0f) {
                        var turned = a - angle
                        if (turned > 180) turned -= 360.0
                        if (turned < -180) turned += 360.0
                        val c = m.cameraPosition
                        m.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(c)
                            .bearing(c.bearing - turned).zoom((c.zoom + log2(len / spread)).coerceIn(17.0, 21.0)).build()))
                    }
                    spread = len; angle = a
                } else {
                    spread = 0f
                    val b = base ?: continue
                    var v = (held[0].position - b) / reach
                    val len = v.getDistance()
                    if (len > 1f) v /= len
                    knob = v
                }
            }
            origin = null; knob = Offset.Zero
        }
    }) {
        val o = origin ?: return@Canvas
        val r = 56.dp.toPx()
        drawCircle(Color(0x55000000), r, o)
        drawCircle(Color(0x99FFFFFF), r, o, style = Stroke(1.5.dp.toPx()))
        drawCircle(Color(0xDDFFFFFF), 24.dp.toPx(), o + knob * r)
    }
    // who walks
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 14.dp, bottom = 96.dp, end = 14.dp), contentAlignment = Alignment.BottomStart) {
        val shape = RoundedCornerShape(if (T.material) 20.dp else T.radius.coerceAtLeast(4.dp)); val glass = if (T.dark) Color.Black else Color.White
        @Composable fun face(m: Map3d.Model?, on: Boolean, tap: () -> Unit) = Box(Modifier.size(56.dp).clip(shape).background(if (on) T.accent.copy(alpha = .22f) else glass).clickable(onClick = tap), contentAlignment = Alignment.Center) {
            if (m == null) PIcon("person", T.text, 26.dp) else Map3dPicture(m, Modifier.size(50.dp))
        }
        if (!choose) Box(Modifier.border(1.dp, T.sub.copy(alpha = .35f), shape)) { face(model, false) { choose = true } }
        else LazyRow(Modifier.clip(shape).background(glass).border(1.dp, T.sub.copy(alpha = .35f), shape).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            item { face(null, model == null) { who = ""; sp.edit().putString("walker", "").apply(); choose = false } }
            items(folk) { m -> face(m, m === model) { who = m.name; sp.edit().putString("walker", m.name).apply(); choose = false } }
        }
    }
}

/** The walker: blocks on the 3D map (legs and arms that swing, a shirt, a head with eyes and a red cap). */
private object BlockPerson {
    private const val SRC = "pulse-walker"
    private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""
    /** One block unit in metres: a person 34 units tall, drawn a bit larger than life so it reads on the map. */
    private const val U = 0.068
    var model: Map3d.Model? = null
    /** The car standing by: its model, where, and its compass heading. */
    var car: Triple<Map3d.Model, LatLng, Double>? = null

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer(SRC) == null) s.addLayer(FillExtrusionLayer(SRC, SRC).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.get("h")),
            PropertyFactory.fillExtrusionBase(Expression.get("b")),
            PropertyFactory.fillExtrusionOpacity(1f)))
    }

    fun clear(s: Style) { runCatching { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) } }

    /** At [at], facing [heading] (compass degrees); [swing] -1..1 is where the step is. */
    fun show(s: Style, at: LatLng?, heading: Double, swing: Double) {
        val out = JSONArray()
        fun put(pts: List<Pair<Double, Double>>, o: LatLng, deg: Double, b: Double, h: Double, c: Int) {
            val a = PI / 2 - Math.toRadians(deg); val ca = cos(a); val sa = sin(a); val kx = 111320.0 * cos(Math.toRadians(o.latitude)); val ring = JSONArray()
            (pts + pts.first()).forEach { (x, y) -> ring.put(JSONArray().put(o.longitude + (x * ca - y * sa) / kx).put(o.latitude + (x * sa + y * ca) / 110540.0)) }
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", h).put("c", String.format("#%06X", 0xFFFFFF and c)))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
        }
        fun send() { runCatching { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", out).toString()) } }
        car?.let { (m, o, deg) -> for (sh in Map3d.shapes(m, 4.5, 1.9, 0.0)) put(sh.pts, o, deg, sh.b, sh.h, sh.color) }
        if (at == null) { send(); return }
        val m = model
        if (m != null) {
            // one of the 3D people: its front is y = 0; what is below the hips steps, the arms swing the other way
            val top = m.parts.maxOf { it.h }; val k = 34 * U / top
            for (sh in Map3d.shapes(m, 0.6, 0.4, 0.0)) {
                val mid = sh.pts.sumOf { it.first } / sh.pts.size; val side = if (mid < 0) 1 else -1
                val step = when { sh.h < top * .56 -> swing * .16 * side; kotlin.math.abs(mid) > .19 && sh.h < top * .87 -> -swing * .1 * side; else -> 0.0 }
                put(sh.pts.map { (-it.second + step) * k to it.first * k }, at, heading, sh.b * k, sh.h * k, sh.color)
            }
            send(); return
        }
        val rot = PI / 2 - Math.toRadians(heading)
        val cr = cos(rot); val sr = sin(rot)
        val mx = 111320.0 * cos(Math.toRadians(at.latitude)); val my = 110540.0
        // a block from x0 to x1 (forwards) and y0 to y1 (to the left), from height b to h, all in block units
        fun box(x0: Double, x1: Double, y0: Double, y1: Double, b: Double, h: Double, c: String) {
            val ring = JSONArray()
            listOf(x0 to y0, x1 to y0, x1 to y1, x0 to y1, x0 to y0).forEach { (x, y) ->
                ring.put(JSONArray().put(at.longitude + (x * cr - y * sr) * U / mx).put(at.latitude + (x * sr + y * cr) * U / my))
            }
            out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b * U).put("h", h * U).put("c", c))
                .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
        }
        val step = swing * 3.0
        for (side in listOf(1.0, -1.0)) {
            val f = step * side
            val y0 = if (side > 0) 0.2 else -4.0
            box(f - 2, f + 2.6, y0, y0 + 3.8, 0.0, 2.0, "#2B2F3A")          // shoe
            box(f - 2, f + 2, y0, y0 + 3.8, 2.0, 12.0, "#2E5AAC")           // leg
            val a = -step * side * 0.8
            val ay = if (side > 0) 4.0 else -8.0
            box(a - 2, a + 2, ay, ay + 4, 12.0, 18.0, "#E8B48C")            // hand and forearm
            box(a - 2, a + 2, ay, ay + 4, 18.0, 24.0, "#E8662E")            // sleeve
        }
        box(-2.0, 2.0, -4.0, 4.0, 12.0, 24.0, "#F2792F")                    // body
        box(-4.0, 4.0, -4.0, 4.0, 24.0, 32.0, "#E8B48C")                    // head
        box(4.0, 4.4, 1.2, 2.6, 27.0, 29.0, "#23252E")                      // eyes
        box(4.0, 4.4, -2.6, -1.2, 27.0, 29.0, "#23252E")
        box(-4.4, -3.6, -4.4, 4.4, 26.0, 32.0, "#5A3A22")                   // hair at the back
        box(-4.4, 4.4, -4.4, 4.4, 31.0, 34.0, "#D93A3A")                    // cap
        box(4.4, 7.0, -3.0, 3.0, 31.0, 32.0, "#B52C2C")                     // its brim
        send()
    }
}
