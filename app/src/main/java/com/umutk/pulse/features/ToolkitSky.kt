package com.umutk.pulse.features

import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.positionChanged
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.InfoRows
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PField
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// ---------------------------------------------------------------- shared bits

private fun rad(d: Double) = d * PI / 180.0
private fun deg(r: Double) = r * 180.0 / PI

private fun httpGet(u: String, timeout: Int = 12000): String {
    val c = URL(u).openConnection() as HttpURLConnection
    c.connectTimeout = timeout; c.readTimeout = timeout
    c.setRequestProperty("User-Agent", "PulseToolkit/1.0 (Android)")
    return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
}

/** A cached download: read again only when older than [maxAgeMs]. */
private fun cached(c: Context, name: String, maxAgeMs: Long, url: String): String? {
    val f = File(File(c.filesDir, "toolkit_cache").apply { mkdirs() }, name)
    if (f.exists() && System.currentTimeMillis() - f.lastModified() < maxAgeMs) return runCatching { f.readText() }.getOrNull()
    return runCatching { httpGet(url, 20000).also { f.writeText(it) } }.getOrElse { if (f.exists()) f.readText() else null }
}

private fun hasLoc(c: Context) = androidx.core.content.ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
    androidx.core.content.ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun lastLoc(c: Context): Location? {
    if (!hasLoc(c)) return null
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
}

/** The phone's place while the tool is open (GPS when it can), null without the permission or a fix. */
@SuppressLint("MissingPermission")
@Composable
private fun rememberLocation(gps: Boolean = true): Location? {
    val c = LocalContext.current
    // at once: the last known fix, else the place picked in Weather; a real fix replaces it when it comes (no wait on an empty card)
    var loc by remember { mutableStateOf(lastLoc(c) ?: weatherPlace(c)) }
    var granted by remember { mutableStateOf(hasLoc(c)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted = hasLoc(c); loc = lastLoc(c) ?: loc ?: weatherPlace(c) }
    LaunchedEffect(Unit) { if (!granted) ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
    val front = com.umutk.pulse.rememberInFront()
    DisposableEffect(granted, gps, front) {
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) { loc = location }
            @Deprecated("old") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        if (granted && front) {
            if (gps) runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 0f, l, Looper.getMainLooper()) }
            runCatching { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10000L, 0f, l, Looper.getMainLooper()) }
        }
        onDispose { runCatching { lm.removeUpdates(l) } }
    }
    return loc
}

/** The place picked in Weather, as a location, for the tools that need a place before (or without) a fix. */
private fun weatherPlace(c: Context): Location? = runCatching { com.umutk.pulse.extras.weather.WeatherStore.savedPlace(c) }.getOrNull()
    ?.let { pl -> Location("weather").apply { latitude = pl.lat; longitude = pl.lon; time = System.currentTimeMillis() } }

/** The raw values of one sensor, null until it reports. */
@Composable
private fun rawSensor(type: Int, delayUs: Int = SensorManager.SENSOR_DELAY_UI): FloatArray? {
    val c = LocalContext.current
    var v by remember { mutableStateOf<FloatArray?>(null) }
    DisposableEffect(type) {
        val sm = c.getSystemService(SensorManager::class.java)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { v = e.values.clone() }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.getDefaultSensor(type)?.let { sm.registerListener(l, it, delayUs) }
        onDispose { sm.unregisterListener(l) }
    }
    return v
}

private fun has(c: Context, type: Int) = c.getSystemService(SensorManager::class.java).getDefaultSensor(type) != null

@Composable
private fun Note(s: String, color: Color = T.sub) = Text(s, Modifier.fillMaxWidth(), color = color, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

@Composable
private fun Big(s: String, size: Int = 36) = Text(s, Modifier.fillMaxWidth(), color = T.text, fontSize = size.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

@Composable
private fun Chip(text: String, on: Boolean, click: () -> Unit) {
    Text(text, color = if (on) Color.White else T.text, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) Look.accent else T.text.copy(alpha = .08f)).clickable { click() }.padding(horizontal = 12.dp, vertical = 6.dp))
}

/** A line graph of [series] (each its own colour) on one scale, with the low and high value written at the side. */
@Composable
private fun SkyGraph(series: List<Pair<List<Float>, Color>>, height: Int = 140, unit: String = "", modifier: Modifier = Modifier) {
    val sub = T.sub; val grid = T.text.copy(alpha = .08f)
    val all = series.flatMap { it.first }
    val lo = all.minOrNull() ?: 0f; val hi = all.maxOrNull() ?: 1f
    val span = max(hi - lo, 1e-3f)
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true } }
    Canvas(modifier.fillMaxWidth().height(height.dp)) {
        for (i in 0..4) { val y = size.height * i / 4; drawLine(grid, Offset(0f, y), Offset(size.width, y)) }
        series.forEach { (v, col) ->
            if (v.size < 2) return@forEach
            val p = Path()
            v.forEachIndexed { i, x -> val px = size.width * i / (v.size - 1); val py = size.height - (x - lo) / span * size.height * .9f - size.height * .05f; if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }
            drawPath(p, col, style = Stroke(2.dp.toPx()))
        }
        paint.color = sub.toArgb(); paint.textSize = 11.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText("%.1f%s".format(hi, unit), 4f, 12.sp.toPx(), paint)
        drawContext.canvas.nativeCanvas.drawText("%.1f%s".format(lo, unit), 4f, size.height - 4f, paint)
    }
}

// ---------------------------------------------------------------- altimeter and barometer

/**
 * Altimeter: four sources blended: the barometer (with the sea-level pressure of the nearest weather model, else standard air),
 * GPS height above sea level, the map's ground height (elevation model) and the barometer alone; an elevation graph,
 * climbed and descended metres, and the pressure trend.
 */
@Composable
internal fun AltimeterTool() {
    val c = LocalContext.current
    val p = rawSensor(Sensor.TYPE_PRESSURE)?.getOrNull(0)
    val loc = rememberLocation()
    var qnh by remember { mutableStateOf<Float?>(null) }
    var dem by remember { mutableStateOf<Float?>(null) }
    val keyLat = loc?.latitude?.let { (it * 50).roundToInt() }; val keyLon = loc?.longitude?.let { (it * 50).roundToInt() }
    LaunchedEffect(keyLat, keyLon) {
        val l = loc ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching { qnh = JSONObject(httpGet("https://api.open-meteo.com/v1/forecast?latitude=${l.latitude}&longitude=${l.longitude}&current=pressure_msl")).getJSONObject("current").getDouble("pressure_msl").toFloat() }
            runCatching { dem = JSONObject(httpGet("https://api.open-meteo.com/v1/elevation?latitude=${l.latitude}&longitude=${l.longitude}")).getJSONArray("elevation").getDouble(0).toFloat() }
        }
    }
    fun baro(ref: Float) = p?.let { 44330f * (1f - (it / ref).toDouble().pow(1 / 5.255).toFloat()) }
    val baroStd = baro(1013.25f)
    val baroQ = qnh?.let { baro(it) }
    val gps: Float? = loc?.takeIf { it.hasAltitude() }?.let { l ->
        if (Build.VERSION.SDK_INT >= 34 && l.hasMslAltitude()) l.mslAltitudeMeters.toFloat() else l.altitude.toFloat()
    }
    val gpsAcc: Float = loc?.let { l -> if (Build.VERSION.SDK_INT >= 26 && l.hasVerticalAccuracy()) l.verticalAccuracyMeters else 25f } ?: 99f
    // weights: the corrected barometer is the steadiest, GPS by its own accuracy, the map is a fixed anchor
    val parts = listOfNotNull(baroQ?.let { it to 4f }, gps?.let { it to (12f / max(gpsAcc, 3f)) }, dem?.let { it to 1f }, if (baroQ == null) baroStd?.let { it to 1f } else null)
    val best = if (parts.isEmpty()) null else parts.sumOf { (it.first * it.second).toDouble() }.toFloat() / parts.sumOf { it.second.toDouble() }.toFloat()
    val hist = remember { mutableStateListOf<Float>() }
    val pHist = remember { mutableStateListOf<Float>() }
    var up by remember { mutableFloatStateOf(0f) }; var down by remember { mutableFloatStateOf(0f) }
    var ref by remember { mutableStateOf<Float?>(null) }
    val bestNow by androidx.compose.runtime.rememberUpdatedState(best)
    val pNow by androidx.compose.runtime.rememberUpdatedState(p)
    LaunchedEffect(Unit) {
        while (isActive) {
            bestNow?.let { b ->
                hist += b; if (hist.size > 900) hist.removeAt(0)
                val r = ref
                if (r == null) ref = b else if (abs(b - r) >= 1.5f) { if (b > r) up += b - r else down += r - b; ref = b }
            }
            pNow?.let { pHist += it; if (pHist.size > 900) pHist.removeAt(0) }
            delay(2000)
        }
    }
    PCard {
        if (best == null) Note(if (!has(c, Sensor.TYPE_PRESSURE) && loc == null) tr("No barometer and no location yet", "Barometre yok, konum da henüz yok") else tr("Measuring…", "Ölçülüyor…"))
        else { Big("%.0f m".format(best), 44); Note(tr("Height above sea level", "Deniz seviyesinden yükseklik")) }
        if (hist.size > 2) SkyGraph(listOf(hist.toList() to Look.accent), unit = " m", modifier = Modifier.padding(top = 10.dp))
        InfoRows(listOf(
            tr("Climbed", "Tırmanılan") to "%.0f m".format(up),
            tr("Descended", "İnilen") to "%.0f m".format(down),
        ))
    }
    PCard {
        Text(tr("Sources", "Kaynaklar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        InfoRows(listOf(
            tr("Barometer + weather", "Barometre + hava") to (baroQ?.let { "%.0f m  (QNH %.1f hPa)".format(it, qnh) } ?: "—"),
            "GPS" to (gps?.let { "%.0f m  ±%.0f".format(it, gpsAcc) } ?: "—"),
            tr("Map ground height", "Harita zemin yüksekliği") to (dem?.let { "%.0f m".format(it) } ?: "—"),
            tr("Barometer, standard air", "Barometre, standart hava") to (baroStd?.let { "%.0f m".format(it) } ?: "—"),
        ))
    }
    if (p != null) PCard {
        val trend = if (pHist.size > 30) pHist.last() - pHist[max(0, pHist.size - 900)] else 0f
        Text(tr("Pressure", "Basınç"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Big("%.1f hPa".format(p), 30)
        Note(when { trend > .8f -> tr("Rising: fairer weather", "Yükseliyor: hava açıyor"); trend < -.8f -> tr("Falling: weather turning", "Düşüyor: hava bozuyor"); else -> tr("Steady", "Sabit") })
        if (pHist.size > 2) SkyGraph(listOf(pHist.toList() to Color(0xFF26A69A)), height = 100, unit = "")
    }
}

// ---------------------------------------------------------------- magnetometer

/** Magnetometer: the field on each axis and in total, in µT, with a live graph of the three axes. */
@Composable
internal fun MagnetometerTool() {
    val c = LocalContext.current
    if (!has(c, Sensor.TYPE_MAGNETIC_FIELD)) { PCard { Note(tr("No magnetometer", "Manyetometre yok")) }; return }
    val v = rawSensor(Sensor.TYPE_MAGNETIC_FIELD, SensorManager.SENSOR_DELAY_GAME)
    val xs = remember { mutableStateListOf<Float>() }; val ys = remember { mutableStateListOf<Float>() }; val zs = remember { mutableStateListOf<Float>() }
    LaunchedEffect(v) { v?.let { xs += it[0]; ys += it[1]; zs += it[2]; listOf(xs, ys, zs).forEach { l -> if (l.size > 200) l.removeAt(0) } } }
    val tot = v?.let { sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2]) }
    PCard {
        Big(tot?.let { "%.1f µT".format(it) } ?: "—", 40)
        Note(when { tot == null -> ""; tot > 100f -> tr("Strong field: metal or a magnet near", "Güçlü alan: yakında metal veya mıknatıs"); tot < 20f -> tr("Weak field", "Zayıf alan"); else -> tr("Earth's field", "Dünya'nın alanı") })
        SkyGraph(listOf(xs.toList() to Color(0xFFE53935), ys.toList() to Color(0xFF43A047), zs.toList() to Color(0xFF1E88E5)), unit = " µT", modifier = Modifier.padding(top = 8.dp))
        InfoRows(listOf("X" to (v?.let { "%.1f".format(it[0]) } ?: "—"), "Y" to (v?.let { "%.1f".format(it[1]) } ?: "—"), "Z" to (v?.let { "%.1f".format(it[2]) } ?: "—")))
    }
}

// ---------------------------------------------------------------- tone and DTMF

private object ToneGen {
    @Volatile var freq = 440.0
    @Volatile var wave = 0   // 0 sine, 1 square, 2 saw, 3 triangle
    @Volatile var vol = .6f
    fun sample(ph: Double): Double = when (wave) {
        1 -> if (sin(ph) >= 0) 1.0 else -1.0
        2 -> 2 * ((ph / (2 * PI)) % 1.0) - 1
        3 -> 2 * abs(2 * ((ph / (2 * PI)) % 1.0) - 1) - 1
        else -> sin(ph)
    }
    fun dtmf(lowHz: Double, highHz: Double, ms: Int = 220) {
        val sr = 44100; val n = sr * ms / 1000
        val buf = ShortArray(n) { i -> val t = i.toDouble() / sr; val env = min(1.0, min(i, n - i) / 300.0); ((sin(2 * PI * lowHz * t) + sin(2 * PI * highHz * t)) * .45 * env * Short.MAX_VALUE).toInt().toShort() }
        runCatching {
            @Suppress("DEPRECATION")
            val tr = AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, n * 2, AudioTrack.MODE_STATIC)
            tr.write(buf, 0, n); tr.play()
            Thread { Thread.sleep(ms + 120L); runCatching { tr.release() } }.start()
        }
    }
}

/** Tone generator (20 Hz – 20 kHz, four waves) and a DTMF keypad. */
@Composable
internal fun ToneTool() {
    var on by remember { mutableStateOf(false) }
    var f by remember { mutableFloatStateOf(440f) }
    var wave by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(f) { ToneGen.freq = f.toDouble() }
    LaunchedEffect(wave) { ToneGen.wave = wave }
    LaunchedEffect(on) {
        if (!on) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            val sr = 44100
            val min = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            @Suppress("DEPRECATION")
            val track = AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, max(min, 4096), AudioTrack.MODE_STREAM)
            val buf = ShortArray(1024); var ph = 0.0
            track.play()
            try {
                while (isActive) {
                    val step = 2 * PI * ToneGen.freq / sr
                    for (i in buf.indices) { buf[i] = (ToneGen.sample(ph) * ToneGen.vol * Short.MAX_VALUE).toInt().toShort(); ph += step; if (ph > 2 * PI * 1000) ph -= 2 * PI * 1000 }
                    track.write(buf, 0, buf.size)
                }
            } finally { runCatching { track.stop() }; track.release() }
        }
    }
    DisposableEffect(Unit) { onDispose { on = false } }
    // the slider is logarithmic: equal steps are equal musical intervals
    val pos = (kotlin.math.ln(f / 20f) / kotlin.math.ln(1000f)).coerceIn(0f, 1f)
    PCard {
        Big(if (f >= 1000) "%.2f kHz".format(f / 1000) else "%.0f Hz".format(f), 40)
        Slider(pos, { f = (20f * 1000f.pow(it)).let { x -> if (x < 1000) x.roundToInt().toFloat() else (x / 10).roundToInt() * 10f } },
            colors = SliderDefaults.colors(thumbColor = Look.accent, activeTrackColor = Look.accent))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(tr("Sine", "Sinüs"), tr("Square", "Kare"), tr("Saw", "Testere"), tr("Triangle", "Üçgen")).forEachIndexed { i, n -> Chip(n, wave == i) { wave = i } }
        }
        Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(50f, 100f, 440f, 1000f, 10000f, 15000f, 17400f).forEach { x -> Chip(if (x >= 1000) "${(x / 1000).let { if (it % 1 == 0f) it.toInt().toString() else it.toString() }}k" else x.toInt().toString(), f == x) { f = x } }
        }
        PButton(if (on) tr("Stop", "Durdur") else tr("Play", "Çal"), Modifier.fillMaxWidth().padding(top = 8.dp)) { on = !on }
    }
    PCard {
        Text("DTMF", color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        val rows = listOf(697.0, 770.0, 852.0, 941.0); val cols = listOf(1209.0, 1336.0, 1477.0, 1633.0)
        val keys = listOf("123A", "456B", "789C", "*0#D")
        keys.forEachIndexed { r, line ->
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.forEachIndexed { k, ch ->
                    Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(10.dp)).background(T.text.copy(alpha = .08f)).clickable { scope.launch(Dispatchers.Default) { ToneGen.dtmf(rows[r], cols[k]) } }, contentAlignment = Alignment.Center) {
                        Text(ch.toString(), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- clinometer

/** Clinometer and height finder: the tilt of the phone's top edge; with the distance to an object, its height. */
@Composable
internal fun ClinometerTool() {
    val c = LocalContext.current
    if (!has(c, Sensor.TYPE_ACCELEROMETER)) { PCard { Note(tr("No accelerometer", "İvmeölçer yok")) }; return }
    val a = rawSensor(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_GAME)
    var smooth by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(a) { a?.let { val ang = deg(atan2(it[1].toDouble(), it[2].toDouble())).toFloat(); smooth += (ang - smooth) * .15f } }
    var held by remember { mutableStateOf<Float?>(null) }
    var dist by remember { mutableStateOf("10") }
    var eye by remember { mutableStateOf("1.6") }
    val angle = held ?: smooth
    val h = dist.replace(',', '.').toFloatOrNull()?.let { d -> d * tan(rad(angle.toDouble())).toFloat() + (eye.replace(',', '.').toFloatOrNull() ?: 0f) }
    val line = T.sub; val acc = Look.accent
    PCard {
        Canvas(Modifier.size(200.dp).align(Alignment.CenterHorizontally)) {
            val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2 - 6
            drawArc(line, 180f, 180f, false, Offset(cx - r, cy - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(2.dp.toPx()))
            for (k in 0..18) rotate(-k * 10f, Offset(cx, cy)) { drawLine(line, Offset(cx + r - (if (k % 3 == 0) 14 else 7).dp.toPx(), cy), Offset(cx + r, cy), 2f) }
            val t = rad(-angle.toDouble())
            drawLine(acc, Offset(cx, cy), Offset(cx + (r * cos(t)).toFloat(), cy + (r * sin(t)).toFloat()), 4.dp.toPx())
            drawCircle(acc, 6.dp.toPx(), Offset(cx, cy))
        }
        Big("%.1f°".format(angle), 40)
        Note(tr("Hold the phone flat, sight the top along its upper edge", "Telefonu düz tut, tepeyi üst kenar boyunca nişan al"))
        PButton(if (held == null) tr("Hold angle", "Açıyı tut") else tr("Release", "Bırak"), Modifier.fillMaxWidth().padding(top = 8.dp)) { held = if (held == null) smooth else null }
    }
    PCard {
        Text(tr("Height finder", "Yükseklik bulucu"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        PField(dist, { dist = it }, tr("Distance to it, m", "Ona uzaklık, m"), Modifier.fillMaxWidth().padding(top = 6.dp))
        PField(eye, { eye = it }, tr("Your eye height, m", "Göz yüksekliğin, m"), Modifier.fillMaxWidth().padding(top = 6.dp))
        Big(h?.let { "%.1f m".format(it) } ?: "—", 32)
    }
}

// ---------------------------------------------------------------- GNSS sky plot

private class Sat(val cons: Int, val svid: Int, val az: Float, val el: Float, val cn0: Float, val used: Boolean, val l5: Boolean)

@RequiresApi(24)
private class GnssWatch(val onSats: (List<Sat>) -> Unit) : android.location.GnssStatus.Callback() {
    override fun onSatelliteStatusChanged(status: android.location.GnssStatus) {
        onSats((0 until status.satelliteCount).map { i ->
            val f = if (Build.VERSION.SDK_INT >= 26 && status.hasCarrierFrequencyHz(i)) status.getCarrierFrequencyHz(i) else 0f
            Sat(status.getConstellationType(i), status.getSvid(i), status.getAzimuthDegrees(i), status.getElevationDegrees(i), status.getCn0DbHz(i), status.usedInFix(i), f in 1.15e9f..1.19e9f)
        })
    }
}

private val consNames = mapOf(1 to "GPS", 2 to "SBAS", 3 to "GLONASS", 4 to "QZSS", 5 to "BeiDou", 6 to "Galileo", 7 to "NavIC")
private val consColors = mapOf(1 to Color(0xFF1E88E5), 2 to Color(0xFF8D6E63), 3 to Color(0xFFE53935), 4 to Color(0xFF8E24AA), 5 to Color(0xFFFDD835), 6 to Color(0xFF43A047), 7 to Color(0xFFFB8C00))

/** GNSS sky plot: every satellite the receiver sees, where it is in the sky, its signal, whether it is used, L1 or L5. */
@SuppressLint("MissingPermission")
@Composable
internal fun SkyplotTool() {
    val c = LocalContext.current
    if (Build.VERSION.SDK_INT < 24) { PCard { Note(tr("Needs Android 7 or newer", "Android 7 veya üstü gerekir")) }; return }
    val loc = rememberLocation()
    var sats by remember { mutableStateOf<List<Sat>>(emptyList()) }
    DisposableEffect(hasLoc(c)) {
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val cb = GnssWatch { sats = it }
        if (hasLoc(c)) runCatching { lm.registerGnssStatusCallback(cb, android.os.Handler(Looper.getMainLooper())) }
        onDispose { runCatching { lm.unregisterGnssStatusCallback(cb) } }
    }
    val text = T.text; val sub = T.sub
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER } }
    PCard {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2 - 18.dp.toPx()
            listOf(0f, 30f, 60f).forEach { e -> drawCircle(sub.copy(alpha = .45f), r * (90 - e) / 90, Offset(cx, cy), style = Stroke(1.dp.toPx())) }
            drawLine(sub.copy(alpha = .3f), Offset(cx - r, cy), Offset(cx + r, cy)); drawLine(sub.copy(alpha = .3f), Offset(cx, cy - r), Offset(cx, cy + r))
            paint.color = sub.toArgb(); paint.textSize = 12.sp.toPx()
            listOf(tr("N", "K") to 0.0, tr("E", "D") to 90.0, tr("S", "G") to 180.0, tr("W", "B") to 270.0).forEach { (n, a) ->
                drawContext.canvas.nativeCanvas.drawText(n, cx + ((r + 10.dp.toPx()) * sin(rad(a))).toFloat(), cy - ((r + 10.dp.toPx()) * cos(rad(a))).toFloat() + 4.dp.toPx(), paint)
            }
            sats.filter { it.el >= 0 }.forEach { s ->
                val d = r * (90 - s.el) / 90
                val x = cx + (d * sin(rad(s.az.toDouble()))).toFloat(); val y = cy - (d * cos(rad(s.az.toDouble()))).toFloat()
                val col = consColors[s.cons] ?: text
                val rr = (4 + s.cn0 / 8).dp.toPx()
                if (s.used) drawCircle(col, rr, Offset(x, y)) else drawCircle(col, rr, Offset(x, y), style = Stroke(2.dp.toPx()))
                if (s.l5) drawCircle(text, rr + 3.dp.toPx(), Offset(x, y), style = Stroke(1.dp.toPx()))
                paint.color = text.toArgb(); paint.textSize = 9.sp.toPx()
                drawContext.canvas.nativeCanvas.drawText("${s.svid}", x, y - rr - 2, paint)
            }
        }
        Note(if (sats.isEmpty()) tr("Looking for satellites… (outdoors works best)", "Uydular aranıyor… (dışarıda daha iyi)") else
            tr("${sats.count { it.used }} of ${sats.size} used · ring = L5", "${sats.size} uydudan ${sats.count { it.used }} kullanılıyor · halka = L5"))
    }
    if (sats.isNotEmpty()) PCard {
        InfoRows(sats.groupBy { it.cons }.entries.sortedByDescending { it.value.size }.map { (k, l) ->
            (consNames[k] ?: "?") to "${l.count { it.used }}/${l.size}  ·  ${"%.0f".format(l.maxOf { it.cn0 })} dB-Hz" + if (l.any { it.l5 }) "  ·  L5" else ""
        } + listOfNotNull(loc?.let { tr("Fix", "Konum") to "%.5f, %.5f  ±%.0f m".format(it.latitude, it.longitude, it.accuracy) }))
    }
}

// ---------------------------------------------------------------- sun path

/** Where the sun is at [t] (ms) seen from [lat], [lon]: azimuth from north and elevation, degrees. */
internal fun sunAt(t: Long, lat: Double, lon: Double): Pair<Double, Double> {
    val d = t / 86400000.0 + 2440587.5 - 2451545.0
    val g = rad((357.529 + 0.98560028 * d) % 360); val q = (280.459 + 0.98564736 * d) % 360
    val l = rad(q + 1.915 * sin(g) + 0.020 * sin(2 * g)); val e = rad(23.439 - 0.00000036 * d)
    val ra = deg(atan2(cos(e) * sin(l), cos(l))); val dec = asin(sin(e) * sin(l))
    val gmst = (18.697374558 + 24.06570982441908 * d) % 24
    val ha = rad((gmst * 15 + lon - ra + 720) % 360)
    val la = rad(lat)
    val el = asin(sin(la) * sin(dec) + cos(la) * cos(dec) * cos(ha))
    val az = atan2(-sin(ha), tan(dec) * cos(la) - sin(la) * cos(ha))
    return ((deg(az) + 360) % 360) to deg(el)
}

/** Sun path: today's track of the sun across the sky, the dial turned with the phone so the arc lies where the sun really goes; rise, set, noon and golden hours. */
@Composable
internal fun SunPathTool() {
    val loc = rememberLocation(gps = false)
    if (loc == null) { PCard { Note(tr("Waiting for your place…", "Konumun bekleniyor…")) }; return }
    val rv = rawSensor(Sensor.TYPE_ROTATION_VECTOR)
    val heading = rv?.let { v -> val m = FloatArray(9); val o = FloatArray(3); SensorManager.getRotationMatrixFromVector(m, v); SensorManager.getOrientation(m, o); ((deg(o[0].toDouble()) + 360) % 360).toFloat() } ?: 0f
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30000); now = System.currentTimeMillis() } }
    val day0 = remember(now / 3600000) { java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0) }.timeInMillis }
    val track = remember(day0, loc.latitude.roundToInt(), loc.longitude.roundToInt()) { (0..24 * 30).map { i -> val t = day0 + i * 120_000L; Triple(t, sunAt(t, loc.latitude, loc.longitude).first, sunAt(t, loc.latitude, loc.longitude).second) } }
    fun cross(h: Double, rising: Boolean) = track.zipWithNext().firstOrNull { (a, b) -> if (rising) a.third < h && b.third >= h else a.third >= h && b.third < h }?.second?.first
    val rise = cross(-0.833, true); val set = cross(-0.833, false); val noon = track.maxByOrNull { it.third }
    val goldM = cross(6.0, true); val goldE = cross(6.0, false)
    val (saz, sel) = sunAt(now, loc.latitude, loc.longitude)
    val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val sub = T.sub; val text = T.text; val sunC = Color(0xFFFFB300)
    val paint = remember { android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER } }
    PCard {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val cx = size.width / 2; val cy = size.height / 2; val r = size.minDimension / 2 - 18.dp.toPx()
            fun pt(az: Double, el: Double): Offset { val d = r * (90 - el.coerceAtLeast(-5.0)) / 90; val a = rad(az - heading); return Offset(cx + (d * sin(a)).toFloat(), cy - (d * cos(a)).toFloat()) }
            drawCircle(sub.copy(alpha = .5f), r, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
            drawCircle(sub.copy(alpha = .25f), r * 2 / 3, Offset(cx, cy), style = Stroke(1.dp.toPx()))
            drawCircle(sub.copy(alpha = .25f), r / 3, Offset(cx, cy), style = Stroke(1.dp.toPx()))
            paint.color = sub.toArgb(); paint.textSize = 12.sp.toPx()
            listOf(tr("N", "K") to 0.0, tr("E", "D") to 90.0, tr("S", "G") to 180.0, tr("W", "B") to 270.0).forEach { (n, a) -> val p = pt(a, -8.0); drawContext.canvas.nativeCanvas.drawText(n, p.x, p.y + 4.dp.toPx(), paint) }
            val path = Path(); var started = false
            track.filter { it.third > -1 }.forEach { (_, az, el) -> val p = pt(az, el); if (!started) { path.moveTo(p.x, p.y); started = true } else path.lineTo(p.x, p.y) }
            drawPath(path, sunC.copy(alpha = .7f), style = Stroke(2.5.dp.toPx()))
            // hour marks
            track.filterIndexed { i, s -> i % 30 == 0 && s.third > 0 }.forEach { (t, az, el) ->
                val p = pt(az, el); drawCircle(sunC, 3.dp.toPx(), p)
                paint.color = text.toArgb(); paint.textSize = 9.sp.toPx(); drawContext.canvas.nativeCanvas.drawText(fmt.format(t).substring(0, 2), p.x, p.y - 6.dp.toPx(), paint)
            }
            if (sel > -1) { val p = pt(saz, sel); drawCircle(sunC, 11.dp.toPx(), p); drawCircle(Color.White, 11.dp.toPx(), p, style = Stroke(2.dp.toPx())) }
            // the phone's facing
            drawLine(text, Offset(cx, cy), Offset(cx, cy - r), 1.dp.toPx())
        }
        Big("%.0f°  ·  %.0f°".format(saz, sel), 26)
        Note(tr("sun bearing · height", "güneş yönü · yükseklik"))
    }
    PCard {
        InfoRows(listOf(
            tr("Sunrise", "Gün doğumu") to (rise?.let { fmt.format(it) } ?: "—"),
            tr("Solar noon", "Öğle") to (noon?.let { fmt.format(it.first) + "  ·  %.0f°".format(it.third) } ?: "—"),
            tr("Sunset", "Gün batımı") to (set?.let { fmt.format(it) } ?: "—"),
            tr("Golden hour", "Altın saat") to listOfNotNull(rise?.let { r -> goldM?.let { "${fmt.format(r)}–${fmt.format(it)}" } }, set?.let { s -> goldE?.let { "${fmt.format(it)}–${fmt.format(s)}" } }).joinToString("  ").ifEmpty { "—" },
            tr("Daylight", "Gün ışığı") to (if (rise != null && set != null) "%d h %02d min".format((set - rise) / 3600000, (set - rise) / 60000 % 60) else "—"),
        ))
    }
}

// ---------------------------------------------------------------- tides

/** Tide curve for the nearest sea (model sea level, three days), its highs and lows. */
@Composable
internal fun TidesTool() {
    val loc = rememberLocation(gps = false)
    var data by remember { mutableStateOf<Pair<List<Long>, List<Float>>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(loc?.latitude?.roundToInt(), loc?.longitude?.roundToInt()) {
        val l = loc ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                val o = JSONObject(httpGet("https://marine-api.open-meteo.com/v1/marine?latitude=${l.latitude}&longitude=${l.longitude}&hourly=sea_level_height_msl&timezone=GMT&forecast_days=3&timeformat=unixtime")).getJSONObject("hourly")
                val t = o.getJSONArray("time"); val h = o.getJSONArray("sea_level_height_msl")
                val ts = ArrayList<Long>(); val hs = ArrayList<Float>()
                for (i in 0 until t.length()) if (!h.isNull(i)) { ts += t.getLong(i) * 1000; hs += h.getDouble(i).toFloat() }
                if (hs.size < 6) err = tr("No sea near here", "Yakında deniz yok") else data = ts to hs
            }.onFailure { err = tr("Could not load the tides", "Gelgit yüklenemedi") }
        }
    }
    PCard {
        val d = data
        when {
            loc == null -> Note(tr("Waiting for your place…", "Konumun bekleniyor…"))
            err != null -> Note(err!!)
            d == null -> Note(tr("Loading…", "Yükleniyor…"))
            else -> {
                val now = System.currentTimeMillis()
                val i = d.first.indexOfLast { it <= now }.coerceAtLeast(0)
                Big("%.2f m".format(d.second[i]), 36)
                Note(if (i + 1 < d.second.size && d.second[i + 1] > d.second[i]) tr("Rising", "Yükseliyor") else tr("Falling", "Alçalıyor"))
                SkyGraph(listOf(d.second to Color(0xFF039BE5)), unit = " m", modifier = Modifier.padding(top = 8.dp))
                val fmt = java.text.SimpleDateFormat("EEE HH:mm", java.util.Locale.getDefault())
                val ext = (1 until d.second.size - 1).filter { k -> d.first[k] > now && ((d.second[k] > d.second[k - 1] && d.second[k] >= d.second[k + 1]) || (d.second[k] < d.second[k - 1] && d.second[k] <= d.second[k + 1])) }.take(6)
                InfoRows(ext.map { k -> (if (d.second[k] > d.second[k - 1]) tr("High", "Yüksek") else tr("Low", "Alçak")) + "  " + fmt.format(d.first[k]) to "%.2f m".format(d.second[k]) })
            }
        }
    }
}

// ---------------------------------------------------------------- 3D globe: earthquakes, satellites, launches

private class Tle(val name: String, val id: Int, val epochMs: Long, val inc: Double, val raan: Double, val ecc: Double, val argp: Double, val m0: Double, val n: Double)

private fun parseTle(s: String): List<Tle> {
    val lines = s.lines().map { it.trimEnd() }.filter { it.isNotEmpty() }
    val out = ArrayList<Tle>()
    var i = 0
    while (i + 2 < lines.size + 0 && i + 2 <= lines.size - 1) {
        val n0 = lines[i]; val l1 = lines[i + 1]; val l2 = lines[i + 2]
        if (!l1.startsWith("1 ") || !l2.startsWith("2 ")) { i++; continue }
        runCatching {
            val yy = l1.substring(18, 20).toInt(); val doy = l1.substring(20, 32).trim().toDouble()
            val year = if (yy < 57) 2000 + yy else 1900 + yy
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply { clear(); set(year, 0, 1) }
            val ep = cal.timeInMillis + ((doy - 1) * 86400000).toLong()
            out += Tle(n0.trim(), l2.substring(2, 7).trim().toInt(), ep, rad(l2.substring(8, 16).trim().toDouble()), rad(l2.substring(17, 25).trim().toDouble()),
                ("0." + l2.substring(26, 33).trim()).toDouble(), rad(l2.substring(34, 42).trim().toDouble()), rad(l2.substring(43, 51).trim().toDouble()), l2.substring(52, 63).trim().toDouble())
        }
        i += 3
    }
    return out
}

/** Lat, lon (degrees) and height (km) of a satellite at [t]: a Kepler orbit with the Earth's flattening turning its plane (J2): close enough to draw. */
private fun satAt(s: Tle, t: Long): Triple<Double, Double, Double> {
    val mu = 398600.4418; val re = 6378.137; val j2 = 1.08263e-3
    val n = s.n * 2 * PI / 86400.0
    val a = (mu / (n * n)).pow(1.0 / 3)
    val dt = (t - s.epochMs) / 1000.0
    val p = a * (1 - s.ecc * s.ecc)
    val k = 1.5 * j2 * (re / p).pow(2) * n
    val raan = s.raan - k * cos(s.inc) * dt
    val argp = s.argp + k * (2 - 2.5 * sin(s.inc).pow(2)) * dt
    var m = (s.m0 + n * dt) % (2 * PI)
    var e = m; repeat(8) { e -= (e - s.ecc * sin(e) - m) / (1 - s.ecc * cos(e)) }
    val nu = 2 * atan2(sqrt(1 + s.ecc) * sin(e / 2), sqrt(1 - s.ecc) * cos(e / 2))
    val r = a * (1 - s.ecc * cos(e))
    val u = argp + nu
    val x = r * (cos(raan) * cos(u) - sin(raan) * sin(u) * cos(s.inc))
    val y = r * (sin(raan) * cos(u) + cos(raan) * sin(u) * cos(s.inc))
    val z = r * sin(u) * sin(s.inc)
    val d = t / 86400000.0 + 2440587.5 - 2451545.0
    val gmst = rad((280.46061837 + 360.98564736629 * d) % 360)
    var lon = deg(atan2(y, x) - gmst); lon = ((lon + 540) % 360) - 180

    return Triple(deg(asin(z / r)), lon, r - re)
}

private class Quake(val lat: Double, val lon: Double, val mag: Double, val place: String, val time: Long)
private class Launch(val name: String, val lat: Double, val lon: Double, val net: String, val pad: String)

/** The Earth, small, turned with a finger: coastlines, the day's earthquakes, the satellites in orbit (the ISS marked) and the next rocket launches. */
@Composable
internal fun GlobeTool() {
    val c = LocalContext.current
    var layer by remember { mutableStateOf(0) }  // 0 quakes, 1 satellites, 2 launches
    var land by remember { mutableStateOf<List<FloatArray>>(emptyList()) }
    var quakes by remember { mutableStateOf<List<Quake>>(emptyList()) }
    var tles by remember { mutableStateOf<List<Tle>>(emptyList()) }
    var launches by remember { mutableStateOf<List<Launch>>(emptyList()) }
    var sats by remember { mutableStateOf<FloatArray>(FloatArray(0)) }
    var iss by remember { mutableStateOf<Triple<Double, Double, Double>?>(null) }
    var lon0 by remember { mutableFloatStateOf(30f) }; var lat0 by remember { mutableFloatStateOf(25f) }
    var dragging by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            cached(c, "land110.json", 90L * 86400000, "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_110m_land.geojson")?.let { s ->
                runCatching {
                    val out = ArrayList<FloatArray>()
                    val fs = JSONObject(s).getJSONArray("features")
                    for (i in 0 until fs.length()) {
                        val g = fs.getJSONObject(i).getJSONObject("geometry")
                        fun ring(a: JSONArray) { out += FloatArray(a.length() * 2) { k -> a.getJSONArray(k / 2).getDouble(k % 2).toFloat() } }
                        val co = g.getJSONArray("coordinates")
                        if (g.getString("type") == "Polygon") for (r in 0 until co.length()) ring(co.getJSONArray(r))
                        else for (p in 0 until co.length()) { val poly = co.getJSONArray(p); for (r in 0 until poly.length()) ring(poly.getJSONArray(r)) }
                    }
                    land = out
                }
            }
        }
    }
    LaunchedEffect(layer) {
        withContext(Dispatchers.IO) {
            when (layer) {
                0 -> if (quakes.isEmpty()) runCatching {
                    status = tr("Loading earthquakes…", "Depremler yükleniyor…")
                    val fs = JSONObject(cached(c, "quakes.json", 15L * 60000, "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_week.geojson")!!).getJSONArray("features")
                    quakes = (0 until fs.length()).map { i -> val f = fs.getJSONObject(i); val co = f.getJSONObject("geometry").getJSONArray("coordinates"); val p = f.getJSONObject("properties")
                        Quake(co.getDouble(1), co.getDouble(0), p.optDouble("mag", 0.0), p.optString("place"), p.optLong("time")) }
                    status = ""
                }.onFailure { status = tr("Could not load", "Yüklenemedi") }
                1 -> if (tles.isEmpty()) runCatching {
                    status = tr("Loading satellites…", "Uydular yükleniyor…")
                    tles = parseTle(cached(c, "active.tle", 6L * 3600000, "https://celestrak.org/NORAD/elements/gp.php?GROUP=active&FORMAT=tle")!!)
                    status = ""
                }.onFailure { status = tr("Could not load", "Yüklenemedi") }
                2 -> if (launches.isEmpty()) runCatching {
                    status = tr("Loading launches…", "Fırlatmalar yükleniyor…")
                    val rs = JSONObject(cached(c, "launches.json", 3600000L, "https://ll.thespacedevs.com/2.2.0/launch/upcoming/?limit=15")!!).getJSONArray("results")
                    launches = (0 until rs.length()).mapNotNull { i -> val o = rs.getJSONObject(i); val pad = o.optJSONObject("pad") ?: return@mapNotNull null
                        Launch(o.optString("name"), pad.optString("latitude").toDoubleOrNull() ?: return@mapNotNull null, pad.optString("longitude").toDoubleOrNull() ?: return@mapNotNull null, o.optString("net"), pad.optJSONObject("location")?.optString("name").orEmpty()) }
                    status = ""
                }.onFailure { status = tr("Could not load", "Yüklenemedi") }
            }
        }
    }
    // satellites move: computed every two seconds; the globe turns slowly by itself until touched
    LaunchedEffect(layer, tles) {
        while (isActive) {
            if (layer == 1 && tles.isNotEmpty()) {
                val t = System.currentTimeMillis()
                val list = tles
                sats = withContext(Dispatchers.Default) { val a = FloatArray(list.size * 3); list.forEachIndexed { i, s -> val (la, lo, h) = satAt(s, t); a[i * 3] = la.toFloat(); a[i * 3 + 1] = lo.toFloat(); a[i * 3 + 2] = h.toFloat() }; a }
                iss = list.firstOrNull { it.id == 25544 }?.let { satAt(it, t) }
            }
            delay(2000)
        }
    }
    LaunchedEffect(dragging) { while (!dragging && isActive) { lon0 = (lon0 + .15f) % 360f; delay(33) } }
    val sea = T.text.copy(alpha = .05f); val coast = T.text.copy(alpha = .55f); val grid = T.text.copy(alpha = .1f); val acc = Look.accent
    PCard {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(tr("Earthquakes", "Depremler"), layer == 0) { layer = 0 }
            Chip(tr("Satellites", "Uydular"), layer == 1) { layer = 1 }
            Chip(tr("Launches", "Fırlatmalar"), layer == 2) { layer = 2 }
        }
        // one finger turns the globe, two fingers zoom in (up to 8x), a double tap zooms in and back out
        Canvas(Modifier.padding(top = 8.dp).size(240.dp).align(Alignment.CenterHorizontally).clipToBounds().pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { zoom = if (zoom > 1.5f) 1f else 3f })
        }.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false); dragging = true
                do {
                    val ev = awaitPointerEvent()
                    val z = ev.calculateZoom(); val pan = ev.calculatePan()
                    if (z != 1f) zoom = (zoom * z).coerceIn(1f, 8f)
                    if (pan != Offset.Zero) { lon0 -= pan.x / (3f * zoom); lat0 = (lat0 + pan.y / (3f * zoom)).coerceIn(-80f, 80f) }
                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                } while (ev.changes.any { it.pressed })
                dragging = false
            }
        }) {
            val cx = size.width / 2; val cy = size.height / 2; val rr = (size.minDimension / 2 - 2) * zoom
            val sl0 = sin(rad(lat0.toDouble())); val cl0 = cos(rad(lat0.toDouble()))
            fun proj(lat: Double, lon: Double, k: Double = 1.0): Offset? {
                val la = rad(lat); val dl = rad(lon - lon0)
                val cosc = sl0 * sin(la) + cl0 * cos(la) * cos(dl)
                val x = cos(la) * sin(dl) * k; val y = (cl0 * sin(la) - sl0 * cos(la) * cos(dl)) * k
                if (cosc < 0 && x * x + y * y < 1.0) return null
                return Offset((cx + rr * x).toFloat(), (cy - rr * y).toFloat())
            }
            drawCircle(sea, rr, Offset(cx, cy))
            drawCircle(grid, rr, Offset(cx, cy), style = Stroke(1.dp.toPx()))
            for (la in -60..60 step 30) { var prev: Offset? = null; for (lo in -180..180 step 6) { val p = proj(la.toDouble(), lo.toDouble()); if (p != null && prev != null) drawLine(grid, prev, p); prev = p } }
            for (lo in -180 until 180 step 30) { var prev: Offset? = null; for (la in -90..90 step 6) { val p = proj(la.toDouble(), lo.toDouble()); if (p != null && prev != null) drawLine(grid, prev, p); prev = p } }
            land.forEach { ring ->
                var prev: Offset? = null
                for (k in 0 until ring.size / 2) { val p = proj(ring[k * 2 + 1].toDouble(), ring[k * 2].toDouble()); if (p != null && prev != null) drawLine(coast, prev, p, 1.2f); prev = p }
            }
            when (layer) {
                0 -> quakes.forEach { q -> proj(q.lat, q.lon)?.let { p -> val m = q.mag.coerceIn(2.5, 8.0); drawCircle(Color(0xFFE53935).copy(alpha = .55f), ((m - 2) * 1.6).dp.toPx(), p) } }
                1 -> {
                    for (i in 0 until sats.size / 3) proj(sats[i * 3].toDouble(), sats[i * 3 + 1].toDouble(), 1 + sats[i * 3 + 2] / 6378.0 * .35)?.let { drawCircle(acc.copy(alpha = .6f), 1.1f, it) }
                    iss?.let { (la, lo, h) -> proj(la, lo, 1 + h / 6378.0 * .35)?.let { drawCircle(Color(0xFFFFB300), 5.dp.toPx(), it); drawCircle(Color.White, 5.dp.toPx(), it, style = Stroke(1.5.dp.toPx())) } }
                }
                2 -> launches.forEach { l -> proj(l.lat, l.lon)?.let { p ->
                    drawCircle(Color(0xFFFB8C00), 4.dp.toPx(), p)
                    // the climb: a short arc east of the pad, lifted off the surface
                    var prev = p
                    for (s in 1..10) { proj(l.lat + s * .8, l.lon + s * 2.5, 1 + s * .012)?.let { q -> drawLine(Color(0xFFFB8C00), prev, q, 2f); prev = q } }
                } }
            }
        }
        if (status.isNotEmpty()) Note(status)
    }
    PCard {
        when (layer) {
            0 -> { Note(tr("${quakes.size} earthquakes of magnitude 2.5+ this week", "Bu hafta 2.5+ büyüklüğünde ${quakes.size} deprem"))
                val fmt = java.text.SimpleDateFormat("dd MMM HH:mm", java.util.Locale.getDefault())
                InfoRows(quakes.sortedByDescending { it.mag }.take(8).map { "M %.1f".format(it.mag) + "  " + fmt.format(it.time) to it.place.take(36) }) }
            1 -> { Note(tr("${tles.size} satellites in orbit · ISS in yellow", "Yörüngede ${tles.size} uydu · ISS sarı"))
                iss?.let { (la, lo, h) -> InfoRows(listOf("ISS" to "%.1f°, %.1f°  ·  %.0f km".format(la, lo, h))) } }
            else -> InfoRows(launches.take(8).map { l -> l.name.take(32) to l.net.replace('T', ' ').take(16) })
        }
    }
}
