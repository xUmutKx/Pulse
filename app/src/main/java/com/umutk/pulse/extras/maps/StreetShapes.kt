package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The kinds of surface the street's shader knows (StreetShader): what a triangle is made of. */
internal object K {
    const val FLAT = 0f; const val PLASTER = 1f; const val FACADE = 2f; const val SHOP = 3f; const val SIGN = 4f; const val GLASS = 5f; const val GLOW = 6f; const val POOL = 7f
    const val TINT = 8f; const val TINT2 = 9f; const val ASPHALT = 10f; const val SLAB = 11f; const val COBBLE = 12f; const val GRASS = 13f; const val SEA = 14f; const val LEAF = 15f
    const val PANEL = 16f; const val TILE = 17f; const val WOOD = 18f; const val RUG = 19f; const val PAINT = 20f; const val SHADE = 21f; const val SAND = 22f; const val BOARDS = 23f
    const val WINDOW = 24f; const val RAIL = 25f; const val BRICK = 26f; const val TILES = 27f; const val EARTH = 28f; const val BLADE = 29f; const val PAPER = 30f; const val CANAL = 31f
    /** The land and what shines: ploughed [FIELD], [SOIL], [BEACH], [GRAVEL], paint [MARK]s worn on asphalt, a plane's [TRAIL], [CAR] paint (uTint) with the sky in it, glass with the inside behind it ([GLASS_SEE], drawn after everything else of its model), standing [CROP]. The style byte turns the rows of FIELD and CROP (0 to 254 is half a turn); on SLAB and COBBLE 0 to 4 picks the paving: slabs, interlocking, small squares, long slabs, setts. */
    const val FIELD = 80f; const val SOIL = 81f; const val BEACH = 82f; const val GRAVEL = 83f; const val MARK = 84f; const val TRAIL = 85f; const val CAR = 86f; const val GLASS_SEE = 87f; const val CROP = 88f
    /** The far country, a plot of land with its rows (the style byte says what stands on it), corn and sunflowers standing. */
    const val AFAR = 60f; const val PLOT = 61f; const val CORN = 62f; const val SUNFLOWER = 63f
}

/** Triangles for the graphics chip: eight words a corner (place, way it faces + part, colour + style, place on the surface, kind of surface). */
internal class SMesh(size: Int = 1 shl 12) {
    var a = IntArray(size); var n = 0
    val corners: Int get() = n / STRIDE
    /** The part (limb, wing) and the style byte of what is added next. */
    var part = 0; var style = 255

    fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, c: Int, u: Float, w: Float, k: Float) {
        if (n + STRIDE > a.size) a = a.copyOf(a.size * 2)
        a[n++] = x.toRawBits(); a[n++] = y.toRawBits(); a[n++] = z.toRawBits()
        a[n++] = ((nx * 127).toInt() and 255) or (((ny * 127).toInt() and 255) shl 8) or (((nz * 127).toInt() and 255) shl 16) or (part shl 24)
        a[n++] = (c shr 16 and 255) or (c and 0xff00) or ((c and 255) shl 16) or (style shl 24)
        a[n++] = u.toRawBits(); a[n++] = w.toRawBits(); a[n++] = k.toRawBits()
    }
    /** Corners of another mesh as they are, and one of its triangles' corners put elsewhere. */
    fun raw(b: IntArray, from: Int, l: Int) { while (n + l > a.size) a = a.copyOf(a.size * 2); System.arraycopy(b, from, a, n, l); n += l }
    fun corner(x: Float, y: Float, u: Float, w: Float, b: IntArray, o: Int) { raw(b, o, STRIDE); a[n - 8] = x.toRawBits(); a[n - 7] = y.toRawBits(); a[n - 3] = u.toRawBits(); a[n - 2] = w.toRawBits() }
    fun add(o: SMesh) { if (n + o.n > a.size) a = a.copyOf(max(a.size * 2, n + o.n)); System.arraycopy(o.a, 0, a, n, o.n); n += o.n }

    /** Four corners in turn, facing the way they turn (seen from outside they run counter-clockwise). */
    fun quad(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float, c: Int, k: Float = 0f,
             u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f) {
        val px = cx - ax; val py = cy - ay; val pz = cz - az; val qx = dx - bx; val qy = dy - by; val qz = dz - bz
        var nx = py * qz - pz * qy; var ny = pz * qx - px * qz; var nz = px * qy - py * qx; val l = sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9f) return
        nx /= l; ny /= l; nz /= l
        v(ax, ay, az, nx, ny, nz, c, u0, v0, k); v(bx, by, bz, nx, ny, nz, c, u1, v0, k); v(cx, cy, cz, nx, ny, nz, c, u1, v1, k)
        v(ax, ay, az, nx, ny, nz, c, u0, v0, k); v(cx, cy, cz, nx, ny, nz, c, u1, v1, k); v(dx, dy, dz, nx, ny, nz, c, u0, v1, k)
    }
    /** An upright wall from one ground point to another; it faces right of its way. */
    fun wall(x0: Float, y0: Float, x1: Float, y1: Float, z0: Float, z1: Float, c: Int, k: Float = 0f, u0: Float = 0f, u1: Float = 1f, v0: Float = 0f, v1: Float = 1f) =
        quad(x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1, c, k, u0, v0, u1, v1)
    fun flat(x0: Float, y0: Float, x1: Float, y1: Float, z: Float, c: Int, k: Float = 0f, u1: Float = 1f, v1: Float = 1f) = quad(x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, c, k, 0f, 0f, u1, v1)
    /** A block centred on x and y. */
    fun box(x: Float, y: Float, sx: Float, sy: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) = block(x, y, 1f, 0f, sx, sy, z0, z1, c, k)
    /** A block turned: [ux],[uy] is the way its [sx] side runs. */
    fun block(x: Float, y: Float, ux: Float, uy: Float, sx: Float, sy: Float, z0: Float, z1: Float, c: Int, k: Float = 0f) {
        val ax = ux * sx / 2; val ay = uy * sx / 2; val bx = -uy * sy / 2; val by = ux * sy / 2
        val x0 = x - ax - bx; val y0 = y - ay - by; val x1 = x + ax - bx; val y1 = y + ay - by; val x2 = x + ax + bx; val y2 = y + ay + by; val x3 = x - ax + bx; val y3 = y - ay + by; val h = z1 - z0
        wall(x0, y0, x1, y1, z0, z1, c, k, 0f, sx, 0f, h); wall(x1, y1, x2, y2, z0, z1, c, k, 0f, sy, 0f, h); wall(x2, y2, x3, y3, z0, z1, c, k, 0f, sx, 0f, h); wall(x3, y3, x0, y0, z0, z1, c, k, 0f, sy, 0f, h)
        quad(x0, y0, z1, x1, y1, z1, x2, y2, z1, x3, y3, z1, c, k, 0f, 0f, sx, sy); if (z0 > .04f) quad(x3, y3, z0, x2, y2, z0, x1, y1, z0, x0, y0, z0, c, k, 0f, 0f, sx, sy)
    }
    /** A round post or limb: [ax]..[bx] are its half widths below and above; its middle may lean. */
    fun limb(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, ax: Float, ay: Float, bx: Float, by: Float, sides: Int, c: Int, k: Float = 0f, lid: Boolean = true) {
        val st = 2 * PI.toFloat() / sides
        for (i in 0 until sides) { val p = i * st; val q = p + st; val cp = cos(p); val sp = sin(p); val cq = cos(q); val sq = sin(q); val h = z1 - z0; val u0 = i.toFloat() / sides; val u1 = u0 + 1f / sides
            v(x0 + cp * ax, y0 + sp * ay, z0, cp, sp, 0f, c, u0, 0f, k); v(x0 + cq * ax, y0 + sq * ay, z0, cq, sq, 0f, c, u1, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, cq, sq, 0f, c, u1, h, k)
            v(x0 + cp * ax, y0 + sp * ay, z0, cp, sp, 0f, c, u0, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, cq, sq, 0f, c, u1, h, k); v(x1 + cp * bx, y1 + sp * by, z1, cp, sp, 0f, c, u0, h, k)
            if (lid) { v(x1, y1, z1, 0f, 0f, 1f, c, 0f, 0f, k); v(x1 + cp * bx, y1 + sp * by, z1, 0f, 0f, 1f, c, 0f, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, 0f, 0f, 1f, c, 0f, 0f, k) } }
    }
    fun post(x: Float, y: Float, r: Float, z0: Float, z1: Float, c: Int, k: Float = 0f, sides: Int = 6) = limb(x, y, z0, x, y, z1, r, r, r, r, sides, c, k)
    /** A ball; [from] 0 whole, .5 the upper half. */
    fun ball(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, c: Int, k: Float = 0f, sides: Int = 8, rings: Int = 5, from: Float = 0f) {
        val pi = PI.toFloat()
        fun p(i: Int, j: Int) { val a = i * 2 * pi / sides; val e = -pi / 2 + pi * (from + (1 - from) * j / rings); val ce = cos(e); val nx = cos(a) * ce; val ny = sin(a) * ce; val nz = sin(e); v(x + nx * rx, y + ny * ry, z + nz * rz, nx, ny, nz, c, i.toFloat() / sides * 6, j.toFloat() / rings * 3, k) }
        for (i in 0 until sides) for (j in 0 until rings) { if (j > 0 || from > 0) { p(i, j); p(i + 1, j); p(i + 1, j + 1) }; if (j < rings - 1) { p(i, j); p(i + 1, j + 1); p(i, j + 1) } }
    }
    /** A wheel standing across x. */
    fun wheel(x: Float, y: Float, r: Float, w: Float, hub: Int = 0x9AA0A6) { val s = 12; val st = 2 * PI.toFloat() / s
        for (i in 0 until s) { val p = i * st; val q = p + st; val y0 = y + cos(p) * r; val z0 = r + sin(p) * r; val y1 = y + cos(q) * r; val z1 = r + sin(q) * r
            quad(x - w / 2, y0, z0, x + w / 2, y0, z0, x + w / 2, y1, z1, x - w / 2, y1, z1, 0x17181A)
            for (e in floatArrayOf(-1f, 1f)) { val fx = x + e * w / 2; val g = .64f; v(fx, y, r, e, 0f, 0f, hub, 0f, 0f, 0f); v(fx, y + (y0 - y) * g, r + (z0 - r) * g, e, 0f, 0f, if (i % 2 == 0) hub else 0x4A4E54, 0f, 0f, 0f); v(fx, y + (y1 - y) * g, r + (z1 - r) * g, e, 0f, 0f, if (i % 2 == 0) hub else 0x4A4E54, 0f, 0f, 0f)
                quad(fx, y + (y0 - y) * g, r + (z0 - r) * g, fx, y0, z0, fx, y1, z1, fx, y + (y1 - y) * g, r + (z1 - r) * g, 0x1C1D20) } }
    }
    /** A filled outline (counter-clockwise), cut into triangles ear by ear. */
    fun fill(p: FloatArray, z: Float, c: Int, k: Float = 0f) {
        val ix = (0 until p.size / 2).toMutableList(); var guard = p.size * 6
        fun x(i: Int) = p[ix[(i + ix.size) % ix.size] * 2]
        fun y(i: Int) = p[ix[(i + ix.size) % ix.size] * 2 + 1]
        fun side(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
        var i = 0
        while (ix.size >= 3 && guard-- > 0) {
            val ax = x(i - 1); val ay = y(i - 1); val bx = x(i); val by = y(i); val cx = x(i + 1); val cy = y(i + 1)
            var ear = ix.size == 3 || side(ax, ay, bx, by, cx, cy) > -1e-5f
            if (ear && ix.size > 3) for (j in 0 until ix.size) {
                val px = x(j); val py = y(j)
                if ((px == ax && py == ay) || (px == bx && py == by) || (px == cx && py == cy)) continue
                if (side(ax, ay, bx, by, px, py) >= 0 && side(bx, by, cx, cy, px, py) >= 0 && side(cx, cy, ax, ay, px, py) >= 0) { ear = false; break }
            }
            if (ear) {
                v(ax, ay, z, 0f, 0f, 1f, c, ax, ay, k); v(bx, by, z, 0f, 0f, 1f, c, bx, by, k); v(cx, cy, z, 0f, 0f, 1f, c, cx, cy, k)
                ix.removeAt(i % ix.size); if (ix.isNotEmpty()) i %= ix.size
            } else i = (i + 1) % ix.size
        }
    }
    companion object { const val STRIDE = 8 }
}

/** People, animals, vehicles and trees, all looking to +y with their feet or wheels at 0. */
internal object StreetShapes {
    private const val PI2 = (PI * 2).toFloat()
    fun mix(a: Int, b: Int): Int { var h = a * 73856093 xor b * 19349663; h = h xor (h ushr 13); h *= 1274126177; return (h xor (h ushr 16)) and 0x7fffffff }
    fun rnd(a: Int, b: Int) = mix(a, b) % 10007 / 10007f

    // ------------------------------------------------------------ people

    /** How many different people there are: men 0-2, women 3-6, a child 7. */
    const val PEOPLE = 8
    fun woman(i: Int) = i in 3..6

    /** Legs are parts 1 and 2, arms 3 and 4; the shader swings, bends and seats them. The top takes the first tint, the rest the second. */
    fun person(i: Int): SMesh = SMesh().apply {
        val w = woman(i); val skin = intArrayOf(0xE2B391, 0xC98F69, 0xD9A680, 0xEBC3A4, 0xDDA884, 0xE6BC9C, 0xD29C76, 0xEBC3A4)[i]
        val hair = intArrayOf(0x2A1C14, 0x4A3626, 0x8E8A86, 0x5B3A22, 0x1D1512, 0x9C6A3A, 0x3A2A5A, 0x4A2E1C)[i]
        val hip = if (w) .165f else .155f; val sho = if (w) .185f else .225f; val waist = if (w) .125f else .155f
        val long = i == 5; val skirt = i == 4
        // legs: thigh, shin and shoe
        for (s in intArrayOf(-1, 1)) { part = if (s < 0) 1 else 2; val lx = s * .085f; val c = if (skirt) skin else 0xFFFFFF; val k = if (skirt) K.FLAT else K.TINT2
            limb(lx, 0f, .48f, lx, 0f, .92f, .06f, .065f, .085f, .09f, 7, c, k, false); limb(lx, 0f, .08f, lx, 0f, .48f, .042f, .046f, .06f, .066f, 7, c, k, false)
            ball(lx, .045f, .05f, .048f, .125f, .055f, if (skirt) 0xB03A3A else intArrayOf(0x1F1D1C, 0xE8E6E2, 0x4A3222)[i % 3], K.FLAT, 7, 4) }
        part = 0
        // the trunk, in four rings
        limb(0f, 0f, .86f, 0f, 0f, 1.0f, hip, .11f, hip * .97f, .105f, 10, 0xFFFFFF, if (skirt || long) K.TINT else K.TINT2, false)
        limb(0f, 0f, .98f, 0f, 0f, 1.12f, hip, .11f, waist, .095f, 10, 0xFFFFFF, K.TINT, false)
        limb(0f, 0f, 1.12f, 0f, .005f, 1.32f, waist, .095f, sho * .92f, .115f, 10, 0xFFFFFF, K.TINT, false)
        limb(0f, .005f, 1.32f, 0f, 0f, 1.45f, sho * .92f, .115f, .06f, .06f, 10, 0xFFFFFF, K.TINT, false)
        if (w) for (s in intArrayOf(-1, 1)) ball(s * .07f, .08f, 1.27f, .062f, .06f, .065f, 0xFFFFFF, K.TINT, 7, 4)
        if (skirt) limb(0f, 0f, .52f, 0f, 0f, 1.0f, .24f, .2f, hip, .11f, 12, 0xFFFFFF, K.TINT, false)
        if (long) limb(0f, 0f, .2f, 0f, 0f, 1.0f, .23f, .19f, hip, .115f, 12, 0xFFFFFF, K.TINT, false)
        if (!w && i == 1) { box(0f, .118f, .035f, .012f, 1.02f, 1.36f, 0x23262C); limb(0f, 0f, .96f, 0f, 0f, .99f, hip + .004f, .114f, hip + .004f, .114f, 10, 0x2A1C14, K.FLAT, false) }
        // arms: sleeve, forearm, hand
        for (s in intArrayOf(-1, 1)) { part = if (s < 0) 3 else 4; val ax = s * (sho + .015f); val bare = i == 0 || i == 3 || i == 7
            ball(ax * .96f, 0f, 1.37f, .058f, .06f, .06f, 0xFFFFFF, K.TINT, 7, 4); limb(ax * 1.06f, 0f, 1.1f, ax, 0f, 1.38f, .042f, .045f, .052f, .055f, 7, 0xFFFFFF, K.TINT, false)
            limb(ax * 1.1f, .01f, .86f, ax * 1.06f, 0f, 1.1f, .03f, .032f, .04f, .042f, 7, if (bare) skin else 0xFFFFFF, if (bare) K.FLAT else K.TINT, false); ball(ax * 1.1f, .015f, .82f, .032f, .042f, .055f, skin, K.FLAT, 6, 4) }
        part = 0
        // neck, head, face
        limb(0f, 0f, 1.42f, 0f, .005f, 1.53f, .05f, .052f, .046f, .05f, 8, skin, K.FLAT, false)
        ball(0f, .008f, 1.63f, .083f, .098f, .118f, skin, K.FLAT, 10, 8); ball(0f, .108f, 1.615f, .013f, .02f, .02f, skin, K.FLAT, 5, 3)
        for (s in intArrayOf(-1, 1)) { ball(s * .033f, .092f, 1.645f, .015f, .010f, .010f, 0xF7F5F0, K.FLAT, 6, 3); ball(s * .033f, .101f, 1.645f, .008f, .005f, .008f, 0x2A1A12, K.FLAT, 5, 3); box(s * .033f, .098f, .036f, .008f, 1.666f, 1.673f, hair); ball(s * .084f, 0f, 1.625f, .012f, .02f, .03f, skin, K.FLAT, 5, 3) }
        box(0f, .1f, .042f, .008f, 1.572f, 1.58f, if (w) 0xB6483F else 0xA9705A)
        when (i) {
            5 -> { // a headscarf
                ball(0f, -.012f, 1.645f, .104f, .112f, .125f, 0xFFFFFF, K.TINT2, 10, 6, .32f); limb(0f, -.02f, 1.38f, 0f, -.02f, 1.6f, .15f, .125f, .1f, .1f, 10, 0xFFFFFF, K.TINT2, false) }
            else -> { ball(0f, -.018f, 1.665f, .093f, .103f, .1f, hair, K.FLAT, 10, 5, .42f); ball(0f, -.045f, 1.63f, .088f, .07f, .11f, hair, K.FLAT, 9, 5)
                if (i == 3) { limb(0f, -.07f, 1.28f, 0f, -.05f, 1.68f, .075f, .03f, .09f, .055f, 9, hair, K.FLAT, false) }   // long, loose
                if (i == 4) { ball(0f, -.125f, 1.7f, .04f, .04f, .045f, hair, K.FLAT, 7, 4); limb(0f, -.15f, 1.38f, 0f, -.13f, 1.7f, .018f, .02f, .035f, .03f, 6, hair, K.FLAT, false) }   // a tail
                if (i == 6) { limb(0f, -.03f, 1.5f, 0f, -.03f, 1.7f, .1f, .085f, .095f, .09f, 10, hair, K.FLAT, false); box(.06f, .09f, .06f, .015f, 1.68f, 1.72f, hair) }   // a short cut
                if (i == 1) ball(0f, .03f, 1.572f, .07f, .072f, .052f, hair, K.FLAT, 8, 4)   // a beard
                if (i == 2) { ball(0f, .0f, 1.725f, .1f, .12f, .045f, 0x4A4E55, K.FLAT, 9, 4); box(0f, .108f, .06f, .02f, 1.585f, 1.6f, hair) } }   // a cap and a moustache
        }
        // what they carry
        if (i == 3 || i == 6) { box(sho + .06f, -.02f, .07f, .2f, .92f, 1.1f, if (i == 3) 0x7A3E2A else 0x23262C); quad(sho + .05f, -.08f, 1.1f, sho + .06f, .04f, 1.1f, .05f, .02f, 1.44f, .03f, -.03f, 1.44f, 0x2A2320) }
        if (i == 0) { box(0f, -.17f, .27f, .13f, 1.05f, 1.4f, 0x2F4B6E); box(0f, -.24f, .2f, .04f, 1.08f, 1.24f, 0x263C58) }
    }

    // ------------------------------------------------------------ animals

    /** A gull or a pigeon: its wings (parts 5 and 6) beat. */
    fun bird(body: Int, wing: Int, tip: Int, beak: Int): SMesh = SMesh().apply {
        ball(0f, 0f, .1f, .055f, .15f, .06f, body, K.FLAT, 7, 5); ball(0f, .15f, .14f, .038f, .045f, .04f, body, K.FLAT, 6, 4); limb(0f, .18f, .135f, 0f, .24f, .13f, .012f, .012f, .002f, .002f, 4, beak, K.FLAT, false)
        quad(-.02f, -.12f, .1f, .02f, -.12f, .1f, .06f, -.26f, .1f, -.06f, -.26f, .1f, wing)
        for (s in intArrayOf(-1, 1)) { part = if (s < 0) 5 else 6; quad(s * .03f, -.07f, .12f, s * .03f, .08f, .12f, s * .26f, .07f, .12f, s * .24f, -.06f, .12f, wing); quad(s * .24f, -.06f, .12f, s * .26f, .07f, .12f, s * .5f, -.04f, .12f, s * .44f, -.07f, .12f, tip) }
        part = 0; for (s in intArrayOf(-1, 1)) box(s * .02f, .01f, .008f, .008f, 0f, .06f, beak)
    }
    /** A cat or a dog: legs are parts 7 and 8. */
    fun pet(dog: Boolean, c: Int, c2: Int): SMesh = SMesh().apply { val s = if (dog) 1.75f else 1f; val h = .17f * s
        ball(0f, 0f, h + .055f * s, .062f * s, .19f * s, .066f * s, c, K.FLAT, 8, 6); ball(0f, .13f * s, h + .06f * s, .06f * s, .08f * s, .07f * s, c2, K.FLAT, 7, 5); ball(0f, .235f * s, h + .145f * s, .05f * s, .055f * s, .05f * s, c, K.FLAT, 8, 5); ball(0f, (if (dog) .3f else .28f) * s, h + .128f * s, .024f * s, (if (dog) .05f else .026f) * s, .022f * s, c2, K.FLAT, 6, 4)
        for (e in intArrayOf(-1, 1)) { limb(e * .03f * s, .225f * s, h + .18f * s, e * .038f * s, .225f * s, h + .235f * s, .018f * s, .01f * s, .002f, .002f, 5, c, K.FLAT, false); ball(e * .02f * s, .283f * s, h + .158f * s, .007f * s, .005f * s, .007f * s, 0x15120F, K.FLAT, 5, 3)
            for (f in intArrayOf(-1, 1)) { part = if (e * f > 0) 7 else 8; limb(e * .035f * s, f * .12f * s, 0f, e * .035f * s, f * .12f * s, h + .05f * s, .015f * s, .018f * s, .022f * s, .026f * s, 6, if (f > 0) c2 else c, K.FLAT, false) }; part = 0 }
        limb(0f, -.17f * s, h + .08f * s, 0f, -.32f * s, h + (if (dog) .2f else .26f) * s, .018f * s, .018f * s, .01f * s, .01f * s, 5, c, K.FLAT, false)
    }

    // ------------------------------------------------------------ vehicles

    const val SEDAN = 0; const val HATCH = 1; const val SUV = 2; const val VAN = 3; const val OLD = 4; const val TAXI = 5; const val BUS = 6; const val TRUCK = 7; const val SCOOTER = 8; const val BIKE = 9
    const val RIDES = 10
    /** Half the length and half the width of each, for what it may not run through. */
    val HALF = arrayOf(2.25f to .9f, 2.0f to .87f, 2.28f to .95f, 2.2f to .91f, 2.1f to .82f, 2.25f to .9f, 5.8f to 1.27f, 3.4f to 1.1f, .95f to .35f, .9f to .3f)

    /** A shell through cross sections: each is y, bottom, top, half width at the belt, half width at the top. */
    private fun SMesh.shell(s: Array<FloatArray>, c: Int, k: Float, belt: Float = .55f, ends: Boolean = true) {
        fun ring(q: FloatArray): Array<FloatArray> { val zb = q[1]; val zt = q[2]; val zm = zb + (zt - zb) * belt; val h = q[3]; val t = q[4]
            return arrayOf(floatArrayOf(h * .9f, zb), floatArrayOf(h, zb + (zm - zb) * .45f), floatArrayOf(h, zm), floatArrayOf((h + t) / 2 + .02f, zt - (zt - zm) * .22f), floatArrayOf(t, zt), floatArrayOf(-t, zt), floatArrayOf(-(h + t) / 2 - .02f, zt - (zt - zm) * .22f), floatArrayOf(-h, zm), floatArrayOf(-h, zb + (zm - zb) * .45f), floatArrayOf(-h * .9f, zb)) }
        for (i in 0 until s.size - 1) { val a = ring(s[i]); val b = ring(s[i + 1]); for (j in 0 until a.size - 1) quad(a[j][0], s[i][0], a[j][1], b[j][0], s[i + 1][0], b[j][1], b[j + 1][0], s[i + 1][0], b[j + 1][1], a[j + 1][0], s[i][0], a[j + 1][1], c, k) }
        if (ends) for (e in intArrayOf(0, s.size - 1)) { val a = ring(s[e]); val y = s[e][0]; val n = if (e == 0) -1f else 1f; for (j in 1 until a.size - 1) for (q in intArrayOf(0, j, j + 1)) v(a[q][0], y, a[q][1], 0f, n, 0f, c, 0f, 0f, k) }
    }

    fun ride(t: Int): SMesh = when (t) { BUS -> bus(); TRUCK -> truck(); SCOOTER -> scooter(); BIKE -> bicycle(); else -> auto(t) }

    private fun auto(t: Int): SMesh = SMesh().apply {
        val (hl, hw0) = HALF[t]; val hw = hw0 - .02f; val van = t == VAN; val suv = t == SUV; val old = t == OLD; val hatch = t == HATCH
        val g = if (suv) .3f else .2f; val hood = if (van) 1.02f else if (suv) 1.08f else if (old) .9f else .9f; val belt = if (van) 1.1f else if (suv) 1.14f else .95f; val roof = if (van) 1.82f else if (suv) 1.68f else if (old) 1.38f else if (hatch) 1.48f else 1.45f
        val nose = if (old) .74f else if (suv) .86f else if (van) .86f else .68f; val tail = if (van || hatch || suv) belt else if (old) .92f else .98f; val tail2 = if (van || suv || hatch) belt - .04f else .9f
        shell(arrayOf(floatArrayOf(-hl, g + .14f, tail2, hw * .86f, hw * .78f), floatArrayOf(-hl + .1f, g + .06f, tail, hw * .95f, hw * .86f), floatArrayOf(-hl + .6f, g, tail, hw, hw * .92f), floatArrayOf(-.4f, g, belt, hw, hw * .94f), floatArrayOf(hl * .35f, g, belt - .01f, hw, hw * .93f),
            floatArrayOf(hl * .55f, g, hood, hw, hw * .88f), floatArrayOf(hl - .45f, g + .02f, hood - (if (old) .03f else .08f), hw * .97f, hw * .84f), floatArrayOf(hl - .1f, g + .06f, nose, hw * .9f, hw * .76f), floatArrayOf(hl, g + .14f, nose - .1f, hw * .8f, hw * .68f)), 0xFFFFFF, K.PAINT)
        // the cabin: back glass foot, roof back, roof front, windscreen foot
        val a = if (van) -hl + .02f else if (suv || hatch) -hl + .1f else -hl * .62f; val b = if (van) -hl + .12f else if (suv || hatch) -hl + .5f else if (old) -hl * .42f else -hl * .34f; val c = if (old) .12f * hl else hl * .12f; val d = if (old) hl * .3f else hl * .5f; val tw = hw * (if (van) .86f else if (old) .74f else .7f); val bw = hw * .93f
        fun at(y: Float, z: Float): Float { val f = ((z - belt) / (roof - belt)).coerceIn(0f, 1f); return bw + (tw - bw) * f }
        for (s in floatArrayOf(-1f, 1f)) { quad(s * bw, a, belt, s * bw, d, belt, s * tw, c, roof, s * tw, b, roof, 0xFFFFFF, K.PAINT)
            // the side windows, in the shape of the cabin
            fun pane(p: Float, q: Float, solid: Boolean) { val z0 = belt + .035f; val z1 = roof - .1f; val f0 = (z0 - belt) / (roof - belt); val f1 = (z1 - belt) / (roof - belt)
                fun yy(u: Float, f: Float): Float { val lo = a + (d - a) * u; val hi = b + (c - b) * u; return lo + (hi - lo) * f }
                quad(s * (at(0f, z0) + .008f), yy(p, f0), z0, s * (at(0f, z0) + .008f), yy(q, f0), z0, s * (at(0f, z1) + .008f), yy(q, f1), z1, s * (at(0f, z1) + .008f), yy(p, f1), z1, if (solid) 0xFFFFFF else 0x1B2329, if (solid) K.PAINT else K.GLASS) }
            pane(.05f, .33f, van); pane(.36f, .6f, van); pane(.635f, .93f, false)
            // the lines of the doors, the handles, the mirror
            for (u in floatArrayOf(-.42f, .32f)) { val y = if (van) u + .2f else u; box(s * (hw + .001f), y * hl * .9f, .006f, .012f, g + .12f, belt - .02f, 0x22252A) }; box(s * (hw + .008f), -.05f * hl, .02f, .14f, belt - .13f, belt - .1f, 0x2A2D31); box(s * (hw + .008f), -.62f * hl, .02f, .14f, belt - .13f, belt - .1f, 0x2A2D31)
            box(s * (hw + .07f), d - .22f, .13f, .1f, belt + .02f, belt + .15f, 0xFFFFFF, K.PAINT); box(s * (hw - .02f), 0f, .05f, hl * 1.1f, g - .02f, g + .1f, 0x1C1E21) }
        quad(-tw, b, roof, tw, b, roof, tw, c, roof, -tw, c, roof, 0xFFFFFF, K.PAINT)
        // windscreen and back glass
        fun pane(y0: Float, y1: Float, out: Float) { val f = .1f; val g0 = .12f; 
            fun p(e: Float, h: Float) = floatArrayOf(e * (bw + (tw - bw) * h) * .93f, y0 + (y1 - y0) * h + out, belt + (roof - belt) * h)
             val q0 = p(-1f, f * .4f); val q1 = p(1f, f * .4f); val q2 = p(1f, 1 - g0); val q3 = p(-1f, 1 - g0)
            quad(q0[0], q0[1], q0[2], q1[0], q1[1], q1[2], q2[0], q2[1], q2[2], q3[0], q3[1], q3[2], 0x1B2329, K.GLASS) }
        quad(-bw, d, belt, bw, d, belt, tw, c, roof, -tw, c, roof, 0xFFFFFF, K.PAINT); quad(-bw, a, belt, bw, a, belt, tw, b, roof, -tw, b, roof, 0xFFFFFF, K.PAINT)
        pane(d, c, .012f); if (!van) pane(a, b, -.012f)
        // lamps, grille, plates
        val fy = hl - .05f; val fz = nose - .1f
        for (s in floatArrayOf(-1f, 1f)) { if (old) box(s * hw * .62f, fy + .03f, .26f, .08f, fz - .09f, fz + .05f, 0xF4F6F2, K.GLOW) else ball(s * hw * .64f, fy - .06f, fz, .16f, .13f, .065f, 0xF4F6F2, K.GLOW, 8, 4)
            box(s * hw * .74f, -hl - .002f, .24f, .06f, tail2 - .22f, tail2 - .06f, 0xB3201C, K.GLOW); wheel(s * (hw - .08f), hl * .62f, if (suv) .36f else .31f, .2f); wheel(s * (hw - .08f), -hl * .6f, if (suv) .36f else .31f, .2f)
            for (y in floatArrayOf(hl * .62f, -hl * .6f)) ball(s * (hw - .012f), y, if (suv) .37f else .32f, .02f, if (suv) .42f else .37f, if (suv) .42f else .37f, 0x101113, K.FLAT, 10, 6) }
        box(0f, hl - .01f, hw * .9f, .05f, g + .2f, fz - .06f, 0x17191C); box(0f, hl + .02f, .5f, .02f, g + .15f, g + .26f, 0xF2F3F0); box(0f, -hl - .01f, .5f, .02f, if (old) .5f else .62f, if (old) .61f else .73f, 0xF2F3F0); box(0f, hl - .04f, hw * 1.5f, .1f, g + .06f, g + .16f, 0x24272B); box(0f, -hl + .03f, hw * 1.5f, .1f, g + .06f, g + .2f, 0x24272B)
        if (t == TAXI) { box(0f, (b + c) / 2, .5f, .16f, roof + .01f, roof + .17f, 0xFFD23A, K.GLOW); box(0f, (b + c) / 2, .4f, .17f, roof + .05f, roof + .13f, 0x23252A) }
        if (suv) for (s in floatArrayOf(-1f, 1f)) box(s * tw * .9f, (b + c) / 2, .04f, c - b, roof + .02f, roof + .06f, 0x33373C)
    }
    private fun bus(): SMesh = SMesh().apply { val l = 5.75f; val w = 1.25f
        shell(arrayOf(floatArrayOf(-l, .35f, 2.95f, w * .97f, w * .92f), floatArrayOf(-l + .15f, .3f, 3.05f, w, w * .95f), floatArrayOf(l - .25f, .3f, 3.05f, w, w * .95f), floatArrayOf(l, .35f, 2.9f, w * .95f, w * .88f)), 0xFFFFFF, K.PAINT)
        for (s in floatArrayOf(-1f, 1f)) { var y = -l + .5f; while (y < l - 1f) { box(s * (w + .005f), y + .62f, .02f, 1.18f, 1.35f, 2.45f, 0x1B2329, K.GLASS); y += 1.26f }; box(s * (w + .006f), 0f, .015f, l * 1.9f, .85f, 1.02f, 0x1F7A8C); for (yy in floatArrayOf(3.6f, -3.3f)) wheel(s * (w - .13f), yy, .48f, .3f) }
        for (yy in floatArrayOf(4.9f, .6f)) { box(w + .012f, yy, .02f, 1.15f, .42f, 2.5f, 0x15191C, K.GLASS); box(w + .025f, yy, .01f, .04f, .42f, 2.5f, 0x8A9096) }
        box(0f, l + .005f, w * 1.75f, .02f, 1.15f, 2.4f, 0x1B2329, K.GLASS); box(0f, l + .01f, w * 1.3f, .03f, 2.5f, 2.78f, 0xFFB030, K.GLOW); box(0f, -l - .005f, w * 1.5f, .02f, 1.6f, 2.5f, 0x1B2329, K.GLASS)
        for (s in floatArrayOf(-1f, 1f)) { box(s * .9f, l + .005f, .36f, .04f, .62f, .82f, 0xF4F6F2, K.GLOW); box(s * 1.05f, -l - .005f, .16f, .04f, .7f, 1.2f, 0xB3201C, K.GLOW); box(s * (w + .16f), l - .1f, .08f, .16f, 1.9f, 2.35f, 0x23262A) }; box(0f, 0f, 1.5f, 3.2f, 3.05f, 3.28f, 0xD6D9DB); box(0f, l + .02f, .5f, .02f, .45f, .57f, 0xF2F3F0) }
    private fun truck(): SMesh = SMesh().apply { val l = 3.35f
        shell(arrayOf(floatArrayOf(1.55f, .5f, 2.2f, 1.0f, .94f), floatArrayOf(2.7f, .5f, 2.25f, 1.02f, .94f), floatArrayOf(3.15f, .45f, 1.35f, 1.02f, .98f), floatArrayOf(l, .5f, 1.1f, .96f, .92f)), 0xFFFFFF, K.PAINT)
        quad(-.88f, 3.17f, 1.36f, .88f, 3.17f, 1.36f, .84f, 2.76f, 2.1f, -.84f, 2.76f, 2.1f, 0x1B2329, K.GLASS); for (s in floatArrayOf(-1f, 1f)) { box(s * 1.0f, 2.25f, .06f, .8f, 1.4f, 2.0f, 0x1B2329, K.GLASS); wheel(s * .9f, 2.35f, .4f, .24f); wheel(s * .9f, -1.9f, .4f, .36f); box(s * .72f, l + .005f, .3f, .04f, .72f, .9f, 0xF4F6F2, K.GLOW); box(s * .85f, -l - .01f, .24f, .04f, .62f, .74f, 0xB3201C, K.GLOW) }
        box(0f, -.95f, 2.14f, 4.8f, .85f, 2.95f, 0xEDEEEC, K.PANEL); box(0f, -.95f, 1.2f, 4.8f, .55f, .85f, 0x24272B); box(0f, l + .015f, .5f, .02f, .5f, .62f, 0xF2F3F0) }
    private fun SMesh.rider() { // sits on the saddle, hands on the bar
        limb(0f, -.12f, .82f, 0f, .02f, 1.35f, .16f, .12f, .2f, .11f, 9, 0xFFFFFF, K.TINT); ball(0f, .06f, 1.56f, .115f, .13f, .13f, 0x23262C, K.GLASS, 9, 6); ball(0f, .1f, 1.52f, .08f, .1f, .08f, 0xD9A680, K.FLAT, 7, 4)
        for (s in floatArrayOf(-1f, 1f)) { limb(s * .1f, -.08f, .84f, s * .15f, .3f, .74f, .08f, .08f, .065f, .065f, 6, 0xFFFFFF, K.TINT2); limb(s * .15f, .2f, .3f, s * .15f, .3f, .76f, .05f, .05f, .062f, .062f, 6, 0xFFFFFF, K.TINT2); limb(s * .22f, .45f, 1.02f, s * .2f, .03f, 1.3f, .036f, .036f, .05f, .05f, 6, 0xFFFFFF, K.TINT) } }
    private fun scooter(): SMesh = SMesh().apply { wheel(0f, .66f, .24f, .12f); wheel(0f, -.6f, .24f, .13f)
        shell(arrayOf(floatArrayOf(-.92f, .5f, .72f, .1f, .07f), floatArrayOf(-.6f, .38f, .76f, .17f, .13f), floatArrayOf(-.12f, .3f, .76f, .18f, .13f), floatArrayOf(.02f, .24f, .34f, .18f, .15f), floatArrayOf(.32f, .24f, .34f, .16f, .14f)), 0xFFFFFF, K.PAINT); box(0f, -.35f, .26f, .66f, .74f, .82f, 0x1D1E21)
        quad(-.2f, .36f, .28f, .2f, .36f, .28f, .15f, .5f, .95f, -.15f, .5f, .95f, 0xFFFFFF, K.PAINT); quad(-.2f, .4f, .28f, .2f, .4f, .28f, .15f, .56f, .95f, -.15f, .56f, .95f, 0xFFFFFF, K.PAINT); box(0f, .52f, .56f, .05f, .98f, 1.03f, 0x1D1E21); ball(0f, .58f, .86f, .08f, .06f, .08f, 0xF4F6F2, K.GLOW, 7, 4); box(0f, -.93f, .14f, .03f, .6f, .68f, 0xB3201C, K.GLOW); rider() }
    private fun bicycle(): SMesh = SMesh().apply { for (y in floatArrayOf(.52f, -.5f)) { val s = 16; for (i in 0 until s) { val p = i * PI2 / s; val q = p + PI2 / s; for (e in floatArrayOf(-.016f, .016f)) quad(e, y + cos(p) * .33f, .33f + sin(p) * .33f, e, y + cos(q) * .33f, .33f + sin(q) * .33f, e, y + cos(q) * .295f, .33f + sin(q) * .295f, e, y + cos(p) * .295f, .33f + sin(p) * .295f, 0x17181A); if (i % 2 == 0) quad(-.003f, y, .325f, -.003f, y, .335f, .003f, y + cos(p) * .3f, .33f + sin(p) * .3f, .003f, y + cos(p) * .3f, .34f + sin(p) * .3f, 0x9AA0A6) } }
        fun bar(y0: Float, z0: Float, y1: Float, z1: Float) { quad(-.018f, y0, z0, .018f, y0, z0, .018f, y1, z1, -.018f, y1, z1, 0xFFFFFF, K.PAINT); quad(-.018f, y0, z0 - .03f, -.018f, y0, z0 + .01f, -.018f, y1, z1 + .01f, -.018f, y1, z1 - .03f, 0xFFFFFF, K.PAINT); quad(.018f, y0, z0 - .03f, .018f, y0, z0 + .01f, .018f, y1, z1 + .01f, .018f, y1, z1 - .03f, 0xFFFFFF, K.PAINT) }
        bar(-.5f, .33f, -.05f, .3f); bar(-.05f, .3f, .38f, .78f); bar(-.05f, .3f, -.2f, .82f); bar(-.2f, .75f, .38f, .8f); bar(-.5f, .33f, -.2f, .75f); bar(.52f, .33f, .36f, .95f); box(0f, .36f, .5f, .03f, .96f, .99f, 0x1D1E21); box(0f, -.2f, .13f, .24f, .82f, .87f, 0x1D1E21); rider() }

    val PAINTS = intArrayOf(0xF2F2F0, 0xF2F2F0, 0xDDE0E2, 0x1E2024, 0x8E959C, 0x5C636B, 0xA52A2A, 0x274C86, 0x6B6257, 0x24405A, 0xC9BFA9, 0x3F5B45)
    fun paint(t: Int, s: Int) = when (t) { TAXI -> 0xFFC81E; BUS -> intArrayOf(0xF4F5F3, 0x3E9A5C, 0xF4F5F3)[s % 3]; TRUCK -> intArrayOf(0xF2F2F0, 0xC23A2A, 0x2F5D9E)[s % 3]; VAN -> intArrayOf(0xF4F4F2, 0xF4F4F2, 0x9AA0A6, 0x2B4A78)[s % 4]; OLD -> intArrayOf(0x4A4438, 0xE8E4D8, 0x8E2A24, 0x3B5268)[s % 4]; else -> PAINTS[s % PAINTS.size] }

    // ------------------------------------------------------------ plants

    /** Cards of leaves round a middle: each faces out, so the crown is lit like a ball. */
    private fun SMesh.leaves(x: Float, y: Float, z: Float, rx: Float, rz: Float, cards: Int, size: Float, c: Int, seed: Int) {
        for (i in 0 until cards) { val f = (i + .5f) / cards; val e = 1 - 2 * f; val a = i * 2.399963f + rnd(seed, i) * .6f; val q = sqrt(1 - e * e); val nx = cos(a) * q; val ny = sin(a) * q; val nz = e; val r = .72f + .3f * rnd(seed, i + 99)
            val px = x + nx * rx * r; val py = y + ny * rx * r; val pz = z + nz * rz * r; val s = size * (.75f + .5f * rnd(seed, i + 7)); val t = rnd(seed, i + 31) * PI2
            // two ways along the card, turned by chance
            var ux = -ny; var uy = nx; var uz = 0f; val l = hypot(ux, uy).coerceAtLeast(.05f); ux /= l; uy /= l; val wx = ny * uz - nz * uy; val wy = nz * ux - nx * uz; val wz = nx * uy - ny * ux
            val ct = cos(t) * s; val st = sin(t) * s; val ax = ux * ct + wx * st; val ay = uy * ct + wy * st; val az = uz * ct + wz * st; val bx = -ux * st + wx * ct; val by = -uy * st + wy * ct; val bz = -uz * st + wz * ct
            val u = (mix(seed, i) % 32) * 4f; val g = .5f * nz + .5f
            fun p(m: Float, n: Float) = v(px + ax * m + bx * n, py + ay * m + by * n, pz + az * m + bz * n, nx * .9f, ny * .9f, (nz * .8f + .2f * g).coerceIn(-1f, 1f), c, u + (m + 1) * 1.5f, (n + 1) * 1.5f, K.LEAF)
            p(-1f, -1f); p(1f, -1f); p(1f, 1f); p(-1f, -1f); p(1f, 1f); p(-1f, 1f) }
    }
    val GREENS = intArrayOf(0x5C8A3E, 0x4F7F3A, 0x6E9648, 0x3F6E38)
    /** A broad street tree of [h] metres; [near] gives it more leaves. */
    fun tree(m: SMesh, x: Float, y: Float, h: Float, seed: Int, near: Boolean) { val c = GREENS[seed % 4]; val t = h * .4f; val lx = (rnd(seed, 1) - .5f) * .3f; val ly = (rnd(seed, 2) - .5f) * .3f; val r = h * .3f
        m.limb(x, y, 0f, x + lx, y + ly, t, .15f, .15f, .1f, .1f, if (near) 7 else 5, 0x6B5642, K.WOOD, false)
        for (i in 0 until if (near) 4 else 2) { val a = i * 1.7f + seed % 6; m.limb(x + lx, y + ly, t - .05f, x + lx + cos(a) * r * .55f, y + ly + sin(a) * r * .55f, t + r * .9f, .08f, .08f, .03f, .03f, 5, 0x6B5642, K.WOOD, false) }
        val form = seed / 11 % 5; val bloom = seed / 57 % 17 == 0; val lc = if (bloom) intArrayOf(0xE7B4C6, 0xF1D7DE, 0xC48AC9)[seed / 3 % 3] else if (seed / 57 % 13 == 1) 0x9AA23E else c
        fun lump(dx: Float, dy: Float, dz: Float, rr: Float, rz: Float, cards: Int, k: Int) { val px = x + lx + dx; val py = y + ly + dy; val pz = t + dz; if (near) { m.ball(px, py, pz, rr * .62f, rr * .62f, rz * .62f, (c shr 1) and 0x7F7F7F, K.FLAT, 6, 4); m.leaves(px, py, pz, rr, rz, cards, h * .082f, lc, seed + k) } else { m.leaves(px, py, pz, rr, rz, cards / 4 + 3, h * .15f, lc, seed + k); m.ball(px, py, pz, rr * .72f, rr * .72f, rz * .74f, (lc shr 1) and 0x7F7F7F, K.FLAT, 6, 4) } }
        when (form) {
            0 -> { lump(0f, 0f, r * .95f, r * .85f, r * .8f, 64, 1); for (i in 0 until 3) { val a = i * 2.1f + seed % 5; lump(cos(a) * r * .62f, sin(a) * r * .62f, r * (.7f + .5f * rnd(seed, i + 40)), r * .56f, r * .48f, 34, i + 2) } }
            1 -> { lump(0f, 0f, r * .8f, r * .58f, r * .9f, 60, 1); lump(lx, ly, r * 1.8f, r * .44f, r * .8f, 44, 2) }                       // tall
            2 -> for (i in 0 until 5) { val a = i * PI2 / 5 + seed % 7; val q = if (i == 4) 0f else .78f; lump(cos(a) * r * q, sin(a) * r * q, r * (if (i == 4) 1.25f else .55f + .4f * rnd(seed, i + 60)), r * .62f, r * .42f, 34, i + 1) }   // wide, in storeys
            3 -> { lump(-r * .3f, r * .12f, r * .75f, r * .72f, r * .62f, 52, 1); lump(r * .42f, -r * .2f, r * 1.15f, r * .6f, r * .56f, 44, 2); lump(-r * .05f, r * .1f, r * 1.65f, r * .45f, r * .42f, 30, 3) }
            else -> { lump(0f, 0f, r * .9f, r * .98f, r * .66f, 78, 1); lump(r * .15f, r * .1f, r * 1.45f, r * .62f, r * .5f, 40, 2) } } }
    /** Standing grass over a patch, some of it in flower. */
    fun turf(m: SMesh, x0: Float, y0: Float, x1: Float, y1: Float, n: Int, seed: Int, tall: Float = .24f) { for (i in 0 until n) { val x = x0 + (x1 - x0) * rnd(seed, i * 3); val y = y0 + (y1 - y0) * rnd(seed, i * 3 + 1); val a = rnd(seed, i * 3 + 2) * PI2; val h = tall * (.55f + .8f * rnd(seed, i + 900)); val w = .34f + .16f * rnd(seed, i + 700); val c = intArrayOf(0x6C9440, 0x7FA64B, 0x5A8538, 0x8DAA55)[mix(seed, i) % 4]; val u = (mix(seed, i) % 40) * 1f; m.style = if (mix(seed, i + 7) % 9 == 0) 20 + mix(seed, i) % 3 * 90 else 255
            for (e in 0..1) { val dx = cos(a + e * 1.45f) * w; val dy = sin(a + e * 1.45f) * w; m.wall(x - dx, y - dy, x + dx, y + dy, 0f, h, c, K.BLADE, u, u + 1f, 0f, 1f) } }; m.style = 255 }
    fun palm(m: SMesh, x: Float, y: Float, h: Float, seed: Int) { var px = x; var py = y; val lean = rnd(seed, 3) * .2f; val a = rnd(seed, 4) * PI2; val st = 7
        for (i in 0 until st) { val nx = x + cos(a) * lean * (i + 1f) * (i + 1) / st; val ny = y + sin(a) * lean * (i + 1f) * (i + 1) / st; m.limb(px, py, h * i / st, nx, ny, h * (i + 1) / st, .17f, .17f, .22f, .22f, 7, if (i % 2 == 0) 0x7A6148 else 0x6A523C, K.WOOD, false); px = nx; py = ny }
        m.ball(px, py, h, .24f, .24f, .22f, 0x6A523C, K.WOOD, 7, 4)
        for (i in 0 until 16) { val b = i * PI2 / 16 + rnd(seed, i) * .3f; val up = .5f + .75f * rnd(seed, i + 50) - (if (i % 3 == 0) .75f else 0f); var qx = px; var qy = py; var qz = h + .1f; var hw = .05f; val ln = 1.5f + .5f * rnd(seed, i + 70); val c = if (i % 3 == 0) 0x8E8A4A else 0x5F8F46
            for (j in 1..4) { val f = j / 4f; val nx = px + cos(b) * ln * f; val ny = py + sin(b) * ln * f; val nz = h + .1f + up * f * 1.2f - f * f * 1.35f; val w = floatArrayOf(.05f, .26f, .3f, .22f, .02f)[j]; val sx = -sin(b); val sy = cos(b)
                for (e in floatArrayOf(-1f, 1f)) m.quad(qx, qy, qz, qx + sx * hw * e, qy + sy * hw * e, qz - hw * .5f, nx + sx * w * e, ny + sy * w * e, nz - w * .5f, nx, ny, nz, c); qx = nx; qy = ny; qz = nz; hw = w } } }
    fun conifer(m: SMesh, x: Float, y: Float, h: Float, seed: Int, slim: Boolean) { m.limb(x, y, 0f, x, y, h * .5f, .12f, .12f, .07f, .07f, 5, 0x5A4636, K.WOOD, false); val r = h * (if (slim) .13f else .24f); val c = if (slim) 0x35563A else 0x3B6440
        m.style = 0; val lv = 9; for (i in 0 until lv) { val f = i / lv.toFloat(); m.leaves(x, y, h * (.17f + .8f * f), r * (1.12f - f) , h * .035f, 20 - i, h * (if (slim) .055f else .07f) * (1.35f - f * .8f), c, seed + i) }; m.style = 255; m.limb(x, y, h * .12f, x, y, h, r * .7f, r * .7f, .02f, .02f, 7, (c shr 1) and 0x7F7F7F, K.FLAT, false) }
    fun bush(m: SMesh, x: Float, y: Float, z: Float, r: Float, seed: Int, c: Int = GREENS[seed % 4]) { m.ball(x, y, z + r * .9f, r * .75f, r * .75f, r * .8f, (c shr 1) and 0x7F7F7F, K.FLAT, 6, 4); m.leaves(x, y, z + r, r * .95f, r, 22, r * .42f, c, seed) }
    /** A few leaves together: grass, a small plant, the skin of a hedge. */
    fun sprig(m: SMesh, x: Float, y: Float, z: Float, r: Float, seed: Int, c: Int = GREENS[seed % 4]) = m.leaves(x, y, z + r * .55f, r * .75f, r * .6f, 7, r * .62f, c, seed)
    fun pot(m: SMesh, x: Float, y: Float, seed: Int) { m.limb(x, y, 0f, x, y, .42f, .17f, .17f, .25f, .25f, 9, 0xA8623F, K.FLAT); bush(m, x, y, .34f, .32f + seed % 3 * .07f, seed) }

    fun dist(x: Float, y: Float, x0: Float, y0: Float, x1: Float, y1: Float): Float { val dx = x1 - x0; val dy = y1 - y0; val l = dx * dx + dy * dy; val t = if (l < 1e-6f) 0f else (((x - x0) * dx + (y - y0) * dy) / l).coerceIn(0f, 1f); return hypot(x - x0 - dx * t, y - y0 - dy * t) }
    fun near(p: FloatArray, x: Float, y: Float): Float { var m = Float.MAX_VALUE; for (i in 0 until p.size / 2 - 1) m = min(m, dist(x, y, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3])); return m }
    fun edge(p: FloatArray, x: Float, y: Float) = min(near(p, x, y), dist(x, y, p[p.size - 2], p[p.size - 1], p[0], p[1]))
    fun turn(from: Float, to: Float): Float { var t = (to - from) % 360f; if (t > 180) t -= 360f; if (t < -180) t += 360f; return t }
    fun close(a: Float, b: Float) = abs(a - b) < .05f
}
