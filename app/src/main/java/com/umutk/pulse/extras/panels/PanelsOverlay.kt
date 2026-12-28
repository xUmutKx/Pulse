package com.umutk.pulse.extras.panels

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.ContactsContract
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** The colours and shape of the panel window, from the theme picked in the settings. [blur]: the screen behind is blurred (Android 12+). */
class PStyle(val bg: Color, val text: Color, val sub: Color, val accent: Color, val corner: Dp, val border: Color?, val blur: Boolean, val tile: Color)

fun panelStyle(c: Context): PStyle {
    val cfg = PanelsCfg
    val accent = Color(cfg.accentColor)
    val canBlur = Build.VERSION.SDK_INT >= 31 && runCatching { (c.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).isCrossWindowBlurEnabled }.getOrDefault(false)
    fun a(x: Float) = if (canBlur) x else maxOf(x, .9f)
    val edge = if (cfg.border) Color.White.copy(alpha = .12f) else null
    return when (cfg.theme) {
        "win11" -> PStyle(Color(0xFF202020).copy(alpha = a(.78f)), Color.White, Color.White.copy(alpha = .62f), accent, 8.dp, if (cfg.border) Color.White.copy(alpha = .09f) else null, true, Color.White.copy(alpha = .06f))
        "material" -> {
            val bg = if (Build.VERSION.SDK_INT >= 31) Color(c.getColor(android.R.color.system_neutral1_900)) else Color(0xFF1C1B1F)
            val acc = if (Build.VERSION.SDK_INT >= 31) Color(c.getColor(android.R.color.system_accent1_200)) else accent
            val tile = if (Build.VERSION.SDK_INT >= 31) Color(c.getColor(android.R.color.system_neutral2_800)) else Color(0xFF2B2930)
            PStyle(bg.copy(alpha = .97f), Color.White, Color.White.copy(alpha = .66f), acc, 28.dp, null, false, tile)
        }
        "blur" -> PStyle(Color(0xFF0E0E10).copy(alpha = a(.40f)), Color.White, Color.White.copy(alpha = .7f), accent, cfg.corner.dp, edge, true, Color.White.copy(alpha = .10f))
        "blurLight" -> PStyle(Color(0xFFF4F4F6).copy(alpha = a(.58f)), Color(0xFF111111), Color(0xFF111111).copy(alpha = .62f), accent, cfg.corner.dp,
            if (cfg.border) Color.White.copy(alpha = .55f) else null, true, Color.Black.copy(alpha = .06f))
        "custom" -> {
            val text = Color(cfg.textColor)
            PStyle(Color(cfg.bgColor).copy(alpha = if (cfg.blur > 0) a(cfg.bgAlpha) else cfg.bgAlpha), text, text.copy(alpha = .65f), accent, cfg.corner.dp, edge, cfg.blur > 0, text.copy(alpha = .08f))
        }
        // black: pure #000, AMOLED
        // the accent is white here unless another colour was picked, so nothing blue shows on the AMOLED black
        else -> PStyle(Color.Black, Color.White, Color.White.copy(alpha = .6f), if (cfg.accentColor == 0xFF4CC2FF.toInt()) Color.White else accent, cfg.corner.dp, edge, false, Color.White.copy(alpha = .08f))
    }
}

/** The opening and closing of a window: 0 hidden .. 1 shown; [closing] true plays it backwards, then [onGone]. */
@Composable
private fun rememberShow(closing: MutableState<Boolean>, onGone: () -> Unit): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    // kept between shut and open: a fast finger never pushes the panel past either end (no bounce off the edge, no gap at its side)
    val p = remember { Animatable(if (PanelsCfg.anim == "none") 1f else 0f).apply { updateBounds(0f, 1f) } }
    val ms = PanelsCfg.animMs.coerceIn(60, 900)
    LaunchedEffect(Unit) {
        if (PanelsCfg.anim == "none") return@LaunchedEffect
        // opened by a pull on a handle (still held, or let go before this window drew its first frame): no canned slide. The panel stands where the finger
        // is, follows it in and back out until it lets go, then carries on from there at the finger's speed, open or shut
        val pulled = PanelsDrag.following || (PanelsDrag.pending && android.os.SystemClock.uptimeMillis() - PanelsDrag.startedAt < 2000)
        PanelsDrag.pending = false
        if (!pulled) {
            PanelsDrag.closeVel = Float.NaN
            p.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .9f, stiffness = 380f))
            return@LaunchedEffect
        }
        p.snapTo(PanelsDrag.progress)
        if (PanelsDrag.following) androidx.compose.runtime.snapshotFlow { PanelsDrag.following to PanelsDrag.progress }.first { (f, v) -> if (f) p.snapTo(v); !f }
        if (PanelsDrag.open) {
            PanelsDrag.closeVel = Float.NaN
            p.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .9f, stiffness = 380f), initialVelocity = PanelsDrag.velocity)
        } else closing.value = true
    }
    // the window always goes once it is closing: a drag that touched the panel during the slide stopped the animation, onGone never came, and the
    // invisible window kept every touch on the screen until the panel was opened and shut again
    LaunchedEffect(closing.value) {
        if (!closing.value) return@LaunchedEffect
        // let go by a finger: it slides on shut from where it was, at that finger's speed; otherwise (a tap outside, Back, an app opened) the usual slide
        val v = PanelsDrag.closeVel; PanelsDrag.closeVel = Float.NaN
        kotlinx.coroutines.withTimeoutOrNull(ms + 400L) { runCatching {
            if (!v.isNaN()) p.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 420f), initialVelocity = v.coerceAtMost(0f))
            else p.animateTo(0f, tween((ms * .8f).toInt(), easing = FastOutSlowInEasing))
        } }
        onGone()
    }
    return p
}

/** The edge panel: the panels side by side (swipe across), on the side of the handle that opened it. A tap outside or Back closes it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PanelsUi(c: Context, side: String, closing: MutableState<Boolean>, onGone: () -> Unit) {
    val st = remember(PanelsCfg.rev) { panelStyle(c) }
    val show = rememberShow(closing, onGone)
    val close = { closing.value = true }
    val panels = PanelsCfg.panels.filter { it.on }
    val conf = LocalConfiguration.current
    val screenH = conf.screenHeightDp.dp
    // show.value is read only where the panel is drawn (its layer and the dim), never here: a pull redraws the panel each frame without composing it again,
    // so it follows the finger smoothly on slow and 32-bit phones too
    val dragScope = rememberCoroutineScope()
    val cfgW = with(androidx.compose.ui.platform.LocalDensity.current) { (PanelsCfg.panelWidth.coerceAtLeast(80) + 30).dp.toPx() }
    // how far the panel slides from shut to open (its own width and the gap): a drag moves it exactly as far as the finger goes
    fun wPx() = PanelsDrag.span.takeIf { it > 0f } ?: cfgW
    // let go: on past a fast flick, else open from half way (speeds in panel widths a second, + toward open), carrying on at the finger's speed
    fun settle(vel: Float) {
        if (closing.value) return
        val stay = when { vel > 1.5f -> true; vel < -1.5f -> false; else -> show.value >= .5f }
        if (stay) dragScope.launch { show.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .9f, stiffness = 380f), initialVelocity = vel) }
        else { PanelsDrag.closeVel = vel; close() }
    }
    // the pages of the panel scroll sideways: what they leave unused toward the edge (the first page pushed further right, the last further left) moves the panel
    // itself, so it can be pushed back shut from anywhere on it, without letting go
    val outSign = if (side == "left") -1f else 1f
    val pushBack = remember(side) { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (closing.value || side == "bottom" || available.x * outSign <= 0f && show.value >= 1f) return androidx.compose.ui.geometry.Offset.Zero
            dragScope.launch { show.snapTo((show.value - available.x * outSign / wPx()).coerceIn(0f, 1f)) }
            return androidx.compose.ui.geometry.Offset(available.x, 0f)
        }
        override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
            if (closing.value) return available
            if (show.value < 1f) { settle(-available.x * outSign / wPx()); return available }
            return androidx.compose.ui.unit.Velocity.Zero
        }
    } }
    val dim = PanelsCfg.dim.coerceIn(0f, .9f)
    Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = dim * show.value)) }
        .then(if (side == "bottom") Modifier else Modifier.nestedScroll(pushBack))
        // dragged back toward its edge (on the bars, outside it, or anywhere when it has one page), the panel follows and closes when let go past a third
        .then(if (side == "bottom") Modifier.pointerInput(side) {
            // the bottom panel closes when pulled down past a third of its height
            val hPx = size.height * .45f
            val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectVerticalDragGestures(
                onDragStart = { vt.resetTracking() },
                onDragEnd = { settle(-vt.calculateVelocity().y / hPx) },
                onDragCancel = { settle(0f) },
            ) { ch, d -> ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position); if (!closing.value) dragScope.launch { show.snapTo((show.value - d / hPx).coerceIn(0f, 1f)) } }
        } else Modifier.pointerInput(side) {
            val out = if (side == "left") -1f else 1f
            val vt = androidx.compose.ui.input.pointer.util.VelocityTracker()
            detectHorizontalDragGestures(
                onDragStart = { vt.resetTracking() },
                onDragEnd = { settle(-vt.calculateVelocity().x * out / wPx()) },
                onDragCancel = { settle(0f) },
            ) { ch, d -> ch.consume(); vt.addPosition(ch.uptimeMillis, ch.position); if (!closing.value) dragScope.launch { show.snapTo((show.value - d * out / wPx()).coerceIn(0f, 1f)) } }
        })
        .clickable(remember { MutableInteractionSource() }, null) { close() }) {
        if (panels.isEmpty()) return@Box
        val start = if (PanelsCfg.rememberLast) PanelsCfg.lastPanel.coerceIn(0, panels.lastIndex) else 0
        val pager = rememberPagerState(start) { panels.size }
        LaunchedEffect(pager.currentPage) { if (PanelsCfg.rememberLast) PanelsCfg.saveLast(c, pager.currentPage) }
        val land = conf.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val w = if (side == "bottom") (conf.screenWidthDp * .94f).dp else androidx.compose.animation.core.animateDpAsState(PanelsCfg.widthOf(panels.getOrNull(pager.currentPage), land).dp, label = "pw").value.coerceAtMost((conf.screenWidthDp - 24).dp)
        // a narrow panel shows fewer columns, down to one icon across (each cell needs the icon and a little room)
        val fit = (((w - 20.dp) / (PanelsCfg.iconSize.dp + 18.dp)).toInt()).coerceAtLeast(1)
        // a gap kept free at the top and the bottom (the status bar, the camera hole): in landscape the top of a tall panel was under them
        val edge = if (land) 12.dp else 32.dp
        val h = (screenH * (if (land && PanelsCfg.landOwn) PanelsCfg.landHeight else PanelsCfg.panelHeight).coerceIn(.3f, .95f)).coerceAtMost(screenH - edge * 2)
        // top by default; the upright and the landscape place are set apart
        val bias = -1f + 2f * (if (land) PanelsCfg.panelYLand else PanelsCfg.panelY).coerceIn(0f, 1f)
        val align = when (side) { "left" -> androidx.compose.ui.BiasAlignment(-1f, bias); "bottom" -> Alignment.BottomCenter; else -> androidx.compose.ui.BiasAlignment(1f, bias) }
        val dir = if (side == "left") -1f else 1f
        val shape = RoundedCornerShape(st.corner)
        // the long-press menu lives outside the panel: it takes the width its lines need, however narrow the panel is
        val menu = remember { mutableStateOf<PMenu?>(null) }
        Box(Modifier.align(align).padding(horizontal = 10.dp, vertical = if (side == "bottom") 28.dp else edge).width(w).height(h)
            .graphicsLayer {
                val pv = show.value
                val q = 1f - pv
                if (side != "bottom") PanelsDrag.span = size.width + 30.dp.toPx()
                when (PanelsCfg.anim) {
                    "fade" -> alpha = pv
                    "scale" -> { alpha = pv; scaleX = .86f + .14f * pv; scaleY = .86f + .14f * pv }
                    "rotation" -> { alpha = pv; rotationY = q * 55f * dir; transformOrigin = TransformOrigin(if (dir > 0) 1f else 0f, .5f); cameraDistance = 14f * density }
                    "book" -> { rotationY = q * 90f * dir; transformOrigin = TransformOrigin(if (dir > 0) 1f else 0f, .5f); cameraDistance = 10f * density; alpha = if (pv < .02f) 0f else 1f }
                    "none" -> {}
                    else -> if (side == "bottom") translationY = q * (size.height + 40.dp.toPx()) else translationX = q * (size.width + 30.dp.toPx()) * dir
                }
            }
            .clip(shape).background(st.bg).then(if (st.border != null) Modifier.border(1.dp, st.border, shape) else Modifier)
            .clickable(remember { MutableInteractionSource() }, null) {}) {
            Column(Modifier.fillMaxSize()) {
                if (PanelsCfg.showName) Text(panels.getOrNull(pager.currentPage)?.name.orEmpty(), color = st.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp, start = 16.dp, end = 16.dp), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), beyondViewportPageCount = 1, userScrollEnabled = panels.size > 1) { i ->
                    Box(Modifier.fillMaxSize().padding(horizontal = if (fit <= 1) 4.dp else 10.dp, vertical = 10.dp)) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalPanelFit provides fit, LocalPanelMenu provides menu) { PanelPage(c, panels[i], st, close) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp)) {
                        if (PanelsCfg.showEdit) Box(Modifier.size(34.dp).clip(CircleShape).clickable { close(); PanelsActions.openSettings(c) }, contentAlignment = Alignment.Center) { PanelGlyph("gear", st.sub, 20.dp) }
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                        if (panels.size > 1) panels.indices.forEach { i ->
                            Box(Modifier.padding(3.dp).size(if (i == pager.currentPage) 7.dp else 5.dp).clip(CircleShape).background(if (i == pager.currentPage) st.text else st.sub.copy(alpha = .45f)))
                        }
                    }
                    // the pencil: this panel's own page in the settings (the close button went: a tap outside or Back closes the panel)
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable { close(); panels.getOrNull(pager.currentPage)?.let { PanelsNav.edit = it.id }; PanelsActions.openSettings(c) },
                        contentAlignment = Alignment.Center) { PanelGlyph("edit", st.sub, 19.dp) }
                }
            }
        }
        if (!closing.value) menu.value?.let { m -> ItemMenu(c, m.item, st, m.onRemove, close, align, edge) { menu.value = null } }
    }
}

/** The item whose long-press menu is open, and how to take it off the panel (null: it cannot be). */
private class PMenu(val item: PItem, val onRemove: (() -> Unit)?)
private val LocalPanelMenu = androidx.compose.runtime.staticCompositionLocalOf<MutableState<PMenu?>> { mutableStateOf(null) }

@Composable
private fun PanelPage(c: Context, p: Panel, st: PStyle, close: () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(LocalPanelView provides (if (p.type == "items" || p.type == "tools" || p.type == "contacts") p.style else "grid")) {
    when (p.type) {
        "apps" -> AllAppsPage(c, st, close)
        "contacts" -> ContactsPage(c, p, st, close)
        "recents" -> RecentPage(c, st, close)
        "tools" -> ToolsPage(c, p, st, close)
        "music" -> MusicPage(c, st)
        "widgets" -> WidgetsPage(c, p, st)
        "clipboard" -> ClipboardPage(c, st, close)
        else -> ItemsPage(c, p, st, close)
    }
}

/** An app's icon, loaded off the main thread. */
@Composable
internal fun AppIconImg(c: Context, comp: String, size: Dp, modifier: Modifier = Modifier) {
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    val bmp by produceState<Bitmap?>(null, comp, px, PanelsCfg.rev) { value = withContext(Dispatchers.IO) { PanelsIcons.app(c, comp, px) } }
    Box(modifier.size(size)) { bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize()) } }
}

/** One cell: the picture and, when labels are on, the name under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Cell(label: String, st: PStyle, onClick: () -> Unit, onLong: (() -> Unit)? = null, pic: @Composable () -> Unit) {
    when (LocalPanelView.current) {
        // a card: the picture over its name on a rounded tile of its own
        "cards" -> { Column(Modifier.fillMaxWidth().padding(3.dp).clip(RoundedCornerShape(16.dp)).background(st.tile).combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 6.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            pic()
            Text(label, color = st.text, fontSize = PanelsCfg.labelSize.sp, fontWeight = FontWeight.Medium, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, lineHeight = (PanelsCfg.labelSize + 2).sp, modifier = Modifier.padding(top = 6.dp))
        }; return }
        // a list: one row each, the picture and the name beside it
        "list" -> { Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(14.dp)).background(st.tile.copy(alpha = st.tile.alpha * .6f)).combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            pic()
            Text(label, color = st.text, fontSize = (PanelsCfg.labelSize + 2).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp).weight(1f))
        }; return }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = onClick, onLongClick = onLong).padding(vertical = (PanelsCfg.spacing / 2).dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        pic()
        if (PanelsCfg.labels) Text(label, color = st.text, fontSize = PanelsCfg.labelSize.sp, maxLines = PanelsCfg.labelLines.coerceIn(1, 3), overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, lineHeight = (PanelsCfg.labelSize + 2).sp, modifier = Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp))
    }
}

/** A round tile with a glyph (the actions, the settings pages, links, folders). */
@Composable
private fun GlyphTile(key: String, st: PStyle, on: Boolean? = null) {
    val s = PanelsCfg.iconSize.dp
    Box(Modifier.size(s).clip(CircleShape).background(if (on == true) st.accent else st.tile), contentAlignment = Alignment.Center) {
        PanelGlyph(key, if (on == true) (if (st.accent.red * .3f + st.accent.green * .59f + st.accent.blue * .11f > .6f) Color.Black else Color.White) else st.text, s * .5f)
    }
}

@Composable
private fun ItemPic(c: Context, it: PItem, st: PStyle) {
    val s = PanelsCfg.iconSize.dp
    when (it.kind) {
        "app" -> AppIconImg(c, it.a, s)
        "pair" -> Box(Modifier.size(s)) {
            AppIconImg(c, it.a, s * .64f, Modifier.align(Alignment.TopStart))
            AppIconImg(c, it.b, s * .64f, Modifier.align(Alignment.BottomEnd))
        }
        "contact" -> ContactPic(c, it.b, it.label, s, st)
        "action" -> { val t = PanelsService.instance?.stateTick ?: 0; GlyphTile(PanelsActions.action(it.a)?.glyph ?: "panel", st, remember(t, it.a) { PanelsActions.state(c, it.a) }) }
        "setting" -> GlyphTile("setting", st)
        "web" -> GlyphTile("web", st)
        // a Toolkit tool: its own icon from the look's set on a round tile
        // the compass and the level work right on the panel (a live needle, a live bubble); a tap still opens the full tool
        // a switch tool (flashlight, sound mode, rotation) is lit with the accent while it is on; every tool's tile flips over when tapped
        "tool" -> if (it.a == "compass" || it.a == "compassandlevel" || it.a == "level") PanelPlay.Flip(it, s) { LiveSensorTile(it.a == "level", s, st.tile, st.text) }
            else if (PanelPlay.hasTile(it.a)) PanelPlay.Tile(c, it, s, st.tile, st.text, st.accent) else PanelPlay.Flip(it, s) {
            val tk = PanelsService.instance?.stateTick ?: 0
            val on = PanelPlay.toggle(it.a) != null && remember(tk, PanelPlay.tick[it.a + "|" + it.b], it.a) { PanelPlay.lit(c, it.a) }
            val ink = if (on) (if (st.accent.red * .3f + st.accent.green * .59f + st.accent.blue * .11f > .6f) Color.Black else Color.White) else st.text
            Box(Modifier.size(s).clip(CircleShape).background(if (on) st.accent else st.tile), contentAlignment = Alignment.Center) {
                com.umutk.pulse.PIcon(com.umutk.pulse.features.ToolkitCatalog.find(it.a)?.icon ?: "toolbox", ink, s * .5f)
            }
        }
        "folder" -> Box(Modifier.size(s).clip(RoundedCornerShape(s * .28f)).background(st.tile).padding(s * .12f)) {
            val kids = it.kids.take(4)
            Column(verticalArrangement = Arrangement.spacedBy(s * .04f)) {
                kids.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(s * .04f)) {
                    row.forEach { k -> if (k.kind == "app") AppIconImg(c, k.a, s * .34f) else Box(Modifier.size(s * .34f).clip(CircleShape).background(st.sub.copy(alpha = .4f))) }
                } }
            }
        }
        else -> GlyphTile("panel", st)
    }
}

internal fun itemLabel(c: Context, it: PItem): String = it.label.ifBlank {
    when (it.kind) {
        "app" -> PanelsIcons.label(c, it.a)
        "pair" -> PanelsIcons.label(c, it.a) + " + " + PanelsIcons.label(c, it.b)
        "action" -> PanelsActions.name(it.a)
        "setting" -> PanelsActions.SETTINGS.firstOrNull { s -> s.first == it.a }?.let { s -> tr(s.second, s.third) } ?: it.a.substringAfterLast('.')
        "web" -> it.a.removePrefix("https://").removePrefix("http://").substringBefore('/')
        "folder" -> tr("Folder", "Klasör")
        "tool" -> com.umutk.pulse.features.ToolkitCatalog.find(it.a)?.let { t -> tr(t.label, t.trLabel) } ?: it.a
        else -> it.a
    }
}

/** The person's own icons, with folders that open over the panel; a long press offers the pop-up window, split screen, app info and removal. */
@Composable
private fun ItemsPage(c: Context, p: Panel, st: PStyle, close: () -> Unit) {
    var folder by remember { mutableStateOf<PItem?>(null) }
    val menu = LocalPanelMenu.current
    val cols = (if (p.cols > 0) p.cols else PanelsCfg.cols).coerceIn(1, 8)
    // a tool that is not played on the panel opens its own small window over the app in front, so the panel gets out of its way
    fun tap(it: PItem) { if (it.kind == "folder") folder = it else if (!PanelPlay.tap(c, it)) { PanelsActions.open(c, it); if (PanelsCfg.autoClose || it.kind == "tool") close() } }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(GridCells.Fixed(fitCols(cols)), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp, Alignment.CenterVertically)) {
            items(p.items) { it ->
                val label = remember(it) { itemLabel(c, it) }
                Cell(label, st, { tap(it) }, {
                    if (it.kind != "folder") menu.value = PMenu(it, if (PanelsCfg.lockItems) null else ({
                        PanelsCfg.panels = PanelsCfg.panels.map { q -> if (q.id == p.id) q.copy(items = q.items - it) else q }; PanelsCfg.save(c)
                    }))
                }) { ItemPic(c, it, st) }
            }
            // the Add tile only shows on an empty panel; items are added in the panel settings
            if (p.items.isEmpty()) item { Cell(tr("Add", "Ekle"), st, { close(); PanelsNav.edit = p.id; PanelsActions.openSettings(c) }) { GlyphTile("add", st) } }
        }
        folder?.let { f ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(st.bg.copy(alpha = 1f)).clickable(remember { MutableInteractionSource() }, null) { folder = null }.padding(10.dp)) {
                Column {
                    Text(itemLabel(c, f), color = st.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
                    LazyVerticalGrid(GridCells.Fixed(fitCols(cols)), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp)) {
                        items(f.kids) { k -> val l = remember(k) { itemLabel(c, k) }; Cell(l, st, { folder = null; tap(k) }) { ItemPic(c, k, st) } }
                    }
                }
            }
        }
    }
}

/** The long-press menu of an item: a card over the whole screen at the panel's side, as wide as its longest line. */
@Composable
private fun ItemMenu(c: Context, m: PItem, st: PStyle, onRemove: (() -> Unit)?, close: () -> Unit, align: Alignment, edge: Dp, dismiss: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    // solid in every theme: the tile colour laid over the panel's own colour
    val bg = st.tile.compositeOver(st.bg.copy(alpha = 1f))
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f))
        // a finger moving on the menu or around it never drags the panel underneath
        .pointerInput(Unit) { detectDragGestures { ch, _ -> ch.consume() } }
        .clickable(remember { MutableInteractionSource() }, null) { dismiss() }) {
        Column(Modifier.align(align).padding(horizontal = 10.dp, vertical = edge)
            .widthIn(min = 180.dp, max = (LocalConfiguration.current.screenWidthDp - 20).dp).width(IntrinsicSize.Max)
            .clip(shape).background(bg).then(if (st.border != null) Modifier.border(1.dp, st.border, shape) else Modifier)
            .clickable(remember { MutableInteractionSource() }, null) {}
            .verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            Text(itemLabel(c, m), color = st.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (m.kind == "app") {
                MenuRow("popup", tr("Open in a pop-up window", "Açılır pencerede aç"), st, dismiss) { PanelsActions.popup(c, m.a); close() }
                MenuRow("split", tr("Open in split screen", "Bölünmüş ekranda aç"), st, dismiss) { PanelsActions.launch(c, m.a, adjacent = true); close() }
                MenuRow("info", tr("App info", "Uygulama bilgisi"), st, dismiss) { PanelsActions.appInfo(c, m.a.substringBefore('/')); close() }
                MenuRow("edit", tr("Change icon and name", "İkonu ve adı değiştir"), st, dismiss) { close(); PanelsNav.icon = m.a; PanelsActions.openSettings(c) }
            }
            // the counter, the water glasses and the stopwatch go back to zero here
            if (m.kind == "tool" && m.a in setOf("counter", "water", "stopwatch")) MenuRow("rotate", tr("Set back to zero", "Sıfırla"), st, dismiss) { PanelPlay.reset(c, m) }
            if (onRemove != null) MenuRow("trash", tr("Remove from the panel", "Panelden kaldır"), st, dismiss) { onRemove() }
        }
    }
}

@Composable
private fun MenuRow(g: String, t: String, st: PStyle, dismiss: () -> Unit, f: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { f(); dismiss() }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PanelGlyph(g, st.text, 20.dp); Spacer(Modifier.width(14.dp)); Text(t, color = st.text, fontSize = 14.sp)
    }
}

/** Every app, with a search box on top. */
@Composable
private fun AllAppsPage(c: Context, st: PStyle, close: () -> Unit) {
    val apps by produceState<List<LaunchApp>>(emptyList(), PanelsCfg.appSort) { value = withContext(Dispatchers.IO) { PanelsIcons.apps(c) } }
    var q by remember { mutableStateOf("") }
    val menu = LocalPanelMenu.current
    val shown = apps.filter { it.comp !in PanelsCfg.hiddenApps && it.pkg !in PanelsCfg.hiddenApps && (q.isBlank() || it.label.contains(q.trim(), ignoreCase = true)) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (PanelsCfg.quickSearch) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(20.dp)).background(st.tile).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PanelGlyph("search", st.sub, 18.dp); Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (q.isEmpty()) Text(tr("Search apps", "Uygulama ara"), color = st.sub, fontSize = 14.sp)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = st.text, fontSize = 14.sp), cursorBrush = SolidColor(st.accent), modifier = Modifier.fillMaxWidth())
                }
            }
            LazyVerticalGrid(GridCells.Fixed(fitCols(PanelsCfg.cols.coerceIn(1, 8))), Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp)) {
                items(shown, key = { it.comp }) { a -> Cell(a.label, st, { PanelsActions.launch(c, a.comp); if (PanelsCfg.autoClose) close() }, { menu.value = PMenu(PItem("app", a.comp), null) }) { AppIconImg(c, a.comp, PanelsCfg.iconSize.dp) } }
            }
        }
    }
}

/** A contact's photo, or its first letter on a tile. */
@Composable
private fun ContactPic(c: Context, photo: String, name: String, s: Dp, st: PStyle) {
    val bmp by produceState<Bitmap?>(null, photo) {
        value = if (photo.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val u = android.net.Uri.parse(photo)
                val stream = if (u.toString().startsWith("content://com.android.contacts/contacts/lookup")) ContactsContract.Contacts.openContactPhotoInputStream(c.contentResolver, ContactsContract.Contacts.lookupContact(c.contentResolver, u))
                    else c.contentResolver.openInputStream(u)
                stream?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Box(Modifier.size(s).clip(CircleShape).background(st.tile), contentAlignment = Alignment.Center) {
        val b = bmp
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(name.take(1).uppercase(), color = st.text, fontSize = (s.value * .42f).sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A contact read from the phone: name, the first number, the photo and the lookup link. */
internal data class PContact(val name: String, val number: String, val photo: String, val lookup: String)

/** The favourite (starred) contacts of the phone. */
internal fun starredContacts(c: Context): List<PContact> = runCatching {
    if (c.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return@runCatching emptyList()
    val out = ArrayList<PContact>()
    c.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        ContactsContract.Contacts.PHOTO_THUMBNAIL_URI, ContactsContract.Contacts.LOOKUP_KEY), "${ContactsContract.Contacts.STARRED}=1", null,
        ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)?.use { cur ->
        while (cur.moveToNext()) {
            val id = cur.getLong(0)
            val num = c.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID}=?", arrayOf(id.toString()), "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC")?.use { p -> if (p.moveToFirst()) p.getString(0) else null }.orEmpty()
            val lookup = ContactsContract.Contacts.getLookupUri(id, cur.getString(3) ?: "").toString()
            out += PContact(cur.getString(1).orEmpty(), num, cur.getString(2).orEmpty(), lookup)
        }
    }
    out
}.getOrDefault(emptyList())

/** The favourite contacts and the ones added to this panel; a tap calls, writes or opens (settings). */
@Composable
private fun ContactsPage(c: Context, p: Panel, st: PStyle, close: () -> Unit) {
    val starred by produceState<List<PContact>?>(null) { value = withContext(Dispatchers.IO) { starredContacts(c) } }
    val own = p.items.filter { it.kind == "contact" }
    val all = own + starred.orEmpty().filter { s -> own.none { it.a == s.number && s.number.isNotBlank() } }.map { PItem("contact", it.number, it.photo.ifBlank { it.lookup }, it.name) }
    if (starred != null && all.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PanelGlyph("person", st.sub, 34.dp)
            Text(if (c.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                tr("Allow contacts in Panels' settings to see your favourites here.", "Favorilerini burada görmek için Panels ayarlarından kişilere izin ver.")
                else tr("Star contacts in your contacts app, or add them in Panels' settings.", "Kişiler uygulamasında kişileri yıldızla ya da Panels ayarlarından ekle."),
                color = st.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        }
        return
    }
    LazyVerticalGrid(GridCells.Fixed(fitCols(PanelsCfg.cols.coerceIn(1, 6))), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp)) {
        items(all) { it -> Cell(it.label, st, { PanelsActions.open(c, it); if (PanelsCfg.autoClose) close() }) { ContactPic(c, it.b, it.label, PanelsCfg.iconSize.dp, st) } }
    }
}

/** The apps used last; a tap goes back to one. */
@Composable
private fun RecentPage(c: Context, st: PStyle, close: () -> Unit) {
    val list by produceState<List<String>?>(null) { value = withContext(Dispatchers.IO) { PanelsActions.recentPackages(c, PanelsCfg.recDays, 16) } }
    val l = list ?: return
    if (l.isEmpty()) { UsageHint(c, st); return }
    val menu = LocalPanelMenu.current
    Box(Modifier.fillMaxSize()) {
    LazyVerticalGrid(GridCells.Fixed(fitCols(PanelsCfg.cols.coerceIn(1, 8))), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp)) {
        items(l, key = { it }) { p -> val label = remember(p, PanelsCfg.rev) { PanelsIcons.label(c, p) }; Cell(label, st, { PanelsActions.launch(c, p); if (PanelsCfg.autoClose) close() }, { menu.value = PMenu(PItem("app", p), null) }) { AppIconImg(c, p, PanelsCfg.iconSize.dp) } }
    }
    }
}

@Composable
private fun UsageHint(c: Context, st: PStyle) {
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        PanelGlyph("clock", st.sub, 34.dp)
        Text(tr("No recent apps yet. Usage access lets Panels see them.", "Henüz son uygulama yok. Kullanım erişimi Panels'in onları görmesini sağlar."),
            color = st.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        Text(tr("Allow usage access", "Kullanım erişimine izin ver"), color = st.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).clickable {
                runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

/** The quick switches; on ones are filled with the accent. */
@Composable
private fun ToolsPage(c: Context, p: Panel, st: PStyle, close: () -> Unit) {
    val items = p.items.ifEmpty { listOf("wifi", "bluetooth", "torch", "rotate", "dnd", "sound").map { PItem("action", it) } }
    LazyVerticalGrid(GridCells.Fixed(fitCols(PanelsCfg.cols.coerceIn(2, 6))), Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PanelsCfg.spacing.dp)) {
        items(items) { it ->
            val label = remember(it) { itemLabel(c, it) }
            val toggle = it.kind == "action" && PanelsActions.action(it.a)?.toggle == true
            Cell(label, st, { if (!PanelPlay.tap(c, it)) { PanelsActions.open(c, it); if (it.kind == "tool" || (!toggle && PanelsCfg.autoClose)) close() } }) { ItemPic(c, it, st) }
        }
    }
}

private val LISTENERS = listOf("com.umutk.pulse.extras.notifhist.NotifHistListener", "com.umutk.pulse.extras.island.IslandListenerService",
    "com.umutk.pulse.extras.lyrics.LyricsListenerService", "com.umutk.pulse.features.NoteCounter")

private fun activeController(c: Context): MediaController? {
    val msm = c.getSystemService(MediaSessionManager::class.java) ?: return null
    for (cls in LISTENERS) {
        val list = runCatching { msm.getActiveSessions(ComponentName(c, cls)) }.getOrNull() ?: continue
        return list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
    }
    return null
}

private fun mediaKey(c: Context, code: Int) = runCatching {
    val am = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
    am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
}

/** What is playing: the cover, the title, and the buttons (they work with any player, even without notification access). */
@Composable
private fun MusicPage(c: Context, st: PStyle) {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    val mc = remember(tick) { activeController(c) }
    val md = mc?.metadata
    val title = md?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE).orEmpty()
    val artist = md?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST) ?: md?.getString(android.media.MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
    val art = md?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART)
    val playing = mc?.playbackState?.state == PlaybackState.STATE_PLAYING || (mc == null && runCatching { (c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager).isMusicActive }.getOrDefault(false))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.fillMaxWidth(.72f).aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(st.tile), contentAlignment = Alignment.Center) {
            if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else PanelGlyph("music", st.sub, 48.dp)
        }
        Text(com.umutk.pulse.extras.music.shownTitle(title).ifBlank { tr("Nothing playing", "Çalan bir şey yok") }, color = st.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 14.dp, start = 8.dp, end = 8.dp))
        if (artist.isNotBlank()) Text(artist, color = st.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(46.dp).clip(CircleShape).clickable { mc?.transportControls?.skipToPrevious() ?: mediaKey(c, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); tick++ }, contentAlignment = Alignment.Center) { PanelGlyph("prev", st.text, 24.dp) }
            Box(Modifier.size(60.dp).clip(CircleShape).background(st.accent).clickable {
                if (mc != null) { if (playing) mc.transportControls.pause() else mc.transportControls.play() } else mediaKey(c, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); tick++
            }, contentAlignment = Alignment.Center) { PanelGlyph(if (playing) "pause" else "play", if (st.accent.red * .3f + st.accent.green * .59f + st.accent.blue * .11f > .6f) Color.Black else Color.White, 26.dp) }
            Box(Modifier.size(46.dp).clip(CircleShape).clickable { mc?.transportControls?.skipToNext() ?: mediaKey(c, android.view.KeyEvent.KEYCODE_MEDIA_NEXT); tick++ }, contentAlignment = Alignment.Center) { PanelGlyph("next", st.text, 24.dp) }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { PanelsActions.run(c, "voldown") }, contentAlignment = Alignment.Center) { PanelGlyph("voldown", st.sub, 20.dp) }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable { PanelsActions.run(c, "volup") }, contentAlignment = Alignment.Center) { PanelGlyph("volup", st.sub, 20.dp) }
        }
    }
}

/** Home-screen widgets placed on this panel, one under the other. */
@Composable
private fun WidgetsPage(c: Context, p: Panel, st: PStyle) {
    if (p.widgets.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            PanelGlyph("widgets", st.sub, 34.dp)
            Text(tr("Add widgets to this panel in Panels' settings.", "Bu panele Panels ayarlarından widget ekle."), color = st.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
        }
        return
    }
    val host = remember { com.umutk.pulse.extras.launcher.LauncherWidgetHost.get(c).also { runCatching { it.startListening() } } }
    val mgr = remember { AppWidgetManager.getInstance(c) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        p.widgets.forEach { id ->
            val info = remember(id) { mgr.getAppWidgetInfo(id) } ?: return@forEach
            val hDp = (info.minHeight / c.resources.displayMetrics.density).coerceIn(60f, 360f)
            Box(Modifier.fillMaxWidth().height(hDp.dp).clip(RoundedCornerShape(14.dp)).background(st.tile)) {
                AndroidView({ ctx -> host.createView(ctx, id, info).apply { setAppWidget(id, info) } }, Modifier.fillMaxSize())
            }
        }
    }
}

// ---- recent apps (Pulse's own, in place of One UI Home's) ----

/** Pulse's recent apps: cards across (or a grid, or a list) with the picture each app had; swipe a card up or tap ✕ to close it, Close all ends them all. */
@Composable
internal fun RecentsUi(c: Context, closing: MutableState<Boolean>, onGone: () -> Unit) {
    val show = rememberShow(closing, onGone)
    val close = { closing.value = true }
    val apps = remember { mutableStateListOf<String>() }
    var loaded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { apps.addAll(withContext(Dispatchers.IO) { PanelsActions.recentPackages(c) }); loaded = true }
    fun kill(p: String) { apps.remove(p); scope.launch(Dispatchers.IO) { PanelsActions.closeApp(c, p) } }
    fun open(p: String) { PanelsActions.launch(c, p); onGone() }
    val pv = show.value
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .78f * pv)).graphicsLayer { alpha = pv; scaleX = .94f + .06f * pv; scaleY = .94f + .06f * pv }
        .clickable(remember { MutableInteractionSource() }, null) { close() }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Recent apps", "Son uygulamalar"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { PanelsActions.openSettings(c); onGone() }, contentAlignment = Alignment.Center) { PanelGlyph("gear", Color.White.copy(alpha = .7f), 20.dp) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (loaded && apps.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { UsageHint(c, PStyle(Color.Black, Color.White, Color.White.copy(alpha = .65f), Color(PanelsCfg.accentColor), 16.dp, null, false, Color.White.copy(alpha = .1f))) }
                else when (PanelsCfg.recStyle) {
                    "grid" -> LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(apps.toList(), key = { it }) { p -> RecentCard(c, p, Modifier.fillMaxWidth().aspectRatio(.62f), { open(p) }) { kill(p) } }
                    }
                    "list" -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(apps.toList(), key = { it }) { p ->
                            val label = remember(p) { PanelsIcons.label(c, p) }
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .08f)).clickable { open(p) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppIconImg(c, p, 40.dp); Spacer(Modifier.width(14.dp))
                                Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Box(Modifier.size(36.dp).clip(CircleShape).clickable { kill(p) }, contentAlignment = Alignment.Center) { PanelGlyph("close", Color.White.copy(alpha = .7f), 18.dp) }
                            }
                        }
                    }
                    else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                        val cw = maxWidth * .64f
                        LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = (maxWidth - cw) / 2), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            items(apps.toList(), key = { it }) { p -> RecentCard(c, p, Modifier.width(cw).fillMaxHeight(.86f), { open(p) }) { kill(p) } }
                        }
                    }
                }
            }
            if (apps.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.Center) {
                Text(tr("Close all", "Tümünü kapat"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = .14f)).clickable {
                        val all = apps.toList(); apps.clear(); scope.launch(Dispatchers.IO) { all.forEach { PanelsActions.closeApp(c, it) } }; close()
                    }.padding(horizontal = 26.dp, vertical = 11.dp))
            }
        }
    }
}

/** One app's card: its name and icon over its picture. Dragged up far enough, it is closed. */
@Composable
private fun RecentCard(c: Context, p: String, modifier: Modifier, onOpen: () -> Unit, onKill: () -> Unit) {
    val label = remember(p) { PanelsIcons.label(c, p) }
    val thumb = remember(p) { PanelsService.thumbs[p] }
    var dy by remember { mutableStateOf(0f) }
    Column(modifier.offset { IntOffset(0, dy.roundToInt()) }.graphicsLayer { alpha = (1f + dy / 900f).coerceIn(.2f, 1f) }
        .pointerInput(p) { detectVerticalDragGestures(onDragEnd = { if (dy < -size.height * .28f) onKill() else dy = 0f }, onDragCancel = { dy = 0f }) { ch, d -> ch.consume(); dy = (dy + d).coerceAtMost(0f) } }) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIconImg(c, p, 26.dp); Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.size(30.dp).clip(CircleShape).clickable { onKill() }, contentAlignment = Alignment.Center) { PanelGlyph("close", Color.White.copy(alpha = .75f), 16.dp) }
        }
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = 80.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF1B1B1D)).clickable { onOpen() }, contentAlignment = Alignment.Center) {
            if (thumb != null && PanelsCfg.recThumbs) Image(thumb.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
            else AppIconImg(c, p, 64.dp)
        }
    }
}

/** How many columns fit the panel's width (set by the panel for its pages). */
internal val LocalPanelFit = androidx.compose.runtime.compositionLocalOf { 8 }

@Composable
internal fun fitCols(n: Int): Int = when (LocalPanelView.current) { "list" -> 1; "cards" -> ((n + 1) / 2).coerceIn(1, 3); else -> n }.coerceAtMost(LocalPanelFit.current).coerceAtLeast(1)

/** How this panel lays its items out: grid (round icons), cards or list (see [Panel.style]). */
internal val LocalPanelView = androidx.compose.runtime.compositionLocalOf { "grid" }

/** A panel being pulled out of a handle: it follows the finger ([progress], 0..1) until [release]. */
internal object PanelsDrag {
    var following by androidx.compose.runtime.mutableStateOf(false)
    var progress by androidx.compose.runtime.mutableFloatStateOf(0f)
    var open by androidx.compose.runtime.mutableStateOf(true)
    var startedAt = 0L
    /** A pull started and its window has not yet taken it up (a pull let go before the first frame still counts as one). */
    var pending = false
    /** The finger's speed when it let go, in panel widths a second (+ toward open), so the panel settles on from that speed. */
    var velocity = 0f
    /** How far the panel slides from shut to open, in px, as last laid out (0: not yet known), so the handle maps the finger onto it exactly. */
    var span = 0f
    /** Set when a finger let the panel go toward shut: the closing slide carries on at this speed (widths a second, + toward open). NaN: none. */
    var closeVel = Float.NaN
    fun start() { progress = 0f; open = true; pending = true; velocity = 0f; closeVel = Float.NaN; following = true; startedAt = android.os.SystemClock.uptimeMillis() }
    fun release(stay: Boolean, vel: Float = 0f) { velocity = vel; if (!stay) closeVel = vel; open = stay; following = false }
}

/** A round tile that is the tool itself: a compass needle that points north, or a level's bubble, from the phone's sensors while the panel is open. */
@androidx.compose.runtime.Composable
private fun LiveSensorTile(level: Boolean, s: androidx.compose.ui.unit.Dp, bg: androidx.compose.ui.graphics.Color, ink: androidx.compose.ui.graphics.Color) {
    val c = androidx.compose.ui.platform.LocalContext.current
    var az by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var tx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var ty by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    androidx.compose.runtime.DisposableEffect(level) {
        val sm = c.getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager
        val rot = FloatArray(9); val ori = FloatArray(3)
        val l = object : android.hardware.SensorEventListener {
            override fun onSensorChanged(e: android.hardware.SensorEvent) {
                if (e.sensor.type == android.hardware.Sensor.TYPE_ROTATION_VECTOR) {
                    android.hardware.SensorManager.getRotationMatrixFromVector(rot, e.values); android.hardware.SensorManager.getOrientation(rot, ori)
                    val d = Math.toDegrees(ori[0].toDouble()).toFloat(); var diff = d - az; while (diff > 180) diff -= 360; while (diff < -180) diff += 360; az += diff * .25f
                } else { tx += ((-e.values[0] / 9.81f).coerceIn(-1f, 1f) - tx) * .3f; ty += ((e.values[1] / 9.81f).coerceIn(-1f, 1f) - ty) * .3f }
            }
            override fun onAccuracyChanged(sn: android.hardware.Sensor?, a: Int) {}
        }
        val sensor = sm.getDefaultSensor(if (level) android.hardware.Sensor.TYPE_ACCELEROMETER else android.hardware.Sensor.TYPE_ROTATION_VECTOR)
        if (sensor != null) sm.registerListener(l, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(l) }
    }
    androidx.compose.foundation.Canvas(Modifier.size(s).clip(CircleShape).background(bg)) {
        val r = size.minDimension / 2f; val cx = size.width / 2f; val cy = size.height / 2f
        drawCircle(ink.copy(alpha = .35f), r * .82f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
        if (level) {
            drawLine(ink.copy(alpha = .35f), androidx.compose.ui.geometry.Offset(cx - r * .3f, cy), androidx.compose.ui.geometry.Offset(cx + r * .3f, cy), 1.5f)
            drawLine(ink.copy(alpha = .35f), androidx.compose.ui.geometry.Offset(cx, cy - r * .3f), androidx.compose.ui.geometry.Offset(cx, cy + r * .3f), 1.5f)
            val flat = kotlin.math.abs(tx) < .03f && kotlin.math.abs(ty) < .03f
            drawCircle(if (flat) androidx.compose.ui.graphics.Color(0xFF4CD964) else ink, r * .2f, androidx.compose.ui.geometry.Offset(cx + tx * r * .6f, cy + ty * r * .6f))
        } else {
            rotate(-az, androidx.compose.ui.geometry.Offset(cx, cy)) {
                val n = androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy - r * .7f); lineTo(cx + r * .14f, cy); lineTo(cx - r * .14f, cy); close() }
                val so = androidx.compose.ui.graphics.Path().apply { moveTo(cx, cy + r * .7f); lineTo(cx + r * .14f, cy); lineTo(cx - r * .14f, cy); close() }
                drawPath(n, androidx.compose.ui.graphics.Color(0xFFE5484D)); drawPath(so, ink.copy(alpha = .8f))
            }
        }
    }
}

