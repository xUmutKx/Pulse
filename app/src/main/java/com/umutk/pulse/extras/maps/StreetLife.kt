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

/** How high the ground is at a place of the town; everything that stands or drives asks here. */
internal fun groundAt(x: Float, y: Float): Float = 0f

/** A vehicle. Those of the others follow [path] (see [StreetTraffic]); [s] is how far along it they are. */
internal class SCar(val type: Int, val tint: Int, var x: Float, var y: Float, head: Float) { var sn = 0f; var cs = 1f
    var head = 0f; set(v) { field = v; val h = v * .017453292f; sn = sin(h); cs = cos(h) }
    init { this.head = head }
    val hl = StreetShapes.HALF[type].first; val hw = StreetShapes.HALF[type].second; var v = 0f; var top = 14f; var parked = false; var mine = false; /** Seconds a stuck bus may still edge past what stands in its way. */ var squeeze = 0f; /** How high it runs, on a bridge over a road. */ var level = 0f; var tag = ""; var plate = ""; var board = 0; var spin = 0f
    // ---- the way it goes
    var path: SPath? = null; var line: SLine? = null; var road = 0; var seg = 0; var dir = 1; var lane = 0f; var s = 0f; var pi = 0; var end = false; var side = 0f; var sideEnd = 0f; var dodge = 0f; var slide = 0f; var offX = 0f; var offY = 0f; var nx = 0f; var ny = 0f; var nh = 0f
    // ---- how it feels
    var steer = 0f; var roll = 0f; var pitch = 0f; var brake = false; var blink = 0; var skid = 0f; var dust = 0f; var rough = false; var roughAge = 0f
    // ---- waiting, doors, those in it
    var stuck = 0f; var jam = 0f; var hold = 0f; var holdAt = 0f; var open = false; var door = 0f; var dwell = 0f; var extra = 0f; var done: Any? = null; var stops = 0; var goal = 0f; var heard = 0f; var busy = false; var swapped = false; var man = 0; val riders = ArrayList<SRider>() }
/** Someone in the street; [who] 0-7 a person, 20 a cat, 21 a dog. */
internal class SWalker(val who: Int, val tint: Int, val tint2: Int, val size: Float, var x: Float, var y: Float, var head: Float) { /** Where a beast is going and where it belongs. */ var gx = x; var gy = y; val hx = x; val hy = y; val wild get() = who >= StreetWilds.FIRST;  var road: SRoad? = null; var seg = 0; var dir = 1; var side = 1f; var off = 0f; var speed = 1.3f; var pace = 0f; var phase = 0f; var pose = 0; var wait = 0f; var stuck = 0f; var hail = 0f; var z = 0f; var cross: SMark? = null; var crossed = 0f; var stop: SStop? = null; var bus: SCar? = null; var gone = false; var job = 0; /** Stands at work here. */ var fixed = false; val seated get() = pose == 1 }
internal class SBird(var cx: Float, var cy: Float, val r: Float, var a: Float, val h: Float, val v: Float, val kind: Int) { var x = 0f; var y = 0f; var z = h; var head = 0f; var flap = 0f; var ground = false; var up = 0f }

/** Who moves in the street, and the rule that nothing goes through anything: walls, posts, cars, people and the player push each other out. */
internal class StreetLife(private val rnd: Random = Random.Default) {
    val cars = ArrayList<SCar>(); val men = ArrayList<SWalker>(); val birds = ArrayList<SBird>(); private var w: SWorld? = null; private val at = FloatArray(2)
    /** The player's body, and the car they drive. */
    /** The player is up on a bridge: what stands under it is not in the way. */
    var aloft = false
    private fun wall(o: SWorld, p: FloatArray, r: Float) = !aloft && o.walls.push(p, r)
    var px = 0f; var py = 0f; var inside = false; var drive: SCar? = null; var ride: SRide? = null
    /** Which way the player looks and how far they see: vehicles come and go only where they do not. */
    var look = 0f; var sees = 170f
    val traffic = StreetTraffic(this, rnd); val seats = StreetRide(this, rnd); val net get() = traffic.net; private var wantLive: List<SLive>? = null
    /** What the signs of the buses say: the number, then where to. */
    @Volatile var boards: List<Pair<String, String>> = emptyList()
    private fun wrap(a: Float): Float { var d = a % 360f; if (d > 180) d -= 360f; if (d < -180) d += 360f; return d }
    private fun deg(x: Float, y: Float) = Math.toDegrees(atan2(x, y).toDouble()).toFloat()

    /** A new piece of town: those still in it stay as they are, those left behind come in again somewhere ahead. */
    fun enter(o: SWorld, movers: Int, people: Int) { w = o; cars.removeAll { it.parked && !it.mine && it !== drive && (it.tag == "p") }
        for (p in o.parked) if (cars.none { hypot(it.x - p.x, it.y - p.y) < 4.4f }) cars += SCar(p.type, p.tint, p.x, p.y, p.head).also { it.parked = true; it.tag = "p" }
        val net = SNet.of(o); for (p in net.parked) if (cars.none { it.tag != "p" && hypot(it.x - p.x, it.y - p.y) < it.hl + p.hl + .4f && over(it, p.x, p.y, p.head, p.hl + .2f, p.hw + .1f) }) cars += p
        if (boards.isEmpty()) { val l = o.roads.filter { it.rank >= 2 && it.name.isNotBlank() }.map { it.name }.distinct().take(8); boards = List(8) { ("" + intArrayOf(3, 12, 5, 21, 8, 7, 14, 1)[it]) to (l.getOrNull(it) ?: "") } }
        traffic.adopt(net); traffic.lines.let { if (it.isNotEmpty()) lines(it) }
        for (c in cars) if (!c.parked && c !== drive && c.line == null && ride?.car !== c && hypot(c.x - o.cx, c.y - o.cy) > 235f) traffic.place(c)
        val first = !begun; begun = true; val far = o.buildings.size < 90; val big = net.drive.any { o.roads[it].rank >= 3 }; var tries = 0
        while (net.drive.isNotEmpty() && cars.count { !it.parked && it !== drive && it.line == null } < movers && tries++ < movers * 3) { var t = KINDS[rnd.nextInt(KINDS.size)]; if (t == StreetShapes.TRACTOR && !far || t == StreetShapes.BUS && (!big || cars.count { it.type == StreetShapes.BUS && !it.parked } > 2)) t = 0; if (big && traffic.lines.isEmpty() && cars.none { it.type == StreetShapes.BUS && !it.parked }) t = StreetShapes.BUS; val c = SCar(t, StreetShapes.paint(t, rnd.nextInt(1000)), 0f, 0f, 0f); c.top = when (t) { 6, 7 -> 10.5f; 9 -> 4.5f; 13 -> 6.5f; 11 -> 11f; 8 -> 10f; else -> 11f + rnd.nextFloat() * 5f }; c.board = rnd.nextInt(8); dress(c); if (traffic.place(c, first)) cars += c }
        // coaches between towns, on the motorways and the trunk roads only
        if (o.roads.any { it.cars && !it.walk && it.rank >= 4 }) for (k in cars.count { it.tag == "coach" } until 3) { val c = SCar(StreetShapes.BUS, intArrayOf(0xF1F1EE, 0xB0252C, 0x23314F)[k % 3], 0f, 0f, 0f); c.tag = "coach"; c.top = 22f; c.board = 7; dress(c); if (traffic.place(c, first)) cars += c }
        // people wait where the buses stop
        for (q in o.stops) if (hypot(q.x - o.cx, q.y - o.cy) < 150f && men.none { it.stop != null && hypot(it.x - q.x, it.y - q.y) < 7f }) wait(q, 1 + rnd.nextInt(3), first)
        for (m in men) m.cross = null; men.removeAll { (it.seated || it.stop != null || it.fixed || it.wild) && hypot(it.x - o.cx, it.y - o.cy) > 170f }; for (m in men) if (!m.seated && !m.fixed && !m.wild && m.stop == null && (hypot(m.x - o.cx, m.y - o.cy) > 170f || !snap(m))) place(m)
        var missed = 0; if (roomOf !== o) { roomOf = o; walkM = o.roads.filter { it.walk }.sumOf { r -> var l = 0.0; for (i in 0 until r.p.size / 2 - 1) if (hypot(r.p[i * 2] - o.cx, r.p[i * 2 + 1] - o.cy) < 170f) l += hypot(r.p[i * 2 + 2] - r.p[i * 2], r.p[i * 2 + 3] - r.p[i * 2 + 1]).toDouble(); l }.toFloat() }; val crowd = min(people, 6 + (walkM / 9f).toInt()); while (o.roads.any { it.walk } && men.count { !it.seated && !it.fixed && !it.wild && it.stop == null } < crowd) { val pet = rnd.nextInt(14); val who = if (pet == 0) 20 else if (pet == 1) 21 else rnd.nextInt(StreetShapes.PEOPLE); val job = StreetJobs.walking(rnd.nextInt(1 shl 20), who); val coat = StreetJobs.cloth(job, rnd.nextInt(StreetJobs.SHADES)); val m = SWalker(if (coat != null && who < 20) 0 else who, coat?.get(0) ?: StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], coat?.get(1) ?: StreetRooms.LOWS[rnd.nextInt(StreetRooms.LOWS.size)], if (who == 7) .95f + rnd.nextFloat() * .15f else .94f + rnd.nextFloat() * .12f, 0f, 0f, 0f); m.job = job; m.speed = if (job == StreetJobs.PRAM || job == StreetJobs.HANDCART || job == StreetJobs.PORTER) .85f + rnd.nextFloat() * .2f else if (who >= 20) .8f else 1.05f + rnd.nextFloat() * .6f; m.off = rnd.nextFloat(); if (!(rnd.nextInt(3) != 0 && place(m, if (first) 48f else 70f, first)) && !place(m)) { if (++missed > 30) break; continue }; men += m }
        herd(o, first)
        // people at their work: at the carts and the roadworks, before the shops and the cafés, with a broom along the kerb
        val at0 = men.filter { it.fixed }; fun work(job: Int, x: Float, y: Float, head: Float) { if (at0.any { hypot(it.x - x, it.y - y) < .8f }) return; val s = rnd.nextInt(StreetJobs.SHADES); val c = StreetJobs.cloth(job, s); val who = intArrayOf(0, 3, 1, 4, 6, 10, 2)[if (c != null) rnd.nextInt(2) else rnd.nextInt(7)]
            men += SWalker(who, c?.get(0) ?: StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], c?.get(1) ?: StreetRooms.LOWS[rnd.nextInt(StreetRooms.LOWS.size)], .95f + rnd.nextFloat() * .1f, x, y, head).also { it.fixed = true; it.job = job; it.phase = rnd.nextFloat() * 9 } }
        for (p in o.posts.filter { hypot(it.x - o.cx, it.y - o.cy) < 160f }.take(26)) work(p.pose, p.x, p.y, p.head)
        for (d in o.doors) { if (hypot(d.x - o.cx, d.y - o.cy) > 110f || d.kind == "home") continue; val h = StreetShapes.mix(d.b.seed, d.wall * 7 + 31); if (h % 100 >= 34 || men.count { it.fixed } > 42) continue; val food = d.kind == "cafe" || d.kind == "restaurant"; val e = (d.w / 2 + .45f) * (if (h / 100 % 2 == 0) 1f else -1f); val g = .55f; val x = d.x + d.nx * g - d.ny * e; val y = d.y + d.ny * g + d.nx * e; if (!o.free(x, y) || o.seats.any { hypot(it.x - x, it.y - y) < .9f }) continue
            val out = deg(d.nx, d.ny); val job = if (food) StreetJobs.WAITER else intArrayOf(StreetJobs.SHOPMAN, StreetJobs.PAPER, StreetJobs.CALL, StreetJobs.COFFEE, StreetJobs.WINDOW, StreetJobs.CAMERA)[h / 200 % 6]; work(job, x, y, if (job == StreetJobs.WINDOW) out + 180f else if (job == StreetJobs.CAMERA) out + 150f else out + h / 1200 % 50 - 25) }
        for (r in o.roads) { if (!r.walk || r.rank < 2 || StreetShapes.mix(r.id, 53) % 5 != 0 || r.p.size < 4) continue; val dx = r.p[2] - r.p[0]; val dy = r.p[3] - r.p[1]; val l = hypot(dx, dy); if (l < 16f) continue; val x = (r.p[0] + r.p[2]) / 2 - dy / l * (r.w / 2 + .55f); val y = (r.p[1] + r.p[3]) / 2 + dx / l * (r.w / 2 + .55f); if (hypot(x - o.cx, y - o.cy) < 140f && o.free(x, y)) work(StreetJobs.SWEEPER, x, y, deg(dx, dy)) }
        // cats by the doors, on the steps and under the benches: the town is theirs
        for (d in o.doors.filter { hypot(it.x - o.cx, it.y - o.cy) < 130f }.shuffled(rnd).take(14)) { if (men.count { it.who == 20 && it.seated } >= 14) break; val e = d.w / 2 + .35f + rnd.nextFloat() * .5f; val s = if (rnd.nextBoolean()) 1f else -1f; val x = d.x + d.nx * (.35f + rnd.nextFloat() * .6f) - d.ny * e * s; val y = d.y + d.ny * (.35f + rnd.nextFloat() * .6f) + d.nx * e * s
            if (o.free(x, y) && men.none { hypot(it.x - x, it.y - y) < 1f }) men += SWalker(20, StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], 0, 1f, x, y, Math.toDegrees(kotlin.math.atan2(d.nx, d.ny).toDouble()).toFloat() + rnd.nextFloat() * 120 - 60).also { it.pose = 1 } }
        for (s in o.seats.shuffled(rnd).take(14)) if (men.none { hypot(it.x - s.x, it.y - s.y) < .6f }) men += SWalker(rnd.nextInt(7), StreetRooms.TOPS[rnd.nextInt(12)], StreetRooms.LOWS[rnd.nextInt(6)], 1f, s.x, s.y, s.head).also { it.pose = 1 }
        birds.removeAll { hypot(it.cx - o.cx, it.cy - o.cy) > 190f }; while (birds.size < 26) { val low = birds.size % 3 == 0; val x = o.cx + (rnd.nextFloat() - .5f) * 220; val y = o.cy + (rnd.nextFloat() - .5f) * 220; if (low && !o.free(x, y)) { birds += SBird(x, y, 14f, 0f, 16f, .5f, 0); continue }
            if (low) for (i in 0 until 5) birds += SBird(x + rnd.nextFloat() * 2.4f, y + rnd.nextFloat() * 2.4f, 9f + rnd.nextFloat() * 8, rnd.nextFloat() * 6, 9f + rnd.nextFloat() * 5, .8f, 1).also { it.ground = true; it.x = it.cx; it.y = it.cy; it.z = .02f; it.head = rnd.nextFloat() * 360 } else birds += SBird(x, y, 12f + rnd.nextFloat() * 30, rnd.nextFloat() * 6, 14f + rnd.nextFloat() * 22, .25f + rnd.nextFloat() * .3f, if (o.sea) 0 else 2) } }

    /** The beasts of the woods and the meadows, each where it belongs; in the parks of the town only the small ones. */
    private var settled: SWorld? = null
    private fun herd(o: SWorld, first: Boolean) { if (settled !== o) { settled = o; for (q in o.peoples) { val dwarf = q[2] > .5f; if (men.any { it.who >= StreetFolk.ACORN && hypot(it.x - q[0], it.y - q[1]) < 12f }) continue; for (i in 0 until if (dwarf) 5 else 9) { val a = i * 2.4f; val d = if (dwarf) 1f + i * .5f else .75f + i % 3 * .55f; val w = if (dwarf) StreetFolk.DWARF + i % 2 else StreetFolk.ACORN + i % 3; men += SWalker(w, 0xFFFFFF, 0, StreetFolk.size(w) * (.9f + i % 4 * .06f), q[0] + cos(a) * d, q[1] + sin(a) * d, i * 77f).also { it.wait = i * .8f; it.speed = StreetWilds.speed(w) } } } }
        val soil = o.soil ?: return; val land = o.buildings.size < 90; var g = 0; while (men.count { it.wild && it.who < StreetFolk.ACORN } < 26 && g++ < 90) { val a = rnd.nextFloat() * 6.283f; val d = (if (first) 9f else 45f) + rnd.nextFloat() * 90f; val x = px + cos(a) * d; val y = py + sin(a) * d; if (!first && !hidden(x, y)) continue; val s = soil.at(x, y); val q = rnd.nextInt(100)
            val who = when { s == G.WOOD -> when { q < 26 -> StreetWilds.DEER; q < 40 -> StreetWilds.FOX; q < 56 -> StreetWilds.RABBIT; q < 74 -> StreetWilds.SQUIRREL; q < 86 -> StreetWilds.BOAR; q < 93 -> StreetWilds.HEDGEHOG; else -> StreetWilds.BADGER }
                (s == G.MEADOW || s == G.STUBBLE) && land -> when { q < 34 -> StreetWilds.SHEEP; q < 62 -> StreetWilds.COW; q < 78 -> StreetWilds.HORSE; q < 90 -> StreetWilds.GOAT; else -> StreetWilds.RABBIT }; s == G.SCRUB -> if (q < 50) StreetWilds.GOAT else StreetWilds.RABBIT; s == G.LAWN && q < 22 -> if (q < 16) StreetWilds.SQUIRREL else StreetWilds.HEDGEHOG; else -> continue }
            val n = when (who) { StreetWilds.SHEEP -> 5; StreetWilds.COW, StreetWilds.GOAT -> 3; StreetWilds.DEER, StreetWilds.HORSE, StreetWilds.BOAR -> 2; else -> 1 }
            for (i in 0 until n) { val bx = x + (if (i == 0) 0f else (rnd.nextFloat() - .5f) * 9); val by = y + (if (i == 0) 0f else (rnd.nextFloat() - .5f) * 9); if (soil.at(bx, by) != s || !o.free(bx, by) || o.wet(bx, by) || men.any { hypot(it.x - bx, it.y - by) < 1.2f }) continue; val w = if (who == StreetWilds.DEER && i > 0) StreetWilds.FAWN else who; men += SWalker(w, 0xFFFFFF, 0, StreetWilds.size(w) * (.9f + rnd.nextFloat() * .2f), bx, by, rnd.nextFloat() * 360).also { it.wait = rnd.nextFloat() * 7; it.speed = StreetWilds.speed(w) } } } }
    /** A beast grazes, goes a little way and stops again; it runs from whoever comes too near. */
    private fun roam(m: SWalker, i: Int, o: SWorld, dt: Float) { val s = StreetWilds.shy(m.who); val dx = m.x - px; val dy = m.y - py; val d = hypot(dx, dy); val run = !inside && !aloft && d < s && d > .01f; val fast = min(6.5f, 2.4f + s * .28f)
        if (run) { val a = atan2(dy, dx) + (rnd.nextFloat() - .5f) * .3f; m.gx = m.x + cos(a) * s * 1.6f; m.gy = m.y + sin(a) * s * 1.6f; m.wait = 0f; m.hail = 2f }
        if (m.wait > 0f) { m.wait -= dt; m.pace = max(0f, m.pace - dt * 4); if (m.wait <= 0f) { val a = rnd.nextFloat() * 6.283f; val r = if (m.who >= StreetFolk.ACORN) .5f + rnd.nextFloat() * 2.2f else 3f + rnd.nextFloat() * 11; val x = m.hx + cos(a) * r; val y = m.hy + sin(a) * r; if (o.free(x, y) && !o.wet(x, y) && (o.soil?.at(x, y) != G.NONE || m.who >= StreetFolk.ACORN)) { m.gx = x; m.gy = y } else m.wait = 1f }; return }
        val ex = m.gx - m.x; val ey = m.gy - m.y; val e = hypot(ex, ey); m.stuck = if (m.pace < .1f) m.stuck + dt else 0f; if (e < .5f || m.stuck > 1.5f) { m.stuck = 0f; m.wait = 3f + rnd.nextFloat() * 9; return }
        val want = if (m.hail > 0f && s > 2f) fast else m.speed; val v = m.pace + (want - m.pace) * min(1f, dt * 5) + .12f; hurry(m, i, o, ex / e * v, ey / e * v, dt) }

    private fun nearest(x: Float, y: Float, only: (SRoad) -> Boolean): Triple<SRoad, Int, Float>? { var bd = 1e9f; var o: Triple<SRoad, Int, Float>? = null; for (r in w!!.roads) if (only(r)) for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue; val t = (((x - x0) * dx + (y - y0) * dy) / l / l).coerceIn(0f, 1f); val d = hypot(x - x0 - dx * t, y - y0 - dy * t); if (d < bd) { bd = d; o = Triple(r, i, t * l) } }; return if (bd < 9f) o else null }
    private fun snap(m: SWalker): Boolean { val (r, i, _) = nearest(m.x, m.y) { it.walk } ?: return false; m.road = r; m.seg = i; return true }
    /** Someone new on foot joins the nearest pavement. */
    fun join(m: SWalker): Boolean { if (!snap(m)) return false; val r = m.road!!; val i = m.seg; val dx = r.p[i * 2 + 2] - r.p[i * 2]; val dy = r.p[i * 2 + 3] - r.p[i * 2 + 1]; m.side = if (dx * (m.y - r.p[i * 2 + 1]) - dy * (m.x - r.p[i * 2]) > 0) 1f else -1f; return true }
    fun dress(c: SCar) { seats.fill(c); if (c.plate.isEmpty()) c.plate = "" + rnd.nextInt(12) }
    private fun wait(q: SStop, n: Int, now: Boolean) { val r = nearest(q.x, q.y) { it.cars } ?: return; val p = r.first.p; val i = r.second; val l = hypot(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]).coerceAtLeast(.1f); val ux = (p[i * 2 + 2] - p[i * 2]) / l; val uy = (p[i * 2 + 3] - p[i * 2 + 1]) / l; for (k in 0 until n) { at[0] = q.x - ux * (.9f + k * .8f) - q.nx * (.55f + (k % 2) * .25f); at[1] = q.y - uy * (.9f + k * .8f) - q.ny * (.55f + (k % 2) * .25f); if (w?.free(at[0], at[1]) != true || !now && !hidden(at[0], at[1]) || men.any { hypot(it.x - at[0], it.y - at[1]) < .5f }) continue; men += SWalker(rnd.nextInt(7), StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], StreetRooms.LOWS[rnd.nextInt(StreetRooms.LOWS.size)], .95f + rnd.nextFloat() * .1f, at[0], at[1], deg(-q.nx, -q.ny) + (rnd.nextFloat() - .5f) * 70f).also { it.stop = q; it.phase = rnd.nextFloat() * 9 } } }
    /** Whether the player cannot see that place: too far, behind them, or a house stands between. */
    fun hidden(x: Float, y: Float): Boolean { val dx = x - px; val dy = y - py; val d = hypot(dx, dy); if (d > sees) return true; if (d < 30f) return false; if (d > 45f && abs(wrap(deg(dx, dy) - look)) > 100f) return true; val o = w ?: return true; var q = 4f; while (q < d - 2f) { if (!o.free(px + dx / d * q, py + dy / d * q)) return true; q += 3.5f }; return false }
    /** The end of the town that is there: nothing lies beyond it yet. */
    fun edge(): Boolean { val o = w ?: return true; return hypot(px - o.cx, py - o.cy) > 170f }
    /** A bus of the line [label] towards [toward]: the nearest one on the road, else a new one. */
    fun busOn(label: String, toward: String): SCar? {
        fun its(c: SCar) = !c.parked && c.path != null && c.line?.let { it.label == label && it.toward == toward } == true
        cars.filter { its(it) }.minByOrNull { hypot(it.x - px, it.y - py) }?.let { return it }
        val l = traffic.lines.firstOrNull { it.label == label && it.toward == toward && it.p.size >= 6 } ?: return null
        return if (traffic.spawn(l, true)) cars.lastOrNull() else null
    }
    fun lines(l: List<SLine>) { traffic.lines = l; if (net == null) return; val was = cars.filter { it.tag == "line" }.size; if (l.none { it.p.size >= 6 }) return; if (was == 0 && cars.none { it.tag == "live" }) for (q in l.filter { it.p.size >= 6 }.shuffled(rnd).take(2)) traffic.spawn(q, false) }
    private fun place(m: SWalker, near: Float = 0f, first: Boolean = false): Boolean { val o = w ?: return false; val rx = if (first) o.cx else px; val ry = if (first) o.cy else py; val l = o.roads.filter { it.walk && (near == 0f || StreetShapes.near(it.p, rx, ry) < near) }; if (l.isEmpty()) return false
        for (g in 0 until 30) { val r = l[rnd.nextInt(l.size)]; val i = rnd.nextInt(r.p.size / 2 - 1); val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val q = hypot(dx, dy); if (q < 1f || g < 20 && q * (if (!r.cars && r.w >= 4f) 4f else 1f) < rnd.nextFloat() * 34f) continue; val t = rnd.nextFloat(); m.side = if (rnd.nextBoolean()) 1f else -1f; m.dir = if (rnd.nextBoolean()) 1 else -1; val so = kerb(r, m); at[0] = x0 + dx * t - dy / q * m.side * so; at[1] = y0 + dy * t + dx / q * m.side * so
            if (hypot(at[0] - o.cx, at[1] - o.cy) > 160f || near > 0f && hypot(at[0] - rx, at[1] - ry) > near || !first && near > 0f && !hidden(at[0], at[1]) || g < 24 && hypot(at[0] - px, at[1] - py) < (if (first) 4f else 14f) || !o.free(at[0], at[1]) || g < 28 && men.count { it !== m && abs(it.x - at[0]) < 5f && abs(it.y - at[1]) < 5f } > 1) continue; o.walls.push(at, .3f); cars(at, .3f, null); m.x = at[0]; m.y = at[1]; m.road = r; m.seg = i; m.stuck = 0f; return true }
        return false }
    private fun kerb(r: SRoad, m: SWalker) = if (r.rank >= 2) r.w / 2 + 1.35f + m.off * .9f else r.w * .3f * m.off

    /** Whether the box of car [c] meets a box at x, y. */
    fun over(c: SCar, x: Float, y: Float, head: Float, hl: Float, hw: Float): Boolean { val d = Math.toRadians((c.head - head).toDouble()); val s = abs(sin(d)).toFloat(); val k = abs(cos(d)).toFloat(); fun apart(hd: Float, al: Float, aw: Float, bl: Float, bw: Float): Boolean { val h = Math.toRadians(hd.toDouble()); val sx = sin(h).toFloat(); val cx = cos(h).toFloat(); val dx = c.x - x; val dy = c.y - y; return abs(dx * sx + dy * cx) > al + bl * k + bw * s || abs(dx * cx - dy * sx) > aw + bl * s + bw * k }; return !apart(head, hl, hw, c.hl, c.hw) && !apart(c.head, c.hl, c.hw, hl, hw) }
    /** Moves the round body at p out of every car; true when it touched one. */
    fun cars(p: FloatArray, r: Float, but: SCar?): Boolean { var hit = false; for (c in cars) { if (c === but) continue; val dx = p[0] - c.x; val dy = p[1] - c.y; if (abs(dx) > 7 || abs(dy) > 7) continue; val h = Math.toRadians(c.head.toDouble()); val s = sin(h).toFloat(); val k = cos(h).toFloat(); val u = dx * s + dy * k; val v = dx * k - dy * s; val ou = c.hl + r - abs(u); val ov = c.hw + r - abs(v); if (ou <= 0 || ov <= 0) continue; hit = true
            if (ou < ov) { val m = if (u >= 0) ou else -ou; p[0] += s * m; p[1] += k * m } else { val m = if (v >= 0) ov else -ov; p[0] += k * m; p[1] -= s * m } }
        return hit }
    /** Moves the player's body out of walls, cars and people. */
    fun body(p: FloatArray, r: Float): Boolean { val o = w ?: return false; var hit = wall(o, p, r); if (cars(p, r, null)) hit = true; for (m in men) if (abs(m.z) < 1f) { val dx = p[0] - m.x; val dy = p[1] - m.y; val d = hypot(dx, dy); val q = r + (if (m.who >= 20) .18f else .26f); if (d < q && d > .001f) { val f = (q - d); if (m.seated) { p[0] += dx / d * f; p[1] += dy / d * f } else { p[0] += dx / d * f * .4f; p[1] += dy / d * f * .4f; m.x -= dx / d * f * .6f; m.y -= dy / d * f * .6f; m.wait = max(m.wait, .5f) } } }; if (o.walls.push(p, r)) hit = true; return hit }

    private var begun = false; private var age = 0f
    /** How many metres of street there are to walk on: a lone road does not hold a whole city's crowd. */
    private var roomOf: SWorld? = null; private var walkM = 0f
    fun step(dt: Float) { val o = w ?: return; if (dt <= 0f) return; traffic.time += dt; wantLive?.let { traffic.live(it); wantLive = null }; var i = 0; while (i < cars.size) { val c = cars[i++]; if (c.parked || c === drive) continue; if (c.line != null) traffic.keep(c, dt); traffic.step(c, dt) }
        seats.step(dt); for (k in men.indices) walk(men[k], k, o, dt); men.removeAll { it.gone }; for (b in birds) fly(b, dt)
        age += dt; if (age > 5f) { age = 0f; if (!inside && drive == null && ride == null) { var n = 0; for (m in men) if (n < 3 && !m.seated && !m.fixed && !m.wild && m.stop == null && m.bus == null && hypot(m.x - px, m.y - py) > 85f && hidden(m.x, m.y)) { n++; place(m, 62f) } }; if (men.count { it.stop != null } < 14) o.stops.randomOrNull(rnd)?.let { q -> if (men.count { it.stop != null && hypot(it.x - q.x, it.y - q.y) < 7f } < 2) wait(q, 2, false) } } }

    private fun walk(m: SWalker, i: Int, o: SWorld, dt: Float) { if (m.hail > 0f) m.hail -= dt; if (m.wild) { roam(m, i, o, dt); return }; if (m.seated) { m.phase += dt; return }; m.bus?.let { c -> if (!seats.boards(m, c, dt)) m.bus = null; return }; if (m.stop != null || m.fixed) { m.phase += dt; m.pace = 0f; return }; val r = m.road ?: return; var vx = 0f; var vy = 0f
        if (m.wait > 0f) { m.wait -= dt; m.pace += (0f - m.pace) * min(1f, dt * 8) } else { val k = m.seg; val x0 = r.p[k * 2]; val y0 = r.p[k * 2 + 1]; val x1 = r.p[k * 2 + 2]; val y1 = r.p[k * 2 + 3]; val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.01f); val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val s = (m.x - x0) * ux + (m.y - y0) * uy; if (m.cross != null || rnd.nextInt(24) == 0) over(m, r)?.let { z -> val on = (m.x - z.x) * z.uy - (m.y - z.y) * z.ux; val g = -m.crossed * (z.w / 2 + 1.2f); m.pace += (m.speed * 1.1f - m.pace) * min(1f, dt * 4); val e = -((m.x - z.x) * z.ux + (m.y - z.y) * z.uy); val f = (e * .8f).coerceIn(-.7f, .7f); val sg = if (g > on) 1f else -1f; val go = if (abs(on) < z.w / 2 + .3f || clear(z)) m.pace else 0f; vx = (z.uy * sg + z.ux * f) * go; vy = (-z.ux * sg + z.uy * f) * go; if (abs(g - on) < .4f) { m.cross = null; m.side = -m.side }; hurry(m, i, o, vx, vy, dt); return }; val so = kerb(r, m) * m.side; val to = s + m.dir * 3.2f
            if (m.dir > 0 && s > l - .6f || m.dir < 0 && s < .6f) { val n = k + m.dir; if (n in 0..(r.p.size / 2 - 2)) m.seg = n else { val ex = if (m.dir > 0) x1 else x0; val ey = if (m.dir > 0) y1 else y0; val ways = ArrayList<Triple<SRoad, Int, Int>>(); for (q in o.roads) if (q.walk) { val e = q.p.size / 2 - 1; for (j in 0..e) if (hypot(q.p[j * 2] - ex, q.p[j * 2 + 1] - ey) < .6f) { if (j < e && !(q === r && j == k)) ways += Triple(q, j, 1); if (j > 0 && !(q === r && j - 1 == k)) ways += Triple(q, j - 1, -1) } }
                    if (ways.isEmpty()) { m.dir = -m.dir; m.side = -m.side } else ways[rnd.nextInt(ways.size)].let { m.road = it.first; m.seg = it.second; m.dir = it.third } } }
            val gx = x0 + ux * to - uy * so; val gy = y0 + uy * to + ux * so; val dx = gx - m.x; val dy = gy - m.y; val d = hypot(dx, dy).coerceAtLeast(.01f); m.pace += (m.speed - m.pace) * min(1f, dt * 4); vx = dx / d * m.pace; vy = dy / d * m.pace; if (rnd.nextInt(2400) == 0) m.wait = 2f + rnd.nextFloat() * 6 }
        hurry(m, i, o, vx, vy, dt) }
    /** The zebra this one goes over, or takes now that they pass it. */
    private fun over(m: SWalker, r: SRoad): SMark? { m.cross?.let { return it }; if (m.who >= 20) return null; val n = net ?: return null; for (z in n.marks) if (z.kind == 1 && abs(m.x - z.x) < 14f && abs(m.y - z.y) < 14f && n.w.roads[z.road] === r) { val u = abs((m.x - z.x) * z.ux + (m.y - z.y) * z.uy); val v = (m.x - z.x) * z.uy - (m.y - z.y) * z.ux; if (u < 1.8f && abs(v) > z.w / 2 && abs(v) < z.w / 2 + 3f) { m.cross = z; m.crossed = if (v > 0) 1f else -1f; return z } }; return null }
    /** No car is so near and so fast that it could not stop any more. */
    private fun clear(z: SMark): Boolean { for (c in cars) { if (c.parked || c.v < 1f) continue; val dx = z.x - c.x; val dy = z.y - c.y; val u = dx * c.sn + dy * c.cs; if (u > -c.hl && abs(dx * c.cs - dy * c.sn) < 5f && u - c.hl < 2.5f + c.v * c.v / 5f) return false }; return true }
    private fun hurry(m: SWalker, i: Int, o: SWorld, vx: Float, vy: Float, dt: Float) {
        val ox = m.x; val oy = m.y; at[0] = m.x + vx * dt; at[1] = m.y + vy * dt; val rr = if (m.who >= 20) .18f else .27f
        for (j in men.indices) { if (j == i) continue; val q = men[j]; val dx = at[0] - q.x; val dy = at[1] - q.y; if (abs(dx) > .7f || abs(dy) > .7f) continue; val d = hypot(dx, dy); if (d < rr + .27f && d > .001f) { val f = (rr + .27f - d); at[0] += dx / d * f - dy / d * f * .5f; at[1] += dy / d * f + dx / d * f * .5f } }
        if (!inside && drive == null && ride == null) { val dx = at[0] - px; val dy = at[1] - py; val d = hypot(dx, dy); if (d < rr + .3f && d > .001f) { val f = rr + .3f - d; at[0] += dx / d * f; at[1] += dy / d * f } }
        cars(at, rr, null); o.walls.push(at, rr); m.x = at[0]; m.y = at[1]; val gone = hypot(m.x - ox, m.y - oy); val real = if (dt > 0) gone / dt else 0f
        if (m.wait <= 0f && m.cross == null) { if (real < m.speed * .35f) { m.stuck += dt; if (m.stuck > 1.2f) { m.stuck = 0f; if (rnd.nextInt(3) == 0) m.dir = -m.dir else m.off = rnd.nextFloat() * 1.6f - .3f; if (rnd.nextInt(5) == 0) m.side = -m.side } } else m.stuck = 0f }
        if (gone > dt * .2f) m.head += wrap(deg(m.x - ox, m.y - oy) - m.head) * min(1f, dt * 7); m.phase += min(real, 3f) * dt * (if (m.wild) 5.5f / (m.size * .24f + .25f) * .8f else if (m.who >= 20) 9f else 4.6f); m.pace = min(m.pace, real + .5f) }
    private fun fly(b: SBird, dt: Float) { if (b.ground) { if (!inside && hypot(b.x - px, b.y - py) < 5f || (drive != null || ride != null) && hypot(b.x - px, b.y - py) < 12f) { b.ground = false; b.a = atan2(b.y - b.cy, b.x - b.cx) }; b.flap = 0f; return }
        if (b.kind == 1) { b.up += dt; if (b.up > 22f && hypot(b.cx - px, b.cy - py) > 9f) { val dx = b.cx - b.x; val dy = b.cy - b.y; val d = hypot(dx, dy); if (d < .4f && b.z < .3f) { b.up = 0f; b.ground = true; b.z = .02f; return }; b.x += dx / d.coerceAtLeast(.1f) * 5f * dt; b.y += dy / d.coerceAtLeast(.1f) * 5f * dt; b.z += ((if (d > 6) 5f else .02f) - b.z) * dt * 1.5f; b.head = deg(dx, dy); b.flap += dt * 16; return } }
        b.a += b.v * dt; val tx = b.cx + cos(b.a) * b.r; val ty = b.cy + sin(b.a) * b.r; val f = min(1f, dt * 1.4f); val nx = b.x + (tx - b.x) * f; val ny = b.y + (ty - b.y) * f; if (hypot(nx - b.x, ny - b.y) > .001f) b.head += wrap(deg(nx - b.x, ny - b.y) - b.head) * min(1f, dt * 4); b.x = nx; b.y = ny; b.z += (b.h - b.z) * dt * .9f; b.flap += dt * (if (b.kind == 1) 15f else if (sin(b.a * 3) > 0) 9f else 1.5f) }

    // ------------------------------------------------------------ driving
    /** One step of the player's car: [gas] and [steer] from -1 to 1. Returns how hard it hit something. */
    fun drive(c: SCar, gas: Float, steer: Float, brake: Boolean, dt: Float): Float { val o = w ?: return 0f; val t = c.type; val top = when (t) { 6 -> 19f; 7 -> 21f; 11 -> 25f; 8 -> 17f; 9 -> 8f; 13 -> 9f; 14 -> 36f; 3, 2, 12 -> 34f; else -> 38f }; val pull = when (t) { 6, 7 -> 1.7f; 13 -> 1.6f; 9 -> 1.8f; 14 -> 6.5f; 8 -> 3.2f; else -> 4.4f }
        c.roughAge -= dt; if (c.roughAge <= 0f) { c.roughAge = .2f; c.rough = o.roads.none { r -> (r.cars || r.rank > 0) && StreetShapes.near(r.p, c.x, c.y) < r.w / 2 + 2.4f } }; val soft = c.rough && t != StreetShapes.TRACTOR; val lim = if (soft) top * (if (t == 2 || t == 12) .5f else .32f) else top; val was = c.v; val a = abs(c.v)
        // the engine pulls less the faster it goes; rolling and air slow it down
        if (brake) c.v -= c.v.coerceIn(-9.5f * dt, 9.5f * dt) else if (abs(gas) > .06f) { if (c.v * gas < -.05f) c.v -= c.v.coerceIn(-8.5f * dt, 8.5f * dt) else { val m = if (gas > 0) lim else min(7f, lim); c.v += gas * pull * max(0f, 1f - a / m) * dt } }
        c.v -= c.v.coerceIn(-1f, 1f) * (.25f + a * .02f + (if (soft && a > lim) 7f else 0f)) * dt; c.brake = brake && a > .1f || c.v * gas < -.05f
        val base = StreetVehicles.FRONT[t] - StreetVehicles.REAR[t]; val hold = if (soft) 4.2f else if (t in 6..7 || t == 13) 4.2f else 7.4f; val most = min(if (t == 9 || t == 8 || t == 14) .5f else .58f, atan2(hold * base, a * a + .01f)); val want = steer * abs(steer).coerceAtLeast(.35f) * most; c.steer += (want - c.steer) * min(1f, dt * (7.5f - min(4f, a * .12f)))
        val w0 = c.v * kotlin.math.tan(c.steer) / base; val side = w0 * c.v; val nh = c.head + Math.toDegrees(w0.toDouble()).toFloat() * dt; val h = Math.toRadians(nh.toDouble()); val s = sin(h).toFloat(); val k = cos(h).toFloat(); val rear = StreetVehicles.REAR[t]; val bx = c.x + c.sn * rear + s * c.v * dt - s * rear; val by = c.y + c.cs * rear + k * c.v * dt - k * rear; var cx = bx; var cy = by; val r = c.hw; val n = max(2, (c.hl / c.hw + .5f).toInt() + 1); var turn = 0f
        for (pass in 0 until 2) for (j in 0 until n) { val e = -1f + 2f * j / (n - 1); val q = e * (c.hl - r); at[0] = cx + s * q; at[1] = cy + k * q; val ax = at[0]; val ay = at[1]; wall(o, at, r); cars(at, r, c); val mx = at[0] - ax; val my = at[1] - ay; if (abs(mx) + abs(my) > 0f) { cx += mx; cy += my; turn += (mx * k - my * s) * e * 9f } }
        val pushed = hypot(cx - bx, cy - by); val ran = (cx - c.x) * s + (cy - c.y) * k; var hit = 0f; if (pushed > .002f) { val real = ran / dt.coerceAtLeast(.001f); hit = abs(c.v - real); c.v = if (abs(real) < abs(c.v)) real * .9f else c.v }
        c.x = cx; c.y = cy; c.head = nh + turn.coerceIn(-4f, 4f); c.spin += c.v * dt
        // the body leans out of the bend and nods; two wheels lean in
        val two = t == 8 || t == 9 || t == 14; val acc = ((c.v - was) / dt.coerceAtLeast(.001f)).coerceIn(-12f, 12f); c.roll += ((if (two) -side * .075f else side * .0085f).coerceIn(-.6f, .6f) - c.roll) * min(1f, dt * 5f); c.pitch += ((if (two) 0f else (-acc * .0045f).coerceIn(-.03f, .04f)) + (if (c.rough && a > 2f) (rnd.nextFloat() - .5f) * .03f else 0f) - c.pitch) * min(1f, dt * 6f)
        c.skid = if (c.rough || two) 0f else if (brake && a > 5f) 1f else ((abs(side) - 6.2f) / 1.5f).coerceIn(0f, 1f) * (if (a > 6f) 1f else 0f); c.dust = if (c.rough && a > 3f) min(1f, a / 10f) else if (c.skid > .5f && a > 8f) .5f else 0f
        for (m in men) { val dx = m.x - c.x; val dy = m.y - c.y; val u = dx * s + dy * k; val v = dx * k - dy * s; val lead = c.hl + .6f + max(0f, c.v) * .8f; if (u > -c.hl && u < lead && abs(v) < c.hw + .7f) { val e = if (v >= 0) 1f else -1f; at[0] = m.x + k * e * dt * 5f; at[1] = m.y - s * e * dt * 5f; cars(at, .27f, null); o.walls.push(at, .27f); m.x = at[0]; m.y = at[1]; m.pose = 0 } }   // people jump aside
        return hit }
    /** The nearest car one can get into. */
    fun near(x: Float, y: Float): SCar? { var b: SCar? = null; var bd = 1e9f; for (c in cars) { if (!c.parked && (c.v > 1.5f || c.type == StreetShapes.BUS || c.type == StreetShapes.MINIBUS || c.type == StreetShapes.TAXI)) continue; val dx = x - c.x; val dy = y - c.y; val d = hypot(dx, dy); if (d < c.hl + 1.6f && d < bd && abs(dx * c.cs - dy * c.sn) < c.hw + 1.3f) { bd = d; b = c } }; return b }
    /** The car is the player's from now on. */
    fun mine(c: SCar) { traffic.free(c); c.path = null; c.line = null; c.parked = false; c.tag = "mine"; c.mine = true; c.v = 0f; c.riders.clear(); c.blink = 0; c.door = 0f; c.open = false; drive = c }
    fun leave(c: SCar): FloatArray { val h = Math.toRadians(c.head.toDouble()); var best: FloatArray? = null; for (e in floatArrayOf(-1f, 1f)) { val p = floatArrayOf(c.x + cos(h).toFloat() * e * (c.hw + .5f), c.y - sin(h).toFloat() * e * (c.hw + .5f)); val q = p.copyOf(); body(q, .3f); if (w?.free(q[0], q[1]) != false && hypot(q[0] - p[0], q[1] - p[1]) < .8f) return q; if (best == null) best = q }; return best!! }
    /** Real buses as last heard. */
    fun live(l: List<SLive>) { wantLive = l }
    private companion object { val KINDS = intArrayOf(0, 1, 2, 3, 0, 5, 5, 1, 4, 6, 7, 8, 14, 9, 2, 10, 11, 11, 12, 13, 13, 10, 1, 0) }
}
