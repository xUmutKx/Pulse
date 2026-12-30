package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Small model trains on the map, wherever there are rails: in Türkiye those of map3d/lines.txt, elsewhere the metros and trams OpenStreetMap knows round the place ([StreetRails]). Marmaray stands where its own
 * timetable puts each train this minute, with TCDD's fast trains on the same track; all others go as the clock would have them. None of these is a live position. From afar a train is a toy larger than life, from
 * close by it has its real size; in a tunnel it is a flat shadow. A few buses drive along the bus lines where those are drawn, else along the bigger streets, and the metrobüs keeps to its own road.
 */
internal object MiniTrains {
    private const val SRC = "pulse-trains"; private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""; private const val KY = 110540.0
    const val FROM = 12.2; private const val MAX = 16; private const val FAST = 9; private const val BUS = 10; private const val BUSES = 10; private const val METROBUS = 11; private const val MANY = 14
    @Volatile private var shown = false

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer(SRC) == null) FillExtrusionLayer(SRC, SRC).withProperties(PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))), PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))), PropertyFactory.fillExtrusionOpacity(1f))
            .let { if (s.getLayer("pulse-3d") != null) s.addLayerBelow(it, "pulse-3d") else s.addLayer(it) }
        shown = false
    }
    fun clear(s: Style) { if (shown) { shown = false; (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) } }

    private var text: String? = null; private var lines: SLines? = null; private var lat0 = 0.0; private var lon0 = 0.0; private var kx = 1.0
    /** Marmaray's track each way (0 to Halkalı, 1 to Gebze), and where along it each station of the timetable lies. */
    private class Mar(val track: STrack, val at: FloatArray); private var mar: Array<Mar?> = arrayOf(null, null); private var marWay: SWay? = null

    /** Türkiye's rails come with the app, those of other places are asked of the map once and kept (see [StreetRails.text]). */
    private fun home(lat: Double, lon: Double) = lat in 35.8..42.2 && lon in 25.6..44.9
    private val dry = HashMap<String, Long>(); private var triedLat = 1e9; private var triedLon = 0.0
    /** Gets the lines round a place ready; the network only outside Türkiye, and not twice for a place that has none. */
    suspend fun prepare(c: Context, lat: Double, lon: Double, zoom: Double) = withContext(Dispatchers.IO) { val here = home(lat, lon)
        if (synchronized(this@MiniTrains) { lines != null && home(lat0, lon0) == here && Tekulas.m(lat, lon, lat0, lon0) < (if (here) 15_000 else 2_500) }) return@withContext
        val key = "%.2f,%.2f".format(Locale.US, lat, lon); if (!here && (zoom < 13 || System.currentTimeMillis() - (synchronized(dry) { dry[key] } ?: 0L) < 600_000L)) return@withContext
        val t = runCatching { if (here) text ?: c.assets.open("map3d/lines.txt").use { it.bufferedReader().readText() }.also { text = it } else StreetRails.text(java.io.File(c.cacheDir, "maps"), lat, lon) }.getOrNull()
        if (t == null) { synchronized(dry) { dry[key] = System.currentTimeMillis() }; return@withContext }
        synchronized(this@MiniTrains) { take(t, lat, lon) } }
    private fun take(t: String, lat: Double, lon: Double) {
        val l = SLines(t, lat, lon); lines = l; lat0 = lat; lon0 = lon; kx = 111320.0 * cos(Math.toRadians(lat)); mar = arrayOf(null, null); busOf = null; buses = emptyList(); road = emptyList(); fast = null; if (IstRail.inArea(lat, lon)) fast = IstRail.base.firstOrNull { it.kind == "metrobus" }?.dirs?.take(2)?.map { track(it) }
        marWay = l.ways.firstOrNull { it.kind == SWay.TRAIN && it.ref == "Marmaray" && home(lat, lon) }
        marWay?.let { w -> for (d in 0..1) { val q = w.dir(d); val east = if (q.names.last().contains("Gebze")) 1 else 0; val o = FloatArray(1)
            mar[east] = Mar(q, FloatArray(IstRail.marmarayStops.size) { i -> val s = IstRail.marmarayStops[i]; q.near(((s.lon - lon0) * kx).toFloat(), ((s.lat - lat0) * KY).toFloat(), o); o[0] }) } } }

    /** A train under way: its track, how far along its middle is, what it is and its line's colour. */
    private class Run(val track: STrack, val s: Float, val kind: Int, val color: String, /** Which of the kind's models it is. */ val look: Int = 0)

    // ---------------------------------------------------------------- buses on the bus lines, a few only
    private class Line(val track: STrack, val color: String, val look: Int, val seed: Int); private var busOf: String? = null; private var buses: List<Line> = emptyList()
    /** The longest unbroken stretch of each of a few lines; [data]: the lines as [MapBusLines] draws them, null when they are not shown. */
    @Synchronized private fun buses(data: String?) { if (data === busOf) return; busOf = data; buses = emptyList(); val f = JSONObject(data ?: return).optJSONArray("features") ?: return
        val pick = (0 until f.length()).map { f.getJSONObject(it) }.filter { it.getJSONObject("properties").optString("k") != "tram" }.sortedBy { StreetShapes.mix(it.getJSONObject("properties").optString("r").hashCode(), 7) }.distinctBy { it.getJSONObject("properties").optString("r") }
        val out = ArrayList<Line>(); for (q in pick) { if (out.size >= 14) break; val ps = q.getJSONObject("geometry").getJSONArray("coordinates"); var best: List<FloatArray> = emptyList(); var most = 0f; var cur = ArrayList<FloatArray>()
            fun size(l: List<FloatArray>): Float { var n = 0f; for (i in 1 until l.size) n += kotlin.math.hypot(l[i][0] - l[i - 1][0], l[i][1] - l[i - 1][1]); return n }
            fun close() { val n = size(cur); if (n > most) { most = n; best = cur }; cur = ArrayList() }
            for (i in 0 until ps.length()) { val a = ps.getJSONArray(i); var p = (0 until a.length()).map { val g = a.getJSONArray(it); floatArrayOf(((g.getDouble(0) - lon0) * kx).toFloat(), ((g.getDouble(1) - lat0) * KY).toFloat()) }
                if (cur.isNotEmpty()) { val e = cur.last(); fun far(z: FloatArray): Float { return kotlin.math.hypot(z[0] - e[0], z[1] - e[1]) }; if (far(p.last()) < far(p[0])) p = p.reversed(); if (far(p[0]) > 15f) close() }
                // the first piece may lie the other way round
                if (cur.isEmpty() && i + 1 < ps.length()) { val n = ps.getJSONArray(i + 1); val ends = listOf(n.getJSONArray(0), n.getJSONArray(n.length() - 1)).map { floatArrayOf(((it.getDouble(0) - lon0) * kx).toFloat(), ((it.getDouble(1) - lat0) * KY).toFloat()) }
                    fun gap(z: FloatArray): Float { return ends.minOf { kotlin.math.hypot(z[0] - it[0], z[1] - it[1]) } }; if (gap(p[0]) < gap(p.last())) p = p.reversed() }
                cur.addAll(p) }
            close(); if (most < 500f || best.size < 2) continue; val h = StreetShapes.mix(q.getJSONObject("properties").optString("r").hashCode(), 3) and 0xFFFF
            out += Line(STrack(FloatArray(best.size * 2) { best[it / 2][it % 2] }, floatArrayOf(0f, most), listOf("", ""), FloatArray(0)), q.getJSONObject("properties").optString("c", "#1E88E5"), if (british()) 2 else intArrayOf(0, 1, 0, 2)[h % 4], h) }
        buses = out }
    private fun track(d: Tekulas.TDir): STrack = STrack(FloatArray(d.path.size * 2) { i -> val p = d.path[i / 2]; if (i % 2 == 0) ((p[0] - lon0) * kx).toFloat() else ((p[1] - lat0) * KY).toFloat() }, FloatArray(d.stops.size) { d.cum[d.at[it]].toFloat() }, d.stops.map { it.name }, FloatArray(0))
    /** The metrobüs from end to end on its own road, each way; null away from İstanbul. */
    private var fast: List<STrack>? = null
    /** Where a metrobüs is [t] seconds after it left the first stop: it stands a while at each. */
    private fun along(q: STrack, t: Double): Float { var u = t; for (i in 1 until q.stops.size) { val l = q.stops[i] - q.stops[i - 1]; if (u < 18) return q.stops[i - 1]; u -= 18; val run = l / 13.0; if (u < run) { val x = u / run; return (q.stops[i - 1] + l * (x * .7 + x * x * (3 - 2 * x) * .3)).toFloat() }; u -= run }; return q.len }

    /** The bigger streets round a place, for the buses where no lines are drawn: from the data the city itself was built of, so nothing is asked for. */
    private var road: List<Line> = emptyList()
    suspend fun streets(city: CityTiles.City, at: LatLng) { withContext(Dispatchers.Default) { synchronized(this@MiniTrains) { if (lines == null) return@withContext; val mx = (at.longitude - lon0) * kx; val my = (at.latitude - lat0) * KY; val out = ArrayList<Line>()
        for (f in city.layer("transportation")) { if (f.kind != 2 || f.text("class") !in setOf("primary", "secondary", "tertiary") || f.text("brunnel") == "tunnel") continue
            for (r in f.parts) { val l = r[0]; if (l.size < 4) continue; val p = FloatArray(l.size) { if (it % 2 == 0) ((l[it] - lon0) * kx).toFloat() else ((l[it] - lat0) * KY).toFloat() }; var n = 0f; for (i in 1 until p.size / 2) n += kotlin.math.hypot(p[i * 2] - p[i * 2 - 2], p[i * 2 + 1] - p[i * 2 - 1])
                val k = p.size / 4 * 2; if (n < 350f || kotlin.math.hypot(p[k] - mx, p[k + 1] - my) > 1300) continue; val h = StreetShapes.mix(p[0].toInt(), p[1].toInt()) and 0xFFFF
                out += Line(STrack(p, floatArrayOf(0f, n), listOf("", ""), FloatArray(0)), COLOURS[h % COLOURS.size], if (british()) 2 else intArrayOf(0, 1, 0, 2)[h / 7 % 4], h) } }
        road = out.sortedByDescending { it.track.len }.take(24) } } }
    private val COLOURS = arrayOf("#2E6FC7", "#C8342B", "#2E8B57", "#E0A21B", "#7A4BB0")

    private fun british() = lat0 in 49.8..61.0 && lon0 in -11.0..1.8
    /** Where traffic keeps to the left. */
    private fun left() = british() || lat0 in 30.0..46.0 && lon0 in 129.0..146.5 || lat0 < -9 && lon0 > 110 || lat0 in -35.0..-15.0 && lon0 in 11.0..41.0 || lat0 in 5.0..31.0 && lon0 in 68.0..89.0 || lat0 in -9.0..21.0 && lon0 in 97.0..119.0 && !(lat0 > 21 || lat0 in 8.0..21.0 && lon0 > 104.5)

    /** Marmaray by its timetable: the trains of the whole way and the ones between Ataköy and Pendik, see [MarmarayTimes.day]. [m]: minutes of the service day with their seconds. */
    private fun marmaray(m: Double, night: Boolean, out: MutableList<Run>) { val rows = MarmarayTimes.rows; val color = "#2B6CB0"
        for (east in 0..1) { val q = mar[east] ?: continue; val order = if (east == 1) rows.indices.toList() else rows.indices.reversed().toList()
            fun first(i: Int) = if (east == 1) rows[i].g0 else rows[i].h0
            fun last(i: Int) = if (east == 1) rows[i].g1 else rows[i].h1
            // the end of the line has no departures: it is reached some minutes after the station before it
            fun time(i: Int): Int { val l = last(i); return if (l >= 0) l else last(order[order.size - 2]).let { if (it < 0) -1 else it + 3 } }
            for (n in 0 until order.size - 1) { val i = order[n]; val j = order[n + 1]; val a = time(i); val b = time(j); if (a < 0 || b <= a) continue; val from = first(i) - 3
                fun run(lag: Int) { val t = m - (a + lag); val all = (b - a).toDouble(); if (t < 0 || t >= all) return; val rest = .4; val u = if (t < rest) 0.0 else ((t - rest) / (all - rest)).let { it * it * (3 - 2 * it) * .5 + it * .5 }
                    out += Run(q.track, (q.at[i] + (q.at[j] - q.at[i]) * u).toFloat(), SWay.TRAIN, color) }
                val k = Math.floorDiv((a + (b - a) - m).toInt(), 15)
                for (z in maxOf(0, k - 1)..k + 1) { if (z != 1 && a - 15 * z >= from) run(-15 * z) }
                if (minOf(i, j) >= 7 && maxOf(i, j) <= 31) for (z in maxOf(0, k - 4)..k + 1) if (a - 37 - 15 * z >= from && !(east == 0 && maxOf(i, j) <= 10 && rows[31].h1 - 37 - 15 * z > 20 * 60 + 50)) run(-37 - 15 * z)
                if (night) for (z in 1..4) run(30 * z) } } }

    private fun hex(c: Int) = String.format(Locale.US, "#%06X", c and 0xFFFFFF)
    private fun runs(minute: Double, night: Boolean, box: FloatArray, sec: Double): List<Run> { val l = lines ?: return emptyList(); val out = ArrayList<Run>(); val hour = if (home(lat0, lon0)) (minute / 60).toInt() % 24 else Math.floorMod((sec / 3600 + lon0 / 15).toInt(), 24); val asleep = hour in 1..5
        if (marWay != null) marmaray(minute, night, out)
        // TCDD's fast trains share Marmaray's track: one now and then, faster and past the small stations
        if (marWay != null && hour in 6..22) for (d in 0..1) mar[d]?.track?.let { q -> val round = 3000.0; val s = ((sec + d * 1400) % round) * 25.0; if (s < q.len) out += Run(q, s.toFloat(), FAST, "#1C9BB0") }
        if (!asleep) for (w in l.ways) if (w !== marWay && w.rail) { w.step(sec); val look = StreetShapes.mix((w.ref + w.name).hashCode(), 11) and 0xFF; for (r in w.runs2) out += Run(r.track, r.s, w.kind, hex(w.color), look % 3) }
        val o = FloatArray(3); fun seen(r: Run): Boolean { r.track.at(r.s, o); return o[0] in box[0]..box[2] && o[1] in box[1]..box[3] }
        val road = ArrayList<Run>(); if (hour !in 2..4) for (b in buses.ifEmpty { this.road }) { if (road.size >= BUSES) break; val q = Run(b.track, ((sec * 8 + b.seed * 37.0) % b.track.len).toFloat(), BUS, b.color, b.look); if (seen(q)) road += q }
        // the metrobüs, day and night, about every minute and a half (every six in the small hours)
        val gap = if (hour in 1..5) 360.0 else 100.0; val quick = ArrayList<Run>()
        fast?.forEachIndexed { d, q -> val all = q.stops.size * 18 + q.len / 13.0; var k = Math.ceil((sec - all) / gap).toLong(); while (k * gap <= sec && quick.size < MANY) { val h = StreetShapes.mix(k.toInt(), 17 + d); val r = Run(q, along(q, sec - k * gap), METROBUS, METRO[h % METRO.size], h / 5 % 2); if (seen(r)) quick += r; k++ } }
        return quick + out.filter { seen(it) } + road }
    private val METRO = arrayOf("#D9DEE2", "#F0C22E", "#B3261E")

    suspend fun tick(c: Context, s: Style, mid: LatLng, on: LatLngBounds, zoom: Double, night: Boolean, roads: String?) {
        val got = withContext(Dispatchers.Default) { runCatching { prepare(c, mid.latitude, mid.longitude, zoom); buses(if (zoom >= 13.5) roads else null); frame(mid, on, zoom, night) }.getOrNull() }
        if (got == null || got.length() == 0) clear(s) else { shown = true; (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", got).toString()) }
    }

    @Synchronized private fun frame(mid: LatLng, on: LatLngBounds, zoom: Double, dark: Boolean): JSONArray {
        val out = JSONArray(); if (lines == null) return out
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")); val now = MarmarayTimes.now(); val sec = System.currentTimeMillis() % 86_400_000L / 1000.0; val minute = now.minute + cal.get(Calendar.SECOND) / 60.0 + cal.get(Calendar.MILLISECOND) / 60_000.0
        // larger than life from afar
        val big = 2.0.pow(16.4 - zoom).coerceIn(1.0, 6.0); val near = big < 1.3; val rim = 130 * big
        val box = floatArrayOf(((on.longitudeWest - lon0) * kx - rim).toFloat(), ((on.latitudeSouth - lat0) * KY - rim).toFloat(), ((on.longitudeEast - lon0) * kx + rim).toFloat(), ((on.latitudeNorth - lat0) * KY + rim).toFloat())
        val mx = ((mid.longitude - lon0) * kx).toFloat(); val my = ((mid.latitude - lat0) * KY).toFloat(); val o = FloatArray(3)
        val all = runs(minute, now.night, box, sec).sortedBy { it.track.at(it.s, o); (o[0] - mx) * (o[0] - mx) + (o[1] - my) * (o[1] - my) }.let { l -> l.filter { it.kind < BUS } + l.filter { it.kind >= BUS } }.let { l ->
            // from afar no two stand on top of one another: the nearest to the middle of the picture is drawn, the rest wait until one comes closer
            val put = ArrayList<FloatArray>(); val apart = if (near) 0.0 else 55.0 * big; var rails = 0
            l.filter { r -> r.track.at(r.s, o); if (r.kind < BUS && rails >= (if (near) MAX else 9) || put.any { kotlin.math.hypot(it[0] - o[0], it[1] - o[1]) < apart }) false else { put += floatArrayOf(o[0], o[1]); if (r.kind < BUS) rails++; true } } }
        for (r in all) { val fast = r.kind == FAST; val long = r.kind == METROBUS; val bus = r.kind == BUS || long; val f = if (bus) doubleArrayOf(if (long) 8.8 else if (r.look == 1) 9.0 else 11.5, 2.5, if (long) 2.0 + r.look else if (r.look == 1) 2.0 else 1.0) else StreetHulls.form(if (fast) SWay.TRAIN else r.kind).let { doubleArrayOf(it.l.toDouble(), it.w.toDouble(), it.cars.toDouble()) }; val sunk = r.track.sunk(r.s)
            // a toy train has fewer and shorter cars, else it would fill a whole district
            val len = (if (near) f[0] else minOf(f[0], if (bus) 7.0 else 12.0)) * big; val n = if (near) (if (fast) 6 else f[2].toInt()) else minOf(f[2].toInt(), if (fast) 4 else 3).coerceAtLeast(if (fast) 4 else 1); val half = f[1] / 2 * big * (if (near) 1.0 else 1.25); val up = if (near) 1.0 else big * .9
            for (i in 0 until n) { val s = r.s + ((n - 1) / 2.0 - i) * (len + .7 * big); r.track.at(s.toFloat(), o)
                // each car keeps to the right-hand track, as the two ways may be one line on the map
                val a = Math.toRadians(o[2].toDouble()); val sx = sin(a); val cy = cos(a); val side = (if (near) 1.9 else half * 1.1) * (if (left()) -1 else 1); val x = o[0] + cy * side; val y = o[1] - sx * side
                fun put(p: List<Pair<Double, Double>>, b: Double, h: Double, col: String) { val ring = JSONArray(); for (q in p + p.first()) ring.put(JSONArray().put(lon0 + (x + sx * q.first + cy * q.second) / kx).put(lat0 + (y + cy * q.first - sx * q.second) / KY))
                    out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b * up).put("h", h * up).put("c", if (dark) dim(col) else col)).put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring)))) }
                val h = len / 2; val nose = if (i == 0) (if (fast) 4.2 else 1.3) * (if (near) 1.0 else big * .7) else 0.0; val tail = if (i == n - 1) (if (fast) 4.2 else 1.3) * (if (near) 1.0 else big * .7) else 0.0
                fun shell(w: Double, slant: Double) = listOf(h - nose * (1 + slant) to -w, h - nose * slant to -w * .5, h - nose * slant to w * .5, h - nose * (1 + slant) to w, -h + tail * (1 + slant) to w, -h + tail * slant to w * .5, -h + tail * slant to -w * .5, -h + tail * (1 + slant) to -w)
                if (bus) { bus(::put, r, near, h, half, i == 0, i == n - 1); continue }
                if (sunk) { put(shell(half * .6, 0.0), 0.0, .15, dim(r.color)); continue }
                // too small for windows and doors: a coloured body and its roof
                if (big > 2.4) { put(shell(half, 0.0), .4, 1.5, r.color); put(shell(half * .96, .2), 1.5, 2.6, "#16202A"); put(shell(half, .4), 2.6, 3.2, if (r.kind == SWay.OLD) "#B3261E" else "#F1F3F5"); continue }
                body(::put, r, fast, near, h, half, nose, tail, i == 0, i == n - 1, big) { w, k -> shell(w, k) } } }
        return out }

    /** One car: wheels, skirt, the line's colour, white sides, a band of glass, doors, roof; TCDD's fast train white with a turquoise and a red line and a long nose. */
    private fun body(put: (List<Pair<Double, Double>>, Double, Double, String) -> Unit, r: Run, fast: Boolean, near: Boolean, h: Double, w: Double, nose: Double, tail: Double, head: Boolean, rear: Boolean, big: Double, shell: (Double, Double) -> List<Pair<Double, Double>>) {
        fun rect(a: Double, b: Double, c: Double, d: Double) = listOf(a to c, b to c, b to d, a to d)
        val white = "#F1F3F5"; val glass = "#16202A"; val old = r.kind == SWay.OLD
        // three models: white with the line's colour below, all in the line's colour, bare steel with a coloured head
        val look = if (fast || old) 0 else r.look; val skin = if (old) "#B3261E" else if (look == 1) r.color else if (look == 2) "#BCC4CA" else white; val sash = if (look == 1) white else r.color
        if (near) for (q in listOf(h - 3.0, -h + 3.0)) if (h > 5) put(rect(q - 1.1, q + 1.1, -w + .2, w - .2), .05, .6, "#15181B")
        put(shell(w, 0.0), .4, 1.0, if (fast) "#5B6670" else "#3A3E44")
        put(shell(w, .06), 1.0, 1.35, sash); if (look == 2 && !fast) { if (head) put(rect(h - nose * 1.5 - .6 * big, h - nose * 1.2, -w * 1.01, w * 1.01), 1.35, 3.2, r.color); if (rear) put(rect(-h + tail * 1.2, -h + tail * 1.5 + .6 * big, -w * 1.01, w * 1.01), 1.35, 3.2, r.color) }
        if (fast) put(shell(w, .1), 1.35, 1.55, "#D7263D")
        put(shell(w, .16), if (fast) 1.55 else 1.35, 1.9, skin)
        put(shell(w * .97, .3), 1.9, 2.75, glass)
        // the posts between the windows and the doors, close by only
        if (near) { val a = -h + tail * 1.3 + .3; val b = h - nose * 1.3 - .3; val doors = if (fast) 2 else when (r.kind) { SWay.METRO -> 4; SWay.TRAIN, SWay.CABLE -> 3; else -> 2 }
            for (k in 0 until doors) { val y = if (fast) (if (k == 0) a + .8 else b - .8) else a + (b - a) * (k + .5) / doors; for (e in listOf(-1.0, 1.0)) { val q = if (e < 0) rect(y - .68, y + .68, -w - .04, -w + .08) else rect(y - .68, y + .68, w - .08, w + .04); put(q, 1.02, 2.95, if (fast) "#DDE3E7" else sash) } }
            for (k in 0..doors * 2) { val y = a + (b - a) * k / (doors * 2); put(rect(y - .16, y + .16, -w, -w + .1), 1.9, 2.75, skin); put(rect(y - .16, y + .16, w - .1, w), 1.9, 2.75, skin) } }
        else for (e in listOf(-.42, .42)) put(rect(h * e - .55 * big, h * e + .55 * big, -w * 1.02, w * 1.02), 1.3, 2.8, skin)
        put(shell(w, .42), 2.75, 3.25, skin); put(shell(w * .8, .6), 3.25, 3.5, if (old) "#F2E6CC" else "#C5CDD3")
        if (near && !old) { put(rect(-1.6, 1.6, -.6, .6), 3.5, 3.8, "#9AA4AB"); if (!head && !rear || r.kind == SWay.TRAM) { put(rect(-.08, .08, -.8, .8), 4.3, 4.4, "#3A3E44"); put(rect(-.06, .06, -.06, .06), 3.8, 4.3, "#3A3E44") } }
        if (near && head) for (e in listOf(-w * .45, w * .45 - .3)) put(rect(h - .1, h + .05, e, e + .3), 1.05, 1.3, "#FFF7DC")
        if (near && rear) for (e in listOf(-w * .45, w * .45 - .3)) put(rect(-h - .05, -h + .1, e, e + .3), 1.05, 1.3, "#E02B2B")
    }
    /** A bus: one body, two with a joint between them (look 1), or two decks (look 2); a metrobüs has one joint or two. */
    private fun bus(put: (List<Pair<Double, Double>>, Double, Double, String) -> Unit, r: Run, near: Boolean, h: Double, w: Double, head: Boolean, rear: Boolean) {
        fun rect(a: Double, b: Double, c: Double, d: Double) = listOf(a to c, b to c, b to d, a to d)
        val glass = "#16202A"; val pale = if (r.kind == METROBUS) "#B3261E" else "#F1F3F5"
        for (q in listOf(h * .6, -h * .55)) put(rect(q - h * .09, q + h * .09, -w * 1.02, w * 1.02), 0.0, .9, "#15181B")
        put(rect(-h, h, -w, w), .35, 1.15, r.color); put(rect(-h * .99, h * .99, -w * .97, w * .97), 1.15, 2.2, glass)
        if (near) for (k in 0..4) { val y = -h * .9 + h * 1.7 * k / 4; put(rect(y - .08, y + .08, -w, w), 1.15, 2.2, r.color) }
        if (r.kind == BUS && r.look == 2) { put(rect(-h, h, -w, w), 2.2, 2.7, r.color); put(rect(-h * .99, h * .99, -w * .97, w * .97), 2.7, 3.7, glass); put(rect(-h, h, -w, w), 3.7, 4.0, r.color); put(rect(-h * .95, h * .95, -w * .85, w * .85), 4.0, 4.15, pale) }
        else { put(rect(-h, h, -w, w), 2.2, 2.7, r.color); put(rect(-h * .95, h * .95, -w * .85, w * .85), 2.7, 2.9, pale) }
        if (!rear) put(rect(-h - h * .2, -h, -w * .85, w * .85), .5, 2.6, "#3A4046")
        if (near && head) for (e in listOf(-w + .15, w - .45)) put(rect(h - .02, h + .05, e, e + .3), .6, .85, "#FFF7DC")
        if (near && rear) for (e in listOf(-w + .1, w - .35)) put(rect(-h - .05, -h + .02, e, e + .25), .7, 1.0, "#E02B2B")
    }
    /** At night the body is dim and the windows are lit. */
    private fun dim(c: String): String { if (c == "#16202A") return "#FFDF9A"; val v = c.drop(1).toInt(16); return String.format(Locale.US, "#%02X%02X%02X", (v shr 16 and 255) * 52 / 100, (v shr 8 and 255) * 52 / 100, (v and 255) * 58 / 100) }
}

/** The trains of the part of the map in view, while [on]; they stand still as long as the map is being moved. */
@Composable
internal fun TrainsOnMap(map: MapLibreMap?, style: Style?, idle: Any, on: Boolean, dark: Boolean, buses: Boolean, moving: () -> Boolean) { val c = LocalContext.current; val owner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) { MarmarayTimes.refresh(c) }
    LaunchedEffect(style, idle, on, dark, buses) { val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
        if (!on) { runCatching { MiniTrains.clear(s) }; return@LaunchedEffect }
        // the size goes by how near the map is now, not when this began: zoomed in on, a train kept the size it had from afar and lay over whole blocks
        while (true) { MapSeen.wait(); val z = m.cameraPosition.zoom; val t = m.cameraPosition.target
            if (z < MiniTrains.FROM || t == null) { runCatching { MiniTrains.clear(s) }; delay(700); continue }
            val area = runCatching { m.projection.visibleRegion.latLngBounds }.getOrNull(); if (area == null) { delay(700); continue }
            if (!moving() && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) runCatching { MiniTrains.tick(c, s, t, area, z, dark, if (buses) MapBusLines.near(t.latitude, t.longitude) else null) }; delay(if (z >= 17.3) 600 else if (z > 15.3) 300 else 800) } } }
