package com.umutk.pulse.extras.launcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umutk.pulse.LaunchedVisible
import kotlin.math.sin

/**
 * The windows of a Linux desktop as panes of glass in a room: the front one near and straight, the ones behind it smaller, higher and turned a little to the
 * middle, all with a lit edge and the light of the room on them. Off until it is turned on.
 */
internal object Glass3d {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("g3.on", false)
    /** A new window comes up behind the one in front. */
    fun behind() = LauncherPrefs.lxOn("g3.behind", true)
    fun lite() = LauncherPrefs.lxOn("g3.lite", false) || LauncherPrefs.lxOn("lite", false)
    fun clear() = (LauncherPrefs.lxStr("g3.clear", "").toFloatOrNull() ?: .45f).coerceIn(0f, .9f)
    fun glow() = (LauncherPrefs.lxStr("g3.glow", "").toFloatOrNull() ?: .6f).coerceIn(0f, 1f)
    fun edge(): Color = SatSys.colour() ?: SpaceKit.theme().glow
    /** How many windows stand before [w]. */
    fun depth(w: DWin, look: String) = DesktopWindows.list.count { it !== w && !it.min && it.z > w.z && it.start != "win:pc" && LinuxDesk.shows(it, look) }
}

/** The place of window [w] in the room. */
@Composable
internal fun Modifier.inRoom(w: DWin, look: String, fw: Dp, areaW: Dp): Modifier {
    if (!Glass3d.on(look) || w.start == "win:pc") return this
    val back by animateFloatAsState(Glass3d.depth(w, look).coerceAtMost(5).toFloat(), spring(.8f, 170f), label = "depth"); val lite = Glass3d.lite(); val dens = LocalContext.current.resources.displayMetrics.density
    var t by remember { mutableFloatStateOf(0f) }; val still = lite || w.max
    LaunchedVisible(still) { if (!still) { val from = withFrameNanos { it }; while (true) { withFrameNanos { t = (it - from) / 1e9f } } } }
    return this.graphicsLayer {
        if (w.max) return@graphicsLayer
        // where its middle is, from the left edge (-1) to the right (1): the panes turn to whoever looks
        val side = (((w.x + fw.value / 2) / areaW.value.coerceAtLeast(1f)) * 2 - 1).coerceIn(-1f, 1f); val k = (1f - .055f * back)
        cameraDistance = 16f * dens; rotationY = if (lite) 0f else -side * (3f + back * 5f); rotationX = if (lite) 0f else back * 1.6f
        scaleX = k; scaleY = k; translationY = (-back * 20f + (if (still) 0f else sin(t * .9f + w.id * 1.7f) * 2.2f)) * dens; alpha = 1f - .07f * back
        shadowElevation = 0f
    }
}

/** The glass itself over the window: a bevel, the light sliding over it, a glowing edge. */
@Composable
internal fun Modifier.glassEdge(w: DWin, look: String, corner: Dp): Modifier {
    if (!Glass3d.on(look)) return this
    val c = Glass3d.edge(); val glow = Glass3d.glow(); val lite = Glass3d.lite(); val back = Glass3d.depth(w, look)
    return this.drawWithContent {
        drawContent(); val r = CornerRadius(if (w.max) 0f else corner.toPx()); val u = density
        if (!lite) { // the room's light: a slanting band, and a softer one beside it
            val x = size.width * (.18f + .5f * ((w.x / 400f) % 1f)); clipRect { for ((o, wd, a) in listOf(Triple(0f, .22f, .075f), Triple(.30f, .07f, .05f))) { val p = Path().apply { moveTo(x + size.width * o, 0f); lineTo(x + size.width * (o + wd), 0f); lineTo(x + size.width * (o + wd) - size.height * .42f, size.height); lineTo(x + size.width * o - size.height * .42f, size.height); close() }; drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = a), Color.White.copy(alpha = a * .15f)))) } } }
        if (back > 0) drawRoundRect(Color.Black.copy(alpha = (.10f * back).coerceAtMost(.4f)), cornerRadius = r)
        if (!lite) for (i in 3 downTo 1) drawRoundRect(c.copy(alpha = .10f * glow), cornerRadius = r, style = Stroke(i * 4.5f * u))
        drawRoundRect(c.copy(alpha = .30f + .65f * glow), cornerRadius = r, style = Stroke(1.6f * u))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x14FFFFFF), Color(0x05FFFFFF), Color(0x55FFFFFF))), Offset(1.8f * u, 1.8f * u), Size(size.width - 3.6f * u, size.height - 3.6f * u), r, style = Stroke(1f * u))
    }
}
