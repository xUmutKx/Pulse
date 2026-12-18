package com.umutk.pulse.watch.apps

import android.Manifest
import android.annotation.SuppressLint
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.input.RemoteInputIntentHelper
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.buzz
import com.umutk.pulse.watch.ui.crown
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

/** A place on the map: a name, a line under it, where it is. */
class MapPlace(val name: String, val detail: String, val lat: Double, val lon: Double) {
    fun json(): JSONObject = JSONObject().put("n", name).put("d", detail).put("lat", lat).put("lon", lon)
    companion object { fun of(o: JSONObject) = MapPlace(o.optString("n"), o.optString("d"), o.optDouble("lat"), o.optDouble("lon")) }
}

/** The map's styles: dark (the watch's black), light, and the satellite pictures. Each is a set of map pictures (tiles) from a free service. */
object MapStyle {
    val NAMES = listOf("Dark", "Light", "Satellite")
    fun url(style: Int, z: Int, x: Int, y: Int): String = when (style) {
        1 -> "https://basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y@2x.png"
        2 -> "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
        else -> "https://basemaps.cartocdn.com/dark_all/$z/$x/$y@2x.png"
    }
}

/** Web Mercator: a place as a pixel of the whole world at a zoom, and back. */
private object Merc {
    fun x(lon: Double, world: Double) = (lon + 180.0) / 360.0 * world
    fun y(lat: Double, world: Double): Double { val r = Math.toRadians(lat.coerceIn(-85.0, 85.0)); return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * world }
    fun lon(x: Double, world: Double) = x / world * 360.0 - 180.0
    fun lat(y: Double, world: Double) = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * y / world))))
}

/** The map pictures: kept on the watch (a week), the last few in memory; four downloads at a time. */
object MapTiles {
    private val mem = object : LinkedHashMap<String, ImageBitmap>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, ImageBitmap>?) = size > 80 }
    private val gate = Semaphore(4)
    fun cached(key: String): ImageBitmap? = synchronized(mem) { mem[key] }
    suspend fun load(c: Context, style: Int, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "$style/$z/$x/$y"
        cached(key)?.let { return it }
        return gate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(c.cacheDir, "tiles/$key.img")
                    val bytes = if (f.isFile && System.currentTimeMillis() - f.lastModified() < 7 * 86_400_000L) f.readBytes() else {
                        val con = URL(MapStyle.url(style, z, x, y)).openConnection() as HttpURLConnection
                        con.setRequestProperty("User-Agent", "PulseWatch/1.3 (Wear OS)"); con.connectTimeout = 10_000; con.readTimeout = 15_000
                        val b = try { con.inputStream.use { it.readBytes() } } finally { con.disconnect() }
                        f.parentFile?.mkdirs(); f.writeBytes(b); b
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { b -> synchronized(mem) { mem[key] = b } }
                }.getOrNull()
            }
        }
    }
}

/** A route the watch follows itself (its own location), planned by the phone; or nothing. */
object WatchRoute {
    class Step(val text: String, val lat: Double, val lon: Double, val type: String, val angle: Float)
    var line by mutableStateOf<List<DoubleArray>>(emptyList())
    var steps by mutableStateOf<List<Step>>(emptyList())
    var dest by mutableStateOf<MapPlace?>(null)
    var meters by mutableDoubleStateOf(0.0)
    var seconds by mutableDoubleStateOf(0.0)
    var stepIdx by mutableIntStateOf(0)
    fun clear() { line = emptyList(); steps = emptyList(); dest = null; stepIdx = 0 }
    fun set(o: JSONObject, to: MapPlace) {
        val l = o.optJSONArray("line") ?: return
        line = (0 until l.length()).map { i -> l.getJSONArray(i).let { doubleArrayOf(it.getDouble(0), it.getDouble(1)) } }
        val s = o.optJSONArray("steps")
        steps = (0 until (s?.length() ?: 0)).map { i -> s!!.getJSONObject(i).let { Step(it.optString("text"), it.optDouble("lat"), it.optDouble("lon"), it.optString("type"), it.optDouble("angle", 90.0).toFloat()) } }
        meters = o.optDouble("m"); seconds = o.optDouble("s"); dest = to; stepIdx = if (steps.size > 1) 1 else 0
    }
}

/** Metres between two places (haversine). */
fun meters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
    val r = 6_371_000.0; val dLat = Math.toRadians(bLat - aLat); val dLon = Math.toRadians(bLon - aLon)
    val h = kotlin.math.sin(dLat / 2).let { it * it } + cos(Math.toRadians(aLat)) * cos(Math.toRadians(bLat)) * kotlin.math.sin(dLon / 2).let { it * it }
    return 2 * r * kotlin.math.asin(kotlin.math.sqrt(h.coerceIn(0.0, 1.0)))
}

fun distText(m: Double): String = if (m >= 1000) "%.1f km".format(m / 1000) else "${(m / 10).roundToInt() * 10} m"
fun minText(s: Double): String { val m = (s / 60).roundToInt(); return if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min" }

/** Where the watch is: its own location (GPS, or the system's fused location, no Google services needed), else the phone's. */
object WatchLocation {
    var here by mutableStateOf<Location?>(null)
    var fromPhone by mutableStateOf(false)
    private var listener: LocationListener? = null

    fun permitted(c: Context) = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(c: Context) {
        if (listener != null || !permitted(c)) return
        val lm = c.getSystemService(LocationManager::class.java) ?: return
        val l = LocationListener { loc -> here = loc; fromPhone = false }
        listener = l
        val providers = buildList { if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER); add(LocationManager.GPS_PROVIDER); add(LocationManager.NETWORK_PROVIDER) }
        providers.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) || it == "fused" }.forEach { p ->
            runCatching { lm.getLastKnownLocation(p) }.getOrNull()?.let { if (here == null || it.time > (here?.time ?: 0L)) { here = it; fromPhone = false } }
            runCatching { lm.requestLocationUpdates(p, 2_000L, 3f, l, Looper.getMainLooper()) }
        }
    }

    fun stop(c: Context) { listener?.let { l -> runCatching { c.getSystemService(LocationManager::class.java)?.removeUpdates(l) } }; listener = null }

    /** The phone's last location, when the watch has none of its own (or it is more than two minutes old). */
    suspend fun fromPhone(c: Context) {
        val h = here
        if (h != null && !fromPhone && System.currentTimeMillis() - h.time < 120_000L) return
        if (Build.VERSION.SDK_INT >= 31 && ContextCompat.checkSelfPermission(c, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return
        val o = PhoneLink.tryAsk(c, "loc") ?: return
        if (!o.has("lat")) return
        here = Location("phone").apply { latitude = o.optDouble("lat"); longitude = o.optDouble("lon"); accuracy = o.optDouble("acc", 50.0).toFloat(); time = o.optLong("at", System.currentTimeMillis()) }
        fromPhone = true
    }
}

private fun hasLink(c: Context) = Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(c, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

/**
 * Maps on the watch: a map that bends to nothing (the round screen is the window), dragged with a finger, zoomed with the crown or a double tap;
 * the dot is the watch (or the phone, when the watch has no location). The phone's Pulse Maps navigation shows on top as a turn card and the
 * watch buzzes at each turn; places are found by voice or keyboard, the kept and recent places come from the phone, and a walk can be followed on
 * the watch alone.
 */
@Composable
fun MapsScreen() {
    val ctx = LocalContext.current
    var page by remember { mutableStateOf("map") }
    var picked by remember { mutableStateOf<MapPlace?>(null) }
    var results by remember { mutableStateOf<List<MapPlace>>(emptyList()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { if (it.values.any { v -> v }) WatchLocation.start(ctx) }
    LaunchedEffect(Unit) {
        if (WatchLocation.permitted(ctx)) WatchLocation.start(ctx)
        else runCatching { ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
        while (true) { if (hasLink(ctx)) WatchLocation.fromPhone(ctx); delay(20_000L) }
    }
    DisposableEffect(Unit) { onDispose { WatchLocation.stop(ctx) } }
    KeepOn(page == "nav" || WatchRoute.line.isNotEmpty())
    when (page) {
        "menu" -> MapMenu(onPage = { page = it }, onPick = { picked = it; page = "place" }, onResults = { results = it; page = "results" })
        "results" -> PlaceList("Found", results, onPick = { picked = it; page = "place" })
        "saved" -> SavedPlaces(onPick = { picked = it; page = "place" })
        "place" -> picked?.let { p -> PlacePage(p, onMap = { page = "map" }, onNav = { page = "nav" }) } ?: run { page = "map" }
        "nav" -> NavPage(onMap = { page = "map" })
        else -> MapView(focus = picked, onMenu = { page = "menu" })
    }
}

/** The map itself. */
@Composable
private fun MapView(focus: MapPlace?, onMenu: () -> Unit) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val style = Prefs.int("mapStyle", 0)
    val start = focus ?: WatchLocation.here?.let { MapPlace("", "", it.latitude, it.longitude) }
        ?: MapPlace("", "", Prefs.string("mapLat", "41.0082").toDoubleOrNull() ?: 41.0082, Prefs.string("mapLon", "28.9784").toDoubleOrNull() ?: 28.9784)
    var lat by remember { mutableDoubleStateOf(start.lat) }
    var lon by remember { mutableDoubleStateOf(start.lon) }
    var zoom by remember { mutableIntStateOf(Prefs.int("mapZoom", 15).coerceIn(3, 18)) }
    var follow by remember { mutableStateOf(focus == null) }
    var size by remember { mutableStateOf(IntSize(0, 0)) }
    val tiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val tilePx = with(density) { 128.dp.toPx() }
    val nav = rememberPhoneNav()
    val here = WatchLocation.here
    // the map follows the dot until it is dragged
    LaunchedEffect(here, follow) { if (follow && here != null) { lat = here.latitude; lon = here.longitude } }
    fun save() { Prefs.putString("mapLat", lat.toString()); Prefs.putString("mapLon", lon.toString()); Prefs.putInt("mapZoom", zoom) }
    // the pictures the window needs
    LaunchedEffect(lat, lon, zoom, size, style) {
        if (size.width == 0) return@LaunchedEffect
        val world = tilePx * (1 shl zoom)
        val cx = Merc.x(lon, world.toDouble()); val cy = Merc.y(lat, world.toDouble())
        val x0 = ((cx - size.width / 2) / tilePx).toInt() - 1; val x1 = ((cx + size.width / 2) / tilePx).toInt() + 1
        val y0 = ((cy - size.height / 2) / tilePx).toInt() - 1; val y1 = ((cy + size.height / 2) / tilePx).toInt() + 1
        val n = 1 shl zoom
        for (ty in y0..y1) for (tx in x0..x1) {
            if (ty < 0 || ty >= n) continue
            val wx = ((tx % n) + n) % n
            val key = "$style/$zoom/$wx/$ty"
            if (tiles.containsKey(key)) continue
            MapTiles.cached(key)?.let { tiles[key] = it; continue }
            launch { MapTiles.load(ctx, style, zoom, wx, ty)?.let { tiles[key] = it } }
        }
    }
    Box(Modifier.fillMaxSize().background(if (style == 1) Color(0xFFE8E4DA) else Color.Black)
        .crown(stepPx = 64f) { d -> zoom = (zoom + d).coerceIn(3, 18); if (Prefs.crownTicks) tick(ctx); save() }) {
        Canvas(Modifier.fillMaxSize()
            .pointerInput(Unit) { detectDragGestures(onDragEnd = { save() }) { ch, d -> ch.consume(); follow = false
                val world = tilePx * (1 shl zoom).toDouble()
                lon = Merc.lon(Merc.x(lon, world) - d.x, world); lat = Merc.lat(Merc.y(lat, world) - d.y, world) } }
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = (zoom + 1).coerceAtMost(18); save() }) }
            .onSizeChanged { size = it }) {
            val world = tilePx * (1 shl zoom).toDouble()
            val cx = Merc.x(lon, world); val cy = Merc.y(lat, world)
            val ox = this.size.width / 2 - cx; val oy = this.size.height / 2 - cy
            val n = 1 shl zoom
            val x0 = ((cx - this.size.width / 2) / tilePx).toInt() - 1; val x1 = ((cx + this.size.width / 2) / tilePx).toInt() + 1
            val y0 = ((cy - this.size.height / 2) / tilePx).toInt() - 1; val y1 = ((cy + this.size.height / 2) / tilePx).toInt() + 1
            for (ty in y0..y1) for (tx in x0..x1) {
                if (ty < 0 || ty >= n) continue
                val img = tiles["$style/$zoom/${((tx % n) + n) % n}/$ty"] ?: continue
                drawImage(img, srcSize = IntSize(img.width, img.height), dstOffset = IntOffset((ox + tx * tilePx).roundToInt(), (oy + ty * tilePx).roundToInt()),
                    dstSize = IntSize(tilePx.roundToInt() + 1, tilePx.roundToInt() + 1))
            }
            fun pt(la: Double, lo: Double) = Offset((Merc.x(lo, world) + ox).toFloat(), (Merc.y(la, world) + oy).toFloat())
            // the route the watch follows
            val line = WatchRoute.line
            if (line.size > 1) {
                val p = Path(); line.forEachIndexed { i, q -> val o = pt(q[0], q[1]); if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
                drawPath(p, Color.Black.copy(alpha = .5f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(p, W.accent, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            (WatchRoute.dest ?: focus)?.let { d -> val o = pt(d.lat, d.lon); drawCircle(Color(0xFFFF5A5F), 7.dp.toPx(), o); drawCircle(Color.White, 2.5.dp.toPx(), o) }
            here?.let { h ->
                val o = pt(h.latitude, h.longitude)
                val acc = (h.accuracy / (156543.03 * cos(Math.toRadians(h.latitude)) / (1 shl zoom) * (256.0 / tilePx))).toFloat()
                if (acc > 8f) drawCircle(W.accent.copy(alpha = .18f), acc.coerceAtMost(this.size.minDimension), o)
                drawCircle(Color.White, 8.dp.toPx(), o)
                drawCircle(if (WatchLocation.fromPhone) W.sub else W.accent, 6.dp.toPx(), o)
                if (h.hasBearing() && !WatchLocation.fromPhone) rotate(h.bearing, o) {
                    val t = Path().apply { moveTo(o.x, o.y - 16.dp.toPx()); lineTo(o.x - 5.dp.toPx(), o.y - 9.dp.toPx()); lineTo(o.x + 5.dp.toPx(), o.y - 9.dp.toPx()); close() }
                    drawPath(t, W.accent)
                }
            }
        }
        // the turn being navigated (the phone's, or the watch's own route)
        val turn = nav ?: ownTurn()
        if (turn != null) TurnCard(turn, Modifier.align(Alignment.TopCenter).padding(top = 24.dp))
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton("☰", size = 38.dp, textSize = 15.sp) { onMenu() }
            RoundButton("◎", size = 38.dp, textSize = 16.sp, color = if (follow) W.accent.copy(alpha = .5f) else W.card) { follow = true; WatchLocation.here?.let { lat = it.latitude; lon = it.longitude } }
        }
        T("$zoom", color = W.sub, size = 10.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
    }
}

/** A turn to show: the arrow's angle (0 left, 90 ahead, 180 right, 270 back), the distance to it, what to do, and the time / distance left. */
class Turn(val angle: Float, val dist: Double, val text: String, val left: Double, val secs: Double, val arrive: Boolean, val phone: Boolean)

/** The phone's navigation (Pulse Maps), asked for every two seconds; the watch buzzes on a new turn and once when it is close. */
@Composable
private fun rememberPhoneNav(): Turn? {
    val ctx = LocalContext.current
    var t by remember { mutableStateOf<Turn?>(null) }
    LaunchedEffect(Unit) {
        if (!hasLink(ctx)) return@LaunchedEffect
        var step = -1; var warned = false
        while (true) {
            val o = PhoneLink.tryAsk(ctx, "nav")
            t = if (o != null && o.optBoolean("on")) {
                val s = o.optInt("step"); val d = o.optDouble("dist")
                if (s != step) { if (step >= 0) buzz(ctx); step = s; warned = false }
                if (!warned && d < 60) { tick(ctx, strong = true); warned = true }
                Turn(o.optDouble("angle", 90.0).toFloat(), d, o.optString("text"), o.optDouble("left"), o.optDouble("secs"), o.optString("type") == "arrive", true)
            } else null
            delay(if (t != null) 2_000L else 8_000L)
        }
    }
    return t
}

/** The next turn of the watch's own route, from its own location (moves on as the turns are passed; buzzes at each). */
@Composable
private fun ownTurn(): Turn? {
    val ctx = LocalContext.current
    val steps = WatchRoute.steps; val h = WatchLocation.here
    if (steps.isEmpty() || h == null) return null
    var i = WatchRoute.stepIdx.coerceIn(0, steps.size - 1)
    var st = steps[i]
    var d = meters(h.latitude, h.longitude, st.lat, st.lon)
    // passed: within 20 m of the turn, the next one is shown
    if (d < 20 && i < steps.size - 1) { i++; WatchRoute.stepIdx = i; st = steps[i]; d = meters(h.latitude, h.longitude, st.lat, st.lon); buzz(ctx) }
    var left = d
    for (k in i until steps.size - 1) left += meters(steps[k].lat, steps[k].lon, steps[k + 1].lat, steps[k + 1].lon)
    val secs = if (WatchRoute.meters > 0) WatchRoute.seconds * (left / WatchRoute.meters).coerceIn(0.0, 1.0) else 0.0
    return Turn(st.angle, d, st.text, left, secs, st.type == "arrive", false)
}

/** The arrow of a turn: an arrow pointing up is "ahead". */
@Composable
private fun TurnArrow(angle: Float, sizeDp: Int, color: Color = Color.White) {
    Canvas(Modifier.size(sizeDp.dp)) {
        val w = this.size.width; val c = center
        rotate(angle - 90f, c) {
            drawLine(color, Offset(c.x, c.y + w * .38f), Offset(c.x, c.y - w * .2f), w * .13f, StrokeCap.Round)
            val head = Path().apply { moveTo(c.x, c.y - w * .45f); lineTo(c.x - w * .25f, c.y - w * .12f); lineTo(c.x + w * .25f, c.y - w * .12f); close() }
            drawPath(head, color)
        }
    }
}

@Composable
private fun TurnCard(t: Turn, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xE6101418)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (t.arrive) T("🏁", size = 18.sp) else TurnArrow(t.angle, 26, W.accent)
        Column(Modifier.padding(start = 6.dp).width(104.dp)) {
            T(distText(t.dist), size = 15.sp, weight = FontWeight.Bold, maxLines = 1)
            T(t.text, color = W.sub, size = 10.sp, maxLines = 1)
        }
    }
}

/** The navigation page: the turn big in the middle, the time and distance left under it. */
@Composable
private fun NavPage(onMap: () -> Unit) {
    val nav = rememberPhoneNav()
    val t = nav ?: ownTurn()
    Page {
        Column(Modifier.fillMaxSize().padding(horizontal = 26.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (t == null) {
                T("Not navigating", color = W.sub, size = 14.sp)
                T("Start a route in Pulse Maps on the phone, or pick a place here", color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 10.dp)) { RoundButton("🗺", size = 44.dp) { onMap() } }
                return@Column
            }
            if (t.arrive) T("🏁", size = 40.sp) else TurnArrow(t.angle, 74, W.accent)
            T(distText(t.dist), size = 26.sp, weight = FontWeight.Bold)
            T(t.text, size = 13.sp, align = TextAlign.Center, maxLines = 3)
            T(minText(t.secs) + " · " + distText(t.left) + if (t.phone) "  📱" else "", color = W.sub, size = 11.sp, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundButton("🗺", size = 38.dp, textSize = 15.sp) { onMap() }
                if (!t.phone) RoundButton("✕", size = 38.dp, textSize = 15.sp, color = W.red.copy(alpha = .5f)) { WatchRoute.clear(); onMap() }
            }
        }
    }
}

/** The map's menu: navigation, search by voice or keyboard, the phone's places, the style. */
@Composable
private fun MapMenu(onPage: (String) -> Unit, onPick: (MapPlace) -> Unit, onResults: (List<MapPlace>) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var style by remember { mutableIntStateOf(Prefs.int("mapStyle", 0)) }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val q = r.data?.let { RemoteInput.getResultsFromIntent(it)?.getCharSequence("q")?.toString() }?.trim().orEmpty()
        if (q.isNotEmpty()) scope.launch {
            busy = true; msg = ""
            val l = searchPlaces(ctx, q)
            busy = false
            if (l.isEmpty()) msg = "Nothing found" else if (l.size == 1) onPick(l[0]) else onResults(l)
        }
    }
    Page {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Maps") }
            item { Chip("Map", "🗺", "Back to the map") { onPage("map") } }
            item { Chip(if (busy) "Searching…" else "Search", "🔍", msg.ifEmpty { "Speak or type a place" }) {
                val i: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                RemoteInputIntentHelper.putRemoteInputsExtra(i, listOf(RemoteInput.Builder("q").setLabel("Where to?").build()))
                runCatching { input.launch(i) }
            } }
            item { Chip("Navigation", "🧭", if (WatchRoute.line.isNotEmpty()) "Following " + (WatchRoute.dest?.name ?: "the route") else "The turns on the wrist") { onPage("nav") } }
            item { Chip("Saved places", "⭐", "Kept and recent, from the phone") { onPage("saved") } }
            item { Chip("Style", "🎨", MapStyle.NAMES[style]) { style = (style + 1) % MapStyle.NAMES.size; Prefs.putInt("mapStyle", style) } }
            if (WatchRoute.line.isNotEmpty()) item { Chip("End the route", "✕", WatchRoute.dest?.name, color = W.red.copy(alpha = .3f)) { WatchRoute.clear() } }
        }
    }
}

/** A search: through Pulse on the phone (its search knows more), straight from the watch when the phone is not there. */
private suspend fun searchPlaces(c: Context, q: String): List<MapPlace> {
    val h = WatchLocation.here
    val b = JSONObject().put("q", q).also { if (h != null) it.put("lat", h.latitude).put("lon", h.longitude) }
    val o = if (hasLink(c)) PhoneLink.tryAsk(c, "map_search", b) else null
    o?.optJSONArray("items")?.let { a -> if (a.length() > 0) return (0 until a.length()).map { MapPlace.of(a.getJSONObject(it)) } }
    return withContext(Dispatchers.IO) {
        runCatching {
            var u = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=8&q=" + URLEncoder.encode(q, "UTF-8")
            if (h != null) u += "&viewbox=${h.longitude - .3},${h.latitude + .3},${h.longitude + .3},${h.latitude - .3}"
            val con = URL(u).openConnection() as HttpURLConnection
            con.setRequestProperty("User-Agent", "PulseWatch/1.3 (Wear OS)"); con.connectTimeout = 10_000; con.readTimeout = 15_000
            val a = org.json.JSONArray(try { con.inputStream.bufferedReader().use { it.readText() } } finally { con.disconnect() })
            (0 until a.length()).map { i -> a.getJSONObject(i).let { p ->
                val full = p.optString("display_name")
                MapPlace(p.optString("name").ifBlank { full.substringBefore(',') }, full.substringAfter(", ", ""), p.optString("lat").toDouble(), p.optString("lon").toDouble())
            } }
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun PlaceList(title: String, l: List<MapPlace>, onPick: (MapPlace) -> Unit) {
    val h = WatchLocation.here
    Page {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header(title) }
            if (l.isEmpty()) item { T("Nothing here", color = W.sub, size = 13.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            items(l) { p ->
                val d = h?.let { distText(meters(it.latitude, it.longitude, p.lat, p.lon)) }
                Chip(p.name.ifBlank { "Place" }, "📍", listOfNotNull(d, p.detail.takeIf { it.isNotBlank() }).joinToString(" · ")) { onPick(p) }
            }
        }
    }
}

/** The places kept in Pulse Maps on the phone (the stars), and the last ones opened there. */
@Composable
private fun SavedPlaces(onPick: (MapPlace) -> Unit) {
    val ctx = LocalContext.current
    var kept by remember { mutableStateOf(listOf<MapPlace>()) }
    var recent by remember { mutableStateOf(listOf<MapPlace>()) }
    var state by remember { mutableStateOf("…") }
    LaunchedEffect(Unit) {
        // the last answer is kept on the watch, so the list is there without the phone
        fun read(o: JSONObject) {
            kept = o.optJSONArray("kept")?.let { a -> (0 until a.length()).map { MapPlace.of(a.getJSONObject(it)) } } ?: emptyList()
            recent = o.optJSONArray("recent")?.let { a -> (0 until a.length()).map { MapPlace.of(a.getJSONObject(it)) } } ?: emptyList()
        }
        runCatching { read(JSONObject(Prefs.string("mapPlaces", "{}"))) }
        val o = if (hasLink(ctx)) PhoneLink.tryAsk(ctx, "map_places") else null
        if (o != null && o.has("kept")) { read(o); Prefs.putString("mapPlaces", o.toString()); state = "" } else state = if (kept.isEmpty() && recent.isEmpty()) "The phone is not there" else ""
    }
    Page {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Saved places") }
            if (state.isNotEmpty()) item { T(state, color = W.sub, size = 12.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            items(kept) { p -> Chip(p.name, "⭐", p.detail.takeIf { it.isNotBlank() }) { onPick(p) } }
            if (recent.isNotEmpty()) item { T("Recent", color = W.sub, size = 12.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) }
            items(recent) { p -> Chip(p.name, "🕘", p.detail.takeIf { it.isNotBlank() }) { onPick(p) } }
        }
    }
}

/** A place: how far it is, and what to do with it (see it on the map, walk there with the watch, navigate there on the phone, keep it). */
@Composable
private fun PlacePage(p: MapPlace, onMap: () -> Unit, onNav: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }
    val h = WatchLocation.here
    fun route(mode: String) = scope.launch {
        val from = WatchLocation.here ?: run { msg = "No location yet"; return@launch }
        msg = "Planning…"
        val o = if (hasLink(ctx)) PhoneLink.tryAsk(ctx, "map_route", JSONObject().put("flat", from.latitude).put("flon", from.longitude).put("tlat", p.lat).put("tlon", p.lon).put("mode", mode)) else null
        if (o == null || !o.has("line")) { msg = "No route (the phone plans it)"; return@launch }
        WatchRoute.set(o, p); msg = ""; tick(ctx); onNav()
    }
    Page {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header(p.name.ifBlank { "Place" }) }
            item {
                T(listOfNotNull(h?.let { distText(meters(it.latitude, it.longitude, p.lat, p.lon)) }, p.detail.takeIf { it.isNotBlank() }).joinToString(" · ").ifEmpty { "%.5f, %.5f".format(p.lat, p.lon) },
                    color = W.sub, size = 12.sp, align = TextAlign.Center, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
            if (msg.isNotEmpty()) item { T(msg, color = W.accent, size = 12.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            item { Chip("On the map", "🗺") { onMap() } }
            item { Chip("Walk there", "🚶", "The turns on the watch") { route("foot") } }
            item { Chip("Cycle there", "🚲", "The turns on the watch") { route("bike") } }
            item { Chip("Navigate on the phone", "🚗", "Pulse Maps starts the route") {
                scope.launch { val o = if (hasLink(ctx)) PhoneLink.tryAsk(ctx, "map_go", p.json().put("mode", "car")) else null
                    msg = if (o?.optBoolean("ok") == true) "Started on the phone" else "The phone is not there"; if (o?.optBoolean("ok") == true) onNav() }
            } }
            item { Chip("Keep", "⭐", "A star in Pulse Maps") {
                scope.launch { val o = if (hasLink(ctx)) PhoneLink.tryAsk(ctx, "map_keep", p.json()) else null
                    msg = if (o != null) "Changed on the phone" else "The phone is not there"; if (o != null) Prefs.putString("mapPlaces", o.toString()) }
            } }
        }
    }
}
