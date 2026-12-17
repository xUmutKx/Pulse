package com.umutk.pulse.extras.camera

import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The night-sky modes, worked out on the phone:
 * - Astro: one picture. A test frame measures the sky; each exposure is as long as the stars allow without streaking (from the lens),
 *   ISO fills in the rest, bright lights are kept from burning out, and as many frames as the time allows are aligned on the stars,
 *   averaged (a plane or satellite in one frame is thrown out), the land kept sharp, the light-pollution glow taken off and the sky lifted.
 * - Star trails: long exposures one after another (1 hour of 12 s frames, for example); the trails picture and a time-lapse of the trails growing.
 */
object Astro {
    /** What a test frame showed: the sky's level and how much of the picture is bright light (0..255 JPEG values). */
    class Meter(val median: Float, val bright: Float, val p995: Float)

    /** The plan of a night shot. */
    class Plan(val iso: Int, val expNs: Long, val frames: Int)

    /** The lens' focal length as on a full-frame camera, at zoom [zoom]. */
    fun eqFocal(c: CamInfo, zoom: Float): Float {
        val s = c.chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return 24f * zoom
        val diag = sqrt(s.width * s.width + s.height * s.height)
        return if (diag > 0f) c.focal * 43.27f / diag * max(zoom, .5f) else 24f * zoom
    }

    /** The longest exposure before stars turn into short lines (the "300 rule"), in ns, within what the sensor allows. */
    fun starLimitNs(c: CamInfo, zoom: Float): Long {
        val s = (300.0 / eqFocal(c, zoom)).coerceIn(2.0, 30.0)
        return min((s * 1e9).toLong(), c.exposure.upper)
    }

    /** Light measured on a small copy of a frame. */
    fun meter(b: Bitmap): Meter {
        val w = b.width; val h = b.height; val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        val hist = IntArray(256); var bright = 0
        for (c in px) { val l = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8; hist[l]++; if (l > 235) bright++ }
        fun pct(p: Float): Float { val want = (px.size * p).toInt(); var acc = 0; for (i in 0..255) { acc += hist[i]; if (acc >= want) return i.toFloat() }; return 255f }
        return Meter(pct(.5f), bright.toFloat() / px.size, pct(.995f))
    }

    /**
     * The exposure of each frame and the number of frames.
     * [testIso]/[testExpNs]: the test frame and [m] what it showed. [trails]: star trails (frames as long as [maxNs], the time decides the count).
     * [totalSec]: how long it may take; null lets the darkness decide (Astro: 1 to 4 minutes).
     */
    fun plan(c: CamInfo, zoom: Float, testIso: Int, testExpNs: Long, m: Meter, trails: Boolean, totalSec: Int?): Plan {
        // JPEG values are about light^(1/2.2): the light needed to bring the sky to its target
        val target = if (trails) 34f else 42f
        var factor = (target / max(m.median, 1f)).toDouble().pow(2.2)
        // city lights: the frame is kept dark enough that they don't burn out; the stack and the stretch lift the sky later
        if (m.bright > .004f || m.p995 > 240f) factor = min(factor, (225.0 / max(m.p995, 30f)).pow(2.2).coerceAtLeast(.35))
        factor = factor.coerceIn(.05, 4000.0)
        val light = testIso.toDouble() * testExpNs * factor
        val limit = if (trails) min(c.exposure.upper, 12_000_000_000L) else starLimitNs(c, zoom)
        val maxIso = min(c.iso.upper, if (trails) 1600 else 3200)
        var e = limit
        var iso = (light / e).roundToInt()
        if (iso < c.iso.lower) { iso = c.iso.lower; e = (light / iso).toLong().coerceIn(c.exposure.lower, limit) }
        iso = iso.coerceIn(c.iso.lower, maxIso)
        val total = (totalSec ?: when {
            factor > 40 -> 240   // a dark sky: the longest automatic time
            factor > 6 -> 150
            else -> 60           // a bright, lit sky: a minute is enough
        }).toLong()
        val frames = if (!c.manual) (total * 4).toInt().coerceIn(8, 120) else (total * 1_000_000_000L / max(e, 1L)).toInt().coerceIn(if (trails) 2 else 4, if (trails) 1440 else 250)
        return Plan(iso, e, frames)
    }

    /** A long exposure for the sky: fixed exposure, focus at infinity (the lens can't find stars), no lens stabilisation (it drifts on a tripod). */
    fun tune(engine: CameraEngine, c: CamInfo, b: CaptureRequest.Builder, iso: Int, expNs: Long) {
        engine.fixed(b, iso, expNs)
        if (c.minFocus > 0f) { b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF); b.set(CaptureRequest.LENS_FOCUS_DISTANCE, 0f) }
        if (c.ois) b.set(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE, CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF)
        // the phone's own noise reduction smears faint stars; the stack does that job
        b.set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_FAST)
        b.set(CaptureRequest.HOT_PIXEL_MODE, CaptureRequest.HOT_PIXEL_MODE_HIGH_QUALITY)
    }

    private fun luma(c: Int) = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29) shr 8

    /** Points of light: the brightest, unsaturated pixel of each cell of a grid that stands out from its cell, with its centre of light. */
    private fun stars(px: IntArray, w: Int, h: Int): List<FloatArray> {
        val gx = 24; val gy = 18; val out = ArrayList<FloatArray>()
        for (cy in 0 until gy) for (cx in 0 until gx) {
            val x0 = cx * w / gx; val x1 = (cx + 1) * w / gx; val y0 = cy * h / gy; val y1 = (cy + 1) * h / gy
            var best = -1; var bx = 0; var by = 0; var sum = 0L; var n = 0
            var y = y0; while (y < y1) { var x = x0; while (x < x1) { val l = luma(px[y * w + x]); sum += l; n++; if (l > best) { best = l; bx = x; by = y }; x += 1 }; y += 2 }
            val mean = if (n > 0) sum / n else 0
            if (best < mean + 28 || best > 250 || bx < 4 || by < 4 || bx >= w - 4 || by >= h - 4) continue
            centroid(px, w, bx, by, mean.toInt())?.let { out += it }
        }
        return out
    }

    private fun centroid(px: IntArray, w: Int, x: Int, y: Int, bg: Int): FloatArray? {
        var sw = 0f; var sx = 0f; var sy = 0f
        for (dy in -3..3) for (dx in -3..3) { val v = luma(px[(y + dy) * w + x + dx]) - bg; if (v > 0) { sw += v; sx += v * (x + dx); sy += v * (y + dy) } }
        return if (sw > 0f) floatArrayOf(sx / sw, sy / sw) else null
    }

    /** The brightest pixel near ([x], [y]) within ±[r], and its centre of light. */
    private fun find(px: IntArray, w: Int, h: Int, x: Int, y: Int, r: Int): FloatArray? {
        var best = -1; var bx = 0; var by = 0
        for (yy in max(4, y - r)..min(h - 5, y + r)) for (xx in max(4, x - r)..min(w - 5, x + r)) { val l = luma(px[yy * w + xx]); if (l > best) { best = l; bx = xx; by = yy } }
        if (best < 40) return null
        var s = 0; var n = 0
        for (yy in max(0, by - 6)..min(h - 1, by + 6)) { s += luma(px[yy * w + max(0, bx - 6)]) + luma(px[yy * w + min(w - 1, bx + 6)]); n += 2 }
        return centroid(px, w, bx, by, s / max(1, n))
    }

    private fun median(v: List<Float>): Float = v.sorted().let { it[it.size / 2] }

    /**
     * Astro's stack. Two averages are kept: one aligned on the stars (sharp sky) and one as the camera stood (sharp land);
     * the picture takes each part from the one where it is sharper. The brightest value of each pixel is left out of the
     * aligned average, so a plane, a satellite or a passing light in one frame disappears.
     */
    class Stack(val w: Int, val h: Int) {
        private val ar = ShortArray(w * h); private val ag = ShortArray(w * h); private val ab = ShortArray(w * h)
        private val sr = ShortArray(w * h); private val sg = ShortArray(w * h); private val sb = ShortArray(w * h)
        private val mr = ByteArray(w * h); private val mg = ByteArray(w * h); private val mb = ByteArray(w * h)
        private val px = IntArray(w * h)
        private var ref: List<FloatArray>? = null
        private var sx = 0; private var sy = 0
        /** How far the sky moved since the first frame, in pixels. */
        var drift = 0f; private set
        var count = 0; private set

        fun add(f: Bitmap) {
            if (count >= 250) return
            val bm = if (f.width == w && f.height == h) f else Bitmap.createScaledBitmap(f, w, h, true)
            bm.getPixels(px, 0, w, 0, 0, w, h)
            val rf = ref
            if (rf == null) ref = stars(px, w, h)
            else if (rf.size >= 4) {
                // each star of the first frame is looked for near where the last shift puts it; the median move is the sky's move
                val dxs = ArrayList<Float>(); val dys = ArrayList<Float>()
                val r = max(6, min(w, h) / 120)
                for (s in rf) { val p = find(px, w, h, (s[0] + sx).toInt(), (s[1] + sy).toInt(), r) ?: continue; dxs += p[0] - s[0]; dys += p[1] - s[1] }
                if (dxs.size >= 4) { sx = median(dxs).roundToInt(); sy = median(dys).roundToInt(); drift = sqrt((sx * sx + sy * sy).toFloat()) }
            }
            for (y in 0 until h) {
                val yy = y + sy; val inY = yy in 0 until h
                for (x in 0 until w) {
                    val i = y * w + x
                    val c0 = px[i]
                    sr[i] = (sr[i] + (c0 shr 16 and 255)).toShort(); sg[i] = (sg[i] + (c0 shr 8 and 255)).toShort(); sb[i] = (sb[i] + (c0 and 255)).toShort()
                    val xx = x + sx
                    val c = if (inY && xx in 0 until w) px[yy * w + xx] else c0
                    val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
                    ar[i] = (ar[i] + r).toShort(); ag[i] = (ag[i] + g).toShort(); ab[i] = (ab[i] + b).toShort()
                    if (r > (mr[i].toInt() and 255)) mr[i] = r.toByte(); if (g > (mg[i].toInt() and 255)) mg[i] = g.toByte(); if (b > (mb[i].toInt() and 255)) mb[i] = b.toByte()
                }
            }
            count++
        }

        private fun u(s: Short) = s.toInt() and 0xFFFF

        /** The finished picture; [step] > 1 makes a small quick one (the live view while it gathers light). */
        fun result(step: Int = 1): Bitmap {
            val n = max(1, count); val clip = n >= 4
            val ow = w / step; val oh = h / step
            val r = FloatArray(ow * oh); val g = FloatArray(ow * oh); val b = FloatArray(ow * oh)
            val st = FloatArray(ow * oh)
            for (y in 0 until oh) for (x in 0 until ow) {
                val i = (y * step) * w + x * step; val o = y * ow + x
                if (clip) { r[o] = (u(ar[i]) - (mr[i].toInt() and 255)) / (n - 1f); g[o] = (u(ag[i]) - (mg[i].toInt() and 255)) / (n - 1f); b[o] = (u(ab[i]) - (mb[i].toInt() and 255)) / (n - 1f) }
                else { r[o] = u(ar[i]) / n.toFloat(); g[o] = u(ag[i]) / n.toFloat(); b[o] = u(ab[i]) / n.toFloat() }
                st[o] = (u(sr[i]) * 77 + u(sg[i]) * 150 + u(sb[i]) * 29) / 256f / n
            }
            // where the land is sharper in the unaligned average, take that (the sky moved, the land did not)
            if (drift >= 2f / step + 1f) {
                val bs = max(8, 48 / step); val bw = (ow + bs - 1) / bs; val bh = (oh + bs - 1) / bs
                val use = FloatArray(bw * bh)
                for (by in 0 until bh) for (bx in 0 until bw) {
                    var ea = 0f; var es = 0f
                    for (y in by * bs + 1 until min(oh - 1, (by + 1) * bs)) for (x in bx * bs + 1 until min(ow - 1, (bx + 1) * bs)) {
                        val o = y * ow + x
                        val la = .3f * r[o] + .59f * g[o] + .11f * b[o]; val lr = .3f * r[o + 1] + .59f * g[o + 1] + .11f * b[o + 1]; val ld = .3f * r[o + ow] + .59f * g[o + ow] + .11f * b[o + ow]
                        ea += abs(lr - la) + abs(ld - la)
                        es += abs(st[o + 1] - st[o]) + abs(st[o + ow] - st[o])
                    }
                    use[by * bw + bx] = if (es > ea * 1.25f) 1f else 0f
                }
                // soften the edges of the land so no seam shows
                val soft = FloatArray(bw * bh)
                for (by in 0 until bh) for (bx in 0 until bw) { var s = 0f; var k = 0
                    for (dy in -1..1) for (dx in -1..1) { val yy = by + dy; val xx = bx + dx; if (yy in 0 until bh && xx in 0 until bw) { s += use[yy * bw + xx]; k++ } }
                    soft[by * bw + bx] = s / k }
                for (y in 0 until oh) for (x in 0 until ow) {
                    val fx = (x.toFloat() / bs - .5f).coerceIn(0f, bw - 1f); val fy = (y.toFloat() / bs - .5f).coerceIn(0f, bh - 1f)
                    val x0 = fx.toInt(); val y0 = fy.toInt(); val x1 = min(x0 + 1, bw - 1); val y1 = min(y0 + 1, bh - 1); val ax = fx - x0; val ay = fy - y0
                    val k = (soft[y0 * bw + x0] * (1 - ax) + soft[y0 * bw + x1] * ax) * (1 - ay) + (soft[y1 * bw + x0] * (1 - ax) + soft[y1 * bw + x1] * ax) * ay
                    if (k <= 0f) continue
                    val i = (y * step) * w + x * step; val o = y * ow + x
                    r[o] += (u(sr[i]) / n.toFloat() - r[o]) * k; g[o] += (u(sg[i]) / n.toFloat() - g[o]) * k; b[o] += (u(sb[i]) / n.toFloat() - b[o]) * k
                }
            }
            return develop(r, g, b, ow, oh, 34f, true)
        }
    }

    /** Star trails: the brightest value of every pixel over the frames, laid on the average so the noise of the land doesn't build up. */
    class Trails(val w: Int, val h: Int) {
        private val sr = IntArray(w * h); private val sg = IntArray(w * h); private val sb = IntArray(w * h)
        private val mx = IntArray(w * h); private val px = IntArray(w * h)
        var count = 0; private set
        fun add(f: Bitmap) {
            val bm = if (f.width == w && f.height == h) f else Bitmap.createScaledBitmap(f, w, h, true)
            bm.getPixels(px, 0, w, 0, 0, w, h)
            for (i in 0 until w * h) {
                val c = px[i]; val a = mx[i]
                sr[i] += c shr 16 and 255; sg[i] += c shr 8 and 255; sb[i] += c and 255
                mx[i] = (max(a shr 16 and 255, c shr 16 and 255) shl 16) or (max(a shr 8 and 255, c shr 8 and 255) shl 8) or max(a and 255, c and 255)
            }
            count++
        }
        /** The picture; [step] > 1 makes a smaller one (the frames of the time-lapse). */
        fun result(step: Int = 1): Bitmap {
            val n = max(1, count).toFloat(); val ow = w / step; val oh = h / step
            val r = FloatArray(ow * oh); val g = FloatArray(ow * oh); val b = FloatArray(ow * oh)
            fun lay(mean: Float, top: Int) = mean + max(0f, top - mean - 9f) * 1.15f
            for (y in 0 until oh) for (x in 0 until ow) {
                val i = (y * step) * w + x * step; val o = y * ow + x; val m = mx[i]
                r[o] = lay(sr[i] / n, m shr 16 and 255); g[o] = lay(sg[i] / n, m shr 8 and 255); b[o] = lay(sb[i] / n, m and 255)
            }
            return develop(r, g, b, ow, oh, 30f, false)
        }
    }

    /**
     * The sky's development: the glow of street lights taken off (a smooth background measured on a grid), the darkest part set to black,
     * and a curve that lifts the sky to [skyTarget] while bright lights roll off instead of clipping. Star colours get a little more saturation.
     */
    fun develop(r: FloatArray, g: FloatArray, b: FloatArray, w: Int, h: Int, skyTarget: Float, removeGlow: Boolean): Bitmap {
        val n = w * h
        if (removeGlow && w >= 32 && h >= 32) {
            val gx = 16; val gy = 12
            val bgR = FloatArray(gx * gy); val bgG = FloatArray(gx * gy); val bgB = FloatArray(gx * gy)
            val tmp = ArrayList<Float>(256)
            for (cy in 0 until gy) for (cx in 0 until gx) {
                val x0 = cx * w / gx; val x1 = (cx + 1) * w / gx; val y0 = cy * h / gy; val y1 = (cy + 1) * h / gy
                val stepS = max(1, (x1 - x0) / 14)
                fun low(a: FloatArray): Float { tmp.clear(); var y = y0; while (y < y1) { var x = x0; while (x < x1) { tmp += a[y * w + x]; x += stepS }; y += stepS }; tmp.sort(); return tmp[tmp.size / 5] }
                bgR[cy * gx + cx] = low(r); bgG[cy * gx + cx] = low(g); bgB[cy * gx + cx] = low(b)
            }
            // the floor: the darkest background, as grey (a coloured glow becomes neutral)
            val floor = minOf(bgR.min(), bgG.min(), bgB.min())
            fun at(a: FloatArray, x: Int, y: Int): Float {
                val fx = (x.toFloat() * gx / w - .5f).coerceIn(0f, gx - 1f); val fy = (y.toFloat() * gy / h - .5f).coerceIn(0f, gy - 1f)
                val x0 = fx.toInt(); val y0 = fy.toInt(); val x1 = min(x0 + 1, gx - 1); val y1 = min(y0 + 1, gy - 1); val ax = fx - x0; val ay = fy - y0
                return (a[y0 * gx + x0] * (1 - ax) + a[y0 * gx + x1] * ax) * (1 - ay) + (a[y1 * gx + x0] * (1 - ax) + a[y1 * gx + x1] * ax) * ay
            }
            for (y in 0 until h) for (x in 0 until w) {
                val o = y * w + x
                r[o] = max(0f, r[o] - (at(bgR, x, y) - floor) * .85f); g[o] = max(0f, g[o] - (at(bgG, x, y) - floor) * .85f); b[o] = max(0f, b[o] - (at(bgB, x, y) - floor) * .85f)
            }
        }
        // black point and sky level
        val hist = IntArray(256)
        for (o in 0 until n) hist[(.3f * r[o] + .59f * g[o] + .11f * b[o]).toInt().coerceIn(0, 255)]++
        fun pct(p: Float): Float { val want = (n * p).toInt(); var acc = 0; for (i in 0..255) { acc += hist[i]; if (acc >= want) return i.toFloat() }; return 255f }
        val black = pct(.01f) * .8f
        val sky = max(.5f, pct(.5f) - black)
        // curve y = (1 - e^(-k x)) / (1 - e^(-k)), x = value / 255: k found so the sky lands on its target
        fun curve(x: Float, k: Float) = if (k < 1e-3f) x else ((1 - exp(-k * x)) / (1 - exp(-k)))
        var lo = 0f; var hi = 30f
        val want = skyTarget / 255f; val xs = sky / 255f
        if (curve(xs, 0f) >= want) hi = 0f else repeat(30) { val k = (lo + hi) / 2; if (curve(xs, k) < want) lo = k else hi = k }
        val k = hi
        val lut = IntArray(1024) { i -> (curve(i / 1023f, k) * 255f + .5f).toInt().coerceIn(0, 255) }
        val out = IntArray(n)
        for (o in 0 until n) {
            var rr = max(0f, r[o] - black); var gg = max(0f, g[o] - black); var bb = max(0f, b[o] - black)
            val l = .3f * rr + .59f * gg + .11f * bb
            rr = l + (rr - l) * 1.25f; gg = l + (gg - l) * 1.25f; bb = l + (bb - l) * 1.25f
            fun m(v: Float) = lut[(v / 255f * 1023f).toInt().coerceIn(0, 1023)]
            out[o] = (0xFF shl 24) or (m(rr) shl 16) or (m(gg) shl 8) or m(bb)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }
}
