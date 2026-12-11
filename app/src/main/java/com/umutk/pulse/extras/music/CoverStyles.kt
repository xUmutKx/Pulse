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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Fifty more drawn covers (kinds 100..149), each its own composition, not a colour of another: mesh blobs, a target, halftone, racing stripes,
 * moon phases, low poly, hexagons, isometric cubes, op-art, spirograph, a polaroid, a cassette, a giant letter, stacked words, a ticket,
 * a label with a barcode, Mondrian, Memphis, a sunburst, a sea sunset, a ringed planet, constellations, lava lamp, glitch, VHS, rain, confetti,
 * paper hills, arches, a boho sun, a flower, palm leaves, a kaleidoscope, a circuit, a waveform, a radial equalizer, a film strip, brutalist,
 * editorial duotone, 70s ribbons, pixel landscape, tiles, marble, an ink blot, light beams, night windows, a road, an eye, scribbles.
 * Each is drawn from the palette and the random stream, so the same style also changes shape from song to song.
 */
internal object CoverStyles {
    val KINDS = (100..153).toList()

    val NAMES = listOf(
        "Mesh" to "Örgü", "Target" to "Hedef", "Halftone" to "Yarım ton", "Racing stripes" to "Yarış şeritleri", "Moon phases" to "Ay evreleri",
        "Low poly" to "Düşük poligon", "Hexagons" to "Altıgenler", "Cubes" to "Küpler", "Op art" to "Op art", "Spirograph" to "Spirograf",
        "Polaroid" to "Polaroid", "Cassette" to "Kaset", "Big letter" to "Dev harf", "Stacked words" to "Üst üste yazı", "Ticket" to "Bilet",
        "Label" to "Etiket", "Mondrian" to "Mondrian", "Memphis" to "Memphis", "Sunburst" to "Güneş ışınları", "Sea sunset" to "Deniz gün batımı",
        "Ringed planet" to "Halkalı gezegen", "Constellation" to "Takımyıldız", "Lava lamp" to "Lav lambası", "Glitch" to "Glitch", "VHS" to "VHS",
        "Rain" to "Yağmur", "Confetti" to "Konfeti", "Paper hills" to "Kâğıt tepeler", "Arches" to "Kemerler", "Boho sun" to "Boho güneş",
        "Flower" to "Çiçek", "Palm leaves" to "Palmiye yaprakları", "Kaleidoscope" to "Kaleydoskop", "Circuit" to "Devre", "Waveform" to "Dalga formu",
        "Radial EQ" to "Dairesel EQ", "Film strip" to "Film şeridi", "Brutalist" to "Brütalist", "Editorial" to "Editoryal", "70s ribbons" to "70'ler şeritleri",
        "Pixel land" to "Piksel manzara", "Tiles" to "Çiniler", "Marble" to "Mermer", "Ink blot" to "Mürekkep lekesi", "Light beams" to "Işık huzmeleri",
        "Night windows" to "Gece pencereleri", "Road" to "Yol", "Eye" to "Göz", "Scribbles" to "Karalama", "Orbits" to "Yörüngeler",
        "Rings over water" to "Su üstünde halkalar", "Layered hills" to "Katmanlı tepeler", "Quiet planet" to "Sessiz gezegen", "Soft geometry" to "Yumuşak geometri",
    )

    // ---- helpers ----
    private fun fill(col: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
    private fun stroke(col: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private fun alpha(col: Int, a: Int) = (col and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun shade(col: Int, k: Float): Int {
        val rr = ((col shr 16) and 255) * k; val gg = ((col shr 8) and 255) * k; val bb = (col and 255) * k
        return 0xFF000000.toInt() or (rr.toInt().coerceIn(0, 255) shl 16) or (gg.toInt().coerceIn(0, 255) shl 8) or bb.toInt().coerceIn(0, 255)
    }
    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, sh: Int) = (x shr sh) and 255
        fun m(sh: Int) = (ch(a, sh) + (ch(b, sh) - ch(a, sh)) * t).toInt().coerceIn(0, 255)
        return 0xFF000000.toInt() or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }
    private fun lum(col: Int) = (.2126f * ((col shr 16) and 255) + .7152f * ((col shr 8) and 255) + .0722f * (col and 255)) / 255f
    private fun ink(bg: Int) = if (lum(bg) > .55f) 0xFF111111.toInt() else Color.WHITE
    private fun pick(pal: IntArray, r: Random) = pal[r.nextInt(pal.size)]
    private val SANS_BOLD get() = Typeface.create("sans-serif", Typeface.BOLD)
    private val SANS get() = Typeface.create("sans-serif", Typeface.NORMAL)
    private val CONDENSED get() = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    private val SERIF get() = Typeface.create("serif", Typeface.NORMAL)
    private val SERIF_BOLD get() = Typeface.create("serif", Typeface.BOLD)
    private val MONO get() = Typeface.create("monospace", Typeface.BOLD)

    private fun text(c: Canvas, str: String, x: Float, y: Float, maxW: Float, size: Float, col: Int, face: Typeface, align: Paint.Align = Paint.Align.LEFT, spacing: Float = 0f) {
        if (str.isBlank()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; typeface = face; textAlign = align; letterSpacing = spacing; textSize = size }
        val w = p.measureText(str); if (w > maxW) p.textSize = size * maxW / w
        c.drawText(str, x, y, p)
    }
    private fun gradient(c: Canvas, s: Float, a: Int, b: Int, vertical: Boolean = true) {
        c.drawRect(0f, 0f, s, s, Paint().apply { shader = LinearGradient(0f, 0f, if (vertical) 0f else s, if (vertical) s else 0f, a, b, Shader.TileMode.CLAMP) })
    }
    private fun grain(c: Canvas, s: Float, r: Random, n: Int = 3) {
        val p = Paint()
        repeat((s * n).toInt()) { p.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; p.alpha = 5 + r.nextInt(12); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) }
    }
    /** The words in one of four places: top left, bottom left, centred bottom, top right; the artist small beside the name. */
    private fun title(c: Canvas, s: Float, name: String, artist: String, col: Int, face: Typeface, r: Random, place: Int = r.nextInt(4)) {
        val m = s * .07f; val big = s * .075f; val small = s * .036f
        when (place) {
            0 -> { text(c, name, m, m + big, s - 2 * m, big, col, face); text(c, artist, m, m + big + small * 1.6f, s - 2 * m, small, alpha(col, 200), SANS) }
            1 -> { text(c, artist, m, s - m - big - small * .4f, s - 2 * m, small, alpha(col, 200), SANS); text(c, name, m, s - m, s - 2 * m, big, col, face) }
            2 -> { text(c, name, s / 2, s - m - small * 1.6f, s - 2 * m, big, col, face, Paint.Align.CENTER); text(c, artist.uppercase(), s / 2, s - m, s - 2 * m, small, alpha(col, 200), SANS, Paint.Align.CENTER, .2f) }
            else -> { text(c, name, s - m, m + big, s - 2 * m, big, col, face, Paint.Align.RIGHT); text(c, artist, s - m, m + big + small * 1.6f, s - 2 * m, small, alpha(col, 200), SANS, Paint.Align.RIGHT) }
        }
    }

    fun draw(kind: Int, c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        when (kind - 100) {
            0 -> mesh(c, s, pal, r, name, artist); 1 -> target(c, s, pal, r, name, artist); 2 -> halftone(c, s, pal, r, name, artist)
            3 -> racing(c, s, pal, r, name, artist); 4 -> moons(c, s, pal, r, name, artist); 5 -> lowPoly(c, s, pal, r, name, artist)
            6 -> hexes(c, s, pal, r, name, artist); 7 -> cubes(c, s, pal, r, name, artist); 8 -> opArt(c, s, pal, r, name, artist)
            9 -> spiro(c, s, pal, r, name, artist); 10 -> polaroid(c, s, pal, r, name, artist); 11 -> cassette(c, s, pal, r, name, artist)
            12 -> bigLetter(c, s, pal, r, name, artist); 13 -> stacked(c, s, pal, r, name, artist); 14 -> ticket(c, s, pal, r, name, artist)
            15 -> label(c, s, pal, r, name, artist); 16 -> mondrian(c, s, pal, r, name, artist); 17 -> memphis(c, s, pal, r, name, artist)
            18 -> sunburst(c, s, pal, r, name, artist); 19 -> seaSunset(c, s, pal, r, name, artist); 20 -> planet(c, s, pal, r, name, artist)
            21 -> constellation(c, s, pal, r, name, artist); 22 -> lava(c, s, pal, r, name, artist); 23 -> glitch(c, s, pal, r, name, artist)
            24 -> vhs(c, s, pal, r, name, artist); 25 -> rain(c, s, pal, r, name, artist); 26 -> confetti(c, s, pal, r, name, artist)
            27 -> paperHills(c, s, pal, r, name, artist); 28 -> arches(c, s, pal, r, name, artist); 29 -> bohoSun(c, s, pal, r, name, artist)
            30 -> flower(c, s, pal, r, name, artist); 31 -> palms(c, s, pal, r, name, artist); 32 -> kaleido(c, s, pal, r, name, artist)
            33 -> circuit(c, s, pal, r, name, artist); 34 -> waveform(c, s, pal, r, name, artist); 35 -> radialEq(c, s, pal, r, name, artist)
            36 -> film(c, s, pal, r, name, artist); 37 -> brutal(c, s, pal, r, name, artist); 38 -> editorial(c, s, pal, r, name, artist)
            39 -> ribbons(c, s, pal, r, name, artist); 40 -> pixelLand(c, s, pal, r, name, artist); 41 -> tiles(c, s, pal, r, name, artist)
            42 -> marble(c, s, pal, r, name, artist); 43 -> inkBlot(c, s, pal, r, name, artist); 44 -> beams(c, s, pal, r, name, artist)
            45 -> windows(c, s, pal, r, name, artist); 46 -> road(c, s, pal, r, name, artist); 47 -> eye(c, s, pal, r, name, artist)
            48 -> scribbles(c, s, pal, r, name, artist)
            50 -> plate(c, s, pal, r, name, artist, 0); 51 -> plate(c, s, pal, r, name, artist, 1)
            52 -> plate(c, s, pal, r, name, artist, 2); 53 -> plate(c, s, pal, r, name, artist, 3)
            else -> orbits(c, s, pal, r, name, artist)
        }
    }

    // ---- the fifty ----

    private fun mesh(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(shade(pal[0], .5f))
        repeat(5) { i ->
            val col = pal[i % pal.size]; val x = r.nextFloat() * s; val y = r.nextFloat() * s; val rad = s * (.35f + r.nextFloat() * .35f)
            c.drawCircle(x, y, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, y, rad, alpha(col, 230), alpha(col, 0), Shader.TileMode.CLAMP) })
        }
        grain(c, s, r, 6)
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r)
    }

    private fun target(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFF1ECE2.toInt(); c.drawColor(bg)
        val cx = s * (.35f + r.nextFloat() * .3f); val cy = s * (.38f + r.nextFloat() * .2f); val n = 5 + r.nextInt(5)
        for (i in n downTo 1) c.drawCircle(cx, cy, s * .42f * i / n, fill(if (i % 2 == 0) pal[(i / 2) % pal.size] else bg))
        title(c, s, name, artist, 0xFF141414.toInt(), CONDENSED, r, 1)
    }

    private fun halftone(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = pal[0]; c.drawColor(bg)
        val dot = pick(pal, r).let { if (it == bg) ink(bg) else it }
        val step = s / (22 + r.nextInt(14)); val ang = r.nextFloat() * PI.toFloat()
        var y = 0f
        while (y < s + step) { var x = 0f; while (x < s + step) {
            val t = ((x * cos(ang) + y * sin(ang)) / (s * 1.4f) + .5f).coerceIn(0f, 1f)
            c.drawCircle(x, y, step * .5f * t, fill(dot)); x += step }; y += step }
        title(c, s, name, artist, ink(bg), SANS_BOLD, r)
    }

    private fun racing(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = if (r.nextBoolean()) 0xFFF4F1EA.toInt() else 0xFF15161A.toInt(); c.drawColor(bg)
        c.save(); c.rotate(-30f + r.nextInt(60), s / 2, s / 2)
        val w = s * (.06f + r.nextFloat() * .05f); var x = s * .2f
        for (i in 0 until 4) { c.drawRect(x, -s, x + w, s * 2, fill(pal[(i + 1) % pal.size])); x += w * 1.25f }
        c.restore()
        text(c, name.uppercase(), s * .07f, s * .9f, s * .86f, s * .11f, ink(bg), Typeface.create("sans-serif-black", Typeface.ITALIC))
        text(c, artist, s * .07f, s * .12f, s * .6f, s * .04f, ink(bg), SANS)
    }

    private fun moons(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFF0C0D16.toInt(); c.drawColor(bg)
        val n = 5; val rad = s * .07f; val gap = s * .17f; val y = s * .45f
        for (i in 0 until n) {
            val x = s / 2 + (i - 2) * gap
            c.drawCircle(x, y, rad, fill(0xFFEDE6D2.toInt()))
            val off = (i - 2) / 2f * rad * 2
            if (i != 2) c.drawCircle(x + off, y, rad, fill(bg))
        }
        c.drawLine(s * .15f, y + s * .14f, s * .85f, y + s * .14f, stroke(alpha(0xFFEDE6D2.toInt(), 90), 1.5f))
        title(c, s, name, artist, 0xFFEDE6D2.toInt(), SERIF, r, 2)
    }

    private fun lowPoly(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val n = 7; val cell = s / n
        val pts = Array(n + 1) { i -> Array(n + 1) { j -> floatArrayOf(i * cell + if (i in 1 until n) (r.nextFloat() - .5f) * cell * .7f else 0f, j * cell + if (j in 1 until n) (r.nextFloat() - .5f) * cell * .7f else 0f) } }
        val a = pal[0]; val b = pal[2]
        for (i in 0 until n) for (j in 0 until n) {
            val p00 = pts[i][j]; val p10 = pts[i + 1][j]; val p01 = pts[i][j + 1]; val p11 = pts[i + 1][j + 1]
            val t = (i + j) / (2f * n)
            c.drawPath(Path().apply { moveTo(p00[0], p00[1]); lineTo(p10[0], p10[1]); lineTo(p11[0], p11[1]); close() }, fill(shade(mix(a, b, t), .85f + r.nextFloat() * .3f)))
            c.drawPath(Path().apply { moveTo(p00[0], p00[1]); lineTo(p01[0], p01[1]); lineTo(p11[0], p11[1]); close() }, fill(shade(mix(a, b, t), .75f + r.nextFloat() * .3f)))
        }
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r)
    }

    private fun hexes(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = shade(pal[1], .35f); c.drawColor(bg)
        val rad = s / (7 + r.nextInt(4)); val h = rad * sqrt(3f)
        var row = 0; var y = 0f
        while (y < s + h) {
            var x = if (row % 2 == 0) 0f else rad * 1.5f
            while (x < s + rad) {
                val p = Path(); for (k in 0 until 6) { val a = PI / 3 * k; val px = x + rad * .92f * cos(a).toFloat(); val py = y + rad * .92f * sin(a).toFloat(); if (k == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.close()
                if (r.nextInt(4) == 0) c.drawPath(p, fill(pick(pal, r))) else c.drawPath(p, stroke(alpha(Color.WHITE, 50), 2f))
                x += rad * 3f
            }
            y += h / 2; row++
        }
        title(c, s, name, artist, Color.WHITE, CONDENSED, r)
    }

    private fun cubes(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val top = pal[0]; val left = shade(pal[0], .65f); val right = shade(pal[0], .4f)
        c.drawColor(right)
        val w = s / (5 + r.nextInt(3)); val h = w * .58f
        var j = -1
        while (j * h * 1.5f < s + h) {
            var i = -1
            while (i * w < s + w) {
                val x = i * w + if (j % 2 != 0) w / 2 else 0f; val y = j * h * 1.5f
                c.drawPath(Path().apply { moveTo(x, y); lineTo(x + w / 2, y + h / 2); lineTo(x, y + h); lineTo(x - w / 2, y + h / 2); close() }, fill(top))
                c.drawPath(Path().apply { moveTo(x - w / 2, y + h / 2); lineTo(x, y + h); lineTo(x, y + h * 2); lineTo(x - w / 2, y + h * 1.5f); close() }, fill(left))
                i++
            }
            j++
        }
        c.drawRect(0f, s * .72f, s, s, fill(alpha(Color.BLACK, 150)))
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r, 1)
    }

    private fun opArt(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = if (r.nextBoolean()) Color.WHITE else 0xFF101010.toInt(); c.drawColor(bg)
        val col = ink(bg); val n = 26 + r.nextInt(14); val amp = s * (.03f + r.nextFloat() * .05f); val freq = 2f + r.nextFloat() * 3f
        val cx = r.nextFloat() * s; val cy = r.nextFloat() * s
        for (k in 0..n) {
            val y0 = s * k / n; val p = Path()
            var x = 0f
            while (x <= s) { val d = sqrt((x - cx) * (x - cx) + (y0 - cy) * (y0 - cy)) / s; val y = y0 + amp * sin(x / s * freq * 2 * PI.toFloat() + d * 8) * (1 - d).coerceAtLeast(0f); if (x == 0f) p.moveTo(x, y) else p.lineTo(x, y); x += 4f }
            c.drawPath(p, stroke(col, s / n * .45f))
        }
        c.drawRect(0f, s * .82f, s, s, fill(pal[0]))
        title(c, s, name, artist, ink(pal[0]), SANS_BOLD, r, 1)
    }

    private fun spiro(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFF0E0F1A.toInt(); c.drawColor(bg)
        val R = s * .3f; val rr = R * (.2f + r.nextFloat() * .55f); val d = rr * (.6f + r.nextFloat() * .8f)
        val p = Path(); var t = 0f; var first = true
        while (t < 2 * PI.toFloat() * 30) {
            val x = s / 2 + (R - rr) * cos(t) + d * cos((R - rr) / rr * t); val y = s * .45f + (R - rr) * sin(t) - d * sin((R - rr) / rr * t)
            if (first) { p.moveTo(x, y); first = false } else p.lineTo(x, y); t += .03f
        }
        c.drawPath(p, stroke(alpha(pal[2], 170), 1.2f))
        c.drawPath(p, stroke(alpha(pal[3], 60), 4f))
        title(c, s, name, artist, Color.WHITE, SERIF, r, 2)
    }

    private fun polaroid(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(shade(pal[1], .45f))
        c.save(); c.rotate(-8f + r.nextFloat() * 16f, s / 2, s / 2)
        val fr = RectF(s * .17f, s * .12f, s * .83f, s * .86f)
        c.drawRect(fr.left + 6, fr.top + 8, fr.right + 6, fr.bottom + 8, fill(alpha(Color.BLACK, 90)))
        c.drawRect(fr, fill(0xFFF7F5EF.toInt()))
        val ph = RectF(fr.left + s * .04f, fr.top + s * .04f, fr.right - s * .04f, fr.bottom - s * .16f)
        c.drawRect(ph, Paint().apply { shader = LinearGradient(0f, ph.top, 0f, ph.bottom, pal[2], pal[0], Shader.TileMode.CLAMP) })
        c.drawCircle(ph.centerX() + (r.nextFloat() - .5f) * ph.width() * .4f, ph.top + ph.height() * .45f, ph.width() * .16f, fill(alpha(0xFFFFF2D0.toInt(), 220)))
        c.drawRect(ph.left, ph.top + ph.height() * .72f, ph.right, ph.bottom, fill(shade(pal[0], .4f)))
        text(c, name, fr.centerX(), fr.bottom - s * .06f, fr.width() * .9f, s * .05f, 0xFF2A2A2A.toInt(), Typeface.create("casual", Typeface.NORMAL), Paint.Align.CENTER)
        c.restore()
        text(c, artist, s / 2, s * .96f, s * .8f, s * .035f, Color.WHITE, SANS, Paint.Align.CENTER)
    }

    private fun cassette(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(pal[0])
        val b = RectF(s * .1f, s * .25f, s * .9f, s * .78f)
        c.drawRoundRect(b, s * .03f, s * .03f, fill(0xFF1C1C1F.toInt()))
        val lab = RectF(b.left + s * .04f, b.top + s * .04f, b.right - s * .04f, b.top + s * .3f)
        c.drawRoundRect(lab, s * .015f, s * .015f, fill(0xFFF3EEE1.toInt()))
        c.drawRect(lab.left, lab.top + lab.height() * .62f, lab.right, lab.top + lab.height() * .75f, fill(pal[2]))
        text(c, name, lab.left + s * .02f, lab.top + lab.height() * .42f, lab.width() * .9f, s * .055f, 0xFF1C1C1F.toInt(), Typeface.create("casual", Typeface.BOLD))
        val wy = lab.bottom + s * .1f
        for (x in listOf(s * .33f, s * .67f)) { c.drawCircle(x, wy, s * .065f, fill(0xFFF3EEE1.toInt())); c.drawCircle(x, wy, s * .03f, fill(0xFF1C1C1F.toInt())) }
        c.drawRect(s * .4f, wy - s * .03f, s * .6f, wy + s * .03f, fill(0xFF3A2A22.toInt()))
        text(c, artist.uppercase(), s / 2, s * .9f, s * .8f, s * .04f, ink(pal[0]), SANS_BOLD, Paint.Align.CENTER, .15f)
    }

    private fun bigLetter(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = pal[r.nextInt(2)]; c.drawColor(bg)
        val ch = (name.firstOrNull { it.isLetterOrDigit() } ?: '♪').uppercaseChar().toString()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = if (r.nextBoolean()) Typeface.create("serif", Typeface.BOLD) else Typeface.create("sans-serif-black", Typeface.NORMAL); textSize = s * 1.1f; color = pal[3].let { if (it == bg) ink(bg) else it }; textAlign = Paint.Align.CENTER }
        c.drawText(ch, s * (.45f + r.nextFloat() * .2f), s * .92f, p)
        title(c, s, name, artist, ink(bg), SANS_BOLD, r, 0)
    }

    private fun stacked(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = shade(pal[0], .3f); c.drawColor(bg)
        val word = (name.ifBlank { artist }).uppercase().take(14).ifBlank { "PULSE" }
        val rows = 7; val h = s / rows
        for (i in 0 until rows) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); textSize = h * 1.05f
                if (i == rows / 2) color = pal[2] else { style = Paint.Style.STROKE; strokeWidth = 2f; color = alpha(Color.WHITE, 140) } }
            val w = p.measureText(word); if (w > s * .96f) p.textSize *= s * .96f / w
            c.drawText(word, s * .02f, h * (i + .85f), p)
        }
        text(c, artist, s * .97f, s * .98f, s * .6f, s * .03f, Color.WHITE, SANS, Paint.Align.RIGHT)
    }

    private fun ticket(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(shade(pal[1], .4f))
        val t = RectF(s * .08f, s * .3f, s * .92f, s * .7f)
        c.drawRoundRect(t, s * .02f, s * .02f, fill(pal[0]))
        val cut = t.right - t.width() * .28f
        c.drawCircle(cut, t.top, s * .03f, fill(shade(pal[1], .4f))); c.drawCircle(cut, t.bottom, s * .03f, fill(shade(pal[1], .4f)))
        var y = t.top + s * .05f; while (y < t.bottom - s * .04f) { c.drawLine(cut, y, cut, y + s * .015f, stroke(ink(pal[0]), 2f)); y += s * .03f }
        text(c, "ADMIT ONE", t.left + s * .04f, t.top + s * .08f, t.width() * .6f, s * .03f, ink(pal[0]), MONO, spacing = .2f)
        text(c, name.uppercase(), t.left + s * .04f, t.centerY() + s * .03f, t.width() * .62f, s * .075f, ink(pal[0]), CONDENSED)
        text(c, artist, t.left + s * .04f, t.bottom - s * .04f, t.width() * .62f, s * .035f, ink(pal[0]), SANS)
        text(c, "№ " + (100 + r.nextInt(899)), (cut + t.right) / 2, t.centerY() + s * .015f, t.width() * .24f, s * .045f, ink(pal[0]), MONO, Paint.Align.CENTER)
    }

    private fun label(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFEDEAE3.toInt(); c.drawColor(bg)
        c.drawRect(s * .07f, s * .07f, s * .5f, s * .5f, fill(pal[r.nextInt(pal.size)]))
        text(c, name, s * .07f, s * .62f, s * .86f, s * .06f, 0xFF161616.toInt(), SANS_BOLD)
        text(c, artist, s * .07f, s * .68f, s * .86f, s * .035f, 0xFF555555.toInt(), SANS)
        var x = s * .07f; val by = s * .82f
        repeat(36) { val w = (1 + r.nextInt(3)) * s * .004f; if (r.nextBoolean()) c.drawRect(x, by, x + w, by + s * .1f, fill(0xFF161616.toInt())); x += w + s * .004f }
        text(c, (r.nextInt(900000) + 100000).toString(), s * .93f, s * .92f, s * .3f, s * .03f, 0xFF161616.toInt(), MONO, Paint.Align.RIGHT)
    }

    private fun mondrian(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFF4F1E8.toInt())
        val xs = listOf(0f) + List(3) { s * (.15f + r.nextFloat() * .7f) }.sorted() + s
        val ys = listOf(0f) + List(3) { s * (.15f + r.nextFloat() * .7f) }.sorted() + s
        val cols = intArrayOf(0xFFD52B1E.toInt(), 0xFF1F4E9C.toInt(), 0xFFF6CB2F.toInt(), 0xFF111111.toInt())
        for (i in 0 until xs.size - 1) for (j in 0 until ys.size - 1) if (r.nextInt(4) == 0) c.drawRect(xs[i], ys[j], xs[i + 1], ys[j + 1], fill(cols[r.nextInt(cols.size)]))
        val line = stroke(0xFF111111.toInt(), s * .02f).apply { strokeCap = Paint.Cap.BUTT }
        xs.forEach { c.drawLine(it, 0f, it, s, line) }; ys.forEach { c.drawLine(0f, it, s, it, line) }
        c.drawRect(s * .05f, s * .82f, s * .95f, s * .96f, fill(0xFFF4F1E8.toInt()))
        text(c, name, s * .08f, s * .9f, s * .84f, s * .05f, 0xFF111111.toInt(), SANS_BOLD); text(c, artist, s * .08f, s * .945f, s * .84f, s * .03f, 0xFF333333.toInt(), SANS)
    }

    private fun memphis(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFFFF4E0.toInt(); c.drawColor(bg)
        repeat(22) {
            val x = r.nextFloat() * s; val y = r.nextFloat() * s * .78f; val col = pick(pal, r); val z = s * (.03f + r.nextFloat() * .05f)
            when (r.nextInt(4)) {
                0 -> c.drawCircle(x, y, z, fill(col))
                1 -> c.drawPath(Path().apply { moveTo(x, y - z); lineTo(x + z, y + z); lineTo(x - z, y + z); close() }, fill(col))
                2 -> { val p = Path(); p.moveTo(x - z * 2, y); for (k in 0..4) p.quadTo(x - z * 2 + k * z + z / 2, y + if (k % 2 == 0) -z else z, x - z * 2 + (k + 1) * z, y); c.drawPath(p, stroke(col, z * .3f)) }
                else -> { repeat(3) { d -> repeat(3) { e -> c.drawCircle(x + d * z * .6f, y + e * z * .6f, z * .12f, fill(0xFF111111.toInt())) } } }
            }
        }
        c.drawRect(0f, s * .8f, s, s, fill(0xFF111111.toInt()))
        title(c, s, name, artist, bg, Typeface.create("sans-serif-black", Typeface.NORMAL), r, 1)
    }

    private fun sunburst(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val a = pal[0]; val b = shade(pal[0], .8f); c.drawColor(a)
        val cx = s / 2; val cy = s * (.55f + r.nextFloat() * .3f); val n = 16 + r.nextInt(12)
        for (k in 0 until n step 2) {
            val a0 = 2 * PI * k / n; val a1 = 2 * PI * (k + 1) / n
            c.drawPath(Path().apply { moveTo(cx, cy); lineTo(cx + s * 2 * cos(a0).toFloat(), cy + s * 2 * sin(a0).toFloat()); lineTo(cx + s * 2 * cos(a1).toFloat(), cy + s * 2 * sin(a1).toFloat()); close() }, fill(b))
        }
        c.drawCircle(cx, cy, s * .16f, fill(pal[2]))
        title(c, s, name, artist, ink(a), SERIF_BOLD, r, 0)
    }

    private fun seaSunset(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val hz = s * (.5f + r.nextFloat() * .12f)
        c.drawRect(0f, 0f, s, hz, Paint().apply { shader = LinearGradient(0f, 0f, 0f, hz, pal[1], pal[3], Shader.TileMode.CLAMP) })
        c.drawRect(0f, hz, s, s, Paint().apply { shader = LinearGradient(0f, hz, 0f, s, shade(pal[1], .5f), shade(pal[0], .3f), Shader.TileMode.CLAMP) })
        val sx = s * (.3f + r.nextFloat() * .4f); val sr = s * .12f
        c.save(); c.clipRect(0f, 0f, s, hz); c.drawCircle(sx, hz - sr * .3f, sr, fill(0xFFFFE6A8.toInt())); c.restore()
        var y = hz + s * .01f; var k = 0
        while (y < s) { val w = sr * (1.6f - k * .08f).coerceAtLeast(.2f); c.drawRect(sx - w, y, sx + w, y + s * .007f, fill(alpha(0xFFFFE6A8.toInt(), 200 - k * 8))); y += s * .02f + k * s * .002f; k++ }
        title(c, s, name, artist, Color.WHITE, SERIF, r, 0)
    }

    private fun planet(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF06060C.toInt())
        repeat(140) { c.drawCircle(r.nextFloat() * s, r.nextFloat() * s, r.nextFloat() * 1.6f + .3f, fill(alpha(Color.WHITE, 60 + r.nextInt(190)))) }
        val cx = s * .5f; val cy = s * .45f; val pr = s * .2f; val tilt = -25f + r.nextFloat() * 50f
        val ring = RectF(cx - pr * 1.9f, cy - pr * .45f, cx + pr * 1.9f, cy + pr * .45f)
        c.save(); c.rotate(tilt, cx, cy); c.drawArc(ring, 180f, 180f, false, stroke(alpha(pal[3], 200), s * .02f)); c.restore()
        c.drawCircle(cx, cy, pr, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx - pr * .4f, cy - pr * .4f, pr * 1.6f, pal[2], shade(pal[0], .25f), Shader.TileMode.CLAMP) })
        c.save(); c.rotate(tilt, cx, cy); c.drawArc(ring, 0f, 180f, false, stroke(alpha(pal[3], 230), s * .02f)); c.restore()
        title(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-light", Typeface.NORMAL), r, 2)
    }

    private fun constellation(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0xFF0A1028.toInt(), 0xFF1B1238.toInt())
        repeat(200) { c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, fill(alpha(Color.WHITE, 40 + r.nextInt(120)))) }
        val pts = List(6 + r.nextInt(4)) { floatArrayOf(s * (.15f + r.nextFloat() * .7f), s * (.12f + r.nextFloat() * .6f)) }.sortedBy { it[0] }
        for (i in 0 until pts.size - 1) c.drawLine(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], stroke(alpha(0xFFBFD3FF.toInt(), 140), 1.5f))
        pts.forEach { c.drawCircle(it[0], it[1], s * .012f, fill(0xFFEFF4FF.toInt())); c.drawCircle(it[0], it[1], s * .03f, fill(alpha(0xFFBFD3FF.toInt(), 40))) }
        title(c, s, name, artist, 0xFFEFF4FF.toInt(), Typeface.create("sans-serif-light", Typeface.NORMAL), r, 1)
    }

    private fun lava(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, shade(pal[0], .4f), shade(pal[1], .25f))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(s * .02f, BlurMaskFilter.Blur.NORMAL) }
        repeat(7) {
            p.color = alpha(pal[2 + it % 3], 230)
            val x = s * (.2f + r.nextFloat() * .6f); val y = r.nextFloat() * s; val w = s * (.08f + r.nextFloat() * .12f)
            c.drawOval(RectF(x - w, y - w * (1.2f + r.nextFloat()), x + w, y + w * (1.2f + r.nextFloat())), p)
        }
        title(c, s, name, artist, Color.WHITE, Typeface.create("cursive", Typeface.BOLD), r)
    }

    private fun glitch(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF0A0A0A.toInt())
        val word = name.uppercase().ifBlank { "PULSE" }.take(16)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); textSize = s * .16f; textAlign = Paint.Align.CENTER }
        val w = tp.measureText(word); if (w > s * .9f) tp.textSize *= s * .9f / w
        for ((dx, col) in listOf(-s * .012f to 0xFFFF0050.toInt(), s * .012f to 0xFF00E5FF.toInt(), 0f to Color.WHITE)) { tp.color = alpha(col, if (col == Color.WHITE) 255 else 200); c.drawText(word, s / 2 + dx, s * .55f, tp) }
        repeat(10) { val y = r.nextFloat() * s; val h = s * (.005f + r.nextFloat() * .03f); val off = (r.nextFloat() - .5f) * s * .12f
            c.save(); c.clipRect(0f, y, s, y + h); c.translate(off, 0f); tp.color = pick(pal, r); c.drawText(word, s / 2, s * .55f, tp); c.restore()
            c.drawRect(0f, y, s, y + 1.5f, fill(alpha(pick(pal, r), 160))) }
        text(c, artist.uppercase(), s / 2, s * .9f, s * .8f, s * .035f, 0xFF00E5FF.toInt(), MONO, Paint.Align.CENTER, .3f)
    }

    private fun vhs(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, shade(pal[0], .6f), shade(pal[3], .5f))
        var y = 0f; while (y < s) { c.drawRect(0f, y, s, y + 1.5f, fill(alpha(Color.BLACK, 70))); y += 4f }
        c.drawRect(0f, s * .62f, s, s * .64f, fill(alpha(Color.WHITE, 60)))
        text(c, "▶ PLAY", s * .07f, s * .12f, s * .4f, s * .05f, Color.WHITE, MONO)
        text(c, "SP  0:%02d:%02d".format(r.nextInt(60), r.nextInt(60)), s * .93f, s * .12f, s * .45f, s * .04f, Color.WHITE, MONO, Paint.Align.RIGHT)
        c.drawRect(s * .07f, s * .74f, s * .93f, s * .9f, fill(alpha(Color.BLACK, 160)))
        text(c, name.uppercase(), s * .1f, s * .83f, s * .8f, s * .055f, Color.WHITE, MONO)
        text(c, artist.uppercase(), s * .1f, s * .875f, s * .8f, s * .03f, 0xFFB8F0FF.toInt(), MONO)
    }

    private fun rain(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, 0xFF1B2633.toInt(), 0xFF0B1118.toInt())
        val drop = stroke(alpha(0xFFB9D3E8.toInt(), 120), 1.4f)
        repeat(220) { val x = r.nextFloat() * s; val y = r.nextFloat() * s * .8f; val l = s * (.02f + r.nextFloat() * .04f); c.drawLine(x, y, x - l * .25f, y + l, drop) }
        repeat(6) { val x = r.nextFloat() * s; val y = s * (.82f + r.nextFloat() * .14f); val w = s * (.04f + r.nextFloat() * .06f)
            for (k in 1..3) c.drawOval(RectF(x - w * k, y - w * k * .25f, x + w * k, y + w * k * .25f), stroke(alpha(0xFFB9D3E8.toInt(), 120 / k), 1.2f)) }
        c.drawCircle(s * .75f, s * .25f, s * .14f, fill(alpha(pal[2], 70)))
        title(c, s, name, artist, 0xFFE3EEF7.toInt(), SERIF, r, 0)
    }

    private fun confetti(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = if (r.nextBoolean()) 0xFF111111.toInt() else 0xFFFDFBF6.toInt(); c.drawColor(bg)
        repeat(160) { c.save(); val x = r.nextFloat() * s; val y = r.nextFloat() * s; c.rotate(r.nextFloat() * 360, x, y)
            val w = s * (.008f + r.nextFloat() * .015f); c.drawRect(x - w, y - w * 2.2f, x + w, y + w * 2.2f, fill(pick(pal, r))); c.restore() }
        c.drawCircle(s / 2, s / 2, s * .26f, fill(bg))
        text(c, name, s / 2, s * .52f, s * .44f, s * .07f, ink(bg), SANS_BOLD, Paint.Align.CENTER)
        text(c, artist, s / 2, s * .58f, s * .44f, s * .035f, ink(bg), SANS, Paint.Align.CENTER)
    }

    private fun paperHills(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(mix(pal[1], Color.WHITE, .6f))
        for (k in 0 until 6) {
            val base = s * (.35f + k * .12f); val p = Path(); p.moveTo(0f, s); p.lineTo(0f, base)
            val ph = r.nextFloat() * 6f; val amp = s * (.04f + r.nextFloat() * .04f)
            var x = 0f; while (x <= s) { p.lineTo(x, base + amp * sin(x / s * 2.5f * PI.toFloat() + ph)); x += 6f }
            p.lineTo(s, s); p.close()
            val col = mix(pal[k % pal.size], shade(pal[0], .5f), k / 7f)
            c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; setShadowLayer(s * .015f, 0f, -s * .004f, alpha(Color.BLACK, 90)) })
        }
        title(c, s, name, artist, 0xFF222222.toInt(), SERIF_BOLD, r, 0)
    }

    private fun arches(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFF3E9DC.toInt(); c.drawColor(bg)
        val cx = s / 2; val base = s * .78f; val n = 5; val w = s * .055f
        for (i in 0 until n) { val rad = s * .38f - i * w; c.drawArc(RectF(cx - rad, base - rad, cx + rad, base + rad), 180f, 180f, false, stroke(pal[i % pal.size], w).apply { strokeCap = Paint.Cap.BUTT }) }
        repeat(2) { c.drawRect(cx - s * .38f, base, cx + s * .38f, base + 1, fill(bg)) }
        title(c, s, name, artist, 0xFF5A3E2B.toInt(), SERIF, r, 2)
    }

    private fun bohoSun(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFEFE3D0.toInt(); c.drawColor(bg)
        val cx = s / 2; val cy = s * .45f
        c.drawCircle(cx, cy, s * .14f, fill(0xFFD9822B.toInt()))
        val n = 12 + r.nextInt(8)
        for (k in 0 until n) { val a = 2 * PI * k / n; val x0 = cx + s * .19f * cos(a).toFloat(); val y0 = cy + s * .19f * sin(a).toFloat(); val x1 = cx + s * .3f * cos(a).toFloat(); val y1 = cy + s * .3f * sin(a).toFloat()
            c.drawLine(x0, y0, x1, y1, stroke(0xFFC0692A.toInt(), s * .012f)) }
        c.drawRect(0f, s * .72f, s, s, fill(0xFFB8673E.toInt()))
        title(c, s, name, artist, 0xFFEFE3D0.toInt(), SERIF, r, 1)
    }

    private fun flower(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = pal[0]; c.drawColor(bg)
        val cx = s * (.4f + r.nextFloat() * .2f); val cy = s * .45f; val n = 6 + r.nextInt(7); val len = s * .22f
        for (k in 0 until n) { c.save(); c.rotate(360f * k / n, cx, cy); c.drawOval(RectF(cx - len * .22f, cy - len, cx + len * .22f, cy), fill(alpha(pal[2], 235))); c.restore() }
        c.drawCircle(cx, cy, len * .25f, fill(pal[3]))
        c.drawLine(cx, cy + len * .3f, cx + s * .05f, s, stroke(shade(pal[1], .7f), s * .012f))
        title(c, s, name, artist, ink(bg), SERIF_BOLD, r, 3)
    }

    private fun palms(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(mix(pal[3], Color.WHITE, .4f))
        repeat(7) {
            val bx = r.nextFloat() * s; val by = if (r.nextBoolean()) 0f else s; val a = r.nextFloat() * 360f; val len = s * (.4f + r.nextFloat() * .35f)
            c.save(); c.rotate(a, bx, by)
            val col = shade(0xFF2E6B4A.toInt(), .7f + r.nextFloat() * .5f)
            c.drawLine(bx, by, bx + len, by, stroke(col, s * .006f))
            var t = .1f; while (t < 1f) { val x = bx + len * t; val l = s * .1f * (1 - abs(t - .5f)) ; c.drawLine(x, by, x + l * .4f, by - l, stroke(col, s * .012f)); c.drawLine(x, by, x + l * .4f, by + l, stroke(col, s * .012f)); t += .06f }
            c.restore()
        }
        c.drawRect(s * .08f, s * .78f, s * .92f, s * .93f, fill(alpha(0xFFFFFFFF.toInt(), 220)))
        text(c, name, s / 2, s * .86f, s * .8f, s * .05f, 0xFF1E3B2C.toInt(), SERIF_BOLD, Paint.Align.CENTER); text(c, artist, s / 2, s * .91f, s * .8f, s * .03f, 0xFF1E3B2C.toInt(), SANS, Paint.Align.CENTER)
    }

    private fun kaleido(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(shade(pal[0], .25f))
        val cx = s / 2; val cy = s / 2; val seg = 8 + 2 * r.nextInt(3)
        val shapes = List(8) { floatArrayOf(r.nextFloat() * s * .45f, (r.nextFloat() - .5f) * s * .12f, s * (.02f + r.nextFloat() * .06f), r.nextInt(pal.size).toFloat()) }
        for (k in 0 until seg) { c.save(); c.rotate(360f * k / seg, cx, cy); if (k % 2 == 1) c.scale(1f, -1f, cx, cy)
            shapes.forEach { (d, o, z, col) -> c.drawCircle(cx + d, cy + o, z, fill(alpha(pal[col.toInt()], 200))) }; c.restore() }
        c.drawCircle(cx, cy, s * .07f, fill(Color.WHITE))
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r, 1)
    }

    private fun circuit(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF07170F.toInt())
        val g = s / 16; val col = 0xFF3BE38A.toInt()
        repeat(26) {
            var x = (r.nextInt(16)) * g; var y = (r.nextInt(16)) * g; val p = Path(); p.moveTo(x, y)
            repeat(3 + r.nextInt(4)) { if (r.nextBoolean()) x += (r.nextInt(5) - 2) * g else y += (r.nextInt(5) - 2) * g; p.lineTo(x, y) }
            c.drawPath(p, stroke(alpha(col, 160), s * .006f)); c.drawCircle(x, y, s * .01f, fill(col))
        }
        val chip = RectF(s * .3f, s * .3f, s * .7f, s * .58f)
        c.drawRect(chip, fill(0xFF101010.toInt())); c.drawRect(chip, stroke(col, 2f))
        text(c, name.uppercase(), s / 2, chip.centerY() + s * .02f, chip.width() * .85f, s * .05f, col, MONO, Paint.Align.CENTER)
        text(c, artist, s / 2, s * .92f, s * .8f, s * .035f, col, MONO, Paint.Align.CENTER)
    }

    private fun waveform(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFF111214.toInt(); c.drawColor(bg)
        val n = 64; val w = s * .86f / n; val cy = s * .45f
        for (i in 0 until n) { val t = i / (n - 1f); val h = s * (.03f + .25f * abs(sin(t * 7 + r.nextFloat())) * (1 - abs(t - .5f) * 1.4f).coerceAtLeast(.1f) * (.5f + r.nextFloat() * .6f))
            c.drawRoundRect(RectF(s * .07f + i * w + w * .15f, cy - h, s * .07f + (i + 1) * w - w * .15f, cy + h), w, w, fill(mix(pal[2], pal[3], t))) }
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r, 1)
    }

    private fun radialEq(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, shade(pal[0], .3f), 0xFF050507.toInt())
        val cx = s / 2; val cy = s * .45f; val n = 90; val inner = s * .16f
        for (k in 0 until n) { val a = 2 * PI * k / n; val l = s * (.02f + r.nextFloat() * .16f)
            c.drawLine(cx + inner * cos(a).toFloat(), cy + inner * sin(a).toFloat(), cx + (inner + l) * cos(a).toFloat(), cy + (inner + l) * sin(a).toFloat(), stroke(mix(pal[2], pal[3], k / n.toFloat()), s * .008f)) }
        c.drawCircle(cx, cy, inner * .8f, fill(alpha(Color.WHITE, 30)))
        title(c, s, name, artist, Color.WHITE, SANS_BOLD, r, 2)
    }

    private fun film(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF161616.toInt())
        c.save(); c.rotate(-12f + r.nextFloat() * 24f, s / 2, s / 2)
        val top = s * .3f; val bot = s * .66f
        c.drawRect(-s, top, s * 2, bot, fill(0xFF0B0B0B.toInt()))
        var x = -s; while (x < s * 2) { c.drawRect(x, top + s * .02f, x + s * .03f, top + s * .05f, fill(0xFFDCDCDC.toInt())); c.drawRect(x, bot - s * .05f, x + s * .03f, bot - s * .02f, fill(0xFFDCDCDC.toInt())); x += s * .06f }
        var f = 0; x = -s * .2f
        while (x < s * 1.2f) { c.drawRect(x, top + s * .07f, x + s * .3f, bot - s * .07f, Paint().apply { shader = LinearGradient(x, 0f, x + s * .3f, 0f, pal[f % pal.size], pal[(f + 1) % pal.size], Shader.TileMode.CLAMP) }); x += s * .33f; f++ }
        c.restore()
        title(c, s, name, artist, Color.WHITE, CONDENSED, r, 1)
    }

    private fun brutal(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFE9E9E4.toInt())
        c.drawRect(0f, 0f, s, s * .5f, fill(0xFF0E0E0E.toInt()))
        c.drawRect(s * .55f, s * .5f, s, s, fill(pal[0]))
        text(c, name.uppercase(), s * .05f, s * .44f, s * .9f, s * .16f, 0xFFE9E9E4.toInt(), Typeface.create("sans-serif-black", Typeface.NORMAL))
        text(c, artist.uppercase(), s * .05f, s * .6f, s * .45f, s * .05f, 0xFF0E0E0E.toInt(), CONDENSED)
        text(c, "VOL. " + (1 + r.nextInt(9)), s * .05f, s * .94f, s * .45f, s * .04f, 0xFF0E0E0E.toInt(), MONO)
        c.drawRect(s * .05f, s * .66f, s * .45f, s * .675f, fill(0xFF0E0E0E.toInt()))
    }

    private fun editorial(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        gradient(c, s, pal[1], pal[3], vertical = r.nextBoolean())
        grain(c, s, r, 8)
        c.drawRect(s * .05f, s * .05f, s * .95f, s * .95f, stroke(alpha(Color.WHITE, 200), 1.5f))
        text(c, artist.uppercase(), s / 2, s * .14f, s * .8f, s * .03f, Color.WHITE, SANS, Paint.Align.CENTER, .35f)
        text(c, name, s / 2, s * .55f, s * .8f, s * .1f, Color.WHITE, Typeface.create("serif", Typeface.ITALIC), Paint.Align.CENTER)
        c.drawLine(s * .42f, s * .6f, s * .58f, s * .6f, stroke(Color.WHITE, 1.5f))
    }

    private fun ribbons(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFF2E6CF.toInt(); c.drawColor(bg)
        val cols = intArrayOf(0xFFE2582F.toInt(), 0xFFF29E38.toInt(), 0xFFF2C94C.toInt(), 0xFF6B8E4E.toInt(), 0xFF7A3E2B.toInt())
        val w = s * .055f; val y0 = s * (.2f + r.nextFloat() * .15f)
        for (i in cols.indices) { val p = Path(); val o = i * w
            p.moveTo(-w, y0 + o); p.lineTo(s * .45f, y0 + o); p.arcTo(RectF(s * .45f - (s * .2f - o), y0 + o, s * .45f + (s * .2f - o), y0 + o + 2 * (s * .2f - o)), 270f, 90f); p.lineTo(s * .65f - o, s * 1.1f)
            c.drawPath(p, stroke(cols[i], w).apply { strokeCap = Paint.Cap.BUTT }) }
        title(c, s, name, artist, 0xFF5A2E1E.toInt(), Typeface.create("serif", Typeface.BOLD_ITALIC), r, 3)
    }

    private fun pixelLand(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val n = 24; val px = s / n
        for (j in 0 until n) for (i in 0 until n) c.drawRect(i * px, j * px, (i + 1) * px + 1, (j + 1) * px + 1, fill(mix(pal[1], pal[3], j / n.toFloat())))
        val sx = 4 + r.nextInt(14); for (j in 3..7) for (i in sx..sx + 4) if ((i - sx - 2) * (i - sx - 2) + (j - 5) * (j - 5) <= 5) c.drawRect(i * px, j * px, (i + 1) * px + 1, (j + 1) * px + 1, fill(0xFFFFE08A.toInt()))
        var h = 14 + r.nextInt(3)
        for (i in 0 until n) { h = (h + r.nextInt(3) - 1).coerceIn(11, 18); for (j in h until n) c.drawRect(i * px, j * px, (i + 1) * px + 1, (j + 1) * px + 1, fill(shade(pal[0], if (j == h) .9f else .55f))) }
        val tp = Paint().apply { typeface = MONO; color = Color.WHITE; textSize = px * 1.6f; isAntiAlias = false }
        val w = tp.measureText(name.uppercase()); if (w > s * .9f) tp.textSize *= s * .9f / w
        c.drawText(name.uppercase(), px, s - px * 1.5f, tp)
        text(c, artist.uppercase(), px, px * 2.2f, s * .9f, px * 1.1f, Color.WHITE, MONO)
    }

    private fun tiles(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFF5F0E6.toInt(); c.drawColor(bg)
        val n = 4 + r.nextInt(3); val g = s / n; val col = if (r.nextBoolean()) 0xFF1E4E8C.toInt() else pal[0]
        for (i in 0..n) for (j in 0..n) { val x = i * g; val y = j * g
            c.drawCircle(x, y, g * .5f, stroke(col, g * .06f)); c.drawCircle(x + g / 2, y + g / 2, g * .18f, fill(col))
            c.drawPath(Path().apply { moveTo(x + g / 2, y + g * .12f); lineTo(x + g * .88f, y + g / 2); lineTo(x + g / 2, y + g * .88f); lineTo(x + g * .12f, y + g / 2); close() }, stroke(alpha(col, 150), g * .025f)) }
        c.drawRect(s * .1f, s * .38f, s * .9f, s * .62f, fill(bg)); c.drawRect(s * .1f, s * .38f, s * .9f, s * .62f, stroke(col, s * .008f))
        text(c, name, s / 2, s * .51f, s * .74f, s * .07f, col, SERIF_BOLD, Paint.Align.CENTER); text(c, artist, s / 2, s * .575f, s * .74f, s * .032f, col, SERIF, Paint.Align.CENTER)
    }

    private fun marble(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFFF1EFEA.toInt())
        repeat(16) { k ->
            val p = Path(); var x = -s * .1f; var y = r.nextFloat() * s; p.moveTo(x, y)
            while (x < s * 1.1f) { x += s * .05f; y += (r.nextFloat() - .5f) * s * .08f; p.lineTo(x, y) }
            c.drawPath(p, stroke(alpha(if (k % 5 == 0) 0xFFC9A44C.toInt() else 0xFF6F6F78.toInt(), 50 + r.nextInt(90)), s * (.002f + r.nextFloat() * .006f)))
        }
        c.drawRect(s * .08f, s * .72f, s * .92f, s * .74f, fill(0xFFC9A44C.toInt()))
        title(c, s, name, artist, 0xFF2B2B30.toInt(), SERIF, r, 1)
    }

    private fun inkBlot(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFF4F0E8.toInt(); c.drawColor(bg)
        val col = if (r.nextBoolean()) 0xFF111111.toInt() else shade(pal[0], .5f)
        val blobs = List(14) { floatArrayOf(r.nextFloat() * s * .3f, s * (.15f + r.nextFloat() * .55f), s * (.02f + r.nextFloat() * .08f)) }
        blobs.forEach { (dx, y, z) -> c.drawCircle(s / 2 + dx, y, z, fill(col)); c.drawCircle(s / 2 - dx, y, z, fill(col)) }
        repeat(30) { val dx = r.nextFloat() * s * .4f; val y = s * (.1f + r.nextFloat() * .7f); val z = s * .006f * (1 + r.nextInt(3)); c.drawCircle(s / 2 + dx, y, z, fill(col)); c.drawCircle(s / 2 - dx, y, z, fill(col)) }
        title(c, s, name, artist, col, SERIF, r, 2)
    }

    private fun beams(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF08080B.toInt())
        val ox = s * (.2f + r.nextFloat() * .6f)
        repeat(5) { k -> val a = -.5f + k * .25f + (r.nextFloat() - .5f) * .1f; val w = s * (.03f + r.nextFloat() * .05f)
            c.drawPath(Path().apply { moveTo(ox - w * .3f, 0f); lineTo(ox + w * .3f, 0f); lineTo(ox + s * a + w * 3, s); lineTo(ox + s * a - w * 3, s); close() },
                Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 0f, 0f, s, alpha(pal[2], 160), alpha(pal[2], 0), Shader.TileMode.CLAMP) }) }
        repeat(60) { c.drawCircle(r.nextFloat() * s, r.nextFloat() * s, r.nextFloat() * 2f, fill(alpha(Color.WHITE, 80))) }
        title(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-light", Typeface.NORMAL), r, 1)
    }

    private fun windows(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        c.drawColor(0xFF0D1020.toInt())
        val cols = 6; val rows = 8; val w = s / cols
        for (i in 0 until cols) for (j in 0 until rows) {
            val lit = r.nextInt(3) == 0
            val rc = RectF(i * w + w * .15f, j * w * .75f + w * .15f, (i + 1) * w - w * .15f, (j + 1) * w * .75f - w * .1f)
            c.drawRect(rc, fill(if (lit) mix(0xFFFFD58A.toInt(), pal[2], r.nextFloat() * .4f) else 0xFF1A1E33.toInt()))
            if (lit && r.nextInt(3) == 0) c.drawRect(rc.left, rc.top, rc.right, rc.top + rc.height() * .3f, fill(alpha(Color.BLACK, 90)))
        }
        c.drawRect(0f, s * .82f, s, s, fill(0xFF06070F.toInt()))
        title(c, s, name, artist, 0xFFFFE2A6.toInt(), SANS_BOLD, r, 1)
    }

    private fun road(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val hz = s * .46f
        c.drawRect(0f, 0f, s, hz, Paint().apply { shader = LinearGradient(0f, 0f, 0f, hz, pal[1], pal[3], Shader.TileMode.CLAMP) })
        c.drawRect(0f, hz, s, s, fill(shade(pal[0], .35f)))
        val vx = s * (.4f + r.nextFloat() * .2f)
        c.drawPath(Path().apply { moveTo(vx - s * .01f, hz); lineTo(vx + s * .01f, hz); lineTo(s * .85f, s); lineTo(s * .15f, s); close() }, fill(0xFF2A2A2E.toInt()))
        var t = .05f; while (t < 1f) { val y0 = hz + (s - hz) * t * t; val y1 = hz + (s - hz) * (t + .04f) * (t + .04f); val x0 = vx + (s * .5f - vx) * t * t; val x1 = vx + (s * .5f - vx) * (t + .04f) * (t + .04f)
            c.drawLine(x0, y0, x1, y1, stroke(0xFFF2D15C.toInt(), 1f + 8f * t)); t += .09f }
        c.drawCircle(vx, hz - s * .05f, s * .08f, fill(alpha(0xFFFFF0C8.toInt(), 220)))
        title(c, s, name, artist, Color.WHITE, CONDENSED, r, 0)
    }

    private fun eye(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = pal[0]; c.drawColor(bg)
        val cx = s / 2; val cy = s * .45f; val w = s * .36f; val h = s * .2f
        val lid = Path().apply { moveTo(cx - w, cy); quadTo(cx, cy - h * 2, cx + w, cy); quadTo(cx, cy + h * 2, cx - w, cy); close() }
        c.drawPath(lid, fill(0xFFF6F2EA.toInt()))
        c.save(); c.clipPath(lid)
        c.drawCircle(cx + (r.nextFloat() - .5f) * w * .4f, cy, h * .95f, fill(pal[2])); c.drawCircle(cx, cy, h * .45f, fill(0xFF0B0B0B.toInt())); c.drawCircle(cx - h * .25f, cy - h * .25f, h * .15f, fill(Color.WHITE))
        c.restore()
        c.drawPath(lid, stroke(ink(bg), s * .012f))
        for (k in 0 until 9) { val t = k / 8f; val x = cx - w * .8f + w * 1.6f * t; val y = cy - h * (1 - (2 * t - 1) * (2 * t - 1)) * .98f
            c.drawLine(x, y, x + (x - cx) * .08f, y - s * .05f, stroke(ink(bg), s * .008f)) }
        title(c, s, name, artist, ink(bg), SERIF_BOLD, r, 2)
    }

    private fun scribbles(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFFFBF8F1.toInt(); c.drawColor(bg)
        repeat(5) { k ->
            val col = pal[k % pal.size]; val p = Path(); var x = r.nextFloat() * s; var y = r.nextFloat() * s; p.moveTo(x, y)
            repeat(40) { val nx = (x + (r.nextFloat() - .5f) * s * .25f).coerceIn(0f, s); val ny = (y + (r.nextFloat() - .5f) * s * .25f).coerceIn(0f, s * .8f); p.quadTo(x, y, (x + nx) / 2, (y + ny) / 2); x = nx; y = ny }
            c.drawPath(p, stroke(alpha(col, 200), s * (.006f + r.nextFloat() * .01f)))
        }
        text(c, name, s * .07f, s * .92f, s * .86f, s * .075f, 0xFF161616.toInt(), Typeface.create("casual", Typeface.BOLD))
        text(c, artist, s * .07f, s * .1f, s * .8f, s * .035f, 0xFF161616.toInt(), Typeface.create("casual", Typeface.NORMAL))
    }

    private fun orbits(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String) {
        val bg = 0xFF0F1115.toInt(); c.drawColor(bg)
        val cx = s / 2; val cy = s * .45f
        c.drawCircle(cx, cy, s * .06f, fill(pal[2]))
        for (k in 1..5) { val rad = s * .06f + k * s * .065f
            c.drawCircle(cx, cy, rad, stroke(alpha(Color.WHITE, 60), 1.2f))
            val a = r.nextFloat() * 2 * PI.toFloat(); c.drawCircle(cx + rad * cos(a), cy + rad * sin(a), s * (.01f + r.nextFloat() * .018f), fill(pal[k % pal.size])) }
        title(c, s, name, artist, Color.WHITE, Typeface.create("sans-serif-light", Typeface.NORMAL), r, 1)
    }

    // ---- quiet record plates (the look of LatentJam's demo covers, drawn our own way): one flat ground, a hairline frame, the artist spaced out
    // in capitals at the top, the title under it, a small catalogue line at the foot, and one calm flat scene in two or three tones ----
    private fun plate(c: Canvas, s: Float, pal: IntArray, r: Random, name: String, artist: String, scene: Int) {
        val dark = r.nextInt(4) != 0
        val base = pick(pal, r)
        val bg = if (dark) mix(shade(base, .28f), 0xFF0E1A22.toInt(), .35f) else mix(base, Color.WHITE, .78f)
        val fg = if (dark) mix(pick(pal, r), Color.WHITE, .35f) else shade(pick(pal, r), .62f)
        val fg2 = mix(fg, bg, .45f)
        c.drawColor(bg)
        val u = s / 600f
        c.drawRect(28 * u, 28 * u, s - 28 * u, s - 28 * u, stroke(alpha(fg, 97), 1.2f * u))
        fun line(t: String, y: Float, size: Float, bold: Boolean, a: Int, spacing: Float) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(fg, a); textSize = size * u; typeface = if (bold) SANS_BOLD else SANS; letterSpacing = spacing }
            var tx = t.uppercase(); while (p.measureText(tx) > s - 100 * u && tx.length > 3) tx = tx.dropLast(2) + "…"
            c.drawText(tx, 50 * u, y * u, p)
        }
        line(artist.ifBlank { name }, 78f, 24f, true, 255, .08f)
        if (artist.isNotBlank()) line(name, 108f, 14f, false, 180, .14f)
        line("PULSE / 0${1 + r.nextInt(9)}", 572f, 10f, false, 200, .3f)
        val cx = 300 * u
        when (scene) {
            // rings round a small sun, and a calm sea with drawn lines
            0 -> {
                val cy = (270 + r.nextInt(40)) * u
                listOf(175f, 139f, 103f).forEachIndexed { i, rr -> c.drawCircle(cx, cy, rr * u, stroke(alpha(fg, 50 + i * 50), 2 * u)) }
                c.drawCircle(cx, cy, 67 * u, fill(fg))
                val sea = Path().apply { moveTo(40 * u, 344 * u); quadTo(170 * u, 292 * u, 300 * u, 344 * u); quadTo(430 * u, 396 * u, 560 * u, 344 * u); lineTo(560 * u, 548 * u); lineTo(40 * u, 548 * u); close() }
                c.drawPath(sea, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 300 * u, 0f, 548 * u, fg, shade(fg, .45f), Shader.TileMode.CLAMP) })
                for (k in 0 until 6) {
                    val y = (375 + k * 28) * u
                    c.drawPath(Path().apply { moveTo(40 * u, y); quadTo(170 * u, y - 52 * u, 300 * u, y); quadTo(430 * u, y + 52 * u, 560 * u, y) }, stroke(alpha(bg, 165), 3 * u))
                }
            }
            // a low sun behind three layered hills, fine lines over the nearest one
            1 -> {
                val sx = (330 + r.nextInt(140)) * u
                c.drawCircle(sx, 214 * u, 70 * u, fill(mix(fg, Color.WHITE, .25f)))
                val tones = listOf(mix(fg, bg, .25f), fg, shade(fg, .62f))
                val tops = listOf(126f, 203f, 273f)
                tones.forEachIndexed { i, col ->
                    val y0 = (390 + i * 48) * u
                    c.drawPath(Path().apply { moveTo(50 * u, y0); quadTo((220 + i * 50) * u, tops[i] * u, 550 * u, (385 + i * 30) * u); lineTo(550 * u, 550 * u); lineTo(50 * u, 550 * u); close() }, fill(col))
                }
                for (k in 0 until 6) c.drawPath(Path().apply { moveTo(65 * u, (463 + k * 12) * u); quadTo(281 * u, (249 + k * 10) * u, 535 * u, (435 + k * 12) * u) }, stroke(alpha(bg, 82), 2 * u))
            }
            // a planet with a tilted ring and one far star
            2 -> {
                val cy = 340 * u
                c.save(); c.rotate(-28f, cx, cy)
                c.drawOval(RectF(cx - 228 * u, cy - 86 * u, cx + 228 * u, cy + 86 * u), stroke(alpha(fg, 180), 1.6f * u))
                c.drawOval(RectF(cx - 247 * u, cy - 105 * u, cx + 247 * u, cy + 105 * u), stroke(alpha(fg, 90), 1.2f * u))
                c.restore()
                c.drawCircle(cx, cy, 118 * u, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(cx - 118 * u, cy - 118 * u, cx + 118 * u, cy + 118 * u, mix(fg, Color.WHITE, .4f), shade(fg, .6f), Shader.TileMode.CLAMP) })
                // the front half of the ring passes over the planet
                c.save(); c.rotate(-28f, cx, cy)
                c.drawArc(RectF(cx - 247 * u, cy - 105 * u, cx + 247 * u, cy + 105 * u), 0f, 180f, false, stroke(bg, 10 * u))
                c.drawArc(RectF(cx - 247 * u, cy - 105 * u, cx + 247 * u, cy + 105 * u), 0f, 180f, false, stroke(fg, 2 * u))
                c.restore()
                c.drawCircle((420 + r.nextInt(80)) * u, (180 + r.nextInt(50)) * u, 9 * u, fill(mix(pick(pal, r), Color.WHITE, .3f)))
                val px = (100 + r.nextInt(40)) * u; val py = (220 + r.nextInt(40)) * u
                c.drawLine(px - 8 * u, py, px + 8 * u, py, stroke(fg, 2 * u)); c.drawLine(px, py - 8 * u, px, py + 8 * u, stroke(fg, 2 * u))
            }
            // a circle, a block with a ring cut out, an arch with three bars
            else -> {
                c.drawCircle(300 * u, 212 * u, 102 * u, fill(fg))
                c.drawRect(84 * u, 348 * u, 300 * u, 516 * u, fill(fg))
                c.drawLine(84 * u, 348 * u, 300 * u, 348 * u, stroke(bg, 18 * u))
                c.drawPath(Path().apply { moveTo(324 * u, 516 * u); lineTo(324 * u, 324 * u); arcTo(RectF(324 * u, 216 * u, 540 * u, 432 * u), 180f, 180f); lineTo(540 * u, 516 * u); close() }, fill(fg2))
                c.drawCircle(192 * u, 432 * u, 56 * u, fill(bg))
                for (k in 0 until 3) c.drawRect(366 * u, (380 + k * 39) * u, 498 * u, (398 + k * 39) * u, fill(bg))
            }
        }
    }
}
