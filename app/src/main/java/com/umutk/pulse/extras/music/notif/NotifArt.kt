package com.umutk.pulse.extras.music.notif

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSourceBitmapLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.extras.music.trackArt

/**
 * The cover of the media notification and the lock screen. A cover the user picked, the one inside the file or one found online wins;
 * only a song without any falls back to the system's album art (the artwork uri).
 */
@OptIn(UnstableApi::class)
class NotifArt(private val ctx: Context) : BitmapLoader {
    private val base = DataSourceBitmapLoader(ctx)

    override fun supportsMimeType(mimeType: String) = base.supportsMimeType(mimeType)
    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> = base.decodeBitmap(data)
    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> = base.loadBitmap(uri)

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        val path = metadata.extras?.getString(KEY_PATH)
        if (path == null) return base.loadBitmapFromMetadata(metadata)
        // the cover: the remembered one of a stream (YouTube Music, Spotify), the picked or embedded one, then one found online (by name and artist);
        // a song with none anywhere gets one drawn from its name, never the stock radio picture or a grey/black square
        // the card asks again at every update: the cover of the song that is on is kept, so it does not load (and post the card) twice each time
        val key = "$path|${metadata.title}|${metadata.artist}"
        synchronized(this) { val h = held; if (h != null && h.first == key && android.os.SystemClock.elapsedRealtime() - heldAt < 20_000L) return h.second }
        val f = SettableFuture.create<Bitmap>()
        synchronized(this) { held = key to f; heldAt = android.os.SystemClock.elapsedRealtime() }
        Thread {
            val t = Track(path, metadata.extras?.getString(KEY_TITLE) ?: metadata.title?.toString(), artist = metadata.artist?.toString(), album = metadata.albumTitle?.toString())
            val own = runCatching { trackArt(ctx, t)?.asAndroidBitmap() }.getOrNull()
            f.set(own ?: runCatching { com.umutk.pulse.extras.music.CoverArt.make(t, 512) }.getOrNull()
                ?: android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) })
        }.start()
        return f
    }

    private var held: Pair<String, SettableFuture<Bitmap>>? = null
    private var heldAt = 0L

    companion object { const val KEY_PATH = "pulse_path"; const val KEY_TITLE = "pulse_title" }
}
