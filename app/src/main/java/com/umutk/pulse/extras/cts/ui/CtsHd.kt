package com.umutk.pulse.extras.cts.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The same picture in a larger size: a small profile photo or thumbnail on the screen is found on the web as it was put there. */
internal object CtsHd {
    /** [bytes] is the file as the site has it, [show] a copy no larger than a screen needs. */
    class Pic(val bytes: ByteArray, val show: Bitmap, val w: Int, val h: Int, val mime: String)

    private val http by lazy { okhttp3.OkHttpClient.Builder().callTimeout(25, java.util.concurrent.TimeUnit.SECONDS).build() }
    private const val MAX = 40_000_000L

    /** The largest copy that really is this picture; null when the web has none larger than the one on the screen. */
    fun find(bmp: Bitmap): Pic? {
        val mine = grey(bmp)
        var best: Pic? = null; var bestLike = 0f
        for (s in CtsYandexMatches.sizes(bmp).filter { it.w.toLong() * it.h > bmp.width.toLong() * bmp.height * 5 / 4 }.take(8)) {
            val p = load(s.url) ?: continue
            if (p.w.toLong() * p.h <= bmp.width.toLong() * bmp.height) continue
            val like = alike(mine, grey(p.show))
            if (like > .8f) return p
            if (like > bestLike) { bestLike = like; best = p }
        }
        return best?.takeIf { bestLike > .45f }
    }

    private fun load(url: String): Pic? = runCatching {
        val b = http.newCall(okhttp3.Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36").build()).execute().use { r ->
            val body = r.body
            if (!r.isSuccessful || body == null || body.contentLength() > MAX) return null
            val src = body.source()
            if (src.request(MAX + 1)) return null
            src.readByteArray()
        }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        val w = o.outWidth; val h = o.outHeight
        if (w <= 0 || h <= 0) return null
        var n = 1
        while (w.toLong() / n * (h / n) > 6_000_000L) n *= 2
        val show = BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = n }) ?: return null
        Pic(b, show, w, h, o.outMimeType ?: "image/jpeg")
    }.getOrNull()

    /** The middle of the picture as 16 x 16 greys (the edges differ: a round frame, a bit of the screen round it). */
    private fun grey(b: Bitmap): FloatArray {
        val side = minOf(b.width, b.height) * 7 / 10
        if (side < 1) return FloatArray(256)
        val soft = if (b.config == Bitmap.Config.HARDWARE) b.copy(Bitmap.Config.ARGB_8888, false) ?: return FloatArray(256) else b
        val s = Bitmap.createScaledBitmap(Bitmap.createBitmap(soft, (b.width - side) / 2, (b.height - side) / 2, side, side), 16, 16, true)
        val px = IntArray(256); s.getPixels(px, 0, 16, 0, 0, 16, 16)
        return FloatArray(256) { i -> val c = px[i]; ((c shr 16) and 255) * .3f + ((c shr 8) and 255) * .59f + (c and 255) * .11f }
    }

    private fun alike(a: FloatArray, b: FloatArray): Float {
        val ma = a.average().toFloat(); val mb = b.average().toFloat()
        var ab = 0f; var aa = 0f; var bb = 0f
        for (i in a.indices) { val x = a[i] - ma; val y = b[i] - mb; ab += x * y; aa += x * x; bb += y * y }
        return if (aa < 1f || bb < 1f) 0f else ab / kotlin.math.sqrt(aa * bb)
    }

    private fun ext(p: Pic) = when (p.mime) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }

    fun save(c: Context, p: Pic): Boolean = runCatching {
        val v = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "CircleSelection_HD_${System.currentTimeMillis()}.${ext(p)}")
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, p.mime)
            if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/CircleToSearch")
        }
        val u = c.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return false
        val ok = runCatching { c.contentResolver.openOutputStream(u)!!.use { it.write(p.bytes) } }.isSuccess
        if (!ok) c.contentResolver.delete(u, null, null)
        ok
    }.getOrDefault(false)

    fun share(c: Context, p: Pic) {
        runCatching {
            val f = java.io.File(c.cacheDir, "cts_hd.${ext(p)}"); f.writeBytes(p.bytes)
            val u = androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)
            val i = Intent(Intent.ACTION_SEND).apply {
                type = p.mime; putExtra(Intent.EXTRA_STREAM, u); clipData = ClipData.newRawUri("", u); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            com.umutk.pulse.extras.cts.OverlayActivity.goingAway()
            c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** HD on the selection's bar: finds the larger picture and shows it, to look at closely, share or save. */
@Composable
internal fun CtsHdButton(bmp: Bitmap?, ink: Color) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember(bmp) { mutableStateOf(false) }
    var pic by remember(bmp) { mutableStateOf<CtsHd.Pic?>(null) }
    var open by remember(bmp) { mutableStateOf(false) }
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(enabled = bmp != null && !busy) {
        if (pic != null) open = true
        else if (bmp != null) {
            busy = true
            scope.launch {
                val got = withContext(Dispatchers.IO) { runCatching { CtsHd.find(bmp) }.getOrNull() }
                busy = false; pic = got; open = got != null
                if (got == null) Toast.makeText(ctx, tr("No larger copy found", "Daha büyüğü bulunamadı"), Toast.LENGTH_SHORT).show()
            }
        }
    }, contentAlignment = Alignment.Center) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = ink, strokeWidth = 2.dp)
        else Text("HD", color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
    val p = pic
    if (open && p != null) Dialog({ open = false }, DialogProperties(usePlatformDefaultWidth = false)) {
        var zoom by remember { mutableFloatStateOf(1f) }
        var at by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds().pointerInput(p) {
            detectTransformGestures { _, pan, z, _ ->
                zoom = (zoom * z).coerceIn(1f, 8f)
                val mx = size.width * (zoom - 1f) / 2f; val my = size.height * (zoom - 1f) / 2f
                at = Offset((at.x + pan.x).coerceIn(-mx, mx), (at.y + pan.y).coerceIn(-my, my))
            }
        }) {
            Image(p.show.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = at.x; translationY = at.y }, contentScale = ContentScale.Fit)
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${p.w} × ${p.h}", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { CtsHd.share(ctx, p) }, contentAlignment = Alignment.Center) { PIcon("share", Color.White, 22.dp) }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { CtsHd.save(ctx, p) }
                        Toast.makeText(ctx, if (ok) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi"), Toast.LENGTH_SHORT).show()
                    }
                }, contentAlignment = Alignment.Center) { PIcon("download", Color.White, 22.dp) }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { open = false }, contentAlignment = Alignment.Center) { PIcon("close", Color.White, 22.dp) }
            }
        }
    }
}
