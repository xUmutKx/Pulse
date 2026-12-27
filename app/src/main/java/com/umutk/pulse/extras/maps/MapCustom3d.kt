package com.umutk.pulse.extras.maps

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

/**
 * The 3D city close up: every building round the middle of the view drawn by Pulse from [CityPlan] (its own and the person's 3D models,
 * the big roofs, parked cars), in place of the map's plain boxes. It stands the same at every zoom and is rebuilt only when the view has moved on.
 */
object MapCustom3d {
    private const val SRC = "pulse-custom3d"
    private const val WALLS = "pulse-city-walls"
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    private const val SHADE = "pulse-city-shade"
    /** How many wall colours and fronts [MapSources] paints. */
    private const val WALL_COLOURS = 15
    private const val WALL_FRONTS = 10

    fun install(s: Style) {
        fun layer(id: String) = FillExtrusionLayer(id, id).withProperties(
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))),
            PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = FROM }
        // under the names on the map
        fun put(l: FillExtrusionLayer) = when { s.getLayer("pulse-3d-roof") != null -> s.addLayerAbove(l, "pulse-3d-roof"); else -> s.addLayer(l) }
        // cut once at a fixed level and never thinned out: the shapes are not made anew (or simplified) at every zoom step
        fun options(z: Int) = GeoJsonOptions().withMaxZoom(z).withTolerance(0f).withBuffer(16)
        // the shadows lie on the ground, under everything that stands
        fun low(l: org.maplibre.android.style.layers.Layer) { val under = s.getLayer("pulse-3d")?.id ?: s.layers.firstOrNull { it is org.maplibre.android.style.layers.SymbolLayer }?.id; if (under != null) s.addLayerBelow(l, under) else s.addLayer(l) }
        if (s.getSource(SHADE) == null) s.addSource(GeoJsonSource(SHADE, EMPTY, options(16)))
        // thin slabs, not plain areas: where two shadows meet the ground gets no darker
        if (s.getLayer(SHADE) == null) low(FillExtrusionLayer(SHADE, SHADE).withProperties(PropertyFactory.fillExtrusionColor(0xFF141C30.toInt()), PropertyFactory.fillExtrusionHeight(.08f), PropertyFactory.fillExtrusionBase(0f), PropertyFactory.fillExtrusionOpacity(.30f), PropertyFactory.fillExtrusionVerticalGradient(false)).apply { minZoom = 15f })
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY, options(17)))
        if (s.getSource(WALLS) == null) s.addSource(GeoJsonSource(WALLS, EMPTY, options(16)))
        if (s.getLayer(SRC) == null) put(layer(SRC).withProperties(PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c")))))
        if (s.getLayer(WALLS) == null) put(layer(WALLS))
    }
    /** The city stands from this zoom on; farther out one looks at the plain map. */
    const val FROM = 14.4f

    private var empty: Style? = null
    private var dressed: Any? = null; private var dressedAs = ""

    fun clear(s: Style) {
        MapSources.boxes(s, false)
        if (empty === s) return
        empty = s
        listOf(SRC, WALLS, SHADE).forEach { (s.getSource(it) as? GeoJsonSource)?.setGeoJson(EMPTY) }
    }

    /** How far the city is drawn round the middle of the view, in metres. */
    private fun small(ctx: Context) = (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).let { it.isLowRamDevice || it.memoryClass < 192 }

    /** Whether the old houses get their stone fronts and the churches their brick (see [MapHeritage]), as chosen in the map's settings. */
    internal fun detailed(ctx: Context) = ctx.getSharedPreferences("maps", Context.MODE_PRIVATE).getBoolean("old_houses", true)
    internal fun detailed(ctx: Context, on: Boolean) { MapHeritage.on = on; ctx.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putBoolean("old_houses", on).apply() }

    /** One city at a time: a quick drag across a town started the next one while the last was still being built, and both stood in memory. */
    internal val turn = kotlinx.coroutines.sync.Mutex()

    /** The map's data round the view, the same at every zoom; null without a network where nothing is kept yet. */
    /** Begins to fetch the data of a place one is about to look at closely; nobody waits for it. */
    internal suspend fun ahead(ctx: Context, at: LatLng) { withContext(Dispatchers.IO) { runCatching { CityTiles.around(java.io.File(ctx.cacheDir, "city14"), at.latitude, at.longitude, 700.0, 1L) } } }

    internal suspend fun city(ctx: Context, at: LatLng, waitMs: Long = 30_000L): CityTiles.City? = withContext(Dispatchers.IO) {
        MapHeritage.on = detailed(ctx)
        runCatching { CityTiles.around(java.io.File(ctx.cacheDir, "city14"), at.latitude, at.longitude, if (small(ctx)) 700.0 else 1500.0, waitMs) }.getOrNull()
    }

    /** Every polygon of a building shape as its rings. */
    internal fun polygons(f: Feature): List<List<List<Point>>> = when (val g = f.geometry()) {
        is Polygon -> listOf(g.coordinates()); is MultiPolygon -> g.coordinates(); else -> emptyList()
    }
    internal fun metres(f: Feature, key: String, or: Double): Double = runCatching { f.getNumberProperty(key)?.toDouble() }.getOrNull()?.takeIf { !it.isNaN() } ?: or

    /** Where the sun stands now at a place, as east, north and up; by [night] a high moon. */
    private fun sun(at: LatLng, night: Boolean): SLight { val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        val h = if (night) 0f else ((c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f + at.longitude.toFloat() / 15f) + 24f) % 24f
        return SLight.of(h, c.get(java.util.Calendar.DAY_OF_YEAR), at.latitude.toFloat(), 0, 0f) }
    /** The light on all that stands on the map: from the sun's own side, whiter at noon and golden when it is low; pale and blue at night. */
    private fun light(s: Style, l: SLight, night: Boolean) = runCatching { val v = l.sol; val az = Math.toDegrees(kotlin.math.atan2(v[0], v[1]).toDouble()).toFloat().let { if (night) 210f else (it + 360f) % 360f }; val low = (1f - v[2] / .5f).coerceIn(0f, 1f)
        s.light?.apply { setAnchor(org.maplibre.android.style.layers.Property.ANCHOR_MAP); setPosition(org.maplibre.android.style.light.Position(1.4f, az, if (night) 35f else (90f - Math.toDegrees(kotlin.math.asin(v[2].coerceIn(-1f, 1f)).toDouble()).toFloat()).coerceIn(22f, 66f)))
            setColor(if (night) 0xFFC4D2FF.toInt() else android.graphics.Color.rgb(255, (250 - 34 * low).toInt(), (240 - 78 * low).toInt())); setIntensity(if (night) .38f else .62f) } }

    private fun oldies(ctx: Context) = java.io.File(ctx.cacheDir, "old_houses")
    /** Asks once for what is known of the old buildings round [at]; true when something came that the city does not show yet. */
    internal suspend fun learn(ctx: Context, at: LatLng): Boolean = withContext(Dispatchers.IO) { runCatching { MapHeritageData.fetch(oldies(ctx), at.latitude, at.longitude) }.getOrDefault(false) }

    internal suspend fun update(s: Style, ctx: Context, at: LatLng, night: Boolean, city: CityTiles.City, lit: Boolean = night, light: Boolean = false) {
        val small = small(ctx); val heritage = MapHeritage.on; if (small) MapHeritage.room = 1_500_000
        val sfx = if (night) "_n" else ""
        val pictures = s.getImage("pv0_0$sfx") != null
        val holy = MapRoofs.sacred; val sun = sun(at, lit); val reach = if (small) 300.0 else 480.0
        val plan = withContext(Dispatchers.Default) {
            Map3d.loadStock(ctx)
            val c = CityPlan(at.longitude, at.latitude, night, pictures, lit)
            val side = kotlin.math.hypot(sun.sol[0], sun.sol[1]).coerceAtLeast(1e-6f); if (sun.sol[2] > .02f) { c.sunX = (sun.sol[0] / side).toDouble(); c.sunY = (sun.sol[1] / side).toDouble() }
            val stand = MapMarks.middles(at).map { c.xOf(it[0]) to c.yOf(it[1]) }
            c.read(city.buildings, if (small) 700.0 else if (light) 1000.0 else 1500.0, if (small) 1100 else if (light) 2200 else 4200, gone = { b -> MapMarks.covered(c.lonOf(b.cx), c.latOf(b.cy)) || stand.any { b.has(it.first, it.second) } }, holy = (holy.filter { h -> StreetMarks.near(h[1], h[0], 5.0).isEmpty() } + MapMarks.taken(at)).map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), it[2], if (it.size > 3 && heritage) it[3] else 0.0) })
            if (heritage) {
                val walks = city.layer("transportation").filter { it.kind == 2 && it.text("subclass") == "pedestrian" }.flatMap { f -> f.parts.flatMap { q -> val l = q[0]; (0 until l.size / 2 - 1).map { i -> doubleArrayOf(c.xOf(l[i * 2]), c.yOf(l[i * 2 + 1]), c.xOf(l[i * 2 + 2]), c.yOf(l[i * 2 + 3])) } } }
                c.mark(walks, runCatching { MapHeritageData.kept(oldies(ctx), at.latitude, at.longitude) }.getOrDefault(emptyList()))
            }
            val roads = CityRoads.lines(city).map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), c.xOf(it[2]), c.yOf(it[3]), it[4]) }
            val people = Map3d.of("person") + Map3d.stockOf("person")
            val cars = Map3d.of("car") + Map3d.stockOf("car")
            val budget = if (small) 3200 else if (light) 2600 else if (heritage && c.all.any { it.old && it.dist < 300 }) 15000 else 8000
            // parked cars are rare; street trees stand in most of the other places
            c.parked(roads.filter { kotlin.math.hypot(it[0], it[1]) < 420 }, cars, if (Map3d.enabled["car"] != false) (Map3d.density["car"] ?: 45) * 6 / 100 else 0, if (small) 3 else 8, if (small) 2 else 6, if (small) 110 else 320)
            c.bigRoofs(people, cars, minOf(budget, 8000) / 3)
            c.place(Map3d.stock, { Map3d.of(it) }, { Map3d.density[it] ?: 85 }, roads, budget)
            c.plain(WALL_COLOURS, WALL_FRONTS)
            // the lower the sun, the longer the shadows, up to twice the height; none when it is down
            val up = sun.sol[2].toDouble(); val flat = side.toDouble(); val long = minOf(flat / maxOf(up, .05), 2.0)
            val shade = if (lit || light || up < .02) EMPTY else c.shades(-sun.sol[0] / flat * long, -sun.sol[1] / flat * long, reach)
            listOf(c.mainJson(), c.wallsJson(), shade)
        }
        val walls = s.getLayer(WALLS) as? FillExtrusionLayer ?: return
        // the pictures of the walls, or their plain colours when the textures are off
        // once for each style: setting them again makes every wall anew
        val dress = "$pictures$night"
        if (dressed !== walls || dressedAs != dress) { dressed = walls; dressedAs = dress
        if (pictures) walls.setProperties(PropertyFactory.fillExtrusionPattern(Expression.get("p")))
        else walls.setProperties(PropertyFactory.fillExtrusionColor(MapSources.wallColours(Expression.toNumber(Expression.get("w")), night))) }
        empty = null
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(plan[0])
        (s.getSource(WALLS) as? GeoJsonSource)?.setGeoJson(plan[1])
        (s.getSource(SHADE) as? GeoJsonSource)?.setGeoJson(plan[2])
        light(s, sun, lit)
        MapSources.boxes(s, false)
    }
}
