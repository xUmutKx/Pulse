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

/** The file open in the Studio, kept for the whole process (a turn of the phone, a trip to another screen). */
object StudioFile {
    var uri by mutableStateOf<Uri?>(null)
    var name by mutableStateOf("")
    var kind by mutableStateOf("")   // "image", "video", "audio"
    /** A new blank canvas: width, height, background ARGB. */
    var blank by mutableStateOf<IntArray?>(null)
    val isOpen get() = uri != null || blank != null
    fun close() { uri = null; blank = null }
    fun newBlank(w: Int, h: Int, bg: Int) { uri = null; blank = intArrayOf(w, h, bg); kind = "image"; name = "" }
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

/** Opens [u] in the Studio and brings the Studio up (from the gallery, the video player or the music player). */
fun studioLaunch(c: Context, u: Uri) {
    studioOpen(c, u)
    runCatching { c.startActivity(android.content.Intent(c, com.umutk.pulse.MainActivity::class.java).putExtra("start", "studio").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)) }
}

/** Opens [u] in the Studio (from a share, the Files app or a viewer). */
fun studioOpen(c: Context, u: Uri) {
    StudioFile.blank = null; StudioFile.uri = u; StudioFile.name = nameOf(c, u); StudioFile.kind = kindOf(c, u, StudioFile.name)
}

internal class Edit {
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

/**
 * Studio: mini versions of the CraftApps editors built into Pulse, each with its upstream look and layout:
 * PhotoCraft (Photoshop-like), FilmCraft (Premiere-like) and SoundCraft (Pro Tools-like). A photo opens in PhotoCraft,
 * a video in FilmCraft, a sound in SoundCraft; the home page starts a new file or opens one in any of them.
 */
@Composable
fun StudioScreen(back: () -> Unit) {
    val c = LocalContext.current
    LaunchedEffect(Unit) { CraftView.load(c) }
    var want by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { runCatching { c.contentResolver.takePersistableUriPermission(u, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; studioOpen(c, u) }
    }
    fun open(kind: String) { want = kind; pick.launch(when (kind) { "image" -> arrayOf("image/*"); "video" -> arrayOf("video/*"); "audio" -> arrayOf("audio/*"); else -> arrayOf("image/*", "video/*", "audio/*") }) }
    var rec by remember { mutableStateOf(false) }
    var newPhoto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val u = StudioFile.uri
        when {
            !StudioFile.isOpen -> StudioHome(back, open = { open(it) }, newPhoto = { newPhoto = true }, record = { rec = true })
            StudioFile.kind == "image" -> PhotoCraft(u, StudioFile.blank, onHome = { StudioFile.close() }, onOpen = { open("image") }, onNew = {})
            u != null && StudioFile.kind == "audio" -> SoundCraft(u, onHome = { StudioFile.close() }, onOpen = { open("audio") }, onRecord = { rec = true })
            u != null -> FilmCraft(u, onHome = { StudioFile.close() }, onOpen = { open("video") })
        }
    }
    if (newPhoto) NewCanvasDialog(craftPal(CRAFT_PHOTO), { newPhoto = false }) { w, h, col -> newPhoto = false; StudioFile.newBlank(w, h, col) }
    if (rec) RecordDialog(craftPal(CRAFT_SOUND), { rec = false }) { f -> rec = false; studioOpen(c, Uri.fromFile(f)); StudioFile.name = f.name; StudioFile.kind = "audio" }
}

/** The CraftApps launcher in small: each app with New and Open. */
@Composable
private fun StudioHome(back: () -> Unit, open: (String) -> Unit, newPhoto: () -> Unit, record: () -> Unit) {
    val pal = craftPal(CRAFT_PHOTO)
    val ctx = LocalContext.current
    val apps = listOf(
        listOf("PhotoCraft", "image", "image", 0xFF378EF0L),
        listOf("FilmCraft", "film", "video", 0xFF2F6BDFL),
        listOf("SoundCraft", "music", "audio", 0xFF4084C4L),
    )
    Column(Modifier.fillMaxSize().background(pal.app)) {
        Row(Modifier.fillMaxWidth().height(42.dp).background(pal.bar).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            CrBtn(pal, "x") { back() }
            Text("Studio", color = pal.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            CrBtn(pal, "folder-open") { open("") }
            CrBtn(pal, "moon", on = CraftView.amoled) { CraftView.setAmoled(ctx, !CraftView.amoled) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            apps.forEach { a ->
                val name = a[0] as String; val icon = a[1] as String; val kind = a[2] as String; val col = Color((a[3] as Long).toInt())
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(pal.panel).border(1.dp, pal.border, RoundedCornerShape(6.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(col), contentAlignment = Alignment.Center) { CrIcon(icon, Color.White, 26.dp) }
                    Text(name, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 14.dp))
                    CrBtn(pal, if (kind == "audio") "mic" else "file-plus", size = 42.dp) { when (kind) { "image" -> newPhoto(); "audio" -> record(); else -> open(kind) } }
                    CrBtn(pal, "folder-open", size = 42.dp) { open(kind) }
                }
            }
        }
    }
}

internal fun mmss(ms: Long): String { val t = ms / 1000; return "%d:%02d".format(t / 60, t % 60) }

/** One export with every change made; null when it worked, else the reason. */
@OptIn(UnstableApi::class)
internal suspend fun export(c: Context, u: Uri, out: File, e: Edit, dur: Int, audio: Boolean): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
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
