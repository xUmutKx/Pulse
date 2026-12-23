package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The bird's family on this phone: kept in a file of its own, brought up to date from the clock whenever the desktop shows. */
internal object BirdLife {
    private var state: NestState? = null
    /** Changes with every change of the family, so the drawing follows. */
    var tick by mutableIntStateOf(0)
        private set
    /** The nest, its feet in the desktop's pixels, and which way there is room beside it; null while it is not on the screen. */
    var spot: Offset? = null
    /** How far the chicks have their beaks open, 0 to 1. */
    var beg by mutableFloatStateOf(0f)
    /** The desktop bird itself sits in the nest (its mate gets up meanwhile). */
    var sitting by mutableStateOf(false)

    fun on(look: String) = DeskBird.on(look) && LauncherPrefs.lxOn("bird.nest", true)
    fun pace(): Float = when (LauncherPrefs.lxStr("bird.pace", "n")) { "fast" -> 1f; "slow" -> .07f; else -> .25f }
    private fun sp(c: Context) = c.getSharedPreferences("bird_life", Context.MODE_PRIVATE)

    fun get(c: Context): NestState = state ?: (NestState.read(sp(c).getString("nest", "") ?: "") ?: NestState()).also { state = it }
    fun update(c: Context, change: (NestState) -> Unit = {}): NestState {
        val s = get(c); s.advance(System.currentTimeMillis(), pace()); change(s)
        sp(c).edit().putString("nest", s.write()).apply(); tick++; return s
    }
    fun restart(c: Context) { state = NestState(); update(c) }

    /** What the family is doing now, for the settings. */
    fun line(s: NestState): String = when (s.phase) {
        NestState.Phase.BUILD -> tr("Building the nest", "Yuva yapılıyor") + "  " + (s.twigs / NestState.TWIGS * 100).toInt() + "%"
        NestState.Phase.LAY -> s.eggs.toInt().let { tr(if (it == 1) "1 egg" else "$it eggs", "$it yumurta") }
        NestState.Phase.BROOD -> tr("${s.goal} eggs, kept warm", "${s.goal} yumurta, kuluçkada") + "  " + (s.warm * 100).toInt() + "%"
        NestState.Phase.FEED -> tr("${s.chicks.size} chicks", "${s.chicks.size} yavru") + "  " + (s.chicks.map { it.grown }.average() * 100).toInt() + "%"
        NestState.Phase.YOUNG -> tr("${s.young} young birds", "${s.young} genç kuş")
    }

    private val PEEP = listOf(floatArrayOf(5200f, 6100f, 60f, 45f, .15f), floatArrayOf(5400f, 6300f, 55f, 50f, .15f), floatArrayOf(5100f, 6000f, 60f, 0f, .15f))
    suspend fun peep() { if (DeskBird.sound()) DeskBird.play(PEEP, .45f) }

    // ------------------------------------------------------------------ drawing: units of the bird's own box, the nest's middle at (0, 0) of its foot

    private val STRAW = listOf(Color(0xFF6B4A2B), Color(0xFF8A6238), Color(0xFFA97C4A), Color(0xFFC79A63), Color(0xFF54391F))
    private const val HALF = 38f
    /** The bowl from the side: how high its rim and its floor are at [x]. */
    private fun rim(x: Float) = -17f - (x / HALF) * (x / HALF) * 4f
    private fun floor(x: Float) = -15f * (1f - sqrt((1f - (x / HALF) * (x / HALF)).coerceAtLeast(0f)))

    private class Twig(val a: Offset, val m: Offset, val b: Offset, val c: Color, val w: Float)
    /** The front's twigs, laid the same way every time, the lowest first. */
    private val FRONT: List<Twig> = Random(7).let { r ->
        List(84) { i ->
            val x = (r.nextFloat() * 2 - 1) * HALF * .9f
            val y = floor(x) + (rim(x) - floor(x)) * ((i / 84f) * .85f + r.nextFloat() * .15f)
            val len = 7f + r.nextFloat() * 10f; val tilt = (r.nextFloat() - .5f) * 6f + x * .05f
            val a = Offset((x - len / 2).coerceIn(-HALF - 3, HALF + 3), y + tilt / 2); val b = Offset((x + len / 2).coerceIn(-HALF - 3, HALF + 3), y - tilt / 2)
            Twig(a, Offset(x, y + 1.6f + r.nextFloat() * 1.6f), b, STRAW[r.nextInt(STRAW.size)], .8f + r.nextFloat() * .9f)
        }
    }

    private fun DrawScope.twig(t: Twig) {
        val p = Path().apply { moveTo(t.a.x, t.a.y); quadraticBezierTo(t.m.x, t.m.y, t.b.x, t.b.y) }
        drawPath(p, Color(0x55000000), style = Stroke(t.w + .7f, cap = StrokeCap.Round)); drawPath(p, t.c, style = Stroke(t.w, cap = StrokeCap.Round))
    }

    /** What lies behind the nest's front: the far rim and the hollow. */
    fun DrawScope.nestBack(done: Float) {
        if (done < .7f) return
        val a = ((done - .7f) / .3f).coerceIn(0f, 1f)
        drawOval(Brush.verticalGradient(listOf(Color(0xFF7A5631), Color(0xFF2A1B0E)), -25f, -13f), Offset(-HALF, -25f), Size(HALF * 2, 13f), alpha = a)
        drawOval(Color(0xFF1C120A), Offset(-HALF + 5, -22.6f), Size(HALF * 2 - 10, 9f), alpha = a)
        for (i in 0 until (14 * a).toInt()) FRONT[i * 5].let { t -> twig(Twig(Offset(t.a.x, -21f - i % 3), Offset(t.m.x, -23.5f), Offset(t.b.x, -21.5f + i % 2), t.c, t.w)) }
    }

    fun DrawScope.nestFront(done: Float) {
        val body = Path().apply { moveTo(-HALF, rim(-HALF)); var x = -HALF; while (x < HALF) { x += 4f; lineTo(x, rim(x)) }; while (x > -HALF) { lineTo(x, floor(x)); x -= 4f }; close() }
        if (done > .5f) drawPath(body, Brush.verticalGradient(listOf(Color(0xFF5A3D22), Color(0xFF33210F)), -20f, 0f), alpha = ((done - .5f) * 2).coerceIn(0f, 1f))
        for (i in 0 until (FRONT.size * done).toInt()) twig(FRONT[i])
    }

    fun DrawScope.egg(k: BirdKind, x: Float, i: Int) {
        val shell = when (k.id) { "robin" -> Color(0xFF9FC9CF); "raven" -> Color(0xFF9DB6A4); "parakeet", "kingfisher" -> Color(0xFFF6F3EC); else -> lerp(Color(k.belly), Color(0xFFF3EDE0), .7f) }
        val o = Offset(x - 5f, -28f); val z = Size(10f, 13f)
        drawOval(Brush.radialGradient(0f to lerp(shell, Color.White, .6f), .5f to shell, 1f to lerp(shell, Color.Black, .35f), center = Offset(x - 1.5f, -24.5f), radius = 9f), o, z)
        if (k.id != "parakeet" && k.id != "kingfisher") { val r = Random(i * 13 + 5); repeat(9) { drawCircle(Color(0x66503A28), .4f + r.nextFloat() * .5f, Offset(x + (r.nextFloat() - .5f) * 7f, -21.5f + (r.nextFloat() - .5f) * 9f)) } }
    }

    /** A chick in the nest: bare and blind at first, then downy; from the middle of its growth it looks like a small bird of its kind. */
    fun DrawScope.chick(k: BirdKind, c: Chick, x: Float, open: Float, i: Int) {
        val g = c.grown
        val o = open * (.35f + .65f * c.hunger)
        if (g > .55f) {
            val z = .34f + (g - .55f) * .5f
            translate(x - 56f * z, -10f - 78f * z - o * 2f) { with(DeskBird) { bird(k, DeskBird.Pose(head = -26f * o, beak = o, blink = false), z, i % 2 == 0) } }
            return
        }
        val down = lerp(Color(0xFFE2A79A), lerp(Color(k.body), Color(0xFFB9AFA5), .45f), (g * 2.2f).coerceIn(0f, 1f))
        val r = 4.6f + g * 6f; val hy = -23f - g * 5f - o * (5f + g * 6f)
        // the neck stretches up when it begs
        drawLine(lerp(down, Color.Black, .15f), Offset(x, -14f), Offset(x, hy), r * .95f, StrokeCap.Round)
        drawCircle(Brush.radialGradient(listOf(lerp(down, Color.White, .35f), lerp(down, Color.Black, .25f)), Offset(x - r * .3f, hy - r * .4f), r * 1.7f), r, Offset(x, hy))
        for (n in 0 until (3 + g * 12).toInt()) { val a = -PI.toFloat() * (.15f + .7f * n / (2 + g * 12)); val dx = kotlin.math.cos(a); val dy = sin(a); drawLine(down.copy(alpha = .8f), Offset(x + dx * r * .9f, hy + dy * r * .9f), Offset(x + dx * r * 1.35f, hy + dy * r * 1.4f), .6f, StrokeCap.Round) }
        val w = r * .8f
        if (o > .12f) {
            // the wide open beak: yellow edges, an orange throat
            val h = r * (.5f + o * 1.1f)
            drawPath(Path().apply { moveTo(x - w, hy); quadraticBezierTo(x, hy - h * 1.6f, x + w, hy); quadraticBezierTo(x, hy + h * .7f, x - w, hy); close() }, Color(0xFFF6CF4E))
            drawPath(Path().apply { moveTo(x - w * .7f, hy - .3f); quadraticBezierTo(x, hy - h * 1.2f, x + w * .7f, hy - .3f); quadraticBezierTo(x, hy + h * .35f, x - w * .7f, hy - .3f); close() }, Color(0xFFE4502E))
        } else drawPath(Path().apply { moveTo(x - w * .55f, hy + r * .15f); lineTo(x, hy + r * .55f); lineTo(x + w * .55f, hy + r * .15f); quadraticBezierTo(x, hy - r * .1f, x - w * .55f, hy + r * .15f); close() }, Color(0xFFF0BE45))
        for (s in listOf(-1f, 1f)) {
            val e = Offset(x + s * r * .5f, hy - r * .3f)
            // the eyes open after a while
            if (g < .22f) drawLine(Color(0x99402A2A), e + Offset(-1.2f, 0f), e + Offset(1.2f, 0f), .7f, StrokeCap.Round)
            else { drawCircle(Color(0xFF0E0B0A), .9f + g, e); drawCircle(Color.White, .35f, e + Offset(.4f, -.4f)) }
        }
    }
}

/** The nest on the desktop: its eggs or chicks, and the bird's mate that keeps them warm. It moves only for a moment now and then. */
@Composable
internal fun BirdNestView(kind: BirdKind, unit: Float, foot: Offset, lite: Boolean, bounds: Size, onMove: (Offset) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val dens = LocalDensity.current
    val scope = rememberCoroutineScope()
    var matePose by remember { mutableStateOf(DeskBird.Pose()) }
    var worm by remember { mutableFloatStateOf(-1f) }
    val at by rememberUpdatedState(foot); val moved by rememberUpdatedState(onMove)
    suspend fun anim(ms: Float, step: (Float) -> Unit) {
        val t0 = withFrameNanos { it }; var last = 0L
        while (true) { val now = withFrameNanos { it }; if (now - last < if (lite) 60_000_000L else 30_000_000L) continue; last = now; val f = ((now - t0) / 1_000_000f / ms).coerceIn(0f, 1f); step(f); if (f >= 1f) break }
    }
    suspend fun begNow(ms: Float) { anim(ms) { f -> BirdLife.beg = sin(f * PI.toFloat()) * (.75f + .25f * sin(f * ms / 45f)) }; BirdLife.beg = 0f }
    LaunchedVisible(kind.id) {
        BirdLife.beg = 0f
        BirdLife.update(ctx)
        var n = 0
        while (true) {
            delay(2500L + Random.nextLong(4500))
            // the clock moves the family on; written down now and then, not at every look
            if (++n % 8 == 0) BirdLife.update(ctx)
            val s = BirdLife.get(ctx)
            if (s.phase == NestState.Phase.FEED && BirdLife.beg == 0f) {
                if (Random.nextFloat() < .25f + s.hungry()) { if (s.hungry() > .5f && Random.nextInt(4) == 0) scope.launch { BirdLife.peep() }; begNow(500f + Random.nextInt(900)) }
            } else if (s.phase == NestState.Phase.LAY || s.phase == NestState.Phase.BROOD) {
                when (Random.nextInt(4)) {
                    0 -> { matePose = DeskBird.Pose(blink = true); delay(140); matePose = DeskBird.Pose() }
                    // turns the eggs under it
                    1 -> { anim(700f) { f -> matePose = DeskBird.Pose(head = 48f * sin(f * PI.toFloat()), lean = 12f * sin(f * PI.toFloat())) }; matePose = DeskBird.Pose() }
                    2 -> { anim(260f) { f -> matePose = DeskBird.Pose(head = -14f * f) }; delay(700); anim(260f) { f -> matePose = DeskBird.Pose(head = -14f * (1 - f)) } }
                }
            }
        }
    }
    val wide = 124f * unit; val high = 112f * unit
    androidx.compose.foundation.layout.Box(Modifier.offset { IntOffset((foot.x - wide / 2).toInt(), (foot.y - high + 4 * unit).toInt()) }.size(with(dens) { wide.toDp() }, with(dens) { high.toDp() })) {
        Canvas(Modifier.matchParentSize()) {
            BirdLife.tick
            val s = BirdLife.get(ctx)
            val done = (s.twigs / NestState.TWIGS).coerceIn(0f, 1f)
            withFoot(unit, wide, high) {
                with(BirdLife) {
                    drawOval(Color(0x40000000), Offset(-34f, -2f), Size(68f, 4.5f))
                    nestBack(done)
                    val n = if (s.phase == NestState.Phase.BROOD) s.goal else s.eggs.toInt()
                    for (i in 0 until n) egg(kind, (i - (n - 1) / 2f) * 9.5f, i)
                    val m = s.chicks.size
                    s.chicks.forEachIndexed { i, c -> chick(kind, c, (i - (m - 1) / 2f) * (if (m > 3) 13f else 16f), beg, i) }
                    // the mate, or the bird itself on its turn (it faces the other way), sits deep in the nest while there are eggs
                    if (n > 0) translate(-56f * .86f, -14f - 78f * .86f) { with(DeskBird) { bird(kind, matePose, .86f, sitting) } }
                    nestFront(done)
                    if (worm in 0f..1f) wormAt(Offset(0f, -100f + 72f * worm))
                }
            }
        }
        // the nest itself takes the finger, not the free space above it: a tap gives the chicks a worm, a pull carries it somewhere else, a long press opens the settings
        Box(Modifier.offset { IntOffset((wide / 2 - 42 * unit).toInt(), (high - 42 * unit).toInt()) }.size(with(dens) { (84 * unit).toDp() }, with(dens) { (42 * unit).toDp() })
            .pointerInput(bounds, unit) {
                detectDragGestures(onDragEnd = { LauncherPrefs.save(ctx) }) { ch, d ->
                    ch.consume()
                    moved(Offset((at.x + d.x).coerceIn(wide * .36f, (bounds.width - wide * .36f).coerceAtLeast(wide * .36f)), (at.y + d.y).coerceIn(high * .6f, bounds.height)))
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { DesktopWindows.open("linux:settings:bird", tr("Desktop bird", "Masaüstü kuşu")) }, onTap = {
                    val s = BirdLife.get(ctx)
                    scope.launch {
                        if (s.phase == NestState.Phase.FEED && worm < 0f) {
                            scope.launch { BirdLife.peep() }
                            anim(520f) { f -> worm = f * f; BirdLife.beg = f }
                            worm = -1f; BirdLife.update(ctx) { it.feed() }
                            begNow(700f)
                        } else if (s.phase == NestState.Phase.LAY || s.phase == NestState.Phase.BROOD) {
                            if (DeskBird.sound()) launch { DeskBird.sing(DeskBird.voice(), true) }
                            anim(420f) { f -> matePose = DeskBird.Pose(head = -12f * sin(f * PI.toFloat()), beak = abs(sin(f * 12f)), tail = 8f * sin(f * 20f)) }
                            matePose = DeskBird.Pose()
                        }
                    }
                })
            })
    }
}

private inline fun DrawScope.withFoot(unit: Float, wide: Float, high: Float, crossinline draw: DrawScope.() -> Unit) =
    translate(wide / 2, high - 4 * unit) { scale(unit, unit, Offset.Zero) { draw() } }

internal fun DrawScope.wormAt(o: Offset) {
    val p = Path().apply { moveTo(o.x - 6, o.y); quadraticBezierTo(o.x - 3, o.y - 5, o.x, o.y); quadraticBezierTo(o.x + 3, o.y + 5, o.x + 6, o.y) }
    drawPath(p, Color(0xFF8E4A44), style = Stroke(2.8f, cap = StrokeCap.Round)); drawPath(p, Color(0xFFDB8F82), style = Stroke(1.6f, cap = StrokeCap.Round))
}

/** The young birds that left the nest: smaller, they hop about the taskbar, peck, try their wings for a moment and beg. */
@Composable
internal fun BirdYoung(kind: BirdKind, unit: Float, x0: Float, x1: Float, y: Float, bounds: Size, lite: Boolean, speed: Float) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val dens = LocalDensity.current
    BirdLife.tick
    val n = BirdLife.get(ctx).young
    if (n == 0 || x1 - x0 < unit * 80) return
    val u = unit * .7f
    repeat(n) { i ->
        key(i) {
            var x by remember { mutableFloatStateOf(x0 + (x1 - x0) * (.2f + .6f * Random.nextFloat())) }
            var up by remember { mutableFloatStateOf(0f) }
            var right by remember { mutableStateOf(i % 2 == 0) }
            var pose by remember { mutableStateOf(DeskBird.Pose()) }
            LaunchedVisible(listOf(x0, x1, y, kind.id)) {
                x = x.coerceIn(x0, x1); up = 0f; pose = DeskBird.Pose()
                suspend fun play(ms: Float, step: (Float) -> Unit) {
                    val t0 = withFrameNanos { it }; var last = 0L
                    while (true) { val now = withFrameNanos { it }; if (lite && now - last < 30_000_000L) continue; last = now; val f = ((now - t0) / 1_000_000f / (ms / speed)).coerceIn(0f, 1f); step(f); if (f >= 1f) break }
                }
                delay(400L * i)
                while (true) {
                    when (Random.nextInt(6)) {
                        0, 1 -> {
                            right = if (x < x0 + u * 60) true else if (x > x1 - u * 60) false else Random.nextBoolean()
                            repeat(1 + Random.nextInt(4)) { val from = x; val to = (x + (if (right) 1 else -1) * u * 24).coerceIn(x0, x1); play(210f) { f -> x = from + (to - from) * f; up = sin(f * PI.toFloat()) * u * 12; pose = DeskBird.Pose(lean = 5f * sin(f * 6f)) }; up = 0f }
                        }
                        2 -> repeat(2) { play(300f) { f -> val a = sin(f * PI.toFloat()); pose = DeskBird.Pose(lean = 40f * a, head = 34f * a, beak = .3f) } }
                        // it tries its wings: a few beats and down again, a little further on
                        3 -> { val from = x; val to = (x + (if (right) 1 else -1) * u * 70).coerceIn(x0, x1); play(1100f) { f -> x = from + (to - from) * f; up = sin(f * PI.toFloat()) * u * 46; pose = DeskBird.Pose(fly = true, flap = sin(f * 58f), lean = -10f) }; up = 0f }
                        4 -> { if (Random.nextInt(3) == 0) BirdLife.peep(); play(700f) { f -> pose = DeskBird.Pose(head = -20f, beak = abs(sin(f * 18f)), tail = 6f * sin(f * 30f)) } }
                        else -> { play(170f) { f -> pose = DeskBird.Pose(head = 12f * f) }; delay(500); right = !right }
                    }
                    pose = DeskBird.Pose()
                    delay(((900L + Random.nextLong(3200)) / speed).toLong())
                }
            }
            Box(Modifier.offset { IntOffset((x - 56 * u).toInt(), (y - up - 92 * u).toInt()) }.size(with(dens) { (112 * u).toDp() }, with(dens) { (100 * u).toDp() })) {
                Canvas(Modifier.matchParentSize()) { with(DeskBird) { bird(kind, pose, u, right) } }
            }
        }
    }
}
