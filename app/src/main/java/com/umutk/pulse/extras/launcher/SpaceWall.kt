package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.HandlerThread
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.sin

/** The space edition's settings: the live wallpaper, the taskbar's own glass, their colours and how much they may cost. */
internal object SpaceKit {
    fun wall() = LauncherPrefs.lxOn("sky.wall", false)
    fun bar(look: String) = look in LINUX_LOOKS && LauncherPrefs.lxOn("sky.bar", false)
    /** The height of a panel that has no size setting of its own, [plain] when the space taskbar is off. */
    fun barHeight(look: String, plain: Dp): Dp = if (!bar(look)) plain else when (LauncherPrefs.lxStr("sky.barSize", "m")) { "s" -> maxOf(32.dp, plain); "l" -> 50.dp; else -> maxOf(40.dp, plain) }
    class Theme(val id: String, val en: String, val trName: String, val glow: Color, val deep: Color)
    val THEMES = listOf(
        Theme("kali", "Kali blue", "Kali mavisi", Color(0xFF3D8BFF), Color(0xFF071226)), Theme("nebula", "Nebula", "Bulutsu", Color(0xFFB678FF), Color(0xFF150A28)),
        Theme("aurora", "Aurora", "Kutup ışığı", Color(0xFF3FE0A0), Color(0xFF04191A)), Theme("mars", "Mars", "Mars", Color(0xFFFF8A4A), Color(0xFF210D08)), Theme("moon", "Moon", "Ay", Color(0xFFD5DEEC), Color(0xFF12151B)))
    fun theme(): Theme = LauncherPrefs.lxStr("sky.theme", "kali").let { k -> THEMES.firstOrNull { it.id == k } ?: THEMES[0] }
    /** 0 low, 1 medium, 2 ultra. */
    fun level(c: Context) = if (SatSys.lite(c)) 0 else if (SkyFleet.quality(c) == "ultra" && !SatSys.saving(c)) 2 else 1
    /** The desktop was last touched then: an untouched one flies at fewer frames. */
    @Volatile var touched = android.os.SystemClock.uptimeMillis()
    fun idle() = android.os.SystemClock.uptimeMillis() - touched > 45_000
    /** Milliseconds between two pictures. */
    fun gap(c: Context, level: Int): Long = if (idle() || SatSys.saving(c)) 160L else when (level) { 0 -> 90L; 1 -> 33L; else -> 16L }
}

/** One screen of space: the sky as a picture, the Earth that turns on it, the station and the satellites going round. */
internal class SpaceScene(private val ctx: Context, val w: Int, val h: Int, val level: Int, private val glow: Color) {
    private val sky = SpaceArt.Sky(w.toFloat(), h.toFloat(), level)
    private val px = (minOf(w, h) / 420f).coerceAtLeast(1f)
    private val still: ImageBitmap
    private val c: Offset; private val r: Float
    private val globe: SpaceArt.Globe?
    private val two: Array<Bitmap>?
    @Volatile private var face: ImageBitmap? = null
    private var turn = 0; private var last = -100f
    init {
        val land = w > h
        r = if (land) h * .62f else w * .58f
        c = if (land) Offset(w * .77f, h * .86f) else Offset(w * .68f, h * .76f)
        // the sky at half size on a small phone: it is only haze and points
        val k = if (level == 0) .5f else 1f
        val b = Bitmap.createBitmap((w * k).toInt().coerceAtLeast(1), (h * k).toInt().coerceAtLeast(1), if (level == 0) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b.asImageBitmap()), Size(b.width.toFloat(), b.height.toFloat())) {
            scale(k, k, Offset.Zero) { with(SpaceArt) { sky(this@SpaceScene.sky, glow, px); airBehind(c, r) } }
        }
        still = b.asImageBitmap()
        val d = minOf((r * 2).toInt(), when (level) { 0 -> 260; 1 -> 460; else -> 700 })
        val made = runCatching {
            fun read(n: String): Triple<IntArray, Int, Int> { val p = ctx.assets.open("space/$n.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { if (level == 0) inSampleSize = 2 }) }!!
                val a = IntArray(p.width * p.height); p.getPixels(a, 0, p.width, 0, 0, p.width, p.height); return Triple(a, p.width, p.height).also { p.recycle() } }
            val a = read("earth_day"); val x = read("earth_aux"); SpaceArt.Globe(d, a.first, x.first, a.second, a.third)
        }.getOrNull()
        globe = made; two = if (made != null) Array(2) { Bitmap.createBitmap(d, d, Bitmap.Config.ARGB_8888) } else null
        spin(0f)
    }
    /** Turns the Earth when it is time (a turn takes ten minutes); off the main thread. */
    fun spin(t: Float) {
        val g = globe ?: return; val b = two ?: return
        if (t >= last && t - last < when (level) { 0 -> .7f; 1 -> .2f; else -> .1f }) return
        last = t; g.turn(.62f - t / 600f, .62f - t / 520f)
        turn = 1 - turn; b[turn].setPixels(g.px, 0, g.d, 0, 0, g.d, g.d); face = b[turn].asImageBitmap()
    }
    /** [crew]: the station and the satellites too (not when the desktop's own fly over it). */
    fun DrawScope.scene(t: Float, station: Boolean, crew: Boolean, colour: (Int) -> Color) {
        drawImage(still, dstSize = IntSize(w, h), filterQuality = if (level == 0) FilterQuality.Low else FilterQuality.None)
        with(SpaceArt) { alive(sky, t, px) }
        fun ship(front: Boolean) {
            if (!station) return
            val (o, near) = SpaceArt.orbit(t, c, r); if ((near >= .5f) != front) return
            val z = minOf(w, h) / 620f * (.42f + near * .75f)
            // in the Earth's shadow on the far side it is only a shape with its lights
            val dark = if (near < .35f) ((o.x - c.x) + (o.y - c.y)) / r else 0f
            translate(o.x, o.y) { scale(z, z, Offset.Zero) { with(SpaceArt) { station(24f + sin(t * .03f) * 30f, 58f + sin(t * .041f) * 8f, -16f + sin(t * .022f) * 6f, (t * 1.2f).toInt() % 2 == 0, level, 15f + sin(t * .02f) * 25f, if (dark > .4f) .45f else 1f) } } }
        }
        fun sats(front: Boolean) {
            if (!crew) return
            for (i in 0 until 5) {
                val (o, near) = SpaceArt.orbit(t, c, r, 46f + i * 13f, 1.18f + i * .13f, -.9f + i * .5f, i * 1.7f); if ((near >= .5f) != front) continue
                val z = minOf(w, h) / 1100f * (.34f + near * .5f)
                translate(o.x, o.y) { scale(z, z, Offset.Zero) { with(SpaceArt) { sat(i, colour(i), sin(t * .2f + i) * 12f, (t * .16f + i * .2f) % 1f, (t * 1.5f + i * .4f).toInt() % 3 == 0, t, level, false) } } }
            }
        }
        ship(false); sats(false)
        face?.let { drawImage(it, dstOffset = IntOffset((c.x - r).toInt(), (c.y - r).toInt()), dstSize = IntSize((r * 2).toInt(), (r * 2).toInt()), filterQuality = if (level == 0) FilterQuality.Low else FilterQuality.Medium) }
        sats(true); ship(true)
    }
}

/** The space wallpaper of a Linux desktop. It rests while something covers the desktop. */
@Composable
internal fun SpaceBackground(look: String) {
    val ctx = LocalContext.current
    val level = SpaceKit.level(ctx); val glow = SpaceKit.theme().glow
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF02040A))) {
        val w = constraints.maxWidth; val h = constraints.maxHeight
        if (w <= 0 || h <= 0) return@BoxWithConstraints
        var scene by remember(w, h, level, glow) { mutableStateOf<SpaceScene?>(null) }
        var t by remember { mutableFloatStateOf((System.currentTimeMillis() % 3_600_000L) / 1000f) }
        LaunchedEffect(w, h, level, glow) { scene = withContext(Dispatchers.Default) { runCatching { SpaceScene(ctx, w, h, level, glow) }.getOrNull() } }
        val covered = LauncherSession.startOpen || DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) }
        val s = scene
        LaunchedVisible(s, covered) {
            if (s == null || covered) return@LaunchedVisible
            var last = withFrameNanos { it }
            while (true) {
                delay((SpaceKit.gap(ctx, level) - 6).coerceAtLeast(1)); val now = withFrameNanos { it }
                t += ((now - last) / 1e9f).coerceAtMost(.25f); last = now
                withContext(Dispatchers.Default) { s.spin(t) }
            }
        }
        val flying = DeskSky.on(look) && DeskSky.sat(); val own = SatSys.colour()
        if (s != null) Canvas(Modifier.fillMaxSize()) { with(s) { scene(t, !(flying && SkyFleet.station()), !flying) { own ?: SkyFleet.COLOURS[it] } } }
    }
}

/** The same space as the phone's own live wallpaper, on the home and the lock screen. */
class SpaceWallService : WallpaperService() {
    override fun onCreateEngine(): Engine = E()
    private inner class E : Engine() {
        private var thread: HandlerThread? = null; private var h: Handler? = null
        private var scene: SpaceScene? = null; private var seen = false
        private val born = android.os.SystemClock.uptimeMillis() - System.currentTimeMillis() % 3_600_000L
        private val tick = object : Runnable { override fun run() { if (!seen) return; frame(); h?.postDelayed(this, if (SatSys.saving(this@SpaceWallService)) 160L else when (scene?.level) { 0 -> 80L; 2 -> 12L; else -> 28L }) } }
        override fun onCreate(holder: SurfaceHolder) { super.onCreate(holder); LauncherPrefs.load(this@SpaceWallService); thread = HandlerThread("space").also { it.start(); h = Handler(it.looper) } }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { super.onSurfaceChanged(holder, format, width, height)
            h?.post { scene = runCatching { SpaceScene(this@SpaceWallService, width, height, SpaceKit.level(this@SpaceWallService), SpaceKit.theme().glow) }.getOrNull(); frame() } }
        override fun onVisibilityChanged(v: Boolean) { seen = v; h?.removeCallbacks(tick); if (v) h?.post(tick) }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) { seen = false; h?.removeCallbacks(tick); super.onSurfaceDestroyed(holder) }
        override fun onDestroy() { seen = false; thread?.quitSafely(); super.onDestroy() }
        private fun frame() {
            val s = scene ?: return; val t = (android.os.SystemClock.uptimeMillis() - born) / 1000f
            s.spin(t)
            val c = runCatching { if (android.os.Build.VERSION.SDK_INT >= 26) surfaceHolder.lockHardwareCanvas() else surfaceHolder.lockCanvas() }.getOrNull() ?: return
            try { CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(c), Size(c.width.toFloat(), c.height.toFloat())) { with(s) { scene(t, true, true) { SkyFleet.COLOURS[it] } } } }
            finally { runCatching { surfaceHolder.unlockCanvasAndPost(c) } }
        }
    }
    companion object {
        /** The system's own screen to look at it and set it. */
        fun choose(c: Context) = runCatching { c.startActivity(android.content.Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, android.content.ComponentName(c, SpaceWallService::class.java)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}

/** A small still picture of that space, for the settings. */
@Composable
internal fun SpacePicture() {
    val ctx = LocalContext.current; val glow = SpaceKit.theme().glow
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF02040A))) {
        val w = constraints.maxWidth; val h = constraints.maxHeight
        var s by remember(w, h, glow) { mutableStateOf<SpaceScene?>(null) }
        LaunchedEffect(w, h, glow) { if (w > 0 && h > 0) s = withContext(Dispatchers.Default) { runCatching { SpaceScene(ctx, w, h, 1, glow) }.getOrNull() } }
        s?.let { Canvas(Modifier.fillMaxSize()) { with(it) { scene(14f, true, true) { r -> SkyFleet.COLOURS[r] } } } }
    }
}

// ------------------------------------------------------------------ the taskbar

/** The glass of the space taskbar behind a panel or a dock: stars, a drifting haze, a light that runs along its edge, a small satellite that passes now and then. */
@Composable
internal fun Modifier.spaceGlass(top: Boolean, round: Dp = 0.dp): Modifier {
    val ctx = LocalContext.current; val th = SpaceKit.theme(); val level = SpaceKit.level(ctx)
    var t by remember { mutableFloatStateOf(3f) }
    val open = remember { Animatable(0f) }
    LaunchedEffect(Unit) { open.animateTo(1f, tween(if (level == 0) 250 else 800)) }
    if (level > 0) LaunchedVisible(level) { while (true) { delay(if (SpaceKit.idle() || SatSys.saving(ctx)) 400L else if (level == 2) 33L else 66L); t += if (level == 2) .033f else .066f } }
    return this.drawWithCache {
        val rr = androidx.compose.ui.geometry.CornerRadius(round.toPx())
        val dots = List(if (level == 0) 26 else 60) { i -> val r = kotlin.random.Random(i * 31 + 7); Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) }
        onDrawBehind {
            val w = size.width; val h = size.height; val k = open.value; val half = w / 2 * k
            clipRect(w / 2 - half, 0f, w / 2 + half, h) {
                drawRoundRect(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(th.deep, Color.White, .10f), th.deep, Color(0xFF020308))), cornerRadius = rr)
                // the haze
                for (i in 0..(if (level == 0) 1 else 3)) { val x = ((i * .31f + .12f + t * .004f * (if (i % 2 == 0) 1 else -1)) % 1f + 1f) % 1f * w; val r = h * (1.8f + i * .7f); val c = if (i % 2 == 0) th.glow else Color(0xFF5B4BB8)
                    drawRect(Brush.radialGradient(listOf(c.copy(alpha = .26f), Color.Transparent), Offset(x, h * .7f), r), Offset(x - r, 0f), Size(r * 2, h)) }
                for ((x, y, z) in dots) { val a = if (level == 0) .55f else .35f + .45f * (.5f + .5f * sin(t * (1 + z * 2) + z * 20)); drawCircle(Color.White.copy(alpha = a), (.4f + z * .7f) * density * .7f, Offset(((x + t * .002f * (1 + z)) % 1f) * w, y * h)) }
                // a satellite on its way
                if (level > 0) { val f = (t % 26f) / 11f; if (f < 1f) translate(-h + (w + 2 * h) * f, h * .42f + sin(f * 6f) * h * .12f) { val z = h / 120f; scale(z, z, Offset.Zero) { with(SpaceArt) { sat((t / 26f).toInt() % 5, th.glow, sin(f * 9f) * 9f, f * 2 % 1f, (t * 2).toInt() % 2 == 0, t, level, false) } } } }
                // the glass: a gloss on the upper half, frames every so often with their bolts
                drawRoundRect(Brush.verticalGradient(0f to Color(0x3DFFFFFF), .46f to Color(0x12FFFFFF), .48f to Color.Transparent), cornerRadius = rr)
                val step = 92.dp.toPx(); var x = step
                while (x < w - step / 2) { drawLine(Color(0x55000000), Offset(x, 0f), Offset(x - h * .2f, h), 2f); drawLine(Color(0x26FFFFFF), Offset(x + 2f, 0f), Offset(x + 2f - h * .2f, h), 1f); drawCircle(Color(0x44FFFFFF), 1.1f * density, Offset(x + 5 * density, 3.4f * density)); x += step }
                // the edge towards the desktop: a line with a light running along it
                val y = if (top) h - 1f else 1f
                drawLine(th.glow.copy(alpha = .55f), Offset(0f, y), Offset(w, y), 1.4f * density)
                if (level > 0) { val g = (t * .16f % 1f) * (w * 1.4f) - w * .2f; drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Color.White, Color.Transparent), g - w * .12f, g + w * .12f), Offset(g - w * .12f, y), Offset(g + w * .12f, y), 2f * density) }
            }
        }
    }
}

/** Under an open program's icon on the space taskbar: a landing pad of light, turning for the one in front. */
@Composable
internal fun Modifier.spacePad(active: Boolean): Modifier {
    val c = SpaceKit.theme().glow; val level = SpaceKit.level(LocalContext.current)
    var a by remember { mutableFloatStateOf(0f) }
    if (active && level > 0) LaunchedVisible(Unit) { while (true) { delay(if (SpaceKit.idle()) 400L else 50L); a = (a + 5f) % 360f } }
    return drawBehind {
        val r = size.minDimension * .47f; val o = Offset(size.width / 2, size.height / 2)
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = if (active) .5f else .2f), Color.Transparent), o, r * 1.15f), r * 1.15f, o)
        for (i in 0..2) drawArc(c.copy(alpha = if (active) .95f else .4f), a + i * 120f, 76f, false, o - Offset(r, r), Size(r * 2, r * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(1.3.dp.toPx()))
    }
}

/** The instruments of the space taskbar: processor, memory, battery and network, as one round dial on a narrow panel, as four with their numbers on a wide one. */
@Composable
internal fun SpaceDials(d: Distro, wide: Boolean, bar: Dp) {
    val ctx = LocalContext.current; val c = SpaceKit.theme().glow
    var v by remember { mutableStateOf(floatArrayOf(0f, 0f, 0f, 0f)) }; var speed by remember { mutableStateOf("") }
    LaunchedVisible(Unit) {
        while (true) {
            val rx = android.net.TrafficStats.getTotalRxBytes() + android.net.TrafficStats.getTotalTxBytes(); delay(if (SpaceKit.idle()) 6000L else 2000L)
            v = withContext(Dispatchers.IO) {
                val cpu = runCatching { cpuFreqs().average().toFloat() }.getOrDefault(0f); val m = SkyFleet.memory(ctx)
                val bat = (ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
                val per = (android.net.TrafficStats.getTotalRxBytes() + android.net.TrafficStats.getTotalTxBytes() - rx).coerceAtLeast(0) / (if (SpaceKit.idle()) 6f else 2f)
                speed = if (per >= 1048576) "%.1fM".format(per / 1048576) else "${(per / 1024).toInt()}K"
                // the network's dial grows with each tenfold: 1 KB/s to 10 MB/s
                floatArrayOf(if (cpu.isNaN()) 0f else cpu, 1f - m.availMem / m.totalMem.toFloat().coerceAtLeast(1f), bat / 100f, (kotlin.math.log10(per / 1024f + 1f) / 4f).coerceIn(0f, 1f))
            }
        }
    }
    val hues = listOf(c, Color(0xFF3FE0A0), Color(0xFFFFC24A), Color(0xFFFF7FB0)); val dia = (bar - 10.dp).coerceIn(20.dp, 34.dp)
    fun DrawScope.arc(k: Int, r: Float, wd: Float) { val o = center; val hue = if (k == 2 && v[2] < .15f || k < 2 && v[k] > .92f) Color(0xFFFF5A4D) else hues[k]
        val st = androidx.compose.ui.graphics.drawscope.Stroke(wd, cap = androidx.compose.ui.graphics.StrokeCap.Round); drawArc(Color(0x33FFFFFF), 135f, 270f, false, o - Offset(r, r), Size(r * 2, r * 2), style = st); drawArc(hue, 135f, 270f * v[k].coerceIn(.02f, 1f), false, o - Offset(r, r), Size(r * 2, r * 2), style = st) }
    Row(Modifier.clickable { openDesktopItem(ctx, "pulse:x:linux:sysmon", d.id) }.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!wide) Canvas(Modifier.size(dia)) { val wd = 1.9.dp.toPx(); for (k in 0..3) arc(k, size.minDimension / 2 - wd / 2 - k * (wd + 1.dp.toPx()), wd) }
        else listOf("performance", "disk", "battery", "wifi").forEachIndexed { k, ic ->
            Box(Modifier.padding(start = 5.dp).size(dia), contentAlignment = Alignment.Center) { Canvas(Modifier.fillMaxSize()) { arc(k, size.minDimension / 2 - 1.2.dp.toPx(), 2.2.dp.toPx()) }; PIcon(ic, d.text, dia * .42f) }
            Text(if (k == 3) speed else "${(v[k] * 100).toInt()}%", color = d.text, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 3.dp))
        }
    }
}
