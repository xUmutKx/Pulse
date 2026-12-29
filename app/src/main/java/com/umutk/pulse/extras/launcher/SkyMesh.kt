package com.umutk.pulse.extras.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The bodies of the space scene as real meshes (the station with its truss, eight wings, radiators and modules; the five satellites), and the programs that draw
 * them, the Earth and the weather. Nothing here knows of Android, so it can be tried on a computer.
 */

/** Triangles: place, normal, a place on the surface, colour and what it is made of (0 painted metal, 1 solar cells, 2 light, 3 foil). */
internal class SkyBody {
    private var a = FloatArray(4096); var size = 0; private set
    val corners get() = size / FLOATS
    fun data(): FloatArray = a.copyOf(size)
    private fun put(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float, c: Int, k: Float) {
        if (size + FLOATS > a.size) a = a.copyOf(a.size * 2)
        a[size++] = x; a[size++] = y; a[size++] = z; a[size++] = nx; a[size++] = ny; a[size++] = nz; a[size++] = u; a[size++] = v
        a[size++] = (c shr 16 and 255) / 255f; a[size++] = (c shr 8 and 255) / 255f; a[size++] = (c and 255) / 255f; a[size++] = k
    }
    /** A plate from its middle and two half sides, seen from both faces; [u], [v]: how many cells it has each way. */
    fun plate(c: FloatArray, p: FloatArray, q: FloatArray, colour: Int, kind: Float, u: Float = 1f, v: Float = 1f) {
        val n = cross(p, q)
        fun at(s: Float, t: Float) = put(c[0] + p[0] * s + q[0] * t, c[1] + p[1] * s + q[1] * t, c[2] + p[2] * s + q[2] * t, n[0], n[1], n[2], (s + 1) / 2 * u, (t + 1) / 2 * v, colour, kind)
        at(-1f, -1f); at(1f, -1f); at(1f, 1f); at(-1f, -1f); at(1f, 1f); at(-1f, 1f)
    }
    fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, colour: Int, kind: Float = 0f) {
        for (s in floatArrayOf(-1f, 1f)) {
            plate(floatArrayOf(x + w * s, y, z), floatArrayOf(0f, h * s, 0f), floatArrayOf(0f, 0f, d), colour, kind, h / 3, d / 3)
            plate(floatArrayOf(x, y + h * s, z), floatArrayOf(0f, 0f, d * s), floatArrayOf(w, 0f, 0f), colour, kind, d / 3, w / 3)
            plate(floatArrayOf(x, y, z + d * s), floatArrayOf(w * s, 0f, 0f), floatArrayOf(0f, h, 0f), colour, kind, w / 3, h / 3)
        }
    }
    /** A body of revolution from [a] to [b]: [prof] gives, along the way (0..1), its radius. */
    fun lathe(a: FloatArray, b: FloatArray, prof: List<Pair<Float, Float>>, colour: Int, sides: Int = 14, kind: Float = 0f) {
        val d = floatArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2]); val l = len(d); val w = floatArrayOf(d[0] / l, d[1] / l, d[2] / l)
        val u = cross(w, if (abs(w[2]) < .9f) floatArrayOf(0f, 0f, 1f) else floatArrayOf(1f, 0f, 0f)); val v = cross(w, u)
        for (i in 0 until prof.size - 1) { val (t0, r0) = prof[i]; val (t1, r1) = prof[i + 1]; val run = (t1 - t0) * l; val rise = r0 - r1; val q = sqrt(run * run + rise * rise).coerceAtLeast(1e-4f); val out = run / q; val along = rise / q
            for (j in 0 until sides) { val p0 = 2 * PI.toFloat() * j / sides; val p1 = 2 * PI.toFloat() * (j + 1) / sides
                fun at(p: Float, t: Float, r: Float) { val c = cos(p); val s = sin(p); val ox = u[0] * c + v[0] * s; val oy = u[1] * c + v[1] * s; val oz = u[2] * c + v[2] * s
                    put(a[0] + d[0] * t + ox * r, a[1] + d[1] * t + oy * r, a[2] + d[2] * t + oz * r, ox * out + w[0] * along, oy * out + w[1] * along, oz * out + w[2] * along, p / 6.2832f * 6f, t * l / 6f, colour, kind) }
                at(p0, t0, r0); at(p1, t0, r0); at(p1, t1, r1); at(p0, t0, r0); at(p1, t1, r1); at(p0, t1, r1) } }
    }
    fun can(a: FloatArray, b: FloatArray, r: Float, colour: Int, r2: Float = r, cone: Float = .55f, kind: Float = 0f) = lathe(a, b, listOf(0f to 0f, 0f to r * cone, .1f to r, .9f to r2, 1f to r2 * cone, 1f to 0f), colour, kind = kind)
    fun rod(a: FloatArray, b: FloatArray, r: Float, colour: Int) = lathe(a, b, listOf(0f to r, 1f to r), colour, 5)
    fun ball(x: Float, y: Float, z: Float, r: Float, colour: Int, kind: Float = 0f) = lathe(floatArrayOf(x, y - r, z), floatArrayOf(x, y + r, z), List(9) { val t = it / 8f; val q = (t * 2 - 1).coerceIn(-1f, 1f); t to r * sqrt(1f - q * q) }, colour, 16, kind)
    /** A dish that opens towards +y from its foot. */
    fun dish(x: Float, y: Float, z: Float, r: Float, deep: Float, colour: Int) = lathe(floatArrayOf(x, y, z), floatArrayOf(x, y + deep, z), List(6) { val t = it / 5f; t to r * sqrt(t) }, colour, 18)

    /** An egg with a half axis each way; [low] makes it broader below. */
    fun egg(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, c: Int, k: Float = 0f, low: Float = 0f, n: Int = 24, m: Int = 16) {
        fun at(i: Int, j: Int) { val u = i * 6.2832f / n; val v = j * 3.14159f / m; val y = -cos(v); val wide = sin(v) * (1f + low * y); val nx = cos(u) * sin(v) / rx; val ny = y / ry; val nz = sin(u) * sin(v) / rz; val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            put(cx + cos(u) * wide * rx, cy + y * ry, cz + sin(u) * wide * rz, nx / l, ny / l, nz / l, .5f, .5f, c, k) }
        for (i in 0 until n) for (j in 0 until m) { at(i, j); at(i + 1, j); at(i + 1, j + 1); at(i, j); at(i + 1, j + 1); at(i, j + 1) }
    }
    /** A tube that bends through [p], [r] thick at each point: horns, arms, tails. */
    fun tube(p: List<FloatArray>, r: FloatArray, c: Int, k: Float = 0f, sides: Int = 12, c2: Int = c) {
        // rounder: points between the given ones, on a smooth curve
        val pts = ArrayList<FloatArray>(); val rad = ArrayList<Float>(); val cut = 5
        for (i in 0 until p.size - 1) { val a = p[maxOf(0, i - 1)]; val b = p[i]; val d = p[i + 1]; val e = p[minOf(p.size - 1, i + 2)]
            for (q in 0 until cut) { val t = q / cut.toFloat(); val t2 = t * t; val t3 = t2 * t; pts += FloatArray(3) { .5f * (2 * b[it] + (d[it] - a[it]) * t + (2 * a[it] - 5 * b[it] + 4 * d[it] - e[it]) * t2 + (3 * b[it] - a[it] - 3 * d[it] + e[it]) * t3) }; rad += r[i] + (r[i + 1] - r[i]) * t } }
        pts += p.last(); rad += r.last(); val n = pts.size; var u = floatArrayOf(0f, 0f, 1f); val us = ArrayList<FloatArray>(); val vs = ArrayList<FloatArray>()
        for (i in 0 until n) { val a = pts[maxOf(0, i - 1)]; val b = pts[minOf(n - 1, i + 1)]; val w = floatArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2]); if (i == 0 && abs(w[2]) > .9f * len(w)) u = floatArrayOf(1f, 0f, 0f); val v = cross(w, u); u = cross(v, w); us += u; vs += v }
        fun mix(t: Float): Int { fun ch(s: Int): Int { val q = (c shr s and 255) + ((c2 shr s and 255) - (c shr s and 255)) * t; return q.toInt() shl s }; return ch(16) or ch(8) or ch(0) }
        for (i in 0 until n - 1) for (j in 0 until sides) {
            fun at(q: Int, g: Int) { val a = g * 6.2832f / sides; val x = cos(a); val y = sin(a); val nx = us[q][0] * x + vs[q][0] * y; val ny = us[q][1] * x + vs[q][1] * y; val nz = us[q][2] * x + vs[q][2] * y; put(pts[q][0] + nx * rad[q], pts[q][1] + ny * rad[q], pts[q][2] + nz * rad[q], nx, ny, nz, .5f, .5f, mix(q / (n - 1f)), k) }
            at(i, j); at(i + 1, j); at(i + 1, j + 1); at(i, j); at(i + 1, j + 1); at(i, j + 1) }
    }

    companion object {
        const val FLOATS = 12
        const val TRUSS = 5.5f
        fun p(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
        fun len(a: FloatArray) = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]).coerceAtLeast(1e-5f)
        fun cross(a: FloatArray, b: FloatArray): FloatArray { val c = floatArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]); val l = len(c); return floatArrayOf(c[0] / l, c[1] / l, c[2] / l) }
        private const val WHITE = 0xE9EBEE; private const val CREAM = 0xD9D1BF; private const val SILVER = 0xBFC5CE; private const val GREY = 0x858C98; private const val GOLD = 0xC99A45; private const val CELL = 0x7A4A22; private const val BLUE = 0x1B3F86; private const val DARK = 0x262B35

        /** The International Space Station, its truss some 200 long, along x; it flies towards +y, the Earth is at -z. [wings]: only its eight wings, about the truss's own axis (at z [TRUSS]), which turn after the sun. */
        fun station(wings: Boolean) = SkyBody().apply {
            val tz = 5.5f; val h = 2.8f
            if (wings) {
                for (x in floatArrayOf(-92f, -64f, 64f, 92f)) for (s in floatArrayOf(-1f, 1f)) {
                    rod(p(x, 3f * s, 0f), p(x, 77f * s, 0f), .7f, WHITE); box(x, 5.5f * s, 0f, 5f, 1.3f, 1.4f, WHITE); box(x, 76.5f * s, 0f, 11.6f, .7f, .8f, WHITE)
                    for (q in floatArrayOf(-1f, 1f)) plate(p(x + 6.1f * q, 41f * s, 0f), p(5.3f, 0f, 1.2f), p(0f, 34.5f, 0f), CELL, 1f, 4f, 26f) }
                return@apply
            }
            // the truss: four rails and their lattice, white boxes between
            for (y in floatArrayOf(-h, h)) for (z in floatArrayOf(-h, h)) rod(p(-98f, y, tz + z), p(98f, y, tz + z), .5f, WHITE)
            for (i in -14..13) { val x = i * 7f; val s = if (i % 2 == 0) 1f else -1f
                rod(p(x, -h, tz + h), p(x, h, tz + h), .32f, SILVER); rod(p(x, -h, tz - h), p(x, h, tz - h), .32f, SILVER); rod(p(x, -h, tz - h), p(x, -h, tz + h), .32f, SILVER); rod(p(x, h, tz - h), p(x, h, tz + h), .32f, SILVER)
                rod(p(x, -h * s, tz + h), p(x + 7f, h * s, tz + h), .28f, GREY); rod(p(x, h * s, tz - h), p(x + 7f, -h * s, tz - h), .28f, GREY); rod(p(x, h, tz - h * s), p(x + 7f, h, tz + h * s), .28f, GREY) }
            for (i in -5..5) { val x = i * 9f; box(x, 0f, tz, 2.6f, 1.9f, 1.9f, if (i % 3 == 0) GOLD else WHITE, if (i % 3 == 0) 3f else 0f) }
            for (x in floatArrayOf(-78f, 78f)) lathe(p(x - 2.5f, 0f, tz), p(x + 2.5f, 0f, tz), listOf(0f to 0f, 0f to 5f, 1f to 5f, 1f to 0f), SILVER)
            // the radiators
            for (s in floatArrayOf(-1f, 1f)) { rod(p(s * 24f, 0f, tz), p(s * 24f, -6f, tz - 3f), 1f, SILVER); for (j in -1..1) plate(p(s * 24f + j * 7.2f, -21f, tz - 8f), p(3.4f, 0f, 0f), p(0f, 16f, 6f), WHITE, 0f, 1f, 8f); plate(p(s * 78f, 0f, tz - 13f), p(4f, 0f, 0f), p(0f, 2.4f, 11f), WHITE, 0f, 1f, 6f) }
            // the modules, aft to ahead
            val m = -4.5f
            can(p(0f, -62f, m), p(0f, -40f, m), 5.2f, CREAM, 6.6f); can(p(0f, -40f, m), p(0f, -14f, m), 6.4f, CREAM); can(p(0f, -14f, m), p(0f, 2f, m), 7f, SILVER); can(p(0f, 2f, m), p(0f, 25f, m), 7.2f, WHITE); can(p(0f, 25f, m), p(0f, 40f, m), 7f, SILVER)
            can(p(5f, 33f, m), p(27f, 33f, m), 6.8f, WHITE); can(p(-5f, 33f, m), p(-37f, 33f, m), 7f, WHITE); can(p(-25f, 33f, m + 6f), p(-25f, 33f, m + 17f), 5.4f, WHITE); can(p(5f, -6f, m), p(20f, -6f, m), 5.4f, SILVER); can(p(-5f, -6f, m), p(-22f, -6f, m), 6.2f, SILVER)
            can(p(-15f, -6f, m - 5f), p(-15f, -6f, m - 11f), 4.2f, 0x9FAABB, 3f); can(p(0f, -28f, m - 5f), p(0f, -28f, m - 22f), 4.6f, 0xBDB6A6, 4f); can(p(0f, -51f, m - 5f), p(0f, -51f, m - 26f), 5.8f, WHITE); can(p(0f, 40f, m), p(0f, 54f, m), 5.6f, 0xF2F4F6, 3.4f)
            for ((y, r) in listOf(-40f to 7.4f, -14f to 7.4f, 2f to 7.7f, 25f to 7.7f)) lathe(p(0f, y - .9f, m), p(0f, y + .9f, m), listOf(0f to r - 1.5f, 0f to r * .97f, 1f to r * .97f, 1f to r - 1.5f), GREY)
            box(-44f, 33f, m - 1f, 6f, 6f, .8f, SILVER); for (i in 0..3) box(-47f + i * 2.4f, 36f - i % 2 * 6f, m + .8f, 1f, 1f, 1.2f, GOLD, 3f)
            // small wings of the Russian ships
            for ((y, z, w) in listOf(Triple(-54f, m, 14f), Triple(-28f, m - 16f, 8f), Triple(-51f, m - 18f, 13f))) for (s in floatArrayOf(-1f, 1f)) { rod(p(0f, y, z), p(s * 8f, y, z), .5f, SILVER); plate(p(s * (7f + w), y, z), p(w, 0f, 0f), p(0f, 2.8f, 1f), BLUE, 1f, 9f, 2f) }
            // the arm, the dish, the aerials
            val j = listOf(p(5f, 14f, m + 7f), p(17f, 20f, m + 25f), p(30f, 38f, m + 17f), p(31f, 44f, m + 11f)); for (i in 0..2) rod(j[i], j[i + 1], .95f, 0xF1F2F4); j.forEach { ball(it[0], it[1], it[2], 1.5f, SILVER) }
            rod(p(-8f, 1f, tz + 2f), p(-10f, 3f, tz + 10f), .4f, SILVER); lathe(p(-10f, 3f, tz + 10f), p(-11f, 4f, tz + 13f), List(5) { val t = it / 4f; t to 4.6f * sqrt(t) }, WHITE); rod(p(12f, 0f, tz + 2f), p(12f, 0f, tz + 14f), .25f, SILVER)
            // windows and lamps
            for (i in 0..5) ball(-15f + cos(i * 1.047f) * 2.6f, -6f + sin(i * 1.047f) * 2.6f, m - 10.6f, .7f, 0xFFD890, 2f)
            ball(-99f, 0f, tz, 1.1f, 0xFF4A3D, 2f); ball(99f, 0f, tz, 1.1f, 0x46E68A, 2f); ball(0f, -63f, m, .9f, 0xFFFFFF, 2f)
        }

        /** Satellite [role] 0..4, about 100 wide, along x; the Earth is at +y. */
        fun satellite(role: Int) = SkyBody().apply {
            fun wings(x0: Float, w: Float, hh: Float, colour: Int, n: Int, u: Float, v: Float) { for (s in floatArrayOf(-1f, 1f)) { rod(p(0f, 0f, 0f), p(s * x0, 0f, 0f), .9f, SILVER); for (i in 0 until n) { val c = x0 + (i + .5f) * w / n; plate(p(s * c, 0f, 0f), p(w / n / 2 - .6f, 0f, 0f), p(0f, hh * .94f, hh * .34f), colour, 1f, u, v); rod(p(s * (c - w / n / 2 + .5f), -hh * .94f, -hh * .34f), p(s * (c - w / n / 2 + .5f), hh * .94f, hh * .34f), .35f, WHITE) } } }
            when (role) {
                // the scanner: foil round a six-sided body, a head with lenses under it
                0 -> { lathe(p(0f, -12f, 0f), p(0f, 10f, 0f), listOf(0f to 0f, 0f to 9f, .12f to 11f, .88f to 11f, 1f to 9f, 1f to 0f), GOLD, 6, 3f); wings(15f, 36f, 11f, BLUE, 3, 3f, 5f); box(0f, 13.5f, 0f, 6f, 3.5f, 5f, DARK); for (s in floatArrayOf(-3f, 3f)) { can(p(s, 16f, 0f), p(s, 21f, 0f), 2.2f, GREY, 2.6f, 1f); ball(s, 21f, 0f, 1.6f, 0x4AA8FF, 2f) }; rod(p(-4f, -12f, 0f), p(-9f, -24f, 3f), .35f, SILVER); rod(p(4f, -12f, 0f), p(9f, -24f, 3f), .35f, SILVER) }
                // the store: a drum of rings
                1 -> { for (i in 0..4) lathe(p(0f, -15f + i * 6.2f, 0f), p(0f, -9.6f + i * 6.2f, 0f), listOf(0f to 0f, 0f to 10f, .15f to 11f, .85f to 11f, 1f to 10f, 1f to 0f), if (i % 2 == 0) SILVER else WHITE, 18); for (i in 0..4) ball(6f, -12.3f + i * 6.2f, 9.3f, .9f, 0x46E68A, 2f); wings(15f, 35f, 8f, CELL, 4, 3f, 4f); rod(p(0f, -15f, 0f), p(0f, -26f, 0f), .5f, SILVER); dish(0f, 17f, 0f, 5f, 3f, WHITE) }
                // the telescope: a long tube along x with its door, two wings across it
                2 -> { can(p(-31f, 0f, 0f), p(-17f, 0f, 0f), 10f, GOLD, 10f, .8f, 3f); lathe(p(-18f, 0f, 0f), p(25f, 0f, 0f), listOf(0f to 8.6f, 1f to 8.6f, 1f to 7.4f, .8f to 7f, .8f to 0f), SILVER, 20); for (i in 0..3) lathe(p(-14f + i * 11f, 0f, 0f), p(-13f + i * 11f, 0f, 0f), listOf(0f to 8.4f, 0f to 9.1f, 1f to 9.1f, 1f to 8.4f), WHITE, 20)
                    plate(p(29f, -13f, 0f), p(4f, -5f, 0f), p(0f, 0f, 7f), WHITE, 0f); for (s in floatArrayOf(-1f, 1f)) { rod(p(-3f, 0f, 0f), p(-3f, s * 14f, 0f), .8f, SILVER); plate(p(-3f, s * 24f, 0f), p(17f, 0f, 3f), p(0f, 9.5f, 0f), BLUE, 1f, 8f, 4f) }; rod(p(5f, 8f, 0f), p(5f, 15f, 6f), .4f, SILVER); ball(5f, 15f, 6f, 1.4f, WHITE) }
                // the relay: a box, a wide dish to the Earth, long wings
                3 -> { box(0f, -3f, 0f, 9f, 9f, 8f, GOLD, 3f); box(0f, -3f, 8.6f, 6f, 6f, .6f, SILVER); wings(13f, 40f, 7.5f, BLUE, 4, 3f, 3f); lathe(p(0f, 7f, 0f), p(0f, 15f, 0f), List(8) { val t = it / 7f; t to 17f * sqrt(t) }, WHITE, 24); for (i in 0..2) rod(p(cos(i * 2.094f) * 12f, 11f, sin(i * 2.094f) * 12f), p(0f, 25f, 0f), .35f, SILVER); can(p(0f, 23f, 0f), p(0f, 27f, 0f), 1.6f, GREY); for (s in floatArrayOf(-1f, 1f)) dish(s * 7f, -13f, 5f, 4f, -3f, WHITE) }
                // the guard: a ball with an eye and a ring
                else -> { ball(0f, 0f, 0f, 13f, SILVER); lathe(p(0f, -1.1f, 0f), p(0f, 1.1f, 0f), listOf(0f to 18f, 0f to 20f, 1f to 20f, 1f to 18f, 0f to 18f), DARK, 28); for (i in 0..11) ball(cos(i * .5236f) * 20f, 0f, sin(i * .5236f) * 20f, .8f, 0x5AC8FF, 2f); can(p(0f, 0f, 11f), p(0f, 0f, 15f), 6f, DARK, 5f, 1f); ball(0f, 0f, 14f, 3f, 0x5AC8FF, 2f); wings(22f, 24f, 11f, 0x39465C, 2, 4f, 5f); rod(p(0f, -13f, 0f), p(0f, -21f, 0f), .6f, SILVER) }
            }
        }

        /** A turn about y, then x, then z, in rows. */
        fun turn(yaw: Float, pitch: Float, roll: Float): FloatArray { val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch); val cr = cos(roll); val sr = sin(roll)
            return times(floatArrayOf(cr, -sr, 0f, sr, cr, 0f, 0f, 0f, 1f), times(floatArrayOf(1f, 0f, 0f, 0f, cp, -sp, 0f, sp, cp), floatArrayOf(cy, 0f, sy, 0f, 1f, 0f, -sy, 0f, cy))) }
        fun times(a: FloatArray, b: FloatArray) = FloatArray(9) { val i = it / 3; val j = it % 3; a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j] }
        fun move(m: FloatArray, v: FloatArray) = floatArrayOf(m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2], m[6] * v[0] + m[7] * v[1] + m[8] * v[2])

        /** A ring lying in the x-z plane, [r] from its middle to the middle of its tube, the tube [tw] wide and [th] high, with two bright lines let into it. */
        fun ring(r: Float, tw: Float, th: Float, colour: Int, glow: Int) = SkyBody().apply {
            fun hoop(rr: Float, y: Float, a: Float, b: Float, c: Int, k: Float) { val n = 96; val m = 14
                fun at(i: Int, j: Int) { val u = i * 6.2832f / n; val v = j * 6.2832f / m; val q = rr + cos(v) * a; var nx = cos(v) / a; var ny = sin(v) / b; val l = sqrt(nx * nx + ny * ny); nx /= l; ny /= l; put(cos(u) * q, y + sin(v) * b, sin(u) * q, cos(u) * nx, ny, sin(u) * nx, i * 24f / n, j / 7f, c, k) }
                for (i in 0 until n) for (j in 0 until m) { at(i, j); at(i + 1, j); at(i + 1, j + 1); at(i, j); at(i + 1, j + 1); at(i, j + 1) } }
            hoop(r, 0f, tw, th, colour, 4f); hoop(r + tw * .72f, -th * .72f, tw * .07f, th * .07f, glow, 2f); hoop(r - tw * .72f, -th * .72f, tw * .07f, th * .07f, glow, 2f); hoop(r, th * 1.25f, tw * .8f, th * .30f, 0x20242C, 4f)
        }

        /** The penguin in parts, some 100 high, his feet at y 50: 0 body, 1 head, 2 a wing from its shoulder, 3 a foot from its ankle, 4 the shut eyes. He looks at +z. */
        fun tux(part: Int) = SkyBody().apply {
            val black = 0x15171B; val white = 0xF6F4EE; val beak = 0xF5A81C
            // an egg squeezed in depth, by hand: the lathe makes it round, the scale makes it an animal
            fun egg(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, c: Int, k: Float = 0f, low: Float = 0f) { val n = 26; val m = 18
                fun at(i: Int, j: Int) { val u = i * 6.2832f / n; val v = j * 3.14159f / m; val y = -cos(v); val wide = sin(v) * (1f + low * y); val nx = cos(u) * sin(v) / rx; val ny = y / ry; val nz = sin(u) * sin(v) / rz; val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                    put(cx + cos(u) * wide * rx, cy + y * ry, cz + sin(u) * wide * rz, nx / l, ny / l, nz / l, .5f, .5f, c, k) }
                for (i in 0 until n) for (j in 0 until m) { at(i, j); at(i + 1, j); at(i + 1, j + 1); at(i, j); at(i + 1, j + 1); at(i, j + 1) } }
            when (part) {
                0 -> { egg(0f, 18f, 0f, 27f, 32f, 23f, white, 5f, .22f); egg(0f, 40f, -19f, 7f, 4f, 11f, black) }
                1 -> { egg(0f, -4f, 0f, 18f, 19f, 17.5f, black); for (s in floatArrayOf(-1f, 1f)) { egg(s * 6.6f, -7f, 13f, 6f, 8f, 4.6f, white); egg(s * 5.2f, -5.6f, 16.6f, 2.5f, 3.5f, 1.6f, 0x0B0C0E); egg(s * 5.2f + 1f, -7f, 18f, .9f, 1f, .5f, 0xFFFFFF, 2f) }
                    egg(0f, 3.6f, 17f, 10f, 3.6f, 8.5f, beak); egg(0f, 6.8f, 15f, 8f, 2.4f, 7f, 0xD98412); for (s in floatArrayOf(-1f, 1f)) egg(s * 2f, 1.4f, 23f, .6f, .5f, .7f, 0x7A4A0A) }
                2 -> egg(0f, 16f, 0f, 4.4f, 19f, 9f, black, low = -.2f)
                3 -> { egg(0f, 1.5f, 7f, 10f, 3.4f, 13f, beak); for (x in floatArrayOf(-6f, 0f, 6f)) egg(x, 1.8f, 17f, 3.6f, 2.8f, 5f, beak) }
                else -> for (s in floatArrayOf(-1f, 1f)) egg(s * 6.6f, -7f, 13.6f, 6.3f, 8.3f, 5.2f, 0x202329)
            }
        }

        /** The two guards in black suits: [who] 0 Shandu, a water buffalo, 1 Gendu, a rhinoceros. [part] 0 the trunk, 1 the head, 2 the jaw, 3 an arm from its shoulder, 4 a leg from its hip. */
        fun guard(who: Int, part: Int) = SkyBody().apply {
            val suit = 0x1B1D23; val shirt = 0x0C0D10; val gold = 0xE2B04A; val skin = if (who == 0) 0x3B3431 else 0x8F8B85; val dark = if (who == 0) 0x1C1817 else 0x5F5B57; val hide = 6f; val cloth = 7f; val big = if (who == 0) 1f else 1.07f
            when (part) {
                0 -> { egg(0f, 14f, -1f, 24f * big, 27f, 17f * big, suit, cloth, -.12f, 30, 22); egg(0f, 24f, 3f, 21f * big, 16f, 16f * big, suit, cloth); for (s in floatArrayOf(-1f, 1f)) egg(s * 19f * big, -4f, -1f, 11f, 9.5f, 11f, suit, cloth)
                    egg(0f, -14f, 0f, 14.5f * big, 12f, 13.5f, skin, hide); if (who == 1) { egg(0f, -9f, 1f, 17f, 5f, 15.5f, skin, hide); egg(0f, -14f, .5f, 16.5f, 4f, 15f, skin, hide) }
                    // the shirt in the opening of the jacket, its lapels, the tie with a pin, buttons and the handkerchief
                    tube(listOf(p(0f, -6f, 14f), p(0f, 4f, 16.6f * big), p(0f, 14f, 17f * big)), floatArrayOf(7.4f, 5.4f, .8f), 0x24262C, cloth); tube(listOf(p(0f, -4f, 19f * big), p(0f, 5f, 20.4f * big), p(0f, 14f, 18.8f * big)), floatArrayOf(1.5f, 2.3f, .6f), 0x8E1420, cloth); egg(0f, 3f, 22.6f * big, 2.4f, .7f, .7f, gold, 4f)
                    for (s in floatArrayOf(-1f, 1f)) { tube(listOf(p(s * 9f, -9f, 11f), p(s * 8.4f, 1f, 17f * big), p(s * 1.6f, 16f, 18.6f * big)), floatArrayOf(2f, 3f, .8f), 0x2C2F38, cloth); egg(s * 6.2f, -8f, 13.4f, 4.6f, 3f, 3f, shirt, cloth) }
                    for (i in 0..1) egg(1.2f, 20f + i * 8f, 18.9f * big, 1.2f, 1.2f, .7f, gold, 4f); tube(listOf(p(11f, 2f, 15.2f * big), p(15f, 1.4f, 13.4f * big)), floatArrayOf(1.4f, 1.3f), 0xF2F2F0, cloth) }
                1 -> if (who == 0) { egg(0f, -34f, 2f, 14.5f, 15f, 14f, skin, hide); egg(0f, -27f, 14f, 10f, 9.5f, 12f, skin, hide, .1f); egg(0f, -27.5f, 24f, 7.6f, 5.6f, 4.2f, 0x141112, 4f * 0f); for (s in floatArrayOf(-1f, 1f)) { egg(s * 3.4f, -27.6f, 27.6f, 1.7f, 1.2f, .9f, 0x050404); egg(s * 8f, -39.5f, 9f, 5f, 2.6f, 4.6f, skin, hide)
                        // the horns sweep out, back and up again
                        tube(listOf(p(s * 8f, -45f, 1f), p(s * 19f, -47f, -3f), p(s * 30f, -50f, -7f), p(s * 36f, -59f, -7f), p(s * 32f, -70f, -2f)), floatArrayOf(5.6f, 5.2f, 4.2f, 2.8f, .5f), 0x4B443D, hide, 14, 0x17130F)
                        tube(listOf(p(s * 12f, -37f, 0f), p(s * 21f, -35f, 0f), p(s * 28f, -31f, 1f)), floatArrayOf(2.4f, 4f, .6f), dark, hide) }
                    for (i in 0 until 9) { val a = (i - 4) * .30f; tube(listOf(p(sin(a) * 8f, -47f, 3f), p(sin(a) * 10f, -49f + abs(a) * 2f, 9f), p(sin(a) * 9f, -43f + abs(a) * 2f, 13.6f)), floatArrayOf(2.4f, 2f, .4f), 0x15100E, hide, 6) } }
                    else { egg(0f, -33f, 0f, 14.5f, 14f, 15f, skin, hide); egg(0f, -27f, 15f, 11.5f, 10.5f, 14f, skin, hide, .12f); egg(0f, -25f, 25f, 9.6f, 8f, 6f, skin, hide); for (s in floatArrayOf(-1f, 1f)) { egg(s * 5f, -27f, 30f, 1.8f, 1.3f, 1f, 0x2A2725); egg(s * 8.6f, -38f, 9f, 5f, 2.6f, 5f, skin, hide)
                        tube(listOf(p(s * 9f, -44f, -4f), p(s * 11.5f, -51f, -4f), p(s * 12f, -58f, -3f)), floatArrayOf(2.4f, 4.2f, .5f), dark, hide) }
                    tube(listOf(p(0f, -33f, 25f), p(0f, -41f, 30.5f), p(0f, -49f, 32.5f), p(0f, -57f, 30f)), floatArrayOf(6.2f, 4.4f, 2.6f, .3f), 0xA39A8C, hide, 14, 0x5A5249); tube(listOf(p(0f, -40f, 14f), p(0f, -46f, 16.5f), p(0f, -52f, 16f)), floatArrayOf(4.4f, 2.6f, .3f), 0x9A9184, hide, 12, 0x5A5249) }
                2 -> if (who == 0) { egg(0f, -18.6f, 13f, 7.6f, 3.4f, 10f, dark, hide); egg(0f, -20.4f, 13f, 6.4f, 1.8f, 9f, 0x4A1A1C) } else { egg(0f, -16.6f, 15f, 9f, 3.8f, 12f, skin, hide); egg(0f, -18.8f, 15f, 7.6f, 2f, 11f, 0x5A2426) }
                3 -> { tube(listOf(p(0f, -1f, 0f), p(0f, 12f, 0f), p(0f, 25f, 1f)), floatArrayOf(8.6f * big, 7.4f * big, 6f), suit, cloth, 16); tube(listOf(p(0f, 24.4f, 1f), p(0f, 27f, 1.2f)), floatArrayOf(5.6f, 5.4f), 0xECECEA, cloth); egg(0f, 31.6f, 2f, 5.4f, 6f, 5.6f, skin, hide); egg(0f, 35f, 3f, 5f, 3.2f, 5f, dark, hide); egg(0f, 27f, 4f, 6f, 1.4f, 3f, gold, 4f) }
                5 -> for (s in floatArrayOf(-1f, 1f)) { val z = if (who == 0) 13.4f else 13.2f; val y = if (who == 0) -36.4f else -35.4f; egg(s * 7f, y, z, 6.6f, 4.8f, 3.4f, 0x0A0B0E, 4f); tube(listOf(p(s * 1f, y - 1.4f, z + 3f), p(s * 7f, y - 4.4f, z + 2.4f), p(s * 13f, y - 2f, z - 1.4f), p(s * 15.4f, y - 1f, z - 14f)), floatArrayOf(.8f, .8f, .9f, .7f), 0x17181C, 4f, 8) }
                else -> { tube(listOf(p(0f, -3f, 0f), p(0f, 9f, .6f), p(0f, 21f, 0f)), floatArrayOf(10.5f * big, 9f * big, 7.6f), 0x17191E, cloth, 16); egg(0f, -3f, 0f, 10.6f * big, 7f, 10.6f * big, 0x17191E, cloth); egg(0f, 23.6f, 5f, 6.4f, 3.8f, 11f, 0x0B0B0D, 4f) }
            }
        }

        /** A picture that repeats: soft clouds (red), finer ones (green), points (blue). */
        fun noise(n: Int = 256): IntArray { val r = kotlin.random.Random(5)
            fun ease(t: Float) = t * t * (3 - 2 * t)
            fun layer(cells: Int): FloatArray {
                val g = FloatArray(cells * cells) { r.nextFloat() }
                fun at(a: Int, b: Int) = g[b % cells * cells + a % cells]
                return FloatArray(n * n) { i ->
                    val x = (i % n) * cells / n.toFloat(); val y = (i / n) * cells / n.toFloat()
                    val x0 = x.toInt(); val y0 = y.toInt(); val fx = ease(x - x0); val fy = ease(y - y0)
                    val top = at(x0, y0) * (1 - fx) + at(x0 + 1, y0) * fx
                    val low = at(x0, y0 + 1) * (1 - fx) + at(x0 + 1, y0 + 1) * fx
                    top * (1 - fy) + low * fy
                }
            }
            fun sum(first: Int, count: Int): FloatArray { val out = FloatArray(n * n); var a = .5f; var c = first; repeat(count) { val l = layer(c); for (i in out.indices) out[i] += l[i] * a; a *= .52f; c *= 2 }; val lo = out.min(); val hi = out.max(); for (i in out.indices) out[i] = (out[i] - lo) / (hi - lo); return out }
            val a = sum(4, 6); val b = sum(16, 4); return IntArray(n * n) { (255 shl 24) or ((a[it] * 255).toInt() shl 16) or ((b[it] * 255).toInt() shl 8) or r.nextInt(256) } }
    }
}

/** The programs, OpenGL ES 2. */
internal object SkyShaders {
    private const val HEAD = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
"""
    const val QUAD_V = "attribute vec2 p; uniform vec4 box; varying vec2 q; void main(){ q = p; gl_Position = vec4(box.xy + p * box.zw, 0., 1.); }"
    const val COPY_F = HEAD + "varying vec2 q; uniform sampler2D tex; void main(){ gl_FragColor = texture2D(tex, q * .5 + .5); }"
    /** A picture laid on the sky: turned by [r] (cosine, sine), its colours times [shade], a little grain so that it sits in the same picture as the sky. */
    const val PHOTO_V = "attribute vec2 p; uniform vec4 box; uniform vec2 r; varying vec2 q; void main(){ q = p; gl_Position = vec4(box.xy + vec2(p.x * r.x - p.y * r.y, p.x * r.y + p.y * r.x) * box.zw, 0., 1.); }"
    const val PHOTO_F = HEAD + "varying vec2 q; uniform sampler2D tex; uniform float shade; void main(){ vec4 c = texture2D(tex, vec2(q.x * .5 + .5, .5 - q.y * .5)); float g = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - .5; gl_FragColor = vec4((c.rgb + g * .035 * c.a) * shade, c.a); }"
    /** The still sky, its stars breathing a little. */
    const val STILL_F = HEAD + """
varying vec2 q; uniform sampler2D tex; uniform sampler2D noise; uniform float t;
void main(){ vec2 u = vec2(q.x * .5 + .5, .5 - q.y * .5); vec3 c = texture2D(tex, u).rgb; float l = max(c.r, c.g); float n = texture2D(noise, u * 3.1 + t * .006).g; c *= mix(1., .62 + n * .8, smoothstep(.3, .6, l)); gl_FragColor = vec4(c, 1.); }"""
    /** The Earth and its air: q runs to 1.16 radii. */
    const val EARTH_F = HEAD + """
varying vec2 q; uniform sampler2D day; uniform sampler2D aux; uniform vec2 rot; uniform vec3 sun; uniform float px;
const float PI = 3.14159265;
void main(){
  vec2 n2 = vec2(q.x, -q.y) * 1.16; float d = length(n2); vec4 o = vec4(0.);
  float lit0 = clamp(dot(vec3(n2 / max(d, .001), .1), sun) * 1.1 + .55, 0., 1.);
  if (d > .985) { float a = clamp((1.15 - d) / .165, 0., 1.); a = a * a * a * lit0; o = vec4(vec3(.32, .62, 1.) * a, a * .55); }
  if (d < 1.) {
    vec3 n = vec3(n2, sqrt(max(0., 1. - d * d)));
    vec3 a = vec3(n.x * .917 + n.y * .399, -n.x * .399 + n.y * .917, n.z);
    vec3 b = vec3(a.x, a.y * .939 + a.z * .343, -a.y * .343 + a.z * .939);
    vec2 u = vec2(atan(b.x, b.z) / (2. * PI) + .5, .5 + asin(clamp(b.y, -1., 1.)) / PI);
    vec3 g = texture2D(day, vec2(u.x + rot.x, u.y), -1.).rgb; vec4 x = texture2D(aux, vec2(u.x + rot.x, u.y), -1.);
    float cl = texture2D(aux, vec2(u.x + rot.y, u.y), -1.).g; float sh = texture2D(aux, vec2(u.x + rot.y + .006, u.y - .006), -1.).g;
    float s = dot(n, sun); float light = smoothstep(-.12, .42, s);
    float sea = clamp((g.b - g.r - .02) * 6., 0., 1.);
    vec3 c = g * 1.3 * (1. - sh * .45);
    vec3 hv = normalize(sun + vec3(0., 0., 1.)); c += vec3(1., .93, .8) * pow(max(dot(n, hv), 0.), 42.) * sea * .75;
    c = mix(c, vec3(.97, .98, 1.) * (.82 + .3 * (cl - sh)), cl * .95);
    vec3 dusk = mix(vec3(1.), vec3(1.25, .72, .45), smoothstep(.34, .02, s) * step(-.1, s));
    c *= light * dusk; c += vec3(1.25, .86, .45) * max(x.r - .18, 0.) * (1. - light) * (1. - cl * .8) * 1.5;
    float rim = pow(1. - n.z, 2.6); c = mix(c, vec3(.36, .66, 1.), rim * (.12 + .75 * light));
    float e = clamp((1. - d) * px, 0., 1.); o = mix(o, vec4(c, 1.), e); }
  gl_FragColor = o; }"""
    /** A body: turned by [m], [z] pixels to a unit, at [at] (both already in the picture's half sizes). */
    const val BODY_V = """
attribute vec3 p; attribute vec3 n; attribute vec2 uv; attribute vec4 c; uniform mat3 m; uniform vec3 o; uniform vec2 at; uniform vec2 z; varying vec3 vn; varying vec2 vu; varying vec4 vc; varying vec3 vp;
void main(){ vec3 r = m * p + o; float f = 1. + r.z / 620.; vn = m * n; vu = uv; vc = c; vp = p; gl_Position = vec4(at.x + r.x * f * z.x, at.y - r.y * f * z.y, -r.z / 400., 1.); }"""
    const val BODY_F = HEAD + """
varying vec3 vn; varying vec2 vu; varying vec4 vc; varying vec3 vp; uniform vec3 sun; uniform float shade; uniform float lamp; uniform float fine; uniform float gloss; uniform vec3 tint;
void main(){
  float k = vc.a; vec3 n = normalize(vn); if (n.z < 0. && k > .5 && k < 1.5) n = -n; n = normalize(n); float s = dot(n, sun); vec3 hv = normalize(sun + vec3(0., 0., 1.)); vec3 c;
  if (k > 1.5 && k < 2.5) { gl_FragColor = vec4(mix(vc.rgb, vec3(1.), .35) * (.55 + .45 * lamp), 1.); return; }
  float lit = max(s, 0.); float back = .10 + .10 * max(n.y, 0.);
  if (k < .5) { vec2 g = abs(fract(vu) - .5); float line = smoothstep(.5, .47, max(g.x, g.y)); c = vc.rgb * mix(1., .72 + .28 * line, fine) * (back + lit * 1.05) + vec3(1.) * pow(max(dot(n, hv), 0.), 30.) * .35 * gloss; }
  else if (k < 1.5) { vec2 g = abs(fract(vu) - .5); float line = mix(1., smoothstep(.5, .43, max(g.x, g.y)), fine); vec2 id = floor(vu); float r = fract(sin(dot(id, vec2(12.9, 78.2))) * 437.); vec3 cell = vc.rgb * (.55 + .25 * r);
    float gl = pow(max(dot(n, hv), 0.), 14.); c = mix(vec3(.62, .60, .56), cell, line) * (.16 + lit * .85) + mix(vc.rgb * 2.2, vec3(1., .92, .78), .5) * gl * .5 * line * gloss; }
  else if (k > 7.5) { // worn paint: a satin coat, scratches, bare metal and rust where it was knocked
    vec3 g = vp * .45; float q1 = sin(g.x * 1.9 + sin(g.y * 2.7 + g.z * 1.3)) * sin(g.y * 2.3 + sin(g.z * 2.1 + g.x)); float q2 = sin(vp.x * 3.1 + sin(vp.y * 1.7) * 2.) * sin(vp.y * 4.3 + sin(vp.z * 2.9) * 1.6) * sin(vp.z * 3.7 + vp.x);
    float bare = smoothstep(.55, .80, q1 * .55 + q2 * .62) * fine; float line = smoothstep(.985, 1., sin(vp.x * 2.3 + vp.y * 5.1 + sin(vp.y * .7) * 3.)) * smoothstep(.1, .5, q1) * fine; float dirt = smoothstep(.15, .9, -q1) * .10 * fine;
    vec3 b = mix(vc.rgb * (1. - dirt), mix(vec3(.36, .22, .13), vec3(.62, .60, .57), smoothstep(.72, .9, q1 * .55 + q2 * .62)), bare); b = mix(b, vec3(.74, .72, .68), line * .7);
    c = b * (back * 1.3 + lit * 1.0) + vec3(1.) * (pow(max(dot(n, hv), 0.), 40.) * .42 + pow(max(dot(n, hv), 0.), 8.) * .06) * gloss * (1. - bare * .6); }
  else if (k > 6.5) { // cloth: soft all over, lighter where it turns away
    float soft = max(dot(n, sun) * .62 + .38, 0.); float weave = .94 + .06 * sin((vp.x + vp.y) * 5.) * fine; float edge = pow(1. - max(n.z, 0.), 3.); c = vc.rgb * weave * (.20 + soft * 1.05) + vec3(.30, .34, .42) * edge * .55 * (.4 + soft) + vec3(1.) * pow(max(dot(n, hv), 0.), 12.) * .05; }
  else if (k > 5.5) { // hide: spots and creases of the skin
    vec3 g = vp * .55; float q1 = sin(g.x * 1.7 + sin(g.y * 2.3 + g.z)) * sin(g.y * 2.1 + sin(g.z * 1.9 + g.x)) * .5 + .5; vec3 g2 = vp * 2.1; float q2 = abs(sin(g2.y + sin(g2.x * .8 + g2.z * .6) * 1.4)); float crease = smoothstep(0., .28, q2);
    vec3 b = vc.rgb * (.80 + .30 * q1) * mix(1., .74 + .26 * crease, fine); float soft = max(dot(n, sun) * .75 + .25, 0.); c = b * (.18 + soft * 1.02) + vec3(.8, .86, 1.) * pow(max(dot(n, hv), 0.), 18.) * .16 * crease * gloss + vc.rgb * pow(1. - max(n.z, 0.), 3.) * .35; }
  else if (k > 4.5) { float be = length(vec2(vp.x / 20., (vp.y - 23.) / (vp.y < 23. ? 27. : 28.))); vec3 b = mix(vc.rgb, vec3(.08, .09, .105), max(smoothstep(.96, 1.02, be), 1. - smoothstep(-1., 1., vp.z))); c = b * (back * 1.6 + lit * .95) + vec3(1.) * pow(max(dot(n, hv), 0.), 26.) * .22 * gloss; }
  else if (k > 3.5) { // polished metal: a bright sky above, a dark ground below, a sharp horizon between, and the light's own point
    vec3 rf = vec3(2. * n.z * n.x, 2. * n.z * n.y, 2. * n.z * n.z - 1.); float up = -rf.y; float hz = smoothstep(-.06, .10, up); vec3 env = mix(mix(vec3(.02), vec3(.16), smoothstep(-1., 0., up)), mix(vec3(.95), vec3(.30, .34, .42), smoothstep(.05, 1., up)), hz);
    env += vec3(1.) * smoothstep(.93, 1., sin(rf.x * 7. + 1.2)) * .35; c = vc.rgb * (env * .85 * gloss + .12 + lit * .25) + vec3(1.) * pow(max(dot(n, hv), 0.), 60.) * gloss; }
  else { float w = sin(vu.x * 9. + sin(vu.y * 7.) * 2.) * .5 + sin(vu.y * 13. + vu.x * 4.) * .5; vec3 m2 = normalize(n + vec3(w, -w, w * .5) * .28); c = vc.rgb * (.16 + max(dot(m2, sun), 0.) * 1.0) + vec3(1., .85, .5) * pow(max(dot(m2, hv), 0.), 16.) * .9 * gloss; }
  c += vec3(.10, .17, .30) * pow(1. - abs(n.z), 3.) * .5; c = mix(c, c * tint, .25);
  gl_FragColor = vec4(c * shade, 1.); }"""
    /**
     * The weather over the desktop, light added and taken: [d] day, how low the sun is, cloud cover, the moon's age; [w] rain, snow, fog, wind with its sign;
     * [s] sun x, y, lightning, where it strikes; [e] storm dark, leaves, rainbow, how fine.
     */
    const val WEATHER_F = HEAD + """
varying vec2 q; uniform sampler2D noise; uniform vec2 res; uniform float t; uniform vec4 d; uniform vec4 w; uniform vec4 s; uniform vec4 e;
vec4 o;
void on(vec3 c, float a){ a = clamp(a, 0., 1.); o = vec4(mix(o.rgb, c, a), a + o.a * (1. - a)); }
void lightup(vec3 c){ o.rgb += c; o.a = max(o.a, max(c.r, max(c.g, c.b)) * .35); }
float h1(float x){ return fract(sin(x * 91.17) * 4375.85); }
float h2(vec2 x){ return fract(sin(dot(x, vec2(41.3, 289.1))) * 4375.85); }
float cloud(vec2 p){ vec2 v = p + (texture2D(noise, p * .11 + .7).rg - .5) * .55; return texture2D(noise, v * .17).r * .66 + texture2D(noise, v * .43 + .37).r * .24 + texture2D(noise, v * 1.1 + .11).r * .10; }
void main(){
  vec2 u = vec2(q.x * .5 + .5, .5 - q.y * .5); float asp = res.y / res.x; float wide = min(1., 1. / asp); vec2 p = vec2(u.x, u.y * asp) / max(wide, .45) * .6; if (asp < 1.) p = vec2(u.x / asp, u.y) * 1.1;
  vec2 sp = s.xy; vec2 pp = asp > 1. ? vec2(u.x, u.y * asp) : vec2(u.x / asp, u.y); vec2 ps = asp > 1. ? vec2(sp.x, sp.y * asp) : vec2(sp.x / asp, sp.y); o = vec4(0.);
  float night = 1. - d.x; float cover = d.z; float dirw = w.w;
  on(vec3(0., .012, .045), .5 * night);
  float dusk = d.y * (1. - cover * .6); on(mix(vec3(.55, .22, .30), vec3(1., .58, .22), u.y), dusk * smoothstep(.1, 1., u.y) * .5);
  on(vec3(.20, .24, .30), max(cover - .45, 0.) * .5 * d.x + e.x * .28);
  // stars
  if (night > .1 && cover < .85) { vec2 g = pp * 26.; vec2 i = floor(g); float r = h2(i); if (r > .80) { vec2 c = i + .2 + .6 * vec2(h2(i + 7.), h2(i + 3.)); float b = max(0., 1. - length(g - c) * (5. + r * 7.)); lightup(vec3(.85, .92, 1.) * b * b * 2.4 * night * (1. - cover) * (.55 + .45 * sin(t * (1. + r * 2.) + r * 40.)) * (1. - u.y * .8)); } }
  // the sun: its disc, its glow, long soft rays that turn slowly
  if (d.x > .03 && e.x < .5) { vec2 v = pp - ps; float r = length(v); float a = atan(v.y, v.x); float show = d.x * (1. - cover * .75); vec3 warm = mix(vec3(1., .93, .74), vec3(1., .56, .22), d.y);
    float ray = texture2D(noise, vec2(a * .3183 * .5 + .5, t * .004)).g * .6 + texture2D(noise, vec2(a * .3183 - .2, .3 - t * .006)).r * .6; ray = smoothstep(.35, 1.05, ray);
    lightup(warm * show * (exp(-r * 7.) * .75 + ray * exp(-r * 2.6) * .42)); float disc = smoothstep(.066, .058, r); vec3 face = mix(vec3(1., .99, .94), warm, smoothstep(.02, .066, r) * .7); on(face, disc * show); }
  // the moon: a ball with its seas and craters, lit from where the sun is
  if (d.w >= 0. && night > .3 && cover < .92) { vec2 c = asp > 1. ? vec2(.80, .165 * asp) : vec2(.86 / asp, .2); vec2 v = (pp - c) / .070; float r = length(v); float show = (night * 1.4 - .4) * (1. - cover * .75); lightup(vec3(.42, .52, .70) * exp(-r * .95) * .5 * show * (.3 + .7 * abs(1. - abs(d.w * 2. - 1.))));
    if (r < 1.) { vec3 n = vec3(v, sqrt(1. - r * r)); float a = d.w * 6.2832; vec3 l = vec3(sin(a), .12, -cos(a)); vec2 m = v * .16 + n.z * .03; float sea = smoothstep(.42, .62, texture2D(noise, m * 1.1 + .13).r); float cr = texture2D(noise, m * 4.3 + .5).g; float bump = cr - texture2D(noise, m * 4.3 + .5 + l.xy * .012).g;
      float li = smoothstep(-.06, .5, dot(n, normalize(l))); vec3 face = mix(vec3(.93, .91, .86), vec3(.66, .66, .69), sea * .6) * (.90 + cr * .14 + bump * .9); on(face * (li * .95 + .035), smoothstep(1., .96, r) * show); } }
  // the rainbow stands across from the sun
  if (e.z > .01) { vec2 c = vec2((asp > 1. ? 1. : 1. / asp) * (1. - sp.x), (asp > 1. ? asp : 1.) * .98); float r = (length(pp - c) - .56) / .075; if (r > 0. && r < 1.) { vec3 b = clamp(abs(fract(vec3(.0, .667, .333) + (1. - r) * .80) * 6. - 3.) - 1., 0., 1.); float k = smoothstep(0., .22, r) * smoothstep(1., .86, r) * .5 * e.z * smoothstep(1., .75, u.y); on(b, k * .62); lightup(b * k * .3); } }
  // clouds in two depths, lit from the sun's side, dark below
  if (cover > .12) { vec2 ld = normalize(vec2(sp.x - u.x, -.55)); float drift = t * dirw * .012; float amount = mix(.70, .36, cover); float low = mix(.30, .62, cover);
    for (int i = 0; i < 2; i++) { float f = float(i); if (f > .5 && e.w < .5) break; vec2 c = p * (f < .5 ? vec2(1.25, 1.9) : vec2(.75, 1.25)) + vec2(-drift * (f < .5 ? .7 : 1.15) + f * 3.1, f * 1.7); float n = cloud(c); float fade = 1. - smoothstep(low * (.45 + f * .15), low, u.y); float a = smoothstep(amount - .02, amount + .16, n * (.35 + .65 * fade));
      if (a > .01) { float n2 = cloud(c + ld * .10); float n3 = cloud(c + ld * .26); float li = clamp(.80 + (n - n2) * 2.4 + (n - n3) * 1.6 - max(n - amount - .10, 0.) * .9, .05, 1.12); vec3 hi = mix(vec3(1., .99, .97), vec3(1., .72, .50), d.y); vec3 lo = mix(vec3(.52, .58, .68), vec3(.17, .19, .24), max(e.x, w.x * .7)); vec3 col = mix(lo, hi * mix(1., .62, max(e.x, w.x * .7)), li); col *= mix(.20, 1., d.x); col += vec3(.60, .70, 1.) * s.z * .55 * smoothstep(.55, .0, abs(u.x - s.w)) * li; on(col, a * (.62 + .30 * f) * mix(.75, 1., cover)); } } }
  if (w.z > .01) { float a = 0.; for (int i = 0; i < 2; i++) { float f = float(i); a += texture2D(noise, vec2(p.x * (.22 + f * .15) - t * (.006 + f * .004) * sign(dirw), p.y * (.5 + f * .3) + f * .4)).r; } on(mix(vec3(.13, .15, .18), vec3(.80, .84, .88), max(d.x, .15)), w.z * (.42 + .42 * smoothstep(.35, 1.75, a + u.y * .5))); }
  // rain: far to near, longer and brighter as it comes nearer
  if (w.x > .01) { float a = 0.; for (int i = 0; i < 4; i++) { float f = float(i); if (f > 1.5 + e.w * 1.5) break; float z = 1. + (3. - f) * .8; vec2 g = pp * vec2(13., 1.15) * z; g.x += g.y / 1.15 * 13. * dirw * .06; float col = floor(g.x); float r = h1(col + f * 37.); g.y -= t * (2.1 + r * .8) * (.8 + f * .16) + r * 9.; float id = floor(g.y); float rr = h1(col * 1.7 + id * 5.3 + f); if (rr > 1. - w.x * .75) { vec2 c = fract(g) - vec2(.2 + .6 * h1(id + col), 0.); float len = .13 + .10 * f * .5; float line = smoothstep(.055 + f * .012, .0, abs(c.x)); a += line * smoothstep(0., len, c.y) * smoothstep(len + .025, len, c.y) * (.20 + f * .13); } } lightup(vec3(.68, .80, .95) * a * mix(.55, 1., d.x));
    // drops on the glass, some of them running down
    if (e.w > .5) for (int k = 0; k < 2; k++) { float kf = float(k); vec2 g = mat2(.94, .34, -.34, .94) * pp * (kf < .5 ? 7. : 15.) + kf * 4.7; vec2 i = floor(g); float ph = h2(i + kf * 31.); float r = h2(i + floor(t * .09 + ph * 5.) + kf * 13.); if (r > 1. - w.x * .30) { float age = fract(t * .09 + ph * 5.); float big = .06 + .10 * h2(i + 4.); vec2 c = i + big + (1. - 2. * big) * vec2(h2(i + 9. + floor(t * .09 + ph * 5.)), h2(i + 21.)); vec2 v = (g - c) / big; v.y *= .86; float l = length(v); if (l < 1.) { float hi = smoothstep(.45, 0., length(v - vec2(-.35, -.4))); float ed = smoothstep(.45, 1., l); float al = smoothstep(1., .82, l) * smoothstep(0., .05, age) * smoothstep(1., .85, age); on(vec3(.06, .10, .15), al * ed * .45); lightup(vec3(.9, .96, 1.) * al * (hi * .75 + ed * .14 * step(0., v.y))); } } } }
  // snow: flakes that turn as they fall
  if (w.y > .01) { for (int i = 0; i < 4; i++) { float f = float(i); if (f > 1.5 + e.w * 1.5) break; float z = 20. - f * 3.4; vec2 g = pp * z; g.y -= t * (.55 + f * .30); g.x -= t * dirw * .35 + sin(t * .5 + f * 2. + g.y * .5) * .3; vec2 id = floor(g); float r = h2(id + f * 11.); if (r > 1. - w.y * (.42 - f * .05)) { vec2 c = fract(g) - vec2(.12 + .76 * h2(id + 5.), .12 + .76 * h2(id + 8.)); float l = length(c) * (17. - f * 3.4 - 4. * h2(id + 2.)); float an = atan(c.y, c.x) + t * (r - .5) * 1.6; float star = f > 2.5 ? .82 + .18 * cos(an * 6.) : 1.; float a = smoothstep(star, star * .2, l); on(vec3(.96, .98, 1.) * mix(.6, 1., d.x), a * (.5 + f * .16)); } } }
  // leaves on a strong wind
  if (e.y > .01) for (int i = 0; i < 7; i++) { float f = float(i); if (f > 3.5 && e.w < .5) break; float v = fract(t * (.05 + .035 * h1(f)) * abs(dirw) + h1(f + 5.)); vec2 at = vec2((dirw > 0. ? v : 1. - v) * 1.2 - .1, .35 + .55 * h1(f + 9.) + .03 * sin(t * 1.7 + f)); if (asp > 1.) at.y *= asp; else at.x /= asp; vec2 c = (pp - at) * 44.; float a = t * (1.5 + h1(f) * 2.) + f; c = mat2(cos(a), sin(a), -sin(a), cos(a)) * c; c.y /= .35 + .5 * abs(sin(t * 2. + f)); float l = length(vec2(c.x * .62, c.y * 1.5 + c.x * c.x * .12)); on(mix(vec3(.80, .45, .15), vec3(.50, .56, .20), h1(f + 2.)) * mix(.4, 1., d.x), smoothstep(1., .8, l) * e.y); }
  // lightning: the sky brightens, the bolt branches down
  if (s.z > .01) { lightup(vec3(.40, .48, .70) * s.z * .22); float y = u.y; if (y < .72) { float k = floor(s.w * 97.); float x = s.w + (texture2D(noise, vec2(y * .55 + k * .13, .2)).g - .5) * .30 + (texture2D(noise, vec2(y * 2.3 + k * .31, .7)).g - .5) * .07; float a = abs(u.x - x) * (asp > 1. ? 1. : 1. / asp); lightup(vec3(.62, .74, 1.) * s.z * (.0035 / (a + .0025) * .8) * smoothstep(.72, .5, y) * smoothstep(.02, .10, y)); float x2 = x + (y - .3) * .55 * (k - 2. * floor(k * .5) - .5); if (y > .3 && y < .55) { float b = abs(u.x - x2 - (texture2D(noise, vec2(y * 1.9, k * .17)).g - .5) * .06) * (asp > 1. ? 1. : 1. / asp); lightup(vec3(.55, .68, 1.) * s.z * .0018 / (b + .002) * smoothstep(.55, .42, y)); } } }
  gl_FragColor = o; }"""
}
