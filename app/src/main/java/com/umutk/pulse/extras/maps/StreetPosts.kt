package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** What stands at the places of the hunt: the creatures themselves, sprayed on walls, cut in stone, cast in bronze, blown up as balloons, on flags, boards and mosaics. Each place has its own creature, so no two streets look the same. */
internal object StreetPosts {
    const val KINDS = 12
    /** How high the ring floats over a thing of each kind. */
    private val HIGH = floatArrayOf(0f, 2.75f, 2.75f, 3.05f, 3.9f, 2.75f, 2.85f, 3.35f, 2.95f, 4.15f, 2.75f, 1.5f, 1.75f)
    fun high(look: Int) = HIGH[look.coerceIn(0, KINDS)]

    /** The corners of [o], turned by [f] into other ones: place in, place out; [paint] gives the colour and [k] the stuff. */
    private inline fun SMesh.take(o: SMesh, k: Float?, paint: (c: Int, nx: Float, ny: Float, nz: Float) -> Int, f: (p: FloatArray, n: FloatArray) -> Unit) { val p = FloatArray(3); val n = FloatArray(3); var i = 0; part = 0
        while (i + SMesh.STRIDE <= o.n) { for (j in 0..2) p[j] = Float.fromBits(o.a[i + j]); val w = o.a[i + 3]; n[0] = (w shl 24 shr 24) / 127f; n[1] = (w shl 16 shr 24) / 127f; n[2] = (w shl 8 shr 24) / 127f; val q = o.a[i + 4]; val c = ((q and 255) shl 16) or (q and 0xff00) or (q shr 16 and 255); val d = paint(c, n[0], n[1], n[2]); f(p, n)
            v(p[0], p[1], p[2], n[0], n[1], n[2], d, Float.fromBits(o.a[i + 5]), Float.fromBits(o.a[i + 6]), k ?: Float.fromBits(o.a[i + 7])); i += SMesh.STRIDE } }

    /** The creature [id] as a painting: seen from the front, in flat tones, with a dark line round it and a light one outside. Its feet at [x], [z], [s] its size, [y] how far before the wall; [turn] looks aside. */
    private fun SMesh.painted(id: Int, x: Float, y: Float, z: Float, s: Float, turn: Float = .35f, line: Int = 0x14121A, edge: Int = 0xFFFFFF, k: Float = K.FLAT) { val o = StreetImps.mesh(id); val cs = cos(turn); val sn = sin(turn)
        for ((q, r) in listOf(edge to .085f, line to .036f)) take(o, k, { _, _, _, _ -> q }) { p, n -> val a = p[0] * cs - p[1] * sn; val na = n[0] * cs - n[1] * sn; val l = sqrt(na * na + n[2] * n[2]).coerceAtLeast(.25f); p[0] = x + (a + na / l * r) * s; p[2] = z + (p[2] + n[2] / l * r) * s; p[1] = y + if (q == edge) 0f else .006f; n[0] = 0f; n[1] = 1f; n[2] = 0f }
        // three tones, as a can of paint has them: in the light, plain, in the shade
        take(o, k, { c, nx, ny, nz -> StreetWorld.shade(c, if (nz * .8f - nx * .4f > .42f) 1.16f else if (nz * .8f - nx * .4f < -.38f) .70f else .96f) }) { p, n -> val a = p[0] * cs - p[1] * sn; val b = p[0] * sn + p[1] * cs; p[0] = x + a * s; p[1] = y + .022f + b * .016f; p[2] = z + p[2] * s; n[0] = 0f; n[1] = 1f; n[2] = 0f } }

    /** The creature [id] out of one stuff: stone, bronze, wood; or as it is when [c] is below 0. */
    private fun SMesh.cast(id: Int, x: Float, y: Float, z: Float, s: Float, c: Int, k: Float?, turn: Float = 0f) { val cs = cos(turn); val sn = sin(turn)
        take(StreetImps.mesh(id), k, { q, _, _, _ -> if (c < 0) q else { val l = ((q shr 16 and 255) * 3 + (q shr 8 and 255) * 6 + (q and 255)) / 2550f; StreetWorld.shade(c, .66f + l * .46f) } }) { p, n -> val a = p[0] * cs + p[1] * sn; val b = -p[0] * sn + p[1] * cs; p[0] = x + a * s; p[1] = y + b * s; p[2] = z + p[2] * s; val e = n[0] * cs + n[1] * sn; n[1] = -n[0] * sn + n[1] * cs; n[0] = e } }

    private val INKS = intArrayOf(0xF2388A, 0x18B8C8, 0xF2B61E, 0x7A4AE0, 0x3CB45A, 0xF2622E, 0x2F6FE8, 0xD82E46)
    /** A shape on the wall: points round the middle, [r] says how far each goes. */
    private inline fun SMesh.shape(x: Float, y: Float, z: Float, n: Int, c: Int, k: Float = K.FLAT, r: (Int) -> Float) { val t = 2 * PI.toFloat() / n; for (i in 0 until n) { val a = i * t; val b = a + t; val p = r(i); val q = r((i + 1) % n); quad(x, y, z, x + cos(b) * q, y, z + sin(b) * q, x + cos(a) * p, y, z + sin(a) * p, x, y, z, c, k) } }
    /** What is behind a painting: a burst, clouds, a sun with stripes, a night with stars; within [w] to each side and from [z0] to [z1]. */
    private fun SMesh.ground(s: Int, y: Float, w: Float, z0: Float, z1: Float) { val a = INKS[s % 8]; val b = INKS[(s / 8 + 3 + s) % 8]; val m = (z0 + z1) / 2; val h = (z1 - z0) / 2; when (s / 3 % 4) {
        0 -> { shape(0f, y, m, 36, b) { if (it % 2 == 0) h * .98f else h * .66f }; shape(0f, y + .003f, m, 36, a) { if (it % 2 == 0) h * .84f else h * .56f }; shape(0f, y + .006f, m, 24, StreetWorld.shade(a, 1.35f)) { h * .50f } }
        1 -> for ((q, g, o) in listOf(Triple(0xFFFFFF, .05f, 0f), Triple(a, 0f, .003f))) for (i in 0 until 7) { val px = -w * .72f + i * w * .24f; val r = h * (.42f + StreetShapes.mix(s, i) % 22 / 100f); shape(px, y + o, m - h * .15f + StreetShapes.mix(i, s) % 30 / 100f * h, 18, q) { r + g } }
        2 -> { shape(0f, y, m, 32, 0xFFD24A) { h * .94f }; shape(0f, y + .003f, m, 32, 0xFF8A3A) { h * .74f }; for (i in 0 until 4) { val z = z0 + h * (.12f + i * .20f); val l = w * (.92f - i * .10f); quad(l, y + .006f, z, -l, y + .006f, z, -l, y + .006f, z + h * .09f, l, y + .006f, z + h * .09f, a) } }
        else -> { quad(w * .92f, y, z0 + .06f, -w * .92f, y, z0 + .06f, -w * .92f, y, z1 - .06f, w * .92f, y, z1 - .06f, 0x1E2458); shape(w * .5f, y + .003f, z1 - h * .5f, 24, 0xF6EFC8) { h * .30f }; shape(w * .5f + h * .12f, y + .006f, z1 - h * .44f, 24, 0x1E2458) { h * .26f }; for (i in 0 until 22) { val x = (StreetShapes.mix(i, s) % 180 / 100f - .9f) * w; val z = m + StreetShapes.mix(s, i) % 90 / 100f * h; shape(x, y + .004f, z, 8, if (i % 3 == 0) b else 0xFFFFFF) { if (it % 2 == 0) .055f else .018f } } } }
        // drops of paint and dust of the can
        for (i in 0 until 16) { val x = (StreetShapes.mix(i, s + 5) % 190 / 100f - .95f) * w; val z = z0 + .1f + StreetShapes.mix(s + 9, i) % 100 / 100f * (h * 1.8f); shape(x, y + .008f, z, 9, if (i % 2 == 0) a else b) { .014f + i % 4 * .010f } } }

    /** The low wall that carries a painting, with a coping on it. */
    private fun SMesh.slab(s: Int, w: Float, h: Float) { val k = if (s % 3 == 0) K.BRICK else K.PLASTER; val c = intArrayOf(0x9A5A46, 0xB9B6AE, 0xD8D2C2)[s % 3]; block(0f, -.14f, 1f, 0f, w * 2, .24f, 0f, h, c, k); box(0f, -.14f, w * 2 + .12f, .34f, h, h + .09f, 0xA8A49A, K.SLAB); box(0f, -.14f, w * 2 + .06f, .30f, 0f, .16f, 0x8A867C, K.SLAB); if (k == K.BRICK) quad(w - .08f, -.016f, .24f, -w + .08f, -.016f, .24f, -w + .08f, -.016f, h - .08f, w - .08f, -.016f, h - .08f, 0xE6E1D4, K.PLASTER) }
    private fun SMesh.plinth(r: Float, h: Float, c: Int = 0xC9C4B8) { box(0f, 0f, r * 2.7f, r * 2.7f, 0f, .14f, 0xA9A59B, K.SLAB); box(0f, 0f, r * 2f, r * 2f, .14f, h - .1f, c, K.ASHLAR); box(0f, 0f, r * 2.35f, r * 2.35f, h - .1f, h, StreetWorld.shade(c, .92f), K.SLAB); box(0f, r + .008f, r * 1.1f, .02f, h * .35f, h * .62f, 0xB08A3A, K.GILT) }

    /** The thing of kind [look] with the creature [id]; [s] picks its colours. It stands on the ground and looks along +y. */
    fun make(look: Int, id: Int, s: Int): SMesh = SMesh(1 shl 15).apply { val f = id - id % 3; when (look) {
        // a wall with one big creature on it
        1 -> { slab(s, 1.55f, 2.5f); ground(s, .012f, 1.5f, .25f, 2.42f); painted(id, 0f, .04f, .36f, 1.22f - id % 3 * .12f, if (s % 2 == 0) .4f else -.4f) }
        // a wall with a whole family, the small one before the big one
        2 -> { slab(s + 1, 2.1f, 2.5f); ground(s + 4, .012f, 2.05f, .25f, 2.42f); painted(f + 2, .25f, .04f, .55f, .92f, .3f); painted(f + 1, -1.15f, .08f, .34f, .80f, -.35f); painted(f, 1.25f, .12f, .32f, .78f, .5f) }
        // a board on two legs, framed and lit from above
        3 -> { for (e in floatArrayOf(-1f, 1f)) limb(e * .85f, -.06f, 0f, e * .85f, -.06f, 2.75f, .05f, .05f, .05f, .05f, 8, 0x3A4046, K.PANEL); box(0f, -.03f, 2.1f, .08f, .75f, 2.75f, 0x23282E, K.PANEL); quad(1f, .015f, .8f, -1f, .015f, .8f, -1f, .015f, 2.7f, 1f, .015f, 2.7f, 0xF4EFE2); ground(s, .022f, .96f, .84f, 2.66f); painted(id, 0f, .05f, .95f, .98f, .3f); box(0f, .16f, 1.7f, .10f, 2.80f, 2.86f, 0xFFF2D8, K.GLOW); box(0f, .06f, 1.8f, .2f, 2.86f, 2.9f, 0x23282E, K.PANEL) }
        // a flag on a tall mast
        4 -> { limb(-.75f, 0f, 0f, -.75f, 0f, 3.75f, .05f, .05f, .035f, .035f, 10, 0xD9DDE0, K.PANEL); ball(-.75f, 0f, 3.8f, .08f, .08f, .08f, 0xD9B45A, K.GILT, 10, 7); limb(-.75f, 0f, 0f, -.75f, 0f, .16f, .22f, .22f, .16f, .16f, 14, 0x8A8F92, K.PANEL); limb(-.75f, 0f, 3.55f, .75f, 0f, 3.55f, .022f, .022f, .022f, .022f, 6, 0xB9BEC2, K.PANEL); val a = INKS[s % 8]; for (e in floatArrayOf(-1f, 1f)) quad(.7f * e, .01f * e, 1.2f, -.7f * e, .01f * e, 1.2f, -.7f * e, .01f * e, 3.52f, .7f * e, .01f * e, 3.52f, a, K.CLOTH, 0f, 0f, 1.4f, 2.3f)
            shape(0f, .02f, 2.45f, 32, 0xFFFFFF) { .66f }; shape(0f, .024f, 2.45f, 32, INKS[(s + 3) % 8]) { .60f }; painted(id, 0f, .04f, 1.95f, .72f, .3f); for (i in 0 until 7) quad(-.7f + i * .2f + .2f, .012f, 1.2f, -.7f + i * .2f, .012f, 1.2f, -.6f + i * .2f, .012f, 1.02f, -.6f + i * .2f, .012f, 1.02f, a, K.CLOTH) }
        // stone on a plinth, bronze on a drum
        5 -> { plinth(.42f, .95f); cast(id, 0f, 0f, .95f, .95f, 0xCFCABC, K.MARBLE, .2f) }
        6 -> { limb(0f, 0f, 0f, 0f, 0f, .2f, .85f, .85f, .8f, .8f, 24, 0x9A958A, K.SLAB); limb(0f, 0f, .2f, 0f, 0f, .85f, .55f, .55f, .50f, .50f, 22, 0x4A4C50, K.MARBLE); limb(0f, 0f, .85f, 0f, 0f, .93f, .58f, .58f, .58f, .58f, 22, 0x6A6C70, K.MARBLE); cast(id, 0f, 0f, .93f, 1.08f, if (s % 2 == 0) 0xC8963E else 0x5E8A78, if (s % 2 == 0) K.GILT else K.COPPER, -.25f) }
        // the family carved one over the other out of a trunk, painted
        7 -> { limb(0f, 0f, 0f, 0f, 0f, .12f, .62f, .62f, .58f, .58f, 20, 0x8A8478, K.SLAB); limb(0f, -.08f, .1f, 0f, -.08f, 3.0f, .30f, .28f, .24f, .22f, 14, 0x8A5E3A, K.WOOD); cast(f + 2, 0f, .10f, .12f, .78f, -1, K.WOOD); limb(0f, 0f, 1.2f, 0f, 0f, 1.28f, .40f, .40f, .40f, .40f, 16, INKS[s % 8], K.WOOD); cast(f + 1, 0f, .08f, 1.28f, .66f, -1, K.WOOD); limb(0f, 0f, 2.18f, 0f, 0f, 2.25f, .34f, .34f, .34f, .34f, 16, INKS[(s + 3) % 8], K.WOOD); cast(f, 0f, .06f, 2.25f, .62f, -1, K.WOOD) }
        // a fountain with the creature in its middle
        8 -> { limb(0f, 0f, 0f, 0f, 0f, .42f, 1.05f, 1.05f, 1.12f, 1.12f, 26, 0xC9C4B8, K.ASHLAR); limb(0f, 0f, .42f, 0f, 0f, .425f, .98f, .98f, .98f, .98f, 26, 0x4A9AC0, K.GLASS); limb(0f, 0f, .4f, 0f, 0f, 1.0f, .24f, .24f, .18f, .18f, 14, 0xD9D4C8, K.MARBLE); limb(0f, 0f, 1.0f, 0f, 0f, 1.12f, .24f, .24f, .60f, .60f, 22, 0xD9D4C8, K.MARBLE); cast(id, 0f, 0f, 1.12f, .84f, 0xDAD5C8, K.MARBLE); for (i in 0 until 12) { val a = i * .5236f; limb(cos(a) * .58f, sin(a) * .58f, 1.1f, cos(a) * .72f, sin(a) * .72f, .44f, .014f, .014f, .03f, .03f, 4, 0xCFEAF6, K.GLASS, false) } }
        // a great balloon held by ropes
        9 -> { cast(id, 0f, 0f, 1.0f, 1.9f, -1, K.CAR.let { K.FLAT }, .25f); for (i in 0..3) { val a = .785f + i * 1.571f; limb(cos(a) * .34f, sin(a) * .34f, 1.5f, cos(a) * 1.25f, sin(a) * 1.25f, .08f, .010f, .010f, .010f, .010f, 4, 0xF4F2EA, K.FLAT, false); box(cos(a) * 1.25f, sin(a) * 1.25f, .24f, .24f, 0f, .14f, 0xE0A63A, K.CLOTH) } }
        // a rough stone with the creature cut into its face
        10 -> { box(0f, -.1f, 1.9f, 1.0f, 0f, .08f, 0x8A8478, K.SLAB); limb(0f, -.12f, .05f, 0f, -.12f, 1.55f, .82f, .30f, .78f, .26f, 9, 0x8F938E, K.ROCK); limb(0f, -.12f, 1.55f, .05f, -.12f, 2.35f, .78f, .26f, .32f, .12f, 9, 0x8F938E, K.ROCK); shape(0f, .19f, 1.2f, 30, 0x3AA8E0, K.GLOW) { .72f }; shape(0f, .196f, 1.2f, 30, 0x6E726E, K.ROCK) { .68f }; painted(id, 0f, .21f, .68f, .82f, .25f, 0x3A3E3C, 0x4AD0E8) }
        // a round picture of little stones in the ground, with a low rim
        11 -> { val n = 40; val t = 2 * PI.toFloat() / n; for (i in 0 until n) { val a = i * t; val b = a + t; for ((q, r, c) in listOf(Triple(.030f, 1.5f, 0xC9C2B0), Triple(.034f, 1.34f, INKS[s % 8]), Triple(.038f, 1.24f, 0xF0EAD8), Triple(.042f, 1.12f, INKS[(s + 3) % 8]))) quad(0f, 0f, q, cos(a) * r, sin(a) * r, q, cos(b) * r, sin(b) * r, q, 0f, 0f, q, c, K.TILES, 6f, 6f); limb(cos(a) * 1.5f, sin(a) * 1.5f, .04f, cos(b) * 1.5f, sin(b) * 1.5f, .04f, .06f, .06f, .06f, .06f, 5, 0xB9B4A6, K.SLAB) }
            val o = SMesh(1 shl 14); o.painted(id, 0f, 0f, 0f, 1.05f, .3f); take(o, K.TILES, { c, _, _, _ -> c }) { p, q -> val h = p[1]; p[1] = p[2] - .66f; p[2] = .048f + h; p[0] = -p[0]; q[0] = 0f; q[1] = 0f; q[2] = 1f } }
        // a spring one may ride in a playground, the creature its seat
        else -> { limb(0f, 0f, 0f, 0f, 0f, .06f, .5f, .5f, .5f, .5f, 20, INKS[(s + 2) % 8], K.PANEL); var a = 0f; while (a < 18.8f) { val z = .06f + a * .018f; limb(cos(a) * .13f, sin(a) * .13f, z, cos(a + .5f) * .13f, sin(a + .5f) * .13f, z + .009f, .022f, .022f, .022f, .022f, 5, 0x3A4046, K.PANEL, false); a += .5f }; cast(id, 0f, 0f, .40f, .95f, -1, K.PAINT0); limb(-.42f, .12f, 1.0f, .42f, .12f, 1.0f, .025f, .025f, .025f, .025f, 7, 0xD9DDE0, K.PANEL) } } }

    // put together away from the picture's own thread
    private val done = java.util.concurrent.ConcurrentHashMap<Int, SMesh>(); private val asked = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<Int, Boolean>())
    private val maker by lazy { java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "posts").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } } }
    fun key(p: SPost) = p.look * 100000 + p.id * 100 + p.key.hashCode().and(0x7fffffff) % 64
    /** The thing of [p] when it is ready, once; asks for it otherwise. */
    fun ready(p: SPost): SMesh? { val k = key(p); done.remove(k)?.let { asked.remove(k); return it }; if (asked.add(k)) maker.execute { runCatching { done[k] = make(p.look, p.id, k % 100) } }; return null }
}
