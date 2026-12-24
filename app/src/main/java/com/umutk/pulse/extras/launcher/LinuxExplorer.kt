package com.umutk.pulse.extras.launcher

import android.os.Environment
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** One side of the file manager: its folder, the way back and forward, the item picked, the search. */
private class DolphinPane(root: File) {
    var dir by mutableStateOf(root)
    val back = mutableStateListOf<File>()
    val fwd = mutableStateListOf<File>()
    var sel by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    fun go(d: File) { if (d.path != dir.path) { back.add(dir); fwd.clear(); dir = d; sel = null; query = "" } }
    fun goBack() { if (back.isNotEmpty()) { val p = back.removeAt(back.lastIndex); fwd.add(dir); dir = p; sel = null; query = "" } }
    fun goFwd() { if (fwd.isNotEmpty()) { val n = fwd.removeAt(fwd.lastIndex); back.add(dir); dir = n; sel = null; query = "" } }
}

/** The colours of the file manager in the distribution that is on: its dark theme, the view a shade lighter than the desktop, the places a shade lighter still. */
private class DolphinColors(val d: Distro) {
    private val kde = Plasma.on(d.id)
    val view = if (kde) Plasma.bg else lerp(d.bg, Color.White, if (d == Distro.KALI) .07f else .05f)
    val pane = if (kde) Plasma.bg else lerp(d.bg, Color.White, if (d == Distro.KALI) .11f else .09f)
    val bar = if (kde) Plasma.bg else lerp(d.bg, Color.White, if (d == Distro.KALI) .14f else .12f)
    val line = if (kde) Plasma.line else lerp(d.bg, Color.White, .2f)
    val sel = if (kde) Plasma.hi else d.accent.copy(alpha = .32f)
}

/** The folders that have their own picture in Flat Remix, by their name. */
private fun folderKey(f: File): String = when (f.name.lowercase()) {
    "desktop" -> "desktop"; "documents" -> "documents"; "download", "downloads" -> "downloads"; "music" -> "music"
    "pictures" -> "pictures"; "movies", "videos" -> "videos"; "dcim" -> "dcim"; else -> "folder"
}

/**
 * The file manager of the Linux looks, drawn the way Kali's Dolphin is: a toolbar (back, forward, the two views, search, split, the menu), the Places panel at the
 * left, the path as clickable parts, big Flat Remix folders, and a status bar with the count, the zoom and the free space. Split shows a second folder beside the first.
 */
@Composable
fun LinuxExplorer() {
    if (ubuntuGnome()) { UbuntuFiles(); return }
    val d = distro(LauncherPrefs.look.takeIf { it in LINUX_LOOKS } ?: "kali")
    if (d == Distro.MINT) { MintNemo(); return }
    val c = remember(d, Plasma.on(d.id)) { DolphinColors(d) }
    val root = remember { Environment.getExternalStorageDirectory() }
    val left = remember { DolphinPane(root) }
    val right = remember { DolphinPane(root) }
    var split by remember { mutableStateOf(false) }
    var onRight by remember { mutableStateOf(false) }
    var icons by remember { mutableStateOf(true) }
    var searching by remember { mutableStateOf(false) }
    var hidden by remember { mutableStateOf(false) }
    var sort by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(.4f) }
    var menu by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    val p = if (split && onRight) right else left
    CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides d.text) {
        Column(Modifier.fillMaxSize().background(c.view)) {
            // the toolbar
            Row(Modifier.fillMaxWidth().background(c.bar).padding(horizontal = 4.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                DTool("back", d, p.back.isNotEmpty()) { p.goBack() }
                DTool("back", d, p.fwd.isNotEmpty(), 180f) { p.goFwd() }
                DTool("back", d, p.dir.path != root.path, 90f) { p.dir.parentFile?.let { p.go(it) } }
                Spacer(Modifier.width(4.dp))
                DTool("apps", d, true, on = icons) { icons = true }
                DTool("details", d, true, on = !icons) { icons = false }
                Box(Modifier.weight(1f))
                DTool("search", d, true, on = searching) { searching = !searching; if (!searching) { left.query = ""; right.query = "" } }
                DTool("columns", d, true, on = split) { split = !split; onRight = split }
                Box {
                    DTool("menu", d, true) { menu = true }
                    DropdownMenu(menu, { menu = false }, containerColor = c.pane) {
                        DropdownMenuItem({ Text(tr("New folder", "Yeni klasör"), color = d.text) }, {
                            var n = File(p.dir, tr("New Folder", "Yeni Klasör")); var i = 2
                            while (n.exists()) { n = File(p.dir, tr("New Folder", "Yeni Klasör") + " $i"); i++ }
                            if (n.mkdir()) { rev++; p.sel = n.path }; menu = false
                        }, leadingIcon = { FlatRemixIcon("folder", 20.dp) })
                        DropdownMenuItem({ Text(if (hidden) tr("Hide hidden files", "Gizli dosyaları gizle") else tr("Show hidden files", "Gizli dosyaları göster"), color = d.text) }, { hidden = !hidden; menu = false },
                            leadingIcon = { PIcon(if (hidden) "eyeOff" else "eyeOn", d.text, 18.dp) })
                        listOf(tr("Sort by name", "Ada göre sırala"), tr("Sort by date", "Tarihe göre sırala"), tr("Sort by size", "Boyuta göre sırala")).forEachIndexed { i, l ->
                            DropdownMenuItem({ Text(l, color = if (sort == i) d.accent else d.text) }, { sort = i; menu = false }, leadingIcon = { PIcon("sort", if (sort == i) d.accent else d.sub, 18.dp) })
                        }
                        DropdownMenuItem({ Text(tr("Paste", "Yapıştır"), color = d.text) }, { pasteInto(p.dir); rev++; menu = false }, leadingIcon = { PIcon("paste", d.text, 18.dp) })
                        DropdownMenuItem({ Text(tr("Refresh", "Yenile"), color = d.text) }, { rev++; menu = false }, leadingIcon = { PIcon("refresh", d.text, 18.dp) })
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth >= 400.dp
                Row(Modifier.fillMaxSize()) {
                    if (wide) {
                        DolphinPlaces(c, root, p) { p.go(it) }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        DolphinView(left, c, root, icons, searching, hidden, sort, zoom, rev, active = !split || !onRight, onTouch = { onRight = false }) { rev++ }
                    }
                    if (split) {
                        Box(Modifier.width(1.dp).fillMaxHeight().background(c.line))
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DolphinView(right, c, root, icons, searching, hidden, sort, zoom, rev, active = onRight, onTouch = { onRight = true }) { rev++ }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            // the status bar: what is in the folder, the zoom, the free space
            val ctx = LocalContext.current
            val count by produceState(0 to 0, p.dir, hidden, rev) {
                value = withContext(Dispatchers.IO) { runCatching { val l = p.dir.listFiles()?.filter { hidden || !it.name.startsWith(".") }.orEmpty(); l.count { it.isDirectory } to l.count { !it.isDirectory } }.getOrDefault(0 to 0) }
            }
            val free = remember(root.path, rev) { runCatching { android.os.StatFs(root.path).availableBytes }.getOrDefault(0L) }
            Row(Modifier.fillMaxWidth().background(c.bar).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("${count.first} folders, ${count.second} files", "${count.first} klasör, ${count.second} dosya"),
                    color = d.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                PIcon("search", d.sub, 12.dp)
                DolphinZoom(zoom, d, c) { zoom = it }
                Text(tr("%s free", "%s boş").format(android.text.format.Formatter.formatShortFileSize(ctx, free)), color = d.sub, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

/** A flat toolbar button: the glyph alone, the distribution's blue behind it when it is on. */
@Composable
private fun DTool(icon: String, d: Distro, enabled: Boolean, rotate: Float = 0f, on: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(RoundedCornerShape(4.dp)).then(if (on) Modifier.background(d.accent.copy(alpha = .3f)) else Modifier).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { PIcon(icon, if (enabled) d.text else d.sub.copy(alpha = .4f), 18.dp, Modifier.rotate(rotate)) }
}

/** The Places panel: the usual folders, the trash, then the network and the phone's storage. */
@Composable
private fun DolphinPlaces(c: DolphinColors, root: File, p: DolphinPane, go: (File) -> Unit) {
    val d = c.d
    Column(Modifier.width(150.dp).fillMaxHeight().background(c.pane).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        @Composable fun Head(t: String) = Text(t, color = d.sub, fontSize = 11.sp, modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 3.dp))
        @Composable fun Place(key: String, label: String, on: Boolean, onClick: () -> Unit) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 1.dp).clip(RoundedCornerShape(3.dp)).then(if (on) Modifier.background(c.sel) else Modifier).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlatRemixIcon(key, 20.dp)
                Text(label, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Head(tr("Places", "Yerler"))
        Place("home", tr("Home", "Ev"), p.dir.path == root.path) { go(root) }
        listOf(
            Triple("desktop", tr("Desktop", "Masaüstü"), "Desktop"), Triple("documents", tr("Documents", "Belgeler"), Environment.DIRECTORY_DOCUMENTS),
            Triple("downloads", tr("Downloads", "İndirilenler"), Environment.DIRECTORY_DOWNLOADS), Triple("music", tr("Music", "Müzik"), Environment.DIRECTORY_MUSIC),
            Triple("pictures", tr("Pictures", "Resimler"), Environment.DIRECTORY_PICTURES), Triple("videos", tr("Videos", "Videolar"), Environment.DIRECTORY_MOVIES),
            Triple("dcim", "DCIM", Environment.DIRECTORY_DCIM),
        ).forEach { (k, l, n) -> val f = File(root, n); if (f.exists()) Place(k, l, p.dir.path == f.path) { go(f) } }
        Place("trash", tr("Trash", "Çöp"), false) { DesktopWindows.open("page:recycle", tr("Trash", "Çöp")) }
        Head(tr("Remote", "Uzak"))
        Place("network", tr("Network", "Ağ"), false) { DesktopWindows.open("localsend", "LocalSend") }
        // SFTP, SMB, FTP, WebDAV, VNC, cloud folders, Google Photos, Telegram (Files' Connect)
        Place("network", tr("Connect to Server", "Sunucuya Bağlan"), false) { DesktopWindows.open("page:connect", tr("Connect to Server", "Sunucuya Bağlan")) }
        Head(tr("Devices", "Aygıtlar"))
        Place("drive", tr("Internal storage", "Dahili depolama"), false) { go(root) }
    }
}

/** One folder: the path as parts, the search line when it is on, and the items as big icons or as rows. */
@Composable
private fun DolphinView(p: DolphinPane, c: DolphinColors, root: File, icons: Boolean, searching: Boolean, hidden: Boolean, sort: Int, zoom: Float, rev0: Int, active: Boolean, onTouch: () -> Unit, changed: () -> Unit) {
    val d = c.d
    val ctx = LocalContext.current
    var menuFor by remember { mutableStateOf<File?>(null) }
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
    val files by produceState(emptyList<File>(), p.dir, hidden, rev0, sort) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val all = (p.dir.listFiles()?.toList() ?: emptyList()).filter { hidden || !it.name.startsWith(".") }
                val by: Comparator<File> = when (sort) { 1 -> compareByDescending { it.lastModified() }; 2 -> compareByDescending { if (it.isDirectory) -1L else it.length() }; else -> compareBy { it.name.lowercase() } }
                all.sortedWith(compareBy<File> { !it.isDirectory }.then(by))
            }.getOrDefault(emptyList())
        }
    }
    val found by rememberTreeSearch(p.dir, p.query, hidden)
    val shown = if (p.query.isBlank()) files else (found ?: files.filter { it.name.contains(p.query.trim(), ignoreCase = true) })
    fun selFile() = files.firstOrNull { it.path == p.sel }
    val keys = Modifier.focusRequester(fr).focusable().fileKeys(
        copy = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = false } },
        cut = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = true } },
        paste = { pasteInto(p.dir); changed() },
        delete = { selFile()?.let { menuFor = it } },
        rename = { selFile()?.let { menuFor = it } },
        open = { selFile()?.let { open(it) } },
        back = { p.goBack() },
    )
    LaunchedEffect(active) { if (active) runCatching { fr.requestFocus() } }
    FileMenu(menuFor, p.dir, { menuFor = null }, { open(it) }) { changed(); if (it != null) p.sel = it }
    Column(Modifier.fillMaxSize().then(keys)) {
        // the path, each part a button, like Dolphin's location bar
        val crumbs = remember(p.dir) {
            val l = ArrayList<File>(); var f: File? = p.dir
            while (f != null && f.path.length >= root.path.length) { l.add(0, f); if (f.path == root.path) break; f = f.parentFile }
            l
        }
        Row(
            Modifier.fillMaxWidth().background(if (active) c.view else c.view.copy(alpha = .7f)).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            crumbs.forEachIndexed { i, f ->
                if (i > 0) PIcon("chevron", d.sub, 10.dp)
                Text(
                    if (i == 0) tr("Home", "Ev") else f.name, color = if (i == crumbs.lastIndex) d.text else d.sub, fontSize = 12.sp, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(3.dp)).clickable { onTouch(); p.go(f) }.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
        if (searching) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp).border(1.dp, d.accent, RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", d.sub, 14.dp)
                Box(Modifier.weight(1f).padding(start = 6.dp)) {
                    BasicTextField(p.query, { p.query = it }, singleLine = true, textStyle = TextStyle(color = d.text, fontSize = 12.sp), cursorBrush = SolidColor(d.accent), modifier = Modifier.fillMaxWidth())
                    if (p.query.isEmpty()) Text(tr("Search…", "Ara…"), color = d.sub, fontSize = 12.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        val cell = (48 + 56 * zoom).dp
        if (icons) LazyVerticalGrid(GridCells.Adaptive(cell + 22.dp), Modifier.weight(1f).fillMaxWidth().padding(4.dp)) {
            items(shown, key = { it.path }) { f ->
                Column(
                    Modifier.padding(3.dp).clip(RoundedCornerShape(4.dp)).then(if (f.path == p.sel) Modifier.background(c.sel).border(1.dp, d.accent.copy(alpha = .7f), RoundedCornerShape(4.dp)) else Modifier)
                        .fileRow({ onTouch(); runCatching { fr.requestFocus() }; p.sel = f.path }, { onTouch(); p.sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DolphinPicture(f, cell, d)
                    Text(f.name, color = d.text, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 13.sp, modifier = Modifier.padding(top = 3.dp))
                }
            }
        } else LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp)) {
            items(shown, key = { it.path }) { f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).then(if (f.path == p.sel) Modifier.background(c.sel) else Modifier)
                        .fileRow({ onTouch(); runCatching { fr.requestFocus() }; p.sel = f.path }, { onTouch(); p.sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DolphinPicture(f, (20 + 16 * zoom).dp, d)
                    Text(f.name, color = d.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Text(if (f.isDirectory) "" else android.text.format.Formatter.formatShortFileSize(ctx, f.length()), color = d.sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                    Text(com.umutk.pulse.features.exDate(f.lastModified(), com.umutk.pulse.features.FilesPrefs.dateFmt), color = d.sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
    }
}

/** A folder's Flat Remix picture, or a file's own picture (photo, video, song), or the picture of its kind. */
@Composable
private fun DolphinPicture(f: File, size: androidx.compose.ui.unit.Dp, d: Distro) {
    if (f.isDirectory) { FlatRemixIcon(folderKey(f), size); return }
    val thumb = com.umutk.pulse.features.exThumb(f) ?: com.umutk.pulse.features.exPreview(f)
    if (thumb != null) Image(thumb, null, Modifier.size(size).clip(RoundedCornerShape(3.dp)), contentScale = ContentScale.Crop)
    else Box(Modifier.size(size), contentAlignment = Alignment.Center) { PIcon(com.umutk.pulse.features.fileTypeKey(f), d.accent, size * .7f) }
}

/** The zoom of the status bar: a thin line with a knob, dragged or tapped. */
@Composable
private fun DolphinZoom(v: Float, d: Distro, c: DolphinColors, set: (Float) -> Unit) {
    var w by remember { mutableFloatStateOf(1f) }
    Box(
        Modifier.padding(horizontal = 8.dp).width(80.dp).height(20.dp)
            .onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f) }
            .pointerTap { x -> set((x / w).coerceIn(0f, 1f)) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.line))
        Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(3.dp).clip(RoundedCornerShape(2.dp)).background(d.accent))
        Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)), contentAlignment = Alignment.CenterEnd) { Box(Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(d.text)) }
    }
}

private fun Modifier.pointerTap(f: (Float) -> Unit): Modifier = this.pointerInput(Unit) {
    detectTapGestures { f(it.x) }
}.pointerInput(Unit) {
    detectHorizontalDragGestures { ch, _ -> f(ch.position.x) }
}
