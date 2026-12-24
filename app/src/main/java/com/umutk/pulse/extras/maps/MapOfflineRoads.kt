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
    /** The roads a long trip goes over: kept a second time, in large cells, so a route across the country fits in memory. */
    private const val MAIN = "motorway|trunk|primary|secondary|tertiary|motorway_link|trunk_link|primary_link|secondary_link|tertiary_link"
    private const val FINE = 0.2
    private const val WIDE = 1.0

    /** Cells fetched and cells in all, for each area being fetched now. */
    val progress = androidx.compose.runtime.mutableStateMapOf<String, Pair<Int, Int>>()
    private val running = java.util.Collections.synchronizedSet(HashSet<String>())

    private class Box(val s: Double, val w: Double, val n: Double, val e: Double) { fun has(lat: Double, lon: Double) = lat in s..n && lon in w..e }

    fun complete(id: String): Boolean { val d = dir ?: return false; return File(d, id).isFile || File(d, "$id/done").isFile }

    private fun cells(a: Double, b: Double, size: Double) = Math.floor(a / size).toInt()..Math.floor(b / size).toInt()

    /**
     * The roads of the box, as large as it is, fetched cell by cell on a thread of their own and kept in the folder [id].
     * A cell already there is not asked again, so calling it anew goes on where an earlier run stopped.
     */
    fun fill(id: String, s: Double, w: Double, n: Double, e: Double) {
        val d = dir ?: return
        if (!running.add(id)) return
        Thread {
            try {
                val folder = File(d, id).apply { mkdirs() }
                val area = File(folder, "area.json")
                area.writeText(JSONObject().put("s", s).put("w", w).put("n", n).put("e", e).toString())
                val wanted = ArrayList<Triple<String, String, DoubleArray>>()
                fun add(prefix: String, size: Double, hw: String) {
                    for (y in cells(s, n, size)) for (x in cells(w, e, size))
                        wanted += Triple("${prefix}_${y}_$x.txt", hw, doubleArrayOf(maxOf(s, y * size), maxOf(w, x * size), minOf(n, (y + 1) * size), minOf(e, (x + 1) * size)))
                }
                // the main roads first: with them a long way can be found while the streets are still coming
                add("m", WIDE, MAIN); add("f", FINE, HW)
                var have = 0; var failed = 0
                for ((name, hw, b) in wanted) {
                    // the area was deleted meanwhile
                    if (!area.isFile) return@Thread
                    progress[id] = have to wanted.size
                    val f = File(folder, name)
                    if (!f.isFile) {
                        var ok = false
                        var tries = 0
                        while (!ok && tries < 3 && area.isFile) {
                            ok = runCatching { fetch(f, "[out:json][timeout:170];way[highway~\"^($hw)$\"](${b[0]},${b[1]},${b[2]},${b[3]});out body geom qt;") }.isSuccess
                            // the public servers ask for patience when they are busy
                            if (!ok) Thread.sleep(8000L * ++tries)
                        }
                        if (ok) Thread.sleep(700) else if (++failed >= 5) return@Thread
                    }
                    if (f.isFile) have++
                }
                if (area.isFile && have == wanted.size) File(folder, "done").writeText("1")
                kept = null
            } finally { running.remove(id); progress.remove(id) }
        }.start()
    }

    private fun fetch(f: File, q: String) {
        val txt = Overpass.query(q, 190000)
        check(txt.contains("\"elements\""))
        val tmp = File(f.path + ".tmp")
        tmp.bufferedWriter().use { out -> read(txt) { line -> out.write(line); out.newLine() } }
        check(tmp.renameTo(f))
    }

    /** The server's answer, one way at a time, as the short lines that are kept: kind, one-way, speed, name, points. */
    private fun read(json: String, line: (String) -> Unit) {
        android.util.JsonReader(java.io.StringReader(json)).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                if (r.nextName() != "elements") { r.skipValue(); continue }
                r.beginArray()
                while (r.hasNext()) {
                    val tags = HashMap<String, String>(); val pts = StringBuilder()
                    r.beginObject()
                    while (r.hasNext()) when (r.nextName()) {
                        "tags" -> { r.beginObject(); while (r.hasNext()) tags[r.nextName()] = r.nextString(); r.endObject() }
                        "geometry" -> {
                            r.beginArray()
                            while (r.hasNext()) {
                                if (r.peek() == android.util.JsonToken.NULL) { r.nextNull(); continue }
                                var la = 0.0; var lo = 0.0
                                r.beginObject()
                                while (r.hasNext()) when (r.nextName()) { "lat" -> la = r.nextDouble(); "lon" -> lo = r.nextDouble(); else -> r.skipValue() }
                                r.endObject()
                                if (pts.isNotEmpty()) pts.append(' ')
                                pts.append(la).append(',').append(lo)
                            }
                            r.endArray()
                        }
                        else -> r.skipValue()
                    }
                    r.endObject()
                    val kind = tags["highway"].orEmpty()
                    val ow = when { tags["oneway"] in setOf("yes", "true", "1") -> 1; tags["oneway"] == "-1" -> -1
                        kind == "motorway" || tags["junction"] in setOf("roundabout", "circular") -> 1; else -> 0 }
                    val kmh = tags["maxspeed"]?.filter(Char::isDigit)?.toDoubleOrNull()?.takeIf { it in 5.0..140.0 } ?: speed(kind)
                    val name = (tags["name:tr"] ?: tags["name"] ?: tags["ref"] ?: "").replace('\t', ' ').replace('\n', ' ')
                    if (pts.isNotEmpty()) line("$kind\t$ow\t$kmh\t$name\t$pts")
                }
                r.endArray()
            }
            r.endObject()
        }
    }

    fun delete(name: String) {
        if (name.isNotBlank()) dir?.let { val f = File(it, name); File(f, "area.json").delete(); f.deleteRecursively() }
        kept = null
    }

    /** One set of cells as a graph: points, and for each point its edges (to, metres, way). */
    private class Graph(val lat: DoubleArray, val lon: DoubleArray, val edges: Array<IntArray>, val wayOf: Array<IntArray>,
                        val ways: List<Way>)
    private class Way(val name: String, val kind: String, val oneway: Int, val kmh: Double)

    /** The graph of the last route, kept for finding the way again on the move. */
    @Volatile private var kept: Pair<String, Graph>? = null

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

    private fun build(sources: List<((String) -> Unit) -> Unit>): Graph {
        val index = HashMap<Long, Int>()
        val la = ArrayList<Double>(); val lo = ArrayList<Double>()
        val adj = ArrayList<ArrayList<Int>>(); val adjW = ArrayList<ArrayList<Int>>()
        val ways = ArrayList<Way>()
        // neighbouring cells and the two layers hold the same ways: an edge is taken once
        val joined = HashSet<Long>()
        fun pt(a: Double, b: Double): Int {
            val k = (Math.round(a * 1e6) shl 30) xor Math.round(b * 1e6)
            return index.getOrPut(k) { la.add(a); lo.add(b); adj.add(ArrayList()); adjW.add(ArrayList()); la.size - 1 }
        }
        sources.forEach { source -> source { text ->
            val part = text.split('\t')
            if (part.size == 5) {
                var wi = -1; var prev = -1
                for (p in part[4].split(' ')) {
                    val comma = p.indexOf(',')
                    val cur = pt(p.substring(0, comma).toDouble(), p.substring(comma + 1).toDouble())
                    if (prev >= 0 && prev != cur && joined.add((minOf(prev, cur).toLong() shl 32) or maxOf(prev, cur).toLong())) {
                        if (wi < 0) { ways.add(Way(part[3], part[0], part[1].toInt(), part[2].toDouble())); wi = ways.size - 1 }
                        adj[prev].add(cur); adjW[prev].add(wi)
                        adj[cur].add(-(prev + 1)); adjW[cur].add(wi)    // a negative target: the edge runs against the way's drawing direction
                    }
                    prev = cur
                }
            }
        } }
        return Graph(la.toDoubleArray(), lo.toDoubleArray(), Array(adj.size) { adj[it].toIntArray() }, Array(adjW.size) { adjW[it].toIntArray() }, ways)
    }

    private fun areas(d: File): List<File> = d.listFiles()?.filter { it.isDirectory && File(it, "area.json").isFile }.orEmpty()
    /** Areas saved before the cells: one file, the box on its first line and the server's answer after it. */
    private fun old(d: File): List<File> = d.listFiles()?.filter { it.isFile && it.name.startsWith("roads_") }.orEmpty()

    private fun m(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Double {
        val x = (bLon - aLon) * cos(Math.toRadians((aLat + bLat) / 2)) * 111320.0; val y = (bLat - aLat) * 110540.0
        return sqrt(x * x + y * y)
    }

    private fun usable(w: Way, car: Boolean) = if (car) w.kind !in footOnly && w.kind != "track" else w.kind !in setOf("motorway", "motorway_link", "trunk")

    /**
     * The way from one point to another on the saved roads; null when they are not saved or no way joins them. A short trip is
     * looked for among all the streets between its ends, a long one on the main roads with the streets around both ends.
     */
    fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double, profile: String): Route? {
        val d = dir ?: return null
        val car = profile == "car"
        val saved = areas(d)
        val before = old(d).filter { f -> val b = box(f) ?: return@filter false; b.has(fromLat, fromLon) || b.has(toLat, toLon) }
        fun files(prefix: String, size: Double, s: Double, w: Double, n: Double, e: Double) = buildList {
            for (y in cells(s, n, size)) for (x in cells(w, e, size)) saved.forEach { a -> File(a, "${prefix}_${y}_$x.txt").takeIf { it.isFile }?.let { add(it) } }
        }
        fun near(lat: Double, lon: Double) = files("f", FINE, lat - .08, lon - .1, lat + .08, lon + .1)
        val short = m(fromLat, fromLon, toLat, toLon) < 40_000
        val between = { pad: Double -> doubleArrayOf(minOf(fromLat, toLat) - pad, minOf(fromLon, toLon) - pad, maxOf(fromLat, toLat) + pad, maxOf(fromLon, toLon) + pad) }
        val choices = buildList {
            if (short) between(.06).let { b -> add(files("f", FINE, b[0], b[1], b[2], b[3])) }
            between(.6).let { b -> add(files("m", WIDE, b[0], b[1], b[2], b[3]) + near(fromLat, fromLon) + near(toLat, toLon)) }
        }
        for (list in choices) {
            val cellFiles = list.distinct()
            if (cellFiles.isEmpty() && before.isEmpty()) continue
            val key = (cellFiles + before).joinToString("|") { it.path + it.lastModified() }
            val g = kept?.takeIf { it.first == key }?.second ?: runCatching {
                build(cellFiles.map { f -> { line: (String) -> Unit -> f.forEachLine { line(it) } } } +
                    before.map { f -> { line: (String) -> Unit -> read(f.readText().substringAfter('\n'), line) } })
            }.getOrNull()?.also { kept = key to it } ?: continue
            solve(g, fromLat, fromLon, toLat, toLon, car, profile)?.let { return it }
        }
        return null
    }

    /** Streets and roads of the saved areas by name, for looking a place up with no connection; the nearest first. */
    fun search(q: String, lat: Double?, lon: Double?): List<Place> {
        val d = dir ?: return emptyList()
        val locale = java.util.Locale("tr")
        val want = q.trim().lowercase(locale)
        if (want.length < 3) return emptyList()
        // for each name its point nearest to the person, or its first when the person's place is not known
        val found = HashMap<String, DoubleArray>()
        areas(d).flatMap { a -> a.listFiles()?.filter { it.name.endsWith(".txt") }.orEmpty() }.forEach { f ->
            f.forEachLine { text ->
                val part = text.split('\t')
                if (part.size == 5 && part[3].isNotEmpty() && part[3].lowercase(locale).contains(want)) {
                    val p = part[4].substringBefore(' ')
                    val a = p.substringBefore(',').toDouble(); val o = p.substringAfter(',').toDouble()
                    val far = if (lat != null && lon != null) m(lat, lon, a, o) else 0.0
                    // streets of the same name in different towns stay apart
                    val key = part[3] + "|" + (a * 20).toInt() + "|" + (o * 20).toInt()
                    if (found[key].let { it == null || far < it[2] }) found[key] = doubleArrayOf(a, o, far)
                }
            }
        }
        return found.entries.sortedBy { it.value[2] }.take(10).map {
            Place(it.key.substringBefore('|'), tr("On the phone, no connection", "Telefonda, bağlantısız"), it.value[0], it.value[1])
        }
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
