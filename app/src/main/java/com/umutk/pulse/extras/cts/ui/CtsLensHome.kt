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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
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
import com.umutk.pulse.T
import com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService
import com.umutk.pulse.extras.cts.OverlayActivity
import com.umutk.pulse.extras.cts.data.BitmapRepository
import com.umutk.pulse.extras.cts.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** What the bottom search line hands to the AI page of the picture, and whether the next picture is searched whole. */
internal object CtsAsk {
    var pending by androidx.compose.runtime.mutableStateOf("")
    @Volatile var whole = false
}

/** Runs Circle to Search over a picture (a camera frame or a photo), as over a screenshot. */
internal fun ctsSearchPicture(ctx: Context, bmp: Bitmap) {
    BitmapRepository.setScreenshot(bmp)
    // an opened photo is searched whole at once (sent to the AI page), like a picture picked inside CTS
    CtsAsk.whole = true
    // the app the search closes back to is Circle to Search itself
    CircleToSearchAccessibilityService.instance?.seedForegroundPackageFromActiveWindow()
    runCatching {
        OverlayActivity.start(ctx, Intent(ctx, OverlayActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra("triggered_by", "app"))
    }
}

/**
 * A picture whose text lies sideways (a page photographed turned, a photo taken with the phone held the other way) is turned upright before the search,
 * so the words are picked along their lines. The text is read in three turns (as is, a quarter each way, and upside down) on a small copy, and the turn that gives the most words
 * lying flat wins; the picture stays as it is unless a turn is clearly better.
 */
private suspend fun uprightByText(ctx: Context, bmp: Bitmap): Bitmap {
    val k = 1000f / maxOf(bmp.width, bmp.height)
    val small = if (k < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true) else bmp
    fun turn(b: Bitmap, deg: Float): Bitmap = if (deg == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(deg) }, true)
    suspend fun score(b: Bitmap): Float = runCatching {
        (com.umutk.pulse.ai.Ocr.words(ctx.applicationContext, b) ?: emptyList()).sumOf { w ->
            val letters = w.text.count { it.isLetterOrDigit() }
            // a word lying flat is wider than it is tall (a short one is judged by its letters)
            if (letters >= 2 && w.box.width() >= w.box.height() * 0.9f) (letters * (w.conf.takeIf { it > 0f } ?: 0.7f)).toDouble() else 0.0
        }.toFloat()
    }.getOrDefault(0f)
    val base = score(small)
    var best = 0f; var bestScore = base
    for (d in floatArrayOf(90f, 270f, 180f)) {
        val r = turn(small, d)
        val sc = score(r)
        if (r !== small) r.recycle()
        if (sc > bestScore * 1.3f && sc > bestScore) { bestScore = sc; best = d }
    }
    if (small !== bmp) small.recycle()
    return if (best == 0f) bmp else turn(bmp, best)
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

/** The newest photos; [shots] only the screenshots (the "Screenshots" folders of the phone). */
private fun recentPhotos(ctx: Context, max: Int = 120, shots: Boolean = false): List<Uri> = runCatching {
    val out = ArrayList<Uri>()
    val sel = if (shots) "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} LIKE ?" else null
    val args = if (shots) arrayOf("%creenshot%") else null
    ctx.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID), sel, args,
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
    // a search typed on the home line: its results open over the home, inside CTS
    var ownQuery by remember { mutableStateOf<String?>(null) }
    // the searches made in CTS, to look back at
    var historyOpen by remember { mutableStateOf(false) }
    // the screen turned 180 degrees (the phone held upside down): the camera picture is turned the other half too, so it reads upright
    val cfgNow = androidx.compose.ui.platform.LocalConfiguration.current
    val flipped = remember(cfgNow) {
        @Suppress("DEPRECATION")
        runCatching { (ctx as? android.app.Activity)?.windowManager?.defaultDisplay?.rotation == Surface.ROTATION_180 }.getOrDefault(false)
    }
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
            val b0 = withContext(Dispatchers.IO) { runCatching { load() }.getOrNull() }
            val b = if (b0 != null) withContext(Dispatchers.Default) { runCatching { uprightByText(ctx, b0) }.getOrDefault(b0) } else null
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
    val shots by produceState(emptyList<Uri>(), photosOk, rev) { value = if (photosOk) withContext(Dispatchers.IO) { recentPhotos(ctx, 300, shots = true) } else emptyList() }
    // the screenshots show two rows until their chevron opens them all
    var shotsAll by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { onClose() }, contentAlignment = Alignment.Center) { CIc("back", T.text, 22.dp) }
            androidx.compose.material3.Text("Circle to Search", color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { onSettings() }, contentAlignment = Alignment.Center) { CIc("settings", T.text, 22.dp) }
        }
        // the photos take a row and a half under the camera; a tap on their handle opens all of them (and gives the camera's room to them)
        var photosOpen by remember { mutableStateOf(false) }
        // the codes the camera sees, read live from the preview (QR and every barcode): each one stands over the picture, a tap opens it
        var tvRef by remember { mutableStateOf<TextureView?>(null) }
        var codes by remember { mutableStateOf<List<com.umutk.pulse.extras.cts.utils.QrResultWithBounds>>(emptyList()) }
        LaunchedEffect(camOk, photosOpen) {
            var misses = 0
            if (!camOk || photosOpen) { codes = emptyList(); return@LaunchedEffect }
            while (true) {
                kotlinx.coroutines.delay(280)
                val v = tvRef ?: continue
                if (!v.isAvailable) continue
                val frame = runCatching { v.getBitmap(720, 960) }.getOrNull() ?: continue
                val found = withContext(Dispatchers.Default) { runCatching { com.umutk.pulse.extras.cts.utils.QrScanner.scanFast(frame) }.getOrDefault(emptyList()) }
                // a code stays a moment after it leaves the picture (a shaky hand loses it for a frame or two)
                if (found.isNotEmpty()) { codes = found; misses = 0 } else if (codes.isNotEmpty() && ++misses >= 5) codes = emptyList()
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (!photosOpen) Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp).clip(shape()).background(Color.Black).clipToBounds(), contentAlignment = Alignment.Center) {
                if (camOk) CameraPreview(Modifier.fillMaxWidth().wrapContentHeight(unbounded = true).aspectRatio(3f / 4f).graphicsLayer { rotationZ = if (flipped) 180f else 0f }) { tvRef = it }
                else Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = .12f)).clickable {
                    runCatching { askPerms.launch(arrayOf(Manifest.permission.CAMERA, photoPerm)) }
                }, contentAlignment = Alignment.Center) { CIc("eyeOff", Color.White, 28.dp) }
                // the codes seen, at the top of the picture
                if (codes.isNotEmpty()) Column(Modifier.align(Alignment.TopCenter).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    codes.take(3).forEach { qr ->
                        val url = (qr.result as? com.umutk.pulse.extras.cts.utils.QrResult.Url)?.url
                        Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.Black.copy(alpha = .78f)).clickable {
                            if (!com.umutk.pulse.extras.cts.utils.QrScanner.open(ctx, qr.result)) {
                                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("code", qr.rawText))
                                android.widget.Toast.makeText(ctx, com.umutk.pulse.tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CIc("qr", Color.White, 18.dp)
                            androidx.compose.material3.Text(qr.rawText, color = Color.White, fontSize = 13.sp, maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).widthIn(max = 260.dp))
                            Spacer(Modifier.width(8.dp))
                            CIc(if (url != null) "send" else "copy", Color.White, 16.dp)
                        }
                    }
                }
                // the photo picker (any photo, also without the photos permission)
                Box(Modifier.align(Alignment.BottomStart).padding(16.dp).size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = .45f))
                    .clickable { runCatching { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } },
                    contentAlignment = Alignment.Center) { CIc("image", Color.White, 24.dp) }
                // the shutter: the frame on screen is searched
                if (camOk) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).size(72.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).padding(7.dp)
                    .clip(CircleShape).background(if (busy) Color.White.copy(alpha = .5f) else Color.White).clickable {
                        // a code in view: the shutter opens it (a link at once), no search over the picture
                        codes.firstOrNull()?.let { qr ->
                            if (!com.umutk.pulse.extras.cts.utils.QrScanner.open(ctx, qr.result)) {
                                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("code", qr.rawText))
                                android.widget.Toast.makeText(ctx, com.umutk.pulse.tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
                            }
                            return@clickable
                        }
                        val frame0 = runCatching { tvRef?.bitmap }.getOrNull()
                        // the texture is read as the camera gives it: turned half a turn when the screen is
                        val frame = if (frame0 != null && flipped) Bitmap.createBitmap(frame0, 0, 0, frame0.width, frame0.height, android.graphics.Matrix().apply { postRotate(180f) }, true) else frame0
                        if (frame != null) search { frame }
                    })
            }
            // the handle of the photos: "More photos" opens them all, the same row closes them
            Row(Modifier.fillMaxWidth().height(36.dp).clickable { photosOpen = !photosOpen }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Text(if (photosOpen) com.umutk.pulse.tr("Fewer photos", "Daha az fotoğraf") else com.umutk.pulse.tr("More photos", "Daha fazla fotoğraf"), color = T.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                CIc("chevron", T.sub, 18.dp, Modifier.padding(start = 4.dp).graphicsLayer { rotationZ = if (photosOpen) 90f else -90f })
            }
            BoxWithConstraints(Modifier.fillMaxWidth().then(if (photosOpen) Modifier.weight(1f) else Modifier)) {
                // a row and a half of photos (the half row shows there are more)
                val cols = maxOf(1, ((maxWidth - 24.dp) / 100.dp).toInt())
                val cell = (maxWidth - 24.dp - 4.dp * (cols - 1)) / cols
                val shortH = cell * 1.5f + 4.dp + 12.dp
                val gridMod = if (photosOpen) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(shortH)
                // the short grid scrolls too; opened, the screenshots come first (two rows, a chevron opens them all), then every recent photo
                // a new grid state each time the photos open or close: the list starts at its top (the screenshots), never kept on the first recent photo
                val gridState = remember(photosOpen) { androidx.compose.foundation.lazy.grid.LazyGridState() }
                // opened, a screenshot already listed above is not listed again under Recents
                val shotSet = remember(shots) { shots.toHashSet() }
                val recentShown = if (photosOpen && shots.isNotEmpty()) photos.filter { it !in shotSet } else photos
                if (photos.isNotEmpty()) LazyVerticalGrid(GridCells.Fixed(cols), gridMod, state = gridState, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val full = androidx.compose.foundation.lazy.grid.GridItemSpan(cols)
                    if (photosOpen && shots.isNotEmpty()) {
                        item(key = "h_shots", span = { full }) {
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { shotsAll = !shotsAll }.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Text(com.umutk.pulse.tr("Screenshots", "Ekran görüntüleri"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (shots.size > cols * 2) CIc("chevron", T.sub, 18.dp, Modifier.graphicsLayer { rotationZ = if (shotsAll) -90f else 90f })
                            }
                        }
                        items(if (shotsAll) shots else shots.take(cols * 2), key = { "s_$it" }) { uri -> PhotoCell(uri, panel) { search { ImageUtils.loadImageUri(ctx, uri, 6_000_000) } } }
                        item(key = "h_recent", span = { full }) {
                            androidx.compose.material3.Text(com.umutk.pulse.tr("Recents", "Son fotoğraflar"), color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp))
                        }
                    }
                    items(recentShown, key = { it.toString() }) { uri -> PhotoCell(uri, panel) { search { ImageUtils.loadImageUri(ctx, uri, 6_000_000) } } }
                }
                else Box(Modifier.fillMaxWidth().height(if (photosOpen) 200.dp else 96.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(panel).clickable {
                        if (!photosOk) runCatching { askPerms.launch(arrayOf(photoPerm)) }
                        else runCatching { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    }, contentAlignment = Alignment.Center) { CIc("image", T.sub, 28.dp) }
                }
            }
            // a line to type a search in: Google for a Turkish text, DuckDuckGo otherwise (both with their AI answer)
            var q by remember { mutableStateOf("") }
            // searched inside CTS, on its own results page (no browser)
            fun go() {
                val t = q.trim(); if (t.isEmpty()) return
                ownQuery = t
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(48.dp).clip(RoundedCornerShape(24.dp)).background(panel).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CIc("search", T.sub, 20.dp)
                Box(Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                    if (q.isEmpty()) androidx.compose.material3.Text(com.umutk.pulse.tr("Search", "Ara"), color = T.sub, fontSize = 16.sp)
                    androidx.compose.foundation.text.BasicTextField(q, { q = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(T.text),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { go(); defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Done) }),
                        modifier = Modifier.fillMaxWidth())
                }
                if (q.isNotBlank()) Box(Modifier.size(36.dp).clip(CircleShape).clickable { go() }, contentAlignment = Alignment.Center) { CIc("send", T.text, 20.dp) }
                else Box(Modifier.size(36.dp).clip(CircleShape).clickable { historyOpen = true }, contentAlignment = Alignment.Center) { CIc("history", T.sub, 20.dp) }
            }
        }
    }
    if (historyOpen && ownQuery == null) Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        CtsHistoryPage(onPick = { t -> ownQuery = t; historyOpen = false }, onClose = { historyOpen = false })
    }
    ownQuery?.let { oq ->
        androidx.activity.compose.BackHandler { ownQuery = null }
        Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).clickable { ownQuery = null }, contentAlignment = Alignment.Center) { CIc("back", Color.White, 22.dp) }
                androidx.compose.material3.Text(oq, color = Color.White, fontSize = 17.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 6.dp))
            }
            Box(Modifier.fillMaxSize()) { CtsOwnResults(oq, { c -> ctsPlainWeb(c) }) { url -> ctsOpenInBrowser(ctx, url) } }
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
        if (failed) CIc("warning", Color.White, 28.dp)
    }
}
