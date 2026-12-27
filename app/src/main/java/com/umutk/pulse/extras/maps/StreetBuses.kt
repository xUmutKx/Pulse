package com.umutk.pulse.extras.maps

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

/**
 * The real bus lines round the player and where their buses are now, for the cities other than Tekirdağ (that one is read in StreetGame): the lines that call at the nearest stops, the streets they drive
 * and, where the operator tells (İstanbul), each bus with its door number. Where nobody tells, the lines are still the real ones, driven by the game's own buses.
 */
internal object StreetBuses {
    /** A bus not heard of for longer than this is no longer told as a real one. */
    const val OLD = 10 * 60_000L

    suspend fun follow(app: Context, g: StreetPlay, lat0: Double, lon0: Double, off: (FloatArray, Float, Float, Float) -> Float) {
        var cx = 1e9f; var cy = 1e9f; var ways: List<Pair<MLine, SLine>> = emptyList(); val dry = HashMap<String, Int>()
        while (true) {
            val w = g.world; if (w == null) { delay(3_000); continue }
            if (hypot(w.cx - cx, w.cy - cy) > 120f) withContext(Dispatchers.IO) {
                val near = w.stops.sortedBy { hypot(it.x - w.cx, it.y - w.cy) }.distinctBy { it.name.lowercase() }.take(3)
                val lines = LinkedHashMap<String, Pair<MLine, MStop>>()
                for (q in near) { val s = MStop(q.name, lat0 + q.y / g.ky, lon0 + q.x / g.kx, "bus")
                    withTimeoutOrNull(9_000) { StopNet.follow(app, s) { _, l, _ -> synchronized(lines) { l.filter { it.kind == "bus" || it.kind == "metrobus" || it.kind == "minibus" }.forEach { lines.putIfAbsent(it.src + it.id, it to s) } } } } }
                val pick = synchronized(lines) { lines.values.toList() }.sortedBy { if (it.first.src == "i") 0 else 1 }.take(6)
                val got = ArrayList<Pair<MLine, SLine>>()
                for ((l, s) in pick) runCatching { for ((d, v) in StopNet.ways(app, l, s).take(2).withIndex()) { val path = v.path.ifEmpty { v.stops.map { doubleArrayOf(it.lon, it.lat) } }; if (path.size < 3) continue
                    got += l to SLine("${l.src}${l.id}|$d", l.short, v.stops.lastOrNull()?.name ?: v.label, FloatArray(path.size * 2) { i -> val p = path[i / 2]; if (i % 2 == 0) ((p[0] - lon0) * g.kx).toFloat() else ((p[1] - lat0) * g.ky).toFloat() },
                        FloatArray(v.stops.size * 2) { i -> val p = v.stops[i / 2]; if (i % 2 == 0) ((p.lon - lon0) * g.kx).toFloat() else ((p.lat - lat0) * g.ky).toFloat() }, v.stops.map { it.name }).also { it.board = got.size % 8 } } }
                // nothing came (no connection): what was known stays, and it is asked again
                if (got.isNotEmpty() || near.isEmpty()) { cx = w.cx; cy = w.cy; ways = got; g.lines = got.map { it.second } }
            }
            if (ways.isNotEmpty()) withContext(Dispatchers.IO) {
                val seen = HashSet<String>(); val out = ArrayList<SLive>(); var told = false
                for (l in ways.map { it.first }.distinctBy { it.src + it.id }) { val k = l.src + l.id; if ((dry[k] ?: 0) > 2) continue
                    val v = runCatching { StopNet.vehicles(app, l) }.getOrNull(); if (v == null) { dry[k] = (dry[k] ?: 0) + 1; continue }; told = true
                    for (b in v) { if (b.at > 0 && System.currentTimeMillis() - b.at > OLD || !seen.add(b.plate)) continue; val x = ((b.lon - lon0) * g.kx).toFloat(); val y = ((b.lat - lat0) * g.ky).toFloat(); if (hypot(x - w.cx, y - w.cy) > 1500f) continue
                        val way = ways.filter { it.first === l || it.first.id == l.id && it.first.src == l.src }.minByOrNull { off(it.second.p, x, y, if (b.known) b.heading else -1f) } ?: continue; out += SLive(b.plate, way.second.id, x, y) } }
                if (told) g.live = out
            }
            delay(if (ways.isEmpty()) 30_000 else 25_000)
        }
    }
}
