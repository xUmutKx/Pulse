package com.umutk.pulse.extras.video

import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.LocalWindowLook
import com.umutk.pulse.Look
import com.umutk.pulse.PButton
import com.umutk.pulse.PIcon
import com.umutk.pulse.PLoader
import com.umutk.pulse.PRadio
import com.umutk.pulse.WinAlert
import com.umutk.pulse.files.remote.Conn
import com.umutk.pulse.files.remote.ConnStore
import com.umutk.pulse.files.remote.REntry
import com.umutk.pulse.files.remote.RKind
import com.umutk.pulse.files.remote.RemoteFs
import com.umutk.pulse.files.remote.isVid
import com.umutk.pulse.files.remote.openFs
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val VIDEO_MORE = setOf("ts", "flv", "wmv", "mpg", "mpeg", "m2ts")

/** The servers of the video page: the ones saved in Files that can play videos, and a button for a new one. */
@Composable
internal fun NetServers(sk: VSkin, onPlay: (List<VideoItem>, Int) -> Unit) {
    val ctx = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<Conn?>(null) }
    var add by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<Conn?>(null) }
    val list = remember(rev) { ConnStore.all(ctx).filter { it.k in NetVideo.KINDS } }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PIcon("wifi", sk.sub, 18.dp); Spacer(Modifier.width(8.dp))
            Text(tr("Servers", "Sunucular"), Modifier.weight(1f), color = sk.sub, fontSize = 13.sp)
            Box(Modifier.size(40.dp).clickable { add = true }, contentAlignment = Alignment.Center) { PIcon("add", sk.fg, 20.dp) }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
            list.forEach { c ->
                Row(Modifier.fillMaxWidth().clickable { open = c }.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(c.k.icon, sk.accent, 18.dp); Spacer(Modifier.width(10.dp))
                    Text(c.name.ifBlank { c.host }, Modifier.weight(1f), color = sk.fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.size(40.dp).clickable { remove = c }, contentAlignment = Alignment.Center) { PIcon("delete", sk.sub, 18.dp) }
                }
            }
        }
    }
    open?.let { c -> NetBrowser(c, { open = null }) { l, i -> open = null; onPlay(l, i) } }
    if (add) AddServer(ctx, { add = false }) { add = false; rev++; open = it }
    remove?.let { c ->
        val w = LocalWindowLook.current
        WinAlert(
            onDismissRequest = { remove = null },
            title = { Text(tr("Remove server?", "Sunucu kaldırılsın mı?"), color = w.text) },
            text = { Text(c.name.ifBlank { c.host }, color = w.text) },
            confirmButton = { PButton(tr("Remove", "Kaldır"), compact = true) { ConnStore.remove(ctx, c.id); remove = null; rev++ } },
            dismissButton = { PButton(tr("Cancel", "İptal"), compact = true) { remove = null } },
        )
    }
}

/** The folders and videos of one server. */
@Composable
private fun NetBrowser(c: Conn, onDismiss: () -> Unit, onPlay: (List<VideoItem>, Int) -> Unit) {
    val ctx = LocalContext.current
    val w = LocalWindowLook.current
    var fs by remember { mutableStateOf<RemoteFs?>(null) }
    var path by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf<List<REntry>?>(null) }
    var error by remember { mutableStateOf("") }
    androidx.compose.runtime.DisposableEffect(c.id) {
        onDispose {
            val old = fs
            if (old != null) Thread { runCatching { old.close() } }.start()
        }
    }
    LaunchedEffect(path) {
        entries = null; error = ""
        runCatching {
            withContext(Dispatchers.IO) {
                val f = fs ?: openFs(ctx, c) { ConnStore.put(ctx, it) }.also { fs = it }
                f.list(path ?: f.home)
            }
        }.onSuccess { entries = it.sortedWith(compareBy<REntry>({ e -> !e.dir }, { e -> e.name.lowercase() })) }
            .onFailure { error = it.message ?: it.javaClass.simpleName }
    }
    fun video(n: String) = isVid(n) || n.substringAfterLast('.', "").lowercase() in VIDEO_MORE
    val shown = entries?.filter { it.dir && !it.name.startsWith(".") || !it.dir && video(it.name) }
    val here = path ?: fs?.home
    val up = here?.let { p -> fs?.takeIf { p.trimEnd('/') != it.home.trimEnd('/') }?.parent(p) }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(c.name.ifBlank { c.host }, color = w.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                if (up != null) Row(Modifier.fillMaxWidth().clickable { path = up }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon("back", w.text, 20.dp); Spacer(Modifier.width(10.dp))
                    Text(here.orEmpty(), color = w.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (error.isNotEmpty()) Text(error, color = w.text, fontSize = 13.sp)
                else if (shown == null) Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) { PLoader() }
                else if (shown.isEmpty()) Text(tr("No videos here", "Burada video yok"), color = w.sub, fontSize = 13.sp)
                else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(shown) { e ->
                        Row(Modifier.fillMaxWidth().clickable {
                            if (e.dir) path = e.path else {
                                val vids = shown.filter { !it.dir }
                                val subs = entries.orEmpty().filter { !it.dir && it.name.substringAfterLast('.', "").lowercase() in subExts }
                                val items = vids.map { v ->
                                    val u = NetVideo.uriOf(c, v)
                                    val base = v.name.substringBeforeLast('.')
                                    NetVideo.beside[u.toString()] = subs.filter { it.name.startsWith("$base.") }
                                    VideoItem(u, v.name, 0L, c.name, size = v.size.coerceAtLeast(0L))
                                }
                                onPlay(items, vids.indexOf(e).coerceAtLeast(0))
                            }
                        }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PIcon(if (e.dir) "folder" else "video", w.text, 20.dp); Spacer(Modifier.width(10.dp))
                            Text(e.name, Modifier.weight(1f), color = w.text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!e.dir && e.size > 0) Text(fmtSize(e.size), color = w.sub, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { PButton(tr("Close", "Kapat"), compact = true, onClick = onDismiss) },
    )
}

/** A new server, saved where Files keeps its connections. */
@Composable
private fun AddServer(ctx: Context, onDismiss: () -> Unit, onSaved: (Conn) -> Unit) {
    val w = LocalWindowLook.current
    var kind by remember { mutableStateOf(RKind.SMB) }
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("") }
    @Composable fun field(label: String, value: String, set: (String) -> Unit, secret: Boolean = false) {
        Text(label, color = w.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
        BasicTextField(
            value, set, singleLine = true, textStyle = TextStyle(color = w.text, fontSize = 14.sp), cursorBrush = SolidColor(Look.accent),
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().border(1.dp, w.sub.copy(alpha = .5f)).padding(8.dp),
        )
    }
    WinAlert(
        onDismissRequest = onDismiss,
        title = { Text(tr("New server", "Yeni sunucu"), color = w.text) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                listOf(RKind.SMB, RKind.SFTP, RKind.FTP, RKind.FTPS, RKind.DAV).forEach { k ->
                    Row(Modifier.fillMaxWidth().clickable { kind = k }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        PRadio(kind == k) { kind = k }; Spacer(Modifier.width(8.dp)); Text(k.label, color = w.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                field(tr("Name", "Ad"), name, { name = it })
                field(if (kind == RKind.DAV) tr("Address", "Adres") else tr("Host", "Sunucu"), host, { host = it })
                if (kind != RKind.DAV) field(tr("Port", "Port"), port, { port = it.filter(Char::isDigit).take(5) })
                field(tr("User", "Kullanıcı"), user, { user = it })
                field(tr("Password", "Parola"), pass, { pass = it }, true)
                field(if (kind == RKind.SMB) tr("Share and folder", "Paylaşım ve klasör") else tr("Folder", "Klasör"), folder, { folder = it })
            }
        },
        confirmButton = {
            PButton(tr("Save", "Kaydet"), compact = true) {
                if (host.isNotBlank() && (kind != RKind.SMB || folder.isNotBlank())) {
                    val c = Conn(java.util.UUID.randomUUID().toString(), kind.id, name.trim().ifBlank { host.trim() }, host.trim(), port.toIntOrNull() ?: kind.port, user.trim(), pass, folder.trim())
                    ConnStore.put(ctx, c)
                    onSaved(c)
                } else android.widget.Toast.makeText(ctx, if (host.isBlank()) tr("Enter the server's address", "Sunucu adresini yaz") else tr("Enter the share's name", "Paylaşım adını yaz"), android.widget.Toast.LENGTH_SHORT).show()
            }
        },
        dismissButton = { PButton(tr("Cancel", "İptal"), compact = true, onClick = onDismiss) },
    )
}
