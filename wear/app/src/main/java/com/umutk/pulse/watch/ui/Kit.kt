package com.umutk.pulse.watch.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.material.curvedText
import kotlinx.coroutines.delay
import java.util.Date

/** The colours of Pulse Watch: true black (the watch's screen is off where it is black), white text, one accent. */
object W {
    val bg = Color.Black
    val text = Color.White
    val sub = Color(0xFFA9B0B8)
    val card = Color(0xFF1B1F24)
    val red = Color(0xFFFF5A5F)
    val green = Color(0xFF5BD68A)
    var accent by mutableStateOf(Color(0xFF4FC3F7))
    /** The glow at the top of every page (Settings > Glow). Off by default: AMOLED black, the screen is off where it is black. */
    var glow by mutableStateOf<Color?>(null)
    var glowOn by mutableStateOf(false)
    /** The font of the whole watch (Settings > Font). */
    var font by mutableStateOf(0)
    val FONTS = listOf("Default" to "sans-serif", "Light" to "sans-serif-light", "Condensed" to "sans-serif-condensed", "Medium" to "sans-serif-medium",
        "Serif" to "serif", "Mono" to "monospace", "Rounded" to "casual", "Thin" to "sans-serif-thin", "Smallcaps" to "sans-serif-smallcaps", "Black" to "sans-serif-black")
    fun typeface(bold: Boolean = false): android.graphics.Typeface = android.graphics.Typeface.create(FONTS[font.coerceIn(0, FONTS.size - 1)].second, if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
    val family: androidx.compose.ui.text.font.FontFamily get() = androidx.compose.ui.text.font.FontFamily(typeface())

    /** The colour of each app's round icon, like the icons of a watch's own apps. */
    val HUES = listOf(0xFF2979FF, 0xFFFF5252, 0xFF00C853, 0xFFFFAB00, 0xFFAA00FF, 0xFF00B8D4, 0xFFFF4081, 0xFF64DD17, 0xFFFF6D00, 0xFF6200EA, 0xFF00BFA5, 0xFFF50057)
    fun hue(key: String): Color = Color(HUES[(key.hashCode() and 0x7fffffff) % HUES.size])
}

/** A round icon tile: the colour as a lit gradient (light at the top left), the sign in white. */
@Composable
fun IconTile(icon: String, color: Color, size: Dp = 34.dp, textSize: TextUnit = 17.sp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(lerp(color, Color.White, .28f), color, lerp(color, Color.Black, .35f)))),
        contentAlignment = Alignment.Center,
    ) { T(icon, size = textSize) }
}

/** A line of text in the watch's style (the plain text of Compose, so nothing of a phone theme comes along). */
@Composable
fun T(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = W.text,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) = BasicText(text, modifier, style = TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align, fontFamily = W.family), overflow = TextOverflow.Ellipsis, maxLines = maxLines)

/** How far content keeps from the edge: a round screen loses its corners, so the content of a page is narrower at the top and bottom. */
@Composable
fun edge(): Dp = if (LocalConfiguration.current.isScreenRound) 22.dp else 10.dp

/** The time along the top edge of the screen, curved like the watch's own (updated every minute). */
@Composable
fun CurvedTime() {
    val ctx = LocalContext.current
    val now by produceState(System.currentTimeMillis()) { while (true) { value = System.currentTimeMillis(); delay(1000L) } }
    val text = remember(now / 60_000L) { DateFormat.getTimeFormat(ctx).format(Date(now)) }
    CurvedLayout(Modifier.fillMaxSize(), anchor = 270f) {
        curvedText(text = text, style = CurvedTextStyle(fontSize = 13.sp, color = W.sub))
    }
}

/** A page of the watch: black, the time curved at the top, the content in the middle. */
@Composable
fun Page(showTime: Boolean = true, glow: Color? = null, content: @Composable BoxScope.() -> Unit) {
    val g = glow ?: W.glow ?: W.accent
    Box(Modifier.fillMaxSize().background(W.bg).drawBehind {
        if (!W.glowOn) return@drawBehind
        // a light from the top in the page's colour, a softer one from the bottom
        drawRect(Brush.radialGradient(listOf(g.copy(alpha = .34f), g.copy(alpha = .10f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(size.width / 2, -size.height * .1f), radius = size.width * .85f))
        drawRect(Brush.radialGradient(listOf(lerp(g, Color(0xFFB388FF), .5f).copy(alpha = .14f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 1.05f), radius = size.width * .6f))
    }) {
        content()
        if (showTime) CurvedTime()
    }
}

/** A row of a list: a round tile with the icon, the name, and a line under it; wide, rounded, easy to hit with a finger. */
@Composable
fun Chip(label: String, icon: String? = null, secondary: String? = null, color: Color = W.card, tint: Color? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, .07f), color)))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .14f), Color.White.copy(alpha = .02f))), RoundedCornerShape(26.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconTile(icon, tint ?: W.hue(label), 32.dp, 16.sp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            T(label, size = 15.sp, weight = FontWeight.Medium, maxLines = 1)
            if (secondary != null) T(secondary, color = W.sub, size = 12.sp, maxLines = 1)
        }
    }
}

/** A round button with a word or a sign on it. */
@Composable
fun RoundButton(label: String, size: Dp = 52.dp, color: Color = W.card, textColor: Color = W.text, textSize: TextUnit = 18.sp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(lerp(color, Color.White, .16f), color, lerp(color, Color.Black, .25f))))
            .border(1.dp, Color.White.copy(alpha = .10f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        T(label, color = textColor, size = textSize, weight = FontWeight.SemiBold, align = TextAlign.Center)
    }
}

/** A list title in the accent colour, centred. */
@Composable
fun Header(text: String) = T(text, Modifier.fillMaxWidth().padding(bottom = 4.dp), color = W.accent, size = 14.sp, weight = FontWeight.SemiBold, align = TextAlign.Center)

/**
 * The crown (or the bezel) turns a value: [stepPx] of scrolling is one step, [onStep] gets +1 or -1 for each step. The page takes the focus when it opens,
 * so the crown works at once.
 */
@Composable
fun Modifier.crown(stepPx: Float = 48f, onStep: (Int) -> Unit): Modifier {
    val fr = remember { FocusRequester() }
    var acc by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    return this
        .onRotaryScrollEvent { e ->
            acc += e.verticalScrollPixels
            while (acc >= stepPx) { acc -= stepPx; onStep(1) }
            while (acc <= -stepPx) { acc += stepPx; onStep(-1) }
            true
        }
        .focusRequester(fr)
        .focusable()
}

/** A short tick under the finger (the crown's steps, a button). */
fun tick(c: Context, strong: Boolean = false) {
    runCatching {
        val v = c.getSystemService(Vibrator::class.java) ?: return
        v.vibrate(VibrationEffect.createPredefined(if (strong) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK))
    }
}

/** A long buzz (the end of a timer). */
fun buzz(c: Context) {
    runCatching {
        val v = c.getSystemService(Vibrator::class.java) ?: return
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 600), -1))
    }
}

/** Minutes and seconds (and hours when there are some) of [ms]. */
fun clock(ms: Long, hundredths: Boolean = false): String {
    val t = ms.coerceAtLeast(0L)
    val h = t / 3_600_000L; val m = t / 60_000L % 60; val s = t / 1000L % 60; val cs = t / 10L % 100
    val base = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    return if (hundredths) "$base.%02d".format(cs) else base
}
