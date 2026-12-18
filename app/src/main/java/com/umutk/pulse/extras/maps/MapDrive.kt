package com.umutk.pulse.extras.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One lane before a turn: the ways it goes (left, straight, slight right...) and whether it is one to be in for the turn. */
class Lane(val turns: List<String>, val on: Boolean)

/** A speed camera on the route: where, at which point of the route line, and its limit (0 when unknown). */
class SpeedCam(val lat: Double, val lon: Double, val idx: Int, val limit: Int)

/**
 * The driving extras of navigation: which lanes to be in before a turn, the exit number at a roundabout or a motorway exit, speed cameras
 * along the route (OpenStreetMap), and the voice that can be muted.
 */
object NavExtras {
    private const val UA = "Pulse-Maps/1.0 (Android)"

    fun muted(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getBoolean("nav_mute", false)
    fun setMuted(c: Context, on: Boolean) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putBoolean("nav_mute", on).apply()

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA); c.connectTimeout = 12000; c.readTimeout = 25000
        try { return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun post(url: String, body: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("User-Agent", UA); c.connectTimeout = 12000; c.readTimeout = 30000
        try { c.outputStream.use { it.write(body.toByteArray()) }; return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun lanesOf(a: JSONArray?): List<Lane> {
        if (a == null || a.length() < 2) return emptyList()
        return (0 until a.length()).map { i ->
            val l = a.getJSONObject(i); val ind = l.optJSONArray("indications")
            Lane((0 until (ind?.length() ?: 0)).map { ind!!.getString(it) }.ifEmpty { listOf("straight") }, l.optBoolean("valid", false))
        }
    }

    /**
     * The lanes and exit numbers for a car route's turns: the same trip asked of OSRM (which reads the lane markings of OpenStreetMap), each of
     * its turns matched to the route's turn within 40 m. The route's own exit numbers (Valhalla's signs) are kept.
     */
    suspend fun addLanes(r: Route) = withContext(Dispatchers.IO) {
        if (r.coords.size < 2 || r.steps.isEmpty()) return@withContext
        runCatching {
            val a = r.coords.first(); val b = r.coords.last()
            val o = JSONObject(get("https://routing.openstreetmap.de/routed-car/route/v1/driving/${a[0]},${a[1]};${b[0]},${b[1]}?overview=false&steps=true"))
            if (o.optString("code") != "Ok") return@runCatching
            class Hint(val lat: Double, val lon: Double, val lanes: List<Lane>, val exit: String)
            val hints = ArrayList<Hint>()
            val legs = o.getJSONArray("routes").getJSONObject(0).getJSONArray("legs")
            for (l in 0 until legs.length()) {
                val steps = legs.getJSONObject(l).getJSONArray("steps")
                var before: List<Lane> = emptyList()
                for (i in 0 until steps.length()) {
                    val st = steps.getJSONObject(i); val m = st.getJSONObject("maneuver"); val loc = m.getJSONArray("location")
                    val ints = st.optJSONArray("intersections")
                    // the lanes on the way into this turn: at the turn itself, else at the last crossing before it
                    val here = lanesOf(ints?.optJSONObject(0)?.optJSONArray("lanes")).ifEmpty { before }
                    val type = m.optString("type")
                    val exit = when {
                        type == "roundabout" || type == "rotary" -> m.optInt("exit", 0).takeIf { it > 0 }?.toString().orEmpty()
                        else -> st.optString("exits").substringBefore(';')
                    }
                    hints += Hint(loc.getDouble(1), loc.getDouble(0), here, exit)
                    before = lanesOf(ints?.optJSONObject((ints.length() - 1).coerceAtLeast(0))?.optJSONArray("lanes"))
                }
            }
            for (s in r.steps) {
                if (s.type == "depart" || s.type == "arrive") continue
                val h = hints.minByOrNull { MapNav.meters(s.lat, s.lon, it.lat, it.lon) } ?: continue
                if (MapNav.meters(s.lat, s.lon, h.lat, h.lon) > 40) continue
                if (s.lanes.isEmpty() && h.lanes.any { it.on } && h.lanes.any { !it.on }) s.lanes = h.lanes
                if (s.exit.isEmpty()) s.exit = h.exit
            }
        }
    }

    /** The speed cameras within 35 m of the route line (OpenStreetMap's highway=speed_camera), in the route's order. */
    suspend fun cameras(r: Route): List<SpeedCam> = withContext(Dispatchers.IO) {
        runCatching {
            // the line sampled about every 150 m (at most 350 points), for Overpass's "around a line"
            val pts = ArrayList<DoubleArray>(); var acc = 0.0
            for (i in r.coords.indices) {
                if (i > 0) acc += MapNav.meters(r.coords[i - 1][1], r.coords[i - 1][0], r.coords[i][1], r.coords[i][0])
                if (i == 0 || acc >= 150 || i == r.coords.lastIndex) { pts += r.coords[i]; acc = 0.0 }
            }
            val step = (pts.size / 350.0).coerceAtLeast(1.0)
            val use = (0 until (pts.size / step).toInt()).map { pts[(it * step).toInt()] } + listOf(pts.last())
            val line = use.joinToString(",") { "%.5f,%.5f".format(java.util.Locale.US, it[1], it[0]) }
            val q = "[out:json][timeout:25];node(around:${if (step > 1.5) 60 else 35},$line)[\"highway\"=\"speed_camera\"];out body;"
            val els = JSONObject(post("https://overpass-api.de/api/interpreter", "data=" + URLEncoder.encode(q, "UTF-8"))).getJSONArray("elements")
            (0 until els.length()).map { els.getJSONObject(it) }.map { e ->
                val lat = e.getDouble("lat"); val lon = e.getDouble("lon")
                val lim = e.optJSONObject("tags")?.optString("maxspeed").orEmpty().filter { it.isDigit() }.toIntOrNull() ?: 0
                SpeedCam(lat, lon, MapNav.nearest(lat, lon, r.coords, 0), lim)
            }.sortedBy { it.idx }
        }.getOrDefault(emptyList())
    }

    const val SRC = "pulse-cams"
    const val LAYER = "pulse-cams-pin"

    /** A small camera sign: an orange rounded square with a black camera body and lens. */
    fun camBitmap(dens: Float): Bitmap {
        val s = (30 * dens).toInt()
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFFFFFFF.toInt(); c.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), s * .22f, s * .22f, p)
        p.color = 0xFFF59E0B.toInt(); c.drawRoundRect(RectF(s * .08f, s * .08f, s * .92f, s * .92f), s * .18f, s * .18f, p)
        p.color = 0xFF111111.toInt(); c.drawRoundRect(RectF(s * .2f, s * .34f, s * .8f, s * .74f), s * .08f, s * .08f, p)
        c.drawRect(RectF(s * .36f, s * .26f, s * .56f, s * .36f), p)
        p.color = 0xFFF59E0B.toInt(); c.drawCircle(s * .5f, s * .54f, s * .12f, p)
        p.color = 0xFF111111.toInt(); c.drawCircle(s * .5f, s * .54f, s * .06f, p)
        return b
    }

    fun install(s: org.maplibre.android.maps.Style, dens: Float) {
        runCatching {
            if (s.getImage("pulse-cam") == null) s.addImage("pulse-cam", camBitmap(dens))
            if (s.getSource(SRC) == null) s.addSource(GeoJsonSource(SRC, "{\"type\":\"FeatureCollection\",\"features\":[]}"))
            if (s.getLayer(LAYER) == null) s.addLayer(SymbolLayer(LAYER, SRC).withProperties(
                PropertyFactory.iconImage("pulse-cam"), PropertyFactory.iconAllowOverlap(true), PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(10, 0.55f), Expression.stop(16, 1f)))))
        }
    }

    fun show(s: org.maplibre.android.maps.Style, cams: List<SpeedCam>) {
        val f = JSONArray()
        cams.forEach { f.put(JSONObject().put("type", "Feature").put("properties", JSONObject())
            .put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(it.lon).put(it.lat)))) }
        runCatching { (s.getSource(SRC) as? GeoJsonSource)?.setGeoJson(JSONObject().put("type", "FeatureCollection").put("features", f).toString()) }
    }

    /** The spoken warning for a camera ahead. */
    fun warnText(d: Double, limit: Int) = tr("Speed camera in ${MapNav.distText(d)}", "${MapNav.distText(d)} ileride hız kamerası") +
        if (limit > 0) tr(", limit $limit", ", sınır $limit") else ""

    private fun angleOf(t: String) = when (t) {
        "slight right" -> 40f; "right" -> 90f; "sharp right" -> 135f; "uturn" -> -180f
        "slight left" -> -40f; "left" -> -90f; "sharp left" -> -135f; else -> 0f
    }

    /** One lane's arrows, drawn: bright when it is a lane for the turn, faint when not. */
    @Composable
    fun LaneArrows(l: Lane, size: Dp = 26.dp) {
        val ink = if (l.on) Color.White else Color.White.copy(alpha = .32f)
        Canvas(Modifier.size(size)) {
            val w = this.size.width; val h = this.size.height; val sw = w * .1f
            for (t in l.turns) {
                val a = angleOf(t)
                val base = Offset(w / 2, h * .95f); val mid = Offset(w / 2, h * .5f)
                val len = h * .36f
                val rad = Math.toRadians((a - 90).toDouble())
                val end = if (a == -180f) Offset(w * .22f, h * .7f) else Offset(mid.x + (cos(rad) * len).toFloat(), mid.y + (sin(rad) * len).toFloat())
                val p = Path().apply {
                    moveTo(base.x, base.y); lineTo(mid.x, mid.y)
                    if (a == -180f) { cubicTo(mid.x, h * .12f, w * .22f, h * .12f, end.x, end.y) } else lineTo(end.x, end.y)
                }
                drawPath(p, ink, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // the head: two short strokes back from the tip
                val dir = if (a == -180f) PI / 2 else rad
                val hl = w * .18f
                for (side in listOf(-1, 1)) {
                    val b2 = dir + PI + side * PI / 5
                    drawLine(ink, end, Offset(end.x + (cos(b2) * hl).toFloat(), end.y + (sin(b2) * hl).toFloat()), sw, StrokeCap.Round)
                }
            }
        }
    }

    /** The row of lanes under the turn card, and the exit number in a sign when there is one. */
    @Composable
    fun LanesBar(st: RouteStep?, modifier: Modifier = Modifier) {
        if (st == null || (st.lanes.isEmpty() && st.exit.isEmpty())) return
        Row(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xE6101418)).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (st.exit.isNotEmpty()) {
                val round = st.type == "roundabout" || st.type == "rotary" || st.text.contains("kavşak", true) || st.text.contains("roundabout", true)
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(if (round) Color(0xFF2B6CB0) else Color(0xFF0B6B3A)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text((if (round) tr("Exit ", "Çıkış ") else tr("Exit ", "Çıkış ")) + st.exit, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            st.lanes.forEachIndexed { i, l ->
                if (i > 0) Box(Modifier.size(width = 1.dp, height = 22.dp).background(Color.White.copy(alpha = .25f)))
                LaneArrows(l)
            }
        }
    }

    /** The camera ahead, as a chip: its sign, how far, and the limit. */
    @Composable
    fun CamChip(d: Double, limit: Int, modifier: Modifier = Modifier) {
        Row(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xF0F59E0B)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(20.dp)) {
                val s = this.size.width
                drawRoundRect(Color(0xFF111111), Offset(s * .1f, s * .3f), androidx.compose.ui.geometry.Size(s * .8f, s * .45f), androidx.compose.ui.geometry.CornerRadius(s * .08f))
                drawRect(Color(0xFF111111), Offset(s * .32f, s * .2f), androidx.compose.ui.geometry.Size(s * .22f, s * .12f))
                drawCircle(Color(0xFFF59E0B), s * .13f, Offset(s * .5f, s * .52f))
            }
            Text(" " + MapNav.distText(d), color = Color(0xFF111111), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (limit > 0) Box(Modifier.padding(start = 8.dp).size(26.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFD32F2F)).padding(3.dp)) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Text("$limit", color = Color(0xFF111111), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
