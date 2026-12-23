package com.umutk.pulse.extras.notes

import android.os.Build
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.umutk.pulse.PRadio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.ExtraLookRow
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.bevel
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.asImageBitmap
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Nine squares of the last notes; the bottom middle square is the "Notes" tile that starts a new note. */
@Composable
private fun RecentNotes(recent: List<Note>, onOpen: (String) -> Unit, onNew: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until 3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (col in 0 until 3) {
                val idx = row * 3 + col
                val isNew = idx == 7
                // the squares before the new-note one take notes 0..6, the one after it takes note 7
                val note = if (isNew) null else recent.getOrNull(if (idx < 7) idx else idx - 1)
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (isNew) T.accent.copy(alpha = .22f) else T.panel)
                        .clickable { if (isNew) onNew() else note?.let { onOpen(it.id) } },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isNew) Text(tr("Notes", "Notlar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    else if (note != null) Column(Modifier.fillMaxSize().padding(10.dp)) {
                        Text(NotesStore.titleOf(note).ifBlank { tr("Untitled", "Adsız") }, color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(note.body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("![](") }.drop(1).joinToString(" ").take(120), color = T.sub, fontSize = 11.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

/** The list of notes: search, folder and tag filters, pinned and date groups, grid or list. */
@Composable
fun HomeView(
    notes: List<Note>, rev: Int, query: String, onQuery: (String) -> Unit,
    tag: String?, onTag: (String) -> Unit, folder: String?, onFolder: (String) -> Unit,
    selected: Set<String>, onSelect: (Set<String>) -> Unit, onOpen: (String) -> Unit, onNew: () -> Unit,
    onTrash: () -> Unit, onBack: () -> Unit, onOpenTrash: () -> Unit, onOpenSettings: () -> Unit,
    onDlg: (NDlg) -> Unit, onPinSelected: () -> Unit, onChanged: () -> Unit, onSwipe: (String) -> Unit,
    onOpenSaved: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val fg = T.text
    val sub = T.sub
    val sort = NotesPrefs.sort(ctx)
    val view = NotesPrefs.view(ctx)
    val grid = view != "list"
    val showDates = NotesPrefs.dates(ctx)
    var drawer by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    // the search is an icon at the top: the field opens with it, and stays open while a search is typed
    var searchOpen by remember { mutableStateOf(false) }
    var newFolder by remember { mutableStateOf(false) }
    // a folder of the phone, picked in Pulse's own file picker: its .md / .txt files become notes and stay in that folder
    val linkFolder = androidx.activity.compose.rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.PickFolder()) { path ->
        if (path != null) {
            NotesLink.add(ctx, path)
            // the folder is listed at once (a chip), even before any .md / .txt file is in it
            NotesPrefs.addFolder(ctx, java.io.File(path).name)
            val texts = java.io.File(path).listFiles().orEmpty().count { it.isFile && it.extension.lowercase() in setOf("md", "txt", "markdown") }
            noteToast(ctx, if (texts == 0) tr("Folder linked. It has no .md or .txt files yet.", "Klasör bağlandı. Henüz .md veya .txt dosyası yok.") else tr("Folder linked: $texts notes.", "Klasör bağlandı: $texts not."))
            onChanged()
        }
    }
    val unlocked = notes.filter { it.trashedAt == 0L && (!it.locked || it.id in NotesPrefs.unlocked) }
    // tags and folders come only from notes that are open, so a locked note leaks nothing
    val tags = unlocked.flatMap { NotesStore.tagsOf(it.body) }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(8).map { it.key }
    val folders = (unlocked.map { it.folder } + NotesPrefs.extraFolders(ctx)).filter { it.isNotBlank() }.distinct().sorted()
    val base: Comparator<Note> = when (sort) {
        NotesPrefs.Sort.UPDATED -> compareByDescending<Note> { it.updated }
        NotesPrefs.Sort.CREATED -> compareByDescending<Note> { it.created }
        NotesPrefs.Sort.TITLE -> compareBy<Note> { NotesStore.titleOf(it).lowercase() }
    }
    val order = compareByDescending<Note> { it.pinned }.then(if (NotesPrefs.reverse(ctx)) base.reversed() else base)
    val sorted = unlocked
        .filter { n -> (tag == null || tag in NotesStore.tagsOf(n.body)) && (folder == null || n.folder == folder || n.folder.startsWith("$folder/")) && NotesStore.matches(n, query) }
        .sortedWith(order)
    val sections: List<Pair<String, List<Note>>> = if (!NotesPrefs.groups(ctx) || sort == NotesPrefs.Sort.TITLE) listOf("" to sorted) else {
        val stamp: (Note) -> Long = { if (sort == NotesPrefs.Sort.CREATED) it.created else it.updated }
        buildList<Pair<String, List<Note>>> {
            val pinned = sorted.filter { it.pinned }
            if (pinned.isNotEmpty()) add(tr("Pinned", "Sabitli") to pinned)
            sorted.filter { !it.pinned }.groupBy { bucket(stamp(it)) }.forEach { (label, items) -> add(label to items) }
        }
    }

    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val scrolled by remember { androidx.compose.runtime.derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 160 } }
    // the round button sinks away while the list goes down and comes back when it turns
    var goingDown by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(gridState) {
        var last = 0
        androidx.compose.runtime.snapshotFlow { gridState.firstVisibleItemIndex * 10_000 + gridState.firstVisibleItemScrollOffset }.collect { p -> if (kotlin.math.abs(p - last) > 12) { goingDown = p > last; last = p } }
    }
    // in a window of the desktop the side panel stays inside the window (a Dialog would cover the whole screen)
    val inWindow = com.umutk.pulse.extras.launcher.LocalDesktopWin.current != null
    val sidePanel: @Composable (Boolean) -> Unit = { inl -> NotesSidePanel(
        all = unlocked.size,
        pinned = unlocked.count { it.pinned },
        locked = notes.count { it.locked && it.trashedAt == 0L },
        trash = notes.count { it.trashedAt != 0L },
        folders = folders,
        counts = unlocked.groupingBy { it.folder }.eachCount(),
        current = folder,
        expanded = expanded,
        onToggle = { path -> expanded = if (path in expanded) expanded - path else expanded + path },
        onAll = { folder?.let { onFolder(it) }; drawer = false },
        onFolder = { onFolder(it); drawer = false },
        onPinned = { drawer = false },
        onLocked = { drawer = false },
        onTrash = { drawer = false; onOpenTrash() },
        onSaved = { drawer = false; onOpenSaved() },
        saved = remember(drawer) { PulseSaves.all(ctx).size },
        onClose = { drawer = false },
        inline = inl,
    ) }
    if (drawer && !inWindow) sidePanel(false)
    Box(Modifier.fillMaxSize()) {
    if (drawer && inWindow) sidePanel(true)
    Column(Modifier.fillMaxSize().padding(horizontal = pageGutter)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (selected.isEmpty()) {
                // Samsung Notes: the folders at the left, then grid/list, search, saved and settings
                NIcon("menu", fg, tr("Folders", "Klasörler")) { drawer = true }
                val named by androidx.compose.animation.core.animateFloatAsState(if (scrolled) 1f else 0f, androidx.compose.animation.core.tween(250, easing = OneEase), label = "name")
                Text(folder?.substringAfterLast('/') ?: tr("Notes", "Notlar"), color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 6.dp).graphicsLayer { alpha = named; translationY = (1f - named) * 10.dp.toPx() })
                NIcon(if (grid) "list" else "grid", fg, tr("View", "Görünüm")) { NotesPrefs.setView(ctx, if (grid) "list" else "grid"); onChanged() }
                NIcon("search", fg, tr("Search", "Ara")) { searchOpen = !searchOpen }
                NIcon("bookmark", fg, tr("Saved", "Kaydedilenler")) { onOpenSaved() }
                NIcon("settings", fg, tr("Settings", "Ayarlar")) { onOpenSettings() }
                NIcon("folder", fg, tr("Link a folder", "Klasör bağla")) { linkFolder.launch(Unit) }
            } else {
                NIcon("close", fg, tr("Cancel", "İptal")) { onSelect(emptySet()) }
                Text(tr("${selected.size} selected", "${selected.size} seçili"), color = fg, fontSize = 17.sp, modifier = Modifier.weight(1f))
                NIcon("check", fg, tr("Select all", "Hepsini seç")) { onSelect(sorted.map { it.id }.toSet()) }
                NIcon("pin", fg, tr("Pin", "Sabitle")) { onPinSelected() }
                NIcon("palette", fg, tr("Colour", "Renk")) { onDlg(NDlg.Swatch(selected)) }
                NIcon("folder", fg, tr("Folder", "Klasör")) { onDlg(NDlg.Folder(selected)) }
                NIcon("bell", fg, tr("Reminder", "Hatırlatma")) { onDlg(NDlg.Remind(selected)) }
                NIcon("delete", fg, tr("Move to trash", "Çöpe taşı")) { onTrash() }
            }
        }
        // the search field, a rounded pill like Samsung's
        if (searchOpen || query.isNotBlank()) PField(query, onQuery, tr("Search notes", "Notlarda ara"), Modifier.fillMaxWidth().padding(top = 8.dp))
        if (newFolder) NInput(tr("New folder", "Yeni klasör"), tr("Folder path, e.g. School/Math", "Klasör yolu, ör. Okul/Matematik"), "", folders, { path ->
            NotesPrefs.addFolder(ctx, path); newFolder = false; onChanged()
        }, { newFolder = false })
        LazyVerticalGrid(
            // as many columns as the screen takes: two notes across on a phone, more on a tablet (the list gets wider rows there too)
            columns = if (view == "grid") GridCells.Adaptive(104.dp) else if (grid) GridCells.Adaptive(160.dp) else GridCells.Adaptive(340.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
            state = gridState,
            verticalArrangement = Arrangement.spacedBy(if (grid) 16.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "head", span = { GridItemSpan(maxLineSpan) }) { Column(Modifier.fillMaxWidth()) {
        // Samsung Notes' header: the name big at the left, the count under it
        if (query.isBlank() && tag == null && folder == null && selected.isEmpty())
            Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp)) {
                Text(tr("Notes", "Notlar"), color = fg, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp))
                Text(tr("${unlocked.size} notes", "${unlocked.size} not"), color = sub, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            }
        // the sort: what the list is ordered by, and the arrow that turns it round
        val sortLabel = when (sort) {
            NotesPrefs.Sort.UPDATED -> tr("Date modified", "Tarih değiştirildi")
            NotesPrefs.Sort.CREATED -> tr("Date created", "Oluşturulma tarihi")
            NotesPrefs.Sort.TITLE -> tr("Title", "Başlık")
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(sortLabel, color = sub, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).clickable { NotesPrefs.setReverse(ctx, !NotesPrefs.reverse(ctx)); onChanged() }, contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(if (NotesPrefs.reverse(ctx)) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward, sortLabel, tint = sub, modifier = Modifier.size(18.dp))
            }
        }
        if (folders.isNotEmpty() || tags.isNotEmpty()) Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // a folder path is levels: the first names at the top; inside a folder, its own sub-folders and a chip back up
            val here = folder.orEmpty()
            if (folder != null) {
                val parent = here.substringBeforeLast('/', "")
                PChip(true, "‹ " + here) { onFolder(if (parent.isEmpty()) here else parent) }
            }
            folders.filter { f -> here.isEmpty() || f.startsWith("$here/") }
                .map { f -> (if (here.isEmpty()) "" else "$here/") + (if (here.isEmpty()) f else f.removePrefix("$here/")).substringBefore('/') }
                .distinct().sorted()
                .forEach { path -> PChip(false, path.substringAfterLast('/')) { onFolder(path) } }
            tags.forEach { t -> PChip(tag == t, "#$t") { onTag(t) } }
        }
        if (sorted.isEmpty()) Column(Modifier.fillMaxWidth().padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("notes", sub.copy(alpha = .5f), 56.dp); Text(if (query.isBlank()) tr("No notes yet", "Henüz not yok") else tr("No notes found", "Not bulunamadı"), color = sub, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
        }
            } }
            sections.forEach { (label, items) ->
                if (label.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(label, color = sub, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                }
                gridItems(items, key = { it.id }) { n ->
                    if (view == "book") NoteBookCard(n, n.id in selected,
                        onTap = { if (selected.isNotEmpty()) onSelect(if (n.id in selected) selected - n.id else selected + n.id) else onOpen(n.id) },
                        onLong = { onSelect(if (n.id in selected) selected - n.id else selected + n.id) },
                        onSwipe = { onSwipe(it) })
                    else if (grid) NotePage(n, query, showDates, n.id in selected, Modifier.animateItem(),
                        onTap = { if (selected.isNotEmpty()) onSelect(if (n.id in selected) selected - n.id else selected + n.id) else onOpen(n.id) },
                        onLong = { onSelect(if (n.id in selected) selected - n.id else selected + n.id) })
                    else NoteCard(n, query, grid, showDates, n.id in selected,
                        onTap = { if (selected.isNotEmpty()) onSelect(if (n.id in selected) selected - n.id else selected + n.id) else onOpen(n.id) },
                        onLong = { onSelect(if (n.id in selected) selected - n.id else selected + n.id) },
                        onSwipe = { onSwipe(it) })
                }
            }
        }
    }
    // the round pen button at the bottom right: a new note
    val shown by androidx.compose.animation.core.animateFloatAsState(if (selected.isEmpty() && !(goingDown && gridState.canScrollForward)) 1f else 0f, androidx.compose.animation.core.tween(350, easing = OneEase), label = "fab")
    if (shown > .01f) {
        val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val held by src.collectIsPressedAsState()
        val press by androidx.compose.animation.core.animateFloatAsState(if (held) .88f else 1f, androidx.compose.animation.core.tween(if (held) 100 else 350, easing = OneEase), label = "fabPress")
        val round = if (T.material) CircleShape else RoundedCornerShape(T.radius)
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 22.dp)
                .graphicsLayer { val k = (.6f + .4f * shown) * press; scaleX = k; scaleY = k; alpha = shown; translationY = (1f - shown) * 48.dp.toPx() }
                .size(56.dp).then(if (T.bevel) Modifier else Modifier.shadow(6.dp, round)).clip(round).background(if (NotesBg.black) Color(0xFF202020) else T.panel)
                .then(if (T.bevel) Modifier.bevel(true) else Modifier.border(1.dp, T.line.copy(alpha = .6f), round))
                .clickable(src, null) { onNew() }.semantics { contentDescription = tr("New note", "Yeni not") },
            contentAlignment = Alignment.Center,
        ) { PIcon("edit", T.accent, 26.dp) }
    }
    }
}

private fun bucket(t: Long): String {
    val day = 86_400_000L
    val now = java.util.Calendar.getInstance()
    now.set(java.util.Calendar.HOUR_OF_DAY, 0); now.set(java.util.Calendar.MINUTE, 0); now.set(java.util.Calendar.SECOND, 0); now.set(java.util.Calendar.MILLISECOND, 0)
    val start = now.timeInMillis
    return when {
        t >= start -> tr("Today", "Bugün")
        t >= start - day -> tr("Yesterday", "Dün")
        t >= start - 6 * day -> tr("This week", "Bu hafta")
        else -> tr("Earlier", "Daha önce")
    }
}

/** The easing of the notes' movements: a quick start and a long, soft end. */
private val OneEase = androidx.compose.animation.core.CubicBezierEasing(.22f, .25f, 0f, 1f)

/** A note as a small page with what is on it (its first picture, words and pen), its name and date under the page. */
@Composable
private fun NotePage(n: Note, query: String, showDates: Boolean, selected: Boolean, modifier: Modifier, onTap: () -> Unit, onLong: () -> Unit) {
    val ctx = LocalContext.current
    val date = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }
    val hidden = n.locked
    val paper = NotesPrefs.paper(ctx)
    val sheet = if (paper.id == "auto") (if (NotesBg.black) Color(0xFF141414) else T.panel) else Color(paper.bg)
    val ink = if (paper.id == "auto") T.text else Color(paper.ink)
    val strokes = remember(n.ink) { if (hidden || n.ink.isBlank()) emptyList() else NotesInk.decode(n.ink) }
    val inkBox = remember(strokes) { NotesInk.bounds(strokes) }
    val pic by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, n.id, n.files, n.body.length, hidden) {
        val name = if (hidden) null else NOTE_IMG.find(n.body)?.groupValues?.get(1) ?: n.files.firstOrNull { !it.startsWith("au_") && !it.startsWith(NotesFileLink.PREFIX) }
        value = if (name == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { NotesMedia.image(ctx, name)?.let { b -> if (b.width > 360) android.graphics.Bitmap.createScaledBitmap(b, 360, (360f * b.height / b.width).toInt().coerceAtLeast(1), true) else b } }.getOrNull() }
    }
    val words = remember(n.body, hidden) { if (hidden) "" else n.body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("![](") }.take(16).joinToString("\n") { it.replace(Regex("^#{1,2} |^> |\\*\\*|__|~~|=="), "").replace(Regex("^(?:[-*] )?\\[[xX]]"), "☑").replace(Regex("^(?:[-*] )?\\[ ]"), "☐") } }
    var held by remember(n.id) { mutableStateOf(false) }
    val press by androidx.compose.animation.core.animateFloatAsState(if (held) .95f else 1f, androidx.compose.animation.core.tween(if (held) 100 else 350, easing = OneEase), label = "page")
    val tick by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f, androidx.compose.animation.core.tween(250, easing = OneEase), label = "tick")
    val shape = RoundedCornerShape(if (T.material) 14.dp else T.radius.coerceAtMost(10.dp))
    Column(
        modifier.fillMaxWidth().graphicsLayer { scaleX = press; scaleY = press }
            .pointerInput(n, selected) { detectTapGestures(onPress = { held = true; tryAwaitRelease(); held = false }, onTap = { onTap() }, onLongPress = { onLong() }) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(.74f).clip(shape).background(if (n.color != 0) Color(n.color).copy(alpha = .28f).compositeOver(sheet) else sheet)
            .then(if (T.bevel) Modifier.bevel(true) else Modifier.border(if (selected) 2.dp else 1.dp, if (selected) T.accent else T.line.copy(alpha = .6f), shape))) {
            if (hidden) PIcon("lock", T.sub, 28.dp, Modifier.align(Alignment.Center))
            else Column(Modifier.fillMaxSize()) {
                pic?.let { b -> androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio((b.width.toFloat() / b.height).coerceIn(.9f, 2.4f)), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                if (words.isNotEmpty()) Text(words, color = ink.copy(alpha = .8f), fontSize = 8.sp, lineHeight = 11.sp, overflow = TextOverflow.Clip, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp))
            }
            if (inkBox != null && inkBox.right > 1f) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawNoteInk(strokes, maxOf(inkBox.right * 1.06f, inkBox.bottom * size.width / size.height * .6f)) }
            if (n.pinned || n.remindAt > 0) Row(Modifier.align(Alignment.TopEnd).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (n.remindAt > 0) PIcon("bell", T.accent, 13.dp)
                if (n.pinned) PIcon("pin", T.accent, 13.dp)
            }
            if (tick > .01f) Box(Modifier.align(Alignment.TopStart).padding(7.dp).graphicsLayer { scaleX = tick; scaleY = tick; alpha = tick }.size(22.dp).clip(CircleShape).background(T.accent), contentAlignment = Alignment.Center) { PIcon("check", Color.White, 14.dp) }
        }
        Text(highlight(if (hidden) tr("Locked note", "Kilitli not") else NotesStore.titleOf(n).ifBlank { tr("Untitled", "Adsız") }, query, T.accent), color = T.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp))
        if (showDates) Text(date.format(Date(n.updated)), color = T.sub, fontSize = 11.sp, modifier = Modifier.padding(top = 1.dp))
    }
}

/** One note in the list or grid. Locked notes show only their name, and the search term is marked in bold. */
@Composable
private fun NoteCard(n: Note, query: String, grid: Boolean, showDates: Boolean, selected: Boolean, onTap: () -> Unit, onLong: () -> Unit, onSwipe: (String) -> Unit) {
    val ctx = LocalContext.current
    val fg = T.text
    val sub = T.sub
    val size = NotesPrefs.fontSize(ctx)
    val date = remember { SimpleDateFormat("d MMM HH:mm", Locale.getDefault()) }
    val hidden = n.locked
    val title = if (hidden) tr("Locked note", "Kilitli not") else NotesStore.titleOf(n).ifBlank { tr("Untitled", "Adsız") }
    // without a title, the first line is the title and the preview starts after it
    val lines = if (hidden) emptyList() else n.body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("![](") }.toList()
    val preview = (if (n.title.isBlank()) lines.drop(1) else lines).take(2).joinToString("  ")
    val checks = if (hidden) null else Regex("\\[[ xX]]").findAll(n.body).toList().takeIf { it.isNotEmpty() }?.let { all -> all.count { it.value != "[ ]" } to all.size }
    // a coloured note tints its card; the pen drawing of the note shows small on the card, as in the Samsung notes
    val bg = when {
        selected -> T.accent.copy(alpha = .22f)
        grid && n.color != 0 -> Color(n.color).copy(alpha = .28f).compositeOver(if (NotesBg.black) Color(0xFF141414) else T.panel)
        grid -> if (NotesBg.black) Color(0xFF141414) else T.panel
        else -> Color.Transparent
    }
    val strokes = remember(n.ink) { if (hidden || n.ink.isBlank()) emptyList() else NotesInk.decode(n.ink) }
    val inkBox = remember(strokes) { NotesInk.bounds(strokes) }
    Row(
        Modifier.fillMaxWidth()
            .then(if (grid) Modifier.clip(RoundedCornerShape(18.dp)) else Modifier)
            .background(bg)
            .then(if (grid && n.color == 0 && !selected) Modifier.border(1.dp, T.line.copy(alpha = .6f), RoundedCornerShape(18.dp)) else Modifier)
            .then(if (grid) Modifier.heightIn(min = 96.dp) else Modifier)
            .pointerInput(n, selected) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() }) }
            // a swipe to the left of more than 160 px moves the note to the trash
            .pointerInput(n.id) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -160f) onSwipe(n.id) },
                    onDragCancel = { total = 0f },
                    onHorizontalDrag = { _, dx -> total += dx },
                )
            }
            .padding(horizontal = if (grid) 14.dp else 10.dp, vertical = if (grid) 12.dp else 8.dp),
    ) {
        if (n.color != 0 && !grid) Box(Modifier.width(4.dp).height(if (grid) 40.dp else 36.dp).clip(RoundedCornerShape(2.dp)).background(Color(n.color)))
        if (n.color != 0 && !grid) Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(highlight(title, query, T.accent), color = fg, fontSize = (size + 1).sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (NotesPrefs.previews(ctx) && preview.isNotBlank()) Text(highlight(preview, query, T.accent), color = sub, fontSize = (size - 2).sp, maxLines = if (grid) 3 else 2, overflow = TextOverflow.Ellipsis)
            if (inkBox != null && inkBox.right > 1f && inkBox.bottom > 1f) {
                val ratio = (inkBox.bottom / inkBox.right).coerceIn(.15f, .9f)
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(top = 6.dp).aspectRatio(1f / ratio).clip(RoundedCornerShape(8.dp))) {
                    drawNoteInk(strokes, inkBox.right)
                }
            }
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (n.pinned) PIcon("pin", sub, 13.dp)
                if (n.remindAt > 0) PIcon("bell", sub, 13.dp)
                if (n.files.isNotEmpty()) PIcon("image", sub, 13.dp)
                checks?.let { (done, total) -> Text("$done/$total", color = sub, fontSize = 11.sp) }
                if (n.folder.isNotBlank()) Text(n.folder, color = sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showDates) Text(date.format(Date(n.updated)), color = sub, fontSize = 11.sp)
            }
        }
    }
}

/** The trash: restore a note, delete it for good, or empty the trash. Notes leave it by themselves after 30 days. */
@Composable
fun TrashView(notes: List<Note>, onBack: () -> Unit, onRestore: (String) -> Unit, onDrop: (String) -> Unit, onEmpty: () -> Unit) {
    val fg = T.text
    val sub = T.sub
    val now = System.currentTimeMillis()
    val trashed = notes.filter { it.trashedAt > 0 }.sortedByDescending { it.trashedAt }
    LazyColumn(Modifier.fillMaxSize().background(if (NotesBg.black) Color.Black else com.umutk.pulse.pageBg).padding(horizontal = pageGutter)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                NIcon("back", fg, tr("Back", "Geri")) { onBack() }
                Text(tr("Trash", "Çöp kutusu"), color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (trashed.isNotEmpty()) NIcon("recycle", fg, tr("Empty trash", "Çöpü boşalt")) { onEmpty() }
            }
        }
        if (trashed.isEmpty()) item { Text(tr("Trash is empty", "Çöp kutusu boş"), color = sub, fontSize = 14.sp, modifier = Modifier.padding(8.dp)) }
        items(trashed, key = { it.id }) { n ->
            val left = ((n.trashedAt + NotesStore.TRASH_DAYS * 86_400_000L - now) / 86_400_000L).coerceAtLeast(0)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (n.locked) tr("Locked note", "Kilitli not") else NotesStore.titleOf(n).ifBlank { tr("Untitled", "Adsız") }, color = fg, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tr("$left days left", "$left gün kaldı"), color = sub, fontSize = 12.sp)
                }
                NIcon("undo", fg, tr("Restore", "Geri yükle")) { onRestore(n.id) }
                NIcon("delete", fg, tr("Delete for good", "Kalıcı sil")) { onDrop(n.id) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        }
    }
}

/** A titled block of settings that folds: the chevron turns down when open. */
@Composable
fun NSection(title: String, open: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(Modifier.fillMaxWidth().clickable { onToggle() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = T.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box(Modifier.graphicsLayer { rotationZ = if (open) 180f else 0f }) { PIcon("chevron", T.sub, 20.dp) }
        }
        if (open) content()
    }
}

/** One settings row: icon, title, a value or a control on the right. */
@Composable
fun NRow(icon: String, title: String, value: String = "", trailing: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PIcon(icon, T.text, 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        if (value.isNotEmpty()) Text(value, color = T.sub, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}

/** The settings screen: sorting and list, paper, security and data. Notes' own settings only. */
@Composable
fun SettingsView(
    notes: List<Note>, rev: Int, onBack: () -> Unit, onDlg: (NDlg) -> Unit, onChanged: () -> Unit, onStats: () -> Unit,
    onTrash: () -> Unit, onSetEncrypt: (Boolean) -> Unit, onExport: () -> Unit, onExportMd: () -> Unit, onImport: () -> Unit, onRemovePin: () -> Unit,
    onSamsung: () -> Unit = {}, onSdocx: () -> Unit = {},
) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(setOf("list", "paper", "security", "data")) }
    fun toggle(k: String) { open = if (k in open) open - k else open + k }
    val paper = NotesPrefs.paper(ctx)
    val defColor = NotesPrefs.defaultColor(ctx)
    LazyColumn(Modifier.fillMaxSize().background(if (NotesBg.black) Color.Black else com.umutk.pulse.pageBg).padding(horizontal = pageGutter)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                NIcon("back", T.text, tr("Back", "Geri")) { onBack() }
                Text(tr("Settings", "Ayarlar"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }
        item { ExtraLookRow() }
        item { NRow("view", tr("Transparent background", "Şeffaf arka plan"), trailing = { PSwitch(NotesPrefs.transparent(ctx), { NotesPrefs.setTransparent(ctx, it); com.umutk.pulse.PageBg.transparent = it; onChanged() }) }) }
        item { NRow("view", tr("Black background", "Siyah arka plan"), trailing = { PSwitch(NotesPrefs.black(ctx), { NotesPrefs.setBlack(ctx, it); onChanged() }) }) }
        item { NRow("image", tr("Photos under the note", "Fotoğraflar notun altına"), trailing = { PSwitch(NotesPrefs.imagesAtEnd(ctx), { NotesPrefs.setImagesAtEnd(ctx, it); onChanged() }) }) }
        item { NRow("calc", tr("Answer sums (=)", "İşlemleri hesapla (=)"), trailing = { PSwitch(NotesPrefs.sums(ctx), { NotesPrefs.setSums(ctx, it); onChanged() }) }) }
        item { NRow("view", tr("Palm rejection", "Avuç reddi"), trailing = { PSwitch(com.umutk.pulse.extras.notes.InkPrefs.palm(ctx), { com.umutk.pulse.extras.notes.InkPrefs.setPalm(ctx, it) }) }) }
        item {
            NSection(tr("List", "Liste"), "list" in open, { toggle("list") }) {
                NRow("sort", tr("Sort by", "Sırala"), tr(NotesPrefs.sort(ctx).en, NotesPrefs.sort(ctx).tr), onClick = { onDlg(NDlg.Sort) })
                // the three ways of showing the notes: a list, a grid of cards, or pages like a book
                listOf("list" to tr("List", "Liste"), "grid" to tr("Grid", "Izgara"), "book" to tr("Book", "Kitap")).forEach { (v, label) ->
                    NRow("view", label, trailing = { PRadio(NotesPrefs.view(ctx) == v, { NotesPrefs.setView(ctx, v); onChanged() }) })
                }
                NRow("add", tr("New from a template", "Şablondan yeni not"), onClick = { onDlg(NDlg.Template) })
                NRow("recycle", tr("Trash", "Çöp kutusu"), onClick = { onTrash() })
                NRow("sort", tr("Reverse order", "Ters sırala"), trailing = { PSwitch(NotesPrefs.reverse(ctx), { NotesPrefs.setReverse(ctx, it); onChanged() }) })
                NRow("calendar", tr("Group by date", "Tarihe göre grupla"), trailing = { PSwitch(NotesPrefs.groups(ctx), { NotesPrefs.setGroups(ctx, it); onChanged() }) })
                NRow("view", tr("Show previews", "Önizleme göster"), trailing = { PSwitch(NotesPrefs.previews(ctx), { NotesPrefs.setPreviews(ctx, it); onChanged() }) })
                NRow("calendar", tr("Show dates", "Tarihleri göster"), trailing = { PSwitch(NotesPrefs.dates(ctx), { NotesPrefs.setDates(ctx, it); onChanged() }) })
                NRow("edit", tr("Text size", "Yazı boyutu"), "${NotesPrefs.fontSize(ctx)} sp", onClick = { onDlg(NDlg.Font) })
                NRow("palette", tr("New note colour", "Yeni not rengi"), trailing = {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(if (defColor == 0) T.panel else Color(defColor)))
                }, onClick = { onDlg(NDlg.DefaultColor) })
            }
        }
        item {
            NSection(tr("Paper", "Kağıt"), "paper" in open, { toggle("paper") }) {
                NRow("palette", tr("Editor paper", "Düzenleyici kağıdı"), tr(paper.en, paper.tr), onClick = { onDlg(NDlg.Paper) })
                NRow("view", tr("Paper lines", "Kağıt çizgisi"), NotesPrefs.patterns.firstOrNull { it.first == NotesPrefs.pattern(ctx) }?.let { tr(it.second, it.third) }.orEmpty(), onClick = { onDlg(NDlg.Pattern) })
            }
        }
        item {
            NSection(tr("Security", "Güvenlik"), "security" in open, { toggle("security") }) {
                NRow("lock", tr("Keep the screen private", "Ekranı gizli tut"), trailing = {
                    PSwitch(NotesPrefs.secure(ctx), { NotesPrefs.setSecure(ctx, it); onChanged() })
                })
                NRow("lock", tr("Encrypt the notes file", "Not dosyasını şifrele"), trailing = {
                    PSwitch(NotesPrefs.encrypted(ctx), { onSetEncrypt(it); onChanged() })
                })
                NRow("lock", tr("PIN for locked notes", "Kilitli notlar için PIN"), if (NotesPrefs.hasPin(ctx)) tr("Change", "Değiştir") else tr("Set", "Ayarla"), onClick = { onDlg(NDlg.SetPin(null)) })
                if (NotesPrefs.hasPin(ctx)) NRow("unlock", tr("Remove the PIN", "PIN'i kaldır"), onClick = { onRemovePin() })
            }
        }
        item {
            NSection(tr("Data", "Veri"), "data" in open, { toggle("data") }) {
                NRow("folder", tr("Keep notes in Documents", "Notları Documents'ta tut"), tr("Documents/Pulse Notes", "Documents/Pulse Notes"), trailing = {
                    PSwitch(NotesPrefs.docsMirror(ctx), { on -> NotesPrefs.setDocsMirror(ctx, on); if (on) { if (Build.VERSION.SDK_INT >= 30 && !android.os.Environment.isExternalStorageManager()) runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, android.net.Uri.parse("package:" + ctx.packageName))) }; Thread { NotesDocs.mirror(ctx, notes) }.start() }; onChanged() })
                })
                NRow("save", tr("Export as JSON", "JSON olarak dışa aktar"), onClick = { onExport() })
                NRow("save", tr("Export as Markdown", "Markdown olarak dışa aktar"), onClick = { onExportMd() })
                NRow("download", tr("Import notes", "Not içe aktar"), onClick = { onImport() })
                NRow("download", tr("Import from Samsung Notes", "Samsung Notes'tan al"), tr("Root", "Root"), onClick = { onSamsung() })
                NRow("download", tr("Import Samsung Notes files", "Samsung Notes dosyası al"), ".sdocx", onClick = { onSdocx() })
                NRow("performance", tr("Statistics", "İstatistikler"), onClick = { onStats() })
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Counts over all notes: how many, how big, and what they hold. */
@Composable
fun StatsView(notes: List<Note>, onBack: () -> Unit) {
    val live = notes.filter { it.trashedAt == 0L }
    val words = live.sumOf { n -> n.body.split(Regex("\\s+")).count { it.isNotBlank() } }
    val rows = listOf(
        tr("Notes", "Notlar") to live.size.toString(),
        tr("Pinned", "Sabitli") to live.count { it.pinned }.toString(),
        tr("Locked", "Kilitli") to live.count { it.locked }.toString(),
        tr("With a reminder", "Hatırlatmalı") to live.count { it.remindAt > 0 }.toString(),
        tr("Folders", "Klasörler") to live.map { it.folder }.filter { it.isNotBlank() }.distinct().size.toString(),
        tr("Tags", "Etiketler") to live.flatMap { NotesStore.tagsOf(it.body) }.distinct().size.toString(),
        tr("Words", "Kelimeler") to words.toString(),
        tr("Characters", "Karakterler") to live.sumOf { it.body.length }.toString(),
        tr("Photos", "Fotoğraflar") to live.sumOf { n -> n.files.count { it.startsWith("im_") } }.toString(),
        tr("Sketches", "Çizimler") to live.sumOf { n -> n.files.count { it.startsWith("sk_") } }.toString(),
        tr("Voice notes", "Ses notları") to live.sumOf { n -> n.files.count { it.startsWith("au_") } }.toString(),
        tr("In the trash", "Çöp kutusunda") to notes.count { it.trashedAt > 0 }.toString(),
    )
    LazyColumn(Modifier.fillMaxSize().background(if (NotesBg.black) Color.Black else com.umutk.pulse.pageBg).padding(horizontal = pageGutter)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                NIcon("back", T.text, tr("Back", "Geri")) { onBack() }
                Text(tr("Statistics", "İstatistikler"), color = T.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }
        items(rows) { (label, value) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text(label, color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(value, color = T.sub, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        }
    }
}

/**
 * The side panel of the notes: the groups of notes (all, favourites, locked, trash) with their icons, then the folders as a tree
 * (a folder named "Ders/Matematik" sits under "Ders"). Picking a row shows its notes; the panel closes.
 */
@Composable
private fun NotesSidePanel(
    all: Int, pinned: Int, locked: Int, trash: Int, folders: List<String>, counts: Map<String, Int>, current: String?,
    onAll: () -> Unit, onFolder: (String) -> Unit, onPinned: () -> Unit, onLocked: () -> Unit, onTrash: () -> Unit, onClose: () -> Unit,
    expanded: Set<String> = emptySet(), onToggle: (String) -> Unit = {}, inline: Boolean = false,
    onSaved: () -> Unit = {}, saved: Int = 0,
) {
    val fg = T.text
    val sub = T.sub
    val bg = T.panel
    val panel: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .45f)).clickable(onClick = onClose)) {
            Column(
                Modifier.fillMaxHeight().width(290.dp).background(bg).padding(vertical = 16.dp).verticalScroll(rememberScrollState()).clickable(enabled = false) {},
            ) {
                Text(tr("Notes", "Notlar"), color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
                NoteSideRow("document", tr("All notes", "Tüm notlar"), all, current == null, fg, sub, onAll)
                NoteSideRow("star", tr("Favourites", "Favoriler"), pinned, false, fg, sub, onPinned)
                NoteSideRow("lock", tr("Locked notes", "Kilitli notlar"), locked, false, fg, sub, onLocked)
                NoteSideRow("bookmark", tr("Saved", "Kaydedilenler"), saved, false, fg, sub, onSaved)
                NoteSideRow("delete", tr("Trash", "Çöp kutusu"), trash, false, fg, sub, onTrash)
                Text(tr("Folders", "Klasörler"), color = sub, fontSize = 12.sp, modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 4.dp))
                // each folder with its depth as indentation, the sub folders right under their parent
                // a folder shows when all its parents are open; a folder with sub folders has an arrow that opens them (as in Windows)
                folders.sorted().filter { path -> path.split('/').dropLast(1).indices.all { k -> path.split('/').take(k + 1).joinToString("/") in expanded } }.forEach { path ->
                    val depth = path.count { it == '/' }
                    val hasKids = folders.any { it.startsWith("$path/") }
                    val open = path in expanded
                    NoteSideRow("folder", path.substringAfterLast('/'), counts[path] ?: 0, current == path, fg, sub,
                        onClick = { if (hasKids) onToggle(path) else onFolder(path) }, indent = depth * 14,
                        arrow = if (hasKids) open else null)
                }
                if (folders.isEmpty()) Text(tr("No folders yet. Move a note into one from its menu.", "Henüz klasör yok. Bir notu menüsünden klasöre taşıyın."), color = sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
            }
        }
    }
    if (inline) Box(Modifier.fillMaxSize().zIndex(1f)) { panel() }
    else androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) { panel() }
}

@Composable
private fun NoteSideRow(icon: String, label: String, count: Int, selected: Boolean, fg: androidx.compose.ui.graphics.Color, sub: androidx.compose.ui.graphics.Color, onClick: () -> Unit, indent: Int = 0, arrow: Boolean? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp + indent.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) sub.copy(alpha = .18f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (arrow != null) PIcon("chevron", sub, 16.dp, Modifier.graphicsLayer { rotationZ = if (arrow) 0f else -90f })
        else Spacer(Modifier.width(16.dp))
        Spacer(Modifier.width(6.dp))
        PIcon(icon, if (selected) fg else sub, 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, color = fg, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(count.toString(), color = sub, fontSize = 13.sp)
    }
}

/** One note as a page: the title on top, the first lines of the text under it, the date at the foot. Locked notes show no text. */
@Composable
private fun NoteBookCard(n: Note, selected: Boolean, onTap: () -> Unit, onLong: () -> Unit, onSwipe: (String) -> Unit) {
    val ctx = LocalContext.current
    val fg = T.text
    val sub = T.sub
    val date = remember { SimpleDateFormat("d MMM", Locale.getDefault()) }
    val hidden = n.locked
    val title = if (hidden) tr("Locked note", "Kilitli not") else NotesStore.titleOf(n).ifBlank { tr("Untitled", "Adsız") }
    val lines = if (hidden) emptyList() else n.body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("![](") }.toList()
    val text = (if (n.title.isBlank()) lines.drop(1) else lines).take(8).joinToString("\n")
    // a page in 3D: pressed, it leans towards the finger and lifts a little less; the spine on its left edge stays dark
    var pressed by remember(n.id) { mutableStateOf(false) }
    var tx by remember(n.id) { mutableFloatStateOf(0f) }
    var ty by remember(n.id) { mutableFloatStateOf(0f) }
    val rx by androidx.compose.animation.core.animateFloatAsState(if (pressed) ty * 9f else 0f, androidx.compose.animation.core.spring(dampingRatio = .6f, stiffness = 400f), label = "noteRx")
    val ry by androidx.compose.animation.core.animateFloatAsState(if (pressed) tx * -9f else 0f, androidx.compose.animation.core.spring(dampingRatio = .6f, stiffness = 400f), label = "noteRy")
    val lift by androidx.compose.animation.core.animateDpAsState(if (pressed) 2.dp else 8.dp, label = "noteLift")
    val dens = LocalDensity.current.density
    Box(
        Modifier.fillMaxWidth().aspectRatio(0.72f)
            .graphicsLayer {
                rotationX = rx; rotationY = ry; cameraDistance = 14f * dens
                shadowElevation = lift.toPx(); shape = RoundedCornerShape(10.dp); clip = false
            }
            .background(if (selected) T.accent.copy(alpha = .22f) else T.panel, RoundedCornerShape(10.dp))
            .pointerInput(n, selected) {
                detectTapGestures(
                    onPress = { p ->
                        tx = (p.x / size.width) * 2f - 1f; ty = (p.y / size.height) * 2f - 1f
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onTap() }, onLongPress = { onLong() },
                )
            }
            .pointerInput(n.id) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -160f) onSwipe(n.id) },
                    onDragCancel = { total = 0f },
                    onHorizontalDrag = { _, dx -> total += dx },
                )
            },
    ) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxSize().width(7.dp).background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .35f), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Text(title, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(if (hidden) "" else text, color = sub, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 9, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(date.format(Date(n.updated)), color = sub, fontSize = 11.sp)
        }
    }
}

/** A note's pen drawing scaled into the card: [right] is the drawing's width in its own units. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNoteInk(strokes: List<InkStroke>, right: Float) {
    val sc = this.size.width / right
    strokes.forEach { st ->
        drawInkStroke(st.copy(width = (st.width * sc).coerceAtLeast(1.2f), pts = st.pts.map { Offset(it.x * sc, it.y * sc) }, rel = st.rel), Offset.Zero)
    }
}
