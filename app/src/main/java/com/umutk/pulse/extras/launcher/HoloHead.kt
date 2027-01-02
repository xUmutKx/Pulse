package com.umutk.pulse.extras.launcher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/*
 * The voice helper's head: a real 3D mesh (rings from the crown to the shoulders) turned and projected each frame and drawn as a hologram.
 * It looks about while idle, tips its head while it listens, looks up while it thinks and moves its lips while it speaks.
 */
internal object HoloHead {
    private const val N = 36
    // from the crown (-1) to the shoulders: height, half width, depth to the front, depth to the back
    private val P = floatArrayOf(-1f, .02f, .02f, .02f, -.96f, .26f, .24f, .28f, -.88f, .44f, .42f, .50f, -.74f, .57f, .56f, .66f, -.56f, .64f, .64f, .74f, -.38f, .66f, .68f, .76f,
        -.22f, .65f, .63f, .74f, -.10f, .63f, .64f, .70f, .02f, .62f, .66f, .64f, .14f, .60f, .66f, .56f, .26f, .55f, .65f, .46f, .38f, .50f, .63f, .36f, .48f, .43f, .62f, .30f,
        .58f, .32f, .58f, .28f, .66f, .20f, .48f, .28f, .72f, .25f, .22f, .34f, .86f, .25f, .20f, .36f, 1f, .30f, .24f, .40f, 1.10f, .62f, .32f, .46f, 1.20f, 1.02f, .38f, .50f, 1.34f, 1.22f, .40f, .52f)
    private val ROWS = P.size / 4

    private fun g(a: Float, s: Float) = exp(-(a / s) * (a / s))

    fun DrawScope.holoHead(c: Offset, r: Float, t: Float, mood: Int, glow: Color) {
        val yaw = when (mood) { 1 -> .12f * sin(t * .9f); 2 -> .35f + .1f * sin(t * 2f); 3 -> .1f * sin(t * 1.7f); else -> .55f * sin(t * .45f) }
        val pitch = when (mood) { 2 -> -.18f; 3 -> .04f * sin(t * 5f); else -> .05f }
        val roll = if (mood == 1) .14f else 0f
        val mouth = if (mood == 3) abs(sin(t * 9f) * sin(t * 5.3f)) else 0f
        val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch); val cr = cos(roll); val sr = sin(roll)
        // a point of the head, turned about the neck and projected; z comes back for how bright it is drawn
        fun put(x0: Float, y0: Float, z0: Float, out: FloatArray, at: Int) {
            var x = x0; var y = y0; var z = z0
            if (y0 < .8f) { val x1 = x * cy + z * sy; z = -x * sy + z * cy; x = x1; val y1 = y * cp - z * sp; z = y * sp + z * cp; y = y1; val dy = y - .7f; val x2 = x * cr - dy * sr; y = .7f + x * sr + dy * cr; x = x2 }
            val k = 4f / (4f - z)
            out[at] = c.x + x * k * r; out[at + 1] = c.y + y * k * r; out[at + 2] = z
        }
        val v = FloatArray(ROWS * N * 3)
        for (i in 0 until ROWS) {
            val y = P[i * 4]; val w = P[i * 4 + 1]
            for (k in 0 until N) {
                val a = 2f * PI.toFloat() * k / N; val s = sin(a); val co = cos(a)
                val x = w * s; var z = P[i * 4 + if (co > 0f) 2 else 3] * co; var yy = y
                if (co > 0f && y < .70f) {
                    z += .22f * g(x, .09f) * g(y - .14f, .09f) + .10f * g(x, .07f) * g(y + .02f, .12f)   // the nose
                    z -= .12f * g(abs(x) - .25f, .12f) * g(y + .08f, .08f)                               // the eye sockets
                    z += .07f * g(abs(x) - .25f, .22f) * g(y + .22f, .06f) + .05f * g(x, .18f) * g(y - .38f, .05f) + .06f * g(x, .14f) * g(y - .60f, .07f)   // brow, lips, chin
                    if (y > .36f) yy += mouth * .09f * g(x, .30f)
                }
                put(x, yy, z, v, (i * N + k) * 3)
            }
        }
        // the lines are gathered by depth: far ones faint and thin, near ones bright
        val paths = Array(4) { Path() }
        fun line(a: Int, b: Int) {
            val z = (v[a + 2] + v[b + 2]) / 2f
            val p = paths[((z + .6f) * 2.6f).toInt().coerceIn(0, 3)]
            p.moveTo(v[a], v[a + 1]); p.lineTo(v[b], v[b + 1])
        }
        for (i in 0 until ROWS) for (k in 0 until N) {
            val a = (i * N + k) * 3
            line(a, (i * N + (k + 1) % N) * 3)
            if (i + 1 < ROWS && k % 2 == 0) line(a, a + N * 3)
        }
        for ((j, p) in paths.withIndex()) {
            val alpha = floatArrayOf(.10f, .24f, .52f, .88f)[j]
            if (j >= 2) drawPath(p, glow.copy(alpha = alpha * .22f), style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx()))
            drawPath(p, glow.copy(alpha = alpha), style = androidx.compose.ui.graphics.drawscope.Stroke((if (j < 2) .6f else 1f).dp.toPx()))
        }
        // eyes and mouth, drawn on the face as it turns
        val q = FloatArray(3)
        fun shape(cx: Float, cy0: Float, z: Float, wide: Float, tall: Float): Path {
            val p = Path()
            for (i in 0..16) { val a = 2f * PI.toFloat() * i / 16; put(cx + wide * cos(a), cy0 + tall * sin(a), z, q, 0); if (i == 0) p.moveTo(q[0], q[1]) else p.lineTo(q[0], q[1]) }
            p.close(); return p
        }
        val blink = if (t % 4.2f < .13f) .15f else 1f
        for (s in floatArrayOf(-.25f, .25f)) { val e = shape(s, -.08f, .60f, .105f, .032f * blink); drawPath(e, glow.copy(alpha = .5f), style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx())); drawPath(e, Color(0xFFE4F8FF)) }
        drawPath(shape(0f, .40f + mouth * .045f, .66f, .17f, .012f + mouth * .06f), glow, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        // a scanning line runs down the face
        val scan = c.y + r * (((t * .55f) % 2.4f) - 1.1f)
        drawLine(glow.copy(alpha = .35f), Offset(c.x - r * .8f, scan), Offset(c.x + r * .8f, scan), 1.dp.toPx())
    }
}
