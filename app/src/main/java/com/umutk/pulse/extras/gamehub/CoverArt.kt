package com.umutk.pulse.extras.gamehub

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin

/*
 * Box art for the games that have no picture of their own (the mini games of the page and the web games you add): drawn, never copied.
 * Each kind of game gets its own look (a neon grid, a comic burst, a Bauhaus puzzle board, letter tiles, a pitch, a road, a nebula,
 * a parchment map, a sunny hill, soft blobs), its own type face and title treatment (glow, outline, extrusion, slant, gradient),
 * the game's mark large in the middle, and the fold and the strip of a real box. The same game always gets the same box.
 */
internal object CoverArt {
    private enum class Kind { NEON, COMIC, PAPER, WORDS, SPORT, RACE, SPACE, REALM, KIDS, CALM }

    private class Title(
        val face: Typeface, val upper: Boolean, val fillTop: Int, val fillBottom: Int,
        val stroke: Int = 0, val strokeW: Float = 0f, val extrude: Int = 0, val extrudeColor: Int = 0,
        val glow: Int = 0, val skew: Float = 0f, val spacing: Float = 0f, val atTop: Boolean = false,
        val iconGlow: Int = 0, val iconTilt: Float = 0f, val accent: Int = Color.WHITE,
    )

    private fun kindOf(cat: String, r: Random): Kind = when (cat.uppercase(Locale.ROOT)) {
        "ARCADE" -> if (r.nextBoolean()) Kind.NEON else Kind.COMIC
        "HYPER" -> if (r.nextBoolean()) Kind.KIDS else Kind.NEON
        "ACTION" -> if (r.nextInt(3) == 0) Kind.NEON else Kind.COMIC
        "PUZZLE", "LOGIC", "CARDS" -> if (r.nextInt(3) == 0) Kind.WORDS else Kind.PAPER
        "WORD", "WORDS", "QUIZ" -> Kind.WORDS
        "SPORT", "SPORTS" -> Kind.SPORT
        "RACING" -> Kind.RACE
        "3D", "SPACE" -> Kind.SPACE
        "STRATEGY", "RPG" -> Kind.REALM
        "KIDS", "SIMULATION" -> if (r.nextInt(3) == 0) Kind.PAPER else Kind.KIDS
        "RHYTHM" -> if (r.nextBoolean()) Kind.NEON else Kind.CALM
        "STRESS", "CALM" -> Kind.CALM
        else -> Kind.values()[r.nextInt(Kind.values().size)]
    }

    private fun hsv(h: Float, s: Float, v: Float, a: Int = 255): Int = Color.HSVToColor(a, floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    private fun face(family: String, style: Int = Typeface.NORMAL): Typeface = Typeface.create(family, style)
    private fun aa() = Paint(Paint.ANTI_ALIAS_FLAG)

    /** The box of a game, [w] x [h] (2:3). [key] picks its colours and its variant, so the same game always looks the same. */
    fun draw(w: Int, h: Int, title: String, icon: String, cat: String, key: String): Bitmap {
        val seed = key.hashCode()
        val r = Random(seed.toLong() * 7919L + 17L)
        val kind = kindOf(cat, r)
        val hue = ((seed and 0x7fffffff) % 360).toFloat()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val wf = w.toFloat(); val hf = h.toFloat()
        val t = when (kind) {
            Kind.NEON -> neon(cv, wf, hf, hue, r)
            Kind.COMIC -> comic(cv, wf, hf, hue, r)
            Kind.PAPER -> paper(cv, wf, hf, hue, r)
            Kind.WORDS -> words(cv, wf, hf, hue, r, title)
            Kind.SPORT -> sport(cv, wf, hf, hue, r)
            Kind.RACE -> race(cv, wf, hf, hue, r)
            Kind.SPACE -> space(cv, wf, hf, hue, r)
            Kind.REALM -> realm(cv, wf, hf, hue, r)
            Kind.KIDS -> kids(cv, wf, hf, hue, r)
            Kind.CALM -> calm(cv, wf, hf, hue, r)
        }
        val mark = icon.ifEmpty { guess(title).second }
        val iconY = if (t.atTop) hf * .58f else hf * .37f
        drawIcon(cv, mark, wf / 2f, iconY, wf * .44f, t.iconGlow, t.iconTilt)
        if (t.atTop) drawTitle(cv, title, t, wf * .08f, hf * .07f, wf * .84f, hf * .25f)
        else drawTitle(cv, title, t, wf * .08f, hf * .64f, wf * .84f, hf * .26f)
        frame(cv, wf, hf, cat, t.accent)
        return bmp
    }

    // ---- backgrounds: each draws its scene and says how its title is set ----

    private fun neon(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        val sky = hsv(hue + 270, .85f, .30f)
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(hsv(hue + 250, .85f, .08f), sky, hsv(hue + 240, .9f, .06f)), floatArrayOf(0f, .56f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        p.color = 0xCCFFFFFF.toInt()
        repeat(40) { cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h * .5f, w * (.002f + r.nextFloat() * .004f), p) }
        val horizon = h * .62f
        // a sliced sun sitting on the horizon
        val sunR = w * .30f; val sx = w / 2f; val sy = horizon - sunR * .25f
        val layer = cv.saveLayer(0f, 0f, w, horizon, null)
        p.shader = LinearGradient(0f, sy - sunR, 0f, sy + sunR, hsv(hue + 55, .75f, 1f), hsv(hue + 320, .85f, 1f), Shader.TileMode.CLAMP)
        cv.drawCircle(sx, sy, sunR, p); p.shader = null
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        var y = sy; var gap = sunR * .035f
        while (y < sy + sunR) { cv.drawRect(sx - sunR, y, sx + sunR, y + gap, p); y += gap * 2.6f; gap *= 1.3f }
        p.xfermode = null
        cv.restoreToCount(layer)
        // the floor: a grid running to the horizon
        p.color = hsv(hue + 260, .9f, .07f); cv.drawRect(0f, horizon, w, h, p)
        val line = hsv(hue + 180 + r.nextInt(60), .75f, 1f)
        val g = aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .005f; color = line; setShadowLayer(w * .015f, 0f, 0f, line) }
        for (i in 0..13) { val gy = horizon + (h - horizon) * (i * i) / 169f; cv.drawLine(0f, gy, w, gy, g) }
        for (i in -9..9) cv.drawLine(w / 2f + i * w * .03f, horizon, w / 2f + i * w * .24f, h, g)
        val mono = r.nextBoolean()
        return Title(
            face = if (mono) face("monospace", Typeface.BOLD) else face("sans-serif-condensed", Typeface.BOLD_ITALIC), upper = true,
            fillTop = hsv(hue + 55, .55f, 1f), fillBottom = hsv(hue + 320, .8f, 1f), stroke = Color.WHITE, strokeW = .035f,
            glow = line, skew = if (mono) 0f else -.12f, atTop = true, iconGlow = hsv(hue + 320, .8f, 1f, 150), accent = line,
        )
    }

    private fun comic(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        val c1 = hsv(hue, .85f, 1f); val c2 = hsv(hue + 18, .95f, .82f)
        cv.drawColor(c2)
        val cx = w * .5f; val cy = h * .40f; val far = h * 1.4f
        val n = 22 + r.nextInt(8); val step = (Math.PI * 2 / n).toFloat()
        p.color = c1
        for (i in 0 until n step 2) {
            val a = i * step
            val path = Path().apply { moveTo(cx, cy); lineTo(cx + cos(a) * far, cy + sin(a) * far); lineTo(cx + cos(a + step) * far, cy + sin(a + step) * far); close() }
            cv.drawPath(path, p)
        }
        // halftone dots fading from a corner
        p.color = 0x55000000
        val cell = w * .045f
        var yy = h * .55f
        while (yy < h) {
            var xx = 0f
            while (xx < w * .6f) {
                val d = ((h - yy) / (h * .45f) + xx / (w * .6f)).coerceIn(0f, 1.6f)
                val rad = cell * .45f * (1f - d / 1.6f)
                if (rad > .5f) cv.drawCircle(xx, yy, rad, p)
                xx += cell
            }
            yy += cell
        }
        // the heavy border of a comic panel
        val b = aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .022f; color = Color.BLACK }
        cv.drawRect(w * .06f, h * .03f, w * .97f, h * .93f, b)
        val heavy = r.nextBoolean()
        return Title(
            face = if (heavy) face("sans-serif-black") else face("casual", Typeface.BOLD), upper = true,
            fillTop = 0xFFFFF59D.toInt(), fillBottom = 0xFFFFB300.toInt(), stroke = Color.BLACK, strokeW = .14f,
            extrude = 6, extrudeColor = Color.BLACK, skew = -.12f, iconGlow = 0x66FFFFFF, iconTilt = (r.nextFloat() - .5f) * 24f, accent = c1,
        )
    }

    private fun paper(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val bg = hsv(hue, .14f, .97f)
        cv.drawColor(bg)
        val pal = intArrayOf(hsv(hue, .75f, .90f), hsv(hue + 140, .65f, .75f), hsv(hue + 210, .7f, .55f), hsv(hue + 40, .8f, .95f), hsv(hue, .2f, .2f))
        val p = aa()
        val cols = 5; val cell = w / cols; val rows = (h * .6f / cell).toInt() + 1
        for (row in 0 until rows) for (col in 0 until cols) {
            val x = col * cell; val y = row * cell
            p.color = pal[r.nextInt(pal.size)]
            when (r.nextInt(6)) {
                0 -> cv.drawCircle(x + cell / 2, y + cell / 2, cell * .42f, p)
                1 -> cv.drawRect(x + cell * .1f, y + cell * .1f, x + cell * .9f, y + cell * .9f, p)
                2 -> cv.drawPath(Path().apply { moveTo(x, y + cell); lineTo(x + cell, y + cell); lineTo(x + if (r.nextBoolean()) 0f else cell, y); close() }, p)
                3 -> cv.drawArc(RectF(x - cell, y - cell, x + cell, y + cell).apply { offset(if (r.nextBoolean()) 0f else cell, if (r.nextBoolean()) 0f else cell) }, r.nextInt(4) * 90f, 90f, true, p)
                4 -> { p.style = Paint.Style.STROKE; p.strokeWidth = cell * .12f; cv.drawCircle(x + cell / 2, y + cell / 2, cell * .3f, p); p.style = Paint.Style.FILL }
                else -> {}
            }
        }
        // the lower part is a plain card for the title, with a fade over the pattern
        p.shader = LinearGradient(0f, h * .48f, 0f, h * .62f, bg and 0x00FFFFFF, bg, Shader.TileMode.CLAMP)
        cv.drawRect(0f, h * .48f, w, h, p); p.shader = null
        // the mark sits on a white disc with a soft shadow
        p.color = Color.WHITE; p.setShadowLayer(w * .03f, 0f, w * .012f, 0x55000000)
        cv.drawCircle(w / 2f, h * .37f, w * .27f, p); p.clearShadowLayer()
        val serif = r.nextBoolean()
        return Title(
            face = if (serif) face("serif", Typeface.BOLD) else face("sans-serif-black"), upper = !serif,
            fillTop = hsv(hue + 210, .6f, .25f), fillBottom = hsv(hue + 210, .7f, .15f),
            extrude = 4, extrudeColor = pal[0], accent = pal[0],
        )
    }

    private fun words(cv: Canvas, w: Float, h: Float, hue: Float, r: Random, title: String): Title {
        val p = aa()
        p.shader = LinearGradient(0f, 0f, w, h, hsv(hue + 180, .55f, .32f), hsv(hue + 200, .7f, .12f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        val letters = title.uppercase(Locale.ROOT).filter { it.isLetter() }.ifEmpty { "PLAY" }
        val tileP = aa().apply { color = 0xFFF3E9D2.toInt(); setShadowLayer(w * .01f, w * .004f, w * .006f, 0x88000000.toInt()) }
        val letP = aa().apply { color = hsv(hue + 200, .6f, .18f); typeface = face("serif-monospace", Typeface.BOLD); textAlign = Paint.Align.CENTER }
        repeat(22) { i ->
            val s = w * (.09f + r.nextFloat() * .08f)
            val x = r.nextFloat() * w; val y = r.nextFloat() * h * .62f
            cv.save(); cv.rotate((r.nextFloat() - .5f) * 50f, x, y)
            tileP.alpha = 140 + r.nextInt(100)
            cv.drawRoundRect(RectF(x - s / 2, y - s / 2, x + s / 2, y + s / 2), s * .14f, s * .14f, tileP)
            letP.textSize = s * .7f; letP.alpha = tileP.alpha
            cv.drawText(letters[i % letters.length].toString(), x, y + s * .25f, letP)
            cv.restore()
        }
        // a spotlight on the middle
        p.shader = RadialGradient(w / 2f, h * .37f, w * .5f, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        cv.drawCircle(w / 2f, h * .37f, w * .5f, p); p.shader = null
        val small = r.nextBoolean()
        return Title(
            face = if (small) face("sans-serif-smallcaps", Typeface.BOLD) else face("serif", Typeface.BOLD), upper = false,
            fillTop = 0xFFFFF8E1.toInt(), fillBottom = 0xFFFFD54F.toInt(), stroke = hsv(hue + 200, .7f, .1f), strokeW = .1f,
            extrude = 3, extrudeColor = 0xAA000000.toInt(), iconGlow = 0x55FFF8E1, accent = 0xFFFFD54F.toInt(),
        )
    }

    private fun sport(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        val court = r.nextInt(3)
        val baseHue = when (court) { 0 -> 115f; 1 -> 22f; else -> 210f }
        val stripes = 8
        for (i in 0 until stripes) {
            p.color = hsv(baseHue, .6f, if (i % 2 == 0) .55f else .48f)
            cv.drawRect(i * w / stripes, 0f, (i + 1) * w / stripes, h, p)
        }
        val ln = aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .012f; color = 0xCCFFFFFF.toInt() }
        cv.drawRect(w * .1f, h * .05f, w * .9f, h * .9f, ln)
        cv.drawLine(w * .1f, h * .37f, w * .9f, h * .37f, ln)
        cv.drawCircle(w / 2f, h * .37f, w * .22f, ln)
        cv.drawRect(w * .3f, h * .05f, w * .7f, h * .14f, ln)
        // a slanted band across the box, the way sports boxes cut through their art
        val accent = hsv(hue, .85f, .95f)
        p.color = accent
        cv.drawPath(Path().apply { moveTo(0f, h * .60f); lineTo(w, h * .54f); lineTo(w, h * .66f); lineTo(0f, h * .72f); close() }, p)
        p.color = hsv(hue + 200, .7f, .18f)
        cv.drawPath(Path().apply { moveTo(0f, h * .72f); lineTo(w, h * .66f); lineTo(w, h); lineTo(0f, h); close() }, p)
        return Title(
            face = if (r.nextBoolean()) face("sans-serif-condensed", Typeface.BOLD_ITALIC) else face("sans-serif-black", Typeface.ITALIC), upper = true,
            fillTop = Color.WHITE, fillBottom = 0xFFE0E0E0.toInt(), stroke = hsv(hue + 200, .7f, .12f), strokeW = .08f,
            extrude = 4, extrudeColor = accent, skew = -.22f, iconTilt = (r.nextFloat() - .5f) * 20f, iconGlow = 0x44FFFFFF, accent = accent,
        )
    }

    private fun race(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        val horizon = h * .46f
        p.shader = LinearGradient(0f, 0f, 0f, horizon, hsv(hue + 230, .6f, .35f), hsv(hue + 20, .8f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, horizon, p); p.shader = null
        p.color = hsv(hue + 230, .4f, .14f); cv.drawRect(0f, horizon, w, h, p)
        // the road to the horizon, with its kerbs and dashes
        p.color = 0xFF2B2B30.toInt()
        cv.drawPath(Path().apply { moveTo(w * .47f, horizon); lineTo(w * .53f, horizon); lineTo(w * 1.25f, h); lineTo(-w * .25f, h); close() }, p)
        val segs = 12
        for (i in 0 until segs) {
            val t0 = (i / segs.toFloat()); val t1 = ((i + 1) / segs.toFloat())
            val y0 = horizon + (h - horizon) * t0 * t0; val y1 = horizon + (h - horizon) * t1 * t1
            fun lx(y: Float, side: Float) = w / 2f + side * ((y - horizon) / (h - horizon)) * w * .75f + side * w * .03f
            p.color = if (i % 2 == 0) 0xFFE53935.toInt() else Color.WHITE
            for (side in floatArrayOf(-1f, 1f)) {
                val path = Path().apply { moveTo(lx(y0, side), y0); lineTo(lx(y0, side * 1.06f), y0); lineTo(lx(y1, side * 1.06f), y1); lineTo(lx(y1, side), y1); close() }
                cv.drawPath(path, p)
            }
            if (i % 2 == 0) {
                p.color = 0xEEFFFFFF.toInt()
                val hw0 = (y0 - horizon) / (h - horizon) * w * .02f + 1f; val hw1 = (y1 - horizon) / (h - horizon) * w * .02f + 1f
                cv.drawPath(Path().apply { moveTo(w / 2f - hw0, y0); lineTo(w / 2f + hw0, y0); lineTo(w / 2f + hw1, y1); lineTo(w / 2f - hw1, y1); close() }, p)
            }
        }
        // speed lines
        val s = aa().apply { strokeWidth = w * .006f; strokeCap = Paint.Cap.ROUND }
        repeat(18) {
            val y = h * (.30f + r.nextFloat() * .55f); val len = w * (.15f + r.nextFloat() * .25f)
            val x = if (r.nextBoolean()) r.nextFloat() * w * .25f else w - r.nextFloat() * w * .25f - len
            s.color = Color.argb(60 + r.nextInt(120), 255, 255, 255)
            cv.drawLine(x, y, x + len, y, s)
        }
        val accent = hsv(hue + 20, .85f, 1f)
        return Title(
            face = if (r.nextBoolean()) face("sans-serif-black", Typeface.ITALIC) else face("sans-serif-condensed", Typeface.BOLD_ITALIC), upper = true,
            fillTop = Color.WHITE, fillBottom = accent, stroke = Color.BLACK, strokeW = .1f, extrude = 3, extrudeColor = 0xAA000000.toInt(),
            skew = -.28f, atTop = true, iconGlow = 0x55FFFFFF, accent = accent,
        )
    }

    private fun space(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        cv.drawColor(0xFF04040C.toInt())
        val p = aa()
        repeat(4) {
            val x = r.nextFloat() * w; val y = r.nextFloat() * h; val rad = w * (.35f + r.nextFloat() * .45f)
            p.shader = RadialGradient(x, y, rad, hsv(hue + it * 40f, .8f, .9f, 120), 0x00000000, Shader.TileMode.CLAMP)
            cv.drawCircle(x, y, rad, p)
        }
        p.shader = null
        repeat(160) {
            p.color = Color.argb(120 + r.nextInt(135), 255, 255, 255)
            cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, w * (.0012f + r.nextFloat() * .0035f), p)
        }
        // a planet with a ring, low in a corner
        val px = if (r.nextBoolean()) w * .82f else w * .18f; val py = h * .80f; val pr = w * .30f
        p.shader = LinearGradient(px - pr, py - pr, px + pr, py + pr, hsv(hue + 150, .55f, .95f), hsv(hue + 200, .8f, .15f), Shader.TileMode.CLAMP)
        cv.drawCircle(px, py, pr, p); p.shader = null
        val ring = aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .02f; color = hsv(hue + 40, .4f, 1f, 170) }
        cv.save(); cv.rotate(-18f, px, py); cv.drawOval(RectF(px - pr * 1.7f, py - pr * .3f, px + pr * 1.7f, py + pr * .3f), ring); cv.restore()
        val glow = hsv(hue, .7f, 1f)
        return Title(
            face = if (r.nextBoolean()) face("sans-serif-light") else face("sans-serif-thin"), upper = true,
            fillTop = Color.WHITE, fillBottom = hsv(hue, .3f, 1f), glow = glow, spacing = .14f, atTop = true, iconGlow = hsv(hue, .7f, 1f, 110), accent = glow,
        )
    }

    private fun realm(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        p.shader = LinearGradient(0f, 0f, 0f, h, 0xFFF1E0B8.toInt(), 0xFFB98A52.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        // a map's hexes
        val hx = aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .004f; color = 0x405D3A1A }
        val s = w * .075f; val dx = s * 1.732f
        var row = 0; var y = 0f
        while (y < h) {
            var x = if (row % 2 == 0) 0f else dx / 2
            while (x < w + dx) {
                val path = Path()
                for (k in 0..5) { val a = Math.toRadians((60.0 * k) - 30.0); val px = x + s * cos(a).toFloat(); val py = y + s * sin(a).toFloat(); if (k == 0) path.moveTo(px, py) else path.lineTo(px, py) }
                path.close(); cv.drawPath(path, hx)
                x += dx
            }
            y += s * 1.5f; row++
        }
        p.shader = RadialGradient(w / 2f, h * .45f, h * .75f, 0x00000000, 0xAA3E2410.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        // a shield behind the mark
        val sc = hsv(hue, .65f, .55f)
        val sh = Path().apply {
            moveTo(w * .25f, h * .2f); lineTo(w * .75f, h * .2f); lineTo(w * .75f, h * .38f)
            quadTo(w * .75f, h * .52f, w * .5f, h * .58f); quadTo(w * .25f, h * .52f, w * .25f, h * .38f); close()
        }
        p.color = sc; p.setShadowLayer(w * .02f, 0f, w * .01f, 0x88000000.toInt()); cv.drawPath(sh, p); p.clearShadowLayer()
        cv.drawPath(sh, aa().apply { style = Paint.Style.STROKE; strokeWidth = w * .014f; color = 0xFFD4A537.toInt() })
        // a ribbon under the title
        p.color = hsv(hue + 180, .6f, .35f)
        cv.drawPath(Path().apply {
            moveTo(w * .02f, h * .68f); lineTo(w * .98f, h * .68f); lineTo(w * .92f, h * .77f); lineTo(w * .98f, h * .86f)
            lineTo(w * .02f, h * .86f); lineTo(w * .08f, h * .77f); close()
        }, p)
        return Title(
            face = if (r.nextBoolean()) face("serif", Typeface.BOLD) else face("serif", Typeface.BOLD_ITALIC), upper = true,
            fillTop = 0xFFFFE082.toInt(), fillBottom = 0xFFC98A1B.toInt(), stroke = 0xFF3E2410.toInt(), strokeW = .07f,
            extrude = 2, extrudeColor = 0xCC000000.toInt(), spacing = .04f, iconGlow = 0, accent = 0xFFD4A537.toInt(),
        )
    }

    private fun kids(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        p.shader = LinearGradient(0f, 0f, 0f, h, 0xFF4FC3F7.toInt(), hsv(hue, .25f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        p.color = 0xEEFFFFFF.toInt()
        repeat(3) {
            val cx = r.nextFloat() * w; val cy = h * (.06f + r.nextFloat() * .22f); val cr = w * (.06f + r.nextFloat() * .05f)
            cv.drawCircle(cx, cy, cr, p); cv.drawCircle(cx + cr, cy + cr * .2f, cr * .8f, p); cv.drawCircle(cx - cr, cy + cr * .25f, cr * .7f, p)
        }
        // a round hill the title sits on
        p.color = hsv(hue + 100, .55f, .75f)
        cv.drawCircle(w / 2f, h * 1.55f, h * .95f, p)
        p.color = hsv(hue + 100, .6f, .65f)
        cv.drawCircle(w * .1f, h * 1.6f, h * .9f, p)
        repeat(40) {
            p.color = hsv(r.nextFloat() * 360f, .75f, 1f)
            val x = r.nextFloat() * w; val y = r.nextFloat() * h * .6f; val s = w * .02f
            cv.save(); cv.rotate(r.nextFloat() * 180f, x, y); cv.drawRect(x - s, y - s / 2, x + s, y + s / 2, p); cv.restore()
        }
        val edge = hsv(hue, .8f, .7f)
        return Title(
            face = face("casual", Typeface.BOLD), upper = false, fillTop = Color.WHITE, fillBottom = 0xFFFFF9C4.toInt(),
            stroke = edge, strokeW = .16f, extrude = 4, extrudeColor = hsv(hue, .85f, .45f), iconTilt = (r.nextFloat() - .5f) * 16f,
            iconGlow = 0x66FFFFFF, accent = edge,
        )
    }

    private fun calm(cv: Canvas, w: Float, h: Float, hue: Float, r: Random): Title {
        val p = aa()
        p.shader = LinearGradient(0f, 0f, w, h, hsv(hue, .25f, 1f), hsv(hue + 60, .35f, .9f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, p); p.shader = null
        repeat(6) {
            val x = r.nextFloat() * w; val y = r.nextFloat() * h; val rad = w * (.25f + r.nextFloat() * .35f)
            p.shader = RadialGradient(x, y, rad, hsv(hue + r.nextFloat() * 90f, .45f, 1f, 170), 0x00FFFFFF, Shader.TileMode.CLAMP)
            cv.drawCircle(x, y, rad, p)
        }
        p.shader = null
        val glow = hsv(hue + 30, .5f, .55f, 200)
        return Title(
            face = if (r.nextBoolean()) face("cursive", Typeface.BOLD) else face("serif", Typeface.ITALIC), upper = false,
            fillTop = Color.WHITE, fillBottom = 0xFFF5F5F5.toInt(), glow = glow, iconGlow = 0x88FFFFFF.toInt(), accent = hsv(hue, .45f, .95f),
        )
    }

    // ---- the parts every box has ----

    private fun drawIcon(cv: Canvas, icon: String, cx: Float, cy: Float, size: Float, glow: Int, tilt: Float) {
        if (icon.isEmpty()) return
        if (glow != 0) {
            val g = aa().apply { shader = RadialGradient(cx, cy, size * .9f, glow, glow and 0x00FFFFFF, Shader.TileMode.CLAMP) }
            cv.drawCircle(cx, cy, size * .9f, g)
        }
        val p = aa().apply { textSize = size; textAlign = Paint.Align.CENTER; setShadowLayer(size * .06f, 0f, size * .04f, 0x88000000.toInt()) }
        val fm = p.fontMetrics
        cv.save(); cv.rotate(tilt, cx, cy)
        cv.drawText(icon, cx, cy - (fm.ascent + fm.descent) / 2f, p)
        cv.restore()
    }

    private fun wrap(s: String, p: Paint, width: Float): List<String> {
        val words = s.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return listOf(s)
        val out = ArrayList<String>(); var cur = ""
        for (wd in words) {
            val next = if (cur.isEmpty()) wd else "$cur $wd"
            if (cur.isNotEmpty() && p.measureText(next) > width) { out.add(cur); cur = wd } else cur = next
        }
        if (cur.isNotEmpty()) out.add(cur)
        return out
    }

    /** The name, as large as it fits in the box ([left], [top], [width], [height]) on up to three lines, in the title's treatment. */
    private fun drawTitle(cv: Canvas, text: String, t: Title, left: Float, top: Float, width: Float, height: Float) {
        val s = (if (t.upper) text.uppercase(Locale.ROOT) else text).trim().ifEmpty { "?" }
        val p = aa().apply { typeface = t.face; textSkewX = t.skew; letterSpacing = t.spacing; textAlign = Paint.Align.CENTER }
        val usable = width * (1f - kotlin.math.abs(t.skew) * .3f)
        var size = height * .52f
        var lines: List<String> = emptyList()
        while (true) {
            p.textSize = size
            lines = wrap(s, p, usable)
            val fits = lines.size <= 3 && lines.all { p.measureText(it) <= usable } && lines.size * size * 1.02f <= height
            if (fits || size < 16f) break
            size *= .92f
        }
        val lineH = size * 1.02f
        var base = top + (height - lines.size * lineH) / 2f + size * .80f
        val cx = left + width / 2f
        val off = size * .028f
        for (line in lines) {
            if (t.extrude > 0) {
                p.shader = null; p.style = Paint.Style.FILL; p.color = t.extrudeColor
                for (i in t.extrude downTo 1) cv.drawText(line, cx + i * off, base + i * off, p)
            }
            if (t.strokeW > 0f) {
                p.shader = null; p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = size * t.strokeW; p.color = t.stroke
                cv.drawText(line, cx, base, p)
            }
            p.style = Paint.Style.FILL; p.color = Color.WHITE
            p.shader = LinearGradient(0f, base - size * .75f, 0f, base, t.fillTop, t.fillBottom, Shader.TileMode.CLAMP)
            if (t.glow != 0) p.setShadowLayer(size * .16f, 0f, 0f, t.glow)
            cv.drawText(line, cx, base, p)
            p.clearShadowLayer(); p.shader = null
            base += lineH
        }
    }

    /** The fold of the box down its left edge and the strip along its foot (the strip is under the case's frame when the box is in a case). */
    private fun frame(cv: Canvas, w: Float, h: Float, cat: String, accent: Int) {
        val p = aa()
        p.shader = LinearGradient(0f, 0f, w * .05f, 0f, 0x77000000, 0x00000000, Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w * .05f, h, p); p.shader = null
        p.color = 0x30FFFFFF; cv.drawRect(w * .05f, 0f, w * .056f, h, p)
        val sh = h * .045f
        p.color = 0xEE000000.toInt(); cv.drawRect(0f, h - sh, w, h, p)
        p.color = accent; cv.drawRect(0f, h - sh, w, h - sh + h * .004f, p)
        val tp = aa().apply { color = Color.WHITE; textSize = sh * .48f; typeface = face("sans-serif-condensed", Typeface.BOLD); letterSpacing = .18f }
        cv.drawText("PULSE GAMES", w * .08f, h - sh * .32f, tp)
        if (cat.isNotEmpty()) { tp.textAlign = Paint.Align.RIGHT; tp.color = accent; cv.drawText(cat.uppercase(Locale.ROOT), w * .95f, h - sh * .32f, tp) }
    }

    /** Kind of game and a mark for it, read from its name and description (for the web games you add, which say nothing else about themselves). */
    private val GUESS: List<Pair<List<String>, Pair<String, String>>> = listOf(
        listOf("card", "poker", "solitaire", "blackjack", "kart", "iskambil", "okey") to ("CARDS" to "🃏"),
        listOf("chess", "satranç", "satranc") to ("STRATEGY" to "♟️"),
        listOf("race", "racing", "car", "drift", "kart", "road", "highway", "araba", "yarış", "yaris", "otoban") to ("RACING" to "🏎️"),
        listOf("space", "galaxy", "asteroid", "alien", "planet", "rocket", "nebula", "uzay", "gezegen", "roket") to ("3D" to "🚀"),
        listOf("zombie", "zombi", "undead") to ("ACTION" to "🧟"),
        listOf("shoot", "gun", "sniper", "war", "battle", "fight", "sword", "ninja", "savaş", "savas", "dövüş", "dovus", "kılıç", "kilic") to ("ACTION" to "⚔️"),
        listOf("dungeon", "dragon", "magic", "wizard", "rpg", "quest", "zindan", "ejderha", "büyü", "buyu") to ("RPG" to "🐉"),
        listOf("castle", "tower", "defense", "defence", "empire", "kingdom", "king", "kale", "krallık", "kule") to ("STRATEGY" to "🏰"),
        listOf("soccer", "football", "futbol", "penalty", "penaltı") to ("SPORTS" to "⚽"),
        listOf("basket", "hoop", "basketbol") to ("SPORTS" to "🏀"),
        listOf("golf") to ("SPORTS" to "⛳"),
        listOf("tennis", "tenis", "ping") to ("SPORTS" to "🎾"),
        listOf("word", "letter", "kelime", "harf", "anagram") to ("WORDS" to "🔤"),
        listOf("quiz", "trivia", "bilgi", "soru", "yarışma") to ("QUIZ" to "❓"),
        listOf("math", "number", "sayı", "sayi", "matematik") to ("PUZZLE" to "🔢"),
        listOf("sudoku", "puzzle", "match", "block", "tile", "jigsaw", "merge", "bulmaca", "blok", "eşleş") to ("PUZZLE" to "🧩"),
        listOf("snake", "yılan", "yilan") to ("ARCADE" to "🐍"),
        listOf("bird", "flappy", "kuş", "kus") to ("ARCADE" to "🐦"),
        listOf("fish", "ocean", "sea", "balık", "balik", "deniz") to ("KIDS" to "🐠"),
        listOf("cat", "kitty", "kedi") to ("KIDS" to "🐱"),
        listOf("dog", "puppy", "köpek", "kopek") to ("KIDS" to "🐶"),
        listOf("farm", "garden", "çiftlik", "ciftlik", "bahçe") to ("SIMULATION" to "🌾"),
        listOf("cook", "kitchen", "food", "burger", "pizza", "cake", "yemek", "mutfak", "pasta") to ("SIMULATION" to "🍔"),
        listOf("city", "build", "tycoon", "idle", "şehir", "sehir", "inşa") to ("SIMULATION" to "🏙️"),
        listOf("music", "piano", "rhythm", "beat", "drum", "müzik", "muzik", "ritim") to ("RHYTHM" to "🎵"),
        listOf("relax", "zen", "calm", "bubble", "pop", "rahat", "stres") to ("STRESS" to "🫧"),
        listOf("horror", "ghost", "scary", "korku", "hayalet") to ("3D" to "👻"),
        listOf("jump", "run", "platform", "zıpla", "zipla", "koş", "kos") to ("ARCADE" to "🏃"),
        listOf("ball", "pinball", "brick", "breakout", "top") to ("ARCADE" to "🔴"),
    )
    private val FALLBACK = listOf("🎮", "🕹️", "👾", "⭐", "🎲")

    fun guess(text: String): Pair<String, String> {
        val low = text.lowercase(Locale.ROOT)
        for ((keys, hit) in GUESS) for (k in keys) {
            if (Regex("(^|[^\\p{L}])" + Regex.escape(k)).containsMatchIn(low)) return hit
        }
        return "ARCADE" to FALLBACK[(text.hashCode() and 0x7fffffff) % FALLBACK.size]
    }
}
