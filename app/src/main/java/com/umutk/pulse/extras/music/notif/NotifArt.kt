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
        // an internet radio station has no cover: a drawn radio picture instead of the grey placeholder
        // a song from YouTube Music or Spotify (a stream link with a remembered cover) shows its own cover, fetched off the main thread
        if (path != null && path.startsWith("http")) {
            if (!com.umutk.pulse.extras.music.OnlineArt.has(path)) return SettableFuture.create<Bitmap>().also { it.set(GeneratedArt.make(GeneratedArt.Kind.RADIO)) }
            val f = SettableFuture.create<Bitmap>()
            Thread { f.set(runCatching { com.umutk.pulse.extras.music.OnlineArt.load(ctx, path)?.asAndroidBitmap() }.getOrNull() ?: GeneratedArt.make(GeneratedArt.Kind.RADIO)) }.start()
            return f
        }
        if (path == null) return base.loadBitmapFromMetadata(metadata)
        val f = SettableFuture.create<Bitmap>()
        Thread {
            val own = runCatching { trackArt(ctx, Track(path, metadata.title?.toString(), artist = metadata.artist?.toString(), album = metadata.albumTitle?.toString()))?.asAndroidBitmap() }.getOrNull()
            // a song with no cover of its own (none in the file, none picked, none found online): the notification shows plain black, as the player does,
            // not the system's stock album picture
            f.set(own ?: android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) })
        }.start()
        return f
    }

    companion object { const val KEY_PATH = "pulse_path" }
}
