package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.max

/**
 * The famous buildings on the map: the street game's own models ([StreetMarks]) cut into small blocks, so the Eiffel Tower, the Galata
 * Tower, the mosques and the bridges stand there with their own shapes and not as plain boxes. A model is cut once and kept.
 */
internal object MapMarks {
    private const val SRC = "pulse-marks"
    private const val EMPTY = "{\"type\":\"FeatureCollection\",\"features\":[]}"
    const val FROM = 13.2f
    /** How far round the middle of the view the models are put up, in metres. */
    private const val ROUND = 1600.0

    fun install(s: Style) {
        if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, EMPTY, GeoJsonOptions().withMaxZoom(17).withTolerance(0f).withBuffer(16)))
        if (s.getLayer(SRC) == null) s.addLayer(FillExtrusionLayer(SRC, SRC).withProperties(
            PropertyFactory.fillExtrusionColor(Expression.toColor(Expression.get("c"))),
            PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
            PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("b"))),
            PropertyFactory.fillExtrusionOpacity(1f)).apply { minZoom = FROM })
    }

    fun clear(s: Style) { if (shown.isEmpty()) return; shown = ""; (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(EMPTY) }

    private var shown = ""; private var on: Style? = null
    /** The last models cut (the oldest go first: a model is a few thousand lines of text). */
    private val cut = object : LinkedHashMap<String, List<String>>(16, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, List<String>>) = size > 8 }

    suspend fun update(s: Style, at: LatLng, night: Boolean) {
        val near = StreetMarks.near(at.latitude, at.longitude, ROUND)
        val key = near.joinToString("|") { it.name } + night
        if (on === s && key == shown) return
        val json = withContext(Dispatchers.Default) {
            val all = StringBuilder("{\"type\":\"FeatureCollection\",\"features\":[")
            var first = true
            for (m in near) {
                val k = m.name + night
                val features = synchronized(cut) { cut[k] } ?: runCatching { blocks(m, night) }.getOrDefault(emptyList()).also { synchronized(cut) { cut[k] = it } }
                for (f in features) { if (!first) all.append(','); all.append(f); first = false }
            }
            all.append("]}").toString()
        }
        (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(json)
        on = s; shown = key
    }

    /** One run of filled cells in a column: from [lo] to [hi] (levels), in one colour. */
    private data class Run(val lo: Int, val hi: Int, val color: Int)

    private fun blocks(m: SFamed, night: Boolean): List<String> {
        if (m.span != null) return bridge(m, night)
        val mesh = m.mesh(true) { _, _ -> 0f }
        // a tower or a fountain is cut finer than a whole palace
        val cell = (m.reach / 105f).coerceIn(if (m.reach < 30f) .38f else .62f, 2.4f)
        // every triangle of the model marks the cells it goes through
        val filled = HashMap<Long, HashMap<Int, Int>>()
        val a = mesh.a
        fun v(i: Int, k: Int) = Float.fromBits(a[i * SMesh.STRIDE + k])
        fun mark(x: Float, y: Float, z: Float, c: Int) {
            if (z < 0f) return
            val i = floor(x / cell).toInt(); val j = floor(y / cell).toInt()
            filled.getOrPut((i.toLong() shl 32) or (j.toLong() and 0xFFFFFFFFL)) { HashMap() }.put(floor(z / cell).toInt(), c)
        }
        var t = 0
        while (t + 2 < mesh.n / SMesh.STRIDE) {
            val raw = a[t * SMesh.STRIDE + 4]
            // the corners keep red in the low byte; four steps a channel, so that neighbours join into one block
            val colour = ((raw and 0xE0) shl 16) or (raw and 0xE000) or ((raw shr 16) and 0xE0)
            val ax = v(t, 0); val ay = v(t, 1); val az = v(t, 2)
            val bx = v(t + 1, 0) - ax; val by = v(t + 1, 1) - ay; val bz = v(t + 1, 2) - az
            val cx = v(t + 2, 0) - ax; val cy = v(t + 2, 1) - ay; val cz = v(t + 2, 2) - az
            val longest = max(max(kotlin.math.sqrt(bx * bx + by * by + bz * bz), kotlin.math.sqrt(cx * cx + cy * cy + cz * cz)), kotlin.math.sqrt((cx - bx) * (cx - bx) + (cy - by) * (cy - by) + (cz - bz) * (cz - bz)))
            val n = (longest / (cell * .6f)).toInt().coerceIn(1, 400)
            for (p in 0..n) for (q in 0..n - p) {
                val u = p.toFloat() / n; val w = q.toFloat() / n
                mark(ax + bx * u + cx * w, ay + by * u + cy * w, az + bz * u + cz * w, colour)
            }
            t += 3
        }
        // columns into runs, then neighbours with the same run into one rectangle
        val rows = HashMap<Run, HashMap<Int, MutableList<Int>>>()
        for ((key, column) in filled) {
            val i = (key shr 32).toInt(); val j = key.toInt()
            val levels = column.keys.sorted()
            var from = 0
            for (n in 1..levels.size) {
                if (n < levels.size && levels[n] == levels[n - 1] + 1 && column[levels[n]] == column[levels[from]]) continue
                rows.getOrPut(Run(levels[from], levels[n - 1] + 1, column.getValue(levels[from]))) { HashMap() }.getOrPut(j) { ArrayList() }.add(i)
                from = n
            }
        }
        val kx = 111320.0 * cos(Math.toRadians(m.lat)); val ky = 110540.0
        val dim = if (night) .5f else 1f
        val out = ArrayList<String>()
        for ((run, byRow) in rows) {
            // spans along x for every row, then equal spans of rows that follow each other
            val spans = HashMap<Pair<Int, Int>, MutableList<Int>>()
            for ((j, list) in byRow) {
                list.sort()
                var from = 0
                for (n in 1..list.size) if (n == list.size || list[n] != list[n - 1] + 1) { spans.getOrPut(list[from] to list[n - 1] + 1) { ArrayList() }.add(j); from = n }
            }
            val r = ((run.color shr 16 and 255) * dim).toInt(); val g = ((run.color shr 8 and 255) * dim).toInt(); val b = ((run.color and 255) * dim).toInt()
            val c = "#%02x%02x%02x".format(r + 16, g + 16, b + 16)
            for ((span, js) in spans) {
                js.sort()
                var from = 0
                for (n in 1..js.size) if (n == js.size || js[n] != js[n - 1] + 1) {
                    val x0 = span.first * cell; val x1 = span.second * cell; val y0 = js[from] * cell; val y1 = (js[n - 1] + 1) * cell
                    fun p(x: Float, y: Float) = "[" + (m.lon + m.ex(x, y) / kx) + "," + (m.lat + m.ey(x, y) / ky) + "]"
                    out += "{\"type\":\"Feature\",\"properties\":{\"c\":\"$c\",\"b\":${run.lo * cell},\"h\":${run.hi * cell}},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[" +
                        p(x0, y0) + "," + p(x1, y0) + "," + p(x1, y1) + "," + p(x0, y1) + "," + p(x0, y0) + "]]}}"
                    from = n
                }
            }
        }
        return out
    }

    /** A great bridge drawn plainly: a smooth deck, two towers, the cables and what hangs from them. Cut into cubes like the buildings it came out as a row of dots. */
    private fun bridge(m: SFamed, night: Boolean): List<String> {
        val s = m.span ?: return emptyList()
        val kx = 111320.0 * cos(Math.toRadians(m.lat)); val ky = 110540.0; val out = ArrayList<String>()
        fun colour(c: Int, k: Float) = "#%02x%02x%02x".format(((c shr 16 and 255) * k).toInt(), ((c shr 8 and 255) * k).toInt(), ((c and 255) * k).toInt())
        val dim = if (night) .55f else 1f
        fun box(x0: Float, x1: Float, y0: Float, y1: Float, z0: Float, z1: Float, c: String) {
            if (z1 <= 0f || z1 - z0 < .05f) return
            fun p(x: Float, y: Float) = "[" + (m.lon + m.ex(x, y) / kx) + "," + (m.lat + m.ey(x, y) / ky) + "]"
            out += "{\"type\":\"Feature\",\"properties\":{\"c\":\"$c\",\"b\":${max(0f, z0)},\"h\":$z1},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[" +
                p(x0, y0) + "," + p(x1, y0) + "," + p(x1, y1) + "," + p(x0, y1) + "," + p(x0, y0) + "]]}}"
        }
        fun z(y: Float) = s.high(y, 0f, 0f, 0f)
        val h = s.half; val road = colour(0x5A5F66, dim); val edge = colour(0xC9CED2, dim)
        val n = max(24, (s.long * 2 / 14f).toInt())
        for (i in 0 until n) { val a = -s.long + s.long * 2 * i / n; val b = -s.long + s.long * 2 * (i + 1) / n; val za = z(a); val zb = z(b); val lo = min(za, zb); val hi = max(za, zb)
            box(-h + .8f, h - .8f, a, b, lo - 2.6f, hi, road)
            for (q in floatArrayOf(-1f, 1f)) box(if (q < 0) -h else h - .8f, if (q < 0) -h + .8f else h, a, b, lo - 2.6f, hi + 1.1f, edge) }
        val t = StreetBridges.towers(m.name) ?: return out
        val stone = colour(t.stone, dim); val rope = colour(t.glow, if (night) 1f else .8f)
        for (y in floatArrayOf(t.a, t.b)) { for (q in floatArrayOf(-1f, 1f)) { val x = q * (h + 3.2f); box(x - 2.6f, x + 2.6f, y - 3.6f, y + 3.6f, 0f, t.top, stone) }
            for (zz in floatArrayOf(z(y) - 7f, t.top - 7f)) box(-h - .7f, h + .7f, y - 2.4f, y + 2.4f, zz, zz + 4f, stone) }
        val mid = (t.a + t.b) / 2; val half = (t.b - t.a) / 2; val low = z(mid) + 3.5f; val head = t.top - 1f
        fun cable(y: Float) = low + (head - low) * ((y - mid) / half) * ((y - mid) / half)
        for (q in floatArrayOf(-1f, 1f)) { val x0 = q * (h + .4f) - .7f; val x1 = q * (h + .4f) + .7f
            fun run(from: Float, to: Float, at: (Float) -> Float) { val k = max(1, (abs(to - from) / 6f).toInt()); for (i in 0 until k) { val a = from + (to - from) * i / k; val b = from + (to - from) * (i + 1) / k; val za = at(a); val zb = at(b); box(x0, x1, min(a, b), max(a, b), min(za, zb) - .7f, max(za, zb) + .7f, rope) } }
            run(t.a, t.b, ::cable)
            for ((tower, end) in listOf(t.a to -s.long, t.b to s.long)) run(tower, end) { y -> val f = (y - tower) / (end - tower); head + (z(end) + 1f - head) * f }
            val k = max(2, ((t.b - t.a) / 26f).toInt()); for (i in 1 until k) { val y = t.a + (t.b - t.a) * i / k; box(x0 + .45f, x1 - .45f, y - .25f, y + .25f, z(y), cable(y), edge) } }
        return out
    }

    /** Whether the point lies in what a famous building stands on: no plain box, wall or roof is drawn there, or it covers the model. */
    fun covered(lon: Double, lat: Double): Boolean = StreetMarks.near(lat, lon, 700.0).any { m ->
        m.covers(((lon - m.lon) * 111320.0 * cos(Math.toRadians(m.lat))).toFloat(), ((lat - m.lat) * 110540.0).toFloat())
    }

    /** The middles (lon, lat) of the models in view: a building drawn round one of them is left out too. */
    fun middles(at: LatLng): List<DoubleArray> = StreetMarks.near(at.latitude, at.longitude, ROUND).filter { it.gone.isNotEmpty() }.map { doubleArrayOf(it.lon, it.lat) }

    /** Circles (lon, lat, metres) over what the models stand on: nothing is set down there. */
    fun taken(at: LatLng): List<DoubleArray> = StreetMarks.near(at.latitude, at.longitude, ROUND).flatMap { m ->
        val kx = 111320.0 * cos(Math.toRadians(m.lat))
        m.gone.map { g -> doubleArrayOf(m.lon + m.ex(g[0], g[1]) / kx, m.lat + m.ey(g[0], g[1]) / 110540.0, max(g[2], g[3]) * 1.05) }
    }
}
