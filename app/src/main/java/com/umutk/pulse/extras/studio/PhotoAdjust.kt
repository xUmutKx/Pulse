package com.umutk.pulse.extras.studio

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * PhotoCraft's Image > Adjustments and Filter menu, done on the pixels of a layer:
 * every result keeps the layer's own alpha (a transparent layer stays transparent).
 */
object PhotoAdjust {
    class P(val en: String, val tr: String, val min: Float, val max: Float, val def: Float)
    class A(val key: String, val en: String, val tr: String, val icon: String, val ps: List<P>, val filter: Boolean = false)

    val ALL = listOf(
        A("levels", "Levels", "Düzeyler", "sliders-horizontal", listOf(P("Black", "Siyah", 0f, 254f, 0f), P("Gamma", "Gama", .1f, 3f, 1f), P("White", "Beyaz", 1f, 255f, 255f))),
        A("curves", "Curves", "Eğriler", "chart-spline", listOf(P("Shadows", "Gölgeler", -100f, 100f, 0f), P("Midtones", "Orta tonlar", -100f, 100f, 0f), P("Highlights", "Vurgular", -100f, 100f, 0f))),
        A("exposure", "Exposure", "Pozlama", "sun", listOf(P("Exposure", "Pozlama", -3f, 3f, 0f), P("Offset", "Kaydırma", -.25f, .25f, 0f), P("Gamma", "Gama", .2f, 3f, 1f))),
        A("vibrance", "Vibrance", "Canlılık", "droplet", listOf(P("Vibrance", "Canlılık", -100f, 100f, 0f), P("Saturation", "Doygunluk", -100f, 100f, 0f))),
        A("hsl", "Hue/Saturation", "Ton/Doygunluk", "palette", listOf(P("Hue", "Ton", -180f, 180f, 0f), P("Saturation", "Doygunluk", -100f, 100f, 0f), P("Lightness", "Açıklık", -100f, 100f, 0f))),
        A("shadowsHighlights", "Shadows/Highlights", "Gölge/Vurgu", "sun-moon", listOf(P("Shadows", "Gölgeler", 0f, 100f, 35f), P("Highlights", "Vurgular", 0f, 100f, 0f))),
        A("colorBalance", "Color Balance", "Renk dengesi", "scale", listOf(P("Cyan–Red", "Camgöbeği–Kırmızı", -100f, 100f, 0f), P("Magenta–Green", "Eflatun–Yeşil", -100f, 100f, 0f), P("Yellow–Blue", "Sarı–Mavi", -100f, 100f, 0f))),
        A("photoFilter", "Photo Filter", "Fotoğraf filtresi", "aperture", listOf(P("Warm–Cool", "Sıcak–Soğuk", -100f, 100f, -40f), P("Density", "Yoğunluk", 0f, 100f, 25f))),
        A("bw", "Black & White", "Siyah beyaz", "contrast", listOf(P("Reds", "Kırmızılar", -100f, 200f, 40f), P("Greens", "Yeşiller", -100f, 200f, 60f), P("Blues", "Maviler", -100f, 200f, 20f))),
        A("posterize", "Posterize", "Posterleştir", "layers", listOf(P("Levels", "Düzey", 2f, 32f, 6f))),
        A("threshold", "Threshold", "Eşik", "square-half", listOf(P("Level", "Düzey", 1f, 255f, 128f))),
        A("invert", "Invert", "Ters çevir", "repeat", emptyList()),
        A("sharpen", "Unsharp Mask", "Keskinleştir", "triangle", listOf(P("Amount", "Miktar", 0f, 300f, 80f), P("Radius", "Yarıçap", .5f, 10f, 1.5f)), filter = true),
        A("gaussian", "Gaussian Blur", "Gauss bulanıklığı", "circle-dot", listOf(P("Radius", "Yarıçap", .5f, 60f, 4f)), filter = true),
        A("boxBlur", "Box Blur", "Kutu bulanıklığı", "square", listOf(P("Radius", "Yarıçap", 1f, 60f, 5f)), filter = true),
        A("motionBlur", "Motion Blur", "Hareket bulanıklığı", "move-right", listOf(P("Angle", "Açı", -90f, 90f, 0f), P("Distance", "Uzaklık", 2f, 120f, 20f)), filter = true),
        A("radialBlur", "Radial Blur", "Işınsal bulanıklık", "loader", listOf(P("Amount", "Miktar", 1f, 100f, 20f)), filter = true),
        A("surfaceBlur", "Surface Blur", "Yüzey bulanıklığı", "waves", listOf(P("Radius", "Yarıçap", 1f, 20f, 5f), P("Threshold", "Eşik", 1f, 100f, 15f)), filter = true),
        A("addNoise", "Add Noise", "Gürültü ekle", "sparkles", listOf(P("Amount", "Miktar", 0f, 100f, 12f), P("Mono", "Tek renk", 0f, 1f, 1f)), filter = true),
        A("reduceNoise", "Reduce Noise", "Gürültü azalt", "wand-sparkles", listOf(P("Strength", "Güç", 1f, 10f, 4f)), filter = true),
        A("vignette", "Vignette", "Vinyet", "circle", listOf(P("Amount", "Miktar", -100f, 100f, 50f), P("Size", "Boyut", 10f, 100f, 60f)), filter = true),
    )

    private inline fun ch(v: Int, s: Int) = (v shr s) and 0xff
    private fun c255(v: Float) = v.roundToInt().coerceIn(0, 255)

    /** a per-channel table (0..255 → 0..255) put on every pixel, alpha kept */
    private fun lut(src: Bitmap, r: IntArray, g: IntArray = r, b: IntArray = r): Bitmap {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) { val p = px[i]; px[i] = (p and -0x1000000) or (r[ch(p, 16)] shl 16) or (g[ch(p, 8)] shl 8) or b[ch(p, 0)] }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }
    /** a per-pixel change of (r, g, b) in 0..1 */
    private inline fun each(src: Bitmap, f: (FloatArray) -> Unit): Bitmap {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val c = FloatArray(3)
        for (i in px.indices) {
            val p = px[i]; c[0] = ch(p, 16) / 255f; c[1] = ch(p, 8) / 255f; c[2] = ch(p, 0) / 255f
            f(c)
            px[i] = (p and -0x1000000) or (c255(c[0] * 255) shl 16) or (c255(c[1] * 255) shl 8) or c255(c[2] * 255)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }
    private inline fun table(f: (Float) -> Float) = IntArray(256) { c255(f(it / 255f) * 255) }
    private fun lum(c: FloatArray) = .299f * c[0] + .587f * c[1] + .114f * c[2]

    fun apply(src0: Bitmap, key: String, v: FloatArray): Bitmap {
        val src = if (src0.config == Bitmap.Config.ARGB_8888) src0 else src0.copy(Bitmap.Config.ARGB_8888, false)
        fun p(i: Int) = v.getOrElse(i) { ALL.first { it.key == key }.ps.getOrNull(i)?.def ?: 0f }
        return when (key) {
            "levels" -> { val lo = p(0) / 255f; val hi = max(lo + 1f / 255f, p(2) / 255f); val g = p(1); lut(src, table { ((it - lo) / (hi - lo)).coerceIn(0f, 1f).pow(1f / g) }) }
            "curves" -> {
                // a smooth curve through (0,0), (.25, .25+s), (.5, .5+m), (.75, .75+h), (1,1)
                val ys = floatArrayOf(0f, .25f + p(0) / 400f, .5f + p(1) / 400f, .75f + p(2) / 400f, 1f)
                lut(src, table { x -> val k = (x * 4).coerceIn(0f, 3.999f); val i = k.toInt(); val t = k - i
                    val y0 = ys[max(i - 1, 0)]; val y1 = ys[i]; val y2 = ys[i + 1]; val y3 = ys[min(i + 2, 4)]
                    (.5f * ((2 * y1) + (-y0 + y2) * t + (2 * y0 - 5 * y1 + 4 * y2 - y3) * t * t + (-y0 + 3 * y1 - 3 * y2 + y3) * t * t * t)).coerceIn(0f, 1f) })
            }
            "exposure" -> { val k = 2f.pow(p(0)); val o = p(1); val g = p(2); lut(src, table { (it * k + o).coerceIn(0f, 1f).pow(1f / g) }) }
            "vibrance" -> { val vib = p(0) / 100f; val sat = p(1) / 100f
                each(src) { c -> val mx = max(c[0], max(c[1], c[2])); val mn = min(c[0], min(c[1], c[2])); val l = lum(c)
                    // vibrance lifts the dull colours more than the strong ones (and spares skin)
                    val amt = sat + vib * (1f - (mx - mn)) ; for (j in 0..2) c[j] = l + (c[j] - l) * (1f + amt) } }
            "hsl" -> { val dh = p(0); val ds = p(1) / 100f; val dl = p(2) / 100f
                val hsv = FloatArray(3)
                each(src) { c -> val col = android.graphics.Color.rgb(c255(c[0] * 255), c255(c[1] * 255), c255(c[2] * 255)); android.graphics.Color.colorToHSV(col, hsv)
                    hsv[0] = (hsv[0] + dh + 360f) % 360f; hsv[1] = (hsv[1] * (1f + ds)).coerceIn(0f, 1f)
                    val o = android.graphics.Color.HSVToColor(hsv); c[0] = ch(o, 16) / 255f; c[1] = ch(o, 8) / 255f; c[2] = ch(o, 0) / 255f
                    for (j in 0..2) c[j] = if (dl >= 0) c[j] + (1 - c[j]) * dl else c[j] * (1 + dl) } }
            "shadowsHighlights" -> { val s = p(0) / 100f; val hl = p(1) / 100f
                val w = src.width; val h = src.height; val l = FloatArray(w * h); val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
                for (i in px.indices) l[i] = (.299f * ch(px[i], 16) + .587f * ch(px[i], 8) + .114f * ch(px[i], 0)) / 255f
                blurF(l, w, h, max(w, h) / 60f)
                for (i in px.indices) { val m = l[i]; val up = s * (1 - m) * (1 - m) * 1.2f; val dn = hl * m * m * 1.2f
                    val q = px[i]; fun f(x: Int): Int { val y = x / 255f; return c255((y + up * (1 - y) * 1.0f - dn * y) * 255) }
                    px[i] = (q and -0x1000000) or (f(ch(q, 16)) shl 16) or (f(ch(q, 8)) shl 8) or f(ch(q, 0)) }
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) } }
            "colorBalance" -> { val cr = p(0) / 400f; val mg = p(1) / 400f; val yb = p(2) / 400f
                // the change is strongest in the midtones, as Photoshop's default
                fun mid(x: Float) = 4 * x * (1 - x)
                each(src) { c -> c[0] += cr * mid(c[0]) * 2 - (mg + yb) * mid(c[0]) * .3f; c[1] += mg * mid(c[1]) * 2 - (cr + yb) * mid(c[1]) * .3f; c[2] += yb * mid(c[2]) * 2 - (cr + mg) * mid(c[2]) * .3f } }
            "photoFilter" -> { val t = p(0) / 100f; val d = p(1) / 100f
                val fr = if (t < 0) 1f else .2f; val fg = if (t < 0) .55f else .55f; val fb = if (t < 0) .1f else 1f; val k = d * abs(t).coerceAtLeast(.25f)
                each(src) { c -> val l0 = lum(c); c[0] += (c[0] * fr - c[0]) * k + (fr - .5f) * k * .3f; c[1] += (c[1] * fg - c[1]) * k * .5f; c[2] += (c[2] * fb - c[2]) * k + (fb - .5f) * k * .3f
                    val l1 = lum(c); if (l1 > 0f) { val q = l0 / l1; for (j in 0..2) c[j] *= q } } }
            "bw" -> { val wr = p(0) / 100f; val wg = p(1) / 100f; val wb = p(2) / 100f; val s = max(.01f, wr + wg + wb)
                each(src) { c -> val y = ((c[0] * wr + c[1] * wg + c[2] * wb) / s).coerceIn(0f, 1f); c[0] = y; c[1] = y; c[2] = y } }
            "posterize" -> { val n = p(0).roundToInt().coerceIn(2, 64) - 1; lut(src, table { (it * n).roundToInt() / n.toFloat() }) }
            "threshold" -> { val t = p(0) / 255f; each(src) { c -> val y = if (lum(c) >= t) 1f else 0f; c[0] = y; c[1] = y; c[2] = y } }
            "invert" -> lut(src, IntArray(256) { 255 - it })
            "sharpen" -> { val amt = p(0) / 100f; val bl = blurBmp(src, p(1))
                mix(src, bl) { a, b -> a + (a - b) * amt } }
            "gaussian" -> blurBmp(src, p(0))
            "boxBlur" -> boxBmp(src, p(0).roundToInt())
            "motionBlur" -> motion(src, p(0), p(1).roundToInt())
            "radialBlur" -> radial(src, p(0) / 100f)
            "surfaceBlur" -> surface(src, p(0).roundToInt(), p(1) / 100f)
            "addNoise" -> { val a = p(0) / 100f * .5f; val mono = p(1) >= .5f; var seed = 1234567
                fun rnd(): Float { seed = seed * 1103515245 + 12345; return ((seed ushr 8) and 0xffff) / 65535f - .5f }
                each(src) { c -> if (mono) { val n = rnd() * a; for (j in 0..2) c[j] += n } else for (j in 0..2) c[j] += rnd() * a } }
            "reduceNoise" -> surface(src, p(0).roundToInt().coerceAtLeast(1), .06f + p(0) / 100f)
            "vignette" -> { val amt = p(0) / 100f; val size = p(1) / 100f
                val w = src.width; val h = src.height; val cx = w / 2f; val cy = h / 2f; val rr = sqrt(cx * cx + cy * cy)
                val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
                for (y in 0 until h) for (x in 0 until w) { val i = y * w + x
                    val d = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / rr
                    val f = ((d - size * .7f) / (1.05f - size * .7f)).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) } * amt
                    val q = px[i]; fun g(v: Int) = c255(if (f >= 0) v * (1 - f) else v + (255 - v) * -f)
                    px[i] = (q and -0x1000000) or (g(ch(q, 16)) shl 16) or (g(ch(q, 8)) shl 8) or g(ch(q, 0)) }
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) } }
            else -> src.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private inline fun mix(a: Bitmap, b: Bitmap, f: (Float, Float) -> Float): Bitmap {
        val w = a.width; val h = a.height; val pa = IntArray(w * h); val pb = IntArray(w * h); a.getPixels(pa, 0, w, 0, 0, w, h); b.getPixels(pb, 0, w, 0, 0, w, h)
        for (i in pa.indices) { val p = pa[i]; val q = pb[i]
            pa[i] = (p and -0x1000000) or (c255(f(ch(p, 16).toFloat(), ch(q, 16).toFloat())) shl 16) or (c255(f(ch(p, 8).toFloat(), ch(q, 8).toFloat())) shl 8) or c255(f(ch(p, 0).toFloat(), ch(q, 0).toFloat())) }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(pa, 0, w, 0, 0, w, h) }
    }

    private fun split(src: Bitmap): Array<FloatArray> {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val a = FloatArray(w * h); val r = FloatArray(w * h); val g = FloatArray(w * h); val b = FloatArray(w * h)
        // colours are blurred premultiplied, so a transparent edge does not bleed black
        for (i in px.indices) { val q = px[i]; val al = ch(q, 24) / 255f; a[i] = al; r[i] = ch(q, 16) * al; g[i] = ch(q, 8) * al; b[i] = ch(q, 0) * al }
        return arrayOf(a, r, g, b)
    }
    private fun join(w: Int, h: Int, c: Array<FloatArray>, keepAlphaOf: Bitmap?): Bitmap {
        val px = IntArray(w * h); val orig = keepAlphaOf?.let { IntArray(w * h).also { o -> it.getPixels(o, 0, w, 0, 0, w, h) } }
        for (i in px.indices) { val al = c[0][i]; val k = if (al > 1e-4f) 1f / al else 0f
            val outA = orig?.let { ch(it[i], 24) } ?: c255(al * 255)
            px[i] = (outA shl 24) or (c255(c[1][i] * k) shl 16) or (c255(c[2][i] * k) shl 8) or c255(c[3][i] * k) }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(px, 0, w, 0, 0, w, h) }
    }

    fun blurBmp(src: Bitmap, sigma: Float): Bitmap { val w = src.width; val h = src.height; val c = split(src); c.forEach { blurF(it, w, h, sigma) }; return join(w, h, c, src) }
    private fun boxBmp(src: Bitmap, r: Int): Bitmap { val w = src.width; val h = src.height; val c = split(src); val t = FloatArray(w * h); c.forEach { boxH(it, t, w, h, r); boxV(t, it, w, h, r) }; return join(w, h, c, src) }

    private fun blurF(p: FloatArray, w: Int, h: Int, sigma: Float) {
        if (sigma < .3f) return
        val n = 3; val wIdeal = sqrt(12f * sigma * sigma / n + 1); var wl = wIdeal.toInt(); if (wl % 2 == 0) wl--
        val m = ((12 * sigma * sigma - n * wl * wl - 4 * n * wl - 3 * n) / (-4 * wl - 4)).roundToInt()
        val tmp = FloatArray(p.size)
        repeat(n) { i -> val r = ((if (i < m) wl else wl + 2) - 1) / 2; boxH(p, tmp, w, h, r); boxV(tmp, p, w, h, r) }
    }
    private fun boxH(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val k = 1f / (2 * r + 1)
        for (y in 0 until h) { val o = y * w; var acc = 0f
            for (x in -r..r) acc += src[o + x.coerceIn(0, w - 1)]
            for (x in 0 until w) { dst[o + x] = acc * k; acc += src[o + (x + r + 1).coerceAtMost(w - 1)] - src[o + (x - r).coerceAtLeast(0)] } }
    }
    private fun boxV(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val k = 1f / (2 * r + 1)
        for (x in 0 until w) { var acc = 0f
            for (y in -r..r) acc += src[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) { dst[y * w + x] = acc * k; acc += src[(y + r + 1).coerceAtMost(h - 1) * w + x] - src[(y - r).coerceAtLeast(0) * w + x] } }
    }

    private fun sample(c: FloatArray, w: Int, h: Int, x: Float, y: Float): Float {
        val xi = x.toInt().coerceIn(0, w - 1); val yi = y.toInt().coerceIn(0, h - 1); return c[yi * w + xi]
    }
    private fun motion(src: Bitmap, angle: Float, dist: Int): Bitmap {
        val w = src.width; val h = src.height; val c = split(src); val out = Array(4) { FloatArray(w * h) }
        val dx = cos(Math.toRadians(angle.toDouble())).toFloat(); val dy = -sin(Math.toRadians(angle.toDouble())).toFloat()
        val n = dist.coerceIn(2, 120); val steps = min(n, 32); val st = n.toFloat() / steps
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x
            for (k in 0 until 4) { var acc = 0f
                for (s in 0 until steps) { val t = (s - steps / 2f) * st; acc += sample(c[k], w, h, x + dx * t, y + dy * t) }
                out[k][i] = acc / steps } }
        return join(w, h, out, src)
    }
    private fun radial(src: Bitmap, amount: Float): Bitmap {
        val w = src.width; val h = src.height; val c = split(src); val out = Array(4) { FloatArray(w * h) }
        val cx = w / 2f; val cy = h / 2f; val steps = 16; val k = amount * .25f
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x
            for (q in 0 until 4) { var acc = 0f
                for (s in 0 until steps) { val f = 1f - k * s / steps; acc += sample(c[q], w, h, cx + (x - cx) * f, cy + (y - cy) * f) }
                out[q][i] = acc / steps } }
        return join(w, h, out, src)
    }
    /** an edge-keeping blur: neighbours far in colour count less (a fast bilateral on a sparse grid) */
    private fun surface(src: Bitmap, r: Int, thr: Float): Bitmap {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h); val out = IntArray(w * h)
        val step = max(1, r / 3); val t2 = 2f * (thr * 255f) * (thr * 255f)
        for (y in 0 until h) for (x in 0 until w) { val p = px[y * w + x]; val pr = ch(p, 16); val pg = ch(p, 8); val pb = ch(p, 0)
            var sr = 0f; var sg = 0f; var sb = 0f; var sw = 0f
            var yy = -r; while (yy <= r) { var xx = -r; while (xx <= r) {
                val q = px[(y + yy).coerceIn(0, h - 1) * w + (x + xx).coerceIn(0, w - 1)]
                val dr = ch(q, 16) - pr; val dg = ch(q, 8) - pg; val db = ch(q, 0) - pb
                val wt = exp(-(dr * dr + dg * dg + db * db) / (3f * t2)); sr += ch(q, 16) * wt; sg += ch(q, 8) * wt; sb += ch(q, 0) * wt; sw += wt
                xx += step }; yy += step }
            out[y * w + x] = (p and -0x1000000) or (c255(sr / sw) shl 16) or (c255(sg / sw) shl 8) or c255(sb / sw) }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(out, 0, w, 0, 0, w, h) }
    }
}
