package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

/** One building as the map gives it: its outline (and yards) as lon, lat, lon, lat..., and its heights. [outline] marks one whose parts are given too. */
internal class RawBuilding(val ring: DoubleArray, val holes: List<DoubleArray>, val height: Double, val min: Double, val outline: Boolean, /** Its colour on the map, or nothing. */ val colour: String = "")

/** A building in metres round the middle of the view, with what the plan found out about it. */
internal class CityBuilding(val pts: Array<DoubleArray>, val holes: List<Array<DoubleArray>>, val h0: Double, val min: Double, val hash: Int) {
    var h = h0
    val known = abs(h0 - 5.0) > .01
    val area = abs(ringArea(pts))
    val cx: Double; val cy: Double
    val ang: Double; val ca: Double; val sa: Double
    val u0: Double; val u1: Double; val v0: Double; val v1: Double
    /** Sides of its box that touch a neighbour: 1 the v0 side, 2 u1, 4 v1, 8 u0. */
    var touch = 0
    var part = false
    var holy = false
    /** A house of the 19th century that gets its stone front (see [MapHeritage]), a church in brick, and what the map's data knows of it. */
    var old = false
    var church = false
    var tag: OldTag? = null
    var kind = ""
    var taken = false
    /** Too far for its model: the model's wall and roof colours, so it is the same building from afar. */
    var plainWall = -1; var plainRoof = 0; var plainDay = 0
    val len get() = u1 - u0
    val wid get() = v1 - v0
    val fill get() = if (len * wid > 1) area / (len * wid) else 0.0
    val dist get() = hypot(cx, cy)

    init {
        var a2 = 0.0; var sx = 0.0; var sy = 0.0
        for (i in pts.indices) { val p = pts[i]; val q = pts[(i + 1) % pts.size]; val k = p[0] * q[1] - q[0] * p[1]; a2 += k; sx += (p[0] + q[0]) * k; sy += (p[1] + q[1]) * k }
        if (abs(a2) > 1e-6) { cx = sx / (3 * a2); cy = sy / (3 * a2) } else { cx = pts.sumOf { it[0] } / pts.size; cy = pts.sumOf { it[1] } / pts.size }
        // the box that fits tightest, turned along one of the building's own walls
        var best = Double.MAX_VALUE; var bAng = 0.0; val box = DoubleArray(4)
        for (i in pts.indices) {
            val p = pts[i]; val q = pts[(i + 1) % pts.size]
            if (hypot(q[0] - p[0], q[1] - p[1]) < 1.0) continue
            val a = atan2(q[1] - p[1], q[0] - p[0]); val c = cos(a); val s = sin(a)
            var ua = 1e9; var ub = -1e9; var va = 1e9; var vb = -1e9
            for (r in pts) { val u = r[0] * c + r[1] * s; val v = -r[0] * s + r[1] * c; if (u < ua) ua = u; if (u > ub) ub = u; if (v < va) va = v; if (v > vb) vb = v }
            val ar = (ub - ua) * (vb - va)
            if (ar < best - .01) { best = ar; bAng = a; box[0] = ua; box[1] = ub; box[2] = va; box[3] = vb }
        }
        ang = bAng; ca = cos(bAng); sa = sin(bAng); u0 = box[0]; u1 = box[1]; v0 = box[2]; v1 = box[3]
    }

    fun has(x: Double, y: Double) = inRing(x, y, pts) && holes.none { inRing(x, y, it) }
    fun x(u: Double, v: Double) = u * ca - v * sa
    fun y(u: Double, v: Double) = u * sa + v * ca

    companion object {
        fun ringArea(p: Array<DoubleArray>): Double { var a = 0.0; for (i in p.indices) { val q = p[(i + 1) % p.size]; a += p[i][0] * q[1] - q[0] * p[i][1] }; return a / 2 }
        fun inRing(x: Double, y: Double, p: Array<DoubleArray>): Boolean {
            var c = false; var j = p.size - 1
            for (i in p.indices) { val a = p[i]; val b = p[j]; if ((a[1] > y) != (b[1] > y) && x < (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) + a[0]) c = !c; j = i }
            return c
        }
    }
}

/**
 * What stands where in the 3D city close up. The map's data groups all buildings of one height into a single shape and, in Türkiye, knows the
 * height of about one in ten; here every building is taken on its own, and
 * - a quarter keeps one style: each model is chosen from the few of its neighbourhood, and close neighbours are often alike;
 * - a building that touches its neighbours gets a front made for a row, turned to the street, with blind walls between;
 * - a height nobody recorded is guessed from the known ones around and how tightly the place is built; single houses only stand where it is open;
 * - a shopping centre or a hall keeps its own outline and gets a life on its roof: pitches, parked cars, a pool, gardens, a café, people;
 * - cars are parked along the small streets.
 * No Android in here, so it can be tried on real map data on a computer.
 */
/** [night]: the dark colours (night or a black ground); [glow]: the windows lit, only with the city's lights on (a black ground alone left every window yellow). */
internal class CityPlan(private val lon0: Double, private val lat0: Double, private val night: Boolean, private val patterns: Boolean, private val glow: Boolean = night) {
    private val kx = cos(Math.toRadians(lat0)) * 111320.0
    private val ky = 110540.0
    val all = ArrayList<CityBuilding>()
    private val grid = HashMap<Long, ArrayList<CityBuilding>>()
    private val main = StringBuilder(); private val walls = StringBuilder()
    var shapes = 0; private set
    var models = 0; private set
    var cars = 0; private set

    fun xOf(lon: Double) = (lon - lon0) * kx
    fun yOf(lat: Double) = (lat - lat0) * ky
    fun lonOf(x: Double) = lon0 + x / kx
    fun latOf(y: Double) = lat0 + y / ky
    private fun key(x: Double, y: Double) = (floor(x / CELL).toLong() shl 32) xor (floor(y / CELL).toLong() and 0xffffffffL)
    private fun at(x: Double, y: Double): CityBuilding? = grid[key(x, y)]?.firstOrNull { it.has(x, y) }

    // ---------------------------------------------------------------- the buildings

    /** Takes the buildings within [reach] metres, nearest first, [most] of them; [holy] are places of worship and castles (x, y, radius), which keep their own look. */
    fun read(raw: List<RawBuilding>, reach: Double, most: Int, holy: List<DoubleArray>, gone: (CityBuilding) -> Boolean = { false }) {
        val outlines = ArrayList<CityBuilding>(); val list = ArrayList<CityBuilding>()
        for (r in raw) {
            val n = r.ring.size / 2
            if (n < 4) continue
            val fx = xOf(r.ring[0]); val fy = yOf(r.ring[1])
            if (abs(fx) > reach + 200 || abs(fy) > reach + 200) continue
            val b = CityBuilding(metres(r.ring) ?: continue, r.holes.mapNotNull { metres(it) }, if (r.height <= 0) 5.0 else r.height, maxOf(0.0, r.min), hashOf(r.ring))
            if (b.area < 6 || b.dist > reach || gone(b)) continue
            if (r.outline) outlines += b else list += b
        }
        // tiles overlap at their edges: the same building comes twice, sometimes cut; the largest piece stays
        list.sortByDescending { it.area }
        // a shape that several others stand in is an outline drawn round a group (or a whole quarter): the buildings stay, not the shape round them
        for (b in list) put(b)
        val round = list.filter { b -> b.area > 900 && run {
            var n = 0; var sum = 0.0; val met = HashSet<CityBuilding>()
            for (o in inside(b)) if (o !== b && o.area < b.area * .6 && met.add(o) && b.has(o.cx, o.cy)) { n++; sum += o.area }
            n >= 4 && sum > b.area * .35 } }.toHashSet()
        grid.clear(); list.removeAll(round)
        val seen = HashSet<String>()
        for (b in list) {
            b.part = b.min > .5 || outlines.any { it.has(b.cx, b.cy) }
            // a part that stands wholly inside another shape only flickers through its walls
            if (grid[key(b.cx, b.cy)]?.any { it.min <= b.min + .1 && it.h0 >= b.h0 - .1 && it.has(b.cx, b.cy) } == true) continue
            if (b.part) { if (!seen.add("${(b.cx / 2).roundToInt()} ${(b.cy / 2).roundToInt()} ${(b.area / 5).roundToInt()} ${b.h0} ${b.min}")) continue }
            else if (grid[key(b.cx, b.cy)]?.any { !it.part && it.has(b.cx, b.cy) } == true) continue
            all += b; put(b)
        }
        all.sortBy { it.dist }
        while (all.size > most) all.removeAt(all.size - 1)
        grid.clear(); all.forEach { put(it) }
        for (b in all) for (o in holy) if (o.size > 3 && o[3] > 0 && b.min < .5 && (hypot(o[0] - b.cx, o[1] - b.cy) < o[2] || b.has(o[0], o[1]))) b.church = true
        for (b in all) b.holy = holy.any { hypot(it[0] - b.cx, it[1] - b.cy) < it[2] || b.has(it[0], it[1]) }
        study()
    }

    /** The buildings in the squares [b] covers. */
    private fun inside(b: CityBuilding): List<CityBuilding> {
        val x0 = b.pts.minOf { it[0] }; val x1 = b.pts.maxOf { it[0] }; val y0 = b.pts.minOf { it[1] }; val y1 = b.pts.maxOf { it[1] }; val out = ArrayList<CityBuilding>()
        var x = floor(x0 / CELL) * CELL; while (x <= x1) { var y = floor(y0 / CELL) * CELL; while (y <= y1) { grid[key(x + 1, y + 1)]?.let { out += it }; y += CELL }; x += CELL }
        return out
    }
    private fun put(b: CityBuilding) {
        val xs = b.pts.minOf { it[0] }..b.pts.maxOf { it[0] }; val ys = b.pts.minOf { it[1] }..b.pts.maxOf { it[1] }
        var x = floor(xs.start / CELL)
        while (x * CELL <= xs.endInclusive) {
            var y = floor(ys.start / CELL)
            while (y * CELL <= ys.endInclusive) { grid.getOrPut(key(x * CELL + 1, y * CELL + 1)) { ArrayList(6) }.add(b); y++ }
            x++
        }
    }

    private fun metres(r: DoubleArray): Array<DoubleArray>? {
        val out = ArrayList<DoubleArray>(r.size / 2)
        for (i in 0 until r.size / 2) {
            val x = xOf(r[i * 2]); val y = yOf(r[i * 2 + 1])
            if (out.isEmpty() || abs(out.last()[0] - x) > .05 || abs(out.last()[1] - y) > .05) out += doubleArrayOf(x, y)
        }
        if (out.size > 1 && abs(out.first()[0] - out.last()[0]) < .05 && abs(out.first()[1] - out.last()[1]) < .05) out.removeAt(out.size - 1)
        return if (out.size < 3) null else out.toTypedArray()
    }

    /** The same building has the same number at every visit (its place, to about two metres). */
    private fun hashOf(r: DoubleArray): Int {
        var x = 0.0; var y = 0.0; val n = r.size / 2
        for (i in 0 until n) { x += r[i * 2]; y += r[i * 2 + 1] }
        return mix((x / n * 5e4).roundToLong().toInt(), (y / n * 5e4).roundToLong().toInt())
    }

    private fun study() {
        // how much of the ground is built on, and the heights that are known, by squares of 100 and 300 metres
        val built = HashMap<Long, Double>(); val tall = HashMap<Long, ArrayList<Double>>()
        // the squares lie fixed on the ground, not round the view: a guessed height stays the same wherever one looks from
        fun k(x: Double, y: Double, s: Double, i: Int = 0, j: Int = 0) = ((floor(lonOf(x) / (s * 1.2e-5)).toLong() + i) shl 32) xor ((floor(latOf(y) / (s * 9e-6)).toLong() + j) and 0xffffffffL)
        for (b in all) if (!b.part) {
            built[k(b.cx, b.cy, 100.0)] = (built[k(b.cx, b.cy, 100.0)] ?: 0.0) + b.area
            if (b.known && b.h0 >= 7 && b.h0 < 40) tall.getOrPut(k(b.cx, b.cy, 300.0)) { ArrayList() }.add(b.h0)
        }
        for (b in all) {
            if (b.part || b.holy) continue
            // the neighbours: a side is shared when two of three points just outside it lie in another building
            val n = 3
            for (side in 0 until 4) {
                var hit = 0
                for (i in 1..n) {
                    val t = i / (n + 1.0); val o = 1.0
                    val u = when (side) { 0, 2 -> b.u0 + b.len * t; 1 -> b.u1 + o; else -> b.u0 - o }
                    val v = when (side) { 1, 3 -> b.v0 + b.wid * t; 0 -> b.v0 - o; else -> b.v1 + o }
                    val o2 = at(b.x(u, v), b.y(u, v)); if (o2 != null && o2 !== b) hit++
                }
                if (hit >= 2) b.touch = b.touch or (1 shl side)
            }
            var sum = 0.0; val near = ArrayList<Double>()
            for (i in -1..1) for (j in -1..1) { sum += built[k(b.cx, b.cy, 100.0, i, j)] ?: 0.0; tall[k(b.cx, b.cy, 300.0, i, j)]?.let { near += it } }
            val share = sum / 90000.0
            val small = b.area < 45 || minOf(b.len, b.wid) < 6.0
            val alone = b.touch == 0 && share < .16
            val house = alone && !small && b.area < 230 && b.h0 <= 8.5 && b.len / b.wid < 2.6
            if (!b.known) b.h = when {
                small -> 3.2
                house -> 5.8 + (b.hash % 3) * .4
                b.area > 1400 -> 9.0 + b.hash % 4
                else -> {
                    val mid = if (near.size >= 4) near.sorted()[near.size / 2] / 3.4 else 2.6 + share * 6
                    val floors = (mid.roundToInt() + intArrayOf(-1, 0, 0, 0, 1)[(b.hash / 5) % 5]).coerceIn(3, if (b.area < 90) 5 else 7)
                    floors * 3.1 + .5
                }
            }
            val front = minOf(b.len, b.wid)
            b.kind = when {
                small -> ""
                b.h >= 34 && front >= 9 && b.fill > .6 -> "tower"
                b.area > 1400 && b.h < 40 || b.area > 700 && b.fill < .7 && b.h < 14 -> "big"
                b.fill < (if (b.touch != 0) .84 else .74) -> ""
                house -> "house"
                else -> "flat"      // the front decides between a small block, a big one and a row, see [place]
            }
        }
    }

    // ---------------------------------------------------------------- the models

    private fun mix(a: Int, b: Int): Int { var h = a * 73856093 xor b * 19349663; h = h xor (h ushr 13); h *= 1274126177; return (h xor (h ushr 16)) and 0x7fffffff }

    /** The quarter a place belongs to: patches of about 250 m with uneven borders, the same at every visit. */
    private fun quarter(x: Double, y: Double): Int {
        val gx = lonOf(x) / .003; val gy = latOf(y) / .0023
        val ix = floor(gx).toInt(); val iy = floor(gy).toInt(); var best = 1e9; var id = 0
        for (i in -1..1) for (j in -1..1) {
            val h = mix(ix + i, iy + j)
            val d = hypot(ix + i + (h % 97) / 97.0 - gx, iy + j + (h / 97 % 89) / 89.0 - gy)
            if (d < best) { best = d; id = h }
        }
        return id
    }

    /** The model for [b]: a few of the quarter's style, and most often the same one as next door. */
    private fun choose(b: CityBuilding, kind: String, stock: Map<String, Map<String, List<Map3d.Model>>>, own: List<Map3d.Model>, inRow: Boolean): Map3d.Model? {
        if (own.isNotEmpty() && ((b.hash / 11) % 100 < 35 || stock[kind].isNullOrEmpty())) return own[(b.hash / 1103) % own.size]
        val groups = stock[kind] ?: return null
        val q = quarter(b.cx, b.cy)
        val want = when (kind) {
            "house" -> HOUSES[q % HOUSES.size].let { if (b.hash % 23 == 0) "odd" else it }
            "tower" -> if (inRow) listOf("home", "glass", "dark")[(q + b.hash % 2) % 3] else listOf("glass", "classic", "dark", "home", "icon")[(q + b.hash % 3) % 5]
            "block" -> if (b.touch == 0 && b.area > 450 && b.hash % 5 == 0) "shape" else STYLES[q % STYLES.size]
            else -> STYLES[q % STYLES.size]
        }.let { w -> if (kind != "tower" && w != "shape" && b.hash % 9 == 4) STYLES[(q / 5 + b.hash / 9) % STYLES.size] else w }   // now and then one of another time
        val l = groups[want] ?: groups.values.firstOrNull() ?: return null
        // a row of attached buildings gets the full choice of that style's models (not just the first five), so it reads less repeated
        val few = if (kind == "tower" || want == "shape" || kind == "row") l.size else minOf(5, l.size)
        val pocket = mix(floor(lonOf(b.cx) / .0006).toInt(), floor(latOf(b.cy) / .00046).toInt())
        // a row building almost never copies its own neighbour's exact model; the others still often do, as a real quarter does
        val i = if (kind != "row" && b.hash % 10 < 4) pocket % few else b.hash / 10 % few
        return l[(q / 7 + i) % l.size]
    }

    /**
     * Puts the models down, nearest first, until [budget] pieces are drawn. [roads] are street pieces (x, y, x, y) the fronts look at;
     * [density] says for how many of a kind in a hundred.
     */
    fun place(stock: Map<String, Map<String, List<Map3d.Model>>>, own: (String) -> List<Map3d.Model>, density: (String) -> Int, roads: List<DoubleArray>, budget: Int) {
        val near = HashMap<Long, ArrayList<DoubleArray>>()
        for (r in roads) { val n = maxOf(1, (hypot(r[2] - r[0], r[3] - r[1]) / 30).toInt()); var was = 0L
            for (i in 0..n) { val q = key(r[0] + (r[2] - r[0]) * i / n, r[1] + (r[3] - r[1]) * i / n); if (i == 0 || q != was) near.getOrPut(q) { ArrayList() }.add(r); was = q } }
        for (b in all) {
            if (b.church && church(b)) continue
            if (b.old && dress(b, near, budget)) continue
            val mine = b.kind == "" || (b.kind == "big" && b.h < 14)
            val type = if (b.kind == "tower") "tower" else if (minOf(b.len, b.wid) < 13.5 && b.touch != 0) "row" else if (b.h >= 15 || b.area > 380) "block" else "flat"
            // the user's own models keep their share; the rest are the houses of the street game
            if (!(b.kind == "big" && b.h < 14) && Map3d.enabled[type] != false && !(!mine && own(type).isNotEmpty() && b.hash / 11 % 100 < 35) && shell(b, near, budget, b.hash / 7 % 100 < density(type))) continue
            if (b.kind == "" || b.kind == "big" || b.holy) continue
            // the street side: the open side of the box that lies nearest a street
            var turn = 0; var bd = 1e9
            for (s in 0 until 4) {
                if (b.touch and (1 shl s) != 0) continue
                val u = when (s) { 1 -> b.u1 + 3; 3 -> b.u0 - 3; else -> (b.u0 + b.u1) / 2 }; val v = when (s) { 0 -> b.v0 - 3; 2 -> b.v1 + 3; else -> (b.v0 + b.v1) / 2 }
                val x = b.x(u, v); val y = b.y(u, v)
                var d = 45.0; for (i in -1..1) for (j in -1..1) near[key(x + i * CELL, y + j * CELL)]?.forEach { r -> d = minOf(d, away(x, y, r)) }
                // a free long side is the likelier front where no street tells
                val w = d + (if ((s % 2 == 0) == (b.len >= b.wid)) 0.0 else 4.0)
                if (w < bd) { bd = w; turn = s }
            }
            val front = if (turn % 2 == 0) b.len else b.wid; val deep = if (turn % 2 == 0) b.wid else b.len
            val left = b.touch and (1 shl ((turn + 3) % 4)) != 0; val right = b.touch and (1 shl ((turn + 1) % 4)) != 0
            val back = b.touch and (1 shl ((turn + 2) % 4)) != 0
            val kind = when {
                b.kind != "flat" -> b.kind
                (left || right) && front < 13.5 -> "row"
                b.h >= 15 && front >= 13 && deep >= 9 || b.area > 380 -> "block"
                else -> "flat"
            }
            if (Map3d.enabled[kind] == false || (b.hash / 7) % 100 >= density(kind)) continue
            // a long building is several doors side by side, not one stretched picture
            val ideal = when (kind) { "tower" -> if (front > deep * 1.9) maxOf(deep * 1.2, 20.0) else 1e9; "row" -> 8.0; "flat" -> 15.0; "block" -> 25.0; else -> 1e9 }
            val doors = if (front > ideal * 1.55) (front / ideal).roundToInt().coerceIn(1, 6) else 1
            val m = choose(b, kind, stock, own(kind), doors > 1) ?: continue
            if (shapes > budget || b.dist > 430) { b.plainDay = m.wall; b.plainWall = tone(m.wall, .95 + (b.hash / 31 % 12) / 100.0, false, false); b.plainRoof = tone(m.roof, .95 + (b.hash / 31 % 12) / 100.0, false, false); continue }
            b.taken = true; models++
            val tint = .95 + (b.hash / 31 % 12) / 100.0; val lit = b.hash / 13 % 100 < 58
            val uc = (b.u0 + b.u1) / 2; val vc = (b.v0 + b.v1) / 2; val w = front / doors
            for (sh in Map3d.shapes(m.at(b.dist), w, deep, b.h, tiers = if (b.dist < 90) 6 else 4, round = if (b.dist < 90) 14 else 8)) {
                // only a pane set in a wall lights up; a glass or slate-blue roof stays a roof
                val x0 = sh.pts.minOf { it.first }; val x1 = sh.pts.maxOf { it.first }; val y0 = sh.pts.minOf { it.second }; val y1 = sh.pts.maxOf { it.second }
                val c = tone(sh.color, tint, lit, sh.h < b.h * .97 && (minOf(x1 - x0, y1 - y0) < 1.3 || sh.h - sh.b < 2.2 && sh.h < b.h * .9))
                val shown = if (sh.h < b.h * .97) glass(c, b, turn, (x0 + x1) / 2, (y0 + y1) / 2, w, deep) else c
                for (k in 0 until doors) {
                    val off = (k - (doors - 1) / 2.0) * w
                    open(sh.b, sh.h, shown)
                    for (i in 0..sh.pts.size) {
                        val p = sh.pts[i % sh.pts.size]; var x = p.first + off; var y = p.second
                        // a saçak, balcony or roof edge that would reach past a touching side is cut at that side, so it never pokes into the neighbour
                        if (left) x = maxOf(x, -front / 2); if (right) x = minOf(x, front / 2); if (back) y = minOf(y, deep / 2)
                        val (u, v) = when (turn) { 0 -> x to y; 1 -> -y to x; 2 -> -x to -y; else -> y to -x }
                        point(b.x(uc + u, vc + v), b.y(uc + u, vc + v), i == 0)
                    }
                    close()
                }
            }
        }
    }

    // ---------------------------------------------------------------- the stone houses of the old quarters

    /**
     * Finds the old houses: those the map's data calls old ([tags]), most of a quarter that is known to be old, and anywhere the narrow houses
     * that stand shoulder to shoulder on a street for walkers ([walks]: x, y, x, y).
     */
    fun mark(walks: List<DoubleArray>, tags: List<OldTag>) {
        for (t in tags) { val x = xOf(t.lon); val y = yOf(t.lat); (at(x, y) ?: continue).let { b -> if (b.tag == null || t.age > b.tag!!.age) b.tag = t } }
        val near = HashMap<Long, ArrayList<DoubleArray>>()
        for (r in walks) { val n = maxOf(1, (hypot(r[2] - r[0], r[3] - r[1]) / 30).toInt()); var was = 0L
            for (i in 0..n) { val q = key(r[0] + (r[2] - r[0]) * i / n, r[1] + (r[3] - r[1]) * i / n); if (i == 0 || q != was) near.getOrPut(q) { ArrayList() }.add(r); was = q } }
        for (b in all) {
            val t = b.tag; if (t != null && t.church && b.min < .5) { b.church = true; continue }
            if (b.holy || b.part || b.min > .5 || b.area < 28) continue
            if (t != null && t.age != 0) { b.old = t.age > 0 && b.h < 45; continue }
            if (b.h > 27 || b.area > 3200) continue
            val la = latOf(b.cy); val lo = lonOf(b.cx); val s = StreetFronts.seed(la, lo); val share = MapHeritage.core(la, lo); val roll = s / 13 % 100
            b.old = if (share > 0) roll < share else {
                val tall = StreetFronts.quarter(la, lo)
                if (tall > 0 && !StreetFronts.abroad(la, lo) && b.area < 1600 && StreetFronts.old(s, tall, false)) true
                else if (StreetFronts.abroad(la, lo)) false   // these towns have the fronts of their own country
                else { val a = b.touch; val rows = (a and 5) == 5 || (a and 10) == 10
                    rows && minOf(b.len, b.wid) < 13 && b.area < 420 && b.h < 22 && roll < 70 && (-1..1).any { i -> (-1..1).any { j -> near[key(b.cx + i * CELL, b.cy + j * CELL)]?.any { away(b.cx, b.cy, it) < maxOf(b.len, b.wid) / 2 + 7 } == true } } } }
        }
    }

    /** The outline without its needless corners, the inside on its left. */
    private fun outline(b: CityBuilding): Array<DoubleArray> { val r = StreetMansard.plain(FloatArray(b.pts.size * 2) { b.pts[it / 2][it % 2].toFloat() }); val p = Array(r.size / 2) { doubleArrayOf(r[it * 2].toDouble(), r[it * 2 + 1].toDouble()) }; if (CityBuilding.ringArea(p) < 0) p.reverse(); return p }

    /** The colour of a piece of an old house as the light has it now, on a side that looks to ([nx], [ny]). */
    private fun lit(c: Int, pane: Int, tint: Double, nx: Double, ny: Double): Int = when {
        pane == MapHeritage.WALL -> calm(c, tint)
        !night -> mirror(tone(if (pane == MapHeritage.LIT) 0x4A5970 else if (pane == MapHeritage.SHOP) 0x2E3A48 else c, 1.0, false, false), nx, ny)
        glow && pane == MapHeritage.LIT -> 0xE8B45C
        glow && pane == MapHeritage.SHOP -> 0xD9A050
        else -> 0x141B24
    }

    /** Stone, tiles and plaster of an old house: softer than the painted houses. */
    private fun calm(c: Int, tint: Double): Int { if (night) return tone(c, tint, false, false); val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val m = (r + g + b) / 3.0; return rgb((m + (r - m) * 1.06) * tint, (m + (g - m) * 1.06) * tint, (m + (b - m) * 1.06) * tint) }

    /** Writes what [make] draws, or what it drew the last time for the same [key]. */
    private fun once(key: String, make: () -> Unit) {
        val k = MapHeritage.kept(key)
        if (k != null) { if (k.first.isNotEmpty()) { if (main.isNotEmpty()) main.append(','); main.append(k.first) }; shapes += k.second; return }
        val from = main.length; val had = shapes; make()
        MapHeritage.keep(key, if (main.length > from) main.substring(if (from == 0) 0 else from + 1) else "", shapes - had)
    }

    /** The old house [b] with its stone front to the street; from far off it is a plain body in the same colours. */
    private fun dress(b: CityBuilding, near: HashMap<Long, ArrayList<DoubleArray>>, budget: Int): Boolean {
        val la = latOf(b.cy); val lo = lonOf(b.cx); val tall = StreetFronts.quarter(la, lo); val s = StreetFronts.seed(la, lo)
        if (!b.known) { if (tall == 2 && b.area >= 45) b.h = maxOf(b.h, 12.9 + b.hash / 9 % 3 * 3.1) else if (tall != 2 && b.area < 150) b.h = minOf(b.h, if (b.hash / 9 % 3 == 0) 6.9 else 10.1) }
        val h = b.h; if (h < 5.0) return false
        val k = MapHeritage.look(s, h, minOf(b.len, b.wid), b.tag); val tint = .96 + (s / 31 % 9) / 100.0
        b.plainDay = k.wall; b.plainWall = calm(k.wall, tint); b.plainRoof = calm(k.cover, tint)
        if (shapes > budget || b.dist > 440) return true
        b.taken = true; models++
        val lod = if (b.dist < 60 && shapes < budget * 4 / 10) 0 else if (b.dist < 110 && shapes < budget * 6 / 10) 1 else if (b.dist < 180 && shapes < budget * 8 / 10) 2 else 3
        once("${b.hash} ${b.area.toInt()} ${(h * 10).toInt()} ${b.touch} $lod $night$glow ${(sunX * 4).roundToInt()} ${(sunY * 4).roundToInt()} ${b.tag?.let { "${it.style} ${it.roof} ${it.wall}" }}") {
            val p = outline(b); val n = p.size; val whole = b.holes.isEmpty()
            slab(b, 0.0, k.ground, calm(k.stone, tint), if (whole) p else b.pts); slab(b, k.ground, h, b.plainWall, if (whole) p else b.pts)
            // each wall: 0 against a neighbour, 1 to a yard, 2 to the street
            val state = IntArray(n); val walk = BooleanArray(n); var best = -1; var bl = 0.0
            for (i in 0 until n) { val a = p[i]; val c = p[(i + 1) % n]; val l = hypot(c[0] - a[0], c[1] - a[1]); if (l < .5) continue; val nx = (c[1] - a[1]) / l; val ny = -(c[0] - a[0]) / l
                var hit = 0; var close = 0; for (t in doubleArrayOf(.2, .5, .8)) { val x = a[0] + (c[0] - a[0]) * t; val y = a[1] + (c[1] - a[1]) * t; val o = at(x + nx, y + ny); if (o != null && o !== b) hit++ else { val f = at(x + nx * 3.2, y + ny * 3.2); if (f != null && f !== b) close++ } }
                if (hit >= 2) continue
                val x = (a[0] + c[0]) / 2 + nx * 2; val y = (a[1] + c[1]) / 2 + ny * 2; var d = 45.0; for (q in -1..1) for (w in -1..1) near[key(x + q * CELL, y + w * CELL)]?.forEach { r -> val e = away(x, y, r); if (e < d) d = e; if (r[4] == 0.0 && e < 12) walk[i] = true }
                state[i] = if (d < 14 && close < 2) 2 else 1; if (l > bl) { bl = l; best = i } }
            if (state.none { it == 2 } && best >= 0) state[best] = 2
            for (i in 0 until n) { if (state[i] == 0) continue; val a = p[i]; val c = p[(i + 1) % n]; val l = hypot(c[0] - a[0], c[1] - a[1]); if (l < 2.2) continue; val yard = state[i] == 1; if (yard && lod == 3 || lod == 3 && l < bl * .6) continue
                val nx = (c[1] - a[1]) / l; val ny = -(c[0] - a[0]) / l
                fun round(j: Int, e: Int): Boolean { val q = p[(j + n) % n]; val m = p[(j + 1 + n) % n]; val z = p[(j + 2 + n) % n]; return state[(e + n) % n] != 0 && (m[0] - q[0]) * (z[1] - m[1]) - (m[1] - q[1]) * (z[0] - m[0]) > 0 }
                val shop = !yard && (walk[i] || (tall == 2 || k.kind != 4) && s / 37 % 10 < 6 || s / 37 % 10 < 2)
                MapHeritage.front(a[0], a[1], c[0], c[1], h, k, s, if (yard) 2 else if (lod == 0 && (l > 40 || l > 26 && b.dist > 45)) 1 else lod, shop, round(i - 1, i - 1), round(i, i + 1), yard, glow) { r, lo2, hi, col, pane -> many(r, lo2, hi, lit(col, pane, tint, nx, ny)) }
                if (k.roof == MapHeritage.MANSARD && whole && lod < 2 && !yard) MapHeritage.dormers(a[0], a[1], c[0], c[1], h, k, s, lod) { r, lo2, hi, col, pane -> many(r, lo2, hi, lit(col, pane, tint, nx, ny)) } }
            val flat = FloatArray(n * 2) { p[it / 2][it % 2].toFloat() }
            val roofed = whole && MapHeritage.roof(flat, h, k, minOf(b.len, b.wid), lod) { r, lo2, hi, col, _ -> many(r, lo2, hi, calm(col, tint)) }
            if (!roofed) { slab(b, h, h + .1, b.plainRoof, if (whole) p else b.pts); if (lod < 2 && k.roof == MapHeritage.FLAT) roofBits(b) }
            // chimneys on the walls to the neighbours
            if (lod < 2 && roofed) for (e in doubleArrayOf(.12, .88)) { val u = b.u0 + b.len * e; val v = b.v0 + b.wid * (if (s % 2 == 0) .36 else .64); if (!b.has(b.x(u, v), b.y(u, v))) continue; val z = h + (if (k.roof == MapHeritage.MANSARD) 3.9 else 2.1)
                fun stack(x: Double, y: Double, z0: Double, z1: Double, c: Int) = quad(b.x(u - x, v - y), b.y(u - x, v - y), b.x(u + x, v - y), b.y(u + x, v - y), b.x(u + x, v + y), b.y(u + x, v + y), b.x(u - x, v + y), b.y(u - x, v + y), z0, z1, calm(c, tint))
                stack(.3, .7, h, z, 0xA25C44); stack(.38, .78, z, z + .16, 0xCFC4AE); stack(.12, .5, z + .16, z + .5, 0xB5654A) }
        }
        return true
    }

    /** A church in brick: its walls; the roof and the tower of a known one come from [MapRoofs]. */
    private fun church(b: CityBuilding): Boolean {
        if (b.area < 40 || b.dist > 700) return false
        b.h = MapHeritage.churchHeight(b.h0, b.area); b.taken = true; models++; val lod = if (b.dist < 120) 0 else if (b.dist < 260) 1 else 2; val s = b.hash; val brick = MapHeritage.brick(s)
        once("c ${b.hash} ${b.area.toInt()} ${b.touch} $lod $night$glow ${(sunX * 4).roundToInt()} ${(sunY * 4).roundToInt()} ${b.holy}") {
            val p = outline(b); val n = p.size; slab(b, 0.0, b.h, calm(brick, 1.0), if (b.holes.isEmpty()) p else b.pts)
            for (i in 0 until n) { val a = p[i]; val c = p[(i + 1) % n]; val l = hypot(c[0] - a[0], c[1] - a[1]); if (l < 2.4) continue; val nx = (c[1] - a[1]) / l; val ny = -(c[0] - a[0]) / l; val o = at((a[0] + c[0]) / 2 + nx, (a[1] + c[1]) / 2 + ny); if (o != null && o !== b && o.h > b.h * .6) continue
                MapHeritage.church(a[0], a[1], c[0], c[1], b.h, s, lod, brick) { r, lo2, hi, col, pane -> many(r, lo2, hi, lit(col, if (pane == MapHeritage.PANE) MapHeritage.LIT else pane, 1.0, nx, ny)) } }
            if (!b.holy) { val k = MapHeritage.look(s, b.h, minOf(b.len, b.wid), OldTag(0.0, 0.0, 1, "gothic", "gabled", brick, true)); val flat = FloatArray(n * 2) { p[it / 2][it % 2].toFloat() }
                if (b.holes.isNotEmpty() || !MapHeritage.roof(flat, b.h, k, minOf(b.len, b.wid), lod) { r, lo2, hi, col, _ -> many(r, lo2, hi, calm(col, 1.0)) }) slab(b, b.h, b.h + .3, calm(k.cover, 1.0)) }
        }
        return true
    }
    /** Several blocks of one colour as one shape. */
    private fun many(r: List<DoubleArray>, b: Double, h: Double, c: Int) {
        main.append(if (main.isEmpty()) "" else ",").append("{\"type\":\"Feature\",\"properties\":{\"b\":"); num(main, b, 2); main.append(",\"h\":"); num(main, h, 2); main.append(",\"c\":\"#")
        for (i in 20 downTo 0 step 4) main.append("0123456789ABCDEF"[c shr i and 15]); main.append("\"},\"geometry\":{\"type\":\"MultiPolygon\",\"coordinates\":[")
        for ((j, q) in r.withIndex()) { if (j > 0) main.append(','); main.append("[["); val n = q.size / 2; for (i in 0..n) point(q[i % n * 2], q[i % n * 2 + 1], i == 0); main.append("]]") }
        main.append("]}}"); shapes += r.size
    }

    // ---------------------------------------------------------------- the houses as they stand in the walk through the streets

    /** Builds [b] on its own outline with the very fronts the street game gives it; false for what is no such house. */
    private fun shell(b: CityBuilding, near: HashMap<Long, ArrayList<DoubleArray>>, budget: Int, wanted: Boolean): Boolean {
        if (b.part || b.holy || b.kind == "house" || b.area < 40 || b.area > 6000 || b.min > .5) return false
        val la = latOf(b.cy); val lo = lonOf(b.cx); val tall = StreetFronts.quarter(la, lo); val away = StreetFronts.abroad(la, lo); val s = StreetFronts.seed(la, lo)
        if (tall == 2 && !b.known && b.kind != "") b.h = maxOf(b.h, 12.9 + b.hash / 9 % 3 * 3.1)
        val h = b.h; if (h < 5.4 || h > 150) return false
        val front = if (h <= (if (away) 36 else 25) && b.area < (if (away) 6000 else 1600) && StreetFronts.old(s, tall, away)) StreetFronts.at(la, lo, s) else -1
        if (front < 0 && (!wanted || b.area < 60)) return false
        // an apartment or tower of today is left to the models; the historic fronts stay
        if (front < 0 && Map3d.ready && b.kind != "" && b.kind != "big") return false
        val old = if (front >= 0) StreetFronts.ALL[front] else null
        val new = if (old == null) StreetModern.at(SBuilding(FloatArray(b.pts.size * 2) { b.pts[it / 2][it % 2].toFloat() }, "home", "", h.toFloat(), maxOf(1, ((h - .6) / 3.05).toInt()), b.hash, emptyMap()).also { it.skin = s }, la, lo) else null
        val paint = old?.let { it.walls[s % it.walls.size] } ?: StreetModern.color(new!!, s); val steep = StreetMansard.kind(front)
        val cover = if (steep) (if (s / 5 % 4 == 0) StreetMansard.ZINC[s / 7 % 4] else StreetMansard.SLATE[s / 7 % 5]) else intArrayOf(0xA9A498, 0x9A9B9F, 0xA45A3F, 0xB3ABA0)[s / 5 % 4]
        b.plainDay = paint; b.plainWall = tone(paint, 1.0, false, false); b.plainRoof = tone(cover, 1.0, false, false)
        if (shapes > budget || b.dist > 400) return true
        b.taken = true; models++; val lit = s / 13 % 100 < 58; val tint = .95 + (s / 31 % 12) / 100.0
        val fl = old?.let { max(1, ((h - .3) / 3.2).roundToInt() - 1) } ?: 0; val gf = if (old == null) minOf(h, 3.1) else if (h < 5.0) h * .5 else minOf(3.7, h / (fl + 1) * 1.1)
        val trim = old?.trim ?: new!!.accent; val stone = old?.let { when (it.stone) { 1 -> 0xB3A894; 2 -> 0xDCD8CE; 3 -> 0x6E6B6C; 4 -> 0xA15A42; 5, 6 -> trim; else -> paint } } ?: paint
        slab(b, 0.0, gf, tone(stone, tint, lit, false)); slab(b, gf, h, tone(paint, tint, lit, false))
        // its walls, the ones to the street with all that is on them; farther off only what still shows
        val lod = if (b.dist < 105 && shapes < budget * 6 / 10) 0 else if (b.dist < 230 && shapes < budget * 8 / 10) 1 else 2
        val ccw = CityBuilding.ringArea(b.pts) > 0; val n = b.pts.size
        for (i in 0 until n) { val p = b.pts[if (ccw) i else n - 1 - i]; val q = b.pts[if (ccw) (i + 1) % n else (2 * n - 2 - i) % n]; val l = hypot(q[0] - p[0], q[1] - p[1]); if (l < 2.6) continue
            val ux = (q[0] - p[0]) / l; val uy = (q[1] - p[1]) / l; val mx = (p[0] + q[0]) / 2; val my = (p[1] + q[1]) / 2
            val o1 = at(mx + uy * 1.0, my - ux * 1.0); if (o1 != null && o1 !== b && o1.h > h - 3.5) continue
            var away2 = 45.0; for (a in -1..1) for (c in -1..1) near[key(mx + a * CELL, my + c * CELL)]?.forEach { r -> away2 = minOf(away2, away(mx + uy * 2, my - ux * 2, r)) }
            val street = away2 < 13 || b.touch == 0 && h > 12; if (!street && (lod > 0 || b.dist > 60)) continue
            if (lod == 2) { for (f in 0 until (if (old != null) fl else max(1, ((h - gf + .2) / 3.05).toInt()))) { val fh = if (old != null) (h - gf) / fl else 3.05; val z = gf + f * fh; 
                fun c(e: Double, o: Double) = doubleArrayOf(p[0] + ux * e + uy * o, p[1] + uy * e - ux * o)
                val a0 = c(.6, .08); val a1 = c(l - .6, .08); val a2 = c(l - .6, -.1); val a3 = c(.6, -.1); quad(a0[0], a0[1], a1[0], a1[1], a2[0], a2[1], a3[0], a3[1], z + fh * .34, z + fh * .74, mirror(tone(StreetWorld.shade(paint, .62f), tint, lit, false), uy, -ux)) }; continue }
            val fine = if (h > 40) -1 else if (!street) 0 else if (b.dist < 40 && shapes < budget / 3) 2 else if (lod == 0) 1 else 0
            val doors = if (old != null) StreetFronts.count(l.toFloat(), b.area.toFloat(), s) else 1; val w = l / doors
            for (k in 0 until doors) { val t = if (doors == 1) s else StreetShapes.mix(s, k); val list = if (new != null) StreetModern.blocks(new, w, .4, h, s, fine) else StreetFronts.blocks(if (doors == 1) old!! else StreetFronts.next(front, t), w, .4, h, t, fine, back = false, roof = false).let { if (doors == 1) it.drop(2) else it }
                val mid = (k + .5) * w; for (sh in list) { val c = tone(sh.color, tint, t / 13 % 100 < 58, sh.color == 0x34445E); open(sh.b, sh.h, if (sh.color == 0x34445E) mirror(c, uy, -ux) else c)
                    for (j in 0..sh.pts.size) { val v = sh.pts[j % sh.pts.size]; val x = mid + v.first; val out = -(v.second + .2) + .03; point(p[0] + ux * x + uy * out, p[1] + uy * x - ux * out, j == 0) }; close() } } }
        // the roof on the same outline
        val ring = StreetMansard.plain(FloatArray(n * 2) { b.pts[it / 2][it % 2].toFloat() })
        fun lay(r: FloatArray, lo2: Double, hi: Double, c: Int) = slab(b, lo2, hi, tone(c, tint, false, false), Array(r.size / 2) { doubleArrayOf(r[it * 2].toDouble(), r[it * 2 + 1].toDouble()) })
        val whole = b.holes.isEmpty()
        if (steep && whole && StreetMansard.inset(ring, .55f) != null) { var z = h; val zinc = StreetMansard.ZINC[s / 11 % 4]; val tiers = if (lod == 0) 5 else if (lod == 1) 3 else 2; for (k in 0 until tiers) { val r = StreetMansard.inset(ring, .12f + k * 1.1f / tiers) ?: break; lay(r, z, z + 2.5 / tiers, cover); z += 2.5 / tiers }
            StreetMansard.inset(ring, 1.3f)?.let { lay(it, z, z + .22, zinc) } ?: StreetMansard.inset(ring, .5f)?.let { lay(it, z, z + .12, zinc) }; if (lod < 2) StreetMansard.inset(ring, 2.9f)?.let { lay(it, z + .22, z + .6, zinc) }
            if (lod < 2) for (i in 0 until n) { val p = b.pts[if (ccw) i else n - 1 - i]; val q = b.pts[if (ccw) (i + 1) % n else (2 * n - 2 - i) % n]; val l = hypot(q[0] - p[0], q[1] - p[1]); if (l < 2.6) continue; val ux = (q[0] - p[0]) / l; val uy = (q[1] - p[1]) / l; val o = at((p[0] + q[0]) / 2 + uy, (p[1] + q[1]) / 2 - ux); if (o != null && o !== b) continue
                val g = max(1, (l / (2.5 + s % 3 * .35)).toInt()); for (k in 0 until g) { val u = l * (k + .5) / g; fun box(e: Double, o0: Double, o1: Double, z0: Double, z1: Double, c: Int, pane: Boolean) { val x0 = p[0] + ux * u; val y0 = p[1] + uy * u; quad(x0 - ux * e + uy * o1, y0 - uy * e - ux * o1, x0 + ux * e + uy * o1, y0 + uy * e - ux * o1, x0 + ux * e + uy * o0, y0 + uy * e - ux * o0, x0 - ux * e + uy * o0, y0 - uy * e - ux * o0, z0, z1, tone(c, tint, lit, pane)) }
                    box(.52, -1.0, -.04, h + .3, h + 1.75, trim, false); box(.38, -.5, 0.0, h + .45, h + 1.6, 0x34445E, true) } }
            if (lod < 2) for (e in doubleArrayOf(.1, .9)) { val u = b.u0 + b.len * e; val v = b.v0 + b.wid * (if (s % 2 == 0) .35 else .65); if (!b.has(b.x(u, v), b.y(u, v))) continue
                fun stack(a0: Double, a1: Double, z0: Double, z1: Double, c: Int) = quad(b.x(u - a0, v - a1), b.y(u - a0, v - a1), b.x(u + a0, v - a1), b.y(u + a0, v - a1), b.x(u + a0, v + a1), b.y(u + a0, v + a1), b.x(u - a0, v + a1), b.y(u - a0, v + a1), z0, z1, tone(c, tint, false, false))
                stack(.22, 1.1, h, z + 1.5, 0xB9A78F); stack(.12, .95, z + 1.5, z + 1.95, 0xC0714E) } }
        else { val rim = if (whole) StreetMansard.inset(ring, .28f) else null; if (rim == null) slab(b, h, h + .4, b.plainRoof) else { slab(b, h, h + .5, tone(if (old?.top == 3) trim else paint, tint, false, false)); lay(rim, h + .5, h + .53, cover); roofBits(b) } }
        return true
    }
    /** Glass on a side that looks to ([x], [y]): it mirrors the bright sky towards the sun and is darker away from it. */
    private fun mirror(c: Int, x: Double, y: Double): Int { if (night || sunX == 0.0 && sunY == 0.0) return c; val r = c shr 16 and 255; val g = c shr 8 and 255; val q = c and 255; val k = (x * sunX + y * sunY).let { if (it > 0) it * .55 else it * .25 }; return if (k > 0) rgb(r + (176 - r) * k, g + (204 - g) * k, q + (226 - q) * k) else rgb(r * (1 + k), g * (1 + k), q * (1 + k)) }

    private fun away(x: Double, y: Double, r: DoubleArray): Double {
        val dx = r[2] - r[0]; val dy = r[3] - r[1]; val l = dx * dx + dy * dy
        val t = if (l < 1e-6) 0.0 else (((x - r[0]) * dx + (y - r[1]) * dy) / l).coerceIn(0.0, 1.0)
        return hypot(x - r[0] - dx * t, y - r[1] - dy * t)
    }

    /** Where the light comes from (east, north), told before the models are put down: glass on that side mirrors the bright sky, on the other it is dark. */
    var sunX = 0.0; var sunY = 0.0
    private fun glass(c: Int, b: CityBuilding, turn: Int, mx: Double, my: Double, w: Double, deep: Double): Int {
        val r = c shr 16 and 255; val g = c shr 8 and 255; val q = c and 255
        if (night || sunX == 0.0 && sunY == 0.0 || q <= r + 14 || r + g + q >= 480 || q < g) return c
        val side = abs(mx) / maxOf(w, 1.0) > abs(my) / maxOf(deep, 1.0); val fx = if (side) (if (mx < 0) -1.0 else 1.0) else 0.0; val fy = if (side) 0.0 else if (my < 0) -1.0 else 1.0
        val (u, v) = when (turn) { 0 -> fx to fy; 1 -> -fy to fx; 2 -> -fx to -fy; else -> fy to -fx }
        val k = (b.x(u, v) * sunX + b.y(u, v) * sunY).let { if (it > 0) it * .55 else it * .25 }
        return if (k > 0) rgb(r + (176 - r) * k, g + (204 - g) * k, q + (226 - q) * k) else rgb(r * (1 + k), g * (1 + k), q * (1 + k))
    }

    /** A model's colour on this building: a shade of its own, and in the dark dimmed, with some windows lit. */
    private fun tone(c: Int, tint: Double, lit: Boolean, pane: Boolean): Int {
        val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
        // by day a fuller colour than the paint chart's, which the light washes out
        if (!night) { val m = (r + g + b) / 3.0; return rgb((m + (r - m) * 1.22) * tint, (m + (g - m) * 1.22) * tint, (m + (b - m) * 1.22) * tint) }
        val glass = pane && b > r + 14 && r + g + b < 480 && b >= g
        // lit windows stand out more clearly at night, a dark one stays properly dark beside them
        if (glass) return if (lit && glow) 0xE8B45C else 0x141B24
        return rgb(r * .5 * tint, g * .5 * tint, b * .52 * tint)
    }
    private fun rgb(r: Double, g: Double, b: Double) = (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)
    private fun day(c: Int) = if (night) rgb((c shr 16 and 255) * .5, (c shr 8 and 255) * .5, (c and 255) * .52) else c

    // ---------------------------------------------------------------- the plain buildings

    /** Every building without a model, on its own outline: walls with one of the [fronts] pictures (or a plain colour), and a roof slab. */
    fun plain(wallCount: Int, fronts: Int) {
        for (b in all) {
            if (b.taken) continue
            // far off: one body, but with windows on it and in the colour its model has close up (bare boxes stood there before)
            if (b.plainWall >= 0) {
                if (patterns) wall(b, MapSources.nearWall(b.plainDay, b.hash), when { b.h < 8 -> intArrayOf(0, 2, 3, 7)[b.hash / 3 % 4]; b.h < 16 -> intArrayOf(3, 4, 5, 7, 2)[b.hash / 3 % 5]; b.h < 28 -> intArrayOf(4, 5, 6, 7)[b.hash / 3 % 4]; b.h < 55 -> intArrayOf(5, 6, 8)[b.hash / 3 % 3]; else -> 8 + b.hash % 2 }.coerceAtMost(fronts - 1))
                else slab(b, b.min, b.h, b.plainWall)
                slab(b, b.h, b.h + .45, b.plainRoof); continue
            }
            val q = quarter(b.cx, b.cy)
            // the quarter's walls: five neighbouring colours of the palette
            val w = (q % wallCount + b.hash % 5) % wallCount
            val f = when { b.h < 8 -> intArrayOf(0, 1, 2, 3)[(q + b.hash % 2) % 4]; b.h < 14 -> intArrayOf(3, 4, 5, 7)[(q + b.hash % 2) % 4]; b.h < 26 -> intArrayOf(4, 5, 6, 7)[(q + b.hash % 2) % 4]; b.h < 55 -> intArrayOf(5, 6, 8)[(q + b.hash % 2) % 3]; else -> 8 + b.hash % 2 }
            wall(b, w, minOf(f, fronts - 1))
            if (b.kind != "big") { slab(b, b.h + .02, b.h + .4 + b.hash % 9 * .03, day((if (b.h < 14) ROOFS_LOW else ROOFS_HIGH)[(q + b.hash % 3) % 8])); roofBits(b) }
        }
    }

    /** A building's walls as one body with the painted front [f] in the colour [w]. */
    private fun wall(b: CityBuilding, w: Int, f: Int) {
        walls.append(if (walls.isEmpty()) "" else ",").append("{\"type\":\"Feature\",\"properties\":{\"b\":"); num(walls, b.min, 2); walls.append(",\"h\":"); num(walls, b.h, 2)
        walls.append(",\"w\":").append(w)
        if (patterns) walls.append(",\"p\":\"pv").append(w).append('_').append(f).append(if (night) "_n" else "").append('"')
        walls.append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":["); ring(walls, b.pts); b.holes.forEach { walls.append(','); ring(walls, it) }; walls.append("]}}")
    }

    /** A flat roof is rarely bare in a Turkish street: a chimney, a shed, a satellite dish, a terrace rail or washing on a line. One in three roofs stays plain. */
    private fun roofBits(b: CityBuilding) {
        if (b.holy || b.len < 5 || b.wid < 5 || b.dist > 320) return
        val z = b.h
        fun at(u: Double, v: Double): DoubleArray = doubleArrayOf(b.x(u, v), b.y(u, v))
        fun box(u0: Double, u1: Double, v0: Double, v1: Double, lo: Double, hi: Double, c: Int) {
            val a = at(u0, v0); val e = at(u1, v0); val f = at(u1, v1); val g = at(u0, v1)
            quad(a[0], a[1], e[0], e[1], f[0], f[1], g[0], g[1], z + lo, z + hi, day(c))
        }
        fun disc(u: Double, v: Double, r: Double, lo: Double, hi: Double, c: Int) { val p = at(u, v); round(p[0], p[1], r, z + lo, z + hi, day(c), 10) }
        val cu = (b.u0 + b.u1) / 2; val cv = (b.v0 + b.v1) / 2
        val cornerU = if (b.hash % 2 == 0) b.u0 + .9 else b.u1 - .9; val cornerV = if ((b.hash / 2) % 2 == 0) b.v0 + .9 else b.v1 - .9
        val away = if (cornerU > cu) -1.6 else 1.6
        when ((b.hash / 17) % 9) {
            0 -> { // a brick chimney with its cap (baca)
                box(cornerU - .35, cornerU + .35, cornerV - .35, cornerV + .35, 0.0, 1.1, 0xA2563A); box(cornerU - .45, cornerU + .45, cornerV - .45, cornerV + .45, 1.1, 1.2, 0x5A5A5A)
            }
            1 -> { // a small storage shed (depo)
                box(cornerU - .9, cornerU + .9, cornerV - .7, cornerV + .7, 0.0, 1.5, 0xC8C2B4); box(cornerU - .95, cornerU + .95, cornerV - .75, cornerV + .75, 1.5, 1.65, 0x8A8378)
            }
            2 -> { // a satellite dish on its pole (çanak anten), the roof's usual decoration
                box(cornerU - .06, cornerU + .06, cornerV - .06, cornerV + .06, 0.0, 1.3, 0x6A6A6A); disc(cornerU + away * .25, cornerV, .45, 1.0, 1.08, 0xDADADA)
            }
            3 -> { // a terrace with a low rail (teras)
                box(cu - 2.4, cu + 2.4, cv - 1.6, cv - 1.5, 0.0, .9, 0xB8B2A4); box(cu - 2.4, cu + 2.4, cv + 1.5, cv + 1.6, 0.0, .9, 0xB8B2A4)
                box(cu - 2.5, cu - 2.4, cv - 1.6, cv + 1.6, 0.0, .9, 0xB8B2A4); box(cu + 2.4, cu + 2.5, cv - 1.6, cv + 1.6, 0.0, .9, 0xB8B2A4)
            }
            4 -> { // washing on a line (çamaşır ipi), two posts and a few coloured pieces
                box(cornerU - 1.6, cornerU - 1.5, cornerV - .06, cornerV + .06, 0.0, 1.5, 0x8A8378); box(cornerU + 1.5, cornerU + 1.6, cornerV - .06, cornerV + .06, 0.0, 1.5, 0x8A8378)
                box(cornerU - 1.5, cornerU + 1.5, cornerV - .03, cornerV + .03, 1.45, 1.5, 0x5A5A5A)
                val tones = intArrayOf(0xE8E4DA, 0xCB5A4A, 0x4C7FB0, 0xE8D15A)
                for (i in 0 until 3) { val u = cornerU - 1.0 + i * 1.0; box(u - .32, u + .32, cornerV - .04, cornerV + .04, .75, 1.42, tones[(b.hash + i) % tones.size]) }
            }
            5 -> { // a chimney and a dish together, the busiest roofs
                box(cornerU - .35, cornerU + .35, cornerV - .35, cornerV + .35, 0.0, 1.1, 0xA2563A); disc(cornerU + away, cornerV, .45, .95, 1.03, 0xDADADA)
            }
            6, 7 -> {} // a bare roof, still the most common
            else -> {}
        }
    }

    private fun ring(sb: StringBuilder, p: Array<DoubleArray>) {
        sb.append('[')
        for (i in 0..p.size) { val q = p[i % p.size]; if (i > 0) sb.append(','); sb.append('['); num(sb, lonOf(q[0]), 7); sb.append(','); num(sb, latOf(q[1]), 7); sb.append(']') }
        sb.append(']')
    }
    private fun slab(b: CityBuilding, lo: Double, hi: Double, c: Int, p: Array<DoubleArray> = b.pts) {
        head(lo, hi, c); ring(main, p); if (p === b.pts) b.holes.forEach { main.append(','); ring(main, it) }; main.append("]}}"); shapes++
    }

    // ---------------------------------------------------------------- shopping centres, halls, schools: the big roofs

    /** Glass along the ground and a coloured band under the roof on the building's own outline, then the roof and what is on it. */
    fun bigRoofs(people: List<Map3d.Model>, cars: List<Map3d.Model>, budget: Int) {
        for (b in all) {
            if (b.kind != "big" || b.holy || b.old || b.church || shapes > budget || b.h >= 14 && StreetFronts.quarter(latOf(b.cy), lonOf(b.cx)) > 0) continue
            val h = b.h; val sign = intArrayOf(0xC8372D, 0x2F6FB5, 0x2E8B57, 0xE08A1E, 0x7A3E8E)[b.hash % 5]
            if (h > 6) grown(b, .1)?.let { p -> slab(b, h - 1.3, h - .6, day(sign), p) }
            if (h > 6 && b.dist < 420) shopWindows(b)
            val deck = h + .3
            slab(b, h, deck, day(intArrayOf(0xB9B6AF, 0xA7A9AC, 0xC4C2BC, 0x9DA3A8)[b.hash / 3 % 4]))
            if (b.dist > 520) continue
            // a low wall round the edge
            for (i in b.pts.indices) {
                val p = b.pts[i]; val q = b.pts[(i + 1) % b.pts.size]; val l = hypot(q[0] - p[0], q[1] - p[1]); if (l < 1.5) continue
                val inn = if (CityBuilding.ringArea(b.pts) > 0) 1 else -1; val nx = -(q[1] - p[1]) / l * .35 * inn; val ny = (q[0] - p[0]) / l * .35 * inn
                quad(p[0], p[1], q[0], q[1], q[0] + nx, q[1] + ny, p[0] + nx, p[1] + ny, deck, deck + .9, day(0xE4DFD4))
            }
            furnish(b, deck, people, cars)
        }
    }

    /** Shop windows along the ground, each in its own piece of wall: at night some are lit. */
    private fun shopWindows(b: CityBuilding) {
        val out = if (CityBuilding.ringArea(b.pts) > 0) 1 else -1; var n = 0
        for (i in b.pts.indices) {
            val p = b.pts[i]; val q = b.pts[(i + 1) % b.pts.size]; val l = hypot(q[0] - p[0], q[1] - p[1]); if (l < 4.5) continue
            val ux = (q[0] - p[0]) / l; val uy = (q[1] - p[1]) / l; val nx = uy * out * .12; val ny = -ux * out * .12
            val c = ((l - .8) / 3.6).toInt(); val o = (l - c * 3.6) / 2
            for (k in 0 until c) { if (n++ > 150) return
                val a = o + k * 3.6 + .45; val e = a + 2.7; val lit = mix(b.hash, i * 64 + k) % 100 < 55
                quad(p[0] + ux * a, p[1] + uy * a, p[0] + ux * e, p[1] + uy * e, p[0] + ux * e + nx, p[1] + uy * e + ny, p[0] + ux * a + nx, p[1] + uy * a + ny, .5, 2.9, if (!night) 0x6E9DB8 else if (lit && glow) 0xD9A85A else 0x18202A) }
        }
    }

    /** The outline pushed out by [d] metres, or null when that would fold it over itself. */
    private fun grown(b: CityBuilding, d: Double): Array<DoubleArray>? {
        val p = b.pts; val n = p.size; val s = if (CityBuilding.ringArea(p) > 0) 1.0 else -1.0
        val out = Array(n) { i ->
            val a = p[(i + n - 1) % n]; val c = p[i]; val e = p[(i + 1) % n]
            val l1 = hypot(c[0] - a[0], c[1] - a[1]); val l2 = hypot(e[0] - c[0], e[1] - c[1])
            val n1x = (c[1] - a[1]) / l1 * s; val n1y = -(c[0] - a[0]) / l1 * s; val n2x = (e[1] - c[1]) / l2 * s; val n2y = -(e[0] - c[0]) / l2 * s
            val k = 1 + n1x * n2x + n1y * n2y; if (k < .3) return null
            doubleArrayOf(c[0] + (n1x + n2x) / k * d, c[1] + (n1y + n2y) / k * d)
        }
        return out
    }

    private fun furnish(b: CityBuilding, z: Double, people: List<Map3d.Model>, cars: List<Map3d.Model>) {
        val g = 2.0; val nu = (b.len / g).toInt().coerceAtMost(150); val nv = (b.wid / g).toInt().coerceAtMost(150)
        if (nu < 4 || nv < 4) return
        val pu = (b.len - nu * g) / 2; val pv = (b.wid - nv * g) / 2
        // where the roof really is, one square in from its edge
        val open = Array(nu) { i -> BooleanArray(nv) { j -> b.has(b.x(b.u0 + pu + (i + .5) * g, b.v0 + pv + (j + .5) * g), b.y(b.u0 + pu + (i + .5) * g, b.v0 + pv + (j + .5) * g)) } }
        val free = Array(nu) { i -> BooleanArray(nv) { j -> i > 0 && j > 0 && i < nu - 1 && j < nv - 1 && open[i][j] && open[i - 1][j] && open[i + 1][j] && open[i][j - 1] && open[i][j + 1] } }
        var seed = b.hash
        fun roll(n: Int): Int { seed = mix(seed, 77); return seed % n }
        /** A free spot of [w] × [d] metres (either way round) as centre and turn, taken with a square of space round it. */
        fun spot(w: Double, d: Double): DoubleArray? {
            for (way in 0..1) {
                val a = (((if (way == 0) w else d) / g) + .99).toInt(); val c = (((if (way == 0) d else w) / g) + .99).toInt()
                if (a > nu - 2 || c > nv - 2) continue
                val si = roll(nu - a); val sj = roll(nv - c)
                for (ii in 0 until nu - a) for (jj in 0 until nv - c) {
                    val i = (ii + si) % (nu - a); val j = (jj + sj) % (nv - c)
                    var ok = true
                    look@ for (x in i until i + a) for (y in j until j + c) if (!free[x][y]) { ok = false; break@look }
                    if (!ok) continue
                    for (x in maxOf(0, i - 1)..minOf(nu - 1, i + a)) for (y in maxOf(0, j - 1)..minOf(nv - 1, j + c)) free[x][y] = false
                    return doubleArrayOf(b.u0 + pu + (i + a / 2.0) * g, b.v0 + pv + (j + c / 2.0) * g, way.toDouble())
                }
            }
            return null
        }
        /** Draws in the spot's own axes: x along its long way, y across, metres from its centre. */
        class On(val s: DoubleArray) {
            fun p(x: Double, y: Double): DoubleArray { val u = s[0] + (if (s[2] == 0.0) x else -y); val v = s[1] + (if (s[2] == 0.0) y else x); return doubleArrayOf(b.x(u, v), b.y(u, v)) }
            fun box(x0: Double, x1: Double, y0: Double, y1: Double, lo: Double, hi: Double, c: Int) {
                val a = p(x0, y0); val e = p(x1, y0); val f = p(x1, y1); val h = p(x0, y1); quad(a[0], a[1], e[0], e[1], f[0], f[1], h[0], h[1], z + lo, z + hi, day(c))
            }
            fun disc(x: Double, y: Double, r: Double, lo: Double, hi: Double, c: Int, n: Int = 12) { val o = p(x, y); round(o[0], o[1], r, z + lo, z + hi, day(c), n) }
            fun man(x: Double, y: Double, shirt: Int? = null) { val o = p(x, y); person(o[0], o[1], roll(63) / 10.0, z, people.getOrNull(roll(maxOf(1, people.size))), shirt, false) }
            fun tree(x: Double, y: Double) { disc(x, y, .9, .1, .6, 0x8A6A4A, 8); disc(x, y, 1.3, .9, 2.6, 0x3E7F3A, 8); disc(x, y, .8, 2.6, 3.4, 0x4C8F42, 8) }
        }
        fun field(big: Boolean): Boolean {
            val l = if (big) 34.0 else 22.0; val w = if (big) 20.0 else 13.0; val o = On(spot(l + 2, w + 2) ?: return false)
            val x = l / 2; val y = w / 2; val line = 0xF7F7F2
            o.box(-x - .8, x + .8, -y - .8, y + .8, 0.0, .1, 0x2F7D3F)
            val n = 6; for (i in 0 until n) if (i % 2 == 0) o.box(-x + l * i / n, -x + l * (i + 1) / n, -y, y, .1, .13, 0x46A757)
            for (s in listOf(-1.0, 1.0)) {
                o.box(-x, x, s * y - .12, s * y + .12, .1, .17, line); o.box(s * x - .12, s * x + .12, -y, y, .1, .17, line)
                // the goal and its box
                o.box(s * x - .1, s * x + .1, -1.6, -1.45, .1, 2.0, line); o.box(s * x - .1, s * x + .1, 1.45, 1.6, .1, 2.0, line); o.box(s * x - .1, s * x + .1, -1.6, 1.6, 1.9, 2.05, line)
                val bx = s * (x - l * .13); o.box(bx - .1, bx + .1, -w * .28, w * .28, .1, .17, line)
                for (e in listOf(-1.0, 1.0)) { val a = minOf(s * x, bx); val c = maxOf(s * x, bx); o.box(a, c, e * w * .28 - .1, e * w * .28 + .1, .1, .17, line); o.box(s * x + s * .5 - .12, s * x + s * .5 + .12, e * (y + .5) - .12, e * (y + .5) + .12, 0.0, 6.5, 0x59606A); o.box(s * x + s * .5 - .7, s * x + s * .5 + .7, e * (y + .5) - .2, e * (y + .5) + .2, 6.3, 6.9, 0xF4F1DC) }
            }
            o.box(-.12, .12, -y, y, .1, .17, line); o.disc(0.0, 0.0, w * .16, .1, .18, line, 16); o.disc(0.0, 0.0, w * .16 - .25, .1, .19, 0x46A757, 16); o.disc(2.0, 1.0, .18, .13, .45, 0xFFFFFF, 6)
            for (i in 0 until (if (big) 10 else 6)) o.man((roll(100) / 100.0 - .5) * l * .85, (roll(100) / 100.0 - .5) * w * .8, if (i % 2 == 0) 0xD8322A else 0x2F6FD0)
            return true
        }
        fun parking(): Boolean {
            val o = On(spot(30.0, 16.0) ?: return false)
            o.box(-15.0, 15.0, -8.0, 8.0, 0.0, .08, 0x4A4F57)
            for (r in listOf(-1.0, 1.0)) for (i in 0..10) o.box(-14.0 + i * 2.8 - .06, -14.0 + i * 2.8 + .06, minOf(r * 3, r * 7.7), maxOf(r * 3, r * 7.7), .08, .12, 0xF2F2F2)
            for (r in listOf(-1.0, 1.0)) for (i in 0 until 10) if (roll(100) < 65) { val q = o.p(-12.6 + i * 2.8, r * 5.3); car(q[0], q[1], b.ang + (if (o.s[2] == 0.0) PI / 2 else 0.0) + (if (roll(2) == 0) PI else 0.0), z + .08, cars.getOrNull(roll(maxOf(1, cars.size))), false) }
            o.man(roll(20) - 10.0, 0.0); return true
        }
        fun pool(): Boolean {
            val o = On(spot(18.0, 12.0) ?: return false)
            o.box(-9.0, 9.0, -6.0, 6.0, 0.0, .3, 0xE9DFC9); o.box(-6.5, 6.5, -2.8, 2.8, .3, .4, 0xF7F7F2); o.box(-6.1, 6.1, -2.4, 2.4, .3, .46, 0x34B3E0)
            for (i in 0 until 6) { val x = -6.0 + i * 2.4; o.box(x - .4, x + .4, 3.6, 5.4, .3, .65, if (i % 2 == 0) 0xF7F3EA else 0x3FA7C9); if (i % 2 == 0) { o.disc(x + 1.2, 4.6, .06, .3, 2.3, 0xDDDDDD, 6); o.disc(x + 1.2, 4.6, 1.3, 2.2, 2.4, intArrayOf(0xE5484D, 0xF2C94C, 0xF2F2F2)[i / 2], 10) } }
            o.man(-3.0, -4.2); o.man(4.0, -4.0); o.man(1.0, 3.4); return true
        }
        fun garden(): Boolean {
            val o = On(spot(16.0, 10.0) ?: return false)
            o.box(-8.0, 8.0, -5.0, 5.0, 0.0, .3, 0x6BA84F); o.box(-8.0, 8.0, -.7, .7, .3, .36, 0xDCCBA0)
            for (x in listOf(-6.0, -2.0, 2.0, 6.0)) { o.tree(x, 3.0); if (roll(2) == 0) o.tree(x, -3.0) }
            o.box(-4.6, -3.4, 1.0, 1.4, .3, .8, 0x8B6A4A); o.man(-1.0, 0.0); o.man(4.0, .2); return true
        }
        fun cafe(): Boolean {
            val o = On(spot(14.0, 10.0) ?: return false)
            o.box(-7.0, 7.0, -5.0, 5.0, 0.0, .15, 0xB98F62); o.box(-7.0, -3.0, 2.0, 5.0, .15, 3.0, 0xE8E0D0); o.box(-7.2, -2.8, 1.4, 5.2, 3.0, 3.2, 0x2B2F3A); o.box(-6.6, -3.4, 1.9, 2.05, 1.0, 2.4, 0x6E9DB8)
            for ((i, t) in listOf(-5.0 to -2.5, -1.0 to -2.5, 3.0 to -2.5, 1.0 to 2.0, 5.0 to 2.0).withIndex()) {
                o.disc(t.first, t.second, .5, .8, .9, 0xF2EDE4, 8); o.disc(t.first, t.second, .06, .15, 2.4, 0xDDDDDD, 6); o.disc(t.first, t.second, 1.5, 2.2, 2.4, intArrayOf(0xC8372D, 0xF2EDE4, 0x2F6B4A)[i % 3], 10); o.disc(t.first, t.second, .8, 2.4, 2.6, intArrayOf(0xC8372D, 0xF2EDE4, 0x2F6B4A)[i % 3], 10)
                if (roll(3) > 0) o.man(t.first + 1.0, t.second + .3); if (roll(3) == 0) o.man(t.first - 1.0, t.second)
            }
            return true
        }
        fun court(): Boolean {
            val o = On(spot(18.0, 11.0) ?: return false)
            o.box(-9.0, 9.0, -5.5, 5.5, 0.0, .1, 0x2F6F9F); o.box(-7.5, 7.5, -4.2, 4.2, .1, .13, 0xC96A3C); o.box(-.08, .08, -4.2, 4.2, .1, .17, 0xF7F7F2); o.disc(0.0, 0.0, 1.4, .1, .16, 0xF7F7F2, 12); o.disc(0.0, 0.0, 1.2, .1, .18, 0xC96A3C, 12)
            for (s in listOf(-1.0, 1.0)) { o.box(s * 7.9 - .1, s * 7.9 + .1, -.1, .1, .1, 3.4, 0x59606A); o.box(s * 7.4 - .06, s * 7.4 + .06, -.9, .9, 2.6, 3.7, 0xF7F7F2); o.disc(s * 7.0, 0.0, .3, 2.9, 3.0, 0xE07020, 8) }
            repeat(4) { i -> o.man(roll(13) - 6.0, roll(7) - 3.0, if (i % 2 == 0) 0xF2C94C else 0x7A3E8E) }; return true
        }
        fun panels(): Boolean { val o = On(spot(12.0, 8.0) ?: return false); for (r in 0 until 3) { val y = -2.7 + r * 2.7; o.box(-5.5, 5.5, y - .8, y, .2, .5, 0x23385A); o.box(-5.5, 5.5, y, y + .7, .5, .9, 0x2B4670) }; return true }
        fun light(): Boolean { val o = On(spot(12.0, 6.0) ?: return false); o.box(-6.0, 6.0, -3.0, 3.0, 0.0, .5, 0xE4E5E2); for (i in 0 until 3) o.box(-5.6, 5.6, -2.6 + i * .7, 2.6 - i * .7, .5 + i * .5, 1.0 + i * .5, if (night) 0xF0D59A else 0x8FC0DC); return true }
        fun air(): Boolean { val o = On(spot(4.0, 4.0) ?: return false); o.box(-1.3, 1.3, -.9, .9, 0.0, 1.5, 0xDDDFDC); o.disc(-.6, 0.0, .45, 1.5, 1.62, 0x4A4D52, 8); o.disc(.6, 0.0, .45, 1.5, 1.62, 0x4A4D52, 8); return true }
        fun pad(): Boolean { val o = On(spot(14.0, 14.0) ?: return false); o.disc(0.0, 0.0, 6.5, 0.0, .2, 0x3F444C, 18); o.disc(0.0, 0.0, 5.6, .2, .24, 0xF2C94C, 18); o.disc(0.0, 0.0, 5.2, .2, .27, 0x3F444C, 18); for (s in listOf(-1.0, 1.0)) o.box(s * 1.6 - .35, s * 1.6 + .35, -2.2, 2.2, .2, .32, 0xFFFFFF); o.box(-1.6, 1.6, -.35, .35, .2, .32, 0xFFFFFF); return true }
        // the large things first, in an order of this building's own
        // most roofs are plain working roofs (skylights and a crowd of air conditioners); a football pitch or a helipad is a genuine rarity
        when (b.hash / 9 % 70) {
            0 -> field(true) || field(false)
            1 -> if (b.h > 20) pad() else light()
            in 2..8 -> { parking(); if (b.area > 5000) parking() }
            in 9..14 -> { pool(); garden() }
            in 15..19 -> court()
            in 20..26 -> { cafe(); garden() }
            in 27..35 -> { garden(); garden() }
            in 36..44 -> { light(); cafe() }
            else -> light()
        }
        if (b.area > 3500) { light(); panels(); if (b.hash % 3 == 0) garden() }
        if (b.area > 9000) { light(); if (b.hash % 2 == 0) cafe() }
        panels(); var n = 0; while (n < 10 && air()) n++
    }

    // ---------------------------------------------------------------- cars and people

    /** A person at (x, y) looking along [dir]; [full] draws the whole model, otherwise a small figure in its colours. */
    private fun person(x: Double, y: Double, dir: Double, z: Double, m: Map3d.Model?, shirt: Int?, full: Boolean) {
        val c = cos(dir); val s = sin(dir)
        fun box(x0: Double, x1: Double, y0: Double, y1: Double, lo: Double, hi: Double, col: Int) = quad(x + x0 * c - y0 * s, y + x0 * s + y0 * c, x + x1 * c - y0 * s, y + x1 * s + y0 * c, x + x1 * c - y1 * s, y + x1 * s + y1 * c, x + x0 * c - y1 * s, y + x0 * s + y1 * c, z + lo, z + hi, col)
        if (full && m != null) { for (sh in Map3d.shapes(m, .6, .4, 0.0, round = 8, tiers = 3)) poly(sh.pts.map { -it.second to it.first }, x, y, c, s, z + sh.b, z + sh.h, day(sh.color)); return }
        val t = m?.tones ?: intArrayOf(0x2C3E50, 0x2F80ED, 0xE0B48C)
        val sh = shirt ?: t[1]
        box(-.12, .12, -.18, .18, 0.0, .85, day(t[0])); box(-.14, .14, -.25, .25, .85, 1.45, day(sh)); box(-.12, .12, -.12, .12, 1.45, 1.78, day(t[2]))
    }

    /** A car in the middle of (x, y) with its nose along [dir]. */
    private fun car(x: Double, y: Double, dir: Double, z: Double, m: Map3d.Model?, full: Boolean) {
        val c = cos(dir); val s = sin(dir); cars++
        if (full && m != null) { for (sh in Map3d.shapes(m, 4.5, 1.9, 0.0)) poly(sh.pts, x, y, c, s, z + sh.b, z + sh.h, day(sh.color)); return }
        val paint = day(m?.tones?.get(1) ?: 0xD9DCDF); val top = (m?.parts?.maxOf { it.h } ?: 1.45).coerceIn(1.2, 2.1)
        fun box(x0: Double, x1: Double, y0: Double, y1: Double, lo: Double, hi: Double, col: Int) = poly(listOf(x0 to y0, x1 to y0, x1 to y1, x0 to y1), x, y, c, s, z + lo, z + hi, col)
        box(-1.75, 1.75, -.93, .93, .02, .5, day(0x1B1D1F)); box(-2.2, 2.2, -.9, .9, .3, .85, paint); box(-1.6, .9, -.78, .78, .85, top - .08, day(0x2F4350)); box(-1.4, .55, -.72, .72, top - .08, top, paint)
    }

    /** A street tree: a trunk and a two-step crown. */
    private fun streetTree(x: Double, y: Double, h: Int) {
        val big = .9 + (h / 7 % 4) * .15
        round(x, y, .3, 0.0, 2.2 * big, day(0x6B4A2E), 6)
        round(x, y, 1.9 * big, 1.9 * big, 5.2 * big, day(intArrayOf(0x2F6B34, 0x3B7A3A, 0x285E2E, 0x4C8A3F)[h / 3 % 4]), 8)
        round(x, y, 1.15 * big, 5.2 * big, 6.6 * big, day(0x4C8F42), 8)
    }

    /**
     * The small streets ([roads]: x, y, x, y, the pavement's distance): a parked car only now and then ([share] in a hundred of the places,
     * the nearest [near] in full), and street trees in many of the other places, the nearest [trees] of them.
     */
    fun parked(roads: List<DoubleArray>, models: List<Map3d.Model>, share: Int, most: Int, near: Int, trees: Int) {
        class Spot(val x: Double, val y: Double, val dir: Double, val h: Int)
        val spots = ArrayList<Spot>(); val greens = ArrayList<Spot>(); val seen = HashSet<Long>()
        val cars = if (models.isEmpty()) 0 else share
        for (r in roads) {
            val off = r[4]; if (off < 3.5 || off > 7) continue   // not on the main roads
            val dx = r[2] - r[0]; val dy = r[3] - r[1]; val l = hypot(dx, dy); if (l < 16) continue
            val a = atan2(dy, dx); var t = 7.0
            while (t < l - 7) {
                for (side in listOf(-1, 1)) {
                    var x = r[0] + dx / l * t - dy / l * (off - 1.25) * side; var y = r[1] + dy / l * t + dx / l * (off - 1.25) * side
                    val h = mix((lonOf(x) * 3e4).toInt(), (latOf(y) * 3e4).toInt())
                    val isCar = h % 100 < cars
                    if (!isCar) { x = r[0] + dx / l * t - dy / l * (off + .3) * side; y = r[1] + dy / l * t + dx / l * (off + .3) * side }
                    if (!isCar && h % 100 >= cars + 65 || at(x, y) != null || at(x + 1.5, y) != null || at(x - 1.5, y) != null || at(x, y + 1.5) != null || at(x, y - 1.5) != null) continue
                    // none on a crossing street or on another car
                    if (roads.any { o -> o !== r && abs(o[0] - x) < 80 && abs(o[1] - y) < 80 && away(x, y, o) < 3.4 }) continue
                    var ok = true; for (i in -1..1) for (j in -1..1) if (((floor(x / 3).toLong() + i shl 32) xor (floor(y / 3).toLong() + j and 0xffffffffL)) in seen) ok = false
                    if (!ok) continue
                    seen += (floor(x / 3).toLong() shl 32) xor (floor(y / 3).toLong() and 0xffffffffL)
                    (if (isCar) spots else greens) += Spot(x, y, if (side < 0) a else a + PI, h)
                }
                t += 6.4
            }
        }
        spots.sortBy { hypot(it.x, it.y) }
        for ((i, p) in spots.withIndex()) { if (i >= most) break; car(p.x, p.y, p.dir, 0.0, models[p.h / 100 % models.size], i < near) }
        greens.sortBy { hypot(it.x, it.y) }
        for ((i, p) in greens.withIndex()) { if (i >= trees) break; streetTree(p.x, p.y, p.h) }
    }

    // ---------------------------------------------------------------- writing it down

    private fun head(b: Double, h: Double, c: Int) {
        main.append(if (main.isEmpty()) "" else ",").append("{\"type\":\"Feature\",\"properties\":{\"b\":"); num(main, b, 2); main.append(",\"h\":"); num(main, h, 2); main.append(",\"c\":\"#")
        for (i in 20 downTo 0 step 4) main.append("0123456789ABCDEF"[c shr i and 15]); main.append("\"},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[")
    }
    private fun open(b: Double, h: Double, c: Int) { head(b, h, c); main.append('[') }
    private fun point(x: Double, y: Double, first: Boolean) { if (!first) main.append(','); main.append('['); num(main, lonOf(x), 7); main.append(','); num(main, latOf(y), 7); main.append(']') }
    private fun close() { main.append("]]}}"); shapes++ }
    private fun quad(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double, dx: Double, dy: Double, b: Double, h: Double, c: Int) {
        open(b, h, c); point(ax, ay, true); point(bx, by, false); point(cx, cy, false); point(dx, dy, false); point(ax, ay, false); close()
    }
    private fun round(x: Double, y: Double, r: Double, b: Double, h: Double, c: Int, n: Int) {
        open(b, h, c); for (i in 0..n) { val a = 2 * PI * (i % n) / n; point(x + r * cos(a), y + r * sin(a), i == 0) }; close()
    }
    private fun poly(p: List<Pair<Double, Double>>, x: Double, y: Double, c: Double, s: Double, b: Double, h: Double, col: Int) {
        open(b, h, col); for (i in 0..p.size) { val (px, py) = p[i % p.size]; point(x + px * c - py * s, y + px * s + py * c, i == 0) }; close()
    }
    /** A number with [dec] places, much quicker than String.format. */
    private fun num(sb: StringBuilder, v: Double, dec: Int) {
        var k = 1L; repeat(dec) { k *= 10 }
        var n = (v * k).roundToLong(); if (n < 0) { sb.append('-'); n = -n }
        sb.append(n / k).append('.'); var f = n % k; k /= 10; while (k > 0) { sb.append('0' + (f / k).toInt()); f %= k; k /= 10 }
    }

    /** The shadow every building within [reach] throws on the ground: [sx], [sy] metres for each metre of its height. */
    fun shades(sx: Double, sy: Double, reach: Double): String {
        val sb = StringBuilder("{\"type\":\"FeatureCollection\",\"features\":["); var first = true
        fun put(p: List<DoubleArray>) { if (p.size < 3) return; if (!first) sb.append(','); first = false; sb.append("{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":["); ring(sb, p.toTypedArray()); sb.append("]}}") }
        for (b in all) { if (b.dist > reach || b.min > 3) continue
            val h = minOf(b.h, 60.0); val dx = sx * h; val dy = sy * h
            if (b.fill > .8 || b.pts.size > 24) { put(hull(b.pts.toList() + b.pts.map { doubleArrayOf(it[0] + dx, it[1] + dy) })); continue }
            put(b.pts.map { doubleArrayOf(it[0] + dx, it[1] + dy) })
            for (i in b.pts.indices) { val p = b.pts[i]; val q = b.pts[(i + 1) % b.pts.size]; if (abs((q[0] - p[0]) * dy - (q[1] - p[1]) * dx) < .5) continue; put(hull(listOf(p, q, doubleArrayOf(q[0] + dx, q[1] + dy), doubleArrayOf(p[0] + dx, p[1] + dy)))) } }
        return sb.append("]}").toString()
    }
    private fun hull(p: List<DoubleArray>): List<DoubleArray> {
        val s = p.sortedWith(compareBy({ it[0] }, { it[1] })); val o = ArrayList<DoubleArray>()
        fun half(l: List<DoubleArray>) { val from = o.size; for (q in l) { while (o.size >= from + 2) { val a = o[o.size - 2]; val b = o[o.size - 1]; if ((b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]) <= 1e-9) o.removeAt(o.size - 1) else break }; o += q }; o.removeAt(o.size - 1) }
        half(s); half(s.reversed()); return o
    }

    fun mainJson() = "{\"type\":\"FeatureCollection\",\"features\":[$main]}"
    fun wallsJson() = "{\"type\":\"FeatureCollection\",\"features\":[$walls]}"

    private companion object {
        const val CELL = 40.0
        // the architectures come up more often than the plain styles
        val STYLES = listOf("baroque", "city", "ottoman", "vivid", "stone", "rococo", "old", "nouveau", "classic", "timber", "sea", "vivid", "baroque", "modern", "ottoman", "stone", "brick", "rococo", "nouveau", "estate", "timber")
        val HOUSES = listOf("south", "stone", "vivid", "villa", "ottoman", "rococo", "country", "timber", "baroque", "north", "classic", "nouveau")
        val ROOFS_LOW = intArrayOf(0x8A3F2B, 0x823C29, 0x713524, 0x905538, 0x66696D, 0x795536, 0x844D31, 0x5A6977)
        val ROOFS_HIGH = intArrayOf(0x6E6F72, 0x78664F, 0x616A73, 0x76402D, 0x5F6761, 0x66666A, 0x807B73, 0x717578)
    }
}
