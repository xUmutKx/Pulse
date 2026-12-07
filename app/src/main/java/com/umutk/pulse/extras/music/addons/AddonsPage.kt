package com.umutk.pulse.extras.music.addons

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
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
import com.umutk.pulse.PIcon
import com.umutk.pulse.extras.music.MusicPlayerEngine
import com.umutk.pulse.extras.music.Track
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * BitChord's addon page inside Pulse: the addons added (each with its quality pick), a search across them, and on each result
 * play (in Pulse's player) and download (the lossless file into Music/Pulse Lossless). White on the BitChord mesh.
 */
@Composable
fun AddonsPage(engine: MusicPlayerEngine, modifier: Modifier = Modifier, ink: Color = Color.White) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var urls by remember { mutableStateOf(AddonStore.list(ctx)) }
    var newUrl by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var q by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Pair<String, AddonTrack>>>(emptyList()) }
    var progress by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var editing by remember { mutableStateOf(false) }
    var qualityFor by remember { mutableStateOf<String?>(null) }
    val pill = Modifier.clip(RoundedCornerShape(22.dp)).background(ink.copy(alpha = .14f))

    @Composable fun field(v: String, hint: String, on: (String) -> Unit, m: Modifier, done: () -> Unit = {}) {
        BasicTextField(v, on, singleLine = true, modifier = m, textStyle = TextStyle(color = ink, fontSize = 15.sp), cursorBrush = SolidColor(ink),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { done() }, onDone = { done() }),
            decorationBox = { inner -> Box { if (v.isEmpty()) Text(hint, color = ink.copy(alpha = .5f), fontSize = 15.sp); inner() } })
    }
    fun runSearch() {
        if (q.isBlank() || urls.isEmpty()) return
        busy = true; note = null
        scope.launch {
            val all = withContext(Dispatchers.IO) { urls.flatMap { u -> AddonStore.client(ctx, u).search(q).getOrElse { e -> note = (AddonStore.name(ctx, u) ?: AddonClient.redact(u)) + ": " + e.message; emptyList() }.map { u to it } } }
            results = all; busy = false
        }
    }

    Column(modifier) {
        // the search over every addon, the add button beside it
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(pill.weight(1f).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon("search", ink.copy(alpha = .75f), 18.dp)
                field(q, tr("Search lossless", "Kayıpsız ara"), { q = it }, Modifier.weight(1f).padding(start = 10.dp)) { runSearch() }
            }
            Box(Modifier.padding(start = 8.dp).size(44.dp).clip(CircleShape).background(ink.copy(alpha = .14f)).clickable { adding = !adding }, contentAlignment = Alignment.Center) { PIcon("add", ink, 20.dp) }
            Box(Modifier.padding(start = 6.dp).size(44.dp).clip(CircleShape).background(ink.copy(alpha = if (editing) .3f else .14f)).clickable { editing = !editing }, contentAlignment = Alignment.Center) { PIcon("settings", ink, 20.dp) }
        }
        if (adding) Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            field(newUrl, "https://…/manifest.json", { newUrl = it }, pill.weight(1f).padding(horizontal = 14.dp, vertical = 11.dp))
            Box(Modifier.padding(start = 8.dp).size(44.dp).clip(CircleShape).background(ink).clickable(enabled = newUrl.isNotBlank()) {
                val u = newUrl; busy = true
                scope.launch {
                    val m = withContext(Dispatchers.IO) { AddonClient(u).manifest() }
                    m.onSuccess { mf -> AddonStore.add(ctx, u); AddonStore.setName(ctx, AddonClient.normalizeBase(u), mf.displayName); urls = AddonStore.list(ctx); newUrl = ""; adding = false; note = mf.displayName + " ✓" }
                        .onFailure { note = it.message }
                    busy = false
                }
            }, contentAlignment = Alignment.Center) { PIcon("check", Color.Black, 20.dp) }
        }
        // the addons themselves: name, quality, remove
        if (editing || urls.isEmpty()) urls.forEach { u ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).then(pill).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(AddonStore.name(ctx, u) ?: AddonClient.redact(u), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(AddonStore.quality(ctx, u) ?: tr("Best", "En iyi"), color = ink.copy(alpha = .6f), fontSize = 12.sp)
                }
                Box(Modifier.size(34.dp).clip(CircleShape).clickable { qualityFor = u }, contentAlignment = Alignment.Center) { PIcon("tune", ink.copy(alpha = .8f), 18.dp) }
                Box(Modifier.size(34.dp).clip(CircleShape).clickable { AddonStore.remove(ctx, u); urls = AddonStore.list(ctx) }, contentAlignment = Alignment.Center) { PIcon("delete", ink.copy(alpha = .8f), 18.dp) }
            }
        }
        note?.let { Text(it, color = ink.copy(alpha = .7f), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
        if (busy) Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { com.umutk.pulse.PLoader() }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
            items(results, key = { it.first + "|" + it.second.id }) { (u, t) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                    scope.launch {
                        val s = withContext(Dispatchers.IO) { AddonStore.client(ctx, u).stream(t.id) }
                        s.onSuccess { st -> engine.playQueue(listOf(Track(st.url, title = t.title, artist = t.artist, album = t.album, durationSec = t.durationSec ?: -1)), 0) }
                            .onFailure { note = it.message }
                    }
                }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(ink.copy(alpha = .08f))) {
                        t.artwork?.let { a -> coil.compose.AsyncImage(a, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(t.title, color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(t.artist, t.album).filter { it.isNotBlank() }.joinToString(" · "), color = ink.copy(alpha = .65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    // the quality badge: Hi-Res, Lossless, or what the addon says
                    val badge = when { t.isHiRes -> "Hi-Res"; t.isLossless -> "Lossless"; else -> t.audioQuality.ifBlank { t.format }.take(10) }
                    if (badge.isNotBlank()) Text(badge, color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = .18f)).padding(horizontal = 5.dp, vertical = 2.dp))
                    val key = u + "|" + t.id
                    val p = progress[key]
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable(enabled = p == null) {
                        progress = progress + (key to 0f)
                        scope.launch {
                            val r = withContext(Dispatchers.IO) {
                                AddonStore.client(ctx, u).stream(t.id).mapCatching { st -> AddonDownload.save(ctx, t, st) { f -> scope.launch { progress = progress + (key to f) } }.getOrThrow() to st }
                            }
                            progress = progress - key
                            r.onSuccess { (f, st) -> note = "${f.name}  ${st.label}" }.onFailure { note = it.message }
                        }
                    }, contentAlignment = Alignment.Center) {
                        if (p != null) androidx.compose.material3.CircularProgressIndicator(progress = { p.coerceIn(0f, 1f) }, color = ink, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        else PIcon("download", ink, 20.dp)
                    }
                }
            }
        }
    }
    // the qualities the addon offers (its own list), best first; "Best" leaves the choice to the addon's first option
    qualityFor?.let { u ->
        val opts by produceState<List<AddonQuality>>(emptyList(), u) { value = withContext(Dispatchers.IO) { AddonClient(u).manifest().getOrNull()?.qualities.orEmpty() } }
        com.umutk.pulse.WinAlert(onDismissRequest = { qualityFor = null }, title = { Text(tr("Quality", "Kalite")) }, text = {
            Column {
                (listOf<AddonQuality?>(null) + opts).forEach { o ->
                    val pick = { AddonStore.setQuality(ctx, u, o?.value); qualityFor = null }
                    Row(Modifier.fillMaxWidth().clickable { pick() }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.umutk.pulse.PRadio(AddonStore.quality(ctx, u) == o?.value) { pick() }
                        Text(o?.label ?: tr("Best", "En iyi"), color = com.umutk.pulse.T.text, fontSize = 15.sp, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        }, confirmButton = { com.umutk.pulse.PButton(tr("Close", "Kapat")) { qualityFor = null } })
    }
}
