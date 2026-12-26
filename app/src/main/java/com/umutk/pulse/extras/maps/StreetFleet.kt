package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A vehicle of a line as it stands in the town now: a train car by car along its bend, a boat in one piece. */
internal class SCraft(val run: SRun) {
    val way = run.way; val kind = way.kind; val sea = way.sea; val form = StreetHulls.form(kind); val deck = if (sea) StreetHulls.boat(kind).deck else StreetHulls.train(kind)
    val half = deck.half; val hw = deck.hw; val cars = if (sea) 1 else form.cars
    var x = 0f; var y = 0f; var head = 0f; /** Each car: x, y, the way it looks. */ val at = FloatArray(cars * 3); /** All of it is under the ground. */ var sunk = false; var berth: SBerth? = null; var hidden = false; var live = 0
    /** The height under it where the player's own net of heights does not reach, and when it was last asked. */
    @Volatile var low = Float.NaN; var lowAt = -9f
    /** What is left of a jump (another track, a berth just found), let go of little by little. */
    var ox = 0f; var oy = 0f; var fresh = true; /** It has turned round since the last step: front is back now. */ var turned = false; var v = 0f
    /** Its doors or gangway are open, 0 to 1. */
    val open: Float get() = run.door
    fun floor() = if (sea) StreetHulls.boat(kind).floor else form.f
    /** From the vehicle's own measure to the town's: x, y and the way its car looks there. */
    fun out(lx: Float, ly: Float, o: FloatArray) { if (sea) { val s = sin(head * R); val c = cos(head * R); o[0] = x + lx * c + ly * s; o[1] = y - lx * s + ly * c; o[2] = head; return }
        val i = floor((ly + half) / form.l).toInt().coerceIn(0, cars - 1); val q = ly + half - form.l * (i + .5f); val h = at[i * 3 + 2]; val s = sin(h * R); val c = cos(h * R); o[0] = at[i * 3] + lx * c + q * s; o[1] = at[i * 3 + 1] - lx * s + q * c; o[2] = h }
    companion object { const val R = PI.toFloat() / 180f }
}

/** The player aboard: where in the vehicle's own measure, on which seat. */
internal class SAboard(val craft: SCraft, lx: Float, ly: Float) { val at = floatArrayOf(lx, ly, craft.floor()); var seat = -1; var was = craft.head; init { craft.deck.settle(at) } }

/** What a stop or an entrance offers the player who stands by it. */
internal class SOffer(val craft: SCraft, val lx: Float, val ly: Float)

/**
 * The lines' vehicles round the player, out of doors: which are near, where each stands, where boats lie, who gets on and off. All of it follows the
 * clock and a made-up timetable: these are not live positions. Nothing here draws, so it can be tried on a desk.
 */
internal class StreetFleet(val lines: SLines, val lat0: Double, val lon0: Double) {
    var clock = 0.0; val crafts = ArrayList<SCraft>(); private val known = HashMap<SRun, SCraft>(); private var age = 0; private val o = FloatArray(3); private val a = FloatArray(3); private val b = FloatArray(3)
    private val berths = HashMap<String, SBerth?>(); private var world: SWorld? = null
    /** Something about the stops has changed: what is built there is to be made again. */
    var stale = true; private var moored = 0
    /** What stands in the way of who walks: x, y, sine, cosine, half length, half width. */
    val solids = ArrayList<FloatArray>(); val built = ArrayList<FloatArray>()

    fun enter(w: SWorld) { world = w; berths.entries.removeAll { it.value == null }; for (d in lines.doors) if (!d.ready) { d.none = false }; stale = true }

    // ------------------------------------------------------------ boats at their piers
    private fun key(w: SWay, dir: Int, stop: Int): String { val end = if (stop == 0) { val d = 1 - dir; "$d|${w.dir(d).stops.size - 1}" } else "$dir|$stop"; return "${System.identityHashCode(w)}|$end" }
    fun berth(w: SWay, dir: Int, stop: Int): SBerth? = berths[key(w, dir, stop)]
    private fun meets(p: SBerth, hl: Float, hw: Float, q: SBerth, ql: Float, qw: Float): Boolean { fun far(h: Float, l: Float, w: Float, bh: Float, bl: Float, bw: Float): Boolean { val s = sin(h * R); val c = cos(h * R); val dx = p.x - q.x; val dy = p.y - q.y; val t = (bh - h) * R; val st = abs(sin(t)); val ct = abs(cos(t)); return abs(dx * s + dy * c) > l + bl * ct + bw * st || abs(dx * c - dy * s) > w + bl * st + bw * ct }; return !far(p.head, hl + 3f, hw + 1f, q.head, ql, qw) && !far(q.head, ql, qw, p.head, hl + 3f, hw + 1f) }
    private val lying = ArrayList<Triple<SBerth, Float, Float>>()
    /** Looks for a berth for one of the stops at hand; one a step, for each takes a moment. */
    private fun moor(px: Float, py: Float) { val w = world ?: return; if (w.sea0 == null) return
        for (h in lines.halts) { if (!h.way.sea || hypot(h.x - px, h.y - py) > 320f || hypot(h.x - w.cx, h.y - w.cy) > 185f) continue; val k = key(h.way, h.dir, h.stop); if (berths.containsKey(k)) continue
            // it comes in at the end of the way that leads there
            val arrive = if (h.stop == 0) 1 - h.dir else h.dir; val t = h.way.dir(arrive); val s = if (h.stop == 0) t.len else t.stops[h.stop]; t.at(max(0f, s - 60f), o); val fx = o[0]; val fy = o[1]; t.at(s, o); val from = Math.toDegrees(atan2(o[0] - fx, o[1] - fy).toDouble()).toFloat(); val d = StreetHulls.boat(h.way.kind).deck
            val first = SBerth.find(h.x, h.y, from, d.half, d.hw, w::wet); var got = first
            if (first != null) { val nx = first.x - first.lx; val ny = first.y - first.ly; val l = hypot(nx, ny).coerceAtLeast(.1f); val tx = -ny / l; val ty = nx / l; val along = d.half * 2 + 8f
                for (m in floatArrayOf(0f, 1f, -1f, 2f, -2f, 3f, -3f)) { val q = if (m == 0f) first else SBerth.find(h.x + tx * along * m, h.y + ty * along * m, from, d.half, d.hw, w::wet) ?: continue; if (hypot(q.lx - h.x, q.ly - h.y) > along * abs(m) + 60f || lying.any { meets(q, d.half, d.hw, it.first, it.second, it.third) }) continue; got = q; break } }
            berths[k] = got; if (got != null) { lying += Triple(got, d.half, d.hw); stale = true }; return } }

    // ------------------------------------------------------------ where everything is
    /** One step of the clock round the player at [px], [py]; [mine] is the vehicle they are in, kept however far it goes. */
    fun step(px: Float, py: Float, dt: Float, mine: SCraft?) { clock += dt; age++; if (lines.around(px, py)) stale = true; if (age % 4 == 0) moor(px, py); crafts.clear()
        for (w in lines.near) { val reach = if (w.sea) 2300f else 430f; for (r in w.runs2) { w.set(r, clock); if (mine?.run !== r) { w.dir(r.dir).at(r.s, o); if (hypot(o[0] - px, o[1] - py) > reach) { known.remove(r); continue } }; crafts += known.getOrPut(r) { SCraft(r) } } }
        if (mine != null && mine !in crafts) { mine.way.set(mine.run, clock); known[mine.run] = mine; crafts += mine }
        for (c in crafts) place(c, dt); if (known.size > crafts.size + 8) known.keys.retainAll(crafts.map { it.run }.toSet())
        // two at one berth: the one that lies there first is seen, the player's own above all
        for (c in crafts) c.hidden = false; for (i in crafts.indices) { val c = crafts[i]; if (!c.sea || c.hidden) continue; for (j in i + 1 until crafts.size) { val q = crafts[j]; if (!q.sea || q.hidden || abs(c.x - q.x) + abs(c.y - q.y) > 90f) continue; if (hypot(c.x - q.x, c.y - q.y) < c.hw + q.hw + 2f) { if (q === mine) { c.hidden = true; break }; q.hidden = true } } }
        var n = 0; for (c in crafts) if (c.sea && !c.hidden && c.run.stop >= 0 && c.open > .5f) n = n * 31 + System.identityHashCode(c.run); if (n != moored) { moored = n; stale = true }
        solids.clear(); solids += built; for (c in crafts) if (!c.sea && !c.sunk) for (i in 0 until c.cars) { val x = c.at[i * 3]; val y = c.at[i * 3 + 1]; if (abs(x - px) + abs(y - py) > 130f) continue; val h = c.at[i * 3 + 2] * R; solids += floatArrayOf(x, y, sin(h), cos(h), c.form.l / 2, c.hw) } }

    private fun place(c: SCraft, dt: Float) { val r = c.run; val t = r.track; val wx = c.x; val wy = c.y; val wh = c.head; c.v = r.v
        if (c.sea) sail(c, r, t) else { c.sunk = true; for (i in 0 until c.cars) { val q = r.s - c.half + c.form.l * (i + .5f); val e = c.form.l * .32f; t.at(q - e, a); t.at(q + e, b); c.at[i * 3] = (a[0] + b[0]) / 2; c.at[i * 3 + 1] = (a[1] + b[1]) / 2; c.at[i * 3 + 2] = Math.toDegrees(atan2(b[0] - a[0], b[1] - a[1]).toDouble()).toFloat(); if (!t.sunk(q)) c.sunk = false }; t.at(r.s, a); c.x = a[0]; c.y = a[1]; c.head = a[2] }
        // a jump is not shown: it is let go of slowly
        c.turned = !c.fresh && abs(StreetShapes.turn(wh, c.head)) > 100f
        if (!c.fresh) { val jx = wx - c.ox - c.x; val jy = wy - c.oy - c.y; val j = hypot(jx, jy); if (j > 1.2f + r.way.top * dt * 1.6f && j < 60f) { c.ox += jx; c.oy += jy } }; val f = exp(-dt * .9f); c.ox *= f; c.oy *= f; if (hypot(c.ox, c.oy) < .01f) { c.ox = 0f; c.oy = 0f }; c.fresh = false
        c.x += c.ox; c.y += c.oy; if (!c.sea) for (i in 0 until c.cars) { c.at[i * 3] += c.ox; c.at[i * 3 + 1] += c.oy } else { c.at[0] = c.x; c.at[1] = c.y; c.at[2] = c.head } }

    private fun sail(c: SCraft, r: SRun, t: STrack) { val last = if (r.stop >= 0) r.stop else r.next - 1; val from = berth(r.way, r.dir, last); c.berth = null
        if (r.stop >= 0) { if (from != null) { c.x = from.x; c.y = from.y; c.head = from.head; c.berth = from; return } } else { val leg = t.stops[r.next] - t.stops[last]; val reach = min(SPilot.REACH, leg * .45f); val back = r.s - t.stops[last]; val fore = t.stops[r.next] - r.s
            if (back < reach && from != null) { t.at(t.stops[last] + reach, a); SPilot.steer(from, back, true, a[0], a[1], a[2], reach, o); c.x = o[0]; c.y = o[1]; c.head = o[2]; return }
            val to = berth(r.way, r.dir, r.next); if (fore < reach && to != null) { t.at(t.stops[r.next] - reach, a); SPilot.steer(to, fore, false, a[0], a[1], a[2], reach, o); c.x = o[0]; c.y = o[1]; c.head = o[2]; return } }
        // out at sea its long hull takes the bends of the line gently
        t.at(r.s - 24f, a); t.at(r.s + 24f, b); t.at(r.s, o); c.x = o[0]; c.y = o[1]; c.head = Math.toDegrees(atan2(b[0] - a[0], b[1] - a[1]).toDouble()).toFloat() }

    // ------------------------------------------------------------ on and off
    /** The open door or gangway next to a place in the street. */
    fun offer(x: Float, y: Float): SOffer? { var best: SOffer? = null; var bd = 9e9f
        for (c in crafts) { if (c.hidden || c.sunk || c.run.stop < 0 || c.open < .45f) continue; if (c.sea) { val q = c.berth ?: continue; val d = seg(x, y, q); if (d < 3.4f && d < bd) { bd = d; best = SOffer(c, q.gx * .72f, if (q.bow) 0f else q.gy) }; continue }
            if (abs(c.x - x) + abs(c.y - y) > c.half * 2 + 20f) continue; doors(c) { lx, ly, e -> c.out(lx + e * .7f, ly, o); val d = hypot(o[0] - x, o[1] - y); if (d < 2.3f && d < bd) { bd = d; best = SOffer(c, lx * .55f, ly) } } }
        return best }
    /** How far a place is from the gangway between quay and boat. */
    private fun seg(x: Float, y: Float, q: SBerth): Float { val s = sin(q.head * R); val k = cos(q.head * R); val gx = q.x + q.gx * k + q.gy * s; val gy = q.y - q.gx * s + q.gy * k; return StreetShapes.dist(x, y, q.lx, q.ly, gx, gy) }
    private inline fun doors(c: SCraft, f: (Float, Float, Float) -> Unit) { for (e in floatArrayOf(1f, -1f)) if (c.kind == SWay.OLD) { f(e * c.hw, 3.72f, e); f(e * c.hw, -3.72f, e) } else for (i in 0 until c.cars) for (d in 0 until c.form.doors) f(e * c.hw, -c.half + c.form.l * (i + .5f) + StreetHulls.doorAt(c.form, d), e) }
    /** Where one who leaves sets foot, or null while it is under way. */
    fun leave(s: SAboard, free: (Float, Float) -> Boolean): FloatArray? { val c = s.craft; if (c.run.stop < 0 || c.open < .3f) return null
        if (c.sea) { val q = c.berth ?: return null; val nx = q.lx - q.x; val ny = q.ly - q.y; val l = hypot(nx, ny).coerceAtLeast(.1f); for (d in floatArrayOf(1.2f, 2.4f, 4f, .2f)) { val x = q.lx + nx / l * d; val y = q.ly + ny / l * d; if (free(x, y)) return floatArrayOf(x, y, Math.toDegrees(atan2(nx, ny).toDouble()).toFloat()) }; return floatArrayOf(q.lx, q.ly, Math.toDegrees(atan2(nx, ny).toDouble()).toFloat()) }
        var best: FloatArray? = null; var bd = 9e9f; doors(c) { lx, ly, e -> c.out(lx + e * .85f, ly, o); val d = hypot(lx - s.at[0], ly - s.at[1]) + (if (e < 0) 3f else 0f); if (d < bd && free(o[0], o[1])) { bd = d; best = floatArrayOf(o[0], o[1], o[2] + e * 90f) } }; return best }
    /** The stop one waits at, and what comes there next. */
    fun halt(x: Float, y: Float): SHalt? { var b: SHalt? = null; var bd = 1e9f; for (h in lines.halts) { if (h.sunk) continue; var d = hypot(h.x - x, h.y - y); if (h.way.sea) berth(h.way, h.dir, h.stop)?.let { d = min(d, hypot(it.lx - x, it.ly - y)) }; val lim = if (h.way.sea) 16f else StreetHulls.train(h.way.kind).half * .5f + 7f; if (h.stop == h.way.dir(h.dir).stops.size - 1) continue; if (d < lim && d < bd) { bd = d; b = h } }; return b }
    /** Someone waits there: the next one comes soon, as long as nobody sees it jump. */
    fun call(h: SHalt, x: Float, y: Float) { val w = h.way; val (r, t) = w.soonest(h.dir, h.stop, clock); val lim = when { w.sea -> 80f; w.kind == SWay.OLD -> 40f; else -> 26f }; if (t < lim + 15f) return; w.set(r, clock); r.track.at(r.s, o); if (hypot(o[0] - x, o[1] - y) < (if (w.sea) 900f else 300f)) return
        // where it would then be must be out of sight as well
        val was = SRun(w, r.k); w.set(was, clock + (t - lim)); was.track.at(was.s, a); if (hypot(a[0] - x, a[1] - y) < (if (w.sea) 380f else if (w.kind == SWay.OLD) 90f else 160f)) return; w.hurry(r.k, (t - lim).toDouble()); known.remove(r) }
    /** Lets the player's own vehicle go on to just before its next stop. Returns where that is, or null when it is as good as there. */
    fun skip(c: SCraft): FloatArray? { val r = c.run; val lead = if (c.sea) 34f else 14f; val by = if (r.stop >= 0) { val l = c.way.dir(r.dir).stops; if (r.stop + 1 >= l.size) return null; c.way.until(r.k, r.dir, r.stop + 1, clock) - lead } else r.eta - lead; if (by < 5f) return null; c.way.hurry(r.k, by.toDouble()); c.way.set(r, clock); c.fresh = true; c.ox = 0f; c.oy = 0f; place(c, .02f); return floatArrayOf(c.x, c.y) }

    /** Those who ride along: a third of the seats, the same people as long as the vehicle is on its way. */
    fun riders(c: SCraft, most: Int, mine: Int, put: (SFig) -> Unit) { val q = SFig(); val st = c.deck.seats; var n = 0; val seed = StreetShapes.mix(c.run.k * 77 + c.run.dir, c.way.name.hashCode() and 0xffff); for (i in 0 until st.size / 4) { val h = StreetShapes.mix(seed, i); if (h % 10 > 3 || i == mine) continue; if (n++ >= most) return; q.who = h / 10 % 8; q.top = StreetRooms.TOPS[h / 80 % StreetRooms.TOPS.size]; q.low = StreetRooms.LOWS[h / 97 % StreetRooms.LOWS.size]; q.size = .95f + h % 11 / 100f; q.x = st[i * 4]; q.y = st[i * 4 + 1]; q.z = st[i * 4 + 2]; q.head = st[i * 4 + 3]; q.pose = 1; q.pace = 0f; q.phase = (clock % 1000.0).toFloat() + i; put(q) } }
    /** Those who wait at the stops out of doors and get on when something comes. The place is the town's. */
    fun waiters(px: Float, py: Float, free: (Float, Float) -> Boolean, put: (SFig) -> Unit) { val q = SFig(); val done = HashSet<String>(); for (h in lines.halts) { if (h.sunk || h.stop == h.way.dir(h.dir).stops.size - 1 || hypot(h.x - px, h.y - py) > 75f) continue; val bt = if (h.way.sea) berth(h.way, h.dir, h.stop) ?: continue else null; if (!done.add(bt?.let { "${it.lx.toInt()} ${it.ly.toInt()}" } ?: "${(h.x / 6).toInt()} ${(h.y / 6).toInt()} ${h.dir}")) continue
            val near = h.way.soonest(h.dir, h.stop, clock); val here = near.second <= 0f; val gone = if (here) h.way.rest(h.stop, h.dir) - near.first.left - 1.6f else -1f; val s = sin(h.head * R); val c = cos(h.head * R); val wide = if (bt != null) 0f else StreetHulls.form(h.way.kind).w / 2; val seed = StreetShapes.mix(h.name.hashCode() and 0xffff, near.first.k * 3 + h.dir)
            for (i in 0 until (if (h.way.sea) 7 else 5)) { val m = StreetShapes.mix(seed, i); if (m % 5 == 0) continue; q.who = m % 8; q.top = StreetRooms.TOPS[m / 8 % StreetRooms.TOPS.size]; q.low = StreetRooms.LOWS[m / 97 % StreetRooms.LOWS.size]; q.size = .95f + m % 11 / 100f; q.pose = 0; q.z = 0f; q.phase = (clock * 1.1 % 1000.0).toFloat() + i; q.pace = 0f; val gx: Float; val gy: Float
                if (bt != null) { val nx = bt.lx - bt.x; val ny = bt.ly - bt.y; val l = hypot(nx, ny).coerceAtLeast(.1f); val u = 1.6f + i % 4 * .9f; val v = (i % 3 - 1) * 1.1f; q.x = bt.lx + nx / l * u - ny / l * v; q.y = bt.ly + ny / l * u + nx / l * v; gx = bt.lx - nx / l * 1.5f; gy = bt.ly - ny / l * 1.5f } else { val u = (i - 2) * 1.3f; val v = wide + 1.7f + m / 7 % 3 * .5f; q.x = h.x + c * v + s * u; q.y = h.y - s * v + c * u; gx = h.x + c * wide + s * u * .6f; gy = h.y - s * wide + c * u * .6f }
                if (!free(q.x, q.y)) continue; q.head = Math.toDegrees(atan2(gx - q.x, gy - q.y).toDouble()).toFloat(); if (here && gone > 0f) { val t = (gone - i * .8f) / 2.6f; if (t >= 1f) continue; if (t > 0f) { q.x += (gx - q.x) * t; q.y += (gy - q.y) * t; q.pace = 1.1f } } else if (near.second > h.way.round / h.way.count - 14f - i * 5f) continue; put(q) } } }
    private companion object { const val R = PI.toFloat() / 180f }
}
