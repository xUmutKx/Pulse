package com.umutk.pulse.extras.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The white lion in the white suit, drawn from shapes in a box of 100 by 100. Knows nothing of Android: [Pen] is whatever draws. */
internal object SheruArt {
    /** An outline: m to, l ine, q and c urves, z shut. */
    class Shape { val ops = ArrayList<Float>(); var x0 = 1e9f; var y0 = 1e9f; var x1 = -1e9f; var y1 = -1e9f
        private fun see(x: Float, y: Float) { x0 = min(x0, x); y0 = min(y0, y); x1 = max(x1, x); y1 = max(y1, y) }
        fun m(x: Float, y: Float) { ops += 0f; ops += x; ops += y; see(x, y) }
        fun l(x: Float, y: Float) { ops += 1f; ops += x; ops += y; see(x, y) }
        fun q(a: Float, b: Float, x: Float, y: Float) { ops += 2f; ops += a; ops += b; ops += x; ops += y; see(x, y); see((a + x) / 2, (b + y) / 2) }
        fun c(a: Float, b: Float, c: Float, d: Float, x: Float, y: Float) { ops += 3f; ops += a; ops += b; ops += c; ops += d; ops += x; ops += y; see(x, y); see((a + c) / 2, (b + d) / 2) }
        fun z() { ops += 4f }
        fun oval(cx: Float, cy: Float, rx: Float, ry: Float = rx) { val k = .5523f; m(cx + rx, cy); c(cx + rx, cy + ry * k, cx + rx * k, cy + ry, cx, cy + ry); c(cx - rx * k, cy + ry, cx - rx, cy + ry * k, cx - rx, cy); c(cx - rx, cy - ry * k, cx - rx * k, cy - ry, cx, cy - ry); c(cx + rx * k, cy - ry, cx + rx, cy - ry * k, cx + rx, cy); z() }
        fun box(x: Float, y: Float, w: Float, h: Float, r: Float) { m(x + r, y); l(x + w - r, y); q(x + w, y, x + w, y + r); l(x + w, y + h - r); q(x + w, y + h, x + w - r, y + h); l(x + r, y + h); q(x, y + h, x, y + h - r); l(x, y + r); q(x, y, x + r, y); z() }
    }
    interface Pen {
        /** Fills from [a] to [b]: [way] 0 downwards, 1 to the right, 2 from the upper left of the middle outwards. Colours with their alpha. */
        fun fill(a: Long, b: Long = a, way: Int = 0, s: Shape.() -> Unit)
        fun line(c: Long, w: Float, s: Shape.() -> Unit)
    }

    private const val GOLD0 = 0xFFFFE9A0; private const val GOLD1 = 0xFFC98A17; private const val GOLD2 = 0xFF8A5A0A
    /** What the paws do, from the act: right and left (as seen) paw places. */
    private class Arm(val x: Float, val y: Float)

    /**
     * [act]: "" stands, walk, sit, chair, phone, text, laugh, laptop, count, catch, shades, point, fly. [k] how far into the act it is (0..1, back to 0 as it ends);
     * [t] seconds; [talk] 0..1 how open the mouth is.
     */
    fun draw(p: Pen, act: String, k: Float, t: Float, blink: Boolean, talk: Float, sleep: Boolean = false) {
        val seat = act == "chair" || act == "laptop" || act == "sit"; val walk = act == "walk"; val laugh = act == "laugh"; val fly = act == "fly"
        val step = t * 5.2f; val breath = sin(t * 2f) * .5f; val shake = if (laugh) sin(t * 21f) * .9f * k else 0f
        val bob = if (walk) abs(sin(step)) * -1.8f else 0f; val low = if (seat) 7f * k else 0f; val y = bob + low + shake * .6f; val swag = if (walk) sin(step) * 1.4f else sin(t * .9f) * .5f; val lean = swag
        p.fill(0x55000000, 0x00000000, 2) { oval(50f, 95f, 27f, 4.4f) }
        if (seat) throne(p, k)
        tail(p, y, t)
        legs(p, seat, k, walk, step, y, fly, t)
        // the arm behind
        fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f
        val e = k * k * (3 - 2 * k); val swing = if (walk) sin(step) * 6f else 0f
        val left = when (act) { "laptop" -> Arm(mix(33f, 45f, e), mix(70f, 73f, e)); "laugh" -> Arm(mix(33f, 45f, e), mix(70f, 63f, e) + shake); "count", "text" -> Arm(mix(33f, 46f, e), mix(70f, 60f, e)); "chair", "sit" -> Arm(mix(33f, 27f, e), mix(70f, 69f, e)); "catch" -> Arm(mix(33f, 22f, e), mix(70f, 30f, e) + sin(t * 7f) * 3f * e); "fly" -> Arm(26f, 60f); else -> Arm(33f - swing * .5f + lean, 69.5f - abs(swing) * .3f + y) }
        val right = when (act) { "phone" -> Arm(mix(62f, 67.5f, e) + lean, mix(69f, 35.5f, e) + y); "text" -> Arm(mix(62f, 57f, e), mix(69f, 56f, e)); "laptop" -> Arm(mix(67f, 57f, e), mix(70f, 73f, e)); "count" -> Arm(mix(67f, 56f, e) + sin(t * 9f) * 2.4f * e, mix(70f, 57f, e) - abs(sin(t * 9f)) * 2f * e); "chair", "sit" -> Arm(mix(67f, 73f, e), mix(70f, 69f, e)); "catch" -> Arm(mix(67f, 78f, e), mix(70f, 26f, e) + sin(t * 7f + 2f) * 3f * e)
            "shades" -> Arm(mix(67f, 60.5f, e), mix(70f, 27f, e)); "point" -> Arm(mix(67f, 83f, e), mix(70f, 47f, e)); "laugh" -> Arm(mix(67f, 80f, e), mix(70f, 44f, e) + shake * 2); "fly" -> Arm(75f, 58f); else -> Arm(67f + swing * .5f + lean, 69.5f - abs(swing) * .3f + y) }
        val shL = 37.6f + lean * .6f; val shR = 62.4f + lean * .6f; val shY = 51f + y
        val front = act in FRONT
        if (!front) { arm(p, shL, shY, left.x, left.y, -1f, true) }
        body(p, y, lean, breath, t)
        if (act == "laptop") laptop(p, e, t)
        if (act == "count") cash(p, 47f, 52f, t, e)
        // the long hair behind the ears, the head, and the hair over the shoulders
        val hx = 50f + lean * 1.3f; val hy = 28.5f + y * .95f + breath * .35f + (if (laugh) -1.4f * k else 0f)
        head(p, hx, hy, t, blink, talk, laugh, k, act, sleep)
        if (front) arm(p, shL, shY, left.x, left.y, -1f, true)
        arm(p, shR, shY, right.x, right.y, 1f, false)
        when (act) { "phone" -> phone(p, right.x + .8f, right.y - 3f, .18f, t, e, false); "text" -> phone(p, 51.5f, 51.5f, -.06f, t, e, true) }
        if (act == "phone" && k > .85f) for (i in 0..2) { val a = ((t * 1.1f + i / 3f) % 1f); p.line(0xFFFFD65A and 0xFFFFFF or ((((1 - a) * 190).toLong()) shl 24), 1f) { m(75f + a * 9f, 24f - a * 3f); q(79f + a * 11f, 31f, 75f + a * 9f, 38f + a * 3f) } }
    }
    private val FRONT = setOf("laptop", "count", "laugh", "text")

    private fun legs(p: Pen, seat: Boolean, k: Float, walk: Boolean, step: Float, y: Float, fly: Boolean, t: Float) {
        for (s in intArrayOf(-1, 1)) { val hip = 50f + s * 6.2f; val sw = if (walk) sin(step + if (s > 0) PI.toFloat() else 0f) else 0f
            if (seat && k > .5f) { val kx = 50f + s * 12f; val fx = 50f + s * 12.5f
                leg(p, hip, 78f, kx, 79.5f, fx, 91f, s); shoe(p, fx, 92.3f, s, 0f) }
            else { val lift = max(0f, sw) * 3.4f; val fx = 50f + s * 7.4f + sw * 5.4f; val fy = 91f - lift + if (fly) sin(t * 4 + s) * 1.5f else 0f; leg(p, hip, 72f + y, 50f + s * 7.4f + sw * 3.6f, 81.5f + y * .5f - lift * .4f, fx, fy, s); shoe(p, fx + .6f, fy + 1.3f, if (walk) 1 else s, sw) } }
    }
    private fun leg(p: Pen, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, s: Int) {
        p.line(0xFFAAB1C0, 9.4f) { m(x0, y0); q(x1, y1, x2, y2) }; p.line(0xFFEDEFF4, 8f) { m(x0 - .3f, y0); q(x1 - .3f, y1, x2 - .3f, y2) }; p.line(0xFFFFFFFF, 3f) { m(x0 - 1.6f, y0 + 1f); q(x1 - 1.6f, y1, x2 - 1.6f, y2 - 1f) }
        p.line(0x66939BAC, .5f) { m(x0 + s * .4f, y0 + 2f); q(x1 + s * .5f, y1, x2 + s * .4f, y2 - 1f) } }
    private fun shoe(p: Pen, x: Float, y: Float, s: Int, sw: Float) { val d = if (s >= 0) 1f else -1f; val up = max(0f, sw) * 1.4f
        p.fill(GOLD0, GOLD1) { m(x - d * 4.6f, y + 2.5f); l(x + d * 7f, y + 2.5f - up); l(x + d * 7f, y + 1.6f - up); l(x - d * 4.6f, y + 1.6f); z() }
        p.fill(0xFFFFFFFF, 0xFFB9BFCC) { m(x - d * 4.6f, y + 1.8f); q(x - d * 5f, y - 3f, x - d * 1f, y - 3.2f); q(x + d * 2.4f, y - 2.6f, x + d * 5f, y - 1.1f - up); q(x + d * 7.6f, y - .2f - up, x + d * 7f, y + 1.8f - up); z() }; p.line(0xFFD9A62C, .6f) { m(x - d * .4f, y - 2.6f); l(x + d * 1.8f, y - 1.2f) } }

    private fun tail(p: Pen, y: Float, t: Float) { val w = sin(t * 1.7f) * 4f; p.line(0xFFB9B4AC, 3f) { m(40f, 73f + y); c(26f, 80f + y, 17f, 72f + y + w, 16f, 61f + y + w) }; p.line(0xFFF6F3EE, 2f) { m(40f, 72.7f + y); c(26f, 79.6f + y, 17f, 71.6f + y + w, 15.8f, 61f + y + w) }
        for (i in 0..4) lock(p, 16f, 61f + y + w, -1.571f + (i - 2) * .42f, 8.5f - abs(i - 2) * 1.3f, 3.2f, if (i % 2 == 0) 0xFFFFFFFF else 0xFFD5D8E0, sin(t * 2 + i) * .1f) }

    private fun body(p: Pen, y: Float, lean: Float, breath: Float, t: Float) { val x = 50f + lean * .6f; val b = breath * .3f
        // jacket: broad shoulders, a waist, an open front over a black silk shirt
        p.fill(0xFFFFFFFF, 0xFFC4CAD6) { m(x - 9f, 44.5f + y); c(x - 15f, 45.5f + y, x - 17.6f - b, 48f + y, x - 17f - b, 54f + y); c(x - 16f, 62f + y, x - 13.4f, 66f + y, x - 14.6f, 77f + y); q(x, 80.5f + y, x + 14.6f, 77f + y); c(x + 13.4f, 66f + y, x + 16f, 62f + y, x + 17f + b, 54f + y); c(x + 17.6f + b, 48f + y, x + 15f, 45.5f + y, x + 9f, 44.5f + y); z() }
        p.fill(0x00FFFFFF, 0x55707A92, 1) { m(x + 4f, 46f + y); l(x + 15f, 47f + y); c(x + 18f, 54f + y, x + 13.6f, 64f + y, x + 14.4f, 77f + y); q(x + 9f, 79f + y, x + 4f, 79f + y); z() }
        p.fill(0xFF2A2D36, 0xFF08090C) { m(x - 6.4f, 44f + y); l(x + 6.4f, 44f + y); l(x + 1.2f, 66f + y); l(x - 1.2f, 66f + y); z() }; p.line(0x44FFFFFF, .7f) { m(x - 3.4f, 47f + y); l(x - .6f, 60f + y) }
        for (s in floatArrayOf(-1f, 1f)) { // the lapels with their shadow, and the seams
            p.fill(0x55525C70) { m(x + s * 6.2f, 44f + y); l(x + s * 11.4f, 52.8f + y); l(x + s * 8.2f, 54f + y); l(x + s * 1f, 67.4f + y); z() }
            p.fill(0xFFFFFFFF, 0xFFDADEE7) { m(x + s * 5.6f, 43.6f + y); q(x + s * 9.4f, 45f + y, x + s * 10.6f, 51.4f + y); l(x + s * 7.4f, 52.4f + y); l(x + s * 8.6f, 54.2f + y); q(x + s * 5f, 61f + y, x + s * .5f, 66.6f + y); z() }; p.line(0x88D9A62C, .5f) { m(x + s * 10.3f, 51.2f + y); l(x + s * 7.4f, 52.4f + y); l(x + s * 8.4f, 54.2f + y) }
            p.line(0x66A0A8B8, .6f) { m(x + s * 6.4f, 69f + y); l(x + s * 12f, 68f + y) } }
        p.line(0x77A0A8B8, .6f) { m(x, 66.6f + y); l(x + .4f, 78.8f + y) }; for (i in 0..1) { p.fill(GOLD0, GOLD1, 2) { oval(x + 1.9f, 69f + i * 4.6f + y, 1.1f) }; p.line(GOLD2, .25f) { oval(x + 1.9f, 69f + i * 4.6f + y, 1.1f) } }
        // a folded gold handkerchief
        p.fill(GOLD0, GOLD1) { m(x + 8.2f, 56.8f + y); l(x + 9.4f, 53.2f + y); l(x + 10.8f, 55.4f + y); l(x + 12.4f, 53.4f + y); l(x + 13f, 56.4f + y); z() }; p.line(0xFFFFFFFF, .9f) { m(x + 7.8f, 57f + y); l(x + 13.4f, 56.4f + y) }
        chain(p, x, y, t) }

    private fun chain(p: Pen, x: Float, y: Float, t: Float) { val sw = sin(t * 2.4f) * .5f
        for (row in 0..1) { val deep = if (row == 0) 12.5f else 7.4f; val wide = if (row == 0) 7.4f else 6f; val n = if (row == 0) 17 else 12
            for (i in 0..n) { val u = i / n.toFloat() * 2 - 1; val lx = x + u * wide + sw * (1 - u * u) * .5f; val ly = 45.6f + y + deep * (1 - u * u); val r = if (row == 0) 1.28f else .95f; p.fill(GOLD2) { oval(lx, ly + .25f, r + .22f) }; p.fill(GOLD0, GOLD1, 2) { oval(lx, ly, r) }; p.fill(0xAAFFFFFF) { oval(lx - r * .3f, ly - r * .35f, r * .3f) } } }
        val mx = x + sw * .7f; val my = 61.4f + y; p.fill(GOLD2) { oval(mx, my + .3f, 4.1f) }; p.fill(GOLD0, GOLD1, 2) { oval(mx, my, 3.8f) }; p.line(0xFFFFF3C4, .4f) { oval(mx, my, 2.9f) }
        // the letter on it
        p.line(GOLD2, .85f) { m(mx + 1.3f, my - 1.3f); c(mx - .2f, my - 2.4f, mx - 2.2f, my - .9f, mx, my); c(mx + 2.2f, my + .9f, mx + .2f, my + 2.4f, mx - 1.3f, my + 1.3f) } }

    private fun arm(p: Pen, sx: Float, sy: Float, hx: Float, hy: Float, side: Float, back: Boolean) {
        // the elbow bends outwards
        val dx = hx - sx; val dy = hy - sy; val d = hypot(dx, dy).coerceAtLeast(.1f); val l = 12.4f; val h = sqrt(max(0f, l * l - min(d, l * 2) * min(d, l * 2) / 4)); var nx = -dy / d; var ny = dx / d; if (nx * side < 0) { nx = -nx; ny = -ny }; val ex = (sx + hx) / 2 + nx * h; val ey = (sy + hy) / 2 + ny * h
        val wx = hx - (hx - ex) * .16f; val wy = hy - (hy - ey) * .16f
        p.line(0xFFA5ADBD, 8.8f) { m(sx, sy); q(sx + (ex - sx) * .8f, sy + (ey - sy) * .8f, ex, ey); l(wx, wy) }; p.line(if (back) 0xFFDDE1E9 else 0xFFF3F5F9, 7.6f) { m(sx - .2f, sy - .2f); q(sx + (ex - sx) * .8f, sy + (ey - sy) * .8f, ex - .2f, ey - .2f); l(wx - .2f, wy - .2f) }; p.line(if (back) 0x66FFFFFF else 0xCCFFFFFF, 2.4f) { m(sx - 1.3f, sy); q(sx + (ex - sx) * .8f - 1.2f, sy + (ey - sy) * .8f, ex - 1.2f, ey - .6f); l(wx - 1f, wy - .8f) }
        // the cuff, the watch, the paw with a ring
        val ux = (hx - ex) / hypot(hx - ex, hy - ey).coerceAtLeast(.1f); val uy = (hy - ey) / hypot(hx - ex, hy - ey).coerceAtLeast(.1f); p.line(0xFF14161C, 6.4f) { m(wx + ux * .6f, wy + uy * .6f); l(wx + ux * 1.4f, wy + uy * 1.4f) }
        p.fill(0xFFFFFFFF, 0xFFCBC5BA, 2) { oval(hx + ux * 1.6f, hy + uy * 1.6f, 4.1f) }; for (i in -1..1) p.line(0x99A79F92, .55f) { m(hx + ux * 3.4f + -uy * i * 1.7f, hy + uy * 3.4f + ux * i * 1.7f); l(hx + ux * 5.4f - uy * i * 1.8f, hy + uy * 5.4f + ux * i * 1.8f) }
        if (side < 0) { p.line(GOLD1, 2.5f) { m(wx - uy * 3.5f, wy + ux * 3.5f); l(wx + uy * 3.5f, wy - ux * 3.5f) }; p.line(GOLD0, 1.1f) { m(wx - uy * 3.4f - ux * .4f, wy + ux * 3.4f - uy * .4f); l(wx + uy * 3.4f - ux * .4f, wy - ux * 3.4f - uy * .4f) }; p.fill(GOLD0, GOLD1, 2) { oval(wx, wy, 2.5f) }; p.fill(0xFF1A2A4A, 0xFF05080F) { oval(wx, wy, 1.8f) }; p.line(0xFFFFFFFF, .4f) { m(wx, wy - 1.2f); l(wx, wy); l(wx + .9f, wy + .3f) } }
        else p.line(GOLD1, 1.2f) { m(hx + ux * 3.7f - uy * 1.6f, hy + uy * 3.7f + ux * 1.6f); l(hx + ux * 3.7f - uy * .1f, hy + uy * 3.7f + ux * .1f) } }

    /** A lock of hair from ([x], [y]) going [a], [len] long. */
    private fun lock(p: Pen, x: Float, y: Float, a: Float, len: Float, w: Float, c: Long, bend: Float) { val nx = -sin(a); val ny = cos(a); val a2 = a + bend + .28f * (if (cos(a) >= 0) 1f else -1f); val tx = x + cos(a) * len * .45f + cos(a2) * len * .55f; val ty = y + sin(a) * len * .45f + sin(a2) * len * .55f; val mx = x + cos(a) * len * .5f; val my = y + sin(a) * len * .5f
        p.fill(c) { m(x + nx * w * .5f, y + ny * w * .5f); q(mx + nx * w * .75f, my + ny * w * .75f, tx, ty); q(mx - nx * w * .55f, my - ny * w * .55f, x - nx * w * .5f, y - ny * w * .5f); z() } }

    private fun head(p: Pen, x: Float, y: Float, t: Float, blink: Boolean, talk: Float, laugh: Boolean, k: Float, act: String, sleep: Boolean) {
        // long hair: three layers, longer to the shoulders
        for (layer in 0..2) { val n = 25; val c = longArrayOf(0xFFA9AFBE, 0xFFD3D7E0, 0xFFF7F8FB)[layer]; for (i in 0 until n) { val a = i * 6.2832f / n + layer * .09f; val down = max(0f, sin(a)); val len = 10.5f + down * 12f - layer * 2.2f + sin(i * 2.7f) * 1.6f; val r = 11.5f - layer * 1.2f; if (sin(a) > .5f && abs(cos(a)) < .66f + layer * .06f) continue
            lock(p, x + cos(a) * r, y + sin(a) * r, a + (if (down > .2f) (if (cos(a) > 0) .22f else -.22f) * down else 0f), len, 6.4f, c, sin(t * 1.6f + i) * .05f) } }
        for (s in floatArrayOf(-1f, 1f)) { p.fill(0xFFE9E5DE, 0xFFB7B1A6) { oval(x + s * 11.4f, y - 11.4f, 4.3f, 4.7f) }; p.fill(0xFFE9B7A8, 0xFFB77F70) { oval(x + s * 11.2f, y - 10.8f, 2.3f, 2.8f) }; for (i in 0..2) lock(p, x + s * (9.4f - i), y - 8.6f - i * 1.4f, -1.571f + s * (.5f - i * .24f), 5.4f, 2.6f, if (i == 1) 0xFFFFFFFF else 0xFFE4E7EE, 0f) }
        // the skull: a broad forehead, cheekbones, a strong jaw
        p.fill(0xFFFFFFFF, 0xFFCFC9BE, 2) { m(x, y - 14.4f); c(x + 8.6f, y - 14.4f, x + 13f, y - 9f, x + 12.6f, y - 1.6f); c(x + 12.6f, y + 3f, x + 10.6f, y + 6.6f, x + 8.4f, y + 10f); c(x + 5.6f, y + 14f, x - 5.6f, y + 14f, x - 8.4f, y + 10f); c(x - 10.6f, y + 6.6f, x - 12.6f, y + 3f, x - 12.6f, y - 1.6f); c(x - 13f, y - 9f, x - 8.6f, y - 14.4f, x, y - 14.4f); z() }
        for (s in floatArrayOf(-1f, 1f)) { p.fill(0x3A8C8372, 0x008C8372) { m(x + s * 5.4f, y + 1.4f); q(x + s * 11.4f, y + 1.6f, x + s * 12f, y - 1.4f); q(x + s * 12f, y + 5f, x + s * 8.4f, y + 9.4f); q(x + s * 8.6f, y + 4.4f, x + s * 5.4f, y + 1.4f); z() }; p.line(0x228C8372, .7f) { m(x + s * 3f, y - 12.4f); q(x + s * 2.4f, y - 9.6f, x + s * 3.2f, y - 7.4f) } }
        // the long bridge of the nose
        p.fill(0xFFFFFFFF, 0xFFE8E3DA) { m(x - 3f, y - 8f); q(x - 3.6f, y - 1f, x - 4.8f, y + 2.2f); l(x + 4.8f, y + 2.2f); q(x + 3.6f, y - 1f, x + 3f, y - 8f); z() }; for (s in floatArrayOf(-1f, 1f)) p.line(0x338C8372, .6f) { m(x + s * 3f, y - 7f); q(x + s * 3.4f, y - 1f, x + s * 4.6f, y + 1.8f) }
        val open = if (laugh) (2.6f + abs(sin(t * 10f)) * 2f) * k + talk * 1.2f else talk * 3.4f
        // the mouth, behind the lips
        if (open > .3f) { p.fill(0xFF5A1418, 0xFF26060A) { m(x - 5.6f, y + 7f); q(x, y + 8.6f, x + 5.6f, y + 7f); q(x + 4.4f, y + 8.6f + open * 1.25f, x, y + 8.8f + open * 1.3f); q(x - 4.4f, y + 8.6f + open * 1.25f, x - 5.6f, y + 7f); z() }; p.fill(0xFFF08A90, 0xFFC95560) { oval(x, y + 7.9f + open * .95f, 2.7f, open * .42f) }
            for (s in floatArrayOf(-1f, 1f)) p.fill(0xFFFFFFFF, 0xFFE8E2D2) { m(x + s * 3.1f, y + 7.6f); l(x + s * 4.5f, y + 7.4f); l(x + s * 3.7f, y + 7.6f + min(open, 2.4f)); z() }; p.fill(0xFFFFD75A) { m(x - 2.6f, y + 7.9f); l(x - 1.4f, y + 8f); l(x - 2f, y + 8f + min(open, 1.6f)); z() } }
        // the muzzle in two cushions, the chin and its beard
        for (i in -2..2) lock(p, x + i * 1.7f, y + 10.6f + open, 1.571f - i * .16f, 8.4f - abs(i) * 1.5f, 3f, if (i % 2 == 0) 0xFFF9FAFC else 0xFFD8DCE4, sin(t * 2 + i) * .06f)
        p.fill(0xFFFFFFFF, 0xFFDDD7CC) { m(x - 4.6f, y + 8.8f + open); q(x, y + 7.4f + open * 1.1f, x + 4.6f, y + 8.8f + open); q(x, y + 13.6f + open, x - 4.6f, y + 8.8f + open); z() }
        for (s in floatArrayOf(-1f, 1f)) { p.fill(0xFFFFFFFF, 0xFFDAD4C8, 2) { oval(x + s * 3.9f, y + 5.3f - (if (laugh) .5f * k else 0f), 5f, 3.7f) }; for (i in 0..2) { p.fill(0xAA6E6658) { oval(x + s * (3f + i * 1.5f), y + 4.9f + (i % 2) * 1.1f, .32f) }; p.line(0xBBFFFFFF, .3f) { m(x + s * (5.4f + i * .4f), y + 4.6f + i * 1.1f); q(x + s * 12f, y + 3.4f + i * 1.8f, x + s * 17.5f, y + 3.6f + i * 2.8f + sin(t * 3 + i) * .4f) } }
            val up = if (laugh) 1.6f * k else if (act == "shades" || talk > 0f) .9f else .5f; p.line(0xFF5C4C44, .7f) { m(x, y + 6.8f); q(x + s * 3f, y + 9.4f, x + s * 7f, y + 7.2f - up) } }
        p.line(0xFF5C4C44, .7f) { m(x, y + 3.6f); l(x, y + 6.9f) }; p.fill(0xFFD98F86, 0xFF8E4A48) { m(x - 4.1f, y + .6f); q(x, y - .8f, x + 4.1f, y + .6f); q(x + 3.6f, y + 3.4f, x, y + 4.3f); q(x - 3.6f, y + 3.4f, x - 4.1f, y + .6f); z() }; for (s in floatArrayOf(-1f, 1f)) p.fill(0xFF3A1A1C) { oval(x + s * 2f, y + 2.2f, .95f, .6f) }; p.fill(0x77FFFFFF) { oval(x - 1f, y + .6f, 1.4f, .4f) }
        // eyes, only seen when the glasses go up or down
        val slip = if (act == "shades") k * 4.2f else if (sleep) 0f else 0f
        if (slip > .5f) for (s in floatArrayOf(-1f, 1f)) { val ex = x + s * 6f; val ey = y - 5.2f; if (blink) p.line(0xFF3A2A20, .9f) { m(ex - 2.4f, ey); q(ex, ey + 1f, ex + 2.4f, ey) } else { p.fill(0xFFFFFFFF) { oval(ex, ey, 2.7f, 2f) }; p.fill(0xFF7FC4F2, 0xFF1D5C94, 2) { oval(ex + .4f, ey, 1.75f) }; p.fill(0xFF06080C) { oval(ex + .4f, ey, .85f) }; p.fill(0xFFFFFFFF) { oval(ex, ey - .7f, .45f) }; p.line(0xFF3A2A20, .8f) { m(ex - 2.8f, ey - .6f); q(ex, ey - 3f, ex + 2.8f, ey - .8f) } } }
        val gy = y - 4.4f + slip; p.line(0xFFD9A62C, .9f) { m(x - 2f, gy - 1.4f); q(x, gy - 2.4f, x + 2f, gy - 1.4f) }
        for (s in floatArrayOf(-1f, 1f)) { p.line(GOLD1, .8f) { m(x + s * 11.2f, gy - 1.6f); l(x + s * 13.4f, gy - 3f) }
            fun lens(o: Float): Shape.() -> Unit = { m(x + s * (1.4f - o), gy - 2.6f - o); q(x + s * 6f, gy - 4.2f - o, x + s * (11.6f + o), gy - 3.2f - o); q(x + s * (12f + o), gy + 1.6f, x + s * 8.8f, gy + 3.4f + o); q(x + s * 4f, gy + 4.2f + o, x + s * (2.2f - o), gy + 1.4f); z() }
            p.fill(GOLD0, GOLD1, 0, lens(.55f)); p.fill(0xFF2B303B, 0xFF030406, 0, lens(0f))
            val g = ((t * .22f + (if (s > 0) .12f else 0f)) % 1f) * 2.4f - .7f; val gx = x + s * 6.5f + (g - .5f) * 9f; if (g in 0f..1f) p.fill(0x55FFFFFF, 0x11FFFFFF) { m(gx - .8f, gy - 2.8f); l(gx + .8f, gy - 2.8f); l(gx - .8f, gy + 2.6f); l(gx - 2.4f, gy + 2.6f); z() }
            p.fill(0x66FFFFFF, 0x0AFFFFFF) { m(x + s * 3f, gy - 2.6f); q(x + s * 6f, gy - 3.6f, x + s * 10f, gy - 2.8f); q(x + s * 6.4f, gy - 1.6f, x + s * 3f, gy - .6f); z() }
            // brows, lifted by a laugh
            val b = if (laugh) 1.4f * k else talk * .8f; p.line(0xFFB9BCC6, 1.7f) { m(x + s * 2.8f, y - 9.2f - b * .4f); q(x + s * 7f, y - 11.4f - b, x + s * 11f, y - 8.8f - b * .3f) }; p.line(0xFFFFFFFF, 1f) { m(x + s * 3f, y - 9.5f - b * .4f); q(x + s * 7f, y - 11.8f - b, x + s * 10.6f, y - 9.2f - b * .3f) } }
        // the forelock
        for (i in -3..3) lock(p, x + i * 2.3f, y - 14f + abs(i) * .5f, -1.571f + i * .3f, 8f - abs(i) * .6f, 4f, if (i % 2 == 0) 0xFFFFFFFF else 0xFFDDE1E9, .25f + sin(t * 1.5f + i) * .05f)
        if (laugh) for (s in floatArrayOf(-1f, 1f)) p.fill(0xFF8FD4FF, 0x558FD4FF) { oval(x + s * 12.6f, y - 1f + (t * 1.4f % 1f) * 5f, .8f, 1.3f) } }

    private fun phone(p: Pen, x: Float, y: Float, tilt: Float, t: Float, e: Float, face: Boolean) { val s = .5f + .5f * e; val w = 7f * s; val h = 14f * s
        fun r(dx: Float, dy: Float): Pair<Float, Float> = (x + dx * cos(tilt) - dy * sin(tilt)) to (y + dx * sin(tilt) + dy * cos(tilt))
        fun quad(a: Float, b: Float): Shape.() -> Unit = { val q = listOf(r(-a, -b), r(a, -b), r(a, b), r(-a, b)); m(q[0].first, q[0].second); for (i in 1..3) l(q[i].first, q[i].second); z() }
        p.fill(0x33FFD65A, 0x00FFD65A, 2) { oval(x, y, w * 1.9f, h * 1.25f) }; p.fill(GOLD2, GOLD2, 0, quad(w * .56f, h * .53f)); p.fill(GOLD0, GOLD1, 0, quad(w * .5f, h * .5f))
        if (face) { p.fill(0xFF14203A, 0xFF05070D, 0, quad(w * .42f, h * .43f)); for (i in 0..3) { val on = ((t * .9f).toInt() % 5) >= i; if (on) { val a = r(if (i % 2 == 0) -w * .3f else -w * .05f, -h * .28f + i * h * .17f); val b = r(if (i % 2 == 0) w * .1f else w * .32f, -h * .28f + i * h * .17f); p.line(if (i % 2 == 0) 0xFF3DDC84 else 0xFFFFD65A, 1f) { m(a.first, a.second); l(b.first, b.second) } } } }
        else { val c = r(-w * .2f, -h * .34f); p.fill(GOLD2) { oval(c.first, c.second, .9f) }; p.fill(0xFF101218) { oval(c.first, c.second, .6f) }; val m0 = r(0f, .6f); p.line(GOLD2, .5f) { m(m0.first - .8f, m0.second + .8f); q(m0.first, m0.second - 1.8f, m0.first + .8f, m0.second + .8f) }; val g = (t * .5f) % 1.6f - .3f; if (g in 0f..1f) { val a = r(-w * .4f + g * w * .5f, -h * .45f); val b = r(-w * .4f + g * w * .5f - 1f, h * .45f); p.line(0x99FFFFFF, .7f) { m(a.first, a.second); l(b.first, b.second) } } } }

    private fun laptop(p: Pen, e: Float, t: Float) { val y = 78f - e * 1.5f; p.fill(GOLD0, GOLD1) { m(37f, y - 15f * e); q(50f, y - 16f * e, 63f, y - 15f * e); l(64.6f, y - .6f); l(35.4f, y - .6f); z() }; p.line(GOLD2, .4f) { m(37f, y - 15f * e); q(50f, y - 16f * e, 63f, y - 15f * e); l(64.6f, y - .6f); l(35.4f, y - .6f); z() }
        p.fill(0x66FFFFFF, 0x00FFFFFF) { m(38f, y - 14f * e); l(48f, y - 14.6f * e); l(40f, y - 1f); l(36.6f, y - 1f); z() }; p.fill(GOLD2, 0xFF5A3A06, 2) { oval(50f, y - 8f * e, 2.7f) }; p.line(0xFFFFF3C4, .7f) { m(50.9f, y - 9f * e); c(49.8f, y - 9.8f * e, 48.4f, y - 8.6f * e, 50f, y - 8f * e); c(51.6f, y - 7.4f * e, 50.2f, y - 6.2f * e, 49.1f, y - 7f * e) }
        p.fill(0xFFE9EBF0, 0xFFA9AFBB) { m(33f, y - .6f); l(67f, y - .6f); l(68f, y + 1.6f); l(32f, y + 1.6f); z() }; p.fill(0x2266C8FF, 0x0066C8FF) { m(37f, y - 15f * e); l(63f, y - 15f * e); l(58f, 40f); l(42f, 40f); z() } }

    private fun cash(p: Pen, x: Float, y: Float, t: Float, e: Float) { for (i in 5 downTo 0) note(p, x + 3f + i * .4f, y + 3f - i * .5f, 9f * e, -1.2f + i * .13f, 1f, 1f) }
    /** A banknote turning in the air: [flip] -1..1 is how it faces. */
    fun note(p: Pen, x: Float, y: Float, w: Float, roll: Float, flip: Float, a: Float) { val h = w * .46f * max(.12f, abs(flip)); val c = cos(roll); val s = sin(roll); val al = (a.coerceIn(0f, 1f) * 255).toLong() shl 24
        fun pt(u: Float, v: Float) = (x + u * w * c - v * h * s) to (y + u * w * s + v * h * c)
        fun q(k: Float): Shape.() -> Unit = { val o = listOf(pt(-k, -k), pt(k, -k), pt(k, k), pt(-k, k)); val bend = h * .35f; m(o[0].first, o[0].second); q(x + s * h * k - s * bend, y - c * h * k + c * bend, o[1].first, o[1].second); l(o[2].first, o[2].second); q(x - s * h * k - s * bend, y + c * h * k + c * bend, o[3].first, o[3].second); z() }
        val f = if (flip > 0) 0x7CC08A else 0x5E9F6E; p.fill(al or 0x2F6B45, al or 0x2F6B45, 0, q(1f)); p.fill(al or (f + 0x141414).toLong(), al or f.toLong(), 0, q(.9f)); if (abs(flip) > .25f) { p.fill(al or 0xDDF0DC, al or 0xBFE0C2, 0) { oval(x, y + c * h * .1f, w * .24f, h * .5f) }; p.line(al or 0x2F6B45, w * .06f) { val d = h * .3f; m(x + w * .08f, y - d * .6f); c(x - w * .06f, y - d * 1.2f, x - w * .12f, y, x, y + c * h * .1f); c(x + w * .12f, y + h * .2f, x + w * .04f, y + d * 1.5f, x - w * .08f, y + d) } } }
    /** A gold coin, turning. */
    fun coin(p: Pen, x: Float, y: Float, r: Float, flip: Float, a: Float) { val al = (a.coerceIn(0f, 1f) * 255).toLong() shl 24; val w = r * max(.14f, abs(flip)); p.fill(al or 0x8A5A0A) { oval(x + r * .1f, y, w, r) }; p.fill(al or 0xFFE9A0, al or 0xD0901C, 2) { oval(x, y, w, r) }; if (abs(flip) > .3f) { p.line(al or 0xA8700F, r * .1f) { oval(x, y, w * .74f, r * .74f) }; p.line(al or 0x8A5A0A, r * .18f) { m(x + w * .28f, y - r * .3f); c(x - w * .1f, y - r * .6f, x - w * .5f, y - r * .15f, x, y); c(x + w * .5f, y + r * .15f, x + w * .1f, y + r * .6f, x - w * .28f, y + r * .3f) } }; p.fill((((a.coerceIn(0f, 1f)) * 150).toLong() shl 24) or 0xFFFFFF) { oval(x - w * .35f, y - r * .4f, w * .2f, r * .16f) } }
    /** A spark with four points. */
    fun spark(p: Pen, x: Float, y: Float, r: Float, a: Float) { val al = (a.coerceIn(0f, 1f) * 255).toLong() shl 24; p.fill(al or 0xFFF6CF, al or 0xFFD65A) { m(x, y - r); q(x, y, x + r, y); q(x, y, x, y + r); q(x, y, x - r, y); q(x, y, x, y - r); z() } }

    private fun throne(p: Pen, k: Float) { val a = (k.coerceIn(0f, 1f) * 255).toLong() shl 24
        p.fill(a or 0xFFE9A0, a or 0xA66F12) { m(29f, 88f); c(24f, 60f, 25f, 34f, 33f, 26f); q(41f, 26f, 50f, 17f); q(59f, 26f, 67f, 26f); c(75f, 34f, 76f, 60f, 71f, 88f); z() }; p.fill(a or 0x8E1230, a or 0x4A0618) { m(32f, 86f); c(28f, 60f, 29f, 38f, 35.6f, 30f); q(43f, 30f, 50f, 22.6f); q(57f, 30f, 64.4f, 30f); c(71f, 38f, 72f, 60f, 68f, 86f); z() }
        for (j in 0..3) for (i in 0..(if (j % 2 == 0) 2 else 3)) { val x = 50f + (i - (if (j % 2 == 0) 1f else 1.5f)) * 9.4f; val y = 36f + j * 9f; p.fill(a or 0xFFE9A0, a or 0xA66F12, 2) { oval(x, y, .9f) } }; p.fill(a or 0xFF5A7A, a or 0x8E1230, 2) { oval(50f, 20.4f, 2f) }
        p.fill(a or 0xA8173C, a or 0x5A0A20) { box(31f, 78f, 38f, 9f, 3f) }; for (s in floatArrayOf(-1f, 1f)) { p.fill(a or 0xFFE9A0, a or 0xA66F12) { box(50f + s * 24f - 4.4f, 71f, 8.8f, 5f, 2.4f) }; p.fill(a or 0xE0A62E, a or 0x8A5A0A) { box(50f + s * 24f - 2.6f, 75f, 5.2f, 17f, 1.4f) }; p.fill(a or 0xFFF3C4, a or 0xC98A17, 2) { oval(50f + s * 24f, 73.4f, 1.9f) } } }
}
