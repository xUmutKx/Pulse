package com.umutk.pulse.extras.music

import com.umutk.pulse.extras.music.poweramp.songName
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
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
import com.umutk.pulse.extras.music.poweramp.displayName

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
    class Pick(val genre: Genre? = null, val background: Int? = null, val layout: Int? = null, val title: Boolean = true, val scene: Int? = null, val people: Boolean = true)

    /**
     * The kinds of cover: 0 a graphic (a big 3D shape), 1 a figure in coloured smoke, 2 a figure under a stage light, 3 a figure on a horizon at sunset,
     * 4 a concert (the crowd from behind, the band small on a lit stage), 5 the instruments on an empty stage (drums, a guitar on its stand, a microphone, an amplifier),
     * 6 the first kind of cover ([CoverArtClassic]: a plain patterned background with small things of the genre scattered over it),
     * 7 a graffiti wall (bricks, sprayed signs, the name as a tag; [CoverItems]).
     */
    const val SCENES = 32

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

    /**
     * The cover of [t], [size] pixels square. [variant] 0 is the song's own; any other number draws another. [pick] fixes some choices.
     * [person]: a picture of a person with no background (from the net, when that setting is on) used in the scenes in place of the drawn figure.
     */
    fun make(t: Track, size: Int = 512, variant: Int = 0, pick: Pick? = null, person: Bitmap? = null): Bitmap {
        // each song its own cover, named with its own title and artist: the album tag is often the folder's name ("Download", "Music"), which every song of the folder shared
        val base = (t.shownArtist() + "|" + t.songName() + "|song").hashCode().toLong()
        // a new variant is a new random stream, so nothing of the last cover carries over
        val r = Random(base * 1_000_003L + variant * 7_919L + 17)
        val g = pick?.genre ?: genreOf(t)
        val pal = palettes.getValue(g).let { it[r.nextInt(it.size)] }.let { p -> if (r.nextBoolean()) p else intArrayOf(p[0], p[1], p[3], p[2], p[4]) }
        // a person in a third of them at most; none when people are turned off (the cover window, or Settings)
        // the covers without a scene (graphics, the classic ones, graffiti walls) come most
        // the kinds that suit the genre (landscapes, paintings, photographs, posters ...) with the graphic covers and scenes; every kind can still come by chance in a new variant
        // every kind can come to any song, at random (not by genre); the ledger below keeps them from repeating
        val pool = (if (pick?.people != false) listOf(0, 6, 7, 5, 1, 2, 3, 4) else listOf(0, 6, 7, 5)) + CoverScenes.KINDS
        // the song's own cover: each album takes the kind used least so far (kept on disk), so the covers of a library differ; other variants are left to chance
        val scene = pick?.scene ?: (if (variant == 0) CoverLedger.kindFor(base.toString(), pool.distinct(), r) else null) ?: pool[r.nextInt(pool.size)]
        if (scene in CoverScenes.KINDS) {
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val name = t.displayName().take(30)
            CoverScenes.draw(scene, Canvas(out), size.toFloat(), pal, r, if (pick?.title == false) "" else name, if (pick?.title == false) "" else t.shownArtist().take(36))
            return out
        }
        if (scene == 6) return CoverArtClassic.make(t, size, r, g)
        if (scene == 7) return CoverItems.wall(t, size, palettes.getValue(g).let { it[r.nextInt(it.size)] }, r, g)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val s = size.toFloat()
        if (scene != 0) {
            when (scene) { 1 -> smokeScene(cv, s, pal, r, g, person); 2 -> stageScene(cv, s, pal, r, g, person); 4 -> concertScene(cv, s, pal, r, g); 5 -> gearScene(cv, s, pal, r, g); else -> horizonScene(cv, s, pal, r, g, person) }
            finish(cv, s, r)
            if (pick?.title != false) albumTitle(cv, s, t, pal, r, scene)
            return bmp
        }
        background(cv, s, pal, r, pick?.background ?: r.nextInt(9))
        val layout = pick?.layout ?: r.nextInt(3)
        // the centrepiece: large and in the middle (a little off it in the layouts that leave room for the title)
        val cx = s / 2 + (if (layout == 2) (r.nextFloat() - .5f) * s * .12f else 0f)
        val cy = s * (if (layout == 1) .42f else .46f)
        val hs = s * (.24f + r.nextFloat() * .08f)
        // its glow behind it, then the thing itself with a soft shadow
        glow(cv, cx, cy, hs * 1.5f, pal[2 + r.nextInt(3)])
        // the centrepiece: a 3D shape, or (in a third) an instrument in colour
        if (r.nextInt(3) == 0) CoverItems.instrument(cv, cx, cy, hs * 1.05f, pal, r, g) else heroes.getValue(g).let { it[r.nextInt(it.size)] }(cv, cx, cy, hs, pal, r)
        // three to five small things around it, kept off the middle
        val acc = accents.getValue(g)
        repeat(3 + r.nextInt(3)) { i ->
            val a = (i / 5f + r.nextFloat() * .15f) * 2f * PI.toFloat() + r.nextFloat()
            val d = hs * (1.35f + r.nextFloat() * .45f)
            val x = (cx + cos(a) * d).coerceIn(s * .08f, s * .92f); val y = (cy + sin(a) * d).coerceIn(s * .08f, s * (if (pick?.title == false) .9f else .66f))
            cv.save(); cv.rotate(r.nextFloat() * 60f - 30f, x, y)
            // now and then a small instrument or a sprayed sign among the small things
            when (r.nextInt(6)) {
                0 -> CoverItems.instrument(cv, x, y, s * (.06f + r.nextFloat() * .03f), pal, r, g)
                1 -> CoverItems.spray(cv, x, y, s * (.04f + r.nextFloat() * .03f), pal[2 + r.nextInt(3)], r)
                else -> acc[r.nextInt(acc.size)](cv, x, y, s * (.04f + r.nextFloat() * .05f), pal[2 + r.nextInt(3)], r)
            }
            cv.restore()
        }
        if (pick?.title != false) { if (r.nextInt(3) == 0) shapedTitle(cv, s, t, pal, r, bottom = true) else title(cv, s, t, pal, r, layout) }
        return bmp
    }

    // ---- the scenes (a person in a place, as on real albums) --------------------------------------------------------------------------------------------------

    /** Grain and a vignette over a finished scene, so it reads as a photograph. */
    private fun finish(c: Canvas, s: Float, r: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat((s * 5).toInt()) { p.color = if (r.nextBoolean()) Color.WHITE else Color.BLACK; p.alpha = 8 + r.nextInt(18); c.drawPoint(r.nextFloat() * s, r.nextFloat() * s, p) }
        p.shader = RadialGradient(s / 2, s / 2, s * .78f, intArrayOf(0, 0, 0xB0000000.toInt()), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, s, s, p)
    }

    /** Soft clouds of smoke, rising: blurred ovals in [col], thicker at the bottom. */
    private fun smoke(c: Canvas, s: Float, col: Int, r: Random, n: Int, alphaMax: Int, yTop: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(n) {
            val y = yTop + r.nextFloat() * (s * 1.05f - yTop); val k = (y - yTop) / (s - yTop + 1f)
            val w = s * (.18f + r.nextFloat() * .35f); val h = w * (.35f + r.nextFloat() * .4f)
            val x = s * (.1f + r.nextFloat() * .8f) + sin(y / s * 9f) * s * .08f
            p.color = alpha(shade(col, .8f + r.nextFloat() * .6f), (alphaMax * (.35f + .65f * k) * (.5f + r.nextFloat() * .5f)).toInt())
            p.maskFilter = BlurMaskFilter(w * .45f, BlurMaskFilter.Blur.NORMAL)
            c.drawOval(RectF(x - w / 2, y - h / 2, x + w / 2, y + h / 2), p)
        }
    }

    private fun smokeScene(c: Canvas, s: Float, pal: IntArray, r: Random, g: Genre, person: Bitmap?) {
        // near black, the colour of the smoke deep in it
        val smokeCol = pal[2 + r.nextInt(3)]
        c.drawRect(0f, 0f, s, s, Paint().apply { shader = LinearGradient(0f, 0f, 0f, s, shade(pal[1], .35f), shade(smokeCol, .18f), Shader.TileMode.CLAMP) })
        smoke(c, s, smokeCol, r, 26, 120, s * .15f)
        // a light behind the figure
        glow(c, s / 2, s * .52f, s * .42f, smokeCol)
        figure(c, s, s / 2 + (r.nextFloat() - .5f) * s * .2f, s * .98f, s * (.62f + r.nextFloat() * .12f), r, g, Color.BLACK, smokeCol, person, pal)
        // smoke in front of the legs, for depth
        smoke(c, s, smokeCol, r, 10, 70, s * .7f)
    }

    private fun stageScene(c: Canvas, s: Float, pal: IntArray, r: Random, g: Genre, person: Bitmap?) {
        val light = if (r.nextInt(3) == 0) 0xFFFFF4D6.toInt() else pal[2 + r.nextInt(3)]
        c.drawColor(shade(pal[1], .25f))
        val cx = s * (.4f + r.nextFloat() * .2f)
        // the beam: from a small spot at the top to a wide pool on the floor
        val beam = Path().apply { moveTo(cx - s * .04f, -s * .02f); lineTo(cx + s * .04f, -s * .02f); lineTo(cx + s * .34f, s * .93f); lineTo(cx - s * .34f, s * .93f); close() }
        c.drawPath(beam, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 0f, 0f, s, alpha(light, 150), alpha(light, 25), Shader.TileMode.CLAMP); maskFilter = BlurMaskFilter(s * .03f, BlurMaskFilter.Blur.NORMAL) })
        c.drawOval(RectF(cx - s * .38f, s * .86f, cx + s * .38f, s * 1.0f), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx, s * .93f, s * .38f, alpha(light, 170), alpha(light, 0), Shader.TileMode.CLAMP) })
        // dust in the light
        val d = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(70) { val y = r.nextFloat() * s * .9f; val half = s * .04f + (s * .3f) * (y / s); d.color = alpha(light, 40 + r.nextInt(120)); c.drawCircle(cx + (r.nextFloat() * 2 - 1) * half, y, s * (.002f + r.nextFloat() * .004f), d) }
        smoke(c, s, light, r, 8, 45, s * .5f)
        figure(c, s, cx, s * .93f, s * (.6f + r.nextFloat() * .1f), r, g, 0xFF0A0A0A.toInt(), light, person, pal)
    }

    private fun horizonScene(c: Canvas, s: Float, pal: IntArray, r: Random, g: Genre, person: Bitmap?) {
        val hz = s * (.62f + r.nextFloat() * .12f)
        // the sky from deep at the top to the light near the ground
        c.drawRect(0f, 0f, s, hz, Paint().apply { shader = LinearGradient(0f, 0f, 0f, hz, intArrayOf(shade(pal[1], .5f), pal[3], pal[2]), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP) })
        // the sun, cut by bars in some (as on old record sleeves)
        val sr = s * (.16f + r.nextFloat() * .1f); val sx = s * (.3f + r.nextFloat() * .4f)
        glow(c, sx, hz - sr * .3f, sr * 2.4f, pal[4])
        c.save(); c.clipRect(0f, 0f, s, hz)
        c.drawCircle(sx, hz - sr * .3f, sr, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, hz - sr * 1.3f, 0f, hz + sr * .7f, shade(pal[4], 1.1f), pal[2], Shader.TileMode.CLAMP) })
        if (r.nextBoolean()) { val bar = Paint().apply { shader = LinearGradient(0f, 0f, 0f, hz, pal[3], pal[2], Shader.TileMode.CLAMP) }; var y = hz - sr * .6f; var h = s * .006f; while (y < hz) { c.drawRect(0f, y, s, y + h, bar); y += s * .03f; h *= 1.35f } }
        c.restore()
        // the ground, dark, with the light of the sky on its far edge
        c.drawRect(0f, hz, s, s, Paint().apply { shader = LinearGradient(0f, hz, 0f, s, shade(pal[2], .35f), shade(pal[1], .12f), Shader.TileMode.CLAMP) })
        c.drawLine(0f, hz, s, hz, Paint().apply { color = alpha(pal[4], 140); strokeWidth = s * .003f })
        // a small figure on the horizon, its shadow long on the ground
        val fx = s * (.25f + r.nextFloat() * .5f); val fh = s * (.2f + r.nextFloat() * .12f); val foot = hz + fh * .12f
        val who = r.nextLong()   // the shadow is the same person
        c.save(); c.translate(fx, foot); c.scale(1f, -.35f); c.skew(-.9f, 0f); c.translate(-fx, -foot)
        figure(c, s, fx, foot, fh, Random(who), g, alpha(Color.BLACK, 120), 0, null, pal, rim = false)
        c.restore()
        figure(c, s, fx, foot, fh, Random(who), g, 0xFF060606.toInt(), pal[4], person, pal)
    }

    /**
     * A person, drawn in code as a silhouette (or the picture from the net when there is one): hair (long, short, curly, a bun), clothes (a jacket, a long coat,
     * a skirt, a hat) and a pose (hands in pockets, singing into a microphone, playing a guitar, arms up). [rim] lights its edge with [light].
     */
    private fun figure(c: Canvas, s: Float, x0: Float, foot: Float, h: Float, r: Random, g: Genre, col: Int, light: Int, person: Bitmap?, pal: IntArray, rim: Boolean = true) {
        val layer = Bitmap.createBitmap(c.width, c.height, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        if (person != null) {
            // the picture fits the figure's height, its feet at [foot]; toned to the scene's two colours
            val k = h / person.height; val w = person.width * k
            val cm = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            val tone = android.graphics.ColorMatrix(floatArrayOf(
                ((light shr 16) and 255) / 255f * .9f, 0f, 0f, 0f, 8f, 0f, ((light shr 8) and 255) / 255f * .9f, 0f, 0f, 8f, 0f, 0f, (light and 255) / 255f * .9f, 0f, 8f, 0f, 0f, 0f, 1f, 0f))
            cm.postConcat(tone)
            lc.drawBitmap(person, null, RectF(x0 - w / 2, foot - h, x0 + w / 2, foot), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(cm) })
        } else drawPerson(lc, x0, foot, h, r, g, col)
        if (rim && light != 0) {
            // the light behind the figure: its outline, blurred, in the light's colour
            val glowP = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(h * .025f, BlurMaskFilter.Blur.OUTER) }
            val off = IntArray(2); val edge = layer.extractAlpha(glowP, off)
            c.drawBitmap(edge, off[0].toFloat(), off[1].toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(shade(light, 1.3f), 230) })
            edge.recycle()
        }
        c.drawBitmap(layer, 0f, 0f, null)
        layer.recycle()
    }

    /** A limb from (x1, y1) to (x2, y2), [w1] wide at the start and [w2] at the end, with rounded ends (so joints are smooth). */
    private fun limb(c: Canvas, p: Paint, x1: Float, y1: Float, x2: Float, y2: Float, w1: Float, w2: Float) {
        val dx = x2 - x1; val dy = y2 - y1; val l = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(.01f); val nx = -dy / l; val ny = dx / l
        c.drawPath(Path().apply { moveTo(x1 + nx * w1 / 2, y1 + ny * w1 / 2); lineTo(x2 + nx * w2 / 2, y2 + ny * w2 / 2); lineTo(x2 - nx * w2 / 2, y2 - ny * w2 / 2); lineTo(x1 - nx * w1 / 2, y1 - ny * w1 / 2); close() }, p)
        c.drawCircle(x1, y1, w1 / 2, p); c.drawCircle(x2, y2, w2 / 2, p)
    }

    /**
     * A person as a silhouette, in the proportions of a real body (about seven and a half heads tall): an oval head on a neck, shoulders rounding into
     * a chest, a waist and hips; arms and legs that narrow from shoulder to wrist and hip to ankle, bent at the elbows and knees; hands and shoes.
     */
    private fun drawPerson(c: Canvas, x0: Float, foot: Float, h: Float, r: Random, g: Genre, col: Int) {
        val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
        fun y(v: Float) = foot - h * v
        val pose = when (g) { Genre.ROCK -> listOf(2, 3, 1, 0); Genre.JAZZ -> listOf(1, 2, 0, 0); Genre.HIPHOP -> listOf(1, 3, 0, 0); Genre.CLASSICAL -> listOf(0, 0, 1, 2); else -> listOf(0, 1, 3, 2) }[r.nextInt(4)]
        val hair = r.nextInt(4); val clothes = r.nextInt(4); val lean = (r.nextFloat() - .5f) * h * .02f
        val hx = x0 + lean; val hy = y(.93f); val hrx = h * .052f; val hry = h * .064f
        // legs: hip, knee, ankle; trousers keep them wide to the ankle, bare legs under a skirt narrow
        val spread = h * (.03f + r.nextFloat() * .045f); val bare = clothes == 2
        for (sd in listOf(-1f, 1f)) {
            val hipX = x0 + sd * h * .048f; val kneeX = x0 + sd * (h * .035f + spread * .5f); val ankX = x0 + sd * (h * .03f + spread)
            limb(c, f, hipX, y(.5f), kneeX, y(.27f), h * .085f, h * (if (bare) .05f else .062f))
            limb(c, f, kneeX, y(.27f), ankX, y(.04f), h * (if (bare) .05f else .06f), h * (if (bare) .03f else .05f))
            // the shoe, pointing a little outwards
            c.drawPath(Path().apply { moveTo(ankX - h * .025f, y(.05f)); quadTo(ankX + sd * h * .02f, y(.065f), ankX + sd * h * .06f, y(.012f)); lineTo(ankX + sd * h * .06f, y(0f)); lineTo(ankX - sd * h * .025f, y(0f)); close() }, f)
        }
        // the body: rounded shoulders, chest, waist, hips (a jacket to the hips, a long coat to the knees, a skirt flaring from the waist)
        val sh = h * .118f
        c.drawPath(Path().apply {
            moveTo(hx - h * .03f, y(.835f))
            cubicTo(hx - sh * .7f, y(.83f), hx - sh, y(.815f), hx - sh, y(.775f))
            quadTo(hx - sh * .95f, y(.68f), x0 - h * .082f, y(.6f))
            when (clothes) {
                1 -> { quadTo(x0 - h * .11f, y(.45f), x0 - h * .135f, y(.3f)); lineTo(x0 + h * .135f, y(.3f)); quadTo(x0 + h * .11f, y(.45f), x0 + h * .082f, y(.6f)) }
                2 -> { lineTo(x0 - h * .165f, y(.33f)); quadTo(x0, y(.3f), x0 + h * .165f, y(.33f)); lineTo(x0 + h * .082f, y(.6f)) }
                else -> { quadTo(x0 - h * .1f, y(.5f), x0 - h * .1f, y(.44f)); lineTo(x0 + h * .1f, y(.44f)); quadTo(x0 + h * .1f, y(.5f), x0 + h * .082f, y(.6f)) }
            }
            quadTo(hx + sh * .95f, y(.68f), hx + sh, y(.775f))
            cubicTo(hx + sh, y(.815f), hx + sh * .7f, y(.83f), hx + h * .03f, y(.835f))
            close()
        }, f)
        // the neck and the head
        c.drawPath(Path().apply { moveTo(hx - h * .022f, y(.885f)); lineTo(hx + h * .022f, y(.885f)); lineTo(hx + h * .03f, y(.83f)); lineTo(hx - h * .03f, y(.83f)); close() }, f)
        c.drawOval(RectF(hx - hrx, hy - hry, hx + hrx, hy + hry), f)
        // hair
        when (hair) {
            0 -> c.drawPath(Path().apply {   // long, falling behind the shoulders
                moveTo(hx - hrx * 1.1f, hy - hry * .2f); cubicTo(hx - hrx * 1.3f, hy + hry * 1.2f, hx - hrx * 1.5f, y(.8f), hx - hrx * 1.2f, y(.76f))
                lineTo(hx + hrx * 1.2f, y(.76f)); cubicTo(hx + hrx * 1.5f, y(.8f), hx + hrx * 1.3f, hy + hry * 1.2f, hx + hrx * 1.1f, hy - hry * .2f)
                addOval(RectF(hx - hrx * 1.12f, hy - hry * 1.12f, hx + hrx * 1.12f, hy + hry * .5f), Path.Direction.CW) }, f)
            1 -> c.drawOval(RectF(hx - hrx * 1.06f, hy - hry * 1.12f, hx + hrx * 1.06f, hy + hry * .15f), f)   // short
            2 -> repeat(10) { i -> val a = i / 10f * 2f * PI.toFloat(); c.drawCircle(hx + cos(a) * hrx * .95f, hy - hry * .25f + sin(a) * hry * .8f, hrx * .5f, f) }   // curly
            else -> { c.drawCircle(hx, hy - hry * 1.15f, hrx * .48f, f); c.drawOval(RectF(hx - hrx * 1.06f, hy - hry * 1.08f, hx + hrx * 1.06f, hy + hry * .1f), f) }   // a bun
        }
        if (clothes == 3) {   // a hat: a brim and a pinched crown
            c.drawOval(RectF(hx - hrx * 2.1f, hy - hry * .75f, hx + hrx * 2.1f, hy - hry * .45f), f)
            c.drawPath(Path().apply { moveTo(hx - hrx * 1.15f, hy - hry * .6f); lineTo(hx - hrx * 1.05f, hy - hry * 1.55f); quadTo(hx, hy - hry * 1.35f, hx + hrx * 1.05f, hy - hry * 1.55f); lineTo(hx + hrx * 1.15f, hy - hry * .6f); close() }, f)
        }
        // arms: shoulder, elbow, wrist, a hand
        val shY = y(.79f)
        fun arm(sd: Float, ex: Float, ey: Float, wx: Float, wy: Float) {
            val sx = hx + sd * (sh - h * .02f)
            limb(c, f, sx, shY, ex, ey, h * .058f, h * .042f); limb(c, f, ex, ey, wx, wy, h * .042f, h * .03f)
            c.drawOval(RectF(wx - h * .02f, wy - h * .026f, wx + h * .02f, wy + h * .026f), f)
        }
        when (pose) {
            0 -> { arm(-1f, x0 - h * .14f, y(.62f), x0 - h * .095f, y(.47f)); arm(1f, x0 + h * .14f, y(.62f), x0 + h * .095f, y(.47f)) }   // hands in pockets
            1 -> {   // singing: one hand at the mouth with the microphone, a stand in front
                arm(1f, hx + h * .15f, y(.66f), hx + h * .05f, y(.855f))
                c.drawRoundRect(RectF(hx + h * .02f, y(.905f), hx + h * .065f, y(.86f)), h * .02f, h * .02f, f)
                arm(-1f, x0 - h * .16f, y(.63f), x0 - h * .2f, y(.5f))
                val st = Paint(f).apply { style = Paint.Style.STROKE; strokeWidth = h * .011f; strokeCap = Paint.Cap.ROUND }
                c.drawLine(hx + h * .07f, y(.87f), x0 + h * .13f, y(0f), st)
                for (d in listOf(-1f, 1f)) c.drawLine(x0 + h * .13f, y(.04f), x0 + h * .13f + d * h * .05f, y(0f), st)
            }
            2 -> {   // a guitar across the body: a body of two rounds, the neck to the left, the hands on the neck and the strings
                val gx = x0 + h * .02f; val gy = y(.5f)
                c.save(); c.rotate(24f, gx, gy)
                c.drawPath(Path().apply {
                    addOval(RectF(gx - h * .005f, gy - h * .1f, gx + h * .19f, gy + h * .1f), Path.Direction.CW)
                    addOval(RectF(gx - h * .13f, gy - h * .075f, gx + h * .03f, gy + h * .075f), Path.Direction.CW)
                    addRect(gx - h * .42f, gy - h * .016f, gx - h * .1f, gy + h * .016f, Path.Direction.CW)
                    addRoundRect(RectF(gx - h * .49f, gy - h * .028f, gx - h * .41f, gy + h * .028f), h * .01f, h * .01f, Path.Direction.CW)
                }, f)
                c.restore()
                arm(-1f, x0 - h * .19f, y(.67f), x0 - h * .3f, y(.62f)); arm(1f, x0 + h * .15f, y(.62f), x0 + h * .07f, y(.5f))
            }
            else -> { arm(-1f, x0 - h * .18f, y(.9f), x0 - h * .23f, y(1.02f)); arm(1f, x0 + h * .18f, y(.9f), x0 + h * .23f, y(1.02f)) }   // arms up
        }
    }

    /** A layer drawn by [draw] (a figure, an instrument), with the light behind it on its edge (its outline blurred in [light]). */
    private fun rimmed(c: Canvas, light: Int, blur: Float, draw: (Canvas) -> Unit) {
        val layer = Bitmap.createBitmap(c.width, c.height, Bitmap.Config.ARGB_8888)
        draw(Canvas(layer))
        if (light != 0) {
            val off = IntArray(2); val edge = layer.extractAlpha(Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.OUTER) }, off)
            c.drawBitmap(edge, off[0].toFloat(), off[1].toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(shade(light, 1.3f), 230) })
            edge.recycle()
        }
        c.drawBitmap(layer, 0f, 0f, null); layer.recycle()
    }

    /** Beams of light from the top of the stage, crossing, in the palette's colours. */
    private fun beams(c: Canvas, s: Float, pal: IntArray, r: Random, n: Int, floor: Float) {
        repeat(n) {
            val col = pal[2 + r.nextInt(3)]; val x = s * (.1f + r.nextFloat() * .8f); val to = x + (r.nextFloat() - .5f) * s * 1.1f; val w = s * (.06f + r.nextFloat() * .12f)
            c.drawPath(Path().apply { moveTo(x - s * .012f, -2f); lineTo(x + s * .012f, -2f); lineTo(to + w, floor); lineTo(to - w, floor); close() },
                Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 0f, 0f, floor, alpha(col, 170), alpha(col, 10), Shader.TileMode.CLAMP); maskFilter = BlurMaskFilter(s * .012f, BlurMaskFilter.Blur.NORMAL) })
            c.drawCircle(x, 0f, s * .025f, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(x, 0f, s * .05f, Color.WHITE, alpha(col, 0), Shader.TileMode.CLAMP) })
        }
    }

    /** A concert seen from the crowd: beams and haze over a lit stage with the band small on it, the heads and raised hands of the crowd black in front. */
    private fun concertScene(c: Canvas, s: Float, pal: IntArray, r: Random, g: Genre) {
        c.drawColor(shade(pal[1], .2f))
        val stageY = s * (.56f + r.nextFloat() * .08f)
        beams(c, s, pal, r, 4 + r.nextInt(4), stageY)
        smoke(c, s, pal[2 + r.nextInt(3)], r, 14, 70, s * .25f)
        // the stage: a lit edge, the band on it (two to four, small, lit from behind)
        val light = pal[2 + r.nextInt(3)]
        c.drawRect(0f, stageY, s, s, Paint().apply { color = shade(pal[1], .12f) })
        c.drawRect(0f, stageY - s * .004f, s, stageY + s * .006f, Paint().apply { color = alpha(light, 200) })
        val band = 2 + r.nextInt(3); val bh = s * (.2f + r.nextFloat() * .05f)
        for (i in 0 until band) { val x = s * (.2f + .6f * (i + .5f) / band) + (r.nextFloat() - .5f) * s * .05f; rimmed(c, light, bh * .03f) { drawPerson(it, x, stageY, bh, Random(r.nextLong()), g, 0xFF050505.toInt()) } }
        // the light of the stage spills over the crowd, so the heads stand black against it
        c.drawRect(0f, stageY, s, s, Paint().apply { shader = LinearGradient(0f, stageY, 0f, s, alpha(light, 150), alpha(light, 20), Shader.TileMode.CLAMP) })
        smoke(c, s, light, r, 8, 60, stageY)
        // phones held up: small white lights in the crowd
        val d = Paint(Paint.ANTI_ALIAS_FLAG)
        // the crowd: rows of heads and shoulders, nearer rows bigger and lower, some hands up
        val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        for (row in 0 until 4) {
            val hr = s * (.026f + row * .012f); val y = stageY + s * .07f + row * s * .1f
            var x = -hr + r.nextFloat() * hr
            while (x < s + hr) {
                val yy = y + (r.nextFloat() - .5f) * hr * .8f
                c.drawCircle(x, yy, hr, f)
                c.drawRoundRect(RectF(x - hr * 1.9f, yy + hr * .8f, x + hr * 1.9f, s + hr), hr, hr, f)
                if (r.nextInt(5) == 0) { st.strokeWidth = hr * .55f; val side = if (r.nextBoolean()) 1 else -1; val hx = x + side * hr * (1.5f + r.nextFloat()); val hy = yy - hr * (2.5f + r.nextFloat() * 1.5f)
                    c.drawLine(x + side * hr * 1.3f, yy + hr, hx, hy, st); c.drawCircle(hx, hy, hr * .38f, f)
                    if (r.nextInt(3) == 0) { d.color = alpha(Color.WHITE, 230); d.setShadowLayer(hr * .6f, 0f, 0f, Color.WHITE); c.drawRect(hx - hr * .25f, hy - hr * .9f, hx + hr * .25f, hy - hr * .3f, d); d.clearShadowLayer() } }
                x += hr * (2.6f + r.nextFloat() * 1.4f)
            }
        }
    }

    /** The instruments on an empty stage under a light: a drum kit, a guitar on its stand, a microphone on its stand, an amplifier. */
    private fun gearScene(c: Canvas, s: Float, pal: IntArray, r: Random, g: Genre) {
        val light = if (r.nextInt(3) == 0) 0xFFFFF0D0.toInt() else pal[2 + r.nextInt(3)]
        c.drawColor(shade(pal[1], .22f))
        val floor = s * (.8f + r.nextFloat() * .06f)
        // a back curtain in folds, faint in the light
        val fold = Paint(Paint.ANTI_ALIAS_FLAG)
        var x = 0f; while (x < s) { fold.shader = LinearGradient(x, 0f, x + s / 14, 0f, intArrayOf(shade(pal[1], .18f), shade(light, .28f), shade(pal[1], .18f)), null, Shader.TileMode.CLAMP); c.drawRect(x, 0f, x + s / 14, floor, fold); x += s / 14 }
        beams(c, s, intArrayOf(0, 0, light, light, light), r, 2, floor)
        c.drawRect(0f, floor, s, s, Paint().apply { shader = LinearGradient(0f, floor, 0f, s, shade(light, .25f), shade(pal[1], .08f), Shader.TileMode.CLAMP) })
        c.drawOval(RectF(s * .1f, floor - s * .03f, s * .9f, floor + s * .08f), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(s / 2, floor + s * .02f, s * .4f, alpha(light, 150), alpha(light, 0), Shader.TileMode.CLAMP) })
        smoke(c, s, light, r, 8, 50, s * .55f)
        val k = s * (.72f + r.nextFloat() * .12f)
        val dark = 0xFF070707.toInt()
        rimmed(c, light, s * .01f) { cc ->
            val f = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dark }
            val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dark; style = Paint.Style.STROKE; strokeWidth = s * .008f; strokeCap = Paint.Cap.ROUND }
            // three of the four, each in its own third; the drums (the widest) in the middle when they are there
            val pick3 = listOf(0, 1, 2, 3).shuffled(r).take(3)
            val order = if (0 in pick3) listOf(pick3.first { it != 0 }, 0, pick3.last { it != 0 }) else pick3
            val slots = listOf(s * .2f, s * .52f, s * .82f)
            order.forEachIndexed { i, kind ->
                val cx = slots[i]
                when (kind) {
                    0 -> {   // the drum kit: the bass drum, two toms, a snare, two cymbals on stands
                        val bd = k * .13f
                        cc.drawCircle(cx, floor - bd, bd, f)
                        cc.drawCircle(cx, floor - bd, bd * .8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .006f; color = alpha(light, 120) })
                        cc.drawOval(RectF(cx - bd * 1.05f, floor - bd * 2.35f, cx - bd * .1f, floor - bd * 1.75f), f); cc.drawOval(RectF(cx + bd * .1f, floor - bd * 2.35f, cx + bd * 1.05f, floor - bd * 1.75f), f)
                        cc.drawRect(cx + bd * 1.15f, floor - bd * 1.3f, cx + bd * 1.9f, floor - bd * .9f, f); cc.drawLine(cx + bd * 1.5f, floor - bd * .9f, cx + bd * 1.5f, floor, st)
                        for (sd in listOf(-1, 1)) { val sx = cx + sd * bd * 1.7f; cc.drawLine(sx, floor, sx, floor - bd * 2.9f, st); cc.drawOval(RectF(sx - bd * .75f, floor - bd * 3.0f, sx + bd * .75f, floor - bd * 2.82f), f) }
                    }
                    1 -> {   // a guitar on its stand, leaning
                        cc.save(); cc.rotate(-12f, cx, floor)
                        val gh = k * .34f
                        cc.drawCircle(cx, floor - gh * .2f, gh * .17f, f); cc.drawCircle(cx, floor - gh * .42f, gh * .13f, f)
                        cc.drawRect(cx - gh * .025f, floor - gh, cx + gh * .025f, floor - gh * .45f, f); cc.drawRoundRect(RectF(cx - gh * .045f, floor - gh * 1.1f, cx + gh * .045f, floor - gh * .97f), gh * .02f, gh * .02f, f)
                        cc.restore()
                        cc.drawLine(cx - k * .05f, floor, cx, floor - k * .1f, st); cc.drawLine(cx + k * .05f, floor, cx, floor - k * .1f, st)
                    }
                    2 -> {   // a microphone on its stand (a boom arm in some)
                        val mh = k * .42f
                        cc.drawLine(cx, floor, cx, floor - mh, st)
                        for (sd in listOf(-1f, 0f, 1f)) cc.drawLine(cx, floor - k * .02f, cx + sd * k * .05f, floor, st)
                        val top = if (r.nextBoolean()) { cc.drawLine(cx, floor - mh, cx + k * .1f, floor - mh - k * .06f, st); PointF(cx + k * .1f, floor - mh - k * .06f) } else PointF(cx, floor - mh)
                        cc.drawRoundRect(RectF(top.x - k * .016f, top.y - k * .05f, top.x + k * .016f, top.y + k * .005f), k * .016f, k * .016f, f)
                    }
                    else -> {   // an amplifier: a box with its grille and knobs
                        val aw = k * .2f; val ah = k * .17f
                        cc.drawRoundRect(RectF(cx - aw / 2, floor - ah, cx + aw / 2, floor), aw * .05f, aw * .05f, f)
                        cc.drawRect(cx - aw * .42f, floor - ah * .72f, cx + aw * .42f, floor - ah * .1f, Paint().apply { color = alpha(light, 45) })
                        repeat(5) { i -> cc.drawCircle(cx - aw * .3f + i * aw * .15f, floor - ah * .86f, aw * .025f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alpha(light, 160) }) }
                    }
                }
            }
        }
    }

    /**
     * Shaped words: the name on an arc, on a wave, in tall outlined letters stacked, or in 3D (pushed back in a darker shade); the artist small with them.
     * [bottom] keeps them in the lower part (the graphic covers), else at the top.
     */
    private fun shapedTitle(c: Canvas, s: Float, t: Track, pal: IntArray, r: Random, bottom: Boolean) {
        val name = t.displayName().take(24)
        val artist = t.shownArtist().take(30)
        val face = faces[r.nextInt(faces.size)]
        val ink = if (lum(pal[0]) + lum(pal[1]) > .9f) 0xFF161616.toInt() else Color.WHITE
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; color = ink; textAlign = Paint.Align.CENTER; setShadowLayer(s * .01f, 0f, s * .004f, 0x88000000.toInt()) }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(face, Typeface.NORMAL); color = alpha(ink, 210); textAlign = Paint.Align.CENTER; letterSpacing = .25f; textSize = s * .03f }
        val y0 = if (bottom) s * .8f else s * .2f
        when (r.nextInt(4)) {
            0 -> {   // on an arc, over the top (or under, at the bottom)
                val text = name.uppercase(); p.textSize = s * .085f; p.letterSpacing = .12f
                val rad = s * .38f; val oval = RectF(s / 2 - rad, (if (bottom) s * .45f else s * .14f) - 0f, s / 2 + rad, (if (bottom) s * .45f else s * .14f) + rad * 2)
                val path = Path().apply { if (bottom) addArc(RectF(s / 2 - rad, s * .92f - rad * 2, s / 2 + rad, s * .92f), 160f, -140f) else addArc(oval, 200f, 140f) }
                val len = android.graphics.PathMeasure(path, false).length
                while (p.measureText(text) > len * .95f && p.textSize > s * .03f) p.textSize *= .93f
                c.drawTextOnPath(text, path, 0f, 0f, p)
                if (artist.isNotBlank()) c.drawText(artist.uppercase(), s / 2, if (bottom) s * .95f else s * .21f, small)
            }
            1 -> {   // on a wave
                val text = name; p.textSize = s * .09f
                val path = Path().apply { moveTo(s * .06f, y0); var x = s * .06f; while (x <= s * .94f) { lineTo(x, y0 + sin((x / s) * 2.2f * PI.toFloat() * 2f) * s * .035f); x += s / 80 } }
                val len = android.graphics.PathMeasure(path, false).length
                while (p.measureText(text) > len * .95f && p.textSize > s * .03f) p.textSize *= .93f
                c.drawTextOnPath(text, path, 0f, 0f, p)
                if (artist.isNotBlank()) c.drawText(artist.uppercase(), s / 2, y0 + (if (bottom) s * .09f else s * .085f), small)
            }
            2 -> {   // tall outlined letters, the words stacked
                val words = name.uppercase().split(' ').filter { it.isNotBlank() }.take(3).ifEmpty { listOf(name.uppercase()) }
                val o = Paint(p).apply { style = Paint.Style.STROKE; strokeWidth = s * .006f; textSize = s * .14f; textScaleX = .8f; letterSpacing = .02f; clearShadowLayer() }
                words.forEach { w -> while (o.measureText(w) > s * .88f && o.textSize > s * .04f) o.textSize *= .93f }
                val lh = o.textSize * .92f; var y = if (bottom) s * .93f - lh * (words.size - 1) else s * .06f + lh
                words.forEachIndexed { i, w -> if (i == words.lastIndex) c.drawText(w, s / 2, y, Paint(o).apply { style = Paint.Style.FILL }) else c.drawText(w, s / 2, y, o); y += lh }
                if (artist.isNotBlank()) c.drawText(artist.uppercase(), s / 2, if (bottom) s * .93f - lh * words.size + lh * .2f else y + s * .01f, small)
            }
            else -> {   // in 3D: the letters pushed back in a darker shade of a colour of the palette
                val text = name; p.textSize = s * .11f; p.clearShadowLayer()
                while (p.measureText(text) > s * .86f && p.textSize > s * .03f) p.textSize *= .93f
                val path = Path(); p.getTextPath(text, 0, text.length, s / 2, y0 + p.textSize * .35f, path)
                val col = pal[2 + r.nextInt(3)]
                val depth = (p.textSize * .14f).toInt().coerceAtLeast(3); val side = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade(col, .4f) }; val m = Matrix()
                for (i in depth downTo 1) { m.setTranslate(i * .7f, i * .9f); val q = Path(path); q.transform(m); c.drawPath(q, side) }
                c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shade(col, 1.25f) })
                c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = s * .003f; color = 0x88FFFFFF.toInt() })
                if (artist.isNotBlank()) c.drawText(artist.uppercase(), s / 2, y0 + (if (bottom) s * .1f else -s * .07f), small)
            }
        }
    }

    /** The words of a scene, set as on an album: the artist large at the top, the name small under it, or both small in a corner, or the name across the bottom. */
    private fun albumTitle(c: Canvas, s: Float, t: Track, pal: IntArray, r: Random, scene: Int) {
        val name = t.displayName().take(30)
        val artist = t.shownArtist().take(30)
        val ink = Color.WHITE
        val face = faces[r.nextInt(faces.size)]
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; color = ink; setShadowLayer(s * .01f, 0f, s * .004f, 0x99000000.toInt()) }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(face, Typeface.NORMAL); color = alpha(ink, 215); letterSpacing = .25f; setShadowLayer(s * .008f, 0f, s * .003f, 0x99000000.toInt()) }
        fun fit(p: Paint, text: String, max: Float) { while (p.measureText(text) > max && p.textSize > s * .025f) p.textSize *= .93f }
        // a tall figure (smoke, stage) keeps the bottom free: the words go at the top there
        if (r.nextInt(5) < 2) { shapedTitle(c, s, t, pal, r, bottom = false); return }
        when (r.nextInt(if (scene == 3) 3 else 2)) {
            0 -> {   // the artist across the top, wide, the name small under it
                val a = (artist.ifBlank { name }).uppercase()
                big.textSize = s * .11f; big.textAlign = Paint.Align.CENTER; big.letterSpacing = .08f; fit(big, a, s * .86f)
                c.drawText(a, s / 2, s * .06f + big.textSize, big)
                if (artist.isNotBlank()) { small.textSize = s * .034f; small.textAlign = Paint.Align.CENTER; fit(small, name.uppercase(), s * .8f); c.drawText(name.uppercase(), s / 2, s * .1f + big.textSize + small.textSize, small) }
            }
            1 -> {   // both small in the top left corner
                small.textAlign = Paint.Align.LEFT; small.textSize = s * .036f; small.letterSpacing = .18f
                val a = artist.ifBlank { name }.uppercase(); fit(small, a, s * .8f); c.drawText(a, s * .06f, s * .09f, small)
                if (artist.isNotBlank()) { val n = Paint(small).apply { color = alpha(ink, 170); textSize = s * .03f; typeface = Typeface.create("serif", Typeface.ITALIC); letterSpacing = .05f }; c.drawText(name, s * .06f, s * .09f + n.textSize * 1.6f, n) }
            }
            else -> {   // the name across the bottom, the artist small over it
                big.textSize = s * .085f; big.textAlign = Paint.Align.CENTER; fit(big, name, s * .88f)
                c.drawText(name, s / 2, s * .93f, big)
                if (artist.isNotBlank()) { small.textSize = s * .03f; small.textAlign = Paint.Align.CENTER; fit(small, artist.uppercase(), s * .8f); c.drawText(artist.uppercase(), s / 2, s * .93f - big.textSize * 1.05f, small) }
            }
        }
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
        val name = t.displayName().take(30)
        val artist = t.shownArtist().take(36)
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
