package com.umutk.pulse.extras.ytx

import android.graphics.SurfaceTexture
import android.util.Log
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player


val LocalVideoSurface = androidx.compose.runtime.staticCompositionLocalOf<@Composable (Modifier) -> Unit> { { m -> VideoSurface(null, m) } }


val NoVideoSurface: @Composable (Modifier) -> Unit = {}











object SharedVideoTexture {
    var texture: SurfaceTexture? = null
        private set
    var surface: Surface? = null
        private set

    var version by mutableIntStateOf(0)
        private set

    fun adopt(view: TextureView, fresh: SurfaceTexture) {
        val kept = texture
        if (kept == null) {
            texture = fresh
            surface = Surface(fresh)
            version++
        } else if (kept !== fresh) {

            runCatching { view.setSurfaceTexture(kept) }
                .onFailure { Log.w("YTXTube", "couldn't re-attach the video texture", it) }
            // the view may have been small (the mini player) when the picture was last drawn: its stale transform is cleared and it is measured again, so the video fills the stage
            view.post { runCatching { view.setTransform(android.graphics.Matrix()); view.requestLayout(); view.invalidate() } }
        }
    }
}





/** The faster video path: a SurfaceView goes straight to the display (as in the YouTube app); the TextureView path redraws the app window at every frame. */
object YtxPerf {
    var surfaceView by androidx.compose.runtime.mutableStateOf(true)
    fun load(c: android.content.Context) { surfaceView = c.getSharedPreferences("ytx_perf", 0).getBoolean("surfaceView", true) }
    fun set(c: android.content.Context, v: Boolean) { surfaceView = v; c.getSharedPreferences("ytx_perf", 0).edit().putBoolean("surfaceView", v).apply() }
}

/**
 * The picture's view follows its place in the page. Moved from the page to full screen (and back) the same view keeps living, and its surface could stay
 * at the size it had before: a small picture in the corner of a black screen. After each change of size it is measured again and its surface made anew at that size.
 */
@Composable
private fun KeepSize(view: View?, size: androidx.compose.ui.unit.IntSize) {
    LaunchedEffect(view, size) {
        val v = view ?: return@LaunchedEffect
        if (size.width <= 0 || size.height <= 1) return@LaunchedEffect
        // once the move is laid out, and again when the screen has finished turning
        for (wait in longArrayOf(50, 400)) {
            kotlinx.coroutines.delay(wait)
            if (!v.isAttachedToWindow) continue
            if (v.width != size.width || v.height != size.height) { v.forceLayout(); (v.parent as? View)?.forceLayout(); v.requestLayout(); }
            runCatching {
                when (v) {
                    is android.view.SurfaceView -> { v.holder.setFixedSize(size.width, size.height - 1); kotlinx.coroutines.delay(34); v.holder.setSizeFromLayout(); v.invalidate() }
                    is TextureView -> { v.setTransform(android.graphics.Matrix()); v.surfaceTexture?.setDefaultBufferSize(size.width, size.height); v.invalidate() }
                }
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) { (v as? android.view.SurfaceView)?.holder?.setSizeFromLayout(); throw it } }
        }
    }
}

@Composable
private fun SurfaceVideo(player: Player?, modifier: Modifier) {
    var view by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<android.view.SurfaceView?>(null) }
    var stage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    AndroidView(modifier = modifier.onSizeChanged { stage = it }, factory = { ctx -> android.view.SurfaceView(ctx).also { view = it } })
    KeepSize(view, stage)
    androidx.compose.runtime.DisposableEffect(player, view) {
        val v = view; val p = player
        if (v != null && p != null) runCatching { p.setVideoSurfaceView(v) }
        onDispose { if (v != null && p != null) runCatching { p.clearVideoSurfaceView(v) } }
    }
}

/**
 * Whether the player is fully open (not minimised, not being dragged). A SurfaceView ignores the scale and offset that the open / close morph puts on its parents,
 * so it showed the top left quarter of the picture, big, in the mini player; only while the player rests open is it used, any other time the TextureView path draws.
 */
object StageMorph { var settled by androidx.compose.runtime.mutableStateOf(true) }

@Composable
fun VideoSurface(player: Player?, modifier: Modifier = Modifier) {
    if (YtxPerf.surfaceView && StageMorph.settled && player != null) { SurfaceVideo(player, modifier); return }
    var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<TextureView?>(null) }
    var stage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    KeepSize(shown, stage)
    AndroidView(
        modifier = modifier.onSizeChanged { stage = it },
        factory = { context ->
            TextureView(context).apply {
                shown = this
                SharedVideoTexture.texture?.let { runCatching { setSurfaceTexture(it) } }
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) = SharedVideoTexture.adopt(this@apply, st)
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = st !== SharedVideoTexture.texture
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = AvSync.onFrameDrawn()
                }
                addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) {

                        val kept = SharedVideoTexture.texture ?: return
                        if (surfaceTexture !== kept) runCatching { setSurfaceTexture(kept) }
                    }
                    override fun onViewDetachedFromWindow(v: View) {}
                })
            }
        },
    )
    val version = SharedVideoTexture.version
    LaunchedEffect(player, version) {
        val surface = SharedVideoTexture.surface ?: return@LaunchedEffect
        player?.setVideoSurface(surface)
    }
}

/**
 * The mini player's own picture: a TextureView of its own size that the player draws into directly (Media3 fits the frame to it).
 * The shared stage surface was sized for the open player, so in the small window only its top left quarter showed; the open player takes the picture back when it opens.
 */
@Composable
fun MiniVideoSurface(player: Player?, modifier: Modifier = Modifier) {
    var view by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<TextureView?>(null) }
    AndroidView(modifier = modifier, factory = { ctx -> TextureView(ctx).also { view = it } })
    androidx.compose.runtime.DisposableEffect(player, view) {
        val v = view; val p = player
        if (v != null && p != null) runCatching { p.setVideoTextureView(v) }
        onDispose {
            if (v != null && p != null) runCatching { p.clearVideoTextureView(v) }
            // the open player's surface is handed back at once (its effect does not run again when it stayed composed)
            SharedVideoTexture.surface?.let { s -> if (!(YtxPerf.surfaceView && StageMorph.settled)) runCatching { p?.setVideoSurface(s) } }
        }
    }
}
