package com.umutk.pulse.extras.music

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The voice of a stereo song told from its music, tone by tone: the sound is cut into short overlapping pieces, each turned into its frequencies, and every frequency
 * that stands the same in both ears (the middle, where a singer is mixed) within the range of a voice is the voice's; what leans to a side, the bass and the air above stay the
 * music's. The two halves then get their own loudness. It answers a piece's length late ([size] samples).
 */
class VoiceCut(rate: Int) {
    val size = if (rate > 60000) 8192 else 4096
    private val hop = size / 4; private val half = size / 2
    private val win = FloatArray(size) { (.5 - .5 * cos(2 * PI * it / size)).toFloat() }
    private val cosT = FloatArray(half) { cos(2 * PI * it / size).toFloat() }; private val sinT = FloatArray(half) { sin(2 * PI * it / size).toFloat() }
    private val rev = IntArray(size).also { r -> val bits = Integer.numberOfTrailingZeros(size); for (i in r.indices) r[i] = Integer.reverse(i) ushr (32 - bits) }
    private val inL = FloatArray(size); private val inR = FloatArray(size); private val sumL = FloatArray(size); private val sumR = FloatArray(size)
    private val re = FloatArray(size); private val im = FloatArray(size)
    private val same = FloatArray(half + 1); private val held = FloatArray(half + 1)
    // how much of each frequency can be a voice at all: nothing under 110 Hz, all from 170 Hz to 9 kHz, nothing over 13 kHz
    private val band = FloatArray(half + 1) { val f = it.toFloat() * rate / size; (ramp(f, 110f, 170f) * (1f - ramp(f, 9000f, 13000f))) }
    private val from = (200f * size / rate).toInt(); private val to = (4000f * size / rate).toInt().coerceAtMost(half)
    private var at = 0; private var lead = 0f
    /** The answer to the last [push]. */
    var l = 0f; private set
    var r = 0f; private set

    fun clear() { inL.fill(0f); inR.fill(0f); sumL.fill(0f); sumR.fill(0f); held.fill(0f); at = 0; lead = 0f }

    /** One pair of samples in, one (from [size] samples ago) out in [l] and [r]; [voice] and [music] are the loudness of the two halves. */
    fun push(x: Float, y: Float, voice: Float, music: Float) {
        val i = size - hop + at; inL[i] = x; inR[i] = y; l = sumL[at]; r = sumR[at]
        if (++at == hop) { at = 0; piece(voice, music) }
    }

    private fun piece(voice: Float, music: Float) {
        // what was given out goes, the rest moves up
        System.arraycopy(sumL, hop, sumL, 0, size - hop); System.arraycopy(sumR, hop, sumR, 0, size - hop); sumL.fill(0f, size - hop, size); sumR.fill(0f, size - hop, size)
        for (i in 0 until size) { val j = rev[i]; re[j] = inL[i] * win[i]; im[j] = inR[i] * win[i] }
        turn(false)
        var mid = 0f; var all = 1e-9f
        for (k in 1 until half) { val a = re[k]; val b = im[k]; val c = re[size - k]; val d = -im[size - k]; val e = a * a + b * b + c * c + d * d
            val s = 2f * (b * c - a * d); same[k] = if (e < 1e-12f) 0f else s / e; if (k in from until to) { all += e; mid += (if (same[k] > .7f) e else 0f) } }
        // while somebody sings, the echo of the voice at the sides goes down with it
        val now = ramp(mid / all, .35f, .8f); lead += (now - lead) * (if (now > lead) .5f else .12f); val dry = lead * .55f
        for (k in 1 until half) { val s = (same[k] * 2f + same[maxOf(1, k - 1)] + same[minOf(half - 1, k + 1)]) / 4f; val v = band[k] * maxOf(ramp(maxOf(s, same[k] - .1f), .45f, .85f), dry)
            held[k] += (v - held[k]) * (if (v > held[k]) .8f else .45f); val g = held[k] * voice + (1f - held[k]) * music; re[k] *= g; im[k] *= g; re[size - k] *= g; im[size - k] *= g }
        re[0] *= music; im[0] *= music; re[half] *= music; im[half] *= music
        for (i in 0 until size) { val j = rev[i]; if (j > i) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        turn(true)
        val n = 1f / (size * 1.5f); for (i in 0 until size) { sumL[i] += re[i] * win[i] * n; sumR[i] += im[i] * win[i] * n }
        System.arraycopy(inL, hop, inL, 0, size - hop); System.arraycopy(inR, hop, inR, 0, size - hop)
    }

    /** The turn into frequencies and [back]; the samples are already in the turned order. */
    private fun turn(back: Boolean) { var len = 2; while (len <= size) { val h = len / 2; val st = size / len; var i = 0
        while (i < size) { var t = 0; for (j in i until i + h) { val c = cosT[t]; val s = if (back) sinT[t] else -sinT[t]; val a = re[j + h] * c - im[j + h] * s; val b = re[j + h] * s + im[j + h] * c; re[j + h] = re[j] - a; im[j + h] = im[j] - b; re[j] += a; im[j] += b; t += st }; i += len }
        len = len shl 1 } }
    private fun ramp(x: Float, a: Float, b: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }
}
