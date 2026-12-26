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

    /** The forecast (or, for a look at it, a sky the person chose) at [hour] as what the drawing needs. */
    fun wx(f: Forecast, hour: Float): Wx {
        val pick = LauncherPrefs.lxStr("sky.wxShow", "live")
        val sky = when (pick) { "clear" -> Sky.CLEAR; "cloud" -> Sky.CLOUD; "rain", "bow" -> Sky.RAIN; "storm" -> Sky.STORM; "snow" -> Sky.SNOW; "fog" -> Sky.FOG; else -> skyOf(f.code) }; val live = pick == "live"
        val d = f.days.firstOrNull(); val rise = hour(d?.sunrise) ?: 6.5f; val set = (hour(d?.sunset) ?: 18.5f).coerceAtLeast(rise + .5f)
        val day = ((hour - rise + .6f) / 1.2f).coerceIn(0f, 1f) * ((set + .6f - hour) / 1.2f).coerceIn(0f, 1f); val low = ((1f - abs(hour - rise) / 1.3f).coerceAtLeast(0f) + (1f - abs(hour - set) / 1.3f).coerceAtLeast(0f)).coerceAtMost(1f)
        val k = ((hour - rise) / (set - rise)).coerceIn(0f, 1f)
        val cover = (if (live) f.cloud / 100f else when (sky) { Sky.CLEAR -> .05f; Sky.CLOUD -> .85f; else -> .7f }).let { c -> when (sky) { Sky.CLEAR -> c.coerceAtMost(.25f); Sky.PARTLY -> c.coerceIn(.35f, .6f); Sky.CLOUD -> c.coerceAtLeast(.7f); Sky.STORM -> 1f; Sky.RAIN -> if (pick == "bow") .45f else c.coerceAtLeast(.7f); Sky.FOG -> .4f; else -> c.coerceAtLeast(.6f) } }
        val wind = (f.wind.toFloat() / 30f).coerceIn(.15f, 2.4f) * if (f.windDir in 1..179) -1f else 1f
        val rain = when (sky) { Sky.DRIZZLE -> .35f; Sky.RAIN -> if (pick == "bow") .3f else if (f.code in intArrayOf(65, 67, 82)) 1f else .75f; Sky.STORM -> 1f; else -> 0f }
        val bow = when { pick == "bow" -> 1f; !live || day < .5f || low > .7f -> 0f; f.code in 80..81 || sky == Sky.DRIZZLE && f.cloud < 80 -> .8f; else -> 0f }
        fun has(k: String) = LauncherPrefs.lxOn("wx.$k", true)
        return Wx(day, low, if (has("cloud")) cover else 0f, if (has("moon")) ((WeatherFmt.moonAge() / 29.53) % 1.0).toFloat() else -1f, if (has("rain")) rain else 0f, if (sky == Sky.SNOW && has("rain")) (if (f.code in intArrayOf(75, 86) || !live) .9f else .6f) else 0f, if (sky == Sky.FOG && has("fog")) 1f else 0f, if (has("wind")) wind else .02f,
            if (has("sun")) .08f + .84f * k else -9f, .62f - .50f * sin(k * PI.toFloat()), if (!has("bolt")) 0f else if (sky == Sky.STORM) 1f else if (sky == Sky.RAIN && pick != "bow") .35f else 0f, if (has("wind") && live && f.wind > 28 && rain == 0f && sky != Sky.SNOW) 1f else 0f, bow)
    }
}

/** The weather for a drawing, kept up to date while it is seen; null when it is off or not known yet. */
@Composable
internal fun rememberWx(): Wx? {
    if (!DeskWeather.on()) return null
    val ctx = LocalContext.current; var hour by remember { mutableFloatStateOf(12f) }
    LaunchedVisible(Unit) { while (true) { DeskWeather.read(ctx); delay(if (DeskWeather.now == null) 20_000L else 10 * 60_000L) } }
    LaunchedVisible(Unit) { while (true) { val c = java.util.Calendar.getInstance(); hour = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f; delay(60_000) } }
    return DeskWeather.now?.let { DeskWeather.wx(it, hour) }
}

/** Whether something covers the whole desktop: what lives on it rests then. */
@Composable
internal fun deskCovered(look: String) = LauncherSession.startOpen || DesktopWindows.list.any { it.max && !it.min && LinuxDesk.shows(it, look) }

/** The things that fly behind the floating computer: whatever is in this box is not drawn over its monitor. */
internal fun Modifier.behindComputer(): Modifier = drawWithContent { val r: Rect? = VirtualPc.cover(); if (r == null) drawContent() else clipRect(r.left, r.top, r.right, r.bottom, ClipOp.Difference) { this@drawWithContent.drawContent() } }

/** The sky over the wallpaper, under the icons. Space draws its weather itself. */
@Composable
internal fun DeskWeatherLayer(look: String) {
    if (SpaceKit.wall()) return
    val wx = rememberWx() ?: return; val ctx = LocalContext.current; val level = SpaceKit.level(ctx)
    val stage = remember(level) { SkyStage(ctx.applicationContext, false, level, Color.White) }
    androidx.compose.runtime.SideEffect { stage.wx = wx }
    GlView(stage, Modifier.fillMaxSize(), false, deskCovered(look))
}

/** The temperature, standing in the sky with nothing round it; dragged about, a tap opens Weather. It steps aside while windows are open. */
@Composable
internal fun DeskWeatherPanel(look: String) {
    if (!DeskWeather.on() || !DeskWeather.panel() || LauncherSession.startOpen || DesktopWindows.list.any { !it.min && it.start != "win:pc" && LinuxDesk.shows(it, look) }) return
    val f = DeskWeather.now ?: return; val ctx = LocalContext.current; val fahr = WeatherStore.units(ctx) == "f"; val d = f.days.firstOrNull()
    val soft = androidx.compose.ui.graphics.Shadow(Color(0xB3000814), Offset(0f, 3f), 14f); val style = androidx.compose.ui.text.TextStyle(color = Color.White, shadow = soft)
    BoxWithConstraints(Modifier.fillMaxSize()) { val w = constraints.maxWidth.toFloat(); val h = constraints.maxHeight.toFloat(); val den = androidx.compose.ui.platform.LocalDensity.current.density
        var x by remember(w) { mutableFloatStateOf(LauncherPrefs.lxStr("sky.wxX", ".52").toFloatOrNull() ?: .52f) }; var y by remember(h) { mutableFloatStateOf(LauncherPrefs.lxStr("sky.wxY", ".10").toFloatOrNull() ?: .10f) }
        Column(Modifier.offset { IntOffset((x * w).toInt().coerceIn(0, (w - 170 * den).toInt().coerceAtLeast(0)), (y * h).toInt().coerceIn(0, (h - 120 * den).toInt().coerceAtLeast(0))) }.width(170.dp)
            .pointerInput(w, h) { detectDragGestures(onDragEnd = { LauncherPrefs.setLx(ctx, "sky.wxX", x); LauncherPrefs.setLx(ctx, "sky.wxY", y) }) { c, p -> c.consume(); x = (x + p.x / w).coerceIn(0f, (1f - 170 * den / w).coerceAtLeast(0f)); y = (y + p.y / h).coerceIn(0f, .85f) } }
            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { openDesktopItem(ctx, "pulse:x:weather", look) }) {
            Text(WeatherFmt.temp(f.temp, fahr), style = style, fontSize = 46.sp, lineHeight = 50.sp, fontWeight = FontWeight.Light, maxLines = 1)
            Text(WeatherApi.condition(f.code), style = style, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(f.place + (d?.let { "  ↑" + WeatherFmt.temp(it.max, fahr) + " ↓" + WeatherFmt.temp(it.min, fahr) } ?: ""), style = style, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp)) } }
}
