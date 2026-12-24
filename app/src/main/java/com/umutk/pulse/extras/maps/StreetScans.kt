package com.umutk.pulse.extras.maps

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Real things, photographed from all sides and made into models by Poly Haven (CC0), brought down to a few hundred corners each: map3d/scans.bin holds the shapes, map3d/scans.jpg their skins.
 * Whoever wants one says what to do without it, as [put] may answer that there is none.
 */
internal object StreetScans {
    /** Where the shapes come from; told once by whoever starts the game. */
    @Volatile var open: () -> ByteArray? = { null }
    private const val SIDE = 2048f
    private class Thing(val at: Int, val n: Int, val w: Float, val d: Float, val h: Float)
    private var data: ByteBuffer? = null
    private val all: Map<String, Thing> by lazy { val o = HashMap<String, Thing>(); runCatching { val b = ByteBuffer.wrap(open() ?: return@runCatching).order(ByteOrder.LITTLE_ENDIAN); data = b; var p = 2
        repeat(b.getShort(0).toInt()) { val l = b.get(p).toInt(); val name = String(ByteArray(l) { b.get(p + 1 + it) }); p += 1 + l; val n = b.getShort(p).toInt() and 0xffff; p += 2; var x = 0f; var y = 0f; var z = 0f
            for (i in 0 until n) { val q = p + i * 14; x = maxOf(x, Math.abs(b.getShort(q) / 8000f)); y = maxOf(y, Math.abs(b.getShort(q + 2) / 8000f)); z = maxOf(z, b.getShort(q + 4) / 8000f) }; o[name] = Thing(p, n, x * 2, y * 2, z); p += n * 14 } }; o }
    fun has(name: String) = name in all
    fun wide(name: String) = all[name]?.w ?: 1f
    fun deep(name: String) = all[name]?.d ?: 1f
    fun high(name: String) = all[name]?.h ?: 1f

    /** Puts [name] with its middle at [a],[e] and its foot at [h], its front looking away from the wall behind; [turn] by quarters, [sa], [se], [sh] stretch it. False when there is no such thing. */
    fun put(k: SKit, name: String, a: Float, e: Float, h: Float = 0f, tint: Int = 0xFFFFFF, size: Float = 1f, turn: Int = 0, sa: Float = 1f, se: Float = 1f, sh: Float = 1f): Boolean {
        val t = all[name] ?: return false; val b = data ?: return false; val g = if (turn == 0) k.at(a, e) else k.at(a, e, turn); val m = k.m; val st = m.style; m.style = 255; val fx = size * sa / 8000f; val fy = size * se / 8000f; val fz = size * sh / 8000f
        for (i in 0 until t.n) { val q = t.at + i * 14; val x = b.getShort(q) * fx; val y = b.getShort(q + 2) * fy; val nx = b.get(q + 6) / 127f; val ny = b.get(q + 7) / 127f
            m.v(g.x(x, y), g.y(x, y), g.z + h + b.getShort(q + 4) * fz, g.ux * nx - g.uy * ny, g.uy * nx + g.ux * ny, b.get(q + 8) / 127f, tint, (b.getShort(q + 10).toInt() and 0xffff) / 16f / SIDE, (b.getShort(q + 12).toInt() and 0xffff) / 16f / SIDE, K.SCAN) }
        m.style = st; return true }
    /** The same, made to be [w] wide. */
    fun fit(k: SKit, name: String, w: Float, a: Float, e: Float, h: Float = 0f, tint: Int = 0xFFFFFF, turn: Int = 0) = has(name) && put(k, name, a, e, h, tint, w / wide(name), turn)
}
