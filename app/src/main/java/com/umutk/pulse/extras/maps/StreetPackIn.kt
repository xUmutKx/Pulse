package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * A storey of a pack's house, as large as it really is, built from its plan: the walls follow from what the rooms and the storey cover, every room is furnished by [StreetWard], [StreetWardMore] and [StreetStudy].
 * So large a mesh is cut into pieces; only those that are near and before one are drawn.
 */
internal object StreetPackIn {
    private val mix = StreetShapes::mix
    private const val DOOR = 1.15f; private const val WALL = .06f
    /** How the storeys are called in the lift. */
    fun shorts(h: StreetPack.House) = h.floors.map { it.short }

    fun make(place: StreetPack.Place, h: StreetPack.House, floor: Int, night: Float, luck: Int): SRoom {
        val f = h.floors[floor.coerceIn(0, h.floors.size - 1)]; val seed = mix(h.id.hashCode() and 0xffff, floor * 31 + 7); val high = f.high; val open = if (h.clinic) true else night < .55f
        val sh = SShell(h.w, h.d, high, Triple(f.wall, if (h.clinic) K.FLAT else K.PLASTER, 255), f.tile to K.TILES, 1, 1, 0xB9C6CA); val m = sh.m; val q = sh.q; val who = ArrayList<SActor>(); val sits = ArrayList<SSpot>(); val signs = ArrayList<SSign>(); val lessons = ArrayList<SLesson>(); val pieces = ArrayList<FloatArray>()
        val said = HashMap<String, Int>(); if (h.clinic) { sh.dado = mixed(f.line, 0xFFFFFF, .80f); sh.stripe = mixed(f.line, 0xFFFFFF, .25f) }
        /** A board; the same words are lettered once however often they hang. */
        fun sign(k: SKit, a: Float, e: Float, z: Float, half: Float, t: String, bg: Int, fg: Int) { if (t.isBlank()) return; val key = "$t|$bg"; val id = said.getOrPut(key) { if (signs.size >= StreetBoards.WITHIN) return; signs += SSign(t, bg, fg); signs.size - 1 }; val p = signs[id].part; StreetBoards.hang(m, k.x(a, e), k.y(a, e), k.uy, -k.ux, half * p, k.z + z, half * .25f, id, p) }
        val ward = StreetWard(m, q, sh.stands, who, seed, f.line, high); val more = StreetWardMore(ward, ::sign, sits, open, luck)
        val study = StreetStudy(m, q, sh.stands, who, sits, signs, lessons, night < .55f, luck, seed, seed, floor, 2, f.line, 0xC9A67A, high, 400)

        // ---- the outer walls: every edge of the storey behind which there is nothing of it
        val far = .05f; fun covered(x: Float, y: Float) = f.area.any { x > it[0] && x < it[2] && y > it[1] && y < it[3] }
        fun roomAt(x: Float, y: Float) = f.rooms.firstOrNull { x > it.x0 && x < it.x1 && y > it.y0 && y < it.y1 }
        val gates = h.gates.filter { it.floor == floor }
        class Edge(val alongX: Boolean, val f: Float, val a: Float, val e: Float, val inward: Float)
        val outer = ArrayList<Edge>()
        for (r in f.area) for (s in 0..3) { val alongX = s < 2; val at = when (s) { 0 -> r[1]; 1 -> r[3]; 2 -> r[0]; else -> r[2] }; val out = if (s % 2 == 0) -far else far; val a = if (alongX) r[0] else r[1]; val e = if (alongX) r[2] else r[3]
            // cut where another part of the storey begins or ends
            val cuts = sortedSetOf(a, e); for (o in f.area) if (o !== r) for (c in if (alongX) floatArrayOf(o[0], o[2]) else floatArrayOf(o[1], o[3])) if (c > a && c < e) cuts += c
            val l = cuts.toList(); for (i in 0 until l.size - 1) { val c = (l[i] + l[i + 1]) / 2; if (!(if (alongX) covered(c, at + out) else covered(at + out, c))) outer += Edge(alongX, at, l[i], l[i + 1], if (s % 2 == 0) 1f else -1f) } }
        for (w in outer) { val holes = ArrayList<FloatArray>(); val cuts = sortedSetOf(w.a, w.e); val o = w.inward * .4f
            for (r in f.rooms) for (c in if (w.alongX) floatArrayOf(r.x0, r.x1) else floatArrayOf(r.y0, r.y1)) if (c > w.a + .2f && c < w.e - .2f && (if (w.alongX) w.f + o > r.y0 && w.f + o < r.y1 else w.f + o > r.x0 && w.f + o < r.x1)) cuts += c
            val mine = gates.filter { g -> val (gx, gy) = g.x to g.y; if (w.alongX) abs(gy - w.f) < .6f && gx > w.a && gx < w.e else abs(gx - w.f) < .6f && gy > w.a && gy < w.e }.map { if (w.alongX) it.x to it else it.y to it }
            val glazed = f.glass.any { g -> if (w.alongX) abs(g[1] - w.f) < .3f && abs(g[3] - w.f) < .3f && min(g[0], g[2]) < (w.a + w.e) / 2 && max(g[0], g[2]) > (w.a + w.e) / 2 else abs(g[0] - w.f) < .3f && abs(g[2] - w.f) < .3f && min(g[1], g[3]) < (w.a + w.e) / 2 && max(g[1], g[3]) > (w.a + w.e) / 2 }
            val l = cuts.toList(); for (i in 0 until l.size - 1) { val a = l[i]; val e = l[i + 1]; if (e - a < 1.6f) continue; val c = (a + e) / 2; val r = if (w.alongX) roomAt(c, w.f + o) else roomAt(w.f + o, c); val pane = if (glazed) 3f else if (r == null) 2.4f else 1.7f; val n = max(1, ((e - a) / (if (glazed) 3.3f else if (r == null) 3.4f else 3.1f)).toInt()); val dark = r != null && r.kind in setOf("tube", "xray", "store", "wc", "theatre")
                if (floor < h.base || dark) continue; for (j in 0 until n) { val p = a + (e - a) * (j + .5f) / n; val wide = min(pane, (e - a) / n - .35f); if (mine.none { abs(it.first - p) < it.second.w / 2 + wide / 2 + .3f }) holes += floatArrayOf(p - wide / 2, p + wide / 2, if (glazed) .12f else .95f, if (glazed) high - .35f else min(high - .5f, 2.55f)) } }
            fun pc(a: Float, e: Float, z0: Float, z1: Float) { if (w.alongX) { if (w.inward > 0) sh.side(e, w.f, a, w.f, z0, z1) else sh.side(a, w.f, e, w.f, z0, z1) } else { if (w.inward > 0) sh.side(w.f, a, w.f, e, z0, z1) else sh.side(w.f, e, w.f, a, z0, z1) } }
            var cur = w.a; for (x in holes.sortedBy { it[0] }) { pc(cur, x[0], 0f, high); pc(x[0], x[1], 0f, x[2]); pc(x[0], x[1], x[3], high); sh.window(w.alongX, w.f, x[0], x[1], x[2], x[3], w.inward); cur = x[1] }; pc(cur, w.e, 0f, high)
            if (w.alongX) q.add(w.a, w.f, w.e, w.f) else q.add(w.f, w.a, w.f, w.e) }

        // ---- the walls within: each room's sides, once where two rooms share one, open where a door is
        class Way(val alongX: Boolean, val f: Float, val at: Float, val wide: Float)
        fun kitOf(r: StreetPack.Room) = when (r.side) { 's' -> SKit(m, q, r.x0, r.y0, 1f, 0f); 'n' -> SKit(m, q, r.x1, r.y1, -1f, 0f); 'w' -> SKit(m, q, r.x0, r.y1, 0f, -1f); else -> SKit(m, q, r.x1, r.y0, 0f, 1f) }
        fun la(r: StreetPack.Room) = if (r.side == 's' || r.side == 'n') r.x1 - r.x0 else r.y1 - r.y0
        fun de(r: StreetPack.Room) = if (r.side == 's' || r.side == 'n') r.y1 - r.y0 else r.x1 - r.x0
        val great = setOf("waiting", "canteen", "dining", "amphi", "library", "hall", "atrium")
        val ways = f.rooms.filter { it.kind.isNotEmpty() }.map { r -> val k = kitOf(r); val wide = if (r.kind == "canteen") la(r) * .62f else if (r.kind in great) min(2.6f, la(r) * .4f) else DOOR; val a = if (r.kind in great) la(r) / 2 else .95f; Way(r.side == 's' || r.side == 'n', if (r.side == 's' || r.side == 'n') k.y(a, 0f) else k.x(a, 0f), if (r.side == 's' || r.side == 'n') k.x(a, 0f) else k.y(a, 0f), wide) }
        val inner = HashMap<Pair<Boolean, Int>, ArrayList<FloatArray>>()
        for (r in f.rooms) for (s in 0..3) { val alongX = s < 2; val at = when (s) { 0 -> r.y0; 1 -> r.y1; 2 -> r.x0; else -> r.x1 }; val a = if (alongX) r.x0 else r.y0; val e = if (alongX) r.x1 else r.y1; val c = (a + e) / 2; val out = if (s % 2 == 0) -.2f else .2f; if (!(if (alongX) covered(c, at + out) else covered(at + out, c))) continue; inner.getOrPut(alongX to Math.round(at * 10)) { ArrayList() } += floatArrayOf(a, e) }
        for ((key, l) in inner) { l.sortBy { it[0] }; val one = ArrayList<FloatArray>(); for (s in l) if (one.isNotEmpty() && s[0] <= one.last()[1] + .02f) one.last()[1] = max(one.last()[1], s[1]) else one += s.copyOf(); val at = key.second / 10f
            for (s in one) { val g = ways.filter { it.alongX == key.first && abs(it.f - at) < .1f && it.at > s[0] && it.at < s[1] }.sortedBy { it.at }.fold(ArrayList<Way>()) { o, x -> if (o.isEmpty() || x.at - o.last().at > (x.wide + o.last().wide) / 2 + .1f) o += x; o }
                var from = s[0]; for ((i, x) in g.withIndex()) { val to = if (i == g.size - 1) s[1] else (x.at + g[i + 1].at) / 2; if (key.first) sh.part(from, at, to, at, x.at, 2.2f, x.wide) else sh.part(at, from, at, to, x.at, 2.2f, x.wide); from = to }
                if (g.isEmpty()) { if (key.first) sh.part(s[0], at, s[1], at, -99f) else sh.part(at, s[0], at, s[1], -99f) } } }
        // ---- floor and ceiling, with the hole of a hall that goes on above
        val step = 3f; fun next(v: Float, end: Float, a: Float, b: Float): Float { var n = min(end, v + step); for (c in floatArrayOf(a, b)) if (c > v + .01f && c < n) n = c; return n }
        for (a in f.area) { var x = a[0]; while (x < a[2] - .01f) { val x1 = next(x, a[2], f.open?.get(0) ?: -1f, f.open?.get(2) ?: -1f); var y = a[1]; while (y < a[3] - .01f) { val y1 = next(y, a[3], f.open?.get(1) ?: -1f, f.open?.get(3) ?: -1f); m.quad(x, y, 0f, x1, y, 0f, x1, y1, 0f, x, y1, 0f, f.tile, K.TILES, x, y, x1, y1); val o = f.open; if (o == null || (x + x1) / 2 < o[0] || (x + x1) / 2 > o[2] || (y + y1) / 2 < o[1] || (y + y1) / 2 > o[3]) m.quad(x, y1, high, x1, y1, high, x1, y, high, x, y, high, 0xF4F5F3, K.PLASTER); y = y1 }; x = x1 } }
        f.open?.let { o -> val z = high + 3.6f; val c = SKit(m, null, 0f, 0f, 1f, 0f); for ((x0, y0, x1, y1) in listOf(floatArrayOf(o[0], o[1], o[2], o[1]), floatArrayOf(o[2], o[1], o[2], o[3]), floatArrayOf(o[2], o[3], o[0], o[3]), floatArrayOf(o[0], o[3], o[0], o[1]))) { m.wall(x1, y1, x0, y0, high, z, 0xF0EFEA, K.PLASTER, 0f, 8f, high, z); m.wall(x1, y1, x0, y0, high + .95f, high + 1f, 0xC4CCD0, K.PANEL) }
            m.quad(o[0], o[3], z, o[2], o[3], z, o[2], o[1], z, o[0], o[1], z, 0xDCEBF2, K.GLOW); var x = o[0]; while (x <= o[2]) { c.box(x, (o[1] + o[3]) / 2, .16f, o[3] - o[1], z - .2f, z - .02f, 0xE8EAEA, K.PANEL); x += 2.4f }; var y = o[1]; while (y <= o[3]) { c.box((o[0] + o[2]) / 2, y, o[2] - o[0], .16f, z - .2f, z - .02f, 0xE8EAEA, K.PANEL); y += 2.4f } }
        // the lamps of the halls and corridors, and the lines on the floor that lead the way
        for (a in f.area) { var y = a[1] + 1.9f; while (y < a[3] - .5f) { var x = a[0] + 1.9f; while (x < a[2] - .5f) { val o = f.open; if (roomAt(x, y) == null && f.rooms.none { x > it.x0 - .5f && x < it.x1 + .5f && y > it.y0 - .5f && y < it.y1 + .5f } && (o == null || x < o[0] || x > o[2] || y < o[1] || y > o[3])) m.box(x, y, 1.2f, .3f, high - .05f, high - .02f, 0xFFFFFF, K.GLOW); x += 3.8f }; y += 3.8f } }
        for ((c, p) in f.lines) for (i in 0 until p.size / 2 - 1) { val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[i * 2 + 2]; val y1 = p[i * 2 + 3]; m.flat(min(x0, x1) - .05f, min(y0, y1) - .05f, max(x0, x1) + .05f, max(y0, y1) + .05f, .012f, c, K.PLASTER) }
        // the ways out, seen from within
        for (g in gates) { val k = SKit(m, null, g.x, g.y, g.ny, -g.nx); k.box(0f, -.04f, g.w + .3f, .12f, 0f, 2.75f, 0xE6EAEC, K.PANEL); k.face(-g.w / 2, g.w / 2, -.11f, .06f, 2.3f, 0xFFFFFF, K.WINDOW); for (a in floatArrayOf(-g.w / 2, 0f, g.w / 2)) k.box(a, -.13f, .08f, .06f, 0f, 2.4f, 0x2E3338, K.PANEL); k.box(0f, -.13f, g.w, .06f, 2.3f, 2.38f, 0x2E3338, K.PANEL); k.top(-g.w / 2, g.w / 2, -2.2f, -.2f, .012f, 0x3E4246, K.EARTH); sign(k, 0f, -.14f, 2.42f, .62f, tr("Exit", "Çıkış"), 0x1E7A45, 0xFFFFFF) }
        // the lifts
        for (l in h.lifts) { val k = kitTo(m, l); k.box(0f, -.03f, 1.5f, .08f, 0f, 2.3f, 0x6E757C, K.PANEL); for (e in floatArrayOf(-.29f, .29f)) k.box(e, -.08f, .55f, .05f, .02f, 2.12f, 0xC4CACF, K.PANEL); k.box(.92f, -.03f, .1f, .04f, 1.05f, 1.28f, 0x2B2E32); k.box(.92f, -.055f, .05f, .02f, 1.18f, 1.23f, 0xFFC44D, K.GLOW); k.box(0f, -.08f, .4f, .04f, 2.34f, 2.48f, 0xFF6A3D, K.GLOW) }
        sliced(m, 0, 24f, 999f, pieces)

        // ---- the rooms, each a piece of its own
        val house = q.n; for ((i, r) in f.rooms.withIndex()) { val from = m.n; val n0 = who.size; val k = kitOf(r); val l = la(r); val d = de(r); val s = mix(seed, i * 7 + 3); val kid = SKit(m, q, k.x(l / 2, d), k.y(l / 2, d), k.ux, k.uy)
            if (r.kind.isNotEmpty() && !more.room(r.kind, k, l, d, s)) when (r.kind) { "class", "amphi", "library", "computers", "lab2", "music", "art" -> { study.talk = if (place.lessons.isEmpty() || !h.kind.startsWith("med")) null else place.lessons[(s and 0xffff) % place.lessons.size]; study.room(if (r.kind == "lab2") "lab" else r.kind, kid, l / 2 - .1f, d - .1f, i) }
                "hall" -> {}
                else -> ward.room(r.kind, k, l, d, s) }
            for (a in who.subList(n0, who.size)) a.near = true
            val t = m.n; if (t > from) { val far0 = if (r.kind in great) 34f else 17f; pieces += floatArrayOf((r.x0 + r.x1) / 2, (r.y0 + r.y1) / 2, 1.5f, hypot(r.x1 - r.x0, r.y1 - r.y0) / 2 + .5f, (from / SMesh.STRIDE).toFloat(), ((t - from) / SMesh.STRIDE).toFloat(), far0) } }

        // ---- the halls: plates over the doors, rails, what stands about
        val from = m.n; for (r in f.rooms) { val k = kitOf(r); val g = k.at(if (r.kind in great) la(r) / 2 else .95f, -.07f); r.name?.let { sign(g, 0f, 0f, 2.3f, min(1.3f, la(r) / 2 - .1f).coerceAtLeast(.7f), it.text, f.line, 0xFFFFFF) }; if (r.kind !in great && r.kind.isNotEmpty() && la(r) > 3.2f) more.picture(k.at(la(r) / 2 + .75f, -.075f), mix(seed, (r.x0 * 7 + r.y0 * 13).toInt()), min(1.1f, la(r) / 2 - .9f)); if (h.clinic && r.kind !in great && r.kind.isNotEmpty() && la(r) > 3.4f) k.box((la(r) + 1.7f) / 2, -.1f, la(r) - 1.9f, .05f, .86f, .98f, 0xC9B089, K.WOOD) }
        for ((i, p) in f.props.withIndex()) { val k = SKit(m, q, p.x, p.y, if (p.turn == 0) 1f else if (p.turn == 2) -1f else 0f, if (p.turn == 1) 1f else if (p.turn == 3) -1f else 0f); more.prop(p.kind, k, mix(seed, i + 900), p.text?.text ?: "", p.size) }
        for (s in sh.stands) m.flat(s[0] - .1f, s[2] - .1f, s[1] + .1f, s[3] + .1f, .008f, StreetWorld.shade(f.tile, .74f), K.PLASTER)
        sliced(m, from, 12f, 44f, pieces)

        // ---- those who are on their way, and those one can talk to
        val dressed = intArrayOf(0, 2, 9, 9, 9, 1, 9, 2, 9, 0); for ((i, w) in f.ways.withIndex()) { val n = w.size / 2; val many = max(1, ((0 until n - 1).sumOf { hypot(w[it * 2 + 2] - w[it * 2], w[it * 2 + 3] - w[it * 2 + 1]).toDouble() } / 9.0 * (if (open) 1.0 else .35)).toInt()); for (j in 0 until many) { val s = mix(luck + seed, i * 50 + j); val a = s % n; val b = if (a + 1 < n) a + 1 else a - 1; val t = (s / 97 % 80) / 100f + .1f; val side = (s / 7 % 100) / 100f - .5f; val alongX = abs(w[b * 2] - w[a * 2]) > abs(w[b * 2 + 1] - w[a * 2 + 1]); val ox = if (alongX) 0f else side * 1.4f; val oy = if (alongX) side * 1.4f else 0f
                    fun spot(i: Int): SSpot { return SSpot(w[i * 2] + ox, w[i * 2 + 1] + oy, (s % 360).toFloat()) }; val sx = w[a * 2] + (w[b * 2] - w[a * 2]) * t + ox; val sy = w[a * 2 + 1] + (w[b * 2 + 1] - w[a * 2 + 1]) * t + oy; if (gates.any { hypot(it.x - sx, it.y - sy) < 3f }) continue; ward.one(null, sx, sy, 0f, if (h.clinic) dressed[s / 13 % 10] else if (h.kind.startsWith("med") && s / 13 % 4 == 0) 0 else 9, 0, spot(b), spot(a)) } }
        for ((i, p) in f.folk.withIndex()) { ward.one(null, p.p[0], p.p[1], p.p.getOrElse(2) { 0f }, p.job, p.pose, *(3 until p.p.size - 2 step 3).map { SSpot(p.p[it], p.p[it + 1], p.p[it + 2], p.pose) }.toTypedArray()); who.last().talk = place.talks[p.talk] }
        val names = f.zones.map { it.first to it.second } + f.rooms.mapNotNull { r -> r.name?.let { floatArrayOf(r.x0, r.y0, r.x1, r.y1) to it } }
        return SRoom(m, q, who, h.w, h.d, floor, h.floors.size, 0, sh.panes.toFloatArray(), -99f, high, signs = signs, pieces = pieces).also { it.solid = house; it.seats = sits; it.lessons = lessons; it.gates = gates; it.lifts = h.lifts; it.names = shorts(h); it.zones = names; it.title = f.name }
    }
    private fun mixed(a: Int, b: Int, t: Float): Int { fun c(s: Int): Int { return ((a shr s and 255) * (1 - t) + (b shr s and 255) * t).toInt() }; return (c(16) shl 16) or (c(8) shl 8) or c(0) }
    /** Before a lift: x, y and the way its doors look. */
    private fun kitTo(m: SMesh, l: FloatArray) = SKit(m, null, l[0], l[1], -l[3], l[2])

    /** Puts what was added since [from] in order of the squares it lies in, and notes each as a piece that is drawn while nearer than [far]. */
    private fun sliced(m: SMesh, from: Int, cell: Float, far: Float, pieces: ArrayList<FloatArray>) { val t = SMesh.STRIDE * 3; val n = (m.n - from) / t; if (n == 0) return
        fun c(i: Int, o: Int): Float { val b = from + i * t + o; return (Float.fromBits(m.a[b]) + Float.fromBits(m.a[b + SMesh.STRIDE]) + Float.fromBits(m.a[b + SMesh.STRIDE * 2])) / 3 }
        val key = LongArray(n) { i -> (((floor(c(i, 0) / cell).toLong() + 64) * 4096 + floor(c(i, 1) / cell).toLong() + 64) shl 32) or i.toLong() }; key.sort(); val out = IntArray(n * t); for ((j, k) in key.withIndex()) System.arraycopy(m.a, from + (k and 0xffffffffL).toInt() * t, out, j * t, t); System.arraycopy(out, 0, m.a, from, out.size)
        var a = 0; while (a < n) { val g = key[a] shr 32; var b = a; while (b < n && key[b] shr 32 == g) b++; pieces += floatArrayOf(((g / 4096) - 64 + .5f) * cell, ((g % 4096) - 64 + .5f) * cell, 1.6f, cell * .78f + 1f, ((from + a * t) / SMesh.STRIDE).toFloat(), ((b - a) * 3).toFloat(), far); a = b } }
}
