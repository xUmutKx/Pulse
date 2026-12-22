package com.umutk.pulse.extras.rotabul

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.umutk.pulse.T
import com.umutk.pulse.bevel
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

/** A small map without any engine: the picture tiles of OpenStreetMap, drawn on a Canvas. Used on the main thread only. */
internal object Tiles {
    private val mem = LruCache<String, ImageBitmap>(100)
    /** Counts the tiles that came in: the map draws itself again. */
    var tick by mutableIntStateOf(0)
    private val sem = Semaphore(6)
    private val busy = HashSet<String>()
    private val failed = HashMap<String, Long>()
    @Volatile private var hostIdx = 0
    private val hosts = listOf(
        "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
        "https://tile.openstreetmap.de/{z}/{x}/{y}.png",
        "https://a.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png",
        "https://tile.opentopomap.org/{z}/{x}/{y}.png"
    )
    fun get(k: String): ImageBitmap? = mem.get(k)
    /** Not here, not on its way, and not refused in the last seconds. */
    fun wanted(k: String) = k !in busy && (failed[k]?.let { System.currentTimeMillis() - it > 15000 } ?: true)

    suspend fun load(z: Int, x: Int, y: Int) {
        val k = "$z/$x/$y"
        if (mem.get(k) != null || !wanted(k)) return
        busy.add(k)
        try {
            sem.withPermit {
                val bmp = withContext(Dispatchers.IO) { fetch(z, x, y) }
                if (bmp != null) { mem.put(k, bmp); failed.remove(k); tick++ } else failed[k] = System.currentTimeMillis()
            }
        } finally { busy.remove(k) }
    }

    private fun fetch(z: Int, x: Int, y: Int): ImageBitmap? {
        for (h in hosts.indices) {
            val i = (hostIdx + h) % hosts.size
            val b = runCatching {
                val c = URL(hosts[i].replace("{z}", "$z").replace("{x}", "$x").replace("{y}", "$y")).openConnection() as HttpURLConnection
                try {
                    c.setRequestProperty("User-Agent", ROTA_UA); c.connectTimeout = 8000; c.readTimeout = 10000
                    // 16-bit pixels: half the memory, and a map has no gradients
                    if (c.responseCode != 200) null else c.inputStream.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }) }?.asImageBitmap()
                } finally { c.disconnect() }
            }.getOrNull()
            if (b != null) { hostIdx = i; return b }
        }
        return null
    }
}

private const val TS = 256.0

/** The light tiles for a dark look: inverted, without colour, dark. */
private val DARK = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    -0.33f, -0.62f, -0.12f, 0f, 255f,
    -0.33f, -0.62f, -0.12f, 0f, 258f,
    -0.33f, -0.62f, -0.12f, 0f, 268f,
    0f, 0f, 0f, 1f, 0f)))
private fun lonToX(lon: Double, z: Double) = (lon + 180.0) / 360.0 * TS * 2.0.pow(z)
private fun latToY(lat: Double, z: Double): Double { val r = Math.toRadians(lat); return (1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * TS * 2.0.pow(z) }
private fun xToLon(x: Double, z: Double) = x / (TS * 2.0.pow(z)) * 360.0 - 180.0
private fun yToLat(y: Double, z: Double): Double { val n = PI - 2 * PI * y / (TS * 2.0.pow(z)); return Math.toDegrees(atan(0.5 * (exp(n) - exp(-n)))) }

internal class MapState(lat: Double, lon: Double, zoom: Double) {
    var lat by mutableDoubleStateOf(lat)
    var lon by mutableDoubleStateOf(lon)
    var zoom by mutableDoubleStateOf(zoom)
    var size by mutableStateOf(IntSize.Zero)
    fun toScreen(la: Double, lo: Double): Offset {
        val cx = lonToX(lon, zoom); val cy = latToY(lat, zoom)
        return Offset((lonToX(lo, zoom) - cx + size.width / 2).toFloat(), (latToY(la, zoom) - cy + size.height / 2).toFloat())
    }
    fun toGeo(p: Offset): Pair<Double, Double> {
        val x = lonToX(lon, zoom) + p.x - size.width / 2; val y = latToY(lat, zoom) + p.y - size.height / 2
        return yToLat(y, zoom) to xToLon(x, zoom)
    }
    fun move(la: Double, lo: Double) { lat = la.coerceIn(-84.0, 84.0); lon = (lo + 540.0).mod(360.0) - 180.0 }
}

internal data class Pin(val lat: Double, val lon: Double, val label: String, val id: String, val hot: Boolean = false)

/** A button that lies on the map, drawn like the look's own buttons. */
@Composable
internal fun MapBtn(icon: String, label: String, onClick: () -> Unit) {
    val t = T
    val shape = if (t.material) CircleShape else RoundedCornerShape(t.radius.coerceAtMost(4.dp))
    Box(Modifier.size(40.dp).then(if (t.bevel) Modifier.background(Color(0xFFC0C0C0)).bevel(true) else Modifier.clip(shape).background(if (t.dark) Color(0xFF101010) else Color.White).border(1.dp, if (t.dark) Color(0xFF3A3A3A) else Color(0xFFBDBDBD), shape))) {
        RIconBtn(icon, label, if (t.bevel || !t.dark) Color.Black else Color.White, 20.dp, onClick = onClick)
    }
}

@Composable
internal fun MapView(st: MapState, pins: List<Pin>, modifier: Modifier = Modifier, onTap: ((Double, Double) -> Unit)? = null, onPin: ((Pin) -> Unit)? = null, moves: Boolean = true) {
    val scope = rememberCoroutineScope()
    val dark = T.dark
    val tap by rememberUpdatedState(onTap)
    val shape = if (T.material) RoundedCornerShape(12.dp) else RoundedCornerShape(T.radius.coerceAtMost(4.dp))
    Box(modifier.clipToBounds().background(if (dark) Color.Black else Color(0xFFE4E4E0)).onSizeChanged { st.size = it }
        .then(if (!moves) Modifier else Modifier.pointerInput(st) {
            detectTransformGestures { centroid, pan, zoomCh, _ ->
                val before = st.toGeo(centroid)
                st.zoom = (st.zoom + ln(zoomCh.toDouble()) / ln(2.0)).coerceIn(3.0, 18.5)
                st.move(yToLat(latToY(st.lat, st.zoom) - pan.y, st.zoom), xToLon(lonToX(st.lon, st.zoom) - pan.x, st.zoom))
                if (zoomCh != 1f) { val after = st.toGeo(centroid + pan); st.move(st.lat + before.first - after.first, st.lon + before.second - after.second) }
            }
        })
        .pointerInput(st) { detectTapGestures { p -> tap?.let { val (a, b) = st.toGeo(p); it(a, b) } } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (Tiles.tick < 0 || st.size.width == 0) return@Canvas
            val lvl = floor(st.zoom).toInt().coerceIn(2, 18)
            val scale = 2.0.pow(st.zoom - lvl)
            val cx = lonToX(st.lon, lvl.toDouble()); val cy = latToY(st.lat, lvl.toDouble())
            val tpx = TS * scale
            val x0 = cx - size.width / 2 / scale; val y0 = cy - size.height / 2 / scale
            val n = 1 shl lvl
            val tx0 = floor(x0 / TS).toInt(); val ty0 = floor(y0 / TS).toInt()
            val tx1 = floor((x0 + size.width / scale) / TS).toInt(); val ty1 = floor((y0 + size.height / scale) / TS).toInt()
            for (tx in tx0..tx1) for (ty in ty0..ty1) {
                if (ty < 0 || ty >= n) continue
                val wx = ((tx % n) + n) % n
                val k = "$lvl/$wx/$ty"
                val bmp = Tiles.get(k)
                if (bmp != null) {
                    val left = ((tx * TS - x0) * scale).toFloat(); val top = ((ty * TS - y0) * scale).toFloat()
                    drawImage(bmp, srcOffset = IntOffset.Zero, srcSize = IntSize(bmp.width, bmp.height),
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()), dstSize = IntSize(tpx.roundToInt() + 1, tpx.roundToInt() + 1), colorFilter = if (dark) DARK else null)
                } else if (Tiles.wanted(k)) scope.launch { Tiles.load(lvl, wx, ty) }
            }
        }
        val hot = good(); val face = if (dark) Color(0xFF1E1E1E) else Color.White; val ink = if (dark) Color.White else Color.Black
        val hotInk = if (dark) Color.Black else Color.White; val edge = if (dark) Color(0x55FFFFFF) else Color(0x55000000)
        // the cheapest one is drawn last, over the others
        pins.sortedBy { it.hot }.forEach { p ->
            val o = st.toScreen(p.lat, p.lon)
            if (o.x < -100 || o.y < -60 || o.x > st.size.width + 100 || o.y > st.size.height + 60) return@forEach
            Box(Modifier.offset { IntOffset(o.x.roundToInt(), o.y.roundToInt()) }) {
                Tx(p.label, Modifier.offset((-24).dp, (-32).dp).clip(shape).background(if (p.hot) hot else face).border(1.dp, edge, shape).clickable(enabled = onPin != null) { onPin?.invoke(p) }.padding(horizontal = 8.dp, vertical = 4.dp),
                    size = 12, color = if (p.hot) hotInk else ink, bold = true, lines = 1)
                Box(Modifier.offset((-4).dp, (-4).dp).size(8.dp).background(if (p.hot) hot else ink, CircleShape))
            }
        }
        Tx("© OpenStreetMap", Modifier.align(Alignment.BottomStart).padding(6.dp), size = 9, color = if (dark) Color(0x99FFFFFF) else Color(0x99000000))
        if (moves) Column(Modifier.align(Alignment.CenterEnd).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MapBtn("add", tr("Zoom in", "Yakınlaştır")) { st.zoom = (st.zoom + 1).coerceAtMost(18.5) }
            MapBtn("minus", tr("Zoom out", "Uzaklaştır")) { st.zoom = (st.zoom - 1).coerceAtLeast(3.0) }
        }
    }
}

private fun meLabel() = tr("You", "Sen")

/** Choosing a place on the map: the nearest airport or bus city, or the place itself for a stay. */
@Composable
internal fun MapPickScreen(mode: Mode, isFrom: Boolean) {
    val st = remember { MapState(39.0, 35.0, 5.0) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var pin by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var hit by remember { mutableStateOf<GeoHit?>(null) }
    var loading by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(Unit) { me = Loc.current(ctx); if (pin == null) me?.let { st.move(it.first, it.second); st.zoom = 11.0 } }
    fun pick(code: String, name: String) {
        Forms.of(mode).set(isFrom, code, name)
        // the list this map was opened from closes too
        Nav.back(); if (Nav.stack.lastOrNull()?.s is Screen.Pick) Nav.back()
    }
    RPage(tr("Choose on the map", "Haritadan seç")) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            MapView(st, listOfNotNull(me?.let { Pin(it.first, it.second, meLabel(), "__me") }, pin?.let { Pin(it.first, it.second, hit?.name?.ifEmpty { null } ?: "…", "sel", true) }), Modifier.fillMaxSize(), onTap = { a, b ->
                pin = a to b; hit = null; loading = true
                ask?.cancel(); ask = scope.launch { hit = Geo.reverse(a, b, if (mode == Mode.HOTEL) 14 else 10); loading = false }
            })
            val p = pin
            if (p != null) Box(Modifier.align(Alignment.BottomCenter).padding(14.dp).background(T.bg.copy(alpha = 1f), RoundedCornerShape(if (T.material) 18.dp else T.radius))) {
                RCard {
                    val here = Place("", "", "", "", p.first, p.second)
                    val near = remember(p) { when (mode) { Mode.FLIGHT -> Places.all.minByOrNull { Places.km(it, here) }; Mode.BUS -> Places.busData.minByOrNull { Places.km(it, here) }; Mode.HOTEL -> null } }
                    Tx(if (loading) tr("Getting the name…", "Yer adı alınıyor…") else hit?.name?.ifEmpty { null } ?: tr("Unnamed place", "Bilinmeyen yer"), size = 16, bold = true)
                    hit?.detail?.let { if (it.isNotEmpty()) Tx(it, size = 12, color = T.sub, lines = 2) }
                    if (near != null) Tx(if (mode == Mode.FLIGHT) tr("Nearest airport: ${near.city} ${near.code}", "En yakın havalimanı: ${near.city} ${near.code}") else tr("Nearest bus city: ${near.city}", "En yakın terminal şehri: ${near.city}"), size = 12, color = T.sub)
                    RButton(tr("Choose", "Seç"), Modifier.fillMaxWidth(), near != null || !loading) {
                        if (near != null) pick(near.code, near.city)
                        else {
                            val n = hit?.name?.ifEmpty { null } ?: String.format(Locale.US, "%.4f,%.4f", p.first, p.second)
                            pick(Places.slug(n), listOf(n, hit?.detail?.substringBefore(',') ?: "").filter { it.isNotEmpty() }.distinct().joinToString(", "))
                        }
                    }
                }
            }
        }
    }
}

/** The found hotels on the map, each with its price. */
@Composable
internal fun HotelMap(offers: List<Offer>, q: Query, modifier: Modifier, compact: Boolean = false, onOpen: (Offer) -> Unit) {
    val key = q.searchKey()
    val st = remember(key) { MapState(41.0, 29.0, 11.0) }
    val located = remember(key) { HotelSpots.of(key) }
    var center by remember(key) { mutableStateOf<GeoHit?>(null) }
    val list = offers.sortedBy { it.total }.distinctBy { it.title }.take(20)
    val ctx = LocalContext.current
    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    LaunchedEffect(Unit) { me = Loc.current(ctx) }
    LaunchedEffect(key) {
        center = Geo.photon(dest(q), null, null) ?: Geo.search(dest(q), false).firstOrNull()
        center?.let { st.move(it.lat, it.lon); st.zoom = 12.0 }
    }
    LaunchedEffect(key, list.size) {
        var w = 0; while (center == null && w < 8) { delay(700); w++ }
        for (o in list) {
            if (located.containsKey(o.title)) continue
            if (o.lat != 0.0) { located[o.title] = o.lat to o.lon; continue }
            val g = Geo.locate(o.title, dest(q), center?.lat, center?.lon)
            if (g != null) located[o.title] = g.lat to g.lon
        }
    }
    val cheapest = list.firstOrNull()?.total
    val hotels = list.mapNotNull { o -> located[o.title]?.let { Pin(it.first, it.second, (if (o.title.length > 18) o.title.take(16) + "…" else o.title) + " · " + money(o.total), o.title, o.total == cheapest) } }
    Box(modifier) {
        MapView(st, listOfNotNull(me?.let { Pin(it.first, it.second, meLabel(), "__me") }) + hotels, Modifier.fillMaxSize(), onPin = { p -> list.firstOrNull { it.title == p.id }?.let(onOpen) }, moves = !compact)
        val note = Modifier.align(Alignment.TopCenter).padding(8.dp).background(if (T.dark) Color(0xCC000000) else Color(0xCCFFFFFF), RoundedCornerShape(if (T.material) 10.dp else 2.dp)).padding(horizontal = 10.dp, vertical = 4.dp)
        Tx(if (list.isEmpty()) tr("Waiting for the hotels…", "Otel bekleniyor…") else tr("${hotels.size}/${list.size} on the map", "${hotels.size}/${list.size} otel haritada"), note, size = 11, color = if (T.dark) Color.White else Color.Black)
    }
}

/** Where the hotels are, kept for the run: the small and the full map ask for them once. */
private object HotelSpots {
    private val map = HashMap<String, androidx.compose.runtime.snapshots.SnapshotStateMap<String, Pair<Double, Double>>>()
    fun of(key: String) = map.getOrPut(key) { mutableStateMapOf() }
}

internal object Loc {
    /** The phone's place, when it may be read; an older one than half an hour only when no new one comes in twelve seconds. */
    @android.annotation.SuppressLint("MissingPermission")
    suspend fun current(ctx: Context): Pair<Double, Double>? {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return null
        val lm = ctx.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val last = runCatching { lm.getProviders(true) }.getOrDefault(emptyList()).mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 30 * 60_000) return last.latitude to last.longitude
        val prov = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        val fresh = if (prov == null) null else withTimeoutOrNull(12000) {
            suspendCancellableCoroutine<Location?> { c ->
                val l = object : LocationListener {
                    override fun onLocationChanged(location: Location) { runCatching { lm.removeUpdates(this) }; if (c.isActive) c.resume(location) }
                    // these three are abstract before Android 11
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                    @Deprecated("Deprecated in Java") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }
                c.invokeOnCancellation { runCatching { lm.removeUpdates(l) } }
                try { lm.requestLocationUpdates(prov, 0L, 0f, l, Looper.getMainLooper()) } catch (_: Exception) { if (c.isActive) c.resume(null) }
            }
        }
        return (fresh ?: last)?.let { it.latitude to it.longitude }
    }
}

/** Pictures of the hotels, made small and kept in memory. */
internal object Img {
    private val mem = LruCache<String, ImageBitmap>(40)
    private val sem = Semaphore(4)
    fun cached(u: String): ImageBitmap? = mem.get(u)
    suspend fun load(u: String, maxPx: Int = 640): ImageBitmap? {
        mem.get(u)?.let { return it }
        return sem.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    val c = URL(u).openConnection() as HttpURLConnection
                    c.setRequestProperty("User-Agent", WebEngine.UA); c.connectTimeout = 10000; c.readTimeout = 15000
                    val bytes = c.inputStream.use { it.readBytes() }
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                    var ss = 1; while (o.outWidth / ss > maxPx * 2) ss *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = ss })?.asImageBitmap()
                }.getOrNull()
            }?.also { mem.put(u, it) }
        }
    }
}

@Composable
internal fun NetImage(url: String, modifier: Modifier, placeholder: @Composable () -> Unit = {}) {
    var bmp by remember(url) { mutableStateOf(Img.cached(url)) }
    LaunchedEffect(url) { if (bmp == null && url.startsWith("http")) bmp = Img.load(url) }
    Crossfade(bmp, modifier, label = "img") { b ->
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(Modifier.fillMaxSize().background(T.text.copy(alpha = .06f)), contentAlignment = Alignment.Center) { placeholder() }
    }
}
