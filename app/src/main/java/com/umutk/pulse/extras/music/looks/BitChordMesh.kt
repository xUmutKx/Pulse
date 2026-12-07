/*
 * BitChord's Now Playing backdrop, taken from BitChord (github.com/kushagrasinghx/BitChord, GPL-3.0, ui/player/MeshGradient.kt):
 * four luminous colour blobs sampled from the album art, drawn as soft radial gradients along a smootherstep falloff and blurred
 * into a mesh, crossfading on a track change and drifting a little before coming to rest. Adapted to Pulse: the palette is read from
 * an ImageBitmap that Pulse already has (local covers too), without BitChord's image loader or AutoMix hand-over.
 */
package com.umutk.pulse.extras.music.looks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val FallbackColors = listOf(Color(0xFF3A1C71), Color(0xFFD76D77), Color(0xFF2B5876), Color(0xFFFFAF7B))

/** The four mesh colours. */
@Immutable
data class MeshPalette(val colors: List<Color>)

private const val BLOB_ALPHA = 0.85f
private const val FADE_CURVE_STOPS = 16
private const val DRIFT_RADIANS = (PI * 0.45f).toFloat()

private fun smootherStep(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * x * (x * (x * 6f - 15f) + 10f) }

/** The mesh palette of a cover, read off the main thread (and kept per picture). */
@Composable
fun rememberMeshPalette(art: ImageBitmap?): MeshPalette {
    val p by produceState(cache[art] ?: MeshPalette(FallbackColors), art) {
        if (art == null) { value = MeshPalette(FallbackColors); return@produceState }
        cache[art]?.let { value = it; return@produceState }
        val got = withContext(Dispatchers.Default) { MeshPalette(paletteOf(art)) }
        cache[art] = got; value = got
    }
    return p
}
private val cache = java.util.WeakHashMap<ImageBitmap, MeshPalette>()

/**
 * The blobs drift when there is a reason to (the player opening, or [trackKey] changing) and then come to rest; [continuous] keeps them
 * orbiting. The whole layer is scaled up so the blur's clamped edges never show, then blurred (RenderEffect, Android 12+).
 */
@Composable
fun MeshGradientBackground(
    palette: MeshPalette, modifier: Modifier = Modifier, trackKey: Any? = null, driftMillis: Int = 8_000,
    continuous: Boolean = false, blurRadius: Dp = 64.dp, colorFadeMillis: Int = 1400,
) {
    val tuned = palette.tunedSlots()
    val slots = tuned.mapIndexed { i, c -> animateColorAsState(c, tween(colorFadeMillis), label = "meshColor$i") }
    val base by animateColorAsState(tuned.first().dimmed(), tween(colorFadeMillis), label = "meshBase")
    val phase = remember { Animatable(0f) }
    LaunchedEffect(trackKey, continuous) {
        if (continuous) while (isActive) phase.animateTo(phase.value + (2 * PI).toFloat(), tween(driftMillis * 4, easing = LinearEasing))
        else phase.animateTo(phase.value + DRIFT_RADIANS, tween(driftMillis, easing = FastOutSlowInEasing))
    }
    Canvas(modifier.fillMaxSize().clipToBounds().graphicsLayer { scaleX = 1.3f; scaleY = 1.3f }.background(base).blur(blurRadius)) {
        val anchors = listOf(Offset(0.20f, 0.25f), Offset(0.80f, 0.20f), Offset(0.75f, 0.80f), Offset(0.25f, 0.75f))
        val speeds = listOf(1f, -0.7f, 0.85f, -1.15f)
        val drift = phase.value
        slots.forEachIndexed { index, s ->
            val color = s.value
            val a = anchors[index]
            val center = Offset((a.x + 0.16f * cos(drift * speeds[index] + index * 1.7f)) * size.width, (a.y + 0.16f * sin(drift * speeds[index] * 0.9f + index * 2.3f)) * size.height)
            val radius = size.maxDimension * 0.62f
            drawCircle(Brush.radialGradient(colorStops = Array(FADE_CURVE_STOPS + 1) { i -> val t = i / FADE_CURVE_STOPS.toFloat(); t to color.copy(alpha = BLOB_ALPHA * (1f - smootherStep(t))) },
                center = center, radius = radius), radius = radius, center = center)
        }
        // a gentle scrim so white text stays legible over bright art
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.38f))))
    }
}

private fun MeshPalette.tunedSlots(): List<Color> = (colors.ifEmpty { FallbackColors } + FallbackColors).take(4).map { it.tuned() }

private fun paletteOf(bitmap: ImageBitmap): List<Color> {
    fun swatchesOf(clear: Boolean): List<Color> = runCatching {
        val b = androidx.palette.graphics.Palette.from(bitmap.asAndroidBitmap().let { if (it.config == android.graphics.Bitmap.Config.HARDWARE) it.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else it }).maximumColorCount(24)
        if (clear) b.clearFilters()
        b.generate().swatches.sortedByDescending { it.population }.map { Color(it.rgb) }
    }.getOrDefault(emptyList())
    val found = swatchesOf(false).ifEmpty { swatchesOf(true) }
    val distinct = found.distinctEnough()
    return when { distinct.isEmpty() -> FallbackColors; distinct.size >= 4 -> distinct.take(4); else -> distinct.expandedToFour() }
}

private fun List<Color>.distinctEnough(): List<Color> { val kept = mutableListOf<Color>(); forEach { c -> if (kept.none { it.isCloseTo(c) }) kept += c }; return kept }
private fun Color.isCloseTo(o: Color): Boolean { val a = hsl(); val b = o.hsl(); val hueGap = abs(a[0] - b[0]).let { min(it, 360f - it) }; return hueGap < 15f && abs(a[2] - b[2]) < 0.12f }
private fun List<Color>.expandedToFour(): List<Color> { val out = toMutableList(); var step = 1; while (out.size < 4) { out += this[(out.size - size) % size].shifted(24f * step, 0.12f * step); step++ }; return out }
private fun Color.shifted(hue: Float, light: Float): Color { val h = hsl(); h[0] = (h[0] + hue) % 360f; h[2] = (h[2] + light).coerceIn(0.2f, 0.7f); return Color(ColorUtils.HSLToColor(h)) }
private fun Color.hsl(): FloatArray = FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }
private fun Color.tuned(): Color { val h = hsl(); h[1] = (h[1] * 1.35f).coerceAtMost(1f); h[2] = h[2].coerceIn(0.28f, 0.58f); return Color(ColorUtils.HSLToColor(h)) }
private fun Color.dimmed(): Color { val h = hsl(); h[2] = 0.12f; return Color(ColorUtils.HSLToColor(h)) }

/** BitChord's switches inside Pulse: the mesh backdrop (on by default, local covers too) and the blur of the lines off the sung one. */
object BitChordPrefs {
    private fun sp(c: android.content.Context) = c.getSharedPreferences("bitchord_look", 0)
    fun mesh(c: android.content.Context) = sp(c).getBoolean("mesh", true)
    fun setMesh(c: android.content.Context, v: Boolean) { sp(c).edit().putBoolean("mesh", v).apply(); ver.intValue++ }
    fun lyricsBlur(c: android.content.Context) = sp(c).getBoolean("lyrics_blur", true)
    fun setLyricsBlur(c: android.content.Context, v: Boolean) { sp(c).edit().putBoolean("lyrics_blur", v).apply(); ver.intValue++ }
    val ver = androidx.compose.runtime.mutableIntStateOf(0)
}
