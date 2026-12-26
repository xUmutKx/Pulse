package com.umutk.pulse.files.recent

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.features.FilesPrefs
import com.umutk.pulse.features.exDate
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Full-page Recent view: the files that came to the phone, the newest first and day by day; the bar at the foot parts them by kind, its last place are the files opened in Files. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RecentScreen(onOpen: (File) -> Unit, onClose: () -> Unit, onLong: (File) -> Unit = {}) {
    val ctx = LocalContext.current
    FilesPrefs.load(ctx)
    val opened = remember { RecentStore.list(ctx).map { File(it) }.filter { it.isFile } }
    // the new files come in pages as the list is scrolled: no limit, and no wait for the whole phone to be read
    var arrivals by remember { mutableStateOf<List<RecentStore.Arrival>?>(null) }
    var offset by remember { mutableStateOf(0) }
    var ended by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    suspend fun more() {
        if (loading || ended) return
        loading = true
        try {
            val (page, rows) = withContext(Dispatchers.IO) { RecentStore.arrivalsPage(ctx, offset, 90) }
            offset += rows
            if (rows == 0) ended = true
            arrivals = ((arrivals ?: emptyList()) + page).distinctBy { it.path }
        } finally { loading = false }
    }
    LaunchedEffect(Unit) { more() }
    // when a file picker waits for one kind of file, the others are not listed
    val pickMime = com.umutk.pulse.features.LocalPickMime.current
    var kind by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("all") }
    val states = remember { HashMap<String, androidx.compose.foundation.lazy.LazyListState>() }
    val fits: (File) -> Boolean = { f -> (pickMime == null || com.umutk.pulse.features.pickMatches(pickMime, f)) && (kind == "all" || kind == "opened" || com.umutk.pulse.features.exFilterOk(f, kind, false)) }
    // pictures and videos lie side by side, the rest in rows
    val tiles = kind == "images" || kind == "videos"

    Column(Modifier.fillMaxSize().background(T.panel)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { onClose() }, contentAlignment = Alignment.Center) { com.umutk.pulse.features.FilesIc("back", T.text, 24.dp) }
            Text(tr("Recent", "Son"), Modifier.padding(start = 4.dp).weight(1f), color = T.text, fontSize = 18.sp)
        }
        val shown = remember(arrivals, kind, pickMime) { if (kind == "opened") opened.filter(fits).map { RecentStore.Arrival(it.path, it.name, 0L) } else arrivals?.filter { fits(File(it.path)) } }
        val days = remember(shown) { shown?.groupBy { if (it.addedMs == 0L) "" else day(it.addedMs) }.orEmpty() }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = states.getOrPut(kind) { androidx.compose.foundation.lazy.LazyListState() }) {
            if (shown != null && shown.isEmpty() && (ended || kind == "opened")) item { Empty(if (kind != "opened" && !RecentStore.canListAll(ctx)) tr("No access", "Erişim yok") else tr("Nothing yet", "Henüz yok")) }
            days.forEach { (d, l) ->
                if (d.isNotEmpty()) item(key = "day $d") { Head(d) }
                if (tiles) items(l.chunked(4), key = { it[0].path }) { r ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                        r.forEach { a -> val f = File(a.path)
                            Box(Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(6.dp)).background(T.sub.copy(alpha = .14f)).combinedClickable(onClick = { onOpen(f) }, onLongClick = { onLong(f) }), contentAlignment = Alignment.Center) {
                                val th = com.umutk.pulse.features.exThumb(f)
                                if (th != null) androidx.compose.foundation.Image(th, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else com.umutk.pulse.features.FileTypeBadge(f, size = 34.dp)
                            } }
                        repeat(4 - r.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                else items(l, key = { it.path }) { a -> val f = File(a.path); Entry(f, f.parentFile?.name.orEmpty(), exDate(if (a.addedMs == 0L) f.lastModified() else a.addedMs, FilesPrefs.dateFmt), { onOpen(f) }, { onLong(f) }) }
            }
            // the end of what is loaded: reaching it reads the next page
            if (!ended && kind != "opened") item(key = "more") { LaunchedEffect(offset, loading) { if (!loading) more() }; Box(Modifier.fillMaxWidth().height(40.dp)) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(T.sub.copy(alpha = .22f)))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            RECENT_KINDS.forEach { (id, label, ic) -> val on = kind == id; val c = if (on) com.umutk.pulse.Look.accent else T.sub
                Column(Modifier.weight(1f).clickable { kind = id }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    com.umutk.pulse.features.FilesIc(ic, c, 22.dp); Text(label, color = c, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

/** Today, yesterday, or the date itself. */
private fun day(ms: Long): String = when {
    android.text.format.DateUtils.isToday(ms) -> tr("Today", "Bugün")
    android.text.format.DateUtils.isToday(ms + android.text.format.DateUtils.DAY_IN_MILLIS) -> tr("Yesterday", "Dün")
    else -> java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(java.util.Date(ms))
}

private val RECENT_KINDS get() = listOf(
    Triple("all", tr("All", "Hepsi"), "filter"), Triple("images", tr("Pictures", "Resim"), "image"), Triple("videos", tr("Videos", "Video"), "video"), Triple("audio", tr("Audio", "Ses"), "music"),
    Triple("docs", tr("Docs", "Belge"), "document"), Triple("archives", tr("Archives", "Arşiv"), "zip"), Triple("apks", "APK", "apps"), Triple("opened", tr("Opened", "Açılan"), "history"))

@Composable
private fun Head(t: String) = Text(t, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp), color = T.sub, fontSize = 12.sp)

@Composable
private fun Empty(t: String) = Text(t, Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp), color = T.sub, fontSize = 13.sp)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun Entry(file: File, folder: String, date: String, onClick: () -> Unit, onLong: () -> Unit = {}) {
    val name = file.name
    Row(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLong).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            val th = com.umutk.pulse.features.exThumb(file)
            if (th != null) {
                androidx.compose.foundation.Image(th, null, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                com.umutk.pulse.features.FileTypeBadge(file, Modifier.align(Alignment.BottomEnd).padding(2.dp), 18.dp)
            } else com.umutk.pulse.features.FileTypeBadge(file, size = 40.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(folder, date).filter { it.isNotEmpty() }.joinToString("  ·  "), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
