package com.umutk.pulse.extras.maps

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.MultiPolygon
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

/**
 * The 3D city close up: every building round the middle of the view drawn by Pulse from [CityPlan] (its own and the person's 3D models,
 * the big roofs, parked cars), in place of the map's plain boxes; rebuilt when the camera stops.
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
            PropertyFactory.fillExtrusionOpacity(1f))
        // under the names on the map
        fun put(l: FillExtrusionLayer) = when { s.getLayer("pulse-3d-roof") != null -> s.addLayerAbove(l, "pulse-3d-roof"); else -> s.addLayer(l) }
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getSource(WALLS) == null) s.addSource(GeoJsonSource(WALLS, EMPTY))
        if (s.getLayer(SRC) == null) put(layer(SRC).withProperties(PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c")))))
        if (s.getLayer(WALLS) == null) put(layer(WALLS))
    }

    private var flat: Style? = null
    private var empty: Style? = null
    private fun boxes(s: Style, on: Boolean) { if (on == (flat === s)) { MapSources.boxes(s, on); flat = if (on) null else s } }

    fun clear(s: Style) {
        boxes(s, true)
        if (empty === s) return
        empty = s
        listOf(SRC, WALLS).forEach { (s.getSource(it) as? GeoJsonSource)?.setGeoJson(EMPTY) }
    }

    /** Every polygon of a building shape as its rings. */
    internal fun polygons(f: Feature): List<List<List<Point>>> = when (val g = f.geometry()) {
        is Polygon -> listOf(g.coordinates()); is MultiPolygon -> g.coordinates(); else -> emptyList()
    }
    internal fun metres(f: Feature, key: String, or: Double): Double = runCatching { f.getNumberProperty(key)?.toDouble() }.getOrNull()?.takeIf { !it.isNaN() } ?: or

    suspend fun update(s: Style, ctx: Context, at: LatLng, night: Boolean) {
        val vs = s.sources.firstOrNull { it is VectorSource } as? VectorSource ?: return
        val feats = runCatching { vs.querySourceFeatures(arrayOf("building"), null) }.getOrDefault(emptyList())
        if (feats.isEmpty()) { clear(s); return }
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val small = am.isLowRamDevice || am.memoryClass < 192
        val sfx = if (night) "_n" else ""
        val pictures = s.getImage("pv0_0$sfx") != null
        val walks = MapProps.lastWalks; val holy = MapRoofs.sacred
        val plan = withContext(Dispatchers.Default) {
            Map3d.loadStock(ctx)
            val reach = if (small) 450.0 else 900.0
            val la = reach / 110540.0; val lo = la / kotlin.math.cos(Math.toRadians(at.latitude))
            val raw = ArrayList<RawBuilding>()
            for (f in feats) {
                val h = metres(f, "render_height", 5.0); val b = metres(f, "render_min_height", 0.0)
                val hide = runCatching { f.getBooleanProperty("hide_3d") }.getOrNull() == true
                for (p in polygons(f)) {
                    val o = p.firstOrNull() ?: continue; val c = o.firstOrNull() ?: continue
                    if (kotlin.math.abs(c.latitude() - at.latitude) > la || kotlin.math.abs(c.longitude() - at.longitude) > lo) continue
                    fun flat(r: List<Point>) = DoubleArray(r.size * 2) { if (it % 2 == 0) r[it / 2].longitude() else r[it / 2].latitude() }
                    raw += RawBuilding(flat(o), p.drop(1).map { flat(it) }, h, b, hide)
                }
            }
            val c = CityPlan(at.longitude, at.latitude, night, pictures)
            c.read(raw, reach, if (small) 900 else 3200, holy.map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), it[2]) })
            val roads = walks.map { doubleArrayOf(c.xOf(it[0]), c.yOf(it[1]), c.xOf(it[2]), c.yOf(it[3]), it[4]) }
            val people = Map3d.of("person") + Map3d.stockOf("person")
            val cars = Map3d.of("car") + Map3d.stockOf("car")
            val budget = if (small) 4000 else 13000
            if (Map3d.enabled["car"] != false) c.parked(roads, cars, (Map3d.density["car"] ?: 45) * 6 / 10, if (small) 24 else 70, if (small) 4 else 14)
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
        // the plain boxes go once the new city is on the screen
        delay(500)
        boxes(s, false)
    }
}
