/*
 * Pulse Circle to Search: the tappable words over the capture. Replaces the offline translator
 * module's Rust selection (a 39 MB native library) with plain Kotlin over the phone's own text
 * reading (com.umutk.pulse.ai.Ocr), so Pulse ships no extra native code for it. GPL-3.0.
 */
package com.umutk.pulse.extras.cts.ocr

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Magnifier
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.umutk.pulse.tr
import kotlin.math.max
import kotlin.math.min

/** A word box by its centre and size (picture pixels), the shape the screen's code reads. */
data class OcrBox(val cx: Float, val cy: Float, val width: Float, val height: Float) {
    val left get() = cx - width / 2f
    val right get() = cx + width / 2f
    val top get() = cy - height / 2f
    val bottom get() = cy + height / 2f
}

/** One recognised word, in reading order, with the number of its line. */
data class OcrWord(val text: String, val bounds: OcrBox, val lineIndex: Int)

/** The words of one capture, in the picture's pixel space. */
data class ImageWordSelection(val imageWidth: Int, val imageHeight: Int, val sourceWords: List<OcrWord>)

/** The boxes found so far (for the scan shimmer), in the picture's pixel space. */
data class DetectedRegions(val imageWidth: Int, val imageHeight: Int, val boxes: List<OcrBox>)

/** The picture drawn with ContentScale.Fit inside the overlay: picture pixels <-> overlay pixels. */
internal class FitTransform(val scale: Float, val dx: Float, val dy: Float) {
    fun mapX(x: Float) = dx + x * scale
    fun mapY(y: Float) = dy + y * scale
    fun unmapX(x: Float) = (x - dx) / scale
    fun unmapY(y: Float) = (y - dy) / scale
}

internal fun fitTransform(w: Float, h: Float, iw: Int, ih: Int): FitTransform {
    if (iw <= 0 || ih <= 0) return FitTransform(1f, 0f, 0f)
    val s = min(w / iw, h / ih)
    return FitTransform(s, (w - iw * s) / 2f, (h - ih * s) / 2f)
}

private fun wordAt(words: List<OcrWord>, x: Float, y: Float): Int? {
    val pad = 6f
    words.forEachIndexed { i, w -> val b = w.bounds; if (x >= b.left - pad && x <= b.right + pad && y >= b.top - pad && y <= b.bottom + pad) return i }
    return null
}

/** The word nearest to a point: the line under it first, then the nearest word on that line. */
private fun nearestWord(words: List<OcrWord>, x: Float, y: Float): Int? {
    if (words.isEmpty()) return null
    var best = -1; var bestD = Float.MAX_VALUE
    words.forEachIndexed { i, w ->
        val b = w.bounds
        val dy = if (y < b.top) b.top - y else if (y > b.bottom) y - b.bottom else 0f
        val dx = if (x < b.left) b.left - x else if (x > b.right) x - b.right else 0f
        val d = dy * 4f + dx
        if (d < bestD) { bestD = d; best = i }
    }
    return best.takeIf { it >= 0 }
}

private fun selectionText(words: List<OcrWord>, s: Int, e: Int): String {
    val sb = StringBuilder()
    var line = -1
    for (i in s..e) {
        val w = words.getOrNull(i) ?: continue
        if (sb.isNotEmpty()) sb.append(if (w.lineIndex != line) "\n" else " ")
        sb.append(w.text); line = w.lineIndex
    }
    return sb.toString()
}

/** The selected words merged into one box per line. */
private fun selectionPills(words: List<OcrWord>, s: Int, e: Int): List<OcrBox> =
    (s..e).mapNotNull { words.getOrNull(it) }.groupBy { it.lineIndex }.values.map { ws ->
        val l = ws.minOf { it.bounds.left }; val r = ws.maxOf { it.bounds.right }
        val t = ws.minOf { it.bounds.top }; val b = ws.maxOf { it.bounds.bottom }
        OcrBox((l + r) / 2f, (t + b) / 2f, r - l, b - t)
    }

private class SelectionCallback(
    private val context: Context,
    private val text: () -> String,
    private val rect: () -> android.graphics.Rect,
    private val selectAll: () -> Unit,
    private val canSelectAll: () -> Boolean,
    private val webSearch: ((String) -> Unit)?,
    private val finished: () -> Unit,
) : ActionMode.Callback2() {
    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
        menu.add(0, 1, 0, android.R.string.copy)
        menu.add(0, 2, 1, android.R.string.selectAll)
        menu.add(0, 3, 2, tr("Share", "Paylaş"))
        menu.add(0, 4, 3, tr("Search", "Ara"))
        return true
    }
    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean { menu.findItem(2)?.isVisible = canSelectAll(); return true }
    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
        val t = text()
        when (item.itemId) {
            1 -> (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("text", t))
            2 -> { selectAll(); return true }
            3 -> runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            4 -> webSearch?.invoke(t) ?: runCatching { context.startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, t).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            else -> return false
        }
        mode.finish(); return true
    }
    override fun onDestroyActionMode(mode: ActionMode) = finished()
    override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) { outRect.set(rect()) }
}

/**
 * Lens-style text selection over the capture: a tap picks a word, a hold anchors and a drag extends it, the two ends have handles,
 * and the system's floating text bar offers Copy, Select all, Share and Search. A plain drag is left to the screen (circle drawing).
 */
@Composable
fun WordSelectionOverlay(
    words: List<OcrWord>,
    imageWidth: Int,
    imageHeight: Int,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    onSelectionChanged: (Boolean) -> Unit = {},
    clearSelectionSignal: Int = 0,
    longPressDrag: Boolean = false,
    pendingSelectRegion: android.graphics.Rect? = null,
    onSelectRegionHandled: () -> Unit = {},
    onWebSearch: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val magnifier = remember(view) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Magnifier(view) else null }
    DisposableEffect(magnifier) { onDispose { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss() } }

    var selStart by remember(words) { mutableStateOf<Int?>(null) }
    var selEnd by remember(words) { mutableStateOf<Int?>(null) }
    var dragging by remember { mutableStateOf(false) }
    var contentRect by remember { mutableStateOf(android.graphics.Rect()) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val scaleNow = rememberUpdatedState(scale)
    val has = selStart != null && selEnd != null
    LaunchedEffect(has, words) { onSelectionChanged(has) }
    LaunchedEffect(clearSelectionSignal) { if (clearSelectionSignal != 0) { selStart = null; selEnd = null } }
    val textNow = rememberUpdatedState(if (has) selectionText(words, selStart!!, selEnd!!) else "")
    val rectNow = rememberUpdatedState(contentRect)

    fun recompute() {
        val s = selStart ?: return; val e = selEnd ?: return; val c = coords ?: return
        val t = fitTransform(c.size.width.toFloat(), c.size.height.toFloat(), imageWidth, imageHeight)
        val pills = selectionPills(words, s, e); if (pills.isEmpty()) return
        val a = c.localToRoot(Offset(t.mapX(pills.minOf { it.left }), t.mapY(pills.minOf { it.top })))
        val b = c.localToRoot(Offset(t.mapX(pills.maxOf { it.right }), t.mapY(pills.maxOf { it.bottom })))
        contentRect = android.graphics.Rect(a.x.toInt(), a.y.toInt(), b.x.toInt(), b.y.toInt())
    }

    LaunchedEffect(pendingSelectRegion) {
        val r = pendingSelectRegion ?: return@LaunchedEffect
        var first: Int? = null; var last: Int? = null
        words.forEachIndexed { i, w -> val b = w.bounds; if (b.right >= r.left && b.left <= r.right && b.bottom >= r.top && b.top <= r.bottom) { if (first == null) first = i; last = i } }
        selStart = first; selEnd = last
        if (first != null) recompute()
        onSelectRegionHandled()
    }

    var mode by remember { mutableStateOf<ActionMode?>(null) }
    LaunchedEffect(has, dragging, selStart, selEnd) {
        if (has && !dragging) {
            if (mode == null) mode = view.startActionMode(SelectionCallback(context, { textNow.value }, { rectNow.value },
                { if (words.isNotEmpty()) { selStart = 0; selEnd = words.size - 1; recompute() } },
                { words.isNotEmpty() && !(selStart == 0 && selEnd == words.size - 1) }, onWebSearch, { mode = null }), ActionMode.TYPE_FLOATING)
            else mode?.invalidate()
        } else { mode?.finish(); mode = null }
    }
    DisposableEffect(Unit) { onDispose { mode?.finish() } }

    Canvas(modifier.onGloballyPositioned { coords = it }.pointerInput(words, imageWidth, imageHeight, longPressDrag) {
        val slop = viewConfiguration.touchSlop
        fun t() = fitTransform(size.width.toFloat(), size.height.toFloat(), imageWidth, imageHeight)
        fun loupe(p: Offset) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
            val m = magnifier ?: return; val root = (coords ?: return).localToRoot(p)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) m.show(root.x, root.y, root.x, root.y - m.height.toFloat()) else m.show(root.x, root.y)
        }
        fun handleOf(i: Int, end: Boolean): Offset { val b = words[i].bounds; val tt = t(); return Offset(tt.mapX(if (end) b.right else b.left), tt.mapY(b.bottom)) }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val s0 = selStart; val e0 = selEnd
            val grab = 28.dp.toPx() / scaleNow.value
            val handle = if (s0 != null && e0 != null) when {
                (down.position - handleOf(s0, false)).getDistance() < grab -> 0
                (down.position - handleOf(e0, true)).getDistance() < grab -> 1
                else -> -1
            } else -1
            if (handle >= 0) {
                down.consume()
                val fixed = if (handle == 0) e0!! else s0!!
                while (true) {
                    val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    ch.consume(); dragging = true
                    val tt = t()
                    nearestWord(words, tt.unmapX(ch.position.x), tt.unmapY(ch.position.y))?.let { selStart = min(fixed, it); selEnd = max(fixed, it) }
                    recompute(); loupe(ch.position)
                }
                dragging = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss()
            } else {
                val tt0 = t()
                val downWord = wordAt(words, tt0.unmapX(down.position.x), tt0.unmapY(down.position.y))
                var moved = false; var anchored = false
                while (true) {
                    val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    if (!moved && (ch.position - down.position).getDistance() > slop) {
                        moved = true
                        // a finger drawn along a line of text (sideways, starting on a word) selects that text at once, as a highlighter does;
                        // drags that start off the text or go up and down still draw the circle
                        val d = ch.position - down.position
                        if (!anchored && downWord != null && kotlin.math.abs(d.x) > kotlin.math.abs(d.y) * 1.6f) {
                            anchored = true; dragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selStart = downWord; selEnd = downWord; recompute()
                        }
                    }
                    if (!anchored && longPressDrag && !moved && downWord != null && ch.uptimeMillis - down.uptimeMillis >= android.view.ViewConfiguration.getLongPressTimeout()) {
                        anchored = true; dragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selStart = downWord; selEnd = downWord; recompute()
                    }
                    if (!anchored) continue
                    ch.consume()
                    val tt = t()
                    nearestWord(words, tt.unmapX(ch.position.x), tt.unmapY(ch.position.y))?.let { selStart = min(downWord!!, it); selEnd = max(downWord, it); recompute() }
                    loupe(ch.position)
                }
                if (anchored) { dragging = false; if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss() }
                else if (!moved) { selStart = downWord; selEnd = downWord; if (downWord != null) recompute() }
            }
        }
    }) {
        val s = selStart ?: return@Canvas; val e = selEnd ?: return@Canvas
        val t = fitTransform(size.width, size.height, imageWidth, imageHeight)
        selectionPills(words, s, e).forEach { p ->
            val pad = 3.dp.toPx()
            drawRoundRect(Color(0x553B82F6), Offset(t.mapX(p.left) - pad, t.mapY(p.top) - pad), Size(p.width * t.scale + pad * 2, p.height * t.scale + pad * 2), CornerRadius(6.dp.toPx()))
        }
        val r = 9.dp.toPx() / scale
        val a = words[s].bounds; val b = words[e].bounds
        val handle = Color(0xFF3B82F6)
        drawLine(handle, Offset(t.mapX(a.left), t.mapY(a.top)), Offset(t.mapX(a.left), t.mapY(a.bottom) + r), 2.dp.toPx() / scale)
        drawCircle(handle, r, Offset(t.mapX(a.left), t.mapY(a.bottom) + r))
        drawLine(handle, Offset(t.mapX(b.right), t.mapY(b.top)), Offset(t.mapX(b.right), t.mapY(b.bottom) + r), 2.dp.toPx() / scale)
        drawCircle(handle, r, Offset(t.mapX(b.right), t.mapY(b.bottom) + r))
    }
}

/** While the text is being read: the boxes found so far shimmer softly. */
@Composable
fun ScanAnimationOverlay(regions: DetectedRegions, modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "scan").animateFloat(.15f, .45f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    Canvas(modifier) {
        val t = fitTransform(size.width, size.height, regions.imageWidth, regions.imageHeight)
        regions.boxes.forEach { b ->
            drawRoundRect(Color.White.copy(alpha = pulse), Offset(t.mapX(b.left), t.mapY(b.top)), Size(b.width * t.scale, b.height * t.scale), CornerRadius(4.dp.toPx()))
        }
    }
}
