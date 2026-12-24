package com.umutk.pulse.extras.launcher

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * What there is to see in space, drawn here and by nothing else: the International Space Station as a body in three dimensions (its truss, eight solar wings,
 * radiators and pressurised modules, turned, lit and sorted by depth), the five satellites of the desktop, each of its own build, the turning Earth, and the sky.
 * It knows nothing of Android, so the desktop, the live wallpaper and the taskbar draw from the same place.
 */
internal object SpaceArt {
    /** The sun's direction in the picture: from the upper left, a little towards the eye. */
    private const val SX = -.52f; private const val SY = -.58f; private const val SZ = .63f

    // ------------------------------------------------------------------ the station

    private class P3(val x: Float, val y: Float, val z: Float)
    /** One thing to draw and how near it is. */
    private class Piece(val depth: Float, val draw: DrawScope.() -> Unit)

    /**
     * The station about (0, 0), its truss some 200 units long. [yaw], [pitch] and [roll] in degrees turn it; [lamp] its lights; [level] 0 low, 1 medium, 2 ultra.
     * [track] is how far the wings have turned after the sun.
     */
    fun DrawScope.station(yaw: Float, pitch: Float, roll: Float, lamp: Boolean, level: Int, track: Float = 0f, shade: Float = 1f) {
        val k = (PI / 180).toFloat()
        val cy = cos(yaw * k); val sy = sin(yaw * k); val cp = cos(pitch * k); val sp = sin(pitch * k); val cr = cos(roll * k); val sr = sin(roll * k)
        // turned about the upright, then tipped towards the eye, then leaned; z comes at the eye
        fun turn(p: P3): P3 {
            val x1 = p.x * cy - p.y * sy; val y1 = p.x * sy + p.y * cy
            val y2 = y1 * cp - p.z * sp; val z2 = y1 * sp + p.z * cp
            return P3(x1 * cr - y2 * sr, x1 * sr + y2 * cr, z2)
        }
        fun flat(p: P3): Offset { val f = 1f + p.z / 620f; return Offset(p.x * f, p.y * f) }
        fun at(x: Float, y: Float, z: Float) = turn(P3(x, y, z))
        val out = ArrayList<Piece>(48)
        fun dimmed(c: Color) = Color(c.red * shade, c.green * shade, c.blue * shade, c.alpha)

        /** A flat plate from its middle [c] and two half sides; [paint] draws on it with the plate's own corners. */
        fun plate(c: P3, a: P3, b: P3, bias: Float = 0f, paint: DrawScope.(List<Offset>, Float) -> Unit) {
            val m = turn(c)
            val q = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).map { (s, t) -> flat(turn(P3(c.x + a.x * s + b.x * t, c.y + a.y * s + b.y * t, c.z + a.z * s + b.z * t))) }
            // its light: the normal against the sun
            val u = turn(a); val v = turn(b)
            var nx = u.y * v.z - u.z * v.y; var ny = u.z * v.x - u.x * v.z; var nz = u.x * v.y - u.y * v.x
            val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f); nx /= l; ny /= l; nz /= l
            if (nz < 0) { nx = -nx; ny = -ny; nz = -nz }
            out += Piece(m.z + bias) { paint(q, nx * SX + ny * SY + nz * SZ) }
        }
        /** A round module between two points, with rings and end cones. */
        fun can(a: P3, b: P3, r: Float, tint: Color, rings: Int = 3, cone: Float = .55f, gold: Boolean = false, r2: Float = r) {
            val ta = turn(a); val tb = turn(b)
            out += Piece((ta.z + tb.z) / 2) {
                val p = flat(ta); val q = flat(tb); val dx = q.x - p.x; val dy = q.y - p.y; val len = hypot(dx, dy)
                val ln = sqrt((tb.x - ta.x) * (tb.x - ta.x) + (tb.y - ta.y) * (tb.y - ta.y) + (tb.z - ta.z) * (tb.z - ta.z)).coerceAtLeast(.01f)
                val end = abs(tb.z - ta.z) / ln
                val ang = if (len < .01f) 0f else (atan2(dy, dx) / k)
                translate(p.x, p.y) { rotate(ang, Offset.Zero) {
                    // which side of it the sun is on
                    val side = -(SX * -sin(ang * k) + SY * cos(ang * k))
                    val lit = lerp(tint, Color.White, .35f); val dark = Color(tint.red * .20f, tint.green * .22f, tint.blue * .28f)
                    val stops = if (side >= 0) listOf(lerp(tint, dark, .25f), lit, tint, lerp(tint, dark, .7f), dark) else listOf(dark, lerp(tint, dark, .7f), tint, lit, lerp(tint, dark, .25f))
                    val body = Path().apply {
                        moveTo(0f, -r * cone); quadraticBezierTo(len * .05f, -r, len * .1f, -r); lineTo(len * .92f, -r2); quadraticBezierTo(len, -r2 * .9f, len, -r2 * cone)
                        lineTo(len, r2 * cone); quadraticBezierTo(len, r2 * .9f, len * .92f, r2); lineTo(len * .1f, r); quadraticBezierTo(len * .05f, r, 0f, r * cone); close()
                    }
                    drawPath(body, Brush.verticalGradient(stops.map(::dimmed), -maxOf(r, r2), maxOf(r, r2)))
                    // the far or near end, seen as an ellipse
                    val ew = r2 * cone * end
                    if (ew > .4f) { val ex = if (tb.z > ta.z) len else 0f; val er = if (tb.z > ta.z) r2 * cone else r * cone
                        drawOval(dimmed(lerp(tint, dark, .35f)), Offset(ex - ew, -er), Size(ew * 2, er * 2)); drawOval(dimmed(Color(0xFF22262E)), Offset(ex - ew * .5f, -er * .5f), Size(ew, er)) }
                    for (i in 1..rings) { val x = len * (.1f + .82f * i / (rings + 1)); drawLine(dimmed(Color(0x66303848)), Offset(x, -r * .97f), Offset(x, r * .97f), .5f)
                        if (level == 2) drawLine(Color(0x55FFFFFF), Offset(x + .6f, -r * .9f), Offset(x + .6f, r * .2f), .35f) }
                    if (gold) drawRect(dimmed(Color(0x66C08A3C)), Offset(len * .15f, -r * .35f), Size(len * .5f, r * .8f))
                    if (level == 2) {
                        // the handrails and small boxes on the hull
                        drawLine(dimmed(Color(0xFFD9B24A)), Offset(len * .16f, -r * .45f), Offset(len * .84f, -r2 * .45f), .4f)
                        for (i in 0..3) drawRect(dimmed(Color(if (i % 2 == 0) 0xFFB9BEC8 else 0xFF6E7684)), Offset(len * (.2f + i * .19f), r * (.12f + .1f * (i % 3))), Size(1.7f, 1.2f))
                    }
                } }
            }
        }

        // ---- the truss: a square lattice, drawn as two bright rails with their cross bars
        val tz = 5.5f
        for (i in -5..4) {
            val x0 = i * 20f; val x1 = x0 + 20f
            if (abs(x0 + 10f) > 98) continue
            val a = at(x0, 0f, tz)
            out += Piece(a.z + 1f) {
                val h = 2.9f
                val c = listOf(flat(at(x0, -h, tz + h)), flat(at(x1, -h, tz + h)), flat(at(x0, h, tz + h)), flat(at(x1, h, tz + h)), flat(at(x0, -h, tz - h)), flat(at(x1, -h, tz - h)), flat(at(x0, h, tz - h)), flat(at(x1, h, tz - h)))
                drawPath(Path().apply { moveTo(c[0].x, c[0].y); lineTo(c[1].x, c[1].y); lineTo(c[7].x, c[7].y); lineTo(c[6].x, c[6].y); close() }, dimmed(Color(0xFF4B525E)))
                if (abs(i + .5f) < 3) drawPath(Path().apply { moveTo(c[0].x, c[0].y); lineTo(c[1].x, c[1].y); lineTo(c[3].x, c[3].y); lineTo(c[2].x, c[2].y); close() }, dimmed(Color(0xFF8E939C)))
                val n = if (level == 0) 2 else 4
                for (j in 0..n) { val t = j / n.toFloat(); fun m(p: Offset, q: Offset, t: Float) = Offset(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t)
                    drawLine(dimmed(Color(0xFFC9CDD4)), m(c[0], c[1], t), m(c[2], c[3], t), .55f)
                    if (j < n) { drawLine(dimmed(Color(0xFFA9AFB9)), m(c[0], c[1], t), m(c[2], c[3], t + 1f / n), .45f); if (level > 0) drawLine(dimmed(Color(0xFF7D8490)), m(c[2], c[3], t), m(c[6], c[7], t + 1f / n), .4f) } }
                for ((p, q) in listOf(0 to 1, 2 to 3, 4 to 5, 6 to 7)) drawLine(dimmed(if (p < 4) Color(0xFFE3E6EA) else Color(0xFF8F96A2)), c[p], c[q], if (p < 4) .95f else .7f)
                if (level > 0 && abs(i + .5f) < 4) { val b = m2(c[0], c[3]); drawRect(dimmed(Color(0xFFEDEFF2)), Offset(b.x - 2.2f, b.y - 1.4f), Size(4.4f, 2.8f)); drawRect(dimmed(Color(0xFF9A7B3C)), Offset(b.x + 2.6f, b.y - 1f), Size(2f, 2f)) }
            }
        }

        // ---- the eight wings, two blankets of cells each, on their masts; they lean after the sun together
        val lean = track * k; val wc = cos(lean); val ws = sin(lean)
        for (x in floatArrayOf(-92f, -64f, 64f, 92f)) for (s in floatArrayOf(-1f, 1f)) {
            val mid = 41f * s
            // the mast, its box at the foot
            val a = at(x, 4f * s, tz); val b = at(x, 76f * s, tz)
            out += Piece((a.z + b.z) / 2 + .6f) { drawLine(dimmed(Color(0xFFD8DCE2)), flat(a), flat(b), 1f); drawCircle(dimmed(Color(0xFFB7BDC7)), 2.4f, flat(a)) }
            for (h in floatArrayOf(-1f, 1f)) plate(P3(x + 6.1f * h * wc, mid, tz + 6.1f * h * ws), P3(5.2f * wc, 0f, 5.2f * ws), P3(0f, 34f, 0f)) { q, light ->
                val glint = ((light - .55f) / .45f).coerceIn(0f, 1f)
                val base = lerp(Color(0xFF10141F), Color(0xFF6B4526), .25f + .55f * light.coerceIn(0f, 1f)); val far = lerp(Color(0xFF1B2342), Color(0xFFD08A45), glint * glint)
                val p = Path().apply { moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close() }
                drawPath(p, Brush.linearGradient(listOf(dimmed(far), dimmed(base), dimmed(lerp(base, Color(0xFF0C1020), .45f))), q[0], q[2]))
                fun on(u: Float, v: Float): Offset { val l = Offset(q[0].x + (q[3].x - q[0].x) * v, q[0].y + (q[3].y - q[0].y) * v); val r = Offset(q[1].x + (q[2].x - q[1].x) * v, q[1].y + (q[2].y - q[1].y) * v); return Offset(l.x + (r.x - l.x) * u, l.y + (r.y - l.y) * u) }
                val rows = if (level == 0) 8 else if (level == 1) 16 else 28
                for (i in 1 until rows) { val v = i / rows.toFloat(); drawLine(dimmed(if (i % 4 == 0) Color(0x99E0B070) else Color(0x55C89A60)), on(0f, v), on(1f, v), if (i % 4 == 0) .45f else .3f) }
                if (level > 0) for (i in 1..3) drawLine(dimmed(Color(0x44C89A60)), on(i / 4f, 0f), on(i / 4f, 1f), .3f)
                drawPath(p, dimmed(Color(0xFFCAB08A)), style = Stroke(.45f))
                // the ends' white boxes
                drawLine(dimmed(Color(0xFFF0F1F3)), q[0], q[1], 1.4f); drawLine(dimmed(Color(0xFFF0F1F3)), q[3], q[2], 1.4f)
            }
        }
        // ---- the white radiators: three folds each side of the middle, and those by the wings
        for (s in floatArrayOf(-1f, 1f)) {
            for (j in -1..1) plate(P3(s * 24f + j * 7.2f, -21f, tz - 8f), P3(3.3f, 0f, 0f), P3(0f, 16f, 6f)) { q, light -> radiator(q, light, level, ::dimmed) }
            plate(P3(s * 78f, 0f, tz - 13f), P3(4f, 0f, 0f), P3(0f, 2.4f, 11f)) { q, light -> radiator(q, light, 0, ::dimmed) }
        }

        // ---- the modules, along the way it flies: the Russian ones aft, the laboratories ahead
        val mz = -4.5f; val white = Color(0xFFE6E8EC); val cream = Color(0xFFD9D3C4); val silver = Color(0xFFC3C9D2)
        can(P3(0f, -62f, mz), P3(0f, -40f, mz), 5.2f, cream, 4, .5f, gold = true, r2 = 6.6f)        // Zvezda
        can(P3(0f, -40f, mz), P3(0f, -14f, mz), 6.4f, cream, 4, .6f, gold = true)                   // Zarya
        can(P3(0f, -14f, mz), P3(0f, 2f, mz), 7f, silver, 2)                                        // Unity
        can(P3(0f, 2f, mz), P3(0f, 25f, mz), 7.2f, white, 5)                                        // Destiny
        can(P3(0f, 25f, mz), P3(0f, 40f, mz), 7f, silver, 2)                                        // Harmony
        can(P3(7f, 33f, mz), P3(27f, 33f, mz), 6.8f, white, 3)                                      // Columbus
        can(P3(-7f, 33f, mz), P3(-37f, 33f, mz), 7f, white, 5)                                      // Kibo
        can(P3(-25f, 33f, mz + 8f), P3(-25f, 33f, mz + 17f), 5.4f, white, 1)                        // and its store on top
        can(P3(7f, -6f, mz), P3(20f, -6f, mz), 5.4f, silver, 2)                                     // the airlock
        can(P3(-7f, -6f, mz), P3(-22f, -6f, mz), 6.2f, silver, 2)                                   // Tranquility
        can(P3(-15f, -6f, mz - 6f), P3(-15f, -6f, mz - 11f), 4.2f, Color(0xFFB9C2CE), 0, .7f)       // the cupola under it
        can(P3(0f, -28f, mz - 6f), P3(0f, -28f, mz - 22f), 4.6f, Color(0xFFBDB6A6), 2, .4f)         // a ship at rest under Zarya
        can(P3(0f, -51f, mz - 6f), P3(0f, -51f, mz - 26f), 5.8f, white, 3, .5f)                     // Nauka
        can(P3(0f, 40f, mz), P3(0f, 54f, mz), 5.6f, Color(0xFFF2F4F6), 1, .55f, r2 = 3.6f)          // a capsule at the front door
        // Kibo's open porch and its little arm
        plate(P3(-44f, 33f, mz - 1f), P3(6f, 0f, 0f), P3(0f, 6f, 0f)) { q, l -> val p = Path().apply { moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close() }; drawPath(p, dimmed(lerp(Color(0xFF6D7480), Color(0xFFD9DDE3), l.coerceIn(0f, 1f)))); drawPath(p, dimmed(Color(0xFF4A505B)), style = Stroke(.5f)); drawLine(dimmed(Color(0xFFB88B3A)), m2(q[0], q[1]), m2(q[2], q[3]), 2f) }
        // Zvezda's and the ships' own small wings
        for ((y, z, w, h) in listOf(listOf(-54f, mz, 14f, 3f), listOf(-28f, mz - 16f, 8f, 1.8f), listOf(-51f, mz - 18f, 13f, 2.4f))) for (s in floatArrayOf(-1f, 1f))
            plate(P3(s * (7f + w), y, z), P3(w, 0f, 0f), P3(0f, h, h * .4f)) { q, l -> cells(q, l, if (level == 0) 5 else 9, ::dimmed) }
        // the big arm, bent over the laboratories
        run {
            val j = listOf(at(5f, 14f, mz + 7f), at(17f, 20f, mz + 25f), at(30f, 38f, mz + 17f), at(31f, 44f, mz + 11f))
            out += Piece(j[1].z) { for (i in 0..2) { drawLine(dimmed(Color(0xFF9AA0AA)), flat(j[i]), flat(j[i + 1]), 1.9f, StrokeCap.Round); drawLine(dimmed(Color(0xFFF1F2F4)), flat(j[i]), flat(j[i + 1]), .9f, StrokeCap.Round) }; j.forEach { drawCircle(dimmed(Color(0xFFD8DBE0)), 1.5f, flat(it)) } }
        }
        // the dish and the aerials
        val dish = at(-10f, 3f, tz + 13f); val foot = at(-8f, 1f, tz + 3f)
        out += Piece(dish.z + 1) { val c = flat(dish); drawLine(dimmed(Color(0xFFB4BAC4)), flat(foot), c, .8f); drawOval(Brush.linearGradient(listOf(Color.White, dimmed(Color(0xFF8B93A0))), c + Offset(-4f, -4f), c + Offset(4f, 4f)), c - Offset(4.6f, 3.4f), Size(9.2f, 6.8f)); drawCircle(dimmed(Color(0xFF555C68)), .8f, c) }

        out.sortBy { it.depth }
        out.forEach { it.draw(this) }

        // the lights: red to port, green to starboard, white strobes; a warm light in the cupola
        fun lamp(p: P3, c: Color, r: Float) { val o = flat(p); drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .75f), Color.Transparent), o, r * 5), r * 5, o); drawCircle(c, r, o) }
        if (lamp) { lamp(at(-102f, 0f, tz), Color(0xFFFF4A3D), 1.1f); lamp(at(102f, 0f, tz), Color(0xFF46E68A), 1.1f) } else { lamp(at(0f, -64f, mz), Color.White, 1f) }
        lamp(at(-15f, -6f, mz - 11f), Color(0xFFFFD58A), .9f); lamp(at(0f, 42f, mz + 5f), Color(0xFFFFE6B0), .6f)
    }
    private fun m2(a: Offset, b: Offset) = Offset((a.x + b.x) / 2, (a.y + b.y) / 2)
    private fun DrawScope.radiator(q: List<Offset>, light: Float, level: Int, dim: (Color) -> Color) {
        val p = Path().apply { moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close() }
        drawPath(p, Brush.linearGradient(listOf(dim(lerp(Color(0xFF8D94A0), Color.White, light.coerceIn(0f, 1f))), dim(lerp(Color(0xFF6E7582), Color(0xFFE3E6EB), light.coerceIn(0f, 1f)))), q[0], q[2]))
        val n = if (level == 0) 3 else 7
        for (i in 1 until n) { val v = i / n.toFloat(); drawLine(dim(Color(0x77707A8A)), Offset(q[0].x + (q[3].x - q[0].x) * v, q[0].y + (q[3].y - q[0].y) * v), Offset(q[1].x + (q[2].x - q[1].x) * v, q[1].y + (q[2].y - q[1].y) * v), .4f) }
        drawPath(p, dim(Color(0xFFB8BEC8)), style = Stroke(.4f))
    }
    /** A small wing of dark blue cells between four corners. */
    private fun DrawScope.cells(q: List<Offset>, light: Float, n: Int, dim: (Color) -> Color) {
        val p = Path().apply { moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close() }
        val g = light.coerceIn(0f, 1f)
        drawPath(p, Brush.linearGradient(listOf(dim(lerp(Color(0xFF122C5E), Color(0xFF6FA2E8), g * g)), dim(Color(0xFF12254C))), q[0], q[2]))
        for (i in 1 until n) { val u = i / n.toFloat(); drawLine(dim(Color(0x77A9C1E8)), Offset(q[0].x + (q[1].x - q[0].x) * u, q[0].y + (q[1].y - q[0].y) * u), Offset(q[3].x + (q[2].x - q[3].x) * u, q[3].y + (q[2].y - q[3].y) * u), .35f) }
        drawPath(p, dim(Color(0xFFC3CBD8)), style = Stroke(.45f))
    }

    // ------------------------------------------------------------------ the five satellites, each about 100 wide, about (0, 0)

    /** A wing from [x] outwards, [w] by [h], tipped by its perspective: nearer edge taller. */
    private fun DrawScope.wing(x: Float, w: Float, h: Float, glint: Float, a: Color, b: Color, line: Color, cols: Int, rows: Int) {
        val e = x + w; val hn = h / 2; val hf = h / 2 * .86f
        val p = Path().apply { moveTo(x, -hn); lineTo(e, -hf); lineTo(e, hf); lineTo(x, hn); close() }
        drawPath(p, Brush.linearGradient(listOf(a, b, a), Offset(minOf(x, e), -hn), Offset(maxOf(x, e), hn)))
        for (i in 1 until cols) { val t = i / cols.toFloat(); val hh = hn + (hf - hn) * t; drawLine(line, Offset(x + w * t, -hh), Offset(x + w * t, hh), .5f) }
        for (i in 1 until rows) { val t = i / rows.toFloat() * 2 - 1; drawLine(line, Offset(x, hn * t), Offset(e, hf * t), .4f) }
        val g = minOf(x, e) - 12f + (abs(w) + 24f) * glint
        if (glint > .01f && glint < .99f) drawPath(p, Brush.linearGradient(listOf(Color.Transparent, Color(0x8CFFFFFF), Color.Transparent), Offset(g - 8f, -8f), Offset(g + 8f, 8f)))
        drawPath(p, Color(0xFFC2C8D2), style = Stroke(.9f))
    }
    private val STEEL = listOf(Color(0xFFF4F6F9), Color(0xFFB6BDC9), Color(0xFF59616F))
    private val GOLD = listOf(Color(0xFFFFE6A6), Color(0xFFD49A32), Color(0xFF70480F))
    private val BLACK = listOf(Color(0xFF49515F), Color(0xFF1B2029), Color(0xFF07090D))

    /** Satellite [role] 0..4: the scanner with its laser head, the store with its drum of memory, the telescope, the relay with its dish, the guard with its ring. */
    fun DrawScope.sat(role: Int, tint: Color, roll: Float, glint: Float, lamp: Boolean, t: Float, level: Int, dark: Boolean) = rotate(roll, Offset.Zero) {
        val skin = if (dark) BLACK else null
        fun glow(c: Color, at: Offset, r: Float, a: Float = .7f) { if (level > 0) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), at, r), r, at) }
        when (role) {
            0 -> {
                // the scanner: a six-sided body in gold foil, a turning laser head under it, wings of blue cells
                drawLine(Color(0xFF9AA1AC), Offset(-19f, 0f), Offset(19f, 0f), 2f)
                for (s in listOf(-1f, 1f)) wing(16f * s, 33f * s, 20f, glint, Color(0xFF12305F), Color(0xFF3068BD), Color(0x5589B0E8), 6, 3)
                drawPath(Path().apply { moveTo(-11f, -7f); lineTo(-5f, -13f); lineTo(5f, -13f); lineTo(11f, -7f); lineTo(11f, 7f); lineTo(5f, 12f); lineTo(-5f, 12f); lineTo(-11f, 7f); close() }, Brush.linearGradient(skin ?: GOLD, Offset(-11f, -13f), Offset(10f, 12f)))
                for ((a, b) in listOf(Offset(-11f, -7f) to Offset(0f, -3f), Offset(0f, -3f) to Offset(11f, -7f), Offset(0f, -3f) to Offset(-5f, 12f), Offset(0f, -3f) to Offset(7f, 6f))) drawLine(Color(0x55FFFFFF), a, b, .5f)
                val a = sin(t * 1.7f) * 5f
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF596172), Color(0xFF1A1E27)), 11f, 21f), Offset(-6f, 11f), Size(12f, 9f), CornerRadius(3f))
                drawCircle(Color(0xFF0A0D13), 3.4f, Offset(a * .5f, 16f)); drawCircle(tint, 1.8f, Offset(a * .5f, 16f)); glow(tint, Offset(a * .5f, 16f), 8f)
                for (s in listOf(-1f, 1f)) drawLine(Color(0xFFCBD1DA), Offset(4f * s, -13f), Offset(7f * s, -22f), .8f, StrokeCap.Round)
            }
            1 -> {
                // the store: a drum of stacked platters, copper wings, a light for each platter
                for (s in listOf(-1f, 1f)) { drawLine(Color(0xFF9AA1AC), Offset(10f * s, 0f), Offset(17f * s, 0f), 2.4f); wing(17f * s, 32f * s, 15f, glint, Color(0xFF3B2110), Color(0xFF9A5A2A), Color(0x66E8B27A), 8, 2) }
                for (i in 0..4) { val y = -14f + i * 6.4f
                    drawRoundRect(Brush.horizontalGradient(if (skin != null) listOf(skin[1], skin[0], skin[2]) else listOf(STEEL[1], STEEL[0], STEEL[2]), -11f, 11f), Offset(-11f, y), Size(22f, 5.4f), CornerRadius(2.4f))
                    val on = ((t * 3).toInt() + i * 2) % 5 < 3; drawRect(if (on) tint else Color(0xFF3A4250), Offset(-7f, y + 2f), Size(9f, 1.2f)); if (on) glow(tint, Offset(5.6f, y + 2.6f), 3.4f); drawCircle(if (on) tint else Color(0xFF3A4250), .9f, Offset(5.6f, y + 2.6f)) }
                drawOval(Color(0xFFDDE2E9), Offset(-10f, -16.6f), Size(20f, 5f)); drawOval(Color(0xFF6D7583), Offset(-5f, -15.4f), Size(10f, 2.6f)); drawLine(Color(0xFFCBD1DA), Offset(0f, -15f), Offset(0f, -23f), .9f)
            }
            2 -> {
                // the telescope: a long silver tube with its door open, gold round the instruments, two upright wings
                for (s in listOf(-1f, 1f)) translate(-3f, 0f) { drawLine(Color(0xFF9AA1AC), Offset(0f, 7f * s), Offset(0f, 13f * s), 1.6f); rotate(90f, Offset.Zero) { wing(12f * s, 15f * s, 34f, glint, Color(0xFF171C3C), Color(0xFF5B4FB0), Color(0x669F95F0), 4, 6) } }
                drawRoundRect(Brush.verticalGradient(skin ?: STEEL, -8f, 8f), Offset(-22f, -8f), Size(46f, 16f), CornerRadius(1.5f))
                drawRoundRect(Brush.verticalGradient(GOLD, -9.4f, 9.4f), Offset(-32f, -9.4f), Size(13f, 18.8f), CornerRadius(2f))
                for (i in 0..5) drawLine(Color(0x44303848), Offset(-16f + i * 7f, -8f), Offset(-16f + i * 7f, 8f), .5f); drawLine(Color(0xAAFFFFFF), Offset(-20f, -5f), Offset(23f, -5f), .8f)
                drawOval(Brush.radialGradient(listOf(lerp(tint, Color.White, .3f), Color(0xFF0B1024)), Offset(24f, 0f), 7f), Offset(20.6f, -8f), Size(6.8f, 16f)); glow(tint, Offset(25f, 0f), 13f, .5f)
                rotate(-32f, Offset(24f, -8f)) { drawOval(Brush.verticalGradient(STEEL, -24f, -8f), Offset(21.4f, -23f), Size(5f, 15f)) }
            }
            3 -> {
                // the relay: a box with a wide dish towards the Earth and very long wings
                for (s in listOf(-1f, 1f)) { drawLine(Color(0xFF9AA1AC), Offset(8f * s, -3f), Offset(14f * s, -3f), 1.8f); translate(0f, -3f) { for (i in 0..1) wing((13f + i * 19f) * s, 17.6f * s, 13f, glint, Color(0xFF0E2B4F), Color(0xFF1F7A8C), Color(0x6690E0E8), 4, 2) } }
                drawRoundRect(Brush.linearGradient(skin ?: STEEL, Offset(-9f, -14f), Offset(9f, 8f)), Offset(-9f, -13f), Size(18f, 19f), CornerRadius(1.6f))
                drawRect(Color(0xFF20252E), Offset(-6f, -10f), Size(12f, 6f)); for (i in 0..3) { val h = 1.4f + 3f * abs(sin(t * 2.2f + i * 1.3f)); drawRect(tint, Offset(-5f + i * 2.8f, -4.6f - h), Size(1.8f, h)) }
                drawPath(Path().apply { moveTo(-16f, 21f); quadraticBezierTo(0f, 1f, 16f, 21f); quadraticBezierTo(0f, 15f, -16f, 21f); close() }, Brush.horizontalGradient(listOf(Color(0xFF8E97A5), Color.White, Color(0xFF737C8B)), -16f, 16f))
                drawOval(Color(0xFF5C6472), Offset(-15.6f, 18.4f), Size(31.2f, 5.2f)); drawOval(Color(0xFFDDE2E9), Offset(-13f, 19.2f), Size(26f, 3.2f)); drawLine(Color(0xFFE6E9EE), Offset(0f, 20f), Offset(0f, 28f), .9f); drawCircle(tint, 1.4f, Offset(0f, 28f)); glow(tint, Offset(0f, 28f), 7f)
            }
            else -> {
                // the guard: a ball with an eye that looks about, a ring of light round it, short wings; its lamp never goes out
                for (s in listOf(-1f, 1f)) { drawLine(Color(0xFF9AA1AC), Offset(12f * s, 0f), Offset(23f * s, 0f), 2f); wing(23f * s, 20f * s, 22f, glint, Color(0xFF222A36), Color(0xFF4A586C), Color(0x6697A8C0), 4, 4) }
                fun ring(from: Float) = drawArc(tint, from, 180f, false, Offset(-20f, -5.4f), Size(40f, 10.8f), style = Stroke(1.7f))
                ring(180f)
                drawCircle(Brush.radialGradient(0f to Color.White, .45f to (if (dark) Color(0xFF5A6473) else Color(0xFFC9D0DA)), 1f to (if (dark) Color(0xFF0B0E13) else Color(0xFF4B5361)), center = Offset(-4f, -5f), radius = 19f), 13f, Offset.Zero)
                val e = Offset(sin(t * .8f) * 4f, cos(t * .55f) * 2f)
                drawCircle(Color(0xFF0B0E14), 6f, e); drawCircle(tint, 3.4f, e); drawCircle(Color.White, 1.2f, e + Offset(-1.1f, -1.3f)); glow(tint, e, 9f, .5f)
                ring(0f); val a = t * 2f % (2 * PI.toFloat()); if (sin(a) > 0 || level == 0) drawCircle(Color.White, 1.5f, Offset(cos(a) * 20f, sin(a) * 5.4f))
                drawLine(Color(0xFFCBD1DA), Offset(0f, -13f), Offset(0f, -19f), 1.1f)
            }
        }
        // the beacon
        val b = when (role) { 0 -> Offset(-7f, -22f); 1 -> Offset(0f, -23.6f); 2 -> Offset(-30f, -10f); 3 -> Offset(-7f, -14f); else -> Offset(0f, -20.5f) }
        if (role == 4) { glow(tint, b, 15f, .95f); drawCircle(tint, 2.8f, b); drawCircle(Color.White, 1.2f, b) }
        else { if (lamp) glow(Color(0xFFFF4A3D), b, 6f); drawCircle(if (lamp) Color(0xFFFF5A4D) else Color(0xFF5A1F1B), 1.2f, b) }
    }

    // ------------------------------------------------------------------ the sky

    /** The stars of one sky, by size, with the haze of the Milky Way across it and a few far planets. */
    class Sky(val w: Float, val h: Float, level: Int, seed: Int = 11) {
        private val r = Random(seed)
        private fun band(x: Float): Float = h * (.62f - .5f * x / w)
        private fun some(n: Int) = List(n) { if (r.nextInt(3) == 0) { val x = r.nextFloat() * w; Offset(x, band(x) + (r.nextFloat() + r.nextFloat() - 1f) * h * .16f) } else Offset(r.nextFloat() * w, r.nextFloat() * h) }
        private val k = when (level) { 0 -> .35f; 1 -> 1f; else -> 1.8f }
        val far = some((420 * k).toInt()); val mid = some((130 * k).toInt()); val near = some((34 * k).toInt())
        val haze = List(if (level == 0) 5 else 11) { val x = w * (it + .5f) / (if (level == 0) 5 else 11); Offset(x, band(x) + (r.nextFloat() - .5f) * h * .06f) to (.16f + r.nextFloat() * .12f) * h }
        val twinkle = List((12 * k).toInt()) { Triple(Offset(r.nextFloat() * w, r.nextFloat() * h * .8f), r.nextFloat() * 6.28f, r.nextInt(3)) }
    }
    /** The sky that stands still: the dark, the haze, the stars and the far planets. Worth keeping as a picture. */
    fun DrawScope.sky(s: Sky, tint: Color, px: Float) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF02040A), Color(0xFF060C1C), Color(0xFF010206)), Offset.Zero, Offset(s.w, s.h)))
        s.haze.forEachIndexed { i, (c, r) -> val col = when (i % 3) { 0 -> lerp(tint, Color(0xFF24408C), .6f); 1 -> Color(0xFF4A3A78); else -> Color(0xFF6E5F72) }
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = .17f), col.copy(alpha = .06f), Color.Transparent), c, r), r, c) }
        drawPoints(s.far, PointMode.Points, Color(0x77C9D6F5), 1f * px, StrokeCap.Round)
        drawPoints(s.mid, PointMode.Points, Color(0xBBDDE6FF), 1.7f * px, StrokeCap.Round)
        s.near.forEachIndexed { i, p -> val c = when (i % 5) { 0 -> Color(0xFFFFD9B0); 1 -> Color(0xFFB9CEFF); else -> Color.White }; drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .5f), Color.Transparent), p, 5 * px), 5 * px, p); drawCircle(c, 1.25f * px, p) }
        val m = minOf(s.w, s.h)
        ball(Offset(s.w * .16f, s.h * .13f), m * .035f, Color(0xFFE8A06A), Color(0xFF7A3014), px)
        saturn(Offset(s.w * .84f, s.h * .10f), m * .032f)
        moon(Offset(s.w * .3f, s.h * .33f), m * .045f)
    }
    private fun DrawScope.ball(c: Offset, r: Float, lit: Color, dark: Color, px: Float) {
        drawCircle(Brush.radialGradient(listOf(lit.copy(alpha = .22f), Color.Transparent), c, r * 1.7f), r * 1.7f, c)
        drawCircle(Brush.radialGradient(0f to lit, .5f to lerp(lit, dark, .5f), .85f to Color(dark.red * .3f, dark.green * .3f, dark.blue * .3f), 1f to Color(0xFF050507), center = c + Offset(-r * .5f, -r * .55f), radius = r * 1.75f), r, c)
        drawArc(dark.copy(alpha = .35f), 200f, 100f, false, c - Offset(r * .8f, r * .1f), Size(r * 1.5f, r * .7f), style = Stroke(r * .14f + .2f * px))
    }
    private fun DrawScope.moon(c: Offset, r: Float) {
        drawCircle(Brush.radialGradient(listOf(Color(0x33DDE6FF), Color.Transparent), c, r * 2f), r * 2f, c)
        drawCircle(Brush.radialGradient(0f to Color(0xFFF1EEE6), .55f to Color(0xFF9C9A94), .9f to Color(0xFF1E1E20), 1f to Color(0xFF08090B), center = c + Offset(-r * .5f, -r * .5f), radius = r * 1.8f), r, c)
        for ((x, y, s) in listOf(Triple(-.35f, -.3f, .24f), Triple(-.05f, -.5f, .16f), Triple(-.5f, .15f, .15f), Triple(.05f, .05f, .27f), Triple(-.2f, .5f, .13f))) drawCircle(Color(0x33404046), r * s, c + Offset(r * x, r * y))
    }
    private fun DrawScope.saturn(c: Offset, r: Float) = rotate(-18f, c) {
        fun ring(from: Float) { drawArc(Color(0xAAD9C39A), from, 180f, false, c - Offset(r * 2.1f, r * .5f), Size(r * 4.2f, r), style = Stroke(r * .26f)); drawArc(Color(0x66FFF0D0), from, 180f, false, c - Offset(r * 1.65f, r * .38f), Size(r * 3.3f, r * .76f), style = Stroke(r * .1f)) }
        ring(180f)
        drawCircle(Brush.radialGradient(0f to Color(0xFFF6E2B4), .6f to Color(0xFFB08A50), 1f to Color(0xFF1C140A), center = c + Offset(-r * .45f, -r * .5f), radius = r * 1.8f), r, c)
        for (i in -1..1) drawLine(Color(0x44704E24), c + Offset(-r * .8f, r * .32f * i), c + Offset(r * .8f, r * .32f * i), r * .1f)
        ring(0f)
    }
    /** What lives in the sky: the stars that flicker, now and then a falling one. */
    fun DrawScope.alive(s: Sky, t: Float, px: Float) {
        for ((p, ph, k) in s.twinkle) { val a = (.5f + .5f * sin(t * (1.1f + k * .5f) + ph)); val l = (2.5f + 5 * a) * px; val c = Color(.86f, .92f, 1f, .75f * a); drawLine(c, p - Offset(l, 0f), p + Offset(l, 0f), .6f * px); drawLine(c, p - Offset(0f, l), p + Offset(0f, l), .6f * px); drawCircle(c, 1f * px, p) }
        val n = (t / 13f).toInt(); val f = (t - n * 13f) / .9f
        if (f < 1f) { val r = Random(n * 77 + 5); val a = Offset(s.w * (.1f + .6f * r.nextFloat()), s.h * (.05f + .3f * r.nextFloat())); val d = Offset(s.w * .3f, s.h * (.05f + .08f * r.nextFloat())); val e = a + d * f
            drawLine(Brush.linearGradient(listOf(Color.Transparent, Color(1f, 1f, 1f, (1 - f))), e - d * .25f, e), e - d * .25f, e, 1.6f * px, StrokeCap.Round) }
    }

    /** The air round the Earth, behind and over the globe whose picture was laid at [c]. */
    fun DrawScope.airBehind(c: Offset, r: Float) { val o = r * 1.13f; val m = c + Offset(-r * .022f, -r * .026f)
        drawCircle(Brush.radialGradient(0f to Color(0xFF7FBEFF), .86f to Color(0xD07FBEFF), .895f to Color(0x805BA8FF), .935f to Color(0x303A7BE8), 1f to Color.Transparent, center = m, radius = o), o, m) }

    /**
     * The globe: [px] holds its picture, [d] pixels on a side, made by [turn] from the day picture and the one of lights (red) and clouds (green), each [tw] x [th].
     * Everything that does not change as it turns is worked out once.
     */
    class Globe(val d: Int, private val day: IntArray, private val aux: IntArray, private val tw: Int, private val th: Int) {
        val px = IntArray(d * d)
        private val at = IntArray(d * d) { -1 }; private val lon = IntArray(d * d); private val sun = ByteArray(d * d); private val rim = ByteArray(d * d); private val edge = ByteArray(d * d); private val spec = ByteArray(d * d)
        init {
            val r = d / 2f; val tilt = .41f; val ct = cos(tilt); val st = sin(tilt); val lean = .35f; val cl = cos(lean); val sl = sin(lean)
            for (y in 0 until d) for (x in 0 until d) {
                val nx = (x + .5f - r) / r; val ny = (y + .5f - r) / r; val q = nx * nx + ny * ny
                val dist = sqrt(q); if (dist >= 1f) continue
                val nz = sqrt(1f - q); val i = y * d + x
                // the picture's axes to the globe's: leaned to the side, the north tipped to the eye
                val ax = nx * ct + ny * st; val ay = -nx * st + ny * ct
                val by = ay * cl + nz * sl; val bz = -ay * sl + nz * cl
                val lat = asin((-by).coerceIn(-1f, 1f)); val lo = atan2(ax, bz)
                at[i] = ((.5f - lat / PI.toFloat()) * th).toInt().coerceIn(0, th - 1) * tw
                lon[i] = ((lo / (2 * PI.toFloat()) + .5f) * tw * 16).toInt()
                val s = nx * SX + ny * SY + nz * SZ
                sun[i] = ((s * 2.1f + .16f).coerceIn(0f, 1f) * 127).toInt().toByte()
                rim[i] = (((1f - nz).let { it * it * it }).coerceIn(0f, 1f) * 127).toInt().toByte()
                edge[i] = (((1f - dist) * r).coerceIn(0f, 1f) * 127).toInt().toByte()
                // the sun's reflection on the sea
                val hz = SZ + 1f; val hl = sqrt(SX * SX + SY * SY + hz * hz); val n = ((nx * SX + ny * SY + nz * hz) / hl).coerceAtLeast(0f)
                var p = n * n; p *= p; p *= p; p *= p; spec[i] = (p * 127).toInt().toByte()
            }
        }
        /** Turned by [rot] (0..1, a whole turn), its clouds by [cloud]. */
        fun turn(rot: Float, cloud: Float) {
            val full = tw * 16; val a = ((rot % 1f + 1f) % 1f * full).toInt(); val b = ((cloud % 1f + 1f) % 1f * full).toInt()
            for (i in px.indices) {
                val row = at[i]; if (row < 0) continue
                val u = (lon[i] + a) % full; val x0 = u shr 4; val f = u and 15; val x1 = if (x0 + 1 == tw) 0 else x0 + 1
                val p = day[row + x0]; val q = day[row + x1]
                var r = ((p shr 16 and 255) * (16 - f) + (q shr 16 and 255) * f) shr 4
                var g = ((p shr 8 and 255) * (16 - f) + (q shr 8 and 255) * f) shr 4
                var bl = ((p and 255) * (16 - f) + (q and 255) * f) shr 4
                val sea = ((bl - r - 6) * 6).coerceIn(0, 256)
                val v = (lon[i] + b) % full; val y0 = v shr 4; val fy = v and 15; val y1 = if (y0 + 1 == tw) 0 else y0 + 1
                val c = ((aux[row + y0] shr 8 and 255) * (16 - fy) + (aux[row + y1] shr 8 and 255) * fy) shr 4
                val lights = aux[row + x0] shr 16 and 255
                val s = sun[i].toInt(); val ri = rim[i].toInt()
                // a little brighter than the picture, the clouds over it, the sun's glitter on the sea
                r = r * 5 shr 2; g = g * 5 shr 2; bl = bl * 5 shr 2
                if (sea > 0) { val k = spec[i] * sea shr 8; r += k; g += k; bl += k }
                r += (246 - r) * c shr 8; g += (249 - g) * c shr 8; bl += (255 - bl) * c shr 8
                r = r * s shr 7; g = g * s shr 7; bl = bl * s shr 7
                // the night side: cities, dimmed under cloud
                val n = (127 - s) * (if (lights > 46) lights - 46 else 0) * (255 - c) shr 14
                r += n * 5 shr 2; g += n; bl += n shr 1
                // the air, blue towards the rim where the sun reaches it
                val k = ri * (30 + s) shr 7; r += (120 - r) * k shr 8; g += (180 - g) * k shr 7; bl += (255 - bl) * k shr 7
                val e = edge[i].toInt()
                px[i] = (e * 255 / 127 shl 24) or ((if (r > 255) 255 else if (r < 0) 0 else r) shl 16) or ((if (g > 255) 255 else if (g < 0) 0 else g) shl 8) or (if (bl > 255) 255 else if (bl < 0) 0 else bl)
            }
        }
    }

    /** Where the station is on its way round the Earth at [t] seconds, how near (0 far .. 1 near), about a globe at [c] of radius [r]. */
    fun orbit(t: Float, c: Offset, r: Float, period: Float = 74f, wide: Float = 1.42f, tilt: Float = -.42f, ph: Float = 0f): Pair<Offset, Float> {
        val a = t / period * 2 * PI.toFloat() + ph; val x = cos(a) * r * wide; val y = sin(a) * r * .36f
        return Offset(c.x + x * cos(tilt) - y * sin(tilt), c.y + x * sin(tilt) + y * cos(tilt)) to (sin(a) + 1) / 2
    }
}
