package com.umutk.pulse.extras.studio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One clip on SoundCraft's tracks 2–4: a file, a recording or an effect, placed at [offset] ms on the first track's timeline. */
internal class AuxClip(val uri: Uri, val name: String) {
    var offset by mutableLongStateOf(0L)
    var volume by mutableFloatStateOf(1f)
    var mute by mutableStateOf(false)
    var dur by mutableLongStateOf(0L)
}

/** The players of the extra tracks follow the first track: each plays its clip where the playhead crosses it. */
@Composable
internal fun AuxPlayback(clips: List<AuxClip?>, main: ExoPlayer) {
    val c = LocalContext.current
    val players = remember { HashMap<Uri, ExoPlayer>() }
    DisposableEffect(Unit) { onDispose { players.values.forEach { it.release() }; players.clear() } }
    LaunchedEffect(clips.map { it?.uri }) {
        val keep = clips.mapNotNull { it?.uri }.toSet()
        players.keys.filter { it !in keep }.forEach { players.remove(it)?.release() }
        clips.filterNotNull().forEach { cl -> if (cl.uri !in players) players[cl.uri] = ExoPlayer.Builder(c).build().apply { setMediaItem(MediaItem.fromUri(cl.uri)); prepare() } }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val pos = main.currentPosition
            clips.filterNotNull().forEach { cl ->
                val p = players[cl.uri] ?: return@forEach
                if (p.duration > 0) cl.dur = p.duration
                p.volume = if (cl.mute) 0f else cl.volume
                val t = pos - cl.offset
                val inside = t >= 0 && (cl.dur <= 0 || t < cl.dur)
                if (main.isPlaying && inside) {
                    if (!p.isPlaying) { p.seekTo(t); p.play() } else if (abs(p.currentPosition - t) > 180) p.seekTo(t)
                } else if (p.isPlaying) p.pause()
            }
            delay(90)
        }
    }
}

/** One extra track: its header (name, mute, add / remove) and the clip, which is dragged along the timeline. */
@Composable
internal fun AuxTrackRow(
    pal: CraftPal, n: Int, clip: AuxClip?, mainDur: Int, v0: Float, v1: Float, pos: Long, onAdd: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier,
) {
    val c = LocalContext.current
    val colors = listOf(Color(0xFF3CA36B), Color(0xFFC0843A), Color(0xFF9A5BC4))
    val clipC = colors[(n - 2).coerceIn(0, 2)]
    val peaks by produceState<FloatArray?>(null, clip?.uri) {
        val cl = clip ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val path = if (cl.uri.scheme == "file") cl.uri.path else runCatching { com.umutk.pulse.extras.mediatools.cacheCopy(c, cl.uri, cl.name).path }.getOrNull()
            path?.let { com.umutk.pulse.extras.music.TrackWave.peaks(c, it) }
        }
    }
    // the track's fader: a slider in a small window (the volume button, or a long press on the header)
    var volDlg by remember(clip) { mutableStateOf(false) }
    if (volDlg && clip != null) CrDialog(pal, tr("Audio $n", "Ses $n"), { volDlg = false }) {
        CrSlider(pal, tr("Volume", "Ses düzeyi"), clip.volume * 100f, 0f..200f, { "${it.toInt()}%" }) { clip.volume = (it / 5f).roundToInt() * 5f / 100f }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            CrText(pal, "100%", icon = "undo-2") { clip.volume = 1f }
            CrText(pal, if (clip.mute) tr("Unmute", "Sesi aç") else tr("Mute", "Sessiz"), on = clip.mute, icon = "volume") { clip.mute = !clip.mute }
            CrText(pal, "OK", primary = true, icon = "check") { volDlg = false }
        }
    }
    Row(modifier.fillMaxWidth()) {
        Column(Modifier.width(92.dp).fillMaxHeight().background(pal.panel2).border(1.dp, pal.border)
            .pointerInput(clip) { detectTapGestures(onLongPress = { if (clip != null) volDlg = true }) }.padding(6.dp)) {
            Text(tr("Audio $n", "Ses $n"), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (clip != null) {
                    Text("M", color = if (clip.mute) Color.Black else pal.dim, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(2.dp)).background(if (clip.mute) Color(0xFFE89428) else pal.field).clickable { clip.mute = !clip.mute }.padding(horizontal = 6.dp, vertical = 2.dp))
                    CrBtn(pal, "volume", on = clip.volume != 1f, size = 22.dp) { volDlg = true }
                    CrBtn(pal, "x", size = 22.dp) { onRemove() }
                } else CrBtn(pal, "plus", size = 26.dp) { onAdd() }
            }
            if (clip != null) {
                // the fader's level as a thin bar under the buttons
                Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(pal.field)) {
                    Box(Modifier.fillMaxWidth((clip.volume / 2f).coerceIn(0f, 1f)).fillMaxHeight().background(if (clip.mute) pal.faint else clipC))
                }
                Text(clip.name, color = pal.dim, fontSize = 9.sp, maxLines = 1)
            }
        }
        Canvas(Modifier.weight(1f).fillMaxHeight().background(if (CraftView.amoled) Color.Black else Color(0xFF1E1E1F))
            .pointerInput(clip, mainDur, v0, v1) {
                if (clip == null) { detectTapGestures { onAdd() }; return@pointerInput }
                detectDragGestures { ch, d ->
                    ch.consume()
                    if (mainDur > 0) clip.offset = (clip.offset + (d.x / size.width * (v1 - v0) * mainDur).toLong()).coerceIn(-(clip.dur.coerceAtLeast(1L)) + 100, mainDur.toLong())
                }
            }) {
            if (mainDur <= 0) return@Canvas
            fun xOf(ms: Long) = ((ms.toFloat() / mainDur) - v0) / (v1 - v0) * size.width
            drawLine(Color(0xFF3A3A3C), Offset(0f, size.height - 1), Offset(size.width, size.height - 1), 1f)
            val cl = clip
            if (cl != null) {
                val x0 = xOf(cl.offset); val x1 = xOf(cl.offset + cl.dur.coerceAtLeast(1000L))
                val top = 4f; val h = size.height - 8f
                drawRect(clipC.copy(alpha = if (cl.mute) .15f else .35f), Offset(x0, top), Size(max(2f, x1 - x0), h))
                drawRect(clipC, Offset(x0, top), Size(max(2f, x1 - x0), 10f))
                val p = peaks
                if (p != null && p.isNotEmpty()) {
                    val w = x1 - x0; val bw = w / p.size
                    val from = max(0, ((0f - x0) / bw).toInt()); val to = min(p.size, ((size.width - x0) / bw).toInt() + 1)
                    for (i in from until to) { val hh = p[i] * (h - 14) * .9f; drawRect(Color(0xFFE6EEF6), Offset(x0 + i * bw, top + 10 + (h - 10 - hh) / 2), Size(max(1f, bw * .75f), hh)) }
                }
            }
            val px = xOf(pos); drawLine(Color(0xFFE83C32), Offset(px, 0f), Offset(px, size.height), 2f)
        }
    }
}

/**
 * The mix: the first track as it was bounced ([mainOut], its cut, speed and effects already in it), with the clips of the other tracks laid over it at their places
 * (moved and shortened as the first track was), written as AAC in an .m4a. Returns null when it worked, else what went wrong.
 */
internal suspend fun mixDown(c: Context, mainOut: File, clips: List<AuxClip>, startMs: Long, speed: Float, out: File): String? = withContext(Dispatchers.IO) {
    runCatching {
        val rate = 44100
        val base = decodePcm(c, Uri.fromFile(mainOut), rate) ?: error("decode")
        var mix = base.copyOf()
        clips.filter { !it.mute }.forEach { cl ->
            val pcm = decodePcm(c, cl.uri, rate) ?: return@forEach
            // the clip's place on the bounced timeline: the cut start comes off, the first track's speed squeezes the place (the clip itself keeps its speed)
            val at = (((cl.offset - startMs) / speed) * rate / 1000.0).toLong() * 2
            val need = (at + pcm.size).coerceAtLeast(0L)
            if (need > mix.size) mix = mix.copyOf(need.toInt())
            for (i in pcm.indices) {
                val j = at + i
                if (j < 0 || j >= mix.size) continue
                val v = mix[j.toInt()] + (pcm[i] * cl.volume).toInt()
                mix[j.toInt()] = v.coerceIn(-32768, 32767).toShort()
            }
        }
        encodeAac(mix, rate, out)
        null
    }.getOrElse { it.message ?: "mix failed" }
}

/** Any audio the phone can decode, as 16-bit stereo at [rate] (linear resampling). */
private fun decodePcm(c: Context, u: Uri, rate: Int): ShortArray? {
    val ex = MediaExtractor()
    try {
        ex.setDataSource(c, u, null)
        val ti = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return null
        ex.selectTrack(ti)
        val fmt = ex.getTrackFormat(ti)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
        dec.configure(fmt, null, null, 0); dec.start()
        var srcRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val outBuf = java.io.ByteArrayOutputStream()
        val info = MediaCodec.BufferInfo(); var inDone = false
        while (true) {
            if (!inDone) {
                val ii = dec.dequeueInputBuffer(10_000)
                if (ii >= 0) {
                    val b = dec.getInputBuffer(ii)!!
                    val n = ex.readSampleData(b, 0)
                    if (n < 0) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                    else { dec.queueInputBuffer(ii, 0, n, ex.sampleTime, 0); ex.advance() }
                }
            }
            val oi = dec.dequeueOutputBuffer(info, 10_000)
            if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val f = dec.outputFormat; srcRate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
            else if (oi >= 0) {
                val b = dec.getOutputBuffer(oi)!!
                val arr = ByteArray(info.size); b.position(info.offset); b.get(arr); outBuf.write(arr)
                dec.releaseOutputBuffer(oi, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
        dec.stop(); dec.release()
        val bytes = outBuf.toByteArray()
        val frames = bytes.size / 2 / ch
        val bb = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val src = ShortArray(frames * 2)
        for (f in 0 until frames) {
            val l = bb.get(f * ch); val r = if (ch > 1) bb.get(f * ch + 1) else l
            src[f * 2] = l; src[f * 2 + 1] = r
        }
        if (srcRate == rate) return src
        val outFrames = (frames.toLong() * rate / srcRate).toInt()
        val res = ShortArray(outFrames * 2)
        for (f in 0 until outFrames) {
            val pos = f.toDouble() * srcRate / rate; val i = pos.toInt(); val fr = pos - i
            val i2 = min(i + 1, frames - 1)
            for (k in 0..1) res[f * 2 + k] = (src[i * 2 + k] * (1 - fr) + src[i2 * 2 + k] * fr).toInt().toShort()
        }
        return res
    } catch (_: Throwable) { return null } finally { ex.release() }
}

/** 16-bit stereo PCM to AAC in an .m4a. */
private fun encodeAac(pcm: ShortArray, rate: Int, out: File) {
    val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 2).apply {
        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_BIT_RATE, 192_000); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
    }
    val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
    val mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    var track = -1; var started = false
    val info = MediaCodec.BufferInfo()
    var idx = 0; var inDone = false
    val bytes = java.nio.ByteBuffer.allocate(pcm.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply { asShortBuffer().put(pcm) }.array()
    try {
        while (true) {
            if (!inDone) {
                val ii = enc.dequeueInputBuffer(10_000)
                if (ii >= 0) {
                    val b = enc.getInputBuffer(ii)!!
                    val n = min(b.capacity(), bytes.size - idx)
                    val ptsUs = idx.toLong() / 4 * 1_000_000L / rate
                    if (n <= 0) { enc.queueInputBuffer(ii, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                    else { b.clear(); b.put(bytes, idx, n); enc.queueInputBuffer(ii, 0, n, ptsUs, 0); idx += n }
                }
            }
            val oi = enc.dequeueOutputBuffer(info, 10_000)
            if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = mux.addTrack(enc.outputFormat); mux.start(); started = true }
            else if (oi >= 0) {
                val b = enc.getOutputBuffer(oi)!!
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                if (info.size > 0 && started) { b.position(info.offset); b.limit(info.offset + info.size); mux.writeSampleData(track, b, info) }
                enc.releaseOutputBuffer(oi, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            }
        }
    } finally {
        runCatching { enc.stop() }; enc.release()
        runCatching { if (started) mux.stop() }; mux.release()
    }
}
