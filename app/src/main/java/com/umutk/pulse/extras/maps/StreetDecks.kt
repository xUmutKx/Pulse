package com.umutk.pulse.extras.maps

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Roads over roads: where the map has a bridge (or a short underpass) the upper road really goes up over the lower one, with ramps on both
 * sides. One drives up it, the traffic does too, and what passes under it is not in its way.
 */
internal class SFlyover(val p: FloatArray, val s: FloatArray, val w: Float, var from: Float, var to: Float, var up: Float, var down: Float) {
    private var x0 = p[0]; private var x1 = p[0]; private var y0 = p[1]; private var y1 = p[1]
    init { for (i in 0 until p.size / 2) { x0 = min(x0, p[i * 2]); x1 = max(x1, p[i * 2]); y0 = min(y0, p[i * 2 + 1]); y1 = max(y1, p[i * 2 + 1]) } }
    /** How high the road is, [d] metres along it: flat between [from] and [to], sloping down over [up] before and [down] after. */
    fun high(d: Float): Float { val t = when { d < from -> 1f - (from - d) / up; d > to -> 1f - (d - to) / down; else -> 1f }.coerceIn(0f, 1f); return top * t * t * (3 - 2 * t) }
    /** Its height in the middle; more where it goes over another bridge. */ var top = HIGH
    /** The nearest point of it to x, y: how far to the side, how far along, and which way it runs there. */
    fun find(x: Float, y: Float, o: FloatArray): Boolean {
        if (x < x0 - w || x > x1 + w || y < y0 - w || y > y1 + w) return false
        var best = w / 2 + 1.4f; var hit = false
        for (i in 0 until p.size / 2 - 1) {
            val ax = p[i * 2]; val ay = p[i * 2 + 1]; val dx = p[i * 2 + 2] - ax; val dy = p[i * 2 + 3] - ay; val l = s[i + 1] - s[i]; if (l < .05f) continue
            val t = (((x - ax) * dx + (y - ay) * dy) / (l * l)).coerceIn(0f, 1f); val d = hypot(x - ax - dx * t, y - ay - dy * t)
            if (d < best) { best = d; hit = true; o[0] = d; o[1] = s[i] + l * t; o[2] = dx / l; o[3] = dy / l; o[4] = ax + dx * t; o[5] = ay + dy * t }
        }
        return hit
    }
    companion object { const val HIGH = 5.2f; const val RAMP = 42f }
}

internal class SFlyovers(val all: List<SFlyover>) {
    private val o = FloatArray(6)
    /** How far over the ground something at x, y heading hx, hy (east, north) runs: 0 under a bridge, for it crosses it. */
    @Synchronized fun rise(x: Float, y: Float, hx: Float, hy: Float): Float { for (d in all) if (d.find(x, y, o) && abs(hx * o[2] + hy * o[3]) > .8f) return d.high(o[1]); return 0f }
    /** Whether a lifted stretch goes over this spot (no lamp or tree is put there). */
    @Synchronized fun covers(x: Float, y: Float): Boolean { for (d in all) if (d.find(x, y, o) && d.high(o[1]) > .2f) return true; return false }
    /** The stretch one gets on to from x, y: only at the foot of a ramp, one does not jump up from under it. */
    @Synchronized fun foot(x: Float, y: Float): SFlyover? = all.firstOrNull { it.find(x, y, o) && o[0] <= it.w / 2 && it.high(o[1]).let { h -> h > .01f && h < 1.1f } }
    /** How high [d] is at x, y; keeps x, y between its parapets while high up (put into [at]). Below 0: one has left it. */
    @Synchronized fun hold(d: SFlyover, x: Float, y: Float, side: Float, at: FloatArray): Float {
        at[0] = x; at[1] = y
        if (!d.find(x, y, o)) return -1f
        val h = d.high(o[1]); if (h <= .01f) return -1f
        val most = d.w / 2 - side
        if (h > 1.5f && o[0] > most && o[0] > .01f) { val f = max(0f, most) / o[0]; at[0] = o[4] + (x - o[4]) * f; at[1] = o[5] + (y - o[5]) * f }
        return h
    }

    companion object {
        val NONE = SFlyovers(emptyList())
        fun length(p: FloatArray): Float { var l = 0f; for (i in 0 until p.size / 2 - 1) l += hypot(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]); return l }

        /** Where two roads cross in the middle of both: how far along [a], or below 0; only at an angle wide enough to pass under. */
        private fun crossing(a: SRoad, b: SRoad): Float {
            var run = 0f
            for (i in 0 until a.p.size / 2 - 1) {
                val ax = a.p[i * 2]; val ay = a.p[i * 2 + 1]; val rx = a.p[i * 2 + 2] - ax; val ry = a.p[i * 2 + 3] - ay; val l = hypot(rx, ry); if (l < .05f) continue
                for (j in 0 until b.p.size / 2 - 1) {
                    val bx = b.p[j * 2]; val by = b.p[j * 2 + 1]; val qx = b.p[j * 2 + 2] - bx; val qy = b.p[j * 2 + 3] - by; val m = hypot(qx, qy); if (m < .05f) continue
                    val den = rx * qy - ry * qx; if (abs(den) < .65f * l * m) continue
                    val t = ((bx - ax) * qy - (by - ay) * qx) / den; val u = ((bx - ax) * ry - (by - ay) * rx) / den
                    if (t in 0f..1f && u in 0f..1f) {
                        // a meeting at the end of either is a junction, not a crossing
                        fun end(r: SRoad, x: Float, y: Float) = hypot(x - r.p[0], y - r.p[1]) < 2f || hypot(x - r.p[r.p.size - 2], y - r.p[r.p.size - 1]) < 2f
                        val x = ax + rx * t; val y = ay + ry * t
                        if (!end(b, x, y) && !(end(a, x, y) && run + l * t < 2f)) return run + l * t
                    }
                }
                run += l
            }
            return -1f
        }

        /** The road's line made longer at both ends with what goes straight on from there, until [before] and [after] metres are had. */
        private fun longer(a: SRoad, roads: List<SRoad>, at: Float, need: Float): Pair<FloatArray, Float> {
            var p = a.p; var s = at
            val used = HashSet<SRoad>().apply { add(a) }
            for (end in 0..1) {
                var guard = 0
                while (guard++ < 12 && (if (end == 0) s else length(p) - s) < need) {
                    val n = p.size / 2
                    val ex = if (end == 0) p[0] else p[n * 2 - 2]; val ey = if (end == 0) p[1] else p[n * 2 - 1]
                    val fx = ex - (if (end == 0) p[2] else p[n * 2 - 4]); val fy = ey - (if (end == 0) p[3] else p[n * 2 - 3]); val fl = hypot(fx, fy).coerceAtLeast(.01f)
                    var best: FloatArray? = null; var straight = .55f; var road: SRoad? = null
                    for (r in roads) {
                        if (r in used || !r.cars) continue
                        val k = r.p.size / 2
                        for (rev in 0..1) {
                            val sx = if (rev == 0) r.p[0] else r.p[k * 2 - 2]; val sy = if (rev == 0) r.p[1] else r.p[k * 2 - 1]
                            if (hypot(sx - ex, sy - ey) > 1.2f) continue
                            val q = if (rev == 0) r.p else FloatArray(r.p.size) { i -> r.p[(k - 1 - i / 2) * 2 + i % 2] }
                            val dx = q[2] - q[0]; val dy = q[3] - q[1]; val l = hypot(dx, dy).coerceAtLeast(.01f)
                            val dot = (dx * fx + dy * fy) / (l * fl)
                            if (dot > straight) { straight = dot; best = q; road = r }
                        }
                    }
                    val q = best ?: break
                    used.add(road!!)
                    val k = q.size / 2
                    val joined = FloatArray((n + k - 1) * 2)
                    if (end == 1) { p.copyInto(joined); q.copyInto(joined, n * 2, 2) } else {
                        for (i in 1 until k) { joined[(k - 1 - i) * 2] = q[i * 2]; joined[(k - 1 - i) * 2 + 1] = q[i * 2 + 1] }
                        p.copyInto(joined, (k - 1) * 2); s += length(q)
                    }
                    p = joined
                }
            }
            return p to s
        }

        fun make(roads: List<SRoad>, bridges: Set<Int>, tunnels: Set<Int>): SFlyovers {
            val out = ArrayList<SFlyover>()
            val cars = roads.filter { it.cars && it.p.size >= 4 }
            fun add(upper: SRoad, lower: SRoad, at: Float) {
                if (out.size >= 24) return
                val flat = lower.w / 2 + 3.5f
                val (p, c) = longer(upper, cars, at, flat + SFlyover.RAMP)
                val len = length(p)
                val up = min(SFlyover.RAMP, c - flat); val down = min(SFlyover.RAMP, len - c - flat)
                // too little room for a ramp: it stays level with the other one
                if (up < 16f || down < 16f) return
                val s = FloatArray(p.size / 2); for (i in 1 until s.size) s[i] = s[i - 1] + hypot(p[i * 2] - p[i * 2 - 2], p[i * 2 + 1] - p[i * 2 - 1])
                val deck = SFlyover(p, s, upper.w, c - flat, c + flat, up, down)
                // the same road crossing two close by: one longer bridge
                val x = FloatArray(6)
                for (d in out) {
                    var px = p[0]; var py = p[1]
                    for (i in 0 until p.size / 2 - 1) { if (s[i + 1] >= c) { val t = (c - s[i]) / (s[i + 1] - s[i]).coerceAtLeast(.01f); px = p[i * 2] + (p[i * 2 + 2] - p[i * 2]) * t; py = p[i * 2 + 1] + (p[i * 2 + 3] - p[i * 2 + 1]) * t; break } }
                    if (d.find(px, py, x) && d.high(x[1]) > 1f) { d.from = min(d.from, x[1] - flat); d.to = max(d.to, x[1] + flat); return }
                }
                // two bridges never run into each other: what goes on along the same line is one longer bridge, what crosses goes over the other
                var q = max(0f, c - flat - up); val stop = min(len, c + flat + down); var i = 0
                while (q <= stop) { while (i < s.size - 2 && s[i + 1] < q) i++; val l = (s[i + 1] - s[i]).coerceAtLeast(.01f); val t = ((q - s[i]) / l).coerceIn(0f, 1f); val ux = (p[i * 2 + 2] - p[i * 2]) / l; val uy = (p[i * 2 + 3] - p[i * 2 + 1]) / l; val x1 = p[i * 2] + ux * l * t; val y1 = p[i * 2 + 1] + uy * l * t; val mine = deck.high(q)
                    if (mine > .05f) for (d in out) if (d.find(x1, y1, x) && d.high(x[1]) > .05f) { if (abs(ux * x[2] + uy * x[3]) > .8f) { if (x[0] > 3f) continue
                                // the same road: its bridge reaches on as far as this crossing, when the crossing lies on it
                                val e = FloatArray(6); var px = p[0]; var py = p[1]; for (k in 0 until s.size - 1) if (s[k + 1] >= c) { val v = (c - s[k]) / (s[k + 1] - s[k]).coerceAtLeast(.01f); px = p[k * 2] + (p[k * 2 + 2] - p[k * 2]) * v; py = p[k * 2 + 1] + (p[k * 2 + 3] - p[k * 2 + 1]) * v; break }
                                val end = d.s[d.s.size - 1]; if (d.find(px, py, e) && e[0] < 3f && e[1] - flat > 16f && end - e[1] - flat > 16f) { d.from = min(d.from, e[1] - flat); d.to = max(d.to, e[1] + flat); d.up = min(SFlyover.RAMP, d.from); d.down = min(SFlyover.RAMP, end - d.to) }; return }
                            // across another one: over it where both are high and the ramps are long enough, else it is left out
                            if (mine < 3f || d.high(x[1]) < 3f || up < 30f || down < 30f || d.top > SFlyover.HIGH) return; deck.top = max(deck.top, d.top + SFlyover.HIGH) }
                    q += 2.5f }
                out += deck
            }
            for (a in cars) {
                if (a.id in bridges) for (b in cars) { if (b === a || b.id in bridges) continue; val at = crossing(a, b); if (at >= 0f) { add(a, b, at); break } }
                if (a.id in tunnels) for (b in cars) { if (b === a || b.id in tunnels) continue; val at = crossing(b, a); if (at >= 0f) add(b, a, at) }
            }
            return SFlyovers(out)
        }
    }
}
