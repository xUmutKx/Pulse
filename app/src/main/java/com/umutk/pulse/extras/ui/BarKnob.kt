package com.umutk.pulse.extras.ui

import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import java.io.File

/**
 * The knob of a progress bar (YTXTube and the video player): a comet with a waving rainbow tail, or a picture of the person's own (a GIF moves).
 * The picture is copied into the app once and shared by both players.
 */
object BarKnob {
    /** Changes when a new picture is chosen, so the players read it again. */
    var rev by mutableIntStateOf(0)

    fun file(c: Context) = File(c.filesDir, "bar_knob")

    /** Copies the picked picture (any image, a GIF too) into the app. */
    fun choose(c: Context, uri: Uri): Boolean = runCatching {
        c.contentResolver.openInputStream(uri)?.use { i -> file(c).outputStream().use { i.copyTo(it) } } != null
    }.getOrDefault(false).also { if (it) rev++ }

    /** The picture as a drawable: an animated one (it runs by itself) on Android 9 and newer, else the first frame. */
    @Composable
    fun rememberDrawable(): Drawable? {
        val c = LocalContext.current
        return remember(rev) {
            val f = file(c)
            if (!f.isFile) null
            else if (android.os.Build.VERSION.SDK_INT >= 28) runCatching {
                android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(f)).also { d ->
                    (d as? android.graphics.drawable.AnimatedImageDrawable)?.let { it.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE; it.start() }
                }
            }.getOrNull()
            else runCatching { android.graphics.drawable.BitmapDrawable(c.resources, android.graphics.BitmapFactory.decodeFile(f.path)) }.getOrNull()
        }
    }
}

/** The comet: a white head with a [color] middle and a tail of six colour bands behind it, each part of the tail a little wave ([wave] 0..1 runs on). */
fun DrawScope.drawComet(x: Float, y: Float, r: Float, color: Color, wave: Float, left: Float = 0f) {
    val bands = listOf(0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF0A84FF, 0xFFAF52DE)
    val tail = (r * 5f).coerceAtMost(x - left)
    val band = r * 2f / bands.size
    val steps = 6
    if (tail > 0f) for (i in 0 until steps) {
        val x0 = x - tail + tail * i / steps
        val w = tail / steps + 1f
        val dy = kotlin.math.sin((i / steps.toFloat() + wave) * 2f * Math.PI.toFloat()) * r * .25f
        bands.forEachIndexed { b, col -> drawRect(Color(col).copy(alpha = .35f + .65f * i / steps), Offset(x0, y - r + b * band + dy), Size(w, band)) }
    }
    drawCircle(Color.White, radius = r, center = Offset(x, y))
    drawCircle(color, radius = r * .6f, center = Offset(x, y))
}

/** The person's own picture as the knob, [h] tall, its width as the picture's shape asks; [wave] is read so a GIF is drawn again on every frame. */
fun DrawScope.drawKnobPicture(d: Drawable, x: Float, y: Float, h: Float, wave: Float) {
    if (wave < -1f) return
    val iw = d.intrinsicWidth.coerceAtLeast(1); val ih = d.intrinsicHeight.coerceAtLeast(1)
    val w = h * iw / ih
    drawIntoCanvas { cv ->
        d.setBounds((x - w / 2f).toInt(), (y - h / 2f).toInt(), (x + w / 2f).toInt(), (y + h / 2f).toInt())
        d.draw(cv.nativeCanvas)
    }
}

/** The cat knob: twelve frames side by side in assets/ytx/knob_cat.png (64 x 42 each), one frame every 70 ms. */
object CatKnob {
    const val FRAMES = 12
    const val FRAME_MS = 120L
    @Volatile private var sheet: androidx.compose.ui.graphics.ImageBitmap? = null
    fun sheet(c: Context): androidx.compose.ui.graphics.ImageBitmap? = sheet ?: runCatching {
        c.assets.open("ytx/knob_cat.png").use { android.graphics.BitmapFactory.decodeStream(it) }?.asImageBitmap()
    }.getOrNull()?.also { sheet = it }
}

/** One frame of the cat, [h] tall, centred on ([x], [y]); drawn sharp (pixel art). */
fun DrawScope.drawCat(sheet: androidx.compose.ui.graphics.ImageBitmap, frame: Int, x: Float, y: Float, h: Float) {
    val fw = sheet.width / CatKnob.FRAMES; val fh = sheet.height
    val w = h * fw / fh
    drawImage(sheet, androidx.compose.ui.unit.IntOffset((frame % CatKnob.FRAMES) * fw, 0), androidx.compose.ui.unit.IntSize(fw, fh),
        androidx.compose.ui.unit.IntOffset((x - w / 2f).toInt(), (y - h / 2f).toInt()), androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
        filterQuality = androidx.compose.ui.graphics.FilterQuality.None)
}

/** The cat's own rainbow: six flat bands from [left] to [x], in steps that go up and down as the cat runs ([frame] moves them). */
fun DrawScope.drawCatRainbow(left: Float, x: Float, y: Float, h: Float, frame: Int) {
    if (x <= left) return
    val bands = longArrayOf(0xFFFF0000, 0xFFFF9900, 0xFFFFFF00, 0xFF33FF00, 0xFF0099FF, 0xFF6633FF)
    val band = h / bands.size
    val step = (h * .9f).coerceAtLeast(4f)
    var x1 = x
    var k = 0
    while (x1 > left) {
        val x0 = maxOf(left, x1 - step)
        // the steps go as far up as down, so the rainbow's middle stays on [y] (the bar's line)
        val dy = if (((k + frame / 2) and 1) == 0) -band * .25f else band * .25f
        bands.forEachIndexed { b, col -> drawRect(Color(col), Offset(x0, y - h / 2f + b * band + dy), Size(x1 - x0 + .5f, band + .5f)) }
        x1 = x0; k++
    }
}

/** The figures that can be the knob besides the cat; each is drawn in code (no picture files), one frame of its small motion per [frame]. */
val MASCOTS = listOf("rocket", "star", "heart", "ghost", "fish", "bolt")

/** One figure of [MASCOTS], [h] tall, centred on ([x], [y]). */
fun DrawScope.drawMascot(kind: String, x: Float, y: Float, h: Float, frame: Int) {
    val u = h / 10f
    val bob = if (frame % 2 == 0) 0f else u * .5f
    fun P(build: androidx.compose.ui.graphics.Path.() -> Unit, c: Color) = drawPath(androidx.compose.ui.graphics.Path().apply(build), c)
    val cy = y - bob
    when (kind) {
        "rocket" -> {
            // a flame, a body, a window and two fins; the flame flickers
            val fl = if (frame % 2 == 0) 3f else 2.2f
            P({ moveTo(x - 4 * u, cy - u); lineTo(x - (4 + fl) * u, cy); lineTo(x - 4 * u, cy + u); close() }, Color(0xFFFFB300))
            P({ moveTo(x - 4 * u, cy - 2.2f * u); quadraticTo(x + 4 * u, cy - 2.6f * u, x + 6 * u, cy); quadraticTo(x + 4 * u, cy + 2.6f * u, x - 4 * u, cy + 2.2f * u); close() }, Color(0xFFEDEDED))
            P({ moveTo(x - 3 * u, cy - 2f * u); lineTo(x - 4.5f * u, cy - 4.2f * u); lineTo(x - u, cy - 2.4f * u); close() }, Color(0xFFE53935))
            P({ moveTo(x - 3 * u, cy + 2f * u); lineTo(x - 4.5f * u, cy + 4.2f * u); lineTo(x - u, cy + 2.4f * u); close() }, Color(0xFFE53935))
            drawCircle(Color(0xFF42A5F5), u * 1.1f, Offset(x + u, cy))
        }
        "star" -> {
            val pts = (0 until 10).map { i -> val a = (-90 + i * 36 + (if (frame % 2 == 0) 0 else 6)) * Math.PI / 180.0; val r = if (i % 2 == 0) 5f * u else 2.1f * u; Offset(x + (r * kotlin.math.cos(a)).toFloat(), cy + (r * kotlin.math.sin(a)).toFloat()) }
            P({ moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }, Color(0xFFFFD54F))
        }
        "heart" -> {
            val s = if (frame % 2 == 0) 1f else 1.1f
            P({ moveTo(x, cy + 4.2f * u * s); cubicTo(x - 7 * u * s, cy - u * s, x - 3 * u * s, cy - 5 * u * s, x, cy - 2 * u * s); cubicTo(x + 3 * u * s, cy - 5 * u * s, x + 7 * u * s, cy - u * s, x, cy + 4.2f * u * s); close() }, Color(0xFFFF4F7B))
        }
        "ghost" -> {
            P({ moveTo(x - 3.5f * u, cy + 4 * u); lineTo(x - 3.5f * u, cy - u); quadraticTo(x - 3.5f * u, cy - 4.5f * u, x, cy - 4.5f * u); quadraticTo(x + 3.5f * u, cy - 4.5f * u, x + 3.5f * u, cy - u); lineTo(x + 3.5f * u, cy + 4 * u)
                lineTo(x + 1.75f * u, cy + (if (frame % 2 == 0) 2.6f else 3.4f) * u); lineTo(x, cy + 4 * u); lineTo(x - 1.75f * u, cy + (if (frame % 2 == 0) 3.4f else 2.6f) * u); close() }, Color(0xFFF5F5F5))
            drawCircle(Color(0xFF212121), u * .6f, Offset(x - 1.3f * u, cy - u)); drawCircle(Color(0xFF212121), u * .6f, Offset(x + 1.3f * u, cy - u))
        }
        "fish" -> {
            val t = if (frame % 2 == 0) 1f else .75f
            P({ moveTo(x - 2 * u, cy); lineTo(x - 5 * u, cy - 2.6f * u * t); lineTo(x - 5 * u, cy + 2.6f * u * t); close() }, Color(0xFFFF8A65))
            P({ moveTo(x - 3 * u, cy); quadraticTo(x, cy - 4 * u, x + 5 * u, cy); quadraticTo(x, cy + 4 * u, x - 3 * u, cy); close() }, Color(0xFFFFB74D))
            drawCircle(Color(0xFF212121), u * .55f, Offset(x + 2.8f * u, cy - .6f * u))
        }
        else -> { // bolt
            val g = if (frame % 2 == 0) 1f else 1.12f
            P({ moveTo(x + u * g, cy - 5 * u * g); lineTo(x - 3 * u * g, cy + .6f * u); lineTo(x - .2f * u, cy + .6f * u); lineTo(x - u * g, cy + 5 * u * g); lineTo(x + 3 * u * g, cy - .8f * u); lineTo(x + .2f * u, cy - .8f * u); close() }, Color(0xFFFFEB3B))
        }
    }
}
