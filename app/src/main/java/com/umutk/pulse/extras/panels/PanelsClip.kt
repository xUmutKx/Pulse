package com.umutk.pulse.extras.panels

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.keyboard.ClipItem
import com.umutk.pulse.extras.keyboard.ClipStore
import com.umutk.pulse.extras.keyboard.KbThumbs
import com.umutk.pulse.extras.keyboard.KeyboardPrefs
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The clipboard panel, in the manner of Samsung's clipboard edge: what was copied as cards, newest first and pinned ones on top, a search and a filter.
 * A tap copies the card again and pastes it where the cursor is; held, it can be pinned, shared or deleted. It is the keyboard's own clipboard list
 * (everything copied while Pulse Keyboard is up), and what the phone's clipboard holds now is added when the panel opens.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ClipboardPage(c: Context, st: PStyle, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<ClipItem>?>(null) }
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var menu by remember { mutableStateOf<ClipItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) {
            // the keyboard's settings first: without them the default keep time could drop clips of someone who keeps them forever
            runCatching { KeyboardPrefs.load(c) }
            ClipStore.reload()
            runCatching { ClipStore.load(c) }.getOrDefault(emptyList())
        }
        // the panel's window has the focus now, so the phone lets it read what is on the clipboard
        delay(120)
        val now = withContext(Dispatchers.IO) {
            val t = runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString() }.getOrNull()
            if (t.isNullOrBlank()) null else runCatching { ClipStore.addText(c, t) }.getOrNull()
        }
        if (now != null) items = now
    }
    val all = items
    if (all == null) return
    val shown = all.filter { i ->
        when (filter) {
            "text" -> i.image == null
            "image" -> i.image != null && !i.isFile
            "pinned" -> i.pinned
            else -> true
        } && (q.isBlank() || i.text.contains(q.trim(), ignoreCase = true))
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(20.dp)).background(st.tile).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                PanelGlyph("search", st.sub, 18.dp); Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (q.isEmpty()) Text(tr("Search the clipboard", "Panoda ara"), color = st.sub, fontSize = 14.sp)
                    BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = st.text, fontSize = 14.sp), cursorBrush = SolidColor(st.accent), modifier = Modifier.fillMaxWidth())
                }
            }
            LazyRow(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("all" to tr("All", "Tümü"), "text" to tr("Text", "Metin"), "image" to tr("Pictures", "Resimler"), "pinned" to tr("Pinned", "Sabit"))) { (k, l) ->
                    val on = filter == k
                    Text(l, color = if (on) onAccent(st) else st.text, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) st.accent else st.tile).clickable { filter = k }.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            if (shown.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    PanelGlyph("clipboard", st.sub, 34.dp)
                    Text(if (all.isEmpty()) tr("Nothing copied yet.", "Henüz bir şey kopyalanmadı.") else tr("Nothing here.", "Burada bir şey yok."),
                        color = st.sub, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                }
            } else LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }, contentType = { if (it.image != null && !it.isFile) 1 else 0 }) { i ->
                    ClipCard(i, st, onTap = { use(c, i); close() }, onLong = { menu = i }, onPin = { scope.launch { items = withContext(Dispatchers.IO) { ClipStore.togglePin(c, i.id) } } })
                }
            }
            if (all.any { !it.pinned }) Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                Text(if (confirmClear) tr("Tap again to clear", "Temizlemek için tekrar dokun") else tr("Clear", "Temizle"), color = st.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(st.tile).clickable {
                        if (!confirmClear) { confirmClear = true; scope.launch { delay(2500); confirmClear = false } }
                        else { confirmClear = false; scope.launch { items = withContext(Dispatchers.IO) { ClipStore.clear(c) } } }
                    }.padding(horizontal = 28.dp, vertical = 9.dp))
            }
        }
        menu?.let { m ->
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)).clickable(remember { MutableInteractionSource() }, null) { menu = null }, contentAlignment = Alignment.BottomCenter) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (st.bg == Color.Black) Color(0xFF141414) else st.tile.copy(alpha = 1f)).padding(vertical = 6.dp)) {
                    ClipMenuRow("copy", tr("Copy", "Kopyala"), st) { copy(c, m); menu = null }
                    ClipMenuRow("pin", if (m.pinned) tr("Unpin", "Sabitlemeyi kaldır") else tr("Pin", "Sabitle"), st) { menu = null; scope.launch { items = withContext(Dispatchers.IO) { ClipStore.togglePin(c, m.id) } } }
                    ClipMenuRow("share", tr("Share", "Paylaş"), st) { menu = null; share(c, m); close() }
                    ClipMenuRow("trash", tr("Delete", "Sil"), st) { menu = null; scope.launch { items = withContext(Dispatchers.IO) { ClipStore.delete(c, setOf(m.id)) } } }
                }
            }
        }
    }
}

private fun onAccent(st: PStyle) = if (st.accent.red * .3f + st.accent.green * .59f + st.accent.blue * .11f > .6f) Color.Black else Color.White

/** One card: the text (up to five lines) or the picture, when it was copied, and a pin. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClipCard(i: ClipItem, st: PStyle, onTap: () -> Unit, onLong: () -> Unit, onPin: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(st.tile).combinedClickable(onClick = onTap, onLongClick = onLong)) {
        val path = i.image
        if (path != null && !i.isFile) {
            val pic by produceState<ImageBitmap?>(KbThumbs.cached(path, 480), path) { if (value == null) value = withContext(Dispatchers.IO) { runCatching { KbThumbs.load(path, 480) }.getOrNull() } }
            Box(Modifier.fillMaxWidth().heightIn(min = 90.dp).height(140.dp).background(Color.Black.copy(alpha = .25f)), contentAlignment = Alignment.Center) {
                pic?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: PanelGlyph("image", st.sub, 30.dp)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp), verticalAlignment = Alignment.Top) {
                if (i.isFile) { PanelGlyph("folder", st.sub, 18.dp); Spacer(Modifier.width(8.dp)) }
                Text(i.text.ifBlank { path?.let { File(it).name }.orEmpty() }, color = st.text, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(ago(i.time), color = st.sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).clickable { onPin() }, contentAlignment = Alignment.Center) {
                PanelGlyph("pin", if (i.pinned) st.accent else st.sub.copy(alpha = .6f), 17.dp)
            }
        }
    }
}

@Composable
private fun ClipMenuRow(g: String, t: String, st: PStyle, f: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { f() }.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        PanelGlyph(g, st.text, 20.dp); Spacer(Modifier.width(14.dp)); Text(t, color = st.text, fontSize = 14.sp)
    }
}

private fun ago(t: Long): String {
    val m = ((System.currentTimeMillis() - t) / 60_000L).coerceAtLeast(0)
    return when {
        m < 1 -> tr("Just now", "Az önce")
        m < 60 -> tr("$m min ago", "$m dk önce")
        m < 60 * 24 -> tr("${m / 60} h ago", "${m / 60} sa önce")
        else -> tr("${m / (60 * 24)} d ago", "${m / (60 * 24)} gün önce")
    }
}

private fun clipOf(c: Context, i: ClipItem): ClipData? {
    val path = i.image
    if (path == null) return ClipData.newPlainText("Pulse", i.text)
    val f = File(path).takeIf { it.isFile } ?: return null
    val uri = runCatching { androidx.core.content.FileProvider.getUriForFile(c, "${c.packageName}.files", f) }.getOrNull() ?: return null
    return ClipData.newUri(c.contentResolver, f.name, uri)
}

private fun copy(c: Context, i: ClipItem): Boolean {
    val d = clipOf(c, i) ?: return false
    return runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(d) }.isSuccess
}

/** Copied again, then pasted into the field that has the cursor once the panel is gone (where there is none, it stays on the clipboard). */
private fun use(c: Context, i: ClipItem) {
    if (copy(c, i)) PanelsService.instance?.pasteSoon()
}

private fun share(c: Context, i: ClipItem) {
    val path = i.image
    val send = if (path == null) Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, i.text)
    else {
        val f = File(path).takeIf { it.isFile } ?: return
        val uri = runCatching { androidx.core.content.FileProvider.getUriForFile(c, "${c.packageName}.files", f) }.getOrNull() ?: return
        Intent(Intent.ACTION_SEND).setType(i.mime ?: "image/*").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { c.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
