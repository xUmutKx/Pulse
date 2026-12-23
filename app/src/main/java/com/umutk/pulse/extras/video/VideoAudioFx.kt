package com.umutk.pulse.extras.video

import android.content.Context
import android.media.audiofx.DynamicsProcessing
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.umutk.pulse.tr
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The largest audio delay or advance, in milliseconds. */
internal const val AUDIO_DELAY_MAX = 5000

/**
 * Moves the sound against the picture. The player's clock counts the audio frames it has played, so silence put in front of the sound makes it
 * come later than the picture, and frames thrown away at the front make it come earlier. Both happen after every flush (a seek), which is why the
 * player seeks a little after the value was changed. Sound sent to a TV as is (passthrough) does not go through here.
 */
internal class DelayProcessor : BaseAudioProcessor() {
    /** positive: the sound comes later; negative: earlier */
    @Volatile var delayMs: Int = 0
    private var silenceLeft = 0
    private var dropLeft = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }

    override fun onFlush() {
        val d = delayMs.coerceIn(-AUDIO_DELAY_MAX, AUDIO_DELAY_MAX)
        val rate = inputAudioFormat.sampleRate
        val frame = inputAudioFormat.bytesPerFrame
        val bytes = if (rate > 0 && frame > 0) (rate.toLong() * kotlin.math.abs(d) / 1000L).toInt() * frame else 0
        silenceLeft = if (d > 0) bytes else 0
        dropLeft = if (d < 0) bytes else 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (dropLeft > 0) {
            val n = minOf(dropLeft, inputBuffer.remaining())
            inputBuffer.position(inputBuffer.position() + n)
            dropLeft -= n
        }
        val size = silenceLeft + inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size).order(ByteOrder.nativeOrder())
        if (silenceLeft > 0) {
            val zeros = ByteArray(minOf(silenceLeft, 8192))
            var left = silenceLeft
            while (left > 0) { val n = minOf(left, zeros.size); out.put(zeros, 0, n); left -= n }
            silenceLeft = 0
        }
        out.put(inputBuffer)
        out.flip()
    }

    override fun onReset() { silenceLeft = 0; dropLeft = 0 }
}

/** The player's renderers with [delay] in the audio path. */
internal class ProRenderers(ctx: Context, private val delay: DelayProcessor) : DefaultRenderersFactory(ctx) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
        DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf<AudioProcessor>(delay))
            .build()
}

internal fun nightSupported() = android.os.Build.VERSION.SDK_INT >= 28
internal fun nightNames() = listOf(tr("Off", "Kapalı"), tr("Light", "Hafif"), tr("Strong", "Güçlü"))
internal fun delayText(ms: Int) = if (ms == 0) "0 ms" else "%+d ms".format(ms)

/**
 * Night mode on the video's audio session: loud effects are pressed down, the speech band is kept and raised a little, and a limiter stops
 * the peaks. [level] 1 light, 2 strong. Null when off, below Android 9 or when the phone refuses the effect.
 */
internal fun nightEffect(session: Int, level: Int): AutoCloseable? {
    if (android.os.Build.VERSION.SDK_INT < 28 || level <= 0 || session == 0) return null
    return runCatching { buildNight(session, level >= 2) }.getOrNull()
}

@androidx.annotation.RequiresApi(28)
private fun buildNight(session: Int, strong: Boolean): AutoCloseable {
    // bands by their upper edge: deep effects (rumble, explosions), speech, everything sharp above it
    fun band(cutoff: Float, ratio: Float, threshold: Float, attack: Float, release: Float, post: Float) =
        DynamicsProcessing.MbcBand(true, cutoff, attack, release, ratio, threshold, 8f, -90f, 1f, 0f, post)
    val bands = listOf(
        band(200f, if (strong) 8f else 4f, if (strong) -40f else -32f, 5f, 200f, if (strong) -3f else -1f),
        band(5000f, if (strong) 3f else 2f, if (strong) -30f else -24f, 10f, 150f, if (strong) 8f else 5f),
        band(20000f, if (strong) 6f else 3f, if (strong) -36f else -28f, 5f, 150f, if (strong) 2f else 1f),
    )
    val channels = 2
    val builder = DynamicsProcessing.Config.Builder(DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, channels, false, 0, true, bands.size, false, 0, true)
    val mbc = DynamicsProcessing.Mbc(true, true, bands.size)
    bands.forEachIndexed { i, b -> mbc.setBand(i, b) }
    builder.setMbcAllChannelsTo(mbc)
    builder.setLimiterAllChannelsTo(DynamicsProcessing.Limiter(true, true, 0, 1f, 60f, 10f, -3f, 0f))
    val fx = DynamicsProcessing(0, session, builder.build())
    fx.setEnabled(true)
    return AutoCloseable { runCatching { fx.release() } }
}
