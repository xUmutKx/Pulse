package com.umutk.pulse

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import java.io.File

/**
 * Pulse's own file picker, in place of Android's document picker. Every place that opened the system picker (open a file, several files, a photo,
 * save a file) goes through these contracts instead: they start [PulsePickActivity], which browses the phone's storage in Pulse's look, and hand
 * back a content address of the chosen file.
 */
object PulsePick {
    const val FLAG = "pulse_pick"

    private fun intent(c: Context, mode: String, mimes: Array<String>, name: String = ""): Intent {
        val own = Intent(c, PulsePickActivity::class.java).putExtra(FLAG, true).putExtra("mode", mode).putExtra("mimes", mimes).putExtra("name", name)
        // A standalone app (Messages, AI, ...) may be built without Pulse's picker: hand the job to the system's picker then.
        if (runCatching { c.packageManager.resolveActivity(own, 0) }.getOrNull() != null) return own
        val types = mimes.filter { it.isNotBlank() }.ifEmpty { listOf("*/*") }
        return when (mode) {
            "folder" -> Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            "save" -> Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(types.first()).putExtra(Intent.EXTRA_TITLE, name)
            else -> Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(if (types.size == 1) types.first() else "*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, types.toTypedArray()).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, mode == "multi")
        }
    }

    /** The picked address: Pulse's picker marks its answer; the system picker's answer is taken as it is. */
    private fun picked(resultCode: Int, intent: Intent?): Uri? = if (resultCode == Activity.RESULT_OK) intent?.data else null

    /** The address a picked file is handed on with: a FileProvider address (names and sizes can be asked for, and it reads and writes like any document). */
    fun uriOf(c: Context, f: File): Uri = runCatching { FileProvider.getUriForFile(c, c.packageName + ".files", f) }.getOrElse { Uri.fromFile(f) }

    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun createIntent(context: Context, input: Array<String>): Intent = intent(context, "open", input)
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            picked(resultCode, intent)
    }

    class GetContent : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: Context, input: String): Intent = intent(context, "open", arrayOf(input))
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            picked(resultCode, intent)
    }

    class OpenMultipleDocuments : ActivityResultContract<Array<String>, List<Uri>>() {
        override fun createIntent(context: Context, input: Array<String>): Intent = intent(context, "multi", input)
        override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
            if (intent == null || resultCode != Activity.RESULT_OK) return emptyList()
            val clip = intent.clipData ?: return listOfNotNull(intent.data)
            return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
        }
    }

    class PickVisualMedia : ActivityResultContract<PickVisualMediaRequest, Uri?>() {
        override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
            val mimes = when (val t = input.mediaType) {
                is ActivityResultContracts.PickVisualMedia.ImageOnly -> arrayOf("image/*")
                is ActivityResultContracts.PickVisualMedia.VideoOnly -> arrayOf("video/*")
                is ActivityResultContracts.PickVisualMedia.SingleMimeType -> arrayOf(t.mimeType)
                else -> arrayOf("image/*", "video/*")
            }
            return intent(context, "open", mimes)
        }
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            picked(resultCode, intent)
    }

    class CreateDocument(private val mime: String) : ActivityResultContract<String, Uri?>() {
        override fun createIntent(context: Context, input: String): Intent = intent(context, "save", arrayOf(mime), input)
        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            picked(resultCode, intent)
    }

    /** A folder of the phone: the path comes back as text (no system picker has a folder path to fall back to, so this one is always Pulse's own). */
    class PickFolder : ActivityResultContract<Unit, String?>() {
        override fun createIntent(context: Context, input: Unit): Intent = intent(context, "folder", emptyArray())
        override fun parseResult(resultCode: Int, intent: Intent?): String? {
            if (resultCode != Activity.RESULT_OK) return null
            intent?.getStringExtra("path")?.let { return it }
            // The system's folder picker answers with a tree address: "primary:Music" is /storage/emulated/0/Music.
            val tree = intent?.data ?: return null
            val id = runCatching { android.provider.DocumentsContract.getTreeDocumentId(tree) }.getOrNull() ?: return null
            val vol = id.substringBefore(':'); val rel = id.substringAfter(':', "")
            val root = if (vol == "primary") "/storage/emulated/0" else "/storage/$vol"
            return if (rel.isEmpty()) root else "$root/$rel"
        }
    }

    private val MARKS = Regex("\\p{Mn}+")
    /** A name made easy to search: marks taken off (ç→c, ş→s, ğ→g, ö→o, ü→u, İ→i) and dotless ı read as i, all small letters in a fixed (not the phone's) language. */
    fun fold(s: String): String = MARKS.replace(java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD), "").replace('ı', 'i').lowercase(java.util.Locale.ROOT)

    /** True when [name] fits the wanted types ("image/*", "audio/mpeg", "*/*"); an unknown type is let through so a file is never hidden by mistake. */
    fun fits(name: String, mimes: List<String>): Boolean {
        val want = mimes.map { it.substringBefore(';').trim().lowercase(java.util.Locale.ROOT) }
        if (want.isEmpty() || want.any { it == "*/*" || it == "*" || it.isBlank() }) return true
        val ext = name.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT)
        // a picture, song or video asked for by its group is known by the extension too (Android's table calls an .ogg "application/ogg" on some phones)
        val group = when (ext) { in EXT_IMG -> "image/"; in EXT_VID -> "video/"; in EXT_AUD -> "audio/"; else -> null }
        if (group != null && want.any { it == "$group*" }) return true
        val m = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.lowercase(java.util.Locale.ROOT) ?: return true
        // "image/jpg" is how some apps write "image/jpeg"
        val same = { w: String -> w == m || (w == "image/jpg" && m == "image/jpeg") }
        return want.any { w -> same(w) || (w.endsWith("/*") && m.startsWith(w.removeSuffix("*"))) }
    }
}

/** The picker window itself: folders and the files that fit, in the app's look. One tap picks a file; several-file mode ticks them; save mode asks for the name. */
class PulsePickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Cfg.load(this); Opt.load(this)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val mode = intent.getStringExtra("mode") ?: "open"
        val mimes = intent.getStringArrayExtra("mimes")?.toList().orEmpty()
        val suggested = intent.getStringExtra("name").orEmpty()
        val look = ExtraToolLook.get(this)
        setContent {
            LookHost(lookId = look) { th ->
                Box(Modifier.fillMaxSize().background(th.bg).statusBarsPadding().navigationBarsPadding()) {
                    PickerBody(mode, mimes, suggested, onCancel = { setResult(RESULT_CANCELED, Intent().putExtra(PulsePick.FLAG, true)); finish() }, direct = { r -> setResult(RESULT_OK, r.putExtra(PulsePick.FLAG, true)); finish() }) { files ->
                        if (mode == "folder") { setResult(RESULT_OK, Intent().putExtra(PulsePick.FLAG, true).putExtra("path", files.firstOrNull()?.path)); finish(); return@PickerBody }
                        val uris = files.map { PulsePick.uriOf(this@PulsePickActivity, it) }
                        val out = Intent().putExtra(PulsePick.FLAG, true).setData(uris.firstOrNull())
                        if (uris.size > 1) out.clipData = ClipData.newRawUri("files", uris[0]).also { c -> uris.drop(1).forEach { c.addItem(ClipData.Item(it)) } }
                        out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                        setResult(RESULT_OK, out); finish()
                    }
                }
            }
        }
    }

    override fun onStop() { super.onStop(); AppLookGuard.leave(this) }
}

/** Pictures for the rows: a small decoded copy of an image, a frame of a video, the icon of an APK. Made off the main thread and kept (most recent 200). */
private object PickThumbs {
    val cache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(200)
    private val IMG = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private val VID = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts")

    fun make(ctx: Context, f: File, px: Int = 128): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
        val ext = f.extension.lowercase()
        val bmp: android.graphics.Bitmap? = when {
            ext in IMG -> {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(f.path, o)
                var sample = 1
                while (o.outWidth / (sample * 2) >= px && o.outHeight / (sample * 2) >= px) sample *= 2
                val raw = android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                // a camera photo is stored as the sensor saw it and marked with how to turn it: the thumbnail is turned the same way
                val deg = when (runCatching { android.media.ExifInterface(f.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
                if (raw != null && deg != 0f) android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, android.graphics.Matrix().apply { postRotate(deg) }, true) else raw
            }
            ext in VID -> if (android.os.Build.VERSION.SDK_INT >= 29) android.media.ThumbnailUtils.createVideoThumbnail(f, android.util.Size(px + 32, px + 32), null)
                else android.media.MediaMetadataRetriever().let { r -> try { r.setDataSource(f.path); r.frameAtTime } finally { r.release() } }
            ext == "apk" -> ctx.packageManager.getPackageArchiveInfo(f.path, 0)?.applicationInfo?.let { ai ->
                ai.sourceDir = f.path; ai.publicSourceDir = f.path
                ai.loadIcon(ctx.packageManager).toBitmap(96, 96)
            }
            else -> null
        }
        bmp?.asImageBitmap()
    }.getOrNull()
}

@Composable
private fun RowIcon(f: File, box: androidx.compose.ui.unit.Dp = 44.dp, px: Int = 128, modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val key = f.path + "@" + px
    val img by produceState<androidx.compose.ui.graphics.ImageBitmap?>(PickThumbs.cache.get(key), key) {
        if (value == null && f.isFile) value = (kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PickThumbs.make(ctx, f, px) }
            // the rest gets the same preview as in Files: a PDF's first page, a document's page, an app's icon, a song's cover, code
            ?: if (com.umutk.pulse.features.canPreview(f)) runCatching { com.umutk.pulse.features.Thumbs.load(ctx, f) }.getOrNull() else null)?.also { PickThumbs.cache.put(key, it) }
    }
    Box(modifier.size(box).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).background(T.panel), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) androidx.compose.foundation.Image(b, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        // no preview: the icon of its kind (music, document, archive …), not one sign for every file
        else PIcon(if (f.isDirectory) "folder" else com.umutk.pulse.features.exKindIcon(f), T.accent, if (box > 60.dp) 40.dp else 26.dp)
    }
}

/** A file's picture as a button of its own: a tap does [onOpen] (in a list the file opens to look at, a large tile picks it), holding it shows it large until the finger is lifted. A folder's belongs to its row. */
@Composable
private fun PickThumb(f: File, top: File, onOpen: (File) -> Unit, box: androidx.compose.ui.unit.Dp = 44.dp, px: Int = 128, modifier: Modifier = Modifier) {
    val dir = remember(f.path) { f.isDirectory }
    if (dir) { RowIcon(f, box, px, modifier); return }
    var peek by remember(f.path) { mutableStateOf(false) }
    val open by androidx.compose.runtime.rememberUpdatedState(onOpen)
    Box(modifier.pointerInput(f.path) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false).consume()
            var held = true
            val up = withTimeoutOrNull(300L) { waitForUpOrCancellation().also { held = false } }
            if (!held) { if (up != null) { up.consume(); open(f) }; return@awaitEachGesture }
            peek = true
            try { do { val e = awaitPointerEvent(); e.changes.forEach { it.consume() } } while (e.changes.any { it.pressed }) } finally { peek = false }
        }
    }) {
        RowIcon(f, box, px, if (modifier === Modifier) Modifier else Modifier.fillMaxSize())
        if (peek) com.umutk.pulse.features.ExPeek(f, top)
    }
}

/** A file looked at inside the picker: a picture (pinch to zoom), the text of a text file, the page of a document; the tick takes it. */
@Composable
private fun PickView(f: File, ok: Boolean, onClose: () -> Unit, onPick: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val img = f.extension.lowercase() in EXT_IMG
    val textual = remember(f.path) { !img && f.extension.lowercase() !in EXT_APK && ofIsText(f) }
    val pic by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path) {
        if (!textual) value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (img) PickThumbs.make(ctx, f, 1600)
            else runCatching { if (f.extension.equals("pdf", true)) com.umutk.pulse.features.pdfFirstPage(f, 1400)?.asImageBitmap() else com.umutk.pulse.features.Thumbs.load(ctx, f) }.getOrNull()
        }
    }
    val lines by produceState<List<String>>(emptyList(), f.path) {
        if (textual) value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { f.inputStream().use { i -> val b = ByteArray(400_000); var n = 0; while (n < b.size) { val r = i.read(b, n, b.size - n); if (r <= 0) break; n += r }; String(b, 0, n) }.lines() }.getOrDefault(emptyList())
        }
    }
    Column(Modifier.fillMaxSize().background(T.bg).pointerInput(Unit) { detectTapGestures { } }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
            Text(f.name, color = T.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
            if (ok) Box(Modifier.size(48.dp).clickable { onPick() }, contentAlignment = Alignment.Center) { PIcon("check", T.accent, 26.dp) }
        }
        if (textual) androidx.compose.foundation.text.selection.SelectionContainer(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                items(lines.size) { i -> Text(lines[i], color = T.text, fontSize = 15.sp) }
            }
        } else {
            var zoom by remember(f.path) { mutableStateOf(1f) }
            var move by remember(f.path) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().pointerInput(f.path) {
                detectTransformGestures { _, pan, z, _ ->
                    zoom = (zoom * z).coerceIn(1f, 6f)
                    val mx = size.width * (zoom - 1f) / 2f; val my = size.height * (zoom - 1f) / 2f
                    move = androidx.compose.ui.geometry.Offset((move.x + pan.x).coerceIn(-mx, mx), (move.y + pan.y).coerceIn(-my, my))
                }
            }, contentAlignment = Alignment.Center) {
                val b = pic
                if (b != null) androidx.compose.foundation.Image(b, f.name, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = move.x; translationY = move.y }, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                else PIcon(com.umutk.pulse.features.exKindIcon(f), T.accent, 64.dp)
            }
        }
    }
}

private val EXT_IMG = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
private val EXT_VID = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts")
private val EXT_AUD = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr")
private val EXT_DOC = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf", "odt", "json", "xml", "html", "srt", "ass", "vtt")
private val EXT_ARC = setOf("zip", "rar", "7z", "tar", "gz", "apk", "xapk", "apks")

/** The type filter of the picker: 0 all, 1 pictures, 2 videos, 3 audio, 4 documents, 5 archives and apps. */
/** The kinds the picker's filter offers, in the order of [kindOf]'s numbers. */
private val PICK_KINDS get() = listOf(tr("All", "Hepsi") to "filter", tr("Pictures", "Resimler") to "image", tr("Videos", "Videolar") to "video", tr("Audio", "Ses") to "music",
    tr("Documents", "Belgeler") to "document", tr("Archives", "Arşivler") to "zip", "APK" to "apps")
private fun kindOf(f: File): Int = when (f.extension.lowercase()) { in EXT_APK -> 6; in EXT_IMG -> 1; in EXT_VID -> 2; in EXT_AUD -> 3; in EXT_DOC -> 4; in EXT_ARC -> 5; else -> 0 }
private val EXT_APK = setOf("apk", "xapk", "apks", "apkm")
private fun sizeText(b: Long) = when { b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0); b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0); b >= 1024 -> "%d KB".format(b / 1024); else -> "$b B" }

/** The newest files of the phone (the media index, by the day each was added), kept to the first few hundred that fit the wanted types. */
private fun recentFiles(ctx: Context, mimes: List<String>): List<File> {
    val out = ArrayList<File>()
    runCatching {
        ctx.contentResolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.Files.FileColumns.DATA), null, null,
            "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext() && out.size < 400) {
                val f = File(c.getString(0) ?: continue)
                if (!f.name.startsWith(".") && !pickJunk(f) && PulsePick.fits(f.name, mimes) && f.isFile) out += f
            }
        }
    }
    // the media index is late by a while for a new screenshot, photo or download: the folders they land in are read as well
    val seen = out.mapTo(HashSet()) { it.path }
    val since = System.currentTimeMillis() - 3L * 24 * 3600_000
    val root = Environment.getExternalStorageDirectory()
    val late = (shotDirs() + listOf("DCIM/Camera", "Download", "Pictures", "Movies", "Documents", "Recordings").map { File(root, it) }).flatMap { d ->
        d.listFiles().orEmpty().filter { !it.name.startsWith(".") && it.path !in seen && PulsePick.fits(it.name, mimes) && !pickJunk(it) && it.lastModified() > since && it.isFile }
    }
    return late + out
}

/** What no one attaches: the inner files of apps (databases and their journals, the parts of an installed app). */
private fun pickJunk(f: File): Boolean = f.path.contains("/Android/data/") || f.path.contains("/Android/obb/") || f.name == "base.apk" || (f.name.startsWith("split_") && f.name.endsWith(".apk")) ||
    f.name.endsWith("-wal") || f.name.endsWith("-shm") || f.name.endsWith("-journal") || f.name.endsWith(".workdb")

/** Where this phone keeps its screenshots (Samsung: DCIM, the others: Pictures), the one used last first. */
private fun shotDirs(): List<File> = Environment.getExternalStorageDirectory().let { r -> listOf("DCIM/Screenshots", "Pictures/Screenshots", "Screenshots").map { File(r, it) } }
    .filter { it.isDirectory }.sortedByDescending { it.lastModified() }

/** The last Recent list (with the kinds it was asked for) and the last places: shown at once when a picker opens, while the fresh ones are read. */
private var recentCache: Pair<List<String>, List<File>>? = null
private var placeCache: List<PickPlace> = emptyList()

/** The folder that holds the most songs of the phone (MediaStore's audio rows, counted by folder). */
private var musicFolderCache: File? = null
private fun musicFolder(ctx: Context): File? = musicFolderCache ?: runCatching {
    val counts = HashMap<String, Int>()
    ctx.contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
        while (c.moveToNext()) { val p = c.getString(0) ?: continue; val d = p.substringBeforeLast('/', ""); if (d.isNotEmpty()) counts[d] = (counts[d] ?: 0) + 1 }
    }
    counts.maxByOrNull { it.value }?.key?.let { File(it) }?.takeIf { it.isDirectory }
}.getOrNull()?.also { musicFolderCache = it }

/** The folders opened lately in the picker (newest first, at most six). */
private fun frequent(ctx: Context): List<File> =
    ctx.getSharedPreferences("pulse_pick", Context.MODE_PRIVATE).getString("frequent", "").orEmpty().split('\n').filter { it.isNotBlank() }.map { File(it) }

private fun noteFrequent(ctx: Context, dir: File) {
    if (dir == Environment.getExternalStorageDirectory()) return
    val list = (listOf(dir.path) + frequent(ctx).map { it.path }).distinct().take(6)
    ctx.getSharedPreferences("pulse_pick", Context.MODE_PRIVATE).edit().putString("frequent", list.joinToString("\n")).apply()
}

private fun forgetFrequent(ctx: Context, dir: File) =
    ctx.getSharedPreferences("pulse_pick", Context.MODE_PRIVATE).edit().putString("frequent", frequent(ctx).map { it.path }.filter { it != dir.path }.joinToString("\n")).apply()

/** The places of the side panel: the phone's storage, its usual folders and any memory card. */
private class PickPlace(val name: String, val dir: File, val icon: String, val recent: Boolean = false)

/** The picture of a well-known folder in the side panel; a plain folder for the rest. */
private val PLACE_ICON = mapOf("download" to "download", "dcim" to "camera", "camera" to "camera", "pictures" to "image", "screenshots" to "screenshot", "movies" to "video", "videos" to "video", "music" to "music",
    "audio" to "music", "documents" to "document", "recordings" to "voice", "sounds" to "voice", "notifications" to "bell", "ringtones" to "bell", "alarms" to "clock", "podcasts" to "music", "whatsapp" to "chat", "telegram" to "chat")
private fun placeIcon(d: File) = PLACE_ICON[d.name.lowercase()] ?: "folder"

private fun places(ctx: Context): List<PickPlace> {
    val root = Environment.getExternalStorageDirectory()
    val out = ArrayList<PickPlace>()
    shotDirs().firstOrNull()?.let { out += PickPlace(tr("Screenshots", "Ekran görüntüleri"), it, "screenshot") }
    out += PickPlace(tr("Internal storage", "Dahili depolama"), root, "disk")
    listOf("Download" to tr("Downloads", "İndirilenler"), "DCIM" to tr("Camera", "Kamera"), "Pictures" to tr("Pictures", "Resimler"), "Movies" to tr("Videos", "Videolar"),
        "Music" to tr("Music", "Müzik"), "Documents" to tr("Documents", "Belgeler")).forEach { (d, n) -> File(root, d).takeIf { it.isDirectory }?.let { out += PickPlace(n, it, placeIcon(it)) } }
    // the folders opened most lately, like the Frequent list of the file manager
    // (one that is above already is not listed twice, and two of the same name say where they are)
    val fr = frequent(ctx).filter { it.isDirectory && out.none { o -> o.dir == it } }
    fr.forEach { d -> out += PickPlace(if (fr.count { it.name == d.name } > 1) d.name + " · " + d.parentFile?.name.orEmpty() else d.name, d, placeIcon(d), recent = true) }
    runCatching {
        File("/storage").listFiles().orEmpty().filter { it.isDirectory && it.name != "emulated" && it.name != "self" && it.canRead() }.forEach { out += PickPlace(tr("Memory card", "Hafıza kartı") + " " + it.name, it, "disk") }
    }
    return out
}

/** A name in the same order as Turkish speakers sort it (c before ç, ı before i), the case and the marks counted only to break a tie. */
private val nameOrder: Comparator<String> = run {
    val coll = java.text.Collator.getInstance(java.util.Locale("tr", "TR")).apply { strength = java.text.Collator.SECONDARY }
    Comparator { a, b -> coll.compare(a, b) }
}

/** Files and folders under [base] whose name holds [q] (letters folded, see [PulsePick.fold]), nearest folders first; stops at [limit] or when [alive] says so. */
private fun searchFiles(base: File, q: String, limit: Int = 400, alive: () -> Boolean): List<File> {
    val want = PulsePick.fold(q)
    if (want.isEmpty()) return emptyList()
    val out = ArrayList<File>()
    val todo = ArrayDeque<File>().apply { add(base) }
    var seen = 0
    while (todo.isNotEmpty() && out.size < limit && seen < 40_000 && alive()) {
        val dir = todo.removeFirst()
        val kids = dir.listFiles() ?: continue
        for (f in kids) {
            seen++
            if (f.name.startsWith(".")) continue
            if (PulsePick.fold(f.name).contains(want)) { out += f; if (out.size >= limit) break }
            // Android/data and Android/obb are other apps' own folders (closed to every app since Android 11)
            if (f.isDirectory && !(dir.name == "Android" && (f.name == "data" || f.name == "obb"))) todo.add(f)
        }
    }
    return out
}

/** "name (1).ext", "name (2).ext" ... the first one that is free in the folder. */
internal fun freeName(f: File): File {
    if (!f.exists()) return f
    val base = f.nameWithoutExtension; val ext = f.extension.let { if (it.isEmpty()) "" else ".$it" }
    var i = 1
    while (true) { val n = File(f.parentFile, "$base ($i)$ext"); if (!n.exists()) return n; i++ }
}

/** The round (or, in the Windows looks, square) button at the bottom right of a place picker: it asks for a name and makes the folder inside [dir]. */
@Composable
private fun NewFolderButton(dir: File, modifier: Modifier, onMade: (File) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var ask by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val w = LocalWindowLook.current
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (w.id == "oneui" || w.id == "coloros") 28.dp else if (T.material) 16.dp else T.radius)
    Box(
        modifier.size(56.dp).clip(shape).background(T.panel).border(1.dp, T.sub.copy(alpha = .35f), shape)
            .clickable(onClickLabel = tr("New folder", "Yeni klasör")) { name = ""; ask = true },
        contentAlignment = Alignment.Center,
    ) { PIcon("newfolder", T.accent, 26.dp) }
    if (ask) {
        val clean = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        WinAlert(
            onDismissRequest = { ask = false },
            title = { Text(tr("New folder", "Yeni klasör")) },
            text = { PField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth(), icon = null) },
            confirmButton = { PButton(tr("Create", "Oluştur")) {
                if (clean.isEmpty() || clean == "." || clean == "..") return@PButton
                val f = File(dir, clean)
                ask = false
                if (f.isDirectory || runCatching { f.mkdirs() }.getOrDefault(false)) onMade(f)
                else android.widget.Toast.makeText(ctx, tr("The folder could not be made here", "Klasör burada oluşturulamadı"), android.widget.Toast.LENGTH_SHORT).show()
            } },
            dismissButton = { PButton(tr("Cancel", "İptal")) { ask = false } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun PickerBody(mode: String, mimes: List<String>, suggested: String, onCancel: () -> Unit, direct: ((Intent) -> Unit)? = null, onPicked: (List<File>) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sp = remember { ctx.getSharedPreferences("pulse_pick", Context.MODE_PRIVATE) }
    val storage = remember { Environment.getExternalStorageDirectory() }
    var top by remember { mutableStateOf(storage) }
    var cur by remember { mutableStateOf(top) }
    var name by remember { mutableStateOf(suggested) }
    var drawer by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf(0) }
    // a filter by one extension ("zip", "001", "pdf"): the kinds the open folder really holds, picked from the filter menu
    var extOnly by remember { mutableStateOf<String?>(null) }
    var filterMenu by remember { mutableStateOf(false) }
    var clash by remember { mutableStateOf<File?>(null) }
    // picking a file opens on Recent: the newest files of the phone, in one list; a place in the side panel browses the folders
    val canRecent = mode == "open" || mode == "multi"
    // a song is wanted: the picker opens the folder that holds the most songs, not the list of recent files
    val wantsAudio = mimes.any { it.startsWith("audio/") }
    var recents by remember { mutableStateOf(canRecent && !wantsAudio) }
    // the other apps that have files of this kind
    val apps = rememberPickApps(mimes, canRecent)
    val openApp = rememberPickAppOpen(mimes, mode == "multi", direct, onPicked)
    val viewKey = if (recents) "recent" else cur.path
    var sortBy by remember(viewKey) { mutableIntStateOf(sp.getInt("sort:$viewKey", sp.getInt("sort", 1))) } // 0 name, 1 date, 2 size, 3 type
    var desc by remember(viewKey) { mutableStateOf(sp.getBoolean("desc:$viewKey", sp.getBoolean("desc", true))) }
    var grid by remember(viewKey) { mutableStateOf(sp.getBoolean("viewGrid:$viewKey", sp.getBoolean("viewGrid", false))) }
    var sortMenu by remember { mutableStateOf(false) }
    val ticked = remember { mutableStateListOf<File>() }
    // a file the asking app takes: folders always open; in folder mode no file is taken, it is only shown (dimmed) for its place
    val takes: (File) -> Boolean = { f -> f.isDirectory || (mode != "folder" && PulsePick.fits(f.name, mimes)) }
    // until the music folder is known the list waits (it would otherwise show the storage root first)
    var resolved by remember { mutableStateOf(!wantsAudio) }
    LaunchedEffect(wantsAudio) {
        if (wantsAudio) { withContext(kotlinx.coroutines.Dispatchers.IO) { musicFolder(ctx) }?.let { cur = it }; resolved = true }
    }
    // the folder is read off the main thread: a folder with thousands of pictures must not freeze the window.
    // Every file is listed: the ones the asking app does not take stay in their place, dimmed, so the folder looks as it is
    // read again when the picker comes back to the front, when a new file lands on the phone, and when the list is pulled down
    var tick by remember { mutableIntStateOf(0) }
    var pulling by remember { mutableStateOf(false) }
    val lifeP = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifeP) {
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        val again = Runnable { tick++ }
        val seen = object : android.database.ContentObserver(main) { override fun onChange(self: Boolean) { main.removeCallbacks(again); main.postDelayed(again, 400) } }
        runCatching { ctx.contentResolver.registerContentObserver(MediaStore.Files.getContentUri("external"), true, seen) }
        var first = true
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { if (first) first = false else tick++ } }
        lifeP.addObserver(o)
        onDispose { lifeP.removeObserver(o); main.removeCallbacks(again); runCatching { ctx.contentResolver.unregisterContentObserver(seen) } }
    }
    val shownFor = remember { arrayOf("") }
    val raw by produceState<List<File>?>(null, cur, mode, recents, resolved, tick) {
        val now = viewKey + resolved
        // the same place read again keeps its list on the screen
        if (shownFor[0] != now) value = if (recents) recentCache?.takeIf { it.first == mimes }?.second else null
        shownFor[0] = now
        if (!resolved) return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (recents) return@withContext recentFiles(ctx, mimes).also { recentCache = mimes to it }
            // the storage mount can fail for a moment (a new process, or "Transport endpoint is not connected"): asked again, then through root,
            // so Save as and the folder pick no longer open on an empty storage (Recent comes from the media list and never had this)
            val l: List<File> = (cur.listFiles() ?: run { kotlinx.coroutines.delay(350); cur.listFiles() }
                ?: run { kotlinx.coroutines.delay(700); cur.listFiles() })?.toList()
                ?: if (com.umutk.pulse.Shell.root != false) com.umutk.pulse.features.exRootList(cur) else emptyList()
            l.filter { f -> !f.name.startsWith(".") }
        }
        pulling = false
    }
    val q = search?.trim().orEmpty()
    // search: the whole tree under the open folder (from Recent: the whole storage), letters folded so "sarki" finds "Şarkı" and "ISTANBUL" finds "istanbul"
    val found by produceState<List<File>?>(null, q, cur, recents) {
        value = null
        if (q.isEmpty()) return@produceState
        kotlinx.coroutines.delay(250)
        val job = coroutineContext[kotlinx.coroutines.Job]
        val base = if (recents) storage else cur
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { searchFiles(base, q) { job?.isActive != false } }
    }
    val searching = q.isNotEmpty()
    // songs: which have lyrics already (in the file, a .lrc/.txt beside it, or saved). Read after the list is shown, a few at a time;
    // when all are known the songs with lyrics go to the bottom, dimmed, under a line
    val lyr = remember(raw) { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    var lyrDone by remember(raw) { mutableStateOf(false) }
    LaunchedEffect(raw) {
        val songs = if (wantsAudio) raw.orEmpty().filter { it.isFile && kindOf(it) == 3 } else emptyList()
        if (songs.isEmpty()) { lyrDone = true; return@LaunchedEffect }
        songs.chunked(60).forEach { chunk ->
            val part = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                chunk.associate { f -> f.path to com.umutk.pulse.extras.lyrics.LyricsStatus.has(ctx, f.path, "", f.nameWithoutExtension) }
            }
            lyr.putAll(part)
        }
        lyrDone = true
    }
    // sorted off the main thread, each file asked once for its date and size (every redraw asked the storage thousands of times over)
    val source = if (searching) found else raw
    val listRaw by produceState<List<File>?>(null, source, searching, kind, extOnly, sortBy, desc) {
        value = source?.let { l -> withContext(kotlinx.coroutines.Dispatchers.IO) {
        val (folders, plain) = l.partition { it.isDirectory }
        val num: Map<File, Long> = if (searching || sortBy == 0 || sortBy == 3) emptyMap() else plain.associateWith { if (sortBy == 2) it.length() else it.lastModified() }
        val dirs = folders.let { d -> if (searching) d else d.sortedWith(Comparator<File> { a, b -> nameOrder.compare(a.name, b.name) }) }
        val cmp: Comparator<File> = when (sortBy) {
            0 -> Comparator<File> { a, b -> nameOrder.compare(a.name, b.name) }
            3 -> compareBy<File> { it.extension.lowercase() }.then(Comparator<File> { a, b -> nameOrder.compare(a.name, b.name) })
            else -> compareBy { num[it] ?: 0L }
        }
        val files = plain.filter { (kind == 0 || kindOf(it) == kind) && (extOnly == null || it.extension.equals(extOnly, true)) }.let { f -> if (searching) f else f.sortedWith(cmp).let { s -> if (desc) s.reversed() else s } }
        dirs + files
        } }
    }
    val listNow = listRaw
    val list = if (listNow == null || !lyrDone || !wantsAudio || searching) listNow
        else listNow.filter { it.isDirectory } + listNow.filter { it.isFile && lyr[it.path] != true } + listNow.filter { it.isFile && lyr[it.path] == true }
    val featured = if (recents && !searching) list.orEmpty().filter { it.isFile }.take(6) else emptyList()
    val featuredPaths = remember(featured) { featured.mapTo(HashSet()) { it.path } }
    val listBelowFeatured = list?.filterNot { it.path in featuredPaths }
    val firstWithLyrics = if (list == null || !lyrDone || !wantsAudio || searching) -1 else list.indexOfFirst { it.isFile && lyr[it.path] == true }
    // a tap on the small picture opens the file to look at (its name picks it), holding it shows it large while the finger is down
    var look by remember { mutableStateOf<File?>(null) }
    val view: (File) -> Unit = { f -> if (f.extension.lowercase() !in EXT_VID || !runCatching { com.umutk.pulse.features.exOpenInPulseVideo(ctx, f) }.getOrDefault(false)) look = f }
    val up: () -> Unit = { if (look != null) look = null else if (drawer) drawer = false else if (clash != null) clash = null else if (search != null) { search = null } else if (ticked.isNotEmpty()) ticked.clear() else if (recents) onCancel() else if (cur != top) cur = cur.parentFile ?: top else onCancel() }
    BackHandler { up() }
    fun go(dir: File) {
        // a folder found by search may sit on another place than the one open: the place it is under becomes the top
        if (!dir.path.startsWith(top.path)) top = if (dir.path.startsWith(storage.path)) storage else File("/storage/" + dir.path.removePrefix("/storage/").substringBefore('/'))
        cur = dir; recents = false; search = null; ticked.clear(); noteFrequent(ctx, dir)
    }
    fun open(f: File) {
        when {
            f.isDirectory -> go(f)
            !takes(f) -> android.widget.Toast.makeText(ctx, tr("This app does not take this kind of file", "Bu uygulama bu dosya türünü almıyor"), android.widget.Toast.LENGTH_SHORT).show()
            mode == "multi" -> if (f in ticked) ticked.remove(f) else ticked.add(f)
            mode == "save" -> name = f.name
            else -> onPicked(listOf(f))
        }
    }
    fun tap(f: File, on: Boolean) { if (ticked.isNotEmpty() && f.isFile && mode != "save") { if (!takes(f)) return; if (on) ticked.remove(f) else ticked.add(f) } else open(f) }
    fun hold(f: File, on: Boolean) { if (f.isFile && takes(f) && (mode == "multi" || mode == "open")) { if (mode == "open") onPicked(listOf(f)) else if (on) ticked.remove(f) else ticked.add(f) } }
    fun save(f: File) { runCatching { f.parentFile?.mkdirs(); if (!f.exists()) f.createNewFile() }; onPicked(listOf(f)) }
    val topName = when { top == storage -> tr("Internal storage", "Dahili depolama"); top.path.startsWith("/storage/") -> tr("Memory card", "Hafıza kartı"); else -> top.name }
    val sel = ticked.isNotEmpty()
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(search != null) { if (search != null) runCatching { searchFocus.requestFocus() } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // the bar on top (there is none at the bottom): places, the folder, search, sort, view; with files ticked it shows their number and the tick that takes them
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sel) {
                    Box(Modifier.size(44.dp).clickable { ticked.clear() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                    Text("${ticked.size}", color = T.text, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                    Box(Modifier.size(44.dp).clickable { ticked.clear(); ticked.addAll((list ?: emptyList()).filter { it.isFile && takes(it) }) }, contentAlignment = Alignment.Center) { PIcon("selectAll", T.text, 22.dp) }
                    Box(Modifier.size(48.dp).clickable { onPicked(ticked.toList()) }, contentAlignment = Alignment.Center) { PIcon("check", T.accent, 26.dp) }
                } else {
                    Box(Modifier.size(44.dp).clickable { drawer = !drawer }, contentAlignment = Alignment.Center) { PIcon("menu", T.text, 24.dp) }
                    if (search == null && !recents && cur != top) Box(Modifier.size(40.dp).clickable { cur = cur.parentFile ?: top }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 20.dp, Modifier.rotate(180f)) }
                    if (search != null) {
                        androidx.compose.foundation.text.BasicTextField(
                            search.orEmpty(), { search = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(T.accent),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp).focusRequester(searchFocus),
                            decorationBox = { inner ->
                                Box {
                                    if (search.isNullOrEmpty()) Text(if (recents) tr("Search the phone", "Telefonda ara") else tr("Search in", "Şurada ara:") + " " + (if (cur == top) topName else cur.name),
                                        color = T.sub, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    inner()
                                }
                            },
                        )
                    } else Text(if (recents) tr("Recent", "Son eklenenler") else if (cur == top) topName else cur.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                    Box(Modifier.size(40.dp).clickable { search = if (search == null) "" else null }, contentAlignment = Alignment.Center) { PIcon(if (search == null) "search" else "close", T.text, 22.dp) }
                    // the filter, as in a file manager: by kind, or by one of the extensions in this list; lit (with a dot) while one is on
                    if (mode != "folder") Box {
                        Box(Modifier.size(40.dp).clickable { filterMenu = true }, contentAlignment = Alignment.Center) {
                            PIcon("filter", if (kind != 0 || extOnly != null) T.accent else T.text, 22.dp)
                            if (kind != 0 || extOnly != null) Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(T.accent))
                        }
                        ThemedMenu(filterMenu, { filterMenu = false }) {
                            PICK_KINDS.forEachIndexed { i, (n, ic) ->
                                ThemedMenuItem(n, { kind = i; extOnly = null; filterMenu = false }, iconKey = ic, checked = kind == i && extOnly == null)
                            }
                            // the extensions of the files listed now, the most common first
                            val exts = (if (searching) found else raw).orEmpty().asSequence().filter { it.isFile }.map { it.extension.lowercase() }.filter { it.isNotEmpty() }
                                .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(10)
                            if (exts.size > 1) {
                                Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).height(1.dp).background(LocalMenuStyle.current.sub.copy(alpha = .3f)))
                                exts.forEach { (e, n) -> ThemedMenuItem(".$e  ($n)", { extOnly = if (extOnly == e) null else e; kind = 0; filterMenu = false }, iconKey = "document", checked = extOnly == e) }
                            }
                        }
                    }
                    if (search == null) Box {
                        Box(Modifier.size(40.dp).clickable { sortMenu = true }, contentAlignment = Alignment.Center) { PIcon("sort", T.text, 22.dp) }
                        // the same themed menu as the file manager's, each order with its icon; the chosen one is ticked (a second tap turns the direction)
                        ThemedMenu(sortMenu, { sortMenu = false }) {
                            listOf(tr("Name", "Ad") to "document", tr("Date", "Tarih") to "calendar", tr("Size", "Boyut") to "storage", tr("Type", "Tür") to "apps").forEachIndexed { i, (n, ic) ->
                                ThemedMenuItem(n + if (sortBy == i) (if (desc) "  ↓" else "  ↑") else "", { if (sortBy == i) desc = !desc else sortBy = i; sp.edit().putInt("sort:$viewKey", sortBy).putBoolean("desc:$viewKey", desc).apply(); sortMenu = false },
                                    iconKey = ic, checked = sortBy == i)
                            }
                        }
                    }
                    Box(Modifier.size(40.dp).clickable { grid = !grid; sp.edit().putBoolean("viewGrid:$viewKey", grid).apply() }, contentAlignment = Alignment.Center) { PIcon(if (grid) "listView" else "gridView", T.text, 22.dp) }
                    if (search == null) Box(Modifier.size(40.dp).clickable { onCancel() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                    if (mode == "folder" && search == null && !recents) Box(Modifier.size(48.dp).clickable { onPicked(listOf(cur)) }, contentAlignment = Alignment.Center) { PIcon("check", T.accent, 26.dp) }
                }
            }
            // where the open folder is: each step back to the place is one tap
            if (!recents && search == null) {
                val crumbs = remember(cur, top) { generateSequence(cur) { if (it == top) null else it.parentFile }.toList().reversed().takeIf { it.firstOrNull() == top } ?: listOf(cur) }
                val crumbScroll = rememberScrollState()
                LaunchedEffect(crumbs) { crumbScroll.scrollTo(crumbScroll.maxValue) }
                Row(Modifier.fillMaxWidth().horizontalScroll(crumbScroll).padding(horizontal = 10.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    crumbs.forEachIndexed { i, d ->
                        if (i > 0) PIcon("chevron", T.sub, 14.dp)
                        val last = i == crumbs.lastIndex
                        Text(if (d == top) topName else d.name, color = if (last) T.accent else T.sub, fontSize = 13.sp, fontWeight = if (last) FontWeight.Medium else FontWeight.Normal, maxLines = 1,
                            modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).clickable(enabled = !last) { cur = d; ticked.clear() }.padding(horizontal = 6.dp, vertical = 6.dp))
                    }
                }
            }
            if (mode == "save") Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PNameField(name, { name = it; clash = null }, "", Modifier.weight(1f))
                Box(Modifier.size(48.dp).clickable(enabled = name.isNotBlank()) {
                    val f = File(cur, name.trim())
                    // a file of that name is there already: replace it or keep both, never written over unasked
                    if (f.isFile) clash = f else save(f)
                }, contentAlignment = Alignment.Center) { PIcon("check", if (name.isNotBlank()) T.accent else T.sub, 26.dp) }
            }
            clash?.let { f ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Already here", "Bu adla bir dosya var"), color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(tr("Replace", "Değiştir"), color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).clickable { clash = null; save(f) }.padding(horizontal = 10.dp, vertical = 8.dp))
                    Text(tr("Keep both", "İkisini de tut"), color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).clickable { clash = null; save(freeName(f)) }.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(pulling, { pulling = true; tick++ }, Modifier.weight(1f).fillMaxWidth()) { Column(Modifier.fillMaxSize()) {
            if (featured.isNotEmpty()) {
                Text(tr("Latest files", "En yeni dosyalar"), color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 14.dp, top = 7.dp, bottom = 2.dp))
                // the row starts at the newest file: a file added while it was open would leave it scrolled one along, the first card cut at the edge
                val featState = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(featured.firstOrNull()?.path) { featState.scrollToItem(0) }
                androidx.compose.foundation.lazy.LazyRow(
                    Modifier.fillMaxWidth().height(126.dp),
                    state = featState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(featured, key = { "featured:${it.path}" }) { f ->
                        // a picked card shows it here too: the files of this row are not repeated in the list under it
                        val on = f in ticked
                        val round = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                        Column(
                            Modifier.width(104.dp).alpha(if (takes(f)) 1f else .38f).clip(round)
                                .background(T.panel).background(if (on) T.accent.copy(alpha = .28f) else androidx.compose.ui.graphics.Color.Transparent)
                                .then(if (on) Modifier.border(2.dp, T.accent, round) else Modifier)
                                .combinedClickable(onClick = { tap(f, on) }, onLongClick = { hold(f, on) }).padding(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.size(82.dp), contentAlignment = Alignment.Center) {
                                PickThumb(f, storage, { tap(it, on) }, box = 82.dp, px = 256)
                                if (on) Box(Modifier.align(Alignment.TopEnd).size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(T.accent), contentAlignment = Alignment.Center) { PIcon("check", androidx.compose.ui.graphics.Color.White, 14.dp) }
                            }
                            Text(f.name, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            if (searching && found == null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PLoader(Modifier.size(28.dp)) }
            else if (search != null && !searching) Box(Modifier.weight(1f).fillMaxWidth())
            else if (listBelowFeatured == null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PLoader(Modifier.size(28.dp)) }
            else if (listBelowFeatured.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PIcon(if (searching) "search" else "folder", T.sub, 48.dp) }
            else if (grid) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(112.dp), Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(listBelowFeatured, key = { it.path }) { f ->
                    val on = f in ticked
                    val ok = takes(f)
                    Column(
                        Modifier.alpha(if (ok) 1f else .38f).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(if (on) T.accent.copy(alpha = .22f) else androidx.compose.ui.graphics.Color.Transparent)
                            .combinedClickable(onClick = { tap(f, on) }, onLongClick = { hold(f, on) })
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            PickThumb(f, storage, { tap(it, on) }, box = 112.dp, px = 256, modifier = Modifier.fillMaxSize())
                            if (on) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(T.accent), contentAlignment = Alignment.Center) { PIcon("check", androidx.compose.ui.graphics.Color.White, 14.dp) }
                        }
                        Text(f.name, color = T.text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        if (f.isFile) Text(sizeText(f.length()), color = T.sub, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
            else LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(listBelowFeatured, key = { _, f -> f.path }) { idx, f ->
                    val on = f in ticked
                    val hasLyrics = lyr[f.path] == true
                    val ok = takes(f)
                    Column {
                    if (idx == firstWithLyrics && idx > 0) Text(tr("With lyrics", "Sözü olanlar"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp))
                    Row(
                        Modifier.fillMaxWidth().alpha(if (!ok) .38f else if (hasLyrics) .42f else 1f).background(if (on) T.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent)
                            .combinedClickable(onClick = { tap(f, on) }, onLongClick = { hold(f, on) })
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PickThumb(f, storage, view, px = 128)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // a search result says where it is; a file in the folder says its size and date
                            val where = f.parent.orEmpty().removePrefix(storage.path).ifEmpty { "/" }
                            if (searching) Text(where, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            else if (f.isFile) Text(sizeText(f.length()) + " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(f.lastModified())), color = T.sub, fontSize = 12.sp, maxLines = 1)
                        }
                        if (mode == "multi" && f.isFile && ok) PCheck(on, { if (on) ticked.remove(f) else ticked.add(f) })
                    }
                    }
                }
            }
            } }
        }
        // a place is being chosen: a new folder can be made here, and opens at once
        if (mode != "open" && mode != "multi" && !recents && search == null) NewFolderButton(cur, Modifier.align(Alignment.BottomEnd).padding(18.dp)) { go(it); tick++ }
        look?.let { f -> PickView(f, takes(f), onClose = { look = null }) { look = null; if (mode == "multi") { if (f !in ticked) ticked.add(f) } else open(f) } }
        // the side panel of the three-line button: where to go
        if (drawer) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .45f)).clickable { drawer = false })
            Column(Modifier.fillMaxHeight().width(260.dp).background(T.bg).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 8.dp)) {
                if (canRecent) Row(Modifier.fillMaxWidth().clickable { recents = true; search = null; drawer = false }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("history", T.accent, 22.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(tr("Recent", "Son eklenenler"), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(tr("Places", "Konumlar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                var forgot by remember { mutableStateOf(0) }
                val all by produceState(placeCache, forgot, cur) { value = withContext(kotlinx.coroutines.Dispatchers.IO) { places(ctx) }.also { placeCache = it } }
                all.forEachIndexed { pi, p ->
                    if (p.recent && !all[pi - 1].recent) Text(tr("Recent folders", "Son klasörler"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                    Row(Modifier.fillMaxWidth().clickable { top = if (p.icon == "disk") p.dir else storage; cur = p.dir; recents = false; search = null; drawer = false; noteFrequent(ctx, p.dir) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(p.icon, T.accent, 22.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(p.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (p.recent) Box(Modifier.size(28.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { forgetFrequent(ctx, p.dir); forgot++ }, contentAlignment = Alignment.Center) {
                            androidx.compose.runtime.CompositionLocalProvider(LocalIconStyleOverride provides "line") { PIcon("close", T.sub, 14.dp) }
                        }
                    }
                }
                PickAppRows(apps) { a -> drawer = false; openApp(a) }
            }
        }
    }
}
