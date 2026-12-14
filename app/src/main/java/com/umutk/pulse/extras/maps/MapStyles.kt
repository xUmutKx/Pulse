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
    fun decorate(style: Style, threeD: Boolean, amoled: Boolean, night: Boolean, facades: Boolean = false) {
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
        val h = Expression.coalesce(Expression.toNumber(Expression.get("render_height")), Expression.literal(5))
        val base = Expression.coalesce(Expression.toNumber(Expression.get("render_min_height")), Expression.literal(0))
        val colour = if (night || amoled)
            // lit windows: warm low buildings, gold towers
            Expression.interpolate(Expression.linear(), h,
                Expression.stop(0, Expression.color(0xFF2A2A33.toInt())), Expression.stop(30, Expression.color(0xFF6B5A3A.toInt())),
                Expression.stop(120, Expression.color(0xFFE8B54A.toInt())))
        else Expression.interpolate(Expression.linear(), h,
            Expression.stop(0, Expression.color(0xFFD9D4CC.toInt())), Expression.stop(60, Expression.color(0xFFC2B8A8.toInt())),
            Expression.stop(200, Expression.color(0xFF9FB4C8.toInt())))
        val dark = night || amoled
        // old city-game walls: brick and plaster houses, concrete offices, glass towers (lit windows at night); light, a few small pictures repeated
        if (facades) FACADES.forEach { n -> if (style.getImage(n + (if (dark) "_n" else "")) == null) style.addImage(n + (if (dark) "_n" else ""), facade(n, dark)) }
        val sfx = if (dark) "_n" else ""
        val pattern = Expression.step(h, Expression.literal("pf_brick$sfx"), Expression.stop(10, "pf_plaster$sfx"), Expression.stop(22, "pf_office$sfx"), Expression.stop(55, "pf_glass$sfx"))
        val layer = FillExtrusionLayer("pulse-3d", src).withSourceLayer("building").withProperties(
            if (facades) PropertyFactory.fillExtrusionPattern(pattern) else PropertyFactory.fillExtrusionColor(colour),
            PropertyFactory.fillExtrusionHeight(h),
            PropertyFactory.fillExtrusionBase(base),
            PropertyFactory.fillExtrusionOpacity(0.92f),
            PropertyFactory.fillExtrusionVerticalGradient(true),
        )
        // under the labels, so names stay readable over the buildings
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        if (firstLabel != null) style.addLayerBelow(layer, firstLabel) else style.addLayer(layer)
    }

    private val FACADES = listOf("pf_brick", "pf_plaster", "pf_office", "pf_glass")

    /** One wall picture (64 px, repeated over the building): a wall colour and a grid of windows; glass towers get mullions and a sky glint. */
    private fun facade(kind: String, dark: Boolean): android.graphics.Bitmap {
        val n = 64; val b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val rnd = java.util.Random(kind.hashCode().toLong())
        fun lit() = if (rnd.nextFloat() < .45f) 0xFFFFD27A.toInt() else 0xFF1C2230.toInt()
        when (kind) {
            "pf_brick" -> {
                c.drawColor(if (dark) 0xFF3A2420.toInt() else 0xFFB4664E.toInt())
                p.color = if (dark) 0xFF2A1A17.toInt() else 0xFF9A543F.toInt(); p.strokeWidth = 1f
                for (y in 0 until n step 6) { c.drawLine(0f, y.toFloat(), n.toFloat(), y.toFloat(), p); for (x in (if (y / 6 % 2 == 0) 0 else 6) until n step 12) c.drawLine(x.toFloat(), y.toFloat(), x.toFloat(), y + 6f, p) }
                for (y in listOf(10, 42)) for (x in listOf(10, 40)) { p.color = if (dark) lit() else 0xFF5C7C99.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 14f, y + 14f, p)
                    p.color = if (dark) 0xFF201410.toInt() else 0xFFEDE3D6.toInt(); c.drawRect(x - 1f, y + 14f, x + 15f, y + 16f, p) }
            }
            "pf_plaster" -> {
                c.drawColor(if (dark) 0xFF2B2A30.toInt() else 0xFFE6DCC8.toInt())
                for (y in listOf(8, 40)) for (x in listOf(6, 26, 46)) { p.color = if (dark) lit() else 0xFF6F8FAD.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 12f, y + 18f, p)
                    p.color = if (dark) 0xFF1A1A1E.toInt() else 0xFFFFFFFF.toInt(); c.drawRect(x + 5.5f, y.toFloat(), x + 6.5f, y + 18f, p) }
            }
            "pf_office" -> {
                c.drawColor(if (dark) 0xFF26282E.toInt() else 0xFFBFC2C6.toInt())
                for (y in 0 until n step 16) { p.color = if (dark) 0xFF33363D.toInt() else 0xFFA9ADB3.toInt(); c.drawRect(0f, y.toFloat(), n.toFloat(), y + 4f, p)
                    for (x in 0 until n step 16) { p.color = if (dark) lit() else 0xFF7F98B0.toInt(); c.drawRect(x + 2f, y + 6f, x + 14f, y + 14f, p) } }
            }
            else -> {
                val top = if (dark) 0xFF0E1A2C.toInt() else 0xFF8DB6DA.toInt(); val bot = if (dark) 0xFF1B2D48.toInt() else 0xFF4F7FAE.toInt()
                p.shader = android.graphics.LinearGradient(0f, 0f, 0f, n.toFloat(), top, bot, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), p); p.shader = null
                // the glass light: a soft diagonal glint
                p.color = if (dark) 0x22FFD27A else 0x40FFFFFF; val path = android.graphics.Path().apply { moveTo(10f, 0f); lineTo(30f, 0f); lineTo(4f, n.toFloat()); lineTo(-16f, n.toFloat()); close() }; c.drawPath(path, p)
                p.color = if (dark) 0xFF0A121E.toInt() else 0xFF3E5F80.toInt(); p.strokeWidth = 2f
                for (x in 0..n step 16) c.drawLine(x.toFloat(), 0f, x.toFloat(), n.toFloat(), p)
                for (y in 0..n step 8) c.drawLine(0f, y.toFloat(), n.toFloat(), y.toFloat(), p)
                if (dark) for (y in 0 until n step 8) for (x in 0 until n step 16) if (rnd.nextFloat() < .35f) { p.color = 0x99FFD27A.toInt(); c.drawRect(x + 2f, y + 2f, x + 14f, y + 6f, p) }
            }
        }
        return b
    }

    fun tomtomKey(c: Context): String = sp(c).getString("tomtom_key", "") ?: ""
    fun setTomtomKey(c: Context, k: String) { sp(c).edit().putString("tomtom_key", k.trim()).apply() }

    /** Live traffic over the roads (TomTom's flow tiles, with the person's own key; no key: nothing is drawn). */
    fun traffic(style: Style, on: Boolean, key: String) {
        style.getLayer("pulse-traffic")?.let { style.removeLayer(it) }; style.getSource("pulse-traffic")?.let { style.removeSource(it) }
        if (!on || key.isBlank()) return
        val ts = org.maplibre.android.style.sources.TileSet("2.2.0", "https://api.tomtom.com/traffic/map/4/tile/flow/relative0/{z}/{x}/{y}.png?tileSize=256&key=$key")
        style.addSource(org.maplibre.android.style.sources.RasterSource("pulse-traffic", ts, 256))
        val l = org.maplibre.android.style.layers.RasterLayer("pulse-traffic", "pulse-traffic").withProperties(PropertyFactory.rasterOpacity(.85f))
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        if (firstLabel != null) style.addLayerBelow(l, firstLabel) else style.addLayer(l)
    }

    /** Rain and snow over the map from RainViewer's live radar (free, no key): the newest picture, refreshed when the map is styled again. */
    suspend fun weather(style: Style, on: Boolean) {
        style.getLayer("pulse-weather")?.let { style.removeLayer(it) }; style.getSource("pulse-weather")?.let { style.removeSource(it) }
        if (!on) return
        val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val c = java.net.URL("https://api.rainviewer.com/public/weather-maps.json").openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 10000; c.readTimeout = 15000
                val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                val past = o.getJSONObject("radar").getJSONArray("past")
                o.getString("host") + past.getJSONObject(past.length() - 1).getString("path") + "/256/{z}/{x}/{y}/4/1_1.png"
            }.getOrNull()
        } ?: return
        if (style.getSource("pulse-weather") != null) return
        val ts = org.maplibre.android.style.sources.TileSet("2.2.0", url).apply { maxZoom = 10f }
        style.addSource(org.maplibre.android.style.sources.RasterSource("pulse-weather", ts, 256))
        style.addLayer(org.maplibre.android.style.layers.RasterLayer("pulse-weather", "pulse-weather").withProperties(PropertyFactory.rasterOpacity(.6f)))
    }
}
