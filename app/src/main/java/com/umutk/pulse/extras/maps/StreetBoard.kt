package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A skateboard or a kick scooter under the feet: it rolls on by itself, turns wider the faster it goes, runs away downhill, and turns under one in
 * the air. Nothing here draws or knows the town, so it can be tried on a desk.
 */
internal class StreetBoard {
    /** 0 on foot, 1 the skateboard, 2 the scooter. */ var kind = 0
    /** What turns in the air, and how far it has come (0 to 1). */
    private var trick = 0; private var gone = 1f; private var round = 0
    /** The board's own turns in degrees; the bars'; the rider's. */
    var roll = 0f; private set; var spin = 0f; private set; var bars = 0f; private set; var whirl = 0f; private set
    /** Leaning into a bend, the nose going up, how low one crouches, how far one stands turned to the side, the leg that pushes. */
    var bank = 0f; private set; var nose = 0f; private set; var low = .2f; private set; var side = 1f; private set; var push = 0f; private set
    private var kick = 0f; private var air = false; private var dip = 0f
    val turned get() = gone < 1f || abs(nose) > .5f

    /** The next one: to the left and to the right each their own, else one after the other. */
    fun start(x: Float): String { if (gone < 1f) return ""; gone = 0f; trick = if (kind == 1) (if (x < -.5f) 0 else if (x > .5f) 1 else round++ % 4) else (if (x < -.5f) 0 else if (x > .5f) 1 else round++ % 3)
        return if (kind == 1) when (trick) { 0 -> "Kickflip"; 1 -> "Heelflip"; 2 -> "Pop shove-it"; else -> "360 flip" } else when (trick) { 0 -> "Tailwhip"; 1 -> "Barspin"; else -> tr("360 spin", "360 dönüş") } }

    /** The way on: [v] is where to and how fast it goes (x, y), [wx], [wy] what is wanted, [down] how much lower the ground lies a metre ahead. */
    fun roll(v: FloatArray, head: Float, wx: Float, wy: Float, down: Float, stood: Boolean, dt: Float): Float {
        var s = hypot(v[0], v[1]); var h = if (s > .3f) deg(v[0], v[1]) else head; val want = hypot(wx, wy); var bend = 0f; val k = kick
        if (stood) { if (want > .1f) { val d = wrap(deg(wx, wy) - h)
                if (abs(d) > 125f && s > 1.5f) s = max(0f, s - 9f * dt) else { val most = max(70f, 230f - s * 15f) * dt; val t = d.coerceIn(-most, most); h = wrap(h + t); bend = t / dt / 230f; s += (want - s).coerceIn(-3f * dt, 3.4f * dt) }; kick = if (s < want - .25f && down < .05f) (kick + dt * 1.5f) % 1f else if (k > 0f) (k + dt * 1.8f).let { if (it >= 1f) 0f else it } else 0f }
            else { s = max(0f, s - .5f * dt); kick = if (k > 0f) (k + dt * 1.8f).let { if (it >= 1f) 0f else it } else 0f }
            if (s > .4f) s = (s + down * 6.5f * dt).coerceIn(0f, 15f) }
        else kick = 0f
        val e = min(1f, dt * 7f); bank += (bend * min(1f, s / 3f) * 13f - bank) * e
        val pushing = kick > 0f; push = if (pushing) sin(kick * 6.2832f) else push * (1 - e); side += ((if (kind == 2) 0f else if (pushing) .25f else 1f) - side) * e
        v[0] = sin(h * R) * s; v[1] = cos(h * R) * s; return h }

    /** The turns of the air. True when it has come down with one not finished. */
    fun step(dt: Float, stood: Boolean, vz: Float): Boolean { val fell = stood && gone < .82f; if (stood) gone = 1f else if (gone < 1f) gone = min(1f, gone + dt / .52f)
        val g = if (gone >= 1f) 0f else gone * gone * (3f - 2f * gone); roll = 0f; spin = 0f; bars = 0f; whirl = 0f
        if (kind == 1) when (trick) { 0 -> roll = g * 360f; 1 -> roll = -g * 360f; 2 -> spin = if (g > 0f) g * 180f else 0f; else -> { roll = g * 360f; spin = g * 360f } } else when (trick) { 0 -> spin = g * 360f; 1 -> bars = g * 360f; else -> whirl = g * 360f }
        if (stood && air) dip = .9f; air = !stood; dip = max(0f, dip - dt * 2.6f); nose += ((if (stood) 0f else (vz * 5.5f).coerceIn(-12f, 26f)) - nose) * min(1f, dt * 12f)
        low += ((if (!stood) .75f else .18f + dip * .6f) - low) * min(1f, dt * 10f); return fell }
    fun still() { gone = 1f; bank = 0f; nose = 0f; kick = 0f; push = 0f; low = .2f; roll = 0f; spin = 0f; bars = 0f; whirl = 0f; air = false; dip = 0f }

    /** How high the feet stand on it. */
    val deck get() = if (kind == 1) .115f else .095f

    /** As it is held in the air right now. */
    fun mesh(near: Boolean = true): SMesh { val m = SMesh(1 shl 11); if (kind == 1) skate(m, near) else { scoot(m, near); turn(m, 0, m.n, 0f, spin, 0f, .30f, .1f); val n = m.n; bar(m); turn(m, n, m.n, 0f, bars, 0f, .30f, .1f) }; turn(m, 0, m.n, if (kind == 1) roll else 0f, if (kind == 1) spin else 0f, nose, if (kind == 1) 0f else -.2f, .09f); return m }

    private fun skate(m: SMesh, near: Boolean) { val n = 14; val half = .40f; val z = .098f; val t = .012f
        fun wide(u: Float): Float { val e = abs(u); return if (e < .72f) .1f else .1f * kotlin.math.sqrt(max(0f, 1f - ((e - .72f) / .28f).let { it * it })) }
        fun up(u: Float): Float { val e = max(0f, abs(u) - .66f) / .34f; return z + e * e * .055f }
        for (i in 0 until n) { val a = -1f + 2f * i / n; val b = a + 2f / n; val wa = max(.012f, wide(a)); val wb = max(.012f, wide(b)); val ya = a * half; val yb = b * half; val za = up(a); val zb = up(b)
            // the black grip, the painted belly, the seven layers' edge
            m.quad(-wa, ya, za + t, wa, ya, za + t, wb, yb, zb + t, -wb, yb, zb + t, 0x26282B); val c = when { i in 5..8 -> 0xF2C230; i in 3..10 -> 0xD8402E; else -> 0x1F6FB2 }; m.quad(wa, ya, za, -wa, ya, za, -wb, yb, zb, wb, yb, zb, c, K.PAINT)
            m.quad(wa, ya, za, wb, yb, zb, wb, yb, zb + t, wa, ya, za + t, 0xC89A62); m.quad(-wb, yb, zb, -wa, ya, za, -wa, ya, za + t, -wb, yb, zb + t, 0xC89A62) }
        for (e in floatArrayOf(-1f, 1f)) { val y = e * .235f; m.box(0f, y, .055f, .075f, .078f, z, 0xA9AEB4, K.PANEL); m.limb(-.1f, y, .055f, .1f, y, .055f, .011f, .011f, .011f, .011f, 6, 0xA9AEB4, K.PANEL); m.limb(-.03f, y, .06f, .03f, y, .06f, .02f, .02f, .02f, .02f, 6, 0xB9BEC4, K.PANEL)
            for (s in floatArrayOf(-1f, 1f)) { m.limb(s * .075f - .017f, y, .028f, s * .075f + .017f, y, .028f, .028f, .028f, .028f, .028f, if (near) 14 else 8, 0xEDE6D2); m.limb(s * .075f - .0185f, y, .028f, s * .075f + .0185f, y, .028f, .011f, .011f, .011f, .011f, 8, 0x6E7276) } } }

    private fun scoot(m: SMesh, near: Boolean) { val c = 0x1FA7A0
        // the deck with its grip, the brake over the hind wheel, the neck
        m.box(0f, -.08f, .115f, .5f, .052f, .088f, c, K.PAINT); m.box(0f, -.08f, .105f, .48f, .088f, .092f, 0x26282B); m.limb(0f, .16f, .075f, 0f, .285f, .24f, .032f, .024f, .022f, .022f, 8, c, K.PAINT); m.limb(0f, .285f, .19f, 0f, .285f, .30f, .026f, .026f, .026f, .026f, 10, 0x2A2D31)
        for (e in floatArrayOf(-1f, 1f)) m.box(e * .026f, -.36f, .008f, .12f, .042f, .075f, 0x8A8E94, K.PANEL); disc(m, -.41f, near); m.box(0f, -.38f, .034f, .15f, .112f, .118f, 0x2A2D31) }
    private fun bar(m: SMesh) { for (e in floatArrayOf(-1f, 1f)) m.box(e * .026f, .31f, .008f, .04f, .05f, .17f, 0x8A8E94, K.PANEL); disc(m, .315f, true); m.box(0f, .3f, .06f, .045f, .16f, .18f, 0x2A2D31)
        m.limb(0f, .30f, .18f, 0f, .30f, 1.05f, .017f, .017f, .017f, .017f, 8, 0x26282B); m.limb(-.24f, .30f, 1.055f, .24f, .30f, 1.055f, .013f, .013f, .013f, .013f, 8, 0x8A8E94, K.PANEL); for (e in floatArrayOf(-1f, 1f)) m.limb(e * .15f, .30f, 1.055f, e * .27f, .30f, 1.055f, .019f, .019f, .019f, .019f, 8, 0xE0533D); m.box(0f, .33f, .05f, .02f, .68f, .80f, 0x1FA7A0, K.PAINT) }
    private fun disc(m: SMesh, y: Float, near: Boolean) { m.limb(-.013f, y, .056f, .013f, y, .056f, .056f, .056f, .056f, .056f, if (near) 16 else 10, 0xE9ECEE); m.limb(-.0145f, y, .056f, .0145f, y, .056f, .038f, .038f, .038f, .038f, 10, 0xE0533D) }

    /** Turns corners [from]..[to] about the point [py], [pz]: over the long axis, flat round, the nose up; in that order. */
    private fun turn(m: SMesh, from: Int, to: Int, roll: Float, spin: Float, nod: Float, py: Float, pz: Float) { if (roll == 0f && spin == 0f && abs(nod) < .1f) return; val a = m.a; val sr = sin(roll * R); val cr = cos(roll * R); val ss = sin(spin * R); val cs = cos(spin * R); val sn = sin(nod * R); val cn = cos(nod * R); val o = FloatArray(3)
        fun go(x: Float, y: Float, z: Float) { val x1 = x * cr + z * sr; val z1 = z * cr - x * sr; val x2 = x1 * cs + y * ss; val y2 = y * cs - x1 * ss; o[0] = x2; o[1] = y2 * cn - z1 * sn; o[2] = z1 * cn + y2 * sn }
        var i = from; while (i < to) { go(Float.fromBits(a[i]), Float.fromBits(a[i + 1]) - py, Float.fromBits(a[i + 2]) - pz); a[i] = o[0].toRawBits(); a[i + 1] = (o[1] + py).toRawBits(); a[i + 2] = (o[2] + pz).toRawBits(); val n = a[i + 3]; go(n.toByte() / 127f, (n shr 8).toByte() / 127f, (n shr 16).toByte() / 127f)
            a[i + 3] = ((o[0] * 127).toInt() and 255) or (((o[1] * 127).toInt() and 255) shl 8) or (((o[2] * 127).toInt() and 255) shl 16) or (n and 0xff000000.toInt()); i += SMesh.STRIDE } }

    companion object { const val R = 0.017453293f; fun wrap(a: Float): Float { var b = a % 360f; if (b > 180f) b -= 360f; if (b < -180f) b += 360f; return b }; fun deg(x: Float, y: Float) = Math.toDegrees(atan2(x, y).toDouble()).toFloat() }
}
