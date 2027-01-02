package com.umutk.pulse.extras.launcher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The living sky behind the station: stars at night, a meteor now and then, the moon as it is today, a soft aurora, a spacewalker and a rocket that docks twice a day. */
internal object SkyLife {
    fun on() = LauncherPrefs.lxOn("sky.life", false)

    /** How much of the night it is: 1 from 21 to 5, fading through dusk and dawn. */
    private fun night(hour: Float) = when {
        hour >= 21f || hour < 5f -> 1f
        hour >= 18f -> (hour - 18f) / 3f
        hour < 7f -> (7f - hour) / 2f
        else -> 0f
    }

    /** 0 new moon, .5 full: counted from the new moon of 6 January 2000. */
    private fun moonPhase(now: Long): Float = (((now - 947182440000L) / 86400000.0 / 29.530588853) % 1.0).toFloat()

    fun DrawScope.draw(t: Float, u: Float, station: Offset, dim: Float) {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
        val n = night(hour)
        val w = size.width; val h = size.height
        if (n > .02f) {
            // the stars keep their places: each from its number
            for (i in 0 until 70) {
                val x = ((i * 73 + 17) % 101) / 101f * w; val y = ((i * 37 + 5) % 89) / 89f * h * .62f
                val a = n * dim * (.35f + .35f * sin(t * (.6f + i % 5 * .3f) + i))
                drawCircle(Color.White.copy(alpha = a.coerceIn(0f, 1f)), (1f + i % 3 * .6f) * u * .8f, Offset(x, y))
            }
            // aurora: two slow ribbons, most of the time hardly there
            val strength = n * dim * .16f * (.5f + .5f * sin(t * .05f))
            for (k in 0..1) {
                val base = h * (.12f + k * .07f)
                val path = Path().apply {
                    moveTo(0f, base)
                    for (s in 0..12) lineTo(w * s / 12f, base + sin(s * .7f + t * (.14f + k * .05f)) * h * .025f)
                    for (s in 12 downTo 0) lineTo(w * s / 12f, base + h * .1f + sin(s * .5f + t * .11f + k) * h * .03f)
                    close()
                }
                val c = if (k == 0) Color(0xFF3CF2A0) else Color(0xFF7B6CFF)
                drawPath(path, Brush.verticalGradient(listOf(Color.Transparent, c.copy(alpha = strength), Color.Transparent), base - h * .03f, base + h * .13f))
            }
        }
        // a meteor every eleven seconds or so, each on its own line
        val slot = (t / 11f).toInt(); val into = t - slot * 11f
        if (into < .8f) {
            val k = into / .8f
            val from = Offset(((slot * 47 + 13) % 97) / 97f * w * .8f + w * .2f, ((slot * 29) % 41) / 41f * h * .25f)
            val head = from + Offset(-w * .28f * k, h * .14f * k)
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = (1f - k) * dim)), head + Offset(40 * u, -20 * u), head), head + Offset(40 * u, -20 * u), head, 2.2f * u, StrokeCap.Round)
        }
        val theme = SpaceKit.theme().id
        if (theme == "moon" || theme == "mars") ground(theme == "mars", dim)
        moon(Offset(w * .86f, h * .09f), 16 * u, moonPhase(System.currentTimeMillis()), dim * (.35f + .65f * n))
        // the spacewalker, on a tether, going slowly round the station
        val a = t * .09f
        val man = station + Offset(cos(a) * 120 * u, sin(a) * 52 * u + sin(t * .7f) * 3 * u)
        drawLine(Color.White.copy(alpha = .25f * dim), station, man, 1f * u)
        translate(man.x, man.y) {
            val white = Color(0xFFE8ECF2).copy(alpha = dim)
            drawRoundRect(Color(0xFF9AA3B0).copy(alpha = dim), Offset(-8 * u, -5 * u), Size(5 * u, 11 * u), androidx.compose.ui.geometry.CornerRadius(2 * u))
            drawRoundRect(white, Offset(-4 * u, -4 * u), Size(9 * u, 11 * u), androidx.compose.ui.geometry.CornerRadius(3 * u))
            drawCircle(white, 5 * u, Offset(.5f * u, -8 * u))
            drawCircle(Color(0xFF3A5A80).copy(alpha = dim), 3 * u, Offset(1.8f * u, -8 * u))
            drawLine(white, Offset(4 * u, -1 * u), Offset(10 * u, -4 * u + sin(t * .9f) * 2 * u), 3 * u, StrokeCap.Round)
            drawLine(white, Offset(-1 * u, 7 * u), Offset(-4 * u, 13 * u), 3 * u, StrokeCap.Round)
            drawLine(white, Offset(3 * u, 7 * u), Offset(4 * u, 13 * u), 3 * u, StrokeCap.Round)
        }
        // twice a day, at nine: a capsule comes up, stays a minute and leaves
        val min = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
        if ((cal.get(Calendar.HOUR_OF_DAY) == 9 || cal.get(Calendar.HOUR_OF_DAY) == 21) && min < 3f) {
            val near = 1f - (abs(min - 1.5f) - .5f).coerceIn(0f, 1f)
            val port = station + Offset(0f, 30 * u)
            val at = Offset(w * .5f + (port.x - w * .5f) * near, h * .85f + (port.y - h * .85f) * near)
            if (near < .97f) drawCircle(Brush.radialGradient(listOf(Color(0xCCFFB347), Color.Transparent), at + Offset(0f, 16 * u), 12 * u), 12 * u, at + Offset(0f, 16 * u))
            drawPath(Path().apply { moveTo(at.x, at.y - 12 * u); lineTo(at.x + 7 * u, at.y + 8 * u); lineTo(at.x - 7 * u, at.y + 8 * u); close() }, Color(0xFFE8ECF2).copy(alpha = dim))
        }
    }

    /** The curve of the ground under the sky, with its craters: grey for the Moon, rust for Mars. */
    private fun DrawScope.ground(mars: Boolean, a: Float) {
        val w = size.width; val h = size.height
        val top = if (mars) Color(0xFFB4562E) else Color(0xFF9AA0A8); val low = if (mars) Color(0xFF3A160B) else Color(0xFF24272C)
        val edge = h * .86f
        drawOval(Brush.verticalGradient(listOf(top.copy(alpha = a), low.copy(alpha = a)), edge, h), Offset(-w * .4f, edge), Size(w * 1.8f, h * .7f))
        for (i in 0 until 9) {
            val x = ((i * 43 + 7) % 53) / 53f * w; val y = edge + h * .035f + ((i * 31) % 17) / 17f * h * .09f
            val r = w * (.012f + (i % 4) * .008f)
            drawOval(low.copy(alpha = a * .55f), Offset(x - r, y - r * .35f), Size(r * 2, r * .7f))
            drawOval(Color.White.copy(alpha = a * .18f), Offset(x - r, y - r * .35f), Size(r * 2, r * .7f), style = Stroke(1.5f))
        }
    }

    private fun DrawScope.moon(at: Offset, r: Float, phase: Float, a: Float) {
        drawCircle(Color(0xFF2A3040).copy(alpha = a * .8f), r, at)
        // the lit side: half a circle, and the terminator as half an ellipse
        val waxing = phase < .5f
        val k = cos(phase * 2f * PI.toFloat())
        val lit = Path().apply {
            for (i in 0..24) { val y = -r + 2 * r * i / 24f; val x = kotlin.math.sqrt((r * r - y * y).coerceAtLeast(0f)) * (if (waxing) 1f else -1f); if (i == 0) moveTo(at.x + x, at.y + y) else lineTo(at.x + x, at.y + y) }
            for (i in 24 downTo 0) { val y = -r + 2 * r * i / 24f; val x = kotlin.math.sqrt((r * r - y * y).coerceAtLeast(0f)) * k * (if (waxing) 1f else -1f); lineTo(at.x + x, at.y + y) }
            close()
        }
        drawPath(lit, Color(0xFFF1EFE4).copy(alpha = a))
        drawCircle(Color.White.copy(alpha = a * .15f), r * 1.5f, at, style = Stroke(r * .25f))
    }
}
