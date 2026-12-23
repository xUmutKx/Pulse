package com.umutk.pulse.extras.ytx

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PCheck
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The row in Library that opens the subscriptions kept on this phone. */
@Composable
internal fun LocalSubsRow(onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("folder", c.primary, 22.dp)
        Text(tr("Subscriptions on this phone", "Bu telefondaki abonelikler"), color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
        Text("${LocalSubs.channels().size}", color = c.onSurfaceVariant, fontSize = 13.sp)
    }
}

/** The corner of YTX's look: square for the Windows looks, round for Material. */
@Composable
private fun corner() = RoundedCornerShape(if (YtxLook.windows) YtxLook.pTheme().radius else 18.dp)

@Composable
private fun IconButton(icon: String, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.size(42.dp).clip(corner()).clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        PIcon(icon, c.onSurface, 20.dp)
    }
}

@Composable
private fun Field(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(modifier.clip(corner()).border(1.dp, c.outline, corner()).padding(horizontal = 12.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(hint, color = c.onSurfaceVariant, fontSize = 14.sp, maxLines = 1)
        BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = c.onSurface, fontSize = 14.sp), cursorBrush = SolidColor(c.primary), modifier = Modifier.fillMaxWidth())
    }
}

/** The subscriptions page: all of them or one group, newest first. */
@Composable
fun LocalSubsScreen(lib: LibraryData, contentPadding: PaddingValues, onBack: () -> Unit, onOpen: (VideoItem) -> Unit) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf("") }
    var manage by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SubGroup?>(null) }
    var adding by remember { mutableStateOf(false) }
    val all = LocalSubs.channels()
    val groups = LocalSubs.groups()
    val group = groups.firstOrNull { it.name == selected }
    val shownChannels = group?.channels ?: all
    val ids = shownChannels.joinToString(",") { it.id }
    val feed = remember(ids) {
        FeedState(scope, cacheKey = "subs_" + ids.hashCode()) { ChannelRss.feed(shownChannels) }.also { if (shownChannels.isNotEmpty()) it.ensureLoaded() }
    }

    Column(Modifier.fillMaxSize().background(c.surface)) {
        BackScreenHeader(onBack = onBack) {
            Text(I18n.t("subscriptions", "Subscriptions"), fontFamily = RoundedHeavy, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = c.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (group != null) IconButton("edit", tr("Edit group", "Grubu düzenle")) { editing = group }
            IconButton("person", tr("Channels", "Kanallar")) { manage = true }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun GroupTab(name: String, label: String) {
                val on = (group?.name ?: "") == name
                Column(Modifier.clip(corner()).clickable { selected = name }.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, color = if (on) c.primary else c.onSurfaceVariant, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    Box(Modifier.padding(top = 4.dp).size(width = 20.dp, height = 3.dp).background(if (on) c.primary else Color.Transparent))
                }
            }
            GroupTab("", tr("All", "Tümü"))
            groups.forEach { GroupTab(it.name, it.name) }
            IconButton("add", tr("New group", "Yeni grup")) { adding = true }
        }
        if (shownChannels.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PIcon("person", c.onSurfaceVariant, 40.dp)
                Text(tr("No channels", "Kanal yok"), color = c.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp))
                ImportButton(Modifier.padding(top = 18.dp))
            }
        } else {
            FeedList(feed, contentPadding, onOpen)
        }
    }

    if (manage) ChannelsDialog(lib) { manage = false }
    if (adding || editing != null) GroupDialog(lib, editing) { saved -> adding = false; editing = null; if (saved != null) selected = saved }
}

/** Picks NewPipe's JSON or Takeout's CSV and adds its channels. */
@Composable
internal fun ImportButton(modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val pick = rememberImportPicker()
    Row(modifier.clip(corner()).clickable { pick() }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon("download", c.primary, 18.dp)
        Text(tr("Import (NewPipe / Takeout)", "İçe aktar (NewPipe / Takeout)"), color = c.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
internal fun rememberImportPicker(): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(com.umutk.pulse.PulsePick.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { r ->
                        val buf = CharArray(2_000_000)
                        var n = 0
                        while (n < buf.size) { val k = r.read(buf, n, buf.size - n); if (k < 0) break; n += k }
                        String(buf, 0, n)
                    }
                    LocalSubs.parseImport(text)
                }.getOrNull()
            }
            val message = if (result == null || result.first.isEmpty()) tr("No channels found in that file", "Bu dosyada kanal bulunamadı")
            else {
                val added = LocalSubs.add(result.first)
                "$added " + tr("channels added", "kanal eklendi") + if (result.second > 0) ", ${result.second} " + tr("skipped", "atlandı") else ""
            }
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

/** The followed channels: open, remove, import, copy the account's. */
@Composable
private fun ChannelsDialog(lib: LibraryData, onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val openChannel = LocalChannelOpener.current
    val channels = LocalSubs.channels()
    LaunchedEffect(Unit) { if (Account.signedIn && lib.channels.isEmpty()) lib.loadChannels() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Channels", "Kanallar"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                ImportButton()
                if (Account.signedIn && lib.channels.isNotEmpty()) Row(
                    Modifier.clip(corner()).clickable { LocalSubs.add(lib.channels.map { SubChannel(it.id, it.name, it.avatar) }) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PIcon("add", c.primary, 18.dp)
                    Text(tr("Add account channels", "Hesaptaki kanalları ekle"), color = c.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
                }
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(channels, key = { it.id }) { ch ->
                        Row(Modifier.fillMaxWidth().clickable { onDismiss(); openChannel(ch.url) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            ChannelAvatar(ch.avatar, ch.name, size = 34)
                            Text(ch.name.ifBlank { ch.id }, color = c.onSurface, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                            IconButton("delete", tr("Remove", "Kaldır")) { LocalSubs.remove(ch.id) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(tr("Close", "Kapat"), color = c.primary) } },
        containerColor = c.surfaceContainerHighest,
    )
}

/** A group's name and its channels. [done] gets the group to show, or null when nothing changes. */
@Composable
private fun GroupDialog(lib: LibraryData, group: SubGroup?, done: (String?) -> Unit) {
    val c = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(group?.name ?: "") }
    val choices = remember(LocalSubs.rev, lib.channels) {
        (LocalSubs.channels() + lib.channels.map { SubChannel(it.id, it.name, it.avatar) } + group?.channels.orEmpty())
            .distinctBy { it.id }.sortedBy { it.name.lowercase() }
    }
    var picked by remember { mutableStateOf(group?.channels?.mapTo(HashSet()) { it.id }?.toSet() ?: emptySet()) }
    LaunchedEffect(Unit) { if (Account.signedIn && lib.channels.isEmpty()) lib.loadChannels() }
    AlertDialog(
        onDismissRequest = { done(null) },
        title = { Text(if (group == null) tr("New group", "Yeni grup") else tr("Edit group", "Grubu düzenle"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                Field(name, tr("Group name", "Grup adı"), Modifier.fillMaxWidth()) { name = it.take(30) }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(choices, key = { it.id }) { ch ->
                        val on = ch.id in picked
                        Row(Modifier.fillMaxWidth().clickable { picked = if (on) picked - ch.id else picked + ch.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PCheck(on, { picked = if (it) picked + ch.id else picked - ch.id })
                            Text(ch.name.ifBlank { ch.id }, color = c.onSurface, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton({
                val clean = name.trim()
                if (clean.isNotEmpty()) { LocalSubs.putGroup(group?.name, SubGroup(clean, choices.filter { it.id in picked })); done(clean) }
            }) { Text(tr("Save", "Kaydet"), color = c.primary) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (group != null) TextButton({ LocalSubs.removeGroup(group.name); done("") }) { Text(tr("Delete", "Sil"), color = c.error) }
                TextButton({ done(null) }) { Text(tr("Cancel", "Vazgeç"), color = c.primary) }
            }
        },
        containerColor = c.surfaceContainerHighest,
    )
}

/** The blocked words: add, remove. */
@Composable
internal fun BlockWordsDialog(onDismiss: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    val rules = BlockWords.current
    fun add() {
        if (text.isNotBlank()) BlockWords.update(rules.on, rules.words + text.split(','))
        text = ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Blocked words", "Engelli kelimeler"), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Field(text, tr("Word", "Kelime"), Modifier.weight(1f)) { text = it }
                    Spacer(Modifier.width(6.dp))
                    IconButton("add", tr("Add", "Ekle")) { add() }
                }
                LazyColumn(Modifier.heightIn(max = 320.dp).padding(top = 8.dp)) {
                    items(rules.words, key = { it }) { w ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(w, color = c.onSurface, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            IconButton("delete", tr("Remove", "Kaldır")) { BlockWords.update(rules.on, rules.words - w) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton({ add(); onDismiss() }) { Text(tr("Done", "Tamam"), color = c.primary) } },
        containerColor = c.surfaceContainerHighest,
    )
}
