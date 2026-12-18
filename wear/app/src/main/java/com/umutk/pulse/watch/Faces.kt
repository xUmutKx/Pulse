package com.umutk.pulse.watch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.umutk.pulse.watch.ui.W
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/** What a face can show besides the time. -1 / empty when it is not known. */
class FaceInfo(
    val battery: Int = -1,
    val charging: Boolean = false,
    val steps: Int = -1,
    val heart: Int = -1,
    val phoneBattery: Int = -1,
    val nextEvent: String = "",
    val is24: Boolean = true,
)

const val FACE_COUNT = 10
val FACE_NAMES = listOf("Glow", "Classic", "Ultra", "Modular", "Orbit", "Neon", "Windows 11", "Windows 95", "Windows XP", "Windows 7")

/** One of the watch faces of Pulse Watch, drawn whole on a canvas (the round screen is the dial). */
@Composable
fun WatchFace(style: Int, now: Long, info: FaceInfo, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            when (style) {
                0 -> glow(cal, info)
                1 -> classic(cal, info)
                2 -> ultra(cal, info)
                3 -> modular(cal, info)
                4 -> orbit(cal, info)
                5 -> neon(cal, info)
                6 -> win11(cal, info)
                7 -> win95(cal, info)
                8 -> winXp(cal, info)
                else -> win7(cal, info)
            }
        }
    }
}

// ---- drawing helpers -------------------------------------------------------------------------------------------------------------------------

private fun DrawScope.text(s: String, x: Float, y: Float, px: Float, color: Color, bold: Boolean = false, light: Boolean = false, align: android.graphics.Paint.Align = android.graphics.Paint.Align.CENTER, mono: Boolean = false) {
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = px; this.color = color.toArgb(); textAlign = align
        // the watch's font (Settings > Font); the faces' own light / bold weights only with the default font
        typeface = if (W.font != 0) W.typeface(bold) else android.graphics.Typeface.create(if (mono) "monospace" else if (light) "sans-serif-light" else if (bold) "sans-serif-medium" else "sans-serif", if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
    }
    drawContext.canvas.nativeCanvas.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p)
}

private fun two(n: Int) = if (n < 10) "0$n" else "$n"
private fun hours(c: Calendar, i: FaceInfo) = if (i.is24) two(c.get(Calendar.HOUR_OF_DAY)) else (c.get(Calendar.HOUR).let { if (it == 0) 12 else it }).toString()
private val DAYS = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
private fun pt(c: Offset, r: Float, deg: Float) = Offset(c.x + r * cos(Math.toRadians(deg - 90.0)).toFloat(), c.y + r * sin(Math.toRadians(deg - 90.0)).toFloat())

/** A ring gauge: a track, the value as an arc, the label in the middle. */
private fun DrawScope.gauge(c: Offset, r: Float, frac: Float, color: Color, label: String, sub: String) {
    val sw = r * .2f
    drawCircle(Color(0xFF14171D), r, c)
    drawArc(color.copy(alpha = .22f), 135f, 270f, false, Offset(c.x - r * .8f, c.y - r * .8f), Size(r * 1.6f, r * 1.6f), style = Stroke(sw, cap = StrokeCap.Round))
    if (frac > 0f) drawArc(color, 135f, 270f * frac.coerceIn(0f, 1f), false, Offset(c.x - r * .8f, c.y - r * .8f), Size(r * 1.6f, r * 1.6f), style = Stroke(sw, cap = StrokeCap.Round))
    text(label, c.x, c.y - r * .05f, r * .5f, Color.White, bold = true)
    text(sub, c.x, c.y + r * .55f, r * .3f, color)
}

/** The moon's phase, 0 new .. 0.5 full .. 1 new. */
private fun moon(c: Calendar): Float {
    val days = (c.timeInMillis - 947182440000L) / 86_400_000.0 // a new moon: 6 Jan 2000 18:14 UTC
    return ((days % 29.530588) / 29.530588).toFloat().let { if (it < 0) it + 1 else it }
}

private fun DrawScope.moonIcon(c: Offset, r: Float, phase: Float) {
    drawCircle(Color(0xFF2A2F3A), r, c)
    // the lit part: a full disc covered by a shifted dark disc
    val lit = if (phase < .5f) phase * 2 else (1 - phase) * 2
    drawCircle(Color(0xFFF5F1DC), r * (0.4f + .6f * lit), Offset(c.x + (if (phase < .5f) 1 else -1) * r * (1 - lit) * .6f, c.y))
}

// ---- 0. Glow: large light digits in a colour gradient, the seconds as a ring of light ---------------------------------------------------------

private fun DrawScope.glow(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    val a = W.accent
    drawCircle(Brush.radialGradient(listOf(a.copy(alpha = .35f), Color(0xFF0A0F1E), Color.Black), o, r), r, o)
    val sec = c.get(Calendar.SECOND) + c.get(Calendar.MILLISECOND) / 1000f
    for (k in 0 until 60) {
        val on = k <= sec.toInt()
        drawLine(if (on) a else Color.White.copy(alpha = .12f), pt(o, r * .9f, k * 6f), pt(o, r * .97f, k * 6f), if (k % 5 == 0) r * .025f else r * .012f, StrokeCap.Round)
    }
    val t = hours(c, i) + ":" + two(c.get(Calendar.MINUTE))
    text(t, o.x, o.y - r * .05f, r * .5f, Color.White, light = true)
    text("${DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]} ${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]}", o.x, o.y + r * .32f, r * .11f, a, bold = true)
    if (i.battery >= 0) text((if (i.charging) "⚡" else "") + "${i.battery}%", o.x, o.y - r * .45f, r * .1f, Color.White.copy(alpha = .7f))
    if (i.steps >= 0) text("👣 ${i.steps}", o.x, o.y + r * .55f, r * .1f, Color.White.copy(alpha = .7f))
}

// ---- 1. Classic: an analog dial with numerals, a date window and lit hands --------------------------------------------------------------------

private fun DrawScope.classic(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Brush.radialGradient(listOf(Color(0xFF26303F), Color(0xFF0B0E14)), o, r), r, o)
    drawCircle(Color.White.copy(alpha = .08f), r * .98f, o, style = Stroke(r * .02f))
    for (k in 0 until 60) {
        val h = k % 5 == 0
        drawLine(if (h) Color.White else Color.White.copy(alpha = .35f), pt(o, r * (if (h) .8f else .87f), k * 6f), pt(o, r * .92f, k * 6f), if (h) r * .03f else r * .01f, StrokeCap.Round)
    }
    for (h in 1..12) text("$h", pt(o, r * .68f, h * 30f).x, pt(o, r * .68f, h * 30f).y, r * .13f, Color.White.copy(alpha = .85f), light = true)
    // the date window at three
    val dx = o.x + r * .42f
    drawRoundRect(Color.White, Offset(dx - r * .1f, o.y - r * .07f), Size(r * .2f, r * .14f), androidx.compose.ui.geometry.CornerRadius(r * .02f))
    text("${c.get(Calendar.DAY_OF_MONTH)}", dx, o.y, r * .1f, Color.Black, bold = true)
    text("PULSE", o.x, o.y - r * .35f, r * .07f, W.accent, bold = true)
    hands(o, r, c, W.accent)
}

private fun DrawScope.hands(o: Offset, r: Float, c: Calendar, sec: Color) {
    val s = c.get(Calendar.SECOND) + c.get(Calendar.MILLISECOND) / 1000f
    val m = c.get(Calendar.MINUTE) + s / 60f
    val h = c.get(Calendar.HOUR) + m / 60f
    fun hand(deg: Float, len: Float, w: Float, col: Color, tail: Float = .12f) {
        rotate(deg, o) {
            drawLine(Color.Black.copy(alpha = .5f), Offset(o.x + w * .4f, o.y + r * tail + w * .4f), Offset(o.x + w * .4f, o.y - r * len + w * .4f), w, StrokeCap.Round)
            drawLine(col, Offset(o.x, o.y + r * tail), Offset(o.x, o.y - r * len), w, StrokeCap.Round)
        }
    }
    hand(h * 30f, .5f, r * .06f, Color.White)
    hand(m * 6f, .76f, r * .04f, Color.White)
    hand(s * 6f, .86f, r * .014f, sec, .2f)
    drawCircle(sec, r * .035f, o); drawCircle(Color.Black, r * .012f, o)
}

// ---- 2. Ultra: everything at once (four rings, the moon, the day's progress, the seconds, the next event) --------------------------------------

private fun DrawScope.ultra(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Color.Black, r, o)
    // the outer scale: the hours of the day, the day's progress in orange
    val dayFrac = (c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)) / 1440f
    drawArc(Color(0xFF2B1A0A), -90f, 360f, false, Offset(o.x - r * .94f, o.y - r * .94f), Size(r * 1.88f, r * 1.88f), style = Stroke(r * .05f))
    drawArc(Brush.sweepGradient(listOf(Color(0xFFFF6D00), Color(0xFFFFAB00), Color(0xFFFF6D00)), o), -90f, 360f * dayFrac, false, Offset(o.x - r * .94f, o.y - r * .94f), Size(r * 1.88f, r * 1.88f), style = Stroke(r * .05f))
    for (h in 0 until 24) {
        val p = pt(o, r * .83f, h * 15f)
        if (h % 6 == 0) text("$h", p.x, p.y, r * .07f, Color(0xFFFFAB00), bold = true) else drawCircle(Color.White.copy(alpha = .3f), r * .008f, p)
    }
    // the time
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)), o.x, o.y - r * .02f, r * .32f, Color.White, bold = true, mono = false)
    text(two(c.get(Calendar.SECOND)), o.x + r * .6f, o.y - r * .02f, r * .09f, Color(0xFFFF6D00), bold = true)
    text("${DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]}  ${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]}", o.x, o.y - r * .25f, r * .085f, Color(0xFFFFAB00), bold = true)
    // the four rings
    val g = r * .17f
    gauge(Offset(o.x - r * .42f, o.y - r * .46f), g, i.battery / 100f, if (i.battery in 0..19) W.red else Color(0xFF00E676), if (i.battery >= 0) "${i.battery}" else "–", "⌚")
    gauge(Offset(o.x + r * .42f, o.y - r * .46f), g, i.phoneBattery / 100f, Color(0xFF40C4FF), if (i.phoneBattery >= 0) "${i.phoneBattery}" else "–", "📱")
    gauge(Offset(o.x - r * .42f, o.y + r * .42f), g, i.steps / 10000f, Color(0xFFFFD740), if (i.steps >= 0) (if (i.steps >= 1000) "${i.steps / 1000}k" else "${i.steps}") else "–", "👣")
    gauge(Offset(o.x + r * .42f, o.y + r * .42f), g, (i.heart - 40) / 140f, Color(0xFFFF5252), if (i.heart > 0) "${i.heart}" else "–", "♥")
    moonIcon(Offset(o.x, o.y + r * .5f), r * .07f, moon(c))
    val ev = i.nextEvent.ifEmpty { "Week ${c.get(Calendar.WEEK_OF_YEAR)}" }
    text(if (ev.length > 22) ev.take(21) + "…" else ev, o.x, o.y + r * .22f, r * .075f, Color.White.copy(alpha = .75f))
}

// ---- 3. Modular: the time large at the top, three tiles under it ------------------------------------------------------------------------------

private fun DrawScope.modular(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Color(0xFF07090D), r, o)
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)), o.x, o.y - r * .38f, r * .34f, Color.White, bold = true)
    text("${DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]} ${c.get(Calendar.DAY_OF_MONTH)}", o.x, o.y - r * .1f, r * .1f, W.accent, bold = true)
    val tiles = listOf(
        Triple("${i.battery.coerceAtLeast(0)}%", "BATTERY", Color(0xFF00C853)),
        Triple(if (i.steps >= 0) "${i.steps}" else "–", "STEPS", Color(0xFFFFAB00)),
        Triple(if (i.heart > 0) "${i.heart}" else "–", "BPM", Color(0xFFFF5252)),
    )
    val w = r * .52f; val h = r * .42f; val top = o.y + r * .04f
    tiles.forEachIndexed { k, (v, l, col) ->
        val x = o.x - w * 1.5f - r * .04f + k * (w + r * .04f)
        drawRoundRect(Brush.verticalGradient(listOf(col.copy(alpha = .35f), col.copy(alpha = .12f)), top, top + h), Offset(x, top), Size(w, h), androidx.compose.ui.geometry.CornerRadius(r * .1f))
        text(v, x + w / 2, top + h * .42f, r * .12f, Color.White, bold = true)
        text(l, x + w / 2, top + h * .78f, r * .06f, col, bold = true)
    }
    if (i.nextEvent.isNotEmpty()) text(i.nextEvent.take(24), o.x, o.y + r * .62f, r * .075f, Color.White.copy(alpha = .7f))
    // the seconds round the edge
    drawArc(W.accent, -90f, 6f * c.get(Calendar.SECOND), false, Offset(o.x - r * .97f, o.y - r * .97f), Size(r * 1.94f, r * 1.94f), style = Stroke(r * .02f, cap = StrokeCap.Round))
}

// ---- 4. Orbit: the hour, the minute and the second are planets on three orbits ---------------------------------------------------------------

private fun DrawScope.orbit(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Brush.radialGradient(listOf(Color(0xFF1A0F33), Color.Black), o, r), r, o)
    // stars
    val rnd = java.util.Random(7)
    repeat(60) { drawCircle(Color.White.copy(alpha = .2f + rnd.nextFloat() * .5f), r * .006f * (1 + rnd.nextFloat()), Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)) }
    val s = c.get(Calendar.SECOND) + c.get(Calendar.MILLISECOND) / 1000f
    val m = c.get(Calendar.MINUTE) + s / 60f
    val h = c.get(Calendar.HOUR) + m / 60f
    listOf(Triple(.38f, h * 30f, Color(0xFFFFAB40)), Triple(.62f, m * 6f, Color(0xFF40C4FF)), Triple(.86f, s * 6f, Color(0xFFFF4081))).forEachIndexed { k, (rr, deg, col) ->
        drawCircle(Color.White.copy(alpha = .1f), r * rr, o, style = Stroke(r * .006f))
        val p = pt(o, r * rr, deg)
        val pr = r * (.09f - k * .022f)
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .5f), Color.Transparent), p, pr * 2.2f), pr * 2.2f, p)
        drawCircle(Brush.radialGradient(listOf(Color.White, col), Offset(p.x - pr * .3f, p.y - pr * .3f), pr * 1.2f), pr, p)
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFFF9100)), o, r * .12f), r * .12f, o)
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)), o.x, o.y + r * .22f, r * .1f, Color.White.copy(alpha = .8f), bold = true)
}

// ---- 5. Neon: tube digits in two colours with a soft glow ------------------------------------------------------------------------------------

private fun DrawScope.neon(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Brush.linearGradient(listOf(Color(0xFF12002B), Color(0xFF001A2B)), Offset(0f, 0f), Offset(size.width, size.height)), r, o)
    val pink = Color(0xFFFF2BD6); val cyan = Color(0xFF00E5FF)
    for (k in 3 downTo 1) {
        text(hours(c, i), o.x - r * .25f, o.y - r * .12f, r * .5f, pink.copy(alpha = .12f * k), bold = true)
        text(two(c.get(Calendar.MINUTE)), o.x + r * .28f, o.y + r * .22f, r * .5f, cyan.copy(alpha = .12f * k), bold = true)
    }
    text(hours(c, i), o.x - r * .25f, o.y - r * .12f, r * .46f, pink, light = true)
    text(two(c.get(Calendar.MINUTE)), o.x + r * .28f, o.y + r * .22f, r * .46f, cyan, light = true)
    text("${DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]} ${c.get(Calendar.DAY_OF_MONTH)}", o.x + r * .3f, o.y - r * .3f, r * .09f, Color.White.copy(alpha = .8f), bold = true)
    if (i.battery >= 0) text("${i.battery}%", o.x - r * .28f, o.y + r * .36f, r * .09f, Color.White.copy(alpha = .8f), bold = true)
    drawArc(Brush.sweepGradient(listOf(pink, cyan, pink), o), -90f, 6f * c.get(Calendar.SECOND), false, Offset(o.x - r * .95f, o.y - r * .95f), Size(r * 1.9f, r * 1.9f), style = Stroke(r * .03f, cap = StrokeCap.Round))
}

// ---- 6-9. Pulse's looks: Windows 11, 95, XP and 7 (wear/PLAN.md part 7) ------------------------------------------------------------------------

/** Windows 11: the Bloom wallpaper's soft curves, the lock screen's big time and date, the taskbar along the bottom arc with the tray's battery. */
private fun DrawScope.win11(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Color.Black, r, o)
    val blue = Color(0xFF0067C0); val light = Color(0xFF4CC2FF)
    // the bloom: three soft petals from the lower left
    for ((k, col) in listOf(Color(0xFF00305E), Color(0xFF0050A0), blue).withIndex()) {
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .9f), Color.Transparent), Offset(o.x - r * (.5f - k * .15f), o.y + r * (.55f - k * .1f)), r * (1.1f - k * .2f)),
            r * (1.1f - k * .2f), Offset(o.x - r * (.5f - k * .15f), o.y + r * (.55f - k * .1f)))
    }
    drawCircle(Brush.radialGradient(listOf(light.copy(alpha = .35f), Color.Transparent), Offset(o.x + r * .3f, o.y + r * .2f), r * .7f), r * .7f, Offset(o.x + r * .3f, o.y + r * .2f))
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)), o.x, o.y - r * .2f, r * .48f, Color.White, bold = true)
    val day = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")[c.get(Calendar.DAY_OF_WEEK) - 1]
    val mon = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")[c.get(Calendar.MONTH)]
    text("$day, $mon ${c.get(Calendar.DAY_OF_MONTH)}", o.x, o.y + r * .2f, r * .11f, Color.White.copy(alpha = .9f))
    // the taskbar: a frosted band on the lower part of the circle, the Start logo in the middle, the tray on its right
    val top = o.y + r * .58f
    drawRect(Color(0xFF202020).copy(alpha = .85f), Offset(0f, top), Size(size.width, size.height - top))
    drawLine(Color.White.copy(alpha = .12f), Offset(0f, top), Offset(size.width, top), 1.5f)
    val s = r * .07f; val lx = o.x - s * 1.6f; val ly = top + r * .12f
    for (dx in 0..1) for (dy in 0..1) drawRect(light, Offset(lx + dx * s * 1.1f, ly + dy * s * 1.1f), Size(s, s))
    drawRoundRect(Color.White.copy(alpha = .14f), Offset(o.x + s * .6f, ly), Size(s * 2.1f, s * 2.1f), androidx.compose.ui.geometry.CornerRadius(s * .4f))
    text("⌕", o.x + s * 1.65f, ly + s * 1.05f, s * 1.6f, Color.White)
    if (i.battery >= 0) text("${i.battery}%", o.x + r * .48f, ly + s * 1.05f, r * .085f, Color.White)
    if (i.phoneBattery >= 0) text("📱${i.phoneBattery}%", o.x - r * .5f, ly + s * 1.05f, r * .08f, Color.White.copy(alpha = .8f))
}

/** Windows 95: teal desktop, a grey window with a navy title bar ("Clock"), raised 3D edges and the digital time inside, the taskbar's Start button. */
private fun DrawScope.win95(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Color(0xFF008080), r, o)
    val grey = Color(0xFFC0C0C0); val dark = Color(0xFF808080); val navy = Color(0xFF000080)
    fun bevel(l: Float, t: Float, w: Float, h: Float, sunk: Boolean = false) {
        drawRect(grey, Offset(l, t), Size(w, h))
        val a = if (sunk) dark else Color.White; val b = if (sunk) Color.White else Color.Black
        drawLine(a, Offset(l, t), Offset(l + w, t), 2f); drawLine(a, Offset(l, t), Offset(l, t + h), 2f)
        drawLine(b, Offset(l, t + h), Offset(l + w, t + h), 2f); drawLine(b, Offset(l + w, t), Offset(l + w, t + h), 2f)
    }
    val w = r * 1.3f; val h = r * .8f; val l = o.x - w / 2; val t = o.y - h / 2 - r * .1f
    bevel(l, t, w, h)
    drawRect(navy, Offset(l + 3f, t + 3f), Size(w - 6f, r * .14f))
    text("Clock", l + r * .06f, t + 3f + r * .07f, r * .09f, Color.White, bold = true, align = android.graphics.Paint.Align.LEFT)
    bevel(l + w - r * .15f, t + r * .025f, r * .11f, r * .1f); text("×", l + w - r * .095f, t + r * .075f, r * .09f, Color.Black, bold = true)
    bevel(l + r * .06f, t + r * .22f, w - r * .12f, h - r * .3f, sunk = true)
    drawRect(Color.Black, Offset(l + r * .08f, t + r * .24f), Size(w - r * .16f, h - r * .34f))
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)) + ":" + two(c.get(Calendar.SECOND)), o.x, t + r * .24f + (h - r * .34f) / 2, r * .25f, Color(0xFF00FF00), mono = true)
    // the taskbar at the bottom with Start and the tray clock
    val tb = o.y + r * .55f
    drawRect(grey, Offset(0f, tb), Size(size.width, size.height - tb)); drawLine(Color.White, Offset(0f, tb + 1f), Offset(size.width, tb + 1f), 2f)
    bevel(o.x - r * .5f, tb + r * .05f, r * .42f, r * .17f); text("Start", o.x - r * .29f, tb + r * .135f, r * .1f, Color.Black, bold = true)
    bevel(o.x + r * .05f, tb + r * .05f, r * .45f, r * .17f, sunk = true)
    text(if (i.battery >= 0) "🔋${i.battery}%" else "${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}", o.x + r * .275f, tb + r * .135f, r * .085f, Color.Black)
}

/** Windows XP: the Bliss hill under a blue sky, the Luna taskbar with its green Start button, the time in the blue tray. */
private fun DrawScope.winXp(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF2A6FD6), Color(0xFF7DB4F0), Color(0xFFBFDDF8)), 0f, size.height * .7f), r, o)
    // clouds and the hill
    drawCircle(Color.White.copy(alpha = .55f), r * .18f, Offset(o.x - r * .4f, o.y - r * .55f)); drawCircle(Color.White.copy(alpha = .55f), r * .14f, Offset(o.x - r * .2f, o.y - r * .5f))
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF6FB63A), Color(0xFF2E7D1E)), o.y + r * .1f, o.y + r), r * 1.3f, Offset(o.x + r * .2f, o.y + r * 1.45f))
    text(hours(c, i) + ":" + two(c.get(Calendar.MINUTE)), o.x, o.y - r * .2f, r * .42f, Color.White, bold = true)
    text("${DAYS[c.get(Calendar.DAY_OF_WEEK) - 1]} ${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS[c.get(Calendar.MONTH)]}", o.x, o.y + r * .1f, r * .1f, Color.White, bold = true)
    // the Luna taskbar
    val tb = o.y + r * .55f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3F8CF3), Color(0xFF245EDB), Color(0xFF1941A5)), tb, size.height), Offset(0f, tb), Size(size.width, size.height - tb))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5EB65A), Color(0xFF3C9B37), Color(0xFF2F7E2C)), tb, tb + r * .2f), Offset(o.x - r * .6f, tb), Size(r * .5f, r * .2f), androidx.compose.ui.geometry.CornerRadius(r * .1f))
    text("start", o.x - r * .35f, tb + r * .1f, r * .11f, Color.White, bold = true)
    drawRect(Brush.verticalGradient(listOf(Color(0xFF13A8F0), Color(0xFF0F86D6)), tb, size.height), Offset(o.x + r * .05f, tb), Size(r * .6f, size.height - tb))
    text(if (i.battery >= 0) "${i.battery}%" else "", o.x + r * .35f, tb + r * .1f, r * .09f, Color.White)
}

/** Windows 7: the Aero desktop gadget clock (a silver dial with a glass dome) on the Harmony wallpaper's blue glow. */
private fun DrawScope.win7(c: Calendar, i: FaceInfo) {
    val r = size.minDimension / 2; val o = center
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3FA9F5), Color(0xFF0D4C8C), Color(0xFF051B33)), Offset(o.x + r * .2f, o.y + r * .3f), r * 1.3f), r, o)
    val g = r * .78f
    drawCircle(Brush.linearGradient(listOf(Color(0xFFF4F4F4), Color(0xFF8F8F8F), Color(0xFFE0E0E0)), Offset(o.x - g, o.y - g), Offset(o.x + g, o.y + g)), g, o)
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFE6EEF5)), o, g * .9f), g * .9f, o)
    for (k in 0 until 12) drawLine(Color(0xFF333333), pt(o, g * .74f, k * 30f), pt(o, g * .84f, k * 30f), if (k % 3 == 0) r * .03f else r * .015f, StrokeCap.Round)
    for (h in listOf(12, 3, 6, 9)) text("$h", pt(o, g * .6f, h * 30f).x, pt(o, g * .6f, h * 30f).y, r * .11f, Color(0xFF333333))
    val s = c.get(Calendar.SECOND) + c.get(Calendar.MILLISECOND) / 1000f
    val m = c.get(Calendar.MINUTE) + s / 60f; val h = c.get(Calendar.HOUR) + m / 60f
    rotate(h * 30f, o) { drawLine(Color(0xFF222222), o, Offset(o.x, o.y - g * .45f), r * .045f, StrokeCap.Round) }
    rotate(m * 6f, o) { drawLine(Color(0xFF222222), o, Offset(o.x, o.y - g * .7f), r * .03f, StrokeCap.Round) }
    rotate(s * 6f, o) { drawLine(Color(0xFFD32F2F), Offset(o.x, o.y + g * .12f), Offset(o.x, o.y - g * .78f), r * .012f, StrokeCap.Round) }
    drawCircle(Color(0xFF222222), r * .03f, o)
    // the glass: a light from the top
    drawArc(Brush.verticalGradient(listOf(Color.White.copy(alpha = .55f), Color.Transparent), o.y - g, o.y), 180f, 180f, true, Offset(o.x - g * .85f, o.y - g * .9f), Size(g * 1.7f, g * 1.2f))
    if (i.battery >= 0) text("${i.battery}%", o.x, o.y + g * 1.12f, r * .09f, Color.White.copy(alpha = .85f), bold = true)
}
