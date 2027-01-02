package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * What flies over the Linux desktops: a satellite that crosses the sky now and then, and a small AI drone that hovers about and looks around.
 * Both are off until turned on; a tap shows what they measured (the network's speed; the battery and the memory).
 */
internal object DeskSky {
    fun sat() = LauncherPrefs.lxOn("sky.sat", false)
    fun drone() = LauncherPrefs.lxOn("sky.drone", false)
    fun on(look: String) = look in LINUX_LOOKS && (sat() || drone())

    fun size() = when (LauncherPrefs.lxStr("sky.size", "s")) { "b" -> 1.5f; "x" -> 2.1f; else -> 1f }
    fun speed() = when (LauncherPrefs.lxStr("sky.speed", "n")) { "slow" -> .6f; "fast" -> 1.7f; else -> 1f }

    /** The network's speed over the last second, down and up. */
    suspend fun net(): String {
        val a = android.net.TrafficStats.getTotalRxBytes(); val b = android.net.TrafficStats.getTotalTxBytes(); val t = System.nanoTime()
        delay(1000)
        val s = (System.nanoTime() - t) / 1e9
        fun f(v: Double) = if (v >= 1048576) "%.1f MB/s".format(v / 1048576) else "%.0f KB/s".format(v / 1024)
        return "↓ " + f((android.net.TrafficStats.getTotalRxBytes() - a) / s) + "   ↑ " + f((android.net.TrafficStats.getTotalTxBytes() - b) / s)
    }
    fun health(c: Context): String {
        val bat = (c.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager)?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val m = android.app.ActivityManager.MemoryInfo().also { (c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(it) }
        return (if (bat in 0..100) "$bat%   " else "") + "RAM " + (100 - m.availMem * 100 / m.totalMem.coerceAtLeast(1)) + "%"
    }

    // ------------------------------------------------------------------ drawing, in units: the satellite is 100 wide, the drone 44, both about (0, 0)

    /** [roll] tilts it, [glint] (0..1) is the sunlight sliding over the panels, [lamp] the red light, [beam] the scan it sends down. */
    fun DrawScope.satellite(accent: Color, roll: Float, glint: Float, lamp: Boolean, beam: Float, kali: Boolean = false) {
        if (beam > 0f) {
            val p = Path().apply { moveTo(-3f, 16f); lineTo(3f, 16f); lineTo(30f, 100f); lineTo(-30f, 100f); close() }
            drawPath(p, Brush.verticalGradient(listOf(accent.copy(alpha = .34f * beam), accent.copy(alpha = 0f)), 14f, 100f))
        }
        rotate(roll, Offset.Zero) {
            drawLine(Color(0xFF8C939E), Offset(-20f, 0f), Offset(20f, 0f), 2.2f)
            for (side in listOf(-1f, 1f)) {
                val x0 = if (side < 0) -50f else 18f
                // a wing: three framed fields of dark blue cells
                drawRoundRect(Color(0xFFB9C0CA), Offset(x0 - .8f, -11.8f), Size(33.6f, 23.6f), CornerRadius(1.4f))
                drawRect(Brush.linearGradient(listOf(Color(0xFF16356E), Color(0xFF2C62B8), Color(0xFF12284F)), Offset(x0, -11f), Offset(x0 + 32f, 11f)), Offset(x0, -11f), Size(32f, 22f))
                for (i in 1..7) drawLine(if (i % 3 == 0 || i == 5) Color(0x88C6D2E4) else Color(0x4488A6D8), Offset(x0 + i * 4f, -11f), Offset(x0 + i * 4f, 11f), .5f)
                for (i in 1..3) drawLine(Color(0x4488A6D8), Offset(x0, -11f + i * 5.5f), Offset(x0 + 32f, -11f + i * 5.5f), .5f)
                val gx = x0 - 10f + 52f * glint
                if (glint > .01f && glint < .99f) drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0x99FFFFFF), Color.Transparent), Offset(gx - 8f, -8f), Offset(gx + 8f, 8f)), Offset(x0, -11f), Size(32f, 22f))
            }
            // the body in gold foil, with its creases
            drawRoundRect(Brush.linearGradient(if (kali) listOf(Color(0xFF2B3340), Color(0xFF11151C), Color(0xFF05070B)) else listOf(Color(0xFFFFE39A), Color(0xFFD59A2E), Color(0xFF7C5212)), Offset(-10f, -12f), Offset(10f, 13f)), Offset(-10f, -12f), Size(20f, 25f), CornerRadius(2.4f))
            if (kali) { drawContext.canvas.nativeCanvas.drawText("KALI", 0f, 8f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(46, 155, 255); textSize = 7f; textAlign = android.graphics.Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD }) }
            if (!kali) for ((a, b) in listOf(Offset(-10f, -5f) to Offset(-2f, -9f), Offset(-2f, -9f) to Offset(10f, -4f), Offset(-10f, 3f) to Offset(1f, 0f), Offset(1f, 0f) to Offset(10f, 5f), Offset(-6f, 13f) to Offset(1f, 0f))) drawLine(Color(0x40402806), a, b, .6f)
            drawRoundRect(Color(0xFF23272F), Offset(-5f, -9f), Size(10f, 5f), CornerRadius(1f))
            drawCircle(if (lamp) Color(0xFFFF4A3D) else Color(0xFF5A1F1B), 1.3f, Offset(2.6f, -6.5f)); drawCircle(accent, 1f, Offset(-2.6f, -6.5f))
            if (lamp) drawCircle(Brush.radialGradient(listOf(Color(0x88FF4A3D), Color.Transparent), Offset(2.6f, -6.5f), 6f), 6f, Offset(2.6f, -6.5f))
            // the dish looks down, an aerial stands up
            drawLine(Color(0xFF8C939E), Offset(0f, 13f), Offset(0f, 18f), 1.4f)
            drawPath(Path().apply { moveTo(-9f, 21f); quadraticBezierTo(0f, 11f, 9f, 21f); quadraticBezierTo(0f, 17.5f, -9f, 21f); close() }, Brush.verticalGradient(listOf(Color.White, Color(0xFF9AA3B0)), 13f, 21f))
            drawLine(Color(0xFFDCE1E8), Offset(0f, 17f), Offset(0f, 23f), .8f); drawCircle(Color(0xFFDCE1E8), 1f, Offset(0f, 23.4f))
            drawLine(Color(0xFFB9C0CA), Offset(-5f, -12f), Offset(-8f, -21f), .8f, StrokeCap.Round); drawLine(Color(0xFFB9C0CA), Offset(5f, -12f), Offset(8f, -21f), .8f, StrokeCap.Round)
        }
    }

    /** A round drone: [look] where its eyes turn (-1..1 each way), [blink] 1 is closed, [spin] the phase of the ring and the light under it. */
    fun DrawScope.drone(accent: Color, look: Offset, blink: Float, spin: Float) {
        drawOval(Brush.radialGradient(listOf(accent.copy(alpha = .55f), Color.Transparent), Offset(0f, 23f), 15f), Offset(-15f, 19f), Size(30f, 8f), alpha = .7f + .3f * sin(spin * 3))
        // the ring's far half, the ball, the ring's near half
        fun ring(from: Float) = drawArc(Brush.horizontalGradient(listOf(lerp(accent, Color.Black, .45f), lerp(accent, Color.White, .35f), lerp(accent, Color.Black, .45f)), -22f, 22f), from, 180f, false, Offset(-22f, -4.5f), Size(44f, 11f), style = Stroke(2f, cap = StrokeCap.Round))
        ring(180f)
        drawCircle(Brush.radialGradient(0f to Color.White, .5f to Color(0xFFD5DBE5), 1f to Color(0xFF6D7685), center = Offset(-5f, -8f), radius = 25f), 16f, Offset.Zero)
        val c = Offset(look.x * 3f, look.y * 2f)
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF10141D), Color(0xFF262D3C)), -8f, 6f), Offset(-11f, -7.5f) + c, Size(22f, 13f), CornerRadius(6.5f))
        for (s in listOf(-1f, 1f)) {
            val e = Offset(s * 4.8f + look.x * 1.6f, -1f + look.y * 1.4f) + c; val h = 5.2f * (1f - blink * .88f)
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .5f), Color.Transparent), e, 5f), 5f, e)
            drawRoundRect(lerp(accent, Color.White, .45f), Offset(e.x - 1.6f, e.y - h / 2), Size(3.2f, h), CornerRadius(1.6f))
        }
        ring(0f)
        val a = spin % (2 * PI.toFloat()); drawCircle(Color.White, 1.3f, Offset(kotlin.math.cos(a) * 22f, 1f + sin(a) * 5.5f), alpha = if (sin(a) > 0) 1f else .25f)
        drawLine(Color(0xFF8C939E), Offset(0f, -16f), Offset(0f, -21f), 1f); drawCircle(accent, 1.8f, Offset(0f, -22f))
    }
}

/** A small label under what was tapped, for a few seconds. */
@Composable
private fun SkyNote(text: String, x: Float, y: Float, w: Float) {
    var tw by remember { mutableIntStateOf(0) }
    Box(Modifier.offset { IntOffset((x - tw / 2f).coerceIn(8f, (w - tw - 8f).coerceAtLeast(8f)).toInt(), y.toInt()) }.then(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xF0161A22)).border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp)))) {
        Text(text, color = Color.White, fontSize = 12.sp, maxLines = 1, onTextLayout = { tw = it.size.width + 24 }, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

/** Over the desktop, under its windows' own controls; it draws only while something moves and the desktop is in sight. */
@Composable
internal fun DeskSkyLayer(look: String) {
    if (!DeskSky.on(look)) return
    // an app on its way keeps the sky up until it is open
    if (SatSys.pending == null && SkyFleet.going == null && (LauncherSession.startOpen || DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) })) return
    val accent = distro(look).accent
    val lite = LauncherPrefs.lxOn("lite", false) || com.umutk.pulse.BuildConfig.ABI32
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat()
        if (DeskSky.sat() && !FocusMode.on(look)) SatLayer(look, accent, w, h)
        if (DeskSky.drone()) SkyDrone(accent, w, h, lite)
    }
}

/** Runs [step] each frame (about 30 a second on a small phone) with the seconds gone by, until it answers false. */
private suspend fun frames(lite: Boolean, step: (Float) -> Boolean) {
    val t0 = withFrameNanos { it }; var last = 0L
    while (true) { val now = withFrameNanos { it }; if (now - last < if (lite) 38_000_000L else 14_000_000L) continue; last = now; if (!step((now - t0) / 1e9f)) break }
}

@Composable
private fun SkyDrone(accent: Color, w: Float, h: Float, lite: Boolean) {
    val ctx = LocalContext.current; val dens = LocalDensity.current
    val u = with(dens) { .9.dp.toPx() } * DeskSky.size()
    val m = 30 * u
    var at by remember { mutableStateOf(Offset(w * .8f, h * .3f)) }
    var bob by remember { mutableFloatStateOf(0f) }
    var eyes by remember { mutableStateOf(Offset.Zero) }
    var blink by remember { mutableFloatStateOf(0f) }
    var spin by remember { mutableFloatStateOf(0f) }
    var held by remember { mutableStateOf(false) }
    var asked by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    val speed = DeskSky.speed()
    LaunchedVisible(listOf(w, h, u, speed)) {
        at = Offset(at.x.coerceIn(m, (w - m).coerceAtLeast(m)), at.y.coerceIn(m, (h * .8f).coerceAtLeast(m)))
        while (true) {
            if (held) { delay(100); continue }
            val from = at; val e0 = eyes; val bob0 = bob; val spin0 = spin
            // on to somewhere else, or it stays where it is and looks at something; the bird, when it is out, is what it likes best
            val bird = BirdLife.spot?.takeIf { Random.nextInt(4) == 0 }
            val go = Random.nextInt(5) < 2
            val to = if (go) Offset(m + Random.nextFloat() * (w - 2 * m).coerceAtLeast(1f), h * (.12f + Random.nextFloat() * .5f)) else from
            val aim = bird?.let { b -> (b - from).let { d -> val l = hypot(d.x, d.y).coerceAtLeast(1f); Offset(d.x / l, d.y / l) } }
                ?: if (go) Offset(((to.x - from.x) / w * 2.4f).coerceIn(-1f, 1f), ((to.y - from.y) / h * 2.4f).coerceIn(-1f, 1f)) else Offset(Random.nextFloat() * 2 - 1, Random.nextFloat() * 1.4f - .7f)
            val t = (if (go) (hypot(to.x - from.x, to.y - from.y) / with(dens) { 90.dp.toPx() }).coerceIn(1.6f, 7f) else 2.4f) / speed
            val wink = if (Random.nextInt(3) == 0) .5f else 9f
            frames(lite) { s ->
                val f = (s / t).coerceAtMost(1f); val k = f * f * (3 - 2 * f)
                if (!held) at = Offset(from.x + (to.x - from.x) * k, from.y + (to.y - from.y) * k)
                val g = (s / .35f).coerceAtMost(1f); eyes = Offset(e0.x + (aim.x - e0.x) * g, e0.y + (aim.y - e0.y) * g)
                bob = bob0 * (1 - f) + sin(s * 2.1f) * 4f * u * (if (f > .85f) (1 - f) / .15f else 1f); spin = spin0 + s * 1.5f
                blink = (1f - abs(s - wink) / .09f).coerceIn(0f, 1f)
                f < 1f && !held
            }
            blink = 0f
            // still for a while: a hovering thing that never rests would keep the phone awake
            if (!held) delay(((2500L + Random.nextLong(5500)) / speed).toLong())
        }
    }
    LaunchedEffect(asked) { if (asked > 0) { note = DeskSky.health(ctx); delay(3500); note = "" } }
    Box(Modifier.offset { IntOffset((at.x - m).toInt(), (at.y + bob - m).toInt()) }.size(with(dens) { (2 * m).toDp() })
        .pointerInput(w, h) {
            detectDragGestures(onDragStart = { held = true }, onDragEnd = { held = false }, onDragCancel = { held = false }) { ch, d ->
                ch.consume(); at = Offset((at.x + d.x).coerceIn(m, (w - m).coerceAtLeast(m)), (at.y + d.y).coerceIn(m, (h - m).coerceAtLeast(m))); eyes = Offset((d.x / 8f).coerceIn(-1f, 1f), (d.y / 8f).coerceIn(-1f, 1f))
            }
        }
        .pointerInput(Unit) { detectTapGestures(onTap = { asked++ }, onLongPress = { DesktopWindows.open("linux:settings:sky", tr("Satellite and drone", "Uydu ve drone")) }) }) {
        Canvas(Modifier.matchParentSize()) { translate(m, m) { scale(u, u, Offset.Zero) { with(DeskSky) { drone(accent, eyes, blink, spin) } } } }
    }
    if (note.isNotEmpty()) SkyNote(note, at.x, at.y + 30 * u, w)
}

/** Settings > Satellite and drone. */
@Composable
internal fun DeskSkySettings(d: Distro, ink: Color, dim: Color) {
    val ctx = LocalContext.current
    @Composable fun Toggle(name: String, key: String, def: Boolean = false, pic: Int = -1) {
        val on = LauncherPrefs.lxOn(key, def)
        Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(44.dp, 26.dp)) { translate(size.width / 2, size.height / 2) { val u = size.height / 48f; scale(u, u, Offset.Zero) { if (pic >= 0) with(SpaceArt) { sat(pic, SkyFleet.COLOURS[pic], -8f, 0f, true, 0f, 1, false) } else if (pic == -2) scale(.42f, .42f, Offset.Zero) { with(SpaceArt) { station(24f, 58f, -10f, true, 0, 15f) } } else with(DeskSky) { if (key != "sky.drone") satellite(d.accent, -8f, 0f, true, 0f, d.id == "kali" && LauncherPrefs.lxOn("sky.kali", true)) else drone(d.accent, Offset.Zero, 0f, 0f) } } } }
            Text(name, color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Box(Modifier.size(38.dp, 20.dp).clip(RoundedCornerShape(10.dp)).background(if (on) d.accent else Color(0xFF4A4D55)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                Box(Modifier.padding(3.dp).size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White))
            }
        }
    }
    @Composable fun Choice(title: String, key: String, def: String, list: List<Pair<String, String>>) {
        Text(title, color = dim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        val cur = LauncherPrefs.lxStr(key, def)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            list.forEach { (id, name) -> Box(Modifier.padding(end = 6.dp).clip(RoundedCornerShape(6.dp)).background(if (cur == id) d.accent else Color(0xFF2E3138)).clickable { LauncherPrefs.setLx(ctx, key, id) }.padding(horizontal = 12.dp, vertical = 7.dp)) { Text(name, color = ink, fontSize = 13.sp) } }
        }
    }
    // the weather outside, and the computer everything opens in
    Toggle(tr("Live weather", "Canlı hava"), "sky.wx")
    if (DeskWeather.on()) {
        Toggle(tr("Temperature in the sky", "Gökyüzünde sıcaklık"), "sky.wxPanel", true)
        Choice(tr("Sky", "Gökyüzü"), "sky.wxShow", "live", listOf("live" to tr("Live", "Canlı"), "clear" to tr("Clear", "Açık"), "cloud" to tr("Clouds", "Bulutlu"), "rain" to tr("Rain", "Yağmur"), "storm" to tr("Storm", "Fırtına"), "snow" to tr("Snow", "Kar"), "fog" to tr("Fog", "Sis"), "bow" to tr("Rainbow", "Gökkuşağı")))
    }
    Toggle(tr("Apps open in the floating computer", "Uygulamalar yüzen bilgisayarda açılsın"), "pc.all")
    Toggle(tr("Computer always in front", "Bilgisayar hep önde"), "pc.front", true)
    // space: the live wallpaper and the taskbar
    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp).height(130.dp).clip(RoundedCornerShape(8.dp)).then(if (SpaceKit.wall()) Modifier.border(2.dp, d.accent, RoundedCornerShape(8.dp)) else Modifier)
        .clickable { LauncherPrefs.setLx(ctx, "sky.wall", !SpaceKit.wall()) }) { SpacePicture() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Space wallpaper", "Uzay duvar kâğıdı"), color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF2E3138)).clickable { SpaceWallService.choose(ctx) }.padding(horizontal = 10.dp, vertical = 7.dp)) { com.umutk.pulse.PIcon("phone", ink, 16.dp) }
    }
    if (SpaceKit.wall() || DeskSky.sat()) SpaceControls(ink, dim, d.accent)
    Toggle(tr("Space taskbar", "Uzay görev çubuğu"), "sky.bar")
    if (LauncherPrefs.lxOn("sky.bar", false)) {
        Box(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(6.dp)).spaceGlass(false))
        Choice(tr("Taskbar size", "Görev çubuğu boyutu"), if (Plasma.on(d.id)) "kde.size" else "sky.barSize", "m", listOf("s" to tr("Small", "Küçük"), "m" to tr("Medium", "Orta"), "l" to tr("Large", "Büyük")))
    }
    if (LauncherPrefs.lxOn("sky.bar", false) || SpaceKit.wall()) Choice(tr("Space theme", "Uzay teması"), "sky.theme", "kali", SpaceKit.THEMES.map { it.id to tr(it.en, it.trName) })
    Choice(tr("Graphics", "Grafik"), "sky.q", if (SatSys.small(ctx)) "low" else "mid", listOf("low" to "Lite", "mid" to tr("Balanced", "Dengeli"), "ultra" to "Ultra"))
    Toggle(tr("Satellites", "Uydular"), "sky.sat")
    Toggle(tr("AI drone", "Yapay zekâ drone'u"), "sky.drone")
    if (LauncherPrefs.lxOn("sky.sat", false)) {
        (0 until SkyFleet.DUTIES).forEach { r -> Toggle(SkyFleet.dutyName(r), "sky.s$r", SatSys.flies(r), r) }
        Toggle(tr("Space station (ISS)", "Uzay istasyonu (ISS)"), "sky.shuttle", true, -2)
        if (SkyFleet.station()) Choice(tr("Station look", "İstasyon görünümü"), "sky.ship", "photo", listOf("photo" to tr("Real photo", "Gerçek fotoğraf"), "model" to tr("3D model", "3D model")))
        if (SkyFleet.station()) {
            Toggle(tr("Lock the station's place", "İstasyonun yerini kilitle"), "sky.shiplock")
            androidx.compose.foundation.text.BasicTextField(LauncherPrefs.lxStr("sky.name", ""), { LauncherPrefs.setLx(ctx, "sky.name", it.take(24)) }, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = ink, fontSize = 14.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(d.accent),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).border(1.dp, d.accent.copy(alpha = .6f), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                decorationBox = { f -> Box { if (LauncherPrefs.lxStr("sky.name", "").isEmpty()) Text(tr("Station name", "İstasyon adı"), color = ink.copy(alpha = .45f), fontSize = 14.sp); f() } })
        }
        Toggle(tr("Living sky", "Canlı gökyüzü"), "sky.life")
        Choice(tr("Orbit", "Yörünge"), "sky.orbit", "ellipse", listOf("ellipse" to tr("Ellipse", "Elips"), "circle" to tr("Circle", "Daire"), "eight" to tr("Figure eight", "Sekiz"), "sky" to tr("Across the sky", "Gökte geçiş")))
        Choice(tr("Colour", "Renk"), "sky.color", "auto", listOf("auto" to tr("Automatic", "Otomatik"), "blue" to tr("Blue", "Mavi"), "green" to tr("Green", "Yeşil"), "orange" to tr("Orange", "Turuncu"), "purple" to tr("Purple", "Mor"), "red" to tr("Red", "Kırmızı"), "white" to tr("White", "Beyaz")))
        Toggle(tr("Neon window frames", "Neon pencere çerçevesi"), "sky.neon", true)
        Choice(tr("Direction", "Yön"), "sky.dir", "cw", listOf("cw" to tr("Clockwise", "Saat yönü"), "ccw" to tr("Counter", "Ters")))
        Choice(tr("Brightness", "Parlaklık"), "sky.bright", "n", listOf("n" to tr("Full", "Tam"), "low" to tr("Soft", "Yumuşak"), "dim" to tr("Dim", "Kısık")))
        Toggle(tr("Open apps by satellite", "Uygulamaları uydu açsın"), "sky.launch", true)
        Toggle(tr("Follow the pointer", "İmleci takip etsin"), "sky.follow")
        Toggle(tr("Docking station", "Yanaşma istasyonu"), "sky.dock", true)
        Toggle(tr("Night mode", "Gece modu"), "sky.night", true)
        Toggle(tr("Glow and hologram", "Parıltı ve hologram"), "sky.heavy", true)
        if (d.id == "kali") Toggle(tr("Kali look", "Kali görünümü"), "sky.kali", true)
        Toggle(tr("Sounds", "Sesler"), "sky.sound")
        if (LauncherPrefs.lxOn("sky.sound", false)) Choice(tr("Volume", "Ses düzeyi"), "sky.vol", "m", listOf("l" to tr("Low", "Kısık"), "m" to tr("Medium", "Orta"), "h" to tr("Loud", "Yüksek")))
        Toggle(tr("Lite mode (low memory)", "Hafif mod (az bellek)"), "sky.lite")
        Toggle(tr("Battery saving", "Pil tasarrufu"), "sky.battery")
    }
    Choice(tr("Size", "Boyut"), "sky.size", "s", listOf("s" to tr("Small", "Küçük"), "b" to tr("Big", "Büyük"), "x" to tr("Extra big", "Çok büyük")))
    Choice(tr("Speed", "Hız"), "sky.speed", "n", listOf("slow" to tr("Slow", "Yavaş"), "n" to tr("Normal", "Normal"), "fast" to tr("Fast", "Hızlı")))
}
