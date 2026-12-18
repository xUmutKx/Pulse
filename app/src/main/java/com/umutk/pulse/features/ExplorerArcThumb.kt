package com.umutk.pulse.features

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.umutk.pulse.Look
import com.umutk.pulse.PIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/** Small pictures of the photos and videos inside an archive: each entry is copied out once (into the cache) and shrunk; the rest get their type's icon. */
internal object ArcThumbs {
    private val mem = object : android.util.LruCache<String, ImageBitmap>(160) {}
    // one or two at a time: every read walks the archive
    private val gate = Semaphore(2)
    private val img = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif")

    fun wants(name: String, size: Long): Boolean {
        val e = name.substringAfterLast('.', "").lowercase()
        // pictures and videos, and the rest Files shows a preview for (PDF, documents, apps, songs, code), as files outside an archive
        return (e in img && size in 1..40_000_000L) || (e in EX_VIDEO && size in 1..400_000_000L) || (canPreview(File(name)) && size in 1..60_000_000L)
    }

    suspend fun load(ctx: android.content.Context, arc: File, path: String, px: Int): ImageBitmap? {
        val key = arc.path + "|" + arc.lastModified() + "|" + path
        mem.get(key)?.let { return it }
        return gate.withPermit {
            mem.get(key) ?: withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(ctx.cacheDir, "arcthumb").apply { mkdirs() }
                    val out = File(dir, Integer.toHexString(key.hashCode()) + "." + path.substringAfterLast('.', "bin"))
                    if (!out.isFile || out.length() == 0L) { if (!archiveExtractOne(arc, path, out)) return@runCatching null }
                    val e = out.extension.lowercase()
                    if (e !in img && e !in EX_VIDEO) return@runCatching Thumbs.load(ctx, out)
                    val bmp = if (e in EX_VIDEO) {
                        val r = android.media.MediaMetadataRetriever()
                        try { r.setDataSource(out.path); r.getScaledFrameAtTime(1_000_000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, px, px) } finally { r.release() }
                    } else {
                        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(out.path, o)
                        var s = 1; while (o.outWidth / (s * 2) >= px && o.outHeight / (s * 2) >= px) s *= 2
                        BitmapFactory.decodeFile(out.path, BitmapFactory.Options().apply { inSampleSize = s })
                    }
                    // a video's copy is big: only its picture is kept
                    if (e in EX_VIDEO) out.delete()
                    bmp?.asImageBitmap()
                }.getOrNull()?.also { mem.put(key, it) }
            }
        }
    }
}

/** The leading picture of an archive row: the photo or video frame when there is one, else the type icon (folder, music, document …). */
@Composable
internal fun ArcThumb(arc: File, path: String, name: String, dir: Boolean, size: Long, box: Dp = 36.dp) {
    val ctx = LocalContext.current
    val want = !dir && ArcThumbs.wants(name, size)
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { box.roundToPx() * 2 }
    val bmp by produceState<ImageBitmap?>(null, arc.path, path) { if (want) value = ArcThumbs.load(ctx, arc, path, px) }
    val b = bmp
    if (b != null) Box(Modifier.size(box), contentAlignment = Alignment.Center) {
        Image(b, null, Modifier.size(box).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
        if (name.substringAfterLast('.', "").lowercase() in EX_VIDEO) FilesIc("play", androidx.compose.ui.graphics.Color.White, 16.dp)
    }
    else Box(Modifier.size(box), contentAlignment = Alignment.Center) { FilesIc(if (dir) "folder" else exKindIcon(File(name)), Look.accent, 22.dp) }
}
