package com.umutk.pulse.extras.launcher

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/** A moving wallpaper (a video or a GIF the person picked): drawn behind the launcher, filling the screen, silent, looping; it pauses when the launcher is not shown. */
@Composable
fun LiveWallpaper(path: String, modifier: Modifier = Modifier) {
    val gif = path.endsWith(".gif", true)
    if (gif) LiveGif(path, modifier) else LiveVideo(path, modifier)
}

@Composable
private fun LiveGif(path: String, modifier: Modifier) {
    val owner = LocalLifecycleOwner.current
    val holder = remember { arrayOfNulls<android.graphics.drawable.Drawable>(1) }
    AndroidView(modifier = modifier, factory = { c ->
        ImageView(c).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 28) {
                    val d = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(java.io.File(path)))
                    holder[0] = d; setImageDrawable(d)
                    (d as? android.graphics.drawable.AnimatedImageDrawable)?.apply { repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE; start() }
                } else setImageBitmap(android.graphics.BitmapFactory.decodeFile(path))
            }
        }
    })
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            val a = holder[0] as? android.graphics.drawable.AnimatedImageDrawable ?: return@LifecycleEventObserver
            if (e == Lifecycle.Event.ON_RESUME) a.start() else if (e == Lifecycle.Event.ON_PAUSE) a.stop()
        }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
}

@Composable
private fun LiveVideo(path: String, modifier: Modifier) {
    val owner = LocalLifecycleOwner.current
    val mp = remember(path) { arrayOfNulls<MediaPlayer>(1) }
    AndroidView(modifier = modifier, factory = { c ->
        TextureView(c).apply {
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                    runCatching {
                        val p = MediaPlayer()
                        mp[0] = p
                        p.setDataSource(path); p.setSurface(Surface(st)); p.isLooping = true; p.setVolume(0f, 0f)
                        p.setOnVideoSizeChangedListener { _, vw, vh ->
                            // filled the way a picture is (centre crop): the video is scaled up on its short side
                            if (vw > 0 && vh > 0 && w > 0 && h > 0) {
                                val k = maxOf(w / vw.toFloat(), h / vh.toFloat())
                                val m = android.graphics.Matrix()
                                m.setScale(vw * k / w, vh * k / h, w / 2f, h / 2f)
                                setTransform(m)
                            }
                        }
                        p.setOnPreparedListener { it.start() }
                        p.prepareAsync()
                    }
                }
                override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { runCatching { mp[0]?.release() }; mp[0] = null; return true }
                override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
            }
        }
    })
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            val p = mp[0] ?: return@LifecycleEventObserver
            runCatching { if (e == Lifecycle.Event.ON_RESUME) p.start() else if (e == Lifecycle.Event.ON_PAUSE) p.pause() }
        }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs); runCatching { mp[0]?.release() }; mp[0] = null }
    }
}
