package com.umutk.pulse.extras.maps

import org.json.JSONObject
import java.io.File
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Navigation with no connection: when an area is saved for offline use, its roads and paths (with their names, one-way rules and speeds)
 * are kept beside the map. A route that no server can give is then found on the phone (A* over those roads), with its turns spoken.
 */
object OfflineRoads {
    /** filesDir/maps/roads, set when the saved areas are listed or one is saved. */
    @Volatile var dir: File? = null

    private const val HW = "motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|service|road|" +
        "motorway_link|trunk_link|primary_link|secondary_link|tertiary_link|pedestrian|footway|path|steps|track|cycleway"

    /** The roads of the box, kept as [name] (the Overpass answer as it came). Runs on the caller's thread. */
    fun fetch(name: String, s: Double, w: Double, n: Double, e: Double): Boolean {
        val d = dir ?: return false
        val q = "[out:json][timeout:170];way[highway~\"^($HW)$\"]($s,$w,$n,$e);out tags geom qt;"
        val txt = runCatching { Overpass.query(q, 190000) }.getOrNull() ?: return false
        if (!txt.contains("\"elements\"")) return false
        d.mkdirs()
        File(d, name).writeText(JSONObject().put("s", s).put("w", w).put("n", n).put("e", e).toString() + "\n" + txt)
        graphs.remove(name)
        return true
    }

    fun delete(name: String) { if (name.isNotBlank()) dir?.let { File(it, name).delete() }; graphs.remove(name) }

    private class Box(val s: Double, val w: Double, val n: Double, val e: Double) { fun has(lat: Double, lon: Double) = lat in s..n && lon in w..e }

    /** One saved area's roads as a graph: points, and for each point its edges (to, metres, way). */
    private class Graph(val lat: DoubleArray, val lon: DoubleArray, val edges: Array<IntArray>, val wayOf: Array<IntArray>,
                        val ways: List<Way>)
    private class Way(val name: String, val kind: String, val oneway: Int, val kmh: Double)

    private val graphs = java.util.concurrent.ConcurrentHashMap<String, Graph>()

    private fun box(f: File): Box? = runCatching {
        val o = JSONObject(f.bufferedReader().use { it.readLine() })
        Box(o.getDouble("s"), o.getDouble("w"), o.getDouble("n"), o.getDouble("e"))
    }.getOrNull()

    private fun speed(k: String) = when (k) {
        "motorway" -> 110.0; "trunk" -> 85.0; "primary" -> 60.0; "secondary" -> 50.0; "tertiary" -> 45.0
        "motorway_link", "trunk_link" -> 50.0; "primary_link", "secondary_link", "tertiary_link" -> 35.0
        "residential", "unclassified", "road" -> 30.0; "living_street", "service" -> 15.0; else -> 10.0
    }
    private val footOnly = setOf("pedestrian", "footway", "path", "steps", "cycleway")

    private fun load(name: String, f: File): Graph? = graphs[name] ?: runCatching {
        val txt = f.readText().substringAfter('\n')
        val el = JSONObject(txt).getJSONArray("elements")
        val index = HashMap<Long, Int>()
        val la = ArrayList<Double>(); val lo = ArrayList<Double>()
        val adj = ArrayList<ArrayList<Int>>(); val adjW = ArrayList<ArrayList<Int>>()
        val ways = ArrayList<Way>()
        fun pt(a: Double, b: Double): Int {
            val k = (Math.round(a * 1e6) shl 30) xor Math.round(b * 1e6)
            return index.getOrPut(k) { la.add(a); lo.add(b); adj.add(ArrayList()); adjW.add(ArrayList()); la.size - 1 }
        }
        for (i in 0 until el.length()) {
            val o = el.getJSONObject(i); val g = o.optJSONArray("geometry") ?: continue
            val t = o.optJSONObject("tags") ?: JSONObject()
            val kind = t.optString("highway")
            val ow = when { t.optString("oneway") in setOf("yes", "true", "1") -> 1; t.optString("oneway") == "-1" -> -1
                kind == "motorway" || t.optString("junction") in setOf("roundabout", "circular") -> 1; else -> 0 }
            val kmh = t.optString("maxspeed").filter(Char::isDigit).toDoubleOrNull()?.takeIf { it in 5.0..140.0 } ?: speed(kind)
            ways.add(Way(t.optString("name:tr").ifBlank { t.optString("name") }.ifBlank { t.optString("ref") }, kind, ow, kmh))
            val wi = ways.size - 1
            var prev = -1
            for (k in 0 until g.length()) {
                val p = g.optJSONObject(k) ?: continue
                val cur = pt(p.optDouble("lat"), p.optDouble("lon"))
                if (prev >= 0 && prev != cur) {
                    adj[prev].add(cur); adjW[prev].add(wi)
                    adj[cur].add(-(prev + 1)); adjW[cur].add(wi)    // a negative target: the edge runs against the way's drawing direction
                }
                prev = cur
            }
        }
        Graph(la.toDoubleArray(), lo.toDoubleArray(), Array(adj.size) { adj[it].toIntArray() }, Array(adjW.size) { adjW[it].toIntArray() }, ways)
            .also { graphs[name] = it }
    }.getOrNull()

    private fun m(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val x = (bLon - aLon) * cos(Math.toRadians((aLat + bLat) / 2)) * 111320.0; val y = (bLat - aLat) * 110540.0
        return sqrt(x * x + y * y)
    }

    private fun usable(w: Way, car: Boolean) = if (car) w.kind !in footOnly && w.kind != "track" else w.kind !in setOf("motorway", "motorway_link", "trunk")

    /** The way from one point to another on the saved roads of an area that holds both; null when none holds them or no way joins them. */
    fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String): Route? {
        val d = dir ?: return null
        val car = profile == "car"
        val files = d.listFiles()?.filter { it.isFile && it.name.startsWith("roads_") }.orEmpty()
        for (f in files) {
            val b = box(f) ?: continue
            if (!b.has(fromLat, fromLon) || !b.has(toLat, toLon)) continue
            val g = load(f.name, f) ?: continue
            solve(g, fromLat, fromLon, toLat, toLon, car, profile)?.let { return it }
        }
        return null
    }

    private fun nearestNode(g: Graph, lat: Double, lon: Double, car: Boolean): Int {
        var best = -1; var bd = Double.MAX_VALUE
        for (i in g.lat.indices) {
            if (g.edges[i].isEmpty() || g.wayOf[i].none { usable(g.ways[it], car) }) continue
            val dd = m(lat, lon, g.lat[i], g.lon[i]); if (dd < bd) { bd = dd; best = i }
        }
        return if (bd < 600) best else -1
    }

    private fun solve(g: Graph, fLat: Double, fLon: Double, tLat: Double, tLon: Double, car: Boolean, profile: String): Route? {
        val a = nearestNode(g, fLat, fLon, car); val z = nearestNode(g, tLat, tLon, car)
        if (a < 0 || z < 0) return null
        val walk = if (profile == "bike") 4.5 else 1.35
        val fast = if (car) 30.0 else walk
        val n = g.lat.size
        val cost = DoubleArray(n) { Double.MAX_VALUE }; val from = IntArray(n) { -1 }; val via = IntArray(n) { -1 }
        cost[a] = 0.0
        val open = PriorityQueue<DoubleArray>(11, Comparator { x, y -> x[0].compareTo(y[0]) })
        open += doubleArrayOf(m(g.lat[a], g.lon[a], tLat, tLon) / fast, a.toDouble())
        var seen = 0
        while (open.isNotEmpty()) {
            val top = open.poll()!!; val u = top[1].toInt()
            if (u == z) break
            if (++seen > 400_000) return null
            val es = g.edges[u]; val ws = g.wayOf[u]
            for (k in es.indices) {
                val back = es[k] < 0; val v = if (back) -es[k] - 1 else es[k]
                val w = g.ways[ws[k]]
                if (!usable(w, car)) continue
                if (car && ((w.oneway == 1 && back) || (w.oneway == -1 && !back))) continue
                val len = m(g.lat[u], g.lon[u], g.lat[v], g.lon[v])
                val sp = if (car) w.kmh / 3.6 else walk
                val c = cost[u] + len / sp
                if (c < cost[v]) { cost[v] = c; from[v] = u; via[v] = ws[k]; open += doubleArrayOf(c + m(g.lat[v], g.lon[v], tLat, tLon) / fast, v.toDouble()) }
            }
        }
        if (cost[z] == Double.MAX_VALUE) return null
        val path = ArrayList<Int>(); var c = z; while (c >= 0) { path += c; c = from[c] }; path.reverse()
        val coords = ArrayList<DoubleArray>()
        coords += doubleArrayOf(fLon, fLat)
        path.forEach { coords += doubleArrayOf(g.lon[it], g.lat[it]) }
        coords += doubleArrayOf(tLon, tLat)
        var meters = 0.0; for (i in 1 until coords.size) meters += m(coords[i - 1][1], coords[i - 1][0], coords[i][1], coords[i][0])
        // the turns: where the road's name changes, or the way bends by more than 35°
        val steps = ArrayList<RouteStep>()
        val firstRoad = if (path.size > 1) g.ways[via[path[1]]].name else ""
        steps += RouteStep(MapNav.say("depart", "", firstRoad, 0), fLat, fLon, "depart", "", 0)
        var road = firstRoad
        for (i in 1 until path.size - 1) {
            val p = path[i]; val next = g.ways[via[path[i + 1]]]
            val turn = bend(g, path[i - 1], p, path[i + 1])
            val renamed = next.name.isNotBlank() && next.name != road
            if (abs(turn) < 35 && !renamed) continue
            if (abs(turn) < 35 && renamed && !hasSideRoad(g, p)) { road = next.name; continue }
            val mod = when { turn > 135 || turn < -135 -> "uturn"; turn >= 100 -> "sharp right"; turn >= 35 -> "right"; turn > 15 -> "slight right"
                turn <= -100 -> "sharp left"; turn <= -35 -> "left"; turn < -15 -> "slight left"; else -> "straight" }
            steps += RouteStep(MapNav.say(if (mod == "straight") "continue" else "turn", mod, next.name, 0), g.lat[p], g.lon[p], "turn", mod, i + 1)
            road = next.name
        }
        steps += RouteStep(MapNav.say("arrive", "", "", 0), tLat, tLon, "arrive", "", coords.size - 1)
        return Route(coords, meters, cost[z] * (if (car) 1.15 else 1.0), steps, profile, via = tr("On the phone, no connection", "Telefonda, bağlantısız"))
    }

    private fun hasSideRoad(g: Graph, p: Int) = g.edges[p].size > 2

    /** How far the way turns at [b] coming from [a] going to [c], in degrees (right positive). */
    private fun bend(g: Graph, a: Int, b: Int, c: Int): Double {
        fun brg(x: Int, y: Int): Double {
            val dx = (g.lon[y] - g.lon[x]) * cos(Math.toRadians(g.lat[x])); val dy = g.lat[y] - g.lat[x]
            return Math.toDegrees(atan2(dx, dy))
        }
        var t = brg(b, c) - brg(a, b)
        while (t > 180) t -= 360; while (t < -180) t += 360
        return t
    }

    private fun tr(en: String, trk: String) = com.umutk.pulse.tr(en, trk)
}
