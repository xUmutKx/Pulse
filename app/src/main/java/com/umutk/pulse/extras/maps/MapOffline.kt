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
class SavedArea(val region: OfflineRegion, val name: String, val source: String, val done: Boolean, val bytes: Long, val roads: String)

/**
 * Saved map areas (MapLibre's offline database). There is no limit on how large an area is: it takes the time and the room it takes.
 */
object MapOffline {
    private fun tx(lon: Double, z: Int) = floor((lon + 180) / 360 * (1 shl z)).toLong()
    private fun ty(lat: Double, z: Int): Long { val r = Math.toRadians(lat.coerceIn(-85.0, 85.0)); return floor((1 - ln(tan(r) + 1 / kotlin.math.cos(r)) / PI) / 2 * (1 shl z)).toLong() }

    fun tiles(b: LatLngBounds, minZ: Int, maxZ: Int): Long = (minZ..maxZ).sumOf { z ->
        (tx(b.longitudeEast, z) - tx(b.longitudeWest, z) + 1) * (ty(b.latitudeSouth, z) - ty(b.latitudeNorth, z) + 1)
    }

    /** Where the roads are kept; set as soon as the map opens, so a way is found with no connection from the start. */
    fun roadsDir(c: Context) { OfflineRoads.dir = java.io.File(com.umutk.pulse.BigFiles.dir(c, "maps"), "roads") }

    /** MapLibre stops a download at 6000 tiles unless told otherwise. */
    private fun unlimited(c: Context) = OfflineManager.getInstance(c).apply { setOfflineMapboxTileCountLimit(Long.MAX_VALUE) }

    /** Goes on with an area that stopped half way: its tiles and its roads. */
    fun resume(c: Context, a: SavedArea) {
        unlimited(c)
        roadsDir(c)
        a.region.setDownloadState(OfflineRegion.STATE_ACTIVE)
        val d = a.region.definition as? OfflineTilePyramidRegionDefinition ?: return
        val b = d.bounds ?: return
        if (a.roads.isNotBlank() && !OfflineRoads.complete(a.roads)) OfflineRoads.fill(a.roads, b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast)
    }

    fun list(c: Context, done: (List<SavedArea>) -> Unit) {
        roadsDir(c)
        OfflineManager.getInstance(c).listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(regions: Array<OfflineRegion>?) {
                val out = ArrayList<SavedArea>(); val all = regions?.toList() ?: emptyList()
                if (all.isEmpty()) { done(out); return }
                var left = all.size
                all.forEach { r ->
                    val meta = runCatching { JSONObject(String(r.metadata)) }.getOrDefault(JSONObject())
                    r.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                        override fun onStatus(s: OfflineRegionStatus?) {
                            out += SavedArea(r, meta.optString("name"), meta.optString("source"), s?.isComplete == true, s?.completedResourceSize ?: 0, meta.optString("roads"))
                            if (--left == 0) done(out.sortedBy { it.name })
                        }
                        override fun onError(error: String?) {
                            out += SavedArea(r, meta.optString("name"), meta.optString("source"), false, 0, meta.optString("roads"))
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
        val def = OfflineTilePyramidRegionDefinition(styleUri, b, 0.0, maxZ.toDouble(), ratio)
        // the area's roads and paths are kept beside it, so a route can be found on the phone with no connection
        roadsDir(c)
        val roads = "roads_${System.currentTimeMillis()}"
        OfflineRoads.fill(roads, b.latitudeSouth, b.longitudeWest, b.latitudeNorth, b.longitudeEast)
        val meta = JSONObject().put("name", name).put("source", source).put("roads", roads).toString().toByteArray()
        unlimited(c).createOfflineRegion(def, meta, object : OfflineManager.CreateOfflineRegionCallback {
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
