package com.umutk.pulse.extras.launcher

import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/*
 * Files (Nautilus 48) as Debian's GNOME shows it: the sidebar with Recent, Starred, Home, the usual folders and Trash, the headerbar with back and forward,
 * the path bar as a rounded entry, search, the grid/list switch and the menu, Adwaita's blue folders in the view, and "Folder is Empty" when there is nothing.
 */

private val sidebarBg = Color(0xFF2E2E32)
private val rowOn = Color(0x1FFFFFFF)

private fun adwFolderKey(f: File): String = when (f.name.lowercase()) {
    "desktop" -> "desktop"; "documents" -> "documents"; "download", "downloads" -> "downloads"; "music" -> "music"
    "pictures" -> "pictures"; "movies", "videos" -> "videos"; "dcim" -> "dcim"; else -> "folder"
}

@Composable
internal fun DebianFiles() {
    val ctx = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var dir by remember { mutableStateOf(root) }
    val back = remember { mutableStateListOf<File>() }
    val fwd = remember { mutableStateListOf<File>() }
    var sel by remember { mutableStateOf<String?>(null) }
    var grid by remember { mutableStateOf(true) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hidden by remember { mutableStateOf(false) }
    var sort by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    var recent by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<File?>(null) }
    fun go(d: File) { recent = false; if (d.path != dir.path) { back.add(dir); fwd.clear(); dir = d; sel = null; query = ""; searching = false } }
    fun open(f: File) {
        if (f.isDirectory) go(f)
        else if (com.umutk.pulse.features.isArchiveFile(f)) {
            com.umutk.pulse.features.ExNav.lastHere = f.parentFile?.path ?: com.umutk.pulse.features.ExNav.lastHere
            com.umutk.pulse.files.home.FilesHomeNav.pendingFile = f
            DesktopWindows.open("page:filestabs", f.name)
        } else if (opensInWindow(f)) DesktopWindows.open("view:" + f.path, f.name)
        else com.umutk.pulse.features.exHandOver(ctx, f, false)
    }
    val files by produceState(emptyList<File>(), dir, hidden, rev, sort, recent) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (recent) {
                    // Recent: the newest files of the usual folders
                    listOf(Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM, Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DOCUMENTS, Environment.DIRECTORY_MUSIC, Environment.DIRECTORY_MOVIES)
                        .flatMap { File(root, it).walkTopDown().maxDepth(2).filter { f -> f.isFile && !f.name.startsWith(".") }.toList() }
                        .sortedByDescending { it.lastModified() }.take(60)
                } else {
                    val all = (dir.listFiles()?.toList() ?: emptyList()).filter { hidden || !it.name.startsWith(".") }
                    val by: Comparator<File> = when (sort) { 1 -> compareByDescending { it.lastModified() }; 2 -> compareByDescending { if (it.isDirectory) -1L else it.length() }; else -> compareBy { it.name.lowercase() } }
                    all.sortedWith(compareBy<File> { !it.isDirectory }.then(by))
                }
            }.getOrDefault(emptyList())
        }
    }
    val found by rememberTreeSearch(dir, query, hidden)
    val shown = if (query.isBlank()) files else (found ?: files.filter { it.name.contains(query.trim(), ignoreCase = true) })
    val fr = remember { FocusRequester() }
    fun selFile() = files.firstOrNull { it.path == sel }
    val keys = Modifier.focusRequester(fr).focusable().fileKeys(
        copy = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = false } },
        cut = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = true } },
        paste = { pasteInto(dir); rev++ },
        delete = { selFile()?.let { menuFor = it } },
        rename = { selFile()?.let { menuFor = it } },
        open = { selFile()?.let { open(it) } },
        back = { if (back.isNotEmpty()) { fwd.add(dir); dir = back.removeAt(back.lastIndex) } },
    )
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    FileMenu(menuFor, dir, { menuFor = null }, { open(it) }) { rev++; if (it != null) sel = it }

    BoxWithConstraints(Modifier.fillMaxSize().background(Adw.view).then(keys)) {
        val wide = maxWidth >= 480.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) Sidebar(root, dir, recent, { recent = true; sel = null; query = "" }) { go(it) }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                // the headerbar
                Row(Modifier.fillMaxWidth().background(Adw.headerbar).padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!wide) FlatBtn("menu", side) { side = !side }
                    FlatBtn("back", false, back.isNotEmpty()) { if (back.isNotEmpty()) { fwd.add(dir); dir = back.removeAt(back.lastIndex); sel = null; recent = false } }
                    FlatBtn("forward", false, fwd.isNotEmpty()) { if (fwd.isNotEmpty()) { back.add(dir); dir = fwd.removeAt(fwd.lastIndex); sel = null; recent = false } }
                    Spacer(Modifier.width(4.dp))
                    if (searching) {
                        Row(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Adw.button).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("search", Adw.sub, 14.dp)
                            Box(Modifier.weight(1f).padding(start = 8.dp)) {
                                if (query.isEmpty()) Text(tr("Search current folder", "Geçerli klasörde ara"), color = Adw.sub, fontSize = 13.sp, maxLines = 1)
                                BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = Adw.ink, fontSize = 13.sp), cursorBrush = SolidColor(Adw.accent), modifier = Modifier.fillMaxWidth())
                            }
                        }
                    } else PathBar(root, dir, recent, Modifier.weight(1f)) { go(it) }
                    Spacer(Modifier.width(4.dp))
                    FlatBtn("search", searching) { searching = !searching; if (!searching) query = "" }
                    FlatBtn(if (grid) "details" else "apps", false) { grid = !grid }
                    Box {
                        FlatBtn("more", menu) { menu = true }
                        DropdownMenu(menu, { menu = false }, containerColor = Adw.popover) {
                            DropdownMenuItem({ Text(tr("New Folder…", "Yeni Klasör…"), color = Adw.ink) }, {
                                var n = File(dir, tr("New Folder", "Yeni Klasör")); var i = 2
                                while (n.exists()) { n = File(dir, tr("New Folder", "Yeni Klasör") + " $i"); i++ }
                                if (n.mkdir()) { rev++; sel = n.path }; menu = false
                            })
                            DropdownMenuItem({ Text(tr("Paste", "Yapıştır"), color = Adw.ink) }, { pasteInto(dir); rev++; menu = false })
                            DropdownMenuItem({ Text(tr("Show Hidden Files", "Gizli Dosyaları Göster") + if (hidden) "  ✓" else "", color = Adw.ink) }, { hidden = !hidden; menu = false })
                            listOf(tr("A-Z", "A-Z"), tr("Last Modified", "Son Değiştirilme"), tr("Size", "Boyut")).forEachIndexed { i, l ->
                                DropdownMenuItem({ Text(l + if (sort == i) "  ✓" else "", color = Adw.ink) }, { sort = i; menu = false })
                            }
                            DropdownMenuItem({ Text(tr("Reload", "Yenile"), color = Adw.ink) }, { rev++; menu = false })
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (shown.isEmpty()) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        PIcon(if (query.isNotBlank()) "search" else "folder", Adw.sub.copy(alpha = .6f), 72.dp)
                        Text(if (query.isNotBlank()) tr("No Results Found", "Sonuç Bulunamadı") else tr("Folder is Empty", "Klasör Boş"),
                            color = Adw.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                    } else if (grid) LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)) {
                        items(shown, key = { it.path }) { f ->
                            Column(Modifier.padding(4.dp).clip(RoundedCornerShape(10.dp)).background(if (f.path == sel) Adw.accent.copy(alpha = .28f) else Color.Transparent)
                                .fileRow({ runCatching { fr.requestFocus() }; sel = f.path }, { sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Picture(f, 64.dp)
                                Text(f.name, color = Adw.ink, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 15.sp,
                                    modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        items(shown, key = { it.path }) { f ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (f.path == sel) Adw.accent.copy(alpha = .28f) else Color.Transparent)
                                .fileRow({ runCatching { fr.requestFocus() }; sel = f.path }, { sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Picture(f, 32.dp)
                                Text(f.name, color = Adw.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
                                Text(if (f.isDirectory) tr("${f.list()?.size ?: 0} items", "${f.list()?.size ?: 0} öğe") else android.text.format.Formatter.formatShortFileSize(ctx, f.length()),
                                    color = Adw.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                                Text(com.umutk.pulse.features.exDate(f.lastModified(), com.umutk.pulse.features.FilesPrefs.dateFmt), color = Adw.sub, fontSize = 12.sp, maxLines = 1,
                                    modifier = Modifier.padding(start = 12.dp))
                            }
                        }
                    }
                }
            }
        }
        if (!wide && side) Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable { side = false }) {
            Box(Modifier.fillMaxHeight().clickable(enabled = false) {}) {
                Sidebar(root, dir, recent, { recent = true; sel = null; query = ""; side = false }) { go(it); side = false }
            }
        }
    }
}

/** A headerbar button of libadwaita: flat, round-cornered, grey behind it when it is on. */
@Composable
private fun FlatBtn(icon: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Adw.buttonOn else Color.Transparent).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center) { PIcon(icon, if (enabled) Adw.ink else Adw.sub.copy(alpha = .4f), 17.dp) }
}

/** The path bar of Nautilus: a rounded box with the home icon, the folders after it as parts, the one in view in bold. */
@Composable
private fun PathBar(root: File, dir: File, recent: Boolean, modifier: Modifier, go: (File) -> Unit) {
    val crumbs = remember(dir) {
        val l = ArrayList<File>(); var f: File? = dir
        while (f != null && f.path.length >= root.path.length) { l.add(0, f); if (f.path == root.path) break; f = f.parentFile }
        l
    }
    Row(modifier.clip(RoundedCornerShape(8.dp)).background(Adw.button).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (recent) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("history", Adw.ink, 15.dp); Text(tr("Recent", "Son Kullanılanlar"), color = Adw.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
            return@Row
        }
        crumbs.forEachIndexed { i, f ->
            if (i > 0) Text("/", color = Adw.sub, fontSize = 13.sp)
            val last = i == crumbs.lastIndex
            Row(Modifier.clip(RoundedCornerShape(6.dp)).clickable { go(f) }.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (i == 0) PIcon("home", Adw.ink, 15.dp)
                Text(if (i == 0) tr("Home", "Ev") else f.name, color = if (last) Adw.ink else Adw.sub, fontSize = 13.sp, fontWeight = if (last) FontWeight.Bold else null, maxLines = 1,
                    modifier = Modifier.padding(start = if (i == 0) 6.dp else 0.dp))
            }
        }
    }
}

/** Nautilus's sidebar: Recent, Starred, Home, the usual folders, Trash, then Other Locations, each with its symbolic icon. */
@Composable
private fun Sidebar(root: File, dir: File, recent: Boolean, onRecent: () -> Unit, go: (File) -> Unit) {
    Column(Modifier.width(200.dp).fillMaxHeight().background(sidebarBg).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        @Composable fun Item(icon: String, label: String, on: Boolean, onClick: () -> Unit) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (on) rowOn else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PIcon(icon, Adw.ink, 16.dp)
                Text(label, color = Adw.ink, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Item("history", tr("Recent", "Son Kullanılanlar"), recent, onRecent)
        Item("star", tr("Starred", "Yıldızlı"), false) { DesktopWindows.open("page:filestabs", tr("Starred", "Yıldızlı")) }
        Item("home", tr("Home", "Ev"), !recent && dir.path == root.path) { go(root) }
        listOf(
            Triple("folder", tr("Desktop", "Masaüstü"), "Desktop"), Triple("document", tr("Documents", "Belgeler"), Environment.DIRECTORY_DOCUMENTS),
            Triple("download", tr("Downloads", "İndirilenler"), Environment.DIRECTORY_DOWNLOADS), Triple("music", tr("Music", "Müzik"), Environment.DIRECTORY_MUSIC),
            Triple("image", tr("Pictures", "Resimler"), Environment.DIRECTORY_PICTURES), Triple("video", tr("Videos", "Videolar"), Environment.DIRECTORY_MOVIES),
        ).forEach { (k, l, n) -> val f = File(root, n); if (f.exists()) Item(k, l, !recent && dir.path == f.path) { go(f) } }
        Item("delete", tr("Trash", "Çöp"), false) { DesktopWindows.open("page:recycle", tr("Trash", "Çöp")) }
        Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(1.dp).background(Color(0x1FFFFFFF)))
        Item("add", tr("Other Locations", "Diğer Konumlar"), false) { DesktopWindows.open("localsend", "LocalSend") }
        // Nautilus' "Connect to Server": Files' Connect (SFTP, SMB, FTP, WebDAV, VNC, cloud folders, Google Photos, Telegram)
        Item("globe", tr("Connect to Server", "Sunucuya Bağlan"), false) { DesktopWindows.open("page:connect", tr("Connect to Server", "Sunucuya Bağlan")) }
    }
}

/** A folder's Adwaita picture, a file's own picture (photo, video), or the symbol of its kind on a page. */
@Composable
private fun Picture(f: File, size: Dp) {
    if (f.isDirectory) { FlatRemixIcon(adwFolderKey(f), size); return }
    val thumb = com.umutk.pulse.features.exThumb(f) ?: com.umutk.pulse.features.exPreview(f)
    if (thumb != null) Image(thumb, null, Modifier.size(size).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
    else FlatRemixIcon(mimeKey(f), size)
}

/** Adwaita's picture of a file's kind (its mimetypes icons). */
private fun mimeKey(f: File): String = when (f.extension.lowercase()) {
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "avif" -> "mime_image"
    "mp3", "flac", "ogg", "opus", "m4a", "wav", "aac", "mid", "midi" -> "mime_audio"
    "mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v" -> "mime_video"
    "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "zst", "tgz" -> "mime_archive"
    "doc", "docx", "odt", "rtf", "pdf", "epub" -> "mime_doc"
    "xls", "xlsx", "ods", "csv" -> "mime_sheet"
    "ppt", "pptx", "odp" -> "mime_slides"
    "html", "htm", "xhtml", "mhtml" -> "mime_html"
    "sh", "py", "js", "kt", "java", "c", "cpp", "rs", "json", "xml", "yml", "yaml", "lua", "pl", "rb", "go" -> "mime_script"
    "ttf", "otf", "woff", "woff2" -> "mime_font"
    "apk", "xapk", "apks", "jar", "bin", "exe", "deb", "appimage" -> "mime_exec"
    else -> "mime_text"
}

