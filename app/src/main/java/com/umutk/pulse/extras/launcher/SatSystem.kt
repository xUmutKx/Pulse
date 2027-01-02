package com.umutk.pulse.extras.launcher

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The satellites of the Linux desktops: up to four of them, each with its own duty (apps, files, clock, widgets), flying their orbits,
 * following the pointer, and, when an app is opened, going to it, scanning it with their beam, opening it out of themselves and
 * going home to the dock.
 */
internal object SatSys {
    /** Where the pointer or the finger last was, in the window. */
    @Volatile var lastX = -1f
    @Volatile var lastY = -1f
    @Volatile var lastAt = 0L

    class Launch(val x: Float, val y: Float, val terminal: Boolean, val run: () -> Unit) { var done = false; fun go() { if (!done) { done = true; run() } } }
    var pending by mutableStateOf<Launch?>(null)

    fun note(x: Float, y: Float) { SpaceKit.touched = android.os.SystemClock.uptimeMillis(); lastX = x; lastY = y; lastAt = android.os.SystemClock.uptimeMillis() }

    /** Whether satellite [r] of the five is up (before each had its own switch there was only a number of them). */
    fun flies(r: Int) = LauncherPrefs.lxOn("sky.s$r", r < (LauncherPrefs.lxStr("sky.count", "5").toIntOrNull() ?: 5))
    fun fly(c: Context, r: Int, on: Boolean) = LauncherPrefs.setLx(c, "sky.s$r", on)
    fun crew(): List<Int> = (0 until SkyFleet.DUTIES).filter { flies(it) }
    fun launchOn() = LauncherPrefs.lxOn("sky.launch", true)
    fun follow() = LauncherPrefs.lxOn("sky.follow", false)
    fun dock() = LauncherPrefs.lxOn("sky.dock", true)
    fun sounds() = LauncherPrefs.lxOn("sky.sound", false)
    fun volume() = when (LauncherPrefs.lxStr("sky.vol", "m")) { "l" -> .2f; "h" -> .8f; else -> .45f }
    fun nightAuto() = LauncherPrefs.lxOn("sky.night", true)
    fun heavy() = LauncherPrefs.lxOn("sky.heavy", true)
    fun kali(look: String) = look == "kali" && LauncherPrefs.lxOn("sky.kali", true)
    fun bright() = when (LauncherPrefs.lxStr("sky.bright", "n")) { "low" -> .6f; "dim" -> .4f; else -> 1f }
    fun orbit() = LauncherPrefs.lxStr("sky.orbit", "ellipse")
    /** The satellites' own colour, or null for each duty's. */
    fun colour(): Color? = when (LauncherPrefs.lxStr("sky.color", "auto")) { "blue" -> Color(0xFF2E9BFF); "green" -> Color(0xFF37E07A); "orange" -> Color(0xFFFF9F2E); "purple" -> Color(0xFFB678FF); "red" -> Color(0xFFFF5A5A); "white" -> Color(0xFFE8EEF6); else -> null }
    /** The glowing frame of the desktop's windows while the satellites fly. */
    fun neon(look: String): Color? = if (look in LINUX_LOOKS && DeskSky.sat() && LauncherPrefs.lxOn("sky.neon", true)) colour() ?: Color(0xFF2E9BFF) else if (Holo.on(look)) Color(0xFF38C8FF) else null   // the voice helper's own electric blue
    fun turn() = if (LauncherPrefs.lxStr("sky.dir", "cw") == "cw") 1f else -1f

    /** A small phone or a 32-bit build. */
    fun small(c: Context): Boolean = com.umutk.pulse.BuildConfig.ABI32 || (c.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice == true
    /** Low graphics (a small phone's own setting, or the person's choice): fewer frames, no glow. */
    fun lite(c: Context): Boolean = LauncherPrefs.lxOn("sky.lite", false) || LauncherPrefs.lxOn("lite", false) || SkyFleet.quality(c) == "low"
    fun saving(c: Context): Boolean = LauncherPrefs.lxOn("sky.battery", false) || (c.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true

    /** Called as an app is opened from the desktop or a menu: true when a satellite takes it (and opens it itself). */
    fun intercept(look: String, terminal: Boolean, run: () -> Unit): Boolean {
        if (look !in LINUX_LOOKS || !DeskSky.sat() || !launchOn() || pending != null || crew().isEmpty()) return false
        val fresh = android.os.SystemClock.uptimeMillis() - lastAt < 4000
        val l = Launch(if (fresh) lastX else -1f, if (fresh) lastY else -1f, terminal, run)
        pending = l
        // whatever happens to the drawing, the app opens
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ l.go(); if (pending === l) pending = null }, 2600)
        return true
    }

    // ------------------------------------------------------------------ the little sounds (made here, nothing bundled)

    /** 0 flying, 1 scanning, 2 docking, 3 opening. */
    fun sound(kind: Int) {
        if (!sounds()) return
        Thread {
            runCatching {
                val rate = 22050
                val (from, to, ms) = when (kind) { 1 -> Triple(600.0, 1800.0, 420); 2 -> Triple(880.0, 660.0, 180); 3 -> Triple(520.0, 1040.0, 260); else -> Triple(180.0, 320.0, 300) }
                val n = rate * ms / 1000
                val pcm = ShortArray(n); var phase = 0.0
                for (i in 0 until n) {
                    val k = i.toDouble() / n
                    phase += 2 * PI * (from + (to - from) * k) / rate
                    val env = sin(PI * k)
                    pcm[i] = (sin(phase) * env * 9000 * volume()).toInt().toShort()
                }
                val t = AudioTrack(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                    AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    n * 2, AudioTrack.MODE_STATIC, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                t.write(pcm, 0, n); t.play(); Thread.sleep(ms + 120L); t.release()
            }
        }.start()
    }
}

/** One satellite's place and what it is at. */
private class Sat(var x: Float, var y: Float, val role: Int, var a: Float, val extra: Int = -1) {
    /** 0 on its orbit, 1 going to an app, 2 scanning it, 3 going home, 4 resting in the dock, 5 following the pointer. */
    var state = 0
    var since = 0f
    var roll = 0f
    var note = ""
    var noteLeft = 0f
}

@Composable
internal fun SatLayer(look: String, accent: Color, w: Float, h: Float) {
    val ctx = LocalContext.current; val dens = LocalDensity.current
    val lite = SatSys.lite(ctx); val saving = SatSys.saving(ctx)
    val crew = SatSys.crew().let { if (saving) it.take(1) else it }; val n = crew.size
    // the ones the person launched and left in orbit
    val own = if (saving) emptyList() else SkyFleet.extras().filter { it.on }.take(if (lite) 6 else 20)
    val ids = own.map { it.id }
    val ultra = SkyFleet.quality(ctx) == "ultra" && !lite && !saving
    val ship = SkyFleet.station(); val level = if (ultra) 2 else if (lite || saving) 0 else 1
    val kali = SatSys.kali(look)
    val u = with(dens) { .5.dp.toPx() } * DeskSky.size()
    val speed = DeskSky.speed()
    val orbit = SatSys.orbit(); val dir = SatSys.turn()
    val heavy = SatSys.heavy() && !lite && !saving
    var frame by remember { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val all = n + ids.size
    val sats = remember(crew, ids, w, h) { Array(all) { Sat(w * .5f, h * .2f, crew.getOrElse(it) { _ -> SkyFleet.DUTIES + it - n }, (2 * PI * it / all.coerceAtLeast(1)).toFloat(), ids.getOrElse(it - n) { -1 }) } }
    // the station: where it is and how near
    val shipAt = remember { floatArrayOf(w * .5f, h * .2f, 1f) }
    // where the person put it (parts of the screen) and how big, dragged and pinched unless it is locked
    val held = remember { floatArrayOf(LauncherPrefs.lxStr("sky.shipdx", "").toFloatOrNull() ?: 0f, LauncherPrefs.lxStr("sky.shipdy", "").toFloatOrNull() ?: 0f, LauncherPrefs.lxStr("sky.shipk", "").toFloatOrNull() ?: 1f) }
    var moved by remember { mutableIntStateOf(0) }
    LaunchedEffect(moved) { if (moved > 0) { kotlinx.coroutines.delay(600); LauncherPrefs.setLx(ctx, "sky.shipdx", held[0].toString()); LauncherPrefs.setLx(ctx, "sky.shipdy", held[1].toString()); LauncherPrefs.setLx(ctx, "sky.shipk", held[2].toString()) } }
    var clock by remember { mutableStateOf(0f) }
    val stage = remember(lite) { GlBodies.app = ctx.applicationContext; BodyStage(!lite, if (lite) .6f else 1f) }
    var liftT by remember { mutableStateOf(-1f) }
    var holo by remember { mutableStateOf<Pair<Offset, Float>?>(null) }   // where it comes from, how far open (0..1)
    var holoTerm by remember { mutableStateOf(false) }
    val dockAt = Offset(w - with(dens) { 34.dp.toPx() }, with(dens) { 74.dp.toPx() })

    fun night(): Float { if (!SatSys.nightAuto()) return 1f; val hr = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY); return if (hr >= 20 || hr < 7) .55f else 1f }

    fun orbitPoint(s: Sat): Offset {
        val cx = w / 2; val cy = h * .4f
        val k = 1f - (s.role % 6) * .09f
        return when (orbit) {
            "circle" -> { val r = minOf(w, h) * .38f * k; Offset(cx + cos(s.a) * r, cy + sin(s.a) * r) }
            "eight" -> Offset(cx + sin(s.a) * w * .42f * k, cy + sin(2 * s.a) * h * .16f * k)
            "sky" -> Offset(((s.a / (2 * PI.toFloat())) % 1f + 1f) % 1f * (w + 140 * u) - 70 * u, h * (.1f + (s.role % 7) * .06f) - sin(s.a) * h * .03f)
            else -> Offset(cx + cos(s.a) * w * .42f * k, cy + sin(s.a) * h * .22f * k)
        }
    }

    if (ship && !saving) LaunchedVisible(ship) { SkyTilt.on(ctx.applicationContext); try { kotlinx.coroutines.awaitCancellation() } finally { SkyTilt.off(ctx.applicationContext) } }
    LaunchedVisible(listOf(crew, ids, ship, w, h, orbit, dir, speed, lite, saving)) {
        sats.forEach { val p = orbitPoint(it); it.x = p.x; it.y = p.y }
        var last = withFrameNanos { it }; var t = 0f; var launch: SatSys.Launch? = null; var phase = 0; var phaseT = 0f
        var target = Offset.Zero; var from = Offset.Zero
        val gap = if (saving) 48_000_000L else if (lite) 30_000_000L else 14_000_000L
        while (true) {
            val now = withFrameNanos { it }
            if (now - last < gap || (SpaceKit.idle() && SatSys.pending == null && SkyFleet.going == null && now - last < 30_000_000L)) continue
            val dt = ((now - last) / 1e9f).coerceAtMost(.1f); last = now; t += dt; clock = t
            // the station goes round over the desktop, nearer in front and farther behind
            if (ship && GlBodies.real()) { val ph = t * .03f * speed * dir; shipAt[0] = w * .5f + cos(ph) * w * .2f + SkyTilt.x * w * .04f; shipAt[1] = h * .27f + sin(ph * 1.7f) * h * .03f + sin(t * .25f) * h * .006f + SkyTilt.y * h * .02f; shipAt[2] = .92f + .1f * (sin(ph) + 1) / 2 }
            else if (ship) { val ph = t * .085f * speed * dir; shipAt[0] = w * .5f + cos(ph) * w * .31f; shipAt[1] = h * .2f + sin(ph) * h * .075f; shipAt[2] = .86f + .26f * (sin(ph) + 1) / 2 }
            if (ship) { shipAt[0] += held[0] * w; shipAt[1] += held[1] * h; shipAt[2] *= held[2] }
            // a launch: the rocket, then the new satellite joins the others
            SkyFleet.going?.let { g ->
                if (liftT < 0f) { liftT = 0f; SatSys.sound(0) } else liftT += dt
                if (liftT >= SkyFleet.LAUNCH) { liftT = -1f; SkyFleet.going = null; SkyFleet.add(ctx, g.name, g.colour); SatSys.sound(2) }
            }
            // a new app to open: the Apps satellite takes it
            val p = SatSys.pending
            if (p != null && p !== launch && n > 0) {
                launch = p; phase = 1; phaseT = 0f
                target = if (p.x >= 0f) Offset(p.x - origin.x, p.y - origin.y) else Offset(w / 2, h / 2)
                holoTerm = p.terminal; SatSys.sound(0)
                sats[0].state = 1; from = Offset(sats[0].x, sats[0].y)
            }
            for (s in sats) {
                s.since += dt
                if (s.noteLeft > 0f) { s.noteLeft -= dt; if (s.noteLeft <= 0f) s.note = "" }
                val l = launch
                if (l != null && s === sats[0]) {
                    phaseT += dt
                    val hover = Offset(target.x, (target.y - 90 * u).coerceAtLeast(30 * u))
                    when (phase) {
                        1 -> { val k = (phaseT / .45f).coerceAtMost(1f); val e = k * k * (3 - 2 * k)
                            val nx = from.x + (hover.x - from.x) * e; val ny = from.y + (hover.y - from.y) * e
                            s.roll = ((nx - s.x) * .6f).coerceIn(-22f, 22f); s.x = nx; s.y = ny
                            if (k >= 1f) { phase = 2; phaseT = 0f; s.state = 2; SatSys.sound(1) } }
                        2 -> { s.roll *= .9f
                            if (phaseT >= .55f) { phase = 3; phaseT = 0f; SatSys.sound(3) } }
                        3 -> { val k = (phaseT / if (heavy) .32f else .01f).coerceAtMost(1f); holo = Offset(s.x, s.y + 16 * u) to k
                            if (k >= 1f) { l.go(); if (SatSys.pending === l) SatSys.pending = null; phase = 4; phaseT = 0f; holo = null; s.state = 3; from = Offset(s.x, s.y) } }
                        4 -> { val home = if (SatSys.dock()) dockAt else orbitPoint(s)
                            val k = (phaseT / .9f).coerceAtMost(1f); val e = k * k * (3 - 2 * k)
                            val nx = from.x + (home.x - from.x) * e; val ny = from.y + (home.y - from.y) * e
                            s.roll = ((nx - s.x) * .5f).coerceIn(-20f, 20f); s.x = nx; s.y = ny
                            if (k >= 1f) { if (SatSys.dock()) { s.state = 4; s.since = 0f; SatSys.sound(2) } else s.state = 0; launch = null } }
                    }
                    continue
                }
                when (s.state) {
                    4 -> { s.x = dockAt.x; s.y = dockAt.y; s.roll = 0f; if (s.since > 3.5f) s.state = 0 }
                    else -> {
                        // the pointer draws the satellite for a while after it last moved
                        val near = SatSys.follow() && s.role == 0 && android.os.SystemClock.uptimeMillis() - SatSys.lastAt < 2500 && SatSys.lastX >= 0
                        if (!near) s.a += dt * (if (saving) .1f else .22f) * speed * dir * (1f - (s.role % 6) * .06f)
                        val goal = if (near) Offset(SatSys.lastX - origin.x + 40 * u, SatSys.lastY - origin.y - 60 * u) else orbitPoint(s)
                        val k = if (orbit == "sky" && !near) 1f else (dt * (if (near) 3.5f else 2.5f)).coerceAtMost(1f)
                        val nx = s.x + (goal.x - s.x) * k; val ny = s.y + (goal.y - s.y) * k
                        s.roll += (((nx - s.x) / dt.coerceAtLeast(.001f) / 40f).coerceIn(-16f, 16f) - s.roll) * (dt * 4f).coerceAtMost(1f)
                        s.x = nx; s.y = ny; s.state = if (near) 5 else 0
                    }
                }
            }
            // the bodies, for the chip to draw
            val dim = SatSys.bright() * night(); val gloss = if (LauncherPrefs.lxOn("sp.gloss", true)) 1f else 0f; val cam = SkyStage.Dials.f("sp.angle", 0f) * PI.toFloat() / 180f
            stage.list = buildList {
                if (ship && GlBodies.real()) add(GlBodies.photo(shipAt[0], shipAt[1], u * 1.25f * shipAt[2] * SkyStage.Dials.f("sp.size", 1f), sin(t * .23f) * .045f, dim))
                else if (ship) addAll(GlBodies.station(SkyBody.turn(.42f + sin(t * .05f) * .6f, .98f + sin(t * .037f) * .16f + cam, -.17f + sin(t * .031f) * .12f), shipAt[0], shipAt[1], u * 1.3f * shipAt[2] * SkyStage.Dials.f("sp.size", 1f), if (LauncherPrefs.lxOn("sp.panels", true)) sin(t * .03f) * .9f else 0f, dim, (t * 1.4f).toInt() % 2 == 0, gloss))
                for (s in sats) add(GlBodies.Piece("sat${s.role % 5}", SkyBody.turn(.45f + sin(t * .11f + s.role) * .7f, .35f + sin(t * .08f + s.role * 2) * .22f + cam, s.roll * .0175f), s.x, s.y, u, lamp = s.role == 4 || (t * 1.5f + s.role).toInt() % 3 == 0, shade = dim, gloss = gloss,
                    tint = if (kali) Color(0xFF5AA8FF) else if (s.extra >= 0) own.firstOrNull { it.id == s.extra }?.let { SkyFleet.COLOURS[it.colour % SkyFleet.COLOURS.size] } ?: accent else SatSys.colour() ?: SkyFleet.COLOURS[s.role % SkyFleet.COLOURS.size]))
            }
            frame++
        }
    }
    DisposableEffect(Unit) { onDispose { SkyFleet.going = null; SatSys.pending?.let { it.go(); SatSys.pending = null } } }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        Canvas(Modifier.fillMaxSize()) {
            frame
            val dim = SatSys.bright() * night()
            // the docking station
            if (SatSys.dock()) {
                drawCircle(Color(0x66101722), 22 * u * 1.5f, dockAt)
                drawCircle(accent.copy(alpha = .7f * dim), 22 * u * 1.5f, dockAt, style = Stroke(2.4f))
                drawLine(accent.copy(alpha = .7f * dim), Offset(dockAt.x - 14 * u, dockAt.y + 20 * u), Offset(dockAt.x + 14 * u, dockAt.y + 20 * u), 3f)
            }
            fun tintOf(s: Sat): Color = if (s.extra >= 0) own.firstOrNull { it.id == s.extra }?.let { SkyFleet.COLOURS[it.colour % SkyFleet.COLOURS.size] } ?: accent else SatSys.colour() ?: SkyFleet.COLOURS[s.role % SkyFleet.COLOURS.size]
            if (SkyLife.on() && !saving) with(SkyLife) { draw(clock, u, if (ship) Offset(shipAt[0], shipAt[1]) else Offset(w * .5f, h * .27f), dim) }
            if (ship) {
                val at = Offset(shipAt[0], shipAt[1])
                for (s in sats) with(SkyFleet) { link(at, Offset(s.x, s.y), tintOf(s).copy(alpha = dim), clock + s.role * .37f, ultra) }
                if (heavy) drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .16f * dim), Color.Transparent), at, 110 * u), 110 * u, at)
                LauncherPrefs.lxStr("sky.name", "").takeIf { it.isNotBlank() }?.let { label(it, at + Offset(0f, 72 * u * shipAt[2]), u, accent) }
            }
            if (liftT >= 0f) SkyFleet.going?.let { g -> with(SkyFleet) { launch(liftT, Offset(w * .5f, h * .94f), Offset(w * .62f, h * .3f), u * 1.2f, SkyFleet.COLOURS[g.colour % SkyFleet.COLOURS.size], heavy) }
                if (liftT > 4.2f) { val p = SkyFleet.place(liftT, Offset(w * .5f, h * .94f), Offset(w * .62f, h * .3f)); val k = (liftT - 4.2f) / (SkyFleet.LAUNCH - 4.2f); translate(p.x, p.y - 30 * u) { scale(u * k, u, Offset.Zero) { with(DeskSky) { satellite(accent, 0f, k, true, 0f, kali) } } } } }
            for (s in sats) {
                val own = SatSys.colour(); val tint = tintOf(s)
                val at = Offset(s.x, s.y)
                // the beam down onto the app it looks at (and a softer one onto a window that is open in front)
                if (s.state == 2) SatSys.pending?.let { p ->
                    val to = if (p.x >= 0f) Offset(p.x - origin.x, p.y - origin.y) else Offset(w / 2, h / 2)
                    beam(at + Offset(0f, 14 * u), to, tint, dim, heavy, (s.since * 8f) % 1f)
                }
                if (heavy) drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = .22f * dim), Color.Transparent), at, 46 * u), 46 * u, at)
                drawCircle(tint.copy(alpha = dim), 3f * u, at + Offset(0f, -26 * u))
                // the security one keeps its light on all the time
                if (s.role == 4 && s.extra < 0) drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = .75f), Color.Transparent), at + Offset(0f, -26 * u), 13 * u), 13 * u, at + Offset(0f, -26 * u))
                if (s.note.isNotEmpty()) label(s.note, at + Offset(0f, 34 * u), u, tint)
            }
            holo?.let { (start, k) -> hologram(start, k, if (holoTerm && kali) Color(0xFF37FF8B) else Color(0xFF52C8FF), holoTerm && kali) }
        }
        GlView(stage, Modifier.fillMaxSize(), false)
        // the photograph's own lights: warm windows, red and green at the ends of the truss, a white flash every three seconds
        if (ship && GlBodies.real()) Canvas(Modifier.fillMaxSize()) {
            frame
            val r = u * 125f * shipAt[2] * SkyStage.Dials.f("sp.size", 1f)
            fun at(x: Float, y: Float) = Offset(shipAt[0] + x * r, shipAt[1] + y * r)
            fun lamp(p: Offset, c: Color, core: Float, a: Float) {
                if (a <= .01f) return
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .55f * a), Color.Transparent), p, core * 5f), core * 5f, p)
                drawCircle(c.copy(alpha = a), core, p)
            }
            val dark = 1.35f - night() * .6f
            for ((x, y) in listOf(.07f to .07f, 0f to 0f, .16f to -.23f, -.07f to .05f, .11f to -.1f)) lamp(at(x, y), Color(0xFFFFD9A0), r * .008f, (dark * .9f).coerceIn(0f, 1f))
            val slow = (sin(clock * 2.6f) * .5f + .5f)
            lamp(at(-.75f, -.3f), Color(0xFFFF4040), r * .012f, slow)
            lamp(at(.87f, .23f), Color(0xFF40FF70), r * .012f, 1f - slow)
            val since = clock % 3f
            if (since < .14f) lamp(at(.14f, -.37f), Color.White, r * .018f, 1f - since / .14f)
        }
        // what each does when it is tapped
        for (s in sats) Box(Modifier.offset { frame; IntOffset((s.x - 36 * u).toInt(), (s.y - 26 * u).toInt()) }.size(with(dens) { (72 * u).toDp() }, with(dens) { (52 * u).toDp() }).pointerInput(s) {
            detectTapGestures(
                onTap = { SatSys.sound(1); SkyFleet.panel = if (s.extra >= 0) 100 + s.extra else s.role },
                onLongPress = { DesktopWindows.open("linux:settings:sky", tr("Satellite control", "Uydu kontrolü")) })
        })
        if (ship) Box(Modifier.offset { frame; IntOffset((shipAt[0] - 110 * u).toInt(), (shipAt[1] - 60 * u).toInt()) }.size(with(dens) { (220 * u).toDp() }, with(dens) { (120 * u).toDp() }).pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                if (!LauncherPrefs.lxOn("sky.shiplock", false)) {
                    held[0] = (held[0] + pan.x / w).coerceIn(-.5f, .5f); held[1] = (held[1] + pan.y / h).coerceIn(-.15f, .7f); held[2] = (held[2] * zoom).coerceIn(.4f, 3f); moved++
                }
            }
        }.pointerInput(Unit) {
            detectTapGestures(onTap = { SatSys.sound(1); SkyFleet.panel = -2 }, onLongPress = { DesktopWindows.open("linux:settings:sky", tr("Satellite control", "Uydu kontrolü")) })
        })
        SkyPanel(look, accent)
    }
}


private fun DrawScope.beam(from: Offset, to: Offset, c: Color, dim: Float, heavy: Boolean, pulse: Float) {
    val d = Offset(to.x - from.x, to.y - from.y); val l = hypot(d.x, d.y).coerceAtLeast(1f)
    val nx = -d.y / l; val ny = d.x / l
    val wide = minOf(70f, l * .28f)
    drawPath(Path().apply { moveTo(from.x, from.y); lineTo(to.x + nx * wide, to.y + ny * wide); lineTo(to.x - nx * wide, to.y - ny * wide); close() },
        Brush.linearGradient(listOf(c.copy(alpha = .55f * dim), c.copy(alpha = .08f * dim)), from, to))
    drawLine(Color.White.copy(alpha = .8f * dim), from, to, 2f)
    if (heavy) for (i in 0..2) {
        val k = (pulse + i / 3f) % 1f
        drawCircle(c.copy(alpha = (1f - k) * dim), wide * (.3f + k * .7f), Offset(from.x + d.x * k, from.y + d.y * k), style = Stroke(2.5f))
    }
    drawCircle(c.copy(alpha = dim), wide * .9f, to, style = Stroke(3f))
}

/** A window coming out of the satellite: its outline grows from [start] to the middle of the screen. */
private fun DrawScope.hologram(start: Offset, k: Float, c: Color, terminal: Boolean) {
    val e = 1f - (1f - k) * (1f - k)
    val tw = size.width * .82f; val th = size.height * .55f
    val x = start.x + (size.width / 2 - tw / 2 - start.x) * e; val y = start.y + (size.height / 2 - th / 2 - start.y) * e
    val ww = tw * e; val hh = th * e
    if (ww < 2f) return
    drawRect(c.copy(alpha = .12f), Offset(x, y), Size(ww, hh))
    drawRect(c, Offset(x, y), Size(ww, hh), style = Stroke(3f))
    drawRect(c.copy(alpha = .35f), Offset(x, y), Size(ww, hh * .09f))
    var ly = y + hh * .12f
    while (ly < y + hh) { drawLine(c.copy(alpha = .14f), Offset(x, ly), Offset(x + ww, ly), 1f); ly += 12f }
    if (terminal && ww > 120f) {
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(55, 255, 139); textSize = ww / 24f; typeface = android.graphics.Typeface.MONOSPACE }
        val line = "root@kali:~# ./launch"
        drawContext.canvas.nativeCanvas.drawText(line.take((line.length * k * 1.4f).toInt().coerceIn(0, line.length)) + "▌", x + ww * .06f, y + hh * .2f, p)
    }
}

private fun DrawScope.label(text: String, at: Offset, u: Float, c: Color) {
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = 13f * u * 1.6f; textAlign = android.graphics.Paint.Align.CENTER }
    val w = p.measureText(text)
    val half = w / 2 + 10f
    val x = at.x.coerceIn(half, (size.width - half).coerceAtLeast(half))
    drawRoundRect(Color(0xE6121822), Offset(x - half, at.y - p.textSize), Size(half * 2, p.textSize * 1.5f), androidx.compose.ui.geometry.CornerRadius(8f))
    drawContext.canvas.nativeCanvas.drawText(text, x, at.y, p)
}
