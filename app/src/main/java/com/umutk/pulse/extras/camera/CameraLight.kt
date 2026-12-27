package com.umutk.pulse.extras.camera

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.delay

/** How bright the window is, -1 for the phone's own. */
private fun Activity.shine(v: Float) { window?.let { w -> if (w.attributes.screenBrightness != v) w.attributes = w.attributes.apply { screenBrightness = v } } }

/**
 * The soft light of the front camera: a warm white frame round the picture that is as strong as the place is dark. The camera itself says how dark it is (how long and how
 * sensitive it has to see), so the light follows a lamp that is put on or off. What it adds makes the camera see less dark, so it comes quickly, goes slowly, and between the two it stays.
 */
@Composable internal fun CamGlow(on: Boolean, /** Something else sets how bright the screen is now. */ hold: Boolean, act: Activity?, iso: () -> Int, exposureNs: () -> Long) {
    var want by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(on) { if (!on) { want = 0f; return@LaunchedEffect }; delay(900)
        while (true) { val need = iso() / 100f * exposureNs() / 10_000_000f  // 1 in a lit room by day, 8 in the evening, 40 and more in the dark
            val t = ((need - 5f) / 22f).coerceIn(0f, 1f); want = if (t > want) minOf(t, want + .22f) else if (need < 2.4f) maxOf(0f, want - .12f) else want; delay(350) } }
    val k by animateFloatAsState(want, tween(420), label = "glow"); val lit = k > .02f
    LaunchedEffect(lit, (k * 12).toInt()) { if (!hold) act?.shine(if (lit) (.55f + .45f * k).coerceAtMost(1f) else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) }
    DisposableEffect(act) { onDispose { act?.shine(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) } }
    if (lit) Canvas(Modifier.fillMaxSize()) { val w = (10f + 34f * k).dp.toPx(); val r = 44.dp.toPx(); val c = Color(0xFFFFF1DC)
        for (i in 0..5) drawRoundRect(c.copy(alpha = k * (.16f - i * .022f)), Offset(w * .5f, w * .5f), Size(size.width - w, size.height - w), CornerRadius(r), Stroke(w * (1f + i * .34f)))
        drawRoundRect(c.copy(alpha = (.35f + .65f * k).coerceAtMost(1f)), Offset(w * .5f, w * .5f), Size(size.width - w, size.height - w), CornerRadius(r), Stroke(w)) }
}

/** The black screen of a long recording: nothing is lit but a small red point with the time, which changes its place so it burns nothing in. The phone's own camera sign stays where it is. */
@Composable internal fun CamBlack(act: Activity?, time: () -> Long, close: () -> Unit) {
    var s by remember { mutableLongStateOf(time() / 1000) }; LaunchedEffect(Unit) { while (true) { s = time() / 1000; delay(1000) } }
    BackHandler { close() }
    DisposableEffect(act) { act?.shine(.01f); onDispose { act?.shine(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { close() }) {
        val n = (s / 20).toInt(); val x = maxWidth * (.12f + n * 37 % 60 / 100f); val y = maxHeight * (.16f + n * 53 % 64 / 100f)
        Row(Modifier.offset(x, y), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFB3261E))); Text("%02d:%02d".format(s / 60, s % 60), color = Color(0xFF5A5A5A), fontSize = 13.sp) } }
}

/** The button for it, at the side while a video is recorded. */
@Composable internal fun CamDim(turn: Float, on: () -> Unit) = Box(Modifier.fillMaxSize().navigationBarsPadding().padding(end = 14.dp), contentAlignment = Alignment.CenterEnd) { CamButton("moon", false, turn, size = 46.dp, back = true) { on() } }
internal fun camGlowName() = tr("Front light that follows the room", "Ortama göre ön ışık")
