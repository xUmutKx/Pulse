package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/** Where roads meet: which roads (and which of their corners), who is on it now, and the lights over it. */
internal class SNode(val x: Float, val y: Float) { var road = IntArray(4); var at = IntArray(4); var n = 0; var arms = 0; var wide = 6f; var signal: SSignal? = null
    val held = arrayOfNulls<SCar>(6); val hx = FloatArray(6); val hy = FloatArray(6); val straight = BooleanArray(6)
    fun add(r: Int, i: Int) { if (n == road.size) { road = road.copyOf(n * 2); at = at.copyOf(n * 2) }; road[n] = r; at[n++] = i }
    fun has(c: SCar) = held.any { it === c }
    /** Two may be on it together only when both go straight on along the same line. */
    fun take(c: SCar, ux: Float, uy: Float, on: Boolean): Boolean { var free = -1; for (i in held.indices) { val h = held[i]; if (h === c) return true; if (h == null) { free = i; continue }; if (!(on && straight[i] && abs(ux * hy[i] - uy * hx[i]) < .35f)) return false }; if (free < 0) return false; held[free] = c; hx[free] = ux; hy[free] = uy; straight[free] = on; return true }
    fun leave(c: SCar) { for (i in held.indices) if (held[i] === c) held[i] = null } }
/** The traffic lights of one crossing: who drives along [ux],[uy] has green while the others wait. */
internal class SSignal(val x: Float, val y: Float, val ux: Float, val uy: Float, val shift: Float) {
    /** 0 green, 1 amber, 2 red for someone driving along dx, dy. */
    fun state(dx: Float, dy: Float, t: Float): Int { val a = abs(dx * ux + dy * uy) > .7f; var p = (t + shift) % 34f; if (!a) p = (p + 17f) % 34f; return if (p < 13f) 0 else if (p < 15.5f) 1 else 2 } }
/** A place on a road where one may have to stop: a zebra (kind 1) or lights away from a crossing (kind 2). */
internal class SMark(val kind: Int, val x: Float, val y: Float, val ux: Float, val uy: Float, val w: Float, val road: Int, val seg: Int, val signal: SSignal?)
/** A bus line near by, in metres from the start point: its way and its stops. */
internal class SLine(val id: String, val label: String, val toward: String, val p: FloatArray, val stops: FloatArray, val names: List<String>) { var path: SPath? = null; var of: SNet? = null; var board = 0 }
/** A real bus as last heard. */
internal class SLive(val id: String, val line: String, val x: Float, val y: Float)

/** A way to drive: points with the speed each allows, and what has to be minded along it. */
internal class SPath { var x = FloatArray(96); var y = FloatArray(96); var s = FloatArray(96); var v = FloatArray(96); var n = 0
    /** What comes along the way: kind 0 a crossing of roads, 1 a zebra, 2 lights, 3 a bus stop. [es] where to stop for it, [eo] where it is behind. */
    var ek = IntArray(12); var es = FloatArray(12); var eo = FloatArray(12); var ex = FloatArray(12); var ey = FloatArray(12); var turn = IntArray(12); var er = arrayOfNulls<Any>(12); var ew = FloatArray(12); var en = 0
    fun clear() { n = 0; en = 0; er.fill(null) }
    val end get() = if (n == 0) 0f else s[n - 1]
    fun add(px: Float, py: Float, pv: Float) { if (n > 0) { val d = hypot(px - x[n - 1], py - y[n - 1]); if (d < .05f) { v[n - 1] = min(v[n - 1], pv); return }; if (n == x.size) { x = x.copyOf(n * 2); y = y.copyOf(n * 2); s = s.copyOf(n * 2); v = v.copyOf(n * 2) }; s[n] = s[n - 1] + d } else s[0] = 0f; x[n] = px; y[n] = py; v[n++] = pv }
    fun event(k: Int, stop: Float, out: Float, ux: Float, uy: Float, t: Int, r: Any?, w: Float) { if (en == ek.size) { val q = en * 2; ek = ek.copyOf(q); es = es.copyOf(q); eo = eo.copyOf(q); ex = ex.copyOf(q); ey = ey.copyOf(q); turn = turn.copyOf(q); er = er.copyOf(q); ew = ew.copyOf(q) }
        // kept in the order they are met
        var i = en++; while (i > 0 && es[i - 1] > stop) { ek[i] = ek[i - 1]; es[i] = es[i - 1]; eo[i] = eo[i - 1]; ex[i] = ex[i - 1]; ey[i] = ey[i - 1]; turn[i] = turn[i - 1]; er[i] = er[i - 1]; ew[i] = ew[i - 1]; i-- }; ek[i] = k; es[i] = stop; eo[i] = out; ex[i] = ux; ey[i] = uy; turn[i] = t; er[i] = r; ew[i] = w }
    fun drop(i: Int) { for (j in i until en - 1) { ek[j] = ek[j + 1]; es[j] = es[j + 1]; eo[j] = eo[j + 1]; ex[j] = ex[j + 1]; ey[j] = ey[j + 1]; turn[j] = turn[j + 1]; er[j] = er[j + 1]; ew[j] = ew[j + 1] }; er[--en] = null }
    /** The piece of the way that holds [q], looked for from [from]. */
    fun find(q: Float, from: Int): Int { var i = from.coerceIn(0, max(0, n - 2)); while (i > 0 && s[i] > q) i--; while (i < n - 2 && s[i + 1] < q) i++; return i }
    /** Forgets what lies more than 25 m behind; returns how many metres that was. */
    fun cut(q: Float): Float { val k = find(q - 25f, 0); if (k < 24) return 0f; System.arraycopy(x, k, x, 0, n - k); System.arraycopy(y, k, y, 0, n - k); System.arraycopy(s, k, s, 0, n - k); System.arraycopy(v, k, v, 0, n - k); n -= k; val d = s[0]; for (i in 0 until n) s[i] -= d; for (i in 0 until en) { es[i] -= d; eo[i] -= d }; return d } }

/** The roads as one net to drive on: where they meet, on which side cars stand, lights and zebras. Made once for each piece of town, away from the drawing. */
internal class SNet(val w: SWorld) { val nodes = ArrayList<SNode>(); private val cells = HashMap<Long, SNode>(); val at: Array<Array<SNode?>>; val side = IntArray(w.roads.size); val marks = ArrayList<SMark>(); val signals = ArrayList<SSignal>(); val parked = ArrayList<SCar>(); val drive: IntArray
    private fun key(x: Int, y: Int) = (x.toLong() shl 32) xor (y.toLong() and 0xffffffffL)
    fun node(x: Float, y: Float): SNode? { val cx = Math.round(x); val cy = Math.round(y); for (i in -1..1) for (j in -1..1) cells[key(cx + i, cy + j)]?.let { if (hypot(it.x - x, it.y - y) < .7f) return it }; return null }
    init { val rs = w.roads; drive = rs.indices.filter { rs[it].cars && rs[it].p.size >= 4 }.toIntArray()
        at = Array(rs.size) { arrayOfNulls(rs[it].p.size / 2) }
        for (r in drive) { val p = rs[r].p; for (i in 0 until p.size / 2) { val x = p[i * 2]; val y = p[i * 2 + 1]; val n = node(x, y) ?: SNode(x, y).also { nodes += it; cells[key(Math.round(x), Math.round(y))] = it }; if (n.n > 0 && n.road[n.n - 1] == r && n.at[n.n - 1] == i - 1) continue; n.add(r, i); n.arms += if (i == 0 || i == p.size / 2 - 1) 1 else 2; n.wide = max(n.wide, rs[r].w); at[r][i] = n } }
        // lights: those that stand together switch together
        for (q in w.signals) { val s = signals.firstOrNull { hypot(it.x - q[0], it.y - q[1]) < 34f } ?: SSignal(q[0], q[1], q[2], q[3], (abs(q[0] * 7 + q[1] * 3) % 34f)).also { signals += it }; var bn: SNode? = null; for (n in nodes) if (n.arms > 2 && hypot(n.x - q[0], n.y - q[1]) < 22f) { n.signal = s; bn = n }; if (bn == null) mark(2, q, s) }
        for (q in w.zebras) mark(1, q, null)
        // the cars at the kerb stand straight and close to it; on a street of two lanes only on one side, never at a corner or a zebra
        val by = IntArray(w.parked.size) { -1 }; val lat = FloatArray(by.size); val ux = FloatArray(by.size); val uy = FloatArray(by.size); val votes = IntArray(rs.size)
        for ((k, p) in w.parked.withIndex()) { var bd = 1e9f; for (r in drive) { val q = rs[r]; for (i in 0 until q.p.size / 2 - 1) { val x0 = q.p[i * 2]; val y0 = q.p[i * 2 + 1]; val dx = q.p[i * 2 + 2] - x0; val dy = q.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue; val t = ((p.x - x0) * dx + (p.y - y0) * dy) / l; if (t < -1f || t > l + 1f) continue; val o = ((p.x - x0) * dy - (p.y - y0) * dx) / l; if (abs(o) < bd && abs(o) < q.w / 2 + .5f) { bd = abs(o); by[k] = r; lat[k] = o; ux[k] = dx / l; uy[k] = dy / l } } }; if (by[k] >= 0) votes[by[k]] += if (lat[k] > 0) 1 else -1 }
        for (r in drive) side[r] = if (rs[r].rank != 3 || by.none { it == r }) 0 else if (votes[r] >= 0) 1 else -1
        for ((k, p) in w.parked.withIndex()) { val r = by[k]; val c = SCar(p.type, p.tint, p.x, p.y, p.head); c.parked = true; c.tag = "p"; if (r >= 0) { val q = rs[r]; val sd = if (lat[k] > 0) 1f else -1f; if (q.rank == 3 && sd.toInt() != side[r] || q.rank > 3 || c.type == StreetShapes.BUS || c.type == StreetShapes.TRUCK) continue; val to = sd * (q.w / 2 - c.hw - .1f); c.x += uy[k] * (to - lat[k]); c.y -= ux[k] * (to - lat[k]); val h = Math.toDegrees(atan2(ux[k], uy[k]).toDouble()).toFloat(); c.head = if (cos(Math.toRadians((p.head - h).toDouble())) >= 0) h else h + 180f }
            if (nodes.any { it.arms > 2 && hypot(it.x - c.x, it.y - c.y) < it.wide / 2 + 6.5f } || marks.any { hypot(it.x - c.x, it.y - c.y) < 6.5f } || drive.any { inner(rs[it].p, c) < (if (rs[it].rank == 2) 1.28f else 1.7f) } || w.stops.any { hypot(it.x - c.x, it.y - c.y) < 12f } || drive.any { it != r && StreetShapes.near(rs[it].p, c.x, c.y) < rs[it].w / 2 + .5f }) continue; parked += c } }
    /** How near a standing car comes to the middle of the street. */
    private fun inner(p: FloatArray, c: SCar): Float { var m = 99f; for (e in -1..1) for (d in intArrayOf(-1, 1)) m = min(m, StreetShapes.near(p, c.x + c.sn * c.hl * e + c.cs * c.hw * d, c.y + c.cs * c.hl * e - c.sn * c.hw * d)); return m }
    private fun mark(k: Int, q: FloatArray, s: SSignal?) { var bd = 4f; var br = -1; var bi = 0; for (r in drive) { val p = w.roads[r].p; for (i in 0 until p.size / 2 - 1) { val d = StreetShapes.dist(q[0], q[1], p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]); if (d < bd) { bd = d; br = r; bi = i } } }; if (br >= 0) marks += SMark(k, q[0], q[1], q[2], q[3], w.roads[br].w, br, bi, s) }
    /** Narrow streets are driven one way (cars stand at both kerbs). */
    fun oneWay(r: Int) = w.roads[r].let { it.oneway || it.rank == 2 }
    /** How far right of the road's middle one drives. */
    fun lane(r: Int, dir: Int, type: Int): Float { val q = w.roads[r]; return if (q.rank == 2) 0f else if (q.oneway) (if (type == 6 || type == 7 || type % 2 == 0) .22f else -.22f) * q.w else if (q.rank == 3 && side[r] != 0) (if (side[r] == dir) .62f else 1.82f) else q.w * .235f }
    /** Whether a road leads nowhere from corner [i] on. */
    fun blind(r: Int, i: Int, dir: Int): Boolean { val l = at[r]; var j = i + dir; while (j in l.indices) { val n = l[j]; if (n != null && n.arms > 2) return false; if (j == 0 || j == l.size - 1) return (n == null || n.arms < 2) && hypot(w.roads[r].p[j * 2] - w.cx, w.roads[r].p[j * 2 + 1] - w.cy) < 170f; j += dir }; return true }
    companion object { @Volatile private var made: SNet? = null
        /** Works the net out ahead of time, on whatever thread loads the town. */
        fun ready(w: SWorld) { made = SNet(w) }
        fun of(w: SWorld): SNet { val m = made; made = null; return if (m != null && m.w === w) m else SNet(w) } } }

/** The driving of everyone else: each follows its own lane, bends smoothly round corners, minds the one ahead, lights, zebras, stops and who is on a crossing already. */
internal class StreetTraffic(private val life: StreetLife, private val rnd: Random) { var net: SNet? = null; var time = 0f; var lines: List<SLine> = emptyList(); private val near = arrayOfNulls<SCar>(160); private var nn = 0; private val men = arrayOfNulls<SWalker>(48); private var mn = 0; private var hit: SCar? = null; var why: ((SCar, String) -> Unit)? = null; private val cr = IntArray(32); private val ci = IntArray(32); private val cd = IntArray(32); private val cw = FloatArray(32); private val o = FloatArray(4)
    private val cars get() = life.cars
    private fun big(t: Int) = t == StreetShapes.BUS || t == StreetShapes.TRUCK || t == StreetShapes.MINIBUS
    private fun pace(r: SRoad, c: SCar) = (when { r.rank >= 4 && !r.walk -> 15f; r.rank >= 4 -> 11.5f; r.rank == 3 -> 8.6f; r.stone -> 5f; else -> 6.2f }).coerceAtMost(c.top)

    // ------------------------------------------------------------ the way ahead

    private fun next(c: SCar, r: Int, i: Int, dir: Int): Int { val g = net!!; val rs = g.w.roads; val vi = if (dir > 0) i + 1 else i; val p = rs[r].p; val a = if (dir > 0) i else i + 1; var ux = p[vi * 2] - p[a * 2]; var uy = p[vi * 2 + 1] - p[a * 2 + 1]; val l = hypot(ux, uy).coerceAtLeast(.01f); ux /= l; uy /= l; var n = 0; var sum = 0f
        val nd = g.at[r][vi]
        fun may(q: Int, j: Int, d: Int) { val pq = rs[q].p; val k = j + d; if (k < 0 || k >= pq.size / 2 || n >= cr.size) return; if (d < 0 && g.oneWay(q)) return; val wx = pq[k * 2] - pq[j * 2]; val wy = pq[k * 2 + 1] - pq[j * 2 + 1]; val m = hypot(wx, wy); if (m < .05f) return; val on = (wx * ux + wy * uy) / m; if (on < -.8f) return; var w = if (on > .88f) 2.4f else 1f; val rk = rs[q].rank; if (big(c.type)) w *= if (rk == 2) .004f else if (on > .8f) 5f else 1f else if (rk == 2 && rs[r].rank > 2) w *= .45f; if (q == r) w *= 1.5f; if (g.blind(q, j, d)) w *= .0005f; cr[n] = q; ci[n] = if (d > 0) j else j - 1; cd[n] = d; cw[n++] = w; sum += w }
        if (nd == null) { val k = vi + dir; if (k in 0 until p.size / 2) { cr[0] = r; ci[0] = if (dir > 0) vi else vi - 1; cd[0] = dir; return 0 }; return -1 }
        for (e in 0 until nd.n) { may(nd.road[e], nd.at[e], 1); may(nd.road[e], nd.at[e], -1) }
        if (n == 0) return -1; var t = rnd.nextFloat() * sum; for (e in 0 until n) { t -= cw[e]; if (t <= 0f) return e }; return n - 1 }

    /** Sets [c] on road [r]: [t] metres after the start of its piece [i], as driven. */
    fun start(c: SCar, r: Int, i: Int, dir: Int, t: Float) { val g = net!!; val p = g.w.roads[r].p; val a = if (dir > 0) i else i + 1; val b = if (dir > 0) i + 1 else i; val x0 = p[a * 2]; val y0 = p[a * 2 + 1]; val l = hypot(p[b * 2] - x0, p[b * 2 + 1] - y0).coerceAtLeast(.01f); val ux = (p[b * 2] - x0) / l; val uy = (p[b * 2 + 1] - y0) / l; val q = g.lane(r, dir, c.type); free(c); c.path = SPath(); c.road = r; c.seg = i; c.dir = dir; c.lane = q; c.s = 9f; c.pi = 0; c.end = false; c.side = 0f; c.dodge = 0f; val v = pace(g.w.roads[r], c)
        c.path!!.add(x0 + ux * (t - 9f) + uy * q, y0 + uy * (t - 9f) - ux * q, v); c.path!!.add(x0 + ux * t + uy * q, y0 + uy * t - ux * q, v); extend(c); pose(c) }
    /** Lets go of every crossing it holds. */
    fun free(c: SCar) { val p = c.path ?: return; for (e in 0 until p.en) (p.er[e] as? SNode)?.leave(c) }

    private fun extend(c: SCar) { val g = net ?: return; val p = c.path ?: return; if (c.line != null) return; val d0 = p.cut(c.s); if (d0 > 0f) { c.s -= d0; c.pi = 0; c.sideEnd -= d0 }
        val n0 = p.n; var guard = 0; while (!c.end && p.end - c.s < 62f && guard++ < 40) { val r = c.road; val i = c.seg; val dir = c.dir; val rp = g.w.roads[r].p; val a = if (dir > 0) i else i + 1; val vi = if (dir > 0) i + 1 else i; val vx = rp[vi * 2]; val vy = rp[vi * 2 + 1]; val l0 = hypot(vx - rp[a * 2], vy - rp[a * 2 + 1]).coerceAtLeast(.01f); val ux = (vx - rp[a * 2]) / l0; val uy = (vy - rp[a * 2 + 1]) / l0; val la = c.lane; val v = pace(g.w.roads[r], c); val px = p.x[p.n - 1]; val py = p.y[p.n - 1]; val s0 = p.end
            for (m in g.marks) if (m.road == r && m.seg == i) { val sm = s0 + (m.x - px) * ux + (m.y - py) * uy; if (sm > s0 - 1f) p.event(m.kind, sm - (if (m.kind == 1) 2.4f else 3f), sm + 2f, ux, uy, 0, m, m.w) }
            if (c.type == StreetShapes.BUS || c.type == StreetShapes.MINIBUS) for (q in g.w.stops) { val t = (q.x - rp[a * 2]) * ux + (q.y - rp[a * 2 + 1]) * uy; val o = (q.x - vx) * uy - (q.y - vy) * ux; val w = g.w.roads[r].w; if (t > 0 && t <= l0 && o > .5f && o < w / 2 + 3.5f) { val sm = s0 + (q.x - px) * ux + (q.y - py) * uy; if (sm > c.s + 8f) p.event(3, sm + .8f, sm + 1.5f, ux, uy, 0, q, w) } }
            val k = next(c, r, i, dir); if (k < 0) { p.add(vx + uy * la, vy - ux * la, v); c.end = true; break }
            val q = cr[k]; val j = ci[k]; val d = cd[k]; val qp = g.w.roads[q].p; val a2 = if (d > 0) j else j + 1; val b2 = if (d > 0) j + 1 else j; val l1 = hypot(qp[b2 * 2] - qp[a2 * 2], qp[b2 * 2 + 1] - qp[a2 * 2 + 1]).coerceAtLeast(.01f); val wx = (qp[b2 * 2] - qp[a2 * 2]) / l1; val wy = (qp[b2 * 2 + 1] - qp[a2 * 2 + 1]) / l1; val lb = g.lane(q, d, c.type); val sn = ux * wy - uy * wx; val cs = ux * wx + uy * wy; val v2 = pace(g.w.roads[q], c)
            // the corner of the two lanes, then a bend through it
            var kx: Float; var ky: Float; if (abs(sn) > .12f) { val f = (la * cs - lb) / sn; kx = vx + uy * la + ux * f; ky = vy - ux * la + uy * f } else { val m = (la + lb) / 2; kx = vx + uy * m; ky = vy - ux * m }
            val th = abs(atan2(sn, cs)); val rad = if (big(c.type)) 11f else if (th > 1f) 6f else 14f; val back = (kx - px) * ux + (ky - py) * uy; val on = (qp[b2 * 2] - kx) * wx + (qp[b2 * 2 + 1] - ky) * wy; var dd = if (abs(la - lb) > .1f && th < .5f) 7f else rad * tan(min(th, 2.6f) / 2); dd = min(dd, min(back * .92f, on * .5f)).coerceAtLeast(.05f)
            if (th > .05f || abs(la - lb) > .1f) { val sx = kx - ux * dd; val sy = ky - uy * dd; val ex = kx + wx * dd; val ey = ky + wy * dd; val rr = dd / tan(max(th, .02f) / 2); val vb = sqrt(2.3f * max(1.2f, rr * .85f)).coerceIn(2.2f, max(v, v2)); if ((sx - px) * ux + (sy - py) * uy > .1f) p.add(sx, sy, min(v, if (th > .3f) vb else v)); val ns = max(2, min(14, (th * 7f).toInt() + (dd / 1.4f).toInt())); for (e in 1..ns) { val t = e / ns.toFloat(); val m = 1 - t; p.add(sx * m * m + kx * 2 * m * t + ex * t * t, sy * m * m + ky * 2 * m * t + ey * t * t, if (th > .3f) vb else min(v, v2)) } } else p.add(kx, ky, min(v, v2))
            val nd = g.at[r][vi]; if (nd != null && nd.arms > 2) { val sm = s0 + max(0f, (kx - px) * ux + (ky - py) * uy); val cl = nd.wide / 2 + 1.6f; p.event(0, sm - cl, p.end + .5f * cl, ux, uy, if (th < .42f) 0 else if (sn < 0) 1 else -1, nd, g.w.roads[r].rank.toFloat()) }
            c.road = q; c.seg = j; c.dir = d; c.lane = lb }
        // corners that follow one another closely are one tight bend
        for (k in max(2, n0 - 1) until p.n) { var j = k - 1; while (j > 1 && p.s[k] - p.s[j] < 3.5f) j--; val ax = p.x[k] - p.x[k - 1]; val ay = p.y[k] - p.y[k - 1]; val bx = p.x[j] - p.x[j - 1]; val by = p.y[j] - p.y[j - 1]; val a = abs(atan2(ax * by - ay * bx, ax * bx + ay * by)); if (a > .3f) { val q = sqrt(2.3f * max(3.5f, p.s[k] - p.s[j]) / a).coerceAtLeast(1.9f); for (e in j..k) p.v[e] = min(p.v[e], q) } } }

    /** The place [s] metres along the way, moved right by [off]: into o as x, y and the way it goes. */
    fun spot(p: SPath, s: Float, from: Int, off: Float, o: FloatArray): Int { val i = p.find(s, from); val l = (p.s[i + 1] - p.s[i]).coerceAtLeast(.001f); val t = (s - p.s[i]) / l; val ux = (p.x[i + 1] - p.x[i]) / l; val uy = (p.y[i + 1] - p.y[i]) / l; o[0] = p.x[i] + (p.x[i + 1] - p.x[i]) * t + uy * off; o[1] = p.y[i] + (p.y[i + 1] - p.y[i]) * t - ux * off; o[2] = ux; o[3] = uy; return i }
    /** Both axles stand on the way, so a car always looks along its lane. */
    fun pose(c: SCar, gone: Float = 99f) { val p = c.path ?: return; if (p.n < 2) return; val a = StreetVehicles.FRONT[c.type]; val b = StreetVehicles.REAR[c.type]; val off = c.dodge; c.pi = spot(p, c.s, c.pi, off, o); spot(p, c.s + b, c.pi, off - c.slide * a, o); val rx = o[0]; val ry = o[1]; spot(p, c.s + a, c.pi, off + c.slide * a, o); val dx = o[0] - rx; val dy = o[1] - ry; val l = hypot(dx, dy).coerceAtLeast(.01f); val t = -b / (a - b); c.nx = rx + dx * t + c.offX; c.ny = ry + dy * t + c.offY; val to = StreetShapes.turn(c.head, Math.toDegrees(atan2(dx, dy).toDouble()).toFloat()); val lim = gone * 24f; c.nh = c.head + (if (gone > 9f) to else to.coerceIn(-lim, lim)); val st = Math.toDegrees(atan2(o[2], o[3]).toDouble()).toFloat(); c.steer = (StreetShapes.turn(c.nh, st) * .02f).coerceIn(-.6f, .6f) }
    private fun settle(c: SCar) { c.x = c.nx; c.y = c.ny; c.head = c.nh }

    // ------------------------------------------------------------ one step

    /** Whether a round body stands in the box of [q]. */
    private fun inBox(q: SCar, x: Float, y: Float, r: Float): Boolean { val dx = x - q.x; val dy = y - q.y; val rr = q.hl + r; if (dx * dx + dy * dy > rr * rr + q.hw * q.hw + 4f) return false; val u = abs(dx * q.sn + dy * q.cs) - q.hl; val v = abs(dx * q.cs - dy * q.sn) - q.hw; if (u > r || v > r) return false; return u <= 0f || v <= 0f || u * u + v * v < r * r }
    private fun gather(c: SCar, far: Float) { nn = 0; mn = 0; for (i in cars.indices) { val q = cars[i]; if (q === c || nn >= near.size || abs(q.level - c.level) > 2.2f) continue; val dx = q.x - c.x; val dy = q.y - c.y; val r = far + q.hl; if (dx * dx + dy * dy < r * r) near[nn++] = q }; for (i in life.men.indices) { val m = life.men[i]; if (mn >= men.size || c.level > 2.2f) break; val dx = m.x - c.x; val dy = m.y - c.y; if (dx * dx + dy * dy < far * far) men[mn++] = m } }
    /** How far the way is free, looked at with the car's own width; [hit] is who stands in it (null for people). */
    private fun gap(c: SCar, far: Float, off: Float, still: Boolean = false): Float { hit = null; val p = c.path!!; val r = c.hw + .07f - min(.22f, c.jam * .03f); var d = .1f; var i = c.pi; val s0 = c.s + c.hl; val last = p.end - s0; while (d < far && d < last) { i = spot(p, s0 + d, i, off, o); val x = o[0] + c.offX; val y = o[1] + c.offY
            for (k in 0 until nn) { val q = near[k]!!; if (still && !q.parked && q.v > .3f && q.sn * o[2] + q.cs * o[3] > 0) continue; if (c.squeeze > 0f && q !== life.drive && (q.parked || q.v < .3f)) continue; if (inBox(q, x, y, r)) { hit = q; return max(0f, d) } }
            for (k in 0 until mn) { val m = men[k]!!; val dx = m.x - x; val dy = m.y - y; val pr = if (c.squeeze > 0f) r * .6f + .2f else r + .32f; if (dx * dx + dy * dy < pr * pr) return max(0f, d) }
            if (!life.inside && life.drive == null && life.ride == null) { val dx = life.px - x; val dy = life.py - y; if (dx * dx + dy * dy < (r + .4f) * (r + .4f)) return max(0f, d) }
            d += 1.1f }; return far }
    private fun stopIn(d: Float, b: Float) = if (d <= .15f) 0f else sqrt(2 * b * (d - .1f)) * .94f

    fun step(c: SCar, dt: Float) { val g = net ?: return; val p = c.path; if (p == null || p.n < 2) { if (life.hidden(c.x, c.y)) place(c); return }; extend(c); val b = if (big(c.type)) 2f else 2.8f; val far = c.v * c.v / (2 * b) + 9f; val front = c.s + c.hl
        // what the road itself allows
        var ok = p.v[c.pi]; var i = c.pi + 1; while (i < p.n && p.s[i] - c.s < far + 8f) { val d = p.s[i] - c.s - c.hl * .5f; if (p.v[i] < ok) ok = min(ok, sqrt(p.v[i] * p.v[i] + 2 * b * max(0f, d))); i++ }
        if (c.end) ok = min(ok, stopIn(p.end - front - .5f, b)); c.blink = 0; var wait = false
        var e = 0; while (e < p.en) { if (c.s - c.hl > p.eo[e]) { (p.er[e] as? SNode)?.leave(c); if (c.line == null) { p.drop(e); continue } else { e++; continue } }; val d = p.es[e] - front; if (d > far + 26f) break
            when (p.ek[e]) {
                0 -> { val n = p.er[e] as SNode; if (p.turn[e] != 0 && d < 24f) c.blink = p.turn[e]
                    if (d > -1.2f && d < far + 3f && !n.has(c)) { val sg = n.signal; val st = sg?.state(p.ex[e], p.ey[e], time) ?: 0; if (st == 2 || st == 1 && d > c.v * c.v / 9f || !(c.line != null && c.stuck > 10f) && (!yields(c, n, p, e, d) || !n.take(c, p.ex[e], p.ey[e], p.turn[e] == 0))) { ok = min(ok, stopIn(d, b * 1.4f)); if (d < 4f) wait = true; why?.invoke(c, "node ${n.x.toInt()},${n.y.toInt()} held ${n.held.filterNotNull().map { "t${it.type}@${it.x.toInt()},${it.y.toInt()}" }}") } }
                    // green again, but the light has changed while it still stood before the line
                    else if (d > .3f && n.has(c) && c.v < 1f && (n.signal?.state(p.ex[e], p.ey[e], time) ?: 0) == 2) n.leave(c) }
                1 -> if (d > -.6f && d < far + 2f && crossed(p.er[e] as SMark) && !(c.line != null && c.stuck > 9f)) { ok = min(ok, stopIn(d, b * 1.6f)); wait = true }
                2 -> { val m = p.er[e] as SMark; val st = m.signal!!.state(p.ex[e], p.ey[e], time); if (d > -.6f && d < far + 2f && (st == 2 || st == 1 && d > c.v * c.v / 9f)) { ok = min(ok, stopIn(d, b * 1.4f)); wait = true } }
                3 -> if (d < far + 12f && d > -6f && c.done != p.er[e]) { val q = p.er[e]; if (d < 26f) { c.blink = 1; c.side = max(0f, p.ew[e] / 2 - c.hw - .4f - c.lane).coerceAtMost(2.2f); c.sideEnd = p.es[e] + c.hl + 4f }; ok = min(ok, stopIn(d, b * .8f)); if (abs(d) < 1.1f && c.v < .12f) { ok = 0f; wait = true; if (c.busy && c.extra < 9f && c.dwell > 3f) c.extra += dt else c.dwell += dt; val long = if (life.ride?.car === c) 7f else if (hypot(life.px - c.x, life.py - c.y) < 11f) 14f else 8f; c.open = c.dwell < long - 1.6f; if (c.dwell > long && c.door < .05f) { c.done = q; c.dwell = 0f; c.extra = 0f; c.stops++ } } } }
            e++ }
        if (c.hold > 0f) { c.hold -= dt; ok = min(ok, stopIn(c.holdAt - c.s, 3.2f)); wait = true; if (c.v < .15f) { c.open = c.hold > 1.4f; c.blink = 1 } } else if (c.dwell == 0f) c.open = false
        if (c.door > .02f) ok = 0f
        // who is in the way
        gather(c, far + c.hl + 6f); val space = gap(c, far + 4f, c.dodge); val q = hit; if (space < far + 4f) { why?.invoke(c, "gap $space behind ${q?.let { "t${it.type}@${it.x.toInt()},${it.y.toInt()}${if (it.parked) "p" else ""}" }}"); if (q != null) { val to = q.sn * c.sn + q.cs * c.cs; val vl = if (q.path != null || q === life.drive) max(0f, q.v * to) else 0f; val room = if (q.parked || q === life.drive && vl < .3f) 4.2f else 1.7f; ok = min(ok, if (space <= room) min(vl * .9f, max(0f, space - .7f)) else sqrt(vl * vl + 2 * b * (space - room))); if (vl < .2f && (q.parked || q.path == null) && space < 16f && !c.end) round(c, q) } else ok = min(ok, stopIn(space - .8f, b * 1.8f)) }
        // a bus or a truck with no way round (parked cars on a narrow street, two nose to nose) edges past after a while instead of standing for ever
        if (c.squeeze > 0f) c.squeeze -= dt else if (big(c.type) && c.jam > 6f && (q == null || q !== life.drive)) c.squeeze = 5f
        // back into its own lane once by
        if (c.side != 0f && c.s > c.sideEnd && gap(c, 14f, 0f, true) >= min(14f, p.end - c.s - c.hl)) c.side = 0f
        if (life.ride?.car === c && life.edge()) ok = 0f
        val was = c.v; c.v += (ok - c.v).coerceIn(-(if (ok <= 0f && c.v < 3f) 6f else 9f) * dt, (if (big(c.type)) 1.25f else 2.4f) * dt); if (c.v < 0f) c.v = 0f; val acc = (c.v - was) / dt; c.brake = acc < -.5f || c.v < .2f; c.pitch += ((-acc * .006f).coerceIn(-.02f, .025f) - c.pitch) * min(1f, dt * 5f); c.door += ((if (c.open) 1f else 0f) - c.door).coerceIn(-dt * .9f, dt * .9f)
        if (c.v < .15f) { c.stuck += dt; if (!wait) c.jam += dt } else { c.stuck = 0f; c.jam = 0f }
        if (c.line == null && c !== life.ride?.car && (c.jam > 9f || c.end && c.v < .2f || hypot(c.x - life.px, c.y - life.py) > 235f) && life.hidden(c.x, c.y)) { place(c); return }
        advance(c, dt) }
    /** The step itself; one that would put it into another is not taken. */
    private fun advance(c: SCar, dt: Float) { val s0 = c.s; val d0 = c.dodge; val dv = c.v * dt; val want = (c.side - c.dodge).coerceIn(-dv * .32f, dv * .32f); val sl = if (dv > 1e-5f) want / dv else 0f; c.slide += (sl - c.slide) * min(1f, dv * .55f); if (dv <= 0f) return; c.dodge += want; c.s += dv; if (c.offX != 0f || c.offY != 0f) { val f = 1 - min(1f, dt * .9f); c.offX *= f; c.offY *= f; if (abs(c.offX) + abs(c.offY) < .01f) { c.offX = 0f; c.offY = 0f } }; val oh = c.head; pose(c, dv)
        val less = min(.3f, .04f + c.stuck * .03f); for (k in 0 until nn) { val q = near[k]!!; if ((q.x - c.x) * c.sn + (q.y - c.y) * c.cs < -c.hl * .4f) continue; if (c.squeeze > 0f && q !== life.drive && (q.parked || q.v < .3f)) continue; if (life.over(q, c.nx, c.ny, c.nh, c.hl - less, c.hw - less) && !life.over(q, c.x, c.y, c.head, c.hl - less, c.hw - less)) { c.v = 0f; c.s = s0; c.dodge = d0; return } }
        settle(c); c.level = net!!.w.decks.rise(c.x, c.y, c.sn, c.cs); c.spin += dv; val w = StreetShapes.turn(oh, c.head) / dt * .01745f; c.roll += ((w * c.v * .012f).coerceIn(-.05f, .05f) - c.roll) * min(1f, dt * 4f) }
    /** Someone who drives on a greater road and is nearly there goes first. */
    private fun yields(c: SCar, n: SNode, p: SPath, e: Int, d: Float): Boolean { if (n.signal != null || c.stuck > 7f || d > 6f && c.v > 5f) return true; val rank = p.ew[e]; for (q in cars) { if (q === c || q.path == null || q.v < 2f) continue; val dx = n.x - q.x; val dy = n.y - q.y; val l = dx * dx + dy * dy; if (l > 22f * 22f || dx * q.sn + dy * q.cs < 0f) continue; val qp = q.path!!; for (k in 0 until qp.en) if (qp.er[k] === n && qp.ew[k] > rank + .5f) return false }; return true }
    /** Someone on the zebra, or about to step on it. */
    private fun crossed(m: SMark): Boolean { fun on(x: Float, y: Float, near: Float): Boolean { val dx = x - m.x; val dy = y - m.y; return abs(dx * m.ux + dy * m.uy) < 2.3f && abs(dx * m.uy - dy * m.ux) < m.w / 2 + near }
        if (!life.inside && life.drive == null && life.ride == null && on(life.px, life.py, .9f)) return true; for (q in life.men) if (!q.seated && on(q.x, q.y, if (q.cross != null) .8f else -.25f)) return true; return false }
    /** Goes round what stands in the way, when there is room beside it. */
    private fun round(c: SCar, q: SCar) { val r = net!!.w.roads.getOrNull(c.road) ?: return; val w = r.w / 2 + .1f; val p = c.path!!; val end = ((q.x - c.x) * c.sn + (q.y - c.y) * c.cs) + q.hl + c.hl + 2.5f; for (k in 0 until 10) { val a = 1.0f + (k / 2) * .5f; val off = c.dodge + (if (k % 2 == 0) -a else a); if (abs(c.lane + off) + c.hw > w && r.rank > 2 || abs(off) > 4.2f || abs(c.lane + off) + c.hw > w + .5f) continue; val far = min(end + 4f, p.end - c.s - c.hl - .2f); if (free(c, 3.2f, far, off)) { c.side = off; c.sideEnd = c.s + end + 1f; return } } }
    private fun free(c: SCar, from: Float, to: Float, off: Float): Boolean { val p = c.path!!; var d = from; var i = c.pi; val r = c.hw + .12f; while (d < to) { i = spot(p, c.s + c.hl + d, i, off, o); for (k in 0 until nn) if (inBox(near[k]!!, o[0], o[1], r)) return false; d += .9f }; return true }

    // ------------------------------------------------------------ coming and going

    /** Sets a car down somewhere on the roads, where the player does not see it appear. */
    fun place(c: SCar, first: Boolean = false): Boolean { val g = net ?: return false; val l = g.drive; if (l.isEmpty()) return false; free(c); val rs = g.w.roads
        for (k in 0 until 44) { val r = l[rnd.nextInt(l.size)]; val q = rs[r]; val i = rnd.nextInt(q.p.size / 2 - 1); if (c.tag == "coach" && (q.walk || q.rank < 4) || big(c.type) && q.rank < 3 || c.type == StreetShapes.TRACTOR && q.rank > 3 && k < 20) continue; val x0 = q.p[i * 2]; val y0 = q.p[i * 2 + 1]; val dx = q.p[i * 2 + 2] - x0; val dy = q.p[i * 2 + 3] - y0; val m = hypot(dx, dy); if (m < 4f) continue; var t = 1f + rnd.nextFloat() * (m - 2f); val dir = if (g.oneWay(r) || rnd.nextBoolean()) 1 else -1; val x = x0 + dx * t / m; val y = y0 + dy * t / m; val far = hypot(x - life.px, y - life.py)
            if (far > 200f || hypot(x - g.w.cx, y - g.w.cy) > 240f || if (first) far < 9f else !life.hidden(x, y)) continue; if (dir < 0) t = m - t; if (g.blind(r, if (dir > 0) i + 1 else i, dir)) continue; val la = g.lane(r, dir, c.type); val ux = dx / m * dir; val uy = dy / m * dir; val fx = x + uy * la; val fy = y - ux * la; val h = Math.toDegrees(atan2(ux, uy).toDouble()).toFloat()
            var bad = false; for (o in cars) if (o !== c && hypot(o.x - fx, o.y - fy) < o.hl + c.hl + 3f && life.over(o, fx, fy, h, c.hl + 1.5f, c.hw + .05f)) { bad = true; break }; if (bad || nodeNear(g, fx, fy, c.hl)) continue
            c.v = 0f; c.stuck = 0f; c.jam = 0f; c.dwell = 0f; c.door = 0f; c.open = false; c.done = null; c.line = null; c.offX = 0f; c.offY = 0f; c.slide = 0f; c.hold = 0f; start(c, r, i, dir, t); settle(c); c.v = if (first) 0f else c.path!!.v[0] * .6f; return true }
        return false }
    private fun nodeNear(g: SNet, x: Float, y: Float, hl: Float): Boolean { for (n in g.nodes) if (n.arms > 2 && abs(n.x - x) < 14f && abs(n.y - y) < 14f && hypot(n.x - x, n.y - y) < n.wide / 2 + hl + 1f) return true; return false }
    /** A new piece of town: every car goes on along its way, whose end is found again in the new net. */
    fun adopt(g: SNet) { net = g; for (c in cars) { val p = c.path ?: continue; if (c.line != null) { val d = c.done as? SStop; bind(c, c.line!!, null); c.path?.let { q -> if (d != null) for (e in 0 until q.en) { val z = q.er[e] as? SStop ?: continue; if (hypot(z.x - d.x, z.y - d.y) < 4f) c.done = z } }; continue }
            var e = 0; while (e < p.en) { val r = p.er[e]; if (r is SNode) { val n = g.node(r.x, r.y); if (n == null || n.arms < 3) { p.drop(e); continue }; if (r.has(c)) n.take(c, p.ex[e], p.ey[e], p.turn[e] == 0); p.er[e] = n } else if (r is SMark) { val m = g.marks.firstOrNull { it.kind == r.kind && hypot(it.x - r.x, it.y - r.y) < 2f }; if (m == null) { p.drop(e); continue }; p.er[e] = m }; e++ }
            val x = p.x[p.n - 1]; val y = p.y[p.n - 1]; val l = hypot(x - p.x[p.n - 2], y - p.y[p.n - 2]).coerceAtLeast(.01f); val ux = (x - p.x[p.n - 2]) / l; val uy = (y - p.y[p.n - 2]) / l; var bd = 6f; var br = -1; var bi = 0; var bs = 1
            for (r in g.drive) { val q = g.w.roads[r].p; for (i in 0 until q.size / 2 - 1) { val dx = q[i * 2 + 2] - q[i * 2]; val dy = q[i * 2 + 3] - q[i * 2 + 1]; val m = hypot(dx, dy); if (m < .1f) continue; val on = (dx * ux + dy * uy) / m; if (abs(on) < .85f) continue; val s = if (on > 0) 1 else -1; if (s < 0 && g.oneWay(r)) continue; val la = g.lane(r, s, c.type) * s; val t = ((x - q[i * 2]) * dx + (y - q[i * 2 + 1]) * dy) / m; if (t < -1f || t > m + 1f) continue; val o = abs(((x - q[i * 2]) * dy - (y - q[i * 2 + 1]) * dx) / m - la); if (o < bd) { bd = o; br = r; bi = i; bs = s } } }
            if (br >= 0) { c.road = br; c.seg = bi; c.dir = bs; c.lane = g.lane(br, bs, c.type); c.end = false } else { c.road = min(c.road, g.w.roads.size - 1); c.end = true } } }

    // ------------------------------------------------------------ the lines of the buses

    /** The way of a line laid onto the streets that are there: its own points where no street is known, else the right lane of the street under it. */
    private fun way(l: SLine): SPath? { val g = net ?: return null; l.path?.let { if (l.of === g) return it }; val rs = g.w.roads; val xs = ArrayList<Float>(); val ys = ArrayList<Float>(); val lanes = ArrayList<Float>(); var was = -1
        for (i in 0 until l.p.size / 2 - 1) { val x0 = l.p[i * 2]; val y0 = l.p[i * 2 + 1]; val dx = l.p[i * 2 + 2] - x0; val dy = l.p[i * 2 + 3] - y0; val m = hypot(dx, dy); if (m < .3f) continue; val ux = dx / m; val uy = dy / m; val n = max(1, (m / 4f).toInt()); for (k in 0 until n) { val x = x0 + dx * k / n; val y = y0 + dy * k / n; var bd = 13f; var br = -1; var bx = x; var by = y; var bl = 0f
                if (hypot(x - g.w.cx, y - g.w.cy) < 330f) for (r in g.drive) { val q = rs[r]; if (q.rank < 2) continue; for (j in 0 until q.p.size / 2 - 1) { val ax = q.p[j * 2]; val ay = q.p[j * 2 + 1]; val ex = q.p[j * 2 + 2] - ax; val ey = q.p[j * 2 + 3] - ay; val w = hypot(ex, ey); if (w < .1f) continue; val on = (ex * ux + ey * uy) / w; if (abs(on) < .8f || on < 0 && q.oneway) continue; val t = (((x - ax) * ex + (y - ay) * ey) / w).coerceIn(0f, w); val px = ax + ex * t / w; val py = ay + ey * t / w; val d = hypot(px - x, py - y) + (if (r == was) -4f else 0f) + (if (q.rank == 2) 2f else 0f); if (d < bd) { bd = d; br = r; val s = if (on > 0) 1f else -1f; bl = g.lane(r, s.toInt(), StreetShapes.BUS); bx = px + ey / w * s * bl; by = py - ex / w * s * bl } } }
                was = br; val z = xs.size; if (z > 0 && (bx - xs[z - 1]) * ux + (by - ys[z - 1]) * uy < .8f) continue; xs += bx; ys += by; lanes += bl } }
        if (xs.size < 3) return null; val n = xs.size; var x = xs.toFloatArray(); var y = ys.toFloatArray(); for (pass in 0 until 4) { val a = x.copyOf(); val b = y.copyOf(); for (i in 1 until n - 1) { a[i] = x[i] * .5f + (x[i - 1] + x[i + 1]) * .25f; b[i] = y[i] * .5f + (y[i - 1] + y[i + 1]) * .25f }; x = a; y = b }
        // half way points, bent, so that the long bus turns evenly
        val p = SPath(); for (i in 0 until n) { val a = max(0, i - 1); val c = min(n - 1, i + 1); val t = abs(StreetShapes.turn(Math.toDegrees(atan2(x[i] - x[a], y[i] - y[a]).toDouble()).toFloat(), Math.toDegrees(atan2(x[c] - x[i], y[c] - y[i]).toDouble()).toFloat())); val v = if (i == 0 || i == n - 1) 9f else sqrt(2f * 4f / (t * .01745f).coerceAtLeast(.02f)).coerceIn(2.6f, 11f); p.add(x[i], y[i], v); if (i < n - 1 && i > 0) { val b = min(n - 1, i + 2); p.add((x[i] + x[i + 1]) * .5625f - (x[a] + x[b]) * .0625f, (y[i] + y[i + 1]) * .5625f - (y[a] + y[b]) * .0625f, v) } }
        for (nd in g.nodes) if (nd.arms > 2) { val s = along(p, nd.x, nd.y, nd.wide / 2); if (s >= 0f) { val cl = nd.wide / 2 + 1.6f; spot(p, s - cl - 2f, 0, 0f, o); val ux = o[2]; val uy = o[3]; spot(p, s + cl + 2f, 0, 0f, o); val sn = ux * o[3] - uy * o[2]; p.event(0, s - cl, s + cl * 1.5f, ux, uy, if (abs(sn) < .4f) 0 else if (sn < 0) 1 else -1, nd, 4f) } }
        for (m in g.marks) { val s = along(p, m.x, m.y, m.w / 2); if (s >= 0f) { spot(p, s, 0, 0f, o); p.event(m.kind, s - 2.6f, s + 2f, o[2], o[3], 0, m, m.w) } }
        for (i in 0 until l.stops.size / 2) { val sx = l.stops[i * 2]; val sy = l.stops[i * 2 + 1]; val q = g.w.stops.filter { hypot(it.x - sx, it.y - sy) < 30f }.minByOrNull { hypot(it.x - sx, it.y - sy) }; val s = along(p, q?.x ?: sx, q?.y ?: sy, 16f); if (s >= 0f) { spot(p, s, 0, 0f, o); var w = 8f; for (r in g.drive) if (StreetShapes.near(rs[r].p, o[0], o[1]) < rs[r].w / 2) { w = rs[r].w; break }; p.event(3, s + .8f, s + 1.5f, o[2], o[3], 0, SStop(q?.x ?: sx, q?.y ?: sy, l.names.getOrElse(i) { q?.name ?: "" }, 0f, 0f), w) } }
        l.path = p; l.of = g; return p }
    /** Where on the way it is nearest to a place, or -1 when it stays farther than [r]. */
    fun along(p: SPath, x: Float, y: Float, r: Float, from: Float = -1f, to: Float = 1e9f): Float { var bd = r; var bs = -1f; for (i in 0 until p.n - 1) { if (p.s[i + 1] < from || p.s[i] > to) continue; val dx = p.x[i + 1] - p.x[i]; val dy = p.y[i + 1] - p.y[i]; val l = p.s[i + 1] - p.s[i]; val t = (((x - p.x[i]) * dx + (y - p.y[i]) * dy) / l / l).coerceIn(0f, 1f); val d = hypot(x - p.x[i] - dx * t, y - p.y[i] - dy * t); if (d < bd) { bd = d; bs = p.s[i] + l * t } }; return bs }
    /** Puts a bus on its line, near where it stands (or at [s]); what is left between the two is worn off while it drives. */
    private fun bind(c: SCar, l: SLine, s: Float?): Boolean { val p = way(l) ?: return false; free(c); val q = s ?: along(p, c.x - c.offX, c.y - c.offY, 60f); if (q < 0f) { c.end = true; return false }; c.line = l; c.path = p; c.s = q.coerceIn(8f, p.end - 8f); c.pi = 0; c.end = false; c.lane = net!!.lane(net!!.drive.firstOrNull { StreetShapes.near(net!!.w.roads[it].p, c.x, c.y) < 6f } ?: net!!.drive.firstOrNull() ?: 0, 1, StreetShapes.BUS); c.road = 0; c.offX = 0f; c.offY = 0f; val x = c.x; val y = c.y; pose(c); if (s == null) { c.offX = x - c.nx; c.offY = y - c.ny; pose(c) }; settle(c); return true }
    /** What was last heard of the real buses: new ones come in where they are, the others hurry or wait a little until they are there too. */
    fun live(l: List<SLive>) { for (b in l) { val line = lines.firstOrNull { it.id == b.line } ?: continue; val p = way(line) ?: continue; val c = cars.firstOrNull { it.tag == "live" && it.plate == b.id }; val s = along(p, b.x, b.y, 45f); if (s < 0f) continue
            if (c == null) { val g = net!!; if (hypot(b.x - g.w.cx, b.y - g.w.cy) > 420f || cars.count { it.type == StreetShapes.BUS && !it.parked } > 9) continue; val n = SCar(StreetShapes.BUS, 0x2C6FB5, b.x, b.y, 0f); n.tag = "live"; n.plate = b.id; n.top = 12f; n.board = line.board; life.dress(n); if (bind(n, line, s) && cars.none { it !== n && life.over(it, n.x, n.y, n.head, n.hl, n.hw) }) { cars += n; n.goal = s } else free(n) } else if (life.ride?.car === c && c.line !== line) { /* someone sits in it: it stays on the way it is on */ } else { /* the same place told again is no news: the bus drives on by itself */ if (abs(s - c.goal) > 5f || c.line !== line) { c.goal = s; c.heard = 0f }; if (c.line !== line) bind(c, line, null); if (abs(s - c.s) > 260f && life.ride?.car !== c && life.hidden(c.x, c.y)) { free(c); bind(c, line, s) } } }
        cars.removeAll { c -> c.tag == "live" && l.none { it.id == c.plate } && life.ride?.car !== c && (life.hidden(c.x, c.y)).also { if (it) free(c) } } }
    /** A line's bus keeps about where the real one is; at the end of its way it goes back to the start. */
    fun keep(c: SCar, dt: Float) { val l = c.line ?: return; val p = c.path ?: return; if (l.of !== net) return; c.heard += dt; if (c.tag == "live") { /* where the real one should be by now: at a bus's pace since it was heard of, then slowly on to its next stop. Behind it the bus hurries, before it it takes its time; it never jumps and never just waits */ val to = c.goal + min(c.heard, 40f) * 5.5f + (c.heard - 40f).coerceIn(0f, 600f) * 2.6f; val want = (7f + (to - c.s) * .07f).coerceIn(2.8f, 14f); c.top += (want - c.top).coerceIn(-1.5f * dt, 1.5f * dt) }
        // the end of the line with someone in it: it stands a while with its doors open and goes back the other way
        if (life.ride?.car === c && p.end - c.s < c.hl + 14f && c.v < .3f && c.stuck > 8f) { val o1 = lines.firstOrNull { it !== l && it.id.substringBefore('|') == l.id.substringBefore('|') }; if (o1 != null) { c.goal = -1f; if (bind(c, o1, null)) { c.goal = c.s; c.heard = 0f; c.done = null } } }
        if (p.end - c.s < c.hl + 14f || c.goal < 0f && c.jam > 12f) { if (life.ride?.car !== c && life.hidden(c.x, c.y)) { free(c); c.done = null; val d = 12f + rnd.nextFloat() * (p.end - 30f).coerceAtLeast(1f); spot(p, d, 0, 0f, o); if (life.hidden(o[0], o[1]) && cars.none { it !== c && hypot(it.x - o[0], it.y - o[1]) < 16f }) bind(c, l, d) } } }
    /** A bus of the game's own on one of the lines near by, when no real one is heard of. */
    fun spawn(l: SLine, first: Boolean): Boolean { val p = way(l) ?: return false; val g = net!!; for (k in 0 until 12) { val s = 14f + rnd.nextFloat() * (p.end - 28f).coerceAtLeast(1f); spot(p, s, 0, 0f, o); val d = hypot(o[0] - g.w.cx, o[1] - g.w.cy); if (d > 190f || !first && !life.hidden(o[0], o[1])) continue; val c = SCar(StreetShapes.BUS, 0xE8E9E6, o[0], o[1], 0f); c.tag = "line"; c.top = 10f; c.board = l.board; c.goal = -1f; life.dress(c); if (bind(c, l, s) && cars.none { life.over(it, c.x, c.y, c.head, c.hl + 1f, c.hw) }) { cars += c; return true }; free(c) }; return false }
}
