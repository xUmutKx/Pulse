package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import java.io.File
import java.util.Locale

/**
 * İstanbul's ferry lines (Şehir Hatları, Turyol, Dentur, İDO...): the sea routes of OpenStreetMap, between the piers they call at. Many of
 * them carry no stops on OpenStreetMap, so a line's piers come from its marked stops, the ends of its track and the piers its name says.
 * The sailing times are the operators' own and are not on OpenStreetMap: a line opens its operator's page for them.
 */
internal object Ferries {
    private const val DAY = 24 * 3600_000L
    private const val BOX = "(40.70,28.30,41.45,29.60)"
    private const val QUERY = "[out:json][timeout:60];rel[type=route][route=ferry]$BOX->.r;way[route=ferry]$BOX->.w;.r out geom;.w out tags geom;"
    const val COLOR = "#0891B2"

    private class Pier(val name: String, val lat: Double, val lon: Double)
    /** The piers of İstanbul by the name people use ("Kadıköy", not "Şehir hatları Karaköy Eminönü İskelesi"). */
    private val PIERS: List<Pier> = ("Kadıköy 40.9925 29.0215;Karaköy 41.0215 28.9765;Eminönü 41.0180 28.9735;Sirkeci 41.0165 28.9778;Harem 41.0108 29.0100;Üsküdar 41.0280 29.0152;" +
        "Beşiktaş 41.0408 29.0070;Kabataş 41.0338 28.9938;Kasımpaşa 41.0303 28.9661;Fener 41.0310 28.9530;Balat 41.0350 28.9490;Hasköy 41.0405 28.9490;Ayvansaray 41.0408 28.9448;" +
        "Sütlüce 41.0467 28.9407;Eyüp 41.0470 28.9380;Ortaköy 41.0470 29.0260;Kuzguncuk 41.0370 29.0300;Beylerbeyi 41.0450 29.0446;Çengelköy 41.0510 29.0510;Arnavutköy 41.0668 29.0434;" +
        "Bebek 41.0763 29.0446;Aşiyan 41.0810 29.0550;Kandilli 41.0746 29.0582;Küçüksu 41.0800 29.0650;Anadolu Hisarı 41.0830 29.0670;Rumeli Hisarı 41.0880 29.0570;Kanlıca 41.1003 29.0652;" +
        "Emirgan 41.1030 29.0560;Çubuklu 41.1080 29.0805;İstinye 41.1130 29.0590;Paşabahçe 41.1170 29.0930;Yeniköy 41.1217 29.0711;Beykoz 41.1343 29.0902;Sarıyer 41.1665 29.0577;" +
        "Rumeli Kavağı 41.1816 29.0752;Anadolu Kavağı 41.1734 29.0879;Moda 40.9790 29.0250;Kınalıada 40.9100 29.0558;Burgazada 40.8810 29.0704;Heybeliada 40.8780 29.1012;" +
        "Büyükada 40.8752 29.1275;Bostancı 40.9520 29.0933;Maltepe 40.9185 29.1280;Kartal 40.8870 29.1870;Pendik 40.8750 29.2360;Tuzla 40.8150 29.3025;Yenikapı 41.0020 28.9570;" +
        "Bakırköy 40.9733 28.8784;Avcılar 40.9710 28.7180;Büyükçekmece 41.0150 28.5640").split(';').map { s ->
        val p = s.split(' '); Pier(p.dropLast(2).joinToString(" "), p[p.size - 2].toDouble(), p.last().toDouble()) }

    private fun d(a: DoubleArray, b: DoubleArray) = Tekulas.m(a[1], a[0], b[1], b[0])
    private fun pierAt(q: DoubleArray): Pier? = PIERS.minBy { Tekulas.m(it.lat, it.lon, q[1], q[0]) }.takeIf { Tekulas.m(it.lat, it.lon, q[1], q[0]) < 450 }

    /** The pieces of a sea route joined into one line at whichever end is nearest. */
    private fun join(pieces: List<List<DoubleArray>>): List<DoubleArray> {
        // a piece far longer than the straight way between its ends would need is another boat's loop, unless it is all there is
        val ws = ArrayList(pieces.filter { it.size > 1 }.let { l -> if (l.size < 2) l else l.filter { w -> w.zipWithNext { a, b -> d(a, b) }.sum() < 45_000 } })
        if (ws.isEmpty()) return emptyList()
        var out: List<DoubleArray> = ws.removeAt(0)
        while (ws.isNotEmpty()) {
            var bi = 0; var bk = 0; var bd = Double.MAX_VALUE
            ws.forEachIndexed { i, w ->
                val c = doubleArrayOf(d(out.last(), w.first()), d(out.last(), w.last()), d(out.first(), w.last()), d(out.first(), w.first()))
                for (k in 0..3) if (c[k] < bd) { bd = c[k]; bi = i; bk = k }
            }
            if (bd > 900) break
            val w = ws.removeAt(bi)
            out = when (bk) { 0 -> out + w; 1 -> out + w.reversed(); 2 -> w + out; else -> w.reversed() + out }
        }
        return out
    }

    private class Sea(val ref: String, val name: String, val operator: String, val stops: List<Tekulas.TStop>, val path: List<DoubleArray>)

    private fun sea(t: JSONObject, pieces: List<List<DoubleArray>>, marked: List<DoubleArray>): Sea? {
        val name = t.optString("name").trim()
        if (name.contains("Turu") || name.contains("Tour")) return null   // a sightseeing round trip is no line
        var path = join(pieces); if (path.size < 2) return null
        val said = " " + (name + " " + t.optString("from") + " " + t.optString("to")).lowercase(Locale("tr", "TR")) + " "
        val at = LinkedHashMap<String, DoubleArray>(); val off = ArrayList<Pair<String, DoubleArray>>()
        for (q in marked + pieces.filter { it.size > 1 }.flatMap { listOf(it.first(), it.last()) }) {
            val p = pierAt(q) ?: continue
            if (path.minOf { d(it, q) } < 500) at.getOrPut(p.name) { q } else off += p.name to q
        }
        // a pier the line's name says and its track passes
        for (p in PIERS) if (p.name !in at && said.contains(p.name.lowercase(Locale("tr", "TR")))) {
            val q = doubleArrayOf(p.lon, p.lat); if (path.minOf { d(it, q) } < 500) at[p.name] = q
        }
        // a marked pier past the end of the track: the track goes on to it
        off.removeAll { it.first in at }
        while (off.isNotEmpty()) {
            val o = off.minBy { minOf(d(path.first(), it.second), d(path.last(), it.second)) }
            val a = d(path.first(), o.second); val b = d(path.last(), o.second); if (minOf(a, b) > 6000) break
            path = if (a < b) listOf(o.second) + path else path + listOf(o.second)
            at[o.first] = o.second; off.removeAll { it.first == o.first }
        }
        if (at.size < 2) return null
        val idx = at.mapValues { (_, q) -> path.indices.minBy { d(path[it], q) } }
        val order = at.keys.sortedBy { idx[it]!! }
        val a = idx[order.first()]!!; val b = idx[order.last()]!!; if (b - a < 1) return null
        val stops = order.map { n -> path[idx[n]!!].let { Tekulas.TStop(n, it[1], it[0]) } }
        val op = t.optString("operator").replace('_', ' ').trim().ifBlank { Regex("Turyol|İDO|Dentur|Mavi Marmara|Prenstur", RegexOption.IGNORE_CASE).find(name)?.value.orEmpty() }
        return Sea(t.optString("ref").trim().takeIf { Regex("^[A-Za-z]{0,2}\\d{1,3}$").matches(it) }.orEmpty(), name, op, stops, path.subList(a, b + 1))
    }

    private fun fetch(): List<Sea> {
        val el = JSONObject(Overpass.query(QUERY, 70_000)).getJSONArray("elements")
        fun line(g: JSONArray?) = (0 until (g?.length() ?: 0)).mapNotNull { j -> g!!.optJSONObject(j)?.let { p -> doubleArrayOf(p.optDouble("lon"), p.optDouble("lat")) } }.filter { !it[0].isNaN() && !it[1].isNaN() }
        val used = HashSet<Long>(); val out = ArrayList<Sea>(); val all = (0 until el.length()).map { el.getJSONObject(it) }
        for (e in all.filter { it.optString("type") == "relation" }) runCatching {
            val ms = e.optJSONArray("members") ?: return@runCatching
            val ways = ArrayList<List<DoubleArray>>(); val nodes = ArrayList<DoubleArray>()
            for (k in 0 until ms.length()) {
                val m = ms.getJSONObject(k); val role = m.optString("role")
                if (m.optString("type") == "way" && role in setOf("", "forward", "backward")) { used += m.optLong("ref"); ways += line(m.optJSONArray("geometry")) }
                else if (m.optString("type") == "node" && (role.startsWith("stop") || role.startsWith("platform")) && m.has("lat")) nodes += doubleArrayOf(m.getDouble("lon"), m.getDouble("lat"))
            }
            sea(e.optJSONObject("tags") ?: JSONObject(), ways, nodes)?.let { out += it }
        }
        // the sea routes that belong to no line relation (the Bosphorus and Golden Horn lines mostly)
        for (e in all.filter { it.optString("type") == "way" && it.optLong("id") !in used }) runCatching {
            sea(e.optJSONObject("tags") ?: JSONObject(), listOf(line(e.optJSONArray("geometry"))), emptyList())?.let { out += it }
        }
        return out
    }

    @Volatile private var mem: List<IstRail.RLine> = emptyList()
    @Volatile private var triedAt = 0L
    fun lines(): List<IstRail.RLine> = mem

    /** The lines: a fortnight on the phone; an older kept copy when OpenStreetMap does not answer. Asked again at most every five minutes. */
    fun load(dir: File?): List<IstRail.RLine> {
        if (mem.isNotEmpty() || System.currentTimeMillis() - triedAt < 300_000) return mem
        triedAt = System.currentTimeMillis()
        val f = dir?.let { File(it, "ferry1.json") }
        fun kept() = f?.takeIf { it.exists() }?.let { k -> runCatching { read(Kept.read(k) ?: "") }.getOrNull() }?.takeIf { it.isNotEmpty() }
        val fresh = f != null && f.exists() && System.currentTimeMillis() - f.lastModified() < 14 * DAY
        val seas = (if (fresh) kept() else null) ?: runCatching { fetch() }.getOrNull()?.takeIf { it.size > 3 }?.also { s -> f?.let { k -> runCatching { Kept.write(k, write(s)) } } } ?: kept() ?: return mem
        // one line for each set of piers: the numbered one first, then the longest name
        mem = seas.groupBy { s -> s.stops.map { it.name }.toSortedSet().joinToString("|") }.map { (k, g) ->
            val s = g.maxWith(compareBy({ if (it.ref.isNotBlank()) 1 else 0 }, { if (it.operator.isNotBlank()) 1 else 0 }))
            val ends = s.stops.first().name + " – " + s.stops.last().name
            val go = Tekulas.TDir(s.stops.first().name + " → " + s.stops.last().name, s.stops, s.path)
            val back = Tekulas.TDir(s.stops.last().name + " → " + s.stops.first().name, s.stops.reversed(), s.path.reversed())
            IstRail.RLine("ferry|$k", s.ref, s.stops.joinToString(" – ") { it.name }.takeIf { it.length < 60 } ?: ends, "ferry", COLOR, listOf(go, back), g.map { it.operator }.filter { it.isNotBlank() }.distinct().joinToString(", "))
        }
        return mem
    }

    private fun write(l: List<Sea>): String = JSONArray().apply { l.forEach { s ->
        put(JSONObject().put("r", s.ref).put("n", s.name).put("o", s.operator)
            .put("s", JSONArray().apply { s.stops.forEach { put(JSONArray().put(it.name).put(it.lat).put(it.lon)) } })
            .put("p", JSONArray().apply { s.path.forEach { put(JSONArray().put(Math.round(it[0] * 1e5) / 1e5).put(Math.round(it[1] * 1e5) / 1e5)) } }))
    } }.toString()
    private fun read(t: String): List<Sea> = JSONArray(t).let { a -> (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
        val s = o.getJSONArray("s"); val p = o.getJSONArray("p")
        Sea(o.optString("r"), o.optString("n"), o.optString("o"), (0 until s.length()).map { k -> s.getJSONArray(k).let { Tekulas.TStop(it.getString(0), it.getDouble(1), it.getDouble(2)) } },
            (0 until p.length()).map { k -> p.getJSONArray(k).let { doubleArrayOf(it.getDouble(0), it.getDouble(1)) } })
    } } }

    /** The lines as the transit sheet lists them. */
    fun forSheet(): List<MapNav.Line> = mem.map { l ->
        MapNav.Line(l.ref, l.name, l.operator, "ferry", l.dirs.first().stops.map { MapNav.Stop(-(it.name.hashCode().toLong() and 0xffffffffL) - 1, it.name, it.lat, it.lon) })
    }.sortedWith(compareBy({ if (it.ref.isBlank()) 1 else 0 }, { it.ref.toIntOrNull() ?: 0 }, { it.name }))

    /** The track at sea of a line of the sheet (null: not one of these). */
    fun track(l: MapNav.Line): List<DoubleArray>? = if (l.kind != "ferry") null else mem.firstOrNull { it.name == l.name && it.ref == l.ref }?.dirs?.first()?.path

    /** Where the operator keeps its sailing times. */
    fun site(operator: String): String {
        val o = Pharmacy.fold(operator)
        return when {
            "turyol" in o -> "https://www.turyol.com"
            "dentur" in o -> "https://www.denturavrasya.com"
            Regex("\\bido\\b").containsMatchIn(o) -> "https://www.ido.com.tr"
            "budo" in o -> "https://budo.burulas.com.tr"
            else -> "https://www.sehirhatlari.istanbul"
        }
    }
}

/**
 * İstanbul's ferries on the 3D map, part of its life like the cars and the gulls: a boat or two on every line, going from pier to pier and
 * resting there. Where a boat is comes from the clock, so it goes on smoothly after the map was moved. They are not live positions.
 */
internal object Boats {
    private const val SRC = "pulse-boats"
    private const val EMPTY = """{"type":"FeatureCollection","features":[]}"""
    private const val SPEED = 7.0
    private const val REST = 25.0
    private const val MAX = 6
    @Volatile private var shown = false

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY))
        if (s.getLayer(SRC) == null) FillExtrusionLayer(SRC, SRC).withProperties(PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.get("h")), PropertyFactory.fillExtrusionBase(Expression.get("b")), PropertyFactory.fillExtrusionOpacity(1f))
            .let { if (s.getLayer("pulse-3d") != null) s.addLayerBelow(it, "pulse-3d") else s.addLayer(it) }
        shown = false
    }

    fun clear(s: Style) { if (shown) { shown = false; (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) } }

    private class Way(val track: OnLine.Track, val stops: DoubleArray, val seed: Int, val operator: String) {
        /** The boat of a line: Turyol and Dentur sail small motors, the others the big and small ferries, old and new. */
        fun kind(k: Int): Int = if (Regex("turyol|dentur|prenstur|mavi|beyden").containsMatchIn(operator)) 3 else intArrayOf(0, 1, 0, 2, 0, 1)[(seed + k * 2) % 6]
    }
    private var from: List<IstRail.RLine>? = null
    private var ways: List<Way> = emptyList()
    private fun ways(): List<Way> {
        val l = Ferries.lines(); if (l === from) return ways
        ways = l.mapNotNull { r -> val d = r.dirs.first(); if (d.path.size < 2) null else OnLine.Track(d.path).let { t -> Way(t, DoubleArray(d.stops.size) { i -> t.cum[d.at[i]] }, r.id.hashCode() and 0xffff, Pharmacy.fold(r.operator)) } }
        from = l; return ways
    }

    /** How far along its line a boat is [t] seconds on, and whether it is on its way back: it sails from pier to pier and rests at each. */
    private fun where(w: Way, t: Double): Pair<Double, Boolean> {
        val legs = (1 until w.stops.size).map { (w.stops[it] - w.stops[it - 1]).coerceAtLeast(1.0) }
        val one = legs.sumOf { it / SPEED + REST }
        var q = t % (2 * one); val back = q >= one; if (back) q -= one
        val order = if (back) legs.indices.reversed() else legs.indices
        for (i in order) {
            val a = if (back) w.stops[i + 1] else w.stops[i]; val dir = if (back) -1 else 1
            if (q < REST) return a to back
            q -= REST; val run = legs[i] / SPEED
            // it draws away slowly and comes in slowly
            if (q < run) { val x = q / run; val e = x * x * (3 - 2 * x); return (a + dir * legs[i] * (x * .75 + e * .25)) to back }
            q -= run
        }
        return (if (back) w.stops.first() else w.stops.last()) to back
    }

    /** Draws the boats in view. */
    suspend fun tick(m: org.maplibre.android.maps.MapLibreMap, s: Style, on: LatLngBounds, night: Boolean, fine: Boolean) {
        val boats = withContext(Dispatchers.Default) { runCatching { frame(on, night, fine) }.getOrNull() }
        // a boat is drawn only where the map has water under it: a route's line cuts across a quay or a whole block here and there
        val water = s.layers.filter { (it as? org.maplibre.android.style.layers.FillLayer)?.sourceLayer == "water" }.map { it.id }.toTypedArray()
        val out = JSONArray()
        for ((at, parts) in boats.orEmpty()) if (water.isEmpty() || wet(m, at.first, at.second, water)) parts.forEach { out.put(it) }
        if (out.length() == 0) clear(s) else { shown = true; (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", out).toString()) }
    }

    /** Whether the map shows water at the spot; a spot off the screen cannot be asked and is taken for water. Main thread. */
    private fun wet(m: org.maplibre.android.maps.MapLibreMap, lat: Double, lon: Double, water: Array<String>): Boolean = runCatching {
        val p = m.projection.toScreenLocation(org.maplibre.android.geometry.LatLng(lat, lon))
        p.x < 0 || p.y < 0 || p.x > m.width || p.y > m.height || m.queryRenderedFeatures(p, *water).isNotEmpty()
    }.getOrDefault(true)

    @Synchronized private fun frame(on: LatLngBounds, night: Boolean, fine: Boolean): List<Pair<Pair<Double, Double>, List<JSONObject>>> {
        val now = System.currentTimeMillis() / 1000.0; val all = ArrayList<Pair<Pair<Double, Double>, List<JSONObject>>>(); var n = 0
        fun draw(kind: Int, p: Triple<Double, Double, Double>) {
            val out = ArrayList<JSONObject>()
            val a = Math.toRadians(p.third); val fx = kotlin.math.sin(a); val fy = kotlin.math.cos(a); val kx = kotlin.math.cos(Math.toRadians(p.first)) * 111320.0
            VehicleShapes.boatBoxes(kind, fine) { poly, b, h, c ->
                val ring = JSONArray(); (poly + poly.first()).forEach { q -> ring.put(JSONArray().put(p.second + (fx * q.first + fy * q.second) / kx).put(p.first + (fy * q.first - fx * q.second) / 110540.0)) }
                out.add(JSONObject().put("type", "Feature").put("properties", JSONObject().put("b", b).put("h", h).put("c", if (night) dim(c) else c))
                    .put("geometry", JSONObject().put("type", "Polygon").put("coordinates", JSONArray().put(ring))))
            }
            all += (p.first to p.second) to out
        }
        val la = 60 / 110540.0; val lo = 80 / 111320.0; val taken = ArrayList<Pair<Double, Double>>()
        for (w in ways()) for (k in 0..(if (w.track.cum.last() > 5000) 1 else 0)) {
            if (n >= MAX) break
            val (m, back) = where(w, now + w.seed * 7.0 + k * (w.track.cum.last() / SPEED))
            // it keeps to the right of its way, so two boats pass each other
            // at a pier it lies on the line itself: kept to the side there it stood on the quay
            val p = w.track.at(m, back, 22.0 * (w.stops.minOf { kotlin.math.abs(it - m) } / 250.0).coerceIn(0.0, 1.0))
            if (p.first !in on.latitudeSouth - la..on.latitudeNorth + la || p.second !in on.longitudeWest - lo..on.longitudeEast + lo) continue
            if (taken.any { Tekulas.m(it.first, it.second, p.first, p.second) < 65 }) continue
            taken += p.first to p.second; n++
            draw(w.kind(k), p)
        }
        // a fishing boat rocking off the way of the ferries, far from the piers
        for (w in ways()) if (n < MAX + 3 && w.seed % 2 == 0 && w.track.cum.last() > 1500) {
            val q = w.track.at(w.track.cum.last() * (.4 + (w.seed % 20) / 100.0) + 14 * kotlin.math.sin(now / 40 + w.seed), false, 130.0 + w.seed % 60)
            if (q.first !in on.latitudeSouth..on.latitudeNorth || q.second !in on.longitudeWest..on.longitudeEast) continue
            n++; draw(4, Triple(q.first, q.second, (w.seed % 360 + 12 * kotlin.math.sin(now / 9 + w.seed) + 360) % 360))
        }
        return all
    }

    /** At night the hull is dim and the windows are lit. */
    private fun dim(c: String): String {
        if (c == "#16202A") return "#FFDF9A"
        val v = c.drop(1).toInt(16)
        return String.format(Locale.US, "#%02X%02X%02X", (v shr 16 and 255) * 50 / 100, (v shr 8 and 255) * 50 / 100, (v and 255) * 56 / 100)
    }
}
