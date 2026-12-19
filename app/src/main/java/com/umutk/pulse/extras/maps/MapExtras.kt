package com.umutk.pulse.extras.maps

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Places the person keeps (a star on the place card): kept on the phone, shown on the map as gold dots, listed in the layers panel. */
object MapBookmarks {
    /** the lists, as in Google Maps: starred, favourites, want to go */
    val lists = listOf("star", "fav", "togo")
    fun listName(l: String) = when (l) { "fav" -> com.umutk.pulse.tr("Favourites", "Favoriler"); "togo" -> com.umutk.pulse.tr("Want to go", "Gidilecek yerler"); else -> com.umutk.pulse.tr("Starred", "Yıldızlı") }
    private class Kept(val p: Place, val l: String)
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private fun read(c: Context): List<Kept> = runCatching {
        val a = JSONArray(sp(c).getString("bookmarks", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { Kept(Place(it.optString("n"), it.optString("d"), it.getDouble("lat"), it.getDouble("lon")), it.optString("l", "star")) } }
    }.getOrDefault(emptyList())
    private fun write(c: Context, l: List<Kept>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("n", it.p.name).put("d", it.p.detail).put("lat", it.p.lat).put("lon", it.p.lon).put("l", it.l)) }
        sp(c).edit().putString("bookmarks", a.toString()).apply()
    }
    private fun same(a: Place, b: Place) = MapNav.meters(a.lat, a.lon, b.lat, b.lon) < 15
    /** every kept place once, whatever its lists */
    fun all(c: Context): List<Place> = read(c).map { it.p }.fold(ArrayList<Place>()) { acc, p -> if (acc.none { same(it, p) }) acc += p; acc }
    fun of(c: Context, l: String): List<Place> = read(c).filter { it.l == l }.map { it.p }
    fun has(c: Context, p: Place) = read(c).any { same(it.p, p) }
    fun inList(c: Context, p: Place, l: String) = read(c).any { it.l == l && same(it.p, p) }
    /** puts [p] in list [l], or takes it out; true when it is in the list now */
    fun toggle(c: Context, p: Place, l: String = "star"): Boolean {
        val k = read(c)
        return if (k.any { it.l == l && same(it.p, p) }) { write(c, k.filterNot { it.l == l && same(it.p, p) }); false } else { write(c, listOf(Kept(p, l)) + k); true }
    }
    fun remove(c: Context, p: Place, l: String? = null) = write(c, read(c).filterNot { (l == null || it.l == l) && same(it.p, p) })
    fun geoJson(c: Context): String {
        val f = JSONArray()
        all(c).forEach { f.put(MapNav.pointJson(it.lat, it.lon, JSONObject().put("name", it.name))) }
        return JSONObject().put("type", "FeatureCollection").put("features", f).toString()
    }
}

/** The last places the person opened from search: shown under the search box when it is empty, newest first, on the phone only. */
object MapRecents {
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    fun all(c: Context): List<Place> = runCatching {
        val a = JSONArray(sp(c).getString("recents", "[]"))
        (0 until a.length()).map { i -> a.getJSONObject(i).let { Place(it.optString("n"), it.optString("d"), it.getDouble("lat"), it.getDouble("lon")) } }
    }.getOrDefault(emptyList())
    /** Puts [p] at the top, drops a duplicate of the same spot, keeps the last 12. */
    fun add(c: Context, p: Place) {
        if (p.name.isBlank()) return
        val l = all(c).filterNot { MapNav.meters(it.lat, it.lon, p.lat, p.lon) < 15 }
        val a = JSONArray(); (listOf(p) + l).take(12).forEach { a.put(JSONObject().put("n", it.name).put("d", it.detail).put("lat", it.lat).put("lon", it.lon)) }
        sp(c).edit().putString("recents", a.toString()).apply()
    }
    fun clear(c: Context) = sp(c).edit().remove("recents").apply()
    /** One place off the list. */
    fun remove(c: Context, p: Place) {
        val l = all(c).filterNot { MapNav.meters(it.lat, it.lon, p.lat, p.lon) < 15 }
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("n", it.name).put("d", it.detail).put("lat", it.lat).put("lon", it.lon)) }
        sp(c).edit().putString("recents", a.toString()).apply()
    }
}

/**
 * Where the person goes: each route planned to a place is counted, so the places they go to again and again come first
 * ("Often": their gym, their mum's, the office). On the phone only.
 */
object MapTrips {
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private fun read(c: Context) = runCatching { JSONArray(sp(c).getString("trips", "[]")) }.getOrDefault(JSONArray())
    fun add(c: Context, p: Place) {
        if (p.name.isBlank()) return
        val a = read(c); val out = JSONArray(); var hit = false
        for (i in 0 until a.length()) { val o = a.getJSONObject(i)
            if (!hit && MapNav.meters(o.getDouble("lat"), o.getDouble("lon"), p.lat, p.lon) < 60) { hit = true; o.put("c", o.optInt("c") + 1).put("t", System.currentTimeMillis()).put("n", p.name) }
            out.put(o) }
        if (!hit) out.put(JSONObject().put("n", p.name).put("d", p.detail).put("lat", p.lat).put("lon", p.lon).put("c", 1).put("t", System.currentTimeMillis()))
        // the 60 most recent are kept
        val l = (0 until out.length()).map { out.getJSONObject(it) }.sortedByDescending { it.optLong("t") }.take(60)
        sp(c).edit().putString("trips", JSONArray(l).toString()).apply()
    }
    /** the places gone to at least twice, the most often first */
    fun often(c: Context): List<Place> { val a = read(c)
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optInt("c") >= 2 }.sortedByDescending { it.optInt("c") }
            .map { Place(it.optString("n"), it.optString("d"), it.getDouble("lat"), it.getDouble("lon")) } }
    fun clear(c: Context) = sp(c).edit().remove("trips").apply()
}

/** The person's own notes on places: stars, a short review and photos (copies kept in the app's files). On the phone only. */
object MapReviews {
    class Review(val place: Place, val stars: Int, val text: String, val photos: List<String>, val at: Long)
    private fun sp(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private fun key(p: Place) = "%.4f,%.4f".format(java.util.Locale.US, p.lat, p.lon)
    fun all(c: Context): List<Review> = runCatching {
        val o = JSONObject(sp(c).getString("reviews", "{}") ?: "{}")
        o.keys().asSequence().map { k -> o.getJSONObject(k).let { r ->
            val ph = r.optJSONArray("ph") ?: JSONArray()
            Review(Place(r.optString("n"), r.optString("d"), r.getDouble("lat"), r.getDouble("lon")), r.optInt("s"), r.optString("t"), (0 until ph.length()).map { ph.getString(it) }, r.optLong("at"))
        } }.sortedByDescending { it.at }.toList()
    }.getOrDefault(emptyList())
    fun of(c: Context, p: Place): Review? = all(c).firstOrNull { MapNav.meters(it.place.lat, it.place.lon, p.lat, p.lon) < 15 }
    fun put(c: Context, p: Place, stars: Int, text: String, photos: List<String>) {
        val o = runCatching { JSONObject(sp(c).getString("reviews", "{}") ?: "{}") }.getOrDefault(JSONObject())
        of(c, p)?.let { o.remove(key(it.place)) }
        if (stars == 0 && text.isBlank() && photos.isEmpty()) o.remove(key(p))
        else o.put(key(p), JSONObject().put("n", p.name).put("d", p.detail).put("lat", p.lat).put("lon", p.lon).put("s", stars).put("t", text)
            .put("ph", JSONArray().apply { photos.forEach { put(it) } }).put("at", System.currentTimeMillis()))
        sp(c).edit().putString("reviews", o.toString()).apply()
    }
    /** A picked picture copied next to the reviews; its path. */
    fun keepPhoto(c: Context, uri: android.net.Uri): String? = runCatching {
        val d = java.io.File(c.filesDir, "map_photos").apply { mkdirs() }
        val f = java.io.File(d, "p" + System.currentTimeMillis() + ".jpg")
        c.contentResolver.openInputStream(uri)!!.use { i -> f.outputStream().use { i.copyTo(it) } }
        f.absolutePath
    }.getOrNull()
}

/** Extra layers on top of the style: every place of the map's own tiles with its name, and the kept places. */
object MapLayers {
    const val POI = "pulse-poi-all"
    fun install(s: Style, c: Context, dark: Boolean) {
        val src = s.sources.firstOrNull { it is VectorSource }?.id
        // the styles show only the most known places (by rank); this shows all of them close up, the map's own collision keeps them from piling up.
        // It starts a little closer than before (crowded streets drew thousands of labels twice), the better-known places win
        // the room first, and the style's own place labels step aside where this one takes over.
        if (src != null && s.getLayer(POI) == null) runCatching {
            // close up in a dense city (Istanbul) every shop has a name: between 16.5 and 17.5 only the better-known places
            // (low rank) get a label, from 17.5 on all of them, each with room around it so the names stop stacking
            s.addLayer(SymbolLayer(POI + "-top", src).withSourceLayer("poi").withProperties(*poiProps(dark))
                .also { it.minZoom = 16.5f; it.maxZoom = 17.5f; it.setFilter(Expression.lte(Expression.coalesce(Expression.toNumber(Expression.get("rank")), Expression.literal(99)), Expression.literal(14))) })
            s.addLayer(SymbolLayer(POI, src).withSourceLayer("poi").withProperties(*poiProps(dark)).also { it.minZoom = 17.5f })
            s.layers.forEach { l ->
                if (l !is SymbolLayer || l.id.startsWith(POI)) return@forEach
                when (runCatching { l.sourceLayer }.getOrNull()) {
                    "poi" -> { l.maxZoom = 16.5f; l.setProperties(PropertyFactory.textPadding(6f), PropertyFactory.iconPadding(4f)) }
                    "housenumber" -> l.minZoom = maxOf(l.minZoom, 18f)
                    "transportation_name" -> l.setProperties(PropertyFactory.textPadding(8f))
                    "place" -> l.setProperties(PropertyFactory.textPadding(10f))
                }
            }
        }
        if (s.getSource("pulse-saved") == null) s.addSource(GeoJsonSource("pulse-saved", MapBookmarks.geoJson(c)))
        if (s.getLayer("pulse-saved") == null) s.addLayer(CircleLayer("pulse-saved", "pulse-saved").withProperties(
            PropertyFactory.circleColor("#F2B705"), PropertyFactory.circleRadius(7f),
            PropertyFactory.circleStrokeColor(if (dark) "#000000" else "#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f)))
    }
    /**
     * The city layer: the borders of provinces, districts and neighbourhoods as dashed lines and the names of cities,
     * towns, districts and neighbourhoods in large letters (from the map's own tiles), shown with its switch.
     */
    private fun poiProps(dark: Boolean) = arrayOf<org.maplibre.android.style.layers.PropertyValue<*>>(
        PropertyFactory.textField(Expression.coalesce(Expression.get("name:latin"), Expression.get("name"))),
        PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
        PropertyFactory.textSize(11f),
        PropertyFactory.textMaxWidth(7f),
        PropertyFactory.textPadding(6f),
        PropertyFactory.iconPadding(4f),
        PropertyFactory.textColor(if (dark) "#D8DEE6" else "#3A4048"),
        PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"),
        PropertyFactory.textHaloWidth(1.4f),
        PropertyFactory.iconImage(Expression.get("class")),
        PropertyFactory.iconSize(0.9f),
        PropertyFactory.textOffset(arrayOf(0f, 1.1f)),
        PropertyFactory.textAnchor("top"),
        PropertyFactory.textOptional(true),
        PropertyFactory.symbolSortKey(Expression.coalesce(Expression.toNumber(Expression.get("rank")), Expression.literal(99))),
    )

    fun city(s: Style, on: Boolean, dark: Boolean) {
        val src = s.sources.firstOrNull { it is VectorSource }?.id ?: return
        runCatching {
            if (s.getLayer("pulse-city") == null) s.addLayer(org.maplibre.android.style.layers.LineLayer("pulse-city", src).withSourceLayer("boundary").withProperties(
                PropertyFactory.lineColor(if (dark) "#8E7CFF" else "#6A4FD8"),
                PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 0.8f), Expression.stop(14, 2.2f))),
                PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
                PropertyFactory.lineOpacity(0.85f),
            ).also { it.setFilter(Expression.all(Expression.gte(Expression.toNumber(Expression.get("admin_level")), Expression.literal(4)),
                Expression.lte(Expression.toNumber(Expression.get("admin_level")), Expression.literal(10)), Expression.neq(Expression.get("maritime"), Expression.literal(1)))) })
            if (s.getLayer("pulse-city-names") == null) s.addLayer(SymbolLayer("pulse-city-names", src).withSourceLayer("place").withProperties(
                PropertyFactory.textField(Expression.coalesce(Expression.get("name:latin"), Expression.get("name"))),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(Expression.match(Expression.get("class"), Expression.literal(13f),
                    Expression.stop("city", 20f), Expression.stop("town", 17f), Expression.stop("suburb", 15f))),
                PropertyFactory.textTransform("uppercase"),
                PropertyFactory.textLetterSpacing(0.08f),
                PropertyFactory.textColor(if (dark) "#C9C0FF" else "#4A33B0"),
                PropertyFactory.textHaloColor(if (dark) "#000000" else "#FFFFFF"),
                PropertyFactory.textHaloWidth(1.6f),
            ).also { it.setFilter(Expression.match(Expression.get("class"), Expression.literal(false),
                Expression.stop("city", true), Expression.stop("town", true), Expression.stop("suburb", true), Expression.stop("quarter", true), Expression.stop("neighbourhood", true))) })
        }
        val v = PropertyFactory.visibility(if (on) "visible" else "none")
        s.getLayer("pulse-city")?.setProperties(v); s.getLayer("pulse-city-names")?.setProperties(v)
    }

    fun refreshSaved(s: Style?, c: Context) { (s?.getSource("pulse-saved") as? GeoJsonSource)?.setGeoJson(MapBookmarks.geoJson(c)) }

    /** The named place under a tap (any place layer of the style or Pulse's), or null. */
    fun placeAt(m: MapLibreMap, x: Float, y: Float, r: Float): Place? {
        val box = android.graphics.RectF(x - r, y - r, x + r, y + r)
        val f = runCatching { m.queryRenderedFeatures(box) }.getOrDefault(emptyList())
            .firstOrNull { ft -> val n = runCatching { ft.getStringProperty("name") }.getOrNull(); !n.isNullOrBlank() && ft.hasProperty("class") && ft.geometry() is org.maplibre.geojson.Point }
            ?: return null
        val pt = f.geometry() as org.maplibre.geojson.Point
        val cls = runCatching { f.getStringProperty("subclass") ?: f.getStringProperty("class") }.getOrNull().orEmpty().replace('_', ' ')
        return Place(f.getStringProperty("name"), cls, pt.latitude(), pt.longitude())
    }
}

/**
 * Walking in the 3D city like in a game: a stick at the bottom left moves the camera forward, back and sideways at street level
 * (along the way the camera looks), turning stays with two fingers on the map. While it is held the view stays low and tilted.
 */
@Composable
fun WalkStick(map: MapLibreMap?, modifier: Modifier = Modifier) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val radius = 52f
    LaunchedEffect(map) {
        val m = map ?: return@LaunchedEffect
        runCatching { m.setMaxPitchPreference(80.0) }
        m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(m.cameraPosition).zoom(19.0).tilt(78.0).build()), 700)
        while (true) {
            delay(16)
            val k = knob
            if (k == Offset.Zero) continue
            val c = m.cameraPosition; val t = c.target ?: continue
            // metres per frame: up to about 6 m/s at full push
            val fx = (k.x / radius).coerceIn(-1f, 1f); val fy = (-k.y / radius).coerceIn(-1f, 1f)
            val step = 0.1
            val b = Math.toRadians(c.bearing)
            val east = (fy * sin(b) + fx * cos(b)) * step
            val north = (fy * cos(b) - fx * sin(b)) * step
            val lat = t.latitude + north / 110540.0
            val lon = t.longitude + east / (111320.0 * cos(Math.toRadians(t.latitude)))
            m.moveCamera(CameraUpdateFactory.newLatLng(LatLng(lat, lon)))
        }
    }
    Box(modifier.size(130.dp).clip(CircleShape).background(Color(0x55000000)).border(1.5.dp, Color(0x88FFFFFF), CircleShape)
        .pointerInput(Unit) {
            detectDragGestures(onDragEnd = { knob = Offset.Zero }, onDragCancel = { knob = Offset.Zero }) { ch, d ->
                ch.consume()
                val n = knob + Offset(d.x / density, d.y / density)
                val len = hypot(n.x, n.y)
                knob = if (len > radius) n * (radius / len) else n
            }
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.offset { IntOffset((knob.x * density).roundToInt(), (knob.y * density).roundToInt()) }.size(54.dp).clip(CircleShape).background(Color(0xCCFFFFFF)))
    }
}
