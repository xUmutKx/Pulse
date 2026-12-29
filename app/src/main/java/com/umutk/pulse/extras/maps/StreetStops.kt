package com.umutk.pulse.extras.maps

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** What stands in the street for the lines: entrances of stations, the poles and shelters of tram stops, the gates and gangways of piers. One mesh in the town's measure, made again when something of it changes. */
internal object StreetStops {
    const val COLS = 2; const val ROWS = 16
    /** A name board: its text and its colours. */
    class Label(val text: String, val bg: Int, val fg: Int)
    private const val R = PI.toFloat() / 180f
    private fun ink(c: Int) = if ((c shr 16 and 255) * 3 + (c shr 8 and 255) * 6 + (c and 255) > 1500) 0x15181B else 0xFFFFFF

    private class Made(val m: SMesh, val labels: ArrayList<Label>, val solids: ArrayList<FloatArray>) { val o = SMesh(1 shl 12)
        fun label(t: String, bg: Int, fg: Int): Int { val i = labels.indexOfFirst { it.text == t && it.bg == bg }; if (i >= 0) return i; if (labels.size >= COLS * ROWS) return -1; labels += Label(t, bg, fg); return labels.size - 1 }
        /** A name board on a wall of the piece being made, read by one who looks against [nx], [ny]. */
        fun board(x: Float, y: Float, nx: Float, ny: Float, half: Float, z: Float, h: Float, id: Int) { if (id < 0) return; val rx = -ny * half; val ry = nx * half; val u = (id % COLS) / COLS.toFloat(); val v = id / COLS / ROWS.toFloat(); o.wall(x - rx, y - ry, x + rx, y + ry, z, z + h, 0xFFFFFF, K.SIGN, u + .002f, u + 1f / COLS - .002f, v + 1f / ROWS - .001f, v + .001f) }
        /** Puts the piece in [o] where it stands in the town. */
        fun set(x: Float, y: Float, head: Float) { val s = sin(head * R); val c = cos(head * R); val a = o.a; var i = 0; while (i < o.n) { val px = Float.fromBits(a[i]); val py = Float.fromBits(a[i + 1]); a[i] = (px * c + py * s + x).toRawBits(); a[i + 1] = (-px * s + py * c + y).toRawBits(); val w = a[i + 3]; val nx = (w shl 24 shr 24) / 127f; val ny = (w shl 16 shr 24) / 127f; val mx = ((nx * c + ny * s) * 127).toInt().coerceIn(-127, 127); val my = ((-nx * s + ny * c) * 127).toInt().coerceIn(-127, 127); a[i + 3] = (w and 0xffff.inv()) or (mx and 255) or (my and 255 shl 8); i += SMesh.STRIDE }
            if (m.n + o.n > m.a.size) m.a = m.a.copyOf(max(m.a.size * 2, m.n + o.n)); System.arraycopy(a, 0, m.a, m.n, o.n); m.n += o.n; o.n = 0; o.style = 255 }
        fun solid(x: Float, y: Float, head: Float, hl: Float, hw: Float) { solids += floatArrayOf(x, y, sin(head * R), cos(head * R), hl, hw) } }

    // ------------------------------------------------------------ the way down
    const val HL = 3.1f; const val HW = 1.75f
    /** Finds a free place for an entrance's house near where the map has it: off the roadway, clear of houses, open to a way one walks. */
    fun seat(d: SMouth, w: SWorld): Boolean { if (d.ready || d.none) return d.ready; if (hypot(d.x - w.cx, d.y - w.cy) > 165f) return false; val near = w.roads.filter { StreetShapes.near(it.p, d.x, d.y) < 40f }; val lanes = near.filter { it.cars }; var best = 1e9f; var bx = 0f; var by = 0f; var bh = 0f; val t = FloatArray(2)
        fun clear(x: Float, y: Float): Boolean = w.free(x, y) && !w.wet(x, y) && lanes.none { StreetShapes.near(it.p, x, y) < it.w / 2 + .5f }
        for (ring in 0..11) { val r = ring * 1.8f; if (best < r) break; val n = if (ring == 0) 1 else 6 + ring * 3; for (i in 0 until n) { val a = i * 2 * PI.toFloat() / n; val x = d.x + cos(a) * r; val y = d.y + sin(a) * r; if (!clear(x, y)) continue
                for (k in 0 until 12) { val h = k * 30f; val s = sin(h * R); val c = cos(h * R); var ok = true; for (e in floatArrayOf(-1f, 0f, 1f)) for (f in floatArrayOf(-1f, 0f, 1f)) if (ok && !clear(x + s * f * HL + c * e * HW, y + c * f * HL - s * e * HW)) ok = false; if (!ok) continue
                    // one comes in from its open end, which must have room before it
                    if (!clear(x - s * (HL + 1.6f), y - c * (HL + 1.6f))) continue; t[0] = x; t[1] = y; val hit = w.walls.push(t, 2f); val way = near.filter { it.walk }.minOfOrNull { StreetShapes.near(it.p, x - s * (HL + 2f), y - c * (HL + 2f)) - it.w / 2 } ?: 9f; val along = lanes.minOfOrNull { q -> bend(q.p, x, y, h) } ?: 0f; val score = r + max(0f, way) * .25f + along * .04f + (if (hit) 6f else 0f); if (score < best) { best = score; bx = x; by = y; bh = h } } } }
        if (best > 1e8f) { d.none = true; d.px = d.x; d.py = d.y; return false }; d.px = bx; d.py = by; d.head = bh; d.ready = true; return true }
    /** How far off the street's own direction a house at [x], [y] would stand, in degrees. */
    private fun bend(p: FloatArray, x: Float, y: Float, h: Float): Float { var bd = 1e9f; var o = 0f; for (i in 0 until p.size / 2 - 1) { val d = StreetShapes.dist(x, y, p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]); if (d < bd) { bd = d; o = Math.toDegrees(atan2(p[i * 2 + 2] - p[i * 2], p[i * 2 + 3] - p[i * 2 + 1]).toDouble()).toFloat() } }; val t = abs(StreetShapes.turn(o, h)); return min(t, 180f - t) }
    /** Where one stands to go down. */
    fun front(d: SMouth, o: FloatArray) { if (!d.ready) { o[0] = d.px; o[1] = d.py; return }; o[0] = d.px - sin(d.head * R) * (HL + .3f); o[1] = d.py - cos(d.head * R) * (HL + .3f) }
    fun name(d: SMouth): String { val h = d.halts[0]; return d.halts.map { it.way.ref }.filter { it.isNotBlank() }.distinct().take(3).joinToString(" ") + "  " + h.name }

    private fun Made.mouth(d: SMouth) { val h = d.halts[0]; val c = h.way.color; val id = label(name(d), c, ink(c)); if (!d.ready) { if (d.none) totem(d.px, d.py, 0f, id, c, d.halts.map { it.way }, h.way.kind); return }
        // steps going down into the dark between glass walls, a light roof, the station's name on its brow
        val steel = 0x8D959B; for (e in floatArrayOf(-1f, 1f)) { o.box(e * HW, .1f, .16f, HL * 2 - .2f, 0f, .62f, 0xB9B4A8, K.SLAB); if (e > 0) { o.wall(HW + .02f, -HL + .2f, HW + .02f, HL, .62f, 2.5f, 0x4A5A62, K.GLASS_SEE); o.wall(HW - .02f, HL, HW - .02f, -HL + .2f, .62f, 2.5f, 0x9DB2BC, K.GLASS_SEE) } else { o.wall(-HW - .02f, HL, -HW - .02f, -HL + .2f, .62f, 2.5f, 0x4A5A62, K.GLASS_SEE); o.wall(-HW + .02f, -HL + .2f, -HW + .02f, HL, .62f, 2.5f, 0x9DB2BC, K.GLASS_SEE) }; for (i in 0..3) o.box(e * HW, -HL + .1f + i * (HL * 2 - .1f) / 3f, .1f, .1f, 0f, 2.55f, steel, K.PANEL) }
        o.box(0f, HL, HW * 2, .16f, 0f, 2.55f, 0xC9C5BB, K.TILES); val n = 9; for (i in 0 until n) { val y0 = -HL + .15f + i * .3f; o.flat(-HW + .08f, y0, HW - .08f, y0 + .3f, .028f, 0xC9C5BB - i * 0x161615, K.PLASTER); o.flat(-HW + .08f, y0, HW - .08f, y0 + .045f, .032f, if (i == 0) 0xE8C22E else 0x4A4A48, K.PLASTER) }
        // what one sees of the shaft: its dark throat, lit from below
        o.flat(-HW + .08f, -HL + .15f + n * .3f, HW - .08f, HL - .08f, .03f, 0x1A1C1E, K.PLASTER); o.quad(-HW + .08f, HL - .1f, 0f, HW - .08f, HL - .1f, 0f, HW - .08f, HL - .1f, 1.1f, -HW + .08f, HL - .1f, 1.1f, 0x2A2C2E, K.PLASTER); o.box(0f, HL - .12f, HW * 1.7f, .04f, 1.62f, 2.02f, c, K.PANEL); o.box(0f, HL - .16f, 1.3f, .04f, 2.16f, 2.24f, 0xFFF2D8, K.GLOW); for (x in floatArrayOf(-HW + .22f, 0f, HW - .22f)) o.limb(x, -HL + .2f, .95f, x, HL - .3f, .55f, .025f, .025f, .025f, .025f, 5, 0xC9CDD0, K.PANEL, false)
        o.box(0f, -.15f, HW * 2 + .5f, HL * 2 + .7f, 2.55f, 2.7f, 0xE9EAE8, K.PANEL); o.box(0f, -HL - .3f, HW * 2 + .5f, .12f, 2.55f, 3.12f, c, K.PANEL); board(0f, -HL - .37f, 0f, -1f, HW + .2f, 2.6f, .47f, id); board(0f, HL + .24f, 0f, 1f, HW + .2f, 2.05f, .45f, id); o.box(0f, HL + .16f, HW * 2 + .5f, .1f, 2f, 2.55f, c, K.PANEL)
        // lamps under the roof, its edge in the line's colour, the opening times and a plan by the way in, a bin, a trough of green, a stand for cycles
        for (e in floatArrayOf(-1f, 1f)) { o.box(e * (HW * .55f), -.1f, .12f, HL * 2 - .5f, 2.50f, 2.55f, 0xFFF2D8, K.GLOW); o.box(e * (HW + .26f), -.15f, .05f, HL * 2 + .7f, 2.53f, 2.74f, c, K.PANEL); o.box(e * (HW + .1f), -HL + .1f + (HL * 2 - .1f) / 6f, .05f, .8f, 1.0f, 2.15f, 0x14181C, K.PANEL); o.box(e * (HW + .13f), -HL + .1f + (HL * 2 - .1f) / 6f, .02f, .7f, 1.08f, 2.07f, 0xEAF1F4, K.PANEL); for (i in 0..2) o.box(e * (HW + .145f), -HL + .1f + (HL * 2 - .1f) / 6f, .01f, .56f, 1.3f + i * .24f, 1.34f + i * .24f, intArrayOf(c, 0x2F9E57, 0xD0402E)[i], K.PANEL) }
        o.box(-HW - .52f, .35f, .5f, HL * 1.5f, 0f, .52f, 0x8A8F92, K.PANEL); o.box(-HW - .52f, .35f, .42f, HL * 1.5f - .08f, .52f, .53f, 0x4A3626); for (i in 0 until 22) { val y = .35f - HL * .72f + i * HL * 1.44f / 21f; val a = i * 2.4f; o.limb(-HW - .52f, y, .52f, -HW - .52f + cos(a) * .16f, y + sin(a) * .13f, .82f + (i * 7 % 5) * .05f, .03f, .012f, .10f, .01f, 5, intArrayOf(0x3E7A3A, 0x5A9A46, 0x2F5E34)[i % 3], K.FLAT, false); if (i % 4 == 1) o.ball(-HW - .52f + cos(a) * .14f, y + sin(a) * .1f, .92f + (i * 7 % 5) * .05f, .05f, .05f, .045f, if (i % 8 == 1) 0xE8506A else 0xF2C230, K.FLAT, 7, 5) }
        o.limb(HW + .5f, -HL - .1f, 0f, HW + .5f, -HL - .1f, .85f, .2f, .2f, .22f, .22f, 14, 0x3A4046, K.PANEL); o.limb(HW + .5f, -HL - .1f, .85f, HW + .5f, -HL - .1f, .9f, .24f, .24f, .24f, .24f, 14, c, K.PANEL)
        set(d.px, d.py, d.head); solid(d.px, d.py, d.head, HL, HW + .1f); val at = FloatArray(2); totemAt(d, at); totem(at[0], at[1], d.head, id, c, d.halts.map { it.way }, h.way.kind) }
    /** How high a station's totem stands. */ const val HIGH = 5.6f
    /** Where the totem of an entrance stands. */
    fun totemAt(d: SMouth, o: FloatArray) { if (!d.ready) { o[0] = d.px; o[1] = d.py; return }; val s = sin(d.head * R); val k = cos(d.head * R); o[0] = d.px - s * HL + k * (HW + .9f); o[1] = d.py - k * HL - s * (HW + .9f) }
    /** The totem of a station, seen from far down the street: a slab on a stone foot, a lit M on its head in the line's colour, below it the lines that stop here and the station's name. */
    private fun Made.totem(x: Float, y: Float, head: Float, id: Int, c: Int, lines: List<SWay> = emptyList(), sign0: Int = SWay.METRO) { val sign = if (lines.any { it.kind == SWay.METRO }) SWay.METRO else sign0; val dark = 0x23282D; val w = .56f; val cube = 1.12f; val z0 = HIGH - cube
        o.box(0f, 0f, 1.5f, .62f, 0f, .16f, 0xA9A59B, K.SLAB); o.box(0f, 0f, w * 2, .24f, .16f, z0 - .06f, dark, K.PANEL); for (e in floatArrayOf(-1f, 1f)) o.box(e * (w + .012f), 0f, .024f, .26f, .16f, z0 - .06f, 0xB9BFC4, K.PANEL)
        val mark = 0xFFFFFF; val head9 = if (ink(c) == 0xFFFFFF) c else 0x1C3A5E; o.box(0f, 0f, cube + .06f, .40f, z0, HIGH, head9, K.PANEL); o.box(0f, 0f, cube + .12f, .44f, HIGH, HIGH + .05f, 0xE9EAE8, K.PANEL); o.box(0f, 0f, cube + .12f, .44f, z0 - .05f, z0, 0xE9EAE8, K.PANEL)
        for (e in floatArrayOf(-1f, 1f)) { val f = e * .215f; fun bar(x0: Float, a: Float, x1: Float, b: Float) = o.limb(-e * x0, f, z0 + a, -e * x1, f, z0 + b, .062f, .02f, .062f, .02f, 6, mark, K.GLOW)
            if (sign == SWay.TRAIN) { bar(-.30f, .22f, -.30f, .88f); bar(.30f, .22f, .30f, .88f); bar(-.30f, .88f, .30f, .88f); bar(-.30f, .42f, .30f, .42f); bar(-.30f, .22f, -.42f, .10f); bar(.30f, .22f, .42f, .10f) } else if (sign == SWay.TRAM || sign == SWay.OLD) { bar(-.34f, .88f, .34f, .88f); bar(0f, .20f, 0f, .88f) } else if (sign == SWay.CABLE) { bar(-.24f, .20f, -.24f, .88f); bar(-.24f, .88f, .28f, .88f); bar(-.24f, .56f, .16f, .56f) } else { bar(-.36f, .20f, -.36f, .90f); bar(.36f, .20f, .36f, .90f); bar(-.36f, .90f, 0f, .46f); bar(.36f, .90f, 0f, .46f) }
            // a plate for each line, then the name
            var z = z0 - .44f; for (q in lines.filter { it.ref.isNotBlank() }.distinctBy { it.ref }.take(4)) { o.box(0f, e * .125f, .92f, .02f, z, z + .30f, q.color, K.PANEL); board(0f, e * .140f, 0f, e, .44f, z + .02f, .26f, label(q.ref, q.color, ink(q.color))); z -= .37f }
            o.box(0f, e * .125f, 1.06f, .02f, 1.66f, 1.96f, c, K.PANEL); board(0f, e * .140f, 0f, e, .52f, 1.68f, .26f, id); o.box(0f, e * .125f, .84f, .02f, .62f, 1.48f, 0xDDE6EA, K.PANEL); o.box(0f, e * .137f, .70f, .01f, 1.02f, 1.05f, c, K.PANEL); for (i in 0..3) o.box(-.30f + i * .2f, e * .139f, .055f, .01f, 1.0f, 1.07f, 0x23282D, K.PANEL) }
        o.box(0f, 0f, w * 2 + .04f, .27f, .30f, .34f, c, K.GLOW); set(x, y, head); solid(x, y, head, .16f, .62f) }

    // ------------------------------------------------------------ stops in the street
    private fun Made.stop(h: SHalt, w: SWorld) { val c = h.way.color; val id = label((h.way.ref + "  " + h.name).trim(), c, ink(c)); val hw = StreetHulls.form(h.way.kind).w / 2; val s = sin(h.head * R); val k = cos(h.head * R)
        fun ex(a: Float, b: Float) = h.x + k * a + s * b
        fun ey(a: Float, b: Float) = h.y - s * a + k * b
        fun ok(a: Float, b: Float) = w.free(ex(a, b), ey(a, b)) && !w.wet(ex(a, b), ey(a, b))
        if (h.way.kind == SWay.OLD) { val a = floatArrayOf(hw + 1.5f, -hw - 1.5f, hw + 2.6f, -hw - 2.6f).firstOrNull { ok(it, 0f) } ?: return; o.post(0f, 0f, .05f, 0f, 2.9f, 0x23302A, K.IRON, 8); o.ball(0f, 0f, 2.95f, .09f, .09f, .11f, 0xC9A24A, K.GILT, 8, 5); o.box(0f, 0f, 1.7f, .06f, 2.3f, 2.62f, 0x9E1B20, K.PAINT0); board(0f, -.04f, 0f, -1f, .84f, 2.32f, .28f, id); board(0f, .04f, 0f, 1f, .84f, 2.32f, .28f, id); o.box(0f, 0f, .5f, .5f, 0f, .12f, 0x23302A, K.IRON); set(ex(a, 0f), ey(a, 0f), h.head + 90f); solid(ex(a, 0f), ey(a, 0f), h.head, .15f, .15f); return }
        // a low platform along the track with a yellow edge, a glass shelter on it, the name on its brow
        val half = StreetHulls.train(h.way.kind).half.let { if (h.way.kind == SWay.TRAM) it else min(it, 46f) }; val e = if ((0..2).all { ok(hw + 1.6f, (it - 1) * half * .5f) }) 1f else if ((0..2).all { ok(-hw - 1.6f, (it - 1) * half * .5f) }) -1f else return; val z = if (h.way.kind == SWay.TRAM) .2f else .26f; val n = max(2, (half * 2 / 6f).toInt()); val step = half * 2 / n
        for (i in 0 until n) { val y = -half + step * (i + .5f); if (!ok(e * (hw + 1.6f), y)) continue; o.box(e * (hw + 1.7f), y, 3f, step, 0f, z, 0xC4BFB3, K.SLAB); o.box(e * (hw + .5f), y, .36f, step, z, z + .008f, 0xE8C22E, K.TILES) }
        if (ok(e * (hw + 3.2f), 0f)) { val x = e * (hw + 2.7f); for (y in floatArrayOf(-3f, 3f)) o.post(x, y, .05f, z, 2.7f, 0x5A6268, K.PANEL, 6); val a = x + e * .1f; if (e > 0) { o.wall(a, 3f, a, -3f, z + .3f, 2.4f, 0x8FA5AE, K.GLASS_SEE); o.wall(a + .02f, -3f, a + .02f, 3f, z + .3f, 2.4f, 0x4A5A62, K.GLASS_SEE) } else { o.wall(a, -3f, a, 3f, z + .3f, 2.4f, 0x8FA5AE, K.GLASS_SEE); o.wall(a - .02f, 3f, a - .02f, -3f, z + .3f, 2.4f, 0x4A5A62, K.GLASS_SEE) }
            o.box(x - e * .6f, 0f, 1.7f, 6.5f, 2.7f, 2.8f, 0xE4E6E4, K.PANEL); o.box(x - e * .1f, 0f, .4f, 3f, z + .42f, z + .48f, 0x9A6A3C, K.WOOD); for (y in floatArrayOf(-1.2f, 1.2f)) o.box(x - e * .1f, y, .3f, .06f, z, z + .42f, 0x5A6268); o.box(x - e * 1.45f, 0f, .06f, 4.4f, 2.42f, 2.78f, c, K.PANEL); board(x - e * 1.49f, 0f, -e, 0f, 2.1f, 2.44f, .32f, id); board(x - e * 1.41f, 0f, e, 0f, 2.1f, 2.44f, .32f, id) }
        set(h.x, h.y, h.head); for (i in 0 until n) { val y = -half + step * (i + .5f); if (ok(e * (hw + 1.6f), y)) solids += floatArrayOf(ex(e * (hw + 1.7f), y), ey(e * (hw + 1.7f), y), s, k, step / 2, 1.5f, z) }; val sx = e * (hw + 2.8f); solid(ex(sx, 0f), ey(sx, 0f), h.head, 3f, .08f)
        // the station's totem at the end of the platform, turned to whoever comes along the street
        for (y in floatArrayOf(half * .5f, -half * .5f, 4.6f, -4.6f)) { val a = e * (hw + 3.9f); if (!ok(a, y) || !ok(a + e * .7f, y)) continue; totem(ex(a, y), ey(a, y), h.head, id, c, listOf(h.way), h.way.kind); break } }
    // ------------------------------------------------------------ piers
    private fun Made.pier(h: SHalt, b: SBerth, w: SWorld, moored: Boolean) { val nx0 = b.lx - b.x; val ny0 = b.ly - b.y; val l = hypot(nx0, ny0).coerceAtLeast(.1f); val head = Math.toDegrees(atan2(-nx0, -ny0).toDouble()).toFloat(); val s = sin(head * R); val k = cos(head * R); val c = if (h.way.color == 0xFFFFFF) 0x1F4F7A else h.way.color; val id = label(h.name, 0x14324E, 0xFFFFFF)
        fun ex(a: Float, q: Float) = b.lx + k * a + s * q
        fun ey(a: Float, q: Float) = b.ly - s * a + k * q
        fun ok(a: Float, q: Float) = w.free(ex(a, q), ey(a, q)) && !w.wet(ex(a, q), ey(a, q))
        // +y is out to the water: a gate where one waits, its name above, bollards on the edge
        val gy = floatArrayOf(-4.2f, -2.6f, -1.4f).firstOrNull { ok(-2f, it) && ok(2f, it) }; if (gy != null) { for (e in floatArrayOf(-1f, 1f)) { o.box(e * 2.1f, gy, .22f, .22f, 0f, 3.1f, 0xF1EFE8, K.PLASTER); if (ok(e * 4f, gy)) { o.box(e * 3.6f, gy, 2.8f, .05f, .12f, 1.1f, 0x2A5A82, K.IRON); o.box(e * 5f, gy, .12f, .12f, 0f, 1.2f, 0xF1EFE8) } }; o.box(0f, gy, 5f, .3f, 2.72f, 3.4f, 0x14324E, K.PANEL); o.box(0f, gy, 5.3f, .7f, 3.4f, 3.5f, 0xE9EAE8, K.PANEL); board(0f, gy - .16f, 0f, -1f, 2.4f, 2.77f, .58f, id); board(0f, gy + .16f, 0f, 1f, 2.4f, 2.77f, .58f, id); o.box(0f, gy - .02f, 1.2f, .3f, 2.62f, 2.7f, 0xFFF2D8, K.GLOW) }
        for (e in floatArrayOf(-3.4f, 3.4f, -9f, 9f)) if (ok(e, -.5f)) { o.post(e, -.5f, .16f, 0f, .42f, 0x23272B, K.IRON, 8); o.post(e, -.5f, .24f, .42f, .54f, 0x23272B, K.IRON, 8) }
        set(b.lx, b.ly, head); if (gy != null) for (e in floatArrayOf(-2.1f, 2.1f)) solid(ex(e, gy), ey(e, gy), head, .12f, .12f)
        if (moored) { val hs = sin(b.head * R); val hc = cos(b.head * R); val gx = b.x + b.gx * hc + b.gy * hs; val gz = b.y - b.gx * hs + b.gy * hc; val d = hypot(gx - b.lx, gz - b.ly) + .9f; val up = StreetHulls.boat(h.way.kind).floor + SINK; val y0 = -.8f; o.quad(-.95f, y0, .06f, .95f, y0, .06f, .95f, d, up + .06f, -.95f, d, up + .06f, 0x8A6A48, K.BOARDS, 1.9f, d - y0); for (e in floatArrayOf(-1f, 1f)) { o.quad(e * .95f, y0, .06f, e * .95f, d, up + .06f, e * .95f, d, up + .14f, e * .95f, y0, .14f, 0x5A6268); o.quad(e * .95f, d, up + .06f, e * .95f, y0, .06f, e * .95f, y0, .14f, e * .95f, d, up + .14f, 0x5A6268); for (z in floatArrayOf(.5f, .95f)) o.limb(e * .92f, y0, z, e * .92f, d, up + z, .022f, .022f, .022f, .022f, 5, 0xE9EAE8, 0f, false); for (t in floatArrayOf(0f, .5f, 1f)) o.post(e * .92f, y0 + (d - y0) * t, .025f, up * t, up * t + .97f, 0xE9EAE8) }
            set(b.lx, b.ly, Math.toDegrees(atan2(gx - b.lx, gz - b.ly).toDouble()).toFloat()) } }
    /** How far a boat's own zero lies under the quay: water is a step lower than the street. */
    const val SINK = -.6f

    /** Builds all there is round [x], [y]; what is in the way of walkers goes to [solids]. */
    fun make(f: StreetFleet, w: SWorld, x: Float, y: Float, labels: ArrayList<Label>, solids: ArrayList<FloatArray>): SMesh { labels.clear(); solids.clear(); val b = Made(SMesh(1 shl 15), labels, solids); val l = f.lines
        for (d in l.doors.sortedBy { hypot(it.x - x, it.y - y) }) if (hypot(d.x - x, d.y - y) < 330f) { seat(d, w); if (d.ready || d.none) b.mouth(d) }
        val done = ArrayList<FloatArray>(); for (h in l.halts.sortedBy { hypot(it.x - x, it.y - y) }) { if (h.sunk || hypot(h.x - x, h.y - y) > 330f || hypot(h.x - w.cx, h.y - w.cy) > 190f) continue
            if (h.way.sea) { val q = f.berth(h.way, h.dir, h.stop) ?: continue; val on = f.crafts.any { !it.hidden && it.berth === q && it.run.stop >= 0 && it.open > .5f }; if (done.any { hypot(it[0] - q.lx, it[1] - q.ly) < 7f }) { if (on) b.plank(h, q); continue }; done += floatArrayOf(q.lx, q.ly, 1e6f); b.pier(h, q, w, on) }
            else { if (done.any { hypot(it[0] - h.x, it[1] - h.y) < 2.2f || it[2] == h.head && hypot(it[0] - h.x, it[1] - h.y) < 8f }) continue; done += floatArrayOf(h.x, h.y, h.head); b.stop(h, w) } } 
        return b.m }
    private fun Made.plank(h: SHalt, q: SBerth) { val hs = sin(q.head * R); val hc = cos(q.head * R); val gx = q.x + q.gx * hc + q.gy * hs; val gy = q.y - q.gx * hs + q.gy * hc; val d = hypot(gx - q.lx, gy - q.ly) + .9f; val up = StreetHulls.boat(h.way.kind).floor + SINK; o.quad(-.95f, -.8f, .06f, .95f, -.8f, .06f, .95f, d, up + .06f, -.95f, d, up + .06f, 0x8A6A48, K.BOARDS, 1.9f, d); for (e in floatArrayOf(-.92f, .92f)) o.limb(e, -.8f, .95f, e, d, up + .95f, .022f, .022f, .022f, .022f, 5, 0xE9EAE8, 0f, false); set(q.lx, q.ly, Math.toDegrees(atan2(gx - q.lx, gy - q.ly).toDouble()).toFloat()) }
}
