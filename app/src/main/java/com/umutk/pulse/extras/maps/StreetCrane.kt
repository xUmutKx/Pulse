package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** A tower crane on a building site that can be worked: its arm turns, a trolley runs along it, the hook goes down to a load and up again and swings while it moves. Three loads lie round it; each has a marked place to be set down on. */
internal class SCrane(val x: Float, val y: Float, var head: Float) {
    /** Where something lies: x, y, how it is turned, 0 bricks, 1 beams, 2 a bucket, and whether it is where it belongs. */
    class Load(var x: Float, var y: Float, var head: Float, val kind: Int) { var home = false }
    val loads = ArrayList<Load>(); /** Where the next load belongs. */ var mark: FloatArray? = null
    /** How far out the trolley is, how high the hook hangs, how fast the arm turns and the trolley runs. */
    var out = 17f; var hook = CRUISE; var turn = 0f; var run = 0f
    /** The hook's swing out along the arm and across it, and how fast. */
    var sa = 0f; var sb = 0f; private var va = 0f; private var vb = 0f
    var held: Load? = null; /** 0 it hangs, 1 on its way down, 2 up again. */ var phase = 0; private set
    private val rnd = kotlin.random.Random((x * 31 + y).toInt()); private var laid = false

    /** Ground with nothing on it, metre by metre round the foot; told when the piece of town is built. */
    private val bare = BooleanArray(51 * 51)
    fun survey(ok: (Float, Float) -> Boolean) { for (i in bare.indices) bare[i] = ok(x + i % 51 - 25f, y + i / 51 - 25f) }
    fun open(px: Float, py: Float): Boolean { val i = Math.round(px - x) + 25; val j = Math.round(py - y) + 25; return i in 0..50 && j in 0..50 && bare[j * 51 + i] }

    /** The hook's place in the street. */
    fun hx() = x + sin(head * R) * (out + sa) + cos(head * R) * sb
    fun hy() = y + cos(head * R) * (out + sa) - sin(head * R) * sb

    /** Lays out the loads and the first mark on ground for which [ok] holds. */
    fun lay(ok: (Float, Float) -> Boolean) { if (laid) return; laid = true; for (k in 0..2) spot(ok)?.let { loads += Load(it[0], it[1], rnd.nextFloat() * 360f, k) }; mark = spot(ok) }
    private fun spot(ok: (Float, Float) -> Boolean): FloatArray? { for (i in 0 until 160) { val a = rnd.nextFloat() * 2 * PI.toFloat(); val r = 6f + rnd.nextFloat() * 18f; val px = x + sin(a) * r; val py = y + cos(a) * r; val far = if (i < 110) 5f else 2.6f; if (loads.all { hypot(it.x - px, it.y - py) > far } && mark?.let { hypot(it[0] - px, it[1] - py) > far } != false && ok(px, py)) return floatArrayOf(px, py) }; return null }

    /** The round button: down to take or to set down, and on the way down up again. */
    fun press() { phase = if (phase == 1) 2 else 1 }

    /** [turning] and [going] -1 to 1; [low] the ground under the hook against that at the foot. Returns 0, 1 when something was taken up, 2 set down, 3 set down on its mark, 4 all of them done. */
    fun step(turning: Float, going: Float, low: Float, dt: Float, ok: (Float, Float) -> Boolean): Int { val slow = if (phase == 0) 1f else .22f; val t0 = turn; val r0 = run; turn += (turning * 21f * slow - turn) * min(1f, dt * 1.6f); run += (going * 4.4f * slow - run) * min(1f, dt * 2.4f)
        head = ((head + turn * dt) % 360f + 360f) % 360f; val o = (out + run * dt).coerceIn(4.2f, 24.5f); if (o != out + run * dt) run = 0f; out = o
        // a pendulum as long as the rope, pushed by what the trolley does
        if (dt > 0f) { val rope = max(3f, HIGH - hook); val w = 9.81f / rope; va += (-w * sa - (run - r0) / dt * .8f - va * .55f + (turn * R).let { it * it } * out) * dt; vb += (-w * sb - (turn - t0) / dt * R * out * .8f - vb * .55f) * dt; sa = (sa + va * dt).coerceIn(-3f, 3f); sb = (sb + vb * dt).coerceIn(-3f, 3f) }
        if (phase == 2) { hook += 8.5f * dt; if (hook >= CRUISE) { hook = CRUISE; phase = 0 } }
        if (phase != 1) return 0; val q = held; val px = hx(); val py = hy(); val under = if (q == null) loads.filter { hypot(it.x - px, it.y - py) < 2.2f }.minByOrNull { hypot(it.x - px, it.y - py) } else null
        val end = low + (if (q != null) SLING + high(q.kind) else if (under != null) SLING + high(under.kind) else 1.2f); hook -= (if (hook - end < 3f) 2.6f else 9f) * dt; if (hook > end) return 0; hook = end
        if (q == null) { phase = 2; if (under == null) return 0; held = under; under.home = false; return 1 }
        // not on a roof, a tree or a road
        if (!ok(px, py) || loads.any { it !== q && hypot(it.x - px, it.y - py) < 1.7f }) { phase = 2; return 0 }
        q.x = px; q.y = py; q.head = head; held = null; phase = 2; val m = mark; if (m == null || hypot(m[0] - px, m[1] - py) > 1.9f) return 2; q.home = true
        val all = loads.all { it.home }; if (all) loads.forEach { it.home = false }; mark = null; mark = spot(ok); return if (all) 4 else 3 }
    /** The hook is left to itself. */
    fun rest() { turn = 0f; run = 0f; sa = 0f; sb = 0f; va = 0f; vb = 0f; if (phase != 0) { phase = 0; hook = CRUISE } }

    companion object { const val R = .017453293f; const val HIGH = 30f; const val CRUISE = 25.2f; /** The slings between hook and load. */ const val SLING = 1.5f
        fun high(k: Int) = when (k) { 0 -> .95f; 1 -> .42f; else -> 1.25f }
        private const val YELLOW = 0xF2B21E

        /** All that turns, looking to +y with the tower at 0: arm, counterweight, cab, stays, motor. */
        fun arm(m: SMesh, near: Boolean) { val h = HIGH; fun bar(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, r: Float, c: Int = YELLOW, n: Int = 4) = m.limb(x0, y0, z0, x1, y1, z1, r, r, r, r, n, c, K.PANEL, false)
            m.limb(0f, 0f, h - .9f, 0f, 0f, h - .4f, 1.05f, 1.05f, 1.05f, 1.05f, 14, 0x5A5F66, K.PANEL)
            // the arm: two rails below, one above, and what holds them apart
            for (e in floatArrayOf(-.62f, .62f)) { bar(e, -9f, h, e, 26f, h, .075f); bar(e, 0f, h, 0f, 0f, h + 6f, .09f) }; bar(0f, 1f, h + 1.15f, 0f, 25.4f, h + 1.15f, .07f); bar(0f, 25.4f, h + 1.15f, 0f, 26f, h, .05f)
            val n = if (near) 17 else 6; val l = 25f / n; for (i in 0..n) { val y = 1f + i * l * .97f; bar(-.62f, y, h, .62f, y, h, .04f); if (i < n) for (e in floatArrayOf(-.62f, .62f)) { bar(e, y, h, 0f, y + l / 2, h + 1.15f, .035f, n = 3); bar(e, y + l, h, 0f, y + l / 2, h + 1.15f, .035f, n = 3) } }
            bar(0f, -8.8f, h + .1f, 0f, 0f, h + 6f, .045f, 0x3A3F45, 3); bar(0f, 0f, h + 6f, 0f, 11f, h + 1.15f, .045f, 0x3A3F45, 3); bar(0f, 0f, h + 6f, 0f, 20f, h + 1.15f, .045f, 0x3A3F45, 3)
            // blocks that balance it, the winch before them, a walk with a rail
            for (i in 0..2) m.box(0f, -8.4f + i * .75f, 1.7f, .66f, h - 1.7f, h + .5f, if (i % 2 == 0) 0xA5A29A else 0x98958D, K.PLASTER); m.box(0f, -5.2f, 1.1f, 1.3f, h + .05f, h + .95f, 0x3F6E9E, K.PANEL); m.limb(-.5f, -4f, h + .5f, .5f, -4f, h + .5f, .38f, .38f, .38f, .38f, 12, 0x2E3236, K.PANEL)
            m.box(0f, -4.5f, 1.3f, 8.6f, h + .02f, h + .06f, 0x6A6F76, K.PANEL); if (near) for (e in floatArrayOf(-.72f, .72f)) { bar(e, -8.6f, h + 1.05f, e, -.8f, h + 1.05f, .02f, 0xD8DCE0, 3); for (i in 0..5) bar(e, -8.6f + i * 1.55f, h, e, -8.6f + i * 1.55f, h + 1.05f, .018f, 0xD8DCE0, 3) }
            // the cab hangs at the side: floor, roof, posts, glass one looks through, seat and levers
            val cx = 1.55f; m.box(cx, .75f, 1.35f, .9f, h - 2.15f, h - 2.05f, 0xE9E7E0, K.PANEL); m.box(cx, 1.2f, 1.45f, 1.95f, h + .02f, h + .12f, 0xE9E7E0, K.PANEL); m.box(cx, .32f, 1.35f, .06f, h - 2.05f, h, 0xE9E7E0, K.PANEL); for (e in floatArrayOf(-.65f, .65f)) { bar(cx + e, 2.08f, h - 2.1f, cx + e, 2.08f, h + .05f, .035f, 0xE9E7E0); m.box(cx + e, .75f, .05f, .9f, h - 2.05f, h - 1.5f, 0xE9E7E0, K.PANEL); bar(cx + e, 1.2f, h - 2.1f, cx + e, 2.08f, h - 2.1f, .035f, 0xE9E7E0) }; bar(cx - .65f, 2.08f, h - 2.1f, cx + .65f, 2.08f, h - 2.1f, .035f, 0xE9E7E0)
            m.box(cx, .85f, .5f, .5f, h - 1.65f, h - 1.55f, 0x24262A); m.box(cx, .6f, .5f, .1f, h - 1.6f, h - .95f, 0x24262A); for (e in floatArrayOf(-.4f, .4f)) { m.box(cx + e, 1.15f, .16f, .4f, h - 1.6f, h - 1.35f, 0x3A3F45); bar(cx + e, 1.25f, h - 1.35f, cx + e, 1.3f, h - 1.15f, .015f, 0x8A8E94); m.ball(cx + e, 1.3f, h - 1.13f, .035f, .035f, .035f, 0xC23A2A) }
            m.ball(0f, 0f, h + 6.1f, .16f, .16f, .16f, 0xFF3020, K.GLOW, 7, 5); m.ball(0f, 25.8f, h + .3f, .12f, .12f, .12f, 0xFF3020, K.GLOW, 7, 5) }

        /** The trolley and what hangs from it, in the arm's own frame. */
        fun rope(m: SMesh, out: Float, hook: Float, sa: Float, sb: Float, load: Int) { m.box(0f, out, 1.35f, 1.1f, HIGH - .28f, HIGH - .1f, 0x3A3F45, K.PANEL); for (e in floatArrayOf(-.45f, .45f)) for (g in floatArrayOf(-.4f, .4f)) m.limb(e * 1.2f - .05f, out + g, HIGH - .02f, e * 1.2f + .05f, out + g, HIGH - .02f, .11f, .11f, .11f, .11f, 8, 0x24262A)
            val x = sb; val y = out + sa; for (e in floatArrayOf(-.2f, .2f)) m.limb(e, out, HIGH - .25f, x + e * .7f, y, hook + .55f, .022f, .022f, .022f, .022f, 4, 0x1E2124, K.FLAT, false)
            m.box(x, y, .5f, .24f, hook + .1f, hook + .6f, 0xE8A21A, K.PANEL); for (i in 0..1) m.box(x, y, .51f, .25f, hook + .18f + i * .2f, hook + .26f + i * .2f, 0x24262A); m.limb(x, y, hook + .1f, x, y, hook - .12f, .035f, .035f, .035f, .035f, 6, 0x5A5F66, K.PANEL)
            var px = x; var pz = hook - .12f; for (i in 0..5) { val a = i * .75f; val qx = x + sin(a) * .13f; val qz = hook - .25f + cos(a) * .13f; m.limb(px, y, pz, qx, y, qz, .032f, .032f, .032f, .032f, 5, 0x5A5F66, K.PANEL); px = qx; pz = qz }
            if (load >= 0) { val h = hook - SLING; if (load == 2) for (e in floatArrayOf(-1f, 1f)) m.limb(x, y, hook - .3f, x + e * .5f, y, h, .018f, .018f, .018f, .018f, 4, 0x2E3236) else { val lx = if (load == 0) .5f else .22f; val ly = if (load == 0) .55f else 1.4f; for (e in floatArrayOf(-1f, 1f)) for (g in floatArrayOf(-1f, 1f)) m.limb(x, y, hook - .3f, x + e * lx, y + g * ly, h - .02f, .016f, .016f, .016f, .016f, 4, 0x2E3236) }; goods(m, x, y, h - high(load), load) } }

        /** Bricks on their pallet, steel beams in a bundle, or the bucket for concrete. */
        fun goods(m: SMesh, x: Float, y: Float, z: Float, k: Int) { when (k) {
            0 -> { for (i in -1..1) m.box(x + i * .42f, y, .12f, 1.15f, z, z + .1f, 0x9A7446, K.WOOD); for (i in 0..5) m.box(x, y - .5f + i * .2f, 1.05f, .14f, z + .1f, z + .13f, 0xB98A55, K.WOOD); for (r in 0..4) for (i in 0..3) m.box(x + (i - 1.5f) * .245f, y, .235f, 1f, z + .13f + r * .16f, z + .28f + r * .16f, intArrayOf(0xB4553A, 0xA84A32, 0xBF6244)[(r * 3 + i * 5) % 3], K.PLASTER); for (g in floatArrayOf(-.3f, .3f)) m.box(x, y + g, 1.0f, .03f, z + .12f, z + .94f, 0x2F6EA5) }
            1 -> { for (g in floatArrayOf(-1.1f, 1.1f)) m.box(x, y + g, .8f, .1f, z, z + .08f, 0x9A7446, K.WOOD); for (r in 0..1) for (i in 0..2) { val a = x + (i - 1) * .25f; val b = z + .08f + r * .17f; for (t in floatArrayOf(0f, .14f)) m.box(a, y, .2f, 4.2f, b + t, b + t + .02f, 0x8E3B2C, K.PANEL); m.box(a, y, .03f, 4.2f, b, b + .15f, 0x7E3426, K.PANEL) } }
            else -> { m.limb(x, y, z + .35f, x, y, z + 1.2f, .2f, .2f, .62f, .62f, 16, 0xE07A1E, K.PANEL); m.limb(x, y, z + 1.2f, x, y, z + 1.25f, .66f, .66f, .66f, .66f, 16, 0xB45E14, K.PANEL); m.limb(x, y, z + 1.251f, x, y, z + 1.255f, .58f, .58f, .58f, .58f, 14, 0x9C9A94, K.PLASTER); m.limb(x, y, z + .2f, x, y, z + .36f, .13f, .13f, .2f, .2f, 10, 0x3A3F45, K.PANEL); for (i in 0..2) { val a = i * 2.094f; m.limb(x + sin(a) * .55f, y + cos(a) * .55f, z, x + sin(a) * .45f, y + cos(a) * .45f, z + .8f, .03f, .03f, .03f, .03f, 5, 0x3A3F45, K.PANEL) } } } }

        /** The place a load is wanted at: a square painted on the ground with its corners stronger. */
        fun mark(m: SMesh) { val c = 0x3DDC84; for (i in 0..3) { val a = i * PI.toFloat() / 2; val s = sin(a); val k = cos(a); m.block(k * 1.55f, s * 1.55f, -s, k, 3.2f, .09f, .03f, .045f, c, K.GLOW); for (e in floatArrayOf(-1f, 1f)) m.block(k * 1.55f - s * e * 1.25f, s * 1.55f + k * e * 1.25f, -s, k, .7f, .2f, .03f, .05f, c, K.GLOW) }; m.limb(0f, 0f, .03f, 0f, 0f, .05f, .22f, .22f, .22f, .22f, 14, c, K.GLOW) }
    }
}
