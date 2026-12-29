package com.umutk.pulse.extras.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Rivet, the tracked robot of the desktop's assistants: a worn yellow case on two rubber tracks, two camera eyes of unequal size, a beacon, a folded solar panel on
 * its back and two arms with grippers. Pulse's own design. Nothing here knows of Android: the graphics chip draws the parts (GlBodies), or [SoftBody] does for a still picture.
 */
internal object RobotMesh {
    private const val YELLOW = 0xE9A11B; private const val ORANGE = 0xC9640F; private const val CREAM = 0xE6E0D0; private const val DARK = 0x2C3036; private const val GREY = 0x6E757E; private const val STEEL = 0xAEB6C0; private const val RUBBER = 0x17181A; private const val GLOW = 0x59C8FF
    private fun p(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)

    /** A block with its edges cut and its corners round; [w], [h], [d] are half sides, [b] the cut. */
    private fun SkyBody.block(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, b: Float, c: Int, k: Float) {
        val s = floatArrayOf(w, h, d); val i = FloatArray(3) { s[it] - b }; val mid = floatArrayOf(x, y, z); val u = 4f
        fun face(at: FloatArray, p0: FloatArray, q: FloatArray, out: FloatArray) { val n = SkyBody.cross(p0, q); val f = if (n[0] * out[0] + n[1] * out[1] + n[2] * out[2] < 0) -1f else 1f
            plate(FloatArray(3) { mid[it] + at[it] }, FloatArray(3) { p0[it] * f }, q, c, k, SkyBody.len(p0) / u, SkyBody.len(q) / u) }
        fun axis(a: Int, v: Float) = FloatArray(3) { if (it == a) v else 0f }
        for (a in 0..2) { val e = (a + 1) % 3; val g = (a + 2) % 3
            for (q in floatArrayOf(-1f, 1f)) { face(axis(a, q * s[a]), axis(e, i[e]), axis(g, i[g]), axis(a, q))
                for (r in floatArrayOf(-1f, 1f)) { val out = FloatArray(3) { if (it == a) q else if (it == e) r else 0f }
                    face(FloatArray(3) { if (it == a) q * (s[a] - b / 2) else if (it == e) r * (s[e] - b / 2) else 0f }, FloatArray(3) { if (it == a) -q * b / 2 else if (it == e) r * b / 2 else 0f }, axis(g, i[g]), out) } } }
        for (sx in floatArrayOf(-1f, 1f)) for (sy in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) egg(x + sx * i[0], y + sy * i[1], z + sz * i[2], b * .82f, b * .82f, b * .82f, c, k, n = 8, m = 6)
    }
    private fun SkyBody.drum(a: FloatArray, b: FloatArray, r: Float, c: Int, k: Float, sides: Int = 20) = lathe(a, b, listOf(0f to 0f, 0f to r * .86f, .10f to r, .90f to r, 1f to r * .86f, 1f to 0f), c, sides, k)

    /** The oval a track runs along, [t] 0..1 round it: y, z and the way out. */
    private fun oval(t: Float, r: Float): FloatArray { val half = 17f; val bow = PI.toFloat() * r; val all = 4 * half + 2 * bow; var s = ((t % 1f) + 1f) % 1f * all
        if (s < 2 * half) return floatArrayOf(39f + r, half - s, 1f, 0f); s -= 2 * half
        if (s < bow) { val a = s / r; return floatArrayOf(39f + cos(a) * r, -half - sin(a) * r, cos(a), -sin(a)) }; s -= bow
        if (s < 2 * half) return floatArrayOf(39f - r, -half + s, -1f, 0f); s -= 2 * half
        val a = s / r; return floatArrayOf(39f - cos(a) * r, half + sin(a) * r, -cos(a), sin(a)) }
    const val LUGS = 26; const val STEPS = 4

    /** 0 the case, 1 the head, 2 an upper arm, 3 a lower arm, 4 a finger, 5 the frame of a track, 6 a wheel, 7 the eyes' lids, 8 the beacon, 10.. the treads of a track, a quarter of a step apart. */
    fun part(n: Int) = SkyBody().apply {
        when (n) {
            0 -> { // a barrel: two hoops of dark steel, a cream band between them
                lathe(p(0f, -4f, 0f), p(0f, 29f, 0f), listOf(0f to 0f, 0f to 9f, .05f to 13f, .13f to 16f, .24f to 17.4f, .42f to 17.4f), YELLOW, 40, 8f); lathe(p(0f, -4f, 0f), p(0f, 29f, 0f), listOf(.42f to 17.4f, .56f to 17.4f), CREAM, 40, 8f); lathe(p(0f, -4f, 0f), p(0f, 29f, 0f), listOf(.56f to 17.4f, .76f to 17.2f, .90f to 15.4f, 1f to 11f, 1f to 0f), YELLOW, 40, 8f)
                for (y in floatArrayOf(3.2f, 21f)) lathe(p(0f, y - 1.1f, 0f), p(0f, y + 1.1f, 0f), listOf(0f to 17f, .2f to 18f, .8f to 18f, 1f to 17f), DARK, 40, 0f); lathe(p(0f, -6.4f, 0f), p(0f, -2.6f, 0f), listOf(0f to 0f, 0f to 9.6f, .3f to 11.4f, 1f to 12.6f), DARK, 32, 0f)
                // the chest: a plate with a round gauge, a grille and three lamps; rivets round it
                block(0f, 11.6f, 15f, 11.2f, 7f, 2.6f, 1f, DARK, 0f); lathe(p(-5f, 11.6f, 17f), p(-5f, 11.6f, 19.2f), listOf(0f to 0f, 0f to 5f, 1f to 5f, 1f to 4.1f, .7f to 4f, .7f to 0f), STEEL, 22, 4f); egg(-5f, 11.6f, 18.4f, 3.9f, 3.9f, .5f, 0x0E2B3A, n = 20, m = 8); rod(p(-5f, 11.6f, 19f), p(-3f, 9.4f, 19f), .35f, 0xFF5A3C)
                for (i in 0..3) block(5.6f, 7.8f + i * 1.9f, 17.7f, 4f, .5f, .5f, .2f, GREY, 0f); for (i in 0..2) egg(2.8f + i * 2.8f, 16.2f, 17.7f, .95f, .95f, .8f, intArrayOf(0x46E68A, 0xFFC94A, 0xFF5A4A)[i], 2f, n = 10, m = 8)
                for (y in floatArrayOf(3.2f, 21f)) for (i in 0..9) { val a = i * .6283f + .31f; egg(sin(a) * 18f, y, cos(a) * 18f, .8f, .8f, .8f, STEEL, 4f, n = 8, m = 6) }
                for (sx in floatArrayOf(-1f, 1f)) { drum(p(sx * 15.6f, 5f, 0f), p(sx * 20.4f, 5f, 0f), 4.6f, DARK, 0f); }
                // the back: a pack, the folded panel, an exhaust
                block(0f, 11f, -17.4f, 10f, 9.4f, 3.4f, 1.4f, GREY, 0f); plate(p(0f, 10f, -22f), p(-12.4f, 0f, 0f), p(0f, 10.6f, 2f), 0x1B3F86, 1f, 5f, 4f); for (sx in floatArrayOf(-1f, 1f)) rod(p(sx * 12.6f, -1.8f, -24f), p(sx * 12.6f, 20.6f, -20f), .7f, STEEL)
                // the hips the tracks hang on, and the foot of the neck
                drum(p(-19f, 36f, 0f), p(19f, 36f, 0f), 4f, GREY, 0f); block(0f, 32f, 0f, 9f, 3.4f, 9f, 1.4f, GREY, 0f); lathe(p(0f, -5.4f, -1f), p(0f, -9f, -1f), listOf(0f to 0f, 0f to 7f, 1f to 5f, 1f to 0f), GREY, 20)
                for (i in 0..3) lathe(p(0f, -8f - i * 2.1f, -1f), p(0f, -9.9f - i * 2.1f, -1f), listOf(0f to 0f, 0f to 3f, .5f to 3.8f, 1f to 3f, 1f to 0f), DARK, 16) }
            1 -> { // about the top of the neck
                block(0f, -8f, -1f, 6f, 3.4f, 6f, 1.4f, DARK, 0f); block(0f, -13.4f, -2f, 3.4f, 3f, 7f, 1.2f, YELLOW, 8f); rod(p(-3f, -1f, -3f), p(-7f, -7f, -4f), .8f, STEEL); rod(p(3f, -1f, -3f), p(7f, -7f, -4f), .8f, STEEL); ball(0f, -1.6f, 0f, 3.2f, GREY, 4f)
                eye(-10.4f, 9.6f); eye(10f, 8f)
                rod(p(13.6f, -15f, -4f), p(16.4f, -27f, -6f), .5f, STEEL) }
            2 -> { ball(0f, 0f, 0f, 4.4f, GREY, 4f); tube(listOf(p(0f, 0f, 0f), p(0f, 7f, 0f), p(0f, 14f, 0f)), floatArrayOf(2.6f, 2.4f, 2.4f), STEEL, 4f, 12); block(0f, 6.6f, 0f, 3.3f, 4.2f, 3.3f, 1f, YELLOW, 8f); ball(0f, 14.4f, 0f, 3.2f, DARK) }
            3 -> { rod(p(-1.3f, 0f, 0f), p(-1.3f, 11f, 0f), 1f, STEEL); rod(p(1.3f, 0f, 0f), p(1.3f, 11f, 0f), 1f, STEEL); block(0f, 7f, 0f, 3.2f, 3.4f, 2.9f, .9f, ORANGE, 8f); drum(p(0f, 10.6f, 0f), p(0f, 13f, 0f), 3.6f, DARK, 0f); block(0f, 14.4f, 0f, 4f, 1.6f, 2.6f, .7f, GREY, 0f) }
            4 -> { ball(0f, 0f, 0f, 1.3f, STEEL, 4f); tube(listOf(p(0f, 0f, 0f), p(1.7f, 3.4f, 0f), p(.9f, 7f, 0f), p(-.7f, 9f, 0f)), floatArrayOf(1.3f, 1.4f, 1.1f, .5f), GREY, 4f, 8) }
            5 -> { block(0f, 39f, 0f, 5f, 4.6f, 16f, 1.4f, DARK, 0f); block(5.2f, 39f, 0f, .9f, 2.6f, 11f, .5f, YELLOW, 8f); for (q in 0..2) for (s in floatArrayOf(-1f, 1f)) drum(p(s * 2.6f, 46.4f, -9f + q * 9f), p(s * 5.8f, 46.4f, -9f + q * 9f), 2.6f, GREY, 0f, 12)
                // the band itself
                val n0 = 56; for (i in 0 until n0) { val a = oval(i / n0.toFloat(), 9.4f); val b = oval((i + 1) / n0.toFloat(), 9.4f); plate(p(0f, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2), p(6.2f, 0f, 0f), p(0f, (b[0] - a[0]) / 1.9f, (b[1] - a[1]) / 1.9f).let { q -> if (a[2] * -q[2] + a[3] * q[1] < 0) floatArrayOf(0f, -q[1], -q[2]) else q }, RUBBER, 7f) } }
            6 -> { drum(p(-5.4f, 0f, 0f), p(5.4f, 0f, 0f), 8.2f, GREY, 0f, 22); for (s in floatArrayOf(-1f, 1f)) { drum(p(s * 5.2f, 0f, 0f), p(s * 6.6f, 0f, 0f), 2.6f, STEEL, 4f, 12); for (i in 0..4) { val a = i * 1.2566f; egg(s * 5.5f, cos(a) * 5.2f, sin(a) * 5.2f, .5f, 1.5f, 1.5f, RUBBER, 0f, n = 8, m = 6) } } }
            7 -> for ((x, r) in listOf(-10.4f to 9.6f, 10f to 8f)) lathe(p(x, -10f, 10f), p(x, -10f, 14.6f), listOf(0f to r * .86f, .5f to r * .80f, .85f to r * .52f, 1f to 0f), DARK, 22)
            8 -> egg(16.6f, -28f, -6.1f, 1.7f, 1.7f, 1.7f, 0xFF7A3C, 2f, n = 12, m = 8)
            else -> { val shift = (n - 10) / STEPS.toFloat(); for (i in 0 until LUGS) { val t = (i + shift) / LUGS; val a = oval(t, 10.2f); val w = 6.6f; val out = p(0f, a[2] * .9f, a[3] * .9f); val run = p(0f, -a[3] * .82f, a[2] * .82f); val c = p(0f, a[0], a[1])
                plate(p(0f, c[1] + out[1], c[2] + out[2]), p(w, 0f, 0f), run, 0x24262A, 7f)
                for (s in floatArrayOf(-1f, 1f)) { plate(p(0f, c[1] + run[1] * s, c[2] + run[2] * s), p(w * s, 0f, 0f), floatArrayOf(0f, -out[1], -out[2]), 0x1C1D20, 7f); plate(p(w * s, c[1], c[2]), floatArrayOf(0f, run[1] * s, run[2] * s), out, 0x1C1D20, 7f) } } }
        }
    }
    private fun SkyBody.eye(x: Float, r: Float) { val y = -10f
        lathe(p(x, y, -10f), p(x, y, 12f), listOf(0f to 0f, 0f to r * .62f, .14f to r * .78f, .40f to r * .86f, .42f to r, .92f to r, 1f to r * .94f, 1f to r * .80f, .86f to r * .78f, .80f to r * .3f), GREY, 26, 0f)
        lathe(p(x, y, 4.6f), p(x, y, 7f), listOf(0f to r * .98f, 0f to r * 1.05f, 1f to r * 1.05f, 1f to r * .98f), YELLOW, 26, 8f); lathe(p(x, y, 8f), p(x, y, 9.6f), listOf(0f to r * .80f, .6f to r * .62f, 1f to r * .56f), STEEL, 26, 4f)
        egg(x, y, 7.4f, r * .60f, r * .60f, 3f, 0x0B1B2A, 4f, n = 22, m = 12); lathe(p(x, y, 9.4f), p(x, y, 9.8f), listOf(0f to r * .40f, 0f to r * .47f, 1f to r * .47f, 1f to r * .40f), GLOW, 22, 2f); egg(x - r * .2f, y - r * .22f, 10.2f, r * .10f, r * .10f, .4f, 0xFFFFFF, 2f, n = 8, m = 6)
        for (i in 0..5) { val a = i * 1.0472f + .3f; egg(x + cos(a) * r * .88f, y + sin(a) * r * .88f, 11.6f, .5f, .5f, .5f, STEEL, 4f, n = 6, m = 4) } }
}

/** How Rivet stands: every part's turn and place. */
internal object RobotPose {
    private class Joint(val m: FloatArray, val o: FloatArray) { fun at(x: Float, y: Float, z: Float, yaw: Float = 0f, pitch: Float = 0f, roll: Float = 0f): Joint { val v = SkyBody.move(m, floatArrayOf(x, y, z)); return Joint(SkyBody.times(m, SkyBody.turn(yaw, pitch, roll)), FloatArray(3) { o[it] + v[it] }) } }

    /** What it is at, each 0..1: [go] driving, [low] sitting, [wave], [talk], [think], [listen], [sleep], [blink]; [roll] how far the tracks have run, [look], [nod] where the eyes are. */
    class Now(var yaw: Float = 0f, var roll: Float = 0f, var go: Float = 0f, var low: Float = 0f, var wave: Float = 0f, var talk: Float = 0f, var think: Float = 0f, var listen: Float = 0f, var sleep: Float = 0f, var blink: Float = 0f, var look: Float = 0f, var nod: Float = 0f, var t: Float = 0f)

    fun parts(s: Now): List<GuardPose.Part> { val out = ArrayList<GuardPose.Part>(); fun add(n: Int, j: Joint) { out += GuardPose.Part("robot$n", j.m, j.o) }
        val shake = sin(s.roll * 9f) * .5f * s.go; val root = Joint(SkyBody.turn(s.yaw, -.10f, 0f), floatArrayOf(0f, 1f, 0f))
        val down = s.low * 6f + s.sleep * 7f - sin(s.t * 1.5f) * .5f + shake
        // the tracks stay on the ground, the case rides on them and leans into the drive
        for (side in intArrayOf(-1, 1)) { val j = root.at(side * 24f, 0f, 0f, if (side < 0) PI.toFloat() else 0f); add(5, j); val run = s.roll * side; val step = ((run * RobotMesh.LUGS * RobotMesh.STEPS).toInt() % RobotMesh.STEPS + RobotMesh.STEPS) % RobotMesh.STEPS; add(10 + step, j)
            for (z in floatArrayOf(-17f, 17f)) add(6, j.at(0f, 39f, z, 0f, run * -14f, 0f)) }
        val body = root.at(0f, down * .75f, 0f, 0f, s.go * .07f + s.sleep * .05f, sin(s.t * .9f) * .012f); add(0, body)
        val neck = body.at(0f, -14f + s.low * 2f + s.sleep * 5f, -1f)
        val head = neck.at(0f, 0f, 0f, s.look, s.nod + s.think * -.16f + s.sleep * .42f - s.go * .05f + s.talk * sin(s.t * 6f) * .05f, s.listen * .24f + s.think * -.14f + sin(s.t * .7f) * .02f); add(1, head); add(8, head)
        val shut = max(s.blink, s.sleep); if (shut > .35f) add(7, head)
        fun arm(side: Int) { val sw = sin(s.t * 1.3f + side) * .04f; val say = s.talk * (.55f + .35f * sin(s.t * 5.2f + side * 1.3f)); val wv = if (side > 0) s.wave else 0f; val th = if (side < 0) s.think else 0f; val hear = if (side > 0) s.listen else 0f; val free = (1f - wv) * (1f - th) * (1f - hear)
            val up = body.at(side * 21.4f, 5f, 0f, 0f, (.10f + sw + say * .55f - s.go * .25f) * free + th * .95f + hear * .5f + wv * .15f, -side * ((.16f + say * .22f) * free + wv * 2.45f + hear * 1.9f + th * .02f)); add(2, up)
            val low = up.at(0f, 14.4f, 0f, 0f, (.55f + say * .7f + s.low * .3f) * free + th * 1.75f + hear * .5f, -side * (wv * (.35f + .45f * sin(s.t * 8f)) + hear * 1.35f) + side * th * .55f); add(3, low)
            val open = .10f + .35f * max(wv, say) + .08f * sin(s.t * 2f + side); for (f in 0..2) { val q = if (f == 2) -1f else 1f; add(4, low.at(q * 2.6f, 15.4f, if (f == 2) 0f else (f - .5f) * 3f, if (f == 2) PI.toFloat() else 0f, 0f, -q * open)) } }
        arm(1); arm(-1); return out }
}

/** Draws bodies without the graphics chip: a still picture of [side] pixels a side in ARGB, [z] pixels to a unit, the middle at ([cx], [cy]). */
internal object SoftBody {
    fun draw(side: Int, z: Float, cx: Float, cy: Float, list: List<Pair<SkyBody, GuardPose.Part>>): IntArray {
        val n = side * 2; val px = IntArray(n * n); val far = FloatArray(n * n) { -1e9f }; val sun = floatArrayOf(-.45f, -.62f, .66f).let { val l = SkyBody.len(it); FloatArray(3) { i -> it[i] / l } }; val hv = floatArrayOf(sun[0], sun[1], sun[2] + 1f).let { val l = SkyBody.len(it); FloatArray(3) { i -> it[i] / l } }
        val f = SkyBody.FLOATS; val sx = FloatArray(3); val sy = FloatArray(3); val sz = FloatArray(3); val nn = Array(3) { FloatArray(3) }
        for ((b, q) in list) { val a = b.data(); val m = q.m; var i = 0
            while (i + f * 3 <= a.size) { for (v in 0..2) { val k = i + v * f; val r = SkyBody.move(m, floatArrayOf(a[k], a[k + 1], a[k + 2])); val g = 1f + (r[2] + q.o[2]) / 620f; sx[v] = (cx + (r[0] + q.o[0]) * g * z) * 2; sy[v] = (cy + (r[1] + q.o[1]) * g * z) * 2; sz[v] = r[2] + q.o[2]; nn[v] = SkyBody.move(m, floatArrayOf(a[k + 3], a[k + 4], a[k + 5])) }
                val area = (sx[1] - sx[0]) * (sy[2] - sy[0]) - (sx[2] - sx[0]) * (sy[1] - sy[0])
                if (abs(area) > 1e-4f) { val kind = a[i + 11]
                    for (y in max(0, min(sy[0], min(sy[1], sy[2])).toInt())..min(n - 1, max(sy[0], max(sy[1], sy[2])).toInt())) for (x in max(0, min(sx[0], min(sx[1], sx[2])).toInt())..min(n - 1, max(sx[0], max(sx[1], sx[2])).toInt())) {
                        val w1 = ((x + .5f - sx[0]) * (sy[2] - sy[0]) - (sx[2] - sx[0]) * (y + .5f - sy[0])) / area; val w2 = ((sx[1] - sx[0]) * (y + .5f - sy[0]) - (x + .5f - sx[0]) * (sy[1] - sy[0])) / area; val w0 = 1f - w1 - w2; if (w0 < 0 || w1 < 0 || w2 < 0) continue
                        val d = w0 * sz[0] + w1 * sz[1] + w2 * sz[2]; if (d <= far[y * n + x]) continue; far[y * n + x] = d
                        var nx = w0 * nn[0][0] + w1 * nn[1][0] + w2 * nn[2][0]; var ny = w0 * nn[0][1] + w1 * nn[1][1] + w2 * nn[2][1]; var nz = w0 * nn[0][2] + w1 * nn[1][2] + w2 * nn[2][2]; val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f); nx /= l; ny /= l; nz /= l
                        val lit = max(0f, nx * sun[0] + ny * sun[1] + nz * sun[2]); val spec = max(0f, nx * hv[0] + ny * hv[1] + nz * hv[2]); var r0 = 0f; var add = 0f
                        if (kind in 1.5f..2.5f) { r0 = 1f; add = .15f } else if (kind in 3.5f..4.5f) { val up = -2f * nz * ny; r0 = (if (up > 0) .95f - up * .55f else .10f) * .9f + .14f + lit * .3f; add = spec.toDouble().pow(60.0).toFloat() } else { r0 = .16f + .1f * max(ny, 0f) + lit * 1.05f; add = spec.toDouble().pow(26.0).toFloat() * (if (kind in 6.5f..7.5f) .06f else .30f) }
                        var e = 0; for (c in 0..2) { val v = ((a[i + 8 + c] * r0 + add + .05f * (1f - abs(nz)).pow(3)) * 255).toInt().coerceIn(0, 255); e = e or (v shl (16 - c * 8)) }; px[y * n + x] = (255 shl 24) or e } }
                i += f * 3 } }
        return IntArray(side * side) { i -> val x = i % side * 2; val y = i / side * 2; var a0 = 0; var r0 = 0; var g0 = 0; var b0 = 0; for (q in intArrayOf(y * n + x, y * n + x + 1, (y + 1) * n + x, (y + 1) * n + x + 1)) { val c = px[q]; if (c != 0) { a0++; r0 += c shr 16 and 255; g0 += c shr 8 and 255; b0 += c and 255 } }
            if (a0 == 0) 0 else (a0 * 255 / 4 shl 24) or (r0 / a0 shl 16) or (g0 / a0 shl 8) or (b0 / a0) }
    }
    /** The robot at rest (or as [now] says). */
    fun robot(side: Int, now: RobotPose.Now = RobotPose.Now(yaw = -.42f, look = .16f)): IntArray { val kept = HashMap<String, SkyBody>(); return draw(side, side / 116f, side * .5f, side * .505f, RobotPose.parts(now).map { q -> kept.getOrPut(q.mesh) { RobotMesh.part(q.mesh.drop(5).toInt()) } to q }) }
}
