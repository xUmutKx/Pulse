package com.umutk.pulse.extras.launcher

import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.rotate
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

/** Where Files is: a folder, or one of its own views (Recent, Starred). */
private class NautilusPane(root: File) {
    var dir by mutableStateOf(root)
    var view by mutableStateOf<String?>(null)
    val back = mutableStateListOf<Pair<File, String?>>()
    val fwd = mutableStateListOf<Pair<File, String?>>()
    var query by mutableStateOf("")
    fun go(d: File, v: String? = null) {
        if (d.path == dir.path && v == view) return
        back.add(dir to view); fwd.clear(); dir = d; view = v; query = ""
    }
    fun goBack() { if (back.isNotEmpty()) { val p = back.removeAt(back.lastIndex); fwd.add(dir to view); dir = p.first; view = p.second; query = "" } }
    fun goFwd() { if (fwd.isNotEmpty()) { val n = fwd.removeAt(fwd.lastIndex); back.add(dir to view); dir = n.first; view = n.second; query = "" } }
}

/**
 * Files (Nautilus) as Ubuntu ships it, in Yaru dark: the header bar (the sidebar button, back and forward, the path, search, the view and the menu), the sidebar with
 * Recent, Starred, Home and the user folders, Trash and Other Locations, and Yaru's orange folders in a grid or a list. On a narrow window the sidebar comes over the
 * view when it is asked for, as GNOME's adaptive Files does.
 */
@Composable
internal fun UbuntuFiles() {
    val ctx = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    val p = remember { NautilusPane(root) }
    var grid by remember { mutableStateOf(true) }
    var searching by remember { mutableStateOf(false) }
    var hidden by remember { mutableStateOf(false) }
    var sort by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    var side by remember { mutableStateOf<Boolean?>(null) }
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Yaru.text) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Yaru.view)) {
            val wide = maxWidth >= 560.dp
            val showSide = side ?: wide
            Column(Modifier.fillMaxSize()) {
                // the header bar
                Row(Modifier.fillMaxWidth().background(Yaru.header).padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NButton("menu", on = showSide) { side = !showSide }
                    NButton("back", enabled = p.back.isNotEmpty()) { p.goBack() }
                    NButton("back", enabled = p.fwd.isNotEmpty(), turn = 180f) { p.goFwd() }
                    Spacer(Modifier.width(4.dp))
                    if (searching) {
                        val fr = remember { FocusRequester() }
                        LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
                        Row(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF3D3D3D)).border(2.dp, Yaru.orange.copy(alpha = .6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon("search", Yaru.sub, 15.dp)
                            Box(Modifier.weight(1f).padding(start = 8.dp)) {
                                if (p.query.isEmpty()) Text(tr("Search everywhere", "Her yerde ara"), color = Yaru.sub, fontSize = 13.sp)
                                BasicTextField(p.query, { p.query = it }, singleLine = true, textStyle = TextStyle(color = Yaru.text, fontSize = 13.sp), cursorBrush = SolidColor(Yaru.orange),
                                    modifier = Modifier.fillMaxWidth().focusRequester(fr))
                            }
                        }
                    } else PathBar(p, root, Modifier.weight(1f))
                    Spacer(Modifier.width(4.dp))
                    NButton("search", on = searching) { searching = !searching; if (!searching) p.query = "" }
                    NButton(if (grid) "details" else "apps") { grid = !grid }
                    Box {
                        NButton("menu", turn = 90f) { menu = true }
                        DropdownMenu(menu, { menu = false }, containerColor = Yaru.popover) {
                            if (p.view == null) DropdownMenuItem({ Text(tr("New Folder…", "Yeni Klasör…"), color = Yaru.text) }, {
                                var n = File(p.dir, tr("New Folder", "Yeni Klasör")); var i = 2
                                while (n.exists()) { n = File(p.dir, tr("New Folder", "Yeni Klasör") + " $i"); i++ }
                                if (n.mkdir()) rev++; menu = false
                            }, leadingIcon = { YaruIcon("folder", 20.dp) })
                            if (p.view == null) DropdownMenuItem({ Text(tr("Paste", "Yapıştır"), color = Yaru.text) }, { pasteInto(p.dir); rev++; menu = false }, leadingIcon = { PIcon("paste", Yaru.text, 18.dp) })
                            DropdownMenuItem({ Text(tr("Show Hidden Files", "Gizli Dosyaları Göster"), color = Yaru.text) }, { hidden = !hidden; menu = false },
                                trailingIcon = { GnSwitch(hidden) { hidden = !hidden } })
                            listOf(tr("A-Z", "A-Z"), tr("Last Modified", "Son Değiştirilme"), tr("Size", "Boyut")).forEachIndexed { i, l ->
                                DropdownMenuItem({ Text(l, color = if (sort == i) Yaru.orange else Yaru.text) }, { sort = i; menu = false },
                                    leadingIcon = { Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { if (sort == i) Box(Modifier.size(8.dp).clip(CircleShape).background(Yaru.orange)) } })
                            }
                            DropdownMenuItem({ Text(tr("Reload", "Yeniden Yükle"), color = Yaru.text) }, { rev++; menu = false }, leadingIcon = { PIcon("refresh", Yaru.text, 18.dp) })
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1A1A1A)))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Row(Modifier.fillMaxSize()) {
                        if (showSide && wide) {
                            NautilusSidebar(p, root, Modifier.width(200.dp).fillMaxHeight()) { if (it == "trash") openDesktopItem(ctx, "pulse:recycle", "ubuntu") }
                            Box(Modifier.width(1.dp).fillMaxHeight().background(Color(0xFF1A1A1A)))
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) { NautilusView(p, root, grid, hidden, sort, rev) { rev++ } }
                    }
                    if (showSide && !wide) {
                        Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(remember { MutableInteractionSource() }, null) { side = false })
                        NautilusSidebar(p, root, Modifier.width(220.dp).fillMaxHeight()) { side = false; if (it == "trash") openDesktopItem(ctx, "pulse:recycle", "ubuntu") }
                    }
                }
            }
        }
    }
}

/** A flat header-bar button of GNOME: the symbol alone, a light round shade behind it while it is on. */
@Composable
private fun NButton(icon: String, enabled: Boolean = true, on: Boolean = false, turn: Float = 0f, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Color(0x26FFFFFF) else Color.Transparent).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center) {
        PIcon(icon, if (enabled) Yaru.text else Yaru.sub.copy(alpha = .4f), 18.dp, Modifier.rotate(turn))
    }
}

/** The path in the header bar: a rounded field with the folders as parts, the one in view in bold. */
@Composable
private fun PathBar(p: NautilusPane, root: File, modifier: Modifier) {
    val crumbs = remember(p.dir, p.view) {
        if (p.view != null) emptyList() else {
            val l = ArrayList<File>(); var f: File? = p.dir
            while (f != null && f.path.length >= root.path.length) { l.add(0, f); if (f.path == root.path) break; f = f.parentFile }
            if (l.isEmpty()) listOf(p.dir) else l
        }
    }
    val sc = rememberScrollState()
    LaunchedEffect(crumbs) { sc.scrollTo(sc.maxValue) }
    Row(modifier.height(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF3D3D3D)).horizontalScroll(sc).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        when (p.view) {
            "recent" -> { PIcon("history", Yaru.text, 15.dp); Text(tr("Recent", "Son Kullanılanlar"), color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp)) }
            "starred" -> { PIcon("star", Yaru.text, 15.dp); Text(tr("Starred", "Yıldızlı"), color = Yaru.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp)) }
            else -> crumbs.forEachIndexed { i, f ->
                if (i > 0) Text("/", color = Yaru.sub, fontSize = 13.sp)
                Row(Modifier.clip(RoundedCornerShape(6.dp)).clickable { p.go(f) }.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (f.path == root.path) PIcon("home", Yaru.text, 15.dp)
                    Text(if (f.path == root.path) tr("Home", "Ev") else f.name.ifEmpty { "/" }, color = Yaru.text, fontSize = 13.sp,
                        fontWeight = if (i == crumbs.lastIndex) FontWeight.Bold else FontWeight.Normal, maxLines = 1, modifier = Modifier.padding(start = if (f.path == root.path) 6.dp else 0.dp))
                }
            }
        }
    }
}

/** Files' sidebar: Recent, Starred, Home, the user folders, Trash, and Other Locations at the foot. */
@Composable
private fun NautilusSidebar(p: NautilusPane, root: File, modifier: Modifier, special: (String) -> Unit) {
    fun sub(n: String) = File(root, n)
    @Composable fun Place(icon: @Composable () -> Unit, label: String, on: Boolean, onClick: () -> Unit) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Color(0x1FFFFFFF) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Text(label, color = Yaru.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
        }
    }
    Column(modifier.background(Yaru.sidebar).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        Place({ PIcon("history", Yaru.text, 16.dp) }, tr("Recent", "Son Kullanılanlar"), p.view == "recent") { p.go(p.dir, "recent"); special("recent") }
        Place({ PIcon("star", Yaru.text, 16.dp) }, tr("Starred", "Yıldızlı"), p.view == "starred") { p.go(p.dir, "starred"); special("starred") }
        Place({ PIcon("home", Yaru.text, 16.dp) }, tr("Home", "Ev"), p.view == null && p.dir.path == root.path) { p.go(root); special("home") }
        listOf(
            Triple("Documents", tr("Documents", "Belgeler"), "document"), Triple("Download", tr("Downloads", "İndirilenler"), "download"),
            Triple("Music", tr("Music", "Müzik"), "music"), Triple("Pictures", tr("Pictures", "Resimler"), "image"), Triple("Movies", tr("Videos", "Videolar"), "video"),
        ).forEach { (n, l, ic) ->
            val f = sub(n)
            Place({ PIcon(ic, Yaru.text, 16.dp) }, l, p.view == null && p.dir.path == f.path) { p.go(f); special(n) }
        }
        Place({ PIcon("delete", Yaru.text, 16.dp) }, tr("Trash", "Çöp"), false) { special("trash") }
        Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().height(1.dp).background(Yaru.line))
        Place({ PIcon("add", Yaru.text, 16.dp) }, tr("Other Locations", "Diğer Konumlar"), p.view == null && !p.dir.path.startsWith(root.path)) {
            p.go(File("/storage")); special("other")
        }
        // Nautilus' "Connect to Server": Files' Connect (SFTP, SMB, FTP, WebDAV, VNC, cloud folders, Google Photos, Telegram)
        Place({ PIcon("globe", Yaru.text, 16.dp) }, tr("Connect to Server", "Sunucuya Bağlan"), false) { DesktopWindows.open("page:connect", tr("Connect to Server", "Sunucuya Bağlan")) }
    }
}

/** The folder (or Recent, or Starred): Yaru's folders and the files' own pictures in a grid, or rows with the size and the date. */
@Composable
private fun NautilusView(p: NautilusPane, root: File, grid: Boolean, hidden: Boolean, sort: Int, rev: Int, changed: () -> Unit) {
    val ctx = LocalContext.current
    var menuFor by remember { mutableStateOf<File?>(null) }
    var sel by remember(p.dir, p.view) { mutableStateOf<String?>(null) }
    val fr = remember { FocusRequester() }
    fun open(f: File) {
        if (f.isDirectory) p.go(f)
        else if (com.umutk.pulse.features.isArchiveFile(f)) {
            com.umutk.pulse.features.ExNav.lastHere = f.parentFile?.path ?: com.umutk.pulse.features.ExNav.lastHere
            com.umutk.pulse.files.home.FilesHomeNav.pendingFile = f
            DesktopWindows.open("page:filestabs", f.name)
        }
        else if (opensInWindow(f)) DesktopWindows.open("view:" + f.path, f.name)
        else com.umutk.pulse.features.exHandOver(ctx, f, false)
    }
    val files by produceState(emptyList<File>(), p.dir, p.view, hidden, rev, sort) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                when (p.view) {
                    "starred" -> emptyList()
                    "recent" -> listOf("Download", "Documents", "Pictures", "DCIM/Camera", "Music", "Movies").flatMap { File(root, it).listFiles()?.toList().orEmpty() }
                        .filter { it.isFile && !it.name.startsWith(".") }.sortedByDescending { it.lastModified() }.take(80)
                    else -> {
                        val all = (p.dir.listFiles()?.toList() ?: emptyList()).filter { hidden || !it.name.startsWith(".") }
                        val by: Comparator<File> = when (sort) { 1 -> compareByDescending { it.lastModified() }; 2 -> compareByDescending { if (it.isDirectory) -1L else it.length() }; else -> compareBy { it.name.lowercase() } }
                        all.sortedWith(compareBy<File> { !it.isDirectory }.then(by))
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
    val found by rememberTreeSearch(p.dir, p.query, hidden)
    val shown = if (p.query.isBlank()) files else (found ?: files.filter { it.name.contains(p.query.trim(), ignoreCase = true) })
    fun selFile() = shown.firstOrNull { it.path == sel }
    val keys = Modifier.focusRequester(fr).focusable().fileKeys(
        copy = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = false } },
        cut = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = true } },
        paste = { if (p.view == null) { pasteInto(p.dir); changed() } },
        delete = { selFile()?.let { menuFor = it } },
        rename = { selFile()?.let { menuFor = it } },
        open = { selFile()?.let { open(it) } },
        back = { p.goBack() },
    )
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    FileMenu(menuFor, menuFor?.parentFile ?: p.dir, { menuFor = null }, { open(it) }) { changed(); if (it != null) sel = it }
    Box(Modifier.fillMaxSize().then(keys)) {
        if (shown.isEmpty()) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    p.query.isNotBlank() -> { PIcon("search", Yaru.sub, 64.dp); EmptyTitle(tr("No Results Found", "Sonuç Bulunamadı")) }
                    p.view == "starred" -> { PIcon("star", Yaru.sub, 64.dp); EmptyTitle(tr("No Starred Files", "Yıldızlı Dosya Yok")) }
                    p.view == "recent" -> { PIcon("history", Yaru.sub, 64.dp); EmptyTitle(tr("No Recent Files", "Son Kullanılan Dosya Yok")) }
                    else -> { PIcon("folder", Yaru.sub, 64.dp); EmptyTitle(tr("Folder is Empty", "Klasör Boş")) }
                }
            }
        } else if (grid) LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize().padding(6.dp)) {
            items(shown, key = { it.path }) { f ->
                Column(Modifier.padding(4.dp).clip(RoundedCornerShape(10.dp)).background(if (f.path == sel) Yaru.orange.copy(alpha = .28f) else Color.Transparent)
                    .fileRow({ sel = f.path; open(f) }, { sel = f.path; menuFor = f }).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    NautilusPicture(f, 64.dp)
                    Text(f.name, color = Yaru.text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
            items(shown, key = { it.path }) { f ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (f.path == sel) Yaru.orange.copy(alpha = .28f) else Color.Transparent)
                    .fileRow({ sel = f.path; open(f) }, { sel = f.path; menuFor = f }).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NautilusPicture(f, 28.dp)
                    Text(f.name, color = Yaru.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 10.dp))
                    Text(if (f.isDirectory) tr("${f.list()?.size ?: 0} items", "${f.list()?.size ?: 0} öge") else android.text.format.Formatter.formatShortFileSize(ctx, f.length()),
                        color = Yaru.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                    Text(com.umutk.pulse.features.exDate(f.lastModified(), com.umutk.pulse.features.FilesPrefs.dateFmt), color = Yaru.sub, fontSize = 12.sp, maxLines = 1,
                        modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyTitle(t: String) = Text(t, color = Yaru.sub, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))

/** A folder's Yaru picture, or a file's own picture (photo, video, song), or the picture of its kind. */
@Composable
private fun NautilusPicture(f: File, size: Dp) {
    if (f.isDirectory) { YaruIcon(yaruFolderKey(f), size); return }
    val thumb = com.umutk.pulse.features.exThumb(f) ?: com.umutk.pulse.features.exPreview(f)
    if (thumb != null) Image(thumb, null, Modifier.size(size).clip(RoundedCornerShape(4.dp)), contentScale = ContentScale.Crop)
    else Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size * .78f, size * .92f).clip(RoundedCornerShape(size * .08f)).background(Color(0xFFF2F2F2)), contentAlignment = Alignment.Center) {
            PIcon(com.umutk.pulse.features.fileTypeKey(f), Color(0xFF6E6E6E), size * .44f)
        }
    }
}
