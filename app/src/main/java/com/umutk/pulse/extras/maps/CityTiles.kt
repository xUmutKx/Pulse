package com.umutk.pulse.extras.maps

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

/**
 * The map's own data round a place, always read from its deepest level (14). One level up the data glues every quarter into a few huge shapes
 * (4695 buildings of Cağaloğlu become 101), so a city built from whatever the map happened to have loaded turned into one roof when zoomed out.
 * Read here, the buildings, streets and places are the same at every zoom. Tiles are kept on the phone for two weeks.
 */
internal object CityTiles {
    /** One thing on the map: [kind] 1 points, 2 lines, 3 areas; [parts] are its pieces, each a list of rings (or one line) as lon, lat, lon, lat. */
    class Shape(val kind: Int, val parts: List<List<DoubleArray>>, val tags: Map<String, Any>) {
        fun text(k: String) = tags[k]?.toString() ?: ""
        fun num(k: String, or: Double) = (tags[k] as? Number)?.toDouble() ?: or
    }
    /** The only tags anything reads; a place in Helsinki or Brussels carries its name in dozens of languages. */
    private val TAGS = setOf("class", "subclass", "brunnel", "name", "render_height", "render_min_height", "hide_3d", "oneway", "colour")
    private val WANTED = setOf("building", "transportation", "poi", "water", "park", "landcover", "landuse", "waterway")

    /** Everything within reach of a place. */
    class City(private val tiles: List<Map<String, List<Shape>>>, val whole: Boolean) {
        fun layer(n: String): List<Shape> = tiles.flatMap { it[n].orEmpty() }
        val buildings: List<RawBuilding> by lazy {
            layer("building").flatMap { f -> val h = f.num("render_height", 5.0); val b = f.num("render_min_height", 0.0); val hide = f.tags["hide_3d"] == true
                if (f.kind != 3) emptyList() else f.parts.map { p -> RawBuilding(p[0], p.drop(1), h, b, hide, f.text("colour")) } }
        }
        private val grid by lazy {
            val g = HashMap<Long, ArrayList<RawBuilding>>()
            for (b in buildings) { var w = 999.0; var e = -999.0; var s = 999.0; var n = -999.0
                for (i in 0 until b.ring.size / 2) { val x = b.ring[i * 2]; val y = b.ring[i * 2 + 1]; if (x < w) w = x; if (x > e) e = x; if (y < s) s = y; if (y > n) n = y }
                for (x in floor(w / CELL).toInt()..floor(e / CELL).toInt()) for (y in floor(s / CELL).toInt()..floor(n / CELL).toInt()) g.getOrPut(key(x, y)) { ArrayList(8) }.add(b) }
            g
        }
        private fun key(x: Int, y: Int) = (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL)
        private fun hit(x: Double, y: Double) = grid[key(floor(x / CELL).toInt(), floor(y / CELL).toInt())]?.any { b -> inRing(x, y, b.ring) && b.holes.none { inRing(x, y, it) } } == true
        /** Whether a building stands at the place or within [pad] metres of it: nothing that belongs on the street goes there. */
        fun built(lon: Double, lat: Double, pad: Double = 0.0): Boolean {
            if (hit(lon, lat)) return true; if (pad <= 0) return false
            val dy = pad / 110540.0; val dx = pad / (111320.0 * cos(Math.toRadians(lat)))
            return hit(lon - dx, lat) || hit(lon + dx, lat) || hit(lon, lat - dy) || hit(lon, lat + dy)
        }
    }
    private const val CELL = .0006
    fun inRing(x: Double, y: Double, r: DoubleArray): Boolean { var c = false; val n = r.size / 2; var j = n - 1
        for (i in 0 until n) { val yi = r[i * 2 + 1]; val yj = r[j * 2 + 1]; if ((yi > y) != (yj > y) && x < (r[j * 2] - r[i * 2]) * (y - yi) / (yj - yi) + r[i * 2]) c = !c; j = i }
        return c }

    // ---------------------------------------------------------------- fetching

    private const val N = 16384.0   // tiles across the world at level 14
    private const val DAY = 86_400_000L
    // the tiles are smaller the farther north: the same place is 9 of them in İstanbul and 16 in Helsinki. With room for 12, every look at Helsinki read all of them again.
    private val memory = LinkedHashMap<Long, Map<String, List<Shape>>>(32, .75f, true); private val sizes = HashMap<Long, Int>(); private var held = 0
    private fun keep(k: Long, d: Map<String, List<Shape>>, size: Int) = synchronized(memory) {
        memory[k] = d; held += size - (sizes.put(k, size) ?: 0); val i = memory.keys.iterator()
        while (i.hasNext() && (memory.size > 25 || held > ROOM && memory.size > 1)) { val o = i.next(); if (o == k) break; i.remove(); held -= sizes.remove(o) ?: 0 }
    }
    /** Unpacked bytes of tiles kept in memory. */
    private const val ROOM = 12_000_000
    /** The phone runs short of memory: the tiles go (they are still on the phone). */
    fun forget() = synchronized(memory) { memory.clear(); sizes.clear(); held = 0 }
    private val pool by lazy { Executors.newFixedThreadPool(4) { r -> Thread(r, "city-tiles").apply { priority = Thread.NORM_PRIORITY - 1; isDaemon = true } } }
    @Volatile private var template: String? = null

    private fun get(u: String): ByteArray {
        val c = URL(u).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 15000; c.setRequestProperty("Accept-Encoding", "gzip")
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }.let(::plain)
        } finally { c.disconnect() }
    }
    private fun plain(b: ByteArray) = if (b.size > 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) GZIPInputStream(b.inputStream()).use { it.readBytes() } else b

    /** Where the tiles are; the address holds the date of the data, so it is asked again once a day and when a tile is gone. */
    @Synchronized private fun address(dir: File, again: Boolean): String {
        val f = File(dir, "address")
        if (!again) { template?.let { return it }; if (f.exists() && System.currentTimeMillis() - f.lastModified() < DAY) f.readText().takeIf { it.startsWith("https://") }?.let { template = it; return it } }
        val j = String(get("https://tiles.openfreemap.org/planet"))
        val t = Regex("\"(https://[^\"]*\\{z\\}/\\{x\\}/\\{y\\}[^\"]*)\"").find(j)?.groupValues?.get(1) ?: throw java.io.IOException("no tiles")
        template = t; dir.mkdirs(); f.writeText(t); return t
    }

    private fun key(x: Int, y: Int) = (x.toLong() shl 32) or y.toLong()
    private fun tile(dir: File, x: Int, y: Int): Map<String, List<Shape>>? {
        synchronized(memory) { memory[key(x, y)]?.let { return it } }
        val flat = plain(bytes(dir, x, y) ?: return null)
        val d = runCatching { read(flat, x, y) }.getOrElse { File(dir, "${x}_$y.pbf").delete(); return null }
        keep(key(x, y), d, flat.size)
        return d
    }

    /** Only the places of one square (its stops are among them): none of the buildings and streets are read for it. Null when it cannot be had. Blocking. */
    fun places(dir: File, x: Int, y: Int): List<Shape>? {
        synchronized(memory) { memory[key(x, y)]?.let { return it["poi"].orEmpty() } }
        val b = bytes(dir, x, y) ?: return null
        return runCatching { read(b, x, y, setOf("poi"))["poi"].orEmpty() }.getOrNull()
    }

    /** A tile as it came: from the phone while it is young, else from the net; the old one when the net has none. */
    private fun bytes(dir: File, x: Int, y: Int): ByteArray? {
        val f = File(dir, "${x}_$y.pbf"); val old = f.exists()
        return if (old && System.currentTimeMillis() - f.lastModified() < 14 * DAY) f.readBytes() else runCatching {
            fun ask(again: Boolean) = get(address(dir, again).replace("{z}", "14").replace("{x}", "$x").replace("{y}", "$y"))
            val b = try { ask(false) } catch (_: java.io.FileNotFoundException) { ask(true) } catch (e: java.io.IOException) { if (e.message.orEmpty().startsWith("HTTP 4")) ask(true) else throw e }
            dir.mkdirs(); val t = File(dir, f.name + "." + Thread.currentThread().id); t.writeBytes(b); if (!t.renameTo(f)) t.delete(); b
        }.getOrElse { if (old) f.readBytes() else null }
    }

    /** The place and [reach] metres round it, or null when the tile under it is neither on the phone nor to be had. Blocking. */
    fun around(dir: File, lat: Double, lon: Double, reach: Double, waitMs: Long = 30_000L): City? {
        val gx = (lon + 180) / 360 * N; val r = Math.toRadians(lat); val gy = (1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * N
        val d = reach / (40075016.7 * cos(r) / N)
        val spots = ArrayList<IntArray>(); for (x in floor(gx - d).toInt()..floor(gx + d).toInt()) for (y in floor(gy - d).toInt()..floor(gy + d).toInt()) spots += intArrayOf(x, y)
        spots.sortBy { abs(it[0] + .5 - gx) + abs(it[1] + .5 - gy) }
        // all of them share one stretch of time: one slow tile held the caller for minutes. A tile that is late goes on downloading and is there next time.
        val until = System.currentTimeMillis() + waitMs
        val got = spots.map { p -> pool.submit(Callable { tile(dir, p[0], p[1]) }) }.map { f -> runCatching { f.get((until - System.currentTimeMillis()).coerceAtLeast(1L), java.util.concurrent.TimeUnit.MILLISECONDS) }.getOrNull() }
        if (got.firstOrNull() == null) return null
        trim(dir)
        return City(got.filterNotNull(), got.none { it == null })
    }
    /** The tiles round a place one is on the way to are read or fetched meanwhile; nobody waits for them. */
    fun warm(dir: File, lat: Double, lon: Double, reach: Double) { val gx = (lon + 180) / 360 * N; val r = Math.toRadians(lat); val gy = (1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * N; val d = reach / (40075016.7 * cos(r) / N)
        for (x in floor(gx - d).toInt()..floor(gx + d).toInt()) for (y in floor(gy - d).toInt()..floor(gy + d).toInt()) { val k = key(x, y); if (synchronized(memory) { k in memory } || !synchronized(warming) { warming.add(k) }) continue; pool.submit { try { runCatching { tile(dir, x, y) } } finally { synchronized(warming) { warming.remove(k) } } } } }
    private val warming = HashSet<Long>()
    private var trimmed = 0L
    /** At most about 60 MB stay on the phone, the ones used least recently go. */
    private fun trim(dir: File) { val now = System.currentTimeMillis(); if (now - trimmed < 600_000L) return; trimmed = now
        val fs = dir.listFiles { f -> f.name.endsWith(".pbf") } ?: return; var sum = fs.sumOf { it.length() }; for (f in fs.sortedBy { it.lastModified() }) { if (sum < 60_000_000L) break; sum -= f.length(); f.delete() } }

    // ---------------------------------------------------------------- reading a vector tile (Mapbox's open format)

    private class Pb(val b: ByteArray, var p: Int, val end: Int) {
        fun more() = p < end
        fun num(): Long { var r = 0L; var s = 0; while (true) { val c = b[p++].toInt(); r = r or ((c and 127).toLong() shl s); if (c >= 0) return r; s += 7 } }
        fun sub(): Pb { val n = num().toInt(); val q = Pb(b, p, p + n); p += n; return q }
        fun str(): String { val n = num().toInt(); val s = String(b, p, n, Charsets.UTF_8); p += n; return s }
        fun skip(w: Int) { when (w) { 0 -> num(); 1 -> p += 8; 2 -> { val n = num().toInt(); p += n }; 5 -> p += 4; else -> throw IllegalStateException("tile") } }
        fun fix(n: Int): Long { var r = 0L; for (i in 0 until n) r = r or ((b[p + i].toLong() and 255) shl (8 * i)); p += n; return r }
    }

    fun read(raw: ByteArray, tx: Int, ty: Int, wanted: Set<String> = WANTED): Map<String, List<Shape>> {
        val same = HashMap<Map<String, Any>, Map<String, Any>>()   // thousands of streets with the same few tags share them
        val out = HashMap<String, List<Shape>>(); val b = plain(raw); val t = Pb(b, 0, b.size)
        while (t.more()) { val k = t.num().toInt(); if (k shr 3 != 3) { t.skip(k and 7); continue }
            val at = t.sub(); val a = Pb(b, at.p, at.end); var name = ""; var extent = 4096.0; val keys = ArrayList<String>(); val vals = ArrayList<Any>()
            // the names and values come after the shapes that use them, so they are read in a first round
            while (a.more()) { val f = a.num().toInt(); when (f shr 3) {
                1 -> name = a.str(); 3 -> keys += a.str(); 5 -> extent = a.num().toDouble()
                4 -> { val v = a.sub(); var r: Any = ""; while (v.more()) { val q = v.num().toInt(); r = when (q shr 3) { 1 -> v.str(); 2 -> java.lang.Float.intBitsToFloat(v.fix(4).toInt()); 3 -> java.lang.Double.longBitsToDouble(v.fix(8)); 4, 5 -> v.num(); 6 -> v.num().let { (it ushr 1) xor -(it and 1) }; 7 -> v.num() != 0L; else -> { v.skip(q and 7); r } } }; vals += r }
                else -> a.skip(f and 7) } }
            if (name !in wanted) continue
            val list = ArrayList<Shape>(); val l = Pb(b, at.p, at.end)
            while (l.more()) { val f = l.num().toInt(); if (f shr 3 != 2) { l.skip(f and 7); continue }
                val s = l.sub(); val tags = HashMap<String, Any>(); var kind = 0; var geo: Pb? = null
                while (s.more()) { val q = s.num().toInt(); when (q shr 3) {
                    2 -> { val g = s.sub(); while (g.more()) { val i = g.num().toInt(); val v = g.num().toInt(); if (i < keys.size && v < vals.size && keys[i] in TAGS) tags[keys[i]] = vals[v] } }
                    3 -> kind = s.num().toInt(); 4 -> geo = s.sub(); else -> s.skip(q and 7) } }
                geo?.let { list += Shape(kind, shape(it, kind, tx, ty, extent), same.getOrPut(tags) { tags }) } }
            out[name] = list }
        return out
    }

    private fun shape(g: Pb, kind: Int, tx: Int, ty: Int, ext: Double): List<List<DoubleArray>> {
        val out = ArrayList<List<DoubleArray>>(); var part: ArrayList<DoubleArray>? = null; var pts = IntArray(64); var n = 0; var x = 0; var y = 0
        fun lonLat() = DoubleArray(n) { i -> if (i % 2 == 0) (tx + pts[i] / ext) / N * 360 - 180 else Math.toDegrees(atan(sinh(PI * (1 - 2 * (ty + pts[i] / ext) / N)))) }
        fun line() { if (n >= 4 && kind == 2) out += listOf(lonLat()); if (kind == 2) n = 0 }
        while (g.more()) { val c = g.num().toInt(); val times = c ushr 3
            when (c and 7) {
                1, 2 -> { if (c and 7 == 1 && kind != 1) { line(); n = 0 }
                    repeat(times) { val dx = g.num().toInt(); val dy = g.num().toInt(); x += (dx ushr 1) xor -(dx and 1); y += (dy ushr 1) xor -(dy and 1)
                        if (n + 2 > pts.size) pts = pts.copyOf(pts.size * 2); pts[n++] = x; pts[n++] = y
                        if (kind == 1) { out += listOf(lonLat()); n = 0 } } }
                7 -> if (kind == 3 && n >= 6) {
                    var a = 0L; for (i in 0 until n / 2) { val j = (i + 1) % (n / 2); a += pts[i * 2].toLong() * pts[j * 2 + 1] - pts[j * 2].toLong() * pts[i * 2 + 1] }
                    pts = if (n + 2 > pts.size) pts.copyOf(pts.size + 2) else pts; pts[n] = pts[0]; pts[n + 1] = pts[1]; n += 2
                    // an outer ring starts a new area, the others are holes in it
                    if (a > 0 || part == null) { part = arrayListOf(lonLat()); out += part!! } else part!!.add(lonLat()); n = 0 } } }
        line(); return out
    }
}

/** The streets of a [CityTiles.City] as the walks, the parked cars and the fronts of the buildings use them. */
internal object CityRoads {
    /** Pieces of street as lon, lat, lon, lat and how far from its middle the pavement is (0 on a footway). */
    fun lines(c: CityTiles.City): List<DoubleArray> {
        val out = ArrayList<DoubleArray>(); val seen = HashSet<Long>()
        for (f in c.layer("transportation")) {
            if (f.kind != 2 || f.text("brunnel") == "tunnel") continue
            val off = when (f.text("class")) { "path", "pedestrian", "footway" -> 0.0; "minor", "service" -> 4.0; "tertiary" -> 6.0; "secondary" -> 8.5; else -> continue }
            for (p in f.parts) { val l = p[0]; for (i in 0 until l.size / 2 - 1) {
                // tiles overlap at their edges: the same piece only once
                val k = (((l[i * 2] + l[i * 2 + 2]) * 1e5).toLong() shl 32) xor ((l[i * 2 + 1] + l[i * 2 + 3]) * 1e5).toLong()
                if (seen.add(k)) out += doubleArrayOf(l[i * 2], l[i * 2 + 1], l[i * 2 + 2], l[i * 2 + 3], off) } }
        }
        return out
    }
}
