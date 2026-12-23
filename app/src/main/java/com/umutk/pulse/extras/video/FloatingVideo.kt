package com.umutk.pulse.extras.video

import androidx.compose.material.icons.outlined.OpenInFull
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.ui.PlayerView
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private class MiniOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val reg = LifecycleRegistry(this)
    private val ctl = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = reg
    override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
    fun start() { ctl.performRestore(Bundle()); reg.currentState = Lifecycle.State.RESUMED }
    fun stop() { reg.currentState = Lifecycle.State.DESTROYED }
}

/**
 * The mini video window: a rounded player above other apps. It keeps playing after the video screen closes; drag it anywhere,
 * it snaps to the nearest side edge; throw it down to close it. A double tap on the left or right half moves 10 s back or forward.
 */
object FloatingVideo {
    private var view: ComposeView? = null
    private var owner: MiniOwner? = null
    private var held: Player? = null

    /** True when the mini window is playing [p]: the video screen must not release it. */
    fun owns(p: Player): Boolean = held === p

    /** Opens the mini window for [p]. False when it is open already or the "display over other apps" permission is missing (the settings open then). */
    internal fun show(ctx: Context, p: Player, size: VideoSize?, cues: List<SubCue>? = null, cueDelay: Long = 0L): Boolean {
        val app = ctx.applicationContext
        if (view != null) return false
        if (!com.umutk.pulse.Compat.canOverlay(app)) {
            app.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return false
        }
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = app.resources.displayMetrics
        // the window has the picture's own shape: a fixed 16:9 or 9:16 one left black bands around every other video
        fun shape(s: VideoSize?): Float? = s?.takeIf { it.width > 0 && it.height > 0 }?.let { (it.height / (it.width * it.pixelWidthHeightRatio.coerceAtLeast(.01f))).coerceIn(.4f, 2.4f) }
        var ratio = shape(p.videoSize) ?: shape(size) ?: (9f / 16f)
        val w = (d.widthPixels * if (ratio > 1f) .24f else .32f).toInt()
        val h = (w * ratio).toInt()
        val minW = (d.widthPixels * .18f).toInt(); val maxW = d.widthPixels
        val margin = (12 * d.density).toInt()
        val lp = WindowManager.LayoutParams(
            w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = d.widthPixels - w - margin; y = d.heightPixels / 3 }
        val o = MiniOwner().also { it.start() }
        // the close target: a round button at the bottom middle of the screen, shown only while the window is dragged
        val dismissLp = WindowManager.LayoutParams(
            (48 * d.density).toInt(), (48 * d.density).toInt(), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = (48 * d.density).toInt() }
        val dismiss = ComposeView(app).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setContent {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
                    LineClose(20.dp)
                }
            }
        }
        var dragging = false
        // the window size is state, so the picture follows a pinch
        val winSize = mutableStateOf(androidx.compose.ui.unit.IntSize(w, h))
        val v = ComposeView(app).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            // no activity behind this window: the back dispatcher the compose code may ask for is its own
            val back = object : androidx.activity.OnBackPressedDispatcherOwner {
                override val lifecycle: Lifecycle get() = o.lifecycle
                override val onBackPressedDispatcher = androidx.activity.OnBackPressedDispatcher()
            }
            setContent {
                androidx.compose.runtime.CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides back) {
                    MiniBody(
                        p = p,
                        w = with(LocalDensity.current) { winSize.value.width.toDp() },
                        h = with(LocalDensity.current) { winSize.value.height.toDp() },
                        onDragStart = {
                            dragging = true
                            if (dismiss.parent == null) runCatching { wm.addView(dismiss, dismissLp) }
                        },
                        onDrag = { dx, dy -> lp.x += dx.toInt(); lp.y += dy.toInt(); runCatching { wm.updateViewLayout(this, lp) } },
                        onEnd = { vx, vy ->
                            dragging = false
                            runCatching { wm.removeView(dismiss) }
                            val screenW = d.widthPixels
                            val screenH = d.heightPixels
                            val cx = lp.x + lp.width / 2
                            val cy = lp.y + lp.height
                            // dropped on the close target at the bottom middle: the window closes
                            val onTarget = abs(cx - screenW / 2) < 90 * d.density && cy > screenH - 170 * d.density
                            if (onTarget) hide(app)
                            else fling(this, lp, wm, vx, vy, screenW, screenH, margin)
                        },
                        onPinchEnd = { animateSize(app, lp, this, wm, winSize, minW, maxW, d.widthPixels, d.heightPixels, ratio, margin) },
                        onZoom = { z ->
                            val nw = (lp.width * z).toInt().coerceIn(minW, maxW)
                            lp.width = nw; lp.height = (nw * ratio).toInt()
                            winSize.value = androidx.compose.ui.unit.IntSize(lp.width, lp.height)
                            // keep the window inside the screen after a size change
                            lp.x = min(max(lp.x, 0), d.widthPixels - lp.width); lp.y = min(max(lp.y, 0), d.heightPixels - lp.height)
                            runCatching { wm.updateViewLayout(this, lp) }
                        },
                        onClose = { hide(app) },
                        // back to the full player: the same video, at the same place
                        onExpand = {
                            val uri = p.currentMediaItem?.localConfiguration?.uri
                            val at = p.currentPosition
                            // the place is kept as the player's own resume point, so the full player opens there
                            p.currentMediaItem?.mediaId?.takeIf { it.isNotEmpty() }?.let { id -> runCatching { VideoPrefs(app).setResume(id, at, p.duration) } }
                            hide(app)
                            if (uri != null) runCatching {
                                app.startActivity(Intent(app, com.umutk.pulse.ExtraToolActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, "video/*")
                                    .putExtra("route", "video").putExtra("start_ms", at).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            }
                        },
                        cues = cues, cueDelay = cueDelay,
                        onShape = { vs ->
                            val n = shape(vs)
                            if (n != null && abs(n - ratio) > .01f) {
                                // the next video has another shape: about the same area, still on the screen
                                val area = lp.width.toFloat() * lp.height
                                ratio = n
                                lp.width = kotlin.math.sqrt(area / n).toInt().coerceIn(minW, maxW); lp.height = (lp.width * n).toInt()
                                lp.x = min(max(lp.x, 0), max(0, d.widthPixels - lp.width)); lp.y = min(max(lp.y, 0), max(0, d.heightPixels - lp.height))
                                winSize.value = androidx.compose.ui.unit.IntSize(lp.width, lp.height)
                                runCatching { wm.updateViewLayout(this, lp) }
                            }
                        },
                    )
                }
            }
        }
        view = v; owner = o; held = p
        return runCatching { wm.addView(v, lp) }.isSuccess.also { ok -> if (!ok) { view = null; owner = null; held = null; o.stop() } }
    }

    /** Closes the mini window and releases its player (the video stops). */
    fun hide(ctx: Context) {
        val app = ctx.applicationContext
        val v = view ?: return
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        runCatching { wm.removeView(v) }
        owner?.stop(); owner = null; view = null
        held?.release(); held = null
        runCatching { app.stopService(Intent(app, com.umutk.pulse.extras.video.VideoSessionService::class.java)) }
    }
}

/**
 * The window thrown, as Android's own picture-in-picture moves: where the throw would carry it is worked out from the finger's speed, the window goes to the
 * nearer side of the screen at that height (kept inside the screen) and settles there, quick at first and slowing down at the end.
 */
private fun fling(v: View, lp: WindowManager.LayoutParams, wm: WindowManager, vx0: Float, vy0: Float, screenW: Int, screenH: Int, margin: Int) {
    val handler = android.os.Handler(android.os.Looper.getMainLooper())
    val vx = vx0.coerceIn(-8000f, 8000f); val vy = vy0.coerceIn(-8000f, 8000f)
    val fromX = lp.x.toFloat(); val fromY = lp.y.toFloat()
    // a quarter of a second of the throw's speed decides the side and the height
    val projX = fromX + vx * .25f; val projY = fromY + vy * .25f
    val toX = if (projX + lp.width / 2f < screenW / 2f) margin.toFloat() else (screenW - lp.width - margin).toFloat()
    val toY = projY.coerceIn(margin * 4f, (screenH - lp.height - margin * 4).toFloat())
    val frames = 18
    for (i in 1..frames) handler.postDelayed({
        if (v.parent == null) return@postDelayed
        val t = i / frames.toFloat()
        val e = 1f - (1f - t) * (1f - t) * (1f - t)
        lp.x = (fromX + (toX - fromX) * e).toInt(); lp.y = (fromY + (toY - fromY) * e).toInt()
        runCatching { wm.updateViewLayout(v, lp) }
    }, i * 16L)
}

/** Animates the window to the nearest allowed size (between [minW] and [maxW]) and keeps it on the screen; about 0.2 s, eased. */
private fun animateSize(
    ctx: Context, lp: WindowManager.LayoutParams, v: View, wm: WindowManager, winSize: androidx.compose.runtime.MutableState<androidx.compose.ui.unit.IntSize>,
    minW: Int, maxW: Int, screenW: Int, screenH: Int, ratio: Float, margin: Int,
) {
    val from = lp.width
    val to = from.coerceIn(minW, maxW)
    if (to == from) return
    val handler = android.os.Handler(android.os.Looper.getMainLooper())
    val steps = 12
    for (i in 1..steps) {
        handler.postDelayed({
            // ease-out: fast at first, then slowing down into the final size
            val t = i / steps.toFloat()
            val e = 1f - (1f - t) * (1f - t)
            val nw = (from + (to - from) * e).toInt()
            lp.width = nw; lp.height = (nw * ratio).toInt()
            lp.x = min(max(lp.x, margin), screenW - lp.width - margin)
            lp.y = min(max(lp.y, margin), screenH - lp.height - margin)
            winSize.value = androidx.compose.ui.unit.IntSize(lp.width, lp.height)
            runCatching { wm.updateViewLayout(v, lp) }
        }, (i * 16L))
    }
}

/** The close cross as a thin white line in every look, like the other buttons of the small window. */
@Composable
private fun LineClose(size: Dp) = androidx.compose.runtime.CompositionLocalProvider(com.umutk.pulse.LocalIconStyleOverride provides "line") { PIcon("close", Color.White, size) }

@Composable
private fun MiniBody(
    p: Player, w: Dp, h: Dp, onDragStart: () -> Unit, onDrag: (Float, Float) -> Unit, onEnd: (Float, Float) -> Unit,
    onZoom: (Float) -> Unit, onPinchEnd: () -> Unit, onClose: () -> Unit, cues: List<SubCue>? = null, cueDelay: Long = 0L, onExpand: () -> Unit = {}, onShape: (VideoSize) -> Unit = {},
) {
    // a narrow window (an upright video): only the main buttons, no time line, so nothing is cut at the sides
    val narrow = w < 170.dp
    fun readTitle() = p.currentMediaItem?.mediaMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
        ?: p.currentMediaItem?.localConfiguration?.uri?.lastPathSegment.orEmpty()
    var title by remember(p) { mutableStateOf(readTitle()) }
    // the subtitle file picked in the player goes on in the small window: its line for the moment, ten times a second
    var subView by remember { mutableStateOf<androidx.media3.ui.SubtitleView?>(null) }
    LaunchedEffect(cues, subView) {
        val list = cues ?: return@LaunchedEffect
        val sv = subView ?: return@LaunchedEffect
        var last = "\u0000"
        while (true) {
            val text = cueAt(list, p.currentPosition - cueDelay)
            if (text != last) { last = text; sv.setCues(if (text.isEmpty()) emptyList() else listOf(androidx.media3.common.text.Cue.Builder().setText(text).build().centeredForVideo())) }
            delay(100)
        }
    }
    val density = LocalDensity.current
    val wPx = with(density) { w.toPx() }
    var playing by remember { mutableStateOf(p.isPlaying) }
    var shown by remember { mutableStateOf(false) }
    var speedIdx by remember { mutableIntStateOf(0) }
    DisposableEffect(p) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onVideoSizeChanged(videoSize: VideoSize) { onShape(videoSize) }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) { title = readTitle() }
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) { title = readTitle() }
        }
        p.addListener(l)
        onDispose { p.removeListener(l) }
    }
    // the controls go away on their own while the video plays; a tap brings them back
    LaunchedEffect(shown, playing) { if (shown && playing) { delay(2500); shown = false } }

    Box(
        Modifier.size(w, h).clip(RoundedCornerShape(18.dp)).background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { shown = !shown },
                    onDoubleTap = { off ->
                        val back = off.x < wPx / 2f
                        val target = if (back) max(0L, p.currentPosition - 10_000L) else p.currentPosition + 10_000L
                        p.seekTo(target); shown = true
                    },
                )
            }
            .pointerInput(Unit) {
                // two fingers: the window grows or shrinks with the pinch
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var prev = -1f
                    var pinching = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val down = ev.changes.filter { it.pressed }
                        if (down.size >= 2) {
                            val dist = (down[0].position - down[1].position).getDistance()
                            if (prev > 0f && dist > 0f) onZoom(dist / prev)
                            prev = dist
                            pinching = true
                            ev.changes.forEach { it.consume() }
                        } else {
                            // the pinch ended (a finger came up): the window settles into its allowed size
                            if (pinching) { pinching = false; prev = -1f; onPinchEnd() }
                        }
                        if (down.isEmpty()) break
                    }
                }
            }
            .pointerInput(Unit) {
                val vt = VelocityTracker()
                // the window moves with the finger, so the finger's place inside it hardly changes: the speed is measured on the sum of the moves
                var sum = androidx.compose.ui.geometry.Offset.Zero
                detectDragGestures(
                    onDragStart = { vt.resetTracking(); sum = androidx.compose.ui.geometry.Offset.Zero; onDragStart() },
                    onDrag = { change, drag ->
                        change.consume()
                        sum += drag
                        vt.addPosition(change.uptimeMillis, sum)
                        onDrag(drag.x, drag.y)
                    },
                    onDragEnd = { val v = vt.calculateVelocity(); onEnd(v.x, v.y) },
                )
            },
    ) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    useController = false
                    resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    player = p
                    subtitleView?.applySubPrefs(VideoPrefs(c), pip = true)
                    subView = subtitleView
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (shown) {
            // the full player at the top left, the speed and close at the top right (as Android's own picture-in-picture)
            val b = if (narrow) 28.dp else 34.dp
            Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(b).clip(RoundedCornerShape(b / 2)).background(Color(0x99000000)).clickable { onExpand() },
                    contentAlignment = Alignment.Center) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.OpenInFull, null, Modifier.size(16.dp), tint = Color.White) }
                Text(
                    title, Modifier.weight(1f).then(com.umutk.pulse.nameMarquee()),
                    color = Color.White, fontSize = if (narrow) 9.sp else 11.sp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                )
                if (!narrow) Box(Modifier.size(b).clip(RoundedCornerShape(b / 2)).background(Color(0x99000000)).clickable {
                    speedIdx = (speedIdx + 1) % 4; p.setPlaybackSpeed(listOf(1f, 1.5f, 2f, .5f)[speedIdx])
                }, contentAlignment = Alignment.Center) {
                    Text(speedLabel(p.playbackParameters.speed), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(b).clip(RoundedCornerShape(b / 2)).background(Color(0x99000000)).clickable { onClose() },
                    contentAlignment = Alignment.Center) { LineClose(16.dp) }
            }
            // back 10 s, play / pause, forward 10 s in the middle; the time and a bar to seek with at the foot
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!narrow) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x99000000)).clickable { p.seekTo(max(0L, p.currentPosition - 10_000L)); shown = true }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(com.umutk.pulse.R.drawable.pip_back10), null, Modifier.size(20.dp), tint = Color.White)
                }
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(Color(0x99000000)).clickable {
                    if (p.isPlaying) p.pause() else p.play()
                    shown = true
                }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(if (playing) com.umutk.pulse.R.drawable.pip_pause else com.umutk.pulse.R.drawable.pip_play), null, Modifier.size(26.dp), tint = Color.White)
                }
                if (!narrow) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x99000000)).clickable { p.seekTo(p.currentPosition + 10_000L); shown = true }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(com.umutk.pulse.R.drawable.pip_fwd10), null, Modifier.size(20.dp), tint = Color.White)
                }
            }
            var pos by remember { androidx.compose.runtime.mutableLongStateOf(p.currentPosition) }
            val dur = p.duration.coerceAtLeast(0L)
            LaunchedEffect(Unit) { while (true) { pos = p.currentPosition; delay(500) } }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000)))).padding(horizontal = 10.dp, vertical = 6.dp)) {
                if (!narrow) Text(miniClock(pos) + " / " + miniClock(dur), color = Color.White, fontSize = 10.sp)
                // a thin bar: a tap or a drag along it seeks
                Box(Modifier.fillMaxWidth().height(18.dp).pointerInput(dur) {
                    fun seek(x: Float) { if (dur > 0L) { val t = (x / size.width).coerceIn(0f, 1f); pos = (dur * t).toLong(); p.seekTo(pos); shown = true } }
                    awaitEachGesture {
                        val d = awaitFirstDown(); d.consume(); seek(d.position.x)
                        while (true) { val ev = awaitPointerEvent(); val c = ev.changes.firstOrNull() ?: break; if (!c.pressed) break; c.consume(); seek(c.position.x) }
                    }
                }, contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF)))
                    Box(Modifier.fillMaxWidth(if (dur > 0L) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White))
                }
            }
        }
    }
}

private fun speedLabel(s: Float): String = (if (s % 1f == 0f) "${s.toInt()}" else "$s") + "x"

private fun miniClock(ms: Long): String { val t = ms / 1000; val h = t / 3600; val m = t % 3600 / 60; val sec = t % 60; return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec) }
