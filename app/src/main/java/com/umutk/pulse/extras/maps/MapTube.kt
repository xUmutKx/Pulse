package com.umutk.pulse.extras.maps

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos

/**
 * Under the ground no satellite is seen: from the station one went down into, the ride is followed by the train's own starts and stops ([TubeRide]), along the lines the app carries for Türkiye and along
 * the trip planned anywhere. The masts seen on the way are remembered on the phone ([Masts]), so the next time the station is known at once. Nothing of this is sent anywhere.
 */
internal object Tube {
    /** What the card over the map says: the line and the station, null when not under way. */
    class Now(val line: String, val color: Int, val stop: String, val stands: Boolean)
    var now by mutableStateOf<Now?>(null)
    /** Quiet for a while, and nothing the phone has can tell the place. */
    var lost by mutableStateOf(false)
    /** Counts how often the place was asked for by hand: a "no" to the networks round the phone is asked again then. */
    var asked by mutableStateOf(0)
    fun ask(c: Context) { val sp = c.getSharedPreferences("maps", 0); if (sp.getBoolean("beacons", false)) return; sp.edit().remove("beaconsNo").apply(); lost = true; asked++ }
    const val RAILS = "rails"; const val MAST = "mast"
    private const val KY = 110540.0
    @Volatile private var text: String? = null

    private fun roads(c: Context, at: Location, r: Route?): List<TubeRide.Road> { val kx = 111320.0 * cos(Math.toRadians(at.latitude)); val out = ArrayList<TubeRide.Road>()
        // the trip planned: the rides on rails that begin or pass near by
        for (l in r?.legs.orEmpty()) { val p = l.coords; if (p.size < 2 || l.stopPts.size < 2 || !rails(l.mode)) continue
            val f = FloatArray(p.size * 2) { i -> if (i % 2 == 0) ((p[i / 2][0] - at.longitude) * kx).toFloat() else ((p[i / 2][1] - at.latitude) * KY).toFloat() }
            val raw = STrack(f, floatArrayOf(0f, 1f), listOf("", ""), FloatArray(0)); val o = FloatArray(1); val s = FloatArray(l.stopPts.size) { i -> val q = l.stopPts[i]; raw.near(((q.third - at.longitude) * kx).toFloat(), ((q.second - at.latitude) * KY).toFloat(), o); o[0] }
            if ((1 until s.size).any { s[it] <= s[it - 1] + 20f } || s.last() < 100f) continue
            // the track's own measure is its last stop, so the road ends where the ride does
            val end = raw.len / s.last(); if (end > 1.1f) continue
            out += TubeRide.Road(STrack(f, s, l.stopPts.map { it.first }, FloatArray(0)), l.line, runCatching { android.graphics.Color.parseColor(l.color.let { if (it.startsWith("#")) it else "#$it" }) }.getOrDefault(0x2F80ED), 19f, 1f, true) }
        if (at.latitude in 35.8..42.2 && at.longitude in 25.6..44.9) { val t = text ?: c.assets.open("map3d/lines.txt").use { it.bufferedReader().readText() }.also { text = it }
            for (w in SLines(t, at.latitude, at.longitude).ways) if (w.kind == SWay.METRO || w.kind == SWay.TRAIN || w.kind == SWay.CABLE) for (d in 0..1) out += TubeRide.Road(w.dir(d), w.ref.ifBlank { w.name }, w.color, w.top, if (w.kind == SWay.METRO) 1f else .8f) }
        return out.filter { it.track.within(0f, 0f, 900f) } }
    private fun rails(m: String) = m.lowercase().let { "metro" in it || "subway" in it || "rail" in it || "train" in it || "funicular" in it || "marmaray" in it }

    /** Listens to the train until a real fix is back. [seen]: the last real one. */
    suspend fun ride(c: Context, seen: Location, r: Route?, found: (Location) -> Unit) {
        val near = withContext(Dispatchers.Default) { runCatching { roads(c, seen, r) }.getOrDefault(emptyList()) }; if (near.isEmpty()) return
        val sm = c.getSystemService(Context.SENSOR_SERVICE) as SensorManager; val push = sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) ?: return; val turn = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return
        val t = TubeRide(near, TubeRide.Start(0f, 0f, if (seen.hasSpeed()) seen.speed else 0f, if (seen.hasBearing()) seen.bearing else 0f)); val kx = 111320.0 * cos(Math.toRadians(seen.latitude)); val m = FloatArray(9); var ready = false; var last = 0L; var told = 0L; val o = FloatArray(3); var was = -2
        val ear = object : SensorEventListener { override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            override fun onSensorChanged(e: SensorEvent) {
                if (e.sensor.type == Sensor.TYPE_ROTATION_VECTOR) { runCatching { SensorManager.getRotationMatrixFromVector(m, if (e.values.size > 4) e.values.copyOf(4) else e.values); ready = true }; return }
                if (!ready) return; val dt = if (last == 0L) 0f else (e.timestamp - last) / 1e9f; last = e.timestamp; if (dt <= 0f) return
                val v = e.values; val east = m[0] * v[0] + m[1] * v[1] + m[2] * v[2]; val north = m[3] * v[0] + m[4] * v[1] + m[5] * v[2]
                if (!t.feel(east, north, dt.coerceAtMost(.25f)) && t.road == null) return
                val clock = SystemClock.elapsedRealtime(); val road = t.road ?: return; if (t.stop == was && clock - told < (if (t.stop >= 0) 8_000L else 1_000L)) return; told = clock; was = t.stop
                t.place(o); now = Now(road.line, road.color, t.name, t.stop >= 0)
                found(Location(RAILS).apply { latitude = seen.latitude + o[1] / KY; longitude = seen.longitude + o[0] / kx; bearing = (o[2] + 360f) % 360f; speed = t.v; accuracy = (if (t.stop >= 0) 60f else 140f) + (if (road.sure) 5f else 25f) * t.blind; time = System.currentTimeMillis(); elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos() }) } }
        try { sm.registerListener(ear, turn, 60_000); sm.registerListener(ear, push, 40_000); awaitCancellation() } finally { sm.unregisterListener(ear); now = null }
    }
}

/** The phone masts met before and where that was, kept on the phone alone: a mast in a station's tunnel names the station the next time. */
internal object Masts {
    private class M(var lat: Double, var lon: Double, var n: Int, var wide: Float)
    private var all: LinkedHashMap<String, M>? = null; private var dirty = 0
    private fun file(c: Context) = java.io.File(c.filesDir, "maps-masts.txt")
    @Synchronized private fun load(c: Context) = all ?: LinkedHashMap<String, M>().also { l -> runCatching { file(c).forEachLine { val f = it.split(','); if (f.size == 5) l[f[0]] = M(f[1].toDouble(), f[2].toDouble(), f[3].toInt(), f[4].toFloat()) } }; all = l }
    /** The mast the phone is on now. */
    @SuppressLint("MissingPermission") private fun mine(c: Context): String? = runCatching { val tm = c.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager
        tm.allCellInfo.orEmpty().filter { it.isRegistered }.firstNotNullOfOrNull { i -> when {
            i is android.telephony.CellInfoLte -> i.cellIdentity.let { if (it.ci in 1..0xFFFFFFE) "l${it.tac}.${it.ci}" else null }
            i is android.telephony.CellInfoWcdma -> i.cellIdentity.let { if (it.cid in 1..0xFFFFFFE) "w${it.lac}.${it.cid}" else null }
            i is android.telephony.CellInfoGsm -> i.cellIdentity.let { if (it.cid in 1..0xFFFE) "g${it.lac}.${it.cid}" else null }
            android.os.Build.VERSION.SDK_INT >= 29 && i is android.telephony.CellInfoNr -> (i.cellIdentity as? android.telephony.CellIdentityNr)?.nci?.takeIf { it in 1..68_719_476_735L }?.let { "n$it" }
            else -> null } } }.getOrNull()
    private fun fresh(c: Context) { if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { (c.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager).requestCellInfoUpdate(c.mainExecutor, object : android.telephony.TelephonyManager.CellInfoCallback() { override fun onCellInfo(l: MutableList<android.telephony.CellInfo>) {} }) } }
    suspend fun learn(c: Context, l: Location) = withContext(Dispatchers.IO) { fresh(c); val k = mine(c) ?: return@withContext; synchronized(Masts) { val a = load(c); val m = a.remove(k)
        if (m == null) a[k] = M(l.latitude, l.longitude, 1, l.accuracy) else { val far = MapNav.meters(m.lat, m.lon, l.latitude, l.longitude).toFloat(); val w = 1.0 / minOf(m.n + 1, 20); m.lat += (l.latitude - m.lat) * w; m.lon += (l.longitude - m.lon) * w; m.n++; m.wide = maxOf(m.wide * .995f, far, l.accuracy); a[k] = m }
        while (a.size > 1500) a.remove(a.keys.first()); if (++dirty >= 6) { dirty = 0; runCatching { file(c).writeText(a.entries.joinToString("\n") { (q, m) -> "$q,${m.lat},${m.lon},${m.n},${m.wide}" }) } } } }
    /** Where the mast the phone is on was met, when it only ever was at about one place. */
    suspend fun find(c: Context): Location? = withContext(Dispatchers.IO) { fresh(c); delay(700); val k = mine(c) ?: return@withContext null
        synchronized(Masts) { load(c)[k]?.takeIf { it.n >= 2 && it.wide < 700f }?.let { m -> Location(Tube.MAST).apply { latitude = m.lat; longitude = m.lon; accuracy = m.wide + 120f; time = System.currentTimeMillis(); elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos() } } } }
}

/** While Maps is live: remembers the masts on the way, and once the real fixes have stopped follows the ride under the ground. */
@Composable
internal fun TubeWatch(on: Boolean, me: Location?, route: Route?, found: (Location) -> Unit) {
    val c = LocalContext.current; val tell by rememberUpdatedState(found); val way by rememberUpdatedState(route)
    // the last fix that was really taken, not one worked out here
    val real = remember { mutableStateOf<Location?>(null) }; val said = remember { longArrayOf(0L) }
    LaunchedEffect(me) { if (me != null && !me.rough && me.provider != Tube.RAILS && me.provider != Tube.MAST && me.accuracy < 150f) { val now = SystemClock.elapsedRealtime(); real.value = me; Tube.lost = false; if (me.accuracy < 60f && now - me.elapsedRealtimeNanos / 1_000_000L < 5_000L && now - said[0] > 15_000L) { said[0] = now; Masts.learn(c.applicationContext, me) } } }
    LaunchedEffect(me?.provider, Tube.now?.stop, Tube.now?.stands) { if (me?.provider == Tube.RAILS && Tube.now?.stands == true && me.accuracy < 120f) Masts.learn(c.applicationContext, me) }
    val last = real.value
    LaunchedEffect(on, last) { if (!on || last == null) return@LaunchedEffect; val age = SystemClock.elapsedRealtime() - last.elapsedRealtimeNanos / 1_000_000L; delay((14_000L - age).coerceAtLeast(3_000L))
        // hours old: one may be anywhere by now
        if (age < 1_800_000L) Tube.ride(c.applicationContext, last, way) { tell(it) } }
    LaunchedEffect(on, last) { Tube.lost = false; if (!on) return@LaunchedEffect; delay(20_000)
        while (true) { MapSeen.wait(); val m = if (Tube.now == null) Masts.find(c.applicationContext) else null; if (m != null) tell(m); Tube.lost = m == null && Tube.now == null; delay(15_000) } }
}

/** Over the map while under the ground: the line and the station. When nothing on the phone can tell the place, the switch for asking by the networks round it. */
@Composable
internal fun TubeCard(ride: Boolean, ink: Color, glass: Color, shape: Shape, asked: () -> Unit) { val c = LocalContext.current; val n = Tube.now
    if (n != null && !ride) Row(Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(shape).background(glass.copy(alpha = 1f)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        LineBadge(n.line, "subway", color = String.format(java.util.Locale.US, "#%06X", n.color and 0xFFFFFF))
        Text((if (n.stands) "" else "→ ") + n.stop, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        Text("≈", color = ink.copy(alpha = .6f), fontSize = 18.sp) }
    val sp = remember { c.getSharedPreferences("maps", 0) }; var off by remember(Tube.asked) { mutableStateOf(sp.getBoolean("beacons", false) || sp.getBoolean("beaconsNo", false)) }
    if (n == null && Tube.lost && !off) Row(Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(shape).background(glass.copy(alpha = 1f)).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("wifi", ink, 22.dp)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(tr("Find me by Wi-Fi and masts", "Wi-Fi ve bazdan bul"), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tr("Asks beacondb.net about the networks around", "Çevredeki ağlar beacondb.net'e sorulur"), color = ink.copy(alpha = .7f), fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Box(Modifier.size(42.dp).clip(shape).background(T.accent).clickable { off = true; sp.edit().putBoolean("beacons", true).apply(); asked() }, contentAlignment = Alignment.Center) { PIcon("check", com.umutk.pulse.onAccent(T.accent), 20.dp) }
        Box(Modifier.size(42.dp).clickable { off = true; sp.edit().putBoolean("beaconsNo", true).apply() }, contentAlignment = Alignment.Center) { PIcon("close", ink, 16.dp) } } }
