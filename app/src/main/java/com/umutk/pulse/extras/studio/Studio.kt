package com.umutk.pulse.extras.studio

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.ui.PlayerView
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

/**
 * Studio: one editor for photos, videos and sound, in ArtCraft's look (its design tokens: hairlines, an ink of #F2F1EE, a blue accent #2D81FF),
 * AMOLED black by default. Video and sound are cut, sped up or slowed, re-pitched, turned up or down, rotated, coloured and exported with Media3's
 * Transformer on the phone; a photo opens Pulse's photo editor. The file being worked on stays open when the phone is turned: the landscape layout
 * shows the preview on the left and the tools on the right.
 */
private object Ac {
    var amoled by mutableStateOf(true)
    val bg get() = if (amoled) Color.Black else Color(0xFF121316)
    val sunken get() = if (amoled) Color(0xFF0B0B0C) else Color(0xFF060607)
    val ink = Color(0xFFF2F1EE)
    val muted = Color(0xFFF2F1EE).copy(alpha = .6f)
    val faint = Color(0xFFF2F1EE).copy(alpha = .38f)
    val line = Color(0xFFF2F1EE).copy(alpha = .15f)
    val accent = Color(0xFF2D81FF)
    val accentInk = Color(0xFF74AAFF)
    val good = Color(0xFF3FD6B8)
    val bad = Color(0xFFFF6259)
}

/** The file open in the Studio, kept for the whole process (a turn of the phone, a trip to another screen). */
object StudioFile {
    var uri by mutableStateOf<Uri?>(null)
    var name by mutableStateOf("")
    var kind by mutableStateOf("")   // "image", "video", "audio"
}

private fun kindOf(c: Context, u: Uri, name: String): String {
    val mime = c.contentResolver.getType(u).orEmpty()
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image") || ext in setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif") -> "image"
        mime.startsWith("audio") || ext in setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus") -> "audio"
        else -> "video"
    }
}

private fun nameOf(c: Context, u: Uri): String = runCatching {
    c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "file"

/** Opens [u] in the Studio (from a share, the Files app or a viewer). */
fun studioOpen(c: Context, u: Uri) {
    StudioFile.uri = u; StudioFile.name = nameOf(c, u); StudioFile.kind = kindOf(c, u, StudioFile.name)
}

private class Edit {
    var start by mutableFloatStateOf(0f)
    var end by mutableFloatStateOf(1f)
    var speed by mutableFloatStateOf(1f)
    var pitch by mutableFloatStateOf(1f)
    var volume by mutableFloatStateOf(1f)
    var rotate by mutableIntStateOf(0)
    var bright by mutableFloatStateOf(0f)
    var contrast by mutableFloatStateOf(0f)
    var sat by mutableFloatStateOf(0f)
    var filter by mutableStateOf("none")
    var mute by mutableStateOf(false)
    var audioOnly by mutableStateOf(false)
}

@Composable
fun StudioScreen(back: () -> Unit) {
    val c = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) { runCatching { c.contentResolver.takePersistableUriPermission(u, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; studioOpen(c, u) } }
    val u = StudioFile.uri
    Box(Modifier.fillMaxSize().background(Ac.bg)) {
        if (u == null) StudioHome(back) { pick.launch(arrayOf("image/*", "video/*", "audio/*")) }
        else if (StudioFile.kind == "image") PhotoStudio(u, onClose = { StudioFile.uri = null }, onPick = { pick.launch(arrayOf("image/*", "video/*", "audio/*")) }) else MediaEditor(u, onClose = { StudioFile.uri = null }, onPick = { pick.launch(arrayOf("image/*", "video/*", "audio/*")) })
    }
}

@Composable
private fun StudioHome(back: () -> Unit, open: () -> Unit) {
    val c = LocalContext.current
    // the original ArtCraft apps (PhotoCraft, FilmCraft, SoundCraft, ...): each one is its own app, opened full screen; Pulse downloads, installs and opens it
    LaunchedEffect(Unit) { com.umutk.pulse.ArtCraft.load(c); if (com.umutk.pulse.ArtCraft.items.isEmpty()) com.umutk.pulse.ArtCraft.refresh(c) }
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(life) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) com.umutk.pulse.ArtCraft.tick++ }
        life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) }
    }
    val order = listOf("photocraft", "filmcraft", "soundcraft", "lightcraft", "vectorcraft", "effectcraft", "designcraft", "pdfcraft", "cadcraft")
    val apps = com.umutk.pulse.ArtCraft.items.sortedBy { order.indexOf(it.app.lowercase()).let { i -> if (i < 0) 99 else i } }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { back() }, contentAlignment = Alignment.Center) { PIcon("back", Ac.ink, 22.dp) }
                Spacer(Modifier.width(8.dp))
                Text("Studio", color = Ac.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { com.umutk.pulse.ArtCraft.refresh(c) }, contentAlignment = Alignment.Center) { PIcon("redo", Ac.muted, 20.dp) }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { Ac.amoled = !Ac.amoled }, contentAlignment = Alignment.Center) { PIcon("palette", Ac.muted, 20.dp) }
            }
            Spacer(Modifier.height(18.dp))
            Text("ArtCraft", color = Ac.faint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            if (apps.isEmpty()) Text(com.umutk.pulse.ArtCraft.status.ifBlank { tr("Loading…", "Yükleniyor…") }, color = Ac.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
        items(apps.size) { i ->
            val it = apps[i]
            @Suppress("UNUSED_VARIABLE") val t = com.umutk.pulse.ArtCraft.tick
            val st = remember(it, t, com.umutk.pulse.ArtCraft.progress[it.app]) { com.umutk.pulse.ArtCraft.stateOf(c, it) }
            val pct = com.umutk.pulse.ArtCraft.progress[it.app]
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Ac.line, RoundedCornerShape(10.dp)).background(Ac.sunken).clickable { com.umutk.pulse.ArtCraft.tap(c, it) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val ic = com.umutk.pulse.ArtCraft.icons[it.app]
                if (ic != null) androidx.compose.foundation.Image(ic, null, Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)))
                else Box(Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(Ac.line), contentAlignment = Alignment.Center) { Text(it.app.take(1), color = Ac.ink, fontSize = 18.sp) }
                Spacer(Modifier.width(14.dp))
                Text(it.app, color = Ac.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                val label = when {
                    pct != null -> "$pct%"
                    st == com.umutk.pulse.ArtCraft.State.INSTALLED -> tr("Open", "Aç")
                    st == com.umutk.pulse.ArtCraft.State.UPDATE -> tr("Update", "Güncelle")
                    st == com.umutk.pulse.ArtCraft.State.INSTALL -> tr("Install", "Kur")
                    else -> tr("Get", "İndir")
                }
                Text(label, color = if (st == com.umutk.pulse.ArtCraft.State.INSTALLED) Color.White else Ac.accentInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (st == com.umutk.pulse.ArtCraft.State.INSTALLED) Ac.accent else Color.Transparent).border(1.dp, Ac.accent, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            Text(tr("Quick edit", "Hızlı düzenle"), color = Ac.faint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
            listOf(Triple("image", tr("Photo", "Fotoğraf"), "image"), Triple("video", tr("Video", "Video"), "video"), Triple("music", tr("Sound", "Ses"), "audio")).forEach { (ic, name, _) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Ac.line, RoundedCornerShape(10.dp)).background(Ac.sunken).clickable { open() }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PIcon(ic, Ac.accentInk, 26.dp); Spacer(Modifier.width(14.dp))
                    Text(name, color = Ac.ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    PIcon("add", Ac.faint, 20.dp)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MediaEditor(u: Uri, onClose: () -> Unit, onPick: () -> Unit) {
    val c = LocalContext.current
    val e = remember(u) { Edit() }
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val audio = StudioFile.kind == "audio"
    val player = remember(u) { ExoPlayer.Builder(c).build().apply { setMediaItem(MediaItem.fromUri(u)); prepare(); repeatMode = Player.REPEAT_MODE_ONE } }
    DisposableEffect(player) { onDispose { player.release() } }
    var dur by remember(u) { mutableIntStateOf(0) }
    LaunchedEffect(player) { while (true) { if (player.duration > 0) dur = player.duration.toInt(); kotlinx.coroutines.delay(300)
        // the preview plays only the kept part
        if (dur > 0 && (player.currentPosition > e.end * dur || player.currentPosition < e.start * dur - 200)) player.seekTo((e.start * dur).toLong()) } }
    LaunchedEffect(e.speed, e.pitch, e.volume) { player.playbackParameters = androidx.media3.common.PlaybackParameters(e.speed, e.pitch); player.volume = e.volume.coerceIn(0f, 1f) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val preview: @Composable (Modifier) -> Unit = { m ->
        Box(m.clip(RoundedCornerShape(10.dp)).background(Ac.sunken).border(1.dp, Ac.line, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            if (audio) {
                // SoundCraft-like: the waveform, the kept part bright and the rest dimmed, the playhead in the accent
                val peaks by androidx.compose.runtime.produceState<FloatArray?>(null, u) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val path = if (u.scheme == "file") u.path else runCatching { com.umutk.pulse.extras.mediatools.cacheCopy(c, u, StudioFile.name).path }.getOrNull()
                        path?.let { com.umutk.pulse.extras.music.TrackWave.peaks(c, it) }
                    }
                }
                var head by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(player) { while (true) { if (dur > 0) head = player.currentPosition.toFloat() / dur; kotlinx.coroutines.delay(60) } }
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(12.dp)) {
                    val p = peaks
                    if (p == null) { drawLine(Ac.line, androidx.compose.ui.geometry.Offset(0f, size.height / 2), androidx.compose.ui.geometry.Offset(size.width, size.height / 2), 2f); return@Canvas }
                    val bw = size.width / p.size
                    p.forEachIndexed { i, v ->
                        val x = i * bw; val f = i.toFloat() / p.size
                        val hh = v * size.height * .9f
                        drawRect(if (f in e.start..e.end) Ac.ink else Ac.faint, androidx.compose.ui.geometry.Offset(x, (size.height - hh) / 2), androidx.compose.ui.geometry.Size(maxOf(1f, bw * .7f), hh))
                    }
                    drawLine(Ac.accent, androidx.compose.ui.geometry.Offset(head * size.width, 0f), androidx.compose.ui.geometry.Offset(head * size.width, size.height), 3f)
                }
            }
            else AndroidView({ x -> PlayerView(x).apply { useController = false; this.player = player; setShutterBackgroundColor(android.graphics.Color.BLACK) } },
                Modifier.fillMaxSize().clickable { if (player.isPlaying) player.pause() else player.play() }, update = { it.rotation = e.rotate.toFloat() })
        }
    }
    val tools: @Composable (Modifier) -> Unit = { m ->
        Column(m.verticalScroll(rememberScrollState())) {
            Section(tr("Cut", "Kes")) {
                RangeSlider(e.start..e.end, { r -> e.start = r.start; e.end = r.endInclusive; player.seekTo((e.start * dur).toLong()) }, colors = sliderColors())
                Text("${mmss((e.start * dur).toLong())} – ${mmss((e.end * dur).toLong())}", color = Ac.muted, fontSize = 12.sp)
            }
            Section(tr("Speed", "Hız") + "  ${"%.2f".format(e.speed)}×") { Slider(e.speed, { e.speed = (it * 20).toInt() / 20f }, valueRange = .25f..3f, colors = sliderColors()) }
            Section(tr("Pitch", "Perde") + "  ${"%.2f".format(e.pitch)}") { Slider(e.pitch, { e.pitch = (it * 20).toInt() / 20f }, valueRange = .5f..2f, colors = sliderColors()) }
            Section(tr("Volume", "Ses düzeyi") + "  ${(e.volume * 100).toInt()}%") { Slider(e.volume, { e.volume = it }, valueRange = 0f..3f, colors = sliderColors()) }
            if (!audio) {
                Section(tr("Picture", "Görüntü")) {
                    Text(tr("Brightness", "Parlaklık"), color = Ac.muted, fontSize = 12.sp); Slider(e.bright, { e.bright = it }, valueRange = -.6f..6f / 10f, colors = sliderColors())
                    Text(tr("Contrast", "Kontrast"), color = Ac.muted, fontSize = 12.sp); Slider(e.contrast, { e.contrast = it }, valueRange = -.6f..6f / 10f, colors = sliderColors())
                    Text(tr("Saturation", "Doygunluk"), color = Ac.muted, fontSize = 12.sp); Slider(e.sat, { e.sat = it }, valueRange = -100f..100f, colors = sliderColors())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("none" to tr("Original", "Orijinal"), "gray" to tr("Grey", "Gri"), "invert" to tr("Invert", "Ters")).forEach { (k, n) -> Chip(n, e.filter == k) { e.filter = k } }
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconChip("rotate") { e.rotate = (e.rotate + 90) % 360 }
                        Chip(tr("No sound", "Sessiz"), e.mute) { e.mute = !e.mute; if (e.mute) e.audioOnly = false }
                        Chip(tr("Sound only", "Yalnız ses"), e.audioOnly) { e.audioOnly = !e.audioOnly; if (e.audioOnly) e.mute = false }
                    }
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = if (msg.startsWith("✓")) Ac.good else Ac.bad, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", Ac.ink, 22.dp) }
            Text(StudioFile.name, color = Ac.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { onPick() }, contentAlignment = Alignment.Center) { PIcon("folder", Ac.muted, 20.dp) }
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { if (player.isPlaying) player.pause() else player.play() }, contentAlignment = Alignment.Center) { PIcon(if (player.isPlaying) "pause" else "play", Ac.ink, 22.dp) }
            Box(Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).background(if (busy) Ac.line else Ac.accent).clickable(enabled = !busy) {
                busy = true; msg = ""; player.pause()
                scope.launch {
                    val ext = if (audio || e.audioOnly) "m4a" else "mp4"
                    val out = File(c.cacheDir, "studio_" + System.currentTimeMillis() + "." + ext)
                    val err = export(c, u, out, e, dur, audio)
                    msg = if (err == null) {
                        val name = StudioFile.name.substringBeforeLast('.') + "_edit." + ext
                        val r = runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, name, if (ext == "mp4") "video/mp4" else "audio/mp4", out) }.getOrNull()
                        "✓ " + (r ?: name)
                    } else err
                    busy = false
                }
            }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text(if (busy) "…" else tr("Export", "Dışa aktar"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
        if (land) Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            preview(Modifier.weight(1.4f).fillMaxHeight())
            tools(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
            preview(Modifier.fillMaxWidth().then(if (audio) Modifier.height(160.dp) else Modifier.aspectRatio(16f / 10f)))
            tools(Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp))
        }
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(thumbColor = Ac.accent, activeTrackColor = Ac.accent, inactiveTrackColor = Ac.line)

@Composable
private fun Section(title: String, body: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Ac.line, RoundedCornerShape(10.dp)).background(Ac.sunken).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(title, color = Ac.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        body()
    }
}

@Composable
private fun Chip(text: String, on: Boolean, click: () -> Unit) {
    Text(text, color = if (on) Color.White else Ac.ink, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) Ac.accent else Color.Transparent)
        .border(1.dp, if (on) Ac.accent else Ac.line, RoundedCornerShape(8.dp)).clickable { click() }.padding(horizontal = 12.dp, vertical = 7.dp))
}

@Composable
private fun IconChip(icon: String, click: () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Ac.line, RoundedCornerShape(8.dp)).clickable { click() }, contentAlignment = Alignment.Center) { PIcon(icon, Ac.ink, 18.dp) }
}

private fun mmss(ms: Long): String { val t = ms / 1000; return "%d:%02d".format(t / 60, t % 60) }

/** One export with every change made; null when it worked, else the reason. */
@OptIn(UnstableApi::class)
private suspend fun export(c: Context, u: Uri, out: File, e: Edit, dur: Int, audio: Boolean): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
    suspendCancellableCoroutine { k ->
        val clip = MediaItem.ClippingConfiguration.Builder().apply {
            if (dur > 0) { setStartPositionMs((e.start * dur).toLong()); if (e.end < 1f) setEndPositionMs((e.end * dur).toLong()) }
        }.build()
        val item = MediaItem.Builder().setUri(u).setClippingConfiguration(clip).build()
        val aps = buildList<androidx.media3.common.audio.AudioProcessor> {
            if (e.speed != 1f || e.pitch != 1f) add(SonicAudioProcessor().apply { setSpeed(e.speed); setPitch(e.pitch) })
            if (e.volume != 1f) add(ChannelMixingAudioProcessor().apply {
                putChannelMixingMatrix(ChannelMixingMatrix.create(1, 1).scaleBy(e.volume))
                putChannelMixingMatrix(ChannelMixingMatrix.create(2, 2).scaleBy(e.volume))
            })
        }
        val vfx = if (audio || e.audioOnly) emptyList() else buildList<androidx.media3.common.Effect> {
            if (e.speed != 1f) add(SpeedChangeEffect(e.speed))
            if (e.rotate != 0) add(ScaleAndRotateTransformation.Builder().setRotationDegrees(-e.rotate.toFloat()).build())
            if (e.bright != 0f) add(Brightness(e.bright))
            if (e.contrast != 0f) add(Contrast(e.contrast))
            if (e.sat != 0f) add(HslAdjustment.Builder().adjustSaturation(e.sat).build())
            when (e.filter) { "gray" -> add(RgbFilter.createGrayscaleFilter()); "invert" -> add(RgbFilter.createInvertedFilter()) }
        }
        val edited = EditedMediaItem.Builder(item).setEffects(Effects(aps, vfx)).setRemoveAudio(e.mute && !audio).setRemoveVideo(audio || e.audioOnly).build()
        val t = Transformer.Builder(c).setAudioMimeType(MimeTypes.AUDIO_AAC).apply { if (!audio && !e.audioOnly) setVideoMimeType(MimeTypes.VIDEO_H264) }
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (k.isActive) k.resume(null) }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (k.isActive) k.resume(exportException.message ?: "export failed") }
            }).build()
        runCatching { t.start(edited, out.path) }.onFailure { if (k.isActive) k.resume(it.message ?: "export failed") }
        k.invokeOnCancellation { runCatching { t.cancel() } }
    }
}


/** Photos: PhotoCraft's Filter Gallery effects in a strip under the picture, Save, and the full photo editor (crop, draw, adjust) one tap away. */
@Composable
private fun PhotoStudio(u: Uri, onClose: () -> Unit, onPick: () -> Unit) {
    val c = LocalContext.current
    val land = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    var full by remember(u) { mutableStateOf(false) }
    if (full) {
        val file = remember(u) { if (u.scheme == "file") File(u.path.orEmpty()) else null }
        com.umutk.pulse.ImageEditor(com.umutk.pulse.ImgSrc(u, file, StudioFile.name), onClose = { full = false }) { f, _ -> android.widget.Toast.makeText(c, f.name, android.widget.Toast.LENGTH_SHORT).show() }
        return
    }
    val src by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, u) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { c.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 1 }) } }.getOrNull()?.let { b ->
            val k = minOf(1f, 2400f / maxOf(b.width, b.height)); if (k < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true) else b } }
    }
    var fx by remember(u) { mutableStateOf("none") }
    var shown by remember(u) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var working by remember { mutableStateOf(false) }
    LaunchedEffect(src, fx) {
        val b = src ?: return@LaunchedEffect
        if (fx == "none") { shown = b; return@LaunchedEffect }
        working = true
        shown = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { PhotoCraftFx.apply(b, fx) }
        working = false
    }
    val thumbs by androidx.compose.runtime.produceState<Map<String, android.graphics.Bitmap>>(emptyMap(), src) {
        val b = src ?: return@produceState
        val small = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { val k = 160f / maxOf(b.width, b.height); android.graphics.Bitmap.createScaledBitmap(b, maxOf(1, (b.width * k).toInt()), maxOf(1, (b.height * k).toInt()), true) }
        val m = linkedMapOf("none" to small)
        value = m.toMap()
        PhotoCraftFx.ALL.forEach { f -> m[f.key] = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { PhotoCraftFx.apply(small, f.key, 160) }; value = m.toMap() }
    }
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf("") }

    val picture: @Composable (Modifier) -> Unit = { m ->
        Box(m.clip(RoundedCornerShape(10.dp)).background(Ac.sunken).border(1.dp, Ac.line, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            shown?.let { androidx.compose.foundation.Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit) }
            if (working || src == null) androidx.compose.material3.CircularProgressIndicator(color = Ac.accent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        }
    }
    val strip: @Composable (Modifier, Boolean) -> Unit = { m, vertical ->
        val items = listOf(Triple("none", tr("Original", "Orijinal"), "")) + PhotoCraftFx.ALL.map { Triple(it.key, tr(it.en, it.tr), "") }
        val cell: @Composable (Triple<String, String, String>) -> Unit = { (k, n, _) ->
            Column(Modifier.width(84.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, if (fx == k) Ac.accent else Ac.line, RoundedCornerShape(8.dp)).clickable { fx = k }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(74.dp).clip(RoundedCornerShape(6.dp)).background(Ac.sunken), contentAlignment = Alignment.Center) {
                    thumbs[k]?.let { androidx.compose.foundation.Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                }
                Text(n, color = if (fx == k) Ac.accentInk else Ac.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            }
        }
        if (vertical) Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) { items.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { cell(it) } } } }
        else Row(m.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items.forEach { cell(it) } }
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", Ac.ink, 22.dp) }
            Text(StudioFile.name, color = Ac.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { onPick() }, contentAlignment = Alignment.Center) { PIcon("folder", Ac.muted, 20.dp) }
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { full = true }, contentAlignment = Alignment.Center) { PIcon("edit", Ac.ink, 20.dp) }
            Box(Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).background(Ac.accent).clickable {
                val b = shown ?: return@clickable
                scope.launch {
                    val out = File(c.cacheDir, "studio_" + System.currentTimeMillis() + ".jpg")
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { out.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, it) } }
                    val name = StudioFile.name.substringBeforeLast('.') + "_" + fx + ".jpg"
                    msg = runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, name, "image/jpeg", out) }.getOrNull() ?: name
                    android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show()
                }
            }.padding(horizontal = 14.dp, vertical = 9.dp)) { Text(tr("Save", "Kaydet"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
        if (land) Row(Modifier.fillMaxSize().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            picture(Modifier.weight(1.6f).fillMaxHeight()); strip(Modifier.weight(1f).fillMaxHeight(), true)
        } else Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
            picture(Modifier.fillMaxWidth().weight(1f)); strip(Modifier.fillMaxWidth().padding(top = 10.dp), false)
        }
    }
}
