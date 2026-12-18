/*
 * The mascot as a jelly toy: held, it comes out of the chat's header and follows the finger on a spring; let go, it flies, spins and bounces off
 * the edges of the screen, then swims back to its place in the header. The idea and the spring are from Claude Chat's About page
 * (xUmutKx/ClaudeChat, Extras.kt PlayMascot); here it starts from the header mascot and goes home by itself.
 */
package com.umutk.pulse.extras.ai

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Where the jelly mascot is: out or home, held or flying; positions are in the root's pixels. */
class JellyBuddy {
    var out by mutableStateOf(false)
    var held by mutableStateOf(false)
    /** The finger, while held. */
    var target by mutableStateOf(Offset.Zero)
    /** The middle of the header mascot: where it comes out and goes back to. */
    var home by mutableStateOf(Offset.Zero)
    internal var pos by mutableStateOf(Offset.Zero)
    internal var vel by mutableStateOf(Offset.Zero)
    internal var ang by mutableStateOf(0f)      // degrees
    internal var av by mutableStateOf(0f)       // degrees / s
    internal var outFor = 0f                    // seconds since it was let go

    /** Held: it leaves the header under the finger. */
    fun grab(at: Offset) {
        if (!out) { pos = home; vel = Offset.Zero; ang = 0f; av = 0f }
        out = true; held = true; target = at; outFor = 0f
    }
    fun move(at: Offset) { target = at }
    /** Let go: it flies on with the speed it had and spins with it. */
    fun release() { held = false; outFor = 0f; av += vel.x * 0.15f }
    /** A tap on it while it flies: a spin. */
    fun poke() { av += if (vel.x >= 0) 720f else -720f }
}

/** The flying mascot over the whole chat (put it last in a Box that fills the screen, so it is drawn on top). */
@Composable
internal fun JellyBuddyLayer(j: JellyBuddy, look: MascotStyle.Look, working: Boolean) {
    if (!j.out) return
    val dens = LocalDensity.current
    val mw = with(dens) { 72.dp.toPx() }; val mh = with(dens) { 65.dp.toPx() }
    var area by androidx.compose.runtime.remember { mutableStateOf(IntSize.Zero) }
    var origin by androidx.compose.runtime.remember { mutableStateOf(Offset.Zero) }
    val t = rememberInfiniteTransition(label = "jelly")
    val pulse by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    val spin by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "spin")
    LaunchedEffect(area) {
        if (area.width == 0) return@LaunchedEffect
        var last = 0L
        while (j.out) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.033f); last = now
            val home = j.home - origin
            var p = j.pos - origin; var v = j.vel
            val acc: Offset = if (j.held) {
                val k = 260f; val c = 2f * kotlin.math.sqrt(k) * 0.5f       // slightly under-damped: wobbly
                (j.target - origin - p) * k - v * c
            } else {
                j.outFor += dt
                // free for a moment (it flies and bounces), then pulled home harder and harder
                val pull = if (j.outFor < 1.2f) 0f else ((j.outFor - 1.2f) * 6f).coerceAtMost(40f)
                (home - p) * pull - v * (if (j.outFor < 1.2f) 0.35f else 2.4f)
            }
            v += acc * dt; p += v * dt
            // walls
            var a2 = j.av
            val minX = mw / 2f; val maxX = area.width - mw / 2f; val minY = mh / 2f; val maxY = area.height - mh / 2f
            if (p.x < minX) { p = Offset(minX, p.y); if (v.x < 0) { a2 += v.y * 0.05f; v = Offset(-v.x * 0.8f, v.y) } }
            if (p.x > maxX) { p = Offset(maxX, p.y); if (v.x > 0) { a2 -= v.y * 0.05f; v = Offset(-v.x * 0.8f, v.y) } }
            if (p.y < minY) { p = Offset(p.x, minY); if (v.y < 0) { a2 -= v.x * 0.05f; v = Offset(v.x, -v.y * 0.8f) } }
            if (p.y > maxY) { p = Offset(p.x, maxY); if (v.y > 0) { a2 += v.x * 0.05f; v = Offset(v.x, -v.y * 0.8f) } }
            // rotation: leans against the pull while held, spins freely after a throw, then unwinds to upright
            val err = j.ang - 360f * kotlin.math.round(j.ang / 360f)
            val rest = if (j.held) 70f else 5f
            val damp = if (j.held) 5f else 0.9f
            a2 += (-err * rest - a2 * damp - (if (j.held) acc.x * 0.05f else 0f)) * dt
            j.ang += a2 * dt
            j.av = a2; j.pos = p + origin; j.vel = v
            // back in its place, slow and upright: it goes into the header
            if (!j.held && j.outFor > 1.5f && (p - home).getDistance() < mw * 0.25f && v.getDistance() < mw * 2f && kotlin.math.abs(err) < 20f) { j.out = false; j.held = false }
        }
    }
    val glow = Color(0xFFD97757)
    Box(Modifier.fillMaxSize().onGloballyPositioned { area = it.size; origin = it.positionInRoot() }) {
        val local = j.pos - origin
        Canvas(Modifier.fillMaxSize()) {
            val r = 80.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = .55f * pulse), glow.copy(alpha = .18f * pulse), Color.Transparent), local, r), r, local)
            for (i in 0 until 12) {
                val an = (i / 12f + spin * (if (i % 2 == 0) 1f else -1f)) * 6.2831855f
                val rr = r * (if (i % 2 == 0) 0.80f else 0.60f)
                val q = Offset(local.x + rr * kotlin.math.cos(an), local.y + rr * kotlin.math.sin(an))
                val tw = (0.5f + 0.5f * kotlin.math.sin((spin * 6.2831855f * 3f) + i * 1.7f)).coerceIn(0f, 1f)
                val sz = (3f + 5f * tw) * density
                val col = (if (i % 3 == 0) Color(0xFFFFE082) else Color.White).copy(alpha = .25f + .75f * tw)
                drawLine(col, Offset(q.x - sz, q.y), Offset(q.x + sz, q.y), density)
                drawLine(col, Offset(q.x, q.y - sz), Offset(q.x, q.y + sz), density)
                drawCircle(col, sz / 3f, q)
            }
        }
        val speed = j.vel.getDistance()
        val stretch = 1f + (speed / 5000f).coerceAtMost(0.18f)
        Box(Modifier.size(72.dp, 65.dp).graphicsLayer {
            translationX = local.x - mw / 2f; translationY = local.y - mh / 2f
            rotationZ = j.ang; scaleX = stretch; scaleY = 2f - stretch
        }) { AiMascot(look, working, null, Modifier.fillMaxSize(), closedEyes = j.held) }
    }
}
