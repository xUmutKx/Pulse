package com.umutk.pulse.extras.ytx

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.umutk.pulse.extras.ytx.glass.layerBackdrop
import com.umutk.pulse.extras.ytx.glass.rememberLayerBackdrop
import kotlinx.coroutines.launch










@Composable
fun CollapsingHeaderLayout(
    resetKey: Any? = null,
    header: @Composable () -> Unit,
    content: @Composable (top: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val c = MaterialTheme.colorScheme
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    var headerPx by remember { mutableIntStateOf(0) }

    // the header's place follows the list in the same frame (it was moved by a coroutine started for every scroll step, a frame late,
    // so it shook against the list); only the settle at the end of a fling is an animation, and a new scroll stops it at once
    val offset = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val settle = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val settleSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 520f)
    fun settleTo(target: Float) {
        settle[0]?.cancel()
        if (reduced || offset.floatValue == target) { offset.floatValue = target; return }
        settle[0] = scope.launch {
            androidx.compose.animation.core.animate(offset.floatValue, target, animationSpec = settleSpec) { v, _ -> offset.floatValue = v }
        }
    }

    LaunchedEffect(resetKey) { settleTo(0f) }

    val connection = remember(reduced) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val h = headerPx.toFloat()
                if (h <= 0f) return Offset.Zero
                // the list is at its top and the finger still pulls down: the header comes down into place now, smoothly, not on the next fling
                if (available.y > 0f && consumed.y == 0f) { if (offset.floatValue < 0f && settle[0]?.isActive != true) settleTo(0f); return Offset.Zero }
                if (consumed.y == 0f) return Offset.Zero
                settle[0]?.cancel()
                offset.floatValue = (offset.floatValue + consumed.y).coerceIn(-h, 0f)
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val h = headerPx.toFloat()
                val v = offset.floatValue
                if (h > 0f && v < 0f && v > -h) settleTo(if (v < -h / 2f) -h else 0f)
                return Velocity.Zero
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerBackdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize().nestedScroll(connection)) {
        Box(Modifier.fillMaxSize().layerBackdrop(headerBackdrop)) {
            content(with(density) { headerPx.toDp() })
        }

        val page = c.surface
        val vignette = remember(page) { vignetteBrush(page, opaqueAtTop = true) }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height((statusTop + 72.dp) / 2)
                .graphicsLayer { alpha = if (headerPx > 0) (-offset.floatValue / headerPx).coerceIn(0f, 1f) else 0f }
                .drawBehind { drawRect(vignette) },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { headerPx = it.height }
                .graphicsLayer {
                    translationY = offset.floatValue

                    alpha = if (headerPx > 0) 1f - 0.5f * (-offset.floatValue / headerPx).coerceIn(0f, 1f) else 1f
                }
                .background(c.surface),
        ) {
            CompositionLocalProvider(LocalGlassBackdrop provides headerBackdrop) { header() }
        }
    }
}


const val VignetteAlpha = 0.76f





fun vignetteBrush(color: Color, opaqueAtTop: Boolean): Brush {
    val stops = 12
    return Brush.verticalGradient(
        *Array(stops + 1) { i ->
            val t = i / stops.toFloat()
            val strength = if (opaqueAtTop) 1f - t else t
            t to color.copy(alpha = VignetteAlpha * strength * strength * (3f - 2f * strength))
        },
    )
}


fun PaddingValues.withTop(top: Dp) = PaddingValues(top = top, bottom = calculateBottomPadding())
