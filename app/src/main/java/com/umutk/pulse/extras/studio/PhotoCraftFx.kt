/*
 * Filter Gallery effects ported from PhotoCraft by Storytold (github.com/storytold/photocraft, crates/algo/src/artistic_fx.rs; MIT OR Apache-2.0):
 * Film Grain, Poster Edges, Watercolor, Palette Knife, Glowing Edges, Mosaic Tiles, Photocopy and Cutout, with their helpers (Kuwahara, Sobel, box-Gaussian,
 * value noise, the integer hash). Pixels are 0..1 floats, as in PhotoCraft.
 */
package com.umutk.pulse.extras.studio

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object PhotoCraftFx {
    class Fx(val key: String, val en: String, val tr: String)
    val ALL = listOf(
        Fx("filmGrain", "Film Grain", "Film greni"), Fx("posterEdges", "Poster Edges", "Poster kenarları"), Fx("watercolor", "Watercolor", "Suluboya"),
        Fx("paletteKnife", "Palette Knife", "Palet bıçağı"), Fx("glowingEdges", "Glowing Edges", "Parlayan kenarlar"), Fx("mosaicTiles", "Mosaic Tiles", "Mozaik"),
        Fx("photocopy", "Photocopy", "Fotokopi"), Fx("cutout", "Cutout", "Kesik kâğıt"),
    )

    private class Win(val w: Int, val h: Int, val r: FloatArray, val g: FloatArray, val b: FloatArray) {
        fun lum() = FloatArray(w * h) { .299f * r[it] + .587f * g[it] + .114f * b[it] }
    }

    private fun clamp01(v: Float) = v.coerceIn(0f, 1f)
    private fun smooth(e0: Float, e1: Float, x: Float): Float { if (abs(e1 - e0) < 1e-9f) return if (x >= e1) 1f else 0f; val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    private fun posterize(v: Float, levels: Float): Float { val l = max(levels - 1f, 1f); return (clamp01(v) * l).roundToInt() / l }

    private fun hash01(x: Int, y: Int, c: Int, seed: Int): Float {
        var h = (x * -0x725a4cb5) xor (y * -0x27e9c7bf) xor (c * -0x34e54ce1) xor (seed * -0x61c88647)
        h = (h xor (h ushr 15)) * 0x2c1b3c6d; h = (h xor (h ushr 12)) * 0x297a2d39; h = h xor (h ushr 15)
        return (h ushr 8) / 16777216f
    }
    private fun vnoise(x: Float, y: Float, seed: Int): Float {
        val ix = floor(x).toInt(); val iy = floor(y).toInt(); val tx = x - ix; val ty = y - iy
        val sx = tx * tx * (3 - 2 * tx); val sy = ty * ty * (3 - 2 * ty)
        fun h(a: Int, b: Int) = hash01(a, b, 0, seed)
        val top = h(ix, iy) + (h(ix + 1, iy) - h(ix, iy)) * sx; val bot = h(ix, iy + 1) + (h(ix + 1, iy + 1) - h(ix, iy + 1)) * sx
        return top + (bot - top) * sy
    }
    private fun fbm(x: Float, y: Float, seed: Int) = vnoise(x, y, seed) * .57f + vnoise(x * 2.03f, y * 2.03f, seed xor 0x51) * .29f + vnoise(x * 4.1f, y * 4.1f, seed xor 0xa3) * .14f

    /** A Gaussian of [sigma] as three box passes per axis. */
    private fun blur(p: FloatArray, w: Int, h: Int, sigma: Float) {
        if (sigma < .3f) return
        val n = 3; val wIdeal = sqrt(12f * sigma * sigma / n + 1); var wl = floor(wIdeal).toInt(); if (wl % 2 == 0) wl--
        val m = ((12 * sigma * sigma - n * wl * wl - 4 * n * wl - 3 * n) / (-4 * wl - 4)).roundToInt()
        val tmp = FloatArray(p.size)
        repeat(n) { i -> val r = ((if (i < m) wl else wl + 2) - 1) / 2; boxH(p, tmp, w, h, r); boxV(tmp, p, w, h, r) }
    }
    private fun boxH(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val k = 1f / (2 * r + 1)
        for (y in 0 until h) { val o = y * w; var acc = 0f
            for (x in -r..r) acc += src[o + x.coerceIn(0, w - 1)]
            for (x in 0 until w) { dst[o + x] = acc * k; acc += src[o + (x + r + 1).coerceAtMost(w - 1)] - src[o + (x - r).coerceAtLeast(0)] } }
    }
    private fun boxV(src: FloatArray, dst: FloatArray, w: Int, h: Int, r: Int) {
        val k = 1f / (2 * r + 1)
        for (x in 0 until w) { var acc = 0f
            for (y in -r..r) acc += src[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) { dst[y * w + x] = acc * k; acc += src[(y + r + 1).coerceAtMost(h - 1) * w + x] - src[(y - r).coerceAtLeast(0) * w + x] } }
    }
    private fun blur3(win: Win, s: Float) { blur(win.r, win.w, win.h, s); blur(win.g, win.w, win.h, s); blur(win.b, win.w, win.h, s) }

    private fun gradMag(p: FloatArray, w: Int, h: Int): FloatArray {
        fun at(x: Int, y: Int) = p[y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)]
        return FloatArray(w * h) { i -> val x = i % w; val y = i / w
            val gx = ((at(x + 1, y - 1) + 2 * at(x + 1, y) + at(x + 1, y + 1)) - (at(x - 1, y - 1) + 2 * at(x - 1, y) + at(x - 1, y + 1))) / 8f
            val gy = ((at(x - 1, y + 1) + 2 * at(x, y + 1) + at(x + 1, y + 1)) - (at(x - 1, y - 1) + 2 * at(x, y - 1) + at(x + 1, y - 1))) / 8f
            sqrt(gx * gx + gy * gy) }
    }

    /** The Kuwahara filter: each pixel takes the mean of the calmest of its four corner windows (the painterly flattening of several effects). */
    private fun kuwahara(win: Win, r: Int) {
        val h2 = max((r + 1) / 2, 1); val w = win.w; val h = win.h; val n = w * h
        val l = win.lum()
        val ch = arrayOf(win.r.copyOf(), win.g.copyOf(), win.b.copyOf(), l, FloatArray(n) { l[it] * l[it] })
        val tmp = FloatArray(n)
        ch.forEach { c -> boxH(c, tmp, w, h, h2); boxV(tmp, c, w, h, h2) }
        val o = h2
        for (y in 0 until h) for (x in 0 until w) {
            var best = Float.MAX_VALUE; var bi = 0
            for ((dx, dy) in arrayOf(-o to -o, o to -o, -o to o, o to o)) {
                val q = (y + dy).coerceIn(0, h - 1) * w + (x + dx).coerceIn(0, w - 1)
                val v = ch[4][q] - ch[3][q] * ch[3][q]
                if (v < best) { best = v; bi = q }
            }
            val i = y * w + x; win.r[i] = ch[0][bi]; win.g[i] = ch[1][bi]; win.b[i] = ch[2][bi]
        }
    }

    private inline fun each(win: Win, f: (Int, Float, Float, Float) -> Triple<Float, Float, Float>) {
        for (i in 0 until win.w * win.h) { val (a, b, c) = f(i, win.r[i], win.g[i], win.b[i]); win.r[i] = a; win.g[i] = b; win.b[i] = c }
    }

    /** [src] with the effect [key] at its default settings, at most [maxSide] px on its long side. */
    fun apply(src: Bitmap, key: String, maxSide: Int = 1600): Bitmap {
        val s = min(1f, maxSide.toFloat() / max(src.width, src.height))
        val bm = if (s < 1f) Bitmap.createScaledBitmap(src, (src.width * s).toInt(), (src.height * s).toInt(), true) else src
        val w = bm.width; val h = bm.height; val px = IntArray(w * h); bm.getPixels(px, 0, w, 0, 0, w, h)
        val win = Win(w, h, FloatArray(w * h) { (px[it] shr 16 and 255) / 255f }, FloatArray(w * h) { (px[it] shr 8 and 255) / 255f }, FloatArray(w * h) { (px[it] and 255) / 255f })
        when (key) {
            "filmGrain" -> { val grain = 4f / 20f
                each(win) { i, r, g, b -> val l = .299f * r + .587f * g + .114f * b; val n = (hash01(i % w, i / w, 0, 31) - .5f) * grain * .5f * (.3f + 2.8f * l * (1 - l)); Triple(r + n, g + n, b + n) } }
            "posterEdges" -> { val l = win.lum(); blur(l, w, h, .6f + 2 * .6f); val e = gradMag(l, w, h); val inten = .1f; val levels = 4f
                each(win) { i, r, g, b -> val ink = smooth(.015f, .06f, e[i] * (1 + inten * 3)) * (.55f + inten * .45f); Triple(posterize(r, levels) * (1 - ink), posterize(g, levels) * (1 - ink), posterize(b, levels) * (1 - ink)) } }
            "watercolor" -> { kuwahara(win, 4); val sh = .1f; val e = gradMag(win.lum(), w, h)
                each(win) { i, r, g, b -> val l = .299f * r + .587f * g + .114f * b
                    val k = 1 - clamp01(e[i] * (3 + sh * 8)) * .6f
                    fun f(v: Float) = clamp01((l + (v - l) * 1.2f) * k).pow(1.1f + sh * .6f)
                    Triple(f(r), f(g), f(b)) } }
            "paletteKnife" -> { kuwahara(win, 8); val levels = 2f + 3 * 3f
                each(win) { _, r, g, b -> Triple(posterize(r, levels) * .5f + r * .5f, posterize(g, levels) * .5f + g * .5f, posterize(b, levels) * .5f + b * .5f) } }
            "glowingEdges" -> { blur3(win, .3f + 5 * .25f)
                val er = gradMag(win.r, w, h); val eg = gradMag(win.g, w, h); val eb = gradMag(win.b, w, h)
                blur(er, w, h, .8f); blur(eg, w, h, .8f); blur(eb, w, h, .8f); val k = 2f + 6 * 1.2f
                each(win) { i, _, _, _ -> Triple(clamp01(er[i] * k), clamp01(eg[i] * k), clamp01(eb[i] * k)) } }
            "mosaicTiles" -> { val ts = 12f * max(1f, w / 800f); val gw = 3f; val lg = .9f
                fun edge(x: Float, y: Float): Float {
                    val jx = x + (vnoise(x / ts * .7f, y / ts * .7f, 221) - .5f) * ts * .3f; val jy = y + (vnoise(x / ts * .7f, y / ts * .7f, 222) - .5f) * ts * .3f
                    val u = ((jx % ts) + ts) % ts; val v = ((jy % ts) + ts) % ts; return min(min(u, ts - u), min(v, ts - v))
                }
                each(win) { i, r, g, b -> val fx = i % w + .5f; val fy = i / w + .5f
                    val grout = smooth(gw * .5f + .7f, gw * .5f - .3f, edge(fx, fy))
                    fun hgt(xx: Float, yy: Float) = smooth(gw * .5f, gw * .5f + 2.5f, edge(xx, yy))
                    val s = (hgt(fx - 1, fy - 1) - hgt(fx + 1, fy + 1)) * .35f
                    val l = .299f * r + .587f * g + .114f * b; val gc = clamp01(l * .5f + lg * .45f)
                    Triple(r * (1 + s) + (gc - r * (1 + s)) * grout, g * (1 + s) + (gc - g * (1 + s)) * grout, b * (1 + s) + (gc - b * (1 + s)) * grout) } }
            "photocopy" -> { val l = win.lum(); val bl = l.copyOf(); blur(bl, w, h, 1f + 7 * .5f); val dk = 8f / 50f
                each(win) { i, _, _, _ -> val hp = l[i] - bl[i]; val ink = clamp01(smooth(0f, .06f, -hp * (1 + dk * 8)) + smooth(.35f, .05f, l[i]) * dk * 1.5f); val v = 1 - ink; Triple(v, v, v) } }
            "cutout" -> { kuwahara(win, 3); blur3(win, 1f); val levels = 4f
                each(win) { _, r, g, b -> Triple(posterize(r, levels), posterize(g, levels), posterize(b, levels)) } }
        }
        // the picture's own alpha is kept: a see-through layer stays see-through (it turned white)
        val out = IntArray(w * h) { i -> (px[i] and -0x1000000) or ((clamp01(win.r[i]) * 255).roundToInt() shl 16) or ((clamp01(win.g[i]) * 255).roundToInt() shl 8) or (clamp01(win.b[i]) * 255).roundToInt() }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    @Suppress("unused") private fun fbmUse(x: Float, y: Float) = fbm(x, y, 1)
}
