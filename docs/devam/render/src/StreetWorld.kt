package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** What stops whoever walks: pieces of wall in a grid of 8 m squares, so only the ones at hand are asked. */
internal class SWalls {
    var a = FloatArray(4096); var n = 0; private val grid = HashMap<Long, IntArray>(); private val fill = HashMap<Long, Int>()
    private fun key(x: Int, y: Int) = (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL)
    fun add(x0: Float, y0: Float, x1: Float, y1: Float) { if (n + 4 > a.size) a = a.copyOf(a.size * 2); val i = n; a[n++] = x0; a[n++] = y0; a[n++] = x1; a[n++] = y1
        for (gx in floor((min(x0, x1) - .4f) / 8).toInt()..floor((max(x0, x1) + .4f) / 8).toInt()) for (gy in floor((min(y0, y1) - .4f) / 8).toInt()..floor((max(y0, y1) + .4f) / 8).toInt()) { val k = key(gx, gy); var l = grid[k] ?: IntArray(8); val m = fill[k] ?: 0; if (m == l.size) l = l.copyOf(m * 2); l[m] = i; grid[k] = l; fill[k] = m + 1 } }
    fun box(x: Float, y: Float, sx: Float, sy: Float) = block(x, y, 1f, 0f, sx, sy)
    fun block(x: Float, y: Float, ux: Float, uy: Float, sx: Float, sy: Float) { val ax = ux * sx / 2; val ay = uy * sx / 2; val bx = -uy * sy / 2; val by = ux * sy / 2
        add(x - ax - bx, y - ay - by, x + ax - bx, y + ay - by); add(x + ax - bx, y + ay - by, x + ax + bx, y + ay + by); add(x + ax + bx, y + ay + by, x - ax + bx, y - ay + by); add(x - ax + bx, y - ay + by, x - ax - bx, y - ay - by) }
    /** Moves the round body at at[0], at[1] of [r] out of every wall it stands too close to; true when it touched one. */
    fun push(at: FloatArray, r: Float): Boolean { var hit = false
        for (pass in 0 until 2) { val k = key(floor(at[0] / 8).toInt(), floor(at[1] / 8).toInt()); val l = grid[k] ?: return hit; val m = fill[k] ?: 0
            for (j in 0 until m) { val i = l[j]; val x0 = a[i]; val y0 = a[i + 1]; val dx = a[i + 2] - x0; val dy = a[i + 3] - y0; val q = dx * dx + dy * dy; val t = if (q < 1e-6f) 0f else (((at[0] - x0) * dx + (at[1] - y0) * dy) / q).coerceIn(0f, 1f)
                val ox = at[0] - x0 - dx * t; val oy = at[1] - y0 - dy * t; val d = ox * ox + oy * oy; if (d < r * r && d > 1e-8f) { val e = sqrt(d); at[0] += ox / e * (r - e); at[1] += oy / e * (r - e); hit = true } } }
        return hit }
}

internal class SBuilding(val p: FloatArray, val kind: String, val name: String, val height: Float, val levels: Int, val seed: Int, val tags: Map<String, String>) {
    var x0 = 1e9f; var y0 = 1e9f; var x1 = -1e9f; var y1 = -1e9f; var mx = 0f; var my = 0f; val area: Float
    init { var s = 0f; val n = p.size / 2; for (i in 0 until n) { val j = (i + 1) % n; val x = p[i * 2]; val y = p[i * 2 + 1]; s += x * p[j * 2 + 1] - p[j * 2] * y; x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y); mx += x / n; my += y / n }; area = abs(s) / 2 }
    fun has(x: Float, y: Float): Boolean { if (x < x0 || x > x1 || y < y0 || y > y1) return false; var r = false; val n = p.size / 2; var j = n - 1
        for (i in 0 until n) { val yi = p[i * 2 + 1]; val yj = p[j * 2 + 1]; if ((yi > y) != (yj > y) && x < (p[j * 2] - p[i * 2]) * (y - yi) / (yj - yi) + p[i * 2]) r = !r; j = i }
        return r }
}
/** A door one can go in by: a building's own, or one of the shops in it. */
internal class SDoor(val b: SBuilding, val kind: String, val name: String, val wall: Int, val at: Float, val w: Float, val x: Float, val y: Float, val nx: Float, val ny: Float) { var sign = -1; val seed get() = StreetShapes.mix(b.seed, (at * 10).toInt() + wall * 97) }
internal class SRoad(val p: FloatArray, val w: Float, val cars: Boolean, val walk: Boolean, val oneway: Boolean, val stone: Boolean, val rank: Int, val name: String)
internal class SParked(val type: Int, val tint: Int, val x: Float, val y: Float, val head: Float)
internal class SSign(val text: String, val bg: Int, val fg: Int) { /** How much of its 8:1 cell the text needs. */ val part: Float get() = ((text.length * 25f + 40f) / 512f).coerceIn(.3f, 1f) }
internal class SStop(val x: Float, val y: Float, val name: String, val nx: Float, val ny: Float)
/** A square of the street that is drawn or left out as one. */
internal class SChunk(val x: Float, val y: Float, val first: Int, val count: Int)

/** A stream or canal: its middle line, how wide it is, and whether its banks are left wild. */
internal class SCanal(val p: FloatArray, val w: Float, val wild: Boolean)

internal class SWorld(val ground: SMesh, val pools: SMesh, val solid: SMesh, val chunks: List<SChunk>, val far: SMesh, val walls: SWalls, val buildings: List<SBuilding>, val doors: List<SDoor>, val roads: List<SRoad>, val parked: List<SParked>,
    val signs: List<SSign>, val stops: List<SStop>, val seats: List<SSpot>, val cx: Float, val cy: Float, val sea: Boolean, val rough: Boolean, val water: List<FloatArray> = emptyList(), val canals: List<SCanal> = emptyList()) {
    fun free(x: Float, y: Float) = buildings.none { it.has(x, y) }
}

/** The real street round a point, from OpenStreetMap: near it every wall, shop, balcony and tree, farther only the shapes of the town. */
internal object StreetWorld {
    private class Thing(val t: Map<String, String>, val p: FloatArray, val node: Boolean) { fun s(k: String) = t[k] ?: ""; fun has(k: String) = k in t }
    private const val NEAR = 175f
    private val mix = StreetShapes::mix

    fun shade(c: Int, f: Float) = (min(255f, (c shr 16 and 255) * f).toInt() shl 16) or (min(255f, (c shr 8 and 255) * f).toInt() shl 8) or min(255f, (c and 255) * f).toInt()
    fun kindOf(t: Map<String, String>): String {
        fun s(k: String) = t[k] ?: ""
        val a = s("amenity"); val sh = s("shop"); val b = s("building"); val h = s("tourism")
        return when {
            a == "restaurant" || a == "fast_food" || a == "food_court" -> "restaurant"
            a == "cafe" || a == "bar" || a == "pub" || a == "ice_cream" || sh == "bakery" || sh == "pastry" || sh == "coffee" || sh == "confectionery" -> "cafe"
            a == "pharmacy" || sh == "chemist" -> "pharmacy"
            h == "hotel" || h == "hostel" || h == "guest_house" || h == "apartment" || h == "motel" || b == "hotel" -> "hotel"
            a == "hospital" || a == "clinic" || a == "doctors" || a == "dentist" || b == "hospital" -> "hospital"
            a == "school" || a == "university" || a == "college" || a == "kindergarten" || a == "library" || b == "school" || b == "university" -> "school"
            a == "place_of_worship" || b == "mosque" || b == "church" -> if (s("religion") == "christian" || b == "church") "church" else "mosque"
            sh == "supermarket" || sh == "convenience" || sh == "greengrocer" || sh == "grocery" || sh == "butcher" -> "market"
            sh.isNotEmpty() && sh != "vacant" || b == "retail" || b == "supermarket" || b == "commercial" || b == "kiosk" -> "shop"
            a == "bank" || a == "townhall" || a == "police" || a == "post_office" || a == "courthouse" || a == "community_centre" || "office" in t || b == "office" || b == "public" -> "office"
            else -> "home"
        }
    }
    fun kindName(k: String) = when (k) {
        "restaurant" -> tr("Restaurant", "Restoran"); "cafe" -> tr("Café", "Kafe"); "pharmacy" -> tr("Pharmacy", "Eczane"); "hotel" -> tr("Hotel", "Otel"); "hospital" -> tr("Hospital", "Hastane"); "market" -> tr("Market", "Market")
        "school" -> tr("School", "Okul"); "mosque" -> tr("Mosque", "Cami"); "church" -> tr("Church", "Kilise"); "shop" -> tr("Shop", "Dükkan"); "office" -> tr("Office", "Ofis"); else -> tr("Home", "Ev")
    }
    /** The board over a shop: the colours people know the big names by, else quiet ones by its kind. */
    private fun board(name: String, kind: String, seed: Int): SSign {
        val n = name.lowercase(java.util.Locale("tr")); fun s(bg: Int, fg: Int = 0xFFFFFF) = SSign(name.ifBlank { kindName(kind) }, bg, fg)
        return when {
            "migros" in n -> s(0x3A3E44, 0xFF7A1A); "starbucks" in n -> s(0x20262A); "burger king" in n -> s(0xF5EBDC, 0xD62300); "domino" in n -> s(0x006491); "mcdonald" in n -> s(0xC8102E, 0xFFC72C); "bim" == n || "bi̇m" in n || n.startsWith("bim ") -> s(0xD9232E)
            "a101" in n -> s(0x1FA5B8); "şok" in n -> s(0xFFD400, 0xE30613); "carrefour" in n -> s(0x1E5AA8); "ptt" in n -> s(0xFFCC00, 0x1A2B5F); "petrol ofisi" in n -> s(0xD71920); "opet" in n -> s(0x1D3F91); "shell" in n -> s(0xFFD500, 0xDD1D21); "vodafone" in n -> s(0xE60000); "turkcell" in n -> s(0xFFC900, 0x1A3C78)
            "türk telekom" in n -> s(0x00AEEF); "ziraat" in n -> s(0xD5000F); "garanti" in n -> s(0x00854A); "iş bank" in n -> s(0x1C2F6B); "akbank" in n -> s(0xDC0005); "hyundai" in n -> s(0x3B2A22); "yemek" in n -> s(0xEA004B); "simit sarayı" in n -> s(0xC8232C); "gratis" in n -> s(0x5B2D8E); "watsons" in n -> s(0x00A2B1)
            kind == "pharmacy" -> s(0xC4161C); kind == "office" -> s(0x2E3742); kind == "hotel" -> s(0x1F2A44, 0xF0D9A0); kind == "hospital" -> s(0x1E7FA8); kind == "school" -> s(0x2F5D8A); kind == "mosque" -> s(0x1D6A5A); kind == "market" -> s(0x2F7D3A)
            else -> when (seed % 7) { 0 -> s(0x23272C); 1 -> s(0x4A2A1A, 0xF2D9A8); 2 -> s(0x7A1E1E); 3 -> s(0xF1EDE4, 0x23272C); 4 -> s(0x1F3B2D, 0xF4E7C5); 5 -> s(0x2A3F5F); else -> s(0x111214, 0xF2B705) } }
    }

    // ------------------------------------------------------------ the data

    private fun json(kx: Double, ky: Double, lat0: Double, lon0: Double, txt: String): List<Thing> { val els = JSONObject(txt).getJSONArray("elements"); val out = ArrayList<Thing>(els.length())
        for (i in 0 until els.length()) { val e = els.getJSONObject(i); val o = e.optJSONObject("tags") ?: continue; val t = HashMap<String, String>(); for (k in o.keys()) t[k] = o.optString(k)
            if (e.optString("type") == "node") out += Thing(t, floatArrayOf(((e.getDouble("lon") - lon0) * kx).toFloat(), ((e.getDouble("lat") - lat0) * ky).toFloat()), true)
            else { val g = e.optJSONArray("geometry") ?: continue; val p = FloatArray(g.length() * 2); var n = 0
                for (j in 0 until g.length()) { val q = g.optJSONObject(j) ?: continue; val x = ((q.getDouble("lon") - lon0) * kx).toFloat(); val y = ((q.getDouble("lat") - lat0) * ky).toFloat(); if (n >= 2 && abs(p[n - 2] - x) < .02f && abs(p[n - 1] - y) < .02f) continue; p[n++] = x; p[n++] = y }
                if (n >= 4) out += Thing(t, p.copyOf(n), false) } }
        return out }

    /** The full map of a place came after the town had to be built without it. */
    @Volatile var late = false
    /** The phone's own copy, else Overpass for at most [wait] milliseconds (a slower answer is kept, and [late] says that it is there). */
    private fun ask(dir: File?, lat: Double, lon: Double, wait: Long): String? {
        val at = "%.5f,%.5f".format(java.util.Locale.US, lat, lon); val f = dir?.let { File(File(it, "street").apply { mkdirs() }, "s_$at.json") }
        if (f != null && f.exists() && System.currentTimeMillis() - f.lastModified() < 21 * 86_400_000L) return f.readText()
        var got: String? = null
        val th = Thread({ runCatching {
            val r = Overpass.query("[out:json][timeout:25];(way[building](around:215,$at);way[highway](around:260,$at);way[leisure~\"park|garden|pitch|playground\"](around:230,$at);way[natural~\"water|grassland|scrub|wood|sand|beach\"](around:230,$at);way[landuse~\"grass|forest|meadow|cemetery\"](around:230,$at);" +
                "way[amenity~\"parking|fuel\"](around:215,$at);way[waterway~\"river|stream|canal|drain|ditch\"](around:230,$at);way[railway~\"^(rail|light_rail|tram|narrow_gauge)$\"](around:230,$at);node[amenity](around:215,$at);node[shop](around:215,$at);node[tourism](around:215,$at);node[office](around:215,$at);node[natural=tree](around:200,$at);node[highway~\"bus_stop|crossing|traffic_signals|street_lamp\"](around:215,$at););out body geom;", 25000)
            if (f != null) { val t = File(f.path + ".new"); t.writeText(r); t.renameTo(f) }; got = r } }, "street-osm").apply { isDaemon = true; start() }
        th.join(wait); if (got == null && th.isAlive) Thread({ runCatching { th.join(30_000) }; if (got != null) late = true }, "street-late").apply { isDaemon = true; start() }; return got ?: f?.takeIf { it.exists() }?.readText()
    }

    /** The map's own tiles as the same kind of things: the whole town round the point, and all there is when Overpass does not answer. */
    private fun town(c: CityTiles.City, kx: Double, ky: Double, lat0: Double, lon0: Double): List<Thing> { val out = ArrayList<Thing>()
        fun pts(l: DoubleArray) = FloatArray(l.size) { i -> if (i % 2 == 0) ((l[i] - lon0) * kx).toFloat() else ((l[i] - lat0) * ky).toFloat() }
        for (b in c.buildings) if (!b.outline) out += Thing(mapOf("building" to "yes", "height" to "%.1f".format(java.util.Locale.US, b.height)), pts(b.ring), false)
        for (s in c.layer("transportation")) if (s.kind == 2 && s.text("brunnel") != "tunnel") { val h = when (s.text("class")) { "motorway", "trunk", "primary", "secondary", "tertiary" -> s.text("class"); "minor" -> "residential"; "service" -> "service"; "path", "pedestrian" -> if (s.text("subclass") == "pedestrian") "pedestrian" else "footway"; else -> "" }
            if (h.isNotEmpty()) for (p in s.parts) out += Thing(mapOf("highway" to h, "oneway" to if (s.text("oneway") == "1") "yes" else "no"), pts(p[0]), false) }
        for (s in c.layer("transportation")) if (s.kind == 2 && s.text("class") in setOf("rail", "transit") && s.text("brunnel") != "tunnel") for (p in s.parts) out += Thing(mapOf("railway" to s.text("subclass").ifBlank { "rail" }), pts(p[0]), false)
        for (s in c.layer("transportation")) if (s.kind == 2 && s.text("class") == "pier") for (p in s.parts) out += Thing(mapOf("highway" to "pier"), pts(p[0]), false)
        for (s in c.layer("waterway")) if (s.kind == 2) for (p in s.parts) out += Thing(mapOf("waterway" to s.text("class").ifBlank { "stream" }, "tunnel" to if (s.text("brunnel") == "tunnel") "yes" else ""), pts(p[0]), false)
        for (s in c.layer("poi")) if (s.kind == 1) { val sub = s.text("subclass"); val cl = s.text("class"); val k = when (cl) { "shop", "grocery", "clothing_store", "bakery" -> "shop"; "lodging" -> "tourism"; "office" -> "office"; else -> "amenity" }
            for (p in s.parts) out += Thing(mapOf(k to sub, "name" to s.text("name")) + (if (cl == "bus") mapOf("highway" to "bus_stop") else emptyMap()), pts(p[0]), true) }
        for (s in c.layer("landcover") + c.layer("park")) if (s.kind == 3) { val k = s.text("class"); val v = when (k) { "grass" -> "landuse" to "grass"; "wood" -> "natural" to "wood"; "sand" -> "natural" to "sand"; else -> null } ?: continue; for (p in s.parts) out += Thing(mapOf(v), pts(p[0]), false) }
        for (s in c.layer("water")) if (s.kind == 3) for (p in s.parts) { out += Thing(mapOf("natural" to "water", "class" to s.text("class")), pts(p[0]), false); for (h in p.drop(1)) out += Thing(mapOf("natural" to "island"), pts(h), false) }
        return out }

    /** A closed outline without its doubled last corner and without corners that are none, counter-clockwise; null when it is no outline. */
    private fun ring(p0: FloatArray, tidy: Boolean): FloatArray? {
        var p = p0; var n = p.size / 2; if (n > 3 && StreetShapes.close(p[0], p[(n - 1) * 2]) && StreetShapes.close(p[1], p[(n - 1) * 2 + 1])) n--
        if (n < 3) return null
        if (tidy && n > 4) { val o = FloatArray(n * 2); var m = 0; for (i in 0 until n) { val a = (i + n - 1) % n; val b = (i + 1) % n; val ax = p[i * 2] - p[a * 2]; val ay = p[i * 2 + 1] - p[a * 2 + 1]; val bx = p[b * 2] - p[i * 2]; val by = p[b * 2 + 1] - p[i * 2 + 1]; val s = abs(ax * by - ay * bx) / (hypot(ax, ay) * hypot(bx, by)).coerceAtLeast(1e-6f); if (s > .06f || ax * bx + ay * by < 0) { o[m++] = p[i * 2]; o[m++] = p[i * 2 + 1] } }; if (m >= 8) { p = o; n = m / 2 } }
        var s = 0f; for (i in 0 until n) { val j = (i + 1) % n; s += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }
        if (abs(s) < 4f) return null
        return if (s >= 0) p.copyOf(n * 2) else FloatArray(n * 2) { i -> p[(n - 1 - i / 2) * 2 + i % 2] }
    }
    /** An outline cut to a square of [r] metres round a point. */
    private fun cut(p0: FloatArray, cx: Float, cy: Float, r: Float): FloatArray { var p = p0
        for (side in 0 until 4) { val o = ArrayList<Float>(p.size + 8); val n = p.size / 2; if (n == 0) return p
            fun d(i: Int) = when (side) { 0 -> p[i * 2] - (cx - r); 1 -> cx + r - p[i * 2]; 2 -> p[i * 2 + 1] - (cy - r); else -> cy + r - p[i * 2 + 1] }
            for (i in 0 until n) { val j = (i + 1) % n; val a = d(i); val b = d(j); if (a >= 0) { o += p[i * 2]; o += p[i * 2 + 1] }; if ((a >= 0) != (b >= 0)) { val t = a / (a - b); o += p[i * 2] + (p[j * 2] - p[i * 2]) * t; o += p[i * 2 + 1] + (p[j * 2 + 1] - p[i * 2 + 1]) * t } }
            p = o.toFloatArray() }
        return p }

    // ------------------------------------------------------------ building the street

    /** The street round [cx],[cy] (metres from the start point); throws when neither map answers. Blocking. */
    fun load(dir: File?, lat0: Double, lon0: Double, cx0: Float, cy0: Float, first: Boolean = false): SWorld {
        val kx = 111320.0 * cos(Math.toRadians(lat0)); val ky = 110540.0
        // the asked places lie on a net of about 60 m, so a street walked again comes from the phone
        val lat = Math.round((lat0 + cy0 / ky) * 1800) / 1800.0; val lon = Math.round((lon0 + cx0 / kx) * 1400) / 1400.0
        val cx = ((lon - lon0) * kx).toFloat(); val cy = ((lat - lat0) * ky).toFloat()
        // both maps are asked at once; the first town does not wait long for the slow one
        val asked = java.util.concurrent.FutureTask { ask(dir, lat, lon, if (first) 3500L else 9000L) }; Thread(asked, "street-ask").start()
        val city = dir?.let { runCatching { CityTiles.around(File(it, "city14"), lat, lon, 700.0) }.getOrNull() }
        val near = runCatching { asked.get() }.getOrNull()?.let { runCatching { json(kx, ky, lat0, lon0, it) }.getOrNull() }
        val wide = city?.let { town(it, kx, ky, lat0, lon0) } ?: emptyList()
        if (near == null && wide.isEmpty()) throw java.io.IOException("no map")
        return build(near ?: wide, wide, near == null, cx, cy, lat0, lon0)
    }
    /** The same from given texts, for trying it out. */
    fun of(osm: String, city: CityTiles.City?, lat0: Double, lon0: Double): SWorld { val kx = 111320.0 * cos(Math.toRadians(lat0)); val ky = 110540.0; return build(json(kx, ky, lat0, lon0, osm), city?.let { town(it, kx, ky, lat0, lon0) } ?: emptyList(), false, 0f, 0f, lat0, lon0) }

    private fun build(things: List<Thing>, wide: List<Thing>, rough: Boolean, cx: Float, cy: Float, lat0: Double, lon0: Double): SWorld {
        zone = mix((lat0 * 50).toInt(), (lon0 * 50).toInt()) % 1000; val ground = SMesh(1 shl 15); val pools = SMesh(); val aprons = SMesh(); val far = SMesh(1 shl 15); val walls = SWalls(); val cells = LinkedHashMap<Long, SMesh>(); val parked = ArrayList<SParked>(); val signs = ArrayList<SSign>(); val stops = ArrayList<SStop>(); val seats = ArrayList<SSpot>()
        fun solid(x: Float, y: Float) = cells.getOrPut((floor(x / 40).toLong() shl 32) xor (floor(y / 40).toLong() and 0xffffffffL)) { SMesh() }
        fun close(x: Float, y: Float, r: Float) = hypot(x - cx, y - cy) < r
        val base = SMesh(); base.flat(cx - 1600, cy - 1600, cx + 1600, cy + 1600, 0f, 0xA39F93, K.EARTH)
        // ---- grass, sand and the sea
        var sea = false; val beaches = ArrayList<SBuilding>(); val shores = ArrayList<FloatArray>(); val parks = ArrayList<FloatArray>()
        val land = things.filter { !it.node && !it.has("building") && !it.has("highway") && !it.has("waterway") && !it.has("railway") } + (if (rough) emptyList() else wide.filter { !it.node && (it.s("natural") == "water" || it.s("natural") == "island") }) + (if (rough) emptyList() else wide.filter { !it.node && (it.s("landuse") == "grass" || it.s("natural") == "wood") && !close(it.p[0], it.p[1], 200f) })
        fun rank(t: Thing) = when { t.s("natural") == "water" -> 2; t.s("natural") == "island" -> 3; t.s("leisure") == "pitch" || t.s("amenity") == "parking" -> 4; else -> 1 }
        val waters = ArrayList<SBuilding>(); val isles = ArrayList<SBuilding>(); fun area(r: FloatArray) = SBuilding(r, "", "", 0f, 1, 0, emptyMap())
        // a walk along the sea, under whatever the map itself has there (a beach, a park, a road)
        for (t in land) if (t.s("natural") == "water" && t.s("class") in setOf("ocean", "lake", "river")) { val r = ring(cut(t.p, cx, cy, 900f), false) ?: continue; val n = r.size / 2
            for (i in 0 until n) { val j = (i + 1) % n; val dx = r[j * 2] - r[i * 2]; val dy = r[j * 2 + 1] - r[i * 2 + 1]; val l = hypot(dx, dy); if (l < .3f || StreetShapes.dist(cx, cy, r[i * 2], r[i * 2 + 1], r[j * 2], r[j * 2 + 1]) > 700f || max(abs(r[i * 2] - cx), abs(r[i * 2 + 1] - cy)) > 898 && max(abs(r[j * 2] - cx), abs(r[j * 2 + 1] - cy)) > 898) continue
                val ux = dx / l; val uy = dy / l; val o = 5.5f; val x0 = r[i * 2] - ux; val y0 = r[i * 2 + 1] - uy; val x1 = r[j * 2] + ux; val y1 = r[j * 2 + 1] + uy; ground.quad(x0, y0, 0f, x0 + uy * o, y0 - ux * o, 0f, x1 + uy * o, y1 - ux * o, 0f, x1, y1, 0f, 0xCDBFA8, K.SLAB) } }
        for (t in land.sortedBy(::rank)) { val r = ring(cut(t.p, cx, cy, 900f), false) ?: continue; val nat = t.s("natural")
            when { nat == "water" -> { if (t.s("class") != "swimming_pool") { ground.fill(r, 0f, 0x2F6E8E, K.SEA); if (t.s("class") == "ocean" || t.s("class").isEmpty()) sea = sea || t.s("class") == "ocean"; shores += r; waters += area(r) } }
                nat == "island" -> { ground.fill(r, 0f, 0xA39F93, K.EARTH); isles += area(r) } nat == "sand" || nat == "beach" -> { ground.fill(r, 0f, 0xD9C79C, K.SAND); beaches += area(r) }
                t.s("amenity") == "parking" -> ground.fill(r, 0f, 0x6A6C70, K.ASPHALT); t.s("amenity") == "fuel" -> ground.fill(r, 0f, 0x8A8C8E, K.ASPHALT)
                t.s("leisure") == "pitch" -> ground.fill(r, 0f, 0x4E8A4A, K.GRASS); t.s("leisure") == "playground" -> ground.fill(r, 0f, 0xB5764E, K.EARTH)
                else -> { ground.fill(r, 0f, if (nat == "wood") 0x5E7A42 else 0x77954F, K.GRASS); parks += r } } }
        // ---- roads
        val roads = ArrayList<SRoad>()
        fun road(t: Thing): SRoad? { val h = t.s("highway"); if (h.isEmpty() || t.s("tunnel") == "yes" || h == "proposed" || h == "construction" || h == "steps" || h == "corridor") return null
            val w = t.s("width").toFloatOrNull()?.coerceIn(2f, 16f) ?: when (h) { "motorway", "trunk" -> 10.5f; "primary" -> 10f; "secondary" -> 8.6f; "tertiary" -> 7.6f; "residential", "unclassified", "living_street" -> 6.2f; "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link" -> 5.5f; "service" -> 4.4f; "pedestrian" -> 6f; "pier" -> 3.2f; else -> 2.2f }
            val sf = t.s("surface"); val stone = sf == "paving_stones" || sf == "sett" || sf == "cobblestone" || h == "living_street" || (sf.isEmpty() && h == "residential" && rough.not() && mix(t.s("name").hashCode(), 7) % 3 == 0)
            val drive = h in setOf("trunk", "primary", "secondary", "tertiary", "residential", "unclassified", "living_street") || h.endsWith("_link")
            return SRoad(t.p, w, drive, h != "motorway" && h != "trunk" && !h.endsWith("_link"), t.s("oneway") == "yes" || t.s("junction") == "roundabout" || h == "trunk" || h.endsWith("_link"), stone, when { h == "pedestrian" -> 1; w < 4f -> 0; h == "service" || h == "pier" -> 1; w < 7f -> 2; w < 8.5f -> 3; else -> 4 }, t.s("name")) }
        things.forEach { if (!it.node) road(it)?.let { r -> roads += r } }
        val farRoads = if (rough) emptyList() else wide.filter { !it.node && it.has("highway") && !close(it.p[0], it.p[1], 215f) }.mapNotNull { road(it) }
        fun strip(p: FloatArray, w: Float, c: Int, k: Float) { for (i in 0 until p.size / 2 - 1) {
            val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[i * 2 + 2]; val y1 = p[i * 2 + 3]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue
            val nx = -(y1 - y0) / l * w / 2; val ny = (x1 - x0) / l * w / 2; ground.quad(x0 - nx, y0 - ny, 0f, x1 - nx, y1 - ny, 0f, x1 + nx, y1 + ny, 0f, x0 + nx, y0 + ny, 0f, c, k)
            for (e in intArrayOf(0, 1)) { val ex = if (e == 0) x0 else x1; val ey = if (e == 0) y0 else y1; if (e == 0 && i > 0) continue; for (q in 0 until 8) { val a = q * PI.toFloat() / 4; val b = a + PI.toFloat() / 4; ground.v(ex, ey, 0f, 0f, 0f, 1f, c, 0f, 0f, k); ground.v(ex + cos(a) * w / 2, ey + sin(a) * w / 2, 0f, 0f, 0f, 1f, c, 0f, 0f, k); ground.v(ex + cos(b) * w / 2, ey + sin(b) * w / 2, 0f, 0f, 0f, 1f, c, 0f, 0f, k) } } } }
        val all = roads + farRoads
        if (!rough) wide.filter { it.s("highway") == "pier" && close(it.p[0], it.p[1], 215f) }.mapNotNullTo(roads) { road(it) }
        // ---- streams and canals: the map cuts them into pieces, here each runs whole to the sea; a road over one is a bridge
        val flow = (if (wide.any { it.has("waterway") }) wide else things).filter { !it.node && it.has("waterway") && it.s("waterway") in setOf("river", "stream", "canal", "drain", "ditch") }
        val runs = ArrayList<Pair<FloatArray, String>>()
        run { val left = ArrayList<Pair<FloatArray, String>>(); for (t in flow) { var l = 0f; for (i in 0 until t.p.size / 2 - 1) l += hypot(t.p[i * 2 + 2] - t.p[i * 2], t.p[i * 2 + 3] - t.p[i * 2 + 1]); if ((t.s("tunnel").let { it.isEmpty() || it == "no" } || l < 70f) && t.p.size >= 4) left += t.p to t.s("waterway") }
            fun back(p: FloatArray) = FloatArray(p.size) { i -> p[p.size - 2 - i / 2 * 2 + i % 2] }
            while (left.isNotEmpty()) { var (p, k) = left.removeAt(left.size - 1); var more = true
                while (more) { more = false; val it = left.iterator(); while (it.hasNext()) { val (q, qk) = it.next(); val n = p.size; val m = q.size; fun at(a: FloatArray, i: Int, b: FloatArray, j: Int) = hypot(a[i] - b[j], a[i + 1] - b[j + 1]) < 1.6f
                    p = when { at(p, n - 2, q, 0) -> p + q.copyOfRange(2, m); at(p, n - 2, q, m - 2) -> p + back(q).copyOfRange(2, m); at(p, 0, q, m - 2) -> q + p.copyOfRange(2, n); at(p, 0, q, 0) -> back(q) + p.copyOfRange(2, n); else -> continue }
                    if (qk == "river" || qk == "canal") k = qk; it.remove(); more = true } }
                runs += p to k } }
        val canals = ArrayList<SCanal>()
        for ((p0, k) in runs) { var p = p0; val w = when (k) { "river" -> 11f; "canal" -> 7.5f; "stream" -> 4.2f; else -> 2.4f }
            // an end that stops short of the shore goes on to it
            for (e in 0..1) { val i = if (e == 0) 0 else p.size - 2; val x = p[i]; val y = p[i + 1]; if (waters.any { it.has(x, y) } || runs.any { (q, _) -> q !== p0 && StreetShapes.near(q, x, y) < 3f }) continue; var bd = 130f; var bx = 0f; var by = 0f
                for (r in shores) { val n = r.size / 2; for (a in 0 until n) { val b = (a + 1) % n; val dx = r[b * 2] - r[a * 2]; val dy = r[b * 2 + 1] - r[a * 2 + 1]; val q = dx * dx + dy * dy; if (q < .01f) continue; val t = (((x - r[a * 2]) * dx + (y - r[a * 2 + 1]) * dy) / q).coerceIn(0f, 1f); val mx = r[a * 2] + dx * t; val my = r[a * 2 + 1] + dy * t; val d = hypot(mx - x, my - y); if (d < bd) { bd = d; val l = d.coerceAtLeast(.1f); bx = mx + (mx - x) / l * 1.5f; by = my + (my - y) / l * 1.5f } } }
                if (bd < 130f) p = if (e == 0) floatArrayOf(bx, by) + p else p + floatArrayOf(bx, by) }
            // what lies in open water already is drawn; corners too close together would fold the banks
            val o = ArrayList<Float>(); fun flush() { if (o.size >= 4) canals += SCanal(o.toFloatArray(), w, k == "stream" || k == "ditch"); o.clear() }
            for (i in 0 until p.size / 2) { val x = p[i * 2]; val y = p[i * 2 + 1]; if (abs(x - cx) > 900 || abs(y - cy) > 900) { flush(); continue }; val n = o.size; if (n >= 2 && hypot(o[n - 2] - x, o[n - 1] - y) < w * .4f && i < p.size / 2 - 1) continue; val inside = waters.any { it.has(x, y) } && isles.none { it.has(x, y) }; o += x; o += y; if (inside) { flush(); o += x; o += y } }
            flush() }
        fun canalNear(x: Float, y: Float, pad: Float) = canals.any { StreetShapes.near(it.p, x, y) < it.w / 2 + pad }
        fun wet(x: Float, y: Float) = waters.any { it.has(x, y) } && isles.none { it.has(x, y) } || canalNear(x, y, 0f)
        for (c in canals) strip(c.p, c.w + (if (c.wild) 5f else 7f), if (c.wild) 0x6F9048 else 0xC9BFAE, if (c.wild) K.GRASS else K.SLAB)
        for (c in canals) { val p = c.p; val n = p.size / 2; val hw = c.w / 2; val ox = FloatArray(n); val oy = FloatArray(n)
            for (i in 0 until n) { var ax = 0f; var ay = 0f; for (e in intArrayOf(i - 1, i)) if (e in 0 until n - 1) { val dx = p[e * 2 + 2] - p[e * 2]; val dy = p[e * 2 + 3] - p[e * 2 + 1]; val l = hypot(dx, dy).coerceAtLeast(.01f); ax -= dy / l; ay += dx / l }; val l = hypot(ax, ay).coerceAtLeast(.01f); val g = if (i in 1 until n - 1) min(1.6f, 2f / l) else 1f; ox[i] = ax / l * g * hw; oy[i] = ay / l * g * hw }
            ground.style = if (c.wild) 0 else 255
            for (i in 0 until n - 1) { val dx = p[i * 2 + 2] - p[i * 2]; val dy = p[i * 2 + 3] - p[i * 2 + 1]; val l = hypot(dx, dy); if (l < .05f) continue; val nx = -dy / l; val ny = dx / l
                fun v(j: Int, s: Float) = ground.v(p[j * 2] + ox[j] * s, p[j * 2 + 1] + oy[j] * s, 0f, nx, ny, 0f, 0x2F6E6E, hw * s, hw, K.CANAL)
                v(i, -1f); v(i + 1, -1f); v(i + 1, 1f); v(i, -1f); v(i + 1, 1f); v(i, 1f) }
            ground.style = 255 }
        // ---- railways: the bed under the roads, the rails over them
        val rails = (if (wide.any { it.has("railway") }) wide else things).filter { !it.node && it.has("railway") && it.s("tunnel") != "yes" }.map { it.s("railway") to it.p }
        for ((k, p) in rails) if (k != "tram") { strip(p, 3.6f, 0x8B8278, K.COBBLE); for (i in 0 until p.size / 2 - 1) { val l = hypot(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]); if (l < .1f) continue; val ux = (p[i * 2 + 2] - p[i * 2]) / l; val uy = (p[i * 2 + 3] - p[i * 2 + 1]) / l; var s = .3f
            while (s < l) { val x = p[i * 2] + ux * s; val y = p[i * 2 + 1] + uy * s; if (close(x, y, 130f)) { val hx = ux * .12f; val hy = uy * .12f; val ax = -uy * 1.25f; val ay = ux * 1.25f; ground.quad(x - hx - ax, y - hy - ay, 0f, x + hx - ax, y + hy - ay, 0f, x + hx + ax, y + hy + ay, 0f, x - hx + ax, y - hy + ay, 0f, 0x5C4E42) }; s += .65f } } }
        all.forEach { if (it.rank == 0) strip(it.p, it.w, 0xBDB6A6, K.SLAB) }
        all.forEach { if (it.rank >= 2 && it.walk || it.rank == 4) strip(it.p, it.w + 4.8f, 0xB9B4A8, K.SLAB) }
        all.sortedBy { it.rank }.forEach { if (it.rank >= 1) strip(it.p, it.w, if (it.stone) 0xA49C90 else if (it.cars || it.rank == 1 && it.w < 6f) 0x5D5F63 else 0xB8AA98, if (it.stone || !it.cars && it.w >= 6f) K.COBBLE else K.ASPHALT) }
        for ((_, p) in rails) for (e in floatArrayOf(-.75f, .75f)) for (i in 0 until p.size / 2 - 1) { val l = hypot(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]); if (l < .1f || !close(p[i * 2], p[i * 2 + 1], 420f)) continue; val nx = -(p[i * 2 + 3] - p[i * 2 + 1]) / l; val ny = (p[i * 2 + 2] - p[i * 2]) / l; val a = e - .05f; val b = e + .05f
            ground.quad(p[i * 2] + nx * a, p[i * 2 + 1] + ny * a, 0f, p[i * 2 + 2] + nx * a, p[i * 2 + 3] + ny * a, 0f, p[i * 2 + 2] + nx * b, p[i * 2 + 3] + ny * b, 0f, p[i * 2] + nx * b, p[i * 2 + 1] + ny * b, 0f, 0xA9AEB4) }
        // the middle of a roundabout is a green one
        val rounds = roads.mapNotNull { r -> val n = r.p.size / 2; if (n < 6 || !r.cars || hypot(r.p[0] - r.p[n * 2 - 2], r.p[1] - r.p[n * 2 - 1]) > 1f) return@mapNotNull null; var mx = 0f; var my = 0f; for (i in 0 until n - 1) { mx += r.p[i * 2] / (n - 1); my += r.p[i * 2 + 1] / (n - 1) }; val lo = (0 until n - 1).minOf { hypot(r.p[it * 2] - mx, r.p[it * 2 + 1] - my) }; val hi = (0 until n - 1).maxOf { hypot(r.p[it * 2] - mx, r.p[it * 2 + 1] - my) }; val rr = lo - r.w / 2 - .5f; if (hi > lo * 1.6f || rr !in 1.2f..40f) null else floatArrayOf(mx, my, rr) }
        for ((mx, my, rr) in rounds) for ((q, c, k) in listOf(Triple(rr + .45f, 0xCFCBC2, K.SLAB), Triple(rr, 0x6F9048, K.GRASS))) for (i in 0 until 20) { val a = i * PI.toFloat() / 10; val b = a + PI.toFloat() / 10; ground.v(mx, my, 0f, 0f, 0f, 1f, c, 0f, 0f, k); ground.v(mx + cos(a) * q, my + sin(a) * q, 0f, 0f, 0f, 1f, c, 0f, 0f, k); ground.v(mx + cos(b) * q, my + sin(b) * q, 0f, 0f, 0f, 1f, c, 0f, 0f, k) }
        fun inRound(x: Float, y: Float) = rounds.any { hypot(it[0] - x, it[1] - y) < it[2] + 1f }
        /** What of a road one can walk on: its pavements too. */
        fun half(r: SRoad) = r.w / 2 + if (r.rank >= 2 && r.walk || r.rank == 4) 2.4f else .1f
        fun deck(x: Float, y: Float, pad: Float, but: SRoad? = null) = roads.any { it !== but && StreetShapes.near(it.p, x, y) < half(it) + pad }
        /** The pieces of a line for which [ok] holds. */
        fun pieces(x0: Float, y0: Float, x1: Float, y1: Float, step: Float, ok: (Float, Float) -> Boolean, out: (Float, Float, Float, Float) -> Unit) { val l = hypot(x1 - x0, y1 - y0); val n = max(1, (l / step).toInt()); var from = -1
            for (i in 0..n) { val on = i < n && ok(x0 + (x1 - x0) * (i + .5f) / n, y0 + (y1 - y0) * (i + .5f) / n); if (on && from < 0) from = i; if (!on && from >= 0) { out(x0 + (x1 - x0) * from / n, y0 + (y1 - y0) * from / n, x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n); from = -1 } } }
        fun parapet(x0: Float, y0: Float, x1: Float, y1: Float, stone: Boolean) { val l = hypot(x1 - x0, y1 - y0); if (l < .2f) return; walls.add(x0, y0, x1, y1); val mx = (x0 + x1) / 2; val my = (y0 + y1) / 2; if (!close(mx, my, 190f)) return; val m = solid(mx, my); val ux = (x1 - x0) / l; val uy = (y1 - y0) / l
            if (stone) { m.block(mx, my, ux, uy, l + .1f, .34f, 0f, .42f, 0xB7B0A3, K.PLASTER); m.block(mx, my, ux, uy, l + .16f, .44f, .42f, .5f, 0xCBC5B9, K.PLASTER) }
            m.block(mx, my, ux, uy, l, .06f, 1.02f, 1.08f, 0x2E3A40); if (!stone) m.block(mx, my, ux, uy, l, .05f, .55f, .6f, 0x2E3A40)
            if (close(mx, my, 120f)) { val n = max(1, (l / (if (stone) .9f else 1.6f)).toInt()); for (i in 0..n) m.box(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, .06f, .06f, if (stone) .5f else 0f, 1.05f, 0x2E3A40) } }
        // the bridges: a parapet wherever a road's own edge hangs over water
        if (canals.isNotEmpty() || waters.isNotEmpty()) for (r in roads) { val o = half(r) - .15f; for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val l = hypot(r.p[i * 2 + 2] - x0, r.p[i * 2 + 3] - y0); if (l < .3f || StreetShapes.dist(cx, cy, x0, y0, r.p[i * 2 + 2], r.p[i * 2 + 3]) > 230f) continue
                for (sd in floatArrayOf(-1f, 1f)) { val nx = -(r.p[i * 2 + 3] - y0) / l * sd; val ny = (r.p[i * 2 + 2] - x0) / l * sd; pieces(x0 + nx * o, y0 + ny * o, r.p[i * 2 + 2] + nx * o, r.p[i * 2 + 3] + ny * o, .8f, { x, y -> (wet(x + nx * .4f, y + ny * .4f)) && !deck(x + nx * .3f, y + ny * .3f, 0f, r) }) { a, b, c, d -> parapet(a, b, c, d, r.rank >= 1) } } } }
        /** Whether another road's own surface lies there. */
        fun onRoad(x: Float, y: Float, but: SRoad?, pad: Float) = roads.any { it !== but && it.rank >= 1 && StreetShapes.near(it.p, x, y) < it.w / 2 + pad }
        // lines on the road: dashes in the middle, whole ones at the edges of the big ones
        for (r in all) if (r.cars && r.rank >= 3 && !r.stone) { val yellow = r.rank == 3 && lat0 in 35.0..42.5 && lon0 in 25.5..45.0
            for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val l = hypot(r.p[i * 2 + 2] - x0, r.p[i * 2 + 3] - y0); if (l < 1f) continue; val ux = (r.p[i * 2 + 2] - x0) / l; val uy = (r.p[i * 2 + 3] - y0) / l
                fun line(a: Float, b: Float, off: Float, c: Int) { val px = x0 + ux * (a + b) / 2 - uy * off; val py = y0 + uy * (a + b) / 2 + ux * off; if (onRoad(px, py, r, .2f)) return; val hx = -uy * .07f; val hy = ux * .07f; val ax = x0 + ux * a - uy * off; val ay = y0 + uy * a + ux * off; val bx = x0 + ux * b - uy * off; val by = y0 + uy * b + ux * off; ground.quad(ax - hx, ay - hy, 0f, bx - hx, by - hy, 0f, bx + hx, by + hy, 0f, ax + hx, ay + hy, 0f, c) }
                var a = 1f; while (a < l - 1f) { val b = min(a + 3f, l); line(a, b, 0f, 0xE4E2DA); a += 7f }
                a = 0f; while (a < l) { val b = min(a + 4f, l); for (e in floatArrayOf(-1f, 1f)) line(a, b, e * (r.w / 2 - .3f), if (yellow) 0xD9A93A else 0xE4E2DA); a += 4f } } }
        // ---- buildings and what stands in them
        val spots = things.filter { it.node && kindOf(it.t) != "home" && (it.s("name").isNotBlank() || kindOf(it.t) != "shop") && it.s("amenity") !in setOf("fuel") }; val used = HashSet<Int>()
        fun seed(p: FloatArray) = mix(((lon0 * 1e5) + p[0] / .84).toInt(), ((lat0 * 1e5) + p[1] / 1.1).toInt())
        val buildings = things.filter { !it.node && it.has("building") && close(it.p[0], it.p[1], NEAR + 60f) }.mapNotNull { t -> val p = ring(t.p, true) ?: return@mapNotNull null
            val s = seed(p); var kind = kindOf(t.t); val probe = SBuilding(p, kind, "", 0f, 1, s, t.t); var name = t.s("name"); val roofOnly = t.s("building") == "roof"
            if (t.s("shop") == "mall") kind = "mall"
            // a building of its own for one thing alone (a mosque, a school) takes its sort from it
            if (kind == "home") spots.forEachIndexed { k, q -> if (k !in used && kindOf(q.t) in setOf("mosque", "church", "school", "hospital", "hotel") && probe.has(q.p[0], q.p[1])) { used += k; kind = kindOf(q.t); if (name.isBlank()) name = q.s("name") } }
            val small = probe.area < 45f; val fromHeight = t.s("height").removeSuffix("m").trim().toFloatOrNull()
            val lv = t.s("building:levels").toFloatOrNull()?.toInt() ?: fromHeight?.let { max(1, ((it - .6f) / 3.05f).toInt()) } ?: when { small || roofOnly -> 1; kind == "mosque" || kind == "church" -> 2; kind == "mall" -> 3; kind == "shop" || kind == "market" || kind == "restaurant" -> 2; probe.area > 1500 -> 2 + s % 3; else -> 3 + s % 3 }
            val hgt = (fromHeight ?: (lv.coerceAtLeast(1) * 3.05f + .5f + (if (kind == "mall") lv * 1.2f else 0f))).coerceIn(2.6f, 200f)
            SBuilding(p, if (roofOnly) "roof" else kind, name, hgt, lv.coerceIn(1, 50), s, t.t) }
        fun free(x: Float, y: Float) = buildings.none { it.has(x, y) }
        val walkable = roads.filter { it.walk }
        // the doors: every shop on the wall nearest to where the map has it, then the house's own door on the street side
        val doors = ArrayList<SDoor>(); val taken = HashMap<Long, ArrayList<FloatArray>>()
        fun wallsOf(b: SBuilding) = (0 until b.p.size / 2).map { i -> val j = (i + 1) % (b.p.size / 2); floatArrayOf(b.p[i * 2], b.p[i * 2 + 1], b.p[j * 2], b.p[j * 2 + 1]) }
        fun open(w: FloatArray, s: Float, out: Float): Boolean { val l = hypot(w[2] - w[0], w[3] - w[1]); val ux = (w[2] - w[0]) / l; val uy = (w[3] - w[1]) / l; return free(w[0] + ux * s + uy * out, w[1] + uy * s - ux * out) }
        fun put(b: SBuilding, i: Int, want: Float, width: Float, kind: String, name: String): Boolean { val w = wallsOf(b)[i]; val l = hypot(w[2] - w[0], w[3] - w[1]); val ww = min(width, l - .3f); if (ww < 1.5f) return false
            val key = (System.identityHashCode(b).toLong() shl 8) or i.toLong(); val busy = taken.getOrPut(key) { ArrayList() }; var best = -1f; var bd = 1e9f; var s = ww / 2 + .15f
            while (s <= l - ww / 2 - .1f) { if (busy.none { s + ww / 2 > it[0] && s - ww / 2 < it[1] } && open(w, s, 1.2f) && abs(s - want) < bd) { bd = abs(s - want); best = s }; s += .4f }
            if (best < 0) return false; busy += floatArrayOf(best - ww / 2, best + ww / 2); val ux = (w[2] - w[0]) / l; val uy = (w[3] - w[1]) / l
            doors += SDoor(b, kind, name, i, best, ww, w[0] + ux * best, w[1] + uy * best, uy, -ux); return true }
        /** How far the street is from a wall's middle; far away when the wall looks into a neighbour. */
        fun street(w: FloatArray): Float { val l = hypot(w[2] - w[0], w[3] - w[1]); if (l < 1.8f) return 9e3f; val mx = (w[0] + w[2]) / 2 + (w[3] - w[1]) / l * 1.3f; val my = (w[1] + w[3]) / 2 - (w[2] - w[0]) / l * 1.3f; return (walkable.minOfOrNull { StreetShapes.near(it.p, mx, my) } ?: 60f) - min(l, 9f) * .25f + if (free(mx, my)) 0f else 1000f }
        spots.forEachIndexed { k, q -> if (k in used) return@forEachIndexed; val x = q.p[0]; val y = q.p[1]
            val b = buildings.firstOrNull { it.has(x, y) } ?: buildings.filter { x > it.x0 - 9 && x < it.x1 + 9 && y > it.y0 - 9 && y < it.y1 + 9 }.minByOrNull { StreetShapes.edge(it.p, x, y) }?.takeIf { StreetShapes.edge(it.p, x, y) < 8f } ?: return@forEachIndexed
            if (b.kind == "mosque" || b.kind == "roof" || q.s("amenity") in setOf("bench", "parking", "atm", "taxi", "toilets", "drinking_water", "charging_station", "waste_basket", "recycling")) return@forEachIndexed
            val ws = wallsOf(b); val order = ws.indices.sortedBy { i -> val w = ws[i]; StreetShapes.dist(x, y, w[0], w[1], w[2], w[3]) * .8f + min(street(w), 60f).coerceAtLeast(0f) * .9f + (if (street(w) > 500) 500f else 0f) }; val kind = kindOf(q.t)
            val width = when (kind) { "market" -> 11f; "restaurant" -> 7.5f; "cafe" -> 6.5f; "pharmacy" -> 5f; "hotel" -> 4f; else -> 5f } * (if (b.kind == "mall") 1.5f else 1f)
            for (i in order.take(4)) { val w = ws[i]; val l = hypot(w[2] - w[0], w[3] - w[1]).coerceAtLeast(.1f); if (street(w) > 500) continue; val s = ((x - w[0]) * (w[2] - w[0]) + (y - w[1]) * (w[3] - w[1])) / l; if (put(b, i, s, width, kind, q.s("name")) || put(b, i, s, 3.6f, kind, q.s("name"))) break } }
        for (b in buildings) { if (b.height < 2.5f || b.kind == "roof") continue; val ws = wallsOf(b); val order = ws.indices.sortedBy { street(ws[it]) }; val shop = b.kind in setOf("restaurant", "cafe", "shop", "market", "pharmacy", "mall")
            if (shop && b.name.isBlank() && doors.any { it.b === b }) continue
            for (i in order.take(3)) { val w = ws[i]; val l = hypot(w[2] - w[0], w[3] - w[1]); if (put(b, i, l / 2, if (shop) min(l * .7f, 9f) else 1.7f, if (b.kind == "mall") "shop" else b.kind, b.name)) break } }
        // the boards, the nearest first; what is left over names the streets
        doors.filter { it.name.isNotBlank() || it.kind != "home" }.sortedBy { hypot(it.x - cx, it.y - cy) }.take(52).forEach { it.sign = signs.size; signs += if (it.b.kind == "mall" && it.name == it.b.name) SSign(it.name, 0x8F959B, 0xC8201E) else board(it.name, it.kind, it.seed) }
        for (b in buildings) raise(b, solid(b.mx, b.my), doors.filter { it.b === b }, walls, ::free, close(b.mx, b.my, 120f), sea, solid(b.mx, b.my))
        for (b in buildings) if (b.kind != "roof" && b.area > 30f) for (w in wallsOf(b)) { val l = hypot(w[2] - w[0], w[3] - w[1]); if (l < 1.5f) continue; val nx = (w[3] - w[1]) / l; val ny = -(w[2] - w[0]) / l; val o = if (b.kind == "mall") 9f else 3.2f; if (!free(w[0] + (w[2] - w[0]) / 2 + nx * 1.5f, w[1] + (w[3] - w[1]) / 2 + ny * 1.5f)) continue
            aprons.quad(w[0], w[1], 0f, w[2], w[3], 0f, w[2] + nx * o, w[3] + ny * o, 0f, w[0] + nx * o, w[1] + ny * o, 0f, if (b.kind == "mall") 0xC2BBB0 else 0xB4AFA4, K.SLAB) }
        // the town behind: walls alone
        for (t in wide) { if (t.node || !t.has("building") || !close(t.p[0], t.p[1], 620f)) continue; var ax = 1e9f; var ay = 1e9f; var bx = -1e9f; var by = -1e9f; for (i in 0 until t.p.size / 2) { ax = min(ax, t.p[i * 2]); bx = max(bx, t.p[i * 2]); ay = min(ay, t.p[i * 2 + 1]); by = max(by, t.p[i * 2 + 1]) }
            if (close((ax + bx) / 2, (ay + by) / 2, 130f)) continue; val s = mix((ax * 3).toInt(), (ay * 3).toInt()); val o = 3.5f + s % 40 / 10f; aprons.flat(ax - o, ay - o, bx + o, by + o, 0f, if (s % 4 == 0) 0xB4AFA4 else 0x6F8E48, if (s % 4 == 0) K.SLAB else K.GRASS) }
        for (t in wide) { if (t.node || !t.has("building") || close(t.p[0], t.p[1], if (rough) NEAR + 60f else NEAR + 45f)) continue; val p = ring(t.p, true) ?: continue; if (buildings.any { it.has((p[0] + p[2]) / 2, (p[1] + p[3]) / 2) }) continue
            val h = (t.s("height").toFloatOrNull() ?: 9f).coerceIn(3f, 200f); val s = seed(p); val c = body(s, "home"); far.style = style(s, "home", false); val n = p.size / 2
            for (i in 0 until n) { val j = (i + 1) % n; val l = hypot(p[j * 2] - p[i * 2], p[j * 2 + 1] - p[i * 2 + 1]); val u = (s % 90) * 12f; far.wall(p[i * 2], p[i * 2 + 1], p[j * 2], p[j * 2 + 1], 0f, h, c, if (l < 2.4f) K.PLASTER else K.FACADE, u, u + max(1f, floor(l / 2.9f)), 0f, max(1f, floor((h - .3f) / 3.05f)) + .12f) }
            if (h >= 14 || n > 6 || s % 7 >= 2) { far.style = 255; far.fill(p, h, intArrayOf(0x9A9288, 0x8C8A88, 0xA89C8C)[s % 3], K.PLASTER) }
            if (h < 14 && n <= 6) { val mx = (0 until n).sumOf { p[it * 2].toDouble() }.toFloat() / n; val my = (0 until n).sumOf { p[it * 2 + 1].toDouble() }.toFloat() / n; far.style = 255; if (s % 7 < 2) for (i in 0 until n) { val j = (i + 1) % n; far.quad(p[i * 2], p[i * 2 + 1], h, p[j * 2], p[j * 2 + 1], h, mx + (p[j * 2] - mx) * .3f, my + (p[j * 2 + 1] - my) * .3f, h + 2f, mx + (p[i * 2] - mx) * .3f, my + (p[i * 2 + 1] - my) * .3f, h + 2f, if (s % 7 == 0) 0xA4593E else 0x44484E, K.TILE, 0f, 0f, 9f, 5f) } } }
        // ---- the coast: stones, and no walking into the water
        for (r in shores) { val n = r.size / 2; for (i in 0 until n) { val j = (i + 1) % n; val x0 = r[i * 2]; val y0 = r[i * 2 + 1]; val x1 = r[j * 2]; val y1 = r[j * 2 + 1]
                if (max(abs(x0 - cx), abs(y0 - cy)) > 898 && max(abs(x1 - cx), abs(y1 - cy)) > 898) continue; val l = hypot(x1 - x0, y1 - y0); if (l < .3f || StreetShapes.dist(cx, cy, x0, y0, x1, y1) > 260) continue; pieces(x0, y0, x1, y1, .7f, { x, y -> !deck(x, y, 0f) }) { a, b, c, d -> walls.add(a, b, c, d) }
                if (sea) { var s = .5f; var k = 0; while (s < l) { val q = mix(i * 31 + k, (x0 * 3).toInt()); val o = (q % 100) / 60f; val x = x0 + (x1 - x0) * s / l - (y1 - y0) / l * o; val y = y0 + (y1 - y0) * s / l + (x1 - x0) / l * o; if (close(x, y, 180f) && !deck(x, y, .4f) && !canalNear(x, y, .3f)) { val rr = .35f + (q / 100 % 100) / 130f; solid(x, y).ball(x, y, .02f, rr, rr * (.7f + q % 5 * .08f), rr * .75f, intArrayOf(0x7D7A74, 0x8F8B83, 0x6A6863)[q % 3], K.PLASTER, 6, 4) }; s += .9f + q % 7 * .12f; k++ } } } }
        // ---- what stands along the streets
        val nodes = things.filter { it.node }; val trees = nodes.filter { it.s("natural") == "tree" }; var budget = 430
        fun post(x: Float, y: Float) = walls.box(x, y, .24f, .24f)
        fun tree(x: Float, y: Float, s: Int) { if (budget <= 0 || !free(x, y) || (canals.isNotEmpty() || waters.isNotEmpty()) && wet(x, y)) return; budget--; val m = solid(x, y); val near = close(x, y, 60f)
            when { sea && s % 4 == 0 -> StreetShapes.palm(m, x, y, 4.2f + s % 20 / 10f, s); s % 9 == 0 -> StreetShapes.conifer(m, x, y, 6f + s % 30 / 10f, s, s % 2 == 0); else -> StreetShapes.tree(m, x, y, 5f + s % 32 / 10f, s, near) }; post(x, y); pools.flat(x - 2.2f, y - 2.2f, x + 2.2f, y + 2.2f, 0f, 0x000000, K.SHADE) }
        // the banks: coping and railing on a canal, stones and reeds on a stream, a row of trees on both; a road over it stays open
        for ((ci, c) in canals.withIndex()) for (sd in floatArrayOf(-1f, 1f)) { val p = c.p; var acc = 3f
            for (i in 0 until p.size / 2 - 1) { val l = hypot(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]); if (l < .1f) continue; if (StreetShapes.dist(cx, cy, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]) > 240f) { acc = 3f; continue }; val ux = (p[i * 2 + 2] - p[i * 2]) / l; val uy = (p[i * 2 + 3] - p[i * 2 + 1]) / l; val nx = -uy * sd; val ny = ux * sd; val o = c.w / 2
                pieces(p[i * 2] + nx * o, p[i * 2 + 1] + ny * o, p[i * 2 + 2] + nx * o, p[i * 2 + 3] + ny * o, .7f, { x, y -> !deck(x, y, 0f) && canals.none { it !== c && StreetShapes.near(it.p, x, y) < it.w / 2 } }) { ax, ay, bx, by -> if (c.wild) { walls.add(ax, ay, bx, by); val q = hypot(bx - ax, by - ay); var s = .4f; var k = 0
                        while (s < q) { val x = ax + ux * s + nx * .15f; val y = ay + uy * s + ny * .15f; val h = mix(i * 57 + k, ci * 13 + (x * 9).toInt()); if (close(x, y, 130f) && free(x, y)) { val m = solid(x, y); if (h % 3 == 0) { val rr = .16f + h / 3 % 100 / 420f; m.ball(x, y, 0f, rr, rr * .8f, rr * .7f, intArrayOf(0x7D7A74, 0x918C80, 0x6A6863)[h % 9 / 3], K.PLASTER, 6, 4) } else if (close(x, y, 80f)) StreetShapes.sprig(m, x, y, 0f, .45f + h % 40 / 100f, h) }; s += .8f + h % 5 * .16f; k++ } } else parapet(ax, ay, bx, by, true) }
                while (acc < l) { val h = mix(ci * 71 + (acc * 10).toInt() + i, if (sd > 0) 3 else 8); val x = p[i * 2] + ux * acc + nx * (o + 2f); val y = p[i * 2 + 1] + uy * acc + ny * (o + 2f); if (close(x, y, 185f) && !deck(x, y, .6f)) { tree(x, y, h); if (!c.wild && close(x, y, 100f) && h % 2 == 0) { val a = x + ux * 2.6f; val b = y + uy * 2.6f; if (free(a, b) && !deck(a, b, .5f)) StreetProps(solid(a, b), walls, seats).bench(a, b, ux * sd, uy * sd) } }; acc += if (c.wild) 6.5f else 8.5f }; acc -= l } }
        // the walk along the sea: trees and seats that look at the water
        if (sea) for (r in shores) { val n = r.size / 2; var acc = 6f; for (i in 0 until n) { val j = (i + 1) % n; val dx = r[j * 2] - r[i * 2]; val dy = r[j * 2 + 1] - r[i * 2 + 1]; val l = hypot(dx, dy); if (l < .3f || StreetShapes.dist(cx, cy, r[i * 2], r[i * 2 + 1], r[j * 2], r[j * 2 + 1]) > 190f) continue; val ux = dx / l; val uy = dy / l
            while (acc < l) { val x = r[i * 2] + ux * acc + uy * 3.4f; val y = r[i * 2 + 1] + uy * acc - ux * 3.4f; val h = mix(i * 7 + (acc * 3).toInt(), 41); if (close(x, y, 185f) && free(x, y) && !deck(x, y, .8f) && !wet(x, y) && beaches.none { it.has(x, y) }) { if (h % 3 != 0) tree(x, y, h / 3 * 4) else if (close(x, y, 110f)) { val pr = StreetProps(solid(x, y), walls, seats); pr.bench(x, y, -ux, -uy); pr.bin(x + ux * 1.7f, y + uy * 1.7f, h) } }; acc += 7.5f }; acc -= l } }
        for ((mx, my, rr) in rounds) if (close(mx, my, 180f)) { val s = mix((mx * 3).toInt(), (my * 3).toInt()); if (rr > 4.5f) { StreetProps(solid(mx, my), walls, seats).statue(mx, my); for (a in 0 until 6) tree(mx + cos(a * 1.047f) * (rr - 1.4f), my + sin(a * 1.047f) * (rr - 1.4f), s + a) } else tree(mx, my, s); if (close(mx, my, 110f)) StreetProps(solid(mx, my), walls, seats).flowers(mx, my, rr * 1.2f, rr * 1.2f, 0f, s, 40) }
        trees.forEach { t -> tree(t.p[0], t.p[1], mix((t.p[0] * 7).toInt(), (t.p[1] * 7).toInt())) }
        for ((pi, r) in parks.withIndex()) { val b = SBuilding(r, "", "", 0f, 1, 0, emptyMap()); val n = min(70, (b.area / 48f).toInt()); for (i in 0 until n) { val s = mix(pi * 131 + i, 17); val x = b.x0 + (b.x1 - b.x0) * (s % 1000) / 1000f; val y = b.y0 + (b.y1 - b.y0) * (s / 1000 % 1000) / 1000f; if (b.has(x, y) && close(x, y, 185f) && !onRoad(x, y, null, 1f)) tree(x, y, s) } }
        /** The nearest street to a point: where on it, which way it runs, which side the point is on. */
        fun nearest(x: Float, y: Float, only: (SRoad) -> Boolean): FloatArray? { var bd = 1e9f; var o: FloatArray? = null
            for (r in roads) if (only(r)) for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue; val t = (((x - x0) * dx + (y - y0) * dy) / l / l).coerceIn(0f, 1f); val px = x0 + dx * t; val py = y0 + dy * t; val d = hypot(x - px, y - py)
                if (d < bd) { bd = d; o = floatArrayOf(px, py, dx / l, dy / l, if (dx * (y - y0) - dy * (x - x0) > 0) 1f else -1f, r.w, d) } }
            return o }
        for (t in nodes) { val x = t.p[0]; val y = t.p[1]; if (!close(x, y, 200f)) continue; val m = solid(x, y); val am = t.s("amenity"); val h = t.s("highway")
            when {
                h == "bus_stop" -> nearest(x, y) { it.cars }?.let { q -> val s = q[4]; val nx = -q[3] * s; val ny = q[2] * s; val px = q[0] + nx * (q[5] / 2 + 2f); val py = q[1] + ny * (q[5] / 2 + 2f); if (free(px, py)) { val ux = q[2]; val uy = q[3]
                    m.block(px + nx * .6f, py + ny * .6f, ux, uy, 3.4f, .05f, .3f, 2.3f, 0x9FC2CC, K.GLASS); for (e in floatArrayOf(-1.7f, 1.7f)) { m.post(px + ux * e + nx * .6f, py + uy * e + ny * .6f, .05f, 0f, 2.5f, 0x3C4247); m.post(px + ux * e - nx * .6f, py + uy * e - ny * .6f, .04f, 0f, 2.5f, 0x3C4247) }
                    m.block(px, py, ux, uy, 3.7f, 1.6f, 2.45f, 2.55f, 0x2F6EA5); m.block(px + nx * .25f, py + ny * .25f, ux, uy, 2.4f, .36f, .42f, .48f, 0x9A7B55, K.WOOD); walls.block(px + nx * .5f, py + ny * .5f, ux, uy, 3.5f, .5f); val bx = px + ux * 2.5f; val by = py + uy * 2.5f; m.post(bx, by, .04f, 0f, 2.7f, 0x55595E); m.block(bx, by, ux, uy, .06f, .5f, 2.1f, 2.7f, 0x1F5FAE); post(bx, by); if (stops.none { hypot(it.x - bx, it.y - by) < 8 }) stops += SStop(bx, by, t.s("name"), nx, ny); seats += SSpot(px + nx * .3f, py + ny * .3f, Math.toDegrees(atan2(-nx, -ny).toDouble()).toFloat(), 1) } }
                h == "traffic_signals" -> nearest(x, y) { it.cars }?.let { q -> for (e in floatArrayOf(-1f, 1f)) { val px = q[0] - q[3] * e * (q[5] / 2 + .5f) + q[2] * e * 4f; val py = q[1] + q[2] * e * (q[5] / 2 + .5f) + q[3] * e * 4f; if (free(px, py)) { m.post(px, py, .06f, 0f, 3.1f, 0x2E3236); m.block(px, py, q[2], q[3], .26f, .26f, 2.5f, 3.3f, 0x1D2023); for ((i, c) in intArrayOf(0x36D26A, 0x5A4A1A, 0x5A1D1A).withIndex()) for (f in floatArrayOf(-.14f, .14f)) m.ball(px + q[2] * f, py + q[3] * f, 2.63f + i * .25f, .08f, .08f, .08f, c, if (i == 0) K.GLOW else K.FLAT, 7, 4); post(px, py) } } }
                h == "crossing" -> nearest(x, y) { it.cars }?.let { q -> val ux = q[2]; val uy = q[3]; var o = -q[5] / 2 + .4f; while (o < q[5] / 2 - .2f) { val a = o + .5f; 
            fun gx(l: Float, d: Float) = q[0] + ux * l - uy * d
             
            fun gy(l: Float, d: Float) = q[1] + uy * l + ux * d
             ground.quad(gx(-1.5f, o), gy(-1.5f, o), 0f, gx(1.5f, o), gy(1.5f, o), 0f, gx(1.5f, a), gy(1.5f, a), 0f, gx(-1.5f, a), gy(-1.5f, a), 0f, 0xECEAE4); o += 1f } }
                am == "bench" -> { val q = nearest(x, y) { true }; val ux = q?.get(2) ?: 1f; val uy = q?.get(3) ?: 0f; if (free(x, y)) bench(m, walls, x, y, ux, uy) }
                am == "waste_basket" -> if (free(x, y)) { m.post(x, y, .2f, .1f, .8f, 0x3E5A48, K.FLAT, 8); post(x, y) }
                am == "atm" -> if (free(x, y)) { m.box(x, y, .8f, .7f, 0f, 2.1f, 0x2B4A78); m.box(x, y - .36f, .4f, .02f, 1.2f, 1.5f, 0x9FD0F0, K.GLOW); walls.box(x, y, .8f, .7f) }
                am == "fountain" -> if (free(x, y)) { m.limb(x, y, 0f, x, y, .5f, 1.6f, 1.6f, 1.7f, 1.7f, 14, 0xC9C2B2, K.PLASTER); m.limb(x, y, .5f, x, y, .52f, 1.45f, 1.45f, 1.45f, 1.45f, 14, 0x5A9AC4, K.SEA); m.post(x, y, .18f, .5f, 1.6f, 0xC9C2B2); m.ball(x, y, 1.6f, .5f, .5f, .15f, 0xC9C2B2); walls.box(x, y, 3f, 3f) }
                am == "taxi" -> { val q = nearest(x, y) { it.cars }; val ux = q?.get(2) ?: 1f; val uy = q?.get(3) ?: 0f; if (free(x, y)) { m.block(x, y, ux, uy, 3.2f, 2.4f, 0f, 2.5f, 0xC9B79A, K.BRICK); m.block(x, y, ux, uy, 3.7f, 2.9f, 2.5f, 2.68f, 0x7A4B33); m.block(x, y, ux, uy, 2.2f, 2.46f, 1f, 2.1f, 0x1B2329, K.GLASS); m.block(x, y, ux, uy, 1.6f, .3f, 2.68f, 3.1f, 0xFFC81E, K.GLOW); walls.block(x, y, ux, uy, 3.2f, 2.4f) }
                    val hd = Math.toDegrees(atan2(ux, uy).toDouble()).toFloat(); val s = q?.get(4) ?: 1f; for (i in 0 until 3) { val px = x + ux * (4.5f + i * 2.7f) - (-uy * s) * .4f; val py = y + uy * (4.5f + i * 2.7f) - (ux * s) * .4f; if (free(px, py) && !onRoad(px, py, null, 1f)) parked += SParked(StreetShapes.TAXI, StreetShapes.paint(StreetShapes.TAXI, 0), px, py, hd + 90f) } }
                am == "fuel" -> fuel(m, walls, pools, x, y, nearest(x, y) { it.cars }, t.s("name"), signs)
            } }
        for (t in things) if (!t.node && t.s("amenity") == "fuel") { val mx = (0 until t.p.size / 2).sumOf { t.p[it * 2].toDouble() }.toFloat() / (t.p.size / 2); val my = (0 until t.p.size / 2).sumOf { t.p[it * 2 + 1].toDouble() }.toFloat() / (t.p.size / 2); if (close(mx, my, 200f) && nodes.none { it.s("amenity") == "fuel" && hypot(it.p[0] - mx, it.p[1] - my) < 60 }) fuel(solid(mx, my), walls, pools, mx, my, nearest(mx, my) { it.cars }, t.s("name"), signs) }
        // kerbs, lamps, street trees, bins, benches and parked cars
        val painted = sea || mix((lat0 * 100).toInt(), (lon0 * 100).toInt()) % 3 == 0; val alt = if (sea) 0x3F8478 else 0xD6B23A; var lamps = 0; val names = HashSet<String>()
        for ((ri, r) in roads.withIndex()) { if (r.rank < 2 || !r.walk && r.rank < 4) continue; var acc = 4f; var k = 0; val poles = HashMap<Int, FloatArray>()
            for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue; val ux = dx / l; val uy = dy / l
                for (sd in floatArrayOf(-1f, 1f)) { val nx = -uy * sd; val ny = ux * sd; val o = r.w / 2 + .08f; var a = 0f; var c = 0; val step = if (painted && r.rank >= 3) 1f else 3f
                    while (a < l) { val b = min(a + step, l); val mx = x0 + ux * (a + b) / 2 + nx * o; val my = y0 + uy * (a + b) / 2 + ny * o; if (close(mx, my, 95f) && !onRoad(mx, my, r, .15f)) solid(mx, my).block(mx, my, ux, uy, b - a, .16f, 0f, .13f, if (step == 1f && c % 2 == 0) alt else 0xD2CEC4, K.PLASTER); a = b; c++ } }
                while (acc < l) { for (sd in floatArrayOf(-1f, 1f)) { val s = mix(ri * 977 + k * 2 + (if (sd > 0) 1 else 0), (r.p[0] * 3).toInt()); val nx = -uy * sd; val ny = ux * sd; val px = x0 + ux * acc; val py = y0 + uy * acc; val o = r.w / 2 + .75f; val x = px + nx * o; val y = py + ny * o; val turn = (k + if (sd > 0) 0 else 3) % 7
                    if (close(x, y, 185f) && free(x, y) && !(canals.isNotEmpty() && canalNear(x, y, .5f)) && waters.none { it.has(x, y) }) { val clear = !onRoad(x, y, r, .8f); val roomy = free(x + nx * 1.4f, y + ny * 1.4f); val pr = StreetProps(solid(x, y), walls, seats); val by = close(x, y, 130f)
                        when { !clear -> {}
                            turn == 0 && lamps < 120 -> { lamps++; lamp(solid(x, y), pools, x, y, nx, ny, r.rank >= 3); post(x, y); val was = poles[sd.toInt()]; val h = if (r.rank >= 3) 7f else 4.5f; if (r.rank == 2 && was != null && hypot(was[0] - x, was[1] - y) in 8f..32f) for (e in floatArrayOf(0f, .25f)) pr.wire(was[0], was[1], h - e, x, y, h - e); poles[sd.toInt()] = floatArrayOf(x, y) }
                            roomy && (turn == 2 || turn == 5) && r.rank >= 2 -> { // a strip of lawn along the kerb with its tree
                                val hl = if (by) 1.5f else .7f; val w = .62f; fun gx(a: Float, b: Float): Float { return x + ux * a + nx * b }; fun gy(a: Float, b: Float): Float { return y + uy * a + ny * b }; ground.quad(gx(-hl, -w), gy(-hl, -w), 0f, gx(hl, -w), gy(hl, -w), 0f, gx(hl, w), gy(hl, w), 0f, gx(-hl, w), gy(-hl, w), 0f, 0x6F9048, K.GRASS); tree(x, y, s)
                                if (close(x, y, 80f)) for (i in 0 until 9) { val a = (StreetShapes.rnd(s, i) - .5f) * hl * 1.8f; val b = (StreetShapes.rnd(s, i + 50) - .5f) * w * 1.6f; StreetShapes.turf(solid(x, y), gx(a, b), gy(a, b), gx(a, b), gy(a, b), 1, s + i, .2f) } }
                            roomy && turn == 3 && by -> when (s % 6) { 0, 1 -> { pr.bench(x + nx * .7f, y + ny * .7f, ux * sd, uy * sd); pr.bin(x + ux * 1.5f + nx * .6f, y + uy * 1.5f + ny * .6f, s / 6) }; 2, 3 -> pr.planter(x + nx * .2f, y + ny * .2f, ux, uy, s / 6); 4 -> pr.poster(x, y, nx, ny, s / 6); else -> if (r.rank >= 3) pr.kiosk(x + nx * 1.4f, y + ny * 1.4f, ux * sd, uy * sd, s / 6) else pr.planter(x, y, ux, uy, s / 6) }
                            turn == 4 && by && s % 3 == 0 -> pr.roadSign(x, y, ux * -sd, uy * -sd, s / 3)
                            turn == 4 && by && s % 3 == 1 && r.rank >= 3 -> for (g in -2..2) if (free(x + ux * g * 1.1f, y + uy * g * 1.1f)) pr.bollard(x + ux * g * 1.1f - nx * .3f, y + uy * g * 1.1f - ny * .3f)
                            turn == 6 && s % 2 == 0 -> pr.bin(x, y, s / 2)
                            turn == 6 && roomy && by && s % 9 == 1 -> pr.cart(x + nx * .5f, y + ny * .5f, ux, uy)
                            r.name.isNotBlank() && k > 1 && signs.size < 64 && names.add(r.name) -> { val id = signs.size; signs += SSign(r.name, 0x1D3F8F, 0xFFFFFF); val m = solid(x, y); m.post(x, y, .035f, 0f, 2.75f, 0x7A8086); for (e in floatArrayOf(-1f, 1f)) sign(m, x + ux * .55f + nx * .02f * e, y + uy * .55f + ny * .02f * e, nx * e, ny * e, .55f, 2.45f, .28f, id); post(x, y) } } }
                    // cars at the kerb of the quiet streets, never at a crossing or before a door
                    if (r.cars && r.rank in 2..3 && s % 100 < 46 && parked.size < 150) { val cxx = px + nx * (r.w / 2 - 1.05f); val cyy = py + ny * (r.w / 2 - 1.05f); if (close(cxx, cyy, 180f) && acc > 6f && acc < l - 6f && !onRoad(cxx, cyy, r, 3.2f) && parked.none { hypot(it.x - cxx, it.y - cyy) < 5.2f }) { val t = intArrayOf(0, 1, 0, 2, 3, 0, 1, 4, 2, 8)[s / 100 % 10]; parked += SParked(t, StreetShapes.paint(t, s / 1000), cxx, cyy, Math.toDegrees(atan2(ux * sd, uy * sd).toDouble()).toFloat() + (s % 7 - 3)) } } }
                    acc += 3.1f; k++ }
                acc -= l } }
        // car parks: rows of cars
        for (t in things) if (!t.node && t.s("amenity") == "parking") { val r = ring(t.p, true) ?: continue; val b = SBuilding(r, "", "", 0f, 1, 0, emptyMap()); var li = 0; var ll = 0f; for (i in 0 until r.size / 2) { val j = (i + 1) % (r.size / 2); val l = hypot(r[j * 2] - r[i * 2], r[j * 2 + 1] - r[i * 2 + 1]); if (l > ll) { ll = l; li = i } }
            val j = (li + 1) % (r.size / 2); val ux = (r[j * 2] - r[li * 2]) / ll; val uy = (r[j * 2 + 1] - r[li * 2 + 1]) / ll; val nx = -uy; val ny = ux; val hd = Math.toDegrees(atan2(nx, ny).toDouble()).toFloat(); var row = 0
            while (row < 12) { val o = 2.8f + row / 2 * 16f + (row % 2) * 5f; var s = 1.6f; while (s < ll) { val x = r[li * 2] + ux * s + nx * o; val y = r[li * 2 + 1] + uy * s + ny * o; val q = mix((x * 10).toInt(), (y * 10).toInt()); if (b.has(x, y) && b.has(x + nx * 2, y + ny * 2) && b.has(x - nx * 2, y - ny * 2) && free(x, y) && close(x, y, 180f)) { for (e in floatArrayOf(-1.3f, 1.3f)) ground.quad(x + ux * (e - .05f) - nx * 2.4f, y + uy * (e - .05f) - ny * 2.4f, 0f, x + ux * (e + .05f) - nx * 2.4f, y + uy * (e + .05f) - ny * 2.4f, 0f, x + ux * (e + .05f) + nx * 2.4f, y + uy * (e + .05f) + ny * 2.4f, 0f, x + ux * (e - .05f) + nx * 2.4f, y + uy * (e - .05f) + ny * 2.4f, 0f, 0xE4E2DA)
                        if (q % 100 < 58 && parked.size < 170 && parked.none { hypot(it.x - x, it.y - y) < 2.4f }) { val ty = intArrayOf(0, 1, 2, 3, 0, 2, 4)[q / 100 % 7]; parked += SParked(ty, StreetShapes.paint(ty, q / 1000), x, y, hd + if (q % 2 == 0) 180f else 0f) } }; s += 2.6f }; row++ } }
        // ---- the open ground between the houses: laid out as little parks, squares, playgrounds, never left bare
        val parkAreas = parks.map { area(it) }; val g0 = 7f; val laid = HashSet<Long>(); val taken2 = parked.map { floatArrayOf(it.x, it.y) }; val soft = land.filter { it.s("natural") == "water" || it.s("leisure") == "pitch" || it.s("amenity") == "parking" || it.s("amenity") == "fuel" }.mapNotNull { ring(it.p, false) }.map { SBuilding(it, "", "", 0f, 1, 0, emptyMap()) }
        for (gx in floor((cx - 135) / g0).toInt()..floor((cx + 135) / g0).toInt()) for (gy in floor((cy - 135) / g0).toInt()..floor((cy + 135) / g0).toInt()) { val x = (gx + .5f) * g0; val y = (gy + .5f) * g0; if (!close(x, y, 135f)) continue
            var ok = true; for (dx in -1..1) for (dy in -1..1) { val px = x + dx * 3.5f; val py = y + dy * 3.5f; if (ok && (!free(px, py) || onRoad(px, py, null, 2.6f) || soft.any { it.has(px, py) })) ok = false }; if (!ok || canalNear(x, y, 6.5f) || inRound(x, y) || beaches.any { it.has(x, y) } || parkAreas.any { it.has(x, y) }) continue
            val s = mix(gx + ((lon0 * 1e4).toInt()), gy + ((lat0 * 1e4).toInt())); val zone = mix(floor(gx / 4f).toInt() + (lon0 * 1e3).toInt(), floor(gy / 4f).toInt() + (lat0 * 1e3).toInt()); val beside = buildings.any { x > it.x0 - 9 && x < it.x1 + 9 && y > it.y0 - 9 && y < it.y1 + 9 && StreetShapes.edge(it.p, x, y) < 7.5f }; val m = solid(x, y); val pr = StreetProps(m, walls, seats); val near = close(x, y, 95f); val col = ((gx % 4) + 4) % 4; val row = ((gy % 4) + 4) % 4; val h = g0 / 2
            val inner = col in 1..2 && row in 1..2; val dir = s % 2 == 0; val ux = if (dir) 1f else 0f; val uy = if (dir) 0f else 1f; if (taken2.any { hypot(it[0] - x, it[1] - y) < 5f }) continue; laid += gx.toLong() shl 32 xor (gy.toLong() and 0xffffffffL)
            fun lawn() { ground.flat(x - h, y - h, x + h, y + h, 0f, 0x6F9048, K.GRASS); if (near) { StreetShapes.turf(m, x - h, y - h, x + h, y + h, if (close(x, y, 24f)) 78 else if (close(x, y, 60f)) 36 else 13, s); for (e in 0 until 4) if (s shr e and 3 == 0) StreetShapes.sprig(m, x + (e % 2 * 2 - 1) * 1.6f + s % 9 * .1f, y + (e / 2 * 2 - 1) * 1.7f, 0f, .4f, s + e) } }
            fun paved(c: Int) { ground.flat(x - h, y - h, x + h, y + h, 0f, c, K.SLAB) }
            when (if (beside) (if (zone / 7 % 5 < 3) 4 else 1) else intArrayOf(0, 0, 3, 2, 0, 3, 1)[zone % 7]) {
                4 -> { lawn(); if (near) when (s % 9) { 0, 1 -> tree(x, y, s / 5); 2 -> { pr.hedge(x, y + uy * 0f, ux, uy, 5f, s); pr.flowers(x + uy * 1.7f, y + ux * 1.7f, 1.6f, 1.6f, 0f, s, 14) }; 3 -> { StreetShapes.bush(m, x - 1.4f, y + 1f, 0f, .65f, s); StreetShapes.bush(m, x + 1.2f, y - .8f, 0f, .5f, s / 3) }; 4 -> pr.flowers(x, y, 3.2f, 1.4f, 0f, s, 26); 5 -> { pr.bench(x, y, ux, uy); tree(x - uy * 2f, y - ux * 2f, s / 5) }; 6 -> pr.parasol(x, y, intArrayOf(0xC23A3A, 0x2F6EA5, 0x3E8A4E)[s / 9 % 3]); else -> if (s % 2 == 0) tree(x + 1.5f, y - 1.2f, s / 7) } else if (s % 3 == 0) tree(x, y, s / 5) }
                0 -> if (col == 0 && row != 0 || row == 0 && col == 2) { paved(0xC4BBA8); if (near && s % 3 == 0) { pr.bench(x + 1.4f, y + 1.2f, 0f, 1f); pr.bin(x + 1.4f, y - .6f, s / 3) } else if (near && s % 3 == 1) pr.planter(x - 1.8f, y, 0f, 1f, s / 3) }
                     else { lawn(); tree(x + (s % 30 - 15) / 10f, y + (s / 30 % 30 - 15) / 10f, s / 7); if (near) { if (s % 3 == 0) pr.flowers(x - 1.8f, y - 1.8f, 1.7f, 1.7f, 0f, s, 16); if (s % 5 == 0) StreetShapes.bush(m, x + 2.2f, y - 2f, 0f, .6f, s) }; if (s % 4 == 0) tree(x + 2.6f, y + 2.6f, s / 9) }
                1 -> { paved(if (zone % 2 == 0) 0xC9BFB0 else 0xBEB9B0); if (near) when (s % 12) { 0, 1 -> { pr.planter(x, y, ux, uy, s / 12, 2.6f); tree(x + uy * 2.2f, y + ux * 2.2f, s / 5) }; 2 -> { pr.bench(x, y, ux, uy); pr.bin(x + ux * 1.6f, y + uy * 1.6f, s / 12); tree(x - uy * 1.8f, y - ux * 1.8f, s / 5) }; 3, 4, 5 -> tree(x, y, s / 5); 6 -> if (inner || !beside) pr.fountain(x, y) else pr.tap(x, y, ux, uy); 7 -> pr.hedge(x, y, ux, uy, 4.5f, s); 8 -> if (beside) tree(x, y, s / 5) else pr.stall(x, y, ux, uy, s / 12); 9 -> { pr.parasol(x, y, intArrayOf(0xC23A3A, 0x2F6EA5, 0x3E8A4E)[s / 12 % 3]); m.limb(x, y, .7f, x, y, .74f, .5f, .5f, .5f, .5f, 12, 0xF4F2EC); walls.box(x, y, .9f, .9f); for (g in 0 until 4) { val a = g * PI.toFloat() / 2; seat(m, x + cos(a) * .85f, y + sin(a) * .85f, cos(a), sin(a), 0x3A6A5A) } }; 10 -> if (!beside) pr.kiosk(x, y, ux, uy, s / 12) else pr.planter(x, y, ux, uy, s / 12); else -> { StreetShapes.pot(m, x, y, s); walls.box(x, y, .5f, .5f) } } }
                2 -> { ground.flat(x - h, y - h, x + h, y + h, 0f, if ((gx + gy) % 2 == 0) 0xB5694E else 0x4E8A8A, K.SAND); if (near) when (s % 6) { 0 -> pr.swings(x, y, ux, uy); 1 -> pr.slide(x, y, ux, uy); 2 -> pr.bench(x, y, ux, uy); 3 -> { m.ball(x, y, .05f, 1f, 1f, .8f, 0x2F80ED, K.PANEL, 10, 5, .5f); walls.box(x, y, 1.8f, 1.8f) }; else -> tree(x, y, s) } }
                else -> { lawn(); if (inner && col == 1 && row == 1) pr.statue(x, y) else if (inner) { if (near) pr.flowers(x, y, 4.5f, 4.5f, 0f, zone, 46) } else { tree(x, y, s); if (near) pr.hedge(x + (if (col == 0) -2.9f else 2.9f), y, 0f, 1f, 5.6f, s) } } } }
        // every lawn grows: blades, tufts, wild flowers in drifts and bushes, thinner the farther off
        val lawns = parks.map { area(it) }; val courts = land.filter { it.s("leisure") == "pitch" || it.s("leisure") == "playground" || it.s("amenity") == "parking" || it.s("amenity") == "fuel" }.mapNotNull { t -> ring(t.p, false)?.let { area(it) } }; val c1 = 3.6f
        for (gx in floor((cx - 92) / c1).toInt()..floor((cx + 92) / c1).toInt()) for (gy in floor((cy - 92) / c1).toInt()..floor((cy + 92) / c1).toInt()) { val x = (gx + .5f) * c1; val y = (gy + .5f) * c1; val d = hypot(x - cx, y - cy); if (d > 92f) continue; val bank = canals.any { it.wild && StreetShapes.near(it.p, x, y) in it.w / 2 + 1.2f..it.w / 2 + 2.6f }; if (!bank && lawns.none { it.has(x, y) }) continue
            if (!free(x, y) || deck(x, y, 1.9f) || wet(x, y) || !bank && canalNear(x, y, 1.9f) || courts.any { it.has(x, y) } || beaches.any { it.has(x, y) }) continue
            val q = mix(gx * 3 + 11, gy * 5 + 7); val m = solid(x, y); val h = if (bank) .9f else c1 / 2; StreetShapes.turf(m, x - h, y - h, x + h, y + h, if (d < 20f) 78 else if (d < 34f) 46 else if (d < 58f) 20 else 7, q, .26f)
            val drift = mix(floor(gx / 3f).toInt() + 91, floor(gy / 3f).toInt() + 17) % 5; if (d < 80f) { if (drift == 0) StreetProps(m, walls, seats).flowers(x, y, c1 * .9f, c1 * .9f, 0f, q, if (d < 45f) 12 else 6) else if (q % 6 == 0) StreetShapes.sprig(m, x + q % 13 * .1f - .6f, y + q % 17 * .1f - .8f, 0f, .45f + q % 4 * .1f, q) }
            if (q % 11 == 3 && !bank) StreetShapes.bush(m, x - .7f, y + .6f, 0f, .45f + q % 5 * .1f, q) }
        // the bare earth between the houses and the road: grass and weeds where the shader lets it turn green (the same noise, asked here)
        val c2 = 2.4f; for (gx in floor((cx - 46) / c2).toInt()..floor((cx + 46) / c2).toInt()) for (gy in floor((cy - 46) / c2).toInt()..floor((cy + 46) / c2).toInt()) { val x = (gx + .5f) * c2; val y = (gy + .5f) * c2; val d = hypot(x - cx, y - cy); if (d > 46f || green(x, y) < .42f) continue
            if ((floor(x / g0).toLong() shl 32 xor (floor(y / g0).toLong() and 0xffffffffL)) in laid || !free(x, y) || deck(x, y, 1.3f) || onRoad(x, y, null, 2.7f) || wet(x, y) || canalNear(x, y, 4f) || inRound(x, y) || lawns.any { it.has(x, y) } || courts.any { it.has(x, y) } || beaches.any { it.has(x, y) } || buildings.any { x > it.x0 - 2 && x < it.x1 + 2 && y > it.y0 - 2 && y < it.y1 + 2 && StreetShapes.edge(it.p, x, y) < 1.2f }) continue
            val q = mix(gx * 7 + 5, gy * 3 + 29); val m = solid(x, y); StreetShapes.turf(m, x - 1.2f, y - 1.2f, x + 1.2f, y + 1.2f, if (d < 22f) 30 else 12, q, .24f); if (q % 9 == 0) StreetShapes.sprig(m, x, y, 0f, .35f + q % 5 * .06f, q); if (q % 37 == 1) StreetShapes.bush(m, x, y, 0f, .5f, q) }
        // nothing stands in anything else: a parked car that touches a wall, a post or a tree goes
        val probe = FloatArray(2); parked.removeAll { p -> val (hl, hw) = StreetShapes.HALF[p.type]; val a = Math.toRadians(p.head.toDouble()); var bad = false; for (e in floatArrayOf(-1f, -.33f, .33f, 1f)) { probe[0] = p.x + sin(a).toFloat() * e * (hl - hw); probe[1] = p.y + cos(a).toFloat() * e * (hl - hw); if (walls.push(probe, hw)) bad = true }; bad || !free(p.x, p.y) }
        val s = SMesh(cells.values.sumOf { it.n } + 8); val chunks = ArrayList<SChunk>(); for ((k, m) in cells) { if (m.n == 0) continue; chunks += SChunk(((k shr 32).toInt() + .5f) * 40, (k.toInt() + .5f) * 40, s.corners, m.corners); s.add(m) }
        return SWorld(SMesh(ground.n + aprons.n + 8).also { g -> g.add(base); g.add(aprons); g.add(ground) }, pools, s, chunks, far, walls, buildings, doors, roads, parked, signs.take(64), stops, seats, cx, cy, sea, rough, shores, canals)
    }

    private fun h1(a: Float, b: Float): Float { var x = (a * .1031f).let { it - floor(it) }; var y = (b * .1030f).let { it - floor(it) }; val d = x * (y + 33.33f) + y * (x + 33.33f); x += d; y += d; return ((x + y) * x).let { it - floor(it) } }
    private fun vn(x: Float, y: Float): Float { val i = floor(x); val j = floor(y); var f = x - i; var g = y - j; f = f * f * (3 - 2 * f); g = g * g * (3 - 2 * g); val a = h1(i, j); val b = h1(i + 1, j); val c = h1(i, j + 1); val d = h1(i + 1, j + 1); return (a + (b - a) * f) * (1 - g) + (c + (d - c) * f) * g }
    /** How green the bare earth is at a place, as the shader's surface 28 draws it. */
    private fun green(x: Float, y: Float) = vn(x * .13f, y * .13f) + .25f * vn(x * 1.9f, y * 1.9f)
    private fun bench(m: SMesh, w: SWalls, x: Float, y: Float, ux: Float, uy: Float) = StreetProps(m, w).bench(x, y, ux, uy)
    private fun lamp(m: SMesh, pools: SMesh, x: Float, y: Float, nx: Float, ny: Float, tall: Boolean) { val h = if (tall) 7.2f else 4.6f; val r = if (tall) 1.6f else .9f; m.limb(x, y, 0f, x, y, h, .09f, .09f, .05f, .05f, 7, 0x9AA0A5, K.FLAT, false); m.limb(x, y, h - .05f, x - nx * r, y - ny * r, h + .25f, .05f, .05f, .035f, .035f, 5, 0x9AA0A5, K.FLAT, false); m.block(x - nx * r, y - ny * r, nx, ny, .6f, .2f, h + .2f, h + .28f, 0x7D8388); m.block(x - nx * r, y - ny * r, nx, ny, .46f, .15f, h + .17f, h + .2f, 0xFFF1C9, K.GLOW)
        val q = if (tall) 8f else 5.5f; val px = x - nx * r; val py = y - ny * r; pools.flat(px - q, py - q, px + q, py + q, 0f, 0xFFD08A, K.POOL) }
    private fun sign(m: SMesh, x: Float, y: Float, nx: Float, ny: Float, half: Float, z: Float, h: Float, id: Int, part: Float = 1f) { val rx = -ny * half; val ry = nx * half; val u = (id % 4) / 4f + (1 - part) / 8; val v = (id / 4) / 16f; m.wall(x - rx, y - ry, x + rx, y + ry, z, z + h, 0xFFFFFF, K.SIGN, u + .001f, u + .25f * part - .001f, v + .0605f, v + .002f) }
    private fun fuel(m: SMesh, w: SWalls, pools: SMesh, x: Float, y: Float, q: FloatArray?, name: String, signs: ArrayList<SSign>) { val ux = q?.get(2) ?: 1f; val uy = q?.get(3) ?: 0f; val b = board(name, "shop", 2); val c = b.bg
        m.block(x, y, ux, uy, 15f, 9f, 4.9f, 5.7f, 0xF3F3F0); m.block(x, y, ux, uy, 15.08f, 9.08f, 5.05f, 5.4f, c); for (a in floatArrayOf(-4.2f, 4.2f)) { val px = x + ux * a; val py = y + uy * a; m.block(px, py, ux, uy, .4f, .4f, 0f, 4.9f, 0xE4E4E0); m.block(px, py, ux, uy, 1.1f, 4.4f, 0f, .16f, 0xC9C5BA); w.block(px, py, ux, uy, 1.1f, 4.4f)
            for (e in floatArrayOf(-1.4f, 1.4f)) { val gx = px - uy * e; val gy = py + ux * e; m.block(gx, gy, ux, uy, .55f, .85f, .16f, 1.9f, c); m.block(gx, gy, ux, uy, .57f, .5f, 1.15f, 1.6f, 0xCFE6D8, K.GLOW) }; m.block(px, py, ux, uy, 1f, 1f, 4.84f, 4.9f, 0xFFFFFF, K.GLOW); pools.flat(px - 6, py - 6, px + 6, py + 6, 0f, 0xFFF2D8, K.POOL) }
        if (signs.size < 64 && name.isNotBlank()) { val id = signs.size; signs += b; for (e in floatArrayOf(-1f, 1f)) { sign(m, x - uy * e * 4.62f, y + ux * e * 4.62f, -uy * e, ux * e, 2f, 5.0f, .5f, id) }
            q?.let { val s = it[4]; val tx = it[0] - uy * s * (it[5] / 2 + 2.6f) + ux * 9f; val ty = it[1] + ux * s * (it[5] / 2 + 2.6f) + uy * 9f; m.block(tx, ty, ux, uy, .3f, 1.5f, 0f, 6.4f, c); for (e in floatArrayOf(-1f, 1f)) sign(m, tx + ux * e * .17f, ty + uy * e * .17f, ux * e, uy * e, .72f, 5.6f, .3f, id); w.block(tx, ty, ux, uy, .3f, 1.5f) } } }

    // ------------------------------------------------------------ a building

    /** What a house wears on top: most are flat in the south and in big blocks, a quarter mostly keeps to one sort (red tiles, dark slate, terraces), and some houses do as they like. */
    private fun roofOf(b: SBuilding): SRoof? { if (StreetRoofs.all.isEmpty() || b.kind == "mall" || b.kind == "mosque" || b.kind == "church" || b.area > 900 || b.area < 45 || b.height > 34) return null; val l = longest(b); if (b.area / (l[4] * l[5]).coerceAtLeast(1f) < .84f) return null
        val quarter = mix(floor(b.mx / 90f).toInt() + zone, floor(b.my / 90f).toInt() - zone); val flat = if (b.levels > 5) 85 else intArrayOf(72, 48, 34, 60)[quarter % 4]; if (b.seed / 7 % 100 < flat) return null
        val sort = if (b.seed / 700 % 100 < 72) quarter / 4 % 3 else b.seed / 70 % 3; val l2 = when (sort) { 0 -> StreetRoofs.red; else -> StreetRoofs.other }; return l2[b.seed / 3 % l2.size] }
    private var zone = 0
    /** The box round a house along its longest wall: middle, direction, length, width. */
    private fun longest(b: SBuilding): FloatArray { var ux = 1f; var uy = 0f; var best = 0f; val n = b.p.size / 2; for (i in 0 until n) { val j = (i + 1) % n; val dx = b.p[j * 2] - b.p[i * 2]; val dy = b.p[j * 2 + 1] - b.p[i * 2 + 1]; val l = hypot(dx, dy); if (l > best) { best = l; ux = dx / l; uy = dy / l } }
        var a0 = 1e9f; var a1 = -1e9f; var b0 = 1e9f; var b1 = -1e9f; for (i in 0 until n) { val a = b.p[i * 2] * ux + b.p[i * 2 + 1] * uy; val c = -b.p[i * 2] * uy + b.p[i * 2 + 1] * ux; a0 = min(a0, a); a1 = max(a1, a); b0 = min(b0, c); b1 = max(b1, c) }; val a = (a0 + a1) / 2; val c = (b0 + b1) / 2; return floatArrayOf(a * ux - c * uy, a * uy + c * ux, ux, uy, a1 - a0, b1 - b0) }
    private val BODY = intArrayOf(0xE9E6DF, 0xF0EEE9, 0xE4D9C4, 0xE9E6DF, 0xD8B79A, 0xDCDAD5, 0xE6CFA9, 0xC9826A, 0xCFD6D6, 0xF0EEE9, 0xE8C9A0, 0xB9A58C, 0xDDB9A8, 0xD2D7DC)
    private fun body(s: Int, k: String) = when (k) { "mosque", "church" -> 0xDDD6C4; "hospital" -> 0xE9EEF0; "school" -> intArrayOf(0xE8D9B8, 0xDDE3E6, 0xE5C3A0)[s % 3]; "mall" -> 0x8F959B; "office" -> intArrayOf(0xC9CED2, 0xE4E2DC, 0x9FA8B0)[s % 3]; else -> BODY[s % BODY.size] }
    /** The windows of a front, in one byte: their sort, how often a balcony comes, the colour of the panel beside them, the curtains. */
    private fun style(s: Int, k: String, balconies: Boolean): Int { val win = when (k) { "mall", "office" -> 3; "home", "hotel" -> intArrayOf(0, 0, 1, 2)[s / 7 % 4]; "school", "hospital" -> 1; else -> 0 }; val bal = if (balconies) 1 + s / 13 % 3 else 0; val acc = if (k == "home" || k == "hotel") intArrayOf(0, 1, 2, 1, 0, 3)[s / 3 % 6] else 0; return win or (bal shl 2) or (acc shl 4) or ((if (k == "mall" || k == "office") 0 else intArrayOf(0, 1, 2, 0, 3, 0, 2)[s / 29 % 7]) shl 6) }
    private val ACCENT = intArrayOf(0xD9D6CF, 0x3F444A, 0x9A6B43, 0xB5563C)

    private fun raise(b: SBuilding, m: SMesh, doors: List<SDoor>, walls: SWalls, free: (Float, Float) -> Boolean, near: Boolean, sea: Boolean, extra: SMesh) {
        val n = b.p.size / 2; val c = body(b.seed, b.kind); val h = b.height; val s = b.seed; val accent = ACCENT[style(s, b.kind, false) shr 4 and 3]
        if (b.kind == "roof") { m.fill(b.p, h, 0xD9DCDD, K.PANEL); for (i in 0 until n) { val j = (i + 1) % n; m.wall(b.p[i * 2], b.p[i * 2 + 1], b.p[j * 2], b.p[j * 2 + 1], h - .5f, h, 0xC23A2A); m.post(b.p[i * 2], b.p[i * 2 + 1], .12f, 0f, h, 0xC9CDD0); walls.box(b.p[i * 2], b.p[i * 2 + 1], .3f, .3f) }; return }
        val shops = doors.any { it.kind in setOf("restaurant", "cafe", "shop", "market", "pharmacy") }; val gf = min(h, if (b.kind == "mall") 4.6f else if (shops) 3.55f else 3.1f); val fl = max(1, ((h - gf + .2f) / 3.05f).toInt()); val plain = b.kind == "mosque" || b.kind == "church"; val modelled = roofOf(b) != null
        for (i in 0 until n) { val j = (i + 1) % n; val x0 = b.p[i * 2]; val y0 = b.p[i * 2 + 1]; val x1 = b.p[j * 2]; val y1 = b.p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue; walls.add(x0, y0, x1, y1)
            val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val nx = uy; val ny = -ux
            fun px(a: Float, o: Float) = x0 + ux * a + nx * o
            fun py(a: Float, o: Float) = y0 + uy * a + ny * o
            fun face(a: Float, e: Float, o: Float, z0: Float, z1: Float, col: Int, k: Float = 0f, u0: Float = 0f, u1: Float = e - a, v0: Float = z0, v1: Float = z1) = m.wall(px(a, o), py(a, o), px(e, o), py(e, o), z0, z1, col, k, u0, u1, v0, v1)
            fun slab(a: Float, e: Float, o0: Float, o1: Float, z0: Float, z1: Float, col: Int, k: Float = 0f) = m.block(px((a + e) / 2, (o0 + o1) / 2), py((a + e) / 2, (o0 + o1) / 2), ux, uy, e - a, o1 - o0, z0, z1, col, k)
            val mine = doors.filter { it.wall == i }.sortedBy { it.at }; val out = free(px(l / 2, 2.4f), py(l / 2, 2.4f)); val street = out && (mine.isNotEmpty() || l > 6f); val balc = near && out && (b.kind == "home" || b.kind == "hotel") && l > 5.5f && h > 6f && (mine.isNotEmpty() || s / 5 % 3 != 0)
            val cells = max(1, (l / 2.95f).toInt()); val cw = l / cells; val st = style(s, b.kind, balc); val u0 = (mix(s, i) % 90) * 12f; val low = l < 2.3f || h < 2.7f || plain
            // the ground floor between the doors
            fun ground(a: Float, e: Float) { if (e - a < .02f) return; val q = max(1, ((e - a) / 2.95f).toInt()); m.style = st and 0xF3; face(a, e, 0f, 0f, gf, if (shops && street) 0xC9C5BC else c, if (low || e - a < 2.2f || !out) K.PLASTER else K.FACADE, u0, u0 + q, 0f, 1f); m.style = 255; if (near && out) slab(a, e, 0f, .05f, 0f, .42f, 0x6E6C68, K.PLASTER) }
            var cur = 0f
            for (d in mine) { val a = d.at - d.w / 2; val e = d.at + d.w / 2; ground(cur, a); cur = e
                if (d.kind in setOf("restaurant", "cafe", "shop", "market", "pharmacy") || d.w > 3f) front(d, a, e, gf, ::px, ::py, ux, uy, nx, ny, m, walls, free, near, ::face, ::slab) else entrance(d, a, e, gf, c, accent, m, ux, uy, ::px, ::py, ::face, ::slab) }
            ground(cur, l)
            // the floors above
            if (h > gf + .3f) { m.style = st; face(0f, l, 0f, gf, h, c, if (low || (!out && l < 8)) K.PLASTER else K.FACADE, u0, u0 + cells, 1f, 1f + fl + .1f); m.style = 255
                if (near && out && !plain) slab(0f, l, 0f, .06f, gf - .08f, gf + .06f, if (b.kind == "mall") 0x3C4046 else accent, K.PLASTER)
                val fh = (h - gf) / (fl + .1f)
                if (balc) { val per = (st shr 2 and 3) + 1; for (q in 0 until cells) if (q % per == 1 % per) for (f in 0 until fl) { val z = gf + f * fh; val a = q * cw + cw * .05f; val e = (q + 1) * cw - cw * .05f; val dp = 1.05f; val sx = mix(s, i * 1000 + q * 20 + f); slab(a, e, 0f, dp, z - .1f, z + .08f, 0xDAD6CC, K.PLASTER)
                        val rail = if (s / 11 % 3 == 0) K.GLASS else if (s / 11 % 3 == 1) K.RAIL else K.PLASTER; val rc = if (rail == K.GLASS) 0x5E7E86 else if (rail == K.RAIL) 0x2B2F33 else accent
                        if (sx % 6 == 0) { face(a, e, dp, z + .08f, z + fh - .12f, 0x3A4A52, K.GLASS); for (g in floatArrayOf(a, e)) m.wall(px(g, 0f), py(g, 0f), px(g, dp), py(g, dp), z + .08f, z + fh - .12f, 0x3A4A52, K.GLASS) }   // closed with glass
                        else { face(a, e, dp - .03f, z + .08f, z + 1.02f, rc, rail); for (g in floatArrayOf(a, e)) m.wall(px(g, 0f), py(g, 0f), px(g, dp), py(g, dp), z + .08f, z + 1.02f, rc, rail, 0f, dp, 0f, 1f); slab(a, e, dp - .06f, dp, z + 1f, z + 1.05f, 0x2B2F33)
                            when (sx % 5) { 1 -> for (g in 0 until 4) { val o = a + .25f + g * .45f; if (o < e - .3f) face(o, o + .34f, dp + .03f, z + .45f, z + 1f, intArrayOf(0xE8E4DC, 0x4F7AC9, 0xC94F4F, 0xE6C35A, 0x6FA38A)[(sx + g) % 5]) }   // washing
                                2 -> StreetShapes.bush(m, px(a + .3f, dp - .28f), py(a + .3f, dp - .28f), z + .3f, .22f, sx); 3 -> { slab(e - .95f, e - .45f, .4f, .9f, z + .5f, z + .55f, 0xF2F2EE); slab(e - .75f, e - .65f, .6f, .7f, z + .08f, z + .5f, 0xF2F2EE) } } } } }
                // coolers on the wall
                if (near && out && b.kind != "mall" && !plain) for (q in 0 until cells) { val sx = mix(s + 5, i * 100 + q); if (sx % 5 == 0 && !(balc && q % ((st shr 2 and 3) + 1) == 1 % ((st shr 2 and 3) + 1))) { val f = sx / 5 % fl; val z = gf + f * fh + .15f; val a = q * cw - .4f; if (a > .1f && a < l - 1f) { slab(a, a + .82f, .06f, .38f, z, z + .56f, 0xE9E9E5); m.ball(px(a + .5f, .39f), py(a + .5f, .39f), z + .28f, abs(ux) * .2f + .02f, abs(uy) * .2f + .02f, .2f, 0x5A5E62, K.FLAT, 8, 4) } } } }
            else if (near) slab(0f, l, -.1f, .08f, h - .12f, h + .1f, 0x7A766E, K.PLASTER)
            if (near && out && !plain && h > 6f && b.kind != "mall") { // bands, corners, pipes
                val trim = if (s / 17 % 2 == 0) 0xEDEAE3 else accent; for (f in 1 until fl) if (s / 19 % 3 != 0) slab(0f, l, 0f, .045f, gf + f * (h - gf) / (fl + .1f) - .05f, gf + f * (h - gf) / (fl + .1f) + .05f, trim, K.PLASTER); slab(0f, l, 0f, .16f, h - .16f, h + .04f, trim, K.PLASTER)
                if (s / 23 % 2 == 0) for (g in floatArrayOf(.16f, l - .16f)) slab(g - .16f, g + .16f, 0f, .06f, 0f, h - .16f, trim, K.PLASTER); if (l > 6f) { m.limb(px(.45f, .09f), py(.45f, .09f), 0f, px(.45f, .09f), py(.45f, .09f), h, .045f, .045f, .045f, .045f, 6, 0xB9BDBF, K.FLAT, false) }
                if (shops && mine.isNotEmpty()) for (d in mine) if (d.kind != "home" && d.sign >= 0 && d.w > 3f) { val a = d.at + d.w / 2 - .12f; slab(a, a + .08f, .1f, .85f, gf + .25f, gf + 1f, board(d.name, d.kind, d.seed).bg, K.GLOW); slab(a + .02f, a + .06f, 0f, .12f, gf + .55f, gf + .6f, 0x2E3236) } }
            // the edge of the roof
            if (!plain && h > 5f && !modelled) { slab(0f, l, -.16f, .1f, h, h + .55f, if (b.kind == "mall") 0x3C4046 else c, K.PLASTER) }
            if (b.kind == "mall" && l > 14f && out && b.name.isNotBlank() && mine.isNotEmpty()) mine.firstOrNull { it.name == b.name }?.let { d -> if (d.sign >= 0) { val half = min(7f, l * .34f); sign(m, px(l / 2, .12f), py(l / 2, .12f), nx, ny, half, h - .35f - half * .25f, half * .25f, d.sign) } } }
        // the roof
        val long = longest(b); val lx = long[2]; val ly = long[3]; val model = if (modelled) roofOf(b) else null
        if (model != null) { m.fill(b.p, h + .02f, 0x8C8A86, K.PLASTER); StreetRoofs.put(m, model, long[0], long[1], lx, ly, long[4], long[5], h + .02f, min(h, 13f)) }
        else if (!plain) { m.fill(b.p, h + .02f, 0x8C8A86, K.PLASTER)
            if (near && b.kind == "home" && b.area > 70 && b.has(b.mx, b.my)) when (s % 4) { 0 -> { m.box(b.mx, b.my, 2.6f, 2.6f, h, h + 2.3f, c, K.PLASTER) }   // the stairs come out
                1 -> { val x = b.mx; val y = b.my; m.quad(x - 1f, y - .7f, h + .3f, x + 1f, y - .7f, h + .3f, x + 1f, y + .7f, h + 1.2f, x - 1f, y + .7f, h + 1.2f, 0x1C2A40, K.GLASS); m.limb(x - 1.1f, y + .85f, h + 1.35f, x + 1.1f, y + .85f, h + 1.36f, .28f, .28f, .28f, .28f, 8, 0xD9DCDD, K.PANEL) } }   // a sun heater
        }
        if (b.kind == "mosque") { m.fill(b.p, h, 0x9A978E, K.PLASTER); if (b.area > 60f) { val r = min(sqrt(b.area) * .36f, 12f); m.limb(b.mx, b.my, h, b.mx, b.my, h + r * .35f, r, r, r, r, 16, 0xDDD6C4, K.PLASTER, false); m.ball(b.mx, b.my, h + r * .35f, r * 1.02f, r * 1.02f, r * .85f, 0x6F8088, K.PANEL, 18, 7, .5f); m.post(b.mx, b.my, .06f, h + r * 1.2f, h + r * 1.2f + 1.2f, 0xD9B45A)
                val qx = b.p[0] + (b.p[0] - b.mx) * .05f; val qy = b.p[1] + (b.p[1] - b.my) * .05f; val t = h + 17; m.limb(qx, qy, 0f, qx, qy, h + 1, 1.25f, 1.25f, 1.1f, 1.1f, 12, 0xE4DECD, K.PLASTER); m.limb(qx, qy, h + 1, qx, qy, t, .85f, .85f, .75f, .75f, 12, 0xE4DECD, K.PLASTER, false); for (z in floatArrayOf(h + 8, h + 13)) { m.limb(qx, qy, z - .7f, qx, qy, z, .8f, .8f, 1.35f, 1.35f, 12, 0xCFC8B6, K.PLASTER); m.limb(qx, qy, z, qx, qy, z + .9f, 1.35f, 1.35f, 1.35f, 1.35f, 12, 0xCFC8B6, K.RAIL, false) }; m.limb(qx, qy, t, qx, qy, t + 4.5f, .95f, .95f, .02f, .02f, 12, 0x5C6E78, K.PANEL); m.post(qx, qy, .04f, t + 4.4f, t + 5.4f, 0xD9B45A); walls.box(qx, qy, 2.2f, 2.2f) } }
        if (b.kind == "church") { for (i in 0 until n) { val j = (i + 1) % n; m.quad(b.p[i * 2], b.p[i * 2 + 1], h, b.p[j * 2], b.p[j * 2 + 1], h, b.mx + (b.p[j * 2] - b.mx) * .3f, b.my + (b.p[j * 2 + 1] - b.my) * .3f, h + 4f, b.mx + (b.p[i * 2] - b.mx) * .3f, b.my + (b.p[i * 2 + 1] - b.my) * .3f, h + 4f, 0x6B5A50, K.TILE, 0f, 0f, 9f, 6f) }; val d = doors.firstOrNull(); val qx = b.mx + ((d?.x ?: b.mx) - b.mx) * .75f; val qy = b.my + ((d?.y ?: b.my) - b.my) * .75f; m.box(qx, qy, 3f, 3f, h - .5f, h + 9f, 0xD4CCB8, K.BRICK); m.limb(qx, qy, h + 9, qx, qy, h + 14, 2.1f, 2.1f, .02f, .02f, 4, 0x5A6A6A, K.TILE); m.box(qx, qy, .1f, .1f, h + 14, h + 15.4f, 0xD9B45A); m.box(qx, qy, .7f, .1f, h + 14.8f, h + 14.9f, 0xD9B45A) }
    }

    /** The way into a house: a deep door with glass in it, a roof over it, bells and a lamp. */
    private fun entrance(d: SDoor, a: Float, e: Float, gf: Float, c: Int, accent: Int, m: SMesh, ux: Float, uy: Float, px: (Float, Float) -> Float, py: (Float, Float) -> Float, face: (Float, Float, Float, Float, Float, Int, Float, Float, Float, Float, Float) -> Unit, slab: (Float, Float, Float, Float, Float, Float, Int, Float) -> Unit) {
        fun f(x: Float, y: Float, o: Float, z0: Float, z1: Float, col: Int, k: Float = 0f) = face(x, y, o, z0, z1, col, k, 0f, y - x, z0, z1)
        val i = a + .22f; val j = e - .22f; val t = 2.35f; val deep = -.32f; val leaf = intArrayOf(0x3A2A20, 0x2E3338, 0x5A3A26, 0x6A2A26)[d.seed % 4]
        f(a, i, 0f, 0f, gf, accent, K.PLASTER); f(j, e, 0f, 0f, gf, accent, K.PLASTER); f(i, j, 0f, t, gf, c, K.PLASTER)
        m.wall(px(i, 0f), py(i, 0f), px(i, deep), py(i, deep), 0f, t, 0xC9C5BA, K.PLASTER); m.wall(px(j, deep), py(j, deep), px(j, 0f), py(j, 0f), 0f, t, 0xC9C5BA, K.PLASTER); m.quad(px(i, 0f), py(i, 0f), t, px(j, 0f), py(j, 0f), t, px(j, deep), py(j, deep), t, px(i, deep), py(i, deep), t, 0xBDB9AE)
        f(i, j, deep, 0f, t, leaf); val w = j - i; f(i + w * .18f, i + w * .5f, deep + .06f, .5f, 2.0f, 0x2A3A40, K.GLASS); f(i + w * .6f, i + w * .84f, deep + .06f, .9f, 2.0f, 0x2A3A40, K.GLASS); slab(i + w * .53f, i + w * .56f, deep + .05f, deep + .12f, .85f, 1.35f, 0xC9CDD0, 0f)
        slab(a - .15f, e + .15f, 0f, .95f, 2.55f, 2.68f, accent, K.PLASTER); slab(a, e, 0f, .45f, 0f, .1f, 0xBDB9AE, K.PLASTER); slab(j + .05f, j + .17f, 0f, .06f, 1.25f, 1.6f, 0x9AA0A6, 0f); slab((a + e) / 2 - .12f, (a + e) / 2 + .12f, .3f, .5f, 2.5f, 2.55f, 0xFFE9B8, K.GLOW)
        if (d.sign >= 0) sign(m, px((a + e) / 2, .97f), py((a + e) / 2, .97f), uy, -ux, (e - a) / 2 + .1f, 2.7f, ((e - a) / 2 + .1f) * .25f, d.sign)
    }
    /** A shop's front: dark frames, glass one sees the room through, its board, an awning, and tables or plants before it. */
    private fun front(d: SDoor, a: Float, e: Float, gf: Float, px: (Float, Float) -> Float, py: (Float, Float) -> Float, ux: Float, uy: Float, nx: Float, ny: Float, m: SMesh, walls: SWalls, free: (Float, Float) -> Boolean, near: Boolean,
                      face: (Float, Float, Float, Float, Float, Int, Float, Float, Float, Float, Float) -> Unit, slab: (Float, Float, Float, Float, Float, Float, Int, Float) -> Unit) {
        val s = d.seed; val dark = intArrayOf(0x23272B, 0x2E2A26, 0x3A3F45, 0x1E2A26)[s % 4]; val food = d.kind == "restaurant" || d.kind == "cafe"; val sill = if (food) .75f else .22f; val sc = if (food && s % 2 == 0) 0xA9713F else dark; val c = d.at; val top = gf - .82f
        fun f(x: Float, y: Float, o: Float, z0: Float, z1: Float, col: Int, k: Float = 0f) { m.style = s % 100 * 2 + 20 + (if (food) 1 else 0); face(x, y, o, z0, z1, col, k, x, y, z0, z1); m.style = 255 }
        slab(a, a + .16f, -.05f, .07f, 0f, gf, dark, 0f); slab(e - .16f, e, -.05f, .07f, 0f, gf, dark, 0f)
        for ((x, y) in listOf(a + .16f to c - .62f, c + .62f to e - .16f)) { if (y - x < .1f) continue; slab(x, y, -.05f, .05f, 0f, sill, sc, if (food && s % 2 == 0) K.WOOD else 0f); f(x, y, 0f, sill, top, 0x9FB6BE, K.SHOP); val q = max(1, ((y - x) / 2f).toInt()); for (g in 1 until q) { val o = x + (y - x) * g / q; slab(o - .03f, o + .03f, -.02f, .05f, sill, top, dark, 0f) } }
        // the door: glass, a frame, a bar
        f(c - .56f, c + .56f, -.06f, .08f, 2.25f, 0x9FB6BE, K.SHOP); slab(c - .62f, c - .55f, -.08f, .06f, 0f, top, dark, 0f); slab(c + .55f, c + .62f, -.08f, .06f, 0f, top, dark, 0f); slab(c - .55f, c + .55f, -.08f, .06f, 2.25f, 2.33f, dark, 0f); f(c - .55f, c + .55f, -.02f, 2.33f, top, 0x9FB6BE, K.SHOP); slab(c - .55f, c + .55f, -.08f, .04f, 0f, .08f, dark, 0f); slab(c + .36f, c + .4f, -.05f, .06f, .8f, 1.4f, 0xC9CDD0, 0f)
        val b = board(d.name, d.kind, s); slab(a - .02f, e + .02f, -.02f, .16f, top, gf, b.bg, K.PANEL)
        if (d.sign >= 0) { val pt = b.part; val sh = min(.74f, (e - a - .2f) / (8 * pt)); sign(m, px(c, .19f), py(c, .19f), nx, ny, sh * 4 * pt, top + .41f - sh / 2, sh, d.sign, pt) }
        if (food || s % 3 == 0) { val col = intArrayOf(0x8E2A2A, 0x1F4A3A, 0x23272B, 0x7A4A2A, 0x2A4A6E, 0xB53A2E)[s / 4 % 6]; val z = top + .02f; val o = if (food) 1.7f else 1.1f; m.quad(px(a, .17f), py(a, .17f), z, px(a, o), py(a, o), z - .42f, px(e, o), py(e, o), z - .42f, px(e, .17f), py(e, .17f), z, col); m.quad(px(a, o), py(a, o), z - .64f, px(e, o), py(e, o), z - .64f, px(e, o), py(e, o), z - .42f, px(a, o), py(a, o), z - .42f, (col shr 1 and 0x7F7F7F) + 0x303030) }
        if (d.kind == "pharmacy") { slab(e - .5f, e - .42f, .1f, .8f, 3.0f, 3.2f, 0xE01F26, K.GLOW); slab(e - .5f, e - .42f, .35f, .55f, 2.75f, 3.45f, 0xE01F26, K.GLOW) }
        if (!near) return
        for (o in floatArrayOf(a + .35f, e - .35f)) if (free(px(o, .5f), py(o, .5f))) { StreetShapes.pot(m, px(o, .42f), py(o, .42f), s + (o * 10).toInt()); walls.box(px(o, .42f), py(o, .42f), .5f, .5f) }
        if (food) { var o = a + 1.3f; var k = 0; while (o < e - 1f) { if (abs(o - c) > 1.35f) { val tx = px(o, 1.15f); val ty = py(o, 1.15f); if (free(tx, ty) && free(px(o, 2.2f), py(o, 2.2f))) { m.post(tx, ty, .035f, 0f, .72f, 0x2A2D30); m.limb(tx, ty, .72f, tx, ty, .75f, .36f, .36f, .36f, .36f, 12, if (s % 2 == 0) 0xA9713F else 0xE9E6DF, K.WOOD); m.post(tx, ty, .04f, .75f, .87f, 0xF4F2EC); for (g in floatArrayOf(-1f, 1f)) seat(m, tx + ux * g * .62f, ty + uy * g * .62f, ux * g, uy * g, if (s % 3 == 0) 0x4FA08A else 0x2E3236); walls.box(tx, ty, 1f, 1f) } }; o += 2.1f; k++ } }
        if (d.kind == "market") for (g in 0 until 3) { val o = a + .9f + g * 1.05f; if (o < c - 1f && free(px(o, .6f), py(o, .6f))) { slab(o - .45f, o + .45f, .15f, .85f, .35f, .6f, 0x8E6A44, K.WOOD); slab(o - .4f, o + .4f, .3f, .7f, 0f, .35f, 0x5A4632, 0f); for (x in 0 until 5) for (y in 0 until 3) m.ball(px(o - .34f + x * .17f, .27f + y * .2f), py(o - .34f + x * .17f, .27f + y * .2f), .63f, .08f, .08f, .07f, intArrayOf(0xD8402F, 0xF0A030, 0x6FA03A)[g], K.FLAT, 6, 4); walls.box(px(o, .5f), py(o, .5f), .8f, .7f) } }
    }
    /** A chair; [ux],[uy] points to its back. */
    private fun seat(m: SMesh, x: Float, y: Float, ux: Float, uy: Float, c: Int) { m.block(x, y, ux, uy, .42f, .42f, .43f, .47f, c); m.block(x + ux * .2f, y + uy * .2f, ux, uy, .04f, .42f, .47f, .88f, c); for (e in floatArrayOf(-.17f, .17f)) for (g in floatArrayOf(-.17f, .17f)) m.post(x + ux * e - uy * g, y + uy * e + ux * g, .015f, 0f, .43f, 0x2A2D30, K.FLAT, 4) }
}
