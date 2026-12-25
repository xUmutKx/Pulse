package com.umutk.pulse.files.home

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.horizontalScroll

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.navigationBarsPadding
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.features.ExNav
import com.umutk.pulse.features.exSize
import com.umutk.pulse.features.exThumb
import com.umutk.pulse.files.recent.RecentStore
import com.umutk.pulse.frame
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Where the bottom bar of the standalone Files app and the home page send the app. */
object FilesHomeNav {
    /** The home page's scroll place, kept while another tab is open (coming back lands where it was, not at the top). */
    val homeList = androidx.compose.foundation.lazy.LazyListState()
    /** Set by the home page's three lines: the Browse tab opens its side drawer. */
    var openDrawer by mutableStateOf(false)
    /** The home page's Recent "See all": the Browse tab opens on its Recent list (it opened the plain browser before). */
    var openRecent by mutableStateOf(false)
    /** Set when a picker comes back after a while: it shows its home page (big type tiles and Recent) again. */
    var pickHome by mutableStateOf(false)
    /** A folder picked in the home page's folder list: the Browse tab opens it (the home page stays put until then). */
    var pendingDir by mutableStateOf<String?>(null)
    /** "Hidden" picked on the home page: the Browse tab opens the storage with only its hidden files and folders (not the storage analysis). */
    var onlyHiddenAt by mutableStateOf<String?>(null)
    /** A file held on the home page's Recent row: the Browse tab opens its folder with that file picked. */
    var pendingSelect by mutableStateOf<String?>(null)
    /** Set by the bottom bar's Search: the explorer opens its search field when it appears. */
    var openSearch by mutableStateOf(false)
    /** The Search tab searches the whole phone, not only the folder it is in. */
    var openSearchAll by mutableStateOf(false)
    /** The Search tab: opens the search page of its own (FilesSearchPage), not the field of the browser. */
    var openFsPage by mutableStateOf(false)
    /** Browse pressed while the Browse page is already open: the explorer goes back to the top folder. */
    var toRoot by mutableStateOf(false)
    /** A file tapped on the home page: the Browse tab opens its folder and the file in its own way (an archive shows its contents inside). */
    var pendingFile by mutableStateOf<File?>(null)
    /** A type tapped on the home page ("images", "videos", ...): the types page opens straight on that list. */
    var kind by mutableStateOf<String?>(null)
    /** The volume keys: each press counts [tabKick] up and leaves its direction (+1 / -1) in [tabDelta]; the bottom tabs follow. */
    var tabKick by mutableStateOf(0)
    var tabDelta = 1
}

/** The folders opened lately (newest first), kept next to the recent files. */
object RecentDirs {
    private const val KEY = "ex_recent_dirs"
    private fun prefs(c: Context) = com.umutk.pulse.filesPrefs(c)
    fun list(c: Context): List<String> = prefs(c).getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }
    fun add(c: Context, path: String) {
        prefs(c).edit().putString(KEY, (listOf(path) + list(c).filter { it != path }).take(12).joinToString("\n")).apply()
    }
    fun clear(c: Context) = prefs(c).edit().remove(KEY).apply()
}

/** One line of the storage legend: its colour, name, size and the list it opens (empty: none). */
private class Leg(val c: Color, val n: String, val b: Long, val key: String)

private class Part(val key: String, val en: String, val tr: String, val icon: String, val color: Color, var bytes: Long = 0, var count: Int = 0)

private val PARTS = listOf(
    Part("images", "Images", "Resimler", "image", Color(0xFFEF4444)),
    Part("videos", "Videos", "Videolar", "video", Color(0xFFA855F7)),
    Part("audio", "Audio", "Ses", "music", Color(0xFF06B6D4)),
    Part("docs", "Documents", "Belgeler", "document", Color(0xFF2563EB)),
    Part("archives", "Archives", "Arşivler", "zip", Color(0xFFEC4899)),
    // APK files (installers lying in folders) and the installed apps are two different things: this one counts the files...
    Part("apk", "APK", "APK", "download", Color(0xFFF97316)),
    // ...this one the apps that are installed (their size on the phone)
    Part("apps", "Apps", "Uygulamalar", "apps", Color(0xFF22C55E)),
    // files inside folders whose name starts with a dot: the media index leaves them out, so they are measured on their own
    Part("hidden", "Hidden", "Gizli", "folder", Color(0xFFFACC15)),
)

/** The newest picture / video / document on the phone: the big tiles of the picker's home show it. */
private fun newestOf(ctx: Context, kind: String): File? = runCatching {
    val (uri, sel) = when (kind) {
        "images" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to null
        "videos" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to null
        else -> MediaStore.Files.getContentUri("external") to "${MediaStore.Files.FileColumns.MIME_TYPE} IN ('application/pdf','text/plain','application/msword','application/vnd.openxmlformats-officedocument.wordprocessingml.document','application/vnd.openxmlformats-officedocument.spreadsheetml.sheet','application/vnd.openxmlformats-officedocument.presentationml.presentation')"
    }
    ctx.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), sel, null, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC LIMIT 6")?.use { c ->
        var f: File? = null
        while (f == null && c.moveToNext()) c.getString(0)?.let { File(it) }?.takeIf { it.isFile }?.let { f = it }
        f
    }
}.getOrNull()

/** The newest files on the phone, when the app may read them: the recent list is filled up with these. */
private fun newestFiles(ctx: Context): List<File> {
    val fromStore = runCatching {
        val out = ArrayList<File>()
        ctx.contentResolver.query(MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.Files.FileColumns.DATA),
            "${MediaStore.Files.FileColumns.DATA} NOT LIKE '%/.%'", null, "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC LIMIT 30")?.use { c ->
            while (c.moveToNext()) c.getString(0)?.let { out += File(it) }
        }
        out.filter { it.isFile && it.length() >= 0 }
    }.getOrDefault(emptyList())
    if (fromStore.isNotEmpty()) return fromStore
    // without the media index (no access): the newest files of the download and camera folders
    val root = Environment.getExternalStorageDirectory()
    return listOf(Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM, Environment.DIRECTORY_DOCUMENTS)
        .flatMap { d -> File(root, d).listFiles()?.filter { it.isFile }?.toList().orEmpty() }
        .sortedByDescending { it.lastModified() }
}

private class Stats(val total: Long, val free: Long, val parts: List<Part>, val other: Long)

private fun partOf(media: Int, mime: String?): String? {
    val m = mime.orEmpty()
    return when {
        media == 1 || m.startsWith("image/") -> "images"
        media == 3 || m.startsWith("video/") -> "videos"
        media == 2 || m.startsWith("audio/") -> "audio"
        m in setOf("application/zip", "application/x-rar-compressed", "application/vnd.rar", "application/x-7z-compressed", "application/gzip", "application/x-tar", "application/x-bzip2", "application/x-xz") -> "archives"
        m == "application/pdf" || m.startsWith("text/") || m.startsWith("application/msword") || m.contains("officedocument") || m.contains("ms-excel") || m.contains("ms-powerpoint") || m == "application/rtf" -> "docs"
        else -> null
    }
}

/** The last numbers of the home page, kept in memory and on disk: the page opens with them at once and the fresh ones replace them a moment later. */
private object StatsCache {
    private var mem: Stats? = null
    private fun sp(c: Context) = c.getSharedPreferences("files_home_cache", Context.MODE_PRIVATE)
    fun get(c: Context): Stats? = mem ?: runCatching {
        val p = sp(c)
        if (!p.contains("total")) return@runCatching null
        val parts = PARTS.map { Part(it.key, it.en, it.tr, it.icon, it.color).also { x -> x.bytes = p.getLong("b_" + it.key, 0L); x.count = p.getInt("n_" + it.key, 0) } }
        Stats(p.getLong("total", 0L), p.getLong("free", 0L), parts, p.getLong("other", 0L))
    }.getOrNull().also { mem = it }
    fun put(c: Context, s: Stats) {
        // a failed read (no size at all) never replaces good numbers
        if (s.total <= 0L && (mem ?: get(c))?.total?.let { it > 0L } == true) return
        mem = s
        sp(c).edit().apply { putLong("total", s.total); putLong("free", s.free); putLong("other", s.other); s.parts.forEach { putLong("b_" + it.key, it.bytes); putInt("n_" + it.key, it.count) } }.apply()
    }
}

/** Some phones report a "256 GB" storage as 256 × 1024³ bytes (shown as 274.9 GB): a whole power of two in that unit is the number printed on the box. */
private fun sizeOnTheBox(b: Long): Long {
    val g = b shr 30
    return if (g >= 8 && (g shl 30) == b && g and (g - 1) == 0L) g * 1_000_000_000L else b
}

/** The installed apps: their total size and how many there are (hidden ones included, see [measureApps]). */
private fun installedApps(ctx: Context): Pair<Long, Int> = com.umutk.pulse.features.measureApps(ctx).let { l -> l.sumOf { it.bytes } to l.size }

private fun loadStats(ctx: Context): Stats {
    val top = Environment.getExternalStorageDirectory()
    // the phone's own storage numbers first (they do not go through the shared-storage mount, which can drop: "Transport endpoint is not connected"
    // gave 0 of 0 KB and that stayed on the page), then the mount, then the data partition it sits on
    var total = 0L; var free = 0L
    if (android.os.Build.VERSION.SDK_INT >= 26) runCatching {
        val ssm = ctx.getSystemService(android.app.usage.StorageStatsManager::class.java)
        total = ssm.getTotalBytes(android.os.storage.StorageManager.UUID_DEFAULT); free = ssm.getFreeBytes(android.os.storage.StorageManager.UUID_DEFAULT)
        total = sizeOnTheBox(total)
        // what can really be written now: getFreeBytes also counts other apps' caches as free
        runCatching { StatFs(Environment.getDataDirectory().path).availableBytes }.getOrNull()?.takeIf { it > 0L }?.let { free = it }
    }
    if (total <= 0L) for (path in listOf(top.path, "/storage/emulated/0", "/data/media", Environment.getDataDirectory().path, ctx.filesDir.path)) {
        val st = runCatching { StatFs(path) }.getOrNull() ?: continue
        if (st.totalBytes > 0L) { total = st.totalBytes; free = st.availableBytes; break }
    }
    val parts = PARTS.map { Part(it.key, it.en, it.tr, it.icon, it.color) }
    var mediaOk = false
    if (RecentStore.canListAll(ctx)) runCatching {
        ctx.contentResolver.query(MediaStore.Files.getContentUri("external"),
            arrayOf(MediaStore.Files.FileColumns.SIZE, MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.MIME_TYPE, MediaStore.Files.FileColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val ext = c.getString(3).orEmpty().substringAfterLast('.', "").lowercase()
                val k = (if (ext in setOf("apk", "apks", "xapk", "apkm") || c.getString(2) == "application/vnd.android.package-archive") "apk" else partOf(c.getInt(1), c.getString(2))) ?: continue
                val p = parts.first { it.key == k }
                p.bytes += c.getLong(0); p.count++
            }
            mediaOk = true
        }
    }
    // the media list could not be read this time: the last good numbers stay instead of an empty page
    if (!mediaOk) StatsCache.get(ctx)?.let { old -> parts.forEach { p -> old.parts.firstOrNull { it.key == p.key }?.let { o -> p.bytes = o.bytes; p.count = o.count } } }
    // Apps: every installed app's size (its program, and its data when the usage access is on); the APK files are not apps
    val apps = installedApps(ctx)
    parts.first { it.key == "apps" }.also { it.bytes = apps.first; it.count = apps.second }
    // the same scan the "Hidden" page lists, so its number is what opens there
    HiddenFiles.scan(ctx, top).let { l ->
        val hb = l.sumOf { it.bytes }; val hc = l.sumOf { it.count }
        val old = StatsCache.get(ctx)?.parts?.firstOrNull { it.key == "hidden" }
        // an unreadable mount reads as no hidden files: the last good count stays
        parts.first { it.key == "hidden" }.also { if (hc == 0 && old != null && old.count > 0) { it.bytes = old.bytes; it.count = old.count } else { it.bytes = hb; it.count = hc } }
    }
    val other = (total - free - parts.sumOf { it.bytes }).coerceAtLeast(0L)
    return Stats(total, free, parts, other)
}

/** True when the Files window is see-through: Windows 11 with the glass option on, or with a background picture chosen. */
@Composable
private fun filesSeeThrough(): Boolean =
    com.umutk.pulse.FilesGlass.on || (T.id == "win11" && com.umutk.pulse.features.Backdrop.mode != "off" && com.umutk.pulse.features.Backdrop.image != null)

/**
 * The first page of the Files app: free space, what takes the room, recent files and folders, and the file types. Black in the Material looks, with the look's own accent colour;
 * the Windows looks draw it with their own panels and borders.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
fun FilesHome(onTab: (String) -> Unit, onOpenDir: (String) -> Unit, onOpenFile: (File) -> Unit, onSettings: () -> Unit) {
    val ctx = LocalContext.current
    val mat = T.material
    // Windows 11 with the glass option or a background picture: the page is see-through, so the picture or the wallpaper shows behind it (AMOLED and Material stay black)
    val glass = filesSeeThrough()
    // pure black only for a dark Material / AMOLED look: a light Material You, One UI or ColorOS page keeps its own light colours (no black tint)
    val dk = mat && T.dark
    val bg = if (glass) Color.Transparent else if (dk) Color.Black else T.bg
    val fg = if (dk) Color.White else T.text
    val sub = if (dk) Color(0xFF8E8E93) else T.sub
    val tile = if (dk) Color(0xFF161616) else T.panel
    val accent = T.accent
    val mono = if (mat) FontFamily.Monospace else FontFamily.Default
    val picking = ctx is com.umutk.pulse.FilePickActivity
    // the last numbers show at once; the fresh ones come in behind them
    var stats by remember { mutableStateOf(StatsCache.get(ctx)) }
    // read again when the app comes back from the recent apps or the home screen, and on a pull down from the top
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(life) {
        var stopped = false
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_STOP) stopped = true
            if (e == androidx.lifecycle.Lifecycle.Event.ON_START && stopped) { stopped = false; tick++ }
        }
        life.lifecycle.addObserver(obs); onDispose { life.lifecycle.removeObserver(obs) }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { withContext(Dispatchers.IO) { FilesStatsWorker.schedule(ctx.applicationContext) } }
    androidx.compose.runtime.LaunchedEffect(tick) { val n = withContext(Dispatchers.IO) { loadStats(ctx) }; StatsCache.put(ctx, n); stats = StatsCache.get(ctx) ?: n; refreshing = false }
    // the free space follows deletes, copies and downloads by itself (the sizes by type are only counted again on a return or a pull)
    com.umutk.pulse.LaunchedVisible(tick) {
        // the change is what is added: the home page's own figure (the phone's statistics) counts a little differently from the file system
        var base = withContext(Dispatchers.IO) { com.umutk.pulse.features.StorageCare.space(ctx).second }
        while (true) {
            kotlinx.coroutines.delay(5000)
            val old = stats ?: continue
            val free = withContext(Dispatchers.IO) { com.umutk.pulse.features.StorageCare.space(ctx).second }
            // small steps (logs, caches) are not worth a redraw
            if (base > 0L && free > 0L && kotlin.math.abs(free - base) > 1_000_000L) {
                val now = (old.free + free - base).coerceIn(0L, old.total)
                val n = Stats(old.total, now, old.parts, (old.total - now - old.parts.sumOf { it.bytes }).coerceAtLeast(0L))
                StatsCache.put(ctx, n); stats = n; base = free
            }
        }
    }
    // the newest files on the phone first (a download shows at once), then the app's own recent list
    val recentFiles by produceState(remember { (RecentStore.list(ctx).map { File(it) }.filter { it.isFile }).take(12) }, tick) {
        value = withContext(Dispatchers.IO) { (newestFiles(ctx) + RecentStore.list(ctx).map { File(it) }.filter { it.isFile }).distinctBy { it.path }.take(12) }
    }
    var dirs by remember { mutableStateOf(RecentDirs.list(ctx).filter { File(it).isDirectory }) }
    androidx.compose.runtime.LaunchedEffect(tick) { if (tick > 0) dirs = RecentDirs.list(ctx).filter { File(it).isDirectory } }
    // the recent rows start at their first item and move only under the finger: their positions are not saved (a reopened Files starts at the beginning),
    // and a list that fills in or changes behind them puts them back at the start instead of following the item that was first (that slid the row by itself)
    val recentRow = remember { androidx.compose.foundation.lazy.LazyListState() }
    val dirsRow = remember { androidx.compose.foundation.lazy.LazyListState() }
    var rowsTouched by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(recentRow, dirsRow) {
        kotlinx.coroutines.flow.merge(recentRow.interactionSource.interactions, dirsRow.interactionSource.interactions)
            .collect { if (it is androidx.compose.foundation.interaction.DragInteraction.Start) rowsTouched = true }
    }
    var rowsTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(recentFiles, dirs, tick) {
        // back from the home screen or a pull down: the rows start over
        if (tick != rowsTick) { rowsTick = tick; rowsTouched = false }
        if (!rowsTouched) { runCatching { recentRow.scrollToItem(0) }; runCatching { dirsRow.scrollToItem(0) } }
    }
    fun box(m: Modifier): Modifier = if (mat) m.clip(RoundedCornerShape(14.dp)).background(tile) else m.background(tile).frame(T)

    @Composable fun Caption(text: String, action: String? = null, onAction: () -> Unit = {}) {
        Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text.uppercase(), color = sub, fontSize = 12.sp, fontFamily = mono, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
            if (action != null) Text(action, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.clickable { onAction() })
        }
    }

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = refreshing, onRefresh = { refreshing = true; tick++ }, modifier = Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().background(bg).padding(horizontal = 18.dp), state = FilesHomeNav.homeList) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 0.dp), verticalAlignment = Alignment.CenterVertically) {
                // the three lines open the Browse tab's side menu (the same one, with the same ad, everywhere)
                Box(Modifier.size(44.dp).clickable { FilesHomeNav.openDrawer = true; onTab("files") }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("menu", fg, 24.dp) }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text(tr("Files", "Dosyalar"), color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(".", color = accent, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.size(44.dp).clickable { onSettings() }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("settings", fg, 26.dp) }
            }
        }
        // a picker for another app: three big tiles with the newest picture, video and document open the files of that kind
        if (picking) item {
            val kinds = listOf(Triple("images", tr("Images", "Resimler"), "image"), Triple("videos", tr("Videos", "Videolar"), "video"), Triple("docs", tr("Documents", "Belgeler"), "document"))
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                kinds.forEach { (k, n, ic) ->
                    val newest by produceState<File?>(null, k, tick) { value = withContext(Dispatchers.IO) { newestOf(ctx, k) } }
                    Box(box(Modifier.weight(1f).height(132.dp)).clickable { FilesHomeNav.kind = k; onTab("types") }) {
                        val th = newest?.let { if (k == "docs") null else exThumb(it) }
                        if (th != null) androidx.compose.foundation.Image(th, null, Modifier.fillMaxSize().clip(RoundedCornerShape(if (mat) 14.dp else 0.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc(ic, sub, 40.dp) }
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(if (th != null) Color.Black.copy(alpha = .45f) else Color.Transparent).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                com.umutk.pulse.features.FilesIc(ic, if (th != null) Color.White else fg, 16.dp)
                                Text(" $n", color = if (th != null) Color.White else fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        // connections pinned from Connect: Drive, Google Photos, servers … one tap opens them
        val pins = com.umutk.pulse.files.remote.RemotePins.pinned(ctx)
        if (!picking && pins.isNotEmpty()) item {
            Caption(tr("Connected", "Bağlantılar"))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pins.forEach { c ->
                    Row(box(Modifier).clickable { com.umutk.pulse.files.remote.RemotePins.openNow = c.id; onTab("connect") }.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.features.FilesIc(c.k.icon, accent, 22.dp)
                        Text("  " + c.name.ifBlank { c.host.ifBlank { c.k.label } }, color = fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (!picking) item {
            Caption(tr("Storage", "Depolama"))
            val s = stats
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                val freeGb = s?.free?.let { it / (if (com.umutk.pulse.features.FilesPrefs.binary) 1_073_741_824.0 else 1_000_000_000.0) }
                Text(if (freeGb == null) "—" else if (freeGb >= 10) "%.0f".format(freeGb) else "%.1f".format(freeGb), color = fg, fontSize = 72.sp, fontWeight = FontWeight.Light)
                Text(" GB", color = fg, fontSize = 26.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 14.dp))
                Text(" " + tr("free", "boş"), color = sub, fontSize = 15.sp, fontFamily = mono, modifier = Modifier.padding(bottom = 14.dp).weight(1f))
                if (s != null) Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 14.dp)) {
                    Text(exSize(s.total - s.free) + " " + tr("used", "kullanılan"), color = accent, fontSize = 15.sp, fontFamily = mono)
                    Text(tr("of ", "/ ") + exSize(s.total), color = sub, fontSize = 15.sp, fontFamily = mono)
                }
            }
            if (s != null && s.total > 0) {
                Spacer(Modifier.height(12.dp))
                // the bar, drawn anew: one segment per kind in the used part, Other last, Free is the empty track. The segments are scaled to the used
                // space (the kinds measured one by one can add up to more than the disk says is used), a kind too small to see keeps a few pixels,
                // and a thin line of the track's colour parts each segment from the next so two colours never run into each other
                val otherColor = Color(0xFF94A3B8)
                val used = (s.total - s.free).coerceAtLeast(0L)
                val segs = s.parts.filter { it.bytes > 0 }.map { it.color to it.bytes } + (if (s.other > 0) listOf(otherColor to s.other) else emptyList())
                val track = if (mat) Color(0xFF222222) else T.line
                Canvas(Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(10.dp))) {
                    drawRect(track, Offset.Zero, size)
                    val usedW = size.width * used.toFloat() / s.total.toFloat()
                    val sum = segs.sumOf { it.second }.coerceAtLeast(1L).toFloat()
                    val minW = 3.dp.toPx()
                    val raw = segs.map { maxOf(usedW * it.second / sum, minW) }
                    // what the small ones took from their minimum is taken back from the big ones, so the bar still ends where the used space ends
                    val over = raw.sum() - usedW
                    val big = raw.filter { it > minW }.sum().coerceAtLeast(1f)
                    val widths = raw.map { if (over > 0f && it > minW) (it - over * it / big).coerceAtLeast(minW) else it }
                    var x = 0f
                    val line = 2.dp.toPx()
                    widths.forEachIndexed { i, w ->
                        drawRect(segs[i].first, Offset(x, 0f), Size(w, size.height))
                        x += w
                        if (i < widths.lastIndex || x < size.width - 1f) drawRect(track, Offset(x - line / 2f, 0f), Size(line, size.height))
                    }
                }
                Spacer(Modifier.height(14.dp))
                // the legend: two columns, each kind with its colour, size and share of the disk; the kinds open their lists, Apps opens the apps, Free nothing
                fun pct(b: Long) = if (s.total > 0) (b * 100.0 / s.total).let { if (it >= 10) "%.0f%%".format(it) else "%.1f%%".format(it) } else ""
                val legend = s.parts.filter { it.bytes > 0 }.sortedByDescending { it.bytes }.map { Leg(it.color, tr(it.en, it.tr), it.bytes, it.key) } +
                    Leg(otherColor, tr("Other", "Diğer"), s.other, "other") + Leg(track, tr("Free", "Boş"), s.free, "")
                legend.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        row.forEach { x ->
                            Row(Modifier.weight(1f).clickable(enabled = x.key.isNotEmpty()) { if (x.key == "apps") onTab("apps") else if (x.key == "hidden") onTab("hidden") else { FilesHomeNav.kind = x.key; onTab("types") } }, verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(x.c))
                                Text(" ${x.n}", color = fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Text(" ${exSize(x.b)}", color = sub, fontSize = 12.sp, fontFamily = mono, maxLines = 1)
                                Text(" ${pct(x.b)}", color = sub, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                // without the usage access the system gives an app's program size only: its data (a game's downloads, a chat's media) has nowhere to go but Other.
                // The line asks for the access; coming back from the settings page measures again (ON_START) and the data moves to Apps
                val usageOk = remember(tick, s) { com.umutk.pulse.features.AppLock.usageGranted(ctx) || com.umutk.pulse.Shell.root == true }
                if (!usageOk && !picking) Text(
                    tr("Apps count only their program now; their data is in Other. With root it is measured on the disk; otherwise tap to allow usage access.",
                        "Uygulamalar şu an yalnız program boyutuyla sayılıyor; verileri Diğer'de. Root varsa diskten ölçülür; yoksa dokunup kullanım erişimine izin ver."),
                    color = accent, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clickable {
                        runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                    },
                )
            }
        }
        if (recentFiles.isNotEmpty()) {
            item { Caption(tr("Recent", "Son"), tr("See all", "Tümü")) { FilesHomeNav.openRecent = true; onTab("files") } }
            item {
                LazyRow(state = recentRow, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentFiles, key = { it.path }) { f ->
                        Column(Modifier.width(112.dp).combinedClickable(onClick = { onOpenFile(f) }, onLongClick = { f.parentFile?.let { d -> FilesHomeNav.pendingDir = d.path; FilesHomeNav.pendingSelect = f.path; onOpenDir(d.path) } })) {
                            Box(box(Modifier.fillMaxWidth().height(96.dp)), contentAlignment = Alignment.Center) {
                                val th = exThumb(f)
                                if (th != null) androidx.compose.foundation.Image(th, null, Modifier.fillMaxSize().clip(RoundedCornerShape(if (mat) 14.dp else 0.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                else com.umutk.pulse.features.FileTypeBadge(f, size = 44.dp)
                                if (th != null) com.umutk.pulse.features.FileTypeBadge(f, Modifier.align(Alignment.BottomStart).padding(5.dp), 22.dp)
                            }
                            Text(f.name, color = fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                            Text(DateUtils.getRelativeTimeSpanString(f.lastModified(), System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString(), color = sub, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (dirs.isNotEmpty()) {
            item { Caption(tr("Recent folders", "Son klasörler"), tr("Clear", "Temizle")) { RecentDirs.clear(ctx); dirs = emptyList() } }
            item {
                LazyRow(state = dirsRow, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(dirs.distinct(), key = { it }) { d ->
                        Row(box(Modifier).clickable { onOpenDir(d) }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.umutk.pulse.features.FilesIc("folder", accent, 22.dp)
                            Text("  " + (File(d).name.ifEmpty { tr("Internal storage", "Dahili depolama") }), color = fg, fontSize = 16.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        item { Caption(tr("Types", "Türler")) }
        items(stats?.parts.orEmpty().filter { it.bytes > 0 || it.count > 0 }, key = { it.key }) { p ->
            Row(Modifier.fillMaxWidth().clickable { if (p.key == "apps") onTab("apps") else if (p.key == "hidden") onTab("hidden") else { FilesHomeNav.kind = p.key; onTab("types") } }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(if (mat) 14.dp else 4.dp)).background(p.color), contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc(p.icon, Color.White, 28.dp) }
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(tr(p.en, p.tr), color = fg, fontSize = 18.sp)
                    Text("%,d ".format(p.count) + tr("files", "dosya"), color = sub, fontSize = 13.sp, fontFamily = mono)
                }
                Text(exSize(p.bytes), color = fg, fontSize = 15.sp, fontFamily = mono)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    }
}

/** Opens a file with whatever the phone offers for it. */
fun openFileWithSystem(ctx: Context, f: File) {
    runCatching {
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val mime = com.umutk.pulse.features.fileMime(f)
        // a web page opens straight in Pulse's HTML viewer (no "open with" list); the code view stays in the file's menu
        if (f.extension.lowercase() in setOf("html", "htm", "xhtml")) {
            ctx.startActivity(Intent(ctx, com.umutk.pulse.features.HtmlViewActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, "text/html").putExtra("path", f.absolutePath).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            return@runCatching
        }
        if (f.extension.equals("apk", true)) { com.umutk.pulse.features.apkInstall(ctx, f); return@runCatching }
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).putExtra("pulse_back", (ctx as? android.app.Activity)?.javaClass?.name).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        // text of any kind no app claims (XML, JSON, an AndroidManifest.xml taken out of an APK, logs ...) opens in Pulse's own text editor, not an empty "open with" list
        if (ctx.packageManager.queryIntentActivities(view, 0).isEmpty() && f.length() <= 48_000_000L &&
            (com.umutk.pulse.ofIsText(f) || com.umutk.pulse.features.ExTree.kind(f) != null || com.umutk.pulse.features.FileDecode.binaryText(f) || com.umutk.pulse.features.FileDecode.wideText(f) || mime.startsWith("text/"))) {
            com.umutk.pulse.ofOpenText(ctx, f); return@runCatching
        }
        // any kind of file opens: one no app claims by its type is offered to every app that opens files
        if (ctx.packageManager.queryIntentActivities(view, 0).isEmpty())
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), f.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
        else ctx.startActivity(view)
    }.onFailure { android.widget.Toast.makeText(ctx, com.umutk.pulse.tr("No app opens this file", "Bu dosyayı açan uygulama yok"), android.widget.Toast.LENGTH_SHORT).show() }
}

/** The tabs of the Files bottom bar, picked and ordered in Settings (More always stays, so the rest is reachable). */
object FilesNavPrefs {
    private const val KEY = "files_nav_tabs"
    var rev by mutableStateOf(0)
    fun all() = listOf(
        Triple("home", "home" to tr("Home", "Ana"), "home"), Triple("files", "folder" to tr("Browse", "Gözat"), "files"),
        Triple("bin", "delete" to tr("Bin", "Çöp"), "bin"), Triple("recent", "history" to tr("Recent", "Son"), "home"),
        Triple("share", "share" to tr("Share", "Paylaş"), "share"), Triple("search", "search" to tr("Search", "Ara"), "search"),
        Triple("apps", "apps" to tr("Apps", "Uygulamalar"), "apps"), Triple("more", "more" to tr("More", "Diğer"), "more"),
    )
    fun tabs(c: Context): List<String> {
        rev
        val s = com.umutk.pulse.filesPrefs(c).getString(KEY, null) ?: return listOf("home", "files", "share", "search", "more")
        return s.split(',').filter { it.isNotBlank() }.let { if ("more" in it) it else it + "more" }
    }
    fun set(c: Context, l: List<String>) { com.umutk.pulse.filesPrefs(c).edit().putString(KEY, l.distinct().let { if ("more" in it) it else it + "more" }.joinToString(",")).apply(); rev++ }
    /** Moves a chosen tab one place earlier (-1) or later (+1) in the bar. */
    fun move(c: Context, id: String, d: Int) {
        val l = tabs(c).toMutableList(); val i = l.indexOf(id); val j = i + d
        if (i < 0 || j !in l.indices) return
        l[i] = l[j]; l[j] = id; set(c, l)
    }
    /** True while the floating bar's button sits at the bottom right: the explorer's own round buttons move up above it. */
    var floatingNow by mutableStateOf(false)
    private const val FLOAT = "files_nav_float"
    /** Sideways the bar floats: folded into one round button at the bottom right, a small floating bar when opened (on by default). */
    fun floating(c: Context): Boolean { rev; return com.umutk.pulse.filesPrefs(c).getBoolean(FLOAT, true) }
    fun setFloating(c: Context, on: Boolean) { com.umutk.pulse.filesPrefs(c).edit().putBoolean(FLOAT, on).apply(); rev++ }
}

/** What a bottom-bar tab does when pressed (the docked bar and the floating one). */
internal fun filesNavGo(id: String, target: String, tab: String, onTab: (String) -> Unit, onShare: () -> Unit) {
    when (id) {
        "more" -> onTab("more")
        "share" -> onShare()
        "search" -> { FilesHomeNav.openFsPage = true; onTab("files") }
        "recent" -> { FilesHomeNav.openRecent = true; onTab("files") }
        "files" -> if (tab == "files") FilesHomeNav.toRoot = true else onTab(target)
        else -> onTab(target)
    }
}

internal fun filesNavOn(id: String, target: String, tab: String) = (tab == target && id != "recent") || (id == "more" && tab in setOf("more", "tree", "types", "cache", "grew", "photos", "dual", "leftovers"))

/** Sideways: the bar is one round button at the bottom right; opened, a small floating bar of icons beside it that never covers the list for long. */
@Composable
fun FilesFloatingNav(tab: String, onTab: (String) -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val mat = T.material
    var open by remember { mutableStateOf(false) }
    val chosen = FilesNavPrefs.tabs(ctx)
    val items = FilesNavPrefs.all().filter { it.first in chosen }.sortedBy { chosen.indexOf(it.first) }
    val bg = if (filesSeeThrough()) T.panel.copy(alpha = .78f) else if (mat && T.dark) Color(0xFF1C1C1E) else T.panel
    val fg = if (mat && T.dark) Color(0xFFBDBDC2) else T.sub
    val shape = RoundedCornerShape(if (mat) 24.dp else if (T.id == "win11") 8.dp else 0.dp)
    fun Modifier.card() = this.then(if (mat) Modifier.shadow(6.dp, shape) else Modifier).clip(shape).background(bg).then(if (mat) Modifier else Modifier.frame(T))
    val cur = items.firstOrNull { filesNavOn(it.first, it.third, tab) }
    Row(modifier.navigationBarsPadding().padding(end = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.animation.AnimatedVisibility(open,
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandHorizontally(expandFrom = Alignment.End),
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkHorizontally(shrinkTowards = Alignment.End)) {
            Row(Modifier.padding(end = 8.dp).card().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                items.forEach { (id, il, target) ->
                    val on = filesNavOn(id, target, tab)
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(if (mat) 20.dp else 0.dp)).background(if (on) T.accent.copy(alpha = if (mat && T.dark) .16f else .2f) else Color.Transparent)
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { open = false; filesNavGo(id, target, tab, onTab, onShare) }, contentAlignment = Alignment.Center) {
                        com.umutk.pulse.features.FilesIc(il.first, if (on) T.accent else fg, 22.dp)
                    }
                }
            }
        }
        Box(Modifier.size(48.dp).card().clickable { open = !open }, contentAlignment = Alignment.Center) {
            com.umutk.pulse.features.FilesIc(if (open) "close" else cur?.second?.first ?: "gridView", if (open) fg else T.accent, 22.dp)
        }
    }
}

/** Settings row: a check list of the bottom-bar tabs. */
@Composable
fun FilesNavSettingsRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    val cur = FilesNavPrefs.tabs(ctx)
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        com.umutk.pulse.features.FilesIc("gridView", T.text, 22.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(tr("Bottom bar", "Alt çubuk"), color = T.text, fontSize = 15.sp)
            Text(FilesNavPrefs.all().filter { it.first in cur }.sortedBy { cur.indexOf(it.first) }.joinToString(", ") { it.second.second }, color = T.sub, fontSize = 12.sp, maxLines = 1)
        }
        com.umutk.pulse.features.FilesIc("chevronRight", T.sub, 18.dp)
    }
    if (open) com.umutk.pulse.WinAlert(onDismissRequest = { open = false }, title = { Text(tr("Bottom bar", "Alt çubuk")) }, text = {
        Column {
            // the chosen tabs first, in their bar order (arrows move them), then the ones that are off
            val all = FilesNavPrefs.all()
            (all.filter { it.first in cur }.sortedBy { cur.indexOf(it.first) } + all.filter { it.first !in cur }).forEach { (id, il, _) ->
                val on = id in cur
                val i = cur.indexOf(id)
                Row(Modifier.fillMaxWidth().clickable(enabled = id != "more") { FilesNavPrefs.set(ctx, if (on) cur - id else cur + id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.PCheck(on, { if (id != "more") FilesNavPrefs.set(ctx, if (on) cur - id else cur + id) })
                    com.umutk.pulse.features.FilesIc(il.first, T.text, 20.dp, Modifier.padding(horizontal = 10.dp))
                    Text(il.second, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (on) {
                        Box(Modifier.size(36.dp).clickable(enabled = i > 0) { FilesNavPrefs.move(ctx, id, -1) }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("up", if (i > 0) T.text else T.sub.copy(alpha = .35f), 18.dp) }
                        Box(Modifier.size(36.dp).clickable(enabled = i < cur.size - 1) { FilesNavPrefs.move(ctx, id, 1) }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("down", if (i < cur.size - 1) T.text else T.sub.copy(alpha = .35f), 18.dp) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clickable { FilesNavPrefs.setFloating(ctx, !FilesNavPrefs.floating(ctx)) }.padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.features.FilesIc("phone", T.text, 20.dp, Modifier.padding(end = 10.dp).graphicsLayer { rotationZ = 90f })
                Text(tr("Floating when sideways", "Yatayda yüzen"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                com.umutk.pulse.PSwitch(FilesNavPrefs.floating(ctx), { FilesNavPrefs.setFloating(ctx, it) })
            }
        }
    }, confirmButton = { androidx.compose.material3.TextButton({ open = false }) { Text(tr("Close", "Kapat")) } })
}

/** The bottom bar of the standalone Files app: Home, Browse, Share, Search and Analyze, drawn in the look's colours. */
@Composable
fun FilesNavBar(tab: String, onTab: (String) -> Unit, onShare: () -> Unit) {
    val mat = T.material
    val bg = if (filesSeeThrough()) T.panel.copy(alpha = .55f) else if (T.id == "material") androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer else if (mat && T.dark) Color.Black else T.panel
    // Material: the navigation bar of Material 3 in the phone's palette (tonal bar, secondary container under the chosen tab); AMOLED stays black and white
    val m3 = T.id == "material"; val cs = androidx.compose.material3.MaterialTheme.colorScheme
    val fg = if (m3) cs.onSurfaceVariant else if (mat && T.dark) Color(0xFF9A9A9F) else T.sub
    val accent = if (m3) cs.onSecondaryContainer else T.accent
    var menu by remember { mutableStateOf(false) }
    val openTool = com.umutk.pulse.LocalOpenTool.current
    val ctxN = androidx.compose.ui.platform.LocalContext.current
    val chosen = FilesNavPrefs.tabs(ctxN)
    val items = FilesNavPrefs.all().filter { it.first in chosen }.sortedBy { chosen.indexOf(it.first) }
    Row(Modifier.fillMaxWidth().background(bg).then(if (mat) Modifier else Modifier.frame(T)).navigationBarsPadding().padding(vertical = 8.dp)) {
        items.forEach { (id, iconLabel, target) ->
            val on = filesNavOn(id, target, tab)
            // a press flashes nothing over the whole cell (the grey square that lit up behind the tab): the pill only gives a little under the finger
            val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val down by press.collectIsPressedAsState()
            val pill by androidx.compose.animation.animateColorAsState(if (on && m3) cs.secondaryContainer else if (on) accent.copy(alpha = if (mat) (if (T.dark) .16f else .18f) else .22f) else Color.Transparent, label = "pill")
            val ink by androidx.compose.animation.animateColorAsState(if (on) accent else fg, label = "ink")
            val sc by androidx.compose.animation.core.animateFloatAsState(if (down) .9f else 1f, label = "press")
            Column(Modifier.weight(1f).clickable(interactionSource = press, indication = null) { filesNavGo(id, target, tab, onTab, onShare) }.padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // the chosen tab: the Material 3 indicator (a 64 x 32 pill with the icon in its middle), a flat square in the Windows looks
                        Box(Modifier.size(64.dp, 32.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(RoundedCornerShape(if (mat) 16.dp else 0.dp)).background(pill), contentAlignment = Alignment.Center) {
                            com.umutk.pulse.features.FilesIc(iconLabel.first, ink, 24.dp)
                        }
                        Text(iconLabel.second, color = ink, fontSize = 12.sp, fontWeight = if (on) FontWeight.Medium else FontWeight.Normal, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                    }
                    if (id == "more") com.umutk.pulse.ThemedMenu(menu, { menu = false }) {
                        com.umutk.pulse.ThemedMenuItem(tr("Media tools and converter", "Medya araçları ve dönüştürücü"), { menu = false; openTool("mediatools") }, leading = { com.umutk.pulse.features.FilesIc("tool_mediatools", com.umutk.pulse.LocalMenuStyle.current.sub, com.umutk.pulse.LocalMenuStyle.current.iconSize) })
                        com.umutk.pulse.ThemedMenuItem(tr("Duplicate files", "Yinelenen dosyalar"), { menu = false; openTool("duplicates") }, iconKey = "copy")
                        com.umutk.pulse.ThemedMenuItem(tr("Folder sizes", "Klasör boyutları"), { menu = false; onTab("tree") }, iconKey = "disk")
                        com.umutk.pulse.ThemedMenuItem(tr("File types", "Dosya türleri"), { menu = false; onTab("types") }, iconKey = "folder")
                        com.umutk.pulse.ThemedMenuItem(tr("Clean cache", "Önbelleği temizle"), { menu = false; onTab("cache") }, iconKey = "delete")
                        com.umutk.pulse.ThemedMenuItem(tr("Settings", "Ayarlar"), { menu = false; openTool("files_settings") }, iconKey = "settings")
                    }
                }
            }
        }
    }
}


/** Share: Relay and LocalSend are one page now (the devices of both in one list, Quick Share and AirDrop beside them). */
@Composable
fun FilesSharePage(onBack: () -> Unit) {
    com.umutk.pulse.extras.share.ShareHub(onBack)
}

/** "More" as a page of its own: every extra of Files as a row with its icon, a name and a line about it, in a fixed order. */
@Composable
fun FilesMorePage(onTab: (String) -> Unit) {
    val openTool = com.umutk.pulse.LocalOpenTool.current
    val rows = listOf(
        Triple("tool_mediatools", tr("Media tools and converter", "Medya araçları ve dönüştürücü"), tr("Compress pictures and videos, make GIFs, convert files", "Resim ve videoları sıkıştır, GIF yap, dosya dönüştür")) to { openTool("mediatools") },
        Triple("copy", tr("Duplicate files", "Yinelenen dosyalar"), tr("Files with the same content, delete the extra copies", "Aynı içerikli dosyalar, fazla kopyaları sil")) to { openTool("duplicates") },
        Triple("cloud", tr("Connect", "Bağlan"), tr("SFTP, SMB, FTP, WebDAV, remote desktop, cloud apps, Google Photos, Telegram", "SFTP, SMB, FTP, WebDAV, uzak masaüstü, bulut uygulamaları, Google Fotoğraflar, Telegram")) to { onTab("connect") },
        Triple("disk", tr("Folder sizes", "Klasör boyutları"), tr("Where the storage went, folder by folder", "Depolama nereye gitti, klasör klasör")) to { onTab("tree") },
        Triple("filetypes", tr("File types", "Dosya türleri"), tr("Pictures, videos, audio, documents, archives, apps", "Resimler, videolar, ses, belgeler, arşivler, uygulamalar")) to { onTab("types") },
        Triple("delete", tr("Cleanup", "Temizlik"), tr("Suggestions: temporary, cache, unused, large files and more", "Öneriler: geçici, önbellek, kullanılmayan, büyük dosyalar ve dahası")) to { onTab("cleanup") },
        Triple("clean", tr("Clean cache", "Önbelleği temizle"), tr("Junk of apps that is safe to delete", "Uygulamaların silinmesi güvenli artıkları")) to { onTab("cache") },
        Triple("settings", tr("Settings", "Ayarlar"), tr("Look and behaviour of Files", "Dosyalar'ın görünümü ve davranışı")) to { openTool("files_settings") },
    )
    // the storage tools, each only while it is switched on
    val care = com.umutk.pulse.features.StorageCare
    val ctx = LocalContext.current
    val tools = listOfNotNull(
        if (care.on(ctx, care.DUAL)) Triple("columns", tr("Two folders", "İki klasör"), tr("Side by side, copy or move between them", "Yan yana, aralarında kopyala veya taşı")) to { onTab("dual") } else null,
        if (care.on(ctx, care.PHOTOS)) Triple("image", tr("Similar and blurry photos", "Benzer ve bulanık fotoğraflar"), tr("Review them and delete what you tick", "Gözden geçir, işaretlediklerini sil")) to { onTab("photos") } else null,
        if (care.on(ctx, care.GROWTH)) Triple("sizes", tr("What grew", "Ne büyüdü"), tr("Folders that got bigger since the last measurement", "Son ölçümden beri büyüyen klasörler")) to { onTab("grew") } else null,
        if (care.on(ctx, care.LEFTOVERS)) Triple("trash", tr("Leftovers of removed apps", "Kaldırılan uygulamaların artıkları"), tr("Folders apps left behind", "Uygulamaların geride bıraktığı klasörler")) to { onTab("leftovers") } else null,
    )
    val all = rows.dropLast(1) + tools + rows.takeLast(1)
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
        item { Text(tr("More", "Diğer"), color = T.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp)) }
        items(all.size) { i ->
            val (info, go) = all[i]
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(T.panel, androidx.compose.foundation.shape.RoundedCornerShape(T.radius)).clickable { go() }.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.features.FilesIc(info.first, T.accent, 28.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(info.second, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(info.third, color = T.sub, fontSize = 12.sp)
                }
                com.umutk.pulse.features.FilesIc("chevron", T.sub, 20.dp, Modifier.rotate(-90f))
            }
        }
    }
}

/** Measures the storage every few hours while Files is closed, so the home page opens with fresh numbers instead of a long count. */
class FilesStatsWorker(c: Context, p: androidx.work.WorkerParameters) : androidx.work.CoroutineWorker(c, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        runCatching { com.umutk.pulse.features.HeavyGate.tryRun(applicationContext) { StatsCache.put(applicationContext, loadStats(applicationContext)) } }
        Result.success()
    }

    companion object {
        fun schedule(c: Context) = runCatching {
            val req = androidx.work.PeriodicWorkRequestBuilder<FilesStatsWorker>(6, java.util.concurrent.TimeUnit.HOURS)
                .setConstraints(androidx.work.Constraints.Builder().setRequiresBatteryNotLow(true).setRequiresCharging(com.umutk.pulse.features.Lean.on(c, com.umutk.pulse.features.Lean.CHARGING)).build()).build()
            androidx.work.WorkManager.getInstance(c).enqueueUniquePeriodicWork("files_stats", androidx.work.ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
