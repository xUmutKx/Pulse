package com.umutk.pulse.extras.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.umutk.pulse.PTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** A page that fills itself after its first frame (Good Lock reads the installed modules) says here when it is ready; the opening waits for it. */
object Opening {
    val ready = mutableStateOf(true)
}

/**
 * The opening of an app inside Pulse, like YTXTube's: its picture and a thin line that fills, on the look's own background.
 * It covers the page while the page gets ready underneath (no half-drawn page shows), then fades away. [ready] false holds it
 * near the end of the line until the page is in (at most a few seconds).
 */
@Composable
fun OpeningCover(icon: Int, th: PTheme, ready: Boolean, onDone: () -> Unit) {
    val fill = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val isReady = rememberUpdatedState(ready)
    val done = rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        fill.animateTo(.86f, tween(560, easing = CubicBezierEasing(.3f, .1f, .25f, 1f)))
        withTimeoutOrNull(4000) { snapshotFlow { isReady.value }.first { it } }
        fill.animateTo(1f, tween(140))
        fade.animateTo(0f, tween(260, easing = LinearOutSlowInEasing))
        done.value()
    }
    // opaque in every look (a see-through look would show the half-drawn page behind it), and it takes the touches while it is up
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(th.bg.copy(alpha = 1f))
        .clickable(remember { MutableInteractionSource() }, null) {}, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(icon), null, Modifier.size(72.dp).clip(RoundedCornerShape(if (th.radius.value == 0f) 0.dp else 18.dp)))
            Spacer(Modifier.height(26.dp))
            Canvas(Modifier.size(width = 150.dp, height = 3.dp)) {
                val th3 = size.height
                val r = if (th.radius.value == 0f) CornerRadius.Zero else CornerRadius(th3 / 2, th3 / 2)
                drawRoundRect(th.line, Offset.Zero, Size(size.width, th3), r)
                drawRoundRect(th.accent, Offset.Zero, Size(size.width * fill.value, th3), r)
            }
        }
    }
}
