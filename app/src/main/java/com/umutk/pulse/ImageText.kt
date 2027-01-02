package com.umutk.pulse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.ai.OcrWordBox
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One line of text read from the picture: what can be tapped and typed over. */
internal class ImgLine(val words: List<OcrWordBox>) {
    val text = words.joinToString(" ") { it.text }
    val box = RectF(words.first().box).also { r -> words.forEach { r.union(it.box) } }
}

internal fun imgLines(words: List<OcrWordBox>?): List<ImgLine> =
    words.orEmpty().groupBy { it.line }.values.map { ImgLine(it) }

private fun dist(a: Int, b: Int): Int =
    max(abs((a shr 16 and 255) - (b shr 16 and 255)), max(abs((a shr 8 and 255) - (b shr 8 and 255)), abs((a and 255) - (b and 255))))

private fun median(c: IntArray): Int {
    fun mid(shift: Int): Int { val v = IntArray(c.size) { c[it] shr shift and 255 }; v.sort(); return v[v.size / 2] }
    return (0xFF shl 24) or (mid(16) shl 16) or (mid(8) shl 8) or mid(0)
}

private fun imgFaces(): List<Typeface> = listOf("sans-serif", "serif", "monospace", "sans-serif-condensed").flatMap { f ->
    val base = Typeface.create(f, Typeface.NORMAL)
    if (Build.VERSION.SDK_INT >= 28) listOf(400, 500, 700).map { Typeface.create(base, it, false) }
    else listOf(base, Typeface.create(f, Typeface.BOLD))
}

private class ImgType(val paint: Paint, val bounds: Rect)

/** The face, size and width that come closest to how [text] is drawn in [mask] (the ink of the picture, [w] x [h]). */
private fun imgMatchType(text: String, mask: BooleanArray, w: Int, h: Int): ImgType? {
    var best: ImgType? = null
    var bestScore = -1e9
    val scale = min(1f, 600f / w)
    val sw = max(1, (w * scale).roundToInt()); val sh = max(1, (h * scale).roundToInt())
    for (face in imgFaces()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = face; textSize = 100f }
        val b = Rect()
        p.getTextBounds(text, 0, text.length, b)
        if (b.height() <= 0 || b.width() <= 0) return null
        p.textSize = 100f * h / b.height()
        p.getTextBounds(text, 0, text.length, b)
        val sx = (w.toFloat() / max(1, b.width())).coerceIn(.75f, 1.3f)
        p.textScaleX = sx
        p.getTextBounds(text, 0, text.length, b)
        val t = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        Canvas(t).apply { scale(scale, scale); drawText(text, -b.left.toFloat(), -b.top.toFloat(), p.apply { color = -1 }) }
        val px = IntArray(sw * sh); t.getPixels(px, 0, sw, 0, 0, sw, sh); t.recycle()
        var both = 0; var any = 0
        for (y in 0 until sh) for (x in 0 until sw) {
            val a = px[y * sw + x] ushr 24 > 110
            val m = mask[min(h - 1, (y / scale).toInt()) * w + min(w - 1, (x / scale).toInt())]
            if (a && m) both++
            if (a || m) any++
        }
        val score = (if (any == 0) 0.0 else both.toDouble() / any) - .35 * abs(ln(sx.toDouble()))
        if (score > bestScore) { bestScore = score; best = ImgType(p, Rect(b)) }
    }
    return best
}

/**
 * The picture with [line] reading [typed]: only the words that changed (and what follows them) are painted out with the background around them
 * and written again in the ink colour, size, weight and face measured from the old ones. Null when the old text cannot be measured.
 */
internal fun imgRetype(src: Bitmap, line: ImgLine, typed: String): Bitmap? = runCatching {
    val old = line.words.map { it.text }
    val now = typed.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (now == old) return@runCatching null
    val bw = src.width; val bh = src.height
    val centred = abs(line.box.centerX() - bw / 2f) < bw * .015f && line.box.left > bw * .08f
    var k = 0
    while (!centred && k < old.size && k < now.size && old[k] == now[k]) k++
    if (k >= old.size) k = old.size - 1
    val was = old.drop(k).joinToString(" ")
    val put = now.drop(k).joinToString(" ")
    val area = RectF(line.words[k].box).also { r -> line.words.drop(k).forEach { r.union(it.box) } }

    val lh = max(8f, area.height())
    val pad = max(2, (lh * .18f).roundToInt())
    val x0 = (area.left.toInt() - pad).coerceIn(0, bw - 1); val y0 = (area.top.toInt() - pad).coerceIn(0, bh - 1)
    val x1 = (area.right.toInt() + pad).coerceIn(x0 + 1, bw); val y1 = (area.bottom.toInt() + pad).coerceIn(y0 + 1, bh)
    val rw = x1 - x0; val rh = y1 - y0
    val px = IntArray(rw * rh); src.getPixels(px, 0, rw, x0, y0, rw, rh)
    val ring = IntArray(2 * rw + 2 * rh)
    for (x in 0 until rw) { ring[x] = px[x]; ring[rw + x] = px[(rh - 1) * rw + x] }
    for (y in 0 until rh) { ring[2 * rw + y] = px[y * rw]; ring[2 * rw + rh + y] = px[y * rw + rw - 1] }
    val bg = median(ring)
    val d = IntArray(px.size) { dist(px[it], bg) }
    val sorted = d.copyOf().also { it.sort() }
    val far = sorted[(sorted.size * 98L / 100).toInt().coerceAtMost(sorted.size - 1)]
    if (far < 24) return@runCatching null
    val cut = max(20, far * 45 / 100)
    // ink: inside the word's own box (a little wider), so a table line or the next row does not count
    val slack = max(1, (lh * .06f).roundToInt())
    var l = rw; var t = rh; var r = -1; var b = -1
    for (y in (area.top.toInt() - slack - y0).coerceAtLeast(0) until (area.bottom.toInt() + slack - y0).coerceAtMost(rh))
        for (x in (area.left.toInt() - slack - x0).coerceAtLeast(0) until (area.right.toInt() + slack - x0).coerceAtMost(rw))
            if (d[y * rw + x] >= cut) { if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y }
    if (r < l || b < t) return@runCatching null
    val iw = r - l + 1; val ih = b - t + 1
    val mask = BooleanArray(iw * ih) { d[(t + it / iw) * rw + l + it % iw] >= cut }
    val inkAll = px.filterIndexed { i, _ -> d[i] >= far * 80 / 100 }.toIntArray()
    val ink = if (inkAll.isEmpty()) (if (dist(bg, -0x1000000) > 128) -0x1000000 else -1) else median(inkAll)
    val type = imgMatchType(was, mask, iw, ih) ?: return@runCatching null

    val out = src.copy(Bitmap.Config.ARGB_8888, true) ?: return@runCatching null
    // the old letters go: each column runs from the colour just above to the colour just below, so a gradient stays a gradient
    val grow = max(2, (lh * .12f).roundToInt())
    val fx0 = (x0 + l - grow).coerceAtLeast(0); val fx1 = (x0 + r + grow + 1).coerceAtMost(bw)
    val fy0 = (y0 + t - grow).coerceAtLeast(0); val fy1 = (y0 + b + grow + 1).coerceAtMost(bh)
    val fh = fy1 - fy0
    val column = IntArray(fh)
    for (x in fx0 until fx1) {
        var top = src.getPixel(x, (fy0 - 1).coerceAtLeast(0)); var bot = src.getPixel(x, fy1.coerceAtMost(bh - 1))
        if (dist(top, bg) > 40) top = bg
        if (dist(bot, bg) > 40) bot = bg
        for (i in 0 until fh) {
            val f = (i + 1f) / (fh + 1f)
            fun mix(s: Int) = ((top shr s and 255) + ((bot shr s and 255) - (top shr s and 255)) * f).roundToInt()
            column[i] = (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
        }
        out.setPixels(column, 0, 1, x, fy0, 1, fh)
    }
    if (put.isNotEmpty()) {
        val p = type.paint.apply { color = ink }
        val nb = Rect(); p.getTextBounds(put, 0, put.length, nb)
        // a longer text is narrowed only as far as it must be to stay on the picture
        val room = (if (centred) bw * .96f else bw - (x0 + l) - bw * .01f)
        if (nb.width() > room && room > 0) { p.textScaleX = p.textScaleX * room / nb.width(); p.getTextBounds(put, 0, put.length, nb) }
        val x = if (centred) x0 + l + iw / 2f - nb.exactCenterX() else (x0 + l - type.bounds.left).toFloat()
        Canvas(out).drawText(put, x, (y0 + t - type.bounds.top).toFloat(), p)
    }
    out
}.getOrNull()

/** The text tool's bar: the tapped line in a field, with done and cancel; before a tap only the reading's state. */
@Composable
internal fun ImgTextBar(lines: List<ImgLine>?, typed: String?, onType: (String) -> Unit, onDone: () -> Unit, onCancel: () -> Unit) {
    val ctx = LocalContext.current
    // the read text is the phone's to keep too: the tapped line, or all of it before a tap
    fun copy(text: String) {
        (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("text", text))
        if (Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        when {
            lines == null -> CircularProgressIndicator(Modifier.size(24.dp), color = Look.accent, strokeWidth = 2.dp)
            lines.isEmpty() -> Text(tr("No text found", "Metin bulunamadı"), color = T.sub, fontSize = 13.sp)
            typed == null -> {
                PIcon("textTool", T.sub, 28.dp)
                Spacer(Modifier.width(20.dp))
                ImgIcBtn({ copy(lines.sortedWith(compareBy({ it.box.top }, { it.box.left })).joinToString("\n") { it.text }) }) { PIcon("copy", T.text, 22.dp) }
            }
            else -> {
                ImgIcBtn(onCancel) { PIcon("close", T.text, 22.dp) }
                BasicTextField(typed, onType, Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(T.bg).padding(horizontal = 12.dp, vertical = 10.dp),
                    singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp), cursorBrush = SolidColor(Look.accent))
                ImgIcBtn({ copy(typed) }) { PIcon("copy", T.text, 22.dp) }
                ImgIcBtn(onDone) { PIcon("check", T.text, 24.dp) }
            }
        }
    }
}
