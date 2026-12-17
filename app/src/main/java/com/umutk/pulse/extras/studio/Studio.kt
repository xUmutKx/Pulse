package com.umutk.pulse.extras.studio

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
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
    /** The file came from another app (the music player's "Edit in Studio", a share): Back from it leaves the Studio at once, to that app. */
    @Volatile var direct = false
    fun close() { uri = null; blank = null }
    /** The frame picked in New project, given to the next video opened in FilmCraft (null: none). */
    var pendingAspect: String? = null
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

/** Pulse's own file picker (the Files page) for [mimes]; [multi]: several files at once. */
internal fun pulsePickIntent(c: Context, mimes: Array<String>, multi: Boolean = false): android.content.Intent =
    android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setClass(c, com.umutk.pulse.FilePickActivity::class.java)
        .setType(if (mimes.size == 1) mimes[0] else "*/*").putExtra(android.content.Intent.EXTRA_MIME_TYPES, mimes)
        .putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE, multi)

/** the files a picker handed back (one, or the whole selection) */
internal fun pickedUris(r: androidx.activity.result.ActivityResult): List<Uri> {
    val d = r.data ?: return emptyList()
    val clip = d.clipData
    if (clip != null && clip.itemCount > 0) return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    return listOfNotNull(d.data)
}

/** FilmCraft's New: an empty project at once, a black frame of the chosen shape to build on (videos and photos are added from the timeline). */
internal fun newEmptyFilm(c: Context, frame: String) {
    StudioFile.pendingAspect = frame
    val (fw, fh) = when (frame) { "9:16" -> 1080 to 1920; "1:1" -> 1080 to 1080; "4:5" -> 1080 to 1350; else -> 1920 to 1080 }
    val f = File(c.cacheDir, "studio_blank_" + System.currentTimeMillis() + ".png")
    runCatching { val b = android.graphics.Bitmap.createBitmap(fw / 4, fh / 4, android.graphics.Bitmap.Config.RGB_565); b.eraseColor(android.graphics.Color.BLACK); f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
    studioOpen(c, Uri.fromFile(f)); StudioFile.kind = "video"; StudioFile.name = tr("Untitled", "Adsız") + ".mp4"
}

internal fun nameOf(c: Context, u: Uri): String = runCatching {
    c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull() ?: u.lastPathSegment?.substringAfterLast('/') ?: "file"

/** Opens [u] in the Studio and brings the Studio up (from the gallery, the video player or the music player). */
fun studioLaunch(c: Context, u: Uri) {
    studioOpen(c, u)
    StudioFile.direct = true
    // the Studio on its own, full page (its own window and look, not inside Pulse's sidebar); its first-run screen is skipped, a file is already open
    runCatching { com.umutk.pulse.setIntroSeen(c, "studio") }
    // the file goes with the intent too: Photos and the video player run in their own process, where the Studio's in-memory file is not seen
    runCatching { c.startActivity(android.content.Intent(c, com.umutk.pulse.ExtraToolActivity::class.java).putExtra("route", "studio").putExtra("studio_uri", u.toString()).setData(u)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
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
    // FilmCraft: colour, transform, look and title
    var hue by mutableFloatStateOf(0f)
    var light by mutableFloatStateOf(0f)
    var flipH by mutableStateOf(false)
    var flipV by mutableStateOf(false)
    var zoom by mutableFloatStateOf(1f)
    var aspect by mutableStateOf("orig")
    var look by mutableStateOf("none")
    var text by mutableStateOf("")
    var textSize by mutableFloatStateOf(48f)
    var textPos by mutableStateOf("bottom")
    var textColor by mutableIntStateOf(0xFFFFFFFF.toInt())
    // SoundCraft: fade in and out of the kept part, ms
    var fadeIn by mutableIntStateOf(0)
    var fadeOut by mutableIntStateOf(0)
}

/** The looks of FilmCraft's Effects panel: key, English and Turkish name, a swatch. */
internal val FILM_LOOKS = listOf(
    Triple("none", "None" to "Yok", 0xFF808080), Triple("gray", "Mono" to "Siyah beyaz", 0xFF9E9E9E), Triple("sepia", "Sepia" to "Sepya", 0xFFA67B4F),
    Triple("warm", "Warm" to "Sıcak", 0xFFE8A04A), Triple("cool", "Cool" to "Soğuk", 0xFF4A90E8), Triple("vintage", "Vintage" to "Eski", 0xFFB59A6B),
    Triple("noir", "Noir" to "Kara film", 0xFF303030), Triple("vivid", "Vivid" to "Canlı", 0xFFE84A8A), Triple("fade", "Faded" to "Soluk", 0xFFBFB6A8),
    Triple("invert", "Invert" to "Ters", 0xFF4AE8D0),
)

/** A 3x3 colour mix (rows: out r, g, b) as media3's column-major 4x4 RGB matrix. */
private fun mix(m: FloatArray, off: Float = 0f): androidx.media3.effect.RgbMatrix {
    val a = floatArrayOf(m[0], m[3], m[6], 0f, m[1], m[4], m[7], 0f, m[2], m[5], m[8], 0f, off, off, off, 1f)
    return androidx.media3.effect.RgbMatrix { _, _ -> a }
}

/** Every picture change of [e], for the export and (without speed) for the live preview. */
@OptIn(UnstableApi::class)
internal fun videoEffects(e: Edit, preview: Boolean): List<androidx.media3.common.Effect> = buildList {
    if (!preview && e.speed != 1f) add(SpeedChangeEffect(e.speed))
    if (!preview && e.rotate != 0) add(ScaleAndRotateTransformation.Builder().setRotationDegrees(-e.rotate.toFloat()).build())
    if (e.flipH || e.flipV || e.zoom != 1f) add(ScaleAndRotateTransformation.Builder().setScale((if (e.flipH) -1f else 1f) * e.zoom, (if (e.flipV) -1f else 1f) * e.zoom).build())
    when (e.aspect) {
        "9:16" -> 9f / 16f; "1:1" -> 1f; "16:9" -> 16f / 9f; "4:5" -> 4f / 5f; else -> null
    }?.let { add(androidx.media3.effect.Presentation.createForAspectRatio(it, androidx.media3.effect.Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)) }
    if (e.bright != 0f) add(Brightness(e.bright))
    if (e.contrast != 0f) add(Contrast(e.contrast))
    if (e.sat != 0f || e.hue != 0f || e.light != 0f) add(HslAdjustment.Builder().adjustSaturation(e.sat).adjustHue(e.hue).adjustLightness(e.light).build())
    when (if (e.look == "none") e.filter else e.look) {
        "gray" -> add(RgbFilter.createGrayscaleFilter())
        "invert" -> add(RgbFilter.createInvertedFilter())
        "sepia" -> add(mix(floatArrayOf(.393f, .769f, .189f, .349f, .686f, .168f, .272f, .534f, .131f)))
        "warm" -> add(mix(floatArrayOf(1.1f, 0f, 0f, 0f, 1.02f, 0f, 0f, 0f, .85f)))
        "cool" -> add(mix(floatArrayOf(.9f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1.15f)))
        "vintage" -> add(mix(floatArrayOf(.7f, .35f, .1f, .25f, .7f, .1f, .2f, .3f, .5f), .04f))
        "noir" -> { add(RgbFilter.createGrayscaleFilter()); add(Contrast(.35f)) }
        "vivid" -> { add(HslAdjustment.Builder().adjustSaturation(35f).build()); add(Contrast(.12f)) }
        "fade" -> add(mix(floatArrayOf(.8f, .1f, .05f, .08f, .8f, .07f, .06f, .1f, .78f), .08f))
    }
    if (e.text.isNotBlank()) {
        val sp = android.text.SpannableString(e.text)
        sp.setSpan(android.text.style.ForegroundColorSpan(e.textColor), 0, sp.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sp.setSpan(android.text.style.AbsoluteSizeSpan(e.textSize.toInt()), 0, sp.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sp.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, sp.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        val y = when (e.textPos) { "top" -> .8f; "center" -> 0f; else -> -.8f }
        val set = androidx.media3.effect.OverlaySettings.Builder().setBackgroundFrameAnchor(0f, y).setOverlayFrameAnchor(0f, if (y > 0f) 1f else if (y < 0f) -1f else 0f).build()
        add(androidx.media3.effect.OverlayEffect(com.google.common.collect.ImmutableList.of<androidx.media3.effect.TextureOverlay>(androidx.media3.effect.TextOverlay.createStaticTextOverlay(sp, set))))
    }
}

/**
 * Studio: mini versions of the CraftApps editors built into Pulse, each with its upstream look and layout:
 * PhotoCraft (Photoshop-like), FilmCraft (Premiere-like) and SoundCraft (Pro Tools-like). A photo opens in PhotoCraft,
 * a video in FilmCraft, a sound in SoundCraft; the home page starts a new file or opens one in any of them.
 */
/** The three Craft apps of the Studio: route key, name, tagline (from the CraftApps launcher's catalog), icon, brand colour, file kind. */
internal class CraftApp(val key: String, val name: String, val tagline: String, val icon: String, val color: Color, val kind: String)
internal val CRAFT_APPS get() = listOf(
    CraftApp("photo", "PhotoCraft", tr("Image editing", "Görüntü düzenleme"), "image", Color(0xFF2F7BF5), "image"),
    CraftApp("film", "FilmCraft", tr("Video editing, color and sound", "Video düzenleme, renk ve ses"), "film", Color(0xFF8B5CF6), "video"),
    CraftApp("sound", "SoundCraft", tr("Recording and audio editing", "Kayıt ve ses düzenleme"), "music", Color(0xFFF59E0B), "audio"),
)

/**
 * Studio: mini versions of the CraftApps editors built into Pulse, each with its upstream look and layout:
 * PhotoCraft (Photoshop-like), FilmCraft (Premiere-like) and SoundCraft (Pro Tools-like).
 * [app] ("photo", "film", "sound") is set when one of them was started as its own app (its launcher entry): it then opens on
 * that app's own Home screen and its house button leads back there; without it the Studio's launcher lists all three.
 */
@Composable
fun StudioScreen(back: () -> Unit, app: String = "") {
    val c = LocalContext.current
    // read before the first frame: the home did not open grey first and black after
    remember { CraftView.load(c) }
    var cur by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(app) }
    // a file opened from the gallery or a player picks its app
    LaunchedEffect(StudioFile.uri, StudioFile.blank) { if (StudioFile.isOpen) cur = when (StudioFile.kind) { "image" -> "photo"; "audio" -> "sound"; else -> "film" } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) { runCatching { c.contentResolver.takePersistableUriPermission(u, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }; studioOpen(c, u) }
    }
    // Open goes through Pulse's own file picker (the kind asked for first); the system one only when that cannot start
    val pulsePick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> r.data?.data?.let { studioOpen(c, it) } }
    fun open(kind: String) {
        // PhotoCraft lists photos, FilmCraft videos, SoundCraft sounds; the Studio's own page every kind
        val mimes = when (kind) { "image" -> arrayOf("image/*"); "video" -> arrayOf("video/*"); "audio" -> arrayOf("audio/*"); else -> arrayOf("image/*", "video/*", "audio/*") }
        if (runCatching { pulsePick.launch(pulsePickIntent(c, mimes)) }.isSuccess) return
        pick.launch(mimes)
    }
    @Suppress("unused") fun openSystem(kind: String) { pick.launch(when (kind) { "image" -> arrayOf("image/*"); "video" -> arrayOf("video/*"); "audio" -> arrayOf("audio/*"); else -> arrayOf("image/*", "video/*", "audio/*") }) }
    var rec by remember { mutableStateOf(false) }
    var newPhoto by remember { mutableStateOf(false) }
    var newFilm by remember { mutableStateOf(false) }
    fun newFile(key: String) { when (key) { "photo" -> newPhoto = true; "sound" -> rec = true; else -> newFilm = true } }
    // the house button: from a file to its app's Home, from an app's Home to the Studio (or out, when the app runs on its own)
    val home: () -> Unit = { if (StudioFile.isOpen && StudioFile.direct) { StudioFile.direct = false; StudioFile.close(); back() } else if (StudioFile.isOpen) StudioFile.close() else if (app.isEmpty() && cur.isNotEmpty()) cur = "" else back() }
    // Back always walks the same steps as the house button, and on the Studio's own start page it leaves at once
    androidx.activity.compose.BackHandler(true) { home() }
    // a file left open when the Studio was closed is not opened again the next time (Back landed on that editor's page, not out)
    // (the page's context can be a themed wrapper of the activity: it is unwrapped, or every rebuild of the page, e.g. a change of look, closed the file just opened from the gallery)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { var a: Context? = c; while (a is android.content.ContextWrapper && a !is android.app.Activity) a = a.baseContext
        if ((a as? android.app.Activity)?.isFinishing == true) { if (StudioFile.isOpen) StudioFile.close(); CraftView.full = false } } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val u = StudioFile.uri
        when {
            StudioFile.isOpen && StudioFile.kind == "image" -> PhotoCraft(u, StudioFile.blank, onHome = home, onOpen = { open("image") }, onNew = {})
            StudioFile.isOpen && u != null && StudioFile.kind == "audio" -> SoundCraft(u, onHome = home, onOpen = { open("audio") }, onRecord = { rec = true })
            StudioFile.isOpen && u != null -> FilmCraft(u, onHome = home, onOpen = { open("video") }, onNew = { newFilm = true })
            cur.isNotEmpty() -> CRAFT_APPS.firstOrNull { it.key == cur }?.let { a -> CraftHome(a, onHome = home, onNew = { newFile(a.key) }, onOpen = { open(a.kind) }) }
            else -> StudioHome(back, pickApp = { cur = it }, newFile = { newFile(it) }, open = { open(it) })
        }
    }
    // FilmCraft's New: the frame first, then the video; the frame is set on the project when it opens
    if (newFilm) NewFilmDialog(craftPal(CRAFT_FILM), { newFilm = false }) { frame -> newFilm = false; newEmptyFilm(c, frame) }
    if (newPhoto) NewCanvasDialog(craftPal(CRAFT_PHOTO), { newPhoto = false }) { w, h, col -> newPhoto = false; StudioFile.newBlank(w, h, col) }
    if (rec) RecordDialog(craftPal(CRAFT_SOUND), { rec = false }) { f -> rec = false; studioOpen(c, Uri.fromFile(f)); StudioFile.name = f.name; StudioFile.kind = "audio" }
}

/** A Craft app's Home screen, as PhotoCraft draws it (canvas/start_screen.rs): its menu bar over a dotted canvas, and in the middle a card
 *  with the app's name and "open source", one line, New and Open side by side (stacked when they do not fit) and the file-types hint. */
@Composable
private fun CraftHome(a: CraftApp, onHome: () -> Unit, onNew: () -> Unit, onOpen: () -> Unit) {
    val pal = craftPal(when (a.key) { "film" -> CRAFT_FILM; "sound" -> CRAFT_SOUND; else -> CRAFT_PHOTO })
    val newLabel = when (a.key) { "photo" -> tr("New document…", "Yeni belge…"); "film" -> tr("New project…", "Yeni proje…"); else -> tr("New recording…", "Yeni kayıt…") }
    val ctx = LocalContext.current
    val menus = listOf(CrMenu(tr("File", "Dosya"), listOf(
        CrItem(newLabel, if (a.key == "sound") "mic" else "file-plus") { onNew() },
        CrItem(tr("Open…", "Aç…"), "folder-open") { onOpen() },
    )), CrMenu(tr("View", "Görünüm"), listOf(
        CrItem(tr("AMOLED black", "AMOLED siyah"), "moon", checked = CraftView.amoled) { CraftView.setAmoled(ctx, !CraftView.amoled) },
    )))
    CraftShell(pal, a.name, "", menus, onHome) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 22f * density
            var y = step / 2
            while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(pal.faint.copy(alpha = .22f), 1.2f * density, androidx.compose.ui.geometry.Offset(x, y)); x += step }; y += step }
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            val side = maxWidth >= 190.dp * 2 + 12.dp + 32.dp
            Column(Modifier.width(minOf(maxWidth, 460.dp)).clip(RoundedCornerShape(if (pal.round > 6.dp) 28.dp else 8.dp)).background(pal.panel).border(1.dp, pal.border, RoundedCornerShape(if (pal.round > 6.dp) 28.dp else 8.dp)).padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(a.name, color = pal.text, fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr("open source", "açık kaynak"), color = pal.faint, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp, bottom = 8.dp))
                }
                Text(when (a.key) {
                    "photo" -> tr("Create a new document or open an existing file.", "Yeni bir belge oluşturun ya da var olan bir dosyayı açın.")
                    "film" -> tr("Start a new project or open a video.", "Yeni bir proje başlatın ya da bir video açın.")
                    else -> tr("Record something new or open a sound file.", "Yeni bir kayıt yapın ya da bir ses dosyası açın.")
                }, color = pal.dim, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp, bottom = 22.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                val newBtn: @Composable (Modifier) -> Unit = { m ->
                    Box(m.height(40.dp).clip(RoundedCornerShape(pal.round)).background(pal.accent).clickable { onNew() }, contentAlignment = Alignment.Center) { Text(newLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                }
                val openBtn: @Composable (Modifier) -> Unit = { m ->
                    Box(m.height(40.dp).clip(RoundedCornerShape(pal.round)).background(pal.field).border(1.dp, pal.border, RoundedCornerShape(pal.round)).clickable { onOpen() }, contentAlignment = Alignment.Center) { Text(tr("Open…", "Aç…"), color = pal.text, fontSize = 14.sp) }
                }
                if (side) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { newBtn(Modifier.width(190.dp)); openBtn(Modifier.width(190.dp)) }
                else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { newBtn(Modifier.width(220.dp)); openBtn(Modifier.width(220.dp)) }
                Row(Modifier.padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    CrIcon(a.icon, pal.faint, 15.dp)
                    Text(when (a.key) { "photo" -> "PNG · JPEG · WebP · HEIC"; "film" -> "MP4 · MKV · WebM · MOV"; else -> "MP3 · M4A · WAV · FLAC · OGG" }, color = pal.faint, fontSize = 12.5.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

/** The Studio's own home, drawn like the CraftApps Launcher (apps/craftlauncher-android/src/ui.rs): dark page, heading and line,
 *  one card per app with its brand strip on top, name, tagline, and NEW / OPEN. */
@Composable
private fun StudioHome(back: () -> Unit, pickApp: (String) -> Unit, newFile: (String) -> Unit, open: (String) -> Unit) {
    val ctx = LocalContext.current
    val amoled = CraftView.amoled
    val bg = if (amoled) Color.Black else Color(0xFF141416)
    val panel = if (amoled) Color(0xFF0A0A0A) else Color(0xFF1E1E22)
    val hair = if (amoled) Color(0xFF26262A) else Color(0xFF3A3A40)
    val fg = Color(0xFFF2F1EE); val muted = Color(0xFF9A9894)
    val pal = craftPal(CRAFT_PHOTO)
    Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CrBtn(pal, "x", tint = muted) { back() }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text("Studio", color = fg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("Create and open with the Craft apps", "Craft uygulamalarıyla oluştur ve aç"), color = muted, fontSize = 13.sp)
            }
            CrBtn(pal, "folder-open", tint = muted) { open("") }
            CrBtn(pal, "moon", on = amoled, tint = if (amoled) fg else muted) { CraftView.setAmoled(ctx, !amoled) }
        }
        Text(tr("Built-in mini versions of the Craft apps by the ArtCraft team", "ArtCraft ekibinin Craft uygulamalarının dahili mini sürümleri"), color = muted, fontSize = 11.sp)
        CRAFT_APPS.forEach { a ->
            Column(Modifier.fillMaxWidth().background(panel).border(1.dp, hair).clickable { pickApp(a.key) }) {
                Box(Modifier.fillMaxWidth().height(4.dp).background(a.color))
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(a.color), contentAlignment = Alignment.Center) { CrIcon(a.icon, Color.White, 26.dp) }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(a.name, color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(a.tagline, color = muted, fontSize = 13.sp)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    LauncherBtn(if (a.key == "sound") tr("RECORD", "KAYDET") else tr("NEW", "YENİ"), panel, hair, fg) { newFile(a.key) }
                    LauncherBtn(tr("OPEN", "AÇ"), panel, hair, fg) { open(a.kind) }
                }
            }
        }
    }
}

@Composable
private fun LauncherBtn(text: String, bg: Color, line: Color, fg: Color, click: () -> Unit) {
    Text(text, color = fg, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF3C3C3C).copy(alpha = if (bg == Color(0xFF0A0A0A)) .5f else 1f))
        .border(1.dp, line, RoundedCornerShape(3.dp)).clickable { click() }.padding(horizontal = 16.dp, vertical = 8.dp))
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
            if (e.fadeIn > 0 || e.fadeOut > 0) add(FadeAudio(e.fadeIn.toLong(), e.fadeOut.toLong(), (((e.end - e.start) * dur) / e.speed.coerceAtLeast(.1f)).toLong()))
        }
        val vfx = if (audio || e.audioOnly) emptyList() else videoEffects(e, false)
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
