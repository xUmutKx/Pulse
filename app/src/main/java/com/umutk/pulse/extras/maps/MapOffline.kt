package com.umutk.pulse.extras.maps

import android.content.Context
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

/** A saved map area: its name, the source it was saved from, and how far the download got. */
class SavedArea(val region: OfflineRegion, val name: String, val source: String, val done: Boolean, val bytes: Long)

/**
 * Saved map areas (MapLibre's offline database). A download is kept within the tile servers' fair-use limits
 * ([MAX_TILES] tiles per area), so the deepest zoom of a large area is lowered until it fits.
 */
object MapOffline {
    const val MAX_TILES = 3000L

    private fun tx(lon: Double, z: Int) = floor((lon + 180) / 360 * (1 shl z)).toLong()
    private fun ty(lat: Double, z: Int): Long { val r = Math.toRadians(lat.coerceIn(-85.0, 85.0)); return floor((1 - ln(tan(r) + 1 / kotlin.math.cos(r)) / PI) / 2 * (1 shl z)).toLong() }

    fun tiles(b: LatLngBounds, minZ: Int, maxZ: Int): Long = (minZ..maxZ).sumOf { z ->
        (tx(b.longitudeEast, z) - tx(b.longitudeWest, z) + 1) * (ty(b.latitudeSouth, z) - ty(b.latitudeNorth, z) + 1)
    }

    /** The deepest zoom whose download stays within [MAX_TILES] (at least [minZ]). */
    fun fitZoom(b: LatLngBounds, minZ: Int, wanted: Int): Int {
        var z = wanted
        while (z > minZ && tiles(b, minZ, z) > MAX_TILES) z--
        return z
    }

    fun list(c: Context, done: (List<SavedArea>) -> Unit) {
        OfflineRoads.dir = java.io.File(com.umutk.pulse.BigFiles.dir(c, "maps"), "roads")
        OfflineManager.getInstance(c).listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(regions: Array<OfflineRegion>?) {
                val out = ArrayList<SavedArea>(); val all = regions?.toList() ?: emptyList()
                if (all.isEmpty()) { done(out); return }
                var left = all.size
                all.forEach { r ->
                    val meta = runCatching { JSONObject(String(r.metadata)) }.getOrDefault(JSONObject())
                    r.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                        override fun onStatus(s: OfflineRegionStatus?) {
                            out += SavedArea(r, meta.optString("name"), meta.optString("source"), s?.isComplete == true, s?.completedResourceSize ?: 0)
                            if (--left == 0) done(out.sortedBy { it.name })
                        }
                        override fun onError(error: String?) {
                            out += SavedArea(r, meta.optString("name"), meta.optString("source"), false, 0)
                            if (--left == 0) done(out.sortedBy { it.name })
                        }
                    })
                }
            }
            override fun onError(error: String) = done(emptyList())
        })
    }

    /** Saves the area [b] of [styleUri]; [progress] gets 0..1, then [finished] true (or false with the error). */
    fun save(c: Context, styleUri: String, b: LatLngBounds, maxZ: Int, name: String, source: String, ratio: Float,
             progress: (Float) -> Unit, finished: (Boolean, String?) -> Unit, onRegion: (OfflineRegion) -> Unit = {}) {
        val z = fitZoom(b, 0, maxZ)
        val def = OfflineTilePyramidRegionDefinition(styleUri, b, 0.0, z.toDouble(), ratio)
        // the area's roads and paths are kept beside it, so a route can be found on the phone with no connection
        OfflineRoads.dir = java.io.File(com.umutk.pulse.BigFiles.dir(c, "maps"), "roads")
        val roads = "roads_${System.currentTimeMillis()}.json"
        Thread { runCatching { OfflineRoads.fetch(roads, b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast) } }.start()
        val meta = JSONObject().put("name", name).put("source", source).put("roads", roads).toString().toByteArray()
        OfflineManager.getInstance(c).createOfflineRegion(def, meta, object : OfflineManager.CreateOfflineRegionCallback {
            override fun onCreate(r: OfflineRegion) {
                r.setObserver(object : OfflineRegion.OfflineRegionObserver {
                    override fun onStatusChanged(s: OfflineRegionStatus) {
                        if (s.requiredResourceCount > 0) progress(s.completedResourceCount.toFloat() / s.requiredResourceCount)
                        if (s.isComplete) { r.setDownloadState(OfflineRegion.STATE_INACTIVE); finished(true, null) }
                    }
                    override fun onError(e: OfflineRegionError) { if (e.reason != "REASON_CONNECTION") { r.setDownloadState(OfflineRegion.STATE_INACTIVE); finished(false, e.message) } }
                    override fun mapboxTileCountLimitExceeded(limit: Long) { r.setDownloadState(OfflineRegion.STATE_INACTIVE); finished(false, "limit $limit") }
                })
                r.setDownloadState(OfflineRegion.STATE_ACTIVE)
                onRegion(r)
            }
            override fun onError(error: String) = finished(false, error)
        })
    }

    fun delete(r: OfflineRegion, done: () -> Unit) {
        runCatching { OfflineRoads.delete(JSONObject(String(r.metadata)).optString("roads")) }
        r.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
            override fun onDelete() = done()
            override fun onError(error: String) = done()
        })
    }
}
