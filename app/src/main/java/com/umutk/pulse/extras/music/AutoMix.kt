/*
 * Automix, after BitChord's Automix (github.com/kushagrasinghx/BitChord, GPL-3.0): DJ-style transitions. The tail of the playing
 * song and the head of the next one are decoded, their tempo and beat phase found from the onset envelope (autocorrelation),
 * and the next song enters on the beat, tempo-stretched to the playing one, then eases back to its own tempo.
 */
package com.umutk.pulse.extras.music

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.roundToInt

object AutoMix {
    /** Tempo and the time of a beat (ms in the song) near the analysed window. */
    data class Beat(val bpm: Float, val beatMs: Long)

    private val cache = object : LinkedHashMap<String, Beat?>(32, .75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Beat?>) = size > 40
    }

    fun on(c: Context) = c.getSharedPreferences("music_settings", Context.MODE_PRIVATE).getBoolean("automix", false)
    fun setOn(c: Context, v: Boolean) = c.getSharedPreferences("music_settings", Context.MODE_PRIVATE).edit().putBoolean("automix", v).apply()
    /** DJ cuts: the next song cuts in on the beat, at its own first beat, instead of blending over the outro. */
    fun cut(c: Context) = c.getSharedPreferences("music_settings", Context.MODE_PRIVATE).getBoolean("automix_cut", false)
    fun setCut(c: Context, v: Boolean) = c.getSharedPreferences("music_settings", Context.MODE_PRIVATE).edit().putBoolean("automix_cut", v).apply()

    /** The beat grid of [uri] in the 20 s window from [fromMs] (negative: counted from the end). Blocking; call off the main thread. */
    fun analyze(c: Context, uri: Uri, fromMs: Long, durMs: Long): Beat? {
        val key = "$uri#$fromMs"
        synchronized(cache) { if (cache.containsKey(key)) return cache[key] }
        val r = runCatching { run(c, uri, if (fromMs < 0) (durMs + fromMs).coerceAtLeast(0) else fromMs) }.getOrNull()
        synchronized(cache) { cache[key] = r }
        return r
    }

    private const val HOP = 512
    private fun run(c: Context, uri: Uri, startMs: Long): Beat? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(c, uri, null)
            val ti = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
            val fmt = ex.getTrackFormat(ti)
            ex.selectTrack(ti)
            ex.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(fmt, null, null, 0); codec.start()
            val want = rate * 20 // 20 s of mono
            val mono = FloatArray(want); var n = 0
            var firstUs = -1L
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var guard = 0
            while (n < want && guard++ < 20000) {
                if (!inDone) {
                    val ii = codec.dequeueInputBuffer(5000)
                    if (ii >= 0) {
                        val sz = ex.readSampleData(codec.getInputBuffer(ii)!!, 0)
                        if (sz < 0) { codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { codec.queueInputBuffer(ii, 0, sz, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val oi = codec.dequeueOutputBuffer(info, 5000)
                if (oi >= 0) {
                    if (firstUs < 0) firstUs = info.presentationTimeUs
                    val sb = codec.getOutputBuffer(oi)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
                    var k = 0
                    while (k + ch <= sb.remaining() && n < want) {
                        var s = 0f; for (j in 0 until ch) s += sb.get(k + j); mono[n++] = s / (ch * 32768f); k += ch
                    }
                    codec.releaseOutputBuffer(oi, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            runCatching { codec.stop(); codec.release() }
            if (n < rate * 6) return null
            // onset envelope: positive change of the frame energy
            val frames = n / HOP
            val env = FloatArray(frames)
            var prev = 0f
            for (f in 0 until frames) {
                var e = 0f; val b = f * HOP
                for (j in b until b + HOP) e += mono[j] * mono[j]
                e = kotlin.math.ln(1f + 100f * e)
                env[f] = (e - prev).coerceAtLeast(0f); prev = e
            }
            // tempo: autocorrelation over 70..180 BPM, weighted toward 120
            val fps = rate.toFloat() / HOP
            var best = 0f; var bestLag = 0
            val lo = (fps * 60f / 180f).toInt(); val hi = (fps * 60f / 70f).toInt()
            for (lag in lo..hi) {
                var s = 0f; for (f in lag until frames) s += env[f] * env[f - lag]
                val bpm = 60f * fps / lag
                s *= (1f - abs(kotlin.math.log2(bpm / 120f)) * .35f)
                if (s > best) { best = s; bestLag = lag }
            }
            if (bestLag == 0) return null
            // phase: the offset of the beat comb that collects the most onset
            var bp = 0f; var phase = 0
            for (p in 0 until bestLag) { var s = 0f; var f = p; while (f < frames) { s += env[f]; f += bestLag }; if (s > bp) { bp = s; phase = p } }
            val bpm = 60f * fps / bestLag
            return Beat((bpm * 10).roundToInt() / 10f, firstUs / 1000 + (phase * 1000f / fps).toLong())
        } finally { runCatching { ex.release() } }
    }

    /** The next beat of [b] at or after [ms]. */
    fun nextBeat(b: Beat, ms: Long): Long {
        val per = 60000f / b.bpm
        val k = kotlin.math.ceil((ms - b.beatMs) / per).toLong()
        return b.beatMs + (k * per).toLong()
    }

    /** The speed the incoming song plays at to match [cur]'s tempo (half/double folded), kept within ±8 %. */
    fun ratio(cur: Beat, next: Beat): Float {
        var r = cur.bpm / next.bpm
        while (r > 1.5f) r /= 2f
        while (r < .67f) r *= 2f
        return if (r in .92f..1.08f) r else 1f
    }
}
