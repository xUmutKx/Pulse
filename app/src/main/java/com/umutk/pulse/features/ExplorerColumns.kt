package com.umutk.pulse.features

import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.os.Environment
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull

/** What the columns keep while Files is open (a file opened and closed, a turn of the phone): the file picked in each folder, where each column was scrolled, and each column's own order.
 *  Cleared when Files is closed for good. */
internal object ExColState {
    val picked = HashMap<String, String>()
    val scroll = HashMap<String, Pair<Int, Int>>()
    val sorts = HashMap<String, Int>()
    val open = HashSet<String>()
    val filters = HashMap<String, String>()
    fun clear() { picked.clear(); scroll.clear(); open.clear() }
}

/** Lays a text on its side (read from the bottom up) for a folded column. */
private fun Modifier.sideways() = this.then(androidx.compose.ui.Modifier.layout { m, c ->
    val p = m.measure(androidx.compose.ui.unit.Constraints(maxWidth = if (c.hasBoundedHeight) c.maxHeight else 2000))
    layout(p.height, p.width) { p.placeWithLayer(p.height / 2 - p.width / 2, p.width / 2 - p.height / 2) { rotationZ = -90f } }
})

/**
 * Files on a wide screen (a tablet turned sideways): the page is not one list with an empty right side but columns, as in a file manager of a computer. At the left the usual places; then one column
 * for every folder on the way (the folder that was opened is marked in the column before it), the last column is the folder you are in; at the right the file that was picked, with its picture and
 * its details, or, with none picked, the folder's. A tap on a folder opens it (a new column), a tap on a file picks it, "Open" opens it. The list view (the old one) is one tap away.
 */
@Composable
internal fun ExColumnsPane(
    dir: File, top: File, showHidden: Boolean,
    onGo: (String) -> Unit, onOpen: (File) -> Unit, onList: () -> Unit, onMenu: () -> Unit,
    filter: String = "all", onFilter: () -> Unit = {},
    onSelect: (File) -> Unit = {}, onMore: () -> Unit = {}, onBack: () -> Unit = {}, onSearch: () -> Unit = {},
    sel: Set<String> = emptySet(), onToggle: (File) -> Unit = {},
    sort: Int = 0, refresh: Int = 0, selBar: (@Composable () -> Unit)? = null, setSel: (Set<String>) -> Unit = {},
    moreMenu: @Composable () -> Unit = {}, sortMenuUi: @Composable () -> Unit = {},
    fileMore: @Composable (File) -> Unit = {},
) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 900
    val ctx = LocalContext.current
    var pickedS by remember(dir.path) { mutableStateOf(ExColState.picked[dir.path]?.let { File(it) }?.takeIf { it.exists() }) }
    val picked: File? = pickedS?.takeIf { it.exists() }
    val pick: (File?) -> Unit = { v -> pickedS = v; if (v == null) ExColState.picked.remove(dir.path) else ExColState.picked[dir.path] = v.path }
    // the folders from the top to here, one column each
    val chain = remember(dir.path, top.path) {
        val out = ArrayList<File>()
        var d: File? = dir
        while (d != null) { out.add(0, d); if (d.path == top.path) break; d = d.parentFile }
        if (out.firstOrNull()?.path != top.path) out.add(0, top)
        out
    }
    val hs = rememberScrollState()
    LaunchedEffect(dir.path) { kotlinx.coroutines.delay(60); hs.animateScrollTo(hs.maxValue) }
    Column(Modifier.fillMaxSize()) {
        // the way to here, as one pill; each part opens that folder
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            // the places drawer and the search live in this row (no separate top row above it: the height is kept for the files)
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { onMenu() }, contentAlignment = Alignment.Center) { FilesIc(if (T.id in setOf("win95", "xp", "win7")) "openFolder" else "menu", T.text, 22.dp) }
            // back: up one folder, at the top back to the list view
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { onBack() }, contentAlignment = Alignment.Center) { FilesIc("back", T.text, 22.dp) }
            Row(Modifier.weight(1f).clip(RoundedCornerShape(if (T.id == "win95") 0.dp else if (T.material) 50.dp else 5.dp)).background(if (T.id == "win11") Look.accent.copy(alpha = .16f) else T.panel).horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                chain.forEachIndexed { i, f ->
                    val last = i == chain.lastIndex
                    Text(if (i == 0) tr("Internal storage", "Dahili depolama") else f.name, color = if (last) Look.accent else T.sub, fontSize = 13.sp, fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1, modifier = Modifier.clickable { onGo(f.path) })
                    if (!last) Text("  ›  ", color = T.sub, fontSize = 13.sp)
                }
            }
            // the picked files' buttons stand in this same row, beside the path (no separate row above)
            if (sel.isNotEmpty() && selBar != null) Box(Modifier.weight(1.6f).padding(horizontal = 6.dp)) { selBar() }
            // the filter and sort options, at the right as in the list view; lit while a filter is on
            val small = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp < 600
            val ic = if (small) 16.dp else 20.dp; val hit = if (small) 30.dp else 34.dp
            // the search lives in the bottom bar (no second one up here); the filter and sort menu opens under its own button
            Box {
                Box(Modifier.size(hit).clickable { onFilter() }, contentAlignment = Alignment.Center) { FilesIc("filter", if (filter != "all") Look.accent else T.text, ic) }
                sortMenuUi()
            }
            var viewMenu by remember { mutableStateOf(false) }
            Box {
                Box(Modifier.size(hit).clickable { viewMenu = true }, contentAlignment = Alignment.Center) { ExGlyph(androidx.compose.material.icons.Icons.Outlined.ViewColumn, "columns", T.text, ic) }
                androidx.compose.material3.DropdownMenu(viewMenu, { viewMenu = false }) {
                    androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Columns", "Sütunlar"), color = Look.accent) }, onClick = { viewMenu = false })
                    androidx.compose.material3.DropdownMenuItem(text = { Text(tr("List", "Liste")) }, onClick = { viewMenu = false; onList() })
                }
            }
            Box {
                Box(Modifier.size(hit).clickable { onMore() }, contentAlignment = Alignment.Center) { FilesIc("more", T.text, ic) }
                moreMenu()
            }
        }
        Row(Modifier.fillMaxSize()) {
            // the usual places (folded away on a phone on its side: the preview needs the room)
            if (!narrow) Column(Modifier.width(190.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 4.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val places = remember {
                    listOf(
                        Triple(tr("Internal storage", "Dahili depolama"), "storage", top),
                        Triple(tr("Downloads", "İndirilenler"), "download", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)),
                        Triple(tr("Documents", "Belgeler"), "document", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)),
                        Triple(tr("Pictures", "Resimler"), "image", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)),
                        Triple(tr("Music", "Müzik"), "music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)),
                        Triple(tr("Videos", "Videolar"), "video", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)),
                        Triple("DCIM", "image", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)),
                    )
                }
                places.forEach { (label, ic, f) ->
                    val on = dir.path == f.path || dir.path.startsWith(f.path + "/") && f.path != top.path
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.id == "win95") 0.dp else 5.dp)).background(if (on) T.text.copy(alpha = .08f) else androidx.compose.ui.graphics.Color.Transparent).clickable { onGo(f.path) }
                        .drawBehind { if (on) { val h = 16.dp.toPx(); drawRoundRect(Look.accent, androidx.compose.ui.geometry.Offset(0f, (size.height - h) / 2), androidx.compose.ui.geometry.Size(3.dp.toPx(), h), androidx.compose.ui.geometry.CornerRadius(1.5f.dp.toPx())) } }.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilesIc(ic, if (on) Look.accent else T.sub, 20.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(label, color = if (on) Look.accent else T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // the columns
            Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(hs)) {
                chain.forEachIndexed { i, folder ->
                    val next = chain.getOrNull(i + 1)
                    // the folders further up than the one before this fold to a thin strip (their name on its side), so the open folder stays in the middle of the screen
                    // instead of the row running off to the left; a tap on a strip opens it out again. A new column only fades in (it no longer slid in from the side)
                    androidx.compose.runtime.key(folder.path) {
                        var unfold by remember { mutableStateOf(folder.path in ExColState.open) }
                        val folded = i < chain.lastIndex - 1 && !unfold
                        val enter = remember { androidx.compose.animation.core.Animatable(if (i < chain.lastIndex) 1f else 0f) }
                        LaunchedEffect(Unit) { enter.animateTo(1f, androidx.compose.animation.core.tween(140)) }
                        Box(Modifier.fillMaxHeight().graphicsLayer { alpha = enter.value }) {
                            if (folded) Column(Modifier.width(44.dp).fillMaxHeight().clickable { unfold = true; ExColState.open += folder.path }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                FilesIc("folder", Look.accent, 20.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(if (i == 0) tr("Internal storage", "Dahili depolama") else folder.name, color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.sideways())
                            }
                            else ExColumn(folder, showHidden, filter, sort = sort, refresh = refresh, setSel = setSel, mark = next?.path ?: picked?.path, last = i == chain.lastIndex,
                                onFolder = { if (sel.isNotEmpty()) onToggle(it) else onGo(it.path) }, onFile = { if (sel.isNotEmpty()) onToggle(it) else pick(it) }, onLong = onSelect, sel = sel, fileMore = fileMore,
                                onFold = if (i < chain.lastIndex - 1) ({ unfold = false; ExColState.open -= folder.path }) else null)
                        }
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(T.line.copy(alpha = .6f)))
                }
            }
            // the picked file, or the folder
            Column(Modifier.width(if (narrow) 240.dp else 300.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExDetails(ctx, picked ?: dir, onOpen)
            }
        }
    }
}

/** One column: the contents of [folder], folders first, then files; the row of [mark] is marked. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ExColumn(folder: File, showHidden: Boolean, filter: String, sort: Int = 0, refresh: Int = 0, setSel: (Set<String>) -> Unit = {}, mark: String?, last: Boolean, onFolder: (File) -> Unit, onFile: (File) -> Unit, onLong: (File) -> Unit = {}, sel: Set<String> = emptySet(), fileMore: @Composable (File) -> Unit = {}, onFold: (() -> Unit)? = null) {
    // each column has its own order (name, size, type; a second tap turns it round); with none picked it follows the page's
    var own by remember(folder.path) { mutableStateOf(ExColState.sorts[folder.path]) }
    var ownF by remember(folder.path) { mutableStateOf(ExColState.filters[folder.path]) }
    val fNow = ownF ?: filter
    val list by produceState<List<File>?>(null, folder.path, showHidden, fNow, sort, own, refresh) {
        value = withContext(Dispatchers.IO) {
            runCatching { folder.listFiles()?.filter { (showHidden || !it.name.startsWith(".")) && exFilterOk(it, fNow) }?.let { l ->
                when (val o = own) {
                    null -> exSort(l, sort)
                    in 6..7 -> { val by = compareBy<File> { !it.isDirectory }.thenBy { it.extension.lowercase() }.thenBy { it.name.lowercase() }; if (o == 7) l.sortedWith(compareBy<File> { !it.isDirectory }.then(compareByDescending<File> { it.extension.lowercase() }).thenBy { it.name.lowercase() }) else l.sortedWith(by) }
                    else -> exSort(l, o)
                }
            } }.getOrNull() ?: emptyList()
        }
    }
    val saved = remember(folder.path) { ExColState.scroll[folder.path] }
    val ls = androidx.compose.foundation.lazy.rememberLazyListState(saved?.first ?: 0, saved?.second ?: 0)
    LaunchedEffect(ls, folder.path) { androidx.compose.runtime.snapshotFlow { ls.firstVisibleItemIndex to ls.firstVisibleItemScrollOffset }.collect { if (list != null) ExColState.scroll[folder.path] = it } }
    val selRef = androidx.compose.runtime.rememberUpdatedState(sel); val setSelRef = androidx.compose.runtime.rememberUpdatedState(setSel); val listRef = androidx.compose.runtime.rememberUpdatedState(list)
    val smallScreen = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp < 600
    // as wide as its longest name (a fixed width left most of a column empty)
    val colW = ((list?.maxOfOrNull { it.name.length } ?: 14) * (if (smallScreen) 7.2f else 8f) + (if (smallScreen) 58f else 76f)).coerceIn(140f, 300f).dp
    Column(Modifier.width(colW).fillMaxHeight()) {
        // the column's own header: its order by name, size or type, and (further up the way) a fold
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            // the column's own order and type filter behind one icon (lit while this column differs from the page)
            var fm by remember { mutableStateOf(false) }
            Box {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(if (T.id == "win95") 0.dp else 6.dp)).clickable { fm = true }, contentAlignment = Alignment.Center) { FilesIc("filter", if (own != null || ownF != null) Look.accent else T.sub, 18.dp) }
                androidx.compose.material3.DropdownMenu(fm, { fm = false }) {
                    listOf(tr("Name", "Ad") to 0, tr("Size", "Boyut") to 2, tr("Date", "Tarih") to 4, tr("Type", "Tür") to 6).forEach { (label, base) ->
                        val on = own != null && own!! / 2 == base / 2
                        androidx.compose.material3.DropdownMenuItem(text = { Text(label + (if (!on) "" else if (own!! % 2 == 0) "  ↑" else "  ↓"), color = if (on) Look.accent else T.text) }, onClick = {
                            own = if (on) (if (own!! % 2 == 0) own!! + 1 else null) else base
                            own.let { if (it == null) ExColState.sorts.remove(folder.path) else ExColState.sorts[folder.path] = it }
                        })
                    }
                    listOf("all" to tr("All", "Hepsi"), "folders" to tr("Folders", "Klasörler"), "images" to tr("Images", "Resimler"), "videos" to tr("Videos", "Videolar"), "audio" to tr("Audio", "Ses"), "docs" to tr("Documents", "Belgeler"), "archives" to tr("Archives", "Arşivler"), "apks" to "APK").forEach { (id, label) ->
                        val on = fNow == id
                        androidx.compose.material3.DropdownMenuItem(text = { Text(label, color = if (on) Look.accent else T.text) }, onClick = {
                            fm = false
                            ownF = if (id == filter) null else id
                            ownF.let { if (it == null) ExColState.filters.remove(folder.path) else ExColState.filters[folder.path] = it }
                        })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (onFold != null) Box(Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).clickable { onFold() }, contentAlignment = Alignment.Center) { FilesIc("chevronRight", T.sub, 16.dp, Modifier.graphicsLayer { rotationZ = 180f }) }
        }
        val l = list
        if (l == null) Box(Modifier.fillMaxSize())
        else if (l.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Empty", "Boş"), color = T.sub, fontSize = 13.sp) }
        else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 6.dp).pointerInput(folder.path) {
            // hold on a row and drag: every row the finger passes is picked (the list scrolls at its edges)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var cancelled = false
                withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val c = ev.changes.firstOrNull { it.id == down.id }
                        if (c == null || !c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) { cancelled = true; break }
                    }
                }
                if (cancelled) return@awaitEachGesture
                fun idxAt(y: Float): Int = ls.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }?.index ?: -1
                val anchor = idxAt(down.position.y)
                if (anchor < 0) return@awaitEachGesture
                val base = selRef.value
                val items = listRef.value ?: return@awaitEachGesture
                setSelRef.value(base + items[anchor].path)
                down.consume()
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    if (!c.pressed) break
                    val y = c.position.y
                    val i = idxAt(y)
                    if (i >= 0) setSelRef.value(base + items.subList(minOf(i, anchor), maxOf(i, anchor) + 1).map { it.path })
                    val edge = 44.dp.toPx()
                    if (y < edge) ls.dispatchRawDelta(-16f) else if (y > size.height - edge) ls.dispatchRawDelta(16f)
                }
            }
        }, state = ls, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            items(l, key = { it.path }) { f ->
                val on = f.path == mark
                val picked = f.path in sel
                // a WinUI list row (Windows 11 File Explorer): small corners, a soft grey fill on the open one and the accent pill at its left edge
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(if (T.id == "win95") 0.dp else 5.dp)).background(if (picked) Look.accent.copy(alpha = .30f) else if (on) T.text.copy(alpha = if (last) .10f else .07f) else androidx.compose.ui.graphics.Color.Transparent)
                    .combinedClickable(onLongClick = { onLong(f) }) { if (f.isDirectory) onFolder(f) else onFile(f) }
                    .drawBehind { if (on && !picked) { val h = 16.dp.toPx(); drawRoundRect(Look.accent, androidx.compose.ui.geometry.Offset(0f, (size.height - h) / 2), androidx.compose.ui.geometry.Size(3.dp.toPx(), h), androidx.compose.ui.geometry.CornerRadius(1.5f.dp.toPx())) } }
                    .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // files show their own small picture (photo, video frame, PDF page, APK icon …) like the list does; a type icon when there is none
                    val th = if (!picked && f.isFile) exThumb(f) else null
                    val isz = if (smallScreen) 30.dp else 36.dp
                    Box(Modifier.size(isz)) {
                        if (th != null) androidx.compose.foundation.Image(th, null, Modifier.size(isz).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                        else Box(Modifier.size(isz), contentAlignment = Alignment.Center) { FilesIc(if (picked) "check" else if (f.isDirectory) "folder" else exKindIcon(f), if (f.isDirectory || picked) Look.accent else T.sub, if (smallScreen) 20.dp else 24.dp) }
                        // locked against deletion
                        KeepBadge(f, 12.dp, Modifier.align(Alignment.TopStart))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (f.isDirectory) (f.list()?.size ?: 0).let { tr("$it items", "$it öğe") } else exSize(f.length()) + "  " + exDate(f.lastModified(), 0), color = T.sub, fontSize = 11.sp, maxLines = 1)
                    }
                    // every row has its own ⋮ with the same menu as the list (hidden while picking: the bar above acts on the picks)
                    if (sel.isEmpty()) fileMore(f)
                }
            }
        }
    }
}

/** The right column: a picture of the picked file (when it is one), its title, size, dates and place, and the buttons. */
@Composable
private fun ExDetails(ctx: Context, f: File, onOpen: (File) -> Unit) {
    // the same picture the list shows (photos, videos, PDF and Office pages, APK icons, album art …), and a plain decode when list pictures are off
    val shared = if (f.isFile) exThumb(f) else null
    val decoded by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, f.path) {
        value = withContext(Dispatchers.IO) {
            val ext = f.extension.lowercase()
            if (f.isFile && ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp"))
                runCatching { android.graphics.BitmapFactory.decodeFile(f.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }.getOrNull()
            else if (f.isFile && ext == "pdf") runCatching {
                // the first page of a PDF, drawn on white
                android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    android.graphics.pdf.PdfRenderer(pfd).use { r -> r.openPage(0).use { pg ->
                        val w = 1000; val h = (w * pg.height / pg.width.coerceAtLeast(1)).coerceIn(1, 2600)
                        val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE)
                        pg.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); b.asImageBitmap()
                    } }
                }
            }.getOrNull()
            else null
        }
    }
    val thumb = decoded ?: shared
    if (thumb != null) androidx.compose.foundation.Image(thumb, f.name, Modifier.fillMaxWidth().heightIn(max = 520.dp).aspectRatio((thumb.width.toFloat() / thumb.height.coerceAtLeast(1)).coerceIn(.4f, 3f)).clip(RoundedCornerShape(12.dp)).background(T.panel), contentScale = ContentScale.Fit)
    else Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)).background(T.panel), contentAlignment = Alignment.Center) { FilesIc(if (f.isDirectory) "folder" else exKindIcon(f), Look.accent, 44.dp) }
    Text(f.name, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
    if (f.isFile) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Open", "Aç"), compact = true) { onOpen(f) }
            PButton(tr("Share", "Paylaş"), compact = true) { exShareMany(ctx, listOf(f)) }
        }
    }
    // a text file (txt, bat, log, json …): its first lines on black in white, as the editor shows them
    if (f.isFile && com.umutk.pulse.ofIsText(f)) {
        val head by produceState("", f.path) {
            value = withContext(Dispatchers.IO) { runCatching { f.bufferedReader().use { r -> r.lineSequence().take(28).joinToString("\n") { it.take(80) } } }.getOrDefault("") }
        }
        // dark looks: white on black as the editor shows it; the light Windows looks: a white Notepad page with a thin edge, square as theirs
        val pgBg = if (T.dark) androidx.compose.ui.graphics.Color.Black else androidx.compose.ui.graphics.Color.White
        val pgShape = RoundedCornerShape(if (T.material) 10.dp else 2.dp)
        if (head.isNotEmpty()) Text(head, color = if (T.dark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 28,
            modifier = Modifier.fillMaxWidth().clip(pgShape).background(pgBg).border(1.dp, T.line, pgShape).padding(8.dp))
    }
    @Composable fun line(k: String, v: String) { if (v.isNotBlank()) Column { Text(k, color = T.sub, fontSize = 11.sp); Text(v, color = T.text, fontSize = 13.sp) } }
    line(tr("Size", "Boyut"), if (f.isFile) exSize(f.length()) else (f.list()?.size ?: 0).let { tr("$it items", "$it öğe") })
    line(tr("Last modified", "Son değişiklik"), exDate(f.lastModified(), 0))
    line(tr("Path", "Konum"), f.path)
    // open with another app
    if (f.isFile) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(T.panel).clickable { exHandOver(ctx, f, false) }, contentAlignment = Alignment.Center) { FilesIc("gridView", T.text, 20.dp) }
    }
}

/** A type icon for a file without a picture (instead of one plain page for every kind). */
internal fun exKindIcon(f: File): String = when (f.extension.lowercase()) {
    "mp3", "flac", "ogg", "m4a", "wav", "opus", "aac" -> "music"
    "mp4", "mkv", "webm", "avi", "mov", "3gp" -> "video"
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif" -> "image"
    "zip", "rar", "7z", "tar", "gz", "xz" -> "archive"
    "apk", "xapk", "apks" -> "apps"
    "kt", "java", "js", "ts", "py", "c", "cpp", "h", "rs", "go", "sh", "json", "xml", "yml", "yaml", "toml", "gradle", "kts", "css", "lua", "php", "rb", "swift", "dart" -> "code"
    "html", "htm", "url", "webloc", "mht", "mhtml" -> "globe"
    "xls", "xlsx", "csv", "ods", "tsv" -> "table"
    "epub", "mobi", "azw3", "fb2", "cbz", "cbr" -> "book"
    "pem", "key", "crt", "p12", "jks", "keystore", "gpg", "asc" -> "key"
    "7zip", "bz2", "zst", "lz4", "iso", "img", "cab", "lzh" -> "archive"
    "flv", "wmv", "m4v", "mpg", "mpeg", "ts2", "m2ts", "ogv" -> "video"
    "mid", "midi", "wma", "amr", "aiff", "ape", "dsf" -> "music"
    "avif", "svg", "tif", "tiff", "ico", "dng", "raw", "cr2", "nef", "arw" -> "image"
    else -> "document"
}
