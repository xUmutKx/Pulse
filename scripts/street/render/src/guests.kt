package com.umutk.pulse.extras.maps
import java.io.*
import kotlin.math.*
/** Bakes the modelled people as they sit at a table: colours on the corners, arms on the wood, the head apart so that it can turn. */
internal object Guests {
    val img by lazy { javax.imageio.ImageIO.read(File("/home/user/Pulse/extras/src/streetart/dolls.jpg")).let { i -> val w = i.width; Triple(w, i.height, i.getRGB(0, 0, w, i.height, null, 0, w)) } }
    fun tex(u: Float, v: Float): FloatArray { val (w, h, p) = img; val x = (u * w - .5f).coerceIn(0f, w - 1.001f); val y = (v * h - .5f).coerceIn(0f, h - 1.001f); val i = x.toInt(); val j = y.toInt(); val fx = x - i; val fy = y - j; val o = FloatArray(3)
        for (k in 0..3) { val c = p[min(h - 1, j + (k shr 1)) * w + min(w - 1, i + (k and 1))]; val q = (if (k and 1 == 1) fx else 1 - fx) * (if (k shr 1 == 1) fy else 1 - fy); o[0] += (c shr 16 and 255) / 255f * q; o[1] += (c shr 8 and 255) / 255f * q; o[2] += (c and 255) / 255f * q }; return o }
    fun lin(c: Float) = c * c * (.18f + .82f * c) + .005f * c
    fun ss(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
    class V(val p: FloatArray, val n: FloatArray, val c: FloatArray, val u: Float, val w: Float, val k: Float, val part: Int, val st: Int, val z0: Float) 
    fun mid(a: V, b: V) = V(FloatArray(3) { (a.p[it] + b.p[it]) / 2 }, FloatArray(3) { (a.n[it] + b.n[it]) / 2 }.let { n -> val l = sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]).coerceAtLeast(1e-4f); FloatArray(3) { n[it] / l } }, FloatArray(3) { (a.c[it] + b.c[it]) / 2 }, (a.u + b.u) / 2, (a.w + b.w) / 2, a.k, a.part, a.st, (a.z0 + b.z0) / 2)
    fun bake(d: SDoll, lv: Int, out: DataOutputStream): String { var made = 0; var say = ""
        for (head in listOf(false, true)) {
        val m = StreetDoll.make(d, lv)!!; val g = m.doll!!; fun mk(i: Int, j: Int) = g[6 + i * 4 + j]
        val vs = ArrayList<V>()
        for (i in 0 until m.corners) { val o = i * SMesh.STRIDE; fun f(j: Int): Float { return java.lang.Float.intBitsToFloat(m.a[o + j]) }; val nw = m.a[o + 3]; val cw = m.a[o + 4]; fun b(s: Int): Float { return (nw shr s).toByte() / 127f }
            val kz = f(7); val kind = floor(kz + .5f); val wt = 1f - (kind - kz) / .45f; val part = nw ushr 24; var p = floatArrayOf(f(0), f(1), f(2)); var n = floatArrayOf(b(0), b(8), b(16)); val z0 = p[2]
            if (part in 3..4) { val s = if (part == 3) -1f else 1f; val top = g[2]; val len = g[3]; val jy = g[5]; val r1 = .30f; val r2 = 1.12f; val gin = .34f; val p0 = p.copyOf(); val n0 = n.copyOf()
                var y = p[1] - jy; val t = top - p[2]; val a = min(t, len); val bb = t - a; val rb = if (bb > 0) mix(r1, r2, ss(0f, .06f, bb)) else r1; val ny = n[1] * cos(rb) - n[2] * sin(rb); val nz = n[2] * cos(rb) + n[1] * sin(rb)
                val yy = y * cos(rb) + sin(r1) * a + sin(r2) * bb; val zz = top - cos(r1) * a - cos(r2) * bb + y * sin(rb); val ax = s * .175f; val gn = sin(gin) * s * ss(0f, .12f, t); val gc = sqrt(1 - gn * gn); val qx = p[0] - ax
                p = floatArrayOf(ax + qx * gc - yy * gn + s * .02f, yy * gc + qx * gn + jy, zz); n = floatArrayOf(n[0] * gc - ny * gn, ny * gc + n[0] * gn, nz); for (j in 0..2) { p[j] = mix(p0[j], p[j], wt); n[j] = mix(n0[j], n[j], wt) } }
            vs += V(p, n, floatArrayOf((cw and 255) / 255f, (cw shr 8 and 255) / 255f, (cw shr 16 and 255) / 255f), f(5), f(6), kind, part, cw ushr 24, z0) }
        val neck = 1.415f + g[2] - 1.283f; val low = g[0] - .05f
        fun skin(u: Float, v: Float) = tex(u, v).let { t -> val r = FloatArray(3) { t[it] * t[it] * (.25f + .75f * t[it]) / floatArrayOf(.40f, .170f, .090f)[it] }; val lu = r[0] * .4f + r[1] * .4f + r[2] * .2f; FloatArray(3) { lin(mk(0, it)) * mix(lu, r[it], .62f).coerceIn(0f, 2f) * .82f } }
        fun paint(q: V): FloatArray? { val s = q.c.copyOf()
            fun gam(x: FloatArray) = FloatArray(3) { max(0f, x[it]).pow(.4545f).coerceIn(0f, 1f) }
            return when (q.k) {
                130f, 136f -> { val c = skin(q.u, q.w); if (q.k == 136f) { val x = (q.u + .12695f - .690115f) / .3034f; val y = (1 - (q.w + .17090f) - .34793f) / .270475f
                        if (x > 0 && x < 1 && y > 0 && y < 1) { val ox = x * 512f / 2048; val oy = (1030f + (1 - y) * 700f) / 2048; val a = tex(ox, oy); val b = tex(ox + .251953f, oy); fun m1(j: Int, t: Float) { for (i in 0..2) c[i] = mix(c[i], lin(mk(j, i)), t) }
                            for (i in 0..2) c[i] = mix(c[i], lin(mk(3, i)) * (.4f + .6f * c[i]), b[2] * mk(3, 3)); m1(2, ss(.03f, 1f, a[2]) * mk(2, 3)); val l9 = ss(.10f, .9f, a[0]); m1(1, l9 * mk(1, 3)); m1(4, ss(.08f, .62f, b[0]) * mk(4, 3)); val e = (a[1] * 1.15f - .05f).coerceIn(0f, 1f) * mk(0, 3); for (i in 0..2) c[i] = mix(c[i], .005f, e) } }
                    gam(FloatArray(3) { c[it] * q.c[0] * mix(floatArrayOf(1f, .86f, .8f)[it], 1f, q.c[0]) }) }
                137f -> { val r = hypot(q.u, q.w); val ir = FloatArray(3) { mk(5, it) }; val c = FloatArray(3) { if (r < .19f) .02f else if (r < .5f) ir[it] * mix(.7f, 1.15f, (r - .19f) / .31f) else mix(floatArrayOf(.90f, .875f, .87f)[it], floatArrayOf(.78f, .6f, .58f)[it], ss(.7f, 1f, r)) }; if (hypot(q.u + .16f, q.w - .22f) < .09f) floatArrayOf(1f, 1f, 1f) else c }
                132f -> { if (q.st == 0) { val t = tex(q.u, q.w)[0]; if (t < .13f) return null; val k = (.40f + t * .75f).coerceIn(.55f, 1f); FloatArray(3) { s[it] * (.66f + .36f * k * k) } } else FloatArray(3) { s[it] * .8f } }
                133f -> { val b = gam(FloatArray(3) { lin(mk(0, it)) * .6f }); FloatArray(3) { mix(b[it], s[it], .62f) } }
                else -> s } }
        run { val idx = HashMap<String, Int>(); val ix = ArrayList<Int>(); val vv = ByteArrayOutputStream(); val w = DataOutputStream(vv)
            fun put(q: V, c: FloatArray) { val kind = when (q.k) { 134f -> 10; 137f -> 2; 131f, 135f -> if (q.st % 10 == 6) 2 else 0; else -> 0 }; val s = 9.6f; val by = ByteArrayOutputStream(); val b = DataOutputStream(by)
                val oy = if (head) neck + .02f else g[2]; b.writeShort((q.p[0] * s * 3000).roundToInt().coerceIn(-32767, 32767)); b.writeShort(((q.p[2] - oy) * s * 3000).roundToInt().coerceIn(-32767, 32767)); b.writeShort((-(q.p[1] - .02f) * s * 3000).roundToInt().coerceIn(-32767, 32767)); b.writeByte((q.n[0] * 120).toInt()); b.writeByte((q.n[2] * 120).toInt()); b.writeByte((-q.n[1] * 120).toInt()); for (j in 0..2) b.writeByte((c[j] * 63).roundToInt() * 4); b.writeByte(kind)
                val by1 = by.toByteArray(); ix += idx.getOrPut(String(by1, Charsets.ISO_8859_1)) { w.write(by1); idx.size } }
            fun tri(a: V, b: V, c: V, deep: Int) { if (deep > 0) { val x = mid(a, b); val y = mid(b, c); val z = mid(c, a); tri(a, x, z, deep - 1); tri(x, b, y, deep - 1); tri(z, y, c, deep - 1); tri(x, y, z, deep - 1); return }
                val pa = paint(a); val pb = paint(b); val pc = paint(c); if (listOf(pa, pb, pc).count { it == null } > MISS) return; val d9 = pa ?: pb ?: pc!!; put(a, pa ?: d9); put(b, pb ?: d9); put(c, pc ?: d9) }
            var i = 0; while (i < vs.size) { val a = vs[i]; val b = vs[i + 1]; val c = vs[i + 2]; i += 3; val z = max(a.p[2], max(b.p[2], c.p[2])); val zz = (a.z0 + b.z0 + c.z0) / 3; val isHead = a.k == 136f || a.k == 137f || a.k == 132f || zz > neck + .06f; if (isHead != head) continue; if (z < low) continue; if (a.part in 1..2) continue
                val face = a.k == 136f && listOf(a, b, c).any { q -> val x = (q.u + .12695f - .690115f) / .3034f; val y = (1 - (q.w + .17090f) - .34793f) / .270475f; if (!(x > 0 && x < 1 && y > 0 && y < 1)) false else { val ox = x * 512f / 2048; val oy = (1030f + (1 - y) * 700f) / 2048; val t = tex(ox, oy); val t2 = tex(ox + .251953f, oy); t[0] > .04f || t[1] > .03f || t2[0] > .04f } }
                tri(a, b, c, if (face) 2 else if (a.k == 132f && a.st == 0) HAIRD else 0) }
            out.writeInt(idx.size); out.writeInt(ix.size); val va = vv.toByteArray(); for (col in 0 until 13) for (j in 0 until idx.size) out.writeByte(va[j * 13 + col].toInt()); val lo = ByteArrayOutputStream(); var last = 0; val hi = ByteArrayOutputStream(); for (q in ix) { val dd = q - last; last = q; val zz = (dd shl 1) xor (dd shr 31); lo.write(zz and 255); hi.write(zz shr 8) }; out.write(lo.toByteArray()); out.write(hi.toByteArray()); made += ix.size / 3 }; say += " ${m.n / 24}" }
        return "$made$say" }
    var HAIRD = 1; var MISS = 1
    @JvmStatic fun main(a: Array<String>) { StreetDoll.open = { File("/home/user/Pulse/extras/src/streetart/dolls.bin").readBytes() }; val lv = a[1].toInt(); HAIRD = a[2].toInt(); MISS = a[3].toInt(); val all = Cast.all; val o = ByteArrayOutputStream(); val d = DataOutputStream(o); d.writeInt(all.size); for ((k, q) in all) println(k + " " + bake(q, lv, d)); File(a[0]).writeBytes(o.toByteArray()); println(o.size()) }
}
internal object Cast { val f = StreetDoll.SETS.associate { it.first.first to it.second }; val m = StreetDoll.MEN.associate { it.first.first to it.second }
    /** The four of the night. */
    val all: List<Pair<String, SDoll>> by lazy { listOf("raven" to f["Goth"]!!, "nyx" to f["Pastel goth"]!!, "vesper" to f["Velvet"]!!, "morwen" to f["Trad goth"]!!) } }
