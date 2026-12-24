package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.sin
import kotlin.random.Random

/*
 * The space shuttle of the Linux desktops, the station the satellites answer to: five of them with a duty each (the desktop, memory and storage, graphics,
 * the system, security and the assistant), and as many more as the person launches; the beams between them, the rocket that carries a new one up, and
 * the panel each of them opens.
 */
internal object SkyFleet {
    const val DUTIES = 5
    /** A satellite the person launched. */
    class Extra(val id: Int, val name: String, val colour: Int, val on: Boolean)
    val COLOURS = listOf(Color(0xFF39A0FF), Color(0xFF43D67A), Color(0xFFFFB23E), Color(0xFFC07CFF), Color(0xFFFF6B6B), Color(0xFF3FE0D0), Color(0xFFE8EEF6))

    fun shuttle() = LauncherPrefs.lxOn("sky.shuttle", true)
    /** low, mid or ultra. */
    fun quality(c: Context): String = LauncherPrefs.lxStr("sky.q", if (SatSys.small(c)) "low" else "mid")
    fun dutyName(r: Int) = when (r) { 0 -> tr("Desktop", "Masaüstü"); 1 -> tr("Memory and storage", "Bellek ve depolama"); 2 -> tr("Graphics", "Grafik"); 3 -> tr("System", "Sistem"); else -> tr("Security and assistant", "Güvenlik ve asistan") }

    fun extras(): List<Extra> = LauncherPrefs.lxStr("sky.extra", "").split('\n').mapNotNull { l ->
        val p = l.split('|'); if (p.size == 4) p[0].toIntOrNull()?.let { Extra(it, p[1], p[2].toIntOrNull() ?: 0, p[3] == "1") } else null
    }
    private fun save(c: Context, l: List<Extra>) = LauncherPrefs.setLx(c, "sky.extra", l.joinToString("\n") { "${it.id}|${it.name.replace('|', ' ').replace('\n', ' ').take(24)}|${it.colour}|${if (it.on) 1 else 0}" })
    fun put(c: Context, e: Extra) = save(c, extras().map { if (it.id == e.id) e else it })
    fun remove(c: Context, id: Int) = save(c, extras().filter { it.id != id })
    fun add(c: Context, name: String, colour: Int): Int {
        val l = extras(); val id = (l.maxOfOrNull { it.id } ?: 0) + 1
        save(c, l + Extra(id, name.ifBlank { tr("Satellite", "Uydu") + " ${DUTIES + id}" }, colour, true)); return id
    }

    /** What is on its way up: its name and colour; the layer flies the rocket and then adds it. */
    class Going(val name: String, val colour: Int)
    var going by mutableStateOf<Going?>(null)
    /** The panel that is open: -1 none, -2 the shuttle's, 0..4 a duty's, 100 + id one of the person's own. */
    var panel by mutableIntStateOf(-1)
    /** Bumped to send a ripple through the desktop's icons (the Desktop satellite's animation). */
    var ripple by mutableIntStateOf(0)

    // ------------------------------------------------------------------ drawing, in units

    /** The orbiter from the side, 170 long, its nose to the right, about (0, 0): white tiles above, black below, the open payload bay, the tail, the engines. */
    fun DrawScope.shuttle(accent: Color, t: Float, lamp: Boolean, ultra: Boolean, plume: Float, flip: Boolean = false) {
        // the engines' glow
        if (plume > 0f) for ((y, l) in listOf(-9f to 26f, 1f to 32f, 10f to 24f)) {
            val len = l * plume * (.85f + .15f * sin(t * 31 + y))
            drawPath(Path().apply { moveTo(-85f, y - 3.4f); quadraticBezierTo(-85f - len * .5f, y - 2.6f, -85f - len, y); quadraticBezierTo(-85f - len * .5f, y + 2.6f, -85f, y + 3.4f); close() },
                Brush.horizontalGradient(listOf(Color.Transparent, Color(0x9939A0FF), Color(0xFFE8F6FF)), -85f - len, -85f))
        }
        for ((y, r) in listOf(-9f to 4.2f, 1f to 5f, 10f to 4.2f)) { drawPath(Path().apply { moveTo(-76f, y - r * .6f); lineTo(-86f, y - r); lineTo(-86f, y + r); lineTo(-76f, y + r * .6f); close() }, Brush.verticalGradient(listOf(Color(0xFF8D94A0), Color(0xFF2A2D34)), y - r, y + r)) }
        // the far wing, the tail fin with its rudder
        drawPath(Path().apply { moveTo(-20f, 4f); lineTo(-66f, -4f); lineTo(-74f, 2f); lineTo(-60f, 8f); close() }, Color(0xFF9AA2AE))
        drawPath(Path().apply { moveTo(-46f, -15f); lineTo(-72f, -46f); lineTo(-86f, -47f); lineTo(-79f, -14f); close() }, Brush.horizontalGradient(listOf(Color(0xFFB9C0CB), Color(0xFFF4F6FA)), -86f, -46f))
        drawLine(Color(0xFF6B7280), Offset(-76f, -45f), Offset(-71f, -15f), .8f)
        drawPath(Path().apply { moveTo(-72f, -46f); lineTo(-86f, -47f); lineTo(-85.6f, -43f); lineTo(-69.4f, -42.8f); close() }, Color(0xFF20242C))
        // the manoeuvring pod
        drawPath(Path().apply { moveTo(-48f, -14f); cubicTo(-54f, -23f, -72f, -23f, -80f, -19f); lineTo(-80f, -10f); lineTo(-48f, -11f); close() }, Brush.verticalGradient(listOf(Color.White, Color(0xFFB4BBC7)), -23f, -10f))
        // the body
        val body = Path().apply { moveTo(-80f, -14f); lineTo(44f, -14f); cubicTo(58f, -13.5f, 66f, -8f, 75f, -1f); cubicTo(83f, 4f, 85f, 8f, 80f, 11f); cubicTo(74f, 14.5f, 60f, 15f, 44f, 15f); lineTo(-80f, 14f); close() }
        drawPath(body, Brush.verticalGradient(listOf(Color.White, Color(0xFFE3E7EE), Color(0xFFAEB6C3)), -14f, 14f))
        // the dark belly and nose cap
        drawPath(Path().apply { moveTo(-80f, 8f); lineTo(48f, 8.6f); cubicTo(62f, 8.6f, 72f, 5f, 80f, 3.2f); cubicTo(84f, 6.6f, 84f, 9.4f, 80f, 11f); cubicTo(74f, 14.5f, 60f, 15f, 44f, 15f); lineTo(-80f, 14f); close() }, Brush.verticalGradient(listOf(Color(0xFF3A3F49), Color(0xFF121419)), 6f, 15f))
        drawCircle(Color(0xFF5B6270), 2.8f, Offset(80f, 7f))
        // the tiles' seams
        if (ultra) { for (i in 0..12) drawLine(Color(0x22303848), Offset(-76f + i * 9.4f, -13f), Offset(-76f + i * 9.4f, 8f), .4f); for (y in listOf(-3f, 3f)) drawLine(Color(0x22303848), Offset(-78f, y), Offset(60f, y), .4f)
            for (i in 0..16) drawLine(Color(0x33A0A8B8), Offset(-76f + i * 7.4f, 8.6f), Offset(-76f + i * 7.4f, 14f), .35f) }
        // the open bay: its doors with the radiators, the hold, a dish and the arm
        drawPath(Path().apply { moveTo(-42f, -14f); lineTo(-40f, -23f); lineTo(27f, -23f); lineTo(30f, -14f); close() }, Brush.verticalGradient(listOf(Color(0xFFE9EDF3), Color(0xFF8F9AAB)), -23f, -14f))
        for (i in 0..6) drawLine(Color(0x55606C80), Offset(-37f + i * 10f, -22f), Offset(-38f + i * 10.4f, -15f), .6f)
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF14181F), Color(0xFF343C4A)), -14.6f, -9f), Offset(-41f, -14.6f), Size(70f, 5.4f), CornerRadius(1.4f))
        drawRoundRect(Color(0xFFD5A034), Offset(-33f, -17.4f), Size(15f, 7f), CornerRadius(1.2f)); drawRoundRect(Color(0xFFC8CFDA), Offset(-12f, -16.6f), Size(20f, 6f), CornerRadius(2.6f))
        val sway = sin(t * .7f) * 3f
        drawLine(Color(0xFFDDE2EA), Offset(20f, -13f), Offset(6f + sway, -32f), 1.7f, StrokeCap.Round); drawLine(Color(0xFFDDE2EA), Offset(6f + sway, -32f), Offset(-10f + sway * 2, -29f), 1.4f, StrokeCap.Round); drawCircle(Color(0xFF8A93A3), 1.6f, Offset(6f + sway, -32f))
        rotate(t * 24f % 360f / 12f - 15f, Offset(24f, -17f)) { drawLine(Color(0xFFB9C0CA), Offset(24f, -13f), Offset(24f, -19f), 1f); drawPath(Path().apply { moveTo(18f, -25f); quadraticBezierTo(24f, -15f, 30f, -25f); quadraticBezierTo(24f, -20f, 18f, -25f); close() }, Color(0xFFF2F5F9)) }
        // the cockpit: six dark panes, light on them
        drawPath(Path().apply { moveTo(46f, -13.4f); lineTo(56f, -11.4f); lineTo(63f, -6.4f); lineTo(52f, -6f); lineTo(46f, -8f); close() }, Brush.linearGradient(listOf(Color(0xFF0E1420), Color(0xFF35557E)), Offset(46f, -13f), Offset(62f, -6f)))
        for (x in listOf(50f, 54f, 58f)) drawLine(Color(0xFFDCE2EA), Offset(x, -12.6f + (x - 46) * .22f), Offset(x + 1f, -6f), .8f)
        drawRoundRect(Color(0xFF1A2230), Offset(37f, -4f), Size(3.4f, 4f), CornerRadius(1.6f)); drawRoundRect(Color(0xFFAFB7C4), Offset(29f, -6f), Size(5.4f, 9f), CornerRadius(1f))
        // the near wing
        drawPath(Path().apply { moveTo(20f, 9f); lineTo(-30f, 14f); lineTo(-64f, 25f); lineTo(-80f, 25f); lineTo(-78f, 11f); close() }, Brush.verticalGradient(listOf(Color(0xFFF2F4F8), Color(0xFF9BA4B2)), 9f, 25f))
        drawPath(Path().apply { moveTo(20f, 9f); lineTo(-30f, 14f); lineTo(-64f, 25f); lineTo(-60f, 25f); lineTo(-27f, 15.6f); lineTo(20f, 11f); close() }, Color(0xFF23272F)); drawLine(Color(0x66404A5A), Offset(-70f, 13f), Offset(-70f, 25f), .8f)
        // its name, a stripe in the desktop's colour, the lights
// (read the right way round when it flies to the left)
        scale(if (flip) -1f else 1f, 1f, Offset(2f, 0f)) { drawContext.canvas.nativeCanvas.drawText("PULSE", -14f, 4f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(32, 38, 48); textSize = 9f; typeface = android.graphics.Typeface.DEFAULT_BOLD; letterSpacing = .12f }) }
        drawRect(accent, Offset(-72f, -1f), Size(12f, 2f)); drawRect(Color(0xFFE0453A), Offset(-72f, 2f), Size(12f, 1.4f))
        fun light(at: Offset, c: Color, on: Boolean) { if (on) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .6f), Color.Transparent), at, 9f), 9f, at); drawCircle(if (on) c else c.copy(alpha = .3f), 1.6f, at) }
        light(Offset(-83f, -48f), Color.White, lamp); light(Offset(-77f, 25f), Color(0xFFFF4A3D), !lamp); light(Offset(66f, -5f), Color(0xFF4BE08A), true)
        if (ultra) drawPath(Path().apply { moveTo(-78f, -13f); lineTo(44f, -13f); cubicTo(56f, -12.6f, 62f, -9f, 68f, -5f); lineTo(60f, -6f); lineTo(-78f, -9.4f); close() }, Color(0x55FFFFFF))
    }

    /** The line of talk between the shuttle and a satellite: dashes running along it, both ways in turn. */
    fun DrawScope.link(a: Offset, b: Offset, c: Color, t: Float, ultra: Boolean) {
        drawLine(c.copy(alpha = .16f), a, b, if (ultra) 5f else 2.5f)
        val n = if (ultra) 6 else 3; val back = (t / 3f).toInt() % 2 == 1
        for (i in 0 until n) { var k = (t * .5f + i / n.toFloat()) % 1f; if (back) k = 1 - k
            val p = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k); if (ultra) drawCircle(c.copy(alpha = .3f), 7f, p); drawCircle(c.copy(alpha = .95f), 2.6f, p) }
    }

    /** The launch at [t] seconds from the ground at [ground]: ignition and smoke, the climb, the stage left behind, the nose opening. Its rocket's place, for what comes out. */
    fun DrawScope.launch(t: Float, ground: Offset, up: Offset, u: Float, tint: Color, heavy: Boolean) {
        val r = Random(3)
        val go = ((t - 1.4f) / 2.8f).coerceIn(0f, 1f); val e = go * go
        val at = place(t, ground, up)
        // the smoke: puffs that roll out from the pad and thin away, then the trail behind it
        val puffs = if (heavy) 34 else 14
        for (i in 0 until puffs) {
            val born = r.nextFloat() * 2.2f; val age = t - born; val side = r.nextFloat() * 2 - 1; val big = r.nextFloat()
            if (age <= 0f) continue
            val f = age / 3.4f; if (f >= 1f) continue
            val p = Offset(ground.x + side * (20 + 130 * f) * u, ground.y + 4 * u - big * 34 * f * u)
            drawCircle(Color(.86f, .87f, .9f, (1 - f) * .42f), (9 + 26 * f + big * 8) * u, p)
        }
        if (go > 0f && go < 1f) for (i in 1..(if (heavy) 12 else 5)) { val b = place(t - i * .07f, ground, up); drawCircle(Color(.9f, .91f, .94f, .32f * (1 - i / 13f)), (5 + i * 1.7f) * u, b + Offset(sin(i * 2.1f + t * 9) * 3 * u, 34 * u)) }
        // the pad
        if (e < .9f) { drawRect(Color(0xFF39404C).copy(alpha = 1 - e), Offset(ground.x - 24 * u, ground.y + 6 * u), Size(48 * u, 5 * u)); drawLine(Color(0xFF7A8494).copy(alpha = 1 - e), Offset(ground.x + 17 * u, ground.y + 6 * u), Offset(ground.x + 17 * u, ground.y - 62 * u), 2.4f * u)
            for (k in 0..5) drawLine(Color(0xFF7A8494).copy(alpha = (1 - e) * .7f), Offset(ground.x + 17 * u, ground.y - k * 11 * u), Offset(ground.x + 22 * u, ground.y - (k * 11 + 6) * u), 1f * u) }
        val open = ((t - 4.2f) / .7f).coerceIn(0f, 1f); val gone = ((t - 4.7f) / .8f).coerceIn(0f, 1f)
        if (gone >= 1f) return
        val shake = if (t in .5f..1.8f) sin(t * 90) * 1.1f * u else 0f
        translate(at.x + shake, at.y) { scale(u, u, Offset.Zero) {
            val a = 1 - gone
            // the flame
            if (t > .5f && open < .2f) { val l = (if (go > 0f) 40f else 18f) * (.8f + .2f * sin(t * 47)); drawCircle(Brush.radialGradient(listOf(Color(0x77FFB040), Color.Transparent), Offset(0f, 34f), 34f), 34f, Offset(0f, 34f))
                drawPath(Path().apply { moveTo(-6f, 27f); quadraticBezierTo(-9f, 27 + l * .45f, 0f, 27 + l); quadraticBezierTo(9f, 27 + l * .45f, 6f, 27f); close() }, Brush.verticalGradient(listOf(Color(0xFFFFF6D0), Color(0xFFFFA22E), Color(0x00FF4A1E)), 27f, 27 + l)) }
            // the stage falls away
            translate(0f, gone * 60 + open * 14) {
                drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFB4BBC7), Color.White, Color(0xFF8790A0)), -7f, 7f), Offset(-7f, -20f), Size(14f, 44f), CornerRadius(1.5f), alpha = a)
                drawRect(Color(0xFF20242C), Offset(-7f, -4f), Size(14f, 4f), alpha = a); drawRect(tint, Offset(-7f, 8f), Size(14f, 3f), alpha = a)
                for (s in listOf(-1f, 1f)) drawPath(Path().apply { moveTo(7f * s, 12f); lineTo(14f * s, 25f); lineTo(7f * s, 24f); close() }, Color(0xFF6B7484), alpha = a)
                drawPath(Path().apply { moveTo(-4f, 24f); lineTo(-6f, 28f); lineTo(6f, 28f); lineTo(4f, 24f); close() }, Color(0xFF454C58), alpha = a)
            }
            // the nose in two halves
            for (s in listOf(-1f, 1f)) translate(s * open * 16, -open * 4) { rotate(s * open * 40, Offset(0f, -20f)) {
                drawPath(Path().apply { moveTo(0f, -42f); quadraticBezierTo(8f * s, -34f, 7.6f * s, -20f); lineTo(0f, -20f); close() }, Brush.horizontalGradient(listOf(Color(0xFFC3CAD5), Color.White), -8f, 8f), alpha = a) } }
        } }
    }
    fun place(t: Float, ground: Offset, up: Offset): Offset {
        val go = ((t - 1.4f) / 2.8f).coerceIn(0f, 1f); val e = go * go * (1.6f - .6f * go)
        return Offset(ground.x + (up.x - ground.x) * e * e, ground.y - 26f + (up.y - ground.y + 26f) * e)
    }
    const val LAUNCH = 5.5f

    // ------------------------------------------------------------------ what the panels tell

    class Check(val ok: Boolean, val text: String)
    /** What the security satellite can see of the phone's own state. */
    fun checks(c: Context): List<Check> = buildList {
        val km = c.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        val lock = if (android.os.Build.VERSION.SDK_INT >= 23) km.isDeviceSecure else km.isKeyguardSecure
        add(Check(lock, if (lock) tr("Screen lock is on", "Ekran kilidi açık") else tr("No screen lock", "Ekran kilidi yok")))
        val adb = runCatching { android.provider.Settings.Global.getInt(c.contentResolver, "adb_enabled", 0) == 1 }.getOrDefault(false)
        add(Check(!adb, if (adb) tr("USB debugging is on", "USB hata ayıklama açık") else tr("USB debugging is off", "USB hata ayıklama kapalı")))
        if (android.os.Build.VERSION.SDK_INT >= 23) runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(android.os.Build.VERSION.SECURITY_PATCH) }.getOrNull()?.let {
            val months = ((System.currentTimeMillis() - it.time) / (30L * 86_400_000)).toInt()
            add(Check(months <= 6, tr("Security patch: ", "Güvenlik yaması: ") + android.os.Build.VERSION.SECURITY_PATCH))
        }
        val free = freeStorage(); add(Check(free.first > free.second / 20, tr("Free storage: ", "Boş depolama: ") + size(free.first)))
    }
    fun freeStorage(): Pair<Long, Long> = runCatching { android.os.StatFs(android.os.Environment.getDataDirectory().path).let { it.availableBytes to it.totalBytes } }.getOrDefault(0L to 1L)
    fun memory(c: Context) = android.app.ActivityManager.MemoryInfo().also { (c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(it) }
    fun size(b: Long) = if (b >= 1L shl 30) "%.1f GB".format(b / 1073741824.0) else "${b shr 20} MB"
}

/** The panel of the shuttle or of a satellite, over the middle of the desktop. */
@Composable
internal fun SkyPanel(look: String, accent: Color) {
    val which = SkyFleet.panel; if (which == -1) return
    val ctx = LocalContext.current
    val ink = Color(0xFFE8EDF5); val dim = Color(0xFF93A0B4); val card = Color(0xFF1C2634)
    val extra = if (which >= 100) SkyFleet.extras().firstOrNull { it.id == which - 100 } else null
    if (which >= 100 && extra == null) return
    val tint = extra?.let { SkyFleet.COLOURS[it.colour % SkyFleet.COLOURS.size] } ?: accent
    @Composable fun Btn(name: String, on: Boolean = false, icon: String? = null, click: () -> Unit) = Row(Modifier.padding(end = 6.dp, bottom = 6.dp).clip(RoundedCornerShape(5.dp)).background(if (on) accent else card).border(1.dp, if (on) accent else Color(0xFF34465C), RoundedCornerShape(5.dp))
        .clickable(onClick = click).padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { if (icon != null) { PIcon(icon, ink, 14.dp); Box(Modifier.size(6.dp)) }; Text(name, color = ink, fontSize = 12.sp, maxLines = 1) }
    @Composable fun Buttons(content: @Composable () -> Unit) = Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState())) { content() }
    @Composable fun Switch(name: String, key: String, def: Boolean) {
        val on = LauncherPrefs.lxOn(key, def)
        Row(Modifier.fillMaxWidth().clickable { LauncherPrefs.setLx(ctx, key, !on) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(36.dp, 19.dp).clip(CircleShape).background(if (on) accent else Color(0xFF46546A)), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) { Box(Modifier.padding(3.dp).size(13.dp).clip(CircleShape).background(Color.White)) }
        }
    }
    @Composable fun Gauge(name: String, v: Float, text: String) = Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row { Text(name, color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(text, color = dim, fontSize = 12.sp) }
        Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0xFF2A3748))) { Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(if (v > .9f) Color(0xFFFF6B5E) else accent)) }
    }
    @Composable fun Quality() = Buttons { listOf("low" to tr("Low", "Düşük"), "mid" to tr("Medium", "Orta"), "ultra" to "Ultra").forEach { (k, n) -> Btn(n, SkyFleet.quality(ctx) == k) { LauncherPrefs.setLx(ctx, "sky.q", k) } } }
    @Composable fun Swatches(sel: Int, pick: (Int) -> Unit) = Row(Modifier.padding(top = 8.dp)) { SkyFleet.COLOURS.forEachIndexed { i, c -> Box(Modifier.padding(end = 8.dp).size(24.dp).clip(CircleShape).background(c).border(2.dp, if (i == sel) Color.White else Color.Transparent, CircleShape).clickable { pick(i) }) } }
    @Composable fun Name(v: String, hint: String, set: (String) -> Unit) = Box(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(Color(0xFF101722)).border(1.dp, Color(0xFF34465C), RoundedCornerShape(5.dp)).padding(horizontal = 10.dp, vertical = 9.dp)) {
        if (v.isEmpty()) Text(hint, color = dim, fontSize = 13.sp)
        BasicTextField(v, { set(it.take(24)) }, singleLine = true, textStyle = TextStyle(color = ink, fontSize = 13.sp), cursorBrush = SolidColor(accent), modifier = Modifier.fillMaxWidth())
    }
    fun close() { SkyFleet.panel = -1 }
    // the numbers, read again while the panel is open
    var tick by remember { mutableIntStateOf(0) }; var load by remember { mutableStateOf(0f) }; var net by remember { mutableStateOf("") }
    LaunchedVisible(which) { while (true) { if (which == 3) { load = withContext(Dispatchers.IO) { runCatching { cpuFreqs().average().toFloat() }.getOrDefault(0f) }; net = DeskSky.net() } else delay(2000); tick++ } }
    androidx.activity.compose.BackHandler { close() }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { close() } }.padding(14.dp), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(10.dp)
        Column(Modifier.widthIn(max = 380.dp).fillMaxWidth().heightIn(max = 520.dp).clip(shape).background(Color(0xFF131B27)).border(1.dp, tint.copy(alpha = .7f), shape).pointerInput(Unit) { detectTapGestures { } }) {
            Row(Modifier.fillMaxWidth().background(card).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF4BE08A)))
                Text(if (which == -2) tr("Shuttle control station", "Mekik kontrol istasyonu") else extra?.name ?: SkyFleet.dutyName(which), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 10.dp).weight(1f))
                Box(Modifier.size(42.dp).clickable { close() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 14.dp) }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                tick
                when {
                    which == -2 -> {
                        val n = SatSys.count(); val own = SkyFleet.extras()
                        (0 until SkyFleet.DUTIES).forEach { r ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable { SkyFleet.panel = r }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(if (r < n) SkyFleet.COLOURS[r] else Color(0xFF46546A))); Text(SkyFleet.dutyName(r), color = if (r < n) ink else dim, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp).weight(1f)); PIcon("forward", dim, 12.dp)
                            }
                        }
                        own.forEach { e -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).clickable { SkyFleet.panel = 100 + e.id }.padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (e.on) SkyFleet.COLOURS[e.colour % SkyFleet.COLOURS.size] else Color(0xFF46546A))); Text(e.name, color = if (e.on) ink else dim, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp).weight(1f)); PIcon("forward", dim, 12.dp) } }
                        Text(tr("Satellites with a duty", "Görevli uydular"), color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                        Buttons { (1..SkyFleet.DUTIES).forEach { k -> Btn("$k", n == k) { LauncherPrefs.setLx(ctx, "sky.count", "$k") } } }
                        Text(tr("New satellite", "Yeni uydu"), color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                        var name by remember { mutableStateOf("") }; var col by remember { mutableIntStateOf(5) }
                        Name(name, tr("Name", "Ad")) { name = it }; Swatches(col) { col = it }
                        Buttons { Btn(tr("Launch", "Fırlat"), true, "send") { if (SkyFleet.going == null) { SkyFleet.going = SkyFleet.Going(name.trim(), col); close() } } }
                        Text(tr("Graphics", "Grafik"), color = dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)); Quality()
                    }
                    extra != null -> {
                        var name by remember(extra.id) { mutableStateOf(extra.name) }
                        Name(name, tr("Name", "Ad")) { name = it; if (it.isNotBlank()) SkyFleet.put(ctx, SkyFleet.Extra(extra.id, it, extra.colour, extra.on)) }
                        Swatches(extra.colour) { SkyFleet.put(ctx, SkyFleet.Extra(extra.id, extra.name, it, extra.on)) }
                        Buttons {
                            Btn(if (extra.on) tr("In orbit", "Yörüngede") else tr("Resting", "Dinlenmede"), extra.on) { SkyFleet.put(ctx, SkyFleet.Extra(extra.id, extra.name, extra.colour, !extra.on)) }
                            Btn(tr("Remove", "Kaldır"), icon = "delete") { SkyFleet.panel = -2; SkyFleet.remove(ctx, extra.id) }
                        }
                    }
                    which == 0 -> {
                        Buttons {
                            Btn(tr("Animate the icons", "Simgeleri canlandır"), icon = "play") { close(); SkyFleet.ripple++ }
                            Btn(tr("Apps", "Uygulamalar"), icon = "apps") { close(); LauncherSession.startOpen = true }
                            Btn(tr("Wallpaper", "Duvar kâğıdı"), icon = "image") { close(); DesktopWindows.open("linux:settings:desk", tr("Desktop", "Masaüstü")) }
                        }
                        Switch(tr("Open apps by satellite", "Uygulamaları uydu açsın"), "sky.launch", true); Switch(tr("Neon window frames", "Neon pencere çerçevesi"), "sky.neon", true); Switch(tr("Follow the pointer", "İmleci takip etsin"), "sky.follow", false)
                    }
                    which == 1 -> {
                        val m = SkyFleet.memory(ctx); val f = SkyFleet.freeStorage()
                        Gauge("RAM", 1f - m.availMem / m.totalMem.toFloat().coerceAtLeast(1f), SkyFleet.size(m.totalMem - m.availMem) + " / " + SkyFleet.size(m.totalMem))
                        Gauge(tr("Storage", "Depolama"), 1f - f.first / f.second.toFloat().coerceAtLeast(1f), SkyFleet.size(f.second - f.first) + " / " + SkyFleet.size(f.second))
                        Buttons { Btn(tr("Files", "Dosyalar"), icon = "folder") { close(); openDesktopItem(ctx, "pulse:x:page:filestabs", look) }; Btn(tr("Disk usage", "Disk kullanımı"), icon = "disk") { close(); openDesktopItem(ctx, "pulse:x:linux:disk", look) }; Btn(tr("Task Manager", "Görev Yöneticisi"), icon = "performance") { close(); openDesktopItem(ctx, "pulse:x:page:taskmgr", look) } }
                    }
                    which == 2 -> { Quality(); Switch(tr("Glow and hologram", "Parıltı ve hologram"), "sky.heavy", true); Switch(tr("Night mode", "Gece modu"), "sky.night", true); Switch(tr("Battery saving", "Pil tasarrufu"), "sky.battery", false) }
                    which == 3 -> {
                        val bat = (ctx.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
                        Gauge(tr("Processor speed", "İşlemci hızı"), load, "${(load * 100).toInt()}%"); Row(Modifier.padding(vertical = 6.dp)) { Text(tr("Battery", "Pil"), color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("$bat%", color = dim, fontSize = 12.sp) }
                        Row(Modifier.padding(vertical = 6.dp)) { Text(tr("Network", "Ağ"), color = ink, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(net, color = dim, fontSize = 12.sp) }
                        Buttons { Btn(tr("Monitor", "İzleyici"), icon = "performance") { close(); openDesktopItem(ctx, "pulse:x:linux:sysmon", look) }; Btn(tr("Settings", "Ayarlar"), icon = "settings") { close(); openLinuxSettings(ctx, look) }; Btn(tr("Lock", "Kilitle"), icon = "lock") { close(); LauncherSession.lockOpen = true } }
                    }
                    else -> {
                        remember(tick / 5) { SkyFleet.checks(ctx) }.forEach { c -> Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { PIcon(if (c.ok) "check" else "info", if (c.ok) Color(0xFF4BE08A) else Color(0xFFFFB23E), 16.dp); Text(c.text, color = ink, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp)) } }
                        Buttons {
                            Btn(tr("Assistant", "Asistan"), icon = "chat") { close(); if (!DeskBuddy.on()) LauncherPrefs.setLx(ctx, "buddy.on", true); DeskBuddy.hidden = false; DeskBuddy.chat = true }
                            Btn(tr("Security settings", "Güvenlik ayarları"), icon = "lock") { close(); runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                        }
                    }
                }
            }
        }
    }
}
