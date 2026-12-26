package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The roofs of Paris: a steep slope of slate or zinc all round the house with windows in it, a flatter one of zinc above, and the long chimneys with their row of pots. */
internal object StreetMansard {
    val SLATE = intArrayOf(0x555C66, 0x4C535D, 0x606771, 0x59626B, 0x687079); val ZINC = intArrayOf(0x8D959C, 0x9AA1A6, 0x838C94, 0xA3A8AB)
    /** Whether a house is covered like that. */
    fun kind(front: Int) = front >= 0 && StreetFronts.ALL[front].let { it.top == 6 && it.name != "Gümüşsuyu" || front >= StreetFronts.PARIS && it.top != 3 }
    fun on(b: SBuilding) = kind(b.front) && b.kind != "church" && b.area in 34f..6000f && b.height > 6f && b.p.size in 6..56

    /** The outline [p] drawn in by [d], or null where the house is too narrow for that. */
    fun inset(p: FloatArray, d: Float): FloatArray? { val n = p.size / 2; var a = 0f; for (i in 0 until n) { val j = (i + 1) % n; a += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }; val s = if (a > 0) 1f else -1f; val o = FloatArray(n * 2)
        for (i in 0 until n) { val h = (i + n - 1) % n; val j = (i + 1) % n; val ax = p[i * 2] - p[h * 2]; val ay = p[i * 2 + 1] - p[h * 2 + 1]; val bx = p[j * 2] - p[i * 2]; val by = p[j * 2 + 1] - p[i * 2 + 1]; val la = hypot(ax, ay); val lb = hypot(bx, by); if (la < .05f || lb < .05f) return null
            val nx = (-ay / la - by / lb) * s; val ny = (ax / la + bx / lb) * s; val q = nx * nx + ny * ny; if (q < .35f) return null; val k = d * 2 / q; o[i * 2] = p[i * 2] + nx * k; o[i * 2 + 1] = p[i * 2 + 1] + ny * k }
        for (i in 0 until n) { val j = (i + 1) % n; if ((o[j * 2] - o[i * 2]) * (p[j * 2] - p[i * 2]) + (o[j * 2 + 1] - o[i * 2 + 1]) * (p[j * 2 + 1] - p[i * 2 + 1]) <= 0f) return null
            for (e in 0 until n) { val f = (e + 1) % n; if (StreetShapes.dist(o[i * 2], o[i * 2 + 1], p[e * 2], p[e * 2 + 1], p[f * 2], p[f * 2 + 1]) < d * .82f) return null } }
        return o }
    /** The outline without corners that hardly turn and walls too short to matter. */
    fun plain(p: FloatArray): FloatArray { val l = ArrayList<Float>(); val n = p.size / 2; for (i in 0 until n) { val h = (i + n - 1) % n; val j = (i + 1) % n; if (hypot(p[j * 2] - p[i * 2], p[j * 2 + 1] - p[i * 2 + 1]) < .3f && n - l.size / 2 > 4) continue; val ax = p[i * 2] - p[h * 2]; val ay = p[i * 2 + 1] - p[h * 2 + 1]; val bx = p[j * 2] - p[i * 2]; val by = p[j * 2 + 1] - p[i * 2 + 1]; if (abs(ax * by - ay * bx) < .03f * hypot(ax, ay) * hypot(bx, by) && ax * bx + ay * by > 0) continue; l += p[i * 2]; l += p[i * 2 + 1] }; return if (l.size >= 6) l.toFloatArray() else p }

    /** Whether the outline of [b] will take such a roof. */
    fun fits(b: SBuilding): Boolean { if (!on(b)) return false; val p = plain(b.p); return inset(p, 1.05f) != null || inset(p, .55f) != null }
    /** Lays the roof; false when the outline will not take one, then the house stays flat. [near] is where the windows and chimneys go. */
    fun lay(b: SBuilding, m: SMesh, near: SMesh?): Boolean { val p = plain(b.p); val n = p.size / 2; val s = b.skin; val h = b.height; var d = 1.05f; var a = inset(p, d); if (a == null) { d = .55f; a = inset(p, d) }; if (a == null) return false
        val z = h + 2.35f + s % 4 * .22f; val metal = s / 5 % 4 == 0; val c = if (metal) ZINC[s / 7 % 4] else SLATE[s / 7 % 5]; val zc = ZINC[s / 11 % 4]; val sl = z - h
        for (i in 0 until n) { val j = (i + 1) % n; m.quad(p[i * 2], p[i * 2 + 1], h + .02f, p[j * 2], p[j * 2 + 1], h + .02f, a[j * 2], a[j * 2 + 1], z, a[i * 2], a[i * 2 + 1], z, c, if (metal) K.SIDING else K.TILE, 0f, 0f, hypot(p[j * 2] - p[i * 2], p[j * 2 + 1] - p[i * 2 + 1]), sl) }
        // the flatter part, as far in as the house allows
        var top: FloatArray? = null; var q = 0f; for (e in floatArrayOf(4.2f, 2.8f, 1.6f)) { top = inset(a, e); if (top != null) { q = e; break } }
        if (top != null) { val t = z + q * .24f; for (i in 0 until n) { val j = (i + 1) % n; m.quad(a[i * 2], a[i * 2 + 1], z, a[j * 2], a[j * 2 + 1], z, top[j * 2], top[j * 2 + 1], t, top[i * 2], top[i * 2 + 1], t, zc, K.SIDING, 0f, 0f, hypot(a[j * 2] - a[i * 2], a[j * 2 + 1] - a[i * 2 + 1]), q) }; m.fill(top, t, zc, K.PANEL) } else m.fill(a, z, zc, K.PANEL)
        if (near == null) return true
        var sum = 0f; for (i in 0 until n) { val j = (i + 1) % n; sum += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }; val o = if (sum > 0) 1f else -1f
        val pale = StreetFronts.ALL[b.front].trim; val kind = s / 13 % 4
        for (i in 0 until n) { val j = (i + 1) % n; val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val l = hypot(p[j * 2] - x0, p[j * 2 + 1] - y0); if (l < 2.6f) continue; val ux = (p[j * 2] - x0) / l; val uy = (p[j * 2 + 1] - y0) / l; val nx = uy * o; val ny = -ux * o; val g = max(1, (l / (2.5f + s % 3 * .35f)).toInt())
            // a gutter's edge along the foot and the crest
            near.block((x0 + p[j * 2]) / 2 + nx * .05f, (y0 + p[j * 2 + 1]) / 2 + ny * .05f, ux, uy, l, .22f, h - .02f, h + .16f, zc, K.PLASTER); near.limb(a[i * 2], a[i * 2 + 1], z + .02f, a[j * 2], a[j * 2 + 1], z + .02f, .07f, .07f, .07f, .07f, 5, zc, K.PLASTER, false)
            if (g <= 14) for (k in 0 until g) { val u = l * (k + .5f) / g; val w = .52f; val zb = h + .30f; val zt = zb + 1.42f; val deep = d * .92f
                fun x(e: Float, v: Float) = x0 + ux * (u + e) + nx * v
                fun y(e: Float, v: Float) = y0 + uy * (u + e) + ny * v
                near.block(x(0f, -deep / 2), y(0f, -deep / 2), ux, uy, w * 2, deep, zb, zt, if (metal) zc else pale, K.PLASTER); near.block(x(0f, .015f), y(0f, .015f), ux, uy, w * 1.4f, .03f, zb + .14f, zt - .12f, 0x3A4650, K.GLASS); near.block(x(0f, .034f), y(0f, .034f), ux, uy, .05f, .02f, zb + .14f, zt - .12f, 0xEFEAE0, K.PLASTER)
                when (kind) { 0 -> near.block(x(0f, -deep / 2 + .05f), y(0f, -deep / 2 + .05f), ux, uy, w * 2 + .2f, deep + .14f, zt, zt + .09f, zc, K.PLASTER)
                    1, 3 -> for (e in 0 until 6) { val t0 = PI.toFloat() * e / 6; val t1 = PI.toFloat() * (e + 1) / 6; val r = w + .09f; near.quad(x(cos(t1) * -r, .08f), y(cos(t1) * -r, .08f), zt + sin(t1) * r * .55f, x(cos(t0) * -r, .08f), y(cos(t0) * -r, .08f), zt + sin(t0) * r * .55f, x(cos(t0) * -r, -deep), y(cos(t0) * -r, -deep), zt + sin(t0) * r * .55f, x(cos(t1) * -r, -deep), y(cos(t1) * -r, -deep), zt + sin(t1) * r * .55f, zc, K.PLASTER); near.quad(x(cos(t0) * -r, .02f), y(cos(t0) * -r, .02f), zt, x(cos(t1) * -r, .02f), y(cos(t1) * -r, .02f), zt, x(cos(t1) * -r, .02f), y(cos(t1) * -r, .02f), zt + sin(t1) * r * .55f, x(cos(t0) * -r, .02f), y(cos(t0) * -r, .02f), zt + sin(t0) * r * .55f, pale, K.PLASTER) }
                    else -> { val r = w + .1f; val up = .42f; for (e in floatArrayOf(-1f, 1f)) near.quad(x(e * r, .1f), y(e * r, .1f), zt, x(0f, .1f), y(0f, .1f), zt + up, x(0f, -deep), y(0f, -deep), zt + up, x(e * r, -deep), y(e * r, -deep), zt, c, K.PLASTER); near.quad(x(-r, .03f), y(-r, .03f), zt, x(r, .03f), y(r, .03f), zt, x(.01f, .03f), y(.01f, .03f), zt + up, x(-.01f, .03f), y(-.01f, .03f), zt + up, pale, K.PLASTER) } } } }
        // the chimneys: long flat stacks across the house at its party walls, pots of clay in a row
        val lg = StreetWorld.longest(b); val ux = lg[2]; val uy = lg[3]; val lx = lg[4] / 2; val ly = lg[5] / 2; for (e in if (s % 3 == 0) floatArrayOf(-.86f, .1f, .86f) else floatArrayOf(-.86f, .86f)) { val v = ly * (if (s / 3 % 2 == 0) .25f else -.25f); val cx = lg[0] + ux * lx * e - uy * v; val cy = lg[1] + uy * lx * e + ux * v; val w = min(2.6f, ly * .7f); if (!b.has(cx, cy) || !b.has(cx - uy * w / 2, cy + ux * w / 2) || !b.has(cx + uy * w / 2, cy - ux * w / 2)) continue
            val t = z + 1.9f + s % 5 * .15f; near.block(cx, cy, -uy, ux, w, .42f, h, t, if (s / 17 % 2 == 0) 0xB9A78F else 0xA0674F, if (s / 17 % 2 == 0) K.PLASTER else K.BRICK); near.block(cx, cy, -uy, ux, w + .12f, .54f, t, t + .1f, 0xC9BFAE, K.PLASTER); val pots = max(2, (w / .42f).toInt()); for (k in 0 until pots) { val u = (k - (pots - 1) / 2f) * w / pots; near.limb(cx - uy * u, cy + ux * u, t + .1f, cx - uy * u, cy + ux * u, t + .62f, .12f, .12f, .085f, .085f, 6, 0xC0714E, K.PLASTER, false) } }
        return true }
}

/** Great churches of Paris, each built by measure. */
internal object StreetParis {
    private fun r(x: Float, y: Float, hx: Float, hy: Float) = floatArrayOf(x, y, hx, hy)
    val all: List<SFamed> by lazy { listOf(
        SFamed("Notre-Dame de Paris", 48.8530239, 2.3498181, 116.5f, 80f, listOf(r(0f, 0f, 27f, 68f)), listOf(r(0f, 0f, 20f, 58f), r(0f, 8f, 25f, 8f))) {
            val c = 0xCFC3A8; val t = 0xE2D8C2; val lead = 0x5E6B72
            fun pin(x: Float, y: Float, z: Float, h: Float) { m.box(x, y, .9f, .9f, z, z + h * .5f, t, K.MARBLE); m.limb(x, y, z + h * .5f, x, y, z + h, .72f, .72f, .03f, .03f, 4, t, K.MARBLE, false) }
            // the chapels and aisles, the nave above them, the arms, the round end
            block(0f, 3f, 40f, 98f, -5f, 10f, c); rows(0f, 3f, 40f, 98f, 0, 17, 3.2f, 5.6f, 1.6f, t, true); block(0f, 3f, 41f, 99f, 10f, 10.6f, t, K.MARBLE); block(0f, 3f, 28f, 98f, 10f, 20f, c); rows(0f, 3f, 28f, 98f, 0, 17, 2.4f, 4.6f, 12f, t, true); block(0f, 3f, 28.8f, 98f, 20f, 20.5f, t, K.MARBLE)
            block(0f, 3f, 14.5f, 98f, 20f, 33f, c); rows(0f, 3f, 14.5f, 98f, 0, 17, 2.9f, 6.4f, 21.5f, t, true); block(0f, 3f, 15.6f, 98.6f, 33f, 34.2f, t, K.LACE)
            for (z in listOf(floatArrayOf(20f, 10f), floatArrayOf(14f, 20f), floatArrayOf(7.25f, 33f))) { tube(0f, 52f, z[0], z[0], if (z[1] == 10f) -5f else z[1] - 13f, z[1], 16, c, K.ASHLAR, lid = true); tube(0f, 52f, z[0] + .4f, z[0] + .4f, z[1], z[1] + .6f, 16, t, K.MARBLE, lid = true) }
            ring(0f, 52f, 20.05f, 13, 3f, 5.4f, 1.6f, -.15f, PI.toFloat() + .3f); ring(0f, 52f, 14.05f, 11, 2.2f, 4.4f, 11.6f, -.1f, PI.toFloat() + .2f); ring(0f, 52f, 7.3f, 7, 2.2f, 6.4f, 21.5f, 0f, PI.toFloat())
            // the roof of lead, steep, with the crossing's spire
            val rz = 34.2f; val rt = 44f; val hw = 7.2f; for (e in floatArrayOf(-1f, 1f)) m.quad(e * hw, -46f, rz, e * hw, 52f, rz, 0f, 52f, rt, 0f, -46f, rt, lead, K.LEAD, 0f, 0f, 98f, 12f); for (i in 0 until 8) { val a = PI.toFloat() * i / 8; val b = PI.toFloat() * (i + 1) / 8; m.quad(cos(a) * hw, 52f + sin(a) * hw, rz, cos(b) * hw, 52f + sin(b) * hw, rz, .01f, 52f, rt, -.01f, 52f, rt, lead, K.LEAD, 0f, 0f, 3f, 12f) }
            hall(0f, 8f, 49f, 14.5f, -5f, 33f, c, trim = t); for (e in floatArrayOf(-1f, 1f)) { arch(e * 24.6f, 8f, e, 0f, 4.4f, 8f, .4f, 0x4A3A2C, K.FLAT, t, true); rose(e * 24.7f, 8f, e, 0f, 19.5f, 5.6f, t); for (y in floatArrayOf(-1f, 1f)) { tube(e * 24.4f, 8f + y * 7f, 1.3f, 1.3f, 0f, 36f, 8, c, K.ASHLAR); pin(e * 24.4f, 8f + y * 7f, 36f, 6f) }
                for (y in floatArrayOf(-1f, 1f)) m.quad(0f, 8f + y * 7f, 33f, e * 24.5f, 8f + y * 7f, 33f, e * 24.5f, 8f, 43f, 0f, 8f, 43f, lead, K.LEAD, 0f, 0f, 24f, 12f); m.quad(e * 24.4f, 1f, 33f, e * 24.4f, 15f, 33f, e * 24.4f, 8.02f, 43f, e * 24.4f, 7.98f, 43f, c, K.ASHLAR) }
            tube(0f, 8f, 2.6f, 2.3f, 42f, 52f, 8, lead, K.LEAD); ring(0f, 8f, 2.5f, 8, 1.1f, 5f, 44f); tube(0f, 8f, 2.3f, .06f, 52f, 94f, 8, lead, K.LEAD); m.post(0f, 8f, .08f, 93f, 96f, 0xD9B45A, K.GILT, 6); for (i in 0 until 8) { val a = i * .7854f; pin(cos(a) * 3f, 8f + sin(a) * 3f, 46f, 9f) }
            // the buttresses that fly from the piers to the nave
            val step = if (fine) 1 else 2; for (e in floatArrayOf(-1f, 1f)) { var i = 0; while (i < 17) { val y = -44f + i * 5.9f; i += step; if (abs(y - 8f) < 8f) continue; block(e * 21f, y, 2.4f, 1.3f, -5f, 21f, c); pin(e * 21f, y, 21f, 6.4f); for (k in 0 until 5) { val u = k / 5f; val v = (k + 1) / 5f
                fun q(w: Float) = 20.2f - 13f * w
                fun z(w: Float) = 17.5f + 10.5f * sin(w * PI.toFloat() * .42f)
                m.limb(e * q(u), y, z(u), e * q(v), y, z(v), .4f, .55f, .4f, .55f, 4, t, K.MARBLE, false) } } }
            for (i in 0 until 9) { val a = PI.toFloat() * (i + .5f) / 9; val cx = cos(a); val cy = sin(a); block(cx * 21f, 52f + cy * 21f, 1.6f, 1.6f, -5f, 20f, c); pin(cx * 21f, 52f + cy * 21f, 20f, 6f); for (k in 0 until 4) { val u = k / 4f; val v = (k + 1) / 4f
                fun q(w: Float) = 20.4f - 13f * w
                fun z(w: Float) = 16.5f + 11.5f * sin(w * PI.toFloat() * .42f)
                m.limb(cx * q(u), 52f + cy * q(u), z(u), cx * q(v), 52f + cy * q(v), z(v), .4f, .5f, .4f, .5f, 4, t, K.MARBLE, false) } }
            // the west front: three doors, the kings, the rose, the gallery, two towers
            val f = -46f - 13f; block(0f, -52.5f, 41f, 13f, -5f, 43f, c); for (x in floatArrayOf(-13.6f, 0f, 13.6f)) { for (k in 0 until 3) arch(x, f - .06f - k * .02f, 0f, -1f, 7.4f - k * 1.2f, 9.4f - k * .9f, .3f, if (k == 2) 0x5A2E20 else 0xBDB096, K.FLAT, t, true) }
            for (x in floatArrayOf(-20f, -6.9f, 6.9f, 20f)) { block(x, f - .5f, 2.4f, 2.6f, -5f, 43f, c); for (z in floatArrayOf(15f, 21f, 34f, 43f)) block(x, f - .5f, 2.8f, 3f, z - .5f, z, t, K.MARBLE) }
            block(0f, f - .3f, 40f, 1.2f, 15f, 15.6f, t, K.MARBLE); for (i in 0 until 28) { val x = -19f + i * 1.407f; if (abs(abs(x) - 6.9f) < 1.4f) continue; m.limb(x, f - .5f, 15.7f, x, f - .5f, 18.9f, .38f, .3f, .26f, .22f, 6, t, K.MARBLE, false); m.ball(x, f - .5f, 19.2f, .26f, .26f, .32f, t, K.MARBLE, 6, 4) }; block(0f, f - .35f, 40f, 1.4f, 20f, 21f, t, K.LACE)
            rose(0f, f, 0f, -1f, 28f, 5.3f, t); for (x in floatArrayOf(-15.4f, -11.6f, 11.6f, 15.4f)) arch(x, f, 0f, -1f, 2.9f, 8f, 22.4f, rim = t, point = true); block(0f, f - .2f, 41f, 1.6f, 34f, 35f, t, K.MARBLE); for (i in 0 until 22) { val x = -19.4f + i * 1.85f; m.post(x, f - .5f, .16f, 35f, 41f, t, K.MARBLE, 6) }; row(-20f, f, 20f, f, 11, 2.8f, 5.6f, 35.2f, t, true, K.FLAT); block(0f, -52.5f, 42f, 14f, 42.6f, 43.4f, t, K.MARBLE); block(0f, -52.5f, 42f, 14f, 43.4f, 44.6f, t, K.LACE)
            for (e in floatArrayOf(-1f, 1f)) { block(e * 13.4f, -52.5f, 13.4f, 12.6f, 43f, 66f, c); rows(e * 13.4f, -52.5f, 13.4f, 12.6f, 2, 2, 2.9f, 17f, 45f, t, true, K.FLAT); for (a in floatArrayOf(-1f, 1f)) for (b in floatArrayOf(-1f, 1f)) { tube(e * 13.4f + a * 6.7f, -52.5f + b * 6.3f, 1.25f, 1.1f, 43f, 67f, 8, c, K.ASHLAR); pin(e * 13.4f + a * 6.7f, -52.5f + b * 6.3f, 67f, 3.2f) }; block(e * 13.4f, -52.5f, 14.8f, 14f, 66f, 66.8f, t, K.MARBLE); block(e * 13.4f, -52.5f, 14.8f, 14f, 66.8f, 68.2f, t, K.LACE) }
        },
        SFamed("Sacré-Cœur", 48.8867046, 2.3431043, 9f, 62f, listOf(r(0f, 0f, 27f, 46f)), listOf(r(0f, 0f, 22f, 34f), r(0f, -39f, 13f, 6f))) {
            val c = 0xEFEBE1; val t = 0xF8F5EC; block(0f, 0f, 48f, 84f, -9f, .4f, 0xD8D2C4, K.SLAB); block(0f, 2f, 42f, 66f, 0f, 15f, c); rows(0f, 2f, 42f, 66f, 4, 8, 3f, 8f, 4f, t); block(0f, 2f, 43f, 67f, 15f, 15.8f, t, K.MARBLE); block(0f, 0f, 22f, 60f, 15f, 26f, c); rows(0f, 0f, 22f, 60f, 3, 8, 2f, 5f, 18f, t); block(0f, 0f, 23f, 61f, 26f, 27f, t, K.MARBLE); hip(0f, 0f, 22f, 60f, 27f, 6f, 0xDDD8CC, K.SLAB); block(0f, 0f, 44f, 22f, 0f, 27f, c); block(0f, 0f, 45f, 23f, 27f, 28f, t, K.MARBLE); tube(0f, 36f, 13f, 13f, 0f, 24f, 16, c, K.ASHLAR, lid = true); ring(0f, 36f, 13.05f, 9, 2.2f, 8f, 8f, 0f, PI.toFloat()); dome(0f, 36f, 24f, 13f, 9f, t, true, k = K.SLAB)
            // the great dome and the four small ones, tall like eggs
            fun egg(x: Float, y: Float, r: Float, z: Float, drum: Float, up: Float, n: Int) { tube(x, y, r * 1.08f, r * 1.08f, z, z + drum, n, c, K.ASHLAR, lid = true); ring(x, y, r * 1.09f, n / 2, r * .28f, drum * .7f, z + drum * .1f); tube(x, y, r * 1.18f, r * 1.18f, z + drum, z + drum + r * .12f, n, t, K.MARBLE, lid = true); val e = 9; for (i in 0 until e) { val a = i / e.toFloat(); val b = (i + 1) / e.toFloat(); 
                fun w(q: Float) = r * cos(q * PI.toFloat() / 2 * .93f)
                tube(x, y, w(a), w(b), z + drum + r * .12f + up * sin(a * PI.toFloat() / 2), z + drum + r * .12f + up * sin(b * PI.toFloat() / 2), n, t, K.SLAB) }
                val k = z + drum + r * .12f + up; tube(x, y, r * .22f, r * .2f, k - r * .1f, k + r * .5f, 8, c, K.ASHLAR); dome(x, y, k + r * .5f, r * .24f, r * .42f, t, true, k = K.SLAB) }
            egg(0f, 0f, 8.6f, 28f, 15f, 21f, 24); for (e in floatArrayOf(-1f, 1f)) for (g in floatArrayOf(-1f, 1f)) { block(e * 14.6f, g * 15f, 9f, 9f, 15f, 24f, c); egg(e * 14.6f, g * 15f, 4f, 24f, 6.5f, 10f, 16) }
            // the bell tower behind, the porch before
            block(0f, 48f, 9.4f, 9.4f, 0f, 58f, c); for (z in 0..3) rows(0f, 48f, 9.4f, 9.4f, 2, 2, 1.8f, 8f, 10f + z * 12f, t); hall(0f, 48f, 10f, 10f, 58f, 62f, c, trim = t); egg(0f, 48f, 4.2f, 62f, 5f, 11f, 16)
            block(0f, -39f, 27f, 12f, -9f, 14f, c); for (x in floatArrayOf(-8.4f, 0f, 8.4f)) arch(x, -45.05f, 0f, -1f, 5.6f, 7.4f, .5f, 0x4A4034, K.FLAT, t); block(0f, -39f, 28f, 13f, 14f, 15f, t, K.MARBLE); arch(0f, -33.1f, 0f, -1f, 9f, 11f, 15.2f, rim = t); for (e in floatArrayOf(-1f, 1f)) { block(e * 10.6f, -42f, 4.6f, 2f, 15f, 17f, t, K.MARBLE); m.ball(e * 10.6f, -42f, 18.6f, .8f, 1.7f, 1.4f, 0x7FA08C, K.COPPER, 10, 6); m.limb(e * 10.6f, -42.4f, 19.4f, e * 10.6f, -42.4f, 21.4f, .5f, .6f, .3f, .3f, 8, 0x7FA08C, K.COPPER, false); m.ball(e * 10.6f, -42.4f, 21.8f, .35f, .35f, .42f, 0x7FA08C, K.COPPER, 8, 5) }
            for (i in 0 until 14) block(0f, -47f - i * .8f, 34f, 12f, -9f, .2f - i * .5f, 0xDAD5C8, K.SLAB)
        }) }
    /** A round window: rays and petals of stone before dark glass. */
    private fun MarkMaker.rose(x: Float, y: Float, nx: Float, ny: Float, z: Float, r: Float, t: Int) { val tx = -ny; val ty = nx; val n = if (fine) 32 else 16
        fun p(a: Float, q: Float, o: Float) = floatArrayOf(x + nx * o + tx * cos(a) * q, y + ny * o + ty * cos(a) * q, z + sin(a) * q)
        for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n; val b = (i + 1) * 2 * PI.toFloat() / n; val u = p(a, r, .08f); val v = p(b, r, .08f); val o = p(0f, 0f, .08f); val g = intArrayOf(0x2A3A78, 0x5A2A6A, 0x27506E, 0x6A2430)[i % 4]; m.v(o[0], o[1], o[2], nx, ny, 0f, g, 0f, 0f, K.PLASTER); m.v(u[0], u[1], u[2], nx, ny, 0f, g, 0f, 0f, K.PLASTER); m.v(v[0], v[1], v[2], nx, ny, 0f, g, 0f, 0f, K.PLASTER)
            for ((q, w) in listOf(r to .34f, r * .55f to .16f, r * .16f to .14f)) { val s = p(a, q, .16f); val e = p(b, q, .16f); m.limb(s[0], s[1], s[2], e[0], e[1], e[2], w, w, w, w, 4, t, K.MARBLE, false) }
            if (i % (if (fine) 2 else 1) == 0) { val s = p(a, r * .16f, .14f); val e = p(a, r * (if (i % 4 == 0) 1f else .9f), .14f); m.limb(s[0], s[1], s[2], e[0], e[1], e[2], .09f, .09f, .12f, .12f, 4, t, K.MARBLE, false) } } }
}
