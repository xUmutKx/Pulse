package com.umutk.pulse

/*
 * The dark copy of a page (PDF, or slides saved as PDF): only on the screen, never saved.
 *
 * Every pixel is turned by what lies UNDER it, not by itself alone: writing on light paper is turned (paper to black, ink to light, one falling curve, so what was darker is always lighter
 * and nothing meets its own ground in the middle); a coloured or dark box keeps its colours together with the writing on it, whatever that is; photographs stay as they are.
 * Before, writing on a mid-coloured box could be turned while the box was kept (white on white).
 */
internal object OfficeDark {
    /** The new lightness for each lightness on light paper: it only falls. */
    val LUT = IntArray(256) { l ->
        when {
            l < 64 -> 242 - l * 26 / 64
            l < 160 -> 216 - (l - 64) * 82 / 96
            else -> (134.0 * Math.pow((255 - l) / 95.0, 2.0)).toInt().coerceIn(0, 255)
        }
    }

    private const val NONE = 0; private const val PAPER = 1; private const val BOX = 2; private const val NIGHT = 3; private const val PHOTO = 4

    private const val G = 30 // so much of a cell must be grain
    fun lum(c: Int) = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 151 + (c and 255) * 28) shr 8
    private fun chroma(c: Int): Int { val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; return maxOf(r, g, b) - minOf(r, g, b) }
    private fun gap(a: Int, b: Int) = maxOf(Math.abs((a shr 16 and 255) - (b shr 16 and 255)), Math.abs((a shr 8 and 255) - (b shr 8 and 255)), Math.abs((a and 255) - (b and 255)))

    /** A colour on light paper, as the dark copy shows it. */
    fun of(c: Int): Int { val l = lum(c).coerceIn(0, 255); val n = LUT[l]; if (n < 26 && chroma(c) < 60) return 0xFF000000.toInt(); return shift(c, n - l) }
    private fun shift(c: Int, d: Int) = 0xFF000000.toInt() or (((c shr 16 and 255) + d).coerceIn(0, 255) shl 16) or (((c shr 8 and 255) + d).coerceIn(0, 255) shl 8) or ((c and 255) + d).coerceIn(0, 255)

    private fun sort(c: Int): Int { val l = lum(c); return if (l >= 166) PAPER else if (l < 60 && chroma(c) < 40) NIGHT else BOX }

    fun turn(px: IntArray, w: Int, h: Int) {
        if (w < 16 || h < 16) return
        for (i in px.indices) { val c = px[i]; val a = c ushr 24; if (a < 255) { // see-through is white paper
            val k = 255 * (255 - a); px[i] = 0xFF000000.toInt() or ((((c shr 16 and 255) * a + k) / 255) shl 16) or ((((c shr 8 and 255) * a + k) / 255) shl 8) or (((c and 255) * a + k) / 255) } }
        val s = (w / 140).coerceIn(4, 18); val cw = (w + s - 1) / s; val ch = (h + s - 1) / s; val n = cw * ch
        // ---- the flat cells and their colour, and how much of each cell is drawing (runs of one colour) rather than a photograph's grain
        val flat = BooleanArray(n); val tint = IntArray(n); val pure = BooleanArray(n); val grain = IntArray(n)
        for (cy in 0 until ch) for (cx in 0 until cw) {
            val x0 = cx * s; val y0 = cy * s; val x1 = minOf(w, x0 + s); val y1 = minOf(h, y0 + s); val m = px[(y0 + y1) / 2 * w + (x0 + x1) / 2]; var even = true; var same = true; var rough = 0; var all = 0
            for (y in y0 until y1) for (x in x0 until x1) { val c = px[y * w + x]; if (c != m) { same = false; if (even && gap(c, m) > 9) even = false }
                if (x > 0 && y > 0) { all++; if (gap(c, px[y * w + x - 1]) > 1 && gap(c, px[y * w - w + x]) > 1) rough++ } }
            val k = cy * cw + cx; flat[k] = even; tint[k] = m; pure[k] = same; grain[k] = if (all == 0) 0 else rough * 100 / all
        }
        // ---- photographs: large areas of grain; a rectangle once most of its box is grain
        val kind = IntArray(n); val stack = IntArray(n); val seen = BooleanArray(n)
        fun flood(k0: Int, into: ArrayList<Int>, ok: (Int, Int) -> Boolean) { into.clear(); var sp = 0; stack[sp++] = k0; seen[k0] = true
            while (sp > 0) { val k = stack[--sp]; into.add(k); val x = k % cw
                fun go(j: Int) { if (!seen[j] && ok(k, j)) { seen[j] = true; stack[sp++] = j } }
                if (x > 0) go(k - 1); if (x < cw - 1) go(k + 1); if (k >= cw) go(k - cw); if (k + cw < n) go(k + cw) } }
        val group = ArrayList<Int>()
        // grain with small calm spots in it counts as one area
        val raw = BooleanArray(n) { grain[it] >= G }
        for (y in 1 until ch - 1) for (x in 1 until cw - 1) { val k = y * cw + x; if (raw[k]) continue; var m = 0; for (b in -1..1) for (a in -1..1) if (raw[k + b * cw + a]) m++; if (m >= 3 && !(flat[k] && lum(tint[k]) > 235)) grain[k] = G }
        for (k0 in 0 until n) if (!seen[k0] && grain[k0] >= G) {
            flood(k0, group) { _, j -> grain[j] >= G }
            if (group.size < 36) continue
            var a = cw; var b = 0; var c = ch; var d = 0; var deep = 0
            for (k in group) { val x = k % cw; val y = k / cw; a = minOf(a, x); b = maxOf(b, x); c = minOf(c, y); d = maxOf(d, y); if (x in 1 until cw - 1 && y in 1 until ch - 1 && grain[k - 1] >= G && grain[k + 1] >= G && grain[k - cw] >= G && grain[k + cw] >= G) deep++ }
            if (b - a < 5 || d - c < 5 || deep * 3 < group.size) continue // lines of small writing are thin; a picture is solid
            if (group.size * 100 >= (b - a + 1) * (d - c + 1) * 50) for (y in c..d) for (x in a..b) kind[y * cw + x] = PHOTO else for (k in group) kind[k] = PHOTO
        }
        // the calm parts of a photograph (sky, a wall) joined to it: cells it closes in on three sides or more
        repeat(6) { for (y in 1 until ch - 1) for (x in 1 until cw - 1) { val k = y * cw + x; if (kind[k] == NONE && !flat[k] && (if (kind[k - 1] == PHOTO) 1 else 0) + (if (kind[k + 1] == PHOTO) 1 else 0) + (if (kind[k - cw] == PHOTO) 1 else 0) + (if (kind[k + cw] == PHOTO) 1 else 0) >= 3) kind[k] = PHOTO } }
        // ---- the grounds: flat cells of nearly one colour side by side, thick enough not to be the stroke of a letter
        java.util.Arrays.fill(seen, false); val ground = IntArray(n)
        val mark = BooleanArray(n)
        for (k0 in 0 until n) if (!seen[k0] && flat[k0] && kind[k0] != PHOTO) {
            flood(k0, group) { i, j -> flat[j] && kind[j] != PHOTO && gap(tint[i], tint[j]) <= 7 }
            if (group.size < 12) continue
            for (k in group) mark[k] = true
            // the smooth sky of a photograph: never one exact colour, and it lies along the picture
            var by = 0; var exact = 0; for (k in group) { val x = k % cw; if (pure[k]) exact++; if (x > 0 && kind[k - 1] == PHOTO || x < cw - 1 && kind[k + 1] == PHOTO || k >= cw && kind[k - cw] == PHOTO || k + cw < n && kind[k + cw] == PHOTO) by++ }
            if (by >= 6 && exact * 2 < group.size) { for (k in group) { kind[k] = PHOTO; mark[k] = false }; continue }
            var core = false; for (k in group) { val x = k % cw; val y = k / cw; if (x + 2 < cw && y + 2 < ch && mark[k + 1] && mark[k + 2] && mark[k + cw] && mark[k + cw + 1] && mark[k + cw + 2] && mark[k + 2 * cw] && mark[k + 2 * cw + 1] && mark[k + 2 * cw + 2]) { core = true; break } }
            if (core) for (k in group) { kind[k] = sort(tint[k]); ground[k] = tint[k] }
            for (k in group) mark[k] = false
        }
        // ---- every other cell learns the grounds round it: up to four from the cells near by, else the nearest one there is
        val near = IntArray(n * 4); val many = IntArray(n)
        for (cy in 0 until ch) for (cx in 0 until cw) { val k = cy * cw + cx; if (kind[k] in PAPER..NIGHT) continue; var m = 0
            for (y in maxOf(0, cy - 2)..minOf(ch - 1, cy + 2)) for (x in maxOf(0, cx - 2)..minOf(cw - 1, cx + 2)) { val j = y * cw + x; if (kind[j] !in PAPER..NIGHT || m > 3 || ground[j] == 0) continue; var new = true; for (o in 0 until m) if (gap(near[k * 4 + o], ground[j]) < 10) new = false; if (new) near[k * 4 + m++] = ground[j] }
            many[k] = m }
        val was = kind.copyOf(); val q = IntArray(n); var qh = 0; var qt = 0
        for (k in 0 until n) if (kind[k] in PAPER..NIGHT) q[qt++] = k
        while (qh < qt) { val k = q[qh++]; val x = k % cw
            fun go(j: Int) { if (kind[j] == NONE) { kind[j] = kind[k]; ground[j] = ground[k]; q[qt++] = j } }
            if (x > 0) go(k - 1); if (x < cw - 1) go(k + 1); if (k >= cw) go(k - cw); if (k + cw < n) go(k + cw) }
        for (k in 0 until n) if (kind[k] == NONE) { kind[k] = PAPER; ground[k] = 0xFFFFFFFF.toInt() }
        // ---- the pixels
        for (y in 0 until h) { val row = y / s * cw; for (x in 0 until w) { val k = row + x / s; val i = y * w + x; val c = px[i]; var t = kind[k]; var g = ground[k]
            // where grounds meet, a pixel goes with the one it looks like; at a picture's edge only the paper itself is taken
            if (many[k] > 0 && was[k] !in PAPER..NIGHT) { var best = if (t == PHOTO) 12 else 999; for (o in 0 until many[k]) { val v = near[k * 4 + o]; val d = gap(c, v); if (d < best) { best = d; g = v; t = sort(v) } } }
            if (t == PHOTO) continue
            when (t) {
                PAPER -> { val gl = lum(g); val l = lum(c)
                    // light writing on a light box (white on pale green) stays the lighter of the two
                    if (gl < 238 && l > gl + 6) { val a = LUT[gl.coerceIn(0, 255)]; val f = ((l - gl) / (255f - gl)).coerceIn(0f, 1f); px[i] = shift(c, (a + (238 - a) * f).toInt() - l) } else px[i] = of(c) }
                NIGHT -> { val l = lum(c); if (l < 60 && chroma(c) < 40) px[i] = 0xFF000000.toInt() }
            } } }
    }
}
