package com.umutk.pulse.extras.notes

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PField
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import java.text.DateFormat
import java.util.Date

/** The icon of a save's source: CTS, keyboard, notes, local AI, or the web. */
fun saveSourceIcon(source: String): String = when (source.lowercase()) {
    "cts", "search", "circle" -> "search"
    "keyboard", "kb" -> "keyboard"
    "notes", "note" -> "notes"
    "ai", "localai", "local_ai" -> "chat"
    "clipboard" -> "clipboard"
    else -> "globe"
}

/** The name of a save's source, short. */
fun saveSourceName(source: String): String = when (saveSourceIcon(source)) {
    "search" -> "CTS"
    "keyboard" -> tr("Keyboard", "Klavye")
    "notes" -> tr("Notes", "Notlar")
    "chat" -> tr("Local AI", "Yerel AI")
    "clipboard" -> tr("Clipboard", "Pano")
    else -> source.ifBlank { tr("Web", "Web") }
}

/**
 * Saved: the shared bookmark and notes saver ([PulseSaves]) that CTS, the keyboard, Notes and the local AI write to.
 * Search, open the link, copy, delete, turn one into a note, or add one.
 */
@Composable
fun SavedView(onBack: () -> Unit, onToNote: (title: String, body: String) -> Unit) {
    val ctx = LocalContext.current
    val fg = T.text
    val sub = T.sub
    var rev by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var dropping by remember { mutableStateOf<PulseSaves.PulseSave?>(null) }
    val list = remember(rev, query) { PulseSaves.search(ctx, query) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LazyColumn(Modifier.fillMaxSize().background(if (NotesBg.black) Color.Black else com.umutk.pulse.pageBg).padding(horizontal = pageGutter)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                NIcon("back", fg, tr("Back", "Geri")) { onBack() }
                Text(tr("Saved", "Kaydedilenler"), color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                NIcon("add", fg, tr("Add", "Ekle")) { adding = true }
            }
            PField(query, { query = it }, tr("Search", "Ara"), Modifier.fillMaxWidth().padding(vertical = 6.dp))
        }
        if (list.isEmpty()) item {
            Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PIcon("bookmark", sub, 40.dp)
                    Text(if (query.isBlank()) tr("Nothing saved", "Kayıt yok") else tr("No results", "Sonuç yok"), color = sub, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        items(list, key = { it.id }) { s ->
            Row(
                Modifier.fillMaxWidth().clickable { if (s.url != null) openUrl(ctx, s.url) else copyNote(ctx, s.text) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PIcon(saveSourceIcon(s.source), fg, 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (s.text.isNotBlank()) Text(s.text, color = fg, fontSize = 15.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (s.url != null) Text(s.url, color = T.accent, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${saveSourceName(s.source)} · ${fmt.format(Date(s.time))}", color = sub, fontSize = 12.sp)
                }
                if (s.url != null) NIcon("open", fg, tr("Open", "Aç")) { openUrl(ctx, s.url) }
                NIcon("copy", fg, tr("Copy", "Kopyala")) { copyNote(ctx, listOfNotNull(s.text.ifBlank { null }, s.url).joinToString("\n")) }
                NIcon("notes", fg, tr("Make a note", "Nota çevir")) {
                    val body = listOfNotNull(s.text.ifBlank { null }, s.url).joinToString("\n\n")
                    val title = s.text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(60) ?: s.url.orEmpty()
                    onToNote(title, body)
                }
                NIcon("delete", fg, tr("Delete", "Sil")) { dropping = s }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(T.line))
        }
    }

    if (adding) NInput(tr("New save", "Yeni kayıt"), tr("Text or link", "Metin veya bağlantı"), "", emptyList(), { v ->
        val t = v.trim()
        if (t.isNotEmpty()) {
            val isUrl = t.startsWith("http://") || t.startsWith("https://")
            PulseSaves.add(ctx, if (isUrl) "" else t, "notes", if (isUrl) t else null)
            rev++
        }
        adding = false
    }, { adding = false })
    dropping?.let { s ->
        com.umutk.pulse.PDialog(tr("Delete?", "Silinsin mi?"), s.text.ifBlank { s.url.orEmpty() }.take(120), tr("Delete", "Sil"), {
            PulseSaves.remove(ctx, s.id); rev++; dropping = null
        }, { dropping = null })
    }
}

private fun openUrl(c: android.content.Context, url: String) {
    runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { noteToast(c, tr("No app can open this", "Bunu açacak uygulama yok")) }
}
