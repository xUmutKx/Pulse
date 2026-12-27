package com.umutk.pulse.extras.maps

import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.util.Locale

/**
 * Bus, minibus, dolmuş, trolleybus and tram lines over the map, as Google Maps' transit layer draws them: each line in its own colour
 * with its number along it, and its stops as dots (their names close up). From OpenStreetMap, for the part of the map in view.
 */
object MapBusLines {
    private const val SRC = "pulse-blines"; private const val STOPS = "pulse-bstops"
    private val cache = HashMap<String, Pair<String, String>>()   // area key -> lines, stops

    private val PALETTE = listOf("#1E88E5", "#E53935", "#43A047", "#8E24AA", "#FB8C00", "#00897B", "#D81B60", "#3949AB", "#6D4C41", "#C0CA33")
    private fun colourOf(tags: JSONObject, ref: String): String {
        val c = tags.optString("colour")
        if (c.matches(Regex("#[0-9A-Fa-f]{6}"))) return c
        return PALETTE[Math.floorMod(ref.hashCode(), PALETTE.size)]
    }

    /** the lines and stops of the area around (lat, lon), about 3 km across; the same area is read once */
    suspend fun load(lat: Double, lon: Double): Pair<String, String>? = withContext(Dispatchers.IO) {
        val k = "%.2f,%.2f".format(Locale.US, Math.floor(lat * 50) / 50, Math.floor(lon * 50) / 50)
        cache[k]?.let { return@withContext it }
        val s = Math.floor(lat * 50) / 50 - .01; val w = Math.floor(lon * 50) / 50 - .013
        val box = "%.4f,%.4f,%.4f,%.4f".format(Locale.US, s, w, s + .04, w + .046)
        val q = "[out:json][timeout:60];(relation[\"type\"=\"route\"][\"route\"~\"^(bus|trolleybus|minibus|share_taxi|tram)$\"]($box););out body geom($box) qt;" +
            "(node[\"highway\"=\"bus_stop\"]($box);node[\"public_transport\"=\"platform\"]($box););out body qt;"
        val o = runCatching { JSONObject(Overpass.query(q, 70_000)) }.getOrNull() ?: return@withContext null
        val els = o.optJSONArray("elements") ?: return@withContext null
        val lines = JSONArray(); val stops = JSONArray(); val seen = HashSet<String>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i); val tags = e.optJSONObject("tags") ?: JSONObject()
            if (e.optString("type") == "relation") {
                val ref = tags.optString("ref").ifBlank { tags.optString("name").take(12) }
                val col = colourOf(tags, ref); val kind = tags.optString("route")
                val mem = e.optJSONArray("members") ?: continue
                val parts = JSONArray()
                for (m in 0 until mem.length()) {
                    val mm = mem.getJSONObject(m); if (mm.optString("type") != "way") continue
                    val g = mm.optJSONArray("geometry") ?: continue
                    val c = JSONArray(); for (p in 0 until g.length()) g.optJSONObject(p)?.let { c.put(JSONArray().put(it.getDouble("lon")).put(it.getDouble("lat"))) }
                    if (c.length() > 1) parts.put(c)
                }
                if (parts.length() == 0) continue
                lines.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("r", ref).put("c", col).put("k", kind))
                    .put("geometry", JSONObject().put("type", "MultiLineString").put("coordinates", parts)))
            } else if (e.optString("type") == "node") {
                val id = e.optString("id"); if (!seen.add(id)) continue
                stops.put(MapNav.pointJson(e.getDouble("lat"), e.getDouble("lon"), JSONObject().put("n", tags.optString("name"))))
            }
        }
        val fc = { a: JSONArray -> JSONObject().put("type", "FeatureCollection").put("features", a).toString() }
        val r = fc(lines) to fc(stops)
        if (cache.size > 40) cache.clear()
        cache[k] = r; r
    }

    /** The lines of a place's area when they have been read already, else null. */
    internal fun near(lat: Double, lon: Double): String? = cache["%.2f,%.2f".format(Locale.US, Math.floor(lat * 50) / 50, Math.floor(lon * 50) / 50)]?.first

    /** puts the layers on (under the route and the pins) or takes them off */
    fun show(s: Style, on: Boolean, data: Pair<String, String>?, dark: Boolean) = runCatching {
        val ids = listOf("$SRC-case", "$SRC-line", "$SRC-ref", "$STOPS-dot", "$STOPS-name")
        if (!on) { ids.forEach { id -> s.getLayer(id)?.let { s.removeLayer(it) } }; listOf(SRC, STOPS).forEach { id -> s.getSource(id)?.let { s.removeSource(it) } }; return@runCatching }
        val (l, st) = data ?: return@runCatching
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(l) ?: s.addSource(GeoJsonSource(SRC, l))
        (s.getSource(STOPS) as? GeoJsonSource)?.setGeoJson(st) ?: s.addSource(GeoJsonSource(STOPS, st))
        if (s.getLayer("$SRC-line") != null) return@runCatching
        val below = listOf("pulse-route-casing", "pulse-route", "pulse-pin").firstOrNull { s.getLayer(it) != null }
        fun add(layer: org.maplibre.android.style.layers.Layer) { if (below != null) s.addLayerBelow(layer, below) else s.addLayer(layer) }
        add(LineLayer("$SRC-case", SRC).withProperties(PropertyFactory.lineColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.lineOpacity(.7f),
            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 2.5f), Expression.stop(17, 7f))),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineCap(Property.LINE_CAP_ROUND)))
        add(LineLayer("$SRC-line", SRC).withProperties(PropertyFactory.lineColor(Expression.toColor(Expression.get("c"))), PropertyFactory.lineOpacity(.85f),
            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 1.2f), Expression.stop(17, 4f))),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineCap(Property.LINE_CAP_ROUND)))
        add(SymbolLayer("$SRC-ref", SRC).withProperties(PropertyFactory.textField(Expression.get("r")), PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE),
            PropertyFactory.symbolSpacing(260f), PropertyFactory.textSize(10.5f), PropertyFactory.textColor(Color.WHITE),
            PropertyFactory.textHaloColor(Expression.toColor(Expression.get("c"))), PropertyFactory.textHaloWidth(2.2f)).apply { minZoom = 14f })
        add(CircleLayer("$STOPS-dot", STOPS).withProperties(PropertyFactory.circleColor(Color.WHITE),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(13, 2f), Expression.stop(17, 5.5f))),
            PropertyFactory.circleStrokeColor(Color.parseColor("#1565C0")), PropertyFactory.circleStrokeWidth(1.6f)).apply { minZoom = 13f })
        add(SymbolLayer("$STOPS-name", STOPS).withProperties(PropertyFactory.textField(Expression.get("n")), PropertyFactory.textSize(10f),
            PropertyFactory.textOffset(arrayOf(0f, 1.1f)), PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textColor(if (dark) Color.parseColor("#DDE6F5") else Color.parseColor("#1A237E")),
            PropertyFactory.textHaloColor(if (dark) Color.BLACK else Color.WHITE), PropertyFactory.textHaloWidth(1.2f)).apply { minZoom = 16f })
    }
}
