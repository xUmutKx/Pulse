package com.umutk.pulse.extras.launcher

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/*
 * Rivet, the tracked robot of the desktop's assistants: a plain steel box in worn sea-green paint on two three-cornered tracks of rubber links, two square camera eyes of unequal size, a beacon, a chimney, a folded solar panel
 * on its back and two arms with grippers. Pulse's own design, made and baked by scripts/rivet_model.py (assets/rivet). Nothing here knows of Android.
 */

/** The baked model: for each part its corners (x, y, z in 1/256 of a unit, u, v; ten bytes) and which three make each face. */
internal class RobotMesh(b: ByteArray) {
    class Part(val corners: Int, val at: Int, val faces: Int, val list: Int)
    val parts = HashMap<Int, Part>()
    init { val q = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN); require(q.int == 0x31545652); val n = q.int; repeat(n) { val id = q.int; val c = q.int; val f = q.int; val at = q.position(); parts[id] = Part(c, at, f, at + c * 10); q.position(at + c * 10 + f * 2) } }
}

internal object RobotShaders {
    const val V = """
attribute vec3 p; attribute vec2 uv; uniform mat3 m; uniform vec3 o; uniform vec2 at; uniform vec2 z; varying vec2 vu; varying vec3 vp;
void main(){ vec3 r = m * (p / 256.) + o; float f = 1. + r.z / 620.; vu = vec2(uv.x, 1. - uv.y); vp = r; gl_Position = vec4(at.x + r.x * f * z.x, at.y - r.y * f * z.y, -r.z / 400., 1.); }"""
    /** Lit as in a studio: one large soft lamp ([sun]), a cool one behind, a room that metal and glass mirror; the head and the case shade what is below them ([ball]). */
    const val F = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
varying vec2 vu; varying vec3 vp; uniform mat3 m; uniform vec3 sun; uniform sampler2D tc; uniform sampler2D tn; uniform sampler2D tm; uniform sampler2D tp; uniform vec3 paint; uniform float dim; uniform vec4 led; uniform float glow; uniform float fine; uniform vec4 ball[3]; uniform vec3 use;
const vec3 RIM = vec3(.72, -.38, -.58);
vec3 room(vec3 d, float r){ float up = -d.y; float w = .10 + r * .9; vec3 c = mix(vec3(.050, .044, .040), vec3(.30, .34, .40), smoothstep(-w, w, up)); c += vec3(.16, .17, .19) * exp(-up * up / (.02 + r * .5));
  float a = dot(d, sun); float e = .10 + r * .85; c += vec3(1., .95, .87) * (3.6 / (1. + r * r * 9.)) * smoothstep(.90 - e, .90 + e * .35, a); float b = dot(d, RIM); c += vec3(.62, .78, 1.) * (2.2 / (1. + r * r * 8.)) * smoothstep(.86 - e, .86 + e * .4, b);
  float s = smoothstep(.05 + r * .4, .0, abs(d.x - .52) - .10) * smoothstep(.06 + r * .5, 0., abs(d.y + .12) - .42) * step(0., d.z); return c + vec3(.7, .78, .9) * s / (1. + r * 7.); }
vec3 lamp(vec3 l, vec3 col, vec3 n, vec3 base, vec3 f0, float r, float metal, float nv){ float nl = dot(n, l); if (nl <= 0.) return vec3(0.); vec3 h = normalize(l + vec3(0., 0., 1.)); float nh = max(dot(n, h), 0.); float a = r * r + .012; float a2 = a * a; float q = nh * nh * (a2 - 1.) + 1.; float d = a2 / (3.1416 * q * q);
  float k = (r + 1.) * (r + 1.) / 8.; float g = 1. / ((nl * (1. - k) + k) * (nv * (1. - k) + k) * 4.); vec3 f = f0 + (1. - f0) * pow(1. - max(h.z, 0.), 5.); return col * nl * (base * (1. - metal) * .3183 * (1. - f) + f * min(d * g, 12.)); }
void main(){
  vec3 t = texture2D(tn, vu).rgb * 2. - 1.; vec3 n = normalize(m * vec3(t.x, -t.z, -t.y)); vec3 base = texture2D(tc, vu).rgb; base *= base * (base * .305 + .682) + .0125; base = mix(vec3(dot(base, vec3(.3, .59, .11))), base, .92); vec3 mt = texture2D(tm, vu).rgb; float lamps = smoothstep(.06, .12, mt.b); base = base * dim + paint * texture2D(tp, vu).r * 1.12; base = mix(base, led.rgb * max(base.r, max(base.g, base.b)) / dim, led.a * lamps); float r = clamp(mt.r, .05, 1.); float metal = mt.g; float nv = clamp(n.z, .04, 1.);
  float key = 1.; float occ = mix(.42, 1., smoothstep(50., 14., vp.y));
  for (int i = 0; i < 3; i++) { float on = i == 0 ? use.x : i == 1 ? use.y : use.z; vec3 v = ball[i].xyz - vp; float q = dot(v, sun); float d = length(v - sun * q); float s = ball[i].w; key *= 1. - on * .86 * smoothstep(s * 1.22, s * .72, d) * smoothstep(0., s * .6, q); float e = max(length(v), s); occ *= 1. - on * .8 * (s * s) / (e * e) * max(dot(n, v / e) * .7 + .3, 0.); }
  vec3 f0 = mix(vec3(.04), base, metal); vec3 c = lamp(sun, vec3(4.6, 4.3, 3.9) * key, n, base, f0, r, metal, nv) + lamp(RIM, vec3(2., 2.5, 3.2), n, base, f0, r, metal, nv);
  vec4 e = r * vec4(-1., -.0275, -.572, .022) + vec4(1., .0425, 1.04, -.04); float a004 = min(e.x * e.x, exp2(-9.28 * nv)) * e.x + e.y; vec2 ab = vec2(-1.04, 1.04) * a004 + e.zw; vec3 mir = reflect(vec3(0., 0., -1.), n);
  c += base * (1. - metal) * room(n, 1.) * .95 * occ + room(mir, r) * (f0 * ab.x + ab.y) * mix(occ, 1., .35) * mix(1., .55 + .45 * key, step(0., dot(mir, sun)));
  c += base * mt.b * 6. * glow; c *= .60; c = clamp(c * (2.51 * c + .03) / (c * (2.43 * c + .59) + .14), 0., 1.); gl_FragColor = vec4(pow(c, vec3(.4545)), 1.); }"""
}

/** How Rivet stands: every part's turn and place. */
internal object RobotPose {
    private const val LINKS = 34
    /** The wheels of a track: down, forth, and how far from their middle the belt runs. */
    private val WHEELS = listOf(floatArrayOf(44f, 17f, 6f), floatArrayOf(44f, -17f, 6f), floatArrayOf(24f, -3f, 8.4f))
    /** The belt as a rubber band round the wheels (forth, down), backwards along the ground. */
    private val belt: List<FloatArray> by lazy {
        val p = WHEELS.flatMap { w -> (0 until 120).map { val a = it * 2 * PI.toFloat() / 120; floatArrayOf(w[1] + cos(a) * w[2], w[0] + sin(a) * w[2]) } }.sortedWith(compareBy({ it[0] }, { it[1] }))
        fun half(q: List<FloatArray>): List<FloatArray> { val h = ArrayList<FloatArray>(); for (c in q) { while (h.size > 1) { val o = h[h.size - 2]; val e = h[h.size - 1]; if ((e[0] - o[0]) * (c[1] - o[1]) - (e[1] - o[1]) * (c[0] - o[0]) > 0f) break; h.removeAt(h.size - 1) }; h.add(c) }; return h.dropLast(1) }
        half(p) + half(p.reversed()) }
    private val lens: FloatArray by lazy { FloatArray(belt.size) { i -> val a = belt[i]; val c = belt[(i + 1) % belt.size]; hypot(c[0] - a[0], c[1] - a[1]) } }
    private val ROUND: Float by lazy { lens.sum() }
    /** Down, forth and how far a link is tipped at [f] (0..1) of the belt. */
    private fun way(f: Float): FloatArray { var q = f * ROUND
        for (i in lens.indices) { val l = lens[i]; if (q <= l || i == lens.size - 1) { val a = belt[i]; val c = belt[(i + 1) % belt.size]; val dz = (c[0] - a[0]) / l; val dy = (c[1] - a[1]) / l; return floatArrayOf(a[1] + dy * q, a[0] + dz * q, atan2(dy, -dz)) }; q -= l }
        return floatArrayOf(44f, 0f, 0f) }
    private class Joint(val m: FloatArray, val o: FloatArray) { fun at(x: Float, y: Float, z: Float, yaw: Float = 0f, pitch: Float = 0f, roll: Float = 0f): Joint { val v = SkyBody.move(m, floatArrayOf(x, y, z)); return Joint(SkyBody.times(m, SkyBody.turn(yaw, pitch, roll)), FloatArray(3) { o[it] + v[it] }) } }

    /** What it is at, each 0..1: [go] driving, [low] sitting, [wave], [talk], [think], [listen], [sleep], [blink]; [roll] how far the tracks have run, [look], [nod] where the eyes are. */
    class Now(var yaw: Float = 0f, var roll: Float = 0f, var go: Float = 0f, var low: Float = 0f, var wave: Float = 0f, var talk: Float = 0f, var think: Float = 0f, var listen: Float = 0f, var sleep: Float = 0f, var blink: Float = 0f, var look: Float = 0f, var nod: Float = 0f, var t: Float = 0f)

    fun parts(s: Now): List<GuardPose.Part> { val out = ArrayList<GuardPose.Part>(); fun add(n: Int, j: Joint) { out += GuardPose.Part("robot$n", j.m, j.o) }
        val shake = sin(s.roll * 9f) * .5f * s.go; val root = Joint(SkyBody.turn(s.yaw, -.10f, 0f), floatArrayOf(0f, 1f, 0f))
        val down = s.low * 6f + s.sleep * 7f - sin(s.t * 1.5f) * .5f + shake
        // the tracks stay on the ground, the case rides on them and leans into the drive
        for (side in intArrayOf(-1, 1)) { val j = root.at(side * 25.5f, 0f, 0f, if (side < 0) PI.toFloat() else 0f); add(5, j); val run = s.roll * side
            // the links of the track, one after the other round the two wheels
            for (i in 0 until LINKS) { val f = (i.toFloat() / LINKS + run).let { it - floor(it) }; val c = way(f); add(9, j.at(0f, c[0], c[1], 0f, c[2], 0f)) }
            for ((i, w) in WHEELS.withIndex()) add(if (i == 2) 6 else 10, j.at(0f, w[0], w[1], 0f, run * ROUND / w[2], 0f)) }
        val body = root.at(0f, down * .75f, 0f, 0f, s.go * .07f + s.sleep * .05f, sin(s.t * .9f) * .012f); add(0, body)
        val neck = body.at(0f, -18f + s.low * 2f + s.sleep * 5f, -1f)
        val head = neck.at(0f, 0f, 0f, s.look, s.nod + s.think * -.16f + s.sleep * .42f - s.go * .05f + s.talk * sin(s.t * 6f) * .05f, s.listen * .24f + s.think * -.14f + sin(s.t * .7f) * .02f); add(1, head); add(8, head)
        val shut = max(s.blink, s.sleep); if (shut > .35f) add(7, head)
        fun arm(side: Int) { val sw = sin(s.t * 1.3f + side) * .04f; val say = s.talk * (.55f + .35f * sin(s.t * 5.2f + side * 1.3f)); val wv = if (side > 0) s.wave else 0f; val th = if (side < 0) s.think else 0f; val hear = if (side > 0) s.listen else 0f; val free = (1f - wv) * (1f - th) * (1f - hear)
            val up = body.at(side * 23.2f, 6f, 3f, 0f, (.34f + sw + say * .55f - s.go * .25f) * free + th * .95f + hear * .5f + wv * .15f, -side * ((.16f + say * .22f) * free + wv * 2.45f + hear * 1.9f + th * .02f)); add(2, up)
            val low = up.at(0f, 14.4f, 0f, 0f, (.95f + say * .5f + s.low * .3f) * free + th * 1.75f + hear * .5f, -side * (wv * (.35f + .45f * sin(s.t * 8f)) + hear * 1.35f) + side * th * .55f); add(3, low)
            val open = .10f + .35f * max(wv, say) + .08f * sin(s.t * 2f + side); for (f in 0..2) { val q = if (f == 2) -1f else 1f; add(4, low.at(q * 2.6f, 15.8f, if (f == 2) 0f else (f - .5f) * 3f, if (f == 2) PI.toFloat() else 0f, 0f, -q * open)) } }
        arm(1); arm(-1); return out }
}
