package com.umutk.pulse.extras.maps

import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The weather over the street. [sky]: 0 clear, 1 cloud, 2 rain, 3 snow, 4 fog, 5 storm; how much of the sky the low and the high clouds cover; the wind in metres a second; how far one sees; the snow lying. */
internal class SWeather(val sky: Int, val power: Float, val low: Float, val high: Float, val wx: Float, val wy: Float, val sight: Float, val lying: Float, val damp: Float = 0f) {
    companion object {
        /** What was chosen in the settings; also what is shown without a connection. */
        fun of(sky: Int, power: Float = .7f) = when (sky) { 0 -> SWeather(0, 0f, .16f, .30f, 3f, 1.4f, 40000f, 0f); 1 -> SWeather(1, 0f, .58f, .45f, 5f, 2f, 25000f, 0f); 2 -> SWeather(2, power, .97f, 1f, 6f, 2.5f, 5200f - 3400f * power, 0f); 3 -> SWeather(3, power, .97f, 1f, 2.5f, 1.5f, 2600f - 1900f * power, .75f)
            4 -> SWeather(4, power, 1f, 1f, .8f, .5f, 115f, 0f, .25f); else -> SWeather(5, 1f, 1f, 1f, 11f, 5f, 2400f, 0f) }
        /** What Open-Meteo says of the place now. */
        fun of(n: MapSky.Now): SWeather { val a = Math.toRadians(n.windFrom); val v = n.windKmh / 3.6f; val wx = (-sin(a) * v).toFloat(); val wy = (-cos(a) * v).toFloat(); val low = max(n.low, n.mid * .9f).coerceIn(0f, 1f); val see = if (n.sight > 0) n.sight else 30000f; val p = n.power.coerceIn(.2f, 1f); val lie = if (n.snowDepth > .01f) (.45f + n.snowDepth * 4f).coerceAtMost(1f) else 0f
            return when (n.kind) { MapSky.Kind.NONE -> SWeather(if (low > .3f) 1 else 0, 0f, low, n.high, wx, wy, see, lie); MapSky.Kind.DRIZZLE -> SWeather(2, p * .5f, max(low, .9f), 1f, wx, wy, min(see, 9000f), lie); MapSky.Kind.RAIN -> SWeather(2, p, max(low, .94f), 1f, wx, wy, min(see, 5200f - 3400f * p), lie)
                MapSky.Kind.SNOW -> SWeather(3, p, max(low, .94f), 1f, wx, wy, min(see, 2600f - 1900f * p), max(lie, .5f + .4f * p)); MapSky.Kind.FOG -> SWeather(4, p, 1f, 1f, wx, wy, see.coerceIn(70f, 700f), lie, .25f); MapSky.Kind.STORM -> SWeather(5, max(p, .7f), 1f, 1f, wx, wy, min(see, 2400f), lie) } }
    }
}

/** Where the moon really is: east, north, up. Good to about a degree. */
internal object SMoon {
    fun at(ms: Long, lat: Double, lon: Double): FloatArray { val r = PI / 180; val d = ms / 86400000.0 - 10957.5; val m = (134.963 + 13.064993 * d) * r; val el = (218.316 + 13.176396 * d + 6.289 * sin(m)) * r; val eb = 5.128 * sin((93.272 + 13.229350 * d) * r) * r; val ob = 23.44 * r
        val x = cos(eb) * cos(el); val y = cos(ob) * cos(eb) * sin(el) - sin(ob) * sin(eb); val z = sin(ob) * cos(eb) * sin(el) + cos(ob) * sin(eb); val h = (280.46 + 360.98564737 * d + lon) * r - atan2(y, x); val dec = asin(z); val la = lat * r
        return floatArrayOf((-cos(dec) * sin(h)).toFloat(), (cos(la) * sin(dec) - sin(la) * cos(dec) * cos(h)).toFloat(), (sin(la) * sin(dec) + cos(la) * cos(dec) * cos(h)).toFloat()) }
}

/** The two pictures every surface and the clouds are mixed from, made here from numbers: four kinds of noise, and grass, grit, pebbles and crumbs. They meet themselves at their edges. */
internal object SNoise {
    const val N = 256; const val D = 512
    private fun h(x: Int, y: Int, s: Int): Float { var n = x * 374761393 + y * 668265263 + s * 1274126177; n = (n xor (n ushr 13)) * 1103515245; n = n xor (n ushr 16); return (n and 0xffff) / 65535f }
    private fun vn(x: Float, y: Float, per: Int, s: Int): Float { val ix = floor(x).toInt(); val iy = floor(y).toInt(); var fx = x - ix; var fy = y - iy; fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10); fy = fy * fy * fy * (fy * (fy * 6 - 15) + 10); val x0 = Math.floorMod(ix, per); val y0 = Math.floorMod(iy, per); val x1 = (x0 + 1) % per; val y1 = (y0 + 1) % per; val a = h(x0, y0, s); val b = h(x0, y1, s); val p = a + (h(x1, y0, s) - a) * fx; val q = b + (h(x1, y1, s) - b) * fx; return p + (q - p) * fy }
    /** How far the nearest of the strewn points is (0 at it), and which one it is. */
    private fun cell(x: Float, y: Float, per: Int, s: Int, out: FloatArray) { val ix = floor(x).toInt(); val iy = floor(y).toInt(); var m = 9f; var m2 = 9f; for (j in -1..1) for (i in -1..1) { val cx = Math.floorMod(ix + i, per); val cy = Math.floorMod(iy + j, per); val dx = ix + i + .15f + .7f * h(cx, cy, s) - x; val dy = iy + j + .15f + .7f * h(cx, cy, s + 9) - y; val d = dx * dx + dy * dy; if (d < m) { m2 = m; m = d; out[1] = h(cx, cy, s + 21); out[2] = dx; out[3] = dy } else if (d < m2) m2 = d }; out[0] = sqrt(m); out[4] = sqrt(m2) - out[0] }
    /** Every value as often as any other, so that "more than .7" is always three tenths of it. */
    private fun even(a: FloatArray): FloatArray { val bins = IntArray(4096); val lo = a.min(); val k = 4095f / (a.max() - lo); for (v in a) bins[((v - lo) * k).toInt()]++; var n = 0; val to = FloatArray(4096) { n += bins[it]; n / a.size.toFloat() }; return FloatArray(a.size) { to[((a[it] - lo) * k).toInt()] } }
    private fun pack(n: Int, c: List<FloatArray>): ByteArray { val b = ByteArray(n * n * 4); for (i in 0 until n * n) for (j in 0..3) b[i * 4 + j] = (c[j][i].coerceIn(0f, 1f) * 255).toInt().toByte(); return b }

    val soft: ByteArray by lazy { val o = FloatArray(5); fun fb(cells: Int, oct: Int, s: Int, keep: Float = .5f) = even(FloatArray(N * N) { var v = 0f; var a = 1f; var c = cells; for (k in 0 until oct) { v += a * vn(it % N * c / N.toFloat(), it / N * c / N.toFloat(), c, s + k); a *= keep; c *= 2 }; v })
        val puff = even(FloatArray(N * N) { var v = 0f; var a = 1f; var c = 6; for (k in 0..2) { cell(it % N * c / N.toFloat(), it / N * c / N.toFloat(), c, 71 + k * 5, o); v += a * (1 - o[0]); a *= .5f; c *= 2 }; v })
        pack(N, listOf(fb(4, 6, 3), fb(8, 5, 23, .6f), puff, fb(32, 3, 47, .7f))) }

    val fine: ByteArray by lazy { val r = java.util.Random(11); val n = D * D; val o = FloatArray(5)
        // grass: thousands of bent blades laid over each other, the upper ones in the light
        val g = FloatArray(n) { .10f + .10f * h(it % D / 3, it / D / 3, 5) }; val all = 15000
        for (i in 0 until all) { val f = i / all.toFloat(); var x = r.nextFloat() * D; var y = r.nextFloat() * D; var a = r.nextFloat() * 6.283f; val turn = (r.nextFloat() - .5f) * .07f; val len = 14 + r.nextInt(30); val lit = .22f + .62f * f + (r.nextFloat() - .5f) * .26f
            for (s in 0 until len) { val t = s / len.toFloat(); val w = 1.15f * (1 - t * .8f); val nx = -sin(a); val ny = cos(a); var q = -w; while (q <= w) { val px = Math.floorMod((x + nx * q).toInt(), D); val py = Math.floorMod((y + ny * q).toInt(), D); g[py * D + px] = lit * (.62f + .5f * t) * (if (abs(q) < .5f) .88f else 1f); q += .7f }; x += cos(a); y += sin(a); a += turn } }
        val grit = FloatArray(n) { val x = it % D; val y = it / D; cell(x / 7.111f, y / 7.111f, 72, 3, o); val s1 = if (o[4] > .16f) .28f + .55f * o[1] * o[1] + .12f * o[1] else .22f; s1 + .16f * (h(x, y, 8) - .5f) }
        val stone = FloatArray(n) { val x = it % D; val y = it / D; cell(x / 21.333f + .3f * vn(x / 16f, y / 16f, 32, 91), y / 21.333f, 24, 13, o); val e = (o[4] * 2.6f).coerceIn(0f, 1f); val big = e * (.42f + .45f * o[1] + .22f * (o[2] - o[3])) ; if (e > .30f) big * (.92f + .16f * h(x, y, 31)) else { cell(x / 6.4f, y / 6.4f, 80, 17, o); .12f + .28f * o[1] * min(1f, o[4] * 3) } }
        val crumb = FloatArray(n) { val x = it % D; val y = it / D; cell(x / 12.8f + .5f * vn(x / 8f, y / 8f, 64, 6), y / 12.8f, 40, 57, o); val a = (1 - o[0]) * (.5f + .5f * o[1]); cell(x / 5.12f, y / 5.12f, 100, 58, o); .42f * a + .28f * (1 - o[0]) * o[1] + .40f * vn(x / 32f, y / 32f, 16, 61) + .12f * h(x, y, 9) }
        fun mid(a: FloatArray): FloatArray { val m = a.average().toFloat(); return FloatArray(a.size) { a[it] / m * .5f } }
        pack(D, listOf(mid(g), mid(grit), mid(stone), mid(crumb))) }

    fun buffer(b: ByteArray): ByteBuffer = ByteBuffer.allocateDirect(b.size).apply { put(b); position(0) }
}

/** The real hills round the place: how high the land stands over the horizon in 64 directions, and how far off it is (from the same open height data the maps use; kept on the phone). */
internal object SHills {
    private val far = doubleArrayOf(2500.0, 6000.0, 12000.0, 22000.0, 38000.0)
    /** 64 pairs: the angle (sine, 0 to 1 for 0 to .125) and the distance (0 near, 1 forty kilometres). */
    fun of(dir: java.io.File?, lat: Double, lon: Double): ByteArray? { val key = "%.2f_%.2f".format(java.util.Locale.US, lat, lon); val f = dir?.let { java.io.File(it, "hills_$key.bin") }; if (f != null && f.length() == 256L) return f.readBytes()
        val pts = ArrayList<DoubleArray>(); pts += doubleArrayOf(lat, lon); for (i in 0 until 64) { val a = i * 2 * PI / 64; for (d in far) pts += doubleArrayOf(lat + cos(a) * d / 110540, lon + sin(a) * d / (111320 * cos(Math.toRadians(lat)))) }
        val hs = ArrayList<Double>(); for (l in pts.chunked(100)) { val u = "https://api.open-meteo.com/v1/elevation?latitude=" + l.joinToString(",") { "%.4f".format(java.util.Locale.US, it[0]) } + "&longitude=" + l.joinToString(",") { "%.4f".format(java.util.Locale.US, it[1]) }
            val c = java.net.URL(u).openConnection() as java.net.HttpURLConnection; c.connectTimeout = 10000; c.readTimeout = 15000; val a = org.json.JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("elevation"); for (i in 0 until a.length()) hs += a.optDouble(i, 0.0) }
        if (hs.size != pts.size) return null; val b = make(hs[0], DoubleArray(320) { hs[it + 1] }); runCatching { f?.writeBytes(b) }; return b }
    fun make(h0: Double, hs: DoubleArray): ByteArray { val b = ByteArray(256); for (i in 0 until 64) { var best = 0.0; var bd = 40000.0; for ((j, d) in far.withIndex()) { val e = (hs[i * 5 + j] - h0 - d * d / 14.8e6) / d; if (e > best) { best = e; bd = d } }; b[i * 4] = (best * 1.35 / .125 * 255).coerceIn(0.0, 255.0).toInt().toByte(); b[i * 4 + 1] = (bd / 40000 * 255).toInt().toByte(); b[i * 4 + 3] = -1 }; return b }
    /** Without a connection: low rolling land all round. */
    val plain: ByteArray by lazy { ByteArray(256) { val i = it / 4; when (it % 4) { 0 -> (26 + 14 * sin(i * PI / 16) + 9 * sin(i * PI * 5 / 32 + 1)).toInt().toByte(); 1 -> 150.toByte(); 3 -> -1; else -> 0 } } }
}

/** The patch of blades that goes along with the player: roots strewn over a square of [HALF] metres each way. */
internal object SGrass {
    const val HALF = 15f; const val MASK = 44f
    fun mesh(n: Int): SMesh { val r = java.util.Random(5); val m = SMesh(n * 6 * 8 + 64); for (i in 0 until n) { val x = r.nextFloat() * HALF * 2; val y = r.nextFloat() * HALF * 2; val a = r.nextFloat() * PI.toFloat(); val w = .7f + .3f * r.nextFloat(); val dx = cos(a) * w; val dy = sin(a) * w; val h = .13f + .17f * r.nextFloat() * r.nextFloat() + .04f * r.nextFloat(); val s = r.nextFloat()
        fun p(e: Float, v: Float) = m.v(x, y, h * v, dx * e, dy * e, 0f, 0xFFFFFF, e * .5f + .5f, v, s)
        p(-1f, 0f); p(1f, 0f); p(1f, 1f); p(-1f, 0f); p(1f, 1f); p(-1f, 1f) }; return m }
}
