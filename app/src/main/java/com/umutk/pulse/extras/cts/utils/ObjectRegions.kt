package com.umutk.pulse.extras.cts.utils

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Things on the captured screen that can be picked with one tap, like the phone's own Circle to Search marks them:
 * pictures, icons, cards, anything that stands out of the page's background. No model, no download: the capture is
 * shrunk, each pixel is compared with the page colour around it, the parts that differ are grown together and every
 * blob of a sensible size becomes a box (in the capture's own pixels).
 */
object ObjectRegions {
    private const val W = 180

    fun detect(src: Bitmap, textBoxes: List<Rect> = emptyList()): List<Rect> = runCatching {
        if (src.width < 8 || src.height < 8) return emptyList()
        val sc = W.toFloat() / src.width
        val h = max(8, (src.height * sc).toInt())
        val small = Bitmap.createScaledBitmap(if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src, W, h, true)
        val px = IntArray(W * h); small.getPixels(px, 0, W, 0, 0, W, h)
        if (small !== src) small.recycle()
        // the page colour: the most common shade (4 bits a channel)
        val hist = IntArray(4096)
        for (p in px) hist[((p shr 12) and 0xF00) or ((p shr 8) and 0xF0) or ((p shr 4) and 0xF)]++
        val bgKey = hist.indices.maxByOrNull { hist[it] } ?: 0
        val br = ((bgKey shr 8) and 0xF) * 17; val bgG = ((bgKey shr 4) and 0xF) * 17; val bb = (bgKey and 0xF) * 17
        // a pixel is "something" when it is far from the page colour or sits on a strong edge
        val mask = BooleanArray(W * h)
        for (y in 0 until h) for (x in 0 until W) {
            val i = y * W + x; val p = px[i]
            val r = (p shr 16) and 0xFF; val g = (p shr 8) and 0xFF; val b = p and 0xFF
            val dBg = abs(r - br) + abs(g - bgG) + abs(b - bb)
            var edge = 0
            if (x + 1 < W) { val q = px[i + 1]; edge = max(edge, abs(r - ((q shr 16) and 0xFF)) + abs(g - ((q shr 8) and 0xFF)) + abs(b - (q and 0xFF))) }
            if (y + 1 < h) { val q = px[i + W]; edge = max(edge, abs(r - ((q shr 16) and 0xFF)) + abs(g - ((q shr 8) and 0xFF)) + abs(b - (q and 0xFF))) }
            mask[i] = dBg > 90 || edge > 120
        }
        // text is picked word by word elsewhere: its boxes are cleared so lines of text don't become one big object
        textBoxes.forEach { t ->
            val l = (t.left * sc).toInt().coerceIn(0, W - 1); val r = (t.right * sc).toInt().coerceIn(0, W - 1)
            val tp = (t.top * sc).toInt().coerceIn(0, h - 1); val bt = (t.bottom * sc).toInt().coerceIn(0, h - 1)
            for (y in tp..bt) for (x in l..r) mask[y * W + x] = false
        }
        // close small gaps (two passes of a 3x3 grow)
        var m = mask
        repeat(2) {
            val n = BooleanArray(W * h)
            for (y in 0 until h) for (x in 0 until W) {
                if (m[y * W + x]) { for (dy in -1..1) for (dx in -1..1) { val yy = y + dy; val xx = x + dx; if (yy in 0 until h && xx in 0 until W) n[yy * W + xx] = true } }
            }
            m = n
        }
        // blobs
        val seen = BooleanArray(W * h); val out = ArrayList<Rect>()
        val stack = IntArray(W * h)
        val area = W * h
        for (start in 0 until area) {
            if (!m[start] || seen[start]) continue
            var sp = 0; stack[sp++] = start; seen[start] = true
            var minX = W; var minY = h; var maxX = 0; var maxY = 0; var count = 0
            while (sp > 0) {
                val i = stack[--sp]; val x = i % W; val y = i / W; count++
                minX = min(minX, x); maxX = max(maxX, x); minY = min(minY, y); maxY = max(maxY, y)
                if (x > 0) { val j = i - 1; if (m[j] && !seen[j]) { seen[j] = true; stack[sp++] = j } }
                if (x < W - 1) { val j = i + 1; if (m[j] && !seen[j]) { seen[j] = true; stack[sp++] = j } }
                if (y > 0) { val j = i - W; if (m[j] && !seen[j]) { seen[j] = true; stack[sp++] = j } }
                if (y < h - 1) { val j = i + W; if (m[j] && !seen[j]) { seen[j] = true; stack[sp++] = j } }
            }
            val bw = maxX - minX + 1; val bh = maxY - minY + 1; val boxArea = bw * bh
            if (boxArea < area * 0.006f || boxArea > area * 0.55f) continue
            if (bw < 8 || bh < 8) continue
            if (bw > bh * 6 || bh > bw * 6) continue // lines, bars
            if (count < boxArea * 0.25f) continue // a frame, not a thing
            out += Rect((minX / sc).toInt(), (minY / sc).toInt(), ((maxX + 1) / sc).toInt().coerceAtMost(src.width), ((maxY + 1) / sc).toInt().coerceAtMost(src.height))
        }
        // biggest first, at most 12, none inside an already kept one
        val kept = ArrayList<Rect>()
        out.sortedByDescending { it.width() * it.height() }.forEach { r -> if (kept.none { it.contains(r) } && kept.size < 12) kept += r }
        kept
    }.getOrDefault(emptyList())

    /**
     * The rectangle a tap lands in, like the phone's own Circle to Search: from the tapped point, the straight edges to the left, right,
     * above and below are looked for (card borders, a picture's frame, a button's outline), and the smallest box whose four sides are
     * really edges along their whole length is taken. A side may lie on the capture's border (a picture as wide as the screen).
     * Returns the box in the capture's own pixels, or null when nothing rectangular holds the point.
     */
    fun rectAt(src: Bitmap, tx: Int, ty: Int): Rect? = runCatching {
        if (src.width < 16 || src.height < 16) return null
        val rw = 360
        val sc = rw.toFloat() / src.width
        val rh = max(16, (src.height * sc).toInt())
        val small = Bitmap.createScaledBitmap(if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src, rw, rh, true)
        val px = IntArray(rw * rh); small.getPixels(px, 0, rw, 0, 0, rw, rh)
        if (small !== src) small.recycle()
        fun d(a: Int, b: Int) = abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)) + abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)) + abs((a and 0xFF) - (b and 0xFF))
        val th = 36
        // vertical edges (a change from column x to x+1) and horizontal ones (row y to y+1), widened by a pixel for slightly soft borders
        val ev = BooleanArray(rw * rh); val eh = BooleanArray(rw * rh)
        for (y in 0 until rh) for (x in 0 until rw) {
            val i = y * rw + x
            if (x + 1 < rw && d(px[i], px[i + 1]) > th) { ev[i] = true; ev[i + 1] = true }
            if (y + 1 < rh && d(px[i], px[i + rw]) > th) { eh[i] = true; eh[i + rw] = true }
        }
        // prefix sums: down each column of ev, along each row of eh
        val cs = IntArray(rw * (rh + 1)); for (x in 0 until rw) for (y in 0 until rh) cs[x * (rh + 1) + y + 1] = cs[x * (rh + 1) + y] + if (ev[y * rw + x]) 1 else 0
        val rs = IntArray(rh * (rw + 1)); for (y in 0 until rh) for (x in 0 until rw) rs[y * (rw + 1) + x + 1] = rs[y * (rw + 1) + x] + if (eh[y * rw + x]) 1 else 0
        fun colCov(c: Int, a: Int, b: Int): Float { val lo = a.coerceIn(0, rh); val hi = b.coerceIn(0, rh); if (hi <= lo) return 0f; return (cs[c * (rh + 1) + hi] - cs[c * (rh + 1) + lo]).toFloat() / (hi - lo) }
        fun rowCov(r: Int, a: Int, b: Int): Float { val lo = a.coerceIn(0, rw); val hi = b.coerceIn(0, rw); if (hi <= lo) return 0f; return (rs[r * (rw + 1) + hi] - rs[r * (rw + 1) + lo]).toFloat() / (hi - lo) }
        // a border is a line: edgy along it, smooth on at least one side of it (a photo's own texture is edgy everywhere and makes no sides)
        fun cC(c: Int, a: Int, b: Int) = colCov(c, a, b) - min(if (c >= 3) colCov(c - 3, a, b) else 0f, if (c + 3 < rw) colCov(c + 3, a, b) else 0f)
        fun rC(r: Int, a: Int, b: Int) = rowCov(r, a, b) - min(if (r >= 3) rowCov(r - 3, a, b) else 0f, if (r + 3 < rh) rowCov(r + 3, a, b) else 0f)
        val x0 = (tx * sc).toInt().coerceIn(1, rw - 2); val y0 = (ty * sc).toInt().coerceIn(1, rh - 2)
        val win = 10
        // candidate sides: the nearest columns/rows with an edge running through the tap's height/width; the capture's border is one too
        fun cands(range: IntProgression, ok: (Int) -> Boolean, border: Int): List<Int> {
            val out = ArrayList<Int>(); var skip = -9
            for (c in range) { if (out.size >= 7) break; if (abs(c - skip) <= 2) continue; if (ok(c)) { out += c; skip = c } }
            out += border; return out
        }
        val lefts = cands(x0 - 2 downTo 0, { cC(it, y0 - win, y0 + win) >= .6f }, 0)
        val rights = cands(x0 + 2 until rw, { cC(it, y0 - win, y0 + win) >= .6f }, rw - 1)
        val tops = cands(y0 - 2 downTo 0, { rC(it, x0 - win, x0 + win) >= .6f }, 0)
        val bottoms = cands(y0 + 2 until rh, { rC(it, x0 - win, x0 + win) >= .6f }, rh - 1)
        val minW = rw * .08f; val minH = rh * .035f; val maxArea = rw * rh * .6f
        var best: Rect? = null; var bestArea = Float.MAX_VALUE
        for (l in lefts) for (r in rights) {
            val w = r - l; if (w < minW) continue
            for (t in tops) for (b in bottoms) {
                val h = b - t; if (h < minH) continue
                val area = w.toFloat() * h; if (area > maxArea || area >= bestArea) continue
                if (w > h * 12 || h > w * 12) continue
                val bl = l == 0; val br = r == rw - 1; val bt = t == 0; val bb = b == rh - 1
                if ((if (bl) 1 else 0) + (if (br) 1 else 0) + (if (bt) 1 else 0) + (if (bb) 1 else 0) > 2) continue
                val need = .55f
                if (!bl && cC(l, t, b) < need) continue
                if (!br && cC(r, t, b) < need) continue
                if (!bt && rC(t, l, r) < need) continue
                if (!bb && rC(b, l, r) < need) continue
                best = Rect(l, t, r + 1, b + 1); bestArea = area
            }
        }
        best?.let { Rect((it.left / sc).toInt(), (it.top / sc).toInt(), (it.right / sc).toInt().coerceAtMost(src.width), (it.bottom / sc).toInt().coerceAtMost(src.height)) }
    }.getOrNull()

    /** The smallest box under a point, or null. */
    fun at(boxes: List<Rect>, x: Int, y: Int): Rect? = boxes.filter { it.contains(x, y) }.minByOrNull { it.width() * it.height() }
}
