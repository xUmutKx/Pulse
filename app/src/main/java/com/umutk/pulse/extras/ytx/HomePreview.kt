package com.umutk.pulse.extras.ytx

/*
 * The Home feed's video preview, after Flow (github.com/Flow-Tube/Flow, GPL-3.0, ui/screens/home/HomePreview*.kt): the card whose top sits in
 * the upper part of the screen and is almost all in view plays muted over its picture, after a second of rest; nothing starts while the list
 * moves, the playing one keeps going while half of it stays in view, and the picture stays until the first frame is drawn (no black flash).
 * One small player for the whole feed, made when first needed and let go when Home leaves the screen.
 */

import android.content.Context
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

/** One laid-out row along the scroll axis, in the list's own pixels. */
internal data class PreviewSlot(val key: Any, val top: Int, val height: Int)

/** The part of the viewport that shows content. */
internal data class PreviewWindow(val top: Int, val bottom: Int) { val height: Int get() = bottom - top }

internal object HomePreviewSelection {
    const val MIN_VISIBLE_FRACTION = 0.8f
    const val TOP_REGION_FRACTION = 0.4f
    const val KEEP_VISIBLE_FRACTION = 0.5f

    /** The card to preview: the first previewable one at least 80 % visible whose top lies in the top 40 % of the window; none is picked while scrolling. */
    fun select(slots: List<PreviewSlot>, window: PreviewWindow, scrolling: Boolean, current: Any?, previewable: (Any) -> Boolean): Any? {
        if (window.height <= 0) return null
        if (scrolling) {
            val kept = slots.firstOrNull { it.key == current } ?: return null
            return current.takeIf { visibleFraction(kept, window) >= KEEP_VISIBLE_FRACTION }
        }
        val regionBottom = window.top + window.height * TOP_REGION_FRACTION
        return slots.asSequence().filter { previewable(it.key) }
            .filter { it.top < regionBottom && visibleFraction(it, window) >= MIN_VISIBLE_FRACTION }
            .minByOrNull { it.top }?.key
    }

    fun visibleFraction(slot: PreviewSlot, window: PreviewWindow): Float {
        if (slot.height <= 0) return 0f
        val shown = minOf(slot.top + slot.height, window.bottom) - maxOf(slot.top, window.top)
        return (shown.coerceAtLeast(0).toFloat() / slot.height).coerceAtMost(1f)
    }
}

internal object HomePreviewTiming {
    const val DWELL_MS = 1_000L
    const val MAX_PREVIEW_MS = 60_000L
}

/** The switch in Settings (off by default: two or three players on Home made the feed stutter; only on Wi-Fi or another unmetered network), and what the rest of the app says about now. */
object HomePreview {
    private const val PREFS = "ytx_home_preview"
    var enabled by mutableStateOf(false)
        private set
    /** The main player is open or playing, or Home is not the tab on screen: no preview. */
    var blocked by mutableStateOf(false)
    /** The card playing (its video id), or null. */
    var active by mutableStateOf<String?>(null)
        internal set
    /** A frame is on the surface: the picture under it can give way. */
    var showing by mutableStateOf(false)
        internal set

    fun init(c: Context) { enabled = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on_v2", false) }
    fun setEnabled(c: Context, on: Boolean) { enabled = on; c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("on_v2", on).apply() }

    private var player: ExoPlayer? = null
    private val stoppedAt = HashMap<String, Long>()

    internal fun unmetered(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        cm.isActiveNetworkMetered.not()
    }.getOrDefault(false)

    @OptIn(UnstableApi::class)
    internal fun playerFor(c: Context): ExoPlayer = player ?: ExoPlayer.Builder(c.applicationContext).build().also { p ->
        p.volume = 0f
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() { showing = true }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) stop() }
        })
        player = p
    }

    @OptIn(UnstableApi::class)
    internal suspend fun play(c: Context, id: String) {
        val info = withContext(Dispatchers.IO) { runCatching { StreamCache.getOrLoad(id) }.getOrNull() } ?: return
        if (active != id) return
        // the source (the stream picked, a DASH manifest built) is made on a worker thread: only the hand-over to the player is on the main one
        val src = withContext(Dispatchers.Default) { runCatching { shortsSource(c.applicationContext, info, "preview:$id") }.getOrNull() } ?: return
        if (active != id) return
        val p = playerFor(c)
        showing = false
        p.setMediaSource(src)
        p.prepare()
        stoppedAt[id]?.let { at -> if (info.duration <= 0 || at < info.duration * 1000 - 3000) p.seekTo(at) }
        p.playWhenReady = true
    }

    internal fun stop() {
        val p = player ?: run { active = null; showing = false; return }
        active?.let { id -> stoppedAt[id] = p.currentPosition }
        p.stop(); p.clearMediaItems()
        active = null; showing = false
    }

    internal fun release() { stop(); player?.release(); player = null }
}

/** Watches the feed's list and plays the card in the preview spot. [videos] are the rows in the list's order (their keys are the ids). */
@Composable
internal fun HomePreviewEffects(list: LazyListState, videos: List<VideoItem>) {
    val ctx = LocalContext.current
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var resumed by androidx.compose.runtime.remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (e == Lifecycle.Event.ON_PAUSE) HomePreview.stop()
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); HomePreview.release() }
    }
    // no muted preview while YTX stutters (AutoSmooth): a second video player is the heaviest thing on the Home page
    val open = HomePreview.enabled && !HomePreview.blocked && resumed && !com.umutk.pulse.features.AutoSmooth.light
    val previewable = androidx.compose.runtime.remember(videos) { videos.filter { !it.isLive && it.durationSec in 1..(4 * 3600) && it.durationSec > 60 }.mapTo(HashSet()) { it.id } }
    LaunchedEffect(list, previewable, open) {
        if (!open || !HomePreview.unmetered(ctx)) { HomePreview.stop(); return@LaunchedEffect }
        snapshotFlow<String?> {
            // while the list moves and nothing plays there is nothing to pick: no work per frame of the scroll
            val scrolling = list.isScrollInProgress
            val playing = HomePreview.active
            if (scrolling && playing == null) return@snapshotFlow null
            val info = list.layoutInfo
            if (scrolling) {
                // moving with a preview on: only the playing card is looked at (kept while half of it is in view), no list built per frame
                val row = info.visibleItemsInfo.firstOrNull { it.key == playing } ?: return@snapshotFlow null
                val window = PreviewWindow(0, info.viewportEndOffset - info.afterContentPadding)
                return@snapshotFlow playing.takeIf { HomePreviewSelection.visibleFraction(PreviewSlot(row.key, row.offset, row.size), window) >= HomePreviewSelection.KEEP_VISIBLE_FRACTION }
            }
            HomePreviewSelection.select(
                slots = info.visibleItemsInfo.map { PreviewSlot(it.key, it.offset, it.size) },
                window = PreviewWindow(0, info.viewportEndOffset - info.afterContentPadding),
                scrolling = list.isScrollInProgress,
                current = HomePreview.active,
                previewable = { it in previewable },
            ) as? String
        }.distinctUntilChanged().collectLatest { id ->
            if (id == HomePreview.active) return@collectLatest
            HomePreview.stop()
            if (id == null) return@collectLatest
            // a second of rest on the card first, as the reference does
            delay(HomePreviewTiming.DWELL_MS)
            HomePreview.active = id
            HomePreview.play(ctx, id)
        }
    }
    // a preview plays a minute at most
    LaunchedEffect(HomePreview.active) { if (HomePreview.active != null) { delay(HomePreviewTiming.MAX_PREVIEW_MS); HomePreview.stop() } }
}

/** Drawn over the card's picture: the muted video once its first frame is there (the picture shows until then). */
@Composable
internal fun HomePreviewSurface(videoId: String, modifier: Modifier) {
    if (HomePreview.active != videoId) return
    val ctx = LocalContext.current
    val shown = HomePreview.showing
    AndroidView(
        factory = { TextureView(it).also { tv -> HomePreview.playerFor(ctx).setVideoTextureView(tv) } },
        modifier = modifier.graphicsLayer { alpha = if (shown) 1f else 0f },
        onRelease = { tv -> runCatching { HomePreview.playerFor(ctx).clearVideoTextureView(tv) } },
    )
}
