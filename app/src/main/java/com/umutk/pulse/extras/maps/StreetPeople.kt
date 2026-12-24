package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The people of the street, each body drawn over as one skin from ring to ring, so that nothing looks put together from tubes. Parts 1 and 2 are the legs, 3 and 4 the arms:
 * the shader bends them at the hip, knee, shoulder and elbow by how far down a point lies, which is why everything hangs straight here.
 */
internal object StreetPeople {
    const val COUNT = 14
    fun woman(i: Int) = i == 3 || i == 4 || i == 5 || i == 6 || i == 9 || i == 11
    private val SKIN = intArrayOf(0xE2B391, 0xC98F69, 0xD9A680, 0xEBC3A4, 0xDDA884, 0xE6BC9C, 0xD29C76, 0xEBC3A4, 0xD8A27C, 0xE4B594, 0xE0AE8A, 0xEDC8AC, 0xB97F58, 0xDBA782)
    private val HAIR = intArrayOf(0x2A1C14, 0x35261C, 0x9A9692, 0x5B3A22, 0x1D1512, 0x9C6A3A, 0x3A2A5A, 0x4A2E1C, 0x17120F, 0x8A5A30, 0x3B3633, 0xB98A4E, 0x120E0C, 0x33221A)
    private val SHOES = intArrayOf(0xE9E7E2, 0x1C1917, 0x4A3222, 0x8A5A3C, 0xB03A3A, 0x2A2422, 0xF0EEE9, 0xD9483B, 0xF2F2F0, 0xE77FA0, 0x2B1C14, 0x1A1A1C, 0x22262B, 0xF4F4F2)
    /** Heights up the head with its middle and half widths there: chin to crown. */
    private val HEAD = floatArrayOf(1.512f, .046f, .024f, .024f, 1.522f, .036f, .042f, .046f, 1.545f, .020f, .059f, .070f, 1.580f, .009f, .069f, .088f, 1.620f, .004f, .0765f, .0955f, 1.660f, .000f, .081f, .1005f, 1.700f, -.005f, .0805f, .1005f, 1.735f, -.009f, .070f, .088f, 1.760f, -.011f, .046f, .060f, 1.774f, -.012f, .004f, .005f)

    private fun head(z: Float, out: FloatArray) { val n = HEAD.size / 4; if (z <= HEAD[8]) { out[0] = .012f; out[1] = .062f; out[2] = .078f; if (z > HEAD[0]) { out[0] = HEAD[9]; out[1] = HEAD[10]; out[2] = HEAD[11] }; return }
        for (i in 0 until n - 1) { val a = HEAD[i * 4]; val b = HEAD[i * 4 + 4]; if (z <= b) { val t = (z - a) / (b - a); for (k in 0..2) out[k] = HEAD[i * 4 + 1 + k] + (HEAD[i * 4 + 5 + k] - HEAD[i * 4 + 1 + k]) * t; return } }; for (k in 0..2) out[k] = HEAD[(n - 1) * 4 + 1 + k] }

    /** A skin over rings of (height, middle x, middle y, half width, half depth), from the angle [a0] to [a1] (a quarter turn is the front). [sq] above 2 makes the rings squarer. */
    private fun SMesh.loft(r: FloatArray, sides: Int, c: Int, k: Float, a0: Float = 0f, a1: Float = 2 * PI.toFloat(), sq: Float = 2f) { val n = r.size / 5; val pos = FloatArray((sides + 1) * n * 6)
        for (i in 0 until n) for (j in 0..sides) { val a = a0 + (a1 - a0) * j / sides; val e = 2f / sq; val ca = cos(a); val sa = sin(a); val x = (if (ca < 0) -1 else 1) * Math.pow(abs(ca).toDouble(), e.toDouble()).toFloat(); val y = (if (sa < 0) -1 else 1) * Math.pow(abs(sa).toDouble(), e.toDouble()).toFloat()
            val o = i * 5; val p = max(0, i - 1) * 5; val q = min(n - 1, i + 1) * 5; val dz = (r[q] - r[p]).let { if (abs(it) < 1e-4f) 1e-4f else it }
            // leaning outwards as the rings grow, sideways as they shift
            val w = (((r[q + 3] + r[q + 4]) - (r[p + 3] + r[p + 4])) / 2 + (r[q + 1] - r[p + 1]) * ca + (r[q + 2] - r[p + 2]) * sa) / dz; val hx = ca / max(r[o + 3], .004f); val hy = sa / max(r[o + 4], .004f); val h = sqrt(hx * hx + hy * hy); val l = sqrt(1 + w * w)
            val s = (i * (sides + 1) + j) * 6; pos[s] = r[o + 1] + x * r[o + 3]; pos[s + 1] = r[o + 2] + y * r[o + 4]; pos[s + 2] = r[o]; val up = if (dz > 0) 1f else -1f; pos[s + 3] = hx / h / l; pos[s + 4] = hy / h / l; pos[s + 5] = -w / l * up * up }
        fun p(i: Int, j: Int) { val s = (i * (sides + 1) + j) * 6; v(pos[s], pos[s + 1], pos[s + 2], pos[s + 3], pos[s + 4], pos[s + 5], c, (a0 + (a1 - a0) * j / sides) / 6.2832f, pos[s + 2], k) }
        for (i in 0 until n - 1) for (j in 0 until sides) { p(i, j); p(i, j + 1); p(i + 1, j + 1); p(i, j); p(i + 1, j + 1); p(i + 1, j) } }

    /** Hair laid over the head from the crown down to [low], which is told for every angle; [thick] by angle and height. */
    private fun SMesh.hair(c: Int, k: Float, sides: Int, rows: Int, low: (Float) -> Float, thick: (Float, Float) -> Float) { val at = FloatArray(3); val pos = FloatArray((sides + 1) * (rows + 1) * 6); val top = 1.776f
        for (i in 0..rows) for (j in 0..sides) { val a = 2 * PI.toFloat() * j / sides; val t = i / rows.toFloat(); val lo = low(a); val z = if (lo > 1.62f) top - (top - lo) * t * t * (1.6f - .6f * t) else { val m = 1.70f; if (t < .4f) top - (top - m) * (t / .4f) * (t / .4f) else m - (m - lo) * ((t - .4f) / .6f) }
            head(z, at); val g = thick(a, z) * (if (i == rows) .35f else 1f); val o = (i * (sides + 1) + j) * 6; pos[o] = cos(a) * (at[1] + g); pos[o + 1] = at[0] + sin(a) * (at[2] + g); pos[o + 2] = z + g * .8f * (1 - t) }
        for (i in 0..rows) for (j in 0..sides) { fun q(a: Int, b: Int, e: Int) = pos[(a.coerceIn(0, rows) * (sides + 1) + (b + sides) % sides) * 6 + e]
            val ux = q(i, j + 1, 0) - q(i, j - 1, 0); val uy = q(i, j + 1, 1) - q(i, j - 1, 1); val uz = q(i, j + 1, 2) - q(i, j - 1, 2); val wx = q(i + 1, j, 0) - q(i - 1, j, 0); val wy = q(i + 1, j, 1) - q(i - 1, j, 1); val wz = q(i + 1, j, 2) - q(i - 1, j, 2)
            var nx = wy * uz - wz * uy; var ny = wz * ux - wx * uz; var nz = wx * uy - wy * ux; val l = sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-7f) { nx = 0f; ny = 0f; nz = 1f } else { nx /= l; ny /= l; nz /= l }; val o = (i * (sides + 1) + j) * 6; pos[o + 3] = nx; pos[o + 4] = ny; pos[o + 5] = nz }
        fun p(i: Int, j: Int) { val o = (i * (sides + 1) + j) * 6; v(pos[o], pos[o + 1], pos[o + 2], pos[o + 3], pos[o + 4], pos[o + 5], c, j * 6f / sides, pos[o + 2], k) }
        for (i in 0 until rows) for (j in 0 until sides) { p(i, j); p(i + 1, j + 1); p(i + 1, j); if (i > 0) { p(i, j); p(i, j + 1); p(i + 1, j + 1) } } }

    /** Low hair at the brow, ears and nape: [front] .. [back], the ears at [ear]. */
    private fun line(front: Float, ear: Float, back: Float): (Float) -> Float = { a -> val f = sin(a); if (f > 0) { val t = f * f; ear + (front - ear) * min(1f, t * 1.7f) } else { val t = f * f; ear + (back - ear) * t } }
    private fun lumps(a: Float, z: Float, n: Float) = .5f + .5f * sin(a * n + 9f * z) * sin(z * n * 11f + a * 3f)

    /** Person [i]; [near] in full, else plainer for those further off. */
    fun make(i: Int, near: Boolean): SMesh = SMesh(1 shl 12).apply {
        val w = woman(i); val skin = SKIN[i]; val hair = HAIR[i]; val kid = i == 7; val s = if (near) 16 else 8; val s2 = if (near) 10 else 6
        val hip = if (w) .162f else .152f; val sho = if (w) .178f else if (i == 8 || i == 12) .222f else .212f; val waist = if (w) .122f else if (i == 2) .172f else .146f; val belly = if (i == 2) .150f else if (w) .098f else .108f
        val skirt = i == 4; val coat = i == 5 || i == 11; val suit = i == 1 || i == 10; val hood = i == 8 || i == 13; val vest = i == 12; val short = i == 0 || i == 3 || i == 7 || i == 9
        // legs in trousers or bare, and what is on the feet
        for (e in intArrayOf(-1, 1)) { part = if (e < 0) 1 else 2; val x = e * .086f; val c = if (skirt) skin else 0xFFFFFF; val k = if (skirt) K.SKIN else K.TINT2; val f = if (w) .92f else 1f; val wide = if (skirt || i == 9) .80f else 1f
            loft(floatArrayOf(.085f, x, -.004f, .047f * wide * f, .053f * wide * f, .16f, x, -.006f, .050f * wide * f, .057f * wide * f, .30f, x, -.014f, .057f * f, .064f * f, .42f, x, -.004f, .057f * f, .061f * f, .49f, x, .004f, .061f * f, .066f * f, .62f, x, .003f, .070f * f, .077f * f, .78f, x * .98f, 0f, .080f * f, .092f * f, .90f, x * .94f, -.002f, .086f * f, .102f * f, .955f, x * .9f, -.002f, .078f * f, .104f * f), s2, c, k)
            val sh = SHOES[i]; loft(floatArrayOf(0f, x, .040f, .042f, .128f, .024f, x, .040f, .045f, .133f), s2, if (i == 1 || i == 10 || i == 2) 0x14110F else 0xF1EFEA, K.FLAT, sq = 2.6f); loft(floatArrayOf(.022f, x, .038f, .043f, .127f, .050f, x, .030f, .042f, .108f, .078f, x, .010f, .042f, .076f, .115f, x, -.006f, .045f, .054f), s2, sh, K.LEATHER, sq = 2.3f)
            if (near && !suit) for (g in 0 until 3) box(x, .075f - g * .026f, .034f, .006f, .064f + g * .012f, .069f + g * .012f, if (sh and 0xff > 0x90) 0xB9B5AE else 0xE6E2DA) }
        part = 0
        if (!skirt && !coat) loft(floatArrayOf(.86f, 0f, -.004f, hip * .86f, .098f, .93f, 0f, -.006f, hip, .116f, 1.0f, 0f, -.002f, hip * .97f, .110f), s, 0xFFFFFF, K.TINT2, sq = 2.3f)
        // the trunk: hem, waist, chest, the slope of the shoulders, the neck's opening
        val hem = if (coat) .52f else if (skirt) .98f else if (suit) .82f else if (hood) .90f else .935f; val bust = if (w) .128f else .122f
        val body = floatArrayOf(hem, 0f, -.002f, if (coat) hip * 1.32f else if (suit) hip * 1.17f else hip * 1.06f, if (coat) .165f else if (suit) .134f else .1235f, max(hem + .02f, 1.0f), 0f, -.002f, if (coat || suit) hip * 1.09f else max(hip * 1.02f, waist * 1.03f), max(.116f, belly), 1.10f, 0f, .002f, waist * 1.02f, belly, 1.19f, 0f, .006f, (waist + sho * .90f) / 2, (belly + bust) / 2 + .002f, 1.28f, 0f, if (w) .016f else .008f, sho * .90f, bust, 1.35f, 0f, .002f, sho * .97f, .110f, 1.392f, 0f, -.004f, sho * .93f, .088f, 1.420f, 0f, -.006f, sho * .66f, .074f, 1.438f, 0f, -.005f, sho * .46f, .068f, 1.452f, 0f, -.004f, .072f, .064f)
        loft(body, s, 0xFFFFFF, K.TINT, sq = 2.35f)
        fun front(z0: Float, z1: Float, half: Float, c: Int, k: Float, out: Float) { val l = ArrayList<Float>(); for (q in 0..6) { val z = z0 + (z1 - z0) * q / 6; var o = 0; while (o < body.size - 10 && body[o + 5] < z) o += 5; val t = ((z - body[o]) / (body[o + 5] - body[o])).coerceIn(0f, 1f); l += z; for (g in 1..4) l += body[o + g] + (body[o + 5 + g] - body[o + g]) * t + (if (g > 2) out else 0f) }; loft(l.toFloatArray(), 4, c, k, PI.toFloat() / 2 - half, PI.toFloat() / 2 + half, 2.35f) }
        if (suit) { front(1.08f, 1.45f, .24f, 0xF2F1ED, K.CLOTH, .003f); if (i == 1) { front(1.06f, 1.42f, .055f, 0x7A2430, K.CLOTH, .008f) }; if (near) for (e in intArrayOf(-1, 1)) { quad(e * .030f, .133f, 1.10f, e * .055f, .128f, 1.10f, e * .098f, .098f, 1.37f, e * .052f, .102f, 1.43f, 0xFFFFFF, K.TINT); ball(.012f, .128f, 1.04f - (e + 1) * .05f, .008f, .005f, .008f, 0x1A1614, K.FLAT, 6, 3) }; box(.105f, .104f, .05f, .012f, 1.265f, 1.28f, 0xF2F1ED) }
        else if (i == 2) { front(.94f, 1.44f, .30f, 0xDAD3C4, K.CLOTH, .003f) } else if (i == 12) { for (z in floatArrayOf(1.06f, 1.22f)) loft(body.let { b -> fun at(q: Float): FloatArray { var o = 0; while (o < b.size - 10 && b[o + 5] < q) o += 5; val t = (q - b[o]) / (b[o + 5] - b[o]); return FloatArray(5) { g -> if (g == 0) q else b[o + g] + (b[o + 5 + g] - b[o + g]) * t + (if (g > 2) .004f else 0f) } }; at(z) + at(z + .045f) }, s, 0xE9EDF0, K.PANEL, sq = 2.35f) }
        else if (hood) { loft(floatArrayOf(1.40f, 0f, -.03f, .115f, .088f, 1.45f, 0f, -.052f, .108f, .092f, 1.50f, 0f, -.066f, .082f, .062f, 1.53f, 0f, -.07f, .05f, .03f), s, 0xFFFFFF, K.TINT); if (near) { for (e in intArrayOf(-1, 1)) limb(e * .035f, .098f, 1.24f, e * .04f, .072f, 1.43f, .004f, .004f, .004f, .004f, 4, 0xEDEBE6, K.FLAT); front(1.0f, 1.12f, .62f, 0xFFFFFF, K.TINT, .010f) } }
        else if (coat) { front(.54f, 1.44f, .05f, 0xDDDDDD, K.TINT, .006f); if (near) for (g in 0 until 5) ball(.018f, .150f - g * .006f, .78f + g * .13f, .010f, .006f, .010f, 0x2A2320, K.FLAT, 6, 3); if (i == 11) loft(floatArrayOf(1.075f, 0f, .002f, waist * 1.08f, belly + .010f, 1.115f, 0f, .002f, waist * 1.08f, belly + .010f), s, 0x2A2320, K.LEATHER, sq = 2.35f) }
        if (skirt) loft(floatArrayOf(.50f, 0f, 0f, .235f, .190f, .62f, 0f, 0f, .222f, .176f, .80f, 0f, 0f, .190f, .146f, .95f, 0f, 0f, hip * 1.03f, .118f, 1.06f, 0f, .002f, waist * 1.05f, .100f), s, 0xFFFFFF, K.TINT)
        if (!skirt && !coat && !suit) loft(floatArrayOf(hem - .002f, 0f, -.002f, hip * 1.055f, .1235f, hem + .018f, 0f, -.002f, hip * 1.055f, .1235f), s, 0xE4E4E4, K.TINT, sq = 2.35f)
        loft(floatArrayOf(1.440f, 0f, -.002f, .074f, .066f, 1.466f, 0f, -.002f, .064f, .062f), s, if (suit || i == 2) 0xF2F1ED else 0xDADADA, if (suit || i == 2) K.CLOTH else K.TINT)
        // arms: the shoulder's round, sleeve, elbow, wrist, a hand with its fingers
        for (e in intArrayOf(-1, 1)) { part = if (e < 0) 3 else 4; val x = e * (sho + .004f); val f = if (w) .86f else 1f; fun ax(z: Float) = x + e * (1.37f - z) * .055f
            fun ring(z: Float, a: Float, b: Float, dy: Float = 0f) = floatArrayOf(z, ax(z), dy, a * f, b * f)
            fun cap(z: Float, a: Float, b: Float, i: Float) = floatArrayOf(z, x - e * i, -.002f, a * f, b * f)
            if (short) { loft(ring(1.150f, .056f, .060f) + ring(1.24f, .053f, .058f) + ring(1.31f, .053f, .060f) + cap(1.350f, .050f, .058f, .010f) + cap(1.385f, .040f, .048f, .026f) + cap(1.405f, .022f, .030f, .042f) + cap(1.411f, .003f, .004f, .052f), s2, 0xFFFFFF, K.TINT); loft(ring(.865f, .024f, .030f, .006f) + ring(.93f, .030f, .034f, .004f) + ring(1.04f, .038f, .042f) + ring(1.10f, .037f, .040f) + ring(1.20f, .044f, .048f), s2, skin, K.SKIN) }
            else { loft(ring(.872f, .036f, .040f, .005f) + ring(.93f, .036f, .041f, .004f) + ring(1.04f, .042f, .047f) + ring(1.10f, .043f, .047f) + ring(1.20f, .050f, .055f) + ring(1.31f, .053f, .060f) + cap(1.350f, .050f, .058f, .010f) + cap(1.385f, .040f, .048f, .026f) + cap(1.405f, .022f, .030f, .042f) + cap(1.411f, .003f, .004f, .052f), s2, 0xFFFFFF, if (vest) K.TINT2 else K.TINT); if (suit) loft(ring(.858f, .031f, .036f, .005f) + ring(.875f, .031f, .036f, .005f), s2, 0xF2F1ED, K.CLOTH) }
            loft(ring(.765f, .013f, .036f, .012f) + ring(.79f, .016f, .042f, .012f) + ring(.83f, .018f, .040f, .010f) + ring(.862f, .022f, .029f, .006f) + ring(.885f, .023f, .028f, .005f), s2, skin, K.SKIN)
            if (near) { for (g in 0 until 4) limb(ax(.70f) - e * .006f, .040f - g * .0185f, .700f + abs(g - 1.4f) * .010f, ax(.77f), .040f - g * .0185f, .775f, .0068f, .0072f, .0082f, .0088f, 5, skin, K.SKIN); limb(ax(.75f) - e * .012f, .058f, .752f, ax(.81f) - e * .004f, .040f, .815f, .0078f, .0080f, .0100f, .0110f, 5, skin, K.SKIN) } }
        part = 0
        // neck and head
        loft(floatArrayOf(1.42f, 0f, -.006f, .058f, .060f, 1.46f, 0f, -.004f, .049f, .052f, 1.50f, 0f, .000f, .047f, .051f, 1.56f, 0f, .002f, .052f, .062f).let { if (w) FloatArray(it.size) { q -> if (q % 5 > 2) it[q] * .90f else it[q] } else it }, s2, skin, K.SKIN)
        loft(FloatArray(HEAD.size / 4 * 5) { val r = it / 5 * 4; when (it % 5) { 0 -> HEAD[r]; 1 -> 0f; 2 -> HEAD[r + 1]; 3 -> HEAD[r + 2] * (if (w && r < 16) .93f else 1f); else -> HEAD[r + 3] } }, s, skin, K.SKIN, sq = 2.12f)
        if (near) { // nose, eyes under their lids, brows, lips, ears
            val nr = if (w) .86f else 1f; quad(-.0065f * nr, .098f, 1.655f, .0065f * nr, .098f, 1.655f, .0125f * nr, .121f, 1.606f, -.0125f * nr, .121f, 1.606f, skin, K.SKIN); for (e in intArrayOf(-1, 1)) quad(e * .0065f * nr, .098f, 1.655f, e * .015f, .088f, 1.650f, e * .019f * nr, .094f, 1.602f, e * .0125f * nr, .121f, 1.606f, StreetWorld.shade(skin, .95f), K.SKIN); ball(0f, .111f, 1.606f, .0165f * nr, .0125f, .0095f, skin, K.SKIN, 8, 5)
            for (e in intArrayOf(-1, 1)) { val x = e * .0315f; ball(x, .0835f, 1.6440f, .0150f, .0120f, .0098f, 0xF4F1EC, K.FLAT, 10, 6); ball(x, .0905f, 1.6440f, .0068f, .0054f, .0068f, intArrayOf(0x4A2E1A, 0x2E1D12, 0x5C6E78, 0x4E6B3E)[i % 4], K.FLAT, 8, 5); ball(x, .0935f, 1.6440f, .0033f, .0029f, .0033f, 0x0A0807, K.FLAT, 6, 4); ball(x + .002f, .0958f, 1.6466f, .0012f, .0008f, .0012f, 0xFFFFFF, K.GLOW, 4, 3)
                ball(x, .0822f, 1.6482f, .0172f, .0146f, .0102f, StreetWorld.shade(skin, .90f), K.SKIN, 10, 4, .62f); ball(x, .0822f, 1.6400f, .0165f, .0128f, .0092f, skin, K.SKIN, 10, 3); if (w) box(x, .0962f, .031f, .0025f, 1.6512f, 1.6532f, 0x120C0A)
                quad(e * .013f, .0985f, 1.6665f, e * .032f, .0960f, 1.6715f, e * .032f, .0962f, 1.6715f + (if (w) .0042f else .0072f), e * .012f, .0990f, 1.6665f + (if (w) .0042f else .0075f), hair, K.HAIR); quad(e * .032f, .0960f, 1.6715f, e * .049f, .0830f, 1.6660f, e * .049f, .0832f, 1.6680f, e * .032f, .0962f, 1.6715f + (if (w) .0042f else .0072f), hair, K.HAIR)
                ball(e * .0815f, -.002f, 1.632f, .0070f, .0175f, .0275f, skin, K.SKIN, 7, 5); ball(e * .0855f, .000f, 1.634f, .0050f, .0110f, .0185f, StreetWorld.shade(skin, .80f), K.SKIN, 6, 4) }
            val lip = if (w) 0xB5534C else StreetWorld.shade(skin, .80f); ball(0f, .0905f, 1.5760f, .0230f, .0110f, .0048f, lip, K.SKIN, 9, 4); ball(0f, .0895f, 1.5680f, .0205f, .0115f, .0056f, lip, K.SKIN, 9, 4); box(0f, .1005f, .034f, .0016f, 1.5712f, 1.5722f, StreetWorld.shade(lip, .5f)) }
        else { ball(0f, .104f, 1.612f, .013f, .016f, .018f, skin, K.SKIN, 5, 3); for (e in intArrayOf(-1, 1)) { ball(e * .0315f, .088f, 1.644f, .014f, .009f, .007f, 0x3A2A22, K.FLAT, 5, 3); ball(e * .083f, 0f, 1.632f, .008f, .017f, .027f, skin, K.SKIN, 5, 3) }; box(0f, .096f, .036f, .006f, 1.570f, 1.577f, if (w) 0xB5534C else StreetWorld.shade(skin, .7f)) }
        // hair
        val hs = if (near) 26 else 12; val hr = if (near) 12 else 6
        when (i) {
            5 -> { hair(0xFFFFFF, K.TINT2, hs, hr, { a -> val f = sin(a); if (f > .2f) 1.712f + .010f * f else 1.50f + .10f * max(0f, f + .2f) }, { _, _ -> .013f }); loft(floatArrayOf(1.36f, 0f, -.012f, .150f, .122f, 1.42f, 0f, -.010f, .122f, .108f, 1.47f, 0f, -.004f, .090f, .098f, 1.515f, 0f, .004f, .078f, .094f, 1.545f, 0f, .006f, .080f, .090f), s, 0xFFFFFF, K.TINT2) }
            2 -> { hair(hair, K.HAIR, hs, hr, line(1.725f, 1.655f, 1.56f)) { _, z -> if (z > 1.70f) .004f else .010f }; loft(floatArrayOf(1.695f, 0f, .000f, .096f, .114f, 1.72f, 0f, .000f, .100f, .118f, 1.755f, 0f, -.004f, .088f, .106f, 1.785f, 0f, -.006f, .050f, .064f, 1.792f, 0f, -.006f, .003f, .003f), s, 0x5A5650, K.CLOTH); quad(-.062f, .096f, 1.703f, .062f, .096f, 1.703f, .044f, .158f, 1.694f, -.044f, .158f, 1.694f, 0x4A4640, K.CLOTH) }
            3 -> hair(hair, K.HAIR, hs, hr + 3, line(1.722f, 1.44f, 1.27f)) { a, z -> .013f + .010f * lumps(a, z, 5f) + (if (z < 1.56f) .014f + (if (sin(a) < 0) .012f else 0f) else 0f) }
            4 -> { hair(hair, K.HAIR, hs, hr, line(1.728f, 1.640f, 1.545f)) { a, z -> .009f + .003f * lumps(a, z, 9f) }; ball(0f, -.112f, 1.715f, .034f, .030f, .034f, hair, K.HAIR, 9, 6); loft(floatArrayOf(1.36f, 0f, -.150f, .006f, .006f, 1.42f, 0f, -.158f, .024f, .022f, 1.55f, 0f, -.162f, .034f, .030f, 1.66f, 0f, -.150f, .031f, .028f, 1.71f, 0f, -.128f, .022f, .022f), s2, hair, K.HAIR) }
            6 -> hair(hair, K.HAIR, hs, hr, line(1.700f, 1.555f, 1.500f)) { a, z -> .016f + .008f * lumps(a, z, 6f) }
            9 -> { hair(hair, K.HAIR, hs, hr, line(1.730f, 1.645f, 1.56f)) { _, _ -> .008f }; ball(0f, -.098f, 1.752f, .040f, .038f, .034f, hair, K.HAIR, 10, 6) }
            11 -> hair(hair, K.HAIR, hs, hr + 2, line(1.706f, 1.470f, 1.445f)) { a, z -> .014f + .005f * lumps(a, z, 4f) + (if (z < 1.60f) .012f else 0f) }
            8, 12 -> { hair(hair, K.HAIR, hs, hr, line(1.722f, 1.650f, 1.555f)) { a, z -> if (z > 1.69f) .016f else .006f }; if (i == 12) { loft(floatArrayOf(1.700f, 0f, -.002f, .095f, .112f, 1.745f, 0f, -.006f, .093f, .110f, 1.785f, 0f, -.008f, .058f, .070f, 1.795f, 0f, -.008f, .004f, .004f), s, 0xFFFFFF, K.TINT); quad(-.060f, .098f, 1.706f, .060f, .098f, 1.706f, .048f, .180f, 1.694f, -.048f, .180f, 1.694f, 0xFFFFFF, K.TINT) } }
            13 -> { hair(hair, K.HAIR, hs + 6, hr + 2, line(1.708f, 1.640f, 1.535f)) { a, z -> .018f + .020f * lumps(a, z, 11f) }; for (e in intArrayOf(-1, 1)) ball(e * .092f, 0f, 1.635f, .018f, .030f, .036f, 0x20242A, K.PANEL, 10, 6); for (q in 0 until 10) { val a = PI.toFloat() * q / 10; val b = PI.toFloat() * (q + 1) / 10; limb(cos(a) * .102f, -.01f, 1.66f + sin(a) * .160f, cos(b) * .102f, -.01f, 1.66f + sin(b) * .160f, .006f, .010f, .006f, .010f, 5, 0x20242A, K.PANEL) } }
            10 -> hair(hair, K.HAIR, hs, hr, line(1.728f, 1.640f, 1.550f)) { a, z -> if (z > 1.70f) .017f + .008f * cos(a) else .007f }
            else -> hair(hair, K.HAIR, hs, hr, line(1.716f, 1.642f, 1.545f)) { a, z -> (if (z > 1.69f) .015f else .008f) + .006f * lumps(a, z, 7f) } }
        // a beard or a moustache
        if (i == 1 || i == 8 || i == 10) { val g = if (i == 10) .0025f else .007f; loft(floatArrayOf(1.507f, 0f, .046f, .026f + g, .028f + g, 1.522f, 0f, .034f, .044f + g, .050f + g, 1.545f, 0f, .018f, .061f + g, .072f + g, 1.566f, 0f, .012f, .067f + g, .083f + g * .4f), if (near) 12 else 6, hair, K.HAIR, .15f, PI.toFloat() - .15f, 2.12f); for (e in intArrayOf(-1, 1)) limb(e * .066f, .040f, 1.545f, e * .080f, .022f, 1.655f, .010f, .020f, .005f, .012f, 5, hair, K.HAIR) }
        if (i == 1 || i == 2 || i == 8) { ball(0f, .0985f, 1.5885f, .026f, .010f, .0065f, hair, K.HAIR, 9, 4) }
        if (near && (i == 10 || i == 11)) for (e in intArrayOf(-1, 1)) { val x = e * .032f; for (q in 0 until 10) { val a = 2 * PI.toFloat() * q / 10; val b = 2 * PI.toFloat() * (q + 1) / 10; limb(x + cos(a) * .021f, .107f, 1.643f + sin(a) * .017f, x + cos(b) * .021f, .107f, 1.643f + sin(b) * .017f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL) }; limb(e * .053f, .105f, 1.648f, e * .083f, .004f, 1.648f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL); limb(0f, .110f, 1.647f, e * .012f, .108f, 1.647f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL) }
        // what they carry
        when (i) {
            0, 13 -> { val c = if (i == 0) 0x2F4B6E else 0x33373C; loft(floatArrayOf(1.02f, 0f, -.172f, .120f, .062f, 1.05f, 0f, -.176f, .138f, .074f, 1.24f, 0f, -.178f, .140f, .078f, 1.36f, 0f, -.166f, .126f, .062f, 1.405f, 0f, -.150f, .086f, .030f, 1.412f, 0f, -.146f, .004f, .004f), if (near) 14 else 8, c, K.CLOTH, sq = 3.2f); loft(floatArrayOf(1.05f, 0f, -.236f, .092f, .030f, 1.20f, 0f, -.240f, .096f, .034f, 1.235f, 0f, -.232f, .088f, .020f), if (near) 10 else 6, StreetWorld.shade(c, .82f), K.CLOTH, sq = 3.2f)
                for (e in intArrayOf(-1, 1)) { val x = e * .105f; quad(x - .018f, .112f, 1.10f, x + .018f, .108f, 1.10f, x + .018f, .112f, 1.30f, x - .018f, .118f, 1.30f, StreetWorld.shade(c, .7f), K.CLOTH); quad(x - .018f, .118f, 1.30f, x + .018f, .112f, 1.30f, x + .016f, .040f, 1.425f, x - .018f, .040f, 1.432f, StreetWorld.shade(c, .7f), K.CLOTH); quad(x - .018f, .040f, 1.432f, x + .016f, .040f, 1.425f, x + .016f, -.12f, 1.37f, x - .018f, -.12f, 1.38f, StreetWorld.shade(c, .7f), K.CLOTH) } }
            3, 6, 11 -> { val c = intArrayOf(0x7A3E2A, 0x23262C, 0xB48A5A)[i / 4]; val x = sho + .085f; loft(floatArrayOf(.82f, x, -.01f, .040f, .115f, .84f, x, -.01f, .046f, .124f, .99f, x, -.01f, .036f, .108f, 1.01f, x, -.01f, .006f, .100f), if (near) 12 else 6, c, K.LEATHER, sq = 3f); for (e in intArrayOf(-1, 1)) quad(x - .006f, -.01f + e * .085f, 1.0f, x + .006f, -.01f + e * .085f, 1.0f, .100f, e * .012f, 1.438f, .086f, e * .012f, 1.442f, StreetWorld.shade(c, .8f), K.LEATHER) } }
    }
}
