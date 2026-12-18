package com.umutk.pulse.extras.maps

import android.graphics.Color
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.maps.Style
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** The earthquakes of the last day and a half: Turkey's from AFAD, the rest of the world (and AFAD's stand-in) from EMSC. */
object MapQuake {
    class Quake(val lat: Double, val lon: Double, val mag: Double, val at: Long, val where: String, val depth: Double)
    const val LAYER = "pulse-quake"
    @Volatile var last: List<Quake> = emptyList(); private var lastAt = 0L

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 20000; c.setRequestProperty("User-Agent", "Pulse-Maps")
        return c.inputStream.bufferedReader().use { it.readText() }
    }
    private fun time(s: String): Long = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s.substringBefore('.').removeSuffix("Z"))!!.time
    }.getOrDefault(0L)

    suspend fun load(): List<Quake> = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - lastAt < 5 * 60_000 && last.isNotEmpty()) return@withContext last
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val end = System.currentTimeMillis(); val start = end - 36 * 3600_000L
        val out = ArrayList<Quake>()
        // AFAD: Turkey and around it
        runCatching {
            val a = JSONArray(get("https://deprem.afad.gov.tr/apiv2/event/filter?start=${fmt.format(java.util.Date(start))}&end=${fmt.format(java.util.Date(end))}&minmag=1.5&orderby=timedesc&limit=400"))
            for (i in 0 until a.length()) { val o = a.getJSONObject(i)
                val m = o.optString("magnitude").toDoubleOrNull() ?: continue
                out += Quake(o.optString("latitude").toDouble(), o.optString("longitude").toDouble(), m, time(o.optString("date")),
                    listOf(o.optString("district"), o.optString("province")).filter { it.isNotBlank() && it != "null" }.joinToString(", ").ifBlank { o.optString("location") }, o.optString("depth").toDoubleOrNull() ?: 0.0)
            }
        }
        // EMSC: the world (M2.5 and up), and Turkey's small ones when AFAD did not answer
        runCatching {
            val o = JSONObject(get("https://www.seismicportal.eu/fdsnws/event/1/query?format=json&limit=500&minmag=${if (out.isEmpty()) 1.5 else 2.5}&start=${fmt.format(java.util.Date(start))}"))
            val f = o.getJSONArray("features")
            for (i in 0 until f.length()) { val p = f.getJSONObject(i).getJSONObject("properties")
                val q = Quake(p.getDouble("lat"), p.getDouble("lon"), p.optDouble("mag", 0.0), time(p.optString("time")), p.optString("flynn_region").lowercase().replaceFirstChar { it.uppercase() }, p.optDouble("depth", 0.0))
                if (out.none { Math.abs(it.lat - q.lat) < .15 && Math.abs(it.lon - q.lon) < .15 && Math.abs(it.at - q.at) < 120_000 }) out += q
            }
        }
        if (out.isNotEmpty()) { last = out.sortedByDescending { it.at }; lastAt = System.currentTimeMillis() }
        last
    }

    fun ago(at: Long): String {
        val m = ((System.currentTimeMillis() - at) / 60_000).coerceAtLeast(0)
        return when { m < 60 -> tr("$m min ago", "$m dk önce"); m < 24 * 60 -> tr("${m / 60} h ago", "${m / 60} sa önce"); else -> tr("${m / 1440} d ago", "${m / 1440} gün önce") }
    }

    /** draws them: a circle as big as the shake, red within the hour, orange the same day, yellow before; the magnitude on the bigger ones */
    fun show(s: Style, on: Boolean, qs: List<Quake>) = runCatching {
        if (!on) { s.getLayer("$LAYER-t")?.let { s.removeLayer(it) }; s.getLayer(LAYER)?.let { s.removeLayer(it) }; s.getSource(LAYER)?.let { s.removeSource(it) }; return@runCatching }
        val now = System.currentTimeMillis()
        val fc = JSONObject().put("type", "FeatureCollection").put("features", JSONArray().apply { qs.forEachIndexed { i, q ->
            put(MapNav.pointJson(q.lat, q.lon, JSONObject().put("m", q.mag).put("i", i).put("t", "%.1f".format(Locale.US, q.mag)).put("a", ((now - q.at) / 60_000).toDouble())))
        } }).toString()
        (s.getSource(LAYER) as? GeoJsonSource)?.setGeoJson(fc) ?: s.addSource(GeoJsonSource(LAYER, fc))
        if (s.getLayer(LAYER) == null) {
            s.addLayer(CircleLayer(LAYER, LAYER).withProperties(
                PropertyFactory.circleRadius(Expression.interpolate(Expression.linear(), Expression.get("m"), Expression.stop(1.5, 3f), Expression.stop(4, 9f), Expression.stop(6, 22f), Expression.stop(8, 40f))),
                PropertyFactory.circleColor(Expression.step(Expression.get("a"), Expression.color(Color.parseColor("#E53935")), Expression.stop(60, Expression.color(Color.parseColor("#FB8C00"))), Expression.stop(1440, Expression.color(Color.parseColor("#FDD835"))))),
                PropertyFactory.circleOpacity(.7f), PropertyFactory.circleStrokeColor(Color.WHITE), PropertyFactory.circleStrokeWidth(1.2f)))
            s.addLayer(SymbolLayer("$LAYER-t", LAYER).withProperties(
                PropertyFactory.textField(Expression.get("t")), PropertyFactory.textSize(11f), PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(Color.BLACK), PropertyFactory.textHaloWidth(1.2f), PropertyFactory.textAllowOverlap(true)).apply {
                setFilter(Expression.gte(Expression.get("m"), Expression.literal(3.5)))
            })
        }
    }
}
