package com.umutk.pulse.extras.aone

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

private fun powerColor(id: String) = when (id) {
    "restart" -> Color(0xFF2FB25A)
    "emergency_call" -> Color(0xFFE5483F)
    else -> Color(0xFF55565C)
}

/**
 * One UI güç menüsünün canlı benzeri: büyük daireler, az düğmede alt alta, çokta iki sütun.
 * Düğmeyi basılı tutup sürükleyince yeri değişir.
 */
@Composable
fun OneUiPower(order: List<String>, label: (String) -> String, icon: (String) -> String, onChange: (List<String>) -> Unit) {
    val cols = if (order.size <= 3) 1 else 2
    val rows = (order.size + cols - 1) / cols
    val cellH = 112.dp
    val current by rememberUpdatedState(order)
    val change by rememberUpdatedState(onChange)
    var dragged by remember { mutableStateOf<String?>(null) }
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF23262C), Color(0xFF08090B)))).padding(vertical = 24.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(cellH * rows)) {
            val w = maxWidth / cols
            val wPx = with(LocalDensity.current) { w.toPx() }
            val hPx = with(LocalDensity.current) { cellH.toPx() }
            order.forEachIndexed { i, id ->
                key(id) {
                    val active = dragged == id
                    Column(
                        Modifier.offset { IntOffset((i % cols * wPx + if (active) dx else 0f).roundToInt(), (i / cols * hPx + if (active) dy else 0f).roundToInt()) }
                            .zIndex(if (active) 1f else 0f).width(w).height(cellH)
                            .graphicsLayer { scaleX = if (active) 1.12f else 1f; scaleY = scaleX }
                            .pointerInput(id, cols) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { dragged = id; dx = 0f; dy = 0f; haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                                    onDragEnd = { dragged = null },
                                    onDragCancel = { dragged = null },
                                ) { c, d ->
                                    c.consume(); dx += d.x; dy += d.y
                                    val from = current.indexOf(id)
                                    if (from < 0) return@detectDragGesturesAfterLongPress
                                    val col = (from % cols + (dx / wPx).roundToInt()).coerceIn(0, cols - 1)
                                    val row = (from / cols + (dy / hPx).roundToInt()).coerceAtLeast(0)
                                    val to = (row * cols + col).coerceAtMost(current.lastIndex)
                                    if (to != from) {
                                        change(current.toMutableList().apply { add(to, removeAt(from)) })
                                        dx -= (to % cols - from % cols) * wPx
                                        dy -= (to / cols - from / cols) * hPx
                                    }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(76.dp).clip(CircleShape).background(powerColor(id)), Alignment.Center) {
                            AIcon(icon(id), null, size = 34.dp, tint = Color.White)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(tl(label(id)), color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}
