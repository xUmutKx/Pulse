package com.umutk.pulse.extras.music

import android.content.Context
import android.media.RingtoneManager
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.extras.music.poweramp.songName
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The one window of the song actions and the pages it leads to, shared by every skin: any screen calls [open] and [SongMenuHost] draws it in the current look. */
object SongMenus {
    var track by mutableStateOf<Track?>(null)
        private set
    var page by mutableStateOf<String?>(null)
        private set

    fun open(t: Track?, p: String = "menu") { track = t; page = p }
    fun show(p: String) { page = p }
    fun close() { page = null }
}

/** A list row that plays on a tap and opens the song menu when held. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.songClick(track: Track, onClick: () -> Unit): Modifier = combinedClickable(onClick = onClick, onLongClick = { SongMenus.open(track) })

private fun toast(c: Context, text: String) = Toast.makeText(c.applicationContext, text, Toast.LENGTH_SHORT).show()

/** 1:02.3 */
private fun precise(ms: Long): String = "%d:%02d.%d".format(ms / 60000, ms / 1000 % 60, ms % 1000 / 100)

@Composable
internal fun MenuRow(icon: String, label: String, sub: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, T.text, 20.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun MenuTitle(text: String) = Text(text, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)

@Composable
fun SongMenuHost() {
    val page = SongMenus.page ?: return
    val t = SongMenus.track
    when (page) {
        "servers" -> ServersDialog()
        "scrobble" -> ScrobbleDialog()
        "cast" -> CastDialog()
        "menu" -> if (t != null) { if (T.material) com.umutk.pulse.extras.music.poweramp.SongSheet(t) { SongMenus.close() } else SongMenu(t) }
        "info" -> if (t != null) com.umutk.pulse.extras.music.poweramp.SongInfo(t) { SongMenus.close() }
        "ab" -> if (t != null) AbDialog(t)
        "marks" -> if (t != null) MarksDialog(t)
        "ring" -> if (t != null) RingDialog(t)
        "split" -> if (t != null) SplitDialog(t)
    }
}

/** A long sound with many songs in it: cut it into them, or leave it whole. While it is cut the window may be closed, it goes on. */
@Composable
private fun SplitDialog(t: Track) {
    val c = LocalContext.current; val engine = remember { MusicPlayerEngine.get(c) }; val at by SongCutter.progress.collectAsState(); var busy by remember(t.path) { mutableStateOf(at >= 0) }
    WinAlert(onDismissRequest = { SongMenus.close() }, title = { MenuTitle(tr("Split into songs", "Şarkılara ayır")) },
        text = { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(t.songName(), color = T.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (busy) com.umutk.pulse.PProgress(if (at < 0) null else at / 100f) } },
        confirmButton = { if (!busy) PButton(tr("Split", "Ayır")) { busy = true; engine.splitIntoSongs(t, true) { n -> toast(c, if (n == 0) tr("It is one song", "Tek şarkı") else tr("$n songs", "$n şarkı")); if (SongMenus.page == "split") SongMenus.close() } } },
        dismissButton = { if (busy) PButton(tr("Stop", "Durdur")) { SongCutter.stop = true; SongMenus.close() } else PButton(tr("As one", "Tek parça")) { SongCutter.refuse(c, SongCutter.key(t.path)); SongMenus.close() } })
}

/** Plays [t] if it is not the song playing: the queue's copy when it is there, after the current song otherwise. */
internal fun playThis(engine: MusicPlayerEngine, t: Track) {
    val p = engine.player
    if (p.currentMediaItem?.mediaId == t.path) return
    val at = (0 until p.mediaItemCount).firstOrNull { p.getMediaItemAt(it).mediaId == t.path }
    if (at != null) engine.playAt(at)
    else if (p.mediaItemCount == 0) engine.playQueue(listOf(t))
    else { engine.playNext(t); engine.next(); engine.play() }
}

@Composable
private fun SongMenu(t: Track) {
    val c = LocalContext.current
    val engine = remember { MusicPlayerEngine.get(c) }
    val local = t.path.startsWith("/") || t.path.startsWith("content:") || OfflineCache.uriFor(Chapters.real(t.path)) != null
    val current = engine.player.currentMediaItem?.mediaId == t.path
    val edit = com.umutk.pulse.extras.ui.rememberMenuEdit("music")
    WinAlert(
        onDismissRequest = { SongMenus.close() },
        title = { MenuTitle(t.songName()) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                // key, icon, label, action: held, each one can be put away (extras/ui/MenuEdit.kt)
                val rows = buildList<SongAct> {
                    if (!current) {
                        add(SongAct("next", "forward", tr("Play next", "Sıradaki olarak çal")) { engine.playNext(t); SongMenus.close() })
                        add(SongAct("queue", "add", tr("Add to queue", "Sıraya ekle")) { engine.addToQueue(t); SongMenus.close() })
                    }
                    add(SongAct("similar", "compass", tr("Similar songs next", "Sırada benzer şarkılar")) {
                        SongMenus.close()
                        OnlineMusic.startSimilar(c, t.path, t.songName(), t.artist.orEmpty()) { ok -> if (!ok) toast(c, tr("No similar song found", "Benzer şarkı bulunamadı")) }
                    })
                    add(SongAct("ab", "rotate", tr("Repeat a part", "Bir bölümü tekrarla")) { playThis(engine, t); SongMenus.show("ab") })
                    add(SongAct("marks", "bookmark", tr("Bookmarks", "Yer imleri")) { SongMenus.show("marks") })
                    if (!Chapters.isChapter(t.path)) add(SongAct("split", "cut", tr("Split into songs", "Şarkılara ayır")) {
                        SongMenus.open(t, "split")
                    })
                    if (local) add(SongAct("ring", "bell", tr("Set as ringtone", "Zil sesi yap")) { SongMenus.show("ring") })
                    add(SongAct("cast", "wifi", if (Caster.active) Caster.device?.name.orEmpty() else tr("Play on TV or speaker", "TV veya hoparlörde çal")) { if (!current) playThis(engine, t); SongMenus.show("cast") })
                }
                val away = edit.putAway(rows) { it.key }
                edit.shown(rows) { it.key }.forEach { SongActRow(it, edit) }
                com.umutk.pulse.extras.ui.MenuEditBar(edit, away.size, T.text)
                if (edit.editing || edit.showHidden) away.forEach { SongActRow(it, edit) }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { SongMenus.close() } },
    )
}

private class SongAct(val key: String, val icon: String, val label: String, val run: () -> Unit)

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun SongActRow(a: SongAct, edit: com.umutk.pulse.extras.ui.MenuEdit) {
    val closed = a.key in edit.hidden
    Row(Modifier.fillMaxWidth().combinedClickable(onLongClick = { edit.editing = true }) { if (edit.editing) edit.toggle(a.key) else a.run() }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(a.icon, if (closed) T.sub else T.text, 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(a.label, Modifier.weight(1f), color = if (closed) T.sub else T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (edit.editing) com.umutk.pulse.extras.ui.MenuEye(closed, T.text)
    }
}

/** The whole song as a bar with the chosen part and two handles; the handle nearer to the finger moves. */
@Composable
private fun RangeBar(duration: Long, a: Long, b: Long, position: Long, onChange: (Long, Long) -> Unit) {
    val ink = T.text
    val accent = Look.accent.copy(alpha = 1f)
    val from by rememberUpdatedState(a)
    val to by rememberUpdatedState(b)
    val total by rememberUpdatedState(duration.coerceAtLeast(1L))
    val set by rememberUpdatedState(onChange)
    var first by remember { mutableStateOf(true) }
    var x by remember { mutableStateOf(0f) }
    Canvas(
        Modifier.fillMaxWidth().height(52.dp).pointerInput(Unit) {
            val pad = 12.dp.toPx()
            fun at(px: Float) = (((px - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f) * total).toLong()
            detectDragGestures(
                onDragStart = { x = it.x; val v = at(it.x); first = kotlin.math.abs(v - from) <= kotlin.math.abs(v - to) },
                onDrag = { change, d ->
                    change.consume()
                    x += d.x
                    val v = at(x)
                    if (first) set(v.coerceAtMost(to - 500L).coerceAtLeast(0L), to) else set(from, v.coerceAtLeast(from + 500L).coerceAtMost(total))
                },
            )
        },
    ) {
        val pad = 12.dp.toPx()
        val w = size.width - 2 * pad
        fun px(v: Long) = pad + w * (v.toFloat() / total).coerceIn(0f, 1f)
        val mid = size.height / 2
        val h = 6.dp.toPx()
        drawRoundRect(ink.copy(alpha = .2f), Offset(pad, mid - h / 2), Size(w, h), CornerRadius(h / 2))
        drawRect(accent, Offset(px(a), mid - h / 2), Size((px(b) - px(a)).coerceAtLeast(1f), h))
        drawRect(ink.copy(alpha = .8f), Offset(px(position) - 1.dp.toPx(), mid - 10.dp.toPx()), Size(2.dp.toPx(), 20.dp.toPx()))
        val hw = 6.dp.toPx()
        for (v in longArrayOf(a, b)) drawRoundRect(accent, Offset(px(v) - hw / 2, mid - 18.dp.toPx()), Size(hw, 36.dp.toPx()), CornerRadius(hw / 2))
    }
}

/** One end of the range: its time, fine steps, and "here" (the playing position). */
@Composable
private fun NudgeRow(label: String, value: Long, here: Long?, onChange: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$label  ${precise(value)}", color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (here != null) androidx.compose.foundation.layout.Box(Modifier.size(40.dp).clickable { onChange(here) }, contentAlignment = Alignment.Center) { PIcon("pin", T.text, 18.dp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((text, step) in listOf("−1" to -1000L, "−0.1" to -100L, "+0.1" to 100L, "+1" to 1000L)) PButton(text, Modifier.weight(1f), compact = true) { onChange(value + step) }
        }
    }
}

/** The playing position, read ten times a second. */
@Composable
private fun playingPosition(engine: MusicPlayerEngine): Long {
    var at by remember { mutableLongStateOf(engine.player.currentPosition) }
    LaunchedEffect(Unit) { while (true) { at = engine.player.currentPosition; delay(100) } }
    return at
}

@Composable
private fun AbDialog(t: Track) {
    val c = LocalContext.current
    val engine = remember { MusicPlayerEngine.get(c) }
    val at = playingPosition(engine)
    val dur = engine.player.duration.takeIf { it > 0 && engine.player.currentMediaItem?.mediaId == t.path } ?: 0L
    val start = remember { AbRepeat.saved(c, t.path) }
    var a by remember { mutableLongStateOf(start?.first ?: engine.player.currentPosition) }
    var b by remember { mutableLongStateOf(start?.second ?: (engine.player.currentPosition + 15_000L)) }
    fun set(na: Long, nb: Long) {
        val top = if (dur > 0) dur - 300L else Long.MAX_VALUE
        a = na.coerceIn(0L, (top - 500L).coerceAtLeast(0L))
        b = nb.coerceIn(a + 500L, top.coerceAtLeast(a + 500L))
        // a running repeat follows the handles at once
        if (AbRepeat.isOn(t.path)) AbRepeat.on(c, t.path, a, b)
    }
    LaunchedEffect(dur) { if (dur > 0) set(a, b) }
    WinAlert(
        onDismissRequest = { SongMenus.close() },
        title = { MenuTitle(t.songName()) },
        text = {
            Column {
                if (dur > 0) RangeBar(dur, a, b, at) { na, nb -> set(na, nb) }
                NudgeRow("A", a, at) { set(it, b) }
                NudgeRow("B", b, at) { set(a, it) }
            }
        },
        confirmButton = {
            PButton(tr("Repeat", "Tekrarla"), compact = true) {
                AbRepeat.on(c, t.path, a, b)
                engine.seekTo(a.toInt()); engine.play()
                SongMenus.close()
            }
        },
        dismissButton = { PButton(if (AbRepeat.isOn(t.path)) tr("Stop repeating", "Tekrarı bitir") else tr("Cancel", "Vazgeç"), compact = true) { AbRepeat.off(); SongMenus.close() } },
    )
}

@Composable
private fun MarksDialog(t: Track) {
    val c = LocalContext.current
    val engine = remember { MusicPlayerEngine.get(c) }
    var rev by remember { mutableIntStateOf(0) }
    val marks = remember(rev) { Bookmarks.all(c, t.path) }
    val current = engine.player.currentMediaItem?.mediaId == t.path
    val edit = com.umutk.pulse.extras.ui.rememberMenuEdit("music")
    WinAlert(
        onDismissRequest = { SongMenus.close() },
        title = { MenuTitle(t.songName()) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                if (current) MenuRow("add", tr("Mark this place", "Burayı işaretle")) { Bookmarks.add(c, t.path, engine.player.currentPosition); rev++ }
                for (m in marks) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(precise(m.ms) + if (m.note.isEmpty()) "" else "  " + m.note, color = T.text, fontSize = 15.sp,
                        modifier = Modifier.weight(1f).clickable { playThis(engine, t); engine.seekTo(m.ms.toInt()); engine.play(); SongMenus.close() }.padding(vertical = 12.dp))
                    androidx.compose.foundation.layout.Box(Modifier.size(40.dp).clickable { Bookmarks.remove(c, t.path, m.ms); rev++ }, contentAlignment = Alignment.Center) { PIcon("delete", T.text, 18.dp) }
                }
                if (marks.isEmpty() && !current) Text(tr("No bookmarks", "Yer imi yok"), color = T.sub, fontSize = 14.sp)
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { SongMenus.close() } },
    )
}

@Composable
private fun RingDialog(t: Track) {
    val c = LocalContext.current
    val engine = remember { MusicPlayerEngine.get(c) }
    val at = playingPosition(engine)
    val current = engine.player.currentMediaItem?.mediaId == t.path
    val dur = remember(current) {
        engine.player.duration.takeIf { current && it > 0 } ?: Chapters.range(t.path)?.let { (from, to) -> (to - from).takeIf { it > 0 } }
            ?: (AlbumIndex.full(t).durationSec * 1000L).takeIf { it > 0 } ?: 30_000L
    }
    var a by remember { mutableLongStateOf(if (current) engine.player.currentPosition.coerceAtMost((dur - 1000L).coerceAtLeast(0L)) else 0L) }
    var b by remember { mutableLongStateOf(minOf(a + 30_000L, dur)) }
    var type by remember { mutableIntStateOf(RingtoneManager.TYPE_RINGTONE) }
    var busy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun set(na: Long, nb: Long) { a = na.coerceIn(0L, (dur - 500L).coerceAtLeast(0L)); b = nb.coerceIn(a + 500L, dur.coerceAtLeast(a + 500L)) }
    WinAlert(
        onDismissRequest = { if (!busy) SongMenus.close() },
        title = { MenuTitle(t.songName()) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                RangeBar(dur, a, b, if (current) at else 0L) { na, nb -> set(na, nb) }
                NudgeRow("A", a, if (current) at else null) { set(it, b) }
                NudgeRow("B", b, if (current) at else null) { set(a, it) }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PChip(type == RingtoneManager.TYPE_RINGTONE, tr("Ringtone", "Zil")) { type = RingtoneManager.TYPE_RINGTONE }
                    PChip(type == RingtoneManager.TYPE_NOTIFICATION, tr("Notification", "Bildirim")) { type = RingtoneManager.TYPE_NOTIFICATION }
                    PChip(type == RingtoneManager.TYPE_ALARM, tr("Alarm", "Alarm")) { type = RingtoneManager.TYPE_ALARM }
                }
            }
        },
        confirmButton = {
            PButton(if (busy) "…" else tr("Set", "Ayarla"), compact = true) {
                if (busy) return@PButton
                if (!RingtoneCut.canSet(c)) { RingtoneCut.askPermission(c); return@PButton }
                busy = true
                scope.launch {
                    val error = RingtoneCut.cut(c, t.path, t.songName(), a, b, type)
                    busy = false
                    toast(c, error ?: tr("Set", "Ayarlandı"))
                    if (error == null) SongMenus.close()
                }
            }
        },
        dismissButton = { PButton(tr("Cancel", "Vazgeç"), compact = true) { SongMenus.close() } },
    )
}

@Composable
private fun CastDialog() {
    val c = LocalContext.current
    var found by remember { mutableStateOf<List<Caster.Device>?>(null) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) { found = null; found = withContext(Dispatchers.IO) { Caster.discover(c) } }
    WinAlert(
        onDismissRequest = { SongMenus.close() },
        title = { MenuTitle(tr("TV or speaker", "TV veya hoparlör")) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Caster.device?.let { d -> MenuRow("stop", d.name, tr("Stop casting", "Yayını bitir")) { Caster.stop(); SongMenus.close() } }
                val list = found
                if (list == null) Text(tr("Searching…", "Aranıyor…"), color = T.sub, fontSize = 14.sp)
                else if (list.isEmpty()) Text(tr("No DLNA device found on this network", "Bu ağda DLNA cihazı bulunamadı"), color = T.sub, fontSize = 14.sp)
                else for (d in list) if (d.control != Caster.device?.control) MenuRow("play", d.name) { Caster.start(c, d); SongMenus.close() }
                MenuRow("refresh", tr("Search again", "Yeniden ara")) { round++ }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { SongMenus.close() } },
    )
}
