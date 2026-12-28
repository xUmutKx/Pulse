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
        MapSource("dark", "Dark (AMOLED)", "Karanlık (AMOLED)", vectorUrl = "https://tiles.openfreemap.org/styles/dark"),
        MapSource("bright", "Bright", "Parlak", vectorUrl = "https://tiles.openfreemap.org/styles/bright"),
        // drawn over OpenFreeMap's styles by MapThemes: pure black ground for OLED, and a storybook map with hills, flowers and bugs
        MapSource("amoled", "AMOLED black", "AMOLED siyah", vectorUrl = "https://tiles.openfreemap.org/styles/dark"),
        MapSource("game", "Game", "Oyun", vectorUrl = "https://tiles.openfreemap.org/styles/liberty"),
        MapSource("story", "Storybook", "Masal", vectorUrl = "https://tiles.openfreemap.org/styles/liberty"),
        MapSource("positron", "White", "Beyaz", vectorUrl = "https://tiles.openfreemap.org/styles/positron"),
        MapSource("osm", "OpenStreetMap", "OpenStreetMap", tiles = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            attribution = "© OpenStreetMap contributors", offline = false),
        // every kind of public transport and every track of the world, drawn by others and fetched as looked at
        MapSource("opnv", "Public transport map", "Toplu taşıma haritası", tiles = "https://tileserver.memomaps.de/tilegen/{z}/{x}/{y}.png",
            attribution = "© OpenStreetMap contributors, map memomaps.de (CC-BY-SA)", maxZoom = 18, offline = false),
        MapSource("orm", "Railway map", "Demiryolu haritası", tiles = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
            attribution = "© OpenStreetMap contributors, OpenRailwayMap (CC-BY-SA)", offline = false,
            overlays = listOf("https://a.tiles.openrailwaymap.org/standard/{z}/{x}/{y}.png")),
        MapSource("s2", "Satellite (Sentinel-2)", "Uydu (Sentinel-2)", tiles = "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg",
            attribution = "Sentinel-2 cloudless by EOX IT Services GmbH (Contains modified Copernicus Sentinel data 2016)", maxZoom = 15, satellite = true),
        MapSource("esri", "Satellite photo only", "Sadece uydu fotoğrafı", tiles = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}?blankTile=false",
            attribution = "Esri, Maxar, Earthstar Geographics", offline = false, satellite = true),
        // the photo with the road names and borders over it (Esri's own reference layers, free like its photo)
        MapSource("hybrid", "Satellite", "Uydu", tiles = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}?blankTile=false",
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

    /** The light maps (White, Bright, Google, OpenStreetMap...): the AMOLED switch never paints these black. */
    fun light(id: String) = id in setOf("game", "story", "positron", "bright", "g_road", "osm", "mb_streets", "yandex", "opnv", "orm")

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
            if (con.responseCode !in 200..299) {
                // Google's own reason, short: most often the key's project has not turned on the "Map Tiles API"
                val why = runCatching { JSONObject(con.errorStream.bufferedReader().use { it.readText() }).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                googleWhy = when {
                    why.contains("Map Tiles API", true) || why.contains("not been used", true) || why.contains("disabled", true) ->
                        com.umutk.pulse.tr("turn on \"Map Tiles API\" for this key in Google Cloud", "bu anahtar için Google Cloud'da \"Map Tiles API\"yi aç")
                    why.contains("billing", true) -> com.umutk.pulse.tr("the key's project needs billing turned on", "anahtarın projesinde faturalandırma açık olmalı")
                    why.contains("API key not valid", true) || why.contains("invalid", true) -> com.umutk.pulse.tr("the key is not valid", "anahtar geçersiz")
                    else -> why.take(90)
                }
                error("HTTP ${con.responseCode}")
            }
            googleWhy = ""
            val o = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            val session = o.getString("session")
            val until = (o.optString("expiry").toLongOrNull()?.times(1000) ?: (System.currentTimeMillis() + 86_400_000L)) - 3_600_000L
            val url = "https://tile.googleapis.com/v1/2dtiles/{z}/{x}/{y}?session=$session&key=$key"
            gSessions[kind + key] = url to until
            url
        }.getOrNull()
    }
    /** Why Google's map could not be opened the last time ("" when it opened or there is no reason). */
    @Volatile var googleWhy: String = ""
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
        val dir = File(com.umutk.pulse.BigFiles.dir(c, "maps"), "styles").apply { mkdirs() }
        val f = File(dir, "${s.id}${if (amoled) "_k" else ""}.json")
        val tiles = resolved[s.id] ?: s.tiles
        // a photo map is asked one zoom level deeper than its size on screen (128 px tiles): every pixel of the photo stays sharp on a
        // high-density phone instead of being stretched three times
        val sharp = s.satellite && s.maxZoom >= 18 && s.needs != "google"   // Google's tiles already come at twice the size
        val sources = JSONObject().put("r", JSONObject().put("type", "raster").put("tiles", JSONArray().put(tiles))
            .put("tileSize", if (sharp) 128 else 256).put("maxzoom", s.maxZoom).put("attribution", s.attribution))
        val layers = JSONArray()
            .put(JSONObject().put("id", "bg").put("type", "background").put("paint", JSONObject().put("background-color", if (amoled) "#000000" else "#e8e8e8")))
            .put(JSONObject().put("id", "r").put("type", "raster").put("source", "r")
                .put("paint", JSONObject().put("raster-brightness-max", if (amoled && !s.satellite) 0.55 else 1.0)))
        if (s.id == "hybrid") {
            // the names over the photo are drawn, not pictures: crisp at every zoom and at a readable size (OpenFreeMap's vector data, the
            // same as the other maps): thin road lines, road names, district, town and city names, Turkish names first
            sources.put("v", JSONObject().put("type", "vector").put("url", "https://tiles.openfreemap.org/planet"))
            val name = JSONArray("[\"coalesce\",[\"get\",\"name:tr\"],[\"get\",\"name\"]]")
            fun halo(o: JSONObject) = o.put("text-color", "#FFFFFF").put("text-halo-color", "rgba(0,0,0,0.85)").put("text-halo-width", 1.6)
            layers.put(JSONObject().put("id", "hy-roads").put("type", "line").put("source", "v").put("source-layer", "transportation").put("minzoom", 10)
                .put("filter", JSONArray("[\"in\",[\"get\",\"class\"],[\"literal\",[\"motorway\",\"trunk\",\"primary\",\"secondary\",\"tertiary\",\"minor\",\"street\"]]]"))
                .put("paint", JSONObject().put("line-color", "rgba(255,255,255,0.55)")
                    .put("line-width", JSONArray("[\"interpolate\",[\"linear\"],[\"zoom\"],10,0.4,14,1,18,2.4]"))))
            layers.put(JSONObject().put("id", "hy-road-names").put("type", "symbol").put("source", "v").put("source-layer", "transportation_name").put("minzoom", 13)
                .put("layout", JSONObject().put("text-field", name).put("symbol-placement", "line").put("text-font", JSONArray().put("Noto Sans Bold"))
                    .put("text-size", JSONArray("[\"interpolate\",[\"linear\"],[\"zoom\"],13,11,18,15]")))
                .put("paint", halo(JSONObject())))
            layers.put(JSONObject().put("id", "hy-places").put("type", "symbol").put("source", "v").put("source-layer", "place")
                .put("layout", JSONObject().put("text-field", name).put("text-font", JSONArray().put("Noto Sans Bold"))
                    .put("text-size", JSONArray("[\"match\",[\"get\",\"class\"],\"city\",17,\"town\",15,13]")))
                .put("paint", halo(JSONObject())))
            layers.put(JSONObject().put("id", "hy-pois").put("type", "symbol").put("source", "v").put("source-layer", "poi").put("minzoom", 16)
                .put("layout", JSONObject().put("text-field", name).put("text-font", JSONArray().put("Noto Sans Regular")).put("text-size", 12).put("text-optional", true))
                .put("paint", halo(JSONObject()).put("text-color", "#FFE8A3")))
        } else s.overlays.forEachIndexed { i, u ->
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
                    l.setProperties(PropertyFactory.fillColor("#000000"))
                l is org.maplibre.android.style.layers.FillLayer && id.contains("building") -> l.setProperties(PropertyFactory.fillColor("#17171B"))
                // squares, pedestrian areas, airports and the rest of the ground: black, not the dark style's grey
                l is org.maplibre.android.style.layers.FillLayer && !id.startsWith("pulse-") -> l.setProperties(PropertyFactory.fillColor("#000000"))
            }
        }
        squares(style, amoled || night, amoled)
        // the style's own 3D layer is replaced by Pulse's, so the colour follows the night and AMOLED switches
        style.layers.filter { it is FillExtrusionLayer }.forEach { style.removeLayer(it) }
        if (!threeD) return
        // a raster base (satellite / OpenStreetMap) has no buildings of its own: borrow OpenFreeMap's vector buildings over the photo
        val overRaster = vectorSourceId(style) == null
        val src = ensureVectorSource(style)
        val h = Expression.coalesce(Expression.toNumber(Expression.get("render_height")), Expression.literal(5))
        val base = Expression.coalesce(Expression.toNumber(Expression.get("render_min_height")), Expression.literal(0))
        val dark = night || amoled
        // 150 kinds of building: fifteen wall colours (plaster, ochre, brick, pastel, stone...) times ten fronts (a house with shutters,
        // a shop front, an Ottoman timber house, brick with arched windows, balconies, a flat block, a panel block, a baroque front,
        // an office with ribbon windows, a glass tower). The building's id picks its colour and, within its height band, its front,
        // so no two neighbours need look alike. At night the walls stay readable and the windows glow in different lights.
        val id = Expression.coalesce(Expression.toNumber(Expression.id()), Expression.floor(Expression.product(h, Expression.literal(7.3))))
        val wallIx = Expression.mod(Expression.floor(id), Expression.literal(WALLS.size))
        val q = Expression.mod(Expression.floor(Expression.division(id, Expression.literal(WALLS.size))), Expression.literal(60))
        fun pickOf(vararg k: Int) = Expression.match(Expression.mod(q, Expression.literal(k.size)), Expression.literal(k[0]),
            *((1 until k.size).map { Expression.stop(it, k[it]) }.toTypedArray()))
        val front = Expression.step(h, pickOf(0, 1, 2, 3, 7, 0, 2),
            Expression.stop(8, pickOf(3, 4, 5, 7, 2)),
            Expression.stop(14, pickOf(4, 5, 6, 7)),
            Expression.stop(26, pickOf(5, 6, 8)),
            Expression.stop(55, pickOf(8, 9)))
        val sfx = if (dark) "_n" else ""
        val pattern = Expression.concat(Expression.literal("pv"), Expression.toString(wallIx), Expression.literal("_"), Expression.toString(front), Expression.literal(sfx))
        // the windows glow only with the city's lights on: a black ground alone keeps the dark walls with dark panes (they all stayed yellow)
        if (facades) for (w in WALLS.indices) for (f in 0 until FRONTS) { val n = "pv${w}_$f$sfx"; if (style.getImage(n) == null) style.addImage(n, wallPicture(w, f, dark, night)) }
        // with the textures off: the same fifteen colours, plain
        val colour = wallColours(wallIx, dark)
        val layer = FillExtrusionLayer("pulse-3d", src).withSourceLayer("building").withProperties(
            if (facades) PropertyFactory.fillExtrusionPattern(pattern) else PropertyFactory.fillExtrusionColor(colour),
            PropertyFactory.fillExtrusionHeight(h),
            PropertyFactory.fillExtrusionBase(base),
            // a touch see-through over a satellite photo so its roofs still read; solid over the drawn styles
            PropertyFactory.fillExtrusionOpacity(if (overRaster) 0.80f else 1f),
            PropertyFactory.fillExtrusionVerticalGradient(true),
            PropertyFactory.visibility(org.maplibre.android.style.layers.Property.NONE),
        )
        layer.minZoom = 14.4f   // farther out the data glues a whole quarter into one block
        // under the labels, so names stay readable over the buildings
        val firstLabel = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
        if (firstLabel != null) style.addLayerBelow(layer, firstLabel) else style.addLayer(layer)
        // every building gets a roof slab of its own colour (a pattern would put windows on the roof): ten tones per height band,
        // terracotta tiles, slate, lead, copper green, tar and gravel; at night lit by the moon, not black
        val pickRoof = Expression.mod(Expression.floor(Expression.division(id, Expression.literal(7))), Expression.literal(10))
        fun roofs(vararg cols: Int) = Expression.match(pickRoof, Expression.color(cols[0]), *((1 until cols.size).map { Expression.stop(it, Expression.color(cols[it])) }.toTypedArray()))
        fun dim(c: Int) = if (!dark) c else android.graphics.Color.rgb((android.graphics.Color.red(c) * .5).toInt(), (android.graphics.Color.green(c) * .5).toInt(), (android.graphics.Color.blue(c) * .5).toInt())
        val roof = Expression.step(h,
            roofs(*intArrayOf(0xFFC0583C.toInt(), 0xFFB5543A.toInt(), 0xFF9E4A33.toInt(), 0xFFC9774F.toInt(), 0xFF8E9298.toInt(), 0xFF7E93A6.toInt(), 0xFF6E8F7A.toInt(), 0xFFA9774B.toInt(), 0xFF9B4A52.toInt(), 0xFFB86B45.toInt()).map(::dim).toIntArray()),
            Expression.stop(14, roofs(*intArrayOf(0xFF9A9B9F.toInt(), 0xFF8E8F94.toInt(), 0xFF8794A0.toInt(), 0xFFA88E6E.toInt(), 0xFF849088.toInt(), 0xFFA45A3F.toInt(), 0xFF8A6F7C.toInt(), 0xFF6F8F78.toInt(), 0xFF7480A8.toInt(), 0xFFB89A58.toInt()).map(::dim).toIntArray())),
            Expression.stop(55, Expression.color(dim(0xFF86888E.toInt()))))
        val top = FillExtrusionLayer("pulse-3d-roof", src).withSourceLayer("building").withProperties(
            PropertyFactory.fillExtrusionColor(roof),
            // each building's slab at a height of its own (a few cm apart): two touching or overlapping buildings had slabs at the same
            // height that flickered through each other (Topkapı's wings)
            PropertyFactory.fillExtrusionBase(Expression.sum(h, Expression.literal(0.02), Expression.product(Expression.mod(Expression.floor(id), Expression.literal(9)), Expression.literal(0.03)))),
            PropertyFactory.fillExtrusionHeight(Expression.sum(h, Expression.literal(0.4), Expression.product(Expression.mod(Expression.floor(id), Expression.literal(9)), Expression.literal(0.03)))),
            PropertyFactory.fillExtrusionOpacity(0.97f),
            PropertyFactory.visibility(org.maplibre.android.style.layers.Property.NONE))
        top.minZoom = 14.4f
        if (firstLabel != null) style.addLayerBelow(top, firstLabel) else style.addLayer(top)
    }

    /** Squares and pedestrian streets: a plain paving instead of the styles' black and white pattern, which flickers when the map is tilted. */
    private fun squares(style: Style, dark: Boolean, black: Boolean = false) {
        style.layers.filterIsInstance<org.maplibre.android.style.layers.FillLayer>().filter { it.id.contains("area_pattern") || it.id.contains("pedestrian") }.forEach { l ->
            runCatching {
                val n = org.maplibre.android.style.layers.FillLayer(l.id + "-plain", l.sourceId).withSourceLayer(l.sourceLayer)
                    .withProperties(PropertyFactory.fillColor(if (black) "#000000" else if (dark) "#1E2025" else "#E6E0D6"), PropertyFactory.fillAntialias(true))
                l.filter?.let { n.setFilter(it) }; n.minZoom = l.minZoom; n.maxZoom = l.maxZoom
                style.addLayerAbove(n, l.id); style.removeLayer(l)
            }
        }
    }

    /** The map's own building boxes: only for places whose data Pulse cannot read itself (no network, nothing kept). */
    fun boxes(style: Style, on: Boolean) {
        val v = PropertyFactory.visibility(if (on) org.maplibre.android.style.layers.Property.VISIBLE else org.maplibre.android.style.layers.Property.NONE)
        listOf("pulse-3d", "pulse-3d-roof").forEach { style.getLayer(it)?.setProperties(v) }
    }

    /** The plain wall colour for a wall number, by day or in the dark. */
    fun wallColours(ix: Expression, dark: Boolean): Expression = Expression.match(ix, Expression.color(wallColour(0, dark)), *((1 until WALLS.size).map { Expression.stop(it, Expression.color(wallColour(it, dark))) }.toTypedArray()))

    /** The painted wall colour nearest to [c]; the two nearest take turns, so a street of one model still has two tones. */
    internal fun nearWall(c: Int, seed: Int): Int { fun d(w: Int): Int { val a = WALLS[w]; val r = (a shr 16 and 255) - (c shr 16 and 255); val g = (a shr 8 and 255) - (c shr 8 and 255); val b = (a and 255) - (c and 255); return 3 * r * r + 4 * g * g + 2 * b * b }
        var one = 0; var two = 1; if (d(1) < d(0)) { one = 1; two = 0 }; for (i in 2 until WALLS.size) { if (d(i) < d(one)) { two = one; one = i } else if (d(i) < d(two)) two = i }; return if (seed / 11 % 3 == 0) two else one }

    private const val FRONTS = 10
    private val WALLS = intArrayOf(0xFFE8DCC4.toInt(), 0xFFD9A65A.toInt(), 0xFFC9774F.toInt(), 0xFFA85A43.toInt(), 0xFFE3B5A4.toInt(),
        0xFFB9D3B8.toInt(), 0xFFA9C3D9.toInt(), 0xFFC4B6D6.toInt(), 0xFFE9CF7A.toInt(), 0xFFBDB8AE.toInt(),
        0xFFF1EEE7.toInt(), 0xFFD6C29A.toInt(), 0xFFA3A57A.toInt(), 0xFF7FA9A2.toInt(), 0xFF8C9BB0.toInt())
    /** A wall colour by day, or the same colour in the dark (dimmed, still telling one building from the next). */
    private fun wallColour(w: Int, dark: Boolean): Int = if (dark) WALLS_NIGHT[w] else full(WALLS[w])
    private fun full(c: Int): Int {
        val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val m = (r + g + b) / 3f
        val k = { v: Int -> (m + (v - m) * 1.2f).toInt().coerceIn(0, 255) }
        return android.graphics.Color.rgb(k(r), k(g), k(b))
    }
    // the walls in the dark: each its own hue (ochre, brick, teal, olive, plum, navy...), so a street at night is not one grey;
    // the pastels of the day would all dim to the same grey
    private val WALLS_NIGHT = intArrayOf(0xFF6B5D48.toInt(), 0xFF7A5A2C.toInt(), 0xFF6E3E2C.toInt(), 0xFF5C2E26.toInt(), 0xFF6E4A52.toInt(),
        0xFF3E5A40.toInt(), 0xFF34506A.toInt(), 0xFF54456E.toInt(), 0xFF7A6A2E.toInt(), 0xFF55524C.toInt(),
        0xFF6A6860.toInt(), 0xFF6E5E3E.toInt(), 0xFF4E5A32.toInt(), 0xFF2E5E58.toInt(), 0xFF3E4A62.toInt())
    private fun shade(c: Int, k: Float) = android.graphics.Color.rgb((android.graphics.Color.red(c) * k).toInt().coerceIn(0, 255),
        (android.graphics.Color.green(c) * k).toInt().coerceIn(0, 255), (android.graphics.Color.blue(c) * k).toInt().coerceIn(0, 255))

    /** One wall picture (64 px, repeated over the building): wall [w] with front [f]; lit windows at night. */
    private fun wallPicture(w: Int, f: Int, dark: Boolean, lit: Boolean = dark): android.graphics.Bitmap {
        val n = 64; val b = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(); val rnd = java.util.Random((w * 31 + f).toLong())
        val wall = wallColour(w, dark)
        val lamps = intArrayOf(0xFFFFD27A.toInt(), 0xFFFFF1C9.toInt(), 0xFFFFB7C8.toInt(), 0xFFB8F0C8.toInt(), 0xFFFFA45C.toInt(), 0xFF9EC8FF.toInt(), 0xFFF6F08A.toInt(), 0xFFFFC9A0.toInt())
        val lamp = lamps[(w + f * 3) % lamps.size]
        val glass = if (dark) 0xFF141A24.toInt() else 0xFF4F6B85.toInt()
        fun win() = if (!dark || !lit) glass else rnd.nextFloat().let { if (it < .32f) lamp else if (it < .4f) 0xFFBFD8FF.toInt() else 0xFF141A24.toInt() }
        val trim = if (dark) shade(wall, 1.5f) else shade(wall, 1.12f).let { if (w == 10) 0xFFFFFFFF.toInt() else it }
        val line = shade(wall, if (dark) 0.7f else 0.82f)
        fun r(x: Float, y: Float, x2: Float, y2: Float, col: Int) { p.color = col; c.drawRect(x, y, x2, y2, p) }
        c.drawColor(wall)
        when (f) {
            0 -> for (y in listOf(10, 42)) for (x in listOf(10, 38)) {   // a house: windows with shutters
                r(x.toFloat(), y.toFloat(), x + 14f, y + 16f, win())
                val sh = if (dark) 0xFF2E3A2E.toInt() else listOf(0xFF5E8A5A.toInt(), 0xFF3F6A8A.toInt(), 0xFF8A4B3C.toInt())[w % 3]
                r(x - 4f, y.toFloat(), x.toFloat(), y + 16f, sh); r(x + 14f, y.toFloat(), x + 18f, y + 16f, sh)
            }
            1 -> {   // a shop: a big lit window and an awning below, two windows above
                r(4f, 38f, 60f, 62f, if (dark && lit) lamp else if (dark) glass else 0xFF8FB3CF.toInt())
                for (x in 4 until 60 step 8) r(x.toFloat(), 34f, x + 4f, 38f, if (dark) 0xFF7A2A2A.toInt() else 0xFFD8473B.toInt())
                for (x in 4 until 60 step 8) r(x + 4f, 34f, x + 8f, 38f, if (dark) 0xFFBBBBBB.toInt() else 0xFFFFFFFF.toInt())
                for (x in listOf(10, 38)) r(x.toFloat(), 8f, x + 16f, 24f, win())
            }
            2 -> {   // an Ottoman timber house: planks and tall narrow windows with frames
                for (y in 0 until n step 5) r(0f, y + 4f, n.toFloat(), y + 5f, line)
                for (y in listOf(8, 40)) for (x in listOf(8, 26, 44)) { r(x - 1f, y - 1f, x + 11f, y + 19f, trim); r(x.toFloat(), y.toFloat(), x + 10f, y + 18f, win()) }
            }
            3 -> {   // brick with arched windows
                val brick = shade(wall, 0.85f)
                for (y in 0 until n step 6) { r(0f, y.toFloat(), n.toFloat(), y + 1f, brick); for (x in (if (y / 6 % 2 == 0) 0 else 6) until n step 12) r(x.toFloat(), y.toFloat(), x + 1f, y + 6f, brick) }
                p.isAntiAlias = true
                for (y in listOf(12, 44)) for (x in listOf(12, 40)) { val col = win(); r(x.toFloat(), y.toFloat(), x + 12f, y + 14f, col); p.color = col; c.drawCircle(x + 6f, y.toFloat(), 6f, p) }
                p.isAntiAlias = false
            }
            4 -> {   // plastered block with balconies and railings
                for (y in listOf(6, 38)) for (x in listOf(6, 36)) {
                    r(x.toFloat(), y.toFloat(), x + 20f, y + 20f, win())
                    r(x - 2f, y + 20f, x + 22f, y + 23f, trim)
                    for (k in 0..5) r(x - 2f + k * 4.6f, y + 14f, x - 1f + k * 4.6f, y + 20f, line)
                }
            }
            5 -> for (y in 0 until n step 16) for (x in 0 until n step 16) {   // a flat block: a grid of windows, every other one with a balcony
                r(x + 3f, y + 3f, x + 12f, y + 11f, win())
                if ((x / 16 + y / 16) % 2 == 0) r(x + 1f, y + 11f, x + 14f, y + 13f, trim)
            }
            6 -> {   // a panel block: slab joints and small square windows
                for (y in 0 until n step 16) r(0f, y + 15f, n.toFloat(), y + 16f, line)
                for (x in 0 until n step 32) r(x + 31f, 0f, x + 32f, n.toFloat(), line)
                for (y in 0 until n step 16) for (x in 0 until n step 16) r(x + 4f, y + 4f, x + 11f, y + 10f, win())
            }
            7 -> {   // a baroque front: pilasters, tall windows with pediments and a cornice line
                r(0f, 0f, 3f, n.toFloat(), trim); r(32f, 0f, 35f, n.toFloat(), trim)
                r(0f, 30f, n.toFloat(), 33f, trim)
                for (y in listOf(6, 38)) for (x in listOf(10, 42)) {
                    r(x - 2f, y - 3f, x + 14f, y.toFloat(), trim)
                    r(x.toFloat(), y.toFloat(), x + 12f, y + 20f, win())
                    r(x + 5.5f, y.toFloat(), x + 6.5f, y + 20f, trim)
                }
            }
            8 -> for (y in 0 until n step 12) {   // an office: ribbon windows between floor slabs
                r(0f, y + 3f, n.toFloat(), y + 10f, if (dark) (if (lit && rnd.nextFloat() < .45f) lamp else 0xFF141A24.toInt()) else 0xFF6F8FAD.toInt())
                for (x in 0 until n step 16) r(x.toFloat(), y + 3f, x + 1f, y + 10f, line)
            }
            else -> {   // a glass tower tinted by its colour, mullions, a sky glint
                r(0f, 0f, n.toFloat(), n.toFloat(), if (dark) shade(glass, 1f) else shade(wall, .7f))
                for (x in 0..n step 16) r(x.toFloat(), 0f, x + 1f, n.toFloat(), line)
                for (y in 0..n step 8) r(0f, y.toFloat(), n.toFloat(), y + 1f, line)
                if (dark && lit) { for (y in 0 until n step 8) for (x in 0 until n step 16) if (rnd.nextFloat() < .2f) r(x + 2f, y + 2f, x + 14f, y + 6f, lamp) }
                else r(4f, 4f, 20f, 60f, 0x33FFFFFF)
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
            // one point of that picture is over a kilometre of ground: close up a single one covered the whole screen, and the map stood under a flat
            // blue veil (drizzle) or a yellow one (heavy rain). So the radar is for the wide view: it thins out past the district and is gone in the
            // streets (there MapSky's own rain and snow fall), and it lies under the names at every zoom.
            val radar = org.maplibre.android.style.layers.RasterLayer("pulse-weather", "pulse-weather").withProperties(
                PropertyFactory.rasterOpacity(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(8, .6f), Expression.stop(10, .4f), Expression.stop(12, 0f))),
                PropertyFactory.rasterFadeDuration(0f)).apply { maxZoom = 12f }
            val label = style.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id
            if (label != null) style.addLayerBelow(radar, label) else style.addLayer(radar)
        }
    }
}
