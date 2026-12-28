package com.umutk.pulse.extras.maps

import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

/** A search's places as pins on the map (as Google Maps shows them): a dot each with its name under it; a tap on one opens it. */
object ResultPins {
    const val SRC = "pulse-results"
    const val LAYER = "pulse-results-dot"
    private const val LABEL = "pulse-results-name"
    /** At most this many found places stand on the map at once: the ones the list shows. */
    const val MAX = 2

    /** [from]: the place in the whole result list of the first of [list], so a tap on a pin still opens the right one. */
    fun show(s: Style?, list: List<Place>, accent: Int, from: Int = 0) {
        val st = s ?: return
        runCatching {
            val fc = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply {
                list.take(MAX).forEachIndexed { i, p -> put(MapNav.pointJson(p.lat, p.lon, JSONObject().put("i", from + i).put("t", p.name))) }
            }).toString()
            (st.getSource(SRC) as? GeoJsonSource)?.setGeoJson(fc) ?: run {
                st.addSource(GeoJsonSource(SRC, fc))
                st.addLayer(CircleLayer(LAYER, SRC).withProperties(PropertyFactory.circleRadius(7f), PropertyFactory.circleStrokeWidth(2.5f),
                    PropertyFactory.circleStrokeColor("#FFFFFF")))
                st.addLayer(SymbolLayer(LABEL, SRC).withProperties(PropertyFactory.textField("{t}"), PropertyFactory.textSize(12f),
                    PropertyFactory.textOffset(arrayOf(0f, 1.3f)), PropertyFactory.textAnchor("top"), PropertyFactory.textOptional(true),
                    PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textHaloColor("#CC000000"), PropertyFactory.textHaloWidth(1.6f)))
            }
            // the dot in the look's accent (a pale accent keeps its dark ring readable on a light map: the ring stays white over dark)
            (st.getLayer(LAYER) as? CircleLayer)?.setProperties(PropertyFactory.circleColor(accent))
        }
    }

    /** The place pin under a tap, as its place in the list. */
    fun at(m: MapLibreMap, x: Float, y: Float, r: Float): Int? = runCatching {
        m.queryRenderedFeatures(android.graphics.RectF(x - r, y - r, x + r, y + r), LAYER).firstOrNull()?.getNumberProperty("i")?.toInt()
    }.getOrNull()

    /** The camera takes in the nearest few places, so their pins are in view. */
    fun fit(m: MapLibreMap?, list: List<Place>, padPx: Int) {
        val mm = m ?: return
        val pts = list.take(8)
        if (pts.size < 2) return
        if (MapDock.side > 0) { MapDock.fit(mm, pts.map { LatLng(it.lat, it.lon) }, 700); return }
        runCatching {
            val b = LatLngBounds.Builder(); pts.forEach { b.include(LatLng(it.lat, it.lon)) }
            mm.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), padPx), 700)
        }
    }
}
