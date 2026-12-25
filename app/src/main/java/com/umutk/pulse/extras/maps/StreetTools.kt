package com.umutk.pulse.extras.maps

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** A thing for the hand: its name, what it costs, the sign it has in the telephone. */
internal class STool(val id: String, val en: String, val tr: String, val price: Int, val glyph: String) { val name get() = tr(en, tr) }
/** Something that lies in the ground. */
internal class SFind(val key: String, val x: Float, val y: Float, val en: String, val tr: String, val worth: Int, val ring: Boolean = false)

/** What the player can carry, how it looks in the hand (x right, y ahead, z up from the feet) and what it sounds like. Drawn from numbers, no files. */
internal object StreetTools {
    val all = listOf(STool("umbrella", "Umbrella", "Şemsiye", 40, "umbrella"), STool("balloon", "Balloon", "Balon", 15, "balloon"), STool("kite", "Kite", "Uçurtma", 60, "kite"), STool("glass", "Binoculars", "Dürbün", 90, "zoom"),
        STool("torch", "Torch", "El feneri", 50, "torch"), STool("guitar", "Guitar", "Gitar", 150, "guitar"), STool("detector", "Metal detector", "Metal dedektörü", 180, "detector"))

    // ---------------------------------------------------------------- what they look like
    private const val TAU = 6.2831855f
    fun mesh(id: String): SMesh = SMesh(1 shl 12).apply { style = 0; when (id) { "umbrella" -> umbrella(); "balloon" -> balloon(); "glass" -> glass(); "torch" -> torch(); "guitar" -> guitar(); "detector" -> detector(); else -> {} } }

    private fun SMesh.umbrella() { limb(.10f, .36f, .98f, .02f, .16f, 2.20f, .010f, .010f, .009f, .009f, 7, 0x2A2C30, K.PANEL); limb(.10f, .36f, .90f, .10f, .36f, 1.04f, .018f, .018f, .016f, .016f, 8, 0x6A4326, K.WOOD)
        val n = 8; val cx = .02f; val cy = .16f; fun p(i: Int, q: Float, o: FloatArray) { val a = i * TAU / n; val r = .62f * sin(q * 1.35f) / sin(1.35f); o[0] = cx + cos(a) * r; o[1] = cy + sin(a) * r; o[2] = 2.20f - .27f * q * q }; val a = FloatArray(3); val b = FloatArray(3); val c = FloatArray(3); val d = FloatArray(3)
        for (i in 0 until n) { val col = if (i % 2 == 0) 0xB8292F else 0xEFE8DA; for (j in 0 until 5) { p(i, j / 5f, a); p(i + 1, j / 5f, b); p(i + 1, (j + 1) / 5f, c); p(i, (j + 1) / 5f, d); quad(d[0], d[1], d[2], c[0], c[1], c[2], b[0], b[1], b[2], a[0], a[1], a[2], col, K.PLASTER); quad(a[0], a[1], a[2] - .004f, b[0], b[1], b[2] - .004f, c[0], c[1], c[2] - .004f, d[0], d[1], d[2] - .004f, col, K.PLASTER) }
            p(i, .55f, a); limb(cx, cy, 1.82f, a[0], a[1], a[2] - .01f, .003f, .003f, .003f, .003f, 4, 0x8A9098, K.PANEL) }; limb(cx, cy, 2.18f, cx, cy, 2.28f, .008f, .008f, .003f, .003f, 6, 0x2A2C30, K.PANEL) }
    private fun SMesh.balloon() { limb(.10f, .40f, 1.05f, .16f, .30f, 2.30f, .002f, .002f, .002f, .002f, 4, 0xE8ECEF, K.PLASTER); ball(.16f, .30f, 2.56f, .19f, .19f, .235f, 0xD8262E, K.PANEL, 20, 14); limb(.16f, .30f, 2.35f, .16f, .30f, 2.31f, .012f, .012f, .024f, .024f, 8, 0xB01C24, K.PANEL) }
    private fun SMesh.glass() { for (e in floatArrayOf(-.036f, .036f)) { limb(e, .42f, 1.10f, e * 1.25f, .56f, 1.10f, .021f, .021f, .031f, .031f, 14, 0x1C1E22, K.PANEL); limb(e * 1.25f, .56f, 1.10f, e * 1.25f, .566f, 1.10f, .027f, .027f, .027f, .027f, 14, 0x3A5A86, K.GLASS); limb(e, .405f, 1.10f, e, .43f, 1.10f, .024f, .024f, .024f, .024f, 14, 0x0E0F11, K.PLASTER) }; limb(-.03f, .48f, 1.10f, .03f, .48f, 1.10f, .010f, .010f, .010f, .010f, 8, 0x2A2C30, K.PANEL) }
    private fun SMesh.torch() { limb(.08f, .34f, 1.04f, .08f, .54f, 1.06f, .017f, .017f, .017f, .017f, 12, 0x24272C, K.PANEL); limb(.08f, .54f, 1.06f, .08f, .60f, 1.066f, .018f, .018f, .032f, .032f, 14, 0x33373E, K.PANEL); limb(.08f, .60f, 1.066f, .08f, .604f, 1.066f, .029f, .029f, .029f, .029f, 14, 0xFFF4D8, K.GLOW) }
    private fun SMesh.guitar() { // across the chest, its neck to the left
        val w = 0xC07A36; ball(.13f, .25f, 1.02f, .17f, .050f, .175f, w, K.PANEL, 18, 10); ball(-.06f, .25f, 1.07f, .125f, .050f, .130f, w, K.PANEL, 18, 10); limb(.02f, .296f, 1.05f, .02f, .304f, 1.05f, .045f, .045f, .045f, .045f, 18, 0x1A100A, K.PLASTER)
        limb(-.12f, .285f, 1.09f, -.60f, .285f, 1.27f, .024f, .012f, .020f, .011f, 6, 0x4A2C1A, K.WOOD); limb(-.60f, .285f, 1.27f, -.72f, .275f, 1.315f, .034f, .010f, .040f, .010f, 6, 0x2E1A10, K.WOOD); box(.17f, .302f, .02f, .012f, .965f, 1.045f, 0x2E1A10, K.WOOD)
        for (i in 0 until 6) { val o = (i - 2.5f) * .0065f; limb(.17f + o * .35f, .310f, 1.005f + o, -.60f + o * .35f, .300f, 1.27f + o, .0009f, .0009f, .0009f, .0009f, 3, 0xE8E4D8, K.PANEL, false) }
        for (i in 0 until 9) { val q = .15f + i * .085f; val x = -.12f - .48f * q; val z = 1.09f + .18f * q; limb(x - .006f, .298f, z - .020f, x + .008f, .298f, z + .020f, .0012f, .0012f, .0012f, .0012f, 3, 0xC8CCD0, K.PANEL, false) } }
    private fun SMesh.detector() { limb(.12f, .20f, 1.12f, .10f, .52f, .92f, .013f, .013f, .013f, .013f, 9, 0x24272C, K.PANEL); limb(.10f, .52f, .92f, .02f, 1.18f, .09f, .011f, .011f, .010f, .010f, 9, 0xB8BEC6, K.PANEL); limb(.10f, .46f, .95f, .10f, .47f, 1.06f, .017f, .017f, .015f, .015f, 9, 0x15171A, K.PLASTER)
        box(.10f, .60f, .085f, .11f, .84f, .90f, 0xE0A020, K.PANEL); box(.10f, .605f, .06f, .06f, .90f, .904f, 0x9ED8B0, K.GLOW); for (i in 0 until 22) { val a = i * TAU / 22; val b = a + TAU / 22; limb(.02f + cos(a) * .125f, 1.22f + sin(a) * .15f, .06f, .02f + cos(b) * .125f, 1.22f + sin(b) * .15f, .06f, .018f, .013f, .018f, .013f, 7, 0x1C1E22, K.PANEL, false) }; limb(-.10f, 1.22f, .06f, .14f, 1.22f, .06f, .012f, .010f, .012f, .010f, 6, 0x1C1E22, K.PANEL) }
    /** The kite in the wind and its string, from the hand; it goes on moving, so it is made afresh for each picture. */
    fun kite(time: Float, wx: Float, wy: Float): SMesh = SMesh(1 shl 11).apply { style = 0; val sx = sin(time * .7f) * 1.6f + sin(time * 1.9f) * .4f; val x = wx * 7f + sx; val y = wy * 7f + 1.2f * cos(time * .5f); val z = 11.5f + sin(time * .9f) * 1.1f; val lean = cos(time * .7f) * .35f
        val n = 14; var px = .10f; var py = .42f; var pz = 1.06f; for (i in 1..n) { val q = i / n.toFloat(); val nx = .10f + (x - .10f) * q; val ny = .42f + (y - .42f) * q; val nz = 1.06f + (z - 1.06f) * q - 1.3f * 4f * q * (1f - q) * .5f; limb(px, py, pz, nx, ny, nz, .003f, .003f, .003f, .003f, 3, 0xE8EEF2, K.PLASTER, false); px = nx; py = ny; pz = nz }
        val c = cos(lean); val s = sin(lean); fun p(a: Float, b: Float) = floatArrayOf(x + a * c - b * s * .3f, y + b * .55f, z + a * s + b * .84f)
            val t = p(0f, .72f); val r = p(.48f, .16f); val b = p(0f, -.78f); val l = p(-.48f, .16f); val m = p(0f, .16f)
        for ((q, w, col) in listOf(Triple(t, r, 0xE23A2E), Triple(r, b, 0xF2B62E), Triple(b, l, 0x2E7AD0), Triple(l, t, 0x34A853))) for (f in 0..1) { val g = if (f == 0) q else w; val h = if (f == 0) w else q; quad(m[0], m[1], m[2], g[0], g[1], g[2], h[0], h[1], h[2], h[0], h[1], h[2] - .0005f, col, K.PLASTER) }
        var ax = b[0]; var ay = b[1]; var az = b[2]; for (i in 1..9) { val nx = ax + wx * .10f + sin(time * 5f - i * .8f) * .10f; val ny = ay + wy * .10f; val nz = az - .19f; limb(ax, ay, az, nx, ny, nz, .008f, .008f, .008f, .008f, 4, 0xF4EAD0, K.PLASTER, false); if (i % 2 == 0) ball(nx, ny, nz, .07f, .02f, .03f, if (i % 4 == 0) 0xE23A2E else 0x2E7AD0, K.PLASTER, 6, 4); ax = nx; ay = ny; az = nz } }
    /** The torch's cone of light, ahead and a little down. */
    fun ray(): SMesh = SMesh(1 shl 9).apply { style = 1; val n = 18; for (i in 0 until n) { val a = i * TAU / n; val b = (i + 1) * TAU / n; fun p(q: Float, far: Boolean) { val r = if (far) 1.7f else .03f; v(.08f + cos(q) * r, if (far) 9f else .61f, 1.066f + sin(q) * r - (if (far) .5f else 0f), cos(q), 0f, sin(q), 0xB8A070, 0f, if (far) .0f else .8f, K.BEAM) }; p(a, false); p(a, true); p(b, true); p(a, false); p(b, true); p(b, false) } }

    // ---------------------------------------------------------------- what lies in the ground
    private const val CELL = 38f
    /** The nearest thing in the ground round a spot, the same ones all day; [ok] says where one may dig. */
    fun find(g: StreetPlay, day: Int, ok: (Float, Float) -> Boolean, gone: (String) -> Boolean): SFind? { val ox = g.lon0 * g.kx; val oy = g.lat0 * g.ky; val cx = floor((g.x + ox) / CELL).toLong(); val cy = floor((g.y + oy) / CELL).toLong(); var o: SFind? = null; var bd = 26f
        for (i in -1..1) for (j in -1..1) { val s = Math.floorMod(StreetShapes.mix(((cx + i) % 1_000_003L).toInt() + day * 31, ((cy + j) % 1_000_003L).toInt()), 1_000_000); if (s % 3 == 0) continue; val x = ((cx + i) * CELL + CELL * (.1 + .8 * (s % 97) / 97.0) - ox).toFloat(); val y = ((cy + j) * CELL + CELL * (.1 + .8 * (s / 97 % 89) / 89.0) - oy).toFloat(); val d = hypot(x - g.x, y - g.y); if (d >= bd) continue; val k = "$day.${cx + i}.${cy + j}"; if (gone(k) || !ok(x, y)) continue; bd = d
            o = when (s / 9000 % 12) { 0, 1, 2 -> SFind(k, x, y, "A bottle cap", "Gazoz kapağı", 1); 3, 4, 5 -> SFind(k, x, y, "An old coin", "Eski para", 18); 6, 7 -> SFind(k, x, y, "A lost key", "Kayıp anahtar", 6); 8 -> SFind(k, x, y, "A spoon", "Kaşık", 9); 9 -> SFind(k, x, y, "A medal", "Madalya", 65); 10 -> SFind(k, x, y, "A pocket watch", "Köstekli saat", 95); else -> SFind(k, x, y, "A gold coin", "Altın sikke", 140) } }
        return o }

    // ---------------------------------------------------------------- what they sound like
    private const val RATE = 22050
    private val tracks = HashMap<String, AudioTrack>()
    private fun sound(key: String, make: () -> ShortArray) { runCatching { val t = tracks.getOrPut(key) { val s = make(); AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(s.size * 2).build().also { it.write(s, 0, s.size) } }; t.stop(); t.reloadStaticData(); t.play() } }
    fun release() { for (t in tracks.values) runCatching { t.release() }; tracks.clear() }
    fun beep() = sound("beep") { ShortArray(RATE * 7 / 100) { i -> val t = i / RATE.toDouble(); (sin(2 * PI * 880 * t) * min(1.0, min(t, .07 - t) * 200) * 6500).toInt().toShort() } }
    private val CHORDS = arrayOf(intArrayOf(45, 52, 57, 60, 64), intArrayOf(41, 48, 53, 57, 60, 65), intArrayOf(48, 52, 55, 60, 64), intArrayOf(43, 47, 50, 55, 59, 67))
    /** One chord, its strings struck one after another (each a plucked string: a noise that wears off going round). */
    fun strum(n: Int) = sound("chord${Math.floorMod(n, 4)}") { val c = CHORDS[Math.floorMod(n, 4)]; val len = RATE * 16 / 10; val o = FloatArray(len); val r = kotlin.random.Random(7L + n % 4)
        for ((i, m) in c.withIndex()) { val p = (RATE / (440.0 * Math.pow(2.0, (m - 69) / 12.0))).toInt(); val ring = FloatArray(p) { r.nextFloat() * 2f - 1f }; for (k in 1 until p) ring[k] = (ring[k] + ring[k - 1]) * .5f; var j = 0; val from = i * RATE * 22 / 1000; for (t in from until len) { val v = ring[j]; o[t] += v; val q = (j + 1) % p; ring[j] = (v + ring[q]) * .4985f; j = q } }
        ShortArray(len) { (o[it] * 5200f * min(1f, (len - it) / 2200f)).toInt().coerceIn(-32000, 32000).toShort() } }
}
