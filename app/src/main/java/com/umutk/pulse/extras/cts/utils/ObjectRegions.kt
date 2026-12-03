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

    /** The smallest box under a point, or null. */
    fun at(boxes: List<Rect>, x: Int, y: Int): Rect? = boxes.filter { it.contains(x, y) }.minByOrNull { it.width() * it.height() }
}
