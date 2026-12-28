package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The kinds of surface the street's shader knows (StreetShader): what a triangle is made of. */
internal object K {
    const val FLAT = 0f; const val PLASTER = 1f; const val FACADE = 2f; const val SHOP = 3f; const val SIGN = 4f; const val GLASS = 5f; const val GLOW = 6f; const val POOL = 7f
    const val TINT = 8f; const val TINT2 = 9f; const val ASPHALT = 10f; const val SLAB = 11f; const val COBBLE = 12f; const val GRASS = 13f; const val SEA = 14f; const val LEAF = 15f
    const val PANEL = 16f; const val TILE = 17f; const val WOOD = 18f; /** The bark of a tree. */ const val BARK = 118f; /** Letters sprayed on a wall. */ const val SPRAY = 119f; const val HAIR = 120f; const val SKIN = 121f; /** Woven stuff in its own colour. */ const val CLOTH = 122f; /** Cloth on a line: it moves the more, the farther it hangs under the pegs. */ const val WASH = 127f; /** A beam that sweeps about, and squares of light that change with the music. */ const val SWAY = 141f; const val DISCO = 142f; const val LEATHER = 123f; /** Lace one sees through, and silk with a pattern woven in (its colour is the top's). */ const val LACEWORK = 128f; const val BROCADE = 129f; /** Lips: skin, but moist. */ const val LIP = 116f; /** A scanned thing in its own skin. */ const val SCAN = 124f; /** A product's picture cut out, and a label or a lit menu. */ const val GOODS = 125f; const val PRINT = 126f; const val RUG = 19f; const val PAINT = 20f; const val SHADE = 21f; const val SAND = 22f; const val BOARDS = 23f
    const val WINDOW = 24f; const val RAIL = 25f; const val BRICK = 26f; const val TILES = 27f; const val EARTH = 28f; const val BLADE = 29f; const val PAPER = 30f; const val CANAL = 31f
    /** The land and what shines: ploughed [FIELD], [SOIL], [BEACH], [GRAVEL], paint [MARK]s worn on asphalt, a plane's [TRAIL], [CAR] paint (uTint) with the sky in it, glass with the inside behind it ([GLASS_SEE], drawn after everything else of its model), standing [CROP]. The style byte turns the rows of FIELD and CROP (0 to 254 is half a turn); on SLAB and COBBLE 0 to 4 picks the paving: slabs, interlocking, small squares, long slabs, setts. */
    const val FIELD = 80f; const val SOIL = 81f; const val BEACH = 82f; const val GRAVEL = 83f; const val MARK = 84f; const val TRAIL = 85f; const val CAR = 86f; const val GLASS_SEE = 87f; const val CROP = 88f
    /** The far country, a plot of land with its rows (the style byte says what stands on it), corn and sunflowers standing. */
    const val AFAR = 60f; const val PLOT = 61f; const val CORN = 62f; const val SUNFLOWER = 63f
    // the vehicles' own: glass one sees through, lamps, the inside, plates and signs, tyre marks, dust; PAINT0 is paint that keeps its own colour
    const val PANE = 70f; const val LAMP = 71f; const val TAIL = 72f; const val BLINKL = 73f; const val BLINKR = 74f; const val CABIN = 75f; const val PLATE = 76f; const val BOARD = 77f; const val SKID = 78f; const val PUFF = 79f; const val PAINT0 = 20.4f
    // the walls of old and great buildings: cut stone in courses, stone and brick in turn, smooth marble and stucco, lead in ribs, gilt, pierced stone and iron rails, iron lattice and its bars,
    // leaded windows, lit dials, green copper, carved figures, a flame, the flag, a row of dark windows. The style byte StreetMarks' MarkMaker.LIT floods them with warm light at night
    const val ASHLAR = 91f; const val ALMASIK = 92f; const val MARBLE = 93f; const val LEAD = 94f; const val GILT = 95f; const val LACE = 96f; const val IRON = 97f; const val IRONBAR = 98f; const val LATTICE = 99f; const val DIAL = 100f; const val COPPER = 101f; const val GLYPH = 102f; const val FLAME = 103f; const val FLAG = 104f; const val WINDOWS = 105f
    // a bridge's road (the style is its lanes, tenfold, and a railway in the middle), its painted steel, its towers (lit at night in the colour given) and its ropes (that shine in theirs), a wall of painted boards
    const val DECK = 106f; const val CABLE = 107f; const val TOWER = 108f; const val ROPE = 109f; const val SIDING = 110f; /** Weathered rock, green and wet where the water reaches it. */ const val ROCK = 111f; /** The treads of moving stairs. */ const val STEPS = 112f; /** Lit air: a cone of light under a lamp, a shaft from a window. */ const val BEAM = 113f; /** A flat roof; its sort is told by the style. */ const val ROOF = 114f
}

/** Triangles for the graphics chip: eight words a corner (place, way it faces + part, colour + style, place on the surface, kind of surface). */
internal class SMesh(size: Int = 1 shl 12) {
    var a = IntArray(size); var n = 0
    /** The pictures of the televisions among its things: the lower left corner, the lower right one, from which height to which. */
    var screens: ArrayList<FloatArray>? = null
    /** Where one stands or sits at a machine with games on it. */
    var games: ArrayList<FloatArray>? = null
    /** Set for the largest of all: its corners lie in pieces of [PIECE] numbers, so that no memory is needed for all of it in one, nor twice. */
    var pieces: ArrayList<IntArray?>? = null
    /** Takes over the corners of [o] into the pieces. */
    fun pile(o: SMesh) { val l = pieces ?: ArrayList<IntArray?>().also { pieces = it }; var i = 0; while (i < o.n) { val at = n % PIECE; if (at == 0) l += IntArray(PIECE); val k = min(PIECE - at, o.n - i); System.arraycopy(o.a, i, l.last()!!, at, k); n += k; i += k } }
    val corners: Int get() = n / STRIDE
    /** The same corners again, for whoever lets go of theirs once they are on the graphics chip. */
    fun copy(): SMesh = SMesh(1).also { it.a = a.copyOf(n); it.n = n; it.doll = doll }
    /** The part (limb, wing) and the style byte of what is added next. */
    /** Set for a shop one is in: what stands on its shelves, for the price of what one looks at. */
    var wares: ArrayList<SWare>? = null; /** They are a household's, not for sale. */ var lived = false
    /** Set for a modelled body: hip and what is to the knee, shoulder and what is to the elbow, how far before the middle both are; then the paint for the shader, four numbers a colour. */
    var doll: FloatArray? = null
    var part = 0; var style = 255
    /** Set for a great house's storey, where every corner is there a thousand times over: thin rods get three or four sides, and what lies under a seat or over a cupboard is left out. */
    var lean = false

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

    /** Whether the triangle at corner [i] is one with holes: leaves, tufts, corn, railings, lace, chain and what is cut out of a picture. */
    private fun holed(i: Int): Boolean { val o = i * STRIDE; return when ((Float.fromBits(a[o + 7]) + .5f).toInt()) { 0 -> a[o + 4] ushr 24 == 7; 15, 25, 29, 62, 63, 96, 97, 119, 125 -> true; else -> false } }
    /** Lays the triangles with holes, or all the others, into [o]: what has none can be drawn by a program that never looks for any, and the chip then skips all that is hidden before reckoning its colour. */
    fun sift(o: SMesh, holes: Boolean) { val t = STRIDE * 3; var i = 0; while (i < n) { val from = i; while (i < n && holed(i / STRIDE) == holes) i += t; if (i > from) o.raw(a, from, i - from); while (i < n && holed(i / STRIDE) != holes) i += t } }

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
        if (!lean || z1 < 2.75f) quad(x0, y0, z1, x1, y1, z1, x2, y2, z1, x3, y3, z1, c, k, 0f, 0f, sx, sy); if (z0 > (if (lean) .8f else .04f)) quad(x3, y3, z0, x2, y2, z0, x1, y1, z0, x0, y0, z0, c, k, 0f, 0f, sx, sy)
    }
    /** A round post or limb: [ax]..[bx] are its half widths below and above; its middle may lean. */
    fun limb(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, ax: Float, ay: Float, bx: Float, by: Float, sides0: Int, c: Int, k: Float = 0f, lid0: Boolean = true) { val r = max(ax, bx); val slim = lean && r < .036f; val sides = if (slim) min(sides0, if (r < .0165f) 3 else 4) else sides0; val lid = lid0 && !(slim && r < .02f)
        val st = 2 * PI.toFloat() / sides; val hx = x1 - x0; val hy = y1 - y0; val lie = kotlin.math.sqrt(hx * hx + hy * hy)
        // one that lies has its round side across its own way: wheels, handles, rails
        if (lie > .004f && kotlin.math.abs(z1 - z0) < lie * .35f) { rod(x0, y0, z0, hx / lie, hy / lie, lie, z1 - z0, ax, ay, bx, by, sides, c, k, lid); return }
        for (i in 0 until sides) { val p = i * st; val q = p + st; val cp = cos(p); val sp = sin(p); val cq = cos(q); val sq = sin(q); val h = z1 - z0; val u0 = i.toFloat() / sides; val u1 = u0 + 1f / sides
            v(x0 + cp * ax, y0 + sp * ay, z0, cp, sp, 0f, c, u0, 0f, k); v(x0 + cq * ax, y0 + sq * ay, z0, cq, sq, 0f, c, u1, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, cq, sq, 0f, c, u1, h, k)
            v(x0 + cp * ax, y0 + sp * ay, z0, cp, sp, 0f, c, u0, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, cq, sq, 0f, c, u1, h, k); v(x1 + cp * bx, y1 + sp * by, z1, cp, sp, 0f, c, u0, h, k)
            if (lid) { v(x1, y1, z1, 0f, 0f, 1f, c, 0f, 0f, k); v(x1 + cp * bx, y1 + sp * by, z1, 0f, 0f, 1f, c, 0f, 0f, k); v(x1 + cq * bx, y1 + sq * by, z1, 0f, 0f, 1f, c, 0f, 0f, k) } }
    }
    private fun rod(x: Float, y: Float, z: Float, ux: Float, uy: Float, l: Float, rise: Float, ax: Float, ay: Float, bx: Float, by: Float, sides: Int, c: Int, k: Float, lid: Boolean) { val q = kotlin.math.sqrt(l * l + rise * rise); val th = l / q; val tv = rise / q; val fx = kotlin.math.abs(ux); val fy = kotlin.math.abs(uy); val st = 2 * PI.toFloat() / sides
        val s0 = fx * ay + fy * ax; val u0 = fx * ax + fy * ay; val s1 = fx * by + fy * bx; val u1 = fx * bx + fy * by; val sx = -uy; val sy = ux; val px = -ux * tv; val py = -uy * tv
        fun at(e: Int, a: Float, face: Int, u: Float) { val cp = cos(a); val sp = sin(a); val rs = (if (e == 0) s0 else s1) * cp; val ru = (if (e == 0) u0 else u1) * sp; val vx = x + ux * l * e + sx * rs + px * ru; val vy = y + uy * l * e + sy * rs + py * ru; val vz = z + rise * e + th * ru
            if (face == 0) v(vx, vy, vz, sx * cp + px * sp, sy * cp + py * sp, th * sp, c, u, e * q, k) else v(vx, vy, vz, ux * th * face, uy * th * face, tv * face, c, 0f, 0f, k) }
        for (i in 0 until sides) { val a = i * st; val b = a + st; val g = i.toFloat() / sides; val h = g + 1f / sides; at(0, a, 0, g); at(0, b, 0, h); at(1, b, 0, h); at(0, a, 0, g); at(1, b, 0, h); at(1, a, 0, g)
            if (lid) { v(x + ux * l, y + uy * l, z + rise, ux * th, uy * th, tv, c, 0f, 0f, k); at(1, a, 1, 0f); at(1, b, 1, 0f); v(x, y, z, -ux * th, -uy * th, -tv, c, 0f, 0f, k); at(0, b, -1, 0f); at(0, a, -1, 0f) } } }
    fun post(x: Float, y: Float, r: Float, z0: Float, z1: Float, c: Int, k: Float = 0f, sides: Int = 6) = limb(x, y, z0, x, y, z1, r, r, r, r, sides, c, k)
    /** A ball; [from] 0 whole, .5 the upper half. */
    fun ball(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, c: Int, k: Float = 0f, sides: Int = 8, rings: Int = 5, from: Float = 0f) {
        val pi = PI.toFloat()
        fun p(i: Int, j: Int) { val a = i * 2 * pi / sides; val e = -pi / 2 + pi * (from + (1 - from) * j / rings); val ce = cos(e); val nx = cos(a) * ce; val ny = sin(a) * ce; val nz = sin(e); v(x + nx * rx, y + ny * ry, z + nz * rz, nx, ny, nz, c, i.toFloat() / sides * 6, j.toFloat() / rings * 3, k) }
        for (i in 0 until sides) for (j in 0 until rings) { if (j > 0 || from > 0) { p(i, j); p(i + 1, j); p(i + 1, j + 1) }; if (j < rings - 1) { p(i, j); p(i + 1, j + 1); p(i, j + 1) } }
    }
    /** A rock: no two alike, its faces flat and broken, sunk a little into the ground. */
    fun rock(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, c: Int, s: Int, k: Float = K.ROCK, sides: Int = 7) { val rows = 4; val pt = Array(rows + 1) { j -> Array(sides) { i -> val a = (i + (StreetShapes.mix(s + i, j * 7) % 60 - 30) / 110f + j % 2 * .5f) * 2 * PI.toFloat() / sides; val e = floatArrayOf(-.5f, -.05f, .42f, .72f, .78f)[j]; val f = .80f + StreetShapes.mix(s + j * 13, i) % 100 / 260f; val q = floatArrayOf(.92f, 1f, .88f, .60f, .05f)[j] * f; floatArrayOf(x + cos(a) * q * rx, y + sin(a) * q * ry, z + e * rz * (.82f + StreetShapes.mix(s, i * 3 + j) % 100 / 280f)) } }
        fun face(a: FloatArray, b: FloatArray, d: FloatArray) { val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]; val wx = d[0] - a[0]; val wy = d[1] - a[1]; val wz = d[2] - a[2]; var nx = uy * wz - uz * wy; var ny = uz * wx - ux * wz; var nz = ux * wy - uy * wx; val l = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f); nx /= l; ny /= l; nz /= l
            // softened a little towards the round shape, so an edge is an edge but no crystal
            for (p in arrayOf(a, b, d)) { val ox = (p[0] - x) / rx; val oy = (p[1] - y) / ry; val oz = (p[2] - z) / rz; v(p[0], p[1], p[2], nx * .7f + ox * .3f, ny * .7f + oy * .3f, nz * .7f + oz * .3f, c, p[0] - x, p[2] - z, k) } }
        for (j in 0 until rows) for (i in 0 until sides) { val n = (i + 1) % sides; face(pt[j][i], pt[j][n], pt[j + 1][n]); face(pt[j][i], pt[j + 1][n], pt[j + 1][i]) } }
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
    companion object { const val STRIDE = 8; const val PIECE = 1 shl 18 }
}

/** People, animals, vehicles and trees, all looking to +y with their feet or wheels at 0. */
internal object StreetShapes {
    private const val PI2 = (PI * 2).toFloat()
    fun mix(a: Int, b: Int): Int { var h = a * 73856093 xor b * 19349663; h = h xor (h ushr 13); h *= 1274126177; return (h xor (h ushr 16)) and 0x7fffffff }
    fun rnd(a: Int, b: Int) = mix(a, b) % 10007 / 10007f

    // ------------------------------------------------------------ people

    /** How many different people there are: men 0-2, women 3-6, a child 7. */
    const val PEOPLE = StreetPeople.COUNT
    fun woman(i: Int) = StreetPeople.woman(i)

    /** Legs are parts 1 and 2, arms 3 and 4; the shader swings, bends and seats them. The top takes the first tint, the rest the second. */
    fun person(i: Int, near: Boolean = true): SMesh = StreetPeople.make(i, near)

    // ------------------------------------------------------------ animals

    /** A gull or a pigeon: its wings (parts 5 and 6) beat. */
    fun bird(body: Int, wing: Int, tip: Int, beak: Int): SMesh = SMesh().apply { val belly = StreetWorld.shade(body, 1.12f)
        // the body runs from a full breast to a thin end, the neck into a round head
        limb(0f, -.17f, .115f, 0f, -.02f, .1f, .018f, .014f, .052f, .05f, 10, body, K.FLAT, false); limb(0f, -.02f, .1f, 0f, .09f, .105f, .052f, .05f, .046f, .046f, 10, belly, K.FLAT, false); limb(0f, .09f, .105f, 0f, .165f, .14f, .046f, .046f, .03f, .031f, 10, body, K.FLAT, false)
        ball(0f, .175f, .145f, .032f, .038f, .032f, body, K.FLAT, 10, 7); limb(0f, .2f, .14f, 0f, .25f, .127f, .011f, .012f, .003f, .003f, 6, beak, K.FLAT, false); for (e in intArrayOf(-1, 1)) ball(e * .026f, .19f, .152f, .005f, .006f, .006f, 0x14110F, K.FLAT, 5, 4)
        // the tail: feathers spread like a fan
        for (i in -2..2) { val a = i * .17f; quad(sin(a) * .02f - .012f, -.14f, .117f, sin(a) * .02f + .012f, -.14f, .117f, sin(a) * .16f + .02f, -.14f - cos(a) * .13f, .112f - abs(i) * .003f, sin(a) * .16f - .02f, -.14f - cos(a) * .13f, .112f - abs(i) * .003f, if (i == 0) wing else StreetWorld.shade(wing, .93f)) }
        // a wing bows up to its elbow and bends back to its tip; the long feathers end one by one
        for (s in intArrayOf(-1, 1)) { part = if (s < 0) 5 else 6; val f = arrayOf(floatArrayOf(.03f, .075f, -.075f, .125f), floatArrayOf(.12f, .105f, -.075f, .142f), floatArrayOf(.22f, .115f, -.06f, .15f), floatArrayOf(.32f, .085f, -.055f, .144f))
            for (i in 0..2) { val a = f[i]; val b = f[i + 1]; for ((g0, g1, c) in listOf(Triple(0f, .4f, belly), Triple(.4f, 1f, wing))) { fun y(q: FloatArray, g: Float): Float { return q[1] + (q[2] - q[1]) * g }; fun z(q: FloatArray, g: Float): Float { return q[3] - g * g * .014f }; quad(s * a[0], y(a, g0), z(a, g0), s * b[0], y(b, g0), z(b, g0), s * b[0], y(b, g1), z(b, g1), s * a[0], y(a, g1), z(a, g1), c) } }
            for (i in 0..4) { val x0 = .3f + i * .005f; val y0 = .08f - i * .03f; val x1 = .53f - i * .035f; val y1 = -.02f - i * .035f; quad(s * x0, y0, .144f, s * x1, y1 + .012f, .118f + i * .003f, s * (x1 - .006f), y1 - .014f, .118f + i * .003f, s * (x0 - .01f), y0 - .034f, .143f, if (i < 3) tip else wing) } }
        part = 0; for (s in intArrayOf(-1, 1)) { limb(s * .018f, .005f, 0f, s * .018f, 0f, .06f, .004f, .004f, .006f, .006f, 5, beak, K.FLAT, false); quad(s * .018f - .012f, .03f, .003f, s * .018f + .012f, .03f, .003f, s * .018f + .004f, -.01f, .003f, s * .018f - .004f, -.01f, .003f, beak) }
    }
    /** A cat or a dog: legs are parts 7 and 8. */
    fun pet(dog: Boolean, c: Int, c2: Int, striped: Boolean = false): SMesh = SMesh().apply { style = 0; val s = if (dog) 1.75f else 1f; val h = .17f * s; val dark = StreetWorld.shade(c, .62f)
        ball(0f, .06f * s, h + .052f * s, .058f * s, .115f * s, .068f * s, c, K.HAIR, 10, 7); ball(0f, -.075f * s, h + .055f * s, .062f * s, .115f * s, .070f * s, c, K.HAIR, 10, 7); ball(0f, .135f * s, h + .050f * s, .046f * s, .055f * s, .060f * s, c2, K.HAIR, 8, 5); limb(0f, .13f * s, h + .07f * s, 0f, .215f * s, h + .135f * s, .046f * s, .044f * s, .036f * s, .034f * s, 9, c, K.HAIR, false); ball(0f, .235f * s, h + .150f * s, .048f * s, .052f * s, .046f * s, c, K.HAIR, 10, 7); ball(0f, (if (dog) .305f else .274f) * s, h + .134f * s, (if (dog) .023f else .024f) * s, (if (dog) .050f else .026f) * s, .020f * s, c2, K.HAIR, 8, 5); ball(0f, (if (dog) .352f else .299f) * s, h + .140f * s, .008f * s, .006f * s, .006f * s, if (dog) 0x17120F else 0xC97A78, K.FLAT, 5, 3)
        if (striped) for (i in 0 until 5) limb(-.050f, -.15f + i * .055f, h + .085f, .050f, -.15f + i * .055f, h + .085f, .010f, .012f, .010f, .012f, 4, dark, K.HAIR, false)
        for (e in intArrayOf(-1, 1)) { if (dog) limb(e * .036f * s, .222f * s, h + .180f * s, e * .060f * s, .232f * s, h + .120f * s, .020f * s, .012f * s, .012f * s, .006f * s, 6, dark, K.HAIR) else limb(e * .026f, .228f, h + .180f, e * .036f, .222f, h + .236f, .018f, .010f, .002f, .002f, 5, c, K.HAIR, false); ball(e * .020f * s, .277f * s, h + .162f * s, .0085f * s, .0055f * s, .0085f * s, if (dog) 0x3A2414 else 0x9DB04A, K.FLAT, 7, 4); ball(e * .0205f * s, .2815f * s, h + .162f * s, .003f * s, .003f * s, .0075f * s, 0x0A0908, K.FLAT, 5, 3)
            for (f in intArrayOf(-1, 1)) { part = if (e * f > 0) 7 else 8; val y = f * .115f * s; limb(e * .034f * s, y - f * .004f, .085f * s, e * .034f * s, y - (if (f < 0) .012f * s else 0f), h + .06f * s, .014f * s, .015f * s, .024f * s, (if (f < 0) .040f else .028f) * s, 8, if (f > 0 && !dog) c2 else c, K.HAIR, false); limb(e * .034f * s, y + .004f, .012f * s, e * .034f * s, y - f * .004f, .088f * s, .012f * s, .013f * s, .014f * s, .015f * s, 7, c2, K.HAIR, false); ball(e * .034f * s, y + .012f * s, .013f * s, .016f * s, .024f * s, .013f * s, c2, K.HAIR, 7, 4) }; part = 0 }
        var py = -.18f * s; var pz = h + .085f * s; for (i in 1..5) { val t = i / 5f; val y = -.18f * s - .13f * s * t; val z = h + .085f * s + (if (dog) .13f else .20f) * s * t * t; limb(0f, py, pz, 0f, y, z, (.018f - .002f * i) * s, (.018f - .002f * i) * s, (.016f - .002f * i) * s, (.016f - .002f * i) * s, 6, if (striped && i % 2 == 0) dark else c, K.HAIR, false); py = y; pz = z }; ball(0f, py, pz, .007f * s, .007f * s, .010f * s, if (striped) dark else c, K.HAIR, 6, 4)
    }
    /** A cat that sits and looks about, its tail round its feet. */
    fun sitting(c: Int, c2: Int, striped: Boolean): SMesh = SMesh().apply { style = 0; val dark = StreetWorld.shade(c, .62f)
        ball(0f, -.045f, .085f, .076f, .090f, .088f, c, K.HAIR, 11, 7); limb(0f, -.02f, .10f, 0f, .045f, .235f, .068f, .074f, .040f, .040f, 11, c, K.HAIR, false); ball(0f, .045f, .165f, .038f, .035f, .068f, c2, K.HAIR, 8, 6); ball(0f, .060f, .285f, .049f, .050f, .046f, c, K.HAIR, 10, 7); ball(0f, .100f, .270f, .024f, .024f, .019f, c2, K.HAIR, 8, 5); ball(0f, .123f, .275f, .007f, .005f, .005f, 0xC97A78, K.FLAT, 5, 3)
        for (e in intArrayOf(-1, 1)) { limb(e * .026f, .052f, .315f, e * .037f, .046f, .370f, .018f, .010f, .002f, .002f, 5, c, K.HAIR, false); ball(e * .020f, .102f, .297f, .0085f, .0055f, .0085f, 0xC2A93A, K.FLAT, 7, 4); ball(e * .0205f, .1065f, .297f, .003f, .003f, .0075f, 0x0A0908, K.FLAT, 5, 3); limb(e * .026f, .068f, .012f, e * .030f, .044f, .165f, .014f, .015f, .022f, .024f, 8, c, K.HAIR, false); ball(e * .026f, .080f, .013f, .017f, .026f, .013f, c2, K.HAIR, 7, 4); ball(e * .058f, .010f, .045f, .030f, .062f, .045f, c, K.HAIR, 8, 5) }
        if (striped) for (i in 0 until 4) limb(-.060f + i * .006f, -.085f + i * .022f, .13f + i * .035f, .060f - i * .006f, -.085f + i * .022f, .13f + i * .035f, .009f, .016f, .009f, .016f, 4, dark, K.HAIR, false)
        var px = 0f; var py = -.125f; for (i in 1..8) { val a = -PI.toFloat() / 2 + i * .30f; val x = cos(a) * .105f; val y = sin(a) * .125f; limb(px, py, .018f, x, y, .018f, .016f, .016f, .015f, .015f, 6, if (striped && i % 2 == 0) dark else c, K.HAIR, false); ball(x, y, .018f, .016f, .016f, .016f, if (i == 8) c2 else c, K.HAIR, 5, 3); px = x; py = y }
    }

    // ------------------------------------------------------------ vehicles

    const val SEDAN = 0; const val HATCH = 1; const val SUV = 2; const val VAN = 3; const val OLD = 4; const val TAXI = 5; const val BUS = 6; const val TRUCK = 7; const val SCOOTER = 8; const val BIKE = 9
    const val ESTATE = 10; const val MINIBUS = 11; const val PICKUP = 12; const val TRACTOR = 13; const val MOTO = 14; const val RIDES = 15
    /** Half the length and half the width of each, for what it may not run through. */
    val HALF = arrayOf(2.25f to .9f, 2.0f to .87f, 2.28f to .95f, 2.2f to .91f, 2.1f to .82f, 2.25f to .9f, 5.8f to 1.27f, 3.4f to 1.1f, .95f to .35f, .9f to .3f, 2.32f to .9f, 2.95f to 1.0f, 2.55f to .94f, 1.75f to .95f, 1.05f to .36f)

    val PAINTS = intArrayOf(0xE6E6E2, 0xE6E6E2, 0xCBCED0, 0x1E2024, 0x8E959C, 0x5C636B, 0xA52A2A, 0x274C86, 0x6B6257, 0x24405A, 0xC9BFA9, 0x3F5B45)
    fun paint(t: Int, s: Int) = when (t) { TAXI -> 0xFFC81E; BUS -> intArrayOf(0xE8E9E6, 0x3E9A5C, 0xE8E9E6)[s % 3]; TRUCK -> intArrayOf(0xE6E6E2, 0xC23A2A, 0x2F5D9E)[s % 3]; VAN -> intArrayOf(0xE6E6E2, 0xE6E6E2, 0x9AA0A6, 0x2B4A78)[s % 4]; MINIBUS -> intArrayOf(0xE6E6E2, 0xE6E6E2, 0x2F6EA5, 0xE8C23A)[s % 4]; TRACTOR -> intArrayOf(0xB8322A, 0x2F7D3A, 0x2B5E9E)[s % 3]; MOTO, SCOOTER -> intArrayOf(0xB8262A, 0x1E2024, 0x274C86, 0xE8E6E0, 0xD9822B)[s % 5]; PICKUP -> intArrayOf(0xE6E6E2, 0x5C636B, 0x1E2024, 0x7A2A24, 0x3F5B45)[s % 5]; OLD -> intArrayOf(0x4A4438, 0xE8E4D8, 0x8E2A24, 0x3B5268)[s % 4]; else -> PAINTS[s % PAINTS.size] }

    // ------------------------------------------------------------ plants

    /** Cards of leaves round a middle: each faces out, so the crown is lit like a ball. */
    fun SMesh.leaves(x: Float, y: Float, z: Float, rx: Float, rz: Float, cards: Int, size: Float, c: Int, seed: Int) {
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
        m.limb(x, y, 0f, x + lx, y + ly, t, .15f, .15f, .1f, .1f, if (near) 7 else 5, 0x5C4836, K.BARK, false)
        for (i in 0 until if (near) 4 else 2) { val a = i * 1.7f + seed % 6; m.limb(x + lx, y + ly, t - .05f, x + lx + cos(a) * r * .55f, y + ly + sin(a) * r * .55f, t + r * .9f, .08f, .08f, .03f, .03f, 5, 0x5C4836, K.BARK, false) }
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
        for (i in 0 until st) { val nx = x + cos(a) * lean * (i + 1f) * (i + 1) / st; val ny = y + sin(a) * lean * (i + 1f) * (i + 1) / st; m.limb(px, py, h * i / st, nx, ny, h * (i + 1) / st, .21f - i * .010f, .21f - i * .010f, .205f - i * .010f, .205f - i * .010f, 9, 0x84705A, K.BARK, false); px = nx; py = ny }
        m.ball(px, py, h, .22f, .22f, .26f, 0x6A523C, K.BARK, 8, 5)
        for (i in 0 until 16) { val b = i * PI2 / 16 + rnd(seed, i) * .3f; val up = .5f + .75f * rnd(seed, i + 50) - (if (i % 3 == 0) .75f else 0f); var qx = px; var qy = py; var qz = h + .1f; var hw = .05f; val ln = 1.5f + .5f * rnd(seed, i + 70); val c = if (i % 3 == 0) 0x8E8A4A else 0x5F8F46
            for (j in 1..4) { val f = j / 4f; val nx = px + cos(b) * ln * f; val ny = py + sin(b) * ln * f; val nz = h + .1f + up * f * 1.2f - f * f * 1.35f; val w = floatArrayOf(.05f, .26f, .3f, .22f, .02f)[j]; val sx = -sin(b); val sy = cos(b)
                for (e in floatArrayOf(-1f, 1f)) m.quad(qx, qy, qz, qx + sx * hw * e, qy + sy * hw * e, qz - hw * .5f, nx + sx * w * e, ny + sy * w * e, nz - w * .5f, nx, ny, nz, c); qx = nx; qy = ny; qz = nz; hw = w } } }
    /** A cypress ([slim]): one spindle of dense leaf. A pine or fir: boughs in whorls that hang down at their tips, shorter and shorter to the top. */
    fun conifer(m: SMesh, x: Float, y: Float, h: Float, seed: Int, slim: Boolean) { m.limb(x, y, 0f, x, y, h * .9f, .15f, .15f, .02f, .02f, 7, 0x5A4636, K.BARK, false); m.style = 0
        if (slim) { val c = 0x3A5C3C; val r = h * .115f; m.style = 7; m.ball(x, y, h * .5f, r * .6f, r * .6f, h * .36f, (c shr 1) and 0x7F7F7F, K.FLAT, 9, 9); m.style = 0; for (i in 0 until 3) { val a = i * 2.1f + seed; m.leaves(x + cos(a) * r * .2f, y + sin(a) * r * .2f, h * (.5f + i * .03f), r * .92f, h * (.45f - i * .03f), 120, h * .036f, if (i == 1) StreetWorld.shade(c, 1.14f) else c, seed + i) } }
        else { val c = 0x4C7440; val r = h * .27f; val lv = 13; m.style = 7; m.limb(x, y, h * .17f, x, y, h * .97f, r * .36f, r * .36f, .02f, .02f, 8, (c shr 1) and 0x7F7F7F, K.FLAT, false); m.style = 0
            for (i in 0 until lv) { val f = i / (lv - 1f); val z = h * (.17f + .78f * f); val n = 9 - i / 3; for (j in 0 until n) { val a = (j + rnd(seed + i, j) * .5f) * PI2 / n + i * 1.3f; val l = r * (1.06f - f) * (.82f + .36f * rnd(seed + i, j + 20)) + .12f; val dx = cos(a); val dy = sin(a); val w = l * .36f + .1f; val col = StreetWorld.shade(c, .8f + .4f * rnd(seed + i, j + 40)); var q0 = l * .12f; var z0 = z + l * .1f; var w0 = w * .7f
                for (k in 1..2) { val t = k / 2f; val q1 = l * (.12f + .88f * t); val z1 = z + l * (.1f + .06f * t - .5f * t * t); val w1 = w * (if (k == 1) 1f else .3f); val u = (mix(seed + i, j) % 32) * 4f + (k - 1) * 3.2f
                    // two halves that fall away from the twig, and one card on edge below it
                    for (e in floatArrayOf(-1f, 1f)) { fun p(q: Float, o: Float, zz: Float, uu: Float, vv: Float) = m.v(x + dx * q - dy * o * e, y + dy * q + dx * o * e, zz, dx * .45f - dy * .35f * e, dy * .45f + dx * .35f * e, .8f, col, uu, vv, K.LEAF)
                        p(q0, 0f, z0, u, 3f); p(q1, 0f, z1, u + 3.2f, 3f); p(q1, w1, z1 - w1 * .45f, u + 3.2f, 6f); p(q0, 0f, z0, u, 3f); p(q1, w1, z1 - w1 * .45f, u + 3.2f, 6f); p(q0, w0, z0 - w0 * .45f, u, 6f) }
                    fun s(q: Float, zz: Float, uu: Float, vv: Float) = m.v(x + dx * q, y + dy * q, zz, -dy * .7f + dx * .3f, dx * .7f + dy * .3f, .3f, StreetWorld.shade(col, .85f), uu, vv, K.LEAF)
                    s(q0, z0 + .04f, u, 0f); s(q1, z1 + .04f, u + 3.2f, 0f); s(q1, z1 - w1 * .7f, u + 3.2f, 3f); s(q0, z0 + .04f, u, 0f); s(q1, z1 - w1 * .7f, u + 3.2f, 3f); s(q0, z0 - w0 * .7f, u, 3f); q0 = q1; z0 = z1; w0 = w1 } } }
            m.leaves(x, y, h * .97f, h * .02f, h * .045f, 12, h * .022f, c, seed) }; m.style = 255 }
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
