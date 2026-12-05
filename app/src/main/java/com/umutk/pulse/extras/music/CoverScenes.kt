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
    val KINDS = listOf(8, 9, 10, 11, 12, 13)

    fun draw(kind: Int, c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        when (kind) {
            8 -> swiss(c, s, pal, r, name, artist)
            9 -> synth(c, s, pal, r, name, artist)
            10 -> paper(c, s, pal, r, name, artist)
            11 -> contour(c, s, pal, r, name, artist)
            12 -> popArt(c, s, pal, r, name, artist)
            else -> watercolour(c, s, pal, r, name, artist)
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
