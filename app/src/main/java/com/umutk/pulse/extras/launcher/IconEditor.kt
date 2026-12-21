package com.umutk.pulse.extras.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.PButton
import com.umutk.pulse.PLoader
import com.umutk.pulse.WinAlert
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FRAMES = 36          // a moving icon holds at most this many frames
private const val SRC = 360            // the longer side of a frame while it is placed
private const val OUT = 192            // the side of the saved icon
private const val MAX_MS = 4000L       // the first seconds of a GIF or video that are taken

private class Source(val frames: List<Bitmap>, val delayMs: Int)

private fun small(b: Bitmap): Bitmap {
    val k = SRC.toFloat() / maxOf(b.width, b.height)
    return if (k >= 1f) b else Bitmap.createScaledBitmap(b, maxOf(1, (b.width * k).toInt()), maxOf(1, (b.height * k).toInt()), true)
}

/** The frames of what was picked: one for a photo, several for a GIF or a video. Blocking. */
@Suppress("DEPRECATION")
private fun load(c: Context, uri: Uri): Source? = runCatching {
    val mime = c.contentResolver.getType(uri).orEmpty()
    if (mime.startsWith("video/")) {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(c, uri)
            val len = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L).coerceIn(1L, MAX_MS)
            val step = maxOf(100L, len / FRAMES)
            val out = ArrayList<Bitmap>()
            var t = 0L
            while (t < len && out.size < FRAMES) {
                r.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST)?.let { out += small(it) }
                t += step
            }
            if (out.isEmpty()) null else Source(out, step.toInt())
        } finally { runCatching { r.release() } }
    } else {
        val bytes = c.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val gif = if (bytes.size > 3 && String(bytes, 0, 3) == "GIF") android.graphics.Movie.decodeByteArray(bytes, 0, bytes.size) else null
        if (gif != null && gif.duration() > 0) {
            val len = minOf(gif.duration().toLong(), MAX_MS)
            val step = maxOf(80L, len / FRAMES)
            val full = Bitmap.createBitmap(gif.width(), gif.height(), Bitmap.Config.ARGB_8888)
            val cv = android.graphics.Canvas(full)
            val out = ArrayList<Bitmap>()
            var t = 0L
            while (t < len && out.size < FRAMES) {
                full.eraseColor(0); gif.setTime(t.toInt()); gif.draw(cv, 0f, 0f)
                out += small(full).let { if (it === full) full.copy(Bitmap.Config.ARGB_8888, false) else it }
                t += step
            }
            Source(out, step.toInt())
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= SRC) sample *= 2
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })?.let { Source(listOf(small(it)), 100) }
        }
    }
}.getOrNull()

/** The frame as it stands in a square of [side]: zoom 1 fills it, [dx] and [dy] are the shift as parts of the side. */
private fun placed(b: Bitmap, side: Int, zoom: Float, dx: Float, dy: Float): Bitmap {
    val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val k = side.toFloat() / minOf(b.width, b.height) * zoom
    val m = Matrix().apply { postScale(k, k); postTranslate((side - b.width * k) / 2 + dx * side, (side - b.height * k) / 2 + dy * side) }
    android.graphics.Canvas(out).drawBitmap(b, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG))
    return out
}

/** "Change icon": the photo, GIF or video is placed in the icon's frame (drag, pinch), a GIF or video moving as it will on the home screen. */
@Composable
fun IconEditor(app: LaunchApp, uri: Uri, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    val scope = rememberCoroutineScope()
    var src by remember(uri) { mutableStateOf<Source?>(null) }
    var failed by remember(uri) { mutableStateOf(false) }
    var saving by remember(uri) { mutableStateOf(false) }
    var zoom by remember(uri) { mutableFloatStateOf(1f) }
    var dx by remember(uri) { mutableFloatStateOf(0f) }
    var dy by remember(uri) { mutableFloatStateOf(0f) }
    var i by remember(uri) { mutableIntStateOf(0) }
    LaunchedEffect(uri) { val s = withContext(Dispatchers.IO) { load(ctx, uri) }; if (s == null) failed = true else src = s }
    LaunchedEffect(src) { val s = src ?: return@LaunchedEffect; if (s.frames.size > 1) while (true) { delay(s.delayMs.toLong()); i = (i + 1) % s.frames.size } }
    WinAlert(onDismissRequest = onClose,
        title = { Text(app.label, color = w.text, maxLines = 1) },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val s = src
                Box(Modifier.size(240.dp).clip(RoundedCornerShape(44.dp)).background(w.text.copy(alpha = .10f)), contentAlignment = Alignment.Center) {
                    if (s != null) {
                        val f = s.frames[i % s.frames.size]
                        val img = remember(f) { f.asImageBitmap() }
                        Canvas(Modifier.size(240.dp).pointerInput(uri) {
                            // the whole picture can be made to fit (zoomed out), or any part of it brought close
                            val lo = minOf(f.width, f.height).toFloat() / maxOf(f.width, f.height)
                            detectTransformGestures { _, pan, z, _ ->
                                zoom = (zoom * z).coerceIn(lo, 8f)
                                dx += pan.x / size.width; dy += pan.y / size.height
                            }
                        }) {
                            val k = size.width / minOf(img.width, img.height) * zoom
                            clipRect {
                                withTransform({
                                    translate((size.width - img.width * k) / 2 + dx * size.width, (size.height - img.height * k) / 2 + dy * size.height)
                                    scale(k, k, Offset.Zero)
                                }) { drawImage(img) }
                            }
                        }
                    } else if (failed) Text(tr("This file cannot be read", "Bu dosya okunamıyor"), color = w.text)
                    else PLoader(Modifier.size(28.dp))
                }
            }
        },
        confirmButton = {
            PButton(tr("Save", "Kaydet"), onClick = {
                val s = src ?: return@PButton
                if (saving) return@PButton
                saving = true
                scope.launch {
                    withContext(Dispatchers.IO) { AppIcons.save(ctx, app.pkg, s.frames.map { placed(it, OUT, zoom, dx, dy) }, s.delayMs) }
                    onClose()
                }
            })
        },
        dismissButton = { PButton(tr("Cancel", "Vazgeç"), onClick = onClose) })
}
