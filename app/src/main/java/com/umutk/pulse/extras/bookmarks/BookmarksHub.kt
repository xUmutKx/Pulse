package com.umutk.pulse.extras.bookmarks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.umutk.pulse.ExtraLookIcon
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.PNameField
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.WinAlert
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Bookmarks: a link inbox that lives on the phone, no server. The idea of an inbox you sort into Later, Done and
 * Favourites, with topics read from the site, comes from siftlater (github.com/webshark/siftlater); nothing of its code is used.
 * Links come in from a Telegram Desktop export (JSON or HTML, a folder or a zip), a browser bookmarks file,
 * a WhatsApp chat export, a Pulse backup, or the share menu.
 */

private val TABS = listOf("inbox", "later", "fav", "done", "all")
private fun tabName(t: String) = when (t) {
    "inbox" -> tr("Inbox", "Gelen"); "later" -> tr("Later", "Sonra"); "fav" -> tr("Favourites", "Favoriler"); "done" -> tr("Done", "Bitti"); else -> tr("All", "Tümü")
}
private fun inTab(b: Bookmark, t: String) = when (t) { "inbox" -> b.state == "inbox"; "later" -> b.state == "later"; "fav" -> b.fav; "done" -> b.state == "done"; else -> true }

private fun p(c: Context) = c.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)

private fun ago(t: Long): String {
    if (t <= 0) return ""
    val d = (System.currentTimeMillis() - t) / 60_000
    return when {
        d < 1 -> tr("now", "şimdi")
        d < 60 -> tr("$d min", "$d dk")
        d < 60 * 24 -> tr("${d / 60} h", "${d / 60} sa")
        d < 60 * 24 * 30 -> tr("${d / 1440} d", "${d / 1440} gün")
        d < 60 * 24 * 365 -> tr("${d / 43200} mo", "${d / 43200} ay")
        else -> tr("${d / 525600} y", "${d / 525600} yıl")
    }
}

/** A steady colour per site, for the letter in front of its name. */
private fun hostColor(h: String): Color {
    val hues = listOf(0xFF5B8DEF, 0xFFE5534B, 0xFF57AB5A, 0xFFC69026, 0xFF986EE2, 0xFF39C5CF, 0xFFE0823D, 0xFFDB61A2)
    return Color(hues[(h.hashCode() and 0x7fffffff) % hues.size])
}

private fun openLink(c: Context, b: Bookmark) {
    runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(b.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(c, tr("No app opens this link", "Bu bağlantıyı açan uygulama yok"), Toast.LENGTH_SHORT).show() }
    Bookmarks.edit(c, b.id) { it.copy(opened = System.currentTimeMillis()) }
}

private fun share(c: Context, text: String) {
    runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun copy(c: Context, text: String) {
    (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", text))
    Toast.makeText(c, tr("Copied", "Kopyalandı"), Toast.LENGTH_SHORT).show()
}

/** Bookmarks: a big bar pinned at the top (title, search, tabs, topics), the links with their pictures below. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookmarksHub(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val rev = Bookmarks.rev.intValue
    var all by remember { mutableStateOf<List<Bookmark>?>(null) }
    LaunchedEffect(rev) { all = withContext(Dispatchers.IO) { Bookmarks.load(ctx) } }

    var tab by remember { mutableStateOf(p(ctx).getString("tab", "inbox") ?: "inbox") }
    var sort by remember { mutableStateOf(p(ctx).getString("sort", "new") ?: "new") }
    var view by remember { mutableStateOf(p(ctx).getString("view", "cards") ?: "cards") }
    var acting by remember { mutableStateOf<Bookmark?>(null) }
    var query by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf<String?>(null) }
    var tag by remember { mutableStateOf<String?>(null) }
    var sel by remember { mutableStateOf(setOf<String>()) }
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Bookmark?>(null) }
    var adding by remember { mutableStateOf(false) }
    var tagging by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf("") }
    var fetchNote by remember { mutableStateOf("") }
    var auto by remember { mutableStateOf(BookmarkFetch.auto(ctx)) }
    val listState = rememberLazyListState()

    fun fetch(ids: Set<String>? = null, max: Int = 400) {
        if (BookmarkFetch.running.get()) return
        scope.launch(Dispatchers.IO) {
            BookmarkFetch.fillMissing(ctx.applicationContext, ids, max) { d, n -> fetchNote = if (d >= n) "" else tr("Titles $d / $n", "Başlıklar $d / $n") }
            fetchNote = ""
        }
    }
    LaunchedEffect(Unit) { if (BookmarkFetch.auto(ctx)) fetch(max = 60) }

    fun imported(r: BookmarkImport.Result, added: Int) {
        val msg = when {
            r.items.isEmpty() -> tr("No links found in this file", "Bu dosyada bağlantı bulunamadı")
            else -> tr("$added new, ${r.items.size - added} already saved", "$added yeni, ${r.items.size - added} zaten vardı")
        }
        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        if (added > 0) { tab = "inbox"; topic = null; tag = null; query = "" }
        if (added > 0 && BookmarkFetch.auto(ctx)) fetch()
    }
    fun runImport(work: () -> BookmarkImport.Result) {
        busy = tr("Reading the export…", "Dışa aktarım okunuyor…")
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching(work).getOrNull() }
            val added = if (r == null) 0 else withContext(Dispatchers.IO) { Bookmarks.addAll(ctx, r.items) }
            busy = ""
            if (r == null) Toast.makeText(ctx, tr("This file could not be read", "Bu dosya okunamadı"), Toast.LENGTH_LONG).show() else imported(r, added)
        }
    }
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) runImport { BookmarkImport.fromFiles(ctx, uris) } }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u -> if (u != null) runImport { BookmarkImport.fromTree(ctx, u) } }
    fun writeOut(u: Uri?, text: String) {
        if (u == null) return
        scope.launch(Dispatchers.IO) {
            val ok = runCatching { ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess
            withContext(Dispatchers.Main) { Toast.makeText(ctx, if (ok) tr("Saved", "Kaydedildi") else tr("Could not save", "Kaydedilemedi"), Toast.LENGTH_SHORT).show() }
        }
    }
    val saveJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> writeOut(u, BookmarkExport.json(Bookmarks.load(ctx))) }
    val saveHtml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { u -> writeOut(u, BookmarkExport.html(Bookmarks.load(ctx))) }

    BackHandler(sel.isNotEmpty() || query.isNotEmpty() || topic != null || tag != null) {
        when { sel.isNotEmpty() -> sel = emptySet(); query.isNotEmpty() -> query = ""; tag != null -> tag = null; else -> topic = null }
    }

    val list = all ?: emptyList()
    val hay = remember(list) { list.associate { b -> b.id to Bookmarks.fold(listOf(b.title, b.note, b.desc, b.url, b.source, b.tags.joinToString(" "), Bookmarks.topicName(b.shownTopic)).joinToString(" ")) } }
    val counts = remember(list) { TABS.associateWith { t -> list.count { inTab(it, t) } } }
    val inTabList = remember(list, tab) { list.filter { inTab(it, tab) } }
    val topics = remember(inTabList) { inTabList.groupingBy { it.shownTopic }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value } }
    val words = remember(query) { Bookmarks.fold(query).split(' ').filter { it.isNotBlank() } }
    val shown = remember(inTabList, words, topic, tag, sort, hay) {
        inTabList.asSequence()
            .filter { topic == null || it.shownTopic == topic }
            .filter { b -> tag == null || b.tags.any { Bookmarks.fold(it) == Bookmarks.fold(tag!!) } }
            .filter { b -> words.isEmpty() || hay[b.id].orEmpty().let { h -> words.all { h.contains(it) } } }
            .toList()
            .let { l ->
                when (sort) {
                    "old" -> l.sortedBy { it.added }
                    "title" -> l.sortedBy { Bookmarks.fold(it.shownTitle) }
                    "site" -> l.sortedWith(compareBy<Bookmark> { it.host }.thenByDescending { it.added })
                    else -> l.sortedByDescending { it.added }
                }
            }
    }
    LaunchedEffect(tab, topic, tag, sort, words) { if (shown.isNotEmpty()) listState.scrollToItem(0) }

    val t = T
    val acc = Look.accent.copy(alpha = 1f)
    val chosen = list.filter { it.id in sel }

    Column(Modifier.fillMaxSize().background(t.bg)) {
        // the bar pinned at the top: bigger than a plain title row, it carries the title, the counts, search, tabs and topics
        Column(Modifier.fillMaxWidth().background(t.bg).padding(horizontal = pageGutter).padding(top = 6.dp, bottom = 8.dp)) {
            if (sel.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("back", t.text, 24.dp) }
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(tr("Bookmarks", "Yer imleri"), color = t.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        val line = listOfNotNull(
                            tr("${list.size} links", "${list.size} bağlantı"),
                            (counts["inbox"] ?: 0).takeIf { it > 0 }?.let { tr("$it in inbox", "$it gelen") },
                            fetchNote.takeIf { it.isNotEmpty() },
                        ).joinToString(" · ")
                        Text(if (busy.isNotEmpty()) busy else line, color = t.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ExtraLookIcon(t.text)
                    Box(Modifier.size(44.dp).clickable { adding = true }, contentAlignment = Alignment.Center) { PIcon("add", t.text, 24.dp) }
                    Box(Modifier.size(44.dp).clickable { pickFiles.launch(arrayOf("*/*")) }, contentAlignment = Alignment.Center) { PIcon("download", t.text, 24.dp) }
                    Box {
                        Box(Modifier.size(44.dp).clickable { menu = true }, contentAlignment = Alignment.Center) { PIcon("more", t.text, 24.dp) }
                        ThemedMenu(menu, { menu = false }) {
                            ThemedMenuItem(tr("Import files", "Dosyadan içe aktar"), { menu = false; pickFiles.launch(arrayOf("*/*")) }, iconKey = "download")
                            ThemedMenuItem(tr("Import export folder", "Dışa aktarım klasöründen"), { menu = false; pickFolder.launch(null) }, iconKey = "folder")
                            ThemedMenuItem(tr("Save as JSON", "JSON olarak kaydet"), { menu = false; saveJson.launch("pulse-bookmarks.json") }, iconKey = "upload")
                            ThemedMenuItem(tr("Save as HTML (browsers)", "HTML olarak kaydet (tarayıcılar)"), { menu = false; saveHtml.launch("pulse-bookmarks.html") }, iconKey = "globe")
                            ThemedMenuItem(tr("Get titles and pictures", "Başlık ve resimleri getir"), { menu = false; fetch() }, iconKey = "refresh")
                            ThemedMenuItem(tr("Get them for new links", "Yeni bağlantılar için getir"), { auto = !auto; BookmarkFetch.setAuto(ctx, auto) }, checked = auto)
                            ThemedMenuItem(tr("Remove duplicates", "Kopyaları kaldır"), {
                                menu = false
                                val n = Bookmarks.dedupe(ctx)
                                Toast.makeText(ctx, tr("$n removed", "$n kaldırıldı"), Toast.LENGTH_SHORT).show()
                            }, iconKey = "copy")
                            ThemedMenuItem(tr("Add links from the clipboard", "Panodaki bağlantıları ekle"), {
                                menu = false
                                val clip = runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.let { c -> (0 until c.itemCount).joinToString("\n") { c.getItemAt(it).coerceToText(ctx).toString() } } }.getOrNull().orEmpty()
                                val items = Bookmarks.linksIn(clip).map { Bookmarks.of(it, "") }
                                val n = if (items.isEmpty()) 0 else Bookmarks.addAll(ctx, items)
                                Toast.makeText(ctx, if (items.isEmpty()) tr("No links on the clipboard", "Panoda bağlantı yok") else tr("$n new, ${items.size - n} already saved", "$n yeni, ${items.size - n} zaten vardı"), Toast.LENGTH_SHORT).show()
                                if (n > 0 && BookmarkFetch.auto(ctx)) fetch(max = 40)
                            }, iconKey = "paste")
                            listOf("cards" to tr("Cards", "Kartlar"), "compact" to tr("Compact list", "Sık liste"), "grid" to tr("Grid", "Izgara")).forEach { (k, n) ->
                                ThemedMenuItem(n, { view = k; p(ctx).edit().putString("view", k).apply(); menu = false }, iconKey = "view", checked = view == k)
                            }
                            listOf("new" to tr("Newest first", "Önce yeni"), "old" to tr("Oldest first", "Önce eski"), "title" to tr("By title", "Başlığa göre"), "site" to tr("By site", "Siteye göre")).forEach { (k, n) ->
                                ThemedMenuItem(n, { sort = k; p(ctx).edit().putString("sort", k).apply(); menu = false }, checked = sort == k)
                            }
                        }
                    }
                }
            } else {
                // choosing: the same place carries what can be done to the chosen links
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clickable { sel = emptySet() }, contentAlignment = Alignment.Center) { PIcon("close", t.text, 24.dp) }
                    Text(tr("${sel.size} chosen", "${sel.size} seçili"), color = t.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 6.dp), maxLines = 1)
                    Box(Modifier.size(44.dp).clickable { sel = if (sel.size == shown.size) emptySet() else shown.map { it.id }.toSet() }, contentAlignment = Alignment.Center) { PIcon("selectAll", t.text, 22.dp) }
                    Box(Modifier.size(44.dp).clickable { Bookmarks.update(ctx) { l -> l.map { if (it.id in sel) it.copy(state = "later") else it } }; sel = emptySet() }, contentAlignment = Alignment.Center) { PIcon("history", t.text, 22.dp) }
                    Box(Modifier.size(44.dp).clickable { Bookmarks.update(ctx) { l -> l.map { if (it.id in sel) it.copy(state = "done") else it } }; sel = emptySet() }, contentAlignment = Alignment.Center) { PIcon("check", t.text, 22.dp) }
                    Box(Modifier.size(44.dp).clickable { val on = !chosen.all { it.fav }; Bookmarks.update(ctx) { l -> l.map { if (it.id in sel) it.copy(fav = on) else it } }; sel = emptySet() }, contentAlignment = Alignment.Center) { PIcon("heart", t.text, 22.dp) }
                    Box(Modifier.size(44.dp).clickable { tagging = true }, contentAlignment = Alignment.Center) { PIcon("tag", t.text, 22.dp) }
                    Box(Modifier.size(44.dp).clickable { askDelete = true }, contentAlignment = Alignment.Center) { PIcon("delete", t.text, 22.dp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            PField(query, { query = it }, tr("Search links, notes, tags", "Bağlantı, not, etiket ara"), Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TABS) { k -> PChip(tab == k, "${tabName(k)}  ${counts[k] ?: 0}") { tab = k; topic = null; p(ctx).edit().putString("tab", k).apply() } }
            }
            if (topics.size > 1 || tag != null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tag?.let { tg -> item { PChip(true, "#$tg  ✕") { tag = null } } }
                    items(topics) { (k, n) -> PChip(topic == k, "${Bookmarks.topicName(k)}  $n") { topic = if (topic == k) null else k } }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line))

        when {
            all == null -> Box(Modifier.fillMaxSize())
            list.isEmpty() -> Empty { pickFiles.launch(arrayOf("*/*")) }
            shown.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(if (words.isNotEmpty()) tr("Nothing matches", "Eşleşen yok") else tr("Nothing here", "Burada bir şey yok"), color = t.sub, fontSize = 15.sp)
            }
            view == "grid" -> androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Adaptive(160.dp), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = pageGutter, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown.size, key = { shown[it].id }) { i ->
                    val b = shown[i]
                    LinkTile(b, b.id in sel, acc,
                        onClick = { if (sel.isNotEmpty()) sel = if (b.id in sel) sel - b.id else sel + b.id else openLink(ctx, b) },
                        onHold = { sel = if (b.id in sel) sel - b.id else sel + b.id },
                        onMore = { acting = b })
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(horizontal = pageGutter, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(if (view == "compact") 2.dp else 10.dp)) {
                items(shown, key = { it.id }) { b ->
                    val click: () -> Unit = { if (sel.isNotEmpty()) sel = if (b.id in sel) sel - b.id else sel + b.id else openLink(ctx, b) }
                    val hold: () -> Unit = { sel = if (b.id in sel) sel - b.id else sel + b.id }
                    if (view == "compact") LinkRow(b, b.id in sel, acc, onClick = click, onHold = hold, onMore = { acting = b })
                    else LinkCard(b, b.id in sel, acc,
                        onClick = click,
                        onHold = hold,
                        onTag = { tag = it },
                        onEdit = { editing = b },
                        onMore = { acting = b })
                }
            }
        }
    }

    editing?.let { b -> EditDialog(b, { editing = null }) }
    acting?.let { b -> LinkActionsDialog(b) { acting = null } }
    if (adding) AddDialog({ adding = false }) { url, note ->
        val items = Bookmarks.linksIn(url).ifEmpty { listOf(url.trim()).filter { it.contains('.') } }.map { Bookmarks.of(if (it.contains("://")) it else "https://$it", note) }
        val n = Bookmarks.addAll(ctx, items)
        if (n == 0 && items.isNotEmpty()) Toast.makeText(ctx, tr("Already saved", "Zaten kayıtlı"), Toast.LENGTH_SHORT).show()
        if (n > 0 && BookmarkFetch.auto(ctx)) fetch(max = 20)
        adding = false
    }
    if (tagging) TagDialog({ tagging = false }) { tags ->
        Bookmarks.update(ctx) { l -> l.map { b -> if (b.id in sel) b.copy(tags = (b.tags + tags).distinctBy { Bookmarks.fold(it) }) else b } }
        tagging = false; sel = emptySet()
    }
    if (askDelete) WinAlert(
        onDismissRequest = { askDelete = false },
        title = { Text(tr("Delete ${sel.size} links?", "${sel.size} bağlantı silinsin mi?"), color = LocalWindowLook.current.text) },
        confirmButton = { PButton(tr("Delete", "Sil"), danger = true) { Bookmarks.remove(ctx, sel); sel = emptySet(); askDelete = false } },
        dismissButton = { PButton(tr("Cancel", "İptal")) { askDelete = false } },
        warn = true,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkCard(b: Bookmark, chosen: Boolean, acc: Color, onClick: () -> Unit, onHold: () -> Unit, onTag: (String) -> Unit, onEdit: () -> Unit, onMore: () -> Unit) {
    val ctx = LocalContext.current
    val t = T
    val shape = RoundedCornerShape(if (t.material) 18.dp else t.radius)
    Box(Modifier.fillMaxWidth().then(if (chosen) Modifier.border(2.dp, acc, shape) else Modifier).clip(shape).combinedClickable(onClick = onClick, onLongClick = onHold)) {
        PCard {
            var failed by remember(b.image) { mutableStateOf(false) }
            if (b.image.isNotBlank() && !failed) {
                AsyncImage(
                    model = b.image, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(if (t.material) 12.dp else t.radius)).background(t.text.copy(alpha = .06f)),
                    onError = { failed = true },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val h = b.host
                Box(Modifier.size(22.dp).background(hostColor(h), CircleShape), contentAlignment = Alignment.Center) {
                    Text((h.firstOrNull() ?: '?').uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(h.ifEmpty { b.url }, color = t.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
                if (b.opened > 0) Box(Modifier.padding(end = 6.dp).size(6.dp).background(t.sub, CircleShape))
                Text(ago(b.added), color = t.sub, fontSize = 12.sp)
            }
            Text(b.shownTitle, color = t.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val body = b.note.ifBlank { b.desc }
            if (body.isNotBlank()) Text(body, color = t.sub, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (b.note.isNotBlank() && b.desc.isNotBlank()) Text(b.desc, color = t.sub.copy(alpha = .8f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (b.summary.isNotBlank()) Text(b.summary, color = t.text.copy(alpha = .85f), fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(acc.copy(alpha = .08f)).clickable(onClick = onMore).padding(10.dp))
            if (b.tags.isNotEmpty() || b.source.isNotBlank()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(b.tags) { tg ->
                        Text("#$tg", color = acc, fontSize = 13.sp, modifier = Modifier.clip(CircleShape).background(acc.copy(alpha = .12f)).clickable { onTag(tg) }.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    if (b.source.isNotBlank()) item { Text(b.source, color = t.sub, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(vertical = 4.dp)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Bookmarks.topicName(b.shownTopic), color = t.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Act("heart", b.fav, acc) { Bookmarks.edit(ctx, b.id) { it.copy(fav = !it.fav) } }
                Act("history", b.state == "later", acc) { Bookmarks.edit(ctx, b.id) { it.copy(state = if (it.state == "later") "inbox" else "later") } }
                Act("check", b.state == "done", acc) { Bookmarks.edit(ctx, b.id) { it.copy(state = if (it.state == "done") "inbox" else "done") } }
                Act("share", false, acc) { share(ctx, b.url) }
                Act("edit", false, acc, onEdit)
                Act(if (b.remind > System.currentTimeMillis()) "bell" else "more", b.remind > System.currentTimeMillis(), acc, onMore)
            }
        }
    }
}

/** The compact list: the site's letter, the title and the site on one line each, no picture. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkRow(b: Bookmark, chosen: Boolean, acc: Color, onClick: () -> Unit, onHold: () -> Unit, onMore: () -> Unit) {
    val t = T
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (chosen) acc.copy(alpha = .16f) else Color.Transparent)
        .combinedClickable(onClick = onClick, onLongClick = onHold).padding(horizontal = 6.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val h = b.host
        Box(Modifier.size(32.dp).background(hostColor(h), CircleShape), contentAlignment = Alignment.Center) {
            Text((h.firstOrNull() ?: '?').uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(b.shownTitle, color = t.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(h, ago(b.added)).filter { it.isNotEmpty() }.joinToString(" · "), color = t.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Act("heart", b.fav, acc) { Bookmarks.edit(ctx, b.id) { it.copy(fav = !it.fav) } }
        Act(if (b.remind > System.currentTimeMillis()) "bell" else "more", b.remind > System.currentTimeMillis(), acc, onMore)
    }
}

/** The grid: the picture (or the site's letter) with the title under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkTile(b: Bookmark, chosen: Boolean, acc: Color, onClick: () -> Unit, onHold: () -> Unit, onMore: () -> Unit) {
    val t = T
    val shape = RoundedCornerShape(if (t.material) 16.dp else t.radius)
    Column(Modifier.fillMaxWidth().then(if (chosen) Modifier.border(2.dp, acc, shape) else Modifier).clip(shape).background(t.text.copy(alpha = .05f))
        .combinedClickable(onClick = onClick, onLongClick = onHold)) {
        var failed by remember(b.image) { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().height(110.dp).background(hostColor(b.host).copy(alpha = .85f)), contentAlignment = Alignment.Center) {
            Text((b.host.firstOrNull() ?: '?').uppercase(), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            if (b.image.isNotBlank() && !failed) AsyncImage(model = b.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), onError = { failed = true })
        }
        Row(Modifier.padding(start = 10.dp, top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(b.shownTitle, color = t.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(b.host, color = t.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Act(if (b.remind > System.currentTimeMillis()) "bell" else "more", b.remind > System.currentTimeMillis(), acc, onMore)
        }
    }
}

@Composable
private fun Act(key: String, on: Boolean, acc: Color, onClick: () -> Unit) =
    Box(Modifier.size(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) { PIcon(key, if (on) acc else T.sub, 21.dp) }

@Composable
private fun Empty(onImport: () -> Unit) {
    val t = T
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PIcon("bookmark", t.sub, 56.dp)
        Spacer(Modifier.height(14.dp))
        Text(tr("No bookmarks yet", "Henüz yer imi yok"), color = t.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Bring in a Telegram Desktop chat export (JSON or HTML, the folder or a zip), a browser bookmarks file or a WhatsApp chat export. Links shared to Pulse land here too.",
                "Telegram Desktop sohbet dışa aktarımını (JSON ya da HTML, klasör ya da zip), tarayıcı yer imi dosyasını ya da WhatsApp sohbet dışa aktarımını içe al. Pulse'a paylaşılan bağlantılar da buraya gelir."),
            color = t.sub, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        PButton(tr("Import", "İçe aktar"), onClick = onImport)
    }
}

@Composable
private fun AddDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        // a link on the clipboard is offered at once
        val clip = runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.text?.toString() }.getOrNull().orEmpty()
        Bookmarks.linksIn(clip).firstOrNull()?.let { if (url.isEmpty()) url = it }
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("New link", "Yeni bağlantı"), color = LocalWindowLook.current.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PNameField(url, { url = it }, tr("Link", "Bağlantı"), Modifier.fillMaxWidth())
                PNameField(note, { note = it }, tr("Note", "Not"), Modifier.fillMaxWidth())
            }
        },
        confirmButton = { PButton(tr("Save", "Kaydet")) { if (url.isNotBlank()) onSave(url, note) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}

@Composable
private fun TagDialog(onDismiss: () -> Unit, onSave: (List<String>) -> Unit) {
    var text by remember { mutableStateOf("") }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("Add tags", "Etiket ekle"), color = LocalWindowLook.current.text) },
        text = { PNameField(text, { text = it }, tr("Tags, split by commas", "Etiketler, virgülle ayır"), Modifier.fillMaxWidth()) },
        confirmButton = { PButton(tr("Add", "Ekle")) { onSave(splitTags(text)) } },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}

private fun splitTags(s: String) = s.split(',', ';').map { it.trim().removePrefix("#").trim() }.filter { it.isNotEmpty() }.distinctBy { Bookmarks.fold(it) }

@Composable
private fun EditDialog(b: Bookmark, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf(b.title) }
    var url by remember { mutableStateOf(b.url) }
    var note by remember { mutableStateOf(b.note) }
    var tags by remember { mutableStateOf(b.tags.joinToString(", ")) }
    var topic by remember { mutableStateOf(b.shownTopic) }
    var ask by remember { mutableStateOf(false) }
    val topics = remember { (listOf("") + Bookmarks.topicKeys()).distinct() }
    if (ask) WinAlert(
        onDismissRequest = { ask = false },
        title = { Text(tr("Delete this link?", "Bu bağlantı silinsin mi?"), color = LocalWindowLook.current.text) },
        confirmButton = { PButton(tr("Delete", "Sil"), danger = true) { Bookmarks.remove(ctx, setOf(b.id)); ask = false; onDismiss() } },
        dismissButton = { PButton(tr("Cancel", "İptal")) { ask = false } },
        warn = true,
    )
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("Edit link", "Bağlantıyı düzenle"), color = LocalWindowLook.current.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PNameField(title, { title = it }, tr("Title", "Başlık"), Modifier.fillMaxWidth())
                PNameField(url, { url = it }, tr("Link", "Bağlantı"), Modifier.fillMaxWidth())
                PNameField(note, { note = it }, tr("Note", "Not"), Modifier.fillMaxWidth())
                PNameField(tags, { tags = it }, tr("Tags, split by commas", "Etiketler, virgülle ayır"), Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(topics) { k -> PChip(topic == k, Bookmarks.topicName(k)) { topic = k } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(40.dp).clickable { copy(ctx, b.url) }, contentAlignment = Alignment.Center) { PIcon("copy", LocalWindowLook.current.text, 21.dp) }
                    Box(Modifier.size(40.dp).clickable { share(ctx, b.url) }, contentAlignment = Alignment.Center) { PIcon("share", LocalWindowLook.current.text, 21.dp) }
                    Box(Modifier.size(40.dp).clickable { Bookmarks.edit(ctx, b.id) { it.copy(fetched = false) }; CoroutineScope(Dispatchers.IO).launch { BookmarkFetch.fillMissing(ctx.applicationContext, setOf(b.id), 1) } }, contentAlignment = Alignment.Center) { PIcon("refresh", LocalWindowLook.current.text, 21.dp) }
                    Box(Modifier.size(40.dp).clickable { ask = true }, contentAlignment = Alignment.Center) { PIcon("delete", LocalWindowLook.current.text, 21.dp) }
                }
            }
        },
        confirmButton = {
            PButton(tr("Save", "Kaydet")) {
                val u = url.trim().let { if (it.isNotEmpty() && !it.contains("://")) "https://$it" else it }
                Bookmarks.edit(ctx, b.id) { o ->
                    o.copy(title = title.trim(), url = if (u.isEmpty()) o.url else Bookmarks.clean(u), note = note.trim(), tags = splitTags(tags),
                        topic = Bookmarks.topicOf(if (u.isEmpty()) o.url else Bookmarks.clean(u)).let { auto -> when { topic == auto -> ""; topic.isEmpty() -> "Other"; else -> topic } },
                        fetched = if (u.isNotEmpty() && u != o.url) false else o.fetched)
                }
                onDismiss()
            }
        },
        dismissButton = { PButton(tr("Cancel", "İptal"), onClick = onDismiss) },
    )
}
