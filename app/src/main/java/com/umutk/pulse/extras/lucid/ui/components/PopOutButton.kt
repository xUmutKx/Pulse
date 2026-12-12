package com.umutk.pulse.extras.lucid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The timer or stopwatch in a small window above every app (Pulse's floating timer, which runs this same clock). */
@Composable
fun PopOutButton(countdown: Boolean, isLight: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Box(
        modifier.size(48.dp).clip(CircleShape).background(if (isLight) Color(0xFFFFFFFF) else Color(0xFF2C2D35))
            .clickable {
                com.umutk.pulse.features.FloatClock.countdown = countdown
                com.umutk.pulse.features.FloatingTimer.hide(ctx)
                com.umutk.pulse.features.FloatingTimer.show(ctx)
            },
        contentAlignment = Alignment.Center,
    ) { com.umutk.pulse.PIcon("pip", if (isLight) Color(0xFF1E1E1E) else Color.White, 22.dp) }
}
