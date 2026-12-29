package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/** What stands where streets meet: the names of both on one post, a stop sign or a triangle for who comes from the smaller one; and the road works. */
internal object StreetCorners {
    fun lay(roads: List<SRoad>, signs: MutableList<SSign>, walls: SWalls, cx: Float, cy: Float, most: Int, close: (Float, Float, Float) -> Boolean, free: (Float, Float) -> Boolean, onRoad: (Float, Float, SRoad?, Float) -> Boolean, place: (Float, Float, Float) -> Boolean, solid: (Float, Float) -> SMesh, post: (Float, Float) -> Unit) {
        class Turn(val x: Float, val y: Float) { val l = ArrayList<FloatArray>(); val r = ArrayList<SRoad>() }; val turns = HashMap<Long, Turn>()
            for (r in roads) { if (r.name.isBlank() || r.p.size < 4) continue; val n = r.p.size / 2; for (i in 0 until n) { val x = r.p[i * 2]; val y = r.p[i * 2 + 1]; if (!close(x, y, 225f)) continue; val j = if (i + 1 < n) i + 1 else i - 1; val dx = r.p[j * 2] - x; val dy = r.p[j * 2 + 1] - y; val l = hypot(dx, dy); if (l < .3f) continue; val t = turns.getOrPut((floor(x * 2 + .5f).toLong() shl 32) xor (floor(y * 2 + .5f).toLong() and 0xffffffffL)) { Turn(x, y) }; if (t.r.none { it.name == r.name }) { t.r += r; t.l += floatArrayOf(dx / l, dy / l) } } }
            val said = HashMap<String, Int>(); for (t in turns.values.filter { it.r.size > 1 }.sortedBy { hypot(it.x - cx, it.y - cy) }) { val a = t.l[0]; val b = t.l[1]; val cr = a[0] * b[1] - a[1] * b[0]; if (abs(cr) < .35f) continue; val ra = t.r[0]; val rb = t.r[1]; var done = false
                for (e in floatArrayOf(1f, -1f)) for (f in floatArrayOf(1f, -1f)) { if (done) continue; val oa = (rb.w / 2 + 1f) / abs(cr); val ob = (ra.w / 2 + 1f) / abs(cr); val x = t.x + a[0] * oa * e + b[0] * ob * f; val y = t.y + a[1] * oa * e + b[1] * ob * f; if (!free(x, y) || onRoad(x, y, null, .3f) || !place(x, y, .35f)) continue
                    val ids = intArrayOf(-1, -1); for (i in 0..1) { val nm = t.r[i].name; ids[i] = said[nm] ?: if (signs.size < most - 3) signs.size.also { signs += SSign(nm, 0x17408F, 0xFFFFFF); said[nm] = it } else -1 }; if (ids[0] < 0 && ids[1] < 0) continue; done = true; val m = solid(x, y); m.post(x, y, .035f, 0f, 3.02f, 0x7A8086, K.PANEL); m.ball(x, y, 3.05f, .05f, .05f, .05f, 0x7A8086, K.PANEL, 8, 5); post(x, y)
                    for (i in 0..1) if (ids[i] >= 0) { val d = t.l[i]; val g = if (i == 0) e else f; val z = 2.42f + i * .31f; val hx = x + d[0] * .60f * g; val hy = y + d[1] * .60f * g; m.block(hx, hy, d[0], d[1], 1.16f, .03f, z - .015f, z + .285f, 0xE9ECEE, K.PANEL); for (q in floatArrayOf(-1f, 1f)) StreetWorld.sign(m, hx - d[1] * .022f * q, hy + d[0] * .022f * q, -d[1] * q, d[0] * q, .56f, z, .27f, ids[i]) }
                    val lo = if (ra.rank < rb.rank) 0 else if (rb.rank < ra.rank) 1 else -1; if (lo >= 0 && t.r[lo].cars) { val d = t.l[lo]; val o = t.r[lo].w / 2 + .8f; val far = t.r[1 - lo].w / 2 + 3.2f; val vx = -d[0]; val vy = -d[1]; val qx = t.x + d[0] * far + vy * o; val qy = t.y + d[1] * far - vx * o; if (free(qx, qy) && !onRoad(qx, qy, t.r[lo], .2f) && place(qx, qy, .3f)) StreetSigns(solid(qx, qy), walls, qx, qy, vx, vy).post(if (t.r[1 - lo].rank >= 3) 0 else 1) } } }
    }

    /** One road in seven is dug up somewhere: on the pavement beside the kerb, where there is room for it. */
    fun digs(roads: List<SRoad>, signs: MutableList<SSign>, walls: SWalls, most: Int, close: (Float, Float, Float) -> Boolean, free: (Float, Float) -> Boolean, onRoad: (Float, Float, SRoad?, Float) -> Boolean, place: (Float, Float, Float, Float, Float, Float) -> Boolean, solid: (Float, Float) -> SMesh) {
        var n = 0; for (r in roads) { if (n > 5) return; if (!r.cars || !r.walk || r.rank < 2 || r.p.size < 4 || StreetShapes.mix(r.id, 77) % 7 != 0) continue; var left = 14f + StreetShapes.mix(r.id, 78) % 30; var tries = 0; var done = false
            for (i in 0 until r.p.size / 2 - 1) { if (done) break; val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .3f) continue; val ux = dx / l; val uy = dy / l
                while (left < l - 4f && !done && tries < 40) { val at = left; left += 5f; tries++; for (e in floatArrayOf(1f, -1f)) { if (done) continue; val o = e * (r.w / 2 + 1.25f); val x = x0 + ux * at - uy * o; val y = y0 + uy * at + ux * o; if (!close(x, y, 215f)) continue
                    var open = true; for (a in floatArrayOf(-4.4f, -1.9f, 0f, 1.9f)) for (b in floatArrayOf(-.9f, 1.1f)) { val qx = x + ux * a - uy * b * e; val qy = y + uy * a + ux * b * e; if (!free(qx, qy) || onRoad(qx, qy, r, .1f)) open = false }
                    if (open && place(x, y, ux, uy, 3.2f, .9f)) { done = true; n++; dug(solid(x, y), walls, signs, most, x, y, -ux * e, -uy * e, r.id and 0xffff) } } }
                left -= l; if (left < 0f) left = 0f } } }

    fun dug(m: SMesh, walls: SWalls, signs: MutableList<SSign>, most: Int, x: Float, y: Float, ux: Float, uy: Float, s: Int) {
        val key = tr("ROAD WORKS", "YOL ÇALIŞMASI"); var id = signs.indexOfFirst { it.text == key }; if (id < 0 && signs.size < most) { id = signs.size; signs += SSign(key, 0xF2C21E, 0x15181C) }
        val at = id; val word: ((Float, Float, Float, Float, Float) -> Unit)? = if (at < 0) null else { a, b, nx, ny, z -> StreetWorld.sign(m, a, b, nx, ny, .70f, z, .35f, at) }
        StreetSigns(m, walls, x, y, ux, uy).works(s, word)
    }
}
