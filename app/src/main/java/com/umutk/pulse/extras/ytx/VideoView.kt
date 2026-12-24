package com.umutk.pulse.extras.ytx

import androidx.compose.animation.core.animateFloat
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import com.umutk.pulse.extras.ytx.glass.Backdrop
import com.umutk.pulse.extras.ytx.glass.layerBackdrop
import com.umutk.pulse.extras.ytx.glass.rememberLayerBackdrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import com.umutk.pulse.extras.ui.drawComet
import com.umutk.pulse.extras.ui.drawCat
import com.umutk.pulse.extras.ui.drawCatRainbow
import com.umutk.pulse.extras.ui.drawKnobPicture
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.umutk.pulse.extras.ui.drawMascot






@Composable
fun VideoContent(
    state: PlayerState,
    fullscreen: Boolean,
    onCollapse: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    controlsAlpha: () -> Float = { 1f },

    interactive: Boolean = true,
    onInactiveTap: () -> Unit = {},

    portraitEdgeScrub: Boolean = false,
    // a pull down on the stage follows the finger (the player shrinks as it is pulled) and settles on release; null: the old one-step collapse
    onPullDown: ((Float) -> Unit)? = null,
    onPullEnd: ((Float) -> Unit)? = null,
    showCaptionOverlay: Boolean = true,
) {


    var controlsVisible by remember { mutableStateOf(false) }
    var chaptersOpen by remember(state.current?.id) { mutableStateOf(false) }
    var touchedAt by remember { mutableLongStateOf(0L) }
    fun touched() { touchedAt = System.nanoTime() }
    SideEffect { state.videoControlsVisible = controlsVisible }
    LaunchedEffect(controlsVisible, state.isPlaying, touchedAt) {
        // A TV remote has no way to bring hidden controls back on its own, so they stay up.
        if (controlsVisible && state.isPlaying && !TvMode.isTv) {
            delay(Motion.ControlsHideMs)
            controlsVisible = false
        }
    }
    val reduced = rememberReducedMotion()
    val visibleAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(160, easing = Motion.Emphasized),
        label = "controlsAlpha",
    )



    var burstSide by remember { mutableIntStateOf(1) }
    var burstSeconds by remember { mutableIntStateOf(0) }
    var burstTaps by remember { mutableIntStateOf(0) }
    var burstActive by remember { mutableStateOf(false) }
    LaunchedEffect(burstTaps) {
        if (burstTaps == 0) return@LaunchedEffect
        delay(SeekBurstWindowMs)
        burstActive = false
    }

    val nudge = remember { Animatable(0f) }
    LaunchedEffect(burstTaps) {
        if (burstTaps > 0 && !reduced) nudge.animateTo(0f, keyframes { durationMillis = 440; 1f at 130 })
    }
    LaunchedEffect(interactive) {
        if (!interactive) {
            controlsVisible = false
            burstActive = false
            state.endScrubDragging()
            state.endHoldSpeed()
        }
    }
    val currentInteractive by androidx.compose.runtime.rememberUpdatedState(interactive)
    val currentInactiveTap by androidx.compose.runtime.rememberUpdatedState(onInactiveTap)
    fun toggleControls() { controlsVisible = !controlsVisible; touched() }
    fun seekStep(side: Int) {
        val moved = state.seekBy(side * SeekStepMs)
        burstSeconds += ((abs(moved) + 500) / 1000).toInt()
        burstTaps++
    }
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val activity = context as? Activity
    var gestureHud by remember { mutableStateOf<Pair<ImageVector, Pair<String, Float>>?>(null) }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(1200)
            gestureHud = null
        }
    }

    val pip = LocalPictureInPicture.current
    val videoBackdrop = rememberLayerBackdrop()
    val view = LocalView.current
    val currentView by rememberUpdatedState(view)
    val fullscreenControlsScrub = fullscreen && !portraitEdgeScrub
    val scrubbing = state.scrubDragging
    val scrubPreviewMs = state.scrubPreviewMs
    val zoomState = rememberTransformableState { zoomChange, panChange, _ ->
        if (interactive) {
            state.videoZoom = (state.videoZoom * zoomChange).coerceIn(MIN_VIDEO_ZOOM, MAX_VIDEO_ZOOM)
            // moving the picture sideways while zoomed in (zoomed out it sits in the middle)
            if (state.videoZoom > 1.02f) { state.videoPanX += panChange.x; state.videoPanY += panChange.y } else { state.videoPanX = 0f; state.videoPanY = 0f }
        }
    }
    // the zoom never stays after leaving full screen / the open player (it used to come back broken on the next open)
    LaunchedEffect(fullscreen, interactive) { state.videoZoom = 1f; state.videoPanX = 0f; state.videoPanY = 0f }
    LaunchedEffect(state.current?.id) {
        state.current?.id?.let { ScrubStoryboards.preload(it) }
    }
    val tvKeys = Modifier.onPreviewKeyEvent { e ->
        if (!TvMode.isTv || !interactive || e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (e.key) {
            Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                state.togglePlay()
                controlsVisible = true
                touched()
                true
            }
            Key.MediaNext, Key.MediaFastForward -> {
                state.seekBy(10_000)
                controlsVisible = true
                touched()
                true
            }
            Key.MediaPrevious, Key.MediaRewind -> {
                state.seekBy(-10_000)
                controlsVisible = true
                touched()
                true
            }
            else -> {
                val dpad = e.key == Key.DirectionUp || e.key == Key.DirectionDown ||
                    e.key == Key.DirectionLeft || e.key == Key.DirectionRight ||
                    e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                if (dpad && !controlsVisible) {
                    controlsVisible = true
                    touched()
                    true
                } else {
                    false
                }
            }
        }
    }
    Box(modifier.background(Color.Black).then(tvKeys).onGloballyPositioned { pip?.videoBounds = it.boundsInWindow() }.pointerInput(state, portraitEdgeScrub) {
        val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
        val holdSpeedMs = Motion.HoldSpeedMs
        coroutineScope {

            var seekWindow: Job? = null
            var pendingSide = 0
            var pendingAt = 0L
            awaitEachGesture {
                val down = awaitFirstDown()
                if (portraitEdgeScrub && down.position.y >= size.height - EdgeScrubTouchPadAbove.roundToPx()) {
                    return@awaitEachGesture
                }
                if (fullscreen && down.position.y <= with(viewConfiguration) { 120f }) {
                    return@awaitEachGesture
                }
                // a dead zone round the whole edge of the picture: a touch that starts there (the system's swipes for the quick panel, the notifications, back and home) does nothing here
                val dead = 28.dp.toPx()
                if (down.position.x < dead || down.position.x > size.width - dead || down.position.y < dead || down.position.y > size.height - dead) {
                    return@awaitEachGesture
                }
                down.consume()
                if (!currentInteractive) {
                    if (onPullDown == null) {
                        waitForUpOrCancellation()
                        currentInactiveTap()
                        return@awaitEachGesture
                    }
                    val startY = down.position.y
                    var lastY = startY
                    var dragging = false
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val totalY = change.position.y - startY
                        val totalX = change.position.x - down.position.x
                        if (!dragging && kotlin.math.abs(totalY) > 24.dp.toPx() &&
                            kotlin.math.abs(totalY) > kotlin.math.abs(totalX) * 1.5f
                        ) dragging = true
                        if (dragging) {
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            onPullDown(change.position.y - lastY)
                        }
                        lastY = change.position.y
                    }
                    if (dragging) onPullEnd?.invoke(tracker.calculateVelocity().y) else currentInactiveTap()
                    return@awaitEachGesture
                }
                if (state.error != null) {
                    waitForUpOrCancellation()
                    return@awaitEachGesture
                }

                val startTime = System.currentTimeMillis()
                val downX = down.position.x / size.width
                val downY = down.position.y
                var isDraggingGesture = false
                var lastY = downY

                var verticalSwipeHandled = false
                var volStart = -1f
                var volAnchorY = 0f
                var zoomStart = state.videoZoom
                // Left/right adjust brightness and volume; the middle zooms in fullscreen.
                val gestureZone = if (!VideoGestureSettings.enabled) 0 else if (downX < 0.4f) 1 else if (downX > 0.6f) 2 else 0
                var pullMode = false
                var zoomMode = false
                val pullTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                fun applyDrag(change: androidx.compose.ui.input.pointer.PointerInputChange, dy: Float) {
                    change.consume()
                    if (zoomMode) {
                        state.videoZoom = videoZoomAfterSwipe(
                            zoomStart,
                            downY - change.position.y,
                            size.height.toFloat(),
                        )
                        lastY = change.position.y
                        return
                    }
                    if (pullMode) {
                        pullTracker.addPosition(change.uptimeMillis, change.position)
                        onPullDown?.invoke(-dy)
                        lastY = change.position.y
                        return
                    }
                    if (gestureZone == 1 && activity != null) {
                        val attrs = activity.window.attributes
                        val cur = if (attrs.screenBrightness < 0f) 0.5f else attrs.screenBrightness
                        val nb = (cur + (dy / size.height) * 1.2f).coerceIn(0.01f, 1f)
                        attrs.screenBrightness = nb
                        activity.window.attributes = attrs
                        gestureHud = Pair(Icons.Rounded.BrightnessMedium, Pair("Brightness", nb))
                    } else if (gestureZone == 2 && audioManager != null) {
                        val maxV = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val curV = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        if (volStart < 0f) { volStart = curV.toFloat(); volAnchorY = downY }
                        val target = (volStart + (volAnchorY - change.position.y) / (size.height * .6f) * maxV).coerceIn(0f, maxV.toFloat())
                        // continuous: the phone's step above the level, and the player's own volume for the part in between (no jumps of one step, 20 → 26 %)
                        val nv = kotlin.math.ceil(target - 0.001f).toInt().coerceIn(0, maxV)
                        if (nv != curV) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nv, 0)
                        val fine = if (nv == 0) 0f else (target / nv).coerceIn(0f, 1f)
                        state.fineVolume = if (nv == 0) 1f else fine
                        state.controller?.volume = if (nv == 0) 0f else fine
                        val icon = if (target < 0.01f) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp
                        gestureHud = Pair(icon, Pair("Volume", target / maxV.toFloat()))
                    }
                    lastY = change.position.y
                }
                val upEarly = withTimeoutOrNull(holdSpeedMs) {
                    var event = awaitPointerEvent()
                    while (event.changes.any { it.pressed }) {
                        val change = event.changes.firstOrNull { it.pressed }
                        if (change != null) {
                            val dy = lastY - change.position.y
                            val totalDy = downY - change.position.y
                            val totalDx = down.position.x - change.position.x

                            val isVerticalIntent = kotlin.math.abs(totalDy) > kotlin.math.abs(totalDx) * 1.5f

                            // full screen, or the tall black stage of the cinema view: the sides set brightness and volume
                            if (fullscreen || (size.height > size.width * 1.2f && gestureZone != 0)) {
                                if (!isDraggingGesture && fullscreen && gestureZone == 0 && isVerticalIntent && kotlin.math.abs(totalDy) > 24f) {
                                    // the full-screen player's own swipe takes it (down: leave full screen, up: the suggestions)
                                    verticalSwipeHandled = true
                                    return@withTimeoutOrNull null
                                }
                                if (!isDraggingGesture && isVerticalIntent && kotlin.math.abs(totalDy) > 24f && gestureZone != 0) {
                                    isDraggingGesture = true
                                    // the drag goes on after the hold-speed wait is over: leave this loop and carry on below
                                    applyDrag(change, dy)
                                    return@withTimeoutOrNull null
                                }
                            } else {


                                if (onPullDown != null && !isDraggingGesture && isVerticalIntent && kotlin.math.abs(totalDy) > 24f) {
                                    pullMode = true; isDraggingGesture = true
                                    applyDrag(change, dy)
                                    return@withTimeoutOrNull null
                                }
                                if (onPullDown == null && !verticalSwipeHandled && isVerticalIntent && kotlin.math.abs(totalDy) > 90f) {
                                    verticalSwipeHandled = true
                                    change.consume()
                                    if (totalDy < -90f) {
                                        onCollapse()
                                    } else {
                                        onToggleFullscreen()
                                    }
                                    return@withTimeoutOrNull null
                                }
                            }
                        }
                        event = awaitPointerEvent()
                    }
                    event.changes.firstOrNull()
                }

                if (isDraggingGesture) {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.pressed } ?: break
                        applyDrag(c, lastY - c.position.y)
                    }
                    if (pullMode) onPullEnd?.invoke(pullTracker.calculateVelocity().y)
                    return@awaitEachGesture
                }
                if (verticalSwipeHandled) {
                    return@awaitEachGesture
                }

                if (upEarly == null) {
                    val elapsed = System.currentTimeMillis() - startTime

                    if (elapsed >= holdSpeedMs - 80L) {
                        seekWindow?.cancel()
                        if (!state.scrubDragging && state.beginHoldSpeed()) {
                            currentView.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            controlsVisible = false
                            burstActive = false
                            waitForUpOrCancellation()?.consume()
                            state.endHoldSpeed()
                        } else {
                            waitForUpOrCancellation()?.consume()
                        }
                    }
                    return@awaitEachGesture
                }
                val up = upEarly
                up.consume()
                val x = up.position.x / size.width
                val side = if (x < 0.4f) -1 else if (x > 0.6f) 1 else 0
                if (burstActive && side == burstSide) { seekStep(side); return@awaitEachGesture }
                burstActive = false
                val inSeekWindow = seekWindow?.isActive == true
                seekWindow?.cancel()
                if (side == 0) {
                    if (kotlin.math.abs(state.videoZoom - 1f) > 0.05f) {
                        state.resetZoom()
                    } else {
                        toggleControls()
                    }
                } else if (inSeekWindow && side == pendingSide && up.uptimeMillis - pendingAt < doubleTapMs) {
                    controlsVisible = false
                    burstSide = side
                    burstSeconds = 0
                    burstActive = true
                    seekStep(side)
                } else {
                    toggleControls()
                    pendingSide = side
                    pendingAt = up.uptimeMillis
                    seekWindow = launch { delay(doubleTapMs) }
                }
            }
        }
    }) {
        Box(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .transformable(state = zoomState),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(videoBackdrop)
                    .aspectFit(state.videoAspect, cover = state.zoomToFill)
                    .graphicsLayer {
                        val n = nudge.value
                        translationX = burstSide * 5.dp.toPx() * n
                        val z = state.videoZoom
                        val lim = z.coerceAtLeast(1f)
                        val mx = size.width * (lim - 1f) / 2f; val my = size.height * (lim - 1f) / 2f
                        translationX += state.videoPanX.coerceIn(-mx, mx); translationY = state.videoPanY.coerceIn(-my, my)
                        scaleX = (1f + 0.03f * n) * z
                        scaleY = (1f + 0.03f * n) * z
                    },
            ) {


                Thumbnail(
                    state.current?.thumbnail,
                    Modifier.fillMaxSize().graphicsLayer { alpha = if (scrubbing) 0f else 1f },
                    radius = 0,
                )
                LocalVideoSurface.current(Modifier.fillMaxSize())
                if (scrubbing && scrubPreviewMs != null) {
                    ScrubVideoPreview(
                        state.current?.id,
                        scrubPreviewMs,
                        Modifier.fillMaxSize(),
                    )
                }
            }
        }
        var showZoomPill by remember { mutableStateOf(false) }
        LaunchedEffect(state.videoZoom) {
            if (kotlin.math.abs(state.videoZoom - 1f) > 0.05f) {
                showZoomPill = true
                delay(2_000)
                showZoomPill = false
            } else {
                showZoomPill = false
            }
        }
        val zoomAlpha by animateFloatAsState(
            targetValue = if (showZoomPill || controlsVisible) 1f else 0f,
            animationSpec = tween(300),
            label = "zoomPillAlpha"
        )
        if (kotlin.math.abs(state.videoZoom - 1f) > 0.05f && zoomAlpha > 0f) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .graphicsLayer { alpha = zoomAlpha }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.75f))
                    .clickable { state.resetZoom() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${(state.videoZoom * 100).roundToInt()}%  ·  Reset",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        // the tall black stage of the cinema view: the buttons sit at the top and the bottom of the screen and the bar at its foot (the picture stays in the middle, free)
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val tallStage = maxHeight > maxWidth * 1.2f
        Box(if (tallStage) Modifier.fillMaxSize().systemBarsPadding().padding(vertical = 8.dp) else Modifier.fillMaxSize()) {
        if (!scrubbing) {
            SeekBurstPill(burstSide, burstSeconds, burstTaps, burstActive, fullscreen)
        }
        if (state.holdSpeedActive) {
            HoldSpeedPill(Modifier.align(Alignment.TopCenter).padding(top = 12.dp).graphicsLayer { alpha = controlsAlpha() })
        }
        gestureHud?.let { (icon, info) ->
            GestureHUD(icon = icon, label = info.first, percent = info.second, modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp))
        }

        val error = state.error
        if (error != null) {
            ErrorPanel(error, onRetry = state::retry, onCollapse = onCollapse)
            return@Box
        }

        // the comments panel starts under the picture, so the video and its controls stay usable beside it; any other sheet (speed, quality ...) covers them
        val sheetBlocks = state.sheet != null && state.sheet != PlayerSheet.Comments
        val enabled = controlsVisible && interactive && !sheetBlocks

        if (!scrubbing && !controlsVisible && (state.isBuffering || (state.loading && state.details == null))) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.align(Alignment.Center).size(36.dp))
        }
        if (!scrubbing) {
            SkippedNote(state, Modifier.align(Alignment.TopCenter).padding(top = 12.dp).graphicsLayer { alpha = controlsAlpha() })
        }

        if (!scrubbing && !controlsVisible) {
            state.askSegment?.let { segment ->
                SkipSegmentPill(segment, enabled = true, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, top = 12.dp, bottom = 40.dp)) {
                    touched(); state.skipSegment(segment)
                }
            }
        }
        // a sheet at the side or the bottom is open: the player's own controls go away behind it (they showed through the glass)
        val chromeAlpha = if (scrubbing || sheetBlocks) 0f else visibleAlpha * controlsAlpha()
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = chromeAlpha }) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.5f),
                        0.32f to Color.Black.copy(alpha = 0.08f),
                        0.58f to Color.Black.copy(alpha = 0.08f),
                        1f to Color.Black.copy(alpha = 0.62f),
                    ),
                ),
            )
            val edge = if (fullscreen) {
                Modifier.fullscreenControlsHorizontalInsets().padding(vertical = FullscreenControlsVerticalPad)
            } else {
                Modifier
            }
            Box(Modifier.fillMaxSize().then(edge)) {

                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .then(if (fullscreen) Modifier.statusBarsPadding() else Modifier)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (fullscreen) {
                        GlassButton(Icons.AutoMirrored.Rounded.ArrowBack, "Exit fullscreen", enabled, size = 32.dp, iconSize = 20.dp, backdrop = videoBackdrop) {
                            touched()
                            onToggleFullscreen()
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            state.current?.title.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // the status bar is hidden in full screen: the time and the battery stand here instead
                        FullscreenClock()
                        Spacer(Modifier.width(8.dp))
                    } else {
                        GlassButton(Icons.Rounded.KeyboardArrowDown, "Minimize", enabled, size = 32.dp, iconSize = 22.dp, backdrop = videoBackdrop) {
                            touched()
                            onCollapse()
                        }
                        Spacer(Modifier.weight(1f))
                    }


                    GlassButton(
                        if (state.zoomToFill) Icons.Rounded.AspectRatio else Icons.Rounded.CropFree,
                        if (state.zoomToFill) "Fit to screen" else "Fill screen",
                        enabled,
                        size = 32.dp,
                        iconSize = 18.dp,
                        tinted = state.zoomToFill,
                        backdrop = videoBackdrop,
                    ) {
                        touched()
                        state.toggleZoomToFill()
                    }
                    Spacer(Modifier.width(6.dp))


                    if (pip?.supported == true) {
                        GlassButton(Icons.Rounded.PictureInPictureAlt, "Picture-in-picture", enabled, size = 32.dp, iconSize = 18.dp, backdrop = videoBackdrop) {
                            controlsVisible = false
                            if (!pip.enter(state.videoAspect)) state.actionMessage = "Picture-in-picture is turned off for YTXTube in Settings."
                        }
                        Spacer(Modifier.width(6.dp))
                    }


                    GlassButton(Icons.Rounded.Settings, "Playback settings", enabled, size = 32.dp, iconSize = 20.dp, backdrop = videoBackdrop) {
                        touched()
                        state.sheet = PlayerSheet.Settings
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 52.dp else 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val skip = if (fullscreen) 50.dp else 43.dp
                    GlassButton(Icons.Rounded.SkipPrevious, "Previous video", enabled, size = skip, iconSize = skip * 0.6f, backdrop = videoBackdrop) {
                        touched(); state.skipPrevious()
                    }
                    val playGlass = Modifier.liquidGlass(
                        videoBackdrop,
                        glassSpec(
                            shape = CircleShape,
                            tint = glassOverlayFill(0.5f),
                            blur = 20.dp,
                            refractionHeight = 12.dp,
                            refractionAmount = 20.dp,
                        ),
                    )
                    MorphPlayButton(
                        playing = state.isPlaying,
                        buffering = state.isBuffering || (state.loading && state.details == null),
                        size = if (fullscreen) 70.dp else 61.dp,

                        container = Color.Transparent,
                        content = Color.White,
                        enabled = enabled,
                        backdrop = playGlass,
                        glass = true,
                    ) { touched(); state.togglePlay() }
                    GlassButton(Icons.Rounded.SkipNext, "Next video", enabled, size = skip, iconSize = skip * 0.6f, backdrop = videoBackdrop) {
                        touched(); state.skipNextVideo()
                    }
                }
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(
                            start = if (fullscreenControlsScrub) 0.dp else 14.dp,
                            end = if (fullscreenControlsScrub) 0.dp else 8.dp,
                            bottom = EdgeScrubTimeRowBottomPad +
                                if (fullscreenControlsScrub) FullscreenControlsLift else 0.dp,
                        ),
                ) {
                    Row(
                        Modifier.height(EdgeScrubTimeRowHeight),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Isolated { Text(formatDuration(state.scrubPreviewMs ?: state.positionMs), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Text(
                            " / " + formatDuration(state.durationMs),
                            color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        )
                        Box(Modifier.weight(1f).padding(end = 6.dp)) { ChapterLabel(state) { touched(); chaptersOpen = true } }
                        state.askSegment?.let { segment ->
                            SkipSegmentPill(segment, enabled = true) { touched(); state.skipSegment(segment) }
                            Spacer(Modifier.width(6.dp))
                        }
                        val hlFull = rememberHighlight(state)
                        // read as a yes/no that changes once, not as the place itself (that composed the whole control row four times a second)
                        val beforeHlFull by remember(hlFull) { derivedStateOf { hlFull != null && state.positionMs < hlFull - 3000 } }
                        if (state.askSegment == null && hlFull != null && SponsorBlock.enabled && beforeHlFull) {
                            HighlightPill(hlFull, true) { touched(); state.seekTo(hlFull) }
                            Spacer(Modifier.width(6.dp))
                        }
                        if (PlayerControlSettings.showQuickControls) {
                            GlassButton(
                                Icons.Rounded.Speed,
                                "Playback speed",
                                enabled,
                                size = 34.dp,
                                iconSize = 20.dp,
                                tinted = false,
                                backdrop = videoBackdrop,
                            ) { touched(); state.sheet = PlayerSheet.Speed }
                            Spacer(Modifier.width(4.dp))
                            GlassButton(
                                Icons.Rounded.HighQuality,
                                "Quality",
                                enabled,
                                size = 34.dp,
                                iconSize = 20.dp,
                                tinted = false,
                                backdrop = videoBackdrop,
                            ) { touched(); state.sheet = PlayerSheet.Quality }
                            Spacer(Modifier.width(4.dp))
                        }
                        GlassButton(
                            if (fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            if (fullscreen) "Exit fullscreen" else "Fullscreen",
                            enabled,
                            size = 34.dp,
                            iconSize = 22.dp,
                            tinted = false,
                            backdrop = videoBackdrop,
                        ) { onToggleFullscreen() }
                    }
                }
            }
        }

        val captionText = state.captionText
        val inPip = pip?.active == true
        // kept outside the buttons: the list stays when they fade away
        if (chaptersOpen && !inPip) ChaptersDialog(state) { chaptersOpen = false }
        if (showCaptionOverlay && !inPip && !scrubbing && captionText != null) {
            val captionLift by animateDpAsState(
                targetValue = if (controlsVisible) EdgeScrubTimeRowBottomPad + EdgeScrubTimeRowHeight + 10.dp else 20.dp,
                animationSpec = if (reduced) tween(0) else tween(200, easing = Motion.Emphasized),
                label = "captionLift",
            )
            CaptionOverlay(
                text = captionText,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = captionLift),
            )
        }

        if (state.error == null && (!fullscreenControlsScrub || controlsVisible || scrubbing)) {
            val scrubActive = controlsVisible && interactive
            val morphFade = controlsAlpha()
            val scrubFade = if (scrubbing) 1f else morphFade
            val segments = if (SponsorBlock.enabled) state.segments.filter { it.action != SponsorBlock.Action.Off } else emptyList()
            val scrubModifier = when {
                portraitEdgeScrub -> Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()

                    .offset(y = EdgeScrubTouchPadBelow)
                    .height(EdgeScrubTouchHeight)
                    .graphicsLayer { alpha = scrubFade; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }
                fullscreenControlsScrub -> Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fullscreenControlsHorizontalInsets()
                    .padding(bottom = FullscreenScrubBottomPad + FullscreenControlsLift)
                    .height(FullscreenScrubTouchHeight)
                    .graphicsLayer { alpha = scrubFade; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }
                else -> Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(EdgeScrubTouchPadAbove * 2)
                    .graphicsLayer { alpha = scrubFade; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }
            }
            Isolated {
                Scrubber(
                    segments = segments,
                    positionMs = state.positionMs,
                    bufferedMs = state.bufferedMs,
                    durationMs = state.durationMs,
                    enabled = interactive,
                    active = scrubActive,
                    // the bar is free: a tap goes to that place, and a drag follows the finger (it used to move relative to where the video was)
                    relativeDrag = false,
                    edgeToEdge = portraitEdgeScrub,
                    tapToSeek = true,
                    edgeTouchPadAbove = EdgeScrubTouchPadAbove,
                    trackHeight = if (fullscreenControlsScrub) FullscreenScrubTrackHeight else 4.dp,
                    touchHeight = when {
                        portraitEdgeScrub -> EdgeScrubTouchHeight
                        fullscreenControlsScrub -> FullscreenScrubTouchHeight
                        else -> EdgeScrubTouchPadAbove * 2
                    },
                    knob = if (fullscreenControlsScrub) FullscreenScrubKnob else 7.dp,
                    knobDragging = if (fullscreenControlsScrub) FullscreenScrubKnobDragging else 9.dp,
                    onPreview = { state.scrubPreviewMs = it; touched() },
                    onSeek = { ms -> if (state.scrubDragging) state.endScrubDragging(ms) else state.seekTo(ms); touched() },
                    onDraggingChanged = { dragging ->
                        if (dragging) state.beginScrubDragging()
                        else state.endScrubDragging()
                    },
                    modifier = scrubModifier.zIndex(10f),
                )
            }
        }
        if (scrubbing && scrubPreviewMs != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(
                        if (fullscreenControlsScrub) Modifier.fullscreenControlsHorizontalInsets() else Modifier,
                    )
                    .padding(
                        bottom = if (fullscreenControlsScrub) {
                            FullscreenTimeRowBottomFromEdge
                        } else {
                            EdgeScrubTimeRowBottomPad
                        },
                    )
                    .height(EdgeScrubTimeRowHeight)
                    .zIndex(11f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatDuration(scrubPreviewMs),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        }
        }
    }
}







@Composable
fun AudioOnlyStage(
    state: PlayerState,
    interactive: Boolean,
    onInactiveTap: () -> Unit,
    progress: () -> Float,
    controlsAlpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.colorScheme
    val currentInteractive by androidx.compose.runtime.rememberUpdatedState(interactive)
    val currentInactiveTap by androidx.compose.runtime.rememberUpdatedState(onInactiveTap)

    Box(modifier.pointerInput(Unit) { detectTapGestures { if (!currentInteractive) currentInactiveTap() } }) {
        Box(Modifier.align(Alignment.Center).fillMaxHeight().aspectRatio(16f / 9f)) {
            Thumbnail(state.current?.thumbnail, Modifier.fillMaxSize(), radius = 0)
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = ramp(progress(), 0.25f, 0.85f) }.background(c.surfaceContainer))
        val error = state.error
        if (error != null) {
            ErrorPanel(error, onRetry = state::retry, onCollapse = {})
            return@Box
        }
        Column(
            Modifier.fillMaxSize().graphicsLayer { alpha = controlsAlpha() }.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TonalSkip(Icons.Rounded.Replay10, "Back 10 seconds", interactive) { state.seekBy(-10_000) }
                MorphPlayButton(
                    playing = state.isPlaying,
                    buffering = state.isBuffering || (state.loading && state.details == null),
                    size = 78.dp,
                    container = c.primary,
                    content = c.onPrimary,
                    enabled = interactive,
                ) { state.togglePlay() }
                TonalSkip(Icons.Rounded.Forward10, "Forward 10 seconds", interactive) { state.seekBy(10_000) }
            }
            Spacer(Modifier.height(8.dp))
            var scrubPreview by remember { mutableStateOf<Long?>(null) }
            var chaptersOpen by remember(state.current?.id) { mutableStateOf(false) }
            if (chaptersOpen) ChaptersDialog(state) { chaptersOpen = false }
            Isolated {
                Scrubber(
                    segments = if (SponsorBlock.enabled) state.segments.filter { it.action != SponsorBlock.Action.Off } else emptyList(),
                    positionMs = state.positionMs,
                    bufferedMs = state.bufferedMs,
                    durationMs = state.durationMs,
                    enabled = interactive,
                    onPreview = { scrubPreview = it },
                    onSeek = { scrubPreview = null; state.seekTo(it) },
                    track = c.surfaceContainerHighest,
                    buffered = c.primary.copy(alpha = 0.3f),
                    played = c.primary,
                    trackHeight = 6.dp,
                    knob = 8.dp,
                    knobDragging = 10.dp,
                )
            }
            Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
                val time = Modifier.width(56.dp)
                Isolated { Text(formatDuration(scrubPreview ?: state.positionMs), color = c.onSurfaceVariant, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, modifier = time) }

                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    val ask = state.askSegment
                    val hl = rememberHighlight(state)
                    val beforeHl by remember(hl) { derivedStateOf { hl != null && state.positionMs < hl - 3000 } }
                    if (ask != null) SkipSegmentPill(ask, enabled = interactive) { state.skipSegment(ask) }
                    else if (hl != null && SponsorBlock.enabled && beforeHl) HighlightPill(hl, interactive) { state.seekTo(hl) }
                    else {
                        ChapterLabel(state, color = c.onSurfaceVariant, preview = { scrubPreview }) { chaptersOpen = true }
                        SkippedNote(state, Modifier)
                    }
                }
                Text(
                    formatDuration(state.durationMs), color = c.onSurfaceVariant, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = time,
                )
            }
        }
    }
}

@Composable
private fun TonalSkip(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier.size(58.dp).pressable(enabled = enabled, onClick = onClick).clip(CircleShape).background(c.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = c.onSurface, modifier = Modifier.size(34.dp)) }
}





fun Modifier.aspectFit(aspect: Float, cover: Boolean = false) = layout { measurable, constraints ->
    val boxW = constraints.maxWidth.toFloat()
    val boxH = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else boxW / aspect

    val byHeight = (boxW / boxH > aspect) != cover
    val w = (if (byHeight) boxH * aspect else boxW).roundToInt()
    val h = (if (byHeight) boxH else boxW / aspect).roundToInt()
    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(w, h))
    layout(boxW.roundToInt(), boxH.roundToInt()) {
        placeable.place(((boxW - w) / 2f).roundToInt(), ((boxH - h) / 2f).roundToInt())
    }
}





@Composable
fun FullscreenPlayer(state: PlayerState, onExit: () -> Unit) {
    val exitNow by rememberUpdatedState(onExit)
    val density0 = androidx.compose.ui.platform.LocalDensity.current
    // a vertical swipe in the middle (the sides are brightness and volume, two fingers zoom): the suggested videos rise from the bottom, the picture stays still
    val pull = remember { androidx.compose.animation.core.Animatable(0f) }
    val pullUp = remember { androidx.compose.animation.core.Animatable(0f) }
    var suggestions by remember { mutableStateOf(false) }
    val pullScope = rememberCoroutineScope()
    val exitSwipe = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val x = down.position.x / size.width.coerceAtLeast(1)
            val middle = !VideoGestureSettings.enabled || x in 0.4f..0.6f || down.position.y >= size.height - 100.dp.toPx()
            if (!middle) return@awaitEachGesture
            val need = 110.dp.toPx()
            var dir = 0 // 1: down, -1: up
            var last = 0f
            while (true) {
                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                if (ev.changes.count { it.pressed } > 1) { dir = 0; pullScope.launch { pull.snapTo(0f); pullUp.snapTo(0f) }; break } // two fingers: the pinch zoom
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (!ch.pressed) break
                val dy = ch.position.y - down.position.y
                val dx = kotlin.math.abs(ch.position.x - down.position.x)
                if (dir == 0 && kotlin.math.abs(dy) > 24.dp.toPx() && dx < kotlin.math.abs(dy) * 0.6f) dir = if (dy > 0) 1 else -1
                if (dir != 0) {
                    last = (dy * dir).coerceAtLeast(0f)
                    // only the suggestions panel follows an upward finger; a downward one only leaves full screen at the end
                    if (!suggestions && dir == -1) pullScope.launch { pullUp.snapTo(last) }
                    // down: the picture shrinks and follows the finger (as the system's predictive back), full screen is left on release
                    if (!suggestions && dir == 1) pullScope.launch { pull.snapTo(last) }
                }
            }
            if (dir != 0) {
                // up: the suggested videos; down: they go away when open, otherwise full screen is left at once
                if (last > need * 0.5f) {
                    when {
                        dir == -1 -> suggestions = true
                        suggestions -> suggestions = false
                        else -> pullScope.launch { pull.animateTo(need * 1.4f, androidx.compose.animation.core.tween(140)); exitNow(); pull.snapTo(0f) }
                    }
                }
                if (!(dir == 1 && !suggestions && last > need * 0.5f)) pullScope.launch { pull.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 500f)) }
                pullScope.launch { pullUp.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 500f)) }
            }
        }
    }
    // the system back gesture does the same: the picture follows the edge swipe, and leaves when it is let go
    androidx.activity.compose.PredictiveBackHandler(enabled = !suggestions) { events ->
        val full = with(density0) { 110.dp.toPx() } * 1.4f
        try {
            events.collect { e -> pull.snapTo(e.progress * full) }
            pull.animateTo(full, androidx.compose.animation.core.tween(120)); exitNow(); pull.snapTo(0f)
        } catch (c: kotlin.coroutines.cancellation.CancellationException) {
            pullScope.launch { pull.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 500f)) }
            throw c
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
      Box(Modifier.fillMaxSize().graphicsLayer {
          val p = (pull.value / (110.dp.toPx() * 1.4f)).coerceIn(0f, 1f)
          scaleX = 1f - .14f * p; scaleY = 1f - .14f * p
          translationY = pull.value * .25f
          shape = androidx.compose.foundation.shape.RoundedCornerShape((28 * p).dp); clip = p > 0f
      }) {
        VideoContent(
            state = state,
            fullscreen = true,
            onCollapse = onExit,
            onToggleFullscreen = onExit,
            modifier = Modifier.fillMaxSize().then(exitSwipe),
        )
        FullscreenSuggestions(state, visible = suggestions, rise = pullUp.value, onClose = { suggestions = false })
      }
    }
}

/** The suggested videos over the full-screen picture: a row at the bottom; one opens in full screen (and goes into the history like any other). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.FullscreenSuggestions(state: PlayerState, visible: Boolean, rise: Float, onClose: () -> Unit) {
    val list = state.details?.related.orEmpty().take(30)
    val shown = visible || rise > 0f
    if (!shown || list.isEmpty()) return
    if (visible) androidx.activity.compose.BackHandler { onClose() }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val panelH = 262.dp
    val offset by androidx.compose.animation.core.animateFloatAsState(if (visible) 0f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 420f), label = "fsSuggest")
    val follow = if (visible) 0f else (1f - (rise / with(density) { panelH.toPx() }).coerceIn(0f, 1f))
    if (visible) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } })
    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(panelH)
            .graphicsLayer { translationY = size.height * (if (visible) offset else follow) }
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .85f))))
            .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy > 18f) onClose() } }
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        // the channel of the video playing at the left, Subscribe at the right
        val item = state.details?.item ?: state.current
        if (item != null) Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            ChannelAvatar(state.details?.item?.avatar ?: item.avatar, item.channel, size = 30)
            Text(item.channel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
            state.accountState?.subscribed?.let { subscribed -> SubscribeButton(subscribed, onClick = state::toggleSubscribe) }
        }
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(list.size) { i ->
                val v = list[i]
                Column(Modifier.width(220.dp).clickable { onClose(); state.open(v) }) {
                    Thumbnail(v.thumbnail, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 14, videoId = v.id)
                    Text(DeArrow.title(v.id, v.title), color = Color.White, fontSize = 13.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    Text(v.channel, color = Color.White.copy(alpha = .65f), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

internal const val MAX_VIDEO_ZOOM = 5f
internal const val MIN_VIDEO_ZOOM = 0.4f

internal fun videoZoomAfterSwipe(startZoom: Float, upwardPixels: Float, heightPx: Float): Float {
    if (heightPx <= 0f) return startZoom.coerceIn(1f, MAX_VIDEO_ZOOM)
    return (startZoom + upwardPixels / (heightPx * .6f) * (MAX_VIDEO_ZOOM - 1f))
        .coerceIn(1f, MAX_VIDEO_ZOOM)
}

@Composable
private fun HoldSpeedPill(modifier: Modifier = Modifier) {
    Text(
        "2×",
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        lineHeight = 13.sp,
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}


@Composable
private fun SkipSegmentPill(segment: SponsorBlock.Segment, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(32.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(segment.category.color.copy(alpha = 0.92f))
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (segment.category.color.luminance() > 0.45f) Color(0xFF151515) else Color.White
        Text("Skip ${segment.category.short}", color = ink, fontSize = 12.sp, fontWeight = FontWeight.Black)
        Icon(Icons.Rounded.SkipNext, null, tint = ink, modifier = Modifier.size(18.dp))
    }
}


/** The SponsorBlock highlight of the playing video (where the video "gets to the point"), or null. */
@Composable
private fun rememberHighlight(state: PlayerState): Long? {
    val vid = state.current?.id
    val ms by androidx.compose.runtime.produceState<Long?>(null, vid) {
        value = vid?.let { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { SponsorBlock.highlight(it) }.getOrNull() } }
    }
    return ms
}

/** Jumps to the highlight: a star and its time, in SponsorBlock's highlight pink. */
@Composable
private fun HighlightPill(ms: Long, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .background(Color(0xFFFF1684).copy(alpha = 0.92f))
            .padding(start = 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("%d:%02d".format(ms / 60000, (ms / 1000) % 60), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SkippedNote(state: PlayerState, modifier: Modifier) {
    val skip = SponsorBlock.lastSkip?.takeIf { it.videoId == state.current?.id } ?: return
    LaunchedEffect(skip) {
        delay(4_000)
        if (SponsorBlock.lastSkip == skip) SponsorBlock.lastSkip = null
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f))
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Skipped ${formatDuration(skip.segment.lengthMs)} ${skip.segment.category.short}",
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        )
        Text(
            "Undo",
            color = skip.segment.category.color, fontSize = 12.sp, fontWeight = FontWeight.Black,
            modifier = Modifier.pressable { state.undoSkip(skip) }.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun QualitySheet(state: PlayerState, backdrop: Backdrop, onDismiss: () -> Unit) {
    val details = state.details ?: return
    val chosen = QualityPreference.height
    val chosenHdr = QualityPreference.hdr
    PlayerBottomGlassSheet("Quality", state.playingFormat, backdrop, onDismiss) {
        QualityRow("Auto", "Adapts to your internet speed", chosen == null) {
            state.setQuality(null)
            onDismiss()
        }
        val qualities = details.qualities.ifEmpty {
            if (state.current?.isLive == true || details.item.isLive) {
                listOf(1080, 720, 480, 360, 240, 144)
            } else emptyList()
        }
        qualities.forEach { h ->
            QualityRow("${h}p", qualityTag(h), chosen == h && !chosenHdr) {
                state.setQuality(h, preferHdr = false)
                onDismiss()
            }
        }
        details.hdrQualities.forEach { h ->
            QualityRow("${h}p HDR", listOfNotNull("HDR", qualityTag(h)).joinToString(" · "), chosen == h && chosenHdr) {
                state.setQuality(h, preferHdr = true)
                onDismiss()
            }
        }
    }
}

private fun qualityTag(height: Int): String? = when {
    height >= 2160 -> "4K"
    height >= 1440 -> "QHD"
    height >= 1080 -> "Full HD"
    height >= 720 -> "HD"
    height <= 240 -> "Data saver"
    else -> null
}

@Composable
private fun QualityRow(title: String, subtitle: String?, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.primaryContainer else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 14.5.sp,
            color = if (selected) c.onPrimaryContainer else c.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (subtitle != null) {
            Text(
                subtitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (selected) c.onPrimaryContainer.copy(alpha = 0.8f) else c.onSurfaceVariant
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Check, "Selected", tint = c.onPrimaryContainer, modifier = Modifier.size(17.dp))
        }
    }
}








@Composable
fun PlayerSettingsSheet(state: PlayerState, backdrop: Backdrop, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    BackHandler(onBack = onDismiss)
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val spec = glassSpec(
        shape = shape,
        tint = glassFill(0.62f),
        blur = 26.dp,
        refractionHeight = 18.dp,
        refractionAmount = 24.dp,
    )

    // landscape (full screen): the settings are a panel over the right half, the video stays in sight at the left under a light shade
    val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (land) 0.22f else 0.46f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Column(
            modifier = Modifier
                .align(if (land) Alignment.CenterEnd else Alignment.BottomCenter)
                .then(if (land) Modifier.fillMaxHeight().fillMaxWidth(0.5f).padding(vertical = 8.dp, horizontal = 8.dp) else Modifier.fillMaxWidth().heightIn(max = 620.dp))
                // in landscape a see-through dark panel (the video shows faintly through it), in portrait the sheet of the look
                .then(if (land) Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xFF0A0A0A).copy(alpha = 0.80f)) else if (!GlassQuality.effectsSupported) Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(if (androidx.compose.foundation.isSystemInDarkTheme()) Color.Black else c.surface) else Modifier.liquidGlass(backdrop, spec))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(c.onSurfaceVariant.copy(alpha = 0.35f)),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Playback Settings",
                    fontFamily = RoundedHeavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                )
                CircleAction(Icons.Rounded.Close, "Close", onDismiss)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {

                val qualityText = (state.decodedHeight?.let { "${it}p" } ?: state.details?.quality) ?: "Auto"
                PlayerSettingItem(
                    icon = Icons.Rounded.HighQuality,
                    title = "Quality",
                    value = if (QualityPreference.height == null) "Auto ($qualityText)" else qualityText,
                    onClick = {
                        onDismiss()
                        state.sheet = PlayerSheet.Quality
                    }
                )


                PlayerSettingItem(
                    icon = Icons.Rounded.Speed,
                    title = "Playback speed",
                    value = if (state.speed == 1f) "Normal (1.0×)" else "${state.speed}×",
                    onClick = {
                        onDismiss()
                        state.sheet = PlayerSheet.Speed
                    }
                )

                PlayerSettingItem(
                    icon = Icons.Rounded.Headphones,
                    title = "Audio track",
                    value = AudioTrackPreference.label.ifBlank { "Original" },
                    onClick = {
                        onDismiss()
                        state.sheet = PlayerSheet.Audio
                    }
                )

                // picture-in-picture, SponsorBlock and its highlight: in this menu, not on the player
                val pipNow = LocalPictureInPicture.current
                PlayerSettingItem(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    title = com.umutk.pulse.tr("Picture in picture", "Pencere içinde pencere"),
                    value = "",
                    onClick = {
                        onDismiss()
                        if (pipNow?.enter(state.videoAspect) != true) state.actionMessage = "Picture-in-picture is turned off for YTXTube in Settings."
                    }
                )
                // (SponsorBlock is switched in YTXTube's settings, not here)
                val vid = state.current?.id
                val highlightMs by androidx.compose.runtime.produceState<Long?>(null, vid) {
                    value = vid?.let { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { SponsorBlock.highlight(it) } }
                }
                highlightMs?.let { ms ->
                    PlayerSettingItem(
                        icon = Icons.Rounded.Star,
                        title = com.umutk.pulse.tr("Jump to the highlight", "Öne çıkan ana atla"),
                        value = "%d:%02d".format(ms / 60000, (ms / 1000) % 60),
                        onClick = { onDismiss(); state.seekTo(ms) }
                    )
                }

                val captionsText = if (state.selectedSubtitleLanguage != null) "On" else "Off"
                PlayerSettingItem(
                    icon = Icons.Rounded.Subtitles,
                    title = "Captions",
                    value = captionsText,
                    onClick = {
                        onDismiss()
                        state.sheet = PlayerSheet.Subtitles
                    }
                )


                var sleepDialog by remember { mutableStateOf(false) }
                var chaptersDialog by remember { mutableStateOf(false) }
                if (PlayerExtras.chapters && (state.details?.chapters?.size ?: 0) >= 2) {
                    PlayerExtraItem("listView", com.umutk.pulse.tr("Chapters", "Bölümler"), "${state.details?.chapters?.size}") { chaptersDialog = true }
                }
                PlayerExtraItem("sleep", com.umutk.pulse.tr("Sleep timer", "Uyku zamanlayıcı"), SleepTimer.label()) { sleepDialog = true }
                if (sleepDialog) SleepTimerDialog { sleepDialog = false }
                if (chaptersDialog) ChaptersDialog(state) { chaptersDialog = false }

                // loop, autoplay and fill as three icon switches: lit when on, dim when off (the pinch zooms, a double tap on the zoom label resets it)
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    @Composable fun Toggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape)
                                .background(if (on) c.primary.copy(alpha = 0.22f) else c.onSurface.copy(alpha = 0.06f))
                                .clickable(onClick = onClick),
                            contentAlignment = Alignment.Center,
                        ) { Icon(icon, label, tint = if (on) c.primary else c.onSurface.copy(alpha = 0.38f), modifier = Modifier.size(26.dp)) }
                    }
                    Toggle(if (state.loopEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Loop", state.loopEnabled || state.loopAll) { state.toggleLoop() }
                    Toggle(Icons.Rounded.PlayCircle, "Autoplay", state.autoPlayEnabled) { state.toggleAutoPlay() }
                    Toggle(if (state.zoomToFill) Icons.Rounded.AspectRatio else Icons.Rounded.CropFree, "Fill the screen", state.zoomToFill) { state.toggleZoomToFill() }
                }

                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/** A row of the player's menu with a Fluent icon. */
@Composable
private fun PlayerExtraItem(icon: String, title: String, value: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceContainerHigh.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.umutk.pulse.PIcon(icon, c.primary, 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = c.onSurface, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = c.onSurfaceVariant)
    }
}

@Composable
private fun PlayerSettingItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(pressedScale = 0.98f, onClick = onClick) else Modifier)
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceContainerHigh.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = c.onSurface, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = c.onSurfaceVariant)
    }
}

@Composable
private fun BoxScope.ErrorPanel(message: String, onRetry: () -> Unit, onCollapse: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)))
    Column(
        Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.ErrorOutline, null, tint = Color.White, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(message, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.pressable(onClick = onRetry).clip(CircleShape).background(Color.White).padding(horizontal = 18.dp, vertical = 9.dp),
        ) { Text("Try again", color = Color(0xFF141414), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
}

@Composable
private fun GlassButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 22.dp,
    tinted: Boolean = true,
    backdrop: Backdrop? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .size(size)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(CircleShape)
            .then(
                if (backdrop != null) {
                    Modifier.liquidGlass(
                        backdrop,
                        glassSpec(
                            shape = CircleShape,
                            tint = glassOverlayFill(0.42f),
                            blur = 16.dp,
                            refractionHeight = 9.dp,
                            refractionAmount = 15.dp,
                        ),
                    )
                } else {
                    Modifier.background(if (tinted) Color.Black.copy(alpha = 0.38f) else Color.Transparent)
                },
            ),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Color.White, modifier = Modifier.size(iconSize)) }
}

private const val SeekStepMs = 10_000L

/** YouTube-style caption plate: black rounded box, white centred text, no chrome. */
@Composable
internal fun CaptionOverlay(text: String, modifier: Modifier = Modifier, small: Boolean = false) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = if (small) 10.sp else 15.sp,
            lineHeight = if (small) 13.sp else 20.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

private const val SeekBurstWindowMs = 600L







@Composable
private fun SeekBurstPill(side: Int, seconds: Int, taps: Int, active: Boolean, fullscreen: Boolean) {
    val reduced = rememberReducedMotion()
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(if (reduced) 0 else if (active) 140 else 200, easing = Motion.Emphasized),
        label = "seekPillAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (active || reduced) 1f else 0.4f,
        animationSpec = if (active) spring(dampingRatio = 0.5f, stiffness = 500f) else tween(200, easing = Motion.Emphasized),
        label = "seekPillScale",
    )
    val squishX = remember { Animatable(1f) }
    val squishY = remember { Animatable(1f) }
    val dash = remember { Animatable(0f) }
    val sparks = remember { Animatable(1f) }
    LaunchedEffect(taps) {
        if (taps == 0 || reduced) return@LaunchedEffect
        launch { squishX.animateTo(1f, keyframes { durationMillis = 440; 1.14f at 120; 0.96f at 270 }) }
        launch { squishY.animateTo(1f, keyframes { durationMillis = 440; 0.88f at 120; 1.04f at 270 }) }
        launch { dash.animateTo(0f, keyframes { durationMillis = 380; 1f at 115 }) }
        launch { sparks.snapTo(0f); sparks.animateTo(1f, tween(520, easing = Motion.Emphasized)) }
    }
    val sparkColor = MaterialTheme.colorScheme.primary
    val font = if (fullscreen) 20.sp else 16.sp
    Row(
        Modifier
            .layout { measurable, constraints ->
                val pill = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val centerX = constraints.maxWidth * (if (side < 0) 0.22f else 0.78f)
                    pill.place((centerX - pill.width / 2f).roundToInt(), (constraints.maxHeight - pill.height) / 2)
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale * squishX.value
                scaleY = scale * squishY.value
            }
            .drawBehind {
                val t = sparks.value
                if (t >= 1f) return@drawBehind

                val reach = size.width / 2f + 16.dp.toPx()
                for (i in 0 until 8) {
                    val a = (i / 8f + 1f / 16f) * 2f * PI.toFloat()
                    val from = Offset(cos(a) * size.width * 0.36f, sin(a) * 12.dp.toPx())
                    val to = Offset(cos(a) * reach, sin(a) * reach * 0.62f)
                    drawCircle(
                        (if (i % 2 == 0) sparkColor else Color.White).copy(alpha = 1f - t),
                        radius = 3.5.dp.toPx() * (1f - 0.65f * t),
                        center = center + from + (to - from) * t,
                    )
                }
            }
            .height(if (fullscreen) 48.dp else 40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(start = if (fullscreen) 14.dp else 11.dp, end = if (fullscreen) 18.dp else 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (side < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(if (fullscreen) 28.dp else 22.dp)
                .graphicsLayer { translationX = side * 6.dp.toPx() * dash.value },
        )
        Spacer(Modifier.width(8.dp))
        Text(if (side < 0) "−" else "+", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = font)
        RollingText("$seconds", Color.White, up = true, fontSize = font)
    }
}





@Composable
fun MorphPlayButton(
    playing: Boolean,
    buffering: Boolean,
    size: Dp,
    container: Color,
    content: Color,
    enabled: Boolean = true,
    backdrop: Modifier = Modifier,
    glass: Boolean = false,
    onClick: () -> Unit,
) {
    val reduced = rememberReducedMotion()
    val radius by animateDpAsState(
        targetValue = if (playing) size * 0.33f else size / 2,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "playShape",
    )
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = Modifier
            .size(size)
            .pressable(enabled = enabled, onClick = onClick)
            .clip(shape)
            .then(backdrop)
            .then(
                if (glass) Modifier
                else Modifier
                    .border(1.2.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.20f))), shape)
                    .background(container),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (buffering) {
            CircularProgressIndicator(color = content, strokeWidth = 3.dp, modifier = Modifier.size(size * 0.42f))
        } else {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (playing) "Pause" else "Play",
                tint = content,
                modifier = Modifier.size(size * 0.46f),
            )
        }
    }
}

private val ScrubberActiveRed = Color(0xFFFF0033)


internal val EdgeScrubTouchPadAbove = 14.dp
internal val EdgeScrubTouchPadBelow = 36.dp
internal val EdgeScrubTouchHeight = EdgeScrubTouchPadAbove + EdgeScrubTouchPadBelow

private val EdgeScrubTimeRowBottomPad = EdgeScrubTouchPadAbove + 6.dp
private val EdgeScrubTimeRowHeight = 34.dp

private val FullscreenControlsHorizontalPad = 20.dp


private fun Modifier.fullscreenControlsHorizontalInsets(): Modifier = composed {
    val layoutDirection = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val balanced = maxOf(
        cutout.calculateStartPadding(layoutDirection),
        cutout.calculateEndPadding(layoutDirection),
    )
    padding(
        start = balanced + FullscreenControlsHorizontalPad,
        end = balanced + FullscreenControlsHorizontalPad,
    )
}
private val FullscreenControlsVerticalPad = 8.dp
private val FullscreenScrubTrackHeight = 4.dp
private val FullscreenScrubTouchHeight = 30.dp
private val FullscreenScrubBottomPad = 6.dp
private val FullscreenControlsLift = 10.dp

private val FullscreenTimeRowBottomFromEdge: Dp
    get() = FullscreenControlsVerticalPad + EdgeScrubTimeRowBottomPad + FullscreenControlsLift

private val FullscreenScrubKnob = 5.dp
private val FullscreenScrubKnobDragging = 6.dp






/** The look of the progress bar (YTXTube settings > Progress bar): its colour, the thickness of the bar under the video, and its knob. */
internal object ScrubberStyle {
    private fun p() = runCatching { YTXTubeApplication.appContext.getSharedPreferences("ytx_scrub", android.content.Context.MODE_PRIVATE) }.getOrNull()
    val colors = listOf(0xFFFF0033, 0xFFFFFFFF, 0xFF3EA6FF, 0xFF2BD47D, 0xFFFF5FA2, 0xFFFFC83D, 0xFFB388FF)
    var color by mutableStateOf(p()?.getLong("color", colors[0]) ?: colors[0])
    var thick by mutableStateOf(p()?.getFloat("thick", 3f) ?: 3f)
    /** "comet": a small comet with a rainbow tail that waves as the video plays (the default); "custom": a picture or GIF of your own; "dot": a plain round knob; "none": no knob */
    var knob by mutableStateOf(migrated()?.getString("knob", "cat") ?: "cat")
    /** Once more: the rainbow is the bar's default colour again (the cat runs on it). */
    private val rainbowDefault = p()?.also { sp ->
        if (!sp.getBoolean("rainbow_v2", false)) sp.edit().putBoolean("rainbow_v2", true).putString("fill", "rainbow").commit()
    }
    /** The cat knob's own rainbow along the played part (on by default). */
    var catRainbow by mutableStateOf(p()?.getBoolean("catRainbow", true) ?: true)
    /** Once: the cat becomes the knob and the bar's moving rainbow is turned off (the owner's new defaults). */
    private fun migrated() = p()?.also { sp ->
        if (!sp.getBoolean("cat_v1", false)) sp.edit().putBoolean("cat_v1", true).putString("knob", "cat")
            .apply { if (sp.getString("fill", "rainbow") == "rainbow") putString("fill", "solid") }.commit()
    }
    /** The played part of the bar: "rainbow" (all the colours along it, the default), "solid" ([color]) or "hue" (one colour going round the colour wheel). */
    var fill by mutableStateOf(p()?.getString("fill", "rainbow")?.takeIf { it in setOf("rainbow", "solid", "hue") } ?: "rainbow")
    /** The rainbow flows along the bar, the hue goes round; off: they stand still. */
    var animate by mutableStateOf(p()?.getBoolean("animate", true) ?: true)
    /** The size of the knob (the cat and the other figures too): 0.6 to 2 times. */
    var knobScale by mutableStateOf(p()?.getFloat("knobScale", 1f) ?: 1f)
    fun save() { p()?.edit()?.putLong("color", color)?.putFloat("thick", thick)?.putString("knob", knob)?.putString("fill", fill)?.putBoolean("animate", animate)?.putBoolean("catRainbow", catRainbow)?.putFloat("knobScale", knobScale)?.apply() }
}

/**
 * A live sample of the progress bar as it is set (colours, movement, thickness, knob, the cat and its rainbow): the real bar, running by itself.
 * [onVideo]: drawn as under a video (white track, on the picture's bottom edge); else as in the full player.
 */
@Composable
internal fun ScrubberPreview(modifier: Modifier = Modifier, onVideo: Boolean = false) {
    val run by androidx.compose.animation.core.rememberInfiniteTransition(label = "barPreview").animateFloat(0.04f, 0.96f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(16000, easing = androidx.compose.animation.core.LinearEasing)), label = "barRun")
    val c = MaterialTheme.colorScheme
    Isolated {
        if (onVideo) Scrubber(
            segments = emptyList(), positionMs = (run * 100_000).toLong(), bufferedMs = 100_000L * 3 / 4 + (run * 25_000).toLong(), durationMs = 100_000L,
            enabled = false, onPreview = {}, onSeek = {}, active = true, edgeToEdge = true, edgeTouchPadAbove = EdgeScrubTouchPadAbove,
            touchHeight = EdgeScrubTouchPadAbove + 4.dp, modifier = modifier,
        ) else Scrubber(
            segments = emptyList(), positionMs = (run * 100_000).toLong(), bufferedMs = 100_000L * 3 / 4 + (run * 25_000).toLong(), durationMs = 100_000L,
            enabled = false, onPreview = {}, onSeek = {}, active = true,
            track = c.surfaceContainerHighest, buffered = c.primary.copy(alpha = 0.3f), played = c.primary,
            trackHeight = 6.dp, touchHeight = 40.dp, knob = 8.dp, knobDragging = 10.dp, modifier = modifier,
        )
    }
}

@Composable
internal fun Scrubber(
    segments: List<SponsorBlock.Segment>,
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onPreview: (Long) -> Unit,
    onSeek: (Long) -> Unit,
    onDraggingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    active: Boolean = true,
    relativeDrag: Boolean = false,
    edgeToEdge: Boolean = false,
    edgeTouchPadAbove: Dp = EdgeScrubTouchPadAbove,
    tapToSeek: Boolean = true,
    track: Color = Color.White.copy(alpha = 0.3f),
    buffered: Color = Color.White.copy(alpha = 0.5f),
    played: Color = Color.White,
    trackHeight: Dp = 4.dp,
    touchHeight: Dp = 24.dp,
    knob: Dp = 7.dp,
    knobDragging: Dp = 9.dp,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val currentPositionMs by rememberUpdatedState(positionMs)
    val duration = durationMs.coerceAtLeast(1L)
    val playedFraction = dragFraction ?: (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedMs.toFloat() / duration).coerceIn(0f, 1f)
    val dragging = dragFraction != null

    val chromeActive = active || dragging
    val playedColor by animateColorAsState(
        if (chromeActive) Color(ScrubberStyle.color) else played,
        tween(160, easing = Motion.Emphasized),
        label = "scrubPlayed",
    )
    val knobRadius by animateDpAsState(if (dragging) knobDragging else knob, label = "knob")
    val h = if (edgeToEdge) ScrubberStyle.thick.dp else trackHeight
    val knobPic = if (ScrubberStyle.knob == "custom") com.umutk.pulse.extras.ui.BarKnob.rememberDrawable() else null
    val catCtx = androidx.compose.ui.platform.LocalContext.current
    val catSheet = if (ScrubberStyle.knob == "cat") androidx.compose.runtime.remember { com.umutk.pulse.extras.ui.CatKnob.sheet(catCtx) } else null
    val mascot = ScrubberStyle.knob in com.umutk.pulse.extras.ui.MASCOTS
    var catFrame by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    if (catSheet != null || mascot) androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(com.umutk.pulse.extras.ui.CatKnob.FRAME_MS); catFrame++ } }
    // the rainbow tail of the comet waves on its own; the clocks only run when what they move is on the bar (a running clock redraws the bar every frame)
    val waveOn = ScrubberStyle.knob == "comet" || ScrubberStyle.knob == "custom" || (ScrubberStyle.knob == "cat" && catSheet == null)
    val waveState: androidx.compose.runtime.State<Float>? = if (waveOn) androidx.compose.animation.core.rememberInfiniteTransition(label = "comet").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)), label = "wave") else null
    // the rainbow and the hue move slowly (one round in six seconds) when the setting is on
    val hueOn = ScrubberStyle.animate && ScrubberStyle.fill != "solid"
    val hueState: androidx.compose.runtime.State<Float>? = if (hueOn) androidx.compose.animation.core.rememberInfiniteTransition(label = "hue").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(6000, easing = androidx.compose.animation.core.LinearEasing)), label = "hueTurn") else null
    val insetEnds = !edgeToEdge
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .pointerInput(enabled, durationMs, relativeDrag, tapToSeek, edgeToEdge, trackHeight) {
                if (!enabled || durationMs <= 0) return@pointerInput
                val slop = viewConfiguration.touchSlop * 0.35f
                val endInset = if (edgeToEdge) 0f else (trackHeight / 2).toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    val width = (size.width - endInset * 2f).coerceAtLeast(1f)
                    var fraction = (currentPositionMs.toFloat() / duration).coerceIn(0f, 1f)
                    var dragged = false
                    var slopAccum = Offset.Zero
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                            if (dragged) onDraggingChanged(false)
                            break
                        }
                        if (!change.pressed) {
                            if (dragged) onSeek((fraction * durationMs).toLong())
                            else if (tapToSeek) {
                                val x = (change.position.x - endInset).coerceIn(0f, width)
                                onSeek((x / width * durationMs).toLong())
                            }
                            dragFraction = null
                            if (dragged) onDraggingChanged(false)
                            break
                        }
                        val delta = change.positionChange()
                        if (!dragged) {
                            slopAccum += delta
                            if (slopAccum.getDistance() < slop) continue
                            dragged = true
                            onDraggingChanged(true)
                            // absolute: the bar is where the finger is; relative: it starts from where the video is
                            fraction = if (relativeDrag) (currentPositionMs.toFloat() / duration).coerceIn(0f, 1f)
                                else ((change.position.x - endInset) / width).coerceIn(0f, 1f)
                            dragFraction = fraction
                            onPreview((fraction * durationMs).toLong())
                        } else {
                            fraction = if (relativeDrag) {
                                (fraction + delta.x / width).coerceIn(0f, 1f)
                            } else {
                                ((change.position.x - endInset) / width).coerceIn(0f, 1f)
                            }
                            dragFraction = fraction
                            onPreview((fraction * durationMs).toLong())
                        }
                        change.consume()
                    }
                }
            },
    ) {
        val wave = waveState?.value ?: 0f
        val hueTurn = hueState?.value ?: 0f
        val trackH = h.toPx()
        // the bar under the video lies wholly inside the video, raised by the knob's half, so the knob sits on the middle of the bar (it stood above the bar
        // when the video was upright) and neither is cut by the page under the video
        val kind0 = if ((ScrubberStyle.knob == "custom" && knobPic == null) || (ScrubberStyle.knob == "cat" && catSheet == null)) "comet" else ScrubberStyle.knob
        // the knob's radius as it is drawn (smaller while the controls are away), so its place below is worked out from its real size
        val knobDrawR = knobRadius.toPx() * (if (kind0 != "dot" && !chromeActive) .8f else 1f) * ScrubberStyle.knobScale
        val catLike = kind0 == "cat" || mascot
        val knobHalf = if (kind0 == "none") 0f else if (kind0 == "custom" || catLike) knobDrawR * 1.6f else knobDrawR
        // the cat (and the figures) stand wider than tall and stay whole at both ends: the bar's played part ends under them, the same place on the whole bar
        val catHalf0 = knobDrawR * 2.45f
        // under the video the bar lies on the video's very bottom edge; the knob stands on it, whole, inside the video
        val centerY = if (edgeToEdge) edgeTouchPadAbove.toPx() - trackH / 2f else size.height / 2f
        val knobY = when {
            // the cat and its rainbow run on the bar's own line, their middle on the middle of the bar, upright and lying down alike
            // (the stage draws over the page under it, so the lower half stays in view)
            catLike -> centerY
            edgeToEdge -> edgeTouchPadAbove.toPx() - maxOf(trackH / 2f, knobHalf)
            else -> centerY
        }
        val y = centerY - trackH / 2f
        val r = CornerRadius(trackH / 2f)
        val endInset = if (insetEnds) trackH / 2f else 0f
        val trackW = size.width - endInset * 2f
        val left = endInset
        drawRoundRect(track, Offset(left, y), Size(trackW, trackH), r)
        drawRoundRect(buffered, Offset(left, y), Size(trackW * bufferedFraction, trackH), r)
        val phase = if (ScrubberStyle.animate) hueTurn else 0f
        // the played part in the chosen colours (the cat runs on top of any of them); never thinner than a pixel, so it cannot vanish
        val pf = playedFraction.coerceIn(0f, 1f)
        val catX = left + catHalf0 + (trackW - 2f * catHalf0).coerceAtLeast(0f) * pf
        val playedW = (if (catLike) (catX - left) else trackW * pf).coerceAtLeast(if (playedFraction > 0f) 1f else 0f)
        if (playedW > 0f) when (ScrubberStyle.fill) {
            // every colour along the played part (all of them show however far the video is), flowing along it
            "rainbow" -> {
                val hues = List(7) { Color.hsv(((it * 60f + phase * 360f) % 360f + 360f) % 360f, .85f, 1f) }
                drawRoundRect(androidx.compose.ui.graphics.Brush.horizontalGradient(hues, left, left + maxOf(playedW, 2f)), Offset(left, y), Size(playedW, trackH), r)
            }
            "hue" -> drawRoundRect(Color.hsv(((phase * 360f) % 360f + 360f) % 360f, .8f, 1f), Offset(left, y), Size(playedW, trackH), r)
            else -> drawRoundRect(playedColor, Offset(left, y), Size(playedW, trackH), r)
        }
        if (catLike && ScrubberStyle.catRainbow) {
            // the tail behind the cat only (not the whole played part), at the height of the cat's body, 5/8 of its old height
            val catHalf = catHalf0
            val cx = catX
            val th = maxOf(trackH * 1.6f, knobRadius.toPx() * 1.4f) * 5f / 8f
            drawCatRainbow(maxOf(left, cx - catHalf - th * 14f), cx - catHalf * .55f, knobY, th, catFrame)
        }
        segments.forEach { seg ->
            val x0 = left + trackW * (seg.startMs.toFloat() / duration).coerceIn(0f, 1f)
            val x1 = left + trackW * (seg.endMs.toFloat() / duration).coerceIn(0f, 1f)
            if (x1 > x0) drawRoundRect(seg.category.color, Offset(x0, y), Size(x1 - x0, trackH), r)
        }
        val kind = kind0
        if (kind == "comet" || kind == "custom" || kind == "cat" || mascot || (chromeActive && kind == "dot")) {
            val knobR = knobDrawR
            // the cat is wider than tall: it stays whole at both ends
            val halfW = if (kind == "cat" || mascot) knobR * 2.45f else knobR
            val knobX = if (kind == "cat" || mascot) catX else (left + trackW * playedFraction).coerceIn(left + halfW, left + trackW - halfW)
            // under the video the knob stands above the edge, so it is never cut
            val ky = knobY
            when (kind) {
                "comet" -> drawComet(knobX, ky, knobR, Color(ScrubberStyle.color), wave, left)
                "custom" -> { val ph = knobR * 3.2f; drawKnobPicture(knobPic!!, knobX, ky, ph, wave) }
                "cat" -> drawCat(catSheet!!, catFrame, knobX, ky, knobR * 3.14f)
                else -> if (mascot) drawMascot(kind, knobX, ky, knobR * 3.2f, catFrame) else drawCircle(playedColor, radius = knobR, center = Offset(knobX, ky))
            }
        }
    }
}

@Composable
private fun GestureHUD(
    icon: ImageVector,
    label: String,
    percent: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                text = "$label ${(percent * 100).toInt().coerceIn(0, 100)}%",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}


/** The time and the battery level, small and white, for the full-screen player (the phone's status bar is hidden there). */
@Composable
private fun FullscreenClock() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var level by remember { mutableStateOf(-1) }
    var charging by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            runCatching {
                val i = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
                val l = i?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1; val sc = i?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
                level = if (l >= 0 && sc > 0) l * 100 / sc else -1
                charging = (i?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1).let { it == android.os.BatteryManager.BATTERY_STATUS_CHARGING || it == android.os.BatteryManager.BATTERY_STATUS_FULL }
            }
            kotlinx.coroutines.delay(15_000L - now % 15_000L)
        }
    }
    val time = remember(now) { android.text.format.DateFormat.getTimeFormat(ctx).format(java.util.Date(now)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(time, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        if (level >= 0) {
            Spacer(Modifier.width(8.dp))
            // a small battery: the outline, its tip and the level inside (green while charging, red when low)
            androidx.compose.foundation.Canvas(Modifier.width(22.dp).height(11.dp)) {
                val tip = size.width * .1f; val bw = size.width - tip; val sw = 1.2.dp.toPx()
                drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(sw / 2, sw / 2), androidx.compose.ui.geometry.Size(bw - sw, size.height - sw), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                drawRect(Color.White, androidx.compose.ui.geometry.Offset(bw, size.height * .3f), androidx.compose.ui.geometry.Size(tip, size.height * .4f))
                val col = if (charging) Color(0xFF34C759) else if (level <= 15) Color(0xFFFF3B30) else Color.White
                val pad = sw * 2
                drawRect(col, androidx.compose.ui.geometry.Offset(pad, pad), androidx.compose.ui.geometry.Size((bw - pad * 2) * level / 100f, size.height - pad * 2))
            }
            Spacer(Modifier.width(4.dp))
            Text("$level%", color = Color.White, fontSize = 12.sp, maxLines = 1)
        }
    }
}
