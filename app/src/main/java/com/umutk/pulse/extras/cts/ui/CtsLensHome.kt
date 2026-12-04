package com.umutk.pulse.extras.cts.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService
import com.umutk.pulse.extras.cts.OverlayActivity
import com.umutk.pulse.extras.cts.data.BitmapRepository
import com.umutk.pulse.extras.cts.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Runs Circle to Search over a picture (a camera frame or a photo), as over a screenshot. */
internal fun ctsSearchPicture(ctx: Context, bmp: Bitmap) {
    BitmapRepository.setScreenshot(bmp)
    // the app the search closes back to is Circle to Search itself
    CircleToSearchAccessibilityService.instance?.seedForegroundPackageFromActiveWindow()
    runCatching {
        ctx.startActivity(Intent(ctx, OverlayActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra("triggered_by", "app"))
    }
}

/** The back camera into a TextureView (preview only, Camera2: no extra library). */
private class CtsCam(ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var thread: HandlerThread? = null
    private var bg: Handler? = null
    @Volatile private var device: CameraDevice? = null
    @Volatile private var session: CameraCaptureSession? = null
    @Volatile private var closed = true
    // each opening has its own number: callbacks of an earlier one (closed meanwhile) never take the camera
    @Volatile private var gen = 0

    private fun backId(): String? = runCatching {
        cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
            ?: cm.cameraIdList.firstOrNull()
    }.getOrNull()

    /** A 4:3 preview size near 1440 x 1080 (the picture searched is the preview frame). */
    private fun pick(id: String): Size = runCatching {
        cm.getCameraCharacteristics(id).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)?.getOutputSizes(SurfaceTexture::class.java)
            ?.filter { it.width * 3 == it.height * 4 }?.minByOrNull { abs(it.width - 1440) }
    }.getOrNull() ?: Size(1440, 1080)

    fun open(st: SurfaceTexture, onFail: () -> Unit) {
        close()
        val id = backId() ?: run { onFail(); return }
        val size = pick(id)
        st.setDefaultBufferSize(size.width, size.height)
        val t = HandlerThread("cts-cam").apply { start() }
        val h = Handler(t.looper)
        thread = t; bg = h; closed = false
        val my = ++gen
        val surface = Surface(st)
        try {
            cm.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(d: CameraDevice) {
                    if (closed || my != gen) { d.close(); return }
                    device = d
                    try {
                        @Suppress("DEPRECATION")
                        d.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                if (closed || my != gen) { runCatching { s.close() }; return }
                                session = s
                                runCatching {
                                    val req = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                        addTarget(surface)
                                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                    }
                                    s.setRepeatingRequest(req.build(), null, h)
                                }
                            }
                            override fun onConfigureFailed(s: CameraCaptureSession) { main.post { onFail() } }
                        }, h)
                    } catch (_: Exception) { main.post { onFail() } }
                }
                override fun onDisconnected(d: CameraDevice) { d.close() }
                override fun onError(d: CameraDevice, e: Int) { d.close(); main.post { onFail() } }
                override fun onClosed(d: CameraDevice) { t.quitSafely() }
            }, h)
        } catch (_: Exception) { closed = true; t.quitSafely(); onFail() }
    }

    fun close() {
        if (closed && device == null) return
        closed = true; gen++
        val h = bg ?: return
        val s = session; val d = device
        session = null; device = null
        h.post { runCatching { s?.close() }; runCatching { d?.close() } }
        bg = null; thread = null
    }
}

@Composable
private fun shape(): Shape = RoundedCornerShape(if (T.material) 22.dp else T.radius)

/** Thumbnails already read in this process (the grid scrolls back without reading them again). */
private val thumbs = android.util.LruCache<String, ImageBitmap>(160)

private fun loadThumb(ctx: Context, uri: Uri): ImageBitmap? = runCatching {
    val b = if (Build.VERSION.SDK_INT >= 29) ctx.contentResolver.loadThumbnail(uri, Size(320, 320), null)
    else ImageUtils.loadImageUri(ctx, uri, 320 * 320)
    b?.asImageBitmap()
}.getOrNull()

private fun recentPhotos(ctx: Context, max: Int = 120): List<Uri> = runCatching {
    val out = ArrayList<Uri>()
    ctx.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID), null, null,
        "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
        val col = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        while (c.moveToNext() && out.size < max) out.add(android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(col)))
    }
    out
}.getOrDefault(emptyList())

private fun granted(ctx: Context, p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
private val photoPerm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

/**
 * Circle to Search opened as an app (not over the screen), like Google Lens: the live camera on top with a shutter, the recent photos
 * below; the shutter or a photo runs the search over that picture. The look is the app's own; AMOLED is pure black.
 */
@Composable
internal fun CtsLensHome(amoled: Boolean, onSettings: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val bg = if (amoled) Color.Black else T.bg
    val panel = if (amoled) Color(0xFF111111) else T.panel
    var camOk by remember { mutableStateOf(granted(ctx, Manifest.permission.CAMERA)) }
    var photosOk by remember { mutableStateOf(granted(ctx, photoPerm)) }
    var asked by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val askPerms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        camOk = granted(ctx, Manifest.permission.CAMERA)
        photosOk = granted(ctx, photoPerm) || r[photoPerm] == true
    }
    LaunchedEffect(Unit) {
        if (!asked && (!camOk || !photosOk)) { asked = true; runCatching { askPerms.launch(arrayOf(Manifest.permission.CAMERA, photoPerm)) } }
    }
    fun search(load: suspend () -> Bitmap?) {
        if (busy) return
        busy = true
        scope.launch {
            val b = withContext(Dispatchers.IO) { runCatching { load() }.getOrNull() }
            busy = false
            if (b != null) ctsSearchPicture(ctx, b)
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) search { ImageUtils.loadImageUri(ctx, uri, 6_000_000) }
    }
    var rev by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { rev++; camOk = granted(ctx, Manifest.permission.CAMERA); photosOk = granted(ctx, photoPerm); onPauseOrDispose { } }
    val photos by produceState(emptyList<Uri>(), photosOk, rev) { value = if (photosOk) withContext(Dispatchers.IO) { recentPhotos(ctx) } else emptyList() }

    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            androidx.compose.material3.Text("Circle to Search", color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { onSettings() }, contentAlignment = Alignment.Center) { PIcon("settings", T.text, 22.dp) }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val camH = maxHeight * 0.5f
            Column(Modifier.fillMaxSize()) {
                // the live camera, the 3:4 picture filling the box (its middle shown)
                Box(Modifier.fillMaxWidth().height(camH).padding(horizontal = 12.dp).clip(shape()).background(Color.Black).clipToBounds(), contentAlignment = Alignment.Center) {
                    var tv by remember { mutableStateOf<TextureView?>(null) }
                    if (camOk) CameraPreview(Modifier.fillMaxWidth().wrapContentHeight(unbounded = true).aspectRatio(3f / 4f)) { tv = it }
                    else Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).clickable {
                        runCatching { askPerms.launch(arrayOf(Manifest.permission.CAMERA, photoPerm)) }
                    }, contentAlignment = Alignment.Center) { PIcon("eyeOff", Color.White, 28.dp) }
                    // the photo picker (any photo, also without the photos permission)
                    Box(Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = .45f))
                        .clickable { runCatching { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } },
                        contentAlignment = Alignment.Center) { PIcon("image", Color.White, 24.dp) }
                    // the shutter: the frame on screen is searched
                    if (camOk) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(72.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(7.dp)
                        .clip(CircleShape).background(if (busy) Color.White.copy(alpha = .5f) else Color.White).clickable {
                            val frame = runCatching { tv?.bitmap }.getOrNull()
                            if (frame != null) search { frame }
                        })
                }
                if (photos.isNotEmpty()) LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(photos, key = { it.toString() }) { uri -> PhotoCell(uri, panel) { search { ImageUtils.loadImageUri(ctx, uri, 6_000_000) } } }
                }
                else Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(panel).clickable {
                        if (!photosOk) runCatching { askPerms.launch(arrayOf(photoPerm)) }
                        else runCatching { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    }, contentAlignment = Alignment.Center) { PIcon("image", T.sub, 28.dp) }
                }
            }
        }
    }
}

@Composable
private fun PhotoCell(uri: Uri, panel: Color, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val img by produceState<ImageBitmap?>(thumbs.get(uri.toString()), uri) {
        if (value == null) value = withContext(Dispatchers.IO) { loadThumb(ctx, uri)?.also { thumbs.put(uri.toString(), it) } }
    }
    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(if (T.material) 10.dp else T.radius)).background(panel).clickable(onClick = onClick)) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/** The camera preview; it closes while the window is in the background and opens again when it comes back. */
@Composable
private fun CameraPreview(modifier: Modifier, onView: (TextureView) -> Unit) {
    val ctx = LocalContext.current
    val cam = remember { CtsCam(ctx) }
    var view by remember { mutableStateOf<TextureView?>(null) }
    var failed by remember { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> cam.close()
                Lifecycle.Event.ON_RESUME -> view?.let { v -> if (v.isAvailable) v.surfaceTexture?.let { cam.open(it) { failed = true } } }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); cam.close() }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        AndroidView(factory = { c ->
            TextureView(c).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { failed = false; cam.open(st) { failed = true } }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { cam.close(); return true }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                }
                view = this; onView(this)
                if (isAvailable) surfaceTexture?.let { cam.open(it) { failed = true } }
            }
        }, modifier = Modifier.fillMaxSize())
        if (failed) PIcon("warning", Color.White, 28.dp)
    }
}
