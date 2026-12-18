package com.umutk.pulse.extras.launcher

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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

/** Nemo's Mint-Y-Dark colours: the view, the side bar a shade darker, the tool bar and the status bar. */
private object NemoC {
    val view = Color(0xFF2B2B2B)
    val side = Color(0xFF323232)
    val bar = Color(0xFF383838)
    val line = Color(0xFF202020)
    val crumb = Color(0xFF444444)
    val sel = Color(0xFF35A854)
    val stripe = Color(0xFF2F2F2F)
}

/** A folder's Mint-Y picture by its name (Home, Desktop, Documents ... have their own). */
private fun nemoFolderKey(f: File, root: File): String = if (f.path == root.path) "home" else when (f.name.lowercase()) {
    "desktop" -> "desktop"; "documents" -> "documents"; "download", "downloads" -> "downloads"; "music" -> "music"
    "pictures" -> "pictures"; "movies", "videos" -> "videos"; "dcim" -> "dcim"; "public" -> "public"; "templates" -> "templates"; else -> "folder"
}

/** A file's Mint-Y mime picture. */
private fun nemoMimeKey(f: File): String = when (f.extension.lowercase()) {
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "svg" -> "mime_image"
    "mp4", "mkv", "webm", "avi", "mov", "3gp" -> "mime_video"
    "mp3", "flac", "ogg", "opus", "m4a", "wav", "aac" -> "mime_audio"
    "pdf" -> "mime_pdf"
    "zip", "rar", "7z", "tar", "gz", "xz", "bz2", "zst" -> "mime_archive"
    "apk", "sh", "exe", "jar", "deb", "appimage", "bin" -> "mime_exec"
    "doc", "docx", "odt", "rtf", "xls", "xlsx", "ods", "ppt", "pptx", "odp", "csv" -> "mime_doc"
    else -> "mime_text"
}

private fun nemoType(f: File): String = if (f.isDirectory) tr("Folder", "Klasör") else when (nemoMimeKey(f)) {
    "mime_image" -> tr("Image", "Resim"); "mime_video" -> tr("Video", "Video"); "mime_audio" -> tr("Audio", "Ses"); "mime_pdf" -> "PDF"
    "mime_archive" -> tr("Archive", "Arşiv"); "mime_exec" -> tr("Program", "Program"); "mime_doc" -> tr("Document", "Belge")
    else -> f.extension.uppercase().ifEmpty { tr("File", "Dosya") }
}

@Composable
private fun NemoPicture(f: File, root: File, size: Dp) {
    if (f.isDirectory) { MintIcon(nemoFolderKey(f, root), size); return }
    val thumb = com.umutk.pulse.features.exThumb(f) ?: com.umutk.pulse.features.exPreview(f)
    if (thumb != null) Image(thumb, null, Modifier.size(size).clip(RoundedCornerShape(3.dp)), contentScale = ContentScale.Crop)
    else MintIcon(nemoMimeKey(f), size)
}

/**
 * Linux Mint's Nemo, Mint-Y-Dark: the tool bar (back, forward, up, the path as linked buttons with the home picture first, search, the icon / list views),
 * the side bar (My Computer, Devices with the disk's fill, Network), the folder as big Mint-Y icons or as a list with Name, Size, Type and Date Modified,
 * and the status bar ("12 items, Free space: 40.2 GB", the side bar switch, the zoom). On a narrow window the side bar slides over the view.
 */
@Composable
fun MintNemo() {
    val ctx = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var dir by remember { mutableStateOf(MintSession.nemoGo ?: root) }
    val back = remember { mutableStateListOf<File>() }
    val fwd = remember { mutableStateListOf<File>() }
    var sel by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var icons by remember { mutableStateOf(true) }
    var zoom by remember { mutableIntStateOf(1) }
    var sideOpen by remember { mutableStateOf<Boolean?>(null) }
    var rev by remember { mutableIntStateOf(0) }
    var menuFor by remember { mutableStateOf<File?>(null) }
    val fr = remember { FocusRequester() }
    fun go(d: File) { if (d.path != dir.path) { back.add(dir); fwd.clear(); dir = d; sel = null; query = ""; searching = false } }
    // a place picked in the menu while Nemo is open
    LaunchedEffect(MintSession.nemoGo) { MintSession.nemoGo?.let { go(it); MintSession.nemoGo = null } }
    fun open(f: File) {
        when {
            f.isDirectory -> go(f)
            com.umutk.pulse.features.isArchiveFile(f) -> {
                com.umutk.pulse.features.ExNav.lastHere = f.parentFile?.path ?: com.umutk.pulse.features.ExNav.lastHere
                com.umutk.pulse.files.home.FilesHomeNav.pendingFile = f
                DesktopWindows.open("page:filestabs", f.name)
            }
            opensInWindow(f) -> DesktopWindows.open("view:" + f.path, f.name)
            else -> com.umutk.pulse.features.exHandOver(ctx, f, false)
        }
    }
    val files by produceState(emptyList<File>(), dir, rev) {
        value = withContext(Dispatchers.IO) {
            runCatching { (dir.listFiles()?.toList() ?: emptyList()).filter { !it.name.startsWith(".") }.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }) }.getOrDefault(emptyList())
        }
    }
    val found by rememberTreeSearch(dir, query, false)
    val shown = if (query.isBlank()) files else (found ?: files.filter { it.name.contains(query.trim(), true) })
    val free = remember(dir, rev) { runCatching { StatFs(root.path).let { it.availableBytes to it.totalBytes } }.getOrDefault(0L to 1L) }
    fun selFile() = files.firstOrNull { it.path == sel }
    FileMenu(menuFor, dir, { menuFor = null }, { open(it) }) { rev++; if (it != null) sel = it }
    BoxWithConstraints(Modifier.fillMaxSize().background(NemoC.view).focusRequester(fr).focusable().fileKeys(
        copy = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = false } },
        cut = { selFile()?.let { FileClip.files = listOf(it); FileClip.cut = true } },
        paste = { pasteInto(dir); rev++ },
        delete = { selFile()?.let { menuFor = it } },
        rename = { selFile()?.let { menuFor = it } },
        open = { selFile()?.let { open(it) } },
        back = { if (back.isNotEmpty()) { fwd.add(dir); dir = back.removeAt(back.lastIndex); sel = null } },
    )) {
        val wide = maxWidth >= 560.dp
        val side = sideOpen ?: wide
        Column(Modifier.fillMaxSize()) {
            // the tool bar
            Row(Modifier.fillMaxWidth().background(NemoC.bar).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                NemoTool("back", back.isNotEmpty()) { fwd.add(dir); dir = back.removeAt(back.lastIndex); sel = null }
                NemoTool("back", fwd.isNotEmpty(), 180f) { back.add(dir); dir = fwd.removeAt(fwd.lastIndex); sel = null }
                NemoTool("back", dir.path != root.path, 90f) { dir.parentFile?.let { go(it) } }
                if (wide) { NemoTool("refresh", true) { rev++ }; NemoTool("home", dir.path != root.path) { go(root) } }
                Spacer(Modifier.width(4.dp))
                // the path bar: linked buttons, the home picture for Home
                val crumbs = remember(dir) {
                    val l = ArrayList<File>(); var f: File? = dir
                    while (f != null && f.path.length >= root.path.length) { l.add(0, f); if (f.path == root.path) break; f = f.parentFile }
                    l
                }
                if (searching) Row(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFF262626)).border(1.dp, NemoC.sel, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", Color(0xFFA8A8A8), 14.dp)
                    Box(Modifier.weight(1f).padding(start = 6.dp)) {
                        if (query.isEmpty()) Text(tr("Search for files...", "Dosya ara..."), color = Color(0xFFA8A8A8), fontSize = 13.sp)
                        BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(color = MintY.text, fontSize = 13.sp), cursorBrush = SolidColor(NemoC.sel), modifier = Modifier.fillMaxWidth())
                    }
                } else Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).clip(RoundedCornerShape(4.dp)).border(1.dp, NemoC.line, RoundedCornerShape(4.dp))) {
                    crumbs.forEachIndexed { i, f ->
                        val last = i == crumbs.lastIndex
                        if (i > 0) Box(Modifier.width(1.dp).height(30.dp).background(NemoC.line))
                        Row(Modifier.height(30.dp).background(if (last) Color(0xFF505050) else NemoC.crumb).clickable { go(f) }.padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (i == 0) { MintIcon("home", 16.dp); Spacer(Modifier.width(5.dp)) }
                            Text(if (i == 0) tr("Home", "Ev") else f.name, color = MintY.text, fontSize = 13.sp, maxLines = 1, fontWeight = if (last) FontWeight.SemiBold else null)
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                NemoTool(if (searching) "close" else "search", true, on = searching) { searching = !searching; if (!searching) query = "" }
                NemoTool("apps", true, on = icons) { icons = true }
                NemoTool("details", true, on = !icons) { icons = false }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(NemoC.line))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Row(Modifier.fillMaxSize()) {
                    if (side && wide) { NemoSide(root, dir, free) { go(it) }; Box(Modifier.width(1.dp).fillMaxHeight().background(NemoC.line)) }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (shown.isEmpty()) Text(if (query.isBlank()) tr("This folder is empty", "Bu klasör boş") else tr("No files found", "Dosya bulunamadı"),
                            color = Color(0xFF8A8A8A), fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
                        if (icons) {
                            val cell = when (zoom) { 0 -> 48.dp; 1 -> 64.dp; else -> 96.dp }
                            LazyVerticalGrid(GridCells.Adaptive(cell + 34.dp), Modifier.fillMaxSize().padding(6.dp)) {
                                items(shown, key = { it.path }) { f ->
                                    val on = f.path == sel
                                    Column(Modifier.padding(3.dp).fileRow({ runCatching { fr.requestFocus() }; sel = f.path }, { sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.clip(RoundedCornerShape(4.dp)).background(if (on) Color(0x33FFFFFF) else Color.Transparent).padding(3.dp)) { NemoPicture(f, root, cell) }
                                        Text(f.name, color = if (on) Color.White else MintY.text, fontSize = 12.sp, maxLines = if (on) 4 else 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                                            lineHeight = 14.sp, modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(3.dp)).background(if (on) NemoC.sel else Color.Transparent).padding(horizontal = 4.dp, vertical = 1.dp))
                                    }
                                }
                            }
                        } else Column(Modifier.fillMaxSize()) {
                            // the list view's column heads
                            Row(Modifier.fillMaxWidth().background(NemoC.bar).padding(horizontal = 8.dp, vertical = 5.dp)) {
                                Text(tr("Name", "Ad"), color = MintY.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Text(tr("Size", "Boyut"), color = MintY.text, fontSize = 12.sp, modifier = Modifier.width(72.dp), textAlign = TextAlign.End)
                                if (wide) Text(tr("Type", "Tür"), color = MintY.text, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp).width(80.dp))
                                Text(tr("Date Modified", "Değiştirilme"), color = MintY.text, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp).width(if (wide) 130.dp else 92.dp))
                            }
                            val row = when (zoom) { 0 -> 16.dp; 1 -> 22.dp; else -> 32.dp }
                            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                                itemsIndexed(shown, key = { _, f -> f.path }) { i, f ->
                                    val on = f.path == sel
                                    Row(Modifier.fillMaxWidth().background(if (on) NemoC.sel else if (i % 2 == 1) NemoC.stripe else Color.Transparent)
                                        .fileRow({ runCatching { fr.requestFocus() }; sel = f.path }, { sel = f.path; menuFor = f }, onDouble = { open(f) }).padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        NemoPicture(f, root, row)
                                        Text(f.name, color = if (on) Color.White else MintY.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                        val sub = if (on) Color.White else Color(0xFFB8B8B8)
                                        Text(if (f.isDirectory) (f.list()?.count { !it.startsWith(".") }?.let { tr("$it items", "$it öğe") } ?: "") else android.text.format.Formatter.formatShortFileSize(ctx, f.length()),
                                            color = sub, fontSize = 11.sp, maxLines = 1, modifier = Modifier.width(72.dp), textAlign = TextAlign.End)
                                        if (wide) Text(nemoType(f), color = sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp).width(80.dp))
                                        Text(com.umutk.pulse.features.exDate(f.lastModified(), com.umutk.pulse.features.FilesPrefs.dateFmt), color = sub, fontSize = 11.sp, maxLines = 1,
                                            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp).width(if (wide) 130.dp else 92.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                // a narrow window: the side bar over the view, a tap beside it closes it
                if (side && !wide) Row(Modifier.fillMaxSize()) {
                    NemoSide(root, dir, free) { go(it); sideOpen = false }
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0x66000000)).clickable { sideOpen = false })
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(NemoC.line))
            // the status bar
            Row(Modifier.fillMaxWidth().background(NemoC.bar).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                NemoTool("menu", true, on = side) { sideOpen = !side }
                val s = selFile()
                val text = if (s != null) {
                    if (s.isDirectory) tr("\u201C${s.name}\u201D selected", "\u201C${s.name}\u201D seçildi")
                    else tr("\u201C${s.name}\u201D selected (${android.text.format.Formatter.formatShortFileSize(ctx, s.length())})", "\u201C${s.name}\u201D seçildi (${android.text.format.Formatter.formatShortFileSize(ctx, s.length())})")
                } else tr("${shown.size} items, Free space: ", "${shown.size} öğe, Boş alan: ") + android.text.format.Formatter.formatShortFileSize(ctx, free.first)
                Text(text, color = MintY.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                NemoZoom("−", zoom > 0) { zoom-- }
                Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((zoom + 1) / 3f).background(NemoC.sel))
                }
                NemoZoom("+", zoom < 2) { zoom++ }
            }
        }
    }
}

@Composable
private fun NemoZoom(sign: String, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(28.dp).clip(RoundedCornerShape(4.dp)).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(sign, color = if (enabled) MintY.text else Color(0xFF6A6A6A), fontSize = 16.sp)
    }
}

@Composable
private fun NemoTool(icon: String, enabled: Boolean, rotate: Float = 0f, on: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(4.dp)).background(if (on) Color(0xFF505050) else Color.Transparent).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        PIcon(icon, if (enabled) MintY.text else Color(0xFF6A6A6A), 17.dp, Modifier.rotate(rotate))
    }
}

/** Nemo's side bar: My Computer, Devices (the internal storage with its fill), Network. */
@Composable
private fun NemoSide(root: File, dir: File, free: Pair<Long, Long>, go: (File) -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.width(186.dp).fillMaxHeight().background(NemoC.side).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        @Composable fun Head(t: String) = Text(t, color = Color(0xFFA8A8A8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 3.dp))
        @Composable fun Place(key: String, label: String, on: Boolean, onClick: () -> Unit) {
            Row(Modifier.fillMaxWidth().background(if (on) NemoC.sel else Color.Transparent).clickable(onClick = onClick).padding(start = 20.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                MintIcon(key, 18.dp)
                Text(label, color = if (on) Color.White else MintY.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
            }
        }
        Head(tr("My Computer", "Bilgisayarım"))
        mintPlaces().filter { it.third.isDirectory }.forEach { (key, label, f) -> Place(key, label, f.path == dir.path) { go(f) } }
        Place("trash", tr("Trash", "Çöp"), false) { DesktopWindows.open("page:recycle", tr("Trash", "Çöp")) }
        Head(tr("Devices", "Aygıtlar"))
        Column(Modifier.fillMaxWidth().clickable { go(root) }.padding(start = 20.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MintIcon("drive", 18.dp)
                Text(tr("Internal storage", "Dahili depolama"), color = MintY.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
            // Nemo's fill bar under a disk
            val used = (1f - free.first.toFloat() / free.second.coerceAtLeast(1L)).coerceIn(0f, 1f)
            Box(Modifier.padding(start = 26.dp, top = 4.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF4A4A4A))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(used).background(if (used > .9f) Color(0xFFE0473C) else NemoC.sel))
            }
            Text(tr("${android.text.format.Formatter.formatShortFileSize(ctx, free.first)} free", "${android.text.format.Formatter.formatShortFileSize(ctx, free.first)} boş"),
                color = Color(0xFF8A8A8A), fontSize = 10.sp, modifier = Modifier.padding(start = 26.dp, top = 2.dp))
        }
        Head(tr("Network", "Ağ"))
        Place("network", tr("Network", "Ağ"), false) { DesktopWindows.open("localsend", "LocalSend") }
        // SFTP, SMB, FTP, WebDAV, VNC, cloud folders, Google Photos, Telegram (Files' Connect)
        Place("network", tr("Connect to Server", "Sunucuya Bağlan"), false) { DesktopWindows.open("page:connect", tr("Connect to Server", "Sunucuya Bağlan")) }
    }
}
