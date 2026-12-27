package com.umutk.pulse.extras.camera

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The arithmetic of the picture clean-up, on plain arrays. The brightness is split into bands of detail (1, 2 and 4 pixels wide): in each one what is weaker than the
 * noise is taken down and what is stronger is lifted. Nothing is drawn that the sensor did not see.
 */
internal object DetailMath {
    /** [gain] of each band; [noise] the picture's own in each band; [local] the contrast against the surroundings, [sat] the colour, [curve] the tone. */
    class Tune(val gain: FloatArray, val noise: FloatArray, val local: Float = .10f, val sat: Float = .12f, val curve: Float = 4f, val over: Float = 7f, val core: Float = 1.6f,
        /** [tone]: what each brightness becomes; [lift]: how much a dark corner of the picture is opened. */
        val tone: FloatArray? = null, val lift: Float = 0f) { val halo get() = (1 shl gain.size) - 1 }

    /** What white noise of strength 1 leaves in each band. */
    private val SHARE = floatArrayOf(.80f, .27f, .12f, .06f, .03f)

    fun luma(c: Int) = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) / 256f

    /** The 1-2-1 blur both ways with its taps [s] pixels apart; the edges repeat. */
    private fun blur(a: FloatArray, w: Int, h: Int, s: Int): FloatArray {
        val t = FloatArray(w * h); val o = FloatArray(w * h)
        for (y in 0 until h) { val r = y * w
            for (x in 0 until w) t[r + x] = (a[r + max(0, x - s)] + a[r + min(w - 1, x + s)]) * .25f + a[r + x] * .5f }
        for (y in 0 until h) { val u = max(0, y - s) * w; val d = min(h - 1, y + s) * w; val r = y * w
            for (x in 0 until w) o[r + x] = (t[u + x] + t[d + x]) * .25f + t[r + x] * .5f }
        return o
    }

    /** One number for the noise: what a sharp camera's picture would need to have to look like this. */
    fun level(noise: FloatArray) = max(noise[0] / SHARE[0], max(noise[1] / SHARE[1], noise[2] / SHARE[2]) * .5f).coerceIn(.3f, 24f)

    /**
     * The noise in each band (how much the calmest parts of the picture still move: an enlarged picture has its noise in the wider bands) and the strength of the
     * detail over it (root mean square). [tiles] are square pieces of the picture.
     */
    fun measure(tiles: List<IntArray>, n: Int, many: Int = 3): Pair<FloatArray, FloatArray> {
        if (many > 3) return wide(tiles, n, many)
        val e = DoubleArray(3); var cnt = 0L; val calm = List(3) { ArrayList<Float>() }
        for (p in tiles) {
            val l = FloatArray(n * n) { luma(p[it]) }
            val b1 = blur(l, n, n, 1); val b2 = blur(b1, n, n, 2); val b3 = blur(b2, n, n, 4)
            for (y in 8 until n - 8) for (x in 8 until n - 8) { val i = y * n + x; val d1 = l[i] - b1[i]; val d2 = b1[i] - b2[i]; val d3 = b2[i] - b3[i]; e[0] += d1 * d1; e[1] += d2 * d2; e[2] += d3 * d3; cnt++ }
            var y = 8; while (y + 8 <= n - 8) { var x = 8; while (x + 8 <= n - 8) {
                var s = 0f; var s2 = 0f; var s3 = 0f; var m = 0f
                for (v in 0..7) for (u in 0..7) { val i = (y + v) * n + x + u; val d1 = l[i] - b1[i]; val d2 = b1[i] - b2[i]; val d3 = b2[i] - b3[i]; s += d1 * d1; s2 += d2 * d2; s3 += d3 * d3; m += l[i] }
                // pure black and burnt white show no noise
                if (m / 64 in 6f..246f) { calm[0] += sqrt(s / 64); calm[1] += sqrt(s2 / 64); calm[2] += sqrt(s3 / 64) }
                x += 8 }; y += 8 }
        }
        val noise = FloatArray(3) { b -> val c = calm[b]; c.sort(); (if (c.isEmpty()) 0f else c[c.size / 8]).coerceIn(.4f * SHARE[b], 24f * SHARE[0]) }
        return noise to FloatArray(3) { b -> sqrt(max(0.0, (if (cnt == 0L) 0.0 else e[b] / cnt) - noise[b].toDouble() * noise[b])).toFloat() }
    }

    /** [measure] with bands of 8 and 16 pixels too: a picture blown up by the zoom has its grain that coarse. */
    private fun wide(tiles: List<IntArray>, n: Int, many: Int): Pair<FloatArray, FloatArray> {
        val e = DoubleArray(many); var cnt = 0L; val calm = List(many) { ArrayList<Float>() }; val edge = 24; val block = 16
        for (p in tiles) {
            val l = FloatArray(n * n) { luma(p[it]) }; val d = Array(many) { l }; var prev = l
            for (k in 0 until many) { val q = blur(prev, n, n, 1 shl k); val o = prev; d[k] = FloatArray(n * n) { o[it] - q[it] }; prev = q }
            var y = edge; while (y + block <= n - edge) { var x = edge; while (x + block <= n - edge) { var m = 0f; val s = FloatArray(many)
                for (v in 0 until block) for (u in 0 until block) { val i = (y + v) * n + x + u; m += l[i]; for (k in 0 until many) s[k] += d[k][i] * d[k][i] }
                cnt += block * block; for (k in 0 until many) e[k] += s[k].toDouble(); if (m / (block * block) in 6f..246f) for (k in 0 until many) calm[k] += sqrt(s[k] / (block * block)); x += block }; y += block }
        }
        val noise = FloatArray(many) { b -> val c = calm[b]; c.sort(); (if (c.isEmpty()) 0f else c[c.size / 8]).coerceIn(.4f * SHARE[b], 24f * SHARE[0]) }
        return noise to FloatArray(many) { b -> sqrt(max(0.0, (if (cnt == 0L) 0.0 else e[b] / cnt) - noise[b].toDouble() * noise[b])).toFloat() }
    }

    /**
     * The tone of a whole picture from the brightness of a small copy of it: a grey, flat one gets its black and its white back, a dark one is opened a little, a bright one is held.
     * A night sky or a thing alone in the dark stays as dark as it is. With it, how far its shadows are opened; [noisy] pictures less.
     */
    fun tone(l: FloatArray, noisy: Float): Pair<FloatArray?, Float> {
        val c = l.copyOf(); c.sort(); if (c.size < 100) return null to 0f
        val lo = c[c.size / 200]; val mid = c[c.size / 2]; val hi = c[c.size - 1 - c.size / 200]; if (mid < 30f) return null to 0f
        val black = min(lo, 16f) * .8f; val white = max(hi, 232f).coerceAtMost(255f); val top = max(white, 248f)
        val g = (kotlin.math.ln(114.0 / 255) / kotlin.math.ln(((mid - black) / (white - black) * top / 255.0).coerceIn(.05, .95))).toFloat().let { 1f + (it - 1f) * .5f }.coerceIn(.84f, 1.1f)
        val k = 1f / (1f + noisy / 10f); var dark = 0; for (v in c) if (v < 55f) dark++
        return FloatArray(256) { v -> 255f * Math.pow((((v - black) / (white - black)).coerceIn(0f, 1f) * top / 255.0), g.toDouble()).toFloat() } to (if (dark > c.size / 8) .42f else .16f) * k
    }

    /**
     * The gains for a far, enlarged subject. A sharp picture holds about as much in each band; one blown up by the zoom lacks the finest, so those are lifted
     * towards the widest, never more than [most] times.
     */
    fun gains(bands: FloatArray, most: Float): FloatArray {
        val want = bands[2] * .85f
        return FloatArray(3) { b -> if (bands[b] < .05f) 1f else (want / bands[b]).coerceIn(if (b == 0) 1.25f else 1.12f, if (b == 2) 1.3f else most) }
    }

    private fun clip(v: Float) = if (v <= 0f) 0 else if (v >= 255f) 255 else (v + .5f).toInt()

    /**
     * Rows [from] until [to] of [px] ([rows] rows of [w], with the halo of [t] round them where the picture goes on), cleaned into [out].
     * [base]: the brightness of the surroundings, a tiny blurred copy of the picture of [bw] x [bh]; the first row of [px] is row [y0] of a picture [full] high.
     */
    fun strip(px: IntArray, w: Int, rows: Int, from: Int, to: Int, out: IntArray, t: Tune, base: FloatArray, bw: Int, bh: Int, y0: Int, full: Int) {
        val l = FloatArray(w * rows) { luma(px[it]) }
        val n = t.gain.size
        val b = arrayOfNulls<FloatArray>(n); var prev = l
        for (k in 0 until n) { val q = blur(prev, w, rows, 1 shl k); b[k] = q; prev = q }
        val low = prev
        val cut = FloatArray(n) { k -> val c = t.noise[k] * t.core; c * c }
        // colour noise is coarser than the noise of brightness: mixed with the neighbours of the same brightness, the more the noisier the picture is
        val lv = level(t.noise); val soft = (lv * lv / (lv * lv + 16f)).let { if (it < .08f) 0f else it }
        val near = 1f / (4f + lv * 3f)
        for (y in from until to) {
            val by = ((y + y0 + .5f) * bh / full - .5f).coerceIn(0f, bh - 1f); val r0 = by.toInt(); val r1 = min(bh - 1, r0 + 1); val fy = by - r0
            val up = max(0, y - 1) * w; val dn = min(rows - 1, y + 1) * w; val r = y * w
            for (x in 0 until w) {
                val i = r + x; val y1 = l[i]
                var v = low[i]; var p = y1
                for (k in 0 until n) { val q = b[k]!![i]; val d = p - q; val e = d * d; v += d * t.gain[k] * (e / (e + cut[k])); p = q }
                // no bright or dark rims: the pixel stays near what its neighbours span
                val x0 = max(0, x - 1); val x2 = min(w - 1, x + 1)
                val lo = min(min(min(l[up + x0], l[up + x]), min(l[up + x2], l[r + x0])), min(min(l[r + x2], l[dn + x0]), min(l[dn + x], min(l[dn + x2], y1))))
                val hi = max(max(max(l[up + x0], l[up + x]), max(l[up + x2], l[r + x0])), max(max(l[r + x2], l[dn + x0]), max(l[dn + x], max(l[dn + x2], y1))))
                if (v < lo - t.over) v = lo - t.over else if (v > hi + t.over) v = hi + t.over
                val bx = ((x + .5f) * bw / w - .5f).coerceIn(0f, bw - 1f); val c0 = bx.toInt(); val c1 = min(bw - 1, c0 + 1); val fx = bx - c0
                val s = (base[r0 * bw + c0] * (1 - fx) + base[r0 * bw + c1] * fx) * (1 - fy) + (base[r1 * bw + c0] * (1 - fx) + base[r1 * bw + c1] * fx) * fy
                v += ((low[i] - s) * t.local).coerceIn(-10f, 10f)
                if (t.curve != 0f) v -= t.curve * sin(v * 0.024639942f)
                var glow = 1f
                if (t.tone != null) { val a = v.coerceIn(0f, 255f); val a0 = min(254, a.toInt()); var z = t.tone[a0] + (t.tone[a0 + 1] - t.tone[a0]) * (a - a0)
                    // the dark sides of the picture are opened by their surroundings, so what is drawn in them keeps its contrast
                    if (s < 115f) { val q = 1f - s / 115f; z += z * t.lift * q * (1f - z / 255f) }
                    glow = ((z + 12f) / (a + 12f)).coerceIn(.85f, 1.5f); v = z }
                val c = px[i]
                var cr = (c shr 16 and 255) - y1; var cg = (c shr 8 and 255) - y1; var cb = (c and 255) - y1
                if (soft > 0f) {
                    var sr = cr; var sg = cg; var sb = cb; var ws = 1f
                    var dy = -2; while (dy <= 2) { val rr = (y + dy).coerceIn(0, rows - 1) * w; var dx = -2; while (dx <= 2) {
                        if (dx != 0 || dy != 0) { val j = rr + (x + dx).coerceIn(0, w - 1); val lj = l[j]; val g = 1f - abs(lj - y1) * near
                            if (g > 0f) { val q = px[j]; sr += ((q shr 16 and 255) - lj) * g; sg += ((q shr 8 and 255) - lj) * g; sb += ((q and 255) - lj) * g; ws += g } }
                        dx += 2 }; dy += 2 }
                    cr += (sr / ws - cr) * soft; cg += (sg / ws - cg) * soft; cb += (sb / ws - cb) * soft
                }
                // pale colours gain most, strong ones stay
                val m = max(abs(cr), max(abs(cg), abs(cb))); val k = (1f + t.sat * max(0f, 1f - m / 110f)) * glow
                out[(y - from) * w + x] = (0xFF shl 24) or (clip(v + cr * k) shl 16) or (clip(v + cg * k) shl 8) or clip(v + cb * k)
            }
        }
    }

    /** The surroundings: [a] ([w] x [h]) blurred wide. */
    fun surroundings(a: FloatArray, w: Int, h: Int): FloatArray = blur(blur(a, w, h, 1), w, h, 2)

    /**
     * Many frames of one far subject laid on the first, each moved by parts of a pixel where it belongs (the hand never holds still, so every frame samples the subject at other
     * points). A part that does not fit the first frame (something moved, a wrong match) counts little or nothing there.
     */
    class Pile(val w: Int, val h: Int, first: IntArray, private val noise: Float) {
        private val r = ShortArray(w * h); private val g = ShortArray(w * h); private val b = ShortArray(w * h); private val n = ShortArray(w * h)
        private val ref = pyramid(first, w, h)
        private val hw = w / 2; private val hh = h / 2
        private val tx = max(2, hw / 96); private val ty = max(2, hh / 96)
        var count = 1; private set

        init { rows { y -> for (i in y * w until (y + 1) * w) { val c = first[i]; r[i] = ((c shr 16 and 255) * 16).toShort(); g[i] = ((c shr 8 and 255) * 16).toShort(); b[i] = ((c and 255) * 16).toShort(); n[i] = 16 } } }

        /** How well frames fit is asked of the halved picture; false: the frame could not be laid on the first at all. */
        fun add(px: IntArray): Boolean {
            if (count >= 8) return false
            val pyr = pyramid(px, w, h)
            var gx = 0; var gy = 0
            for (k in pyr.lastIndex downTo 0) {
                val lw = hw shr k; val lh = hh shr k; val reach = if (k == pyr.lastIndex) 12 else 2
                gx *= 2; gy *= 2
                var best = Float.MAX_VALUE; var bx = gx; var by = gy; val st = max(1, min(lw, lh) / 90)
                for (dy in gy - reach..gy + reach) for (dx in gx - reach..gx + reach) { val c = cost(ref[k], pyr[k], lw, lh, 0, 0, lw, lh, dx, dy, st); if (c < best) { best = c; bx = dx; by = dy } }
                gx = bx; gy = by
            }
            // every part of the picture on its own: the hand also turns, and hot air bends the far view
            val fx = FloatArray(tx * ty); val fy = FloatArray(tx * ty)
            val a = ref[0]; val c = pyr[0]
            val whole = sub(a, c, 0, 0, hw, hh, gx, gy, max(2, min(hw, hh) / 200))
            var good = 0
            rows(ty) { j -> for (i in 0 until tx) {
                val cx = (i * 2 + 1) * hw / (tx * 2); val cy = (j * 2 + 1) * hh / (ty * 2)
                val x0 = max(0, cx - 40); val y0 = max(0, cy - 40); val x1 = min(hw, cx + 40); val y1 = min(hh, cy + 40)
                var best = Float.MAX_VALUE; var bx = gx; var by = gy; var sum = 0f; var k = 0
                for (dy in gy - 3..gy + 3) for (dx in gx - 3..gx + 3) { val q = cost(a, c, hw, hh, x0, y0, x1, y1, dx, dy, 2); sum += q; k++; if (q < best) { best = q; bx = dx; by = dy } }
                // an even sky fits everywhere: there the whole picture's own shift is taken
                val sure = best < Float.MAX_VALUE && sum / k > best * 1.5f + .6f && abs(bx - gx) < 3 && abs(by - gy) < 3
                val s = if (sure) sub(a, c, x0, y0, x1, y1, bx, by, 1) else whole
                fx[j * tx + i] = s.first; fy[j * tx + i] = s.second
                if (sure) synchronized(this) { good++ }
            } }
            if (good == 0) return false
            val lim = 2.2f + noise * .8f; val k2 = 1f / (lim * lim)
            fun flow(f: FloatArray, u: Float, v: Float): Float { val i0 = u.toInt(); val i1 = min(tx - 1, i0 + 1); val j0 = v.toInt(); val j1 = min(ty - 1, j0 + 1); val ax = u - i0; val ay = v - j0
                return (f[j0 * tx + i0] * (1 - ax) + f[j0 * tx + i1] * ax) * (1 - ay) + (f[j1 * tx + i0] * (1 - ax) + f[j1 * tx + i1] * ax) * ay }
            // the fit is judged over a small neighbourhood: one odd pixel of the first frame must not keep the others out, or it would stay as a dot
            val raw = FloatArray(hw * hh)
            rows(hh) { y -> val v = ((y + .5f) * ty / hh - .5f).coerceIn(0f, ty - 1f); for (x in 0 until hw) { val u = ((x + .5f) * tx / hw - .5f).coerceIn(0f, tx - 1f); raw[y * hw + x] = at(c, hw, hh, x + flow(fx, u, v), y + flow(fy, u, v)) - a[y * hw + x] } }
            val off = blur(blur(raw, hw, hh, 1), hw, hh, 2)
            rows { y ->
                val v = ((y + .5f) * ty / h - .5f).coerceIn(0f, ty - 1f)
                val hy = min(hh - 1, y / 2)
                for (x in 0 until w) {
                    val d = off[hy * hw + min(hw - 1, x / 2)]; val e = d * d * k2
                    val wt = (16f / (1f + e * e * 4f)).toInt()
                    if (wt == 0) continue
                    val u = ((x + .5f) * tx / w - .5f).coerceIn(0f, tx - 1f); val mx = flow(fx, u, v); val my = flow(fy, u, v)
                    val sx = x + mx * 2; val sy = y + my * 2
                    if (sx < 0f || sy < 0f || sx > w - 1f || sy > h - 1f) continue
                    val x0 = sx.toInt(); val y0 = sy.toInt(); val x1 = min(w - 1, x0 + 1); val y1 = min(h - 1, y0 + 1); val px1 = sx - x0; val py1 = sy - y0
                    val w0 = (1 - px1) * (1 - py1) * wt; val w1 = px1 * (1 - py1) * wt; val w2 = (1 - px1) * py1 * wt; val w3 = px1 * py1 * wt
                    val p0 = px[y0 * w + x0]; val p1 = px[y0 * w + x1]; val p2 = px[y1 * w + x0]; val p3 = px[y1 * w + x1]; val i = y * w + x
                    r[i] = (r[i] + (p0 shr 16 and 255) * w0 + (p1 shr 16 and 255) * w1 + (p2 shr 16 and 255) * w2 + (p3 shr 16 and 255) * w3 + .5f).toInt().toShort()
                    g[i] = (g[i] + (p0 shr 8 and 255) * w0 + (p1 shr 8 and 255) * w1 + (p2 shr 8 and 255) * w2 + (p3 shr 8 and 255) * w3 + .5f).toInt().toShort()
                    b[i] = (b[i] + (p0 and 255) * w0 + (p1 and 255) * w1 + (p2 and 255) * w2 + (p3 and 255) * w3 + .5f).toInt().toShort()
                    n[i] = (n[i] + wt).toShort()
                }
            }
            count++
            return true
        }

        fun result(out: IntArray) = rows { y -> for (i in y * w until (y + 1) * w) { val k = n[i].toInt(); val q = k / 2
            out[i] = (0xFF shl 24) or (min(255, (r[i] + q) / k) shl 16) or (min(255, (g[i] + q) / k) shl 8) or min(255, (b[i] + q) / k) } }

        private fun rows(n: Int = h, f: (Int) -> Unit) = spread(n, f)

        private fun at(a: FloatArray, w: Int, h: Int, x: Float, y: Float): Float {
            val cx = x.coerceIn(0f, w - 1f); val cy = y.coerceIn(0f, h - 1f); val x0 = cx.toInt(); val y0 = cy.toInt(); val x1 = min(w - 1, x0 + 1); val y1 = min(h - 1, y0 + 1); val ax = cx - x0; val ay = cy - y0
            return (a[y0 * w + x0] * (1 - ax) + a[y0 * w + x1] * ax) * (1 - ay) + (a[y1 * w + x0] * (1 - ax) + a[y1 * w + x1] * ax) * ay
        }

        /** The mean square difference of a part of [a] and [b] moved by ([dx], [dy]). */
        private fun cost(a: FloatArray, b: FloatArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int, dx: Int, dy: Int, st: Int): Float {
            val l = max(x0, -dx); val t = max(y0, -dy); val r = min(x1, w - dx); val m = min(y1, h - dy)
            if (r - l < (x1 - x0) / 2 || m - t < (y1 - y0) / 2) return Float.MAX_VALUE
            var s = 0f; var k = 0; var y = t
            while (y < m) { val p = y * w; val q = (y + dy) * w + dx; var x = l; while (x < r) { val d = a[p + x] - b[q + x]; s += d * d; k++; x += st }; y += st }
            return s / k
        }

        /** The shift to a part of a pixel, from the costs round the best whole one. */
        private fun sub(a: FloatArray, b: FloatArray, x0: Int, y0: Int, x1: Int, y1: Int, dx: Int, dy: Int, st: Int): Pair<Float, Float> {
            val c = cost(a, b, hw, hh, x0, y0, x1, y1, dx, dy, st)
            fun one(l: Float, r: Float): Float { val q = l + r - 2 * c; return if (l == Float.MAX_VALUE || r == Float.MAX_VALUE || q < 1e-4f) 0f else ((l - r) / (2 * q)).coerceIn(-.5f, .5f) }
            return dx + one(cost(a, b, hw, hh, x0, y0, x1, y1, dx - 1, dy, st), cost(a, b, hw, hh, x0, y0, x1, y1, dx + 1, dy, st)) to
                dy + one(cost(a, b, hw, hh, x0, y0, x1, y1, dx, dy - 1, st), cost(a, b, hw, hh, x0, y0, x1, y1, dx, dy + 1, st))
        }

        private fun pyramid(px: IntArray, w: Int, h: Int): List<FloatArray> {
            val hw = w / 2; val hh = h / 2
            val a = FloatArray(hw * hh); spread(hh) { y -> for (x in 0 until hw) { val i = y * 2 * w + x * 2; a[y * hw + x] = (luma(px[i]) + luma(px[i + 1]) + luma(px[i + w]) + luma(px[i + w + 1])) / 4 } }
            val l = arrayListOf(a); var pw = hw; var ph = hh
            while (l.size < 4 && min(pw, ph) > 120) { val q = l.last(); val nw = pw / 2; val nh = ph / 2; val ow = pw
                l += FloatArray(nw * nh) { val x = it % nw * 2; val y = it / nw * 2; (q[y * ow + x] + q[y * ow + x + 1] + q[(y + 1) * ow + x] + q[(y + 1) * ow + x + 1]) / 4 }; pw = nw; ph = nh }
            return l
        }
    }

    /** [f] for 0 until [n], shared out over the processor's cores. */
    fun spread(n: Int, f: (Int) -> Unit) {
        val k = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        if (k == 1 || n < 2) { for (i in 0 until n) f(i); return }
        val next = java.util.concurrent.atomic.AtomicInteger(); val step = max(1, n / (k * 8)); var bad: Throwable? = null
        val work = Runnable { try { while (true) { val a = next.getAndAdd(step); if (a >= n) break; for (i in a until min(n, a + step)) f(i) } } catch (t: Throwable) { bad = t } }
        val ts = List(k - 1) { Thread(work).also { it.start() } }
        work.run(); ts.forEach { it.join() }
        bad?.let { throw it }
    }
}
