package com.umutk.pulse.extras.maps

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * OpenStreetMap's Overpass API with its public mirrors: when one is busy (429), down or too slow (504), the next one answers.
 * The main server alone turned away the rail network's big query often, and then only the built-in Marmaray was left on the map.
 */
object Overpass {
    private const val UA = "Pulse-Maps/1.0 (Android)"
    private val SERVERS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter",
    )
    @Volatile private var good = 0

    /** The answer to [q] (Overpass QL), from the first server that gives a whole JSON answer. */
    fun query(q: String, readTimeoutMs: Int = 30000): String {
        var last: Exception? = null
        val order = SERVERS.indices.map { (it + good) % SERVERS.size }
        for (i in order) {
            try {
                val c = URL(SERVERS[i]).openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.doOutput = true
                c.setRequestProperty("User-Agent", UA)
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                c.connectTimeout = 12000; c.readTimeout = readTimeoutMs
                try {
                    c.outputStream.use { it.write(("data=" + URLEncoder.encode(q, "UTF-8")).toByteArray()) }
                    if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
                    val txt = c.inputStream.bufferedReader().use { it.readText() }
                    // a timed-out query comes back 200 with a "remark" and no elements: not an answer
                    if (!txt.trimStart().startsWith("{") || (txt.contains("\"remark\"") && txt.contains("runtime error"))) throw java.io.IOException("partial answer")
                    good = i
                    return txt
                } finally { c.disconnect() }
            } catch (e: Exception) { last = e }
        }
        throw last ?: java.io.IOException("no Overpass server")
    }
}
