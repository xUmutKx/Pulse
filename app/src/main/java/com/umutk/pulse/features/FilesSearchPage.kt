package com.umutk.pulse.features

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.delay
import java.io.File

/**
 * The search page of Files: one field at the very top, the names of the whole phone searched while typing (see [FileSearch.stream]: the results come in as they are found,
 * each new letter cancels the search before it), and under an empty field the searches typed before. A tap on a result opens the file or the folder ([onOpen]).
 */
@Composable
fun FilesSearchPage(root: File, showHidden: Boolean, onOpen: (File) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<File>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf(FileSearch.history(ctx)) }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    val focus = remember { FocusRequester() }
    BackHandler { if (picked.isNotEmpty()) picked = emptySet() else onClose() }
    LaunchedEffect(Unit) { delay(150); runCatching { focus.requestFocus() } }
    LaunchedEffect(query, showHidden) {
        val q = query.trim()
        if (q.length < 2) { results = null; busy = false; return@LaunchedEffect }
        // a moment after the last key; a new key restarts this effect, which cancels the search running for the old text
        delay(250)
        busy = true; results = null
        FileSearch.stream(ctx, root, q, showHidden).collect { results = it.files; if (it.done) busy = false }
        busy = false
    }
    LaunchedEffect(query) { picked = emptySet() }
    fun open(f: File) { FileSearch.remember(ctx, query); history = FileSearch.history(ctx); onOpen(f) }
    val bg = if (T.material && T.dark) androidx.compose.ui.graphics.Color.Black else T.bg
    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        val shownHits = results.orEmpty().filterNot { FilesLock.hiddenFromSearch(it) }
        if (picked.isNotEmpty()) SearchSelectBar(picked.size, shownHits.size, { picked = emptySet() }, { picked = shownHits.map { it.path }.toSet() }) {
            val pick = shownHits.filter { it.path in picked }; val kept = FilesKeep.blocked(pick)
            val n = searchTrash(ctx, pick); results = results?.filterNot { it.path in picked && it !in kept }; picked = emptySet()
            android.widget.Toast.makeText(ctx, tr("$n moved to the bin", "$n öğe geri dönüşüme taşındı") + if (kept.isNotEmpty()) "  ·  " + FilesKeep.note(kept.size) else "", android.widget.Toast.LENGTH_SHORT).show()
        } else Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { PIcon("back", T.text, 22.dp) }
            BasicTextField(
                query, { query = it }, singleLine = true, textStyle = TextStyle(color = T.text, fontSize = 16.sp), cursorBrush = SolidColor(T.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { FileSearch.remember(ctx, query); history = FileSearch.history(ctx) }),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(if (T.material) 22.dp else 0.dp)).background(T.panel).padding(horizontal = 16.dp, vertical = 12.dp).focusRequester(focus),
                decorationBox = { inner -> Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("search", T.sub, 18.dp); Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { if (query.isEmpty()) Text(tr("Search the whole phone", "Tüm telefonda ara"), color = T.sub, fontSize = 16.sp, maxLines = 1); inner() }
                } },
            )
            if (query.isNotEmpty()) Box(Modifier.size(40.dp).clickable { query = "" }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 20.dp) }
        }
        // a thin line while the search is still walking; the results found so far are already listed under it
        Box(Modifier.fillMaxWidth().height(3.dp)) { if (busy) com.umutk.pulse.Busy(modifier = Modifier.fillMaxWidth()) }
        val r = results
        when {
            query.trim().length < 2 -> LazyColumn(Modifier.fillMaxSize()) {
                if (history.isNotEmpty()) item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("History", "Geçmiş"), color = T.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        PIcon("delete", T.sub, 18.dp, Modifier.clickable { FileSearch.forget(ctx); history = emptyList() })
                    }
                }
                items(history.distinct(), key = { it }) { h ->
                    Row(Modifier.fillMaxWidth().clickable { query = h }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("history", T.sub, 20.dp); Spacer(Modifier.width(14.dp))
                        Text(h, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Box(Modifier.size(36.dp).clickable { FileSearch.forget(ctx, h); history = FileSearch.history(ctx) }, contentAlignment = Alignment.Center) { PIcon("close", T.sub, 16.dp) }
                    }
                }
            }
            r.isNullOrEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Text(if (busy || r == null) tr("Searching…", "Aranıyor…") else tr("Nothing found", "Bulunamadı"), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 24.dp))
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(r.filterNot { FilesLock.hiddenFromSearch(it) }, key = { it.path }) { f -> SearchHitRow(f, root, { if (picked.isNotEmpty()) picked = if (f.path in picked) picked - f.path else picked + f.path else open(f) }, onLong = { picked = if (f.path in picked) picked - f.path else picked + f.path }, picked = f.path in picked) }
            }
        }
    }
}

/** The folder a search result lies in, from the storage root ("Internal storage › DCIM › Camera"); a long path keeps its last folders. */
internal fun searchHitPlace(f: File, root: File): String {
    val top = android.os.Environment.getExternalStorageDirectory().path
    val parent = f.parentFile?.path ?: return "/"
    val rel = if (parent == top || parent.startsWith("$top/")) parent.removePrefix(top) else parent
    val parts = rel.split('/').filter { it.isNotEmpty() }
    val head = if (parent == top || parent.startsWith("$top/")) tr("Internal storage", "Dahili depolama") else ""
    val all = (listOfNotNull(head.ifEmpty { null }) + parts)
    var shown = all.joinToString(" › ")
    var drop = 1
    while (shown.length > 48 && drop < all.size - 1) { shown = "… › " + all.drop(drop).joinToString(" › "); drop++ }
    return shown.ifEmpty { "/" }
}

/** One search result: the file's picture (or its type mark), its name, and the folder it lies in on one line; [onFolder] adds a button that opens that folder. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun SearchHitRow(f: File, root: File, onOpen: () -> Unit, onFolder: (() -> Unit)? = null, onLong: (() -> Unit)? = null, picked: Boolean = false) {
    Row(Modifier.fillMaxWidth().background(if (picked) T.accent.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent).combinedClickable(onLongClick = onLong, onClick = onOpen).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        val shape = RoundedCornerShape(if (T.material) 8.dp else 0.dp)
        Box(Modifier.size(44.dp).clip(shape).background(T.panel), contentAlignment = Alignment.Center) {
            val isDir = remember(f.path) { f.isDirectory }
            val th = if (isDir) null else exThumb(f)
            when {
                th != null -> androidx.compose.foundation.Image(th, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                isDir -> Box { PIcon("folder", T.accent, 26.dp); LockBadge(f, 13.dp, Modifier.align(Alignment.BottomEnd)) }
                else -> FileTypeBadge(f, size = 30.dp)
            }
            if (picked) Box(Modifier.fillMaxSize().background(T.accent.copy(alpha = .55f)), contentAlignment = Alignment.Center) { PIcon("check", androidx.compose.ui.graphics.Color.White, 24.dp) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(f.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(searchHitPlace(f, root), color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onFolder != null) Box(Modifier.size(40.dp).clickable(onClick = onFolder), contentAlignment = Alignment.Center) { PIcon("openFolder", T.sub, 20.dp) }
    }
}

/** The top bar while results are picked: close, how many, select all, delete (to the bin, so it can be restored). */
@Composable
internal fun SearchSelectBar(count: Int, total: Int, onClear: () -> Unit, onAll: () -> Unit, onClip: ((Boolean) -> Unit)? = null, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clickable(onClick = onClear), contentAlignment = Alignment.Center) { PIcon("close", T.text, 22.dp) }
        Text("$count", color = T.text, fontSize = 17.sp, modifier = Modifier.weight(1f).padding(start = 6.dp))
        if (count < total) Box(Modifier.size(44.dp).clickable(onClick = onAll), contentAlignment = Alignment.Center) { PIcon("selectAll", T.text, 22.dp) }
        // cut or copy straight from the results, then paste in any folder
        if (onClip != null) {
            Box(Modifier.size(44.dp).clickable { onClip(true) }, contentAlignment = Alignment.Center) { PIcon("cut", T.text, 22.dp) }
            Box(Modifier.size(44.dp).clickable { onClip(false) }, contentAlignment = Alignment.Center) { PIcon("copy", T.text, 22.dp) }
        }
        Box(Modifier.size(44.dp).clickable(onClick = onDelete), contentAlignment = Alignment.Center) { PIcon("delete", androidx.compose.ui.graphics.Color(0xFFE5484D), 22.dp) }
    }
}

/** Sends the picked results to the bin; returns how many went. */
internal fun searchTrash(ctx: android.content.Context, files: List<File>): Int {
    // locked items stay (RecycleBin.trash refuses them too)
    val kept = FilesKeep.blocked(files)
    val n = files.filter { it !in kept }.count { RecycleBin.trash(it) }
    runCatching { android.media.MediaScannerConnection.scanFile(ctx, files.map { it.absolutePath }.toTypedArray(), null, null) }
    return n
}
