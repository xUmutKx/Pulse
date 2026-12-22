package com.umutk.pulse.extras.aone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/** Basılı tutup sürükleyerek sıralanan liste. */
@Composable
fun ReorderList(items: List<String>, onChange: (List<String>) -> Unit, row: @Composable RowScope.(String) -> Unit) {
    val current by rememberUpdatedState(items)
    val change by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val h = with(LocalDensity.current) { 58.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    Column {
        items.forEach { item ->
            key(item) {
                val active = dragging == item
                Row(
                    Modifier.zIndex(if (active) 1f else 0f)
                        .graphicsLayer { translationY = if (active) offset else 0f; scaleX = if (active) 1.03f else 1f; scaleY = scaleX }
                        .fillMaxWidth().height(58.dp).padding(vertical = 3.dp).clip(boxShape(16.dp))
                        .background(Cs.surfaceContainerHigh)
                        .border(1.dp, if (active) Hot else Cs.outlineVariant, boxShape(16.dp))
                        .pointerInput(item) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragging = item; offset = 0f; haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragEnd = { dragging = null },
                                onDragCancel = { dragging = null },
                            ) { c, d ->
                                c.consume(); offset += d.y
                                val from = current.indexOf(item)
                                val to = (from + (offset / h).roundToInt()).coerceIn(0, current.lastIndex)
                                if (from >= 0 && to != from) {
                                    change(current.toMutableList().apply { add(to, removeAt(from)) })
                                    offset -= (to - from) * h
                                }
                            }
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AIcon("DragIndicator", null, tint = Cs.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    row(item)
                }
            }
        }
    }
}
