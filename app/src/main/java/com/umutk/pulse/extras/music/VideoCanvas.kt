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
    /** The picture height to take for the connection: wifi 1080, a fast mobile line 720, a slow or metered one 360. */
    fun maxHeight(c: android.content.Context): Int = runCatching {
        val cm = c.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return@runCatching 360
        val down = caps.linkDownstreamBandwidthKbps
        when {
            caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) ->
                if (down in 1..9_999) 480 else 1080
            down >= 30_000 -> 720
            down >= 8_000 -> 480
            else -> 360
        }
    }.getOrDefault(480)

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
    val ctx = LocalContext.current
    val url by produceState<String?>(null, id) { value = null; value = withContext(Dispatchers.IO) { VideoCanvas.videoUrl(id, VideoCanvas.maxHeight(ctx)) } }
    val u = url ?: return
    val player = remember(ctx) {
        ExoPlayer.Builder(ctx).build().apply { volume = 0f; repeatMode = Player.REPEAT_MODE_ONE }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    val pos by rememberUpdatedState(positionMs)
    LaunchedEffect(u) {
        player.stop(); player.clearMediaItems()
        player.setMediaItem(MediaItem.fromUri(u))
        player.prepare()
        player.seekTo(pos().toLong())
        player.playWhenReady = playing
    }
    LaunchedEffect(playing) { player.playWhenReady = playing }
    // kept in step with the music: a drift of more than a second is put right
    LaunchedEffect(u, playing) {
        while (playing) {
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
