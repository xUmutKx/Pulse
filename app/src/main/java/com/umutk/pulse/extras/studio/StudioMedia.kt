package com.umutk.pulse.extras.studio

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Premiere's timecode, hh:mm:ss:ff at 30 fps, as FilmCraft shows it. */
private fun timecode(ms: Long): String { val t = max(0L, ms); val f = (t % 1000) * 30 / 1000; val s = t / 1000; return "%02d:%02d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60, f) }
/** Pro Tools' Min:Sec counter. */
private fun minsec(ms: Long): String { val t = max(0L, ms); return "%d:%02d.%03d".format(t / 60000, t / 1000 % 60, t % 1000) }

@OptIn(UnstableApi::class)
@Composable
private fun rememberEditPlayer(u: Uri, e: Edit): Triple<ExoPlayer, () -> Int, () -> Long> {
    val c = LocalContext.current
    val player = remember(u) { ExoPlayer.Builder(c).build().apply { setMediaItem(MediaItem.fromUri(u)); prepare(); repeatMode = Player.REPEAT_MODE_ONE } }
    DisposableEffect(player) { onDispose { player.release() } }
    var dur by remember(u) { mutableIntStateOf(0) }
    var pos by remember(u) { mutableLongStateOf(0L) }
    LaunchedEffect(player) {
        while (true) {
            if (player.duration > 0) dur = player.duration.toInt()
            pos = player.currentPosition
            // the preview plays only the kept part
            if (dur > 0 && player.isPlaying && (pos > e.end * dur || pos < e.start * dur - 200)) player.seekTo((e.start * dur).toLong())
            delay(100)
        }
    }
    // the picture effects show live in the Program monitor (debounced: a slider drag does not rebuild the GL chain every frame)
    LaunchedEffect(e.bright, e.contrast, e.sat, e.hue, e.light, e.filter, e.look, e.flipH, e.flipV, e.zoom, e.aspect, e.text, e.textSize, e.textPos, e.textColor) {
        delay(180); runCatching { player.setVideoEffects(videoEffects(e, true)) }
    }
    LaunchedEffect(e.speed, e.pitch, e.volume, e.mute) { player.playbackParameters = PlaybackParameters(e.speed, e.pitch); player.volume = if (e.mute) 0f else e.volume.coerceIn(0f, 1f) }
    return Triple(player, { dur }, { pos })
}

private fun reset(e: Edit) {
    e.start = 0f; e.end = 1f; e.speed = 1f; e.pitch = 1f; e.volume = 1f; e.rotate = 0; e.bright = 0f; e.contrast = 0f; e.sat = 0f; e.filter = "none"; e.mute = false; e.audioOnly = false
    e.fadeIn = 0; e.fadeOut = 0
    e.hue = 0f; e.light = 0f; e.flipH = false; e.flipV = false; e.zoom = 1f; e.aspect = "orig"; e.look = "none"; e.text = ""; e.textSize = 48f; e.textPos = "bottom"; e.textColor = 0xFFFFFFFF.toInt()
}

/**
 * Mini FilmCraft, laid out like its default "Editing" workspace: the Program monitor with its timecode and transport,
 * Effect Controls / Lumetri Color and Essential Sound in the dock, the Tools strip and the Timeline (V1 and A1) under it.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun FilmCraft(u: Uri, onHome: () -> Unit, onOpen: () -> Unit, onNew: () -> Unit = {}) {
    val c = LocalContext.current
    val pal = craftPal(CRAFT_FILM)
    val hot = Color(0xFF4096F3); val playhead = Color(0xFF5895EC); val shade = Color(0xFF3F3F3F); val clipBar = Color(0xFF3A3A46); val audioClip = Color(0xFF1C7A5E)
    val e = remember(u) { Edit().also { ed -> StudioFile.pendingAspect?.let { ed.aspect = it; StudioFile.pendingAspect = null } } }
    val (player, durF, posF) = rememberEditPlayer(u, e)
    val dur = durF(); val pos = posF()
    // the sequence (OpenCut-like): clips cut, faded, reordered, more videos and photos added
    val proj = remember(u) { FilmProject() }
    val scope0 = rememberCoroutineScope()
    LaunchedEffect(u) { loadClip(c, u)?.let { proj.clips.clear(); proj.clips.add(it); if (it.image) proj.on = true } }
    // before the sequence is in use, the opened clip follows the In and Out marks and the playhead
    LaunchedEffect(e.start, e.end, dur, pos) {
        if (!proj.on && dur > 0) proj.clips.firstOrNull()?.let { c0 -> c0.inMs = (e.start * dur).toLong(); c0.outMs = max(c0.inMs + 100, (e.end * dur).toLong()); proj.pos = (pos - c0.inMs).coerceIn(0, c0.len) }
    }
    var loaded by remember { mutableStateOf<FClip?>(null) }
    var fadeA by remember { mutableFloatStateOf(1f) }
    fun seekProj(ms: Long) {
        proj.pos = ms.coerceIn(0, proj.total)
        val (i, l) = proj.at(proj.pos); val cl = proj.clips.getOrNull(i) ?: return
        if (!cl.image && loaded === cl) player.seekTo(cl.inMs + l) else if (!cl.image) loaded = null
    }
    LaunchedEffect(proj.on) {
        if (!proj.on) return@LaunchedEffect
        e.start = 0f; e.end = 1f
        player.repeatMode = Player.REPEAT_MODE_OFF
        loaded = null
        var last = System.currentTimeMillis()
        while (true) {
            val now = System.currentTimeMillis(); val dt = now - last; last = now
            if (proj.clips.isNotEmpty()) {
                val (i, local) = proj.at(proj.pos); val cl = proj.clips[i]
                if (cl.image) {
                    if (player.isPlaying) player.pause()
                    if (proj.playing) proj.pos += (dt * e.speed).toLong()
                } else {
                    if (loaded !== cl) {
                        if (loaded?.uri != cl.uri) { player.setMediaItem(MediaItem.fromUri(cl.uri)); player.prepare() }
                        player.seekTo(cl.inMs + local); loaded = cl
                    }
                    if (proj.playing && !player.isPlaying) player.play() else if (!proj.playing && player.isPlaying) player.pause()
                    if (proj.playing && player.playbackState == Player.STATE_READY) proj.pos = proj.startOf(i) + (player.currentPosition - cl.inMs).coerceAtLeast(0)
                    if (proj.playing && player.playbackState == Player.STATE_ENDED) proj.pos = proj.startOf(i) + cl.len
                }
                if (proj.pos >= proj.startOf(i) + cl.len) {
                    if (i >= proj.clips.size - 1) { if (proj.playing) { proj.playing = false; player.pause() }; proj.pos = proj.total }
                    else proj.pos = proj.startOf(i + 1)
                }
                val (i2, l2) = proj.at(proj.pos)
                fadeA = proj.clips.getOrNull(i2)?.alphaAt(l2) ?: 1f
                player.volume = if (e.mute) 0f else e.volume.coerceIn(0f, 1f) * fadeA
            }
            delay(40)
        }
    }
    fun addClips(list: List<Uri>) {
        scope0.launch {
            var at = (proj.sel + 1).coerceAtMost(proj.clips.size)
            list.forEach { x -> loadClip(c, x)?.let { proj.clips.add(at, it); proj.sel = at; at++ } }
            if (list.isNotEmpty()) proj.on = true
        }
    }
    // clips come through Pulse's own picker (several at once); the system one only when that cannot start
    val pickSys = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { addClips(it) }
    val pickPulse = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> addClips(pickedUris(r)) }
    fun pickClips(vararg mimes: String) { val m = arrayOf(*mimes); if (runCatching { pickPulse.launch(pulsePickIntent(c, m, multi = true)) }.isFailure) pickSys.launch(m) }
    // effects found online: a video joins the sequence as a clip, a sound is kept in Downloads
    var fx by remember { mutableStateOf(false) }
    if (fx) FxSearchDialog(pal, true, { fx = false }) { f, isVideo ->
        fx = false
        if (isVideo) addClips(listOf(Uri.fromFile(f)))
        else scope0.launch { keepFx(c, f, false); android.widget.Toast.makeText(c, tr("Saved to Downloads", "İndirilenler'e kaydedildi"), android.widget.Toast.LENGTH_SHORT).show() }
    }
    var tool by remember { mutableStateOf("select") }
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(player) { while (true) { playing = player.isPlaying; delay(150) } }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun doExport() {
        busy = true; player.pause()
        scope.launch {
            val ext = if (e.audioOnly) "m4a" else "mp4"
            val out = File(c.cacheDir, "studio_" + System.currentTimeMillis() + "." + ext)
            val err = if (proj.on) exportProject(c, proj, e, out) else export(c, u, out, e, dur, false)
            val msg = if (err == null) runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, StudioFile.name.substringBeforeLast('.') + "_edit." + ext, if (ext == "mp4") "video/mp4" else "audio/mp4", out) }.getOrNull() ?: out.name else err
            busy = false
            android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val frames by produceState<List<ImageBitmap>>(emptyList(), u, dur) {
        if (dur <= 0) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val r = MediaMetadataRetriever(); r.setDataSource(c, u)
                val list = (0 until 10).mapNotNull { i ->
                    r.getFrameAtTime(dur * 1000L * i / 10, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { b ->
                        android.graphics.Bitmap.createScaledBitmap(b, 120, max(1, 120 * b.height / max(1, b.width)), true).asImageBitmap()
                    }
                }
                r.release(); list
            }.getOrDefault(emptyList())
        }
    }
    fun toggle() {
        if (proj.on) { if (!proj.playing && proj.pos >= proj.total - 50) seekProj(0); proj.playing = !proj.playing; return }
        if (player.isPlaying) player.pause() else { if (dur > 0 && (pos >= e.end * dur - 50 || pos < e.start * dur)) player.seekTo((e.start * dur).toLong()); player.play() }
    }
    fun split() { player.pause(); proj.playing = false; if (proj.split()) seekProj(proj.pos) }
    fun cutAt(f: Float) { if (abs(f - e.start) < abs(f - e.end)) e.start = f.coerceIn(0f, e.end - .01f) else e.end = f.coerceIn(e.start + .01f, 1f) }

    val menus = listOf(
        CrMenu(tr("File", "Dosya"), listOf(
            CrItem(tr("New project…", "Yeni proje…"), "file-plus") { onNew() },
            CrItem(tr("Open…", "Aç…"), "folder-open") { onOpen() },
            CrItem(tr("Export Media…", "Medyayı dışa aktar…"), "save") { doExport() },
            CrItem(tr("Close Project", "Projeyi kapat"), "x") { onHome() },
        )),
        CrMenu(tr("Edit", "Düzen"), listOf(CrItem(tr("Revert", "Geri döndür"), "undo-2") { reset(e) })),
        CrMenu(tr("Clip", "Klip"), listOf(
            CrItem(tr("Add video…", "Video ekle…"), "video-plus") { pickClips("video/*") },
            CrItem(tr("Add photo…", "Foto ekle…"), "image-plus") { pickClips("image/*") },
            CrItem(tr("Effects online…", "İnternetten efekt…"), "sparkles") { fx = true },
            CrItem(tr("Split at playhead", "Oynatma noktasında böl"), "scissors") { split() },
            CrItem(tr("Duplicate", "Çoğalt"), "copy") { proj.duplicate(proj.sel) },
            CrItem(tr("Delete clip", "Klibi sil"), "trash", enabled = proj.clips.size > 1) { proj.remove(proj.sel); seekProj(proj.pos) },
            CrItem(tr("Speed 0.5×", "Hız 0.5×"), "gauge", checked = e.speed == .5f) { e.speed = .5f },
            CrItem(tr("Speed 1×", "Hız 1×"), "gauge", checked = e.speed == 1f) { e.speed = 1f },
            CrItem(tr("Speed 2×", "Hız 2×"), "gauge", checked = e.speed == 2f) { e.speed = 2f },
            CrItem(tr("Rotate 90°", "90° döndür"), "rotate-cw") { e.rotate = (e.rotate + 90) % 360 },
            CrItem(tr("Mute audio", "Sesi kapat"), "volume", checked = e.mute) { e.mute = !e.mute; if (e.mute) e.audioOnly = false },
            CrItem(tr("Audio only", "Yalnız ses"), "music", checked = e.audioOnly) { e.audioOnly = !e.audioOnly; if (e.audioOnly) e.mute = false },
        )),
        CrMenu(tr("Sequence", "Sekans"), listOf(
            CrItem(tr("Mark In", "Giriş işaretle"), "crop") { if (dur > 0) e.start = (pos.toFloat() / dur).coerceIn(0f, e.end - .01f) },
            CrItem(tr("Mark Out", "Çıkış işaretle"), "crop") { if (dur > 0) e.end = (pos.toFloat() / dur).coerceIn(e.start + .01f, 1f) },
            CrItem(tr("Clear In and Out", "Giriş ve çıkışı temizle"), "x") { e.start = 0f; e.end = 1f },
        )),
        CrMenu(tr("Markers", "İşaretçiler"), listOf(
            CrItem(tr("Go to In", "Girişe git"), "undo-2") { player.seekTo((e.start * dur).toLong()) },
            CrItem(tr("Go to Out", "Çıkışa git"), "redo-2") { player.seekTo((e.end * dur).toLong()) },
        )),
    )
    val effectControls = CrTab("sliders-horizontal", tr("Effect Controls", "Efekt denetimleri")) {
        CrHeader(pal, tr("Motion", "Hareket"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CrText(pal, "${e.rotate}°", icon = "rotate-cw") { e.rotate = (e.rotate + 90) % 360 }
            CrText(pal, tr("Flip", "Yatay çevir"), on = e.flipH, icon = "arrow-left-right") { e.flipH = !e.flipH }
            CrText(pal, tr("Flip V", "Dikey çevir"), on = e.flipV) { e.flipV = !e.flipV }
        }
        CrSlider(pal, tr("Scale", "Ölçek"), e.zoom * 100, 100f..300f, { "${it.toInt()}%" }) { e.zoom = (it / 5).toInt() * 5 / 100f }
        CrHeader(pal, tr("Frame", "Kare"))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("orig" to tr("Original", "Özgün"), "9:16" to "9:16", "1:1" to "1:1", "4:5" to "4:5", "16:9" to "16:9").forEach { (k, n) -> CrText(pal, n, on = e.aspect == k, icon = if (k == "orig") "crop" else null) { e.aspect = k } }
        }
        CrHeader(pal, tr("Time Remapping", "Zaman eşleme"))
        CrSlider(pal, tr("Speed", "Hız"), e.speed, .25f..4f, { "%.2f×".format(it) }) { e.speed = (it * 20).toInt() / 20f }
        CrHeader(pal, tr("Trim", "Kırp"))
        Text("${timecode((e.start * dur).toLong())}  –  ${timecode((e.end * dur).toLong())}", color = hot, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
    val lumetri = CrTab("contrast", tr("Lumetri Color", "Lumetri renk")) {
        CrHeader(pal, tr("Basic Correction", "Temel düzeltme"))
        CrSlider(pal, tr("Exposure", "Pozlama"), e.bright * 100, -60f..60f) { e.bright = it / 100f }
        CrSlider(pal, tr("Contrast", "Kontrast"), e.contrast * 100, -60f..60f) { e.contrast = it / 100f }
        CrSlider(pal, tr("Highlights", "Açıklık"), e.light, -50f..50f) { e.light = it }
        CrHeader(pal, tr("Creative", "Yaratıcı"))
        CrSlider(pal, tr("Saturation", "Doygunluk"), e.sat, -100f..100f) { e.sat = it }
        CrSlider(pal, tr("Hue", "Ton"), e.hue, -180f..180f, { "${it.toInt()}°" }) { e.hue = it }
    }
    val effects = CrTab("sparkles", tr("Effects", "Efektler")) {
        CrHeader(pal, tr("Looks", "Görünümler"))
        // a grid of swatches, three to a row, the chosen one ringed
        FILM_LOOKS.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (k, n, col) ->
                    val on = (if (e.look == "none") e.filter else e.look) == k || (k == "none" && e.look == "none" && e.filter == "none")
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (on) pal.sel else pal.field)
                        .border(if (on) 2.dp else 1.dp, if (on) pal.accent else pal.border, RoundedCornerShape(6.dp))
                        .clickable { e.look = k; e.filter = "none" }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(4.dp)).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(col), Color(col).copy(alpha = .45f)))))
                        Text(tr(n.first, n.second), color = pal.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    val title = CrTab("type", tr("Text", "Yazı")) {
        androidx.compose.material3.OutlinedTextField(e.text, { e.text = it }, Modifier.fillMaxWidth(), singleLine = false, maxLines = 3,
            placeholder = { Text(tr("Title", "Başlık"), color = pal.faint, fontSize = 13.sp) },
            textStyle = androidx.compose.ui.text.TextStyle(color = pal.text, fontSize = 14.sp),
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = pal.accent, unfocusedBorderColor = pal.border, cursorColor = pal.accent))
        CrSlider(pal, tr("Size", "Boyut"), e.textSize, 16f..140f) { e.textSize = it }
        CrHeader(pal, tr("Position", "Konum"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("top" to tr("Top", "Üst"), "center" to tr("Middle", "Orta"), "bottom" to tr("Bottom", "Alt")).forEach { (k, n) -> CrText(pal, n, on = e.textPos == k) { e.textPos = k } }
        }
        CrHeader(pal, tr("Colour", "Renk"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0xFFFFFFFF, 0xFF000000, 0xFFFFD54F, 0xFFFF5252, 0xFF40C4FF, 0xFF69F0AE).forEach { col ->
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(col)).border(if (e.textColor == col.toInt()) 3.dp else 1.dp, if (e.textColor == col.toInt()) pal.accent else pal.border, CircleShape).clickable { e.textColor = col.toInt() })
            }
        }
    }
    val clipsTab = CrTab("film", tr("Clips", "Klipler")) {
        ClipPanel(pal, proj, addVideo = { pickClips("video/*") }, addPhoto = { pickClips("image/*") }, seek = { seekProj(it) }, effects = { fx = true })
    }
    val sound = CrTab("volume", tr("Essential Sound", "Temel ses")) {
        CrSlider(pal, tr("Clip Volume", "Klip ses düzeyi"), e.volume * 100, 0f..300f, { "${it.toInt()}%" }) { e.volume = it / 100f }
        CrSlider(pal, tr("Pitch", "Perde"), e.pitch, .5f..2f, { "%.2f".format(it) }) { e.pitch = (it * 20).toInt() / 20f }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CrText(pal, tr("Mute", "Sessiz"), on = e.mute, icon = "volume") { e.mute = !e.mute; if (e.mute) e.audioOnly = false }
            CrText(pal, tr("Audio only", "Yalnız ses"), on = e.audioOnly, icon = "music") { e.audioOnly = !e.audioOnly; if (e.audioOnly) e.mute = false }
        }
    }

    CraftShell(
        pal, "FilmCraft", StudioFile.name, menus, onHome,
        actions = { CrBtn(pal, "save", enabled = !busy) { doExport() } },
        rail = {
            // Premiere's Tools panel: Selection, Razor, Hand
            CrBtn(pal, "move", on = tool == "select") { tool = "select" }
            CrBtn(pal, "scissors", on = tool == "razor") { if (proj.on) split() else tool = "razor" }
            CrBtn(pal, "hand", on = tool == "hand") { tool = "hand" }
            CrBtn(pal, "crop", on = e.aspect != "orig") { e.aspect = listOf("orig", "9:16", "1:1", "4:5", "16:9").let { it[(it.indexOf(e.aspect) + 1) % it.size] } }
            CrBtn(pal, "arrow-left-right", on = e.flipH) { e.flipH = !e.flipH }
            CrBtn(pal, "rotate-cw") { e.rotate = (e.rotate + 90) % 360 }
            CrBtn(pal, "type", on = e.text.isNotBlank()) { if (e.text.isBlank()) e.text = tr("Title", "Başlık") else e.text = "" }
        },
        groups = listOf(listOf(clipsTab, effectControls, effects, lumetri), listOf(title, sound)),
        status = if (busy) tr("Exporting…", "Dışa aktarılıyor…") else if (proj.on) "${proj.clips.size} ${tr("clips", "klip")}  ·  ${timecode((proj.total / e.speed).toLong())}" else "${timecode(((e.end - e.start) * dur / e.speed).toLong())}  ·  ${"%.2f".format(e.speed)}×",
        bottom = {
            // Timeline: timecode, ruler, V1 with frames, A1, the in/out range shaded outside, the playhead
            Column(Modifier.fillMaxWidth().background(pal.panel)) {
                if (proj.on) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(timecode(proj.pos), color = hot, fontSize = 15.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    CrBtn(pal, "undo-2", size = 32.dp) { seekProj(proj.startOf(proj.at(proj.pos).first).let { if (proj.pos - it < 300) proj.startOf((proj.at(proj.pos).first - 1).coerceAtLeast(0)) else it }) }
                    CrBtn(pal, if (proj.playing) "pause" else "play", size = 36.dp) { toggle() }
                    CrBtn(pal, "redo-2", size = 32.dp) { seekProj(proj.startOf(proj.at(proj.pos).first + 1)) }
                    CrBtn(pal, "scissors", size = 32.dp) { split() }
                    Text(timecode(proj.total), color = pal.dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f).padding(start = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                if (proj.on) Row(Modifier.fillMaxWidth().height(84.dp)) {
                    Column(Modifier.width(34.dp).fillMaxHeight().background(pal.panel2), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("V1", color = pal.dim, fontSize = 11.sp)
                        CrBtn(pal, "plus", size = 28.dp) { pickClips("video/*", "image/*") }
                    }
                    ClipTrack(pal, proj, pal.accent, playhead, seek = { player.pause(); proj.playing = false; seekProj(it) }, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                if (!proj.on) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(timecode(pos), color = hot, fontSize = 15.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    CrBtn(pal, "undo-2", size = 32.dp) { player.seekTo((e.start * dur).toLong()) }
                    CrBtn(pal, if (playing) "pause" else "play", size = 36.dp) { toggle() }
                    CrBtn(pal, "redo-2", size = 32.dp) { player.seekTo((e.end * dur).toLong()) }
                    Text(timecode(dur.toLong()), color = pal.dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f).padding(start = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
                if (!proj.on) Row(Modifier.fillMaxWidth().height(96.dp)) {
                    Column(Modifier.width(34.dp).fillMaxHeight().background(pal.panel2)) {
                        Spacer(Modifier.height(18.dp))
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("V1", color = pal.dim, fontSize = 11.sp) }
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("A1", color = pal.dim, fontSize = 11.sp) }
                    }
                    Canvas(Modifier.weight(1f).fillMaxHeight().pointerInput(tool, dur) {
                        awaitEachGesture {
                            val d0 = awaitFirstDown()
                            fun f(x: Float) = (x / size.width).coerceIn(0f, 1f)
                            if (tool == "razor") { cutAt(f(d0.position.x)); return@awaitEachGesture }
                            player.seekTo((f(d0.position.x) * dur).toLong())
                            while (true) {
                                val ev = awaitPointerEvent(); val ch = ev.changes.firstOrNull { it.pressed } ?: break
                                player.seekTo((f(ch.position.x) * dur).toLong()); ch.consume()
                            }
                        }
                    }) {
                        val rh = 18f * density; val th = (size.height - rh) / 2
                        drawRect(pal.panel2, Offset.Zero, Size(size.width, rh))
                        for (i in 0..10) { val x = size.width * i / 10; drawLine(Color(0xFF8D8D8D), Offset(x, rh * .5f), Offset(x, rh), 1f) }
                        // V1: the clip with its frames
                        val fw = if (frames.isEmpty()) size.width else size.width / frames.size
                        drawRect(clipBar, Offset(0f, rh + 2), Size(size.width, th - 4))
                        frames.forEachIndexed { i, fr -> drawImage(fr, srcOffset = IntOffset.Zero, srcSize = IntSize(fr.width, fr.height), dstOffset = IntOffset((i * fw).toInt(), (rh + 2).toInt()), dstSize = IntSize(fw.toInt() + 1, (th - 4).toInt())) }
                        // A1
                        drawRect(audioClip, Offset(0f, rh + th + 2), Size(size.width, th - 4))
                        var x = 0f; var k = 0
                        while (x < size.width) { val a = ((k * 7919) % 97) / 97f * .7f + .2f; val hh = (th - 8) * a; drawLine(Color(0xFF7FE0C0), Offset(x, rh + th + th / 2 - hh / 2), Offset(x, rh + th + th / 2 + hh / 2), 2f); x += 4f; k++ }
                        // outside the in/out range
                        drawRect(shade.copy(alpha = .75f), Offset(0f, rh), Size(e.start * size.width, size.height - rh))
                        drawRect(shade.copy(alpha = .75f), Offset(e.end * size.width, rh), Size((1 - e.end) * size.width, size.height - rh))
                        drawRect(playhead.copy(alpha = .35f), Offset(e.start * size.width, 0f), Size((e.end - e.start) * size.width, rh * .45f))
                        // the in and out edges as Premiere's yellow trim handles, and a title bar on V1 when a title is set
                        listOf(e.start, e.end).forEach { f -> val x = f * size.width; drawRect(Color(0xFFF5C518), Offset(x - 2f, rh), Size(4f, size.height - rh)) }
                        if (e.text.isNotBlank()) drawRect(Color(0xFF9B59D0).copy(alpha = .85f), Offset(e.start * size.width, rh + 2), Size((e.end - e.start) * size.width, 6f * density))
                        if (dur > 0) { val px = pos.toFloat() / dur * size.width; drawLine(playhead, Offset(px, 0f), Offset(px, size.height), 2f); drawRect(playhead, Offset(px - 5, 0f), Size(10f, rh * .6f)) }
                    }
                }
                if (!proj.on) RangeSlider(e.start..e.end, { r -> e.start = r.start; e.end = r.endInclusive }, modifier = Modifier.padding(start = 34.dp).height(28.dp),
                    colors = SliderDefaults.colors(thumbColor = pal.text, activeTrackColor = pal.accent, inactiveTrackColor = pal.field))
            }
        },
    ) {
        // the Program monitor
        Box(Modifier.fillMaxSize().clickable { toggle() }) {
            AndroidView({ x -> PlayerView(x).apply { useController = false; this.player = player; setShutterBackgroundColor(android.graphics.Color.BLACK) } },
                Modifier.fillMaxSize(), update = { it.rotation = e.rotate.toFloat() })
            if (proj.on) {
                // a photo clip under the playhead, and the fade to black
                val cur = proj.clips.getOrNull(proj.at(proj.pos).first)
                if (cur?.pic != null) androidx.compose.foundation.Image(cur.pic, null, Modifier.fillMaxSize().background(Color.Black), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                if (fadeA < 1f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 1f - fadeA)))
            }
        }
    }
}

/**
 * Mini SoundCraft, laid out like its Edit window: the toolbar with the edit tools (Trim, Selector, Grabber, Zoomer) and the
 * green Main counter, the timeline ruler, the "Audio 1" track with its clip and waveform, the transport under them, and
 * the Clip / AudioSuite panels.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun SoundCraft(u: Uri, onHome: () -> Unit, onOpen: () -> Unit, onRecord: () -> Unit) {
    val c = LocalContext.current
    val pal = craftPal(CRAFT_SOUND)
    val counterBg = Color(0xFF040404); val counterText = Color(0xFF68DC78); val playheadC = Color(0xFFE83C32); val clipC = Color(0xFF4084C4); val selC = Color(0x6E28466E); val rec = Color(0xFFD6342E)
    val e = remember(u) { Edit() }
    val (player, durF, posF) = rememberEditPlayer(u, e)
    val dur = durF(); val pos = posF()
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(player) { while (true) { playing = player.isPlaying; delay(150) } }
    var tool by remember { mutableStateOf("selector") }
    var v0 by remember { mutableFloatStateOf(0f) }; var v1 by remember { mutableFloatStateOf(1f) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val peaks by produceState<FloatArray?>(null, u) {
        value = withContext(Dispatchers.IO) {
            val path = if (u.scheme == "file") u.path else runCatching { com.umutk.pulse.extras.mediatools.cacheCopy(c, u, StudioFile.name).path }.getOrNull()
            path?.let { com.umutk.pulse.extras.music.TrackWave.peaks(c, it) { part -> value = part } } ?: FloatArray(0)
        }
    }
    var sweep by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(peaks == null) { while (peaks == null) { sweep = (System.currentTimeMillis() % 1400) / 1400f; delay(30) } }
    // tracks 2–4: one clip each (a file, a recording or an effect), played with the first and mixed into the bounce
    val aux = remember(u) { androidx.compose.runtime.mutableStateListOf<AuxClip?>(null, null, null) }
    AuxPlayback(aux, player)
    var addTo by remember { mutableIntStateOf(-1) }
    var recFor by remember { mutableIntStateOf(-1) }
    var fxFor by remember { mutableIntStateOf(-1) }
    fun place(i: Int, uri: Uri, name: String) { if (i in 0..2) aux[i] = AuxClip(uri, name).apply { offset = if (dur > 0) pos.coerceIn(0L, dur.toLong()) else 0L } }
    val auxPick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val i = addTo; addTo = -1
        r.data?.data?.let { place(i, it, nameOf(c, it)) }
    }
    val auxSys = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val i = addTo; addTo = -1
        uri?.let { place(i, it, nameOf(c, it)) }
    }
    if (addTo >= 0) CrDialog(pal, tr("Audio ${addTo + 2}", "Ses ${addTo + 2}"), { addTo = -1 }) {
        CrText(pal, tr("File…", "Dosya…"), icon = "folder-open") {
            if (runCatching { auxPick.launch(pulsePickIntent(c, arrayOf("audio/*", "video/*"))) }.isFailure) auxSys.launch(arrayOf("audio/*", "video/*"))
        }
        CrText(pal, tr("New recording…", "Yeni kayıt…"), icon = "mic") { recFor = addTo; addTo = -1 }
        CrText(pal, tr("Effects online…", "İnternetten efekt…"), icon = "sparkles") { fxFor = addTo; addTo = -1 }
    }
    if (recFor >= 0) RecordDialog(pal, { recFor = -1 }) { f -> place(recFor, Uri.fromFile(f), f.name); recFor = -1 }
    if (fxFor >= 0) FxSearchDialog(pal, false, { fxFor = -1 }) { f, isVideo ->
        val i = fxFor; fxFor = -1
        scope.launch { place(i, keepFx(c, f, isVideo) ?: Uri.fromFile(f), f.name) }
    }
    fun bounce() {
        busy = true; player.pause()
        scope.launch {
            val out = File(c.cacheDir, "studio_" + System.currentTimeMillis() + ".m4a")
            var err = export(c, u, out, e, dur, true)
            val clips = aux.filterNotNull()
            var file = out
            if (err == null && clips.isNotEmpty()) {
                val mixed = File(c.cacheDir, "studio_mix_" + System.currentTimeMillis() + ".m4a")
                err = mixDown(c, out, clips, if (dur > 0) (e.start * dur).toLong() else 0L, e.speed, mixed)
                file = mixed
            }
            val msg = if (err == null) runCatching { com.umutk.pulse.extras.mediatools.saveFile(c, StudioFile.name.substringBeforeLast('.') + "_bounce.m4a", "audio/mp4", file) }.getOrNull() ?: out.name else err
            busy = false
            android.widget.Toast.makeText(c, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun toggle() { if (player.isPlaying) player.pause() else { if (dur > 0 && (pos >= e.end * dur - 50 || pos < e.start * dur)) player.seekTo((e.start * dur).toLong()); player.play() } }
    // a sound effect found online opens here (and is kept in Downloads)
    var fx by remember { mutableStateOf(false) }
    if (fx) FxSearchDialog(pal, false, { fx = false }) { f, isVideo ->
        fx = false
        scope.launch { keepFx(c, f, isVideo)?.let { studioOpen(c, it) } }
    }

    val menus = listOf(
        CrMenu(tr("File", "Dosya"), listOf(
            CrItem(tr("New recording…", "Yeni kayıt…"), "mic") { onRecord() },
            CrItem(tr("Effects online…", "İnternetten efekt…"), "sparkles") { fx = true },
            CrItem(tr("Open…", "Aç…"), "folder-open") { onOpen() },
            CrItem(tr("Bounce Mix…", "Miksi dışa aktar…"), "save") { bounce() },
            CrItem(tr("Close Session", "Oturumu kapat"), "x") { onHome() },
        )),
        CrMenu(tr("Edit", "Düzen"), listOf(
            CrItem(tr("Select All", "Tümünü seç"), "scan-line") { e.start = 0f; e.end = 1f },
            CrItem(tr("Revert", "Geri döndür"), "undo-2") { reset(e) },
        )),
        CrMenu(tr("View", "Görünüm"), listOf(
            CrItem(tr("Zoom to selection", "Seçime yakınlaş"), "zoom-in") { v0 = e.start; v1 = max(e.end, e.start + .01f) },
            CrItem(tr("Zoom out fully", "Tamamen uzaklaş"), "minus") { v0 = 0f; v1 = 1f },
        )),
        CrMenu(tr("Clip", "Klip"), listOf(
            CrItem(tr("Gain +6 dB", "Kazanç +6 dB"), "plus") { e.volume = (e.volume * 2f).coerceAtMost(3f) },
            CrItem(tr("Gain −6 dB", "Kazanç −6 dB"), "minus") { e.volume = e.volume / 2f },
        )),
        CrMenu("AudioSuite", listOf(
            CrItem(tr("Pitch Shift +12", "Perde +12"), "music") { e.pitch = 2f },
            CrItem(tr("Pitch Shift −12", "Perde −12"), "music") { e.pitch = .5f },
            CrItem(tr("Time Compression 1.25×", "Zaman sıkıştırma 1.25×"), "gauge") { e.speed = 1.25f },
            CrItem(tr("Time Expansion 0.8×", "Zaman genişletme 0.8×"), "gauge") { e.speed = .8f },
            CrItem(tr("Normal", "Normal"), "check") { e.pitch = 1f; e.speed = 1f },
        )),
    )
    val clipTab = CrTab("sliders-horizontal", tr("Clip", "Klip")) {
        CrSlider(pal, tr("Clip Gain", "Klip kazancı"), e.volume * 100, 0f..300f, { "${it.toInt()}%" }) { e.volume = it / 100f }
        CrHeader(pal, tr("Selection", "Seçim"))
        Text("${minsec((e.start * dur).toLong())}  –  ${minsec((e.end * dur).toLong())}", color = counterText, fontSize = 13.sp, fontFamily = FontFamily.Monospace,
            modifier = Modifier.background(counterBg).padding(horizontal = 8.dp, vertical = 4.dp))
    }
    val suite = CrTab("sparkles", "AudioSuite") {
        CrText(pal, tr("Effects online", "İnternetten efekt"), icon = "sparkles") { fx = true }
        CrSlider(pal, tr("Time Shift", "Zaman kaydırma"), e.speed, .25f..3f, { "%.2f×".format(it) }) { e.speed = (it * 20).toInt() / 20f }
        CrSlider(pal, tr("Pitch Shift", "Perde kaydırma"), e.pitch, .5f..2f, { "%.2f".format(it) }) { e.pitch = (it * 20).toInt() / 20f }
        CrHeader(pal, tr("Fades", "Geçişler"))
        val maxF = (((e.end - e.start) * dur) / 2f).coerceIn(100f, 10000f)
        CrSlider(pal, tr("Fade in", "Fade in"), e.fadeIn.toFloat().coerceAtMost(maxF), 0f..maxF, { "%.1f s".format(it / 1000f) }) { e.fadeIn = (it / 100).toInt() * 100 }
        CrSlider(pal, tr("Fade out", "Fade out"), e.fadeOut.toFloat().coerceAtMost(maxF), 0f..maxF, { "%.1f s".format(it / 1000f) }) { e.fadeOut = (it / 100).toInt() * 100 }
        CrHeader(pal, tr("Presets", "Hazır ayarlar"))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CrText(pal, "Nightcore") { e.speed = 1.25f; e.pitch = 1.25f }
            CrText(pal, "Slowed") { e.speed = .8f; e.pitch = .85f }
            CrText(pal, tr("Chipmunk", "Sincap")) { e.pitch = 1.8f }
            CrText(pal, tr("Deep", "Kalın")) { e.pitch = .7f }
            CrText(pal, tr("Ringtone 30 s", "Zil sesi 30 sn")) { if (dur > 0) { e.end = (e.start + 30000f / dur).coerceAtMost(1f) }; e.fadeIn = 500; e.fadeOut = 2000 }
        }
    }

    CraftShell(
        pal, "SoundCraft", StudioFile.name, menus, onHome,
        actions = { CrBtn(pal, "save", enabled = !busy) { bounce() } },
        options = {
            // Edit tools, then the Main counter
            listOf("crop" to "trim", "scan-line" to "selector", "hand" to "grabber", "zoom-in" to "zoomer").forEach { (ic, k) -> CrBtn(pal, ic, on = tool == k, size = 32.dp) { tool = k } }
            Spacer(Modifier.width(10.dp))
            Text(minsec(pos), color = counterText, fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(counterBg).padding(horizontal = 10.dp, vertical = 2.dp))
        },
        groups = listOf(listOf(clipTab, suite)),
        status = if (busy) tr("Bouncing…", "Dışa aktarılıyor…") else "${minsec(((e.end - e.start) * dur / e.speed).toLong())}  ·  ${"%.2f".format(e.speed)}×",
        bottom = {
            // the transport
            Row(Modifier.fillMaxWidth().background(pal.bar).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                CrBtn(pal, "undo-2") { player.seekTo((e.start * dur).toLong()) }
                CrBtn(pal, "stop") { player.pause(); player.seekTo((e.start * dur).toLong()) }
                CrBtn(pal, if (playing) "pause" else "play", on = playing, tint = if (playing) counterText else null) { toggle() }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(4.dp)).clickable { onRecord() }, contentAlignment = Alignment.Center) { Box(Modifier.size(16.dp).clip(CircleShape).background(rec)) }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().weight(1.6f)) {
                // track header
                Column(Modifier.width(92.dp).fillMaxHeight().background(pal.panel2).border(1.dp, pal.border).padding(6.dp)) {
                    Text(tr("Audio 1", "Ses 1"), color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("M", color = if (e.mute) Color.Black else pal.dim, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(2.dp)).background(if (e.mute) Color(0xFFE89428) else pal.field).clickable { e.mute = !e.mute }.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Canvas(Modifier.weight(1f).fillMaxHeight().background(if (CraftView.amoled) Color.Black else Color(0xFF242425)).pointerInput(tool, dur) {
                    awaitEachGesture {
                        val d0 = awaitFirstDown()
                        fun f(x: Float) = (v0 + (x / size.width) * (v1 - v0)).coerceIn(0f, 1f)
                        val a = f(d0.position.x); var moved = false; var last = d0.position.x
                        if (tool == "zoomer") { val w = (v1 - v0) / 2; v0 = (a - w / 2).coerceIn(0f, 1f - w); v1 = v0 + w; return@awaitEachGesture }
                        val trimStart = abs(a - e.start) < abs(a - e.end)
                        while (true) {
                            val ev = awaitPointerEvent(); val ch = ev.changes.firstOrNull { it.pressed } ?: break
                            val b = f(ch.position.x); if (abs(ch.position.x - d0.position.x) > 8f) moved = true
                            when (tool) {
                                "selector" -> if (moved) { e.start = min(a, b); e.end = max(a, b) }
                                "trim" -> if (trimStart) e.start = b.coerceIn(0f, e.end - .005f) else e.end = b.coerceIn(e.start + .005f, 1f)
                                "grabber" -> { val dx = (last - ch.position.x) / size.width * (v1 - v0); val w = v1 - v0; v0 = (v0 + dx).coerceIn(0f, 1f - w); v1 = v0 + w }
                            }
                            last = ch.position.x; ch.consume()
                        }
                        if (!moved && tool == "selector") player.seekTo((a * dur).toLong())
                    }
                }) {
                    val rh = 20f * density
                    drawRect(if (CraftView.amoled) Color(0xFF0A0A0A) else Color(0xFF282829), Offset.Zero, Size(size.width, rh))
                    fun xOf(f: Float) = (f - v0) / (v1 - v0) * size.width
                    for (i in 0..20) { val f = v0 + (v1 - v0) * i / 20; val x = xOf(f); drawLine(Color(0xFF606062), Offset(x, if (i % 5 == 0) 0f else rh * .55f), Offset(x, rh), 1f) }
                    val top = rh + 6; val h = size.height - top - 6
                    // the clip
                    drawRect(clipC.copy(alpha = .35f), Offset(xOf(0f), top), Size(xOf(1f) - xOf(0f), h))
                    drawRect(clipC, Offset(xOf(0f), top), Size(xOf(1f) - xOf(0f), 14f))
                    val p = peaks
                    if (p != null && p.isNotEmpty()) {
                        val i0 = (v0 * p.size).toInt(); val i1 = (v1 * p.size).toInt().coerceAtMost(p.size); val n = max(1, i1 - i0); val bw = size.width / n
                        for (i in i0 until i1) { val hh = p[i] * (h - 18) * .95f; val x = (i - i0) * bw; drawRect(Color(0xFFE6EEF6), Offset(x, top + 14 + (h - 14 - hh) / 2), Size(max(1f, bw * .75f), hh)) }
                    } else if (p == null) {
                        // still reading the file: a sweep along the lane
                        val t = sweep
                        drawLine(Color(0xFF3A3A3C), Offset(0f, top + h / 2), Offset(size.width, top + h / 2), 2f)
                        drawLine(clipC, Offset(size.width * t, top + h / 2), Offset(min(size.width, size.width * t + size.width * .2f), top + h / 2), 3f)
                    } else drawLine(Color(0xFFE6EEF6), Offset(0f, top + h / 2), Offset(size.width, top + h / 2), 1f)
                    // the selection and what is left out
                    drawRect(Color.Black.copy(alpha = .45f), Offset(xOf(0f), top), Size(max(0f, xOf(e.start) - xOf(0f)), h))
                    drawRect(Color.Black.copy(alpha = .45f), Offset(xOf(e.end), top), Size(max(0f, xOf(1f) - xOf(e.end)), h))
                    drawRect(selC, Offset(xOf(e.start), 0f), Size(xOf(e.end) - xOf(e.start), rh))
                    drawRect(Color.White.copy(alpha = .7f), Offset(xOf(e.start), top), Size(xOf(e.end) - xOf(e.start), h), style = Stroke(1f))
                    if (dur > 0) { val px = xOf(pos.toFloat() / dur); drawLine(playheadC, Offset(px, 0f), Offset(px, size.height), 2f) }
                }
            }
            for (i in 0..2) AuxTrackRow(pal, i + 2, aux[i], dur, v0, v1, pos, { addTo = i }, { aux[i] = null }, Modifier.weight(1f))
        }
    }
}

/** File > New recording: SoundCraft's record-arm in small, a counter and a level meter while it records. */
@Composable
internal fun RecordDialog(pal: CraftPal, dismiss: () -> Unit, done: (File) -> Unit) {
    val c = LocalContext.current
    var allowed by remember { mutableStateOf(ContextCompat.checkSelfPermission(c, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Manifest.permission.RECORD_AUDIO) }
    var rec by remember { mutableStateOf<MediaRecorder?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var t0 by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(0L) }
    var level by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(rec) { while (rec != null) { now = System.currentTimeMillis(); level = runCatching { rec!!.maxAmplitude / 32767f }.getOrDefault(0f); delay(60) } }
    DisposableEffect(Unit) { onDispose { runCatching { rec?.stop() }; rec?.release() } }
    fun start() {
        val f = File(File(c.filesDir, "recordings").apply { mkdirs() }, "Recording_" + java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date()) + ".m4a")
        @Suppress("DEPRECATION") val r = if (android.os.Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()
        runCatching {
            r.setAudioSource(MediaRecorder.AudioSource.MIC); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(192000); r.setAudioSamplingRate(44100); r.setOutputFile(f.path); r.prepare(); r.start()
            rec = r; file = f; t0 = System.currentTimeMillis(); now = t0
        }.onFailure { r.release(); android.widget.Toast.makeText(c, it.message ?: "mic", android.widget.Toast.LENGTH_SHORT).show() }
    }
    fun stop() { val r = rec ?: return; runCatching { r.stop() }; r.release(); rec = null; file?.let { if (it.length() > 0) done(it) } }
    CrDialog(pal, tr("New recording", "Yeni kayıt"), { if (rec == null) dismiss() }) {
        Text(minsec(if (rec != null) now - t0 else 0L), color = Color(0xFF68DC78), fontSize = 30.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().background(Color(0xFF040404)).padding(vertical = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Box(Modifier.padding(vertical = 10.dp).fillMaxWidth().height(8.dp).background(pal.field)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(level.coerceIn(0f, 1f)).background(if (level > .85f) Color(0xFFE63228) else if (level > .6f) Color(0xFFE6D23C) else Color(0xFF3CC850)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(pal.field).border(2.dp, pal.border, CircleShape).clickable(enabled = allowed) { if (rec == null) start() else stop() }, contentAlignment = Alignment.Center) {
                if (rec == null) Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFD6342E))) else Box(Modifier.size(22.dp).background(Color(0xFFD6342E)))
            }
        }
    }
}
