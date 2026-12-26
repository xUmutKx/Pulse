package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A head seen close by: one skin pushed out and in where bone, flesh and cartilage are (brow, sockets, cheekbones, nose, lips, chin), eyes that lie in it under real lids,
 * ears with their folds, and hair in locks ([fine]; a few steps off a plainer net of the same face does). Everything is told in metres from the ground, for somebody 1.78 m tall who looks to +y. [i] is which of the people it is.
 */
internal class StreetHead(private val m: SMesh, private val i: Int, private val woman: Boolean, private val skin: Int, private val hair: Int, private val fine: Boolean = true, private val eye: Int = -1, private val whose: Int = i, private val paint: Int = 0, lifelike: Boolean = false) {
    private val kid = i == 7; private val old = i == 2 || i == 6
    /** The head after a real one, where there is one. */ val real: StreetHeads.Head? = if (lifelike && whose >= 0) StreetHeads.head(whose, woman, old, kid, skin) else null
    private fun r(k: Int) = StreetShapes.rnd(whose * 37 + 11, k)
    // what is one's own: the nose's width and length, how full the lips are, how strong brow, cheekbones and chin
    private val nw = (if (woman) .84f else 1f) * (.80f + .46f * r(1)); private val nl = (if (woman || kid) .80f else 1f) * (.74f + .46f * r(2)); private val hook = if (woman || kid) 0f else r(3) * .0045f - .0010f
    private val full = (if (woman) 1.22f else .92f) * (.74f + .60f * r(4)); private val browy = if (woman || kid) .45f else .6f + .8f * r(5); private val bone = .35f + 1.2f * r(6); private val chin = (if (woman) .75f else 1.05f) * (.62f + .75f * r(7)); private val wide = (if (woman) .0238f else .0255f) * (.88f + .24f * r(8))
    private val tilt = (r(9) - .35f) * .0042f + (if (woman) .0012f else 0f); private val big = (if (kid) 1.16f else if (woman) 1.09f else 1f) * (.90f + .20f * r(10))

    companion object {
        /** Up the head: height, its middle, half its width, half its depth. */
        private val SHAPE = floatArrayOf(1.506f, .044f, .004f, .006f, 1.511f, .043f, .021f, .024f, 1.520f, .036f, .036f, .043f, 1.534f, .026f, .0485f, .059f, 1.552f, .017f, .0585f, .0725f, 1.580f, .009f, .0675f, .0850f, 1.620f, .002f, .0750f, .0935f, 1.660f, -.001f, .0790f, .0985f, 1.700f, -.004f, .0795f, .1000f, 1.732f, -.007f, .0720f, .0910f, 1.756f, -.010f, .0540f, .0690f, 1.770f, -.012f, .0280f, .0360f, 1.7755f, -.012f, .0030f, .0040f)
        private const val E = 2.10f
        /** The head's plain round at height [z], smooth from ring to ring. */
        fun at(z: Float, o: FloatArray) { val n = SHAPE.size / 4; if (z <= SHAPE[0]) { for (k in 0..2) o[k] = SHAPE[1 + k]; return }; if (z >= SHAPE[(n - 1) * 4]) { for (k in 0..2) o[k] = SHAPE[(n - 1) * 4 + 1 + k]; return }
            var i = 0; while (SHAPE[i * 4 + 4] < z) i++; val a = max(0, i - 1); val d = min(n - 1, i + 2); val z1 = SHAPE[i * 4]; val z2 = SHAPE[i * 4 + 4]; val h = z2 - z1; val t = (z - z1) / h
            for (k in 1..3) { val p = SHAPE[i * 4 + k]; val q = SHAPE[i * 4 + 4 + k]; val s = (q - p) / h; fun slope(x: Float, y: Float) = if (x * y <= 0) 0f else 2 * x * y / (x + y)
                val m1 = if (i == 0) s else slope((p - SHAPE[a * 4 + k]) / (z1 - SHAPE[a * 4]), s); val m2 = if (i + 2 > n - 1) s else slope(s, (SHAPE[d * 4 + k] - q) / (SHAPE[d * 4] - z2)); val t2 = t * t; val t3 = t2 * t
                o[k - 1] = (2 * t3 - 3 * t2 + 1) * p + (t3 - 2 * t2 + t) * h * m1 + (3 * t2 - 2 * t3) * q + (t3 - t2) * h * m2 } }
        fun ex(a: Float): Float { val c = cos(a); return (if (c < 0) -1 else 1) * abs(c).toDouble().pow(2.0 / E).toFloat() }
        fun ey(a: Float): Float { val c = sin(a); return (if (c < 0) -1 else 1) * abs(c).toDouble().pow(2.0 / E).toFloat() }
        fun mix(a: Int, b: Int, t: Float): Int { val q = t.coerceIn(0f, 1f); fun c(s: Int) = ((a shr s and 255) + ((b shr s and 255) - (a shr s and 255)) * q).toInt()
            return (c(16) shl 16) or (c(8) shl 8) or c(0) }
        fun tone(c: Int, r: Float, g: Float, b: Float) = (min(255f, (c shr 16 and 255) * r).toInt() shl 16) or (min(255f, (c shr 8 and 255) * g).toInt() shl 8) or min(255f, (c and 255) * b).toInt()
        private fun hump(x: Float, y: Float) = exp(-x * x - y * y)
        private fun step(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
        // where the skin's net has its lines: close together at the eyes, the nose and the mouth
        private val ROWS = floatArrayOf(1.506f, 1.5075f, 1.511f, 1.516f, 1.522f, 1.529f, 1.536f, 1.543f, 1.549f, 1.5545f, 1.5595f, 1.5645f, 1.5695f, 1.5725f, 1.5765f, 1.5815f, 1.5865f, 1.591f, 1.5945f, 1.5975f, 1.601f, 1.605f, 1.609f, 1.614f, 1.620f, 1.627f, 1.633f, 1.6385f, 1.6435f, 1.6485f, 1.6535f, 1.659f, 1.665f, 1.671f, 1.679f, 1.690f, 1.704f, 1.720f, 1.738f, 1.755f, 1.768f, 1.7755f)
        private val COLS = floatArrayOf(0f, .0035f, .0068f, .0098f, .0128f, .0160f, .0200f, .0240f, .0280f, .0322f, .0364f, .0408f, .0455f, .0510f, .0570f, .0635f, .0700f, .0755f)
        /** The nose from the side: height and how far it stands out of the face. */
        private val NOSE = floatArrayOf(1.584f, 0f, 1.590f, .0015f, 1.5935f, .0085f, 1.597f, .0165f, 1.601f, .0215f, 1.6055f, .0232f, 1.610f, .0215f, 1.617f, .0178f, 1.627f, .0135f, 1.638f, .0095f, 1.648f, .0060f, 1.658f, .0038f, 1.672f, 0f)
    }

    private val ring = FloatArray(3)
    private fun nose(z: Float): Float { if (z <= NOSE[0] || z >= NOSE[NOSE.size - 2]) return 0f; var k = 0; while (NOSE[k + 2] < z) k += 2; val t = (z - NOSE[k]) / (NOSE[k + 2] - NOSE[k]); return (NOSE[k + 1] + (NOSE[k + 3] - NOSE[k + 1]) * t * t * (3 - 2 * t)) * nl + hook * hump(0f, (z - 1.632f) / .010f) }
    /** How far flesh and bone stand out (or in) at the front, across and up. */
    private fun relief(x0: Float, z: Float, pit: Boolean): Float { val x = abs(x0); var o = 0f
        val w = (if (z > 1.612f) .0068f + .0030f * step(1.640f, 1.612f, z) else .0098f) * nw; o += nose(z) * exp(-(x / w).pow(2.4f)); o += .0098f * hump((x - .0132f * nw) / .0058f, (z - 1.6005f) / .0062f) * nl
        o -= .0024f * hump((x - .0200f * nw) / .0045f, (z - 1.5985f) / .0070f)                                                                                                             // where the wing meets the cheek
        o -= .0105f * hump((x - .0305f) / .0170f, (z - 1.6465f) / .0115f) + .0040f * hump((x - .0150f) / .0070f, (z - 1.6480f) / .0120f)                                                     // the sockets
        if (pit) o -= .0100f * hump((x - .0315f) / .0128f, (z - 1.6440f) / .0062f)
        o += .0046f * browy * hump((x - .0270f) / .0240f, (z - 1.6660f) / .0070f) + .0012f * browy * hump(x / .010f, (z - 1.6680f) / .0080f)
        o += .0052f * bone * hump((x - .0460f) / .0170f, (z - 1.6200f) / .0130f) - (if (woman || kid) .0008f else .0028f) * bone * hump((x - .0440f) / .0150f, (z - 1.5830f) / .0170f)
        // the fold from the nose down past the mouth
        val fx = .0215f + (1.600f - z) * .36f; o -= (if (old) .0022f else .0010f) * hump((x - fx) / .0040f, 0f) * step(1.606f, 1.596f, z) * step(1.558f, 1.572f, z); o += .0012f * hump((x - fx - .0070f) / .0070f, (z - 1.588f) / .0150f)
        // the mouth: a soft mound over the teeth, the two lips, the line between, the groove above
        o += .0034f * hump(x / .0260f, (z - 1.5710f) / .0170f); val lx = (x / wide).coerceAtMost(1f); val lt = sqrt(1f - lx * lx); o += .0052f * full * lt * exp(-((z - 1.5768f) / .0040f).pow(2)) + .0064f * full * lt * exp(-((z - 1.5652f) / .0046f).pow(2)); o -= .0034f * exp(-((z - 1.5712f) / .0017f).pow(2)) * exp(-(x / (wide * 1.05f)).pow(6)); o -= .0024f * hump((x - wide * 1.04f) / .0040f, (z - 1.5710f) / .0050f)
        o -= .0014f * hump(x / .0028f, (z - 1.5868f) / .0052f); o -= .0040f * hump(x / .0190f, (z - 1.5535f) / .0060f)
        o += .0078f * chin * hump(x / .0170f, (z - 1.5290f) / .0125f); if (i == 8 || i == 10) o -= .0010f * hump(x / .0022f, (z - 1.5270f) / .008f)
        o -= .0024f * hump((x - .066f) / .014f, (z - 1.6760f) / .0200f); return o }
    /** The skin at the front, [x] across and [z] up. */
    fun skinY(x: Float, z: Float, pit: Boolean = false): Float { real?.let { return it.y(x, z) }; at(z, ring); val u = min(1f, abs(x) / ring[1]); return ring[0] + ring[2] * (1f - u.toDouble().pow(E.toDouble())).pow(1.0 / E).toFloat() + relief(x, z, pit) }

    /** A net of points turned into skin: the light is worked out from the points round each one, and every face looks away from the head's middle. */
    fun net(nu: Int, nv: Int, k: Float, loop: Boolean, col: (Int, Int) -> Int, uv: ((Int, Int) -> Float)? = null, midX: Float = 0f, midY: Float = 0f, midZ: Float? = null, pos: (Int, Int, FloatArray) -> Unit) { val w = nu + 1; val p = FloatArray(w * (nv + 1) * 6); val t = FloatArray(3)
        for (b in 0..nv) for (a in 0..nu) { pos(a, b, t); System.arraycopy(t, 0, p, (b * w + a) * 6, 3) }
        for (b in 0..nv) for (a in 0..nu) { fun q(x: Int, y: Int, e: Int) = p[(y.coerceIn(0, nv) * w + (if (loop) (x + nu) % nu else x.coerceIn(0, nu))) * 6 + e]
            val ux = q(a + 1, b, 0) - q(a - 1, b, 0); val uy = q(a + 1, b, 1) - q(a - 1, b, 1); val uz = q(a + 1, b, 2) - q(a - 1, b, 2); val vx = q(a, b + 1, 0) - q(a, b - 1, 0); val vy = q(a, b + 1, 1) - q(a, b - 1, 1); val vz = q(a, b + 1, 2) - q(a, b - 1, 2)
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx; val l = sqrt(nx * nx + ny * ny + nz * nz); val o = (b * w + a) * 6; if (l < 1e-10f) { nx = 0f; ny = 0f; nz = if (b == 0) -1f else 1f } else { nx /= l; ny /= l; nz /= l }
            if (nx * (p[o] - midX) + ny * (p[o + 1] - midY) + nz * (if (midZ == null) 0f else p[o + 2] - midZ) < 0 && l >= 1e-10f) { nx = -nx; ny = -ny; nz = -nz }; p[o + 3] = nx; p[o + 4] = ny; p[o + 5] = nz }
        fun e(a: Int, b: Int) { val o = (b * w + a) * 6; m.v(p[o], p[o + 1], p[o + 2], p[o + 3], p[o + 4], p[o + 5], col(a, b), uv?.invoke(a, b) ?: (a.toFloat() / nu), p[o + 2], k) }
        for (b in 0 until nv) for (a in 0 until nu) { val o = (b * w + a) * 6; val c = o + 6; val d = o + w * 6; val ax = p[c] - p[d]; val ay = p[c + 1] - p[d + 1]; val az = p[c + 2] - p[d + 2]; val g = d + 6; val bx = p[g] - p[o]; val by = p[g + 1] - p[o + 1]; val bz = p[g + 2] - p[o + 2]
            val f = (ay * bz - az * by) * (p[o + 3] + p[g + 3]) + (az * bx - ax * bz) * (p[o + 4] + p[g + 4]) + (ax * by - ay * bx) * (p[o + 5] + p[g + 5]); if (f > 0) { e(a, b); e(a + 1, b); e(a + 1, b + 1); e(a, b); e(a + 1, b + 1); e(a, b + 1) } else { e(a, b); e(a + 1, b + 1); e(a + 1, b); e(a, b); e(a, b + 1); e(a + 1, b + 1) } } }

    // ---------------------------------------------------------------- the skin
    /** The skin's own colour there: blood in cheeks, nose and ears, shade in the sockets, the shadow of a beard. */
    private fun flesh(x0: Float, y: Float, z: Float): Int { val x = abs(x0); if (y < 0f) return skin; var c = skin; if (real != null) { val red = tone(skin, 1.02f, .84f, .80f); c = mix(c, red, (if (paint >= 2) .22f else .34f) * hump((x - .0460f) / .0190f, (z - 1.6060f) / .0150f) + .30f * hump(x / .0150f, (z - 1.6040f) / .0100f)); if (!woman && !kid) { val s = step(1.600f, 1.580f, z) * step(.02f, .05f, y); c = mix(c, tone(mix(skin, hair, .25f), .94f, .96f, 1f), s * (.06f + .24f * r(12))) }; return c }; val red = tone(skin, 1.02f, .80f, .76f)
        c = mix(c, red, (if (paint >= 2) .16f else if (woman) .40f else .34f) * hump((x - .0440f) / .0200f, (z - 1.6080f) / .0170f) + .45f * hump(x / .0140f, (z - 1.6020f) / .0100f) + .25f * hump(x / .016f, (z - 1.529f) / .012f))
        c = mix(c, tone(skin, .80f, .70f, .70f), .55f * hump((x - .0290f) / .0190f, (z - 1.6360f) / .0070f) * (if (old) 1.3f else .7f) + .35f * hump((x - .0290f) / .0190f, (z - 1.6540f) / .0070f)); c = mix(c, tone(skin, .74f, .62f, .58f), .55f * hump((x - .0190f * nw) / .0036f, (z - 1.5975f) / .0060f))
        if (!woman && !kid) { val s = step(1.603f, 1.586f, z) * step(.02f, .05f, y) * (1f - hump(x / .030f, (z - 1.571f) / .007f)) * (if (x < .013f && z > 1.58f) .6f else 1f); c = mix(c, tone(mix(skin, hair, .25f), .92f, .95f, 1f), s * (.10f + .30f * r(12))) }; return c }
    /** The whole of a real head: skin, lips and lids in one, the eyes in their sockets, lashes and brows. */
    fun living() { val h = real ?: return; val lipC = lips(); val lash = mix(hair, 0x0A0705, if (woman) .95f else .80f); val made = if (paint >= 2) .80f else if (paint == 1) .40f else if (woman) .14f else 0f
        StreetHeads.skin(m, h, if (fine) 0 else 1) { x, y, z, lip, dark, lid, ear -> var c = flesh(x, y, z); val s = if (x > 0) 1 else -1; val ex = x - h.eye(s, 0); val ez = z - h.eye(s, 2)
            if (y > .02f && made > 0f) c = mix(c, if (paint >= 2) 0x2A1A26 else 0x8A5A4E, made * hump(ex / .0165f, (ez - .0065f) / .0075f)); if (ear > .3f) c = mix(c, tone(skin, 1f, .82f, .77f), .6f); c = mix(c, lipC, step(.25f, .80f, lip)); val d = 1f - .72f * dark; c = tone(c, .14f + .86f * d, .05f + .95f * d, .04f + .96f * d); mix(c, lash, lid * (if (woman) .75f else .35f)) }
        val iris = if (eye >= 0) eye else intArrayOf(0x5A3A20, 0x3A2414, 0x6E8290, 0x5E7848, 0x6E4A24, 0x2C1C12)[(i * 5 + 2) % 6]; val seg = if (fine) 24 else 12; val q = .0156f
        for (s in intArrayOf(-1, 1)) { val cx = h.eye(s, 0); val cy = h.eye(s, 1); val cz = h.eye(s, 2); val rr = floatArrayOf(0f, .0021f, .0025f, .0043f, .0056f, .0061f, .0067f, .0090f, .0125f, .0150f); val tx = -s * .03f
            net(seg, rr.size - 1, K.FLAT, true, { a, b -> val an = a * 2 * PI.toFloat() / seg; val up = sin(an) * rr[b] / .0114f; val white = mix(0xECE7E1, 0xC99C8E, step(.0085f, .0150f, rr[b])); val c = when { b <= 1 -> 0x050404; b == 2 -> mix(iris, 0, .45f); b == 3 -> mix(iris, 0xFFE2B8, .10f + .12f * ((a * 7) % 3)); b == 4 -> iris; b == 5 -> mix(iris, 0, .60f); b == 6 -> mix(white, iris, .30f); else -> white }; mix(c, 0x1A1210, .62f * step(.12f, .62f, up)) }, null, cx, cy, cz) { a, b, t -> val an = a * 2 * PI.toFloat() / seg; val x = cos(an) * rr[b]; val z = sin(an) * rr[b]; val y = sqrt(max(0f, q * q - x * x - z * z)) + (if (b < 6) .0004f * (1f - rr[b] / .0067f) else 0f); t[0] = cx + x + y * tx; t[1] = cy + y - x * tx; t[2] = cz + z }
            m.ball(cx - .0022f + q * tx, cy + q - .0002f, cz + .0024f, .0011f, .0004f, .0011f, 0xFFFFFF, K.GLOW, 6, 4); brow(s) }
        if (!kid) StreetHeads.lashes(m, h, lash, if (paint >= 2) .42f else if (woman) .20f else .06f, if (!fine) 0f else if (paint >= 2) .95f else if (woman) .75f else .35f) }
    fun skull() { val COLS = if (fine) COLS else floatArrayOf(0f, .0068f, .0128f, .0200f, .0322f, .0455f, .0570f, .0700f, .0755f); val ROWS = if (fine) ROWS else floatArrayOf(1.506f, 1.511f, 1.522f, 1.536f, 1.549f, 1.5645f, 1.5725f, 1.5815f, 1.591f, 1.5975f, 1.605f, 1.614f, 1.627f, 1.6385f, 1.6485f, 1.659f, 1.671f, 1.690f, 1.720f, 1.755f, 1.7755f)
        val half = COLS.size - 1; val back = if (fine) 7 else 4; val nu = (half + back) * 2; val an = FloatArray(nu + 1); val hp = PI.toFloat() / 2
        // the angles that lie at those places at the height of the eyes, then on round the back
        fun turn(x: Float) = hp - acos((x / .0778f).toDouble().pow(E / 2.0).toFloat().coerceIn(-1f, 1f))
            val last = turn(COLS[half])
        for (q in 0..nu) { val s = if (q <= nu / 2) 1 else -1; val h = if (q <= nu / 2) q else nu - q; an[q] = hp - s * (if (h <= half) turn(COLS[h]) else last + (PI.toFloat() - last) * (h - half) / back) }
        val at = FloatArray(3); val px = FloatArray((nu + 1) * ROWS.size * 3)
        for (b in ROWS.indices) { at(ROWS[b], at); for (a in 0..nu) { val x = at[1] * ex(an[a]); val s = sin(an[a]); val o = (b * (nu + 1) + a) * 3; px[o] = x; px[o + 1] = at[0] + at[2] * ey(an[a]) + (if (s > 0) relief(x, ROWS[b], true) * step(.02f, .30f, s) else 0f); px[o + 2] = ROWS[b] } }
        net(nu, ROWS.size - 1, K.SKIN, true, { a, b -> val o = (b * (nu + 1) + a) * 3; flesh(px[o], px[o + 1], px[o + 2]) }, null, 0f, 0f, 1.62f) { a, b, t -> System.arraycopy(px, (b * (nu + 1) + a) * 3, t, 0, 3) } }

    // ---------------------------------------------------------------- eyes
    fun eyes() { val iris = if (eye >= 0) eye else intArrayOf(0x5A3A20, 0x3A2414, 0x6E8290, 0x5E7848, 0x6E4A24, 0x2C1C12)[(i * 5 + 2) % 6]; val lash = mix(hair, 0x0A0705, if (woman) .95f else .75f); val z0 = 1.6440f; val rx = .0152f; val ry = .0112f; val rz = .0118f
        for (s in intArrayOf(-1, 1)) { val cx = s * .0315f; val yc = skinY(cx, z0) + .0016f - ry
            fun ball(x: Float, z: Float): Float { val q = 1f - ((x - cx) / rx).pow(2) - ((z - z0) / rz).pow(2); return if (q <= 0f) -1f else yc + ry * sqrt(q) }
            // the white, the coloured ring with its dark edge, the pupil
            val rr = if (!fine) floatArrayOf(0f, .0019f, .0025f, .0040f, .0052f, .0058f, .0066f, .0114f) else floatArrayOf(0f, .0020f, .0024f, .0040f, .0052f, .0058f, .0063f, .0086f, .0114f); val mid = z0 + .0004f; val look = cx - s * .0006f
            val seg = if (fine) 20 else 10; net(seg, rr.size - 1, K.FLAT, true, { a, b -> val up = sin(a * 2 * PI.toFloat() / seg) * rr[b] / .0114f; val white = mix(0xF1ECE6, 0xD9B4A6, step(.0075f, .0125f, rr[b])); val c = when { b <= 1 -> 0x070605; b == 2 -> mix(iris, 0, .35f); b == 3 -> mix(iris, 0xFFE8C0, .16f + .10f * ((a * 7) % 3)); b == 4 -> iris; b == 5 -> mix(iris, 0, .62f); else -> white }; mix(c, 0x1A1210, .50f * step(.10f, .75f, up)) }, null, cx, yc, z0) { a, b, t -> val n = a * 2 * PI.toFloat() / seg; val x = look + cos(n) * rr[b]; val z = mid + sin(n) * rr[b]; t[0] = x; t[2] = z; t[1] = max(ball(x, z), yc) + (if (b < 6) .0004f * (1f - rr[b] / .0063f) else 0f) }
            m.ball(look - .0018f, max(ball(look - .0018f, mid + .0021f), yc) + .0005f, mid + .0021f, .00085f, .0004f, .00085f, 0xFFFFFF, K.GLOW, 6, 4)
            // the lids: from the almond's edge out to where they are the face again
            val x0 = cx - s * .0148f; val x1 = cx + s * .0150f; val n = if (fine) 18 else 8
            fun lie(x: Float, z: Float): Float { val f = skinY(x, z); val b = ball(x, z) + .0013f; val h = .0012f; return if (b < 0f) f else { val d = ((b - f) / h * .5f + .5f).coerceIn(0f, 1f); f + (b - f) * d + h * d * (1 - d) } }
            fun edge(q: Float, up: Boolean): Float = z0 - .0006f + tilt * (q - .3f) + (if (up) .0060f * big * sin(PI.toFloat() * q.toDouble().pow(.88).toFloat()).coerceAtLeast(0f).toDouble().pow(.72).toFloat() else -.0044f * big * sin(PI.toFloat() * q.toDouble().pow(1.12).toFloat()).coerceAtLeast(0f).toDouble().pow(.85).toFloat())
            for (up in booleanArrayOf(true, false)) { val v = floatArrayOf(-.10f, 0f, .10f, .30f, .48f, .60f, .80f, 1f); val out = if (up) .0098f else .0085f; val e = if (up) 1 else -1
                net(n, v.size - 1, K.SKIN, false, { a, b -> val q = a / n.toFloat(); if (b <= 1) (if (up) lash else tone(skin, .86f, .62f, .58f)) else if (b == 2) (if (up) mix(skin, lash, if (paint >= 2) .92f else if (woman) .62f else .30f) else tone(skin, .94f, .80f, .78f)) else { val cr = if (up && b == 4) .34f else 0f; mix(mix(flesh(x0 + (x1 - x0) * q, 1f, z0 + e * .006f), tone(skin, .58f, .42f, .38f), cr), if (paint >= 2) 0x2A1A26 else 0x9A6A5E, if (!up && paint < 2) 0f else if (paint >= 2) (if (up) .72f else .40f) * (1f - v[b]) else if (paint == 1) .45f * (1f - v[b]) else 0f) } }, { _, _ -> .25f }, cx, yc, null) { a, b, t -> val q = a / n.toFloat(); val x = x0 + (x1 - x0) * q; val g = v[b]; val z = edge(q, up) + e * (if (g < 0) g * .010f else g * out * (.55f + .45f * sin(PI.toFloat() * q))); t[0] = x; t[2] = z; t[1] = if (g < 0) max(ball(x, z), lie(x, z) - .0012f) - .0002f else lie(x, z) + (if (g >= .99f) -.0001f else .0004f) - (if (up && b == 4) .0009f else 0f) + (if (b == 1) .0003f else 0f) } }
            // lashes: a fringe that stands out and up
            if (!kid && fine) { val f = if (woman) 15 else 9; val l = if (woman) .0058f else .0030f; for (g in 0 until f) { val q = .10f + .86f * g / (f - 1); val x = x0 + (x1 - x0) * q; val z = edge(q, true); val y = lie(x, z) + .0002f; val dx = s * (q - .42f) * l * .9f; val w = if (woman) .00055f else .00040f; val c = l * (.7f + .5f * q); m.v(x - w, y, z, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT); m.v(x + w, y, z, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT); m.v(x + dx, y + c * .75f, z + c * .50f, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT); m.v(x + w, y, z, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT); m.v(x - w, y, z, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT); m.v(x + dx, y + c * .75f, z + c * .50f, 0f, 1f, .2f, lash, 0f, 0f, K.FLAT) } }
            brow(s) } }
    /** An eyebrow, hair by hair: each a small slanting blade that lies on the skin. */
    private fun brow(s: Int) { val n = if (fine) 34 else 11; val fat = if (fine) 1f else 2.6f; val th = (if (woman) .0040f else .0068f + .0024f * r(13)) * (if (i == 2) 1.2f else 1f); val c = if (paint >= 3) 0x2A2226 else if (woman && hair and 0xff > 0x35) StreetWorld.shade(hair, .42f) else StreetWorld.shade(hair, if (old) .8f else .55f)
        for (g in 0 until n) { val q = g / (n - 1f); for (row in 0..1) { val x = .0118f + .0385f * q; val top = (if (woman) .0052f else .0030f) * sin(PI.toFloat() * (.12f + .72f * q)) - (if (q > .62f) (q - .62f) * .0075f else 0f); val h = th * (if (q < .12f) .55f + q * 3.7f else (1f - (q - .12f) / .88f).toDouble().pow(.55).toFloat() + .10f); val z = 1.6660f + top + (row * .45f + StreetShapes.rnd(g, row + i) * .18f) * h; val up = .85f - 1.15f * q + (if (row == 1) -.45f else .1f); val l = .0062f * (.8f + .4f * StreetShapes.rnd(g, 5 + row)); val dx = cos(up) * l; val dz = sin(up) * l * .75f; val w = .00105f * fat
            val ax = x; val bx = x + dx; val nz = dx / l * w; val nx = -dz / l * w; fun y(a: Float, b: Float) = skinY(s * a, b) + .0009f
            val k = mix(c, skin, .10f + .15f * StreetShapes.rnd(g, 9)); fun v(a: Float, b: Float) = m.v(s * a, y(a, b), b, s * .2f, .95f, .25f, k, .3f, b, K.FLAT)
            if (s > 0) { v(ax + nx, z + nz); v(ax - nx, z - nz); v(bx, z + dz) } else { v(ax - nx, z - nz); v(ax + nx, z + nz); v(bx, z + dz) } } } }

    // ---------------------------------------------------------------- mouth, nostrils, ears
    /** Lines drawn on the face: a stroke along [q] (x, z, x, z and on), [w0] wide where it begins and [w1] where it ends. */
    private fun ink(w0: Float, w1: Float, vararg q: Float) { val k = q.size / 2 - 1; val n = k * (if (fine) 4 else 1); net(1, n, K.CLOTH, false, { _, _ -> 0x0E0C10 }, null, 0f, -.02f, 1.62f) { a, b, t -> val u = b * k / n.toFloat(); val i = min(k - 1, u.toInt()); val f = u - i; val dx = q[i * 2 + 2] - q[i * 2]; val dz = q[i * 2 + 3] - q[i * 2 + 1]; val l = max(1e-5f, hypot(dx, dz)); val w = (w0 + (w1 - w0) * b / n) * (a - .5f); val x = q[i * 2] + dx * f - dz / l * w; val z = q[i * 2 + 1] + dz * f + dx / l * w; t[0] = x; t[2] = z; t[1] = skinY(x, z) + .0008f } }
    /** What is painted round the eyes: a line drawn out over their corners, and with [marks] a few signs under them and on the brow. */
    fun drawn(marks: Boolean) { val z0 = 1.644f; for (s in intArrayOf(-1, 1)) { ink(.0036f, .0004f, s * .0435f, z0 + .0012f, s * .0520f, z0 + .0062f, s * .0600f, z0 + .0125f); ink(.0018f, .0006f, s * .0170f, z0 - .0010f, s * .0125f, z0 - .0045f)
            if (marks) { for ((x, l) in listOf(.0315f to .024f, .0245f to .013f, .0385f to .014f)) { ink(.0013f, .0005f, s * x, z0 - .0125f, s * x, z0 - .0125f - l); m.ball(s * x, skinY(s * x, z0 - .0145f - l) + .0008f, z0 - .0145f - l, .0011f, .0004f, .0011f, 0x0E0C10, K.CLOTH, 6, 4) }; ink(.0012f, .0012f, s * .0265f, z0 - .0230f, s * .0365f, z0 - .0230f); ink(.0014f, .0005f, s * .0050f, z0 + .0260f, s * .0100f, z0 + .0330f, s * .0050f, z0 + .0400f) } } }
    private fun lips() = if (paint == 1) mix(skin, 0xA81C2C, .78f) else if (paint >= 3 && woman) 0x141014 else if (paint == 2 && woman) mix(skin, 0x34101F, .86f) else if (woman) mix(tone(skin, .84f, .52f, .50f), 0xB23A44, .20f + .45f * r(14)) else if (real != null) tone(skin, .90f, .74f, .71f) else tone(skin, .86f, .66f, .62f)
    fun mouth() { val lip = lips(); val n = if (fine) 22 else 10; val dark = tone(lip, .34f, .22f, .22f)
        fun line(x: Float): Float { val q = (abs(x) / wide).coerceAtMost(1f); return 1.5712f - .0010f * exp(-(x / .004f).pow(2)) + .0031f * q * q }
        fun top(x: Float): Float { val q = (abs(x) / wide).coerceAtMost(1f); return line(x) + (.0074f * full * (1f - q.toDouble().pow(1.7).toFloat()) - .0014f * full * exp(-(x / .0026f).pow(2))) }
        fun low(x: Float): Float { val q = (abs(x) / wide).coerceAtMost(1f); return line(x) - .0088f * full * (1f - q.toDouble().pow(2.4).toFloat()) }
        for (up in booleanArrayOf(true, false)) net(n, 5, K.LIP, false, { _, b -> when (b) { 0 -> dark; 1 -> tone(lip, if (up) .74f else .90f, if (up) .66f else .84f, if (up) .66f else .84f); 5 -> mix(lip, skin, .35f); else -> if (up) tone(lip, .92f, .90f, .90f) else tone(lip, 1.05f, 1.03f, 1.03f) } }, null, 0f, 0f, null) { a, b, t -> val x = -wide + 2 * wide * a / n; val z = line(x) + ((if (up) top(x) else low(x)) - line(x)) * floatArrayOf(0f, .12f, .35f, .62f, .85f, 1f)[b]; t[0] = x; t[2] = z; t[1] = skinY(x, z) + (if (b == 5) .0001f else if (b == 0 && paint >= 3) .0021f else .0008f); if (b == 0 && paint >= 3) t[2] += if (up) -.0004f else .0004f }
        for (s in intArrayOf(-1, 1)) { val x = s * .0066f * nw; val z = 1.5945f; val y = skinY(x, z) - .0012f; m.ball(x, y, z, .0038f * nw, .0046f, .0020f, tone(skin, .22f, .13f, .12f), K.FLAT, 9, 5) } }
    fun ears() { val n = if (fine) 18 else 9; val red = tone(skin, 1f, .84f, .80f); val rings = floatArrayOf(1f, 1.03f, .92f, .80f, .68f, .52f, .34f, 0f); val lift = floatArrayOf(0f, .0068f, .0088f, .0040f, .0052f, .0056f, -.0010f, -.0036f)
        for (s in intArrayOf(-1, 1)) net(n, rings.size - 1, K.SKIN, true, { _, b -> when (b) { 3 -> tone(skin, .80f, .62f, .58f); 6 -> tone(skin, .66f, .46f, .42f); 7 -> tone(skin, .36f, .22f, .20f); else -> red } }, { _, _ -> .5f }, s * .060f, .0f, 1.632f) { a, b, t -> val q = a * 2 * PI.toFloat() / n; val c = cos(q); val sn = sin(q); val g = rings[b]
            // an egg, wide on top, with a lobe; it leans back and stands off behind
            val h = (if (sn > 0) .0300f else .0290f) * g; val d = (.0175f + .0035f * sn) * g; val z = 1.6300f + sn * h - (if (b > 4) (b - 4) * .0009f else 0f); val y = -.0030f + c * d - sn * .0050f + (if (b > 4) .0012f * (b - 4) else 0f); at(z, ring); val u = ((y - ring[0]) / ring[2]).coerceIn(-1f, 1f); val x = ring[1] * (1f - abs(u).toDouble().pow(E.toDouble())).pow(1.0 / E).toFloat()
            t[0] = s * (x - .0010f + lift[b] + (if (b in 1..5) .0055f * (.5f - .5f * c) * (if (sn < -.6f) .4f else 1f) else 0f)); t[1] = y; t[2] = z } }

    // ---------------------------------------------------------------- hair
    private fun noise(a: Float, n: Int, s: Int): Float { val q = a / (2 * PI.toFloat()) * n; val f = floor(q); val t = q - f; val u = t * t * (3 - 2 * t); fun h(k: Int) = StreetShapes.rnd(Math.floorMod(k, n), s * 131 + i)
            return h(f.toInt()) * (1 - u) + h(f.toInt() + 1) * u }
    /**
     * Hair from the crown down to [low], told for every angle, [thick] at an angle and a height: a ground of locks, no two of one thickness, with a ragged edge; over it [locks] single ones of [long] metres that part from it.
     * [part] is how strongly it falls to one side of the brow.
     */
    fun hair(c: Int, k: Float, low: (Float) -> Float, locks: Int, long: Float, lift: Float, thick: (Float, Float) -> Float) { val nu = if (fine) 56 else 28; val nv = if (fine) 15 else 9; val top = 1.7768f; val cl = k == K.TINT2; val pt = FloatArray(3)
        fun lo(a: Float) = low(a) + (if (cl) 0f else (noise(a, 40, 3) - .5f) * .012f)
        fun z(a: Float, t: Float): Float { val l = lo(a); return if (l > 1.62f) top - (top - l) * t * t * (1.6f - .6f * t) else { val m1 = 1.700f; if (t < .40f) top - (top - m1) * (t / .4f) * (t / .4f) else m1 - (m1 - l) * ((t - .4f) / .6f) } }
        fun put(a: Float, z: Float, g: Float, o: FloatArray) { at(max(z, 1.556f), pt); o[0] = ex(a) * (pt[1] + g); o[1] = pt[0] + ey(a) * (pt[2] + g); o[2] = z + g * .75f * step(1.70f, 1.776f, z) }
        fun wave(a: Float, z: Float) = if (cl) 1f else .62f + .76f * noise(a + (1.77f - z) * .9f, 26, 5)
        net(nu, nv, k, true, { a, b -> if (cl) c else StreetWorld.shade(c, (.78f + .44f * noise(a * 2 * PI.toFloat() / nu, 28, 8)) * (if (b == nv) .72f else 1f)) }, { a, _ -> a * 6f / nu }, 0f, -.01f, 1.62f) { a, b, t -> val an = a % nu * 2 * PI.toFloat() / nu; val q = b / nv.toFloat(); val zz = z(an, q); put(an, zz, thick(an, zz) * wave(an, zz) * (if (b == nv) .22f else if (b == nv - 1) .75f else 1f), t); if (b == 0) { t[0] = 0f; t[1] = pt[0]; t[2] += .001f } }
        if (!fine) return; val a0 = FloatArray(3); val a1 = FloatArray(3); val a2 = FloatArray(3)
        val more = 3; for (g in 0 until locks * more) { val an = StreetShapes.rnd(g, i * 7 + 1) * 2 * PI.toFloat(); val l0 = lo(an); val s = .15f + .75f * StreetShapes.rnd(g, i * 7 + 2); val zs = min(1.768f, l0 + (1.772f - l0) * s); val ln = long * (.6f + .8f * StreetShapes.rnd(g, i * 7 + 3)); val drift = (StreetShapes.rnd(g, i * 7 + 4) - .5f) * .9f; val w0 = (.0014f + .0042f * StreetShapes.rnd(g, i * 7 + 5) * StreetShapes.rnd(g, 55)); val col = StreetWorld.shade(c, .70f + .50f * StreetShapes.rnd(g, i * 7 + 6)); val n = 5; val u = StreetShapes.rnd(g, 77) * 5f
            val r = FloatArray((n + 1) * 9); for (q in 0..n) { val t = q / n.toFloat(); val zz = (zs - ln * t * (if (zs > 1.745f) .55f + .45f * t else 1f)).coerceAtLeast(l0 - .012f); val aa = an + drift * t * (if (zs > 1.745f) 1.1f else .22f); val gl = thick(aa, zz) * wave(aa, zz) + .0024f + .0026f * StreetShapes.rnd(g, 92) + lift * sin(PI.toFloat() * min(1f, t * .8f + .1f)) * (.4f + StreetShapes.rnd(g, 91)); val w = w0 * (if (q == 0) .35f else (1f - t * t)) + .0003f; at(max(zz, 1.556f), pt); val da = w / max(.03f, hypot(pt[1], pt[2]) * .75f); put(aa - da, zz, gl, a0); put(aa + da, zz, gl, a1); put(aa, zz, gl + w * .22f, a2); for (e in 0..2) { r[q * 9 + e] = a0[e]; r[q * 9 + 3 + e] = a2[e]; r[q * 9 + 6 + e] = a1[e] } }
            net(2, n, k, false, { _, b -> if (b == n) StreetWorld.shade(col, .85f) else col }, { x, _ -> u + x * .10f }, 0f, -.01f, 1.62f) { x, b, t -> System.arraycopy(r, b * 9 + x * 3, t, 0, 3) } } }
    /** A beard ([full]) or what stands after some days, and the moustache: the face's own skin a little farther out, in tufts, thinning towards the cheeks. */
    fun beard(deep: Float, moustache: Boolean, cheeks: Boolean) { val n = if (fine) 40 else 20; val rows = if (fine) 14 else 6; val c = StreetWorld.shade(hair, if (old) .9f else .72f); val tufts = if (fine) 46 else 18; val fat = if (fine) 1f else 2.4f
        if (cheeks) net(n, rows, K.HAIR, false, { a, b -> StreetWorld.shade(c, .72f + .5f * StreetShapes.rnd(a, b)) }, { a, _ -> a * 4.7f / n }, 0f, 0f, 1.58f) { a, b, t -> val x = -1f + 2f * a / n; val an = PI.toFloat() / 2 - x * 1.50f; val ax = abs(x); val up = if (ax < .16f) 1.5565f else if (ax < .34f) 1.5565f + (ax - .16f) / .18f * .0255f else 1.582f + (ax - .34f) / .66f * .060f; val lo = 1.508f + ax * ax * .036f; val q = b / rows.toFloat(); val z = lo + (up + (StreetShapes.rnd(a, 3) - .5f) * .005f - lo) * q; at(z, ring); val xx = ring[1] * ex(an); val g = deep * (if (b == rows) .0f else if (b == 0) .5f else 1f) * (.75f + .5f * StreetShapes.rnd(a, b + 40)) * step(1f, .82f, ax).coerceAtLeast(.25f); val s = sin(an)
            t[0] = xx * (1f + g / .07f); t[1] = (if (real != null && s > .25f) skinY(xx, z) else ring[0] + ring[2] * ey(an) + relief(xx, z, false) * step(.02f, .30f, s)) + g * s + (if (b == rows) -.0006f else .0004f); t[2] = z - (if (b < 3) g * .6f else 0f) }
        if (moustache) for (g in 0 until tufts) for (row in 0..1) { val q = -1f + 2f * g / (tufts - 1f); val x = q * wide * 1.08f; val z = 1.5895f - row * .0040f - abs(q) * .0052f; val l = .0085f * (.8f + .4f * StreetShapes.rnd(g, row)); val dx = q * .0052f; val y0 = skinY(x, z) + .0018f; val z1 = max(z - l, 1.5715f - .0080f * step(.7f, 1f, abs(q))); val y1 = skinY(x + dx, z1) + .0030f; val w = .0013f * fat; val k = StreetWorld.shade(c, .75f + .5f * StreetShapes.rnd(g, row + 7)); m.v(x - w, y0, z, 0f, .9f, .4f, k, g * .1f, z, K.FLAT); m.v(x + dx, y1, z1, 0f, 1f, -.1f, k, g * .1f, z1, K.FLAT); m.v(x + w, y0, z, 0f, .9f, .4f, k, g * .1f, z, K.FLAT); m.v(x - w, y0, z, 0f, .9f, .4f, k, g * .1f, z, K.FLAT); m.v(x + w, y0, z, 0f, .9f, .4f, k, g * .1f, z, K.FLAT); m.v(x + dx, y1, z1, 0f, 1f, -.1f, k, g * .1f, z1, K.FLAT) } }

    /** A headscarf: it frames the face from the brow to under the chin with a turned edge, lies over a bun behind, and is wrapped round the neck and over the chest in folds. */
    fun scarf() { val n = if (fine) 48 else 24; val rows = if (fine) 14 else 7; val pi = PI.toFloat(); fun crease(a: Float, t: Float, k: Int): Float { val q = 1 - abs(2 * noise(a, 22, k) * (1 - t) + 2 * noise(a + .3f, 13, k + 1) * t - 1); return q * q - .35f }
        // from the edge round the face back to the middle of the back of the head
        net(n, rows, K.TINT2, true, { _, b -> if (b == 0) 0xC4C4C4 else 0xFFFFFF }, null, 0f, -.02f, 1.62f) { a, b, t -> val f = (a % n) * 2 * pi / n; val c = cos(f); val s = sin(f)
            val ex = .0640f * c * (if (s < 0) 1f - .16f * s * s else 1f); val ez = 1.6040f + s * (if (s > 0) .0980f else .0960f); val fy = if (ez > 1.515f) skinY(ex, ez) else .058f
            val q = (b - 1).coerceAtLeast(0) / (rows - 1f); 
            if (b == 0) { t[0] = ex * .985f; t[2] = 1.6040f + (ez - 1.6040f) * .985f; t[1] = fy + .0015f } else { // widest over the ears, closing behind
                val g = .0075f * crease(f, q, 60) * (1 - q)
                val rx = if (q < .34f) .0640f + (.0955f - .0640f) * sin(q / .34f * pi / 2) else .0955f * cos((q - .34f) / .66f * pi / 2).toDouble().pow(.72).toFloat(); val up = if (q < .34f) .0980f + (.1840f - .0980f) * sin(q / .34f * pi / 2) else .1840f * cos((q - .34f) / .66f * pi / 2).toDouble().pow(.72).toFloat(); val dn = if (q < .34f) .0960f + .010f * q else .0990f * cos((q - .34f) / .66f * pi / 2).toDouble().pow(.72).toFloat()
                t[0] = c * (rx + g); t[2] = 1.6040f + s * ((if (s > 0) up else dn) + g); t[1] = (fy + .0070f) + (-.1280f - fy - .0070f) * (if (q < .34f) (q / .34f) * (q / .34f) * .46f + q * .10f else .494f + (q - .34f) / .66f * .506f)
                // never inside the head
                val lie = if (fine) .011f else .017f; at(t[2], ring); val u = t[0] / (ring[1] + lie); val o = (t[1] - ring[0]) / (ring[2] + lie); val d = sqrt(u * u + o * o); if (d < 1f && d > .01f && q > .2f) { t[0] /= d; t[1] = ring[0] + (t[1] - ring[0]) / d } } }
        // round the neck and over the chest
        val zs = floatArrayOf(1.285f, 1.300f, 1.325f, 1.350f, 1.375f, 1.400f, 1.420f, 1.440f, 1.460f, 1.480f, 1.500f, 1.520f, 1.540f, 1.560f); val wx = floatArrayOf(.150f, .163f, .170f, .170f, .164f, .148f, .126f, .102f, .086f, .079f, .076f, .074f, .071f, .064f); val wy = floatArrayOf(.138f, .144f, .142f, .136f, .128f, .119f, .108f, .095f, .086f, .083f, .082f, .080f, .074f, .064f)
        net(n, zs.size - 1, K.TINT2, true, { _, b -> if (b == 0) 0xC8C8C8 else 0xFFFFFF }, null, 0f, 0f, null) { a, b, t -> val f = (a % n) * 2 * pi / n; val s = sin(f); val q = b / (zs.size - 1f); val swing = (f + q * 1.3f).let { if (it > 2 * pi) it - 2 * pi else it }; val g = (.0125f * crease(swing, q, 64) + .0060f * sin(zs[b] * 210f + cos(f) * 3.4f + noise(f, 9, 70) * 4f)) * (.5f + .5f * sin(pi * min(1f, q * 1.15f)))
            t[0] = cos(f) * (wx[b] + g); t[1] = (if (b > 8) .004f else -.002f) + s * (wy[b] + g); t[2] = zs[b] + (if (b < 5) (1 - b / 5f) * (.040f * cos(f) * cos(f) - .020f * max(0f, s)) else -.052f * max(0f, s) * ((b - 5) / 8f)) } }
}
