package com.umutk.pulse.extras.maps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import com.umutk.pulse.tr
import java.io.File
import kotlin.math.max
import kotlin.math.min

/** A route as a picture to send: the map with the way on it above, where from and where to, and under it every leg with its line, its stops and its times. */
internal object MapShare {
    private const val W = 1080
    private const val INK = 0xFF16181C.toInt(); private const val SOFT = 0xFF6A7078.toInt(); private const val PAPER = 0xFFFFFFFF.toInt(); private const val RULE = 0xFFE4E7EB.toInt()

    /** [map] is what the map shows now, [shown] how much of its height lies free above the sheet. */
    fun picture(map: Bitmap?, shown: Float, r: Route, from: String, stops: List<Place>, to: Place, accent: Int): Bitmap {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val rides = r.legs.any { it.mode != "walk" }
        val rows = if (rides) r.legs.filter { it.mode != "walk" || it.seconds >= 45 } else emptyList()
        val turns = if (rides) emptyList() else r.steps.filter { it.text.isNotBlank() }.take(9)
        val head = if (map != null) 760 else 0
        val h = head + 250 + (if (stops.isEmpty()) 0 else stops.size * 54) + (if (rides) rows.sumOf { height(it) } + 90 else turns.size * 66 + 40) + 70
        val out = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888); val c = Canvas(out); c.drawColor(PAPER)
        if (map != null) { // the free part of the map, filled into the head
            val sh = (map.height * shown.coerceIn(.2f, 1f)).toInt().coerceAtLeast(1); val k = max(W / map.width.toFloat(), head / sh.toFloat()); val sw = min(map.width.toFloat(), W / k); val hh = min(sh.toFloat(), head / k)
            val l = (map.width - sw) / 2; val t = (sh - hh) / 2
            c.drawBitmap(map, android.graphics.Rect(l.toInt(), t.toInt(), (l + sw).toInt(), (t + hh).toInt()), RectF(0f, 0f, W.toFloat(), head.toFloat()), p) }
        val m = 56f; var y = head + 78f
        fun text(s: String, x: Float, base: Float, size: Float, color: Int, bold: Boolean = false, room: Float = W - m - x, right: Boolean = false) {
            p.color = color; p.textSize = size; p.typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL); p.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
            c.drawText(TextUtils.ellipsize(s, android.text.TextPaint(p), room, TextUtils.TruncateAt.END).toString(), x, base, p); p.textAlign = Paint.Align.LEFT }
        text(MapNav.timeText(r.seconds), m, y, 62f, accent, true)
        text(listOfNotNull(if (r.leaves > 0) (if (r.about) "~" else "") + r.clock(r.leaves) + " – " + r.clock(r.arrives) else null, MapNav.distText(r.meters)).joinToString("  ·  "), W - m, y - 6, 38f, SOFT, false, 560f, true)
        // from, the stops, to: dots on one line
        y += 74f; val dots = listOf(from) + stops.map { it.name } + to.name; val x0 = m + 12
        p.color = RULE; c.drawRect(x0 - 3, y - 12, x0 + 3, y - 12 + (dots.size - 1) * 54, p)
        dots.forEachIndexed { i, s -> val last = i == dots.size - 1; p.color = if (last || i == 0) accent else SOFT; c.drawCircle(x0, y - 12, if (last) 14f else 11f, p); if (!last) { p.color = PAPER; c.drawCircle(x0, y - 12, 5.5f, p) }; text(s, m + 48, y, 36f, INK, last); y += 54f }
        y -= 6f; p.color = RULE; c.drawRect(m, y, W - m, y + 2, p); y += 24f
        for (l in rows) { val hh = height(l); if (l.mode == "walk") { dashes(c, p, x0, y + 4, y + hh - 4); text(tr("Walk", "Yürü") + "  " + MapNav.timeText(l.seconds), m + 48, y + 44, 32f, SOFT) }
            else { val col = color(l); p.color = col; c.drawRoundRect(RectF(x0 - 7, y + 6, x0 + 7, y + hh - 6), 7f, 7f, p)
                val name = l.line.ifBlank { MapProviders.kindName(l.mode) }; p.textSize = 34f; p.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD); val nw = min(300f, p.measureText(name)); val light = (android.graphics.Color.red(col) * .3f + android.graphics.Color.green(col) * .59f + android.graphics.Color.blue(col) * .11f) > 178
                p.color = col; c.drawRoundRect(RectF(m + 48, y + 8, m + 48 + nw + 36, y + 62), 12f, 12f, p); text(name, m + 66, y + 47, 34f, if (light) INK else PAPER, true, nw + 2)
                text(if (l.headsign.isNotBlank()) l.headsign else MapProviders.kindName(l.mode), m + 48 + nw + 56, y + 47, 32f, INK, false, W - m - (m + 48 + nw + 56) - 170); text(MapNav.timeText(l.seconds), W - m, y + 47, 30f, SOFT, false, 160f, true)
                text(l.from, m + 48, y + 108, 34f, INK, true, 700f); if (l.dep.isNotBlank()) text(l.dep, W - m, y + 108, 34f, INK, true, 200f, true)
                if (l.stops > 0) text("${l.stops} " + tr(if (l.stops == 1) "stop" else "stops", "durak"), m + 48, y + 154, 28f, SOFT)
                text(l.to, m + 48, y + 202, 34f, INK, true, 700f); if (l.arr.isNotBlank()) text(l.arr, W - m, y + 202, 34f, INK, true, 200f, true) }
            y += hh }
        for (s in turns) { p.color = accent; c.drawCircle(x0, y + 28, 7f, p); text(s.text, m + 48, y + 40, 32f, INK); y += 66f }
        text("Pulse", W - m, h - 34f, 28f, SOFT, true, 300f, true)
        return out
    }
    private fun height(l: Leg) = if (l.mode == "walk") 72 else 232
    private fun color(l: Leg): Int = runCatching { if (l.color.isBlank()) null else android.graphics.Color.parseColor(if (l.color.startsWith("#")) l.color else "#" + l.color) }.getOrNull() ?: transitColor(l.mode).toArgb()
    private fun dashes(c: Canvas, p: Paint, x: Float, y0: Float, y1: Float) { p.color = SOFT; var y = y0 + 6; while (y < y1) { c.drawCircle(x, y, 4f, p); y += 16f } }

    /** Off to whichever app is chosen. */
    fun send(ctx: Context, b: Bitmap, words: String) { runCatching {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }; val f = File(dir, "route.png"); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val u = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TEXT, words).also { it.clipData = android.content.ClipData.newRawUri(null, u) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)) } }
}
