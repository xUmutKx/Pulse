package com.umutk.pulse.extras.music

import android.content.Context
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
 * More kinds of drawn cover, each with its own look (none of them repeats the graphic / scene / graffiti covers of [CoverArt]):
 * 8 a flat Swiss poster (blocks and circles in flat colour, big type), 9 a retro sun over a neon grid, 10 torn paper layers,
 * 11 contour lines like a map, 12 pop-art halftone with a bold circle, 13 soft watercolour blots on paper.
 */
internal object CoverScenes {
    val KINDS = (8..31).toList() + CoverObjects.KINDS + CoverStyles.KINDS

    /** The kinds that suit a genre best (the others still come now and then). */
    fun forGenre(g: CoverArt.Genre): List<Int> = when (g) {
        CoverArt.Genre.JAZZ -> listOf(150, 153, 32, 36, 18, 19, 22, 24, 26, 28, 21, 13)
        CoverArt.Genre.ROCK -> listOf(34, 35, 15, 23, 27, 10, 19, 28, 12, 24)
        CoverArt.Genre.POP -> listOf(151, 153, 38, 33, 25, 14, 12, 8, 13, 28, 20, 21)
        CoverArt.Genre.ELECTRONIC -> listOf(150, 152, 36, 39, 9, 27, 24, 11, 20, 28, 21, 16)
        CoverArt.Genre.HIPHOP -> listOf(37, 34, 24, 27, 12, 10, 26, 8, 28, 23)
        CoverArt.Genre.CLASSICAL -> listOf(151, 152, 32, 35, 18, 19, 22, 17, 16, 13, 25, 15)
        CoverArt.Genre.OTHER -> listOf(150, 151, 152, 153, 33, 37, 39, 38, 14, 15, 16, 17, 23, 25, 21, 22)
    }

    fun draw(kind: Int, c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        when (kind) {
            8 -> swiss(c, s, pal, r, name, artist)
            9 -> synth(c, s, pal, r, name, artist)
            10 -> paper(c, s, pal, r, name, artist)
            11 -> contour(c, s, pal, r, name, artist)
            12 -> popArt(c, s, pal, r, name, artist)
            13 -> watercolour(c, s, pal, r, name, artist)
            14 -> sky(c, s, pal, r, name, artist)
            15 -> mountains(c, s, pal, r, name, artist)
            16 -> waves(c, s, pal, r, name, artist)
            17 -> forest(c, s, pal, r, name, artist)
            // the painting parody is kept very rare (a few songs in thousands): most songs that drew it get an oil painting or a night sky instead
            18 -> if (r.nextInt(60) == 0) starryNight(c, s, pal, r, name, artist) else if (r.nextBoolean()) oilPaint(c, s, pal, r, name, artist) else aurora(c, s, pal, r, name, artist)
            19 -> oilPaint(c, s, pal, r, name, artist)
            20 -> bauhaus(c, s, pal, r, name, artist)
            21 -> minimal(c, s, pal, r, name, artist)
            22 -> canvasDrips(c, s, pal, r, name, artist)
            23 -> desert(c, s, pal, r, name, artist)
            24 -> skyline(c, s, pal, r, name, artist)
            25 -> meadow(c, s, pal, r, name, artist)
            26 -> vinylLabel(c, s, pal, r, name, artist)
            27 -> neon(c, s, pal, r, name, artist)
            29 -> liquidBands(c, s, pal, r, name, artist)
            30 -> aurora(c, s, pal, r, name, artist)
            31 -> bubbles(c, s, pal, r, name, artist)
            in CoverObjects.KINDS -> CoverObjects.draw(kind, c, s, pal, r, name, artist)
            in CoverStyles.KINDS -> CoverStyles.draw(kind, c, s, pal, r, name, artist)
            else -> bokeh(c, s, pal, r, name, artist)
        }
    }

    private fun alpha(col: Int, a: Int) = (col and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun shade(col: Int, k: Float): Int {
        val rr = ((col shr 16) and 255) * k; val gg = ((col shr 8) and 255) * k; val bb = (col and 255) * k
        return 0xFF000000.toInt() or (rr.toInt().coerceIn(0, 255) shl 16) or (gg.toInt().coerceIn(0, 255) shl 8) or bb.toInt().coerceIn(0, 255)
    }
    private fun lum(col: Int) = (.2126f * ((col shr 16) and 255) + .7152f * ((col shr 8) and 255) + .0722f * (col and 255)) / 255f
    private fun ink(bg: Int) = if (lum(bg) > .55f) 0xFF111111.toInt() else Color.WHITE
    private fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }

    /** Words fitted to [maxW], at most [maxSize]. */
    private fun text(c: Canvas, str: String, x: Float, y: Float, maxW: Float, maxSize: Float, col: Int, face: Typeface, align: Paint.Align = Paint.Align.LEFT, spacing: Float = 0f) {
        if (str.isBlank()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; typeface = face; textAlign = align; letterSpacing = spacing; textSize = maxSize }
        val w = p.measureText(str); if (w > maxW) p.textSize = maxSize * maxW / w
        c.drawText(str, x, y, p)
    }

    private fun grain(c: Canvas, s: Float, r: Random, n: Int = 4) {
        val p = Paint()
        repeat((s * n).toInt()) { p.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; p.alpha = 6 + r.nextInt(14); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) }
    }

    private fun swiss(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = if (r.nextBoolean()) 0xFFF2EEE3.toInt() else shade(pal[1], .6f)
        c.drawColor(bg)
        val cols = listOf(pal[2], pal[3], pal[4], 0xFF111111.toInt())
        val grid = 4 + r.nextInt(3); val cell = s / grid
        repeat(5 + r.nextInt(5)) {
            val gx = r.nextInt(grid); val gy = r.nextInt(grid - 1); val w = 1 + r.nextInt(2); val h = 1 + r.nextInt(2)
            val p = fill(cols[r.nextInt(cols.size)])
            val rect = RectF(gx * cell, gy * cell, (gx + w) * cell, (gy + h) * cell)
            when (r.nextInt(3)) {
                0 -> c.drawRect(rect, p)
                1 -> c.drawOval(rect, p)
                else -> c.drawArc(RectF(rect.left, rect.top, rect.left + rect.width() * 2, rect.top + rect.height() * 2), 180f, 90f, true, p)
            }
        }
        val col = ink(bg)
        text(c, name.uppercase(), s * .06f, s * .9f, s * .88f, s * .14f, col, Typeface.create("sans-serif-black", Typeface.NORMAL), spacing = -.03f)
        text(c, artist, s * .06f, s * .955f, s * .88f, s * .04f, alpha(col, 200), Typeface.create("sans-serif-medium", Typeface.NORMAL))
    }

    private fun synth(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val hz = s * (.55f + r.nextFloat() * .08f)
        c.drawRect(0f, 0f, s, hz, Paint().apply { shader = LinearGradient(0f, 0f, 0f, hz, intArrayOf(0xFF0B0221.toInt(), shade(pal[3], .7f), pal[2]), floatArrayOf(0f, .65f, 1f), Shader.TileMode.CLAMP) })
        // stars
        val st = fill(Color.WHITE); repeat(60) { st.alpha = 60 + r.nextInt(160); c.drawCircle(r.nextFloat() * s, r.nextFloat() * hz * .7f, s * .002f + r.nextFloat() * s * .003f, st) }
        // the sun cut by bars
        val sr = s * (.2f + r.nextFloat() * .06f); val sx = s / 2
        c.save(); c.clipRect(0f, 0f, s, hz)
        c.drawCircle(sx, hz - sr * .25f, sr, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, hz - sr * 1.25f, 0f, hz + sr * .75f, pal[4], pal[3], Shader.TileMode.CLAMP) })
        val gap = fill(shade(pal[3], .55f)); var y = hz - sr * .55f; var h = s * .006f
        while (y < hz) { c.drawRect(0f, y, s, y + h, gap); y += h * 3.2f; h *= 1.35f }
        c.restore()
        // the floor and its perspective grid
        c.drawRect(0f, hz, s, s, fill(0xFF0A0118.toInt()))
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal[2]; strokeWidth = s * .004f; maskFilter = BlurMaskFilter(s * .003f, BlurMaskFilter.Blur.SOLID) }
        for (i in -10..10) c.drawLine(s / 2 + i * s * .02f, hz, s / 2 + i * s * .2f, s, line)
        var k = 0f
        while (k < 1f) { val yy = hz + (s - hz) * k * k; c.drawLine(0f, yy, s, yy, line); k += .08f }
        text(c, name, s / 2, s * .14f, s * .86f, s * .1f, Color.WHITE, Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC), Paint.Align.CENTER, .05f)
        text(c, artist.uppercase(), s / 2, s * .2f, s * .8f, s * .035f, alpha(pal[4], 230), Typeface.create("sans-serif", Typeface.BOLD), Paint.Align.CENTER, .3f)
    }

    private fun paper(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFEDE6D6.toInt())
        val cols = listOf(pal[2], pal[3], pal[4], pal[0], pal[1])
        // torn strips, each with a jagged top edge and a soft shadow
        val n = 4 + r.nextInt(3)
        for (i in 0 until n) {
            val top = s * (.12f + i * (.7f / n)) + (r.nextFloat() - .5f) * s * .05f
            val path = Path().apply {
                moveTo(-s * .05f, s * 1.05f); lineTo(-s * .05f, top)
                var x = -s * .05f
                while (x < s * 1.05f) { x += s * (.015f + r.nextFloat() * .03f); lineTo(x, top + (r.nextFloat() - .5f) * s * .03f + sin(x / s * (2 + i)) * s * .03f) }
                lineTo(s * 1.05f, s * 1.05f); close()
            }
            c.save(); c.rotate((r.nextFloat() - .5f) * 8f, s / 2, s / 2)
            c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40000000; maskFilter = BlurMaskFilter(s * .012f, BlurMaskFilter.Blur.NORMAL) })
            c.drawPath(path, fill(cols[(i + r.nextInt(2)) % cols.size]))
            c.restore()
        }
        grain(c, s, r, 6)
        val label = RectF(s * .08f, s * .08f, s * .92f, s * .3f)
        c.drawRect(label, fill(0xFFF8F4EA.toInt()))
        text(c, name, s * .12f, s * .2f, s * .76f, s * .085f, 0xFF1A1A1A.toInt(), Typeface.create("serif", Typeface.BOLD))
        text(c, artist, s * .12f, s * .265f, s * .76f, s * .04f, 0xFF555555.toInt(), Typeface.create("serif", Typeface.ITALIC))
    }

    private fun contour(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = shade(pal[1], .45f)
        c.drawColor(bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .0035f }
        // a few hills: rings around each, bent by a slow wave
        repeat(2 + r.nextInt(2)) { hill ->
            val cx = s * (.2f + r.nextFloat() * .6f); val cy = s * (.2f + r.nextFloat() * .55f)
            val ph = r.nextFloat() * 6f; val col = pal[2 + (hill % 3)]
            for (ring in 1..14) {
                val rad = s * .025f * ring
                val path = Path()
                for (a in 0..72) {
                    val t = a / 72f * 2f * PI.toFloat()
                    val rr = rad * (1f + .18f * sin(t * 3 + ph + ring * .3f) + .08f * cos(t * 5 - ph))
                    val x = cx + cos(t) * rr; val y = cy + sin(t) * rr
                    if (a == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                p.color = alpha(col, 230 - ring * 12)
                c.drawPath(path, p)
            }
        }
        val col = ink(bg)
        c.drawRect(0f, s * .8f, s, s, fill(alpha(bg, 220)))
        text(c, name.uppercase(), s * .07f, s * .9f, s * .86f, s * .075f, col, Typeface.create("monospace", Typeface.BOLD), spacing = .12f)
        text(c, artist, s * .07f, s * .955f, s * .86f, s * .035f, alpha(col, 190), Typeface.create("monospace", Typeface.NORMAL))
    }

    private fun popArt(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = pal[2 + r.nextInt(3)]
        c.drawColor(bg)
        // halftone dots growing toward a corner
        val dot = fill(shade(bg, .7f)); val step = s / 26f
        val ox = if (r.nextBoolean()) 0f else s; val oy = if (r.nextBoolean()) 0f else s
        var y = 0f
        while (y <= s) { var x = 0f; while (x <= s) { val d = 1f - (kotlin.math.hypot(x - ox, y - oy) / (s * 1.4f)); if (d > 0) c.drawCircle(x, y, step * .48f * d, dot); x += step }; y += step }
        // a bold ringed circle off centre, with a black outline like a comic panel
        val cx = s * (.4f + r.nextFloat() * .2f); val cy = s * (.38f + r.nextFloat() * .1f); val rad = s * (.24f + r.nextFloat() * .06f)
        c.drawCircle(cx + s * .02f, cy + s * .02f, rad, fill(0xFF111111.toInt()))
        c.drawCircle(cx, cy, rad, fill(pal[(if (bg == pal[2]) 3 else 2)]))
        c.drawCircle(cx, cy, rad * .55f, fill(pal[4]))
        c.drawCircle(cx, cy, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .012f; color = 0xFF111111.toInt() })
        // the name in a speech-bubble band
        val band = RectF(s * .05f, s * .74f, s * .95f, s * .93f)
        c.drawRect(band.left + s * .015f, band.top + s * .015f, band.right + s * .015f, band.bottom + s * .015f, fill(0xFF111111.toInt()))
        c.drawRect(band, fill(Color.WHITE))
        c.drawRect(band, Paint().apply { style = Paint.Style.STROKE; strokeWidth = s * .008f; color = 0xFF111111.toInt() })
        text(c, name.uppercase(), s / 2, s * .845f, s * .84f, s * .08f, 0xFF111111.toInt(), Typeface.create("sans-serif-black", Typeface.ITALIC), Paint.Align.CENTER)
        text(c, artist.uppercase(), s / 2, s * .905f, s * .8f, s * .032f, 0xFF333333.toInt(), Typeface.create("sans-serif", Typeface.BOLD), Paint.Align.CENTER, .2f)
    }

    private fun watercolour(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFF7F3EC.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(7 + r.nextInt(5)) {
            val col = pal[2 + r.nextInt(3)]
            val cx = s * (.1f + r.nextFloat() * .8f); val cy = s * (.1f + r.nextFloat() * .6f); val rad = s * (.12f + r.nextFloat() * .2f)
            // a blot: several soft layers, darker at the rim as wet paint dries
            repeat(3) { k ->
                val path = Path()
                for (a in 0..40) {
                    val t = a / 40f * 2f * PI.toFloat(); val rr = rad * (1f - k * .18f) * (.8f + r.nextFloat() * .35f)
                    val x = cx + cos(t) * rr; val y = cy + sin(t) * rr
                    if (a == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                p.shader = RadialGradient(cx, cy, rad, alpha(col, 40), alpha(col, 110), Shader.TileMode.CLAMP)
                p.maskFilter = BlurMaskFilter(s * .01f, BlurMaskFilter.Blur.NORMAL)
                c.drawPath(path, p)
            }
        }
        grain(c, s, r, 3)
        text(c, name, s / 2, s * .86f, s * .84f, s * .09f, 0xFF2A2A2A.toInt(), Typeface.create("serif", Typeface.ITALIC), Paint.Align.CENTER)
        text(c, artist.lowercase(), s / 2, s * .93f, s * .8f, s * .035f, 0xFF6A6A6A.toInt(), Typeface.create("sans-serif-light", Typeface.NORMAL), Paint.Align.CENTER, .25f)
    }
    // ---- landscapes and paintings ----------------------------------------------------------------------------------------------------------------

    private fun gradient(c: Canvas, s: Float, top: Float, bottom: Float, vararg cols: Int) {
        c.drawRect(0f, top, s, bottom, Paint().apply { shader = LinearGradient(0f, top, 0f, bottom, cols, null, Shader.TileMode.CLAMP) })
    }
    private fun cornerTitle(c: Canvas, s: Float, name: String, artist: String, col: Int, face: Typeface, top: Boolean, r: Random) {
        val y = if (top) s * .12f else s * .9f
        val center = r.nextBoolean()
        val x = if (center) s / 2 else s * .07f; val al = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        text(c, name, x, y, s * .86f, s * .075f, col, face, al)
        text(c, artist, x, y + s * .055f, s * .8f, s * .034f, alpha(col, 200), Typeface.create("sans-serif", Typeface.NORMAL), al, .12f)
    }
    private fun clouds(c: Canvas, s: Float, r: Random, col: Int, n: Int, yMax: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        repeat(n) {
            val cx = r.nextFloat() * s; val cy = r.nextFloat() * yMax; val w = s * (.15f + r.nextFloat() * .3f)
            p.maskFilter = BlurMaskFilter(w * .18f, BlurMaskFilter.Blur.NORMAL); p.alpha = 70 + r.nextInt(110)
            repeat(4) { k -> c.drawOval(RectF(cx - w / 2 + k * w * .2f, cy - w * .12f - (k % 2) * w * .08f, cx + k * w * .2f, cy + w * .1f), p) }
        }
    }

    private fun sky(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val dusk = r.nextBoolean()
        if (dusk) gradient(c, s, 0f, s, 0xFF1D1846.toInt(), pal[3], 0xFFFFB37A.toInt()) else gradient(c, s, 0f, s, 0xFF4A90D9.toInt(), 0xFF9CCBF2.toInt(), 0xFFF4F8FC.toInt())
        if (dusk) { val sx = s * (.3f + r.nextFloat() * .4f); c.drawCircle(sx, s * .78f, s * .09f, fill(0xFFFFE2A8.toInt())); c.drawCircle(sx, s * .78f, s * .2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(sx, s * .78f, s * .2f, 0x66FFE2A8, 0, Shader.TileMode.CLAMP) }) }
        clouds(c, s, r, if (dusk) 0xFFFFC9B0.toInt() else Color.WHITE, 7 + r.nextInt(5), s * .9f)
        // a few birds
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .004f; color = 0xCC1A1A1A.toInt() }
        repeat(r.nextInt(5)) { val x = s * (.2f + r.nextFloat() * .6f); val y = s * (.25f + r.nextFloat() * .3f); val w = s * .02f
            c.drawPath(Path().apply { moveTo(x - w, y); quadTo(x - w / 2, y - w * .6f, x, y); quadTo(x + w / 2, y - w * .6f, x + w, y) }, bp) }
        cornerTitle(c, s, name, artist, if (dusk) Color.WHITE else 0xFF1B2B44.toInt(), Typeface.create("sans-serif-light", Typeface.NORMAL), true, r)
    }

    private fun mountains(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0f, s, shade(pal[0], .9f), pal[2], 0xFFF5E6D3.toInt())
        c.drawCircle(s * (.25f + r.nextFloat() * .5f), s * .32f, s * .08f, fill(alpha(Color.WHITE, 200)))
        val layers = 4 + r.nextInt(2)
        for (k in 0 until layers) {
            val base = s * (.45f + k * .12f); val col = shade(pal[1], 1.1f - k * .2f)
            val path = Path().apply { moveTo(0f, s); lineTo(0f, base); var x = 0f
                while (x < s) { val peak = x + s * (.08f + r.nextFloat() * .14f); lineTo(peak, base - s * (.05f + r.nextFloat() * .14f)); x = peak + s * (.05f + r.nextFloat() * .1f); lineTo(x, base + s * .02f) }
                lineTo(s, s); close() }
            c.drawPath(path, fill(col))
            // mist between the ranges
            gradient(c, s, base, base + s * .08f, alpha(Color.WHITE, 70), alpha(Color.WHITE, 0))
        }
        cornerTitle(c, s, name.uppercase(), artist, Color.WHITE, Typeface.create("sans-serif-condensed", Typeface.BOLD), true, r)
    }

    private fun waves(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFF1E7D0.toInt())
        val blue = listOf(0xFF0F2C59.toInt(), 0xFF1E4D8C.toInt(), 0xFF3A78B5.toInt(), 0xFF7FB2D9.toInt())
        for (k in 0 until 6) {
            val base = s * (.4f + k * .1f); val amp = s * (.05f + r.nextFloat() * .04f); val ph = r.nextFloat() * 6f
            val path = Path().apply { moveTo(0f, s); var x = 0f
                while (x <= s + 6f) { lineTo(x, base + amp * sin(x / s * (4f + k) + ph)); x += 6f }
                lineTo(s, s); close() }
            c.drawPath(path, fill(blue[k % blue.size]))
            // foam crests
            val foam = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8F4EA.toInt() }
            var x = 0f
            while (x < s) { val y = base + amp * sin(x / s * (4f + k) + ph); if (sin(x / s * (4f + k) + ph) < -.85f) c.drawCircle(x, y, s * .008f, foam); x += s * .012f }
        }
        c.drawCircle(s * .78f, s * .2f, s * .08f, fill(pal[3]))
        text(c, name, s * .07f, s * .16f, s * .6f, s * .07f, 0xFF0F2C59.toInt(), Typeface.create("serif", Typeface.BOLD))
        text(c, artist, s * .07f, s * .21f, s * .6f, s * .032f, 0xFF3A3A3A.toInt(), Typeface.create("serif", Typeface.ITALIC))
    }

    private fun forest(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val night = r.nextInt(3) == 0
        val treeKind = r.nextInt(4)
        if (night) gradient(c, s, 0f, s, 0xFF0B1426.toInt(), 0xFF1E3350.toInt()) else gradient(c, s, 0f, s, 0xFFD9E4DC.toInt(), 0xFF9DB8A6.toInt())
        for (k in 0 until 4) {
            val col = if (night) shade(0xFF1E3350.toInt(), .8f - k * .15f) else shade(0xFF5C7D68.toInt(), 1.2f - k * .25f)
            val base = s * (.55f + k * .13f)
            repeat(10 + k * 3) {
                val x = r.nextFloat() * s; val h = s * (.18f + r.nextFloat() * .14f) * (1f + k * .25f); val w = h * .32f
                // the trees' kind changes the picture, not only its colour: pines, round crowns, tall poplars, or tiered firs
                when (treeKind) {
                    0 -> c.drawPath(Path().apply { moveTo(x, base - h); lineTo(x + w / 2, base); lineTo(x - w / 2, base); close() }, fill(col))
                    1 -> { c.drawRect(x - w * .06f, base - h * .45f, x + w * .06f, base, fill(col)); c.drawCircle(x, base - h * .6f, w * .75f, fill(col)) }
                    2 -> { c.drawRect(x - w * .05f, base - h * .3f, x + w * .05f, base, fill(col)); c.drawOval(android.graphics.RectF(x - w * .32f, base - h * 1.1f, x + w * .32f, base - h * .2f), fill(col)) }
                    else -> for (t in 0 until 3) { val ty = base - h * (t * .28f); val tw = w * (1f - t * .25f); c.drawPath(Path().apply { moveTo(x, ty - h * .45f); lineTo(x + tw / 2 + w * .1f, ty); lineTo(x - tw / 2 - w * .1f, ty); close() }, fill(col)) }
                }
            }
            c.drawRect(0f, base - 1, s, s, fill(col))
            gradient(c, s, base - s * .1f, base, alpha(if (night) 0xFF1E3350.toInt() else Color.WHITE, 0), alpha(if (night) 0xFF1E3350.toInt() else Color.WHITE, 80))
        }
        if (night) c.drawCircle(s * .75f, s * .2f, s * .06f, fill(0xFFF2EBD0.toInt()))
        cornerTitle(c, s, name, artist, if (night) 0xFFF2EBD0.toInt() else 0xFF22332A.toInt(), Typeface.create("serif", Typeface.NORMAL), true, r)
    }

    /** Swirling brush strokes under a night sky, as in a painting. */
    private fun starryNight(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF0E1E4A.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val cols = intArrayOf(0xFF1F3C88.toInt(), 0xFF3E64C2.toInt(), 0xFF7FA3E0.toInt(), 0xFFE8D27A.toInt(), 0xFF16295E.toInt())
        repeat(900) {
            val x = r.nextFloat() * s; val y = r.nextFloat() * s * .75f
            val a = sin(x / s * 6f) + cos(y / s * 5f) + kotlin.math.atan2(y - s * .3f, x - s * .5f) * .6f
            val len = s * (.015f + r.nextFloat() * .025f)
            p.strokeWidth = s * (.004f + r.nextFloat() * .004f); p.color = cols[r.nextInt(4)]
            c.drawLine(x, y, x + cos(a) * len, y + sin(a) * len, p)
        }
        // stars with halos
        repeat(6 + r.nextInt(4)) { val x = r.nextFloat() * s; val y = r.nextFloat() * s * .55f; val rad = s * (.015f + r.nextFloat() * .02f)
            c.drawCircle(x, y, rad * 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, y, rad * 3f, 0x99F5E27A.toInt(), 0, Shader.TileMode.CLAMP) }); c.drawCircle(x, y, rad, fill(0xFFF8EFB0.toInt())) }
        // the village and a dark cypress
        val hill = Path().apply { moveTo(0f, s); lineTo(0f, s * .78f); quadTo(s * .5f, s * .7f, s, s * .8f); lineTo(s, s); close() }
        c.drawPath(hill, fill(0xFF14213F.toInt()))
        val cx = s * (.12f + r.nextFloat() * .15f)
        c.drawPath(Path().apply { moveTo(cx, s * .3f); quadTo(cx + s * .09f, s * .7f, cx + s * .05f, s); lineTo(cx - s * .05f, s); quadTo(cx - s * .09f, s * .7f, cx, s * .3f) }, fill(0xFF0B1A12.toInt()))
        text(c, name, s * .94f, s * .93f, s * .6f, s * .06f, 0xFFF8EFB0.toInt(), Typeface.create("serif", Typeface.ITALIC), Paint.Align.RIGHT)
        text(c, artist, s * .94f, s * .97f, s * .6f, s * .03f, 0xCCF8EFB0.toInt(), Typeface.create("serif", Typeface.NORMAL), Paint.Align.RIGHT)
    }

    /** Thick oil paint: short broad strokes with a lighter edge, layer over layer. */
    private fun oilPaint(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(shade(pal[0], .9f))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val cx = s * (.3f + r.nextFloat() * .4f); val cy = s * (.3f + r.nextFloat() * .3f)
        repeat(700) {
            val x = r.nextFloat() * s; val y = r.nextFloat() * s
            val d = kotlin.math.hypot(x - cx, y - cy) / s
            val col = when { d < .15f -> pal[4]; d < .3f -> pal[2]; d < .5f -> pal[3]; else -> pal[1] }
            val a = kotlin.math.atan2(y - cy, x - cx) + PI.toFloat() / 2 + (r.nextFloat() - .5f) * .6f
            val len = s * (.02f + r.nextFloat() * .04f); p.strokeWidth = s * (.012f + r.nextFloat() * .014f)
            p.color = shade(col, .85f + r.nextFloat() * .3f)
            c.drawLine(x, y, x + cos(a) * len, y + sin(a) * len, p)
            p.strokeWidth *= .3f; p.color = alpha(Color.WHITE, 40)
            c.drawLine(x, y - p.strokeWidth, x + cos(a) * len, y + sin(a) * len - p.strokeWidth, p)
        }
        grain(c, s, r, 3)
        val band = fill(alpha(0xFF101010.toInt(), 170)); c.drawRect(0f, s * .82f, s, s, band)
        text(c, name, s * .06f, s * .9f, s * .88f, s * .06f, Color.WHITE, Typeface.create("serif", Typeface.BOLD))
        text(c, artist, s * .06f, s * .95f, s * .88f, s * .032f, 0xCCFFFFFF.toInt(), Typeface.create("serif", Typeface.ITALIC))
    }

    private fun bauhaus(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFEFE8DA.toInt())
        val cols = intArrayOf(0xFFD7263D.toInt(), 0xFF1B4F9C.toInt(), 0xFFF4B400.toInt(), 0xFF111111.toInt())
        val g = s / 3
        for (i in 0 until 3) for (j in 0 until 3) {
            if (r.nextInt(4) == 0) continue
            val x = i * g; val y = j * g; val col = cols[r.nextInt(cols.size)]
            when (r.nextInt(4)) {
                0 -> c.drawCircle(x + g / 2, y + g / 2, g * .45f, fill(col))
                1 -> c.drawArc(RectF(x, y, x + g * 2, y + g * 2), 180f, 90f, true, fill(col))
                2 -> c.drawPath(Path().apply { moveTo(x, y + g); lineTo(x + g / 2, y); lineTo(x + g, y + g); close() }, fill(col))
                else -> c.drawRect(x + g * .1f, y + g * .1f, x + g * .9f, y + g * .9f, fill(col))
            }
        }
        c.drawRect(0f, s * .86f, s, s, fill(0xFF111111.toInt()))
        text(c, name.lowercase(), s * .05f, s * .945f, s * .6f, s * .06f, 0xFFEFE8DA.toInt(), Typeface.create("sans-serif-medium", Typeface.NORMAL))
        text(c, artist.lowercase(), s * .95f, s * .945f, s * .32f, s * .03f, 0xFFF4B400.toInt(), Typeface.create("sans-serif", Typeface.NORMAL), Paint.Align.RIGHT)
    }

    /** One thing on a plain colour and a lot of empty space. */
    private fun minimal(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = if (r.nextBoolean()) 0xFFF4F1EA.toInt() else 0xFF121212.toInt(); c.drawColor(bg)
        val fg = if (bg == 0xFF121212.toInt()) pal[2 + r.nextInt(3)] else shade(pal[2 + r.nextInt(3)], .8f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg; style = Paint.Style.STROKE; strokeWidth = s * .006f; strokeCap = Paint.Cap.ROUND }
        when (r.nextInt(5)) {
            0 -> c.drawCircle(s / 2, s * .45f, s * .16f, fill(fg))
            1 -> c.drawLine(s * .2f, s * .45f, s * .8f, s * .45f, p)
            2 -> { c.drawCircle(s / 2, s * .45f, s * .18f, p); c.drawCircle(s / 2 + s * .06f, s * .45f, s * .18f, p) }
            3 -> c.drawRect(s * .38f, s * .3f, s * .62f, s * .6f, p)
            else -> { val path = Path(); for (x in 0..100) { val xx = s * (.15f + .7f * x / 100f); val yy = s * .45f + sin(x / 100f * 6f * PI.toFloat()) * s * .05f; if (x == 0) path.moveTo(xx, yy) else path.lineTo(xx, yy) }; c.drawPath(path, p) }
        }
        val ink = if (bg == 0xFF121212.toInt()) 0xFFEDEDED.toInt() else 0xFF222222.toInt()
        text(c, name.lowercase(), s / 2, s * .86f, s * .7f, s * .045f, ink, Typeface.create("sans-serif-light", Typeface.NORMAL), Paint.Align.CENTER, .3f)
        text(c, artist.lowercase(), s / 2, s * .91f, s * .6f, s * .026f, alpha(ink, 150), Typeface.create("sans-serif-light", Typeface.NORMAL), Paint.Align.CENTER, .4f)
    }

    /** A raw canvas: the weave shows, paint is splashed and runs down. */
    private fun canvasDrips(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFE9E1D0.toInt())
        val weave = Paint().apply { strokeWidth = 1f }
        var k = 0f
        while (k < s) { weave.color = 0x14000000; c.drawLine(k, 0f, k, s, weave); c.drawLine(0f, k, s, k, weave); k += s / 140f }
        repeat(5 + r.nextInt(4)) {
            val col = pal[2 + r.nextInt(3)]; val x = r.nextFloat() * s; val y = s * (.1f + r.nextFloat() * .5f); val rad = s * (.05f + r.nextFloat() * .1f)
            val fp = fill(col)
            c.drawCircle(x, y, rad, fp)
            repeat(10) { c.drawCircle(x + (r.nextFloat() - .5f) * rad * 3f, y + (r.nextFloat() - .5f) * rad * 3f, rad * (.05f + r.nextFloat() * .15f), fp) }
            repeat(2 + r.nextInt(3)) { val dx = x + (r.nextFloat() - .5f) * rad * 1.4f; val len = s * (.1f + r.nextFloat() * .35f); val w = s * (.006f + r.nextFloat() * .01f)
                c.drawRoundRect(RectF(dx - w, y, dx + w, y + len), w, w, fp); c.drawCircle(dx, y + len, w * 1.6f, fp) }
        }
        text(c, name, s * .07f, s * .92f, s * .86f, s * .065f, 0xFF1C1C1C.toInt(), Typeface.create("casual", Typeface.BOLD))
        text(c, artist, s * .07f, s * .965f, s * .86f, s * .03f, 0xFF4A4A4A.toInt(), Typeface.create("casual", Typeface.NORMAL))
    }

    private fun desert(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val night = r.nextBoolean()
        if (night) gradient(c, s, 0f, s * .6f, 0xFF0D0B26.toInt(), 0xFF3B2A5E.toInt()) else gradient(c, s, 0f, s * .6f, 0xFFF9C784.toInt(), 0xFFFC7A57.toInt())
        if (night) { val st = fill(Color.WHITE); repeat(80) { st.alpha = 80 + r.nextInt(170); c.drawCircle(r.nextFloat() * s, r.nextFloat() * s * .5f, s * .0025f, st) } }
        c.drawCircle(s * (.3f + r.nextFloat() * .4f), s * .3f, s * .1f, fill(if (night) 0xFFF4F0DC.toInt() else 0xFFFFF1C1.toInt()))
        for (k in 0 until 4) {
            val base = s * (.55f + k * .11f); val col = if (night) shade(0xFF5B3F6E.toInt(), 1f - k * .18f) else shade(0xFFE29A5A.toInt(), 1f - k * .14f)
            val path = Path().apply { moveTo(0f, s); lineTo(0f, base); cubicTo(s * .3f, base - s * (.05f + r.nextFloat() * .08f), s * .6f, base + s * .06f, s, base - s * .03f); lineTo(s, s); close() }
            c.drawPath(path, fill(col))
        }
        if (r.nextBoolean()) { val x = s * (.6f + r.nextFloat() * .3f); val b = s * .78f; val cp = fill(0xFF2A1E1A.toInt())
            c.drawRoundRect(RectF(x - s * .012f, b - s * .14f, x + s * .012f, b), s * .012f, s * .012f, cp)
            c.drawRoundRect(RectF(x - s * .05f, b - s * .1f, x - s * .03f, b - s * .05f), s * .01f, s * .01f, cp); c.drawRect(x - s * .05f, b - s * .06f, x, b - s * .045f, cp) }
        cornerTitle(c, s, name.uppercase(), artist, Color.WHITE, Typeface.create("sans-serif-condensed", Typeface.BOLD), false, r)
    }

    private fun skyline(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0f, s, 0xFF050816.toInt(), shade(pal[3], .6f), shade(pal[2], .8f))
        var x = 0f
        val win = Paint()
        while (x < s) {
            val w = s * (.06f + r.nextFloat() * .08f); val h = s * (.2f + r.nextFloat() * .45f)
            c.drawRect(x, s - h, x + w, s, fill(0xFF0A0A12.toInt()))
            var yy = s - h + s * .015f
            while (yy < s - s * .02f) { var xx = x + s * .008f; while (xx < x + w - s * .012f) { if (r.nextInt(3) == 0) { win.color = if (r.nextInt(5) == 0) pal[4] else 0xFFFFD98A.toInt(); win.alpha = 140 + r.nextInt(115); c.drawRect(xx, yy, xx + s * .008f, yy + s * .012f, win) }; xx += s * .016f }; yy += s * .022f }
            x += w + s * .004f
        }
        // the reflection haze at the bottom
        gradient(c, s, s * .85f, s, alpha(pal[2], 0), alpha(pal[2], 90))
        cornerTitle(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-medium", Typeface.NORMAL), true, r)
    }

    private fun meadow(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0f, s * .55f, 0xFF8EC5FC.toInt(), 0xFFE0F2FF.toInt())
        clouds(c, s, r, Color.WHITE, 4, s * .35f)
        gradient(c, s, s * .5f, s, 0xFF7BB661.toInt(), 0xFF3F7D3A.toInt())
        val stem = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2F6A2A.toInt(); strokeWidth = s * .003f }
        val petals = intArrayOf(pal[2], pal[3], pal[4], 0xFFFFFFFF.toInt(), 0xFFFFD23F.toInt())
        repeat(140) {
            val y = s * (.55f + r.nextFloat() * .45f); val k = (y - s * .55f) / (s * .45f); val x = r.nextFloat() * s
            val rad = s * (.004f + .016f * k)
            c.drawLine(x, y, x, y + rad * 3, stem)
            val col = petals[r.nextInt(petals.size)]
            repeat(5) { a -> val t = a / 5f * 2f * PI.toFloat(); c.drawCircle(x + cos(t) * rad, y + sin(t) * rad, rad * .7f, fill(col)) }
            c.drawCircle(x, y, rad * .5f, fill(0xFFFFC107.toInt()))
        }
        cornerTitle(c, s, name, artist, 0xFF1E3A5F.toInt(), Typeface.create("serif", Typeface.BOLD_ITALIC), true, r)
    }

    /** Label colours of real pressings: cream, red, yellow, sky, mint, orange, black, white, purple. */
    private val LABELS = intArrayOf(0xFFF1E6CC.toInt(), 0xFFC62828.toInt(), 0xFFF9C80E.toInt(), 0xFF5BC0EB.toInt(), 0xFF9BE3B4.toInt(),
        0xFFF2711C.toInt(), 0xFF161616.toInt(), 0xFFF7F7F2.toInt(), 0xFF6A4C93.toInt(), 0xFF2E7D32.toInt())

    /**
     * A record, every time a little different: the disc (black, coloured see-through, marbled or splattered), how it is shown
     * (a close-up, the whole disc, or half out of its sleeve) and the centre label (plain, two-tone, sunburst, rings, or the
     * name written round the edge), with the label's colour, typeface and small print picked on their own.
     */
    private fun vinylLabel(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val view = r.nextInt(3)                         // 0 close-up, 1 whole disc on a table, 2 half out of the sleeve
        val discKind = r.nextInt(5)                     // 0 black, 1 coloured clear, 2 marbled, 3 splatter, 4 black with a coloured edge
        val discCol = listOf(pal[2], pal[3], pal[4], 0xFFE53935.toInt(), 0xFF1E88E5.toInt(), 0xFFFFB300.toInt())[r.nextInt(6)]
        val label = if (r.nextInt(3) == 0) pal[2 + r.nextInt(3)] else LABELS[r.nextInt(LABELS.size)]
        val label2 = LABELS.filter { it != label }[r.nextInt(LABELS.size - 1)]
        val bg = when (view) { 0 -> 0xFF0B0B0B.toInt(); 1 -> listOf(0xFFE9E2D6.toInt(), 0xFF2B2B2E.toInt(), shade(pal[1], .5f), 0xFF8D6E63.toInt())[r.nextInt(4)]; else -> shade(pal[0], .35f) }
        c.drawColor(bg)
        val cx: Float; val cy: Float; val R: Float
        when (view) {
            0 -> { cx = s / 2; cy = s / 2; R = s * .75f }
            1 -> { cx = s / 2; cy = s * .47f; R = s * .4f }
            else -> { cx = s * .62f; cy = s / 2; R = s * .4f }
        }
        if (view == 1) c.drawCircle(cx + s * .015f, cy + s * .025f, R, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000; maskFilter = BlurMaskFilter(s * .03f, BlurMaskFilter.Blur.NORMAL) })
        // the disc
        val base = when (discKind) { 1 -> alpha(discCol, 225); 0, 4 -> 0xFF101010.toInt(); else -> shade(discCol, .8f) }
        c.drawCircle(cx, cy, R, fill(base))
        c.save(); c.clipPath(Path().apply { addCircle(cx, cy, R, Path.Direction.CW) })
        when (discKind) {
            2 -> repeat(9) { val col = listOf(discCol, Color.WHITE, shade(discCol, .5f), pal[(it % 3) + 2])[it % 4]; val a = r.nextFloat() * 6.28f; val d = R * r.nextFloat()
                c.drawOval(RectF(cx + cos(a) * d - R * .5f, cy + sin(a) * d - R * .12f, cx + cos(a) * d + R * .5f, cy + sin(a) * d + R * .12f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(col, 150); maskFilter = BlurMaskFilter(R * .08f, BlurMaskFilter.Blur.NORMAL) }) }
            3 -> repeat(70) { val col = listOf(Color.WHITE, 0xFF111111.toInt(), pal[2 + r.nextInt(3)])[r.nextInt(3)]; c.drawCircle(cx + (r.nextFloat() - .5f) * 2 * R, cy + (r.nextFloat() - .5f) * 2 * R, R * (.005f + r.nextFloat() * .035f), fill(alpha(col, 230))) }
            4 -> c.drawCircle(cx, cy, R * .97f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = R * .06f; color = discCol })
            else -> {}
        }
        val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = maxOf(1f, s * .0015f) }
        var rr = R * .3f
        // grooves with a few wider gaps between the songs
        while (rr < R * .96f) { groove.color = if (r.nextInt(4) == 0) 0x26FFFFFF else 0x30000000; c.drawCircle(cx, cy, rr, groove); rr += if (r.nextInt(60) == 0) R * .02f else R * .0065f }
        c.drawCircle(cx, cy, R, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = android.graphics.SweepGradient(cx, cy, intArrayOf(0, 0x38FFFFFF, 0, 0x38FFFFFF, 0), null) })
        c.restore()
        // the label
        val L = R * (if (view == 0) .27f else .34f)
        c.drawCircle(cx, cy, L, fill(label))
        val style = r.nextInt(5)
        c.save(); c.clipPath(Path().apply { addCircle(cx, cy, L, Path.Direction.CW) })
        when (style) {
            1 -> c.drawRect(cx - L, cy, cx + L, cy + L, fill(label2))
            2 -> { val rays = 16 + r.nextInt(3) * 8; val p = fill(alpha(label2, 150)); for (k in 0 until rays step 2) c.drawArc(RectF(cx - L, cy - L, cx + L, cy + L), k * 360f / rays, 360f / rays, true, p) }
            3 -> { val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = L * .05f; color = label2 }; c.drawCircle(cx, cy, L * .92f, p); c.drawCircle(cx, cy, L * .8f, p.apply { strokeWidth = L * .02f }) }
            else -> {}
        }
        c.drawCircle(cx, cy, L, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx - L * .25f, cy - L * .25f, L * 1.25f, 0x30FFFFFF, 0x28000000, Shader.TileMode.CLAMP) })
        c.restore()
        c.drawCircle(cx, cy, maxOf(s * .008f, L * .055f), fill(bg))
        val ink = ink(label)
        val faces = listOf(Typeface.create("sans-serif-condensed", Typeface.BOLD), Typeface.create("serif", Typeface.BOLD), Typeface.create("serif", Typeface.ITALIC),
            Typeface.create("sans-serif-black", Typeface.NORMAL), Typeface.create("monospace", Typeface.BOLD), Typeface.create("cursive", Typeface.NORMAL))
        val face = faces[r.nextInt(faces.size)]
        val small = listOf("33⅓ RPM", "45 RPM", "STEREO", "SIDE A", "SIDE B", "HIGH FIDELITY", "LONG PLAY", "PROMO · NOT FOR SALE")
        if (style == 4) {
            // the name written round the top of the label, the artist round the bottom
            val pn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; typeface = face; textSize = L * .17f; textAlign = Paint.Align.CENTER; letterSpacing = .08f }
            val txt = name.uppercase().ifBlank { "♪" }; val arc = Path().apply { addArc(RectF(cx - L * .78f, cy - L * .78f, cx + L * .78f, cy + L * .78f), 180f, 180f) }
            while (pn.measureText(txt) > PI.toFloat() * L * .74f && pn.textSize > L * .07f) pn.textSize *= .92f
            c.drawTextOnPath(txt, arc, 0f, 0f, pn)
            val pa = Paint(pn).apply { textSize = L * .11f; color = alpha(ink, 210) }; val arc2 = Path().apply { addArc(RectF(cx - L * .7f, cy - L * .7f, cx + L * .7f, cy + L * .7f), 180f, -180f) }
            while (pa.measureText(artist) > PI.toFloat() * L * .66f && pa.textSize > L * .06f) pa.textSize *= .92f
            c.drawTextOnPath(artist, arc2, 0f, pa.textSize * .8f, pa)
        } else {
            val (ty, ay) = if (style == 1) cy - L * .3f to cy + L * .45f else cy - L * .38f to cy + L * .42f
            text(c, name.uppercase(), cx, ty, L * 1.5f, L * .2f, ink, face, Paint.Align.CENTER)
            text(c, artist, cx, ay, L * 1.3f, L * .13f, if (style == 1) ink(label2) else alpha(ink, 210), Typeface.create("sans-serif", Typeface.NORMAL), Paint.Align.CENTER)
        }
        text(c, small[r.nextInt(small.size)], cx + if (style == 4) 0f else L * .55f, cy + L * (if (style == 4) .3f else .1f), L * .5f, L * .085f, alpha(ink, 170), Typeface.create("sans-serif", Typeface.BOLD), Paint.Align.CENTER, .15f)
        if (view == 2) {
            // the sleeve the record slides out of, with its own small print
            val sleeve = listOf(pal[2], pal[3], 0xFFF1E6CC.toInt(), 0xFF1B1B1B.toInt(), label2)[r.nextInt(5)]
            val sw = s * .5f
            c.drawRect(0f, s * .06f, sw, s * .94f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sleeve; setShadowLayer(s * .03f, s * .012f, 0f, 0x88000000.toInt()) })
            c.drawRect(sw - s * .012f, s * .06f, sw, s * .94f, fill(0x22000000))
            val si = ink(sleeve)
            text(c, name.uppercase(), s * .05f, s * .2f, sw - s * .1f, s * .075f, si, face)
            text(c, artist, s * .05f, s * .26f, sw - s * .1f, s * .035f, alpha(si, 200), Typeface.create("sans-serif", Typeface.NORMAL))
            c.drawRect(s * .05f, s * .82f, s * .05f + s * .08f, s * .9f, fill(alpha(si, 60)))
        }
        if (view == 1) {
            text(c, name, s * .06f, s * .93f, s * .6f, s * .05f, ink(bg), face)
            text(c, artist, s * .94f, s * .93f, s * .3f, s * .03f, alpha(ink(bg), 190), Typeface.create("sans-serif", Typeface.NORMAL), Paint.Align.RIGHT)
        }
        grain(c, s, r, 3)
    }

    /** The name as a glowing neon sign on a dark wall. */
    private fun neon(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF120D14.toInt())
        // a brick wall in the dark
        val b = Paint().apply { color = 0xFF1E1519.toInt() }
        val bh = s / 18f
        for (row in 0 until 18) { var x = if (row % 2 == 0) 0f else -bh; while (x < s) { c.drawRect(x + 2, row * bh + 2, x + bh * 2 - 2, (row + 1) * bh - 2, b); x += bh * 2 } }
        val col = listOf(0xFFFF2E88.toInt(), 0xFF00E5FF.toInt(), 0xFFB6FF00.toInt(), 0xFFFFB000.toInt())[r.nextInt(4)]
        val face = Typeface.create(if (r.nextBoolean()) "cursive" else "sans-serif-light", Typeface.NORMAL)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textAlign = Paint.Align.CENTER; textSize = s * .13f }
        val w = p.measureText(name.ifBlank { "♪" }); if (w > s * .86f) p.textSize *= s * .86f / w
        val y = s * .52f
        p.color = col; p.maskFilter = BlurMaskFilter(s * .04f, BlurMaskFilter.Blur.NORMAL); p.alpha = 200; c.drawText(name.ifBlank { "♪" }, s / 2, y, p)
        p.maskFilter = BlurMaskFilter(s * .01f, BlurMaskFilter.Blur.NORMAL); p.alpha = 255; c.drawText(name.ifBlank { "♪" }, s / 2, y, p)
        p.maskFilter = null; p.color = Color.WHITE; p.alpha = 230; c.drawText(name.ifBlank { "♪" }, s / 2, y, p)
        c.drawCircle(s / 2, y, s * .5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(s / 2, y, s * .5f, alpha(col, 50), 0, Shader.TileMode.CLAMP) })
        text(c, artist.uppercase(), s / 2, s * .9f, s * .7f, s * .032f, alpha(col, 220), Typeface.create("sans-serif", Typeface.BOLD), Paint.Align.CENTER, .4f)
    }

    /** City lights out of focus, as in a night photograph. */
    private fun bokeh(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0f, s, 0xFF06070D.toInt(), shade(pal[1], .5f))
        repeat(45) {
            val x = r.nextFloat() * s; val y = r.nextFloat() * s; val rad = s * (.02f + r.nextFloat() * .08f)
            val col = listOf(pal[2], pal[3], pal[4], 0xFFFFD08A.toInt())[r.nextInt(4)]
            c.drawCircle(x, y, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, y, rad, intArrayOf(alpha(col, 40), alpha(col, 90), alpha(col, 10)), floatArrayOf(0f, .85f, 1f), Shader.TileMode.CLAMP) })
        }
        grain(c, s, r, 4)
        cornerTitle(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-thin", Typeface.NORMAL), r.nextBoolean(), r)
    }
    // ---- the year-recap looks as covers ----------------------------------------------------------------------------------------------------------

    private val BAND_SETS = listOf(
        intArrayOf(0xFF4C1D95.toInt(), 0xFF22D3EE.toInt(), 0xFFA3E635.toInt(), 0xFFF59E0B.toInt()),
        intArrayOf(0xFFB91C1C.toInt(), 0xFF10B981.toInt(), 0xFF6366F1.toInt(), 0xFFFDE68A.toInt()),
        intArrayOf(0xFF2563EB.toInt(), 0xFFF472B6.toInt(), 0xFF34D399.toInt(), 0xFFFACC15.toInt()),
        intArrayOf(0xFFFF5F6D.toInt(), 0xFF00C9A7.toInt(), 0xFF3A0CA3.toInt(), 0xFFFFC371.toInt()),
    )
    private fun bandSet(pal: IntArray, r: Random) = if (r.nextBoolean()) BAND_SETS[r.nextInt(BAND_SETS.size)] else intArrayOf(pal[0], pal[2], pal[3], pal[4])

    /** Flowing colour bands over a black ground, the name under them. */
    private fun liquidBands(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(Color.BLACK)
        val cols = bandSet(pal, r); val top = 0f; val bottom = s * .68f; val band = bottom - top
        for (k in cols.indices) {
            val base = top + band * (k + .3f) / cols.size; val amp = band * .09f; val ph = r.nextFloat() * 6f
            val path = Path().apply { moveTo(0f, bottom); var x = 0f
                while (x <= s + 6f) { lineTo(x, base + amp * sin(x / s * 2.6f * PI.toFloat() + ph) + amp * .5f * sin(x / s * 5.3f * PI.toFloat() - ph)); x += 6f }
                lineTo(s, bottom); close() }
            c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, base - amp, 0f, bottom, cols[k], alpha(cols[(k + 1) % cols.size], 220), Shader.TileMode.CLAMP) })
        }
        gradient(c, s, bottom - s * .2f, bottom, 0, Color.BLACK)
        grain(c, s, r, 4)
        text(c, name, s * .07f, s * .84f, s * .86f, s * .1f, Color.WHITE, Typeface.create("sans-serif-black", Typeface.NORMAL))
        text(c, artist, s * .07f, s * .91f, s * .86f, s * .04f, 0xCCFFFFFF.toInt(), Typeface.create("sans-serif", Typeface.NORMAL))
    }

    /** Soft curtains of light across a dark sky. */
    private fun aurora(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF07070D.toInt())
        val cols = bandSet(pal, r)
        cols.forEachIndexed { k, col ->
            val cx = s * (.2f + r.nextFloat() * .6f); val cy = s * (.15f + .12f * k)
            c.drawOval(RectF(cx - s * .8f, cy - s * .14f, cx + s * .8f, cy + s * .14f), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx, cy, s * .8f, alpha(col, 150), 0, Shader.TileMode.CLAMP) })
        }
        val st = fill(Color.WHITE); repeat(60) { st.alpha = 60 + r.nextInt(150); c.drawCircle(r.nextFloat() * s, r.nextFloat() * s, s * .0022f, st) }
        grain(c, s, r, 3)
        cornerTitle(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-medium", Typeface.NORMAL), false, r)
    }

    /** Coloured glossy bubbles rising over a dark ground. */
    private fun bubbles(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF0E0E14.toInt())
        val cols = bandSet(pal, r)
        repeat(30) { i ->
            val x = r.nextFloat() * s; val y = r.nextFloat() * s; val rad = s * (.02f + r.nextFloat() * .09f); val col = cols[i % cols.size]
            c.drawCircle(x, y, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x - rad * .3f, y - rad * .3f, rad * 1.2f, alpha(col, 230), alpha(col, 30), Shader.TileMode.CLAMP) })
        }
        cornerTitle(c, s, name.uppercase(), artist, Color.WHITE, Typeface.create("sans-serif-black", Typeface.NORMAL), r.nextBoolean(), r)
    }
}

/**
 * Which kind of cover each album gets, kept on disk: a new album takes the kind used least among the albums seen so far, so two albums in a row
 * rarely look alike. The same album always keeps its kind.
 */
internal object CoverLedger {
    @Volatile private var ctx: Context? = null
    fun init(c: Context) { if (ctx == null) ctx = c.applicationContext }

    @Synchronized
    fun kindFor(albumKey: String, pool: List<Int>, r: Random): Int? {
        val sp = ctx?.getSharedPreferences("cover_kinds", Context.MODE_PRIVATE) ?: return null
        val k = "k" + albumKey.hashCode()
        if (sp.contains(k)) return sp.getInt(k, pool.first()).takeIf { it in pool } ?: pool.first()
        val counts = pool.distinct().associateWith { kind -> sp.getInt("n$kind", 0) }
        val last = sp.getInt("last", -1)
        val least = counts.filterKeys { it != last }.minOfOrNull { it.value } ?: 0
        val choices = counts.filter { it.key != last && it.value == least }.keys.toList().ifEmpty { pool.distinct() }
        val kind = choices[r.nextInt(choices.size)]
        sp.edit().putInt(k, kind).putInt("n$kind", (counts[kind] ?: 0) + 1).putInt("last", kind).apply()
        return kind
    }
}
