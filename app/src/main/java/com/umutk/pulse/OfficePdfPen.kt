package com.umutk.pulse

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The S Pen in the PDF viewer, as on a Samsung tablet: the pen writes straight away (fingers still scroll), the eraser end or the side button held down rubs marks
 * out, and a press of the side button or the pen held still opens a round menu right where the pen is. The floating button (like the old iPhone's) sits at an
 * edge, can be dragged and tucked away, and carries the quick actions the person picks.
 */
object OfPen {
    private const val SP = "office_pdf_pen"
    /** the pen writes without choosing the pen tool first */
    var direct by mutableStateOf(true)
    var barOn by mutableStateOf(true)
    /** pen mode: only the pen writes; a finger on the page always scrolls and pinches, even with the pen tool on (a hand resting on the screen leaves no lines) */
    var penOnly by mutableStateOf(false)
    /** tucked into the edge: only a thin tab shows */
    var barTucked by mutableStateOf(false)
    var barRight by mutableStateOf(true)
    var barY by mutableFloatStateOf(.6f)
    var barItems by mutableStateOf(listOf("pen", "hl", "eraser", "edit", "undo", "color"))
    private var loaded = false

    fun load(c: android.content.Context) {
        if (loaded) return; loaded = true
        val sp = c.getSharedPreferences(SP, 0)
        direct = sp.getBoolean("direct", true); penOnly = sp.getBoolean("pen_only", false); barOn = sp.getBoolean("bar", true); barTucked = sp.getBoolean("tucked", false)
        barRight = sp.getBoolean("right", true); barY = sp.getFloat("y", .6f)
        sp.getString("items", null)?.let { s -> barItems = s.split(',').filter { it.isNotBlank() } }
    }

    fun save(c: android.content.Context) {
        c.getSharedPreferences(SP, 0).edit().putBoolean("direct", direct).putBoolean("pen_only", penOnly).putBoolean("bar", barOn).putBoolean("tucked", barTucked)
            .putBoolean("right", barRight).putFloat("y", barY).putString("items", barItems.joinToString(",")).apply()
    }
}

/** One quick action for the round menu and the floating button: a stable id (kept in the settings), a Fluent icon and whether it is on now. */
class PenAct(val id: String, val label: String, val icon: String, val on: Boolean = false, val enabled: Boolean = true, val long: (() -> Unit)? = null, val click: () -> Unit)

/** True when the point (fractions of the page) touches the mark: within a finger of a line, or inside a text box. */
internal fun annHit(a: PAnn, p: Offset, w: Float, h: Float, paint: android.graphics.Paint, reach: Float): Boolean {
    val x = p.x * w; val y = p.y * h
    if (a.kind >= 2) return annBounds(a, w, h, paint).let { r -> x >= r.left - reach && x <= r.right + reach && y >= r.top - reach && y <= r.bottom + reach }
    val half = w * (if (a.kind == 1) .035f else .004f) * a.size / 2f + reach
    if (a.pts.size == 1) return kotlin.math.hypot(a.pts[0].x * w - x, a.pts[0].y * h - y) <= half
    for (k in 1 until a.pts.size) {
        val ax = a.pts[k - 1].x * w; val ay = a.pts[k - 1].y * h; val bx = a.pts[k].x * w; val by = a.pts[k].y * h
        val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
        val t = if (l2 == 0f) 0f else (((x - ax) * dx + (y - ay) * dy) / l2).coerceIn(0f, 1f)
        if (kotlin.math.hypot(ax + t * dx - x, ay + t * dy - y) <= half) return true
    }
    return false
}

/**
 * The pen on a page. Only a stylus (or its eraser end) is taken: it is read before the page's own tools, so a finger still scrolls, pinches and uses the tool chosen.
 * [tool] is the PDF tool now (0 none, 1 pen, 2 highlighter, 6 eraser); [onLive] shows the line being drawn (null clears it), [onStroke] keeps a finished one,
 * [onErase] rubs out at a point and [onMenu] opens the round menu at a point of the page (pixels).
 */
internal fun Modifier.ofStylus(key: Any?, tool: () -> Int, onLive: (List<Offset>?, Int) -> Unit, onStroke: (List<Offset>, Int) -> Unit,
                               onErase: (Offset) -> Unit, onMenu: (Offset) -> Unit): Modifier = pointerInput(key) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val rub = down.type == PointerType.Eraser
        if (down.type != PointerType.Stylus && !rub) return@awaitEachGesture
        val t = tool()
        val button = currentEvent.buttons.isSecondaryPressed
        val erase = rub || button || t == 6
        val draw = !erase && (t == 1 || t == 2 || (t == 0 && OfPen.direct))
        // the pen on a text tool (add, edit, select) works as a finger; the side button still opens the menu below
        if (!erase && !draw) return@awaitEachGesture
        down.consume()
        val w = size.width.toFloat().coerceAtLeast(1f); val h = size.height.toFloat().coerceAtLeast(1f)
        fun n(o: Offset) = Offset(o.x / w, o.y / h)
        val kind = if (t == 2) 1 else 0
        val pts = arrayListOf(n(down.position))
        var moved = false; var menu = false
        if (erase) onErase(n(down.position))
        while (true) {
            // held still for a moment (the pen or the side button): the round menu opens where the pen is
            val ev = if (!moved && !menu && !rub) withTimeoutOrNull(520L) { awaitPointerEvent(PointerEventPass.Initial) } else awaitPointerEvent(PointerEventPass.Initial)
            if (ev == null) { menu = true; onLive(null, kind); onMenu(down.position); continue }
            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
            if (!moved && (ch.position - down.position).getDistance() > slop) moved = true
            if (!ch.pressed) { ch.consume(); break }
            ch.consume()
            if (menu) continue
            if (erase) { if (moved) onErase(n(ch.position)) }
            else if (moved) { pts += n(ch.position); onLive(pts.toList(), kind) }
        }
        if (menu) return@awaitEachGesture
        if (button && !moved) { onMenu(down.position); return@awaitEachGesture }
        if (draw) { onLive(null, kind); if (moved || pts.size == 1) onStroke(pts.toList(), kind) }
    }
}

private fun penShape(theme: OfTheme, r: androidx.compose.ui.unit.Dp): Shape = if (theme.classic) RectangleShape else RoundedCornerShape(r)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PenCell(theme: OfTheme, a: PenAct, size: androidx.compose.ui.unit.Dp, round: Boolean, onDone: () -> Unit) {
    val pal = theme.pal
    val bg = if (a.on) pal.accent.copy(alpha = .22f) else Color.Transparent
    Box(Modifier.size(size).clip(if (round && !theme.classic) CircleShape else penShape(theme, 10.dp)).background(bg)
        .combinedClickable(enabled = a.enabled, onLongClick = a.long?.let { l -> { l(); onDone() } }) { a.click(); onDone() }.alpha(if (a.enabled) 1f else .4f), contentAlignment = Alignment.Center) {
        PIcon(a.icon, if (a.on) pal.accent else pal.ink, (size.value * .46f).dp)
    }
}

/** The round menu at the pen: the actions in a ring around the point, a close button in the middle. Pops open with a spring, as on a Galaxy. */
@Composable
fun PenWheel(theme: OfTheme, at: Offset, acts: List<PenAct>, onClose: () -> Unit) {
    val pal = theme.pal
    val grow = remember { Animatable(.4f) }
    LaunchedEffect(at) { grow.snapTo(.4f); grow.animateTo(1f, spring(dampingRatio = .62f, stiffness = Spring.StiffnessMedium)) }
    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } }) {
        val d = LocalDensity.current
        val radius = with(d) { 74.dp.toPx() }; val cell = 48.dp; val half = with(d) { (cell / 2).toPx() }
        val edge = radius + half + with(d) { 6.dp.toPx() }
        val cx = at.x.coerceIn(edge, (constraints.maxWidth - edge).coerceAtLeast(edge))
        val cy = at.y.coerceIn(edge, (constraints.maxHeight - edge).coerceAtLeast(edge))
        // the ring behind the buttons
        val ring = with(d) { (radius + half + 8.dp.toPx()) }
        Box(Modifier.offset { IntOffset((cx - ring).roundToInt(), (cy - ring).roundToInt()) }.size(with(d) { (ring * 2).toDp() })
            .graphicsLayer { scaleX = grow.value; scaleY = grow.value; alpha = grow.value.coerceIn(0f, 1f) }
            .shadow(10.dp, CircleShape).clip(CircleShape).background(pal.ribbonBg.copy(alpha = .96f)).border(1.dp, pal.line, CircleShape))
        acts.forEachIndexed { k, a ->
            val ang = Math.toRadians(-90.0 + k * 360.0 / acts.size)
            val x = cx + (radius * grow.value * cos(ang)).toFloat() - half; val y = cy + (radius * grow.value * sin(ang)).toFloat() - half
            Column(Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }.alpha(grow.value.coerceIn(0f, 1f)), horizontalAlignment = Alignment.CenterHorizontally) {
                PenCell(theme, a, cell, true, onClose)
            }
        }
        Box(Modifier.offset { IntOffset((cx - half * .8f).roundToInt(), (cy - half * .8f).roundToInt()) }.size(cell * .8f).clip(CircleShape)
            .background(pal.accent).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 18.dp) }
    }
}

/**
 * The floating button: a soft square with rings (an old iPhone's AssistiveTouch) at an edge of the PDF. Dragged it follows the finger and settles at the nearer
 * edge; a tap opens its panel of quick actions; tucked away only a thin tab is left at the edge, a tap brings it back.
 */
@Composable
fun PenFloat(theme: OfTheme, all: List<PenAct>, onCustomize: () -> Unit) {
    val ctx = LocalContext.current
    val pal = theme.pal
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current
        val btn = 54.dp; val bPx = with(d) { btn.toPx() }; val margin = with(d) { 6.dp.toPx() }
        val maxX = constraints.maxWidth.toFloat(); val maxY = constraints.maxHeight.toFloat()
        val restX = if (OfPen.barRight) maxX - bPx - margin else margin
        val x = remember { Animatable(restX) }; val y = remember { Animatable(OfPen.barY * (maxY - bPx)) }
        LaunchedEffect(OfPen.barRight, maxX) { x.animateTo(if (OfPen.barRight) maxX - bPx - margin else margin, spring(dampingRatio = .7f)) }
        if (OfPen.barTucked) {
            // the thin tab at the edge
            val tabW = 10.dp; val tabPx = with(d) { tabW.toPx() }
            Box(Modifier.offset { IntOffset((if (OfPen.barRight) maxX - tabPx else 0f).roundToInt(), y.value.roundToInt()) }.width(tabW).heightIn(min = btn)
                .clip(penShape(theme, 5.dp)).background(pal.ink.copy(alpha = .35f)).clickable { OfPen.barTucked = false; OfPen.save(ctx) })
            return@BoxWithConstraints
        }
        val items = OfPen.barItems.mapNotNull { id -> all.firstOrNull { it.id == id } }
        if (open) {
            // the panel opens beside the button, towards the middle of the screen
            val cols = 3; val cell = 52.dp; val pad = 8.dp
            val cells = items.size + 2
            val rows = (cells + cols - 1) / cols
            val pw = with(d) { (cell * cols + pad * 2).toPx() }; val ph = with(d) { (cell * rows + pad * 2).toPx() }
            val px = if (OfPen.barRight) (x.value - pw - margin).coerceAtLeast(margin) else (x.value + bPx + margin).coerceAtMost(maxX - pw - margin)
            val py = (y.value + bPx / 2 - ph / 2).coerceIn(margin, (maxY - ph - margin).coerceAtLeast(margin))
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { open = false } })
            Column(Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) }.shadow(12.dp, penShape(theme, 18.dp)).clip(penShape(theme, 18.dp))
                .background(pal.ribbonBg.copy(alpha = .97f)).border(1.dp, pal.line, penShape(theme, 18.dp)).padding(pad)) {
                val cellsList: List<PenAct> = items + PenAct("custom", tr("Customize", "Özelleştir"), "settings") { onCustomize() } +
                    PenAct("tuck", tr("Tuck away", "Kenara gizle"), "eyeOff") { OfPen.barTucked = true; OfPen.save(ctx) }
                cellsList.chunked(cols).forEach { row ->
                    Row { row.forEach { a ->
                        Column(Modifier.width(cell), horizontalAlignment = Alignment.CenterHorizontally) {
                            PenCell(theme, a, 40.dp, false) { open = false }
                            Text(a.label, color = pal.ink, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }
                    } }
                }
            }
        }
        val shape = penShape(theme, 16.dp)
        Box(Modifier.offset { IntOffset(x.value.roundToInt(), y.value.roundToInt()) }.size(btn).alpha(if (open) 1f else .82f).shadow(8.dp, shape).clip(shape)
            .background(if (theme.classic) pal.ribbonBg else Color(0xE6202124)).border(if (theme.classic) 2.dp else 0.dp, pal.line, shape)
            .pointerInput(maxX, maxY) {
                detectDragGestures(onDragEnd = {
                    val right = x.value + bPx / 2 > maxX / 2
                    OfPen.barRight = right; OfPen.barY = (y.value / (maxY - bPx).coerceAtLeast(1f)).coerceIn(0f, 1f); OfPen.save(ctx)
                    scope.launch { x.animateTo(if (right) maxX - bPx - margin else margin, spring(dampingRatio = .7f)) }
                }) { ch, drag ->
                    ch.consume()
                    scope.launch { x.snapTo((x.value + drag.x).coerceIn(0f, maxX - bPx)); y.snapTo((y.value + drag.y).coerceIn(0f, maxY - bPx)) }
                }
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { open = !open }, onLongPress = { onCustomize() }) },
            contentAlignment = Alignment.Center) {
            // three soft rings, as the old floating button
            val ringCol = if (theme.classic) pal.ink else Color.White
            Box(Modifier.size(38.dp).clip(CircleShape).background(ringCol.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(ringCol.copy(alpha = .28f)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(ringCol.copy(alpha = .9f)))
                }
            }
        }
    }
}

/** Which actions the floating button carries: every quick action with a tick, in the order they are listed. */
@Composable
fun PenCustomize(theme: OfTheme, all: List<PenAct>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var chosen by remember { mutableStateOf(OfPen.barItems) }
    WinAlert(onDismissRequest = onClose, title = { Text(tr("Floating button", "Yüzen düğme")) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth().clickable { OfPen.direct = !OfPen.direct; OfPen.save(ctx) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("The pen writes without the pen tool", "Kalem, kalem aracı seçmeden yazsın"), Modifier.weight(1f), fontSize = 14.sp)
                    PSwitch(OfPen.direct, { OfPen.direct = it; OfPen.save(ctx) })
                }
                Row(Modifier.fillMaxWidth().clickable { OfPen.penOnly = !OfPen.penOnly; OfPen.save(ctx) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Pen mode: fingers never draw", "Kalem modu: parmak çizmez"), Modifier.weight(1f), fontSize = 14.sp)
                    PSwitch(OfPen.penOnly, { OfPen.penOnly = it; OfPen.save(ctx) })
                }
                all.forEach { a ->
                    val on = a.id in chosen
                    Row(Modifier.fillMaxWidth().clickable { chosen = if (on) chosen - a.id else chosen + a.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PCheck(on, { chosen = if (it) chosen + a.id else chosen - a.id })
                        Box(Modifier.padding(horizontal = 8.dp)) { PIcon(a.icon, theme.pal.ink, 20.dp) }
                        Text(a.label, Modifier.weight(1f), fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton({ OfPen.barItems = all.map { it.id }.filter { it in chosen }; OfPen.save(ctx); onClose() }) { Text(tr("OK", "Tamam")) } },
        dismissButton = { TextButton(onClose) { Text(tr("Cancel", "İptal")) } })
}

/**
 * Text printed on the page, edited right where it is: the words sit in a box over the line in the page's own ink and paper colour, at the line's height, and a small
 * bar above keeps or drops the change. [at] is the page's corner and [page] its size in pixels, in the frame this is drawn in.
 */
@Composable
fun PdfInlineText(theme: OfTheme, a: PAnn, at: Offset, page: androidx.compose.ui.unit.IntSize, value: String, onChange: (String) -> Unit, onDone: () -> Unit, onCancel: () -> Unit) {
    val pal = theme.pal
    val d = LocalDensity.current
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val x0 = minOf(a.pts[0].x, a.pts[1].x) * page.width; val x1 = maxOf(a.pts[0].x, a.pts[1].x) * page.width
    val y0 = minOf(a.pts[0].y, a.pts[1].y) * page.height; val y1 = maxOf(a.pts[0].y, a.pts[1].y) * page.height
    val lineH = (y1 - y0).coerceAtLeast(with(d) { 14.dp.toPx() })
    val lines = value.count { it == '\n' } + 1
    val left = at.x + x0; val top = at.y + y0
    val paper = if (a.bg != 0) Color(a.bg) else Color.White
    val ink = Color(a.color or 0xFF000000.toInt())
    Box(Modifier.offset { IntOffset(left.roundToInt(), (top - with(d) { 44.dp.toPx() }).roundToInt()) }) {
        Row(Modifier.shadow(6.dp, penShape(theme, 12.dp)).clip(penShape(theme, 12.dp)).background(pal.ribbonBg).border(1.dp, pal.line, penShape(theme, 12.dp)).padding(2.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(penShape(theme, 8.dp)).clickable { onDone() }, contentAlignment = Alignment.Center) { PIcon("check", pal.accent, 20.dp) }
            Box(Modifier.size(36.dp).clip(penShape(theme, 8.dp)).clickable { onCancel() }, contentAlignment = Alignment.Center) { PIcon("close", pal.ink, 18.dp) }
        }
    }
    val w = with(d) { (x1 - x0).coerceAtLeast(60.dp.toPx()).toDp() }
    val h = with(d) { (lineH * lines * 1.05f).toDp() }
    androidx.compose.foundation.text.BasicTextField(value, onChange,
        Modifier.offset { IntOffset(left.roundToInt(), top.roundToInt()) }.width(w).heightIn(min = h).focusRequester(focus)
            .background(paper).border(1.5.dp, pal.accent),
        textStyle = androidx.compose.ui.text.TextStyle(color = ink, fontSize = with(d) { (lineH * .74f).toSp() }, lineHeight = with(d) { lineH.toSp() }),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent))
}
