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

/**
 * Roofs drawn by Pulse on the small houses of the buildings in view: a pitched roof (a ridge on top of two or three stepped tiers, so the
 * silhouette peaks), a flat parapet on some, and a chimney on some of them. Not every house: the pick is by the building's id, so a street
 * mixes plain flat roofs, gables, hips and chimneys. Rebuilt when the camera stops, close up only.
 */
object MapRoofs {
    private const val SRC = "pulse-roofs"
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    private const val MAX = 400

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer("pulse-roofs") == null) s.addLayer(FillExtrusionLayer("pulse-roofs", SRC).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))),
            PropertyFactory.fillExtrusionOpacity(1f)))
    }

    fun clear(s: Style) { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) }

    private val tiles = intArrayOf(0xFFB5543A.toInt(), 0xFF7A4B3A.toInt(), 0xFF8A8F96.toInt(), 0xFF5E6E7E.toInt(), 0xFFA9774B.toInt(), 0xFF6E7F5E.toInt(), 0xFF9B4A52.toInt(), 0xFF4D4F57.toInt())
    private val tilesNight = intArrayOf(0xFF3A211A.toInt(), 0xFF2A1A14.toInt(), 0xFF2A2C30.toInt(), 0xFF1F2830.toInt(), 0xFF32261A.toInt(), 0xFF1F2A1E.toInt(), 0xFF361C20.toInt(), 0xFF1A1B1F.toInt())

    suspend fun update(s: Style, area: LatLngBounds, night: Boolean) {
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        val feats = runCatching { vs.querySourceFeatures(arrayOf("building"), null) }.getOrDefault(emptyList())
        val json = withContext(Dispatchers.Default) { build(feats.mapNotNull { runCatching { it.toJson() }.getOrNull() }, area, night) }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
    }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    private fun build(raw: List<String>, area: LatLngBounds, night: Boolean): String {
        val out = JSONArray(); val seen = HashSet<String>()
        for (txt in raw) {
            if (out.length() >= MAX * 3) break
            val f = runCatching { JSONObject(txt) }.getOrNull() ?: continue
            val pr = f.optJSONObject("properties") ?: continue
            val h = pr.optDouble("render_height", 6.0).let { if (it.isNaN()) 6.0 else it }
            if (h > 11.0 || pr.optDouble("render_min_height", 0.0) > 0.5) continue          // only houses and low buildings get a pitched roof
            val g = f.optJSONObject("geometry") ?: continue
            val ring = when (g.optString("type")) {
                "Polygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)
                "MultiPolygon" -> g.optJSONArray("coordinates")?.optJSONArray(0)?.optJSONArray(0)
                else -> null
            } ?: continue
            if (ring.length() < 4) continue
            val id = f.opt("id")?.toString() ?: (pr.optString("osm_id").ifBlank { ring.optJSONArray(0)?.toString().orEmpty() })
            if (!seen.add(id)) continue
            val hash = (id.hashCode() and 0x7fffffff)
            // a third keep their flat roof (offices, shops and flat-roof blocks)
            if (hash % 3 == 0) continue
            val lon0 = ring.getJSONArray(0).getDouble(0); val lat0 = ring.getJSONArray(0).getDouble(1)
            if (lat0 !in area.latitudeSouth..area.latitudeNorth || lon0 !in area.longitudeWest..area.longitudeEast) continue
            val kx = cos(Math.toRadians(lat0)) * 111320.0; val ky = 110540.0
            val pts = (0 until ring.length()).map { val p = ring.getJSONArray(it); doubleArrayOf((p.getDouble(0) - lon0) * kx, (p.getDouble(1) - lat0) * ky) }
            // the longest edge sets the ridge direction
            var best = 0.0; var ang = 0.0
            for (i in 0 until pts.size - 1) { val d = hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]); if (d > best) { best = d; ang = atan2(pts[i + 1][1] - pts[i][1], pts[i + 1][0] - pts[i][0]) } }
            val ca = cos(ang); val sa = sin(ang)
            var u0 = 1e9; var u1 = -1e9; var v0 = 1e9; var v1 = -1e9
            for (q in pts) { val u = q[0] * ca + q[1] * sa; val v = -q[0] * sa + q[1] * ca; u0 = minOf(u0, u); u1 = maxOf(u1, u); v0 = minOf(v0, v); v1 = maxOf(v1, v) }
            val len = u1 - u0; val wid = v1 - v0
            if (len < 5 || wid < 4 || len * wid > 600) continue
            val uc = (u0 + u1) / 2; val vc = (v0 + v1) / 2
            val roof = hex((if (night) tilesNight else tiles)[(hash / 3) % tiles.size])
            fun quad(uA: Double, uB: Double, vA: Double, vB: Double, b: Double, top: Double, c: String) {
                fun at(u: Double, v: Double) = JSONArray().put(lon0 + (u * ca - v * sa) / kx).put(lat0 + (u * sa + v * ca) / ky)
                out.put(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", top).put("c", c))
                    .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(JSONArray().put(at(uA, vA)).put(at(uB, vA)).put(at(uB, vB)).put(at(uA, vB)).put(at(uA, vA))))))
            }
            val style = hash % 5          // 0-1: gable, 2: hip (ends pulled in), 3: gable with a dormer-like step, 4: low parapet
            if (style == 4) {
                // a flat roof with a raised rim
                quad(u0, u1, v0, v1, h, h + 0.5, roof); continue
            }
            val tiers = if (style == 3) 3 else 2
            for (k in 0 until tiers) {
                val f2 = 1.0 - k.toDouble() / tiers            // each tier is narrower: the ridge peaks
                val half = wid / 2 * f2
                val endIn = if (style == 2) k * (len * 0.12) else 0.0
                quad(u0 + endIn, u1 - endIn, vc - half, vc + half, h + k * 0.9, h + (k + 1) * 0.9, roof)
            }
            // a chimney on some roofs: a small brick stack near one end of the ridge, taller than the ridge
            if (hash % 7 < 3) {
                val cu = uc + len * (if (hash % 2 == 0) 0.28 else -0.28)
                quad(cu - 0.5, cu + 0.5, vc - 0.5, vc + 0.5, h + 0.4, h + tiers * 0.9 + 1.4, if (night) "#2A1A16" else "#8A4B3C")
            }
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }
}
