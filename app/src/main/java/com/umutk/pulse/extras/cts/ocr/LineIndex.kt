/*
 * Pulse Circle to Search: the word finder behind the text selection and the reading-order builder of the recognised words.
 * Ported from TextGrab (github.com/AhmetCanArslan/TextGrab, LineIndex.kt and OcrEngine.buildResult), MIT licence,
 * Copyright (c) 2026 Noah (notune), Copyright (c) 2026 AhmetCanArslan. See THIRD_PARTY.md.
 */
package com.umutk.pulse.extras.cts.ocr

import kotlin.math.max
import kotlin.math.min

/**
 * The lines of a word list (words of one line are consecutive), for instant hit tests: the word under a finger, and the word nearest
 * to a finger that is between lines or beside them (the line first, then the word on it), as TextGrab's selection does.
 */
class LineIndex(private val words: List<OcrWord>) {
    private class Line(val first: Int, val last: Int, val l: Float, val t: Float, val r: Float, val b: Float)

    private val lines: List<Line> = buildList {
        var i = 0
        while (i < words.size) {
            var j = i
            var l = words[i].bounds.left; var t = words[i].bounds.top; var r = words[i].bounds.right; var b = words[i].bounds.bottom
            while (j + 1 < words.size && words[j + 1].lineIndex == words[i].lineIndex) {
                j++
                val w = words[j].bounds
                l = min(l, w.left); t = min(t, w.top); r = max(r, w.right); b = max(b, w.bottom)
            }
            add(Line(i, j, l, t, r, b))
            i = j + 1
        }
    }

    /** The word under (x, y) in picture pixels, with [slop] pixels of grace around each box; -1 when none. */
    fun wordAt(x: Float, y: Float, slop: Float): Int =
        words.indexOfFirst { w -> x >= w.bounds.left - slop && x <= w.bounds.right + slop && y >= w.bounds.top - slop && y <= w.bounds.bottom + slop }

    /** The word nearest to (x, y): the nearest line (vertical distance weighs 4x), then the word on it. -1 for no words. */
    fun nearestWord(x: Float, y: Float): Int {
        val line = lines.minByOrNull { ln ->
            val dx = distance(x, ln.l, ln.r); val dy = distance(y, ln.t, ln.b)
            dx * dx + dy * dy * 16f
        } ?: return -1
        if (x <= words[line.first].bounds.right) return line.first
        if (x >= words[line.last].bounds.left) return line.last
        return (line.first..line.last).minBy { distance(x, words[it].bounds.left, words[it].bounds.right) }
    }

    /** The first and last word of the line that holds word [i]. */
    fun lineOf(i: Int): IntRange = lines.firstOrNull { i in it.first..it.last }?.let { it.first..it.last } ?: i..i

    private fun distance(v: Float, from: Float, to: Float) = max(0f, max(from - v, v - to))
}

/** One line as the reader returned it: its words (text and box) and the mean confidence. */
internal class RawLine(val words: List<Pair<String, OcrBox>>, val conf: Float) {
    val l = words.minOf { it.second.left }; val t = words.minOf { it.second.top }
    val r = words.maxOf { it.second.right }; val b = words.maxOf { it.second.bottom }
}

internal object ReadingOrder {
    private const val MIN_CONFIDENCE = 0.45f
    private const val UNKNOWN_CONFIDENCE = 0.7f
    private const val SHORT_CONFIDENCE = 0.8f
    private const val SURE_CONFIDENCE = 0.9f

    /** Specks and icon glyphs the reader mistakes for text (TextGrab's noise rules), dropped before selection. */
    fun isNoise(t: String, conf: Float?): Boolean {
        if (t.isEmpty()) return true
        val c = conf ?: UNKNOWN_CONFIDENCE
        if (c < MIN_CONFIDENCE) return true
        val letters = t.count { it.isLetterOrDigit() }
        if (letters * 2 < t.length && c < SURE_CONFIDENCE) return true
        if (t.length <= 2 && c < SHORT_CONFIDENCE) return true
        return false
    }

    fun isIconRow(words: List<Pair<String, OcrBox>>, conf: Float): Boolean =
        conf < SHORT_CONFIDENCE && words.all { it.first.count(Char::isLetterOrDigit) <= 2 }

    /**
     * Lines side by side (two columns, a label and its value) become one row, ordered left to right (right to left for Arabic and Hebrew);
     * words inside a line go in reading order. Copying a selection then puts a space inside a row and a new line between rows.
     */
    fun build(lines: List<RawLine>): List<OcrWord> {
        val byTop = lines.sortedBy { (it.t + it.b) / 2f }
        val rows = ArrayList<MutableList<RawLine>>()
        for (line in byTop) {
            val row = rows.lastOrNull()
            if (row != null && sameRow(row[0], line)) row.add(line) else rows.add(mutableListOf(line))
        }
        val out = ArrayList<OcrWord>()
        var lineId = 0
        rows.forEachIndexed { rowId, row ->
            val rtl = row.map { isRtl(it.words) }
            val rowRtl = rtl.count { it } * 2 > row.size
            val ordered = row.indices.sortedBy { if (rowRtl) -row[it].r else row[it].l }
            for (i in ordered) {
                val line = row[i]
                val inOrder = if (rtl[i]) line.words.sortedByDescending { it.second.right } else line.words.sortedBy { it.second.left }
                for ((t, box) in inOrder) out.add(OcrWord(t, box, lineId, rowId))
                lineId++
            }
        }
        return out
    }

    private fun isRtl(words: List<Pair<String, OcrBox>>): Boolean {
        for ((t, _) in words) for (c in t) {
            when (Character.getDirectionality(c)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            }
        }
        return false
    }

    private fun sameRow(a: RawLine, b: RawLine): Boolean {
        val overlap = min(a.b, b.b) - max(a.t, b.t)
        return overlap > 0.5f * min(a.b - a.t, b.b - b.t)
    }
}
