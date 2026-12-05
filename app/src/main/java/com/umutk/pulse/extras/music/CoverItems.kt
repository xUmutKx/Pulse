package com.umutk.pulse.extras.music

import com.umutk.pulse.extras.music.poweramp.displayName
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Region
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Things for the drawn covers, in colour (not silhouettes): instruments drawn like stickers (a guitar, a drum, a microphone, headphones, a cassette,
 * a saxophone, a keyboard, a speaker, a trumpet), sprayed signs, and the graffiti wall (a brick wall with the name sprayed on it as a tag).
 */
internal object CoverItems {
    private const val INK = 0xFF161616.toInt()
    private fun alpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun shade(c: Int, k: Float): Int {
        fun ch(v: Int) = (v * k).toInt().coerceIn(0, 255)
        return 0xFF000000.toInt() or (ch((c shr 16) and 255) shl 16) or (ch((c shr 8) and 255) shl 8) or ch(c and 255)
    }
    private fun fill(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c }
    private fun grad(x0: Float, y0: Float, x1: Float, y1: Float, a: Int, b: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(x0, y0, x1, y1, a, b, Shader.TileMode.CLAMP) }
    private fun line(w: Float, c: Int = INK) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    /** A shape filled with [p] and outlined in ink, as a sticker. */
    private fun shape(c: Canvas, path: Path, p: Paint, s: Float) { c.drawPath(path, p); c.drawPath(path, line(s * .035f)) }

    private val GOLD = intArrayOf(0xFFFFE08A.toInt(), 0xFFD9A421.toInt(), 0xFF9A6B0B.toInt())
    private val SILVER = intArrayOf(0xFFF4F4F4.toInt(), 0xFFB9BEC4.toInt(), 0xFF6E747B.toInt())
    private const val WOOD = 0xFFB9783E.toInt()

    /** The instruments a genre favours first (any may come). */
    private fun kinds(g: CoverArt.Genre) = when (g) {
        CoverArt.Genre.ROCK -> listOf(0, 0, 1, 2, 7)
        CoverArt.Genre.JAZZ -> listOf(5, 8, 2, 6, 1)
        CoverArt.Genre.POP -> listOf(2, 3, 4, 0, 6)
        CoverArt.Genre.ELECTRONIC -> listOf(6, 3, 7, 4, 6)
        CoverArt.Genre.HIPHOP -> listOf(7, 4, 2, 3, 7)
        CoverArt.Genre.CLASSICAL -> listOf(6, 8, 5, 6, 1)
        CoverArt.Genre.OTHER -> listOf(0, 3, 4, 6, 2)
    }

    /** An instrument at (x, y), about [s] from its middle to its edge, in colour; [g] makes the genre's own ones likelier. */
    fun instrument(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random, g: CoverArt.Genre) {
        val k = if (r.nextInt(3) == 0) r.nextInt(9) else kinds(g)[r.nextInt(5)]
        val col = pal[2 + r.nextInt(3)].let { if (lum(it) < .08f) shade(it, 2.5f) else it }
        c.save()
        // a soft shadow under each, so it sits on the cover
        c.drawOval(RectF(x - s * .8f, y + s * .82f, x + s * .8f, y + s * 1.0f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000; maskFilter = BlurMaskFilter(s * .08f, BlurMaskFilter.Blur.NORMAL) })
        when (k) {
            0 -> guitar(c, x, y, s, col)
            1 -> drum(c, x, y, s, col)
            2 -> mic(c, x, y, s)
            3 -> headphones(c, x, y, s, col)
            4 -> cassette(c, x, y, s, col, pal)
            5 -> sax(c, x, y, s)
            6 -> keys(c, x, y, s, col)
            7 -> speaker(c, x, y, s, col)
            else -> trumpet(c, x, y, s)
        }
        c.restore()
    }

    private fun lum(c: Int) = (.2126f * ((c shr 16) and 255) + .7152f * ((c shr 8) and 255) + .0722f * (c and 255)) / 255f

    private fun guitar(c: Canvas, x: Float, y: Float, s: Float, col: Int) {
        c.save(); c.rotate(-35f, x, y)
        // the neck and the head first, the body over them
        val nk = RectF(x - s * .07f, y - s * 1.05f, x + s * .07f, y - s * .2f)
        shape(c, Path().apply { addRect(nk, Path.Direction.CW) }, fill(0xFF5A3A22.toInt()), s)
        for (i in 1..7) c.drawLine(nk.left, nk.top + i * nk.height() / 8, nk.right, nk.top + i * nk.height() / 8, line(s * .01f, 0xFFD8D8D8.toInt()))
        val head = Path().apply { moveTo(x - s * .09f, y - s * 1.05f); lineTo(x - s * .11f, y - s * 1.32f); quadTo(x, y - s * 1.4f, x + s * .11f, y - s * 1.32f); lineTo(x + s * .09f, y - s * 1.05f); close() }
        shape(c, head, fill(shade(col, .8f)), s)
        for (i in 0..2) for (sd in listOf(-1f, 1f)) c.drawCircle(x + sd * s * .14f, y - s * 1.12f - i * s * .08f, s * .03f, fill(SILVER[1]))
        // the body: two rounds and a waist, with a shine
        val body = Path().apply {
            moveTo(x - s * .12f, y - s * .25f)
            cubicTo(x - s * .5f, y - s * .45f, x - s * .62f, y - s * .05f, x - s * .38f, y + s * .12f)
            cubicTo(x - s * .7f, y + s * .35f, x - s * .55f, y + s * .85f, x, y + s * .82f)
            cubicTo(x + s * .55f, y + s * .85f, x + s * .7f, y + s * .35f, x + s * .38f, y + s * .12f)
            cubicTo(x + s * .62f, y - s * .05f, x + s * .5f, y - s * .45f, x + s * .12f, y - s * .25f)
            close()
        }
        shape(c, body, grad(x - s * .6f, y - s * .4f, x + s * .6f, y + s * .8f, shade(col, 1.35f), shade(col, .7f)), s)
        c.drawOval(RectF(x - s * .36f, y + s * .3f, x - s * .04f, y + s * .68f), fill(0xEEFFFFFF.toInt()))   // the pickguard, low on the body
        c.drawOval(RectF(x - s * .36f, y + s * .3f, x - s * .04f, y + s * .68f), line(s * .015f))
        for (py in listOf(.15f, .32f)) c.drawRoundRect(RectF(x - s * .1f, y + s * py, x + s * .1f, y + s * (py + .07f)), s * .02f, s * .02f, fill(INK))
        c.drawRect(x - s * .13f, y + s * .52f, x + s * .13f, y + s * .57f, fill(SILVER[2]))   // the bridge
        for (i in 0..3) c.drawLine(x - s * .045f + i * s * .03f, y - s * 1.05f, x - s * .045f + i * s * .03f, y + s * .55f, line(s * .006f, 0xFFEFEFEF.toInt()))
        for (i in 0..1) c.drawCircle(x + s * .3f, y + s * .45f + i * s * .12f, s * .045f, fill(GOLD[1]))
        c.drawPath(Path().apply { moveTo(x - s * .45f, y - s * .1f); quadTo(x - s * .55f, y + s * .3f, x - s * .35f, y + s * .6f) }, line(s * .05f, 0x55FFFFFF))
        c.restore()
    }

    private fun drum(c: Canvas, x: Float, y: Float, s: Float, col: Int) {
        val w = s * .85f; val top = y - s * .35f; val bot = y + s * .55f; val eh = s * .28f
        // the shell, lit from the left, its lugs, the heads
        val shell = Path().apply { moveTo(x - w, top); lineTo(x - w, bot); arcTo(RectF(x - w, bot - eh / 2, x + w, bot + eh / 2), 180f, -180f); lineTo(x + w, top); close() }
        shape(c, shell, grad(x - w, 0f, x + w, 0f, shade(col, 1.4f), shade(col, .6f)), s)
        for (i in 0..5) { val lx = x - w * .85f + i * w * .34f; c.drawRoundRect(RectF(lx - s * .03f, top + s * .1f, lx + s * .03f, bot - s * .05f), s * .02f, s * .02f, grad(lx - s * .03f, 0f, lx + s * .03f, 0f, SILVER[0], SILVER[2])) }
        c.drawRect(x - w, top + s * .02f, x + w, top + s * .08f, fill(SILVER[1]))
        val head = RectF(x - w, top - eh / 2, x + w, top + eh / 2)
        c.drawOval(head, fill(0xFFF5F1E8.toInt())); c.drawOval(head, line(s * .05f, SILVER[1])); c.drawOval(head, line(s * .02f))
        // two sticks crossed on it
        val st = line(s * .06f, WOOD)
        c.drawLine(x - w * .7f, top - s * .55f, x + w * .4f, top + s * .05f, st); c.drawLine(x + w * .7f, top - s * .55f, x - w * .4f, top + s * .05f, st)
        c.drawCircle(x - w * .7f, top - s * .55f, s * .045f, fill(0xFFE8C9A0.toInt())); c.drawCircle(x + w * .7f, top - s * .55f, s * .045f, fill(0xFFE8C9A0.toInt()))
    }

    private fun mic(c: Canvas, x: Float, y: Float, s: Float) {
        c.save(); c.rotate(20f, x, y)
        // the handle, then the band, then the grille with its mesh and shine
        shape(c, Path().apply { moveTo(x - s * .16f, y - s * .2f); lineTo(x + s * .16f, y - s * .2f); lineTo(x + s * .09f, y + s * .95f); quadTo(x, y + s * 1.0f, x - s * .09f, y + s * .95f); close() }, grad(x - s * .16f, 0f, x + s * .16f, 0f, 0xFF3A3A3A.toInt(), 0xFF0E0E0E.toInt()), s)
        c.drawRoundRect(RectF(x - s * .2f, y - s * .3f, x + s * .2f, y - s * .16f), s * .04f, s * .04f, grad(x - s * .2f, 0f, x + s * .2f, 0f, SILVER[0], SILVER[2]))
        val grille = RectF(x - s * .33f, y - s * 1.0f, x + s * .33f, y - s * .22f)
        val gp = Path().apply { addRoundRect(grille, s * .33f, s * .33f, Path.Direction.CW) }
        shape(c, gp, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x - s * .12f, y - s * .75f, s * .55f, SILVER[0], SILVER[2], Shader.TileMode.CLAMP) }, s)
        c.save(); c.clipPath(gp)
        val m = line(s * .012f, 0x66333333)
        var i = -1f; while (i <= 1f) { c.drawLine(x + i * s * .4f - s * .4f, grille.top, x + i * s * .4f + s * .4f, grille.bottom, m); c.drawLine(x + i * s * .4f + s * .4f, grille.top, x + i * s * .4f - s * .4f, grille.bottom, m); i += .18f }
        c.drawOval(RectF(x - s * .25f, y - s * .95f, x - s * .02f, y - s * .7f), fill(0x88FFFFFF.toInt()))
        c.restore(); c.restore()
    }

    private fun headphones(c: Canvas, x: Float, y: Float, s: Float, col: Int) {
        // the band over the top, the cups with their cushions
        c.drawArc(RectF(x - s * .72f, y - s * .95f, x + s * .72f, y + s * .45f), 195f, 150f, false, line(s * .2f))
        c.drawArc(RectF(x - s * .72f, y - s * .95f, x + s * .72f, y + s * .45f), 195f, 150f, false, line(s * .12f, col))
        for (sd in listOf(-1f, 1f)) {
            val cx = x + sd * s * .66f
            shape(c, Path().apply { addRoundRect(RectF(cx - s * .2f, y - s * .2f, cx + s * .2f, y + s * .55f), s * .14f, s * .14f, Path.Direction.CW) }, grad(cx - s * .2f, 0f, cx + s * .2f, 0f, shade(col, 1.3f), shade(col, .65f)), s)
            c.drawRoundRect(RectF(cx - sd * s * .02f - s * .08f, y - s * .12f, cx - sd * s * .02f + s * .08f, y + s * .47f), s * .08f, s * .08f, fill(0xFF2A2A2A.toInt()))
            c.drawRoundRect(RectF(cx + sd * s * .05f - s * .04f, y - s * .1f, cx + sd * s * .05f + s * .01f, y + s * .2f), s * .03f, s * .03f, fill(0x66FFFFFF))
        }
    }

    private fun cassette(c: Canvas, x: Float, y: Float, s: Float, col: Int, pal: IntArray) {
        c.save(); c.rotate(-12f, x, y)
        val b = RectF(x - s, y - s * .62f, x + s, y + s * .62f)
        shape(c, Path().apply { addRoundRect(b, s * .08f, s * .08f, Path.Direction.CW) }, grad(b.left, b.top, b.right, b.bottom, shade(col, 1.2f), shade(col, .75f)), s)
        // the label with its lines, the window with the two reels
        c.drawRoundRect(RectF(x - s * .85f, y - s * .5f, x + s * .85f, y + s * .18f), s * .04f, s * .04f, fill(0xFFF8F3E6.toInt()))
        c.drawRect(x - s * .85f, y - s * .5f, x + s * .85f, y - s * .38f, fill(pal[3]))
        for (i in 0..1) c.drawLine(x - s * .75f, y - s * .25f + i * s * .1f, x + s * .2f, y - s * .25f + i * s * .1f, line(s * .015f, 0xFF888888.toInt()))
        c.drawRoundRect(RectF(x - s * .5f, y - s * .12f, x + s * .5f, y + s * .12f), s * .12f, s * .12f, fill(0xFF2B2B2B.toInt()))
        for (sd in listOf(-1f, 1f)) { val rx = x + sd * s * .3f; c.drawCircle(rx, y, s * .09f, fill(Color.WHITE)); repeat(6) { i -> val a = i / 6f * 2f * PI.toFloat(); c.drawLine(rx, y, rx + cos(a) * s * .07f, y + sin(a) * s * .07f, line(s * .015f, 0xFF555555.toInt())) } }
        c.drawPath(Path().apply { moveTo(x - s * .55f, y + s * .62f); lineTo(x - s * .45f, y + s * .35f); lineTo(x + s * .45f, y + s * .35f); lineTo(x + s * .55f, y + s * .62f) }, line(s * .02f))
        for (sx in listOf(-.9f, .9f)) for (sy in listOf(-.52f, .52f)) c.drawCircle(x + sx * s, y + sy * s, s * .03f, fill(SILVER[2]))
        c.restore()
    }

    private fun sax(c: Canvas, x: Float, y: Float, s: Float) {
        // the body as a thick curve of gold, the bell, the keys, the mouthpiece
        val body = Path().apply { moveTo(x + s * .15f, y - s * 1.0f); cubicTo(x + s * .05f, y - s * .4f, x - s * .05f, y + s * .2f, x + s * .05f, y + s * .62f); quadTo(x + s * .2f, y + s * .95f, x + s * .5f, y + s * .6f) }
        c.drawPath(body, line(s * .3f)); c.drawPath(body, line(s * .22f, GOLD[1])); c.drawPath(body, line(s * .06f, GOLD[0]).apply { alpha = 170 })
        val bell = RectF(x + s * .32f, y + s * .22f, x + s * .72f, y + s * .62f)
        shape(c, Path().apply { addOval(bell, Path.Direction.CW) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(bell.centerX(), bell.centerY(), s * .2f, GOLD[2], GOLD[0], Shader.TileMode.CLAMP) }, s)
        for (i in 0..5) { val t = i / 6f; c.drawCircle(x + s * (.12f - t * .1f), y - s * .75f + t * s * 1.2f, s * .055f, fill(GOLD[2])); c.drawCircle(x + s * (.12f - t * .1f), y - s * .75f + t * s * 1.2f, s * .03f, fill(GOLD[0])) }
        c.drawLine(x + s * .15f, y - s * 1.0f, x - s * .1f, y - s * 1.15f, line(s * .08f))
    }

    private fun keys(c: Canvas, x: Float, y: Float, s: Float, col: Int) {
        c.save(); c.rotate(-8f, x, y)
        val b = RectF(x - s * 1.05f, y - s * .5f, x + s * 1.05f, y + s * .5f)
        shape(c, Path().apply { addRoundRect(b, s * .08f, s * .08f, Path.Direction.CW) }, grad(0f, b.top, 0f, b.bottom, shade(col, 1.2f), shade(col, .55f)), s)
        // knobs and a little screen, then the keys (white, then the black ones between)
        for (i in 0..4) c.drawCircle(x - s * .85f + i * s * .18f, y - s * .32f, s * .05f, fill(SILVER[1]))
        c.drawRoundRect(RectF(x + s * .25f, y - s * .42f, x + s * .9f, y - s * .2f), s * .03f, s * .03f, fill(0xFF7CFFB2.toInt()))
        val kx = x - s * .95f; val kw = s * 1.9f / 12
        for (i in 0 until 12) { val r = RectF(kx + i * kw, y - s * .12f, kx + (i + 1) * kw, y + s * .42f); c.drawRect(r, fill(Color.WHITE)); c.drawRect(r, line(s * .012f)) }
        for (i in 0 until 11) if (i % 7 != 2 && i % 7 != 6) c.drawRect(kx + (i + .65f) * kw, y - s * .12f, kx + (i + 1.35f) * kw, y + s * .17f, fill(INK))
        c.restore()
    }

    private fun speaker(c: Canvas, x: Float, y: Float, s: Float, col: Int) {
        val b = RectF(x - s * .62f, y - s * .95f, x + s * .62f, y + s * .85f)
        shape(c, Path().apply { addRoundRect(b, s * .07f, s * .07f, Path.Direction.CW) }, grad(b.left, 0f, b.right, 0f, shade(col, 1.25f), shade(col, .6f)), s)
        // the woofer and the tweeter: rings to a dark centre
        fun cone(cx: Float, cy: Float, rr: Float) {
            c.drawCircle(cx, cy, rr, fill(0xFF1E1E1E.toInt())); c.drawCircle(cx, cy, rr, line(s * .02f, SILVER[1]))
            c.drawCircle(cx, cy, rr * .8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx - rr * .2f, cy - rr * .2f, rr, 0xFF6A6A6A.toInt(), 0xFF141414.toInt(), Shader.TileMode.CLAMP) })
            c.drawCircle(cx, cy, rr * .28f, fill(SILVER[2])); c.drawCircle(cx - rr * .08f, cy - rr * .08f, rr * .1f, fill(0x88FFFFFF.toInt()))
        }
        cone(x, y + s * .3f, s * .45f); cone(x, y - s * .55f, s * .22f)
    }

    private fun trumpet(c: Canvas, x: Float, y: Float, s: Float) {
        c.save(); c.rotate(-15f, x, y)
        // the tubes, the three valves, the bell to the right, the mouthpiece to the left
        val tube = line(s * .1f, GOLD[1])
        c.drawRoundRect(RectF(x - s * .55f, y - s * .2f, x + s * .4f, y + s * .3f), s * .25f, s * .25f, line(s * .14f)); c.drawRoundRect(RectF(x - s * .55f, y - s * .2f, x + s * .4f, y + s * .3f), s * .25f, s * .25f, tube)
        c.drawLine(x - s * 1.0f, y - s * .2f, x + s * .6f, y - s * .2f, line(s * .14f)); c.drawLine(x - s * 1.0f, y - s * .2f, x + s * .6f, y - s * .2f, tube)
        for (i in 0..2) { val vx = x - s * .25f + i * s * .22f; c.drawRect(vx - s * .07f, y - s * .5f, vx + s * .07f, y + s * .05f, grad(vx - s * .07f, 0f, vx + s * .07f, 0f, GOLD[0], GOLD[2])); c.drawRect(vx - s * .07f, y - s * .5f, vx + s * .07f, y + s * .05f, line(s * .02f)); c.drawCircle(vx, y - s * .56f, s * .07f, fill(GOLD[0])) }
        shape(c, Path().apply { moveTo(x + s * .55f, y - s * .26f); lineTo(x + s * 1.05f, y - s * .5f); quadTo(x + s * 1.12f, y - s * .2f, x + s * 1.05f, y + s * .1f); lineTo(x + s * .55f, y - s * .14f); close() }, grad(x + s * .55f, 0f, x + s * 1.1f, 0f, GOLD[1], GOLD[0]), s)
        c.drawRoundRect(RectF(x - s * 1.12f, y - s * .26f, x - s * .95f, y - s * .14f), s * .04f, s * .04f, fill(SILVER[1]))
        c.restore()
    }

    // ---- graffiti -----------------------------------------------------------------------------------------------------------------------------------------------

    /** A sprayed sign: a star, a crown, an arrow or a heart, with the soft mist of the can around it. */
    fun spray(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = when (r.nextInt(4)) {
            0 -> Path().apply { for (i in 0 until 10) { val a = i * PI.toFloat() / 5 - PI.toFloat() / 2; val rr = if (i % 2 == 0) s else s * .45f; if (i == 0) moveTo(x + cos(a) * rr, y + sin(a) * rr) else lineTo(x + cos(a) * rr, y + sin(a) * rr) }; close() }
            1 -> Path().apply { moveTo(x - s, y + s * .5f); lineTo(x - s, y - s * .4f); lineTo(x - s * .5f, y); lineTo(x, y - s * .7f); lineTo(x + s * .5f, y); lineTo(x + s, y - s * .4f); lineTo(x + s, y + s * .5f); close() }
            2 -> Path().apply { moveTo(x - s, y + s * .15f); lineTo(x + s * .2f, y + s * .15f); lineTo(x + s * .2f, y + s * .5f); lineTo(x + s, y); lineTo(x + s * .2f, y - s * .5f); lineTo(x + s * .2f, y - s * .15f); lineTo(x - s, y - s * .15f); close() }
            else -> Path().apply { moveTo(x, y + s * .8f); cubicTo(x - s * 1.4f, y - s * .1f, x - s * .6f, y - s * 1.1f, x, y - s * .4f); cubicTo(x + s * .6f, y - s * 1.1f, x + s * 1.4f, y - s * .1f, x, y + s * .8f); close() }
        }
        c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(col, 120); maskFilter = BlurMaskFilter(s * .25f, BlurMaskFilter.Blur.NORMAL) })
        c.drawPath(p, line(s * .16f, Color.WHITE)); c.drawPath(p, fill(col)); c.drawPath(p, line(s * .07f))
    }

    /** Letters as a graffiti tag: each letter tilted and lifted a little, then a 3D side, a black and a white outline, a gradient fill, a shine and drips. */
    fun tag(c: Canvas, text: String, cx: Float, cy: Float, maxW: Float, size: Float, cols: IntArray, r: Random, face: Typeface) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = size; textSkewX = -.15f }
        // the letters one by one, so each can lean and jump
        fun build(sz: Float): Path {
            p.textSize = sz
            val path = Path(); var x = 0f; val m = Matrix()
            for (ch in text) {
                val one = Path(); p.getTextPath(ch.toString(), 0, 1, x, 0f, one)
                val w = p.measureText(ch.toString())
                m.setRotate(r.nextFloat() * 14f - 7f, x + w / 2, -sz * .35f); m.postTranslate(0f, (r.nextFloat() - .5f) * sz * .14f); one.transform(m)
                path.addPath(one); x += w * .92f
            }
            return path
        }
        var sz = size; var path = build(sz); val b = RectF(); path.computeBounds(b, true)
        while (b.width() > maxW && sz > size * .3f) { sz *= .9f; path = build(sz); path.computeBounds(b, true) }
        val m = Matrix().apply { setTranslate(cx - b.centerX(), cy - b.centerY()) }; path.transform(m); path.computeBounds(b, true)
        // the mist of the can behind it
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sz * .5f; color = alpha(cols[2], 110); maskFilter = BlurMaskFilter(sz * .3f, BlurMaskFilter.Blur.NORMAL) })
        // the 3D side, then the outlines (black outside, white inside)
        val depth = (sz * .12f).toInt().coerceAtLeast(3); val side = fill(shade(cols[1], .35f)); val dm = Matrix()
        for (i in depth downTo 1) { dm.setTranslate(i * .6f, i * .8f); val q = Path(path); q.transform(dm); c.drawPath(q, side) }
        c.drawPath(path, line(sz * .16f, INK)); c.drawPath(path, line(sz * .07f, Color.WHITE))
        c.drawPath(path, grad(0f, b.top, 0f, b.bottom, cols[0], cols[1]))
        // a shine across the top of the letters, and a few drips from their bottoms
        c.save(); c.clipPath(path)
        c.drawRect(b.left, b.top, b.right, b.top + b.height() * .3f, fill(0x55FFFFFF))
        c.restore()
        val reg = Region().apply { setPath(path, Region(b.left.toInt() - 2, b.top.toInt() - 2, b.right.toInt() + 2, b.bottom.toInt() + 2)) }
        repeat(4 + r.nextInt(4)) {
            val dx = b.left + r.nextFloat() * b.width()
            var dy = b.bottom.toInt(); while (dy > b.top && !reg.contains(dx.toInt(), dy)) dy--
            if (dy > b.top + b.height() * .5f) {
                val len = sz * (.15f + r.nextFloat() * .5f); val w = sz * (.04f + r.nextFloat() * .04f)
                c.drawRoundRect(RectF(dx - w / 2, dy - w, dx + w / 2, dy + len), w / 2, w / 2, fill(cols[1])); c.drawCircle(dx, dy + len, w * .85f, fill(cols[1]))
            }
        }
    }

    /** The graffiti wall: bricks, grime, sprayed signs and maybe a sticker, the name as a big tag, the artist sprayed small with a stencil. */
    fun wall(t: Track, size: Int, pal: IntArray, r: Random, g: CoverArt.Genre): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888); val c = Canvas(bmp); val s = size.toFloat()
        // the bricks: a brick colour or a painted wall (a dark colour of the palette), each brick a little different, the mortar lighter
        val base = if (r.nextBoolean()) intArrayOf(0xFF9C4A32.toInt(), 0xFF7E3A27.toInt(), 0xFFB05B3B.toInt()).let { it[r.nextInt(3)] } else shade(pal[1].let { if (lum(it) < .05f) 0xFF3A3F4A.toInt() else it }, .9f)
        c.drawColor(0xFFB3ADA3.toInt())   // the mortar
        val bh = s / 13f; val bw = s / 5.5f; val gap = s * .008f
        var row = 0; var yy = 0f
        while (yy < s) {
            var xx = if (row % 2 == 0) 0f else -bw / 2
            while (xx < s) { c.drawRect(xx + gap, yy + gap, xx + bw - gap, yy + bh - gap, fill(shade(base, .82f + r.nextFloat() * .3f))); xx += bw }
            yy += bh; row++
        }
        // grime and old paint
        repeat(10) { c.drawCircle(r.nextFloat() * s, r.nextFloat() * s, s * (.05f + r.nextFloat() * .15f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(if (r.nextBoolean()) Color.BLACK else pal[2 + r.nextInt(3)], 30 + r.nextInt(40)); maskFilter = BlurMaskFilter(s * .06f, BlurMaskFilter.Blur.NORMAL) }) }
        // the signs and maybe an instrument sticker, kept clear of the middle band where the tag goes
        repeat(2 + r.nextInt(3)) { val x = s * (.12f + r.nextFloat() * .76f); val y = if (r.nextBoolean()) s * (.1f + r.nextFloat() * .15f) else s * (.75f + r.nextFloat() * .15f); spray(c, x, y, s * (.05f + r.nextFloat() * .05f), pal[2 + r.nextInt(3)], r) }
        if (r.nextBoolean()) instrument(c, s * (.2f + r.nextFloat() * .6f), s * .82f, s * .1f, pal, r, g)
        val name = (t.album?.takeIf { it.isNotBlank() } ?: t.displayName()).take(16)
        val faces = listOf(Typeface.create("sans-serif-black", Typeface.BOLD), Typeface.create("casual", Typeface.BOLD), Typeface.create("sans-serif-condensed", Typeface.BOLD), Typeface.create("cursive", Typeface.BOLD))
        val cols = intArrayOf(shade(pal[2], 1.3f), pal[3], pal[4]).let { if (r.nextBoolean()) it else intArrayOf(shade(pal[3], 1.3f), pal[2], pal[4]) }
        val text = if (r.nextInt(3) == 0) name else name.uppercase(); val face = faces[r.nextInt(faces.size)]; val cy = s * (.45f + r.nextFloat() * .1f)
        // a long name of two words or more goes on two lines, so the letters stay big
        val words = text.split(' ').filter { it.isNotBlank() }
        if (words.size >= 2 && text.length > 9) {
            val cut = (1 until words.size).minByOrNull { kotlin.math.abs(words.take(it).joinToString(" ").length - words.drop(it).joinToString(" ").length) } ?: 1
            tag(c, words.take(cut).joinToString(" "), s / 2, cy - s * .1f, s * .88f, s * .2f, cols, r, face)
            tag(c, words.drop(cut).joinToString(" "), s / 2, cy + s * .12f, s * .88f, s * .2f, cols, r, face)
        } else tag(c, text, s / 2, cy, s * .88f, s * .22f, cols, r, face)
        val artist = t.shownArtist().take(28)
        if (artist.isNotBlank()) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("monospace", Typeface.BOLD); textSize = s * .04f; color = Color.WHITE; textAlign = Paint.Align.RIGHT; letterSpacing = .15f }
            while (sp.measureText(artist.uppercase()) > s * .8f && sp.textSize > s * .02f) sp.textSize *= .92f
            c.drawText(artist.uppercase(), s * .93f, s * .94f, Paint(sp).apply { color = 0xAA000000.toInt(); maskFilter = BlurMaskFilter(s * .006f, BlurMaskFilter.Blur.NORMAL) })
            c.drawText(artist.uppercase(), s * .93f, s * .94f, sp)
        }
        // a vignette and grain, as a photo of a wall
        val vp = Paint().apply { shader = RadialGradient(s / 2, s / 2, s * .78f, intArrayOf(0, 0, 0x99000000.toInt()), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, s, s, vp)
        val gp = Paint()
        repeat((s * 4).toInt()) { gp.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; gp.alpha = 10 + r.nextInt(20); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, gp) }
        return bmp
    }
}
