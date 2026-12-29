package com.umutk.pulse.extras.maps

import kotlin.math.min
import kotlin.math.sin

/**
 * What makes one wall unlike the next: a ground floor faced in marble, granite, brick or painted over with graffiti, pasted posters,
 * ivy that climbs, a flag hung out, and across a narrow street a line of pennants or a sign hung from house to house.
 */
internal object StreetDecor {
    private val PAINTS = intArrayOf(0x9E3B32, 0xC9973A, 0x2F5D62, 0xE4D4B0, 0x6E7449, 0xB97A73, 0x3A4A66, 0x6E2233, 0xA86A3A)
    private val LEAVES = intArrayOf(0x3E6B2A, 0x4F7F31, 0x2F5424, 0x5C8A38)
    private val PLAIN = setOf("mosque", "church", "mall", "glass", "roof")

    /** [roof] tells how high the house at a place reaches, over this one's foot; far below where there is none. */
    fun dress(m: SMesh, b: SBuilding, doors: List<SDoor>, free: (Float, Float) -> Boolean, roof: (Float, Float) -> Float) {
        if (b.kind in PLAIN || b.height < 2.8f) return
        val n = b.p.size / 2
        for (i in 0 until n) {
            val j = (i + 1) % n
            val x0 = b.p[i * 2]; val y0 = b.p[i * 2 + 1]; val x1 = b.p[j * 2]; val y1 = b.p[j * 2 + 1]
            val l = hypot(x1 - x0, y1 - y0)
            if (l < 2.6f) continue
            val ux = (x1 - x0) / l; val uy = (y1 - y0) / l; val nx = uy; val ny = -ux
            fun px(a: Float, o: Float) = x0 + ux * a + nx * o
            fun py(a: Float, o: Float) = y0 + uy * a + ny * o
            // only a wall one can stand before
            if (!free(px(l / 2, 1.3f), py(l / 2, 1.3f))) continue
            fun face(a: Float, e: Float, z0: Float, z1: Float, c: Int, k: Float = K.FLAT, o: Float = .05f) =
                m.wall(px(a, o), py(a, o), px(e, o), py(e, o), z0, z1, c, k, 0f, e - a, z0, z1)
            val s = StreetShapes.mix(b.seed, i * 13 + 5)
            // a hall of the state is kept clean: no paint, posters or ivy on it
            val hall = StreetDorm.fits(b); val door = hall || doors.any { it.wall == i }
            val top = min(3f, b.height - .2f)
            // the ground floor's own facing, where no door or shop front stands
            if (!door && b.front < 0) when (s % 9) {
                0 -> { face(0f, l, 0f, top, 0xE9E5DC, K.MARBLE); face(0f, l, top, top + .14f, 0xC9C3B6, K.MARBLE, .09f) }
                1 -> { face(0f, l, 0f, top * .75f, 0x6E6A6C, K.ASHLAR); face(0f, l, top * .75f, top * .75f + .12f, 0x4C494C, K.FLAT, .09f) }
                2 -> face(0f, l, 0f, top, 0xA9533A, K.BRICK)
                3 -> { face(0f, l, 0f, top, intArrayOf(0xC9C2B4, 0xB9B6AE, 0xD8CDB8)[s / 9 % 3], K.PLASTER); face(0f, l, top, top + .1f, 0x9A948A, K.PLASTER, .09f); graffiti(m, { a, o -> floatArrayOf(px(a, o), py(a, o)) }, l, s) }
                // a picture of the town the whole length of the wall
                4 -> if (l > 4.5f) { val w = min(l - .8f, 8.5f); val a = (l - w) / 2; face(0f, l, 0f, top, 0xE4DED0, K.PLASTER); StreetMurals.put(m, px(a, .06f), py(a, .06f), .3f, ux, uy, w, top - .5f, s) }
                else -> {}
            }
            // posters pasted side by side
            if (!door && s / 9 % 4 == 0) for (k in 0 until 1 + s / 36 % 3) {
                val a = .4f + k * 1f
                if (a + .75f > l) break
                val h = StreetShapes.mix(s, k + 1)
                face(a, a + .75f, .9f, 2f, 0xF2EEE4, K.FLAT, .075f)
                face(a + .07f, a + .68f, 1.35f, 1.92f, PAINTS[h % PAINTS.size], K.FLAT, .085f)
                for (r in 0 until 3) face(a + .12f, a + .63f - (h shr r and 3) * .06f, 1f + r * .1f, 1.04f + r * .1f, 0x3A3A40, K.FLAT, .085f)
            }
            // ivy up one side, thick at the foot and thinning above
            if (!hall && s / 7 % 6 == 0) {
                val from = (s % 100) / 100f * (l - 1.6f)
                val high = min(b.height - .3f, 2.5f + s % 50 / 10f)
                for (k in 0 until 34) {
                    val h = StreetShapes.mix(s, k * 7 + 3)
                    val t = (h % 1000) / 1000f
                    val z = high * t * t
                    val a = from + (h / 1000 % 100) / 100f * 1.6f * (1f - t * .6f)
                    val w = .28f + (h % 17) / 50f
                    m.wall(px(a, .08f), py(a, .08f), px(a + w, .08f), py(a + w, .08f), z, z + w, LEAVES[h % LEAVES.size], K.LEAF, 0f, 3f, 0f, 3f)
                }
            }
            // a flag hung out of an upper floor
            val land = StreetCulture.flag()
            if (s / 11 % 13 == 0 && b.height > 5.5f && l > 3f && StreetCulture.land != StreetCulture.Land.TURKEY) {
                val z = min(b.height - .5f, 5.4f)
                land.forEachIndexed { g, f -> face(l / 2 - .9f + 1.8f * f[0], l / 2 - .9f + 1.8f * f[2], z - 1.2f + 1.2f * f[1], z - 1.2f + 1.2f * f[3], f[4].toInt(), K.FLAT, .1f + g * .006f) }
            } else if (s / 11 % 13 == 0 && b.height > 5.5f && l > 3f) {
                val z = min(b.height - .5f, 5.4f)
                face(l / 2 - .9f, l / 2 + .9f, z - 1.2f, z, 0xE30A17, K.FLAT, .1f)
                m.wall(px(l / 2 - .9f, .11f), py(l / 2 - .9f, .11f), px(l / 2 + .9f, .11f), py(l / 2 + .9f, .11f), z - 1.2f, z, 0xE30A17, K.FLAG, 0f, 1f, 0f, 1f)
            }
            // across the way to the house opposite
            if (s / 5 % 3 == 0 && b.height > 4.4f) {
                var d = 1.5f
                while (d < 15f && free(px(l / 2, d), py(l / 2, d))) d += .5f
                // it needs a wall to hold on to there, as high as here
                val z = min(b.height - .3f, 4.4f + s % 16 / 10f)
                if (d in 4f..14.5f && roof(px(l / 2, d + .3f), py(l / 2, d + .3f)) > z + .2f) across(m, px(l / 2, .05f), py(l / 2, .05f), nx, ny, d + .3f, z, s / 15)
            }
            // the lines run along the front from house to house, with a box where they come in
            if (b.height > 4.2f && s / 3 % 4 != 0) {
                val z = 3.35f + b.seed % 5 * .06f
                for (q in 0..(s / 12 % 2)) { val o = z + q * .11f; val n2 = 4; for (g in 0 until n2) { val t0 = l * g / n2; val t1 = l * (g + 1) / n2; val d0 = if (g % 2 == 0) 0f else .07f; val d1 = if (g % 2 == 0) .07f else 0f
                    m.quad(px(t0, .06f), py(t0, .06f), o - d0, px(t1, .06f), py(t1, .06f), o - d1, px(t1, .06f), py(t1, .06f), o - d1 + .028f, px(t0, .06f), py(t0, .06f), o - d0 + .028f, 0x2B2C30) } }
                if (s % 2 == 0 && l > 3.4f) m.block(px(.7f, .09f), py(.7f, .09f), ux, uy, .3f, .12f, z - .2f, z + .2f, 0xB9BBB6, K.PANEL)
            }
        }
    }

    /** One or two names sprayed side by side on a bare wall. */
    private fun graffiti(m: SMesh, wall: (Float, Float) -> FloatArray, l: Float, s: Int) {
        var a = .35f; var k = 0
        while (a < l - 1.4f && k < 3) {
            val h = StreetShapes.mix(s, k + 11); val w = min(l - .3f - a, 1.5f + h % 5 * .5f); val z = .35f + h / 9 % 40 / 100f; val t = .85f + h / 5 % 40 / 100f
            val p = wall(a, .06f); val q = wall(a + w, .06f); val u = (h % 60) * 4f
            m.wall(p[0], p[1], q[0], q[1], z, z + t, PAINTS[h % PAINTS.size], K.SPRAY, u, u + w / t * 1.25f, 0f, 1f)
            a += w + .3f + h % 7 * .4f; k++
        }
    }

    /** Hung from a wall at [x],[y] to the one [d] metres along [nx],[ny], at height [z]; seen from both sides. */
    private fun across(m: SMesh, x: Float, y: Float, nx: Float, ny: Float, d: Float, z: Float, s: Int) {
        fun px(t: Float) = x + nx * d * t
        fun py(t: Float) = y + ny * d * t
        // the line sags in the middle
        fun pz(t: Float) = z - sin(t * 3.14159f) * .35f
        fun both(t0: Float, t1: Float, a0: Float, b0: Float, b1: Float, a1: Float, c: Int, k: Float = K.FLAT) {
            m.quad(px(t0), py(t0), a0, px(t1), py(t1), b0, px(t1), py(t1), b1, px(t0), py(t0), a1, c, k)
            m.quad(px(t1), py(t1), b0, px(t0), py(t0), a0, px(t0), py(t0), a1, px(t1), py(t1), b1, c, k)
        }
        // a towel, a shirt or a pair of trousers on the line: it hangs in folds, and each fold takes the light its own way
        fun wash(t: Float, w: Float, len: Float, c: Int, cut: Int) {
            fun strip(a: Float, b: Float, up: Float, down: Float, i: Int) {
                fun off(j: Int) = if (j % 2 == 0) .045f else -.045f
                fun qx(e: Float, o: Float) = px(e) - ny * o
                fun qy(e: Float, o: Float) = py(e) + nx * o
                val z0 = pz((a + b) / 2) - up; val z1 = pz((a + b) / 2) - down; val o0 = off(i); val o1 = off(i + 1)
                m.quad(qx(a, o0), qy(a, o0), z1, qx(b, o1), qy(b, o1), z1 + .02f, qx(b, o1 * .3f), qy(b, o1 * .3f), z0, qx(a, o0 * .3f), qy(a, o0 * .3f), z0, c, K.CLOTH)
                m.quad(qx(b, o1), qy(b, o1), z1 + .02f, qx(a, o0), qy(a, o0), z1, qx(a, o0 * .3f), qy(a, o0 * .3f), z0, qx(b, o1 * .3f), qy(b, o1 * .3f), z0, StreetWorld.shade(c, .82f), K.CLOTH)
            }
            val n = 6; val e = 2 * w / n
            for (i in 0 until n) { val a = t - w + e * i; when (cut) {
                1 -> strip(a, a + e, 0f, if (i == 0 || i == n - 1) len * .42f else len, i) // a shirt: the sleeves are shorter
                2 -> if (i != n / 2) strip(a, a + e, 0f, len * 1.35f, i) else strip(a, a + e, 0f, len * .4f, i) // trousers: two legs
                else -> strip(a, a + e, 0f, len, i) } }
        }
        // a lamp over the middle of the street, or nothing but the lines themselves
        if (s % 5 == 3 || s % 5 == 4) {
            for (k in 0 until if (s % 5 == 3) 1 else 3) for (i in 0 until 8) { val a = i / 8f; val b = (i + 1f) / 8; val o = k * .16f; val g = 1f + k * .5f
                fun qz(t: Float) = z - o - sin(t * 3.14159f) * .3f * g
                both(a, b, qz(a), qz(b), qz(b) + .025f, qz(a) + .025f, 0x24262A) }
            if (s % 5 == 3) { val lx = px(.5f); val ly = py(.5f); val h = z - .3f; m.limb(lx, ly, h - .16f, lx, ly, h + .02f, .24f, .24f, .05f, .05f, 10, 0x5B6064, K.PANEL); m.ball(lx, ly, h - .17f, .13f, .13f, .08f, 0xFFF0CC, K.GLOW, 8, 4) }
            return
        }
        val parts = 10
        for (i in 0 until parts) { val a = i / parts.toFloat(); val b = (i + 1f) / parts; both(a, b, pz(a), pz(b), pz(b) + .03f, pz(a) + .03f, 0x2A2C30) }
        if (s % 3 == 0) {
            // a sign hung in the middle, lettered in white
            val t0 = .5f - min(1.6f, d * .3f) / d; val t1 = 1f - t0
            val low = pz(.5f) - .95f
            both(t0, t1, low, low, low + .8f, low + .8f, PAINTS[s / 3 % PAINTS.size])
            val span = t1 - t0
            for (i in 0 until 6) { val a = t0 + span * (.08f + i * .145f); val h = .2f + StreetShapes.mix(s, i) % 22 / 100f; both(a, a + span * .1f, low + .22f, low + .22f, low + .22f + h, low + .22f + h, 0xFFFFFF, K.GLOW) }
            for (t in floatArrayOf(t0 + span * .05f, t1 - span * .05f)) both(t, t + .02f / d, low + .8f, low + .8f, pz(t), pz(t), 0x2A2C30)
        } else {
            // pennants, or the wash put out to dry
            val count = (d / .6f).toInt()
            for (i in 1 until count) {
                val t = i / count.toFloat(); val w = .17f / d
                val c = PAINTS[StreetShapes.mix(s, i) % PAINTS.size]
                if (s % 3 == 1) both(t - w, t + w, pz(t), pz(t), pz(t) - .42f, pz(t) - .02f, c)
                else if (i % 2 == 0) wash(t, w * 1.5f, .5f + i % 3 * .14f, StreetWorld.shade(c, .80f), StreetShapes.mix(s, i + 40) % 4)
            }
        }
    }
}
