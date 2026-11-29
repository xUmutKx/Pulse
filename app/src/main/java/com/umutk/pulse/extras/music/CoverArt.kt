package com.umutk.pulse.extras.music

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Covers made by the app for songs that have none: drawn in code (no pictures stored), in three layers: a background, about ten things drawn over it
 * (each from a family of its own, every one shaped, sized, turned and coloured anew), and the title. The genre of the song (its tag, else words of its name)
 * chooses the palette and the families: jazz has notes, smoke, piano keys and vinyl; rock has bolts, flames, stars, splatters and torn tape; pop has hearts,
 * sparkles, bubbles, confetti and little faces; electronic has grids, waves, triangles and equalizer bars; hip-hop has spray tags and drips.
 * The same song gives the same cover; a new [variant] gives another.
 */
object CoverArt {
    enum class Genre { JAZZ, ROCK, POP, ELECTRONIC, HIPHOP, CLASSICAL, OTHER }

    fun genreOf(t: Track): Genre {
        val s = listOfNotNull(t.genre, t.title, t.album, t.artist).joinToString(" ").lowercase()
        return when {
            listOf("jazz", "blues", "swing", "soul", "bossa").any { it in s } -> Genre.JAZZ
            listOf("rock", "metal", "punk", "grunge", "indie", "alternative").any { it in s } -> Genre.ROCK
            listOf("hip hop", "hip-hop", "rap", "trap", "drill", "arabesk").any { it in s } -> Genre.HIPHOP
            listOf("edm", "electro", "house", "techno", "trance", "dance", "dubstep", "synth", "lofi", "lo-fi").any { it in s } -> Genre.ELECTRONIC
            listOf("classical", "klasik", "symphony", "piano", "orchestra", "sonata", "concerto").any { it in s } -> Genre.CLASSICAL
            listOf("pop", "k-pop", "kpop", "remix", "love", "aşk").any { it in s } -> Genre.POP
            else -> Genre.values()[((t.artist ?: t.title ?: t.path).hashCode() and 0x7fffffff) % 6]
        }
    }

    private val palettes = mapOf(
        Genre.JAZZ to listOf(intArrayOf(0xFF1B2A41.toInt(), 0xFFC9A227.toInt(), 0xFF8C2F39.toInt(), 0xFFF2E8CF.toInt(), 0xFF3A506B.toInt()),
            intArrayOf(0xFF0B0C10.toInt(), 0xFFB08D57.toInt(), 0xFF5C3D2E.toInt(), 0xFFE8D5B5.toInt(), 0xFF2E4057.toInt())),
        Genre.ROCK to listOf(intArrayOf(0xFF111111.toInt(), 0xFFE63946.toInt(), 0xFFF1FAEE.toInt(), 0xFFFFB703.toInt(), 0xFF555555.toInt()),
            intArrayOf(0xFF1A0E0E.toInt(), 0xFFFF5400.toInt(), 0xFFFFD60A.toInt(), 0xFFEEEEEE.toInt(), 0xFF6A040F.toInt())),
        Genre.POP to listOf(intArrayOf(0xFFFFC8DD.toInt(), 0xFFCDB4DB.toInt(), 0xFFBDE0FE.toInt(), 0xFFFF4D8D.toInt(), 0xFF7B2CBF.toInt()),
            intArrayOf(0xFFFFF3B0.toInt(), 0xFFFF6B6B.toInt(), 0xFF4ECDC4.toInt(), 0xFFFF9F1C.toInt(), 0xFF5F0F40.toInt())),
        Genre.ELECTRONIC to listOf(intArrayOf(0xFF0D0221.toInt(), 0xFF00F5D4.toInt(), 0xFFF15BB5.toInt(), 0xFF9B5DE5.toInt(), 0xFFFEE440.toInt()),
            intArrayOf(0xFF03071E.toInt(), 0xFF00BBF9.toInt(), 0xFF7209B7.toInt(), 0xFFF72585.toInt(), 0xFF4CC9F0.toInt())),
        Genre.HIPHOP to listOf(intArrayOf(0xFF2B2D42.toInt(), 0xFFFFD100.toInt(), 0xFFEF233C.toInt(), 0xFF8D99AE.toInt(), 0xFFEDF2F4.toInt()),
            intArrayOf(0xFF1D1D1D.toInt(), 0xFF38B000.toInt(), 0xFFFF7B00.toInt(), 0xFF9D4EDD.toInt(), 0xFFF8F9FA.toInt())),
        Genre.CLASSICAL to listOf(intArrayOf(0xFFF4F1DE.toInt(), 0xFF3D405B.toInt(), 0xFF81B29A.toInt(), 0xFFE07A5F.toInt(), 0xFFF2CC8F.toInt()),
            intArrayOf(0xFF22223B.toInt(), 0xFFC9ADA7.toInt(), 0xFFF2E9E4.toInt(), 0xFF9A8C98.toInt(), 0xFF4A4E69.toInt())),
        Genre.OTHER to listOf(intArrayOf(0xFF264653.toInt(), 0xFF2A9D8F.toInt(), 0xFFE9C46A.toInt(), 0xFFF4A261.toInt(), 0xFFE76F51.toInt())),
    )

    /** The families of the things drawn over the background, for each genre (the first ones are the genre's own, the last ones shared). */
    private val motifs = mapOf(
        Genre.JAZZ to listOf(::note, ::smoke, ::keys, ::vinyl, ::star4, ::ring, ::brush),
        Genre.ROCK to listOf(::bolt, ::flame, ::star5, ::splat, ::tape, ::checker, ::pick),
        Genre.POP to listOf(::heart, ::sparkle, ::bubble, ::confetti, ::face, ::blob, ::star5),
        Genre.ELECTRONIC to listOf(::bars, ::wave, ::triangle, ::grid, ::ring, ::cross, ::sparkle),
        Genre.HIPHOP to listOf(::tag, ::drip, ::splat, ::crown, ::star5, ::arrow, ::bolt),
        Genre.CLASSICAL to listOf(::note, ::laurel, ::ring, ::keys, ::star4, ::brush, ::wave),
        Genre.OTHER to listOf(::blob, ::ring, ::triangle, ::sparkle, ::wave, ::star4, ::arrow),
    )

    /** The cover of [t], [size] pixels square. [variant] 0 is the song's own; another number gives another cover of the same kind. */
    fun make(t: Track, size: Int = 512, variant: Int = 0): Bitmap {
        val seed = ((t.artist.orEmpty() + "|" + (t.album ?: t.title).orEmpty()).hashCode().toLong() shl 8) + variant
        val r = Random(seed)
        val g = genreOf(t)
        val pal = palettes.getValue(g).let { it[r.nextInt(it.size)] }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        // layer 1: the background
        background(c, s, pal, r)
        // layer 2: about ten things, from the genre's families (the same family may come back, never the same way)
        val fam = motifs.getValue(g)
        val n = 8 + r.nextInt(5)
        repeat(n) {
            val f = fam[r.nextInt(fam.size)]
            val x = r.nextFloat() * s; val y = r.nextFloat() * s
            val sz = s * (0.06f + r.nextFloat() * 0.22f)
            val col = pal[1 + r.nextInt(pal.size - 1)]
            c.save(); c.rotate(r.nextFloat() * 360f - 180f, x, y)
            f(c, x, y, sz, col, r)
            c.restore()
        }
        // layer 3: the name of the song (or the album) and the artist, in one of a few styles
        title(c, s, (t.album?.takeIf { it.isNotBlank() } ?: t.title ?: t.path.substringAfterLast('/').substringBeforeLast('.')), t.artist.orEmpty(), pal, r, g)
        return bmp
    }

    // ---- the background ----------------------------------------------------------------------------------------------------------------------------------------

    private fun background(c: Canvas, s: Float, pal: IntArray, r: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (r.nextInt(8)) {
            0 -> { p.shader = LinearGradient(0f, 0f, s, s, pal[0], pal[4], Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s, s, p) }
            1 -> { p.shader = RadialGradient(s * r.nextFloat(), s * r.nextFloat(), s, pal[3], pal[0], Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s, s, p) }
            2 -> { c.drawColor(pal[0]); p.color = pal[4]; val w = s / (6 + r.nextInt(10)); var x = 0f; while (x < s) { c.drawRect(x, 0f, x + w / 2, s, p); x += w } }
            3 -> { c.drawColor(pal[0]); p.color = pal[4]; val step = s / (10 + r.nextInt(14)); var y = step / 2; var row = 0
                while (y < s) { var x = if (row % 2 == 0) step / 2 else step; while (x < s) { c.drawCircle(x, y, step * (0.15f + y / s * 0.3f), p); x += step }; y += step; row++ } }
            4 -> { c.drawColor(pal[0]); for (i in 0 until 14) { p.color = pal[1 + i % 4]; p.alpha = 70; val a = i * 2f * PI.toFloat() / 14
                val path = Path().apply { moveTo(s / 2, s / 2); lineTo(s / 2 + cos(a) * s, s / 2 + sin(a) * s); lineTo(s / 2 + cos(a + .2f) * s, s / 2 + sin(a + .2f) * s); close() }; c.drawPath(path, p) } }
            5 -> { c.drawColor(pal[3]); p.color = pal[0]; p.style = Paint.Style.STROKE; p.strokeWidth = s / 60; var y = 0f; val amp = s / 30
                while (y < s + amp) { val path = Path().apply { moveTo(0f, y); var x = 0f; while (x <= s) { lineTo(x, y + sin(x / s * 8f * PI.toFloat()) * amp); x += s / 40 } }; c.drawPath(path, p); y += s / 14 } }
            6 -> { c.drawColor(pal[0]); p.color = pal[4]; val n = 3 + r.nextInt(4); repeat(n) { p.alpha = 90; c.drawCircle(r.nextFloat() * s, r.nextFloat() * s, s * (.2f + r.nextFloat() * .4f), p) } }
            else -> { c.drawColor(pal[0]); p.color = pal[4]; val step = s / (4 + r.nextInt(5)); for (i in 0..8) for (j in 0..8) if ((i + j) % 2 == 0) { p.alpha = 60; c.drawRect(i * step, j * step, i * step + step, j * step + step, p) } }
        }
        // a fine grain over every background
        p.shader = null; p.style = Paint.Style.FILL; p.color = 0xFFFFFFFF.toInt()
        repeat((s * 2).toInt()) { p.alpha = 8 + r.nextInt(18); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) }
    }

    // ---- the families of things drawn over it (each a few lines, every size, turn and colour new) ----------------------------------------------------------------

    private fun paint(col: Int, fill: Boolean = true, w: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = if (fill) Paint.Style.FILL else Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    private fun note(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col); c.drawOval(RectF(x - s * .3f, y, x + s * .1f, y + s * .28f), p)
        val q = paint(col, false, s * .08f); c.drawLine(x + s * .08f, y + s * .12f, x + s * .08f, y - s * .7f, q)
        if (r.nextBoolean()) c.drawLine(x + s * .08f, y - s * .7f, x + s * .4f, y - s * .5f, q)
    }
    private fun smoke(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col, false, s * .05f).apply { alpha = 140 }
        val path = Path().apply { moveTo(x, y + s); for (i in 1..6) { val t = i / 6f; quadTo(x + (if (i % 2 == 0) s else -s) * .4f, y + s - t * s * 1.6f + s * .2f, x + (r.nextFloat() - .5f) * s * .3f, y + s - t * s * 1.6f) } }
        c.drawPath(path, p)
    }
    private fun keys(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val w = s * 1.6f; val h = s * .6f; c.drawRect(x - w / 2, y - h / 2, x + w / 2, y + h / 2, paint(0xFFF8F8F2.toInt()))
        val k = w / 8; val p = paint(0xFF111111.toInt())
        for (i in 0 until 8) { c.drawLine(x - w / 2 + i * k, y - h / 2, x - w / 2 + i * k, y + h / 2, paint(0xFF333333.toInt(), false, 2f)); if (i % 7 != 2 && i % 7 != 6 && i < 7) c.drawRect(x - w / 2 + i * k + k * .65f, y - h / 2, x - w / 2 + i * k + k * 1.35f, y + h * .1f, p) }
    }
    private fun vinyl(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        c.drawCircle(x, y, s, paint(0xFF0E0E0E.toInt())); val g = paint(0xFF2A2A2A.toInt(), false, 1.5f)
        var rr = s * .95f; while (rr > s * .4f) { c.drawCircle(x, y, rr, g); rr -= s * .07f }
        c.drawCircle(x, y, s * .33f, paint(col)); c.drawCircle(x, y, s * .05f, paint(0xFF0E0E0E.toInt()))
    }
    private fun star(c: Canvas, x: Float, y: Float, s: Float, col: Int, pts: Int, inner: Float, fill: Boolean) {
        val path = Path(); for (i in 0 until pts * 2) { val a = i * PI.toFloat() / pts - PI.toFloat() / 2; val rr = if (i % 2 == 0) s else s * inner
            if (i == 0) path.moveTo(x + cos(a) * rr, y + sin(a) * rr) else path.lineTo(x + cos(a) * rr, y + sin(a) * rr) }
        path.close(); c.drawPath(path, paint(col, fill, s * .08f))
    }
    private fun star4(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = star(c, x, y, s * .6f, col, 4, .25f, true)
    private fun star5(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = star(c, x, y, s * .6f, col, 5, .45f, r.nextInt(3) != 0)
    private fun sparkle(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { star(c, x, y, s * .5f, col, 4, .15f, true); star(c, x + s * .5f, y - s * .4f, s * .18f, col, 4, .2f, true) }
    private fun ring(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawCircle(x, y, s * .6f, paint(col, false, s * (.05f + r.nextFloat() * .12f))) }
    private fun brush(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col, false, s * .22f).apply { alpha = 200 }
        c.drawPath(Path().apply { moveTo(x - s, y); cubicTo(x - s * .3f, y - s * .5f, x + s * .3f, y + s * .5f, x + s, y - s * .1f) }, p)
    }
    private fun bolt(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val path = Path().apply { moveTo(x + s * .1f, y - s); lineTo(x - s * .35f, y + s * .1f); lineTo(x + s * .05f, y + s * .1f); lineTo(x - s * .15f, y + s); lineTo(x + s * .4f, y - s * .2f); lineTo(x, y - s * .2f); close() }
        c.drawPath(path, paint(col)); c.drawPath(path, paint(0xFF111111.toInt(), false, s * .04f))
    }
    private fun flame(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        fun f(sc: Float, cc: Int) { val path = Path().apply { moveTo(x, y + s * sc); cubicTo(x - s * sc, y + s * .3f * sc, x - s * .3f * sc, y - s * .4f * sc, x, y - s * sc)
            cubicTo(x + s * .1f * sc, y - s * .3f * sc, x + s * .9f * sc, y, x, y + s * sc); close() }; c.drawPath(path, paint(cc)) }
        f(1f, col); f(.6f, 0xFFFFD60A.toInt())
    }
    private fun splat(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col); c.drawCircle(x, y, s * .4f, p)
        repeat(9) { val a = r.nextFloat() * 2f * PI.toFloat(); val d = s * (.4f + r.nextFloat() * .6f); c.drawCircle(x + cos(a) * d, y + sin(a) * d, s * (.04f + r.nextFloat() * .12f), p) }
    }
    private fun tape(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(0xFFF5F0E1.toInt()).apply { alpha = 220 }; val w = s * 1.8f; val h = s * .35f
        val path = Path().apply { moveTo(x - w / 2, y - h / 2); var xx = x - w / 2; while (xx < x + w / 2) { xx += w / 12; lineTo(xx, y - h / 2 + (if (r.nextBoolean()) 3f else -3f)) }
            lineTo(x + w / 2, y + h / 2); var x2 = x + w / 2; while (x2 > x - w / 2) { x2 -= w / 12; lineTo(x2, y + h / 2 + (if (r.nextBoolean()) 3f else -3f)) }; close() }
        c.drawPath(path, p)
    }
    private fun checker(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { val k = s / 4; for (i in 0 until 4) for (j in 0 until 4) c.drawRect(x - s / 2 + i * k, y - s / 2 + j * k, x - s / 2 + i * k + k, y - s / 2 + j * k + k, paint(if ((i + j) % 2 == 0) col else 0xFF111111.toInt())) }
    private fun pick(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val path = Path().apply { moveTo(x, y + s * .6f); cubicTo(x - s * .7f, y - s * .1f, x - s * .5f, y - s * .6f, x, y - s * .55f); cubicTo(x + s * .5f, y - s * .6f, x + s * .7f, y - s * .1f, x, y + s * .6f); close() }
        c.drawPath(path, paint(col)); c.drawPath(path, paint(0x55000000, false, s * .05f))
    }
    private fun heart(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val path = Path().apply { moveTo(x, y + s * .5f); cubicTo(x - s * .9f, y - s * .1f, x - s * .4f, y - s * .8f, x, y - s * .3f); cubicTo(x + s * .4f, y - s * .8f, x + s * .9f, y - s * .1f, x, y + s * .5f); close() }
        c.drawPath(path, paint(col, r.nextInt(4) != 0, s * .07f))
    }
    private fun bubble(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawCircle(x, y, s * .5f, paint(col).apply { alpha = 120 }); c.drawCircle(x - s * .18f, y - s * .18f, s * .1f, paint(0xCCFFFFFF.toInt())) }
    private fun confetti(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { repeat(7) { val p = paint(col); c.drawRect(x + (r.nextFloat() - .5f) * s * 2, y + (r.nextFloat() - .5f) * s * 2, x + (r.nextFloat() - .5f) * s * 2 + s * .12f, y + (r.nextFloat() - .5f) * s * 2 + s * .05f, p) } }
    private fun face(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        c.drawCircle(x, y, s * .5f, paint(col)); val k = paint(0xFF1A1A1A.toInt())
        c.drawCircle(x - s * .17f, y - s * .1f, s * .06f, k); c.drawCircle(x + s * .17f, y - s * .1f, s * .06f, k)
        c.drawArc(RectF(x - s * .25f, y - s * .15f, x + s * .25f, y + s * .3f), 20f, 140f, false, paint(0xFF1A1A1A.toInt(), false, s * .05f))
    }
    private fun blob(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val n = 7; val path = Path(); val rs = FloatArray(n) { s * (.4f + r.nextFloat() * .35f) }
        for (i in 0..n) { val a = i * 2f * PI.toFloat() / n; val rr = rs[i % n]; val px = x + cos(a) * rr; val py = y + sin(a) * rr
            if (i == 0) path.moveTo(px, py) else { val am = (i - .5f) * 2f * PI.toFloat() / n; path.quadTo(x + cos(am) * rr * 1.15f, y + sin(am) * rr * 1.15f, px, py) } }
        c.drawPath(path, paint(col).apply { alpha = 200 })
    }
    private fun bars(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { val w = s / 6; for (i in 0 until 6) { val h = s * (.2f + r.nextFloat() * .9f); c.drawRect(x - s / 2 + i * w, y + s / 2 - h, x - s / 2 + i * w + w * .7f, y + s / 2, paint(col)) } }
    private fun wave(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val path = Path().apply { moveTo(x - s, y); var t = -s; while (t <= s) { lineTo(x + t, y + sin(t / s * 3f * PI.toFloat()) * s * .25f); t += s / 20 } }
        c.drawPath(path, paint(col, false, s * .06f))
    }
    private fun triangle(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawPath(Path().apply { moveTo(x, y - s * .6f); lineTo(x + s * .55f, y + s * .4f); lineTo(x - s * .55f, y + s * .4f); close() }, paint(col, r.nextBoolean(), s * .07f)) }
    private fun grid(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { val p = paint(col, false, 2f).apply { alpha = 160 }; val k = s / 4; for (i in 0..4) { c.drawLine(x - s / 2 + i * k, y - s / 2, x - s / 2 + i * k, y + s / 2, p); c.drawLine(x - s / 2, y - s / 2 + i * k, x + s / 2, y - s / 2 + i * k, p) } }
    private fun cross(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { val p = paint(col, false, s * .1f); c.drawLine(x - s * .3f, y, x + s * .3f, y, p); c.drawLine(x, y - s * .3f, x, y + s * .3f, p) }
    private fun tag(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        // a spray tag: a few bold letters with a thick outline and a drop shadow, as a wall would have it
        val txt = listOf("YO", "HEY", "OK", "FLY", "WAVE", "BOOM", "ZAP", "VIBE", "LOUD", "WOW").let { it[r.nextInt(it.size)] }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = s * .7f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC); textAlign = Paint.Align.CENTER; textSkewX = -.25f }
        p.color = 0x99000000.toInt(); c.drawText(txt, x + s * .05f, y + s * .05f, p)
        p.color = col; c.drawText(txt, x, y, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = s * .05f; p.color = 0xFF111111.toInt(); c.drawText(txt, x, y, p)
    }
    private fun drip(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col); c.drawRect(x - s * .6f, y - s * .2f, x + s * .6f, y, p)
        repeat(4) { val dx = x - s * .5f + r.nextFloat() * s; val len = s * (.2f + r.nextFloat() * .7f); c.drawRect(dx - s * .04f, y, dx + s * .04f, y + len, p); c.drawCircle(dx, y + len, s * .06f, p) }
    }
    private fun crown(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        c.drawPath(Path().apply { moveTo(x - s * .5f, y + s * .3f); lineTo(x - s * .5f, y - s * .2f); lineTo(x - s * .25f, y + s * .05f); lineTo(x, y - s * .35f); lineTo(x + s * .25f, y + s * .05f); lineTo(x + s * .5f, y - s * .2f); lineTo(x + s * .5f, y + s * .3f); close() }, paint(col))
    }
    private fun arrow(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { val p = paint(col, false, s * .09f); c.drawLine(x - s * .5f, y, x + s * .5f, y, p); c.drawLine(x + s * .5f, y, x + s * .25f, y - s * .25f, p); c.drawLine(x + s * .5f, y, x + s * .25f, y + s * .25f, p) }
    private fun laurel(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) {
        val p = paint(col); for (i in 0 until 6) { val a = PI.toFloat() * (.6f + i * .14f); val px = x + cos(a) * s * .5f; val py = y + sin(a) * s * .5f
            c.save(); c.rotate(a * 180f / PI.toFloat(), px, py); c.drawOval(RectF(px - s * .12f, py - s * .05f, px + s * .12f, py + s * .05f), p); c.restore() }
    }

    // ---- the title ----------------------------------------------------------------------------------------------------------------------------------------------

    private fun title(c: Canvas, s: Float, name: String, artist: String, pal: IntArray, r: Random, g: Genre) {
        val style = r.nextInt(4)
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = when (g) { Genre.CLASSICAL, Genre.JAZZ -> Typeface.create(Typeface.SERIF, Typeface.BOLD); Genre.ELECTRONIC -> Typeface.MONOSPACE; else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
            textSize = s * .1f; color = pal[3]; textAlign = Paint.Align.LEFT
        }
        val text = name.take(28).let { if (r.nextInt(3) == 0) it.uppercase() else it }
        while (big.measureText(text) > s * .86f && big.textSize > s * .045f) big.textSize *= .92f
        val x = s * .07f; val y = if (style % 2 == 0) s * .88f else s * .16f
        if (style >= 2) { val band = Paint().apply { color = pal[0]; alpha = 190 }; c.drawRect(0f, y - big.textSize * 1.2f, s, y + big.textSize * (if (artist.isBlank()) .5f else 1.4f), band) }
        val shadow = Paint(big).apply { color = 0x88000000.toInt() }
        c.drawText(text, x + s * .006f, y + s * .006f, shadow); c.drawText(text, x, y, big)
        if (artist.isNotBlank()) { val small = Paint(big).apply { textSize = big.textSize * .55f; color = pal[3]; alpha = 220; typeface = Typeface.create(big.typeface, Typeface.NORMAL) }
            c.drawText(artist.take(36), x, y + big.textSize * .95f, small) }
    }
}
