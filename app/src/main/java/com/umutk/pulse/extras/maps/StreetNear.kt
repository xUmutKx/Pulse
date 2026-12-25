package com.umutk.pulse.extras.maps

import kotlin.math.floor
import kotlin.math.sqrt

/** The length of x, y. The library's own takes care of numbers no town has and is many times slower; it was asked thousands of times for every picture. */
internal fun hypot(x: Float, y: Float): Float = sqrt(x.toDouble() * x + y.toDouble() * y).toFloat()
internal fun hypot(x: Double, y: Double): Double = sqrt(x * x + y * y)

/** What lies in which square of the town, [cell] metres wide: numbers by square, without a single object made when it is asked. */
internal class SCells(private val cell: Float) {
    private var keys = LongArray(256); private var lists = arrayOfNulls<IntArray>(256); private var full = 0
    private fun key(i: Int, j: Int) = (i.toLong() shl 32) xor (j.toLong() and 0xffffffffL)
    private fun slot(k: Long, mask: Int): Int { val h = k * -7046029254386353131L; return (h xor (h ushr 32)).toInt() and mask }
    private fun place(k: Long): Int { val m = keys.size - 1; var s = slot(k, m); while (lists[s] != null && keys[s] != k) s = (s + 1) and m; return s }
    fun of(v: Float) = floor(v / cell).toInt()
    fun add(i: Int, j: Int, what: Int) {
        if (full * 2 >= keys.size) { val k0 = keys; val l0 = lists; keys = LongArray(k0.size * 2); lists = arrayOfNulls(k0.size * 2); for (q in l0.indices) l0[q]?.let { val s = place(k0[q]); keys[s] = k0[q]; lists[s] = it } }
        val k = key(i, j); val s = place(k); var l = lists[s]; if (l == null) { l = IntArray(8); keys[s] = k; full++ }
        // the first number tells how many follow it
        if (l[0] + 1 == l.size) l = l.copyOf(l.size * 2); l[++l[0]] = what; lists[s] = l
    }
    /** What lies in the square of x, y: how many at 0, then each; null where there is nothing. */
    fun find(x: Float, y: Float): IntArray? = lists[place(key(of(x), of(y)))]
}

/** Who is close by, among those that move: laid out anew for each step, squares of [cell] metres that come round again every 32. */
internal class SRound(private val cell: Float) {
    private val head = IntArray(1024); private var next = IntArray(256)
    fun at(v: Float) = floor(v / cell).toInt()
    fun clear(n: Int) { head.fill(-1); if (next.size < n) next = IntArray(n + n / 2) }
    fun put(i: Int, x: Float, y: Float) { val s = (at(x) and 31) * 32 + (at(y) and 31); next[i] = head[s]; head[s] = i }
    /** Everyone in the square of x, y and the eight round it; some may be far off, a round further. */
    inline fun each(x: Float, y: Float, one: (Int) -> Unit) { val i = at(x); val j = at(y); for (a in i - 1..i + 1) for (b in j - 1..j + 1) { var k = first(a, b); while (k >= 0) { val after = after(k); one(k); k = after } } }
    fun first(a: Int, b: Int) = head[(a and 31) * 32 + (b and 31)]
    fun after(k: Int) = next[k]
}
