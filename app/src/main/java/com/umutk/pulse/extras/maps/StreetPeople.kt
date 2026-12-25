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
    private val SKIN = intArrayOf(0xCF9C7A, 0xB87D58, 0xC4906C, 0xDDAE8E, 0xC9946F, 0xD6A584, 0xBE8762, 0xDCAE90, 0xBF8862, 0xD1A07E, 0xCA9672, 0xDFB396, 0xA66E4A, 0xC5906B)
    private val HAIR = intArrayOf(0x2A1C14, 0x35261C, 0x9A9692, 0x5B3A22, 0x1D1512, 0x9C6A3A, 0x33211A, 0x4A2E1C, 0x17120F, 0x8A5A30, 0x3B3633, 0xB98A4E, 0x120E0C, 0x33221A)
    private val SHOES = intArrayOf(0xE9E7E2, 0x1C1917, 0x4A3222, 0x8A5A3C, 0xB03A3A, 0x2A2422, 0xF0EEE9, 0xD9483B, 0xF2F2F0, 0xE77FA0, 0x2B1C14, 0x1A1A1C, 0x22262B, 0xF4F4F2)
    /** Heights up the head with its middle and half widths there: chin to crown. */
    private val HEAD = floatArrayOf(1.512f, .046f, .024f, .024f, 1.522f, .036f, .042f, .046f, 1.545f, .020f, .059f, .070f, 1.580f, .009f, .069f, .088f, 1.620f, .004f, .0765f, .0955f, 1.660f, .000f, .081f, .1005f, 1.700f, -.005f, .0805f, .1005f, 1.735f, -.009f, .070f, .088f, 1.760f, -.011f, .046f, .060f, 1.774f, -.012f, .004f, .005f)

    private fun head(z: Float, out: FloatArray) { val n = HEAD.size / 4; if (z <= HEAD[8]) { out[0] = .012f; out[1] = .062f; out[2] = .078f; if (z > HEAD[0]) { out[0] = HEAD[9]; out[1] = HEAD[10]; out[2] = HEAD[11] }; return }
        for (i in 0 until n - 1) { val a = HEAD[i * 4]; val b = HEAD[i * 4 + 4]; if (z <= b) { val t = (z - a) / (b - a); for (k in 0..2) out[k] = HEAD[i * 4 + 1 + k] + (HEAD[i * 4 + 5 + k] - HEAD[i * 4 + 1 + k]) * t; return } }; for (k in 0..2) out[k] = HEAD[(n - 1) * 4 + 1 + k] }

    /** How finely the one being made is drawn: 0 far off, 1 near, 2 right before one; and who it is, so that no two shirts crease alike. */
    private var level = 0; private var who = 0
    private fun soft(x: Float, y: Float, s: Int): Float { val fx = kotlin.math.floor(x); val fy = kotlin.math.floor(y); val a = x - fx; val b = y - fy; val u = a * a * (3 - 2 * a); val v = b * b * (3 - 2 * b); fun h(i: Int, j: Int) = StreetShapes.rnd(fx.toInt() + i + 40, (fy.toInt() + j) * 57 + s)
            return (h(0, 0) * (1 - u) + h(1, 0) * u) * (1 - v) + (h(0, 1) * (1 - u) + h(1, 1) * u) * v }
    private fun bell(x: Float, m: Float, w: Float) = kotlin.math.exp(-((x - m) / w) * ((x - m) / w))
    /** How far cloth stands off there: it hangs in long soft folds, gathers at the waist, the elbows and knees, and lies in rings on the shoes. [p] is the limb, [a] the angle. */
    private fun fold(p: Int, a: Float, z: Float): Float { val s = who * 13 + p * 5; val c = cos(a); val q = sin(a); fun ridge(x: Float, y: Float, k: Int): Float { val v = 1 - abs(2 * soft(x, y, s + k) - 1); return v * v - .33f }
        return if (p == 0) .0052f * ridge(c * 3.1f + z * 2.2f, z * 3.2f + q * 1.4f, 1) * bell(z, 1.12f, .22f) + .0050f * ridge(c * 1.6f - z * 3f, z * 17f + c * 2.4f + q, 2) * bell(z, 1.03f, .075f) + (if (z < .9f) .010f * ridge(a * 1.9f, z * 1.1f, 3) * (.92f - z).coerceIn(0f, .3f) / .3f else 0f)
        else if (p < 3) .0042f * ridge(c * 2.2f + q * 1.3f, z * 4.2f, 1) + .0052f * ridge(c * 1.3f, z * 21f + c * 1.9f, 2) * bell(z, .50f, .07f) + .0075f * ridge(c * 1.1f + q, z * 27f + q * 1.6f, 3) * bell(z, .13f, .055f) + .0055f * ridge(c * 1.5f + 3f, z * 15f + c * 3f, 4) * bell(z, .87f, .06f)
        else .0032f * ridge(c * 1.8f + q, z * 7f, 1) + .0055f * ridge(c * 1.2f + q, z * 24f + c * 2f, 2) * bell(z, 1.10f, .065f) + .0045f * ridge(c + q, z * 26f, 3) * bell(z, .92f, .035f) + .0035f * ridge(c * 1.4f, z * 18f + c * 2f, 4) * bell(z, 1.32f, .04f) }
    /** The rings with more of them in between, on a smooth line from each to the next. */
    private fun finer(r: FloatArray, step: Float): FloatArray { val n = r.size / 5; val o = ArrayList<Float>(); for (i in 0 until n - 1) { val h = r[i * 5 + 5] - r[i * 5]; val k = kotlin.math.ceil(abs(h) / step).toInt().coerceIn(1, 40)
            for (j in 0 until k) { val t = j / k.toFloat(); o += r[i * 5] + h * t; for (e in 1..4) { val p = r[i * 5 + e]; val q = r[i * 5 + 5 + e]; if (abs(h) < 1e-4f) { o += p + (q - p) * t; continue }; val d = (q - p) / h; fun g(u: Float, v: Float) = if (u * v <= 0) 0f else 2 * u * v / (u + v)
                fun sl(x: Int): Float { val hh = r[x * 5 + 5] - r[x * 5]; return if (abs(hh) < 1e-4f) 0f else (r[x * 5 + 5 + e] - r[x * 5 + e]) / hh }; val m1 = if (i == 0) d else g(sl(i - 1), d); val m2 = if (i + 2 >= n) d else g(d, sl(i + 1)); val t2 = t * t; val t3 = t2 * t
                o += (2 * t3 - 3 * t2 + 1) * p + (t3 - 2 * t2 + t) * h * m1 + (3 * t2 - 2 * t3) * q + (t3 - t2) * h * m2 } } }; for (e in 0..4) o += r[(n - 1) * 5 + e]; return o.toFloatArray() }
    private fun pw(c: Float, e: Float) = (if (c < 0) -1 else 1) * Math.pow(abs(c).toDouble(), e.toDouble()).toFloat()

    /** A skin over rings of (height, middle x, middle y, half width, half depth), from the angle [a0] to [a1] (a quarter turn is the front). [sq] above 2 makes the rings squarer; [out] is how far off the cloth under it lies, [crease] how deep its folds are. */
    private fun SMesh.loft(r0: FloatArray, sides: Int, c: Int, k: Float, a0: Float = 0f, a1: Float = 2 * PI.toFloat(), sq: Float = 2f, crease: Float = 1f) { val cloth = (k == K.TINT || k == K.TINT2 || k == K.CLOTH) && crease > 0f; val r = if (level == 0) r0 else finer(r0, if (cloth) (if (level > 1) .017f else .034f) else (if (level > 1) .022f else .045f)); val n = r.size / 5; val full = a1 - a0 > 6.28f; val e = 2f / sq; var mx = 0f; for (i in 0 until n) mx += r[i * 5 + 1] / n
        val g = StreetHead(this, 0, false, 0, 0); val p = part; g.net(sides, n - 1, k, full, { _, _ -> c }, { a, _ -> (a0 + (a1 - a0) * a / sides) / 6.2832f }, mx, r[2]) { a, i, t -> val an = a0 + (a1 - a0) * (if (full) a % sides else a) / sides; val o = i * 5; val f = if (cloth && level > 0) fold(p, an, r[o]) * crease * min(1f, min(r[o + 3], r[o + 4]) / .04f) * (if (p == 0) 1f - bell(r[o], 1.45f, .05f) else 1f) else 0f
            t[0] = r[o + 1] + pw(cos(an), e) * (r[o + 3] + f); t[1] = r[o + 2] + pw(sin(an), e) * (r[o + 4] + f); t[2] = r[o] } }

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

    /** Person [i]; [near] in full, else plainer for those further off; [close] with every lash and lock, for who stands before one. */
    fun make(i: Int, near: Boolean, close: Boolean = false): SMesh = synchronized(this) { level = if (close) 2 else if (near) 1 else 0; who = i; SMesh(1 shl 12).apply {
        val w = woman(i); val skin = SKIN[i]; val hair = HAIR[i]; val kid = i == 7; val s = if (close) 22 else if (near) 14 else 8; val s2 = if (close) 14 else if (near) 9 else 6
        val hip = if (w) .162f else .152f; val sho = if (w) .160f else if (i == 8 || i == 12) .200f else .188f; val waist = if (w) .122f else if (i == 2) .172f else .146f; val belly = if (i == 2) .150f else if (w) .098f else .108f
        val skirt = i == 4; val coat = i == 5 || i == 11; val suit = i == 1 || i == 10; val hood = i == 8 || i == 13; val vest = i == 12; val short = i == 0 || i == 3 || i == 7 || i == 9
        // legs in trousers or bare, and what is on the feet
        for (e in intArrayOf(-1, 1)) { part = if (e < 0) 1 else 2; val x = e * .086f; val c = if (skirt) skin else 0xFFFFFF; val k = if (skirt) K.SKIN else K.TINT2; val f = if (w) .92f else 1f; val wide = if (skirt || i == 9) .80f else 1f
            loft(floatArrayOf(.085f, x, -.004f, .047f * wide * f, .053f * wide * f, .16f, x, -.006f, .050f * wide * f, .057f * wide * f, .30f, x, -.014f, .057f * f, .064f * f, .42f, x, -.004f, .057f * f, .061f * f, .49f, x, .004f, .061f * f, .066f * f, .62f, x, .003f, .070f * f, .077f * f, .78f, x * .98f, 0f, .080f * f, .092f * f, .90f, x * .94f, -.002f, .086f * f, .102f * f, .955f, x * .9f, -.002f, .078f * f, .104f * f), s2, c, k)
            val sh = SHOES[i]; loft(floatArrayOf(0f, x, .040f, .042f, .128f, .024f, x, .040f, .045f, .133f), s2, if (i == 1 || i == 10 || i == 2) 0x14110F else 0xF1EFEA, K.FLAT, sq = 2.6f); loft(floatArrayOf(.022f, x, .038f, .043f, .127f, .050f, x, .030f, .042f, .108f, .078f, x, .010f, .042f, .076f, .115f, x, -.006f, .045f, .054f), s2, sh, K.LEATHER, sq = 2.3f)
            if (near && !suit) for (g in 0 until 3) box(x, .075f - g * .026f, .034f, .006f, .064f + g * .012f, .069f + g * .012f, if (sh and 0xff > 0x90) 0xB9B5AE else 0xE6E2DA) }
        part = 0
        if (!skirt && !coat) loft(floatArrayOf(.785f, 0f, -.002f, hip * .22f, .040f, .805f, 0f, -.002f, hip * .55f, .074f, .84f, 0f, -.004f, hip * .84f, .098f, .885f, 0f, -.005f, hip * .97f, .110f, .93f, 0f, -.006f, hip, .116f, 1.0f, 0f, -.002f, hip * .97f, .110f), s, 0xFFFFFF, K.TINT2, sq = 2.3f)
        // the trunk: hem, waist, chest, the slope of the shoulders, the neck's opening
        val hem = if (coat) .52f else if (skirt) .98f else if (suit) .82f else if (hood) .90f else .935f; val bust = if (w) .128f else .122f
        val body = floatArrayOf(hem, 0f, -.002f, if (coat) hip * 1.32f else if (suit) hip * 1.17f else if (hood) hip * 1.13f else hip * 1.07f, if (coat) .165f else if (suit) .134f else if (hood) .135f else .1255f, max(hem + .02f, 1.0f), 0f, -.002f, if (coat || suit) hip * 1.09f else max(hip * 1.02f, waist * 1.03f), max(.116f, belly), 1.10f, 0f, .002f, waist * 1.02f, belly, 1.19f, 0f, .006f, (waist + sho * .96f) / 2, (belly + bust) / 2 + .002f, 1.28f, 0f, if (w) .016f else .008f, sho * .96f, bust, 1.345f, 0f, .002f, sho * 1.00f, .112f, 1.380f, 0f, -.003f, sho * .93f, .100f, 1.403f, 0f, -.006f, sho * .78f, .090f, 1.422f, 0f, -.008f, sho * .60f, .081f, 1.438f, 0f, -.008f, sho * .46f, .073f, 1.452f, 0f, -.006f, .072f, .066f)
        loft(body, s, 0xFFFFFF, K.TINT, sq = 2.35f)
        /** Where the front (or the back) of what is worn lies, [x] from the middle at height [z]. */
        fun wornAt(x: Float, z: Float, back: Boolean = false): Float { var o = 0; while (o < body.size - 10 && body[o + 5] < z) o += 5; val t = ((z - body[o]) / (body[o + 5] - body[o])).coerceIn(0f, 1f); fun g(e: Int) = body[o + e] + (body[o + 5 + e] - body[o + e]) * t
            val u = min(.98f, abs(x) / g(3)); val an = kotlin.math.acos(Math.pow(u.toDouble(), 2.35 / 2).toFloat()).let { if (x < 0) PI.toFloat() - it else it }; val f = if (level > 0) fold(0, if (back) 2 * PI.toFloat() - an else an, z) else 0f
            return g(2) + (if (back) -1 else 1) * (g(4) + f) * Math.pow(1 - Math.pow(u.toDouble(), 2.35), 1 / 2.35).toFloat() }
        fun button(x: Float, z: Float, c: Int, q: Float = .0075f) = ball(x, wornAt(x, z) + .003f, z, q, .0035f, q, c, K.PANEL, 8, 3)
        /** A band that lies on the clothes from the front over the shoulder to the back. */
        fun strap(x: Float, half: Float, z0: Float, z1: Float, c: Int, k: Float) { val top = 1.36f + .075f * (1 - abs(x) / sho).coerceAtLeast(0f) + .018f; val pts = ArrayList<FloatArray>(); for (q in 0..8) { val z = z0 + (top - .012f - z0) * q / 8; pts += floatArrayOf(wornAt(x, z) + .007f, z) }; pts += floatArrayOf(.022f, top + .010f); pts += floatArrayOf(-.030f, top + .010f); for (q in 0..5) { val z = top - .012f + (z1 - top + .012f) * q / 5; pts += floatArrayOf(wornAt(x, z, true) - .007f, z) }
            StreetHead(this, 0, false, 0, 0).net(2, pts.size - 1, k, false, { _, _ -> c }, null, x, 0f, 1.2f) { a, b, t -> t[0] = x + (a - 1) * half; t[1] = pts[b][0] + (if (a == 1) (if (b < 9) .003f else if (b > 10) -.003f else 0f) else 0f); t[2] = pts[b][1] + (if (a == 1 && b in 9..10) .003f else 0f) } }
        fun front(z0: Float, z1: Float, half: Float, c: Int, k: Float, out: Float) { val l = ArrayList<Float>(); for (q in 0..6) { val z = z0 + (z1 - z0) * q / 6; var o = 0; while (o < body.size - 10 && body[o + 5] < z) o += 5; val t = ((z - body[o]) / (body[o + 5] - body[o])).coerceIn(0f, 1f); l += z; for (g in 1..4) l += body[o + g] + (body[o + 5 + g] - body[o + g]) * t + (if (g > 2) out else 0f) }; loft(l.toFloatArray(), 4, c, k, PI.toFloat() / 2 - half, PI.toFloat() / 2 + half, 2.35f) }
        if (suit) { front(1.20f, 1.445f, .22f, 0xF2F1ED, K.CLOTH, .003f); front(1.10f, 1.21f, .07f, 0xF2F1ED, K.CLOTH, .003f); if (i == 1) front(1.08f, 1.425f, .050f, 0x7A2430, K.CLOTH, .008f)
            // the lapels lie on the jacket, notched, its pocket and buttons
            if (near) { val g = StreetHead(this, 0, false, 0, 0); for (e in intArrayOf(-1, 1)) g.net(3, 12, K.TINT, false, { a, _ -> if (a == 0) 0xC8C8C8 else 0xF4F4F4 }, null, 0f, 0f, null) { a, b, t -> val q = b / 12f; val z = 1.095f + .335f * q; val in0 = .006f + .046f * q; val w0 = (.004f + .070f * q) * (if (q > .80f) 1f - (q - .80f) * 2.6f else 1f); val x = e * (in0 + w0 * a / 3f); t[0] = x; t[2] = z; t[1] = wornAt(x, z) + (if (a == 3) .004f else .009f) }; button(.004f, 1.055f, 0x1A1614); button(.004f, .965f, 0x1A1614); front(.90f, 1.088f, .012f, 0xB8B8B8, K.TINT, .004f)
                g.net(4, 1, K.CLOTH, false, { _, _ -> 0xF2F1ED }, null, 0f, 0f, null) { a, b, t -> val x = .080f + a * .010f; val z = 1.262f + b * (.012f + .004f * (a % 2)); t[0] = x; t[2] = z; t[1] = wornAt(x, z) + .003f } } }
        else if (i == 2) { front(.94f, 1.44f, .30f, 0xDAD3C4, K.CLOTH, .003f) } else if (i == 12) { for (z in floatArrayOf(1.06f, 1.22f)) loft(body.let { b -> fun at(q: Float): FloatArray { var o = 0; while (o < b.size - 10 && b[o + 5] < q) o += 5; val t = (q - b[o]) / (b[o + 5] - b[o]); return FloatArray(5) { g -> if (g == 0) q else b[o + g] + (b[o + 5 + g] - b[o + g]) * t + (if (g > 2) .004f else 0f) } }; at(z) + at(z + .045f) }, s, 0xE9EDF0, K.PANEL, sq = 2.35f) }
        else if (hood) { loft(floatArrayOf(1.40f, 0f, -.03f, .115f, .088f, 1.45f, 0f, -.052f, .108f, .092f, 1.50f, 0f, -.066f, .082f, .062f, 1.53f, 0f, -.07f, .05f, .03f), s, 0xFFFFFF, K.TINT); if (near) { for (e in intArrayOf(-1, 1)) { StreetHead(this, 0, false, 0, 0).net(2, 10, K.CLOTH, false, { _, b -> if (b == 0) 0xB8BCC0 else 0xEDEBE6 }, null, e * .036f, 0f, null) { a, b, t -> val z = 1.255f + b * .0155f; val x = e * (.034f + b * .0004f) + (a - 1) * .0036f; t[0] = x; t[2] = z; t[1] = wornAt(x, z) + (if (a == 1) .0095f else .005f) } }; front(.965f, 1.13f, .62f, 0xF0F0F0, K.TINT, .007f) } }
        else if (coat) { front(.54f, 1.44f, .05f, 0xDDDDDD, K.TINT, .006f); if (near) for (g in 0 until 6) button(.014f, .74f + g * .125f, 0x2A2320, .0095f); if (i == 11) loft(floatArrayOf(1.075f, 0f, .002f, waist * 1.08f, belly + .010f, 1.115f, 0f, .002f, waist * 1.08f, belly + .010f), s, 0x2A2320, K.LEATHER, sq = 2.35f) }
        if (near && (i == 2 || i == 4 || i == 6)) { front(if (skirt) 1.0f else .95f, 1.42f, .030f, 0xECECEC, if (i == 2) K.CLOTH else K.TINT, .0045f); for (g in 0 until 5) button(0f, 1.02f + g * .088f, 0xE8E4DA, .0055f) }
        // trousers: the fly and the pockets' edge under a short top
        if (skirt) loft(floatArrayOf(.50f, 0f, 0f, .235f, .190f, .62f, 0f, 0f, .222f, .176f, .80f, 0f, 0f, .190f, .146f, .95f, 0f, 0f, hip * 1.03f, .118f, 1.06f, 0f, .002f, waist * 1.05f, .100f), s, 0xFFFFFF, K.TINT)
        if (!skirt && !coat && !suit) loft((if (hood) 1.13f else 1.075f).let { q -> floatArrayOf(hem - .002f, 0f, -.002f, hip * q, if (hood) .136f else .1262f, hem + .020f, 0f, -.002f, hip * q, if (hood) .136f else .1262f) }, s, 0xE4E4E4, K.TINT, sq = 2.35f)
        loft(floatArrayOf(1.440f, 0f, -.002f, .074f, .066f, 1.466f, 0f, -.002f, .064f, .062f), s, if (suit || i == 2) 0xF2F1ED else 0xDADADA, if (suit || i == 2) K.CLOTH else K.TINT)
        // arms: the shoulder's round, sleeve, elbow, wrist, a hand with its fingers
        for (e in intArrayOf(-1, 1)) { part = if (e < 0) 3 else 4; val x = e * (sho - .008f); val f = if (w) .86f else 1f; fun ax(z: Float) = x + e * (1.37f - z) * .055f
            fun ring(z: Float, a: Float, b: Float, dy: Float = 0f) = floatArrayOf(z, ax(z), dy, a * f, b * f)
            fun cap(z: Float, a: Float, b: Float, i: Float) = floatArrayOf(z, x - e * i, -.002f, a * f, b * f)
            if (short) { loft(ring(1.150f, .056f, .060f) + ring(1.24f, .053f, .058f) + ring(1.31f, .053f, .060f) + cap(1.345f, .049f, .058f, .008f) + cap(1.370f, .041f, .051f, .020f) + cap(1.388f, .028f, .038f, .036f) + cap(1.396f, .014f, .020f, .048f) + cap(1.399f, .003f, .004f, .056f), s2, 0xFFFFFF, K.TINT); loft(ring(.865f, .024f, .030f, .006f) + ring(.93f, .030f, .034f, .004f) + ring(1.04f, .038f, .042f) + ring(1.10f, .037f, .040f) + ring(1.20f, .044f, .048f), s2, skin, K.SKIN) }
            else { loft(ring(.872f, .036f, .040f, .005f) + ring(.93f, .036f, .041f, .004f) + ring(1.04f, .042f, .047f) + ring(1.10f, .043f, .047f) + ring(1.20f, .050f, .055f) + ring(1.31f, .053f, .060f) + cap(1.345f, .049f, .058f, .008f) + cap(1.370f, .041f, .051f, .020f) + cap(1.388f, .028f, .038f, .036f) + cap(1.396f, .014f, .020f, .048f) + cap(1.399f, .003f, .004f, .056f), s2, 0xFFFFFF, if (vest) K.TINT2 else K.TINT); if (suit) loft(ring(.858f, .031f, .036f, .005f) + ring(.875f, .031f, .036f, .005f), s2, 0xF2F1ED, K.CLOTH) }
            loft(ring(.765f, .013f, .036f, .012f) + ring(.79f, .016f, .042f, .012f) + ring(.83f, .018f, .040f, .010f) + ring(.862f, .022f, .029f, .006f) + ring(.885f, .023f, .028f, .005f), s2, skin, K.SKIN)
            if (near) { for (g in 0 until 4) limb(ax(.70f) - e * .006f, .040f - g * .0185f, .700f + abs(g - 1.4f) * .010f, ax(.77f), .040f - g * .0185f, .775f, .0068f, .0072f, .0082f, .0088f, 5, skin, K.SKIN); limb(ax(.75f) - e * .012f, .058f, .752f, ax(.81f) - e * .004f, .040f, .815f, .0078f, .0080f, .0100f, .0110f, 5, skin, K.SKIN) } }
        part = 0
        // neck and head
        loft(floatArrayOf(1.385f, 0f, -.004f, .100f, .066f, 1.412f, 0f, -.006f, .078f, .062f, 1.434f, 0f, -.006f, .060f, .058f, 1.46f, 0f, -.004f, .049f, .052f, 1.50f, 0f, .000f, .047f, .051f, 1.56f, 0f, .002f, .052f, .062f).let { if (w) FloatArray(it.size) { q -> if (q % 5 > 2) it[q] * .90f else it[q] } else it }, s2, skin, K.SKIN)
        if (near) with(StreetHead(this, i, w, skin, hair, close)) { skull(); eyes(); mouth(); ears() }
        else { loft(FloatArray(HEAD.size / 4 * 5) { val r = it / 5 * 4; when (it % 5) { 0 -> HEAD[r]; 1 -> 0f; 2 -> HEAD[r + 1]; 3 -> HEAD[r + 2] * (if (w && r < 16) .93f else 1f); else -> HEAD[r + 3] } }, s, skin, K.SKIN, sq = 2.12f)
            ball(0f, .104f, 1.612f, .013f, .016f, .018f, skin, K.SKIN, 5, 3); for (e in intArrayOf(-1, 1)) { ball(e * .0315f, .088f, 1.644f, .014f, .009f, .007f, 0x3A2A22, K.FLAT, 5, 3); ball(e * .083f, 0f, 1.632f, .008f, .017f, .027f, skin, K.SKIN, 5, 3) }; box(0f, .096f, .036f, .006f, 1.570f, 1.577f, if (w) 0xB5534C else StreetWorld.shade(skin, .7f)) }
        // hair
        val hs = 12; val hr = 6; val h = StreetHead(this, i, w, skin, hair, close)
        /** Hair of one's own colour: near with its locks, else plain. */
        fun crop(low: (Float) -> Float, locks: Int, long: Float, lift: Float, thick: (Float, Float) -> Float) { if (near) h.hair(hair, K.HAIR, low, locks, long, lift, thick) else hair(hair, K.HAIR, hs, hr, low, thick) }
        fun side(a: Float) = cos(a)
        when (i) {
            5 -> h.scarf()
            2 -> { crop(line(1.725f, 1.655f, 1.56f), 40, .035f, .001f) { _, z -> if (z > 1.70f) .004f else .010f }; loft(floatArrayOf(1.695f, 0f, .000f, .096f, .114f, 1.72f, 0f, .000f, .100f, .118f, 1.755f, 0f, -.004f, .088f, .106f, 1.785f, 0f, -.006f, .050f, .064f, 1.792f, 0f, -.006f, .003f, .003f), s, 0x5A5650, K.CLOTH); quad(-.062f, .096f, 1.703f, .062f, .096f, 1.703f, .044f, .158f, 1.694f, -.044f, .158f, 1.694f, 0x4A4640, K.CLOTH) }
            3 -> crop(line(1.726f, 1.44f, 1.27f), 150, .20f, .004f) { a, z -> .013f + .006f * lumps(a, z, 5f) + (if (z < 1.56f) .012f + (if (sin(a) < 0) .012f else 0f) else 0f) }
            4 -> { crop(line(1.728f, 1.640f, 1.545f), 70, .05f, .0006f) { a, z -> .008f + .002f * lumps(a, z, 9f) }; ball(0f, -.112f, 1.715f, .034f, .030f, .034f, hair, K.HAIR, 12, 8); loft(floatArrayOf(1.36f, 0f, -.150f, .006f, .006f, 1.42f, 0f, -.158f, .024f, .022f, 1.55f, 0f, -.162f, .034f, .030f, 1.66f, 0f, -.150f, .031f, .028f, 1.71f, 0f, -.128f, .022f, .022f), s2, hair, K.HAIR) }
            6 -> crop(line(1.704f, 1.555f, 1.500f), 130, .070f, .004f) { a, z -> .015f + .008f * lumps(a, z, 6f) }
            9 -> { crop(line(1.730f, 1.645f, 1.56f), 60, .05f, .0005f) { _, _ -> .007f }; ball(0f, -.092f, 1.752f, .040f, .038f, .034f, hair, K.HAIR, 14, 9) }
            11 -> crop(line(1.708f, 1.470f, 1.445f), 130, .13f, .002f) { a, z -> .013f + .004f * lumps(a, z, 4f) + (if (z < 1.60f) .012f else 0f) }
            8, 12 -> { crop(line(if (i == 12) 1.708f else 1.722f, 1.650f, 1.555f), if (i == 12) 0 else 120, .026f, .002f) { _, z -> if (z > 1.70f) (if (i == 12) .003f else .014f) else if (z > 1.66f) .006f + .2f * (z - 1.66f) else .005f }; if (i == 12) { loft(floatArrayOf(1.700f, 0f, -.002f, .095f, .112f, 1.745f, 0f, -.006f, .093f, .110f, 1.785f, 0f, -.008f, .058f, .070f, 1.795f, 0f, -.008f, .004f, .004f), s, 0xFFFFFF, K.TINT); quad(-.060f, .098f, 1.706f, .060f, .098f, 1.706f, .048f, .180f, 1.694f, -.048f, .180f, 1.694f, 0xFFFFFF, K.TINT) } }
            13 -> { crop(line(1.706f, 1.632f, 1.530f), 230, .045f, .010f) { a, z -> .018f + .010f * lumps(a, z, 11f) }; for (e in intArrayOf(-1, 1)) ball(e * .098f, 0f, 1.635f, .018f, .030f, .036f, 0x20242A, K.PANEL, 12, 7); for (q in 0 until 14) { val a = PI.toFloat() * q / 14; val b = PI.toFloat() * (q + 1) / 14; limb(cos(a) * .108f, -.01f, 1.66f + sin(a) * .152f, cos(b) * .108f, -.01f, 1.66f + sin(b) * .152f, .006f, .010f, .006f, .010f, 6, 0x20242A, K.PANEL) } }
            10 -> crop(line(1.732f, 1.642f, 1.550f), 120, .05f, .002f) { a, z -> if (z > 1.70f) .015f + .006f * side(a) else .006f }
            else -> crop(line(1.720f, 1.645f, 1.548f), 150, .038f, .004f) { a, z -> (if (z > 1.695f) .015f else if (z > 1.66f) .007f + .2f * (z - 1.66f) else .006f) + .004f * lumps(a, z, 7f) } }
        // a beard or a moustache
        if (near) h.beard(if (i == 10) .0035f else .0085f, i == 1 || i == 2 || i == 8 || i == 10, i == 1 || i == 8 || i == 10)
        else if (i == 1 || i == 8 || i == 10) { val g = if (i == 10) .0025f else .007f; loft(floatArrayOf(1.507f, 0f, .046f, .026f + g, .028f + g, 1.522f, 0f, .034f, .044f + g, .050f + g, 1.545f, 0f, .018f, .061f + g, .072f + g, 1.566f, 0f, .012f, .067f + g, .083f + g * .4f), if (near) 12 else 6, hair, K.HAIR, .15f, PI.toFloat() - .15f, 2.12f); for (e in intArrayOf(-1, 1)) limb(e * .066f, .040f, 1.545f, e * .080f, .022f, 1.655f, .010f, .020f, .005f, .012f, 5, hair, K.HAIR) }
        if (!near && (i == 1 || i == 2 || i == 8)) { ball(0f, .0985f, 1.5885f, .026f, .010f, .0065f, hair, K.HAIR, 9, 4) }
        if (near && (i == 10 || i == 11)) for (e in intArrayOf(-1, 1)) { val x = e * .032f; for (q in 0 until 10) { val a = 2 * PI.toFloat() * q / 10; val b = 2 * PI.toFloat() * (q + 1) / 10; limb(x + cos(a) * .021f, .107f, 1.643f + sin(a) * .017f, x + cos(b) * .021f, .107f, 1.643f + sin(b) * .017f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL) }; limb(e * .053f, .105f, 1.648f, e * .083f, .004f, 1.648f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL); limb(0f, .110f, 1.647f, e * .012f, .108f, 1.647f, .0016f, .0016f, .0016f, .0016f, 3, 0x17181A, K.PANEL) }
        // what they carry
        when (i) {
            0, 13 -> { val c = if (i == 0) 0x2F4B6E else 0x33373C; loft(floatArrayOf(1.02f, 0f, -.172f, .120f, .062f, 1.05f, 0f, -.176f, .138f, .074f, 1.24f, 0f, -.178f, .140f, .078f, 1.36f, 0f, -.166f, .126f, .062f, 1.405f, 0f, -.150f, .086f, .030f, 1.412f, 0f, -.146f, .004f, .004f), if (near) 14 else 8, c, K.CLOTH, sq = 3.2f); loft(floatArrayOf(1.05f, 0f, -.236f, .092f, .030f, 1.20f, 0f, -.240f, .096f, .034f, 1.235f, 0f, -.232f, .088f, .020f), if (near) 10 else 6, StreetWorld.shade(c, .82f), K.CLOTH, sq = 3.2f)
                for (e in intArrayOf(-1, 1)) strap(e * sho * .52f, .019f, 1.10f, 1.33f, StreetWorld.shade(c, .7f), K.CLOTH) }
            3, 6, 11 -> { val c = intArrayOf(0x7A3E2A, 0x23262C, 0xB48A5A)[i / 4]; val x = sho + .085f; loft(floatArrayOf(.82f, x, -.01f, .040f, .115f, .84f, x, -.01f, .046f, .124f, .99f, x, -.01f, .036f, .108f, 1.01f, x, -.01f, .006f, .100f), if (near) 12 else 6, c, K.LEATHER, sq = 3f); for (e in intArrayOf(-1, 1)) limb(x, -.01f + e * .085f, 1.0f, sho * .62f, e * .030f, 1.428f, .006f, .003f, .006f, .003f, 6, StreetWorld.shade(c, .8f), K.LEATHER); limb(sho * .62f, -.032f, 1.428f, sho * .62f, .032f, 1.428f, .006f, .003f, .006f, .003f, 6, StreetWorld.shade(c, .8f), K.LEATHER) } }
        shape(this, i, w)
    } }

    /** What makes one face another: how wide jaw, cheeks and temples are and how long it is. */
    private val FACE = floatArrayOf(1f, 1f, 1f, 1f, 1.07f, 1.01f, 1f, .99f, 1.05f, 1.05f, 1f, .97f, .94f, 1.01f, 1.02f, .98f, .97f, .97f, .97f, 1.03f, 1.04f, 1.04f, 1f, .96f, 1.05f, 1.03f, 1f, .97f, 1.10f, 1.16f, 1.16f, 1.10f, 1.06f, 1f, .99f, 1.02f, .94f, .98f, .98f, 1f, .98f, .96f, .97f, 1.05f, 1.03f, 1.02f, 1f, .98f, 1.06f, 1.06f, 1.02f, .98f, .95f, .98f, 1f, 1.02f)
    /** The last touch: the head brought to its measure, and a collar that lies lower at the throat than at the nape. */
    private fun shape(m: SMesh, i: Int, w: Boolean) { val f = i * 4; val g = if (w) .965f else 1f; var o = 0; val a = m.a; fun st(p: Float, q: Float, x: Float): Float { val t = ((x - p) / (q - p)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
        while (o < m.n) { if (a[o + 3] ushr 24 == 0) { val x = Float.fromBits(a[o]); val y = Float.fromBits(a[o + 1]); val z = Float.fromBits(a[o + 2]); val k = Float.fromBits(a[o + 7])
            // under a headscarf the head is kept well inside it
            if (i == 5 && k == 121f && z > 1.55f && (z > 1.698f || abs(x) > .064f)) { a[o] = (x * .90f).toRawBits(); a[o + 1] = (y * .90f).toRawBits(); a[o + 2] = (1.505f + (z - 1.505f) * .915f * g * .94f).toRawBits(); o += SMesh.STRIDE; continue }
            if (z > 1.47f) { val e = st(1.47f, 1.53f, z); val wide = (if (z < 1.61f) FACE[f] + (FACE[f + 1] - FACE[f]) * st(1.53f, 1.61f, z) else FACE[f + 1] + (FACE[f + 2] - FACE[f + 1]) * st(1.61f, 1.69f, z)) * g; a[o] = (x * (1 + (wide - 1) * e)).toRawBits(); a[o + 1] = (y * (1 + ((if (i == 7) 1.12f else g) - 1) * e)).toRawBits(); if (z > 1.505f) a[o + 2] = (1.505f + (z - 1.505f) * .915f * FACE[f + 3] * g).toRawBits() }
            else if (z > 1.40f && i != 5 && (k == K.TINT || k == K.CLOTH) && x * x + y * y < .0120f) a[o + 2] = (z - .026f * st(-.03f, .06f, y) * st(1.402f, 1.445f, z)).toRawBits() }; o += SMesh.STRIDE } }
}
