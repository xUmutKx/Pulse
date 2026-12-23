package com.umutk.pulse.extras.notes

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** The reader of handwritten sums with its numbers from the app's files, loaded at the first "=". */
object MathPen {
    private var ink: MathInk? = null
    @Synchronized private fun reader(c: android.content.Context) = ink ?: MathInk(c.assets.open("notes/math.bin").use { it.readBytes() }).also { ink = it }
    /** The answer of the sum the last stroke finished, as strokes to add; empty when there is none. */
    fun answer(c: android.content.Context, all: List<InkStroke>, color: Int): List<InkStroke> {
        val pen = all.filter { it.kind == 0 && it.pts.isNotEmpty() }
        val a = pen.takeLast(2)
        // cheap first: the last two strokes must be the two lines of an "="
        if (a.size < 2 || a.any { st -> NotesInk.bounds(listOf(st))!!.let { it.width < 6f || it.height > it.width * .3f } }) return emptyList()
        val got = reader(c).solve(pen.takeLast(160).map { st -> FloatArray(st.pts.size * 2) { i -> if (i % 2 == 0) st.pts[i / 2].x else st.pts[i / 2].y } }) ?: return emptyList()
        val v = com.umutk.pulse.extras.keyboard.KbCalc.eval(got.sum) ?: return emptyList()
        val text = com.umutk.pulse.extras.keyboard.KbCalc.format(Math.round(v * 1e4) / 1e4)
        return MathInk.write(text, got.x, got.cy, got.h).flatten().map { s -> InkStroke(color, a.last().width, List(s.size / 2) { androidx.compose.ui.geometry.Offset(s[2 * it], s[2 * it + 1]) }) }
    }
}

/**
 * Handwritten sums: when an "=" is written at the end of a line, the strokes to its left are cut into signs, each is read by a small network of our own
 * (57 thousand numbers, trained on MNIST digits and drawn signs; assets/notes/math.bin) and the sum is worked out on the phone.
 * A stroke is x, y, x, y, … in the note's pixels. No Android here, so it can be tested on a computer.
 */
class MathInk(model: ByteArray) {
    private val w = ArrayList<FloatArray>()
    init {
        // eight blocks in the order of [read]: a length, a scale, then one signed byte per number
        val b = java.nio.ByteBuffer.wrap(model).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        while (b.remaining() >= 8) { val n = b.int; val s = b.float; w += FloatArray(n) { b.get() * s } }
    }

    class Box(val l: Float, val t: Float, val r: Float, val b: Float) {
        val w get() = r - l; val h get() = b - t; val cx get() = (l + r) / 2; val cy get() = (t + b) / 2
        operator fun plus(o: Box) = Box(min(l, o.l), min(t, o.t), max(r, o.r), max(b, o.b))
    }
    /** The answer: the sum as it was read, its value, and where to write it (left edge, middle line, digit height). */
    class Answer(val sum: String, val x: Float, val cy: Float, val h: Float)
    private class Sign(val c: Char, val p: Float, val box: Box)

    /** What the last stroke of [strokes] finished, or null when it is not the "=" of a sum that can be read with some certainty. */
    fun solve(strokes: List<FloatArray>): Answer? {
        if (strokes.size < 5) return null
        val bx = strokes.map { box(it) }
        val z = strokes.lastIndex; val e1 = bx[z]; val e2 = bx[z - 1]
        if (!flat(e1) || !flat(e2) || min(e1.w, e2.w) < max(e1.w, e2.w) * .5f) return null
        val eq = e1 + e2
        if (min(e1.r, e2.r) - max(e1.l, e2.l) < eq.w * .45f || abs(e1.cy - e2.cy) > eq.w * 1.1f || abs(e1.cy - e2.cy) < eq.w * .08f) return null
        // the line: strokes that follow each other to the left at the height of the "="
        var line = Box(eq.l, eq.cy - eq.w * .55f, eq.l, eq.cy + eq.w * .55f); val take = HashSet<Int>()
        while (true) {
            val k = (0 until z - 1).filter { it !in take && bx[it].cx < eq.l && bx[it].b >= eq.cy - max(eq.w, line.h * .5f) && bx[it].t <= eq.cy + max(eq.w, line.h * .5f) && bx[it].h < eq.w * 9 }
                .maxByOrNull { bx[it].r } ?: break
            val b = bx[k]
            if (line.l - b.r > max(line.h, eq.w) * 1.7f) break
            take += k; line = if (take.size == 1) Box(b.l, min(b.t, eq.cy - eq.w * .3f), eq.l, max(b.b, eq.cy + eq.w * .3f)) else line + b
        }
        if (take.isEmpty()) return null
        // a fraction: what stands over and under a bar of this line comes too
        for (k in take.toList()) if (flat(bx[k])) {
            val over = near(bx, bx[k], z - 1, true, eq.w * 1.6f); val under = near(bx, bx[k], z - 1, false, eq.w * 1.6f)
            if (over.isNotEmpty() && under.isNotEmpty()) take += over + under
        }
        val ids = take.sorted()
        val tall = ids.map { bx[it] }.filter { !flat(it) }.map { it.h }.sorted()
        if (tall.isEmpty()) return null
        val h = tall[tall.size / 2].let { m -> tall.filter { it > m * .45f }.let { l -> l[l.size / 2] } }
        val (sum, p) = text(ids.map { strokes[it] }, h, 0) ?: return null
        if (p < .4f || sum.none { it.isDigit() } || sum.length < 2 || sum.none { it in "+-*/^(" }) return null
        return Answer(sum, eq.r + h * .4f, eq.cy, h.coerceIn(eq.w * .7f, eq.w * 4))
    }

    private fun near(bx: List<Box>, bar: Box, until: Int, over: Boolean, h: Float): List<Int> {
        val out = ArrayList<Int>()
        for (i in 0 until until) { val b = bx[i]
            if (b === bar || b.cx < bar.l - bar.w * .1f || b.cx > bar.r + bar.w * .1f || flat(b) && b.w > bar.w * .7f) continue
            val gap = if (over) bar.t - b.b else b.t - bar.b
            if ((if (over) b.cy < bar.cy else b.cy > bar.cy) && gap < h * 1.1f && b.h < bar.w * 3.5f) out += i }
        return out
    }

    /** The signs of [s] written in a row, as a sum, with the certainty of the worst one. */
    private fun text(s: List<FloatArray>, h: Float, deep: Int): Pair<String, Float>? {
        if (s.isEmpty() || s.size > 60 || deep > 3) return null
        val bx = s.map { box(it) }
        // the longest bar with something over and under it (and those are not the two dots of a ÷)
        val bar = s.indices.filter { flat(bx[it]) }.sortedByDescending { bx[it].w }.firstOrNull { k ->
            val o = near(bx, bx[k], s.size, true, h); val u = near(bx, bx[k], s.size, false, h)
            o.any { size(bx[it]) > h * .3f } && u.any { size(bx[it]) > h * .3f }
        }
        if (bar != null) {
            val o = near(bx, bx[bar], s.size, true, h); val u = near(bx, bx[bar], s.size, false, h); val inside = (o + u + bar).toSet()
            val left = s.indices.filter { it !in inside && bx[it].cx < bx[bar].cx }; val right = s.indices.filter { it !in inside && bx[it].cx >= bx[bar].cx }
            val parts = listOf(left, o, u, right).map { g -> if (g.isEmpty()) "" to 1f else text(g.map { s[it] }, h, deep + 1) ?: return null }
            return (parts[0].first + "((" + parts[1].first + ")/(" + parts[2].first + "))" + parts[3].first) to parts.minOf { it.second }
        }
        val ord = s.indices.sortedBy { bx[it].cx }; val n = ord.size
        // the best way to cut the row into signs of one to four strokes
        val best = FloatArray(n + 1) { -1e9f }; val from = IntArray(n + 1); val sign = arrayOfNulls<Sign>(n + 1); best[0] = 0f
        for (i in 0 until n) { if (best[i] < -1e8f) continue
            for (k in 1..min(4, n - i)) {
                val g = (i until i + k).map { ord[it] }; val b = g.map { bx[it] }.reduce(Box::plus)
                if (k > 1 && (b.w > h * 1.9f || b.h > h * 1.9f)) break
                val a = read(g.map { s[it] }, b, h) ?: continue
                var c = ln(max(a.p, 1e-6f)) - .15f
                if (k > 1) {
                    // the strokes of one sign touch each other; only = ÷ and the roof of a 5 may stand a little apart
                    val gap = (1 until k).maxOf { q -> (0 until q).minOf { dist(s[g[q]], s[g[it]]) } } / h
                    if (a.c != ':' && g.any { size(bx[it]) < h * .13f }) c -= 4f   // a point is a sign of its own, except in a ÷
                    if (a.c !in "=:") c -= max(0f, gap - (if (a.c == '5') .24f else .12f)) * 25f
                }
                // two signs whose strokes cross are most likely one
                if (i > 0) { val cross = (from[i] until i).any { q -> g.any { dist(s[ord[q]], s[it]) < h * .05f } }; if (cross) c -= 5f
                    // and signs of a row stand beside each other, not over each other
                    val o = (from[i] until i).map { bx[ord[it]] }.reduce(Box::plus); val lap = (min(o.r, b.r) - max(o.l, b.l)) / max(min(o.w, b.w), h * .12f)
                    if (lap > .35f) c -= (lap - .35f) * 9f }
                if (best[i] + c > best[i + k]) { best[i + k] = best[i] + c; from[i + k] = i; sign[i + k] = a }
            }
        }
        if (best[n] < -1e8f) return null
        val row = ArrayList<Sign>(); var i = n
        while (i > 0) { row.add(0, sign[i]!!); i = from[i] }
        val out = StringBuilder(); var up = false; var base: Box? = null
        for ((q, g) in row.withIndex()) {
            // a slash with no number on one of its sides is a slanted one
            fun edge(o: Sign?, signs: String) = o == null || o.c in signs
            val c = when (if (g.c == '/' && (edge(row.getOrNull(q - 1), "+-x:/(") || edge(row.getOrNull(q + 1), "+-x:/)"))) '1' else g.c) { 'x' -> '*'; ':' -> '/'; '=' -> return null; '/' -> '/'; else -> if (g.c == '/') '1' else g.c }
            // a small digit standing high beside a number or a bracket is its power
            val b = base; val high = b != null && c.isDigit() && g.box.h < b.h * .75f && g.box.b < b.cy + b.h * .12f && g.box.t < b.t + b.h * .2f && (out.last().isDigit() || out.last() == ')' || up)
            if (high && !up) { out.append("^("); up = true } else if (!high && up && c != '.') { out.append(')'); up = false }
            // (2)(3) and 2(3) are multiplied
            if (c == '(' && out.isNotEmpty() && (out.last().isDigit() || out.last() == ')')) out.append('*')
            if (c.isDigit() && out.isNotEmpty() && out.last() == ')') out.append('*')
            out.append(c); if (!high && (c.isDigit() || c == ')')) base = g.box
            if (q == row.lastIndex && up) out.append(')')
        }
        return out.toString() to row.minOf { it.p }
    }

    private fun read(g: List<FloatArray>, b: Box, h: Float): Sign? {
        if (size(b) < h * .2f) return if (g.size == 1) Sign('.', .9f, b) else null
        if (g.size == 1 && flat(b)) return Sign('-', .97f, b)
        val p = guess(draw(g, b)); var k = 0; for (i in p.indices) if (p[i] > p[k]) k = i
        return Sign(SIGNS[k], p[k], b)
    }

    /** The network: two strided convolutions and two full layers. */
    fun guess(im: FloatArray): FloatArray {
        fun conv(x: FloatArray, n: Int, c: Int, k: Int, w: FloatArray, bias: FloatArray): FloatArray {
            val o = bias.size; val m = (n - k) / 2 + 1; val out = FloatArray(m * m * o)
            for (y in 0 until m) for (u in 0 until m) { val at = (y * m + u) * o
                for (q in 0 until o) out[at + q] = bias[q]
                for (ch in 0 until c) for (j in 0 until k) for (i in 0 until k) { val v = x[((y * 2 + j) * n + u * 2 + i) * c + ch]
                    if (v != 0f) { val r = ((ch * k + j) * k + i) * o; for (q in 0 until o) out[at + q] += v * w[r + q] } }
                for (q in 0 until o) if (out[at + q] < 0f) out[at + q] = 0f }
            return out
        }
        fun full(x: FloatArray, w: FloatArray, bias: FloatArray): FloatArray { val o = bias.copyOf(); for (i in x.indices) { val v = x[i]; if (v != 0f) for (q in o.indices) o[q] += v * w[i * o.size + q] }; return o }
        val f = conv(conv(im, 28, 1, 5, w[0], w[1]), 12, 16, 3, w[2], w[3])
        val d = full(f, w[4], w[5]).also { for (i in it.indices) if (it[i] < 0f) it[i] = 0f }
        val o = full(d, w[6], w[7]); val top = o.maxOrNull()!!; var sum = 0f
        for (i in o.indices) { o[i] = exp(o[i] - top); sum += o[i] }
        for (i in o.indices) o[i] /= sum
        return o
    }

    companion object {
        const val SIGNS = "0123456789+-x:=()/"
        fun box(s: FloatArray): Box { var l = s[0]; var t = s[1]; var r = l; var b = t; var i = 0
            while (i + 1 < s.size) { l = min(l, s[i]); r = max(r, s[i]); t = min(t, s[i + 1]); b = max(b, s[i + 1]); i += 2 }; return Box(l, t, r, b) }
        private fun size(b: Box) = max(b.w, b.h)
        private fun flat(b: Box) = b.w > 6f && b.h < b.w * .3f
        private fun seg(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float { val dx = bx - ax; val dy = by - ay; val l = dx * dx + dy * dy
            val t = if (l == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / l).coerceIn(0f, 1f); return hypot(px - ax - t * dx, py - ay - t * dy) }
        /** The smallest distance between two strokes. */
        private fun dist(a: FloatArray, b: FloatArray): Float { var m = Float.MAX_VALUE
            fun one(p: FloatArray, q: FloatArray) { val sp = max(1, p.size / 2 / 40); for (i in 0 until p.size / 2 step sp) { if (q.size == 2) m = min(m, hypot(p[2 * i] - q[0], p[2 * i + 1] - q[1])); for (j in 0 until q.size / 2 - 1) m = min(m, seg(p[2 * i], p[2 * i + 1], q[2 * j], q[2 * j + 1], q[2 * j + 2], q[2 * j + 3])) } }
            one(a, b); one(b, a); return m }
        /** A sign as the network saw them: its longer side 20 of 28 points, the ink's middle in the middle. */
        fun draw(g: List<FloatArray>, b: Box, pen: Float = 2.3f): FloatArray {
            val k = 20f / max(size(b), 1e-3f); val im = FloatArray(784); val reach = pen / 2 + .5f
            for (s in g) for (j in 0 until max(1, s.size / 2 - 1)) {
                val ax = (s[2 * j] - b.cx) * k + 13.5f; val ay = (s[2 * j + 1] - b.cy) * k + 13.5f; val e = if (s.size > 2) 2 * j + 2 else 2 * j
                val bx = (s[e] - b.cx) * k + 13.5f; val by = (s[e + 1] - b.cy) * k + 13.5f
                for (y in floor(min(ay, by) - reach).toInt().coerceAtLeast(0)..(max(ay, by) + reach + 1).toInt().coerceAtMost(27)) for (x in floor(min(ax, bx) - reach).toInt().coerceAtLeast(0)..(max(ax, bx) + reach + 1).toInt().coerceAtMost(27)) {
                    val v = (reach - seg(x.toFloat(), y.toFloat(), ax, ay, bx, by)).coerceIn(0f, 1f); if (v > im[y * 28 + x]) im[y * 28 + x] = v }
            }
            var t = 0f; var mx = 0f; var my = 0f
            for (i in 0 until 784) { t += im[i]; mx += im[i] * (i % 28); my += im[i] * (i / 28) }
            val dx = floor(14f - mx / t).toInt(); val dy = floor(14f - my / t).toInt(); val out = FloatArray(784)
            for (y in 0 until 28) for (x in 0 until 28) { val u = x - dx; val v = y - dy; if (u in 0..27 && v in 0..27) out[y * 28 + x] = im[v * 28 + u] }
            return out
        }

        // the answer is written by hand too: each digit as lines in a box one high, y down
        private val GLYPH = mapOf(
            '0' to "30,0 12,12 5,40 6,70 18,95 34,100 50,88 58,60 56,30 46,8 30,0", '1' to "10,24 34,0 33,100", '2' to "6,24 14,6 32,0 50,8 54,26 44,48 6,98 6,99 60,97", '3' to "8,8 30,0 50,10 50,30 26,46 26,47 50,56 57,76 42,96 20,100 4,88",
            '4' to "38,0 5,64 60,62|44,34 42,100", '5' to "54,1 14,3 9,42 30,37 52,50 56,74 40,96 20,100 4,90", '6' to "46,0 20,24 6,60 12,90 32,100 52,88 55,66 38,52 18,58 8,72", '7' to "4,4 58,2 26,100", '8' to "46,14 28,0 12,12 16,32 44,54 56,78 42,98 20,98 6,80 16,56 42,34 46,14",
            '9' to "52,20 34,2 14,10 8,32 22,48 44,42 53,20 50,60 40,100", '-' to "6,54 46,52", '.' to "8,95 12,99")
        /** [text] as strokes of height [h], starting at [x] with its middle at [cy]. */
        fun write(text: String, x: Float, cy: Float, h: Float): List<List<FloatArray>> {
            var at = x
            return text.mapNotNull { c -> val g = GLYPH[c] ?: return@mapNotNull null
                val st = g.split('|').map { s -> s.split(' ').flatMap { it.split(',') }.map { it.toFloat() / 100f }.let { v -> FloatArray(v.size) { i -> if (i % 2 == 0) at + v[i] * h else cy + (v[i] - .5f) * h } } }
                at += h * (when (c) { '1' -> .5f; '.' -> .28f; '-' -> .62f; else -> .76f }); st }
        }
    }
}
