package com.umutk.pulse.features

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Small, sharp previews of wallpapers. A preview is decoded off the main thread at the size it is drawn (never the whole 4K picture),
 * scaled down in halving steps with filtering so it stays crisp, and kept in memory: scrolling the Appearance page or opening it again
 * decodes nothing. The full picture is read only for the look's own background.
 */
object WallThumbs {
    private val cache = object : android.util.LruCache<String, ImageBitmap>(MemCaches.sized(24 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }.also { MemCaches.add(it) }

    fun cached(key: String): ImageBitmap? = cache.get(key)
    fun trim() { cache.evictAll() }

    /** Sizes are rounded up to steps of 64 px, so a few pixels of layout change do not decode the picture again. */
    fun bucket(px: Int): Int = if (px <= 0) 0 else ((px + 63) / 64) * 64

    /**
     * Decodes the picture (a content or file uri, a file, or a drawable) so it covers [w] x [h]: read with the biggest sample size that
     * still leaves twice the target, then halved with filtering, then scaled once to the exact size.
     */
    fun decode(ctx: Context, uri: String?, file: File?, res: Int, w: Int, h: Int): ImageBitmap? {
        if (w <= 0 || h <= 0) return null
        fun read(o: BitmapFactory.Options): Bitmap? = when {
            uri != null -> ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, o) }
            file != null -> BitmapFactory.decodeFile(file.path, o)
            res != 0 -> BitmapFactory.decodeResource(ctx.resources, res, o)
            else -> null
        }
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read(b)
        val bw = b.outWidth; val bh = b.outHeight
        if (bw <= 0 || bh <= 0) return null
        // the size that covers the box with the picture's own shape
        val s = maxOf(w.toFloat() / bw, h.toFloat() / bh).coerceAtMost(1f)
        val tw = (bw * s).toInt().coerceAtLeast(1); val th = (bh * s).toInt().coerceAtLeast(1)
        var sample = 1
        while (bw / (sample * 2) >= tw * 2 && bh / (sample * 2) >= th * 2) sample *= 2
        var bmp = read(BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }) ?: return null
        while (bmp.width / 2 >= tw && bmp.height / 2 >= th) {
            val n = Bitmap.createScaledBitmap(bmp, bmp.width / 2, bmp.height / 2, true)
            if (n !== bmp) bmp.recycle()
            bmp = n
        }
        if (bmp.width != tw || bmp.height != th) {
            val n = Bitmap.createScaledBitmap(bmp, tw, th, true)
            if (n !== bmp) bmp.recycle()
            bmp = n
        }
        bmp.prepareToDraw()
        return bmp.asImageBitmap()
    }

    /** The preview for [key] at [w] x [h]: from memory at once, else decoded on a background thread by [load]. */
    @Composable
    fun rememberThumb(key: String?, w: Int, h: Int, load: (Context) -> ImageBitmap?): ImageBitmap? {
        val ctx = LocalContext.current
        val k = if (key == null || w <= 0 || h <= 0) null else "$key@${w}x$h"
        return produceState(k?.let { cached(it) }, k) {
            if (k == null) return@produceState
            value = cached(k) ?: withContext(Dispatchers.IO) { runCatching { load(ctx.applicationContext) }.getOrNull()?.also { cache.put(k, it) } }
        }.value
    }
}

/** A stock picture (with its higher-quality version when one is downloaded) as a small preview filling the box, cropped to fill. */
@Composable
fun WallResThumb(resId: Int, modifier: Modifier = Modifier) {
    val packs by com.umutk.pulse.extras.store.StoreInstaller.rev.collectAsState()
    val orient = LocalConfiguration.current.orientation
    var size by remember { mutableStateOf(IntSize.Zero) }
    val w = WallThumbs.bucket(size.width); val h = WallThumbs.bucket(size.height)
    val img = WallThumbs.rememberThumb(if (resId == 0) null else "r$resId|$packs|$orient", w, h) { c ->
        WallThumbs.decode(c, null, com.umutk.pulse.extras.store.HdWalls.file(c, resId), resId, w, h)
    }
    Box(modifier.onSizeChanged { size = it }) {
        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/**
 * A look's wallpaper as a small preview (the theme cards, the picked picture above the grid): the user's own picture or the picked stock one,
 * placed with the editor's position and zoom. Decoded in the background at the size drawn; draws nothing for looks without a picture.
 */
@Composable
fun ThemeWallThumb(lookId: String, modifier: Modifier = Modifier) {
    val uri = themeWallpaper(lookId)
    val orient = LocalConfiguration.current.orientation
    val res = if (uri == null) remember(lookId, orient, WallSel.idx[lookId]) { builtinWall(lookId) } else null
    if (uri == null && res == null) return
    val packs by com.umutk.pulse.extras.store.StoreInstaller.rev.collectAsState()
    val x = themeWallPos(lookId, "x"); val y = themeWallPos(lookId, "y"); val z = themeWallPos(lookId, "z")
    var size by remember { mutableStateOf(IntSize.Zero) }
    // a zoomed-in crop needs more pixels to stay sharp
    val zz = z.coerceIn(1f, 3f)
    val w = WallThumbs.bucket((size.width * zz).toInt()); val h = WallThumbs.bucket((size.height * zz).toInt())
    val img = WallThumbs.rememberThumb("${uri ?: "r$res"}|$packs|$orient", w, h) { c ->
        WallThumbs.decode(c, uri, res?.let { com.umutk.pulse.extras.store.HdWalls.file(c, it) }, res ?: 0, w, h)
    }
    androidx.compose.foundation.Canvas(modifier.onSizeChanged { size = it }) { img?.let { with(Backdrop) { drawBackdrop(it, x, y, z) } } }
}

/** One bundled picture by its drawable name, as a small preview (the Windows 11 background packs). */
@Composable
fun WallNameThumb(name: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val res = remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName) }
    WallResThumb(res, modifier)
}
