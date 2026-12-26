package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Chairs and tables as a joiner would make them: bent, turned and tapered, with cushions that have soft edges. A plainer build of a crowded room ([SKit.fine] below 1)
 * leaves out what is not seen from a few steps away.
 */
internal object StreetSeats {
    const val CHAIRS = 7
    const val TABLES = 5
    private const val STEEL = 0xAEB6BC
    private const val DARK = 0x26292D

    /** A block with its upper edges taken off: a cushion, a board, a seat. */
    fun pad(k: SKit, a: Float, e: Float, sa: Float, se: Float, z0: Float, z1: Float, c: Int, mat: Float = 0f, soft: Float = .02f) {
        val s = minOf(soft, (z1 - z0) * .8f); val m = k.m; val x0 = a - sa / 2; val x1 = a + sa / 2; val y0 = e - se / 2; val y1 = e + se / 2; val zm = z1 - s
        fun q(a0: Float, e0: Float, h0: Float, a1: Float, e1: Float, h1: Float, a2: Float, e2: Float, h2: Float, a3: Float, e3: Float, h3: Float, u: Float, v: Float) =
            m.quad(k.x(a0, e0), k.y(a0, e0), k.z + h0, k.x(a1, e1), k.y(a1, e1), k.z + h1, k.x(a2, e2), k.y(a2, e2), k.z + h2, k.x(a3, e3), k.y(a3, e3), k.z + h3, c, mat, 0f, 0f, u, v)
        val i0 = x0 + s; val i1 = x1 - s; val j0 = y0 + s; val j1 = y1 - s
        q(x0, y0, z0, x1, y0, z0, x1, y0, zm, x0, y0, zm, sa, zm - z0); q(x1, y0, z0, x1, y1, z0, x1, y1, zm, x1, y0, zm, se, zm - z0)
        q(x1, y1, z0, x0, y1, z0, x0, y1, zm, x1, y1, zm, sa, zm - z0); q(x0, y1, z0, x0, y0, z0, x0, y0, zm, x0, y1, zm, se, zm - z0)
        q(i0, j0, z1, i1, j0, z1, i1, j1, z1, i0, j1, z1, sa, se)
        if (k.fine < .45f) return
        q(x0, y0, zm, x1, y0, zm, i1, j0, z1, i0, j0, z1, sa, s); q(x1, y0, zm, x1, y1, zm, i1, j1, z1, i1, j0, z1, se, s)
        q(x1, y1, zm, x0, y1, zm, i0, j1, z1, i1, j1, z1, sa, s); q(x0, y1, zm, x0, y0, zm, i0, j0, z1, i0, j1, z1, se, s)
    }

    /** A bent board standing up: [wide] across, its ends [bow] nearer to the one who sits before it (towards +e), its top [lean] farther back. */
    fun bent(k: SKit, a: Float, e: Float, wide: Float, bow: Float, z0: Float, z1: Float, thick: Float, lean: Float, c: Int, mat: Float, n0: Int = 6) {
        val n = if (k.fine < .6f) 2 else n0; val m = k.m
        fun p(i: Int, z: Float, front: Boolean): FloatArray { val t = i * 2f / n - 1f; val f = (z - z0) / (z1 - z0); return floatArrayOf(a + t * wide / 2, e + bow * t * t - lean * f + (if (front) thick / 2 else -thick / 2), z) }
        fun q(o: FloatArray, r: FloatArray, s: FloatArray, t: FloatArray, u0: Float, u1: Float, v: Float) = m.quad(k.x(o[0], o[1]), k.y(o[0], o[1]), k.z + o[2], k.x(r[0], r[1]), k.y(r[0], r[1]), k.z + r[2], k.x(s[0], s[1]), k.y(s[0], s[1]), k.z + s[2], k.x(t[0], t[1]), k.y(t[0], t[1]), k.z + t[2], c, mat, u0, 0f, u1, v)
        for (i in 0 until n) { val u0 = i * wide / n; val u1 = (i + 1) * wide / n; val h = z1 - z0
            q(p(i + 1, z0, true), p(i, z0, true), p(i, z1, true), p(i + 1, z1, true), u1, u0, h); q(p(i, z0, false), p(i + 1, z0, false), p(i + 1, z1, false), p(i, z1, false), u0, u1, h)
            q(p(i, z1, false), p(i + 1, z1, false), p(i + 1, z1, true), p(i, z1, true), u0, u1, thick) }
        q(p(0, z0, true), p(0, z0, false), p(0, z1, false), p(0, z1, true), 0f, thick, z1 - z0); q(p(n, z0, false), p(n, z0, true), p(n, z1, true), p(n, z1, false), 0f, thick, z1 - z0)
    }

    /** A leg or a post that may lean and taper. */
    fun leg(k: SKit, a0: Float, e0: Float, z0: Float, r0: Float, a1: Float, e1: Float, z1: Float, r1: Float, c: Int, mat: Float = K.WOOD, n: Int = 7) =
        k.m.limb(k.x(a0, e0), k.y(a0, e0), k.z + z0, k.x(a1, e1), k.y(a1, e1), k.z + z1, r0, r0, r1, r1, if (k.fine < .6f) 4 else n, c, mat, false)

    /** A chair at [a],[e]; [back] 1 when its back is on the side of smaller e. [c] is its wood or paint, [soft] its cushion. */
    fun chair(k0: SKit, a: Float, e: Float, back: Float, kind: Int, c: Int, soft: Int) {
        val k = if (back > 0) k0.at(a, e) else k0.at(a, e, 2); val fine = k.fine; val s2 = floatArrayOf(-1f, 1f); k0.stop(a, e, .38f, .38f)
        when (((kind % CHAIRS) + CHAIRS) % CHAIRS) {
            0 -> { // bent beech, as in every old café
                for (s in s2) { leg(k, s * .185f, .19f, 0f, .012f, s * .15f, .15f, .44f, .017f, c); leg(k, s * .17f, -.23f, 0f, .012f, s * .165f, -.17f, .44f, .015f, c); leg(k, s * .165f, -.17f, .44f, .015f, s * .165f, -.205f, .74f, .014f, c) }
                k.rod(0f, 0f, .425f, .2f, .45f, .212f, c, K.WOOD, 16); k.rod(0f, 0f, .45f, .175f, .458f, .165f, soft, K.CLOTH, 14)
                fun hoop(w: Float, z: Float, h: Float, r: Float, n: Int) { for (i in 0 until n) { val p = i * PI.toFloat() / n; val q = (i + 1) * PI.toFloat() / n; k.bar(cos(p) * w, -.205f - sin(p) * .022f, z + sin(p) * h, cos(q) * w, -.205f - sin(q) * .022f, z + sin(q) * h, r, c, K.WOOD, 6) } }
                hoop(.165f, .74f, .17f, .014f, if (fine < .6f) 4 else 9)
                if (fine >= .6f) { hoop(.085f, .70f, .11f, .009f, 6); for (s in s2) leg(k, s * .085f, -.17f, .45f, .009f, s * .085f, -.205f, .70f, .009f, c, n = 5); k.ring(0f, -.01f, .24f, .165f, .008f, c, false, 12, K.WOOD) } }
            1 -> { // rungs across the back, a seat of straw
                for (s in s2) { leg(k, s * .185f, .17f, 0f, .015f, s * .185f, .17f, .45f, .02f, c); leg(k, s * .175f, -.19f, 0f, .015f, s * .175f, -.19f, .45f, .019f, c); leg(k, s * .175f, -.19f, .45f, .019f, s * .17f, -.25f, .96f, .013f, c); k.ball(s * .17f, -.25f, .975f, .019f, c, K.WOOD, .024f, 6, 4); if (fine >= .6f) for (z in floatArrayOf(.17f, .29f)) leg(k, s * .185f, .17f, z, .009f, s * .176f, -.19f, z, .009f, c, n = 5) }
                pad(k, 0f, -.01f, .42f, .40f, .425f, .462f, 0xD6B673, K.CLOTH, .016f); for ((i, z) in floatArrayOf(.58f, .71f, .84f).withIndex()) bent(k, 0f, -.215f - i * .014f, .34f, .02f, z, z + .065f, .014f, .008f, c, K.WOOD, 4)
                if (fine >= .6f) for (z in floatArrayOf(.2f, .32f)) leg(k, -.185f, .17f, z, .009f, .185f, .17f, z, .009f, c, n = 5) }
            2 -> { // pressed steel
                for (s in s2) { leg(k, s * .21f, .20f, 0f, .022f, s * .165f, .16f, .44f, .014f, c, K.PANEL, 4); leg(k, s * .21f, -.23f, 0f, .022f, s * .165f, -.17f, .44f, .014f, c, K.PANEL, 4); leg(k, s * .165f, -.17f, .44f, .014f, s * .16f, -.22f, .8f, .012f, c, K.PANEL, 6) }
                pad(k, 0f, 0f, .38f, .38f, .425f, .455f, c, K.PANEL, .014f); bent(k, 0f, -.205f, .13f, .004f, .455f, .80f, .008f, .035f, c, K.PANEL, 2); bent(k, 0f, -.235f, .345f, .035f, .765f, .85f, .012f, .012f, c, K.PANEL)
                if (fine >= .6f) for (s in s2) { leg(k, s * .19f, .18f, .2f, .007f, s * .19f, -.205f, .2f, .007f, c, K.PANEL, 4); leg(k, -.19f, s * .19f, .26f, .007f, .19f, s * .19f, .26f, .007f, c, K.PANEL, 4) } }
            3 -> { // a padded shell on splayed legs
                for (s in s2) for (t in s2) leg(k, s * .22f, t * .2f, 0f, .011f, s * .13f, t * .12f, .41f, .019f, c); pad(k, 0f, .01f, .46f, .44f, .39f, .485f, soft, K.CLOTH, .035f)
                bent(k, 0f, -.215f, .47f, .15f, .44f, .82f, .05f, .05f, soft, K.CLOTH, 8); if (fine >= .6f) for (s in s2) k.rod(s * .06f, -.19f, .60f, .008f, .602f, .008f, DARK, 0f, 6) }
            4 -> { // two bars crossed behind the back
                for (s in s2) { leg(k, s * .185f, .18f, 0f, .013f, s * .165f, .165f, .44f, .018f, c); leg(k, s * .185f, -.23f, 0f, .013f, s * .175f, -.18f, .44f, .017f, c); leg(k, s * .175f, -.18f, .44f, .017f, s * .18f, -.235f, .84f, .014f, c); leg(k, s * .165f, -.185f, .47f, .008f, -s * .165f, -.235f, .83f, .008f, c, n = 5) }
                pad(k, 0f, 0f, .43f, .41f, .425f, .46f, c, K.WOOD, .012f); pad(k, 0f, .01f, .37f, .35f, .46f, .49f, soft, K.CLOTH, .02f); bent(k, 0f, -.25f, .40f, .035f, .81f, .885f, .02f, .01f, c, K.WOOD); if (fine >= .6f) leg(k, -.18f, 0f, .22f, .008f, .18f, 0f, .22f, .008f, c, n = 5) }
            5 -> { // slats and a cushion
                for (s in s2) { k.item(s * .18f, .17f, .036f, .036f, 0f, .43f, c, K.WOOD); leg(k, s * .18f, -.20f, 0f, .021f, s * .18f, -.18f, .45f, .022f, c, n = 4); leg(k, s * .18f, -.18f, .45f, .022f, s * .18f, -.25f, .93f, .016f, c, n = 4) }
                pad(k, 0f, 0f, .42f, .41f, .39f, .44f, c, K.WOOD, .008f); pad(k, 0f, .01f, .40f, .38f, .44f, .485f, soft, K.LEATHER, .025f); bent(k, 0f, -.243f, .40f, .022f, .86f, .945f, .022f, .012f, c, K.WOOD)
                for (i in 0 until (if (fine < .6f) 3 else 5)) { val x = if (fine < .6f) (i - 1) * .1f else (i - 2) * .064f; k.bar(x, -.19f, .46f, x, -.235f, .87f, .009f, c, K.WOOD, 4) } }
            else -> { // bent tube, a seat and a back of leather
                for (s in s2) { k.bar(s * .2f, .19f, .012f, s * .2f, -.19f, .012f, .012f, STEEL, K.PANEL, 6); k.bar(s * .2f, .19f, .012f, s * .2f, .21f, .43f, .012f, STEEL, K.PANEL, 6); k.bar(s * .2f, .21f, .43f, s * .2f, -.17f, .43f, .012f, STEEL, K.PANEL, 6); k.bar(s * .2f, -.17f, .43f, s * .2f, -.25f, .84f, .012f, STEEL, K.PANEL, 6) }
                k.bar(-.2f, -.19f, .012f, .2f, -.19f, .012f, .012f, STEEL, K.PANEL, 6); pad(k, 0f, .01f, .41f, .39f, .435f, .475f, soft, K.LEATHER, .018f); bent(k, 0f, -.215f, .40f, .012f, .58f, .85f, .025f, .05f, soft, K.LEATHER, 4) }
        }
    }

    /** A table [sa] by [se], .75 high. */
    fun table(k: SKit, a: Float, e: Float, sa: Float, se: Float, kind: Int, c: Int, mat: Float = K.WOOD, foot: Int = c) {
        k.stop(a, e, sa, se); val x = sa / 2; val y = se / 2; val s2 = floatArrayOf(-1f, 1f); pad(k, a, e, sa, se, .708f, .745f, c, mat, .009f); val fk = if (foot == DARK || mat != K.WOOD) K.PANEL else K.WOOD; val f = if (mat != K.WOOD && foot == c) STEEL else foot
        when (((kind % TABLES) + TABLES) % TABLES) {
            0 -> { k.box(a, e, sa - .15f, se - .15f, .625f, .708f, f, fk); for (s in s2) for (t in s2) { val p = a + s * (x - .07f); val q = e + t * (y - .07f); leg(k, p, q, 0f, .017f, p, q, .16f, .024f, f, fk, 8); leg(k, p, q, .16f, .024f, p, q, .56f, .031f, f, fk, 8); if (k.fine >= .6f) k.ball(p, q, .575f, .038f, f, fk, .02f, 8, 4); k.item(p, q, .062f, .062f, .6f, .708f, f, fk) } }
            1 -> { k.box(a, e, sa - .22f, se - .22f, .65f, .708f, f, fk); for (s in s2) for (t in s2) leg(k, a + s * (x - .02f), e + t * (y - .02f), 0f, .014f, a + s * (x - .13f), e + t * (y - .13f), .7f, .028f, f, fk, 8) }
            2 -> { for (s in s2) { val p = a + s * (x - .2f); k.box(p, e, .07f, se - .12f, 0f, .045f, DARK, K.PANEL); k.box(p, e, .06f, .09f, .045f, .68f, DARK, K.PANEL); k.box(p, e, .06f, se - .2f, .675f, .708f, DARK, K.PANEL) }; k.box(a, e, sa - .42f, .04f, .3f, .35f, DARK, K.PANEL) }
            3 -> { for (s in s2) { val p = a + s * (x - .14f); for (t in s2) { val w = y - .06f; k.bar(p, e - t * w, .01f, p, e + t * w * .8f, .705f, .021f, f, fk, 4) } }; k.bar(a - x + .14f, e, .36f, a + x - .14f, e, .36f, .017f, f, fk, 4) }
            else -> { k.box(a, e, sa - .1f, se - .1f, .64f, .708f, f, fk); for (s in s2) for (t in s2) { val p = a + s * (x - .055f); val q = e + t * (y - .055f); leg(k, p, q, 0f, .024f, p, q, .66f, .036f, f, fk, 4) } }
        }
    }

    /** A round table on one foot. */
    fun round(k: SKit, a: Float, e: Float, r: Float, c: Int, mat: Float = K.WOOD, kind: Int = 0) {
        k.stop(a, e, r * 1.55f, r * 1.55f); k.rod(a, e, .712f, r - .02f, .722f, r, c, mat, 22, false); k.rod(a, e, .722f, r, .742f, r, c, mat, 22, false); k.rod(a, e, .742f, r, .748f, r - .008f, c, mat, 22)
        if (kind % 3 == 2) { for (i in 0 until 3) { val b = i * 2.094f + .5f; leg(k, a + cos(b) * r * .82f, e + sin(b) * r * .82f, 0f, .014f, a + cos(b) * r * .42f, e + sin(b) * r * .42f, .715f, .024f, if (mat == K.WOOD) c else DARK, if (mat == K.WOOD) K.WOOD else K.PANEL, 8) }; return }
        k.rod(a, e, .66f, .03f, .712f, .13f, DARK, K.PANEL, 12, false); k.rod(a, e, .06f, .034f, .66f, .026f, DARK, K.PANEL, 10, false)
        if (kind % 3 == 1) for (i in 0 until 4) { val b = i * PI.toFloat() / 2 + .78f; k.bar(a, e, .13f, a + cos(b) * r * .4f, e + sin(b) * r * .4f, .075f, .019f, DARK, K.IRONBAR.let { K.PANEL }, 6); k.bar(a + cos(b) * r * .4f, e + sin(b) * r * .4f, .075f, a + cos(b) * r * .72f, e + sin(b) * r * .72f, .015f, .016f, DARK, K.PANEL, 6) }
        else { k.rod(a, e, 0f, r * .6f, .012f, r * .6f, DARK, K.PANEL, 18, false); k.rod(a, e, .012f, r * .6f, .035f, r * .34f, DARK, K.PANEL, 18, false); k.rod(a, e, .035f, r * .34f, .075f, .034f, DARK, K.PANEL, 14, false) }
    }

    /** A stool as high as one sits; the higher ones have a ring for the feet. */
    fun stool(k: SKit, a: Float, e: Float, h: Float, kind: Int, c: Int, soft: Int) {
        k.stop(a, e, .3f, .3f)
        if (kind % 2 == 0) { for (i in 0 until 4) { val b = i * PI.toFloat() / 2 + .785f; leg(k, a + cos(b) * .2f, e + sin(b) * .2f, 0f, .011f, a + cos(b) * .12f, e + sin(b) * .12f, h - .035f, .016f, c, n = 6) }; k.ring(a, e, h * .34f, .172f, .008f, if (h > .6f) STEEL else c, false, 12, K.PANEL); k.rod(a, e, h - .04f, .15f, h - .015f, .172f, c, K.WOOD, 14, false); k.rod(a, e, h - .015f, .172f, h, .16f, if (h > .6f) soft else c, if (h > .6f) K.LEATHER else K.WOOD, 14) }
        else { k.rod(a, e, 0f, .19f, .012f, .19f, STEEL, K.PANEL, 14, false); k.rod(a, e, .012f, .19f, .05f, .03f, STEEL, K.PANEL, 14, false); k.rod(a, e, .05f, .024f, h - .06f, .024f, STEEL, K.PANEL, 8, false); if (h > .6f) k.ring(a, e, h * .36f, .15f, .009f, STEEL, false, 12, K.PANEL); k.rod(a, e, h - .07f, .15f, h - .05f, .175f, STEEL, K.PANEL, 14, false); k.rod(a, e, h - .05f, .175f, h - .015f, .18f, soft, K.LEATHER, 14, false); k.rod(a, e, h - .015f, .18f, h, .15f, soft, K.LEATHER, 14) }
    }
}
