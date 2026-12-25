package com.umutk.pulse.extras.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LaunchedVisible
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.weather.Forecast
import com.umutk.pulse.extras.weather.Sky
import com.umutk.pulse.extras.weather.WeatherApi
import com.umutk.pulse.extras.weather.WeatherAuto
import com.umutk.pulse.extras.weather.WeatherFmt
import com.umutk.pulse.extras.weather.WeatherStore
import com.umutk.pulse.extras.weather.skyOf
import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The weather outside over the wallpaper of a Linux desktop: the light of the hour, sun, moon and stars, clouds driven by the wind, rain, snow, fog, leaves and lightning; and a panel with its numbers. */
internal object DeskWeather {
    fun on() = LauncherPrefs.lxOn("sky.wx", false)
    fun panel() = LauncherPrefs.lxOn("sky.wxPanel", true)
    var now by mutableStateOf<Forecast?>(null)

    /** Reads what Weather keeps; a forecast older than half an hour is asked for again. */
    suspend fun read(c: Context) = withContext(Dispatchers.IO) { val f = WeatherStore.cached(c); if (f == null || System.currentTimeMillis() - f.at > 30 * 60_000L) runCatching { WeatherAuto.fetchNow(c) }; f }?.let { now = it }

    /** Hours into the day of a time such as 2026-01-01T07:31. */
    fun hour(t: String?): Float? = t?.let { WeatherFmt.clock(it) }?.split(':')?.let { p -> if (p.size < 2) null else (p[0].toIntOrNull() ?: return@let null) + (p[1].toIntOrNull() ?: 0) / 60f }

    /** One soft cloud, drawn once and then only moved about. */
    fun puff(seed: Int, dark: Boolean): ImageBitmap { val b = android.graphics.Bitmap.createBitmap(256, 128, android.graphics.Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val r = Random(seed); val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 26) { val x = 34f + r.nextFloat() * 188f; val mid = 1f - abs(x - 128f) / 110f; val rad = 14f + 26f * mid * (.6f + .4f * r.nextFloat()); val y = 92f - rad * (.35f + r.nextFloat() * .9f); val v = if (dark) 70 + r.nextInt(50) else 205 + r.nextInt(50)
            p.shader = android.graphics.RadialGradient(x - rad * .2f, y - rad * .35f, rad * 1.15f, android.graphics.Color.argb(150, v, v, minOf(255, v + 8)), android.graphics.Color.argb(0, v, v, v), android.graphics.Shader.TileMode.CLAMP); c.drawCircle(x, y, rad * 1.15f, p) }
        return b.asImageBitmap() }
}

/** The things that fly behind the floating computer: whatever is in this box is not drawn over its monitor. */
internal fun Modifier.behindComputer(): Modifier = drawWithContent { val r: Rect? = VirtualPc.cover(); if (r == null) drawContent() else clipRect(r.left, r.top, r.right, r.bottom, ClipOp.Difference) { this@drawWithContent.drawContent() } }

/** The sky over the wallpaper, under the icons. It rests while a window covers the desktop. */
@Composable
internal fun DeskWeatherLayer(look: String) {
    if (!DeskWeather.on()) return
    val ctx = LocalContext.current; LaunchedVisible(Unit) { while (true) { DeskWeather.read(ctx); delay(if (DeskWeather.now == null) 20_000L else 10 * 60_000L) } }
    val f = DeskWeather.now ?: return; val sky = skyOf(f.code); val level = SpaceKit.level(ctx); val dark = sky == Sky.STORM || sky == Sky.RAIN
    val clouds = remember(dark) { List(3) { DeskWeather.puff(7 + it * 13, dark) } }; val seeds = remember { FloatArray(720) { Random(it * 31 + 5).nextFloat() } }; val bolt = remember { Path() }; val moon = remember { ((WeatherFmt.moonAge() / 29.53) % 1.0).toFloat() }
    var t by remember { mutableFloatStateOf(0f) }; var hour by remember { mutableFloatStateOf(12f) }
    val covered = LauncherSession.startOpen || DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) }
    LaunchedVisible(Unit) { while (true) { val c = java.util.Calendar.getInstance(); hour = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f; delay(60_000) } }
    val still = sky == Sky.CLEAR && f.wind < 30
    LaunchedVisible(covered, still) { if (covered) return@LaunchedVisible; var last = withFrameNanos { it }; while (true) { delay((if (still) 200L else SpaceKit.gap(ctx, level) - 6).coerceAtLeast(1)); val n = withFrameNanos { it }; t = (t + ((n - last) / 1e9f).coerceAtMost(.25f)) % 3600f; last = n } }
    val d = f.days.firstOrNull(); val rise = DeskWeather.hour(d?.sunrise) ?: 6.5f; val set = (DeskWeather.hour(d?.sunset) ?: 18.5f).coerceAtLeast(rise + .5f)
    Canvas(Modifier.fillMaxSize()) { val w = size.width; val h = size.height; val u = size.minDimension / 400f
        // how much of the day it is: 0 night, 1 day; and how near the sun is to the ground
        val day = ((hour - rise + .6f) / 1.2f).coerceIn(0f, 1f) * ((set + .6f - hour) / 1.2f).coerceIn(0f, 1f); val low = (1f - abs(hour - rise) / 1.3f).coerceAtLeast(0f) + (1f - abs(hour - set) / 1.3f).coerceAtLeast(0f); val veil = (f.cloud / 100f).coerceIn(0f, 1f); val wind = (f.wind.toFloat() / 30f).coerceIn(.08f, 2.2f); val way = if (f.windDir in 1..179) -1f else 1f
        if (day < 1f) drawRect(Color(0xFF00030C), alpha = .50f * (1f - day))
        if (low > 0f) drawRect(Brush.verticalGradient(listOf(Color(0x001B2350), Color(0x66B0483A), Color(0x99FF9A3C)), h * .15f, h), alpha = low * (1f - veil * .6f))
        if (day > 0f && veil > .5f) drawRect(Color(0xFF39424E), alpha = .22f * veil * day)
        if (day < .9f && veil < .85f) for (i in 0 until if (level == 0) 40 else 90) { val a = (1f - day) * (1f - veil) * (.35f + .65f * abs(sin(t * (.4f + seeds[i]) + i))); drawCircle(Color.White, (.6f + seeds[i + 90] * 1.1f) * u, Offset(seeds[i + 180] * w, seeds[i + 270] * h * .75f), a) }
        if (day > .05f && sky != Sky.STORM && sky != Sky.RAIN) { val k = ((hour - rise) / (set - rise)).coerceIn(0f, 1f); val c = Offset(w * (.08f + .84f * k), h * (.62f - .50f * sin(k * PI.toFloat()))); val a = day * (1f - veil * .75f); val warm = if (low > .3f) Color(0xFFFF9A3C) else Color(0xFFFFE7A0); val r = 26f * u
            drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = .55f * a), warm.copy(alpha = 0f)), c, r * 6f), r * 6f, c); drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = a), warm.copy(alpha = a)), c, r), r, c) }
        if (day < .5f && veil < .9f) { val c = Offset(w * .80f, h * .17f); val r = 20f * u; val a = (1f - day * 2f) * (1f - veil * .7f); drawCircle(Brush.radialGradient(listOf(Color(0x55CFE0FF), Color(0x00CFE0FF)), c, r * 4f), r * 4f, c, a); drawCircle(Color(0xFF39404E), r, c, a * .6f)
            // the lit part: half a disc, and half an ellipse that takes from it or adds to it
            val p = Path().apply { moveTo(c.x, c.y - r); val s = if (moon < .5f) 1f else -1f; val b = cos(moon * 2f * PI.toFloat()) * s; for (i in 0..18) { val q = -PI.toFloat() / 2 + PI.toFloat() * i / 18; lineTo(c.x + s * cos(q) * r, c.y + sin(q) * r) }; for (i in 18 downTo 0) { val q = -PI.toFloat() / 2 + PI.toFloat() * i / 18; lineTo(c.x + b * cos(q) * r, c.y + sin(q) * r) }; close() }; drawPath(p, Color(0xFFF2F0E4), a) }
        val n = when (sky) { Sky.CLEAR -> if (veil > .2f) 2 else 0; Sky.PARTLY -> 4; Sky.FOG -> 3; else -> 8 }.let { if (level == 0) (it + 1) / 2 else it }
        for (i in 0 until n) { val s = (1.1f + seeds[i + 300] * 1.3f) * u * 190f; val x = ((seeds[i + 310] + way * t * wind * .010f * (.6f + seeds[i + 320])) % 1f).let { if (it < 0) it + 1f else it } * (w + s * 2) - s; val y = h * (.02f + seeds[i + 330] * .24f); val g = if (day < .5f) .45f else .85f
            drawImage(clouds[i % 3], dstOffset = IntOffset((x - s / 2).toInt(), y.toInt()), dstSize = IntSize(s.toInt().coerceAtLeast(1), (s / 2).toInt().coerceAtLeast(1)), alpha = g) }
        if (sky == Sky.FOG) for (i in 0 until 5) { val y = h * (.30f + i * .15f); val x = sin(t * .05f * (1 + i % 3) + i * 2f) * w * .12f; drawRect(Brush.verticalGradient(listOf(Color(0x00C9D2DA), Color(0x55C9D2DA), Color(0x00C9D2DA)), y - h * .13f, y + h * .13f), Offset(x - w * .15f, y - h * .13f), Size(w * 1.3f, h * .26f)) }
        val drops = when (sky) { Sky.DRIZZLE -> 60; Sky.RAIN -> 170; Sky.STORM -> 220; else -> 0 }.let { if (level == 0) it / 3 else it }
        if (drops > 0) { val lean = way * wind * .16f; val c = Color(0xFFBFD6EE); for (i in 0 until drops) { val z = .5f + seeds[i % 360] * .5f; val v = (t * (1.1f + z) + seeds[i + 200]) % 1f; val len = (if (sky == Sky.DRIZZLE) 9f else 19f) * z * u; val y = v * (h + len) - len; val x = ((seeds[i + 400] + lean * v * .5f + 1f) % 1f) * w; drawLine(c, Offset(x, y), Offset(x + lean * len, y + len), z * 1.3f * u, StrokeCap.Round, alpha = .20f + .38f * z) }
            // where they fall: rings on the lower edge
            for (i in 0 until drops / 6) { val q = (t * 1.7f + seeds[i + 40]) % 1f; val k = floor(t * 1.7f + seeds[i + 40]).toInt(); val x = seeds[(i * 7 + k * 13) % 720] * w; val y = h * (.90f + .09f * seeds[(i * 5 + k * 3) % 720]); drawOval(c, Offset(x - 9f * u * q, y - 2.4f * u * q), Size(18f * u * q, 4.8f * u * q), alpha = .45f * (1f - q), style = Stroke(1f * u)) } }
        if (sky == Sky.SNOW) for (i in 0 until if (level == 0) 45 else 130) { val z = .4f + seeds[i] * .6f; val v = (t * (.05f + .07f * z) + seeds[i + 200]) % 1f; val x = ((seeds[i + 400] + sin(t * .6f * z + i) * .012f + way * wind * v * .12f + 1f) % 1f) * w; drawCircle(Color.White, z * 3f * u, Offset(x, v * h), .35f + .5f * z) }
        if (f.wind > 28 && drops == 0 && sky != Sky.SNOW) for (i in 0 until if (level == 0) 6 else 16) { val v = (t * (.10f + .07f * seeds[i]) * wind + seeds[i + 50]) % 1f; val x = (if (way > 0) v else 1f - v) * (w + 40f * u) - 20f * u; val y = h * (.35f + .6f * seeds[i + 60]) + sin(t * 2f + i) * 18f * u; rotate(t * 160f * (seeds[i] + .4f) + i * 40f, Offset(x, y)) { drawOval(if (i % 3 == 0) Color(0xFFB8742E) else if (i % 3 == 1) Color(0xFF8A9A3A) else Color(0xFFCF9A3E), Offset(x - 6f * u, y - 2.6f * u), Size(12f * u, 5.2f * u), alpha = .85f) } }
        if (sky == Sky.STORM) { val k = floor(t / 7f).toInt(); val q = t - k * 7f - seeds[k * 11 % 720] * 3f; val a = if (q in 0f..(.10f)) 1f else if (q in .16f..(.45f)) (.45f - q) * 3.2f else 0f
            if (a > 0f) { drawRect(Color(0xFFDCE6FF), alpha = .30f * a); val x0 = w * (.15f + .7f * seeds[k * 17 % 720]); bolt.reset(); bolt.moveTo(x0, h * .08f); var x = x0; for (i in 1..9) { x += (seeds[(k * 23 + i * 7) % 720] - .5f) * 46f * u; bolt.lineTo(x, h * (.08f + .06f * i)) }; drawPath(bolt, Color(0x886F9BFF), a, Stroke(9f * u, cap = StrokeCap.Round)); drawPath(bolt, Color.White, a, Stroke(2.6f * u, cap = StrokeCap.Round)) } }
    }
}

/** The numbers of the weather on a black pane with a thin glow; dragged about, a tap opens Weather. It steps aside while windows are open. */
@Composable
internal fun DeskWeatherPanel(look: String) {
    if (!DeskWeather.on() || !DeskWeather.panel() || LauncherSession.startOpen || DesktopWindows.list.any { !it.min && it.start != "win:pc" && LinuxDesk.shows(it, look) }) return
    val f = DeskWeather.now ?: return; val ctx = LocalContext.current; val glow = SatSys.colour() ?: Color(0xFF2E9BFF); val fahr = WeatherStore.units(ctx) == "f"; val d = f.days.firstOrNull(); val dim = Color(0xFF93A4B8)
    BoxWithConstraints(Modifier.fillMaxSize()) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val den = androidx.compose.ui.platform.LocalDensity.current.density
        var x by remember(w) { mutableFloatStateOf(LauncherPrefs.lxStr("sky.wxX", ".52").toFloatOrNull() ?: .52f) }; var y by remember(h) { mutableFloatStateOf(LauncherPrefs.lxStr("sky.wxY", ".10").toFloatOrNull() ?: .10f) }
        Column(Modifier.offset { IntOffset((x * w).toInt().coerceIn(0, (w - 206 * den).toInt().coerceAtLeast(0)), (y * h).toInt().coerceIn(0, (h - 200 * den).toInt().coerceAtLeast(0))) }.width(206.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xD9050709)).border(1.dp, Brush.linearGradient(listOf(glow, glow.copy(alpha = .15f), glow)), RoundedCornerShape(10.dp))
            .pointerInput(w, h) { detectDragGestures(onDragEnd = { LauncherPrefs.setLx(ctx, "sky.wxX", x); LauncherPrefs.setLx(ctx, "sky.wxY", y) }) { c, p -> c.consume(); x = (x + p.x / w).coerceIn(0f, (1f - 206 * den / w).coerceAtLeast(0f)); y = (y + p.y / h).coerceIn(0f, .85f) } }
            .clickable { openDesktopItem(ctx, "pulse:x:weather", look) }.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { com.umutk.pulse.extras.weather.WeatherGlyph(f.code, 38.dp, day = f.isDay); Column(Modifier.padding(start = 9.dp)) { Text(WeatherFmt.temp(f.temp, fahr), color = Color.White, fontSize = 26.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold); Text(WeatherApi.condition(f.code), color = glow, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
            Text(f.place, color = dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp, bottom = 3.dp))
            @Composable fun Line(name: String, v: String) = Row(Modifier.fillMaxWidth().padding(vertical = 1.5.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(name, color = dim, fontSize = 11.5.sp); Text(v, color = Color.White, fontSize = 11.5.sp) }
            Line(tr("Feels like", "Hissedilen"), WeatherFmt.temp(f.feels, fahr)); Line(tr("Rain", "Yağmur"), "%" + (f.hours.firstOrNull()?.rain ?: d?.rain ?: 0)); Line(tr("Humidity", "Nem"), "%" + f.humidity)
            Line(tr("Wind", "Rüzgâr"), WeatherFmt.wind(f.wind, fahr) + " " + WeatherFmt.compass(f.windDir)); Line(tr("Clouds", "Bulut"), "%" + f.cloud)
            if (d != null) Line(tr("Sun", "Güneş"), WeatherFmt.clock(d.sunrise) + " – " + WeatherFmt.clock(d.sunset)); Line(tr("Updated", "Güncelleme"), java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(f.at)) } }
}
