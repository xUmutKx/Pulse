@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.umutk.pulse.extras.keyboard
import androidx.compose.foundation.layout.Spacer

import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import com.umutk.pulse.extras.keyboard.KeyboardEffects.boardWash
import com.umutk.pulse.extras.keyboard.KeyboardEffects.keyWash
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.DataArray
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.EmojiSymbols
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.KeyboardTab
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.umutk.pulse.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardReturn
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.ArrowUpward as ArrowUpFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.itemsIndexed
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private const val POPUP_W = 44

/** The whole keyboard: the bar, the keys (or the emoji, menu, clipboard and resize panels) and the pop-up over a pressed key. */
/** The running hue (0..360) of the moving colour light; read only while drawing, so the keys do not recompose with it. */
private val LocalHue = androidx.compose.runtime.compositionLocalOf<androidx.compose.runtime.State<Float>?> { null }

/** True inside the window of the accessibility keyboard: that window is only as big as the keyboard, so the tall window of the floating mode is not used there. */
val LocalOverlayKb = androidx.compose.runtime.compositionLocalOf { false }
internal val LocalOverlayScaleY = androidx.compose.runtime.compositionLocalOf { 1f }

@Composable
fun KeyboardView(st: KbState, act: KbActions, themeId: String = KeyboardPrefs.theme, modifier: Modifier = Modifier) {
    val sysCtx = androidx.compose.ui.platform.LocalContext.current
    remember(st.dark) { KeyboardThemes.loadSystem(sysCtx); st.dark }   // the phone's colours for the "System colours" tone
    val th = KeyboardThemes.of(themeId, st.dark).tuned()
    // the window's side room (the camera's cut-out sideways) is the board's colour; the iOS panel is see-through, so it stays clear there
    if (act is PulseKeyboardService) androidx.compose.runtime.SideEffect { act.paintRoot(if (th.ios || KeyboardPrefs.floatNow) null else th.bg.toArgb()) }
    // the window follows the floating mode at once, whoever switched it (the menu, the tile, Circle to Search)
    val floatWas = remember { booleanArrayOf(false) }
    if (act is PulseKeyboardService) LaunchedEffect(KeyboardPrefs.floatNow) { if (floatWas[0] != KeyboardPrefs.floatNow) { floatWas[0] = KeyboardPrefs.floatNow; act.floatChanged() } }
    val hue: androidx.compose.runtime.State<Float>? = if (KeyboardPrefs.rgbNow > 0) androidx.compose.animation.core.rememberInfiniteTransition(label = "rgb").animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(tween((14000 * 100 / KeyboardPrefs.rgbSpeed.coerceIn(25, 300)), easing = androidx.compose.animation.core.LinearEasing)), label = "hue") else null
    // the person's own font for the labels (Settings > Keyboard > Look), when one was picked
    val ctx0 = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(KeyboardPrefs.fontRev) { KbFont.load(ctx0) }
    val fam = KbFont.family.takeIf { KeyboardPrefs.fontRev >= 0 }
    androidx.compose.runtime.CompositionLocalProvider(LocalHue provides hue, androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = fam ?: androidx.compose.material3.LocalTextStyle.current.fontFamily)) { KeyboardViewBody(th, st, act, modifier) }
}

@Composable
private fun KeyboardViewBody(th: KbTheme, st: KbState, act: KbActions, modifier: Modifier) {
    // turned sideways the keyboard would fill the screen: the keys are lower there (about 60%)
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val land = cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // a phone turned sideways takes a much smaller keyboard (a tablet keeps its size)
    val phoneLand = land && cfg.screenWidthDp < 600
    val scale = KeyboardPrefs.heightAt(land) / 100f * (if (phoneLand) .52f else if (land) .6f else 1f)
    androidx.compose.runtime.SideEffect { if (st.land != land) st.land = land }
    // (the Samsung look: its rows are a little lower than ours, as measured on the real keyboard)
    // the phone keypad has four rows, not five: its keys take the room, and the Old phone look is taller still
    val keyH = (61f * scale * (if (th.samsung) .85f else 1f) * (if (KeyboardPrefs.multiTap) 1.2f else if (KeyboardPrefs.ringPad) 1.35f else 1f) * (if (th.id == "retro") 1.1f else 1f) *
        (if (LocalOverlayKb.current) LocalOverlayScaleY.current else if (KeyboardPrefs.floatNow) KeyboardPrefs.floatScale else 1f)).dp
    val one = KeyboardPrefs.oneHand
    // a pull down on the bar: the keys follow the finger, and let go far enough they go away
    val pull = remember { Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val dens = LocalDensity.current.density
    // a hardware keyboard is attached: only the suggestion bar shows, at the foot of the screen
    // (its other pages, the clipboard, the lock and the rest, open in full as on the screen keyboard, without the letter keys; the translation bar takes the height it needs and sits clear of the screen's foot)
    if (st.hardware && !st.hwOpen && st.panel == "keys") {
        Column(modifier.fillMaxWidth().keyboardBoard(th).padding(bottom = if (st.trans) 18.dp else 0.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).heightIn(min = 52.dp)) { TopBar(th, st, act, onPull = { }, onRelease = { }) }
                // the keyboard button: opens the full keyboard (for typing with the screen, and the clipboard and the rest of its keys)
                BarIcon(th, kbIcon(th, "Keyboard")) { st.hwOpen = true }
            }
        }
        return
    }
    var rootH by remember { mutableStateOf(0f) }
    // easter eggs (typed words, see PulseKeyboardService): a barrel roll, a flip, a rainbow wash
    val eggSpin = remember { Animatable(0f) }
    var eggRainbow by remember { mutableStateOf(false) }
    LaunchedEffect(st.eggN) {
        when (st.egg) {
            "roll" -> { eggSpin.snapTo(0f); eggSpin.animateTo(360f, androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing)); eggSpin.snapTo(0f) }
            "flip" -> { eggSpin.animateTo(180f, androidx.compose.animation.core.tween(500)); kotlinx.coroutines.delay(2500); eggSpin.animateTo(0f, androidx.compose.animation.core.tween(500)) }
            "rainbow", "party" -> { eggRainbow = true; if (st.egg == "party") { eggSpin.animateTo(8f, androidx.compose.animation.core.tween(120)); repeat(6) { eggSpin.animateTo(if (it % 2 == 0) -8f else 8f, androidx.compose.animation.core.tween(160)) }; eggSpin.animateTo(0f, androidx.compose.animation.core.tween(120)) }; kotlinx.coroutines.delay(5000); eggRainbow = false }
        }
    }
    // the floating keyboard: its own height, and the handle's place in the window (the drag is read on the window, which stays still)
    val float = KeyboardPrefs.floatNow && !LocalOverlayKb.current
    var kbH by remember { mutableStateOf(0f) }
    // the bar that stays when the keyboard slides down out of the window
    val barPx = with(LocalDensity.current) { kbBarHeight().toPx() }
    var handleRect by remember { mutableStateOf<Rect?>(null) }
    val floatDrag = remember { BooleanArray(1) }
    var gripRect by remember { mutableStateOf<Rect?>(null) }
    val rootHue = LocalHue.current
    // the gamepad paints no board of its own: its buttons float over whatever the game shows
    Box(modifier.fillMaxWidth().graphicsLayer { rotationZ = eggSpin.value }.then(if (float) Modifier.height((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * .85f).dp) else if (st.panel == "gamepad") Modifier.background(Color.Black) else Modifier.keyboardBoard(th).boardWash(KeyboardPrefs.boardFxNow))
        .then(if (!float && KeyboardPrefs.rgbNow == 1 && rootHue != null) Modifier.drawWithContent { drawContent(); val h = rootHue.value; drawRect(androidx.compose.ui.graphics.Brush.sweepGradient(List(8) { i -> Color.hsv((h + i * 45f) % 360f, .9f, 1f) }), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())) } else Modifier)
        .onSizeChanged { st.rootW = it.width.toFloat(); rootH = it.height.toFloat() }.pointerInput(float, barPx) {
        // the floating keyboard moves by its handle: the finger is followed on the window (which stays still), so the drag is smooth wherever the keyboard goes
        if (!float) return@pointerInput
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            val hr = handleRect
            if (hr == null || !hr.contains(d.position) || gripRect?.contains(d.position) == true) return@awaitEachGesture
            d.consume()
            var last = d.position
            var moved = 0f
            floatDrag[0] = true
            while (true) {
                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                if (!c.pressed) break
                val dx = c.position.x - last.x; val dy = c.position.y - last.y
                last = c.position
                moved += abs(dx) + abs(dy)
                c.consume()
                // down: the keyboard may slide out until only its top bar is left in the window; up: to the top
                val minY = -((kbH - barPx) / (rootH - kbH).coerceAtLeast(1f)).coerceAtLeast(0f)
                KeyboardPrefs.floatY = (KeyboardPrefs.floatY - dy / (rootH - kbH).coerceAtLeast(1f)).coerceIn(minY, 1f)
                val free = (1f - .92f * KeyboardPrefs.floatScale)
                // the keyboard is 92 percent wide: its free room is the other 8, from the left edge to the right one
                KeyboardPrefs.floatX = (KeyboardPrefs.floatX + dx / (st.rootW * free).coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
            floatDrag[0] = false
            st.refreshInsets?.invoke()
            KeyboardPrefs.saveFloat()
            // a tap on the handle (no drag): the line turns into an X; a tap on the X closes the keyboard. A drag only moves it (and puts the X back to a line),
            // so a touch on the handle never closes the keyboard by itself
            if (moved < 12.dp.toPx()) { if (st.floatArmed) { st.floatArmed = false; act.hide() } else st.floatArmed = true }
            else st.floatArmed = false
        }
    }.pointerInput(Unit) {
        // a quick swipe down anywhere on the keyboard: it slides away and the keyboard closes (watched first, so the keys still get their touches)
        awaitEachGesture {
            val d = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
            st.swiped = false
            val t0 = d.uptimeMillis; var done = false
            while (!done) {
                val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                if (!c.pressed) break
                val dy = c.position.y - d.position.y; val dx = c.position.x - d.position.x
                if (!float && st.panel in setOf("keys", "gamepad", "keyset") && !st.cursorDrag && dy > 70.dp.toPx() && abs(dx) < dy * .5f && c.uptimeMillis - t0 < 600 && st.preview?.alts.isNullOrEmpty() && !st.ringHeld) {
                    done = true; c.consume(); st.trail = emptyList(); st.swiped = true; st.preview = null
                    act.hide()
                }
            }
        }
    }) {
        // the picture behind the keys (Settings > Effects), under a black layer of the chosen strength
        KbPicture(KeyboardPrefs.bgPath, KeyboardPrefs.bgDim)
        if (KeyboardPrefs.boardFxNow == 7 || eggRainbow) RgbWash()
        Column(
            (if (float) Modifier.fillMaxWidth(.92f * KeyboardPrefs.floatScale).align(Alignment.BottomStart)
                .offset { IntOffset((st.rootW * (1f - .92f * KeyboardPrefs.floatScale) * KeyboardPrefs.floatX).roundToInt(), -((rootH - kbH).coerceAtLeast(0f) * KeyboardPrefs.floatY).roundToInt()) }
                .onSizeChanged { kbH = it.height.toFloat() }
                .onGloballyPositioned { c ->
                    // the keyboard's place tells the system which part of the window takes touches; the rest of the window belongs to the app
                    val bnd = c.boundsInRoot()
                    val r = intArrayOf(bnd.left.roundToInt(), bnd.top.roundToInt(), bnd.right.roundToInt(), bnd.bottom.roundToInt())
                    // (while the handle is dragged the touches stay with this window anyway: the system is asked again once, when the finger lifts, not on every frame)
                    if (!r.contentEquals(st.floatRect)) { st.floatRect = r; if (!floatDrag[0]) st.refreshInsets?.invoke() }
                }
                .clip(RoundedCornerShape(16.dp)).keyboardBoard(th).boardWash(KeyboardPrefs.boardFxNow)
                else if (one == "off") Modifier.fillMaxWidth() else Modifier.fillMaxWidth(.82f).align(if (one == "left") Alignment.TopStart else Alignment.TopEnd))
                .padding(horizontal = if (float) 12.dp else if (th.samsung && !land) 6.dp else if (KeyboardPrefs.emojiFull && st.panel == "emoji") 2.dp else if (land && !KeyboardPrefs.compact) KeyboardPrefs.landSidePad.coerceAtMost(((cfg.screenWidthDp - 260) / 2).coerceAtLeast(2)).dp else (if (KeyboardPrefs.compact) maxOf(KeyboardPrefs.sideAt(land), cfg.screenWidthDp * (100 - KeyboardPrefs.compactPct) / 200) else KeyboardPrefs.sidePad).coerceAtMost(((cfg.screenWidthDp - 140) / 2).coerceAtLeast(2)).dp).padding(bottom = (if (phoneLand) KeyboardPrefs.landBottomPad else KeyboardPrefs.bottomPad).dp),
        ) {
            // the floating keyboard is 90 percent wide and moves by its handle anywhere on the screen (the drag itself is read above, on the window)
            // the handle: one line; tapped, its two halves turn into an X (an animation, no icon), which closes the keyboard on a second tap; after three seconds it is a line again
            if (float) {
                LaunchedEffect(st.floatArmed) { if (st.floatArmed) { kotlinx.coroutines.delay(3000); st.floatArmed = false } }
                val x by animateFloatAsState(if (st.floatArmed) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = .7f, stiffness = 500f), label = "floatX")
                val lineCol = th.sub.copy(alpha = .8f)
                val xCol = th.text
                Box(Modifier.fillMaxWidth().height(30.dp).onGloballyPositioned { handleRect = it.boundsInRoot() }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(width = 60.dp, height = 26.dp)) {
                        val c = center
                        val len = (56.dp.toPx() + (22.dp.toPx() - 56.dp.toPx()) * x)
                        val col = androidx.compose.ui.graphics.lerp(lineCol, xCol, x)
                        val w = 5.dp.toPx() + 1.dp.toPx() * x
                        listOf(1f, -1f).forEach { sgn ->
                            rotate(45f * sgn * x, c) {
                                drawLine(col, androidx.compose.ui.geometry.Offset(c.x - len / 2, c.y), androidx.compose.ui.geometry.Offset(c.x + len / 2, c.y), w, StrokeCap.Round)
                            }
                        }
                    }
                    // the resize grip at the right end of the handle: dragging it makes the keyboard smaller or bigger
                    Box(Modifier.align(Alignment.CenterEnd).size(34.dp).onGloballyPositioned { gripRect = it.boundsInRoot() }.pointerInput(Unit) {
                        var startScale = 1f
                        var startWidth = 1f
                        var startHeight = 1f
                        var dragX = 0f
                        var dragY = 0f
                        detectDragGestures(
                            onDragStart = {
                                startScale = KeyboardPrefs.floatScale
                                startWidth = (st.rootW * .92f * startScale).coerceAtLeast(1f)
                                startHeight = kbH.coerceAtLeast(1f)
                                dragX = 0f
                                dragY = 0f
                            },
                            onDragEnd = { KeyboardPrefs.saveFloat() },
                        ) { c, d ->
                            c.consume()
                            dragX += d.x
                            dragY += d.y
                            val factor = 1f + (dragX / startWidth + dragY / startHeight) / 2f
                            KeyboardPrefs.floatScale = (startScale * factor).coerceIn(.55f, 1f)
                        }
                    }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(14.dp)) {
                            val w = size.width
                            listOf(.35f, .7f, 1f).forEach { f -> drawLine(th.sub.copy(alpha = .8f), androidx.compose.ui.geometry.Offset(w, w * (1f - f)), androidx.compose.ui.geometry.Offset(w * (1f - f), w), 2.dp.toPx(), StrokeCap.Round) }
                        }
                    }
                }
            }
            // the number pad has no bar, except while there is something to offer for the field: a saved login, a code, the copied text
            if (!st.numpad || st.emailBar || st.inline.isNotEmpty() || st.vaultChips.isNotEmpty() || st.slots.any { it.isNotBlank() }) Box { TopBar(th, st, act, onPull = { dy -> scope.launch { pull.snapTo((pull.value + dy).coerceAtLeast(0f)) } }, onRelease = {
                // a pull down on the bar closes the keyboard at once (nothing slides: the window behind it stayed black while it moved)
                if (pull.value > 56 * dens) act.hide()
                scope.launch { pull.snapTo(0f) }
            }); if (KeyboardPrefs.topBright < 100) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = (100 - KeyboardPrefs.topBright) / 100f))) }
            if (KeyboardPrefs.animOn) AnimatedContent(st.panel, transitionSpec = { (fadeIn(tween(130)) + slideInVertically(tween(160)) { it / 14 }) togetherWith fadeOut(tween(90)) }, label = "panel") { p -> Panel(p, th, st, act, keyH) }
            else Panel(st.panel, th, st, act, keyH)
        }
        // the brightness: a black veil over the keys (the pop-up above stays bright)
        if (!float && KeyboardPrefs.bright < 100) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = (100 - KeyboardPrefs.bright) / 100f)))
        if (KeyboardPrefs.shade != 0) androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val k = KeyboardPrefs.shadeSize / 100f; val w = size.width; val h = size.height
            val (x, y, sw, sh) = when (KeyboardPrefs.shade) { 2 -> listOf(0f, 0f, w, h * k); 3 -> listOf(0f, h * (1f - k), w, h * k); 4 -> listOf(0f, 0f, w * k, h); 5 -> listOf(w * (1f - k), 0f, w * k, h); else -> listOf(0f, 0f, w, h) }
            drawRect(Color.Black.copy(alpha = KeyboardPrefs.shadeDark / 100f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(sw, sh))
        }
        Trail(th, st)
        PressFx(th, st)
        Preview(th, st)
        // private typing: the hat mark sits at the bottom middle, so it is seen whatever the keyboard shows
        // private typing: a big faint hat behind the keys, only on the keys page; it shows for a moment after every key and fades out
        if (st.incognito && st.panel == "keys") {
            val hat = remember { androidx.compose.animation.core.Animatable(0f) }
            // switching private typing on (or coming back to the keys) shows the big mark for a moment; every key after that flashes it faintly
            LaunchedEffect(st.incognito, st.panel) { hat.snapTo(.5f); kotlinx.coroutines.delay(900); hat.animateTo(0f, androidx.compose.animation.core.tween(900)) }
            LaunchedEffect(st.keyTick) { if (st.keyTick > 0) { hat.snapTo(.2f); hat.animateTo(0f, androidx.compose.animation.core.tween(1400)) } }
            com.umutk.pulse.extras.IncognitoGlyph(th.sub, 150.dp, Modifier.align(Alignment.Center).graphicsLayer { alpha = hat.value })
        }
    }
}

@Composable
private fun Panel(p: String, th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    Column(Modifier.onSizeChanged { if (p == "keys" && it.height > 0) st.keysH = it.height }) {
        when (p) {
            // the emoji page is opaque: what is behind it (the gamepad, the arrows of the bar) does not show through
            "emoji" -> if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) {
                // a wide screen shows two pages side by side: the emoji (or symbols, or text and art) on the left, the keys on the right
                // the keys are rows that stack in a column of their own (a Box would lay them on top of each other, and only the last row would show)
                val eth = emojiTh(th)
                val emoji: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = { Box(Modifier.weight(1f).keyboardBoard(eth)) { EmojiPanel(eth, st, act, keyH, split = true) } }
                val keys: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = { Column(Modifier.weight(1f)) { KeysPanel(th, st, act, keyH) } }
                Row(Modifier.fillMaxWidth().keyboardBoard(th)) {
                    if (KeyboardPrefs.emojiRight) { keys(); emoji() } else { emoji(); keys() }
                }
            } else { val eth = emojiTh(th); Box(Modifier.fillMaxWidth().keyboardBoard(eth)) { EmojiPanel(eth, st, act, keyH) } }
            "menu" -> MenuPanel(th, st, act, keyH)
            "menuEdit" -> MenuEditPanel(th, st, keyH)
            "barEdit" -> MenuEditPanel(th, st, keyH, bar = true)
            "clip" -> { if (st.numpad) NumPanelClose(th, st); ClipPanel(th, st, act, keyH) }
            "gamepad" -> GamepadPanel(th, act)
            "auth" -> { if (st.numpad) NumPanelClose(th, st); AuthPanel(th, st, act, keyH) }
            "vault" -> VaultPanel(th, st, act, keyH)
            "dict" -> DictPanel(th, st, act, keyH)
            "stickers" -> StickerPanel(th, st, act, keyH)
            "notes" -> NotesPanel(th, st, act, keyH)
            "bookmarks" -> BookmarksPanel(th, st, act, keyH)
            "aiWrite" -> AiWritePanel(th, st, act, keyH)
            "apps" -> AppsPanel(th, st, keyH)
            "voice" -> VoicePanel(th, st, act, keyH)
            "resize" -> ResizePanel(th, st, keyH)
            "keyset" -> KeysetPanel(th, st, act, keyH)
            "layout" -> LayoutPanel(th, st, keyH)
            // the toolkit's toys from the ⋮ menu, full width, with a way back to the keys
            "toys" -> Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().height(36.dp).clickable { st.panel = "keys" }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ChevronLeft, null, tint = th.text, modifier = Modifier.size(20.dp)); Text(tr("Toolkit", "Araç kutusu"), color = th.text, fontSize = 14.sp)
                }
                Row(Modifier.fillMaxWidth()) { KbSideTool("tools", th, act, keyH, st); KbSideTool("notes", th, act, keyH, st) }
            }
            else -> when {
                st.forceLayout == "game" -> GamePad(th, act, keyH)
                st.forceLayout == "numpad" || (st.numpad && st.forceLayout == null) -> NumPad(th, st, act, keyH)
                else -> {
                    // a wide tablet keyboard: the keys in the middle, a tool at each side (calculator, number pad) in the room that was empty
                    val cfgS = androidx.compose.ui.platform.LocalConfiguration.current
                    val ctxKb = androidx.compose.ui.platform.LocalContext.current
                    val wide = cfgS.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfgS.smallestScreenWidthDp >= 600 && cfgS.screenWidthDp >= 900 && !LocalOverlayKb.current && !KeyboardPrefs.floatNow
                    val l = KeyboardPrefs.sideLeft.takeIf { wide && it != "none" }; val r = KeyboardPrefs.sideRight.takeIf { wide && it != "none" }
                    if (l == null && r == null) KeysPanel(th, st, act, keyH)
                    else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        // each side tool folds away to a thin edge with a chevron, and comes back from it
                        @Composable fun fold(hidden: Boolean, left: Boolean, flip: () -> Unit) = Box(Modifier.width(18.dp).height(keyH * 4).clickable { flip(); KeyboardPrefs.save(ctxKb) }, contentAlignment = Alignment.Center) {
                            Icon(if (hidden == left) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft, null, tint = th.sub, modifier = Modifier.size(16.dp))
                        }
                        if (l != null) { if (!KeyboardPrefs.sideLeftHidden) KbSideTool(l, th, act, keyH, st); fold(KeyboardPrefs.sideLeftHidden, true) { KeyboardPrefs.sideLeftHidden = !KeyboardPrefs.sideLeftHidden } }
                        Column(Modifier.weight(1f)) { KeysPanel(th, st, act, keyH) }
                        if (r != null) { fold(KeyboardPrefs.sideRightHidden, false) { KeyboardPrefs.sideRightHidden = !KeyboardPrefs.sideRightHidden }; if (!KeyboardPrefs.sideRightHidden) KbSideTool(r, th, act, keyH, st) }
                    }
                }
            }
        }
    }
}

/** The number pad has no bar, so the clipboard and the codes opened from it get a close key that brings the digits back. */
@Composable
private fun NumPanelClose(th: KbTheme, st: KbState) {
    Row(Modifier.fillMaxWidth().height(36.dp).background(th.bg), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        BarIcon(th, kbIcon(th, "Close")) { st.panel = "keys" }
    }
}

/** The number pad of number, phone, date and numeric-password fields: big digits and nothing else. */
@Composable
private fun NumPad(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val h = keyH * .95f
    listOf("123", "456", "789").forEach { line ->
        Row(Modifier.fillMaxWidth()) { line.forEach { d -> Key(th, st, act, KbKey(d.toString(), KeyKind.CHAR, 1f), h) } }
    }
    Row(Modifier.fillMaxWidth()) {
        Key(th, st, act, KbKey("+", KeyKind.CHAR, 1f), h)
        Key(th, st, act, KbKey("0", KeyKind.CHAR, 1f), h)
        Key(th, st, act, KbKey("", KeyKind.DELETE, 1f), h)
    }
    Row(Modifier.fillMaxWidth()) {
        Key(th, st, act, KbKey("*", KeyKind.CHAR, 1f), h * .8f)
        Key(th, st, act, KbKey("#", KeyKind.CHAR, 1f), h * .8f)
        // the bottom right key: the field's action, or the character chosen in Settings > Keyboard > Number pad
        val ek = KeyboardPrefs.numEnter
        Key(th, st, act, if (ek == "enter") KbKey("", KeyKind.ENTER, 1f) else KbKey(ek, KeyKind.CHAR, 1f), h * .8f)
    }
}

/** A chosen layout, over whatever the field itself would ask for. "Default" clears the pick, so the field decides again. */
@Composable
private fun LayoutPanel(th: KbTheme, st: KbState, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    // each layout has its own icon; the rows share the height evenly
    val options = listOf(
        Triple(null, tr("Default", "Varsayılan"), "Keyboard"),
        Triple("phone", tr("Old phone (T9)", "Eski telefon (T9)"), "Keyboard"),
        Triple("ring", tr("Ring keypad", "Halka tuşlar"), "Keyboard"),
        Triple("numpad", tr("Numbers", "Sayılar"), "Pin"),
        Triple("game", tr("Game controls", "Oyun tuşları"), "SportsEsports"),
        Triple("gamepad", tr("Gamepad", "Gamepad"), "SportsEsports"),
    )
    Column(Modifier.fillMaxWidth().height(keyH * 4.9f), verticalArrangement = Arrangement.SpaceEvenly) {
        Text(tr("Key layout", "Tuş düzeni"), color = th.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp))
        options.forEach { (v, label, icon) ->
            // the gamepad is one of the layouts: it opens its own panel
            val on = when (v) {
                "phone" -> KeyboardPrefs.multiTap
                "ring" -> KeyboardPrefs.ringPad
                "gamepad" -> st.panel == "gamepad"
                else -> !KeyboardPrefs.multiTap && !KeyboardPrefs.ringPad && st.forceLayout == v
            }
            Row(
                Modifier.fillMaxWidth().clickable {
                    if (v == "gamepad") st.panel = "gamepad"
                    else {
                        KeyboardPrefs.multiTap = v == "phone"
                        KeyboardPrefs.ringPad = v == "ring"
                        KeyboardPrefs.save(ctx)
                        st.forceLayout = if (v == "phone" || v == "ring") null else v
                        st.panel = "keys"
                    }
                }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (icon == "SportsEsports") Icons.Rounded.SportsEsports else kbIcon(th, icon), null, tint = if (on) th.accent else th.text, modifier = Modifier.size(22.dp))
                Text(label, color = if (on) th.accent else th.text, fontSize = 16.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, modifier = Modifier.weight(1f).padding(start = 12.dp))
                // (the gamepad has no picture: its arrow and button signs showed as emojis)
                if (v != "gamepad") LayoutMiniPreview(th, v, st.lang) else Spacer(Modifier.width(72.dp))
                // the tick keeps its place whether it shows or not, so the picture never moves
                Box(Modifier.padding(start = 6.dp).size(20.dp)) { if (on) Icon(kbIcon(th, "Check"), null, tint = th.accent, modifier = Modifier.size(20.dp)) }
            }
        }
        // the key set (F keys, Shift, Ctrl, arrows ...) sits with the layouts, with a picture like theirs
        Row(Modifier.fillMaxWidth().clickable { st.panel = "keyset" }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(kbIcon(th, "Keyboard"), null, tint = th.text, modifier = Modifier.size(22.dp))
            Text(tr("Key set", "Tuş seti"), color = th.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            KeySetMiniPreview(th)
            Spacer(Modifier.width(26.dp))
        }
        // where the keys sit: full width, one hand at the left or right, split in two halves
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("off" to tr("Full", "Tam"), "left" to tr("Left", "Sol"), "right" to tr("Right", "Sağ"), "split" to tr("Split", "Bölünmüş")).forEach { (v, label) ->
                val on = if (v == "split") KeyboardPrefs.split else !KeyboardPrefs.split && KeyboardPrefs.oneHand == v
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).border(2.dp, if (on) th.accent else Color.Transparent, RoundedCornerShape(8.dp)).clickable {
                        if (v == "split") { KeyboardPrefs.split = true; KeyboardPrefs.oneHand = "off" } else { KeyboardPrefs.split = false; KeyboardPrefs.oneHand = v }
                        KeyboardPrefs.save(ctx); st.panel = "keys"
                    }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HandMiniPreview(th, v)
                    Text(label, color = if (on) th.accent else th.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

/** A small picture of the key set: Esc, Tab, Ctrl, Alt, the F keys and the arrows. */
@Composable
private fun KeySetMiniPreview(th: KbTheme) {
    val rows = listOf(listOf("Esc", "Tab", "Ctrl", "Alt"), listOf("F1", "F2", "F3", "F4"), listOf("←", "↑", "↓", "→"))
    Box(Modifier.width(72.dp).height(30.dp).clip(RoundedCornerShape(5.dp)).background(th.bg).padding(2.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            rows.forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    row.forEach { label -> Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(th.key), contentAlignment = Alignment.Center) { Text(label, color = th.text, fontSize = 4.5.sp, maxLines = 1) } }
                }
            }
        }
    }
}

/** A small picture of where the keys sit: [mode] off, left, right or split. */
@Composable
private fun HandMiniPreview(th: KbTheme, mode: String) {
    val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(5.dp)).background(th.bg).padding(2.dp)) {
        val align = when (mode) { "left" -> Alignment.CenterStart; "right" -> Alignment.CenterEnd; else -> Alignment.Center }
        Column(Modifier.align(align).fillMaxWidth(if (mode == "left" || mode == "right") .72f else 1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            rows.forEach { r ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    val half = r.length / 2
                    r.forEachIndexed { i, _ ->
                        if (mode == "split" && i == half) Box(Modifier.weight(2.5f))
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(1.5.dp)).background(th.key))
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutMiniPreview(th: KbTheme, kind: String?, lang: String) {
    val rows = when (kind) {
        "phone" -> listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
        "ring" -> listOf(listOf("·1·", "·2·", "·3·"), listOf("·4·", "·5·", "·6·"), listOf("·7·", "·8·", "·9·"), listOf("⇧", "·0·", "⌫"))
        "numpad" -> listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("+", "0", "⌫"), listOf("*", "#", "↵"))
        "game" -> listOf(listOf("W", "Q", "E"), listOf("A", "S", "D", "⇧", "Ctrl"), listOf("Space", "↵"))
        "gamepad" -> listOf(listOf("▲", "Y", "A"), listOf("◀", "●", "X"), listOf("▼", "▶", "B"))
        else -> KeyboardLayouts.lang(lang).rows.map { row -> row.map { it.toString() } }
    }
    Box(
        Modifier.width(72.dp).height(30.dp).clip(RoundedCornerShape(5.dp))
            .background(th.bg).padding(2.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            rows.forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    row.take(12).forEach { label ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(th.key),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, color = th.text, fontSize = 4.5.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** One key of the Game layout, its share of the row's width given by [w]. */
@Composable
private fun RowScope.GCell(th: KbTheme, act: KbActions, h: androidx.compose.ui.unit.Dp, id: String, w: Float = 1f) {
    val d = ExtraKeys.byId(id) ?: return
    // pressed down and let go with the finger (a real held key where the keys can be sent that way), else typed once when the finger lifts
    val sent = remember { booleanArrayOf(false) }
    ExtraCell(th, 0.dp, h, d, 0, Modifier.weight(w), hold = { dn -> if (dn) sent[0] = act.gameHold(d.id, true) else if (sent[0]) { act.gameHold(d.id, false); sent[0] = false } else act.extraKey(d.id) }) { act.extraKey(d.id) }
}

/** A WASD cluster for movement and a handful of action keys for the other hand: real key codes, so a game reads them like a hardware keyboard. */
@Composable
private fun GamePad(th: KbTheme, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val h = keyH * .9f
    Row(Modifier.fillMaxWidth()) {
        // the WASD cluster on the left, three rows so W sits centred above A/S/D
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth()) { Spacer(1f); GCell(th, act, h, "gW"); Spacer(1f) }
            Row(Modifier.fillMaxWidth()) { GCell(th, act, h, "gA"); GCell(th, act, h, "gS"); GCell(th, act, h, "gD") }
        }
        // the action keys on the right
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth()) { GCell(th, act, h, "gQ"); GCell(th, act, h, "gE") }
            Row(Modifier.fillMaxWidth()) { GCell(th, act, h, "gShift"); GCell(th, act, h, "gCtrl") }
        }
    }
    Row(Modifier.fillMaxWidth()) { GCell(th, act, h, "gSpace", 2f); GCell(th, act, h, "gEnter", 1f) }
}

/** The path of a swipe over the letters. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.Trail(th: KbTheme, st: KbState) {
    // the swipe-typing path is no longer drawn (the blue line); the keys it passes still spell the word
    val t = st.trail
    if (true || t.size < 2) return
    Canvas(Modifier.matchParentSize()) {
        val path = Path().apply { moveTo(t[0].x, t[0].y); for (i in 1 until t.size) lineTo(t[i].x, t[i].y) }
        drawPath(path, th.accent.copy(alpha = .75f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
    }
}

// ---- the bar ---------------------------------------------------------------------------------------------------------------------------------------

/** The height of the suggestion bar: a third lower on a phone turned sideways. */
@Composable
private fun kbBarHeight(): androidx.compose.ui.unit.Dp {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    // the floating keyboard keeps its bar slim, so its keys get the room
    val height = if (KeyboardPrefs.floatNow && !LocalOverlayKb.current) 38.dp
        else if (cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp < 600) 30.dp
        else if (KeyboardPrefs.theme == "samsung") 49.dp else 44.dp
    // (the sideways bar height is a phone's: a tablet keeps the upright one)
    val pct = (if (cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfg.smallestScreenWidthDp < 600) KeyboardPrefs.landBarPct else KeyboardPrefs.barPct) / 100f
    return height * pct * if (LocalOverlayKb.current) LocalOverlayScaleY.current else 1f
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TopBar(th: KbTheme, st: KbState, act: KbActions, onPull: (Float) -> Unit, onRelease: () -> Unit) {
    val floatingKeyboard = KeyboardPrefs.floatNow || LocalOverlayKb.current
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    if (st.trans) { TransBar(th, st, act); return }
    // "save this login?" on the keys, not in a notification: the bar shows it while the answer is open (ten minutes)
    val ask = LoginSaver.live()
    if (ask != null && st.panel == "keys" && !st.incognito) { LoginAskBar(th, ask); return }
    // Ctrl+A selected everything: Copy and Cut straight away, the cross puts the bar away
    if (st.copyAsk && st.panel == "keys") { CopyAskBar(th, st, act); return }
    // the emoji page: the bar above takes the categories, with only a back button at its left
    if (st.panel == "emoji") {
        val eth = emojiTh(th)
        // a pull down on the emoji bar closes the keyboard too, as on the bar of the keys (it did nothing here)
        Box(Modifier.keyboardBoard(eth).pointerInput(Unit) {
            detectVerticalDragGestures(onDragEnd = { onRelease() }, onDragCancel = { onRelease() }) { change, dy -> change.consume(); onPull(dy) }
        }) { EmojiTopBar(eth, st, act) }
        return
    }
    // the Samsung look: while there is nothing to suggest the bar holds its round tool buttons (the smart fix, emoji, translate, clipboard, settings, more)
    val samBar = th.samsung && st.panel == "keys" && st.inline.isEmpty() && st.vaultChips.isEmpty() && st.slots.none { it.isNotEmpty() }
    // a field that takes suggestions keeps its bar at full height while nothing is suggested (a word the dictionary does not know): the bar used to shrink to a thin handle and
    // grow again with the next word, and the keys jumped up and down with it. Only a field without suggestions (a password box, a number field), or the setting off, gives the room to the keys
    val keepBar = KeyboardPrefs.suggestions && (!st.plain || st.terminal) && st.panel == "keys"
    val barHasContent = samBar || keepBar || st.toolbar || st.panel != "keys" || st.inline.isNotEmpty() || st.vaultChips.isNotEmpty() || st.slots.any { it.isNotEmpty() }
    // no suggestions: no container, only a short handle line just above the keys (the space of an empty bar is given to the keys)
    if (!barHasContent) {
        Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(th.sub.copy(alpha = .35f)))
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().height(kbBarHeight()).pointerInput(Unit) {
            // a pull down on the bar closes the keyboard
            detectVerticalDragGestures(onDragEnd = { onRelease() }, onDragCancel = { onRelease() }) { change, dy -> change.consume(); onPull(dy) }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!samBar && (KeyboardPrefs.barTools || st.panel != "keys")) BarIcon(th, if (st.toolbar || st.panel != "keys") kbIcon(th, "Close") else kbIcon(th, "ExpandMore")) { if (st.panel != "keys") st.panel = "keys" else st.toolbar = !st.toolbar }
        if ((st.toolbar && KeyboardPrefs.barTools) || samBar) {
            // the icons share the width evenly; only when they would be smaller than a finger's reach does the row scroll
            // the person's own tools (the edit shortcuts select all, copy, cut, paste first by default); a list left empty falls back to the default tools,
            // so the arrow never opens an empty bar. The Samsung look keeps its four round buttons until the bar is edited
            val own = KeyboardPrefs.toolbarItems.split(',').filter { id -> id != "menu" && ExtraKeys.toolbar.any { it.first == id } }
            val selected = if (th.samsung && !KeyboardPrefs.barEdited) listOf("emoji", "translate", "clip", "settings")
                else own.ifEmpty { ExtraKeys.DEFAULT_TOOLBAR.split(',').filter { it != "menu" } }
            val shown = selected + if (landscape) listOf("notes", "arrows").filterNot { it in selected } else emptyList()
            BoxWithConstraints(Modifier.weight(1f)) {
                val slot = if (shown.isEmpty()) maxWidth else maxOf(44.dp, maxWidth / shown.size)
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    shown.forEach { id ->
                        Box(Modifier.width(slot), contentAlignment = Alignment.Center) {
                            BarIcon(th, toolIcon(th, id), on = toolOn(id, st)) { when (id) { "selectAll", "copy", "cut", "paste", "undo", "redo" -> act.edit(id); "emoji" -> act.emojiPanel(); "lang" -> act.lang(); else -> act.menu(id) } }
                        }
                    }
                }
            }
            // a wide tablet keyboard with tools at its sides: one button folds both away (the keys take the whole width) and brings them back
            val cfgT = androidx.compose.ui.platform.LocalConfiguration.current
            val ctxT = LocalContext.current
            if (cfgT.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfgT.smallestScreenWidthDp >= 600 && cfgT.screenWidthDp >= 900 && !floatingKeyboard && (KeyboardPrefs.sideLeft != "none" || KeyboardPrefs.sideRight != "none")) {
                val bothHidden = KeyboardPrefs.sideLeftHidden && KeyboardPrefs.sideRightHidden
                FluentBarIcon(th, "fullscreen", on = bothHidden) { val h = !bothHidden; KeyboardPrefs.sideLeftHidden = h; KeyboardPrefs.sideRightHidden = h; KeyboardPrefs.save(ctxT) }
            }
            // the three dots always sit at the right end, drawn in Fluent; a long press on them edits the bar right here (which tools, in which order), on a page of its own
            if (th.samsung || KeyboardPrefs.toolbarItems.split(',').contains("menu")) FluentBarIcon(th, "more", on = toolOn("menu", st), onLongClick = { act.longFeedback(); st.panel = "barEdit" }) { act.menu("menu") }
        } else if ((st.inline.isNotEmpty() || st.vaultChips.isNotEmpty() || codeAlone(st)) && !floatingKeyboard) {
            // a password manager has something for this field (login, password, card): its own suggestions take the bar, close together,
            // each on a grey rounded back; one alone sits in the middle, several scroll with an arrow at each end
            val scroll = rememberScrollState()
            val sc = rememberCoroutineScope()
            // the one-time code that just came stands first, whatever else there is
            val code = st.slots.indexOfFirst { it.length > 1 && it.startsWith("\u0005") }
            val one = st.inline.size + st.vaultChips.size + (if (code >= 0) 1 else 0) == 1
            // each chip is a real system view (the password manager draws it): key() on the view itself keeps it from being torn
            // down and rebuilt on every recomposition (every pixel of a swipe on the bar is one) — that teardown was the glitch where
            // the grey back vanished mid-drag while the chip's own text, a separate rendered surface, stayed put a frame longer
            @Composable fun chips() {
                if (code >= 0) Box(Modifier.clickable { act.slot(code) }.padding(horizontal = 8.dp)) { CodeChip(st.slots[code].drop(1), th) }
                if (st.vaultChips.isNotEmpty() && st.vaultChips[0].icon == "timer") VaultChips(st, th, act)
                st.inline.forEach { v -> key(v) {
                    // the chip is drawn by the password manager on a surface of its own over the keyboard: it is cut by hand to what of it is still in the scrolling
                    // part, or its text would run on over the arrows and the buttons beside it
                    Box(Modifier.onGloballyPositioned { p ->
                        val b = p.boundsInWindow(); val o = p.positionInWindow()
                        val r = android.graphics.Rect((b.left - o.x).toInt(), 0, (b.right - o.x).toInt(), p.size.height)
                        v.clipBounds = if (r.width() <= 0) android.graphics.Rect(0, 0, 1, 1) else r
                    }.clip(RoundedCornerShape(20.dp)).background(lerp(th.key, Color(0xFF808080), .07f))) {
                        androidx.compose.ui.viewinterop.AndroidView(factory = { c ->
                            // the chip's picture is a surface of its own; it stays on top of the window (the default), because a surface behind the window
                            // gets no touches: a tap on the password manager's chip then did nothing and nothing was filled in
                            if (android.os.Build.VERSION.SDK_INT >= 30) runCatching { (v as? android.widget.inline.InlineContentView)?.setZOrderedOnTop(true) }
                            android.widget.FrameLayout(c).also { f -> (v.parent as? android.view.ViewGroup)?.removeView(v); f.addView(v) }
                        })
                    }
                } }
                if (st.vaultChips.isNotEmpty() && st.vaultChips[0].icon != "timer") VaultChips(st, th, act)
            }
            Row(Modifier.weight(1f).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (!one) Box(Modifier.size(32.dp).clickable { sc.launch { scroll.animateScrollBy(-260f) } }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, null, tint = th.sub, modifier = Modifier.size(22.dp)) }
                if (one) Row(Modifier.weight(1f).fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { chips() }
                else Row(Modifier.weight(1f).fillMaxSize().horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) { chips() }
                if (!one) Box(Modifier.size(32.dp).clickable { sc.launch { scroll.animateScrollBy(260f) } }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ChevronRight, null, tint = th.sub, modifier = Modifier.size(22.dp)) }
            }
        } else if (st.emailBar && !floatingKeyboard) {
            EmailChips(st, th, act)
        } else if (floatingKeyboard) {
            Row(Modifier.weight(1f).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (st.panel == "keys") {
                    if (KeyboardPrefs.suggestions && !st.plain && st.slots.any { it.isNotBlank() }) {
                        st.slots.take(3).forEachIndexed { i, suggestion ->
                            Box(
                                Modifier.weight(1f).fillMaxHeight().combinedClickable(
                                    enabled = suggestion.isNotBlank(),
                                    onClick = { if (st.banAsk == i) st.banAsk = -1 else act.slot(i) },
                                    onLongClick = { act.longFeedback(); act.slotLong(i) },
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (st.banAsk == i) BanAsk(i, th, act, 18)
                                else if (suggestion.startsWith(EmojiData.EMOJI_PACK)) EmojiPackSlot(suggestion, i, 16, act, th.text)
                                else if (suggestion.isNotBlank()) Text(suggestion, color = th.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        } else {
            var barW by remember { mutableIntStateOf(0) }
            val dens = androidx.compose.ui.platform.LocalDensity.current
            Row(Modifier.weight(1f).fillMaxSize().onSizeChanged { barW = it.width }, verticalAlignment = Alignment.CenterVertically) {
                // a suggestion too long for its third of the bar: first only two are shown, then only the best one (the middle), and only then
                // does its text get smaller, down to two lines at the worst
                fun plain(x: String) = x.isNotEmpty() && x[0] !in "\u0001\u0002\u0003\u0005" && !x.startsWith(EmojiData.EMOJI_PACK)
                val barAll = with(dens) { barW.toDp().value }
                // a wide bar shows more words after the three: four in all on a phone in landscape, eight on a tablet (about one per 100 dp)
                val cfgB = androidx.compose.ui.platform.LocalConfiguration.current
                val wideBar = cfgB.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE || cfgB.smallestScreenWidthDp >= 600
                val extraN = if (!wideBar || st.plain || !KeyboardPrefs.suggestions || st.banAsk >= 0) 0 else minOf(st.more.size, if (cfgB.smallestScreenWidthDp >= 600) 5 else 1, (barAll / 100f).toInt() - 3).coerceAtLeast(0)
                val barDp = if (extraN > 0) barAll * 3f / (3 + extraN) else barAll
                // an e-mail address goes on two lines (the name, then @ and the domain), so it never pushes the other words off the bar
                fun mailOf(x: String) = x.length > 3 && '@' in x && ' ' !in x && x.indexOf('@') > 0
                fun fitsIn(x: String, slots: Int) = mailOf(x) || barDp <= 0f || x.length * 20f * .56f <= barDp / slots - 14f
                val shownSlots: Set<Int> = run {
                    val all = st.slots.indices.toSet()
                    if (st.slots.all { !plain(it) || fitsIn(it, 3) }) return@run all
                    // a single word too long for its third and nothing else in the bar: it takes the whole bar, centred, instead of being squeezed at one side
                    st.slots.indices.filter { st.slots[it].isNotEmpty() }.let { f -> if (f.size == 1 && plain(st.slots[f[0]])) return@run setOf(f[0]) }
                    // the right place holds the emojis, the copied text or a picture: the left and middle words stay where they are (their text gets smaller instead)
                    st.slots.getOrElse(2) { "" }.let { r -> if (r.isNotEmpty() && !plain(r)) return@run all }
                    // two: the right word steps aside, unless it is the copied item / a photo, then the left one
                    val two = if (plain(st.slots.getOrElse(2) { "" }) || st.slots.getOrElse(2) { "" }.isEmpty()) setOf(0, 1) else setOf(1, 2)
                    if (two.all { j -> st.slots.getOrElse(j) { "" }.let { !plain(it) || fitsIn(it, 2) } }) return@run two
                    setOf(if (st.slots.getOrElse(1) { "" }.isNotEmpty()) 1 else st.slots.indices.maxByOrNull { st.slots[it].length } ?: 1)
                }
                val shownN = shownSlots.size
                st.slots.forEachIndexed { i, s0 ->
                    val s = if (i in shownSlots) s0 else ""
                    val wt = if (i in shownSlots) 1f else 0.001f
                    Box(Modifier.weight(wt).fillMaxSize().combinedClickable(
                        enabled = s.isNotEmpty(),
                        onClick = { if (st.banAsk == i) st.banAsk = -1 else act.slot(i) },
                        onLongClick = { act.longFeedback(); act.slotLong(i) },
                    ), contentAlignment = Alignment.Center) {
                        if ((st.previewText != null || st.previewShot) && i == 2) SlotPreview(st, th)
                        if (st.banAsk == i) BanAsk(i, th, act, 20)
                        else if (s.startsWith(EmojiData.EMOJI_PACK)) EmojiPackSlot(s, i, 22, act, th.text)
                        else if (s.startsWith("\u0002")) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            // the photo keeps its own shape (a portrait one stands upright), inside a box as tall as the bar allows
                            st.shotThumb?.let { Box(contentAlignment = Alignment.Center) {
                                // a stack of pictures: the others of the stack stand fanned out to the left, each a different picture, so every one can be seen
                                val others = st.shotThumbs
                                if (st.shotCount > 1 && others.isNotEmpty()) Row(Modifier.padding(end = 2.dp), horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                                    others.asReversed().forEachIndexed { k, o ->
                                        Image(o, null, Modifier.height(34.dp).width(30.dp).rotate(if (k % 2 == 0) -8f else -4f).clip(RoundedCornerShape(5.dp)).border(1.5.dp, th.bg, RoundedCornerShape(5.dp)), contentScale = ContentScale.Crop)
                                    }
                                    Image(it, null, Modifier.height(38.dp).widthIn(max = 44.dp).clip(RoundedCornerShape(5.dp)).border(1.5.dp, th.bg, RoundedCornerShape(5.dp)), contentScale = ContentScale.Crop)
                                } else {
                                    if (st.shotCount > 1) Image(it, null, Modifier.height(36.dp).widthIn(max = 54.dp).rotate(-9f).offset((-6).dp, 0.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, th.bg, RoundedCornerShape(5.dp)), contentScale = ContentScale.Crop, alpha = .7f)
                                    Image(it, null, Modifier.height(38.dp).widthIn(max = 58.dp).clip(RoundedCornerShape(5.dp)).then(if (st.shotCount > 1) Modifier.border(1.dp, th.bg, RoundedCornerShape(5.dp)) else Modifier), contentScale = ContentScale.Fit)
                                }
                                // a video plays its first three seconds there, over and over, without sound
                                if (st.shotVideo && st.shotVideoPath.isNotEmpty()) SlotVideo(st.shotVideoPath, Modifier.height(38.dp).aspectRatio((it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(.4f, 2.4f)).clip(RoundedCornerShape(5.dp)))
                                if (st.shotCount > 1) Text("${st.shotCount}", color = th.onAccent, fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.BottomEnd).background(th.accent, CircleShape).padding(horizontal = 5.dp, vertical = 1.dp))
                                // a video: a small black disc with a white play mark in the middle, seen on a white picture too
                                if (st.shotVideo) Canvas(Modifier.size(16.dp)) {
                                    drawCircle(Color.Black.copy(alpha = .78f))
                                    val r = size.minDimension / 2f
                                    drawPath(androidx.compose.ui.graphics.Path().apply {
                                        moveTo(center.x - r * .32f, center.y - r * .45f); lineTo(center.x + r * .5f, center.y); lineTo(center.x - r * .32f, center.y + r * .45f); close()
                                    }, Color.White)
                                }
                            } }
                            // a file: a small black tile with the colour and glyph of its kind (the same as in Files); the letters of its kind when the kind has none
                            // several files copied at once (archives, documents): their tiles side by side, a little overlapped, with the count
                            if (st.shotThumb == null && !st.shotVideo && st.shotExts.size > 1) Box {
                                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp), verticalAlignment = Alignment.CenterVertically) {
                                    st.shotExts.take(4).forEach { ext ->
                                        val b = com.umutk.pulse.features.exBadgeOf(ext)
                                        val tn = b?.first ?: th.sub
                                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black).border(1.dp, tn.copy(alpha = .6f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                            if (b != null) Icon(b.second, null, tint = tn, modifier = Modifier.size(18.dp))
                                            else Text(ext.take(3), color = tn, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                                Text("${st.shotExts.size}", color = th.onAccent, fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.BottomEnd).offset(4.dp, 2.dp).background(th.accent, CircleShape).padding(horizontal = 5.dp, vertical = 1.dp))
                            }
                            else if (st.shotThumb == null && !st.shotVideo && st.shotFile.isNotEmpty()) {
                                val badge = com.umutk.pulse.features.exBadgeOf(st.shotFile)
                                val tint = badge?.first ?: th.sub
                                Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black).border(1.dp, tint.copy(alpha = .6f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                    if (badge != null) Icon(badge.second, null, tint = tint, modifier = Modifier.size(18.dp))
                                    else Text(st.shotFile.take(3), color = tint, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                                }
                                // its name beside the tile, as much of it as fits (like a row of Files)
                                // a picture has its preview already: the name is only for the other kinds of file
                                if (st.shotFileName.isNotEmpty() && st.shotFile.lowercase() !in setOf("png", "jpg", "jpeg", "webp", "gif", "heic", "heif", "bmp")) Text(st.shotFileName, color = th.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp).widthIn(max = 120.dp))
                            }
                            // a video with no picture of its own: the play mark alone, a little bigger
                            if (st.shotThumb == null && st.shotVideo) Canvas(Modifier.size(26.dp)) {
                                drawCircle(Color.Black.copy(alpha = .78f))
                                val r = size.minDimension / 2f
                                drawPath(androidx.compose.ui.graphics.Path().apply {
                                    moveTo(center.x - r * .32f, center.y - r * .45f); lineTo(center.x + r * .5f, center.y); lineTo(center.x - r * .32f, center.y + r * .45f); close()
                                }, Color.White)
                            }
                            // (no clipboard mark while the picture is not ready or just pasted: it flashed for a moment after every paste)
                        }
                        else if (s.startsWith("\u0003")) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            // a file named by what is being typed: its picture when it has one (a photo, a page, a cover), else a small tile of its kind (the colour and glyph of Files), and its name
                            val fname = s.drop(1)
                            val badge = com.umutk.pulse.features.exBadgeOf(fname.substringAfterLast('.', ""))
                            val tint = badge?.first ?: th.sub
                            val thumb = st.fileThumb
                            if (thumb != null) Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).border(1.dp, tint.copy(alpha = .55f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                Image(thumb, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black).border(1.dp, tint.copy(alpha = .6f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                                if (badge != null) Icon(badge.second, null, tint = tint, modifier = Modifier.size(17.dp))
                                else Text(fname.substringAfterLast('.', "").take(3).uppercase(), color = tint, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, maxLines = 1)
                            }
                            Text(fname, color = th.sub, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
                        }
                        else if (s.startsWith("\u0005")) CodeChip(s.drop(1), th)
                        else if (s.startsWith("\u0001")) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(kbIcon(th, "ContentPaste"), null, tint = th.sub, modifier = Modifier.size(16.dp))
                            Text(s.drop(1).replace('\n', ' ').take(14) + if (s.length > 15) "…" else "", color = th.sub, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            // with a hardware keyboard: the function key that picks this word is written small in front of it
                            if (st.hardware && s.isNotEmpty()) Text("F${i + 1}", color = th.sub.copy(alpha = .55f), fontSize = 10.sp, modifier = Modifier.padding(end = 4.dp))
                            // a long word goes on two smaller lines (whole, not cut)
                            // whole size while it fits its place; else smaller (to 13 sp) on one line; past that two lines
                            val room = if (barDp > 0f) barDp / shownN - 14f else 0f
                            if (mailOf(s)) {
                                val at = s.indexOf('@')
                                val longest = maxOf(at, s.length - at)
                                val mfs = if (room <= 0f) 14f else (room / (longest * .56f)).coerceIn(10f, 15f)
                                // never cut with "…": a line that does not fit makes the text smaller until it does
                                var mfit by remember(s, mfs) { mutableFloatStateOf(mfs) }
                                Text(s.substring(0, at) + "\n" + s.substring(at), color = if (i == 1) th.text else th.sub, fontSize = mfit.sp, lineHeight = (mfit + 2f).sp, maxLines = 2, softWrap = false, textAlign = TextAlign.Center,
                                    onTextLayout = { if (it.hasVisualOverflow && mfit > 8f) mfit -= 1f })
                                return@Row
                            }
                            val need = s.length * .56f
                            val fs = if (room <= 0f || need * 20f <= room) 20f else (room / need).coerceIn(13f, 20f)
                            val twoLines = room > 0f && need * fs > room
                            // not cut with "…" either: while it does not fit (the bar's width may be unknown, sideways), the word gets smaller
                            var fit by remember(s, fs) { mutableFloatStateOf(fs) }
                            Text(s, color = if (i == 1) th.text else th.sub, fontSize = fit.sp, lineHeight = (fit + 3f).sp, fontWeight = if (i == 1) FontWeight.Medium else FontWeight.Normal, maxLines = if (twoLines) 2 else 1, textAlign = TextAlign.Center,
                                onTextLayout = { if (it.hasVisualOverflow && fit > 10f) fit -= 1f })
                        }
                        // a typed word that looks like a kept slip (the setting "Mark a possible slip", off by default): a small grey, half see-through dot in the corner of the slot,
                        // so a long word cannot push it out of the slot
                        if (KeyboardPrefs.slipMark && s.length in 5..26 && s[0] == '"') {
                            val sus = remember(s, st.lang) { KeyboardDictionary.suspect(st.lang, s) }
                            if (sus) Box(Modifier.align(Alignment.TopEnd).padding(top = 7.dp, end = 9.dp).size(5.dp).background(Color.Gray.copy(alpha = .55f), CircleShape))
                        }
                    }
                }
                st.more.take(extraN).forEach { w ->
                    Box(Modifier.weight(1f).fillMaxSize().clickable { act.pickMore(w) }, contentAlignment = Alignment.Center) {
                        Text(w, color = th.sub, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** The right place of the bar holding two or three emojis side by side: each is its own tap, a hold opens the emoji page for the word. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun EmojiPackSlot(s: String, i: Int, size: Int, act: KbActions, color: Color = Color.Unspecified) {
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        EmojiData.unpack(s).forEach { e ->
            Box(Modifier.weight(1f).fillMaxHeight().combinedClickable(onClick = { act.slotPick(i, e) }, onLongClick = { act.longFeedback(); act.slotLong(i) }), contentAlignment = Alignment.Center) {
                // a one-colour symbol (♡ ★ ✦) takes the keyboard's text colour: with no colour it was drawn black on the black bar
                Text(e, fontSize = size.sp, maxLines = 1, color = color)
            }
        }
    }
}

internal val emojiTabIconsPublic get() = emojiTabIcons
private val emojiTabIcons get() = listOf(Icons.Rounded.AccessTime, Icons.Rounded.EmojiEmotions, Icons.Rounded.Person, Icons.Rounded.Pets, Icons.Rounded.Restaurant, Icons.Rounded.DirectionsCar,
    Icons.Rounded.SportsSoccer, Icons.Rounded.Lightbulb, Icons.Rounded.Tag, Icons.Rounded.Flag)

/** The order of the emoji page's tabs (ids: 0 recent, 1..9 the Unicode groups, 10 kaomoji, 11 symbols and presets); the pages follow it. */
private val EMOJI_ORDER = listOf(0, 1, 11, 2, 3, 10, 4, 5, 6, 7, 8, 9, 12)

@Composable
private fun IosEmojiCategories(th: KbTheme, st: KbState) {
    Row(Modifier.fillMaxWidth().height(38.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        EMOJI_ORDER.forEach { tab ->
            val selected = st.emojiTab == tab
            Box(
                Modifier.width(38.dp).fillMaxHeight().clickable {
                    st.emojiTab = tab
                    st.emojiQuery = null
                    st.gifSearch = false
                },
                contentAlignment = Alignment.Center,
            ) {
                when (tab) {
                    10 -> Text("(ツ)", color = if (selected) th.accent else th.sub, fontSize = 11.sp)
                    11 -> Text("✦", color = if (selected) th.accent else th.sub, fontSize = 18.sp)
                    12 -> Text("GIF", color = if (selected) th.accent else th.sub, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    else -> Icon(emojiTabIcons[tab], null, tint = if (selected) th.accent else th.sub, modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

/** The bar above the emoji page: a back button, then the categories (recent, faces, people, animals, food, travel, sport, objects, symbols, flags, kaomoji, signs). */
@Composable
private fun EmojiTopBar(th: KbTheme, st: KbState, act: KbActions) {
  fun selectTab(tab: Int) {
      st.emojiTab = tab
      st.emojiQuery = null
      st.gifSearch = false
  }
  fun back() {
      if (st.emojiQuery != null) {
          st.emojiQuery = null
          st.gifSearch = false
      } else act.page(0)
  }
  if (th.ios) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        BarIcon(th, kbIcon(th, "ArrowBack")) { back() }
        Text(tr("Emoji", "Emoji"), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Spacer(Modifier.width(44.dp))
    }
    return
  }
  // the Samsung look: a row of round tabs (back to the keys, emoji, symbols and art, kaomoji, settings) and the menu at the end; the categories sit under it, in the panel
  if (th.samsung) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        @Composable fun circle(on: Boolean, click: () -> Unit, content: @Composable () -> Unit) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (on) th.accent.copy(alpha = .32f) else lerp(th.menu, th.text, .12f)).clickable { click() }, contentAlignment = Alignment.Center) { content() }
        }
        Box(Modifier.size(42.dp).clickable { back() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Keyboard, null, tint = th.text, modifier = Modifier.size(26.dp)) }
        circle(st.emojiTab != 10 && st.emojiTab != 11, { selectTab(1) }) { Icon(Icons.Rounded.EmojiEmotions, null, tint = th.text, modifier = Modifier.size(26.dp)) }
        circle(st.emojiTab == 11, { selectTab(11) }) { Icon(Icons.Rounded.EmojiSymbols, null, tint = th.text, modifier = Modifier.size(24.dp)) }
        circle(st.emojiTab == 10, { selectTab(10) }) { Text(":-)", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        circle(st.emojiTab == 12, { selectTab(12) }) { Text("GIF", color = th.text, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        circle(false, { act.menu("settings") }) { Icon(Icons.Rounded.Settings, null, tint = th.text, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(42.dp).clickable { act.menu("menu") }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = th.sub, modifier = Modifier.size(28.dp)) }
    }
    return
  }
  Column(Modifier.fillMaxWidth()) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        // (the Samsung look: "ABC" leads back to the letters, and the delete key sits at the other end of the categories)
        if (th.samsung) Box(Modifier.padding(horizontal = 6.dp).height(34.dp).clip(RoundedCornerShape(9.dp)).background(th.special).clickable { act.page(0) }.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { Text("ABC", color = th.text, fontSize = 14.sp) }
        else BarIcon(th, kbIcon(th, "ArrowBack")) { back() }
        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            // recent, faces, then the symbols and presets beside the smiley, people, animals, the kaomoji between animals and food, the rest
            EMOJI_ORDER.forEach { i ->
                val selected = i == st.emojiTab
                val selectedColor = if (th.ios) th.accent else th.text
                if (i == 10) Box(Modifier.width(48.dp).fillMaxHeight().clickable { selectTab(10) }, contentAlignment = Alignment.Center) { Text("(ツ)", color = if (selected) selectedColor else th.sub, fontSize = 15.sp) }
                else if (i == 12) Box(Modifier.width(48.dp).fillMaxHeight().clickable { selectTab(12) }, contentAlignment = Alignment.Center) {
                    Text("GIF", color = if (selected) selectedColor else th.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (selected && !th.ios) Box(Modifier.align(Alignment.BottomCenter).width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(th.text))
                }
                else if (i == 11) Box(Modifier.width(44.dp).fillMaxHeight().clickable { selectTab(11) }, contentAlignment = Alignment.Center) { Text("✦", color = if (selected) selectedColor else th.sub, fontSize = 20.sp) }
                else Box(Modifier.width(44.dp).fillMaxHeight().clickable { selectTab(i) }, contentAlignment = Alignment.Center) {
                    Icon(emojiTabIcons[i], null, tint = if (selected) selectedColor else th.sub, modifier = Modifier.size(24.dp))
                    if (selected && !th.ios) Box(Modifier.align(Alignment.BottomCenter).width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(th.text))
                }
            }
        }
        if (th.samsung) Box(Modifier.size(44.dp).clickable { act.backspace() }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Backspace"), null, tint = th.text, modifier = Modifier.size(24.dp)) }
    }
  }
}

/** The translation bar: the two languages at the ends with the swap button between them, and the translation of what is typed below; a tap puts it in. */
@Composable
private fun TransBar(th: KbTheme, st: KbState, act: KbActions) {
    fun name(c: String) = java.util.Locale(c).getDisplayLanguage(java.util.Locale.getDefault()).replaceFirstChar { it.uppercase() }.ifEmpty { c.uppercase() }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            BarIcon(th, kbIcon(th, "Close")) { act.transOp("close") }
            Box(Modifier.weight(1f).fillMaxHeight().clickable { act.transOp("from") }.padding(start = 6.dp), contentAlignment = Alignment.CenterStart) { Text(name(st.transFrom), color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
            Box(Modifier.size(40.dp).clickable { act.transOp("swap") }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.SwapHoriz, null, tint = th.accent, modifier = Modifier.size(24.dp)) }
            Box(Modifier.weight(1f).fillMaxHeight().clickable { act.transOp("to") }.padding(end = 12.dp), contentAlignment = Alignment.CenterEnd) { Text(name(st.transTo), color = th.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
        }
        // one row, two halves: what is typed at the left (the keys write here), its translation at the right (a tap puts it in the text box)
        Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).fillMaxHeight().padding(end = 6.dp), contentAlignment = Alignment.CenterStart) {
                Text(if (st.transIn.isEmpty()) tr("Type here…", "Buraya yaz…") else st.transIn + "▏", color = if (st.transIn.isEmpty()) th.sub else th.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.width(1.dp).fillMaxHeight(.6f).background(th.sub.copy(alpha = .4f)))
            Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = st.transOut.isNotBlank()) { act.transOp("apply") }.padding(start = 8.dp), contentAlignment = Alignment.CenterStart) {
                Text(if (st.transOut.isNotBlank()) st.transOut else if (st.transBusy) "…" else tr("Translation", "Çeviri"), color = if (st.transOut.isNotBlank()) th.accent else th.sub, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A round bar button with a Fluent icon (the Fluent path of [key] drawn in the bar's colours). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun FluentBarIcon(th: KbTheme, key: String, on: Boolean = false, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val paths = remember(key) { (com.umutk.pulse.FluentPaths.map[key] ?: emptyList()).map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
    val tint = if (on) th.accent else th.text
    Box(Modifier.size(minOf(44.dp, kbBarHeight())).combinedClickable(onClick = onClick, onLongClick = onLongClick), contentAlignment = Alignment.Center) {
        // (the Samsung look: a filled round button, no ring)
        Box((if (th.samsung) Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) th.accent.copy(alpha = .28f) else lerp(th.menu, th.text, .1f)) else if (th.ios) Modifier.size(30.dp) else Modifier.size(30.dp).border(1.5.dp, if (on) th.accent else th.sub, RoundedCornerShape(15.dp))), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                scale(size.width / 24f, pivot = Offset.Zero) { paths.forEach { drawPath(it, tint) } }
            }
        }
    }
}

@Composable
private fun LoginAskBar(th: KbTheme, ask: LoginSaver.Pending) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().height(kbBarHeight()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        com.umutk.pulse.extras.ucuzbul.PkIcon(com.umutk.pulse.R.drawable.vault_ic_key, th.accent, 20.dp)
        Text(listOf(if (ask.update) tr("Update password", "Şifreyi güncelle") else tr("Save password", "Şifreyi kaydet"), ask.label, ask.user).filter { it.isNotBlank() }.joinToString(" · "), Modifier.weight(1f), color = th.text, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Box(Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(th.accent).clickable { LoginSaver.resolve(ctx, true) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(if (ask.update) tr("Update", "Güncelle") else tr("Save", "Kaydet"), color = th.onAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(17.dp)).clickable { LoginSaver.resolve(ctx, false) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, null, tint = th.sub, modifier = Modifier.size(20.dp)) }
    }
}

/** The bar after Ctrl+A: what can be done with the selection, as icons (copy first, filled), no words and no cross. */
@Composable
private fun CopyAskBar(th: KbTheme, st: KbState, act: KbActions) {
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(12_000); st.copyAsk = false }
    @Composable fun item(icon: ImageVector, main: Boolean = false, run: () -> Unit) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(19.dp)).then(if (main) Modifier.background(th.accent) else Modifier).clickable { st.copyAsk = false; run() },
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (main) th.onAccent else th.text, modifier = Modifier.size(19.dp)) }
    }
    Row(Modifier.fillMaxWidth().height(kbBarHeight()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        item(kbIcon(th, "ContentCopy"), main = true) { act.edit("copy") }
        item(kbIcon(th, "ContentCut")) { act.edit("cut") }
        item(kbIcon(th, "ContentPaste")) { act.edit("paste") }
        item(kbIcon(th, "Delete")) { act.edit("deleteSel") }
        item(toolIcon(th, "translate")) { act.menu("translate") }
        item(kbIcon(th, "Search")) { act.menu("websearch") }
        item(toolIcon(th, "cursorRight")) { act.edit("deselect") }
    }
}

@Composable
private fun BarIcon(th: KbTheme, icon: ImageVector, on: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(minOf(44.dp, kbBarHeight())).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        // (the Samsung look: a filled round button, no ring)
        Box((if (th.samsung) Modifier.size(32.dp).clip(RoundedCornerShape(16.dp)).background(if (on) th.accent.copy(alpha = .28f) else lerp(th.menu, th.text, .1f)) else if (th.ios) Modifier.size(30.dp) else Modifier.size(30.dp).border(1.5.dp, if (on) th.accent else th.sub, RoundedCornerShape(15.dp))), contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (on) th.accent else th.text, modifier = Modifier.size(if (th.samsung) 16.dp else 20.dp)) }
    }
}

internal fun toolIcon(th: KbTheme, id: String): ImageVector = when (id) {
    "clip", "paste" -> kbIcon(th, "ContentPaste"); "auth" -> Icons.Rounded.Lock; "vault" -> Icons.Rounded.Key; "dict" -> Icons.Rounded.MenuBook; "gif" -> Icons.Rounded.Gif; "stickers" -> Icons.Rounded.StickyNote2; "notes" -> Icons.Rounded.Edit; "bookmarks" -> Icons.Rounded.BookmarkBorder; "grammar" -> Icons.Rounded.Spellcheck; "scan" -> Icons.Rounded.DocumentScanner; "calc" -> Icons.Rounded.Calculate; "convert" -> Icons.Rounded.SwapHoriz; "media" -> Icons.Rounded.PlayArrow; "mediaNext" -> Icons.Rounded.SkipNext; "gamepad" -> Icons.Rounded.SportsEsports; "emoji" -> kbIcon(th, "EmojiEmotions"); "selectAll" -> kbIcon(th, "SelectAll"); "copy" -> kbIcon(th, "ContentCopy")
    "cut" -> kbIcon(th, "ContentCut"); "undo" -> kbIcon(th, "Undo"); "redo" -> kbIcon(th, "Redo"); "menu" -> kbIcon(th, "MoreHoriz"); "resize" -> kbIcon(th, "AspectRatio")
    "shade" -> kbIcon(th, "Moon"); "incognito" -> kbIcon(th, "VisibilityOff"); "arrows" -> kbIcon(th, "OpenWith"); "proRow" -> kbIcon(th, "Dashboard"); "keyset" -> kbIcon(th, "Keyboard"); "numbers" -> kbIcon(th, "Pin")
    "layout" -> kbIcon(th, "Dashboard")
    "theme" -> kbIcon(th, "Palette"); "settings" -> kbIcon(th, "Settings"); "lang", "languages" -> kbIcon(th, "Language"); "onehand" -> kbIcon(th, "TouchApp"); "float" -> kbIcon(th, "OpenWith"); "keyPreview" -> kbIcon(th, "Search"); "toys" -> kbIcon(th, "Dashboard"); "findFile" -> kbIcon(th, "Search"); "cursorLeft" -> kbIcon(th, "ArrowBack"); "cursorRight" -> kbIcon(th, "ArrowForward")
    "autocorrect" -> kbIcon(th, "Spellcheck"); "glide" -> kbIcon(th, "Gesture"); "aifix", "aiWrite" -> androidx.compose.material.icons.Icons.Rounded.AutoAwesome; "tidy" -> kbIcon(th, "Spellcheck")
    "passgen" -> Icons.Rounded.Key; "case" -> Icons.Rounded.Spellcheck; "lineStart" -> Icons.Rounded.ChevronLeft; "lineEnd" -> Icons.Rounded.ChevronRight; "apps" -> Icons.Rounded.Apps; "emojimix" -> kbIcon(th, "EmojiEmotions"); "torch" -> Icons.Rounded.FlashlightOn; "websearch" -> Icons.Rounded.Search; "alarm" -> Icons.Rounded.Alarm; "voice" -> Icons.Rounded.Mic; "translate" -> Icons.Rounded.Translate; "email" -> Icons.Rounded.AlternateEmail; else -> kbIcon(th, "Keyboard")
}

/** What a long press on this kind of key does, from Settings > Keyboard. */
private fun holdOf(k: KeyKind): String = when (k) {
    KeyKind.COMMA -> KeyboardPrefs.commaHold
    KeyKind.PERIOD -> KeyboardPrefs.periodHold
    // the emoji key: holding it opens the GIFs (when no other action is chosen for it), and a small GIF mark sits on it
    KeyKind.EMOJI -> KeyboardPrefs.bottomHold.let { if (it == "none") "gif" else it }
    KeyKind.MENU, KeyKind.LANG -> KeyboardPrefs.bottomHold
    else -> "none"
}

/** The icon of what the letter [ch] does with the Ctrl or Win that waits (copy, paste, lock ...); null for the others (Alt gives a character, written). */
private fun chordIcon(st: KbState, ch: Char): ImageVector? {
    val c = ch.lowercaseChar()
    if (st.win > 0 && st.ctrl == 0) return when (c) { 'd' -> Icons.Rounded.Home; 'l' -> Icons.Rounded.Lock; 'a' -> Icons.Rounded.Tune; 'n' -> Icons.Rounded.Notifications; else -> null }
    if (st.terminal && st.plain && st.ctrl > 0 && st.alt == 0 && st.win == 0) return null
    if (st.ctrl > 0 && st.alt == 0 && st.win == 0) return when (c) {
        'a' -> Icons.Rounded.SelectAll; 'c' -> Icons.Rounded.ContentCopy; 'x' -> Icons.Rounded.ContentCut; 'v' -> Icons.Rounded.ContentPaste; 'y' -> Icons.Rounded.Redo; 'z' -> Icons.Rounded.Undo; else -> null
    }
    return null
}

/** What the letter [ch] does with the Ctrl, Alt or Win that waits: a short name, or the character Alt gives (null: nothing special). */
private fun chordHint(st: KbState, ch: Char): String? {
    val c = ch.lowercaseChar()
    if (st.win > 0 && st.ctrl == 0) when (c) { 'd' -> return tr("Home", "Ana ekran"); 'l' -> return tr("Lock", "Kilit"); 'a' -> return tr("Quick", "Hızlı"); 'n' -> return tr("Notif.", "Bildirim") }
    if (st.terminal && st.plain && st.ctrl > 0 && st.alt == 0 && st.win == 0) when (c) {
        'a' -> return tr("Home", "Başa"); 'c' -> return tr("Stop", "Durdur"); 'd' -> return "EOF"; 'e' -> return tr("End", "Sona")
        'k' -> return tr("Clear", "Sil"); 'l' -> return tr("Clear", "Temizle"); 'n' -> return tr("Next", "Sonraki")
        'p' -> return tr("Prev.", "Önceki"); 'r' -> return tr("Hist", "Geçmiş"); 'u' -> return tr("Clear", "Sil")
        'w' -> return tr("Word", "Kelime"); 'z' -> return tr("Pause", "Durdur")
    }
    if (st.ctrl > 0 && st.alt == 0 && st.win == 0) when (c) {
        'a' -> return tr("All", "Hepsi"); 'c' -> return tr("Copy", "Kopya"); 'x' -> return tr("Cut", "Kes"); 'v' -> return tr("Paste", "Yapıştır"); 'y' -> return tr("Redo", "İleri"); 'z' -> return tr("Undo", "Geri al")
    }
    if (st.alt > 0 && st.ctrl == 0 && st.win == 0) {
        // the character the key gives with Alt (Alt+S: ß)
        val code = android.view.KeyCharacterMap.load(android.view.KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(charArrayOf(c))?.firstOrNull()?.keyCode ?: return null
        val u = android.view.KeyCharacterMap.load(android.view.KeyCharacterMap.VIRTUAL_KEYBOARD).get(code, android.view.KeyEvent.META_ALT_ON)
        if (u > 32 && u.toChar() != c) return u.toChar().toString()
    }
    return null
}

/** The name of what holding [key] does, for its bubble (null: nothing, or its own pop-up characters). */
private fun holdName(key: KbKey, st: KbState): String? = holdIdOf(key, st)?.let { cornerName(it) }

/** The action a hold of [key] runs (the comma's voice, the pad's clipboard ...), or null when its hold opens characters or nothing. */
private fun holdIdOf(key: KbKey, st: KbState): String? {
    return when (key.kind) {
        KeyKind.COMMA, KeyKind.PERIOD, KeyKind.MENU, KeyKind.EMOJI, KeyKind.LANG -> holdOf(key.kind).takeIf { it != "none" }
        // the number pad's 1, 2 and 3 held: the clipboard, the authenticator (quick auth) and the passwords (on by default, Settings > Keyboard > Number pad)
        KeyKind.CHAR -> if (KeyboardPrefs.numPadTools && (st.numpad || st.forceLayout == "numpad") && key.label in listOf("1", "2", "3")) when (key.label) { "1" -> "clip"; "2" -> "auth"; else -> "vault" } else null
        else -> null
    }
}

/** A key of the key bar or a menu tile by its name (Esc, Tab, Copy, Clipboard ...). */
private fun cornerName(id: String): String =
    ExtraKeys.byId(id)?.label ?: (ExtraKeys.menu + ExtraKeys.toolbar).firstOrNull { it.first == id }?.second ?: when (id) { "voice" -> tr("Voice", "Ses"); else -> id }

private fun runHold(a: KbActions, id: String) = when (id) { "emoji" -> a.emojiPanel(); "voice" -> a.voice(); "lang" -> a.lang(); else -> a.menu(id) }

/** The small icon at the top of a key whose long press runs an action. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.HoldHint(th: KbTheme, kind: KeyKind, listening: Boolean = false) {
    val h = holdOf(kind)
    // the speech icon turns to the accent while it listens
    if (h != "none") Icon(toolIcon(th, h), null, tint = if (listening) th.accent else th.text.copy(alpha = .7f), modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.dp).size(15.dp))
}

private fun toolOn(id: String, st: KbState) = when (id) { "shade" -> KeyboardPrefs.shade != 0; "incognito" -> st.incognito; "autocorrect" -> KeyboardPrefs.autocorrect; "onehand" -> KeyboardPrefs.oneHand != "off"; "float" -> KeyboardPrefs.floatNow; "keyPreview" -> KeyboardPrefs.keyPopups; "glide" -> KeyboardPrefs.glide; "aiWrite" -> st.panel == "aiWrite"; "arrows" -> KeyboardPrefs.arrows; "keyset" -> st.panel == "keyset"; "proRow" -> (if (KeyboardPrefs.theme == "samsung") KeyboardPrefs.samProRow else KeyboardPrefs.proRowAt(st.land)); "numbers" -> KeyboardPrefs.numberRowAt(st.land); "layout" -> st.panel == "layout" || st.forceLayout != null; else -> false }

/** The keyboard is drawn for a screen turned sideways (its own height and rows, see KeyboardPrefs.heightAt). */
@Composable
private fun kbLand(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

// ---- the keys --------------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun KeysPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val up = st.shift > 0
    val land = kbLand()
    // (the Samsung look has its number row when held upright)
    // the floating keyboard follows its own switch (off: the digits come by holding a letter), the others the number row setting
    val numRow = if (KeyboardPrefs.floatNow) KeyboardPrefs.floatNumberRow else (KeyboardPrefs.numberRowAt(land) || (th.samsung && !land))
    val digits = !numRow && KeyboardPrefs.longPressSymbols
    val langs = KeyboardPrefs.langList()
    val lang = KeyboardLayouts.lang(if (st.lang in langs) st.lang else langs.first())
    val rows = run { KeyboardPrefs.layoutRev; KeyboardLayouts.letterRows(lang.code, up, digits, KeyboardPrefs.keyHoldShortcuts, digitFirst = land) }
    val n1 = rows[0].size.toFloat()
    // the direction keyboard: nine swipe keys (letters page only; the symbol pages stay the ordinary ones)
    if (KeyboardPrefs.dirLayout && st.page == 0) { ThumbPanel(th, st, act, keyH); return }
    // the user's own Esc / Ctrl row (top or bottom) always stays where it is set: the terminal rows never take its place;
    // they come only in a real terminal app and only when that row is off
    val extraRow = (if (th.samsung) KeyboardPrefs.samProRow else KeyboardPrefs.proRowAt(land)) && (!KeyboardPrefs.ringPad || KeyboardPrefs.ringExtra)
    val terminalKeys = st.terminal && st.plain && st.termKeys && !extraRow
    if (extraRow && !KeyboardPrefs.proBottom) ExtraRow(th, st, act, keyH)
    if (KeyboardPrefs.editRow && KeyboardPrefs.editAt == "top") EditRow(th, st, act, keyH)
    if (terminalKeys) {
        TerminalKeyRow(th, st, act, keyH, listOf("esc", "tab", "ctrl", "alt", "shiftm", "fn"))
        if (st.fnOpen) {
            listOf((1..6), (7..12)).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { n -> ExtraKeys.byId("f$n")?.let { d ->
                        ExtraCell(th, 0.dp, keyH * .8f, d, 0, Modifier.weight(1f)) { act.extraKey(d.id) }
                    } }
                }
            }
        }
        TerminalKeyRow(th, st, act, keyH, listOf("selectAll", "copy", "paste", "left", "down", "up", "right"))
    } else if (KeyboardPrefs.arrows) {
        // the key bar: Fn (its twelve keys open from it), Shift, the arrows, Home / End, Page up / down, Esc, Tab and the editing keys
        if (st.fnOpen) {
            listOf((1..6), (7..12)).forEach { r ->
                Row(Modifier.fillMaxWidth()) { r.forEach { n -> ExtraKeys.byId("f$n")?.let { d -> ExtraCell(th, 0.dp, keyH * .8f, d, 0, Modifier.weight(1f)) { act.extraKey(d.id); st.fnOpen = false } } } }
            }
        } else BoxWithConstraints(Modifier.fillMaxWidth()) {
            // the arrows are left out: the bottom extra row already has them by default, and the same four icons twice just crowded the bar
            val ids = listOf("fn", "shiftm", "home", "end", "pgup", "pgdn", "esc", "tab", "selectAll", "copy", "paste")
            val defs = ids.mapNotNull { ExtraKeys.byId(it) }
            // every key in sight where they still fit a finger; else the bar scrolls
            val w = if (defs.size * 26 <= maxWidth.value) maxWidth / defs.size else maxWidth / 10
            if (LocalOverlayKb.current) {
                Row(Modifier.fillMaxWidth()) {
                    defs.forEach { d ->
                        val level = if (d.id == "shiftm") st.shiftMod else 0
                        ExtraCell(th, 0.dp, keyH * .8f, d, level, Modifier.weight(1f), holdOf(d, act)) { act.extraKey(d.id) }
                    }
                }
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    defs.forEach { d ->
                        val level = if (d.id == "shiftm") st.shiftMod else 0
                        ExtraCell(th, w, keyH * .8f, d, level, hold = holdOf(d, act)) { act.extraKey(d.id) }
                    }
                }
            }
        }
    }
    if (st.page == 0 && KeyboardPrefs.ringPad) {
        // the ring keypad: each digit's letters around it, a swipe towards one types it
        RingPad.rows(lang.code).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { (dg, ls) -> RingKey(th, st, act, dg, ls, keyH) } } }
        // the space sits beside 0 in the pad's last row (thin), so the bottom row stays low and short
        Row(Modifier.fillMaxWidth()) {
            Key(th, st, act, KbKey("", KeyKind.SHIFT, n1 / 4f), keyH)
            RingKey(th, st, act, "0", RingPad.ZERO, keyH, n1 / 4f)
            Key(th, st, act, KbKey("", KeyKind.SPACE, n1 / 4f), keyH)
            Key(th, st, act, KbKey("", KeyKind.DELETE, n1 / 4f), keyH)
        }
    } else if (st.page == 0 && KeyboardPrefs.multiTap) {
        // the phone keypad: three keys a row, the same key again gives the next letter on it
        MultiTap.rows(lang.code).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { chars -> Key(th, st, act, KbKey(chars, KeyKind.MULTI, n1 / 3f), keyH) } } }
        Row(Modifier.fillMaxWidth()) {
            Key(th, st, act, KbKey("", KeyKind.SHIFT, n1 / 3f), keyH)
            Key(th, st, act, KbKey("0", KeyKind.CHAR, n1 / 3f), keyH)
            Key(th, st, act, KbKey("", KeyKind.DELETE, n1 / 3f), keyH)
        }
    } else if (st.page == 0) {
        if (numRow) Row(Modifier.fillMaxWidth()) {
            "1234567890".forEach { d -> Key(th, st, act, KbKey(d.toString(), KeyKind.CHAR, n1 / 10f, KeyboardLayouts.symbolAlts[d].orEmpty()), keyH, small = true) }
        }
        // split keys (for a tablet): a gap in the middle of each row, so both thumbs reach their half
        // the keys are split only when the "Split keys" setting is on, tablet or phone: so the screen matches the setting (joined by default)
        val gapW = if (KeyboardPrefs.split) KeyboardPrefs.splitGap / 10f else 0f
        Row(Modifier.fillMaxWidth()) { rows[0].forEachIndexed { i, k -> if (gapW > 0 && i == rows[0].size / 2) Spacer(gapW); Key(th, st, act, k, keyH) } }
        // a phone turned sideways: Ctrl and Alt stand in the free places of the home row, left of the first key and right of the last, as on a laptop
        // (Ctrl+A, Ctrl+C … without the extra row; the last letter row keeps its own place); a tablet has its extra row already
        val cfgM = androidx.compose.ui.platform.LocalConfiguration.current
        val mods = KeyboardPrefs.landMods && cfgM.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfgM.screenWidthDp < 900 && cfgM.smallestScreenWidthDp < 600 && !(KeyboardPrefs.landProRow)
        Row(Modifier.fillMaxWidth()) {
            val sp = (n1 - rows[1].size) / 2f
            if (mods) ModKey(th, "Ctrl", st.ctrl, keyH, maxOf(sp, .75f)) { act.extraKey("ctrl") } else if (sp > 0) Spacer(sp)
            rows[1].forEachIndexed { i, k -> if (gapW > 0 && i == rows[1].size / 2) Spacer(gapW); Key(th, st, act, k, keyH) }
            if (mods) ModKey(th, "Alt", st.alt, keyH, maxOf(sp, .75f)) { act.extraKey("alt") } else if (sp > 0) Spacer(sp)
        }
        Row(Modifier.fillMaxWidth()) {
            val side = ((n1 - rows[2].size) / 2f).coerceIn(1f, 2f)
            val rest = n1 - rows[2].size - 2 * side
            Key(th, st, act, KbKey("", KeyKind.SHIFT, side), keyH)
            if (rest > 0) Spacer(rest / 2f)
            rows[2].forEachIndexed { i, k -> if (gapW > 0 && i == rows[2].size / 2) Spacer(gapW); Key(th, st, act, k, keyH) }
            if (rest > 0) Spacer(rest / 2f)
            Key(th, st, act, KbKey("", KeyKind.DELETE, side), keyH)
        }
    } else {
        val src = when (st.page) { 1 -> KeyboardLayouts.symbols1; 2 -> KeyboardLayouts.symbols2; else -> KeyboardLayouts.symbols3 }
        src.forEachIndexed { r, line ->
            Row(Modifier.fillMaxWidth()) {
                val side = if (st.page == 1) 1f else 1.5f
                if (r == 2) Key(th, st, act, KbKey(when (st.page) { 1 -> "{&="; 2 -> "2/3"; else -> "3/3" }, KeyKind.SYMBOLS2, side), keyH)
                val w = if (r == 2) (n1 - 2 * side) / line.length else n1 / line.length
                line.forEach { ch -> Key(th, st, act, KbKey(ch.toString(), KeyKind.CHAR, w, KeyboardLayouts.symbolAlts[ch].orEmpty()), keyH) }
                if (r == 2) Key(th, st, act, KbKey("", KeyKind.DELETE, side), keyH)
            }
        }
    }
    // the optional compact bottom row: lower keys and a Shift key at the left
    val low = KeyboardPrefs.bottomShift
    // sideways the space row is a tenth lower
    val ring = st.page == 0 && KeyboardPrefs.ringPad
    val bh = (if (low) keyH * .8f else keyH) * (if (land && androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp < 600) .9f else 1f) * (if (ring) .72f else 1f)
    Box {
    if (th.samsung) Row(Modifier.fillMaxWidth()) {
        // the Samsung bottom row: !#1, comma, the space bar with the language's name, period, the action key (the emoji live in the toolbar)
        // (the widths measured on the real keyboard, in letter keys: 1.5, 1, 5, 1, 1.5)
        Key(th, st, act, KbKey(if (st.page == 0) "!#1" else "ABC", KeyKind.MODE, 1.5f), bh)
        Key(th, st, act, KbKey(",", KeyKind.COMMA, 1f, listOf("😀") + KeyboardLayouts.popupComma), bh)
        Key(th, st, act, KbKey(lang.name, KeyKind.SPACE, 5f), bh)
        Key(th, st, act, KbKey(".", KeyKind.PERIOD, 1f, KeyboardLayouts.popupPeriod), bh)
        Key(th, st, act, KbKey("", KeyKind.ENTER, 1.5f), bh)
    } else if (th.ios) Column(Modifier.fillMaxWidth()) {
        // iOS: 123, the space bar, return; under the keys the emoji face (and the globe with more languages) at the left, the microphone at the right
        Row(Modifier.fillMaxWidth()) {
            Key(th, st, act, KbKey(if (st.page == 0) "123" else "ABC", KeyKind.MODE, n1 * .21f), bh)
            Key(th, st, act, KbKey("", KeyKind.SPACE, n1 * .57f), bh)
            Key(th, st, act, KbKey("", KeyKind.ENTER, n1 * .22f), bh)
        }
        Row(Modifier.fillMaxWidth().height(keyH * .78f).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { act.emojiPanel() }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "EmojiEmotions"), null, tint = th.text, modifier = Modifier.size(28.dp)) }
            if (langs.size > 1) Box(Modifier.size(40.dp).clip(CircleShape).clickable { act.lang() }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Language"), null, tint = th.text, modifier = Modifier.size(26.dp)) }
            Box(Modifier.weight(1f))
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { act.menu("voice") }, contentAlignment = Alignment.Center) { Icon(toolIcon(th, "voice"), null, tint = th.text, modifier = Modifier.size(26.dp)) }
        }
    } else Row(Modifier.fillMaxWidth()) {
        if (low && st.page == 0) Key(th, st, act, KbKey("", KeyKind.SHIFT, 1f), bh)
        Key(th, st, act, KbKey(if (st.page == 0) "?123" else "abc", KeyKind.MODE, (if (low) 1.0f else 1.2f) * (1f - KeyboardPrefs.modeShrink / 100f)), bh)
        // the key beside ?123: the three-dot menu, the emoji panel, or nothing (the emoji stay under a long press on the comma)
        if (KeyboardPrefs.bottomKey != "none" && st.page == 0) Key(th, st, act, KbKey("", if (KeyboardPrefs.bottomKey == "emoji") KeyKind.EMOJI else KeyKind.MENU, 1f), bh)
        Key(th, st, act, KbKey(",", KeyKind.COMMA, 1f - KeyboardPrefs.commaShrink / 100f, if (KeyboardPrefs.bottomKey == "emoji") KeyboardLayouts.popupComma else listOf("😀") + KeyboardLayouts.popupComma), bh)
        Key(th, st, act, KbKey(if (KeyboardPrefs.spaceLabel && !ring) lang.name else "", KeyKind.SPACE, if (ring) 2.2f else if (low) 4.25f else 4.3f), bh)
        Key(th, st, act, KbKey(".", KeyKind.PERIOD, 1f, KeyboardLayouts.popupPeriod), bh)
        Key(th, st, act, KbKey("", KeyKind.ENTER, 1.5f), bh)
    }
    if (KeyboardPrefs.bottomBright < 100) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = (100 - KeyboardPrefs.bottomBright) / 100f)))
    }
    if (KeyboardPrefs.editRow && KeyboardPrefs.editAt != "top") Box { EditRow(th, st, act, keyH); if (KeyboardPrefs.bottomBright < 100) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = (100 - KeyboardPrefs.bottomBright) / 100f))) }
    if (extraRow && KeyboardPrefs.proBottom) Box { ExtraRow(th, st, act, keyH); if (KeyboardPrefs.bottomBright < 100) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = (100 - KeyboardPrefs.bottomBright) / 100f))) }
}

@Composable
private fun RowScope.Spacer(w: Float) { Box(Modifier.weight(w)) }

/** A modifier key in the letter rows (Ctrl, Alt): one tap holds it for the next key, two lock it; lit while on. */
@Composable
private fun RowScope.ModKey(th: KbTheme, label: String, level: Int, keyH: androidx.compose.ui.unit.Dp, w: Float = 1f, onTap: () -> Unit) {
    Box(Modifier.weight(w).height(keyH).padding(horizontal = 2.dp, vertical = 3.dp).clip(RoundedCornerShape(8.dp))
        .background(if (level > 0) th.accent else th.special).clickable(onClick = onTap), contentAlignment = Alignment.Center) {
        Text(label, color = if (level > 0) th.onAccent else th.text, fontSize = if (w < 1f) 11.sp else 12.sp, fontWeight = if (level == 2) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

/** A key set of its own, opened from the menu: modifiers, the F keys, the navigation keys and the arrows, in rows the width of the keyboard; "abc" goes back to the letters. */
@Composable
private fun KeysetPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val rows = listOf(
        listOf("esc", "tab", "ctrl", "alt", "shiftm", "win"),
        listOf("f1", "f2", "f3", "f4", "f5", "f6"),
        listOf("f7", "f8", "f9", "f10", "f11", "f12"),
        listOf("home", "end", "pgup", "pgdn", "ins", "del"),
        listOf("left", "up", "down", "right", "selectAll", "copy"),
    )
    rows.forEach { r ->
        Row(Modifier.fillMaxWidth()) {
            r.mapNotNull { ExtraKeys.byId(it) }.forEach { d ->
                val level = when (d.id) { "ctrl" -> st.ctrl; "alt" -> st.alt; "win" -> st.win; "shiftm" -> st.shiftMod; else -> 0 }
                ExtraCell(th, 0.dp, keyH * .8f, d, level, Modifier.weight(1f), hold = holdOf(d, act)) { act.extraKey(d.id) }
            }
        }
    }
    Row(Modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f).height(keyH * .8f).padding(2.dp).clip(RoundedCornerShape(th.radius.dp)).background(th.special).clickable { st.panel = "keys" }, contentAlignment = Alignment.Center) { Text("abc", color = th.specialText, fontSize = 15.sp) }
    }
}

/** The extra row (and a second one when it is on): Esc, Tab, Ctrl, Alt, Win, arrows, F-keys, ... as many as the user put there. The modifier keys wait for the next key. */
/** The tool-key row (Settings > Keyboard): any toolbar tool as a key, drawn with the look's own bar icons. */
@Composable
private fun EditRow(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ids = KeyboardPrefs.editKeys.split(',').filter { id -> ExtraKeys.toolbar.any { it.first == id } }
    if (ids.isEmpty()) return
    Row(Modifier.fillMaxWidth().height(keyH * .78f), verticalAlignment = Alignment.CenterVertically) {
        ids.forEach { id ->
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BarIcon(th, toolIcon(th, id), on = toolOn(id, st)) { when (id) { "selectAll", "copy", "cut", "paste", "undo", "redo" -> act.edit(id); "emoji" -> act.emojiPanel(); "lang" -> act.lang(); else -> act.menu(id) } }
            }
        }
    }
}

@Composable
private fun ExtraRow(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    @Composable fun one(list: String) {
        val defs = list.split(',').mapNotNull { ExtraKeys.byId(it) }
        if (defs.isEmpty()) return
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (LocalOverlayKb.current) {
                Row(Modifier.fillMaxWidth()) {
                    defs.forEach { d ->
                        val level = when (d.id) { "ctrl" -> st.ctrl; "alt" -> st.alt; "win" -> st.win; "shiftm" -> st.shiftMod; else -> 0 }
                        ExtraCell(th, 0.dp, keyH * .78f, d, level, Modifier.weight(1f), holdOf(d, act)) { act.extraKey(d.id) }
                    }
                }
            } else {
                // (the floating keyboard is narrow: its keys get narrower with it, so the last one is never cut)
                val w = if (defs.size * (if (KeyboardPrefs.floatNow) 24 else 32) <= maxWidth.value) maxWidth / defs.size else 46.dp
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    defs.forEach { d ->
                        val level = when (d.id) { "ctrl" -> st.ctrl; "alt" -> st.alt; "win" -> st.win; "shiftm" -> st.shiftMod; else -> 0 }
                        ExtraCell(th, w, keyH * .78f, d, level, hold = holdOf(d, act)) { act.extraKey(d.id) }
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        one(KeyboardPrefs.proKeys)
        if (KeyboardPrefs.proRow2) {
            // the F keys come up here when Fn is pressed
            if (st.fnOpen) {
                listOf((1..6), (7..12)).forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { n -> ExtraKeys.byId("f$n")?.let { d -> ExtraCell(th, 0.dp, keyH * .78f, d, 0, Modifier.weight(1f)) { act.extraKey(d.id); st.fnOpen = false } } } } }
            } else one(KeyboardPrefs.proKeys2)
        }
    }
}

@Composable
private fun TerminalKeyRow(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp, ids: List<String>) {
    Row(Modifier.fillMaxWidth()) {
        ids.mapNotNull { ExtraKeys.byId(it) }.forEach { d ->
            val level = when (d.id) {
                "ctrl" -> st.ctrl
                "alt" -> st.alt
                "win" -> st.win
                "shiftm" -> st.shiftMod
                else -> 0
            }
            ExtraCell(th, 0.dp, keyH * .8f, d, level, Modifier.weight(1f), hold = holdOf(d, act)) {
                act.extraKey(d.id)
            }
        }
    }
}

/** The extra keys in the keyboard's own icon family (the same drawing style as the other keys); the keys it has no drawing for keep their own. */
private fun extraIcon(th: KbTheme, id: String): ImageVector? = when (id) {
    "shiftm" -> kbIcon(th, "KeyboardCapslock")
    "left" -> kbIcon(th, "ArrowBack"); "right" -> kbIcon(th, "ArrowForward"); "up" -> kbIcon(th, "ArrowUpward"); "down" -> kbIcon(th, "ArrowDownward")
    "del" -> kbIcon(th, "Backspace"); "selectAll" -> kbIcon(th, "SelectAll")
    "copy" -> kbIcon(th, "ContentCopy"); "cut" -> kbIcon(th, "ContentCut"); "paste" -> kbIcon(th, "ContentPaste")
    "undo" -> kbIcon(th, "Undo"); "redo" -> kbIcon(th, "Redo")
    else -> extraIcon(id)
}

private fun extraIcon(id: String): ImageVector? = when (id) {
    "tab" -> Icons.Rounded.KeyboardTab; "shiftm" -> Icons.Rounded.KeyboardCapslock
    "left" -> Icons.Rounded.ArrowBack; "right" -> Icons.Rounded.ArrowForward; "up" -> Icons.Rounded.ArrowUpward; "down" -> Icons.Rounded.ArrowDownward
    "pgup" -> Icons.Rounded.KeyboardDoubleArrowUp; "pgdn" -> Icons.Rounded.KeyboardDoubleArrowDown; "home" -> Icons.Rounded.Home; "del" -> Icons.Rounded.Backspace
    "selectAll" -> Icons.Rounded.SelectAll; "copy" -> Icons.Rounded.ContentCopy; "cut" -> Icons.Rounded.ContentCut; "paste" -> Icons.Rounded.ContentPaste
    "undo" -> Icons.Rounded.Undo; "redo" -> Icons.Rounded.Redo
    else -> null
}

/** A modifier key's hold handler (see KbActions.modHold); none for the other keys. */
private fun holdOf(d: ExtraKeyDef, act: KbActions): ((Boolean) -> Unit)? = if (d.mod) { down -> act.modHold(d.id, down) } else null

@Composable
private fun ExtraCell(th: KbTheme, w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp, d: ExtraKeyDef, level: Int, modifier: Modifier = Modifier, hold: ((Boolean) -> Unit)? = null, onTap: () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    val holdNow by rememberUpdatedState(hold)
    var down by remember { mutableStateOf(false) }
    Box(
        modifier.then(if (w > 0.dp) Modifier.width(w) else Modifier).height(h).pointerInput(d.id) {
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false)
                down = true
                if (d.repeat) {
                    tap()
                    var due = android.os.SystemClock.uptimeMillis() + 240L
                    while (true) {
                        val ev = withTimeoutOrNull((due - android.os.SystemClock.uptimeMillis()).coerceAtLeast(1L)) { awaitPointerEvent() }
                        if (ev == null) { tap(); due = android.os.SystemClock.uptimeMillis() + 45L; continue }
                        val c = ev.changes.firstOrNull { it.id == first.id } ?: break
                        if (c.changedToUp() || !c.pressed || (c.position - first.position).getDistance() > 24.dp.toPx()) break
                    }
                } else if (holdNow != null) {
                    // a modifier: held while another key is pressed it works like a real keyboard's; a quick tap alone switches it on for the next key
                    holdNow?.invoke(true)
                    waitForUpOrCancellation()
                    holdNow?.invoke(false)
                } else {
                    // a drag along the row scrolls it: only a finger that lifts where it came down is a tap
                    val up = waitForUpOrCancellation()
                    if (up != null) tap()
                }
                down = false
            }
        }.padding(KeyboardPrefs.gap.dp / 2),
    ) {
        val on = level > 0
        // the Win key held: a light rises from the bottom of the key for the short hold that opens Circle to Search
        val rise = remember { androidx.compose.animation.core.Animatable(0f) }
        if (d.id == "win") LaunchedEffect(down) {
            if (down) rise.animateTo(1f, tween(WIN_HOLD_MS.toInt(), easing = androidx.compose.animation.core.LinearEasing)) else rise.animateTo(0f, tween(120))
        }
        Box(Modifier.fillMaxSize().keyLook(th, if (on) th.accent else if (down) lerp(th.special, th.text, .2f) else th.special, down, RoundedCornerShape(th.radius.dp))
            .then(if (d.id == "win") Modifier.drawBehind {
                val f = rise.value
                if (f > 0f) drawRect(th.accent.copy(alpha = .55f), Offset(0f, size.height * (1f - f)), Size(size.width, size.height * f))
            } else Modifier), contentAlignment = Alignment.Center) {
            val ink = if (on) th.onAccent else th.specialText
            if (d.id == "win") androidx.compose.foundation.Canvas(Modifier.size(15.dp)) {
                val g = size.width * .08f; val q = (size.width - g) / 2
                for (i in 0..1) for (j in 0..1) drawRect(ink, androidx.compose.ui.geometry.Offset(i * (q + g), j * (q + g)), androidx.compose.ui.geometry.Size(q, q))
            } else if (KeyboardPrefs.proIcons && extraIcon(th, d.id) != null) Icon(extraIcon(th, d.id)!!, null, tint = ink, modifier = Modifier.size(20.dp))
            else Text(d.label, color = ink, fontSize = 13.sp, maxLines = 1, fontWeight = if (level == 2) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/** How long the Win key is held before Circle to Search opens (short: the quicker the better). */
internal const val WIN_HOLD_MS = 280L

/** A key of the arrow row: a little special key that repeats while held when [repeat]. */
@Composable
private fun RowScope.ActionKey(th: KbTheme, h: androidx.compose.ui.unit.Dp, icon: ImageVector, repeat: Boolean, onTap: () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    var down by remember { mutableStateOf(false) }
    Box(
        Modifier.weight(1f).height(h).pointerInput(repeat) {
            awaitEachGesture {
                val d = awaitFirstDown(requireUnconsumed = false); d.consume(); down = true
                // the key must not stay lit when the touch is cancelled or the tap throws
                try {
                    tap()
                    var due = android.os.SystemClock.uptimeMillis() + 240L
                    while (true) {
                        val ev = withTimeoutOrNull((due - android.os.SystemClock.uptimeMillis()).coerceAtLeast(1L)) { awaitPointerEvent() }
                        if (ev == null) { if (repeat) tap(); due = android.os.SystemClock.uptimeMillis() + 45L; continue }
                        val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                        c.consume()
                        if (c.changedToUp() || !c.pressed) break
                    }
                } finally { down = false }
            }
        }.padding(KeyboardPrefs.gap.dp / 2),
    ) {
        Box(Modifier.fillMaxSize().keyLook(th, if (down) lerp(th.special, th.text, .2f) else th.special, down, RoundedCornerShape(th.radius.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = th.specialText, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun RowScope.Key(th: KbTheme, st: KbState, act: KbActions, k: KbKey, keyH: androidx.compose.ui.unit.Dp, small: Boolean = false) {
    val context = LocalContext.current
    var rect by remember { mutableStateOf(Rect.Zero) }
    var down by remember { mutableStateOf(false) }
    val actNow by rememberUpdatedState(act)
    val kNow by rememberUpdatedState(k)
    val longMs = KeyboardPrefs.holdMs.toLong().takeIf { it > 0L } ?: LocalViewConfiguration.current.longPressTimeoutMillis
    val longNow by rememberUpdatedState(longMs)
    // the lowest strip of the emoji key belongs to the Ctrl of the row under it, while that row is there
    val ctrlStrip by rememberUpdatedState(if (k.kind == KeyKind.EMOJI && KeyboardPrefs.proBottom && KeyboardPrefs.proRowAt(kbLand()) && !KeyboardPrefs.ringPad && "ctrl" in KeyboardPrefs.proKeys.split(',')) KeyboardPrefs.emojiCtrl / 100f else 0f)
    LaunchedEffect(k.kind) { down = false }
    val isLetter = k.kind == KeyKind.CHAR && k.label.length == 1 && k.label[0].isLetter()
    val isLetterNow by rememberUpdatedState(isLetter)
    // a key whose corners can be swiped: a letter (its own switch), or a number / symbol key with a preset chosen
    val cornerKey = isLetter || (k.kind == KeyKind.CHAR && k.label.length == 1 && !k.label[0].isLetter() && (KeyboardPrefs.numCorners != "off" || KeyCorners.hasCustom(k.label)) && KeyCorners.of(k.label) != null)
    val cornerNow by rememberUpdatedState(cornerKey)
    fun cornersOn() = if (isLetterNow) KeyboardPrefs.corners else KeyboardPrefs.numCorners != "off" || KeyCorners.hasCustom(kNow.label)
    val view = androidx.compose.ui.platform.LocalView.current
    val bg = if (th.samsung) (when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.COMMA, KeyKind.PERIOD -> th.key; else -> th.special })
        else if (th.gboard) (when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.COMMA, KeyKind.PERIOD -> th.key; KeyKind.ENTER -> th.accent; else -> th.special })
        else if (th.m3) (when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.COMMA, KeyKind.PERIOD -> th.key; KeyKind.ENTER -> th.accent; else -> th.special })
        else if (th.ios) (when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.COMMA, KeyKind.PERIOD -> th.key; else -> th.special })
        else when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.ENTER -> lerp(th.key, androidx.compose.ui.graphics.Color(0xFF808080), .07f); else -> th.special }
    // a cap of the person's own: its colour replaces the theme's (the press still lightens it)
    val capKey = when (k.kind) { KeyKind.SPACE -> "space"; KeyKind.ENTER -> "enter"; KeyKind.SHIFT -> "shift"; KeyKind.DELETE -> "delete"; else -> k.label.lowercase().takeIf { k.kind == KeyKind.CHAR && it.length == 1 } }
    val own = capKey?.let { KeyboardPrefs.capColors[it] }?.let { androidx.compose.ui.graphics.Color(it) }
    val bgNow = own ?: bg
    // Material and a pure black board: the key keeps its colour and the press is a state layer / ripple from the finger (drawn below); the other looks lighten the key
    // the old press (the key lightens and shrinks) for every look: the finger-position ripple felt like a cut
    val layered = false
    val fill by animateColorAsState(if (down && !layered) lerp(bgNow, th.text, .2f) else bgNow, tween(if (KeyboardPrefs.animOn) 90 else 0), label = "key")
    // Material keys do not shrink on press (their corners round off instead), unless a press motion was picked
    val pressedScale = when (KeyboardPrefs.motionFxNow) { 1 -> 1.1f; 2 -> .86f; 3 -> .9f; else -> if (layered) 1f else .93f }
    var touchAt by remember { mutableStateOf(Offset.Unspecified) }
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(down) { if (down && layered) { ripple.snapTo(0f); ripple.animateTo(1f, tween(if (KeyboardPrefs.animOn) 260 else 0)) } }
    val rippleAlpha by animateFloatAsState(if (down) 1f else 0f, tween(if (!KeyboardPrefs.animOn) 0 else if (down) 40 else 280), label = "keyRipple")
    val corner by androidx.compose.animation.core.animateDpAsState(th.radius.dp, tween(120), label = "keyCorner")
    val padH = if (th.samsung) 3.dp else if (th.gboard || th.m3) 2.5.dp else KeyboardPrefs.gap.dp * .75f
    val padV = if (th.samsung) 6.dp else if (th.gboard || th.m3) 4.dp else KeyboardPrefs.gap.dp / 2
    val grow by animateFloatAsState(if (down && KeyboardPrefs.animOn) pressedScale else 1f, if (KeyboardPrefs.motionFxNow == 3) androidx.compose.animation.core.spring(dampingRatio = .35f, stiffness = 600f) else tween(70), label = "keyScale")
    Box(
        Modifier.weight(k.weight).height(if (small) keyH * (if (th.samsung) .86f else .78f) else keyH).onGloballyPositioned { rect = it.boundsInRoot(); if (isLetter) st.letterRects[KeyboardLayouts.lower(k.label, st.lang)] = rect }
            // not keyed on the label: a shift change renames every letter key, and a restart would drop a touch that is under way (the key then stayed shown as pressed and never typed)
            .pointerInput(k.kind) {
                awaitEachGesture {
                    val d = awaitFirstDown(requireUnconsumed = false); d.consume()
                    touchAt = Offset(d.position.x - padH.toPx(), d.position.y - padV.toPx())
                    down = true
                    if (kNow.kind != KeyKind.MULTI) MultiTap.reset()
                    // the key-press effect starts where this key is
                    if (KeyboardPrefs.pressFxNow > 0) { if (st.bursts.size > 4) st.bursts.removeAt(0); st.bursts.add(KbBurst(rect, System.nanoTime() / 1_000_000)) }
                    // however the touch ends (up, cancel, the key leaving the screen, an action that throws) the key must not stay shown as pressed
                    try {
                    val key = kNow; val a = actNow
                    // a narrowed key: a touch on its outer edge types the letter beside it (the share of each side is set per key)
                    // the top and bottom edges the same way: the letter above or below (the nearest by its middle)
                    val hitV: String? = if (isLetterNow && st.page == 0 && rect.height > 0f) KeyboardPrefs.keyShrinkV[KeyboardLayouts.lower(key.label, st.lang)]?.takeIf { it > 0 }?.let { pct ->
                        val fy = d.position.y / rect.height; val side = pct.coerceAtMost(45) / 100f
                        val dir = if (fy < side) -1 else if (fy > 1f - side) 1 else 0
                        val mx = rect.left + d.position.x
                        if (dir == 0) null else st.letterRects.entries.filter { (_, r) -> if (dir < 0) r.bottom <= rect.top + 2f && rect.top - r.bottom < rect.height else r.top >= rect.bottom - 2f && r.top - rect.bottom < rect.height }
                            .minByOrNull { (_, r) -> kotlin.math.abs(r.center.x - mx) }?.key
                            ?.let { n -> if (key.label != KeyboardLayouts.lower(key.label, st.lang)) n.uppercase(KeyboardLayouts.lang(st.lang).locale) else n }
                    } else null
                    val hitTo: String? = hitV ?: if (isLetterNow && st.page == 0 && rect.width > 0f) KeyboardPrefs.keyShrink[KeyboardLayouts.lower(key.label, st.lang)]?.takeIf { it > 0 }?.let { pct ->
                        val fx = d.position.x / rect.width; val side = pct.coerceAtMost(45) / 100f
                        val dir = if (fx < side) -1 else if (fx > 1f - side) 1 else 0
                        if (dir == 0) null else st.letterRects.entries.filter { (_, r) -> kotlin.math.abs(r.top - rect.top) < rect.height / 2 && (if (dir < 0) r.right <= rect.left + 2f else r.left >= rect.right - 2f) }
                            .minByOrNull { (_, r) -> if (dir < 0) rect.left - r.right else r.left - rect.right }?.key
                            ?.let { n -> if (key.label != KeyboardLayouts.lower(key.label, st.lang)) n.uppercase(KeyboardLayouts.lang(st.lang).locale) else n }
                    } else null
                    if (key.kind == KeyKind.SHIFT) { st.shiftDown = true; st.shiftUsed = false }
                    a.feedback()
                    val big = key.kind == KeyKind.CHAR || key.kind == KeyKind.COMMA || key.kind == KeyKind.PERIOD
                    // the bubble shows the letter the touch will really type (an edge of a narrowed key types its neighbour)
                    if (big && KeyboardPrefs.keyPopups) st.preview = KbPreview(rect, hitTo ?: key.label)
                    // a key whose hold does something (the comma's voice, the key beside ?123, the pad's 1-2-3): its bubble names what holding it will do
                    // it lights up once the finger slides up into it: a release there runs the hold at once, without waiting for the hold time
                    val holdId = if (ctrlStrip > 0f && d.position.y > size.height * (1f - ctrlStrip)) null else holdIdOf(key, st)
                    val holdLabel = holdId?.let { cornerName(it) }
                    if (holdLabel != null) st.preview = KbPreview(rect, key.label, listOf(holdLabel), -1)
                    var armed = false
                    // a corner swipe shows the symbol (or the key) it will type while the finger is still down
                    var hinting = false
                    var long = false
                    // a key whose long press runs an action (the comma's voice typing): the pop-up characters never open for it
                    var held = false
                    var assistantHold = false
                    var sel = -1
                    var spaceDragged = false
                    var lastStep = 0
                    var quick = false
                    var delRepeats = 0
                    var startX = d.position.x
                    // where the finger was when the pop-up characters opened: until it moves from there, the first one stays picked
                    var altOpenX = Float.NaN
                    var startY = d.position.y
                    var lastLine = 0
                    var curX = d.position.x
                    var curY = d.position.y
                    // the long press and the repeats fall due at a fixed time: the finger's small moves must not push them back
                    var due = android.os.SystemClock.uptimeMillis() + longNow
                    val asCtrl = ctrlStrip > 0f && d.position.y > size.height * (1f - ctrlStrip)
                    // the number pad's 7, 8 and 9 move the cursor: 7 slid left goes left, 9 slid right goes right, 8 slid up or down goes up or down
                    // only when the text has a line there (otherwise the slide types 8); the cursor follows the finger
                    var arrowCode = 0
                    val arrowKey = key.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && key.label in setOf("7", "8", "9")
                    var glide = false
                    val seq = StringBuilder()
                    val startRoot = Offset(rect.left + d.position.x, rect.top + d.position.y)
                    var curRoot = startRoot
                    // circles and round trips on a letter: how far the finger went, how much the path turned (degrees) and its farthest point
                    var pathLen = 0f
                    var turned = 0.0
                    var segAng = Double.NaN
                    var maxOut = 0f
                    var lastPt = startRoot
                    val canGlide = isLetterNow && KeyboardPrefs.glide && !KeyboardPrefs.corners && !KeyboardPrefs.circleGestures && st.page == 0 && st.panel == "keys"
                    // a tap deletes its letter on release; held, the first repeat already takes a whole word (no single letter first)
                    if (key.kind == KeyKind.DELETE) due = android.os.SystemClock.uptimeMillis() + 380L
                    while (true) {
                        if (st.swiped) { st.preview = null; break }
                        val ev = withTimeoutOrNull((due - android.os.SystemClock.uptimeMillis()).coerceAtLeast(1L)) { awaitPointerEvent() }
                        if (ev == null) {
                            // the long press (or the next repeat of the delete key)
                            val now = android.os.SystemClock.uptimeMillis()
                            if (arrowCode != 0) { due = Long.MAX_VALUE / 2; continue }
                            when (key.kind) {
                                KeyKind.DELETE -> {
                                    // held long enough: a whole word per repeat instead of a letter, with a tick under the finger each time
                                    if (!quick) { delRepeats++; a.deleteWord(); view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); due = now + maxOf(55L, 230L - delRepeats * 22L) } else due = now + 55L
                                }
                                KeyKind.SPACE -> {
                                    if (KeyboardPrefs.spaceAssistant != KeyboardAssistant.NONE) {
                                        long = true; held = true; assistantHold = true; st.preview = null; a.feedback()
                                    } else if (KeyboardPrefs.cursorControl) {
                                        long = true; spaceDragged = true; st.cursorDrag = true; startX = curX; startY = curY; lastStep = 0; lastLine = 0; a.feedback()
                                    }
                                    due = Long.MAX_VALUE / 2
                                }
                                KeyKind.SHIFT -> { long = true; due = Long.MAX_VALUE / 2 }
                                // the comma, the period and the key beside ?123 run the action chosen for them in Settings; "none" leaves the key's own pop-up characters
                                KeyKind.COMMA, KeyKind.PERIOD, KeyKind.MENU, KeyKind.EMOJI, KeyKind.LANG -> {
                                    val h = if (asCtrl) "none" else holdOf(key.kind)
                                    if (h != "none") { long = true; held = true; st.preview = null; a.feedback(); runHold(a, h) }
                                    else if (!glide && key.alts.isNotEmpty() && big) { long = true; sel = 0; altOpenX = curRoot.x; st.preview = KbPreview(rect, key.label, key.alts, 0); a.feedback() }
                                    due = Long.MAX_VALUE / 2
                                }
                                // the number pad's digits have no pop-up characters, so the hold is read here: 1 opens the clipboard, 2 the authenticator (it runs at once, the release then does nothing)
                                // Ctrl held on and C held: copied and pinned in the clipboard at once (the release then does nothing)
                                else -> if (key.kind == KeyKind.CHAR && st.ctrl > 0 && key.label.equals("c", true)) {
                                    long = true; held = true; st.preview = null; a.feedback(); due = Long.MAX_VALUE / 2
                                    a.edit("copyPin")
                                } else if (key.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && (key.label == "4" || key.label == "5")) {
                                    long = true; held = true; st.preview = null; a.feedback(); due = Long.MAX_VALUE / 2
                                    a.type(if (key.label == "4") "," else ".")
                                } else if (KeyboardPrefs.numPadTools && key.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && (key.label == "1" || key.label == "2" || key.label == "3")) {
                                    long = true; held = true; st.preview = null; a.feedback(); due = Long.MAX_VALUE / 2
                                    a.menu(when (key.label) { "1" -> "clip"; "2" -> "auth"; else -> "vault" })
                                } else if (!glide && key.alts.isNotEmpty() && big) {
                                    long = true; sel = 0; due = Long.MAX_VALUE / 2; altOpenX = curRoot.x
                                    st.preview = KbPreview(rect, key.label, key.alts, 0); a.feedback()
                                } else due = Long.MAX_VALUE / 2
                            }
                            continue
                        }
                        val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                        c.consume()
                        curX = c.position.x
                        curY = c.position.y
                        curRoot = Offset(rect.left + c.position.x, rect.top + c.position.y)
                        if (arrowKey) {
                            val dv = curRoot - startRoot
                            // the slide itself moves the cursor, like the one on the space key: a step for every bit of way, back again when the finger goes back; held still, nothing moves
                            if (arrowCode == 0) {
                                val far = 16.dp.toPx()
                                arrowCode = when (key.label) {
                                    "7" -> if (dv.x < -far && abs(dv.x) > abs(dv.y)) 21 else 0
                                    "9" -> if (dv.x > far && abs(dv.x) > abs(dv.y)) 22 else 0
                                    else -> if (abs(dv.y) > far && abs(dv.y) > abs(dv.x) && a.hasLine(dv.y > 0)) (if (dv.y > 0) 20 else 19) else 0
                                }
                                if (arrowCode != 0) { long = true; held = true; st.preview = null; a.feedback(); due = Long.MAX_VALUE / 2; startX = curX; startY = curY; lastStep = if (arrowCode == 21) -1 else if (arrowCode == 22) 1 else 0; lastLine = if (arrowCode == 19) -1 else if (arrowCode == 20) 1 else 0; a.arrow(arrowCode) }
                            } else if (arrowCode == 21 || arrowCode == 22) {
                                val n = (curX - startX) / (10.dp.toPx() * 100f / KeyboardPrefs.cursorSens)
                                val to = (kotlin.math.sign(n) * (abs(n) + n * n / 18f)).toInt() + (if (arrowCode == 21) -1 else 1)
                                val by = (to - lastStep).coerceIn(-20, 20)
                                if (by != 0) { a.moveCursor(by); lastStep += by; view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
                            } else {
                                val to = ((curY - startY) / (16.dp.toPx() * 100f / KeyboardPrefs.cursorSens)).toInt() + (if (arrowCode == 19) -1 else 1)
                                val by = (to - lastLine).coerceIn(-6, 6)
                                if (by != 0) { repeat(abs(by)) { if (a.hasLine(by > 0)) a.arrow(if (by < 0) 19 else 20) }; lastLine += by; view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
                            }
                            if ((arrowCode != 0 || long) && c.pressed) continue
                        }
                        // the finger moved away before the hold fired (a swipe down to close the keyboard, most of all on the number row and the number pad):
                        // it is not a long press, so the hold never fires for it
                        if (!long && key.kind != KeyKind.DELETE && key.kind != KeyKind.SPACE && (curRoot - startRoot).y > 26.dp.toPx()) due = Long.MAX_VALUE / 2
                        if (KeyboardPrefs.circleGestures && isLetterNow) {
                            val seg = curRoot - lastPt
                            if (seg.getDistance() > 3.dp.toPx()) {
                                val ang = Math.toDegrees(kotlin.math.atan2(seg.y.toDouble(), seg.x.toDouble()))
                                if (!segAng.isNaN()) { var dA = ang - segAng; while (dA > 180) dA -= 360; while (dA < -180) dA += 360; turned += dA }
                                segAng = ang; pathLen += seg.getDistance(); lastPt = curRoot
                                maxOut = maxOf(maxOut, (curRoot - startRoot).getDistance())
                            }
                        }
                        if (!long && !glide && cornersOn() && cornerNow && st.page == 0 && !c.changedToUp()) {
                            val cn = KeyCorners.pick(key.label, curRoot - startRoot, 22.dp.toPx())
                            if (cn != null) {
                                val show = if (cn.length > 1 && cn.startsWith("@")) cornerName(cn.drop(1)) else cn
                                if (!hinting || st.preview?.alts?.firstOrNull() != show) st.preview = KbPreview(rect, key.label, listOf(show), 0)
                                hinting = true
                            } else if (hinting) { hinting = false; st.preview = if (big && KeyboardPrefs.keyPopups) KbPreview(rect, key.label) else null }
                        }
                        // a key with a hold action: sliding up into its bubble picks the action (lit), sliding back out lets it go; the release then runs it
                        if (holdLabel != null && !held && !glide && !hinting) {
                            val inBubble = curRoot.y < rect.top - rect.height * .3f && curRoot.y > rect.top - rect.height * 1.9f &&
                                abs(curRoot.x - rect.center.x) < maxOf(rect.width, popupCellW(listOf(holdLabel), st.rootW, density)) / 2f + 16.dp.toPx()
                            if (inBubble != armed) { armed = inBubble; st.preview = KbPreview(rect, key.label, listOf(holdLabel), if (armed) 0 else -1); if (armed) a.feedback() }
                        }
                        if (c.changedToUp() || !c.pressed) {
                            if (st.swiped) { st.preview = null; break }
                            if (glide) {
                                val end = st.letterRects.entries.firstOrNull { it.value.contains(curRoot) }
                                    ?: st.letterRects.entries.minByOrNull { (_, r) -> (r.center - curRoot).getDistance() }
                                        ?.takeIf { (_, r) -> (r.center - curRoot).getDistance() <= r.width * .65f }
                                end?.key?.let { l -> if (seq.isEmpty() || seq.last().toString() != l) seq.append(l) }
                            }
                            val up = (startRoot.y - curRoot.y)
                            // corner swipes: the symbol or key written on the corner the key was swiped toward
                            val corner = if (cornersOn() && cornerNow && st.page == 0 && !long) KeyCorners.pick(key.label, curRoot - startRoot, 22.dp.toPx()) else null
                            // a circle drawn on the letter: its capital; out and back again: its first long-press character
                            val gesture = if (KeyboardPrefs.circleGestures && isLetterNow && st.page == 0 && !long) when {
                                abs(turned) >= 300.0 && pathLen > 50.dp.toPx() -> KeyboardLayouts.lang(st.lang).let { l -> key.label.uppercase(l.locale) }
                                maxOut > 30.dp.toPx() && (curRoot - startRoot).getDistance() < 16.dp.toPx() && abs(turned) < 250.0 -> key.alts.firstOrNull()
                                else -> null
                            } else null
                            when {
                                armed && !held && holdId != null && corner == null -> { st.touch = null; runHold(a, holdId) }
                                gesture != null -> { st.touch = null; a.type(gesture) }
                                corner != null && !(KeyboardPrefs.circleGestures && maxOut > 30.dp.toPx() && (curRoot - startRoot).getDistance() < 16.dp.toPx()) -> { st.touch = null; if (corner.startsWith("@")) a.extraKey(corner.drop(1)) else a.type(corner) }
                                key.kind == KeyKind.DELETE -> if (quick) a.quickDeleteEnd(true) else if (delRepeats == 0) a.backspace()
                                glide && seq.length >= 3 -> a.glide(seq.toString())
                                glide && key.alts.isNotEmpty() && KeyboardPrefs.flick && up > KeyboardPrefs.keyDead.dp.toPx() -> a.type(key.alts[0])
                                glide -> a.type(key.label)
                                long && sel >= 0 && key.alts.isNotEmpty() -> a.type(key.alts[sel.coerceIn(0, key.alts.lastIndex)])
                                assistantHold && !spaceDragged -> a.menu("assistant")
                                spaceDragged -> {}
                                long && key.kind == KeyKind.SHIFT -> if (!st.shiftUsed) a.edit("capslock")
                                !long -> when (key.kind) {
                                    KeyKind.CHAR, KeyKind.COMMA, KeyKind.PERIOD -> {
                                        // a quick flick upwards types the first long-press character
                                        st.touch = if (key.kind == KeyKind.CHAR) curRoot else null
                                        if (KeyboardPrefs.holdShiftSymbols && st.shiftDown && key.alts.isNotEmpty()) { st.shiftUsed = true; st.touch = null; a.type(key.alts[0]) }
                                        else if (KeyboardPrefs.flick && key.alts.isNotEmpty() && up > KeyboardPrefs.keyDead.dp.toPx() && big) { st.touch = null; a.type(key.alts[0]) } else a.type(hitTo ?: key.label)
                                    }
                                    KeyKind.MULTI -> {
                                        val (ch, again) = MultiTap.press(key.label)
                                        if (again) a.backspace()
                                        a.type(if (st.shift > 0) ch.uppercase() else ch)
                                    }
                                    KeyKind.SPACE -> a.space()
                                    KeyKind.SHIFT -> if (!st.shiftUsed) a.shift()
                                    KeyKind.ENTER -> a.enter()
                                    KeyKind.MODE -> a.page(if (st.page == 0) 1 else 0)
                                    KeyKind.SYMBOLS2 -> a.page(if (st.page >= 3) 1 else st.page + 1)
                                    KeyKind.EMOJI -> if (asCtrl) a.extraKey("ctrl") else a.emojiPanel()
                                    KeyKind.MENU -> a.menu("menu")
                                    KeyKind.LANG -> a.lang()
                                    else -> {}
                                }
                            }
                            break
                        }
                        val dx = c.position.x - startX
                        when {
                            // corner swipes: the pop-up shows what a release here would type
                            cornersOn() && cornerNow && st.page == 0 && !long -> {
                                val t = KeyCorners.pick(key.label, curRoot - startRoot, 22.dp.toPx())
                                if (KeyboardPrefs.keyPopups) st.preview = KbPreview(rect, if (t != null) KeyCorners.show(t) else key.label)
                            }
                            // a swipe over the letters: the keys it passes spell the word
                            canGlide && !long && (glide || (curRoot - startRoot).getDistance() > (KeyboardPrefs.keyDead + 6).dp.toPx()) -> {
                                if (!glide) { glide = true; st.preview = null; seq.append(KeyboardLayouts.lower(key.label, st.lang)); st.trail = listOf(startRoot) }
                                st.letterRects.entries.firstOrNull { it.value.contains(curRoot) }?.key?.let { l -> if (seq.isEmpty() || seq.last().toString() != l) seq.append(l) }
                                if (st.trail.size < 400) st.trail = st.trail + curRoot
                            }
                            key.kind == KeyKind.DELETE && KeyboardPrefs.quickDelete && !quick && dx < -28.dp.toPx() -> { quick = true; a.quickDeleteStart(); startX = c.position.x }
                            key.kind == KeyKind.DELETE && quick -> a.quickDelete((-dx / 14.dp.toPx()).toInt().coerceAtLeast(0))
                            // sliding along the space key moves the cursor, held first or not
                            key.kind == KeyKind.SPACE && KeyboardPrefs.cursorControl && !spaceDragged && (abs(dx) > KeyboardPrefs.spaceDead.dp.toPx() || abs(c.position.y - startY) > KeyboardPrefs.spaceDead.dp.toPx()) -> { spaceDragged = true; assistantHold = false; st.cursorDrag = true; long = true; startX = c.position.x; startY = c.position.y; lastStep = 0; lastLine = 0; a.feedback() }
                            spaceDragged && key.kind == KeyKind.SPACE -> {
                                // across: the cursor follows the finger in proportion to the slide (a letter per 9 dp at first), and a longer slide goes faster (the distance squared adds on),
                                // so a short slide is precise and a long one crosses a whole line at once; every move of the finger is applied whole (no cap of a few letters a step)
                                val unit = 9.dp.toPx() * 100f / KeyboardPrefs.cursorSens
                                val n = dx / unit
                                val an = kotlin.math.abs(n)
                                val chars = (kotlin.math.sign(n) * (an + an * an / 18f)).toInt()
                                val stepNow = (chars - lastStep).coerceIn(-80, 80)
                                if (stepNow != 0) { a.moveCursor(stepNow); lastStep += stepNow }
                                // up and down: the cursor goes to the line above or below, a line per 14 dp, faster on a long slide
                                val lineUnit = 14.dp.toPx() * 100f / KeyboardPrefs.cursorSens
                                // only a slide that goes more up or down than across changes the line (a sideways slide that wobbles stays on its line)
                                val dyNow = c.position.y - startY
                                val ly = abs(dyNow) / lineUnit
                                val lines = if (abs(dyNow) > abs(dx) * .8f) (kotlin.math.sign(dyNow) * (ly + ly * ly / 12f)).toInt() else lastLine
                                if (lines != lastLine) { a.moveLine(lines - lastLine); lastLine = lines }
                            }
                            long && !held && key.alts.isNotEmpty() -> {
                                // the entry under the finger is the one picked: slide straight onto it and let go (up into the pop-up or along the keys)
                                val count = key.alts.size
                                val w = popupCellW(key.alts, st.rootW, density)
                                val left = popupLeft(rect, count, st.rootW, w)
                                val i = if (!altOpenX.isNaN() && abs(curRoot.x - altOpenX) < 8.dp.toPx()) sel.coerceAtLeast(0)
                                    else { altOpenX = Float.NaN; ((curRoot.x - left) / w).toInt().coerceIn(0, count - 1) }
                                if (i != sel) { sel = i; st.preview = KbPreview(rect, key.label, key.alts, i); a.feedback() }
                            }
                        }
                    }
                    } finally {
                        down = false
                        if (kNow.kind == KeyKind.SHIFT) st.shiftDown = false
                        st.cursorDrag = false
                        st.preview = null
                        st.trail = emptyList()
                    }
                }
            }.padding(horizontal = padH, vertical = padV),
    ) {
        val special = k.kind != KeyKind.CHAR && k.kind != KeyKind.SPACE
        val fg = if ((th.samsung && k.kind == KeyKind.ENTER)) th.accent else if ((th.gboard || th.m3) && k.kind == KeyKind.ENTER) th.onAccent else when (k.kind) { KeyKind.CHAR, KeyKind.MULTI, KeyKind.SPACE, KeyKind.ENTER -> th.text; else -> th.specialText }
        val keyHue = LocalHue.current
        val keyShape = if ((th.gboard || th.m3) && k.kind == KeyKind.ENTER) RoundedCornerShape(50) else if (th.m3) RoundedCornerShape(corner) else RoundedCornerShape(th.radius.dp)
        // the press of a Material key (its state layer: the text colour at 10%, spreading from the finger) and of a key on a black board (white at 7%, never a grey flash)
        val rippleColor = if (th.m3) th.text.copy(alpha = .10f) else Color.White.copy(alpha = .07f)
        Box(Modifier.fillMaxSize().graphicsLayer { scaleX = grow; scaleY = grow }
            .then(if (th.ios) Modifier.shadow(2.dp, keyShape) else Modifier)
            .keyLook(th, fill, down, keyShape)
            .then(if (layered) Modifier.drawWithContent {
                drawContent()
                val a = rippleAlpha
                if (a > 0f) {
                    val at = if (touchAt.isSpecified) Offset(touchAt.x.coerceIn(0f, size.width), touchAt.y.coerceIn(0f, size.height)) else center
                    val far = kotlin.math.hypot(maxOf(at.x, size.width - at.x), maxOf(at.y, size.height - at.y))
                    drawCircle(rippleColor.copy(alpha = rippleColor.alpha * a), radius = far * (.35f + .65f * ripple.value), center = at)
                }
            } else Modifier).keyWash(KeyboardPrefs.keyFxNow, th.accent, with(androidx.compose.ui.platform.LocalDensity.current) { th.radius.dp.toPx() })
            .then(if (KeyboardPrefs.rgbNow == 2 && keyHue != null) Modifier.drawWithContent { drawContent(); val h = (keyHue.value + rect.left / maxOf(1f, st.rootW) * 300f) % 360f; drawRoundRect(Color.hsv(h, .9f, 1f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(th.radius.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())) } else Modifier)
            // the chasing light: a bright arc runs round the edge of the key (turning once per colour cycle, each key a little ahead of the one beside it), the rest of the edge stays faint
            .then(if (KeyboardPrefs.rgbNow == 3 && keyHue != null) Modifier.drawWithContent {
                drawContent()
                val c0 = Color.hsv((keyHue.value + rect.left / maxOf(1f, st.rootW) * 120f) % 360f, .9f, 1f)
                rotate(keyHue.value + rect.left / maxOf(1f, st.rootW) * 90f, center) {
                    drawRoundRect(androidx.compose.ui.graphics.Brush.sweepGradient(0f to Color.Transparent, .55f to c0.copy(alpha = .08f), .85f to c0.copy(alpha = .9f), 1f to c0, center = center),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(th.radius.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                }
            } else Modifier), contentAlignment = Alignment.Center) {
            // the picture chosen for this cap, under its letter
            capKey?.let { ck -> KeyboardPrefs.capPics[ck]?.let { path -> CapPicture(path, th.radius) } }
            val big = if (KeyboardPrefs.largeText) 27f else 22f
            // (the Samsung look: the letters are 27 sp and the digits 24 sp, measured on the real keyboard)
            val fs = if (th.samsung) 27.sp else (big * (.85f + .15f * KeyboardPrefs.heightAt(kbLand()) / 100f)).sp
            when (k.kind) {
                KeyKind.SHIFT -> ShiftGlyph(st.shift, fg)
                KeyKind.DELETE -> Icon(kbIcon(th, "Backspace"), null, tint = fg, modifier = Modifier.size(26.dp))
                KeyKind.ENTER -> Icon(when (st.enter) { "send" -> kbIcon(th, "Send"); "search" -> kbIcon(th, "Search"); "go", "done" -> kbIcon(th, "Check"); "next" -> kbIcon(th, "ArrowForward"); else -> kbIcon(th, "KeyboardReturn") }, null, tint = fg, modifier = Modifier.size(26.dp))
                KeyKind.EMOJI -> { Icon(kbIcon(th, "EmojiEmotions"), null, tint = fg, modifier = Modifier.size(24.dp)); HoldHint(th, k.kind) }
                KeyKind.MENU -> { Icon(kbIcon(th, "MoreHoriz"), null, tint = fg, modifier = Modifier.size(24.dp)); HoldHint(th, k.kind) }
                KeyKind.LANG -> { Icon(kbIcon(th, "Language"), null, tint = fg, modifier = Modifier.size(24.dp)); HoldHint(th, k.kind) }
                KeyKind.SPACE -> {
                    SpaceDeco()
                    Text(k.label, color = if (th.samsung) th.text else th.sub, fontSize = if (th.samsung) 14.sp else 12.sp, maxLines = 1)
                }
                KeyKind.MODE, KeyKind.SYMBOLS2 -> Text(k.label, color = fg, fontSize = ((if (th.samsung) 18f else if (k.label.length >= 4) 12.5f else 15f) / LocalDensity.current.fontScale.coerceAtLeast(1f)).sp, maxLines = 1, softWrap = false, letterSpacing = if (k.label.length >= 4) (-0.3).sp else androidx.compose.ui.unit.TextUnit.Unspecified)
                KeyKind.MULTI -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(k.label.last().toString(), color = fg, fontSize = (fs.value * .8f).sp, maxLines = 1)
                    Text(k.label.dropLast(1).let { if (st.shift > 0) it.uppercase() else it }, color = th.sub, fontSize = 11.sp, maxLines = 1)
                }
                else -> {
                    // corner swipes: the small labels on the corners say what a swipe toward them gives
                    if (((isLetter && KeyboardPrefs.corners) || (!isLetter && cornerKey)) && KeyboardPrefs.cornerHints && st.page == 0 && !small) KeyCorners.of(k.label)?.let { cc ->
                        val ink = th.text.copy(alpha = .6f)
                        if (cc.nw.isNotEmpty()) CornerLabel(cc.nw, ink, Modifier.align(Alignment.TopStart).padding(top = 2.dp, start = 4.dp))
                        if (cc.ne.isNotEmpty()) CornerLabel(cc.ne, ink, Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 4.dp))
                        if (cc.sw.isNotEmpty()) CornerLabel(cc.sw, ink, Modifier.align(Alignment.BottomStart).padding(bottom = 1.dp, start = 4.dp))
                        if (cc.se.isNotEmpty()) CornerLabel(cc.se, ink, Modifier.align(Alignment.BottomEnd).padding(bottom = 1.dp, end = 4.dp))
                        if (cc.s.isNotEmpty()) CornerLabel(cc.s, ink, Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp))
                        if (cc.n.isNotEmpty()) CornerLabel(cc.n, ink, Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
                        if (cc.w.isNotEmpty()) CornerLabel(cc.w, ink, Modifier.align(Alignment.CenterStart).padding(start = 4.dp))
                        if (cc.e.isNotEmpty()) CornerLabel(cc.e, ink, Modifier.align(Alignment.CenterEnd).padding(end = 4.dp))
                    }
                    if (!KeyboardPrefs.corners && !special && k.alts.isNotEmpty() && KeyboardPrefs.longPressSymbols && !small && k.alts.first().length == 1 && k.alts.first()[0].isDigit()) {
                        Text(k.alts.first(), color = th.text.copy(alpha = .75f), fontSize = 11.sp, modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 5.dp))
                    }
                    // the number pad's 1, 2 and 3: a tiny icon in the lower left says what holding the key opens (clipboard, authenticator, passwords)
                    if (KeyboardPrefs.numPadTools && k.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && (k.label == "1" || k.label == "2" || k.label == "3")) {
                        val hint = toolIcon(th, when (k.label) { "1" -> "clip"; "2" -> "auth"; else -> "vault" })
                        Icon(hint, null, tint = th.text.copy(alpha = .45f), modifier = Modifier.align(Alignment.BottomStart).padding(start = 7.dp, bottom = 5.dp).size(13.dp))
                    }
                    // 7, 8 and 9: small arrows say where a slide moves the cursor (7 left, 9 right, 8 up and down)
                    if (k.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && k.label in setOf("7", "8", "9")) {
                        val tint = th.text.copy(alpha = .45f)
                        when (k.label) {
                            "7" -> Icon(kbIcon(th, "ArrowBack"), null, tint = tint, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp).size(13.dp))
                            "9" -> Icon(kbIcon(th, "ArrowForward"), null, tint = tint, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(13.dp))
                            else -> {
                                Icon(kbIcon(th, "ArrowUpward"), null, tint = tint, modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp).size(11.dp))
                                Icon(kbIcon(th, "ArrowDownward"), null, tint = tint, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(11.dp))
                            }
                        }
                    }
                    // 4 and 5: what a hold types, small in the lower left (the comma and the decimal point, for amounts with cents)
                    if (k.kind == KeyKind.CHAR && (st.numpad || st.forceLayout == "numpad") && (k.label == "4" || k.label == "5")) {
                        Text(if (k.label == "4") "," else ".", color = th.text.copy(alpha = .55f), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(start = 9.dp, bottom = 2.dp))
                    }
                    // Ctrl, Alt or Win waiting (or held): each letter says what that chord will do or type (Win+L: lock, Alt+S: ß)
                    if (k.kind == KeyKind.CHAR && !small && k.label.length == 1 && (st.ctrl > 0 || st.alt > 0 || st.win > 0)) chordHint(st, k.label[0])?.let { h ->
                        val ic = chordIcon(st, k.label[0])
                        if (ic != null) Icon(ic, null, tint = th.accent, modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.dp).size(15.dp))
                        else Text(h, color = th.accent, fontSize = if (h.length > 2) 9.sp else 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1, modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.dp))
                    }
                    // a small icon above the comma or the period says what its long press does
                    if ((k.kind == KeyKind.COMMA || k.kind == KeyKind.PERIOD) && !small) HoldHint(th, k.kind, st.listening)
                    Text(k.label, color = fg, fontSize = if (small) (if (th.samsung) 24.sp else (fs.value * .82f).sp) else fs, maxLines = 1)
                }
            }
        }
    }
}

/** The left edge of a key's pop-up: one entry is centred on the key; with more, the first stands right above the key (the default pick under the finger), the rest follow to the right (moved left at the screen's edge). */
private fun popupLeft(rect: Rect, count: Int, rootW: Float, w: Float): Float {
    val total = count * w
    val start = if (count <= 1) rect.center.x - total / 2f else rect.center.x - w / 2f
    return start.coerceIn(0f, (rootW - total).coerceAtLeast(0f))
}

/** The width of one entry of a pop-up in px ([dp] is one dp in px): a single word (what a hold does) is as wide as the word; many entries share the keyboard's width. */
private fun popupCellW(alts: List<String>, rootW: Float, dp: Float): Float =
    if (alts.size == 1 && alts[0].length > 2) (alts[0].length * 9f + 24f).coerceAtMost(220f) * dp
    else minOf(POPUP_W * dp, rootW * .96f / alts.size.coerceAtLeast(1))

/** The fill, border and 3D edge of a key, per theme; pressed keys take a tint of the accent. */
private fun Modifier.keyLook(th: KbTheme, color: Color, pressed: Boolean, shape: RoundedCornerShape): Modifier {
    val c = color
    return if (th.bevel) this.drawBehind {
        val s = 2.dp.toPx(); val w = size.width; val h = size.height
        drawRect(c)
        val hi = if (pressed) Color(0xFF808080) else Color.White; val lo = if (pressed) Color.White else Color(0xFF808080)
        drawRect(hi, Offset.Zero, Size(w, s)); drawRect(hi, Offset.Zero, Size(s, h))
        drawRect(lo, Offset(0f, h - s), Size(w, s)); drawRect(lo, Offset(w - s, 0f), Size(s, h))
        drawRect(Color.Black, Offset(0f, h - 1.dp.toPx()), Size(w, 1.dp.toPx())); drawRect(Color.Black, Offset(w - 1.dp.toPx(), 0f), Size(1.dp.toPx(), h))
    } else this.clip(shape).background(c, shape)
        .then(if (th.border != Color.Transparent) Modifier.border(1.dp, th.border, shape) else Modifier)
}

private fun Modifier.keyboardBoard(th: KbTheme): Modifier =
    if (!th.ios) background(th.bg)
    // iOS: the frosted panel with round top corners and a thin light line along its top edge; what is behind shows through a little
    else clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(th.bg).drawBehind {
        drawLine(if (th.bg.red < .3f) Color.White.copy(alpha = .15f) else Color.White.copy(alpha = .7f), Offset(26.dp.toPx(), .5f), Offset(size.width - 26.dp.toPx(), .5f), 1.dp.toPx())
    }

/** The RGB colour effect of the whole keyboard: a soft rainbow that turns slowly behind the keys. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.RgbWash() {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "rgbWash")
    val h by t.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween((18000 * 100 / KeyboardPrefs.rgbSpeed.coerceIn(25, 300)), easing = androidx.compose.animation.core.LinearEasing)), label = "hue")
    Box(Modifier.matchParentSize().drawBehind {
        drawRect(androidx.compose.ui.graphics.Brush.linearGradient(List(5) { Color.hsv(((h + it * 72f) % 360f + 360f) % 360f, .8f, 1f).copy(alpha = .35f) }))
    })
}

/** Unexpected Keyboard's icon font, for the functions written on the corners of the keys. */
private val kbIconFont = androidx.compose.ui.text.font.FontFamily(androidx.compose.ui.text.font.Font(com.umutk.pulse.R.font.kb_special))

/** A picture read at no more than [max] pixels across (a camera photo at full size made the keyboard slow to open and heavy in memory). */
internal fun kbDecode(path: String, max: Int): android.graphics.Bitmap? {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, o)
    var sample = 1
    while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= max) sample *= 2
    return android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
}

/** What is behind the space bar: a picture (dimmed) and a small figure (an emoji) walking from one end to the other. Nothing in smooth mode. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.SpaceDeco() {
    if (KeyboardPrefs.calm) return
    val pic = KeyboardPrefs.spacePic
    if (pic.isNotEmpty()) {
        val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pic) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { kbDecode(pic, 600)?.asImageBitmap() }.getOrNull() }
        }
        img?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize().clip(RoundedCornerShape(6.dp)).graphicsLayer { alpha = .55f }, contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
    }
    val walker = KeyboardPrefs.spaceWalker
    val walkerPic = KeyboardPrefs.spaceWalkerPic
    if (walker.isNotEmpty() || walkerPic.isNotEmpty()) {
        val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "walker")
        // one round trip: out along the bar, then back; the figure is turned toward the way it goes
        val ph by t.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(18000, easing = androidx.compose.animation.core.LinearEasing), androidx.compose.animation.core.RepeatMode.Restart), label = "walkerX")
        val x = if (ph < .5f) ph * 2f else 2f - ph * 2f
        val right = ph < .5f
        // most emoji look to the left; a few look to the right (and a picture of the person's own is taken to look to the right); "turn round" in the settings sets it straight
        val looksRight = walkerPic.isNotEmpty() || walker in setOf("🦖", "🐌", "🚀")
        val flip = (right != looksRight) != KeyboardPrefs.spaceFlip
        val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, walkerPic) {
            value = if (walkerPic.isEmpty()) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { kbDecode(walkerPic, 96)?.asImageBitmap() }.getOrNull() }
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize()) {
            val w = maxWidth
            val mod = Modifier.align(Alignment.BottomStart).graphicsLayer { translationX = (w.toPx() - 22.dp.toPx()) * x; translationY = -2.dp.toPx(); scaleX = if (flip) -1f else 1f }
            if (walkerPic.isNotEmpty()) img?.let { androidx.compose.foundation.Image(it, null, mod.size(20.dp)) }
            else Text(walker, fontSize = 15.sp, modifier = mod)
        }
    }
}

/** A picture on one key cap, dimmed so the letter stays readable. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.CapPicture(path: String, radius: Int) {
    val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { kbDecode(path, 160)?.asImageBitmap() }.getOrNull() }
    }
    img?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize().clip(RoundedCornerShape(radius.dp)).graphicsLayer { alpha = .8f }, contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
}

/** The keyboard's picture behind the keys, darkened by [dim] percent (static: the first frame of a GIF). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.KbPicture(path: String, dim: Int) {
    if (path.isEmpty()) return
    val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { kbDecode(path, 1280)?.asImageBitmap() }.getOrNull() }
    }
    img?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
    if (img != null) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = dim.coerceIn(0, 100) / 100f)))
}

// ---- the pop-up over a pressed key -----------------------------------------------------------------------------------------------------------------

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PressFx(th: KbTheme, st: KbState) {
    val kind = KeyboardPrefs.pressFxNow
    if (kind <= 0 || st.bursts.isEmpty()) return
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.nanoTime() / 1_000_000) }
    val dur = KeyboardEffects.pressMs(kind)
    // one frame after another while an effect is under way; the finished ones leave the list
    LaunchedEffect(Unit) {
        while (st.bursts.isNotEmpty()) {
            androidx.compose.runtime.withFrameNanos { now = it / 1_000_000 }
            st.bursts.removeAll { now - it.t0 > dur }
        }
    }
    // the keys' places are taken in the window's coordinates: they are brought into this layer's own (the same in the keyboard, moved and scaled in the settings' preview)
    var coords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    Canvas(Modifier.matchParentSize().onGloballyPositioned { coords = it }) {
        val c = coords
        fun local(r: Rect): Rect = if (c == null || !c.isAttached) r else { val root = c.findRootCoordinates(); Rect(c.localPositionOf(root, r.topLeft), c.localPositionOf(root, r.bottomRight)) }
        with(KeyboardEffects) { st.bursts.forEach { b -> drawPress(kind, local(b.rect), ((now - b.t0) / dur).coerceIn(0f, 1f), KeyboardEffects.fxTint(KeyboardPrefs.fxColor, th.accent, b.t0.toInt()), b.t0.toInt()) } }
    }
}

@Composable
private fun Preview(th: KbTheme, st: KbState) {
    val p = st.preview ?: return
    val shape = RoundedCornerShape((th.radius + 4).dp)
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val pop = remember(p.rect, p.alts.isEmpty()) { Animatable(if (KeyboardPrefs.animOn) .75f else 1f) }
    LaunchedEffect(p.rect, p.alts.isEmpty()) { pop.animateTo(1f, tween(110)) }
    if (p.alts.isEmpty()) {
        val w = with(dens) { maxOf(p.rect.width, 52.dp.toPx()) }; val h = p.rect.height * 1.15f
        val x = (p.rect.center.x - w / 2f).coerceIn(0f, (st.rootW - w).coerceAtLeast(0f)); val y = (p.rect.top - h - 2f).coerceAtLeast(0f)
        Box(Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.size(with(dens) { w.toDp() }, with(dens) { h.toDp() }).clip(shape).background(th.popup, shape), contentAlignment = Alignment.Center) {
            Text(p.label, color = th.text, fontSize = 30.sp, maxLines = 1)
        }
    } else {
        // many entries (accents and element symbols) share the width of the keyboard
        // one word (what a hold or a corner swipe will do: "Clipboard", "Esc"): the bubble is as wide as the word
        val w = popupCellW(p.alts, st.rootW, dens.density)
        val left = popupLeft(p.rect, p.alts.size, st.rootW, w); val y = (p.rect.top - p.rect.height * 1.15f - 2f).coerceAtLeast(0f)
        Row(Modifier.offset { IntOffset(left.roundToInt(), y.roundToInt()) }.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.height(with(dens) { (p.rect.height * 1.15f).toDp() }).clip(shape).background(th.popup, shape)) {
            p.alts.forEachIndexed { i, s ->
                Box(Modifier.width(with(dens) { w.toDp() }).fillMaxSize().background(if (i == p.sel) th.accent else Color.Transparent), contentAlignment = Alignment.Center) {
                    Text(s, color = if (i == p.sel) th.onAccent else th.text, fontSize = if (s.length > 2) 15.sp else if (w >= with(dens) { 40.dp.toPx() } || s.length == 1 && w >= with(dens) { 26.dp.toPx() }) 22.sp else 15.sp, maxLines = 1)
                }
            }
        }
    }
}

// ---- panels ----------------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun GifSearchButton(th: KbTheme, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.padding(end = 6.dp).size(width = 42.dp, height = 32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) th.accent else th.special)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("GIF", color = if (selected) th.onAccent else th.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmojiPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp, split: Boolean = false) {
    val ctx = LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { st.artKeys = false } }
    // every emoji of Unicode and the kaomoji, read once from the app
    val all by androidx.compose.runtime.produceState(emptyList<EmojiItem>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { EmojiData.load(ctx) } }
    // 0 recent, 1..9 the nine groups, 10 kaomoji
    // the recent list shown stays as it was when the panel opened, so the emojis do not jump while tapping; it updates on the next open
    val shownRecents = remember { st.recents }
    // the category (the bar above the keyboard holds the icons) lives in the state, so the bar and the pages agree
    val tab = st.emojiTab
    val q = st.emojiQuery
    val fams by androidx.compose.runtime.produceState(emptyList<KeyboardSymbols.Family>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KeyboardSymbols.load(ctx) } }
    var g by remember { mutableStateOf(0) }
    var sub by remember { mutableStateOf(0) }
    // the emoji whose five skin tones are on offer (long press); the strip takes the place of the search box
    var toneBase by remember { mutableStateOf<String?>(null) }
    val dens = androidx.compose.ui.platform.LocalDensity.current
    // the same height as the keys, so the keyboard does not shrink; the search needs the keys under it and is taller
    if (st.artKeys && !split && q == null && tab == 11) { ArtKeysMode(th, st, act, keyH); return }
    val fixed = if (q == null && st.keysH > 0) Modifier.height(with(dens) { st.keysH.toDp() }) else Modifier
    val dismissEmojiPull = remember(act, dens) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            private var pulled = 0f
            private var dismissed = false

            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && available.y < 0f) {
                    pulled = 0f
                    dismissed = false
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && available.y > 0f) {
                    pulled += available.y
                    if (pulled >= with(dens) { 72.dp.toPx() } && !dismissed) {
                        dismissed = true
                        act.hide()
                    }
                } else if (available.y < 0f) {
                    pulled = 0f
                    dismissed = false
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                pulled = 0f
                dismissed = false
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    Column(Modifier.fillMaxWidth().then(fixed).nestedScroll(dismissEmojiPull)) {
        // on the symbol page the families sit above the search, where the thumb reaches them
        if (q == null && tab == 11 && !th.ios) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            fams.forEachIndexed { i, f ->
                Box(Modifier.size(width = 44.dp, height = 36.dp).clickable { g = i; sub = 0 }, contentAlignment = Alignment.Center) {
                    Icon(familyIcon(f.id), tr(f.en, f.tr), tint = if (i == g) th.text else th.sub, modifier = Modifier.size(22.dp))
                    if (i == g) Box(Modifier.align(Alignment.BottomCenter).width(22.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(th.text))
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            if (q != null) {
                // search: the box takes the place of the tabs; the keys below type into it
                Box(Modifier.size(40.dp).clickable { st.emojiQuery = null; st.gifSearch = false }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "ArrowBack"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
                Row(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(16.dp)).background(th.special).padding(horizontal = if (th.ios) 10.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(kbIcon(th, "Search"), null, tint = th.sub, modifier = Modifier.size(if (th.ios) 17.dp else 18.dp))
                    Text(
                        if (q.isNotEmpty()) q else if (st.gifSearch) "" else tr("Search emoji, kaomoji, symbols", "Emoji, kaomoji, sembol ara"),
                        color = if (q.isEmpty()) th.sub else th.text,
                        fontSize = if (th.ios) 14.sp else 15.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(start = if (th.ios) 6.dp else 8.dp),
                    )
                }
                GifSearchButton(th, st.gifSearch) { st.gifSearch = true; st.emojiQuery = "" }
            } else if (toneBase != null) {
                val base = toneBase!!
                Row(Modifier.weight(1f).height(36.dp).padding(horizontal = 6.dp).clip(RoundedCornerShape(10.dp)).background(th.special), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    (listOf(-1) + (0..4)).forEach { i ->
                        val e = if (i < 0) base else EmojiTone.toned(base, i)
                        Box(Modifier.size(38.dp).clickable { EmojiTone.choose(ctx, base, i); act.emoji(e); toneBase = null }, contentAlignment = Alignment.Center) { Text(e, fontSize = 24.sp, color = th.text) }
                    }
                    Box(Modifier.size(34.dp).clickable { toneBase = null }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Close"), null, tint = th.sub, modifier = Modifier.size(18.dp)) }
                }
            } else if (th.samsung) {
                // the Samsung look: the search glass, a thin divider, then the categories in one row (the round tabs are in the bar above)
                Box(Modifier.size(40.dp).clickable { st.gifSearch = false; st.emojiQuery = "" }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Search"), null, tint = th.text, modifier = Modifier.size(24.dp)) }
                Box(Modifier.width(1.dp).height(24.dp).background(th.sub.copy(alpha = .5f)))
                Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    (0..9).forEach { i ->
                        Box(Modifier.width(44.dp).fillMaxHeight().clickable { st.emojiTab = i }, contentAlignment = Alignment.Center) {
                            Icon(emojiTabIcons[i], null, tint = if (i == st.emojiTab) th.accent else th.text, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            } else {
                // the search box on top, like the phone's own emoji page; the category bar sits at the bottom
                Row(Modifier.weight(1f).height(36.dp).padding(horizontal = 6.dp).clip(RoundedCornerShape(10.dp)).background(th.special).clickable { st.gifSearch = st.emojiTab == 12; st.emojiQuery = "" }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(kbIcon(th, "Search"), null, tint = th.sub, modifier = Modifier.size(20.dp))
                    if (st.emojiTab == 12) {
                        Text("GIF", color = th.sub, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                    } else {
                        Text(tr("Search emojis", "Emoji ara"), color = th.sub, fontSize = 16.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        if (th.ios) IosEmojiCategories(th, st)
        if (th.ios && q == null && tab == 11) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            fams.forEachIndexed { i, f ->
                Box(Modifier.size(width = 44.dp, height = 36.dp).clickable { g = i; sub = 0 }, contentAlignment = Alignment.Center) {
                    Icon(familyIcon(f.id), tr(f.en, f.tr), tint = if (i == g) th.text else th.sub, modifier = Modifier.size(22.dp))
                    if (i == g) Box(Modifier.align(Alignment.BottomCenter).width(22.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(th.text))
                }
            }
        }
        if (q != null && st.gifSearch) {
            GifStrip(th, act, q)
            if (!split) KeysPanel(th, st, act, keyH)
        } else if (q != null) {
            val found = remember(q, all, fams) {
                (KeyboardSymbols.search(fams, q).map { EmojiItem(it.ch, 11, it.name) } + EmojiData.search(all, q)).distinctBy { it.e }
            }
            LazyVerticalGrid(GridCells.Adaptive(44.dp), Modifier.fillMaxWidth().height(48.dp)) {
                items(found) { it2 -> EmojiCell(it2, th, act) }
            }
            if (!split) KeysPanel(th, st, act, keyH)
        } else {
            val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = EMOJI_ORDER.indexOf(tab).coerceAtLeast(0)) { EMOJI_ORDER.size }
            // the tab follows the page only once it has settled: following it mid-swipe restarted the scroll and left the pages half way
            LaunchedEffect(tab) { val p = EMOJI_ORDER.indexOf(tab); if (p >= 0 && pager.settledPage != p) pager.animateScrollToPage(p) }
            LaunchedEffect(pager.settledPage) { st.emojiTab = EMOJI_ORDER[pager.settledPage] }
            androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), userScrollEnabled = EMOJI_ORDER[pager.settledPage] != 11) { pg ->
                val page = EMOJI_ORDER[pg]
                if (page == 11) { SymbolPage(th, act, st, fams, g, sub) { sub = it }; return@HorizontalPager }
                if (page == 12) { GifGrid(th, act); return@HorizontalPager }
                // the recent page: exactly five full rows, one cell each (a long kaomoji is written smaller in its cell instead of taking the room of three);
                // what cannot be seen (an invisible sign, an emoji this phone has no picture for) is left out, and when there are fewer recent ones than cells
                // the rows are filled with the first smileys, so no row is short or empty
                if (page == 0) {
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                        val cols = (maxWidth / 44.dp).toInt().coerceAtLeast(4)
                        val cellW = maxWidth / cols
                        val cellH = maxHeight / 5
                        val cells = cols * 5
                        val shownCells = remember(shownRecents, all, cols) {
                            val rec = shownRecents.filter { emojiVisible(it) }.distinctBy { it.replace("\uFE0F", "") }
                                .map { e -> all.firstOrNull { it.e == e } ?: EmojiItem(e, if (graphemes(e) > 1) 10 else 0, "") }
                            val fill = if (rec.size < cells) all.filter { it.group == 0 && rec.none { r -> r.e == it.e } }.take(cells - rec.size) else emptyList()
                            (rec + fill).take(cells)
                        }
                        LazyVerticalGrid(GridCells.Fixed(cols), Modifier.fillMaxSize(), userScrollEnabled = false) {
                            items(shownCells) { e -> EmojiCell(e, th, act, cellH = cellH, cellW = cellW) }
                        }
                    }
                    return@HorizontalPager
                }
                val list = if (page == 10) all.filter { it.group >= 10 } else all.filter { it.group == page - 1 }
                LazyVerticalGrid(GridCells.Adaptive(if (page == 10) 92.dp else 44.dp), Modifier.fillMaxSize()) {
                    items(list) { it2 -> EmojiCell(it2, th, act, tones = page != 0 && page != 10, onTones = { e -> toneBase = e }) }
                }
            }
            // the Samsung look: no bottom row; a round delete key floats over the lower right corner of the emojis
            if (th.samsung) Row(Modifier.fillMaxWidth().height(0.dp)) {
                Spacer(Modifier.weight(1f))
                Box(Modifier.requiredSize(54.dp).offset(x = (-12).dp, y = (-72).dp).clip(CircleShape).background(th.special.copy(alpha = .94f)).clickable { act.backspace() }, contentAlignment = Alignment.Center) {
                    Icon(kbIcon(th, "Backspace"), null, tint = th.text, modifier = Modifier.size(24.dp))
                }
            }
            // the bottom row sits a notch higher (the thumb reaches it), with a space bar between "abc" and the delete key
            if (!th.samsung) Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).height(keyH * .8f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(56.dp).fillMaxHeight().clickable { act.page(0) }, contentAlignment = Alignment.Center) { Text("abc", color = th.text, fontSize = 17.sp) }
                // the space bar is there but unseen until it is pressed (it types the invisible "ㅤ", U+3164); the delete key stands higher, its foot level with the top of the space bar
                val spaceSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val spaceDown by spaceSrc.collectIsPressedAsState()
                Box(Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 5.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                    .background(if (spaceDown) th.special else Color.Transparent).clickable(spaceSrc, null) { act.typeRaw("\u3164") })
                Box(Modifier.width(56.dp).fillMaxHeight().offset(y = -(keyH * .4f)).clickable { act.backspace() }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Backspace"), null, tint = th.text, modifier = Modifier.size(26.dp)) }
            }
        }
    }
}

private fun familyIcon(id: String): ImageVector = when (id) {
    "Patterns" -> Icons.Rounded.AutoFixHigh; "Flowers" -> Icons.Rounded.LocalFlorist; "Hearts" -> Icons.Rounded.Favorite; "Stars" -> Icons.Rounded.AutoAwesome
    "Cute" -> Icons.Rounded.EmojiEmotions; "Moon and sky" -> Icons.Rounded.NightsStay; "Lines" -> Icons.Rounded.HorizontalRule; "Brackets" -> Icons.Rounded.DataArray
    "Arrows" -> Icons.Rounded.NorthEast; "Shapes" -> Icons.Rounded.Category; "Music" -> Icons.Rounded.MusicNote; "Symbols" -> Icons.Rounded.EmojiSymbols
    "Numbers" -> Icons.Rounded.Pin; "Punctuation" -> Icons.Rounded.FormatQuote; "Currency" -> Icons.Rounded.AttachMoney; "Math" -> Icons.Rounded.Functions
    "Cuneiform" -> Icons.Rounded.Edit; "Hieroglyphs" -> Icons.Rounded.Visibility; "Special" -> Icons.Rounded.Stars; "TextArt" -> Icons.Rounded.TextFields
    else -> Icons.Rounded.Apps
}

/**
 * The "Text and art" page: a box for your own text, with every style of it below (a tap types it into the app's field), the picture-to-ASCII
 * tool, and the ASCII pictures, each drawn whole.
 */
@Composable
private fun TextAndArtPage(entries: List<Sign>, th: KbTheme, st: KbState, act: KbActions) {
    val ctx = LocalContext.current
    // the keys of this keyboard write the text (the app's field is not touched), so the box only shows it
    val typed = st.artIn
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600
    val styles = remember(typed) { FancyText.all(typed.ifBlank { "Hi test" }) }
    // the last thing copied is named for a moment, so a tap is seen
    var copied by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(copied) { if (copied != null) { delay(1200); copied = null } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            if (typed.isEmpty()) tr("Type your text", "Metninizi yazın") else typed + "▏",
            color = if (typed.isEmpty()) th.sub else th.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(th.special)
                .clickable(enabled = narrow) { st.artKeys = true }.padding(10.dp),
        )
        Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
            if (copied != null) Text(tr("Added", "Eklendi"), color = th.sub, fontSize = 12.sp)
        }
        styles.forEach { (name, s) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(th.special).clickable { act.insertArt(s); copied = s }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s, color = th.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
                Text(name, color = th.sub, fontSize = 10.sp, maxLines = 1)
            }
        }
        // the picture tool is its own screen: it copies the result, and the text box keeps what you typed
        Text(
            tr("Picture to ASCII", "Resimden ASCII"), color = th.text, fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, th.sub, RoundedCornerShape(10.dp))
                .clickable { ctx.startActivity(android.content.Intent(ctx, com.umutk.pulse.extras.keyboard.AsciiMakerActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .padding(10.dp),
        )
        // the ASCII pictures: two to a line, each drawn whole, with no box around it
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val half = (maxWidth - 6.dp) / 2
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entries.filter { it.name.startsWith("ascii art") }.forEach { sg ->
                    val art = sg.ch.replace("⏎", "\n")
                    AsciiArtCell(art, th, Modifier.width(half)) { act.insertArt(art); copied = art }
                }
            }
        }
    }
}

/** The text-and-art page with the keys: the box on top, the styles of the text as one line to scroll, and the keys, which write into the box. */
@Composable
private fun ArtKeysMode(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) { st.artOn = true; onDispose { st.artOn = false } }
    val typed = st.artIn
    val styles = remember(typed) { FancyText.all(typed.ifBlank { "Hi test" }) }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { st.artKeys = false }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "ArrowBack"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
            Text(
                if (typed.isEmpty()) tr("Type your text", "Metninizi yazın") else typed + "▏",
                color = if (typed.isEmpty()) th.sub else th.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp).clip(RoundedCornerShape(10.dp)).background(th.special).padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            styles.forEach { (_, s) ->
                Text(s, color = th.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(th.special).clickable { act.insertArt(s) }.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
        KeysPanel(th, st, act, keyH)
    }
}

/** Puts [s] on the clipboard, so it can be pasted into any app. */
private fun copyArt(ctx: android.content.Context, s: String) {
    runCatching { (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Pulse", s)) }
}

/**
 * One ASCII picture, whole: the monospace text is measured and set to the largest size that fits the cell's width, so the
 * picture keeps its shape and is never cut off. A tap copies the picture.
 */
@Composable
private fun AsciiArtCell(text: String, th: KbTheme, modifier: Modifier, onCopy: () -> Unit) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val base = 12f
    val lines = text.count { it == '\n' } + 1
    BoxWithConstraints(modifier.clickable { onCopy() }.padding(2.dp)) {
        val style = androidx.compose.ui.text.TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = base.sp, lineHeight = (base * 1.1f).sp, color = th.text)
        val widthPx = measurer.measure(text, style).size.width.toFloat()
        val maxPx = with(density) { maxWidth.toPx() }
        val size = if (widthPx > 0f) (base * maxPx / widthPx * .96f).coerceIn(4f, 22f) else base
        Text(
            text,
            style = style.copy(fontSize = size.sp, lineHeight = (size * 1.1f).sp),
            softWrap = false,
            maxLines = lines,
            overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** The symbol tab: a row of icons for the families, a row of sub-categories when the family has some, and the signs; the search above finds a sign by its Unicode name. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SymbolPage(th: KbTheme, act: KbActions, st: KbState, fams: List<KeyboardSymbols.Family>, g: Int, sub: Int, onSub: (Int) -> Unit) {
    val fam = fams.getOrNull(g)
    val subsAll = fam?.subs.orEmpty()
    // a swipe sideways moves between the sub-categories of this family only (it does not leave for the neighbouring top category)
    Column(Modifier.fillMaxSize().pointerInput(g, sub, subsAll.size) {
        var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragCancel = { dx = 0f }, onDragEnd = {
            if (kotlin.math.abs(dx) > 90f) onSub((sub + if (dx < 0) 1 else -1).coerceIn(0, (subsAll.size - 1).coerceAtLeast(0)))
            dx = 0f
        }) { _, d -> dx += d }
    }) {
        val subs = fam?.subs.orEmpty()
        if (subs.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            subs.forEachIndexed { i, (name, _) ->
                Text(KeyboardSymbols.subName(name), color = if (i == sub) th.text else th.sub, fontSize = 13.sp, fontWeight = if (i == sub) FontWeight.Medium else FontWeight.Normal,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (i == sub) th.special else Color.Transparent).clickable { onSub(i) }.padding(horizontal = 12.dp, vertical = 5.dp))
            }
        }
        // the presets vary in length: each one takes just its own width, so two or three share a line
        val textArt = fam?.id == "TextArt" || (fam?.id == "Patterns" && subs.getOrNull(sub)?.first == "Text and art")
        val wide = fam?.id == "Patterns" || textArt
        // the text and art page: your own text in every style, the picture-to-ASCII tool, then the ASCII pictures
        // the keys type into the text box only while this page is the one on screen (a neighbouring page is composed too)
        // only the art page itself switches it: a neighbouring page (composed too) leaves it alone, so it can not turn it off
        androidx.compose.runtime.DisposableEffect(textArt, st.emojiTab, st.panel) {
            val on = textArt && st.emojiTab == 11 && st.panel == "emoji"
            if (on) st.artOn = true
            onDispose { if (on) st.artOn = false }
        }
        if (textArt) TextAndArtPage(subs.getOrNull(sub)?.second.orEmpty(), th, st, act)
        else if (wide) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            // a long preset is shrunk to the width of the keyboard, so every one shows whole
            val room = maxWidth - 12.dp
            androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                subs.getOrNull(sub)?.second.orEmpty().forEach { sg ->
                    val n = sg.ch.length
                    val fs = when { n > 44 -> 9.sp; n > 36 -> 10.sp; n > 28 -> 11.sp; n > 22 -> 12.sp; else -> 14.sp }
                    Text(sg.ch, fontSize = fs, color = th.text, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, modifier = Modifier.widthIn(max = room).clip(RoundedCornerShape(10.dp)).background(th.special).clickable { act.emoji(sg.ch) }.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
        } else Column(Modifier.fillMaxSize()) {
            // a sign that has others of its kind (another weight, colour or direction) carries a small dot; held, the variants show above the grid
            val varMap = remember(fam?.id) { fam?.let { KeyboardSymbols.variants(it) } ?: emptyMap() }
            var picked by remember(sub) { mutableStateOf<List<String>?>(null) }
            picked?.let { vs ->
                Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 6.dp).clip(RoundedCornerShape(10.dp)).background(th.special), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        vs.forEach { v -> Box(Modifier.size(40.dp).clickable { act.emoji(v); picked = null }, contentAlignment = Alignment.Center) { Text(v, fontSize = 22.sp, color = th.text, maxLines = 1, softWrap = false) } }
                    }
                    Box(Modifier.size(34.dp).clickable { picked = null }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Close"), null, tint = th.sub, modifier = Modifier.size(18.dp)) }
                }
            }
            LazyVerticalGrid(GridCells.Adaptive(48.dp), Modifier.fillMaxSize()) {
                items(subs.getOrNull(sub)?.second.orEmpty()) { sg ->
                    val vs = varMap[KeyboardSymbols.reduce(sg.name)]
                    Box(Modifier.height(44.dp).combinedClickable(onLongClick = if (vs != null) ({ picked = vs }) else null, onClick = { act.emoji(sg.ch) }), contentAlignment = Alignment.Center) {
                        Text(sg.ch, fontSize = 22.sp, color = th.text, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                        if (vs != null) Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 4.dp).size(4.dp).clip(RoundedCornerShape(50)).background(th.sub))
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun EmojiCell(it: EmojiItem, th: KbTheme, act: KbActions, tones: Boolean = false, onTones: (String) -> Unit = {}, cellH: androidx.compose.ui.unit.Dp = 44.dp, cellW: androidx.compose.ui.unit.Dp? = null) {
    val kao = it.group == 10 || graphemes(it.e) > 1
    val ctx = LocalContext.current
    // the tone chosen for this emoji before is the one shown (not on the recent page, which keeps what was sent)
    val shown = if (tones && !kao) EmojiTone.shown(ctx, it.e) else it.e
    val canTone = tones && !kao && EmojiTone.supports(it.e)
    Box(Modifier.height(cellH).combinedClickable(onLongClick = if (canTone) ({ onTones(it.e) }) else null, onClick = { act.emoji(shown) }), contentAlignment = Alignment.Center) {
        // in a cell of its own (the recent page) a long kaomoji is written small enough to fit the cell, and cut with an ellipsis past the smallest size
        val kaoSize = if (kao && cellW != null) (cellW.value * 1.7f / graphemes(shown).coerceAtLeast(1)).coerceIn(7f, 15f) else 15f
        Text(shown, fontSize = if (kao) kaoSize.sp else 26.sp, color = th.text, maxLines = 1, softWrap = false,
            overflow = if (cellW != null) TextOverflow.Ellipsis else TextOverflow.Clip, modifier = if (cellW != null) Modifier.padding(horizontal = 2.dp) else Modifier)
        // skin tones: a small dot says that holding the emoji shows its variants
        if (canTone) Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 3.dp).size(4.dp).clip(RoundedCornerShape(50)).background(th.sub))
    }
}

/** A recent item that shows something: not only invisible signs (the emoji page's blank space), and an emoji this phone's font can draw. */
private fun emojiVisible(e: String): Boolean {
    val seen = e.filter { ch -> ch != '\u3164' && ch != '\uFE0F' && !ch.isWhitespace() && Character.getType(ch) != Character.FORMAT.toInt() }
    if (seen.isEmpty()) return false
    if (graphemes(e) > 1 || android.os.Build.VERSION.SDK_INT < 23) return true
    return runCatching { android.graphics.Paint().hasGlyph(e) }.getOrDefault(true)
}

/** How many signs a person sees in [s] (an emoji with its tone or a family counts once). */
private fun graphemes(s: String): Int {
    val it = java.text.BreakIterator.getCharacterInstance(); it.setText(s)
    var n = 0; while (it.next() != java.text.BreakIterator.DONE) n++
    return n
}

private class MenuItem(val id: String, val icon: ImageVector, val label: String, val on: Boolean = false)

@Composable
private fun MenuPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ids = KeyboardPrefs.menuItems.split(',').filter { id -> ExtraKeys.menu.any { it.first == id } }
    val items = ids.map { id -> MenuItem(id, toolIcon(th, id), ExtraKeys.menu.first { it.first == id }.second, toolOn(id, st)) }
    Column(Modifier.fillMaxWidth().height(panelHeight(st, keyH)).background(th.menu)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxSize().padding(bottom = 38.dp)) {
                items(items) { m ->
                    Column(
                        Modifier.fillMaxWidth().height(keyH).clip(RoundedCornerShape(8.dp))
                            .background(th.menu)
                            .clickable { when (m.id) { "selectAll", "copy", "cut", "paste", "undo", "redo" -> act.edit(m.id); "emoji" -> act.emojiPanel(); "lang" -> act.lang(); else -> act.menu(m.id) } },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(m.icon, null, tint = if (m.on) th.sub else th.text, modifier = Modifier.size(24.dp))
                        Text(m.label, color = th.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp))
                    }
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd).padding(5.dp).size(30.dp).graphicsLayer { alpha = .58f }
                    .clip(CircleShape).background(th.special).clickable { st.panel = "menuEdit" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Edit, tr("Edit menu", "Menüyü düzenle"), tint = th.text, modifier = Modifier.size(17.dp)) }
        }
    }
}

@Composable
private fun MenuEditPanel(th: KbTheme, st: KbState, keyH: androidx.compose.ui.unit.Dp, bar: Boolean = false) {
    val ctx = LocalContext.current
    // the three-dot menu, or (bar) the row of tools the arrow at the left of the bar opens
    val source = if (bar) ExtraKeys.toolbar else ExtraKeys.menu
    val chosen = (if (bar) KeyboardPrefs.toolbarItems else KeyboardPrefs.menuItems).split(',').filter { id -> source.any { it.first == id } }
    val current by rememberUpdatedState(chosen)
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { (keyH * .54f).coerceAtLeast(34.dp).toPx() }

    fun apply(next: List<String>) {
        val selected = next.distinct().filter { id -> source.any { it.first == id } }
        val selectedSet = selected.toSet()
        if (bar) {
            // a tool sits in one place: taken onto the bar, it leaves the three-dot menu (the dots themselves stay at the bar's end)
            KeyboardPrefs.toolbarItems = (selected + (if ("menu" in KeyboardPrefs.toolbarItems.split(',') && "menu" !in selectedSet) listOf("menu") else emptyList())).joinToString(",")
            KeyboardPrefs.menuItems = KeyboardPrefs.menuItems.split(',').filter { it.isNotBlank() && it !in selectedSet }.joinToString(",")
            KeyboardPrefs.barEdited = true
        } else {
            KeyboardPrefs.menuItems = selected.joinToString(",")
            KeyboardPrefs.toolbarItems = KeyboardPrefs.toolbarItems.split(',').filter { it !in selectedSet }.joinToString(",")
        }
        KeyboardPrefs.save(ctx)
    }

    Column(Modifier.fillMaxWidth().height(panelHeight(st, keyH)).background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Close, tr("Close", "Kapat"), tint = th.sub, modifier = Modifier.size(20.dp).clickable { if (bar) { st.panel = "keys"; st.toolbar = true } else st.panel = "menu" })
            Text(if (bar) tr("Edit the arrow bar", "Ok çubuğunu düzenle") else tr("Edit three-dot menu", "Üç nokta menüsünü düzenle"), color = th.text, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1)
        }
        Column(
            Modifier.fillMaxWidth().heightIn(max = (keyH * 1.8f).coerceAtLeast(72.dp))
                .verticalScroll(rememberScrollState()).padding(horizontal = 5.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            chosen.forEachIndexed { index, id ->
                val def = source.first { it.first == id }
                Row(
                    Modifier.fillMaxWidth().height((keyH * .54f).coerceAtLeast(34.dp))
                        .graphicsLayer { translationY = if (dragId == id) dragOffset else 0f; alpha = if (dragId == id) .75f else 1f }
                        .clip(RoundedCornerShape(8.dp)).background(th.special).padding(horizontal = 7.dp)
                        .pointerInput(id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragId = id; dragOffset = 0f },
                                onDragEnd = { dragId = null; dragOffset = 0f },
                                onDragCancel = { dragId = null; dragOffset = 0f },
                            ) { change, delta ->
                                change.consume()
                                dragOffset += delta.y
                                val list = current
                                val at = list.indexOf(id)
                                if (dragOffset > rowHeightPx * .55f && at < list.lastIndex) {
                                    apply(list.toMutableList().also { it.add(at + 1, it.removeAt(at)) })
                                    dragOffset -= rowHeightPx
                                } else if (dragOffset < -rowHeightPx * .55f && at > 0) {
                                    apply(list.toMutableList().also { it.add(at - 1, it.removeAt(at)) })
                                    dragOffset += rowHeightPx
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${index + 1}", color = th.sub, fontSize = 11.sp, modifier = Modifier.width(22.dp))
                    Icon(toolIcon(th, id), null, tint = th.text, modifier = Modifier.size(18.dp))
                    Text(def.second, color = th.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Box(Modifier.size(30.dp).clickable(enabled = index > 0) { apply(chosen.toMutableList().also { it.add(index - 1, it.removeAt(index)) }) }, contentAlignment = Alignment.Center) {
                        Text("↑", color = if (index > 0) th.text else th.sub.copy(alpha = .35f), fontSize = 17.sp)
                    }
                    Box(Modifier.size(30.dp).clickable(enabled = index < chosen.lastIndex) { apply(chosen.toMutableList().also { it.add(index + 1, it.removeAt(index)) }) }, contentAlignment = Alignment.Center) {
                        Text("↓", color = if (index < chosen.lastIndex) th.text else th.sub.copy(alpha = .35f), fontSize = 17.sp)
                    }
                    Box(Modifier.size(30.dp).clickable { apply(chosen - id) }, contentAlignment = Alignment.Center) {
                        Text("−", color = th.text, fontSize = 18.sp)
                    }
                }
            }
        }
        val available = source.filter { (id, _) -> id !in chosen && !(bar && id == "menu") }
        LazyVerticalGrid(
            GridCells.Fixed(4),
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            items(available) { (id, label) ->
                Box(
                    Modifier.fillMaxWidth().height((keyH * .78f).coerceAtLeast(38.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { apply(chosen + id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(toolIcon(th, id), null, tint = th.sub.copy(alpha = .72f), modifier = Modifier.size(18.dp))
                        Text(label, color = th.sub.copy(alpha = .8f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(16.dp).clickable { apply(chosen + id) },
                        contentAlignment = Alignment.Center) { Text("+", color = th.text, fontSize = 12.sp, lineHeight = 12.sp) }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ClipPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctxForClip = LocalContext.current
    var sel by remember { mutableStateOf(setOf<Long>()) }
    val selecting = sel.isNotEmpty()
    val now = System.currentTimeMillis()
    // a long press on an item: pin it, make a shortcut of it, or pick it
    var menuFor by remember { mutableStateOf<ClipItem?>(null) }
    val naming = st.clipName
    if (naming != null) {
        val target = st.clipItems.firstOrNull { it.id == st.clipNameFor }
        Column(Modifier.fillMaxWidth().background(th.menu)) {
            Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Shortcut name", "Kısayol adı"), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(tr("Save", "Kaydet"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { act.clipShortcutSave() }.padding(8.dp))
                Text(tr("Cancel", "Vazgeç"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { act.clipShortcutCancel() }.padding(8.dp))
            }
            Row(Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 12.dp).clip(RoundedCornerShape(10.dp)).background(th.special).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (naming.isEmpty()) "\u258F" + tr("e.g. address", "örn. adres") else naming + "\u258F", color = if (naming.isEmpty()) th.sub else th.text, fontSize = 16.sp, maxLines = 1)
            }
            Text(target?.text.orEmpty().replace('\n', ' '), color = th.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            KeysPanel(th, st, act, keyH)
        }
        return
    }
    // the search closes with the panel
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { st.clipQuery = null } }
    val query = st.clipQuery
    val searching = query != null
    // the clipboard search: what holds the words typed (texts only; a picture never matches a word)
    val shown = remember(st.clipItems, query) {
        val q = query?.trim().orEmpty()
        if (q.isEmpty()) st.clipItems else st.clipItems.filter { (it.image == null || it.isFile) && it.text.contains(q, ignoreCase = true) }
    }
    Column(Modifier.fillMaxWidth().then(if (st.clipName != null || searching) Modifier else Modifier.height(panelHeight(st, keyH))).background(th.menu)) {
        val listMod = if (searching) Modifier.height(keyH * 2.4f) else Modifier.weight(1f)
        if (query != null) Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp, vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(th.special).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(kbIcon(th, "Search"), null, tint = th.sub, modifier = Modifier.size(20.dp))
            Text(if (query.isEmpty()) "\u258F" + tr("Search clipboard", "Panoda ara") else query + "\u258F", color = if (query.isEmpty()) th.sub else th.text, fontSize = 16.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Box(Modifier.size(36.dp).clickable { st.clipQuery = null }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Close"), null, tint = th.text, modifier = Modifier.size(20.dp)) }
        } else
        // the head: how many are kept, and either the clear / select-all buttons or the delete of the picked ones
        Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (selecting) "${sel.size} " + tr("selected", "seçili") else tr("Clipboard", "Pano") + " · ${st.clipItems.size}", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (selecting) {
                Text(tr("All", "Tümü"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { sel = st.clipItems.map { it.id }.toSet() }.padding(8.dp))
                // the picked ones pasted together, in the order they were copied (several photos, files or texts at once)
                Text(tr("Paste", "Yapıştır"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { act.pasteClips(st.clipItems.filter { it.id in sel }.sortedBy { it.time }); sel = emptySet() }.padding(8.dp))
                Text(tr("Delete", "Sil"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { act.clipDelete(sel); sel = emptySet() }.padding(8.dp))
                Text(tr("Cancel", "Vazgeç"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { sel = emptySet() }.padding(8.dp))
            } else {
                // the view of the items: list, two columns, or columns sized by the pictures
                Text(when (KeyboardPrefs.clipLayout) { "grid" -> "▦"; "photos" -> "▥"; else -> "☰" }, color = th.text, fontSize = 18.sp,
                    modifier = Modifier.clickable { KeyboardPrefs.clipLayout = when (KeyboardPrefs.clipLayout) { "list" -> "grid"; "grid" -> "photos"; else -> "list" }; KeyboardPrefs.save(ctxForClip) }.padding(8.dp))
                // the grid and photo layouts: one or two columns
                if (KeyboardPrefs.clipLayout != "list") Text(if (KeyboardPrefs.clipCols == 1) "▯" else "▯▯", color = th.text, fontSize = 16.sp,
                    modifier = Modifier.clickable { KeyboardPrefs.clipCols = if (KeyboardPrefs.clipCols == 1) 2 else 1; KeyboardPrefs.save(ctxForClip) }.padding(8.dp))
                if (st.clipItems.any { !it.pinned }) Text(tr("Clear unpinned", "Sabitlenmeyenleri temizle"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { act.clipClear() }.padding(8.dp))
                // the search, at the right end: a tap opens its box and the keys under the list
                Box(Modifier.size(40.dp).clickable { st.clipQuery = "" }, contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Search"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
            }
        }
        menuFor?.let { m ->
            Row(Modifier.fillMaxWidth().height(40.dp).background(th.special).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // the row's actions: the keyboard's own icon family (line icons in the Material and AMOLED themes), in a 42 dp touch target each
                Box(Modifier.clickable { act.clipPin(m.id); menuFor = null }.size(42.dp), contentAlignment = Alignment.Center) { Icon(kbIcon(th, "PushPin"), null, tint = if (m.pinned) th.accent else th.text, modifier = Modifier.size(22.dp).rotate(45f)) }
                if (m.image == null) Box(Modifier.clickable { act.clipShortcut(m.id); menuFor = null }.size(42.dp), contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Bolt"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
                Box(Modifier.clickable { sel = sel + m.id; menuFor = null }.size(42.dp), contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Check"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
                // save the text into Pulse's shared saves (the notes, CTS and the local AI see it too)
                if (m.image == null && m.text.isNotBlank()) Box(Modifier.clickable {
                    val text = m.text; menuFor = null
                    Thread { runCatching { com.umutk.pulse.extras.notes.PulseSaves.add(ctxForClip, text, "keyboard") } }.start()
                    android.widget.Toast.makeText(ctxForClip, tr("Saved", "Kaydedildi"), android.widget.Toast.LENGTH_SHORT).show()
                }.size(42.dp), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.BookmarkBorder, tr("Save", "Kaydet"), tint = th.text, modifier = Modifier.size(22.dp)) }
                // delete this one item (the same as the swipe, but with a button)
                Box(Modifier.clickable { act.clipDelete(setOf(m.id)); menuFor = null }.size(42.dp), contentAlignment = Alignment.Center) { Icon(kbIcon(th, "Delete"), null, tint = th.text, modifier = Modifier.size(22.dp)) }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text("✕", color = th.sub, fontSize = 16.sp, modifier = Modifier.clickable { menuFor = null }.padding(10.dp))
            }
        }
        if (shown.isEmpty() && searching) Box(listMod.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("—", color = th.sub, fontSize = 18.sp) }
        else if (st.clipItems.isEmpty()) Box(listMod.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(tr("Copied texts, pictures and files appear here", "Kopyalanan metin, resim ve dosyalar burada görünür"), color = th.sub, fontSize = 14.sp) }
        else if (KeyboardPrefs.clipLayout != "list") {
            val grid = KeyboardPrefs.clipLayout == "grid"
            val tile: @Composable (ClipItem) -> Unit = { it2 ->
                // the grid tiles slide like the list rows: to the right deletes (a pinned one asks a second slide), to the left pins or unpins
                var dx by remember(it2.id) { mutableFloatStateOf(0f) }
                var armed by remember(it2.id) { mutableStateOf(false) }
                LaunchedEffect(armed) { if (armed) { kotlinx.coroutines.delay(3000); armed = false } }
                val threshold = with(LocalDensity.current) { 70.dp.toPx() }
                // in the grid every tile is the same height (a picture is cropped to it), so no tile leaves an empty part under a shorter one
                Box(Modifier.fillMaxWidth().then(if (grid) Modifier.height(120.dp) else Modifier)) {
                    if (dx > 8f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(12.dp)).background(Color(0xFFD32F2F)), contentAlignment = Alignment.CenterStart) { Icon(kbIcon(th, "Delete"), null, tint = Color.White, modifier = Modifier.padding(start = 12.dp).size(22.dp)) }
                    if (dx < -8f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(12.dp)).background(th.accent), contentAlignment = Alignment.CenterEnd) { Icon(kbIcon(th, "PushPin"), null, tint = Color.White, modifier = Modifier.padding(end = 12.dp).size(22.dp).rotate(45f)) }
                    Box(Modifier.fillMaxWidth().then(if (grid) Modifier.fillMaxHeight() else Modifier).offset { androidx.compose.ui.unit.IntOffset(dx.roundToInt(), 0) }.clip(RoundedCornerShape(12.dp))
                        .background(if (it2.id in sel) th.special else th.key)
                        .then(if (armed) Modifier.border(2.dp, Color(0xFFD32F2F), RoundedCornerShape(12.dp)) else Modifier)
                        .pointerInput(it2.id, it2.pinned, armed) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dx > threshold) { if (it2.pinned && !armed) armed = true else act.clipDelete(setOf(it2.id)) }
                                    else if (dx < -threshold) act.clipPin(it2.id)
                                    dx = 0f
                                },
                                onDragCancel = { dx = 0f },
                            ) { change, drag -> change.consume(); dx += drag }
                        }
                        .combinedClickable(onClick = { if (selecting) sel = if (it2.id in sel) sel - it2.id else sel + it2.id else act.pasteClip(it2) }, onLongClick = { menuFor = it2 })) {
                        if (it2.image != null) ClipThumb(it2.image, if (grid) Modifier.fillMaxSize() else Modifier.fillMaxWidth(), full = true, crop = grid)
                        else Text(it2.text.take(400), color = th.text, fontSize = 14.sp, maxLines = if (KeyboardPrefs.clipLayout == "photos") 8 else 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 22.dp))
                        // the date and time it was copied, at the foot of the tile
                        Text(clipStamp(it2.time), color = if (it2.image != null) Color.White else th.sub, fontSize = 10.sp, maxLines = 1,
                            modifier = Modifier.align(Alignment.BottomStart).then(if (it2.image != null) Modifier.background(Color.Black.copy(alpha = .55f), RoundedCornerShape(topEnd = 6.dp)) else Modifier).padding(horizontal = 8.dp, vertical = 3.dp))
                        if (it2.pinned) Icon(kbIcon(th, "PushPin"), null, tint = th.accent, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp).rotate(45f))
                    }
                }
            }
            if (KeyboardPrefs.clipLayout == "photos") androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Fixed(KeyboardPrefs.clipCols), listMod.fillMaxWidth().padding(horizontal = 6.dp),
                verticalItemSpacing = 6.dp, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown, key = { it.id }) { tile(it) }
            } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Fixed(KeyboardPrefs.clipCols), listMod.fillMaxWidth().padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown, key = { it.id }) { tile(it) }
            }
        }
        else LazyColumn(listMod.fillMaxWidth()) {
            // pictures sit side by side in one row at the top, large and with nothing but the picture
            val pics = shown.filter { it.image != null }
            if (pics.isNotEmpty()) item(key = "pics") {
                androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(pics, key = { it.id }) { p ->
                        val bm by androidx.compose.runtime.produceState(KbThumbs.cached(p.image!!), p.image) {
                            if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbThumbs.load(p.image!!) }
                        }
                        // as wide as the picture's own shape at this height (kept between a narrow and a wide limit)
                        val ar = bm?.let { (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(.6f, 1.8f) } ?: 1f
                        Box(Modifier.height(130.dp).width(130.dp * ar).clip(RoundedCornerShape(12.dp)).background(th.key)
                            .then(if (p.id in sel) Modifier.border(2.dp, th.accent, RoundedCornerShape(12.dp)) else Modifier)
                            .combinedClickable(onClick = { if (selecting) sel = if (p.id in sel) sel - p.id else sel + p.id else act.pasteClip(p) }, onLongClick = { menuFor = p })) {
                            bm?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                            // a copied file (a zip, a document): its kind and its name; a video its first frame with the play mark
                            if (p.isFile) ClipFileMark(p.image!!, bm != null, Modifier.matchParentSize())
                            if (p.pinned) Icon(kbIcon(th, "PushPin"), null, tint = th.accent, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp).rotate(45f))
                        }
                    }
                }
            }
            // the copied texts under the pictures, two side by side by default (the column count of the clipboard's settings); one column keeps the roomy rows
            val cols = KeyboardPrefs.clipCols.coerceIn(1, 3)
            val textRow: @Composable (ClipItem, Modifier) -> Unit = { it2, cellMod ->
                // roomy rows; a swipe to the right deletes the item, a swipe to the left makes a shortcut of it
                var dx by remember(it2.id) { mutableFloatStateOf(0f) }
                // a pinned item asks a second slide before it goes (the first one marks it red for three seconds)
                var armed by remember(it2.id) { mutableStateOf(false) }
                LaunchedEffect(armed) { if (armed) { kotlinx.coroutines.delay(3000); armed = false } }
                val threshold = with(LocalDensity.current) { 90.dp.toPx() }
                Box(cellMod.padding(horizontal = if (cols > 1) 3.dp else 6.dp, vertical = 4.dp)) {
                    // what the swipe will do shows behind the row
                    if (dx > 8f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)).background(Color(0xFFD32F2F)), contentAlignment = Alignment.CenterStart) { Icon(kbIcon(th, "Close"), null, tint = Color.White, modifier = Modifier.padding(start = 16.dp).size(22.dp)) }
                    if (dx < -8f) Box(Modifier.matchParentSize().clip(RoundedCornerShape(14.dp)).background(th.accent), contentAlignment = Alignment.CenterEnd) { Icon(kbIcon(th, "TouchApp"), null, tint = Color.White, modifier = Modifier.padding(end = 16.dp).size(22.dp)) }
                    Row(Modifier.fillMaxWidth().offset { androidx.compose.ui.unit.IntOffset(dx.roundToInt(), 0) }.clip(RoundedCornerShape(14.dp)).background(if (it2.id in sel) th.special else th.key)
                        .then(if (armed) Modifier.border(2.dp, Color(0xFFD32F2F), RoundedCornerShape(14.dp)) else Modifier)
                        .pointerInput(it2.id, it2.pinned, armed) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dx > threshold) { if (it2.pinned && !armed) armed = true else act.clipDelete(setOf(it2.id)) } else if (dx < -threshold && it2.image == null) act.clipShortcut(it2.id)
                                    dx = 0f
                                },
                                onDragCancel = { dx = 0f },
                            ) { change, drag -> change.consume(); dx += drag }
                        }
                        .combinedClickable(onClick = { if (selecting) sel = if (it2.id in sel) sel - it2.id else sel + it2.id else act.pasteClip(it2) }, onLongClick = { menuFor = it2 })
                        .padding(horizontal = 10.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(34.dp).clickable { act.clipPin(it2.id) }, contentAlignment = Alignment.Center) {
                            Icon(kbIcon(th, "PushPin"), null, tint = if (it2.pinned) th.accent else th.sub.copy(alpha = .5f), modifier = Modifier.size(18.dp).rotate(45f))
                        }
                        // the item, and under it the date and time it was copied
                        Column(Modifier.weight(1f)) {
                            if (it2.image != null) ClipThumb(it2.image) else Text(it2.text.take(240), color = th.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(clipStamp(it2.time), color = th.sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                        }
                        if (cols == 1) Text(ago(now - it2.time), color = th.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            items(shown.filter { it.image == null }.chunked(cols), key = { r -> r.first().id }) { r ->
                Row(Modifier.fillMaxWidth().padding(horizontal = if (cols > 1) 3.dp else 0.dp)) { r.forEach { textRow(it, Modifier.weight(1f)) }; repeat(cols - r.size) { Spacer(Modifier.weight(1f)) } }
            }
        }
        if (searching) KeysPanel(th, st, act, keyH)
        else Row(Modifier.fillMaxWidth()) { Key(th, st, act, KbKey("ABC", KeyKind.MODE, 2f), keyH * .85f); Spacer(5f); Key(th, st, act, KbKey("", KeyKind.DELETE, 2f), keyH * .85f) }
    }
}

/** The date and time a clipboard item was copied (the phone's language and clock style). */
private fun clipStamp(t: Long): String = runCatching {
    val d = java.util.Date(t)
    java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(d) + " · " + java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(d)
}.getOrDefault("")

private fun ago(ms: Long): String = when {
    ms < 90_000L -> tr("now", "şimdi")
    ms < 3_600_000L -> "${ms / 60_000} " + tr("min", "dk")
    ms < 86_400_000L -> "${ms / 3_600_000} " + tr("h", "sa")
    else -> "${ms / 86_400_000} " + tr("d", "g")
}

/** Every panel keeps the height of the keys, so the keyboard does not shrink when one opens. */
@Composable
private fun panelHeight(st: KbState, keyH: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
    val d = LocalDensity.current
    return if (st.keysH > 0) with(d) { st.keysH.toDp() } else keyH * 4f
}

/** A kept picture, shown small. */
@Composable
private fun ClipThumb(path: String, modifier: Modifier = Modifier, full: Boolean = false, crop: Boolean = false) {
    // decoded once at a small size off the main thread and kept (KbThumbs): scrolling the list no longer decodes the pictures again
    val bmp by androidx.compose.runtime.produceState(KbThumbs.cached(path), path) {
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbThumbs.load(path) }
    }
    val b = bmp
    // a copied file that is no picture: its kind and name (a video shows its first frame with the play mark)
    if (!KbThumbs.isPicture(path)) {
        Box((if (full) modifier.height(if (b != null) 140.dp else 90.dp) else Modifier.size(56.dp)).clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = .3f))) {
            if (b != null) androidx.compose.foundation.Image(b, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            ClipFileMark(path, b != null, Modifier.matchParentSize(), small = !full)
        }
        return
    }
    // in the grid views the picture takes the width of its tile and keeps its own shape (a tall one is tall, a wide one wide)
    if (b != null) androidx.compose.foundation.Image(b, null, if (full) modifier.fillMaxWidth() else Modifier.height(56.dp).clip(RoundedCornerShape(6.dp)), contentScale = if (crop) androidx.compose.ui.layout.ContentScale.Crop else if (full) androidx.compose.ui.layout.ContentScale.FillWidth else androidx.compose.ui.layout.ContentScale.Fit)
    else Box((if (full) modifier.height(90.dp) else Modifier.size(56.dp)).clip(RoundedCornerShape(6.dp)).background(Color.Gray.copy(alpha = .3f)))
}

/** The mark of a copied file in the clipboard: a play mark over a video's frame, otherwise the file's kind (ZIP, PDF, APK) and its name. */
@Composable
private fun ClipFileMark(path: String, hasFrame: Boolean, modifier: Modifier, small: Boolean = false) {
    val f = java.io.File(path)
    Box(modifier, contentAlignment = Alignment.Center) {
        // a video: the same black disc with a white play mark as in the bar (drawn, so it looks alike in every style)
        if (hasFrame) Canvas(Modifier.size(if (small) 18.dp else 30.dp)) {
            drawCircle(Color.Black.copy(alpha = .78f))
            val r = size.minDimension / 2f
            drawPath(androidx.compose.ui.graphics.Path().apply {
                moveTo(center.x - r * .32f, center.y - r * .45f); lineTo(center.x + r * .5f, center.y); lineTo(center.x - r * .32f, center.y + r * .45f); close()
            }, Color.White)
        }
        else Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(6.dp)) {
            Text(f.extension.uppercase().take(4).ifEmpty { "FILE" }, color = Color.White, fontSize = if (small) 11.sp else 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.background(Color.Black.copy(alpha = .35f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
            if (!small) Text(f.name, color = Color.White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Resizing on the keyboard itself: pull the top edge for the height, the bottom edge for the space below, the side edges for the space at the sides. */
@Composable
private fun ResizePanel(th: KbTheme, st: KbState, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    val dens = LocalDensity.current.density
    val land = kbLand()
    var h by remember(land) { mutableFloatStateOf(KeyboardPrefs.heightAt(land).toFloat()) }
    var b by remember { mutableFloatStateOf(KeyboardPrefs.bottomPad.toFloat()) }
    var sd by remember(land) { mutableFloatStateOf(KeyboardPrefs.sideAt(land).toFloat()) }
    // the drag only moves a light preview of the keys (scaled on the GPU); the keyboard's real size is set once, when the finger lifts:
    // every pixel of a drag used to resize the whole keyboard window and lay all the keys out again, and it stuttered
    val h0 = KeyboardPrefs.heightAt(land).toFloat()
    val sd0 = KeyboardPrefs.sideAt(land).toFloat()
    fun side(v: Float) { sd = v.coerceIn(0f, if (land) 200f else 400f) }
    fun commit() { if (land) { KeyboardPrefs.landHeightPct = h.roundToInt(); KeyboardPrefs.landSidePad = sd.roundToInt() } else { KeyboardPrefs.heightPct = h.roundToInt(); KeyboardPrefs.sidePad = sd.roundToInt() }; KeyboardPrefs.bottomPad = b.roundToInt() }
    val bar = Modifier.clip(RoundedCornerShape(3.dp)).background(th.accent)
    Box(Modifier.fillMaxWidth().border(2.dp, th.accent, RoundedCornerShape(6.dp))) {
        Column(Modifier.graphicsLayer {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
            scaleY = h / h0.coerceAtLeast(1f)
            val full = size.width.coerceAtLeast(1f)
            scaleX = ((full - (sd - sd0) * 2f * dens) / full).coerceIn(.3f, 1.5f)
            translationY = -(b - KeyboardPrefs.bottomPad) * dens
        }) { KeysPanel(th, st, NoKbActions, keyH) }
        // the handles sit inside the keys' own size (the window around the keyboard is taller: nothing here may grow to it)
        Box(Modifier.matchParentSize()) {
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(30.dp).pointerInput(land) { detectVerticalDragGestures(onDragEnd = { commit() }, onDragCancel = { commit() }) { _, dy -> h = (h - dy / dens / 2.2f).coerceIn(70f, 250f) } }, contentAlignment = Alignment.Center) { Box(bar.width(56.dp).height(5.dp)) }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp).pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { commit() }, onDragCancel = { commit() }) { _, dy -> b = (b - dy / dens).coerceIn(0f, 60f) } }, contentAlignment = Alignment.Center) { Box(bar.width(56.dp).height(5.dp)) }
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(28.dp).pointerInput(land) { detectHorizontalDragGestures(onDragEnd = { commit() }, onDragCancel = { commit() }) { _, dx -> side(sd + dx / dens) } }, contentAlignment = Alignment.Center) { Box(bar.width(5.dp).height(56.dp)) }
        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(28.dp).pointerInput(land) { detectHorizontalDragGestures(onDragEnd = { commit() }, onDragCancel = { commit() }) { _, dx -> side(sd - dx / dens) } }, contentAlignment = Alignment.Center) { Box(bar.width(5.dp).height(56.dp)) }
        Box(Modifier.align(Alignment.Center).clip(RoundedCornerShape(24.dp)).background(th.accent).clickable { commit(); KeyboardPrefs.save(ctx); st.panel = "keys" }.padding(horizontal = 26.dp, vertical = 12.dp)) {
            Icon(kbIcon(th, "Check"), null, tint = th.onAccent, modifier = Modifier.size(24.dp))
        }
        }
    }
}


/** The Shift key: an outlined arrow when off, the arrow with a line under it for one capital, the arrow filled with the gap to the line filled too for caps lock. */
@Composable
private fun ShiftGlyph(state: Int, color: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(26.dp)) {
        val u = size.width / 24f
        val w = 2f * u
        val arrow = androidx.compose.ui.graphics.Path().apply {
            moveTo(12f * u, 3.5f * u); lineTo(20f * u, 12f * u); lineTo(15f * u, 12f * u)
            lineTo(15f * u, if (state == 2) 19f * u else 16f * u)
            lineTo(9f * u, if (state == 2) 19f * u else 16f * u)
            lineTo(9f * u, 12f * u); lineTo(4f * u, 12f * u); close()
        }
        if (state == 2) drawPath(arrow, color) else drawPath(arrow, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        if (state >= 1) drawRoundRect(color, androidx.compose.ui.geometry.Offset(9f * u, 19.5f * u), androidx.compose.ui.geometry.Size(6f * u, 2.2f * u), androidx.compose.ui.geometry.CornerRadius(u))
    }
}

/** Quick auth: the accounts of Pulse Authenticator with their codes; a tap types the code. */
@Composable
private fun AuthPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    // as tall as the keys: four rows of keys
    Column(Modifier.fillMaxWidth().height(keyH * 4f).background(th.bg).padding(8.dp)) {
        // a second clock: the codes are checked each second, and each account shows how long its code has left
        val now by androidx.compose.runtime.produceState(System.currentTimeMillis()) { while (true) { value = System.currentTimeMillis(); act.authTick(); delay(1000) } }
        if (st.authCodes.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(tr("No accounts yet: add them in Pulse Authenticator", "Henüz hesap yok: Pulse Kimlik doğrulayıcı'da ekle"), color = th.sub, fontSize = 13.sp)
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            itemsIndexed(st.authCodes) { i, (name, code) ->
                val period = st.authPeriods.getOrElse(i) { 30 }.coerceAtLeast(1)
                val left = period - ((now / 1000L) % period).toInt()
                // each account is as tall as its text (twice the text of before), so the panel is not padded with empty space
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(th.key).clickable { act.authPick(code) }
                    .padding(vertical = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, color = th.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(code, color = th.accent, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    }
                    // the bar under the code empties as the code runs out
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(4.dp).background(th.sub.copy(alpha = .2f))) {
                        Box(Modifier.fillMaxWidth(left / period.toFloat()).height(4.dp).background(th.accent))
                    }
                }
            }
        }
    }
}

/** The password manager: a search box (the keys type into it) over the logins of the vault; a tap fills the field in front, a hold fills the other part (user name or password). */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun VaultPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Key, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Passwords", "Şifreler") + " · ${st.vaultRows.size}", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(tr("Close", "Kapat"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { st.panel = "keys" }.padding(8.dp))
        }
        Row(Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 12.dp).clip(RoundedCornerShape(10.dp)).background(th.special).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (st.vaultQuery.isEmpty()) "\u258F" + tr("Search", "Ara") else st.vaultQuery + "\u258F", color = if (st.vaultQuery.isEmpty()) th.sub else th.text, fontSize = 16.sp, maxLines = 1)
        }
        if (st.vaultRows.isEmpty()) Box(Modifier.fillMaxWidth().height(keyH * 1.2f), contentAlignment = Alignment.Center) {
            Text(tr("No login found: add them in the Pulse vault", "Giriş bulunamadı: Pulse kasasına ekle"), color = th.sub, fontSize = 13.sp)
        } else LazyColumn(Modifier.fillMaxWidth().height(keyH * 1.5f)) {
            itemsIndexed(st.vaultRows) { i, (name, user, fits) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clip(RoundedCornerShape(12.dp)).background(th.key)
                    .combinedClickable(onClick = { act.vaultPick(i, false) }, onLongClick = { act.longFeedback(); act.vaultPick(i, true) }).padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, color = th.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (user.isNotEmpty()) Text(user, color = th.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (fits) Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(th.accent))
                }
            }
        }
        KeysPanel(th, st, act, keyH)
    }
}

/** Your own stickers: the pictures in Download/Pulse/Stickers (and Pictures/Stickers), a tap sends one as a picture. */
@Composable
private fun StickerPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    val files by androidx.compose.runtime.produceState(emptyList<java.io.File>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbStickers.files(ctx) } }
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.StickyNote2, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Stickers", "Çıkartmalar") + " · ${files.size}", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(tr("Close", "Kapat"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { st.panel = "keys" }.padding(8.dp))
        }
        if (files.isEmpty()) Box(Modifier.fillMaxWidth().height(keyH * 1.9f).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(tr("Put pictures (png, webp, gif) in Download/Pulse/Stickers", "Resimleri (png, webp, gif) Download/Pulse/Stickers klasörüne koy"), color = th.sub, fontSize = 13.sp)
        } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Adaptive(64.dp), Modifier.fillMaxWidth().height(keyH * 1.9f)) {
            items(files.size) { i ->
                val f = files[i]
                val bmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbStickers.thumb(f) } }
                Box(Modifier.padding(3.dp).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(th.key).clickable { act.sticker(f) }, contentAlignment = Alignment.Center) {
                    bmp?.let { Image(it, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit) }
                }
            }
        }
        KeysPanel(th, st, act, keyH)
    }
}

/** The Dictionary panel: the meanings of the word (Wiktionary) and its Wikipedia summary; Insert puts them in the text. */
@Composable
private fun DictPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.MenuBook, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(st.dictQuery.ifEmpty { tr("Dictionary", "Sözlük") }, color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (st.dictText.isNotEmpty()) Text(tr("Insert", "Ekle"), color = th.accent, fontSize = 14.sp, modifier = Modifier.clickable { act.menu("dictInsert") }.padding(8.dp))
            Text(tr("Close", "Kapat"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { st.panel = "keys" }.padding(8.dp))
        }
        Box(Modifier.fillMaxWidth().height(keyH * 1.9f).padding(horizontal = 14.dp)) {
            if (st.dictBusy) Text("…", color = th.sub, fontSize = 16.sp)
            else if (st.dictText.isEmpty()) Text(tr("Select a word, or put the cursor after it, then open Dictionary", "Bir kelime seç ya da imleci sonuna koy, sonra Sözlük'ü aç"), color = th.sub, fontSize = 13.sp)
            else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Text(st.dictText, color = th.text, fontSize = 14.sp, lineHeight = 19.sp) }
        }
        KeysPanel(th, st, act, keyH)
    }
}

@Composable
private fun AiWritePanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Text(tr("Write with Pulse AI", "Pulse AI ile yaz"), color = th.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 8.dp))
            Text(tr("Close", "Kapat"), color = th.sub, fontSize = 12.sp, modifier = Modifier.clickable { if (!busy) st.panel = "keys" }.padding(8.dp))
        }
        androidx.compose.foundation.text.BasicTextField(
            value = prompt,
            onValueChange = { prompt = it; status = "" },
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp, max = 72.dp).padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(10.dp)).background(th.key).padding(horizontal = 10.dp, vertical = 8.dp),
            singleLine = false,
            textStyle = androidx.compose.ui.text.TextStyle(color = th.text, fontSize = 14.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(th.accent),
            decorationBox = { inner ->
                Box {
                    if (prompt.isEmpty()) Text(tr("Describe what to write…", "Ne yazılacağını tarif et…"), color = th.sub, fontSize = 14.sp)
                    inner()
                }
            },
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(status.ifEmpty { tr("Runs locally on this device", "Bu cihazda yerel çalışır") }, color = th.sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(if (busy) tr("Writing…", "Yazılıyor…") else tr("Write", "Yaz"), color = if (prompt.isNotBlank() && !busy) th.accent else th.sub,
                fontSize = 14.sp, modifier = Modifier.clickable(enabled = prompt.isNotBlank() && !busy) {
                    busy = true
                    scope.launch {
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                com.umutk.pulse.extras.ai.AiEngine.once(
                                    ctx,
                                    "Write text requested by the user. Match their language and tone. Reply with the text only.",
                                    prompt.trim(),
                                    256,
                                )
                            }
                        }
                        busy = false
                        when {
                            result.isFailure -> status = tr("Could not write: ${result.exceptionOrNull()?.message}", "Yazılamadı: ${result.exceptionOrNull()?.message}")
                            result.getOrNull().isNullOrBlank() -> status = tr("Install a chat model in Pulse AI > Models", "Pulse AI > Modeller bölümünden sohbet modeli kur")
                            else -> { act.type(result.getOrNull().orEmpty()); st.panel = "keys" }
                        }
                    }
                }.padding(horizontal = 8.dp, vertical = 6.dp))
        }
        KeysPanel(th, st, act, keyH)
    }
}

/**
 * Notes inside the keyboard: the notes of Pulse Notes (not the text being typed) as a board of two columns, pinned ones first.
 * A tap puts a note's text in; the pin on a card, or a swipe to the side, pins it. + adds a quick note inline; the arrow brings notes in
 * (Google Keep Takeout, text files from Samsung Notes; both apps can also share a note to "Pulse Notes").
 */
@Composable
private fun BookmarksPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the saved links of Bookmarks: a tap types the link where the cursor is
    var tab by remember { mutableStateOf("all") }
    val rev = com.umutk.pulse.extras.bookmarks.Bookmarks.rev.intValue
    val all = remember(rev) { runCatching { com.umutk.pulse.extras.bookmarks.Bookmarks.load(ctx) }.getOrDefault(emptyList()) }
    val list = remember(all, tab) {
        all.filter { when (tab) { "fav" -> it.fav; "later" -> it.state == "later"; else -> true } }
            .sortedWith(compareByDescending<com.umutk.pulse.extras.bookmarks.Bookmark> { maxOf(it.opened, it.added) }).take(150)
    }
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.BookmarkBorder, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Bookmarks", "Yer imleri"), color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Spacer(Modifier.width(8.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("all" to tr("All", "Tümü"), "fav" to tr("Favourites", "Favoriler"), "later" to tr("Later", "Sonra")).forEach { (k, n) ->
                    Text(n, color = if (tab == k) th.accent else th.sub, fontSize = 13.sp, maxLines = 1,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (tab == k) th.accent.copy(alpha = .15f) else androidx.compose.ui.graphics.Color.Transparent).clickable { tab = k }.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { act.menu("bookmarksApp") }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.OpenInNew, tr("Open Bookmarks", "Yer imlerini aç"), tint = th.sub, modifier = Modifier.size(20.dp)) }
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { st.panel = "keys" }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("Close", "Kapat"), tint = th.sub, modifier = Modifier.size(20.dp)) }
        }
        Box(Modifier.fillMaxWidth().height(keyH * 2.2f)) {
            if (list.isEmpty()) Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.BookmarkBorder, null, tint = th.sub.copy(alpha = .5f), modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(6.dp))
                Text(tr("No bookmarks", "Yer imi yok"), color = th.sub, fontSize = 13.sp)
            }
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(list, key = { it.id }) { b ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(th.key).clickable { act.menu("bmIn:" + b.id) }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.shownTitle, color = th.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(b.host.ifEmpty { b.url }, color = th.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (b.fav) Icon(Icons.Rounded.Favorite, null, tint = th.accent, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun NotesPanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val locked = remember { com.umutk.pulse.extras.notes.NotesPrefs.encrypted(ctx) }
    // the quick note lives in the keyboard state: the keyboard's own keys type into it (an IME cannot type into a text field of its own window)
    val composing = st.noteDraft != null
    val quickDraft = st.noteDraft.orEmpty()
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    // (an encrypted notes file is left to the app: the keyboard does not read it)
    val notes = remember(st.noteRev, st.panel) {
        if (locked) emptyList() else runCatching { com.umutk.pulse.extras.notes.NotesStore.load(ctx).filter { it.trashedAt == 0L && !it.locked && (it.body.isNotBlank() || it.title.isNotBlank()) }.sortedWith(compareByDescending<com.umutk.pulse.extras.notes.Note> { it.pinned }.thenByDescending { it.updated }).take(80) }.getOrDefault(emptyList())
    }
    fun saveQuickNote() {
        val text = quickDraft.trim()
        if (text.isEmpty()) return
        runCatching {
            val now = System.currentTimeMillis()
            val note = com.umutk.pulse.extras.notes.Note(java.util.UUID.randomUUID().toString(), text.lineSequence().first().take(60), text, now, now)
            com.umutk.pulse.extras.notes.NotesStore.save(ctx, listOf(note) + com.umutk.pulse.extras.notes.NotesStore.load(ctx))
        }.onSuccess {
            st.noteDraft = null
            st.noteRev++
            android.widget.Toast.makeText(ctx, tr("Saved to Notes", "Notlara kaydedildi"), android.widget.Toast.LENGTH_SHORT).show()
        }.onFailure {
            android.widget.Toast.makeText(ctx, tr("Could not save note", "Not kaydedilemedi"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Edit, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (selectedIds.isNotEmpty()) tr("${selectedIds.size} selected", "${selectedIds.size} seçildi") else tr("Notes", "Notlar") + if (notes.isNotEmpty()) " · ${notes.size}" else "", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            if (selectedIds.isNotEmpty()) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable(enabled = notes.any { it.id in selectedIds && !it.pinned }) {
                    act.menu("noteDelete:" + selectedIds.joinToString(",")); selectedIds = emptySet()
                }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Delete, tr("Move unpinned notes to trash", "Sabitlenmemiş notları çöpe taşı"), tint = if (notes.any { it.id in selectedIds && !it.pinned }) th.accent else th.sub.copy(alpha = .4f), modifier = Modifier.size(20.dp)) }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { selectedIds = emptySet() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("Cancel selection", "Seçimi iptal et"), tint = th.sub, modifier = Modifier.size(20.dp)) }
            } else {
                if (!locked && !composing) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { act.menu("notesImport") }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Download, tr("Import", "İçe aktar"), tint = th.sub, modifier = Modifier.size(20.dp)) }
                if (!locked) Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { st.noteDraft = if (composing) null else "" }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, tr("New note", "Yeni not"), tint = th.accent, modifier = Modifier.size(22.dp)) }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { st.noteDraft = null; st.panel = "keys" }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("Close", "Kapat"), tint = th.sub, modifier = Modifier.size(20.dp)) }
            }
        }
        if (composing && !locked) {
            Row(Modifier.fillMaxWidth().heightIn(min = 42.dp, max = 84.dp).padding(horizontal = 10.dp, vertical = 3.dp).clip(RoundedCornerShape(10.dp)).background(th.key), verticalAlignment = Alignment.CenterVertically) {
                // the draft as text with a blinking bar at its end; the keys below type into it
                val blink = androidx.compose.animation.core.rememberInfiniteTransition(label = "noteCaret").animateFloat(1f, 0f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(530), androidx.compose.animation.core.RepeatMode.Reverse), label = "noteCaretA")
                Box(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    if (quickDraft.isEmpty()) Text(tr("Write a quick note…", "Hızlı not yaz…"), color = th.sub, fontSize = 14.sp)
                    Text(androidx.compose.ui.text.buildAnnotatedString {
                        append(quickDraft)
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = th.accent.copy(alpha = blink.value))); append("│"); pop()
                    }, color = th.text, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { saveQuickNote() }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Check, tr("Save note", "Notu kaydet"), tint = th.accent, modifier = Modifier.size(20.dp)) }
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).clickable { st.noteDraft = null }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("Cancel", "İptal"), tint = th.sub, modifier = Modifier.size(20.dp)) }
            }
        }
        Box(Modifier.fillMaxWidth().height(if (composing) keyH * 1.65f else keyH * 2.2f)) {
            if (notes.isEmpty()) Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.Edit, null, tint = th.sub.copy(alpha = .5f), modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(6.dp))
                Text(if (locked) tr("Notes are locked", "Notlar kilitli") else tr("No notes", "Not yok"), color = th.sub, fontSize = 13.sp)
            }
            else androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp), verticalItemSpacing = 6.dp, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(notes, key = { it.id }) { n ->
                    val dx = remember(n.id) { androidx.compose.animation.core.Animatable(0f) }
                    val scope = rememberCoroutineScope()
                    val selected = n.id in selectedIds
                    val shape = RoundedCornerShape(12.dp)
                    val tint = if (n.color != 0) androidx.compose.ui.graphics.Color(n.color).copy(alpha = .28f).compositeOver(th.key) else th.key
                    Box(Modifier.fillMaxWidth()
                        .graphicsLayer { translationX = dx.value; alpha = 1f - (kotlin.math.abs(dx.value) / 600f).coerceAtMost(.5f) }
                        .pointerInput(n.id) {
                            detectHorizontalDragGestures(
                                onDragEnd = { scope.launch {
                                    if (dx.value > 90.dp.toPx() && !n.pinned) act.menu("noteDelete:" + n.id)
                                    else if (dx.value < -90.dp.toPx()) act.menu("notePin:" + n.id)
                                    dx.animateTo(0f)
                                } },
                                onDragCancel = { scope.launch { dx.animateTo(0f) } },
                            ) { _, d -> scope.launch { dx.snapTo(dx.value + d) } }
                        }
                        .clip(shape).background(tint)
                        .then(if (selected) Modifier.border(2.dp, th.accent, shape) else Modifier)
                        .combinedClickable(
                            onClick = {
                                if (selectedIds.isNotEmpty()) selectedIds = if (selected) selectedIds - n.id else selectedIds + n.id
                                else act.menu("noteIn:" + n.id)
                            },
                            onLongClick = {
                                act.longFeedback()
                                selectedIds = if (selected) selectedIds - n.id else selectedIds + n.id
                            },
                        )
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 8.dp)) {
                        Column(Modifier.fillMaxWidth().padding(end = 22.dp)) {
                            if (n.title.isNotBlank()) Text(n.title, color = th.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (n.body.isNotBlank()) Text(n.body.trim(), color = th.text.copy(alpha = .75f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 6, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                        }
                        if (!selectedIds.isNotEmpty() || selected) {
                            Box(Modifier.align(Alignment.TopEnd).size(24.dp).clip(RoundedCornerShape(12.dp)).clickable {
                                if (selectedIds.isNotEmpty()) selectedIds = if (selected) selectedIds - n.id else selectedIds + n.id
                                else act.menu("notePin:" + n.id)
                            }, contentAlignment = Alignment.Center) {
                                if (selected) Icon(Icons.Outlined.Check, tr("Selected", "Seçildi"), tint = th.accent, modifier = Modifier.size(17.dp))
                                else Icon(Icons.Rounded.PushPin, tr("Pin", "Sabitle"), tint = if (n.pinned) th.accent else th.sub.copy(alpha = .35f), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
        KeysPanel(th, st, act, keyH)
    }
}

/** Speech typing: the panel covers the keys while the phone listens; the words come in as they are recognised, a tap stops it. */
@Composable
private fun VoicePanel(th: KbTheme, st: KbState, act: KbActions, keyH: androidx.compose.ui.unit.Dp) {
    Column(Modifier.fillMaxWidth().height(keyH).background(th.bg).clickable { act.voice() }.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.Mic, null, tint = if (st.listening) th.accent else th.sub, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(st.voiceText.ifEmpty { tr("Listening… tap to stop", "Dinliyor… durdurmak için dokun") }, color = th.text, fontSize = 18.sp, textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A held suggestion: keep it as a word of the dictionary (left) or block it (right, never suggested again), bare icons with no plate behind them. Each mark only answers inside its own small round
 * (the slot around them only closes the question), with a clear gap between the two, so a tap never lands on the other one.
 */
@Composable
private fun BanAsk(i: Int, th: KbTheme, act: KbActions, size: Int) {
    val hit = (size + 10).dp
    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(hit).clip(CircleShape).clickable { act.keepSlot(i) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MenuBook, tr("Add to dictionary", "Sözlüğe ekle"), tint = th.text, modifier = Modifier.size(size.dp)) }
        Box(Modifier.size(hit).clip(CircleShape).clickable { act.banSlot(i) }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Block, tr("Never suggest", "Bir daha önerme"), tint = th.accent, modifier = Modifier.size(size.dp)) }
    }
}

/** The e-mail suggestions on the bar: the addresses used most, first. One or two sit in the middle; more scroll to the right. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun RowScope.EmailChips(st: KbState, th: KbTheme, act: KbActions) {
    val shown = st.slots.withIndex().filter { it.value.isNotEmpty() }
    val chip: @Composable (Int, String) -> Unit = { i, s ->
        // held like a word: it buzzes and turns into the block mark; a tap on the mark never offers it again (Settings > Blocked suggestions brings it back)
        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(th.text.copy(alpha = .08f)).combinedClickable(onClick = { if (st.banAsk == i) st.banAsk = -1 else act.slot(i) }, onLongClick = { act.longFeedback(); act.slotLong(i) }).padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            if (st.banAsk == i) BanAsk(i, th, act, 18)
            else Text(s, color = th.text, fontSize = 16.sp, maxLines = 1, softWrap = false)
        }
    }
    // one or two: they share the whole bar, so nothing is left empty and a long address keeps its end in view
    if (shown.size <= 2) Row(Modifier.weight(1f).fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        shown.forEach { (i, s) ->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(th.text.copy(alpha = .08f)).combinedClickable(onClick = { if (st.banAsk == i) st.banAsk = -1 else act.slot(i) }, onLongClick = { act.longFeedback(); act.slotLong(i) }).padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                if (st.banAsk == i) BanAsk(i, th, act, 18)
                else Text(s, color = th.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else Row(Modifier.weight(1f).fillMaxSize().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        shown.forEach { (i, s) -> chip(i, s) }
    }
}

/** The pin beside the item waiting in the right slot of the bar. */
@Composable
private fun QuickPin(st: KbState, th: KbTheme, act: KbActions) {
    Box(Modifier.size(44.dp).clickable { act.quickPin() }, contentAlignment = Alignment.Center) {
        Icon(kbIcon(th, "PushPin"), null, tint = if (st.quickPinned) th.accent else th.sub.copy(alpha = .7f), modifier = Modifier.size(16.dp))
    }
}


/** The GIF page of the emoji panel: what is trending, three to a row; a tap sends one. The search box above looks for others. */
@Composable
private fun GifGrid(th: KbTheme, act: KbActions) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var gifs by remember { mutableStateOf(emptyList<KbGif.Gif>()) }
    var busy by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        gifs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { KbGif.search("", KeyboardPrefs.gifKey, if (KeyboardPrefs.langList().first() == "tr") "tr_TR" else "en_US") }.getOrDefault(emptyList()) }
        busy = false
    }
    val loader = remember { KbGif.loader(ctx) }
    if (gifs.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(if (busy) "…" else tr("No GIFs (is there a connection?)", "GIF yok (bağlantı var mı?)"), color = th.sub, fontSize = 14.sp) }
    else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        items(gifs.size) { i ->
            val g = gifs[i]
            coil.compose.AsyncImage(g.preview, null, loader, Modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(th.special).clickable {
                scope.launch { runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbGif.fetch(ctx, g) } }.getOrNull()?.let { act.gif(it) } }
            }, contentScale = ContentScale.Crop)
        }
    }
}

/** A row of GIFs for the search (trending while it is empty); a tap sends one. */
@Composable
private fun GifStrip(th: KbTheme, act: KbActions, q: String) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var gifs by remember { mutableStateOf(emptyList<KbGif.Gif>()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        delay(350)
        busy = true
        gifs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { KbGif.search(q, KeyboardPrefs.gifKey, if (KeyboardPrefs.langList().first() == "tr") "tr_TR" else "en_US") }.getOrDefault(emptyList()) }
        busy = false
    }
    val loader = remember { KbGif.loader(ctx) }
    Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
        if (gifs.isEmpty()) Text(if (busy) "…" else tr("No GIFs", "GIF yok"), color = th.sub, fontSize = 14.sp)
        else androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
            items(gifs.size) { i ->
                val g = gifs[i]
                coil.compose.AsyncImage(g.preview, null, loader, Modifier.fillMaxHeight().width((102f * g.w / g.h.coerceAtLeast(1)).coerceIn(60f, 200f).dp).clip(RoundedCornerShape(8.dp)).background(th.special).clickable {
                    scope.launch { runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { KbGif.fetch(ctx, g) } }.getOrNull()?.let { act.gif(it) } }
                }, contentScale = ContentScale.Crop)
            }
        }
    }
}

/** The emoji board's own look (Settings > Theme): another of the keyboard's themes, or the keyboard's own. */
@Composable
private fun emojiTh(th: KbTheme): KbTheme {
    val id = KeyboardPrefs.emojiTheme
    if (id == "same" || id == th.id) return th
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    return remember(id, dark, KeyboardPrefs.keyRadius, KeyboardPrefs.keyIcons, KeyboardPrefs.gbTone, KeyboardPrefs.gbBorders, KeyboardPrefs.lightKeys) { KeyboardThemes.of(id, dark).tuned() }
}


/** A one-time code that just came: a small pill with a soft light breathing round it. With no code it only asks to read the codes of new SMS. */
/** A code that just came and no word being offered beside it: it takes the bar as one chip on its back, as the password manager's do. */
private fun codeAlone(st: KbState) = st.slots.any { it.length > 1 && it.startsWith("\u0005") } && st.slots.all { it.isBlank() || it.startsWith("\u0005") || it.startsWith("\u0001") }

@Composable
private fun CodeChip(code: String, th: KbTheme) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "code")
    val glow by t.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "glow")
    val come = remember(code) { androidx.compose.animation.core.Animatable(.6f) }
    LaunchedEffect(code) { come.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 420f)) }
    val light = if (code.isEmpty()) th.sub else th.accent
    Row(Modifier.graphicsLayer { scaleX = come.value; scaleY = come.value }.drawBehind {
        if (code.isEmpty()) return@drawBehind
        // the light: a few round rects round the pill, each wider and fainter
        for (i in 5 downTo 1) { val g = i * (2.2f + 1.6f * glow) * density
            drawRoundRect(light.copy(alpha = (.05f + .05f * glow)), androidx.compose.ui.geometry.Offset(-g, -g), androidx.compose.ui.geometry.Size(size.width + 2 * g, size.height + 2 * g), androidx.compose.ui.geometry.CornerRadius(size.height / 2 + g)) }
    }.clip(CircleShape).background(th.key).border(1.dp, light.copy(alpha = if (code.isEmpty()) .35f else .5f + .5f * glow), CircleShape).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        com.umutk.pulse.PIcon("message", light, 15.dp)
        Text(code.ifEmpty { "SMS" }, color = th.text, fontSize = if (code.isEmpty()) 13.sp else 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** The preview of the copied item held in the bar's right slot: the whole text (scrolls), the picture large, a video with a small playing animation. */
@Composable
private fun VaultChips(st: KbState, th: KbTheme, act: KbActions) = st.vaultChips.forEachIndexed { i, v -> VaultChipView(v, th) { act.vaultChip(i) } }

@Composable
private fun SlotPreview(st: KbState, th: KbTheme) {
    val close = { st.previewText = null; st.previewShot = false; st.previewList = emptyList() }
    // the picture in its real size (the bar keeps a small one), up to 1600 px; HEIC and the other formats the phone reads come through the decoder too
    val path = st.previewPath
    val big by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path, st.previewShot) {
        value = if (path.isEmpty() || st.shotVideo) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(java.io.File(path))) { d, info, _ ->
                    val m = maxOf(info.size.width, info.size.height); if (m > 1600) d.setTargetSize(info.size.width * 1600 / m, info.size.height * 1600 / m)
                    d.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                }.asImageBitmap()
                else {
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(path, o)
                    var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 1600) ss *= 2
                    android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    // two fingers zoom and move the picture (back to its size when let go of and tapped)
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var pan by remember(path) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    // a fifth smaller than the screen's width (at most 416 dp), so what is behind it stays in sight; centred over the slot, but pushed in from the edges so it never leaves the screen
    val maxW = (minOf(520, androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 16) * .8f).dp
    val place = remember {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize, layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize): androidx.compose.ui.unit.IntOffset {
                val x = (anchorBounds.left + anchorBounds.width / 2 - popupContentSize.width / 2).coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width))
                return androidx.compose.ui.unit.IntOffset(x, anchorBounds.bottom - popupContentSize.height - 150)
            }
        }
    }
    androidx.compose.ui.window.Popup(popupPositionProvider = place, onDismissRequest = close, properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false)) {
        Box(Modifier.padding(8.dp).widthIn(max = maxW).clip(RoundedCornerShape(16.dp)).background(th.bg).border(1.dp, th.text.copy(alpha = .18f), RoundedCornerShape(16.dp)).clickable { close() }.padding(10.dp), contentAlignment = Alignment.Center) {
            val txt = st.previewText
            val many = st.previewList
            // a stack of files: what is in it, one row each (its kind, its name, its size); a tap on the bar sends them all
            if (txt == null && many.size > 1) Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                Text(com.umutk.pulse.tr("${many.size} files", "${many.size} dosya"), color = th.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
                many.forEach { p ->
                    val f = java.io.File(p)
                    val ext = f.extension.uppercase().take(4).ifEmpty { "FILE" }
                    val b = com.umutk.pulse.features.exBadgeOf(ext)
                    val tn = b?.first ?: th.sub
                    // a tap on a row sends that file alone
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { close(); st.sendFile?.invoke(p) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)).background(Color.Black).border(1.dp, tn.copy(alpha = .6f), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                            if (b != null) Icon(b.second, null, tint = tn, modifier = Modifier.size(16.dp))
                            else Text(ext.take(3), color = tn, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Text(f.name, color = th.text, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                        Text(kbSize(f.length()), color = th.sub, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
            else if (txt != null) Text(txt, color = th.text, fontSize = 14.sp, maxLines = 14, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()))
            else (big ?: st.shotThumb)?.let { bmp ->
                val ratio = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(.3f, 3f)
                Box(Modifier.heightIn(max = 336.dp).fillMaxWidth().aspectRatio(ratio).clip(RoundedCornerShape(10.dp))
                    .pointerInput(path) { detectTransformGestures { _, p, z, _ -> scale = (scale * z).coerceIn(1f, 6f); pan = if (scale <= 1f) androidx.compose.ui.geometry.Offset.Zero else pan + p } },
                    contentAlignment = Alignment.Center) {
                    val zoom = Modifier.matchParentSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = pan.x; translationY = pan.y }
                    Image(bmp, null, zoom, contentScale = ContentScale.Fit)
                    // a video plays whole, over and over, without sound
                    if (st.shotVideo && st.shotVideoPath.isNotEmpty()) SlotVideo(st.shotVideoPath, zoom, full = true)
                }
            }
        }
    }
}


private fun kbSize(b: Long): String = when { b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0); b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0); b >= 1024 -> "${b / 1024} KB"; else -> "$b B" }

/** The apps of the phone in the keyboard (from WM Keyboard's idea, MIT): a tap opens one; the letters typed before the cursor filter the list. */
@Composable
private fun AppsPanel(th: KbTheme, st: KbState, keyH: androidx.compose.ui.unit.Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val apps = remember {
        val pm = ctx.packageManager
        runCatching { pm.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER), 0) }.getOrDefault(emptyList())
            .map { it.loadLabel(pm).toString() to it.activityInfo }.distinctBy { it.second.packageName + "/" + it.second.name }.sortedBy { it.first.lowercase() }
            // an app hidden in the launcher stays hidden here too
            .let { l -> val hid = com.umutk.pulse.extras.launcher.LauncherPrefs.hiddenNow(ctx); if (hid.isEmpty()) l else l.filter { it.second.packageName !in hid } }
    }
    val q = st.appsQuery.trim()
    val shown = if (q.isEmpty()) apps else apps.filter { it.first.contains(q, true) }
    Column(Modifier.fillMaxWidth().background(th.menu)) {
        Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Apps, null, tint = th.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (q.isEmpty()) tr("Apps", "Uygulamalar") else "“$q”", color = th.text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(tr("Close", "Kapat"), color = th.sub, fontSize = 14.sp, modifier = Modifier.clickable { st.panel = "keys" }.padding(8.dp))
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Adaptive(72.dp), Modifier.fillMaxWidth().height(keyH * 3.2f)) {
            items(shown.size) { i ->
                val (label, info) = shown[i]
                val icon = remember(info.packageName, info.name) { runCatching { info.loadIcon(ctx.packageManager).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
                Column(Modifier.clickable {
                    st.panel = "keys"
                    runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setClassName(info.packageName, info.name).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (icon != null) androidx.compose.foundation.Image(icon, null, Modifier.size(40.dp))
                    Text(label, color = th.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}


/** A muted video in a small window: its first three seconds play again and again (the picture under it stays until the first frame). */
@Composable
private fun SlotVideo(path: String, modifier: Modifier, full: Boolean = false) {
    androidx.compose.runtime.key(path) {
        androidx.compose.ui.viewinterop.AndroidView(modifier = modifier, factory = { c ->
            android.view.TextureView(c).apply {
                isOpaque = false
                val h = android.os.Handler(android.os.Looper.getMainLooper())
                var mp: android.media.MediaPlayer? = null
                val loop = object : Runnable { override fun run() { runCatching { mp?.seekTo(0); mp?.start() }; h.postDelayed(this, 3000) } }
                surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(t: android.graphics.SurfaceTexture, w: Int, hh: Int) {
                        mp = runCatching { android.media.MediaPlayer().apply {
                            setDataSource(path); setSurface(android.view.Surface(t)); setVolume(0f, 0f); isLooping = true
                            setOnPreparedListener { p -> p.start(); if (!full) h.postDelayed(loop, 3000) }
                            setOnErrorListener { _, _, _ -> true }
                            prepareAsync()
                        } }.getOrNull()
                    }
                    override fun onSurfaceTextureSizeChanged(t: android.graphics.SurfaceTexture, w: Int, hh: Int) {}
                    override fun onSurfaceTextureDestroyed(t: android.graphics.SurfaceTexture): Boolean { h.removeCallbacks(loop); runCatching { mp?.release() }; mp = null; return true }
                    override fun onSurfaceTextureUpdated(t: android.graphics.SurfaceTexture) {}
                }
            }
        })
    }
}


/** A suggestion too long for its slot even in small letters: cut, with a hyphen where it was cut. */
private fun slotFit(s: String): String = if (s.length <= 17) s else s.take(16).trimEnd() + "-"


/** A corner's label: the arrow functions are drawn as arrow icons, the others as their glyph or short name. */
@Composable
private fun CornerLabel(raw: String, ink: Color, modifier: Modifier) {
    val arrow = when (raw) { "@left" -> Icons.Rounded.ArrowBack; "@right" -> Icons.Rounded.ArrowForward; "@up" -> Icons.Rounded.ArrowUpward; "@down" -> Icons.Rounded.ArrowDownward; else -> null }
    if (arrow != null) { Icon(arrow, null, tint = ink, modifier = modifier.size(12.dp)); return }
    val g = KeyCorners.glyph(raw)
    Text(g ?: KeyCorners.show(raw), color = ink, fontSize = if (g != null) 11.sp else 9.sp, fontFamily = if (g != null) kbIconFont else null, maxLines = 1, modifier = modifier)
}
