package com.umutk.pulse.extras.studio

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbMatrix
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One clip of FilmCraft's sequence (OpenCut-like editing): a video (its kept part, [inMs] to [outMs] of the source) or a
 * photo shown for [outMs] milliseconds; fades in from and out to black (sound too) over [fadeIn] / [fadeOut] ms.
 */
internal class FClip(val uri: Uri, val image: Boolean, val srcMs: Long, val name: String, val w: Int, val h: Int, val thumb: ImageBitmap?, val pic: ImageBitmap?) {
    var inMs by mutableLongStateOf(0L)
    var outMs by mutableLongStateOf(srcMs)
    var fadeIn by mutableLongStateOf(0L)
    var fadeOut by mutableLongStateOf(0L)
    val len get() = max(100L, outMs - inMs)
    fun copy(): FClip = FClip(uri, image, srcMs, name, w, h, thumb, pic).also { it.inMs = inMs; it.outMs = outMs; it.fadeIn = fadeIn; it.fadeOut = fadeOut }
    /** 0..1: how much of the picture shows at [local] ms into the clip (the fades). */
    fun alphaAt(local: Long): Float {
        var a = 1f
        if (fadeIn > 0) a = min(a, local.toFloat() / fadeIn)
        if (fadeOut > 0) a = min(a, (len - local).toFloat() / fadeOut)
        return a.coerceIn(0f, 1f)
    }
}

/** FilmCraft's sequence: the clips in order, the selected one, and the playhead in sequence time. */
internal class FilmProject {
    val clips = mutableStateListOf<FClip>()
    var sel by mutableIntStateOf(0)
    var pos by mutableLongStateOf(0L)
    var playing by mutableStateOf(false)
    /** The sequence is in use (more than the one opened file, or a cut, or a fade): the timeline shows the clips. */
    var on by mutableStateOf(false)
    val total get() = clips.sumOf { it.len }
    fun startOf(i: Int): Long { var t = 0L; for (k in 0 until min(i, clips.size)) t += clips[k].len; return t }
    /** The clip under [ms] and the time into it. */
    fun at(ms: Long): Pair<Int, Long> {
        var t = 0L
        clips.forEachIndexed { i, c -> if (ms < t + c.len) return i to (ms - t).coerceAtLeast(0); t += c.len }
        return (clips.size - 1).coerceAtLeast(0) to (clips.lastOrNull()?.len ?: 0L)
    }
    /** Cuts the clip under the playhead in two there. */
    fun split(): Boolean {
        if (clips.isEmpty()) return false
        val (i, local) = at(pos)
        val c = clips[i]
        if (local < 150 || local > c.len - 150) return false
        val b = c.copy()
        b.inMs = c.inMs + local; b.fadeIn = 0
        c.outMs = c.inMs + local; c.fadeOut = 0
        clips.add(i + 1, b); sel = i + 1; on = true
        return true
    }
    fun duplicate(i: Int) { if (i in clips.indices) { clips.add(i + 1, clips[i].copy()); sel = i + 1; on = true } }
    fun remove(i: Int) {
        if (clips.size <= 1 || i !in clips.indices) return
        clips.removeAt(i); sel = sel.coerceIn(0, clips.size - 1); pos = pos.coerceIn(0, total); on = true
    }
    fun move(from: Int, to: Int) {
        if (from == to || from !in clips.indices || to !in clips.indices) return
        val c = clips.removeAt(from); clips.add(to, c); sel = to; on = true
    }
}

/** Reads a video or photo into a clip: its length (photos: 3 s), size, a thumbnail and, for a photo, the picture itself. */
internal suspend fun loadClip(c: Context, u: Uri): FClip? = withContext(Dispatchers.IO) {
    runCatching {
        val mime = c.contentResolver.getType(u).orEmpty()
        val name = runCatching { c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: u.lastPathSegment.orEmpty()
        val image = mime.startsWith("image") || name.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp", "heic", "bmp")
        if (image) {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
            var s = 1; while (max(o.outWidth, o.outHeight) / (s * 2) >= 1280) s *= 2
            val bm = c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return@runCatching null
            val th = android.graphics.Bitmap.createScaledBitmap(bm, 120, max(1, 120 * bm.height / max(1, bm.width)), true)
            FClip(u, true, 3000L, name, o.outWidth, o.outHeight, th.asImageBitmap(), bm.asImageBitmap())
        } else {
            val r = MediaMetadataRetriever(); r.setDataSource(c, u)
            val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
            var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) { val t = w; w = h; h = t }
            val th = r.getFrameAtTime(min(d, 1000L) * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { b -> android.graphics.Bitmap.createScaledBitmap(b, 120, max(1, 120 * b.height / max(1, b.width)), true).asImageBitmap() }
            r.release()
            if (d <= 0) null else FClip(u, false, d, name, w, h, th, null)
        }
    }.getOrNull()
}

/** The picture fades from and to black: RGB scaled by the fade, counted from the clip's first frame. */
@OptIn(UnstableApi::class)
private class FadeMatrix(val inUs: Long, val outUs: Long, val lenUs: Long) : RgbMatrix {
    private var t0 = -1L
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
        if (t0 < 0 || presentationTimeUs < t0) t0 = presentationTimeUs
        val r = presentationTimeUs - t0
        var a = 1f
        if (inUs > 0) a = min(a, r.toFloat() / inUs)
        if (outUs > 0) a = min(a, (lenUs - r).toFloat() / outUs)
        a = a.coerceIn(0f, 1f)
        return floatArrayOf(a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, a, 0f, 0f, 0f, 0f, 1f)
    }
}

/** The sound fades in and out with the picture (16-bit PCM, gain per frame). */
@OptIn(UnstableApi::class)
internal class FadeAudio(val inMs: Long, val outMs: Long, val lenMs: Long) : BaseAudioProcessor() {
    private var frames = 0L
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }
    override fun queueInput(inputBuffer: ByteBuffer) {
        val fmt = inputAudioFormat
        val n = inputBuffer.remaining() / fmt.bytesPerFrame
        val out = replaceOutputBuffer(n * fmt.bytesPerFrame)
        repeat(n) {
            val ms = frames * 1000 / max(1, fmt.sampleRate)
            var g = 1f
            if (inMs > 0) g = min(g, ms.toFloat() / inMs)
            if (outMs > 0) g = min(g, (lenMs - ms).toFloat() / outMs)
            g = g.coerceIn(0f, 1f)
            repeat(fmt.channelCount) { out.putShort((inputBuffer.short * g).roundToInt().coerceIn(-32768, 32767).toShort()) }
            frames++
        }
        out.flip()
    }
    override fun onFlush() { frames = 0 }
    override fun onReset() { frames = 0 }
}

/** The output size: the first clip's, cut to the chosen frame shape, even. */
private fun outSize(p: FilmProject, e: Edit): Pair<Int, Int> {
    val f = p.clips.first()
    var w = f.w.coerceAtLeast(2); var h = f.h.coerceAtLeast(2)
    // keep the long edge at most 1920 (photos can be huge)
    val k = min(1f, 1920f / max(w, h)); w = (w * k).toInt(); h = (h * k).toInt()
    val r = when (e.aspect) { "9:16" -> 9f / 16f; "1:1" -> 1f; "16:9" -> 16f / 9f; "4:5" -> 4f / 5f; else -> null }
    if (r != null) { if (w.toFloat() / h > r) w = (h * r).toInt() else h = (w / r).toInt() }
    return (w / 2 * 2).coerceAtLeast(2) to (h / 2 * 2).coerceAtLeast(2)
}

/** Exports the whole sequence: every clip in order with its cut and fades, the Effects panel's changes on all of them; null when it worked. */
@OptIn(UnstableApi::class)
internal suspend fun exportProject(c: Context, p: FilmProject, e: Edit, out: File): String? = withContext(Dispatchers.Main) {
    if (p.clips.isEmpty()) return@withContext "empty"
    val (w, h) = outSize(p, e)
    val sp = e.speed.coerceAtLeast(.1f)
    val items = p.clips.map { cl ->
        val lenOut = (cl.len / sp).toLong()
        val vfx = videoEffects(e, false) + FadeMatrix(cl.fadeIn * 1000, cl.fadeOut * 1000, lenOut * 1000).takeIf { cl.fadeIn > 0 || cl.fadeOut > 0 }.let { listOfNotNull(it) } +
            Presentation.createForWidthAndHeight(w, h, Presentation.LAYOUT_SCALE_TO_FIT)
        if (cl.image) {
            val mi = MediaItem.Builder().setUri(cl.uri).setImageDurationMs(cl.len).build()
            EditedMediaItem.Builder(mi).setDurationUs(cl.len * 1000).setFrameRate(30).setEffects(Effects(emptyList(), vfx)).build()
        } else {
            val mi = MediaItem.Builder().setUri(cl.uri).setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(cl.inMs).setEndPositionMs(cl.outMs).build()).build()
            val aps = buildList<AudioProcessor> {
                if (e.speed != 1f || e.pitch != 1f) add(SonicAudioProcessor().apply { setSpeed(e.speed); setPitch(e.pitch) })
                if (e.volume != 1f) add(ChannelMixingAudioProcessor().apply {
                    putChannelMixingMatrix(ChannelMixingMatrix.create(1, 1).scaleBy(e.volume))
                    putChannelMixingMatrix(ChannelMixingMatrix.create(2, 2).scaleBy(e.volume))
                })
                if (cl.fadeIn > 0 || cl.fadeOut > 0) add(FadeAudio(cl.fadeIn, cl.fadeOut, lenOut))
            }
            EditedMediaItem.Builder(mi).setEffects(Effects(aps, vfx)).setRemoveAudio(e.mute).build()
        }
    }
    val comp = Composition.Builder(listOf(EditedMediaItemSequence(items))).experimentalSetForceAudioTrack(!e.mute).build()
    suspendCancellableCoroutine<String?> { k ->
        val t = Transformer.Builder(c).setAudioMimeType(MimeTypes.AUDIO_AAC).setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (k.isActive) k.resume(null) }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (k.isActive) k.resume(exportException.message ?: "export failed") }
            }).build()
        runCatching { t.start(comp, out.path) }.onFailure { if (k.isActive) k.resume(it.message ?: "export failed") }
        k.invokeOnCancellation { runCatching { t.cancel() } }
    }
}

private fun secs(ms: Long) = "%.1f s".format(ms / 1000f)

/**
 * The V1 track as clips (OpenCut-like): each clip a tile as long as its time, with its thumbnail and fade ramps; a tap picks it
 * and moves the playhead there, a hold lifts it and a drag moves it in the order; the playhead runs over them.
 */
@Composable
internal fun ClipTrack(pal: CraftPal, p: FilmProject, accent: Color, playhead: Color, seek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val d = LocalDensity.current
    val perSec = 26.dp; val minW = 52.dp
    fun wPx(c: FClip) = with(d) { max(minW.toPx(), c.len / 1000f * perSec.toPx()) }
    var drag by remember { mutableIntStateOf(-1) }
    var dx by remember { mutableFloatStateOf(0f) }
    val scroll = rememberScrollState()
    Box(modifier.fillMaxWidth().horizontalScroll(scroll)) {
        val widths = p.clips.map { wPx(it) }
        val totalW = widths.sum() + with(d) { 60.dp.toPx() }
        Box(Modifier.width(with(d) { totalW.toDp() }).fillMaxHeight()
            .pointerInput(p.clips.size) {
                detectTapGestures { o ->
                    var x = 0f
                    p.clips.forEachIndexed { i, c -> val w = wPx(c); if (o.x < x + w) { p.sel = i; seek(p.startOf(i) + ((o.x - x) / w * c.len).toLong()); return@detectTapGestures }; x += w }
                }
            }
            .pointerInput(p.clips.size) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { o -> var x = 0f; drag = -1; p.clips.forEachIndexed { i, c -> val w = wPx(c); if (drag < 0 && o.x < x + w) drag = i; x += w }; dx = 0f; if (drag >= 0) p.sel = drag },
                    onDragEnd = { drag = -1; dx = 0f }, onDragCancel = { drag = -1; dx = 0f },
                    onDrag = { ch, a ->
                        ch.consume(); if (drag < 0) return@detectDragGesturesAfterLongPress
                        dx += a.x
                        // past half of the neighbour: they swap places
                        if (dx > 0 && drag < p.clips.size - 1) { val nw = wPx(p.clips[drag + 1]); if (dx > nw / 2) { p.move(drag, drag + 1); drag++; dx -= nw } }
                        if (dx < 0 && drag > 0) { val pw = wPx(p.clips[drag - 1]); if (-dx > pw / 2) { p.move(drag, drag - 1); drag--; dx += pw } }
                    },
                )
            }) {
            var x = 0f
            p.clips.forEachIndexed { i, c ->
                val w = widths.getOrElse(i) { wPx(c) }
                val lifted = i == drag
                Box(Modifier.zIndex(if (lifted) 1f else 0f).graphicsLayer { translationX = x + if (lifted) dx else 0f; scaleY = if (lifted) 1.08f else 1f; shadowElevation = if (lifted) 12f else 0f }
                    .width(with(d) { (w - 3f).toDp() }).fillMaxHeight().padding(vertical = 2.dp).clip(RoundedCornerShape(5.dp))
                    .background(if (c.image) Color(0xFF5B3A8C) else Color(0xFF3A3A46))
                    .border(if (i == p.sel) 2.dp else 1.dp, if (i == p.sel) accent else pal.border, RoundedCornerShape(5.dp))) {
                    // the thumbnail repeated along the clip
                    if (c.thumb != null) Row(Modifier.fillMaxSize()) {
                        val n = max(1, (w / with(d) { 48.dp.toPx() }).toInt())
                        repeat(n) { Image(c.thumb, null, Modifier.weight(1f).fillMaxHeight(), contentScale = ContentScale.Crop, alpha = .8f) }
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val fw = size.width
                        fun ramp(fromLeft: Boolean, ms: Long) {
                            if (ms <= 0) return
                            val rw = (ms.toFloat() / c.len * fw).coerceAtMost(fw)
                            val path = Path().apply {
                                if (fromLeft) { moveTo(0f, 0f); lineTo(rw, 0f); lineTo(0f, size.height); close() }
                                else { moveTo(fw, 0f); lineTo(fw - rw, 0f); lineTo(fw, size.height); close() }
                            }
                            drawPath(path, Color.Black.copy(alpha = .55f))
                            drawLine(Color.White, if (fromLeft) Offset(0f, size.height) else Offset(fw - rw, 0f), if (fromLeft) Offset(rw, 0f) else Offset(fw, size.height), 2f)
                        }
                        ramp(true, c.fadeIn); ramp(false, c.fadeOut)
                    }
                    Text(secs(c.len), color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(3.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 3.dp))
                }
                x += w
            }
            // the playhead
            Canvas(Modifier.fillMaxSize()) {
                val (i, local) = p.at(p.pos)
                if (p.clips.isEmpty()) return@Canvas
                val px = widths.take(i).sum() + local.toFloat() / p.clips[i].len * widths.getOrElse(i) { 0f }
                drawLine(playhead, Offset(px, 0f), Offset(px, size.height), 2.5f)
                drawCircle(playhead, 5f * density, Offset(px, 3f * density))
            }
        }
    }
}

/** The Clip panel: cut, copy, delete, move, fades, the photo's time and the kept part of a video; add videos and photos. */
@Composable
internal fun ColumnScope.ClipPanel(pal: CraftPal, p: FilmProject, addVideo: () -> Unit, addPhoto: () -> Unit, seek: (Long) -> Unit, effects: () -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        CrText(pal, tr("Video", "Video"), icon = "video-plus") { addVideo() }
        CrText(pal, tr("Photo", "Foto"), icon = "image-plus") { addPhoto() }
        CrText(pal, tr("Split", "Böl"), icon = "scissors") { p.split() }
        CrText(pal, tr("Effects", "Efektler"), icon = "sparkles") { effects() }
    }
    val c = p.clips.getOrNull(p.sel) ?: return
    CrHeader(pal, "${p.sel + 1} / ${p.clips.size}  ·  " + c.name.take(28))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CrBtn(pal, "chevron-left", enabled = p.sel > 0) { p.move(p.sel, p.sel - 1) }
        CrBtn(pal, "chevron-right", enabled = p.sel < p.clips.size - 1) { p.move(p.sel, p.sel + 1) }
        CrBtn(pal, "copy") { p.duplicate(p.sel) }
        CrBtn(pal, "trash", enabled = p.clips.size > 1) { p.remove(p.sel) }
    }
    val maxFade = min(5000L, c.len / 2).toFloat().coerceAtLeast(100f)
    CrSlider(pal, tr("Fade in", "Açılış (fade in)"), c.fadeIn.toFloat().coerceAtMost(maxFade), 0f..maxFade, { secs(it.toLong()) }) { c.fadeIn = (it / 100).toLong() * 100; p.on = true }
    CrSlider(pal, tr("Fade out", "Kapanış (fade out)"), c.fadeOut.toFloat().coerceAtMost(maxFade), 0f..maxFade, { secs(it.toLong()) }) { c.fadeOut = (it / 100).toLong() * 100; p.on = true }
    if (c.image) {
        CrSlider(pal, tr("Duration", "Süre"), c.outMs.toFloat(), 500f..15000f, { secs(it.toLong()) }) { c.outMs = (it / 100).toLong() * 100; c.inMs = 0; p.on = true }
    } else {
        CrHeader(pal, tr("Kept part", "Tutulan kısım"))
        androidx.compose.material3.RangeSlider(c.inMs.toFloat()..c.outMs.toFloat(), { r ->
            if (r.endInclusive - r.start >= 200f) { c.inMs = r.start.toLong(); c.outMs = r.endInclusive.toLong(); p.on = true }
        }, valueRange = 0f..c.srcMs.toFloat(), modifier = Modifier.height(28.dp),
            onValueChangeFinished = { seek(p.startOf(p.sel)) },
            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = pal.text, activeTrackColor = pal.accent, inactiveTrackColor = pal.field))
        Text("${secs(c.inMs)} – ${secs(c.outMs)}", color = pal.dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}
