package com.umutk.pulse.extras.maps

import android.graphics.Bitmap
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The street as a game: the real buildings, roads, trees and shops around the point (OpenStreetMap), walked through at eye level.
 * The left half of the screen opens a stick, the right half turns the head, a tap walks to that spot or goes to that building's door.
 * Every building opens: what is inside follows from what it is (restaurant, café, shop, pharmacy, hotel, office, school, hospital,
 * mosque, home), with its own floors. Everything is drawn from numbers with OpenGL ES 2; there are no pictures or model files.
 */
object StreetGame {
    /** Floats of one corner: place, colour, texture place, kind of surface. */
    private const val STRIDE = 9
    private const val EYE = 1.65f
    private const val BODY = .32f
    private const val ROOM_H = 2.9f

    // ---------------------------------------------------------------- shapes

    private class Mesh {
        var a = FloatArray(1 shl 14); var n = 0
        fun v(x: Float, y: Float, z: Float, c: Int, s: Float, u: Float, v: Float, k: Float) {
            if (n + STRIDE > a.size) a = a.copyOf(a.size * 2)
            a[n++] = x; a[n++] = y; a[n++] = z
            a[n++] = (c shr 16 and 255) / 255f * s; a[n++] = (c shr 8 and 255) / 255f * s; a[n++] = (c and 255) / 255f * s
            a[n++] = u; a[n++] = v; a[n++] = k
        }
        /** An upright wall from one ground point to another; [u0],[u1] and [v0],[v1] run along and up it. */
        fun wall(x0: Float, y0: Float, x1: Float, y1: Float, z0: Float, z1: Float, c: Int, s: Float, k: Float = 0f, u0: Float = 0f, u1: Float = 1f, v0: Float = 0f, v1: Float = 1f) {
            v(x0, y0, z0, c, s, u0, v0, k); v(x1, y1, z0, c, s, u1, v0, k); v(x1, y1, z1, c, s, u1, v1, k)
            v(x0, y0, z0, c, s, u0, v0, k); v(x1, y1, z1, c, s, u1, v1, k); v(x0, y0, z1, c, s, u0, v1, k)
        }
        fun flat(x0: Float, y0: Float, x1: Float, y1: Float, z: Float, c: Int, s: Float = 1f, k: Float = 0f) {
            v(x0, y0, z, c, s, 0f, 0f, k); v(x1, y0, z, c, s, 1f, 0f, k); v(x1, y1, z, c, s, 1f, 1f, k)
            v(x0, y0, z, c, s, 0f, 0f, k); v(x1, y1, z, c, s, 1f, 1f, k); v(x0, y1, z, c, s, 0f, 1f, k)
        }
        /** A block, centred on x and y. [w] is the step weight of a limb (see the vertex shader), 0 for things that stand still. */
        fun box(x: Float, y: Float, sx: Float, sy: Float, z0: Float, z1: Float, c: Int, k: Float = 0f, w: Float = 0f) {
            val a0 = x - sx / 2; val a1 = x + sx / 2; val b0 = y - sy / 2; val b1 = y + sy / 2
            wall(a0, b0, a1, b0, z0, z1, c, .80f, k, w, w, 0f, 0f); wall(a1, b1, a0, b1, z0, z1, c, .72f, k, w, w, 0f, 0f)
            wall(a1, b0, a1, b1, z0, z1, c, .90f, k, w, w, 0f, 0f); wall(a0, b1, a0, b0, z0, z1, c, .66f, k, w, w, 0f, 0f)
            fun lid(z: Float, s: Float) {
                v(a0, b0, z, c, s, w, 0f, k); v(a1, b0, z, c, s, w, 0f, k); v(a1, b1, z, c, s, w, 0f, k)
                v(a0, b0, z, c, s, w, 0f, k); v(a1, b1, z, c, s, w, 0f, k); v(a0, b1, z, c, s, w, 0f, k)
            }
            lid(z1, 1f); if (z0 > .05f) lid(z0, .55f)
        }
        /** A ball-like crown of [r]: eight sides, cut flat at the top and the bottom. */
        fun crown(x: Float, y: Float, z0: Float, z1: Float, r: Float, c: Int) {
            val zs = floatArrayOf(z0, z0 + (z1 - z0) * .3f, z0 + (z1 - z0) * .7f, z1); val rs = floatArrayOf(r * .55f, r, r * .85f, r * .3f)
            for (i in 0 until 8) {
                val p = i * PI.toFloat() / 4; val q = (i + 1) * PI.toFloat() / 4; val s = .74f + .18f * cos(p - .8f)
                for (j in 0 until 3) {
                    val f = s + j * .05f
                    v(x + cos(p) * rs[j], y + sin(p) * rs[j], zs[j], c, f, 0f, 0f, 0f); v(x + cos(q) * rs[j], y + sin(q) * rs[j], zs[j], c, f, 0f, 0f, 0f); v(x + cos(q) * rs[j + 1], y + sin(q) * rs[j + 1], zs[j + 1], c, f, 0f, 0f, 0f)
                    v(x + cos(p) * rs[j], y + sin(p) * rs[j], zs[j], c, f, 0f, 0f, 0f); v(x + cos(q) * rs[j + 1], y + sin(q) * rs[j + 1], zs[j + 1], c, f, 0f, 0f, 0f); v(x + cos(p) * rs[j + 1], y + sin(p) * rs[j + 1], zs[j + 1], c, f, 0f, 0f, 0f)
                }
                v(x, y, z1, c, 1f, 0f, 0f, 0f); v(x + cos(p) * rs[3], y + sin(p) * rs[3], z1, c, 1f, 0f, 0f, 0f); v(x + cos(q) * rs[3], y + sin(q) * rs[3], z1, c, 1f, 0f, 0f, 0f)
            }
        }
        /** A filled outline (counter-clockwise), cut into triangles ear by ear. */
        fun fill(p: FloatArray, z: Float, c: Int, s: Float = 1f) {
            val ix = (0 until p.size / 2).toMutableList(); var guard = p.size * 4
            fun x(i: Int) = p[ix[(i + ix.size) % ix.size] * 2]
            fun y(i: Int) = p[ix[(i + ix.size) % ix.size] * 2 + 1]
            fun side(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
            var i = 0
            while (ix.size >= 3 && guard-- > 0) {
                val ax = x(i - 1); val ay = y(i - 1); val bx = x(i); val by = y(i); val cx = x(i + 1); val cy = y(i + 1)
                var ear = ix.size == 3 || side(ax, ay, bx, by, cx, cy) > 0f
                if (ear && ix.size > 3) for (j in 0 until ix.size) {
                    val px = x(j); val py = y(j)
                    if ((px == ax && py == ay) || (px == bx && py == by) || (px == cx && py == cy)) continue
                    if (side(ax, ay, bx, by, px, py) >= 0 && side(bx, by, cx, cy, px, py) >= 0 && side(cx, cy, ax, ay, px, py) >= 0) { ear = false; break }
                }
                if (ear) {
                    v(ax, ay, z, c, s, 0f, 0f, 0f); v(bx, by, z, c, s, 0f, 0f, 0f); v(cx, cy, z, c, s, 0f, 0f, 0f)
                    ix.removeAt(i % ix.size); if (ix.isNotEmpty()) i %= ix.size
                } else i = (i + 1) % ix.size
            }
        }
    }

    /** What stops the walker: pieces of wall, each as x0, y0, x1, y1. */
    private class Walls { var a = FloatArray(4096); var n = 0
        fun add(x0: Float, y0: Float, x1: Float, y1: Float) { if (n + 4 > a.size) a = a.copyOf(a.size * 2); a[n++] = x0; a[n++] = y0; a[n++] = x1; a[n++] = y1 }
        fun box(x: Float, y: Float, sx: Float, sy: Float) { val a0 = x - sx / 2; val a1 = x + sx / 2; val b0 = y - sy / 2; val b1 = y + sy / 2; add(a0, b0, a1, b0); add(a1, b0, a1, b1); add(a1, b1, a0, b1); add(a0, b1, a0, b0) }
    }

    private class Building(val p: FloatArray, val kind: String, val name: String, val height: Float, val levels: Int, val seed: Int) {
        var dx = 0f; var dy = 0f; var nx = 0f; var ny = 1f; var width = 0f   // the door: where, which way it looks, how long its wall is
        val area: Float get() { var s = 0f; val n = p.size / 2; for (i in 0 until n) { val j = (i + 1) % n; s += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }; return abs(s) / 2 }
        fun has(x: Float, y: Float): Boolean { var r = false; val n = p.size / 2; var j = n - 1
            for (i in 0 until n) { val yi = p[i * 2 + 1]; val yj = p[j * 2 + 1]; if ((yi > y) != (yj > y) && x < (p[j * 2] - p[i * 2]) * (y - yi) / (yj - yi) + p[i * 2]) r = !r; j = i }
            return r }
    }
    private class Road(val p: FloatArray, val w: Float, val cars: Boolean, val walk: Boolean)
    /** Somebody or something that moves (or stands): a person or a car, on a road or alone. */
    private class Mover(val car: Boolean, val tint: Int, var road: Road?, var seg: Int, var t: Float, var dir: Int, val speed: Float) { var x = 0f; var y = 0f; var head = 0f; var phase = 0f }

    private class World(val ground: Mesh, val solid: Mesh, val walls: Walls, val buildings: List<Building>, val roads: List<Road>, val movers: List<Mover>, val signs: Bitmap?, val cx: Float, val cy: Float)
    private class Inside(val mesh: Mesh, val walls: Walls, val movers: List<Mover>, val w: Float, val d: Float, val floor: Int, val floors: Int)

    private fun mix(a: Int, b: Int): Int { var h = a * 73856093 xor b * 19349663; h = h xor (h ushr 13); h *= 1274126177; return (h xor (h ushr 16)) and 0x7fffffff }

    // ---------------------------------------------------------------- the street, from the map's own data

    private val SHIRTS = intArrayOf(0xC94F4F, 0x4F7AC9, 0x4FA36B, 0xD9A441, 0x7A5AA8, 0x3E4350, 0xE0DCD0, 0xD97B9C)
    private val PAINT = intArrayOf(0xF1F1EF, 0x23252B, 0x8D949C, 0xB23A3A, 0x2F5D9E, 0xD8B23A, 0x4A6B52)
    private val WALLS = intArrayOf(0xE3D3B4, 0xD9B99A, 0xC9C4B8, 0xE8DFCB, 0xB98A6E, 0xD7C3C0, 0xBFCBC7, 0xE6C88F, 0xA9B4BE, 0xCFA98A)

    private fun kindOf(t: JSONObject): String {
        val a = t.optString("amenity"); val s = t.optString("shop"); val b = t.optString("building"); val h = t.optString("tourism")
        return when {
            a == "restaurant" || a == "fast_food" || a == "food_court" -> "restaurant"
            a == "cafe" || a == "bar" || a == "pub" || a == "ice_cream" || s == "bakery" || s == "pastry" -> "cafe"
            a == "pharmacy" || s == "chemist" -> "pharmacy"
            h == "hotel" || h == "hostel" || h == "guest_house" || h == "apartment" || b == "hotel" -> "hotel"
            a == "hospital" || a == "clinic" || a == "doctors" || a == "dentist" || b == "hospital" -> "hospital"
            a == "school" || a == "university" || a == "college" || a == "kindergarten" || a == "library" || b == "school" || b == "university" -> "school"
            a == "place_of_worship" || b == "mosque" || b == "church" -> if (t.optString("religion") == "christian" || b == "church") "church" else "mosque"
            s.isNotEmpty() || b == "retail" || b == "supermarket" || b == "commercial" || b == "kiosk" -> "shop"
            a == "bank" || a == "townhall" || a == "police" || a == "post_office" || a == "courthouse" || t.has("office") || b == "office" || b == "public" -> "office"
            else -> "home"
        }
    }
    private fun kindName(k: String) = when (k) {
        "restaurant" -> tr("Restaurant", "Restoran"); "cafe" -> tr("Café", "Kafe"); "pharmacy" -> tr("Pharmacy", "Eczane"); "hotel" -> tr("Hotel", "Otel"); "hospital" -> tr("Hospital", "Hastane")
        "school" -> tr("School", "Okul"); "mosque" -> tr("Mosque", "Cami"); "church" -> tr("Church", "Kilise"); "shop" -> tr("Shop", "Dükkan"); "office" -> tr("Office", "Ofis"); else -> tr("Home", "Ev")
    }
    private fun signColour(k: String) = when (k) { "restaurant" -> 0xB5352B; "cafe" -> 0x6B4326; "pharmacy" -> 0xC4161C; "hotel" -> 0x1F3A6E; "hospital" -> 0x1E7FA8; "school" -> 0x2F6B4A; "mosque" -> 0x1D6A5A; "church" -> 0x5A4A6E; "office" -> 0x2E3742; else -> 0x23507A }

    /** The streets within 170 m of [cx],[cy] (metres from the start point); throws when no map server answers. */
    private fun load(lat0: Double, lon0: Double, cx: Float, cy: Float): World {
        val kx = 111320.0 * cos(Math.toRadians(lat0)); val ky = 110540.0
        val at = "%.6f,%.6f".format(java.util.Locale.US, lat0 + cy / ky, lon0 + cx / kx)
        val els = JSONObject(Overpass.query("[out:json][timeout:25];(way[building](around:170,$at);way[highway](around:200,$at);way[leisure~\"park|garden|pitch|playground\"](around:200,$at);way[natural=water](around:200,$at);way[landuse=grass](around:200,$at);" +
            "node[amenity](around:180,$at);node[shop](around:180,$at);node[tourism](around:180,$at);node[office](around:180,$at);node[natural=tree](around:150,$at););out body geom;")).getJSONArray("elements")
        val ways = ArrayList<Pair<JSONObject, FloatArray>>(); val spots = ArrayList<Triple<Float, Float, JSONObject>>(); val trees = ArrayList<FloatArray>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i); val t = e.optJSONObject("tags") ?: continue
            if (e.optString("type") == "node") {
                val x = ((e.getDouble("lon") - lon0) * kx).toFloat(); val y = ((e.getDouble("lat") - lat0) * ky).toFloat()
                if (t.optString("natural") == "tree") trees += floatArrayOf(x, y) else if (kindOf(t) != "home") spots += Triple(x, y, t)
            } else {
                val g = e.optJSONArray("geometry") ?: continue; val p = FloatArray(g.length() * 2); var n = 0
                for (j in 0 until g.length()) { val o = g.optJSONObject(j) ?: continue
                    val x = ((o.getDouble("lon") - lon0) * kx).toFloat(); val y = ((o.getDouble("lat") - lat0) * ky).toFloat()
                    if (n >= 2 && abs(p[n - 2] - x) < .02f && abs(p[n - 1] - y) < .02f) continue
                    p[n++] = x; p[n++] = y }
                if (n >= 4) ways += t to p.copyOf(n)
            }
        }
        val ground = Mesh(); val solid = Mesh(); val walls = Walls()
        ground.flat(cx - 420, cy - 420, cx + 420, cy + 420, 0f, 0xA9AB9F)
        /** A closed outline without its doubled last corner, counter-clockwise; null when it is no outline. */
        fun ring(p: FloatArray): FloatArray? {
            var n = p.size / 2; if (n > 3 && abs(p[0] - p[(n - 1) * 2]) < .05f && abs(p[1] - p[(n - 1) * 2 + 1]) < .05f) n--
            if (n < 3) return null
            var s = 0f; for (i in 0 until n) { val j = (i + 1) % n; s += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1] }
            return if (s >= 0) p.copyOf(n * 2) else FloatArray(n * 2) { i -> p[(n - 1 - i / 2) * 2 + i % 2] }
        }
        for ((t, p) in ways) if (!t.has("building") && !t.has("highway")) ring(p)?.let { ground.fill(it, 0f, if (t.optString("natural") == "water") 0x5A9AC4 else if (t.optString("leisure") == "pitch") 0x4E9A55 else 0x7FB069) }
        val roads = ArrayList<Road>()
        for ((t, p) in ways) { val h = t.optString("highway"); if (h.isEmpty() || t.optString("tunnel") == "yes" || h == "proposed" || h == "construction") continue
            val w = when (h) { "motorway", "trunk" -> 13f; "primary" -> 11f; "secondary" -> 9.5f; "tertiary" -> 8f; "residential", "unclassified", "living_street" -> 6.2f; "service" -> 4f; "pedestrian" -> 6f; else -> 2.2f }
            roads += Road(p, w, w >= 6f && h != "pedestrian" && !h.startsWith("motorway"), h != "motorway" && h != "trunk") }
        fun strip(p: FloatArray, w: Float, c: Int) { for (i in 0 until p.size / 2 - 1) {
            val x0 = p[i * 2]; val y0 = p[i * 2 + 1]; val x1 = p[i * 2 + 2]; val y1 = p[i * 2 + 3]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue
            val nx = -(y1 - y0) / l * w / 2; val ny = (x1 - x0) / l * w / 2
            ground.v(x0 + nx, y0 + ny, 0f, c, 1f, 0f, 0f, 0f); ground.v(x0 - nx, y0 - ny, 0f, c, 1f, 0f, 0f, 0f); ground.v(x1 - nx, y1 - ny, 0f, c, 1f, 0f, 0f, 0f)
            ground.v(x0 + nx, y0 + ny, 0f, c, 1f, 0f, 0f, 0f); ground.v(x1 - nx, y1 - ny, 0f, c, 1f, 0f, 0f, 0f); ground.v(x1 + nx, y1 + ny, 0f, c, 1f, 0f, 0f, 0f)
            // the joints are round, so a bend has no notch
            for (q in 0 until 8) { val a = q * PI.toFloat() / 4; val b = a + PI.toFloat() / 4
                ground.v(x1, y1, 0f, c, 1f, 0f, 0f, 0f); ground.v(x1 + cos(a) * w / 2, y1 + sin(a) * w / 2, 0f, c, 1f, 0f, 0f, 0f); ground.v(x1 + cos(b) * w / 2, y1 + sin(b) * w / 2, 0f, c, 1f, 0f, 0f, 0f) }
        } }
        roads.forEach { if (it.w >= 6f) strip(it.p, it.w + 4.4f, 0xC9C6BC) }
        roads.forEach { if (it.w >= 6f) strip(it.p, it.w + .3f, 0x8E8C86) else if (it.w < 4f) strip(it.p, it.w, 0xD5CDB8) }
        roads.forEach { if (it.w >= 4f) strip(it.p, it.w, if (it.cars || it.w < 6f) 0x5B5E63 else 0xC2A98C) }

        // the buildings: the kind comes from their own tags, else from the shop or office standing inside or right at them
        val shapes = ways.filter { it.first.has("building") }.mapNotNull { (t, p) -> ring(p)?.let { t to it } }
        val used = HashSet<Int>()
        val buildings = shapes.mapIndexed { i, (t, p) ->
            val seed = mix((p[0] * 4).toInt() + 7919, (p[1] * 4).toInt() + i)
            var kind = kindOf(t); var name = t.optString("name")
            val b0 = Building(p, kind, name, 0f, 1, seed)
            spots.forEachIndexed { k, (x, y, st) -> if (k !in used && (kind == "home" || name.isEmpty()) && (b0.has(x, y) || nearEdge(p, x, y) < 4f)) { used += k; if (kind == "home") kind = kindOf(st); if (name.isEmpty()) name = st.optString("name") } }
            val small = b0.area < 40f
            val lv = t.optString("building:levels").toFloatOrNull()?.toInt() ?: if (small) 1 else if (kind == "mosque" || kind == "church") 2 else 2 + seed % 4
            val hgt = (t.optString("height").removeSuffix("m").trim().toFloatOrNull() ?: (lv.coerceAtLeast(1) * 3.1f + .6f)).coerceIn(2.6f, 180f)
            Building(p, kind, name, hgt, max(1, lv).coerceAtMost(40), seed)
        }
        val walkable = roads.filter { it.walk }
        for (b in buildings) {
            val n = b.p.size / 2; var best = Float.MAX_VALUE; var di = 0
            for (i in 0 until n) { val j = (i + 1) % n; val x0 = b.p[i * 2]; val y0 = b.p[i * 2 + 1]; val x1 = b.p[j * 2]; val y1 = b.p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0); if (l < 1.8f) continue
                // the door looks at the nearest street, never into the neighbour
                val mx = (x0 + x1) / 2 + (y1 - y0) / l * 1.2f; val my = (y0 + y1) / 2 - (x1 - x0) / l * 1.2f
                var far = walkable.minOfOrNull { r -> nearLine(r.p, mx, my) } ?: 50f
                if (buildings.any { it !== b && abs(it.p[0] - mx) < 90 && it.has(mx, my) }) far += 1000f
                if (far - min(l, 8f) * .2f < best) { best = far - min(l, 8f) * .2f; di = i } }
            val j = (di + 1) % n; val x0 = b.p[di * 2]; val y0 = b.p[di * 2 + 1]; val x1 = b.p[j * 2]; val y1 = b.p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.1f)
            b.dx = (x0 + x1) / 2; b.dy = (y0 + y1) / 2; b.nx = (y1 - y0) / l; b.ny = -(x1 - x0) / l; b.width = l
        }
        // the names over the doors, on one picture: 32 of them, the nearest first
        val named = buildings.filter { it.name.isNotBlank() || it.kind != "home" }.sortedBy { hypot(it.dx - cx, it.dy - cy) }.take(32)
        val signs = if (named.isEmpty()) null else Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888)
        signs?.let { bmp -> val c = android.graphics.Canvas(bmp); val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            named.forEachIndexed { i, b -> val x = (i % 2) * 512f; val y = (i / 2) * 64f
                pt.color = 0xFF000000.toInt() or signColour(b.kind); c.drawRect(x, y, x + 512, y + 64, pt)
                val s = b.name.ifBlank { kindName(b.kind) }; pt.color = 0xFFFFFFFF.toInt(); pt.textSize = 42f; val tw = pt.measureText(s); if (tw > 480) pt.textSize = max(20f, 42f * 480 / tw)
                c.drawText(android.text.TextUtils.ellipsize(s, android.text.TextPaint(pt), 490f, android.text.TextUtils.TruncateAt.END).toString(), x + 256, y + 32 - (pt.ascent() + pt.descent()) / 2, pt) } }
        for (b in buildings) {
            val n = b.p.size / 2; val body = when (b.kind) { "mosque", "church" -> 0xDDD6C4; "hospital" -> 0xE9EEF0; else -> WALLS[b.seed % WALLS.size] }
            val open = b.kind in setOf("restaurant", "cafe", "shop", "pharmacy"); val base = min(3.1f, b.height)
            val fl = max(1, ((b.height - .5f) / 3.1f).toInt())
            for (i in 0 until n) { val j = (i + 1) % n; val x0 = b.p[i * 2]; val y0 = b.p[i * 2 + 1]; val x1 = b.p[j * 2]; val y1 = b.p[j * 2 + 1]; val l = hypot(x1 - x0, y1 - y0); if (l < .05f) continue
                walls.add(x0, y0, x1, y1)
                val shade = .80f + .20f * (((y1 - y0) / l) * .6f - ((x1 - x0) / l) * .8f)
                val cells = (l / 2.9f).toInt(); val u0 = (mix(b.seed, i) % 200).toFloat()
                val plain = cells == 0 || b.height < 2.9f
                // below: shop glass or a wall with windows; above: the floors
                solid.wall(x0, y0, x1, y1, 0f, base, body, shade * .96f, if (plain) 0f else if (open) 2f else 1f, u0, u0 + max(cells, 1), 0f, 1f)
                if (b.height > base) solid.wall(x0, y0, x1, y1, base, b.height, body, shade, if (plain || b.kind == "mosque") 0f else 1f, u0, u0 + max(cells, 1), 1f, max(2f, fl.toFloat()) + .12f)
                solid.wall(x0 + (y1 - y0) / l * .06f, y0 - (x1 - x0) / l * .06f, x1 + (y1 - y0) / l * .06f, y1 - (x1 - x0) / l * .06f, b.height - .25f, b.height + .35f, body, shade * .78f)
            }
            solid.fill(b.p, b.height, if (b.seed % 3 == 0) 0xA8583C else 0x8C8A86)
            if (b.kind == "mosque" && b.area > 60f) { var mx = 0f; var my = 0f; for (i in 0 until n) { mx += b.p[i * 2] / n; my += b.p[i * 2 + 1] / n }
                val r = min(sqrt(b.area) * .36f, 12f); solid.crown(mx, my, b.height, b.height + r, r, 0x7A8C96)
                val qx = b.p[0]; val qy = b.p[1]; solid.box(qx, qy, 1.8f, 1.8f, 0f, b.height + 16, 0xE4DECD); solid.box(qx, qy, 2.6f, 2.6f, b.height + 9, b.height + 9.7f, 0xCFC8B6); solid.crown(qx, qy, b.height + 16, b.height + 20, 1.1f, 0x5C6E78); walls.box(qx, qy, 1.8f, 1.8f) }
            // the door, its frame and step, and the name over it
            fun face(half: Float, off: Float, z0: Float, z1: Float, c: Int, k: Float = 0f, u: Float = 0f, v: Float = 0f) { val rx = -b.ny; val ry = b.nx; val ox = b.dx + b.nx * off; val oy = b.dy + b.ny * off
                if (k == 4f) solid.wall(ox - rx * half, oy - ry * half, ox + rx * half, oy + ry * half, z0, z1, 0xFFFFFF, 1f, 4f, u + .002f, u + .498f, v + .0605f, v + .002f)
                else solid.wall(ox - rx * half, oy - ry * half, ox + rx * half, oy + ry * half, z0, z1, c, 1f, k) }
            if (b.height > 2.5f) { val dh = min(.55f, b.width / 2 - .1f); face(dh + .12f, .05f, 0f, 2.3f, 0xF2EEE4); face(dh, .08f, 0f, 2.15f, if (open) 0x37474F else intArrayOf(0x6B3F22, 0x2F4B3A, 0x3B3F4A, 0x7A2E2A)[b.seed % 4], if (open) 5f else 0f); face(.05f, .1f, 1f, 1.12f, 0xE0C36A) }
            val si = named.indexOf(b); if (si >= 0 && b.height > 2.9f) { val half = min(2.1f, b.width / 2 - .1f).coerceAtLeast(.6f); face(half, .14f, 2.42f, 2.42f + half * .25f, 0, 4f, (si % 2) * .5f, (si / 2) / 16f) }
        }
        fun free(x: Float, y: Float) = buildings.none { it.has(x, y) }
        fun tree(x: Float, y: Float, s: Int) { val h = 4.2f + s % 30 / 10f; solid.box(x, y, .26f, .26f, 0f, h * .5f, 0x6E4E33); solid.crown(x, y, h * .38f, h, h * .32f, intArrayOf(0x4F8F46, 0x5FA04E, 0x3F7D4A, 0x7BA045)[s % 4]); walls.box(x, y, .3f, .3f) }
        trees.take(260).forEachIndexed { i, p -> if (free(p[0], p[1])) tree(p[0], p[1], mix(i, 3)) }
        // lamps, street trees and parked cars along the roads
        var lamps = 0; var parked = 0
        for ((ri, r) in roads.withIndex()) if (r.w >= 6f) { var acc = 6f; var side = 1f; var k = 0
            for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = hypot(dx, dy); if (l < .1f) continue
                while (acc < l) { val px = x0 + dx * acc / l; val py = y0 + dy * acc / l; val nx = -dy / l * side; val ny = dx / l * side; val o = r.w / 2 + .7f; val x = px + nx * o; val y = py + ny * o; val s = mix(ri, k++)
                    val clear = roads.none { it !== r && it.w >= 4f && nearLine(it.p, x, y) < it.w / 2 + .6f } && free(x, y)
                    if (clear && hypot(x - cx, y - cy) < 190) when {
                        k % 3 == 0 && lamps < 120 -> { lamps++; solid.box(x, y, .12f, .12f, 0f, 4.6f, 0x3C4247); solid.box(x - nx * .5f, y - ny * .5f, .16f + abs(nx) * 1f, .16f + abs(ny) * 1f, 4.5f, 4.62f, 0x3C4247); solid.box(x - nx * .9f, y - ny * .9f, .3f, .3f, 4.38f, 4.5f, 0xFFF1C9, 6f)
                            ground.flat(x - nx * 1.2f - 5f, y - ny * 1.2f - 5f, x - nx * 1.2f + 5f, y - ny * 1.2f + 5f, 0f, 0xFFD98A, 1f, 7f); walls.box(x, y, .2f, .2f) }
                        k % 3 == 1 && trees.isEmpty() && s % 2 == 0 -> tree(x, y, s)
                        r.cars && parked < 70 && s % 3 != 0 -> { parked++; car(solid, px + nx * (r.w / 2 - 1.05f), py + ny * (r.w / 2 - 1.05f), dx / l, dy / l, PAINT[s % PAINT.size]); carWalls(walls, px + nx * (r.w / 2 - 1.05f), py + ny * (r.w / 2 - 1.05f), dx / l, dy / l) }
                    }
                    side = -side; acc += 7.5f }
                acc -= l } }
        val near = walkable.filter { r -> nearLine(r.p, cx, cy) < 110 }; val drive = roads.filter { r -> r.cars && nearLine(r.p, cx, cy) < 130 }
        val movers = ArrayList<Mover>()
        if (near.isNotEmpty()) for (i in 0 until 26) { val r = near[mix(i, 11) % near.size]; movers += Mover(false, SHIRTS[i % SHIRTS.size], r, mix(i, 5) % (r.p.size / 2 - 1), 1f + i % 5, if (i % 2 == 0) 1 else -1, 1.1f + i % 4 * .15f) }
        if (drive.isNotEmpty()) for (i in 0 until 8) { val r = drive[mix(i, 23) % drive.size]; movers += Mover(true, PAINT[i % PAINT.size], r, mix(i, 9) % (r.p.size / 2 - 1), 0f, if (i % 2 == 0) 1 else -1, 6f + i % 3) }
        return World(ground, solid, walls, buildings, roads, movers, signs, cx, cy)
    }

    private fun toSegment(x: Float, y: Float, x0: Float, y0: Float, x1: Float, y1: Float): Float { val dx = x1 - x0; val dy = y1 - y0; val l = dx * dx + dy * dy; val t = if (l < 1e-6f) 0f else (((x - x0) * dx + (y - y0) * dy) / l).coerceIn(0f, 1f); return hypot(x - x0 - dx * t, y - y0 - dy * t) }
    private fun nearLine(p: FloatArray, x: Float, y: Float): Float { var m = Float.MAX_VALUE; for (i in 0 until p.size / 2 - 1) m = min(m, toSegment(x, y, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3])); return m }
    private fun nearEdge(p: FloatArray, x: Float, y: Float) = min(nearLine(p, x, y), toSegment(x, y, p[p.size - 2], p[p.size - 1], p[0], p[1]))

    /** A car at a place, along [ux],[uy]; [k] 8 leaves its paint to the drawing (a car that drives). */
    private fun car(m: Mesh, x: Float, y: Float, ux: Float, uy: Float, paint: Int, k: Float = 0f) {
        fun part(a0: Float, a1: Float, half: Float, z0: Float, z1: Float, c: Int, kk: Float = 0f) {
            fun px(a: Float, b: Float) = x + ux * a - uy * b
            fun py(a: Float, b: Float) = y + uy * a + ux * b
            val cs = arrayOf(a0 to -half, a1 to -half, a1 to half, a0 to half); val sh = floatArrayOf(.78f, .86f, .72f, .8f)
            for (i in 0 until 4) { val (p, q) = cs[i]; val (r, s) = cs[(i + 1) % 4]; m.wall(px(p, q), py(p, q), px(r, s), py(r, s), z0, z1, c, sh[i], kk, 0f, 0f, 0f, 0f) }
            for (i in intArrayOf(0, 1, 2, 0, 2, 3)) m.v(px(cs[i].first, cs[i].second), py(cs[i].first, cs[i].second), z1, c, 1f, 0f, 0f, kk)
        }
        part(-2.05f, 2.05f, .86f, .32f, .82f, paint, k); part(-1.35f, .95f, .74f, .82f, 1.36f, 0x26323A); part(-1.2f, .75f, .7f, 1.36f, 1.42f, paint, k)
        for (a in floatArrayOf(-1.3f, 1.3f)) part(a - .32f, a + .32f, .9f, 0f, .62f, 0x17181B)
        part(2.02f, 2.08f, .7f, .52f, .68f, 0xFFF4D0, 6f); part(-2.08f, -2.02f, .7f, .55f, .68f, 0xC62828, 6f)
    }
    private fun carWalls(w: Walls, x: Float, y: Float, ux: Float, uy: Float) { val a = 2.1f; val b = .9f
        val px = floatArrayOf(x + ux * a - uy * b, x + ux * a + uy * b, x - ux * a + uy * b, x - ux * a - uy * b); val py = floatArrayOf(y + uy * a + ux * b, y + uy * a - ux * b, y - uy * a - ux * b, y - uy * a + ux * b)
        for (i in 0 until 4) w.add(px[i], py[i], px[(i + 1) % 4], py[(i + 1) % 4]) }

    /** A person looking to +y; legs and arms carry a step weight, the shirt takes the tint. */
    private fun person(): Mesh = Mesh().apply {
        box(-.1f, 0f, .15f, .18f, 0f, .82f, 0x2C3444, 0f, 1f); box(.1f, 0f, .15f, .18f, 0f, .82f, 0x2C3444, 0f, -1f)
        box(0f, 0f, .4f, .22f, .82f, 1.42f, 0xFFFFFF, 8f)
        box(-.26f, 0f, .1f, .13f, .82f, 1.4f, 0xE0B08A, 0f, -.6f); box(.26f, 0f, .1f, .13f, .82f, 1.4f, 0xE0B08A, 0f, .6f)
        box(0f, 0f, .22f, .22f, 1.45f, 1.7f, 0xE0B08A); box(0f, -.02f, .25f, .25f, 1.64f, 1.76f, 0x3A2A1E)
        box(-.05f, .115f, .03f, .01f, 1.57f, 1.61f, 0x1A1A1A); box(.05f, .115f, .03f, .01f, 1.57f, 1.61f, 0x1A1A1A)
    }

    // ---------------------------------------------------------------- the insides

    /** One floor of [b]: x runs along the wall with the door, y goes in; the door is at y = 0 on the ground floor, the lift in the far right corner. */
    private fun inside(b: Building, floor: Int): Inside {
        val w = (if (b.kind == "home") min(b.width, 11f) else b.width).coerceIn(7f, 20f); val d = (b.area / b.width.coerceAtLeast(4f)).coerceIn(8f, if (b.kind == "home") 12f else 22f)
        val floors = when (b.kind) { "mosque", "church", "pharmacy" -> 1; "restaurant", "cafe", "shop" -> min(b.levels, 2); else -> b.levels }
        val s = mix(b.seed, floor + 31); fun r(n: Int, of: Int) = mix(s, n) % of
        val m = Mesh(); val q = Walls(); val who = ArrayList<Mover>()
        val acc = intArrayOf(0xB03A3A, 0x3A5A8A, 0x2F6B4A, 0xC98A3C, 0x6B4A8A, 0x3C8A8A)[r(1, 6)]; val wood = intArrayOf(0x8A5A32, 0xB58A5A, 0x5A3E2A)[r(2, 3)]
        val wallC = when (b.kind) { "hospital", "pharmacy" -> 0xEFF4F4; "mosque" -> 0xEDE6D2; "church" -> 0xD9D2C2; else -> intArrayOf(0xEFE6D6, 0xDCE4E0, 0xE9DCD3, 0xE3E3EA)[r(3, 4)] }
        val floorC = when (b.kind) { "mosque" -> 0x9C2B2F; "hospital", "pharmacy", "shop" -> 0xD9DCDD; "office" -> 0x8A8F98; "hotel" -> 0x9A6A4A; else -> 0xC49A6C }
        // a floor of boards or tiles, so walking over it is seen
        val n = 14; for (ix in 0 until n) for (iy in 0 until n) m.flat(w * ix / n, d * iy / n, w * (ix + 1) / n, d * (iy + 1) / n, 0f, floorC, if ((ix + iy) % 2 == 0) 1f else .93f)
        val high = if (b.kind == "mosque" || b.kind == "church") 6.5f else ROOM_H
        m.flat(0f, 0f, w, d, high, 0xF4F2EC, .9f)
        m.wall(0f, 0f, w, 0f, 0f, high, wallC, .86f); m.wall(0f, d, w, d, 0f, high, wallC, .92f); m.wall(0f, 0f, 0f, d, 0f, high, wallC, .8f); m.wall(w, 0f, w, d, 0f, high, wallC, .97f)
        q.add(0f, 0f, w, 0f); q.add(w, 0f, w, d); q.add(w, d, 0f, d); q.add(0f, d, 0f, 0f)
        // windows in the side walls, the door in the front one
        var wy = 1.6f; while (wy < d - 1.6f) { for (x in floatArrayOf(.02f, w - .02f)) if (x < 1f || wy < d - 3.4f) { m.wall(x, wy - .65f, x, wy + .65f, .95f, 2.25f, 0xFFFFFF, 1f, 0f); val o = if (x < 1f) .02f else -.02f; m.wall(x + o, wy - .57f, x + o, wy + .57f, 1.03f, 2.17f, 0xFFFFFF, 1f, 9f) }; wy += 2.8f }
        if (floor == 0) { m.wall(w / 2 - .65f, .02f, w / 2 + .65f, .02f, 0f, 2.25f, 0xFFFFFF, .95f); m.wall(w / 2 - .52f, .04f, w / 2 + .52f, .04f, 0f, 2.12f, 0x6B3F22, 1f); m.wall(w / 2 + .36f, .06f, w / 2 + .44f, .06f, 1f, 1.1f, 0xE0C36A, 1f); m.flat(w / 2 - .7f, .15f, w / 2 + .7f, 1f, .012f, 0x4A4F57) }
        if (floors > 1) { m.wall(w - 1.75f, d - .02f, w - .45f, d - .02f, 0f, 2.2f, 0x6E757C, 1f); m.wall(w - 1.65f, d - .04f, w - 1.12f, d - .04f, 0f, 2.1f, 0xB9C0C6, 1f); m.wall(w - 1.08f, d - .04f, w - .55f, d - .04f, 0f, 2.1f, 0xB9C0C6, .94f); m.wall(w - .36f, d - .03f, w - .24f, d - .03f, 1.05f, 1.3f, 0xFFC44D, 1f, 6f) }
        fun solid(x: Float, y: Float, sx: Float, sy: Float, z0: Float, z1: Float, c: Int) { m.box(x, y, sx, sy, z0, z1, c); q.box(x, y, sx, sy) }
        /** Whether a thing of this size leaves the door's and the lift's way open and stays inside. */
        fun fits(x: Float, y: Float, sx: Float, sy: Float) = x - sx / 2 > .05f && x + sx / 2 < w - .05f && y - sy / 2 > .05f && y + sy / 2 < d - .05f &&
            !(abs(x - w / 2) < sx / 2 + .8f && y - sy / 2 < 2f && floor == 0) && !(floors > 1 && x + sx / 2 > w - 2.1f && y + sy / 2 > d - 1.9f)
        fun chair(x: Float, y: Float, dy: Float, c: Int = acc) { m.box(x, y, .42f, .42f, .42f, .48f, c); m.box(x, y + dy * .19f, .42f, .05f, .48f, .92f, c); for (ax in floatArrayOf(-.17f, .17f)) for (ay in floatArrayOf(-.17f, .17f)) m.box(x + ax, y + ay, .04f, .04f, 0f, .42f, 0x3A3A3A); q.box(x, y, .4f, .4f) }
        fun table(x: Float, y: Float, sx: Float, sy: Float, c: Int = wood) { m.box(x, y, sx, sy, .7f, .76f, c); m.box(x, y, .1f, .1f, 0f, .7f, 0x3A3A3A); m.box(x, y, sx * .5f, sy * .5f, 0f, .04f, 0x3A3A3A); q.box(x, y, sx, sy) }
        fun lamp(x: Float, y: Float) { m.box(x, y, .02f, .02f, high - .6f, high, 0x2B2B2B); m.box(x, y, .34f, .34f, high - .8f, high - .6f, 0xFFE9B8, 6f) }
        fun plant(x: Float, y: Float) { if (!fits(x, y, .5f, .5f)) return; solid(x, y, .36f, .36f, 0f, .4f, 0xB5673F); m.crown(x, y, .4f, 1.4f, .38f, 0x3F8A4C) }
        fun shelf(x: Float, y: Float, sx: Float, sy: Float, z: Float = 1.75f) { if (!fits(x, y, sx, sy)) return; q.box(x, y, sx, sy); val long = sx > sy
            m.box(x, y, if (long) sx else .05f, if (long) .05f else sy, 0f, z, 0xC9CDD0); var h = .12f; var k = 0
            while (h < z - .2f) { m.box(x, y, sx, sy, h, h + .04f, 0xE6E8E9); val len = max(sx, sy); var o = -len / 2 + .16f
                while (o < len / 2 - .1f) { val c = intArrayOf(0xD9483B, 0xE8A33A, 0x4C9A5A, 0x3F78C0, 0xF0EBDD, 0x8A4FA3, 0xE07FA0)[mix(k, s) % 7]; val hh = .16f + mix(k, 7) % 14 / 100f
                    for (e in floatArrayOf(-1f, 1f)) { val half = min(sx, sy) / 4; m.box(if (long) x + o else x + e * half, if (long) y + e * half else y + o, if (long) .2f else half * 1.5f, if (long) half * 1.5f else .2f, h + .04f, h + .04f + hh, c) }
                    k++; o += .26f }
                h += .43f } }
        fun sofa(x: Float, y: Float, sx: Float, dy: Float, c: Int = acc) { if (!fits(x, y, sx, .9f)) return; q.box(x, y, sx, .9f); m.box(x, y, sx, .85f, .1f, .44f, c); m.box(x, y + dy * .34f, sx, .2f, .44f, .88f, c); for (e in floatArrayOf(-1f, 1f)) m.box(x + e * (sx / 2 - .1f), y, .2f, .85f, .1f, .62f, c) }
        fun bed(x: Float, y: Float, sx: Float, c: Int = acc) { if (!fits(x, y, sx, 2f)) return; q.box(x, y, sx, 2f); m.box(x, y, sx, 2f, .12f, .36f, wood); m.box(x, y, sx - .06f, 1.94f, .36f, .54f, 0xF4F2EE); m.box(x, y - .25f, sx - .02f, 1.4f, .54f, .6f, c); m.box(x, y + .72f, sx * .7f, .36f, .54f, .66f, 0xFFFFFF); m.box(x, y + .98f, sx, .06f, .12f, 1.05f, wood) }
        fun desk(x: Float, y: Float) { if (!fits(x, y, 1.4f, 1.5f)) return; m.box(x, y, 1.4f, .7f, .7f, .74f, wood); m.box(x - .66f, y, .05f, .66f, 0f, .7f, 0x55585C); m.box(x + .66f, y, .05f, .66f, 0f, .7f, 0x55585C); q.box(x, y, 1.4f, .7f)
            m.box(x, y + .2f, .56f, .04f, .86f, 1.2f, 0x202327); m.wall(x - .26f, y + .175f, x + .26f, y + .175f, .89f, 1.17f, 0x6FB2E8, 1f, 6f); m.box(x, y + .2f, .08f, .08f, .74f, .88f, 0x202327); m.box(x, y - .1f, .42f, .14f, .74f, .76f, 0x33363B); chair(x, y - .62f, -1f, 0x2F3440) }
        fun counter(x: Float, y: Float, sx: Float, c: Int = wood) { solid(x, y, sx, .6f, 0f, 1.02f, c); m.box(x, y, sx + .08f, .7f, 1.02f, 1.07f, 0xE9E4D8) }
        fun screen(x: Float, y: Float, sx: Float, z0: Float, z1: Float, c: Int = 0x16181B, k: Float = 0f) { m.box(x, y, sx + .08f, .05f, z0 - .04f, z1 + .04f, 0x101114); m.wall(x - sx / 2, y - .03f, x + sx / 2, y - .03f, z0, z1, c, 1f, k) }
        /** An inner wall along x or y with a doorway in it at [gap]. */
        fun part(x0: Float, y0: Float, x1: Float, y1: Float, gap: Float) { val along = abs(x1 - x0) > abs(y1 - y0); val a = if (along) x0 else y0; val z = if (along) x1 else y1; val f = if (along) y0 else x0
            fun bit(p: Float, e: Float, z0: Float) { if (e - p < .02f) return; val c = (p + e) / 2; if (along) m.box(c, f, e - p, .12f, z0, high, wallC) else m.box(f, c, .12f, e - p, z0, high, wallC); if (z0 == 0f) { if (along) q.box(c, f, e - p, .12f) else q.box(f, c, .12f, e - p) } }
            if (gap < a) { bit(a, z, 0f); return }   // no doorway
            bit(a, gap - .5f, 0f); bit(gap - .5f, gap + .5f, 2.1f); bit(gap + .5f, z, 0f) }
        fun someone(x: Float, y: Float, head: Float, i: Int) { who += Mover(false, SHIRTS[r(40 + i, SHIRTS.size)], null, 0, 0f, 1, 0f).also { it.x = x; it.y = y; it.head = head } }

        when (b.kind) {
            "restaurant", "cafe" -> {
                val back = d - 2.6f; val cw = w * .55f
                if (floor == 0) { counter(cw / 2 + .2f, back, cw); m.box(cw / 2, d - .3f, cw, .5f, 0f, .9f, 0xB8BCC0); m.box(cw * .3f, d - .35f, .7f, .55f, .9f, 1.5f, 0x3B3F45); m.box(cw * .3f, d - .64f, .5f, .02f, 1f, 1.3f, 0xFF9A4D, 6f); m.box(cw / 2, d - .2f, cw * .8f, .3f, 1.7f, 1.74f, wood); q.box(cw / 2, d - .3f, cw, .5f)
                    for (i in 0 until 7) m.box(cw * (.16f + i * .11f), d - .2f, .1f, .1f, 1.74f, 1.9f + r(i + 60, 12) / 100f, intArrayOf(0x3F7D4A, 0xB5673F, 0xE8E0C8)[i % 3]); someone(cw * .6f, back + .75f, 180f, 1); m.box(cw * .85f, back, .3f, .3f, 1.07f, 1.4f, 0x2B2F35) }
                val round = b.kind == "cafe"; val stepX = if (round) 2.2f else 2.6f; var y = 2.7f; var k = 0
                while (y < (if (floor == 0) back - 1.3f else d - 1.4f)) { var x = 1.35f; while (x < w - 1f) { if (fits(x, y, 1.6f, 1.9f) && (floor > 0 || abs(x - w / 2) > .3f || y > 3f)) { table(x, y, if (round) .7f else 1.1f, .75f); chair(x - (if (round) 0f else .27f), y - .68f, -1f); chair(x - (if (round) 0f else .27f), y + .68f, 1f); if (!round) { chair(x + .27f, y - .68f, -1f); chair(x + .27f, y + .68f, 1f) }
                        m.box(x, y, .1f, .1f, .76f, .9f, acc); m.box(x + .2f, y - .16f, .22f, .22f, .76f, .78f, 0xFFFFFF); lamp(x, y); k++ }; x += stepX }; y += 2.4f }
                plant(.5f, .5f); plant(w - .5f, .5f); screen(w * .25f, d - .06f, 1.3f, 2.0f, 2.6f, 0x3A7A9A, 6f)
            }
            "shop", "pharmacy" -> {
                val green = b.kind == "pharmacy"
                if (floor == 0) { counter(w * .2f + .3f, 2.4f, min(w * .3f, 2.6f), if (green) 0xD8ECE0 else wood); m.box(w * .2f, 2.4f, .32f, .3f, 1.07f, 1.36f, 0x2B2F35); someone(w * .2f + .3f, 1.55f, 0f, 1) }
                if (green) { m.box(w / 2, d - .04f, .9f, .04f, 2.0f, 2.3f, 0x1FA35A, 6f); m.box(w / 2, d - .04f, .3f, .04f, 1.7f, 2.6f, 0x1FA35A, 6f) }
                var x = 1.5f; while (x < w - .8f) { val y0 = 4.2f; val y1 = d - 2.4f; if (y1 - y0 > .8f) shelf(x, (y0 + y1) / 2, .7f, y1 - y0); x += 2.1f }
                var x2 = .9f; while (x2 < w - 2.4f) { shelf(x2, d - .35f, 1.5f, .5f, if (green) 2.2f else 2f); x2 += 1.6f }
                if (!green && fits(w - .5f, 3.4f, .8f, 2f)) { solid(w - .5f, 3.4f, .8f, 2f, 0f, 2.05f, 0xE8EBEC); m.wall(w - .915f, 2.5f, w - .915f, 4.3f, .25f, 1.9f, 0xBFE6F5, 1f, 6f) }
                var ly = 2f; while (ly < d) { m.box(w / 2, ly, w * .6f, .12f, high - .1f, high - .04f, 0xFFFFFF, 6f); ly += 2.6f }
                someone(w * .7f, min(3.4f, d - 2f), 250f, 2)
            }
            "hotel", "hospital" -> {
                val med = b.kind == "hospital"
                if (floor == 0) { counter(w * .28f, d * .62f, min(w * .4f, 3.6f), if (med) 0xDDE9EC else wood); m.box(w * .28f, d * .62f + 1.5f, w * .4f, .08f, 0f, 2.6f, acc); q.box(w * .28f, d * .62f + 1.5f, w * .4f, .1f); someone(w * .28f, d * .62f + .75f, 180f, 1)
                    if (!med) for (i in 0 until 9) m.box(w * .28f - 1f + i * .24f, d * .62f + 1.45f, .1f, .04f, 1.4f, 1.62f, 0xE0C36A)
                    m.flat(w * .62f, 2.4f, w - .5f, min(5.4f, d - 2.2f), .012f, acc, .9f); sofa(w * .8f, 2.6f, min(2f, w * .3f), -1f, if (med) 0x5AA6B8 else 0x5A4A3E); sofa(w * .8f, 5f, min(2f, w * .3f), 1f, if (med) 0x5AA6B8 else 0x5A4A3E); if (fits(w * .8f, 3.8f, 1f, .6f)) table(w * .8f, 3.8f, 1f, .6f)
                    plant(.5f, .6f); plant(w - .5f, .6f); plant(.5f, d - .6f); lamp(w * .28f, d * .5f); lamp(w * .8f, 3.8f); lamp(w / 2, 2f)
                } else { // a corridor along the front, rooms behind it
                    val y0 = 2.4f; val rn = max(1, ((w - 2.2f) / 3.6f).toInt()); val rw = (w - 2.2f) / rn; m.flat(0f, .5f, w, 1.9f, .012f, acc, .85f)
                    for (i in 0 until rn) { val x0 = i * rw; part(x0, y0, x0 + rw, y0, x0 + .8f); part(x0 + rw, y0, x0 + rw, d, -9f)
                        bed(x0 + rw - 1.1f, d - 1.25f, if (med) .95f else 1.6f, if (med) 0x9FD0DA else acc); if (rw > 2.6f) { solid(x0 + .45f, d - .4f, .55f, .5f, 0f, .55f, wood); m.box(x0 + .45f, d - .4f, .2f, .2f, .7f, .95f, 0xFFE2A6, 6f); m.box(x0 + .45f, d - .4f, .05f, .05f, .55f, .7f, 0x44474B) }
                        if (!med) { solid(x0 + .4f, y0 + 1.6f, .6f, 1.1f, 0f, 2.1f, wood); screen(x0 + rw * .62f, y0 + .13f, 1f, 1.2f, 1.75f) } else { m.box(x0 + rw - 2.1f, d - .5f, .05f, .05f, 0f, 1.9f, 0xB9C0C6); m.box(x0 + rw - 2.1f, d - .5f, .2f, .1f, 1.6f, 1.9f, 0xD6F0F5) }
                        lamp(x0 + rw / 2, (y0 + d) / 2) }
                    var lx = 1.5f; while (lx < w) { lamp(lx, 1.2f); lx += 3f } }
            }
            "office" -> {
                if (floor == 0) { counter(w / 2, d * .55f, min(3.4f, w * .5f), 0x3B4450); m.box(w / 2, d * .55f + 1.4f, min(4.4f, w * .6f), .1f, 0f, 2.5f, acc); q.box(w / 2, d * .55f + 1.4f, min(4.4f, w * .6f), .1f); someone(w / 2, d * .55f + .7f, 180f, 1); sofa(1.3f, d * .4f, 1.8f, 1f, 0x44505E); plant(.5f, .6f); plant(w - .5f, .6f) }
                else { var y = 1.8f; var i = 0; while (y < d - 1f) { var x = 1.2f; while (x < w - .9f) { desk(x, y); if (r(70 + i, 5) == 0 && fits(x, y - .7f, .5f, .5f)) someone(x + .8f, y - .7f, 40f, 2 + i); i++; x += 2.2f }; y += 2.3f } }
                var ly = 1.6f; while (ly < d) { m.box(w / 2, ly, w * .55f, .14f, high - .09f, high - .04f, 0xFFFFFF, 6f); ly += 2.4f }
            }
            "school" -> {
                screen(w / 2, d - .08f, min(4f, w * .5f), 1f, 2.1f, 0x24523A); table(w * .28f, d - 1.6f, 1.4f, .7f); someone(w * .5f, d - 1.1f, 180f, 1)
                var y = 2.6f; while (y < d - 3f) { var x = 1f; while (x < w - .8f) { if (fits(x, y, 1.1f, 1.2f)) { table(x, y, 1.05f, .5f, 0xD8B98A); chair(x, y - .5f, -1f, 0x3A5A8A); m.box(x + .2f, y, .22f, .3f, .76f, .79f, acc) }; x += 1.9f }; y += 1.6f }
                shelf(.35f, d * .5f, .5f, 2.2f); m.box(.05f, 2.4f, .04f, 1.4f, 1.2f, 2.1f, 0xB58A5A); lamp(w * .3f, d * .4f); lamp(w * .7f, d * .4f)
            }
            "mosque" -> {
                var y = 1.2f; while (y < d - .8f) { m.flat(.2f, y, w - .2f, y + .12f, .012f, 0xD9B45A); y += 1.2f }
                m.box(w / 2, d - .1f, 1.8f, .2f, 0f, 3.4f, 0x2F7F8C); m.box(w / 2, d - .22f, 1.1f, .06f, 0f, 2.6f, 0x1D4E5A); m.box(w / 2, d - .15f, 2.1f, .2f, 3.4f, 3.7f, 0xD9B45A)
                for (i in 0 until 7) m.box(w / 2 + 2.2f, d - .5f - i * .34f, .8f, .34f, 0f, 2.2f - i * .3f, wood); q.box(w / 2 + 2.2f, d - 1.5f, .8f, 2.4f)
                for (x in floatArrayOf(w * .2f, w * .8f)) solid(x, d * .45f, .5f, .5f, 0f, high, 0xE8E0CC)
                for (i in 0 until 12) { val a = i * PI.toFloat() / 6; m.box(w / 2 + cos(a) * 1.5f, d / 2 + sin(a) * 1.5f, .12f, .12f, 3.3f, 3.5f, 0xFFE7AE, 6f); m.box(w / 2 + cos(a) * 1.5f, d / 2 + sin(a) * 1.5f, .3f, .3f, 3.24f, 3.3f, 0xB8923A) }
                m.box(w / 2, d / 2, .04f, .04f, 3.3f, high, 0xB8923A); shelf(.35f, 3f, .5f, 1.6f, 1.2f)
            }
            "church" -> {
                var y = 2.6f; while (y < d - 3.4f) { for (x in floatArrayOf(w * .27f, w * .73f)) { val sx = w * .36f; m.box(x, y, sx, .4f, .42f, .47f, wood); m.box(x, y - .2f, sx, .06f, 0f, .95f, wood); q.box(x, y, sx, .45f) }; y += 1.15f }
                m.flat(w / 2 - .5f, .2f, w / 2 + .5f, d - 2f, .012f, 0x8C2B2F); solid(w / 2, d - 1.3f, 1.8f, .7f, 0f, 1f, 0xF1ECDD); m.box(w / 2, d - .1f, .16f, .1f, 2f, 4.2f, 0xD9B45A); m.box(w / 2, d - .1f, 1.2f, .1f, 3.3f, 3.46f, 0xD9B45A)
                for (e in floatArrayOf(-.6f, .6f)) { m.box(w / 2 + e, d - 1.3f, .06f, .06f, 1f, 1.3f, 0xFFFFFF); m.box(w / 2 + e, d - 1.3f, .04f, .04f, 1.3f, 1.37f, 0xFFB84D, 6f) }; lamp(w / 2, d / 2); lamp(w / 2, d * .25f)
            }
            else -> { // a home: the living room at the front, the bedroom and the kitchen behind it
                val y0 = d * .55f; val x0 = w * .5f; part(0f, y0, x0, y0, x0 * .5f); part(x0, y0, w, y0, x0 + .7f); part(x0, y0, x0, d, -9f)
                m.flat(.7f, 1.6f, x0 + .3f, y0 - .7f, .012f, acc, .9f); sofa(w * .24f, y0 - .65f, min(2f, w * .28f), 1f); if (fits(w * .24f, 2.2f, 1f, .6f)) table(w * .24f, 2.2f, 1f, .6f)
                solid(w * .22f, .3f, 1.3f, .4f, 0f, .5f, wood); m.box(w * .22f, .2f, 1.1f, .05f, .6f, 1.25f, 0x101114); m.wall(w * .22f - .5f, .24f, w * .22f + .5f, .24f, .65f, 1.2f, 0x4A8FC0, 1f, 6f)
                shelf(w - .35f, y0 - 1.3f, .45f, 1.4f, 2f); if (fits(w * .76f, 2.9f, 1.3f, 1.9f)) { table(w * .76f, 2.9f, 1.2f, .75f); chair(w * .76f, 2.25f, -1f); chair(w * .76f, 3.55f, 1f) }
                bed(1.1f, d - 1.15f, 1.6f); solid(x0 - .4f, d - 1f, .6f, 1.2f, 0f, 2.1f, wood); m.box(2.2f, d - .3f, .2f, .2f, .75f, 1f, 0xFFE2A6, 6f); m.box(2.2f, d - .3f, .4f, .4f, 0f, .55f, wood); m.box(2.2f, d - .3f, .05f, .05f, .55f, .75f, 0x44474B)
                val kw = w - x0 - (if (floors > 1) 2.3f else .3f); if (kw > 1f) { solid(x0 + .1f + kw / 2, d - .35f, kw, .6f, 0f, .88f, 0xE4E0D6); m.box(x0 + .1f + kw / 2, d - .35f, kw, .64f, .88f, .92f, 0x4A4D52); m.box(x0 + .1f + kw / 2, d - .22f, kw, .36f, 1.5f, 2.15f, 0xE4E0D6); m.box(x0 + .5f, d - .35f, .5f, .5f, .92f, .94f, 0x17181B) }
                solid(w - .4f, y0 + .55f, .65f, .7f, 0f, 1.85f, 0xDDE1E4); lamp(w * .3f, y0 / 2); lamp(w * .25f, (y0 + d) / 2); lamp(w * .75f, (y0 + d) / 2); plant(w - .5f, .6f)
                if (r(50, 2) == 0) someone(w * .55f, y0 - .8f, 200f, 1)
            }
        }
        return Inside(m, q, who, w, d, floor, floors)
    }

    // ---------------------------------------------------------------- the game

    private const val VS = """
uniform mat4 uM; uniform vec4 uAt; uniform float uSwing; uniform float uZ;
attribute vec3 aP; attribute vec3 aC; attribute vec3 aT;
varying vec3 vC; varying vec3 vT; varying vec3 vP;
void main(){
  vec3 p=aP;
  float hinge=abs(aT.x)>0.8?0.82:1.4;
  p.y+=aT.x*uSwing*max(0.0,hinge-p.z)*0.45;
  p=vec3(p.x*uAt.w+p.y*uAt.z+uAt.x, -p.x*uAt.z+p.y*uAt.w+uAt.y, p.z+uZ);
  vC=aC; vT=aT; vP=p; gl_Position=uM*vec4(p,1.0);
}"""
    private const val FS = """
precision highp float;
uniform vec3 uEye; uniform vec3 uSky; uniform vec3 uTint; uniform float uNight; uniform float uFog; uniform sampler2D uTex;
varying vec3 vC; varying vec3 vT; varying vec3 vP;
float h(vec2 p){ return fract(sin(dot(mod(p,97.0),vec2(12.9898,78.233)))*43758.5453); }
void main(){
  float k=vT.z; vec3 c=vC; float glow=0.0; float d=distance(vP,uEye);
  if(k>8.5){ c=uTint; glow=1.0; }
  else if(k>7.5) c*=uTint;
  else if(k>6.5){ float a=1.0-distance(vT.xy,vec2(0.5))*2.0; a=clamp(a,0.0,1.0); gl_FragColor=vec4(vC,a*a*0.5*uNight*clamp(1.0-d/uFog,0.0,1.0)); return; }
  else if(k>5.5) glow=1.0;
  else if(k>4.5){ c*=1.0; glow=uNight*0.35; }
  else if(k>3.5){ c=texture2D(uTex,vT.xy).rgb; glow=0.35+0.65*uNight; }
  else if(k>0.5){
    vec2 f=fract(vT.xy); vec2 id=floor(vT.xy); float shop=step(1.5,k);
    vec2 lo=mix(vec2(0.24,0.30),vec2(0.05,0.10),shop); vec2 hi=mix(vec2(0.76,0.82),vec2(0.95,0.76),shop);
    vec2 e=vec2(0.045,0.04);
    float fr=step(lo.x-e.x,f.x)*step(f.x,hi.x+e.x)*step(lo.y-e.y,f.y)*step(f.y,hi.y+e.y);
    float gl=step(lo.x,f.x)*step(f.x,hi.x)*step(lo.y,f.y)*step(f.y,hi.y);
    float mid=mix(step(abs(f.x-0.5),0.016),0.0,shop);
    float lit=step(mix(0.52,0.12,shop),h(id))*uNight;
    vec3 day=mix(vec3(0.24,0.33,0.41),vec3(0.55,0.70,0.80),f.y*0.7+h(id)*0.25);
    vec3 gls=mix(mix(day,vec3(0.07,0.09,0.14),uNight),mix(vec3(1.0,0.80,0.48),vec3(1.0,0.93,0.76),h(id+3.0)),lit);
    c*=1.0-0.10*step(f.y,0.035);
    c=mix(c,vec3(0.93,0.92,0.88)*(1.0-0.35*uNight),fr);
    c=mix(c,gls,gl*(1.0-mid)); glow=gl*lit*(1.0-mid);
  }
  float light=mix(1.0,0.30+0.42*exp(-d/7.0),uNight);
  c*=mix(light,1.0,glow); if(uNight>0.0) c*=mix(vec3(1.0),vec3(0.86,0.92,1.12),uNight*(1.0-glow)*0.8);
  float fog=clamp((d-uFog*0.35)/(uFog*0.65),0.0,1.0);
  gl_FragColor=vec4(mix(c,uSky,fog*fog),1.0);
}"""

    class Game(private val lat0: Double, private val lon0: Double) : GLSurfaceView.Renderer {
        // read by the screen
        internal var loading by mutableStateOf(true)
        internal var failed by mutableStateOf(false)
        internal var door by mutableStateOf<String?>(null)     // the name of the building whose door is in reach, or "" for the way out
        internal var place by mutableStateOf("")               // where the walker is, inside
        internal var lift by mutableStateOf(0)                 // 1 a floor above, 2 one below, 3 both; only at the lift
        // written by the fingers
        @Volatile internal var kx = 0f; @Volatile internal var ky = 0f
        @Volatile internal var yaw = 0f; @Volatile internal var pitch = 0f
        @Volatile private var use = 0; @Volatile private var jumpAsked = false; @Volatile private var tap: FloatArray? = null
        private var x = 0f; private var y = 0f; private var z = 0f; private var vz = 0f; private var bob = 0f; private var fade = 0f
        private var world: World? = null; @Volatile private var fresh: World? = null; @Volatile private var busy = false; @Volatile private var closed = false; @Volatile private var retryAt = 0L
        private var room: Inside? = null; private var house: Building? = null; private var placed = false
        private var goal: FloatArray? = null; private var goalHouse: Building? = null; private var stuck = 0f
        private var prog = 0; private val buf = IntArray(5); private val count = IntArray(5); private val tex = IntArray(1); private var stale = false
        private val proj = FloatArray(16); private val view = FloatArray(16); private val mvp = FloatArray(16); private var w = 1; private var h = 1; private var last = 0L
        private var uM = 0; private var uAt = 0; private var uSwing = 0; private var uZ = 0; private var uEye = 0; private var uSky = 0; private var uTint = 0; private var uNight = 0; private var uFog = 0; private var aP = 0; private var aC = 0; private var aT = 0
        private val figure = person(); private val auto = Mesh().also { car(it, 0f, 0f, 0f, 1f, 0xFFFFFF, 8f) }

        internal fun enter() { use = 1 }
        internal fun ride(up: Boolean) { use = if (up) 2 else 3 }
        internal fun jump() { jumpAsked = true }
        internal fun tapped(nx: Float, ny: Float) { tap = floatArrayOf(nx, ny) }
        internal fun retry() { failed = false; loading = true; fetch(x, y) }
        internal fun close() { closed = true }

        private fun fetch(cx: Float, cy: Float) {
            if (busy) return; busy = true
            Thread({
                try { val got = load(lat0, lon0, cx, cy); if (!closed) fresh = got; failed = false } catch (_: Throwable) { retryAt = android.os.SystemClock.uptimeMillis() + 20_000L; if (world == null && !closed) { failed = true; loading = false } }
                busy = false
            }, "street-game").apply { priority = Thread.MIN_PRIORITY + 2 }.start()
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            fun sh(type: Int, src: String) = GLES20.glCreateShader(type).also { GLES20.glShaderSource(it, src); GLES20.glCompileShader(it) }
            prog = GLES20.glCreateProgram().also { GLES20.glAttachShader(it, sh(GLES20.GL_VERTEX_SHADER, VS)); GLES20.glAttachShader(it, sh(GLES20.GL_FRAGMENT_SHADER, FS)); GLES20.glLinkProgram(it) }
            fun u(n: String) = GLES20.glGetUniformLocation(prog, n)
            uM = u("uM"); uAt = u("uAt"); uSwing = u("uSwing"); uZ = u("uZ"); uEye = u("uEye"); uSky = u("uSky"); uTint = u("uTint"); uNight = u("uNight"); uFog = u("uFog")
            aP = GLES20.glGetAttribLocation(prog, "aP"); aC = GLES20.glGetAttribLocation(prog, "aC"); aT = GLES20.glGetAttribLocation(prog, "aT")
            GLES20.glGenBuffers(5, buf, 0); GLES20.glGenTextures(1, tex, 0)
            send(3, figure); send(4, auto); stale = true; last = 0L
            if (world == null && fresh == null) fetch(0f, 0f)
        }
        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) { w = width.coerceAtLeast(1); h = height.coerceAtLeast(1); GLES20.glViewport(0, 0, w, h) }

        private fun send(i: Int, m: Mesh) {
            val b: FloatBuffer = ByteBuffer.allocateDirect(m.n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); b.put(m.a, 0, m.n).position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buf[i]); GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, m.n * 4, b, GLES20.GL_STATIC_DRAW); count[i] = m.n / STRIDE
        }
        /** The current street and room on the graphics chip again (new ones, or a new surface after the app was away). */
        private fun upload() {
            stale = false
            world?.let { o -> send(0, o.ground); send(1, o.solid)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
                o.signs?.let { GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, it, 0); GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D) } }
            room?.let { send(2, it.mesh) }
        }

        /** The first step: on the nearest street, looking along it. */
        private fun start(o: World) {
            var best = Float.MAX_VALUE; var bx = 0f; var by = 0f; var dir = 0f
            for (r in o.roads) if (r.walk) for (i in 0 until r.p.size / 2 - 1) { val x0 = r.p[i * 2]; val y0 = r.p[i * 2 + 1]; val dx = r.p[i * 2 + 2] - x0; val dy = r.p[i * 2 + 3] - y0; val l = dx * dx + dy * dy; if (l < .01f) continue
                val t = (-(x0 * dx + y0 * dy) / l).coerceIn(.02f, .98f); val px = x0 + dx * t; val py = y0 + dy * t; val far = hypot(px, py) + if (o.buildings.any { it.has(px, py) }) 500f else 0f
                if (far < best) { best = far; bx = px; by = py; dir = Math.toDegrees(atan2(dx, dy).toDouble()).toFloat() } }
            if (best < 400f) { x = bx; y = by; yaw = dir } else { var tries = 0; while (tries++ < 60 && o.buildings.any { it.has(x, y) }) x += 3f }
        }

        private fun goIn(b: Building, floor: Int) { val r = inside(b, floor); val fromLift = room != null; room = r; house = b; goal = null; goalHouse = null; send(2, r.mesh); fade = 1f
            if (fromLift) { x = r.w - 1.1f; y = r.d - .8f; yaw = 180f } else { x = r.w / 2; y = .7f; yaw = 0f }
            pitch = 0f; z = 0f; vz = 0f; place = b.name.ifBlank { kindName(b.kind) } + if (r.floors > 1) "  ·  " + (if (floor == 0) tr("Ground", "Zemin") else "$floor") else "" }
        private fun goOut() { val b = house ?: return; room = null; house = null; fade = 1f; x = b.dx + b.nx * .9f; y = b.dy + b.ny * .9f; yaw = Math.toDegrees(atan2(b.nx, b.ny).toDouble()).toFloat(); pitch = 0f; z = 0f; vz = 0f; place = "" }

        /** Out of every wall the walker stands too close to: along a wall this leaves only the part of the step that goes past it. */
        private fun push(q: Walls) { for (pass in 0 until 2) { var i = 0
            while (i < q.n) { val x0 = q.a[i]; val y0 = q.a[i + 1]; val x1 = q.a[i + 2]; val y1 = q.a[i + 3]; i += 4
                if (x < min(x0, x1) - BODY || x > max(x0, x1) + BODY || y < min(y0, y1) - BODY || y > max(y0, y1) + BODY) continue
                val dx = x1 - x0; val dy = y1 - y0; val l = dx * dx + dy * dy; val t = if (l < 1e-6f) 0f else (((x - x0) * dx + (y - y0) * dy) / l).coerceIn(0f, 1f)
                val ox = x - x0 - dx * t; val oy = y - y0 - dy * t; val d = hypot(ox, oy); if (d < BODY && d > 1e-4f) { x += ox / d * (BODY - d); y += oy / d * (BODY - d) } } } }

        /** A tap: the ground spot under it, or the door of the building it hit. */
        private fun aim(t: FloatArray) {
            val a = Math.toRadians(yaw.toDouble()); val p = Math.toRadians(pitch.toDouble()); val tn = tan(Math.toRadians(FOV / 2.0)); val asp = w.toDouble() / h
            val fx = sin(a) * cos(p); val fy = cos(a) * cos(p); val fz = sin(p); val ux = -sin(a) * sin(p); val uy = -cos(a) * sin(p); val uz = cos(p)
            val sx = t[0] * tn * asp; val sy = t[1] * tn; val dx = (fx + cos(a) * sx + ux * sy).toFloat(); val dy = (fy - sin(a) * sx + uy * sy).toFloat(); val dz = (fz + uz * sy).toFloat()
            val flat = if (dz < -.01f) (EYE + z) / -dz else 60f
            val r = room
            if (r != null) { goal = floatArrayOf(x + dx * min(flat, 20f), y + dy * min(flat, 20f)); goalHouse = null; stuck = 0f; return }
            val o = world ?: return; var hit = min(flat, 60f); var b: Building? = null
            for (c in o.buildings) { val n = c.p.size / 2; if (hypot(c.p[0] - x, c.p[1] - y) > 140) continue
                for (i in 0 until n) { val j = (i + 1) % n; val ex = c.p[j * 2] - c.p[i * 2]; val ey = c.p[j * 2 + 1] - c.p[i * 2 + 1]; val det = dx * ey - dy * ex; if (abs(det) < 1e-6f) continue
                    val qx = c.p[i * 2] - x; val qy = c.p[i * 2 + 1] - y; val s = (qx * ey - qy * ex) / det; val v = (qx * dy - qy * dx) / det
                    if (s > 0 && s < hit && v in 0f..1f && EYE + z + dz * s < c.height) { hit = s; b = c } } }
            val t2 = b; stuck = 0f
            if (t2 != null) { goal = floatArrayOf(t2.dx + t2.nx * .9f, t2.dy + t2.ny * .9f); goalHouse = t2 } else if (dz < -.01f) { goal = floatArrayOf(x + dx * hit, y + dy * hit); goalHouse = null }
        }

        private fun move(dt: Float) {
            val r = room; val o = world; val q = r?.walls ?: o?.walls ?: return
            tap?.let { tap = null; aim(it) }
            val a = Math.toRadians(yaw.toDouble()); var mx = 0f; var my = 0f; val f = hypot(kx, ky)
            if (f > .06f) { goal = null; goalHouse = null; val v = (if (f > .92f) 5.6f else 3f * f) * (if (r != null) .6f else 1f); mx = ((sin(a) * -ky + cos(a) * kx) / f).toFloat() * v; my = ((cos(a) * -ky - sin(a) * kx) / f).toFloat() * v }
            else goal?.let { g -> val dx = g[0] - x; val dy = g[1] - y; val l = hypot(dx, dy)
                if (l < .35f) { val b = goalHouse; goal = null; goalHouse = null; if (b != null && r == null) { goIn(b, 0); return } }
                else { val v = min(if (r != null) 2.6f else 4.6f, l * 4f); mx = dx / l * v; my = dy / l * v
                    // the head turns toward the way, unless the way is behind
                    var turn = (Math.toDegrees(atan2(dx, dy).toDouble()).toFloat() - yaw) % 360f; if (turn > 180) turn -= 360f; if (turn < -180) turn += 360f; if (l > 1f) yaw += turn * min(1f, dt * 2.5f) } }
            val bx = x; val by = y; x += mx * dt; y += my * dt; push(q)
            val gone = hypot(x - bx, y - by); if (goal != null) { stuck = if (gone < dt * .5f) stuck + dt else 0f
                // stopped by a corner: near enough to the door it still goes in
                if (stuck > .5f) { val b = goalHouse; goal = null; goalHouse = null; if (b != null && r == null && hypot(b.dx - x, b.dy - y) < 3f) { goIn(b, 0); return } } }
            bob += gone * 2.6f
            if (jumpAsked) { jumpAsked = false; if (z <= 0f) vz = if (r != null) 2.6f else 4.4f }
            if (z > 0f || vz > 0f) { z += vz * dt; vz -= 11f * dt; if (z <= 0f) { z = 0f; vz = 0f } }
            when (val u = use) { 0 -> {} else -> { use = 0
                if (r == null) { o?.buildings?.filter { reach(it) < 2.4f }?.minByOrNull { reach(it) }?.let { if (u == 1) { goIn(it, 0); return } } }
                else { val b = house; val atLift = r.floors > 1 && hypot(x - (r.w - 1.1f), y - r.d) < 1.8f
                    if (u == 1 && r.floor == 0 && hypot(x - r.w / 2, y) < 1.7f) { goOut(); return }
                    if (b != null && atLift && u == 2 && r.floor < r.floors - 1) { goIn(b, r.floor + 1); return }
                    if (b != null && atLift && u == 3 && r.floor > 0) { goIn(b, r.floor - 1); return } } } }
            // what is in reach, told to the screen only when it changes
            val nd: String?; val nl: Int
            if (r == null) { nd = o?.buildings?.filter { reach(it) < 2.4f }?.minByOrNull { reach(it) }?.let { it.name.ifBlank { kindName(it.kind) } }; nl = 0 }
            else { nd = if (r.floor == 0 && hypot(x - r.w / 2, y) < 1.7f) "" else null; nl = if (r.floors > 1 && hypot(x - (r.w - 1.1f), y - r.d) < 1.8f) (if (r.floor < r.floors - 1) 1 else 0) + (if (r.floor > 0) 2 else 0) else 0 }
            if (nd != door) door = nd; if (nl != lift) lift = nl
            if (r == null && o != null && hypot(x - o.cx, y - o.cy) > 75f && fresh == null && android.os.SystemClock.uptimeMillis() > retryAt) fetch(x, y)
        }
        private fun reach(b: Building) = if (b.height <= 2.5f) 99f else hypot(b.dx - x, b.dy - y)

        private fun walkAll(o: World, dt: Float) { for (m in o.movers) { val r = m.road ?: continue
            fun ax(i: Int) = r.p[i * 2]
            fun ay(i: Int) = r.p[i * 2 + 1]
            val x0 = ax(m.seg); val y0 = ay(m.seg); val x1 = ax(m.seg + 1); val y1 = ay(m.seg + 1); val l = hypot(x1 - x0, y1 - y0).coerceAtLeast(.01f); val ux = (x1 - x0) / l * m.dir; val uy = (y1 - y0) / l * m.dir
            // a car waits for whoever stands before it
            val ahead = (x - m.x) * ux + (y - m.y) * uy; val aside = abs((x - m.x) * uy - (y - m.y) * ux); val wait = m.car && room == null && ahead > 0 && ahead < 7f && aside < 1.6f
            if (!wait) { m.t += m.speed * dt; m.phase += m.speed * dt * 4.4f }
            if (m.t > l) { m.t = 0f; val next = m.seg + m.dir
                if (next in 0..(r.p.size / 2 - 2)) m.seg = next
                else { val ex = if (m.dir > 0) x1 else x0; val ey = if (m.dir > 0) y1 else y0; val turns = ArrayList<Triple<Road, Int, Int>>()
                    for (c in o.roads) if (if (m.car) c.cars else c.walk) { val e = c.p.size / 2 - 1; for (i in 0..e) if (hypot(c.p[i * 2] - ex, c.p[i * 2 + 1] - ey) < .6f) { if (i < e && !(c === r && i == m.seg)) turns += Triple(c, i, 1); if (i > 0 && !(c === r && i - 1 == m.seg)) turns += Triple(c, i - 1, -1) } }
                    if (turns.isEmpty()) m.dir = -m.dir else turns[(Math.random() * turns.size).toInt().coerceAtMost(turns.size - 1)].let { m.road = it.first; m.seg = it.second; m.dir = it.third } }
                continue }
            val s = if (m.dir > 0) m.t else l - m.t; val off = if (m.car) r.w * .22f else if (r.w >= 6f) r.w / 2 + 1.25f else .4f
            m.x = x0 + (x1 - x0) * s / l + uy * off; m.y = y0 + (y1 - y0) * s / l - ux * off
            var turn = (Math.toDegrees(atan2(ux, uy).toDouble()).toFloat() - m.head) % 360f; if (turn > 180) turn -= 360f; if (turn < -180) turn += 360f; m.head += turn * min(1f, dt * 6f) } }

        private fun draw(i: Int) { if (count[i] == 0) return
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buf[i])
            GLES20.glEnableVertexAttribArray(aP); GLES20.glEnableVertexAttribArray(aC); GLES20.glEnableVertexAttribArray(aT)
            GLES20.glVertexAttribPointer(aP, 3, GLES20.GL_FLOAT, false, STRIDE * 4, 0); GLES20.glVertexAttribPointer(aC, 3, GLES20.GL_FLOAT, false, STRIDE * 4, 12); GLES20.glVertexAttribPointer(aT, 3, GLES20.GL_FLOAT, false, STRIDE * 4, 24)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count[i]) }

        override fun onDrawFrame(gl: GL10?) {
            val now = System.nanoTime(); val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(.05f); last = now
            fresh?.let { fresh = null; world = it; if (!placed) { placed = true; start(it) }; loading = false; upload() }
            if (stale) upload()
            move(dt); if (room == null) world?.let { walkAll(it, dt) }
            val c = java.util.Calendar.getInstance(); val t = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60f
            val out = when { t < 5.5f || t > 20f -> 1f; t < 7f -> (7f - t) / 1.5f; t > 18f -> (t - 18f) / 2f; else -> 0f }
            val r = room; val sky = floatArrayOf(.66f + (.03f - .66f) * out, .80f + (.05f - .80f) * out, .92f + (.11f - .92f) * out)
            if (fade > 0f) fade = (fade - dt * 3f).coerceAtLeast(0f); if (r != null) { sky[0] = .9f; sky[1] = .88f; sky[2] = .84f }
            GLES20.glClearColor(sky[0], sky[1], sky[2], 1f); GLES20.glDepthMask(true); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            if (world == null || prog == 0) return
            val ez = EYE + z + sin(bob) * .035f; val a = Math.toRadians(yaw.toDouble()); val p = Math.toRadians(pitch.toDouble())
            Matrix.perspectiveM(proj, 0, FOV, w.toFloat() / h, .08f, 320f)
            Matrix.setLookAtM(view, 0, x, y, ez, x + (sin(a) * cos(p)).toFloat(), y + (cos(a) * cos(p)).toFloat(), ez + sin(p).toFloat(), 0f, 0f, 1f)
            Matrix.multiplyMM(mvp, 0, proj, 0, view, 0)
            GLES20.glUseProgram(prog); GLES20.glUniformMatrix4fv(uM, 1, false, mvp, 0); GLES20.glUniform3f(uEye, x, y, ez); GLES20.glUniform3f(uSky, sky[0], sky[1], sky[2]); GLES20.glUniform3f(uTint, 1f, 1f, 1f)
            // coming through a door the light comes up from dark
            GLES20.glUniform1f(uNight, if (r != null) fade else max(out, fade)); GLES20.glUniform1f(uFog, if (r != null) 400f else 185f)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
            fun at(px: Float, py: Float, head: Float, swing: Float, up: Float) { val q = Math.toRadians(head.toDouble()); GLES20.glUniform4f(uAt, px, py, sin(q).toFloat(), cos(q).toFloat()); GLES20.glUniform1f(uSwing, swing); GLES20.glUniform1f(uZ, up) }
            at(0f, 0f, 0f, 0f, 0f)
            if (r == null) {
                // the ground lies in layers at one height: painted in order, without depth, so nothing flickers
                GLES20.glDisable(GLES20.GL_DEPTH_TEST); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA); draw(0)
                GLES20.glDisable(GLES20.GL_BLEND); GLES20.glEnable(GLES20.GL_DEPTH_TEST); draw(1)
            } else { GLES20.glEnable(GLES20.GL_DEPTH_TEST); GLES20.glUniform3f(uTint, .70f - .64f * out, .86f - .78f * out, .97f - .81f * out); draw(2) }
            for (m in r?.movers ?: world?.movers.orEmpty()) { if (hypot(m.x - x, m.y - y) > 150) continue
                GLES20.glUniform3f(uTint, (m.tint shr 16 and 255) / 255f, (m.tint shr 8 and 255) / 255f, (m.tint and 255) / 255f)
                at(m.x, m.y, m.head, if (m.car || m.speed == 0f) 0f else sin(m.phase), 0f); draw(if (m.car) 4 else 3) }
        }
    }
    private const val FOV = 66f

    // ---------------------------------------------------------------- the screen

    @Composable
    fun View(at: Pair<Double, Double>) {
        val game = remember(at) { Game(at.first, at.second) }
        var gl by remember { mutableStateOf<GLSurfaceView?>(null) }
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner, gl) {
            val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_PAUSE) gl?.onPause() else if (e == Lifecycle.Event.ON_RESUME) gl?.onResume() }
            owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
        }
        DisposableEffect(game) { onDispose { game.close() } }
        var origin by remember { mutableStateOf<Offset?>(null) }; var knob by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            androidx.compose.runtime.key(game) {
                AndroidView({ c -> GLSurfaceView(c).apply { setEGLContextClientVersion(2); setEGLConfigChooser(true); setRenderer(game); renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY; gl = this } }, Modifier.fillMaxSize(), onRelease = { it.onPause() })
            }
            Canvas(Modifier.fillMaxSize().pointerInput(game) {
                val reach = 54.dp.toPx(); val slop = 9.dp.toPx()
                awaitEachGesture {
                    // each finger has its own work: one that lands on the left is the stick, any other one turns the head; a short touch that stays put is a tap
                    val first = awaitFirstDown(); val base = HashMap<androidx.compose.ui.input.pointer.PointerId, Offset>(); val moved = HashSet<androidx.compose.ui.input.pointer.PointerId>()
                    var stick: androidx.compose.ui.input.pointer.PointerId? = null
                    base[first.id] = first.position; if (first.position.x < size.width * .45f) stick = first.id; first.consume(); val t0 = first.uptimeMillis
                    while (true) {
                        val e = awaitPointerEvent()
                        for (c in e.changes) {
                            if (c.pressed && !c.previousPressed) { base[c.id] = c.position; if (stick == null && c.position.x < size.width * .45f) stick = c.id }
                            val b = base[c.id] ?: continue
                            if ((c.position - b).getDistance() > slop) moved += c.id
                            if (!c.pressed) {
                                if (c.id == stick) { stick = null; origin = null; knob = Offset.Zero; game.kx = 0f; game.ky = 0f }
                                if (c.id !in moved && c.uptimeMillis - t0 < 350) game.tapped(c.position.x / size.width * 2 - 1, 1 - c.position.y / size.height * 2)
                                base.remove(c.id)
                            } else if (c.id == stick) { if (c.id in moved) { origin = b; var v = (c.position - b) / reach; val l = v.getDistance(); if (l > 1f) v /= l; knob = v; game.kx = v.x; game.ky = v.y } }
                            else if (c.id in moved) { val m = c.position - c.previousPosition; game.yaw += m.x * 150f / size.width.coerceAtMost(size.height); game.pitch = (game.pitch - m.y * 110f / size.width.coerceAtMost(size.height)).coerceIn(-70f, 75f) }
                            c.consume()
                        }
                        if (e.changes.none { it.pressed }) break
                    }
                    origin = null; knob = Offset.Zero; game.kx = 0f; game.ky = 0f
                }
            }) {
                val o = origin ?: return@Canvas; val r = 54.dp.toPx()
                drawCircle(Color(0x44000000), r, o); drawCircle(Color(0x99FFFFFF), r, o, style = Stroke(1.5.dp.toPx())); drawCircle(Color(0xDDFFFFFF), 23.dp.toPx(), o + knob * r)
            }
            val glass = Color(0xD9000000)
            if (game.place.isNotEmpty()) Text(game.place, color = Color.White, fontSize = 14.sp, maxLines = 1, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 24.dp, end = 24.dp).clip(RoundedCornerShape(18.dp)).background(glass).padding(horizontal = 14.dp, vertical = 8.dp))
            if (game.loading) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            if (game.failed) Box(Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape).background(glass).clickable { game.retry() }, contentAlignment = Alignment.Center) { PIcon("refresh", Color.White, 26.dp) }
            game.door?.let { n -> Row(Modifier.align(Alignment.Center).padding(top = 170.dp).clip(RoundedCornerShape(24.dp)).background(glass).clickable { game.enter() }.padding(horizontal = 18.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MapGlyph("door", Color.White, 22.dp); Text(n.ifEmpty { tr("Outside", "Dışarı") }, color = Color.White, fontSize = 15.sp, maxLines = 1) } }
            Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                @Composable fun knobButton(icon: String, on: () -> Unit) = Box(Modifier.size(50.dp).clip(CircleShape).background(glass).clickable(onClick = on), contentAlignment = Alignment.Center) { PIcon(icon, Color.White, 22.dp) }
                if (game.lift and 1 != 0) knobButton("up") { game.ride(true) }
                if (game.lift and 2 != 0) knobButton("down") { game.ride(false) }
                if (game.lift == 0 && game.door == null && !game.loading && !game.failed) knobButton("up") { game.jump() }
            }
        }
    }
}
