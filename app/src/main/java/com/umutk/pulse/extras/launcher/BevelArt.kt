package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Pictures from Bevel95 (GPL-3.0, github.com/bevel95/bevel95, art/assets/xp): Windows XP's Luna caption bar and its caption buttons,
 * kept in assets/bevel as PNGs (scripts/bevelicons.py made the icon packs from the same project). Drawn instead of Pulse's own gradients.
 */
internal object BevelArt {
    private val cache = HashMap<String, ImageBitmap?>()

    fun pic(c: Context, name: String): ImageBitmap? = cache.getOrPut(name) {
        runCatching { c.applicationContext.assets.open("bevel/$name.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    }
}

/** The title bar's background: Luna's caption picture in the XP look (its rounded ends kept, the middle stretched), the skin's brush in the others. */
@Composable
internal fun Modifier.skinTitle(skin: WinSkin, alpha: Float = 1f): Modifier {
    if (skin.kind != "xp") return this.then(Modifier.drawBehind { drawRect(skin.title, alpha = alpha) })
    val ctx = LocalContext.current
    val cap = remember { BevelArt.pic(ctx, "xp-caption") } ?: return this.then(Modifier.drawBehind { drawRect(skin.title, alpha = alpha) })
    return this.then(Modifier.drawBehind {
        // the picture's own 29 rows fill the bar's height; its left 28 and right 35 columns keep their shape (Luna's margins)
        val h = size.height.roundToInt().coerceAtLeast(1)
        val k = h / 29f
        val l = (28 * k).roundToInt(); val r = (35 * k).roundToInt(); val w = size.width.roundToInt()
        val mid = (w - l - r).coerceAtLeast(0)
        fun part(sx: Int, sw: Int, dx: Int, dw: Int) {
            if (dw > 0) drawImage(cap, IntOffset(sx, 0), IntSize(sw, 29), IntOffset(dx, 0), IntSize(dw, h), alpha = alpha, filterQuality = FilterQuality.Low)
        }
        part(0, 28, 0, minOf(l, w))
        part(28, 3, l, mid)
        if (w > l) part(31, 35, w - r, r)
    })
}

/** An XP caption button with Luna's own picture: [i] 0 minimise, 1 maximise (restore when [restore]), 2 close; darker while pressed. */
@Composable
internal fun LunaCaptionButton(i: Int, restore: Boolean = false, onClick: () -> Unit): Boolean {
    val ctx = LocalContext.current
    val src = remember { MutableInteractionSource() }
    val down by src.collectIsPressedAsState()
    val name = when (i) { 0 -> "minimize"; 1 -> if (restore) "restore" else "maximize"; else -> "close" }
    val pic = remember(name, down) { BevelArt.pic(ctx, "xp-$name-${if (down) 2 else 0}") } ?: return false
    Image(pic, null, Modifier.padding(end = 2.dp).size(22.dp).clickable(interactionSource = src, indication = null, onClick = onClick), filterQuality = FilterQuality.Low)
    return true
}
