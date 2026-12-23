package com.umutk.pulse.extras.video

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Draws the active events of an .ass script over the video the way the file asks: its styles and the common override tags (place, move,
 * alignment, fade, colours and alphas, bold / italic / underline, outline, shadow, box, size, scale, spacing, rotation, clip, blur,
 * karaoke, animated changes and vector drawings). Fonts attached to a video file are not loaded: the phone's own fonts stand in.
 */

private data class St(
    var font: String, var size: Float, var bold: Boolean, var italic: Boolean, var underline: Boolean, var strike: Boolean,
    var c1: Int, var c2: Int, var c3: Int, var c4: Int, var bord: Float, var shad: Float,
    var fscx: Float, var fscy: Float, var fsp: Float, var frz: Float, var blur: Float,
)

private fun base(s: AssStyle) = St(s.font, s.size, s.bold, s.italic, s.underline, s.strike, s.primary, s.secondary, s.outline, s.back, s.outlineW, s.shadow,
    s.scaleX, s.scaleY, s.spacing, s.angle, 0f)

/** Where and how a whole event is shown. */
private class Ev {
    var an = 0
    var pos: FloatArray? = null
    var move: FloatArray? = null
    var org: FloatArray? = null
    var clip: RectF? = null
    var fadIn = 0f
    var fadOut = 0f
    var fade: FloatArray? = null
    var wrap = 0
}

/** A syllable of a karaoke line: from [from] to [to] after the event's start; [type] 0 at once, 1 sweep, 2 the outline comes with it. */
private class Kar(val from: Long, val to: Long, val type: Int)

private class Piece(val text: String, val path: Path?, val st: St, val kar: Kar?, var w: Float, val asc: Float, val desc: Float)

private fun args(tag: String): List<String> = tag.substringAfter('(', "").substringBeforeLast(')').split(',').map { it.trim() }

private fun alphaOf(v: String): Int? = v.trim().trimStart('&').trimStart('H', 'h').trimEnd('&').toIntOrNull(16)?.let { 255 - (it and 0xFF) }

private fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)
private fun withRgb(c: Int, rgb: Int) = (c and (0xFF shl 24).toInt()) or (rgb and 0x00FFFFFF)

/** The tags of one {...} block; a backslash inside brackets (\t(...)) belongs to the bracket. */
private fun splitTags(block: String): List<String> {
    val out = ArrayList<String>()
    var depth = 0
    var from = -1
    for (i in block.indices) {
        when (block[i]) {
            '(' -> depth++
            ')' -> depth--
            '\\' -> if (depth <= 0) { if (from >= 0) out.add(block.substring(from, i)); from = i + 1 }
        }
    }
    if (from in 0..block.length) out.add(block.substring(from))
    return out
}

private fun mix(a: Float, b: Float, k: Float) = a + (b - a) * k
private fun mixColor(a: Int, b: Int, k: Float): Int {
    fun ch(s: Int) = (mix(((a ushr s) and 0xFF).toFloat(), ((b ushr s) and 0xFF).toFloat(), k).toInt().coerceIn(0, 255)) shl s
    return ch(24) or ch(16) or ch(8) or ch(0)
}

private class Reader(val e: AssEvent, val t: Long) {
    val ev = Ev().also { it.wrap = e.wrap }
    var st = base(e.style)
    var draw = 0
    private var karAt = 0L
    private var kar: Kar? = null

    fun apply(tag0: String, s: St = st) {
        val tag = tag0.trim()
        if (tag.isEmpty()) return
        fun after(n: Int) = tag.substring(n).trim()
        fun num(n: Int, d: Float) = after(n).toFloatOrNull() ?: d
        val def = e.style
        when {
            tag.startsWith("t(") -> transform(tag)
            tag.startsWith("pos(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size >= 2 && ev.pos == null) ev.pos = floatArrayOf(it[0], it[1]) }
            tag.startsWith("move(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size >= 4) ev.move = it.toFloatArray() }
            tag.startsWith("org(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size >= 2) ev.org = floatArrayOf(it[0], it[1]) }
            tag.startsWith("clip(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size == 4) ev.clip = RectF(it[0], it[1], it[2], it[3]) }
            tag.startsWith("fad(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size >= 2) { ev.fadIn = it[0]; ev.fadOut = it[1] } }
            tag.startsWith("fade(") -> args(tag).mapNotNull { it.toFloatOrNull() }.let { if (it.size >= 7) ev.fade = it.toFloatArray() }
            tag.startsWith("fscx") -> s.fscx = num(4, def.scaleX)
            tag.startsWith("fscy") -> s.fscy = num(4, def.scaleY)
            tag.startsWith("fsp") -> s.fsp = num(3, def.spacing)
            tag.startsWith("fn") -> s.font = after(2).ifEmpty { def.font }
            tag.startsWith("frz") -> s.frz = num(3, def.angle)
            tag.startsWith("frx") || tag.startsWith("fry") || tag.startsWith("fax") || tag.startsWith("fay") || tag.startsWith("fe") -> Unit
            tag.startsWith("fr") -> s.frz = num(2, def.angle)
            tag.startsWith("fs") -> {
                val v = after(2)
                s.size = if (v.startsWith("+") || v.startsWith("-")) s.size * (1f + (v.toFloatOrNull() ?: 0f) / 10f) else v.toFloatOrNull() ?: def.size
                if (s.size <= 0f) s.size = def.size
            }
            tag.startsWith("bord") -> s.bord = num(4, def.outlineW)
            tag.startsWith("xbord") || tag.startsWith("ybord") -> s.bord = num(5, def.outlineW)
            tag.startsWith("shad") -> s.shad = num(4, def.shadow)
            tag.startsWith("xshad") || tag.startsWith("yshad") -> s.shad = num(5, def.shadow)
            tag.startsWith("blur") -> s.blur = num(4, 0f)
            tag.startsWith("be") -> s.blur = num(2, 0f)
            tag.startsWith("alpha") -> alphaOf(after(5)).let { a ->
                s.c1 = withAlpha(s.c1, a ?: (def.primary ushr 24)); s.c2 = withAlpha(s.c2, a ?: (def.secondary ushr 24))
                s.c3 = withAlpha(s.c3, a ?: (def.outline ushr 24)); s.c4 = withAlpha(s.c4, a ?: (def.back ushr 24))
            }
            tag.startsWith("1a") -> s.c1 = withAlpha(s.c1, alphaOf(after(2)) ?: (def.primary ushr 24))
            tag.startsWith("2a") -> s.c2 = withAlpha(s.c2, alphaOf(after(2)) ?: (def.secondary ushr 24))
            tag.startsWith("3a") -> s.c3 = withAlpha(s.c3, alphaOf(after(2)) ?: (def.outline ushr 24))
            tag.startsWith("4a") -> s.c4 = withAlpha(s.c4, alphaOf(after(2)) ?: (def.back ushr 24))
            tag.startsWith("1c") -> s.c1 = withRgb(s.c1, if (after(2).isEmpty()) def.primary else assColor(after(2)))
            tag.startsWith("2c") -> s.c2 = withRgb(s.c2, if (after(2).isEmpty()) def.secondary else assColor(after(2)))
            tag.startsWith("3c") -> s.c3 = withRgb(s.c3, if (after(2).isEmpty()) def.outline else assColor(after(2)))
            tag.startsWith("4c") -> s.c4 = withRgb(s.c4, if (after(2).isEmpty()) def.back else assColor(after(2)))
            tag.startsWith("c") -> s.c1 = withRgb(s.c1, if (after(1).isEmpty()) def.primary else assColor(after(1)))
            tag.startsWith("an") -> after(2).toIntOrNull()?.let { if (ev.an == 0 && it in 1..9) ev.an = it }
            tag.startsWith("a") -> after(1).toIntOrNull()?.let { if (ev.an == 0) ev.an = ssaAlign(it) }
            tag.startsWith("kf") || tag.startsWith("ko") -> karaoke(after(2), if (tag[1] == 'f') 1 else 2)
            tag.startsWith("K") -> karaoke(after(1), 1)
            tag.startsWith("k") -> karaoke(after(1), 0)
            tag.startsWith("q") -> ev.wrap = after(1).toIntOrNull() ?: ev.wrap
            tag.startsWith("r") -> {
                val o = base(e.styles[after(1)] ?: def)
                s.font = o.font; s.size = o.size; s.bold = o.bold; s.italic = o.italic; s.underline = o.underline; s.strike = o.strike
                s.c1 = o.c1; s.c2 = o.c2; s.c3 = o.c3; s.c4 = o.c4; s.bord = o.bord; s.shad = o.shad
                s.fscx = o.fscx; s.fscy = o.fscy; s.fsp = o.fsp; s.frz = o.frz; s.blur = o.blur
            }
            tag.startsWith("pbo") || tag.startsWith("iclip") -> Unit
            tag.startsWith("p") -> after(1).toIntOrNull()?.let { draw = it }
            tag.startsWith("b") -> s.bold = after(1).toIntOrNull()?.let { it == 1 || it >= 600 } ?: def.bold
            tag.startsWith("iclip") -> Unit
            tag.startsWith("i") -> s.italic = after(1).toIntOrNull()?.let { it != 0 } ?: def.italic
            tag.startsWith("u") -> s.underline = after(1).toIntOrNull()?.let { it != 0 } ?: def.underline
            tag.startsWith("s") -> s.strike = after(1).toIntOrNull()?.let { it != 0 } ?: def.strike
        }
    }

    private fun karaoke(v: String, type: Int) {
        val d = ((v.toFloatOrNull() ?: 0f) * 10).toLong()
        kar = Kar(karAt, karAt + d, type); karAt += d
    }

    /** \t([t1,t2,][accel,]tags): the look on the way to the one the tags give. */
    private fun transform(tag: String) {
        val inner = tag.substringAfter('(').substringBeforeLast(')')
        val cut = inner.indexOf('\\')
        if (cut < 0) return
        val nums = inner.substring(0, cut).split(',').mapNotNull { it.trim().toFloatOrNull() }
        val dur = (e.end - e.start).toFloat()
        val t1 = if (nums.size >= 2) nums[0] else 0f
        val t2 = if (nums.size >= 2) nums[1] else dur
        val accel = when (nums.size) { 1 -> nums[0]; 3 -> nums[2]; else -> 1f }
        val at = (t - e.start).toFloat()
        val k = when { at <= t1 -> 0f; at >= t2 || t2 <= t1 -> 1f; else -> ((at - t1) / (t2 - t1)).pow(accel.coerceAtLeast(.01f)) }
        val to = st.copy()
        splitTags(inner.substring(cut)).forEach { if (!it.startsWith("t(")) apply(it, to) }
        st = St(st.font, mix(st.size, to.size, k), st.bold, st.italic, st.underline, st.strike,
            mixColor(st.c1, to.c1, k), mixColor(st.c2, to.c2, k), mixColor(st.c3, to.c3, k), mixColor(st.c4, to.c4, k),
            mix(st.bord, to.bord, k), mix(st.shad, to.shad, k), mix(st.fscx, to.fscx, k), mix(st.fscy, to.fscy, k), mix(st.fsp, to.fsp, k),
            mix(st.frz, to.frz, k), mix(st.blur, to.blur, k))
    }

    /** The lines of the event, each a list of pieces. */
    fun read(paint: Paint): List<List<Piece>> {
        val lines = ArrayList<ArrayList<Piece>>()
        lines.add(ArrayList())
        val text = e.text
        val run = StringBuilder()
        fun flush() {
            if (run.isEmpty()) return
            val s = st.copy()
            val str = run.toString()
            run.setLength(0)
            if (draw > 0) {
                val path = drawing(str, draw, s)
                val b = RectF().also { path.computeBounds(it, true) }
                lines.last().add(Piece("", path, s, kar, max(0f, b.right), -max(0f, b.bottom), 0f))
            } else {
                setup(paint, s)
                val fm = paint.fontMetrics
                lines.last().add(Piece(str, null, s, kar, paint.measureText(str), fm.ascent, fm.descent))
            }
        }
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch == '{') {
                val end = text.indexOf('}', i + 1)
                if (end > i) {
                    flush()
                    splitTags(text.substring(i + 1, end)).forEach { apply(it) }
                    i = end + 1
                    continue
                }
            }
            if (ch == '\\' && i + 1 < text.length) {
                val n = text[i + 1]
                if (n == 'N' || (n == 'n' && ev.wrap == 2)) { flush(); lines.add(ArrayList()); i += 2; continue }
                if (n == 'n') { run.append(' '); i += 2; continue }
                if (n == 'h') { run.append('\u00A0'); i += 2; continue }
            }
            run.append(ch); i++
        }
        flush()
        return lines
    }
}

private fun typeface(s: St): Typeface {
    val n = s.font.trim().removePrefix("@").lowercase()
    val family = when {
        n.startsWith("arial") || n.startsWith("helvetica") || n.startsWith("verdana") || n.startsWith("open sans") || n.startsWith("trebuchet") -> "sans-serif"
        n.startsWith("times") || n.startsWith("georgia") || n.startsWith("garamond") -> "serif"
        n.startsWith("courier") || n.startsWith("consolas") -> "monospace"
        n.startsWith("comic") -> "casual"
        else -> n
    }
    val style = (if (s.bold) Typeface.BOLD else 0) or (if (s.italic) Typeface.ITALIC else 0)
    return Typeface.create(family, style)
}

/** [paint] ready to measure and draw text of the look [s], in script units (the size of a font is the height of its line, as in the format). */
private fun setup(paint: Paint, s: St) {
    paint.reset()
    paint.isAntiAlias = true
    paint.isSubpixelText = true
    paint.typeface = typeface(s)
    paint.textSize = s.size
    val fm = paint.fontMetrics
    val h = (fm.descent - fm.ascent).coerceAtLeast(1f)
    val sy = (s.fscy / 100f).coerceAtLeast(.01f)
    paint.textSize = s.size * s.size / h * sy
    paint.textScaleX = (s.fscx / 100f).coerceAtLeast(.01f) / sy
    paint.letterSpacing = if (paint.textSize > 0f) s.fsp / paint.textSize else 0f
    paint.isUnderlineText = s.underline
    paint.isStrikeThruText = s.strike
}

private fun drawing(cmds: String, level: Int, s: St): Path {
    val p = Path()
    val k = 1f / (1 shl (level - 1).coerceIn(0, 10))
    val sx = k * s.fscx / 100f; val sy = k * s.fscy / 100f
    val tok = cmds.split(' ').filter { it.isNotEmpty() }
    var i = 0
    var cmd = ""
    var open = false
    fun n(j: Int) = tok.getOrNull(j)?.toFloatOrNull()
    while (i < tok.size) {
        val x = n(i)
        if (x == null) { cmd = tok[i]; i++; if (cmd == "c" && open) p.close(); continue }
        if (cmd == "b") {
            val v = FloatArray(6) { j -> (n(i + j) ?: 0f) * (if (j % 2 == 0) sx else sy) }
            if (!open) { p.moveTo(v[0], v[1]); open = true }
            p.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]); i += 6
        } else {
            val y = n(i + 1) ?: break
            if (cmd == "m" || cmd == "n" || !open) { if (open && cmd == "m") p.close(); p.moveTo(x * sx, y * sy); open = true } else p.lineTo(x * sx, y * sy)
            i += 2
        }
    }
    if (open) p.close()
    return p
}

/** Breaks a line that is wider than [maxW] at its spaces. */
private fun wrapLine(line: List<Piece>, maxW: Float, paint: Paint): List<List<Piece>> {
    if (line.sumOf { it.w.toDouble() } <= maxW || line.any { it.path != null }) return listOf(line)
    val words = ArrayList<Piece>()
    for (p in line) {
        setup(paint, p.st)
        var from = 0
        for (i in p.text.indices) if (p.text[i] == ' ' || i == p.text.lastIndex) {
            val w = p.text.substring(from, i + 1)
            words.add(Piece(w, null, p.st, p.kar, paint.measureText(w), p.asc, p.desc)); from = i + 1
        }
    }
    fun greedy(limit: Float): List<List<Piece>> {
        val out = ArrayList<ArrayList<Piece>>()
        var cur = ArrayList<Piece>(); var w = 0f
        for (word in words) {
            if (cur.isNotEmpty() && w + word.w > limit) { out.add(cur); cur = ArrayList(); w = 0f }
            cur.add(word); w += word.w
        }
        if (cur.isNotEmpty()) out.add(cur)
        return out
    }
    var best = greedy(maxW)
    // lines of about the same length: the narrowest width that still needs the same number of lines
    var lo = maxW / 3f; var hi = maxW
    repeat(6) { val mid = (lo + hi) / 2f; val g = greedy(mid); if (g.size <= best.size) { hi = mid; best = g } else lo = mid }
    return best
}

internal class AssRenderer {
    private val fill = Paint()
    private val box = Paint()
    private val used = HashMap<Int, Float>()

    /** Draws [events] (the ones on screen at [t]) into the rectangle of the video picture. */
    fun draw(canvas: Canvas, video: RectF, events: List<AssEvent>, t: Long) {
        used.clear()
        for (e in events.sortedWith(compareBy<AssEvent>({ it.layer }, { it.start }, { it.order }))) {
            val saved = canvas.save()
            canvas.translate(video.left, video.top)
            canvas.scale(video.width() / e.resX, video.height() / e.resY)
            runCatching { event(canvas, e, t) }
            canvas.restoreToCount(saved)
        }
    }

    private fun event(canvas: Canvas, e: AssEvent, t: Long) {
        val r = Reader(e, t)
        var lines = r.read(fill)
        val ev = r.ev
        val an = if (ev.an != 0) ev.an else e.style.align
        val col = (an - 1) % 3; val row = (an - 1) / 3
        val at = (t - e.start).toFloat()
        val dur = (e.end - e.start).toFloat()
        var pos = ev.pos
        ev.move?.let { m ->
            val t1 = if (m.size >= 6 && (m[4] != 0f || m[5] != 0f)) m[4] else 0f
            val t2 = if (m.size >= 6 && (m[4] != 0f || m[5] != 0f)) m[5] else dur
            val k = if (at <= t1) 0f else if (at >= t2 || t2 <= t1) 1f else (at - t1) / (t2 - t1)
            pos = floatArrayOf(mix(m[0], m[2], k), mix(m[1], m[3], k))
        }
        var alpha = 1f
        if (ev.fadIn > 0f) alpha *= (at / ev.fadIn).coerceIn(0f, 1f)
        if (ev.fadOut > 0f) alpha *= ((dur - at) / ev.fadOut).coerceIn(0f, 1f)
        ev.fade?.let { f ->
            val a = when {
                at < f[3] -> f[0]
                at < f[4] -> mix(f[0], f[1], (at - f[3]) / (f[4] - f[3]).coerceAtLeast(1f))
                at < f[5] -> f[1]
                at < f[6] -> mix(f[1], f[2], (at - f[5]) / (f[6] - f[5]).coerceAtLeast(1f))
                else -> f[2]
            }
            alpha *= (255f - a.coerceIn(0f, 255f)) / 255f
        }
        if (alpha <= 0f) return

        if (pos == null && ev.wrap != 2) lines = lines.flatMap { wrapLine(it, e.resX - e.ml - e.mr, fill) }
        val empty = r.st.size * .5f
        val asc = FloatArray(lines.size) { i -> lines[i].minOfOrNull { it.asc } ?: -empty }
        val desc = FloatArray(lines.size) { i -> lines[i].maxOfOrNull { it.desc } ?: 0f }
        var h = 0f
        for (i in lines.indices) h += desc[i] - asc[i]
        val widths = FloatArray(lines.size) { i -> lines[i].sumOf { it.w.toDouble() }.toFloat() }

        val p = pos
        val px = p?.get(0) ?: when (col) { 0 -> e.ml; 1 -> (e.ml + e.resX - e.mr) / 2f; else -> e.resX - e.mr }
        val key = e.layer * 4 + row
        val py: Float
        val top: Float
        if (p != null) {
            py = p[1]
            top = when (row) { 0 -> py - h; 1 -> py - h / 2f; else -> py }
        } else {
            // lines shown together stack up from the edge they belong to instead of lying on each other
            val taken = used[key] ?: 0f
            used[key] = taken + h
            top = when (row) { 0 -> e.resY - e.mv - taken - h; 1 -> (e.resY - h) / 2f + taken; else -> e.mv + taken }
            py = when (row) { 0 -> top + h; 1 -> top + h / 2f; else -> top }
        }

        ev.clip?.let { canvas.clipRect(it) }
        val frz = r.st.frz
        if (frz != 0f) canvas.rotate(-frz, ev.org?.get(0) ?: px, ev.org?.get(1) ?: py)

        // the whole event's shadows first, then its outlines, then its letters
        for (pass in 0..2) {
            var y = top
            for (i in lines.indices) {
                var x = px - widths[i] * (col / 2f)
                val baseline = y - asc[i]
                for (piece in lines[i]) {
                    paintPiece(canvas, piece, x, baseline, pass, alpha, at.toLong(), e.style.borderStyle)
                    x += piece.w
                }
                y += desc[i] - asc[i]
            }
        }
    }

    private fun paintPiece(canvas: Canvas, p: Piece, x: Float, y: Float, pass: Int, alpha: Float, at: Long, borderStyle: Int) {
        val s = p.st
        fun col(c: Int) = withAlpha(c, ((c ushr 24) * alpha).toInt().coerceIn(0, 255))
        fun visible(c: Int) = (col(c) ushr 24) != 0
        val k = p.kar
        val boxed = borderStyle == 3
        if (boxed && pass < 2) {
            val c = if (pass == 0) s.c4 else s.c3
            val off = if (pass == 0) s.shad else 0f
            if ((pass == 0 && s.shad <= 0f) || !visible(c)) return
            box.color = col(c)
            canvas.drawRect(x - s.bord + off, y + p.asc - s.bord + off, x + p.w + s.bord + off, y + p.desc + s.bord + off, box)
            return
        }
        if (p.path == null) setup(fill, s) else { fill.reset(); fill.isAntiAlias = true }
        fill.strokeJoin = Paint.Join.ROUND
        fun put(dx: Float, dy: Float) {
            if (p.path != null) {
                val save = canvas.save()
                // a drawing stands on the line: its box ends at the baseline
                canvas.translate(x + dx, y + p.asc + dy)
                canvas.drawPath(p.path, fill)
                canvas.restoreToCount(save)
            } else canvas.drawText(p.text, x + dx, y + dy, fill)
        }
        val hideOutline = k != null && k.type == 2 && at < k.from
        when (pass) {
            0 -> {
                if (s.shad == 0f || !visible(s.c4)) return
                fill.style = Paint.Style.FILL_AND_STROKE
                fill.strokeWidth = s.bord.coerceAtLeast(0f) * 2
                fill.color = col(s.c4)
                put(s.shad, s.shad)
            }
            1 -> {
                if (s.bord <= 0f || hideOutline || !visible(s.c3)) return
                fill.style = Paint.Style.STROKE
                fill.strokeWidth = s.bord * 2
                fill.color = col(s.c3)
                if (s.blur > 0f) fill.maskFilter = BlurMaskFilter(s.blur, BlurMaskFilter.Blur.NORMAL)
                put(0f, 0f)
                fill.maskFilter = null
            }
            else -> {
                fill.style = Paint.Style.FILL
                fill.color = col(if (k != null && (at < k.from || (k.type == 1 && at < k.to))) s.c2 else s.c1)
                if (s.blur > 0f && s.bord <= 0f) fill.maskFilter = BlurMaskFilter(s.blur, BlurMaskFilter.Blur.NORMAL)
                put(0f, 0f)
                if (k != null && k.type == 1 && at >= k.from && at < k.to) {
                    val part = (at - k.from).toFloat() / (k.to - k.from).coerceAtLeast(1)
                    val save = canvas.save()
                    canvas.clipRect(x, y + p.asc - 2f, x + p.w * min(1f, part), y + p.desc + 2f)
                    fill.color = col(s.c1)
                    put(0f, 0f)
                    canvas.restoreToCount(save)
                }
                fill.maskFilter = null
            }
        }
    }
}

/** The video picture inside a box of [w] x [h], for the player's aspect choice (stretched and fixed-ratio boxes are filled whole). */
private fun pictureRect(w: Float, h: Float, ratio: Float, aspect: Int): RectF {
    if (ratio <= 0f || (aspect != 0 && aspect != 2)) return RectF(0f, 0f, w, h)
    val wide = ratio > w / h
    val byWidth = if (aspect == 2) !wide else wide
    val rw = if (byWidth) w else h * ratio
    val rh = if (byWidth) w / ratio else h
    return RectF((w - rw) / 2f, (h - rh) / 2f, (w + rw) / 2f, (h + rh) / 2f)
}

/**
 * The layer over the video that draws [events] at [clock]. It redraws only when the set of lines changes, or every frame while one of
 * them moves or fades ([slow]: a few times a second, when the phone should save work).
 */
@Composable
internal fun AssOverlay(events: (Long) -> List<AssEvent>, clock: () -> Long, ratio: Float, aspect: Int, slow: Boolean, key: Any?, modifier: Modifier = Modifier) {
    val renderer = remember { AssRenderer() }
    var now by remember(key) { mutableLongStateOf(Long.MIN_VALUE) }
    val curEvents by rememberUpdatedState(events)
    val curClock by rememberUpdatedState(clock)
    LaunchedEffect(key, slow) {
        var last: List<AssEvent> = emptyList()
        while (true) {
            val t = curClock()
            val active = curEvents(t)
            val moving = active.any { it.animated }
            if (moving || active != last || now == Long.MIN_VALUE) { last = active; now = t }
            delay(if (!moving) 60L else if (slow) 100L else 16L)
        }
    }
    androidx.compose.foundation.Canvas(modifier.fillMaxSize()) {
        val t = now
        if (t == Long.MIN_VALUE) return@Canvas
        drawIntoCanvas { c ->
            val n = c.nativeCanvas
            val save = n.save()
            n.clipRect(0f, 0f, size.width, size.height)
            renderer.draw(n, pictureRect(size.width, size.height, ratio, aspect), curEvents(t), t)
            n.restoreToCount(save)
        }
    }
}
