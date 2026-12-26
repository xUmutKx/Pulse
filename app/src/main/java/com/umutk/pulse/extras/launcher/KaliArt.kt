package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Kali's own artwork, taken from the kali-themes package (Offensive Security, GPL-3.0+, gitlab.com/kalilinux/packages/kali-themes):
 * assets/kali/xfwm4 holds the Kali-Dark window buttons, assets/kali/plymouth the boot splash, assets/kali/panel-menu.png the Whisker button.
 */
object KaliArt {
    private val cache = HashMap<String, ImageBitmap?>()
    fun bitmap(ctx: Context, path: String): ImageBitmap? = synchronized(cache) {
        cache.getOrPut(path) { runCatching { com.umutk.pulse.extras.store.PackAssets.open(ctx, com.umutk.pulse.extras.store.PackAssets.LINUX, "kali/$path").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull() }
    }
    /** xfwm4's Kali-Dark title bar colour and its active / inactive title text, from its themerc and title PNGs. */
    val title get() = KaliConf.title
    val activeText get() = KaliConf.titleInk
    val inactiveText get() = KaliConf.idleInk
}

/** One of xfwm4 Kali-Dark's caption buttons (0 hide, 1 maximise, 2 close), its active, prelight and pressed pictures as the real theme swaps them. */
@Composable
internal fun KaliXfwmButton(i: Int, onClick: () -> Unit) = KaliXfwmButton(when (i) { 0 -> "hide"; 1 -> "maximize"; else -> "close" }, onClick)

/** The same by the button's name (stick and shade too), in the picked theme's colour and light or dark set. */
@Composable
internal fun KaliXfwmButton(name: String, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val src = remember { MutableInteractionSource() }
    val hover by src.collectIsHoveredAsState()
    val press by src.collectIsPressedAsState()
    val state = when { press -> "pressed"; hover -> "prelight"; else -> "active" }
    Box(Modifier.size(28.dp, 30.dp).hoverable(src).clickable(src, null, onClick = onClick), contentAlignment = Alignment.Center) {
        val col = if (name == "close") KaliConf.colour().lowercase() else ""
        val b = (if (col.isNotEmpty()) KaliArt.bitmap(ctx, "xfwm4/$name-$state-$col.png") else if (KaliConf.light()) KaliArt.bitmap(ctx, "xfwm4/light/$name-$state.png") else null) ?: KaliArt.bitmap(ctx, "xfwm4/$name-$state.png") ?: KaliArt.bitmap(ctx, "xfwm4/$name-active.png")
        if (b != null) Image(b, null, Modifier.size(20.dp), filterQuality = FilterQuality.Medium)
    }
}
