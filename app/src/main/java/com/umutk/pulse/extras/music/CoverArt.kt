package com.umutk.pulse.extras.music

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
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Covers made by the app for songs that have none, drawn in code (nothing stored), in three layers:
 * - a background: a gradient with a pattern over it (soft glows, halftone, sunburst, waves, mosaic, rings, stripes, mesh) and a vignette;
 * - a picture: one large centrepiece in the middle (a glossy 3D ball, an extruded star or heart, a record, a 3D note, a bolt...), with a shadow or a glow,
 *   and three to five smaller things around it, from the song's genre;
 * - the title, in one of many type styles.
 * The genre (its tag, else words of its name) chooses the palette and the shapes. The same song gives the same cover; each [variant] is drawn anew
 * (palette, layout, background, centrepiece and type all change).
 */
object CoverArt {
    enum class Genre { JAZZ, ROCK, POP, ELECTRONIC, HIPHOP, CLASSICAL, OTHER }

    /** Choices made by hand in the cover window (null leaves each to chance). */
    class Pick(val genre: Genre? = null, val background: Int? = null, val layout: Int? = null, val title: Boolean = true)

    fun genreOf(t: Track): Genre {
        val s = listOfNotNull(t.genre, t.title, t.album, t.artist).joinToString(" ").lowercase()
        return when {
            listOf("jazz", "blues", "swing", "soul", "bossa").any { it in s } -> Genre.JAZZ
            listOf("rock", "metal", "punk", "grunge", "indie", "alternative").any { it in s } -> Genre.ROCK
            listOf("hip hop", "hip-hop", "rap", "trap", "drill").any { it in s } -> Genre.HIPHOP
            listOf("edm", "electro", "house", "techno", "trance", "dance", "dubstep", "synth", "lofi", "lo-fi").any { it in s } -> Genre.ELECTRONIC
            listOf("classical", "klasik", "symphony", "piano", "orchestra", "sonata", "concerto").any { it in s } -> Genre.CLASSICAL
            listOf("pop", "k-pop", "kpop", "remix", "love", "aşk").any { it in s } -> Genre.POP
            else -> Genre.values()[((t.artist ?: t.title ?: t.path).hashCode() and 0x7fffffff) % 6]
        }
    }

    // five colours each: the background's two, then three for the things drawn on it
    private val palettes = mapOf(
        Genre.JAZZ to listOf(c(0x1B2A41, 0x0B1320, 0xC9A227, 0x8C2F39, 0xF2E8CF), c(0x2B1D14, 0x0E0907, 0xE0B15A, 0xB5523B, 0xF5E6C8), c(0x102A43, 0x061523, 0x3DA5D9, 0xEAC435, 0xF7F7F2)),
        Genre.ROCK to listOf(c(0x1A1A1A, 0x050505, 0xE63946, 0xFFB703, 0xF1FAEE), c(0x2B0A0A, 0x0A0202, 0xFF5400, 0xFFD60A, 0xEEEEEE), c(0x14213D, 0x05080F, 0xFCA311, 0xE5E5E5, 0xD62828)),
        Genre.POP to listOf(c(0xFFC8DD, 0xBDE0FE, 0xFF4D8D, 0x7B2CBF, 0xFFFFFF), c(0xFFF3B0, 0xFFB5A7, 0xFF6B6B, 0x4ECDC4, 0x5F0F40), c(0xCDB4DB, 0xA2D2FF, 0xFF006E, 0xFFBE0B, 0xFFFFFF)),
        Genre.ELECTRONIC to listOf(c(0x0D0221, 0x240046, 0x00F5D4, 0xF15BB5, 0xFEE440), c(0x03071E, 0x10002B, 0x00BBF9, 0xF72585, 0x4CC9F0), c(0x001219, 0x005F73, 0x94D2BD, 0xEE9B00, 0xE9D8A6)),
        Genre.HIPHOP to listOf(c(0x2B2D42, 0x14151F, 0xFFD100, 0xEF233C, 0xEDF2F4), c(0x1D1D1D, 0x0A0A0A, 0x38B000, 0xFF7B00, 0xF8F9FA), c(0x3C096C, 0x10002B, 0xFF9E00, 0x00F5D4, 0xFFFFFF)),
        Genre.CLASSICAL to listOf(c(0xF4F1DE, 0xE0D9C5, 0x3D405B, 0xE07A5F, 0x81B29A), c(0x22223B, 0x0F0F1C, 0xC9ADA7, 0xF2E9E4, 0x9A8C98), c(0x283618, 0x111806, 0xDDA15E, 0xFEFAE0, 0xBC6C25)),
        Genre.OTHER to listOf(c(0x264653, 0x10232A, 0xE9C46A, 0xF4A261, 0xE76F51), c(0x3A0CA3, 0x160440, 0x4CC9F0, 0xF72585, 0xFFFFFF)),
    )
    private fun c(vararg v: Int) = IntArray(v.size) { 0xFF000000.toInt() or v[it] }

    private val heroes = mapOf(
        Genre.JAZZ to listOf(::heroVinyl, ::heroNote3d, ::heroBall, ::heroRing3d),
        Genre.ROCK to listOf(::heroBolt3d, ::heroStar3d, ::heroFlame, ::heroVinyl),
        Genre.POP to listOf(::heroHeart3d, ::heroBall, ::heroStar3d, ::heroBlob),
        Genre.ELECTRONIC to listOf(::heroCube, ::heroRing3d, ::heroPyramid, ::heroBlob),
        Genre.HIPHOP to listOf(::heroLetters, ::heroCrown3d, ::heroBolt3d, ::heroVinyl),
        Genre.CLASSICAL to listOf(::heroNote3d, ::heroRing3d, ::heroVinyl, ::heroStar3d),
        Genre.OTHER to listOf(::heroBlob, ::heroCube, ::heroBall, ::heroStar3d),
    )
    private val accents = mapOf(
        Genre.JAZZ to listOf(::note, ::sparkle, ::ring, ::dots),
        Genre.ROCK to listOf(::sparkle, ::splat, ::star, ::slash),
        Genre.POP to listOf(::heart, ::sparkle, ::bubble, ::dots),
        Genre.ELECTRONIC to listOf(::bars, ::ring, ::sparkle, ::slash),
        Genre.HIPHOP to listOf(::star, ::splat, ::drip, ::sparkle),
        Genre.CLASSICAL to listOf(::note, ::ring, ::sparkle, ::dots),
        Genre.OTHER to listOf(::sparkle, ::ring, ::dots, ::bubble),
    )

    /** The cover of [t], [size] pixels square. [variant] 0 is the song's own; any other number draws another. [pick] fixes some choices. */
    fun make(t: Track, size: Int = 512, variant: Int = 0, pick: Pick? = null): Bitmap {
        val base = (t.artist.orEmpty() + "|" + (t.album ?: t.title).orEmpty()).hashCode().toLong()
        // a new variant is a new random stream, so nothing of the last cover carries over
        val r = Random(base * 1_000_003L + variant * 7_919L + 17)
        val g = pick?.genre ?: genreOf(t)
        val pal = palettes.getValue(g).let { it[r.nextInt(it.size)] }.let { p -> if (r.nextBoolean()) p else intArrayOf(p[0], p[1], p[3], p[2], p[4]) }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val s = size.toFloat()
        background(cv, s, pal, r, pick?.background ?: r.nextInt(9))
        val layout = pick?.layout ?: r.nextInt(3)
        // the centrepiece: large and in the middle (a little off it in the layouts that leave room for the title)
        val cx = s / 2 + (if (layout == 2) (r.nextFloat() - .5f) * s * .12f else 0f)
        val cy = s * (if (layout == 1) .42f else .46f)
        val hs = s * (.24f + r.nextFloat() * .08f)
        // its glow behind it, then the thing itself with a soft shadow
        glow(cv, cx, cy, hs * 1.5f, pal[2 + r.nextInt(3)])
        heroes.getValue(g).let { it[r.nextInt(it.size)] }(cv, cx, cy, hs, pal, r)
        // three to five small things around it, kept off the middle
        val acc = accents.getValue(g)
        repeat(3 + r.nextInt(3)) { i ->
            val a = (i / 5f + r.nextFloat() * .15f) * 2f * PI.toFloat() + r.nextFloat()
            val d = hs * (1.35f + r.nextFloat() * .45f)
            val x = (cx + cos(a) * d).coerceIn(s * .08f, s * .92f); val y = (cy + sin(a) * d).coerceIn(s * .08f, s * (if (pick?.title == false) .9f else .66f))
            cv.save(); cv.rotate(r.nextFloat() * 60f - 30f, x, y)
            acc[r.nextInt(acc.size)](cv, x, y, s * (.04f + r.nextFloat() * .05f), pal[2 + r.nextInt(3)], r)
            cv.restore()
        }
        if (pick?.title != false) title(cv, s, t, pal, r, layout)
        return bmp
    }

    // ---- the background -------------------------------------------------------------------------------------------------------------------------------------------

    private fun background(c: Canvas, s: Float, pal: IntArray, r: Random, kind: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ang = r.nextFloat() * 2f * PI.toFloat()
        p.shader = LinearGradient(s / 2 - cos(ang) * s, s / 2 - sin(ang) * s, s / 2 + cos(ang) * s, s / 2 + sin(ang) * s, pal[0], pal[1], Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s, s, p); p.shader = null
        val acc = pal[2 + r.nextInt(3)]
        when (kind) {
            0 -> repeat(5) { p.shader = RadialGradient(r.nextFloat() * s, r.nextFloat() * s, s * (.25f + r.nextFloat() * .35f), alpha(pal[2 + it % 3], 110), 0, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s, s, p) }
            1 -> { p.color = alpha(acc, 60); val step = s / 26; for (i in 0..26) for (j in 0..26) { val rr = step * .48f * (j / 26f); if (rr > .5f) c.drawCircle(i * step + (j % 2) * step / 2, j * step, rr, p) } }
            2 -> { val n = 18; for (i in 0 until n) { p.color = alpha(if (i % 2 == 0) acc else pal[1], 45); val a0 = i * 2f * PI.toFloat() / n
                c.drawPath(Path().apply { moveTo(s / 2, s * .45f); lineTo(s / 2 + cos(a0) * s * 1.5f, s * .45f + sin(a0) * s * 1.5f); lineTo(s / 2 + cos(a0 + PI.toFloat() / n) * s * 1.5f, s * .45f + sin(a0 + PI.toFloat() / n) * s * 1.5f); close() }, p) } }
            3 -> { p.style = Paint.Style.STROKE; p.strokeWidth = s / 140; var y = -s * .1f; var k = 0
                while (y < s * 1.1f) { p.color = alpha(if (k % 3 == 0) acc else pal[4], 70); c.drawPath(Path().apply { moveTo(0f, y); var x = 0f; while (x <= s) { lineTo(x, y + sin(x / s * 5f * PI.toFloat() + k * .5f) * s * .03f); x += s / 60 } }, p); y += s / 22; k++ } }
            4 -> { val n = 7; val k = s / n; for (i in 0..n) for (j in 0..n) { p.color = alpha(listOf(pal[0], pal[1], acc)[r.nextInt(3)], 90 + r.nextInt(90)); val x = i * k; val y = j * k
                c.drawPath(Path().apply { if ((i + j) % 2 == 0) { moveTo(x, y); lineTo(x + k, y); lineTo(x, y + k) } else { moveTo(x + k, y); lineTo(x + k, y + k); lineTo(x, y + k) }; close() }, p) } }
            5 -> { p.style = Paint.Style.STROKE; for (i in 1..14) { p.color = alpha(if (i % 2 == 0) acc else pal[4], 40); p.strokeWidth = s / 60; c.drawCircle(s / 2, s * .45f, i * s / 18, p) } }
            6 -> { c.save(); c.rotate(-30f, s / 2, s / 2); p.color = alpha(acc, 55); var x = -s; while (x < s * 2) { c.drawRect(x, -s, x + s / 30, s * 2, p); x += s / 12 }; c.restore() }
            7 -> { p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = alpha(pal[4], 50); val pts = List(40) { Pair(r.nextFloat() * s, r.nextFloat() * s) }
                pts.forEach { a -> pts.sortedBy { b -> (a.first - b.first) * (a.first - b.first) + (a.second - b.second) * (a.second - b.second) }.take(4).forEach { b -> c.drawLine(a.first, a.second, b.first, b.second, p) } }
                p.style = Paint.Style.FILL; p.color = alpha(acc, 120); pts.forEach { c.drawCircle(it.first, it.second, s / 160, p) } }
            else -> { p.shader = SweepGradient(s / 2, s / 2, intArrayOf(alpha(acc, 0), alpha(acc, 90), alpha(pal[2], 0), alpha(pal[3], 80), alpha(acc, 0)), null); c.drawRect(0f, 0f, s, s, p) }
        }
        // grain and a vignette over every background
        p.shader = null; p.style = Paint.Style.FILL
        repeat((s * 3).toInt()) { p.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; p.alpha = 6 + r.nextInt(14); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) }
        p.shader = RadialGradient(s / 2, s / 2, s * .75f, intArrayOf(0, 0, 0x99000000.toInt()), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s, s, p)
    }

    private fun lum(c: Int): Float { fun ch(v: Int) = (v / 255f).let { if (it <= .03928f) it / 12.92f else Math.pow(((it + .055f) / 1.055f).toDouble(), 2.4).toFloat() }
        return .2126f * ch((c shr 16) and 255) + .7152f * ch((c shr 8) and 255) + .0722f * ch(c and 255) }
    private fun contrast(a: Int, b: Int): Float { val x = lum(a); val y = lum(b); return (maxOf(x, y) + .05f) / (minOf(x, y) + .05f) }
    private fun alpha(col: Int, a: Int) = (col and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun shade(col: Int, k: Float): Int {
        val rr = ((col shr 16) and 255) * k; val gg = ((col shr 8) and 255) * k; val bb = (col and 255) * k
        return 0xFF000000.toInt() or (rr.toInt().coerceIn(0, 255) shl 16) or (gg.toInt().coerceIn(0, 255) shl 8) or bb.toInt().coerceIn(0, 255)
    }
    private fun glow(c: Canvas, x: Float, y: Float, rad: Float, col: Int) {
        c.drawCircle(x, y, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, y, rad, alpha(col, 150), alpha(col, 0), Shader.TileMode.CLAMP) })
    }
    private fun shadowPaint(col: Int, s: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; setShadowLayer(s * .08f, s * .03f, s * .06f, 0x88000000.toInt()) }

    /** A shape drawn in 3D: the same outline pushed back several times in a darker shade (its depth), then its face with a gradient and a light edge. */
    private fun extrude(c: Canvas, path: Path, s: Float, col: Int, r: Random) {
        val depth = (s * (.10f + r.nextFloat() * .08f)).toInt().coerceAtLeast(4)
        val dx = if (r.nextBoolean()) .6f else -.6f
        val side = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade(col, .45f) }
        val m = Matrix()
        for (i in depth downTo 1) { m.setTranslate(i * dx, i * .8f); val q = Path(path); q.transform(m); c.drawPath(q, side) }
        val b = RectF(); path.computeBounds(b, true)
        val face = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(b.left, b.top, b.right, b.bottom, shade(col, 1.3f), shade(col, .85f), Shader.TileMode.CLAMP) }
        c.drawPath(path, face)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .02f; color = 0x55FFFFFF })
    }

    // ---- the centrepieces ---------------------------------------------------------------------------------------------------------------------------------------

    private fun heroBall(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        val col = pal[2 + r.nextInt(3)]
        c.drawOval(RectF(x - s * .8f, y + s * .85f, x + s * .8f, y + s * 1.05f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000; maskFilter = BlurMaskFilter(s * .1f, BlurMaskFilter.Blur.NORMAL) })
        c.drawCircle(x, y, s * .85f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x - s * .3f, y - s * .35f, s * 1.3f, intArrayOf(shade(col, 1.6f), col, shade(col, .35f)), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP) })
        c.drawOval(RectF(x - s * .45f, y - s * .62f, x + s * .05f, y - s * .3f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF; maskFilter = BlurMaskFilter(s * .05f, BlurMaskFilter.Blur.NORMAL) })
        if (r.nextBoolean()) c.drawOval(RectF(x - s * 1.25f, y - s * .2f, x + s * 1.25f, y + s * .2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .07f; color = alpha(pal[4], 200) })
    }
    private fun heroVinyl(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        c.drawCircle(x, y, s, shadowPaint(0xFF0B0B0B.toInt(), s))
        c.drawCircle(x, y, s, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = SweepGradient(x, y, intArrayOf(0xFF111111.toInt(), 0xFF3A3A3A.toInt(), 0xFF111111.toInt(), 0xFF333333.toInt(), 0xFF111111.toInt()), null) })
        val g = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = 0x33FFFFFF }
        var rr = s * .95f; while (rr > s * .42f) { c.drawCircle(x, y, rr, g); rr -= s * .045f }
        c.drawCircle(x, y, s * .36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, y, s * .36f, pal[2], pal[3], Shader.TileMode.CLAMP) })
        c.drawCircle(x, y, s * .05f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B0B0B.toInt() })
    }
    private fun star(cx: Float, cy: Float, s: Float, pts: Int, inner: Float) = Path().apply {
        for (i in 0 until pts * 2) { val a = i * PI.toFloat() / pts - PI.toFloat() / 2; val rr = if (i % 2 == 0) s else s * inner
            if (i == 0) moveTo(cx + cos(a) * rr, cy + sin(a) * rr) else lineTo(cx + cos(a) * rr, cy + sin(a) * rr) }; close() }
    private fun heroStar3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) = extrude(c, star(x, y, s, 5 + r.nextInt(2) * 3, .45f), s, pal[2 + r.nextInt(3)], r)
    private fun heartPath(x: Float, y: Float, s: Float) = Path().apply { moveTo(x, y + s * .75f); cubicTo(x - s * 1.4f, y - s * .1f, x - s * .6f, y - s * 1.1f, x, y - s * .4f); cubicTo(x + s * .6f, y - s * 1.1f, x + s * 1.4f, y - s * .1f, x, y + s * .75f); close() }
    private fun heroHeart3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) = extrude(c, heartPath(x, y, s), s, pal[2 + r.nextInt(3)], r)
    private fun heroBolt3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) = extrude(c, Path().apply {
        moveTo(x + s * .15f, y - s); lineTo(x - s * .55f, y + s * .15f); lineTo(x + s * .02f, y + s * .15f); lineTo(x - s * .25f, y + s); lineTo(x + s * .6f, y - s * .25f); lineTo(x, y - s * .25f); close() }, s, pal[2 + r.nextInt(3)], r)
    private fun heroCrown3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) = extrude(c, Path().apply {
        moveTo(x - s * .85f, y + s * .5f); lineTo(x - s * .85f, y - s * .35f); lineTo(x - s * .4f, y + s * .05f); lineTo(x, y - s * .6f); lineTo(x + s * .4f, y + s * .05f); lineTo(x + s * .85f, y - s * .35f); lineTo(x + s * .85f, y + s * .5f); close() }, s, pal[2 + r.nextInt(3)], r)
    private fun heroNote3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) = extrude(c, Path().apply {
        addOval(RectF(x - s * .75f, y + s * .25f, x - s * .05f, y + s * .8f), Path.Direction.CW); addOval(RectF(x + s * .05f, y + s * .05f, x + s * .75f, y + s * .6f), Path.Direction.CW)
        addRect(x - s * .17f, y - s * .8f, x - s * .05f, y + s * .55f, Path.Direction.CW); addRect(x + s * .63f, y - s * 1f, x + s * .75f, y + s * .35f, Path.Direction.CW)
        moveTo(x - s * .17f, y - s * .8f); lineTo(x + s * .75f, y - s * 1f); lineTo(x + s * .75f, y - s * .72f); lineTo(x - s * .17f, y - s * .52f); close() }, s, pal[2 + r.nextInt(3)], r)
    private fun heroRing3d(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        val col = pal[2 + r.nextInt(3)]
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .28f; shader = SweepGradient(x, y, intArrayOf(shade(col, 1.5f), shade(col, .5f), col, shade(col, 1.5f)), null); setShadowLayer(s * .08f, 0f, s * .06f, 0x88000000.toInt()) }
        c.drawCircle(x, y, s * .75f, p)
        c.drawCircle(x, y, s * .75f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .03f; color = 0x66FFFFFF })
    }
    private fun heroCube(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        // an isometric cube: three faces in three shades
        val col = pal[2 + r.nextInt(3)]; val k = s * .85f; val h = k * .58f
        fun face(col: Int, vararg pts: Float) = c.drawPath(Path().apply { moveTo(pts[0], pts[1]); var i = 2; while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }; close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        face(shade(col, 1.25f), x, y - k, x + k, y - k + h, x, y - k + 2 * h, x - k, y - k + h)
        face(shade(col, .8f), x - k, y - k + h, x, y - k + 2 * h, x, y + k * .95f, x - k, y + k * .95f - h)
        face(shade(col, .55f), x + k, y - k + h, x, y - k + 2 * h, x, y + k * .95f, x + k, y + k * .95f - h)
    }
    private fun heroPyramid(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        val col = pal[2 + r.nextInt(3)]
        c.drawPath(Path().apply { moveTo(x, y - s); lineTo(x - s, y + s * .7f); lineTo(x, y + s * .9f); close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade(col, 1.2f) })
        c.drawPath(Path().apply { moveTo(x, y - s); lineTo(x + s, y + s * .7f); lineTo(x, y + s * .9f); close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade(col, .6f) })
    }
    private fun heroFlame(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        fun f(k: Float, col: Int) { val q = Path().apply { moveTo(x, y + s * k); cubicTo(x - s * 1.1f * k, y + s * .3f * k, x - s * .2f * k, y - s * .5f * k, x + s * .1f * k, y - s * 1.1f * k)
            cubicTo(x + s * .3f * k, y - s * .3f * k, x + s * 1.1f * k, y, x, y + s * k); close() }
            c.drawPath(q, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(x, y - s * k, x, y + s * k, shade(col, 1.4f), col, Shader.TileMode.CLAMP); setShadowLayer(s * .1f, 0f, 0f, alpha(col, 200)) }) }
        f(1f, pal[2]); f(.62f, pal[3]); f(.3f, 0xFFFFF3B0.toInt())
    }
    private fun heroBlob(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        val n = 8; val rs = FloatArray(n) { s * (.7f + r.nextFloat() * .35f) }; val path = Path()
        for (i in 0..n) { val a = i * 2f * PI.toFloat() / n; val rr = rs[i % n]
            if (i == 0) path.moveTo(x + cos(a) * rr, y + sin(a) * rr) else { val am = (i - .5f) * 2f * PI.toFloat() / n; path.quadTo(x + cos(am) * rr * 1.2f, y + sin(am) * rr * 1.2f, x + cos(a) * rr, y + sin(a) * rr) } }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(x - s, y - s, x + s, y + s, pal[2], pal[3], Shader.TileMode.CLAMP); setShadowLayer(s * .1f, s * .03f, s * .07f, 0x77000000) })
        c.drawOval(RectF(x - s * .5f, y - s * .55f, x - s * .05f, y - s * .3f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF; maskFilter = BlurMaskFilter(s * .05f, BlurMaskFilter.Blur.NORMAL) })
    }
    private fun heroLetters(c: Canvas, x: Float, y: Float, s: Float, pal: IntArray, r: Random) {
        // bubble letters (the two first letters of a word of the cover's own) with a deep 3D side, a thick outline and a light
        val word = listOf("YO", "UP", "GO", "OK", "HI", "NO", "WE").let { it[r.nextInt(it.size)] }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = s * 1.3f; typeface = Typeface.create("sans-serif-black", Typeface.BOLD); textAlign = Paint.Align.CENTER; textSkewX = -.18f }
        val path = Path(); p.getTextPath(word, 0, word.length, x, y + s * .45f, path)
        extrude(c, path, s, pal[2 + r.nextInt(3)], r)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .07f; color = 0xFF111111.toInt(); strokeJoin = Paint.Join.ROUND })
    }

    // ---- the small things around it ------------------------------------------------------------------------------------------------------------------------------

    private fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
    private fun stroke(col: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND }
    private fun note(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawOval(RectF(x - s * .6f, y, x + s * .1f, y + s * .5f), fill(col)); c.drawLine(x + s * .05f, y + s * .25f, x + s * .05f, y - s * 1.2f, stroke(col, s * .14f)) }
    private fun sparkle(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = c.drawPath(star(x, y, s, 4, .2f), fill(col).apply { setShadowLayer(s * .4f, 0f, 0f, alpha(col, 200)) })
    private fun star(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = c.drawPath(star(x, y, s, 5, .45f), fill(col))
    private fun ring(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = c.drawCircle(x, y, s * .8f, stroke(col, s * .25f))
    private fun dots(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { for (i in 0 until 3) for (j in 0 until 3) c.drawCircle(x + (i - 1) * s * .6f, y + (j - 1) * s * .6f, s * .12f, fill(col)) }
    private fun splat(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawCircle(x, y, s * .6f, fill(col)); repeat(6) { val a = r.nextFloat() * 2f * PI.toFloat(); val d = s * (.7f + r.nextFloat() * .6f); c.drawCircle(x + cos(a) * d, y + sin(a) * d, s * (.06f + r.nextFloat() * .14f), fill(col)) } }
    private fun slash(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawLine(x - s, y + s * .3f, x + s, y - s * .3f, stroke(col, s * .2f)); c.drawLine(x - s * .7f, y + s * .7f, x + s * .7f, y + s * .2f, stroke(col, s * .1f)) }
    private fun heart(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) = c.drawPath(heartPath(x, y, s * .7f), fill(col))
    private fun bubble(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawCircle(x, y, s * .7f, fill(alpha(col, 110))); c.drawCircle(x - s * .25f, y - s * .25f, s * .14f, fill(0xCCFFFFFF.toInt())) }
    private fun bars(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { for (i in 0 until 5) { val h = s * (.4f + r.nextFloat() * 1.2f); c.drawRect(x - s + i * s * .42f, y + s * .6f - h, x - s + i * s * .42f + s * .26f, y + s * .6f, fill(col)) } }
    private fun drip(c: Canvas, x: Float, y: Float, s: Float, col: Int, r: Random) { c.drawRect(x - s, y - s * .25f, x + s, y + s * .05f, fill(col)); repeat(3) { val dx = x - s * .8f + r.nextFloat() * s * 1.6f; val len = s * (.3f + r.nextFloat()); c.drawRect(dx - s * .07f, y, dx + s * .07f, y + len, fill(col)); c.drawCircle(dx, y + len, s * .11f, fill(col)) } }

    // ---- the title ---------------------------------------------------------------------------------------------------------------------------------------------

    private val faces = listOf(
        Typeface.create("sans-serif-black", Typeface.NORMAL), Typeface.create("sans-serif-condensed", Typeface.BOLD), Typeface.create("serif", Typeface.BOLD_ITALIC),
        Typeface.create("sans-serif-light", Typeface.NORMAL), Typeface.create("casual", Typeface.BOLD), Typeface.create("cursive", Typeface.BOLD),
        Typeface.create("serif-monospace", Typeface.BOLD), Typeface.create("sans-serif-medium", Typeface.ITALIC), Typeface.create("monospace", Typeface.BOLD),
        Typeface.create("serif", Typeface.NORMAL),
    )

    private fun title(c: Canvas, s: Float, t: Track, pal: IntArray, r: Random, layout: Int) {
        val name = (t.album?.takeIf { it.isNotBlank() } ?: t.title ?: t.path.substringAfterLast('/').substringBeforeLast('.')).take(30)
        val artist = t.artist.orEmpty().take(36)
        // the words in the palette's light colour when it reads on the background, else in white or near-black (a light palette's background is light)
        val ink = if (contrast(pal[4], pal[0]) >= 3f && contrast(pal[4], pal[1]) >= 3f) pal[4] else if (lum(pal[0]) + lum(pal[1]) > .9f) 0xFF161616.toInt() else Color.WHITE
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = faces[r.nextInt(faces.size)]; textSize = s * (.075f + r.nextFloat() * .04f); color = ink }
        val text = when (r.nextInt(3)) { 0 -> name.uppercase(); 1 -> name.lowercase(); else -> name }
        while (big.measureText(text) > s * .86f && big.textSize > s * .04f) big.textSize *= .93f
        val center = layout != 2
        big.textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        val x = if (center) s / 2 else s * .07f
        val y = if (layout == 1) s * .9f else s * .86f
        // a band under the words in some, a shadow in all
        if (r.nextInt(3) == 0) c.drawRect(0f, y - big.textSize * 1.15f, s, y + big.textSize * (if (artist.isBlank()) .45f else 1.35f), fill(alpha(pal[1], 170)))
        big.setShadowLayer(s * .012f, s * .004f, s * .006f, 0xAA000000.toInt())
        c.drawText(text, x, y, big)
        if (artist.isNotBlank()) {
            val small = Paint(big).apply { textSize = big.textSize * .5f; color = alpha(ink, 210); letterSpacing = .12f; typeface = Typeface.create(big.typeface, Typeface.NORMAL) }
            c.drawText(artist.uppercase(), x, y + big.textSize * .9f, small)
        }
    }
}
