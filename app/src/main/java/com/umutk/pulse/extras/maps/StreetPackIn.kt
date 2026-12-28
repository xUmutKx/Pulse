package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.abs
import kotlin.math.ceil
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
    private const val DOOR = 1.15f; /** How wide the lifts' doors are. */ const val CAGE = 1.16f; private const val WALL = .06f
    /** How the storeys are called in the lift. */
    fun shorts(h: StreetPack.House) = h.floors.map { it.short }

    fun make(place: StreetPack.Place, h: StreetPack.House, floor: Int, night: Float, luck: Int): SRoom {
        val f = h.floors[floor.coerceIn(0, h.floors.size - 1)]; val seed = mix(h.id.hashCode() and 0xffff, floor * 31 + 7); val high = f.high; val open = if (h.clinic) true else night < .55f; val bare = h.look == "concrete"
        // no white halls: warm plaster over panels in the deep colour of the storey, floors of stone
        val wallC = if (h.clinic) mixed(mixed(f.wall, 0xBFA982, .66f), f.line, .08f) else if (bare) mixed(f.wall, 0x9C9484, .42f) else mixed(f.wall, 0xC2AB84, .5f); val tileC = if (bare) mixed(f.tile, 0x5E5A52, .5f) else mixed(f.tile, 0x7A6F60, .62f)
        val sh = SShell(h.w, h.d, high, Triple(wallC, if (h.clinic) K.FLAT else K.PLASTER, 255), tileC to K.TILES, 1, 1, if (bare) 0x4A4E50 else 0x5E4632); val m = sh.m; val q = sh.q; val who = ArrayList<SActor>(); val sits = ArrayList<SSpot>(); val signs = ArrayList<SSign>(); val lessons = ArrayList<SLesson>(); val pieces = ArrayList<FloatArray>()
        val said = HashMap<String, Int>(); if (h.clinic) { sh.dado = mixed(f.line, 0x1C2A36, .46f); sh.stripe = 0x9A7048 } else { sh.dado = mixed(f.line, 0x2A241E, .40f); sh.stripe = 0x9A7048 }; if (bare) { sh.dado = 0xD2A974; sh.dadoTop = 2.45f; sh.dadoKind = K.FLAT; sh.stripe = 0x6E5230 }
        /** A board; the same words are lettered once however often they hang. */
        fun sign(k: SKit, a: Float, e: Float, z: Float, half: Float, t: String, bg: Int, fg: Int) { if (t.isBlank()) return; val key = "$t|$bg"; val id = said.getOrPut(key) { if (signs.size >= StreetBoards.WITHIN) return; signs += SSign(t, bg, fg); signs.size - 1 }; val p = signs[id].part; StreetBoards.hang(m, k.x(a, e), k.y(a, e), k.uy, -k.ux, half * p, k.z + z, half * .25f, id, p) }
        val ward = StreetWard(m, q, sh.stands, who, seed, f.line, high); val more = StreetWardMore(ward, ::sign, sits, open, luck)
        val fine = StreetWardFine(ward, ::sign, sits, open, luck)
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
        val great = setOf("waiting", "canteen", "dining", "amphi", "library", "hall", "atrium", "shop", "games", "barber")
        val ways = f.rooms.filter { it.kind.isNotEmpty() }.map { r -> val k = kitOf(r); val wide = if (r.kind == "canteen") la(r) * .62f else if (r.kind in great) min(2.6f, la(r) * .4f) else DOOR; val a = if (r.kind in great) la(r) / 2 else .95f; Way(r.side == 's' || r.side == 'n', if (r.side == 's' || r.side == 'n') k.y(a, 0f) else k.x(a, 0f), if (r.side == 's' || r.side == 'n') k.x(a, 0f) else k.y(a, 0f), wide) } + h.lifts.filter { it.size < 5 }.map { l -> val x = abs(l[3]) > .5f; Way(x, if (x) l[1] - l[3] * .05f else l[0] - l[2] * .05f, if (x) l[0] else l[1], CAGE) }
        val inner = HashMap<Pair<Boolean, Int>, ArrayList<FloatArray>>()
        for (r in f.rooms) for (s in 0..3) { val alongX = s < 2; val at = when (s) { 0 -> r.y0; 1 -> r.y1; 2 -> r.x0; else -> r.x1 }; val a = if (alongX) r.x0 else r.y0; val e = if (alongX) r.x1 else r.y1; val c = (a + e) / 2; val out = if (s % 2 == 0) -.2f else .2f; if (!(if (alongX) covered(c, at + out) else covered(at + out, c))) continue; inner.getOrPut(alongX to Math.round(at * 10)) { ArrayList() } += floatArrayOf(a, e) }
        for ((key, l) in inner) { l.sortBy { it[0] }; val one = ArrayList<FloatArray>(); for (s in l) if (one.isNotEmpty() && s[0] <= one.last()[1] + .02f) one.last()[1] = max(one.last()[1], s[1]) else one += s.copyOf(); val at = key.second / 10f
            for (s in one) { val g = ways.filter { it.alongX == key.first && abs(it.f - at) < .1f && it.at > s[0] && it.at < s[1] }.sortedBy { it.at }.fold(ArrayList<Way>()) { o, x -> if (o.isEmpty() || x.at - o.last().at > (x.wide + o.last().wide) / 2 + .1f) o += x; o }
                var from = s[0]; for ((i, x) in g.withIndex()) { val to = if (i == g.size - 1) s[1] else (x.at + g[i + 1].at) / 2; if (key.first) sh.part(from, at, to, at, x.at, 2.2f, x.wide) else sh.part(at, from, at, to, x.at, 2.2f, x.wide); from = to }
                if (g.isEmpty()) { if (key.first) sh.part(s[0], at, s[1], at, -99f) else sh.part(at, s[0], at, s[1], -99f) } } }
        // ---- floor and ceiling, with the hole of a hall that goes on above
        val step = 3f; fun next(v: Float, end: Float, i: Int): Float { var n = min(end, v + step); for (o in f.open) for (c in floatArrayOf(o[i], o[i + 2])) if (c > v + .01f && c < n) n = c; return n }; fun hole(x: Float, y: Float) = f.open.firstOrNull { x > it[0] && x < it[2] && y > it[1] && y < it[3] }
        for (a in f.area) { var x = a[0]; while (x < a[2] - .01f) { val x1 = next(x, a[2], 0); var y = a[1]; while (y < a[3] - .01f) { val y1 = next(y, a[3], 1); val o = hole((x + x1) / 2, (y + y1) / 2); if (o == null || o.getOrElse(5) { 0f } < .5f) m.quad(x, y, 0f, x1, y, 0f, x1, y1, 0f, x, y1, 0f, tileC, K.TILES, x, y, x1, y1); if (o == null) m.quad(x, y1, high, x1, y1, high, x1, y, high, x, y, high, if (bare) 0x7E7A70 else 0xB8AE9C, K.TILES, x, y1, x1, y); y = y1 }; x = x1 } }
        for (o in f.open) if (o.size > 4) atrium(m, q, o, high, tileC, night, f.folk.size + seed, floor) else { val z = high + 3.6f; val c = SKit(m, null, 0f, 0f, 1f, 0f); for ((x0, y0, x1, y1) in listOf(floatArrayOf(o[0], o[1], o[2], o[1]), floatArrayOf(o[2], o[1], o[2], o[3]), floatArrayOf(o[2], o[3], o[0], o[3]), floatArrayOf(o[0], o[3], o[0], o[1]))) { m.wall(x1, y1, x0, y0, high, z, 0xF0EFEA, K.PLASTER, 0f, 8f, high, z); m.wall(x1, y1, x0, y0, high + .95f, high + 1f, 0xC4CCD0, K.PANEL) }
            m.quad(o[0], o[3], z, o[2], o[3], z, o[2], o[1], z, o[0], o[1], z, 0xDCEBF2, K.GLOW); var x = o[0]; while (x <= o[2]) { c.box(x, (o[1] + o[3]) / 2, .16f, o[3] - o[1], z - .2f, z - .02f, 0xE8EAEA, K.PANEL); x += 2.4f }; var y = o[1]; while (y <= o[3]) { c.box((o[0] + o[2]) / 2, y, o[2] - o[0], .16f, z - .2f, z - .02f, 0xE8EAEA, K.PANEL); y += 2.4f } }
        // the lamps of the halls and corridors, and the lines on the floor that lead the way
        fun row(v: Float): Float { return 1.9f + 3.8f * ceil((v + .5f - 1.9f) / 3.8f) }
        for (a in f.area) { var y = row(a[1]); while (y < a[3] - .5f) { var x = row(a[0]); while (x < a[2] - .5f) { if (roomAt(x, y) == null && f.rooms.none { x > it.x0 - .5f && x < it.x1 + .5f && y > it.y0 - .5f && y < it.y1 + .5f } && hole(x, y) == null) { if (bare) { val k = SKit(m, null, x, y, 1f, 0f); k.rod(0f, 0f, high - .5f, .012f, high, .012f, 0x2B2E32, K.PANEL, 4); k.rod(0f, 0f, high - .62f, .1f, high - .46f, .07f, 0xE4E6E4, K.PANEL, 10); k.rod(0f, 0f, high - .92f, .24f, high - .62f, .11f, 0xECEDEA, K.PANEL, 14); k.ball(0f, 0f, high - .88f, .15f, 0xFFF6DC, K.GLOW, .07f, 10, 4) } else m.box(x, y, 1.2f, .3f, high - .05f, high - .02f, 0xFFFFFF, K.GLOW) }; x += 3.8f }; y += 3.8f } }
        for ((c, p) in f.lines) for (i in 0 until p.size / 2 - 1) { val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[i * 2 + 2]; val y1 = p[i * 2 + 3]; m.flat(min(x0, x1) - .05f, min(y0, y1) - .05f, max(x0, x1) + .05f, max(y0, y1) + .05f, .012f, c, K.PLASTER) }
        // the ways out, seen from within
        for (g in gates) { val k = SKit(m, null, g.x, g.y, g.ny, -g.nx); k.box(0f, -.04f, g.w + .3f, .12f, 0f, 2.75f, 0xE6EAEC, K.PANEL); k.face(-g.w / 2, g.w / 2, -.11f, .06f, 2.3f, 0xFFFFFF, K.WINDOW); for (a in floatArrayOf(-g.w / 2, 0f, g.w / 2)) k.box(a, -.13f, .08f, .06f, 0f, 2.4f, 0x2E3338, K.PANEL); k.box(0f, -.13f, g.w, .06f, 2.3f, 2.38f, 0x2E3338, K.PANEL); k.top(-g.w / 2, g.w / 2, -2.2f, -.2f, .012f, 0x3E4246, K.EARTH); sign(k, 0f, -.14f, 2.42f, .62f, tr("Exit", "Çıkış"), 0x1E7A45, 0xFFFFFF) }
        // the lifts
        for (l in h.lifts) if (l.size < 5) { val k = SKit(m, q, l[0], l[1], -l[3], l[2]); for (g in floatArrayOf(-1f, 1f)) { k.solid(g * .82f, .88f, .08f, 1.5f, 0f, 2.35f, 0x7A5134, K.WOOD); k.box(g * .77f, .9f, .03f, 1.3f, .92f, .97f, 0xE6EAEC, K.PANEL) }; k.solid(0f, 1.66f, 1.7f, .08f, 0f, 2.35f, 0x5E4632, K.WOOD); k.face(-.7f, .7f, 1.61f, 1f, 2.1f, 0xDCE8EC, K.PANEL); k.box(0f, 1.6f, 1.4f, .03f, .92f, .97f, 0xE6EAEC, K.PANEL); k.top(-.78f, .78f, .06f, 1.64f, .012f, 0x33373A, K.MARBLE); k.box(0f, .88f, 1.6f, 1.6f, 2.3f, 2.36f, 0x8E9498, K.PANEL); k.box(0f, .88f, .9f, .9f, 2.285f, 2.3f, 0xFFF8E8, K.GLOW)
            k.box(.76f, .42f, .03f, .24f, 1f, 1.62f, 0x3A4248, K.PANEL); for (i in 0..7) k.box(.74f, .36f + i % 2 * .12f, .01f, .06f, 1.08f + i / 2 * .12f, 1.14f + i / 2 * .12f, 0xFFE2A0, K.GLOW)
            for (g in floatArrayOf(-.68f, .68f)) k.box(g, -.03f, .14f, .08f, 0f, 2.3f, 0x7C858B, K.PANEL); k.box(0f, -.03f, 1.5f, .08f, 2.2f, 2.5f, 0x7C858B, K.PANEL); k.box(0f, -.08f, .44f, .03f, 2.27f, 2.43f, 0x14181B); k.face(-.12f, .12f, -.1f, 2.3f, 2.4f, 0xFF7A3D, K.GLOW); k.box(.95f, -.03f, .12f, .04f, 1.02f, 1.3f, 0x2B2E32); for (z in floatArrayOf(1.09f, 1.19f)) k.box(.95f, -.055f, .05f, .02f, z, z + .05f, 0xFFC44D, K.GLOW) }
        // a hall that is large has columns, bands in its floor from one to the next, and rafts under its ceiling
        fun hall(x: Float, y: Float, r: Float): Boolean { for (i in 0..8) { val px = x + (i % 3 - 1) * r; val py = y + (i / 3 - 1) * r; if (!covered(px, py) || roomAt(px, py) != null || hole(px, py) != null) return false }; return true }
        fun clear(x: Float, y: Float) = gates.none { hypot(it.x - x, it.y - y) < 3.2f } && h.lifts.none { hypot(it[0] - x, it[1] - y) < 2.2f } && f.props.none { hypot(it.x - x, it.y - y) < max(1.5f, it.size + 1.1f) } && f.folk.none { it.p.size > 1 && hypot(it.p[0] - x, it.p[1] - y) < 1f } && (f.ways + f.lines.map { it.second }).none { w -> (0 until w.size / 2 - 1).any { i -> StreetShapes.dist(x, y, w[i * 2], w[i * 2 + 1], w[i * 2 + 2], w[i * 2 + 3]) < 1.15f } }
        val cell = 7.6f; val tone = if (bare) 0x8A8478 else mixed(tileC, f.line, .42f); val posts = ArrayList<Pair<Int, Int>>()
        for (i in 0..(h.w / cell).toInt() + 1) for (j in 0..(h.d / cell).toInt() + 1) { val x = i * cell; val y = j * cell; if (hall(x, y, 1.1f)) { m.flat(x - .42f, y - .42f, x + .42f, y + .42f, .009f, tone, K.PANEL); if (hall(x + cell / 2, y, .4f) && hall(x + cell, y, .4f)) m.flat(x + .42f, y - .12f, x + cell - .42f, y + .12f, .008f, tone, K.PANEL); if (hall(x, y + cell / 2, .4f) && hall(x, y + cell, .4f)) m.flat(x - .12f, y + .42f, x + .12f, y + cell - .42f, .008f, tone, K.PANEL)
                if (clear(x, y) && hall(x, y, 1.6f)) { posts += i to j; val k = SKit(m, q, x, y, 1f, 0f); if (bare) k.solid(0f, 0f, .5f, .5f, 0f, high, 0xBDB8AB, K.PLASTER) else { k.solid(0f, 0f, .5f, .5f, 0f, high, mixed(wallC, 0xE8DCC4, .3f), K.PLASTER); k.box(0f, 0f, .54f, .54f, 0f, 2.2f, 0x7A5134, K.WOOD); k.box(0f, 0f, .56f, .56f, 2.2f, 2.24f, 0xFFE9BE, K.GLOW); k.box(0f, 0f, .54f, .54f, 0f, .1f, 0x5A6066, K.PANEL) }; ward.mark(k, 0f, 0f, .5f, .5f) } }
            // the raft: a tray let down a hand's breadth, light along its edges
            if (!bare && hall(x + cell / 2, y + cell / 2, 3f)) { val k = SKit(m, null, x + cell / 2, y + cell / 2, 1f, 0f); val oak = (i + j) % 2 == 1; val c = if (oak) 0x9A7048 else mixed(f.line, 0x2A3640, .18f); for ((a, e, sa, se) in listOf(floatArrayOf(0f, -2.6f, 5.6f, .4f), floatArrayOf(0f, 2.6f, 5.6f, .4f), floatArrayOf(-2.6f, 0f, .4f, 4.8f), floatArrayOf(2.6f, 0f, .4f, 4.8f))) { k.box(a, e, sa, se, high - .22f, high - .02f, c, if (oak) K.WOOD else K.PANEL); if (sa > se) k.box(a, e, sa - .5f, .07f, high - .235f, high - .2f, 0xFFFFFF, K.GLOW) else k.box(a, e, .07f, se - .1f, high - .235f, high - .2f, 0xFFFFFF, K.GLOW) } } }
        sliced(m, 0, 24f, 999f, pieces)

        // ---- the rooms, each a piece of its own
        val house = q.n; for ((i, r) in f.rooms.withIndex()) { val from = m.n; val n0 = who.size; val k = kitOf(r); val l = la(r); val d = de(r); val s = mix(seed, i * 7 + 3); val kid = SKit(m, q, k.x(l / 2, d), k.y(l / 2, d), k.ux, k.uy)
            if (r.kind.isNotEmpty()) { val z = StreetWardFine.look(r.kind, h.clinic, f.line, s); fun shut(a: Float, e: Float): Boolean { return covered(k.x(a, e), k.y(a, e)) }; if (r.kind != "amphi") fine.line(k, l, d, z, shut(-.3f, d / 2), shut(l + .3f, d / 2), shut(l / 2, d + .3f)); if (r.kind !in great) fine.leaf(k, .95f, DOOR, if (r.kind in setOf("theatre", "scrub", "care", "bays", "morgue", "tube", "xray")) 0x5E7C82 else if (bare) 0x8A5E3A else 0x7A5134, r.kind !in setOf("wc", "store", "change", "morgue")) }
            if (r.kind.isNotEmpty() && !fine.room(r.kind, k, l, d, s) && !more.room(r.kind, k, l, d, s)) when (r.kind) { "class", "amphi", "library", "computers", "lab2", "music", "art" -> { study.talk = if (place.lessons.isEmpty() || !h.kind.startsWith("med")) null else place.lessons[(s and 0xffff) % place.lessons.size]; study.room(if (r.kind == "lab2") "lab" else r.kind, kid, l / 2 - .1f, d - .1f, i) }
                "hall" -> {}
                else -> ward.room(r.kind, k, l, d, s) }
            for (a in who.subList(n0, who.size)) a.near = true
            val t = m.n; if (t > from) { val far0 = if (r.kind in great) 34f else 17f; pieces += floatArrayOf((r.x0 + r.x1) / 2, (r.y0 + r.y1) / 2, 1.5f, hypot(r.x1 - r.x0, r.y1 - r.y0) / 2 + .5f, (from / SMesh.STRIDE).toFloat(), ((t - from) / SMesh.STRIDE).toFloat(), far0) } }

        // ---- the halls: plates over the doors, rails, what stands about
        val from = m.n; for (r in f.rooms) { val k = kitOf(r); val g = k.at(if (r.kind in great) la(r) / 2 else .95f, -.07f); r.name?.let { sign(g, 0f, 0f, 2.3f, min(1.3f, la(r) / 2 - .1f).coerceAtLeast(.7f), it.text, f.line, 0xFFFFFF) }; if (r.kind !in great && r.kind.isNotEmpty() && la(r) > 3.2f) more.picture(k.at(la(r) / 2 + .75f, -.075f), mix(seed, (r.x0 * 7 + r.y0 * 13).toInt()), min(1.1f, la(r) / 2 - .9f)); if (h.clinic && r.kind !in great && r.kind.isNotEmpty() && la(r) > 3.4f) k.box((la(r) + 1.7f) / 2, -.1f, la(r) - 1.9f, .05f, .86f, .98f, 0xC9B089, K.WOOD) }
        // the blind sides of the rooms, seen from the hall: pictures, and a bench under every other one
        for ((i, r) in f.rooms.withIndex()) for (s in "snwe") { if (s == r.side) continue; val k = kitOf(StreetPack.Room(r.kind, r.x0, r.y0, r.x1, r.y1, s, null)); val l = if (s == 's' || s == 'n') r.x1 - r.x0 else r.y1 - r.y0; val n = (l / 4.6f).toInt(); for (j in 0 until n) { val a = l * (j + .5f) / n; val x = k.x(a, -.9f); val y = k.y(a, -.9f); if (!hall(x, y, .75f) || !clear(x, y)) continue; val z = mix(seed, i * 40 + j * 3 + s.code); more.picture(k.at(a, -.075f), z, 1.5f); if (j % 2 == 0) more.prop("bench", k.at(a, -.45f), z, "", 0f) } }
        for (r in f.rooms) if (r.kind == "wc") { val g = kitOf(r).at(.95f, -.075f); val x = if (la(r) > 3f) .95f else -.72f; if (la(r) > 2.4f) { g.box(x, 0f, .56f, .025f, 1.42f, 1.92f, f.line, K.PANEL); more.figures(g, x, -.02f, 1.47f, .4f) } }
        for ((i, p) in f.props.withIndex()) { if (p.kind == "wall" && h.lifts.any { it.size < 5 && hypot(it[0] - p.x, it[1] - p.y) < 3f }) continue; val k = SKit(m, q, p.x, p.y, if (p.turn == 0) 1f else if (p.turn == 2) -1f else 0f, if (p.turn == 1) -1f else if (p.turn == 3) 1f else 0f); more.prop(p.kind, k, mix(seed, i + 900), p.text?.text ?: "", p.size) }
        // the halls before the lifts, one for each row of doors
        fun loose(x: Float, y: Float, r: Float) = covered(x, y) && roomAt(x, y) == null && hole(x, y) == null && f.rooms.none { x > it.x0 - .15f && x < it.x1 + .15f && y > it.y0 - .15f && y < it.y1 + .15f } && gates.none { hypot(it.x - x, it.y - y) < r + 2f } && f.props.none { hypot(it.x - x, it.y - y) < r + max(.8f, it.size * .5f) } && posts.none { (i, j) -> hypot(i * cell - x, j * cell - y) < r + .4f }
        for ((_, g) in h.lifts.filter { it.size < 5 }.groupBy { l -> Triple(l[2], l[3], Math.round((l[0] * l[2] + l[1] * l[3]) * 5)) }) { val c = g[0]; val x = g.map { it[0] }.average().toFloat(); val y = g.map { it[1] }.average().toFloat(); val k = SKit(m, q, x, y, -c[3], c[2]); fine.lifts(k, g.map { (it[0] - x) * k.ux + (it[1] - y) * k.uy }, h.floors.map { it.short to (it.short + "   " + (it.zones.firstOrNull()?.second ?: it.name).text) }, floor.coerceIn(0, h.floors.size - 1)) { a, e, r -> loose(k.x(a, e), k.y(a, e), r) } }
        for (s in sh.stands) { m.flat(s[0] - .26f, s[2] - .26f, s[1] + .26f, s[3] + .26f, .015f, StreetWorld.shade(tileC, .86f), K.PLASTER); m.flat(s[0] - .1f, s[2] - .1f, s[1] + .1f, s[3] + .1f, .018f, StreetWorld.shade(tileC, .62f), K.PLASTER) }
        sliced(m, from, 12f, 44f, pieces)

        // ---- those who are on their way, and those one can talk to
        val dressed = intArrayOf(0, 2, 9, 9, 9, 1, 9, 2, 9, 0); for ((i, w) in f.ways.withIndex()) { val n = w.size / 2; val many = max(1, ((0 until n - 1).sumOf { hypot(w[it * 2 + 2] - w[it * 2], w[it * 2 + 3] - w[it * 2 + 1]).toDouble() } / 9.0 * (if (open) 1.0 else .35)).toInt()); for (j in 0 until many) { val s = mix(luck + seed, i * 50 + j); val a = s % n; val b = if (a + 1 < n) a + 1 else a - 1; val t = (s / 97 % 80) / 100f + .1f; val side = (s / 7 % 100) / 100f - .5f; val alongX = abs(w[b * 2] - w[a * 2]) > abs(w[b * 2 + 1] - w[a * 2 + 1]); val ox = if (alongX) 0f else side * 1.4f; val oy = if (alongX) side * 1.4f else 0f
                    fun spot(i: Int): SSpot { return SSpot(w[i * 2] + ox, w[i * 2 + 1] + oy, (s % 360).toFloat()) }; val sx = w[a * 2] + (w[b * 2] - w[a * 2]) * t + ox; val sy = w[a * 2 + 1] + (w[b * 2 + 1] - w[a * 2 + 1]) * t + oy; if (gates.any { hypot(it.x - sx, it.y - sy) < 3f }) continue; ward.one(null, sx, sy, 0f, if (h.clinic) dressed[s / 13 % 10] else if (h.kind.startsWith("med") && s / 13 % 4 == 0) 0 else 9, 0, spot(b), spot(a)) } }
        for ((i, p) in f.folk.withIndex()) { ward.one(null, p.p[0], p.p[1], p.p.getOrElse(2) { 0f }, p.job, p.pose, *(3 until p.p.size - 2 step 3).map { SSpot(p.p[it], p.p[it + 1], p.p[it + 2], p.pose) }.toTypedArray()); who.last().talk = place.talks[p.talk] }
        val names = f.zones.map { it.first to it.second } + f.rooms.mapNotNull { r -> r.name?.let { floatArrayOf(r.x0, r.y0, r.x1, r.y1) to it } }
        return SRoom(m, q, who, h.w, h.d, floor, h.floors.size, 0, sh.panes.toFloatArray(), -99f, high, signs = signs, pieces = pieces).also { it.solid = house; it.seats = sits; it.lessons = lessons; it.gates = gates; it.grid = floatArrayOf(3.8f, 1.9f, 1.9f, high - .04f, 1f, if (bare) .92f else .93f, if (bare) .76f else .80f, if (bare) 1f else 0f); it.lifts = h.lifts; it.names = shorts(h); it.zones = names; it.title = f.name }
    }
    /**
     * A hall that goes through several storeys: [o] its hole, how many storeys lie open above and below. Galleries run round it behind steel rails, their walls clad in birch between columns of bare concrete;
     * steel stairs climb from one to the next, and over it all lies a grid of concrete beams with the sky behind.
     */
    private fun atrium(m: SMesh, q: SWalls, o: FloatArray, high: Float, tile: Int, night: Float, s: Int, /** Which storey it is: the stairs turn about from one to the next. */ at: Int) { val up = o[4].toInt(); val dn = o[5].toInt(); val pitch = high + .35f; val bare = 0xCDC8BA; val birch = 0xE8CDA4; val steel = 0x8A9094; val (x0, y0, x1, y1) = o; val k = SKit(m, null, 0f, 0f, 1f, 0f); val g = 3.1f
        fun edges(e: Float) = listOf(floatArrayOf(x0 - e, y0 - e, x1 + e, y0 - e), floatArrayOf(x1 + e, y0 - e, x1 + e, y1 + e), floatArrayOf(x1 + e, y1 + e, x0 - e, y1 + e), floatArrayOf(x0 - e, y1 + e, x0 - e, y0 - e))
        fun wall(w: FloatArray, a: Float, b: Float, c: Int, kd: Float) = m.wall(w[2], w[3], w[0], w[1], a, b, c, kd, 0f, hypot(w[2] - w[0], w[3] - w[1]) * .6f, a * .6f, b * .6f)
        fun ringAt(z: Float, c: Int, above: Boolean) { for ((a, b, d, e) in listOf(floatArrayOf(x0 - g, y0 - g, x1 + g, y0), floatArrayOf(x0 - g, y1, x1 + g, y1 + g), floatArrayOf(x0 - g, y0, x0, y1), floatArrayOf(x1, y0, x1 + g, y1))) if (above) m.quad(a, b, z, d, b, z, d, e, z, a, e, z, c, K.TILES, a, b, d, e) else m.quad(a, e, z, d, e, z, d, b, z, a, b, z, c, K.TILES, a, e, d, b) }
        fun rail(z: Float) { for (w in edges(0f)) { val l = hypot(w[2] - w[0], w[3] - w[1]); val r = SKit(m, null, w[0], w[1], (w[2] - w[0]) / l, (w[3] - w[1]) / l); for (h in floatArrayOf(.35f, .7f)) r.bar(0f, 0f, z + h, l, 0f, z + h, .012f, steel, K.PANEL, 5); r.bar(0f, 0f, z + 1.05f, l, 0f, z + 1.05f, .028f, steel, K.PANEL, 7); val n = max(2, (l / 1.7f).toInt()); for (i in 0..n) r.rod(l * i / n, 0f, z, .02f, z + 1.05f, .02f, steel, K.PANEL, 6) } }
        // the galleries, storey by storey, below and above the one that one stands on
        for (n in -dn..up) if (n != 0) { val z = n * pitch; for (w in edges(g)) { m.style = 62; wall(w, z, z + high, birch, K.FLAT); m.style = 255; val l = hypot(w[2] - w[0], w[3] - w[1]); val r = SKit(m, null, w[2], w[3], (w[0] - w[2]) / l, (w[1] - w[3]) / l); val doors = max(1, (l / 5.5f).toInt()); for (i in 0 until doors) { val c = l * (i + .5f) / doors; r.box(c, -.02f, 1.1f, .05f, z, z + 2.15f, 0xB9BDBC, K.PANEL); r.face(c + 1.1f, c + 1.6f, -.03f, z + 1.1f, z + 1.75f, 0xB01E22, K.PANEL); r.face(c - 2f, c - .9f, -.02f, z + 2.6f, z + high - .15f, 0xDDEAF0, K.GLOW) } }
            ringAt(z + high, 0x9F9B8F, false); if (n < 0 || n == 1 && up > 0) { if (n == -dn) m.quad(x0 - g, y0 - g, z, x1 + g, y0 - g, z, x1 + g, y1 + g, z, x0 - g, y1 + g, z, tile, K.TILES, x0 - g, y0 - g, x1 + g, y1 + g) else ringAt(z, tile, true) } else ringAt(z, tile, true)
            for ((a, b) in listOf(x0 - 1.6f to (y0 + y1) / 2, x1 + 1.6f to (y0 + y1) / 2, (x0 + x1) / 2 to y1 + 1.6f, (x0 + x1) / 2 to y0 - 1.6f)) { k.rod(a, b, z + high - .62f, .1f, z + high - .4f, .07f, 0xE4E6E4, K.PANEL, 8); k.rod(a, b, z + high - .92f, .24f, z + high - .62f, .11f, 0xECEDEA, K.PANEL, 12); k.ball(a, b, z + high - .88f, .15f, 0xFFF6DC, K.GLOW, .07f, 8, 4) } }
        // the edges of the floors, the rails on them
        for (n in -dn + 1..up) { val z = n * pitch; for (w in edges(0f)) wall(w, z - .35f, z + .06f, bare, K.PLASTER); rail(z + .05f) }
        // columns from the ground to the roof
        for (a in floatArrayOf(x0 - .3f, x1 + .3f)) for (i in 0..2) { val b = y0 - .3f + (y1 - y0 + .6f) * i / 2; k.box(a, b, .55f, .55f, -dn * pitch, up * pitch + high + 2.9f, bare, K.PLASTER); q.box(a, b, .55f, .55f) }
        // the roof: a beam, a band of windows, the grid and the sky
        val t = up * pitch + high; for (w in edges(0f)) { wall(w, t, t + .5f, bare, K.PLASTER); val l = hypot(w[2] - w[0], w[3] - w[1]); m.wall(w[2], w[3], w[0], w[1], t + .5f, t + 2.5f, 0xFFFFFF, K.WINDOW); val r = SKit(m, null, w[2], w[3], (w[0] - w[2]) / l, (w[1] - w[3]) / l); val n = max(2, (l / 1.4f).toInt()); for (i in 0..n) r.box(l * i / n, -.04f, .07f, .08f, t + .5f, t + 2.5f, 0x3A4650, K.PANEL); wall(w, t + 2.5f, t + 3.3f, bare, K.PLASTER) }
        m.quad(x0, y1, t + 3.3f, x1, y1, t + 3.3f, x1, y0, t + 3.3f, x0, y0, t + 3.3f, 0xFFFFFF, K.WINDOW); var a = x0 + 2.2f; while (a < x1 - .8f) { k.box(a, (y0 + y1) / 2, .3f, y1 - y0, t + 2.55f, t + 3.25f, 0xE4DFD0, K.PLASTER); a += 2.4f }; var b = y0 + .7f; while (b < y1 - .3f) { k.box((x0 + x1) / 2, b, x1 - x0, .16f, t + 2.75f, t + 3.25f, 0xE4DFD0, K.PLASTER); b += .95f }
        // stairs of steel along the western gallery, one flight a storey, turning about
        for (n in -dn until up) { val z = n * pitch; val turn = (n + at + 40) % 2 == 0; val len = min(y1 - y0 - 3f, 6.6f); val from = if (turn) y0 + 1.5f else y0 + 1.5f + len; val dir = if (turn) 1f else -1f; val c = x0 + 1.15f; val steps = 21; for (i in 0 until steps) { val u = (i + .5f) / steps; k.box(c, from + dir * len * u, 1.35f, .3f, z + pitch * (i + 1) / steps - .05f, z + pitch * (i + 1) / steps, 0xCFC8B6, K.PLASTER) }
            for (e in floatArrayOf(-.72f, .72f)) { k.bar(c + e, from, z + .05f, c + e, from + dir * len, z + pitch - .02f, .07f, 0x5A6064, K.PANEL, 6); for (h in floatArrayOf(.5f, .78f, 1.05f)) k.bar(c + e, from, z + h, c + e, from + dir * len, z + pitch + h - .05f, if (h > 1f) .028f else .012f, steel, K.PANEL, 6); for (i in 0..6) k.rod(c + e, from + dir * len * i / 6, z + pitch * i / 6, .02f, z + pitch * i / 6 + 1.05f, .02f, steel, K.PANEL, 6) }
            // the landing above, let into the gallery
            val l = from + dir * (len + .75f); k.box(x0 + .9f, l, 2f, 1.5f, z + pitch - .16f, z + pitch + .04f, 0x9AA09E, K.PANEL); if (n == 0) q.box(c, from + dir * (len / 2 + .9f), 1.6f, len - 1.4f) }
        // green on the ground of it
        val z = -dn * pitch; for (i in 0..3) { val px = x1 - 1.6f; val py = y0 + 1.8f + (y1 - y0 - 3.6f) * i / 3; k.rod(px, py, z, .5f, z + .55f, .6f, 0xB9B3A4, K.PLASTER, 16); for (j in 0..2) StreetGoods.put(k, StreetGoods.of("bigplant"), px + (j - 1) * .2f, py + j % 2 * .2f, z + .5f, s + i * 3 + j, 1.5f); if (dn == 0) q.box(px, py, 1.1f, 1.1f) }
        // round the hole nobody falls
        if (dn > 0) for (w in edges(0f)) q.add(w[0], w[1], w[2], w[3])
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
