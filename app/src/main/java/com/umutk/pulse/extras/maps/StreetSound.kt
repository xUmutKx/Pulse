package com.umutk.pulse.extras.maps

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** What can be heard now, told by the game ten times a second. Loudness runs from 0 to 1, sides from -1 (left) to 1. */
internal class SHeard {
    /** The nearest engines: how loud, side, how fast (m/s), kind (0 car, 1 bus or lorry, 2 motorbike, 3 tram or train, 4 ship). */ val near = Array(5) { FloatArray(4) }
    @Volatile var own = -1f; @Volatile var ownKind = 0; @Volatile var town = 0f; @Volatile var wind = .3f; @Volatile var sea = 0f; @Volatile var rain = 0f; @Volatile var crowd = 0f; @Volatile var birds = 0f; @Volatile var gulls = 0f; @Volatile var night = 0f; @Volatile var under = false
    /** Music of the street: 0 none, 1 a band, 2 a guitar player, 3 dancers' loop, 4 a shop's quiet music. */ @Volatile var music = 0; @Volatile var musicLoud = 0f; @Volatile var musicSide = 0f; @Volatile var fans = 0f; @Volatile var till = false
    /** A patrol car's siren. */ @Volatile var siren = 0f; @Volatile var dog = 0f; @Volatile var cat = 0f
}

/** Every sound of the street, made while it plays: no recording lies in the app. One thread of its own mixes them and ends by itself when the game stops telling it anything. */
internal object StreetSound {
    private const val RATE = 22050; private const val N = 735; private const val TAU = 2 * PI
    val heard = SHeard(); /** From the settings, 0 to 1. */ @Volatile var volume = .6f
    @Volatile private var fed = 0L; @Volatile private var going: Thread? = null
    /** Single sounds waiting to be made: 0 step on stone, 1 on grass, 2 on wood, 3 in water, 4 shop bell, 5 thunder, 6 bus doors, 7 horn, 8 tram bell, 9 coins, 10 a star, 11 through a gate, 12 a second counted, 13 won, 14 a crash, 15 lost, 16 landing on one's feet. */
    private val asked = java.util.concurrent.ConcurrentLinkedQueue<FloatArray>()
    fun hit(what: Int, loud: Float = 1f, side: Float = 0f) { if (volume > .01f && going != null && asked.size < 12) asked += floatArrayOf(what.toFloat(), loud, side) }
    fun feed() { fed = System.nanoTime(); if (volume > .01f && going == null) synchronized(this) { if (going == null) going = Thread({ run() }, "street-sound").also { it.isDaemon = true; it.priority = Thread.MAX_PRIORITY; it.start() } } }
    fun stop() { fed = 0L }

    private fun run() { var t: AudioTrack? = null
        try { val low = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()).setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(max(low, N * 4 * 3)).build()
            t.play(); val l = FloatArray(N); val r = FloatArray(N); val o = ShortArray(N * 2); val m = Mixer(); var g = 0f
            while (true) { val quiet = (System.nanoTime() - fed) / 1_000_000L; if (quiet > 2500 || volume <= .01f && g < .001f) break
                l.fill(0f); r.fill(0f); m.fill(l, r); val want = if (quiet > 350) 0f else volume
                for (i in 0 until N) { g += (want - g) * .0012f; o[i * 2] = out(l[i] * g); o[i * 2 + 1] = out(r[i] * g) }
                if (t.write(o, 0, o.size) < 0) break }
        } catch (_: Throwable) { } finally { runCatching { t?.pause(); t?.flush(); t?.release() }; asked.clear(); going = null } }
    /** Never cuts hard: loud things are rounded off. */
    private fun out(v: Float): Short { val a = abs(v); val q = if (a < .6f) a else .6f + .4f * (1 - exp(-(a - .6f) / .4f)); return ((if (v < 0) -q else q) * 32000f).toInt().toShort() }

    /** A one-off sound under way. */
    private class One(val what: Int, val loud: Float, side: Float) { var t = 0; var a = 0f; var b = 0f; var p = 0.0; val l = loud * min(1f, 1 - side * .8f); val r = loud * min(1f, 1 + side * .8f); val pitch = .9f + Math.random().toFloat() * .2f }

    private class Mixer { private var rnd = 22222; private fun noise(): Float { rnd = rnd * 1103515245 + 12345; return (rnd shr 16 and 0x7fff) / 16384f - 1f }
        private var time = 0.0; private val ones = ArrayList<One>()
        private var w1 = 0f; private var w2 = 0f; private var s1 = 0f; private var s2 = 0f; private var r1 = 0f; private var r2 = 0f; private var town1 = 0f; private var town2 = 0f; private val soft = FloatArray(12)
        private val eng = Array(6) { DoubleArray(2) }; private val eSm = Array(6) { FloatArray(6) }
        private val voices = Array(4) { FloatArray(6) }; private var cr = 0.0
        private fun ease(i: Int, to: Float, k: Float = .12f): Float { soft[i] += (to - soft[i]) * k; return soft[i] }
        // birds: a few singers, each with a call of its own
        private class Bird(var wait: Int, val kind: Int) { var t = -1; var n = 0; var p = 0.0; var f = 0f; var side = 0f; var loud = 1f }
        private val birds = Array(5) { Bird(9000 + it * 7000, it % 4) }; private val gulls = Array(2) { Bird(20000 + it * 30000, 9) }
        private var beast = 60000; private val band = StreetBand()

        fun fill(l: FloatArray, r: FloatArray) { val h = heard; val dt = 1.0 / RATE; while (true) { val q = asked.poll() ?: break; if (ones.size < 14) ones += One(q[0].toInt(), q[1], q[2]) }
            val wind = ease(0, h.wind); val sea = ease(1, h.sea); val rain = ease(2, h.rain); val town = ease(3, h.town); val crowd = ease(4, h.crowd); val night = ease(5, h.night); val fans = ease(6, h.fans); val deep = if (h.under) .25f else 1f
            for (i in 0 until N) { val t = time + i * dt; val n = noise(); val n2 = noise()
                // the air: a wind that comes and goes
                val gust = .55f + .45f * sin(t * .43).toFloat() * sin(t * .17 + 1).toFloat(); w1 += (n - w1) * (.012f + .02f * gust * wind); w2 += (w1 - w2) * .05f; var a = w2 * 1.7f * wind * gust; var b = a
                // the town far off
                town1 += (n2 - town1) * .008f; town2 += (town1 - town2) * .02f; val hum = town2 * 2.0f * town; a += hum; b += hum * .9f
                // the sea runs up and draws back
                if (sea > .005f) { val v = (.5f + .5f * sin(t * .62).toFloat()); val v2 = .5f + .5f * sin(t * .47 + 2).toFloat(); s1 += (n - s1) * (.05f + .16f * v); s2 += (n2 - s2) * (.05f + .16f * v2); a += s1 * sea * (.10f + .36f * v * v); b += s2 * sea * (.10f + .36f * v2 * v2) }
                if (rain > .005f) { r1 += (n - r1) * .45f; r2 += (n2 - r2) * .45f; a += (n - r1) * .10f * rain + (if (n2 > .9985f) n * .22f * rain else 0f); b += (n2 - r2) * .10f * rain }
                if (night > .02f) { val q = (t * 2.1) % 1.0; if (q < .42) { cr += TAU * 4300 / RATE; val e = (sin(q * TAU * 13).coerceAtLeast(0.0) * sin(q / .42 * PI)).toFloat(); a += sin(cr).toFloat() * e * .022f * night; b += sin(cr * 1.03).toFloat() * e * .028f * night } }
                l[i] += a * deep; r[i] += b * deep }
            for (k in 0..4) { val q = h.near[k]; engine(k, q[0], q[1], q[2], q[3].toInt(), l, r) }; engine(5, if (h.own >= 0f) .55f else 0f, 0f, max(0f, h.own), h.ownKind, l, r)
            if (crowd > .01f) murmur(crowd, l, r); if (fans > .01f) for (i in 0 until N) { val x = noise(); if (abs(x) > 1 - .05f * fans) { l[i] += x * .16f * fans; r[i] += noise() * .16f * fans } }
            for (q in birds) call(q, h.birds, l, r); for (q in gulls) call(q, h.gulls, l, r)
            beast -= N; if (beast < 0) { beast = RATE * (9 + (Math.random() * 14).toInt()); if (h.dog > .05f && Math.random() < .5) ones += One(20, h.dog * .7f, 0f) else if (h.cat > .05f) ones += One(21, h.cat * .5f, 0f) else if (h.till) ones += One(9, .25f, .3f) }
            wail(ease(7, h.siren), l, r); band.play(h.music, h.musicLoud, h.musicSide, l, r)
            var z = 0; while (z < ones.size) { if (single(ones[z], l, r)) z++ else ones.removeAt(z) }
            time += N * dt }

        /** An engine: its firing, the roar of the wheels and, on rails, the hum of the motor. */
        private fun engine(k: Int, loud: Float, side: Float, v: Float, kind: Int, l: FloatArray, r: FloatArray) { val s = eSm[k]; s[0] += (loud - s[0]) * .16f; s[1] += (side - s[1]) * .2f; s[2] += (v - s[2]) * .12f; if (s[0] < .004f) return; val gl = s[0] * min(1f, 1 - s[1] * .75f); val gr = s[0] * min(1f, 1 + s[1] * .75f); val u = s[2]
            // the gears: the pitch climbs, falls back and climbs again
            val gear = when { u < 5f -> u / 5f; u < 10f -> .35f + (u - 5) / 5f * .65f; u < 17f -> .42f + (u - 10) / 7f * .58f; else -> .5f + min(1f, (u - 17) / 18f) * .5f }; val f = when (kind) { 1 -> 24f + 34f * gear; 2 -> 52f + 120f * gear; 3 -> 60f + u * 17f; 4 -> 17f; else -> 34f + 62f * gear }.toDouble(); val tyre = min(1f, u / 14f)
            for (i in 0 until N) { eng[k][0] += f / RATE; if (eng[k][0] >= 1) eng[k][0] -= 1.0; val p = eng[k][0]; eng[k][1] += f * .5 / RATE; if (eng[k][1] >= 1) eng[k][1] -= 1.0; val n = noise(); s[3] += (n - s[3]) * (if (kind == 4) .03f else .11f); s[4] += (n - s[4]) * .02f
                val e = when (kind) { 3 -> sin(p * TAU).toFloat() * .10f * min(1f, u / 3f) + s[4] * (.5f + tyre) + (if (((time + i.toDouble() / RATE) * max(1f, u) / 9.0) % 1.0 < .012 && u > 2f) n * .25f else 0f)
                    4 -> (sin(p * TAU) * .5 + sin(p * TAU * 2) * .25).toFloat() * .32f + s[3] * .4f
                    else -> { val saw = (p * 2 - 1).toFloat(); val x = (saw * .5f + sin(p * TAU).toFloat() * .5f + sin(eng[k][1] * TAU).toFloat() * .55f); s[5] += (x - s[5]) * (if (kind == 1) .07f else if (kind == 2) .22f else .12f); s[5] * (if (kind == 1) .40f else if (kind == 2) .34f else .24f) * (.65f + .5f * gear) + s[3] * tyre * .42f } }
                l[i] += e * gl; r[i] += e * gr } }

        /** Many people talking at once: four voices nobody understands. */
        private fun murmur(g: Float, l: FloatArray, r: FloatArray) { for (k in 0..3) { val q = voices[k]; q[4] -= 1f; if (q[4] <= 0f) { q[4] = 3f + (Math.random() * 7).toFloat(); q[5] = if (Math.random() < .24) 0f else .35f + Math.random().toFloat() * .65f; q[3] = (if (k % 2 == 0) 105f else 190f) * (.86f + Math.random().toFloat() * .32f); q[2] = 380f + Math.random().toFloat() * 620f }
            val w = 2 * sin(PI * q[2] / RATE).toFloat(); val gl = g * (if (k < 2) .9f else .5f); val gr = g * (if (k < 2) .5f else .9f); var ph = vp[k]
            for (i in 0 until N) { va[k] += (q[5] - va[k]) * .0025f; ph += q[3] / RATE; if (ph >= 1) ph -= 1.0; val x = (if (ph < .16) 1f else -.19f) + noise() * .22f; val hi = x - q[0] - q[1] * .42f; q[1] += w * hi; q[0] += w * q[1]; val s = q[1] * va[k] * .070f; l[i] += s * gl; r[i] += s * gr }; vp[k] = ph } }
        private val vp = DoubleArray(4); private val va = FloatArray(4)

        private fun call(b: Bird, loud: Float, l: FloatArray, r: FloatArray) { if (b.t < 0) { b.wait -= N; if (b.wait > 0) return; if (loud < .03f) { b.wait = RATE; return }; b.t = 0; b.n = 2 + (Math.random() * 5).toInt(); b.f = if (b.kind == 9) 1050f + Math.random().toFloat() * 260f else 2500f + Math.random().toFloat() * 1700f; b.side = Math.random().toFloat() * 1.8f - .9f; b.loud = .35f + Math.random().toFloat() * .65f }
            val len = when (b.kind) { 0 -> .085; 1 -> .16; 2 -> .05; 3 -> .30; else -> .42 } * RATE; val gap = when (b.kind) { 2 -> 1.35; 9 -> 1.25; else -> 1.7 }; val gl = loud * b.loud * min(1f, 1 - b.side); val gr = loud * b.loud * min(1f, 1 + b.side)
            for (i in 0 until N) { val u = b.t / len; if (u < 1) { val e = sin(u * PI).toFloat(); val f = b.f * when (b.kind) { 0 -> 1.25 - .5 * u; 1 -> .85 + .3 * sin(u * TAU * 2); 2 -> 1.0 + .35 * u; 3 -> 1.05 + .05 * sin(u * TAU * 9); else -> .82 + .5 * sin(u * PI) - .2 * u }; b.p += TAU * f / RATE; val s = (if (b.kind == 9) (sin(b.p) * .5 + sin(b.p * 2) * .35 + sin(b.p * 3) * .25).toFloat() * .11f else sin(b.p).toFloat() * .055f) * e * e; l[i] += s * gl; r[i] += s * gr }
                if (++b.t > len * gap) { b.t = 0; if (--b.n <= 0) { b.t = -1; b.wait = (RATE * (1.2 + Math.random() * (if (b.kind == 9) 9 else 5))).toInt(); return } } } }

        private fun single(o: One, l: FloatArray, r: FloatArray): Boolean { for (i in 0 until N) { val t = o.t++ / RATE.toFloat(); val n = noise(); val s = when (o.what) {
                // a step: the heel, then the sole
                0 -> { o.a += (n - o.a) * .38f * o.pitch; if (t > .13f) return false; (o.a * exp(-t * 95f) + (if (t > .045f) o.a * .55f * exp(-(t - .045f) * 80f) else 0f)) * .34f + sin(t * 520f * o.pitch) * exp(-t * 75f) * .10f }
                1 -> { o.a += (n - o.a) * .5f; if (t > .2f) return false; (n - o.a) * exp(-t * 26f) * min(1f, t * 60f) * .15f }
                2 -> { o.a += (n - o.a) * .14f; if (t > .16f) return false; o.a * exp(-t * 48f) * .5f + sin(t * 660f * o.pitch) * exp(-t * 46f) * .13f }
                3 -> { o.b = .06f + .2f * exp(-t * 7f); o.a += (n - o.a) * o.b; if (t > .5f) return false; o.a * exp(-t * 7f) * .6f }
                4 -> { if (t > 1.3f) return false; ((sin(t * 13200f) + .6f * sin(t * 17900f)) * exp(-t * 5f) + (if (t > .16f) (sin(t * 12500f) + .6f * sin(t * 16100f)) * exp(-(t - .16f) * 5f) else 0f)) * .055f }
                5 -> { o.a += (n - o.a) * (.006f + .05f * exp(-t * 2.6f)); if (t > 5f) return false; o.a * 3.0f * exp(-t * .8f) * min(1f, t * 9f) * (.7f + .3f * sin(t * 9f)) }
                6 -> { o.a += (n - o.a) * .6f; if (t > .9f) return false; (n - o.a * .5f) * (if (t < .55f) .10f * min(1f, t * 20f) else .10f * exp(-(t - .55f) * 16f)) }
                7 -> { if (t > .42f) return false; val k = min(1f, min(t, .42f - t) * 60f); (sq(t * 415f) + sq(t * 523f)) * .055f * k }
                8 -> { if (t > 1.1f) return false; val q = t % .36f; (sin(q * 8200f) + .5f * sin(q * 12800f)) * exp(-q * 9f) * .09f }
                9 -> { if (t > .7f) return false; if (t < .06f) sin(t * 12600f) * .06f else if (t > .1f) (sin(t * 21000f) + sin(t * 26500f)) * exp(-(t - .1f) * 9f) * .045f else 0f }
                10 -> { if (t > .5f) return false; val f = if (t < .07f) 1318f else 1976f; (sin(t * f * TAU.toFloat()) + .35f * sin(t * f * 2 * TAU.toFloat())) * exp(-(if (t < .07f) t else t - .07f) * 9f) * .10f }
                11 -> { if (t > .42f) return false; (sin(t * 784f * TAU.toFloat()) + sin(t * 1175f * TAU.toFloat())) * exp(-t * 9f) * min(1f, t * 200f) * .09f }
                12 -> { if (t > .16f) return false; sin(t * 660f * TAU.toFloat()) * min(1f, min(t, .16f - t) * 90f) * .12f }
                13 -> { if (t > 1.25f) return false; val i = min(3, (t / .13f).toInt()); val u = t - i * .13f; val f = floatArrayOf(523f, 659f, 784f, 1047f)[i]; (sin(u * f * TAU.toFloat()) + .5f * sin(u * f * 2 * TAU.toFloat()) + (if (i == 3) .6f * sin(u * 784f * TAU.toFloat()) else 0f)) * exp(-u * (if (i == 3) 3.4f else 7f)) * min(1f, u * 160f) * .11f }
                14 -> { o.a += (n - o.a) * .32f; if (t > .7f) return false; o.a * exp(-t * 11f) * .95f + (n - o.a) * exp(-t * 6f) * (if (n > .55f) .16f else .03f) + sin(t * 62f * TAU.toFloat()) * exp(-t * 18f) * .4f }
                15 -> { if (t > .8f) return false; val f = if (t < .25f) 330f else 233f; sq(t * f) * .05f * exp(-(if (t < .25f) t else t - .25f) * 5f) }
                16 -> { o.a += (n - o.a) * .12f; if (t > .22f) return false; o.a * exp(-t * 30f) * .9f + sin(t * 85f * TAU.toFloat()) * exp(-t * 34f) * .3f }
                // something on the fire, a sip, a bite
                17 -> { o.a += (n - o.a) * .7f; if (t > 1.5f) return false; (n - o.a) * min(1f, t * 5f) * min(1f, (1.5f - t) * 2f) * .07f + (if (t > 1f) sin(t * 5200f) * exp(-(t - 1f) * 9f) * .08f else 0f) }
                18 -> { if (t > .75f) return false; val q = t % .25f; sin(q * (1500f + 2600f * q * 4)) * exp(-q * 22f) * min(1f, q * 200f) * .16f }
                19 -> { o.a += (n - o.a) * .5f; if (t > .7f) return false; val q = t % .23f; (n - o.a) * exp(-q * 34f) * (if (n > .1f) 1f else .3f) * .22f }
                20 -> { if (t > .62f) return false; val q = if (t > .34f) t - .34f else t; o.p += (420f - 900f * q).coerceAtLeast(150f) * o.pitch / RATE; o.a += (((o.p % 1) * 2 - 1).toFloat() + n * .5f - o.a) * .3f; o.a * exp(-q * 17f) * min(1f, q * 120f) * .5f }
                21 -> { if (t > .75f) return false; val u = t / .75f; o.p += (560f + 330f * sin(u * PI.toFloat())) * o.pitch / RATE; val x = o.p * TAU; (sin(x) * .5 + sin(x * 2) * .3 + sin(x * 3) * .2 * (1 - u)).toFloat() * sin(u * PI.toFloat()) * .17f }
                // the latch of a door, then its hinges
                22 -> { if (t > .55f) return false; o.a += (n - o.a) * .35f; val q = if (t > .05f) t - .05f else 0f; o.p += (190f + 70f * sin(q * 31f)) / RATE; o.a * exp(-t * 90f) * .8f + (((o.p % 1) * 2 - 1).toFloat()) * exp(-(q - .2f) * (q - .2f) * 60f) * (if (t > .05f) .018f else 0f) }
                else -> return false }
                l[i] += s * o.l; r[i] += s * o.r }
            return true }
        private var sw = 0.0; private var ss = 0f
        /** Up and down, as they do. */
        private fun wail(g: Float, l: FloatArray, r: FloatArray) { if (g < .004f) return; for (i in 0 until N) { val t = time + i.toDouble() / RATE; val u = (t * .62) % 1.0; val f = 640 + 520 * (if (u < .5) u * 2 else 2 - u * 2); sw += f / RATE; if (sw >= 1) sw -= 1.0; ss += ((if (sw < .5) 1f else -1f) - ss) * .28f; val s = ss * .075f * g * g; l[i] += s; r[i] += s } }
        private fun sq(p: Float) = if (p % 1f < .5f) 1f else -1f }
}

/** The music in the street, played from notes: a band with drums, bass, chords and a lead; a guitar picked note by note; a beat to dance to; something quiet in a shop. */
internal class StreetBand {
    private companion object { const val RATE = 22050 }
    private var kind = 0; private var g = 0f; private var pan = 0f; private var pos = 0; private var step = -1; private var bar = 0; private var rnd = 777
    private fun noise(): Float { rnd = rnd * 1103515245 + 12345; return (rnd shr 16 and 0x7fff) / 16384f - 1f }
    // the drums: how long since each was struck; the voices: phase, step, loudness, wearing off, tone
    private var kick = 9f; private var snare = 9f; private var hat = 9f; private var hatLong = false; private var kp = 0f; private var h1 = 0f; private var sn1 = 0f
    private class V { var p = 0f; var d = 0f; var e = 0f; var fall = 0f; var lp = 0f; var tone = .2f; var wave = 0 }
    private val v = Array(8) { V() }
    private class String0 { var ring = FloatArray(400); var n = 0; var i = 0; var on = false }
    private val str = Array(6) { String0() }; private var next = 0
    private val songs = arrayOf(intArrayOf(9, 5, 0, 7), intArrayOf(0, 7, 9, 5), intArrayOf(2, 7, 0, 9), intArrayOf(4, 0, 7, 2)); private val minor = setOf(9, 2, 4)
    private val scale = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16); private val lead = IntArray(16) { -1 }
    private fun hz(m: Int) = 440f * 2f.pow((m - 69) / 12f)
    private fun note(i: Int, m: Int, loud: Float, fall: Float, tone: Float, wave: Int) { val q = v[i]; q.d = hz(m) / RATE; q.e = loud; q.fall = 1 - fall / RATE; q.tone = tone; q.wave = wave }
    private fun pluck(m: Int, loud: Float) { val s = str[next]; next = (next + 1) % str.size; s.n = (RATE / hz(m)).toInt().coerceIn(20, 399); for (k in 0 until s.n) s.ring[k] = noise() * loud; for (k in 1 until s.n) s.ring[k] = (s.ring[k] + s.ring[k - 1]) * .5f; s.i = 0; s.on = true }

    fun play(want: Int, loud: Float, side: Float, l: FloatArray, r: FloatArray) { if (want != kind && (g < .01f || kind == 0)) { kind = want; pos = 0; step = -1; bar = 0; for (q in v) q.e = 0f; for (s in str) s.on = false }; val to = if (want == kind) loud else 0f; if (kind == 0 || g < .003f && to < .003f) { g = to * .1f; return }; pan += (side - pan) * .15f; val gl = min(1f, 1 - pan * .7f); val gr = min(1f, 1 + pan * .7f)
        val beat = when (kind) { 1 -> .128f; 2 -> .165f; 3 -> .134f; else -> .21f }; val len = (beat * RATE).toInt()
        for (i in l.indices) { g += (to - g) * .0006f; if (pos % len == 0) { step = (step + 1) % 16; if (step == 0) bar++; strike() }; pos++; val dt = 1f / RATE; var s = 0f; var dry = 0f
            if (kind == 1 || kind == 3) { kick += dt; snare += dt; hat += dt; if (kick < .3f) { kp += (46f + 130f * exp(-kick * 38f)) / RATE; dry += sin(kp * 6.2831855f) * exp(-kick * 13f) * .62f }; val n = noise(); if (snare < .25f) { sn1 += (n - sn1) * .6f; dry += (sn1 * exp(-snare * 19f) * .34f + sin(snare * 1180f) * exp(-snare * 28f) * .2f) }; if (hat < .3f) { h1 += (n - h1) * .7f; dry += (n - h1) * exp(-hat * (if (hatLong) 14f else 60f)) * .20f } }
            for (q in v) if (q.e > .0004f) { q.p += q.d; if (q.p >= 1f) q.p -= 1f; val x = when (q.wave) { 0 -> q.p * 2 - 1; 1 -> if (q.p < .5f) .8f else -.8f; else -> sin(q.p * 6.2831855f) }; q.lp += (x - q.lp) * q.tone; s += q.lp * q.e; q.e *= q.fall }
            for (q in str) if (q.on) { val a = q.ring[q.i]; val j = (q.i + 1) % q.n; q.ring[q.i] = (a + q.ring[j]) * .4982f; q.i = j; s += a }
            // the guitars of the band are driven hard
            if (kind == 1) s = (s * 1.5f) / (1 + abs(s) * 1.2f); val o = (s * .5f + dry) * g * .8f; l[i] += o * gl; r[i] += o * gr } }

    private fun strike() { val song = songs[(bar / 16) % 4]; val root = song[(bar - 1 + 4) % 4]; val third = if (root in minor) 3 else 4; val low = 36 + root % 12; val part = bar / 8 % 4
        when (kind) {
            1 -> { if (step == 0 || step == 10 || step == 6 && bar % 2 == 0) { kick = 0f; kp = 0f }; if (step == 4 || step == 12 || bar % 8 == 7 && step >= 13) snare = 0f; if (step % 2 == 0) { hat = 0f; hatLong = step % 8 == 6 }
                if (step % 2 == 0) note(0, low - (if (low > 43) 12 else 0), .75f, 5f, .16f, 0); if (step % 8 == 0 || step % 8 == 3 || step % 8 == 6) for ((k, m) in intArrayOf(0, 7, 12).withIndex()) note(1 + k, 48 + root + m, .24f, 6f, .30f, 0)
                if (step == 0) for (k in 0..1) note(4 + k, 60 + root + (if (k == 0) third else 7), .07f, .7f, .10f, 1); if (step == 0 && bar % 2 == 1) tune(); if (part != 0) lead[step].let { if (it >= 0) note(6, 60 + it + (if (part == 3) 12 else 0), .42f, 3.4f, .34f, 0) } }
            2 -> { val chord = intArrayOf(0, 7, 12, 12 + third, 19, 24); val pat = intArrayOf(0, 3, 4, 5, 2, 4, 3, 4)[step % 8]; pluck(43 + root + chord[pat], if (step % 8 == 0) .8f else .5f); if (step == 0 && bar % 2 == 1) tune(); if (bar / 4 % 2 == 1) lead[step].let { if (it >= 0) note(6, 67 + it, .20f, 2.6f, .22f, 0) } }
            3 -> { if (step % 4 == 0) { kick = 0f; kp = 0f }; if (step == 4 || step == 12) snare = 0f; if (step % 4 == 2) { hat = 0f; hatLong = true } else if (step % 2 == 1) { hat = 0f; hatLong = false }; if (step % 4 != 0) note(0, low, .55f, 9f, .14f, 0); if (step == 3 || step == 6 || step == 11 || step == 14) for ((k, m) in intArrayOf(0, third, 7).withIndex()) note(1 + k, 60 + root + m, .15f, 8f, .28f, 1); if (step == 0 && bar % 2 == 1) tune(); if (part > 1) lead[step].let { if (it >= 0) note(6, 72 + it, .16f, 6f, .3f, 1) } }
            4 -> { if (step % 8 == 0) { note(0, low, .30f, 1.6f, .08f, 2); for ((k, m) in intArrayOf(0, third, 7, 11).withIndex()) note(1 + k, 60 + root + m, .10f, 1.3f, .12f, 1) }; if (step == 0 && bar % 2 == 1) tune(); if (step % 2 == 0) lead[step].let { if (it >= 0) note(6, 72 + it, .10f, 2.2f, .2f, 2) } } } }
    /** Two bars of melody, thought up as it goes along but never out of key. */
    private fun tune() { var at = (Math.random() * 6).toInt(); for (i in 0 until 16) { lead[i] = if (Math.random() < (if (i % 4 == 0) .8 else if (i % 2 == 0) .5 else .16)) { at = (at + (Math.random() * 5).toInt() - 2).coerceIn(0, scale.size - 1); scale[at] } else -1 } }
}
