package com.umutk.pulse.extras.music

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** Puts [hits] into one of the online playlists, or a new one named here. */
@Composable
internal fun OnlinePlaylistPicker(hits: List<OnlineMusic.Hit>, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val names = remember { OnlinePlaylists.names(ctx) }
    var name by remember { mutableStateOf("") }
    fun put(n: String) {
        val added = OnlinePlaylists.add(ctx, n, hits)
        Toast.makeText(ctx, tr("$added added to $n", "$n listesine $added şarkı eklendi"), Toast.LENGTH_SHORT).show()
        onDone()
    }
    BlurAlert(Color(0xFF1C1C1C), onDismissRequest = onDone,
        title = { Text(if (hits.size == 1) hits[0].title else tr("${hits.size} songs", "${hits.size} şarkı"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                names.forEach { n ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { put(n) }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PIcon("music", Color.White, 20.dp)
                        Text(n, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        Text("${OnlinePlaylists.load(ctx, n).size}", color = Color.White.copy(alpha = .6f), fontSize = 13.sp)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .1f)).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
                        if (name.isEmpty()) Text(tr("New playlist", "Yeni çalma listesi"), color = Color.White.copy(alpha = .5f), fontSize = 15.sp)
                        BasicTextField(name, { name = it }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) put(name) }), modifier = Modifier.fillMaxWidth())
                    }
                    Box(Modifier.size(44.dp).clickable(enabled = name.isNotBlank()) { put(name) }, contentAlignment = Alignment.Center) { PIcon("add", Color.White.copy(alpha = if (name.isNotBlank()) 1f else .4f), 22.dp) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text(tr("Close", "Kapat")) } },
    )
}

/** Sends every online song of [hits] to YTXTube's audio downloader (they show in its download list and land in Music, tagged). */
internal fun downloadHits(ctx: android.content.Context, hits: List<OnlineMusic.Hit>) {
    val yt = hits.filter { it.ytId != null }
    var ok = 0
    yt.forEach { h -> if (runCatching { com.umutk.pulse.extras.ytx.YtxDownloadReceiver.send(ctx, h.ytId!!, h.title, h.artist, h.thumb, 0L) }.isSuccess) ok++ }
    Toast.makeText(ctx, if (ok > 0) tr("$ok songs added to downloads", "$ok şarkı indirmelere eklendi") else tr("Nothing to download", "İndirilecek bir şey yok"), Toast.LENGTH_SHORT).show()
}
