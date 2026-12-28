package com.umutk.pulse.extras.maps

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.Inflater
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** How far one sees, by the player's choice (0 near, 1 normal, 2 far, 3 very far): where small things, things and trees end, how far the town goes on, and how thin the air is. */
internal object SView {
    val props = floatArrayOf(95f, 125f, 150f, 175f, 175f, 175f); val trees = floatArrayOf(85f, 115f, 140f, 165f, 165f, 165f); val town = floatArrayOf(420f, 700f, 1050f, 1500f, 2100f, 2800f); val air = floatArrayOf(.8f, 1.1f, 1.7f, 2.6f, 3.6f, 4.8f)
    /** How far from its middle a piece of town is whole: what is seen of things, and what is driven before the next piece is there. */
    const val REACH = 250f; const val FINE = 62f; const val GRASS = 60f
}

// ------------------------------------------------------------ hills

/** The lie of the land round a piece of town: heights on a net of [STEP] metres, straight in between; the shader lifts everything by the same net. */
internal class SHills(val ox: Float, val oy: Float, val h: FloatArray) {
    fun at(x: Float, y: Float): Float { val gx = ((x - ox) / STEP).coerceIn(0f, N - 1.001f); val gy = ((y - oy) / STEP).coerceIn(0f, N - 1.001f); val i = gx.toInt(); val j = gy.toInt(); val f = gx - i; val g = gy - j; val o = j * N + i; return (h[o] * (1 - f) + h[o + 1] * f) * (1 - g) + (h[o + N] * (1 - f) + h[o + N + 1] * f) * g }
    val x1 get() = ox + (N - 1) * STEP; val y1 get() = oy + (N - 1) * STEP
    companion object { const val N = 18; const val STEP = 80f; val NONE = SHills(-680f, -680f, FloatArray(N * N)) }
}

/** Real heights (the open Terrain Tiles, metres in the colours of a picture), kept on the phone; flat where there are none. */
internal class SRelief(private val dir: File?, private val lat0: Double, private val lon0: Double) {
    private val kx = 111320.0 * cos(Math.toRadians(lat0)); private val tiles = HashMap<Long, FloatArray?>(); private val nodes = HashMap<Long, Float>()
    /** Whether there is a map of heights at all; asked once, so the ground never changes under the player. */
    val real: Boolean = dir != null && (0..1).all { tile(if (it == 0) 12 else 10, px(0f, 0f, if (it == 0) 12 else 10)) != null }
    private fun px(x: Float, y: Float, z: Int): Pair<Double, Double> { val n = 256.0 * (1 shl z); val r = Math.toRadians(lat0 + y / 110540.0); return ((lon0 + x / kx) + 180) / 360 * n to (1 - ln(tan(r) + 1 / cos(r)) / PI) / 2 * n }
    private fun tile(z: Int, p: Pair<Double, Double>): FloatArray? = tile(z, floor(p.first / 256).toInt(), floor(p.second / 256).toInt())
    private fun tile(z: Int, x: Int, y: Int): FloatArray? = tiles.getOrPut((z.toLong() shl 48) or (x.toLong() shl 24) or y.toLong()) { val f = File(File(dir, "relief").apply { mkdirs() }, "${z}_${x}_$y.png")
        runCatching { if (!f.exists()) { val c = URL("https://s3.amazonaws.com/elevation-tiles-prod/terrarium/$z/$x/$y.png").openConnection() as HttpURLConnection; try { c.connectTimeout = 4000; c.readTimeout = 6000; if (c.responseCode != 200) throw java.io.IOException("HTTP"); val b = c.inputStream.use { it.readBytes() }; val t = File(f.path + ".new"); t.writeBytes(b); t.renameTo(f) } finally { c.disconnect() } }; read(f.readBytes()) }.getOrElse { f.delete(); null } }
    private fun raw(x: Double, y: Double, z: Int): Float { val i = floor(x).toInt(); val j = floor(y).toInt(); val t = tile(z, i shr 8, j shr 8) ?: return if (z > 10) raw(x / 4, y / 4, 10) else 0f; return max(0f, t[(j and 255) * 256 + (i and 255)]) }
    // a great building stands on level ground: the coarse heights ran a hillside through it, and it stood on a plinth as high as a house
    private class Level(val m: SFamed, val x: Float, val y: Float, val g: FloatArray) { var z = Float.NaN }
    private val levels by lazy { StreetMarks.near(lat0, lon0, 30_000.0).mapNotNull { m -> m.ground?.takeIf { it[2] > 14f || it[3] > 14f }?.let { Level(m, ((m.lon - lon0) * kx).toFloat(), ((m.lat - lat0) * 110540.0).toFloat(), it) } } }
    private fun levelled(x: Float, y: Float, was: Float): Float { var h = was; for (q in levels) { val dx = x - q.x; val dy = y - q.y; if (abs(dx) + abs(dy) > 420f) continue; val g = q.g; val o = max(0f, max(abs(q.m.ix(dx, dy) - g[0]) - g[2], abs(q.m.iy(dx, dy) - g[1]) - g[3])); if (o >= 115f) continue
            if (q.z.isNaN()) { val l = ArrayList<Float>(); var sea = false; for (a in -2..2) for (b in -2..2) { val e = g[0] + a * g[2] / 2; val f = g[1] + b * (g[3] / 2 + 8f); val (px, py) = px(q.x + q.m.ex(e, f), q.y + q.m.ey(e, f), 12); val r = raw(px, py, 12); if (r < .4f) sea = true; l += r }; l.sort(); q.z = if (sea) min(l[12], 2.4f).coerceAtLeast(1.6f) else l[12] }
            h += (q.z - h) * (1f - ((o - 80f) / 35f).coerceIn(0f, 1f)) }
        // so does a house of a pack, whose ways in lie on several sides
        for (q in plans) { val dx = x - q.x; val dy = y - q.y; if (abs(dx) + abs(dy) > 420f) continue; val u = dx * q.h.ux + dy * q.h.uy; val v = -dx * q.h.uy + dy * q.h.ux; val o = max(0f, max(abs(u - q.mu) - q.ru, abs(v - q.mv) - q.rv)); if (o >= 105f) continue
            if (q.z.isNaN()) { val l = ArrayList<Float>(); for (a in -2..2) for (b in -2..2) { val e = q.mu + a * q.ru / 2; val f = q.mv + b * q.rv / 2; val (px, py) = px(q.h.wx(q.x, e, f), q.h.wy(q.y, e, f), 12); l += raw(px, py, 12) }; l.sort(); q.z = l[12] }
            h += (q.z - h) * (1f - ((o - 75f) / 30f).coerceIn(0f, 1f)) }; return h }
    private class Plan(val h: StreetPack.House, val x: Float, val y: Float) { var z = Float.NaN; val mu = (h.ring.indices.filter { it % 2 == 0 }.let { l -> l.minOf { h.ring[it] } + l.maxOf { h.ring[it] } }) / 2; val mv = (h.ring.indices.filter { it % 2 == 1 }.let { l -> l.minOf { h.ring[it] } + l.maxOf { h.ring[it] } }) / 2; val ru = h.ring.indices.filter { it % 2 == 0 }.maxOf { h.ring[it] } - mu; val rv = h.ring.indices.filter { it % 2 == 1 }.maxOf { h.ring[it] } - mv }
    private val plans by lazy { StreetPack.near(lat0, lon0, 30_000f).flatMap { it.houses }.map { Plan(it, ((it.lon - lon0) * kx).toFloat(), ((it.lat - lat0) * 110540.0).toFloat()) } }
    /** The height at a crossing of the net, smoothed over its neighbourhood; the sea is flat. */
    @Synchronized fun node(ix: Int, iy: Int): Float { if (!real) return 0f; return nodes.getOrPut((ix.toLong() shl 32) xor (iy.toLong() and 0xffffffffL)) { val (x, y) = px(ix * SHills.STEP, iy * SHills.STEP, 12); if (raw(x, y, 12) < .4f) return@getOrPut 0f; var s = 0f; var w = 0f; for (a in -2..2) for (b in -2..2) { val q = 1f / (1 + a * a + b * b); s += raw(x + a, y + b, 12) * q; w += q }; levelled(ix * SHills.STEP, iy * SHills.STEP, s / w) } }
    fun net(cx: Float, cy: Float): SHills { val n = SHills.N; val i0 = Math.round(cx / SHills.STEP) - n / 2; val j0 = Math.round(cy / SHills.STEP) - n / 2; return SHills(i0 * SHills.STEP, j0 * SHills.STEP, FloatArray(n * n) { node(i0 + it % n, j0 + it / n) }) }
    /** The height anywhere, on the same net. */
    fun at(x: Float, y: Float): Float { val gx = x / SHills.STEP; val gy = y / SHills.STEP; val i = floor(gx).toInt(); val j = floor(gy).toInt(); val f = gx - i; val g = gy - j; return (node(i, j) * (1 - f) + node(i + 1, j) * f) * (1 - g) + (node(i, j + 1) * (1 - f) + node(i + 1, j + 1) * f) * g }
    /** The height far away, off the coarse map; below 0 is sea. */
    @Synchronized fun far(x: Float, y: Float): Float { if (!real) return 0f; val (a, b) = px(x, y, 10); var s = 0f; for (i in -1..1) for (j in -1..1) s += raw(a + i, b + j, 10); return if (raw(a, b, 10) <= 0f) -1f else s / 9 }
    companion object {
        @Volatile private var last: Pair<String, SRelief>? = null
        fun of(dir: File?, lat0: Double, lon0: Double): SRelief { val k = "$lat0,$lon0,${StreetPack.stamp}"; last?.let { if (it.first == k) return it.second }; return SRelief(dir, lat0, lon0).also { if (dir != null) last = k to it } }
        /** A picture of 256 by 256 in plain red, green and blue, as metres. */
        fun read(b: ByteArray): FloatArray { var p = 8; val inf = Inflater(); var bpp = 3; val raw = ByteArray(256 * (256 * 4 + 1)); var n = 0
            fun int(o: Int) = (b[o].toInt() and 255 shl 24) or (b[o + 1].toInt() and 255 shl 16) or (b[o + 2].toInt() and 255 shl 8) or (b[o + 3].toInt() and 255)
            while (p + 8 < b.size) { val l = int(p); val t = String(b, p + 4, 4, Charsets.US_ASCII); val o = p + 8; if (t == "IHDR") { require(int(o) == 256 && int(o + 4) == 256 && b[o + 8].toInt() == 8 && b[o + 12].toInt() == 0); bpp = if (b[o + 9].toInt() == 6) 4 else { require(b[o + 9].toInt() == 2); 3 } }
                if (t == "IDAT") { inf.setInput(b, o, l); while (!inf.needsInput() && !inf.finished() && n < raw.size) { val r = inf.inflate(raw, n, raw.size - n); if (r == 0) break; n += r } }; p = o + l + 4 }
            inf.end(); val w = 256 * bpp; require(n >= 256 * (w + 1)); val up = ByteArray(w); val out = FloatArray(65536)
            for (y in 0 until 256) { val o = y * (w + 1); val f = raw[o].toInt(); for (x in 0 until w) { val i = o + 1 + x; val a = if (x >= bpp) raw[i - bpp].toInt() and 255 else 0; val u = up[x].toInt() and 255; val c = if (x >= bpp && y > 0) raw[i - bpp - w - 1].toInt() and 255 else 0
                    raw[i] = (raw[i] + when (f) { 0 -> 0; 1 -> a; 2 -> u; 3 -> (a + u) / 2; else -> { val q = a + u - c; val pa = abs(q - a); val pb = abs(q - u); val pc = abs(q - c); if (pa <= pb && pa <= pc) a else if (pb <= pc) u else c } }).toByte() }
                System.arraycopy(raw, o + 1, up, 0, w); for (x in 0 until 256) { val i = o + 1 + x * bpp; out[y * 256 + x] = (raw[i].toInt() and 255) * 256f + (raw[i + 1].toInt() and 255) + (raw[i + 2].toInt() and 255) / 256f - 32768f } }
            return out }
    }
}

// ------------------------------------------------------------ what lies where

/** A picture of the ground from above, one byte for a square of [step] metres. */
internal class SLay(val cx: Float, val cy: Float, val step: Float, val n: Int) { val a = ByteArray(n * n); val x0 = cx - n * step / 2; val y0 = cy - n * step / 2
    fun at(x: Float, y: Float): Int { val i = floor((x - x0) / step).toInt(); val j = floor((y - y0) / step).toInt(); return if (i < 0 || j < 0 || i >= n || j >= n) 0 else a[j * n + i].toInt() }
    fun set(x: Float, y: Float, v: Int) { val i = floor((x - x0) / step).toInt(); val j = floor((y - y0) / step).toInt(); if (i in 0 until n && j in 0 until n) a[j * n + i] = v.toByte() }
    fun fill(p: FloatArray, v: Int) { val m = p.size / 2; var lo = 1e9f; var hi = -1e9f; for (i in 0 until m) { lo = min(lo, p[i * 2 + 1]); hi = max(hi, p[i * 2 + 1]) }; val xs = FloatArray(m)
        for (j in max(0, floor((lo - y0) / step).toInt())..min(n - 1, floor((hi - y0) / step).toInt())) { val y = y0 + (j + .5f) * step; var k = 0; var q = m - 1; for (i in 0 until m) { val yi = p[i * 2 + 1]; val yq = p[q * 2 + 1]; if ((yi > y) != (yq > y)) xs[k++] = p[i * 2] + (p[q * 2] - p[i * 2]) * (y - yi) / (yq - yi); q = i }
            java.util.Arrays.sort(xs, 0, k); var i = 0; while (i + 1 < k) { val s = max(0, Math.ceil(((xs[i] - x0) / step - .5f).toDouble()).toInt()); val e = min(n - 1, floor((xs[i + 1] - x0) / step - .5f).toInt()); for (g in s..e) a[j * n + g] = v.toByte(); i += 2 } } }
    fun line(p: FloatArray, r: Float, v: Int) { for (i in 0 until p.size / 2 - 1) seg(p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3], r, v) }
    fun seg(ax: Float, ay: Float, bx: Float, by: Float, r: Float, v: Int) { val i0 = max(0, floor((min(ax, bx) - r - x0) / step).toInt()); val i1 = min(n - 1, floor((max(ax, bx) + r - x0) / step).toInt()); val j0 = max(0, floor((min(ay, by) - r - y0) / step).toInt()); val j1 = min(n - 1, floor((max(ay, by) + r - y0) / step).toInt())
        for (j in j0..j1) for (i in i0..i1) if (StreetShapes.dist(x0 + (i + .5f) * step, y0 + (j + .5f) * step, ax, ay, bx, by) < r) a[j * n + i] = v.toByte() }
    /** Whether everything within [r] metres has the value [v]. */
    fun all(x: Float, y: Float, r: Float, v: Int): Boolean { val i0 = floor((x - r - x0) / step).toInt(); val i1 = floor((x + r - x0) / step).toInt(); val j0 = floor((y - r - y0) / step).toInt(); val j1 = floor((y + r - y0) / step).toInt(); if (i0 < 0 || j0 < 0 || i1 >= n || j1 >= n) return false; for (j in j0..j1) for (i in i0..i1) if (a[j * n + i].toInt() != v) return false; return true }
}
/** What grows on a piece of ground. */
internal object G { const val NONE = 0; const val LAWN = 1; const val MEADOW = 2; const val WHEAT = 3; const val SUN = 4; const val STUBBLE = 5; const val GREEN = 6; const val RAPE = 7; const val PLOUGH = 8; const val WOOD = 9; const val SCRUB = 10; const val WEEDS = 11; const val ROWS = 12; const val REED = 13 }

/** The fields of open country where the map has none drawn: blocks of long strips, each with its crop, the same on every visit. */
internal class SFields(lat0: Double, lon0: Double) {
    /** The start point in metres of the whole world, so what is decided by place stays there whichever point the visit begins at. */
    val gx = lon0 * 111320.0 * cos(Math.toRadians(Math.round(lat0 * 2) / 2.0)); val gy = lat0 * 110540.0
    private val turn = StreetShapes.rnd(floor(lat0 * 10).toInt(), floor(lon0 * 10).toInt()) * 1.2f - .6f; val c = cos(turn); val s = sin(turn); private val u0 = gx * c + gy * s; private val v0 = -gx * s + gy * c
    fun u(x: Float, y: Float) = (u0 + x * c + y * s); fun v(x: Float, y: Float) = (v0 - x * s + y * c)
    fun x(u: Double, v: Double): Float { val a = u - u0; val b = v - v0; return (a * c - b * s).toFloat() }; fun y(u: Double, v: Double): Float { val a = u - u0; val b = v - v0; return (a * s + b * c).toFloat() }
    fun hash(x: Float, y: Float, cell: Float) = StreetShapes.mix(floor((gx + x) / cell).toInt(), floor((gy + y) / cell).toInt())
    fun strips(bu: Int, bv: Int) = 2 + StreetShapes.mix(bu * 3 + 1, bv * 5 + 2) % 3
    fun id(bu: Int, bv: Int, k: Int) = StreetShapes.mix(bu * 31 + k * 7, bv * 17 + 3)
    fun crop(id: Int): Int { val q = id / 11 % 100; return if (q < 25) G.WHEAT else if (q < 48) G.SUN else if (q < 60) G.STUBBLE else if (q < 74) G.PLOUGH else if (q < 86) G.GREEN else if (q < 90) G.RAPE else G.MEADOW }
    /** The crop of the strip a place lies in. */
    fun at(x: Float, y: Float): Int { val a = u(x, y); val b = v(x, y); val bu = floor(a / BU).toInt(); val bv = floor(b / BV).toInt(); val n = strips(bu, bv); return crop(id(bu, bv, ((b - bv * BV) / BV * n).toInt().coerceIn(0, n - 1))) }
    companion object { const val BU = 260.0; const val BV = 180.0; const val SEG = 26.0
        val TINT = mapOf(G.WHEAT to 0xC9A64E, G.SUN to 0x7E8A3A, G.STUBBLE to 0xC8B27A, G.GREEN to 0x5E8A3C, G.RAPE to 0xC9BE3A, G.PLOUGH to 0x7A5C42, G.MEADOW to 0x7C9450) }
}

// ------------------------------------------------------------ trees

/** The trees one meets, each made once and drawn wherever one stands; far away a simple crown takes its place. */
internal object StreetTrees {
    const val STRIDE = 5; const val CYPRESS = 8; const val PINE = 9; const val PALM = 10; const val PALM2 = 11; const val POPLAR = 12; const val OLIVE = 13; const val PLANE = 14; const val FRUIT = 15; const val BIRCH = 16; const val CHERRY = 17; /** The plum with dark red leaves that lines the streets of Thrace. */ const val PLUM = 18; const val COUNT = 19
    private val seeds = intArrayOf(172, 177, 190, 199, 212, 442, 403, 421); private val high = floatArrayOf(6f, 7f, 5.5f, 6.5f, 6f, 5f, 7f, 5.6f, 7f, 8f, 5f, 6f, 11f, 3.4f, 9.5f, 3.2f, 8.5f, 5f, 4.6f)
    fun height(v: Int) = high[v]
    /** Each kind twice: as seen close by, then plainer. Made once, away from the drawing. */
    val all: Array<SMesh> by lazy { Array(COUNT * 2) { model(it / 2, it % 2 == 0) } }
    fun model(v: Int, near: Boolean): SMesh = SMesh(1 shl 12).apply { val h = high[v]
        when (v) { CYPRESS -> if (near) StreetShapes.conifer(this, 0f, 0f, h, 9, true) else cone(this, 0f, 0f, h, .16f, 0x35563A); PINE -> if (near) StreetShapes.conifer(this, 0f, 0f, h, 18, false) else cone(this, 0f, 0f, h, .27f, 0x3B6440); PALM -> StreetShapes.palm(this, 0f, 0f, h, 4); PALM2 -> StreetShapes.palm(this, 0f, 0f, h, 9)
            // a tall column of leaf round a dark heart, as they stand along the fields
            POPLAR -> { val c = 0x5E8A44; limb(0f, 0f, 0f, 0f, 0f, h * .9f, .17f, .17f, .02f, .02f, 7, 0x6E5F4C, K.BARK, false); if (near) { val r = h * .10f; style = 7; ball(0f, 0f, h * .54f, r * .72f, r * .72f, h * .40f, (c shr 1) and 0x7F7F7F, K.FLAT, 9, 9); style = 0; for (i in 0 until 4) { val a = i * 1.7f; with(StreetShapes) { leaves(cos(a) * r * .22f, sin(a) * r * .22f, h * (.50f + i * .035f), r * (1.02f - i * .07f), h * (.43f - i * .03f), 110, h * .034f, StreetWorld.shade(c, .92f + i * .08f), 61 + i) } }; style = 255 } else ball(0f, 0f, h * .54f, h * .115f, h * .115f, h * .44f, c, K.LEAF, 8, 7) }
            OLIVE -> { StreetShapes.tree(this, 0f, 0f, h, 638, near); tint(.95f, .98f, 1.35f) }; PLANE -> { StreetShapes.tree(this, 0f, 0f, h, 630, near); tint(1.05f, 1.08f, .9f) }; FRUIT -> { StreetShapes.tree(this, 0f, 0f, h, 608, near); val r = SMesh(); for (i in 0 until 14) { val a = i * 2.4f; val q = .55f + i % 3 * .12f; ball(cos(a) * q, sin(a) * q, h * (.48f + i % 5 * .08f), .06f, .06f, .06f, if (i % 2 == 0) 0xD8402F else 0xE07A2A, K.FLAT, 5, 3) }; add(r) }
            BIRCH -> { StreetShapes.tree(this, 0f, 0f, h, 232, near); tint(1.12f, 1.10f, .92f); for (i in 0 until n / SMesh.STRIDE) { val o = i * SMesh.STRIDE; a[o] = (Float.fromBits(a[o]) * .72f).toRawBits(); a[o + 1] = (Float.fromBits(a[o + 1]) * .72f).toRawBits(); if (Float.fromBits(a[o + 7]) == K.BARK) { val w = if ((Float.fromBits(a[o + 2]) * 5).toInt() % 4 == 1) 0x9A968E else 0xE6E3DA; a[o + 4] = (a[o + 4] and 0xff000000.toInt()) or (w shr 16 and 255) or (w and 0xff00) or (w and 255 shl 16) } } }
            CHERRY -> StreetShapes.tree(this, 0f, 0f, h, 972, near); PLUM -> { StreetShapes.tree(this, 0f, 0f, h, 608, near); tint(.74f, .26f, .52f) }
            else -> StreetShapes.tree(this, 0f, 0f, h, seeds[v], near) } }
    /** What grows along the streets of a land, from the draw [q]; -1 what grows everywhere. [warm]: palms stand the winter. */
    fun local(land: StreetCulture.Land, q: Int, lat: Double, sea: Boolean): Int { val k = q / 7 % 20; val hot = kotlin.math.abs(lat) < 25.0
        return when (land) { StreetCulture.Land.NORTH -> if (k < 8) BIRCH else if (k < 13) PINE else -1; StreetCulture.Land.JAPAN -> if (k < 6) CHERRY else if (k < 9) PINE else if (hot && k < 14) PALM else -1; StreetCulture.Land.ARAB -> if (k < 9) PALM else if (k < 12) OLIVE else if (k < 14) CYPRESS else -1
            StreetCulture.Land.ITALY, StreetCulture.Land.IBERIA -> if (k < 4) PINE else if (k < 7) CYPRESS else if (k < 10) OLIVE else if (k < 13) PLANE else if (sea && k < 17) PALM else -1; StreetCulture.Land.FRANCE -> if (k < 9) PLANE else if (k < 12) POPLAR else -1; StreetCulture.Land.BRITAIN -> if (k < 8) PLANE else if (k < 10) BIRCH else -1; StreetCulture.Land.GERMAN -> if (k < 4) BIRCH else if (k < 7) PLANE else if (k < 9) PINE else -1
            StreetCulture.Land.INDIA, StreetCulture.Land.AFRICA -> if (k < (if (hot) 7 else 3)) PALM else if (k < 9) PALM2 else -1; StreetCulture.Land.LATIN -> if (hot && k < 9) (if (k % 2 == 0) PALM else PALM2) else if (k < 4) PALM else -1; StreetCulture.Land.EASTASIA -> if (hot && k < 9) PALM else if (k < 3) CHERRY else if (k < 8) PLANE else -1; StreetCulture.Land.AMERICA -> if (lat < 35.0 && k < 9) PALM else if (lat > 44.0 && k < 6) PINE else if (k < 8 && lat > 38.0) BIRCH else -1; else -> -1 } }
    private fun SMesh.tint(r: Float, g: Float, b: Float) { for (i in 0 until n / SMesh.STRIDE) { val o = i * SMesh.STRIDE + 4; val c = a[o]; if (Float.fromBits(a[o + 3]) != K.LEAF) continue; a[o] = min(255, ((c and 255) * r).toInt()) or (min(255, ((c shr 8 and 255) * g).toInt()) shl 8) or (min(255, ((c shr 16 and 255) * b).toInt()) shl 16) or (c and 0xff000000.toInt()) } }
    /** A crown that narrows to its top: a dark core and a skin of leaf whose pattern is measured in metres, ragged at the rim. */
    private fun cone(m: SMesh, x: Float, y: Float, h: Float, w: Float, c: Int) { val r = h * w; val d = (c shr 1) and 0x7F7F7F; m.limb(x, y, 0f, x, y, h * .2f, .12f, .12f, .12f, .12f, 5, 0x5A4636, K.WOOD, false); m.limb(x, y, h * .12f, x, y, h * .97f, r * .7f, r * .7f, .02f, .02f, 7, d, K.FLAT, false); val n = 8; val lv = 4
        for (i in 0 until lv) { val f0 = i / lv.toFloat(); val f1 = (i + 1.35f) / lv; val z0 = h * (.1f + .88f * f0); val z1 = min(h, h * (.1f + .88f * f1)); val r0 = r * (1.08f - f0); val r1 = r * max(.03f, .74f - f1 * .74f)
            for (j in 0 until n) { val a = (j + i * .5f) * 6.2832f / n; val b = a + 6.2832f / n; val u0 = j * 1.6f + i * 5; val u1 = u0 + 1.6f; val v1 = hypot(r0 - r1, z1 - z0) * 1.3f; val s = StreetWorld.shade(c, .82f + .1f * i + (j % 3) * .05f); fun p(q: Float, a: Float, z: Float, u: Float, v: Float) = m.v(x + cos(a) * q, y + sin(a) * q, z, cos(a) * .85f, sin(a) * .85f, .5f, s, u, v, K.LEAF)
                p(r0, a, z0, u0, 0f); p(r0, b, z0, u1, 0f); p(r1, b, z1, u1, v1); p(r0, a, z0, u0, 0f); p(r1, b, z1, u1, v1); p(r1, a, z1, u0, v1) } } }
    /** The simple shape of a tree seen from afar. */
    fun blob(m: SMesh, x: Float, y: Float, size: Float, v: Int) { val h = high[v] * size
        when (v) { CYPRESS -> cone(m, x, y, h, .14f, 0x35563A); PINE -> cone(m, x, y, h, .25f, 0x3B6440); PALM, PALM2 -> { m.wall(x - .15f, y, x + .15f, y, 0f, h, 0x7A6148); m.ball(x, y, h, 1.5f * size, 1.5f * size, .5f * size, 0x5F8F46, K.LEAF, 6, 2) }
            POPLAR -> m.ball(x, y, h * .55f, h * .13f, h * .13f, h * .45f, 0x4F7F3A, K.LEAF, 6, 4)
            else -> { val c = when (v) { OLIVE -> 0x7F9478; PLANE -> 0x74984A; FRUIT -> 0x5C8A3E; BIRCH -> 0x86A650; CHERRY -> 0xE7B4C6; PLUM -> 0x5A2230; else -> StreetShapes.GREENS[seeds[v] % 4] }; val r = h * (if (v == PLANE || v == 2) .38f else if (v == BIRCH) .22f else .31f); val bark = if (v == BIRCH) 0xDEDBD2 else 0x6B5642; m.wall(x - .13f, y, x + .13f, y, 0f, h * .42f, bark, K.WOOD); m.wall(x, y - .13f, x, y + .13f, 0f, h * .42f, bark, K.WOOD); m.ball(x, y, h * .66f, r, r, h * .34f, c, K.LEAF, 6, 3) } } }
}

// ------------------------------------------------------------ grass and crops

/** The grass, crops and weeds round the player, made square by square as one goes: it hangs on the place alone, so a new piece of town changes nothing in it. */
internal object StreetCarpet {
    const val CELL = 8f; const val SIDE = 18; const val MAX = 1540; private val mix = StreetShapes::mix
    private val GREENS = intArrayOf(0x6C9440, 0x7FA64B, 0x5A8538, 0x8DAA55)
    /** The square [ix], [iy] into [m] (emptied first); its corners come in no order of place, so the first part of them is a thinner lawn. */
    fun make(w: SWorld, ix: Int, iy: Int, m: SMesh) { m.n = 0; val soil = w.soil ?: return; val x0 = ix * CELL; val y0 = iy * CELL; var any = false; for (j in 0 until 4) for (i in 0 until 4) if (soil.at(x0 + i * 2 + 1, y0 + j * 2 + 1) != 0) any = true; if (!any) return
        val f = w.fields; for (i in 0 until 128) { val q = mix(ix * 131 + i, iy * 57 + 9); var x = x0 + (q % 997) / 997f * CELL; var y = y0 + (q / 997 % 991) / 991f * CELL; val g = soil.at(x, y); if (g == 0) continue; val r = (mix(q, 7) % 1000) / 1000f; val a = (mix(q, 3) % 628) / 100f
            when (g) {
                G.LAWN -> tuft(m, x, y, a, .13f + .10f * r, .42f, q, if (q % 9 == 0) 20 + q / 9 % 3 * 90 else 255)
                G.MEADOW -> tuft(m, x, y, a, .30f + .34f * r, .46f, q, if (q % 5 == 0) 20 + q / 5 % 3 * 90 else 255)
                G.WEEDS -> if (StreetWorld.green(x, y) > .42f && i < 80) tuft(m, x, y, a, .12f + .2f * r, .36f, q, if (q % 13 == 0) 20 + q / 13 % 3 * 90 else 255)
                G.SCRUB -> if (i < 70) tuft(m, x, y, a, .35f + .45f * r, .5f, q, 255)
                G.WOOD -> if (i < 46) tuft(m, x, y, a, .16f + .3f * r, .4f, q, 255)
                G.REED -> stalks(m, x, y, a, 1.3f + .8f * r, .5f, 0x8C9A56, q)
                G.ROWS -> if (i < 50) tuft(m, x, y, a, .12f + .12f * r, .36f, q, 255)
                G.WHEAT -> stalks(m, x, y, a, .72f + .2f * r, .56f, if (q % 3 == 0) 0xCFAE5A else 0xDBBB68, q)
                G.RAPE -> stalks(m, x, y, a, .9f + .25f * r, .55f, 0xD8C832, q)
                G.GREEN -> stalks(m, x, y, a, .34f + .16f * r, .5f, if (q % 2 == 0) 0x5E8E3A else 0x74A048, q)
                G.STUBBLE -> if (i < 60) stalks(m, x, y, a, .13f + .06f * r, .5f, 0xD2BC84, q)
                G.SUN -> if (i < 96 && f != null) { // in rows along the strip
                    val u = f.u(x, y); val v = Math.round(f.v(x, y) / .8) * .8; x = f.x(u, v); y = f.y(u, v); val h = 1.35f + .4f * r; val fx = .95f; val fy = -.31f; m.style = q % 200 + 20
                    m.quad(x - fy * .36f, y + fx * .36f, 0f, x + fy * .36f, y - fx * .36f, 0f, x + fy * .36f + fx * .1f, y - fx * .36f + fy * .1f, h, x - fy * .36f + fx * .1f, y + fx * .36f + fy * .1f, h, 0x5E8A34, K.SUNFLOWER); m.quad(x - fx * .3f, y - fy * .3f, 0f, x + fx * .3f, y + fy * .3f, 0f, x + fx * .3f, y + fy * .3f, h * .8f, x - fx * .3f, y - fy * .3f, h * .8f, 0x5E8A34, K.SUNFLOWER, 2f, 0f, 3f, .8f); m.style = 255 } } } }
    private fun tuft(m: SMesh, x: Float, y: Float, a: Float, h: Float, w: Float, q: Int, style: Int) { val c = GREENS[q % 4]; val u = q % 40 * 1f; m.style = style; for (e in 0..1) { val dx = cos(a + e * 1.45f) * w * 1.7f; val dy = sin(a + e * 1.45f) * w * 1.7f; val ox = (e - .5f) * .5f; m.wall(x - dx + ox, y - dy, x + dx + ox, y + dy, 0f, h, c, K.BLADE, u, u + 2f, 0f, 1f) }; m.style = 255 }
    private fun stalks(m: SMesh, x: Float, y: Float, a: Float, h: Float, w: Float, c: Int, q: Int) { val u = q % 40 * 1f; for (e in 0..1) { val dx = cos(a + e * 1.45f) * w; val dy = sin(a + e * 1.45f) * w; m.wall(x - dx * 1.7f, y - dy * 1.7f, x + dx * 1.7f, y + dy * 1.7f, 0f, h, c, K.CORN, u, u + 2f, 0f, 1f) } }
}

// ------------------------------------------------------------ shaping the meshes to the land

internal object StreetGround {
    /** The painted ground cut along the net of the hills (and finer where the land twists), in squares that are drawn the far ones first; [base] is how many of its corners lie lowest and cover everything. */
    fun cut(layers: List<SMesh>, h: SHills, sink: Float = 0f): Pair<SMesh, List<SChunk>> { val n = SHills.N - 1; val s = SHills.STEP; val cells = Array(n * n) { SMesh(256) }; val fine = IntArray(n * n) { val i = it % n; val j = it / n; val o = j * SHills.N + i; val t = abs(h.h[o] + h.h[o + SHills.N + 1] - h.h[o + 1] - h.h[o + SHills.N]) / 4; var q = 1; while (q < 16 && t / (q * q) > .02f) q *= 2; q }
        val base = IntArray(n * n); val hands = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        // each hand has rows of squares of its own, so none waits for another
        val rank = runCatching { android.os.Process.getThreadPriority(0) }.getOrDefault(0); val work = (1 until hands).map { k -> java.util.concurrent.FutureTask { runCatching { android.os.Process.setThreadPriority(rank) }; rows(layers, h, sink, cells, fine, base, k, hands) }.also { Thread(it, "street-cut").start() } }
        rows(layers, h, sink, cells, fine, base, 0, hands); for (t in work) t.get()
        val out = SMesh(cells.sumOf { it.n } + 8); val l = ArrayList<SChunk>(); val o = cells.indices.filter { cells[it].n > 0 }.sortedBy { SChunk.order(it % n, it / n) }; val at = IntArray(cells.size); for (i in o) { at[i] = out.corners; out.raw(cells[i].a, 0, base[i] * SMesh.STRIDE) }
        for (i in o) { val m = cells[i]; val b = base[i] * SMesh.STRIDE; l += SChunk(h.ox + (i % n + .5f) * s, h.oy + (i / n + .5f) * s, at[i], m.corners, 0, base[i], out.corners); if (m.n > b) out.raw(m.a, b, m.n - b) }
        return out to l }
    private val FAN = Array(12) { intArrayOf(0, it, it + 1) }
    private fun rows(layers: List<SMesh>, h: SHills, sink: Float, cells: Array<SMesh>, fine: IntArray, base: IntArray, hand: Int, hands: Int) { val n = SHills.N - 1; val s = SHills.STEP
        val v = Array(12) { FloatArray(4) }; val w = Array(12) { FloatArray(4) }; var pv = v; var pw = w; var cnt: Int
        for ((li, m) in layers.withIndex()) { var o = 0; val a = m.a; val e = m.n; val st = SMesh.STRIDE
            while (o < e) { val ax = Float.fromBits(a[o]); val ay = Float.fromBits(a[o + 1]); val bx = Float.fromBits(a[o + st]); val by = Float.fromBits(a[o + st + 1]); val cx = Float.fromBits(a[o + 2 * st]); val cy = Float.fromBits(a[o + 2 * st + 1])
                val lx = min(ax, min(bx, cx)); val hx = max(ax, max(bx, cx)); val ly = min(ay, min(by, cy)); val hy = max(ay, max(by, cy)); val i0 = max(0, floor((lx - h.ox) / s).toInt()); val i1 = min(n - 1, floor((hx - h.ox - .0005f) / s).toInt()); val j0 = max(0, floor((ly - h.oy) / s).toInt()); val j1 = min(n - 1, floor((hy - h.oy - .0005f) / s).toInt())
                for (j in j0..j1) if (j % hands == hand) for (i in i0..i1) { val t = cells[j * n + i]; val q = fine[j * n + i]; val z = s / q; val ox = h.ox + i * s; val oy = h.oy + j * s
                    if (lx >= ox && hx <= ox + z * q && ly >= oy && hy <= oy + s && (q == 1 || floor((lx - ox) / z) == floor((hx - ox - .0005f) / z) && floor((ly - oy) / z) == floor((hy - oy - .0005f) / z))) { t.raw(a, o, 3 * st); continue }
                    val g0 = max(0, floor((lx - ox) / z).toInt()); val g1 = min(q - 1, floor((hx - ox - .0005f) / z).toInt()); val k0 = max(0, floor((ly - oy) / z).toInt()); val k1 = min(q - 1, floor((hy - oy - .0005f) / z).toInt())
                    for (k in k0..k1) for (g in g0..g1) { pv = v; pw = w; cnt = 3; for (c in 0 until 3) { val p = o + c * st; pv[c][0] = Float.fromBits(a[p]); pv[c][1] = Float.fromBits(a[p + 1]); pv[c][2] = Float.fromBits(a[p + 5]); pv[c][3] = Float.fromBits(a[p + 6]) }
                        val qx = ox + g * z; val qy = oy + k * z
                        for (side in 0 until 4) { var m2 = 0; for (c in 0 until cnt) { val d = pv[c]; val f = pv[(c + 1) % cnt]; val da = when (side) { 0 -> d[0] - qx; 1 -> qx + z - d[0]; 2 -> d[1] - qy; else -> qy + z - d[1] }; val db = when (side) { 0 -> f[0] - qx; 1 -> qx + z - f[0]; 2 -> f[1] - qy; else -> qy + z - f[1] }
                                if (da >= 0) { val r = pw[m2++]; r[0] = d[0]; r[1] = d[1]; r[2] = d[2]; r[3] = d[3] }; if ((da >= 0) != (db >= 0)) { val u = da / (da - db); val r = pw[m2++]; for (y in 0..3) r[y] = d[y] + (f[y] - d[y]) * u } }
                            cnt = m2; val x = pv; pv = pw; pw = x; if (cnt < 3) break }
                        for (c in 1 until cnt - 1) for (y in FAN[c]) t.corner(pv[y][0], pv[y][1], pv[y][2], pv[y][3], a, o) } }
                o += 3 * st }
            // the lowest layer lies a little under the paint: on a slope the two are cut differently, and at one height the grass came through the road as one walked up
            if (li == 0) for (i in cells.indices) if (i / n % hands == hand) { val c = cells[i]; base[i] = c.corners; if (sink > 0f) { var q = 0; while (q < c.n) { c.a[q + 2] = (Float.fromBits(c.a[q + 2]) - sink).toRawBits(); q += st } } } } }

    /** The corners from [from] on belong to one building: what is above its ground floor stands level at [top], however the street before it runs. */
    fun level(m: SMesh, from: Int, h: SHills, top: Float) { var o = from; while (o < m.n) { val z = Float.fromBits(m.a[o + 2]); if (z > 2.2f) { val d = (top - h.at(Float.fromBits(m.a[o]), Float.fromBits(m.a[o + 1]))) * ((z - 2.2f) / .8f).coerceIn(0f, 1f); m.a[o + 3] = (m.a[o + 3] and 0xffffff) or ((130 + Math.round(d / .04f).coerceIn(-110, 120)) shl 24) }; o += SMesh.STRIDE } }

    private val CITY = intArrayOf(0x9A958A, 0x938E84, 0xA19A8C, 0x8D8B82)
    /** The land beyond the town, out to the hills on the horizon: real heights, coloured by what grows there. */
    fun hills(r: SRelief, h: SHills, f: SFields, sea: Boolean, /** Whether houses stand there. */ town: (Float, Float) -> Boolean, /** 1 water, 0 land, -1 when the map does not say. */ water: (Float, Float) -> Int, wood: (Float, Float) -> Boolean): SMesh { val m = SMesh(1 shl 14); val inX0 = h.ox; val inY0 = h.oy; val inX1 = h.x1; val inY1 = h.y1
        fun z(x: Float, y: Float): Float { if (x in inX0 - 1..inX1 + 1 && y in inY0 - 1..inY1 + 1) return h.at(x, y); val d = max(max(inX0 - x, x - inX1), max(inY0 - y, y - inY1)); return if (d < 900f) r.at(x, y) else r.far(x, y) }
        fun cell(x: Float, y: Float, s: Float, drop: Float) { val a = z(x, y); val b = z(x + s, y); val c = z(x + s, y + s); val d = z(x, y + s); val mx = x + s / 2; val my = y + s / 2
            val low = max(max(a, b), max(c, d)) <= .02f; val built = town(mx, my)
            // the shore as the map has it, not in squares as large as fields
            var wet = 0; var dry = 0; if (sea && s < 100f) for (i in 0..2) for (j in 0..2) when (water(x + s * (.02f + i * .48f), y + s * (.02f + j * .48f))) { 1 -> wet++; 0 -> dry++ }
            if (wet == 9 || sea && low && dry < 1) { m.flat(x, y, x + s, y + s, -.02f, 0x2F6E8E, K.SEA); return }
            if (wet > 0 && dry > 0) { val n = 8; val t = s / n; val land = if (built) CITY[0] else 0x8C9474; for (j in 0 until n) { var i = 0; while (i < n) { val w = water(x + (i + .5f) * t, y + (j + .5f) * t) == 1; var e = i + 1; while (e < n && (water(x + (e + .5f) * t, y + (j + .5f) * t) == 1) == w) e++
                val x0 = x + i * t; val x1 = x + e * t; val y0 = y + j * t; val y1 = y0 + t; if (w) m.flat(x0, y0, x1, y1, -.02f, 0x2F6E8E, K.SEA) else { m.style = 60; m.quad(x0, y0, max(z(x0, y0), .1f) - drop, x1, y0, max(z(x1, y0), .1f) - drop, x1, y1, max(z(x1, y1), .1f) - drop, x0, y1, max(z(x0, y1), .1f) - drop, land, K.AFAR); m.style = 255 }; i = e } }; return }
            val steep = (max(max(a, b), max(c, d)) - min(min(a, b), min(c, d))) / s; val q = f.hash(mx, my, 80f); val col = if (wood(mx, my) || steep > .22f || q % 11 == 0) (if (built && !wood(mx, my)) 0x71805C else 0x4A6238) else if (built) CITY[q / 11 % CITY.size] else SFields.TINT[f.at(mx, my)] ?: 0x7C9450
            m.style = q % 200 + 20; m.quad(x, y, max(a, 0f) - drop, x + s, y, max(b, 0f) - drop, x + s, y + s, max(c, 0f) - drop, x, y + s, max(d, 0f) - drop, col, K.AFAR); m.style = 255 }
        // four rings of ever larger squares, laid on nets of the whole land so they do not wander
        val a = floatArrayOf(inX0, inY0, inX1, inY1); var step = 80f; var pad = 480f
        for (ring in 0 until 4) { val big = step * 2; val b = floatArrayOf(floor((a[0] - pad) / big) * big, floor((a[1] - pad) / big) * big, kotlin.math.ceil((a[2] + pad) / big) * big, kotlin.math.ceil((a[3] + pad) / big) * big); var y = b[1]; while (y < b[3]) { var x = b[0]; while (x < b[2]) { if (x + step <= a[0] + .1f || x >= a[2] - .1f || y + step <= a[1] + .1f || y >= a[3] - .1f) cell(x, y, step, ring * .4f); x += step }; y += step }
            for (i in 0..3) a[i] = b[i]; step = big; pad = if (ring == 0) 1300f else if (ring == 1) 3000f else 8000f }
        return m }
}
