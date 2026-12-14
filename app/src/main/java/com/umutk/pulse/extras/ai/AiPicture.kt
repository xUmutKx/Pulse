package com.umutk.pulse.extras.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** A picture for the vision model: its bytes as a JPEG no larger than 768 pixels (the model shrinks it anyway, so this is quicker). */
internal fun pictureFrom(c: Context, u: Uri): Pair<String, ByteArray>? = runCatching {
    val name = c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "picture"
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    c.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 768) sample *= 2
    val bmp = c.contentResolver.openInputStream(u)?.use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return@runCatching null
    val out = java.io.ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
    bmp.recycle()
    name to out.toByteArray()
}.getOrNull()


/**
 * Cutting a picture out: the parts the same colour as the edges go away (the background), or a tap keeps the part of one colour under the finger
 * (an object on a plain ground). Region growing on colour distance, then a soft one-pixel edge. Works best on a plain background.
 */
internal object AiCut {
    private fun dist(a: Int, b: Int): Int {
        val dr = ((a shr 16) and 255) - ((b shr 16) and 255); val dg = ((a shr 8) and 255) - ((b shr 8) and 255); val db = (a and 255) - (b and 255)
        return dr * dr + dg * dg + db * db
    }

    /** The pixels reached from [seeds] whose colour stays near the colour they started from and near their neighbour. */
    private fun grow(px: IntArray, w: Int, h: Int, seeds: List<Int>, tol: Int): BooleanArray {
        val hit = BooleanArray(w * h); val q = IntArray(w * h); var head = 0; var tail = 0
        val origin = IntArray(w * h)
        seeds.forEach { s -> if (!hit[s]) { hit[s] = true; origin[s] = px[s]; q[tail++] = s } }
        val t2 = tol * tol; val n2 = (tol * tol) / 3
        while (head < tail) {
            val i = q[head++]; val x = i % w; val y = i / w
            for (d in 0 until 4) {
                val nx = x + (if (d == 0) 1 else if (d == 1) -1 else 0); val ny = y + (if (d == 2) 1 else if (d == 3) -1 else 0)
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                val j = ny * w + nx; if (hit[j]) continue
                if (dist(px[j], origin[i]) <= t2 && dist(px[j], px[i]) <= n2) { hit[j] = true; origin[j] = origin[i]; q[tail++] = j }
            }
        }
        return hit
    }

    /** The picture without its background (the region grown from every edge pixel). */
    fun removeBackground(src: Bitmap, tol: Int = 42): Bitmap {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        val seeds = ArrayList<Int>(); for (x in 0 until w step 2) { seeds += x; seeds += (h - 1) * w + x }; for (y in 0 until h step 2) { seeds += y * w; seeds += y * w + w - 1 }
        return apply(src, px, w, h, grow(px, w, h, seeds, tol), keep = false)
    }

    /** Only the part under (x, y): the region of one colour grown from there. */
    fun select(src: Bitmap, x: Int, y: Int, tol: Int = 48): Bitmap {
        val w = src.width; val h = src.height; val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        return apply(src, px, w, h, grow(px, w, h, listOf(y.coerceIn(0, h - 1) * w + x.coerceIn(0, w - 1)), tol), keep = true)
    }

    private fun apply(src: Bitmap, px: IntArray, w: Int, h: Int, m: BooleanArray, keep: Boolean): Bitmap {
        val out = IntArray(w * h)
        for (i in 0 until w * h) {
            val on = m[i] == keep
            if (!on) { out[i] = 0; continue }
            // soft edge: a kept pixel next to a cut one is half see-through
            val x = i % w; val y = i / w
            val edge = (x > 0 && m[i - 1] != keep) || (x < w - 1 && m[i + 1] != keep) || (y > 0 && m[i - w] != keep) || (y < h - 1 && m[i + w] != keep)
            out[i] = if (edge) (px[i] and 0x00FFFFFF) or (0x90 shl 24) else px[i] or (0xFF shl 24)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).also { it.setHasAlpha(true) }
    }

    /** Saves [b] as a PNG in Pictures/Pulse; true when it is there. */
    fun save(c: Context, b: Bitmap): Boolean = runCatching {
        val v = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "pulse_cut_${System.currentTimeMillis()}.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (android.os.Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Pulse")
        }
        val u = c.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return@runCatching false
        c.contentResolver.openOutputStream(u)!!.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        true
    }.getOrDefault(false)
}

/** The attached picture, big: cut the background away or keep one part, then save it, share it or ask about the cut-out. */
@androidx.compose.runtime.Composable
internal fun AiPicEditor(pic: Pair<String, ByteArray>, onUse: (Pair<String, ByteArray>) -> Unit, onClose: () -> Unit) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val orig = androidx.compose.runtime.remember(pic) { android.graphics.BitmapFactory.decodeByteArray(pic.second, 0, pic.second.size) }
    var cur by androidx.compose.runtime.remember(pic) { androidx.compose.runtime.mutableStateOf<Bitmap?>(null) }
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var msg by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun doCut(f: () -> Bitmap) { if (busy || orig == null) return; busy = true; scope.launch { cur = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { f() }; busy = false } }
    androidx.compose.ui.window.Dialog(onClose, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).systemBarsPadding()) {
            androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(44.dp).clickable { onClose() }, contentAlignment = androidx.compose.ui.Alignment.Center) { com.umutk.pulse.PIcon("close", androidx.compose.ui.graphics.Color.White, 22.dp) }
                androidx.compose.material3.Text(pic.first, color = androidx.compose.ui.graphics.Color.White, fontSize = 15.sp, maxLines = 1, modifier = androidx.compose.ui.Modifier.weight(1f).padding(start = 6.dp))
                if (busy) androidx.compose.material3.CircularProgressIndicator(androidx.compose.ui.Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White, strokeWidth = 2.dp)
            }
            // the picture over a checker board (so the cut parts show); a tap keeps the part under the finger
            val shown = cur ?: orig
            androidx.compose.foundation.layout.BoxWithConstraints(androidx.compose.ui.Modifier.weight(1f).fillMaxWidth().padding(12.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                if (shown != null) {
                    val ar = shown.width.toFloat() / shown.height
                    val wd = if (maxWidth / maxHeight > ar) maxHeight * ar else maxWidth
                    val img = androidx.compose.runtime.remember(shown) { shown.asImageBitmap() }
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.size(wd, wd / ar).drawBehind {
                        val s = 12.dp.toPx(); var y = 0f; var r = 0
                        while (y < size.height) { var x = if (r % 2 == 0) 0f else s; while (x < size.width) { drawRect(androidx.compose.ui.graphics.Color(0xFF2A2A2A), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(s, s)); x += 2 * s }; y += s; r++ }
                    }.pointerInput(orig) {
                        detectTapGestures { o -> val b = orig ?: return@detectTapGestures; val x = (o.x / size.width * b.width).toInt(); val y = (o.y / size.height * b.height).toInt(); doCut { AiCut.select(b, x, y) } }
                    }) { androidx.compose.foundation.Image(img, null, androidx.compose.ui.Modifier.fillMaxSize()) }
                }
            }
            if (msg.isNotEmpty()) androidx.compose.material3.Text(msg, color = androidx.compose.ui.graphics.Color.White.copy(alpha = .7f), fontSize = 13.sp, modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp))
            androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                @androidx.compose.runtime.Composable fun Btn(icon: String, label: String, on: Boolean = true, f: () -> Unit) =
                    androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).clickable(enabled = on) { f() }.padding(8.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        com.umutk.pulse.PIcon(icon, androidx.compose.ui.graphics.Color.White.copy(alpha = if (on) 1f else .35f), 22.dp)
                        androidx.compose.material3.Text(label, color = androidx.compose.ui.graphics.Color.White.copy(alpha = if (on) .85f else .35f), fontSize = 11.sp)
                    }
                Btn("tune", com.umutk.pulse.tr("Background", "Arka plan")) { doCut { AiCut.removeBackground(orig!!) } }
                Btn("undo", com.umutk.pulse.tr("Original", "Orijinal"), cur != null) { cur = null }
                Btn("download", com.umutk.pulse.tr("Gallery", "Galeri"), cur != null) { msg = if (AiCut.save(c, cur!!)) com.umutk.pulse.tr("Saved to Pictures/Pulse", "Resimler/Pulse'a kaydedildi") else com.umutk.pulse.tr("Couldn't save", "Kaydedilemedi") }
                Btn("share", com.umutk.pulse.tr("Share", "Paylaş"), cur != null) {
                    runCatching {
                        val f = java.io.File(c.cacheDir, "cut.png"); f.outputStream().use { cur!!.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        val u = androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)
                        c.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("image/png").putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                Btn("send", com.umutk.pulse.tr("Ask", "Sor"), cur != null) {
                    val o = java.io.ByteArrayOutputStream(); cur!!.compress(Bitmap.CompressFormat.PNG, 100, o); onUse(pic.first.substringBeforeLast('.') + "_cut.png" to o.toByteArray()); onClose()
                }
            }
        }
    }
}
