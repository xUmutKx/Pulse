package com.umutk.pulse.extras.keyboard

import com.umutk.pulse.tr
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.calculator.Sci

/**
 * The tools at the sides of a wide (tablet) keyboard, in the room the keys leave: a number pad that types into the field, and a scientific calculator with a
 * graph of f(x). Chosen per side in Settings > Keyboard > Landscape (left: calculator, right: number pad at first).
 */
@Composable
internal fun RowScope.KbSideTool(kind: String, th: KbTheme, act: KbActions, keyH: Dp, st: KbState? = null) {
    Box(Modifier.weight(.24f).padding(horizontal = 4.dp, vertical = 2.dp)) {
        when (kind) {
            "numpad" -> SideNumpad(th, act, keyH)
            "calc" -> SideCalc(th, act, keyH)
            "notes" -> if (st != null) SideNotes(th, st, act, keyH)
            "tools" -> SideToys(th, keyH)
        }
    }
}

/** Strokes of the side note pad (kept while the keyboard lives): each a list of points with the pen's width. */
internal object KbSidePad {
    val strokes = androidx.compose.runtime.mutableStateListOf<Pair<List<Offset>, Float>>()
    /** True while the side pad is on screen and writing: the keys type into the note, not into the field. */
    @Volatile var typing = false
}

/**
 * Notes beside the keys: the keyboard's own keys write into the note (the field is left alone while it is on), a pen or a finger draws under it
 * (S Pen pressure makes the line thicker), the pad scrolls with the pen off; the note goes into the field or into Notes.
 */
@Composable
private fun SideNotes(th: KbTheme, st: KbState, act: KbActions, keyH: Dp) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var pen by remember { mutableStateOf(true) }
    var eraser by remember { mutableStateOf(false) }
    val scroll = androidx.compose.foundation.rememberScrollState()
    val typing = st.noteDraft != null
    KbSidePad.typing = typing
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { KbSidePad.typing = false; if (st.panel != "notes") st.noteDraft = null } }
    Column(Modifier.fillMaxWidth().height(keyH * 5).clip(RoundedCornerShape(th.radius.dp)).background(th.key)) {
        Row(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            @Composable fun B(key: String, on: Boolean, tap: () -> Unit) {
                val paths = androidx.compose.runtime.remember(key) { (com.umutk.pulse.FluentPaths.map[key] ?: emptyList()).map { androidx.compose.ui.graphics.vector.PathParser().parsePathString(it).toPath() } }
                val tint = if (on) th.accent else th.text
                Box(Modifier.weight(1f).height(30.dp).padding(1.dp).clip(RoundedCornerShape(8.dp)).background(if (on) th.accent.copy(alpha = .25f) else androidx.compose.ui.graphics.Color.Transparent).clickable { act.feedback(); tap() }, contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                        scale(size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) { paths.forEach { drawPath(it, tint) } }
                    }
                }
            }
            B("keyboard", typing) { st.noteDraft = if (typing) null else st.noteDraft ?: "" }
            B("paint_pencil", pen && !eraser) { pen = !(pen && !eraser); eraser = false }
            B("paint_eraser", eraser) { eraser = !eraser; pen = true }
            B("trash", false) { KbSidePad.strokes.clear(); if (typing) st.noteDraft = "" }
            B("paste", false) { st.noteDraft?.takeIf { it.isNotBlank() }?.let { t -> st.noteDraft = null; act.type(t) } }
            B("save", false) {
                val t = st.noteDraft?.trim().orEmpty()
                if (t.isNotEmpty()) runCatching {
                    val now = System.currentTimeMillis()
                    val n = com.umutk.pulse.extras.notes.Note(java.util.UUID.randomUUID().toString(), t.lineSequence().first().take(60), t, now, now)
                    com.umutk.pulse.extras.notes.NotesStore.save(ctx, listOf(n) + com.umutk.pulse.extras.notes.NotesStore.load(ctx))
                    st.noteDraft = ""; st.noteRev++
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll, enabled = !pen)) {
            val padH = keyH * 14
            Text((st.noteDraft ?: "") + if (typing) "|" else "", color = th.text, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(8.dp))
            Canvas(Modifier.fillMaxWidth().height(padH).then(if (pen) Modifier.pointerInput(eraser) {
                awaitEachGesture {
                    val d = awaitFirstDown()
                    val pts = ArrayList<Offset>(); pts += d.position
                    val w = (if (d.type == androidx.compose.ui.input.pointer.PointerType.Stylus) 1.5f + d.pressure * 5f else 3f)
                    if (eraser) {
                        do { val e = awaitPointerEvent(); val p = e.changes.first().position; KbSidePad.strokes.removeAll { s -> s.first.any { (it - p).getDistance() < 24f } }; e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed })
                    } else {
                        KbSidePad.strokes += (pts.toList() to w); val idx = KbSidePad.strokes.lastIndex
                        do {
                            val e = awaitPointerEvent(); val c = e.changes.first()
                            pts += c.position; KbSidePad.strokes[idx] = pts.toList() to w; e.changes.forEach { it.consume() }
                        } while (e.changes.any { it.pressed })
                    }
                }
            } else Modifier)) {
                // ruled lines like a notebook
                var y = 28.dp.toPx(); while (y < size.height) { drawLine(th.sub.copy(alpha = .18f), Offset(0f, y), Offset(size.width, y), 1f); y += 28.dp.toPx() }
                KbSidePad.strokes.forEach { (pts, w) ->
                    if (pts.size == 1) drawCircle(th.text, w, pts[0])
                    else { val path = Path(); path.moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { path.lineTo(it.x, it.y) }; drawPath(path, th.text, style = Stroke(w * 1.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
                }
            }
        }
    }
}

/** Little toolkit toys beside the keys (and in the ⋮ menu): a die, a coin, a counter and a yes/no ball. */
@Composable
internal fun SideToys(th: KbTheme, keyH: Dp) {
    var die by remember { mutableStateOf(0) }
    var coin by remember { mutableStateOf("") }
    var count by remember { mutableStateOf(0) }
    var ball by remember { mutableStateOf("") }
    val h = keyH * .92f
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Cell(th, if (die == 0) "🎲" else "🎲 $die", h, w = 2f) { die = (1..6).random() }
            Cell(th, coin.ifEmpty { "🪙" }, h, w = 2f) { coin = if (Math.random() < .5) tr("Heads", "Yazı") else tr("Tails", "Tura") }
        }
        Row(Modifier.fillMaxWidth()) {
            Cell(th, "−", h, special = true) { count-- }
            Cell(th, "$count", h, w = 2f) { count = 0 }
            Cell(th, "+", h, special = true) { count++ }
        }
        Row(Modifier.fillMaxWidth()) {
            Cell(th, ball.ifEmpty { "🎱" }, h, w = 4f) { ball = listOf(tr("Yes", "Evet"), tr("No", "Hayır"), tr("Maybe", "Belki"), tr("Ask again", "Tekrar sor"), tr("Certainly", "Kesinlikle")).random() }
        }
        Row(Modifier.fillMaxWidth()) {
            Cell(th, "🎲🎲", h, w = 2f) { die = (2..12).random() }
            Cell(th, "1–100", h, w = 2f) { die = (1..100).random() }
        }
    }
}

@Composable
private fun RowScope.Cell(th: KbTheme, label: String, h: Dp, special: Boolean = false, w: Float = 1f, onTap: () -> Unit) {
    Box(Modifier.weight(w).height(h).padding(2.dp).clip(RoundedCornerShape(th.radius.dp)).background(if (special) th.special else th.key).clickable(onClick = onTap),
        contentAlignment = Alignment.Center) {
        Text(label, color = if (special) th.specialText else th.text, fontSize = if (label.length > 3) 12.sp else 16.sp, maxLines = 1)
    }
}

@Composable
private fun SideNumpad(th: KbTheme, act: KbActions, keyH: Dp) {
    val h = keyH * .92f
    fun t(s: String) { act.feedback(); act.type(s) }
    Column(Modifier.fillMaxWidth()) {
        listOf(listOf("7", "8", "9", "/"), listOf("4", "5", "6", "*"), listOf("1", "2", "3", "-"), listOf("0", ".", "=", "+")).forEach { r ->
            Row(Modifier.fillMaxWidth()) { r.forEach { k -> Cell(th, k, h, special = !k[0].isDigit() && k != ".") { t(k) } } }
        }
        Row(Modifier.fillMaxWidth()) {
            Cell(th, ",", h) { t(",") }
            Cell(th, "⌫", h, special = true) { act.feedback(); act.backspace() }
            Cell(th, "↵", h, special = true, w = 2f) { act.feedback(); act.enter() }
        }
    }
}

@Composable
private fun SideCalc(th: KbTheme, act: KbActions, keyH: Dp) {
    var expr by remember { mutableStateOf("") }
    var graph by remember { mutableStateOf(false) }
    var deg by remember { mutableStateOf(true) }
    val hasX = expr.contains('x')
    val value = remember(expr, deg) { if (expr.isBlank() || expr.contains('x')) null else Sci.eval(Sci.normalize(expr), deg) }
    val shown = value?.let { v -> if (v == Math.rint(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString() else "%.8g".format(v).trimEnd('0').trimEnd('.') }
    val h = keyH * .74f
    fun add(s: String) { act.feedback(); expr += s }
    Column(Modifier.fillMaxWidth()) {
        // the line: what is typed, and its value (a tap on the value types it into the field)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(th.radius.dp)).background(th.key).padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(expr.ifEmpty { if (graph) "f(x) = …" else "0" }, color = th.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Text(if (graph || hasX) "f(x)" else shown?.let { "= $it" } ?: " ", color = th.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth().clickable(enabled = shown != null && !graph) { act.feedback(); act.type(shown ?: "") })
        }
        if (graph) {
            // the graph of f(x) from -10 to 10, with the axes; the keys below still edit it
            val fn = remember(expr) { if (expr.isBlank()) null else Sci.compile(Sci.normalize(expr)) }
            Canvas(Modifier.fillMaxWidth().height(keyH * 2.1f).padding(vertical = 3.dp).clip(RoundedCornerShape(th.radius.dp)).background(th.bg).border(1.dp, th.sub.copy(alpha = .4f), RoundedCornerShape(th.radius.dp))) {
                val w = size.width; val hh = size.height
                drawLine(th.sub.copy(alpha = .5f), Offset(0f, hh / 2), Offset(w, hh / 2)); drawLine(th.sub.copy(alpha = .5f), Offset(w / 2, 0f), Offset(w / 2, hh))
                if (fn != null) {
                    val p = Path(); var started = false
                    val ys = (0..200).map { i -> val x = -10.0 + 20.0 * i / 200; runCatching { fn.at(x, deg) }.getOrDefault(Double.NaN) }
                    val fin = ys.filter { it.isFinite() }
                    val span = (fin.maxOfOrNull { kotlin.math.abs(it) } ?: 1.0).coerceIn(1.0, 1e6)
                    ys.forEachIndexed { i, y ->
                        if (!y.isFinite()) { started = false; return@forEachIndexed }
                        val px = w * i / 200f; val py = (hh / 2 - (y / span) * (hh / 2 * .9)).toFloat()
                        if (!started) { p.moveTo(px, py); started = true } else p.lineTo(px, py)
                    }
                    drawPath(p, th.accent, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }
        val rows = listOf(
            listOf("sin(", "cos(", "tan(", if (graph) "x" else "π"),
            listOf("√(", "^", "ln(", "log("),
            listOf("7", "8", "9", "/"), listOf("4", "5", "6", "*"), listOf("1", "2", "3", "-"), listOf("0", ".", "(", ")"),
        ).let { if (graph) it.take(2) + it.drop(2).takeLast(2) else it }
        rows.forEach { r -> Row(Modifier.fillMaxWidth()) { r.forEach { k -> Cell(th, k.trimEnd('('), h, special = !k[0].isDigit() && k != ".") { add(if (k == "π") "pi" else k) } } } }
        Row(Modifier.fillMaxWidth()) {
            Cell(th, if (graph) "123" else "f(x)", h, special = true) { act.feedback(); graph = !graph }
            Cell(th, if (deg) "DEG" else "RAD", h, special = true) { act.feedback(); deg = !deg }
            Cell(th, "+", h, special = true) { add("+") }
            Cell(th, "⌫", h, special = true) { act.feedback(); expr = expr.dropLast(1) }
            Cell(th, "C", h, special = true) { act.feedback(); expr = "" }
        }
    }
}
