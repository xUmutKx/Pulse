package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** Someone inside a vehicle: where in it (right, ahead), and the steps still to go. [off] walks out, [seat] is the place taken (-1 stands). */
internal class SRider(val who: Int, val tint: Int, val tint2: Int, val size: Float) { var x = 0f; var y = 0f; var head = 0f; var seat = -1; var pose = 1; var phase = 0f; var pace = 0f; var off = false; val plan = FloatArray(10); var n = 0; var i = 0
    fun go(px: Float, py: Float) { plan[n * 2] = px; plan[n * 2 + 1] = py; n++ }
    fun clear() { n = 0; i = 0 } }
/** The player aboard a bus, a minibus or a taxi. */
internal class SRide(val car: SCar) { var x = 0f; var y = 0f; var seat = -1; var ring = false; var was = car.head }

/** Those who ride: passengers getting on and off at the doors, and the room there is to walk in a bus. */
internal class StreetRide(private val life: StreetLife, private val rnd: Random) { private val out = FloatArray(2)
    /** Where one can walk inside: from x, to x, from y, to y. */
    private val busRoom = arrayOf(floatArrayOf(-.17f, .17f, -4.25f, 5.0f), floatArrayOf(-.17f, .92f, 4.1f, 5.1f), floatArrayOf(-.95f, .95f, -1.2f, 1.0f)); private val miniRoom = arrayOf(floatArrayOf(.04f, .32f, -1.6f, 1.05f), floatArrayOf(.04f, .72f, .15f, .9f))
    private fun room(t: Int) = if (t == StreetShapes.BUS) busRoom else miniRoom
    fun walks(t: Int) = t == StreetShapes.BUS || t == StreetShapes.MINIBUS
    /** Keeps a place inside the vehicle: o is moved to the nearest one that is free to stand on. */
    fun keep(t: Int, o: FloatArray) { var bd = 1e9f; var bx = 0f; var by = 0f; for (r in room(t)) { val x = o[0].coerceIn(r[0], r[1]); val y = o[1].coerceIn(r[2], r[3]); val d = (x - o[0]) * (x - o[0]) + (y - o[1]) * (y - o[1]); if (d < bd) { bd = d; bx = x; by = y } }; o[0] = bx; o[1] = by }
    /** A place in the vehicle as a place in the town. */
    fun spot(c: SCar, x: Float, y: Float, o: FloatArray) { o[0] = c.x + c.cs * x + c.sn * y; o[1] = c.y - c.sn * x + c.cs * y }
    fun taken(c: SCar, s: Int): Boolean { for (r in c.riders) if (r.seat == s) return true; return life.ride?.let { it.car === c && it.seat == s } == true }
    private fun freeSeat(c: SCar): Int { val n = StreetVehicles.places(c.type).size; val a = rnd.nextInt(n); for (k in 0 until n) { val s = (a + k * 7) % n; if (!taken(c, s)) return s }; for (s in 0 until n) if (!taken(c, s)) return s; return -1 }
    private fun rider() = SRider(rnd.nextInt(7), StreetRooms.TOPS[rnd.nextInt(StreetRooms.TOPS.size)], StreetRooms.LOWS[rnd.nextInt(StreetRooms.LOWS.size)], .94f + rnd.nextFloat() * .1f)
    private fun put(c: SCar, r: SRider, s: Int) { val p = StreetVehicles.places(c.type)[s]; r.seat = s; r.x = p[0]; r.y = p[1]; r.head = p[2]; r.pose = 1; r.pace = 0f; r.clear() }
    /** Someone at the wheel, and people on the seats. */
    fun fill(c: SCar) { c.man = rnd.nextInt(7); c.riders.clear(); val n = when (c.type) { StreetShapes.BUS -> 4 + rnd.nextInt(11); StreetShapes.MINIBUS -> 2 + rnd.nextInt(6); StreetShapes.TAXI -> 0; StreetShapes.SCOOTER, StreetShapes.MOTO, StreetShapes.BIKE, StreetShapes.TRACTOR, StreetShapes.TRUCK -> 0; else -> if (rnd.nextInt(3) == 0) 1 else 0 }; for (k in 0 until n) { val s = freeSeat(c); if (s >= 0) c.riders += rider().also { put(c, it, s) } }
        if (c.type == StreetShapes.BUS) for (k in 0 until rnd.nextInt(3)) c.riders += rider().also { it.pose = 0; it.x = if (k % 2 == 0) -.6f else .55f; it.y = -.5f + k * .8f; it.head = if (k % 2 == 0) 90f else -80f } }

    fun step(dt: Float) { for (k in life.cars.indices) { val c = life.cars[k]; if (c.parked || !walks(c.type)) continue; c.busy = false; if (c.riders.isEmpty() && c.door < .02f || hypot(c.x - life.px, c.y - life.py) > 75f) continue
            if (c.door > .8f && c.open && !c.swapped) { c.swapped = true; swap(c) } else if (c.door < .05f) c.swapped = false
            var i = 0; while (i < c.riders.size) { val r = c.riders[i]; if (r.n > 0) { move(c, r, dt); if (r.off) c.busy = true; if (r.off && r.n == 0) { c.riders.removeAt(i); down(c, r); continue } } else if (r.pose == 0) { r.phase += dt; r.pace = 0f }; i++ }
            for (m in life.men) if (m.bus === c) c.busy = true } }
    /** The doors are open: some get off, those who wait here get on. */
    private fun swap(c: SCar) { val t = c.type; val ds = StreetVehicles.doors(t); val last = ds[ds.size - 1]; var n = min(rnd.nextInt(4), max(0, c.riders.size - 2)); for (r in c.riders) { if (n <= 0) break; if (r.n > 0 || rnd.nextInt(3) == 0) continue; n--; val dy = (last[0] + last[1]) / 2 + (rnd.nextFloat() - .5f) * .3f; val a = if (t == StreetShapes.BUS) 0f else .18f; r.off = true; r.seat = -1; r.pose = 0; r.clear(); r.go(a, r.y); r.go(a, dy); r.go(.75f, dy); r.go(c.hw + .7f, dy) }
        spot(c, c.hw + 1.5f, 1.5f, out); var on = 0; for (m in life.men) if (m.stop != null && m.bus == null && on < 4 && hypot(m.x - out[0], m.y - out[1]) < 11f && m.who < 20) { on++; m.bus = c; m.pose = 0 } }
    private fun down(c: SCar, r: SRider) { spot(c, r.x, r.y, out); val m = SWalker(r.who, r.tint, r.tint2, r.size, out[0], out[1], c.head + 90f); m.speed = 1.1f + rnd.nextFloat() * .4f; m.off = rnd.nextFloat(); m.dir = if (rnd.nextBoolean()) 1 else -1; if (life.join(m)) life.men += m }
    /** One who walks up to the open door and steps in; false once the bus has shut it. */
    fun boards(m: SWalker, c: SCar, dt: Float): Boolean { if (!c.open || c.door < .5f) return false; val d = StreetVehicles.doors(c.type)[0]; val dy = (d[0] + d[1]) / 2; val rx = (m.x - c.x) * c.cs - (m.y - c.y) * c.sn; val ry = (m.x - c.x) * c.sn + (m.y - c.y) * c.cs; val gx = if (abs(ry - dy) < .5f) c.hw - .1f else c.hw + .7f; val dx = gx - rx; val e = dy - ry; val l = hypot(dx, e)
        if (l < .3f && gx < c.hw) { val r = SRider(m.who, m.tint, m.tint2, m.size); r.x = rx; r.y = ry; r.pose = 0; r.phase = m.phase; r.head = -90f; val s = freeSeat(c); val a = if (c.type == StreetShapes.BUS) 0f else .18f; if (s >= 0) { val p = StreetVehicles.places(c.type)[s]; r.seat = s; r.go(a, dy); r.go(a, p[1]); r.go(p[0], p[1]) } else r.go(a, dy - 1.2f - rnd.nextFloat() * 2); c.riders += r; m.gone = true; return true }
        val v = min(1.5f, l * 3f) * dt; val ux = dx / l.coerceAtLeast(.01f); val uy = e / l.coerceAtLeast(.01f); m.x += (c.cs * ux + c.sn * uy) * v; m.y += (-c.sn * ux + c.cs * uy) * v; m.pace = 1.3f; m.phase += v * 4.6f; m.head += StreetShapes.turn(m.head, c.head + Math.toDegrees(atan2(ux, uy).toDouble()).toFloat()) * min(1f, dt * 7); return true }
    private fun move(c: SCar, r: SRider, dt: Float) { if (r.off && c.door < .5f && r.i >= 2) { r.pace = 0f; return }; val gx = r.plan[r.i * 2]; val gy = r.plan[r.i * 2 + 1]; val dx = gx - r.x; val dy = gy - r.y; val d = hypot(dx, dy); val v = 1.15f * dt; if (d <= v) { r.x = gx; r.y = gy; r.i++; if (r.i >= r.n) { r.clear(); r.pace = 0f; if (!r.off && r.seat >= 0) put(c, r, r.seat) }; return }
        val p = life.ride; if (p != null && p.car === c && !r.off && p.seat < 0 && hypot(r.x + dx / d * .4f - p.x, r.y + dy / d * .4f - p.y) < .42f && r.i < r.n - 1 && r.x * r.x < .1f) { r.pace = 0f; return }
        r.pose = 0; r.x += dx / d * v; r.y += dy / d * v; r.pace = 1.1f; r.phase += v * 4.6f; r.head += StreetShapes.turn(r.head, Math.toDegrees(atan2(dx, dy).toDouble()).toFloat()) * min(1f, dt * 8) }

    /** Which vehicle near by takes the player along, if any; [reach] how far away it may still be. */
    fun near(x: Float, y: Float, reach: Float): SCar? { var b: SCar? = null; var bd = 1e9f; for (c in life.cars) { if (c.parked || c.path == null || c.type != StreetShapes.BUS && c.type != StreetShapes.MINIBUS && c.type != StreetShapes.TAXI) continue; val dx = x - c.x; val dy = y - c.y; val u = dx * c.sn + dy * c.cs; val v = abs(dx * c.cs - dy * c.sn); if (v > c.hw + (if (reach > 5f) 7f else 2.6f) || u < -c.hl - 1.2f || u > c.hl + reach) continue; val d = max(0f, abs(u) - c.hl) + v; if (d < bd) { bd = d; b = c } }; return b }
    /** Asks a vehicle to pull in and wait. */
    fun hail(c: SCar) { if (c.hold > 0f) return; c.hold = 11f; c.holdAt = c.s + c.v * c.v / 5f + 1.5f; val r = life.net?.w?.roads?.getOrNull(c.road); if (r != null && c.line == null) { c.side = max(0f, r.w / 2 - c.hw - .35f - c.lane).coerceAtMost(1.6f); c.sideEnd = c.holdAt + 3f } }
    fun on(c: SCar): SRide { val r = SRide(c); if (walks(c.type)) { val d = StreetVehicles.doors(c.type)[0]; r.x = .55f; r.y = (d[0] + d[1]) / 2 } else { r.seat = 0; val p = StreetVehicles.places(c.type)[0]; r.x = p[0]; r.y = p[1] }; c.hold = min(c.hold, 1.6f); return r }
    /** A free seat at hand. */
    fun seat(r: SRide): Int { var b = -1; var bd = .95f; val l = StreetVehicles.places(r.car.type); for (i in l.indices) { val d = hypot(l[i][0] - r.x, l[i][1] - r.y); if (d < bd && !taken(r.car, i)) { bd = d; b = i } }; return b }
    fun sit(r: SRide, s: Int) { val p = StreetVehicles.places(r.car.type)[s]; r.seat = s; r.x = p[0]; r.y = p[1] }
    fun rise(r: SRide) { r.seat = -1; out[0] = r.x; out[1] = r.y; keep(r.car.type, out); r.x = out[0]; r.y = out[1] }
    /** Whether one can get off right now. */
    fun stands(c: SCar) = c.v < .3f && (c.door > .5f || !walks(c.type))
    /** Outside, before the nearest door. */
    fun off(r: SRide): FloatArray { val c = r.car; var y = -.6f; var bd = 1e9f; for (d in StreetVehicles.doors(c.type)) { val m = (d[0] + d[1]) / 2; if (abs(m - r.y) < bd) { bd = abs(m - r.y); y = m } }; spot(c, c.hw + .75f, y, out); val o = floatArrayOf(out[0], out[1]); life.body(o, .3f); return o }
}

/** The number plates of a place: a province's number and letters in Türkiye, elsewhere letters and numbers. */
internal object StreetPlates {
    private val AT = doubleArrayOf(34.0, 41.05, 28.95, 59.0, 40.98, 27.5, 6.0, 39.93, 32.85, 35.0, 38.42, 27.14, 1.0, 37.0, 35.32, 7.0, 36.9, 30.7, 16.0, 40.19, 29.06, 39.0, 41.73, 27.22, 22.0, 41.68, 26.56, 17.0, 40.15, 26.41, 41.0, 40.77, 29.94, 54.0, 40.77, 30.4, 55.0, 41.29, 36.33, 61.0, 41.0, 39.72, 42.0, 37.87, 32.48, 26.0, 39.77, 30.52, 27.0, 37.06, 37.38, 38.0, 38.73, 35.49, 48.0, 37.21, 28.36, 9.0, 37.85, 27.84, 10.0, 39.65, 27.88, 45.0, 38.61, 27.43, 33.0, 36.8, 34.63, 31.0, 36.2, 36.16, 44.0, 38.35, 38.31, 23.0, 38.67, 39.22, 25.0, 39.9, 41.27, 65.0, 38.5, 43.38, 21.0, 37.91, 40.23, 63.0, 37.16, 38.79, 58.0, 39.75, 37.02, 52.0, 40.98, 37.88, 67.0, 41.45, 31.79, 20.0, 37.78, 29.09)
    /** The nearest province's number, 0 outside the country. */
    fun town(lat: Double, lon: Double): Int { if (lat !in 35.8..42.2 || lon !in 25.6..44.9) return 0; var b = 0; var bd = 1e9; for (i in 0 until AT.size / 3) { val dx = (AT[i * 3 + 2] - lon) * .76; val dy = AT[i * 3 + 1] - lat; val d = dx * dx + dy * dy; if (d < bd) { bd = d; b = AT[i * 3].toInt() } }; return b }
    fun text(town: Int, r: Random, taxi: Boolean): String { val l = "ABCDEFGHJKLMNPRSTUVYZ"; fun s(n: Int) = String(CharArray(n) { l[r.nextInt(l.length)] })
        return if (town == 0) s(2) + " " + (100 + r.nextInt(900)) + " " + s(2) else "%02d ".format(town) + (if (taxi) "T" + s(1) else s(2 + r.nextInt(2))) + " " + (100 + r.nextInt(900)) }
}
