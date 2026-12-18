package com.umutk.pulse.features

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A picture shown as a soft, blurred backdrop (a cover behind a player, a photo behind a page), made once per picture instead of blurred on every frame.
 * `Modifier.blur` blurs the whole screen-sized picture again each time anything over it redraws (the moving progress bar, lyrics, the clock): on many phones
 * that full-screen pass every frame was what made the players stutter. Here the picture is shrunk to a few dozen pixels (halved step by step, so every pixel
 * is averaged in) and drawn stretched with smoothing, which looks the same as a large blur and costs nothing per frame. It also works below Android 12,
 * where `Modifier.blur` drew nothing.
 */
@Composable
fun SoftArt(img: ImageBitmap, blur: Dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val w = (720f / blur.value.coerceAtLeast(4f)).toInt().coerceIn(6, 64)
    val soft by produceState(cached(img, w), img, w) {
        if (value == null) value = withContext(Dispatchers.Default) { runCatching { make(img, w) }.getOrNull() }
    }
    soft?.let { Image(it, null, modifier, contentScale = ContentScale.Crop, alpha = alpha) }
}

private val cache = java.util.WeakHashMap<ImageBitmap, MutableMap<Int, ImageBitmap>>()

private fun cached(img: ImageBitmap, w: Int): ImageBitmap? = synchronized(cache) { cache[img]?.get(w) }

private fun make(img: ImageBitmap, w: Int): ImageBitmap {
    cached(img, w)?.let { return it }
    var b = img.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    val tw = w.coerceAtMost(b.width.coerceAtLeast(1))
    val th = (tw.toLong() * b.height / b.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
    // halving with smoothing averages 2x2 pixels each step (a box filter); one big jump down would skip most of the picture and come out grainy
    while (b.width / 2 >= tw && b.height / 2 >= th) b = Bitmap.createScaledBitmap(b, b.width / 2, b.height / 2, true)
    b = Bitmap.createScaledBitmap(b, tw, th, true)
    // a second, larger copy smooths the steps between the few pixels when it is stretched over the screen
    val out = Bitmap.createScaledBitmap(b, tw * 4, th * 4, true).asImageBitmap()
    synchronized(cache) { cache.getOrPut(img) { HashMap() }[w] = out }
    return out
}
