/*
 * Pulse Circle to Search: the tappable words over the capture. Replaces the offline translator
 * module's Rust selection (a 39 MB native library) with plain Kotlin over the phone's own text
 * reading (com.umutk.pulse.ai.Ocr), so Pulse ships no extra native code for it. GPL-3.0.
 * The selection model (line index, drag from a word, handles, underline instead of boxes) follows TextGrab's SelectableOcrView (MIT, see THIRD_PARTY.md).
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.umutk.pulse.tr
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min

/** A word box by its centre and size (picture pixels), the shape the screen's code reads. */
data class OcrBox(val cx: Float, val cy: Float, val width: Float, val height: Float) {
    val left get() = cx - width / 2f
    val right get() = cx + width / 2f
    val top get() = cy - height / 2f
    val bottom get() = cy + height / 2f
}

/** One recognised word, in reading order, with the number of its line and of its row (lines side by side share a row). */
data class OcrWord(val text: String, val bounds: OcrBox, val lineIndex: Int, val row: Int = lineIndex)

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

private fun selectionText(words: List<OcrWord>, s: Int, e: Int): String {
    val sb = StringBuilder()
    var row = -1
    for (i in s..e) {
        val w = words.getOrNull(i) ?: continue
        if (sb.isNotEmpty()) { if (w.row != row) sb.append('\n') else if (!com.umutk.pulse.extras.cts.utils.LineReader.joins(sb.last(), w.text.firstOrNull() ?: ' ')) sb.append(' ') }
        sb.append(w.text); row = w.row
    }
    return sb.toString()
}

/** The selected words merged into one box per line. */
private fun selectionPills(words: List<OcrWord>, s: Int, e: Int): List<OcrBox> =
    (s..e).mapNotNull { words.getOrNull(it) }.groupBy { it.lineIndex }.values.map { ws -> unionBox(ws) }

private fun unionBox(ws: List<OcrWord>): OcrBox {
    val l = ws.minOf { it.bounds.left }; val r = ws.maxOf { it.bounds.right }
    val t = ws.minOf { it.bounds.top }; val b = ws.maxOf { it.bounds.bottom }
    return OcrBox((l + r) / 2f, (t + b) / 2f, r - l, b - t)
}

/** Each recognised line as one box (for the selectable-text underline). */
internal fun lineBoxes(words: List<OcrWord>): List<OcrBox> = words.groupBy { it.lineIndex }.values.map { unionBox(it) }

/** Puts [text] on the clipboard as ONE entry; the same text twice in a row is not added again. */
internal fun copyOnce(context: Context, text: String) {
    if (text.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val now = runCatching { cm.primaryClip?.takeIf { it.itemCount == 1 }?.getItemAt(0)?.text?.toString() }.getOrNull()
    if (now == text) return
    runCatching { cm.setPrimaryClip(ClipData.newPlainText("text", text)) }
}

/** Reads a selected text aloud with the phone's own voice (Turkish for a Turkish text, else English); one engine, made when first needed. */
internal object CtsSpeech {
    private var tts: android.speech.tts.TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    fun say(context: Context, text: String) {
        if (text.isBlank()) return
        app = context.applicationContext
        val t = tts
        if (t != null && ready) { speak(t, text); return }
        pending = text
        if (t == null) tts = com.umutk.pulse.Voice.make(context.applicationContext) { status ->
            ready = status == android.speech.tts.TextToSpeech.SUCCESS
            val p = pending; pending = null
            if (ready && p != null) tts?.let { speak(it, p) }
        }
    }
    private var app: Context? = null
    private fun speak(t: android.speech.tts.TextToSpeech, text: String) {
        val loc = if (com.umutk.pulse.extras.cts.data.looksTurkish(text)) java.util.Locale("tr", "TR") else java.util.Locale.US
        app?.let { com.umutk.pulse.Voice.prepare(it, t, loc) } ?: run { t.language = loc }
        t.speak(text.take(3900), android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "cts")
    }
    fun stop() { runCatching { tts?.stop() } }
}

private class SelectionCallback(
    private val context: Context,
    private val text: () -> String,
    private val rect: () -> android.graphics.Rect,
    private val selectAll: () -> Unit,
    private val canSelectAll: () -> Boolean,
    private val webSearch: ((String) -> Unit)?,
    private val finished: () -> Unit,
    private val copied: () -> Unit = {},
) : ActionMode.Callback2() {
    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
        menu.add(0, 1, 0, android.R.string.copy)
        menu.add(0, 2, 1, android.R.string.selectAll)
        menu.add(0, 3, 2, tr("Share", "Paylaş"))
        menu.add(0, 4, 3, tr("Search", "Ara"))
        menu.add(0, 5, 4, tr("Listen", "Dinle"))
        menu.add(0, 6, 1, tr("Call", "Ara (telefon)"))
        return true
    }
    // a phone number picked: Call comes in the same bar (no separate popup for numbers)
    private fun phone(t: String) = t.trim().let { x -> x.count { it.isDigit() } in 7..15 && Regex("^[+()0-9 .\\-]{7,22}$").matches(x) && !Regex("^\\d{1,3}([.]\\d{3})+$").matches(x) }
    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean { menu.findItem(2)?.isVisible = canSelectAll(); menu.findItem(6)?.isVisible = phone(text()); return true }
    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
        val t = text()
        when (item.itemId) {
            1 -> { copyOnce(context, t); copied() }
            2 -> { selectAll(); return true }
            3 -> runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            4 -> webSearch?.invoke(t) ?: runCatching { context.startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, t).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            5 -> CtsSpeech.say(context, t)
            6 -> runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + t.filter { it.isDigit() || it == '+' })).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            else -> return false
        }
        mode.finish(); return true
    }
    override fun onDestroyActionMode(mode: ActionMode) = finished()
    override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) { outRect.set(rect()) }
}

/** The subtle mark under recognised text and things a tap can pick: a soft dark edge with a light line on it, readable on light and dark captures. */
/** The text that can be picked, marked like a soft highlighter (a fill over the line, not a line under it). */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.selectableHighlight(x0: Float, x1: Float, top: Float, bottom: Float, alpha: Float) {
    if (x1 - x0 < 2f || alpha <= 0f) return
    drawRoundRect(Color(0xFF60A5FA).copy(alpha = .22f * alpha), Offset(x0, top), androidx.compose.ui.geometry.Size(x1 - x0, bottom - top), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.selectableUnderline(x0: Float, x1: Float, y: Float, alpha: Float) {
    if (x1 - x0 < 2f || alpha <= 0f) return
    val w = 1.5.dp.toPx()
    drawLine(Color.Black.copy(alpha = .30f * alpha), Offset(x0, y + w * .6f), Offset(x1, y + w * .6f), w * 2.2f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = .70f * alpha), Offset(x0, y), Offset(x1, y), w, StrokeCap.Round)
}

/**
 * Lens-style text selection over the capture, after TextGrab's SelectableOcrView: no boxes around words, only a thin underline under the
 * recognised lines. A tap picks a word (a second tap on it, its line); a drag that starts on text selects from that word at once, word by word
 * and line by line; the two ends have handles, and the system's text bar offers Copy (one clipboard entry), Select all, Share and Search.
 * A drag that starts off the text is left to the screen (circle drawing).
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
    // the selection's bounds in root pixels (null when nothing is picked): the results sheet opens just below it
    onSelectionBounds: (android.graphics.Rect?) -> Unit = {},
    // false while the results sheet is over the picture: the Copy / Select all bar goes away (the pick itself stays)
    showMenu: Boolean = true,
    // Copy pressed: the results sheet drops to the bottom and waits there
    onCopied: () -> Unit = {},
) {
    // the whole pick goes to the search on one line (a line break cut it to its first line, a few words), up to the length a search takes
    val onWebSearch: ((String) -> Unit)? = onWebSearch?.let { f -> { q: String -> f(q.replace(Regex("\\s+"), " ").trim().take(2000)) } }
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val magnifier = remember(view) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Magnifier(view) else null }
    DisposableEffect(magnifier) { onDispose { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss() } }

    val index = remember(words) { LineIndex(words) }
    val lines = remember(words) { lineBoxes(words) }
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
    val boundsCb = rememberUpdatedState(onSelectionBounds)
    LaunchedEffect(contentRect, has) { boundsCb.value(if (has && !contentRect.isEmpty) android.graphics.Rect(contentRect) else null) }
    // the underline comes in quickly with the words (no scan wait)
    val shown = remember(words) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(words) { shown.animateTo(1f, tween(140)) }

    fun recompute() {
        val s = selStart ?: return; val e = selEnd ?: return; val c = coords ?: return
        val t = fitTransform(c.size.width.toFloat(), c.size.height.toFloat(), imageWidth, imageHeight)
        val pills = selectionPills(words, s, e); if (pills.isEmpty()) return
        val a = c.localToRoot(Offset(t.mapX(pills.minOf { it.left }), t.mapY(pills.minOf { it.top })))
        val b = c.localToRoot(Offset(t.mapX(pills.maxOf { it.right }), t.mapY(pills.maxOf { it.bottom })))
        contentRect = android.graphics.Rect(a.x.toInt(), a.y.toInt(), b.x.toInt(), b.y.toInt())
    }

    // text picked by a drag or a handle stays picked, with its bar (Copy, Select all, Search) and handles to adjust; only a circle drawn over text searches at once
    var autoSearch by remember { mutableStateOf(0) }
    LaunchedEffect(pendingSelectRegion) {
        val r = pendingSelectRegion ?: return@LaunchedEffect
        var first: Int? = null; var last: Int? = null
        words.forEachIndexed { i, w -> val b = w.bounds; if (b.right >= r.left && b.left <= r.right && b.bottom >= r.top && b.top <= r.bottom) { if (first == null) first = i; last = i } }
        selStart = first; selEnd = last
        if (first != null) { recompute(); autoSearch++ }
        onSelectRegionHandled()
    }

    // the panel slides up the moment the finger lifts (a short beat lets a handle grabbed right after still move the pick)
    // every pick opens the panel (a tap on a word, a drag, a handle moved), once per text; the bar above (Copy, Select all) stays, and the panel pulls shut with a finger
    var lastAutoQ by remember { mutableStateOf("") }
    LaunchedEffect(has) { if (!has) lastAutoQ = "" }
    LaunchedEffect(autoSearch, selStart, selEnd, dragging) {
        if (dragging || selStart == null) return@LaunchedEffect
        kotlinx.coroutines.delay(if (autoSearch == 0) 220 else 120)
        val q = textNow.value
        if (q.isNotBlank() && !dragging && q != lastAutoQ) { lastAutoQ = q; onWebSearch?.invoke(q) }
    }
    var mode by remember { mutableStateOf<ActionMode?>(null) }
    LaunchedEffect(has, dragging, selStart, selEnd, showMenu) {
        if (has && !dragging && showMenu) {
            if (mode == null) mode = view.startActionMode(SelectionCallback(context, { textNow.value }, { rectNow.value },
                { if (words.isNotEmpty()) { selStart = 0; selEnd = words.size - 1; recompute() } },
                { words.isNotEmpty() && !(selStart == 0 && selEnd == words.size - 1) }, onWebSearch, { mode = null }, { autoSearch = 0; lastAutoQ = textNow.value; onCopied() }), ActionMode.TYPE_FLOATING)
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
        // the grab point is the knob under the word (drawn 9 dp below its foot), so a touch on the knob is the grab
        fun handleOf(i: Int, end: Boolean): Offset { val b = words[i].bounds; val tt = t(); return Offset(tt.mapX(if (end) b.right else b.left), tt.mapY(b.bottom) + 9.dp.toPx()) }
        fun nearest(p: Offset): Int? { val tt = t(); return index.nearestWord(tt.unmapX(p.x), tt.unmapY(p.y)).takeIf { it >= 0 } }
        fun setSel(a: Int, b: Int) {
            val s = min(a, b); val e = max(a, b)
            if (s != selStart || e != selEnd) {
                if (selStart != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selStart = s; selEnd = e; recompute()
            }
        }
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val s0 = selStart; val e0 = selEnd
            val grab = 44.dp.toPx() / scaleNow.value // a wide invisible area around each knob
            val handle = if (s0 != null && e0 != null) when {
                (down.position - handleOf(s0, false)).getDistance() < grab -> 0
                (down.position - handleOf(e0, true)).getDistance() < grab -> 1
                else -> -1
            } else -1
            if (handle >= 0) {
                down.consume()
                val fixed = if (handle == 0) e0!! else s0!!
                // the word is looked up where the dragged word sits, not under the finger: the knob is below the word, so the finger's
                // own place was already the next line down and the selection jumped a line wider
                val grabbed = if (handle == 0) s0!! else e0!!
                val gb = words[grabbed].bounds; val gt = t()
                val off = Offset(gt.mapX(if (handle == 0) gb.left else gb.right), gt.mapY((gb.top + gb.bottom) / 2f)) - down.position
                while (true) {
                    val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    ch.consume(); dragging = true
                    nearest(ch.position + off)?.let { setSel(fixed, it) }
                    loupe(ch.position)
                }
                dragging = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss()
            } else {
                val tt0 = t()
                val hitSlop = 12.dp.toPx() / tt0.scale
                val downWord = index.wordAt(tt0.unmapX(down.position.x), tt0.unmapY(down.position.y), hitSlop).takeIf { it >= 0 }
                var moved = false; var anchored = false
                val lpMs = android.view.ViewConfiguration.getLongPressTimeout().toLong()
                while (true) {
                    // a finger held still sends no event: the long press is waited for with a timeout, not only noticed on the next move
                    val waitLp = !anchored && longPressDrag && !moved && downWord != null
                    val ev = if (waitLp) withTimeoutOrNull((lpMs - (android.os.SystemClock.uptimeMillis() - down.uptimeMillis)).coerceAtLeast(1L)) { awaitPointerEvent() } else awaitPointerEvent()
                    if (ev == null) {
                        anchored = true; dragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selStart = downWord; selEnd = downWord; recompute()
                        continue
                    }
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    // a tap on a word is the word's: the screen's own tap (double tap picks everything) does not see it
                    if (!ch.pressed) { if (!moved && downWord != null) ch.consume(); break }
                    if (!moved && (ch.position - down.position).getDistance() > slop) {
                        moved = true
                        // a drag that starts on text selects that text at once (any direction, word by word, line by line), as Lens does;
                        // a drag that starts off the text still draws the circle
                        if (downWord != null) {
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
                    nearest(ch.position)?.let { setSel(downWord!!, it) }
                    loupe(ch.position)
                }
                if (anchored) { dragging = false; if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) magnifier?.dismiss() }
                else if (!moved) {
                    // a tap on text picks that word at once (no drag needed), a second tap its whole line; a tap off the text clears the pick
                    if (downWord == null) { selStart = null; selEnd = null }
                    else if (s0 == downWord && e0 == downWord) {
                        // a second tap on the picked word takes its whole line
                        val ln = index.lineOf(downWord); selStart = ln.first; selEnd = ln.last; recompute()
                    } else { selStart = downWord; selEnd = downWord; recompute() }
                }
            }
        }
    }) {
        val t = fitTransform(size.width, size.height, imageWidth, imageHeight)
        // selectable text: one thin underline per recognised line, no boxes
        val gap = 2.dp.toPx()
        val ua = shown.value * (if (has) .55f else 1f)
        lines.forEach { b -> selectableHighlight(t.mapX(b.left), t.mapX(b.right), t.mapY(b.top), t.mapY(b.bottom), ua) }
        val s = selStart ?: return@Canvas; val e = selEnd ?: return@Canvas
        // only the selection is highlighted
        selectionPills(words, s, e).forEach { p ->
            val pad = 3.dp.toPx()
            // a light, faded highlight: the words under it stay readable
            drawRoundRect(Color(0x2E60A5FA), Offset(t.mapX(p.left) - pad, t.mapY(p.top) - pad), Size(p.width * t.scale + pad * 2, p.height * t.scale + pad * 2), CornerRadius(6.dp.toPx()))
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

/** While the text is being read: the words found so far get a softly breathing underline (no boxes). */
@Composable
fun ScanAnimationOverlay(regions: DetectedRegions, modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "scan").animateFloat(.35f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    Canvas(modifier) {
        val t = fitTransform(size.width, size.height, regions.imageWidth, regions.imageHeight)
        val gap = 2.dp.toPx()
        regions.boxes.forEach { b -> selectableHighlight(t.mapX(b.left), t.mapX(b.right), t.mapY(b.top), t.mapY(b.bottom), pulse) }
    }
}
