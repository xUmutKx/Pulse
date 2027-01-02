package com.umutk.pulse.extras.maps

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Tekirdağ's live buses and dolmuş from Tekirdağ Kart's transport service (Akıllı Biletim). Its answers bring the way each bus heads,
 * which the operator's web page leaves out. The key is the service's public client key; no account is used.
 *
 * Two things the service needs: the token is good for two hours (asked again before it ends, or on a refusal), and it is only taken by the
 * server that gave it, so that server's cookie goes with every call (without it most calls answer 401).
 */
internal object TekirdagKart {
    private const val BASE = "https://webservice.akillibiletim.com/AbysCoreApiv2/"
    private const val KEY = "aLfwzM8ENjcPf2l8NEDXvpXqx1wHTMvwUzXRu7mH0NuI8uFQ7ZGXPNOhhjrjs0YKUrt2m969kpD0QDzat/0RMQzkZ2g31pKADgZM7iJVrZk="
    private const val TURKEY = 3 * 3600_000L

    private class Pass(val token: String, val cookie: String, val until: Long)
    @Volatile private var pass: Pass? = null

    @Synchronized private fun login(): Pass {
        pass?.takeIf { System.currentTimeMillis() < it.until }?.let { return it }
        val c = URL(BASE + "token").openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 8000; c.readTimeout = 15000
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            c.setRequestProperty("publicAPIKey", KEY); c.setRequestProperty("X-AuthKey", "TEKIRDAG-KART")
            c.outputStream.use { it.write("grant_type=client_credentials&Language=tr-TR&CityCode=106".toByteArray()) }
            val o = JSONObject(LiveFeed.body(c))
            val cookie = c.headerFields.filterKeys { it.equals("Set-Cookie", true) }.values.flatten().joinToString("; ") { it.substringBefore(';') }
            val life = o.optLong("expires_in", 7200L)
            return Pass(o.getString("access_token"), cookie, System.currentTimeMillis() + (life - 120) * 1000).also { pass = it }
        } finally { c.disconnect() }
    }

    private fun get(path: String, again: Boolean = true): JSONObject {
        val p = login()
        val c = URL(BASE + "Avl/Get/" + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000; c.readTimeout = 15000; c.useCaches = false
            c.setRequestProperty("Authorization", "Bearer " + p.token); c.setRequestProperty("Accept", "application/json")
            if (p.cookie.isNotEmpty()) c.setRequestProperty("Cookie", p.cookie)
            if (c.responseCode == 401 && again) { pass = null; return get(path, false) }
            return JSONObject(LiveFeed.body(c))
        } finally { c.disconnect() }
    }

    /** Line codes are written with stray spaces on both sides: they are compared without any. */
    private fun key(code: String) = code.uppercase(Locale("tr", "TR")).filterNot { it.isWhitespace() }

    @Volatile private var routes: Map<String, Int>? = null
    private val variants = ConcurrentHashMap<Int, List<Int>>()

    private fun routeId(code: String): Int? {
        val all = routes ?: run {
            val a = get("AllRouteShorts").getJSONObject("Result").getJSONArray("Routes")
            (0 until a.length()).associate { i -> a.getJSONObject(i).let { key(it.getString("RouteCode")) to it.getInt("Id") } }.also { routes = it }
        }
        return all[key(code)]
    }

    private fun variantsOf(route: Int): List<Int> = variants[route] ?: run {
        val a = get("RouteByRouteId?RouteIds=" + URLEncoder.encode(route.toString(), "UTF-8")).getJSONObject("Result").getJSONArray("Route").getJSONObject(0).getJSONArray("RouteVariants")
        (0 until a.length()).map { a.getJSONObject(it).getInt("Id") }.also { variants[route] = it }
    }

    /** The buses of the line with this [code], both ways; null when the service does not know the line or does not answer. */
    fun live(code: String): List<LiveRaw>? {
        return runCatching {
            val route = routeId(code) ?: return@runCatching null
            variantsOf(route).flatMap { v ->
                val o = get("RouteVariantVehicle?RouteVariantId=$v")
                when (o.optInt("StatusCode")) {
                    400 -> emptyList()          // no bus on the road this way
                    200 -> parse(o)
                    else -> throw LiveOdd()
                }
            }
        }.getOrNull()
    }

    private fun parse(o: JSONObject): List<LiveRaw> {
        val a = o.getJSONObject("Result").getJSONArray("RouteVehicles")
        return (0 until a.length()).mapNotNull { i ->
            val b = a.getJSONObject(i)
            val at = JSONObject(b.getString("Geom")).getJSONObject("geometry").getJSONArray("coordinates")
            val lon = at.getDouble(0); val lat = at.getDouble(1)
            if (lat == 0.0) return@mapNotNull null
            // the time is Turkey's own although it is written with a Z
            val written = StampClock.utc(b.optString("EditDate"))
            LiveRaw(b.optString("LicencePlate"), lat, lon, b.optDouble("GpsDir", 0.0).toFloat(), b.optInt("Speed"), if (written > 0) written - TURKEY else 0L, known = !b.optDouble("GpsDir").isNaN())
        }
    }
}
