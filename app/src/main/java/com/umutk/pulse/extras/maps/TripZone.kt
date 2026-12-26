package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/** The clock on the wall where a trip starts: a time is picked and read in it, wherever the phone is. */
internal object TripZone {
    private val known = ConcurrentHashMap<String, TimeZone>()
    private val TR: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")
    private fun key(lat: Double, lon: Double) = "${Math.floor(lat * 4).toInt()}/${Math.floor(lon * 4).toInt()}"
    private fun turkey(lat: Double, lon: Double) = lat in 36.9..41.2 && lon in 27.6..41.5 || IstRail.inArea(lat, lon) || Tekulas.inArea(lat, lon)

    fun keep(lat: Double, lon: Double, z: TimeZone) { known[key(lat, lon)] = z }
    fun at(lat: Double, lon: Double): TimeZone = if (turkey(lat, lon)) TR else known[key(lat, lon)] ?: TimeZone.getDefault()

    /** Asks for it where it is not known yet (Transitous knows every place's). */
    suspend fun learn(lat: Double, lon: Double): TimeZone { if (!turkey(lat, lon) && known[key(lat, lon)] == null) withContext(Dispatchers.IO) { runCatching {
        val c = URL("https://api.transitous.org/api/v1/reverse-geocode?place=%.2f,%.2f".format(java.util.Locale.US, lat, lon)).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)"); c.connectTimeout = 8_000; c.readTimeout = 8_000
        val a = JSONArray(try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() })
        (0 until a.length()).firstNotNullOfOrNull { a.optJSONObject(it)?.optString("tz")?.takeIf { z -> z.isNotBlank() } }?.let { keep(lat, lon, TimeZone.getTimeZone(it)) } } }
        return at(lat, lon) }
}
