package com.umutk.pulse.extras.video

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.MediaMetadataRetriever
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.Uri
import android.util.Rational
import android.util.TypedValue
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCheck
import com.umutk.pulse.PSlider
import com.umutk.pulse.PIcon
import com.umutk.pulse.PRadio
import com.umutk.pulse.PSwitch
import com.umutk.pulse.WinAlert
import com.umutk.pulse.bevel
import com.umutk.pulse.extras.watchdog.MediaService
import com.umutk.pulse.extras.watchdog.VideoPlaybackService
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.fillMaxHeight
import com.umutk.pulse.ads.rememberAdGate

@Composable
internal fun VBtn(onClick: () -> Unit, raised: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.size(44.dp).clickable(onClick = onClick).then(if (raised) Modifier.padding(3.dp).bevel(true) else Modifier), contentAlignment = Alignment.Center) { content() }
}

/** Text glyph for the few buttons the icon set has no picture for. */
@Composable
private fun Tag(text: String, on: Boolean, fg: Color = Color.White, accent: Color = Look.accent.copy(alpha = 1f)) {
    Text(text, color = if (on) accent else fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
}

@Composable
private fun LockGlyph(tint: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawRoundRect(tint, Offset(w * .2f, w * .45f), Size(w * .6f, w * .4f), CornerRadius(w * .06f))
        drawArc(tint, 180f, 180f, false, Offset(w * .3f, w * .15f), Size(w * .4f, w * .6f), style = Stroke(w * .09f))
    }
}

private class TrackRow(val label: String, val group: Tracks.Group, val idx: Int, val selected: Boolean, val lang: String?)

private fun trackRows(tracks: Tracks, type: Int): List<TrackRow> {
    val out = ArrayList<TrackRow>()
    tracks.groups.filter { it.type == type }.forEach { g ->
        for (i in 0 until g.length) {
            if (!g.isTrackSupported(i)) continue
            val f = g.getTrackFormat(i)
            val lang = f.language?.takeIf { it != "und" }?.let { Locale(it).displayLanguage }
            val ch = if (type == C.TRACK_TYPE_AUDIO && f.channelCount > 0) "${f.channelCount}ch" else null
            val label = listOfNotNull(lang, f.label?.takeIf { it != lang }, ch).joinToString(" ").ifBlank { "#" + (out.size + 1) }
            out += TrackRow(label, g, i, g.isTrackSelected(i), f.language?.takeIf { it != "und" })
        }
    }
    return out
}

/** Codec facts of the playing tracks for the info window. */
private fun liveRows(tracks: Tracks): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    for (g in tracks.groups) for (i in 0 until g.length) {
        if (!g.isTrackSelected(i)) continue
        val f = g.getTrackFormat(i)
        when (g.type) {
            C.TRACK_TYPE_VIDEO -> out += tr("Video", "Video") to listOfNotNull(f.sampleMimeType, if (f.width > 0) "${f.width}x${f.height}" else null, f.frameRate.takeIf { it > 0 }?.let { "%.2f fps".format(it) }, f.bitrate.takeIf { it > 0 }?.let { "${it / 1000} kbps" }).joinToString(" ")
            C.TRACK_TYPE_AUDIO -> out += tr("Audio", "Ses") to listOfNotNull(f.sampleMimeType, f.language, if (f.channelCount > 0) "${f.channelCount}ch" else null, f.sampleRate.takeIf { it > 0 }?.let { "$it Hz" }, f.bitrate.takeIf { it > 0 }?.let { "${it / 1000} kbps" }).joinToString(" ")
            C.TRACK_TYPE_TEXT -> out += tr("Subtitles", "Altyazı") to listOfNotNull(f.sampleMimeType, f.language, f.label).joinToString(" ")
        }
    }
    return out
}

private val softFirst = MediaCodecSelector { mime, secure, tunneling ->
    MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunneling).sortedBy { it.hardwareAccelerated }
}

internal val speeds = listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f, 4f)

/** Plays [queue] (or just [uri]) from [index]. Gestures, tracks, subtitles, PiP, resume, background audio: see the controls. */
@Composable
fun VideoPlayerScreen(uri: Uri, onBack: () -> Unit, queue: List<VideoItem> = emptyList(), index: Int = 0) {
    // the player is drawn on pure black: its menus' buttons and fields too (a thin edge, no grey fill)
    androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalBlackControls provides true) { VideoPlayerBody(uri, onBack, queue, index) }
}

@Composable
private fun VideoPlayerBody(uri: Uri, onBack: () -> Unit, queue: List<VideoItem>, index: Int) {
    val ctx = LocalContext.current
    // one video at a time: a video opened while another plays in the mini window closes that one
    androidx.compose.runtime.LaunchedEffect(Unit) { FloatingVideo.hide(ctx) }
    val act = remember(ctx) { ctx.findActivity() }
    val view = LocalView.current
    val prefs = remember { VideoPrefs(ctx) }
    val items = remember(uri, queue) { queue.ifEmpty { listOf(VideoItem(uri, uri.lastPathSegment.orEmpty(), 0, "")) } }
    // moves the sound against the picture (audio dialog)
    val delayFx = remember(items) { DelayProcessor().also { it.delayMs = if (prefs.audioDelayOn) prefs.audioDelayMs else 0 } }
    val player = remember(items) {
        val at = index.coerceIn(items.indices)
        val rf = ProRenderers(ctx, delayFx).setExtensionRendererMode(
            when (prefs.decoder) { 0 -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON; 1 -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER; else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF },
        ).also { if (prefs.decoder == 1) it.setMediaCodecSelector(softFirst) }
        rf.setEnableDecoderFallback(true); rf.applyDecoder(prefs)
        // the cover of the video that starts (a video on the phone: the system's own thumbnail, which is quick); the others get theirs when they play
        val coverAt = items[at].takeIf { it.local }?.let { coverBytes(ctx, it) }
        ExoPlayer.Builder(ctx, rf).net(ctx, prefs, items.any { it.uri.scheme?.startsWith("http") == true }).build().apply {
            com.umutk.pulse.extras.buds.AudioOuts.bind(ctx, "video", this)
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), prefs.audioFocus)
            setHandleAudioBecomingNoisy(prefs.pauseNoisy)
            // a YouTube video (ytv:<id>) is given its picture and sound below, once they are fetched; a file or a link plays at once
            if (!YtVideo.isYt(items[at].uri)) setMediaItems(
                items.mapIndexed { n, it ->
                    val meta = androidx.media3.common.MediaMetadata.Builder().setTitle(prefs.playerTitle(it))
                    if (n == at) coverAt?.let { b -> meta.setArtworkData(b, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                    MediaItem.Builder().setUri(it.uri).setMediaId(it.key).setMediaMetadata(meta.build()).setSubtitleConfigurations(siblingSubs(ctx, it, prefs)).build()
                },
                at, prefs.resume(items[at].key),
            )
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setPreferredAudioLanguage(prefs.prefAudio.ifBlank { null }).setPreferredTextLanguages(*subLangs(prefs)).build()
            repeatMode = when (prefs.repeat) { 1 -> Player.REPEAT_MODE_ONE; 2 -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF }
            skipSilenceEnabled = prefs.skipSilence
            pauseAtEndOfMediaItems = !prefs.autoPlay
            setSeekParameters(if (prefs.fastSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
            setPlaybackSpeed(if (prefs.rememberSpeed) prefs.speed else prefs.defSpeed)
            prepare()
            playWhenReady = true
        }
    }

    var playing by remember { mutableStateOf(false) }
    // the skip buttons that ran out, by the start of their segment: each shows once, then closes by itself
    var skipGone by remember { mutableStateOf(setOf<Long>()) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }
    var cur by remember { mutableIntStateOf(index.coerceIn(items.indices)) }
    var tracks by remember { mutableStateOf(Tracks.EMPTY) }
    var embeddedCues by remember { mutableStateOf<List<androidx.media3.common.text.Cue>>(emptyList()) }
    var vsize by remember { mutableStateOf(VideoSize.UNKNOWN) }
    var inPip by remember { mutableStateOf(false) }
    // set while the video was in the picture-in-picture window: when that window is closed (the activity stops), the video stops too
    val pipWas = remember { booleanArrayOf(false) }
    // the label of the subtitle just added, until its text track shows up in the player
    val pendingSubLabel = remember { arrayOfNulls<String>(1) }
    // while a picked subtitle reloads the item: the resume jump must not move the video back, and the text track count before the reload
    val subReload = remember { booleanArrayOf(false) }
    val textBefore = remember { intArrayOf(-1) }
    var shown by remember { mutableStateOf(true) }
    var titleRevision by remember { mutableIntStateOf(0) }
    val currentTitle = remember(items, cur, titleRevision) { items.getOrNull(cur)?.let(prefs::playerTitle).orEmpty() }
    var poke by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var dlg by remember { mutableStateOf<String?>(null) }
    var editTitleFor by remember { mutableStateOf<VideoItem?>(null) }
    // a YouTube video: its picture and sound are fetched at the chosen height (Quality in the ⋮ menu; 720 at first) and played together
    var ytH by remember { mutableStateOf(prefs.ytHeight.takeIf { it > 0 }) }
    var ytHeights by remember { mutableStateOf(emptyList<Int>()) }
    LaunchedEffect(player, ytH, cur) {
        val y = items.getOrNull(cur)?.takeIf { YtVideo.isYt(it.uri) } ?: return@LaunchedEffect
        val id = YtVideo.idOf(y.uri)
        YtVideo.init(ctx)
        val pos = if (player.currentPosition > 0L) player.currentPosition else prefs.resume(y.key)
        // a hot phone or battery saver: a smaller picture to begin with
        val src = YtVideo.source(id, if (ecoNow(ctx, prefs)) minOf(ytH ?: 720, 480) else ytH, prefs.playerTitle(y))
        if (src == null) { android.widget.Toast.makeText(ctx, tr("This video could not be opened", "Bu video açılamadı"), android.widget.Toast.LENGTH_LONG).show(); return@LaunchedEffect }
        player.setMediaSource(src, pos); player.prepare(); player.playWhenReady = true
        ytHeights = YtVideo.heights(id)
    }
    var speed by remember { mutableFloatStateOf(if (prefs.rememberSpeed) prefs.speed else prefs.defSpeed) }
    var rep by remember { mutableIntStateOf(prefs.repeat) }
    var shuffle by remember { mutableStateOf(false) }
    var bg by remember { mutableStateOf(prefs.bg) }
    var aspect by remember { mutableIntStateOf(prefs.aspect) }
    var orient by remember { mutableIntStateOf(prefs.orient) }
    var skinId by remember { mutableStateOf(prefs.skin) }
    var settings by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) } // bumped when an option changed, so gestures and subtitles re-read the saved values
    var remaining by remember { mutableStateOf(prefs.showRemaining) }
    var subDelay by remember { mutableLongStateOf(0L) }
    var ext by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    // the lines of the subtitle file picked or downloaded: shown by Pulse itself over the video (see SubCues.kt)
    var extCues by remember { mutableStateOf<List<SubCue>?>(null) }
    var subView by remember { mutableStateOf<androidx.media3.ui.SubtitleView?>(null) }
    // styled .ass / .ssa: a picked file as a whole script; the lines on screen of a track inside the video (null: the usual view shows them)
    var ass by remember { mutableStateOf<AssScript?>(null) }
    var assLive by remember { mutableStateOf<List<AssEvent>?>(null) }
    var second by remember { mutableStateOf<Second?>(null) }
    var abPanel by remember { mutableStateOf(false) }
    var audioDelay by remember { mutableIntStateOf(prefs.audioDelayMs) }
    val night = remember { arrayOfNulls<AutoCloseable>(1) }
    var eco by remember { mutableStateOf(ecoNow(ctx, prefs)) }
    val sk = skinOf(skinId)
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) } // two-finger pan, only while zoomed
    var panY by remember { mutableFloatStateOf(0f) }
    var hud by remember { mutableStateOf<Pair<String, String>?>(null) } // icon key, text
    var hudStamp by remember { mutableIntStateOf(0) }
    fun say(icon: String, text: String) { hud = icon to text; hudStamp++ }
    val booster = remember { arrayOfNulls<LoudnessEnhancer>(1) }
    val equalizer = remember { arrayOfNulls<Equalizer>(1) }
    var sleepAt by remember { mutableLongStateOf(0L) } // SystemClock.elapsedRealtime() deadline, 0 = off
    var sleepEnd by remember { mutableStateOf(false) } // stop after the current video
    var preview by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    fun saveResume() {
        player.currentMediaItem?.let { prefs.setResume(it.mediaId, player.currentPosition, player.duration.coerceAtLeast(0L)) }
    }
    fun applyPlayerTitle(item: VideoItem, title: String) {
        prefs.setPlayerTitle(item.key, title)
        titleRevision++
        val i = player.currentMediaItemIndex
        if (!YtVideo.isYt(item.uri) && i in 0 until player.mediaItemCount) {
            val current = player.getMediaItemAt(i)
            if (current.mediaId == item.key) {
                val metadata = current.mediaMetadata.buildUpon().setTitle(prefs.playerTitle(item)).build()
                player.replaceMediaItem(i, current.buildUpon().setMediaMetadata(metadata).build())
            }
        }
        runCatching {
            ctx.startService(
                android.content.Intent(ctx, com.umutk.pulse.extras.watchdog.VideoPlaybackService::class.java)
                    .setAction(com.umutk.pulse.extras.watchdog.VideoPlaybackService.ACT_REFRESH),
            )
        }
    }
    fun applyBoost(session: Int) {
        runCatching { booster[0]?.release() }
        booster[0] = if (prefs.boost > 0 && session != 0) runCatching { LoudnessEnhancer(session).also { it.setTargetGain(prefs.boost); it.setEnabled(true) } }.getOrNull() else null
    }
    fun applyEq(session: Int) {
        runCatching { equalizer[0]?.release() }
        equalizer[0] = if (prefs.eqOn && session != 0) runCatching {
            Equalizer(0, session).also { e ->
                val lv = prefs.eqLevels.split(',').mapNotNull { it.toIntOrNull() }
                for (b in 0 until e.numberOfBands) lv.getOrNull(b)?.let { e.setBandLevel(b.toShort(), it.toShort()) }
                e.setEnabled(true)
            }
        }.getOrNull() else null
    }
    fun applyNight(session: Int) {
        runCatching { night[0]?.close() }
        night[0] = nightEffect(session, prefs.night)
    }
    /** The new audio delay: the sound is flushed by a small step back, so it takes effect at once. */
    fun applyDelay() {
        audioDelay = prefs.audioDelayMs
        val want = if (prefs.audioDelayOn) prefs.audioDelayMs else 0
        if (want == delayFx.delayMs) return
        delayFx.delayMs = want
        val was = player.seekParameters
        player.setSeekParameters(SeekParameters.EXACT)
        player.seekTo((player.currentPosition - 300).coerceAtLeast(0L))
        player.setSeekParameters(was)
    }
    fun applyPrefs() {
        eco = ecoNow(ctx, prefs)
        if (!prefs.abOn) { AbLoop.clear(); abPanel = false }
        applyNight(player.audioSessionId); applyDelay()
        skinId = prefs.skin; bg = prefs.bg; aspect = prefs.aspect; orient = prefs.orient; rep = prefs.repeat
        player.repeatMode = when (rep) { 1 -> Player.REPEAT_MODE_ONE; 2 -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF }
        player.skipSilenceEnabled = prefs.skipSilence
        player.pauseAtEndOfMediaItems = !prefs.autoPlay
        player.setHandleAudioBecomingNoisy(prefs.pauseNoisy)
        player.setSeekParameters(if (prefs.fastSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(prefs.prefAudio.ifBlank { null }).setPreferredTextLanguages(*subLangs(prefs)).build()
        applyBoost(player.audioSessionId); applyEq(player.audioSessionId)
        rev++
    }
    /** Loads the picked subtitle file again with the saved encoding and the delay. */
    fun applySubNow(quiet: Boolean = false) {
        val e = ext ?: run { android.widget.Toast.makeText(ctx, tr("No subtitle picked", "Altyazı seçilmedi"), android.widget.Toast.LENGTH_SHORT).show(); return }
        val bytes = (if (e.first.scheme == "file") java.io.File(e.first.path!!).inputStream() else ctx.contentResolver.openInputStream(e.first))?.use { it.readBytes() }
        if (bytes == null) { android.widget.Toast.makeText(ctx, tr("The subtitle file could not be read", "Altyazı dosyası okunamadı"), android.widget.Toast.LENGTH_LONG).show(); return }
        val text = decodeSubBytes(bytes, prefs.subEnc)
        val cues = parseCues(text, e.second)
        if (cues.isEmpty()) { android.widget.Toast.makeText(ctx, tr("No subtitle lines found in that file", "Bu dosyada altyazı satırı bulunamadı"), android.widget.Toast.LENGTH_LONG).show(); return }
        ass = if (e.second.substringAfterLast('.').lowercase() in setOf("ass", "ssa") || text.contains("[Events]")) AssScript.of(text) else null
        extCues = cues
        assLive = null
        // the video's own text tracks stay quiet while this one shows
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        if (!quiet) android.widget.Toast.makeText(ctx, tr("Subtitle on", "Altyazı açıldı") + " (${cues.size})", android.widget.Toast.LENGTH_SHORT).show()
    }
    fun applySub() = runCatching { applySubNow() }.onFailure { t ->
        android.util.Log.e("PulseVideo", "subtitle", t)
        android.widget.Toast.makeText(ctx, tr("The subtitle could not be added: ", "Altyazı eklenemedi: ") + (t.message ?: t.javaClass.simpleName), android.widget.Toast.LENGTH_LONG).show()
    }.let { }

    /** Opens the subtitle kept for the video before (and its delay), unless "Off" was chosen for it. */
    fun loadSaved(v: VideoItem?) {
        second = v?.let { SecondStore.load(ctx, it.subKey) }
        if (v == null || extCues != null) return
        if (SubStore.isOff(ctx, v.subKey)) { player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build(); return }
        // kept under the name and size; one kept by an older version is found under the address and filed again
        val s = SubStore.saved(ctx, v.subKey) ?: SubStore.saved(ctx, v.key)?.also { old -> SubStore.save(ctx, v, old.first, old.second) } ?: return
        ext = s; subDelay = SubStore.delay(ctx, v.subKey)
        runCatching { applySubNow(quiet = true) }
    }
    /** A picked or downloaded subtitle: kept on the phone for this video, then shown. */
    fun adopt(u: Uri, name: String) {
        val v = items.getOrNull(cur)
        val kept = v?.let { SubStore.save(ctx, it, u, name) }
        ext = (kept ?: u) to name
        applySub(); dlg = null
    }
    fun setSecond(s2: Second?) {
        second = s2
        items.getOrNull(cur)?.let { SecondStore.save(ctx, it.subKey, s2) }
    }
    /** A file picked or downloaded as the second subtitle. */
    fun adoptSecond(u: Uri, name: String) {
        val v = items.getOrNull(cur) ?: return
        val kept = SecondStore.keepFile(ctx, v, u, name)
        if (kept == null) android.widget.Toast.makeText(ctx, tr("The subtitle file could not be read", "Altyazı dosyası okunamadı"), android.widget.Toast.LENGTH_LONG).show()
        else setSecond(Second(file = kept, name = name))
        dlg = null
    }
    // a video from a server: the subtitle file lying beside it is fetched and shown
    LaunchedEffect(cur, items) {
        val v = items.getOrNull(cur) ?: return@LaunchedEffect
        if (!NetVideo.isNet(v.uri) || !prefs.subAuto || SubStore.isOff(ctx, v.subKey) || SubStore.saved(ctx, v.subKey) != null) return@LaunchedEffect
        val beside = NetVideo.beside[v.key]?.firstOrNull() ?: return@LaunchedEffect
        val file = withContext(Dispatchers.IO) { NetVideo.fetch(ctx, v.uri.authority, beside) } ?: return@LaunchedEffect
        if (cur == items.indexOf(v) && extCues == null && dlg == null) adopt(Uri.fromFile(file), beside.name)
    }
    // the file's own styling draws the picked .ass file, unless switched off
    val styledFile = rev.let { ass.takeIf { extCues != null && prefs.assStyled && !prefs.subIgnoreStyle } }

    // the line for the moment goes to the subtitle view ten times a second; it is replaced only when it changes
    LaunchedEffect(extCues, subDelay, subView, styledFile) {
        val cues = extCues
        val v = subView ?: return@LaunchedEffect
        if (cues == null) return@LaunchedEffect
        var last = "\u0000"
        while (true) {
            val text = if (styledFile != null) "" else cueAt(cues, player.currentPosition - subDelay)
            if (text != last) {
                last = text
                v.setCues(if (text.isEmpty()) emptyList() else listOf(androidx.media3.common.text.Cue.Builder().setText(text).build().centeredForVideo()))
            }
            kotlinx.coroutines.delay(100)
        }
    }
    // subtitles that mark the spoken word (the file underlines it): the player's own view shows the line as it comes, and the line is put in again a moment later
    // with the word bold and highlighted, or with no marking (Settings > Subtitles > Spoken word)
    DisposableEffect(player, subView, prefs.subWord) {
        val v = subView
        val mode = prefs.subWord
        val l = object : androidx.media3.common.Player.Listener {
            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                if (v == null || mode == 2 || extCues != null) return
                if (cueGroup.cues.none { c -> (c.text as? android.text.Spanned)?.let { s -> s.getSpans(0, s.length, android.text.style.UnderlineSpan::class.java).isNotEmpty() } == true }) return
                val out = cueGroup.cues.map { c -> c.text.let { t -> if (t is android.text.Spanned) c.buildUpon().setText(markWord(t, mode)).build() else c } }
                v.post { v.setCues(out) }
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    // leaving the external subtitle (a new video, or a subtitle picked from the list): its last line is wiped
    LaunchedEffect(extCues) { if (extCues == null) subView?.setCues(emptyList()) }

    LaunchedEffect(player) { loadSaved(items.getOrNull(cur)) }
    LaunchedEffect(playing) {
        com.umutk.pulse.extras.keyboard.KeyboardPrefs.setVideoPlayback(ctx, "video", playing)
    }
    DisposableEffect(player) {
        onDispose {
            if (!FloatingVideo.owns(player) && act?.isInPictureInPictureMode != true) {
                com.umutk.pulse.extras.keyboard.KeyboardPrefs.setVideoPlayback(ctx, "video", false)
            }
        }
    }

    // ---- a damaged spot in the file (a torrent or a download with a broken piece): the player goes past it by itself, losing as little as it can ----
    // the jump starts small (half a second) and doubles while the same place keeps failing (up to 30 s); the seek lands on the next whole picture AFTER the damage
    // (the usual nearest-picture seek could land before it and fail again for ever)
    val mend = remember { longArrayOf(500L, -1L, 0L) } // [next jump, where the last one was, jumps for this video]
    val onPhone: (Int) -> Boolean = { i -> items.getOrNull(i)?.uri?.scheme.let { it != "http" && it != "https" && it != NetVideo.SCHEME } }
    fun jumpPast(after: Boolean) {
        val at = player.currentPosition
        if (mend[1] >= 0 && abs(at - mend[1]) < 20_000) mend[0] = (mend[0] * 2).coerceAtMost(30_000L) else mend[0] = 500L
        mend[1] = at; mend[2]++
        val dur = player.duration
        if (mend[2] > 40 || (dur > 0 && at + mend[0] >= dur - 500)) { if (player.hasNextMediaItem()) player.seekToNextMediaItem(); return }
        player.setSeekParameters(SeekParameters.NEXT_SYNC)
        if (after) player.prepare()
        player.seekTo(at + mend[0])
        player.playWhenReady = true
        android.widget.Toast.makeText(ctx, tr("Skipped a damaged part", "Bozuk bir kısım atlandı"), android.widget.Toast.LENGTH_SHORT).show()
        // the usual seek comes back once it is past
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { player.setSeekParameters(if (prefs.fastSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT) } }, 2500)
    }
    // a picture that stops while the sound goes on, or a time that stands still while it should play: both are a damaged spot too
    LaunchedEffect(player) {
        var lastPos = -1L; var still = 0L; var lastFrames = -1; var framesStill = 0L
        while (true) {
            delay(500)
            if (!onPhone(player.currentMediaItemIndex) || !player.playWhenReady || seeking) { still = 0; framesStill = 0; lastPos = -1; lastFrames = -1; continue }
            val st = player.playbackState
            val p = player.currentPosition
            still = if ((st == Player.STATE_READY || st == Player.STATE_BUFFERING) && p == lastPos) still + 500 else 0
            val c = runCatching { player.videoDecoderCounters?.also { it.ensureUpdated() }?.renderedOutputBufferCount }.getOrNull() ?: -1
            framesStill = if (c >= 0 && c == lastFrames && st == Player.STATE_READY && p > lastPos && lastPos >= 0 && vsize.width > 0) framesStill + 500 else 0
            lastPos = p; lastFrames = c
            if (still >= 3000 || framesStill >= 2500) { still = 0; framesStill = 0; jumpPast(false) }
        }
    }
    LaunchedEffect(inPip, embeddedCues, subView) {
        val target = subView ?: return@LaunchedEffect
        if (inPip && embeddedCues.isNotEmpty()) target.setCues(embeddedCues.map { it.centeredForVideo() })
    }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                embeddedCues = cueGroup.cues
                // a styled ASS track of the video: the raw lines of what is on screen, drawn by AssRender.kt
                assLive = if (prefs.assStyled && !prefs.subIgnoreStyle && extCues == null && AssCapture.selected(player.currentTracks)) {
                    val texts = cueGroup.cues.mapNotNull { it.text?.toString() }
                    val found = texts.groupingBy { it }.eachCount().map { (t, n) -> AssCapture.find(t, n) }
                    if (found.any { it.isEmpty() }) null else {
                        val at = player.currentPosition
                        val before = assLive.orEmpty()
                        found.flatten().map { e ->
                            // a sample of a video file carries its length only: it starts when it comes up
                            if (e.start > 0L) e else before.firstOrNull { it.text == e.text && it.layer == e.layer && it.end > at } ?: e.timed(at, at + (e.end - e.start))
                        }
                    }
                } else null
                if (act?.isInPictureInPictureMode != true) return
                val target = subView ?: return
                val centered = cueGroup.cues.map { it.centeredForVideo() }
                target.post { if (act?.isInPictureInPictureMode == true) target.setCues(centered) }
            }
            // a file that cannot be read or decoded at one place: past that place, not the end of the video
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val code = error.errorCode
                val damaged = code in 3000..3999 || code in 4000..4999 || (onPhone(player.currentMediaItemIndex) && code in 2000..2999 && code != androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
                if (damaged) jumpPast(true)
                else if (player.currentMediaItem?.localConfiguration?.uri?.scheme == NetVideo.SCHEME)
                    android.widget.Toast.makeText(ctx, tr("The server could not be read: ", "Sunucu okunamadı: ") + (error.cause?.message ?: error.errorCodeName), android.widget.Toast.LENGTH_LONG).show()
            }
            override fun onPlaybackStateChanged(state: Int) {
                // the last video played to its end: a sign that it is over (the picture used to stand still on the last frame with no word)
                if (state == Player.STATE_ENDED && !player.hasNextMediaItem()) android.widget.Toast.makeText(ctx, tr("Finished", "Bitti"), android.widget.Toast.LENGTH_SHORT).show()
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                // a video takes over: the music player must not keep playing underneath it
                if (isPlaying) runCatching { com.umutk.pulse.extras.music.MusicPlayerEngine.get(ctx).player.takeIf { it.isPlaying }?.pause() }
            }
            override fun onTracksChanged(t: Tracks) {
                tracks = t
                // a subtitle just added: select its text track by its label (the default pick did not always take it)
                val lbl = pendingSubLabel[0] ?: return
                for (g in t.groups) {
                    if (g.type != C.TRACK_TYPE_TEXT) continue
                    for (i in 0 until g.length) {
                        if (g.getTrackFormat(i).label != lbl || !g.isTrackSupported(i)) continue
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .addOverride(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                        pendingSubLabel[0] = null; textBefore[0] = -1; subReload[0] = false
                        android.widget.Toast.makeText(ctx, tr("Subtitle on", "Altyazı açıldı"), android.widget.Toast.LENGTH_SHORT).show()
                        return
                    }
                }
                // the label did not match: the picked file is the last text track the reload added
                val texts = t.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                if (textBefore[0] >= 0 && texts.size > textBefore[0]) {
                    val g = texts.last()
                    val idx = (0 until g.length).firstOrNull { g.isTrackSupported(it) }
                    if (idx != null) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .addOverride(TrackSelectionOverride(g.mediaTrackGroup, idx)).build()
                        pendingSubLabel[0] = null; textBefore[0] = -1; subReload[0] = false
                        android.widget.Toast.makeText(ctx, tr("Subtitle on", "Altyazı açıldı"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            override fun onVideoSizeChanged(v: VideoSize) { vsize = v }
            override fun onAudioSessionIdChanged(audioSessionId: Int) { applyBoost(audioSessionId); applyEq(audioSessionId); applyNight(audioSessionId) }
            override fun onMediaItemTransition(m: MediaItem?, reason: Int) {
                mend[0] = 500L; mend[1] = -1L; mend[2] = 0L
                cur = player.currentMediaItemIndex
                items.getOrNull(cur)?.let { prefs.addRecent(it) }
                ext = null; extCues = null; subDelay = 0L; ass = null; assLive = null; abPanel = false
                if (!AbLoop.on) player.setSeekParameters(if (prefs.fastSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
                loadSaved(items.getOrNull(cur))
                if (sleepEnd && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) { player.pause(); sleepEnd = false }
                if (!subReload[0] && (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)) {
                    m?.let { val r = prefs.resume(it.mediaId); if (r > 0) player.seekTo(r) }
                }
            }
        }
        player.addListener(l)
        items.getOrNull(cur)?.let { prefs.addRecent(it) }
        applyBoost(player.audioSessionId); applyEq(player.audioSessionId); applyNight(player.audioSessionId)
        // the system media controls (notification, lock screen, headphones) now drive this video, see VideoSessionService
        VideoSessionService.player = player
        runCatching { ctx.startService(android.content.Intent(ctx, VideoSessionService::class.java)) }
        onDispose {
            saveResume(); player.removeListener(l); runCatching { booster[0]?.release() }; runCatching { equalizer[0]?.release() }; runCatching { night[0]?.close() }
            // the mini window keeps this player (and its media session) alive: it is released when the window closes
            if (FloatingVideo.owns(player)) return@onDispose
            AbLoop.clear()
            VideoSessionService.player = null
            runCatching { ctx.stopService(android.content.Intent(ctx, VideoSessionService::class.java)) }
            player.release()
        }
    }

    // the screen stays on, the system bars hide, the options of the window return to normal on leave
    DisposableEffect(act, view, prefs.keepAwake) {
        val win = act?.window
        val ctl = win?.let { WindowCompat.getInsetsController(it, view) }
        val oldViewKeepScreenOn = view.keepScreenOn
        val keepScreenOn = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        val oldWindowKeepScreenOn = (win?.attributes?.flags ?: 0) and keepScreenOn != 0
        val oldBright = win?.attributes?.screenBrightness ?: -1f
        val oldCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 28) win?.attributes?.layoutInDisplayCutoutMode else null
        if (android.os.Build.VERSION.SDK_INT >= 28) win?.attributes = win.attributes.also {
            it.layoutInDisplayCutoutMode = if (android.os.Build.VERSION.SDK_INT >= 30)
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        view.keepScreenOn = prefs.keepAwake
        if (prefs.keepAwake) win?.addFlags(keepScreenOn)
        if (prefs.rememberBright && prefs.bright > 0f) win?.attributes = win.attributes.also { it.screenBrightness = prefs.bright }
        ctl?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctl?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            view.keepScreenOn = oldViewKeepScreenOn
            if (!oldWindowKeepScreenOn) win?.clearFlags(keepScreenOn)
            ctl?.show(WindowInsetsCompat.Type.systemBars())
            win?.attributes = win.attributes.also { it.screenBrightness = oldBright }
            if (android.os.Build.VERSION.SDK_INT >= 28 && oldCutoutMode != null) win?.attributes = win.attributes.also { it.layoutInDisplayCutoutMode = oldCutoutMode }
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (android.os.Build.VERSION.SDK_INT >= 31) runCatching { act?.setPictureInPictureParams(PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()) }
            MediaService.stop(ctx, VideoPlaybackService::class.java)
        }
    }

    // pause when the app goes away, unless PiP or the background audio option keeps it going
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, player) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP) {
                if (FloatingVideo.owns(player)) Unit // the mini window plays on above other apps
                else if (pipWas[0]) {
                    // the picture-in-picture window was closed: the video stops, background audio does not keep it going
                    pipWas[0] = false
                    player.pause()
                } else if ((android.os.Build.VERSION.SDK_INT >= 24 && act?.isInPictureInPictureMode == true)) Unit
                else if (prefs.bg) player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
                else player.pause()
                saveResume()
            } else if (e == Lifecycle.Event.ON_START) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false).build()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(player) {
        var n = 0
        while (true) {
            if (!seeking) pos = player.currentPosition
            if (sleepAt > 0 && SystemClock.elapsedRealtime() >= sleepAt) { player.pause(); sleepAt = 0L }
            dur = player.duration.coerceAtLeast(0L)
            inPip = (android.os.Build.VERSION.SDK_INT >= 24 && act?.isInPictureInPictureMode == true)
            if (inPip) pipWas[0] = true
            if (++n % 8 == 0 && player.isPlaying) saveResume()
            delay(250)
        }
    }
    // the intro: the saved one of this folder, or found by comparing this episode with the next (or previous) one
    var segs by remember { mutableStateOf<Segs?>(null) }
    // runs again when the list has loaded (the first call may have seen no items yet)
    LaunchedEffect(cur, items.size) {
        val me = items.getOrNull(cur) ?: return@LaunchedEffect
        val key = IntroCache.key(me.uri)
        val nkey = IntroCache.nameKey(me.name, me.size)
        // 1) saved IntroDB result of this episode (by its address, then by its name and size); 2) IntroDB now (intro and recap, by the show's IMDb id); 3) saved picture match; 4) a picture match now
        (IntroCache.get(ctx, key, IntroCache.DB_FILE) ?: IntroCache.get(ctx, nkey, IntroCache.DB_FILE))?.let { segs = it; return@LaunchedEffect }
        IntroSources.forFile(ctx, me.name)?.let { fromDb ->
            IntroCache.put(ctx, key, fromDb, IntroCache.DB_FILE); IntroCache.put(ctx, nkey, fromDb, IntroCache.DB_FILE)
            segs = fromDb; return@LaunchedEffect
        }
        (IntroCache.get(ctx, key, IntroCache.LOCAL_FILE) ?: IntroCache.get(ctx, nkey, IntroCache.LOCAL_FILE))?.let { segs = it; return@LaunchedEffect }
        val other = items.getOrNull(cur + 1) ?: items.getOrNull(cur - 1)
        // comparing pictures is heavy work: not on a hot or small phone, nor over the network
        if (other != null && !eco && !NetVideo.isNet(me.uri) && !smallPhone(ctx, prefs)) IntroFinder.find(ctx, me.uri, other.uri)?.let { found -> Segs(found, null).also { IntroCache.put(ctx, key, it, IntroCache.LOCAL_FILE); segs = it } }
    }
    val retriever = remember(cur) { arrayOfNulls<MediaMetadataRetriever>(1) }
    DisposableEffect(cur) { onDispose { runCatching { retriever[0]?.release() } } }
    LaunchedEffect(seeking, pos / 1000) {
        if (!seeking || !prefs.seekPreview || eco) { preview = null; return@LaunchedEffect }
        delay(150)
        preview = withContext(Dispatchers.IO) {
            runCatching {
                val u = items[cur.coerceIn(items.indices)].uri
                val r = retriever[0] ?: MediaMetadataRetriever().also {
                    if (u.scheme == "http" || u.scheme == "https") it.setDataSource(u.toString(), HashMap()) else it.setDataSource(ctx, u)
                    retriever[0] = it
                }
                val small = smallPhone(ctx, prefs)
                r.getScaledFrameAtTime(pos * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, if (small) 200 else 320, if (small) 112 else 180)?.asImageBitmap()
            }.getOrNull()
        } ?: preview
    }
    // the notification shows while the video plays (and while it plays in the background); its Stop pauses the video
    LaunchedEffect(playing, bg) { if (playing || bg) MediaService.start(ctx, VideoPlaybackService::class.java) else MediaService.stop(ctx, VideoPlaybackService::class.java) }
    LaunchedEffect(shown, playing, poke, dlg, rev) { if (shown && playing && dlg == null && prefs.ctrlTimeout > 0) { delay(prefs.ctrlTimeout.toLong()); shown = false } }
    LaunchedEffect(hudStamp) { delay(900); hud = null }
    LaunchedEffect(orient, vsize) {
        // between two videos the size is 0 for a moment (the next one is loading): the screen keeps the way it is turned, it used to turn upright and back
        if (orient == 3 && (vsize.width == 0 || vsize.height == 0)) return@LaunchedEffect
        act?.requestedOrientation = when (orient) {
            1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            2 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            3 -> if (vsize.width == 0) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else if (vsize.width >= vsize.height) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            4 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            5 -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    // PiP: the window shape follows the video, and leaving the app while playing enters it by itself
    fun pipParams(): PictureInPictureParams? {
        if (android.os.Build.VERSION.SDK_INT < 26) return null
        val b = PictureInPictureParams.Builder()
        if (android.os.Build.VERSION.SDK_INT >= 31) b.setAutoEnterEnabled(playing && !bg && prefs.autoPip)
        if (vsize.width > 0 && vsize.height > 0) {
            val r = (vsize.width.toFloat() / vsize.height).coerceIn(0.42f, 2.39f)
            b.setAspectRatio(Rational((r * 1000).roundToInt(), 1000))
        }
        // the window's own buttons act on THIS video: without them the system gave the play / pause to whatever media session was newest (the music player's song)
        runCatching {
            fun ra(id: String, icon: Int, title: String, req: Int) = android.app.RemoteAction(
                pipIcon(ctx, icon), title, title,
                android.app.PendingIntent.getBroadcast(ctx, req, android.content.Intent("com.umutk.pulse.PIP_CTL").setPackage(ctx.packageName).putExtra("c", id), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT))
            // the window's buttons: play / pause always; back and forward 10 seconds, and for a series (a list of episodes) previous and next episode as well, as many as the system's window takes
            // (five where it takes five; with three, a series keeps previous / play / next and the 10 seconds go to a single video)
            val many = items.size > 1
            val room = runCatching { act?.maxNumPictureInPictureActions ?: 3 }.getOrDefault(3)
            // Windows 11's Fluent line icons in flat white: the old framework media pictures carried a pressed / focused shade of their own (the "highlight" on the window's buttons)
            val playBtn = if (player.isPlaying) ra("pause", com.umutk.pulse.R.drawable.pip_pause, "Pause", 2) else ra("play", com.umutk.pulse.R.drawable.pip_play, "Play", 3)
            val prev = ra("prev", com.umutk.pulse.R.drawable.pip_prev, "Previous", 5)
            val next = ra("next", com.umutk.pulse.R.drawable.pip_next, "Next", 6)
            val back = ra("back", com.umutk.pulse.R.drawable.pip_back10, "-10", 1)
            val fwd = ra("fwd", com.umutk.pulse.R.drawable.pip_fwd10, "+10", 4)
            b.setActions(when {
                many && room >= 5 -> listOf(prev, back, playBtn, fwd, next)
                many -> listOf(prev, playBtn, next)
                else -> listOf(back, playBtn, fwd)
            })
        }
        return b.build()
    }
    // the window's buttons are set once per real change (play / pause, the size of the video, the list, the auto-enter rule), never again for the same state:
    // setting the same buttons over and over made them flicker and swap a moment after the window opened
    val pipSig = remember { arrayOf("") }
    fun pushPip(force: Boolean = false) {
        val sig = listOf(player.isPlaying, playing, bg, prefs.autoPip, vsize.width, vsize.height, items.size > 1).joinToString("|")
        if (!force && sig == pipSig[0]) return
        pipSig[0] = sig
        pipParams()?.let { runCatching { act?.setPictureInPictureParams(it) } }
    }
    DisposableEffect(player) {
        val rc = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context, i: android.content.Intent) {
                when (i.getStringExtra("c")) {
                    "play" -> player.play()
                    "pause" -> player.pause()
                    "back" -> player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L))
                    "fwd" -> player.seekTo(player.currentPosition + 10_000L)
                    "prev" -> player.seekToPreviousMediaItem()
                    "next" -> player.seekToNextMediaItem()
                }
                pushPip()
            }
        }
        val f = android.content.IntentFilter("com.umutk.pulse.PIP_CTL")
        if (android.os.Build.VERSION.SDK_INT >= 33) ctx.registerReceiver(rc, f, Context.RECEIVER_NOT_EXPORTED) else ctx.registerReceiver(rc, f)
        onDispose { runCatching { ctx.unregisterReceiver(rc) } }
    }
    // the window's play / pause button follows the video (a pause made elsewhere changes its icon)
    LaunchedEffect(player) {
        var last = player.isPlaying
        while (true) {
            delay(400)
            if (player.isPlaying != last) { last = player.isPlaying; pushPip() }
        }
    }

    // what each button does (the bar and the ⋮ menu both call it)
    fun runControl(id: String) {
        when (id) {
            "cc" -> dlg = "text"
            "audio" -> dlg = "audio"
            "rotate" -> { orient = (orient + 1) % 6; prefs.orient = orient; poke++; say("rotate", orientNames()[orient]) }
            "repeat" -> {
                rep = (rep + 1) % 3; prefs.repeat = rep; poke++
                player.repeatMode = when (rep) { 1 -> Player.REPEAT_MODE_ONE; 2 -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF }
                say("rotate", repeatNames()[rep])
            }
            "scale" -> { aspect = (aspect + 1) % 5; prefs.aspect = aspect; zoom = 1f; panX = 0f; panY = 0f; poke++; say("scale", aspectNames()[aspect]) }
            "speed" -> dlg = "speed"
            "sleep" -> dlg = "sleep"
            "pip" -> pipParams()?.let { pp -> runCatching { act?.enterPictureInPictureMode(pp) } }
            "lock" -> { locked = true; shown = true; poke++ }
            "settings" -> settings = true
        }
    }
    fun controlOn(id: String): Boolean = when (id) {
        "cc" -> tracks.isTypeSelected(C.TRACK_TYPE_TEXT) || extCues != null
        "repeat" -> rep != 0
        "speed" -> speed != 1f
        "sleep" -> sleepAt > 0 || sleepEnd
        else -> false
    }
    LaunchedEffect(playing, vsize, bg, rev) { pushPip() }

    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volF by remember { mutableFloatStateOf(restoreVolume(audio, prefs)) }
    var bright by remember { mutableFloatStateOf((act?.window?.attributes?.screenBrightness ?: -1f).let { if (it < 0) .5f else it }) }

    val pickSub = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u ->
        if (u != null) adopt(u, displayName(ctx, u))
    }
    val pickSecond = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { u ->
        if (u != null) adoptSecond(u, displayName(ctx, u))
    }

    /** The video goes to the mini player over the app (the library shows under it). The system's picture in picture is held back first: without the
     *  "display over other apps" permission its settings page opens, and leaving the app for it used to start picture in picture instead. */
    var backProg by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val toCorner = prefs.backMini && playing && !inPip
    fun toMini(): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= 31) runCatching { act?.setPictureInPictureParams(PictureInPictureParams.Builder().setAutoEnterEnabled(false).build()) }
        if (FloatingVideo.show(ctx, player, vsize, extCues, subDelay)) { onBack(); return true }
        return false
    }
    // Back is predictive: while the back gesture is held the video shrinks toward the corner where the mini player opens (or, with no mini player, toward the
    // middle), and lets go back to full size when the gesture is called off
    BackHandler(enabled = abPanel && !settings) { abPanel = false }
    androidx.activity.compose.PredictiveBackHandler(enabled = !settings && !abPanel) { events ->
        try {
            events.collect { e -> if (!locked) backProg = e.progress }
            if (locked) { backProg = 0f; return@PredictiveBackHandler }
            // a video that plays goes on in the mini player over the app (the library shows under it) instead of stopping when Back is pressed;
            // the system's picture in picture is only for leaving the app
            if (prefs.backMini && playing && !inPip && toMini()) { backProg = 0f; return@PredictiveBackHandler }
            backProg = 0f
            onBack()
        } catch (c: kotlin.coroutines.cancellation.CancellationException) {
            backProg = 0f
            throw c
        }
    }
    // the system's media card (notification, lock screen) shows the picture of the video: the cover goes into the item that plays
    // (a video with no cover of its own gets a frame of itself, and the card is told the length, so its bar runs: it had no picture and no time)
    LaunchedEffect(cur, player, dur > 0L) {
        val v = items.getOrNull(cur) ?: return@LaunchedEffect
        val now = player.currentMediaItem ?: return@LaunchedEffect
        if (now.mediaId != v.key) return@LaunchedEffect
        val needArt = now.mediaMetadata.artworkData == null
        val needDur = dur > 0L && now.mediaMetadata.durationMs == null
        if (!needArt && !needDur) return@LaunchedEffect
        val bytes = if (!needArt) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { coverBytes(ctx, v) ?: frameBytes(ctx, v.uri) }
        val i = player.currentMediaItemIndex
        val cur2 = player.currentMediaItem ?: return@LaunchedEffect
        if (cur2.mediaId != v.key) return@LaunchedEffect
        val md = cur2.mediaMetadata.buildUpon()
        if (bytes != null) md.setArtworkData(bytes, androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        if (needDur) md.setDurationMs(dur)
        if (bytes != null || needDur) player.replaceMediaItem(i, cur2.buildUpon().setMediaMetadata(md.build()).build())
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val step = prefs.dtapSec * 1000L

    Box(
        Modifier.fillMaxSize().graphicsLayer {
            // the back gesture's shrink (see PredictiveBackHandler above)
            val p = backProg
            if (p > 0f) {
                val k = 1f - (if (toCorner) .62f else .12f) * p
                scaleX = k; scaleY = k
                transformOrigin = if (toCorner) androidx.compose.ui.graphics.TransformOrigin(.94f, .38f) else androidx.compose.ui.graphics.TransformOrigin.Center
                shape = RoundedCornerShape((28 * p).dp); clip = true
            }
        }.background(Color.Black).focusRequester(focus).focusable().onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) false
            else when (e.key) {
                Key.Spacebar, Key.MediaPlayPause, Key.DirectionCenter, Key.Enter -> { if (player.isPlaying) player.pause() else player.play(); shown = true; poke++; true }
                Key.DirectionRight -> { player.seekTo(player.currentPosition + step); say("play", "+${prefs.dtapSec}s"); true }
                Key.DirectionLeft -> { player.seekTo((player.currentPosition - step).coerceAtLeast(0)); say("back", "-${prefs.dtapSec}s"); true }
                Key.MediaNext -> { player.seekToNextMediaItem(); true }
                Key.MediaPrevious -> { player.seekToPreviousMediaItem(); true }
                else -> false
            }
        },
    ) {
        val shape = when (aspect) { 3 -> Modifier.align(Alignment.Center).aspectRatio(16f / 9f); 4 -> Modifier.align(Alignment.Center).aspectRatio(4f / 3f); else -> Modifier.fillMaxSize() }
        // the screen's turn (and size) as Compose sees it: when the phone turns, the subtitles take the size of that side at once (they kept the upright size until the next turn)
        val conf = androidx.compose.ui.platform.LocalConfiguration.current
        val landscape = conf.screenWidthDp > conf.screenHeightDp
        Box(shape.graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = panX; translationY = panY }) {
            AndroidView(
                factory = { PlayerView(it).apply { useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER) } },
                update = {
                    it.player = player
                    it.subtitleView?.visibility = if (assLive != null) android.view.View.INVISIBLE else android.view.View.VISIBLE
                    it.resizeMode = when (aspect) { 1, 3, 4 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; 2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                    if (subView !== it.subtitleView) subView = it.subtitleView
                    rev.let { _ ->
                        it.subtitleView?.apply {
                            applySubPrefs(prefs, inPip, landscape)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            val picture = if (vsize.width > 0 && vsize.height > 0) vsize.width * vsize.pixelWidthHeightRatio / vsize.height else 0f
            val script = styledFile
            val live = assLive
            if (script != null) AssOverlay({ t -> script.active(t) }, { player.currentPosition - subDelay }, picture, aspect, eco, script)
            else if (live != null) AssOverlay({ live }, { player.currentPosition }, picture, aspect, eco, live)
        }

        // touch layer: taps outside, drags, pinch and hold inside (the inner pointerInput consumes first)
        Box(
            Modifier.fillMaxSize()
                .pointerInput(locked, rev) {
                    // several double taps in a row: the label counts the whole jump (+10s, +20s, +30s ...), not the last one only
                    var burstAt = 0L; var burstSum = 0; var burstFwd = true
                    val onDt: (Offset) -> Unit = { o ->
                        if (!locked) {
                            val f = o.x / size.width
                            val seekOk = prefs.dtap == 1 || prefs.dtap == 3
                            when {
                                f < .33f && seekOk -> {
                                    player.seekTo((player.currentPosition - step).coerceAtLeast(0))
                                    val now = android.os.SystemClock.uptimeMillis(); burstSum = if (now - burstAt < 1200 && !burstFwd) burstSum + prefs.dtapSec else prefs.dtapSec; burstAt = now; burstFwd = false
                                    say("back", "-${burstSum}s")
                                }
                                f > .66f && seekOk -> {
                                    player.seekTo(player.currentPosition + step)
                                    val now = android.os.SystemClock.uptimeMillis(); burstSum = if (now - burstAt < 1200 && burstFwd) burstSum + prefs.dtapSec else prefs.dtapSec; burstAt = now; burstFwd = true
                                    say("play", "+${burstSum}s")
                                }
                                prefs.dtap >= 2 -> if (player.isPlaying) player.pause() else player.play()
                            }
                        }
                    }
                    detectTapGestures(onTap = { shown = !shown }, onDoubleTap = if (prefs.dtap == 0) null else onDt)
                }
                .pointerInput(locked, rev) {
                    if (locked) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        // the dead zone on both edges: a touch that starts there does nothing here (the system edge swipe is not a seek or a volume change)
                        val edge = prefs.edgeDead.dp.toPx()
                        if (edge > 0f && (down.position.x < edge || down.position.x > w - edge)) { waitForUpOrCancellation(); return@awaitEachGesture }
                        val slop = viewConfiguration.touchSlop * 2
                        var mode = 0 // 1 seek, 2 brightness, 3 volume, 4 pinch, -1 off
                        var tx = 0f
                        var ty = 0f
                        var held = false
                        val start = player.currentPosition
                        var target = start
                        while (true) {
                            val ev = if (mode == 0 && !held && prefs.gestLong) withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { awaitPointerEvent() } else awaitPointerEvent()
                            if (ev == null) {
                                held = true; player.setPlaybackSpeed(prefs.lpSpeed); say("speed", speedName(prefs.lpSpeed))
                                continue
                            }
                            if (ev.changes.count { it.pressed } >= 2) {
                                if (prefs.gestZoom && !held) {
                                    mode = 4
                                    val z = ev.calculateZoom()
                                    zoom = (zoom * z).coerceIn(1f, 4f)
                                    if (zoom == 1f) { panX = 0f; panY = 0f } else { val p = ev.calculatePan(); panX += p.x; panY += p.y }
                                    if (z != 1f) say("scale", "${(zoom * 100).roundToInt()}%")
                                    ev.changes.forEach { it.consume() }
                                }
                            } else if ((mode in 0..3 || mode == 5) && !held) {
                                val c = ev.changes.first()
                                val d = c.position - c.previousPosition
                                tx += d.x; ty += d.y
                                if (mode == 0 && hypot(tx, ty) > slop) {
                                    mode = if (abs(tx) > abs(ty)) (if (prefs.gestSeek) 1 else -1)
                                    // the middle fifth of the screen has no brightness or volume: a pull down there (or from the top edge) sends the video to the small window, where it goes on playing
                                    else if (down.position.x in w * .4f..w * .6f) (if (ty > 0f) 5 else -1)
                                    else if (down.position.y < h * .14f && ty > 0f && prefs.backMini) 5
                                    // brightness on the left side, volume on the right
                                    else if (down.position.x < w * .4f) (if (prefs.gestBright) 2 else -1)
                                    else (if (prefs.gestVol) 3 else -1)
                                }
                                when (mode) {
                                    1 -> {
                                        target = (start + tx / w * prefs.seekSens * 1000).toLong().coerceIn(0, dur.coerceAtLeast(1))
                                        say("play", clock(target) + " (" + (if (target >= start) "+" else "-") + abs(target - start) / 1000 + "s)")
                                    }
                                    2 -> {
                                        bright = (bright - d.y / h * 1.2f * prefs.gestSens / 100f).coerceIn(.01f, 1f)
                                        act?.window?.let { win -> win.attributes = win.attributes.also { it.screenBrightness = bright } }
                                        say("light", "${(bright * 100).roundToInt()}%")
                                    }
                                    3 -> {
                                        volF = (volF - d.y / h * maxVol * 1.2f * prefs.gestSens / 100f).coerceIn(0f, maxVol.toFloat())
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, volF.roundToInt(), 0)
                                        say("volume", "${(volF / maxVol * 100).roundToInt()}%")
                                    }
                                }
                                if (mode > 0) c.consume()
                            }
                            if (ev.changes.none { it.pressed }) break
                        }
                        if (held) player.setPlaybackSpeed(speed)
                        // a swipe shorter than 3 seconds is a slip of the finger: the video goes on from where it was
                        if (mode == 1 && abs(target - start) >= 3000) player.seekTo(target)
                        if (mode == 2 && prefs.rememberBright) prefs.bright = bright
                        // the mini player over the app, not the system's picture in picture: the library stays in sight under it
                        if (mode == 5 && ty > h * .15f && !inPip) toMini()
                    }
                },
        )

        VideoExtras(player, prefs, act, rev)
        // a hot phone or battery saver: a smaller picture where there is a choice, 60 Hz, no HDR, slower redraws; looked at every ten seconds
        LaunchedEffect(Unit) { while (true) { delay(10_000); eco = ecoNow(ctx, prefs) } }
        var wasEco by remember { mutableStateOf(false) }
        LaunchedEffect(eco, rev) {
            if (!eco && !wasEco) return@LaunchedEffect
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setMaxVideoSize(if (eco) 1280 else Int.MAX_VALUE, if (eco) 720 else Int.MAX_VALUE).build()
            act?.window?.let { win ->
                win.attributes = win.attributes.also { it.preferredRefreshRate = if (eco) 60f else 0f }
                if (android.os.Build.VERSION.SDK_INT >= 26) win.colorMode = if (!eco && prefs.hdrOut) ActivityInfo.COLOR_MODE_HDR else ActivityInfo.COLOR_MODE_DEFAULT
            }
            if (eco && !wasEco) say("battery", tr("Lighter playback", "Hafif oynatma"))
            wasEco = eco
        }
        DisposableEffect(act) { onDispose { act?.window?.let { win -> win.attributes = win.attributes.also { it.preferredRefreshRate = 0f } } } }
        second?.takeIf { prefs.dualSubs && !inPip }?.let {
            SecondSubLayer(player, it, prefs, eco, items.getOrNull(cur)?.uri?.scheme?.startsWith("http") == true, Modifier.align(Alignment.TopCenter).padding(top = 56.dp))
        }
        if (!inPip) VideoStatus(prefs, rev, Modifier.align(Alignment.TopEnd).padding(top = 56.dp, end = 12.dp))
        // skip the opening and the "previously on" recap: a button shows while one of them plays and jumps to its end
        // the skip button: on the play build every third skip waits for a short rewarded ad; the other skips and the other builds are at once
        val skipGate = rememberAdGate(tr("Skip with an ad", "Reklam izleyerek atla"), tr("Watch a short ad to skip this part.", "Bu bölümü atlamak için kısa bir reklam izle."), pass = false)
        var skipCount by remember { mutableIntStateOf(0) }
        segs?.let { sg ->
            // a segment whose button already ran out is not shown again
            val hit = listOf(sg.intro to tr("Skip intro", "İntroyu geç"), sg.recap to tr("Skip recap", "Özeti geç"))
                .firstOrNull { (r, _) -> r != null && pos >= r.first && pos < r.last && r.first !in skipGone }
            if (!inPip && hit != null) {
                val range = hit.first!!
                SkipPill(
                    text = hit.second,
                    startKey = range.first,
                    onTap = {
                        skipCount++
                        if (skipCount % 3 == 0) skipGate { player.seekTo(range.last + 1) } else player.seekTo(range.last + 1)
                    },
                    onTimeout = { skipGone = skipGone + range.first },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 64.dp, bottom = 84.dp),
                )
            }
        }
        // the very end of an episode (its last 20 seconds; 90 came up while the episode was still going): a pill takes the next one at once, and it stays
        // up until the end (20 s) instead of going after 5
        if (!inPip && items.size > 1 && cur < items.size - 1 && dur > 0L && dur - pos in 500L..20_000L && (-1L - cur) !in skipGone) {
            SkipPill(
                text = tr("Next episode", "Sonraki bölüm"),
                startKey = -1L - cur,
                onTap = { player.seekToNextMediaItem() },
                onTimeout = { skipGone = skipGone + (-1L - cur) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 64.dp, bottom = 84.dp),
                durationMs = 20_000,
            )
        }
        hud?.let { (icon, text) ->
            Row(Modifier.align(Alignment.Center).background(Color(0x99000000), RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(icon, Color.White, 22.dp)
                Spacer(Modifier.width(8.dp))
                Text(text, color = Color.White, fontSize = 16.sp)
            }
        }

        if (seeking) preview?.let { Image(it, null, Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp).size(160.dp, 90.dp).background(Color.Black, RoundedCornerShape(6.dp))) }

        if (locked && shown && !inPip) {
            Box(Modifier.align(Alignment.CenterStart).padding(16.dp).size(48.dp).background(Color(0x99000000), RoundedCornerShape(24.dp)).clickable { locked = false; poke++ }, contentAlignment = Alignment.Center) {
                LockGlyph(Look.accent.copy(alpha = 1f))
            }
        }

        if (!locked && shown && !inPip && !abPanel) {
            val fg = sk.fg; val tf = sk.topFg
            Row(
                // empty bar areas take the tap, so it does not reach the video and hide the bar
                Modifier.align(Alignment.TopCenter).fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent))).background(sk.top).pointerInput(Unit) { detectTapGestures {} }.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkinBtn(sk, onBack) { PIcon("back", tf, 24.dp) }
                Text(
                    currentTitle,
                    Modifier.weight(1f).then(com.umutk.pulse.nameMarquee()), color = tf, fontSize = 15.sp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                )
                SkinBtn(sk, { dlg = "more" }) { com.umutk.pulse.extras.ui.TIcon("more", tf, 22.dp, sk.icons) }
            }
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    val many = items.size > 1
                    VBtn({ if (many) player.seekToPreviousMediaItem() else player.seekTo((player.currentPosition - step).coerceAtLeast(0)); poke++ }) { if (many) com.umutk.pulse.extras.ui.TIcon("prev", Color.White, 26.dp, sk.icons) else Tag("-${prefs.dtapSec}", false, Color.White) }
                    Box(Modifier.size(68.dp).background(Color(0x66000000), RoundedCornerShape(34.dp)).clickable { if (player.isPlaying) player.pause() else player.play(); poke++ }, contentAlignment = Alignment.Center) {
                        com.umutk.pulse.extras.ui.TIcon(if (playing) "pause" else "play", Color.White, 40.dp, sk.icons)
                    }
                    VBtn({ if (many) player.seekToNextMediaItem() else player.seekTo(player.currentPosition + step); poke++ }) { if (many) com.umutk.pulse.extras.ui.TIcon("next", Color.White, 26.dp, sk.icons) else Tag("+${prefs.dtapSec}", false, Color.White) }
                }
            // the bottom bar is a see-through black fade over the picture, whatever the skin (the skin colour used to cover it)
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))).pointerInput(Unit) { detectTapGestures {} }.then(if (sk.bevel) Modifier.bevel(true) else Modifier).padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(clock(pos), color = fg, fontSize = 12.sp)
                    SkinSeek(pos.toFloat(), dur.toFloat(), sk, { seeking = true; pos = it.toLong(); poke++ }, { seeking = false; player.seekTo(pos) }, Modifier.weight(1f).padding(horizontal = 8.dp), knob = if (eco) "skin" else prefs.seekKnob)
                    Text(if (remaining) "-" + clock(dur - pos) else clock(dur), Modifier.clickable { remaining = !remaining; prefs.showRemaining = remaining }, color = fg, fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    barList(prefs.barButtons).forEach { id -> SkinBtn(sk, { runControl(id) }) { ControlGlyph(id, fg, sk, controlOn(id)) } }
                }
            }
        }
        if (abPanel && !locked && !inPip) AbPanel(player, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp)) {
            abPanel = false
            if (!AbLoop.on) player.setSeekParameters(if (prefs.fastSeek) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
        }
        if (settings) VideoSettings(prefs, { settings = false }) { applyPrefs() }
    }

    when (dlg) {
        "speed" -> VideoSpeedDialog(speed, prefs.speedMin, prefs.speedMax, prefs.rememberSpeed, { on -> prefs.rememberSpeed = on; if (on) prefs.speed = speed }, { dlg = null }) { v ->
            speed = v; player.setPlaybackSpeed(v); if (prefs.rememberSpeed) prefs.speed = v
        }
        "audio" -> {
            val rows = trackRows(tracks, C.TRACK_TYPE_AUDIO)
            var skip by remember { mutableStateOf(prefs.skipSilence) }
            val w = LocalWindowLook.current
            PickDialog(tr("Audio", "Ses"), rows.map { it.label to it.selected }, { dlg = null },
                extra = {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("volume", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Skip silence", "Sessizliği atla"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                        PSwitch(skip, { skip = it; prefs.skipSilence = it; player.skipSilenceEnabled = it })
                    }
                    Row(Modifier.fillMaxWidth().clickable { dlg = "boost" }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("volume", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Volume boost", "Ses artırma"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                        Text(if (prefs.boost == 0) tr("Off", "Kapalı") else "+${prefs.boost / 100} dB", color = w.sub, fontSize = 13.sp)
                    }
                    if (nightSupported()) Row(Modifier.fillMaxWidth().clickable { dlg = "night" }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("sleep", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Night mode", "Gece modu"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                        Text(nightNames()[prefs.night.coerceIn(0, 2)], color = w.sub, fontSize = 13.sp)
                    }
                    if (prefs.audioDelayOn) {
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("timer", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text(tr("Audio delay", "Ses gecikmesi"), Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                            Text(delayText(audioDelay), color = w.sub, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-500, -50, 0, 50, 500).forEach { step ->
                                PButton(if (step == 0) "0" else "%+d".format(step), compact = true) {
                                    prefs.audioDelayMs = if (step == 0) 0 else (prefs.audioDelayMs + step).coerceIn(-AUDIO_DELAY_MAX, AUDIO_DELAY_MAX)
                                    applyDelay()
                                }
                            }
                        }
                    }
                },
            ) { i ->
                val r = rows[i]
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .addOverride(TrackSelectionOverride(r.group.mediaTrackGroup, r.idx)).build()
                if (prefs.rememberSel) r.lang?.let { prefs.prefAudio = it }
                dlg = null
            }
        }
        "sleep" -> SleepDialog(
            minutes = sleepAt.let { if (it > 0L) ((it - SystemClock.elapsedRealtime()) / 60_000L + 1).toInt().coerceIn(1, 120) else 0 },
            endOfVideo = sleepEnd,
            onSet = { m, end ->
                sleepEnd = end
                sleepAt = if (!end && m > 0) SystemClock.elapsedRealtime() + m * 60_000L else 0L
                dlg = null
            },
            onDismiss = { dlg = null },
        )
        "night" -> PickDialog(tr("Night mode", "Gece modu"), nightNames().mapIndexed { i, n -> n to (i == prefs.night) }, { dlg = null }) { i ->
            prefs.night = i; applyNight(player.audioSessionId); dlg = null
        }
        "sub2" -> SecondSubDialog(
            trackRows(tracks, C.TRACK_TYPE_TEXT).map { it.label }.takeUnless { items.getOrNull(cur)?.uri?.let(YtVideo::isYt) == true }.orEmpty(), second,
            { setSecond(it) }, { pickSecond.launch(arrayOf("*/*")) }, { dlg = "osub2" }, { dlg = null },
        )
        "osub2" -> OnlineSubsDialog(ctx, items.getOrNull(cur)?.name.orEmpty(), { u, name -> adoptSecond(u, name) }) { dlg = null }
        "tv" -> items.getOrNull(cur)?.let { v ->
            TvDialog(
                v.uri, v.name, prefs.playerTitle(v), player.currentPosition, ext?.first?.takeIf { it.scheme == "file" && extCues != null },
                onSent = { player.pause() },
                onBack = { at -> if (at > 0) player.seekTo(at); player.play(); dlg = null },
                onMirror = { dlg = "cast" }, onDismiss = { dlg = null },
            )
        }
        "eq" -> EqDialog(prefs, equalizer[0], sk, { applyEq(player.audioSessionId) }) { dlg = null }
        "boost" -> {
            val boosts = listOf(0, 300, 600, 900, 1200, 1500)
            PickDialog(tr("Volume boost", "Ses artırma"), boosts.map { (if (it == 0) tr("Off", "Kapalı") else "+${it / 100} dB") to (it == prefs.boost) }, { dlg = null }) { i ->
                prefs.boost = boosts[i]; applyBoost(player.audioSessionId); dlg = null
            }
        }
        "text" -> {
            val rows = trackRows(tracks, C.TRACK_TYPE_TEXT)
            val key = items.getOrNull(cur)?.subKey
            SubMenu(
                prefs, rows.map { it.label to it.selected }, off = extCues == null && rows.none { it.selected }, extName = ext?.second.takeIf { extCues != null }?.let { n -> if (key != null && SubStore.saved(ctx, key) != null) n + "  ·  " + tr("saved", "kayıtlı") else n }, delayMs = subDelay,
                onChoose = { i ->
                    extCues = null; ext = null; key?.let { SubStore.forget(ctx, it) }
                    // the choice is made on the tracks the player has now: the list above can be from before a subtitle reload, and its groups then match nothing
                    val live = trackRows(player.currentTracks, C.TRACK_TYPE_TEXT)
                    val want = rows[i]
                    val r = live.firstOrNull { it.label == want.label } ?: live.getOrNull(i)
                    if (r != null) {
                        if (prefs.rememberSel) r.lang?.let { prefs.prefSub = it }
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .addOverride(TrackSelectionOverride(r.group.mediaTrackGroup, r.idx)).build()
                    }
                    rev++
                },
                onOff = {
                    extCues = null; ext = null; key?.let { SubStore.setOff(ctx, it, true) }
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                    rev++
                },
                onFile = { pickSub.launch(arrayOf("*/*")) }, onSearch = { dlg = "osub" },
                onDelay = { subDelay = it; key?.let { k -> SubStore.setDelay(ctx, k, it) } },
                onStyle = { rev++ }, onEnc = { dlg = "enc" }, onDismiss = { dlg = null },
                second = second?.let { x -> if (x.track >= 0) rows.getOrNull(x.track)?.label ?: "#${x.track + 1}" else x.name },
                onSecond = if (prefs.dualSubs) ({ dlg = "sub2" }) else null,
            )
        }
        "osub" -> OnlineSubsDialog(ctx, items.getOrNull(cur)?.name.orEmpty(), { u, name -> adopt(u, name) }) { dlg = null }
        "subopt" -> { dlg = "text" }
        "enc" -> PickDialog(tr("Encoding", "Kodlama"), encodings.map { it to (it == prefs.subEnc) }, { dlg = "text" }) { i -> prefs.subEnc = encodings[i]; if (ext != null) applySub(); dlg = "text" }
        "more" -> {
            // only what the bottom bar does not already do (speed, repeat and the sleep timer have their own buttons there)
            val moreItems = CONTROL_IDS.filter { it !in barList(prefs.barButtons) }.map { MoreItem("ctl_$it", "", controlName(it), "") } + listOf(
                MoreItem("mini", "pip", tr("Mini window", "Mini pencere"), "", androidx.compose.material.icons.Icons.Outlined.PictureInPictureAlt),
            ) + (if (com.umutk.pulse.BuildConfig.APP_CORE) listOf(MoreItem("studio", "edit", tr("Edit in Studio", "Studio'da düzenle"), "")) else emptyList()) + (if (ytHeights.isNotEmpty()) listOf(MoreItem("quality", "", tr("Quality", "Kalite"), "${ytH ?: 720}p", androidx.compose.material.icons.Icons.Outlined.HighQuality)) else emptyList()) + listOf(
                MoreItem("shuffle", "sort", tr("Shuffle", "Karıştır"), if (shuffle) tr("On", "Açık") else tr("Off", "Kapalı"), androidx.compose.material.icons.Icons.Outlined.Shuffle),
                MoreItem("bg", "volume", tr("Background audio", "Arka plan sesi"), if (bg) tr("On", "Açık") else tr("Off", "Kapalı"), androidx.compose.material.icons.Icons.Outlined.Headphones),
                MoreItem("ab", "restore", tr("A-B repeat", "A-B tekrar"), if (AbLoop.on) tr("On", "Açık") else ""),
                MoreItem("eq", "tune", tr("Equalizer", "Ekolayzır"), "", androidx.compose.material.icons.Icons.Outlined.GraphicEq),
                if (prefs.tvSend) MoreItem("cast", "video", tr("Send to TV", "Televizyona gönder"), if (TvCast.device != null) tr("On", "Açık") else "")
                else MoreItem("cast", "phone", tr("Cast", "Yansıt"), "", androidx.compose.material.icons.Icons.Outlined.Cast),
                MoreItem("info", "info", tr("Info", "Bilgi"), "", androidx.compose.material.icons.Icons.Outlined.Info),
                MoreItem("edit_title", "edit", tr("Edit title", "Başlığı düzenle"), ""),
                MoreItem("share", "share", tr("Share", "Paylaş"), "", androidx.compose.material.icons.Icons.Outlined.Share),
            ) + listOf(
                MoreItem("zoom", "scale", tr("Reset zoom", "Yakınlaştırmayı sıfırla"), "", androidx.compose.material.icons.Icons.Outlined.ZoomOutMap),
            )
            MoreSheet(moreItems.filter { it.key != "ab" || prefs.abOn }, { dlg = null }, sk, prefs.moreAt == 1) { key ->
                dlg = null
                when (key) {
                    // the video goes to the mini window above other apps and this screen closes; the window keeps playing
                    "mini" -> toMini()
                    "quality" -> dlg = "quality"
                    "shuffle" -> { shuffle = !shuffle; player.shuffleModeEnabled = shuffle }
                    "bg" -> { bg = !bg; prefs.bg = bg }
                    "eq" -> dlg = "eq"
                    // the phone's own cast picker (Smart View on Samsung, Cast on other phones): it mirrors the screen to a TV or a receiver; the video itself is not handed over
                    "cast" -> dlg = if (prefs.tvSend) "tv" else "cast"
                    "ab" -> { abPanel = true; shown = false }
                    "info" -> dlg = "info"
                    "edit_title" -> editTitleFor = items.getOrNull(cur)
                    "share" -> items.getOrNull(cur)?.let { shareVideo(ctx, it) }
                    "studio" -> items.getOrNull(cur)?.let { com.umutk.pulse.extras.studio.studioLaunch(ctx, it.uri) }
                    "zoom" -> { zoom = 1f; panX = 0f; panY = 0f }
                    else -> if (key.startsWith("ctl_")) runControl(key.removePrefix("ctl_"))
                }
            }
        }
        "quality" -> PickDialog(tr("Quality", "Kalite"), ytHeights.map { "${it}p" to (it == (ytH ?: 720)) }, { dlg = null }) { i ->
            ytH = ytHeights[i]; prefs.ytHeight = ytHeights[i]; dlg = null
        }
        "cast" -> LaunchedEffect(Unit) {
            // the phone's own cast picker (Smart View on Samsung, Cast on other phones): it mirrors the screen to a TV or a receiver; the video itself is not handed over
            val tryIntents = listOf(android.content.Intent("android.settings.CAST_SETTINGS"), android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS))
            val ok = tryIntents.any { it0 -> runCatching { ctx.startActivity(it0.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
            if (!ok) android.widget.Toast.makeText(ctx, tr("This phone has no screen cast setting", "Bu telefonda ekran yansıtma ayarı yok"), android.widget.Toast.LENGTH_LONG).show()
            dlg = null
        }
        "info" -> items.getOrNull(cur)?.let { FileInfoDialog(it.copy(durMs = if (dur > 0) dur else it.durMs, w = if (vsize.width > 0) vsize.width else it.w, h = if (vsize.height > 0) vsize.height else it.h), liveRows(tracks)) { dlg = null } }
    }
    editTitleFor?.let { item ->
        TextDialog(tr("Edit player title", "Oynatıcı başlığını düzenle"), prefs.playerTitle(item), { editTitleFor = null }) { title ->
            applyPlayerTitle(item, title)
            editTitleFor = null
        }
    }
}

/** Subtitle style and delay in the look's window. */
@Composable
private fun SubOptions(p: VideoPrefs, delayMs: Long, hasExt: Boolean, onDelay: (Long) -> Unit, onStyle: () -> Unit, onEnc: () -> Unit, onDismiss: () -> Unit) {
    val w = LocalWindowLook.current
    var rev by remember { mutableIntStateOf(0) }
    rev.let { }
    @Composable fun sw(label: String, on: Boolean, set: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = w.text, fontSize = 14.sp); PSwitch(on, { set(it); rev++; onStyle() })
        }
    }
    @Composable fun stepper(label: String, value: String, minus: () -> Unit, plus: () -> Unit) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), color = w.text, fontSize = 14.sp)
            PButton("-", compact = true, onClick = minus); Text(value, Modifier.width(72.dp), color = w.text, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center); PButton("+", compact = true, onClick = plus)
        }
    }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.Black,
        title = { Text(tr("Subtitles", "Altyazı"), color = w.text) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                if (hasExt) stepper(tr("Delay", "Gecikme"), "%+d ms".format(delayMs), { onDelay(delayMs - 100); rev++ }, { onDelay(delayMs + 100); rev++ })
                stepper(tr("Size", "Boyut"), "${p.subSize}", { p.subSize = (p.subSize - 2).coerceAtLeast(18); rev++; onStyle() }, { p.subSize = (p.subSize + 2).coerceAtMost(72); rev++; onStyle() })
                sw(tr("Bold", "Kalın"), p.subBold) { p.subBold = it }
                sw(tr("Background", "Arka plan"), p.subBg) { p.subBg = it }
                sw(tr("Outline", "Kenar"), p.subEdge) { p.subEdge = it }
                Row(Modifier.fillMaxWidth().clickable(onClick = onEnc).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Encoding", "Kodlama"), Modifier.weight(1f), color = w.text, fontSize = 14.sp); Text(p.subEnc, color = w.sub, fontSize = 13.sp)
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), icon = androidx.compose.material.icons.Icons.Outlined.Check, onClick = onDismiss) },
    )
}

/** One line of the More sheet: its key, its icon, its name and, for a switch, its state. */
/** The underlined (spoken) word of a karaoke subtitle line: bold with a soft highlight (mode 1) or with no marking (mode 0). */
private fun markWord(t: android.text.Spanned, mode: Int): CharSequence {
    val b = android.text.SpannableStringBuilder(t)
    b.getSpans(0, b.length, android.text.style.UnderlineSpan::class.java).forEach { u ->
        val s = b.getSpanStart(u); val e = b.getSpanEnd(u)
        b.removeSpan(u)
        if (mode == 1 && s < e) {
            b.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), s, e, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            b.setSpan(android.text.style.ForegroundColorSpan(0xFFFFD54F.toInt()), s, e, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    return b
}

private class MoreItem(val key: String, val icon: String, val name: String, val state: String, val vec: androidx.compose.ui.graphics.vector.ImageVector? = null)

/**
 * The More menu: one column under the three-dot button (top right). Every row has the same height; a state (On / Off) sits at the end.
 */
/** A skip button whose white fill runs across the whole button, edge to edge, over [durationMs]; a tap skips, and when it is full the button closes. */
@Composable
private fun SkipPill(text: String, startKey: Long, onTap: () -> Unit, onTimeout: () -> Unit, modifier: Modifier = Modifier, durationMs: Int = 5000) {
    val fill = remember(startKey) { Animatable(0f) }
    val currentTimeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(startKey) {
        fill.animateTo(1f, tween(durationMs, easing = LinearEasing))
        currentTimeout()
    }
    // the padding sits on the text, not on the button: the fill is as tall and as wide as the button itself
    Box(modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x66FFFFFF)).clickable { onTap() }) {
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fill.value).background(Color(0xF2FFFFFF)))
        }
        Text(text, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun MoreSheet(items: List<MoreItem>, onDismiss: () -> Unit, sk: VSkin, bottomLeft: Boolean = false, onPick: (String) -> Unit) {
    val d = LocalDensity.current
    val dx = with(d) { (if (bottomLeft) 12 else -12).dp.roundToPx() }
    val dy = with(d) { (if (bottomLeft) -96 else 52).dp.roundToPx() }
    Popup(alignment = if (bottomLeft) Alignment.BottomStart else Alignment.TopEnd, offset = IntOffset(dx, dy), onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        // never taller than the screen (sideways it was cut off at the bottom, Studio included): the list scrolls
        val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - (if (bottomLeft) 120 else 76)).coerceAtLeast(160).dp
        Column(Modifier.width(230.dp).heightIn(max = maxH).clip(RoundedCornerShape(14.dp)).background(Color.Black).border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(14.dp))
            .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(6.dp)) {
            val edit = com.umutk.pulse.extras.ui.rememberMenuEdit("video")
            val row: @Composable (MoreItem) -> Unit = { item ->
                val closed = item.key in edit.hidden
                Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(10.dp))
                    .combinedClickable(onLongClick = { edit.editing = true }) { if (edit.editing) edit.toggle(item.key) else onPick(item.key) }
                    .alpha(if (closed) .55f else 1f).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (item.key.startsWith("ctl_")) ControlGlyph(item.key.removePrefix("ctl_"), Color.White, sk, false)
                    else if (item.vec != null && com.umutk.pulse.T.material) androidx.compose.material3.Icon(item.vec, null, Modifier.size(22.dp), tint = Color.White)
                    else PIcon(item.icon, Color.White, 22.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(item.name, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (edit.editing) com.umutk.pulse.extras.ui.MenuEye(closed, Color.White)
                    else if (item.state.isNotEmpty()) Text(item.state, color = Color(0xFFB0B0B0), fontSize = 11.sp, maxLines = 1)
                }
            }
            val away = edit.putAway(items) { it.key }
            edit.shown(items) { it.key }.forEach { row(it) }
            com.umutk.pulse.extras.ui.MenuEditBar(edit, away.size, Color.White)
            if (edit.editing || edit.showHidden) away.forEach { row(it) }
        }
    }
}

/** A list of radio rows in the look's own window. */
/** Sleep timer: a slider from off to 120 minutes, and a switch for "stop at the end of this video". */
@Composable
private fun SleepDialog(minutes: Int, endOfVideo: Boolean, onSet: (Int, Boolean) -> Unit, onDismiss: () -> Unit) {
    val w = LocalWindowLook.current
    var m by remember { mutableFloatStateOf(minutes.toFloat()) }
    var end by remember { mutableStateOf(endOfVideo) }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.Black,
        title = { Text(tr("Sleep timer", "Uyku zamanlayıcı"), color = w.text) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (end) tr("End of video", "Video sonu") else if (m < 1f) tr("Off", "Kapalı") else "${m.roundToInt()} min",
                    color = w.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                PSlider(m, { m = it; end = false }, 0f..120f, modifier = Modifier.fillMaxWidth()) { }
                Row(Modifier.fillMaxWidth().clickable { end = !end; if (end) m = 0f }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PCheck(end, { v -> end = v; if (v) m = 0f })
                    Spacer(Modifier.width(8.dp))
                    Text(tr("End of video", "Video sonu"), color = w.text, fontSize = 14.sp)
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), icon = androidx.compose.material.icons.Icons.Outlined.Check) { onSet(m.roundToInt(), end) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), icon = androidx.compose.material.icons.Icons.Outlined.Close, onClick = onDismiss) },
    )
}

@Composable
internal fun PickDialog(title: String, rows: List<Pair<String, Boolean>>, onDismiss: () -> Unit, extra: (@Composable () -> Unit)? = null, onPick: (Int) -> Unit) {
    val w = LocalWindowLook.current
    WinAlert(
        onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.Black,
        title = { Text(title, color = w.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                rows.forEachIndexed { i, (label, on) ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(i) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(on) { onPick(i) }
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = w.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                extra?.invoke()
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), icon = androidx.compose.material.icons.Icons.Outlined.Check, onClick = onDismiss) },
    )
}

/** Equalizer bands as skin seek bars. Levels are saved in millibel and applied through [apply]; switching on creates the effect. */
@Composable
private fun EqDialog(prefs: VideoPrefs, eq: Equalizer?, sk: VSkin, apply: () -> Unit, onDismiss: () -> Unit) {
    val w = LocalWindowLook.current
    var on by remember { mutableStateOf(prefs.eqOn) }
    // bands of the live effect, or of a short-lived one when the equalizer is off
    val info = remember(on) {
        runCatching {
            val e = eq ?: Equalizer(0, 0)
            val n = e.numberOfBands.toInt(); val lo = e.bandLevelRange[0].toInt(); val hi = e.bandLevelRange[1].toInt()
            val hz = List(n) { e.getCenterFreq(it.toShort()) / 1000 }
            if (eq == null) e.release()
            Triple(hz, lo, hi)
        }.getOrNull()
    }
    val levels = remember(info) {
        val saved = prefs.eqLevels.split(',').mapNotNull { it.toIntOrNull() }
        androidx.compose.runtime.mutableStateListOf<Int>().also { l -> info?.first?.indices?.forEach { l += saved.getOrNull(it) ?: 0 } }
    }
    WinAlert(
        onDismissRequest = onDismiss, containerColor = androidx.compose.ui.graphics.Color.Black,
        title = { Text(tr("Equalizer", "Ekolayzır"), color = w.text) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("volume", w.text, 22.dp); Spacer(Modifier.width(10.dp)); Text("EQ", Modifier.weight(1f), color = w.text, fontSize = 14.sp)
                    PSwitch(on, { on = it; prefs.eqOn = it; apply() })
                }
                if (info != null && on) info.first.forEachIndexed { b, hz ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz", Modifier.width(64.dp), color = w.text, fontSize = 12.sp)
                        SkinSeek((levels[b] - info.second).toFloat(), (info.third - info.second).toFloat(), sk, {
                            levels[b] = it.roundToInt() + info.second
                            prefs.eqLevels = levels.joinToString(","); apply()
                        }, {}, Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = { PButton(tr("OK", "Tamam"), icon = androidx.compose.material.icons.Icons.Outlined.Check, onClick = onDismiss) },
    )
}

/** The picture of a video for the media card: a video on the phone gives the system's own thumbnail, any other one a frame of it. JPEG bytes, or null. */
internal fun coverBytes(ctx: Context, v: VideoItem): ByteArray? = runCatching {
    val bmp: android.graphics.Bitmap? =
        if (v.local && android.os.Build.VERSION.SDK_INT >= 29) ctx.contentResolver.loadThumbnail(v.uri, android.util.Size(512, 512), null)
        else MediaMetadataRetriever().let { r -> try { r.setDataSource(ctx, v.uri); r.getFrameAtTime(1_000_000) } finally { r.release() } }
    bmp?.let { b -> java.io.ByteArrayOutputStream().also { o -> b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, o) }.toByteArray() }
}.getOrNull()


/** A frame a tenth into the video as a JPEG (at most 640 px), for the media card of a video that has no cover. */
internal fun frameBytes(ctx: android.content.Context, uri: Uri): ByteArray? = runCatching {
    val r = android.media.MediaMetadataRetriever()
    try {
        if (uri.scheme == "http" || uri.scheme == "https") r.setDataSource(uri.toString(), HashMap()) else r.setDataSource(ctx, uri)
        val d = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val f = (if (android.os.Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime((d * 100).coerceAtLeast(1_000_000L), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 640, 640) else r.getFrameAtTime((d * 100).coerceAtLeast(1_000_000L))) ?: return@runCatching null
        java.io.ByteArrayOutputStream().also { f.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
    } finally { r.release() }
}.getOrNull()

private val pipIcons = java.util.concurrent.ConcurrentHashMap<Int, android.graphics.drawable.Icon>()
/** A button of the picture-in-picture window, drawn into a sharp bitmap: some phones' window draws the thin lines of a vector blurred. */
@androidx.annotation.RequiresApi(26)
private fun pipIcon(c: Context, id: Int): android.graphics.drawable.Icon = pipIcons.getOrPut(id) {
    runCatching {
        val d = androidx.core.content.ContextCompat.getDrawable(c, id)!!.mutate()
        val px = (48 * c.resources.displayMetrics.density).toInt().coerceAtLeast(96)
        val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, px, px); d.draw(android.graphics.Canvas(bmp))
        android.graphics.drawable.Icon.createWithBitmap(bmp)
    }.getOrElse { android.graphics.drawable.Icon.createWithResource(c, id) }
}
