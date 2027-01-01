package com.umutk.pulse.extras.convert

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.umutk.pulse.extras.convert.mp4v.Avi
import com.umutk.pulse.extras.convert.mp4v.Mp4v
import com.umutk.pulse.extras.convert.mp4v.Pic
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One conversion under way: how far it is (0..1) and whether it was asked to stop. */
class Work {
    @Volatile var part = 0f
    @Volatile var stop = false
    /** Set when the film had a sound that nothing on the phone can read: it was written without it. */
    @Volatile var mute = false
    fun at(f: Float) { if (stop) throw java.util.concurrent.CancellationException(); part = f.coerceIn(0f, 1f) }
}

/**
 * AVI films turned into MP4. Most of them hold DivX or Xvid, for which newer phones have no decoder (or one that only knows the simple kind and
 * mixes up the order of the pictures), so the pictures are decoded here ([Mp4v]); the phone's own encoders write H.264 and AAC.
 */
internal object Film {
    /** True when [src] is an AVI whose pictures are decoded here. */
    fun knows(src: File): Boolean = runCatching { Avi(src).use { it.video >= 0 && it.family() != "" && it.width >= 16 && it.height >= 16 } }.getOrDefault(false)

    fun toMp4(src: File, out: File, box: File, w: Work) {
        Avi(src).use { a ->
            val mid = File(box.apply { mkdirs() }, "sound_${System.nanoTime()}.m4a")
            try {
                val hasSound = a.sound >= 0 && runCatching { sound(a, mid, "m4a", w, 0f, .12f) }.onFailure { if (it is java.util.concurrent.CancellationException) throw it; w.mute = true }.isSuccess
                pictures(a, out, mid.takeIf { hasSound }, w, if (hasSound) .12f else 0f)
            } finally { mid.delete(); page = null }
        }
    }

    /** Only the sound of an AVI, as M4A or WAV. */
    fun toSound(src: File, out: File, target: String, w: Work) = Avi(src).use { a -> if (a.sound < 0) throw IllegalStateException("no sound"); sound(a, out, target, w, 0f, 1f) }

    // ---- sound ----

    /** Takes plain 16 bit samples. */
    private interface Pcm { fun open(rate: Int, channels: Int); fun put(b: ByteArray, n: Int); fun end() }

    private fun sound(a: Avi, out: File, target: String, w: Work, from: Float, to: Float) {
        val sink = if (target == "wav") Wav(out) else Aac(out)
        fun at(f: Float) = w.at(from + (to - from) * f)
        try {
            when (a.tag) {
                1 -> {
                    sink.open(a.hertz, a.channels)
                    a.read(a.sound) { d, n, f ->
                        at(f)
                        when (a.bits) {
                            16 -> sink.put(d, n)
                            8 -> sink.put(ByteArray(n * 2).also { for (i in 0 until n) it[i * 2 + 1] = ((d[i].toInt() and 0xFF) - 128).toByte() }, n * 2)
                            24 -> sink.put(ByteArray(n / 3 * 2).also { for (i in 0 until n / 3) { it[i * 2] = d[i * 3 + 1]; it[i * 2 + 1] = d[i * 3 + 2] } }, n / 3 * 2)
                            else -> throw IllegalStateException("PCM ${a.bits}")
                        }
                    }
                }
                0x55, 0x50, 0x2000 -> {
                    val dec = Decoder(MediaFormat.createAudioFormat(when (a.tag) { 0x50 -> "audio/mpeg-L2"; 0x2000 -> "audio/ac3"; else -> "audio/mpeg" }, a.hertz, a.channels), sink)
                    try {
                        // the chunks of an AVI cut the sound anywhere: whole frames are put together again
                        var rest = ByteArray(1 shl 16); var n = 0
                        a.read(a.sound) { d, k, f ->
                            at(f)
                            if (n + k > rest.size) rest = rest.copyOf((n + k) * 2)
                            System.arraycopy(d, 0, rest, n, k); n += k
                            var i = 0
                            while (i + 6 <= n) {
                                val l = Avi.frame(rest, i, n)
                                if (l == 0) { i++; continue }
                                if (i + l > n) break
                                dec.feed(rest, i, l); i += l
                            }
                            System.arraycopy(rest, i, rest, 0, n - i); n -= i
                        }
                        dec.finish()
                    } finally { dec.close() }
                }
                0xFF, 0x706D -> {
                    val fmt = MediaFormat.createAudioFormat("audio/mp4a-latm", a.hertz, a.channels)
                    if (a.extra.size >= 2) fmt.setByteBuffer("csd-0", ByteBuffer.wrap(a.extra)) else {
                        val i = intArrayOf(96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050, 16000, 12000, 11025, 8000, 7350).indexOf(a.hertz).coerceAtLeast(0)
                        fmt.setByteBuffer("csd-0", ByteBuffer.wrap(byteArrayOf((2 shl 3 or (i shr 1)).toByte(), ((i and 1) shl 7 or (a.channels shl 3)).toByte())))
                    }
                    val dec = Decoder(fmt, sink)
                    try { a.read(a.sound) { d, n, f -> at(f); if (n > 0) dec.feed(d, 0, n) }; dec.finish() } finally { dec.close() }
                }
                else -> throw IllegalStateException("sound 0x" + Integer.toHexString(a.tag))
            }
            sink.end()
        } catch (e: Throwable) { runCatching { (sink as java.io.Closeable).close() }; out.delete(); throw e }
        (sink as java.io.Closeable).close()
    }

    /** One of the phone's sound decoders, fed frame by frame. */
    private class Decoder(fmt: MediaFormat, private val sink: Pcm) {
        private val c = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
        private val info = MediaCodec.BufferInfo()
        private var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        private var channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        private var float = false
        private var open = false
        private var fed = 0L

        init { try { c.configure(fmt, null, null, 0); c.start() } catch (e: Throwable) { c.release(); throw e } }

        fun feed(d: ByteArray, at: Int, n: Int) {
            while (true) {
                val i = c.dequeueInputBuffer(5_000)
                if (i >= 0) { val b = c.getInputBuffer(i)!!; b.clear(); b.put(d, at, n); c.queueInputBuffer(i, 0, n, fed++ * 20_000, 0); drain(0); return }
                drain(5_000)
            }
        }

        fun finish() {
            var i = -1
            var turns = 0
            while (i < 0) { i = c.dequeueInputBuffer(5_000); if (i < 0) drain(5_000); if (++turns > 2000) throw IllegalStateException("sound decoder") }
            c.queueInputBuffer(i, 0, 0, fed * 20_000, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            turns = 0
            while (!drain(10_000)) if (++turns > 1000) throw IllegalStateException("sound decoder")
            if (!open) throw IllegalStateException("no sound")
        }

        /** True at the end. */
        private fun drain(wait: Long): Boolean {
            while (true) {
                val i = c.dequeueOutputBuffer(info, wait)
                if (i == MediaCodec.INFO_TRY_AGAIN_LATER) return false
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = c.outputFormat
                    rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    float = f.containsKey("pcm-encoding") && f.getInteger("pcm-encoding") == android.media.AudioFormat.ENCODING_PCM_FLOAT
                    continue
                }
                if (i < 0) continue
                if (info.size > 0) {
                    if (!open) { open = true; sink.open(rate, minOf(channels, 2)) }
                    val b = c.getOutputBuffer(i)!!
                    b.position(info.offset); b.limit(info.offset + info.size); b.order(ByteOrder.nativeOrder())
                    val s: ShortArray
                    if (float) { val q = b.asFloatBuffer(); s = ShortArray(q.remaining()) { (q.get().coerceIn(-1f, 1f) * 32767f).toInt().toShort() } } else { val q = b.asShortBuffer(); s = ShortArray(q.remaining()); q.get(s) }
                    val flat = if (channels > 2) stereo(s, channels) else s
                    val o = ByteArray(flat.size * 2)
                    for (k in flat.indices) { o[k * 2] = flat[k].toByte(); o[k * 2 + 1] = (flat[k].toInt() shr 8).toByte() }
                    sink.put(o, o.size)
                }
                c.releaseOutputBuffer(i, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
            }
        }

        /** Front left and right with the middle and the back mixed in (left, right, middle, bass, back left, back right). */
        private fun stereo(s: ShortArray, ch: Int): ShortArray {
            val n = s.size / ch
            val o = ShortArray(n * 2)
            for (i in 0 until n) {
                val k = i * ch
                val mid = if (ch >= 3) s[k + 2] * .5f else 0f
                val bl = if (ch >= 6) s[k + 4] * .4f else 0f; val br = if (ch >= 6) s[k + 5] * .4f else 0f
                o[i * 2] = (s[k] * .6f + mid + bl).toInt().coerceIn(-32768, 32767).toShort()
                o[i * 2 + 1] = (s[k + 1] * .6f + mid + br).toInt().coerceIn(-32768, 32767).toShort()
            }
            return o
        }

        fun close() { runCatching { c.stop() }; runCatching { c.release() } }
    }

    private class Wav(private val out: File) : Pcm, java.io.Closeable {
        private val o = BufferedOutputStream(FileOutputStream(out), 1 shl 16)
        private var rate = 0; private var ch = 0; private var total = 0L
        override fun open(rate: Int, channels: Int) { this.rate = rate; ch = channels; o.write(ByteArray(44)) }
        override fun put(b: ByteArray, n: Int) { total += n; if (total > 0xFFFFFF00L) throw IllegalStateException("too long for WAV"); o.write(b, 0, n) }
        override fun end() {
            if (total == 0L) throw IllegalStateException("no sound")
            o.flush()
            val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            h.put("RIFF".toByteArray()).putInt((total + 36).toInt()).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(ch.toShort())
            h.putInt(rate).putInt(rate * ch * 2).putShort((ch * 2).toShort()).putShort(16).put("data".toByteArray()).putInt(total.toInt())
            RandomAccessFile(out, "rw").use { it.seek(0); it.write(h.array()) }
        }
        override fun close() { o.close() }
    }

    /** AAC in an M4A. */
    private class Aac(private val out: File) : Pcm, java.io.Closeable {
        private var c: MediaCodec? = null
        private var mux: MediaMuxer? = null
        private var track = -1
        private val info = MediaCodec.BufferInfo()
        private var step = 4; private var rate = 44100; private var frames = 0L

        override fun open(rate: Int, channels: Int) {
            this.rate = rate; step = channels * 2
            val f = MediaFormat.createAudioFormat("audio/mp4a-latm", rate, channels)
            f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            f.setInteger(MediaFormat.KEY_BIT_RATE, if (rate < 24000) 32_000 * channels else 80_000 * channels)
            f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 shl 16)
            val e = MediaCodec.createEncoderByType("audio/mp4a-latm"); c = e
            e.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); e.start()
            mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }

        override fun put(b: ByteArray, n: Int) {
            val e = c!!
            var at = 0
            while (at < n) {
                val i = e.dequeueInputBuffer(5_000)
                if (i < 0) { drain(5_000); continue }
                val q = e.getInputBuffer(i)!!; q.clear()
                val k = minOf(n - at, q.remaining() / step * step)
                q.put(b, at, k)
                e.queueInputBuffer(i, 0, k, frames * 1_000_000 / rate, 0)
                frames += k / step; at += k
                drain(0)
            }
        }

        override fun end() {
            val e = c ?: throw IllegalStateException("no sound")
            var i = -1
            var turns = 0
            while (i < 0) { i = e.dequeueInputBuffer(5_000); if (i < 0) drain(5_000); if (++turns > 2000) throw IllegalStateException("sound encoder") }
            e.queueInputBuffer(i, 0, 0, frames * 1_000_000 / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            turns = 0
            while (!drain(10_000)) if (++turns > 1000) throw IllegalStateException("sound encoder")
            if (track < 0) throw IllegalStateException("no sound")
            mux!!.stop()
        }

        private fun drain(wait: Long): Boolean {
            val e = c!!; val m = mux!!
            while (true) {
                val i = e.dequeueOutputBuffer(info, wait)
                if (i == MediaCodec.INFO_TRY_AGAIN_LATER) return false
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = m.addTrack(e.outputFormat); m.start(); continue }
                if (i < 0) continue
                val b = e.getOutputBuffer(i)!!
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { b.position(info.offset); b.limit(info.offset + info.size); m.writeSampleData(track, b, info) }
                e.releaseOutputBuffer(i, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
            }
        }

        override fun close() { runCatching { c?.stop() }; runCatching { c?.release() }; runCatching { mux?.release() } }
    }

    // ---- pictures ----

    private fun pictures(a: Avi, out: File, sound: File?, w: Work, from: Float) {
        val e = Encoder(a, out, sound)
        try {
            val size = a.scale * 1e6 / a.rate
            var turn = 0L
            var at = 0f
            val show = Mp4v.Out { p -> if (p != null) e.put(p, (turn * size).toLong()); turn++; w.at(from + (1f - from) * at) }
            if (a.family() == "mjpg") a.read(a.video) { d, n, f -> at = f; show.frame(if (n > 0) jpeg(d, n, a.width, a.height) else null) }
            else {
                val dec = Mp4v()
                a.read(a.video) { d, n, f -> at = f; dec.decode(d, n, show) }
                dec.flush(show)
                if (dec.broken * 2L > turn) throw IllegalStateException("damaged")
            }
            e.finish()
        } finally { e.close() }
    }

    private var page: Pic? = null

    /** A picture of a Motion JPEG film; null when it is damaged. */
    private fun jpeg(d: ByteArray, n: Int, w: Int, h: Int): Pic? {
        val b: Bitmap = BitmapFactory.decodeByteArray(d, 0, n, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }) ?: return null
        val pw = (w + 1) / 2 * 2; val ph = (h + 1) / 2 * 2
        val p = page?.takeIf { it.w == pw && it.h == ph } ?: Pic(pw, ph).also { page = it }
        p.cropW = w; p.cropH = h
        val fit = if (b.width != w || b.height != h) Bitmap.createScaledBitmap(b, w, h, true).also { if (it !== b) b.recycle() } else b
        val px = IntArray(w * h); fit.getPixels(px, 0, w, 0, 0, w, h); fit.recycle()
        val (yy, uu, vv) = p.data
        for (y in 0 until ph) for (x in 0 until pw) {
            val c = px[minOf(y, h - 1) * w + minOf(x, w - 1)]
            val r = c shr 16 and 255; val g = c shr 8 and 255; val l = c and 255
            yy[y * pw + x] = ((66 * r + 129 * g + 25 * l + 128 shr 8) + 16 - 128).toByte()
            if (x and 1 == 0 && y and 1 == 0) {
                uu[y / 2 * (pw / 2) + x / 2] = (-38 * r - 74 * g + 112 * l + 128 shr 8).toByte()
                vv[y / 2 * (pw / 2) + x / 2] = (112 * r - 94 * g - 18 * l + 128 shr 8).toByte()
            }
        }
        return p
    }

    /** H.264 by the phone's encoder, put into an MP4 together with the finished sound. */
    private class Encoder(a: Avi, out: File, sound: File?) {
        private val c = MediaCodec.createEncoderByType("video/avc")
        private val mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        private val info = MediaCodec.BufferInfo()
        private val ex: MediaExtractor?
        private val w: Int
        private val h: Int
        private var track = -1; private var voice = -1
        private var on = false; private var count = 0
        private val box = ByteBuffer.allocate(1 shl 18)
        private val bi = MediaCodec.BufferInfo()

        init {
            try {
                val can = c.codecInfo.getCapabilitiesForType("video/avc").videoCapabilities
                // even sides, and what the encoder can take (some want steps of 16)
                w = (a.width / can.widthAlignment.coerceAtLeast(2)) * can.widthAlignment.coerceAtLeast(2)
                h = (a.height / can.heightAlignment.coerceAtLeast(2)) * can.heightAlignment.coerceAtLeast(2)
                val fps = (a.rate.toDouble() / a.scale).coerceIn(1.0, 120.0)
                val f = MediaFormat.createVideoFormat("video/avc", w, h)
                f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                f.setInteger(MediaFormat.KEY_BIT_RATE, can.bitrateRange.clamp((w.toLong() * h * fps * .16).toLong().coerceIn(900_000, 12_000_000).toInt()))
                f.setInteger(MediaFormat.KEY_FRAME_RATE, Math.round(fps).toInt().coerceAtLeast(1))
                f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
                c.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                c.start()
                ex = sound?.let { s -> MediaExtractor().also { it.setDataSource(s.path); it.selectTrack(0) } }
            } catch (e: Throwable) { runCatching { c.release() }; runCatching { mux.release() }; throw e }
        }

        private var row = ByteArray(0)

        fun put(p: Pic, us: Long) {
            var i: Int
            var turns = 0
            while (true) { i = c.dequeueInputBuffer(5_000); if (i >= 0) break; drain(5_000); if (++turns > 4000) throw IllegalStateException("video encoder") }
            val im = c.getInputImage(i) ?: throw IllegalStateException("video encoder")
            for (k in 0..2) {
                val pl = im.planes[k]; val b = pl.buffer; val rs = pl.rowStride; val ps = pl.pixelStride
                val src = p.data[k]; val sw = if (k == 0) p.w else p.w / 2
                val ww = minOf(if (k == 0) w else w / 2, sw); val hh = minOf(if (k == 0) h else h / 2, src.size / sw)
                if (row.size < ww) row = ByteArray(ww)
                for (y in 0 until hh) {
                    val o = y * sw
                    if (ps == 1) { for (x in 0 until ww) row[x] = (src[o + x].toInt() xor 0x80).toByte(); b.position(y * rs); b.put(row, 0, ww) }
                    else for (x in 0 until ww) b.put(y * rs + x * ps, (src[o + x].toInt() xor 0x80).toByte())
                }
            }
            c.queueInputBuffer(i, 0, w * h * 3 / 2, us, 0)
            drain(0)
        }

        fun finish() {
            var i = -1
            var turns = 0
            while (i < 0) { i = c.dequeueInputBuffer(5_000); if (i < 0) drain(5_000); if (++turns > 4000) throw IllegalStateException("video encoder") }
            c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            turns = 0
            while (!drain(10_000)) if (++turns > 1000) throw IllegalStateException("video encoder")
            if (count == 0) throw IllegalStateException("no picture")
            voiceTo(Long.MAX_VALUE)
            mux.stop()
        }

        private fun drain(wait: Long): Boolean {
            while (true) {
                val i = c.dequeueOutputBuffer(info, wait)
                if (i == MediaCodec.INFO_TRY_AGAIN_LATER) return false
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    track = mux.addTrack(c.outputFormat)
                    ex?.let { voice = mux.addTrack(it.getTrackFormat(0)) }
                    mux.start(); on = true
                    continue
                }
                if (i < 0) continue
                val b = c.getOutputBuffer(i)!!
                if (on && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    b.position(info.offset); b.limit(info.offset + info.size)
                    mux.writeSampleData(track, b, info); count++
                    voiceTo(info.presentationTimeUs)
                }
                c.releaseOutputBuffer(i, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
            }
        }

        /** The sound up to [us], so that both lie side by side in the file. */
        private fun voiceTo(us: Long) {
            val x = ex ?: return
            while (x.sampleTime in 0..us) {
                val n = x.readSampleData(box, 0); if (n < 0) return
                bi.set(0, n, x.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                mux.writeSampleData(voice, box, bi)
                if (!x.advance()) return
            }
        }

        fun close() { runCatching { c.stop() }; runCatching { c.release() }; runCatching { ex?.release() }; runCatching { mux.release() } }
    }
}
