package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** The speed limit of the road the person drives on (OpenStreetMap's maxspeed), shown as a road sign with their own speed beside it. */
object SpeedLimit {
    private var lastLat = 0.0; private var lastLon = 0.0; private var lastAt = 0L; private var last = 0

    /** Turkey's limits by kind of road, for a maxspeed written as a zone ("TR:urban") */
    private fun parse(v: String, kind: String): Int = when {
        v.isBlank() -> 0
        v.contains("urban", true) -> 50
        v.contains("rural", true) -> if (kind.startsWith("motorway")) 120 else 90
        v.contains("motorway", true) -> 120
        v.contains("mph") -> ((v.filter { it.isDigit() }.toIntOrNull() ?: 0) * 1.609).toInt()
        else -> v.substringBefore(';').filter { it.isDigit() }.toIntOrNull() ?: 0
    }

    /** the limit here (0: not known); asked again only after 250 m or 40 s */
    suspend fun at(lat: Double, lon: Double, heading: Float?): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (lastAt > 0 && now - lastAt < 40_000 && MapNav.meters(lat, lon, lastLat, lastLon) < 250) return@withContext last
        lastLat = lat; lastLon = lon; lastAt = now
        val q = "[out:json][timeout:10];way(around:25,$lat,$lon)[highway~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|motorway_link|trunk_link|primary_link|secondary_link|living_street|service)$\"];out body geom;"
        val o = runCatching { JSONObject(Overpass.query(q, 15_000)) }.getOrNull() ?: return@withContext last
        val els = o.optJSONArray("elements") ?: return@withContext last
        var best = Double.MAX_VALUE; var lim = 0
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i); val tags = e.optJSONObject("tags") ?: continue; val g = e.optJSONArray("geometry") ?: continue
            for (k in 0 until g.length() - 1) {
                val a = g.getJSONObject(k); val b = g.getJSONObject(k + 1)
                // the road the car is on: close, and running the way the car goes (a crossing street is skipped)
                var d = segDist(lat, lon, a.getDouble("lat"), a.getDouble("lon"), b.getDouble("lat"), b.getDouble("lon"))
                if (heading != null) {
                    val br = Math.toDegrees(Math.atan2(b.getDouble("lon") - a.getDouble("lon"), b.getDouble("lat") - a.getDouble("lat")))
                    val diff = Math.abs(((heading - br) % 180 + 180) % 180); val off = minOf(diff, 180 - diff)
                    if (off > 40) d += 40
                }
                if (d < best) { best = d; val dir = tags.optString("maxspeed:forward").ifBlank { tags.optString("maxspeed") }; lim = parse(dir, tags.optString("highway")) }
            }
        }
        last = lim; lim
    }

    private fun segDist(px: Double, py: Double, ax: Double, ay: Double, bx: Double, by: Double): Double {
        val k = Math.cos(Math.toRadians(px)); val x = (py - ay) * k; val y = px - ax; val dx = (by - ay) * k; val dy = bx - ax
        val t = if (dx == 0.0 && dy == 0.0) 0.0 else ((x * dx + y * dy) / (dx * dx + dy * dy)).coerceIn(0.0, 1.0)
        val ex = x - t * dx; val ey = y - t * dy
        return Math.sqrt(ex * ex + ey * ey) * 111_320.0
    }

    /** the round sign with the limit, and the car's own speed under it (red when over the limit) */
    @Composable
    fun Sign(limit: Int, kmh: Int, modifier: Modifier = Modifier) {
        val over = limit > 0 && kmh > limit + 4
        // going over the limit: two short beeps and a buzz once, again only after slowing down under it
        val ctx = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.runtime.LaunchedEffect(over) {
            if (!over || !ctx.getSharedPreferences("maps", android.content.Context.MODE_PRIVATE).getBoolean("speed_warn", true)) return@LaunchedEffect
            runCatching { android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 80).apply { startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 400); kotlinx.coroutines.delay(600); release() } }
            if (android.os.Build.VERSION.SDK_INT >= 26) runCatching { (ctx.getSystemService(android.os.Vibrator::class.java))?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 120, 90, 120), -1)) }
        }
        Row(modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xE6141414)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (limit > 0) Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(5.dp, Color(0xFFD32F2F), CircleShape), contentAlignment = Alignment.Center) {
                Text("$limit", color = Color(0xFF111111), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$kmh", color = if (over) Color(0xFFFF5252) else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("km/h", color = Color(0xFFBBBBBB), fontSize = 10.sp)
            }
        }
    }
}
