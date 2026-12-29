package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.umutk.pulse.LaunchedVisible
import kotlin.math.exp
import kotlin.math.sin

/** Rivet on the desktop: the parts of [RobotMesh] posed by what the assistant is at, drawn by the graphics chip. */
internal object Rivet {
    const val KIND = "rivet"
    /** "low", "mid", "ultra": how fine it is drawn and how often. */
    fun quality(c: Context) = LauncherPrefs.lxStr("rivet.q", if (SatSys.small(c)) "low" else "mid")
    /** What it wears: the paint, how dark its bare metal is, the colour of its lights (none: their own). */
    class Coat(val id: String, val en: String, val tr: String, val paint: Color, val dim: Float = 1f, val led: Color? = null)
    val COATS = listOf(Coat("sea", "Sea green", "Petrol yeşili", Color(0xFF3F7F7B)), Coat("dark", "Darkstar", "Darkstar", Color(0xFF1C1C1F), .40f, Color(0xFFFF2430)), Coat("cream", "Cream", "Krem", Color(0xFFBEB39D)))
    /** The coat chosen; "own" is a colour of one's own. */
    fun coat(): Coat { val id = LauncherPrefs.lxStr("rivet.coat", "sea"); return COATS.firstOrNull { it.id == id } ?: Coat("own", "", "", Color(LauncherPrefs.lxStr("rivet.paint", "").toLongOrNull(16)?.toInt()?.let { it or (0xFF shl 24) } ?: 0xFF8A4B32.toInt())) }
    /** A picture of it standing still, for the lists; read once for each coat, off the main thread. */
    private var still by mutableStateOf<Map<String, ImageBitmap>>(emptyMap())
    private val making = HashSet<String>()
    private fun make(c: Context, id: String) { if (!making.add(id)) return; Thread { runCatching { val b = c.assets.open("rivet/still_$id.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap(); android.os.Handler(android.os.Looper.getMainLooper()).post { still = still + (id to b) } } }.start() }
    fun DrawScope.rivet(right: Boolean) { val id = coat().id.let { if (it == "own") "cream" else it }; val b = still[id] ?: return GlBodies.app?.let { make(it, id) } ?: Unit; val side = size.minDimension.toInt()
        // it is made looking a little to the left
        if (right) scale(-1f, 1f) { drawImage(b, dstSize = IntSize(side, side), filterQuality = FilterQuality.Medium) } else drawImage(b, dstSize = IntSize(side, side), filterQuality = FilterQuality.Medium) }
}

private const val PUFFS = 14
private const val SMOKE = 11

/** [pose] idle, walk, sit, sleep, fly; [at]: its middle in the window, for the eyes that follow the pointer. */
@Composable
internal fun RivetView(pose: String, right: Boolean, blink: Boolean, talking: Boolean, thinking: Boolean, listening: Boolean, at: () -> Offset, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current; val q = Rivet.quality(ctx); val low = q == "low"; var bad by remember { mutableStateOf(false) }
    val stage = remember(q) { BodyStage(!low, if (low) .6f else 1f, if (low) 33 else 16) }
    val now by rememberUpdatedState(arrayOf<Any>(pose, right, blink, talking, thinking, listening)); val side = remember { floatArrayOf(1f) }; val born = remember { floatArrayOf(1.8f) }
    // the dust its tracks raise: place, age and size of each puff, in parts of the picture's side
    val dust = remember { FloatArray((PUFFS + SMOKE) * 4) { if (it % 4 == 2) 9f else 0f } }; var haze by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    LaunchedVisible(q) {
        var due = 0f; var next = 0; var puff = 0f; var up = 0
        val s = RobotPose.Now(yaw = if (right) .4f else -.4f); var last = withFrameNanos { it }; var t = 0f; val gap = if (SatSys.saving(ctx)) 45_000_000L else if (q == "ultra") 0L else if (low) 30_000_000L else 14_000_000L
        while (true) { val f = withFrameNanos { it }; if (f - last < gap) continue; val dt = ((f - last) / 1e9f).coerceAtMost(.05f); last = f; t += dt; if (born[0] > 0f) born[0] -= dt
            val p = now[0] as String; val r = now[1] as Boolean; val says = now[3] as Boolean; val thinks = now[4] as Boolean; val hears = now[5] as Boolean; val drives = p == "walk" || p == "fly"
            fun ease(v: Float, to: Float, k: Float) = v + (to - v) * (1f - exp(-dt * k))
            val dir = if (r) 1f else -1f
            s.t = t; s.yaw = ease(s.yaw, if (drives) dir * 1.12f else if (says || hears) dir * .12f else dir * .36f, 4.5f)
            s.go = ease(s.go, if (drives) 1f else 0f, 5f); s.roll = (s.roll + dt * .42f * s.go) % 1000f; s.low = ease(s.low, if (p == "sit") 1f else 0f, 5f); s.sleep = ease(s.sleep, if (p == "sleep") 1f else 0f, 2.6f)
            s.talk = ease(s.talk, if (says) 1f else 0f, 7f); s.think = ease(s.think, if (thinks && !says) 1f else 0f, 5f); s.listen = ease(s.listen, if (hears) 1f else 0f, 6f); s.wave = ease(s.wave, if (born[0] > 0f && !drives) 1f else 0f, 6f); s.blink = ease(s.blink, if (now[2] as Boolean) 1f else 0f, 40f)
            if (!low) { var any = false; due -= dt
                if (p == "walk" && s.go > .4f && due <= 0f) { due = .075f; val i = next++ % PUFFS * 4; dust[i] = .5f - dir * (.20f + .16f * kotlin.random.Random.nextFloat()); dust[i + 1] = .90f + .04f * kotlin.random.Random.nextFloat(); dust[i + 2] = 0f; dust[i + 3] = .05f + .05f * kotlin.random.Random.nextFloat() }
                puff -= dt
                if (p != "sleep" && puff <= 0f) { puff = if (drives) .16f else 1.5f; val i = (PUFFS + up++ % SMOKE) * 4; val v = SkyBody.move(SkyBody.turn(s.yaw, -.10f, 0f), floatArrayOf(14f, -16f, -12f)); dust[i] = .5f + v[0] / 116f; dust[i + 1] = .505f + v[1] / 116f; dust[i + 2] = 0f; dust[i + 3] = .015f }
                for (i in 0 until PUFFS + SMOKE) { val k = i * 4; val smoke = i >= PUFFS; if (dust[k + 2] < 1f) { any = true; dust[k + 2] += dt / (if (smoke) 1.7f else 1.1f); dust[k] -= dir * dt * (if (drives || !smoke) .10f else .02f); dust[k + 1] -= dt * (if (smoke) .13f else .07f) } }
                if (any) haze = f }
            // the eyes go to the finger or the pointer for a while after it moved, else to the one before the screen and now and then about
            val c = at(); val seen = SatSys.lastX >= 0 && android.os.SystemClock.uptimeMillis() - SatSys.lastAt < 2500 && p != "sleep"; val far = side[0] * 2.4f
            val lx = if (seen) ((SatSys.lastX - c.x) / far).coerceIn(-1f, 1f) * .9f - s.yaw * .8f else -s.yaw * .75f + (if (sin(t * .31f) > .55f) sin(t * .9f) * .5f else 0f); val ly = if (seen) ((SatSys.lastY - c.y) / far).coerceIn(-1f, 1f) * -.5f else sin(t * .43f) * .05f
            s.look = ease(s.look, lx.coerceIn(-1.1f, 1.1f), 5f); s.nod = ease(s.nod, ly, 5f)
            val w = side[0]; val coat = Rivet.coat(); stage.list = RobotPose.parts(s).mapIndexed { i, e -> GlBodies.Piece(e.mesh, e.m, w / 2, w * .505f, w / 116f, e.o, shade = coat.dim, tint = coat.paint, led = coat.led, lamp = (t * 1.4f).toInt() % 2 == 0, over = i == 0, gloss = 1f + s.talk * .7f * sin(t * 9f).let { v -> v * v }) }
        }
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) { side[0] = size.minDimension
            // what it stands on
            val r = size.width * .42f; val c = Offset(size.width / 2, size.height * .94f); scale(1f, .15f, c) { drawCircle(Brush.radialGradient(0f to Color(0x8C000000), .6f to Color(0x59000000), 1f to Color.Transparent, center = c, radius = r), r, c) }
            haze; for (i in 0 until PUFFS + SMOKE) { val smoke = i >= PUFFS; val tone = if (smoke) Color(.36f, .36f, .38f) else Color(.62f, .54f, .42f); val k = i * 4; val a = dust[k + 2]; if (a < 1f) { val o = Offset(dust[k] * size.width, dust[k + 1] * size.height); val g = (dust[k + 3] + a * .11f) * size.width; drawCircle(Brush.radialGradient(0f to tone.copy(alpha = (if (smoke) .34f else .42f) * (1f - a) * (1f - a)), 1f to tone.copy(alpha = 0f), center = o, radius = g), g, o) } }
            if (bad) with(Rivet) { rivet(right) } }
        if (!bad) GlView(stage, Modifier.fillMaxSize(), false) { bad = true }
    }
}
