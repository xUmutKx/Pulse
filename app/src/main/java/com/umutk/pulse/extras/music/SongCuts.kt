package com.umutk.pulse.extras.music

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Where one song ends and the next begins, heard from the sound alone: its notes (the key), its colour, its beat and the quiet between two songs, second by second. */
internal class SongCuts {
    private val rate = SongPrint.RATE
    private val chroma = ArrayList<FloatArray>(); private val shape = ArrayList<FloatArray>(); private val loud = ArrayList<Float>(); private val quiet = ArrayList<Float>(); private val beat = ArrayList<Float>()
    private val sec = ShortArray(rate); private var fill = 0
    private var last = 0f
    val seconds get() = chroma.size

    fun feed(pcm: ShortArray, n: Int = pcm.size) { var i = 0; while (i < n) { val k = min(n - i, rate - fill); System.arraycopy(pcm, i, sec, fill, k); fill += k; i += k; if (fill == rate) { second(); fill = 0 } } }

    private val note = IntArray(2048) { val hz = it * rate / 4096f; if (hz < 65f || hz > 2100f) -1 else ((12 * log2(hz / 440f)).roundToInt() + 120) % 12 }
    private val band = IntArray(2048) { val hz = it * rate / 4096f; if (hz < 40f) -1 else min(9, (log2(hz / 40f) * 1.28f).toInt()) }
    private fun second() {
        val c = FloatArray(12); val s = FloatArray(10); val re = FloatArray(4096); val im = FloatArray(4096)
        for (w in 0 until 3) { val at = w * 5900; for (i in 0 until 4096) { re[i] = sec[at + i] / 32768f * (.5f - .5f * kotlin.math.cos(6.2831853f * i / 4096)); im[i] = 0f }; SongPrint.fft(re, im)
            for (k in 1 until 2048) { val m = sqrt(re[k] * re[k] + im[k] * im[k]); if (note[k] >= 0) c[note[k]] += m; if (band[k] >= 0) s[band[k]] += m * m } }
        // the sound's height every hundredth of a second, and how much it jumps: the beat
        var all = 0f; var low = Float.MAX_VALUE; var run = 0f
        for (h in 0 until 100) { var e = 0f; for (i in 0 until 160) { val v = sec[h * 160 + i] / 32768f; e += v * v }; e = sqrt(e / 160); all += e; run += e; if (h % 25 == 24) { low = min(low, run / 25); run = 0f }; val l = ln(e + 1e-3f); beat += max(0f, l - last); last = l }
        val t = sqrt(c.map { it * it }.sum()).coerceAtLeast(1e-6f); for (i in 0 until 12) c[i] /= t
        for (i in 0 until 10) s[i] = ln(s[i] + 1e-4f)
        chroma += c; shape += s; loud += all / 100; quiet += low }

    /** Beats a minute between two seconds, 0 when none is to be heard; halves and doubles are folded together. */
    private fun tempo(a: Int, b: Int): Float { val x = beat.subList(a * 100, b * 100); val n = x.size; if (n < 800) return 0f; val m = x.average().toFloat(); var best = 0f; var at = 0; var zero = 0f; for (v in x) zero += (v - m) * (v - m)
        for (lag in 33..80) { var s = 0f; var i = 0; while (i + lag < n) { s += (x[i] - m) * (x[i + lag] - m); i++ }; if (s > best) { best = s; at = lag } }
        return if (zero <= 0f || best / zero < .10f) 0f else 6000f / at }

    /** The seconds (from the first one heard) at which another song begins; none nearer to each other or to the ends than [apart] seconds. */
    fun cuts(apart: Int = 75): List<Int> { val n = chroma.size; if (n < apart * 2) return emptyList(); val score = FloatArray(n); val mean = loud.average().toFloat().coerceAtLeast(1e-4f)
        fun mid(l: List<FloatArray>, a: Int, b: Int): FloatArray { val o = FloatArray(l[0].size); for (i in a until b) for (k in o.indices) o[k] += l[i][k] / (b - a); return o }
        for (s in 12 until n - 12) { var best = 0f; for (w in intArrayOf(12, 40)) { val a = max(0, s - w); val b = min(n, s + w)
            val ca = mid(chroma, a, s - 1); val cb = mid(chroma, s + 1, b); var dot = 0f; var la = 0f; var lb = 0f; for (k in 0 until 12) { dot += ca[k] * cb[k]; la += ca[k] * ca[k]; lb += cb[k] * cb[k] }; val key = (1f - dot / sqrt(la * lb).coerceAtLeast(1e-6f)) * 5f
            val sa = mid(shape, a, s - 1); val sb = mid(shape, s + 1, b); val ma = sa.average().toFloat(); val mb = sb.average().toFloat(); var d = 0f; for (k in 0 until 10) d += abs(sa[k] - ma - sb[k] + mb) / 10
            best += (min(1f, key) + min(1f, d * .8f)) / 2 }
            var hush = 1f; for (i in max(0, s - 1)..min(n - 1, s)) hush = min(hush, quiet[i] / mean)
            score[s] = best + max(0f, 1f - hush * 3f) * .9f }
        // the places that could be one, the strongest of their neighbourhood; the beat says yes or no
        val avg = score.average().toFloat(); val dev = sqrt(score.map { (it - avg) * (it - avg) }.average()).toFloat().coerceAtLeast(.05f); val may = ArrayList<Int>(); val worth = ArrayList<Float>()
        for (s in apart until n - apart) { var v = score[s]; if (v < avg + .5f * dev || (max(0, s - 6)..min(n - 1, s + 6)).any { score[it] > v || score[it] == v && it < s }) continue
            val ta = tempo(max(0, s - 14), s - 1); val tb = tempo(s + 1, min(n, s + 14)); if (ta > 0f && tb > 0f) { val r = max(ta, tb) / min(ta, tb); v += if (r > 1.04f && abs(r - 1.5f) > .05f) .15f else -.15f }
            may += s; worth += (v - avg) / dev - 1.35f }
        // of these the set that is worth the most when a song is some three minutes long, seldom less than half or more than double that
        fun odd(len: Int): Float { val q = ln(len / 200f) / .5f; return q * q * .45f }
        val best = FloatArray(may.size); val from = IntArray(may.size) { -1 }
        for (k in may.indices) { best[k] = -odd(may[k]); for (p in 0 until k) { val l = may[k] - may[p]; if (l < apart) continue; val v = best[p] - odd(l); if (v > best[k]) { best[k] = v; from[k] = p } }; best[k] += worth[k] }
        var end = -1; var top = -odd(n); for (k in may.indices) { val v = best[k] - odd(n - may[k]); if (v > top) { top = v; end = k } }
        val out = ArrayList<Int>(); while (end >= 0) { out += may[end]; end = from[end] }
        // the quietest moment near by is the very cut
        return out.sorted().map { s -> (max(0, s - 2)..min(n - 1, s + 2)).minByOrNull { quiet[it] + abs(it - s) * mean * .02f } ?: s } }

    /** The quietest second. */
    fun hush(): Int = quiet.indices.minByOrNull { quiet[it] } ?: 0

    companion object {
        /** One piece that was listened to: where, and what it was (null: nobody knows it). */
        class Heard(val atMs: Long, val hit: SongPrint.Hit?)
        /** A song of the whole: where it begins, what it is (null: another, unknown song) and the last place it was heard at. */
        class Part(var fromMs: Long, val hit: SongPrint.Hit?, val firstMs: Long, var lastMs: Long)
        private fun same(a: SongPrint.Hit?, b: SongPrint.Hit?): Boolean { if (a == null || b == null) return a == null && b == null; fun k(h: SongPrint.Hit): String { return h.title.lowercase().replace(Regex("[(\\[].*"), "").filter { it.isLetterOrDigit() } }; return a.key == b.key || k(a) == k(b) && k(a).isNotEmpty() }
        /** Joins what was heard into songs. Something unknown (or heard wrongly once) between two pieces of one song belongs to it. */
        fun join(l: List<Heard>, stepMs: Long): List<Part> { val out = ArrayList<Part>(); var i = 0
            while (i < l.size) { val h = l[i].hit; var j = i; var k = i + 1; while (k < l.size && k - j <= 3) { if (same(h, l[k].hit)) { j = k } else if (h == null) { break }; k++ }
                val at = if (h == null) l[i].atMs else l.subList(i, j + 1).filter { same(h, it.hit) }.map { it.atMs - it.hit!!.atMs }.sorted().let { it[it.size / 2] }
                out += Part(at, h, l[i].atMs, l[j].atMs); i = j + 1 }
            // one unknown piece alone between two songs is only the seam
            out.removeAll { it.hit == null && it.lastMs == it.firstMs && out.size > 1 }
            for ((n, p) in out.withIndex()) { if (n == 0) { if (p.fromMs < 20_000L || p.hit == null) p.fromMs = 0L; continue }; val b = out[n - 1]; val lo = b.lastMs + 9_000L; if (p.hit == null) p.fromMs = min(p.firstMs, lo) else if (p.fromMs < lo || p.fromMs > p.firstMs) p.fromMs = -1L }
            return out }
    }
}
