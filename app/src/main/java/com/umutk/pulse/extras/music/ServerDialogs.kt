package com.umutk.pulse.extras.music

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PChip
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.WinAlert
import com.umutk.pulse.files.remote.Conn
import com.umutk.pulse.files.remote.ConnStore
import com.umutk.pulse.files.remote.RKind
import com.umutk.pulse.files.remote.openFs
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** A labelled text box in the look's own colours; [hidden] for passwords and keys. */
@Composable
private fun Box1(label: String, value: String, hidden: Boolean = false, onChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(label, color = T.sub, fontSize = 12.sp)
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().background(T.text.copy(alpha = .08f)).padding(horizontal = 8.dp, vertical = 10.dp), singleLine = true,
            textStyle = TextStyle(color = T.text, fontSize = 15.sp), cursorBrush = SolidColor(T.text),
            visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        )
    }
}

/** What is open in the server browser: a folder of a saved connection, or a page of the Subsonic server ("", "artist:id", "album:id", "list:id", "search:text"). */
private class Place(val conn: Conn?, val path: String)
private class Entry(val name: String, val icon: String, val place: Place?, val track: Track?)

private fun load(c: android.content.Context, p: Place): List<Entry> {
    val conn = p.conn
    if (conn != null) {
        return openFs(c.applicationContext, conn) { ConnStore.put(c.applicationContext, it) }.use { fs ->
            fs.list(p.path).filter { it.dir || ServerMusic.isAudio(it.name) }.sortedWith(compareBy({ !it.dir }, { it.name.lowercase() })).map { e ->
                if (e.dir) Entry(e.name, "folder", Place(conn, e.path), null)
                else Entry(e.name, "music", null, Track(ServerMusic.path(conn, e.path), e.name.substringBeforeLast('.')))
            }
        }
    }
    fun objects(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).map { a.getJSONObject(it) }
    fun songs(a: JSONArray?) = objects(a).map { o -> ServerMusic.subTrack(c, o).let { Entry(it.title.orEmpty() + (it.artist?.let { n -> " · $n" } ?: ""), "music", null, it) } }
    val arg = p.path.substringAfter(':', "")
    return when (p.path.substringBefore(':')) {
        "artist" -> objects(ServerMusic.sub(c, "getArtist", "id" to arg).getJSONObject("artist").optJSONArray("album")).map { Entry(it.optString("name"), "music", Place(null, "album:" + it.getString("id")), null) }
        "album" -> songs(ServerMusic.sub(c, "getAlbum", "id" to arg).getJSONObject("album").optJSONArray("song"))
        "list" -> songs(ServerMusic.sub(c, "getPlaylist", "id" to arg).getJSONObject("playlist").optJSONArray("entry"))
        "search" -> songs(ServerMusic.sub(c, "search3", "query" to arg, "songCount" to "100").getJSONObject("searchResult3").optJSONArray("song"))
        else -> {
            val lists = objects(ServerMusic.sub(c, "getPlaylists").optJSONObject("playlists")?.optJSONArray("playlist"))
                .map { Entry(it.optString("name"), "listView", Place(null, "list:" + it.getString("id")), null) }
            val artists = objects(ServerMusic.sub(c, "getArtists").getJSONObject("artists").optJSONArray("index")).flatMap { objects(it.optJSONArray("artist")) }
                .map { Entry(it.optString("name"), "person", Place(null, "artist:" + it.getString("id")), null) }
            lists + artists
        }
    }
}

@Composable
internal fun ServersDialog() {
    val c = LocalContext.current
    val engine = remember { MusicPlayerEngine.get(c) }
    var stack by remember { mutableStateOf(listOf<Place>()) }
    var adding by remember { mutableStateOf(false) }
    var rev by remember { mutableIntStateOf(0) }
    val place = stack.lastOrNull()
    var entries by remember { mutableStateOf<List<Entry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(place) {
        entries = null; error = null
        if (place == null) return@LaunchedEffect
        withContext(Dispatchers.IO) { runCatching { load(c, place) } }.fold({ entries = it }, { error = it.message ?: it.javaClass.simpleName })
    }
    if (adding) { AddServer { adding = false; rev++ }; return }
    WinAlert(
        onDismissRequest = { if (stack.isEmpty()) SongMenus.close() else stack = stack.dropLast(1) },
        title = { MenuTitle(tr("My server", "Sunucum")) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                if (place == null) {
                    val conns = remember(rev) { ServerMusic.connections(c) }
                    for (x in conns) MenuRow(if (x.k == RKind.SMB) "wifi" else "globe", x.name.ifBlank { x.host }, x.k.label) {
                        stack = listOf(Place(x, if (x.k == RKind.SMB) "/" + x.path.trim('/', '\\').replace('\\', '/').substringAfter('/', "") else x.path.ifBlank { "/" }))
                    }
                    if (ServerMusic.subUrl(c).isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { MenuRow("cloud", "Subsonic", ServerMusic.subUrl(c)) { stack = listOf(Place(null, "")) } }
                        Box(Modifier.size(40.dp).clickable { ServerMusic.subSignOut(c); rev++ }, contentAlignment = Alignment.Center) { PIcon("delete", T.text, 18.dp) }
                    }
                    MenuRow("add", tr("Add server", "Sunucu ekle")) { adding = true }
                } else {
                    MenuRow("back", tr("Back", "Geri")) { stack = stack.dropLast(1) }
                    if (place.conn == null) {
                        Box1(tr("Search", "Ara"), query) { query = it }
                        if (query.isNotBlank()) MenuRow("search", query) { stack = stack + Place(null, "search:$query") }
                    }
                    val list = entries
                    if (error != null) Text(error!!, color = T.sub, fontSize = 14.sp)
                    else if (list == null) Text(tr("Loading…", "Yükleniyor…"), color = T.sub, fontSize = 14.sp)
                    else {
                        val songs = list.mapNotNull { it.track }
                        for (e in list) {
                            val t = e.track
                            if (t == null) MenuRow(e.icon, e.name) { e.place?.let { stack = stack + it } }
                            else Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { MenuRow(e.icon, e.name) { engine.playQueue(songs, songs.indexOf(t)); SongMenus.close() } }
                                Box(Modifier.size(40.dp).clickable { SongMenus.open(t) }, contentAlignment = Alignment.Center) { PIcon("more", T.text, 18.dp) }
                            }
                        }
                        if (list.isEmpty()) Text(tr("No music here", "Burada müzik yok"), color = T.sub, fontSize = 14.sp)
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { scope.launch { SongMenus.close() } } },
    )
}

@Composable
private fun AddServer(done: () -> Unit) {
    val c = LocalContext.current
    var kind by remember { mutableStateOf("dav") }
    var host by remember { mutableStateOf("") }
    var share by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    WinAlert(
        onDismissRequest = done,
        title = { MenuTitle(tr("Add server", "Sunucu ekle")) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PChip(kind == "dav", "WebDAV") { kind = "dav" }
                    PChip(kind == "smb", "SMB") { kind = "smb" }
                    PChip(kind == "sub", "Subsonic") { kind = "sub" }
                }
                Box1(tr("Address", "Adres"), host) { host = it }
                if (kind != "sub") Box1(if (kind == "smb") tr("Share / folder", "Paylaşım / klasör") else tr("Folder", "Klasör"), share) { share = it }
                Box1(tr("User name", "Kullanıcı adı"), user) { user = it }
                Box1(tr("Password", "Parola"), pass, hidden = true) { pass = it }
            }
        },
        confirmButton = {
            PButton(if (busy) "…" else tr("Add", "Ekle"), compact = true) {
                if (busy || host.isBlank()) return@PButton
                if (kind == "sub") {
                    busy = true
                    scope.launch {
                        val e = withContext(Dispatchers.IO) { ServerMusic.subSignIn(c, host, user, pass) }
                        busy = false
                        if (e == null) done() else Toast.makeText(c, e, Toast.LENGTH_LONG).show()
                    }
                } else {
                    // the same list of connections Files keeps (the password sealed by the phone's key store)
                    ConnStore.put(c, Conn(java.util.UUID.randomUUID().toString().take(8), kind, host.trim(), host.trim(), 0, user.trim(), pass, share.trim()))
                    done()
                }
            }
        },
        dismissButton = { PButton(tr("Cancel", "Vazgeç"), compact = true) { done() } },
    )
}

@Composable
internal fun ScrobbleDialog() {
    val c = LocalContext.current
    var token by remember { mutableStateOf(Scrobbler.listenBrainzToken(c)) }
    var key by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var signed by remember { mutableStateOf(Scrobbler.lastUser(c)) }
    var cast by remember { mutableStateOf(Scrobbler.broadcast(c)) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    WinAlert(
        onDismissRequest = { SongMenus.close() },
        title = { MenuTitle(tr("Scrobbling", "Dinleme kaydı (scrobble)")) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Box1(tr("ListenBrainz user token", "ListenBrainz kullanıcı anahtarı"), token, hidden = true) { token = it; Scrobbler.setListenBrainzToken(c, it) }
                Text("Last.fm", color = T.text, fontSize = 15.sp, modifier = Modifier.padding(top = 14.dp))
                if (signed.isNotEmpty()) MenuRow("close", signed, tr("Sign out", "Çıkış yap")) { Scrobbler.lastSignOut(c); signed = "" }
                else {
                    Box1(tr("API key", "API anahtarı"), key) { key = it }
                    Box1(tr("API secret", "API gizli anahtarı"), secret, hidden = true) { secret = it }
                    Box1(tr("User name", "Kullanıcı adı"), user) { user = it }
                    Box1(tr("Password", "Parola"), pass, hidden = true) { pass = it }
                    PButton(if (busy) "…" else tr("Sign in", "Giriş yap"), Modifier.padding(top = 8.dp), compact = true) {
                        if (busy || key.isBlank() || secret.isBlank() || user.isBlank()) return@PButton
                        busy = true
                        scope.launch {
                            val e = withContext(Dispatchers.IO) { Scrobbler.lastSignIn(c, key, secret, user, pass) }
                            busy = false
                            if (e == null) { pass = ""; signed = Scrobbler.lastUser(c) } else Toast.makeText(c, e, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Tell other scrobbler apps", "Diğer scrobbler uygulamalarına bildir"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    PSwitch(cast, { cast = it; Scrobbler.setBroadcast(c, it) })
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true) { SongMenus.close() } },
    )
}
