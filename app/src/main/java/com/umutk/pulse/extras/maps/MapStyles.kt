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
                val attribution: String = "", val maxZoom: Int = 19, val offline: Boolean = true, val satellite: Boolean = false,
                val needs: String? = null, val overlays: List<String> = emptyList())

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
        // the photo with the road names and borders over it (Esri's own reference layers, free like its photo)
        MapSource("hybrid", "Hybrid (satellite and roads)", "Hibrit (uydu ve yollar)", tiles = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
            attribution = "Esri, Maxar, Earthstar Geographics", offline = false, satellite = true, overlays = listOf(
                "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Transportation/MapServer/tile/{z}/{y}/{x}",
                "https://server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}")),
        // with the person's own keys only (Settings > Map > Keys); none of them can be saved for offline use under their terms
        MapSource("g_road", "Google Maps", "Google Haritalar", tiles = "{google:roadmap}", attribution = "Google", maxZoom = 22, offline = false, needs = "google"),
        MapSource("g_hybrid", "Google hybrid", "Google hibrit", tiles = "{google:hybrid}", attribution = "Google", maxZoom = 22, offline = false, satellite = true, needs = "google"),
        MapSource("g_sat", "Google satellite", "Google uydu", tiles = "{google:satellite}", attribution = "Google", maxZoom = 22, offline = false, satellite = true, needs = "google"),
        MapSource("mb_streets", "Mapbox Streets", "Mapbox Sokak", tiles = "https://api.mapbox.com/styles/v1/mapbox/streets-v12/tiles/256/{z}/{x}/{y}@2x?access_token={key}",
            attribution = "© Mapbox © OpenStreetMap", maxZoom = 22, offline = false, needs = "mapbox"),
        MapSource("mb_dark", "Mapbox Dark", "Mapbox Karanlık", tiles = "https://api.mapbox.com/styles/v1/mapbox/navigation-night-v1/tiles/256/{z}/{x}/{y}@2x?access_token={key}",
            attribution = "© Mapbox © OpenStreetMap", maxZoom = 22, offline = false, needs = "mapbox"),
        MapSource("mb_sat", "Mapbox satellite", "Mapbox uydu", tiles = "https://api.mapbox.com/styles/v1/mapbox/satellite-streets-v12/tiles/256/{z}/{x}/{y}@2x?access_token={key}",
            attribution = "© Mapbox © OpenStreetMap © Maxar", maxZoom = 22, offline = false, satellite = true, needs = "mapbox"),
        MapSource("yandex", "Yandex Maps", "Yandex Haritalar", tiles = "https://tiles.api-maps.yandex.ru/v1/tiles/?x={x}&y={y}&z={z}&lang=tr_TR&l=map&scale=2&projection=web_mercator&apikey={key}",
            attribution = "© Yandex", maxZoom = 21, offline = false, needs = "yandex"),
    )

    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    /** The person's own tile address ({z}/{x}/{y}), empty when none was added. */
    fun customUrl(c: Context): String = sp(c).getString("custom_url", "") ?: ""
    fun setCustomUrl(c: Context, url: String) { sp(c).edit().putString("custom_url", url.trim()).apply() }
    fun custom(c: Context): MapSource? = customUrl(c).takeIf { it.startsWith("https://") && it.contains("{z}") }?.let {
        MapSource("custom", "My source", "Kendi kaynağım", tiles = it, attribution = "", offline = false)
    }
    fun list(c: Context): List<MapSource> = all.filter { it.needs == null || MapKeys.get(c, it.needs).isNotBlank() } + listOfNotNull(custom(c))

    // Google's map tiles come with a session made with the person's key (kept until it runs out, about two weeks)
    private val gSessions = HashMap<String, Pair<String, Long>>()
    private suspend fun googleSession(c: Context, kind: String): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val key = MapKeys.get(c, "google"); if (key.isBlank()) return@withContext null
        gSessions[kind + key]?.takeIf { it.second > System.currentTimeMillis() }?.let { return@withContext it.first }
        runCatching {
            val body = JSONObject().put("language", if (com.umutk.pulse.tr("en", "tr") == "tr") "tr-TR" else "en-US").put("region", "TR")
                .put("scale", "scaleFactor2x").put("highDpi", true)
            when (kind) {
                "satellite" -> body.put("mapType", "satellite")
                "hybrid" -> body.put("mapType", "satellite").put("layerTypes", JSONArray().put("layerRoadmap"))
                "traffic" -> body.put("mapType", "roadmap").put("layerTypes", JSONArray().put("layerTraffic")).put("overlay", true)
                else -> body.put("mapType", "roadmap")
            }
            val con = java.net.URL("https://tile.googleapis.com/v1/createSession?key=" + java.net.URLEncoder.encode(key, "UTF-8")).openConnection() as java.net.HttpURLConnection
            con.requestMethod = "POST"; con.doOutput = true; con.setRequestProperty("Content-Type", "application/json")
            con.connectTimeout = 12000; con.readTimeout = 15000
            con.outputStream.use { it.write(body.toString().toByteArray()) }
            val o = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            val session = o.getString("session")
            val until = (o.optString("expiry").toLongOrNull()?.times(1000) ?: (System.currentTimeMillis() + 86_400_000L)) - 3_600_000L
            val url = "https://tile.googleapis.com/v1/2dtiles/{z}/{x}/{y}?session=$session&key=$key"
            gSessions[kind + key] = url to until
            url
        }.getOrNull()
    }
    private val resolved = HashMap<String, String>()
    /** Gets a keyed source ready before its style is loaded (Google's session); false when it cannot be used now. */
    suspend fun prepare(c: Context, s: MapSource): Boolean {
        val t = s.tiles ?: return true
        val g = Regex("^\\{google:(\\w+)\\}$").find(t)?.groupValues?.get(1)
        val url = if (g != null) googleSession(c, g) ?: return false else if (s.needs != null) t.replace("{key}", java.net.URLEncoder.encode(MapKeys.get(c, s.needs), "UTF-8")) else t
        resolved[s.id] = url
        return true
    }
    fun byId(c: Context, id: String): MapSource = list(c).firstOrNull { it.id == id } ?: all.first()

    /**
     * The style address MapLibre loads: a vector source's own address, or a style file written next to the app's files for a raster source
     * (a file:// style can also be saved for offline use, like the vector ones).
     */
    fun styleUri(c: Context, s: MapSource, amoled: Boolean): String {
        if (s.vectorUrl != null) return s.vectorUrl
        val dir = File(c.filesDir, "maps/styles").apply { mkdirs() }
        val f = File(dir, "${s.id}${if (amoled) "_k" else ""}.json")
        val tiles = resolved[s.id] ?: s.tiles
        val sources = JSONObject().put("r", JSONObject().put("type", "raster").put("tiles", JSONArray().put(tiles))
            .put("tileSize", 256).put("maxzoom", s.maxZoom).put("attribution", s.attribution))
        val layers = JSONArray()
            .put(JSONObject().put("id", "bg").put("type", "background").put("paint", JSONObject().put("background-color", if (amoled) "#000000" else "#e8e8e8")))
            .put(JSONObject().put("id", "r").put("type", "raster").put("source", "r")
                .put("paint", JSONObject().put("raster-brightness-max", if (amoled && !s.satellite) 0.55 else 1.0)))
        s.overlays.forEachIndexed { i, u ->
            sources.put("o$i", JSONObject().put("type", "raster").put("tiles", JSONArray().put(u)).put("tileSize", 256).put("maxzoom", s.maxZoom))
            layers.put(JSONObject().put("id", "o$i").put("type", "raster").put("source", "o$i"))
        }
        val json = JSONObject().put("version", 8).put("glyphs", "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf")
            .put("sources", sources).put("layers", layers).toString()
        if (!f.exists() || f.readText() != json) f.writeText(json)
        return "file://" + f.absolutePath
    }

    /** OpenFreeMap's buildings: the vector source of the style (its id differs per style) and the OpenMapTiles "building" layer. */
    private fun vectorSourceId(style: Style): String? = style.sources.firstOrNull { it is VectorSource }?.id

    /**
     * A raster base (satellite, OpenStreetMap) has no vector source, so no buildings. This adds OpenFreeMap's own vector tiles
     * on top of it (free, no key, same OpenMapTiles "building"/"poi" data as the vector styles) so 3D buildings can stand over
     * the photo too. Added once; its id is returned either way.
     */
    private const val OMT_OVERLAY = "pulse-omt"
    private fun ensureVectorSource(style: Style): String {
        vectorSourceId(style)?.let { return it }
        if (style.getSource(OMT_OVERLAY) == null) runCatching {
            style.addSource(VectorSource(OMT_OVERLAY, "https://tiles.openfreemap.org/planet"))
        }
        return OMT_OVERLAY
    }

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
        // the style's own 3D layer is replaced by Pulse's, so the colour follows the night and AMOLED switches
        style.layers.filter { it is FillExtrusionLayer }.forEach { style.removeLayer(it) }
        if (!threeD) return
        // a raster base (satellite / OpenStreetMap) has no buildings of its own: borrow OpenFreeMap's vector buildings over the photo
        val overRaster = vectorSourceId(style) == null
        val src = ensureVectorSource(style)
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
        // each building takes one of five walls of its height band (by its id): twenty different buildings in all, so a street is not one picture repeated
        val pick = Expression.mod(Expression.coalesce(Expression.toNumber(Expression.id()), Expression.product(h, Expression.literal(7))), Expression.literal(5))
        fun band(vararg k: String) = Expression.match(pick, Expression.literal("${k[0]}$sfx"), *((1 until k.size).map { Expression.stop(it, "${k[it]}$sfx") }.toTypedArray()))
        // low buildings are the cute ones: little pastel houses, wooden cottages and corner shops; the taller it gets the more office/glass
        val pattern = Expression.step(h, band("pf_house", "pf_shop", "pf_stucco", "pf_wood", "pf_yellow"),
            Expression.stop(8, band("pf_brick", "pf_plaster", "pf_stone", "pf_tile", "pf_mint")),
            Expression.stop(14, band("pf_school", "pf_concrete", "pf_apartment", "pf_panel", "pf_warehouse")),
            Expression.stop(26, band("pf_office", "pf_apartment", "pf_modern", "pf_hotel", "pf_concrete")),
            Expression.stop(55, band("pf_glass", "pf_glass2", "pf_modern", "pf_hotel", "pf_glass")))
        val layer = FillExtrusionLayer("pulse-3d", src).withSourceLayer("building").withProperties(
            if (facades) PropertyFactory.fillExtrusionPattern(pattern) else PropertyFactory.fillExtrusionColor(colour),
            PropertyFactory.fillExtrusionHeight(h),
            PropertyFactory.fillExtrusionBase(base),
            // a touch see-through over a satellite photo so its roofs still read; solid over the drawn styles
            PropertyFactory.fillExtrusionOpacity(if (overRaster) 0.80f else 0.92f),
            PropertyFactory.fillExtrusionVerticalGradient(true),
        )
        // under the labels, so names stay readable over the buildings
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        if (firstLabel != null) style.addLayerBelow(layer, firstLabel) else style.addLayer(layer)
        // a pattern covers the top too (windows on the roof): a thin roof slab of its own colour sits on every textured building
        if (facades) {
            // a neighbourhood is not one colour: six roof tones per building (by its id), mixing warm tiles with
            // slate, blue-grey and tan so a street reads as varied architecture, not a brown blanket
            val pickRoof = Expression.mod(Expression.coalesce(Expression.toNumber(Expression.id()), Expression.product(h, Expression.literal(13))), Expression.literal(10))
            fun roof6(vararg cols: Int) = Expression.match(pickRoof, Expression.color(cols[0]),
                *((1 until cols.size).map { Expression.stop(it, Expression.color(cols[it])) }.toTypedArray()))
            val roof = Expression.step(h,
                if (dark) roof6(0xFF2A2C33.toInt(), 0xFF3A211C.toInt(), 0xFF24303A.toInt(), 0xFF33281C.toInt(), 0xFF1E2A28.toInt(), 0xFF262A2E.toInt(), 0xFF3A1F2A.toInt(), 0xFF1F2F22.toInt(), 0xFF2D2A3A.toInt(), 0xFF3A2F1A.toInt())
                else roof6(0xFFC0583C.toInt(), 0xFF8E9298.toInt(), 0xFF7E93A6.toInt(), 0xFFC9A96E.toInt(), 0xFF7E8E78.toInt(), 0xFFB5664A.toInt(), 0xFF9B4A5C.toInt(), 0xFF4F7A5A.toInt(), 0xFF5F6FA8.toInt(), 0xFFD9A441.toInt()),
                Expression.stop(14, if (dark) roof6(0xFF24252B.toInt(), 0xFF2A2C30.toInt(), 0xFF1E2A2A.toInt(), 0xFF2E2A22.toInt(), 0xFF22282E.toInt(), 0xFF262626.toInt(), 0xFF2A2430.toInt(), 0xFF22302A.toInt(), 0xFF262A38.toInt(), 0xFF30291F.toInt())
                    else roof6(0xFF9A9B9F.toInt(), 0xFF8E8F94.toInt(), 0xFF8794A0.toInt(), 0xFFA88E6E.toInt(), 0xFF849088.toInt(), 0xFFA45A3F.toInt(), 0xFF8A6F7C.toInt(), 0xFF6F8F78.toInt(), 0xFF7480A8.toInt(), 0xFFB89A58.toInt())),
                Expression.stop(55, Expression.color(if (dark) 0xFF1C1D22.toInt() else 0xFF86888E.toInt())))
            val top = FillExtrusionLayer("pulse-3d-roof", src).withSourceLayer("building").withProperties(
                PropertyFactory.fillExtrusionColor(roof),
                PropertyFactory.fillExtrusionBase(h),
                PropertyFactory.fillExtrusionHeight(Expression.sum(h, Expression.literal(0.4))),
                PropertyFactory.fillExtrusionOpacity(0.95f))
            if (firstLabel != null) style.addLayerBelow(top, firstLabel) else style.addLayer(top)
        }
    }

    private val FACADES = listOf("pf_house", "pf_shop", "pf_brick", "pf_plaster", "pf_stucco", "pf_concrete", "pf_stone", "pf_office", "pf_modern", "pf_glass",
        "pf_wood", "pf_yellow", "pf_tile", "pf_mint", "pf_school", "pf_apartment", "pf_panel", "pf_warehouse", "pf_hotel", "pf_glass2")

    /** One wall picture (64 px, repeated over the building): a wall colour and a grid of windows; glass towers get mullions and a sky glint. */
    private fun facade(kind: String, dark: Boolean): android.graphics.Bitmap {
        val n = 64; val b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val rnd = java.util.Random(kind.hashCode().toLong())
        // each kind of building glows in its own light at night: warm gold, white, pink, green, orange, blue, lemon...
        val lamps = intArrayOf(0xFFFFD27A.toInt(), 0xFFFFF1C9.toInt(), 0xFFFFB7C8.toInt(), 0xFFB8F0C8.toInt(), 0xFFFFA45C.toInt(), 0xFF9EC8FF.toInt(), 0xFFF6F08A.toInt(), 0xFFFFC9A0.toInt())
        val lamp = lamps[(kind.hashCode() and 0x7fffffff) % lamps.size]
        fun lit() = rnd.nextFloat().let { if (it < .26f) lamp else if (it < .34f) 0xFFBFD8FF.toInt() else 0xFF1C2230.toInt() }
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
            "pf_stucco" -> {
                // pastel houses: each a soft colour, tall shuttered windows
                c.drawColor(if (dark) 0xFF2E2826.toInt() else 0xFFE8C9A0.toInt())
                for (y in listOf(10, 42)) for (x in listOf(8, 38)) { p.color = if (dark) lit() else 0xFF56708A.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 16f, y + 16f, p)
                    p.color = if (dark) 0xFF3B4A3A.toInt() else 0xFF5E8A5A.toInt(); c.drawRect(x - 4f, y.toFloat(), x.toFloat(), y + 16f, p); c.drawRect(x + 16f, y.toFloat(), x + 20f, y + 16f, p) }
            }
            "pf_concrete" -> {
                // panel blocks: grey slabs with joints, small square windows and balconies
                c.drawColor(if (dark) 0xFF25272A.toInt() else 0xFFB9B6AE.toInt())
                p.color = if (dark) 0xFF1B1C1F.toInt() else 0xFF9F9C95.toInt()
                for (y in 0 until n step 16) c.drawRect(0f, y + 15f, n.toFloat(), y + 16f, p)
                for (x in 0 until n step 32) c.drawRect(x + 31f, 0f, x + 32f, n.toFloat(), p)
                for (y in 0 until n step 16) for (x in 0 until n step 16) { p.color = if (dark) lit() else 0xFF4D5E6E.toInt(); c.drawRect(x + 4f, y + 3f, x + 11f, y + 10f, p)
                    if ((x / 16 + y / 16) % 2 == 0) { p.color = if (dark) 0xFF34373B.toInt() else 0xFFD7D3CA.toInt(); c.drawRect(x + 2f, y + 11f, x + 13f, y + 13f, p) } }
            }
            "pf_stone" -> {
                // old stone: beige blocks, arched windows
                c.drawColor(if (dark) 0xFF2F2B25.toInt() else 0xFFD6C6A4.toInt())
                p.color = if (dark) 0xFF262219.toInt() else 0xFFC0AE8A.toInt()
                for (y in 0 until n step 8) { c.drawLine(0f, y.toFloat(), n.toFloat(), y.toFloat(), p); for (x in (if (y / 8 % 2 == 0) 0 else 8) until n step 16) c.drawLine(x.toFloat(), y.toFloat(), x.toFloat(), y + 8f, p) }
                for (y in listOf(12, 44)) for (x in listOf(10, 40)) { p.color = if (dark) lit() else 0xFF4F5F70.toInt()
                    c.drawRect(x.toFloat(), y + 5f, x + 12f, y + 16f, p); c.drawOval(x.toFloat(), y.toFloat(), x + 12f, y + 10f, p) }
            }
            "pf_modern" -> {
                // dark cladding with long ribbon windows
                c.drawColor(if (dark) 0xFF1A1C20.toInt() else 0xFF5A5F66.toInt())
                for (y in 0 until n step 16) { p.color = if (dark) 0xFF101216.toInt() else 0xFF8FB1CF.toInt(); c.drawRect(0f, y + 5f, n.toFloat(), y + 12f, p)
                    if (dark) for (x in 0 until n step 8) if (rnd.nextFloat() < .16f) { p.color = 0xFFF5E2B0.toInt(); c.drawRect(x + 1f, y + 6f, x + 7f, y + 11f, p) } }
            }
            "pf_wood" -> {
                // a timber cottage: horizontal boards, a window with a sill and a plank door
                c.drawColor(if (dark) 0xFF2B221C.toInt() else 0xFFB98A5E.toInt())
                p.color = if (dark) 0xFF1E1713.toInt() else 0xFF9C6F46.toInt(); for (y in 0 until n step 5) c.drawRect(0f, y + 4f, n.toFloat(), y + 5f, p)
                for (x in listOf(8, 40)) { p.color = if (dark) lit() else 0xFFD9E8F2.toInt(); c.drawRect(x.toFloat(), 12f, x + 14f, 30f, p); p.color = if (dark) 0xFF120E0B.toInt() else 0xFF5B3E25.toInt(); c.drawRect(x - 2f, 30f, x + 16f, 33f, p) }
                p.color = if (dark) 0xFF17110D.toInt() else 0xFF6E4A2B.toInt(); c.drawRect(26f, 42f, 38f, 64f, p)
            }
            "pf_yellow" -> {
                // a sunny plaster house with orange shutters
                c.drawColor(if (dark) 0xFF332E22.toInt() else 0xFFF1D27A.toInt())
                for (y in listOf(8, 38)) for (x in listOf(6, 26, 46)) { p.color = if (dark) lit() else 0xFF54718C.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 12f, y + 18f, p)
                    p.color = if (dark) 0xFF4A3322.toInt() else 0xFFD9822B.toInt(); c.drawRect(x - 3f, y.toFloat(), x.toFloat(), y + 18f, p); c.drawRect(x + 12f, y.toFloat(), x + 15f, y + 18f, p) }
            }
            "pf_tile" -> {
                // terracotta tile walls with small arched windows
                c.drawColor(if (dark) 0xFF35231E.toInt() else 0xFFCF7A55.toInt())
                p.color = if (dark) 0xFF26170F.toInt() else 0xFFB4623F.toInt(); for (y in 0 until n step 4) c.drawRect(0f, y + 3f, n.toFloat(), y + 4f, p)
                for (y in listOf(10, 40)) for (x in listOf(10, 40)) { p.color = if (dark) lit() else 0xFFF1E6D2.toInt(); c.drawRect(x.toFloat(), y + 4f, x + 12f, y + 16f, p); c.drawOval(x.toFloat(), y.toFloat(), x + 12f, y + 8f, p) }
            }
            "pf_mint" -> {
                // a mint-green block with white window frames
                c.drawColor(if (dark) 0xFF1F2B27.toInt() else 0xFFBFE3D2.toInt())
                for (y in listOf(6, 38)) for (x in listOf(5, 25, 45)) { p.color = if (dark) 0xFF33403B.toInt() else 0xFFFFFFFF.toInt(); c.drawRect(x - 1f, y - 1f, x + 15f, y + 21f, p)
                    p.color = if (dark) lit() else 0xFF5F7F96.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 14f, y + 20f, p) }
            }
            "pf_school" -> {
                // red brick with a white band and tall white-framed windows
                c.drawColor(if (dark) 0xFF3A2724.toInt() else 0xFFC0705A.toInt())
                p.color = if (dark) 0xFF4A4340.toInt() else 0xFFF1ECE2.toInt(); c.drawRect(0f, 28f, n.toFloat(), 33f, p)
                for (y in listOf(6, 38)) for (x in listOf(6, 22, 38, 54)) { p.color = if (dark) lit() else 0xFF6C88A3.toInt(); c.drawRect(x.toFloat(), y.toFloat(), x + 6f, y + 18f, p) }
            }
            "pf_apartment" -> {
                // a block of flats: wide balconies with railings on every floor
                c.drawColor(if (dark) 0xFF2A2B30.toInt() else 0xFFD8D2C4.toInt())
                for (y in 0 until n step 16) { p.color = if (dark) 0xFF1B1C20.toInt() else 0xFF9A958A.toInt(); c.drawRect(0f, y + 12f, n.toFloat(), y + 15f, p)
                    for (x in listOf(4, 36)) { p.color = if (dark) lit() else 0xFF5A7088.toInt(); c.drawRect(x.toFloat(), y + 2f, x + 24f, y + 11f, p) } }
            }
            "pf_panel" -> {
                // prefab panels: pale walls with coloured stripes between the window columns
                c.drawColor(if (dark) 0xFF272A2B.toInt() else 0xFFE4E1D6.toInt())
                for (x in listOf(0, 32)) { p.color = if (dark) 0xFF2F4A3A.toInt() else 0xFF6FA384.toInt(); c.drawRect(x + 14f, 0f, x + 18f, n.toFloat(), p) }
                for (y in 0 until n step 16) for (x in listOf(2, 20, 34, 52)) { p.color = if (dark) lit() else 0xFF53697E.toInt(); c.drawRect(x.toFloat(), y + 3f, x + 10f, y + 12f, p) }
            }
            "pf_warehouse" -> {
                // corrugated sheet walls with a high band of small windows and a big door
                c.drawColor(if (dark) 0xFF24282B.toInt() else 0xFF9FA8AE.toInt())
                p.color = if (dark) 0xFF1A1D1F.toInt() else 0xFF88929A.toInt(); for (x in 0 until n step 4) c.drawRect(x.toFloat(), 0f, x + 1f, n.toFloat(), p)
                p.color = if (dark) lit() else 0xFFCFE0EA.toInt(); for (x in 4 until n step 14) c.drawRect(x.toFloat(), 6f, x + 9f, 12f, p)
                p.color = if (dark) 0xFF14171A.toInt() else 0xFF5C6A74.toInt(); c.drawRect(14f, 30f, 50f, 64f, p)
            }
            "pf_hotel" -> {
                // a hotel: warm stone with rows of lit, curtained windows and a cornice per floor
                c.drawColor(if (dark) 0xFF2C2824.toInt() else 0xFFE3D3B8.toInt())
                for (y in 0 until n step 12) { p.color = if (dark) 0xFF1C1915.toInt() else 0xFFC9B795.toInt(); c.drawRect(0f, y.toFloat(), n.toFloat(), y + 2f, p)
                    for (x in 2 until n step 11) { p.color = if (dark) lit() else 0xFF7E93A8.toInt(); c.drawRect(x.toFloat(), y + 4f, x + 7f, y + 10f, p) } }
            }
            "pf_glass2" -> {
                // a green-teal glass tower with narrow mullions
                val top = if (dark) 0xFF0E2422.toInt() else 0xFF8FCFC4.toInt(); val bot = if (dark) 0xFF18403A.toInt() else 0xFF4F9C92.toInt()
                p.shader = android.graphics.LinearGradient(0f, 0f, 0f, n.toFloat(), top, bot, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), p); p.shader = null
                p.color = if (dark) 0xFF081513.toInt() else 0xFF2E6B63.toInt(); p.strokeWidth = 1.5f
                for (x in 0..n step 8) c.drawLine(x.toFloat(), 0f, x.toFloat(), n.toFloat(), p)
                for (y in 0..n step 12) c.drawLine(0f, y.toFloat(), n.toFloat(), y.toFloat(), p)
                if (dark) for (y in 0 until n step 12) for (x in 0 until n step 8) if (rnd.nextFloat() < .14f) { p.color = 0x99FFD27A.toInt(); c.drawRect(x + 1f, y + 2f, x + 7f, y + 10f, p) }
            }
            "pf_office" -> {
                c.drawColor(if (dark) 0xFF26282E.toInt() else 0xFFBFC2C6.toInt())
                for (y in 0 until n step 16) { p.color = if (dark) 0xFF33363D.toInt() else 0xFFA9ADB3.toInt(); c.drawRect(0f, y.toFloat(), n.toFloat(), y + 4f, p)
                    for (x in 0 until n step 16) { p.color = if (dark) lit() else 0xFF7F98B0.toInt(); c.drawRect(x + 2f, y + 6f, x + 14f, y + 14f, p) } }
            }
            "pf_house" -> {
                // a little candy house: a soft pastel wall, a door, two shuttered windows
                val walls = intArrayOf(0xFFF3C9D6.toInt(), 0xFFCDE4C8.toInt(), 0xFFF6E0B0.toInt(), 0xFFC9DCF0.toInt(), 0xFFE6D4F0.toInt())
                c.drawColor(if (dark) 0xFF2A2630.toInt() else walls[rnd.nextInt(walls.size)])
                // windows
                for (x in listOf(10, 40)) { p.color = if (dark) lit() else 0xFFFFFFFF.toInt(); c.drawRect(x.toFloat(), 14f, x + 14f, 34f, p)
                    p.color = if (dark) 0xFF4A4A52.toInt() else 0xFF8AA8C6.toInt(); p.strokeWidth = 2f
                    c.drawLine(x + 7f, 14f, x + 7f, 34f, p); c.drawLine(x.toFloat(), 24f, x + 14f, 24f, p) }
                // door
                p.color = if (dark) 0xFF1C1A20.toInt() else 0xFF8A5A3C.toInt(); c.drawRect(26f, 40f, 38f, 64f, p)
                p.color = if (dark) 0xFF3A3038.toInt() else 0xFFF2C94C.toInt(); c.drawCircle(35f, 52f, 1.6f, p)
                // a hint of eaves along the top
                p.color = if (dark) 0xFF201C26.toInt() else 0xFF9A6B4A.toInt(); c.drawRect(0f, 0f, n.toFloat(), 4f, p)
            }
            "pf_shop" -> {
                // a corner shop: a striped awning over a big window at street level, a plain floor above
                c.drawColor(if (dark) 0xFF262229.toInt() else 0xFFE9E2D4.toInt())
                // upper floor windows
                for (x in listOf(8, 40)) { p.color = if (dark) lit() else 0xFF7F98B0.toInt(); c.drawRect(x.toFloat(), 8f, x + 16f, 24f, p) }
                // shop glass
                p.color = if (dark) 0xFF121821.toInt() else 0xFFBFD6EA.toInt(); c.drawRect(4f, 40f, 60f, 60f, p)
                // awning stripes
                for (x in 0 until n step 10) { p.color = if ((x / 10) % 2 == 0) 0xFFD6453B.toInt() else 0xFFF4F1EA.toInt(); c.drawRect(x.toFloat(), 32f, x + 10f, 40f, p) }
                p.color = if (dark) 0xFF0D1016.toInt() else 0xFF9A3A32.toInt(); c.drawRect(0f, 39f, n.toFloat(), 41f, p)
            }
            else -> {
                val top = if (dark) 0xFF0E1A2C.toInt() else 0xFF8DB6DA.toInt(); val bot = if (dark) 0xFF1B2D48.toInt() else 0xFF4F7FAE.toInt()
                p.shader = android.graphics.LinearGradient(0f, 0f, 0f, n.toFloat(), top, bot, android.graphics.Shader.TileMode.CLAMP); c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), p); p.shader = null
                // the glass light: a soft diagonal glint
                p.color = if (dark) 0x22FFD27A else 0x40FFFFFF; val path = android.graphics.Path().apply { moveTo(10f, 0f); lineTo(30f, 0f); lineTo(4f, n.toFloat()); lineTo(-16f, n.toFloat()); close() }; c.drawPath(path, p)
                p.color = if (dark) 0xFF0A121E.toInt() else 0xFF3E5F80.toInt(); p.strokeWidth = 2f
                for (x in 0..n step 16) c.drawLine(x.toFloat(), 0f, x.toFloat(), n.toFloat(), p)
                for (y in 0..n step 8) c.drawLine(0f, y.toFloat(), n.toFloat(), y.toFloat(), p)
                if (dark) for (y in 0 until n step 8) for (x in 0 until n step 16) if (rnd.nextFloat() < .12f) { p.color = 0x99FFD27A.toInt(); c.drawRect(x + 2f, y + 2f, x + 14f, y + 6f, p) }
            }
        }
        return b
    }

    fun tomtomKey(c: Context): String = sp(c).getString("tomtom_key", "") ?: ""
    fun setTomtomKey(c: Context, k: String) { sp(c).edit().putString("tomtom_key", k.trim()).apply() }

    /** Live traffic over the roads (TomTom's flow tiles, with the person's own key; no key: nothing is drawn). */
    /**
     * Live traffic over the map from the person's own service: Google's traffic layer (as in Google Maps), else Mapbox's traffic lines
     * (green, orange, red and dark red by how busy each road is, drawn along the roads), else TomTom's flow. Nothing with no key.
     */
    suspend fun traffic(c: Context, style: Style, on: Boolean, dark: Boolean) {
        val gUrl = if (on && MapKeys.get(c, "google").isNotBlank()) googleSession(c, "traffic") else null
        runCatching { trafficIn(c, style, on, dark, gUrl) }
    }
    private fun trafficIn(c: Context, style: Style, on: Boolean, dark: Boolean, gUrl: String?) {
        if (!style.isFullyLoaded) return
        style.getLayer("pulse-traffic")?.let { style.removeLayer(it) }; style.getSource("pulse-traffic")?.let { style.removeSource(it) }
        if (!on) return
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        fun add(l: org.maplibre.android.style.layers.Layer) { if (firstLabel != null) style.addLayerBelow(l, firstLabel) else style.addLayer(l) }
        val mapbox = MapKeys.get(c, "mapbox"); val tomtom = tomtomKey(c)
        when {
            gUrl != null -> {
                style.addSource(org.maplibre.android.style.sources.RasterSource("pulse-traffic", org.maplibre.android.style.sources.TileSet("2.2.0", gUrl), 256))
                add(org.maplibre.android.style.layers.RasterLayer("pulse-traffic", "pulse-traffic"))
            }
            mapbox.isNotBlank() -> {
                val ts = org.maplibre.android.style.sources.TileSet("2.1.0", "https://api.mapbox.com/v4/mapbox.mapbox-traffic-v1/{z}/{x}/{y}.vector.pbf?access_token=" + java.net.URLEncoder.encode(mapbox, "UTF-8"))
                style.addSource(VectorSource("pulse-traffic", ts))
                add(org.maplibre.android.style.layers.LineLayer("pulse-traffic", "pulse-traffic").withSourceLayer("traffic").withProperties(
                    PropertyFactory.lineColor(Expression.match(Expression.get("congestion"), Expression.color(android.graphics.Color.parseColor("#2EB872")),
                        Expression.stop("moderate", Expression.color(android.graphics.Color.parseColor("#F5A623"))),
                        Expression.stop("heavy", Expression.color(android.graphics.Color.parseColor("#E5484D"))),
                        Expression.stop("severe", Expression.color(android.graphics.Color.parseColor("#8B1A1A"))))),
                    PropertyFactory.lineWidth(Expression.interpolate(Expression.exponential(1.5f), Expression.zoom(), Expression.stop(8, 1f), Expression.stop(13, 2.5f), Expression.stop(18, 7f))),
                    PropertyFactory.lineOffset(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, 0f), Expression.stop(18, 4f))),
                    PropertyFactory.lineCap(org.maplibre.android.style.layers.Property.LINE_CAP_ROUND),
                    PropertyFactory.lineOpacity(if (dark) .95f else .85f)))
            }
            tomtom.isNotBlank() -> {
                val ts = org.maplibre.android.style.sources.TileSet("2.2.0", "https://api.tomtom.com/traffic/map/4/tile/flow/${if (dark) "relative0-dark" else "relative0"}/{z}/{x}/{y}.png?tileSize=256&key=$tomtom")
                style.addSource(org.maplibre.android.style.sources.RasterSource("pulse-traffic", ts, 256))
                add(org.maplibre.android.style.layers.RasterLayer("pulse-traffic", "pulse-traffic").withProperties(PropertyFactory.rasterOpacity(.9f)))
            }
        }
    }

    /** Rain and snow over the map from RainViewer's live radar (free, no key): the newest picture, refreshed when the map is styled again. */
    suspend fun weather(style: Style, on: Boolean) {
        runCatching { style.getLayer("pulse-weather")?.let { style.removeLayer(it) }; style.getSource("pulse-weather")?.let { style.removeSource(it) } }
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
        // the map may have been styled again while the radar list loaded (a switch was turned): that old style throws when touched, so it is left alone
        runCatching {
            if (!style.isFullyLoaded || style.getSource("pulse-weather") != null) return
            // RainViewer draws "Zoom Level Not Supported" above zoom 7: the map enlarges the zoom-7 picture instead of asking for more
            val ts = org.maplibre.android.style.sources.TileSet("2.2.0", url).apply { maxZoom = 7f }
            style.addSource(org.maplibre.android.style.sources.RasterSource("pulse-weather", ts, 256))
            style.addLayer(org.maplibre.android.style.layers.RasterLayer("pulse-weather", "pulse-weather").withProperties(PropertyFactory.rasterOpacity(.6f)))
        }
    }
}
