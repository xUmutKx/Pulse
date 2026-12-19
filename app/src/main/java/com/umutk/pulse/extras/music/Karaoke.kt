package com.umutk.pulse.extras.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Sing mode in Pulse's own player, as Apple Music's Sing (and the Sing for Android module) does it, on the sound while it plays:
 * a two-way slider, 0–50 % turns the voice down for singing along, 50–100 % turns the music down so the voice stays (a cappella).
 * The voice is taken from the middle of the stereo picture in the voice's band (about 140 Hz – 7 kHz): the bass, the cymbals and
 * everything panned to the sides stay. Mono songs have no sides to keep, so there it only lowers the voice band. The key moves in
 * semitones (−6 … +6) through the player's pitch, the tempo stays.
 */
object Karaoke {
    var on by mutableStateOf(false); private set
    /** 0 = no voice, .5 = as recorded, 1 = voice only. */
    var mix by mutableFloatStateOf(.15f); private set
    var semis by mutableIntStateOf(0); private set
    @Volatile private var version = 0

    fun load(c: android.content.Context) {
        val p = c.getSharedPreferences("karaoke", 0)
        mix = p.getFloat("mix", .15f); mixA = mix; semis = p.getInt("semis", 0)
    }
    private fun save(c: android.content.Context) = c.getSharedPreferences("karaoke", 0).edit().putFloat("mix", mix).putInt("semis", semis).apply()

    // plain copies for the audio thread: reading Compose state there on every buffer cost time on the sound's own thread
    @Volatile private var onA = false
    @Volatile private var mixA = .15f

    fun setOn(c: android.content.Context, v: Boolean) { on = v; onA = v; applyPitch(c); version++ }
    fun setMix(c: android.content.Context, v: Float) { mix = v.coerceIn(0f, 1f); mixA = mix; save(c); version++ }
    fun setSemis(c: android.content.Context, v: Int) { semis = v.coerceIn(-6, 6); save(c); applyPitch(c) }

    private fun applyPitch(c: android.content.Context) {
        val p = MusicPlayerEngine.get(c).player
        val cur = p.playbackParameters
        p.playbackParameters = androidx.media3.common.PlaybackParameters(cur.speed, if (on) 2f.pow(semis / 12f) else 1f)
    }

    val processor = Proc()

    class Proc : BaseAudioProcessor() {
        private var ch = 2
        private var rate = 44100
        // two biquads on the middle: a low-pass (the bass stays) and a high-pass (the air stays); the voice is what lies between
        private val lp = DoubleArray(5); private val hp = DoubleArray(5)
        private val lpS = DoubleArray(4); private val hpS = DoubleArray(4)
        // the same split on the sides: a voice panned to one side (or its stereo echo) lives there too and was left behind, loud in one channel only
        private val lpT = DoubleArray(4); private val hpT = DoubleArray(4)
        private var seen = -1
        // the voice level follows the slider smoothly, so a drag never clicks
        private var gV = 1.0; private var gM = 1.0

        @Throws(UnhandledAudioFormatException::class)
        override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
            if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) throw UnhandledAudioFormatException(inputAudioFormat)
            ch = inputAudioFormat.channelCount; rate = inputAudioFormat.sampleRate; seen = -1
            return inputAudioFormat
        }

        private fun biquad(k: DoubleArray, f: Double, high: Boolean) {
            val w = 2 * PI * f / rate; val al = sin(w) / (2 * 0.7071); val cw = cos(w); val a0 = 1 + al
            if (high) { k[0] = (1 + cw) / 2 / a0; k[1] = -(1 + cw) / a0; k[2] = (1 + cw) / 2 / a0 }
            else { k[0] = (1 - cw) / 2 / a0; k[1] = (1 - cw) / a0; k[2] = (1 - cw) / 2 / a0 }
            k[3] = -2 * cw / a0; k[4] = (1 - al) / a0
        }
        private fun run(k: DoubleArray, s: DoubleArray, x: Double): Double {
            val y = k[0] * x + k[1] * s[0] + k[2] * s[1] - k[3] * s[2] - k[4] * s[3]
            s[1] = s[0]; s[0] = x; s[3] = s[2]; s[2] = y; return y
        }

        override fun queueInput(inputBuffer: ByteBuffer) {
            val size = inputBuffer.remaining()
            if (size == 0) return
            val out = replaceOutputBuffer(size)
            val saved = inputBuffer.order()
            inputBuffer.order(ByteOrder.nativeOrder())
            if (!onA || ch < 1) { out.put(inputBuffer); inputBuffer.order(saved); out.flip(); return }
            if (seen != version) { biquad(lp, 140.0, false); biquad(hp, 7000.0, true); seen = version }
            val m = mixA.toDouble()
            // voice gain and music gain from the two-way slider
            // the end of the slider is a full stop: no voice at all
            val tV = if (m < .04) 0.0 else if (m <= .5) (m * 2).pow(1.5) else 1.0
            val tM = if (m >= .5) ((1 - m) * 2).pow(1.5) else 1.0
            val float = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
            val step = if (float) 4 else 2
            val frame = step * ch
            while (inputBuffer.remaining() >= frame) {
                gV += (tV - gV) * .002; gM += (tM - gM) * .002
                if (ch >= 2) {
                    val l = if (float) inputBuffer.getFloat().toDouble() else inputBuffer.getShort() / 32768.0
                    val r = if (float) inputBuffer.getFloat().toDouble() else inputBuffer.getShort() / 32768.0
                    val mid = (l + r) * .5; val side = (l - r) * .5
                    val low = run(lp, lpS, mid); val high = run(hp, hpS, mid)
                    val voice = mid - low - high
                    val mid2 = (low + high) * gM + voice * gV
                    // the sides lose their voice band too, as far as the voice is turned down; the bass and the air at the sides stay
                    val sLow = run(lp, lpT, side); val sHigh = run(hp, hpT, side)
                    val side2 = (sLow + sHigh) * gM + (side - sLow - sHigh) * gM * gV
                    put(out, mid2 + side2, float); put(out, mid2 - side2, float)
                    // channels past the first two pass as they are (read and written one by one: an array made for every sample, even an empty one
                    // for stereo, was 44 100 allocations a second and the garbage collector made the sound stutter)
                    var k = 2
                    while (k < ch) { put(out, (if (float) inputBuffer.getFloat().toDouble() else inputBuffer.getShort() / 32768.0) * gM, float); k++ }
                } else {
                    val x = if (float) inputBuffer.getFloat().toDouble() else inputBuffer.getShort() / 32768.0
                    val low = run(lp, lpS, x); val high = run(hp, hpS, x)
                    put(out, (low + high) * gM + (x - low - high) * gV, float)
                }
            }
            while (inputBuffer.hasRemaining()) out.put(inputBuffer.get())
            inputBuffer.order(saved)
            out.flip()
        }

        private fun put(out: ByteBuffer, v: Double, float: Boolean) {
            val c = v.coerceIn(-1.0, 1.0)
            if (float) out.putFloat(c.toFloat()) else out.putShort((c * 32767).toInt().toShort())
        }

        override fun onReset() { lpS.fill(0.0); hpS.fill(0.0); lpT.fill(0.0); hpT.fill(0.0); gV = 1.0; gM = 1.0 }
    }
}

/** The karaoke strip under the lyrics: the microphone turns Sing on, the slider sets voice ↔ music, the key moves in semitones. */
@Composable
fun KaraokeBar(ink: Color, accent: Color, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { Karaoke.load(ctx) }
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(18.dp)).background(ink.copy(alpha = .08f)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(if (Karaoke.on) accent else Color.Transparent).clickable { Karaoke.setOn(ctx, !Karaoke.on) }, contentAlignment = Alignment.Center) {
            PIcon("voice", if (Karaoke.on) Color.White else ink, 20.dp)
        }
        if (Karaoke.on) {
            PIcon("person", ink.copy(alpha = .7f), 16.dp, Modifier.padding(start = 6.dp))
            Slider(Karaoke.mix, { Karaoke.setMix(ctx, it) }, Modifier.weight(1f).padding(horizontal = 4.dp),
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = ink.copy(alpha = .25f)))
            PIcon("music", ink.copy(alpha = .7f), 16.dp)
            Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(28.dp).clip(CircleShape).clickable { Karaoke.setSemis(ctx, Karaoke.semis - 1) }, contentAlignment = Alignment.Center) { Text("♭", color = ink, fontSize = 16.sp) }
                Text((if (Karaoke.semis > 0) "+" else "") + Karaoke.semis, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Box(Modifier.size(28.dp).clip(CircleShape).clickable { Karaoke.setSemis(ctx, Karaoke.semis + 1) }, contentAlignment = Alignment.Center) { Text("♯", color = ink, fontSize = 16.sp) }
            }
        } else Text(tr("Sing", "Karaoke"), color = ink, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp).weight(1f))
    }
}
