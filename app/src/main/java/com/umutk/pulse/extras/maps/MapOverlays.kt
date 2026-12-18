package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Color
import com.umutk.pulse.tr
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
 * Small OpenStreetMap layers for the part of the map in view, each switched on in the layers panel:
 *  - bike: cycleways and painted bike lanes
 *  - access: lifts and step-free (wheelchair) station entrances and stations
 *  - assembly: the earthquake assembly areas (AFAD's toplanma alanları, mapped in OSM as emergency=assembly_point)
 *  - works: roads under construction, plus what the person marked themselves (an accident, works, a closed road) for six hours
 * Every point carries its name ("n") and index ("i") so a tap opens it as a place.
 */
object MapOverlays {
    class Pt(val name: String, val lat: Double, val lon: Double)
    class Data(val lines: String, val points: String, val pts: List<Pt>)

    val KINDS = listOf("bike", "access", "assembly", "works")
    private val cache = HashMap<String, Data>()
    val last = HashMap<String, List<Pt>>()

    private fun colour(k: String) = when (k) { "bike" -> "#2E9D4A"; "access" -> "#1E6FD9"; "assembly" -> "#12A150"; else -> "#F08C00" }
    fun layer(k: String) = "pulse-ov-$k-dot"

    private fun query(k: String, box: String) = "[out:json][timeout:50];" + when (k) {
        "bike" -> "(way[\"highway\"=\"cycleway\"]($box);way[\"cycleway\"~\"^(lane|track|shared_lane)$\"]($box);way[\"cycleway:left\"~\"^(lane|track)$\"]($box);" +
            "way[\"cycleway:right\"~\"^(lane|track)$\"]($box);way[\"cycleway:both\"~\"^(lane|track)$\"]($box);way[\"highway\"=\"path\"][\"bicycle\"=\"designated\"]($box););out geom qt;"
        "access" -> "(node[\"highway\"=\"elevator\"]($box);node[\"railway\"=\"subway_entrance\"][\"wheelchair\"=\"yes\"]($box);" +
            "node[\"public_transport\"=\"station\"][\"wheelchair\"=\"yes\"]($box);node[\"railway\"=\"station\"][\"wheelchair\"=\"yes\"]($box););out body qt;"
        "assembly" -> "(node[\"emergency\"=\"assembly_point\"]($box);way[\"emergency\"=\"assembly_point\"]($box););out center body qt;"
        else -> "(way[\"highway\"=\"construction\"]($box);node[\"highway\"=\"construction\"]($box);way[\"construction\"][\"highway\"]($box););out geom qt;"
    }

    private fun nameOf(k: String, tags: JSONObject) = tags.optString("name").ifBlank {
        when (k) {
            "access" -> if (tags.optString("highway") == "elevator") tr("Lift", "Asansör") else tr("Step-free entrance", "Engelsiz giriş")
            "assembly" -> tr("Assembly area", "Toplanma alanı")
            "works" -> tr("Road works", "Yol çalışması")
            else -> ""
        }
    }

    /** the area around (lat, lon), about 4 km across, read once */
    suspend fun load(k: String, lat: Double, lon: Double): Data? = withContext(Dispatchers.IO) {
        val ck = k + "%.2f,%.2f".format(Locale.US, Math.floor(lat * 40) / 40, Math.floor(lon * 40) / 40)
        cache[ck]?.let { return@withContext it }
        val s = Math.floor(lat * 40) / 40 - .0125; val w = Math.floor(lon * 40) / 40 - .016
        val box = "%.4f,%.4f,%.4f,%.4f".format(Locale.US, s, w, s + .05, w + .057)
        val o = runCatching { JSONObject(Overpass.query(query(k, box), 60_000)) }.getOrNull() ?: return@withContext null
        val els = o.optJSONArray("elements") ?: return@withContext null
        val lines = JSONArray(); val pts = ArrayList<Pt>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i); val tags = e.optJSONObject("tags") ?: JSONObject()
            val g = e.optJSONArray("geometry")
            if (k in setOf("bike", "works") && g != null && g.length() > 1) {
                val c = JSONArray(); for (p in 0 until g.length()) g.optJSONObject(p)?.let { c.put(JSONArray().put(it.getDouble("lon")).put(it.getDouble("lat"))) }
                lines.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("n", tags.optString("name")))
                    .put("geometry", JSONObject().put("type", "LineString").put("coordinates", c)))
                continue
            }
            val la = e.optJSONObject("center")?.optDouble("lat") ?: e.optDouble("lat", Double.NaN)
            val lo = e.optJSONObject("center")?.optDouble("lon") ?: e.optDouble("lon", Double.NaN)
            if (la.isNaN() || lo.isNaN()) continue
            pts += Pt(nameOf(k, tags), la, lo)
        }
        val d = Data(fc(lines), "", pts)
        if (cache.size > 40) cache.clear()
        cache[ck] = d; d
    }

    private fun fc(a: JSONArray) = JSONObject().put("type", "FeatureCollection").put("features", a).toString()
    private fun pointsJson(pts: List<Pt>) = fc(JSONArray().also { a -> pts.forEachIndexed { i, p -> a.put(MapNav.pointJson(p.lat, p.lon, JSONObject().put("n", p.name).put("i", i))) } })

    fun show(s: Style, k: String, on: Boolean, d: Data?, extra: List<Pt> = emptyList(), dark: Boolean) = runCatching {
        val src = "pulse-ov-$k"; val psrc = "pulse-ov-$k-p"
        val ids = listOf("$src-line", layer(k), "$src-name")
        if (!on) { ids.forEach { id -> s.getLayer(id)?.let { s.removeLayer(it) } }; listOf(src, psrc).forEach { id -> s.getSource(id)?.let { s.removeSource(it) } }; last.remove(k); return@runCatching }
        val all = (d?.pts ?: emptyList()) + extra
        last[k] = all
        val l = d?.lines ?: fc(JSONArray()); val p = pointsJson(all)
        (s.getSource(src) as? GeoJsonSource)?.setGeoJson(l) ?: s.addSource(GeoJsonSource(src, l))
        (s.getSource(psrc) as? GeoJsonSource)?.setGeoJson(p) ?: s.addSource(GeoJsonSource(psrc, p))
        if (s.getLayer(layer(k)) != null) return@runCatching
        val col = colour(k)
        val below = listOf("pulse-route-casing", "pulse-route", "pulse-pin").firstOrNull { s.getLayer(it) != null }
        fun add(layer: org.maplibre.android.style.layers.Layer) { if (below != null) s.addLayerBelow(layer, below) else s.addLayer(layer) }
        add(LineLayer("$src-line", src).withProperties(PropertyFactory.lineColor(col), PropertyFactory.lineOpacity(.9f),
            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 1.5f), Expression.stop(17, 5f))),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND), PropertyFactory.lineCap(Property.LINE_CAP_ROUND)).apply {
                if (k == "works") setProperties(PropertyFactory.lineDasharray(arrayOf(1.5f, 1.2f)))
            })
        add(CircleLayer(layer(k), psrc).withProperties(PropertyFactory.circleColor(col),
            PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 4f), Expression.stop(17, 9f))),
            PropertyFactory.circleStrokeColor(Color.WHITE), PropertyFactory.circleStrokeWidth(2f)))
        add(SymbolLayer("$src-name", psrc).withProperties(PropertyFactory.textField(Expression.get("n")), PropertyFactory.textSize(11f),
            PropertyFactory.textOffset(arrayOf(0f, 1.2f)), PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP), PropertyFactory.textOptional(true),
            PropertyFactory.textColor(if (dark) Color.parseColor("#E8F0FF") else Color.parseColor(col)),
            PropertyFactory.textHaloColor(if (dark) Color.BLACK else Color.WHITE), PropertyFactory.textHaloWidth(1.4f)).apply { minZoom = 14.5f })
    }

    /** the nearest assembly area to (lat, lon) among those read, with its distance in metres */
    fun nearest(k: String, lat: Double, lon: Double): Pair<Pt, Double>? =
        last[k]?.map { it to MapNav.meters(lat, lon, it.lat, it.lon) }?.minByOrNull { it.second }
}

/** What the person marked on the map themselves (an accident, works, a closed road); kept on this phone for six hours. */
object MyReports {
    class R(val kind: String, val lat: Double, val lon: Double, val at: Long)
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun kinds() = listOf("crash" to tr("Accident", "Kaza"), "works" to tr("Road works", "Yol çalışması"), "closed" to tr("Road closed", "Yol kapalı"), "jam" to tr("Jam", "Sıkışıklık"))
    fun all(c: Context): List<R> = runCatching {
        val a = JSONArray(sp(c).getString("reports", "[]")); val now = System.currentTimeMillis()
        (0 until a.length()).map { a.getJSONObject(it) }.map { R(it.getString("k"), it.getDouble("lat"), it.getDouble("lon"), it.getLong("t")) }.filter { now - it.at < 6 * 3600_000L }
    }.getOrDefault(emptyList())
    fun add(c: Context, kind: String, lat: Double, lon: Double) {
        val a = JSONArray(); (all(c) + R(kind, lat, lon, System.currentTimeMillis())).takeLast(50)
            .forEach { a.put(JSONObject().put("k", it.kind).put("lat", it.lat).put("lon", it.lon).put("t", it.at)) }
        sp(c).edit().putString("reports", a.toString()).apply()
    }
    fun clear(c: Context) = sp(c).edit().remove("reports").apply()
    fun asPoints(c: Context) = all(c).map { r -> MapOverlays.Pt((kinds().firstOrNull { it.first == r.kind }?.second ?: r.kind) + " · " + MapQuake.ago(r.at), r.lat, r.lon) }
}
