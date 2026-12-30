package com.umutk.pulse.extras.maps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * For a phone that gives Maps no fix although the permission is there: with root or Shizuku the location app-ops are set to "allow" (a cleaner or a
 * privacy tool may have switched them off behind the permission screen) and the last fix the system holds is read from `dumpsys location`.
 * Null without root and Shizuku, or when the system holds no fix either.
 */
internal suspend fun rootFix(c: Context): Location? = withContext(Dispatchers.IO) {
    runCatching {
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        if (Privilege.mode == Privilege.Mode.None) return@runCatching null
        val pkg = c.packageName
        Privilege.run("appops set $pkg android:coarse_location allow; appops set $pkg android:fine_location allow")
        val dump = Privilege.run("dumpsys location | grep -E 'Location\\[(fused|gps|network) '").text
        val found = Regex("Location\\[(fused|gps|network) (-?\\d+\\.\\d+),(-?\\d+\\.\\d+)").findAll(dump).toList()
        val best = listOf("fused", "gps", "network").firstNotNullOfOrNull { p -> found.firstOrNull { it.groupValues[1] == p } } ?: return@runCatching null
        Location(best.groupValues[1]).apply {
            latitude = best.groupValues[2].toDouble(); longitude = best.groupValues[3].toDouble()
            accuracy = 100f
            time = System.currentTimeMillis()
            // marked as old, so the first live fix replaces it
            elapsedRealtimeNanos = (SystemClock.elapsedRealtimeNanos() - 60_000_000_000L).coerceAtLeast(1L)
        }
    }.getOrNull()
}

/**
 * Where the phone is by the Wi-Fi networks and phone masts round it (BeaconDB, a free and open list; no key), for phones whose own network location is
 * missing or stuck and GPS sees no sky. Networks that opted out ("_nomap") and hidden or moving ones are not sent. Null when it can only guess the town.
 */
@android.annotation.SuppressLint("MissingPermission")
internal suspend fun networkFix(c: Context, town: Boolean = false): Location? = withContext(Dispatchers.IO) {
    runCatching {
        val app = c.applicationContext
        // a fresh look round: without Google's services nobody else asks for one, and the kept list is empty or hours old
        val wm = app.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
        @Suppress("DEPRECATION") val stale = runCatching { wm.scanResults.orEmpty().none { SystemClock.elapsedRealtime() - it.timestamp / 1000 < 60_000L } }.getOrDefault(true)
        @Suppress("DEPRECATION") if (stale && runCatching { wm.startScan() }.getOrDefault(false)) kotlinx.coroutines.delay(2500)
        if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { (app.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager).requestCellInfoUpdate(app.mainExecutor, object : android.telephony.TelephonyManager.CellInfoCallback() { override fun onCellInfo(l: MutableList<android.telephony.CellInfo>) {} }); kotlinx.coroutines.delay(600) }
        val wifi = org.json.JSONArray()
        @Suppress("DEPRECATION")
        runCatching {
            wm.scanResults.orEmpty()
                .filter { r -> !r.SSID.isNullOrEmpty() && !r.SSID.endsWith("_nomap") && r.BSSID != null && (r.BSSID.take(2).toIntOrNull(16) ?: 2) and 2 == 0 }
                .sortedByDescending { it.level }.take(25)
                .forEach { wifi.put(org.json.JSONObject().put("macAddress", it.BSSID).put("signalStrength", it.level).put("frequency", it.frequency)) }
        }
        val cells = org.json.JSONArray()
        fun cell(kind: String, mcc: Int, mnc: Int, area: Int, id: Int, dbm: Int) {
            if (mcc in 1..999 && mnc in 0..999 && area in 1..0xFFFFFE && id in 1..0xFFFFFFE)
                cells.put(org.json.JSONObject().put("radioType", kind).put("mobileCountryCode", mcc).put("mobileNetworkCode", mnc).put("locationAreaCode", area).put("cellId", id).put("signalStrength", dbm))
        }
        @Suppress("DEPRECATION")
        runCatching {
            (app.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager).allCellInfo.orEmpty().forEach { i ->
                when (i) {
                    is android.telephony.CellInfoLte -> i.cellIdentity.let { cell("lte", it.mcc, it.mnc, it.tac, it.ci, i.cellSignalStrength.dbm) }
                    is android.telephony.CellInfoWcdma -> i.cellIdentity.let { cell("wcdma", it.mcc, it.mnc, it.lac, it.cid, i.cellSignalStrength.dbm) }
                    is android.telephony.CellInfoGsm -> i.cellIdentity.let { cell("gsm", it.mcc, it.mnc, it.lac, it.cid, i.cellSignalStrength.dbm) }
                }
            }
        }
        // a 5G mast is told on its own
        if (android.os.Build.VERSION.SDK_INT >= 29) runCatching { (app.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager).allCellInfo.orEmpty().forEach { i -> if (i is android.telephony.CellInfoNr) (i.cellIdentity as? android.telephony.CellIdentityNr)?.let { n ->
            val mcc = n.mccString?.toIntOrNull(); val mnc = n.mncString?.toIntOrNull(); if (mcc != null && mnc != null && n.nci in 1..68_719_476_735L && n.tac in 1..0xFFFFFE) cells.put(org.json.JSONObject().put("radioType", "nr").put("mobileCountryCode", mcc).put("mobileNetworkCode", mnc).put("locationAreaCode", n.tac).put("cellId", n.nci)) } } }
        // one network alone is not enough to say where one is
        val few = wifi.length() < 2 && cells.length() == 0
        if (few && !town) return@runCatching null
        val ask = org.json.JSONObject().put("considerIp", town).put("wifiAccessPoints", wifi).put("cellTowers", cells).toString()
        val h = java.net.URL("https://api.beacondb.net/v1/geolocate").openConnection() as java.net.HttpURLConnection
        val o = try {
            h.requestMethod = "POST"; h.doOutput = true; h.connectTimeout = 8000; h.readTimeout = 10000
            h.setRequestProperty("Content-Type", "application/json"); h.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)")
            h.outputStream.use { it.write(ask.toByteArray()) }
            if (h.responseCode != 200) return@runCatching null
            org.json.JSONObject(h.inputStream.bufferedReader().use { it.readText() })
        } finally { h.disconnect() }
        val at = o.optJSONObject("location") ?: return@runCatching null
        val acc = o.optDouble("accuracy", 9e9)
        val vague = few || acc > 5000 || o.optString("fallback") == "ipf"
        if (vague && !town) return@runCatching null
        Location(if (vague) "town" else "beacons").apply {
            latitude = at.getDouble("lat"); longitude = at.getDouble("lng"); accuracy = acc.toFloat(); time = System.currentTimeMillis()
            // marked as old, so the first live fix replaces it
            elapsedRealtimeNanos = (SystemClock.elapsedRealtimeNanos() - 60_000_000_000L).coerceAtLeast(1L)
        }
    }.getOrNull()
}

/** Only about where the phone is: where Maps last saw it, or the town its connection is in. Shown at once, and given up for the first real fix. */
internal val Location.rough: Boolean get() = provider == "saved" || provider == "town" || provider == "beacons" && accuracy > 800f
/** Where Maps last saw the phone, kept by itself (the phone forgets its own last fix when it is restarted or its location is switched off). */
internal fun savedFix(c: Context): Location? = runCatching {
    val p = c.getSharedPreferences("maps", 0).getString("me_last", null)?.split(',') ?: return@runCatching null
    Location("saved").apply { latitude = p[0].toDouble(); longitude = p[1].toDouble(); time = p[2].toLong(); accuracy = if (System.currentTimeMillis() - time < 600_000L) 300f else 3000f; elapsedRealtimeNanos = 1L }
}.getOrNull()
private var keptAt = 0L
internal fun keepFix(c: Context, l: Location) { val now = SystemClock.elapsedRealtime(); if (l.rough || keptAt != 0L && now - keptAt < 20_000L) return; keptAt = now; c.getSharedPreferences("maps", 0).edit().putString("me_last", "${l.latitude},${l.longitude},${System.currentTimeMillis()}").apply() }
/** The satellites' timetable and the time are fetched anew, so that GPS finds itself in seconds instead of minutes. */
private fun hurryGps(c: Context) { val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager; for (k in listOf("force_time_injection", "force_xtra_injection", "force_psds_injection")) runCatching { lm.sendExtraCommand(LocationManager.GPS_PROVIDER, k, null) } }

/**
 * While Maps is in front and does not know where the phone is, it keeps trying one way after another: the location switched on again (root or Shizuku; closing
 * an earlier Maps may have switched it off a moment after this one opened), every provider's kept fix, the system's own last fix, Wi-Fi and masts. The live
 * providers go on listening all the while and take over with their first fix.
 */
@androidx.compose.runtime.Composable
internal fun KeepFinding(on: Boolean, tick: Int, known: () -> Boolean, switchedOn: () -> Unit, found: (Location) -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(on, tick) {
        if (!on) return@LaunchedEffect
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val sp = c.getSharedPreferences("maps", 0); val ask = sp.getBoolean("beacons", false)
        // at once: the place it was last seen at, the masts and networks round it at the same time as the satellites
        savedFix(c)?.let { if (!known()) found(it) }
        hurryGps(c)
        if (ask) launch { networkFix(c, true)?.let { if (!known()) found(it) } }
        var n = 0
        while (true) {
            kotlinx.coroutines.delay(if (n == 0) 700L else minOf(2000L * n, 12_000L)); MapSeen.wait()
            if (known()) return@LaunchedEffect
            if (android.os.Build.VERSION.SDK_INT >= 28 && !lm.isLocationEnabled && locationOnWithPrivilege(c)) { switchedOn(); return@LaunchedEffect }
            (lastFix(c) ?: rootFix(c))?.let { if (!known()) found(it) }
            if (known()) return@LaunchedEffect
            if (n % 4 == 3) hurryGps(c)
            if (sp.getBoolean("beacons", false) && n > 0) networkFix(c)?.let { if (!known()) found(it) }
            n++
        }
    }
}

/**
 * While Maps is live and the phone's own providers have gone quiet (no sky in the metro, no network location without Google's services), the other ways are asked
 * again and again: [again] listens to the providers anew once a minute, the system's last fix and the masts are read, so the dot goes along with the person.
 * [heard] is when a provider last spoke (elapsedRealtime).
 */
@androidx.compose.runtime.Composable
internal fun KeepLive(on: Boolean, heard: () -> Long, again: () -> Unit, found: (Location) -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(on) {
        if (!on) return@LaunchedEffect
        val sp = c.getSharedPreferences("maps", 0)
        var seen: Pair<Double, Double>? = null; var n = 0
        while (true) {
            kotlinx.coroutines.delay(10_000L)
            if (SystemClock.elapsedRealtime() - heard() < 20_000L) { n = 0; continue }
            if (n % 6 == 0) again()
            lastFix(c)?.let(found)
            // what was read before is no news: the system keeps saying the same place when it knows no newer one
            rootFix(c)?.let { l -> val at = l.latitude to l.longitude; val old = seen; seen = at; if (old != null && old != at) { l.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos(); found(l) } }
            if (n % 3 == 0 && sp.getBoolean("beacons", false)) networkFix(c)?.let { l -> l.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos(); found(l) }
            n++
        }
    }
}

/** What the phone says about location, in one line, for the message shown when no fix comes. */
internal fun locationState(c: Context): String = runCatching {
    val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    fun yes(b: Boolean) = if (b) tr("on", "açık") else tr("off", "kapalı")
    val precise = ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val all = if (android.os.Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled else true
    tr("No fix. Location ", "Konum yok. Konum ") + yes(all) +
        " · GPS " + yes(LocationManager.GPS_PROVIDER in lm.getProviders(true)) +
        " · " + tr("network ", "ağ ") + yes(LocationManager.NETWORK_PROVIDER in lm.getProviders(true)) +
        " · " + if (precise) tr("precise", "kesin izin") else tr("approximate", "yaklaşık izin")
}.getOrDefault(tr("No fix", "Konum yok"))

/** The switch for finding the phone by Wi-Fi and masts, off until it is asked for (what is round it is asked of beacondb.net, and only while the phone itself gives no location). */
@androidx.compose.runtime.Composable
internal fun BeaconRow(c: Context) {
    val sp = c.getSharedPreferences("maps", 0)
    val on = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(sp.getBoolean("beacons", false)) }
    androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        androidx.compose.material3.Text(tr("Approximate location (Wi-Fi, phone masts)", "Tahmini konum (Wi-Fi, baz istasyonu)"), color = com.umutk.pulse.T.text, fontSize = 15.sp, modifier = androidx.compose.ui.Modifier.weight(1f))
        com.umutk.pulse.PSwitch(on.value, { on.value = it; sp.edit().putBoolean("beacons", it).apply() })
    }
}
