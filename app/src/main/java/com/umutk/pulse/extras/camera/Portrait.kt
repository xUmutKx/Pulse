package com.umutk.pulse.extras.camera

import android.graphics.Bitmap
import android.graphics.PointF
import android.media.FaceDetector
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Portrait, with our own code on the phone: Android's face finder places each person, a head-and-shoulders shape is grown under
 * every face, its edges are snapped to the picture's own edges with a guided filter (so hair and shoulders follow the outline),
 * and the background is blurred in light (bright spots stay bright, like real lens bokeh) or changed by the chosen effect.
 */
object Portrait {
    const val BLUR = 0; const val COLOR = 1; const val STUDIO = 2; const val LOWKEY = 3

    class Result(val bitmap: Bitmap, val faces: Int)

    fun apply(src: Bitmap, fx: Int, level: Int): Result {
        val w = src.width; val h = src.height
        // the working copy: about 640 px on the long side, an even width for the face finder
        val k = max(w, h) / 640f
        val mw = ((w / k).roundToInt() and 1.inv()).coerceAtLeast(2); val mh = (h / k).roundToInt().coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(src, mw, mh, true)
        val sp = IntArray(mw * mh).also { small.getPixels(it, 0, mw, 0, 0, mw, mh) }
        val guide = FloatArray(mw * mh) { val c = sp[it]; (((c shr 16) and 255) * .299f + ((c shr 8) and 255) * .587f + (c and 255) * .114f) / 255f }

        // where the people are
        val faces = runCatching {
            val f565 = small.copy(Bitmap.Config.RGB_565, false)
            val arr = arrayOfNulls<FaceDetector.Face>(6)
            val n = FaceDetector(mw, mh, arr.size).findFaces(f565, arr)
            f565.recycle()
            arr.take(n).filterNotNull().filter { it.confidence() >= .3f }
        }.getOrDefault(emptyList())
        small.recycle()

        val coarse = FloatArray(mw * mh)
        if (faces.isEmpty()) {
            // no face: the subject in the middle, as the focus point usually is
            val cx = mw * .5f; val cy = mh * .56f; val rx = mw * .30f; val ry = mh * .44f
            for (y in 0 until mh) for (x in 0 until mw) { val dx = (x - cx) / rx; val dy = (y - cy) / ry; if (dx * dx + dy * dy <= 1f) coarse[y * mw + x] = 1f }
        } else faces.forEach { f ->
            val p = PointF(); f.getMidPoint(p); val d = f.eyesDistance().coerceAtLeast(4f)
            val hx = p.x; val hy = p.y + d * .25f; val rx = d * 1.5f; val ry = d * 2.05f
            val neck = p.y + d * 1.35f
            for (y in 0 until mh) for (x in 0 until mw) {
                val dx = (x - hx) / rx; val dy = (y - hy) / ry
                val head = dx * dx + dy * dy <= 1f
                // the neck, then the shoulders widening fast and the body down to the bottom of the picture
                val body = y >= neck && kotlin.math.abs(x - p.x) <= min(d * 3.6f, d * .75f + (y - neck) * 1.7f)
                if (head || body) coarse[y * mw + x] = 1f
            }
        }

        // the outline snapped to the picture: a guided filter at two sizes, then a soft edge
        val r1 = max(4, mw / 48)
        var m = guided(guide, coarse, mw, mh, r1, 2e-3f)
        m = guided(guide, m, mw, mh, max(2, r1 / 3), 1e-3f)
        for (i in m.indices) { val t = ((m[i] - .3f) / .4f).coerceIn(0f, 1f); m[i] = t * t * (3 - 2 * t) }
        m = box(m, mw, mh, 1)

        // the background, blurred in light
        val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
        val needBlur = fx == BLUR || fx == STUDIO
        val bg: IntArray? = if (needBlur) bokeh(src, level.coerceIn(1, 7)) else null

        val out = IntArray(w * h)
        val sx = (mw - 1f) / max(1, w - 1); val sy = (mh - 1f) / max(1, h - 1)
        for (y in 0 until h) {
            val fy = y * sy; val y0 = fy.toInt().coerceAtMost(mh - 1); val y1 = (y0 + 1).coerceAtMost(mh - 1); val ty = fy - y0
            for (x in 0 until w) {
                val fxx = x * sx; val x0 = fxx.toInt().coerceAtMost(mw - 1); val x1 = (x0 + 1).coerceAtMost(mw - 1); val tx = fxx - x0
                val a = m[y0 * mw + x0] + (m[y0 * mw + x1] - m[y0 * mw + x0]) * tx
                val b = m[y1 * mw + x0] + (m[y1 * mw + x1] - m[y1 * mw + x0]) * tx
                val s = a + (b - a) * ty
                val i = y * w + x; val c = px[i]
                var r = (c shr 16) and 255; var g = (c shr 8) and 255; var bl = c and 255
                // the person
                var pr = r.toFloat(); var pg = g.toFloat(); var pb = bl.toFloat()
                if (fx == LOWKEY) { val l = (r * .299f + g * .587f + bl * .114f); val v = ((l - 128f) * 1.18f + 128f).coerceIn(0f, 255f); pr = v; pg = v; pb = v }
                // the background
                val br: Float; val bgG: Float; val bb: Float
                when (fx) {
                    COLOR -> { val l = r * .299f + g * .587f + bl * .114f; br = l; bgG = l; bb = l }
                    LOWKEY -> { br = 0f; bgG = 0f; bb = 0f }
                    else -> {
                        val q = bg!![i]; val dim = if (fx == STUDIO) .45f else 1f
                        br = ((q shr 16) and 255) * dim; bgG = ((q shr 8) and 255) * dim; bb = (q and 255) * dim
                    }
                }
                r = (br + (pr - br) * s).roundToInt().coerceIn(0, 255); g = (bgG + (pg - bgG) * s).roundToInt().coerceIn(0, 255); bl = (bb + (pb - bb) * s).roundToInt().coerceIn(0, 255)
                out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
            }
        }
        return Result(Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888), faces.size)
    }

    /** The background blur: done small in light (squared values), three box passes ≈ a round lens blur, brought back to size. */
    private fun bokeh(src: Bitmap, level: Int): IntArray {
        val w = src.width; val h = src.height
        val f = 2 + level
        val bw = (w / f).coerceAtLeast(2); val bh = (h / f).coerceAtLeast(2)
        val s = Bitmap.createScaledBitmap(src, bw, bh, true)
        val p = IntArray(bw * bh).also { s.getPixels(it, 0, bw, 0, 0, bw, bh) }; s.recycle()
        val ch = Array(3) { c -> FloatArray(bw * bh) { val v = (p[it] shr (16 - 8 * c)) and 255; (v * v).toFloat() } }
        val rad = 2 + level / 2
        for (c in 0 until 3) { var a = ch[c]; repeat(3) { a = box(a, bw, bh, rad) }; ch[c] = a }
        for (i in p.indices) {
            val r = sqrt(ch[0][i]).roundToInt().coerceIn(0, 255); val g = sqrt(ch[1][i]).roundToInt().coerceIn(0, 255); val b = sqrt(ch[2][i]).roundToInt().coerceIn(0, 255)
            p[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val small = Bitmap.createBitmap(p, bw, bh, Bitmap.Config.ARGB_8888)
        val big = Bitmap.createScaledBitmap(small, w, h, true); small.recycle()
        return IntArray(w * h).also { big.getPixels(it, 0, w, 0, 0, w, h); big.recycle() }
    }

    /** He's guided filter: [p] smoothed while following the edges of [g]. */
    private fun guided(g: FloatArray, p: FloatArray, w: Int, h: Int, r: Int, eps: Float): FloatArray {
        val n = g.size
        val mI = box(g, w, h, r); val mP = box(p, w, h, r)
        val ii = FloatArray(n) { g[it] * g[it] }; val ip = FloatArray(n) { g[it] * p[it] }
        val cI = box(ii, w, h, r); val cIP = box(ip, w, h, r)
        val a = FloatArray(n); val b = FloatArray(n)
        for (i in 0 until n) { val v = cI[i] - mI[i] * mI[i]; val cv = cIP[i] - mI[i] * mP[i]; a[i] = cv / (v + eps); b[i] = mP[i] - a[i] * mI[i] }
        val ma = box(a, w, h, r); val mb = box(b, w, h, r)
        return FloatArray(n) { (ma[it] * g[it] + mb[it]).coerceIn(0f, 1f) }
    }

    /** The mean over a (2r+1)² square, from a summed-area table, edges clamped. */
    private fun box(a: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val s = DoubleArray((w + 1) * (h + 1))
        for (y in 0 until h) { var row = 0.0; for (x in 0 until w) { row += a[y * w + x]; s[(y + 1) * (w + 1) + x + 1] = s[y * (w + 1) + x + 1] + row } }
        val o = FloatArray(w * h)
        for (y in 0 until h) {
            val y0 = max(0, y - r); val y1 = min(h, y + r + 1)
            for (x in 0 until w) {
                val x0 = max(0, x - r); val x1 = min(w, x + r + 1)
                val sum = s[y1 * (w + 1) + x1] - s[y0 * (w + 1) + x1] - s[y1 * (w + 1) + x0] + s[y0 * (w + 1) + x0]
                o[y * w + x] = (sum / ((x1 - x0) * (y1 - y0))).toFloat()
            }
        }
        return o
    }
}
