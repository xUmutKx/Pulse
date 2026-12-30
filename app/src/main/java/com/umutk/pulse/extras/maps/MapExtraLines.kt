package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Favourite lines held down under the search box: each is drawn beside the line that is open, in a colour of its own, with its
 * stops and its live buses in that colour. Held again, it goes.
 */
object ExtraLines {
    private val COLOURS = listOf("#FF7A00", "#E91E90", "#7CDB2F", "#B45CFF", "#FFD21E")
    /** The lines held open: fav key to its colour. */
    val on = mutableStateMapOf<String, Pair<TransitFavs.Fav, String>>()
    fun id(f: TransitFavs.Fav) = f.src + "|" + f.key
    fun colour(f: TransitFavs.Fav): String? = on[id(f)]?.second
    fun toggle(f: TransitFavs.Fav) {
        if (on.remove(id(f)) != null) return
        val used = on.values.map { it.second }.toSet()
        on[id(f)] = f to (COLOURS.firstOrNull { it !in used } ?: COLOURS[on.size % COLOURS.size])
    }

    private class Shown(val line: JSONObject?, val stops: List<JSONObject>, val marks: List<JSONObject>, val boxes: List<JSONObject>)
    private val shown = LinkedHashMap<String, Shown>()
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    private val SOURCES = listOf("pulse-xline", "pulse-xstops", "pulse-xveh", "pulse-xbus")

    fun install(s: Style) {
        if (s.getSource("pulse-xline") != null) return
        SOURCES.forEach { s.addSource(GeoJsonSource(it, EMPTY)) }
        val col = Expression.toColor(Expression.get("c"))
        s.addLayer(LineLayer("pulse-xline-casing", "pulse-xline").withProperties(PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(8f), PropertyFactory.lineOpacity(0.8f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        s.addLayer(LineLayer("pulse-xline-line", "pulse-xline").withProperties(PropertyFactory.lineColor(col), PropertyFactory.lineWidth(4.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND), PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)))
        s.addLayer(CircleLayer("pulse-xstops-dot", "pulse-xstops").withProperties(PropertyFactory.circleColor("#FFFFFF"), PropertyFactory.circleRadius(4f),
            PropertyFactory.circleStrokeColor(col), PropertyFactory.circleStrokeWidth(2.5f)))
        s.addLayer(FillExtrusionLayer("pulse-xbus-body", "pulse-xbus").withProperties(
            PropertyFactory.fillExtrusionColor(col), PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))), PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = 16.6f })
        s.addLayer(CircleLayer("pulse-xveh-dot", "pulse-xveh").withProperties(PropertyFactory.circleColor(col), PropertyFactory.circleRadius(12f),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(3f)).apply { maxZoom = 16.6f })
        s.addLayer(SymbolLayer("pulse-xveh-t", "pulse-xveh").withProperties(PropertyFactory.textField(Expression.get("t")),
            PropertyFactory.textFont(arrayOf("Noto Sans Bold")), PropertyFactory.textSize(11f), PropertyFactory.textColor("#FFFFFF"),
            PropertyFactory.textHaloColor(col), PropertyFactory.textHaloWidth(2f), PropertyFactory.textAllowOverlap(true), PropertyFactory.textIgnorePlacement(true)))
    }

    private fun fc(l: List<JSONObject>) = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply { l.forEach { put(it) } }).toString()

    private fun draw(s: Style?) {
        val all = shown.values
        fun set(id: String, l: List<JSONObject>) = runCatching { (s?.getSource(id) as? GeoJsonSource)?.setGeoJson(fc(l)) }
        set("pulse-xline", all.mapNotNull { it.line }); set("pulse-xstops", all.flatMap { it.stops })
        set("pulse-xveh", all.flatMap { it.marks }); set("pulse-xbus", all.flatMap { it.boxes })
    }

    private fun shape(colour: String, path: List<DoubleArray>, stops: List<Triple<String, Double, Double>>): Pair<JSONObject?, List<JSONObject>> {
        val line = if (path.size < 2) null else JSONObject().put("type", "Feature").put("properties", JSONObject().put("c", colour))
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", JSONArray().apply { path.forEach { put(JSONArray().put(it[0]).put(it[1])) } }))
        return line to stops.map { MapNav.pointJson(it.second, it.third, JSONObject().put("c", colour)) }
    }

    /** Draws every held line and keeps its buses moving; [at] is where the map looks (a line from OpenStreetMap is looked up round it). */
    @Composable
    fun Effects(style: Style?, at: () -> Pair<Double, Double>?) {
        val ctx = LocalContext.current
        val keys = on.keys.toList()
        LaunchedEffect(style) { runCatching { style?.let { install(it); draw(it) } } }
        LaunchedEffect(style, keys) { if (shown.keys.retainAll(keys.toSet())) draw(style) }
        for (k in keys) androidx.compose.runtime.key(k) {
            LaunchedEffect(style, k) {
                val (f, colour) = on[k] ?: return@LaunchedEffect
                val s = style ?: return@LaunchedEffect
                runCatching { install(s) }
                follow(ctx, s, k, f, colour, at())
            }
        }
    }

    private suspend fun follow(ctx: Context, s: Style, k: String, f: TransitFavs.Fav, colour: String, here: Pair<Double, Double>?) {
        fun show(line: Pair<JSONObject?, List<JSONObject>>, buses: List<Tekulas.Vehicle>, paths: List<List<DoubleArray>>) {
            val marks = ArrayList<JSONObject>(); val boxes = ArrayList<JSONObject>(); val now = System.currentTimeMillis()
            for (v in buses) {
                val p = OnLine.place(v, paths)
                marks += MapNav.pointJson(p.lat, p.lon, JSONObject().put("c", TransitMap.shade(v, colour, now)).put("t", TransitMap.tag(v, f.short, now)))
                boxes += VehicleShapes.features(f.kind, p, TransitMap.shade(v, colour, now))
            }
            shown[k] = Shown(line.first, line.second, marks, boxes); draw(s)
        }
        fun stopsOf(d: Tekulas.TDir) = d.stops.map { Triple(it.name, it.lat, it.lon) }
        Tekulas.init(ctx); Iett.init(ctx)
        when (f.src) {
            "t" -> {
                val l = Tekulas.TLine(f.key.toIntOrNull() ?: return, f.name)
                val r = Tekulas.route(l) ?: return
                val line = shape(colour, r.go.path, stopsOf(r.go)); show(line, emptyList(), emptyList())
                val code = Tekulas.detail(l)?.code.orEmpty()
                while (true) { MapSeen.wait(); show(line, Tekulas.live(code), listOf(r.go.path, r.back.path)); delay(10_000) }
            }
            "i" -> {
                val l = Iett.ILine(f.key, f.name)
                var r = Iett.route(l) ?: return
                show(shape(colour, r.go.path, stopsOf(r.go)), emptyList(), emptyList())
                Iett.roads(l)?.let { r = it }
                val line = shape(colour, r.go.path, stopsOf(r.go))
                while (true) { MapSeen.wait(); show(line, Iett.live(l), listOf(r.go.path, r.back.path)); delay(20_000) }
            }
            else -> {
                val c = TransitCities.all.firstOrNull { it.id == f.city }
                val lines = when {
                    c != null -> MapNav.linesIn(c.id, c.s, c.w, c.n, c.e)
                    f.city == "ist" -> Ferries.forSheet() + MapNav.linesIn("ist_rail2", 40.78, 27.95, 41.62, 29.95, "subway|light_rail|tram|train|monorail|funicular|ferry")
                    else -> here?.let { MapNav.linesNear(it.first, it.second, 3000) }.orEmpty()
                }
                val o = lines.firstOrNull { it.ref + "|" + it.name == f.key } ?: return
                show(shape(colour, Ferries.track(o) ?: o.stops.map { doubleArrayOf(it.lon, it.lat) }, o.stops.map { Triple(it.name, it.lat, it.lon) }), emptyList(), emptyList())
            }
        }
    }
}
