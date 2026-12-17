package com.umutk.pulse.extras.maps

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A bus, tram or metro stop near a place: its name, the lines that stop there (OSM route_ref) and how far it is. */
class Stop(val name: String, val lines: String, val lat: Double, val lon: Double, val meters: Double, val kind: String)

/** What OpenStreetMap knows of a place: opening hours, phone, website, what kind of place it is, and the stops around it. */
class PlaceInfo(val kind: String, val hours: String, val phone: String, val web: String, val stops: List<Stop>)

/**
 * The place page's details, read once per place from the public Overpass API (OpenStreetMap data, fair use: one small query when a card opens).
 * The element is the named one closest to the pin within 60 m; the stops are bus stops, tram stops and stations within 500 m, nearest first.
 */
object MapPlaceInfo {
    private val cache = HashMap<String, PlaceInfo>()

    private fun post(q: String): String {
        val c = URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)")
        c.connectTimeout = 12000; c.readTimeout = 25000
        try {
            c.outputStream.use { it.write(("data=" + URLEncoder.encode(q, "UTF-8")).toByteArray()) }
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    suspend fun load(p: Place): PlaceInfo? = withContext(Dispatchers.IO) {
        val key = "%.5f,%.5f".format(p.lat, p.lon)
        cache[key]?.let { return@withContext it }
        runCatching {
            val q = "[out:json][timeout:20];(" +
                "nwr(around:60,${p.lat},${p.lon})[name];" +
                "node(around:500,${p.lat},${p.lon})[highway=bus_stop];" +
                "node(around:500,${p.lat},${p.lon})[railway~\"^(tram_stop|station|halt|subway_entrance)$\"];" +
                ");out tags center 60;"
            val a = JSONObject(post(q)).getJSONArray("elements")
            var best: JSONObject? = null; var bestD = Double.MAX_VALUE
            val stops = ArrayList<Stop>()
            for (i in 0 until a.length()) {
                val e = a.getJSONObject(i)
                val t = e.optJSONObject("tags") ?: continue
                val lat = if (e.has("lat")) e.optDouble("lat") else e.optJSONObject("center")?.optDouble("lat") ?: continue
                val lon = if (e.has("lon")) e.optDouble("lon") else e.optJSONObject("center")?.optDouble("lon") ?: continue
                val d = MapNav.meters(p.lat, p.lon, lat, lon)
                val stopKind = when {
                    t.optString("highway") == "bus_stop" -> "bus"
                    t.optString("railway") == "tram_stop" -> "tram"
                    t.has("railway") -> "train"
                    else -> ""
                }
                if (stopKind.isNotEmpty()) {
                    val n = t.optString("name").ifBlank { t.optString("ref") }
                    if (n.isNotBlank() && d > 5) stops += Stop(n, t.optString("route_ref").replace(";", ", "), lat, lon, d, stopKind)
                } else if (d < bestD && t.length() > 1) { best = t; bestD = d }
            }
            val b = best
            fun tag(vararg k: String) = k.firstNotNullOfOrNull { n -> b?.optString(n)?.takeIf { it.isNotBlank() } }.orEmpty()
            val kind = tag("amenity", "shop", "tourism", "leisure", "office", "craft", "healthcare").replace('_', ' ')
            PlaceInfo(
                kind, tag("opening_hours"), tag("phone", "contact:phone"), tag("website", "contact:website", "url"),
                stops.distinctBy { it.name + it.kind }.sortedBy { it.meters }.take(5),
            ).also { cache[key] = it }
        }.getOrNull()
    }

    /**
     * A quick read of an OpenStreetMap `opening_hours` string for right now: true (open), false (closed) or null (can't tell).
     * Handles the everyday cases — 24/7, day ranges/lists (Mo-Fr, Mo,We,Fr), several time ranges, a day marked off, and ranges
     * that run past midnight. Anything fancier (public holidays, weeks of the month) falls through to null, so no wrong badge is shown.
     */
    fun openNow(raw: String): Boolean? {
        val h = raw.trim().lowercase(); if (h.isEmpty()) return null
        if (h.replace(" ", "") == "24/7") return true
        if (Regex("ph|week|:\\s*\"|easter|sunrise|sunset").containsMatchIn(h)) return null
        val cal = java.util.Calendar.getInstance()
        val dow = (cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7 // Mo=0 … Su=6
        val mins = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val days = listOf("mo", "tu", "we", "th", "fr", "sa", "su")
        fun dayMatches(dp: String): Boolean {
            val d = dp.trim()
            if (d.isEmpty() || d == "mo-su" || d == "daily") return true
            for (tok in d.split(",")) {
                val t = tok.trim(); if (t.isEmpty()) continue
                if (t.contains("-")) {
                    val a = days.indexOf(t.substringBefore("-").take(2)); val b = days.indexOf(t.substringAfter("-").take(2))
                    if (a >= 0 && b >= 0) { if (a <= b) { if (dow in a..b) return true } else if (dow >= a || dow <= b) return true }
                } else if (days.indexOf(t.take(2)) == dow) return true
            }
            return false
        }
        var sawToday = false
        for (ruleRaw in h.split(";")) {
            val rule = ruleRaw.trim(); if (rule.isEmpty()) continue
            val m = Regex("\\d{1,2}:\\d{2}").find(rule)
            val dayPart = if (m != null) rule.substring(0, m.range.first).trim() else rule.replace("off", "").replace("closed", "").trim()
            val timePart = if (m != null) rule.substring(m.range.first) else ""
            if (!dayMatches(dayPart)) continue
            sawToday = true
            if (m == null && (rule.contains("off") || rule.contains("closed"))) return false
            for (r in Regex("(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})").findAll(timePart)) {
                val (sh, sm, eh, em) = r.destructured
                val s = sh.toInt() * 60 + sm.toInt(); var e = eh.toInt() * 60 + em.toInt()
                if (e <= s) e += 24 * 60 // runs past midnight
                val nowAdj = if (mins < s) mins + 24 * 60 else mins
                if (mins in s..e || (e > 24 * 60 && nowAdj in s..e)) return true
            }
        }
        return if (sawToday) false else null
    }
}
