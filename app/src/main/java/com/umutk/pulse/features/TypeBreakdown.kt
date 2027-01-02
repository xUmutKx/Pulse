@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.umutk.pulse.features

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import com.umutk.pulse.WinAlert
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import com.umutk.pulse.PLoader
import com.umutk.pulse.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.util.PriorityQueue

internal const val TOP_PER_KIND = 100

enum class FileKind(val label: String, val exts: Set<String>) {
    IMAGES("Images", setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "svg", "raw", "dng")),
    VIDEO("Video", setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "flv", "wmv", "m4v", "ts")),
    AUDIO("Audio", setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma", "amr", "mid")),
    DOCUMENTS(
        "Documents",
        setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "ods", "odp", "rtf", "csv", "epub", "md"),
    ),
    ARCHIVES("Archives", setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz")),
    APPS("APK", setOf("apk", "apks", "xapk", "apkm", "aab")),
    OTHER("Other", emptySet()),
}

data class KindSummary(val kind: FileKind, val bytes: Long, val count: Int, val largest: List<LargeFile>)

internal val KindByExt: Map<String, FileKind> =
    FileKind.entries.flatMap { k -> k.exts.map { it to k } }.toMap()


internal class KindAcc {
    var bytes = 0L
    var count = 0
    val top = PriorityQueue<LargeFile>(TOP_PER_KIND, compareBy<LargeFile> { it.size })
}

@Composable
fun TypeBreakdownScreen(root: File, onBack: () -> Unit) {
    // a type tapped on the Files home page opens its list at once (one tap)
    // kept through a turn of the phone (the Files app is built again then: the open list went back to the overview)
    var selected by androidx.compose.runtime.saveable.rememberSaveable(root.path) { mutableStateOf<FileKind?>(when (com.umutk.pulse.files.home.FilesHomeNav.kind) {
        "images" -> FileKind.IMAGES; "videos" -> FileKind.VIDEO; "audio" -> FileKind.AUDIO; "docs" -> FileKind.DOCUMENTS; "archives" -> FileKind.ARCHIVES; "apk" -> FileKind.APPS; "other" -> FileKind.OTHER; else -> null
    }.also { com.umutk.pulse.files.home.FilesHomeNav.kind = null }) }
    // a list opened from the Files home goes straight back there; only a list opened from the overview goes back to the overview
    val openedDirect = androidx.compose.runtime.saveable.rememberSaveable(root.path) { selected != null }
    var pending by remember { mutableStateOf<LargeFile?>(null) }
    var note by remember { mutableStateOf("") }
    // a long press picks files; the bin at the top right deletes all the picked ones at once
    var sel by remember { mutableStateOf(setOf<String>()) }
    var askBulk by remember { mutableStateOf(false) }
    // the order of a list: size (biggest first), name, date (newest first) or the folder it lies in
    var sortBy by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    // picking for another app: a tap hands the file back instead of opening it
    val pick = LocalFilePick.current
    val pickMime = LocalPickMime.current
    val listState = rememberLazyListState()
    // a long press then a slide over the rows picks every row the finger passes
    // only a file's row can be picked: the kinds' rows (Videos, Pictures ...) and the headings are not files (a long press on the kinds picked "VIDEO" and the list went into picking mode)
    fun rowAt(y: Float): String? = (listState.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }?.key as? String)?.takeIf { selected != null && it.startsWith("/") }
    // what a swipe to the left and to the right does to a file (delete, open, pick or nothing)
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("pulse_types", 0)
    var swL by remember { mutableStateOf(prefs.getString("swL", "delete") ?: "delete") }
    var swR by remember { mutableStateOf(prefs.getString("swR", "delete") ?: "delete") }
    // the shared walk of the storage (see StorageScan): the same numbers as the folder tree, and no second scan
    val snap by StorageScan.snap.collectAsState()
    val scanned by StorageScan.scanned.collectAsState()
    LaunchedEffect(root) { StorageScan.ensure(root) }
    val summaries = snap?.takeIf { it.root == root.path }?.kinds

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (selected != null && !openedDirect) selected = null else onBack() }) {
                com.umutk.pulse.PIcon("back", T.text, 22.dp)
            }
            androidx.activity.compose.BackHandler(selected != null && !openedDirect) { selected = null }
            Column(Modifier.weight(1f)) {
                Text(selected?.let { kindLabel(it) } ?: com.umutk.pulse.tr("Storage by type", "Türe göre depolama"), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(root.path, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // the whole open list picked at once (a second tap clears it)
            if (selected != null) summaries?.firstOrNull { it.kind == selected }?.let { s ->
                val all = s.largest.map { it.file.path }.toSet()
                IconButton(onClick = { sel = if (all.isNotEmpty() && sel.containsAll(all)) sel - all else sel + all }) { com.umutk.pulse.PIcon("selectAll", if (all.isNotEmpty() && sel.containsAll(all)) T.accent else T.text, 22.dp) }
            }
            if (sel.isNotEmpty()) {
                Text("${sel.size}", color = T.sub, fontSize = 14.sp)
                IconButton(onClick = { askBulk = true }) { com.umutk.pulse.PIcon("delete", Color(0xFFC42B1C), 22.dp) }
                IconButton(onClick = { sel = emptySet() }) { com.umutk.pulse.PIcon("close", T.text, 22.dp) }
            }
            IconButton(onClick = { StorageScan.rescan(root) }) { com.umutk.pulse.PIcon("refresh", T.text, 22.dp) }
        }

        val data = summaries
        if (data == null) {
            // the same loading bar and count as the folder tree
            Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                com.umutk.pulse.Busy()
                Text(if (scanned < 0) com.umutk.pulse.tr("Reading the saved scan…", "Kayıtlı tarama okunuyor…") else com.umutk.pulse.tr("Measuring… $scanned files", "Ölçülüyor… $scanned dosya"), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            return@Column
        }

        val totalBytes = data.sumOf { it.bytes }
        val totalCount = data.sumOf { it.count }
        val open = selected
        val wide = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

        LazyColumn(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { pos -> rowAt(pos.y)?.let { k -> sel = sel + k } },
                    onDrag = { change, _ -> change.consume(); rowAt(change.position.y)?.let { k -> if (k !in sel) sel = sel + k } },
                )
            },
            state = listState, contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (note.isNotEmpty()) item { Text(note, color = Color(0xFFC42B1C), fontSize = 12.sp) }
            if (open == null) item {
                DonutChart(
                    slices = data.map { kindLabel(it.kind) to it.bytes },
                    modifier = Modifier.padding(vertical = 12.dp),
                    centerText = tbFormatBytes(totalBytes),
                    shades = accentShades(data.size),
                )
                Text(
                    "$totalCount " + com.umutk.pulse.tr("files", "dosya"),
                    color = T.sub,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    textAlign = TextAlign.Center,
                )
            }

            // a kind opens its own list, biggest file first, instead of unfolding under the kinds
            if (open == null) items(data.chunked(if (wide) 2 else 1), key = { it.first().kind.name }) { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { s -> KindCard(s, if (totalBytes > 0) s.bytes.toFloat() / totalBytes else 0f, Modifier.weight(1f)) { selected = s.kind } }
                    if (wide && pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            if (open != null) {
                val s = data.first { it.kind == open }
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(com.umutk.pulse.tr("Size", "Boyut"), com.umutk.pulse.tr("Name", "Ad"), com.umutk.pulse.tr("Date", "Tarih"), com.umutk.pulse.tr("Path", "Yol")).forEachIndexed { i, n ->
                            com.umutk.pulse.PChip(sortBy == i, n) { sortBy = i }
                        }
                    }
                }
                if (s.largest.isEmpty()) {
                    item { Text(com.umutk.pulse.tr("No files of this type", "Bu türde dosya yok"), color = T.sub, fontSize = 13.sp) }
                }
                val ordered = when (sortBy) {
                    1 -> s.largest.sortedBy { it.file.name.lowercase() }
                    2 -> s.largest.sortedByDescending { it.modified }
                    3 -> s.largest.sortedBy { it.file.path.lowercase() }
                    else -> s.largest.sortedByDescending { it.size }
                }
                val biggest = s.largest.maxOfOrNull { it.size } ?: 0L
                items(ordered, key = { it.file.path }) { f ->
                    // a tap opens the file in the viewer or app that handles it
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val picked = f.file.path in sel
                    val sc = androidx.compose.runtime.rememberCoroutineScope()
                    val off = remember(f.file.path) { androidx.compose.animation.core.Animatable(0f) }
                    var boxW by remember { mutableStateOf(1f) }
                    fun doAct(a: String) {
                        when (a) {
                            "delete" -> note = if (tbDelete(f.file)) { StorageScan.forget(f.file, f.size); "" } else com.umutk.pulse.tr("Could not delete ${f.file.name}", "${f.file.name} silinemedi")
                            "open" -> tbOpen(ctx, f.file)
                            "pick" -> sel = sel + f.file.path
                        }
                    }
                    Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).onSizeChanged { boxW = it.width.toFloat() }) {
                        // what the swipe will do shows behind the row, as an icon and a label on a colour
                        val act = if (off.value > 0f) swR else swL
                        if (off.value != 0f && act != "none") Row(
                            Modifier.matchParentSize().background(swipeColor(act)).padding(horizontal = 20.dp),
                            horizontalArrangement = if (off.value > 0f) Arrangement.Start else Arrangement.End, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(swipeIcon(act), null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(swipeLabel(act), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Row(
                            Modifier.fillMaxWidth().offset { androidx.compose.ui.unit.IntOffset(off.value.toInt(), 0) }
                                .background(if (picked) T.accent.copy(alpha = .18f).compositeOver(T.panel.compositeOver(T.bg)) else T.panel.compositeOver(T.bg))
                                .pointerInput(f.file.path, swL, swR) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val a = if (off.value > 0f) swR else swL
                                            val far = kotlin.math.abs(off.value) > boxW * .4f
                                            sc.launch { off.animateTo(0f, androidx.compose.animation.core.spring()) }
                                            if (far && a != "none") doAct(a)
                                        },
                                        onDragCancel = { sc.launch { off.animateTo(0f) } },
                                    ) { change, dx -> change.consume(); sc.launch { off.snapTo((off.value + dx).coerceIn(-boxW * .7f, boxW * .7f)) } }
                                }
                                .combinedClickable(
                                    onClick = { if (sel.isNotEmpty()) sel = if (picked) sel - f.file.path else sel + f.file.path else if (pick != null) { if (pickMatches(pickMime, f.file)) pick(f.file) } else tbOpen(ctx, f.file) },
                                    onLongClick = { sel = if (picked) sel - f.file.path else sel + f.file.path },
                                ).padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TbThumb(f.file, picked)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.file.name, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text((f.file.parentFile?.name.orEmpty()) + " · " + java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(java.util.Date(f.modified)),
                                    color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                // its size beside the biggest of this kind
                                ShareBar(if (biggest > 0) f.size.toFloat() / biggest else 0f, kindColor(s.kind), Modifier.padding(top = 6.dp))
                            }
                            Text(tbFormatBytes(f.size), color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
        }
    }
    if (askBulk) {
        val files = (summaries?.flatMap { it.largest }.orEmpty()).filter { it.file.path in sel }
        WinAlert(
            onDismissRequest = { askBulk = false },
            title = { Text(com.umutk.pulse.tr("Delete ${files.size} files?", "${files.size} dosya silinsin mi?")) },
            text = { Text(tbFormatBytes(files.sumOf { it.size }) + ". " + com.umutk.pulse.tr("This cannot be undone.", "Bu geri alınamaz.")) },
            confirmButton = {
                TextButton(onClick = {
                    askBulk = false
                    var failed = 0
                    files.forEach { f -> if (tbDelete(f.file)) StorageScan.forget(f.file, f.size) else failed++ }
                    note = if (failed > 0) com.umutk.pulse.tr("$failed could not be deleted", "$failed dosya silinemedi") else ""
                    sel = emptySet()
                }) { Text(com.umutk.pulse.tr("Delete", "Sil")) }
            },
            dismissButton = { TextButton(onClick = { askBulk = false }) { Text(com.umutk.pulse.tr("Cancel", "Vazgeç")) } },
        )
    }
    pending?.let { f ->
        WinAlert(
            onDismissRequest = { pending = null },
            title = { Text(com.umutk.pulse.tr("Delete this file?", "Bu dosya silinsin mi?")) },
            text = { Text("${f.file.name}, ${tbFormatBytes(f.size)}. " + com.umutk.pulse.tr("This cannot be undone.", "Bu geri alınamaz.")) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    note = if (tbDelete(f.file)) { StorageScan.forget(f.file, f.size); "" } else com.umutk.pulse.tr("Could not delete ${f.file.name}", "${f.file.name} silinemedi")
                }) { Text(com.umutk.pulse.tr("Delete", "Sil")) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(com.umutk.pulse.tr("Cancel", "Vazgeç")) } },
        )
    }
}

/** A small picture of a file: the picture itself, a frame of a video, else the sign of its kind; a tick when picked. */
internal fun swipeLabel(a: String) = when (a) { "delete" -> com.umutk.pulse.tr("Delete", "Sil"); "open" -> com.umutk.pulse.tr("Open", "Aç"); "pick" -> com.umutk.pulse.tr("Select", "Seç"); else -> com.umutk.pulse.tr("Nothing", "Hiçbir şey") }
private fun swipeIcon(a: String): androidx.compose.ui.graphics.vector.ImageVector = when (a) { "delete" -> Icons.Filled.Delete; "open" -> Icons.AutoMirrored.Filled.OpenInNew; else -> Icons.Filled.Check }
private fun swipeColor(a: String): Color = when (a) { "delete" -> Color(0xFFC42B1C); "open" -> Color(0xFF1E6FD9); else -> Color(0xFF2E7D32) }

@Composable
private fun TbThumb(f: File, picked: Boolean) {
    val ext = f.extension.lowercase()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the same previews as the Files list: a picture, a frame of a video, a cover, a PDF page, an app's own icon (also inside .apks / .xapk bundles)
    val bmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path) {
        value = when {
            com.umutk.pulse.features.canPreview(f) -> runCatching { com.umutk.pulse.features.Thumbs.load(ctx, f) }.getOrNull()
            ext in setOf("apks", "xapk", "apkm") -> withContext(Dispatchers.IO) { runCatching { bundleIcon(ctx, f) }.getOrNull() }
            else -> null
        }
    }
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(T.panel), contentAlignment = Alignment.Center) {
        val b = bmp
        val isApp = ext in FileKind.APPS.exts
        if (b != null) androidx.compose.foundation.Image(b, null, if (isApp) Modifier.size(40.dp) else Modifier.fillMaxSize(), contentScale = if (isApp) androidx.compose.ui.layout.ContentScale.Fit else androidx.compose.ui.layout.ContentScale.Crop)
        else com.umutk.pulse.PIcon(com.umutk.pulse.features.fileTypeKey(f), T.sub, 24.dp)
        if (picked) Box(Modifier.fillMaxSize().background(T.accent.copy(alpha = .72f)), contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon("check", Color.White, 26.dp) }
    }
}

/** The icon of an app bundle: icon.png of an .xapk, else the base APK of an .apks / .apkm copied out once and read like a plain APK. */
private fun bundleIcon(ctx: android.content.Context, f: File): androidx.compose.ui.graphics.ImageBitmap? {
    java.util.zip.ZipFile(f).use { z ->
        z.getEntry("icon.png")?.let { e -> z.getInputStream(e).use { i -> android.graphics.BitmapFactory.decodeStream(i) } }?.let { return it.asImageBitmap() }
        val base = z.getEntry("base.apk") ?: z.entries().asSequence().firstOrNull { it.name.endsWith(".apk") && !it.name.contains("split_config") && !it.name.contains("config.") } ?: return null
        val out = File(ctx.cacheDir, "bundle_icons").apply { mkdirs() }.let { File(it, "${f.path.hashCode()}_${f.lastModified()}.apk") }
        if (!out.exists()) z.getInputStream(base).use { i -> out.outputStream().use { o -> i.copyTo(o) } }
        return try {
            val pm = ctx.packageManager
            val ai = pm.getPackageArchiveInfo(out.path, 0)?.applicationInfo ?: return null
            ai.sourceDir = out.path; ai.publicSourceDir = out.path
            val d = ai.loadIcon(pm)
            android.graphics.Bitmap.createBitmap(144, 144, android.graphics.Bitmap.Config.ARGB_8888).also { bm -> val c = android.graphics.Canvas(bm); d.setBounds(0, 0, 144, 144); d.draw(c) }.asImageBitmap()
        } finally { out.delete() }
    }
}

/** Opens a file from the list like Files does: pictures, Office files and text in Pulse's own viewers, anything else through the system. */
private fun tbOpen(ctx: android.content.Context, f: File) {
    val e = f.extension.lowercase()
    when {
        e in com.umutk.pulse.IMG_EXTS -> com.umutk.pulse.imgOpen(ctx, f)
        e in com.umutk.pulse.OF_EXTS -> com.umutk.pulse.ofOpen(ctx, f)
        com.umutk.pulse.ofIsText(f) -> com.umutk.pulse.ofOpenText(ctx, f)
        else -> com.umutk.pulse.features.Downloads.openFile(ctx, f)
    }
}

private fun tbFormatBytes(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
    b >= 1L shl 10 -> "%.0f KB".format(b / 1024.0)
    else -> "$b B"
}

// one colour for every kind: the accent of the look (the system's, where the look follows it)
private fun kindColor(k: FileKind): Color = T.accent

/** Shades of the accent, so the ring's slices stay apart without colours of their own. */
private fun accentShades(n: Int): List<Color> = List(n) { i -> T.accent.copy(alpha = 1f - i * (.75f / maxOf(1, n - 1))) }

@Composable
private fun ShareBar(part: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = .18f))) {
        Box(Modifier.fillMaxWidth(part.coerceIn(0f, 1f)).height(4.dp).background(color))
    }
}

@Composable
private fun KindCard(s: KindSummary, share: Float, modifier: Modifier, onClick: () -> Unit) {
    val color = kindColor(s.kind)
    val icon = when (s.kind) { FileKind.IMAGES -> "image"; FileKind.VIDEO -> "video"; FileKind.AUDIO -> "speak"; FileKind.DOCUMENTS -> "document"; FileKind.ARCHIVES -> "archive"; FileKind.APPS -> "apkPackage"; FileKind.OTHER -> "newfile" }
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(T.panel).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = .2f)), contentAlignment = Alignment.Center) { com.umutk.pulse.PIcon(icon, color, 22.dp) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(kindLabel(s.kind), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${s.count} " + com.umutk.pulse.tr("files", "dosya"), color = T.sub, fontSize = 12.sp, maxLines = 1)
            }
            Text(tbFormatBytes(s.bytes), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        ShareBar(share, color, Modifier.padding(top = 10.dp))
    }
}

/** The name of a file kind in the language of the app. */
internal fun kindLabel(k: FileKind): String = when (k) {
    FileKind.IMAGES -> com.umutk.pulse.tr("Images", "Resimler"); FileKind.VIDEO -> com.umutk.pulse.tr("Video", "Videolar"); FileKind.AUDIO -> com.umutk.pulse.tr("Audio", "Ses")
    FileKind.DOCUMENTS -> com.umutk.pulse.tr("Documents", "Belgeler"); FileKind.ARCHIVES -> com.umutk.pulse.tr("Archives", "Arşivler"); FileKind.APPS -> "APK"
    FileKind.OTHER -> com.umutk.pulse.tr("Other", "Diğer")
}


/** Deletes a file; when the system refuses (a file another app made, a protected folder) root or Shizuku's shell removes it. */
private fun tbDelete(f: File): Boolean {
    if (f.delete() || !f.exists()) return true
    if (com.umutk.pulse.Shell.root == true || com.umutk.pulse.Shell.shizukuOk()) {
        runCatching { com.umutk.pulse.Shell.run("rm -f '" + f.path.replace("'", "'\\''") + "'") }
        return !f.exists()
    }
    return false
}
