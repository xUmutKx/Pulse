package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable

/** A picture of the person's own for one app or file: it is drawn in place of the app's icon (and of the icon pack's) everywhere the launcher shows that app. */
object AppIcons {
    /** The app whose icon is being chosen (the picture picker opens for it). */
    var pick by mutableStateOf<LaunchApp?>(null)
    /** The picture, GIF or video picked for [pick], waiting to be placed in the frame (IconEditor). */
    var edit by mutableStateOf<Pair<LaunchApp, Uri>?>(null)
    /** Changes when an icon is set or reset, so the drawn pictures read again. */
    var rev by mutableIntStateOf(0)
    private val cache = HashMap<String, ImageBitmap?>()

    private fun file(c: Context, pkg: String) = File(File(c.filesDir, "appicons"), pkg.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".png")

    private val movies = HashMap<String, IconMovie?>()

    private fun dir(c: Context) = File(c.filesDir, "appicons")
    private fun base(pkg: String) = pkg.replace(Regex("[^A-Za-z0-9._-]"), "_")
    private fun sheet(c: Context, pkg: String) = File(dir(c), base(pkg) + ".sheet.png")
    private fun info(c: Context, pkg: String) = File(dir(c), base(pkg) + ".anim")

    fun has(c: Context, pkg: String): Boolean = file(c, pkg).isFile

    /** The person's picture for [pkg], or null (read once, then kept until it changes). */
    fun bitmap(c: Context, pkg: String): ImageBitmap? = cache.getOrPut(pkg) {
        file(c, pkg).takeIf { it.isFile }?.let { runCatching { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }.getOrNull() }
    }

    /** The frames of a moving icon (a GIF or a video), or null for a still one. */
    fun movie(c: Context, pkg: String): IconMovie? = movies.getOrPut(pkg) {
        runCatching {
            if (!info(c, pkg).isFile) return@runCatching null
            val (n, cols, delay) = info(c, pkg).readText().split(' ').map { it.trim().toInt() }
            val all = BitmapFactory.decodeFile(sheet(c, pkg).path) ?: return@runCatching null
            val side = all.width / cols
            IconMovie(List(n) { i -> Bitmap.createBitmap(all, (i % cols) * side, (i / cols) * side, side, side).asImageBitmap() }, delay.coerceAtLeast(30))
        }.getOrNull()
    }

    /** Keeps the frames as placed in the editor as [pkg]'s icon: the first one as the still picture, more than one also as a moving icon. */
    fun save(c: Context, pkg: String, frames: List<Bitmap>, delayMs: Int) {
        if (frames.isEmpty()) return
        runCatching {
            dir(c).mkdirs()
            sheet(c, pkg).delete(); info(c, pkg).delete()
            file(c, pkg).outputStream().use { frames[0].compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (frames.size > 1) {
                val side = frames[0].width
                val cols = kotlin.math.ceil(kotlin.math.sqrt(frames.size.toDouble())).toInt()
                val all = Bitmap.createBitmap(cols * side, ((frames.size + cols - 1) / cols) * side, Bitmap.Config.ARGB_8888)
                val cv = android.graphics.Canvas(all)
                frames.forEachIndexed { i, f -> cv.drawBitmap(f, ((i % cols) * side).toFloat(), ((i / cols) * side).toFloat(), null) }
                sheet(c, pkg).outputStream().use { all.compress(Bitmap.CompressFormat.PNG, 100, it) }
                info(c, pkg).writeText("${frames.size} $cols $delayMs")
            }
        }
        cache.remove(pkg); movies.remove(pkg); rev++
    }

    fun clear(c: Context, pkg: String) { file(c, pkg).delete(); sheet(c, pkg).delete(); info(c, pkg).delete(); cache.remove(pkg); movies.remove(pkg); rev++ }
}

/** A moving icon: its square frames and how long each one stays. */
class IconMovie(val frames: List<ImageBitmap>, val delayMs: Int)

/** The person's icon for [pkg] as it looks now: a still picture, or the frame of the moving one (it moves only while the screen is in front). */
@Composable
fun rememberOwnIcon(c: Context, pkg: String): ImageBitmap? {
    val still = remember(pkg, AppIcons.rev) { AppIcons.bitmap(c, pkg) }
    val movie = remember(pkg, AppIcons.rev) { AppIcons.movie(c, pkg) } ?: return still
    var i by remember(movie) { mutableIntStateOf(0) }
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(movie, life) {
        life.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) { kotlinx.coroutines.delay(movie.delayMs.toLong()); i = (i + 1) % movie.frames.size }
        }
    }
    return movie.frames[i % movie.frames.size]
}
