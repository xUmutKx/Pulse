package com.umutk.pulse.extras.launcher

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.umutk.pulse.LaunchedVisible
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** The penguin of the Linux desktops, a body in three dimensions: it waddles along the foot of the desktop, stands and looks about, waves, hops when it is touched and falls when it is let go in the air. */
internal object TuxPet {
    fun on(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("tux.on", false)
    fun size() = when (LauncherPrefs.lxStr("tux.size", "m")) { "s" -> 64f; "l" -> 150f; else -> 100f }
    fun walks() = LauncherPrefs.lxOn("tux.walk", true)

    /** The pieces of the penguin standing with its middle at ([x], [y]), [z] pixels to a unit. [step]: how far it is in its stride, [go] how much it walks (0..1); [wave] the right wing up, [flap] both out, [nod] the head's turn and tilt. */
    fun pose(x: Float, y: Float, z: Float, yaw: Float, step: Float, go: Float, wave: Float, flap: Float, nodYaw: Float, nodPitch: Float, shut: Boolean, lean: Float, t: Float): List<GlBodies.Piece> {
        val sway = sin(step) * .13f * go; val breath = sin(t * 2.1f) * .012f
        val m = SkyBody.turn(yaw, -.06f + lean, sway); val bob = abs(sin(step)) * -2.6f * go
        val head = SkyBody.times(m, SkyBody.turn(nodYaw, nodPitch, -sway * .6f)); val hy = y + bob * z
        fun wing(side: Int): GlBodies.Piece { val up = .20f + breath * 4 + flap * (1.15f + .35f * sin(t * 22f)) + (if (side > 0) wave * (2.15f + .28f * sin(t * 11f)) else 0f) + abs(sin(step)) * .10f * go
            return GlBodies.Piece("tux2", SkyBody.times(m, SkyBody.turn(0f, 0f, -side * up)), x, hy, z, SkyBody.move(m, floatArrayOf(22f * side, 0f, 0f)), lamp = true) }
        fun foot(side: Int): GlBodies.Piece { val s = sin(step + if (side > 0) 0f else PI.toFloat()); val lift = maxOf(0f, s) * 5f * go; val flat = SkyBody.turn(yaw, -.06f, 0f)
            return GlBodies.Piece("tux3", SkyBody.times(flat, SkyBody.turn(side * .22f, -maxOf(0f, s) * .45f * go, 0f)), x, y, z, SkyBody.move(flat, floatArrayOf(12f * side, 46f - lift, s * 7f * go)), lamp = true) }
        return listOf(GlBodies.Piece("tux0", m, x, hy, z), GlBodies.Piece("tux1", head, x, hy, z, SkyBody.move(m, floatArrayOf(0f, -17f, 0f))), wing(1), wing(-1), foot(1), foot(-1)) +
            (if (shut) listOf(GlBodies.Piece("tux4", head, x, hy, z, SkyBody.move(m, floatArrayOf(0f, -17f, 0f)))) else emptyList())
    }
}

@Composable
internal fun TuxPetLayer(look: String) {
    if (!TuxPet.on(look) || LauncherSession.startOpen) return
    if (DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) }) return
    val ctx = LocalContext.current; val lite = SatSys.lite(ctx); val side = TuxPet.size()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val den = ctx.resources.displayMetrics.density; val s = side * den * 1.5f; val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        // it stands on what is at the foot of the desktop
        val floor = h - ((if (RingBar.alone(look) && look != "ubuntu") 6f else 46f) + if (RingBar.on(look)) 14f else if (linuxDockOn(look)) 46f else if (FloatBar.on(look)) 20f else 0f) * den
        val at = remember(w, h, side) { floatArrayOf((LauncherPrefs.lxStr("tux.x", "").toFloatOrNull() ?: .7f) * (w - s), floor - s * .93f) }
        val st = remember(side) { FloatArray(10) }   // 0 speed up, 1 held, 2 what it does, 3 time left, 4 step, 5 going, 6 facing, 7 wave, 8 flap, 9 goal
        val stage = remember(lite, side) { BodyStage(!lite, if (lite) .75f else 1f) }; var tick by remember { mutableIntStateOf(0) }
        LaunchedVisible(w, h, side, lite, floor) {
            var last = withFrameNanos { it }; var t = 0f; val rnd = java.util.Random(); st[3] = 1.5f; val gap = if (SatSys.saving(ctx)) 45_000_000L else if (lite) 30_000_000L else 0L
            while (true) { val now = withFrameNanos { it }; if (now - last < gap) continue; val dt = ((now - last) / 1e9f).coerceAtMost(.05f); last = now; t += dt
                val ground = floor - s * .93f; val held = st[1] > 0f
                if (!held) { if (at[1] < ground - .5f || st[0] < 0f) { st[0] += 2600f * den / 2 * dt; at[1] += st[0] * dt; if (at[1] >= ground) { at[1] = ground; st[0] = if (st[0] > 700 * den) -st[0] * .28f else 0f } } else { at[1] = ground; st[0] = 0f } }
                val air = held || at[1] < ground - 3f
                st[3] -= dt
                if (!air && st[3] <= 0f) { val was = st[2].toInt(); val pick = if (was == 1 || !TuxPet.walks()) listOf(0, 0, 2, 3).random() else listOf(1, 1, 1, 0, 2).random(); st[2] = pick.toFloat()
                    st[3] = when (pick) { 1 -> { val far = s * (.8f + rnd.nextFloat() * 3f); st[9] = (at[0] + if (rnd.nextBoolean()) far else -far).coerceIn(0f, maxOf(0f, w - s)); 30f }; 2 -> 2.4f; else -> 2f + rnd.nextFloat() * 4f } }
                val walking = !air && st[2] == 1f; var face = 0f
                if (walking) { val d = st[9] - at[0]; if (abs(d) < 3f) { st[3] = 0f; } else { val v = s * .34f * dt; at[0] += d.coerceIn(-v, v); face = if (d > 0) 1.05f else -1.05f } }
                fun ease(i: Int, to: Float, k: Float) { st[i] += (to - st[i]) * (1f - exp(-dt * k)) }
                ease(5, if (walking) 1f else 0f, 7f); ease(6, face, 5f); ease(7, if (st[2] == 2f && !air) 1f else 0f, 7f); ease(8, if (air) 1f else 0f, 10f); st[4] += dt * 8.5f * st[5]
                val look2 = if (st[2] == 3f) sin(t * 1.3f) * .55f else sin(t * .43f) * .22f; val shut = (t * .27f) % 1f > .965f
                stage.list = TuxPet.pose(s / 2, s * .52f, s / 168f, st[6], st[4], st[5], st[7], st[8], look2 * (1f - st[5] * .6f), sin(t * .7f) * .07f, shut, if (air) .10f else 0f, t); tick++ }
        }
        Box(Modifier.offset { tick; IntOffset(at[0].toInt(), at[1].toInt()) }.size((side * 1.5f).dp)
            .pointerInput(w, side) { detectTapGestures(onTap = { if (st[0] == 0f) { st[0] = -520f * den; at[1] -= 4f; st[2] = 2f; st[3] = 2.5f } }) }
            .pointerInput(w, h, side) { detectDragGestures(onDragStart = { st[1] = 1f }, onDragEnd = { st[1] = 0f; LauncherPrefs.setLx(ctx, "tux.x", (at[0] / (w - s).coerceAtLeast(1f)).toString()) }, onDragCancel = { st[1] = 0f }) { c, d -> c.consume(); at[0] = (at[0] + d.x).coerceIn(-s * .3f, w - s * .7f); at[1] = (at[1] + d.y).coerceIn(0f, floor - s * .93f) } }) { GlView(stage, Modifier.fillMaxSize(), false) }
    }
}
