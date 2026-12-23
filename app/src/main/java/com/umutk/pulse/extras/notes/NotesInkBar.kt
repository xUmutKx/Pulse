package com.umutk.pulse.extras.notes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr

/**
 * The note's tool bar, the way a handwriting notes app has it: keyboard, pen, marker, eraser, lasso, undo and redo, the text row, a photo and the
 * rest of the note's actions. A tool that is already on opens its settings (the panel above the bar). Every glyph is tinted by the look.
 */
@Composable
fun InkBar(
    mode: InkMode, onMode: (InkMode) -> Unit,
    canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit,
    textOn: Boolean, onText: () -> Unit, onPhoto: () -> Unit, moreOn: Boolean, onMore: () -> Unit,
    penTint: Color = T.text, markerTint: Color = Color(0xFFFDD835),
) {
    // a flat strip under the title row, as in Samsung Notes
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(T.panel)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BarBtn(mode == InkMode.KEYBOARD, tr("Keyboard", "Klavye"), true, { onMode(InkMode.KEYBOARD) }) { PIcon("keyboard", it, 20.dp) }
        Box(Modifier.width(1.dp).height(20.dp).background(T.text.copy(alpha = .18f)))
        BarBtn(mode == InkMode.PEN, tr("Pen", "Kalem"), true, { onMode(InkMode.PEN) }) { Tinted(penTint) { PenGlyph(it) } }
        BarBtn(mode == InkMode.MARKER, tr("Marker", "Fosforlu kalem"), true, { onMode(InkMode.MARKER) }) { Tinted(markerTint) { MarkerGlyph(it) } }
        BarBtn(mode == InkMode.ERASER, tr("Eraser", "Silgi"), true, { onMode(InkMode.ERASER) }) { EraserGlyph(it) }
        BarBtn(mode == InkMode.LASSO, tr("Lasso", "Kement"), true, { onMode(InkMode.LASSO) }) { LassoGlyph(it) }
        Box(Modifier.width(1.dp).height(20.dp).background(T.text.copy(alpha = .18f)))
        BarBtn(false, tr("Undo", "Geri al"), canUndo, onUndo) { PIcon("undo", it, 20.dp) }
        BarBtn(false, tr("Redo", "Yinele"), canRedo, onRedo) { PIcon("redo", it, 20.dp) }
        Box(Modifier.width(1.dp).height(20.dp).background(T.text.copy(alpha = .18f)))
        BarBtn(textOn, tr("Text", "Yazı"), true, onText) { Text("Aa", color = it, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        BarBtn(false, tr("Add photo", "Fotoğraf ekle"), true, onPhoto) { PIcon("image", it, 20.dp) }
        BarBtn(moreOn, tr("More", "Diğer"), true, onMore) { PIcon(if (moreOn) "close" else "add", it, 20.dp) }
    }
}

/** The pen's glyph: a slanted pen with a pointed tip. */
@Composable
private fun PenGlyph(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val body = Path().apply { moveTo(w * .62f, w * .12f); lineTo(w * .88f, w * .38f); lineTo(w * .36f, w * .90f); lineTo(w * .10f, w * .90f); lineTo(w * .10f, w * .64f); close() }
        drawPath(body, tint, style = Stroke(w * .09f, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * .52f, w * .22f), Offset(w * .78f, w * .48f), strokeWidth = w * .09f, cap = StrokeCap.Round)
    }
}

/** The eraser's glyph: a slanted block with a line under it. */
@Composable
private fun EraserGlyph(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val block = Path().apply { moveTo(w * .46f, w * .16f); lineTo(w * .86f, w * .56f); lineTo(w * .54f, w * .88f); lineTo(w * .14f, w * .48f); close() }
        drawPath(block, tint, style = Stroke(w * .09f, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * .30f, w * .32f), Offset(w * .70f, w * .72f), strokeWidth = w * .07f, cap = StrokeCap.Round)
    }
}

/**
 * A tool drawn as an upright pen with a round body (shaded across, like a cylinder, with a bright streak) and a coloured tip, as the pen tray of a
 * notes app shows them: the one that is on stands up out of the bar. [kind]: 0 pen, 1 marker (a chisel tip), 2 eraser (a soft block).
 */
@Composable
private fun PenTool3D(kind: Int, tint: Color, on: Boolean, desc: String, onClick: () -> Unit) {
    // the pen that is on springs up out of the bar (a little overshoot), and every pen sinks a little while it is pressed
    val lift by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 380f), label = "penLift")
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press by androidx.compose.animation.core.animateFloatAsState(if (pressed) .88f else 1f, androidx.compose.animation.core.spring(dampingRatio = .5f, stiffness = 600f), label = "penPress")
    Box(Modifier.width(26.dp).height(44.dp).graphicsLayer { scaleX = press; scaleY = press; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) }
        .clickable(interactionSource = src, indication = null) { onClick() }.semantics { contentDescription = desc }) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val up = lift * 7.dp.toPx()
            val bw = w * .62f; val x0 = (w - bw) / 2f
            val top = h * .36f - up
            val bodyH = h - top + 8.dp.toPx()
            val shade = Brush.horizontalGradient(listOf(Color(0xFF7C7C82), Color(0xFFF2F2F7), Color(0xFFCFCFD4), Color(0xFF86868C)), startX = x0, endX = x0 + bw)
            val r = bw * .22f
            // the body
            drawRoundRect(shade, Offset(x0, top), Size(bw, bodyH), CornerRadius(r, r))
            // the bright streak down the round body
            drawRoundRect(Color.White.copy(alpha = .55f), Offset(x0 + bw * .2f, top + 6.dp.toPx()), Size(bw * .1f, bodyH - 12.dp.toPx()), CornerRadius(bw * .05f, bw * .05f))
            // the ring between body and tip, and the tip in the colour of the ink
            val ring = Brush.horizontalGradient(listOf(tint.copy(alpha = .55f), Color.White.copy(alpha = .8f), tint.copy(alpha = .9f)), startX = x0, endX = x0 + bw)
            drawRect(ring, Offset(x0, top), Size(bw, h * .06f))
            val tip = Path()
            when (kind) {
                0 -> { tip.moveTo(x0 + bw * .1f, top); tip.lineTo(w / 2f, top - h * .27f); tip.lineTo(x0 + bw * .9f, top); tip.close() }
                1 -> { tip.moveTo(x0 + bw * .08f, top); tip.lineTo(x0 + bw * .24f, top - h * .17f); tip.lineTo(x0 + bw * .76f, top - h * .17f); tip.lineTo(x0 + bw * .92f, top); tip.close() }
                else -> { tip.moveTo(x0, top); tip.lineTo(x0, top - h * .13f); tip.lineTo(x0 + bw, top - h * .13f); tip.lineTo(x0 + bw, top); tip.close() }
            }
            val tipBrush = Brush.horizontalGradient(listOf(tint.copy(alpha = .75f), tint, tint.copy(alpha = .85f)), startX = x0, endX = x0 + bw)
            drawPath(tip, tipBrush)
            drawLine(Color.White.copy(alpha = .45f), Offset(x0 + bw * .32f, top - h * .02f), Offset(x0 + bw * .42f, top - if (kind == 0) h * .15f else h * .09f), strokeWidth = bw * .08f, cap = StrokeCap.Round)
        }
    }
}

/** A pen's glyph with the colour it writes in under it. */
@Composable
private fun Tinted(ink: Color, glyph: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        glyph()
        Box(Modifier.padding(top = 2.dp).width(16.dp).height(3.dp).clip(CircleShape).background(ink.copy(alpha = 1f)).border(.5.dp, T.text.copy(alpha = .25f), CircleShape))
    }
}

/** One round button of the bar: the tool that is on has the accent and a soft disc; a button that cannot be used is dim. */
@Composable
private fun BarBtn(on: Boolean, desc: String, enabled: Boolean, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val tint = if (!enabled) T.text.copy(alpha = .3f) else if (on) T.accent else T.text
    // the tool that comes on grows out of the bar with a small overshoot, its disc opens behind it, and a pressed one sinks
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val held by src.collectIsPressedAsState()
    val open by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 420f), label = "tool")
    val press by androidx.compose.animation.core.animateFloatAsState(if (held) .85f else 1f, androidx.compose.animation.core.tween(if (held) 100 else 300), label = "toolPress")
    val disc = T.accent
    Box(
        Modifier.size(38.dp).graphicsLayer { val k = press * (1f + .08f * open); scaleX = k; scaleY = k }
            .drawBehind { if (open > .01f) drawCircle(disc.copy(alpha = .16f * open.coerceIn(0f, 1f)), size.minDimension / 2 * open) }.clip(CircleShape)
            .clickable(src, null, enabled = enabled) { onClick() }.semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) { content(tint) }
}

/**
 * The settings of the tool that is on, as one slim row above the bar (like a PDF reader's tool row): the colours, the three widths, and a gear that
 * opens the rest (pen types, finger drawing, straight line, palm rejection). Nothing is repeated from the bar.
 */
@Composable
fun InkPanel(
    mode: InkMode, style: Int, onStyle: (Int) -> Unit, color: Int, onColor: (Int) -> Unit, size: Float, onSize: (Float) -> Unit,
    finger: Boolean, onFinger: (Boolean) -> Unit, snap: Boolean, onSnap: (Boolean) -> Unit, palm: Boolean, onPalm: (Boolean) -> Unit, penSeen: Boolean = true,
    onClearAll: () -> Unit, autoColor: Color,
) {
    var more by remember(mode) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(T.panel).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            when (mode) {
                InkMode.ERASER -> PanelChip(tr("Erase all", "Hepsini sil"), false, Color(0xFFE53935)) { onClearAll() }
                InkMode.LASSO -> Box(Modifier.weight(1f))
                else -> {
                    DotRow(if (mode == InkMode.MARKER) MARKER_PALETTE else INK_PALETTE, color, autoColor, onColor, Modifier.weight(1f))
                    listOf(.75f, 1.6f, 2.6f).forEach { w ->
                        val on = kotlin.math.abs(size - w) < .35f
                        Box(Modifier.size(30.dp).clip(CircleShape).background(if (on) T.accent.copy(alpha = .16f) else Color.Transparent).clickable { onSize(w) }, contentAlignment = Alignment.Center) {
                            Box(Modifier.width(18.dp).height((1.5f + 2.2f * w).dp).clip(CircleShape).background(if (on) T.accent else T.text))
                        }
                    }
                }
            }
            Box(Modifier.size(34.dp).clip(CircleShape).clickable { more = !more }.semantics { contentDescription = tr("Settings", "Ayarlar") }, contentAlignment = Alignment.Center) {
                PIcon("settings", if (more) T.accent else T.text, 18.dp)
            }
        }
        androidx.compose.animation.AnimatedVisibility(more && mode != InkMode.LASSO) {
            Column(Modifier.padding(bottom = 4.dp)) {
                if (mode == InkMode.PEN) Row(Modifier.fillMaxWidth().padding(top = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PEN_STYLES.forEach { s -> PanelChip(tr(s.en, s.tr), style == s.id) { onStyle(s.id) } }
                }
                if (penSeen) PanelSwitch(tr("Finger draws", "Parmak çizer"), finger, onFinger)
                if (mode == InkMode.PEN) PanelSwitch(tr("Straight line (hold)", "Düz çizgi (basılı tut)"), snap, onSnap)
                if (penSeen) PanelSwitch(tr("Palm rejection", "Avuç reddi"), palm, onPalm)
            }
        }
    }
}

/** A row of colour dots; the first one of the pen (0) is the automatic colour of the page. */
@Composable
private fun DotRow(colors: List<Int>, chosen: Int, autoColor: Color, onColor: (Int) -> Unit, modifier: Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        colors.forEach { c ->
            val shown = if (c == 0) autoColor else Color(c)
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(shown)
                    .border(if (chosen == c) 2.dp else 1.dp, if (chosen == c) T.accent else T.text.copy(alpha = .35f), CircleShape)
                    .clickable { onColor(c) }.semantics { contentDescription = if (c == 0) "Auto" else "Colour" },
            )
        }
    }
}

/** What the lasso chose: how many strokes, their colours, delete, and done. */
@Composable
fun InkSelection(count: Int, onColor: (Int) -> Unit, onDelete: () -> Unit, onDone: () -> Unit, autoColor: Color) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(22.dp)).background(T.panel.copy(alpha = .95f)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("$count selected", "$count seçili"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            PanelChip(tr("Delete", "Sil"), false, Color(0xFFE53935)) { onDelete() }
            Box(Modifier.width(8.dp))
            PanelChip(tr("Done", "Bitti"), false) { onDone() }
        }
        SwatchRow(INK_PALETTE, Int.MIN_VALUE, autoColor, onColor)
    }
}

@Composable
private fun SwatchRow(colors: List<Int>, chosen: Int, autoColor: Color, onColor: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { c ->
            val shown = if (c == 0) autoColor else Color(c)
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(shown)
                    .border(if (chosen == c) 2.5.dp else 1.dp, if (chosen == c) T.accent else T.text.copy(alpha = .35f), CircleShape)
                    .clickable { onColor(c) }.semantics { contentDescription = if (c == 0) "Auto" else "Colour" },
            )
        }
    }
}

@Composable
private fun PanelChip(label: String, on: Boolean, tint: Color? = null, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) T.accent.copy(alpha = .2f) else T.text.copy(alpha = .08f)).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) { Text(label, color = tint ?: if (on) T.accent else T.text, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun PanelSwitch(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        PSwitch(on, onChange)
    }
}

/** The marker's glyph: a slanted marker with a chisel tip and a line under it. */
@Composable
private fun MarkerGlyph(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val body = Path().apply {
            moveTo(w * .34f, w * .60f); lineTo(w * .62f, w * .32f); lineTo(w * .82f, w * .52f); lineTo(w * .54f, w * .80f); close()
        }
        drawPath(body, tint, style = Stroke(w * .09f, join = StrokeJoin.Round))
        val tip = Path().apply { moveTo(w * .34f, w * .60f); lineTo(w * .20f, w * .84f); lineTo(w * .54f, w * .80f); close() }
        drawPath(tip, tint)
        drawLine(tint, Offset(w * .46f, w * .92f), Offset(w * .90f, w * .92f), strokeWidth = w * .09f, cap = StrokeCap.Round)
    }
}

/** The lasso's glyph: a dashed loop with a short tail. */
@Composable
private fun LassoGlyph(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawOval(tint, Offset(w * .10f, w * .14f), Size(w * .80f, w * .52f), style = Stroke(w * .085f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * .16f, w * .1f))))
        drawLine(tint, Offset(w * .46f, w * .66f), Offset(w * .60f, w * .90f), strokeWidth = w * .085f, cap = StrokeCap.Round)
    }
}
