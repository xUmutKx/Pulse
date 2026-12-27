package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Every stop on the map, not only the ones by the person: the map's own (from its deepest tiles, so they are there at once and also offline), the timetables'
 * (Transitous) and Tekulaş's, made one list. They come square by square as the map moves and stay; a square is asked for once, and one that fails leaves what is
 * shown and is asked again later. From far off only a few of them stand for the rest.
 */
internal object MapStops {
    private const val SRC = "pulse-mstops"; private const val HIT = "pulse-mstop-hit"
    /** The few from here on, all of them from [ALL] on, their signs from [SIGN] on. */
    private const val FEW = 13f; private const val ALL = 14.4f; private const val SIGN = 16f
    /** New squares are asked for from this zoom on (further off a view has too many of them). */
    private const val LOAD = 13.6
    private const val DAY = 86_400_000L

    private val held = LinkedHashMap<Long, List<MStop>>(64, .75f, true)
    private val again = HashMap<Long, Long>()      // squares not whole yet: when they may be asked for again
    private val busy = HashSet<Long>()
    @Volatile private var want: Set<Long> = emptySet()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO); private val gate = Semaphore(4)
    @Volatile private var tek: List<MStop> = emptyList(); @Volatile private var tekAt = 0L
    /** Goes up when a square's stops have come. */
    private var rev by mutableIntStateOf(0)
    @Volatile var shown: List<MStop> = emptyList(); private set

    private fun hex(kind: String) = transitHex(transitColor(when (kind) { "rail" -> "subway"; else -> kind }))

    // ---------------------------------------------------------------- the squares

    private fun read(ctx: Context, x: Int, y: Int) {
        val k = StopData.key(x, y); val f = File(StopNet.dir(ctx), "s_${x}_$y")
        val kept = if (f.exists()) Kept.read(f)?.let { runCatching { StopData.fromJson(it) }.getOrNull() } else null
        if (kept != null) { put(k, kept); if (System.currentTimeMillis() - f.lastModified() < 10 * DAY) return }
        if (k !in want) return
        val own = runCatching { CityTiles.places(File(ctx.cacheDir, "city14"), x, y) }.getOrNull()?.mapNotNull { p ->
            val kind = when (p.text("subclass")) { "bus_stop", "bus_station" -> "bus"; "tram_stop" -> "tram"; "ferry_terminal" -> "ferry"; else -> return@mapNotNull null }
            val at = p.parts.firstOrNull()?.firstOrNull() ?: return@mapNotNull null
            MStop(p.text("name"), at[1], at[0], kind) }
        if (own != null && kept == null) put(k, StopData.merge(own, emptyList()))
        val times = StopNet.stopsIn(StopData.box(x, y))
        if (own == null && times == null) { synchronized(held) { again[k] = System.currentTimeMillis() + 60_000L }; return }
        val all = StopData.merge(own ?: kept.orEmpty(), times ?: kept.orEmpty().filter { it.tid.isNotEmpty() })
        put(k, all)
        // only a square that has both is kept as done
        if (own != null && times != null) Kept.write(f, StopData.toJson(all)) else synchronized(held) { again[k] = System.currentTimeMillis() + 300_000L }
    }
    private fun put(k: Long, l: List<MStop>) { StopData.thin(l); synchronized(held) { held[k] = l; while (held.size > 90) { val i = held.keys.iterator(); i.next(); i.remove() }; rev++ } }

    /** Asks for the squares that are not here yet, the nearest first. */
    private fun need(ctx: Context, squares: List<Pair<Int, Int>>) {
        want = squares.map { StopData.key(it.first, it.second) }.toSet(); val now = System.currentTimeMillis()
        for ((x, y) in squares) { val k = StopData.key(x, y)
            // here and whole, being asked for, or asked in vain a moment ago: not now
            val go = synchronized(held) { if (k in busy || (again[k] ?: (if (k in held) Long.MAX_VALUE else 0L)) > now) false else { again.remove(k); busy.add(k) } }
            if (go) scope.launch { try { gate.withPermit { runCatching { read(ctx, x, y) } } } finally { synchronized(held) { busy.remove(k) } } } }
    }

    /** Tekulaş's stops, from its lines (they are fetched once and kept two weeks). */
    private fun needTek(ctx: Context) {
        val now = System.currentTimeMillis(); if (tek.isNotEmpty() || now - tekAt < 90_000L) return; tekAt = now
        scope.launch { runCatching {
            Tekulas.init(ctx); val r = Tekulas.allRoutes(); if (r.isEmpty()) return@runCatching
            val l = r.flatMap { it.go.stops + it.back.stops }.distinctBy { it.name + "%.5f,%.5f".format(java.util.Locale.US, it.lat, it.lon) }.map { MStop(StopData.nice(it.name), it.lat, it.lon, "bus", tek = true) }
            val one = StopData.merge(emptyList(), l); synchronized(held) { tek = one; rev++ } } }
    }

    /** The stops of the squares round a place. */
    private fun around(x: Int, y: Int, reach: Int): List<MStop> {
        val sq = synchronized(held) { (-reach..reach).flatMap { dx -> (-reach..reach).mapNotNull { dy -> held[StopData.key(x + dx, y + dy)] } } }.flatten()
        val b0 = StopData.box((x - reach).coerceAtLeast(0), (y + reach).coerceAtMost(StopData.N - 1)); val b1 = StopData.box((x + reach).coerceAtMost(StopData.N - 1), (y - reach).coerceAtLeast(0))
        val t = tek.filter { it.lat in b0[0]..b1[2] && it.lon in b0[1]..b1[3] }
        if (t.isEmpty()) return sq
        return StopData.merge(sq, t).also { StopData.thin(it) }
    }

    // ---------------------------------------------------------------- on the map

    private fun below(s: Style) = listOf("pulse-route-casing", "pulse-tline-casing", "pulse-pin").firstOrNull { s.getLayer(it) != null }
    private fun add(s: Style, l: Layer) { val b = below(s); if (b != null) s.addLayerBelow(l, b) else s.addLayer(l) }

    /** The stops lie quietly on the map: grey and half seen through; only the one that is open has its colour. */
    private const val SEEN = .5f
    private fun grey(dark: Boolean) = if (dark) "#8E939C" else "#7A808A"

    private fun install(s: Style, json: String, dark: Boolean, dens: Float) {
        s.addSource(GeoJsonSource(SRC, json))
        for (k in listOf("bus", "tram", "rail", "ferry")) s.addImage("$SRC-$k", sign(k, dens, grey(dark)))
        val edge = if (dark) "#000000" else "#FFFFFF"
        fun dot(id: String, few: Boolean) = CircleLayer(id, SRC).withProperties(PropertyFactory.circleColor(grey(dark)), PropertyFactory.circleOpacity(SEEN), PropertyFactory.circleStrokeColor(edge), PropertyFactory.circleStrokeOpacity(SEEN), PropertyFactory.circleStrokeWidth(1f),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(13, 2.2f), Expression.stop(16, 4.6f))))
            .apply { if (few) setFilter(Expression.eq(Expression.get("f"), Expression.literal(1))) }
        add(s, dot("$SRC-few", true).apply { minZoom = FEW; maxZoom = ALL }); add(s, dot("$SRC-dot", false).apply { minZoom = ALL; maxZoom = SIGN })
        add(s, SymbolLayer("$SRC-sign", SRC).withProperties(PropertyFactory.iconImage(Expression.concat(Expression.literal("$SRC-"), Expression.get("k"))), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true), PropertyFactory.iconOpacity(SEEN + .1f),
            PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(16, .62f), Expression.stop(18, 1f)))).apply { minZoom = SIGN })
        add(s, SymbolLayer("$SRC-name", SRC).withProperties(PropertyFactory.textField(Expression.get("n")), PropertyFactory.textFont(arrayOf("Noto Sans Regular")), PropertyFactory.textSize(11f),
            PropertyFactory.textOffset(arrayOf(0f, 1.2f)), PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP), PropertyFactory.textMaxWidth(8f),
            PropertyFactory.textColor(if (dark) "#DDE6F5" else "#1B2A49"), PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.textHaloWidth(1.4f)).apply { minZoom = 16.6f })
    }

    /** The sign of a stop: its vehicle in white on the kind's colour. */
    private fun sign(kind: String, dens: Float, tint: String = hex(kind)): Bitmap {
        val n = (22 * dens).toInt().coerceAtLeast(22); val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); val c = Canvas(b); val u = n / 24f; val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun box(l: Float, t: Float, r: Float, bo: Float, rad: Float, col: Int) { p.color = col; c.drawRoundRect(RectF(l * u, t * u, r * u, bo * u), rad * u, rad * u, p) }
        val body = Color.parseColor(tint)
        box(0f, 0f, 24f, 24f, 6.5f, Color.WHITE); box(1.4f, 1.4f, 22.6f, 22.6f, 5.4f, body)
        when (kind) {
            "ferry" -> { val w = android.graphics.Path().apply { moveTo(4.5f * u, 13f * u); lineTo(19.5f * u, 13f * u); lineTo(17f * u, 18.5f * u); lineTo(7f * u, 18.5f * u); close() }; p.color = Color.WHITE; c.drawPath(w, p); box(7f, 8.5f, 16.5f, 12.2f, .8f, Color.WHITE); box(10.5f, 5f, 13.5f, 8.5f, .5f, Color.WHITE) }
            else -> {
                if (kind != "bus") { p.color = Color.WHITE; p.strokeWidth = 1.2f * u; c.drawLine(9f * u, 3.6f * u, 15f * u, 3.6f * u, p); c.drawLine(12f * u, 3.6f * u, 12f * u, 5.4f * u, p) }
                box(6f, 5f, 18f, 17.5f, 2.4f, Color.WHITE); box(7.5f, 7.4f, 16.5f, 12f, 1f, body)
                p.color = body; c.drawCircle(8.8f * u, 14.8f * u, 1.1f * u, p); c.drawCircle(15.2f * u, 14.8f * u, 1.1f * u, p)
                box(7.2f, 17f, 9.6f, 19.6f, .8f, Color.WHITE); box(14.4f, 17f, 16.8f, 19.6f, .8f, Color.WHITE)
            }
        }
        return b
    }

    private fun json(l: List<MStop>): String { val a = JSONArray(); for (s in l) a.put(MapNav.pointJson(s.lat, s.lon, JSONObject().put("n", s.name).put("k", s.kind).put("c", hex(s.kind)).put("f", if (s.few) 1 else 0)))
        return JSONObject().put("type", "FeatureCollection").put("features", a).toString() }

    private val LAYERS = listOf("$SRC-few", "$SRC-dot", "$SRC-sign", "$SRC-name")
    private fun off(s: Style) { runCatching { LAYERS.forEach { id -> s.getLayer(id)?.let { s.removeLayer(it) } }; s.getSource(SRC)?.let { s.removeSource(it) } } }

    /** The map's own bus signs (a blue square and a second name under ours) are left out while ours are on; each layer gets its own filter back afterwards. */
    private val own = java.util.WeakHashMap<Style, HashMap<String, Expression?>>()
    private fun hideOwn(s: Style, hide: Boolean) { runCatching {
        val kept = own.getOrPut(s) { HashMap() }
        for (l in s.layers) { if (l !is SymbolLayer || runCatching { l.sourceLayer }.getOrNull() != "poi") continue
            if (hide) { if (l.id in kept) continue
                val f = l.filter; kept[l.id] = f; val no = Expression.neq(Expression.get("class"), Expression.literal("bus")); l.setFilter(if (f == null) no else Expression.all(f, no)) }
            else if (l.id in kept) l.setFilter(kept[l.id] ?: Expression.literal(true)) }
        if (!hide) kept.clear()
    } }

    /** The stop that is open: larger, with a ring round it; null takes the ring away. */
    fun mark(s: Style?, p: MStop?, dens: Float) { if (s == null) return; runCatching {
        if (!s.isFullyLoaded && p == null) return
        val j = if (p == null) "{\"type\":\"FeatureCollection\",\"features\":[]}" else JSONObject().put("type", "FeatureCollection").put("features", JSONArray().put(MapNav.pointJson(p.lat, p.lon, JSONObject().put("c", hex(p.kind)).put("k", p.kind)))).toString()
        val src = s.getSource(HIT) as? GeoJsonSource
        if (src != null) { src.setGeoJson(j); return }
        if (p == null) return
        for (k in listOf("bus", "tram", "rail", "ferry")) if (s.getImage("$HIT-$k") == null) s.addImage("$HIT-$k", sign(k, dens * 1.35f))
        s.addSource(GeoJsonSource(HIT, j)); val col = Expression.toColor(Expression.get("c"))
        s.addLayer(CircleLayer("$HIT-halo", HIT).withProperties(PropertyFactory.circleColor(col), PropertyFactory.circleOpacity(.22f), PropertyFactory.circleRadius(30f)))
        s.addLayer(CircleLayer("$HIT-ring", HIT).withProperties(PropertyFactory.circleColor("#FFFFFF"), PropertyFactory.circleRadius(20f), PropertyFactory.circleStrokeColor(col), PropertyFactory.circleStrokeWidth(4f)))
        s.addLayer(SymbolLayer("$HIT-sign", HIT).withProperties(PropertyFactory.iconImage(Expression.concat(Expression.literal("$HIT-"), Expression.get("k"))), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true)))
    } }

    /** While a line is drawn the other stops step back. */
    fun faint(s: Style?, on: Boolean) { if (s == null) return; runCatching { val o = if (on) .2f else SEEN
        for (id in listOf("$SRC-few", "$SRC-dot")) s.getLayer(id)?.setProperties(PropertyFactory.circleOpacity(o), PropertyFactory.circleStrokeOpacity(o))
        s.getLayer("$SRC-sign")?.setProperties(PropertyFactory.iconOpacity(if (on) o else SEEN + .1f)); s.getLayer("$SRC-name")?.setProperties(PropertyFactory.textOpacity(if (on) 0f else 1f)) } }

    // ---------------------------------------------------------------- the finger

    /** The stop under a tap and how far from it (in pixels), among the ones drawn at this zoom. */
    fun at(m: MapLibreMap, p: LatLng, x: Float, y: Float, r: Float): Pair<MStop, Float>? {
        val z = m.cameraPosition.zoom; if (z < FEW) return null
        // a tilted view squeezes the far end: a wide look on the ground first, then on the screen
        val reach = (m.projection.getMetersPerPixelAtLatitude(p.latitude) * r * 4).coerceIn(40.0, 1500.0); val dLat = reach / 110540.0; val dLon = reach / (111320.0 * cos(Math.toRadians(p.latitude)))
        return shown.asSequence().filter { (z >= ALL || it.few) && Math.abs(it.lat - p.latitude) < dLat && Math.abs(it.lon - p.longitude) < dLon }
            .map { val s = m.projection.toScreenLocation(LatLng(it.lat, it.lon)); it to hypot(s.x - x, s.y - y) }.filter { it.second <= r }.minByOrNull { it.second }
    }

    /** The stop at a place (a stop of a list or of the map's own signs), or a new one there when none is known. */
    fun near(name: String, lat: Double, lon: Double, kind: String = "bus", r: Double = 45.0): MStop {
        val n = StopData.norm(name)
        return shown.map { it to StopData.m(lat, lon, it.lat, it.lon) }.filter { it.second < r }.minByOrNull { (s, d) -> d + if (n.isNotEmpty() && StopData.norm(s.name) != n) 30 else 0 }?.first ?: MStop(name, lat, lon, kind)
    }

    /** The same stop's other pole that a timetable knows. */
    fun twin(s: MStop): MStop? { val n = StopData.norm(s.name)
        return shown.filter { it.tid.isNotEmpty() && (it.kind == "bus") == (s.kind == "bus") && StopData.m(s.lat, s.lon, it.lat, it.lon) < (if (s.kind == "bus") 45 else 130) && StopData.norm(it.name) == n }.minByOrNull { StopData.m(s.lat, s.lon, it.lat, it.lon) } }

    /** Keeps the stops of the view on the map: [tick] goes up when the camera rests. */
    @Composable
    fun Effects(map: MapLibreMap?, style: Style?, on: Boolean, dark: Boolean, tick: Int, dens: Float) {
        val ctx = LocalContext.current; val last = remember(style, on, dark) { arrayOf("") }
        LaunchedEffect(style, on, dark, tick, rev) {
            val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
            if (!on) { off(s); hideOwn(s, false); shown = emptyList(); return@LaunchedEffect }
            hideOwn(s, true)
            // several squares coming in one after another are drawn together
            delay(if (last[0].isEmpty()) 60 else 260)
            val c = m.cameraPosition; val t = c.target ?: return@LaunchedEffect; if (c.zoom < FEW - .4) return@LaunchedEffect
            val b = m.projection.visibleRegion.latLngBounds; val x = StopData.tx(t.longitude); val y = StopData.ty(t.latitude)
            if (c.zoom >= LOAD) {
                need(ctx.applicationContext, StopData.squares(b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast, t.latitude, t.longitude, if (c.zoom >= 15) 6 else 12))
                if (Tekulas.inArea(t.latitude, t.longitude)) needTek(ctx.applicationContext)
            }
            // nothing new and still inside what was drawn: nothing is sent to the map again
            val sig = "$rev/${x / 2}/${y / 2}"; if (sig == last[0] && s.getSource(SRC) != null) return@LaunchedEffect
            val (l, j) = withContext(Dispatchers.Default) { val l = around(x / 2 * 2, y / 2 * 2, 3); l to json(l) }
            if (l.isEmpty() && shown.isNotEmpty() && s.getSource(SRC) != null) return@LaunchedEffect
            runCatching {
                val src = s.getSource(SRC) as? GeoJsonSource
                if (src != null) src.setGeoJson(j) else { off(s); install(s, j, dark, dens) }
                shown = l; last[0] = sig
            }
        }
    }
}
