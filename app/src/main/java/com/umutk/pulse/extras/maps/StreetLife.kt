package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal class SCar(val type: Int, val tint: Int, var x: Float, var y: Float, var head: Float) { var road: SRoad? = null; var seg = 0; var dir = 1; var t = 0f; var v = 0f; var top = 7f; var stuck = 0f; var lane = 0f; var parked = false; var mine = false; var spin = 0f; var tag = ""; var tx = 0f; var ty = 0f
    val hl get() = StreetShapes.HALF[type].first; val hw get() = StreetShapes.HALF[type].second }
/** Someone in the street; [who] 0-7 a person, 20 a cat, 21 a dog. */
internal class SWalker(val who: Int, val tint: Int, val tint2: Int, val size: Float, var x: Float, var y: Float, var head: Float) { var road: SRoad? = null; var seg = 0; var dir = 1; var side = 1f; var off = 0f; var speed = 1.3f; var pace = 0f; var phase = 0f; var pose = 0; var wait = 0f; var stuck = 0f; var hail = 0f; var z = 0f; val seated get() = pose == 1 }
internal class SBird(var cx: Float, var cy: Float, val r: Float, var a: Float, val h: Float, val v: Float, val kind: Int) { var x = 0f; var y = 0f; var z = h; var head = 0f; var flap = 0f; var ground = false; var up = 0f }

/** Who moves in the street, and the rule that nothing goes through anything: walls, posts, cars, people and the player push each other out. */
internal class StreetLife(private val rnd: Random = Random.Default) {
    val cars = ArrayList<SCar>(); val men = ArrayList<SWalker>(); val birds = ArrayList<SBird>(); private var w: SWorld? = null; private val at = FloatArray(2)
    /** The player's body, and the car they drive. */
    var px = 0f; var py = 0f; var inside = false; var drive: SCar? = null
    private fun wrap(a: Float): Float { var d = a % 360f; if (d > 180) d -= 360f; if (d < -180) d += 360f; return d }
    private fun deg(x: Float, y: Float) = Math.toDegrees(atan2(x, y).toDouble()).toFloat()

    /** A new piece of town: those still in it stay as they are, those left behind come in again somewhere ahead. */
    fun enter(o: SWorld, movers: Int, people: Int) { w = o; cars.removeAll { it.parked && !it.mine && it !== drive && (it.tag == "p") }
        for (p in o.parked) if (cars.none { hypot(it.x - p.x, it.y - p.y) < 4.4f }) cars += SCar(p.type, p.tint, p.x, p.y, p.head).also { it.parked = true; it.tag = "p" }
        for (c in cars) if (!c.parked && c !== drive && c.tag != "live") { if (hypot(c.x - o.cx, c.y - o.cy) > 185f || !snap(c)) place(c) }
        val ways = o.roads.any { it.cars }; while (ways && cars.count { !it.parked && it !== drive && it.tag != "live" } < movers) { val t = intArrayOf(0, 1, 2, 3, 0, 5, 5, 1, 4, 6, 7, 8, 8, 9, 2, 0)[rnd.nextInt(16)]; val c = SCar(t, StreetShapes.paint(t, rnd.nextInt(1000)), 0f, 0f, 0f); c.top = when (t) { 6, 7 -> 6f; 9 -> 4f; else -> 6f + rnd.nextFloat() * 4f }; if (!place(c)) break; cars += c }
        men.removeAll { it.seated && hypot(it.x - o.cx, it.y - o.cy) > 170f }; for (m in men) if (!m.seated && (hypot(m.x - o.cx, m.y - o.cy) > 170f || !snap(m))) place(m)
        while (o.roads.any { it.walk } && men.count { !it.seated } < people) { val pet = rnd.nextInt(14); val who = if (pet == 0) 20 else if (pet == 1) 21 else rnd.nextInt(StreetShapes.PEOPLE); val m = SWalker(who, StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], StreetRooms.LOWS[rnd.nextInt(StreetRooms.LOWS.size)], if (who == 7) .95f + rnd.nextFloat() * .15f else .94f + rnd.nextFloat() * .12f, 0f, 0f, 0f); m.speed = if (who >= 20) .8f else 1.05f + rnd.nextFloat() * .6f; m.off = rnd.nextFloat(); if (!place(m)) break; men += m }
        for (s in o.seats.shuffled(rnd).take(14)) if (men.none { hypot(it.x - s.x, it.y - s.y) < .6f }) men += SWalker(rnd.nextInt(7), StreetRooms.TOPS[rnd.nextInt(12)], StreetRooms.LOWS[rnd.nextInt(6)], 1f, s.x, s.y, s.head).also { it.pose = 1 }
        birds.removeAll { hypot(it.cx - o.cx, it.cy - o.cy) > 190f }; while (birds.size < 26) { val low = birds.size % 3 == 0; val x = o.cx + (rnd.nextFloat() - .5f) * 220; val y = o.cy + (rnd.nextFloat() - .5f) * 220; if (low && !o.free(x, y)) { birds += SBird(x, y, 14f, 0f, 16f, .5f, 0); continue }
            if (low) for (i in 0 until 5) birds += SBird(x + rnd.nextFloat() * 2.4f, y + rnd.nextFloat() * 2.4f, 9f + rnd.nextFloat() * 8, rnd.nextFloat() * 6, 9f + rnd.nextFloat() * 5, .8f, 1).also { it.ground = true; it.x = it.cx; it.y = it.cy; it.z = .02f; it.head = rnd.nextFloat() * 360 } else birds += SBird(x, y, 12f + rnd.nextFloat() * 30, rnd.nextFloat() * 6, 14f + rnd.nextFloat() * 22, .25f + rnd.nextFloat() * .3f, if (o.sea) 0 else 2) } }

    private fun nearest(x: Float, y: Float, only: (SRoad) -> Boolean): Triple<SRoad, Int, Float>? { var bd = 1e9f; var o: Triple<SRoad, Int, Float>? = null; for (r in w!!.roads) if (only(r)) for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue; val t = (((x - x0) * dx + (y - y0) * dy) / l / l).coerceIn(0f, 1f); val d = hypot(x - x0 - dx * t, y - y0 - dy * t); if (d < bd) { bd = d; o = Triple(r, i, t * l) } }; return if (bd < 9f) o else null }
    private fun snap(c: SCar): Boolean { val (r, i, t) = nearest(c.x, c.y) { it.cars } ?: return false; c.road = r; c.seg = i; val h = deg(r.p[i * 2 + 2] - r.p[i * 2], r.p[i * 2 + 3] - r.p[i * 2 + 1]); c.dir = if (abs(wrap(h - c.head)) < 90) 1 else -1; val l = hypot(r.p[i * 2 + 2] - r.p[i * 2], r.p[i * 2 + 3] - r.p[i * 2 + 1]); c.t = if (c.dir > 0) t else l - t; lanes(c); return true }
    private fun snap(m: SWalker): Boolean { val (r, i, _) = nearest(m.x, m.y) { it.walk } ?: return false; m.road = r; m.seg = i; return true }
    /** Narrow streets are driven one way (cars stand at both kerbs); wide ones on the right, big ones in two lanes. */
    private fun oneWay(r: SRoad) = r.oneway || r.rank == 2
    private fun lanes(c: SCar) { val r = c.road!!; if (oneWay(r) && c.dir < 0) c.dir = 1; c.lane = if (r.rank == 2) 0f else if (r.oneway) (if (c.type % 2 == 0) .22f else -.22f) * r.w else if (r.rank == 3) 1f else r.w * .22f }
    private fun place(c: SCar): Boolean { val o = w ?: return false; val l = o.roads.filter { it.cars }; if (l.isEmpty()) return false
        for (g in 0 until 30) { val r = l[rnd.nextInt(l.size)]; val i = rnd.nextInt(r.p.size / 2 - 1); val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val q = hypot(dx, dy); if (q < 3f) continue; val t = rnd.nextFloat() * q; val x = x0 + dx * t / q; val y = y0 + dy * t / q
            if (hypot(x - o.cx, y - o.cy) > 180f || g < 24 && hypot(x - px, y - py) < 40f) continue; c.road = r; c.seg = i; c.dir = if (rnd.nextBoolean()) 1 else -1; lanes(c); c.t = if (c.dir > 0) t else q - t; val h = deg(dx * c.dir, dy * c.dir); val nx = cos(Math.toRadians(h.toDouble())).toFloat(); val ny = -sin(Math.toRadians(h.toDouble())).toFloat(); val fx = x + nx * c.lane; val fy = y + ny * c.lane
            if (cars.any { it !== c && hypot(it.x - fx, it.y - fy) < it.hl + c.hl + 1f && over(it, fx, fy, h, c.hl + .5f, c.hw) }) continue; c.x = fx; c.y = fy; c.head = h; c.v = 0f; c.stuck = 0f; return true }
        return false }
    private fun place(m: SWalker): Boolean { val o = w ?: return false; val l = o.roads.filter { it.walk }; if (l.isEmpty()) return false
        for (g in 0 until 30) { val r = l[rnd.nextInt(l.size)]; val i = rnd.nextInt(r.p.size / 2 - 1); val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val q = hypot(dx, dy); if (q < 1f) continue; val t = rnd.nextFloat(); m.side = if (rnd.nextBoolean()) 1f else -1f; m.dir = if (rnd.nextBoolean()) 1 else -1; val so = kerb(r, m); at[0] = x0 + dx * t - dy / q * m.side * so; at[1] = y0 + dy * t + dx / q * m.side * so
            if (hypot(at[0] - o.cx, at[1] - o.cy) > 160f || g < 24 && hypot(at[0] - px, at[1] - py) < 14f || !o.free(at[0], at[1])) continue; o.walls.push(at, .3f); cars(at, .3f, null); m.x = at[0]; m.y = at[1]; m.road = r; m.seg = i; m.stuck = 0f; return true }
        return false }
    private fun kerb(r: SRoad, m: SWalker) = if (r.rank >= 2) r.w / 2 + 1.35f + m.off * .9f else r.w * .3f * m.off

    /** Whether the box of car [c] meets a box at x, y. */
    private fun over(c: SCar, x: Float, y: Float, head: Float, hl: Float, hw: Float): Boolean { val d = Math.toRadians((c.head - head).toDouble()); val s = abs(sin(d)).toFloat(); val k = abs(cos(d)).toFloat(); fun apart(hd: Float, al: Float, aw: Float, bl: Float, bw: Float): Boolean { val h = Math.toRadians(hd.toDouble()); val sx = sin(h).toFloat(); val cx = cos(h).toFloat(); val dx = c.x - x; val dy = c.y - y; return abs(dx * sx + dy * cx) > al + bl * k + bw * s || abs(dx * cx - dy * sx) > aw + bl * s + bw * k }; return !apart(head, hl, hw, c.hl, c.hw) && !apart(c.head, c.hl, c.hw, hl, hw) }
    /** Moves the round body at p out of every car; true when it touched one. */
    fun cars(p: FloatArray, r: Float, but: SCar?): Boolean { var hit = false; for (c in cars) { if (c === but) continue; val dx = p[0] - c.x; val dy = p[1] - c.y; if (abs(dx) > 7 || abs(dy) > 7) continue; val h = Math.toRadians(c.head.toDouble()); val s = sin(h).toFloat(); val k = cos(h).toFloat(); val u = dx * s + dy * k; val v = dx * k - dy * s; val ou = c.hl + r - abs(u); val ov = c.hw + r - abs(v); if (ou <= 0 || ov <= 0) continue; hit = true
            if (ou < ov) { val m = if (u >= 0) ou else -ou; p[0] += s * m; p[1] += k * m } else { val m = if (v >= 0) ov else -ov; p[0] += k * m; p[1] -= s * m } }
        return hit }
    /** Moves the player's body out of walls, cars and people. */
    fun body(p: FloatArray, r: Float): Boolean { val o = w ?: return false; var hit = o.walls.push(p, r); if (cars(p, r, null)) hit = true; for (m in men) if (abs(m.z) < 1f) { val dx = p[0] - m.x; val dy = p[1] - m.y; val d = hypot(dx, dy); val q = r + (if (m.who >= 20) .18f else .26f); if (d < q && d > .001f) { val f = (q - d); if (m.seated) { p[0] += dx / d * f; p[1] += dy / d * f } else { p[0] += dx / d * f * .4f; p[1] += dy / d * f * .4f; m.x -= dx / d * f * .6f; m.y -= dy / d * f * .6f; m.wait = max(m.wait, .5f) } } }; if (o.walls.push(p, r)) hit = true; return hit }

    fun step(dt: Float) { val o = w ?: return; if (dt <= 0f) return; for (c in cars) if (c.tag == "live") glide(c, dt) else if (!c.parked && c !== drive) go(c, dt); for (i in men.indices) walk(men[i], i, o, dt)
        for (b in birds) fly(b, dt) }

    /** How far the way ahead is free, up to [far] metres. */
    private fun ahead(c: SCar, far: Float): Float { val h = Math.toRadians(c.head.toDouble()); val s = sin(h).toFloat(); val k = cos(h).toFloat(); var g = far
        for (q in cars) { if (q === c) continue; val dx = q.x - c.x; val dy = q.y - c.y; if (abs(dx) > far + 8 || abs(dy) > far + 8) continue; val u = dx * s + dy * k; if (u < 0) continue; val d = Math.toRadians((q.head - c.head).toDouble()); val sd = abs(sin(d)).toFloat(); val cd = abs(cos(d)).toFloat(); if (abs(dx * k - dy * s) > c.hw + q.hl * sd + q.hw * cd + .08f) continue; g = min(g, u - c.hl - q.hl * cd - q.hw * sd) }
        fun man(x: Float, y: Float) { val dx = x - c.x; val dy = y - c.y; val u = dx * s + dy * k; if (u > 0 && u < far + c.hl && abs(dx * k - dy * s) < c.hw + .45f) g = min(g, u - c.hl - .5f) }
        if (!inside && drive == null) man(px, py); for (m in men) man(m.x, m.y); return g }
    private fun go(c: SCar, dt: Float) { val r = c.road ?: return; val i = c.seg; val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val x1 = r.p[i * 2 + 2]; val y1 = r.p[i * 2 + 3]; val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.01f); val ux = (x1 - x0) / l * c.dir; val uy = (y1 - y0) / l * c.dir
        val gap = ahead(c, 16f); val turn = abs(wrap(deg(ux, uy) - c.head)); val want = min(c.top * (if (r.rank == 2) .7f else 1f) * (if (turn > 25) .45f else 1f), max(0f, (gap - 1.2f) * .9f)); c.v += (want - c.v).coerceIn(-14f * dt, 3.2f * dt); if (gap < .9f) c.v = 0f
        if (c.v < .15f) { c.stuck += dt; if (c.stuck > 14f && hypot(c.x - px, c.y - py) > 24f || c.stuck > 45f) { place(c); return } } else c.stuck = 0f
        c.t += c.v * dt; c.spin += c.v * dt
        if (c.t > l) { c.t -= l; val n = c.seg + c.dir; if (n in 0..(r.p.size / 2 - 2)) c.seg = n else { val ex = if (c.dir > 0) x1 else x0; val ey = if (c.dir > 0) y1 else y0; val ways = ArrayList<Triple<SRoad, Int, Int>>()
                for (q in w!!.roads) if (q.cars) { val e = q.p.size / 2 - 1; for (j in 0..e) if (hypot(q.p[j * 2] - ex, q.p[j * 2 + 1] - ey) < .6f) { if (j < e && !(q === r && j == c.seg)) ways += Triple(q, j, 1); if (j > 0 && !oneWay(q) && !(q === r && j - 1 == c.seg)) ways += Triple(q, j - 1, -1) } }
                if (ways.isEmpty() || hypot(c.x - w!!.cx, c.y - w!!.cy) > 210f) { place(c); return }; ways[rnd.nextInt(ways.size)].let { c.road = it.first; c.seg = it.second; c.dir = it.third; lanes(c) } }
            return }
        val s = if (c.dir > 0) c.t else l - c.t; val tx = x0 + (x1 - x0) * s / l + uy * c.lane; val ty = y0 + (y1 - y0) * s / l - ux * c.lane; val f = min(1f, c.v * dt * .55f); val nx = c.x + ux * c.v * dt + (tx - c.x) * f; val ny = c.y + uy * c.v * dt + (ty - c.y) * f; if (hypot(tx - c.x, ty - c.y) > 9f) { c.x = tx; c.y = ty }
        val nh = c.head + wrap(deg(ux, uy) - c.head) * min(1f, c.v * dt * .45f)
        // the last word: a step that would put it into another car is not taken
        if (c.v > 0f && cars.any { it !== c && abs(it.x - nx) < 12 && abs(it.y - ny) < 12 && over(it, nx, ny, nh, c.hl, c.hw) && !over(it, c.x, c.y, c.head, c.hl, c.hw) }) { c.v = 0f; c.t -= 0f; return }
        c.x = nx; c.y = ny; c.head = nh }
    /** A real bus: from where it was last heard to where it is now. */
    private fun glide(c: SCar, dt: Float) { val dx = c.tx - c.x; val dy = c.ty - c.y; val d = hypot(dx, dy); if (d < .4f) { c.v = 0f; return }; val gap = ahead(c, 10f); c.v = if (gap < 1f) 0f else min(d / 6f, 12f); c.x += dx / d * c.v * dt; c.y += dy / d * c.v * dt; c.head += wrap(deg(dx, dy) - c.head) * min(1f, dt * 2f) }

    private fun walk(m: SWalker, i: Int, o: SWorld, dt: Float) { if (m.hail > 0f) m.hail -= dt; if (m.seated) { m.phase += dt; return }; val r = m.road ?: return; var vx = 0f; var vy = 0f
        if (m.wait > 0f) { m.wait -= dt; m.pace += (0f - m.pace) * min(1f, dt * 8) } else { val k = m.seg; val x0 = r.p[k * 2]; val y0 = r.p[k * 2 + 1]; val x1 = r.p[k * 2 + 2]; val y1 = r.p[k * 2 + 3]; val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.01f); val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val s = (m.x - x0) * ux + (m.y - y0) * uy; val so = kerb(r, m) * m.side; val to = s + m.dir * 3.2f
            if (m.dir > 0 && s > l - .6f || m.dir < 0 && s < .6f) { val n = k + m.dir; if (n in 0..(r.p.size / 2 - 2)) m.seg = n else { val ex = if (m.dir > 0) x1 else x0; val ey = if (m.dir > 0) y1 else y0; val ways = ArrayList<Triple<SRoad, Int, Int>>(); for (q in o.roads) if (q.walk) { val e = q.p.size / 2 - 1; for (j in 0..e) if (hypot(q.p[j * 2] - ex, q.p[j * 2 + 1] - ey) < .6f) { if (j < e && !(q === r && j == k)) ways += Triple(q, j, 1); if (j > 0 && !(q === r && j - 1 == k)) ways += Triple(q, j - 1, -1) } }
                    if (ways.isEmpty()) { m.dir = -m.dir; m.side = -m.side } else ways[rnd.nextInt(ways.size)].let { m.road = it.first; m.seg = it.second; m.dir = it.third } } }
            val gx = x0 + ux * to - uy * so; val gy = y0 + uy * to + ux * so; val dx = gx - m.x; val dy = gy - m.y; val d = hypot(dx, dy).coerceAtLeast(.01f); m.pace += (m.speed - m.pace) * min(1f, dt * 4); vx = dx / d * m.pace; vy = dy / d * m.pace; if (rnd.nextInt(2400) == 0) m.wait = 2f + rnd.nextFloat() * 6 }
        val ox = m.x; val oy = m.y; at[0] = m.x + vx * dt; at[1] = m.y + vy * dt; val rr = if (m.who >= 20) .18f else .27f
        for (j in men.indices) { if (j == i) continue; val q = men[j]; val dx = at[0] - q.x; val dy = at[1] - q.y; if (abs(dx) > .7f || abs(dy) > .7f) continue; val d = hypot(dx, dy); if (d < rr + .27f && d > .001f) { val f = (rr + .27f - d); at[0] += dx / d * f - dy / d * f * .5f; at[1] += dy / d * f + dx / d * f * .5f } }
        if (!inside && drive == null) { val dx = at[0] - px; val dy = at[1] - py; val d = hypot(dx, dy); if (d < rr + .3f && d > .001f) { val f = rr + .3f - d; at[0] += dx / d * f; at[1] += dy / d * f } }
        cars(at, rr, null); o.walls.push(at, rr); m.x = at[0]; m.y = at[1]; val gone = hypot(m.x - ox, m.y - oy); val real = if (dt > 0) gone / dt else 0f
        if (m.wait <= 0f) { if (real < m.speed * .35f) { m.stuck += dt; if (m.stuck > 1.2f) { m.stuck = 0f; if (rnd.nextInt(3) == 0) m.dir = -m.dir else m.off = rnd.nextFloat() * 1.6f - .3f; if (rnd.nextInt(5) == 0) m.side = -m.side } } else m.stuck = 0f }
        if (gone > dt * .2f) m.head += wrap(deg(m.x - ox, m.y - oy) - m.head) * min(1f, dt * 7); m.phase += min(real, 3f) * dt * (if (m.who >= 20) 9f else 4.6f); m.pace = min(m.pace, real + .5f) }
    private fun fly(b: SBird, dt: Float) { if (b.ground) { if (!inside && hypot(b.x - px, b.y - py) < 5f || drive != null && hypot(b.x - px, b.y - py) < 12f) { b.ground = false; b.a = atan2(b.y - b.cy, b.x - b.cx) }; b.flap = 0f; return }
        if (b.kind == 1) { b.up += dt; if (b.up > 22f && hypot(b.cx - px, b.cy - py) > 9f) { val dx = b.cx - b.x; val dy = b.cy - b.y; val d = hypot(dx, dy); if (d < .4f && b.z < .3f) { b.up = 0f; b.ground = true; b.z = .02f; return }; b.x += dx / d.coerceAtLeast(.1f) * 5f * dt; b.y += dy / d.coerceAtLeast(.1f) * 5f * dt; b.z += ((if (d > 6) 5f else .02f) - b.z) * dt * 1.5f; b.head = deg(dx, dy); b.flap += dt * 16; return } }
        b.a += b.v * dt; val tx = b.cx + cos(b.a) * b.r; val ty = b.cy + sin(b.a) * b.r; val f = min(1f, dt * 1.4f); val nx = b.x + (tx - b.x) * f; val ny = b.y + (ty - b.y) * f; if (hypot(nx - b.x, ny - b.y) > .001f) b.head += wrap(deg(nx - b.x, ny - b.y) - b.head) * min(1f, dt * 4); b.x = nx; b.y = ny; b.z += (b.h - b.z) * dt * .9f; b.flap += dt * (if (b.kind == 1) 15f else if (sin(b.a * 3) > 0) 9f else 1.5f) }

    // ------------------------------------------------------------ driving
    /** One step of the player's car: [gas] and [steer] from -1 to 1. Returns how hard it hit something. */
    fun drive(c: SCar, gas: Float, steer: Float, brake: Boolean, dt: Float): Float { val o = w ?: return 0f; val top = when (c.type) { 6, 7 -> 15f; 8 -> 17f; 9 -> 8f; else -> 24f }
        if (brake) c.v -= c.v * min(1f, dt * 4f) else if (abs(gas) > .05f) { val want = if (gas > 0) top * gas else 6f * gas; val pull = if (c.v * gas < 0) 16f else 7.5f; c.v += (want - c.v).coerceIn(-pull * dt, pull * dt) } else c.v -= c.v * min(1f, dt * .9f)
        val grip = steer * (c.v / (2.6f + abs(c.v) * .34f)).coerceIn(-1.6f, 1.6f); val nh = c.head + Math.toDegrees(grip.toDouble()).toFloat() * dt; val h = Math.toRadians(nh.toDouble()); val s = sin(h).toFloat(); val k = cos(h).toFloat(); val bx = c.x + s * c.v * dt; val by = c.y + k * c.v * dt; var cx = bx; var cy = by; val r = c.hw; val n = max(2, (c.hl / c.hw + .5f).toInt() + 1); var turn = 0f
        for (pass in 0 until 2) for (j in 0 until n) { val e = -1f + 2f * j / (n - 1); val q = e * (c.hl - r); at[0] = cx + s * q; at[1] = cy + k * q; val ax = at[0]; val ay = at[1]; o.walls.push(at, r); cars(at, r, c); val mx = at[0] - ax; val my = at[1] - ay; if (abs(mx) + abs(my) > 0f) { cx += mx; cy += my; turn += (mx * k - my * s) * e * 9f } }
        val pushed = hypot(cx - bx, cy - by); val ran = (cx - c.x) * s + (cy - c.y) * k; var hit = 0f; if (pushed > .002f) { val real = ran / dt.coerceAtLeast(.001f); hit = abs(c.v - real); c.v = if (abs(real) < abs(c.v)) real * .9f else c.v }
        c.x = cx; c.y = cy; c.head = nh + turn.coerceIn(-4f, 4f); c.spin += c.v * dt
        for (m in men) { val dx = m.x - c.x; val dy = m.y - c.y; val u = dx * s + dy * k; val v = dx * k - dy * s; val lead = c.hl + .6f + max(0f, c.v) * .8f; if (u > -c.hl && u < lead && abs(v) < c.hw + .7f) { val e = if (v >= 0) 1f else -1f; at[0] = m.x + k * e * dt * 5f; at[1] = m.y - s * e * dt * 5f; cars(at, .27f, null); o.walls.push(at, .27f); m.x = at[0]; m.y = at[1]; m.pose = 0 } }   // people jump aside
        return hit }
    /** The nearest car one can get into. */
    fun near(x: Float, y: Float): SCar? = cars.filter { it.tag != "live" && hypot(it.x - x, it.y - y) < it.hl + 1.6f }.minByOrNull { hypot(it.x - x, it.y - y) }?.takeIf { c -> val h = Math.toRadians(c.head.toDouble()); val dx = x - c.x; val dy = y - c.y; abs(dx * cos(h) - dy * sin(h)) < c.hw + 1.3f }
    fun leave(c: SCar): FloatArray { val h = Math.toRadians(c.head.toDouble()); var best: FloatArray? = null; for (e in floatArrayOf(-1f, 1f)) { val p = floatArrayOf(c.x + cos(h).toFloat() * e * (c.hw + .5f), c.y - sin(h).toFloat() * e * (c.hw + .5f)); val q = p.copyOf(); body(q, .3f); if (w?.free(q[0], q[1]) != false && hypot(q[0] - p[0], q[1] - p[1]) < .8f) return q; if (best == null) best = q }; return best!! }
    /** Real buses as last heard: line, x, y. */
    fun live(l: List<Triple<String, Float, Float>>) { val o = w ?: return; for ((id, x, y) in l) { val c = cars.firstOrNull { it.tag == "live" && it.tint == id.hashCode() }; if (hypot(x - o.cx, y - o.cy) > 230f) { cars.remove(c); continue }; if (c == null) cars += SCar(StreetShapes.BUS, id.hashCode(), x, y, 0f).also { it.tag = "live"; it.tx = x; it.ty = y; nearest(x, y) { r -> r.cars }?.let { (r, i, _) -> it.head = deg(r.p[i * 2 + 2] - r.p[i * 2], r.p[i * 2 + 3] - r.p[i * 2 + 1]) } } else { c.tx = x; c.ty = y } }; cars.removeAll { c -> c.tag == "live" && l.none { it.first.hashCode() == c.tint } } }
}
