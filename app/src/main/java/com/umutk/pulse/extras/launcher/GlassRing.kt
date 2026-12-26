package com.umutk.pulse.extras.launcher

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The glass ring of the taskbar as a picture: a broad flat ring of smoked glass on a dark metal foot, a line of light along its inner edge and lamps in its side,
 * and what they throw on the ground. Reckoned point by point once and kept, so turning the programs on it costs nothing. Nothing here knows of Android.
 */
internal object GlassRing {
    /** The hole's share of the radius, the slab's height, and the circle the programs stand on. */
    const val HOLE = .735f
    const val THICK = .085f
    const val MID = .868f

    /** The light at [t] across the ring (0 left, 1 right): blue, cyan, white, warm gold, or shades of one colour. */
    fun lamp(t: Float, one: Int?): FloatArray {
        if (one != null) { val k = .75f + .45f * (1f - abs(t * 2 - 1)); val r = (one shr 16 and 255) / 255f; val g = (one shr 8 and 255) / 255f; val b = (one and 255) / 255f; val w = .22f * (1f - abs(t * 2 - 1)); return floatArrayOf(min(1f, r * k + w), min(1f, g * k + w), min(1f, b * k + w)) }
        val i = (t.coerceIn(0f, 1f) * (STOPS.size - 1)); val a = min(STOPS.size - 2, i.toInt()); val f = i - a; return FloatArray(3) { STOPS[a][it] + (STOPS[a + 1][it] - STOPS[a][it]) * f }
    }
    private val STOPS = arrayOf(floatArrayOf(.43f, .47f, 1f), floatArrayOf(.38f, .66f, 1f), floatArrayOf(.42f, .88f, 1f), floatArrayOf(.80f, .95f, 1f), floatArrayOf(1f, .92f, .78f), floatArrayOf(1f, .80f, .54f), floatArrayOf(1f, .72f, .42f))
    private fun step(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }

    /**
     * The picture, [w] by [h], colours multiplied by their cover. The ring's middle is at ([cx], [cy]), [r] its radius, [lie] the sine of the angle it is seen at.
     * [clear]: how much of what lies behind shows through the glass; [light]: how strong the lamps are; [one]: a single colour for them.
     */
    fun paint(w: Int, h: Int, cx: Float, cy: Float, r: Float, lie: Float, clear: Float, light: Float, one: Int?, fine: Boolean): IntArray {
        val out = IntArray(w * h); val ri = r * HOLE; val th = r * THICK; val c = FloatArray(4); val sum = FloatArray(4); val n = if (fine) 2 else 1
        val lamps = Array(65) { lamp(it / 64f, one) }
        for (y in 0 until h) for (x in 0 until w) {
            sum.fill(0f)
            for (j in 0 until n) for (i in 0 until n) { point(x + (i + .5f) / n - cx, y + (j + .5f) / n - cy, r, ri, th, lie, clear, light, lamps, c); for (k in 0..3) sum[k] += c[k] }
            val q = 255f / (n * n); val a = min(255f, sum[3] * q)
            if (a > .4f || sum[0] + sum[1] + sum[2] > .004f) out[y * w + x] = (a.toInt() shl 24) or (min(a, sum[0] * q).toInt() shl 16) or (min(a, sum[1] * q).toInt() shl 8) or min(a, sum[2] * q).toInt()
        }
        return out
    }

    /** One point, in pixels from the middle: red, green, blue (multiplied) and cover into [c]. */
    private fun point(x: Float, y: Float, r: Float, ri: Float, th: Float, lie: Float, clear: Float, light: Float, lamps: Array<FloatArray>, c: FloatArray) {
        c.fill(0f); val v = y / lie; val rho = hypot(x, v); val lm = lamps[((x / r + 1) * 32).toInt().coerceIn(0, 64)]
        fun lay(cr: Float, cg: Float, cb: Float, a: Float) { val k = 1 - a; c[0] = c[0] * k + cr * a; c[1] = c[1] * k + cg * a; c[2] = c[2] * k + cb * a; c[3] = c[3] * k + a }
        fun shine(k: Float) { val q = k * light; c[0] += lm[0] * q; c[1] += lm[1] * q; c[2] += lm[2] * q; c[3] = max(c[3], min(1f, max(c[0], max(c[1], c[2])))) }
        val turn = atan2(v, x) // 0 right, + towards the eye
        val front = if (abs(x) < r) lie * sqrt(r * r - x * x) else -1f
        val back = if (abs(x) < ri) -lie * sqrt(ri * ri - x * x) else 1f
        when {
            rho <= r && rho >= ri -> { // the glass on top
                val s = (rho - ri) / (r - ri); val px = 1f / r
                // the sky in it: broad soft bands that turn with the angle, as on turned metal under glass
                val sheen = .5f + .5f * sin(turn * 2f + .9f); val sheen2 = max(0f, sin(turn * 3f - 1.1f)); fun at(a: Float, k: Float): Float { var d = turn - a; if (d > 3.14159f) d -= 6.28318f else if (d < -3.14159f) d += 6.28318f; return exp(-d * d * k) }; val hot = .8f * at(-1.2f, 1.6f) + .75f * at(.42f, 7f) + .85f * at(2.85f, 9f) + .5f * at(-2.5f, 12f) + .4f * at(1.35f, 14f)
                val g = .15f + .07f * sheen + .05f * sheen2 * sheen2 + .30f * hot * (.55f + .45f * sin(s * 3.1416f)) + .06f * s; val a = 1f - clear * .72f
                lay(g * .93f, g * .98f, g * 1.06f, a)
                // the lamps' light running over the glass from the inner edge, and a little from the outer
                shine(.40f * exp(-s * 4.6f) * (.45f + .55f * step(.35f, -.9f, sin(turn))) + .07f * exp(-(1 - s) * 7f))
                // a groove round the middle with marks in it
                val groove = abs(s - .5f); val gr = 1f - step(.012f, .03f, groove); if (gr > 0f) { lay(.03f, .035f, .045f, gr * .35f)
                    val m = (turn / 6.28318f * 26f + 100f) % 1f; val on = turn in 1.72f..2.12f; if (on) shine(gr * .95f * step(1.72f, 1.76f, turn) * step(2.12f, 2.08f, turn)) else if (m < .55f && turn !in 1.05f..1.72f) lay(.62f, .68f, .76f, gr * .5f) }
                if (groove < .22f && turn in 1.72f..2.12f) shine(.20f * exp(-groove * 22f))
                // polished rims: a hard line of light at the outer edge, a fine one before the inner
                val rim = rho / r; val up = .35f + .65f * step(-.2f, 1f, sin(turn)) ; lay(.80f, .87f, .95f, (step(.978f - px, .990f, rim) * (1 - step(.994f, 1f + px, rim))) * (.30f + .45f * max(hot * .8f, up * .55f)))
                lay(.02f, .025f, .035f, .45f * (1 - step(0f, .05f, abs(s - .86f) * 3f)) * .35f)
                shine(.62f * (1 - step(.0f, .075f, s))); if (s < .05f) lay(1f, 1f, 1f, .22f * light * (1 - step(0f, .035f, abs(s - .025f)))) }
            front >= 0f && y > 0f && y - front in 0f..th || front >= 0f && y > 0f && y <= front + th && rho > r -> { // its side, with the lamps let into it
                val s = ((y - front) / th).coerceIn(0f, 1f); val at = x / r; val e = sqrt(max(0f, 1 - at * at)); val g = .055f + .11f * (1 - step(0f, .16f, s)) + .05f * e * (1 - s) + .10f * exp(-((at + .55f) * (at + .55f)) * 18f) * (1 - s)
                lay(g * .92f, g * .97f, g * 1.06f, 1f - clear * .35f * (1 - s)); if (abs(s - .30f) < .05f) lay(0f, 0f, 0f, .5f)
                val strip = if (at < 0) step(-.985f, -.93f, at) * step(-.30f, -.34f, at) else step(.28f, .32f, at) * step(.985f, .93f, at); val d = abs(s - .58f)
                shine(strip * (.80f * (1 - step(.12f, .20f, d)) + .32f * exp(-d * 5f))); if (d < .09f) lay(1f, 1f, 1f, strip * .22f * light) }
            abs(x) < ri && y - back in 0f..th -> { // the far inside of the hole: the line of light seen face on
                val s = (y - back) / th; lay(.05f, .055f, .07f, .96f); shine(.78f * (1 - step(.10f, .42f, s)) + .30f * exp(-s * 2.2f)); if (s < .30f) lay(1f, 1f, 1f, .24f * light * (1 - step(.05f, .30f, s))) }
            else -> { // the ground: its shadow, and the light it stands in
                val gy = (y - th) / lie; val gr = hypot(x, gy); val inside = gr < ri
                val dark = if (inside) .50f * step(ri, ri * .80f, gr).let { 1 - it } + .26f else .62f * exp(-max(0f, gr - r) / (r * .085f)); lay(0f, 0f, 0f, dark.coerceIn(0f, .8f))
                val side = sin(atan2(gy, x)); val strip = if (x < 0) step(-1.1f, -.9f, x / r) * step(-.12f, -.40f, x / r) else step(.10f, .38f, x / r) * step(1.1f, .9f, x / r)
                if (inside) shine(.30f * exp(-(ri - gr) / (r * .12f)) * (.35f + .65f * step(.4f, -.8f, side))) else shine(.34f * strip * step(0f, .5f, side) * exp(-(gr - r) / (r * .11f)) + .035f * exp(-(gr - r) / (r * .20f))) }
        }
    }
}
