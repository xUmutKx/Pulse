package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.File
import java.util.Locale
import kotlin.math.floor

/**
 * The lanes of the bigger roads close up: a road of two, three or five lanes is as wide as its lanes and shows the lines between them, with a full line between the two ways of traffic.
 * How many there are is OpenStreetMap's word; a road nobody has counted keeps the map's own plain look. Each square is asked for once and kept for a month.
 */
internal object RoadLanes {
    private const val SRC = "pulse-lanes"; private const val CELL = .02; private const val FROM = 15f
    private val IDS = listOf("$SRC-edge", "$SRC-road", "$SRC-line", "$SRC-mid")
    var on by mutableStateOf(true); private set
    private var read = false
    fun init(c: Context) { if (!read) { read = true; on = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getBoolean("road_lanes", true) } }
    fun set(c: Context, v: Boolean) { read = true; on = v; c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putBoolean("road_lanes", v).apply() }

    private val cache = LinkedHashMap<String, String>()
    private fun key(lat: Double, lon: Double) = "%d_%d".format(Locale.US, floor(lat / CELL).toInt(), floor(lon / CELL).toInt())
    private suspend fun load(c: Context, lat: Double, lon: Double): String? = withContext(Dispatchers.IO) { val k = key(lat, lon); synchronized(cache) { cache[k] }?.let { return@withContext it }
        val dir = File(c.cacheDir, "lanes"); val f = File(dir, "$k.json"); val old = f.exists()
        val s = if (old && System.currentTimeMillis() - f.lastModified() < 30L * 86_400_000L) runCatching { f.readText() }.getOrNull() else {
            val a = floor(lat / CELL) * CELL; val o = floor(lon / CELL) * CELL; val box = "%.4f,%.4f,%.4f,%.4f".format(Locale.US, a - .006, o - .008, a + CELL + .006, o + CELL + .008)
            runCatching { shapes(JSONObject(Overpass.query("[out:json][timeout:40];way[highway~\"^(motorway|trunk|primary|secondary|tertiary|busway)(_link)?$\"][lanes]($box);out tags geom qt;", 45_000)).getJSONArray("elements")) }.getOrNull()?.also { t -> runCatching { dir.mkdirs(); f.writeText(t) } }
                ?: if (old) runCatching { f.readText() }.getOrNull() else null }
        if (s != null) synchronized(cache) { cache[k] = s; if (cache.size > 12) cache.remove(cache.keys.first()) }; s }

    /** Each road once with its lanes ("n"), and once more for every line between two of them: "o" is how many lanes right of the middle it runs, "k" 1 where the two ways of traffic meet. */
    internal fun shapes(all: JSONArray): String { val out = JSONArray()
        for (i in 0 until all.length()) { val e = all.getJSONObject(i); val t = e.optJSONObject("tags") ?: continue; val g = e.optJSONArray("geometry") ?: continue; if (t.optString("tunnel", "no") != "no") continue
            val n = t.optString("lanes").substringBefore(';').trim().toIntOrNull() ?: continue; if (n !in 2..10) continue
            val line = JSONArray(); for (j in 0 until g.length()) g.optJSONObject(j)?.let { p -> line.put(JSONArray().put(p.getDouble("lon")).put(p.getDouble("lat"))) }; if (line.length() < 2) continue
            fun put(o: JSONObject) { out.put(JSONObject().put("type", "Feature").put("properties", o).put("geometry", JSONObject().put("type", "LineString").put("coordinates", line))) }
            val way = t.optString("oneway"); val one = way == "yes" || way == "-1" || way == "1" || t.optString("junction") == "roundabout" || t.optString("highway").startsWith("motorway") && way != "no"
            // the lanes of the other way lie on the left of the line
            val back = if (one) 0 else (t.optString("lanes:backward").toIntOrNull() ?: t.optString("lanes:forward").toIntOrNull()?.let { n - it } ?: (n / 2)).coerceIn(0, n)
            put(JSONObject().put("n", n).put("k", -1)); for (l in 1 until n) put(JSONObject().put("n", n).put("o", l - n / 2.0).put("k", if (!one && l == back) 1 else 0)) }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString() }

    fun clear(s: Style) { runCatching { IDS.forEach { id -> s.getLayer(id)?.let { s.removeLayer(it) } }; s.getSource(SRC)?.let { s.removeSource(it) } } }
    private fun show(s: Style, data: String, dark: Boolean) { (s.getSource(SRC) as? GeoJsonSource)?.let { it.setGeoJson(data); return }
        // over the map's own roads, under everything else; a map without roads of its own (a picture) has no lanes either
        val road = s.layers.lastOrNull { it is LineLayer && it.sourceLayer == "transportation" && !it.id.startsWith("pulse") && !it.id.startsWith("hy-") }?.id ?: return
        s.addSource(GeoJsonSource(SRC, data)); var under = road
        fun lanes(of: Expression, more: Float = 0f): Expression { fun at(z: Float, px: Float) = Expression.stop(z, Expression.sum(Expression.product(of, Expression.literal(px)), Expression.literal(more)))
            return Expression.interpolate(Expression.exponential(1.8f), Expression.zoom(), at(15f, 2.6f), at(16f, 4.2f), at(17f, 7.2f), at(18f, 13f), at(20f, 50f)) }
        fun add(id: String, kind: Int, f: LineLayer.() -> Unit) { val l = LineLayer(id, SRC).apply { setFilter(Expression.eq(Expression.toNumber(Expression.get("k")), Expression.literal(kind))); minZoom = FROM; f() }; s.addLayerAbove(l, under); under = id }
        val n = Expression.toNumber(Expression.get("n")); val o = Expression.toNumber(Expression.get("o")); val thin = Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15, .6f), Expression.stop(18, 1.6f), Expression.stop(20, 4f))
        add(IDS[0], -1) { setProperties(PropertyFactory.lineColor(if (dark) "#0B0C0E" else "#B9BFC8"), PropertyFactory.lineWidth(lanes(n, 2f)), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineCap(Property.LINE_CAP_ROUND)) }
        add(IDS[1], -1) { setProperties(PropertyFactory.lineColor(if (dark) "#2C3037" else "#FFFFFF"), PropertyFactory.lineWidth(lanes(n)), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineCap(Property.LINE_CAP_ROUND)) }
        add(IDS[2], 0) { setProperties(PropertyFactory.lineColor(if (dark) "#AEB5BF" else "#8A93A0"), PropertyFactory.lineWidth(thin), PropertyFactory.lineOffset(lanes(o)), PropertyFactory.lineDasharray(arrayOf(6f, 6f))) }
        add(IDS[3], 1) { setProperties(PropertyFactory.lineColor(if (dark) "#E0B040" else "#D79A00"), PropertyFactory.lineWidth(thin), PropertyFactory.lineOffset(lanes(o))) } }

    @Composable
    fun Effects(map: MapLibreMap?, style: Style?, idle: Any, fits: Boolean, dark: Boolean) { val c = LocalContext.current; init(c)
        LaunchedEffect(style, idle, on, fits, dark) { val s = style ?: return@LaunchedEffect; val m = map ?: return@LaunchedEffect
            if (!on || !fits) { clear(s); return@LaunchedEffect }
            delay(500); val z = m.cameraPosition.zoom; val t = m.cameraPosition.target ?: return@LaunchedEffect; if (z < FROM - .3) return@LaunchedEffect
            val d = load(c, t.latitude, t.longitude) ?: return@LaunchedEffect; if (shown !== d || s.getSource(SRC) == null) runCatching { if (s.isFullyLoaded || s.getSource("pulse-pin") != null) { show(s, d, dark); shown = d } } } }
    private var shown: String? = null
}
