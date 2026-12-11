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
import androidx.compose.ui.draw.rotate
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

    /** True when [name] fits the wanted types ("image/*", "audio/mpeg", "*/*"); an unknown type is let through so a file is never hidden by mistake. */
    fun fits(name: String, mimes: List<String>): Boolean {
        if (mimes.isEmpty() || mimes.any { it == "*/*" || it.isBlank() }) return true
        val m = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase()) ?: return true
        return mimes.any { w -> w == m || (w.endsWith("/*") && m.startsWith(w.removeSuffix("*"))) }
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
                    PickerBody(mode, mimes, suggested, onCancel = { setResult(RESULT_CANCELED, Intent().putExtra(PulsePick.FLAG, true)); finish() }) { files ->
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
        if (value == null && f.isFile) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PickThumbs.make(ctx, f, px) }?.also { PickThumbs.cache.put(key, it) }
    }
    Box(modifier.size(box).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).background(T.panel), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) androidx.compose.foundation.Image(b, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        else PIcon(if (f.isDirectory) "folder" else "details", if (f.isDirectory) T.accent else T.sub, if (box > 60.dp) 40.dp else 26.dp)
    }
}

private val EXT_IMG = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
private val EXT_VID = setOf("mp4", "mkv", "webm", "3gp", "mov", "avi", "m4v", "ts")
private val EXT_AUD = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "wma", "amr")
private val EXT_DOC = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf", "odt", "json", "xml", "html", "srt", "ass", "vtt")
private val EXT_ARC = setOf("zip", "rar", "7z", "tar", "gz", "apk", "xapk", "apks")

/** The type filter of the picker: 0 all, 1 pictures, 2 videos, 3 audio, 4 documents, 5 archives and apps. */
private fun kindOf(f: File): Int = when (f.extension.lowercase()) { in EXT_IMG -> 1; in EXT_VID -> 2; in EXT_AUD -> 3; in EXT_DOC -> 4; in EXT_ARC -> 5; else -> 0 }
private fun sizeText(b: Long) = when { b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0); b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0); b >= 1024 -> "%d KB".format(b / 1024); else -> "$b B" }

/** The newest files of the phone (the media index, by the day each was added), kept to the first few hundred that fit the wanted types. */
private fun recentFiles(ctx: Context, mimes: List<String>): List<File> {
    val out = ArrayList<File>()
    runCatching {
        ctx.contentResolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.Files.FileColumns.DATA), null, null,
            "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext() && out.size < 400) {
                val f = File(c.getString(0) ?: continue)
                if (f.isFile && !f.name.startsWith(".") && PulsePick.fits(f.name, mimes)) out += f
            }
        }
    }
    return out
}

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

/** The places of the side panel: the phone's storage, its usual folders and any memory card. */
private class PickPlace(val name: String, val dir: File, val icon: String)

private fun places(ctx: Context): List<PickPlace> {
    val root = Environment.getExternalStorageDirectory()
    val out = ArrayList<PickPlace>()
    out += PickPlace(tr("Internal storage", "Dahili depolama"), root, "disk")
    listOf("Download" to tr("Downloads", "İndirilenler"), "DCIM" to tr("Camera", "Kamera"), "Pictures" to tr("Pictures", "Resimler"), "Movies" to tr("Videos", "Videolar"),
        "Music" to tr("Music", "Müzik"), "Documents" to tr("Documents", "Belgeler"), "Pictures/Screenshots" to tr("Screenshots", "Ekran görüntüleri")).forEach { (d, n) -> File(root, d).takeIf { it.isDirectory }?.let { out += PickPlace(n, it, "folder") } }
    // the folders opened most lately, like the Frequent list of the file manager
    frequent(ctx).forEach { d -> if (d.isDirectory) out += PickPlace(d.name, d, "history") }
    runCatching {
        File("/storage").listFiles().orEmpty().filter { it.isDirectory && it.name != "emulated" && it.name != "self" && it.canRead() }.forEach { out += PickPlace(tr("Memory card", "Hafıza kartı") + " " + it.name, it, "disk") }
    }
    return out
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PickerBody(mode: String, mimes: List<String>, suggested: String, onCancel: () -> Unit, onPicked: (List<File>) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sp = remember { ctx.getSharedPreferences("pulse_pick", Context.MODE_PRIVATE) }
    var top by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }
    var cur by remember { mutableStateOf(top) }
    var name by remember { mutableStateOf(suggested) }
    var drawer by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf(0) }
    // picking a file opens on Recent: the newest files of the phone, in one list; a place in the side panel browses the folders
    val canRecent = mode == "open" || mode == "multi"
    // a song is wanted: the picker opens the folder that holds the most songs, not the list of recent files
    val wantsAudio = mimes.any { it.startsWith("audio/") }
    var recents by remember { mutableStateOf(canRecent && !wantsAudio) }
    val viewKey = if (recents) "recent" else cur.path
    var sortBy by remember(viewKey) { mutableIntStateOf(sp.getInt("sort:$viewKey", sp.getInt("sort", 1))) } // 0 name, 1 date, 2 size, 3 type
    var desc by remember(viewKey) { mutableStateOf(sp.getBoolean("desc:$viewKey", sp.getBoolean("desc", true))) }
    var grid by remember(viewKey) { mutableStateOf(sp.getBoolean("viewGrid:$viewKey", sp.getBoolean("viewGrid", false))) }
    var sortMenu by remember { mutableStateOf(false) }
    val ticked = remember { mutableStateListOf<File>() }
    // until the music folder is known the list waits (it would otherwise show the storage root first)
    var resolved by remember { mutableStateOf(!wantsAudio) }
    LaunchedEffect(wantsAudio) {
        if (wantsAudio) { withContext(kotlinx.coroutines.Dispatchers.IO) { musicFolder(ctx) }?.let { cur = it }; resolved = true }
    }
    // the folder is read off the main thread: a folder with thousands of pictures must not freeze the window
    val raw by produceState<List<File>?>(null, cur, mode, recents, resolved) {
        value = null
        if (!resolved) return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (recents) return@withContext recentFiles(ctx, mimes)
            val all = cur.listFiles().orEmpty().filter { !it.name.startsWith(".") }
            all.filter { it.isDirectory } + (if (mode == "folder") emptyList() else all.filter { it.isFile && PulsePick.fits(it.name, mimes) })
        }
    }
    val q = search?.trim().orEmpty()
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
    val listRaw = raw?.let { l ->
        val dirs = l.filter { it.isDirectory && (q.isEmpty() || it.name.contains(q, true)) }.sortedBy { it.name.lowercase() }
        val cmp: Comparator<File> = when (sortBy) {
            0 -> compareBy { it.name.lowercase() }
            2 -> compareBy { it.length() }
            3 -> compareBy<File> { it.extension.lowercase() }.thenBy { it.name.lowercase() }
            else -> compareBy { it.lastModified() }
        }
        val files = l.filter { it.isFile && (kind == 0 || kindOf(it) == kind) && (q.isEmpty() || it.name.contains(q, true)) }
            .sortedWith(cmp).let { s -> if (desc) s.reversed() else s }
        dirs + files
    }
    val list = if (listRaw == null || !lyrDone || !wantsAudio) listRaw
        else listRaw.filter { it.isDirectory } + listRaw.filter { it.isFile && lyr[it.path] != true } + listRaw.filter { it.isFile && lyr[it.path] == true }
    val featured = if (recents) list.orEmpty().filter { it.isFile }.take(6) else emptyList()
    val featuredPaths = remember(featured) { featured.mapTo(HashSet()) { it.path } }
    val listBelowFeatured = list?.filterNot { it.path in featuredPaths }
    val firstWithLyrics = if (list == null || !lyrDone || !wantsAudio) -1 else list.indexOfFirst { it.isFile && lyr[it.path] == true }
    val up: () -> Unit = { if (drawer) drawer = false else if (search != null) { search = null } else if (ticked.isNotEmpty()) ticked.clear() else if (recents) onCancel() else if (cur != top) cur = cur.parentFile ?: top else onCancel() }
    BackHandler { up() }
    fun open(f: File) {
        when {
            f.isDirectory -> { cur = f; ticked.clear(); noteFrequent(ctx, f) }
            mode == "multi" -> if (f in ticked) ticked.remove(f) else ticked.add(f)
            mode == "save" -> name = f.name
            else -> onPicked(listOf(f))
        }
    }
    val sel = ticked.isNotEmpty()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // the bar on top (there is none at the bottom): places, the folder, search, sort, view; with files ticked it shows their number and the tick that takes them
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (sel) {
                    Box(Modifier.size(44.dp).clickable { ticked.clear() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                    Text("${ticked.size}", color = T.text, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                    Box(Modifier.size(44.dp).clickable { ticked.clear(); ticked.addAll((list ?: emptyList()).filter { it.isFile }) }, contentAlignment = Alignment.Center) { PIcon("selectAll", T.text, 22.dp) }
                    Box(Modifier.size(48.dp).clickable { onPicked(ticked.toList()) }, contentAlignment = Alignment.Center) { PIcon("check", T.accent, 26.dp) }
                } else {
                    Box(Modifier.size(44.dp).clickable { drawer = !drawer }, contentAlignment = Alignment.Center) { PIcon("menu", T.text, 24.dp) }
                    if (!recents && cur != top) Box(Modifier.size(40.dp).clickable { cur = cur.parentFile ?: top }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 20.dp, Modifier.rotate(180f)) }
                    if (search != null) {
                        androidx.compose.foundation.text.BasicTextField(
                            search.orEmpty(), { search = it }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 16.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(T.accent), modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    } else Text(if (recents) tr("Recent", "Son eklenenler") else cur.path.removePrefix(top.path).ifEmpty { "/" }, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                    Box(Modifier.size(40.dp).clickable { search = if (search == null) "" else null }, contentAlignment = Alignment.Center) { PIcon("search", T.text, 22.dp) }
                    Box {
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
                    Box(Modifier.size(40.dp).clickable { onCancel() }, contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
                    if (mode == "folder") Box(Modifier.size(48.dp).clickable { onPicked(listOf(cur)) }, contentAlignment = Alignment.Center) { PIcon("check", T.accent, 26.dp) }
                }
            }
            if (mode == "save") Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PNameField(name, { name = it }, "", Modifier.weight(1f))
                Box(Modifier.size(48.dp).clickable(enabled = name.isNotBlank()) {
                    val f = File(cur, name.trim())
                    runCatching { if (!f.exists()) f.createNewFile() }
                    onPicked(listOf(f))
                }, contentAlignment = Alignment.Center) { PIcon("check", if (name.isNotBlank()) T.accent else T.sub, 26.dp) }
            }
            // what to show: the kinds of files in this folder
            if (mode != "folder") Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tr("All", "Hepsi") to "apps", tr("Pictures", "Resimler") to "image", tr("Videos", "Videolar") to "video", tr("Audio", "Ses") to "music", tr("Documents", "Belgeler") to "document", tr("Archives", "Arşivler") to "zip")
                    .forEachIndexed { i, (n, ic) ->
                        // a chip with its icon (the kind of file at a glance)
                        val on = kind == i
                        Row(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(if (T.bevel) 0.dp else 18.dp)).background(if (on) T.accent.copy(alpha = .2f) else T.text.copy(alpha = .07f)).clickable { kind = i }.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(ic, if (on) T.accent else T.sub, 16.dp)
                            Text(n, color = if (on) T.accent else T.text, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
            }
            if (featured.isNotEmpty()) {
                Text(tr("Latest files", "En yeni dosyalar"), color = T.sub, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 14.dp, top = 7.dp, bottom = 2.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    Modifier.fillMaxWidth().height(126.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(featured, key = { "featured:${it.path}" }) { f ->
                        Column(
                            Modifier.width(104.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                                .background(T.panel).clickable { open(f) }.padding(5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            RowIcon(f, box = 82.dp, px = 256)
                            Text(f.name, color = T.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            if (listBelowFeatured == null) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PLoader(Modifier.size(28.dp)) }
            else if (listBelowFeatured.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { PIcon("folder", T.sub, 48.dp) }
            else if (grid) androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(112.dp), Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(listBelowFeatured, key = { it.path }) { f ->
                    val on = f in ticked
                    Column(
                        Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(if (on) T.accent.copy(alpha = .22f) else androidx.compose.ui.graphics.Color.Transparent)
                            .combinedClickable(onClick = { if (sel && f.isFile && mode != "save") { if (on) ticked.remove(f) else ticked.add(f) } else open(f) },
                                onLongClick = { if (f.isFile && (mode == "multi" || mode == "open")) { if (mode == "open") onPicked(listOf(f)) else if (on) ticked.remove(f) else ticked.add(f) } })
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            RowIcon(f, box = 112.dp, px = 256, modifier = Modifier.fillMaxSize())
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
                    Column {
                    if (idx == firstWithLyrics && idx > 0) Text(tr("With lyrics", "Sözü olanlar"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp))
                    Row(
                        Modifier.fillMaxWidth().alpha(if (hasLyrics) .42f else 1f).background(if (on) T.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent)
                            .combinedClickable(onClick = { if (sel && f.isFile && mode != "save") { if (on) ticked.remove(f) else ticked.add(f) } else open(f) },
                                onLongClick = { if (f.isFile && (mode == "multi" || mode == "open")) { if (mode == "open") onPicked(listOf(f)) else if (on) ticked.remove(f) else ticked.add(f) } })
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RowIcon(f, px = 128)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (f.isFile) Text(sizeText(f.length()) + " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(f.lastModified())), color = T.sub, fontSize = 12.sp, maxLines = 1)
                        }
                        if (mode == "multi" && f.isFile) PCheck(on, { if (on) ticked.remove(f) else ticked.add(f) })
                    }
                    }
                }
            }
        }
        // the side panel of the three-line button: where to go
        if (drawer) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .45f)).clickable { drawer = false })
            Column(Modifier.fillMaxHeight().width(260.dp).background(T.bg).padding(top = 8.dp)) {
                if (canRecent) Row(Modifier.fillMaxWidth().clickable { recents = true; drawer = false }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("history", T.accent, 22.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(tr("Recent", "Son eklenenler"), color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(tr("Places", "Konumlar"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                places(ctx).forEach { p ->
                    Row(Modifier.fillMaxWidth().clickable { top = if (p.icon == "disk") p.dir else Environment.getExternalStorageDirectory(); cur = p.dir; recents = false; drawer = false; noteFrequent(ctx, p.dir) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(p.icon, T.accent, 22.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(p.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

