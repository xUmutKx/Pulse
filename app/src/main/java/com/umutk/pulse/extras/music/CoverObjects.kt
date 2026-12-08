package com.umutk.pulse.extras.music

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Covers of real things put where they do not belong (abstract, surreal still lifes): a chair standing in a calm sea, a citrus slice
 * for a sun over the dunes, a red balloon tied to a stone, a door standing in a field onto another sky, a stair up to a floating moon,
 * a cactus under a giant moon, fruit halves on a flat-colour grid, a paper plane over the clouds. Flat shapes, soft light, grain.
 */
internal object CoverObjects {
    val KINDS = (32..39).toList()

    fun draw(kind: Int, c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        when (kind) {
            32 -> chairSea(c, s, pal, r)
            33 -> citrusSun(c, s, pal, r)
            34 -> balloonStone(c, s, pal, r)
            35 -> doorField(c, s, pal, r)
            36 -> stairMoon(c, s, pal, r)
            37 -> cactusMoon(c, s, pal, r)
            38 -> fruitGrid(c, s, pal, r)
            else -> paperPlane(c, s, pal, r)
        }
        grain(c, s, r)
        title(c, s, name, artist, r, kind)
    }

    // ---- small helpers ----
    private fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
    private fun alpha(col: Int, a: Int) = (col and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun shade(col: Int, k: Float): Int {
        val rr = ((col shr 16) and 255) * k; val gg = ((col shr 8) and 255) * k; val bb = (col and 255) * k
        return 0xFF000000.toInt() or (rr.toInt().coerceIn(0, 255) shl 16) or (gg.toInt().coerceIn(0, 255) shl 8) or bb.toInt().coerceIn(0, 255)
    }
    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(sh: Int) = ((((a shr sh) and 255) * (1 - t) + ((b shr sh) and 255) * t).toInt().coerceIn(0, 255)) shl sh
        return 0xFF000000.toInt() or ch(16) or ch(8) or ch(0)
    }
    private fun lum(col: Int) = (.2126f * ((col shr 16) and 255) + .7152f * ((col shr 8) and 255) + .0722f * (col and 255)) / 255f
    private fun sky(c: Canvas, s: Float, top: Int, bottom: Int, to: Float = s) = c.drawRect(0f, 0f, s, to, Paint().apply { shader = LinearGradient(0f, 0f, 0f, to, top, bottom, Shader.TileMode.CLAMP) })
    private fun soft(col: Int, blur: Float) = fill(col).apply { maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) }
    private fun grain(c: Canvas, s: Float, r: Random) { val p = Paint(); repeat((s * 3).toInt()) { p.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; p.alpha = 5 + r.nextInt(12); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) } }
    /** Dusk, pastel morning, hot noon, or night: the sky's two colours, picked with the album's own colours now and then. */
    private fun skies(pal: IntArray, r: Random): Pair<Int, Int> = listOf(
        0xFFF7C59F.toInt() to 0xFFEF6F6C.toInt(), 0xFFBDE0FE.toInt() to 0xFFFFE5EC.toInt(), 0xFF0B132B.toInt() to 0xFF3A506B.toInt(),
        0xFFFFD6A5.toInt() to 0xFFFDFFB6.toInt(), 0xFF2D1E2F.toInt() to 0xFFE76F51.toInt(), pal[0] to mix(pal[2], Color.WHITE, .4f),
    )[r.nextInt(6)]

    private fun title(c: Canvas, s: Float, name: String, artist: String, r: Random, kind: Int) {
        if (name.isBlank() && artist.isBlank()) return
        // the ink follows what is under the words (the top or the bottom strip)
        val top = r.nextBoolean()
        val face = listOf(Typeface.create("serif", Typeface.NORMAL), Typeface.create("sans-serif-light", Typeface.NORMAL), Typeface.create("sans-serif-black", Typeface.NORMAL), Typeface.create("serif", Typeface.ITALIC))[(kind + r.nextInt(4)) % 4]
        val y = if (top) s * .11f else s * .91f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = s * .075f; color = Color.WHITE; letterSpacing = .02f; setShadowLayer(s * .012f, 0f, s * .003f, 0x66000000) }
        val w = p.measureText(name); if (w > s * .86f) p.textSize *= s * .86f / w
        c.drawText(name, s * .07f, y, p)
        val a = Paint(p).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); textSize = s * .03f; letterSpacing = .2f; color = 0xE6FFFFFF.toInt() }
        val aw = a.measureText(artist.uppercase()); if (aw > s * .86f) a.textSize *= s * .86f / aw
        c.drawText(artist.uppercase(), s * .07f, y + s * .05f, a)
    }

    // ---- the scenes ----

    private fun chairSea(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val (a, b) = skies(pal, r); val hz = s * (.55f + r.nextFloat() * .1f)
        sky(c, s, a, b, hz)
        c.drawRect(0f, hz, s, s, Paint().apply { shader = LinearGradient(0f, hz, 0f, s, shade(b, .7f), shade(a, .45f), Shader.TileMode.CLAMP) })
        // the sun low on the water, and its broken reflection
        val sun = mix(b, Color.WHITE, .6f); val sx = s * (.25f + r.nextFloat() * .5f)
        c.drawCircle(sx, hz - s * .06f, s * .07f, fill(sun))
        repeat(14) { i -> val y = hz + s * .02f + i * s * .022f; val w = s * (.09f - i * .004f) * (.6f + r.nextFloat() * .6f); c.drawRect(sx - w, y, sx + w, y + s * .006f, fill(alpha(sun, 140 - i * 8))) }
        // the chair, half in the water
        val wood = listOf(0xFF8D5524.toInt(), 0xFFE9E3D5.toInt(), 0xFFC0392B.toInt(), 0xFF2F3E46.toInt())[r.nextInt(4)]
        val cx = s * (if (sx > s / 2) .32f else .66f); val seat = hz + s * .1f; val w = s * .16f
        val leg = fill(wood); val st = s * .014f
        c.drawRect(cx - w / 2, seat, cx + w / 2, seat + st * 1.6f, leg)
        c.drawRect(cx - w / 2, seat - s * .2f, cx - w / 2 + st, seat, leg); c.drawRect(cx + w / 2 - st, seat - s * .2f, cx + w / 2, seat, leg)
        repeat(3) { k -> c.drawRect(cx - w / 2, seat - s * (.06f + k * .05f), cx + w / 2, seat - s * (.06f + k * .05f) + st * .8f, leg) }
        c.drawRect(cx - w / 2, seat, cx - w / 2 + st, seat + s * .06f, leg); c.drawRect(cx + w / 2 - st, seat, cx + w / 2, seat + s * .06f, leg)
        // where it stands in the water: the legs fade under the surface, with rings round them
        c.drawRect(cx - w / 2 - st, seat + s * .045f, cx + w / 2 + st, seat + s * .08f, fill(alpha(shade(b, .6f), 200)))
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .003f; color = alpha(sun, 120) }
        repeat(3) { k -> c.drawOval(RectF(cx - w * (.7f + k * .25f), seat + s * (.05f - k * .006f), cx + w * (.7f + k * .25f), seat + s * (.075f + k * .006f)), ring) }
    }

    private fun citrusSun(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val sand = listOf(0xFFF4A261.toInt(), 0xFFE9C46A.toInt(), 0xFFF2CC8F.toInt(), 0xFFE07A5F.toInt())[r.nextInt(4)]
        sky(c, s, listOf(0xFFFFF1E6.toInt(), 0xFFCDE7F0.toInt(), 0xFFFFD6E0.toInt())[r.nextInt(3)], mix(sand, Color.WHITE, .5f), s * .7f)
        // a citrus slice, standing like a sun
        val fruit = listOf(0xFFFFD60A.toInt() to 0xFFFFF3B0.toInt(), 0xFFFF8C42.toInt() to 0xFFFFD6A5.toInt(), 0xFF8AC926.toInt() to 0xFFE9F5DB.toInt(), 0xFFE63946.toInt() to 0xFFFFC2C7.toInt())[r.nextInt(4)]
        val cx = s * (.35f + r.nextFloat() * .3f); val cy = s * .46f; val R = s * .2f
        c.drawCircle(cx, cy, R, fill(fruit.second))
        c.drawCircle(cx, cy, R * .93f, fill(fruit.first))
        val seg = 8 + r.nextInt(4)
        val pith = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fruit.second; strokeWidth = R * .04f; strokeCap = Paint.Cap.ROUND }
        for (k in 0 until seg) { val t = k * 2f * PI.toFloat() / seg; c.drawLine(cx, cy, cx + cos(t) * R * .88f, cy + sin(t) * R * .88f, pith) }
        c.drawCircle(cx, cy, R * .1f, fill(fruit.second))
        // dunes in front cut the slice
        var y0 = s * .62f
        repeat(3) { k ->
            val col = shade(sand, 1f - k * .12f)
            val path = Path().apply { moveTo(0f, s); lineTo(0f, y0 + s * .04f); cubicTo(s * .3f, y0 - s * (.05f + r.nextFloat() * .06f), s * .6f, y0 + s * .08f, s, y0 - s * .02f); lineTo(s, s); close() }
            c.drawPath(path, fill(col)); y0 += s * .1f
        }
        c.drawOval(RectF(cx - R * .8f, s * .64f, cx + R * .8f, s * .67f), soft(0x33000000, s * .02f))
    }

    private fun balloonStone(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val wall = listOf(0xFFEDE6DB.toInt(), 0xFFB8C0FF.toInt(), 0xFF1D3557.toInt(), 0xFFF1FAEE.toInt(), shade(pal[1], .8f))[r.nextInt(5)]
        c.drawColor(wall)
        val floor = s * .78f
        c.drawRect(0f, floor, s, s, fill(shade(wall, .85f)))
        val stoneX = s * (.4f + r.nextFloat() * .2f)
        // the stone, its shadow on the floor
        c.drawOval(RectF(stoneX - s * .12f, floor - s * .005f, stoneX + s * .14f, floor + s * .03f), soft(0x55000000, s * .015f))
        c.drawPath(Path().apply { moveTo(stoneX - s * .11f, floor + s * .01f); cubicTo(stoneX - s * .13f, floor - s * .09f, stoneX + s * .1f, floor - s * .12f, stoneX + s * .12f, floor + s * .01f); close() },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(stoneX - s * .1f, floor - s * .1f, stoneX + s * .1f, floor, 0xFF9E9E9E.toInt(), 0xFF4A4A4A.toInt(), Shader.TileMode.CLAMP) })
        // the balloon high up, on a string that sways
        val bal = listOf(0xFFE63946.toInt(), 0xFFFFB703.toInt(), 0xFF219EBC.toInt(), pal[2])[r.nextInt(4)]
        val bx = stoneX + s * (r.nextFloat() - .5f) * .3f; val by = s * .3f; val br = s * .11f
        val str = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .0025f; color = 0xFF333333.toInt() }
        c.drawPath(Path().apply { moveTo(bx, by + br * 1.25f); cubicTo(bx - s * .06f, by + s * .25f, stoneX + s * .07f, floor - s * .25f, stoneX, floor - s * .08f) }, str)
        c.drawOval(RectF(bx - br, by - br * 1.2f, bx + br, by + br * 1.2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(bx - br * .35f, by - br * .45f, br * 1.6f, mix(bal, Color.WHITE, .35f), shade(bal, .65f), Shader.TileMode.CLAMP) })
        c.drawPath(Path().apply { moveTo(bx - br * .12f, by + br * 1.28f); lineTo(bx + br * .12f, by + br * 1.28f); lineTo(bx, by + br * 1.18f); close() }, fill(shade(bal, .6f)))
        c.drawOval(RectF(bx - br * .55f, by - br * .8f, bx - br * .25f, by - br * .3f), fill(0x55FFFFFF))
    }

    private fun doorField(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val (a, b) = skies(pal, r); val hz = s * .64f
        sky(c, s, a, b, hz)
        val grass = listOf(0xFF6A994E.toInt(), 0xFFA7C957.toInt(), 0xFFDDA15E.toInt(), 0xFF588157.toInt())[r.nextInt(4)]
        c.drawRect(0f, hz, s, s, Paint().apply { shader = LinearGradient(0f, hz, 0f, s, grass, shade(grass, .6f), Shader.TileMode.CLAMP) })
        // a door frame standing alone, open onto another sky
        val dw = s * .2f; val dh = s * .38f; val dx = s * (.35f + r.nextFloat() * .3f); val foot = hz + s * .14f
        val (a2, b2) = skies(pal, Random(r.nextInt())).let { if (it.first == a) (0xFF0B132B.toInt() to 0xFF5BC0BE.toInt()) else it }
        c.drawRect(dx - dw / 2, foot - dh, dx + dw / 2, foot, Paint().apply { shader = LinearGradient(0f, foot - dh, 0f, foot, a2, b2, Shader.TileMode.CLAMP) })
        if (lum(a2) < .3f) repeat(25) { c.drawCircle(dx - dw / 2 + r.nextFloat() * dw, foot - dh + r.nextFloat() * dh * .7f, s * .002f, fill(0xCCFFFFFF.toInt())) }
        else c.drawCircle(dx + dw * .15f, foot - dh * .7f, dw * .18f, fill(mix(b2, Color.WHITE, .7f)))
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .014f; color = 0xFFF5F0E6.toInt() }
        c.drawRect(dx - dw / 2, foot - dh, dx + dw / 2, foot, frame)
        // the door itself, swung open
        c.drawPath(Path().apply { moveTo(dx + dw / 2, foot - dh); lineTo(dx + dw * .95f, foot - dh * 1.04f); lineTo(dx + dw * .95f, foot + s * .01f); lineTo(dx + dw / 2, foot); close() }, fill(listOf(0xFFC1121F.toInt(), 0xFF1D3557.toInt(), 0xFFF4A261.toInt())[r.nextInt(3)]))
        c.drawOval(RectF(dx - dw * .7f, foot - s * .01f, dx + dw * 1.1f, foot + s * .03f), soft(0x44000000, s * .015f))
    }

    private fun stairMoon(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val bg = listOf(0xFF14213D.toInt(), 0xFF2B2D42.toInt(), 0xFF3D405B.toInt(), shade(pal[0], .4f), 0xFFF2E9E4.toInt())[r.nextInt(5)]
        c.drawColor(bg)
        val dark = lum(bg) < .4f
        if (dark) repeat(80) { c.drawCircle(r.nextFloat() * s, r.nextFloat() * s * .7f, s * (.001f + r.nextFloat() * .002f), fill(alpha(Color.WHITE, 80 + r.nextInt(150)))) }
        val moon = if (dark) 0xFFF6F1D1.toInt() else listOf(0xFFE63946.toInt(), 0xFFF4A261.toInt(), pal[2])[r.nextInt(3)]
        val mx = s * (.55f + r.nextFloat() * .15f); val my = s * .27f; val mr = s * .13f
        c.drawCircle(mx, my, mr * 1.6f, soft(alpha(moon, 60), s * .06f)); c.drawCircle(mx, my, mr, fill(moon))
        // a white stair climbing out of nothing and stopping short of it
        val stepCol = if (dark) 0xFFEDEDE9.toInt() else 0xFF2B2D42.toInt()
        val steps = 9 + r.nextInt(4); val sw = s * .05f; val sh = s * .045f
        var x = s * .12f; var y = s * .92f
        for (k in 0 until steps) {
            c.drawRect(x, y - sh, x + sw * 1.6f, y, fill(stepCol))
            c.drawRect(x, y, x + sw * 1.6f, y + sh * .35f, fill(shade(stepCol, .7f)))
            x += sw; y -= sh
            if (y < my + mr * 1.3f || x > mx - mr) break
        }
        c.drawRect(0f, s * .965f, s, s, fill(shade(bg, .7f)))
    }

    private fun cactusMoon(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val (a, b) = listOf(0xFFFFB4A2.toInt() to 0xFFE5989B.toInt(), 0xFF22223B.toInt() to 0xFF4A4E69.toInt(), 0xFFFFCDB2.toInt() to 0xFFB5838D.toInt(), pal[0] to pal[1])[r.nextInt(4)]
        sky(c, s, a, b)
        val mr = s * (.28f + r.nextFloat() * .08f)
        c.drawCircle(s / 2, s * .48f, mr, fill(mix(b, Color.WHITE, .7f)))
        repeat(6) { c.drawCircle(s / 2 + (r.nextFloat() - .5f) * mr, s * .48f + (r.nextFloat() - .5f) * mr, mr * (.05f + r.nextFloat() * .1f), fill(0x14000000)) }
        val ground = s * .8f
        c.drawRect(0f, ground, s, s, fill(shade(b, .55f)))
        // a cactus in a clay pot, its arms raised against the moon
        val green = listOf(0xFF2D6A4F.toInt(), 0xFF40916C.toInt(), 0xFF1B4332.toInt())[r.nextInt(3)]
        val px = s / 2 + (r.nextFloat() - .5f) * s * .1f
        val g = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = green; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = s * .08f }
        c.drawLine(px, ground - s * .08f, px, ground - s * .45f, g)
        g.strokeWidth = s * .05f
        c.drawPath(Path().apply { moveTo(px, ground - s * .22f); lineTo(px - s * .12f, ground - s * .22f); lineTo(px - s * .12f, ground - s * .36f) }, g.apply { strokeJoin = Paint.Join.ROUND })
        c.drawPath(Path().apply { moveTo(px, ground - s * .3f); lineTo(px + s * .11f, ground - s * .3f); lineTo(px + s * .11f, ground - s * .4f) }, g)
        val pot = listOf(0xFFBC6C25.toInt(), 0xFFE76F51.toInt(), 0xFFF1FAEE.toInt())[r.nextInt(3)]
        c.drawPath(Path().apply { moveTo(px - s * .1f, ground - s * .1f); lineTo(px + s * .1f, ground - s * .1f); lineTo(px + s * .075f, ground + s * .03f); lineTo(px - s * .075f, ground + s * .03f); close() }, fill(pot))
        c.drawRect(px - s * .11f, ground - s * .12f, px + s * .11f, ground - s * .09f, fill(shade(pot, .85f)))
        if (r.nextBoolean()) c.drawCircle(px, ground - s * .49f, s * .025f, fill(listOf(0xFFFF4D6D.toInt(), 0xFFFFD166.toInt())[r.nextInt(2)]))
    }

    private fun fruitGrid(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val tiles = listOf(0xFFFFADAD.toInt(), 0xFFFFD6A5.toInt(), 0xFFFDFFB6.toInt(), 0xFFCAFFBF.toInt(), 0xFF9BF6FF.toInt(), 0xFFA0C4FF.toInt(), 0xFFBDB2FF.toInt(), 0xFF1D1D1D.toInt())
        val n = 2 + r.nextInt(2); val cell = s / n
        for (i in 0 until n) for (j in 0 until n) {
            val bg = tiles[r.nextInt(tiles.size)]
            c.drawRect(i * cell, j * cell, (i + 1) * cell, (j + 1) * cell, fill(bg))
            val cx = (i + .5f) * cell; val cy = (j + .5f) * cell; val R = cell * .3f
            c.drawOval(RectF(cx - R * .9f, cy + R * .85f, cx + R * 1.1f, cy + R * 1.1f), soft(0x33000000, cell * .03f))
            when (r.nextInt(4)) {
                0 -> { // half a peach
                    c.drawCircle(cx, cy, R, fill(0xFFFFB085.toInt())); c.drawCircle(cx, cy, R * .82f, fill(0xFFFFD29D.toInt())); c.drawOval(RectF(cx - R * .25f, cy - R * .32f, cx + R * .25f, cy + R * .32f), fill(0xFF8C4A2F.toInt())) }
                1 -> { // half an avocado
                    c.drawOval(RectF(cx - R * .8f, cy - R, cx + R * .8f, cy + R), fill(0xFF2D6A4F.toInt())); c.drawOval(RectF(cx - R * .68f, cy - R * .86f, cx + R * .68f, cy + R * .86f), fill(0xFFD8F3A0.toInt())); c.drawCircle(cx, cy + R * .15f, R * .35f, fill(0xFF7F4F24.toInt())) }
                2 -> { // a watermelon wedge
                    c.drawArc(RectF(cx - R, cy - R, cx + R, cy + R), 200f, 140f, true, fill(0xFF2D6A4F.toInt())); c.drawArc(RectF(cx - R * .88f, cy - R * .88f, cx + R * .88f, cy + R * .88f), 200f, 140f, true, fill(0xFFEF476F.toInt()))
                    repeat(5) { k -> val t = Math.toRadians(215.0 + k * 22).toFloat(); c.drawCircle(cx + cos(t) * R * .55f, cy + sin(t) * R * .55f, R * .04f, fill(0xFF111111.toInt())) } }
                else -> { // a cherry pair
                    val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = R * .07f; color = 0xFF386641.toInt() }
                    c.drawPath(Path().apply { moveTo(cx - R * .4f, cy + R * .2f); quadTo(cx, cy - R * .7f, cx + R * .1f, cy - R * .9f); moveTo(cx + R * .45f, cy + R * .3f); quadTo(cx + R * .3f, cy - R * .4f, cx + R * .1f, cy - R * .9f) }, st)
                    listOf(cx - R * .4f to cy + R * .45f, cx + R * .45f to cy + R * .55f).forEach { (x, y) -> c.drawCircle(x, y, R * .3f, fill(0xFFC1121F.toInt())); c.drawCircle(x - R * .1f, y - R * .1f, R * .07f, fill(0x88FFFFFF.toInt())) } }
            }
        }
    }

    private fun paperPlane(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val (a, b) = skies(pal, r)
        sky(c, s, a, b)
        // clouds in soft layers
        repeat(4) { k ->
            val y = s * (.55f + k * .12f); val col = alpha(mix(b, Color.WHITE, .5f + k * .12f), 230)
            var x = -s * .1f
            while (x < s * 1.1f) { val rad = s * (.06f + r.nextFloat() * .06f); c.drawCircle(x, y, rad, fill(col)); x += rad * 1.2f }
            c.drawRect(0f, y, s, s, fill(col))
        }
        // a folded paper plane, its dotted path behind it
        val px = s * (.55f + r.nextFloat() * .2f); val py = s * (.3f + r.nextFloat() * .1f); val k = s * .09f
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .004f; color = 0xAAFFFFFF.toInt(); pathEffect = android.graphics.DashPathEffect(floatArrayOf(s * .012f, s * .014f), 0f) }
        c.drawPath(Path().apply { moveTo(s * .05f, s * .55f); cubicTo(s * .2f, s * .2f, px - s * .3f, py + s * .3f, px - k, py + k * .2f) }, dot)
        val paper = if (r.nextInt(3) == 0) 0xFFF1C40F.toInt() else Color.WHITE
        c.drawPath(Path().apply { moveTo(px - k, py + k * .3f); lineTo(px + k * 1.2f, py - k * .6f); lineTo(px - k * .1f, py + k * .45f); close() }, fill(paper))
        c.drawPath(Path().apply { moveTo(px - k * .1f, py + k * .45f); lineTo(px + k * 1.2f, py - k * .6f); lineTo(px + k * .05f, py + k * .9f); close() }, fill(shade(paper, .78f)))
    }
}
