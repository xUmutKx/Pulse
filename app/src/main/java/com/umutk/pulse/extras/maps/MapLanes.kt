package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The lanes before a turn, all of them in a row: the ones to be in bright, the others faint. They are read from the road markings of
 * OpenStreetMap; where a road has none on the map they are worked out from how many lanes it has and to which side the way leaves it.
 */
object NavLanes {
    private val WAYS = linkedMapOf(4 to "sharp left", 8 to "left", 16 to "slight left", 2 to "straight", 32 to "slight right", 64 to "right", 128 to "sharp right", 256 to "uturn")

    /** What Valhalla's number for a turn is called here, and to which side it goes. */
    fun turn(kind: Int): Pair<String, String> = when (kind) {
        1, 2, 3 -> "depart" to ""; 4, 5, 6 -> "arrive" to ""
        9 -> "turn" to "slight right"; 10 -> "turn" to "right"; 11 -> "turn" to "sharp right"; 12, 13 -> "turn" to "uturn"; 14 -> "turn" to "sharp left"; 15 -> "turn" to "left"; 16 -> "turn" to "slight left"
        18 -> "on ramp" to "slight right"; 19 -> "on ramp" to "slight left"; 20 -> "off ramp" to "slight right"; 21 -> "off ramp" to "slight left"
        23 -> "fork" to "slight right"; 24 -> "fork" to "slight left"; 26 -> "roundabout" to ""
        else -> "turn" to ""
    }

    /** Which way a turn goes, as an angle: 0 ahead, right of it above, left of it below nought; null when it is not told. */
    private fun angle(kind: Int): Float? = when (kind) { 8, 17, 22 -> 0f; 9, 18, 20, 23 -> 40f; 10 -> 90f; 11 -> 135f; 16, 19, 21, 24 -> -40f; 15 -> -90f; 14 -> -135f; 12, 13 -> -180f; else -> null }
    private fun angle(way: String) = when (way) { "slight right" -> 40f; "right" -> 90f; "sharp right" -> 135f; "uturn" -> -180f; "slight left" -> -40f; "left" -> -90f; "sharp left" -> -135f; else -> 0f }

    /** The lanes as Valhalla tells them: each way a bit, with the ones that lead on and the best ones marked. */
    fun read(a: JSONArray?, kind: Int): List<Lane> {
        if (a == null || a.length() < 2) return emptyList()
        val masks = (0 until a.length()).map { a.getJSONObject(it) }
        fun ways(m: Int) = WAYS.filterKeys { m and it != 0 }.values.toList()
        var out = masks.map { o -> val go = o.optInt("active").let { if (it != 0) it else o.optInt("valid") }; Lane(ways(o.optInt("directions")).ifEmpty { listOf("straight") }, go != 0, ways(go).firstOrNull().orEmpty()) }
        // told without saying which: the lanes whose arrow goes the way of the turn
        if (out.none { it.on }) { val want = angle(kind) ?: return emptyList(); out = out.map { l -> val u = l.turns.minByOrNull { abs(angle(it) - want) }!!; if (abs(angle(u) - want) <= 51f && (want == 0f) == (angle(u) == 0f)) Lane(l.turns, true, u) else l } }
        return if (out.any { it.on } && out.any { !it.on }) out else emptyList()
    }

    /** For the turns of a car's route whose lanes nobody has drawn: how many the road has there, and the ones on the side the way leaves by. */
    suspend fun count(r: Route) = withContext(Dispatchers.IO) {
        val bare = r.steps.filter { it.lanes.isEmpty() && it.idx in 1 until r.coords.size && side(it) != 0 }
        if (r.profile != "car" || bare.isEmpty() || r.meters > 900_000) return@withContext
        runCatching {
            // a route that Valhalla made is walked again road by road; any other line is laid onto the roads first, which is only done for one of a town's size
            val own = r.steps.any { it.kind >= 0 }; if (!own && (r.meters > 120_000 || r.coords.size > 12_000)) return@runCatching
            val ask = JSONObject().put("encoded_polyline", line(r.coords)).put("shape_match", if (own) "edge_walk" else "map_snap").put("costing", "auto")
                .put("filters", JSONObject().put("action", "include").put("attributes", JSONArray(listOf("edge.lane_count", "edge.begin_shape_index", "edge.end_shape_index", "matched.edge_index"))))
            val o = JSONObject(post("https://valhalla1.openstreetmap.de/trace_attributes", ask.toString())); val e = o.optJSONArray("edges") ?: return@runCatching
            // the lanes of the road that leads to each point of the line
            val n = IntArray(r.coords.size); val m = o.optJSONArray("matched_points")
            if (own) for (i in 0 until e.length()) { val q = e.getJSONObject(i); for (k in q.optInt("begin_shape_index") + 1..minOf(q.optInt("end_shape_index"), n.size - 1)) n[k] = q.optInt("lane_count") }
            else if (m != null) for (i in 1 until minOf(m.length(), n.size)) { val q = m.getJSONObject(i - 1).optInt("edge_index", -1); if (q in 0 until e.length()) n[i] = e.getJSONObject(q).optInt("lane_count") }
            for (s in bare) { val c = n[s.idx]; if (c in 2..8) s.lanes = guess(c, s) }
        }
    }

    /** To which side the way leaves the road here: 1 right, -1 left, 0 neither or not known. */
    private fun side(s: RouteStep) = when { s.type == "roundabout" || s.type == "rotary" || s.type == "merge" || s.type == "arrive" || s.type == "depart" || s.modifier == "uturn" -> 0; s.modifier.contains("right") -> 1; s.modifier.contains("left") -> -1; else -> 0 }

    private fun guess(n: Int, s: RouteStep): List<Lane> {
        val d = side(s); val fork = s.type == "fork"; val go = if (fork) (n + 1) / 2 else 1; val way = if (fork) (if (d > 0) "slight right" else "slight left") else s.modifier
        // where the road splits half of the lanes go each way; at a turn or an exit it is the outermost, and on a road of two that one goes on ahead as well
        return List(n) { i -> val at = if (d > 0) n - 1 - i else i; if (at < go) Lane(if (!fork && n == 2 && s.type == "turn") listOf("straight", way) else listOf(way), true, way) else Lane(listOf(if (fork) (if (d > 0) "slight left" else "slight right") else "straight"), false) }
    }

    private fun post(u: String, body: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 12_000; c.readTimeout = 25_000; c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json"); c.setRequestProperty("User-Agent", "Pulse-Maps/1.0 (Android)")
        try { c.outputStream.use { it.write(body.toByteArray()) }; return c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    /** The line written the way Valhalla reads it: millionths of a degree, each point as the step from the one before. */
    private fun line(p: List<DoubleArray>): String {
        val b = StringBuilder(p.size * 6); var la = 0L; var lo = 0L
        fun put(v: Long) { var x = if (v < 0) (v shl 1).inv() else v shl 1; while (x >= 32) { b.append(((x and 31) or 32).plus(63).toInt().toChar()); x = x shr 5 }; b.append((x + 63).toInt().toChar()) }
        for (q in p) { val a = Math.round(q[1] * 1e6); val o = Math.round(q[0] * 1e6); put(a - la); put(o - lo); la = a; lo = o }
        return b.toString()
    }

    /** The one of a lane's ways that is taken here. */
    private fun used(l: Lane, kind: Int): String = if (!l.on) "" else if (l.use in l.turns) l.use else { val want = angle(kind) ?: 0f; l.turns.minByOrNull { abs(angle(it) - want) }.orEmpty() }

    /** One lane's arrow in a square of [s] at [x], [y]: the way to take bright and on top, any other faint. */
    fun paint(cv: Canvas, l: Lane, x: Float, y: Float, s: Float, kind: Int, ink: Int = 0xFFFFFFFF.toInt()) {
        val use = used(l, kind)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .125f; strokeJoin = Paint.Join.ROUND }; val head = Paint(Paint.ANTI_ALIAS_FLAG)
        // the stem stands to one side when all the arrows bend to the other
        val a = l.turns.map { angle(it) }; val cx = x + s * (if (a.all { it >= 0f } && a.any { it > 0f }) .36f else if (a.all { it <= 0f } && a.any { it < 0f }) .64f else .5f)
        // faint ones share a stem, so they are laid down in one piece and do not show through each other
        val dim = l.turns.filter { it != use }
        fun arrow(way: String, c: Canvas, tone: Int) { val t = angle(way); val p = Path(); p.moveTo(cx, y + s * .94f); line.color = tone; head.color = tone; val ex: Float; val ey: Float; val dir: Double
            if (t == -180f) { p.lineTo(cx, y + s * .36f); p.cubicTo(cx, y + s * .1f, cx - s * .36f, y + s * .1f, cx - s * .36f, y + s * .36f); p.lineTo(cx - s * .36f, y + s * .5f); ex = cx - s * .36f; ey = y + s * .5f; dir = PI / 2 }
            else { dir = Math.toRadians(t - 90.0); val py = y + s * (if (abs(t) > 60) .44f else .54f); val len = s * (if (t == 0f) .24f else if (abs(t) > 60) .24f else .27f); ex = cx + (cos(dir) * len).toFloat(); ey = py + (sin(dir) * len).toFloat(); p.lineTo(cx, py + s * (if (t == 0f) 0f else .15f)); if (t == 0f) p.lineTo(ex, ey) else p.quadTo(cx, py, ex, ey) }
            c.drawPath(p, line); val f = Path(); val hx = cos(dir).toFloat(); val hy = sin(dir).toFloat(); val w = s * .17f; val h = s * .22f; val bx = ex - hx * s * .01f; val by = ey - hy * s * .01f
            f.moveTo(bx - hy * w, by + hx * w); f.lineTo(bx + hx * h, by + hy * h); f.lineTo(bx + hy * w, by - hx * w); f.close(); c.drawPath(f, head) }
        if (dim.isNotEmpty()) { val k = cv.saveLayerAlpha(x, y, x + s, y + s, 0x5C); for (w in dim) arrow(w, cv, ink); cv.restoreToCount(k) }
        if (use.isNotEmpty()) arrow(use, cv, ink)
    }

    /** All of them on one picture, for the car's own screen. */
    fun picture(st: RouteStep): Bitmap { val n = st.lanes.size; val s = minOf(74, 500 / n); val b = Bitmap.createBitmap(s * n, s, Bitmap.Config.ARGB_8888); val c = Canvas(b); st.lanes.forEachIndexed { i, l -> paint(c, l, (i * s).toFloat(), 0f, s.toFloat(), st.kind) }; return b }

    /** The same for the car, which may read them out on a display of its own. */
    fun forCar(st: RouteStep): List<androidx.car.app.navigation.model.Lane> = st.lanes.map { l -> val use = used(l, st.kind); val b = androidx.car.app.navigation.model.Lane.Builder()
        for (w in l.turns) b.addDirection(androidx.car.app.navigation.model.LaneDirection.create(when (w) { "slight left" -> 3; "slight right" -> 4; "left" -> 5; "right" -> 6; "sharp left" -> 7; "sharp right" -> 8; "uturn" -> 9; else -> 2 }, w == use)); b.build() }
}
