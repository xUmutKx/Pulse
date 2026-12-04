package com.umutk.pulse.extras.launcher

import android.appwidget.AppWidgetManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.umutk.pulse.PIcon
import com.umutk.pulse.PButton
import com.umutk.pulse.WinAlert
import com.umutk.pulse.T
import com.umutk.pulse.tr
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.withTimeoutOrNull

/** x, y, width, height of a widget on the desktop, in dp. */
private fun posOf(id: Int, i: Int, minW: Int, minH: Int, cell: Pair<Float, Float>? = null): FloatArray =
    LauncherPrefs.widgetPos[id]?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 4 }?.toFloatArray()
        // the first size of a widget fits the grid: as many whole cells as its own smallest size needs
        ?: cell?.let { (cw, ch) -> floatArrayOf(cw * (i % 2), ch * (1 + i * 2), cw * Math.ceil((minW.coerceAtLeast(60) / cw).toDouble()).toFloat().coerceAtLeast(1f), ch * Math.ceil((minH.coerceAtLeast(60) / ch).toDouble()).toFloat().coerceAtLeast(1f)) }
        ?: floatArrayOf(12f + (i % 3) * 12f, 96f + i * 40f, (if (minW in 1..90) minW.coerceAtLeast(84) else minW.coerceAtLeast(110)).toFloat(), (if (minH in 1..90) minH.coerceAtLeast(84) else minH.coerceAtLeast(110)).toFloat())

/**
 * The widgets of the Windows desktops, placed where the user wants them: a long press puts a widget in its edit mode (a grip moves it, the cross removes it, the
 * corner resizes it, the gear opens its options). The positions are kept per widget in the launcher settings.
 */
@Composable
fun DesktopWidgetLayer() {
    val ctx = LocalContext.current
    val host = LauncherWidgetHost.get(ctx)
    val mgr = AppWidgetManager.getInstance(ctx)
    val placed = LauncherPrefs.widgets
    DisposableEffect(host) { host.startListening(); onDispose { host.stopListening() } }
    if (placed.isEmpty()) return
    // the grid of the desktop icons (the columns and rows set for this way of holding the phone) is also the grid of the widgets while they snap
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val land = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val gridCols = if (land) LauncherPrefs.deskColsLand else LauncherPrefs.deskColsPort
        val gridRows = if (land) LauncherPrefs.deskRowsLand else LauncherPrefs.deskRowsPort
        val cell: Pair<Float, Float>? = if (LauncherPrefs.snapWidgets) (maxWidth.value / gridCols.coerceAtLeast(1)) to (maxHeight.value / gridRows.coerceAtLeast(1)) else null
        // a widget is being edited: a tap anywhere outside it ends the editing (no need to find the check mark)
        if (WidgetEdit.id != null) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { WidgetEdit.id = null } })
        placedWidgets().forEachIndexed { i, w ->
            val info = mgr.getAppWidgetInfo(w.id) ?: return@forEachIndexed
            key(w.id) { DesktopWidget(w, i, info, cell, (maxWidth.value / gridCols.coerceAtLeast(1)) to (maxHeight.value / gridRows.coerceAtLeast(1))) }
        }
    }
}

/** Which widget is in edit mode (a placed widget's id, -1 the clock); null when none. A long press on a widget sets it, the check mark clears it. */
object WidgetEdit { var id by mutableStateOf<Int?>(null) }

/** A long press that is only watched, never consumed: the widget under it keeps getting its touches. */
internal fun Modifier.longPressEdit(key: Any, enabled: Boolean = true, onLong: () -> Unit): Modifier = pointerInput(key, enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val timeout = viewConfiguration.longPressTimeoutMillis
        val slop = viewConfiguration.touchSlop
        val held = withTimeoutOrNull<Unit>(timeout) {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull
                if (!c.pressed || (c.position - down.position).getDistance() > slop) return@withTimeoutOrNull
            }
        }
        if (held == null) onLong()
    }
}

/**
 * A long press that goes on as a drag: after the hold the widget is in its edit mode and follows the finger at once, with no small grip to hit. Until the hold is done nothing is
 * taken from the widget, so its taps work; once it is done the touch belongs to the drag. [onDrag] gets the finger's step in px, [onEnd] the lifting.
 */
internal fun Modifier.longPressMove(key: Any, enabled: Boolean = true, onLong: () -> Unit, onDrag: (androidx.compose.ui.geometry.Offset) -> Unit, onEnd: () -> Unit): Modifier = pointerInput(key, enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val timeout = viewConfiguration.longPressTimeoutMillis
        val slop = viewConfiguration.touchSlop
        val held = withTimeoutOrNull<Unit>(timeout) {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull
                if (!c.pressed || (c.position - down.position).getDistance() > slop) return@withTimeoutOrNull
            }
        }
        if (held == null) {
            onLong()
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.firstOrNull { it.id == down.id } ?: break
                if (!c.pressed) { c.consume(); onEnd(); break }
                val step = c.positionChange()
                if (step != androidx.compose.ui.geometry.Offset.Zero) onDrag(step)
                c.consume()
            }
        }
    }
}

/** A coordinate moved to the nearest cell line of a grid of [cell] dp (the widget's own value when it is free). */
private fun snapTo(v: Float, cell: Float?, min: Float = 0f): Float = if (cell == null || cell <= 0f) v else (Math.round(v / cell) * cell).coerceAtLeast(min)

/** The round grip of the edit mode. */
@Composable
internal fun EditDot(icon: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    Box(modifier.size(26.dp).clip(CircleShape).background(Color(0xCC000000)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), contentAlignment = Alignment.Center) {
        PIcon(icon, Color.White, 15.dp)
    }
}

/** The options of one widget: its size in steps, back to the first size, and taking it off the desktop. */
@Composable
private fun WidgetOptions(w: Float, h: Float, onSize: (Float, Float) -> Unit, onReset: () -> Unit, onRemove: () -> Unit, onClose: () -> Unit) {
    WinAlert(onDismissRequest = onClose,
        title = { Text(tr("Gadget options", "Gadget seçenekleri")) },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                listOf(Triple(tr("Width", "Genişlik"), w, true), Triple(tr("Height", "Yükseklik"), h, false)).forEach { (name, v, isW) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$name  ${v.toInt()}", modifier = Modifier.weight(1f))
                        PButton("−") { if (isW) onSize((w - 20f).coerceAtLeast(80f), h) else onSize(w, (h - 20f).coerceAtLeast(60f)) }
                        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                        PButton("+") { if (isW) onSize((w + 20f).coerceAtMost(1200f), h) else onSize(w, (h + 20f).coerceAtMost(1600f)) }
                    }
                }
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    PButton(tr("Reset size", "Boyutu sıfırla")) { onReset() }
                    PButton(tr("Remove", "Kaldır")) { onRemove() }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), onClick = onClose) })
}

/**
 * The resize frame of a held widget, as Supernova's (Launcher3's): an outline with a round handle on each side. A drag that starts near an edge
 * (on either side of it, no small dot to find) moves that edge, near a corner both of its edges; the widget follows in whole grid cells, at least
 * one, the left and top edges moving the widget so the opposite edge stays where it is. A drag from the middle moves the whole widget.
 */
@Composable
private fun DesktopWidget(w: PlacedWidget, index: Int, info: android.appwidget.AppWidgetProviderInfo, cell: Pair<Float, Float>?, grid: Pair<Float, Float>) {
    val ctx = LocalContext.current
    val host = LauncherWidgetHost.get(ctx)
    val d = LocalDensity.current.density
    val p = posOf(w.id, index, info.minWidth, info.minHeight, cell)
    fun cur() = posOf(w.id, index, info.minWidth, info.minHeight, cell)
    fun put(x: Float, y: Float, wd: Float, hd: Float) { LauncherPrefs.widgetPos = LauncherPrefs.widgetPos + (w.id to "$x,$y,$wd,$hd") }
    // on the grid, a lifted finger leaves the widget on the nearest cell lines, and its size is whole cells (at least one)
    fun settle() { val q = cur(); put(snapTo(q[0], cell?.first), snapTo(q[1], cell?.second), snapTo(q[2], cell?.first, cell?.first ?: 0f), snapTo(q[3], cell?.second, cell?.second ?: 0f)); LauncherPrefs.save(ctx) }
    val editing = WidgetEdit.id == w.id && !LauncherPrefs.lockLayout
    var options by remember { mutableStateOf(false) }
    // each step of a resize glides to its new cells instead of jumping
    val spec = androidx.compose.animation.core.tween<Float>(110)
    val ax by androidx.compose.animation.core.animateFloatAsState(p[0], spec, label = "wx")
    val ay by androidx.compose.animation.core.animateFloatAsState(p[1], spec, label = "wy")
    val aw by androidx.compose.animation.core.animateFloatAsState(p[2], spec, label = "ww")
    val ah by androidx.compose.animation.core.animateFloatAsState(p[3], spec, label = "wh")
    var moving by remember { mutableStateOf(false) }
    val x = if (moving) p[0] else ax; val y = if (moving) p[1] else ay
    Box(Modifier.offset(x.dp, y.dp).size(aw.dp, ah.dp)
        // hold the widget, then drag it: it needs no grip; a plain tap still reaches the widget (its own app opens)
        .longPressMove(w.id, !LauncherPrefs.lockLayout && !editing, { WidgetEdit.id = w.id; moving = true }, { step -> val q = cur(); put((q[0] + step.x / d).coerceAtLeast(0f), (q[1] + step.y / d).coerceAtLeast(0f), q[2], q[3]) }, { moving = false; settle() })) {
        AndroidView(
            factory = { c -> host.createView(c, w.id, info) },
            update = { it.setAppWidget(w.id, info); it.updateAppWidgetSize(null, p[2].toInt(), p[3].toInt(), p[2].toInt(), p[3].toInt()) },
            modifier = Modifier.fillMaxSize(),
        )
        if (editing) {
            val (gw, gh) = grid
            Box(Modifier.matchParentSize().pointerInput(w.id, gw, gh) {
                val band = 28.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pw = size.width.toFloat(); val ph = size.height.toFloat()
                    val bx = minOf(band, pw / 3f); val by = minOf(band, ph / 3f)
                    val l = down.position.x < bx; val r = down.position.x > pw - bx
                    val t = down.position.y < by; val b = down.position.y > ph - by
                    val edge = l || r || t || b
                    val s = cur()
                    var total = androidx.compose.ui.geometry.Offset.Zero
                    var moved = false
                    if (!edge) moving = true
                    while (true) {
                        val e = awaitPointerEvent()
                        val c = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) { c.consume(); break }
                        val step = c.positionChange()
                        if (step == androidx.compose.ui.geometry.Offset.Zero) continue
                        c.consume(); moved = true
                        total += step
                        val dx = total.x / d; val dy = total.y / d
                        if (!edge) { put((s[0] + dx).coerceAtLeast(0f), (s[1] + dy).coerceAtLeast(0f), s[2], s[3]); continue }
                        // the moved edges land on whole cells; the size never goes under one cell
                        var nx = s[0]; var ny = s[1]; var nw = s[2]; var nh = s[3]
                        if (r) nw = maxOf(gw, Math.round((s[2] + dx) / gw) * gw)
                        if (b) nh = maxOf(gh, Math.round((s[3] + dy) / gh) * gh)
                        if (l) { val right = s[0] + s[2]; nx = minOf(right - gw, maxOf(0f, Math.round((s[0] + dx) / gw) * gw)); nw = right - nx }
                        if (t) { val bottom = s[1] + s[3]; ny = minOf(bottom - gh, maxOf(0f, Math.round((s[1] + dy) / gh) * gh)); nh = bottom - ny }
                        if (nx != cur()[0] || ny != cur()[1] || nw != cur()[2] || nh != cur()[3]) put(nx, ny, nw, nh)
                    }
                    moving = false
                    if (moved) settle() else if (!edge) WidgetEdit.id = null
                }
            }) {
                androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
                    val sw = 2.dp.toPx(); val rad = 7.dp.toPx(); val col = Color(0xFFFFFFFF)
                    drawRoundRect(col, topLeft = androidx.compose.ui.geometry.Offset(sw, sw), size = androidx.compose.ui.geometry.Size(size.width - sw * 2, size.height - sw * 2),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
                    listOf(androidx.compose.ui.geometry.Offset(sw, size.height / 2), androidx.compose.ui.geometry.Offset(size.width - sw, size.height / 2),
                        androidx.compose.ui.geometry.Offset(size.width / 2, sw), androidx.compose.ui.geometry.Offset(size.width / 2, size.height - sw)).forEach {
                        drawCircle(Color(0x66000000), rad + 1.dp.toPx(), it); drawCircle(col, rad, it)
                    }
                }
            }
            // remove and options sit above the frame, out of the edges' way
            androidx.compose.foundation.layout.Row(Modifier.align(Alignment.TopCenter).offset(y = (-34).dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                EditDot("settings", Modifier) { options = true }
                EditDot("delete", Modifier) { WidgetEdit.id = null; removeWidget(ctx, w.id) }
                EditDot("check", Modifier) { WidgetEdit.id = null }
            }
        }
    }
    if (options) WidgetOptions(p[2], p[3], { nw, nh -> put(p[0], p[1], nw, nh); LauncherPrefs.save(ctx) },
        { LauncherPrefs.widgetPos = LauncherPrefs.widgetPos - w.id; LauncherPrefs.save(ctx) },
        { options = false; WidgetEdit.id = null; removeWidget(ctx, w.id) }, { options = false })
}
