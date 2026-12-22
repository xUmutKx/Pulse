package com.umutk.pulse.extras.maps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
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
