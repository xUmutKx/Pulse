package com.umutk.pulse.extras.cts.utils

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

/** A picture as its pixels (0xAARRGGBB), so that the reading knows nothing of Android and can be tried on a computer. */
internal class Pix(val px: IntArray, val w: Int, val h: Int) {
    /** The part from ([l], [t]) to ([r], [b]) at [tw] by [th], each new point the mean of what it covers (or between its neighbours when it grows). */
    fun part(l: Int, t: Int, r: Int, b: Int, tw: Int, th: Int): IntArray {
        val out = IntArray(tw * th); val sx = (r - l) / tw.toFloat(); val sy = (b - t) / th.toFloat(); val nx = min(4, max(1, Math.round(sx))); val ny = min(4, max(1, Math.round(sy)))
        for (y in 0 until th) for (x in 0 until tw) { var cr = 0f; var cg = 0f; var cb = 0f
            for (j in 0 until ny) for (i in 0 until nx) { val fx = l + (x + (i + .5f) / nx) * sx - .5f; val fy = t + (y + (j + .5f) / ny) * sy - .5f; val x0 = fx.toInt().coerceIn(0, w - 1); val y0 = fy.toInt().coerceIn(0, h - 1); val x1 = min(w - 1, x0 + 1); val y1 = min(h - 1, y0 + 1); val ax = (fx - x0).coerceIn(0f, 1f); val ay = (fy - y0).coerceIn(0f, 1f)
                fun add(p: Int, k: Float) { cr += (p shr 16 and 255) * k; cg += (p shr 8 and 255) * k; cb += (p and 255) * k }
                add(px[y0 * w + x0], (1 - ax) * (1 - ay)); add(px[y0 * w + x1], ax * (1 - ay)); add(px[y1 * w + x0], (1 - ax) * ay); add(px[y1 * w + x1], ax * ay) }
            val n = nx * ny; out[y * tw + x] = ((cr / n).toInt() shl 16) or ((cg / n).toInt() shl 8) or (cb / n).toInt() }
        return out
    }
}

/** A word or a letter read from a line: where it begins and ends along the line (0..1). */
internal class ReadWord(val text: String, val from: Float, val to: Float)
internal class ReadLine(val words: List<ReadWord>, val conf: Float) { val text get() = words.joinToString(" ") { it.text } }

/** Finds the lines of text of a picture (PP-OCRv5's detector). */
internal class LineFinder(private val s: OrtSession) {
    /** Boxes in picture pixels: left, top, right, bottom. */
    fun find(p: Pix, side: Int = 1280): List<FloatArray> {
        val k = min(1f, side / max(p.w, p.h).toFloat()); val w = max(32, Math.round(p.w * k / 32f) * 32); val h = max(32, Math.round(p.h * k / 32f) * 32); val q = p.part(0, 0, p.w, p.h, w, h); val n = w * h; val f = FloatArray(3 * n)
        for (i in 0 until n) { val c = q[i]; f[i] = ((c and 255) / 255f - .485f) / .229f; f[n + i] = ((c shr 8 and 255) / 255f - .456f) / .224f; f[2 * n + i] = ((c shr 16 and 255) / 255f - .406f) / .225f }
        val map = FloatArray(n); OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(f), longArrayOf(1, 3, h.toLong(), w.toLong())).use { t -> s.run(mapOf(s.inputNames.first() to t)).use { r -> (r[0] as OnnxTensor).floatBuffer.get(map) } }
        // each patch of the map that is text, as one box; it is grown a little, for the map draws text thinner than it is
        val seen = BooleanArray(n); val stack = IntArray(n); val out = ArrayList<FloatArray>()
        for (at in 0 until n) { if (seen[at] || map[at] < .3f) continue; var top = 0; stack[top++] = at; seen[at] = true; var l = w; var t = h; var r = 0; var b = 0; var sum = 0f; var many = 0
            while (top > 0) { val c = stack[--top]; val x = c % w; val y = c / w; l = min(l, x); r = max(r, x); t = min(t, y); b = max(b, y); sum += map[c]; many++
                fun go(o: Int) { if (!seen[o] && map[o] >= .3f) { seen[o] = true; stack[top++] = o } }
                if (x > 0) go(c - 1); if (x < w - 1) go(c + 1); if (y > 0) go(c - w); if (y < h - 1) go(c + w) }
            val bw = r - l + 1f; val bh = b - t + 1f; if (many < 12 || bh < 3 || bw < 3 || sum / many < .55f) continue
            val o = bw * bh * 1.5f / (2 * (bw + bh)); val fx = p.w / w.toFloat(); val fy = p.h / h.toFloat(); out += floatArrayOf(max(0f, (l - o) * fx), max(0f, (t - o) * fy), min(p.w.toFloat(), (r + 1 + o) * fx), min(p.h.toFloat(), (b + 1 + o) * fy)) }
        return out.sortedBy { it[1] }
    }
}

/** Reads one line of text (PP-OCRv5's reader of one alphabet). [chars]: what each of its answers stands for, 0 is nothing. */
internal class LineReader(private val s: OrtSession, private val chars: List<String>) {
    fun read(p: Pix, l: Int, t: Int, r: Int, b: Int): ReadLine? {
        val h = 48; val w = ((r - l).toFloat() / (b - t) * h).toInt().coerceIn(16, 3200); val q = p.part(l, t, r, b, w, h); val n = w * h; val f = FloatArray(3 * n)
        for (i in 0 until n) { val c = q[i]; f[i] = (c and 255) / 127.5f - 1f; f[n + i] = (c shr 8 and 255) / 127.5f - 1f; f[2 * n + i] = (c shr 16 and 255) / 127.5f - 1f }
        OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(f), longArrayOf(1, 3, h.toLong(), w.toLong())).use { x -> s.run(mapOf(s.inputNames.first() to x)).use { res ->
            val o = res[0] as OnnxTensor; val sh = o.info.shape; val steps = sh[1].toInt(); val many = sh[2].toInt(); val v = FloatArray(steps * many); o.floatBuffer.get(v)
            val text = ArrayList<String>(); val at = ArrayList<Float>(); var last = 0; var sum = 0f
            for (i in 0 until steps) { var bi = 0; var bv = v[i * many]; for (k in 1 until many) { val a = v[i * many + k]; if (a > bv) { bv = a; bi = k } }
                if (bi != 0 && bi != last && bi < chars.size) { text += chars[bi]; at += (i + .5f) / steps; sum += bv }; last = bi }
            return if (text.isEmpty()) null else ReadLine(words(text, at), sum / text.size) } }
    }

    companion object {
        /** Alphabets without spaces between words: each letter stands alone, so that a part of a sentence can be picked. */
        fun dense(c: Char) = c in '\u3000'..'\u30FF' || c in '\u3400'..'\u4DBF' || c in '\u4E00'..'\u9FFF' || c in '\uF900'..'\uFAFF'
        /** Two neighbours written with no space between them. */
        fun joins(a: Char, b: Char) = dense(a) && dense(b) || dense(a) && b in "，！？：；）" || dense(b) && a in "，！？：；（"
        fun rtl(c: Char) = c in '\u0590'..'\u08FF' || c in '\uFB1D'..'\uFDFF' || c in '\uFE70'..'\uFEFF'
        /** Letters that are not of the Latin alphabet. */
        fun other(c: Char) = c.isLetter() && c.code > 0x024F && c !in '\u1E00'..'\u1EFF' && c !in '\uFF00'..'\uFF5E'
        fun share(s: String): Float { val n = s.count { it.isLetter() }; return if (n == 0) 0f else s.count { other(it) } / n.toFloat() }

        /** The letters put together into words, each with its place; right-to-left words, which come as they stand on the line, are turned to how they are written. */
        fun words(text: List<String>, at: List<Float>): List<ReadWord> {
            val half = if (at.size < 2) .5f else ((at.last() - at.first()) / (at.size - 1)).coerceAtLeast(.002f) * .6f; val out = ArrayList<ReadWord>(); var i = 0
            while (i < text.size) { if (text[i].isBlank()) { i++; continue }
                if (text[i].length == 1 && dense(text[i][0])) { out += ReadWord(text[i], max(0f, at[i] - half), min(1f, at[i] + half)); i++; continue }
                var j = i; while (j + 1 < text.size && !text[j + 1].isBlank() && !(text[j + 1].length == 1 && dense(text[j + 1][0]))) j++
                val w = text.subList(i, j + 1); val s = if (w.any { it.any(::rtl) }) turned(w) else w.joinToString(""); out += ReadWord(s, max(0f, at[i] - half), min(1f, at[j] + half)); i = j + 1 }
            return out
        }
        /** Read from the right; numbers and Latin letters in it keep their own way. */
        private fun turned(w: List<String>): String { val sb = StringBuilder(); var i = w.size - 1
            while (i >= 0) { if (w[i].all { it.isDigit() || it in 'A'..'z' }) { var j = i; while (j > 0 && w[j - 1].all { it.isDigit() || it in 'A'..'z' || it in ".:,/%" }) j--; while (j < i && w[j].all { it in ".:,/%" }) j++; for (k in j..i) sb.append(w[k]); i = j - 1 } else { sb.append(w[i]); i-- } }; return sb.toString() }

        /** The character list out of a model's description (its "character_dict"). */
        fun dict(yml: String): List<String> {
            val out = ArrayList<String>(); var on = false
            for (raw in yml.split('\n').map { it.removeSuffix("\r") }) { if (!on) { if (raw.trim(' ').startsWith("character_dict:")) on = true; continue }
                val t = raw.trimStart(' '); if (!t.startsWith("-")) { if (raw.isNotBlank() && !raw.startsWith(" ")) break else continue }
                var v = t.removePrefix("-").removePrefix(" "); if (v.length >= 2 && v.first() == '\'' && v.last() == '\'') v = v.substring(1, v.length - 1).replace("''", "'") else if (v.length >= 2 && v.first() == '"' && v.last() == '"') v = open(v.substring(1, v.length - 1)); out += v.ifEmpty { " " } }
            return out
        }
        private fun open(s: String): String = Regex("""\\(u[0-9A-Fa-f]{4}|x[0-9A-Fa-f]{2}|.)""").replace(s) { m -> val g = m.groupValues[1]; if (g.length > 1) g.drop(1).toInt(16).toChar().toString() else when (g) { "t" -> "\t"; "n" -> "\n"; "_" -> "\u00A0"; else -> g } }
        fun chars(yml: String) = listOf("") + dict(yml) + listOf(" ")
    }
}
