package com.umutk.pulse.extras.maps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs

/**
 * The air where the map is: the European air quality index, fine dust and the pollen in the air now (Open-Meteo, from the
 * Copernicus atmosphere service; pollen is given for Europe, which covers all but the far east of Turkey).
 */
object MapAir {
    class Air(val aqi: Int, val pm25: Double, val pm10: Double, val pollen: List<Pair<String, Double>>)
    private var last: Air? = null; private var at = 0L; private var lLat = 0.0; private var lLon = 0.0

    private fun get(url: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 15000
        return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
    }

    suspend fun load(lat: Double, lon: Double): Air? {
        last?.let { if (System.currentTimeMillis() - at < 20 * 60_000 && abs(lat - lLat) < .08 && abs(lon - lLon) < .1) return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val o = get("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.3f&longitude=%.3f&current=european_aqi,pm2_5,pm10,grass_pollen,birch_pollen,olive_pollen,alder_pollen,mugwort_pollen,ragweed_pollen"
                    .format(Locale.US, lat, lon)).getJSONObject("current")
                fun d(k: String) = o.optDouble(k, Double.NaN)
                val names = listOf("grass_pollen" to tr("Grass", "Çimen"), "birch_pollen" to tr("Birch", "Huş"), "olive_pollen" to tr("Olive", "Zeytin"),
                    "alder_pollen" to tr("Alder", "Kızılağaç"), "mugwort_pollen" to tr("Mugwort", "Pelin"), "ragweed_pollen" to tr("Ragweed", "Ambrosia"))
                Air(o.optInt("european_aqi", -1), d("pm2_5"), d("pm10"), names.mapNotNull { (k, n) -> d(k).takeIf { !it.isNaN() && it >= 1 }?.let { n to it } }.sortedByDescending { it.second })
            }.getOrNull()?.also { last = it; at = System.currentTimeMillis(); lLat = lat; lLon = lon }
        }
    }

    private fun level(aqi: Int) = when {
        aqi < 0 -> tr("unknown", "bilinmiyor") to Color(0xFF9E9E9E)
        aqi <= 20 -> tr("Good", "İyi") to Color(0xFF2E9D4A)
        aqi <= 40 -> tr("Fair", "Makul") to Color(0xFF7CB342)
        aqi <= 60 -> tr("Moderate", "Orta") to Color(0xFFF2B705)
        aqi <= 80 -> tr("Poor", "Kötü") to Color(0xFFF08C00)
        aqi <= 100 -> tr("Very poor", "Çok kötü") to Color(0xFFD32F2F)
        else -> tr("Extremely poor", "Son derece kötü") to Color(0xFF7B1FA2)
    }
    private fun pollenWord(g: Double) = when { g < 10 -> tr("low", "az"); g < 50 -> tr("medium", "orta"); g < 200 -> tr("high", "yüksek"); else -> tr("very high", "çok yüksek") }

    @Composable
    fun Card(lat: Double, lon: Double, glass: Color, ink: Color, modifier: Modifier = Modifier) {
        var a by remember { mutableStateOf<Air?>(null) }
        LaunchedEffect((lat * 20).toInt(), (lon * 20).toInt()) { a = load(lat, lon) }
        val v = a ?: return
        val (word, col) = level(v.aqi)
        Column(modifier.clip(RoundedCornerShape(16.dp)).background(glass).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(10.dp).clip(CircleShape)) { drawCircle(col) }
                Text(tr("Air ", "Hava kalitesi ") + (if (v.aqi >= 0) "${v.aqi} · " else "") + word, color = ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
            }
            if (!v.pm25.isNaN()) Text("PM2.5 %.0f · PM10 %.0f µg/m³".format(Locale.US, v.pm25, v.pm10), color = ink.copy(alpha = .7f), fontSize = 11.sp)
            Text(if (v.pollen.isEmpty()) tr("Pollen: little", "Polen: az") else tr("Pollen: ", "Polen: ") + v.pollen.take(3).joinToString(", ") { "${it.first} ${pollenWord(it.second)}" },
                color = ink.copy(alpha = .7f), fontSize = 11.sp)
        }
    }
}

/** The ups and downs of a walking or cycling route: heights along it from Open-Meteo's elevation service (Copernicus 90 m). */
object RouteHeights {
    class Profile(val h: List<Double>, val up: Double, val down: Double, val min: Double, val max: Double)
    private val cache = HashMap<String, Profile>()

    suspend fun load(r: Route): Profile? = withContext(Dispatchers.IO) {
        if (r.coords.size < 2) return@withContext null
        val key = "%.4f,%.4f,%d".format(Locale.US, r.coords.last()[1], r.coords.last()[0], r.coords.size)
        cache[key]?.let { return@withContext it }
        // up to 100 points evenly along the path
        val cum = DoubleArray(r.coords.size); for (i in 1 until r.coords.size) cum[i] = cum[i - 1] + MapNav.meters(r.coords[i - 1][1], r.coords[i - 1][0], r.coords[i][1], r.coords[i][0])
        val n = 100.coerceAtMost(maxOf(2, (cum.last() / 20).toInt())); var j = 0
        val pts = (0 until n).map { k -> val d = cum.last() * k / (n - 1); while (j < cum.size - 2 && cum[j + 1] < d) j++; r.coords[j] }
        runCatching {
            val c = URL("https://api.open-meteo.com/v1/elevation?latitude=" + pts.joinToString(",") { "%.5f".format(Locale.US, it[1]) } +
                "&longitude=" + pts.joinToString(",") { "%.5f".format(Locale.US, it[0]) }).openConnection() as HttpURLConnection
            c.connectTimeout = 10000; c.readTimeout = 15000
            val a = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONArray("elevation")
            val h = (0 until a.length()).map { a.getDouble(it) }
            var up = 0.0; var down = 0.0
            for (i in 1 until h.size) { val d = h[i] - h[i - 1]; if (d > 0) up += d else down -= d }
            Profile(h, up, down, h.min(), h.max())
        }.getOrNull()?.also { if (cache.size > 20) cache.clear(); cache[key] = it }
    }

    @Composable
    fun Card(r: Route, ink: Color, accent: Color) {
        if (r.profile != "foot" && r.profile != "bike") return
        var p by remember(r) { mutableStateOf<Profile?>(null) }
        LaunchedEffect(r) { p = load(r) }
        val v = p ?: return
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tr("↑ %.0f m  ↓ %.0f m  · highest %.0f m", "↑ %.0f m  ↓ %.0f m  · en yüksek %.0f m").format(Locale.US, v.up, v.down, v.max), color = ink.copy(alpha = .8f), fontSize = 12.sp)
            Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                val span = (v.max - v.min).coerceAtLeast(10.0)
                fun pt(i: Int) = Offset(size.width * i / (v.h.size - 1), (size.height * (1 - (v.h[i] - v.min) / span)).toFloat().coerceIn(2f, size.height - 1f))
                val line = Path().apply { moveTo(pt(0).x, pt(0).y); for (i in 1 until v.h.size) lineTo(pt(i).x, pt(i).y) }
                val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = .35f), accent.copy(alpha = .03f))))
                drawPath(line, accent, style = Stroke(2.dp.toPx()))
            }
        }
    }
}
