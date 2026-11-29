package com.umutk.pulse

import androidx.compose.ui.draw.clip
import com.umutk.pulse.features.themeWallpaper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Opening screen. Each look opens its own way: Windows 7 "Starting Windows" then Welcome, Windows 11 a sliding bar,
 * Windows 8 pulsing tiles, Windows 10 the five-dot ring, XP the boot bar then welcome, Windows 95 a block bar in a
 * bevel, Material a turning arc, AMOLED a pulse line drawn on black. The logo follows the look too.
 * Tap to skip.
 */
@Composable
fun Splash(th: PTheme, onDone: () -> Unit) {
    val fade = remember { Animatable(0f) }
    val t by rememberInfiniteTransition(label = "boot").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    // XP and 7 boot on black, then show their welcome step on the wallpaper
    var welcome by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, tween(120)) }
        // the length setting: short is about half, long about one and a half times
        val m = when (Opt.splashLen) { 0 -> .5f; 2 -> 1.6f; else -> 1f }
        when (th.id) {
            // short, like the opening of any other app (it was one to three and a half seconds): the animation still plays, then the app is there
            "xp" -> { delay((500 * m).toLong()); welcome = true; delay((350 * m).toLong()) }
            "win7" -> { delay((800 * m).toLong()); welcome = true; delay((350 * m).toLong()) }
            "win10" -> delay((650 * m).toLong())
            else -> delay((350 * m).toLong())
        }
        onDone()
    }
    val mono = th.id == "amoled"
    val root = Modifier.fillMaxSize().clickable { onDone() }.graphicsLayer { alpha = fade.value }
    when (th.id) {
        "win10" -> { Box(root) { Win10Boot() }; return }
        "xp" -> { Box(root) { if (welcome) XpWelcome() else XpBoot(t) }; return }
        "win7" -> { Box(root) { if (welcome) Win7Welcome() else Win7Boot(t) }; return }
    }
    Box(
        modifier = root,
    ) {
        // the opening screen is the look's own colour or a drawn backdrop, never a wallpaper picture: wallpapers live in the theme's window and are placed by hand there
        when (th.id) {
            // turned sideways on a tablet: a plain dark gradient (no picture, no blur), so the opening is not the white wallpaper stretched
            // the dark Windows 11 look opens on the same dark gradient as a tablet turned sideways (the light wallpaper stays for the light look)
            // the Windows 11 opening uses the dark blue wave wallpaper in both looks and on tablets (the user's picture)
            // a screen turned sideways gets the wide version of the same blue bloom (the last wallpaper of the list), not the tall picture cropped
            "win11" -> {
                val res = if (androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) R.drawable.win11_wall_17 else R.drawable.win11_splash_bg
                // the 4K file of the wallpaper pack when it is in (downloaded on the first start), else the picture inside the app
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val hd = remember(res) { com.umutk.pulse.extras.store.HdWalls.file(ctx, res)?.let { f -> runCatching { android.graphics.BitmapFactory.decodeFile(f.path)?.asImageBitmap() }.getOrNull() } }
                if (hd != null) Image(hd, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Image(painterResource(res), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            "win95" -> Box(Modifier.fillMaxSize().background(Color(0xFF008080)))
            else -> Box(Modifier.fillMaxSize().background(th.bg))
        }
        // a veil over the whole screen, so the wallpaper still shows through: darker on the Windows 11 opening
        Box(Modifier.fillMaxSize().background(if (th.id == "win11") Color(0x8C000000) else Color(0x3A000000)))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.align(Alignment.Center)
                // a faint translucent layer behind the logo, name and loading bar, so they stand apart from the picture
                .background(Color(0x33000000), RoundedCornerShape(22.dp))
                .padding(horizontal = 30.dp, vertical = 24.dp),
        ) {
            when (th.id) {
                "amoled", "material" -> Box(Modifier.graphicsLayer { scaleX = 1.6f; scaleY = 1.6f }) { PulseMark(Color.White) }
                "win95" -> Image(painterResource(logoFor(th.id)), null, Modifier.background(Color.White, RoundedCornerShape(14.dp)).padding(14.dp).size(140.dp))
                else -> Image(painterResource(logoFor(th.id)), null, Modifier.size(168.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text("Pulse", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(28.dp))
            when (th.id) {
                "win11" -> SlidingBar(th.accent, th.line, t)
                "win8" -> MetroTiles(Color.White, t)
                "win95" -> BevelBlocks(Color(0xFF000080), th.bg, t)
                else -> PulseLine(Color.White, t)
            }
        }
    }
}

/** The logo of each Windows look: the Windows version's own mark, from Wikimedia Commons (see README credits). */
private fun logoFor(id: String): Int = when (id) {
    "win95" -> R.drawable.logo_win95
    "xp" -> R.drawable.logo_xp
    "win7" -> R.drawable.logo_win7
    "win8" -> R.drawable.logo_win8
    "win10" -> R.drawable.logo_win10
    else -> R.drawable.logo_win11
}

/** Android-style robot head drawn here, not Google's artwork. */
@Composable
private fun RobotMark(color: Color, eye: Color) {
    Canvas(Modifier.size(96.dp)) {
        val k = size.minDimension / 96f
        drawArc(color, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(16f * k, 24f * k), size = Size(64f * k, 64f * k))
        drawRoundRect(color, topLeft = Offset(16f * k, 56f * k), size = Size(64f * k, 28f * k), cornerRadius = CornerRadius(6f * k))
        drawCircle(eye, radius = 5f * k, center = Offset(37f * k, 52f * k))
        drawCircle(eye, radius = 5f * k, center = Offset(59f * k, 52f * k))
        drawLine(color, Offset(34f * k, 26f * k), Offset(28f * k, 12f * k), strokeWidth = 4f * k, cap = StrokeCap.Round)
        drawLine(color, Offset(62f * k, 26f * k), Offset(68f * k, 12f * k), strokeWidth = 4f * k, cap = StrokeCap.Round)
    }
}

/** Monochrome pulse line inside a ring. */
@Composable
private fun PulseMark(color: Color) {
    Canvas(Modifier.size(96.dp)) {
        val k = size.minDimension / 108f
        drawCircle(color, radius = 46f * k, center = Offset(54f * k, 54f * k), style = Stroke(width = 4f * k))
        drawPath(pulsePath(k), color, style = Stroke(width = 4f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun pulsePath(k: Float) = Path().apply {
    moveTo(26f * k, 54f * k); lineTo(38f * k, 54f * k); lineTo(44f * k, 40f * k)
    lineTo(52f * k, 68f * k); lineTo(60f * k, 34f * k); lineTo(66f * k, 54f * k); lineTo(82f * k, 54f * k)
}

/** 0 → 1 → 0 with eased ends, so a bar can go to one side and back. */
private fun pingPong(t: Float) = 0.5f - 0.5f * cos(2f * PI.toFloat() * t)

@Composable
private fun SlidingBar(accent: Color, track: Color, t: Float) {
    Canvas(Modifier.size(width = 160.dp, height = 4.dp)) {
        drawRect(track)
        val bw = size.width * 0.3f
        drawRect(accent, topLeft = Offset(pingPong(t) * (size.width - bw), 0f), size = Size(bw, size.height))
    }
}

@Composable
private fun MetroTiles(color: Color, t: Float) {
    Canvas(Modifier.size(56.dp)) {
        val gap = size.minDimension * 0.08f
        val cell = (size.minDimension - gap) / 2f
        var i = 0
        for (y in listOf(0f, cell + gap)) for (x in listOf(0f, cell + gap)) {
            val wave = (sin(2f * PI.toFloat() * (t - i * 0.12f)) + 1f) / 2f
            drawRect(color.copy(alpha = 0.25f + 0.75f * wave), topLeft = Offset(x, y), size = Size(cell, cell))
            i++
        }
    }
}

/** Windows 10 boot: dark hero-style light beams, the four-pane logo, and the five-dot spinner. */
@Composable
private fun Win10Boot() {
    val p by rememberInfiniteTransition(label = "w10").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Restart),
        label = "p",
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            drawRect(Color.Black)
            val glow = Offset(w * .5f, h * .4f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF0A3D7A), Color(0xFF041A38), Color.Transparent), center = glow, radius = h * .55f), radius = h * .55f, center = glow)
            // light beams fanning out from behind the logo, like the hero wallpaper
            for (i in 0 until 7) {
                val a = (-60 + i * 20).toDouble() * PI / 180.0
                val tip = Offset(glow.x + (h * cos(a)).toFloat(), glow.y + (h * sin(a)).toFloat())
                val beam = Path().apply {
                    moveTo(glow.x, glow.y)
                    lineTo(tip.x, tip.y - h * .06f); lineTo(tip.x, tip.y + h * .06f); close()
                }
                drawPath(beam, Brush.linearGradient(listOf(Color(0x553FA9FF), Color.Transparent), start = glow, end = tip))
                val left = Path().apply {
                    moveTo(glow.x, glow.y)
                    lineTo(2 * glow.x - tip.x, tip.y - h * .06f); lineTo(2 * glow.x - tip.x, tip.y + h * .06f); close()
                }
                drawPath(left, Brush.linearGradient(listOf(Color(0x333FA9FF), Color.Transparent), start = glow, end = Offset(2 * glow.x - tip.x, tip.y)))
            }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo_win10), null, Modifier.size(132.dp))
            Spacer(Modifier.height(96.dp))
            Win10Spinner(p)
        }
    }
}

// Windows 10 spinner keyframes: phase -> clockwise angle from the top, from the classic CSS clone of the boot ring
private val w10Keys = floatArrayOf(0f, .07f, .30f, .39f, .70f, .75f)
private val w10Angles = floatArrayOf(225f, 345f, 455f, 690f, 815f, 945f)

/** Angle of a dot at this phase, or null while it is hidden at the end of the cycle. */
private fun w10Angle(phase: Float): Float? {
    val q = (phase % 1f + 1f) % 1f
    for (k in 0 until 5) if (q < w10Keys[k + 1]) {
        val x = (q - w10Keys[k]) / (w10Keys[k + 1] - w10Keys[k])
        val e = when (k) { 0, 4 -> 1f - (1f - x) * (1f - x); 2 -> x * x * (3f - 2f * x); else -> x }
        return w10Angles[k] + (w10Angles[k + 1] - w10Angles[k]) * e
    }
    return null
}

/** Five white dots chasing round a ring; each trails the one before by 240 ms of a 5.5 s cycle. */
@Composable
private fun Win10Spinner(p: Float) {
    Canvas(Modifier.size(44.dp)) {
        val r = size.minDimension / 2f - 3.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        for (i in 0 until 5) {
            val deg = w10Angle(p - i * 0.24f / 5.5f) ?: continue
            val a = Math.toRadians(deg.toDouble())
            drawCircle(Color.White, radius = 2.6.dp.toPx(), center = Offset(c.x + (r * sin(a)).toFloat(), c.y - (r * cos(a)).toFloat()))
        }
    }
}

/** XP boot: black screen, the logo, and three blue blocks running through a rounded box. */
@Composable
private fun XpBoot(t: Float) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo_xp), null, Modifier.background(Color.White, RoundedCornerShape(18.dp)).padding(16.dp).size(168.dp))
            Spacer(Modifier.height(40.dp))
            Canvas(Modifier.size(width = 130.dp, height = 18.dp)) {
                val rad = CornerRadius(size.height / 3f)
                drawRoundRect(Color(0xFFB2B2B2), cornerRadius = rad, style = Stroke(width = 1.5.dp.toPx()))
                val inset = 3.dp.toPx()
                val bw = 8.dp.toPx(); val gap = 2.dp.toPx()
                val run = size.width - 2 * inset
                clipRect(inset, inset, size.width - inset, size.height - inset) {
                    for (k in 0 until 3) {
                        // the group slides right and re-enters from the left
                        val x = inset - 3 * (bw + gap) + (t * (run + 3 * (bw + gap))) + k * (bw + gap)
                        drawRect(Brush.verticalGradient(listOf(Color(0xFF9DB8F5), Color(0xFF2D5FD8), Color(0xFF1A3F9E)), startY = inset, endY = size.height - inset), topLeft = Offset(x, inset), size = Size(bw, size.height - 2 * inset))
                    }
                }
            }
        }
    }
}

/** XP welcome step on the logon background. */
@Composable
private fun XpWelcome() {
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(R.drawable.xp_logon_bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Text("welcome", Modifier.align(Alignment.Center), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic,
            style = TextStyle(shadow = Shadow(Color(0x88000000), Offset(3f, 3f), 4f)))
    }
}

/** Windows 7 "Starting Windows": the coloured logo with a breathing glow on black. */
@Composable
private fun Win7Boot(@Suppress("UNUSED_PARAMETER") t: Float) {
    // the start of Windows 7: four coloured lights come out of the dark, swirl in and gather into the flag, which blooms with a soft glow; "Starting Windows" appears under it
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val v = p.value
    val glowPulse = if (v > .75f) .5f + .5f * sin((v - .75f) * 4f * PI.toFloat() * 2f) else 0f
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val c = Offset(w / 2f, h * .44f)
            val s = minOf(w, h) * .24f
            // the targets of the four lights: the centres of the four panes
            val targets = listOf(Offset(c.x - s * .25f, c.y - s * .25f), Offset(c.x + s * .25f, c.y - s * .22f), Offset(c.x - s * .25f, c.y + s * .27f), Offset(c.x + s * .25f, c.y + s * .3f))
            val starts = listOf(Offset(-w * .1f, h * .15f), Offset(w * 1.1f, h * .05f), Offset(-w * .15f, h * .85f), Offset(w * 1.1f, h * .9f))
            val tIn = (v / .55f).coerceIn(0f, 1f)
            // the bloom behind the flag: grows as the lights arrive
            val bloom = ((v - .35f) / .4f).coerceIn(0f, 1f)
            if (bloom > 0f) {
                // only a faint white halo round the flag (the real boot has no blue cloud)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .16f * bloom + .06f * glowPulse), Color.Transparent), center = c, radius = s * 1.5f), radius = s * 1.5f, center = c)
            }
            // each light rises from the bottom and spirals in to its pane, with a fading tail
            if (v < .62f) for (k in 0 until 4) {
                val col = WIN7_FLAG[k]
                val dir = if (k % 2 == 0) 1f else -1f
                val base = (k * 90f + 45f) * PI.toFloat() / 180f
                for (n in 0..18) {
                    val tt = (tIn - n * .018f).coerceIn(0f, 1f)
                    val e = tt * tt * (3f - 2f * tt)
                    val ang = base + dir * (1f - e) * 2.4f * PI.toFloat()
                    val rad = (1f - e) * h * .32f
                    val pos = Offset(targets[k].x + rad * cos(ang), targets[k].y + rad * sin(ang) * .8f + (1f - e) * h * .22f)
                    val a = (1f - n / 18f) * (1f - ((v - .5f) / .12f).coerceIn(0f, 1f))
                    drawCircle(col.copy(alpha = .55f * a), s * (.07f + .03f * (1f - n / 18f)), pos)
                    if (n == 0) drawCircle(Color.White.copy(alpha = .9f * a), s * .035f, pos)
                }
            }
            // the flag forms: each pane comes in with its own light
            val pa = List(4) { k -> ((v - .42f - k * .03f) / .22f).coerceIn(0f, 1f) }
            if (v > .4f) win7Flag(c, s, 1f, pa)
            // a soft glint across the flag as it settles
            val gl = ((v - .7f) / .3f).coerceIn(0f, 1f)
            if (gl > 0f && gl < 1f) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .28f * sin(gl * PI.toFloat())), Color.Transparent), startX = c.x - s * .6f + gl * s * 1.2f - s * .2f, endX = c.x - s * .6f + gl * s * 1.2f + s * .2f), topLeft = Offset(c.x - s * .6f, c.y - s * .55f), size = Size(s * 1.2f, s * 1.1f))
        }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(.62f))
            Text("Starting Windows", color = Color(0xFFE8E8E8).copy(alpha = ((v - .6f) / .25f).coerceIn(0f, 1f)), fontSize = 21.sp, fontWeight = FontWeight.Light,
                style = TextStyle(shadow = Shadow(Color(0x66AFCBFF), Offset(0f, 0f), 12f)))
            Spacer(Modifier.weight(.38f))
        }
        Text("Copyright © Microsoft Corporation", Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), color = Color(0xFFB8B8B8).copy(alpha = ((v - .5f) / .3f).coerceIn(0f, 1f)), fontSize = 11.sp)
    }
}

/** Windows 7 welcome step on the uploaded wallpaper. */
@Composable
private fun Win7Welcome() {
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(R.drawable.splash_win7_wallpaper), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Text("Welcome", Modifier.align(Alignment.Center), color = Color.White, fontSize = 34.sp,
            style = TextStyle(shadow = Shadow(Color(0xAA000000), Offset(2f, 2f), 6f)))
    }
}

/** Windows 95 style: a sunken bevel with navy blocks that fill up and start again. */
@Composable
private fun BevelBlocks(block: Color, face: Color, t: Float) {
    Canvas(Modifier.size(width = 180.dp, height = 18.dp)) {
        drawRect(Color(0xFF808080), size = size)
        drawRect(Color.White, topLeft = Offset(2f, 2f), size = Size(size.width - 2f, size.height - 2f))
        drawRect(Color(0xFFC0C0C0), topLeft = Offset(3f, 3f), size = Size(size.width - 6f, size.height - 6f))
        val n = 12
        val w = (size.width - 12f) / n
        val filled = floor(t * (n + 1)).toInt().coerceAtMost(n)
        for (i in 0 until filled) drawRect(block, topLeft = Offset(6f + i * w + 1f, 6f), size = Size(w - 3f, size.height - 12f))
    }
}

@Composable
private fun TurningArc(accent: Color, t: Float) {
    Canvas(Modifier.size(56.dp)) {
        val stroke = 5.dp.toPx()
        val sweep = 60f + 240f * abs(sin(PI.toFloat() * t))
        drawArc(accent, startAngle = t * 360f - 90f, sweepAngle = sweep, useCenter = false, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

/** The pulse line spans the whole width (so it sits centred under the logo), drawn left to right, then starts over. */
@Composable
private fun PulseLine(color: Color, t: Float) {
    Canvas(Modifier.size(width = 200.dp, height = 48.dp)) {
        val w = size.width; val h = size.height
        // same beat as the logo mark, x stretched over the width, y 34..68 mapped onto the height
        val pts = listOf(0f to 54f, .12f to 54f, .24f to 40f, .40f to 68f, .55f to 34f, .70f to 54f, 1f to 54f)
        val p = Path().apply {
            pts.forEachIndexed { n, (x, y) -> val px = x * w; val py = (y - 30f) / 42f * h; if (n == 0) moveTo(px, py) else lineTo(px, py) }
        }
        val st = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(p, color.copy(alpha = 0.25f), style = st)
        clipRect(right = w * t) { drawPath(p, color, style = st) }
    }
}

/** A dusk sky with layered towers and their reflection in still water, drawn here as a look-alike backdrop. */
@Composable
private fun Win11Backdrop() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val horizon = h * .55f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1A36), Color(0xFF3E2D55), Color(0xFF8A4F6A), Color(0xFFE39A6A)), startY = 0f, endY = horizon))
        // a far, lighter band of cloud near the horizon
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x55F2A48A), Color.Transparent), startY = horizon * .80f, endY = horizon), topLeft = Offset(0f, horizon * .80f), size = Size(w, horizon * .20f))
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1F2E), Color(0xFF0B0910)), startY = horizon, endY = h), topLeft = Offset(0f, horizon), size = Size(w, h - horizon))
        // the far towers (lighter), then the near ones
        val far = Color(0xFF3A2F45); val near = Color(0xFF0C0A10)
        for (i in 0 until 16) {
            val x = w * (.02f + i * .062f)
            val hh = h * (.05f + ((i * 29) % 9) * .011f)
            drawRect(far, Offset(x, horizon - hh * .7f), Size(w * .018f, hh * .7f))
        }
        for (i in 0 until 9) {
            val x = w * (.05f + i * .11f)
            val hh = h * (.07f + ((i * 37) % 7) * .014f)
            drawRect(near, Offset(x, horizon - hh), Size(w * .022f, hh))
            drawRect(Color(0xFFFFC46B).copy(alpha = .9f), Offset(x + w * .008f, horizon - hh), Size(w * .006f, h * .004f))
            drawRect(Color(0xFFFF7A59).copy(alpha = .9f), Offset(x + w * .008f, horizon - hh * .6f), Size(w * .006f, h * .004f))
        }
        drawRect(near, Offset(0f, horizon - h * .02f), Size(w, h * .03f))
        // the reflection: broken light lines under the lights
        for (i in 0 until 18) {
            val y = horizon + h * (.015f + i * .016f)
            drawRect(Color(0xFFFFC46B).copy(alpha = .05f + (i % 3) * .02f), Offset(w * (.12f + (i % 5) * .02f), y), Size(w * (.7f - i * .025f), 1.5f))
        }
    }
}

/** The opening picture the user picked (a content uri), or none for the look's own background. */
object SplashPic {
    var uri by mutableStateOf<String?>(null)
    fun load(c: android.content.Context) { uri = c.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).getString("splashUri", null) }
    fun set(c: android.content.Context, v: String?) {
        uri = v
        c.getSharedPreferences("p", android.content.Context.MODE_PRIVATE).edit().putString("splashUri", v).apply()
    }
}

/** Decodes the user's picture once, scaled down so a large photo does not stall the start. */
@Composable
private fun rememberPicture(uri: String): androidx.compose.ui.graphics.ImageBitmap? {
    val ctx = LocalContext.current
    return remember(uri) {
        runCatching {
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
            ctx.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()?.asImageBitmap()
    }
}

@Composable
private fun landscapeTablet(): Boolean {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    return cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && cfg.smallestScreenWidthDp >= 600
}
