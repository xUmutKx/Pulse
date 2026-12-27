package com.umutk.pulse.extras.camera

import android.content.Context
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** The clean-up of a taken picture ([DetailMath]) on bitmaps: one frame at once (Enhance), or many frames of a far subject into one. */
internal object Detail {
    /** One heavy picture at a time, whoever asks. */
    val turn = kotlinx.coroutines.sync.Mutex()

    private fun tiles(b: Bitmap): Pair<List<IntArray>, Int> {
        val n = min(160, min(b.width, b.height)); val out = ArrayList<IntArray>()
        for (j in 0..2) for (i in 0..2) { val p = IntArray(n * n); b.getPixels(p, 0, n, (b.width - n) * i / 2, (b.height - n) * j / 2, n, n); out += p }
        return out to n
    }

    /** One frame, in well under a second: less noise, more of the detail that is there, a little local contrast and colour. */
    fun enhance(b: Bitmap): Bitmap {
        if (min(b.width, b.height) < 64) return b
        val (t, n) = tiles(b); val (noise, _) = DetailMath.measure(t, n)
        // the noisier the frame, the less is lifted
        val k = 1f / (1f + DetailMath.level(noise) / 6f)
        val small = Bitmap.createScaledBitmap(b, 128, 128, true); val p = IntArray(128 * 128); small.getPixels(p, 0, 128, 0, 0, 128, 128); if (small !== b) small.recycle()
        val (tone, lift) = DetailMath.tone(FloatArray(p.size) { DetailMath.luma(p[it]) }, DetailMath.level(noise))
        // three bands on a noisy frame: its grain is coarser than two pixels
        val gain = floatArrayOf(1f + .45f * k, 1f + .25f * k).let { if (DetailMath.level(noise) > 3f) it + 1.05f else it }
        return run(b, DetailMath.Tune(gain, noise, tone = tone, lift = lift))
    }

    /** A far subject after [Zoom]: the detail lost to the enlargement is lifted again, as far as the frames taken together carry it. */
    fun far(b: Bitmap): Bitmap {
        val (t, n) = tiles(b); val wide = n >= 160; val (noise, bands) = DetailMath.measure(t, n, if (wide) 5 else 3)
        // the two widest bands are only calmed: the coarse grain of an even sky
        val gain = DetailMath.gains(bands, 2.6f).let { if (wide) it + floatArrayOf(1f, 1f) else it }
        return run(b, DetailMath.Tune(gain, noise, local = .14f, sat = .06f, curve = 3f, over = 6f, core = 3.2f))
    }

    /** In place where the bitmap allows it, a few hundred rows at a time: a 50-megapixel picture needs no second copy of itself. */
    private fun run(src: Bitmap, t: DetailMath.Tune): Bitmap {
        val b = if (src.isMutable && src.config == Bitmap.Config.ARGB_8888) src else src.copy(Bitmap.Config.ARGB_8888, true) ?: return src
        val w = b.width; val h = b.height; val halo = t.halo
        val bw = (w / 48).coerceIn(8, 128); val bh = (h / 48).coerceIn(8, 128)
        val base = run {
            val s = Bitmap.createScaledBitmap(b, bw * 4, bh * 4, true); val p = IntArray(bw * bh * 16); s.getPixels(p, 0, bw * 4, 0, 0, bw * 4, bh * 4); if (s !== b) s.recycle()
            val a = FloatArray(bw * bh); for (i in p.indices) a[i / (bw * 4) / 4 * bw + i % (bw * 4) / 4] += DetailMath.luma(p[i]) / 16f
            DetailMath.surroundings(a, bw, bh)
        }
        val part = max(48, min(160, 1_200_000 / w)); val many = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        val block = part * many; val rows = block + halo * 2
        val px = IntArray(w * rows); val out = IntArray(w * block)
        // the rows over the block are written over by then: their first state is kept
        val above = IntArray(w * halo); var y = 0
        while (y < h) {
            val top = min(y, halo); val n = min(block, h - y); val below = min(halo, h - y - n)
            if (top > 0) System.arraycopy(above, 0, px, 0, w * top)
            b.getPixels(px, w * top, w, 0, y, w, n + below)
            DetailMath.spread(many) { k ->
                val a = k * part; val z = min(n, a + part); if (a >= z) return@spread
                val f = max(0, top + a - halo); val l = min(top + n + below, top + z + halo)
                val p = IntArray((l - f) * w); System.arraycopy(px, f * w, p, 0, p.size); val o = IntArray((z - a) * w)
                DetailMath.strip(p, w, l - f, top + a - f, top + z - f, o, t, base, bw, bh, y - top + f, h)
                System.arraycopy(o, 0, out, a * w, o.size)
            }
            if (n >= halo) System.arraycopy(px, (top + n - halo) * w, above, 0, w * halo)
            b.setPixels(out, 0, w, 0, y, w, n)
            y += n
        }
        return b
    }

    /** How much closer than the main lens the phone's longest one looks (1: there is no such lens). What is over it is only an enlargement. */
    fun longest(ctx: Context, c: CamInfo): Float = runCatching {
        if (Build.VERSION.SDK_INT < 28 || c.front) return 1f
        val m = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        fun reach(ch: CameraCharacteristics): Float? {
            val f = ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.maxOrNull() ?: return null; val s = ch.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
            return f / sqrt(s.width * s.width + s.height * s.height)
        }
        val own = reach(c.chars) ?: return 1f
        (c.chars.physicalCameraIds.mapNotNull { runCatching { reach(m.getCameraCharacteristics(it)) }.getOrNull() }.maxOrNull() ?: own).div(own).coerceIn(1f, 12f)
    }.getOrDefault(1f)

    /** A small bright thing in the dark (the moon, a lit sign far off) burns out at the phone's own exposure: by how much to take the light down, or null when nothing is burnt. */
    fun burnt(b: Bitmap): Float? {
        val w = b.width; val h = b.height; val p = IntArray(w * h); b.getPixels(p, 0, w, 0, 0, w, h)
        var hot = 0; var dark = 0
        for (c in p) { val l = DetailMath.luma(c); if (l > 243f) hot++ else if (l < 40f) dark++ }
        return if (hot > p.size / 1500 && dark > p.size * 6 / 10) .25f else null
    }

    /** The frames of a dim scene as one with less noise, in the size of the frames; null when the phone has no room for that (one frame is used then). */
    fun dim(frames: List<ByteArray>): Bitmap? {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeByteArray(frames[0], 0, frames[0].size, o); val size = o.outWidth * o.outHeight
        val rt = Runtime.getRuntime(); val free = rt.maxMemory() - rt.totalMemory() + rt.freeMemory()
        return if (size !in 1..16_500_000 || free / 28 < size) null else zoom(frames, size + 1)
    }

    /** The frames of a far subject (JPEGs, one after another) as one picture; null when they cannot be read. */
    fun zoom(frames: List<ByteArray>, whole: Int = 0, step: (Int) -> Unit = {}): Bitmap? {
        if (frames.isEmpty()) return null
        // the enlarged part holds far fewer real pixels than the file: 8 megapixels keep all of them, small phones take less
        val rt = Runtime.getRuntime(); val free = rt.maxMemory() - rt.totalMemory() + rt.freeMemory()
        val most = if (whole > 0) whole else min(8_300_000L, free / 26).toInt().coerceAtLeast(1_500_000)
        fun read(j: ByteArray): Bitmap = Merge.decode(j, most * 4).let { b ->
            val k = sqrt(most.toFloat() / (b.width.toFloat() * b.height)); if (k >= 1f) b else Bitmap.createScaledBitmap(b, (b.width * k).toInt() and 1.inv(), (b.height * k).toInt() and 1.inv(), true).also { if (it !== b) b.recycle() } }
        // the sharpest frame is the one the others are laid on
        val sharp = frames.map { j -> runCatching { val b = Merge.decode(j, 1_200_000); val (t, n) = tiles(b); val (_, e) = DetailMath.measure(t, n); b.recycle(); e[0] + e[1] }.getOrDefault(0f) }
        val order = frames.indices.sortedByDescending { sharp[it] }.filter { sharp[it] >= sharp.max() * .45f }
        val b0 = read(frames[order[0]]); val w = b0.width; val h = b0.height
        val px = IntArray(w * h); b0.getPixels(px, 0, w, 0, 0, w, h)
        val noise = tiles(b0).let { (t, n) -> DetailMath.level(DetailMath.measure(t, n).first) }
        val pile = DetailMath.Pile(w, h, px, noise)
        order.drop(1).forEachIndexed { i, k ->
            step(i + 2)
            val b = runCatching { read(frames[k]) }.getOrNull() ?: return@forEachIndexed
            if (b.width == w && b.height == h) { b.getPixels(px, 0, w, 0, 0, w, h); pile.add(px) }
            b.recycle()
        }
        pile.result(px)
        val out = if (b0.isMutable) b0 else Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return if (whole > 0) out else far(out)
    }
}
