package com.umutk.pulse.watch.apps

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.tick
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ---- Game hub: five small games made for a round screen and the crown --------------------------------------------------------------------------
//
// Every game lives in a circle of radius 1 (x to the right, y down), so it is the same on every watch size. The crown turns, the finger turns or taps,
// the marble game reads the tilt of the wrist.

private const val TAU = (2 * PI).toFloat()
private fun wrap(a: Float): Float { var x = a % TAU; if (x < 0) x += TAU; return x }
/** The shortest signed turn from [b] to [a], in -π..π. */
private fun diff(a: Float, b: Float): Float { var d = (a - b) % TAU; if (d > PI) d -= TAU; if (d < -PI) d += TAU; return d }
private fun deg(a: Float) = a * 180f / PI.toFloat()

private val PALETTE = listOf(Color(0xFF4FC3F7), Color(0xFFFF6E91), Color(0xFFFFD54F), Color(0xFF5BD68A), Color(0xFFB388FF))

/** One game: its state moves on in [step]; the shell gives it the crown, the finger and the tilt. */
private abstract class Game {
    var score = 0
    var over = false
    abstract fun step(dt: Float)
    abstract fun DrawScope.paint(c: Offset, r: Float)
    open fun turn(d: Float) {}
    open fun press(x: Float, y: Float) {}
    open fun drag(x: Float, y: Float) {}
    open fun release() {}
    open fun tilt(x: Float, y: Float) {}
    /** A line under the score (lives, moves, time). */
    open fun info(): String = ""

    // ---- the light of every game: a lit backdrop in the game's colours, sparks on every hit, trails behind the balls ----
    open val theme: List<Color> = listOf(Color(0xFF16224A), Color(0xFF070A18))
    class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)
    val sparks = ArrayList<Spark>()
    fun burst(x: Float, y: Float, color: Color, n: Int = 16, speed: Float = .9f) {
        repeat(n) { val a = Random.nextFloat() * TAU; val v = speed * (.3f + Random.nextFloat()); sparks.add(Spark(x, y, cos(a) * v, sin(a) * v, .5f + Random.nextFloat() * .4f, color)) }
        if (sparks.size > 220) sparks.subList(0, sparks.size - 220).clear()
    }
    var shake = 0f
    fun stepFx(dt: Float) {
        shake = (shake - dt * 3f).coerceAtLeast(0f)
        val it = sparks.iterator()
        while (it.hasNext()) { val s = it.next(); s.life -= dt; if (s.life <= 0f) { it.remove(); continue }; s.x += s.vx * dt; s.y += s.vy * dt; s.vx *= .96f; s.vy *= .96f }
    }
    fun DrawScope.backdrop(c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(theme + Color.Black, c, r), r, c)
        val rnd = Random(11)
        repeat(40) { drawCircle(Color.White.copy(alpha = .08f + rnd.nextFloat() * .25f), r * .006f * (1 + rnd.nextFloat()), Offset(c.x + (rnd.nextFloat() * 2 - 1) * r, c.y + (rnd.nextFloat() * 2 - 1) * r)) }
    }
    fun DrawScope.fx(c: Offset, r: Float) {
        for (s in sparks) {
            val a = (s.life / .9f).coerceIn(0f, 1f)
            val p = at(c, r, s.x, s.y)
            drawCircle(s.color.copy(alpha = a * .35f), r * .035f * a + 1f, p)
            drawCircle(s.color.copy(alpha = a), r * .012f + 1f, p)
        }
    }
    /** A ball with a halo and a fading trail of its last places. */
    fun DrawScope.litBall(c: Offset, r: Float, trail: ArrayDeque<Offset>, x: Float, y: Float, br: Float, col: Color) {
        trail.forEachIndexed { i, t -> val k = (i + 1f) / (trail.size + 1); drawCircle(col.copy(alpha = k * .35f), r * br * (.4f + .6f * k), at(c, r, t.x, t.y)) }
        val p = at(c, r, x, y)
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .55f), Color.Transparent), p, r * br * 3f), r * br * 3f, p)
        drawCircle(Brush.radialGradient(listOf(Color.White, col), p - Offset(r * br * .3f, r * br * .3f), r * br * 1.3f), r * br, p)
    }
}

private fun ArrayDeque<Offset>.push(x: Float, y: Float, n: Int = 8) { addLast(Offset(x, y)); while (size > n) removeFirst() }

class GameInfo(val id: String, val name: String, val icon: String, val about: String)

private val GAMES = listOf(
    GameInfo("halo", "Halo", "⭕", "Turn the ring to catch each colour"),
    GameInfo("twist", "Twist", "🌀", "Line up three of a colour"),
    GameInfo("breaker", "Ring Breaker", "🧱", "Break the core from the edge"),
    GameInfo("marble", "Marble", "🔮", "Tilt to the centre"),
    GameInfo("pinball", "Pinball", "🎯", "Two flippers, three balls"),
)

private fun make(id: String): Game = when (id) {
    "halo" -> Halo()
    "twist" -> Twist()
    "breaker" -> Breaker()
    "marble" -> Marble()
    else -> Pinball()
}

/** The list of the games with the best score of each. */
@Composable
fun GameHubScreen() {
    var open by remember { mutableStateOf<String?>(null) }
    val o = open
    if (o != null) { GameShell(GAMES.first { it.id == o }) { open = null }; return }
    Page {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("Games") }
            items(GAMES) { g ->
                val best = Prefs.int("best_${g.id}")
                Chip(g.name, g.icon, if (best > 0) "★ $best" else g.about) { open = g.id }
            }
        }
    }
}

/** Runs one game: ready, playing, over; the best score is kept. */
@Composable
private fun GameShell(info: GameInfo, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var g by remember { mutableStateOf(make(info.id)) }
    var state by remember { mutableIntStateOf(0) } // 0 ready, 1 playing, 2 over
    var best by remember { mutableIntStateOf(Prefs.int("best_${info.id}")) }
    var frame by remember { mutableLongStateOf(0L) }
    val fr = remember { FocusRequester() }
    androidx.activity.compose.BackHandler { onClose() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    LaunchedEffect(state, g) {
        if (state != 1) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { n ->
                val dt = if (last == 0L) 1f / 60 else ((n - last) / 1e9f).coerceAtMost(1f / 20)
                last = n
                g.step(dt); g.stepFx(dt)
                frame = n
            }
            if (g.over) {
                if (g.score > best) { best = g.score; Prefs.putInt("best_${info.id}", g.score) }
                tick(ctx, strong = true)
                state = 2
                break
            }
        }
    }
    // the tilt of the wrist (the marble); the accelerometer's x is the other way round to the screen's
    DisposableEffect(g) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val acc = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { g.tilt(-e.values[0] / 9.81f, e.values[1] / 9.81f) }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (info.id == "marble" && acc != null) sm.registerListener(l, acc, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(l) }
    }
    fun start() { if (state == 2) g = make(info.id); state = 1 }
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .onRotaryScrollEvent { e -> if (state == 1) g.turn(e.verticalScrollPixels) ; true }
            .focusRequester(fr).focusable()
            .pointerInput(state, g) {
                awaitEachGesture {
                    val d = awaitFirstDown()
                    val hw = size.width / 2f; val hh = size.height / 2f; val rr = minOf(hw, hh)
                    fun nx(o: Offset) = (o.x - hw) / rr
                    fun ny(o: Offset) = (o.y - hh) / rr
                    if (state != 1) { start(); return@awaitEachGesture }
                    g.press(nx(d.position), ny(d.position))
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == d.id } ?: break
                        if (!c.pressed) break
                        g.drag(nx(c.position), ny(c.position)); c.consume()
                    }
                    g.release()
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (frame < 0L) return@Canvas
            val r = size.minDimension / 2f
            val shake = if (g.shake > 0f) Offset((Random.nextFloat() - .5f) * g.shake * 10f, (Random.nextFloat() - .5f) * g.shake * 10f) else Offset.Zero
            with(g) { backdrop(center, r); paint(center + shake, r); fx(center + shake, r) }
        }
        when (state) {
            1 -> Column(Modifier.align(Alignment.TopCenter).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                T("${g.score}", size = 16.sp, weight = FontWeight.Bold)
                val i = g.info(); if (i.isNotEmpty()) T(i, color = W.sub, size = 10.sp)
            }
            else -> Column(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .62f)), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                T(info.icon, size = 26.sp)
                T(info.name, size = 18.sp, weight = FontWeight.Bold)
                if (state == 2) T("${g.score}", color = W.accent, size = 30.sp, weight = FontWeight.Bold)
                T("★ $best", color = W.sub, size = 12.sp)
                T(if (state == 2) "↻" else "▶", color = W.accent, size = 26.sp, align = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** A point of the unit circle on the canvas. */
private fun at(c: Offset, r: Float, x: Float, y: Float) = Offset(c.x + x * r, c.y + y * r)

private fun DrawScope.arc(c: Offset, r: Float, radius: Float, from: Float, sweep: Float, color: Color, width: Float, cap: StrokeCap = StrokeCap.Butt) {
    val rr = radius * r
    drawArc(color, deg(from), deg(sweep), false, topLeft = Offset(c.x - rr, c.y - rr), size = Size(rr * 2, rr * 2), style = Stroke(width * r, cap = cap))
}

/** The finger going round the centre turns by the angle it went. */
private class Spin { var last: Float? = null
    fun press(x: Float, y: Float) { last = atan2(y, x) }
    fun drag(x: Float, y: Float): Float { val a = atan2(y, x); val l = last ?: a; last = a; return diff(a, l) }
}

// ---- 1. Halo: orbs fly out of the centre; the ring has four colours, turn it so each orb meets its own colour --------------------------------

private class Halo : Game() {
    class Orb(val a: Float, val col: Int) { var d = 0.08f }
    var ring = 0f
    val orbs = ArrayList<Orb>()
    var wait = 0.6f
    var speed = 0.42f
    var flash = 0f
    val spin = Spin()
    override val theme = listOf(Color(0xFF1A2050), Color(0xFF06081A))
    override fun turn(d: Float) { ring += d * 0.006f }
    override fun press(x: Float, y: Float) = spin.press(x, y)
    override fun drag(x: Float, y: Float) { ring += spin.drag(x, y) }
    fun colourAt(a: Float) = ((wrap(a - ring) / (TAU / 4)).toInt()) % 4
    override fun step(dt: Float) {
        flash = (flash - dt * 3f).coerceAtLeast(0f)
        wait -= dt
        if (wait <= 0f) {
            orbs.add(Orb(Random.nextFloat() * TAU, Random.nextInt(4)))
            wait = (1.5f - score * 0.025f).coerceAtLeast(0.55f)
            speed = (0.42f + score * 0.008f).coerceAtMost(0.95f)
        }
        val it = orbs.iterator()
        while (it.hasNext()) {
            val o = it.next(); o.d += speed * dt
            if (o.d >= 0.78f) {
                it.remove()
                if (colourAt(o.a) == o.col) { score++; flash = 1f; burst(cos(o.a) * .8f, sin(o.a) * .8f, PALETTE[o.col]) } else { over = true; shake = 1f; burst(cos(o.a) * .8f, sin(o.a) * .8f, Color.White, 30, 1.4f) }
            }
        }
    }
    override fun DrawScope.paint(c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(W.accent.copy(alpha = .18f + flash * .2f), Color.Transparent), c, r * .5f), r * .5f, c)
        for (k in 0 until 4) arc(c, r, .86f, ring + k * TAU / 4 + .03f, TAU / 4 - .06f, PALETTE[k], .11f)
        for (o in orbs) {
            val p = at(c, r, cos(o.a) * o.d, sin(o.a) * o.d)
            drawCircle(PALETTE[o.col].copy(alpha = .25f), r * .1f, p)
            drawCircle(PALETTE[o.col], r * .055f, p)
        }
    }
}

// ---- 2. Twist: three rings of eight; turn a ring and three of a colour on one spoke clear --------------------------------------------------------

private class Twist : Game() {
    val n = 8
    val radii = floatArrayOf(.3f, .52f, .74f)
    val cells = Array(3) { IntArray(n) { Random.nextInt(4) } }
    var sel = 2
    var anim = FloatArray(3)
    var moves = 30
    var acc = 0f
    val glow = FloatArray(n)
    var lastA: Float? = null
    var dragRing = -1
    override val theme = listOf(Color(0xFF3A1240), Color(0xFF0E0414))
    init { while (clear(false) > 0) Unit; score = 0 }
    override fun info() = "↻ $moves"
    fun rotate(k: Int, dir: Int) {
        val a = cells[k]
        if (dir > 0) { val l = a[n - 1]; for (i in n - 1 downTo 1) a[i] = a[i - 1]; a[0] = l } else { val f = a[0]; for (i in 0 until n - 1) a[i] = a[i + 1]; a[n - 1] = f }
        anim[k] -= dir * TAU / n
        moves--
        val got = clear(true)
        if (got > 0) moves += 2 * got
        if (moves <= 0) over = true
    }
    /** Clears every spoke whose three cells match; new colours fall in. */
    fun clear(count: Boolean): Int {
        var hits = 0
        for (i in 0 until n) if (cells[0][i] == cells[1][i] && cells[1][i] == cells[2][i]) {
            hits++; if (count) { glow[i] = 1f; val a = i * TAU / n - PI.toFloat() / 2; for (k in 0 until 3) burst(cos(a) * radii[k], sin(a) * radii[k], PALETTE[cells[k][i]], 10) }
            for (k in 0 until 3) cells[k][i] = Random.nextInt(4)
        }
        if (count && hits > 0) score += 10 * hits * hits
        return hits
    }
    override fun turn(d: Float) { acc += d; while (acc > 60f) { acc -= 60f; rotate(sel, 1) }; while (acc < -60f) { acc += 60f; rotate(sel, -1) } }
    override fun press(x: Float, y: Float) {
        val d = hypot(x, y)
        dragRing = radii.indices.minByOrNull { abs(radii[it] - d) }!!.takeIf { abs(radii[it] - d) < .14f } ?: -1
        if (dragRing >= 0) sel = dragRing
        lastA = atan2(y, x)
    }
    override fun drag(x: Float, y: Float) {
        if (dragRing < 0) return
        val a = atan2(y, x); val l = lastA ?: a
        val step = TAU / n
        val dd = diff(a, l)
        if (abs(dd) >= step * .8f) { rotate(dragRing, if (dd > 0) 1 else -1); lastA = a }
    }
    override fun release() { lastA = null; dragRing = -1 }
    override fun step(dt: Float) {
        for (k in 0 until 3) anim[k] *= (1f - (dt * 14f).coerceAtMost(1f))
        for (i in 0 until n) glow[i] = (glow[i] - dt * 2f).coerceAtLeast(0f)
    }
    override fun DrawScope.paint(c: Offset, r: Float) {
        val step = TAU / n
        for (i in 0 until n) if (glow[i] > 0f) {
            val a = i * step - PI.toFloat() / 2
            drawLine(Color.White.copy(alpha = glow[i] * .6f), at(c, r, cos(a) * .2f, sin(a) * .2f), at(c, r, cos(a) * .84f, sin(a) * .84f), r * .14f, StrokeCap.Round)
        }
        for (k in 0 until 3) {
            if (k == sel) arc(c, r, radii[k], 0f, TAU, Color.White.copy(alpha = .14f), .2f)
            for (i in 0 until n) {
                val a = i * step - PI.toFloat() / 2 + anim[k]
                arc(c, r, radii[k], a - step / 2 + .05f, step - .1f, PALETTE[cells[k][i]], .15f, StrokeCap.Round)
            }
        }
        drawCircle(W.card, r * .14f, c)
    }
}

// ---- 3. Ring Breaker: a core of bricks in the middle, the paddle goes round the edge -------------------------------------------------------------

private class Breaker : Game() {
    class Brick(val r0: Float, val r1: Float, val a0: Float, val a1: Float, val col: Color) { var alive = true }
    var pad = PI.toFloat() / 2
    val padW = .62f
    var x = 0f; var y = .6f; var vx = 0f; var vy = .8f
    var speed = .85f
    var lives = 3
    var level = 1
    val bricks = ArrayList<Brick>()
    val spin = Spin()
    val br = .035f
    val trail = ArrayDeque<Offset>()
    override val theme = listOf(Color(0xFF2A1450), Color(0xFF0B0620))
    init { build() }
    override fun info() = "♥".repeat(lives)
    fun build() {
        bricks.clear()
        val rings = listOf(Triple(.12f, .2f, 6), Triple(.22f, .3f, 10), Triple(.32f, .4f, 14), Triple(.42f, .5f, 18))
        rings.forEachIndexed { j, (a, b, n) ->
            val s = TAU / n
            for (i in 0 until n) if (level > 1 || j > 0 || i % 2 == 0) bricks.add(Brick(a, b, i * s + .02f, (i + 1) * s - .02f, PALETTE[(j + level) % PALETTE.size]))
        }
        serve()
    }
    fun serve() { x = cos(pad) * .62f; y = sin(pad) * .62f; vx = cos(pad) * speed; vy = sin(pad) * speed }
    override fun turn(d: Float) { pad += d * 0.006f }
    override fun press(x: Float, y: Float) = spin.press(x, y)
    override fun drag(x: Float, y: Float) { pad += spin.drag(x, y) }
    override fun step(dt: Float) {
        repeat(3) { sub(dt / 3) }
    }
    private fun sub(dt: Float) {
        x += vx * dt; y += vy * dt; trail.push(x, y)
        val d = hypot(x, y)
        val nx = x / d.coerceAtLeast(1e-4f); val ny = y / d.coerceAtLeast(1e-4f)
        val outward = vx * nx + vy * ny
        // the paddle
        if (d >= .88f - br && outward > 0f) {
            val a = atan2(y, x); val off = diff(a, pad)
            if (abs(off) <= padW / 2 + .06f) {
                val dir = atan2(-ny, -nx) + (off / (padW / 2)) * -.6f
                vx = cos(dir) * speed; vy = sin(dir) * speed
                return
            }
        }
        if (d > 1.02f) {
            lives--; shake = 1f
            if (lives <= 0) { over = true; return }
            serve(); return
        }
        // the bricks
        val a = wrap(atan2(y, x))
        for (b in bricks) {
            if (!b.alive) continue
            if (d + br < b.r0 || d - br > b.r1) continue
            val m = br / d.coerceAtLeast(.05f)
            if (a < b.a0 - m || a > b.a1 + m) continue
            b.alive = false; score++; burst(x, y, b.col, 12, .7f)
            // the radial part of the speed turns back (a side hit turns the tangential part)
            if (a in b.a0..b.a1) { val vn = vx * nx + vy * ny; vx -= 2 * vn * nx; vy -= 2 * vn * ny }
            else { val tx = -ny; val ty = nx; val vt = vx * tx + vy * ty; vx -= 2 * vt * tx; vy -= 2 * vt * ty }
            break
        }
        if (bricks.none { it.alive }) { level++; score += 10; speed = (speed + .1f).coerceAtMost(1.5f); build() }
    }
    override fun DrawScope.paint(c: Offset, r: Float) {
        drawCircle(Color.White.copy(alpha = .06f), r * .88f, c, style = Stroke(1.dp.toPx()))
        for (b in bricks) if (b.alive) arc(c, r, (b.r0 + b.r1) / 2, b.a0, b.a1 - b.a0, b.col, b.r1 - b.r0 - .015f)
        arc(c, r, .92f, pad - padW / 2, padW, W.accent, .05f, StrokeCap.Round)
        litBall(c, r, trail, x, y, br, Color(0xFF80D8FF))
    }
}

// ---- 4. Marble: rings of walls with gaps, the marble rolls with the tilt of the wrist to the centre ----------------------------------------------

private class Marble : Game() {
    class Wall(val r: Float, val gaps: List<Pair<Float, Float>>)
    class Spoke(val a: Float, val r0: Float, val r1: Float)
    var walls = listOf<Wall>()
    var spokes = listOf<Spoke>()
    var holes = listOf<Offset>()
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
    var ax = 0f; var ay = 0f
    var time = 45f
    var touch: Offset? = null
    val br = .045f
    var sunk = 0f
    override val theme = listOf(Color(0xFF0E3A3A), Color(0xFF031414))
    init { level() }
    override fun info() = "⏱ ${time.toInt()}"
    fun level() {
        val rs = floatArrayOf(.68f, .5f, .32f)
        walls = rs.map { rr ->
            val g = Random.nextFloat() * TAU
            val w = .5f / rr * .2f + .3f
            if (Random.nextBoolean() && score > 1) Wall(rr, listOf(g to g + w, wrap(g + PI.toFloat()) to wrap(g + PI.toFloat()) + w)) else Wall(rr, listOf(g to g + w))
        }
        // spokes between rings, away from the gaps
        val sp = ArrayList<Spoke>()
        val bounds = floatArrayOf(.86f, .68f, .5f, .32f)
        // one spoke per lane (one never closes a lane), kept clear of the gaps on both sides
        for (k in 0 until 3) {
            val near = walls.filterIndexed { i, _ -> i == k || i == k - 1 }.flatMap { w -> w.gaps.flatMap { listOf(it.first, it.second) } }
            var a = Random.nextFloat() * TAU
            repeat(20) { if (near.any { abs(diff(a, it)) < .5f }) a = Random.nextFloat() * TAU }
            sp.add(Spoke(a, bounds[k + 1], bounds[k]))
        }
        spokes = sp
        holes = List((score / 2).coerceAtMost(3)) {
            val rr = listOf(.59f, .41f).random(); val a = Random.nextFloat() * TAU
            Offset(cos(a) * rr, sin(a) * rr)
        }
        val a = Random.nextFloat() * TAU
        x = cos(a) * .77f; y = sin(a) * .77f; vx = 0f; vy = 0f
    }
    override fun tilt(x: Float, y: Float) { ax = x; ay = y }
    override fun press(x: Float, y: Float) { touch = Offset(x, y) }
    override fun drag(x: Float, y: Float) { touch = Offset(x, y) }
    override fun release() { touch = null }
    fun inGap(w: Wall, a: Float, pad: Float): Boolean = w.gaps.any { (g0, g1) -> val d = wrap(a - g0); d >= pad && d <= (g1 - g0) - pad }
    override fun step(dt: Float) {
        time -= dt
        if (time <= 0f) { over = true; return }
        if (sunk > 0f) { sunk -= dt; if (sunk <= 0f) { val a = Random.nextFloat() * TAU; x = cos(a) * .77f; y = sin(a) * .77f; vx = 0f; vy = 0f }; return }
        var gx = ax; var gy = ay
        touch?.let { t -> gx = (t.x - x) * 2f; gy = (t.y - y) * 2f }
        repeat(3) { sub(dt / 3, gx, gy) }
    }
    private fun sub(dt: Float, gx: Float, gy: Float) {
        vx = (vx + gx * 2.2f * dt) * .995f; vy = (vy + gy * 2.2f * dt) * .995f
        x += vx * dt; y += vy * dt
        val d = hypot(x, y).coerceAtLeast(1e-4f)
        val nx = x / d; val ny = y / d
        if (d < .12f) { score++; time += 15f; burst(0f, 0f, W.accent, 40, 1.2f); level(); return }
        holes.forEach { h -> if (hypot(x - h.x, y - h.y) < .05f) { sunk = .8f; time -= 3f; return } }
        // the outer rim
        if (d > .86f - br) { x = nx * (.86f - br); y = ny * (.86f - br); bounce(nx, ny) }
        val a = wrap(atan2(y, x))
        for (w in walls) {
            if (abs(d - w.r) < br + .012f && !inGap(w, a, 0f)) {
                val s = if (d < w.r) -1f else 1f
                val nd = w.r + s * (br + .012f)
                x = nx * nd; y = ny * nd
                bounce(nx * s, ny * s)
            }
            // the ends of the gaps are posts
            for ((g0, g1) in w.gaps) for (ga in floatArrayOf(g0, g1)) post(cos(ga) * w.r, sin(ga) * w.r)
        }
        for (s in spokes) {
            val px = cos(s.a); val py = sin(s.a)
            val t = (x * px + y * py).coerceIn(s.r0, s.r1)
            post(px * t, py * t)
        }
    }
    /** Pushes the marble off a point it overlaps and turns its speed. */
    private fun post(px: Float, py: Float) {
        val dx = x - px; val dy = y - py; val dd = hypot(dx, dy)
        if (dd < br + .012f && dd > 1e-5f) {
            val nx = dx / dd; val ny = dy / dd
            x = px + nx * (br + .012f); y = py + ny * (br + .012f)
            bounce(nx, ny)
        }
    }
    private fun bounce(nx: Float, ny: Float) { val vn = vx * nx + vy * ny; if (vn < 0) { vx -= 1.5f * vn * nx; vy -= 1.5f * vn * ny } }
    override fun DrawScope.paint(c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(W.accent.copy(alpha = .5f), Color.Transparent), c, r * .16f), r * .16f, c)
        drawCircle(W.accent, r * .1f, c, style = Stroke(2.dp.toPx()))
        drawCircle(Color(0xFF3A4552), r * .86f, c, style = Stroke(r * .024f))
        for (w in walls) {
            // the wall, drawn around its gaps
            val g = w.gaps.sortedBy { it.first }
            for (i in g.indices) {
                val from = g[i].second; val to = if (i + 1 < g.size) g[i + 1].first else g[0].first + TAU
                arc(c, r, w.r, from, wrap(to - from).let { if (it == 0f) TAU else it }, Color(0xFF8FA3B8), .024f, StrokeCap.Round)
            }
        }
        for (s in spokes) drawLine(Color(0xFF8FA3B8), at(c, r, cos(s.a) * s.r0, sin(s.a) * s.r0), at(c, r, cos(s.a) * s.r1, sin(s.a) * s.r1), r * .024f, StrokeCap.Round)
        for (h in holes) drawCircle(Color(0xFF111111), r * .055f, at(c, r, h.x, h.y)).also { drawCircle(Color(0xFF2A2A2A), r * .055f, at(c, r, h.x, h.y), style = Stroke(1.5f)) }
        val p = at(c, r, x, y)
        val s = if (sunk > 0f) sunk / .8f else 1f
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFB0BEC5), Color(0xFF546E7A)), p - Offset(r * .015f, r * .015f), r * br * 1.4f * s), r * br * s, p)
    }
}

// ---- 5. Pinball: a round table, three bumpers, two flippers (tap the left or the right half) ---------------------------------------------------

private class Pinball : Game() {
    class Flip(val px: Float, val py: Float, val rest: Float, val up: Float) { var a = rest; var w = 0f; var held = false }
    val left = Flip(-.42f, .6f, .5f, -.45f)
    val right = Flip(.42f, .6f, PI.toFloat() - .5f, PI.toFloat() + .45f)
    val len = .33f
    val br = .045f
    var x = 0f; var y = -.6f; var vx = .3f; var vy = 0f
    var balls = 3
    val bumpers = listOf(Offset(0f, -.38f), Offset(-.34f, -.08f), Offset(.34f, -.08f))
    val lit = FloatArray(3)
    var wait = .6f
    var crownHold = 0f
    val trail = ArrayDeque<Offset>()
    override val theme = listOf(Color(0xFF0D2850), Color(0xFF040A18))
    init { serve() }
    override fun info() = "●".repeat(balls)
    fun serve() { x = (Random.nextFloat() - .5f) * .3f; y = -.72f; vx = (Random.nextFloat() - .5f) * .8f; vy = 0f; wait = .6f }
    override fun press(x: Float, y: Float) { if (x < 0) left.held = true else right.held = true }
    override fun release() { left.held = false; right.held = false }
    override fun turn(d: Float) { crownHold = .18f }
    override fun step(dt: Float) {
        crownHold = (crownHold - dt).coerceAtLeast(0f)
        for (b in lit.indices) lit[b] = (lit[b] - dt * 3f).coerceAtLeast(0f)
        if (wait > 0f) { wait -= dt; return }
        repeat(5) { sub(dt / 5) }
    }
    private fun moveFlip(f: Flip, dt: Float) {
        val held = f.held || crownHold > 0f
        val target = if (held) f.up else f.rest
        val dir = if (target > f.a) 1f else -1f
        val sp = if (held) 16f else 9f
        val na = f.a + dir * sp * dt
        val nb = if (dir > 0) minOf(na, target) else maxOf(na, target)
        f.w = (nb - f.a) / dt; f.a = nb
    }
    private fun sub(dt: Float) {
        moveFlip(left, dt); moveFlip(right, dt)
        vy += 1.5f * dt
        val sp = hypot(vx, vy); if (sp > 3.2f) { vx *= 3.2f / sp; vy *= 3.2f / sp }
        x += vx * dt; y += vy * dt; trail.push(x, y, 6)
        // the drain between the flippers
        if (y > .9f) {
            balls--; shake = 1f; trail.clear()
            if (balls <= 0) over = true else serve()
            return
        }
        // the rim, open at the bottom
        val d = hypot(x, y)
        if (d > .92f - br && !(y > .5f && abs(x) < .4f)) {
            val nx = x / d; val ny = y / d
            x = nx * (.92f - br); y = ny * (.92f - br)
            val vn = vx * nx + vy * ny; if (vn > 0) { vx -= 1.6f * vn * nx; vy -= 1.6f * vn * ny }
        }
        // the guides down to the flippers
        seg(-.8f, .4f, left.px, left.py, 0f, 0f, 0f, 0f)
        seg(.8f, .4f, right.px, right.py, 0f, 0f, 0f, 0f)
        for (f in listOf(left, right)) seg(f.px, f.py, f.px + cos(f.a) * len, f.py + sin(f.a) * len, f.w, f.px, f.py, 1f)
        bumpers.forEachIndexed { i, b ->
            val dx = x - b.x; val dy = y - b.y; val dd = hypot(dx, dy)
            if (dd < .1f + br && dd > 1e-4f) {
                val nx = dx / dd; val ny = dy / dd
                x = b.x + nx * (.1f + br); y = b.y + ny * (.1f + br)
                vx = nx * 1.9f; vy = ny * 1.9f
                score += 10; lit[i] = 1f; burst(b.x + nx * .1f, b.y + ny * .1f, PALETTE[i + 1], 10)
            }
        }
    }
    /** The ball against a line (a flipper turns at [w] round its pivot, and hits harder for it). */
    private fun seg(ax: Float, ay: Float, bx: Float, by: Float, w: Float, px: Float, py: Float, e: Float) {
        val ex = bx - ax; val ey = by - ay
        val t = (((x - ax) * ex + (y - ay) * ey) / (ex * ex + ey * ey)).coerceIn(0f, 1f)
        val cx = ax + ex * t; val cy = ay + ey * t
        val dx = x - cx; val dy = y - cy; val dd = hypot(dx, dy)
        val thick = .02f
        if (dd < br + thick && dd > 1e-5f) {
            val nx = dx / dd; val ny = dy / dd
            x = cx + nx * (br + thick); y = cy + ny * (br + thick)
            val sx = -w * (cy - py); val sy = w * (cx - px)
            val rvx = vx - sx; val rvy = vy - sy
            val vn = rvx * nx + rvy * ny
            if (vn < 0) { vx -= (1.3f + e * .2f) * vn * nx; vy -= (1.3f + e * .2f) * vn * ny }
        }
    }
    override fun DrawScope.paint(c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(Color(0xFF15365E), Color(0xFF081426)), c, r * .92f), r * .92f, c)
        arc(c, r, .92f, PI.toFloat() / 2 + .45f, TAU - .9f, Color(0xFF3A5A7A), .03f)
        drawLine(Color(0xFF3A5A7A), at(c, r, -.8f, .4f), at(c, r, left.px, left.py), r * .03f, StrokeCap.Round)
        drawLine(Color(0xFF3A5A7A), at(c, r, .8f, .4f), at(c, r, right.px, right.py), r * .03f, StrokeCap.Round)
        bumpers.forEachIndexed { i, b ->
            val p = at(c, r, b.x, b.y)
            drawCircle(PALETTE[i + 1].copy(alpha = .3f + lit[i] * .5f), r * (.13f + lit[i] * .03f), p)
            drawCircle(PALETTE[i + 1], r * .1f, p)
            drawCircle(Color.White, r * .04f, p)
        }
        for (f in listOf(left, right)) drawLine(W.accent.copy(alpha = .3f), at(c, r, f.px, f.py), at(c, r, f.px + cos(f.a) * len, f.py + sin(f.a) * len), r * .11f, StrokeCap.Round)
        for (f in listOf(left, right)) drawLine(W.accent, at(c, r, f.px, f.py), at(c, r, f.px + cos(f.a) * len, f.py + sin(f.a) * len), r * .05f, StrokeCap.Round)
        if (wait <= 0f) litBall(c, r, trail, x, y, br, Color(0xFFE0E0E0))
    }
}


/** A game as it looks after [seconds] of play, without its start card: the screenshots of the watch (wear/app/src/test) show the games this way. */
@Composable
fun GamePreview(id: String, seconds: Float = 4f) {
    val g = remember(id) {
        make(id).also { g ->
            g.press(.6f, .6f); g.release()
            var t = 0f
            while (t < seconds && !g.over) { if (id == "marble") g.tilt(.3f, -.2f); g.step(1f / 60); g.stepFx(1f / 60); t += 1f / 60 }
            // a burst in the picture, as in play
            g.burst(.3f, -.2f, PALETTE[1]); g.stepFx(.08f)
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) { val r = size.minDimension / 2f; with(g) { backdrop(center, r); paint(center, r); fx(center, r) } }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("${g.score}", size = 16.sp, weight = FontWeight.Bold)
            val i = g.info(); if (i.isNotEmpty()) T(i, color = W.sub, size = 10.sp)
        }
    }
}
