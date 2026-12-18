package com.umutk.pulse.extras.maps

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

/**
 * A place or a route handed in by another app: geo: (geo:41.0,29.0?z=15, geo:0,0?q=Galata Tower, geo:0,0?q=41.0,29.0(Home)),
 * google.navigation:q=…, and Google Maps / OpenStreetMap web links. Only what the link itself says is read; nothing in it is run.
 */
class MapLink(val lat: Double?, val lon: Double?, val zoom: Double?, val query: String?, val label: String?, val navigate: Boolean, val profile: String?)

object MapLinks {
    private val pair = Regex("""^\s*(-?\d{1,2}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)""")

    private fun dec(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)
    private fun coords(s: String?): Pair<Double, Double>? {
        val m = pair.find(s ?: return null) ?: return null
        val a = m.groupValues[1].toDoubleOrNull() ?: return null; val b = m.groupValues[2].toDoubleOrNull() ?: return null
        return if (a in -90.0..90.0 && b in -180.0..180.0) a to b else null
    }
    /** "41.0,29.0(Home)" → the point and its name; plain text → a search. */
    private fun q(raw: String?, navigate: Boolean, zoom: Double?, profile: String?, base: Pair<Double, Double>?): MapLink? {
        val s = raw?.let { dec(it) }?.trim().orEmpty()
        val c = coords(s)
        val label = Regex("""\(([^)]*)\)\s*$""").find(s)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
        return when {
            c != null -> MapLink(c.first, c.second, zoom, null, label, navigate, profile)
            s.isNotEmpty() -> MapLink(null, null, zoom, s.replace('+', ' '), null, navigate, profile)
            base != null && (base.first != 0.0 || base.second != 0.0) -> MapLink(base.first, base.second, zoom, null, null, navigate, profile)
            else -> null
        }
    }
    private fun mode(m: String?) = when (m) { "w", "walking" -> "foot"; "b", "bicycling", "l" -> "bike"; "d", "driving" -> "car"; else -> null }

    /** The first map link in a shared message, else its first "lat, lon" pair as a geo: link; null when it has neither. */
    fun fromText(t: String): Uri? {
        Regex("""https?://\S+""").findAll(t).map { it.value.trimEnd('.', ',', ')', ']') }.firstOrNull { u ->
            Regex("""^https?://(maps\.google\.com|maps\.app\.goo\.gl|goo\.gl/maps|(www\.)?google\.[a-z.]+/maps|(www\.)?openstreetmap\.org|osm\.org)""").containsMatchIn(u)
        }?.let { return Uri.parse(it) }
        val m = Regex("""(-?\d{1,2}\.\d{3,})\s*,\s*(-?\d{1,3}\.\d{3,})""").find(t) ?: return null
        return Uri.parse("geo:${m.groupValues[1]},${m.groupValues[2]}")
    }

    fun parse(u: Uri): MapLink? = runCatching {
        when (u.scheme?.lowercase()) {
            "geo" -> {
                // geo:lat,lon;u=…?z=…&q=…
                val ssp = u.schemeSpecificPart.orEmpty()
                val base = coords(ssp.substringBefore('?').substringBefore(';'))
                val params = ssp.substringAfter('?', "")
                val map = params.split('&').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
                q(map["q"], false, map["z"]?.toDoubleOrNull(), null, base)
            }
            "google.navigation" -> {
                val ssp = u.schemeSpecificPart.orEmpty()
                val map = ssp.split('&').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
                q(map["q"] ?: map["ll"], true, null, mode(map["mode"]), null)
            }
            "http", "https" -> web(u)
            else -> null
        }
    }.getOrNull()

    private fun web(u: Uri): MapLink? {
        val host = u.host.orEmpty().lowercase(); val path = u.path.orEmpty()
        if (host.endsWith("openstreetmap.org") || host == "osm.org") {
            val ml = u.getQueryParameter("mlat")?.toDoubleOrNull(); val mn = u.getQueryParameter("mlon")?.toDoubleOrNull()
            // #map=zoom/lat/lon
            val f = Regex("""map=(\d+(?:\.\d+)?)/(-?\d+(?:\.\d+)?)/(-?\d+(?:\.\d+)?)""").find(u.fragment.orEmpty())
            val z = f?.groupValues?.get(1)?.toDoubleOrNull()
            return when {
                ml != null && mn != null -> MapLink(ml, mn, z, null, null, false, null)
                f != null -> MapLink(f.groupValues[2].toDouble(), f.groupValues[3].toDouble(), z, null, null, false, null)
                else -> u.getQueryParameter("query")?.let { MapLink(null, null, null, it, null, false, null) }
            }
        }
        // Google Maps
        val nav = path.contains("/dir") || u.getQueryParameter("daddr") != null || u.getQueryParameter("destination") != null
        val prof = mode(u.getQueryParameter("travelmode") ?: u.getQueryParameter("dirflg"))
        val at = Regex("""@(-?\d+(?:\.\d+)?),(-?\d+(?:\.\d+)?)(?:,(\d+(?:\.\d+)?)z)?""").find(path)
        val zoom = at?.groupValues?.get(3)?.toDoubleOrNull()
        // the exact place of a /place/ link: !3d<lat>!4d<lon>
        val pin = Regex("""!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)""").find(u.toString())
        val name = Regex("""/(?:place|search)/([^/@]+)""").find(path)?.groupValues?.get(1)?.let { dec(it).replace('+', ' ') }
        if (pin != null) return MapLink(pin.groupValues[1].toDouble(), pin.groupValues[2].toDouble(), zoom ?: 17.0, null, name, nav, prof)
        val param = u.getQueryParameter("destination") ?: u.getQueryParameter("daddr") ?: u.getQueryParameter("query") ?: u.getQueryParameter("q") ?: u.getQueryParameter("ll")
        q(param, nav, zoom, prof, null)?.let { return it }
        if (name != null) return MapLink(null, null, zoom, name, null, nav, prof)
        if (nav) Regex("""/dir/(?:[^/]*/)?([^/@]+)""").find(path)?.groupValues?.get(1)?.let { return q(it, true, zoom, prof, null) }
        if (at != null) return MapLink(at.groupValues[1].toDouble(), at.groupValues[2].toDouble(), zoom, null, null, nav, prof)
        return null
    }

    /** A short link (maps.app.goo.gl, goo.gl/maps) is followed to the full Google Maps address, only reading where it points. */
    suspend fun expand(u: Uri): Uri = withContext(Dispatchers.IO) {
        var cur = u
        repeat(5) {
            val h = cur.host.orEmpty().lowercase()
            if (h != "maps.app.goo.gl" && h != "goo.gl") return@withContext cur
            val next = runCatching {
                val c = URL(cur.toString()).openConnection() as HttpURLConnection
                c.instanceFollowRedirects = false; c.requestMethod = "HEAD"; c.connectTimeout = 8000; c.readTimeout = 8000
                try { c.getHeaderField("Location") } finally { c.disconnect() }
            }.getOrNull() ?: return@withContext cur
            cur = Uri.parse(next)
        }
        cur
    }
}
