package com.umutk.pulse.extras.convert

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The sound of any music or video file the phone can play, as a plain WAV (16 bit). */
internal object Sound {
    fun toWav(src: File, out: File, w: Work? = null) {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(src.path)
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: throw IllegalStateException("no sound")
            ex.selectTrack(track)
            val fmt = ex.getTrackFormat(track)
            var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var float = false
            val long = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L
            val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
            codec = dec
            dec.configure(fmt, null, null, 0)
            dec.start()
            var total = 0L
            FileOutputStream(out).use { fo ->
                val o = BufferedOutputStream(fo, 1 shl 16)
                o.write(ByteArray(44))
                val info = MediaCodec.BufferInfo()
                var fed = false
                while (true) {
                    if (!fed) {
                        val i = dec.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val n = ex.readSampleData(dec.getInputBuffer(i)!!, 0)
                            if (n < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); fed = true }
                            else { dec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); w?.at(if (long > 0) ex.sampleTime.toFloat() / long else 0f); ex.advance() }
                        }
                    }
                    val i = dec.dequeueOutputBuffer(info, 10_000)
                    if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = dec.outputFormat
                        rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        float = f.containsKey("pcm-encoding") && f.getInteger("pcm-encoding") == AudioFormat.ENCODING_PCM_FLOAT
                    } else if (i >= 0) {
                        val b = dec.getOutputBuffer(i)!!
                        b.position(info.offset); b.limit(info.offset + info.size)
                        val bytes: ByteArray
                        if (float) {
                            val f = b.order(ByteOrder.nativeOrder()).asFloatBuffer()
                            val s = ByteBuffer.allocate(f.remaining() * 2).order(ByteOrder.LITTLE_ENDIAN)
                            while (f.hasRemaining()) s.putShort((f.get().coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                            bytes = s.array()
                        } else { bytes = ByteArray(info.size); b.get(bytes) }
                        o.write(bytes)
                        total += bytes.size
                        dec.releaseOutputBuffer(i, false)
                        // the sizes in a WAV are 32 bit
                        if (total > 0xFFFFFF00L) throw IllegalStateException("too long for WAV")
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                }
                o.flush()
            }
            if (total == 0L) throw IllegalStateException("no sound")
            val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            h.put("RIFF".toByteArray()).putInt((total + 36).toInt()).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort())
            h.putInt(rate).putInt(rate * channels * 2).putShort((channels * 2).toShort()).putShort(16).put("data".toByteArray()).putInt(total.toInt())
            RandomAccessFile(out, "rw").use { it.seek(0); it.write(h.array()) }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            ex.release()
        }
    }
}
