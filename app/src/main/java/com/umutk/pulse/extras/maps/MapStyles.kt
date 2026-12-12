package com.umutk.pulse.extras.maps

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.VectorSource
import java.io.File

/**
 * The map sources of Pulse Maps. Vector ones come from OpenFreeMap (free, no key, OpenStreetMap data); raster ones are
 * OpenStreetMap's own tiles and two satellite layers. A source the person adds (their own tile address) is "custom".
 * [offline]: whether the source's rules allow an area to be saved on the phone (OpenStreetMap's and Esri's tile servers do not).
 */
class MapSource(val id: String, val en: String, val trName: String, val vectorUrl: String? = null, val tiles: String? = null,
                val attribution: String = "", val maxZoom: Int = 19, val offline: Boolean = true, val satellite: Boolean = false)

object MapSources {
    val all = listOf(
        MapSource("liberty", "Streets 3D", "Sokak 3D", vectorUrl = "https://tiles.openfreemap.org/styles/liberty"),
        MapSource("dark", "Dark", "Karanlık", vectorUrl = "https://tiles.openfreemap.org/styles/dark"),
        MapSource("bright", "Bright", "Parlak", vectorUrl = "https://tiles.openfreemap.org/styles/bright"),
        MapSource("positron", "Light", "Açık", vectorUrl = "https://tiles.openfreemap.org/styles/positron"),
        MapSource("osm", "OpenStreetMap", "OpenStreetMap", tiles = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            attribution = "© OpenStreetMap contributors", offline = false),
        MapSource("s2", "Satellite (Sentinel-2)", "Uydu (Sentinel-2)", tiles = "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg",
            attribution = "Sentinel-2 cloudless by EOX IT Services GmbH (Contains modified Copernicus Sentinel data 2016)", maxZoom = 15, satellite = true),
        MapSource("esri", "Satellite (Esri)", "Uydu (Esri)", tiles = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
            attribution = "Esri, Maxar, Earthstar Geographics", offline = false, satellite = true),
    )

    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    /** The person's own tile address ({z}/{x}/{y}), empty when none was added. */
    fun customUrl(c: Context): String = sp(c).getString("custom_url", "") ?: ""
    fun setCustomUrl(c: Context, url: String) { sp(c).edit().putString("custom_url", url.trim()).apply() }
    fun custom(c: Context): MapSource? = customUrl(c).takeIf { it.startsWith("https://") && it.contains("{z}") }?.let {
        MapSource("custom", "My source", "Kendi kaynağım", tiles = it, attribution = "", offline = false)
    }
    fun list(c: Context): List<MapSource> = all + listOfNotNull(custom(c))
    fun byId(c: Context, id: String): MapSource = list(c).firstOrNull { it.id == id } ?: all.first()

    /**
     * The style address MapLibre loads: a vector source's own address, or a style file written next to the app's files for a raster source
     * (a file:// style can also be saved for offline use, like the vector ones).
     */
    fun styleUri(c: Context, s: MapSource, amoled: Boolean): String {
        if (s.vectorUrl != null) return s.vectorUrl
        val dir = File(c.filesDir, "maps/styles").apply { mkdirs() }
        val f = File(dir, "${s.id}${if (amoled) "_k" else ""}.json")
        val json = JSONObject()
            .put("version", 8)
            .put("glyphs", "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf")
            .put("sources", JSONObject().put("r", JSONObject().put("type", "raster").put("tiles", JSONArray().put(s.tiles))
                .put("tileSize", 256).put("maxzoom", s.maxZoom).put("attribution", s.attribution)))
            .put("layers", JSONArray()
                .put(JSONObject().put("id", "bg").put("type", "background").put("paint", JSONObject().put("background-color", if (amoled) "#000000" else "#e8e8e8")))
                .put(JSONObject().put("id", "r").put("type", "raster").put("source", "r")
                    .put("paint", JSONObject().put("raster-brightness-max", if (amoled && !s.satellite) 0.55 else 1.0)))).toString()
        if (!f.exists() || f.readText() != json) f.writeText(json)
        return "file://" + f.absolutePath
    }

    /** OpenFreeMap's buildings: the vector source of the style (its id differs per style) and the OpenMapTiles "building" layer. */
    private fun vectorSourceId(style: Style): String? = style.sources.firstOrNull { it is VectorSource }?.id

    /**
     * After a style loads: 3D buildings (height from OpenStreetMap, gold-lit at night), the AMOLED black background,
     * and the landmark glow layers of [Landmarks].
     */
    fun decorate(style: Style, threeD: Boolean, amoled: Boolean, night: Boolean) {
        if (amoled) style.layers.forEach { l ->
            val id = l.id.lowercase()
            when {
                l is org.maplibre.android.style.layers.BackgroundLayer -> l.setProperties(PropertyFactory.backgroundColor("#000000"))
                l is org.maplibre.android.style.layers.FillLayer && id.contains("water") -> l.setProperties(PropertyFactory.fillColor("#061426"))
                // parks, woods and grass stay a deep green on black, so the city keeps its shape
                l is org.maplibre.android.style.layers.FillLayer && (id.contains("park") || id.contains("wood") || id.contains("grass") || id.contains("forest")) ->
                    l.setProperties(PropertyFactory.fillColor("#0B2012"))
                l is org.maplibre.android.style.layers.FillLayer && (id.contains("landuse") || id.contains("landcover")) ->
                    l.setProperties(PropertyFactory.fillColor("#0A0B0C"))
                l is org.maplibre.android.style.layers.FillLayer && id.contains("building") -> l.setProperties(PropertyFactory.fillColor("#17171B"))
            }
        }
        val src = vectorSourceId(style) ?: return
        // the style's own 3D layer is replaced by Pulse's, so the colour follows the night and AMOLED switches
        style.layers.filter { it is FillExtrusionLayer }.forEach { style.removeLayer(it) }
        if (!threeD) return
        val h = Expression.coalesce(Expression.toNumber(Expression.get("render_height")), Expression.literal(8))
        val base = Expression.coalesce(Expression.toNumber(Expression.get("render_min_height")), Expression.literal(0))
        val colour = if (night || amoled)
            // lit windows: warm low buildings, gold towers
            Expression.interpolate(Expression.linear(), h,
                Expression.stop(0, Expression.color(0xFF2A2A33.toInt())), Expression.stop(30, Expression.color(0xFF6B5A3A.toInt())),
                Expression.stop(120, Expression.color(0xFFE8B54A.toInt())))
        else Expression.interpolate(Expression.linear(), h,
            Expression.stop(0, Expression.color(0xFFD9D4CC.toInt())), Expression.stop(60, Expression.color(0xFFC2B8A8.toInt())),
            Expression.stop(200, Expression.color(0xFF9FB4C8.toInt())))
        val layer = FillExtrusionLayer("pulse-3d", src).withSourceLayer("building").withProperties(
            PropertyFactory.fillExtrusionColor(colour),
            PropertyFactory.fillExtrusionHeight(h),
            PropertyFactory.fillExtrusionBase(base),
            PropertyFactory.fillExtrusionOpacity(0.92f),
            PropertyFactory.fillExtrusionVerticalGradient(true),
        )
        // under the labels, so names stay readable over the buildings
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        if (firstLabel != null) style.addLayerBelow(layer, firstLabel) else style.addLayer(layer)
    }
}
