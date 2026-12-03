package com.umutk.pulse.extras.gamehub

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.gamehub.cdshelf.ShelfSound
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/** The consoles a disc can go into on the CD shelf; the one shown follows the case style, a tap on it turns to the next. */
internal val CONSOLES = listOf("ps", "xbox", "switch", "pc", "retro")

internal fun consoleFor(caseStyle: String) = when (caseStyle) { "ps5", "ps4" -> "ps"; "x360" -> "xbox"; "sw" -> "switch"; else -> "pc" }

/**
 * Over the open case of the CD shelf: the game's disc, which can be taken out and dragged into the console under it. A tap on the disc
 * holds it up to look at (it spins); dropped on the console it slides into the slot, the console lights up and the game starts.
 */
@Composable
internal fun DiscConsole(art: ImageBitmap?, onInsert: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var console by remember { mutableStateOf(prefs(ctx).getString("console", null) ?: consoleFor(prefs(ctx).getString("caseStyle", "pc") ?: "pc")) }
    var drag by remember { mutableStateOf(Offset.Zero) }
    var looking by remember { mutableStateOf(false) }
    val sink = remember { Animatable(0f) }      // 0 in the hand .. 1 in the console
    val light = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }      // 1 held up to look at
    val spin by rememberInfiniteTransition(label = "disc").animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "spin")
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        val discPx = with(density) { 132.dp.toPx() }
        val home = Offset(w / 2f, h * .50f)
        val slot = Offset(w / 2f, h * .78f)
        // the console
        Canvas(Modifier.fillMaxSize().pointerInput(console) {
            detectTapGestures { p -> if (hypot(p.x - slot.x, p.y - slot.y) < w * .3f) { console = CONSOLES[(CONSOLES.indexOf(console) + 1) % CONSOLES.size]; prefs(ctx).edit().putString("console", console).apply(); ShelfSound.flip() } }
        }) { drawConsole(console, slot, w, light.value) }
        // the disc
        val at = home + drag + (slot - home - drag) * sink.value
        val scale = (1f - .55f * sink.value) * (1f + .35f * lift.value)
        Box(Modifier.offset { IntOffset((at.x - discPx / 2f).roundToInt(), (at.y - discPx / 2f).roundToInt()) }.size(132.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = if (looking || sink.value > 0f) spin else 0f; alpha = 1f - .9f * ((sink.value - .8f).coerceAtLeast(0f) / .2f) }
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { ShelfSound.page(); looking = false; scope.launch { lift.animateTo(0f, tween(160)) } },
                    onDragEnd = {
                        val p = home + drag
                        if (hypot(p.x - slot.x, p.y - slot.y) < w * .28f) scope.launch {
                            sink.animateTo(1f, tween(520, easing = FastOutSlowInEasing)); ShelfSound.caseClose()
                            light.animateTo(1f, tween(380)); ShelfSound.go(); kotlinx.coroutines.delay(260)
                            onInsert()
                            kotlinx.coroutines.delay(600); sink.snapTo(0f); light.snapTo(0f); drag = Offset.Zero
                        } else scope.launch {
                            val from = drag; val a = Animatable(1f); a.animateTo(0f, tween(260)) { drag = from * value }
                        }
                    }) { ch, d -> ch.consume(); drag += d }
            }
            .pointerInput(Unit) { detectTapGestures { looking = !looking; ShelfSound.flip(); scope.launch { lift.animateTo(if (looking) 1f else 0f, tween(300, easing = FastOutSlowInEasing)) } } }
        ) {
            Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.sweepGradient(listOf(Color(0xFFD8DCE4), Color(0xFF9EC9FF), Color(0xFFF0D6FF), Color(0xFFCFF5E6), Color(0xFFD8DCE4)))) }
            if (art != null) Image(art, null, Modifier.fillMaxSize().clip(CircleShape).graphicsLayer { alpha = .92f }, contentScale = ContentScale.Crop)
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Color.Black, r * .17f)
                drawCircle(Color(0x88FFFFFF), r * .17f, style = Stroke(2f))
                drawCircle(Color(0x33FFFFFF), r * .33f, style = Stroke(r * .1f))
                drawCircle(Color(0x55FFFFFF), r - 1f, style = Stroke(2f))
            }
        }
    }
}


/** The consoles, drawn flat in the look of the shelf: AMOLED black bodies with thin light lines and a slot that lights up. */
private fun DrawScope.drawConsole(kind: String, slot: Offset, w: Float, light: Float) {
    val line = Color(0x66FFFFFF); val body = Color(0xFF0B0B0D); val glow = Color(0xFF4CC2FF).copy(alpha = .25f + .75f * light)
    fun box(x: Float, y: Float, bw: Float, bh: Float, r: Float = 14f) {
        drawRoundRect(body, Offset(x, y), Size(bw, bh), CornerRadius(r)); drawRoundRect(line, Offset(x, y), Size(bw, bh), CornerRadius(r), style = Stroke(2f))
    }
    val cx = slot.x; val cy = slot.y
    when (kind) {
        "ps" -> { // a flat white-edged slab with a slot across the front
            val bw = w * .62f; val bh = w * .16f
            box(cx - bw / 2, cy - bh / 2, bw, bh, 18f)
            drawRoundRect(Color(0xFFE9ECF2).copy(alpha = .18f), Offset(cx - bw / 2, cy - bh / 2), Size(bw * .14f, bh), CornerRadius(18f))
            drawRoundRect(Color(0xFFE9ECF2).copy(alpha = .18f), Offset(cx + bw / 2 - bw * .14f, cy - bh / 2), Size(bw * .14f, bh), CornerRadius(18f))
            drawLine(glow, Offset(cx - bw * .28f, cy), Offset(cx + bw * .28f, cy), 5f)
        }
        "xbox" -> { // a dark box with a round light and a slot
            val bw = w * .5f; val bh = w * .22f
            box(cx - bw / 2, cy - bh / 2, bw, bh, 10f)
            drawLine(glow, Offset(cx - bw * .3f, cy - bh * .18f), Offset(cx + bw * .3f, cy - bh * .18f), 5f)
            drawCircle(glow, bh * .1f, Offset(cx + bw * .36f, cy + bh * .2f))
        }
        "switch" -> { // a dock with the tablet standing in it and a cartridge slot on top
            val bw = w * .56f; val bh = w * .26f
            box(cx - bw / 2, cy - bh / 2, bw, bh, 12f)
            drawRoundRect(Color(0xFFFF4554).copy(alpha = .55f), Offset(cx - bw / 2, cy - bh / 2), Size(bw * .1f, bh), CornerRadius(12f))
            drawRoundRect(Color(0xFF00B8E6).copy(alpha = .55f), Offset(cx + bw / 2 - bw * .1f, cy - bh / 2), Size(bw * .1f, bh), CornerRadius(12f))
            drawLine(glow, Offset(cx - bw * .12f, cy - bh / 2 + 6f), Offset(cx + bw * .12f, cy - bh / 2 + 6f), 6f)
        }
        "retro" -> { // a top loader: a round lid
            val bw = w * .5f; val bh = w * .2f
            box(cx - bw / 2, cy - bh / 2, bw, bh, 8f)
            drawCircle(body, bh * .42f, Offset(cx, cy)); drawCircle(line, bh * .42f, Offset(cx, cy), style = Stroke(2f))
            drawCircle(glow, bh * .07f, Offset(cx + bw * .4f, cy + bh * .25f))
        }
        else -> { // a PC tower on its side with a drive tray
            val bw = w * .54f; val bh = w * .2f
            box(cx - bw / 2, cy - bh / 2, bw, bh, 6f)
            drawRect(line, Offset(cx - bw * .32f, cy - bh * .22f), Size(bw * .64f, bh * .16f), style = Stroke(2f))
            drawLine(glow, Offset(cx - bw * .3f, cy - bh * .14f), Offset(cx + bw * .3f, cy - bh * .14f), 4f)
            drawCircle(glow, bh * .07f, Offset(cx + bw * .4f, cy + bh * .25f))
        }
    }
    if (light > 0f) drawCircle(Brush.radialGradient(listOf(Color(0xFF4CC2FF).copy(alpha = .35f * light), Color.Transparent), slot, w * .4f), w * .4f, slot)
}
