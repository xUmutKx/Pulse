package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The weather where the map looks, falling over it: rain streaks when it rains there, flakes when it snows, a flash now and then in a
 * thunderstorm and a light veil in fog. It reads the current weather for the middle of the view from Open-Meteo (no key), again when
 * the map has moved far or the reading is ten minutes old.
 */
object MapSky {
    enum class Kind { NONE, DRIZZLE, RAIN, SNOW, STORM, FOG }
    /** [wind] is the lean of the rain; the rest is for the street: clouds low, middle and high (0 to 1), the wind and where it comes from, how far one sees and the snow lying, in metres. */
    class Now(val kind: Kind, val power: Float, val wind: Float, val low: Float = 0f, val mid: Float = 0f, val high: Float = 0f, val windKmh: Float = 0f, val windFrom: Double = 0.0, val sight: Float = 0f, val snowDepth: Float = 0f, val warmth: Float = Float.NaN)

    private var lastLat = 0.0; private var lastLon = 0.0; private var lastAt = 0L; private var last: Now? = null

    /** The weather now at that place, cached for ten minutes and about eight kilometres. */
    suspend fun at(lat: Double, lon: Double): Now? {
        val cached = last
        if (cached != null && System.currentTimeMillis() - lastAt < 10 * 60_000 &&
            abs(lat - lastLat) * 111.0 < 8 && abs(lon - lastLon) * 111.0 * cos(Math.toRadians(lat)) < 8) return cached
        val now = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL("https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&current=temperature_2m,weather_code,precipitation,rain,snowfall,wind_speed_10m,wind_direction_10m,cloud_cover_low,cloud_cover_mid,cloud_cover_high,visibility,snow_depth"
                    .format(java.util.Locale.US, lat, lon)).openConnection() as HttpURLConnection
                c.connectTimeout = 10000; c.readTimeout = 15000
                val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
                val code = o.optInt("weather_code", 0)
                val mm = o.optDouble("precipitation", 0.0).let { if (it.isNaN()) 0.0 else it }
                val snow = o.optDouble("snowfall", 0.0).let { if (it.isNaN()) 0.0 else it }
                val kind = when (code) {
                    45, 48 -> Kind.FOG
                    in 51..57 -> Kind.DRIZZLE
                    in 61..67, in 80..82 -> if (snow > 0.05) Kind.SNOW else Kind.RAIN
                    in 71..77, 85, 86 -> Kind.SNOW
                    in 95..99 -> Kind.STORM
                    else -> if (snow > 0.05) Kind.SNOW else if (mm > 0.1) Kind.RAIN else Kind.NONE
                }
                // how hard: the code's own level (slight, moderate, heavy), then the measured amount
                val lvl = when (code) { 51, 56, 61, 66, 71, 80, 85 -> 0.35f; 53, 63, 73, 81 -> 0.65f; 55, 57, 65, 67, 75, 82, 86, 96, 99 -> 1f; 77 -> 0.3f; 95 -> 0.8f; else -> 0.5f }
                val power = maxOf(lvl, ((mm + snow) / 6.0).toFloat()).coerceIn(0.25f, 1f)
                // the wind leans the rain: from its direction, scaled by its speed
                val ws = o.optDouble("wind_speed_10m", 0.0).toFloat(); val wd = o.optDouble("wind_direction_10m", 0.0)
                val lean = (-sin(Math.toRadians(wd)) * (ws / 40.0)).toFloat().coerceIn(-0.6f, 0.6f)
                fun num(k: String) = o.optDouble(k, 0.0).let { if (it.isNaN()) 0f else it.toFloat() }
                Now(kind, power, lean, num("cloud_cover_low") / 100, num("cloud_cover_mid") / 100, num("cloud_cover_high") / 100, ws, wd, num("visibility"), num("snow_depth"), o.optDouble("temperature_2m", Double.NaN).toFloat())
            }.getOrNull()
        } ?: return last
        last = now; lastAt = System.currentTimeMillis(); lastLat = lat; lastLon = lon
        return now
    }

    private class Drop(var x: Float, var y: Float, var speed: Float, var size: Float, var phase: Float)

    /** Falling rain or snow over the map. It takes no touches: the map under it works as before. */
    @Composable
    fun Overlay(now: Now?, dark: Boolean, modifier: Modifier = Modifier.fillMaxSize()) {
        val kind = now?.kind ?: Kind.NONE
        if (kind == Kind.NONE) return
        val rnd = remember { Random(7) }
        val drops = remember(kind) {
            val n = when (kind) { Kind.SNOW -> 110; Kind.DRIZZLE -> 90; Kind.FOG -> 0; else -> 160 }
            List((n * (now?.power ?: 0.5f)).toInt().coerceAtLeast(if (kind == Kind.FOG) 0 else 30)) {
                Drop(rnd.nextFloat(), rnd.nextFloat(), 0.7f + rnd.nextFloat() * 0.6f, 0.6f + rnd.nextFloat() * 0.8f, rnd.nextFloat() * 6.28f)
            }
        }
        var tick by remember { mutableLongStateOf(0L) }
        var flash by remember { mutableStateOf(0f) }
        LaunchedEffect(kind) {
            var prev = 0L
            while (true) withFrameNanos { t ->
                val dt = if (prev == 0L) 0f else ((t - prev) / 1e9f).coerceAtMost(0.05f); prev = t
                val wind = now?.wind ?: 0f
                for (d in drops) {
                    when (kind) {
                        Kind.SNOW -> { d.y += dt * 0.07f * d.speed; d.x += dt * (0.02f * sin(d.phase + t / 1e9f * 1.3f) + wind * 0.05f) }
                        Kind.DRIZZLE -> { d.y += dt * 0.55f * d.speed; d.x += dt * wind * 0.25f }
                        else -> { d.y += dt * 1.1f * d.speed; d.x += dt * wind * 0.5f }
                    }
                    if (d.y > 1.05f) { d.y = -0.05f; d.x = rnd.nextFloat() }
                    if (d.x > 1.05f) d.x -= 1.1f else if (d.x < -0.05f) d.x += 1.1f
                }
                if (kind == Kind.STORM) { flash = (flash - dt * 2.5f).coerceAtLeast(0f); if (rnd.nextFloat() < dt * 0.12f) flash = 1f }
                tick = t
            }
        }
        val streak = if (dark) Color(0x88B8C8DC) else Color(0x995A7088)
        val flake = if (dark) Color(0xDDF4F7FB) else Color(0xEEFFFFFF)
        val flakeEdge = Color(0x33000000)
        Canvas(modifier) {
            tick   // read so every frame draws again
            val w = size.width; val h = size.height; val u = density
            when (kind) {
                Kind.FOG -> drawRect(if (dark) Color(0x33A0A8B0) else Color(0x55E8ECEF))
                Kind.SNOW -> for (d in drops) {
                    val r = (1.6f + 2.4f * d.size) * u
                    drawCircle(flakeEdge, r + 0.6f * u, Offset(d.x * w, d.y * h)); drawCircle(flake, r, Offset(d.x * w, d.y * h))
                }
                else -> {
                    val lean = (now?.wind ?: 0f) * 0.45f
                    val len = (if (kind == Kind.DRIZZLE) 7f else 16f) * u
                    for (d in drops) {
                        val x = d.x * w; val y = d.y * h; val l = len * d.size
                        drawLine(streak, Offset(x, y), Offset(x + l * lean, y + l), strokeWidth = (if (kind == Kind.DRIZZLE) 1f else 1.4f) * u, cap = StrokeCap.Round)
                    }
                    if (kind == Kind.STORM && flash > 0f) drawRect(Color.White.copy(alpha = 0.35f * flash))
                }
            }
        }
    }
}
