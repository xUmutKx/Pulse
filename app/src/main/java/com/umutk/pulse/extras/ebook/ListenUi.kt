package com.umutk.pulse.extras.ebook

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Whether the full player is open over the reader. */
object ListenNav { var open by mutableStateOf(false) }

/** The colours the listening pages take from the Book reader (its day / night / AMOLED shelf). */
class ListenColors(val bg: Color, val ink: Color, val sub: Color, val card: Color, val accent: Color, val onAccent: Color)

private fun clock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0); val h = s / 3600
    return if (h > 0) "%d:%02d:%02d".format(h, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}
private fun model(src: String?): Any? = src?.let { if (it.startsWith("/")) File(it) else it }

@Composable
private fun Cover(src: String?, title: String, modifier: Modifier, corner: Int = 10) {
    Box(modifier.clip(RoundedCornerShape(corner.dp)).background(Color(0xFF000000 or (title.hashCode().toLong() and 0x7F7F7F) + 0x202020)), contentAlignment = Alignment.Center) {
        Text(title.take(1).uppercase(), color = Color.White.copy(alpha = .8f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
        if (src != null) AsyncImage(model(src), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun IconBtn(icon: String, tint: Color, size: Int = 22, onClick: () -> Unit) {
    Box(Modifier.size((size + 18).dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) { PIcon(icon, tint, size.dp) }
}

/**
 * The listening page of the Book reader: audiobooks on the phone (and added ones), the podcasts followed and the podcast search.
 * [shelf] is the reader's text books (uri to title), so an audiobook can be tied to its text; [onOpenBook] opens one of them in the reader.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun ListenPage(col: ListenColors, mode: Int, shelf: List<Pair<String, String>>, onOpenBook: (String) -> Unit, onPlayer: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val tab = mode
    var books by remember { mutableStateOf(ListenStore.books(ctx)) }
    var scanning by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<LItem?>(null) }
    var linkFor by remember { mutableStateOf<LItem?>(null) }
    var show by remember { mutableStateOf<LShow?>(null) }
    LaunchedEffect(Unit) { if (books.isEmpty()) { scanning = true; books = withContext(Dispatchers.IO) { runCatching { ListenStore.scan(ctx) }.getOrDefault(emptyList()) }; scanning = false } }
    val pick = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenMultipleDocuments()) { uris ->
        scope.launch { withContext(Dispatchers.IO) { ListenStore.addPicked(ctx, uris) }; books = ListenStore.books(ctx) }
    }
    show?.let { s -> BackHandler { show = null }; ShowPage(col, s, onBack = { show = null }, onPlayer = onPlayer); return }

    Column(Modifier.fillMaxSize()) {
        if (tab == 0) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Audiobooks", "Sesli kitaplar"), color = col.ink, fontSize = 18.sp, modifier = Modifier.weight(1f).padding(start = 4.dp))
            IconBtn("refresh", col.ink) { scope.launch { scanning = true; books = withContext(Dispatchers.IO) { runCatching { ListenStore.scan(ctx) }.getOrDefault(books) }; scanning = false } }
            IconBtn("add", col.ink) { pick.launch(arrayOf("audio/*")) }
        } else Text(tr("Podcasts", "Podcastler"), color = col.ink, fontSize = 18.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp))
        if (tab == 0) {
            if (scanning) Text(tr("Looking for audiobooks…", "Sesli kitaplar aranıyor…"), color = col.sub, fontSize = 12.sp)
            if (books.isEmpty() && !scanning) Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon("book", col.sub, 48.dp)
                Text(tr("No audiobooks in Audiobooks, Download/Audiobooks or Music/Audiobooks", "Audiobooks, Download/Audiobooks veya Music/Audiobooks klasöründe sesli kitap yok"),
                    color = col.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            }
            LazyVerticalGrid(GridCells.Adaptive(110.dp), Modifier.weight(1f), contentPadding = PaddingValues(bottom = 180.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(books.sortedByDescending { ListenStore.lastPlayed(ctx, it.id) }, key = { it.id }) { b ->
                    val pr = ListenStore.progress(ctx, b)
                    Column(Modifier.combinedClickable(onClick = { ListenEngine.play(ctx, b); onPlayer() }, onLongClick = { menuFor = b })) {
                        Box {
                            Cover(b.cover, b.title, Modifier.fillMaxWidth().aspectRatio(1f))
                            if (ListenStore.linkedBook(ctx, b.id) != null) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = .55f)), contentAlignment = Alignment.Center) { PIcon("book", Color.White, 14.dp) }
                            if (ListenEngine.item?.id == b.id) Box(Modifier.align(Alignment.TopStart).padding(5.dp).size(24.dp).clip(CircleShape).background(col.accent), contentAlignment = Alignment.Center) { PIcon(if (ListenEngine.playing) "pause" else "play", col.onAccent, 14.dp) }
                        }
                        if (pr > 0f) Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp).clip(CircleShape).background(col.sub.copy(alpha = .25f))) { Box(Modifier.fillMaxWidth(pr).fillMaxHeight().background(col.accent)) }
                        Text(b.title, color = col.ink, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        Text(listOfNotNull(b.author.ifBlank { null }, clock(b.totalMs).takeIf { b.totalMs > 0 }).joinToString(" · "), color = col.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else PodcastsTab(col, Modifier.weight(1f)) { show = it }
    }

    menuFor?.let { b ->
        ListenMenu(col, b.title, listOfNotNull(
            Triple("play", tr("Play", "Çal")) { ListenEngine.play(ctx, b); onPlayer() },
            ListenStore.linkedBook(ctx, b.id)?.let { u -> Triple("book", tr("Open as book", "Kitap olarak aç")) { onOpenBook(u) } },
            Triple("link", tr("Tie to a text book", "Yazılı kitaba bağla")) { linkFor = b },
            Triple("undo", tr("Start over", "Baştan başla")) { ListenStore.savePosition(ctx, b.id, 0, 0); books = ListenStore.books(ctx) },
            Triple("delete", tr("Remove from list", "Listeden kaldır")) { if (ListenEngine.item?.id == b.id) ListenEngine.stop(ctx); ListenStore.removeBook(ctx, b.id); books = ListenStore.books(ctx) },
        )) { menuFor = null }
    }
    linkFor?.let { b -> LinkDialog(col, b, shelf) { linkFor = null; books = ListenStore.books(ctx) } }
}

@Composable
private fun ListenMenu(col: ListenColors, title: String, items: List<Triple<String, String, () -> Unit>>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.clip(RoundedCornerShape(22.dp)).background(col.card).padding(vertical = 10.dp)) {
            Text(title, color = col.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            items.forEach { (ic, label, act) ->
                Row(Modifier.fillMaxWidth().clickable { onDismiss(); act() }.padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(ic, col.ink, 20.dp)
                    Text(label, color = col.ink, fontSize = 15.sp, modifier = Modifier.padding(start = 14.dp))
                }
            }
        }
    }
}

/** Ties an audiobook to a text book on the shelf (the closest name first). */
@Composable
private fun LinkDialog(col: ListenColors, b: LItem, shelf: List<Pair<String, String>>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val guess = remember(b.id) { ListenStore.guessBook(b.title, shelf) }
    val cur = ListenStore.linkedBook(ctx, b.id)
    val list = remember(shelf) { shelf.sortedByDescending { it.first == guess } }
    Dialog(onDismissRequest = onDone) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(col.card).padding(vertical = 10.dp)) {
            Text(tr("Text book", "Yazılı kitap"), color = col.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            if (shelf.isEmpty()) Text(tr("The shelf is empty", "Raf boş"), color = col.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.height(360.dp)) {
                items(list) { (u, t) ->
                    Row(Modifier.fillMaxWidth().clickable { ListenStore.link(ctx, b.id, u); onDone() }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon(if (u == cur) "check" else "book", if (u == cur || u == guess) col.accent else col.sub, 20.dp)
                        Text(t, color = col.ink, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 14.dp))
                    }
                }
            }
            if (cur != null) Row(Modifier.fillMaxWidth().clickable { ListenStore.link(ctx, b.id, null); onDone() }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("close", col.sub, 20.dp); Text(tr("Untie", "Bağlantıyı kaldır"), color = col.ink, fontSize = 14.sp, modifier = Modifier.padding(start = 14.dp))
            }
        }
    }
}

// ---- podcasts ----

@Composable
private fun PodcastsTab(col: ListenColors, modifier: Modifier, onShow: (LShow) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LShow>?>(null) }
    var top by remember { mutableStateOf<List<LShow>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    val subs = remember(results) { ListenStore.shows(ctx) }
    LaunchedEffect(Unit) { top = withContext(Dispatchers.IO) { runCatching { ListenStore.top() }.getOrDefault(emptyList()) } }
    fun go() {
        val s = q.trim(); if (s.isEmpty()) { results = null; return }
        busy = true; err = ""
        scope.launch {
            // an RSS address is followed straight away
            if (s.startsWith("http")) {
                val f = withContext(Dispatchers.IO) { ListenStore.feed(ctx, s) }
                busy = false
                if (f == null) err = tr("No podcast at this address", "Bu adreste podcast yok") else onShow(f.first)
                return@launch
            }
            val r = withContext(Dispatchers.IO) { runCatching { ListenStore.search(s) }.getOrNull() }
            busy = false
            if (r == null) err = tr("No connection", "Bağlantı yok") else results = r
        }
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(col.card).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("search", col.sub, 20.dp)
            Box(Modifier.weight(1f).padding(start = 10.dp)) {
                if (q.isEmpty()) Text(tr("Podcast name or RSS address", "Podcast adı veya RSS adresi"), color = col.sub, fontSize = 15.sp)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = col.ink, fontSize = 15.sp), cursorBrush = SolidColor(col.ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { go() }), modifier = Modifier.fillMaxWidth())
            }
            if (q.isNotEmpty()) IconBtn("close", col.sub, 18) { q = ""; results = null }
        }
        if (busy) Text(tr("Searching…", "Aranıyor…"), color = col.sub, fontSize = 12.sp)
        if (err.isNotEmpty()) Text(err, color = col.sub, fontSize = 12.sp)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 180.dp)) {
            val r = results
            if (r != null) items(r, key = { "r" + it.feed }) { s -> ShowRow(col, s) { onShow(s) } }
            else {
                if (subs.isNotEmpty()) {
                    item { Text(tr("Following", "Takip edilenler"), color = col.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp)) }
                    items(subs, key = { "s" + it.feed }) { s -> ShowRow(col, s) { onShow(s) } }
                }
                if (top.isNotEmpty()) {
                    item { Text(tr("Popular", "Popüler"), color = col.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)) }
                    items(top, key = { "t" + it.feed }) { s -> ShowRow(col, s) { onShow(s) } }
                }
            }
        }
    }
}

@Composable
private fun ShowRow(col: ListenColors, s: LShow, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(s.image.ifBlank { null }, s.title, Modifier.size(58.dp), 10)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(s.title, color = col.ink, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(s.author, color = col.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One podcast: follow, its episodes (play, download, played). */
@Composable
private fun ShowPage(col: ListenColors, s0: LShow, onBack: () -> Unit, onPlayer: () -> Unit) {
    val ctx = LocalContext.current
    var s by remember { mutableStateOf(s0) }
    var eps by remember { mutableStateOf<List<LEpisode>?>(null) }
    var following by remember { mutableStateOf(ListenStore.follows(ctx, s0.feed)) }
    var tick by remember { mutableStateOf(0) }
    var openDesc by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(s0.feed) {
        // the cached copy first (at once, even offline), then the fresh one
        withContext(Dispatchers.IO) { ListenStore.feed(ctx, s0.feed, fresh = false) }?.let { (sh, e) -> eps = e; if (sh.title.isNotBlank()) s = sh.copy(image = sh.image.ifBlank { s0.image }) }
        withContext(Dispatchers.IO) { ListenStore.feed(ctx, s0.feed) }?.let { (sh, e) -> eps = e; if (sh.title.isNotBlank()) s = sh.copy(image = sh.image.ifBlank { s0.image }) }
        if (eps == null) eps = emptyList()
    }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBtn("back", col.ink, 24, onBack)
            Text(s.title, color = col.ink, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 180.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(s.image.ifBlank { null }, s.title, Modifier.size(110.dp), 14)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(s.title, color = col.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(s.author, color = col.sub, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(if (following) col.card else col.accent).clickable {
                            if (following) ListenStore.unfollow(ctx, s.feed) else ListenStore.follow(ctx, s); following = !following
                        }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(if (following) "check" else "add", if (following) col.ink else col.onAccent, 18.dp)
                            Text(if (following) tr("Following", "Takipte") else tr("Follow", "Takip et"), color = if (following) col.ink else col.onAccent, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
            val e = eps
            if (e == null) item { Text(tr("Loading…", "Yükleniyor…"), color = col.sub, fontSize = 13.sp) }
            else if (e.isEmpty()) item { Text(tr("No episodes", "Bölüm yok"), color = col.sub, fontSize = 13.sp) }
            else items(e, key = { it.guid }) { ep ->
                val it0 = remember(ep.guid, tick) { ListenStore.episodeItem(s, ep) }
                val local = !it0.tracks.first().uri.startsWith("http")
                val done = remember(ep.guid, tick) { ListenStore.played(ctx, it0.id) }
                val now = ListenEngine.item?.id == it0.id
                Column(Modifier.fillMaxWidth().clickable { openDesc = if (openDesc == ep.guid) null else ep.guid }.padding(vertical = 10.dp)) {
                    Text(listOfNotNull(if (ep.date > 0) java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(ep.date)) else null,
                        if (ep.durMs > 0) clock(ep.durMs) else null).joinToString(" · "), color = col.sub, fontSize = 11.sp)
                    Text(ep.title, color = if (done) col.sub else col.ink, fontSize = 15.sp, fontWeight = if (now) FontWeight.Bold else FontWeight.Normal, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (openDesc == ep.guid && ep.desc.isNotBlank()) Text(ep.desc, color = col.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(col.accent).clickable {
                            if (now) ListenEngine.toggle() else { ListenEngine.play(ctx, it0); onPlayer() }
                        }, contentAlignment = Alignment.Center) { PIcon(if (now && ListenEngine.playing) "pause" else "play", col.onAccent, 20.dp) }
                        val pr = ListenStore.progress(ctx, it0)
                        if (pr > 0f && !done) Box(Modifier.padding(start = 10.dp).width(60.dp).height(3.dp).clip(CircleShape).background(col.sub.copy(alpha = .25f))) { Box(Modifier.fillMaxWidth(pr).fillMaxHeight().background(col.accent)) }
                        Spacer(Modifier.weight(1f))
                        IconBtn(if (done) "check" else "view", if (done) col.accent else col.sub, 20) { ListenStore.setPlayed(ctx, it0.id, !done); tick++ }
                        if (local) IconBtn("delete", col.sub, 20) { runCatching { ListenStore.episodeFile(s, ep).delete() }; tick++ }
                        else IconBtn("download", col.sub, 20) { ListenStore.download(ctx, s, ep) }
                    }
                }
            }
        }
    }
}

// ---- the small bar and the player ----

/** The bar over the bottom of the reader while something plays: tap opens the player. */
@Composable
fun BoxScope.ListenMiniBar(col: ListenColors, bottom: Int, onOpen: () -> Unit) {
    val i = ListenEngine.item ?: return
    val ctx = LocalContext.current
    var pos by remember { mutableFloatStateOf(0f) }
    com.umutk.pulse.LaunchedVisible(i.id, ListenEngine.playing) { while (true) { val d = ListenEngine.durationMs; pos = if (d > 0) ListenEngine.positionMs.toFloat() / d else 0f; delay(1000) } }
    Column(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bottom.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(col.card).clickable { onOpen() }) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(i.cover, i.title, Modifier.size(44.dp), 8)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(i.title, color = col.ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (i.tracks.size > 1) i.tracks.getOrNull(ListenEngine.index)?.title.orEmpty() else i.author, color = col.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconBtn("undo", col.ink, 20) { ListenEngine.back15() }
            IconBtn(if (ListenEngine.playing) "pause" else "play", col.ink, 24) { ListenEngine.toggle() }
            IconBtn("close", col.sub, 18) { ListenEngine.stop(ctx) }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(col.sub.copy(alpha = .2f))) { Box(Modifier.fillMaxWidth(pos.coerceIn(0f, 1f)).fillMaxHeight().background(col.accent)) }
    }
}

private val SPEEDS = listOf(.75f, .9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)

/**
 * The player: the cover large, the chapter, the time, back 15 s / forward 30 s, chapters, speed, sleep timer, and "Open as book" (the text book
 * tied to it). Blended: the cover itself, blurred, behind a see-through layer; otherwise the reader's own colour.
 */
@Composable
fun ListenPlayer(col: ListenColors, shelf: List<Pair<String, String>>, onOpenBook: (String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val i = ListenEngine.item
    BackHandler { onClose() }
    if (i == null) { LaunchedEffect(Unit) { onClose() }; return }
    var blended by remember { mutableStateOf(ListenStore.blended(ctx)) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    var chapters by remember { mutableStateOf(false) }
    var speeds by remember { mutableStateOf(false) }
    var sleeps by remember { mutableStateOf(false) }
    var linking by remember { mutableStateOf(false) }
    var sleepLeft by remember { mutableLongStateOf(0L) }
    com.umutk.pulse.LaunchedVisible(i.id) { while (true) { pos = ListenEngine.positionMs; dur = ListenEngine.durationMs; sleepLeft = if (ListenEngine.sleepAt > 0) ListenEngine.sleepAt - android.os.SystemClock.elapsedRealtime() else 0L; delay(500) } }
    val ink = if (blended) Color.White else col.ink
    val sub = if (blended) Color.White.copy(alpha = .7f) else col.sub
    Box(Modifier.fillMaxSize().background(if (blended) Color.Black else col.bg)) {
        if (blended && i.cover != null) {
            // the cover fills the screen, blurred (Android 12+; earlier ones darken it more), under a see-through dark layer
            AsyncImage(model(i.cover), null, Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(60.dp) else Modifier), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .35f), Color.Black.copy(alpha = if (Build.VERSION.SDK_INT >= 31) .55f else .78f)))))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconBtn("down", ink, 24, onClose)
                Text(if (i.podcast) tr("Podcast", "Podcast") else tr("Audiobook", "Sesli kitap"), color = sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                IconBtn("palette", if (blended) ink else sub, 22) { blended = !blended; ListenStore.setBlended(ctx, blended) }
            }
            Spacer(Modifier.weight(.6f))
            Cover(i.cover, i.title, Modifier.fillMaxWidth(.82f).aspectRatio(1f), 18)
            Spacer(Modifier.weight(.5f))
            Text(i.title, color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(i.author.ifBlank { null }, if (i.tracks.size > 1) i.tracks.getOrNull(ListenEngine.index)?.title else null).joinToString(" · "),
                color = sub, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            Slider(dragging ?: if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f, { dragging = it },
                onValueChangeFinished = { dragging?.let { ListenEngine.seekTo((it * dur).toLong()) }; dragging = null },
                colors = SliderDefaults.colors(thumbColor = ink, activeTrackColor = ink, inactiveTrackColor = ink.copy(alpha = .25f)), modifier = Modifier.padding(top = 14.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(clock(dragging?.let { (it * dur).toLong() } ?: pos), color = sub, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                if (i.tracks.size > 1) Text("${ListenEngine.index + 1} / ${i.tracks.size}", color = sub, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text("-" + clock(((dur - pos) / ListenEngine.speed).toLong()), color = sub, fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconBtn("up", if (i.tracks.size > 1) ink else sub.copy(alpha = .3f), 24) { ListenEngine.prev() }
                SkipBtn("undo", "15", ink) { ListenEngine.back15() }
                Box(Modifier.size(72.dp).clip(CircleShape).background(ink).clickable { ListenEngine.toggle() }, contentAlignment = Alignment.Center) {
                    PIcon(if (ListenEngine.playing) "pause" else "play", if (blended) Color.Black else col.bg, 34.dp)
                }
                SkipBtn("redo", "30", ink) { ListenEngine.fwd30() }
                IconBtn("down", if (i.tracks.size > 1) ink else sub.copy(alpha = .3f), 24) { ListenEngine.next() }
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                BottomAct("speed", "%sx".format(if (ListenEngine.speed % 1f == 0f) ListenEngine.speed.toInt().toString() else ListenEngine.speed.toString()), ink, sub) { speeds = true }
                BottomAct("sleep", when { ListenEngine.sleepAt == -1L -> tr("Chapter", "Bölüm"); sleepLeft > 0 -> clock(sleepLeft); else -> tr("Sleep", "Uyku") }, if (ListenEngine.sleepAt != 0L) ink else sub, sub) { sleeps = true }
                if (i.tracks.size > 1) BottomAct("sort", tr("Chapters", "Bölümler"), sub, sub) { chapters = true }
                if (!i.podcast) {
                    val linked = ListenStore.linkedBook(ctx, i.id)
                    BottomAct("book", tr("Book", "Kitap"), if (linked != null) ink else sub, sub) { if (linked != null) onOpenBook(linked) else linking = true }
                }
            }
        }
    }
    if (speeds) ChoiceDialog(col, tr("Speed", "Hız"), SPEEDS.map { "${it}x" }, SPEEDS.indexOf(ListenEngine.speed)) { ix -> speeds = false; if (ix >= 0) ListenEngine.setSpeed(ctx, SPEEDS[ix]) }
    if (sleeps) {
        val mins = listOf(0, 5, 10, 15, 30, 45, 60, 90, -1)
        ChoiceDialog(col, tr("Sleep timer", "Uyku zamanlayıcı"), mins.map { when (it) { 0 -> tr("Off", "Kapalı"); -1 -> tr("End of chapter", "Bölüm sonunda"); else -> tr("$it minutes", "$it dakika") } },
            when (ListenEngine.sleepAt) { 0L -> 0; -1L -> mins.size - 1; else -> -1 }) { ix -> sleeps = false; if (ix >= 0) ListenEngine.sleep(mins[ix]) }
    }
    if (chapters) ChoiceDialog(col, tr("Chapters", "Bölümler"), i.tracks.map { t -> t.title + if (t.durMs > 0) "  ·  " + clock(t.durMs) else "" }, ListenEngine.index) { ix -> chapters = false; if (ix >= 0) ListenEngine.chapter(ix) }
    if (linking) LinkDialog(col, i, shelf) { linking = false; ListenStore.linkedBook(ctx, i.id)?.let(onOpenBook) }
}

@Composable
private fun SkipBtn(icon: String, n: String, ink: Color, onClick: () -> Unit) {
    Box(Modifier.size(56.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        PIcon(icon, ink, 30.dp)
        Text(n, color = ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun BottomAct(icon: String, label: String, ink: Color, sub: Color, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PIcon(icon, ink, 22.dp)
        Text(label, color = sub, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

/** A list of choices with a radio mark (speed, sleep timer, chapters); -1 when dismissed. */
@Composable
private fun ChoiceDialog(col: ListenColors, title: String, options: List<String>, picked: Int, onPick: (Int) -> Unit) {
    Dialog(onDismissRequest = { onPick(-1) }) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(col.card).padding(vertical = 10.dp)) {
            Text(title, color = col.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.height((options.size.coerceAtMost(9) * 48).dp)) {
                itemsIndexed(options) { ix, o ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(ix) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PRadio(ix == picked) { onPick(ix) }
                        Text(o, color = col.ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        }
    }
}
