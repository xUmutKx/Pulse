package com.umutk.pulse.extras.launcher

import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.umutk.pulse.PIcon
import com.umutk.pulse.bevel
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One part of a snap layout, as shares of the desktop: left, top, right, bottom (0..1). */
class SnapZone(val l: Float, val t: Float, val r: Float, val b: Float)

/** The Windows looks that have snap layouts (the frames of 95, XP, 7, 10 and 11). */
internal val SNAP_KINDS = setOf("95", "xp", "7", "10", "11")

/**
 * Windows 11's snap layouts on every Windows look: the maximise button held down (or a mouse resting on it, or Win+Z) opens a small panel of layouts, a part of one is picked
 * and the window goes there, then the other parts offer the other windows and apps (snap assist), so two or more things fill the screen side by side.
 */
object WinSnap {
    /** The window whose layouts are open, and the point under its maximise button (px, in the layer). */
    var forWin by mutableStateOf<DWin?>(null)
    var anchor by mutableStateOf(Offset.Zero)
    /** An app of the phone (not a window of the desktop) waiting for its place: the panel opens in the middle. */
    var forApp by mutableStateOf<LaunchApp?>(null)
    /** After a pick: the layout and its parts still empty; the first of them lists what can fill it. */
    var assist by mutableStateOf<Assist?>(null)

    /** [pairWith]: without the phone's freeform windows two apps go side by side through Android's split screen, so the first app waits here for the second. */
    class Assist(val layout: List<SnapZone>, val free: List<Int>, val pairWith: String? = null, val placed: Set<Long> = emptySet())

    /** Which part each snapped window is in, so a turn of the screen puts it in the same part at the new size. */
    internal val zoneOf = mutableStateMapOf<Long, SnapZone>()
    private var lastW = 0f
    private var lastH = 0f
    /** The layer's place on the screen (px), for the bounds of an app opened in a part. */
    internal var originPx = Offset.Zero
    internal var sizePx = Offset.Zero
    private val ui by lazy { CoroutineScope(androidx.compose.ui.platform.AndroidUiDispatcher.Main) }

    /** The panel stands in the middle of the desktop (Win+Z, or an app of the phone) and not under the button. */
    var centre by mutableStateOf(false)
    fun openFor(w: DWin, at: Offset) { assist = null; forApp = null; anchor = at; centre = false; forWin = w; DesktopWindows.front(w) }
    fun openCentred(w: DWin) { assist = null; forApp = null; centre = true; forWin = w; DesktopWindows.front(w) }
    fun openForApp(app: LaunchApp) { assist = null; forWin = null; forApp = app; LauncherSession.startOpen = false; LauncherSession.w11SearchOpen = false }
    fun close() { forWin = null; forApp = null }

    /**
     * The layouts for a desktop [w] x [h] dp. Upright phones stack (a third of a phone's width is too narrow for a window); a turned phone gets the Windows 11 set; a tablet gets more of them,
     * thirds and a wide middle as on a big monitor.
     */
    fun layouts(w: Float, h: Float): List<List<SnapZone>> {
        fun z(l: Float, t: Float, r: Float, b: Float) = SnapZone(l, t, r, b)
        val upright = h > w
        val tablet = minOf(w, h) >= 600f
        val out = ArrayList<List<SnapZone>>()
        if (upright && !tablet) {
            out += listOf(z(0f, 0f, 1f, .5f), z(0f, .5f, 1f, 1f))
            out += listOf(z(0f, 0f, 1f, .62f), z(0f, .62f, 1f, 1f))
            out += listOf(z(0f, 0f, 1f, .5f), z(0f, .5f, .5f, 1f), z(.5f, .5f, 1f, 1f))
            out += listOf(z(0f, 0f, 1f, 1f / 3f), z(0f, 1f / 3f, 1f, 2f / 3f), z(0f, 2f / 3f, 1f, 1f))
            out += listOf(z(0f, 0f, .5f, 1f), z(.5f, 0f, 1f, 1f))
            return out
        }
        out += listOf(z(0f, 0f, .5f, 1f), z(.5f, 0f, 1f, 1f))
        out += listOf(z(0f, 0f, 2f / 3f, 1f), z(2f / 3f, 0f, 1f, 1f))
        if (w >= 720f) out += listOf(z(0f, 0f, 1f / 3f, 1f), z(1f / 3f, 0f, 2f / 3f, 1f), z(2f / 3f, 0f, 1f, 1f))
        out += listOf(z(0f, 0f, .5f, 1f), z(.5f, 0f, 1f, .5f), z(.5f, .5f, 1f, 1f))
        out += listOf(z(0f, 0f, .5f, .5f), z(.5f, 0f, 1f, .5f), z(0f, .5f, .5f, 1f), z(.5f, .5f, 1f, 1f))
        if (w >= 1000f) out += listOf(z(0f, 0f, .25f, 1f), z(.25f, 0f, .75f, 1f), z(.75f, 0f, 1f, 1f))
        if (upright) out += listOf(z(0f, 0f, 1f, .5f), z(0f, .5f, 1f, 1f))
        return out
    }

    /** The layouts for two apps of the phone when only Android's split screen can put them side by side: the halves, the way the phone splits. */
    fun splitLayouts(w: Float, h: Float): List<List<SnapZone>> =
        if (h > w) listOf(listOf(SnapZone(0f, 0f, 1f, .5f), SnapZone(0f, .5f, 1f, 1f))) else listOf(listOf(SnapZone(0f, 0f, .5f, 1f), SnapZone(.5f, 0f, 1f, 1f)))

    /** Puts [w] in [z] of a desktop [areaW] x [areaH] dp, gliding there from where it is. */
    fun place(w: DWin, z: SnapZone, areaW: Float, areaH: Float, glide: Boolean = true) {
        if (w.restore == null) w.restore = if (w.max) floatArrayOf(20f, 20f, 0f, 0f) else floatArrayOf(w.x, w.y, w.wDp, w.hDp)
        zoneOf[w.id] = z; lastW = areaW; lastH = areaH
        w.min = false
        val tx = z.l * areaW; val ty = z.t * areaH; val tw = (z.r - z.l) * areaW; val th = (z.b - z.t) * areaH
        DesktopWindows.front(w)
        // from full screen or the default size (not known here) the window takes the part at once; else it glides from its own place and size
        if (!glide || w.max || w.wDp <= 0f || w.hDp <= 0f || w.hDp > areaH) { w.max = false; w.x = tx; w.y = ty; w.wDp = tw; w.hDp = th; return }
        val x0 = w.x; val y0 = w.y; val w0 = w.wDp; val h0 = w.hDp
        ui.launch {
            animate(0f, 1f, animationSpec = tween(260, easing = FastOutSlowInEasing)) { v, _ ->
                w.x = x0 + (tx - x0) * v; w.y = y0 + (ty - y0) * v; w.wDp = w0 + (tw - w0) * v; w.hDp = h0 + (th - h0) * v
            }
        }
    }

    /** The screen turned (or the taskbar changed): the snapped windows that were not moved by hand take their parts at the new size. */
    internal fun refit(areaW: Float, areaH: Float) {
        if (lastW == 0f || (lastW == areaW && lastH == areaH)) { lastW = areaW; lastH = areaH; return }
        DesktopWindows.list.forEach { w ->
            val z = zoneOf[w.id] ?: return@forEach
            val still = w.restore != null && !w.max && kotlin.math.abs(w.x - z.l * lastW) < 3f && kotlin.math.abs(w.wDp - (z.r - z.l) * lastW) < 3f
            if (still) { w.x = z.l * areaW; w.y = z.t * areaH; w.wDp = (z.r - z.l) * areaW; w.hDp = (z.b - z.t) * areaH } else zoneOf.remove(w.id)
        }
        lastW = areaW; lastH = areaH
    }

    /** The bounds of [z] on the screen, in px. */
    internal fun zoneRect(z: SnapZone): android.graphics.Rect {
        val l = originPx.x + z.l * sizePx.x; val t = originPx.y + z.t * sizePx.y
        return android.graphics.Rect(l.toInt(), t.toInt(), (originPx.x + z.r * sizePx.x).toInt(), (originPx.y + z.b * sizePx.y).toInt())
    }

    /** Opens an app of the phone in [z]: a freeform window of that size (the system's windows must be on), else as usual. */
    internal fun openApp(ctx: Context, pkg: String, z: SnapZone) {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
        LauncherPrefs.touch(ctx, pkg)
        if (com.umutk.pulse.applock.AppLockGate.start(ctx, pkg, i, true)) return
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!FreeformSetup.isOn(ctx) || android.os.Build.VERSION.SDK_INT < 24) { runCatching { ctx.startActivity(i) }; return }
        val o = android.app.ActivityOptions.makeBasic().setLaunchBounds(zoneRect(z))
        // the freeform windowing mode (5), asked for by name: not in the public API, ignored where the phone does not know it
        runCatching { android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(o, 5) }
        runCatching { ctx.startActivity(i, o.toBundle()) }.onFailure { runCatching { ctx.startActivity(i) } }
    }

    /** A part was picked in the panel. */
    internal fun pick(ctx: Context, layout: List<SnapZone>, k: Int, areaW: Float, areaH: Float) {
        val w = forWin; val app = forApp
        close()
        val rest = layout.indices.filter { it != k }
        when {
            w != null -> { place(w, layout[k], areaW, areaH); if (rest.isNotEmpty()) assist = Assist(layout, rest, placed = setOf(w.id)) }
            app != null && FreeformSetup.isOn(ctx) -> { openApp(ctx, app.pkg, layout[k]); if (rest.isNotEmpty()) assist = Assist(layout, rest) }
            // split screen: the second app is picked first, then both start, the one picked first in the part it was given
            app != null -> assist = Assist(layout, rest, pairWith = app.pkg + "|" + k)
        }
    }

    /** Something was picked for the first empty part of the assist. */
    internal fun fill(ctx: Context, win: DWin?, pkg: String?, areaW: Float, areaH: Float) {
        val a = assist ?: return
        val k = a.free.first()
        val z = a.layout[k]
        if (a.pairWith != null && pkg != null) {
            val first = a.pairWith.substringBefore('|'); val firstK = a.pairWith.substringAfter('|').toIntOrNull() ?: 0
            assist = null
            // the app of the first (top or left) part starts first; the other is started next to it
            val (one, two) = if (firstK <= k) first to pkg else pkg to first
            LauncherPrefs.touch(ctx, pkg)
            com.umutk.pulse.extras.panels.PanelsActions.pair(ctx, one, two)
            return
        }
        if (win != null) place(win, z, areaW, areaH) else if (pkg != null) openApp(ctx, pkg, z)
        val left = a.free.drop(1)
        assist = if (left.isEmpty()) null else Assist(a.layout, left, null, a.placed + listOfNotNull(win?.id))
    }
}

/** The colours of the panel and its parts, as each Windows draws its flyouts. */
private class SnapSkin(val panel: Color, val edge: Color, val zone: Color, val zoneEdge: Color, val hot: Color, val ink: Color, val corner: Dp, val bevel: Boolean = false)

private fun snapSkin(kind: String): SnapSkin = when (kind) {
    "11" -> SnapSkin(Color(0xF2242424), Color(0x33FFFFFF), Color(0xFF3B3B3B), Color(0x22FFFFFF), Color(0xFF4CC2FF), Color.White, 8.dp)
    "10" -> SnapSkin(Color(0xFF1F1F1F), Color(0xFF3F3F3F), Color(0xFF3A3A3A), Color(0xFF4A4A4A), Color(0xFF0078D7), Color.White, 0.dp)
    "7" -> SnapSkin(Color(0xF0DCE7F5), Color(0xFF6C86A8), Color(0xFFB9CDE5), Color(0xFF8FA9C9), Color(0xFF3399FF), Color(0xFF1E395B), 6.dp)
    "xp" -> SnapSkin(Color(0xFFECE9D8), Color(0xFF0054E3), Color(0xFFD4D0C8), Color(0xFF7F9DB9), Color(0xFF316AC5), Color.Black, 3.dp)
    "95" -> SnapSkin(Color(0xFFC0C0C0), Color.Black, Color(0xFF808080), Color(0xFF404040), Color(0xFF000080), Color.Black, 0.dp, bevel = true)
    else -> SnapSkin(Color(0xF2242424), Color(0x33FFFFFF), Color(0xFF3B3B3B), Color(0x22FFFFFF), com.umutk.pulse.Look.accent, Color.White, 8.dp)
}

/**
 * The maximise button of a window with snap layouts: a tap maximises as before, a long press (or a mouse resting on it, as in Windows 11) opens the layouts.
 * Looks without snap layouts keep the plain button.
 */
@Composable
internal fun SnapCaption(skin: WinSkin, w: DWin) {
    if (skin.kind !in SNAP_KINDS) { Caption(skin, 1) { w.max = !w.max }; return }
    var at by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()
    Box(Modifier
        .onGloballyPositioned { val p = it.positionInRoot(); at = Offset(p.x + it.size.width / 2f, p.y + it.size.height) }
        .pointerInput(w.id) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation(PointerEventPass.Initial) }
                if (up == null) {
                    WinSnap.openFor(w, at)
                    // the rest of this press belongs to the panel: the button under it does not take it as a tap
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        e.changes.forEach { it.consume() }
                        if (e.changes.none { it.pressed }) break
                    }
                }
            }
        }
        .pointerInput("hover" + w.id) {
            var wait: Job? = null
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent()
                    when (e.type) {
                        PointerEventType.Enter -> { wait?.cancel(); wait = scope.launch { delay(650); WinSnap.openFor(w, at) } }
                        PointerEventType.Exit, PointerEventType.Press -> { wait?.cancel(); wait = null }
                    }
                }
            }
        }) {
        Caption(skin, 1) { w.max = !w.max }
    }
}

/** The layouts panel and the snap assist, over the windows of the desktop (drawn by the window layer, in its own space). */
@Composable
internal fun WinSnapLayer(lookId: String, areaW: Dp, areaH: Dp) {
    val kind = remember(lookId) { frameSkin(lookId).kind }
    LaunchedEffect(areaW, areaH) { WinSnap.refit(areaW.value, areaH.value) }
    Box(Modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); WinSnap.originPx = p; WinSnap.sizePx = Offset(it.size.width.toFloat(), it.size.height.toFloat()) })
    if (kind !in SNAP_KINDS) { if (WinSnap.forWin != null || WinSnap.forApp != null || WinSnap.assist != null) { WinSnap.close(); WinSnap.assist = null }; return }
    val skin = remember(kind) { snapSkin(kind) }
    val ctx = LocalContext.current
    val split = WinSnap.forApp != null && !FreeformSetup.isOn(ctx)
    if (WinSnap.forWin != null || WinSnap.forApp != null) {
        val layouts = if (split) WinSnap.splitLayouts(areaW.value, areaH.value) else WinSnap.layouts(areaW.value, areaH.value)
        SnapPanel(skin, layouts, areaW, areaH, centred = WinSnap.forWin == null || WinSnap.centre)
    }
    WinSnap.assist?.let { SnapAssist(skin, it, areaW, areaH) }
}

@Composable
private fun SnapPanel(skin: SnapSkin, layouts: List<List<SnapZone>>, areaW: Dp, areaH: Dp, centred: Boolean) {
    val ctx = LocalContext.current
    val d = LocalDensity.current
    val tablet = minOf(areaW, areaH) >= 600.dp
    // a tile is a small picture of the desktop: as wide as a finger's reach on a phone, bigger on a tablet
    val tileW = if (tablet) 116.dp else 88.dp
    val tileH = (tileW * (areaH / areaW)).coerceIn(52.dp, tileW * 1.5f)
    val cols = if (layouts.size <= 2) layouts.size else if (areaW < 420.dp && tileH > tileW) 2 else 3
    val gap = 10.dp
    val pad = 12.dp
    val panelW = tileW * cols + gap * (cols - 1) + pad * 2
    val rows = (layouts.size + cols - 1) / cols
    val panelH = tileH * rows + gap * (rows - 1) + pad * 2
    val anchor = with(d) { (WinSnap.anchor - WinSnap.originPx).let { androidx.compose.ui.unit.DpOffset(it.x.toDp(), it.y.toDp()) } }
    val x = if (centred) (areaW - panelW) / 2 else (anchor.x - panelW / 2).coerceIn(8.dp, (areaW - panelW - 8.dp).coerceAtLeast(8.dp))
    val below = anchor.y + 6.dp
    val y = if (centred) (areaH - panelH) / 2 else if (below + panelH <= areaH - 8.dp) below else (anchor.y - panelH - 40.dp).coerceAtLeast(8.dp)
    // the panel grows out of the button: from its top edge under the button, or from its middle when it stands alone
    val pivotX = if (centred) .5f else ((anchor.x - x) / panelW).coerceIn(0f, 1f)
    val open = remember { Animatable(0f) }
    LaunchedEffect(Unit) { open.animateTo(1f, spring(dampingRatio = .78f, stiffness = Spring.StiffnessMediumLow)) }
    val shape = RoundedCornerShape(skin.corner)
    Box(Modifier.fillMaxSize().zIndex(2_000_000f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { WinSnap.close() }) {
        Box(Modifier.offset(x, y).size(panelW, panelH)
            .graphicsLayer { alpha = open.value.coerceIn(0f, 1f); scaleX = .82f + .18f * open.value; scaleY = .82f + .18f * open.value; transformOrigin = TransformOrigin(pivotX, if (centred) .5f else 0f) }
            .then(if (skin.bevel) Modifier.background(skin.panel).bevel(true) else Modifier.clip(shape).background(skin.panel).border(1.dp, skin.edge, shape))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(pad)) {
            layouts.forEachIndexed { li, layout ->
                val cx = (tileW + gap) * (li % cols); val cy = (tileH + gap) * (li / cols)
                // each tile comes in a moment after the one before it
                val t = remember { Animatable(0f) }
                LaunchedEffect(Unit) { delay(30L * li); t.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
                Box(Modifier.offset(cx, cy).size(tileW, tileH).graphicsLayer { alpha = t.value; translationY = (1f - t.value) * 10.dp.toPx() }) {
                    layout.forEachIndexed { zi, z ->
                        val src = remember { MutableInteractionSource() }
                        val hot = src.collectIsHoveredAsState().value || src.collectIsPressedAsState().value
                        val zs = RoundedCornerShape(if (skin.corner > 0.dp) 3.dp else 0.dp)
                        Box(Modifier.offset(tileW * z.l, tileH * z.t).size(tileW * (z.r - z.l), tileH * (z.b - z.t)).padding(1.5.dp)
                            .clip(zs).background(if (hot) skin.hot else skin.zone).border(1.dp, if (hot) skin.hot else skin.zoneEdge, zs)
                            .hoverable(src).clickable(interactionSource = src, indication = null) { WinSnap.pick(ctx, layout, zi, areaW.value, areaH.value) })
                    }
                }
            }
        }
    }
}

/** The empty parts after a pick: outlined over the desktop, the first one lists the other windows and the apps that can go in it. */
@Composable
private fun SnapAssist(skin: SnapSkin, a: WinSnap.Assist, areaW: Dp, areaH: Dp) {
    val ctx = LocalContext.current
    val freeform = remember { FreeformSetup.isOn(ctx) }
    val wins = DesktopWindows.list.filter { it.id !in a.placed }.sortedByDescending { it.z }
    // apps of the phone: in a freeform window of the part, or (two halves, no freeform) by Android's split screen
    val withApps = freeform || a.pairWith != null
    val apps by produceState(emptyList<LaunchApp>(), withApps) {
        if (withApps) value = withContext(Dispatchers.IO) {
            runCatching { loadApps(ctx).filter { ':' !in it.pkg && it.iconKey == null }.sortedByDescending { LauncherPrefs.usage[it.pkg] ?: 0L } }.getOrDefault(emptyList())
        }
    }
    if (a.pairWith == null && wins.isEmpty() && !withApps) { LaunchedEffect(Unit) { WinSnap.assist = null }; return }
    val fade = remember(a.free.size) { Animatable(0f) }
    LaunchedEffect(a.free.size) { fade.animateTo(1f, tween(200)) }
    val shape = RoundedCornerShape(skin.corner)
    Box(Modifier.fillMaxSize().zIndex(2_000_000f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { WinSnap.assist = null }) {
        a.free.forEachIndexed { n, k ->
            val z = a.layout[k]
            Box(Modifier.offset(areaW * z.l, areaH * z.t).size(areaW * (z.r - z.l), areaH * (z.b - z.t)).padding(6.dp)
                .graphicsLayer { alpha = fade.value; scaleX = .94f + .06f * fade.value; scaleY = .94f + .06f * fade.value }
                .then(if (skin.bevel) Modifier.background(skin.panel.copy(alpha = if (n == 0) .96f else .55f)).bevel(true) else Modifier.clip(shape).background(skin.panel.copy(alpha = if (n == 0) .92f else .45f)).border(1.dp, skin.edge, shape))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }) {
                if (n == 0) LazyVerticalGrid(GridCells.Adaptive(if (minOf(areaW, areaH) >= 600.dp) 128.dp else 96.dp), Modifier.fillMaxSize().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a.pairWith == null) items(wins, key = { "w" + it.id }) { w ->
                        AssistCard(skin, w.title, null) { WinSnap.fill(ctx, w, null, areaW.value, areaH.value) }
                    }
                    items(apps, key = { "a" + it.pkg }) { app ->
                        AssistCard(skin, app.label, app) { WinSnap.fill(ctx, null, app.pkg, areaW.value, areaH.value) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistCard(skin: SnapSkin, title: String, app: LaunchApp?, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hot = src.collectIsHoveredAsState().value || src.collectIsPressedAsState().value
    val shape = RoundedCornerShape(if (skin.corner > 0.dp) 6.dp else 0.dp)
    Column(Modifier.fillMaxWidth().height(84.dp).clip(shape).background(if (hot) skin.hot.copy(alpha = .35f) else skin.zone.copy(alpha = .6f)).border(1.dp, if (hot) skin.hot else skin.zoneEdge, shape)
        .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        val icon = app?.icon
        if (icon != null) Image(icon, null, Modifier.size(36.dp)) else PIcon(app?.iconKey ?: "apps", skin.ink, 32.dp)
        Text(title, color = skin.ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
