package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One piece of clothing: which it is (0 none), its colour, what is printed or woven on it, and in which second colour. */
internal data class SCloth(val k: Int = 0, val c: Int = 0x1A181C, val pat: Int = 0, val c2: Int = 0xFFFFFF)

/**
 * Who one is as a [StreetDoll]: the clothes, what is worn with them ([acc], a bit for each of [StreetDoll.ACC]), hair and its tips, skin, eyes, what is painted on the face, and how far the body and the face are drawn from the middle ([form], by [StreetDoll.FORMS]).
 */
internal data class SDoll(val man: Boolean = false, val top: SCloth = SCloth(1, 0x0D0B0F), val over: SCloth = SCloth(), val low: SCloth = SCloth(1, 0x0E0C10), val sock: SCloth = SCloth(1, 0x070608), val shoe: SCloth = SCloth(1, 0x09080A), val acc: Int = 0b11111, val accC: Int = 0xFF9CCB,
                          val hair: Int = 0, val hairC: Int = 0xE9E2DC, val tipC: Int = 0xE9E2DC, val tone: Int = 0xECCABB, val eye: Int = 0x7F9AA6, val lip: Int = 0x120A0E, val lipA: Float = 1f, val shad: Int = 0x1D0F18, val shadA: Float = .7f, val blush: Float = .3f, val liner: Float = 1f, val brow: Int = 0x3A2C2A,
                          val paint: Boolean = false, val ink: Boolean = true, val freckle: Float = 0f, val form: List<Float> = NONE, /** What goes with a trade, a bit for each: 1 a stethoscope, 2 a badge, 4 a mask, 8 the long tails of a white coat. */ val kit: Int = 0) {
    fun text(): String { fun t(q: SCloth): String { return "${q.k}:${q.c}:${q.pat}:${q.c2}" }; fun b(v: Boolean): Int { return if (v) 1 else 0 }
        return listOf(b(man), t(top), t(over), t(low), t(sock), t(shoe), acc, accC, hair, hairC, tipC, tone, eye, lip, lipA, shad, shadA, blush, liner, brow, b(paint), b(ink), freckle, form.joinToString(":")).joinToString(";") }
    fun form(i: Int, v: Float) = copy(form = form.toMutableList().also { it[i] = v })
    companion object {
        // by the knobs, not StreetDoll.FORMS: asking StreetDoll here while its own SETS are being made left the first dolls without a form (crash in hashCode)
        val NONE = List(StreetBody.KNOBS.size) { when (it) { 3 -> .35f; 4 -> -.25f; 5 -> .2f; 20 -> .15f; else -> 0f } }
        fun read(s: String?): SDoll? { val p = s?.split(';') ?: return null; if (p.size < 24) return null; return runCatching { fun c(t: String, n: Int): SCloth { val q = t.split(':'); return SCloth(q[0].toInt().coerceIn(0, n), q[1].toInt() and 0xFFFFFF, q[2].toInt().coerceIn(0, StreetDoll.PATS - 1), q[3].toInt() and 0xFFFFFF) }; fun h(i: Int): Int { return p[i].toInt() and 0xFFFFFF }; fun f(i: Int): Float { return p[i].toFloat().coerceIn(0f, 1f) }
            SDoll(p[0] == "1", c(p[1], StreetDoll.TOPS.size).let { if (it.k == 0) it.copy(k = 1) else it }, c(p[2], StreetDoll.OVERS.size), c(p[3], StreetDoll.LOWS.size).let { if (it.k == 0) it.copy(k = 1) else it }, c(p[4], StreetDoll.SOCKS.size), c(p[5], StreetDoll.SHOES.size), p[6].toInt(), h(7), p[8].toInt().coerceIn(0, StreetDoll.HAIRS.size - 1), h(9), h(10), h(11), h(12), h(13), f(14), h(15), f(16), f(17), f(18), h(19), p[20] == "1", p[21] == "1", f(22), p[23].split(':').map { it.toFloat().coerceIn(-1f, 1f) }.let { l -> List(StreetDoll.FORMS.size) { l.getOrElse(it) { 0f } } }) }.getOrNull() }
    }
}

/**
 * The people as modelled ones: a body with a real face, and clothes, shoes, hair and jewellery that follow it however it is shaped. The shapes and their skin come with the game's downloaded surfaces (dolls.bin, dolls.jpg; made by scripts/street/dolls.mjs);
 * everything is in four finenesses, for right before one, near, across the street and far off. Each corner says which limb it hangs on and how much, so the street's shader can bend it without a tear.
 */
internal object StreetDoll {
    @Volatile var open: () -> ByteArray? = { null }
    // the names of the parts; the first of each is what one wears first
    /** Halter, straps, T-shirt, body with a collar, dress top, shirt, hoodie, short sweater, jumper, sports top. */
    val TOPS = arrayOf("u_halter", "u_tank", "u_tee", "u_long", "u_bodice", "u_shirt", "u_hoodie", "u_crop", "u_sweater", "b_top")
    val OVERS = arrayOf("o_leather", "o_blazer")
    /** Tiered, pleated, flared and long skirts; shorts, jeans, cargo, wide trousers, leggings, sports shorts. */
    val LOWS = arrayOf("a_tier1", "a_pleat", "a_flare", "a_gown", "a_shorts", "a_jeans", "a_cargo", "a_wide", "a_leggings", "b_short")
    val SOCKS = arrayOf("l_lace", "l_tights", "l_tights", "l_stripe", "l_sock")
    val SHOES = arrayOf("s_boot", "s_ankle", "s_sneak", "s_flat")
    val HAIRS = arrayOf("H_long", "H_wavy", "H_twin", "H_pony", "H_bob", "H_mid", "H_short")
    /** Lace gloves, corset, chain, choker and necklace, rings and bangles, belt, headphones, glasses, knitted cap, earrings. */
    val ACC = arrayOf("glove", "corset", "spine", "neck", "ring", "belt", "phone", "glass", "beanie", "ear")
    /** What can be drawn out or in: first the body, then the face. */
    val FORMS = Array(StreetBody.KNOBS.size) { StreetBody.KNOBS[it].key }
    /** Plain, stripes, checks, flowers, hearts, camouflage, denim. */ const val PATS = 7
    // the cloths, as the shader tells them apart
    private const val COTTON = 0; private const val TWILL = 1; private const val KNIT = 2; private const val RIB = 3; private const val DENIM = 4; private const val HIDE = 5; private const val PATENT = 6; private const val SATIN = 7; private const val SPORT = 8; private const val RUBBER = 9
    private val TOPF = intArrayOf(SATIN, RIB, COTTON, RIB, SATIN, TWILL, COTTON, COTTON, KNIT, SPORT); private val LOWF = intArrayOf(TWILL, TWILL, TWILL, SATIN, DENIM, DENIM, TWILL, TWILL, SPORT, SPORT); private val SHOEF = intArrayOf(PATENT, HIDE, HIDE, PATENT)

    private class Part(val n: Int, val hair: Boolean, val face: Boolean, val head: Boolean) { lateinit var p: ShortArray; lateinit var nn: ByteArray; lateinit var u: ShortArray; lateinit var i: ShortArray; lateinit var w: ByteArray; lateinit var l: ByteArray; var a: ByteArray? = null; var bits: IntArray? = null; val lv = arrayOfNulls<ShortArray>(4) }
    private class Data(val base: ShortArray, val foot: Int, val eyes: IntArray, val morph: Map<String, ShortArray>, val cover: List<String>, val parts: Map<String, Part>)
    private val data: Data? by lazy { runCatching { open()?.let { read(it) } }.getOrNull() }
    /** Whether the shapes are there. The first to ask waits until they are read, so it is asked off the drawing thread. */
    val ready get() = data != null
    @Volatile var known = false; private set
    fun warm() { known = ready }

    private fun read(b: ByteArray): Data { var p = 2; require(b[0] == 'D'.code.toByte() && b[1] == '1'.code.toByte()); fun u8(): Int { return b[p++].toInt() and 255 }; fun u16(): Int { val v = (b[p].toInt() and 255) or ((b[p + 1].toInt() and 255) shl 8); p += 2; return v }; fun str(): String { return String(ByteArray(u8()) { b[p++] }, Charsets.ISO_8859_1) }
        fun nums(size: Int, comp: Int): ShortArray { val o = ShortArray(size); val n = size / comp; for (c in 0 until comp) { var v = 0; for (i in 0 until n) { val q = p + c * n + i; val z = (b[q].toInt() and 255) or ((b[q + size].toInt() and 255) shl 8); v += if (z and 1 == 1) -(z ushr 1) - 1 else z ushr 1; o[i * comp + c] = v.toShort() } }; p += size * 2; return o }
        fun raw(size: Int) = b.copyOfRange(p, p + size).also { p += size }
        val n = u16(); val base = nums(n * 3, 3); val foot = u16(); val eyes = IntArray(4) { u16() }; val morph = HashMap<String, ShortArray>(); repeat(u8()) { val k = str(); morph[k] = nums(n * 3, 3) }; val cover = List(u8()) { str() }; val parts = HashMap<String, Part>()
        repeat(u8()) { val k = str(); val m = u16(); val f = u8(); val q = Part(m, f and 1 != 0, f and 2 != 0, f and 8 != 0); q.p = nums(m * 3, 3); q.nn = raw(m * 3); q.u = nums(m * 2, 2); q.i = nums(m * 4, 4); q.w = raw(m * 4); q.l = raw(m * 2); if (q.hair) { raw(m * 3); q.a = raw(m * 2) }
            if (f and 4 != 0) q.bits = IntArray(m) { val v = u16(); v or (u16() shl 16) }; for (l in 0..3) { val t = u16(); q.lv[l] = nums(t * 3, 1) }; parts[k] = q }
        return Data(base, foot, eyes, morph, cover, parts) }

    private const val U = 1f / 16000
    // where the joints are in the body as it was modelled: hip, knee under it, shoulder, elbow under it, and how far before the middle hip and shoulder lie
    private const val HIP = .835f; private const val KNEE = .385f; private const val SHOULDER = 1.283f; private const val ELBOW = .222f; private const val HIPY = .010f; private const val SHOULDERY = -.012f

    /** The body of [d] in the fineness [level] (0 right before one, 3 far off); the mesh carries its joints and its paint. Null when the shapes are not there. */
    fun make(d: SDoll, level: Int): SMesh? { val t = data ?: return null; val m = SMesh(1 shl (if (level == 0) 18 else if (level == 1) 16 else 14))
        // how every point of the bare body has moved for the build and the face asked for
        val n3 = t.base.size; var moved: FloatArray? = null; fun add(k: String, v: Float) { val q = t.morph[k] ?: return; if (abs(v) < .004f) return; val o = moved ?: FloatArray(n3).also { moved = it }; for (i in 0 until n3) o[i] += q[i] * v * U }
        if (d.man) { add("erkek", .92f); add("omuz-", .55f) }; for ((i, q) in StreetBody.KNOBS.withIndex()) { val v = d.form.getOrElse(i) { 0f } * q.old; if (v == 0f || level > 1 && i > 6) continue; when (val k = q.key) { "kilo" -> add(if (v > 0) "kilo" else "zayif", abs(v)); "kas" -> add("kas", max(0f, v)); "gogus" -> if (!d.man && v < 0) add("gogus-", -v * 1.6f); else -> add(if (v > 0) "$k+" else "$k-", abs(v)) } }
        StreetBody.shape(t.base, U, d.form, d.man, level < 2, moved ?: FloatArray(n3).also { moved = it })
        val mv = moved; val footz = if (mv != null) mv[t.foot * 3 + 2] else 0f; val lift = -footz + floatArrayOf(0f, .066f, .037f, .027f, .013f)[d.shoe.k.coerceIn(0, 4)] + .003f
        // the joints go with the points round them
        fun joint(z0: Float, x0: Float, part: Int): Float { if (mv == null) return 0f; var s = 0f; var n = 0; for (i in 0 until n3 / 3 step 3) { val z = t.base[i * 3 + 2] * U; if (abs(z - z0) < .02f && abs(abs(t.base[i * 3] * U) - x0) < .06f) { s += mv[i * 3 + part]; n++ } }; return if (n == 0) 0f else s / n }
        val hipz = joint(HIP, .12f, 2); val kneez = joint(HIP - KNEE, .11f, 2); val shz = joint(SHOULDER, .17f, 2); val elz = joint(SHOULDER - ELBOW, .22f, 2)
        val paint = FloatArray(6 + 36 + 2); paint[42] = when (d.low.k) { 1 -> .10f; 2, 3 -> .05f; 4 -> .02f; 5, 10 -> 0f; else -> -.02f }; paint[0] = HIP + hipz + lift; paint[1] = KNEE + hipz - kneez; paint[2] = SHOULDER + shz + lift; paint[3] = ELBOW + shz - elz; paint[4] = HIPY + joint(HIP, .12f, 1) * .5f; paint[5] = SHOULDERY + joint(SHOULDER, .17f, 1) * .5f
        fun q(i: Int, c: Int, a: Float) { val o = 6 + i * 4; paint[o] = (c shr 16 and 255) / 255f; paint[o + 1] = (c shr 8 and 255) / 255f; paint[o + 2] = (c and 255) / 255f; paint[o + 3] = a }
        q(0, d.tone, d.liner); q(1, d.lip, d.lipA); q(2, d.shad, d.shadA); q(3, 0xD96A72, d.blush); q(4, d.brow, .92f); q(5, d.eye, (if (d.paint) 1f else 0f) + (if (d.ink) 2f else 0f)); q(6, d.top.c2, d.freckle); q(7, d.low.c2, if (d.man) .45f else 0f); q(8, if (d.over.k > 0) d.over.c2 else d.sock.c2, if (d.lipA > .5f) .5f else .25f); m.doll = paint

        var cover = 0; fun covers(k: String) { val i = t.cover.indexOf(k); if (i >= 0) cover = cover or (1 shl i) }
        val deep = level < 2; val layers = if (deep) StreetBody.Layers() else null
        /** Where the points of [p] lie on this body, each on the points of the bare one it hangs on. */
        fun place(p: Part, used: BooleanArray, waisted: Boolean, hide: Int, out: Float, tuck: Float): FloatArray { val n = p.n; val pos = FloatArray(n * 3)
            // what lies over another thing stands a little off it, what is under one lies closer: so nothing shows through, however the body is drawn out
            val under = p.bits; val sink = if (d.man) -.013f else -.007f
            for (v in 0 until n) if (used[v]) { var a = p.p[v * 3] * U; var b = p.p[v * 3 + 1] * U; var e = p.p[v * 3 + 2] * U; val o9 = out + (if (e > tuck) -.007f * soft(tuck, tuck + .05f, e) else 0f) + (if (hide != 0 && under != null && under[v] and hide != 0) sink else 0f); if (o9 != 0f) { a += p.nn[v * 3] / 127f * o9; b += p.nn[v * 3 + 1] / 127f * o9; e += p.nn[v * 3 + 2] / 127f * o9 }; if (waisted) { val t9 = soft(.72f, .92f, e); a *= 1f - .085f * t9; b = .03f + (b - .03f) * (1f - .13f * t9) }; if (mv != null) for (j in 0..3) { val w = p.w[v * 4 + j].toInt() and 255; if (w == 0) continue; val g = (p.i[v * 4 + j].toInt() and 0xffff) * 3; val f = w / 255f; a += mv[g] * f; b += mv[g + 1] * f; e += mv[g + 2] * f }; if (p.hair) { val t9 = .013f * soft(1.50f, 1.38f, e); a += p.nn[v * 3] / 127f * t9; b += p.nn[v * 3 + 1] / 127f * t9 }; pos[v * 3] = a; pos[v * 3 + 1] = b; pos[v * 3 + 2] = e + lift }
            return pos }
        if (layers != null) t.parts["body"]?.let { p -> val ix = p.lv[level] ?: return@let; val used = BooleanArray(p.n); for (i in ix) used[i.toInt() and 0xffff] = true; val pos = place(p, used, false, 0, 0f, 9f); layers.begin(.765f + hipz + lift, pos, p.l, used); layers.add(pos, p.l, ix) }
        // what is put on waits until all of it is, so that what lies under another piece can be drawn in under it
        class Job(val pos: FloatArray, val part: ByteArray, val used: BooleanArray, val ix: ShortArray, val only: BooleanArray?, val adds: Boolean, val draw: (FloatArray) -> Unit); val jobs = ArrayList<Job>()
        /** Puts one part on: [kind] is how the shader draws it, [style] its cloth; [cut] leaves out all of it above that height, [hide] is looked up in the body's own list of what is covered; [gap]: how far it stays over what is on already (below 0: it lies where it was made), [adds]: whether what comes after lies over it. */
        fun put(name: String, kind: Float, c: Int, style: Int, cut: Float = 9f, hide: Int = 0, tip: Int = -1, out: Float = 0f, tuck: Float = 9f, arms: Boolean = true, gap: Float = -1f, adds: Boolean = false, from: Float = .02f, /** Only those faces all of whose corners lie there, as the body was modelled. */ slim: Boolean = false, keep: ((Float, Float, Float) -> Boolean)? = null) { val p = t.parts[name] ?: return; val ix = p.lv[level] ?: return; if (ix.isEmpty()) return; val n = p.n; val waisted = kind == SKIRT || name == "a_waist"; val used = BooleanArray(n); for (i in ix) used[i.toInt() and 0xffff] = true
            val pos = place(p, used, waisted, hide, out, tuck); if (slim) for (v in 0 until n) if (used[v]) { val t9 = soft(.98f, .62f, pos[v * 3 + 2] - lift); pos[v * 3] *= 1f - .27f * t9; pos[v * 3 + 1] = .01f + (pos[v * 3 + 1] - .01f) * (1f - .34f * t9) }; val moved1 = mv != null || layers != null && gap >= 0f; val only = if (cut < 9f) BooleanArray(n) { p.p[it * 3 + 2] * U < cut + .004f } else null; if (layers != null && gap >= 0f) { layers.over(pos, p.l, used, gap, from); if (adds) layers.add(pos, p.l, ix, only) }
            fun draw(pos: FloatArray) {
            // a body of another build is lit as it is now: by how much its faces have turned
            var turn: FloatArray? = null; if (moved1 && !p.hair && level < 2) { val o = FloatArray(n * 3); fun faces(at: (Int, Int) -> Float, s: Float) { val w = FloatArray(n * 3); for (i in 0 until ix.size / 3) { val a = ix[i * 3].toInt() and 0xffff; val b = ix[i * 3 + 1].toInt() and 0xffff; val e = ix[i * 3 + 2].toInt() and 0xffff; val ux = at(b, 0) - at(a, 0); val uy = at(b, 1) - at(a, 1); val uz = at(b, 2) - at(a, 2); val vx = at(e, 0) - at(a, 0); val vy = at(e, 1) - at(a, 1); val vz = at(e, 2) - at(a, 2)
                        val nx = uy * vz - uz * vy; val ny = uz * vx - ux * vz; val nz = ux * vy - uy * vx; for (q in intArrayOf(a, b, e)) { w[q * 3] += nx; w[q * 3 + 1] += ny; w[q * 3 + 2] += nz } }
                    for (v in 0 until n) if (used[v]) { val l = sqrt(w[v * 3] * w[v * 3] + w[v * 3 + 1] * w[v * 3 + 1] + w[v * 3 + 2] * w[v * 3 + 2]); if (l > 1e-12f) for (j in 0..2) o[v * 3 + j] += s * w[v * 3 + j] / l } }
                faces({ v, j -> pos[v * 3 + j] }, 1f); faces({ v, j -> p.p[v * 3 + j] * U }, -1f); turn = o }
            val body = p.face && keep == null; val bits = p.bits; m.style = style; fun kept(v: Int) = keep == null || keep(p.p[v * 3] * U, p.p[v * 3 + 1] * U, p.p[v * 3 + 2] * U)
            var i = 0; while (i < ix.size) { val a = ix[i].toInt() and 0xffff; val b = ix[i + 1].toInt() and 0xffff; val e = ix[i + 2].toInt() and 0xffff; i += 3; if (keep != null && !(kept(a) && kept(b) && kept(e))) continue
                if (!arms && p.l[a * 2] > 2 && p.l[b * 2] > 2 && p.l[e * 2] > 2) continue; if (hide != 0 && bits != null && bits[a] and bits[b] and bits[e] and hide != 0) continue; val za = p.p[a * 3 + 2] * U; val zb = p.p[b * 3 + 2] * U; val ze = p.p[e * 3 + 2] * U; if (cut < 9f && za > cut && zb > cut && ze > cut) continue
                val snip = cut < 9f && (za > cut || zb > cut || ze > cut)
                /** The corner [v]; with [v2], the place [f] of the way to it, where the edge is cut. */
                fun corner(v: Int, v2: Int = v, f: Float = 0f) { m.part = p.l[v * 2].toInt(); val w = (p.l[v * 2 + 1].toInt() and 255) / 255f; var nx = p.nn[v * 3] / 127f; var ny = p.nn[v * 3 + 1] / 127f; var nz = p.nn[v * 3 + 2] / 127f; turn?.let { nx += it[v * 3]; ny += it[v * 3 + 1]; nz += it[v * 3 + 2]; val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f); nx /= l; ny /= l; nz /= l }
                    var x = p.u[v * 2] / 500f; var y = p.u[v * 2 + 1] / 500f; var col = c; if (keep != null && p.face) { x = p.p[v * 3] * U * 5f; y = p.p[v * 3 + 2] * U * 5f }
                    if (body) { x = (p.u[v * 2].toInt() and 0xffff) / 65535f; y = 1f - (p.u[v * 2 + 1].toInt() and 0xffff) / 65535f; if (p.head) { x = (x * 2048f - 260f) / 2048f; y = (y * 2048f - 350f) / 2048f } else { x *= .5f; y *= .5f; val z9 = p.p[v * 3 + 2] * U; val k9 = 1f - .36f * soft(1.33f, 1.40f, z9) * soft(.11f, .06f, abs(p.p[v * 3] * U)); col = StreetWorld.shade(0xFFFFFF, k9) } }
                    else if (p.hair) { x = (1040f + (p.u[v * 2].toInt() and 0xffff) / 60000f * 1008f) / 2048f; y = (1424f + (1f - (p.u[v * 2 + 1].toInt() and 0xffff) / 60000f) * 624f) / 2048f; val g = p.a!!; val along = (g[v * 2].toInt() and 255) / 255f; val r = (g[v * 2 + 1].toInt() and 255) / 255f; val dark = if (c shr 8 and 255 > 0x60) .84f else .74f
                        col = if (tip >= 0) StreetHead.mix(c, tip, soft(.35f, .9f, along + (r - .5f) * .25f)) else c; col = StreetWorld.shade(col, (dark + (1f - dark) * soft(0f, .22f, along)) * (.86f + .21f * r)) }
                    if (f > 0f) m.v(pos[v * 3] + (pos[v2 * 3] - pos[v * 3]) * f, pos[v * 3 + 1] + (pos[v2 * 3 + 1] - pos[v * 3 + 1]) * f, pos[v * 3 + 2] + (pos[v2 * 3 + 2] - pos[v * 3 + 2]) * f, nx, ny, nz, col, x + (p.u[v2 * 2] - p.u[v * 2]) / 500f * f, y + (p.u[v2 * 2 + 1] - p.u[v * 2 + 1]) / 500f * f, kind - .45f * (1f - w)) else m.v(pos[v * 3], pos[v * 3 + 1], pos[v * 3 + 2], nx, ny, nz, col, x, y, kind - .45f * (1f - w)) }
                if (!snip) { corner(a); corner(b); corner(e) } else { // the hem is cut straight, not along the triangles
                    val c3 = intArrayOf(a, b, e); val z3 = floatArrayOf(za, zb, ze); val k = (0..2).first { (z3[it] > cut) != (z3[(it + 1) % 3] > cut) && (z3[it] > cut) != (z3[(it + 2) % 3] > cut) }; val i0 = c3[k]; val i1 = c3[(k + 1) % 3]; val i2 = c3[(k + 2) % 3]; val f1 = (cut - z3[k]) / (z3[(k + 1) % 3] - z3[k]); val f2 = (cut - z3[k]) / (z3[(k + 2) % 3] - z3[k])
                    if (z3[k] <= cut) { corner(i0); corner(i0, i1, f1); corner(i0, i2, f2) } else { corner(i0, i1, f1); corner(i1); corner(i2); corner(i0, i1, f1); corner(i2); corner(i0, i2, f2) } } } }
            if (layers == null || gap < 0f && name != "body") draw(pos) else jobs += Job(pos, p.l, used, ix, only, adds || kind == LACE, ::draw) }
        fun cloth(name: String, q: SCloth, fab: Int, slot: Int, cut: Float = 9f, skirt: Boolean = false, out: Float = 0f, tuck: Float = 9f, arms: Boolean = true, gap: Float = -1f, adds: Boolean = false) { put(name, if (skirt) SKIRT else CLOTH, q.c, (if (q.pat == 6) DENIM else fab) + 10 * q.pat + 70 * slot, cut, out = out, tuck = tuck, arms = arms, gap = gap, adds = adds); covers(name) }
        fun plain(name: String, c: Int, fab: Int, slot: Int = 2, cut: Float = 9f, out: Float = 0f, gap: Float = -1f, adds: Boolean = false, from: Float = .02f) = put(name, CLOTH, c, fab + 70 * slot, cut, out = out, gap = gap, adds = adds, from = from)
        fun metal(name: String, c: Int = 0xDFE0E8, cut: Float = 9f, gap: Float = -1f, from: Float = .02f) = put(name, METAL, c, 0, cut, gap = gap, from = from)

        val top = d.top.k - 1; val low = d.low.k - 1; val big = top == 6 || top == 7 || top == 8 || top == 2 || top == 5; val skirt = low in 0..3; val coat = d.over.k > 0
        // a wide top hangs over the skirt: what of the skirt would show through it is left out
        val cut = if (!skirt) 9f else when (top) { 6 -> .825f; 8 -> .945f; 5 -> .935f; 2 -> 1.03f; else -> 9f }
        // from the skin outward, each over what is on already: stockings, then the shirt that is tucked in, the skirt or trousers, the wide top over them, the coat
        val leg = if (low in 5..8) .115f else if (low == 4 || low == 9) .69f else 9f
        when (d.sock.k) { 1 -> { put("l_lace", LACE, d.sock.c, 1, gap = .0014f, adds = true); plain("l_band", d.sock.c, SATIN, gap = .002f); covers("l_lace") }; 2 -> put("l_tights", LACE, d.sock.c, 1, leg, gap = .0014f); 3 -> put("l_tights", LACE, d.sock.c, 2, leg, gap = .0014f); 4, 5 -> cloth(SOCKS[d.sock.k - 1], d.sock, if (d.sock.k == 5) RIB else COTTON, 2, leg, gap = .002f, adds = true) }
        // the leg of a pair of trousers falls over the shaft of the boot
        val shaft = if (low in 5..7 && d.shoe.k < 3) (if (d.shoe.k == 1) .15f else .11f) else 9f
        fun shoes() { if (d.shoe.k > 0) { val s = SHOES[d.shoe.k - 1]; put(s, CLOTH, d.shoe.c, SHOEF[d.shoe.k - 1] + 10 * d.shoe.pat + 140, shaft, gap = .0025f, adds = true, from = .10f); if (shaft > 8f) covers(s); plain(s + "_s", when (d.shoe.k) { 3 -> 0xF4F3F0; 4 -> d.shoe.c; else -> 0x100F11 }, RUBBER); if (d.shoe.k == 1) { plain("s_boot_b", 0x0C0B0D, HIDE, cut = shaft, gap = .003f, from = .10f); metal("s_boot_m", cut = shaft, gap = .005f, from = .10f) }; if (d.shoe.k == 3) plain("s_lace", 0xFFFFFF, COTTON) } }
        val to = (if (d.man) .004f else 0f) + (if (coat) -.004f else 0f)
        fun shirt() { cloth(TOPS[top], d.top, TOPF[top], 0, out = to, arms = !coat, gap = if (big) .0055f else .0028f, adds = true); if (top == 6) { plain("u_hoodie_r", d.top.c, RIB, gap = .001f, adds = true); cloth("u_hood", d.top, COTTON, 0); cloth("u_pocket", d.top, COTTON, 0, gap = .004f, adds = true); if (level < 2) plain("u_cord", 0xFFFFFF, COTTON, gap = .004f) }; if (top == 7) plain("u_crop_r", d.top.c, RIB, gap = .001f); if (top == 5 && level < 2) plain("u_button", 0xF4F0EA, RUBBER, gap = .002f) }
        val tuck = if (skirt || !big && d.over.k != 2) 9f else .86f
        fun lower() { if (skirt) { put("b_short", CLOTH, StreetWorld.shade(d.low.c, .8f), SPORT, gap = .002f); covers("b_short") }; cloth(LOWS[low], d.low, LOWF[low], 1, cut, skirt, out = if (d.man && !skirt) .003f else 0f, tuck = tuck, gap = .0035f, adds = true); if (low == 0) cloth("a_tier2", d.low, TWILL, 1, cut, true, gap = .003f); if (low == 1 && cut > 8f) plain("a_waist", d.low.c, TWILL, gap = .003f, adds = true); if (low == 6) cloth("a_pocket", d.low, TWILL, 1, gap = .003f) }
        if (shaft < 9f) shoes(); if (big) { lower(); shirt() } else { shirt(); lower() }; if (shaft > 8f) shoes()
        if (coat) { val f = if (d.over.k == 1) HIDE else TWILL; val co = if (d.man) .004f else .002f; cloth(OVERS[d.over.k - 1], d.over, f, 2, out = co, gap = .006f, adds = true); if (d.over.k == 2) cloth("o_lapel", d.over, f, 2, out = co + .001f, gap = .002f) }
        // a white coat falls to the knee and stands open before
        if (d.kit and 8 != 0) put("a_flare", SKIRT, d.over.c, TWILL + 140, out = .006f, gap = .010f, adds = true, slim = true) { x, y, _ -> y < .02f || abs(x) > .062f }
        fun has(i: Int): Boolean { return d.acc shr i and 1 == 1 }; val loose = big || coat
        if (has(0) && !d.man) { put("g_lace", LACE, 0x070608, 0); plain("g_edge", 0x0A090B, SATIN) }; if (has(1) && !loose && !d.man) { plain("k_corset", 0x0B0A0C, HIDE, gap = .003f, adds = true); plain("k_strap", 0x0A090B, PATENT, gap = .002f, adds = true); metal("k_metal", gap = .002f); if (has(2)) metal("k_spine") }
        if (has(3) && top != 6 && top != 7 && top != 8 && top != 3) { metal("k_neck"); plain("k_choker", 0x0A090B, HIDE) }; if (has(4)) { metal("k_ring"); if (!coat && top in intArrayOf(0, 1, 9, 4)) metal("k_arm") }
        if (has(5) && low in 4..8 && d.over.k != 2 && top != 6 && top != 8 && top != 5) { plain("a_belt", 0x17120F, HIDE, gap = .003f, adds = true); metal("a_buckle", 0xD9C48A, gap = .002f) }
        if (has(6)) { plain("h_phone", d.accC, RUBBER); plain("h_phone_p", 0xF7F2F4, HIDE); plain("h_phone_l", 0xFF5FB0, RUBBER) }; if (has(7)) plain("h_glass", 0x0C0B0D, RUBBER); if (has(8) && !has(6)) plain("h_beanie", d.accC, KNIT); if (has(9)) metal("k_ear", 0xE9CF8C)
        val tip = if (d.tipC == d.hairC) -1 else d.tipC; put("H_cap", HAIR, StreetWorld.shade(d.hairC, .70f), 1); val h = HAIRS[d.hair]; put(h, HAIR, d.hairC, 0, tip = tip); if (d.hair == 2 || d.hair == 3) plain(h + "_t", if (d.hairC shr 16 > 0xE0) 0xFF8FC4 else 0x141216, SATIN)
        put("head", FACE, 0xFFFFFF, 0); put("body", BODY, 0xFFFFFF, 0, hide = cover); if (layers != null) { for (k in jobs.size - 2 downTo 0) { val j = jobs[k]; layers.under(j.pos, j.part, j.used, .003f); if (j.adds) layers.add(j.pos, j.part, j.ix, j.only, true) }; layers.under(jobs.last().pos, jobs.last().part, jobs.last().used, .0085f); for (j in jobs) j.draw(j.pos); if (d.kit and 3 != 0) worn(m, d.kit, SHOULDER + shz + lift) { x, z -> var y = .06f; for (j in jobs) for (v in j.used.indices) if (j.used[v] && j.part[v * 2] < 1 && abs(j.pos[v * 3] - x) < .022f && abs(j.pos[v * 3 + 2] - z) < .02f) y = max(y, j.pos[v * 3 + 1]); y } }; if (level < 2 && (!d.man || d.liner > .3f)) put("lash", CLOTH, 0x070506, RUBBER + 140)
        // a mask over the nose, the mouth and the chin: that part of the face itself, a hair's breadth off it
        if (d.kit and 4 != 0) { val at = t.eyes[0]; var ze = 0f; var ye = 0f; for (i in at until at + t.eyes[1]) { ze += t.base[i * 3 + 2] * U / t.eyes[1]; ye += t.base[i * 3 + 1] * U / t.eyes[1] }; put("head", CLOTH, 0x9CC9DC, COTTON + 140, out = .0085f) { x, y, z -> z < ze - .017f - abs(x) * .20f && z > ze - .128f && y > ye - .072f } }
        // the eyes: two balls behind the lids, the iris before
        if (level < 3) for (e in 0..1) { val at = t.eyes[e * 2]; val k = t.eyes[e * 2 + 1]; var x = 0f; var y = 0f; var z = 0f; fun g(i: Int, j: Int): Float { return t.base[i * 3 + j] * U + (mv?.get(i * 3 + j) ?: 0f) }; for (i in at until at + k) { x += g(i, 0) / k; y += g(i, 1) / k; z += g(i, 2) / k }; val r = .0146f; m.part = 0; m.style = 0; val a9 = if (level == 0) 20 else 8; val b9 = if (level == 0) 12 else 5
            fun c(i: Int, j: Int) { val th = PI.toFloat() * .55f * j / b9; val ph = 2 * PI.toFloat() * i / a9; val nx = sin(th) * cos(ph); val nz = sin(th) * sin(ph); val ny = cos(th); val rr = sin(th); val out = if (rr < .5f) .055f * (1 - (rr / .5f).pow(2)) else 0f; m.v(x + nx * r, y + (ny + out) * r, z + nz * r + lift, nx, ny, nz, 0xFFFFFF, nx, nz, EYE) }
            for (i in 0 until a9) for (j in 0 until b9) { c(i, j); c(i, j + 1); c(i + 1, j + 1); if (j > 0) { c(i, j); c(i + 1, j + 1); c(i + 1, j) } } }
        rest(m, paint); m.part = 0; m.style = 255; return m }
    /** How the arms have to be drawn in to hang down beside the body: measured on the finished body, clothes and all, for every build. The slopes above and below the elbow go into [paint]. */
    private fun rest(m: SMesh, paint: FloatArray) { val top = paint[2]; val elbow = top - paint[3]; val hand = elbow - .20f; val s = FloatArray(6); var side = 0f; val st = SMesh.STRIDE; var i = 0
        while (i < m.n) { val part = m.a[i + 3] ushr 24; val x = abs(Float.fromBits(m.a[i])); val z = Float.fromBits(m.a[i + 2]); if (part == 3 || part == 4) { val k = if (abs(z - elbow) < .025f) 0 else if (abs(z - hand) < .03f) 1 else -1; if (k >= 0) { s[k * 2] += x; s[k * 2 + 1] += 1f } } else if (abs(z - hand) < .06f && x < .40f) { s[4] = max(s[4], x) } else if (abs(z - elbow) < .04f && x < .35f) side = max(side, x); i += st }
        if (s[1] < 1f || s[3] < 1f) return; val e = s[0] / s[1]; val h = s[2] / s[3]; val shoulder = .172f + max(0f, (top - 1.36f) * .35f); val e1 = min(e, max(shoulder + .030f, side + .045f)); val h1 = min(h + .02f, max(e1 + .012f, s[4] + .040f)); paint[42] = (e1 - e) / paint[3]; paint[43] = ((h1 - h) - (e1 - e)) / .20f }
    /** What hangs on the clothes of a trade: a stethoscope round the neck, a badge on the breast. [s] is how high the shoulders are, [f] how far before the middle the cloth lies there. */
    private fun worn(m: SMesh, kit: Int, s: Float, f: (Float, Float) -> Float) { m.part = 0; m.style = RUBBER + 140; fun tube(vararg p: Float) { for (i in 0 until p.size / 3 - 1) { val o = i * 3; m.limb(p[o], p[o + 1], p[o + 2], p[o + 3], p[o + 4], p[o + 5], .0048f, .0048f, .0048f, .0048f, 7, 0x20262C, CLOTH) } }
        if (kit and 1 != 0) { fun q(x: Float, z: Float): FloatArray { return floatArrayOf(x, f(x, z) + .006f, z) }; val c = q(-.015f, s - .20f); for (g in floatArrayOf(-1f, 1f)) { val a = q(g * .070f, s + .035f); val b = q(g * .066f, s - .04f); val e = q(g * .052f, s - .12f); tube(0f, -.072f, s + .118f, g * .048f, -.050f, s + .112f, g * .068f, 0f, s + .092f, *a, *b, *e, *(if (g < 0) c else q(.050f, s - .21f))) }; tube(*q(-.052f, s - .12f), *c, *q(.018f, s - .235f), *q(.050f, s - .21f))
            val e = q(.050f, s - .225f); m.limb(e[0], e[1] - .003f, e[2], e[0], e[1] + .008f, e[2], .017f, .017f, .015f, .015f, 14, 0xD6DCE0, METAL) }
        if (kit and 2 != 0) { val x = -.082f; val z = s - .115f; val y = f(x, z) + .004f; m.box(x, y, .052f, .004f, z - .036f, z + .036f, 0xF6F7F5, CLOTH); m.box(x, y + .001f, .052f, .004f, z + .018f, z + .036f, 0x2F6EA5, CLOTH); m.box(x - .012f, y + .001f, .018f, .004f, z - .018f, z + .010f, 0xC9A58C, CLOTH); m.box(x + .012f, y + .001f, .016f, .004f, z - .004f, z + .001f, 0x5A646C, CLOTH); m.box(x, y - .001f, .012f, .006f, z + .034f, z + .046f, 0xAEB6BA, METAL) } }
    private fun soft(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }

    /** The kinds of surface only these people have; what follows the point is how much a corner goes with its limb. */
    const val BODY = 130f; const val CLOTH = 131f; const val HAIR = 132f; const val LACE = 133f; const val METAL = 134f; const val SKIRT = 135f; const val FACE = 136f; const val EYE = 137f

    // ------------------------------------------------------------ outfits, and people off the street
    private fun acc(vararg i: Int): Int { var o = 0; for (k in i) o = o or (1 shl k); return o }
    /** Whole outfits, with the hair and the face that go with them. */
    val SETS: List<Pair<Pair<String, String>, SDoll>> = listOf(
        ("Goth" to "Gotik") to SDoll(),
        ("Pink gamer" to "Pembe oyuncu") to SDoll(top = SCloth(7, 0xF59CC4), low = SCloth(2, 0xFFF3F8), sock = SCloth(4, 0xFFFFFF, 1, 0xF27FB2), shoe = SCloth(3, 0xFFFFFF), acc = acc(6), hair = 2, hairC = 0xF2A3C7, tipC = 0xC9B3F5, lip = 0xD9688F, lipA = .75f, shad = 0xE88FB4, shadA = .4f, liner = .55f, eye = 0x6AA6DC, ink = false),
        ("Dark academia" to "Koyu akademi") to SDoll(top = SCloth(4, 0xE9DFCC), low = SCloth(2, 0x4B3427, 2, 0x1F2D24), over = SCloth(2, 0x3A2D27), sock = SCloth(3, 0x1A1210), shoe = SCloth(4, 0x2A1712), acc = acc(7), hair = 1, hairC = 0x6B4230, tipC = 0x6B4230, lip = 0x9C4A46, lipA = .6f, shad = 0x5A3426, shadA = .45f, liner = .4f, eye = 0x6F7A44, brow = 0x1C1412, ink = false),
        ("Street" to "Sokak") to SDoll(top = SCloth(8, 0x17171A), low = SCloth(7, 0x5D6148, 5, 0x3D4632), sock = SCloth(), shoe = SCloth(3, 0xE9E9EA), acc = acc(8, 4), accC = 0x1B1B1E, hair = 4, hairC = 0x141114, tipC = 0x141114, lip = 0xB06A62, lipA = .5f, shad = 0x2A2022, shadA = .3f, liner = .6f, eye = 0x5A3A22, brow = 0x1C1412),
        ("Cyber" to "Siber") to SDoll(top = SCloth(2, 0x101218), over = SCloth(1, 0x14161D), low = SCloth(9, 0x0F1016), sock = SCloth(), shoe = SCloth(1, 0x0B0C10), acc = acc(7, 4, 5, 3), hair = 4, hairC = 0xDFE6EE, tipC = 0x36C9FF, lip = 0x2A1A3A, lipA = .8f, shad = 0x1B3A6A, shadA = .8f, eye = 0x46D0E8),
        ("Flowers" to "Çiçekli") to SDoll(top = SCloth(5, 0xFBEEE0, 3, 0xE0637C), low = SCloth(3, 0xFBEEE0, 3, 0xE0637C), sock = SCloth(), shoe = SCloth(4, 0xD8A48F), acc = acc(9), hair = 1, hairC = 0xD9A860, tipC = 0xD9A860, lip = 0xD8707A, lipA = .6f, shad = 0xD79A7C, shadA = .3f, liner = .25f, eye = 0x5C8F5A, ink = false, freckle = .5f),
        ("Evening" to "Gece") to SDoll(top = SCloth(5, 0x6D0F24), low = SCloth(4, 0x6D0F24), sock = SCloth(), shoe = SCloth(4, 0x2B060E), acc = acc(9), hair = 3, hairC = 0x2C1A16, tipC = 0x2C1A16, lip = 0x8C1226, lipA = .95f, shad = 0x2A1512, shadA = .65f, liner = .9f, eye = 0x6B4A2A, brow = 0x1C1412, ink = false),
        ("Sport" to "Spor") to SDoll(top = SCloth(10, 0x3F8F8A), low = SCloth(9, 0x23434A), sock = SCloth(5, 0xFFFFFF), shoe = SCloth(3, 0xF6F6F6), acc = 0, hair = 3, hairC = 0xA9672F, tipC = 0xA9672F, lip = 0xC98474, lipA = .3f, shad = 0xCAA08C, shadA = .1f, liner = .15f, eye = 0x5C8F5A, brow = 0x1C1412, ink = false),
        ("Winter" to "Kış") to SDoll(top = SCloth(9, 0xD9CDBD), low = SCloth(6, 0x4D6482, 6), sock = SCloth(), shoe = SCloth(2, 0x5A3A26), acc = acc(8), accC = 0xA63F3F, hair = 0, hairC = 0x8C4A2C, tipC = 0x8C4A2C, lip = 0xB5564F, lipA = .6f, shad = 0x7A4A3A, shadA = .35f, liner = .4f, eye = 0x6F8F9C, brow = 0x1C1412, ink = false),
        ("Y2K" to "Y2K") to SDoll(top = SCloth(3, 0xFFD7E8, 4, 0xE8457F), low = SCloth(8, 0x7D9CC4, 6), sock = SCloth(), shoe = SCloth(3, 0xFFFFFF), acc = acc(5, 9), hair = 2, hairC = 0xF3DCAE, tipC = 0xF59CC4, lip = 0xE07A9C, lipA = .8f, shad = 0x7FB4E6, shadA = .55f, liner = .6f, eye = 0x4D86C4, ink = false),
        ("Office" to "Ofis") to SDoll(top = SCloth(6, 0xF7F6F3), over = SCloth(2, 0x22252D), low = SCloth(8, 0x22252D), sock = SCloth(), shoe = SCloth(2, 0x111114), acc = acc(5), hair = 3, hairC = 0x3B241B, tipC = 0x3B241B, lip = 0xA8504C, lipA = .6f, shad = 0x5A3A30, shadA = .35f, liner = .45f, eye = 0x5A3A22, brow = 0x1C1412, ink = false),
        ("Rock" to "Rock") to SDoll(top = SCloth(3, 0x1A1A1C), over = SCloth(1, 0x0F0E10), low = SCloth(5, 0x23252C, 6), sock = SCloth(2, 0x050505), shoe = SCloth(1, 0x0A090B), acc = acc(5, 3, 4), hair = 1, hairC = 0x1A1417, tipC = 0xB3202E, lip = 0x5C0D1C, lipA = .95f, shad = 0x120C10, shadA = .8f, eye = 0x6F8A5A, brow = 0x1C1412),
        // more of the dark ones
        ("Romantic goth" to "Romantik gotik") to SDoll(top = SCloth(5, 0x14101A), low = SCloth(4, 0x14101A), sock = SCloth(1, 0x070608), hair = 1, hairC = 0x120E12, tipC = 0x4A1020, lip = 0x5A0A18, shad = 0x2A0A14, eye = 0x7F9AA6, brow = 0x1C1412, acc = acc(0, 1, 3, 4, 9)),
        ("Pastel goth" to "Pastel gotik") to SDoll(top = SCloth(8, 0x1A161E), low = SCloth(2, 0xC9B3E8, 2, 0x2A2432), sock = SCloth(4, 0x17131A, 1, 0xC9B3E8), shoe = SCloth(1, 0x141016), hair = 2, hairC = 0xC9B3F5, tipC = 0xF2A3C7, lip = 0x6A3A6A, lipA = .8f, shad = 0x6A4A8A, shadA = .6f, eye = 0x9A86D0, acc = acc(4), paint = true),
        ("Punk" to "Punk") to SDoll(top = SCloth(2, 0x141216), over = SCloth(1, 0x121014), low = SCloth(2, 0x8A1420, 2, 0x14100F), sock = SCloth(2, 0x050505), shoe = SCloth(1, 0x0A090B), hair = 5, hairC = 0x141014, tipC = 0xC81E3A, lip = 0x120A0E, shad = 0x120C10, shadA = .9f, eye = 0x5C8F5A, acc = acc(2, 3, 4, 9), brow = 0x1C1412),
        ("Trad goth" to "Klasik gotik") to SDoll(top = SCloth(4, 0x0E0C10), low = SCloth(1, 0x0E0C10), sock = SCloth(2, 0x050505), hair = 5, hairC = 0x0E0B0E, tipC = 0x0E0B0E, lip = 0x120A0E, shad = 0x14080E, shadA = 1f, paint = true, eye = 0x8AA0AA, acc = acc(1, 2, 4), brow = 0x141012),
        ("Velvet" to "Kadife") to SDoll(top = SCloth(1, 0x3A0A18), low = SCloth(1, 0x3A0A18), sock = SCloth(3, 0x0A0608), shoe = SCloth(1, 0x09080A), hair = 0, hairC = 0x8A1420, tipC = 0x3A0A10, lip = 0x4A0814, shad = 0x3A0A18, eye = 0x6F8A5A, acc = acc(0, 1, 3, 4), brow = 0x2A1210),
        ("School" to "Okul") to SDoll(top = SCloth(6, 0xF6F5F1), low = SCloth(2, 0x23304A, 2, 0x6A1F2A), sock = SCloth(4, 0x1B2233), shoe = SCloth(4, 0x1C1512), hair = 3, hairC = 0x3A2418, tipC = 0x3A2418, lip = 0xC07A74, lipA = .35f, shadA = .1f, liner = .2f, eye = 0x5A3A22, brow = 0x1C1412, acc = acc(9), ink = false),
        ("Denim" to "Kot") to SDoll(top = SCloth(2, 0xF4F1EA), low = SCloth(6, 0x5A78A0, 6), sock = SCloth(), shoe = SCloth(3, 0xF6F6F6), hair = 1, hairC = 0x4A2F22, tipC = 0xA9672F, lip = 0xC43A4E, lipA = .6f, shadA = .2f, liner = .4f, eye = 0x5A3A22, brow = 0x1C1412, acc = acc(5, 9), ink = false))
    /** The same for men. */
    val MEN: List<Pair<Pair<String, String>, SDoll>> = run { val b = SDoll(man = true, sock = SCloth(), hair = 5, hairC = 0x4A2F22, tipC = 0x4A2F22, brow = 0x2B201C, lip = 0xC98474, lipA = .15f, shadA = 0f, liner = .12f, blush = .08f, eye = 0x8A5A2C, tone = 0xE3B7A1, ink = false, acc = 0)
        listOf(("Rock" to "Rock") to b.copy(top = SCloth(3, 0x1A1A1C), over = SCloth(1, 0x0F0E10), low = SCloth(6, 0x33445E, 6), shoe = SCloth(2, 0x1C1512), acc = acc(4, 5), ink = true),
            ("Casual" to "Günlük") to b.copy(top = SCloth(9, 0xE9E3D6), over = SCloth(1, 0x7C4C2A), low = SCloth(6, 0x2F4870, 6), shoe = SCloth(3, 0xE9E5DC), hair = 6, hairC = 0x3A2618, tipC = 0x3A2618),
            ("Goth" to "Gotik") to b.copy(top = SCloth(4, 0x0D0B0F), over = SCloth(2, 0x121014), low = SCloth(8, 0x0E0C10), shoe = SCloth(1, 0x09080A), hair = 5, hairC = 0x120E12, tipC = 0x120E12, tone = 0xECCABB, lip = 0x120A0E, lipA = .8f, shad = 0x1D0F18, shadA = .7f, liner = .9f, eye = 0x7F9AA6, acc = acc(4), ink = true),
            ("Street" to "Sokak") to b.copy(top = SCloth(7, 0x2A2C30), low = SCloth(7, 0x5D6148, 5, 0x3D4632), shoe = SCloth(3, 0xF0EEE9), hair = 6, hairC = 0x17120F, tipC = 0x17120F, acc = acc(8), accC = 0xC8742E),
            ("Office" to "Ofis") to b.copy(top = SCloth(6, 0xF7F6F3), over = SCloth(2, 0x22252D), low = SCloth(8, 0x22252D), shoe = SCloth(2, 0x111114), hair = 6, hairC = 0x2A1C14, tipC = 0x2A1C14, acc = acc(5, 7)),
            ("Sport" to "Spor") to b.copy(top = SCloth(3, 0x2E6AA0), low = SCloth(5, 0x1A1C20), sock = SCloth(5, 0xFFFFFF), shoe = SCloth(3, 0xF6F6F6), hair = 6, hairC = 0x6E4426, tipC = 0x6E4426),
            ("Summer" to "Yaz") to b.copy(top = SCloth(6, 0xDDE8EC, 3, 0x2E7A8A), low = SCloth(5, 0xB9A37C), shoe = SCloth(3, 0xF0EEE9), hair = 5, hairC = 0xA97A40, tipC = 0xC9A060, acc = acc(7))) }

    private val TOPC = intArrayOf(0xE8E6E0, 0x1E2022, 0x2F5D9E, 0xB03030, 0x2E7A4A, 0xD9A23A, 0x7A4A94, 0xD87A9A, 0x5AA8B8, 0x8A6A4A, 0x6E7478, 0xD9682E, 0x1F2F52, 0x5A1F2A, 0xC9B48E, 0x8FA88A, 0xF2F0EA, 0x17161B, 0xC8D4DE, 0xE6CFC2)
    private val LOWC = intArrayOf(0x2A2E38, 0x15171A, 0x8A7A5E, 0x5A5E62, 0x4A5A3A, 0x6A3A34, 0xC9C1AE, 0x3A2C24, 0x18171C, 0x23304A); private val JEANC = intArrayOf(0x33445E, 0x4D6482, 0x6F8FB4, 0x20242C, 0x7D9CC4, 0x2F4870)
    private val HAIRC = intArrayOf(0x17120F, 0x2A1C14, 0x3A2618, 0x4A2F22, 0x6B4230, 0x8A5A30, 0xA9672F, 0xC9A060, 0xE2CB98, 0x8C4A2C, 0x1A1417, 0x33211A); private val ODD = intArrayOf(0xB3202E, 0x6A3FA0, 0xD06A9A, 0x2E6A9A, 0x2E7A5A, 0xE9E2D8)
    private val SKINC = intArrayOf(0xECCABB, 0xE3B7A1, 0xE2B094, 0xD8A585, 0xC88D6B, 0xD09A78, 0xE6BCA4, 0x9A6242, 0x6C4029); private val EYEC = intArrayOf(0x5A3A22, 0x3B2417, 0x8A5A2C, 0x5C8F5A, 0x7F9AA6, 0x4D86C4, 0x6B4A2A)
    private val DARKC = intArrayOf(0x0E0C10, 0x1A1417, 0x2A1A30, 0x3A0A18, 0x14202E, 0x23252C, 0x4A1020); private val SOFTC = intArrayOf(0xF59CC4, 0xC9B3E8, 0xBFE0EA, 0xFBEEE0, 0xF6E3A8, 0xBFE3C8, 0xFFFFFF)
    /** [d] as the same person on another day: other pieces of the same kind of dress in colours that go with it, for the [season]; [r] draws the lots. */
    fun other(d: SDoll, season: Int, r: (Int) -> Int): SDoll { fun lum(c: Int): Int { return (c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255) }; fun of(a: IntArray): Int { return a[r(a.size)] }
        val dark = lum(d.top.c) < 500 && lum(d.low.c) < 700; val soft = !dark && lum(d.top.c) > 1700; val c = if (dark) DARKC else if (soft) SOFTC else TOPC
        fun dye(q: SCloth, a: IntArray): SCloth { if (q.k == 0 || r(100) < 30) return q; val x = if (q.pat == 6) of(JEANC) else of(a); return q.copy(c = x, c2 = if (q.pat in 1..4) of(if (dark) intArrayOf(0xB3202E, 0x6A3FA0, 0xD8D5D0, 0x8A1420) else TOPC) else q.c2) }
        // a skirt goes for a skirt, trousers for trousers; the top follows what is worn below
        val skirt = d.low.k in 1..4; var low = d.low; if (r(100) < 55) low = if (skirt) low.copy(k = if (r(3) > 0) 1 + r(3) else 4) else if (season == 0 && r(2) == 0) low.copy(k = 5) else { val k = intArrayOf(6, 7, 8, 9, 6, 8)[r(if (d.man) 3 else 6)]; if (k == low.k) low else if (k == 6) SCloth(6, of(JEANC), 6) else SCloth(k, if (dark) of(DARKC) else of(LOWC)) }
        if (season == 2 && low.k == 5) low = SCloth(6, of(JEANC), 6)
        val tops = if (d.man) (if (season == 0) intArrayOf(3, 6, 2, 3) else if (season == 2) intArrayOf(9, 7, 4) else intArrayOf(3, 6, 4, 7, 9)) else if (season == 0) intArrayOf(1, 2, 3, 5, 10) else if (season == 2) intArrayOf(4, 7, 8, 9) else intArrayOf(3, 4, 6, 8, 2, 9)
        var top = d.top; val off = season == 2 && top.k !in intArrayOf(4, 6, 7, 8, 9) || season == 0 && top.k in 7..9; if (off || r(100) < 50) { val k = tops[r(tops.size)]; top = SCloth(k, top.c, if (r(100) < 28) 1 + r(if (d.man) 2 else 4) else if (top.pat < 5) top.pat else 0, top.c2) }
        val over = if (season == 0) (if (r(5) == 0) d.over else SCloth()) else if (top.k == 7 || top.k == 9) SCloth() else if (d.over.k > 0 && r(4) > 0 || r(100) < (if (season == 2) 85 else 30)) SCloth(1 + r(2), if (dark) of(DARKC) else intArrayOf(0x0F0E10, 0x4A2C1C, 0x7C4C2A, 0x2A2C30, 0x22252D, 0x8A7A5E, 0x23304A)[r(7)]) else SCloth()
        val legs = skirt && low.k != 4; val sock = if (legs && (season == 2 || season == 1 && r(3) > 0)) (if (d.sock.k > 0 && r(2) == 0) d.sock else SCloth(2 + r(3), if (dark) 0x070608 else intArrayOf(0x141216, 0x2A2432, 0x3A2C24, 0xF2EFEA)[r(4)], 0, 0xD8D5D0).let { if (it.k == 4) it.copy(pat = 1) else it }) else if (legs || low.k == 5) (if (r(2) == 0) d.sock else SCloth()) else SCloth()
        val shoe = if (r(100) < 45) SCloth(if (d.man) 2 + r(2) else if (season == 0) 3 + r(2) else 1 + r(4), 0).let { it.copy(c = if (it.k == 3) intArrayOf(0xF0EEE9, 0x1C1C20, 0xC23A3A, 0x2F5E9E, 0xE9E5DC, 0xF2A3C7)[r(if (d.man) 5 else 6)] else intArrayOf(0x1C1512, 0x5A3A26, 0x2A1712, 0x111114, 0x0A090B)[r(5)]) } else d.shoe
        if (d.man && low.k == 5 && shoe.k < 3) low = SCloth(6, of(JEANC), 6)
        var acc = d.acc; repeat(2) { val b = 1 shl intArrayOf(3, 4, 5, 7, 9, 2, 4, 5)[r(8)]; acc = acc xor b }; if (season == 2 && r(3) == 0) acc = acc or 256 and 64.inv(); if (d.man) acc = acc and (1 or 2 or 4 or 512).inv()
        return d.copy(top = dye(top, c), low = dye(low, if (dark) DARKC else LOWC), over = over, sock = sock, shoe = shoe, acc = acc, accC = of(if (dark) DARKC else TOPC)) }

    /** The same sort of person at home: T-shirt, hoodie or jumper, soft trousers, socks or bare feet, nothing round the neck. */
    fun home(n: Int, woman: Boolean): SDoll { val d = chance(n * 3 + 1, woman, 1); fun of(j: Int, vararg v: Int): Int { return v[StreetShapes.mix(n * 17 + 3, j) % v.size] }; val soft = intArrayOf(0x8A8D90, 0xB9C4CC, 0x5A6E8C, 0xD8C7B0, 0xA3B79A, 0xE0D8C8, 0x6B6276, 0xC9A9A0, 0xBFD0D8, 0x9A6A6A)
        return d.copy(top = SCloth(of(1, 3, 4, 7, 9, 3, 4), soft[of(2, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9)], of(3, 0, 0, 0, 1), 0xF1EDE4), over = SCloth(), low = SCloth(if (woman) of(4, 8, 9, 8, 5) else of(4, 8, 8, 8), intArrayOf(0x3E4450, 0x8A8D90, 0x5C6470, 0xB5AFA4, 0x4A5A72)[of(5, 0, 1, 2, 3, 4)], of(6, 0, 0, 2)), sock = SCloth(), shoe = SCloth(if (woman) 4 else 3, soft[of(7, 0, 3, 5, 6)]), acc = d.acc and 128, lipA = d.lipA * .4f, shadA = 0f, liner = d.liner * .4f) }

    /** Those at work, sixteen of each trade by turns men and women: doctors in white coats, the theatre's in green with cap and mask, nurses, patients, the desk, the guards, the kitchen, the cleaners. */
    fun staff(n: Int, woman: Boolean): SDoll { val d = chance(n * 13 + 5, woman, 1); fun of(j: Int, vararg v: Int): Int { return v[StreetShapes.mix(n * 29 + 7, j) % v.size] }; val base = d.copy(over = SCloth(), sock = SCloth(), shoe = SCloth(3, of(1, 0xF0EEE9, 0xE4E6E8, 0x24272C, 0x3E5A78)), acc = d.acc and 128, hair = if (woman) of(2, 3, 4, 5, 3, 1) else 5 + of(2, 0, 1), hairC = d.hairC.let { if ((it in HAIRC || it in intArrayOf(0xB8B4AE, 0x8E8A86)) && (it != 0xA9672F && it != 0x8C4A2C || n % 5 == 0)) it else HAIRC[StreetShapes.mix(n, 41) % HAIRC.size] }, lipA = min(d.lipA, .45f), lip = 0xB8706A, shadA = min(d.shadA, .15f), liner = min(d.liner, .3f), paint = false, ink = false, freckle = d.freckle).let { it.copy(tipC = it.hairC) }
        fun suit(c: Int, k: Int = 3): SDoll { return base.copy(top = SCloth(k, c), low = SCloth(8, c)) }
        return when (n / 16) { 0 -> (if (of(3, 0, 1) == 0) suit(of(4, 0x2E6E78, 0x34507E, 0x5A2E48)) else base.copy(top = SCloth(6, of(4, 0xBCD0E4, 0xE9E4DA, 0x8FA9C4), of(5, 0, 1, 0), 0x6A88A8), low = SCloth(8, of(6, 0x2A2E38, 0x3A342E, 0x4A4E56)))).let { it.copy(over = SCloth(2, 0xF1F3F2), kit = 8 or 2 or (if (n % 3 > 0) 1 else 0)) }
            1 -> { val c = of(4, 0x1F7466, 0x1F7466, 0x246A86); suit(c).copy(acc = (d.acc and 128) or 256, accC = StreetWorld.shade(c, 1.12f), hair = if (woman) 3 else 6, kit = 4) }
            2 -> suit(of(4, 0x27457A, 0x1F7A80, 0x6E2F52, 0x3A6EA8, 0x2E5E54, 0x4A4A7A)).copy(kit = 2 or (if (n % 4 < 2) 1 else 0))
            3 -> base.copy(top = SCloth(3, of(4, 0xA9C4D6, 0xC4D2C0, 0xD6C6BC), 1, 0xEEF2F2), low = SCloth(8, of(4, 0xA9C4D6, 0xC4D2C0, 0xD6C6BC), 1, 0xEEF2F2), shoe = SCloth(4, 0x8A7A6A), acc = 0)
            4 -> base.copy(top = SCloth(6, 0xF0EEE8), over = SCloth(2, 0x1F2F52), low = if (woman && of(5, 0, 1) == 0) SCloth(2, 0x1F2F52) else SCloth(8, 0x1F2F52), sock = if (woman) SCloth(3, 0x1A1C24) else SCloth(), shoe = SCloth(if (woman) 4 else 2, 0x17161A), kit = 2)
            5 -> base.copy(top = SCloth(6, 0x2A3A56), low = SCloth(7, 0x171C28), shoe = SCloth(2, 0x111114), acc = 32, kit = 2)
            6 -> base.copy(top = SCloth(3, 0xE4E0D6), low = SCloth(8, 0x2A2C30), acc = 256, accC = 0xF2F0EA, hair = if (woman) 3 else 6, kit = 0)
            else -> suit(of(4, 0x2F6A5A, 0x3E6A8A)).copy(kit = 2) } }

    /** Somebody of the street: always the same for the same [n], dressed for the [season] (0 summer, 1 between, 2 winter). */
    fun chance(n: Int, woman: Boolean, season: Int): SDoll { var s = n * 7919 + 13; fun r(k: Int): Int { s = s * 1103515245 + 12345; return ((s ushr 16) and 0x7fff) % k }; fun f(a: Float, b: Float): Float { return a + (b - a) * r(1000) / 1000f }; fun of(a: IntArray): Int { return a[r(a.size)] }
        // the ready-made ones walk about too: one of them is the person, the clothes are changed for others of the same kind
        val whole = if (r(100) < 60) (if (woman) SETS else MEN).let { l -> l[r(l.size)].second } else null; val grey = r(100) < 11; val hc = if (grey) intArrayOf(0xB8B4AE, 0x8E8A86, 0xD8D5D0)[r(3)] else if (woman && r(100) < 7) of(ODD) else of(HAIRC); val tip = if (woman && !grey && r(100) < 14) of(if (r(2) == 0) ODD else HAIRC) else hc; val skin = of(SKINC)
        // most people are of an ordinary, rather slim build; a heavy one is seldom met
        val form = MutableList(FORMS.size) { if (it < 2) 0f else if (StreetBody.isFace(it)) f(-.55f, .55f) else f(-.28f, .28f) }; form[0] = f(-.75f, .10f) + (if (r(9) == 0) f(.25f, .6f) else 0f); if (!woman) form[1] = max(0f, f(-.4f, .6f)); form[3] = if (woman) f(-.2f, .6f) else 0f; form[4] = f(-.55f, .1f); form[6] = f(-.35f, .5f); form[17] = f(-.3f, .1f); form[30] = 0f; form[31] = 0f
        if (whole != null) return other(whole, season, ::r).copy(form = form, tone = if (whole.lipA > .85f && r(3) > 0) whole.tone else skin, eye = of(EYEC), hair = if (r(3) > 0) whole.hair else if (woman) r(6) else 5 + r(2)).let { if (r(3) > 0) it else it.copy(hairC = hc, tipC = tip, brow = if (grey) 0x6E6A66 else StreetWorld.shade(hc, .55f)) }
        val hot = season == 0; val cold = season == 2; fun pat(k: Int): Int { return if (r(100) < 30) intArrayOf(1, 2, 3, 1, 2, 4)[r(6)].let { if (!woman && it > 2) 1 else it } else k }; fun c(k: Int, a: IntArray, p: Int = 0): SCloth { return SCloth(k, of(a), p, of(TOPC)) }
        val top = if (woman) intArrayOf(3, 2, 6, 1, 5, 3, 10, 4, 9, 7, 8, 4, 9, 7)[if (hot) r(7) else if (cold) 7 + r(4) else r(14)] else intArrayOf(3, 6, 3, 2, 6, 7, 9, 4, 7, 9)[if (hot) r(4) else if (cold) 5 + r(5) else r(10)]
        val low = if (woman) (if (hot) intArrayOf(5, 2, 3, 6, 8, 3, 4, 5) else if (cold) intArrayOf(6, 8, 9, 6, 7, 2, 6, 8) else intArrayOf(6, 2, 3, 8, 9, 6, 1, 7))[r(8)] else (if (hot) intArrayOf(5, 6, 5, 7) else intArrayOf(6, 8, 7, 6))[r(4)]; val jean = low == 5 || low == 6 || low == 8 && r(2) == 0; val dress = woman && top == 5 && low in 1..4; val tc = of(TOPC); val tp = pat(0); val t2 = of(TOPC)
        val over = if (hot || top == 7 || top == 9 || r(100) > (if (cold) 80 else 45)) SCloth() else if (r(2) == 0) SCloth(1, intArrayOf(0x0F0E10, 0x4A2C1C, 0x7C4C2A, 0x2A2C30)[r(4)]) else SCloth(2, of(LOWC)); val sk = low in 1..4 && low != 4
        val shoe = if (woman) (if (hot) intArrayOf(3, 4, 3, 4) else intArrayOf(2, 3, 1, 2))[r(4)] else intArrayOf(3, 2, 3, 2)[r(4)]; var acc = 0; if (r(4) == 0) acc = acc or 16; if (r(5) == 0) acc = acc or 128; if (r(9) == 0) acc = acc or 64 else if (cold && r(3) == 0) acc = acc or 256; if (woman && r(3) == 0) acc = acc or 512; if (r(3) == 0) acc = acc or 32
        return SDoll(!woman, SCloth(top, tc, tp, t2), over, if (dress) SCloth(low, tc, tp, t2) else if (jean) SCloth(low, of(JEANC), 6) else c(low, LOWC, if (r(5) == 0) 2 else 0), if (sk && !hot) SCloth(intArrayOf(2, 3, 3, 4)[r(4)], 0x141216, 0) else if (shoe == 3 && low == 5) SCloth(5, 0xF2F0EA) else SCloth(),
            SCloth(shoe, if (shoe == 3) intArrayOf(0xF0EEE9, 0xE9E5DC, 0x1C1C20, 0xC23A3A, 0x2F5E9E)[r(5)] else intArrayOf(0x1C1512, 0x5A3A26, 0x2A1712, 0x111114)[r(4)]), acc, of(TOPC), if (woman) r(6) else 5 + r(2), hc, tip, skin, of(EYEC), intArrayOf(0xC98474, 0xB06A62, 0xC43A4E, 0xD8707A, 0x9C4A46)[r(5)], if (woman) f(.15f, .75f) else .1f, 0x5A3426, if (woman) f(0f, .5f) else 0f, if (woman) f(.05f, .3f) else .06f, if (woman) f(.1f, .7f) else .1f, if (grey) 0x6E6A66 else StreetWorld.shade(hc, .55f), false, r(12) == 0, if (r(6) == 0) .7f else 0f, form) }
}
