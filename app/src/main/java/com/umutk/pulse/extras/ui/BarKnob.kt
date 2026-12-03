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
        val dy = if (((k + frame / 2) and 1) == 0) 0f else band * .5f
        bands.forEachIndexed { b, col -> drawRect(Color(col), Offset(x0, y - h / 2f + b * band + dy), Size(x1 - x0 + .5f, band + .5f)) }
        x1 = x0; k++
    }
}
