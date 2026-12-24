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
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY, options(17)))
        if (s.getSource(WALLS) == null) s.addSource(GeoJsonSource(WALLS, EMPTY, options(16)))
        if (s.getLayer(SRC) == null) put(layer(SRC).withProperties(PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c")))))
        if (s.getLayer(WALLS) == null) put(layer(WALLS))
    }
    /** The city stands from this zoom on; farther out one looks at the plain map. */
    const val FROM = 14.4f

    private var empty: Style? = null

    fun clear(s: Style) {
        MapSources.boxes(s, false)
        if (empty === s) return
        empty = s
        listOf(SRC, WALLS).forEach { (s.getSource(it) as? GeoJsonSource)?.setGeoJson(EMPTY) }
    }

    /** How far the city is drawn round the middle of the view, in metres. */
    private fun small(ctx: Context) = (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).let { it.isLowRamDevice || it.memoryClass < 192 }

    /** One city at a time: a quick drag across a town started the next one while the last was still being built, and both stood in memory. */
    internal val turn = kotlinx.coroutines.sync.Mutex()

    /** The map's data round the view, the same at every zoom; null without a network where nothing is kept yet. */
    internal suspend fun city(ctx: Context, at: LatLng): CityTiles.City? = withContext(Dispatchers.IO) {
        runCatching { CityTiles.around(java.io.File(ctx.cacheDir, "city14"), at.latitude, at.longitude, if (small(ctx)) 700.0 else 1500.0) }.getOrNull()
    }

    /** Every polygon of a building shape as its rings. */
    internal fun polygons(f: Feature): List<List<List<Point>>> = when (val g = f.geometry()) {
        is Polygon -> listOf(g.coordinates()); is MultiPolygon -> g.coordinates(); else -> emptyList()
    }
    internal fun metres(f: Feature, key: String, or: Double): Double = runCatching { f.getNumberProperty(key)?.toDouble() }.getOrNull()?.takeIf { !it.isNaN() } ?: or

    internal suspend fun update(s: Style, ctx: Context, at: LatLng, night: Boolean, city: CityTiles.City, lit: Boolean = night) {
        val small = small(ctx)
        val sfx = if (night) "_n" else ""
        val pictures = s.getImage("pv0_0$sfx") != null
        val holy = MapRoofs.sacred
        val plan = withContext(Dispatchers.Default) {
            Map3d.loadStock(ctx)
            val c = CityPlan(at.longitude, at.latitude, night, pictures, lit)
            val stand = MapMarks.middles(at).map { c.xOf(it[0]) to c.yOf(it[1]) }
            c.read(city.buildings, if (small) 700.0 else 1500.0, if (small) 1100 else 4200, gone = { b -> MapMarks.covered(c.lonOf(b.cx), c.latOf(b.cy)) || stand.any { b.has(it.first, it.second) } }, holy = (holy.filter { h -> StreetMarks.near(h[1], h[0], 5.0).isEmpty() } + MapMarks.taken(at)).map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), it[2]) })
            val roads = CityRoads.lines(city).map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), c.xOf(it[2]), c.yOf(it[3]), it[4]) }
            val people = Map3d.of("person") + Map3d.stockOf("person")
            val cars = Map3d.of("car") + Map3d.stockOf("car")
            val budget = if (small) 4000 else 13000
            // parked cars are rare; street trees stand in most of the other places
            c.parked(roads.filter { kotlin.math.hypot(it[0], it[1]) < 420 }, cars, if (Map3d.enabled["car"] != false) (Map3d.density["car"] ?: 45) * 6 / 100 else 0, if (small) 3 else 8, if (small) 2 else 6, if (small) 110 else 320)
            c.bigRoofs(people, cars, budget / 3)
            c.place(Map3d.stock, { Map3d.of(it) }, { Map3d.density[it] ?: 85 }, roads, budget)
            c.plain(WALL_COLOURS, WALL_FRONTS)
            c.mainJson() to c.wallsJson()
        }
        val walls = s.getLayer(WALLS) as? FillExtrusionLayer ?: return
        // the pictures of the walls, or their plain colours when the textures are off
        if (pictures) walls.setProperties(PropertyFactory.fillExtrusionPattern(Expression.get("p")))
        else walls.setProperties(PropertyFactory.fillExtrusionColor(MapSources.wallColours(Expression.toNumber(Expression.get("w")), night)))
        empty = null
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(plan.first)
        (s.getSource(WALLS) as? GeoJsonSource)?.setGeoJson(plan.second)
        MapSources.boxes(s, false)
    }
}
