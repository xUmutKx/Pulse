package com.umutk.pulse.features

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A thumb on the right edge of a long list: it shows while the list moves, and dragging it jumps straight through the list. Put it in the list's Box. */
@Composable
fun FastScroller(state: LazyListState, color: Color, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var awake by remember { mutableStateOf(false) }
    LaunchedEffect(state.isScrollInProgress, dragging) { if (state.isScrollInProgress || dragging) awake = true else { delay(1200); awake = false } }
    val a by animateFloatAsState(if (awake) 1f else 0f, label = "fs")
    val total = state.layoutInfo.totalItemsCount
    val visible = state.layoutInfo.visibleItemsInfo.size
    if (total <= visible + 2) return
    BoxWithConstraints(modifier.fillMaxHeight().width(28.dp).alpha(a)) {
        val trackPx = with(LocalDensity.current) { maxHeight.toPx() }
        val thumbPx = with(LocalDensity.current) { 48.dp.toPx() }
        val frac = (state.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1)).coerceIn(0f, 1f)
        fun jump(y: Float) { val f = (y / (trackPx - thumbPx)).coerceIn(0f, 1f); scope.launch { state.scrollToItem((f * (total - 1)).toInt()) } }
        Box(Modifier.fillMaxHeight().width(28.dp).pointerInput(total) {
            detectVerticalDragGestures(onDragStart = { dragging = true; jump(it.y - thumbPx / 2) }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { ch, _ ->
                ch.consume(); jump(ch.position.y - thumbPx / 2)
            }
        }) {
            Box(Modifier.align(Alignment.TopEnd).offset { IntOffset(0, (frac * (trackPx - thumbPx)).toInt()) }.padding(end = 3.dp)
                .size(width = if (dragging) 8.dp else 5.dp, height = 48.dp).background(color.copy(alpha = if (dragging) .9f else .6f), RoundedCornerShape(4.dp)))
        }
    }
}
