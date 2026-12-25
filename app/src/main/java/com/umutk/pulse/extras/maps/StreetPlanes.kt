package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** One real aeroplane over the place. [x],[y] are true metres east and north, [h] its true height; [ex],[ey] what the last answer moved it by, let go little by little. */
internal class SPlane(val id: String) { @Volatile var call = ""; var x = 0f; var y = 0f; var h = 0f; var track = 0f; var speed = 0f; var climb = 0f; var ex = 0f; var ey = 0f; var eh = 0f; var turn = 0f; var seen = 0L; var small = false
    /** Where it is drawn: the true direction, brought near with everything about it kept in scale, a little over the roofs at least. */
    val at = FloatArray(4); var grown = 1f }
/** What the eye rests on: where on the screen (0 to 1), and what it is. */
internal class SSight(val u: Float, val v: Float, val name: String, val metres: Int, val kmh: Int)

/** The aeroplanes near the place now (adsb.lol, else OpenSky; no key): asked for once in 45 seconds while the game is open, flown on between the answers. */
internal class StreetPlanes(private val lat0: Double, private val lon0: Double) {
    class Fix(val id: String, val call: String, val lat: Double, val lon: Double, val h: Double, val track: Double, val speed: Double, val climb: Double, val kind: Int, val age: Double)
    @Volatile var all: List<SPlane> = emptyList(); private val byId = HashMap<String, SPlane>(); @Volatile private var fresh: List<Fix>? = null; private var clock = 0L; var picked: SPlane? = null; private var pickedFor = 0f

    fun got(l: List<Fix>) { fresh = l }
    /** Flies them on by [dt] seconds, seen from the eye. */
    fun step(dt: Float, ex: Float, ey: Float) { val kx = 111320.0 * cos(Math.toRadians(lat0)); clock++
        fresh?.let { l -> fresh = null; val now = System.currentTimeMillis()
            for (f in l) { val old = byId[f.id]; val p = old ?: SPlane(f.id); val a = f.track * PI / 180; val nx = ((f.lon - lon0) * kx + sin(a) * f.speed * f.age).toFloat(); val ny = ((f.lat - lat0) * 110540 + cos(a) * f.speed * f.age).toFloat(); val nh = f.h.toFloat()
                if (old != null) { p.ex = p.x + p.ex - nx; p.ey = p.y + p.ey - ny; p.eh = p.h + p.eh - nh; if (hypot(p.ex, p.ey) > 9000) { p.ex = 0f; p.ey = 0f; p.eh = 0f }; p.turn = StreetShapes.turn(f.track.toFloat(), p.track + p.turn) }
                p.x = nx; p.y = ny; p.h = nh; p.track = f.track.toFloat(); p.speed = f.speed.toFloat(); p.climb = f.climb.toFloat(); p.call = f.call; p.small = f.kind == 2 || f.kind in 8..9 || f.kind == 12; p.seen = now; byId[f.id] = p }
            byId.values.removeAll { now - it.seen > 240_000 }; all = byId.values.filter { hypot(it.x, it.y) < REACH }.sortedBy { hypot(it.x, it.y) }.take(14) }
        val e = 1 - min(1f, dt * .25f); pickedFor -= dt; if (pickedFor <= 0) picked = null
        for (p in all) { val a = p.track * PI.toFloat() / 180; p.x += sin(a) * p.speed * dt; p.y += cos(a) * p.speed * dt; p.h = max(150f, p.h + p.climb * dt); p.ex *= e; p.ey *= e; p.eh *= e; p.turn *= e
            val dx = p.x + p.ex - ex; val dy = p.y + p.ey - ey; val g = hypot(dx, dy).coerceAtLeast(1f); // a plane far off stands thirty degrees up at least, never on the roofs in front of the eye: it is seen by looking up
            val h = max(p.h + p.eh, g * .6f); val d = sqrt(g * g + h * h); val k = min(1f, AWAY / d); p.at[0] = ex + dx * k; p.at[1] = ey + dy * k; p.at[2] = h * k; p.at[3] = k
            // far ones are drawn larger than they would look, so they are more than a dot
            p.grown = k * max(1f, d / 7000f).coerceAtMost(9f) * (if (p.small) 6f else 3.4f) } }
    /** The one within [deg] of a look from the eye along [ux],[uy],[uz]. */
    fun near(eye: FloatArray, ux: Float, uy: Float, uz: Float, deg: Float): SPlane? = all.map { p -> val dx = p.at[0] - eye[0]; val dy = p.at[1] - eye[1]; val dz = p.at[2] - eye[2]; val l = sqrt(dx * dx + dy * dy + dz * dz); p to acos(((dx * ux + dy * uy + dz * uz) / l).coerceIn(-1f, 1f)) * 180 / PI.toFloat() }.filter { it.second < deg }.minByOrNull { it.second }?.first
    fun pick(p: SPlane) { picked = p; pickedFor = 9f }

    companion object {
        const val REACH = 110_000f; const val AWAY = 900f; const val WAIT = 45_000L
        /** Those within about a hundred kilometres. */
        fun fetch(lat: Double, lon: Double): List<Fix>? = lol(lat, lon)?.takeIf { it.isNotEmpty() } ?: sky(lat, lon)
        private fun lol(lat: Double, lon: Double): List<Fix>? { val c = java.net.URL("https://api.adsb.lol/v2/point/%.3f/%.3f/58".format(java.util.Locale.US, lat, lon)).openConnection() as java.net.HttpURLConnection
            return try { c.connectTimeout = 10000; c.readTimeout = 15000; c.setRequestProperty("User-Agent", "map game"); if (c.responseCode !in 200..299) null else read2(c.inputStream.bufferedReader().use { it.readText() }) } catch (e: Exception) { null } finally { c.disconnect() } }
        /** The other source's answer: feet, knots and feet a minute. */
        fun read2(body: String): List<Fix>? { val l = runCatching { org.json.JSONObject(body).optJSONArray("ac") }.getOrNull() ?: return null; val out = ArrayList<Fix>()
            for (i in 0 until l.length()) { val s = l.optJSONObject(i) ?: continue; if (s.optString("alt_baro") == "ground") continue; val h = s.optDouble("alt_geom", s.optDouble("alt_baro", Double.NaN)); val lat = s.optDouble("lat", Double.NaN); val lon = s.optDouble("lon", Double.NaN); if (h.isNaN() || lat.isNaN() || lon.isNaN()) continue; val id = s.optString("hex")
                out += Fix(id, s.optString("flight").trim().ifEmpty { s.optString("r").ifEmpty { id.uppercase() } }, lat, lon, h * .3048, s.optDouble("track", 0.0), s.optDouble("gs", 0.0) * .5144, s.optDouble("baro_rate", 0.0) * .00508, when (s.optString("category")) { "A1" -> 2; "A7" -> 8; "B1" -> 9; else -> 0 }, s.optDouble("seen_pos", 0.0).coerceIn(0.0, 60.0)) }; return out }
        private fun sky(lat: Double, lon: Double): List<Fix>? { val a = .95; val o = .95 / cos(Math.toRadians(lat)).coerceAtLeast(.2); val c = java.net.URL("https://opensky-network.org/api/states/all?lamin=%.3f&lomin=%.3f&lamax=%.3f&lomax=%.3f&extended=1".format(java.util.Locale.US, lat - a, lon - o, lat + a, lon + o)).openConnection() as java.net.HttpURLConnection
            return try { c.connectTimeout = 10000; c.readTimeout = 20000; c.setRequestProperty("User-Agent", "Pulse/1.0 (map game)"); if (c.responseCode !in 200..299) null else read(c.inputStream.bufferedReader().use { it.readText() }) } catch (e: Exception) { null } finally { c.disconnect() } }
        fun read(body: String): List<Fix>? { val o = runCatching { org.json.JSONObject(body) }.getOrNull() ?: return null; val now = o.optDouble("time", 0.0); val l = o.optJSONArray("states") ?: return emptyList(); val out = ArrayList<Fix>()
            for (i in 0 until l.length()) { val s = l.optJSONArray(i) ?: continue; fun n(j: Int, d: Double = Double.NaN): Double { return if (s.isNull(j)) d else s.optDouble(j, d) }; val lon = n(5); val lat = n(6); val h = n(13).let { if (it.isNaN()) n(7) else it }; if (lon.isNaN() || lat.isNaN() || h.isNaN() || s.optBoolean(8, false)) continue
                out += Fix(s.optString(0), s.optString(1).trim().ifEmpty { s.optString(0).uppercase() }, lat, lon, h, n(10, 0.0), n(9, 0.0), n(11, 0.0), if (s.length() > 17) s.optInt(17, 0) else 0, (now - n(3, now)).coerceIn(0.0, 60.0)) }; return out }

        // ---- the models: a metre is a metre, the nose to the north
        /** An airliner of two engines, as from the ground: the body, the bent wings, the tail; its belly light, its lines and fin in uTint. */
        fun liner(): SMesh { val m = SMesh(1 shl 14); val c = 0xF1F3F5; val k = K.CAR; val n = 14; fun ring(i: Int): FloatArray = arrayOf(floatArrayOf(18.8f, .05f, -.35f), floatArrayOf(18.2f, .85f, -.25f), floatArrayOf(16.8f, 1.5f, -.08f), floatArrayOf(14.6f, 1.95f, 0f), floatArrayOf(-9f, 1.95f, 0f), floatArrayOf(-14f, 1.45f, .42f), floatArrayOf(-18.2f, .28f, 1.15f))[i]
            for (i in 0 until 6) { val a = ring(i); val b = ring(i + 1); for (j in 0 until n) { fun p(r: FloatArray, q: Int) { val t = q * 2 * PI.toFloat() / n; val x = sin(t); val z = cos(t); m.v(x * r[1], r[0], z * r[1] + r[2], x, 0f, z, c, 0f, 0f, 0f) }; p(a, j); p(b, j); p(b, j + 1); p(a, j); p(b, j + 1); p(a, j + 1) } }
            for (e in floatArrayOf(-1f, 1f)) { wing(m, e, 1.5f, 5.2f, 6.2f, -1.0f, 16.8f, -4.4f, 1.6f, .25f, .75f, 0xD6DADF, K.FLAT); wing(m, e, 16.8f, -4.4f, 1.6f, .25f, 17.2f, -5.6f, .9f, 2.4f, .16f, 0xFFFFFF, K.TINT); wing(m, e, .5f, -13.6f, 3.4f, .9f, 6.3f, -17.4f, 1.5f, 1.4f, .3f, 0xD6DADF, K.FLAT)
                m.limb2(e * 5.6f, 6.6f, 2.0f, -2.35f, 1.02f, .72f, 0xE4E7EA); m.v3(e * 5.6f, 6.62f, -2.35f, .84f, 0x2A2D31) }
            // the fin
            val f = 0xFFFFFF; for (e in floatArrayOf(-.16f, .16f)) m.quad(e, -11.6f, 1.6f, e, -16.8f, 1.6f, e * .4f, -18.9f, 7.6f, e * .4f, -16.6f, 7.6f, f, K.TINT); for (e in floatArrayOf(-1f, 1f)) { m.quad(e * 1.97f, 13.6f, .32f, e * 1.97f, -10.5f, .32f, e * 1.93f, -10.5f, .62f, e * 1.93f, 13.6f, .62f, 0x39424E); m.quad(e * 1.2f, 16.9f, .75f, e * .3f, 17.4f, .75f, e * .2f, 16.8f, 1.15f, e * 1.0f, 16.2f, 1.2f, 0x22282F) }
            return m }
        /** A small one: high wing, one propeller. */
        fun light(): SMesh { val m = SMesh(1 shl 12); val c = 0xF4F4F2; m.limb2(0f, 3.6f, -.6f, 0f, .55f, .62f, c); m.limb2(0f, -.6f, -4.2f, 0f, .60f, .14f, c); for (e in floatArrayOf(-1f, 1f)) { wing(m, e, 0f, 1.7f, 1.6f, .72f, 5.4f, 1.6f, 1.2f, .9f, .16f, 0xFFFFFF, K.TINT); wing(m, e, 0f, -3.3f, 1.1f, .1f, 1.8f, -3.5f, .7f, .1f, .08f, c, K.FLAT); m.box(e * .95f, 1.2f, .16f, .5f, -1.1f, -.75f, 0x202226) }; m.quad(0f, -2.9f, .1f, 0f, -4.2f, .1f, 0f, -4.3f, 1.5f, 0f, -3.8f, 1.5f, 0xFFFFFF, K.TINT); return m }
        private fun wing(m: SMesh, e: Float, x0: Float, y0: Float, c0: Float, z0: Float, x1: Float, y1: Float, c1: Float, z1: Float, th: Float, c: Int, k: Float) { val t = th / 2; val u = t * .45f; m.quad(e * x0, y0, z0 + t, e * x1, y1, z1 + u, e * x1, y1 - c1, z1, e * x0, y0 - c0, z0, c, k); m.quad(e * x0, y0, z0 - t, e * x0, y0 - c0, z0, e * x1, y1 - c1, z1, e * x1, y1, z1 - u, (c shr 1 and 0x7F7F7F) + 0x404040, k); m.quad(e * x0, y0, z0 - t, e * x1, y1, z1 - u, e * x1, y1, z1 + u, e * x0, y0, z0 + t, 0xBFC4CA) }
        private fun SMesh.limb2(x: Float, y0: Float, y1: Float, z: Float, r0: Float, r1: Float, c: Int) { val n = 10; for (j in 0 until n) { fun p(y: Float, r: Float, q: Int) { val t = q * 2 * PI.toFloat() / n; v(x + sin(t) * r, y, z + cos(t) * r, sin(t), 0f, cos(t), c, 0f, 0f, 0f) }; p(y0, r0, j); p(y1, r1, j); p(y1, r1, j + 1); p(y0, r0, j); p(y1, r1, j + 1); p(y0, r0, j + 1) } }
        private fun SMesh.v3(x: Float, y: Float, z: Float, r: Float, c: Int) { val n = 10; for (j in 0 until n) { fun p(q: Int, k: Float) { val t = q * 2 * PI.toFloat() / n; v(x + sin(t) * r * k, y, z + cos(t) * r * k, 0f, 1f, 0f, c, 0f, 0f, 0f) }; p(0, 0f); p(j, 1f); p(j + 1, 1f) } }
        /** Its lights: red to the left, green to the right, white behind; and the ones that flash. */
        fun lamps(flash: Boolean, small: Boolean): SMesh { val m = SMesh(1 shl 11); val w = if (small) 5.4f else 17.1f; val s = if (small) 1.5f else 4f; val z = if (small) .9f else 1f; fun b(x: Float, y: Float, z: Float, r: Float, c: Int) { m.ball(x, y, z, r, r, r, c, K.GLOW, 6, 4) }; if (flash) { for (e in floatArrayOf(-1f, 1f)) b(e * w, if (small) 1f else -6f, z, s * 1.25f, 0xFFFFFF); b(0f, 0f, if (small) -1f else -2.4f, s, 0xFF3020) } else { b(-w, if (small) 1.4f else -4.8f, z, s, 0xFF2A20); b(w, if (small) 1.4f else -4.8f, z, s, 0x28E05A); b(0f, if (small) -4.2f else -18.4f, z, s * .8f, 0xFFF4DC) }; return m }
        /** The white line behind one: a metre long and wide here, drawn out as far as wanted; crossed, so it is seen from any side. */
        fun trail(): SMesh { val m = SMesh(1 shl 12); val n = 16; for (e in floatArrayOf(-1f, 1f)) for (i in 0 until n) { val a = i / n.toFloat(); val b = (i + 1f) / n; fun w(t: Float): Float { return .10f + .90f * sqrt(t) }; for (up in 0..1) { m.style = if (up == 0) 40 else 160; val ox = e * .32f; fun p(t: Float, s: Float) = m.v(ox * (1 - .55f * t) + (if (up == 0) s * w(t) * .5f else 0f), -t, if (up == 1) s * w(t) * .5f else 0f, 0f, 0f, 1f, 0xFFFFFF, t, s * .5f + .5f, K.TRAIL)
            p(a, -1f); p(b, -1f); p(b, 1f); p(a, -1f); p(b, 1f); p(a, 1f) } }; return m }
    }
}
