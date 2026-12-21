package com.umutk.pulse.extras.music

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * While a song is paused because the media volume went to zero, a silent sound keeps the media stream open: with the screen off Android
 * sends the volume keys only to a stream that is playing, so without it the volume could not be turned up again (and the song not go on)
 * until the screen was turned on. It stops when the volume comes back, and on its own after 30 minutes.
 */
object SilentKeep {
    @Volatile private var thread: Thread? = null

    fun start() {
        if (thread != null) return
        thread = Thread {
            val rate = 8000
            val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(1600)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(min).setTransferMode(AudioTrack.MODE_STREAM).build()
            }.getOrNull() ?: run { thread = null; return@Thread }
            val zeros = ByteArray(min)
            val until = System.currentTimeMillis() + 30 * 60_000L
            try {
                track.play()
                while (thread === Thread.currentThread() && System.currentTimeMillis() < until) {
                    if (track.write(zeros, 0, zeros.size) < 0) break
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { track.stop() }; runCatching { track.release() }
                if (thread === Thread.currentThread()) thread = null
            }
        }.apply { isDaemon = true; name = "pulse-silent-keep"; start() }
    }

    fun stop() { thread = null }
}
