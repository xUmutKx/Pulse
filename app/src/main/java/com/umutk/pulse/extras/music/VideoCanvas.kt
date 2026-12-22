package com.umutk.pulse.extras.music

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The video of an online song as the player's canvas (as the music apps do): the song's own YouTube video, silent and in step with the music,
 * filling the screen behind the player, darkened so the controls stay readable. [front] shows it whole in the middle instead, at full light.
 * Songs of the phone, and online songs with no video, keep the cover.
 */
object VideoCanvas {
    private fun sp(c: android.content.Context) = c.getSharedPreferences("video_canvas_off", android.content.Context.MODE_PRIVATE)
    /** Bumped when a song's video is removed or brought back, so the player re-reads it at once. */
    val version = androidx.compose.runtime.mutableIntStateOf(0)
    /** The song [path] keeps its cover: its video was removed in the ⋮ Canvas pane. */
    fun removed(c: android.content.Context, path: String?): Boolean = path != null && sp(c).getBoolean(path, false)
    fun setRemoved(c: android.content.Context, path: String, off: Boolean) {
        sp(c).edit().apply { if (off) putBoolean(path, true) else remove(path) }.apply(); version.intValue++
    }
    /**
     * The picture height to take: the canvas is only a darkened, silent backdrop behind the song, so it is fetched small (360 on Wi-Fi, 240 on mobile data);
     * it used to take up to 1080 and pulled a full video stream behind every song.
     */
    fun maxHeight(c: android.content.Context): Int = runCatching {
        val cm = c.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return@runCatching 240
        if (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)) 360 else 240
    }.getOrDefault(240)

    /**
     * A video that is one still picture most of the time (an album cover with the song over it): five frames across it are compared, and when
     * 80% of them match the first the picture is kept instead of the video, so the phone is not decoding video behind the player for nothing.
     * The answer is kept per video. Blocking (network).
     */
    fun stillFrame(c: android.content.Context, id: String, url: String): android.graphics.Bitmap? {
        val dir = java.io.File(c.cacheDir, "canvas_still").apply { mkdirs() }
        val f = java.io.File(dir, "$id.jpg"); val no = java.io.File(dir, "$id.moving")
        if (f.exists()) return android.graphics.BitmapFactory.decodeFile(f.path)
        if (no.exists()) return null
        val r = android.media.MediaMetadataRetriever()
        try {
            r.setDataSource(url, HashMap())
            val dur = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
            val frames = listOf(.1, .3, .5, .7, .9).mapNotNull { k -> runCatching { r.getFrameAtTime((dur * k * 1000).toLong(), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }.getOrNull() }
            if (frames.size < 4) return null
            fun sig(b: android.graphics.Bitmap): IntArray { val m = android.graphics.Bitmap.createScaledBitmap(b, 16, 16, true); return IntArray(256) { val p = m.getPixel(it % 16, it / 16); ((p shr 16 and 255) * 3 + (p shr 8 and 255) * 6 + (p and 255)) / 10 } }
            val first = sig(frames[0])
            val same = frames.count { b -> val o = sig(b); first.indices.count { kotlin.math.abs(first[it] - o[it]) < 18 } >= 230 }
            return if (same >= frames.size * 0.8) {
                runCatching { f.outputStream().use { frames[frames.size / 2].compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) } }
                frames[frames.size / 2]
            } else { no.createNewFile(); null }
        } catch (_: Throwable) { return null } finally { runCatching { r.release() } }
    }

    /** The address of a silent video of [id] at most [maxH] high (the best the connection takes), or null. Blocking. */
    fun videoUrl(id: String, maxH: Int = 480): String? = runCatching {
        val info = com.umutk.pulse.extras.ytx.StreamCache.getOrLoad(id)
        val only = info.videoOnlyStreams.filter { it.content.isNotBlank() && it.height in 1..maxH && (it.format?.mimeType?.contains("mp4") == true) }
            .maxByOrNull { it.height }
            ?: info.videoOnlyStreams.filter { it.content.isNotBlank() && it.height in 1..maxH }.maxByOrNull { it.height }
        (only ?: info.videoStreams.filter { it.content.isNotBlank() }.minByOrNull { kotlin.math.abs(it.height - 360) })?.content
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

/** What the player shows of the video: [off] = the plain cover (a hold on the video), [front] = the video whole in the middle. */
object VideoView {
    var off by androidx.compose.runtime.mutableStateOf(false)
    var front by androidx.compose.runtime.mutableStateOf(false)
    /** The video is playing behind the now-playing page: the page's panels turn see-through. */
    var live by androidx.compose.runtime.mutableStateOf(false)
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoCanvasLayer(path: String?, playing: Boolean, positionMs: () -> Int, front: Boolean, modifier: Modifier = Modifier, onClose: () -> Unit = {}) {
    val id = path?.let { OnlineMusic.ofUrl(it)?.second } ?: return
    // nothing is fetched or decoded while the player is not on screen (the app in the background): the video only loaded and played for no one
    if (!com.umutk.pulse.rememberInFront()) return
    val ctx = LocalContext.current
    val url by produceState<String?>(null, id) { value = null; value = withContext(Dispatchers.IO) { VideoCanvas.videoUrl(id, VideoCanvas.maxHeight(ctx)) } }
    val u = url ?: return
    // a still video is shown as its one picture: no player, no decoding
    // until it is known whether the video is one still picture, nothing is drawn (the cover stays): a still video no longer starts as a grey video first
    val still by produceState<Any?>(Unit, id, u) { value = Unit; value = withContext(Dispatchers.IO) { VideoCanvas.stillFrame(ctx, id, u) } ?: false }
    if (still == Unit) return
    (still as? android.graphics.Bitmap)?.let { b ->
        val img = remember(b) { b.asImageBitmap() }
        if (front) Box(modifier.fillMaxSize().background(Color.Black.copy(alpha = .85f)).clickable { onClose() }, contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(img, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        } else Box(modifier.fillMaxSize().combinedClickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = { VideoView.off = true })) {
            // a still picture is the song's photo: blurred behind the player, as a cover is (only a moving canvas is shown sharp)
            com.umutk.pulse.features.SoftArt(img, 36.dp, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)))
        }
        return
    }
    val player = remember(ctx) {
        ExoPlayer.Builder(ctx).build().apply { volume = 0f; repeatMode = Player.REPEAT_MODE_ONE }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    val pos by rememberUpdatedState(positionMs)
    val seen = com.umutk.pulse.rememberVisible()
    LaunchedEffect(u) {
        player.stop(); player.clearMediaItems()
        player.setMediaItem(MediaItem.fromUri(u))
        player.prepare()
        player.seekTo(pos().toLong())
        player.playWhenReady = playing && seen
    }
    LaunchedEffect(playing, seen) { player.playWhenReady = playing && seen }
    // kept in step with the music: a drift of more than a second is put right
    LaunchedEffect(u, playing, seen) {
        while (playing && seen) {
            delay(4000)
            val want = pos().toLong()
            val d = player.duration
            if (d > 0 && want < d && kotlin.math.abs(player.currentPosition - want) > 1200) player.seekTo(want)
        }
    }
    val view: @Composable (Modifier, Int) -> Unit = { m, mode ->
        AndroidView({ c -> PlayerView(c).apply { useController = false; this.player = player; resizeMode = mode; setShutterBackgroundColor(android.graphics.Color.TRANSPARENT) } }, m,
            update = { it.player = player; it.resizeMode = mode })
    }
    if (front) Box(modifier.fillMaxSize().background(Color.Black.copy(alpha = .85f)).clickable { onClose() }, contentAlignment = Alignment.Center) {
        view(Modifier.fillMaxWidth().aspectRatio(16f / 9f), AspectRatioFrameLayout.RESIZE_MODE_FIT)
    } else Box(modifier.fillMaxSize().combinedClickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = { VideoView.off = true })) {
        view(Modifier.fillMaxSize(), AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)))
    }
}
