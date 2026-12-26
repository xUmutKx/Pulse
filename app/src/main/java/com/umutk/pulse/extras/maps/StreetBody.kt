package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How a modelled person is built: every measure of the body and the face that can be drawn out or in, worked out here from where a point lies on the bare body (x to the side, y forward, z up, in metres). The clothes hang on those points and go along.
 */
internal object StreetBody {
    /** One measure: its key, its name, and how far the old shapes of the same name (kept in the file) are taken. */
    class Knob(val key: String, val en: String, val tr: String, val old: Float = 0f)
    /** What can be changed, in the order it is kept on the phone: new ones only at the end. */
    val KNOBS = arrayOf(Knob("kilo", "Weight", "Kilo", .6f), Knob("kas", "Muscle", "Kas", 1f), Knob("omuz", "Shoulders", "Omuz", .6f), Knob("gogus", "Chest", "Göğüs", 1f), Knob("bel", "Waist", "Bel", 1f), Knob("kalca", "Hips", "Kalça", 1f), Knob("bacak", "Leg length", "Bacak boyu", 1f),
        Knob("goz", "Size", "Boyut", 1.7f), Knob("gozaci", "Tilt", "Açı", 1.9f), Knob("kas_y", "Brow height", "Kaş yüksekliği", 1.4f), Knob("burun", "Width", "Genişlik", 1.5f), Knob("burunuc", "Tip", "Uç", 1.4f), Knob("dudak", "Fullness", "Dolgunluk", 1.3f), Knob("agiz", "Width", "Genişlik", 1.9f), Knob("cene", "Length", "Uzunluk", 1.2f), Knob("yuz", "Face width", "Yüz genişliği", 1.2f), Knob("elmacik", "Cheekbones", "Elmacık kemiği", 1.2f),
        Knob("karin", "Belly", "Karın"), Knob("kafes", "Ribcage", "Göğüs kafesi"), Knob("sirt", "Back", "Sırt"), Knob("oturak", "Seat", "Kalça arkası"), Knob("kol", "Upper arms", "Üst kol"), Knob("onkol", "Forearms", "Ön kol"), Knob("uyluk", "Thighs", "Uyluk"), Knob("baldir", "Calves", "Baldır"),
        Knob("boyun", "Neck", "Boyun"), Knob("boyunb", "Neck length", "Boyun boyu"), Knob("govde", "Torso length", "Gövde boyu"), Knob("kolb", "Arm length", "Kol boyu"), Knob("el", "Hands", "El"), Knob("ayak", "Feet", "Ayak"), Knob("kafa", "Head", "Kafa"), Knob("durus", "Posture", "Duruş"),
        Knob("alin", "Forehead", "Alın"), Knob("aline", "Forehead slope", "Alın eğimi"), Knob("cenek", "Jaw", "Çene kemiği"), Knob("ceneuc", "Chin", "Çene ucu"), Knob("cenesiv", "Chin width", "Çene ucu genişliği"), Knob("gozara", "Spacing", "Aralık"), Knob("gozd", "Depth", "Derinlik"), Knob("gozy", "Height", "Yükseklik"),
        Knob("kopru", "Bridge", "Köprü"), Knob("burunb", "Length", "Uzunluk"), Knob("kanat", "Nostrils", "Kanatlar"), Knob("agizy", "Height", "Yükseklik"), Knob("dudaku", "Upper lip", "Üst dudak"), Knob("yanak", "Cheeks", "Yanak"), Knob("kulak", "Ears", "Kulak"), Knob("kulaka", "Ear angle", "Kulak açısı"))
    const val FACE_FROM = 7
    fun isFace(i: Int) = i in 7..16 || i >= 33
    /** The pages of the mirror: what belongs together, by the numbers above. */
    class Page(val en: String, val tr: String, val icon: String, val of: IntArray)
    val BODY = arrayOf(Page("Build", "Yapı", "weight", intArrayOf(0, 1, 32)), Page("Upper body", "Üst gövde", "shirt", intArrayOf(2, 3, 18, 19, 4, 17, 27)), Page("Hips and legs", "Kalça ve bacak", "trousers", intArrayOf(5, 20, 23, 24, 6, 30)), Page("Arms and neck", "Kol ve boyun", "muscle", intArrayOf(21, 22, 28, 29, 25, 26, 31)))
    val FACES = arrayOf(Page("Head", "Baş", "facelook", intArrayOf(15, 16, 46, 33, 34, 47, 48)), Page("Eyes", "Göz", "facelook", intArrayOf(7, 8, 38, 39, 40, 9)), Page("Nose", "Burun", "facelook", intArrayOf(10, 41, 42, 11, 43)), Page("Mouth", "Ağız", "facelook", intArrayOf(12, 45, 13, 44)), Page("Jaw", "Çene", "facelook", intArrayOf(35, 14, 36, 37)))
    fun name(i: Int) = tr(KNOBS[i].en, KNOBS[i].tr)

    /** Builds to begin from: a name, and what is drawn how far. */
    val BUILDS: List<Pair<Pair<String, String>, FloatArray>> = listOf(
        ("Average" to "Ortalama") to b(3 to .3f, 4 to -.2f, 5 to .1f), ("Slim" to "İnce") to b(0 to -.6f, 3 to .05f, 4 to -.2f), ("Fit" to "Formda") to b(0 to -.35f, 1 to .35f, 4 to -.4f, 5 to .1f, 20 to .3f, 3 to .25f, 32 to .3f), ("Athlete" to "Sporcu") to b(0 to -.2f, 1 to .8f, 2 to .4f, 4 to -.3f, 21 to .2f, 23 to .2f, 24 to .2f, 32 to .4f),
        ("Curvy" to "Kıvrımlı") to b(3 to .7f, 4 to -.6f, 5 to .6f, 20 to .45f, 23 to .2f), ("Broad" to "Geniş omuz") to b(1 to .45f, 2 to .8f, 18 to .4f, 25 to .4f, 5 to -.2f, 21 to .25f), ("Tall legs" to "Uzun bacak") to b(0 to -.3f, 6 to .6f, 4 to -.3f, 3 to .2f, 5 to .1f), ("Soft" to "Yumuşak hat") to b(0 to .55f, 3 to .5f, 5 to .3f))
    private fun b(vararg p: Pair<Int, Float>) = FloatArray(KNOBS.size).also { for ((i, v) in p) it[i] = v }
    /** The build of [f] put on somebody: the face stays theirs. */
    fun built(own: List<Float>, f: FloatArray) = List(KNOBS.size) { if (isFace(it) && it != 46) own.getOrElse(it) { 0f } else f[it] }
    /** A face by chance, most measures near the middle and a few of them telling. */
    fun face(n: Int, own: List<Float>): List<Float> { val r = java.util.Random(n * 7919L + 5); for (i in 0..3) r.nextInt(); return List(KNOBS.size) { if (!isFace(it)) own.getOrElse(it) { 0f } else (r.nextGaussian().toFloat() * .42f).coerceIn(-1f, 1f) } }

    private fun soft(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
    private fun bell(x: Float, c: Float, s: Float): Float { val t = (x - c) / s; return if (t > 3f || t < -3f) 0f else exp(-t * t) }
    /** 1 inside [s], falling softly to 0 at half as far again and more. */
    private fun dome(d: Float, s: Float) = 1f - soft(s * .7f, s * 1.7f, d)
    /** The value at [x] of a soft line through the pairs of [q] (where, how much). */
    private fun line(x: Float, q: FloatArray): Float { if (x <= q[0]) return q[1]; var i = 2; while (i < q.size) { if (x < q[i]) return q[i - 1] + (q[i + 1] - q[i - 1]) * soft(q[i - 2], q[i], x); i += 2 }; return q[q.size - 1] }
    // the middle of arm, leg and trunk by height
    private val ARMX = floatArrayOf(.70f, .245f, .75f, .250f, .80f, .258f, .90f, .255f, 1.0f, .238f, 1.1f, .218f, 1.2f, .185f, 1.28f, .165f); private val ARMY = floatArrayOf(.70f, .15f, .75f, .139f, .80f, .132f, .90f, .093f, 1.0f, .034f, 1.1f, .001f, 1.2f, .008f, 1.28f, .015f)
    private val LEGX = floatArrayOf(.1f, .117f, .2f, .121f, .3f, .126f, .4f, .122f, .5f, .109f, .6f, .100f, .8f, .092f); private val LEGY = floatArrayOf(.1f, .033f, .2f, .024f, .3f, .019f, .4f, .029f, .5f, .062f, .7f, .059f, .8f, .043f)
    private val LEGS_SHE = floatArrayOf(.12f, -.031f, .22f, -.032f, .32f, -.031f, .42f, -.025f, .52f, -.014f, .64f, -.006f, .80f, 0f); private val LEGS_HE = floatArrayOf(.12f, -.014f, .22f, -.016f, .32f, -.017f, .42f, -.013f, .52f, -.007f, .64f, -.003f, .80f, 0f)
    private val MIDY = floatArrayOf(.80f, .043f, .90f, .018f, 1.0f, .042f, 1.1f, .058f, 1.2f, .060f, 1.3f, .028f, 1.4f, .005f)
    private val ARMFROM = floatArrayOf(.86f, .196f, .95f, .190f, 1.03f, .172f, 1.11f, .160f, 1.18f, .143f, 1.24f, .137f)
    /** How far each side of the trunk goes out at a full [Knob] kilo: to the side, forward, back; then thigh and arm. */
    private val FATW = floatArrayOf(.45f, .03f, .70f, .11f, .86f, .15f, 1.02f, .27f, 1.14f, .17f, 1.24f, .08f, 1.33f, .03f, 1.42f, 0f); private val FATF = floatArrayOf(.76f, .06f, .90f, .32f, 1.02f, .50f, 1.12f, .26f, 1.24f, .10f, 1.36f, 0f); private val FATB = floatArrayOf(.72f, .06f, .86f, .14f, 1.02f, .17f, 1.2f, .13f, 1.36f, .08f, 1.44f, 0f)
    private val HIPS = floatArrayOf(.40f, 0f, .62f, .55f, .80f, .95f, .89f, 1f, .98f, .30f, 1.06f, 0f); private val THIGH = floatArrayOf(.10f, .04f, .28f, .15f, .42f, .10f, .60f, .22f, .74f, .24f, .84f, .10f, .92f, 0f)

    /** How each point of the bare body [base] (three numbers each, [u] metres to the unit) moves for [form]; the shapes kept in the file are not in it. */
    fun shape(base: ShortArray, u: Float, form: List<Float>, man: Boolean, face: Boolean, out: FloatArray) {
        fun f(i: Int): Float { return form.getOrElse(i) { 0f }.coerceIn(-1f, 1f) + (if (!man) 0f else when (i) { 2 -> -.30f; 21 -> -.45f; 22 -> -.2f; 4 -> .45f; 5 -> -.30f; else -> 0f }) }
        val fat = max(0f, f(0)) * .55f; val thin = max(0f, -f(0)) * .6f; val kas = max(0f, f(1)); val omuz = f(2); val bust = if (man) 0f else max(0f, f(3)); val bel = f(4); val hip = f(5); val belly = f(17); val rib = f(18); val back = f(19); val seat = f(20); val arm = f(21); val fore = f(22); val thigh = f(23); val calf = f(24); val neck = f(25); val neckL = f(26); val torso = f(27); val armL = f(28); val hand = f(29); val foot = f(30); val head = f(31); val pose = f(32)
        val brow = f(33); val slope = f(34); val jaw = f(35); val chin = f(36); val chinW = f(37); val eyeX = f(38); val eyeY = f(39); val eyeZ = f(40); val bridge = f(41); val nose = f(42); val wing = f(43); val mouth = f(44); val lip = f(45); val cheek = (f(46) + fat * .35f - thin * .3f).coerceIn(-1.3f, 1.5f); val ear = f(47); val earA = f(48); val anyFace = face && (33..48).any { f(it) != 0f } || cheek != 0f
        // the arms give way to a wider trunk
        val ease = .055f * fat + .030f * max(0f, hip) + .03f * max(0f, bel) + .04f * max(0f, rib) + .05f * kas; val aside = .027f * omuz + .016f * rib + .007f * fat - .006f * thin + .010f * kas; val es = sin(ease); val ec = cos(ease)
        for (i in 0 until base.size / 3) { val x = base[i * 3] * u; val y = base[i * 3 + 1] * u; val z = base[i * 3 + 2] * u; val s = if (x < 0) -1f else 1f; val ax = abs(x); var dx = 0f; var dy = 0f; var dz = 0f
            // which limb the point is of: a arm, l leg, h head
            val a = if (z > 1.41f || z < .68f) 0f else if (z < 1.24f) { val g = line(z, ARMFROM); soft(g - .006f, g + .006f, ax) } else soft(.118f + max(0f, z - 1.30f) * .3f, .188f, ax + (1.26f - z) * .10f).let { if (z < 1.28f) max(it, (1f - soft(1.24f, 1.28f, z)) * soft(.131f, .143f, ax)) else it }
            val t = 1f - a
            if (a < 1f && z < 1.45f) { val yc = line(z, MIDY); val front = soft(-.02f, .05f, y - yc); val r = y - yc
                // the trunk: wider and deeper, by height
                var w = 0f; var d = 0f
                if (fat > 0f) { w += fat * line(z, FATW); d += fat * (front * line(z, FATF) + (1 - front) * line(z, FATB)) }; if (thin > 0f) { w -= thin * line(z, FATW) * .50f; d -= thin * (.10f * bell(z, 1.0f, .22f) + .05f) * soft(.74f, .84f, z) }
                if (omuz != 0f) w += omuz * .16f * soft(1.10f, 1.30f, z); if (rib != 0f) { val q = rib * bell(z, 1.21f, .12f); w += q * .11f; d += q * .11f }; if (bel != 0f) { val q = bel * bell(z, 1.045f, .085f); w += q * .19f; d += q * .10f }; if (kas > 0f) w += kas * (.13f * bell(z, 1.21f, .10f) - .05f * bell(z, 1.03f, .07f))
                if (hip != 0f) { val q = hip * line(z, HIPS); w += q * .15f; d += q * .06f }
                if (back != 0f) dy -= back * .024f * (1 - front) * bell(z, 1.22f, .12f)
                dx += x * w * t; dy += r * d * t
                if (belly != 0f) dy += (if (belly > 0) .042f else .014f) * belly * bell(ax, 0f, .105f) * bell(z, .985f, .092f) * soft(.03f, .09f, y) * t
                if (bust > 0f && y > .02f) { val q = bell(ax, .080f, .054f) * bell(z, 1.192f, .056f) * soft(.03f, .10f, y) * bust * t; dy += .032f * q; dx += s * .006f * q; dz -= .004f * q }
                if (kas > 0f) dy += .014f * kas * bell(ax, .07f, .07f) * bell(z, 1.25f, .06f) * front * t - .010f * kas * (1 - front) * bell(z, 1.25f, .10f) * t
                if (seat != 0f) dy -= (if (seat > 0) .024f else .015f) * seat * bell(ax, .078f, .068f) * bell(z, .868f, .080f) * soft(.02f, -.05f, y) * t
                // the legs, round their own middle; little towards each other
                // as modelled the legs bow outwards below the knee: they are set straight under the hips, a woman's closer than a man's
                if (z < .82f) dx += s * line(z, if (man) LEGS_HE else LEGS_SHE) * t
                if (z < .92f) { val cx = line(z, LEGX); val cy = line(z, LEGY); val k = fat * line(z, THIGH) - thin * (.75f * line(z, THIGH)) + thigh * .20f * bell(z, .66f, .17f) * (if (thigh < 0) .75f else 1f) + calf * .22f * bell(z, .29f, .11f) + kas * (.10f * bell(z, .62f, .13f) + .12f * bell(z, .30f, .08f)); if (k != 0f) { val q = ax - cx; dx += s * (if (q < 0f && k > 0f) q * .30f else q) * k * t + (if (k > 0f) s * .010f * k * bell(z, .70f, .12f) else 0f); dy += (y - cy) * k * t } } }
            if (a > 0f) { // the arms: round their own middle, then away from the trunk
                val cx = line(z, ARMX); val cy = line(z, ARMY); val up = soft(.93f, 1.03f, z); val k = (fat * .24f - thin * .18f + arm * .22f + kas * (.18f + .10f * bell(z, 1.14f, .06f))) * up * (1f - .55f * soft(1.22f, 1.33f, z)) + (fat * .11f - thin * .10f + fore * .20f + kas * .14f) * (1f - up) * soft(.84f, .91f, z); var px = (ax - cx) * k; var py = (y - cy) * k; var pz = 0f
                if (kas > 0f || omuz > 0f) px += (.014f * kas + .006f * max(0f, omuz)) * bell(z, 1.285f, .055f)
                if (hand != 0f && z < .92f) { val q = hand * .17f * soft(.90f, .83f, z); px += (ax - .256f) * q; py += (y - .10f) * q; pz += (z - .88f) * q }
                if (armL != 0f) { val q = armL * .10f * (1.27f - z).coerceAtLeast(0f); pz -= q; px += q * .20f; py += q * .18f * soft(1.05f, .85f, z) }
                px += aside; val ox = ax + px - .16f; val oz = z + pz - 1.285f; if (ease != 0f && oz < 0f) { px += ox * (ec - 1f) - oz * es; pz += oz * (ec - 1f) + ox * es * .6f }
                dx += s * px * a; dy += py * a; dz += pz * a }
            if (z > 1.30f) { val n = if (z < 1.42f) 1f - soft(.075f, .12f, ax) else 1f; val nb = bell(z, 1.435f, .035f) * n; val k = neck * .15f + fat * .09f - thin * .05f + kas * .10f; if (k != 0f) { dx += x * k * nb; dy += (y - .022f) * k * nb }; if (fat > .3f) dy += (fat - .3f) * .016f * bell(z, 1.462f, .014f) * soft(.03f, .08f, y); if (neckL != 0f) dz += .021f * neckL * soft(1.385f, 1.455f, z) * n
                if (head != 0f) { val q = head * .075f * soft(1.42f, 1.50f, z) * n; dx += x * q; dy += (y - .035f) * q; dz += (z - 1.455f) * q } }
            if (torso != 0f) dz += .042f * torso * max(a, soft(.92f, 1.18f, z))
            if (pose != 0f) { val q = max(a * soft(.60f, 1.0f, z), soft(.98f, 1.34f, z)); if (pose > 0) { dy -= .024f * pose * q; dz += .006f * pose * q; dy += .012f * pose * soft(1.40f, 1.50f, z) } else { dy -= .032f * pose * q; dz += .016f * pose * q; dy -= .026f * pose * soft(1.38f, 1.50f, z) } }
            if (foot != 0f && z < .16f) { val q = foot * .13f * soft(.13f, .06f, z); dx += s * (ax - .122f) * q; dy += (y - .02f) * q }
            if (anyFace && z > 1.455f && z < 1.72f) { val f0 = soft(.055f, .105f, y)
                if (cheek != 0f) { val q = cheek * bell(ax, .054f, .024f) * bell(z, 1.522f, .024f) * soft(.03f, .08f, y); dx += s * .0095f * q; dy += .005f * q; if (cheek > 0f) dx += s * .006f * cheek * bell(z, 1.492f, .02f) * soft(.02f, .05f, ax) }
                if (face) {
                    if (brow != 0f) dz += .013f * brow * soft(1.595f, 1.655f, z); if (slope != 0f) dy += .010f * slope * bell(z, 1.648f, .026f) * f0
                    if (jaw != 0f) dx += s * .0125f * jaw * bell(z, 1.496f, .021f) * soft(.024f, .050f, ax) * soft(.13f, .10f, y); if (chin != 0f) dy += .011f * chin * bell(z, 1.478f, .015f) * bell(ax, 0f, .026f) * f0; if (chinW != 0f) { val q = chinW * bell(z, 1.477f, .013f) * f0 * bell(ax, .015f, .022f); dx += x * .42f * q }
                    if (eyeX != 0f || eyeY != 0f || eyeZ != 0f) { val ex = (ax - .029f) / 1.25f; val ez = z - 1.577f; val q = dome(sqrt(ex * ex + ez * ez), .0165f) * soft(.075f, .10f, y); dx += s * .0045f * eyeX * q; dy -= .0052f * eyeY * q; dz += .0050f * eyeZ * q }
                    if (bridge != 0f) dy += .0065f * bridge * bell(ax, 0f, .0095f) * bell(z, 1.573f, .016f) * f0; if (nose != 0f) dy += .0105f * nose * bell(ax, 0f, .015f) * bell(z, 1.549f, .015f) * f0; if (wing != 0f) dx += s * .0052f * wing * bell(ax, .014f, .008f) * bell(z, 1.5415f, .009f) * soft(.125f, .137f, y)
                    if (mouth != 0f) dz += .0050f * mouth * bell(ax, 0f, .032f) * bell(z, 1.514f, .013f) * f0; if (lip != 0f) { val q = lip * bell(ax, 0f, .022f) * bell(z, 1.5205f, .0055f) * f0; dy += .0036f * q; dz += .0016f * q }
                    val e9 = soft(.070f, .078f, ax) * soft(.075f, .05f, y) * bell(z, 1.565f, .04f); if (e9 > 0f) { dx += s * .010f * earA * e9; val q = ear * .30f * e9; dy += (y - .035f) * q; dz += (z - 1.560f) * q } } }
            out[i * 3] += dx; out[i * 3 + 1] += dy; out[i * 3 + 2] += dz } }

    /**
     * What a person has on, layer by layer: how far out the body and each piece reach, round the trunk and round each leg. A piece put on over another is moved out of it where the two would cross, so nothing shows through whatever the build.
     */
    class Layers { private val far = FloatArray(3 * ROWS * TURN); private val lid = FloatArray(far.size); private val sum = FloatArray(far.size); private val cnt = IntArray(far.size); private val mid = FloatArray(3 * ROWS * 2); private var crotch = .78f
        private fun row(z: Float) = z / STEP
        /** The bare body, by its points: finds the middle of the trunk and of each leg, and where the legs part. */
        fun begin(crotch: Float, pos: FloatArray, part: ByteArray, used: BooleanArray) { this.crotch = crotch; val lo = FloatArray(3 * ROWS * 2) { 9f }; val hi = FloatArray(3 * ROWS * 2) { -9f }
            for (v in used.indices) if (used[v] && part[v * 2] <= 2) { val z = pos[v * 3 + 2]; val r = row(z).toInt(); if (r !in 0 until ROWS) continue; for (q in max(0, r - 1)..min(ROWS - 1, r + 1)) { val k = which(pos[v * 3], (q + .5f) * STEP); for (j in 0..1) { val o = (k * ROWS + q) * 2 + j; lo[o] = min(lo[o], pos[v * 3 + j]); hi[o] = max(hi[o], pos[v * 3 + j]) } } }
            for (k in 0..2) { var lx = 0f; var ly = .04f; for (q in 0 until ROWS) { val o = (k * ROWS + q) * 2; if (hi[o] > lo[o]) { lx = if (k == 0) 0f else (lo[o] + hi[o]) / 2; ly = (lo[o + 1] + hi[o + 1]) / 2 }; mid[o] = lx; mid[o + 1] = ly } } }
        private fun which(x: Float, z: Float) = if (z > crotch) 0 else if (x > 0) 1 else 2
        private inline fun spot(x: Float, y: Float, z: Float, go: (Int, Int, Float, Float, Float, Float, Float) -> Unit) { val fz = row(z) - .5f; val r = floor(fz).toInt(); if (r < 0 || r >= ROWS - 1) return; val k = which(x, z); val t = fz - r; val o = (k * ROWS + r) * 2; val cx = mid[o] + (mid[o + 2] - mid[o]) * t; val cy = mid[o + 1] + (mid[o + 3] - mid[o + 1]) * t; val dx = x - cx; val dy = y - cy; val a = ((atan2(dy, dx) / (2 * PI.toFloat()) + 1f) % 1f) * TURN; go(k * ROWS + r, floor(a).toInt() % TURN, t, a - floor(a), sqrt(dx * dx + dy * dy), dx, dy) }
        /** Adds a piece: every triangle that is not of an arm is walked over in small steps. */
        fun add(pos: FloatArray, part: ByteArray, ix: ShortArray, only: BooleanArray? = null, lids: Boolean = false) { sum.fill(0f); cnt.fill(0); var i = 0; while (i < ix.size) { val a = ix[i].toInt() and 0xffff; val b = ix[i + 1].toInt() and 0xffff; val e = ix[i + 2].toInt() and 0xffff; i += 3; if (part[a * 2] > 2 && part[b * 2] > 2 || only != null && !(only[a] && only[b] && only[e])) continue; val za = pos[a * 3 + 2]; if (za > TOP + .05f) continue
                fun d(p: Int, q: Int): Float { return max(abs(pos[p * 3] - pos[q * 3]), max(abs(pos[p * 3 + 1] - pos[q * 3 + 1]), abs(pos[p * 3 + 2] - pos[q * 3 + 2]))) }; val n = (max(d(a, b), max(d(b, e), d(e, a))) / .010f).toInt().coerceIn(1, 14)
                for (g in 0..n) for (h in 0..n - g) { val wa = g / n.toFloat(); val wb = h / n.toFloat(); val we = 1 - wa - wb; spot(pos[a * 3] * wa + pos[b * 3] * wb + pos[e * 3] * we, pos[a * 3 + 1] * wa + pos[b * 3 + 1] * wb + pos[e * 3 + 1] * we, pos[a * 3 + 2] * wa + pos[b * 3 + 2] * wb + pos[e * 3 + 2] * we) { r, t, fz, ft, rad, _, _ -> val o = (r + if (fz > .5f) 1 else 0) * TURN + (t + if (ft > .5f) 1 else 0) % TURN; sum[o] += rad; cnt[o]++ } } }
            for (o in far.indices) if (cnt[o] > 0) { val r = sum[o] / cnt[o]; if (lids) lid[o] = if (lid[o] == 0f) r else min(lid[o], r) else far[o] = max(far[o], r) } }
        /** Draws a piece in where another lies over it (told by [add] with lids), [gap] under that one. */
        fun under(pos: FloatArray, part: ByteArray, used: BooleanArray, gap: Float) { for (v in used.indices) { if (!used[v] || part[v * 2] > 2 && (part[v * 2 + 1].toInt() and 255) > 90) continue; val z = pos[v * 3 + 2]; if (z < .03f || z > TOP - .02f) continue
                spot(pos[v * 3], pos[v * 3 + 1], z) { r, t, fz, ft, rad, dx, dy -> val t1 = (t + 1) % TURN; val p = lid[r * TURN + t]; val q = lid[r * TURN + t1]; val p1 = lid[(r + 1) * TURN + t]; val q1 = lid[(r + 1) * TURN + t1]; if (p > 0f && q > 0f && p1 > 0f && q1 > 0f) { val lo = p + (q - p) * ft; val hi = p1 + (q1 - p1) * ft; val most = min(lo + (hi - lo) * fz, min(min(p, q), min(p1, q1)) + .004f) - gap; if (rad > most && rad > .004f) { val m = min(rad - most, .03f) / rad; pos[v * 3] -= dx * m; pos[v * 3 + 1] -= dy * m } } } } }
        /** Moves the points of a piece out until they lie [gap] over what is there already. */
        fun over(pos: FloatArray, part: ByteArray, used: BooleanArray, gap: Float, from: Float = .02f, most: Float = .05f): Int { var hit = 0; for (v in used.indices) { if (!used[v] || part[v * 2] > 2 && (part[v * 2 + 1].toInt() and 255) > 90) continue; val z = pos[v * 3 + 2]; if (z < from || z > TOP) continue; val fade = 1f - soft(TOP - .10f, TOP, z)
                spot(pos[v * 3], pos[v * 3 + 1], z) { r, t, fz, ft, rad, dx, dy -> val t1 = (t + 1) % TURN; val p = far[r * TURN + t]; val q = far[r * TURN + t1]; val p1 = far[(r + 1) * TURN + t]; val q1 = far[(r + 1) * TURN + t1]; val lo = p + (q - p) * ft; val hi = p1 + (q1 - p1) * ft; val need = (if (lo <= 0f) hi else if (hi <= 0f) lo else lo + (hi - lo) * fz) + gap
                    if (rad < need && rad > .004f) { // between the legs there is no room to give way
                    val inner = z < crotch + .03f && z > crotch - .12f && abs(pos[v * 3]) < .045f; val m = min(need - rad, if (inner) .002f else most) * fade / rad; pos[v * 3] += dx * m; pos[v * 3 + 1] += dy * m; hit++ } } }; return hit }
        private companion object { const val STEP = .015f; const val ROWS = 100; const val TURN = 40; const val TOP = 1.32f } }
}
