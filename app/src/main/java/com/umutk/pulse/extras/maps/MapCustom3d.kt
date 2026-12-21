package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** The person's own 3D models (see [Map3d]) laid over the real buildings in view, close up; rebuilt when the camera stops. */
object MapCustom3d {
    private const val SRC = "pulse-custom3d"
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    private const val MAX = 260

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer(SRC) == null) s.addLayer(FillExtrusionLayer(SRC, SRC).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))),
            PropertyFactory.fillExtrusionOpacity(1f)))
    }

    fun clear(s: Style) { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) }

    suspend fun update(s: Style, area: LatLngBounds, night: Boolean) {
        if (Map3d.models.none { Map3d.isBuilding(it.kind) && Map3d.enabled[it.kind] != false }) { clear(s); return }
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        val feats = runCatching { vs.querySourceFeatures(arrayOf("building"), null) }.getOrDefault(emptyList())
        val json = withContext(Dispatchers.Default) { build(feats.mapNotNull { runCatching { it.toJson() }.getOrNull() }, area, night) }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    private fun build(raw: List<String>, area: LatLngBounds, night: Boolean): String {
        val out = JSONArray(); val seen = HashSet<String>()
        val cLat = (area.latitudeSouth + area.latitudeNorth) / 2; val cLon = (area.longitudeWest + area.longitudeEast) / 2
        val kc = cos(Math.toRadians(cLat)) * 111320.0
        val parsed = raw.mapNotNull { t -> runCatching { JSONObject(t) }.getOrNull() }
        var done = 0
        for (f in parsed.sortedBy { o ->
            val r = o.optJSONObject("geometry")?.let { g -> if (g.optString("type") == "Polygon") g.optJSONArray("coordinates")?.optJSONArray(0)?.optJSONArray(0) else null }
            if (r == null) 1e9 else hypot((r.optDouble(0) - cLon) * kc, (r.optDouble(1) - cLat) * 110540.0)
        }) {
            if (done >= MAX) break
            val pr = f.optJSONObject("properties") ?: continue
            val h = pr.optDouble("render_height", 6.0).let { if (it.isNaN()) 6.0 else it }
            if (pr.optDouble("render_min_height", 0.0) > 0.5) continue
            val g = f.optJSONObject("geometry") ?: continue
            val ring = when (g.optString("type")) { "Polygon" -> g.optJSONArray("coordinates")?.optJSONArray(0); "MultiPolygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)?.optJSONArray(0); else -> null } ?: continue
            if (ring.length() < 4) continue
            val id = f.opt("id")?.toString() ?: (pr.optString("osm_id").ifBlank { ring.optJSONArray(0)?.toString().orEmpty() })
            if (!seen.add(id)) continue
            val hash = id.hashCode() and 0x7fffffff
            val lon0 = ring.getJSONArray(0).getDouble(0); val lat0 = ring.getJSONArray(0).getDouble(1)
            if (lat0 !in area.latitudeSouth..area.latitudeNorth || lon0 !in area.longitudeWest..area.longitudeEast) continue
            val model = Map3d.pick(Map3d.classOf(h), hash) ?: continue
            val kx = cos(Math.toRadians(lat0)) * 111320.0; val ky = 110540.0
            val pts = (0 until ring.length()).map { val p = ring.getJSONArray(it); doubleArrayOf((p.getDouble(0) - lon0) * kx, (p.getDouble(1) - lat0) * ky) }
            var best = 0.0; var ang = 0.0
            for (i in 0 until pts.size - 1) { val d = hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]); if (d > best) { best = d; ang = atan2(pts[i + 1][1] - pts[i][1], pts[i + 1][0] - pts[i][0]) } }
            val ca = cos(ang); val sa = sin(ang)
            var u0 = 1e9; var u1 = -1e9; var v0 = 1e9; var v1 = -1e9
            for (q in pts) { val u = q[0] * ca + q[1] * sa; val v = -q[0] * sa + q[1] * ca; u0 = minOf(u0, u); u1 = maxOf(u1, u); v0 = minOf(v0, v); v1 = maxOf(v1, v) }
            val len = u1 - u0; val wid = v1 - v0
            if (len < 5 || wid < 4) continue
            // a footprint that fills little of its box (an L, a courtyard): the real shape stays
            val a = abs(pts.indices.sumOf { i -> val q = pts[i]; val r = pts[(i + 1) % pts.size]; q[0] * r[1] - r[0] * q[1] }) / 2
            if (a / (len * wid) < .6) continue
            val uc = (u0 + u1) / 2; val vc = (v0 + v1) / 2
            for (sh in Map3d.shapes(model, len, wid, h + .05, .12, if (night) .55f else 1f)) {
                val coords = JSONArray()
                (sh.pts + sh.pts.first()).forEach { (x, y) ->
                    val u = uc + x; val v = vc + y
                    coords.put(JSONArray().put(lon0 + (u * ca - v * sa) / kx).put(lat0 + (u * sa + v * ca) / ky))
                }
                out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", sh.b).put("h", sh.h).put("c", hex(sh.color)))
                    .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(coords))))
            }
            done++
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }
}
