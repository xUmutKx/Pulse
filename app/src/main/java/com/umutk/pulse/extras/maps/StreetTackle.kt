package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A quiet hour with a rod at the water's edge: throwing the line, waiting, what bites and how it comes up. */
internal class StreetTackle(/** Where the float lies: how far ahead and how far below the feet. */ val out: Float, val down: Float, seed: Int) {
    enum class Stage { THROW, WAIT, BITE, LIFT, SHOW }
    /** What can be on the hook: a kind of [StreetDeep], or below zero something that was thrown away. */
    class Catch(val kind: Int, val size: Float, val en: String, val tr: String, val cm: Int) { val name get() = if (cm > 0) tr(en, tr) + "  $cm cm" else tr(en, tr) }
    private val rnd = kotlin.random.Random(seed.toLong() * 7919 + System.nanoTime())
    var stage = Stage.THROW; private set
    var t = 0f; private set
    var got: Catch? = null; private set
    private var wait = 4f + rnd.nextFloat() * 9f; private var nibble = 0f

    /** One pull at the rod: with a fish on it comes up, too early the line is thrown again. */
    fun pull() { when (stage) { Stage.BITE -> { got = pick(rnd); stage = Stage.LIFT; t = 0f }; Stage.WAIT, Stage.SHOW -> again(); else -> {} } }
    private fun again() { stage = Stage.THROW; t = 0f; got = null; wait = 4f + rnd.nextFloat() * 9f }
    /** A step on; true when a catch has just come up. */
    fun step(dt: Float): Boolean { t += dt; when (stage) { Stage.THROW -> if (t > 1.1f) { stage = Stage.WAIT; t = 0f }; Stage.WAIT -> { nibble = if (wait - t < 1.6f) max(0f, sin(t * 17f)) * .05f else 0f; if (t > wait) { stage = Stage.BITE; t = 0f } }; Stage.BITE -> if (t > 3.2f) again(); Stage.LIFT -> if (t > .9f) { stage = Stage.SHOW; t = 0f; return true }; Stage.SHOW -> if (t > 7f) again() }; return false }

    // ------------------------------------------------------------ where the parts are: x right, y ahead, z up from the feet
    val tip = FloatArray(3); val end = FloatArray(3)
    fun place(time: Float) { val u = when (stage) { Stage.THROW -> if (t < .4f) -1.0f * sin(t / .4f * 1.57f) else -1f + 1.35f * min(1f, (t - .4f) / .22f) - .35f * min(1f, max(0f, t - .62f) / .4f); Stage.BITE -> .22f + .10f * sin(t * 22f); Stage.LIFT -> .22f - .75f * min(1f, t / .5f); Stage.SHOW -> -.53f; else -> .01f * sin(time * 1.3f) }
        // the rod turns about the hands; nought is its rest, below nought it is raised
        val a = .62f - u * .62f; tip[0] = 0f; tip[1] = .42f + cos(a) * 2.75f; tip[2] = 1.06f + sin(a) * 2.75f
        when (stage) { Stage.THROW -> { val q = ((t - .46f) / .64f).coerceIn(0f, 1f); end[0] = 0f; end[1] = tip[1] + (out - tip[1]) * q; end[2] = (tip[2] - .7f) * (1f - q) + (-down) * q + 1.6f * sin(q * PI.toFloat()) }
            Stage.WAIT -> { end[0] = .05f * sin(time * .6f); end[1] = out + .05f * cos(time * .5f); end[2] = -down + .025f * sin(time * 1.7f) - nibble }
            Stage.BITE -> { end[0] = .16f * sin(t * 7f); end[1] = out + .16f * cos(t * 5f); end[2] = -down - .16f - .06f * sin(t * 15f) }
            else -> { val q = if (stage == Stage.SHOW) 1f else (t / .9f).let { it * it * (3f - 2f * it) }; val s = if (stage == Stage.SHOW) .10f * sin(t * 2.6f) * (1f - min(.7f, t * .1f)) else 0f; end[0] = s; end[1] = out + (tip[1] - out) * q; end[2] = -down + (tip[2] - 1.25f + down) * q } } }
    /** Rod, line and float as they are now. */
    fun mesh(): SMesh = SMesh(1 shl 12).apply { style = 0; val dy = tip[1] - .42f; val dz = tip[2] - 1.06f; val bend = when (stage) { Stage.BITE -> .30f; Stage.LIFT -> .34f; Stage.SHOW -> .16f; else -> .05f }; fun p(q: Float, o: FloatArray) { o[0] = 0f; o[1] = .42f + dy * q; o[2] = 1.06f + dz * q - bend * q * q + bend * .15f * q }; val a = FloatArray(3); val b = FloatArray(3); limb(0f, .42f - dy * .14f, 1.06f - dz * .14f, 0f, .42f + dy * .10f, 1.06f + dz * .10f, .019f, .019f, .016f, .016f, 8, 0xB88A5A, K.WOOD)
        limb(-.03f, .50f, 1.02f, .03f, .50f, 1.02f, .045f, .045f, .045f, .045f, 12, 0x2A2E34, K.PANEL); limb(.03f, .50f, 1.02f, .09f, .50f, .98f, .006f, .006f, .006f, .006f, 5, 0xC8CCD0, K.PANEL)
        val n = 9; for (i in 0 until n) { val q0 = .10f + .90f * i / n; val q1 = .10f + .90f * (i + 1) / n; p(q0, a); p(q1, b); val r0 = .0125f * (1f - q0 * .75f); val r1 = .0125f * (1f - q1 * .75f); limb(a[0], a[1], a[2], b[0], b[1], b[2], r0, r0, r1, r1, 6, if (i % 3 == 2) 0xC8362E else 0x24282E, K.PANEL, i == n - 1) }
        // the line hangs a little until something pulls it
        p(1f, a); val sag = if (stage == Stage.WAIT) .55f else if (stage == Stage.THROW) .25f else 0f; val m = 12; val x0 = a[0]; val y0 = a[1]; val z0 = a[2]; for (i in 0 until m) { val q0 = i / m.toFloat(); val q1 = (i + 1) / m.toFloat(); fun z(q: Float): Float { return z0 + (end[2] - z0) * q - sag * 4f * q * (1f - q) * .6f }; limb(x0 + (end[0] - x0) * q0, y0 + (end[1] - y0) * q0, z(q0), x0 + (end[0] - x0) * q1, y0 + (end[1] - y0) * q1, z(q1), .0028f, .0028f, .0028f, .0028f, 3, 0xE8EEF2, K.PLASTER, false) }
        val lift = if (stage == Stage.LIFT || stage == Stage.SHOW) .42f else 0f; ball(end[0], end[1], end[2] + lift, .050f, .050f, .050f, 0xF6F4EE, K.PANEL, 12, 7); ball(end[0], end[1], end[2] + lift + .012f, .0505f, .0505f, .042f, 0xD8241E, K.PANEL, 12, 6, .5f); limb(end[0], end[1], end[2] + lift + .045f, end[0], end[1], end[2] + lift + .13f, .006f, .006f, .004f, .004f, 5, 0xF2B62E, K.PANEL)
        // the bucket beside one's feet
        limb(-.62f, .10f, 0f, -.62f, .10f, .30f, .13f, .13f, .165f, .165f, 16, 0x3A78B8, K.PANEL, false); limb(-.62f, .10f, .24f, -.62f, .10f, .245f, .155f, .155f, .155f, .155f, 16, 0x5AA0B8, K.GLASS)
        got?.takeIf { it.kind < 0 }?.let { q -> junk(this, -q.kind, end[0], end[1], end[2]) } }

    companion object {
        /** What lives there, the common ones first; now and then an old boot. */
        private fun pick(r: kotlin.random.Random): Catch { fun c(k: Int, base: Float, en: String, t: String, from: Int, to: Int): Catch { val cm = from + r.nextInt(to - from + 1); return Catch(k, base * cm / to, en, t, cm) }
            return when (r.nextInt(40)) { in 0..8 -> c(StreetDeep.ANCHOVY, 1.3f, "Horse mackerel", "İstavrit", 11, 18); in 9..14 -> c(StreetDeep.BREAM, 1f, "Sea bream", "Çipura", 20, 38); in 15..18 -> c(StreetDeep.BREAM, 1.2f, "Bluefish", "Lüfer", 24, 42); in 19..23 -> c(StreetDeep.ANCHOVY, 2.4f, "Bonito", "Palamut", 32, 52); in 24..26 -> c(StreetDeep.TANG, 1f, "Surgeonfish", "Cerrah balığı", 14, 26); in 27..28 -> c(StreetDeep.CLOWN, 1f, "Clownfish", "Palyaço balığı", 8, 13); in 29..30 -> c(StreetDeep.PARROT, 1f, "Parrotfish", "Papağan balığı", 28, 46); 31 -> c(StreetDeep.HORSE, 1f, "Seahorse", "Denizatı", 9, 16); 32 -> c(StreetDeep.OCTOPUS, .7f, "Octopus", "Ahtapot", 40, 80); 33 -> c(StreetDeep.CRAB, 1.2f, "Crab", "Yengeç", 10, 18); 34 -> c(StreetDeep.EEL, 1f, "Eel", "Yılan balığı", 60, 110); 35 -> c(StreetDeep.STAR, 1f, "Starfish", "Denizyıldızı", 12, 22); 36 -> Catch(-1, 1f, "An old boot", "Eski bir bot", 0); 37 -> Catch(-2, 1f, "Rusty tin", "Paslı teneke", 0); 38 -> Catch(-3, 1f, "Message in a bottle", "Şişede mektup", 0); else -> Catch(-4, 1f, "Golden key", "Altın anahtar", 0) } }
        private fun junk(m: SMesh, k: Int, x: Float, y: Float, z: Float) = with(m) { when (k) {
            1 -> { limb(x, y, z + .28f, x, y, z - .02f, .075f, .085f, .070f, .080f, 10, 0x4A3626, K.PLASTER, false); limb(x, y, z + .30f, x, y, z + .27f, .082f, .092f, .080f, .090f, 10, 0x2E2018, K.PLASTER); ball(x, y + .08f, z - .05f, .075f, .16f, .070f, 0x4A3626, K.PLASTER, 11, 7); box(x, y + .06f, .15f, .32f, z - .13f, z - .09f, 0x1E1612, K.PLASTER) }
            2 -> { limb(x, y, z, x, y, z + .16f, .055f, .055f, .055f, .055f, 14, 0x8E5A34, K.PANEL); limb(x, y, z + .15f, x, y, z + .165f, .058f, .058f, .058f, .058f, 14, 0xA8A098, K.PANEL); limb(x + .05f, y, z + .165f, x + .10f, y, z + .24f, .035f, .004f, .040f, .004f, 6, 0xA8A098, K.PANEL) }
            3 -> { limb(x, y, z, x, y, z + .20f, .050f, .050f, .050f, .050f, 14, 0x4E9A6A, K.GLASS); limb(x, y, z + .20f, x, y, z + .27f, .050f, .050f, .018f, .018f, 14, 0x4E9A6A, K.GLASS, false); limb(x, y, z + .27f, x, y, z + .33f, .018f, .018f, .016f, .016f, 10, 0x4E9A6A, K.GLASS); limb(x, y, z + .32f, x, y, z + .36f, .014f, .014f, .017f, .017f, 8, 0xC89A62, K.WOOD); limb(x, y - .045f, z + .04f, x, y - .045f, z + .16f, .022f, .012f, .022f, .012f, 8, 0xF4EAD0, K.PLASTER) }
            else -> { val g = 0xF0BE3A; for (i in 0 until 12) { val a = i * .5236f; val b = a + .5236f; limb(x + cos(a) * .05f, y, z + .22f + sin(a) * .05f, x + cos(b) * .05f, y, z + .22f + sin(b) * .05f, .011f, .011f, .011f, .011f, 6, g, K.GILT, false) }; limb(x, y, z + .17f, x, y, z, .011f, .011f, .011f, .011f, 7, g, K.GILT); box(x + .03f, y, .05f, .014f, z, z + .02f, g, K.GILT); box(x + .025f, y, .04f, .014f, z + .035f, z + .055f, g, K.GILT) } } }
    }
}
