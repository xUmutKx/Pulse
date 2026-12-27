package com.umutk.pulse.extras.maps

import com.umutk.pulse.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A theatre of 1885 at the end of a passage: red seats, two galleries bent like a horseshoe with a lamp on every other panel, a painted ceiling, and on the stage
 * the old play of the ring, Kavuklu and Pişekâr, whose turban goes from master to pupil on some evenings.
 */
internal object StreetStage {
    private val NAMES = Regex("tiyatro|theatre|theater|théâtre|teatro|1885|ortaoyun|opera|sahne|playhouse")
    private val NOT = Regex("cafe|kafe|bar\\b|otel|hotel|eczane|market|restoran|dershane")
    fun fits(d: SDoor, floor: Int): Boolean { val n = d.name.lowercase(java.util.Locale.ROOT); return floor == 0 && d.kind != "home" && (d.trade == "stage" || NAMES.containsMatchIn(n) && !NOT.containsMatchIn(n)) }
    fun old(d: SDoor) = "1885" in d.name || "ses tiy" in d.name.lowercase(java.util.Locale.ROOT) || "ortaoyun" in d.name.lowercase(java.util.Locale.ROOT)
    fun room(d: SDoor, night: Float, luck: Int): SRoom { var r = Stage(d, night, luck, 1f).make(); if (r.mesh.corners > StreetRooms.budget) r = Stage(d, night, luck, .6f).make(); return r }

    /** What is said on the stage, a line at a time. */
    private val PLAY: List<Pair<String, String>> = listOf(
        "Pişekâr: Welcome, my lords! The ring is drawn, the play begins." to "Pişekâr: Buyurun efendim! Meydan kuruldu, oyun başlıyor.",
        "Kavuklu: I came in by the wrong door. Is this the bath house?" to "Kavuklu: Ben yanlış kapıdan girdim. Burası hamam mı?",
        "Pişekâr: It is a theatre, my dear sir." to "Pişekâr: Burası tiyatro, iki gözüm.",
        "Kavuklu: Good. I was going to sweat anyway." to "Kavuklu: İyi. Nasılsa terleyecektim.",
        "Pişekâr: Have you found work?" to "Pişekâr: İş buldun mu, iş?",
        "Kavuklu: I found it. It did not find me." to "Kavuklu: Ben onu buldum da, o beni bulamadı.",
        "Pişekâr: What can you do?" to "Pişekâr: Elinden ne gelir?",
        "Kavuklu: My sleeve. After that, my arm." to "Kavuklu: Önce yenim gelir, sonra kolum.",
        "Pişekâr: I shall let you a house. It has a view of the sea." to "Pişekâr: Sana bir ev kiralayayım. Denizi görür.",
        "Kavuklu: And does the sea see me?" to "Kavuklu: Peki deniz beni görür mü?",
        "Pişekâr: Every master hands on this turban one day." to "Pişekâr: Her usta bu kavuğu bir gün devreder.",
        "Kavuklu: It is heavy. A hundred years of laughter are in it." to "Kavuklu: Ağırdır. İçinde yüz yıllık kahkaha var.",
        "Kavuklu: Take it, child. Mind the draught." to "Kavuklu: Al evladım. Cereyanda bırakma.",
        "Pişekâr: If we have slipped, may it be forgiven!" to "Pişekâr: Her ne kadar sürçülisan ettikse affola!")
    /** The line now being said, and none in between. */
    fun line(time: Float): String { val a = time / 5.2f; val i = a.toInt() % (PLAY.size + 3); return if (i >= PLAY.size || a % 1f > .9f) "" else PLAY[i].let { tr(it.first, it.second) } }

    private const val RED = 0xA3141C; private const val DARK = 0x6E0E14; private const val CREAM = 0xEAD9B2; private const val GOLD = 0xC9983F; private const val BROWN = 0x4A2C18; private const val WOOD = 0x6B3F22; private const val P = 3.1415927f

    private class Stage(val door: SDoor, val night: Float, val luck: Int, val fine: Float) {
        val w = 18f; val d = 30f; val cx = 9f; val high = 9.6f; val hall0 = 4.6f; val ys = 20.4f; val sz = .95f
        val sh = SShell(w, d, high, Triple(0xD8C294, K.PLASTER, 255), 0x7A1218 to K.CLOTH, 0, 1, BROWN); val m = sh.m; val k = SKit(m, sh.q, cx, 0f, 1f, 0f, 0f, fine); val air = SAir()
        val who = ArrayList<SActor>(); val seats = ArrayList<SSpot>(); val signs = ArrayList<SSign>()
        fun r(n: Int, of: Int) = StreetShapes.mix(luck, n) % of
        fun down(x0: Float, y0: Float, x1: Float, y1: Float, z: (Float) -> Float, c: Int, kd: Float) { m.quad(x0, y1, z(x0), x1, y1, z(x1), x1, y0, z(x1), x0, y0, z(x0), c, kd) }

        /** The line of a gallery's front from the stage on the right round the back to the stage on the left: places and how far out the wall is behind. */
        inner class Bow(val ins: Float, val rear: Float, val deep: Float) { val pts = ArrayList<FloatArray>()
            init { val cy = rear + deep; val hw = cx - ins; val corner = atan2(cy, cx); val sy = ys - .5f; val n = if (fine < 1f) 7 else 9
                for (i in 0 until n) { val y = sy + (cy - sy) * i / n; pts += floatArrayOf(w - ins, y, w, y) }
                val turn = ArrayList<Float>(); val g = if (fine < 1f) 12 else 18; for (i in 0..g) turn += P * i / g; turn += corner; turn += P - corner; turn.sort()
                for (a in turn) { val c = cos(a); val s = sin(a); val t = min(if (abs(c) < 1e-4f) 1e6f else cx / abs(c), if (s < 1e-4f) 1e6f else cy / s); pts += floatArrayOf(cx + hw * c, cy - deep * s, (cx + c * t).coerceIn(0f, w), (cy - s * t).coerceAtLeast(0f)) }
                for (i in 1..n) { val y = cy + (sy - cy) * i / n; pts += floatArrayOf(ins, y, 0f, y) } }
            /** Even steps along it: place, direction. */
            fun walk(step: Float, f: (Float, Float, Float, Float, Int) -> Unit) { var a = step / 2; var j = 0; for (i in 0 until pts.size - 1) { val p = pts[i]; val q = pts[i + 1]; val dx = q[0] - p[0]; val dy = q[1] - p[1]; val l = hypot(dx, dy); if (l < 1e-3f) continue; while (a < l) { f(p[0] + dx / l * a, p[1] + dy / l * a, dx / l, dy / l, j++); a += step }; a -= l } } }

        fun gallery(b: Bow, z: Float, lamps: Boolean) { val t = z + .92f
            for (i in 0 until b.pts.size - 1) { val p = b.pts[i]; val q = b.pts[i + 1]; if (hypot(q[0] - p[0], q[1] - p[1]) < 1e-3f) continue
                m.wall(p[0], p[1], q[0], q[1], z - .34f, t, CREAM, K.PLASTER); 
                m.quad(p[0], p[1], z - .34f, p[2], p[3], z - .34f, q[2], q[3], z - .34f, q[0], q[1], z - .34f, 0xCDBB92, K.PLASTER)
                m.quad(p[0], p[1], z, q[0], q[1], z, q[2], q[3], z, p[2], p[3], z, DARK, K.CLOTH)
                fun off(v: FloatArray, o: Float): FloatArray { val l = hypot(q[0] - p[0], q[1] - p[1]); return floatArrayOf(v[0] + (q[1] - p[1]) / l * o, v[1] - (q[0] - p[0]) / l * o) }
                run { val u = off(p, -.07f); val v = off(q, -.07f); m.wall(v[0], v[1], u[0], u[1], z, t, 0xB99A6A, K.PLASTER) }
                fun band(z0: Float, z1: Float, o: Float, c: Int, kd: Float) { val u = off(p, o); val v = off(q, o); m.wall(u[0], u[1], v[0], v[1], z0, z1, c, kd); m.quad(p[0], p[1], z0, u[0], u[1], z0, v[0], v[1], z0, q[0], q[1], z0, c, kd); m.quad(u[0], u[1], z1, p[0], p[1], z1, q[0], q[1], z1, v[0], v[1], z1, c, kd) }
                band(z - .36f, z - .24f, .10f, BROWN, K.WOOD); band(z - .24f, z - .14f, .07f, GOLD, K.GILT); band(z + .70f, z + .78f, .05f, GOLD, K.GILT); band(t - .1f, t + .03f, .09f, RED, K.CLOTH)
                val u = off(p, -.16f); val v = off(q, -.16f); m.quad(u[0], u[1], t + .03f, v[0], v[1], t + .03f, q[0], q[1], t + .03f, p[0], p[1], t + .03f, RED, K.CLOTH) }
            b.walk(1.18f) { x, y, ux, uy, j -> val q = SKit(m, null, x + uy * .012f, y - ux * .012f, ux, uy, 0f, fine); val hw = .48f; fun line(a0: Float, a1: Float, z0: Float, z1: Float, c: Int, o: Float) { q.face(a0, a1, -o, z0, z1, c, if (c == GOLD) K.GILT else K.WOOD) }
                line(-hw, hw, z - .04f, z - .015f, BROWN, .014f); line(-hw, hw, z + .60f, z + .625f, BROWN, .014f); line(-hw, -hw + .025f, z - .04f, z + .625f, BROWN, .014f); line(hw - .025f, hw, z - .04f, z + .625f, BROWN, .014f)
                line(-hw + .06f, hw - .06f, z + .02f, z + .03f, GOLD, .02f); line(-hw + .06f, hw - .06f, z + .555f, z + .565f, GOLD, .02f); line(-hw + .06f, -hw + .07f, z + .02f, z + .565f, GOLD, .02f); line(hw - .07f, hw - .06f, z + .02f, z + .565f, GOLD, .02f)
                if (lamps && j % 2 == 0) { q.bar(0f, 0f, z + .2f, 0f, -.12f, z + .25f, .014f, GOLD, K.GILT, 5); for (e in floatArrayOf(-.09f, .09f)) { q.bar(0f, -.12f, z + .25f, e, -.14f, z + .33f, .011f, GOLD, K.GILT, 4); q.rod(e, -.14f, z + .33f, .03f, z + .36f, .035f, GOLD, K.GILT, 7); q.rod(e, -.14f, z + .36f, .026f, z + .47f, .012f, 0xFFE2A6, K.GLOW, 7) }
                    if (fine >= 1f) air.shaft(x + uy * .1f, y - ux * .1f, z + .1f, x + uy * .1f, y - ux * .1f, z + .75f, .3f, .34f, 0xFFC070, 14) } } }

        /** A red folding seat; it looks the way of [q]'s depth. */
        fun seat(q: SKit) { q.item(0f, 0f, .46f, .42f, .36f, .47f, RED, K.CLOTH); q.box(0f, -.23f, .46f, .07f, .38f, .80f, RED, K.CLOTH); m.quad(q.x(-.23f, -.265f), q.y(-.23f, -.265f), q.z + .80f, q.x(.23f, -.265f), q.y(.23f, -.265f), q.z + .80f, q.x(.15f, -.25f), q.y(.15f, -.25f), q.z + .87f, q.x(-.15f, -.25f), q.y(-.15f, -.25f), q.z + .87f, StreetWorld.shade(RED, .92f), K.CLOTH); m.quad(q.x(.23f, -.195f), q.y(.23f, -.195f), q.z + .80f, q.x(-.23f, -.195f), q.y(-.23f, -.195f), q.z + .80f, q.x(-.15f, -.21f), q.y(-.15f, -.21f), q.z + .87f, q.x(.15f, -.21f), q.y(.15f, -.21f), q.z + .87f, RED, K.CLOTH) }
        fun arm(q: SKit, a: Float) { q.box(a, -.02f, .045f, .4f, 0f, .60f, BROWN, K.WOOD) }

        fun stalls() { val y0 = 7.2f; val rows = 13; val step = .92f
            for (i in 0 until rows) { val y = y0 + i * step; for ((a0, n) in listOf(-2.75f to 10, -6.35f to 5, 3.65f to 5)) { val q = k.at(a0, y); for (j in 0 until n) { val s = q.at(.275f + j * .55f, 0f); seat(s); arm(q, j * .55f)
                val h = r(i * 31 + j * 7 + (a0 * 3).toInt() + 40, 100); val p = SSpot(s.ox, s.oy, 0f, 1); if (j % 2 == 0) seats += p; if (h < 14 && who.size < 24 && (i > 1 || a0 != -2.75f)) who += SActor(r(i * 5 + j, 7), StreetRooms.TOPS[r(i * 9 + j, StreetRooms.TOPS.size)], StreetRooms.LOWS[r(i * 11 + j, StreetRooms.LOWS.size)], listOf(p)) }; arm(q, n * .55f); q.stop(n * .275f, -.05f, n * .55f, .42f) } }
            // the carpet of the aisles, small lights along it
            for (a in floatArrayOf(-3.18f, 3.2f)) { m.quad(cx + a - .42f, hall0, .012f, cx + a + .42f, hall0, .012f, cx + a + .42f, ys, .012f, cx + a - .42f, ys, .012f, 0xB81C24, K.CLOTH) } }

        fun boxes() { // the low boxes along the walls, behind a rail with a red top
            for (sd in floatArrayOf(-1f, 1f)) { val q = if (sd < 0) SKit(m, sh.q, 2.15f, 6.4f, 0f, 1f, 0f, fine) else SKit(m, sh.q, w - 2.15f, ys - .9f, 0f, -1f, 0f, fine); val l = ys - 7.3f
                q.box(l / 2, .05f, l, .1f, 0f, .86f, CREAM, K.PLASTER); q.box(l / 2, .04f, l, .2f, .86f, .96f, RED, K.CLOTH); q.box(l / 2, .03f, l, .14f, 0f, .12f, BROWN, K.WOOD); q.stop(l / 2, .05f, l, .2f)
                var a = .75f; var j = 0; while (a < l - .3f) { for (g in 0..1) { q.face(a - .52f, a + .52f, -.012f - g * .008f, .2f + g * .05f, .22f + g * .05f, if (g == 0) BROWN else GOLD, K.WOOD); q.face(a - .52f, a + .52f, -.012f - g * .008f, .74f - g * .05f, .76f - g * .05f, if (g == 0) BROWN else GOLD, K.WOOD) }; for (e in floatArrayOf(-.52f, .5f)) q.face(a + e, a + e + .02f, -.012f, .2f, .76f, BROWN, K.WOOD)
                    val s = q.at(a, .95f, 2); s.item(0f, 0f, .5f, .48f, .3f, .48f, RED, K.CLOTH); s.box(0f, -.26f, .54f, .08f, .3f, 1.0f, RED, K.CLOTH); for (e in floatArrayOf(-.27f, .27f)) s.box(e, 0f, .06f, .5f, 0f, .68f, DARK, K.CLOTH); if (j % 3 == 2) q.box(a + .62f, 1.05f, .07f, 2f, 0f, 1.5f, CREAM, K.PLASTER); a += 1.24f; j++ }
                // striped cloth on the wall behind, thin columns that carry the gallery
                val o = if (sd < 0) SKit(m, null, .02f, 6.4f, 0f, 1f) else SKit(m, null, w - .02f, ys - .9f, 0f, -1f); var b = .1f; while (b < l) { o.face(b, b + .06f, -.004f, .9f, 2.6f, 0xC4A768, K.CLOTH); b += .3f }; o.face(0f, l, -.006f, 0f, .9f, WOOD, K.WOOD)
                for (i in 0..4) { val y = 6.6f + i * 3.2f; k.rod(sd * (cx - 2.02f), y, .9f, .06f, 2.75f, .06f, GOLD, K.GILT, 9, false); k.rod(sd * (cx - 2.02f), y, 2.6f, .07f, 2.78f, .15f, GOLD, K.GILT, 9, false) } } }

        fun ceiling() { fun h(x: Float): Float { val t = (x - cx) / cx; return high - 1.25f * t * t }; val y0 = 0f; val y1 = ys; val nx = 4; val ny = 6; val cell = w / nx; val len = (y1 - y0) / ny
            for (i in 0 until nx) for (j in 0 until ny) { val a0 = i * cell; val b0 = y0 + j * len; val side = i == 0 || i == nx - 1; val steps = 3
                fun lay(g: Float, dz: Float, c: Int, kd: Float) { val xa = a0 + g; val xb = a0 + cell - g; for (s in 0 until steps) { val p = xa + (xb - xa) * s / steps; val q = xa + (xb - xa) * (s + 1) / steps; down(p, b0 + g, q, b0 + len - g, { x -> h(x) - dz }, c, kd) } }
                lay(0f, 0f, 0xE9DCBE, K.PLASTER); lay(.16f, .012f, BROWN, K.WOOD); lay(.26f, .02f, GOLD, K.GILT); lay(.31f, .028f, 0xF1E6CC, K.PLASTER); lay(.62f, .036f, BROWN, K.WOOD); lay(.66f, .044f, 0xF4EAD2, K.PLASTER)
                // small teeth along the frame
                if (fine >= 1f) { var g = .3f; while (g < cell - .3f) { for (e in floatArrayOf(b0 + .47f, b0 + len - .47f)) down(a0 + g, e - .05f, a0 + g + .09f, e + .05f, { x -> h(x) - .034f }, 0x7A4E28, K.PLASTER); g += .2f }; g = .3f; while (g < len - .3f) { for (e in floatArrayOf(a0 + .47f, a0 + cell - .47f)) down(e - .05f, b0 + g, e + .05f, b0 + g + .09f, { x -> h(x) - .034f }, 0x7A4E28, K.PLASTER); g += .2f } }
                // a rosette of leaves, sprigs in the corners
                val mx = a0 + cell / 2; val my = b0 + len / 2; val rr = if (side) .55f else .8f; fun leaf(x: Float, y: Float, an: Float, l: Float, wd: Float, c: Int, dz: Float) { val ux = cos(an); val uy = sin(an); fun v(a: Float, b: Float): FloatArray { val px = x + ux * a - uy * b; return floatArrayOf(px, y + uy * a + ux * b, h(px) - dz) }; val p = arrayOf(v(0f, 0f), v(l * .55f, -wd), v(l, 0f), v(l * .55f, wd)); m.quad(p[3][0], p[3][1], p[3][2], p[2][0], p[2][1], p[2][2], p[1][0], p[1][1], p[1][2], p[0][0], p[0][1], p[0][2], c, K.GILT) }
                for (q in 0 until 8) { leaf(mx, my, q * P / 4, rr, rr * .2f, 0x6A4420, .05f); leaf(mx, my, q * P / 4 + P / 8, rr * .72f, rr * .16f, GOLD, .056f) }; for (q in 0 until 6) leaf(mx, my, q * P / 3, rr * .34f, rr * .14f, 0x54341A, .064f); k.ball(mx - cx, my, h(mx) - .07f, .07f, GOLD, K.GILT, .05f, 8, 4)
                for (ex in intArrayOf(-1, 1)) for (ey in intArrayOf(-1, 1)) { val px = mx + ex * (cell / 2 - .78f); val py = my + ey * (len / 2 - .78f); val an = atan2(-ey.toFloat(), -ex.toFloat()); for (q in -1..1) leaf(px, py, an + q * .75f, .34f, .07f, 0x6A4420, .05f) } }
            // knobs where the ribs meet
            for (j in 0..ny) for (i in 1 until nx) { val x = i * cell; k.rod(x - cx, y0 + j * len, h(x) - .3f, .02f, h(x) - .02f, .16f, GOLD, K.GILT, 9, false); k.ball(x - cx, y0 + j * len, h(x) - .33f, .05f, GOLD, K.GILT, .06f, 7, 4) }
            for (x in 0..1) m.wall(if (x == 0) 0f else w, if (x == 0) 0f else ys, if (x == 0) 0f else w, if (x == 0) ys else 0f, 8f, high, 0xD8C294, K.PLASTER) }

        fun curtain(q: SKit, a0: Float, a1: Float, z0: Float, z1: Float, c: Int, deep: Float = .16f) { val n = max(4, ((a1 - a0) / .17f).toInt()); for (i in 0 until n) { fun e(j: Int): Float { return if (j % 2 == 0) 0f else -deep }; val b0 = a0 + (a1 - a0) * i / n; val b1 = a0 + (a1 - a0) * (i + 1) / n; m.wall(q.x(b0, e(i)), q.y(b0, e(i)), q.x(b1, e(i + 1)), q.y(b1, e(i + 1)), q.z + z0, q.z + z1, if (i % 2 == 0) c else StreetWorld.shade(c, .84f), K.CLOTH) } }

        fun stage() { val hw = 5.9f; val top = 6.5f; val q = k.at(0f, ys)
            // the frame: pillars and a beam in cream and gold
            for (sd in floatArrayOf(-1f, 1f)) { val a = sd * (hw + (cx - hw) / 2); q.face(min(sd * hw, sd * cx), max(sd * hw, sd * cx), 0f, 0f, high, CREAM, K.PLASTER); q.box(sd * (hw + .28f), -.1f, .56f, .3f, sz, top, CREAM, K.PLASTER); q.box(sd * (hw + .28f), -.27f, .3f, .05f, sz + .5f, top - .4f, GOLD, K.GILT); q.box(sd * (hw + .28f), -.13f, .7f, .4f, 0f, sz + .3f, WOOD, K.WOOD); q.box(sd * (hw + .28f), -.13f, .7f, .4f, top - .3f, top, GOLD, K.GILT)
                for ((z0, z1) in listOf(1.2f to 2.5f, 3.3f to 5.6f, 6.4f to 8.1f)) { q.face(a - .85f + sd * .25f, a + .85f + sd * .25f, -.01f, z0, z1, BROWN, K.WOOD); q.face(a - .8f + sd * .25f, a + .8f + sd * .25f, -.015f, z0 + .05f, z1 - .05f, 0xF1E6CC, K.PLASTER) }
                q.stop(a, .1f, cx - hw, .4f, true) }
            q.face(-hw, hw, 0f, top, high, CREAM, K.PLASTER); q.box(0f, -.1f, hw * 2 + 1.1f, .3f, top, top + .55f, CREAM, K.PLASTER); q.box(0f, -.27f, hw * 2 + 1.1f, .06f, top + .14f, top + .2f, GOLD, K.GILT); q.box(0f, -.27f, hw * 2 + 1.1f, .06f, top + .42f, top + .5f, GOLD, K.GILT)
            for (i in -8..8) q.ball(i * .7f, -.28f, top + .31f, .055f, GOLD, K.GILT, .055f, 7, 4)
            q.disc(0f, -.32f, top + .75f, .62f, BROWN, K.WOOD, 24); q.disc(0f, -.33f, top + .75f, .56f, GOLD, K.GILT, 24); q.disc(0f, -.34f, top + .75f, .48f, 0x7A1218, K.PLASTER, 24); if (StreetStage.old(door)) board("1885", 0x7A1218, 0xF0CE86, q.at(0f, -.345f), .44f, top + .75f)
            // the boards of the stage, its apron and the row of small lights
            k.box(0f, ys + 4.6f, w, 9.6f, 0f, sz, 0x2A1A12, K.WOOD); k.top(-hw, hw, ys - .2f, d - .1f, sz + .003f, 0x8A5C34, K.BOARDS); sh.q.box(cx, ys + 4.7f, w, 9.8f)
            q.face(-hw, hw, -.205f, .05f, sz, WOOD, K.WOOD); q.box(0f, -.22f, hw * 2, .1f, sz - .1f, sz + .02f, GOLD, K.GILT); for (i in 0 until 19) { val a = -hw + .35f + i * (hw * 2 - .7f) / 18; q.ball(a, -.1f, sz + .05f, .05f, 0xFFE0A0, K.GLOW, .06f, 6, 4); q.box(a, -.17f, .16f, .03f, sz, sz + .13f, GOLD, K.GILT) }
            // curtains drawn to the sides, the pelmet with its fringe
            val c = k.at(0f, ys + .55f, 0, sz); curtain(c, -hw, -hw + 1.55f, 0f, top - sz, RED); curtain(c, hw - 1.55f, hw, 0f, top - sz, RED); for (sd in floatArrayOf(-1f, 1f)) { c.box(sd * (hw - .78f), -.09f, 1.66f, .24f, 1.5f, 1.62f, GOLD, K.GILT); c.rod(sd * (hw - 1.55f), -.12f, 1.05f, .07f, 1.5f, .03f, GOLD, K.GILT, 8) }
            val pm = k.at(0f, ys + .35f); val n = 6; for (i in 0 until n) { val a0 = -hw + hw * 2 * i / n; val a1 = -hw + hw * 2 * (i + 1) / n; val s = 9; for (j in 0 until s) { val t0 = j / s.toFloat(); val t1 = (j + 1f) / s; val z0 = top - .75f - .55f * sin(t0 * P); val z1 = top - .75f - .55f * sin(t1 * P); val xa = a0 + (a1 - a0) * t0; val xb = a0 + (a1 - a0) * t1; val e0 = if (j % 2 == 0) 0f else -.07f; val e1 = if (j % 2 == 0) -.07f else 0f; m.quad(pm.x(xa, e0), pm.y(xa, e0), z0, pm.x(xb, e1), pm.y(xb, e1), z1, pm.x(xb, 0f), pm.y(xb, 0f), top, pm.x(xa, 0f), pm.y(xa, 0f), top, if (j % 2 == 0) RED else StreetWorld.shade(RED, .85f), K.CLOTH); m.quad(pm.x(xa, e0 - .01f), pm.y(xa, e0 - .01f), z0 - .12f, pm.x(xb, e1 - .01f), pm.y(xb, e1 - .01f), z1 - .12f, pm.x(xb, e1 - .01f), pm.y(xb, e1 - .01f), z1, pm.x(xa, e0 - .01f), pm.y(xa, e0 - .01f), z0, GOLD, K.GILT) } }
            // behind: a painted street of wooden houses under an evening sky
            val b = k.at(0f, d - .25f, 0, sz); val sky = intArrayOf(0xE8A868, 0xE0A878, 0xC89A88, 0x9A8A98, 0x6A7298, 0x485A84); for (i in 0 until 30) { val t = i / 30f * (sky.size - 1); val a0 = t.toInt(); val f = t - a0; fun ch(sh: Int): Int { return ((sky[a0] shr sh and 255) * (1 - f) + (sky[a0 + 1] shr sh and 255) * f).toInt() }; b.face(-cx + .1f, cx - .1f, 0f, i * .25f, (i + 1) * .25f + .01f, (ch(16) shl 16) or (ch(8) shl 8) or ch(0), K.PLASTER) }; b.disc(2.6f, -.01f, 2.6f, .55f, 0xFFE2A8, K.GLOW, 20)
            var a = -7.4f; var i = 0; while (a < 7f) { val bw = 1.5f + r(i, 7) / 10f; val bh = 2.0f + r(i + 9, 12) / 10f; val col = intArrayOf(0x9C4A3A, 0x7A6A4A, 0x4E6A78, 0xA87A4A, 0x6A4A5A)[(i + r(3, 5)) % 5]; val e = -.05f - i % 2 * .03f; b.face(a, a + bw, e, 0f, bh, col, K.SIDING); m.quad(b.x(a - .12f, e - .01f), b.y(a - .12f, e - .01f), b.z + bh, b.x(a + bw + .12f, e - .01f), b.y(a + bw + .12f, e - .01f), b.z + bh, b.x(a + bw * .75f, e - .01f), b.y(a + bw * .75f, e - .01f), b.z + bh + .5f, b.x(a + bw * .25f, e - .01f), b.y(a + bw * .25f, e - .01f), b.z + bh + .5f, 0x5A2E22, K.TILE)
                for (g in 0..1) for (f in 0..1) { val x = a + bw * (.18f + g * .42f); b.face(x, x + bw * .22f, e - .01f, .8f + f * .85f, 1.35f + f * .85f, if (r(i * 4 + g + f * 2, 3) == 0) 0x2A2420 else 0xFFD48A, if (r(i * 4 + g + f * 2, 3) == 0) K.FLAT else K.GLOW); b.face(x - .03f, x + bw * .22f + .03f, e - .012f, 1.35f + f * .85f, 1.4f + f * .85f, 0xE9DCC0) }; a += bw + .06f; i++ }
            for (sd in floatArrayOf(-1f, 1f)) for (g in 0..2) curtain(k.at(sd * 7.3f, ys + 2f + g * 2.3f, 0, sz), -1.5f, 1.5f, 0f, 7.4f, 0x241418, .12f)
            k.at(0f, 0f).let { z -> m.quad(0f, d, 8.3f, w, d, 8.3f, w, ys, 8.3f, 0f, ys, 8.3f, 0x120E10, K.PLASTER); for (g in 0..2) { z.bar(-6f, ys + 1.6f + g * 2.4f, 7.3f, 6f, ys + 1.6f + g * 2.4f, 7.3f, .04f, 0x202226, K.PANEL); for (j in 0..6) { z.rod(-5.4f + j * 1.8f, ys + 1.6f + g * 2.4f, 7.0f, .09f, 7.24f, .06f, 0x1A1C20, K.PANEL, 8); z.disc(-5.4f + j * 1.8f, ys + 1.5f + g * 2.4f, 7.06f, .07f, 0xFFE9C0, K.GLOW, 9) } } }
            // the two screens of the old play: the New World, which is a house, and the shop
            screen(k.at(-2.9f, ys + 5.4f, 0, sz), 4, 1.95f, 0x7A4A2A, 0xE4C98A); screen(k.at(3.4f, ys + 5.1f, 0, sz), 2, 1.25f, 0x4E6A3A, 0xE9D5A0); val st = k.at(3.2f, ys + 3.9f, 0, sz); st.rod(0f, 0f, 0f, .2f, .42f, .17f, WOOD, K.WOOD, 10); st.top(-.15f, .15f, -.15f, .15f, .425f, 0xC9A26A, K.CLOTH)
            cast() }
        fun screen(q: SKit, n: Int, h: Float, c: Int, c2: Int) { for (i in 0 until n) { val a = (i - n / 2f) * .62f; val e0 = if (i % 2 == 0) 0f else .28f; val e1 = .28f - e0; fun p(t: Float, z0: Float, z1: Float, o: Float, col: Int, kd: Float, a0: Float = 0f, a1: Float = 1f) { m.wall(q.x(a + .62f * a0, e0 + (e1 - e0) * a0 - o), q.y(a + .62f * a0, e0 + (e1 - e0) * a0 - o), q.x(a + .62f * a1, e0 + (e1 - e0) * a1 - o), q.y(a + .62f * a1, e0 + (e1 - e0) * a1 - o), q.z + z0, q.z + z1, col, kd, 0f, t, 0f, z1 - z0) }
            p(.62f, 0f, h, 0f, c, K.WOOD); p(.5f, .12f, h - .12f, .006f, c2, K.PLASTER, .1f, .9f); for (j in 0..4) p(.4f, .2f + j * (h - .5f) / 5, .24f + j * (h - .5f) / 5, .01f, c, K.WOOD, .1f, .9f); for (j in 0..2) p(.02f, .12f, h - .12f, .012f, c, K.WOOD, .28f + j * .2f, .31f + j * .2f) } }

        /** The turban of the old comedians: a high ribbed cap with a white cloth wound about it. */
        fun kavuk(q: SKit, z: Float, g: Float = 1f) { val n = if (fine < 1f) 10 else 14; q.rod(0f, 0f, z, .105f * g, z + .06f * g, .125f * g, 0xF4EFE2, K.CLOTH, n, false); q.rod(0f, 0f, z + .05f * g, .118f * g, z + .30f * g, .152f * g, 0xC22A2A, K.CLOTH, n, false); q.rod(0f, 0f, z + .30f * g, .152f * g, z + .37f * g, .07f * g, 0xA82024, K.CLOTH, n); for (i in 0 until 12) { val a = i * P / 6; q.bar(cos(a) * .12f * g, sin(a) * .12f * g, z + .08f * g, cos(a) * .155f * g, sin(a) * .155f * g, z + .30f * g, .011f * g, 0xE4C06A, K.GILT, 4) }
            for (j in 0..2) q.ring(0f, 0f, z + (.045f + j * .035f) * g, (.128f + j % 2 * .01f) * g, .024f * g, if (j == 1) 0xE8E0CC else 0xF8F4EA, false, 14, K.CLOTH) }

        fun cast() { fun man(w0: Int, x: Float, y: Float, head: Float, top: Int, low: Int, pose: Int) { who += SActor(w0, top, low, listOf(SSpot(cx + x, ys + y, head, pose, sz))) }
            // Kavuklu in his red gown, Pişekâr with the double rattle, a young one who learns, two of the music
            man(0, .95f, 3.0f, 262f, 0xA82A2A, 0x3A2A4A, 6); kavuk(k.at(.95f, ys + 3.0f, 0, sz), 1.70f); man(3, -.75f, 2.9f, 98f, 0xD8B04A, 0x2E4A3A, 6); man(4, 2.6f, 2.5f, 230f, 0xE4DCC8, 0x4A3A2A, 0)
            man(1, -4.1f, 3.2f, 135f, 0x4A5A7A, 0x2A2A30, 1); man(2, -3.4f, 3.9f, 145f, 0x6A3A4A, 0x2A2A30, 1); for ((x, y) in listOf(-4.1f to 3.2f, -3.4f to 3.9f)) k.at(x, ys + y, 0, sz).rod(0f, 0f, 0f, .18f, .4f, .16f, WOOD, K.WOOD, 9)
            // the turban that is handed on, on its cushion
            val q = k.at(1.75f, ys + 1.5f, 0, sz); q.rod(0f, 0f, 0f, .24f, .05f, .2f, WOOD, K.WOOD, 14); q.rod(0f, 0f, .05f, .05f, .82f, .05f, WOOD, K.WOOD, 9, false); q.rod(0f, 0f, .82f, .08f, .88f, .28f, WOOD, K.WOOD, 14); q.box(0f, 0f, .42f, .42f, .88f, .97f, 0x5A1230, K.CLOTH); for (e in floatArrayOf(-.21f, .21f)) for (g in floatArrayOf(-.21f, .21f)) q.ball(e, g, .91f, .028f, GOLD, K.GILT, .05f, 6, 4); kavuk(q, .96f, 1.12f)
            for ((x, y, tx) in listOf(Triple(3.2f, 7.6f, .95f), Triple(w - 3.2f, 7.6f, -.75f), Triple(cx, 6.9f, 1.75f))) air.shaft(x, y, 7.2f, cx + tx, ys + 2.6f, sz, .12f, 1.15f, 0xFFE8C0, 60) }

        fun board(t: String, bg: Int, fg: Int, q: SKit, hw: Float, z: Float) { if (signs.size >= StreetBoards.WITHIN) return; val id = signs.size; val s = SSign(t, bg, fg, "", true); signs += s; StreetBoards.hang(m, q.x(0f, 0f), q.y(0f, 0f), -q.ix, -q.iy, hw, z, hw * 2 / 8f / s.part, id, s.part) }

        /** The passage one comes in by, and the wall with the doors of the hall. */
        fun foyer() { val z = 2.85f; val n = 12; for (i in 0 until 18) for (j in 0 until 5) if ((i + j) % 2 == 0) m.quad(i.toFloat(), j * .92f, .008f, i + 1f, j * .92f, .008f, i + 1f, (j + 1) * .92f, .008f, i.toFloat(), (j + 1) * .92f, .008f, 0x2E2A28, K.MARBLE) else m.quad(i.toFloat(), j * .92f, .008f, i + 1f, j * .92f, .008f, i + 1f, (j + 1) * .92f, .008f, i.toFloat(), (j + 1) * .92f, .008f, 0xE6DECF, K.MARBLE)
            for (i in 0 until n) { val a0 = w * i / n; val a1 = w * (i + 1) / n; m.quad(a0, hall0, z - .1f, a1, hall0, z - .1f, a1, 0f, z - .1f, a0, 0f, z - .1f, if (i % 2 == 0) 0xEADDBE else 0xE2D2AC, K.PLASTER) }; for (a in floatArrayOf(-6f, -2f, 2f, 6f)) { k.rod(a, 2.2f, 2.42f, .13f, 2.62f, .19f, 0xFFEBC0, K.GLOW, 12); k.rod(a, 2.2f, 2.62f, .02f, 2.75f, .02f, GOLD, K.GILT, 6); k.rod(a, 2.2f, 2.4f, .02f, 2.43f, .2f, GOLD, K.GILT, 12) }
            // the wall between, seen from both sides, with three doorways
            val holes = listOf(-3.2f, 3.2f); var at = -cx; val wl = k.at(0f, hall0); fun part(a0: Float, a1: Float, z0: Float) { wl.box((a0 + a1) / 2, 0f, a1 - a0, .18f, z0, z, 0xD8C294, K.PLASTER); if (z0 < .1f) { wl.box((a0 + a1) / 2, 0f, a1 - a0, .22f, 0f, .95f, WOOD, K.WOOD); wl.stop((a0 + a1) / 2, 0f, a1 - a0, .24f, true) } }
            for (h in holes) { part(at, h - .95f, 0f); part(h - .95f, h + .95f, 2.3f); for (e in floatArrayOf(-.98f, .98f)) wl.box(h + e, 0f, .12f, .3f, 0f, 2.36f, BROWN, K.WOOD); wl.box(h, 0f, 2.1f, .3f, 2.3f, 2.42f, BROWN, K.WOOD); for (o in floatArrayOf(-1f, 1f)) { curtain(wl.at(h + o * .72f, .2f), -.2f, .2f, 0f, 2.3f, RED, .08f); curtain(wl.at(h + o * .72f, -.2f, 2), -.2f, .2f, 0f, 2.3f, RED, .08f) }; at = h + .95f }; part(at, cx, 0f)
            // posters in gilt frames, the ticket desk, busts between
            val shows = if (tr("a", "b") == "b") listOf("KAVUKLU HAMDİ", "KANLI NİGÂR", "BÜYÜCÜ HOCA", "FERHAD İLE ŞİRİN", "YAZICI OYUNU", "KAVUK DEVRİ") else listOf("KAVUKLU HAMDİ", "THE BATH HOUSE", "THE WIZARD", "FERHAD & ŞİRİN", "THE SCRIBE", "THE TURBAN")
            for ((i, a) in listOf(-8f, -5.6f, -.9f, .9f, 5.6f, 8f).withIndex()) { val q = wl.at(a, -.1f); q.box(0f, 0f, 1.02f, .06f, 1.05f, 2.55f, GOLD, K.GILT); val c = intArrayOf(0x7A1E22, 0x1F4A4E, 0xD8B25A, 0x2E2A4A, 0xB5522A, 0x6A1218)[i]; q.face(-.45f, .45f, -.035f, 1.11f, 2.49f, c, K.PLASTER); q.disc(0f, -.04f, 1.78f, .3f, if (i == 2) 0x7A1E22 else 0xF0D9A0, K.PLASTER, 20); q.disc(0f, -.045f, 1.70f, .15f, c, K.PLASTER, 14); q.face(-.09f, .09f, -.047f, 1.80f, 1.98f, c, K.PLASTER); board(shows[i], c, if (i == 2) 0x4A1216 else 0xF6E3B4, q.at(0f, -.05f), .42f, 2.3f); board("1885", c, if (i == 2) 0x4A1216 else 0xF6E3B4, q.at(0f, -.05f), .22f, 1.25f) }
            val t = k.at(-cx + .75f, 2.4f, 3); t.solid(0f, 0f, 1.9f, .6f, 0f, 1.05f, WOOD, K.WOOD); t.box(0f, 0f, 2f, .7f, 1.05f, 1.1f, 0x2E2622, K.MARBLE); for (e in floatArrayOf(-.95f, .95f)) t.box(e, 0f, .06f, .06f, 1.1f, 2.3f, GOLD, K.GILT); t.box(0f, 0f, 1.96f, .1f, 2.3f, 2.55f, WOOD, K.WOOD); board(tr("TICKETS", "GİŞE"), 0x3A2014, 0xF0CE86, t.at(0f, -.055f), .7f, 2.425f)
            for (a in floatArrayOf(4.4f, 7f)) { val q = k.at(a, .55f, 2); q.solid(0f, 0f, .36f, .36f, 0f, 1.05f, 0xE8E0D0, K.MARBLE); q.rod(0f, 0f, 1.05f, .1f, 1.15f, .06f, 0xF2ECDF, K.MARBLE, 10); q.rod(0f, 0f, 1.15f, .16f, 1.32f, .07f, 0xF2ECDF, K.MARBLE, 12, false); q.ball(0f, 0f, 1.46f, .1f, 0xF2ECDF, K.MARBLE, .13f, 12, 8); if (a < 5f) kavuk(q, 1.5f, .8f) }
            if (StreetStage.old(door)) memory()
            who += SActor(r(5, 7), 0x7A1E22, 0x202024, listOf(SSpot(-0f + 1.35f, 2.4f, 90f))); who += SActor(r(6, 7), StreetRooms.TOPS[r(7, StreetRooms.TOPS.size)], StreetRooms.LOWS[r(8, StreetRooms.LOWS.size)], listOf(SSpot(6f, 2.2f, 0f), SSpot(11.4f, 3.2f, 0f), SSpot(14.6f, 2.4f, 200f))) }

        /** In memory of the master who kept this stage open for forty years: his name on brass, an empty chair with a hat and a red scarf left on it, the turban he handed on, flowers from the audience and a lamp that stays lit. */
        fun memory() { val q = k.at(cx - .06f, 2.5f, 3); val lit = 0xFFE2A6; q.face(-1.25f, 1.25f, -.01f, .95f, 2.7f, 0x5A1218, K.CLOTH); for (e in floatArrayOf(-1.25f, 1.21f)) q.face(e, e + .04f, -.02f, .95f, 2.7f, GOLD, K.GILT); for (z in floatArrayOf(.95f, 2.66f)) q.face(-1.25f, 1.25f, -.02f, z, z + .04f, GOLD, K.GILT)
            q.box(0f, -.03f, 1.9f, .04f, 1.72f, 2.28f, 0x7A5A22, K.GILT); board("FERHAN ŞENSOY", 0x3A2410, 0xF6DFA0, q.at(0f, -.055f), .88f, 2.1f); board("1951 – 2021", 0x3A2410, 0xE4C684, q.at(0f, -.055f), .5f, 1.85f); board(tr("The lamp stays lit", "Işık sönmesin"), 0x5A1218, 0xF0CE86, q.at(0f, -.02f), .7f, 1.45f)
            q.box(0f, -.13f, .5f, .2f, 2.42f, 2.46f, GOLD, K.GILT); q.rod(0f, -.14f, 2.33f, .05f, 2.42f, .09f, lit, K.GLOW, 10, false)
            // the chair, turned a little, and what lies on it
            val c = k.at(cx - .62f, 2.75f, 3); c.item(0f, 0f, .46f, .44f, .4f, .46f, WOOD, K.WOOD); for (x in floatArrayOf(-.2f, .2f)) for (y in floatArrayOf(-.19f, .19f)) c.rod(x, y, 0f, .022f, .4f, .025f, BROWN, K.WOOD, 7, false); for (x in floatArrayOf(-.2f, .2f)) c.rod(x, .2f, .46f, .022f, .98f, .02f, BROWN, K.WOOD, 7); for (z in floatArrayOf(.62f, .78f, .92f)) c.box(0f, .2f, .4f, .025f, z, z + .06f, WOOD, K.WOOD)
            c.rod(.02f, -.03f, .46f, .17f, .475f, .165f, 0x23201F, K.CLOTH, 18); c.rod(.02f, -.03f, .475f, .1f, .575f, .085f, 0x23201F, K.CLOTH, 16); c.rod(.02f, -.03f, .478f, .103f, .505f, .101f, 0x8A1A20, K.CLOTH, 16, false); c.box(-.13f, .195f, .13f, .07f, .5f, 1.0f, 0xB81C24, K.CLOTH); c.box(-.13f, .13f, .125f, .02f, .34f, .99f, 0xA3141C, K.CLOTH)
            // the turban under glass, flowers on the floor
            val g = k.at(cx - .55f, 1.75f, 3); g.solid(0f, 0f, .4f, .4f, 0f, 1.0f, WOOD, K.WOOD); g.box(0f, 0f, .44f, .44f, 1.0f, 1.04f, GOLD, K.GILT); g.box(0f, 0f, .3f, .3f, 1.04f, 1.1f, 0x5A1230, K.CLOTH); kavuk(g, 1.1f, .95f)
            for (i in 0 until 16) { val a = -.95f + r(i * 3 + 2, 190) / 100f; val b = -.42f - r(i * 5 + 1, 40) / 100f; val col = intArrayOf(0xC8202A, 0xF4EFE4, 0xE8B22E, 0xB8306A)[i % 4]; q.bar(a, b, .02f, a + .12f, b + .22f, .07f, .008f, 0x3E6A2E, K.FLAT, 4); for (o in 0..2) q.ball(a - .02f + o * .02f, b - .02f + o % 2 * .03f, .045f + o * .012f, .035f, col, K.CLOTH, .03f, 6, 4) } }

        fun upper(b: Bow, z: Float, rows: Int) { // red seats behind the fronts, and rising rows at the back
            val cy = b.rear + b.deep; b.walk(1.02f) { x, y, ux, uy, j -> if (y > cy + .4f) { val q = SKit(m, null, x - uy * .75f, y + ux * .75f, -ux, -uy, z, fine); seat(q) } }
            for (i in 0 until rows) { val y = b.rear - .55f - i * .85f; if (y < .5f) break; val up = z + .16f + i * .26f; val hw = 4.4f; k.box(0f, y - .1f, hw * 2 + .4f, .86f, z, up, DARK, K.CLOTH); var a = -hw + .3f; while (a < hw) { if (abs(a) > .5f || i > 0) seat(k.at(a, y, 0, up)); a += .62f } } }

        fun make(): SRoom {
            sh.side(0f, 0f, 0f, d, 0f, 8.6f); sh.side(w, d, w, 0f, 0f, 8.6f); sh.side(w, 0f, 0f, 0f, 0f, 8.6f); sh.side(0f, d, w, d, 0f, 8.6f); sh.ring(); sh.ways(false, WOOD)
            m.wall(w, .02f, 0f, .02f, 8f, high, 0xD8C294, K.PLASTER); val one = Bow(2.2f, 8.6f, 4.2f); val two = Bow(1.9f, 7.6f, 4.4f); foyer(); stalls(); boxes(); gallery(one, 3.15f, true); gallery(two, 6.15f, true); upper(one, 3.15f, 6); upper(two, 6.15f, 4); ceiling(); stage()
            for (i in 0 until 3) for (a in floatArrayOf(-4f, 0f, 4f)) k.rod(a, hall0 + 1.4f + i * .0f, 2.62f, .16f, 2.7f, .16f, 0xFFE2A6, K.GLOW, 12)
            sh.close(-1); return SRoom(m, sh.q, who, w, d, 0, 1, 0, sh.panes.toFloatArray(), sh.lx, high, air = air.m, signs = signs).also { it.seats = seats; it.grand = true; it.dusk = 0f; it.play = true } }
    }
}
