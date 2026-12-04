package com.umutk.pulse.extras.gamehub.cdshelf

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Boxshelf's interface sounds for Game Hub's own shelves (the CD rack, the native shelf): the same cues as Boxshelf's
 * sound.js (a struck, pitched tick per box that walks a pentatonic figure while scrolling, the open / back / flip / case
 * clicks), synthesised once into small WAV files in the cache and played through a SoundPool. Nothing is downloaded.
 */
object ShelfSound {
    @Volatile var enabled = true
    /** The level of the shelf sounds, 0..1 (Game Hub settings; half by default). */
    @Volatile var volume = .5f
    fun loadVolume(ctx: Context) { volume = ctx.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getInt("shelfVolume", 50).coerceIn(0, 100) / 100f }
    private const val RATE = 44100
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()
    @Volatile private var ready = false
    private var lastTick = 0L
    private var tickRun = 0f
    private val TRI = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1, 0, -1, -2, -1)
    private val PENTA = intArrayOf(0, 2, 4, 7, 9)
    private const val ROOT = 392.0 // G4, the "aero" voice's home

    /** Builds the sounds in the background (once per process). */
    fun init(ctx: Context) {
        loadVolume(ctx)
        if (pool != null) return
        val app = ctx.applicationContext
        val p = SoundPool.Builder().setMaxStreams(6)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .build()
        pool = p
        Thread {
            runCatching {
                // Boxshelf's own sounds (its sound.js rendered once, offline, into assets/shelf_sfx): the shelf sounds exactly as Boxshelf does
                val own = File(app.cacheDir, "shelf_sfx_bs1").apply { mkdirs() }
                val names = runCatching { app.assets.list("shelf_sfx")?.toList() }.getOrNull().orEmpty().filter { it.endsWith(".wav") }
                for (n in names) {
                    val f = File(own, n)
                    if (!f.isFile || f.length() < 64) app.assets.open("shelf_sfx/$n").use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    synchronized(ids) { ids[n.removeSuffix(".wav")] = p.load(f.path, 1) }
                }
                // anything the assets lack is made here, as before
                val dir = File(app.cacheDir, "shelf_sfx_v1").apply { mkdirs() }
                for ((name, pcm) in cues()) {
                    if (synchronized(ids) { name in ids }) continue
                    val f = File(dir, "$name.wav")
                    if (!f.isFile || f.length() < 64) writeWav(f, pcm)
                    synchronized(ids) { ids[name] = p.load(f.path, 1) }
                }
                ready = true
            }
        }.apply { priority = Thread.MIN_PRIORITY }.start()
    }

    private fun play(name: String, vol: Float = 1f) {
        if (!enabled || !ready) return
        val id = synchronized(ids) { ids[name] } ?: return
        val v = (vol * volume).coerceIn(0f, 1f)
        if (v <= 0f) return
        pool?.play(id, v, v, 1, 0, 1f)
    }

    /** One box past the slot; [dir] +1 on, -1 back. Quick steps climb the figure, a pause brings it home. */
    fun tick(dir: Int) {
        val t = System.currentTimeMillis(); val gap = t - lastTick; lastTick = t
        tickRun = if (gap < 2500) tickRun + (if (dir < 0) -1 else 1) * minOf(1f, gap / 160f) else 0f
        val n = TRI[((tickRun.roundToInt() % TRI.size) + TRI.size) % TRI.size]
        play("tick$n", .9f)
    }
    fun open() = play("open")
    fun back() = play("back")
    fun go() = play("go")
    fun flip() = play("flip")
    fun shelf() = play("shelf")
    fun caseOpen() = play("caseOpen")
    fun caseClose() = play("caseClose")
    fun page() = play("page")

    // ---- synthesis -----------------------------------------------------------------------------------

    private fun deg(n: Int, oct: Int = 0): Double {
        val o = Math.floorDiv(n, 5) + oct; val s = PENTA[Math.floorMod(n, 5)]
        return ROOT * 2.0.pow((o * 12 + s) / 12.0)
    }

    private class Buf(sec: Double) { val a = FloatArray((sec * RATE).toInt()) }

    /** A struck tone: fast pitch drop at the onset ("thump"), a quiet octave partial, an exponential decay, optional noise click. */
    private fun hit(b: Buf, freq: Double, dur: Double, vol: Double, at: Double = 0.0, thump: Double = 1.0, noise: Double = 0.0, partial: Double = .12) {
        val start = (at * RATE).toInt(); val n = ((dur + .05) * RATE).toInt()
        var ph = 0.0; var ph2 = 0.0; var seed = 0x1234567
        for (i in 0 until n) {
            val k = start + i; if (k >= b.a.size) break
            val t = i.toDouble() / RATE
            val f = freq * (1 + .35 * thump * exp(-t / .012))
            ph += 2 * PI * f / RATE; ph2 += 2 * PI * f * 2 / RATE
            val env = (if (t < .004) t / .004 else 1.0) * exp(-t / (dur / 4.0))
            seed = seed * 1103515245 + 12345
            val nz = if (noise > 0) ((seed ushr 16) and 0x7fff) / 16384.0 - 1.0 else 0.0
            val click = nz * noise * .4 * exp(-t / .006)
            b.a[k] += ((sin(ph) + partial * sin(ph2)) * env * vol + click * vol).toFloat()
        }
    }

    /** Air: noise through a band-pass whose centre sweeps [f0] -> [f1]. */
    private fun air(b: Buf, dur: Double, vol: Double, f0: Double, f1: Double, q: Double = .8, at: Double = 0.0) {
        val start = (at * RATE).toInt(); val n = (dur * RATE).toInt()
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0; var seed = 0x2468ace
        for (i in 0 until n) {
            val k = start + i; if (k >= b.a.size) break
            val t = i.toDouble() / n
            val fc = f0 * (f1 / f0).pow(t)
            val w = 2 * PI * fc / RATE; val alpha = sin(w) / (2 * q); val cw = kotlin.math.cos(w)
            val b0 = alpha; val a0 = 1 + alpha; val a1 = -2 * cw; val a2 = 1 - alpha
            seed = seed * 1103515245 + 12345
            val x = ((seed ushr 16) and 0x7fff) / 16384.0 - 1.0
            val y = (b0 * x - b0 * x2 - a1 * y1 - a2 * y2) / a0
            x2 = x1; x1 = x; y2 = y1; y1 = y
            val env = sin(PI * t).pow(1.5)
            b.a[k] += (y * env * vol * 2.2).toFloat()
        }
    }

    private fun cues(): List<Pair<String, ShortArray>> {
        val out = ArrayList<Pair<String, ShortArray>>()
        for (n in -2..4) out += "tick$n" to Buf(.16).also { hit(it, deg(5 + n), .075 - abs(n) * .005, .5, thump = 1.5) }.pcm()
        out += "shelf" to Buf(.5).also { air(it, .24, .3, 500.0, 3200.0, .7); hit(it, deg(0), .24, .32, .02); hit(it, deg(4), .34, .3, .1) }.pcm()
        out += "open" to Buf(.45).also { hit(it, deg(3), .18, .32); hit(it, deg(7), .3, .3, .075) }.pcm()
        out += "back" to Buf(.4).also { hit(it, deg(3), .14, .3); hit(it, deg(0), .26, .28, .07) }.pcm()
        out += "go" to Buf(.9).also { listOf(0, 2, 5).forEachIndexed { i, n -> hit(it, deg(n), .3 + i * .1, .36, i * .095) } }.pcm()
        out += "flip" to Buf(.35).also { air(it, .2, .3, 1200.0, 350.0, 1.0); hit(it, deg(-2), .12, .34, .11, 1.2, .5) }.pcm()
        out += "caseOpen" to Buf(.45).also { hit(it, deg(9, 1), .045, .5, thump = 1.6, noise = 1.2); hit(it, deg(-5), .3, .22, .1) }.pcm()
        out += "caseClose" to Buf(.25).also { hit(it, deg(-5), .11, .55, thump = 1.1, noise = .8); hit(it, deg(8), .04, .3, .06, noise = 1.2) }.pcm()
        out += "page" to Buf(.2).also { air(it, .14, .45, 2200.0, 600.0, .6); hit(it, deg(6), .05, .25, noise = .8) }.pcm()
        return out
    }

    private fun Buf.pcm(): ShortArray {
        var peak = 0f; for (v in a) peak = maxOf(peak, abs(v))
        val g = if (peak > .95f) .95f / peak else 1f
        return ShortArray(a.size) { (a[it] * g * 32767f).toInt().coerceIn(-32768, 32767).toShort() }
    }

    private fun writeWav(f: File, pcm: ShortArray) {
        val data = pcm.size * 2
        RandomAccessFile(f, "rw").use { r ->
            r.setLength(0)
            val h = java.nio.ByteBuffer.allocate(44 + data).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            h.put("RIFF".toByteArray()); h.putInt(36 + data); h.put("WAVE".toByteArray())
            h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(1); h.putInt(RATE); h.putInt(RATE * 2); h.putShort(2); h.putShort(16)
            h.put("data".toByteArray()); h.putInt(data)
            for (s in pcm) h.putShort(s)
            r.write(h.array())
        }
    }
}
