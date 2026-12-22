package com.umutk.pulse

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animate
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import com.umutk.pulse.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import android.widget.VideoView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Extensions the Pulse file manager hands to the photo viewer. */
val IMG_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")

/** Camera RAW files: the picture is developed by the RAW editor (CalibRaw), not by the photo viewer. */
val RAW_EXTS = setOf("dng", "cr2", "cr3", "nef", "nrw", "arw", "raf", "orf", "rw2", "pef", "srw")
private const val RAW_EDITOR = "de.duecki.calibraw"
private const val RAW_EDITOR_PAGE = "https://github.com/Duecki1/CalibRaw/releases/latest"

/** Opens a RAW file in the RAW editor when it is installed (it takes the file from Pulse); otherwise its release page. */
fun rawOpen(ctx: Context, f: File) {
    val installed = runCatching { ctx.packageManager.getPackageInfo(RAW_EDITOR, 0); true }.getOrDefault(false)
    val i = if (installed) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, "image/*").setPackage(RAW_EDITOR)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = android.content.ClipData.newRawUri("", uri) }
    } else Intent(Intent.ACTION_VIEW, Uri.parse(RAW_EDITOR_PAGE))
    if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (e: Exception) { Toast.makeText(ctx, tr("No app can open this file", "Bu dosyayı açacak uygulama yok"), Toast.LENGTH_SHORT).show() }
}

/** One picture of the viewer: a local file (editable, deletable) or just a content / file URI from another app. */
internal class ImgSrc(val uri: Uri, val file: File?, val name: String)

/** Opens [f] in the Pulse photo viewer; the other pictures of its folder can be swiped to. */
fun imgOpen(ctx: Context, f: File) {
    val i = Intent(ctx, ImageViewActivity::class.java).setData(Uri.fromFile(f)).putExtra("path", f.absolutePath)
    if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(i) } catch (e: Exception) { Toast.makeText(ctx, "Could not open: ${e.message ?: e.javaClass.simpleName}", Toast.LENGTH_LONG).show() }
}

/** The pictures of [folder], sorted by name. */
internal fun imgSiblingsOf(folder: File): List<File> =
    runCatching {
        folder.listFiles()?.filter { it.isFile && !it.name.startsWith(".") && it.extension.lowercase() in IMG_EXTS }?.sortedBy { it.name.lowercase() } ?: emptyList()
    }.getOrDefault(emptyList())

/** Extra of [ImageViewActivity]: open the picture (a screenshot) straight in the editor on this tab (0 crop, 3 pen). */
const val SHOT_TAB = "shot_tab"

class ImageViewActivity : ComponentActivity() {
    private val items = mutableStateListOf<ImgSrc>()
    private var startIdx = 0
    private val favAsk = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()) { PhotosPrefs.tick++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (com.umutk.pulse.StandaloneSetup.gate(this)) return
        Cfg.load(this); Opt.load(this); PhotosPrefs.load(this); PhotosPrefs.apply()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0); paintPhotos()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val shotTab = intent.getIntExtra(SHOT_TAB, -1)
        if (shotTab >= 0 && intent.data != null) { openShot(shotTab); return }
        val uri = intent.data
        val fromPath = intent.getStringExtra("path")?.let { File(it) }?.takeIf { it.isFile }
        val f = fromPath ?: if (uri != null && uri.scheme == "file") uri.path?.let { File(it) }?.takeIf { it.isFile } else null
        if (f != null) {
            val sib = f.parentFile?.let { imgSiblingsOf(it) } ?: emptyList()
            val list = if (sib.any { it.absolutePath == f.absolutePath }) sib else listOf(f)
            list.forEach { items.add(ImgSrc(Uri.fromFile(it), it, it.name)) }
            startIdx = list.indexOfFirst { it.absolutePath == f.absolutePath }.coerceAtLeast(0)
        } else if (uri != null) {
            items.add(ImgSrc(uri, null, nameOf(uri)))
        }
        // started from the launcher (no picture): the gallery of the device, a tap opens the viewer and back returns to the gallery
        val gallery = items.isEmpty()
        if (gallery) PhotosCache.prewarm(this)
        PhotosPrefs.launchSender = { sender -> favAsk.launch(androidx.activity.result.IntentSenderRequest.Builder(sender).build()) }
        setContent { LookHost(transparent = false, lookId = PhotosPrefs.look) { th ->
            if (PhotosPrefs.amoled && th.material) Look.resolved = PhotosPrefs.black(th)
            var viewing by remember { mutableStateOf(!gallery) }
            // Back on a picture opened from the gallery closes only the picture: the gallery (its cover page) stays as it was, the app is not left
            androidx.activity.compose.BackHandler(enabled = gallery && viewing) { viewing = false; items.clear() }
            // the gallery stays composed under the viewer: coming back leaves it where it was (nothing is read or drawn again), the viewer lies over it
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                if (gallery) androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(th.bg).navigationBarsPadding()) { PhotosGalleryScreen { l, i -> items.clear(); items.addAll(l); startIdx = i; viewing = true } }
                if (viewing) androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(th.bg).pointerInput(Unit) { detectTapGestures { } }) {
                    ImgViewerScreen(items, startIdx) { if (gallery) { viewing = false; items.clear() } else finish() }
                }
                // the app's first screen, once, when the gallery is started from the launcher
                if (gallery) AppIntroGate("photos", th, onRecent = { u -> items.clear(); items.add(ImgSrc(u, null, "")); startIdx = 0; viewing = true }) {}
            }
        } }
    }

    /**
     * A screenshot straight into the editor (from the screenshot toolbar): crop with a suggested crop that sticks to the picture's edges,
     * or the pen; ✓ saves it in place, share sends it, the red-dot share sends it and deletes the screenshot.
     */
    private fun openShot(tab: Int) {
        val uri = intent.data ?: return finish()
        val f = intent.getStringExtra("path")?.let { File(it) }?.takeIf { it.isFile }
        val src = ImgSrc(if (f != null) Uri.fromFile(f) else uri, f, f?.name ?: nameOf(uri))
        val dm = android.util.DisplayMetrics().also { @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealMetrics(it) }
        fun dim(name: String): Int = resources.getIdentifier(name, "dimen", "android").takeIf { it != 0 }?.let { runCatching { resources.getDimensionPixelSize(it) }.getOrNull() } ?: 0
        val h = dm.heightPixels.coerceAtLeast(1).toFloat()
        val opts = ShotOpts(dm.widthPixels / h, dim("status_bar_height") / h, dim("navigation_bar_height") / h) { bmp, delete ->
            val out = runCatching {
                val dir = File(cacheDir, "shots").apply { mkdirs(); listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() } }
                File(dir, "Screenshot_" + System.currentTimeMillis() + ".png").also { o -> o.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            }.getOrNull()
            val su = out?.let { runCatching { androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", it) }.getOrNull() }
            if (su == null) Toast.makeText(this, tr("Could not share", "Paylaşılamadı"), Toast.LENGTH_SHORT).show()
            else {
                val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, su).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                runCatching { startActivity(Intent.createChooser(send, null)) }
                // what is shared is its own copy, so the screenshot can go at once
                if (delete) { shotDelete(uri, f); finish() }
            }
        }
        setContent { LookHost(transparent = false, lookId = PhotosPrefs.look) { th ->
            if (PhotosPrefs.amoled && th.material) Look.resolved = PhotosPrefs.black(th)
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(th.bg)) {
                ImageEditor(src, { finish() }, tab, opts) { _, _ -> finish() }
            }
        } }
    }

    private fun shotDelete(uri: Uri, f: File?) {
        if (f != null && runCatching { f.delete() }.getOrDefault(false)) {
            android.media.MediaScannerConnection.scanFile(this, arrayOf(f.absolutePath), null, null)
            if (uri.scheme == "content") runCatching { contentResolver.delete(uri, null, null) }
            return
        }
        if (uri.scheme == "content") runCatching { contentResolver.delete(uri, null, null) }
    }

    // the Photos look / language are process-wide singletons: give the other Pulse screens their own back
    private fun paintPhotos() = paintWindow(Look.mode == "dark" || (Look.mode != "light" && (resources.configuration.uiMode and 0x30) == 0x20), PhotosPrefs.amoled, Look.theme)
    private fun enter() = AppLookGuard.enter({ PhotosPrefs.apply() }, { paintPhotos() })
    override fun onStart() { enter(); super.onStart() }
    override fun onResume() { enter(); super.onResume() }
    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }
    override fun onDestroy() { super.onDestroy(); PhotosPrefs.launchSender = null; AppLookGuard.leave(this) }

    private fun nameOf(uri: Uri): String {
        if (uri.scheme == "file") return uri.lastPathSegment ?: "image"
        return runCatching { contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()
            ?: uri.lastPathSegment?.substringAfterLast('/') ?: "image"
    }
}

// ---------------------------------------------------------------------------------------------------------------- decoding

internal fun imgStream(ctx: Context, s: ImgSrc): InputStream? =
    runCatching { if (s.file != null) FileInputStream(s.file) else ctx.contentResolver.openInputStream(s.uri) }.getOrNull()

private fun imgExifMatrix(ctx: Context, s: ImgSrc): android.graphics.Matrix? = runCatching {
    imgStream(ctx, s)?.use { ins ->
        val o = ExifInterface(ins).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        val m = android.graphics.Matrix()
        when (o) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(-90f); m.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(-90f)
            else -> return@use null
        }
        m
    }
}.getOrNull()

/** Decodes [s] sub-sampled so the long edge stays around [maxDim] pixels, with the EXIF rotation applied. Null when it cannot be read. */
internal fun imgDecode(ctx: Context, s: ImgSrc, maxDim: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    imgStream(ctx, s)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
    var raw = imgStream(ctx, s)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null
    // the sub-sample is a power of two, so the picture can still be up to twice the wanted size (a 50 MP photo came out 4000 px and about 50 MB, more than a texture
    // of the phone's graphics chip or the heap allows once it is drawn zoomed): it is brought down to exactly the wanted long edge
    val long = max(raw.width, raw.height)
    if (long > maxDim) {
        val k = maxDim.toFloat() / long
        val sm = Bitmap.createScaledBitmap(raw, (raw.width * k).toInt().coerceAtLeast(1), (raw.height * k).toInt().coerceAtLeast(1), true)
        if (sm !== raw) { raw.recycle(); raw = sm }
    }
    val m = imgExifMatrix(ctx, s)
    if (m == null) raw else (Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also { if (it !== raw) raw.recycle() })
}.getOrNull()

/** Frame of a video (API 29+); null for anything else. */
private fun videoThumb(ctx: Context, s: ImgSrc, px: Int): Bitmap? = runCatching {
    if (android.os.Build.VERSION.SDK_INT < 29) return@runCatching null
    val sz = android.util.Size(px, px)
    if (s.file != null) android.media.ThumbnailUtils.createVideoThumbnail(s.file, sz, null) else ctx.contentResolver.loadThumbnail(s.uri, sz, null)
}.getOrNull()

/** Small thumbnails shared by the grid and the filmstrip. */
internal object ImgThumbs {
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 6).toInt().coerceAtLeast(2 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    fun get(k: String): Bitmap? = cache.get(k)
    fun put(k: String, b: Bitmap) { cache.put(k, b) }
    fun trim() { cache.evictAll() }
}

@Composable
internal fun ImgThumb(src: ImgSrc, modifier: Modifier = Modifier, px: Int = 220) {
    val ctx = LocalContext.current
    val key = src.uri.toString() + "|" + (src.file?.lastModified() ?: 0L)
    val bmp by produceState<Bitmap?>(ImgThumbs.get(key), key) {
        // a new picture starts from its own cached thumbnail (or none): the one shown for the key before must not stay
        value = ImgThumbs.get(key)
        if (value == null) value = withContext(Dispatchers.IO) {
            // the small pictures are kept on disk too, so the grid fills at once the next time (reading the big photos again was what made it slow)
            val f = java.io.File(ctx.cacheDir, "phthumb/" + Integer.toHexString(key.hashCode()) + "_$px.jpg")
            (runCatching { if (f.isFile) BitmapFactory.decodeFile(f.path) else null }.getOrNull()
                ?: (imgDecode(ctx, src, px) ?: videoThumb(ctx, src, px))?.also { b -> runCatching { f.parentFile?.mkdirs(); f.outputStream().use { o -> b.compress(Bitmap.CompressFormat.JPEG, 82, o) } } })
                ?.also { ImgThumbs.put(key, it) }
        }
    }
    val b = bmp
    val fade by androidx.compose.animation.core.animateFloatAsState(if (b != null) 1f else 0f, androidx.compose.animation.core.tween(180), label = "thumb")
    Box(modifier.background(T.line.copy(alpha = .35f))) {
        if (b != null) Image(remember(b) { b.asImageBitmap() }, null, Modifier.fillMaxSize().graphicsLayer { alpha = fade }, contentScale = ContentScale.Crop)
    }
}

/** Thumbnail grid of the pictures of [folder]; [onOpen] gets the tapped file. */
@Composable
fun ImageGalleryGrid(folder: File, onOpen: (File) -> Unit) {
    val files = remember(folder) { imgSiblingsOf(folder) }
    if (files.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(48.dp), T.sub) }
        return
    }
    val r = if (T.material) 10.dp else 0.dp
    LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        items(files, key = { it.absolutePath }) { f ->
            ImgThumb(ImgSrc(Uri.fromFile(f), f, f.name), Modifier.aspectRatio(1f).clip(RoundedCornerShape(r)).clickable { onOpen(f) })
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------- live photos

/** A live photo's video: [pair] is a same-name .mov / .mp4 beside the picture, otherwise the MP4 sits in the last [tail] bytes of the JPEG (0 = find it by its "ftyp" box). */
internal class LiveInfo(val pair: File?, val tail: Long)

/** Null when [s] is a plain picture. Reads only the first 256 KB (where the XMP packet lives). */
internal fun imgLiveInfo(ctx: Context, s: ImgSrc): LiveInfo? = runCatching {
    s.file?.let { f ->
        val base = f.nameWithoutExtension
        f.parentFile?.listFiles()?.firstOrNull { it.isFile && it.length() in 1..25_000_000L && it.nameWithoutExtension.equals(base, true) && it.extension.lowercase() in setOf("mov", "mp4") }?.takeIf { f.extension.lowercase() in setOf("jpg", "jpeg", "heic", "heif") }?.let { return@runCatching LiveInfo(it, 0) }
    }
    val buf = ByteArray(256 * 1024)
    val n = imgStream(ctx, s)?.use { ins -> var o = 0; while (o < buf.size) { val r = ins.read(buf, o, buf.size - o); if (r <= 0) break; o += r }; o } ?: 0
    if (n < 4 || buf[0] != 0xFF.toByte() || buf[1] != 0xD8.toByte()) return@runCatching null
    val h = String(buf, 0, n, Charsets.ISO_8859_1)
    Regex("MicroVideoOffset\\s*=\\s*\"(\\d+)\"").find(h)?.let { m -> m.groupValues[1].toLong().takeIf { it > 0 }?.let { return@runCatching LiveInfo(null, it) } }
    // ordinary photos also carry MotionPhoto="0": only a flag of 1 plus a real video item counts
    if (!Regex("MotionPhoto\\s*=\\s*\"1\"").containsMatchIn(h)) return@runCatching null
    val len = Regex("<Container:Item[^>]*>").findAll(h).map { it.value }.firstOrNull { it.contains("video/mp4") }
        ?.let { Regex("Item:Length\\s*=\\s*\"(\\d+)\"").find(it)?.groupValues?.get(1)?.toLong() } ?: 0L
    if (len <= 0L) return@runCatching null
    LiveInfo(null, len)
}.getOrNull()

/** The playable video file of a live photo (extracted into the cache for embedded ones), or null. */
internal fun imgLiveFile(ctx: Context, s: ImgSrc, li: LiveInfo): File? = runCatching {
    li.pair?.let { return@runCatching it }
    val out = File(File(ctx.cacheDir, "live").apply { mkdirs() }, "${s.uri.toString().hashCode()}_${s.file?.lastModified() ?: 0L}.mp4")
    if (out.length() > 0) return@runCatching out
    val all = imgStream(ctx, s)?.use { it.readBytes() } ?: return@runCatching null
    var start = if (li.tail in 1 until all.size.toLong()) (all.size - li.tail).toInt() else -1
    if (start < 0) { // shortcut: first "ftyp" after the JPEG header, wrong only if the EXIF thumbnail were an MP4
        val pat = "ftyp".toByteArray(Charsets.ISO_8859_1)
        var i = 8
        while (i < all.size - 4 && start < 0) { if (all[i] == pat[0] && all[i + 1] == pat[1] && all[i + 2] == pat[2] && all[i + 3] == pat[3]) start = i - 4; i++ }
    }
    if (start < 0) return@runCatching null
    out.outputStream().use { it.write(all, start, all.size - start) }
    out
}.getOrNull()

/** Plays [f] in place; [onDone] when it ends or fails. */
@Composable
private fun ImgLivePlayer(f: File, onDone: () -> Unit) {
    AndroidView(factory = { c ->
        VideoView(c).apply {
            setVideoPath(f.absolutePath)
            setOnPreparedListener { it.isLooping = PhotosPrefs.loopVideos; start() }
            setOnCompletionListener { onDone() }
            setOnErrorListener { _, _, _ -> onDone(); true }
        }
    }, modifier = Modifier.fillMaxSize().background(Color.Black), onRelease = { it.stopPlayback() })
}

// ---------------------------------------------------------------------------------------------------------------- actions

internal fun imgShare(ctx: Context, s: ImgSrc) {
    runCatching {
        val uri = if (s.file != null) FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", s.file) else s.uri
        val i = Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun imgSetAs(ctx: Context, s: ImgSrc) {
    runCatching {
        val uri = if (s.file != null) FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", s.file) else s.uri
        val i = Intent(Intent.ACTION_ATTACH_DATA).setDataAndType(uri, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun imgInfoRows(ctx: Context, s: ImgSrc): List<Pair<String, String>> {
    val rows = ArrayList<Pair<String, String>>()
    rows.add(tr("Name", "Ad") to s.name)
    runCatching {
        val len = s.file?.length() ?: ctx.contentResolver.query(s.uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst()) it.getLong(0) else -1L } ?: -1L
        if (len >= 0) rows.add(tr("Size", "Boyut") to Formatter.formatFileSize(ctx, len))
    }
    runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        imgStream(ctx, s)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth > 0) rows.add(tr("Resolution", "Çözünürlük") to "${o.outWidth} × ${o.outHeight}  (${"%.1f".format(Locale.US, o.outWidth * o.outHeight / 1_000_000.0)} MP)")
    }
    s.file?.let { rows.add(tr("Date", "Tarih") to SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it.lastModified()))) }
    rows.add(tr("Path", "Yol") to (s.file?.absolutePath ?: s.uri.toString()))
    return rows
}

// ---------------------------------------------------------------------------------------------------------------- screen

/** The question before a picture is deleted: a small rounded card with the picture's name, Cancel and a red Delete. */
@Composable
private fun ImgDeleteCard(name: String, onCancel: () -> Unit, onDelete: () -> Unit, modifier: Modifier) {
    val red = Color(0xFFE5484D)
    val sh = RoundedCornerShape(22.dp)
    Column(modifier.widthIn(max = 340.dp).clip(sh).background(T.panel.copy(alpha = .98f)).border(1.dp, T.line.copy(alpha = .6f), sh).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Delete, null, Modifier.size(22.dp), red)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Delete this picture?", "Bu resim silinsin mi?"), color = T.text, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(name, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp)).background(T.text.copy(alpha = .08f)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Text(tr("Cancel", "İptal"), color = T.text, fontSize = 14.sp)
            }
            Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp)).background(red).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                Text(tr("Delete", "Sil"), color = Color.White, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun ImgViewerScreen(items: SnapshotStateList<ImgSrc>, start: Int, onFinish: () -> Unit) {
    val ctx = LocalContext.current
    if (items.isEmpty()) { LaunchedEffect(Unit) { onFinish() }; return }
    val pager = rememberPagerState(start.coerceIn(0, items.lastIndex)) { items.size }
    val scope = rememberCoroutineScope()
    var bars by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    var zoomTick by remember { mutableIntStateOf(0) }
    var liveTick by remember { mutableIntStateOf(0) }
    var hasLive by remember { mutableStateOf(false) }
    var favs by remember { mutableStateOf(PhotosPrefs.favs) }
    var rev by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf(PhotosPrefs.exifDefault) }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(PhotosPrefs.keepOn) { view.keepScreenOn = PhotosPrefs.keepOn; onDispose { view.keepScreenOn = false } }
    var del by remember { mutableStateOf(false) }
    var grid by remember { mutableStateOf(false) }
    var slide by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ImgSrc?>(null) }
    val cur = items.getOrNull(pager.currentPage)

    LaunchedEffect(pager.currentPage) { zoomed = false }
    // zoomed in the bars step aside; when the picture is brought back to the whole picture they come back
    LaunchedEffect(zoomed) { bars = !zoomed }
    if (slide) LaunchedEffect(slide) {
        while (slide && items.size > 1) { delay(PhotosPrefs.slideSec * 1000L); runCatching { pager.animateScrollToPage((pager.currentPage + 1) % items.size) } }
    }
    BackHandler(enabled = grid) { grid = false }
    BackHandler(enabled = info) { info = false }

    var pressAt by remember { mutableStateOf(Offset.Zero) }
    fun doDelete(s: ImgSrc) {
        val ok = runCatching { if (s.file != null) s.file.delete() else ctx.contentResolver.delete(s.uri, null, null) > 0 }.getOrDefault(false)
        if (ok) {
            s.file?.let { MediaScannerConnection.scanFile(ctx, arrayOf(it.absolutePath), null, null) }
            items.remove(s)
        } else Toast.makeText(ctx, tr("Could not delete", "Silinemedi"), Toast.LENGTH_SHORT).show()
    }

    val acts = ImgActs(
        onBack = onFinish,
        onShare = { cur?.let { imgShare(ctx, it) } },
        onEdit = { if (cur != null) editing = cur },
        onInfo = { info = true },
        onDelete = { if (cur != null) { if (PhotosPrefs.confirmDelete) del = true else doDelete(cur) } },
        onGrid = if (cur?.file != null) ({ grid = true }) else null,
        onZoom = { zoomTick++ },
        onSlide = { slide = !slide },
        slideOn = slide,
        onSetAs = { cur?.let { imgSetAs(ctx, it) } },
        onLive = if (hasLive) ({ liveTick++ }) else null,
        fav = cur != null && cur.uri.toString() in favs,
        onFav = { cur?.let { favs = PhotosPrefs.toggleFav(ctx, it.uri.toString()) } },
        // the picture searched with Google Lens (the same hand-off as Circle to Search's)
        onLens = { cur?.let { s -> runCatching { com.umutk.pulse.extras.cts.ui.components.searchWithGoogleLens(if (s.file != null) android.net.Uri.fromFile(s.file) else s.uri, ctx) } } },
        // the picture into Pulse's Studio (its quick editor; the ArtCraft apps are listed on its home)
        onStudio = { cur?.let { s -> runCatching {
            val u = if (s.file != null) android.net.Uri.fromFile(s.file) else s.uri
            com.umutk.pulse.extras.studio.studioLaunch(ctx, u)
        } } },
    )
    val rows = remember(info, cur, rev) { if (info && cur != null) imgInfoRows(ctx, cur) else emptyList() }

    Box(Modifier.fillMaxSize().pointerInput(Unit) {
        // where the last finger landed (the bin button's place, for the Delete pill above it); nothing is consumed
        awaitPointerEventScope { while (true) { val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial); e.changes.firstOrNull { it.pressed && !it.previousPressed }?.let { pressAt = it.position } } }
    }) {
        val count = "${pager.currentPage + 1} / ${items.size}"
        val gal = imgKind().let { it == ImgKind.MATERIAL || it == ImgKind.ONEUI || it == ImgKind.COLOROS }
        val stamp = cur?.file?.takeIf { gal }?.lastModified()?.let { Date(it) }
        ImgChrome(if (stamp != null) java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(stamp) else cur?.name ?: "",
            if (stamp != null) SimpleDateFormat("HH:mm", Locale.getDefault()).format(stamp) + "  ·  " + count else count, bars, acts, items, pager.currentPage, { i -> scope.launch { runCatching { pager.scrollToPage(i) } } }) {
            // a swipe up on a picture opens its details (the sheet slides up), a swipe down on it closes them; a zoomed picture is moved by the fingers instead
            val zoomedNow by androidx.compose.runtime.rememberUpdatedState(zoomed)
            val infoNow by androidx.compose.runtime.rememberUpdatedState(info)
            HorizontalPager(pager, Modifier.fillMaxSize().pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(onDragStart = { dy = 0f }, onDragEnd = {
                    if (!zoomedNow && PhotosPrefs.swipeInfo) { if (dy < -110f && !infoNow) info = true else if (dy > 110f && infoNow) info = false }
                }, onVerticalDrag = { _, d -> dy += d })
            }, pageSpacing = 8.dp, userScrollEnabled = !zoomed, key = { items.getOrNull(it)?.uri?.toString() ?: it }) { p ->
                val s = items.getOrNull(p)
                if (s != null) ImgPage(s, rev, p == pager.currentPage, zoomTick, liveTick, { l -> if (p == pager.currentPage) hasLive = l }, { z -> if (p == pager.currentPage) zoomed = z }) { bars = !bars }
            }
        }
        // the details slide up from the bottom and slide away again
        var lastRows by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
        if (rows.isNotEmpty()) lastRows = rows
        androidx.compose.animation.AnimatedVisibility(info, Modifier.align(Alignment.BottomCenter),
            enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(320)) { it } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
            exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(240)) { it } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))) {
            ImgInfoSheet(lastRows, { info = false }, onSwipe = { step ->
                val to = pager.currentPage + step
                if (to in items.indices) scope.launch { runCatching { pager.animateScrollToPage(to) } }
            })
        }
        // the question before a delete: one red "Delete" right above the bin button that was pressed (one more tap deletes; a tap elsewhere cancels)
        if (del && cur != null) {
            BackHandler { del = false }
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { del = false } })
            val dens = androidx.compose.ui.platform.LocalDensity.current
            val red = Color(0xFFE5484D)
            var pillW by remember { mutableIntStateOf(0) }
            var pillH by remember { mutableIntStateOf(0) }
            Row(Modifier.offset { IntOffset((pressAt.x - pillW / 2f).roundToInt().coerceAtLeast(8), (pressAt.y - pillH - with(dens) { 34.dp.toPx() }).roundToInt().coerceAtLeast(8)) }
                .onSizeChanged { pillW = it.width; pillH = it.height }
                .shadow(6.dp, RoundedCornerShape(if (T.radius > 0.dp) 20.dp else 0.dp)).clip(RoundedCornerShape(if (T.radius > 0.dp) 20.dp else 0.dp)).background(red)
                .clickable { del = false; doDelete(cur) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ImgIc("delete", Icons.Outlined.Delete, Color.White, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(tr("Delete", "Sil"), color = Color.White, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
            }
        }
        val gridFolder = cur?.file?.parentFile
        if (grid && gridFolder != null) {
            val folder = gridFolder
            Column(Modifier.fillMaxSize().background(T.bg).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ImgIcBtn({ grid = false }) { ImgIc("back", Icons.Outlined.ArrowBack, T.text) }
                    Text(folder.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                Box(Modifier.weight(1f)) {
                    ImageGalleryGrid(folder) { f ->
                        val i = items.indexOfFirst { it.file?.absolutePath == f.absolutePath }
                        grid = false
                        if (i >= 0) scope.launch { runCatching { pager.scrollToPage(i) } }
                    }
                }
            }
        }
        editing?.let { e ->
            ImageEditor(e, { editing = null }) { saved, overwritten ->
                editing = null
                if (overwritten) rev++
                else {
                    val at = (items.indexOf(e) + 1).coerceIn(0, items.size)
                    items.add(at, ImgSrc(Uri.fromFile(saved), saved, saved.name))
                    scope.launch { runCatching { pager.scrollToPage(at) } }
                }
            }
        }
    }
}

/**
 * Where a picture lies in its page, and all the arithmetic of the zoom: [scale] 1 is the whole picture (fitted to the page), more is zoomed in; [tx] and [ty] are how far
 * the picture is moved from the middle of the page, in pixels. The picture never leaves the page's edges (it can only be moved as far as its edges allow).
 */
@Stable
private class ZoomState {
    var scale by mutableFloatStateOf(1f)
    var tx by mutableFloatStateOf(0f)
    var ty by mutableFloatStateOf(0f)
    var viewW = 0f
    var viewH = 0f
    var picW = 0
    var picH = 0
    val zoomed: Boolean get() = scale > 1.01f

    /** The size of the picture when it is the whole picture in the page. */
    fun fitScale(): Float = if (picW <= 0 || picH <= 0 || viewW <= 0f || viewH <= 0f) 0f else min(viewW / picW, viewH / picH)

    private fun roomX(sc: Float) = max(0f, (picW * fitScale() * sc - viewW) / 2f)
    private fun roomY(sc: Float) = max(0f, (picH * fitScale() * sc - viewH) / 2f)

    /** Puts the picture at zoom [sc], moved by [x] [y]; the move is cut to what keeps the picture over the page. */
    fun place(sc: Float, x: Float, y: Float) {
        if (!sc.isFinite() || !x.isFinite() || !y.isFinite()) return
        if (sc <= 1.001f) { reset(); return }
        scale = sc
        tx = x.coerceIn(-roomX(sc), roomX(sc))
        ty = y.coerceIn(-roomY(sc), roomY(sc))
    }

    /** One step of a pinch or a drag: zoom by [factor] around [fx] [fy] (a point of the page, from its middle), then move by [px] [py]. */
    fun step(fx: Float, fy: Float, factor: Float, px: Float, py: Float, maxZoom: Float) {
        val ns = (scale * factor).coerceIn(1f, maxZoom)
        val k = ns / scale
        place(ns, tx * k + fx * (1 - k) + px, ty * k + fy * (1 - k) + py)
    }

    fun reset() { scale = 1f; tx = 0f; ty = 0f }
}

/**
 * One page of the pager: the picture with its own zoom (two fingers to zoom, one finger to move it when zoomed, a double tap to zoom in on the point touched and back out).
 * The picture is read once at a size that stays sharp when zoomed (the long edge 2048 px) and drawn straight onto a canvas at the place [ZoomState] gives it.
 * A single tap hides or shows the bars; a LIVE picture plays by a long press or its chip.
 */
@Composable
private fun ImgPage(s: ImgSrc, rev: Int, active: Boolean, zoomTick: Int, liveTick: Int, onLive: (Boolean) -> Unit, onZoomed: (Boolean) -> Unit, onTap: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val live by produceState<LiveInfo?>(null, s, rev) { value = withContext(Dispatchers.IO) { imgLiveInfo(ctx, s) } }
    var vid by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }
    // the picture: false while it is read, then true with the picture (null when it cannot be read)
    // the small picture of the grid (when there is one) shows at once; the big one is read after a moment, so running through the strip does not read every picture it passes
    val thumb = remember(s) { ImgThumbs.get(s.uri.toString() + "|" + (s.file?.lastModified() ?: 0L)) }
    val pic by produceState<Pair<Boolean, Bitmap?>>(false to null, s, rev) {
        value = false to null
        if (thumb != null) delay(140)
        value = true to withContext(Dispatchers.IO) { imgDecode(ctx, s, 2048) }
    }
    val bmp = pic.second
    val img = remember(bmp) { bmp?.takeIf { !it.isRecycled }?.asImageBitmap() }
    val z = remember(s, rev) { ZoomState() }
    z.picW = bmp?.width ?: 0; z.picH = bmp?.height ?: 0
    val activeNow by androidx.compose.runtime.rememberUpdatedState(active)
    val zoomedNow by androidx.compose.runtime.rememberUpdatedState(onZoomed)
    val tapNow by androidx.compose.runtime.rememberUpdatedState(onTap)
    // how far the zoom may go: the zoom level of the settings, and always at least 4x
    fun maxZoom() = PhotosPrefs.zoomLevel.coerceAtLeast(4f)

    // zoomed in: back to the whole picture; otherwise in to the zoom level of the settings, on the point [fx] [fy] (from the page's middle)
    fun toggle(fx: Float, fy: Float) {
        val s0 = z.scale; val x0 = z.tx; val y0 = z.ty
        var ns = 1f; var x1 = 0f; var y1 = 0f
        if (!z.zoomed) { ns = PhotosPrefs.zoomLevel.coerceIn(1.5f, maxZoom()); x1 = fx * (1 - ns); y1 = fy * (1 - ns) }
        scope.launch { animate(0f, 1f, animationSpec = androidx.compose.animation.core.tween(220)) { v, _ -> z.place(s0 + (ns - s0) * v, x0 + (x1 - x0) * v, y0 + (y1 - y0) * v) } }
    }
    fun playLive() {
        val li = live ?: return
        if (vid != null) { vid = null; return }
        if (busy) return
        busy = true
        scope.launch { vid = withContext(Dispatchers.IO) { imgLiveFile(ctx, s, li) }; busy = false }
    }
    var seenLive by remember { mutableIntStateOf(liveTick) }
    LaunchedEffect(live != null, active) { if (active) { onLive(live != null); if (live != null && PhotosPrefs.liveAuto) playLive() } }
    LaunchedEffect(liveTick) { if (liveTick != seenLive) { seenLive = liveTick; if (active) playLive() } }
    var seen by remember { mutableIntStateOf(zoomTick) }
    LaunchedEffect(zoomTick) { if (zoomTick != seen) { seen = zoomTick; if (active) toggle(0f, 0f) } }
    LaunchedEffect(z.zoomed, active) { if (active) onZoomed(z.zoomed) }
    LaunchedEffect(active) { if (!active) { z.reset(); vid = null } }

    Box(Modifier.fillMaxSize().onSizeChanged { z.viewW = it.width.toFloat(); z.viewH = it.height.toFloat() }
        .systemGestureExclusion() // (a pinch near the edge was taken for Android's back swipe and closed the picture)
        // taps: one hides or shows the bars (or stops a playing LIVE picture), two zoom in or out, a long press plays a LIVE picture
        .pointerInput(img, live) {
            detectTapGestures(
                onTap = { if (vid != null) vid = null else tapNow() },
                onDoubleTap = { p -> toggle(p.x - size.width / 2f, p.y - size.height / 2f) },
                onLongPress = { if (live != null) playLive() })
        }
        // the fingers: two zoom and move the picture; one moves it only while it is zoomed (at the whole picture the pager turns the page)
        .pointerInput(img) {
            awaitEachGesture {
                val first = awaitFirstDown(requireUnconsumed = false)
                // one finger on a zoomed picture moves it only once it has really moved: a tap (and the two of a double tap, which zooms back out)
                // stays a tap, instead of being eaten as a tiny move
                var panning = false
                do {
                    val ev = awaitPointerEvent()
                    val down = ev.changes.count { it.pressed }
                    if (down >= 2 && activeNow) zoomedNow(true) // the pager stops turning pages as the second finger lands
                    if (!panning && down == 1) ev.changes.firstOrNull { it.id == first.id }?.let { if ((it.position - first.position).getDistance() > viewConfiguration.touchSlop) panning = true }
                    if (down >= 2 || (z.zoomed && panning)) {
                        val factor = if (down >= 2) ev.calculateZoom().takeIf { it.isFinite() && it > 0f } ?: 1f else 1f
                        val pan = ev.calculatePan().let { if (it.x.isFinite() && it.y.isFinite()) it else Offset.Zero }
                        val c = ev.calculateCentroid(useCurrent = true)
                        if (c.isSpecified) z.step(c.x - size.width / 2f, c.y - size.height / 2f, factor, pan.x, pan.y, maxZoom())
                        ev.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } while (ev.changes.any { it.pressed })
                if (activeNow) zoomedNow(z.zoomed)
            }
        }, contentAlignment = Alignment.Center) {
        when {
            !pic.first -> if (thumb != null) Image(remember(thumb) { thumb.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                else CircularProgressIndicator(Modifier.size(28.dp), color = Look.accent, strokeWidth = 2.dp)
            img == null -> Icon(Icons.Outlined.BrokenImage, null, Modifier.size(48.dp), T.sub)
            else -> Canvas(Modifier.fillMaxSize()) {
                // the picture's place: its fitted size times the zoom, around the middle of the page, moved by tx / ty
                val fit = min(size.width / img.width, size.height / img.height)
                val w = img.width * fit * z.scale; val h = img.height * fit * z.scale
                drawImage(img, dstOffset = IntOffset(((size.width - w) / 2f + z.tx).roundToInt(), ((size.height - h) / 2f + z.ty).roundToInt()),
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)), filterQuality = FilterQuality.Medium)
            }
        }
        vid?.let { f -> ImgLivePlayer(f) { vid = null } }
        if (live != null && active && imgKind() != ImgKind.MATERIAL) Row(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 12.dp, top = 64.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = .55f))
            .clickable { playLive() }.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (vid != null) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, null, Modifier.size(14.dp), Color.White)
            Spacer(Modifier.width(3.dp))
            Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
}
