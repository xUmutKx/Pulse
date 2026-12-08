package com.umutk.pulse.watch.apps

import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.input.RemoteInputIntentHelper
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.link.copyFromPhone
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.IconTile
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.clock
import com.umutk.pulse.watch.ui.crown
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2

// ---- Music: a library with covers, albums and artists, and a player with the cover turning like a record ---------------------------------------

/** A song of the watch with its tags (title, artist, album, length), read once. */
class Song(val file: File, val title: String, val artist: String, val album: String, val dur: Long)

object Library {
    private val tags = HashMap<String, Song>()
    private val art = LruCache<String, ImageBitmap>(40)
    private val noArt = HashSet<String>()

    fun song(f: File): Song = tags.getOrPut(f.path) {
        runCatching {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(f.path)
                Song(f, r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: f.nameWithoutExtension,
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: "Unknown artist",
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() } ?: "Unknown album",
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L)
            }
        }.getOrElse { Song(f, f.nameWithoutExtension, "Unknown artist", "Unknown album", 0L) }
    }

    /** The cover of a song (the picture in its tags), 240 px. */
    fun cover(f: File): ImageBitmap? {
        art.get(f.path)?.let { return it }
        if (f.path in noArt) return null
        val b = runCatching {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(f.path)
                r.embeddedPicture?.let { bytes ->
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                    o.inSampleSize = maxOf(1, minOf(o.outWidth, o.outHeight) / 240)
                    o.inJustDecodeBounds = false
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)?.asImageBitmap()
                }
            }
        }.getOrNull()
        if (b == null) noArt.add(f.path) else art.put(f.path, b)
        return b
    }
}

/** The cover of [f] in a circle, or a lit disc in the song's colour with a note. */
@Composable
private fun Cover(f: File?, size: Dp, modifier: Modifier = Modifier) {
    val img by produceState<ImageBitmap?>(null, f) { value = if (f == null) null else withContext(Dispatchers.IO) { Library.cover(f) } }
    val i = img
    if (i != null) Image(i, null, modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    else Box(modifier.size(size).clip(CircleShape)) { IconTile("♪", W.hue(f?.name ?: "-"), size, (size.value * .42f).sp) }
}

/** A row of the library: the cover, the title, the artist. */
@Composable
private fun SongRow(s: Song, playing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(if (playing) W.accent.copy(alpha = .35f) else Color(0xFF242A36), if (playing) W.accent.copy(alpha = .18f) else Color(0xFF1A1F29))))
            .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(s.file, 36.dp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            T(s.title, size = 14.sp, weight = FontWeight.Medium, maxLines = 1)
            T(s.artist, color = W.sub, size = 11.sp, maxLines = 1)
        }
        if (playing) T("♫", color = W.accent, size = 14.sp, modifier = Modifier.padding(end = 6.dp))
    }
}

private fun playerHas() = (WatchPlayer.current()?.mediaItemCount ?: 0) > 0

@Composable
fun MusicScreen() {
    val ctx = LocalContext.current
    var songs by remember { mutableStateOf<List<Song>?>(null) }
    var page by remember { mutableStateOf(if (playerHas()) "player" else "songs") }
    var group by remember { mutableStateOf<Pair<String, String>?>(null) } // ("album" | "artist", name)
    LaunchedEffect(Unit) { songs = withContext(Dispatchers.IO) { watchFiles(ctx, AUDIO).map { Library.song(it) }.sortedBy { it.title.lowercase() } } }
    fun play(list: List<Song>, k: Int) { WatchPlayer.play(ctx, list.map { it.file }, k); page = "player" }
    when (page) {
        "player" -> { MusicPlayer(onQueue = { page = "queue" }, onLibrary = { page = "songs" }); return }
        "queue" -> { QueuePage { page = "player" }; return }
    }
    val l = songs
    val g = group
    androidx.activity.compose.BackHandler(enabled = g != null || page != "songs") { if (g != null) group = null else page = "songs" }
    val nowPath = WatchPlayer.current()?.currentMediaItem?.localConfiguration?.uri?.path
    Page(showTime = false, glow = Color(0xFFFF4081)) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header(g?.second ?: "Music") }
            if (g == null) item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RoundButton("🔀", size = 40.dp, color = Color(0xFFFF4081)) { l?.takeIf { it.isNotEmpty() }?.let { play(it.shuffled(), 0) } }
                    if (playerHas()) RoundButton("▶", size = 40.dp, color = W.accent, textColor = W.bg) { page = "player" }
                    RoundButton("💿", size = 40.dp, color = if (page == "albums") Color(0xFF7C4DFF) else W.card) { page = if (page == "albums") "songs" else "albums" }
                    RoundButton("🎤", size = 40.dp, color = if (page == "artists") Color(0xFF00BFA5) else W.card) { page = if (page == "artists") "songs" else "artists" }
                }
            }
            when {
                l == null -> item { T("…", color = W.sub) }
                l.isEmpty() -> {
                    item { IconTile("🎧", Color(0xFFFF4081), 56.dp, 26.sp) }
                    item { T("No songs yet", size = 14.sp, weight = FontWeight.SemiBold) }
                    item { Chip("From the phone", "📲", tint = Color(0xFF2979FF)) { Apps.open("phonefiles") } }
                    item { Chip("From YouTube", "▶", tint = Color(0xFFFF1744)) { Apps.open("youtube") } }
                }
                g != null -> {
                    val sub = l.filter { if (g.first == "album") it.album == g.second else it.artist == g.second }
                    item { T("${sub.size} songs", color = W.sub, size = 11.sp) }
                    items(sub.size) { k -> SongRow(sub[k], sub[k].file.path == nowPath) { play(sub, k) } }
                }
                page == "albums" -> items(l.groupBy { it.album }.entries.toList()) { (name, s) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF1E2430)).clickable { group = "album" to name }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Cover(s.first().file, 40.dp); Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) { T(name, size = 14.sp, weight = FontWeight.Medium, maxLines = 1); T("${s.first().artist} · ${s.size}", color = W.sub, size = 11.sp, maxLines = 1) }
                    }
                }
                page == "artists" -> items(l.groupBy { it.artist }.entries.toList()) { (name, s) -> Chip(name, "🎤", "${s.size} songs", tint = W.hue(name)) { group = "artist" to name } }
                else -> {
                    item { T("${l.size} songs", color = W.sub, size = 11.sp) }
                    items(l.size) { k -> SongRow(l[k], l[k].file.path == nowPath) { play(l, k) } }
                }
            }
        }
    }
}

/** The player: the cover turns like a record in the middle, the position is a ring round the edge (a finger drags it), the crown is the volume. */
@Composable
private fun MusicPlayer(onQueue: () -> Unit, onLibrary: () -> Unit, preview: Song? = null) {
    val ctx = LocalContext.current
    val p = remember { WatchPlayer.get(ctx) }
    val am = remember { ctx.getSystemService(AudioManager::class.java) }
    var file by remember { mutableStateOf<File?>(null) }
    var song by remember { mutableStateOf(preview) }
    var playing by remember { mutableStateOf(preview != null) }
    var pos by remember { mutableLongStateOf(if (preview != null) 83_000L else 0L) }
    var dur by remember { mutableLongStateOf(preview?.dur ?: 0L) }
    var vol by remember { mutableFloatStateOf(0f) }
    var volShown by remember { mutableLongStateOf(0L) }
    var shuffle by remember { mutableStateOf(p.shuffleModeEnabled) }
    var repeat by remember { mutableIntStateOf(p.repeatMode) }
    var seeking by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(Unit) {
        if (preview != null) return@LaunchedEffect
        while (true) {
            val uri = p.currentMediaItem?.localConfiguration?.uri
            if (uri?.scheme?.startsWith("http") == true) {
                // a song streamed from YouTube: its tags come with it
                file = null; val md = p.mediaMetadata
                song = Song(File(""), md.title?.toString().orEmpty(), md.artist?.toString().orEmpty(), "YouTube", 0L)
            } else {
                val f = uri?.path?.let { File(it) }
                if (f?.path != file?.path) { file = f; song = f?.let { withContext(Dispatchers.IO) { Library.song(it) } } }
            }
            playing = p.isPlaying; pos = p.currentPosition; dur = p.duration.coerceAtLeast(0L)
            vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            delay(250L)
        }
    }
    val spin = rememberInfiniteTransition(label = "disc")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart), label = "turn")
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(turn) { if (playing) angle = turn }
    val hue = W.hue(song?.album ?: "x")
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .crown { d -> am.adjustStreamVolume(AudioManager.STREAM_MUSIC, if (d > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, 0); volShown = System.currentTimeMillis(); tick(ctx) }
            .pointerInput(dur) {
                // the ring: a drag that starts near the edge moves the position
                detectDragGestures(
                    onDragStart = { o -> val c = Offset(size.width / 2f, size.height / 2f); if ((o - c).getDistance() > size.width * .38f) seeking = frac(o, c) },
                    onDrag = { ch, _ -> if (seeking != null) { seeking = frac(ch.position, Offset(size.width / 2f, size.height / 2f)); ch.consume() } },
                    onDragEnd = { seeking?.let { if (dur > 0) p.seekTo((it * dur).toLong()) }; seeking = null },
                    onDragCancel = { seeking = null },
                )
            },
    ) {
        // the cover, large and soft, behind everything
        file?.let { f ->
            val img by produceState<ImageBitmap?>(null, f) { value = withContext(Dispatchers.IO) { Library.cover(f) } }
            img?.let { Image(it, null, Modifier.fillMaxSize().blur(24.dp).alpha(.45f), contentScale = ContentScale.Crop) }
        }
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(hue.copy(alpha = if (W.glowOn) .35f else .12f), Color.Black.copy(alpha = .7f), Color.Black))))
        // the position ring and the volume arc
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val sw = 7.dp.toPx()
            val f = seeking ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            drawArc(Color.White.copy(alpha = .12f), -90f, 360f, false, style = Stroke(sw))
            drawArc(Brush.sweepGradient(listOf(W.accent, Color(0xFFFF4081), W.accent)), -90f, 360f * f, false, style = Stroke(sw, cap = StrokeCap.Round))
            val a = Math.toRadians(360.0 * f - 90.0); val r = size.minDimension / 2f
            drawCircle(Color.White, sw * .75f, Offset(center.x + r * Math.cos(a).toFloat(), center.y + r * Math.sin(a).toFloat()))
            if (System.currentTimeMillis() - volShown < 1500L) {
                val i = sw * 2.4f
                drawArc(Color.White.copy(alpha = .15f), 150f, 60f, false, Offset(i, i), Size(size.width - i * 2, size.height - i * 2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                drawArc(Color.White, 210f - 60f * vol, 60f * vol, false, Offset(i, i), Size(size.width - i * 2, size.height - i * 2), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            T(song?.title ?: "—", size = 14.sp, weight = FontWeight.Bold, maxLines = 1, align = TextAlign.Center)
            T(song?.artist ?: "", color = W.sub, size = 11.sp, maxLines = 1, align = TextAlign.Center)
            Spacer(Modifier.size(3.dp))
            // the record: the cover in the middle of a black disc with grooves, turning while it plays
            Box(Modifier.size(78.dp).graphicsLayer { rotationZ = angle }.clickable { if (p.isPlaying) p.pause() else p.play() }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color(0xFF0D0D0D))
                    for (k in 1..5) drawCircle(Color.White.copy(alpha = .05f), size.minDimension / 2f * (1f - k * .07f), style = Stroke(1f))
                    drawArc(Color.White.copy(alpha = .10f), -60f, 40f, false, style = Stroke(3.dp.toPx()))
                }
                val yt = WatchPlayer.ytId
                if (file == null && yt != null) Thumb(yt, 56.dp, 56.dp, round = true) else Cover(file, 56.dp)
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.Black))
            }
            Spacer(Modifier.size(4.dp))
            T(clock(seeking?.let { (it * dur).toLong() } ?: pos) + "  ·  " + clock(dur), color = W.sub, size = 10.sp)
            Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton("⏮", size = 34.dp, textSize = 14.sp) { if (p.currentPosition > 3000L) p.seekTo(0L) else p.seekToPreviousMediaItem() }
                RoundButton(if (playing) "⏸" else "▶", size = 42.dp, textSize = 18.sp, color = Color.White, textColor = Color.Black) { if (p.isPlaying) p.pause() else p.play() }
                RoundButton("⏭", size = 34.dp, textSize = 14.sp) { p.seekToNextMediaItem() }
            }
            // the small switches under the buttons, where the round screen is still wide enough
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton("🔀", size = 24.dp, textSize = 10.sp, color = if (shuffle) Color(0xFFFF4081) else Color.Transparent) { p.shuffleModeEnabled = !p.shuffleModeEnabled; shuffle = p.shuffleModeEnabled }
                RoundButton("☰", size = 24.dp, textSize = 11.sp, color = Color.Transparent) { onQueue() }
                RoundButton("♫", size = 24.dp, textSize = 11.sp, color = Color.Transparent) { onLibrary() }
                RoundButton(if (repeat == Player.REPEAT_MODE_ONE) "🔂" else "🔁", size = 24.dp, textSize = 10.sp, color = if (repeat != Player.REPEAT_MODE_OFF) W.accent else Color.Transparent) {
                    p.repeatMode = (p.repeatMode + 1) % 3; repeat = p.repeatMode
                }
            }
        }
    }
}

/** The player as it looks with a song playing (the screenshots of the watch). */
@Composable
fun MusicPlayerPreview() = MusicPlayer({}, {}, Song(File(""), "Midnight Drive", "Neon Avenue", "Night Tapes", 214_000L))

/** 0..1 round the screen from the top, clockwise, of the point [o]. */
private fun frac(o: Offset, c: Offset): Float {
    var a = atan2(o.y - c.y, o.x - c.x) + PI.toFloat() / 2
    if (a < 0) a += 2 * PI.toFloat()
    return (a / (2 * PI.toFloat())).coerceIn(0f, 1f)
}

/** What plays next. */
@Composable
private fun QueuePage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val p = remember { WatchPlayer.get(ctx) }
    androidx.activity.compose.BackHandler { onBack() }
    val n = p.mediaItemCount
    val cur = p.currentMediaItemIndex
    Page(showTime = false, glow = Color(0xFF7C4DFF)) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Up next") }
            items((0 until n).toList()) { i ->
                val f = p.getMediaItemAt(i).localConfiguration?.uri?.path?.let { File(it) }
                if (f != null) SongRow(Library.song(f), i == cur) { p.seekTo(i, 0L); p.play(); onBack() }
            }
        }
    }
}

// ---- YouTube: search with the voice or the keys, Music or Video, thumbnails; play on the phone or save the song to the watch ---------------------

private val YT_RED = Color(0xFFFF1744)
private val thumbs = LruCache<String, ImageBitmap>(30)

@Composable
private fun Thumb(id: String, w: Dp, h: Dp, round: Boolean = false) {
    val img by produceState(thumbs.get(id), id) {
        if (value == null) value = withContext(Dispatchers.IO) {
            runCatching {
                java.net.URL("https://i.ytimg.com/vi/$id/mqdefault.jpg").openStream().use { BitmapFactory.decodeStream(it) }?.asImageBitmap()?.also { thumbs.put(id, it) }
            }.getOrNull()
        }
    }
    val shape = if (round) CircleShape else RoundedCornerShape(10.dp)
    val i = img
    if (i != null) Image(i, null, Modifier.size(w, h).clip(shape), contentScale = ContentScale.Crop)
    else Box(Modifier.size(w, h).clip(shape).background(Brush.linearGradient(listOf(YT_RED.copy(alpha = .7f), Color(0xFF4A0010)))), contentAlignment = Alignment.Center) { T("▶", size = 14.sp) }
}

@Composable
fun YouTubeScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var music by remember { mutableStateOf(Prefs.int("ytMusic", 1) == 1) }
    var query by remember { mutableStateOf(Prefs.string("ytLast")) }
    var results by remember { mutableStateOf<List<JSONObject>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<JSONObject?>(null) }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableFloatStateOf(-1f) }
    val recent = remember { mutableStateOf(Prefs.string("ytRecent").split('\n').filter { it.isNotBlank() }) }
    fun search(q: String) {
        if (q.isBlank()) return
        query = q; Prefs.putString("ytLast", q)
        recent.value = (listOf(q) + recent.value.filter { it != q }).take(6); Prefs.putString("ytRecent", recent.value.joinToString("\n"))
        scope.launch {
            busy = true; note = ""
            val r = PhoneLink.tryAsk(ctx, "yt_search", JSONObject().put("q", q).put("music", music))
            val a = r?.optJSONArray("items")
            results = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }
            if (r == null) note = PhoneLink.error.ifEmpty { "No phone" }
            busy = false
        }
    }
    val input = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.let { RemoteInput.getResultsFromIntent(it)?.getCharSequence("q")?.toString() }?.trim()?.let { search(it) }
    }
    fun ask() {
        val i: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(i, listOf(RemoteInput.Builder("q").setLabel("Search").build()))
        runCatching { input.launch(i) }
    }
    var video by remember { mutableStateOf<String?>(null) }
    video?.let { u -> androidx.activity.compose.BackHandler { video = null }; VideoPlayerPage(url = u); return }
    var playerOpen by remember { mutableStateOf(false) }
    if (playerOpen) { androidx.activity.compose.BackHandler { playerOpen = false }; MusicPlayer(onQueue = {}, onLibrary = { playerOpen = false }); return }
    /** Plays the pick on the watch itself: the phone finds the stream, the watch plays it over its own internet. */
    fun playHere(v: JSONObject) {
        if (busy) return
        scope.launch {
            busy = true; note = "…"
            val r = PhoneLink.tryAsk(ctx, "yt_stream", JSONObject().put("id", v.optString("id")).put("video", !music))
            busy = false
            val a = r?.optString("audio").orEmpty(); val vid = r?.optString("video").orEmpty()
            when {
                !music && vid.isNotEmpty() -> { WatchPlayer.current()?.pause(); note = ""; video = vid }
                a.isNotEmpty() -> { WatchPlayer.playStream(ctx, a, v.optString("title"), v.optString("ch"), v.optString("id")); note = ""; playerOpen = true }
                else -> note = r?.optString("err")?.ifEmpty { null } ?: PhoneLink.error.ifEmpty { "✕" }
            }
        }
    }
    val pk = picked
    if (pk != null) {
        androidx.activity.compose.BackHandler { picked = null; note = "" }
        Page(showTime = false, glow = YT_RED) {
            ScalingLazyColumn(Modifier.fillMaxSize()) {
                item { Box(contentAlignment = Alignment.Center) { Thumb(pk.optString("id"), 128.dp, 72.dp) } }
                item { T(pk.optString("title"), size = 13.sp, weight = FontWeight.SemiBold, maxLines = 3, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                item { T(pk.optString("ch") + "  ·  " + clock(pk.optLong("dur") * 1000L), color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                if (saving >= 0f) item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = .12f))) {
                        Box(Modifier.fillMaxWidth(saving.coerceIn(0f, 1f)).height(6.dp).background(YT_RED))
                    }
                }
                if (note.isNotEmpty()) item { T(note, color = W.accent, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RoundButton("▶", size = 48.dp, color = Color.White, textColor = Color.Black) { playHere(pk) }
                            T("Play", color = W.sub, size = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RoundButton("📱", size = 48.dp, color = Color(0xFF2979FF)) { scope.launch { tick(ctx); PhoneLink.tryAsk(ctx, "yt_play", JSONObject().put("id", pk.optString("id"))); note = "▶ Phone" } }
                            T("Phone", color = W.sub, size = 10.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RoundButton("⬇", size = 48.dp, color = YT_RED) {
                                if (busy) return@RoundButton
                                scope.launch {
                                    busy = true; note = "…"; saving = 0f
                                    val r = PhoneLink.tryAsk(ctx, "yt_save", JSONObject().put("id", pk.optString("id")).put("title", pk.optString("title")))
                                    val path = r?.optString("p").orEmpty()
                                    if (path.isEmpty()) { note = r?.optString("err")?.ifEmpty { null } ?: "✕"; busy = false; saving = -1f; return@launch }
                                    val f = copyFromPhone(ctx, path, r!!.optLong("size")) { saving = it.done; note = (if (it.wifi) "Wi-Fi " else "") + "${(it.done * 100).toInt()}%" }
                                    note = if (f != null) "✓ Watch" else "✕"
                                    saving = -1f
                                    if (f != null) WatchPlayer.play(ctx, listOf(f), 0)
                                    busy = false; tick(ctx, strong = true)
                                }
                            }
                            T("Save", color = W.sub, size = 10.sp)
                        }
                    }
                }
            }
        }
        return
    }
    Page(showTime = false, glow = YT_RED) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { T("▶ YouTube", color = Color.White, size = 15.sp, weight = FontWeight.Bold) }
            // the search field and Music / Video
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF26262E)).border(1.dp, Color.White.copy(alpha = .1f), RoundedCornerShape(22.dp)).clickable { ask() }.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T("🔍", size = 13.sp); Spacer(Modifier.width(8.dp))
                    T(query.ifBlank { "Search" }, color = if (query.isBlank()) W.sub else W.text, size = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    T("🎙", size = 13.sp)
                }
            }
            item {
                Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF1C1C22)).padding(3.dp)) {
                    listOf(true to "♪ Music", false to "▶ Video").forEach { (m, label) ->
                        Box(Modifier.clip(RoundedCornerShape(15.dp)).background(if (music == m) YT_RED else Color.Transparent).clickable {
                            if (music != m) { music = m; Prefs.putInt("ytMusic", if (m) 1 else 0); if (query.isNotBlank()) search(query) }
                        }.padding(horizontal = 14.dp, vertical = 6.dp)) { T(label, size = 12.sp, weight = FontWeight.SemiBold) }
                    }
                }
            }
            if (busy) item { T("…", color = W.sub) }
            if (note.isNotEmpty()) item { T(note, color = W.sub, size = 12.sp, align = TextAlign.Center) }
            val l = results
            if (l == null || l.isEmpty() && !busy) {
                if (recent.value.isNotEmpty()) item { T("Recent", color = W.sub, size = 11.sp) }
                items(recent.value) { q -> Chip(q, "🕘", tint = Color(0xFF455A64)) { search(q) } }
            } else items(l) { v ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF1E1E26)).clickable { playHere(v) }.padding(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Thumb(v.optString("id"), if (music) 40.dp else 64.dp, if (music) 40.dp else 36.dp, round = music)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        T(v.optString("title"), size = 12.sp, weight = FontWeight.Medium, maxLines = 2)
                        T(v.optString("ch") + "  " + clock(v.optLong("dur") * 1000L), color = W.sub, size = 10.sp, maxLines = 1)
                    }
                    T("⋮", color = W.sub, size = 16.sp, modifier = Modifier.clickable { picked = v }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
    }
}
