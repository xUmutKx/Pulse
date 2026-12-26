package com.umutk.pulse.extras.maps

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Heads and hands made after real people (map3d/heads.bin, from the MakeHuman base mesh, CC0; see scripts/people.py): one net of points for all, and how it moves from the man's head to a woman's, an old
 * one, one from Africa or Asia, a broad nose, full lips. Everybody mixes these their own way. Only who chose it in the wardrobe has one (SWear.real); all others keep the drawn heads of [StreetHead] stay.
 */
internal object StreetHeads {
    @Volatile var open: (() -> ByteArray?)? = null
    private const val U = 1f / 20000f; private const val TAIL = 5
    private class Data(val n: Int, val tri: Array<ShortArray>, val lash: ShortArray, val man: FloatArray, val woman: FloatArray, val kinds: Array<FloatArray>, val marks: ByteArray, val hands: Array<ShortArray>, val hand: FloatArray, val handMarks: ByteArray)
    private val data: Data? by lazy { runCatching { open?.invoke()?.let { read(it) } }.getOrNull() }
    val ready get() = open != null && data != null
    private fun read(x: ByteArray): Data { val b = ByteBuffer.wrap(x).order(ByteOrder.LITTLE_ENDIAN); require(b.get() == 'P'.code.toByte() && b.get() == 'H'.code.toByte() && b.get() == '1'.code.toByte()); fun u() = b.short.toInt() and 0xffff
        val n = u(); val s = b.get().toInt() and 255; fun list(k: Int): ShortArray { val c = u() * k; return ShortArray(c) { b.short } }
        val t = Array(3) { list(3) }; val lash = list(4); val man = FloatArray(n * 3) { b.short * U + (if (it % 3 == 2) 1.6f else 0f) }; val woman = FloatArray(n * 3) { b.short * U }
        val kinds = Array(s) { val m = b.float; FloatArray(n * 3) { b.get() * m } }; val marks = ByteArray(n * 4).also { b.get(it) }; val h = u(); val ht = Array(2) { list(3) }; val hand = FloatArray(h * 3) { b.short * U }; val hm = ByteArray(h * 2).also { b.get(it) }
        return Data(n, t, lash, man, woman, kinds, marks, ht, hand, hm) }

    /** How far each kind goes for the face numbered [who], a woman's or a man's; [old] and [kid] as the body says, [skin] tells how dark it is. */
    private fun mix(who: Int, woman: Boolean, old: Boolean, kid: Boolean, skin: Int): FloatArray { val o = FloatArray(30); fun r(k: Int) = StreetShapes.rnd(who * 53 + 17, k)
        fun both(k: Int, a: Int, b: Int, m: Float) { val v = (r(k) * 2 - 1) * m; if (v > 0) o[a] = v else o[b] = -v }
        val lum = ((skin shr 16 and 255) * 3 + (skin shr 8 and 255) * 5 + (skin and 255)) / 9f / 255f; if (old) o[if (woman) 1 else 0] = .75f else if (!kid) o[if (woman) 1 else 0] = max(0f, r(1) - .55f) * .35f
        if (lum < .50f) o[if (woman) 3 else 2] = .5f + .5f * r(2) else { o[if (woman) 3 else 2] = max(0f, r(2) - .7f); o[if (woman) 5 else 4] = max(0f, r(3) - .60f) * 1.6f }; if (kid) o[6] = .7f
        both(4, 7, 8, if (woman) .45f else .65f); both(5, 9, 10, .55f); both(6, 11, 12, if (woman) .35f else .7f); val f = (r(7) * 4).toInt().coerceAtMost(3); o[13 + f] = .15f + .35f * r(8); if (woman && f == 0) o[13] *= .3f; if (woman) o[18] = .55f * r(9) else o[17] = .7f * r(9); o[19] = .4f * r(10)
        if (r(11) > .45f) o[20] = (r(11) - .45f) * (if (woman) 1.4f else .35f) else o[21] = (.45f - r(11)) * (if (woman) .4f else 1.6f); o[22] = .6f * r(12); o[23] = .15f + .45f * r(13); o[24] = if (woman) .55f + .45f * r(14) else .25f * r(14); o[25] = .7f * r(15) - (if (woman) 0f else .2f); o[26] = if (woman) 0f else .5f * r(16); if (r(17) > .5f) o[27] = (r(17) - .5f) * 1.5f else o[28] = (.5f - r(17)) * .7f; o[29] = .6f * r(18) - .2f
        return o }

    /** One head as it stands: its points, which way they look, and how far its front lies out at every place. */
    class Head(val p: FloatArray, val nor: FloatArray, private val front: FloatArray) {
        fun eye(s: Int, k: Int) = p[p.size - (if (s > 0) 12 else 15) + k]; fun lobe(s: Int, k: Int) = p[p.size - (if (s > 0) 6 else 9) + k]
        fun y(x: Float, z: Float): Float { val u = ((x + HX) / HX / 2 * (GX - 1)).coerceIn(0f, GX - 1.01f); val v = ((z - Z0) / (Z1 - Z0) * (GZ - 1)).coerceIn(0f, GZ - 1.01f); val a = u.toInt(); val b = v.toInt(); val fu = u - a; val fv = v - b; fun g(i: Int, j: Int) = front[j * GX + i]
            return (g(a, b) * (1 - fu) + g(a + 1, b) * fu) * (1 - fv) + (g(a, b + 1) * (1 - fu) + g(a + 1, b + 1) * fu) * fv } }
    private const val GX = 64; private const val GZ = 96; private const val HX = .078f; private const val Z0 = 1.500f; private const val Z1 = 1.776f
    private val kept = object : LinkedHashMap<Long, Head>(16, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<Long, Head>) = size > 6 }
    fun head(who: Int, woman: Boolean, old: Boolean, kid: Boolean, skin: Int): Head? { val d = data ?: return null; val key = who.toLong() * 0x2000000L + (skin and 0xffffff) * 2L + (if (woman) 1 else 0); synchronized(kept) { kept[key]?.let { return it } }
        val p = d.man.copyOf(); if (woman) for (i in p.indices) p[i] += d.woman[i]; val w = mix(who, woman, old, kid, skin); for ((k, a) in d.kinds.withIndex()) { val m = w[k]; if (abs(m) > .01f) for (i in p.indices) p[i] += a[i] * m }
        val t = d.tri[0]; val nor = normals(p, t); val f = FloatArray(GX * GZ) { -.02f }
        // the front as heights over a grid: each triangle writes the places it lies over
        for (q in 0 until t.size / 3) { val a = (t[q * 3].toInt() and 0xffff) * 3; val b = (t[q * 3 + 1].toInt() and 0xffff) * 3; val c = (t[q * 3 + 2].toInt() and 0xffff) * 3; if (max(p[a + 1], max(p[b + 1], p[c + 1])) < 0f) continue; fun u(i: Int) = (p[i] + HX) / HX / 2 * (GX - 1)
            fun v(i: Int) = (p[i + 2] - Z0) / (Z1 - Z0) * (GZ - 1)
            val ax = u(a); val ay = v(a); val bx = u(b); val by = v(b); val cx = u(c); val cy = v(c); val m = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay); if (abs(m) < 1e-6f) continue
            for (j in max(0, min(ay, min(by, cy)).toInt())..min(GZ - 1, max(ay, max(by, cy)).toInt() + 1)) for (i in max(0, min(ax, min(bx, cx)).toInt())..min(GX - 1, max(ax, max(bx, cx)).toInt() + 1)) { val s = ((i - ax) * (cy - ay) - (cx - ax) * (j - ay)) / m; val r = ((bx - ax) * (j - ay) - (i - ax) * (by - ay)) / m; if (s < -.02f || r < -.02f || s + r > 1.02f) continue; val y = p[a + 1] + (p[b + 1] - p[a + 1]) * s + (p[c + 1] - p[a + 1]) * r; val o = j * GX + i; if (y > f[o]) f[o] = y } }
        return Head(p, nor, f).also { synchronized(kept) { kept[key] = it } } }
    private fun normals(p: FloatArray, t: ShortArray): FloatArray { val o = FloatArray(p.size); for (q in 0 until t.size / 3) { val a = (t[q * 3].toInt() and 0xffff) * 3; val b = (t[q * 3 + 1].toInt() and 0xffff) * 3; val c = (t[q * 3 + 2].toInt() and 0xffff) * 3; val ux = p[b] - p[a]; val uy = p[b + 1] - p[a + 1]; val uz = p[b + 2] - p[a + 2]; val vx = p[c] - p[a]; val vy = p[c + 1] - p[a + 1]; val vz = p[c + 2] - p[a + 2]
            val x = uy * vz - uz * vy; val y = uz * vx - ux * vz; val z = ux * vy - uy * vx; for (i in intArrayOf(a, b, c)) { o[i] += x; o[i + 1] += y; o[i + 2] += z } }
        for (i in 0 until o.size / 3) { val l = max(1e-12f, sqrt(o[i * 3] * o[i * 3] + o[i * 3 + 1] * o[i * 3 + 1] + o[i * 3 + 2] * o[i * 3 + 2])); for (k in 0..2) o[i * 3 + k] /= l }; return o }

    /** The skin of a head, [fine] 0 to 2 from near to far; [tone] gives the colour from the place, how much of a lip, a hollow, a lid's edge and an ear it is. */
    fun skin(m: SMesh, h: Head, fine: Int, tone: (Float, Float, Float, Float, Float, Float, Float) -> Int) { val d = data ?: return; val t = d.tri[fine]; val p = h.p; val nor = if (fine == 0) h.nor else normals(p, t); val c = IntArray(d.n) { -1 }
        fun mark(i: Int, k: Int) = (d.marks[i * 4 + k].toInt() and 255) / 255f
        for (q in 0 until t.size / 3) { val a = t[q * 3].toInt() and 0xffff; val b = t[q * 3 + 1].toInt() and 0xffff; val e = t[q * 3 + 2].toInt() and 0xffff; val lip = (mark(a, 0) + mark(b, 0) + mark(e, 0)) > 1.6f
            for (i in intArrayOf(a, b, e)) { val o = i * 3; if (c[i] < 0) c[i] = tone(p[o], p[o + 1], p[o + 2], mark(i, 0), mark(i, 1), mark(i, 2), mark(i, 3)); m.v(p[o], p[o + 1], p[o + 2], nor[o], nor[o + 1], nor[o + 2], c[i], .5f + p[o] * 3.7f, p[o + 2] + p[o + 1] * .3f, if (lip) K.LIP else K.SKIN) } } }
    /** The lashes: a dark line along the lid and, where [long] is above 0, hairs that stand out from it. */
    fun lashes(m: SMesh, h: Head, c: Int, line: Float, long: Float) { val d = data ?: return; val l = d.lash; val p = h.p; fun at(a: Int, b: Int, t: Float, k: Int) = p[a * 3 + k] + (p[b * 3 + k] - p[a * 3 + k]) * t
        for (q in 0 until l.size / 4) { val a = l[q * 4].toInt() and 0xffff; val b = l[q * 4 + 1].toInt() and 0xffff; val e = l[q * 4 + 2].toInt() and 0xffff; val f = l[q * 4 + 3].toInt() and 0xffff; val up = p[f * 3 + 2] > p[a * 3 + 2] - .0002f; val w = if (up) line else line * .45f; val lift = .0004f
            fun v(x: Float, y: Float, z: Float) = m.v(x, y + lift, z, 0f, .95f, .3f, c, 0f, z, K.FLAT)
            if (w > 0f) { val x = floatArrayOf(at(a, f, w, 0), at(a, f, w, 1), at(a, f, w, 2), at(b, e, w, 0), at(b, e, w, 1), at(b, e, w, 2)); v(p[a * 3], p[a * 3 + 1], p[a * 3 + 2]); v(p[b * 3], p[b * 3 + 1], p[b * 3 + 2]); v(x[3], x[4], x[5]); v(p[a * 3], p[a * 3 + 1], p[a * 3 + 2]); v(x[3], x[4], x[5]); v(x[0], x[1], x[2]) }
            if (long > 0f) for (g in 0..1) { val s = .15f + .45f * g; val ln = long * (if (up) 1f else .5f); val x0 = at(a, b, s, 0); val y0 = at(a, b, s, 1); val z0 = at(a, b, s, 2); val x1 = at(a, b, s + .22f, 0); val y1 = at(a, b, s + .22f, 1); val z1 = at(a, b, s + .22f, 2); val tx = x0 + (at(f, e, s, 0) - x0) * ln; val ty = y0 + (at(f, e, s, 1) - y0) * ln; val tz = z0 + (at(f, e, s, 2) - z0) * ln; v(x0, y0, z0); v(x1, y1, z1); v(tx, ty, tz) } } }
    /** A hand that hangs from a wrist at ([x], [y], [z]), on the side [e]; as large as [s]. */
    fun hand(m: SMesh, e: Int, x: Float, y: Float, z: Float, s: Float, fine: Int, tone: (Float, Float) -> Int, k: Float) { val d = data ?: return; val p = FloatArray(d.hand.size) { d.hand[it] * s }; val t = d.hands[fine]; val nor = normals(p, t)
        for (q in t.indices) { val i = t[q].toInt() and 0xffff; val o = i * 3; m.v(x + p[o] * e, y + p[o + 1], z + p[o + 2], nor[o] * e, nor[o + 1], nor[o + 2], tone((d.handMarks[i * 2].toInt() and 255) / 255f, (d.handMarks[i * 2 + 1].toInt() and 255) / 255f), p[o] * 3.7f + p[o + 1] * 3f, z + p[o + 2], k) } }
}
