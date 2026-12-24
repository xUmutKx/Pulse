package com.umutk.pulse.extras.maps

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/** The horn: two notes a little apart, "düt düt", made here (no sound file). */
internal object StreetHorn {
    private const val RATE = 22050
    private var track: AudioTrack? = null
    private val sound by lazy {
        val n = RATE * 62 / 100
        ShortArray(n) { i ->
            val t = i.toDouble() / RATE
            // two blasts with a breath between them
            val on = if (t < .22) t else if (t in .30..0.62) t - .30 else -1.0
            if (on < 0) 0 else {
                val edge = min(1.0, min(on, (if (t < .22) .22 - t else .62 - t)) * 60)
                val w = sin(2 * PI * 370 * t) + sin(2 * PI * 466 * t)
                ((w * .6 + sign(w) * .25) * edge * 7000).toInt().toShort()
            }
        }
    }

    fun play() {
        runCatching {
            val t = track ?: AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(sound.size * 2).build()
                .also { it.write(sound, 0, sound.size); track = it }
            t.stop(); t.reloadStaticData(); t.play()
        }
    }

    fun release() { runCatching { track?.release() }; track = null }
}
