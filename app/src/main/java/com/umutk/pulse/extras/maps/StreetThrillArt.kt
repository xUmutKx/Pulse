package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the dares look like in the street: gates of light, turning signs over the places they begin, stars to pick up, the lamps on a patrol car. */
internal object StreetThrillArt {
    /** The colour of each kind of dare, on the map, on its card and in the street. */
    val COLOURS = intArrayOf(0xF0503A, 0x3E9BF0, 0xC65AF0, 0x3DDC84, 0xF5C23A, 0x2ED0D6)
    const val AHEAD = 0xFFAA2E; const val LATER = 0x5E7A94; const val LAST = 0xF4F6F8; const val GOLD = 0xFFC83D

    /** An arch of light, two metres wide in all and as high as [high]: drawn larger or smaller by its size. */
    fun gate(c: Int, high: Float): SMesh = SMesh(1 shl 13).apply {
        val n = 22
        fun x(i: Int, r: Float) = -cos(i * PI.toFloat() / n) * r
        fun z(i: Int, r: Float) = sin(i * PI.toFloat() / n) * r * high
        for (i in 0 until n) {
            limb(x(i, 1f), 0f, z(i, 1f), x(i + 1, 1f), 0f, z(i + 1, 1f), .022f, .022f, .022f, .022f, 6, c, K.GLOW, false)
            if (i % 2 == 0) limb(x(i, .93f), 0f, z(i, .93f), x(i + 1, .93f), 0f, z(i + 1, .93f), .008f, .008f, .008f, .008f, 4, 0xFFFFFF, K.GLOW, false)
        }
        for (e in floatArrayOf(-1f, 1f)) limb(e, 0f, 0f, e, 0f, .03f, .06f, .06f, .045f, .045f, 12, 0x23282E, K.FLAT)
    }

    /** The sign over the place where one begins: a cut stone and a ring on the ground. */
    fun sign(c: Int): SMesh = SMesh(1 shl 12).apply {
        val r = .34f; val h = .52f; val z = 2.15f
        for (i in 0 until 4) { val a = i * PI.toFloat() / 2; val b = a + PI.toFloat() / 2; val ax = cos(a) * r; val ay = sin(a) * r; val bx = cos(b) * r; val by = sin(b) * r; val k = if (i % 2 == 0) c else lighter(c)
            quad(ax, ay, z, bx, by, z, 0f, 0f, z + h, 0f, 0f, z + h, k, K.GLOW); quad(0f, 0f, z - h, 0f, 0f, z - h, bx, by, z, ax, ay, z, lighter(k), K.GLOW) }
        ring(1.15f, .07f, c); ring(.8f, .025f, 0xFFFFFF)
    }
    private fun SMesh.ring(r: Float, w: Float, c: Int) { val n = 28; for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n; val b = (i + 1) * 2 * PI.toFloat() / n; quad(cos(a) * (r - w), sin(a) * (r - w), .05f, cos(a) * (r + w), sin(a) * (r + w), .05f, cos(b) * (r + w), sin(b) * (r + w), .05f, cos(b) * (r - w), sin(b) * (r - w), .05f, c, K.GLOW) } }
    private fun lighter(c: Int): Int { fun m(s: Int): Int { return ((c shr s and 255) * 7 + 255 * 3) / 10 }; return m(16) shl 16 or (m(8) shl 8) or m(0) }

    /** A star of gold to pick up. */
    fun star(): SMesh = SMesh(1 shl 11).apply {
        fun px(i: Int): Float { val a = i * PI.toFloat() / 5; return sin(a) * (if (i % 2 == 0) .26f else .115f) }
        fun pz(i: Int): Float { val a = i * PI.toFloat() / 5; return cos(a) * (if (i % 2 == 0) .26f else .115f) }
        for (i in 0 until 10) for (e in floatArrayOf(-1f, 1f)) { val j = (i + 1) % 10; val a = if (e > 0) i else j; val b = if (e > 0) j else i; val k = if (i % 2 == 0) GOLD else 0xFFE08A; quad(0f, e * .07f, 0f, 0f, e * .07f, 0f, px(a), 0f, pz(a), px(b), 0f, pz(b), k, K.GLOW) }
    }

    /** The bar on the roof of a patrol car, one of its two lamps lit. */
    fun lamps(red: Boolean): SMesh = SMesh(1 shl 10).apply {
        box(0f, 0f, 1.12f, .26f, 0f, .05f, 0x20242A, K.FLAT)
        box(-.31f, 0f, .46f, .22f, .05f, .15f, if (red) 0xFF2A22 else 0x5A1512, if (red) K.GLOW else K.FLAT)
        box(.31f, 0f, .46f, .22f, .05f, .15f, if (red) 0x14245E else 0x2A62FF, if (red) K.FLAT else K.GLOW)
    }
}
