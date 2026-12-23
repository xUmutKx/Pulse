package com.umutk.pulse.files.remote

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import com.umutk.pulse.PNameField
import com.umutk.pulse.T
import com.umutk.pulse.ThemedMenu
import com.umutk.pulse.ThemedMenuItem
import com.umutk.pulse.WinAlert
import com.umutk.pulse.features.FilesIc
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Small pictures of remote files: kept in memory and in the cache folder, so a folder opened again shows them at once. */
internal object RThumbs {
    private val mem = object : android.util.LruCache<String, Bitmap>(com.umutk.pulse.features.MemCaches.sized(24 * 1024 * 1024)) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }.also { com.umutk.pulse.features.MemCaches.add(it) }
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val io = Dispatchers.IO.limitedParallelism(3)

    fun cached(c: Conn, e: REntry): Bitmap? = mem.get(key(c, e))
    private fun key(c: Conn, e: REntry) = c.id + "|" + e.path + "|" + e.mtime + "|" + e.size

    fun load(ctx: Context, fs: RemoteFs, c: Conn, e: REntry, px: Int): Bitmap? {
        val k = key(c, e)
        mem.get(k)?.let { return it }
        val dir = File(ctx.cacheDir, "remote_thumbs").also { it.mkdirs() }
        val f = File(dir, java.security.MessageDigest.getInstance("SHA-1").digest(k.toByteArray()).joinToString("") { "%02x".format(it) } + ".jpg")
        if (f.length() > 0) BitmapFactory.decodeFile(f.path)?.let { mem.put(k, it); return it }
        val b = fs.thumb(e, px) ?: if (!e.dir && isPic(e.name) && e.size in 1..(25L shl 20)) {
            val tmp = File.createTempFile("th", null, dir)
            try { tmp.outputStream().use { fs.read(e, it) }; decode(tmp, px) } finally { tmp.delete() }
        } else null
        if (b != null) { mem.put(k, b); runCatching { f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 85, it) } } }
        return b
    }

    fun decode(f: File, px: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o)
        var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= px) s *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    }
}

private fun fmtSize(n: Long): String = when {
    n < 0 -> ""
    n < 1024 -> "$n B"
    n < 1024 * 1024 -> "%.1f KB".format(n / 1024.0)
    n < 1024L * 1024 * 1024 -> "%.1f MB".format(n / 1048576.0)
    else -> "%.2f GB".format(n / 1073741824.0)
}

/** Where a remote file is kept on the phone to open it with an app. */
private fun localCopy(ctx: Context, c: Conn, e: REntry): File =
    File(ctx.cacheDir, "remote/${c.id}/" + Integer.toHexString(e.path.hashCode())).also { it.mkdirs() }.let { File(it, e.name.replace('/', '_')) }

/**
 * Files' "Connect" page: saved connections (servers, a remote desktop, cloud folders, Google Photos, a Telegram channel), and a folder view of the
 * one that is open, with small pictures, a photo viewer, upload, download, rename, delete and new folder.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RemotePage(onBack: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var conns by remember { mutableStateOf(ConnStore.all(ctx)) }
    var edit by remember { mutableStateOf<Conn?>(null) }
    var addMenu by remember { mutableStateOf(false) }
    var rowMenu by remember { mutableStateOf<Conn?>(null) }
    // a pin in Files' menu or home page opens its connection straight away
    var open by remember { mutableStateOf<Conn?>(RemotePins.openNow?.let { id -> ConnStore.all(ctx).firstOrNull { it.id == id && it.k != RKind.VNC } }) }
    var vnc by remember { mutableStateOf<Conn?>(RemotePins.openNow?.let { id -> ConnStore.all(ctx).firstOrNull { it.id == id && it.k == RKind.VNC } }) }
    val fromPin = remember { RemotePins.openNow != null }
    LaunchedEffect(Unit) { RemotePins.openNow = null }
    fun save(c: Conn) { ConnStore.put(ctx, c); conns = ConnStore.all(ctx) }

    vnc?.let { v ->
        BackHandler { if (fromPin && onBack != null) onBack() else vnc = null }
        Column(Modifier.fillMaxSize().background(Color.Black)) {
            Row(Modifier.fillMaxWidth().background(T.panel).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { if (fromPin && onBack != null) onBack() else vnc = null }, contentAlignment = Alignment.Center) { FilesIc("back", T.text, 20.dp) }
                Text(v.name.ifBlank { v.host }, color = T.text, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
            }
            Box(Modifier.weight(1f)) { com.umutk.pulse.features.RemoteDesktop(v.host, if (v.port > 0) v.port else 5900, v.secret) }
        }
        return
    }

    open?.let { c ->
        RemoteBrowser(c, onClose = { if (fromPin && onBack != null) onBack() else open = null }, onSave = { save(it) })
        return
    }

    if (onBack != null) BackHandler { onBack() }
    LazyColumn(Modifier.fillMaxSize().background(T.bg).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) Box(Modifier.size(40.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { FilesIc("back", T.text, 20.dp) }
                else Spacer(Modifier.width(8.dp))
                Text(tr("Connect", "Bağlan"), color = T.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Box {
                    PButton(tr("Add", "Ekle"), compact = true) { addMenu = true }
                    ThemedMenu(addMenu, { addMenu = false }) {
                        RKind.entries.forEach { k ->
                            ThemedMenuItem(k.label, { addMenu = false; edit = Conn(java.util.UUID.randomUUID().toString(), k.id, "", port = k.port) }, iconKey = k.icon)
                        }
                    }
                }
            }
        }
        if (conns.isEmpty()) item {
            Text(tr("Add a server, a computer's screen, a cloud app's folder, Google Photos or a Telegram channel. They show here, and in the Linux looks' file managers.",
                "Bir sunucu, bir bilgisayarın ekranı, bir bulut uygulamasının klasörü, Google Fotoğraflar ya da bir Telegram kanalı ekle. Burada ve Linux görünümlerinin dosya yöneticilerinde görünür."),
                color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
        items(conns, key = { it.id }) { c ->
            Box {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius)).background(T.panel)
                    .combinedClickable(onLongClick = { rowMenu = c }) { if (c.k == RKind.VNC) vnc = c else open = c }
                    .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilesIc(c.k.icon, T.accent, 26.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(c.name.ifBlank { c.host.ifBlank { c.k.label } }, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(c.k.label + when (c.k) { RKind.SAF, RKind.GPHOTOS, RKind.GDRIVE, RKind.TG -> ""; else -> " · " + (if (c.user.isNotBlank()) c.user + "@" else "") + c.host },
                            color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.size(36.dp).clickable { rowMenu = c }, contentAlignment = Alignment.Center) { FilesIc("more", T.sub, 20.dp) }
                }
                ThemedMenu(rowMenu?.id == c.id, { rowMenu = null }) {
                    ThemedMenuItem(tr("Edit", "Düzenle"), { rowMenu = null; edit = c }, iconKey = "rename")
                    val pinned = remember(RemotePins.rev) { RemotePins.isPinned(ctx, c.id) }
                    ThemedMenuItem(if (pinned) tr("Unpin from Files", "Files'tan kaldır") else tr("Pin to Files menu", "Files menüsüne sabitle"), { rowMenu = null; RemotePins.toggle(ctx, c.id) }, iconKey = "star")
                    ThemedMenuItem(tr("Remove", "Kaldır"), {
                        rowMenu = null; ConnStore.remove(ctx, c.id); if (RemotePins.isPinned(ctx, c.id)) RemotePins.toggle(ctx, c.id); conns = ConnStore.all(ctx)
                        if (c.k == RKind.SAF) runCatching { ctx.contentResolver.releasePersistableUriPermission(Uri.parse(c.path), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                        if (c.k == RKind.TG) File(ctx.filesDir, "remote/tg_${c.id}.json").delete()
                    }, iconKey = "delete")
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
    edit?.let { e -> ConnEditor(e, onDismiss = { edit = null }) { save(it); edit = null } }
}

/** The add / edit window of a connection: only the fields its kind needs. */
@Composable
private fun ConnEditor(start: Conn, onDismiss: () -> Unit, onSave: (Conn) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var c by remember { mutableStateOf(start) }
    var portTxt by remember { mutableStateOf(if (start.port > 0) start.port.toString() else "") }
    var signIn by remember { mutableStateOf(false) }
    var chats by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var note by remember { mutableStateOf("") }
    val tree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { u ->
        if (u != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            val label = runCatching {
                val d = android.provider.DocumentsContract.buildDocumentUriUsingTree(u, android.provider.DocumentsContract.getTreeDocumentId(u))
                ctx.contentResolver.query(d, arrayOf(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { q -> if (q.moveToFirst()) q.getString(0) else null }
            }.getOrNull().orEmpty()
            c = c.copy(path = u.toString(), name = c.name.ifBlank { label.ifBlank { u.authority.orEmpty().substringBefore(".documents").substringAfterLast('.') } })
        }
    }
    val keyPick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) runCatching { ctx.contentResolver.openInputStream(u)!!.use { String(it.readBytes()) } }.getOrNull()?.takeIf { it.contains("PRIVATE KEY") }
            ?.let { c = c.withExtra("key", it); note = tr("Key added", "Anahtar eklendi") } ?: run { if (u != null) note = tr("That isn't a private key file", "Bu bir özel anahtar dosyası değil") }
    }
    val k = c.k
    WinAlert(onDismiss, title = { Text(k.label) }, iconKey = k.icon, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PNameField(c.name, { c = c.copy(name = it) }, tr("Name", "Ad"), Modifier.fillMaxWidth())
            when (k) {
                RKind.SFTP, RKind.SMB, RKind.FTP, RKind.FTPS, RKind.VNC -> {
                    PNameField(c.host, { c = c.copy(host = it.trim()) }, tr("Server (address or IP)", "Sunucu (adres ya da IP)"), Modifier.fillMaxWidth())
                    if (k != RKind.SMB) PNameField(portTxt, { portTxt = it.filter(Char::isDigit).take(5) }, tr("Port", "Port") + " (${k.port})", Modifier.fillMaxWidth())
                    if (k != RKind.VNC) PNameField(c.user, { c = c.copy(user = it) }, if (k == RKind.SMB) tr("User (DOMAIN\\user, empty: guest)", "Kullanıcı (ALAN\\kullanıcı, boş: misafir)") else tr("User", "Kullanıcı"), Modifier.fillMaxWidth())
                    SecretField(c.secret, { c = c.copy(secret = it) }, if (k == RKind.SFTP && c.extraJson().has("key")) tr("Key passphrase", "Anahtar parolası") else tr("Password", "Şifre"))
                    if (k == RKind.SFTP) Row(verticalAlignment = Alignment.CenterVertically) {
                        PButton(if (c.extraJson().has("key")) tr("Change key", "Anahtarı değiştir") else tr("Private key…", "Özel anahtar…"), compact = true) { keyPick.launch(arrayOf("*/*")) }
                        if (c.extraJson().has("key")) { Spacer(Modifier.width(8.dp)); PButton(tr("No key", "Anahtarsız"), compact = true) { c = c.copy(extra = c.extraJson().apply { remove("key") }.toString()) } }
                    }
                    if (k != RKind.VNC) PNameField(c.path, { c = c.copy(path = it.trim()) }, if (k == RKind.SMB) tr("Share and folder (share/folder)", "Paylaşım ve klasör (paylaşım/klasör)") else tr("Start folder (optional)", "Başlangıç klasörü (isteğe bağlı)"), Modifier.fillMaxWidth())
                }
                RKind.DAV -> {
                    PNameField(c.host, { c = c.copy(host = it.trim()) }, tr("Address (https://…/remote.php/dav/files/user)", "Adres (https://…/remote.php/dav/files/kullanıcı)"), Modifier.fillMaxWidth())
                    PNameField(c.user, { c = c.copy(user = it) }, tr("User", "Kullanıcı"), Modifier.fillMaxWidth())
                    SecretField(c.secret, { c = c.copy(secret = it) }, tr("Password or app password", "Şifre ya da uygulama şifresi"))
                }
                RKind.SAF -> {
                    Text(tr("Pick a folder in the window that opens. Google Drive, OneDrive, Dropbox, Nextcloud, Proton Drive and other cloud apps show there when they are installed (open the side list).",
                        "Açılan pencerede bir klasör seç. Google Drive, OneDrive, Dropbox, Nextcloud, Proton Drive gibi bulut uygulamaları kuruluysa orada görünür (yan listeyi aç)."), color = T.sub, fontSize = 12.sp)
                    PButton(if (c.path.isEmpty()) tr("Pick a folder", "Klasör seç") else tr("Folder picked · change", "Klasör seçildi · değiştir"), compact = true) { tree.launch(null) }
                }
                RKind.GPHOTOS, RKind.GDRIVE -> {
                    // one Google sign-in for all of Pulse: one made in YTX, Photos or Drive is used again here
                    val shared = remember { GoogleWeb.current() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (shared != null && c.secret.isEmpty()) {
                            PButton(tr("Use Pulse's Google account", "Pulse'un Google hesabını kullan"), compact = true) {
                                c = c.copy(secret = shared, name = c.name.ifBlank { k.label.substringBefore(" (") }); note = tr("Signed in", "Giriş yapıldı")
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        PButton(if (c.secret.isEmpty()) tr("Sign in", "Giriş yap") else tr("Signed in · again", "Giriş yapıldı · yeniden"), compact = true) { signIn = true }
                    }
                    if (k == RKind.GDRIVE) PNameField(c.path, { c = c.copy(path = it.trim()) }, tr("Folder link (optional)", "Klasör bağlantısı (isteğe bağlı)"), Modifier.fillMaxWidth())
                }
                RKind.TG -> {
                    Text(tr("1. Make a bot with @BotFather and copy its token.\n2. Make a private channel and add the bot as an admin.\n3. Post anything in the channel, then tap Find.",
                        "1. @BotFather ile bir bot oluştur, anahtarını kopyala.\n2. Özel bir kanal aç, botu yönetici olarak ekle.\n3. Kanala herhangi bir şey gönder, sonra Bul'a dokun."), color = T.sub, fontSize = 12.sp)
                    SecretField(c.secret, { c = c.copy(secret = it.trim()) }, tr("Bot token", "Bot anahtarı"))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PNameField(c.path, { c = c.copy(path = it.trim()) }, tr("Channel (@name or id)", "Kanal (@ad ya da kimlik)"), Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        PButton(tr("Find", "Bul"), compact = true) {
                            note = tr("Looking…", "Aranıyor…")
                            scope.launch {
                                val r = withContext(Dispatchers.IO) { runCatching { TgFs.recentChats(c.secret) } }
                                r.onSuccess { chats = it; note = if (it.isEmpty()) tr("The bot saw no channel yet. Post something in it and try again.", "Bot henüz kanal görmedi. Kanala bir şey gönderip yeniden dene.") else "" }
                                    .onFailure { note = it.message.orEmpty() }
                            }
                        }
                    }
                    chats?.forEach { (id, title) ->
                        Text("$title  ($id)", color = T.accent, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable { c = c.copy(path = id, name = c.name.ifBlank { title }); chats = null }.padding(vertical = 6.dp))
                    }
                }
            }
            if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp)
        }
    }, confirmButton = {
        val ready = when (k) {
            RKind.SAF -> c.path.isNotEmpty(); RKind.GPHOTOS, RKind.GDRIVE -> c.secret.isNotEmpty(); RKind.TG -> c.secret.isNotBlank() && c.path.isNotBlank(); else -> c.host.isNotBlank()
        }
        PButton(tr("Save", "Kaydet")) { if (ready) onSave(c.copy(port = portTxt.toIntOrNull() ?: 0)) else note = tr("Fill in the fields first", "Önce alanları doldur") }
    }, dismissButton = { PButton(tr("Cancel", "İptal")) { onDismiss() } })
    if (signIn) GoogleSignIn(drive = k == RKind.GDRIVE, onDismiss = { signIn = false }) { ck -> c = c.copy(secret = ck, name = c.name.ifBlank { k.label.substringBefore(" (") }); signIn = false; note = tr("Signed in", "Giriş yapıldı") }
}

/** A password box: the characters are hidden until the eye is tapped. */
@Composable
private fun SecretField(v: String, on: (String) -> Unit, label: String) {
    var show by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (show) PNameField(v, on, label, Modifier.fillMaxWidth())
            else androidx.compose.foundation.text.BasicTextField(v, on, singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password),
                textStyle = androidx.compose.ui.text.TextStyle(color = T.text, fontSize = 15.sp), cursorBrush = androidx.compose.ui.graphics.SolidColor(T.accent),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(T.radius.coerceAtMost(8.dp))).background(T.line.copy(alpha = .35f)).padding(horizontal = 12.dp, vertical = 12.dp),
                decorationBox = { inner -> if (v.isEmpty()) Text(label, color = T.sub, fontSize = 14.sp); inner() })
        }
        Box(Modifier.size(40.dp).clickable { show = !show }, contentAlignment = Alignment.Center) { FilesIc(if (show) "eyeOff" else "eyeOn", T.sub, 20.dp) }
    }
}

/**
 * Google's sign-in page in a web view, set up the way a phone browser looks to Google (no "wv" in the user agent, no app name in X-Requested-With:
 * Google turns embedded sign-ins away otherwise). It opens the target site first, so a Google sign-in already made in Pulse finishes at once.
 * When the site is open and signed in, the cookies are taken (to [onDone], as JSON per site).
 */
@Composable
private fun GoogleSignIn(drive: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    val target = if (drive) "https://drive.google.com/drive/my-drive" else "https://photos.google.com/"
    val host = if (drive) "https://drive.google.com" else "https://photos.google.com"
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Column(Modifier.fillMaxSize().background(T.bg)) {
            Row(Modifier.fillMaxWidth().background(T.panel).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onDismiss() }, contentAlignment = Alignment.Center) { FilesIc("close", T.text, 20.dp) }
                Text(tr("Google sign-in", "Google girişi"), color = T.text, fontSize = 15.sp)
            }
            var done by remember { mutableStateOf(false) }
            AndroidView({ cx ->
                val cm = android.webkit.CookieManager.getInstance(); cm.setAcceptCookie(true)
                android.webkit.WebView(cx).apply {
                    cm.setAcceptThirdPartyCookies(this, true)
                    val s = settings
                    s.javaScriptEnabled = true; s.domStorageEnabled = true
                    s.javaScriptCanOpenWindowsAutomatically = true; s.useWideViewPort = true; s.loadWithOverviewMode = true
                    // the phone's own web view agent with only the "; wv" taken out (as YTX's sign-in, which Google accepts): an invented device name did not match the web view's real client hints
                    s.userAgentString = android.webkit.WebSettings.getDefaultUserAgent(cx).replace("; wv", "")
                    runCatching {
                        if (androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST))
                            androidx.webkit.WebSettingsCompat.setRequestedWithHeaderOriginAllowList(s, emptySet())
                    }
                    fun finish() {
                        if (done) return
                        cm.flush()
                        val ck = GoogleWeb.current() ?: return
                        done = true; onDone(ck)
                    }
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: android.webkit.WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                            val h = request?.url?.host?.lowercase() ?: return false
                            return !(h.endsWith("google.com") || h.endsWith("googleusercontent.com") || h.endsWith("gstatic.com") || h.endsWith("youtube.com") || h.endsWith("google.com.tr"))
                        }
                        override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                            if (done || url?.startsWith(host) != true) return
                            if (drive) { finish(); return }
                            view?.evaluateJavascript("(function(){return !!(window.WIZ_global_data && window.WIZ_global_data.SNlM0e);})();") { ok -> if (ok == "true") finish() }
                        }
                    }
                    // through Google's own sign-in page, which sends on to the site once signed in (a signed-in Pulse goes straight through)
                    loadUrl("https://accounts.google.com/ServiceLogin?hl=en&prompt=select_account&continue=" + java.net.URLEncoder.encode(target, "UTF-8"))
                }
            }, Modifier.fillMaxSize(), onRelease = { it.destroy() })
        }
    }
}

/** The open connection: a folder at a time. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RemoteBrowser(c0: Conn, onClose: () -> Unit, onSave: (Conn) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var c by remember { mutableStateOf(c0) }
    var fs by remember { mutableStateOf<RemoteFs?>(null) }
    var path by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<REntry>?>(null) }
    var err by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var itemMenu by remember { mutableStateOf<REntry?>(null) }
    var renameOf by remember { mutableStateOf<REntry?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Int?>(null) }
    var console by remember { mutableStateOf(false) }

    LaunchedEffect(c0.id) {
        busy = true
        val r = withContext(Dispatchers.IO) { runCatching { openFs(ctx, c0) { n -> c = n; onSave(n) }.also { it.home } } }
        r.onSuccess { fs = it; path = it.home }.onFailure { err = it.message ?: it.javaClass.simpleName }
        busy = false
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { val f = fs; if (f != null) Thread { runCatching { f.close() } }.start() } }
    LaunchedEffect(fs, path, reload) {
        val f = fs ?: return@LaunchedEffect
        busy = true; err = ""
        val r = withContext(Dispatchers.IO) { runCatching { f.list(path).sortedWith(compareBy<REntry>({ !it.dir }, { it.name.lowercase() })) } }
        r.onSuccess { list = if (f is GPhotosFs) it.sortedByDescending { e -> e.mtime } else it }.onFailure { err = it.message ?: it.javaClass.simpleName; list = emptyList() }
        busy = false
    }

    fun work(done: String, job: (RemoteFs) -> Unit) {
        val f = fs ?: return
        busy = true; note = tr("Working…", "İşleniyor…")
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { job(f) } }
            note = r.fold({ done }, { it.message ?: it.javaClass.simpleName }); busy = false; reload++
        }
    }
    fun openFile(e: REntry) {
        val f = fs ?: return
        busy = true; note = tr("Downloading ${e.name}…", "${e.name} indiriliyor…")
        scope.launch {
            val out = localCopy(ctx, c, e)
            val r = withContext(Dispatchers.IO) { runCatching { if (out.length() == 0L || e.size > 0 && out.length() != e.size) { out.outputStream().use { f.read(e, it) } }; out } }
            busy = false; note = ""
            r.onSuccess { com.umutk.pulse.files.home.openFileWithSystem(ctx, it) }.onFailure { out.delete(); note = it.message.orEmpty() }
        }
    }
    val uploads = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val dir = path
        work(tr("Uploaded", "Yüklendi")) { f ->
            uris.forEach { u ->
                var name = "file"; var size = -1L
                ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { q ->
                    if (q.moveToFirst()) { name = q.getString(0) ?: name; if (!q.isNull(1)) size = q.getLong(1) }
                }
                f.write(dir, Upload(name, size) { ctx.contentResolver.openInputStream(u) ?: throw java.io.IOException(name) })
            }
        }
    }

    val pics = list.orEmpty().filter { !it.dir && (isPic(it.name) || it.video) }
    val gridView = fs is GPhotosFs || (list.orEmpty().isNotEmpty() && pics.size * 10 >= list.orEmpty().count { !it.dir } * 6 && pics.size >= 4)

    BackHandler {
        val f = fs; val p = f?.parent(path)
        when { viewer != null -> viewer = null; f != null && p != null && path != f.home -> path = p; else -> onClose() }
    }
    Column(Modifier.fillMaxSize().background(T.bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable { val f = fs; val p = f?.parent(path); if (f != null && p != null && path != f.home) path = p else onClose() }, contentAlignment = Alignment.Center) { FilesIc("back", T.text, 20.dp) }
            Column(Modifier.weight(1f)) {
                Text(c.name.ifBlank { c.host.ifBlank { c.k.label } }, color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(when (fs) { is SafFs, is GPhotosFs -> list?.let { tr("${it.size} items", "${it.size} öğe") }.orEmpty(); else -> path }, color = T.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(40.dp).clickable { reload++ }, contentAlignment = Alignment.Center) { FilesIc("refresh", T.text, 20.dp) }
            if (fs?.canWrite == true) Box(Modifier.size(40.dp).clickable { uploads.launch(arrayOf("*/*")) }, contentAlignment = Alignment.Center) { FilesIc("upload", T.text, 20.dp) }
            Box {
                Box(Modifier.size(40.dp).clickable { menu = true }, contentAlignment = Alignment.Center) { FilesIc("more", T.text, 20.dp) }
                ThemedMenu(menu, { menu = false }) {
                    if (fs?.canWrite == true) ThemedMenuItem(tr("New folder", "Yeni klasör"), { menu = false; newFolder = true }, iconKey = "folder")
                    if (fs is SftpFs) ThemedMenuItem(tr("Terminal (SSH)", "Terminal (SSH)"), { menu = false; console = true }, iconKey = "code")
                    ThemedMenuItem(tr("Close connection", "Bağlantıyı kapat"), { menu = false; onClose() }, iconKey = "close")
                }
            }
        }
        if (busy) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth(), color = T.accent)
        if (err.isNotEmpty()) Text(err, color = T.text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(12.dp).background(T.panel, RoundedCornerShape(T.radius)).padding(12.dp))
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp))
        val f = fs
        val shown = list.orEmpty()
        val tap: (REntry) -> Unit = { e ->
            when {
                e.dir -> path = e.path
                isPic(e.name) || (e.video && f is GPhotosFs) -> viewer = pics.indexOf(e).coerceAtLeast(0)
                else -> openFile(e)
            }
        }
        if (f != null && list != null && shown.isEmpty() && err.isEmpty() && !busy)
            Text(tr("This folder is empty.", "Bu klasör boş."), color = T.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        if (f != null && gridView) {
            LazyVerticalGrid(GridCells.Adaptive(108.dp), Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(shown, key = { it.path }) { e ->
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(T.panel).combinedClickable(onLongClick = { itemMenu = e }) { tap(e) }) {
                        Thumb(f, c, e, Modifier.fillMaxSize(), 256)
                        if (e.dir) Text(e.name, color = Color.White, fontSize = 12.sp, maxLines = 2, modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = .45f)).padding(4.dp))
                        if (e.video) Box(Modifier.align(Alignment.Center).size(30.dp).background(Color.Black.copy(alpha = .45f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { FilesIc("video", Color.White, 18.dp) }
                        ItemMenu(itemMenu?.path == e.path, f, e, { itemMenu = null }, { openFile(e) }, { renameOf = e }) { act -> work(act.first, act.second) }
                    }
                }
            }
        } else if (f != null) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.path }) { e ->
                    Box {
                        Row(Modifier.fillMaxWidth().combinedClickable(onLongClick = { itemMenu = e }) { tap(e) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                                if (e.dir) FilesIc("folder", T.accent, 30.dp) else Thumb(f, c, e, Modifier.fillMaxSize(), 128)
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(e.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOfNotNull(fmtSize(e.size).takeIf { !e.dir && it.isNotEmpty() },
                                    e.mtime.takeIf { it > 0 }?.let { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(it)) })
                                if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), color = T.sub, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        ItemMenu(itemMenu?.path == e.path, f, e, { itemMenu = null }, { openFile(e) }, { renameOf = e }) { act -> work(act.first, act.second) }
                    }
                }
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }

    renameOf?.let { e ->
        var name by remember(e.path) { mutableStateOf(e.name) }
        WinAlert({ renameOf = null }, title = { Text(tr("Rename", "Yeniden adlandır")) }, text = { PNameField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth()) },
            confirmButton = { PButton(tr("Rename", "Yeniden adlandır")) { renameOf = null; if (name.isNotBlank() && name != e.name) work(tr("Renamed", "Yeniden adlandırıldı")) { it.rename(e, name.trim()) } } },
            dismissButton = { PButton(tr("Cancel", "İptal")) { renameOf = null } })
    }
    if (newFolder) {
        var name by remember { mutableStateOf("") }
        val dir = path
        WinAlert({ newFolder = false }, title = { Text(tr("New folder", "Yeni klasör")) }, text = { PNameField(name, { name = it }, tr("Name", "Ad"), Modifier.fillMaxWidth()) },
            confirmButton = { PButton(tr("Make", "Oluştur")) { newFolder = false; if (name.isNotBlank()) work(tr("Folder made", "Klasör oluşturuldu")) { it.mkdir(dir, name.trim()) } } },
            dismissButton = { PButton(tr("Cancel", "İptal")) { newFolder = false } })
    }
    viewer?.let { start -> fs?.let { f -> PhotoViewer(f, c, pics, start, onOpen = { openFile(it) }) { viewer = null } } }
    if (console) (fs as? SftpFs)?.let { s -> SshConsole(s, path) { console = false } }
}

/** The long-press menu of a remote file. [act] runs a change (its message when done, the work). */
@Composable
private fun ItemMenu(open: Boolean, fs: RemoteFs, e: REntry, dismiss: () -> Unit, openIt: () -> Unit, rename: () -> Unit, act: (Pair<String, (RemoteFs) -> Unit>) -> Unit) {
    val ctx = LocalContext.current
    ThemedMenu(open, dismiss) {
        if (!e.dir) ThemedMenuItem(tr("Open", "Aç"), { dismiss(); openIt() }, iconKey = "open")
        if (!e.dir) ThemedMenuItem(tr("Save to Downloads", "İndirilenler'e kaydet"), {
            dismiss()
            act(tr("Saved to Download/Pulse", "Download/Pulse klasörüne kaydedildi") to { f ->
                val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Pulse").also { it.mkdirs() }
                var out = File(dir, e.name); var n = 1
                while (out.exists()) { out = File(dir, e.name.substringBeforeLast('.') + " ($n)" + e.name.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }); n++ }
                try { out.outputStream().use { f.read(e, it) } } catch (t: Throwable) { out.delete(); throw t }
                android.media.MediaScannerConnection.scanFile(ctx, arrayOf(out.path), null, null)
            })
        }, iconKey = "download")
        if (fs.canWrite) {
            ThemedMenuItem(tr("Rename", "Yeniden adlandır"), { dismiss(); rename() }, iconKey = "rename")
            ThemedMenuItem(tr("Delete", "Sil"), { dismiss(); act(tr("Deleted", "Silindi") to { it.delete(e) }) }, iconKey = "delete")
        }
    }
}

/** A remote file's small picture, or its kind's icon while there is none. */
@Composable
private fun Thumb(fs: RemoteFs, c: Conn, e: REntry, m: Modifier, px: Int) {
    val ctx = LocalContext.current
    val wants = e.thumb.isNotEmpty() || (!e.dir && isPic(e.name))
    val bmp by produceState(if (wants) RThumbs.cached(c, e) else null, e.path) {
        if (wants && value == null) value = withContext(RThumbs.io) { runCatching { RThumbs.load(ctx, fs, c, e, px) }.getOrNull() }
    }
    val b = bmp
    if (b != null) Image(b.asImageBitmap(), null, m, contentScale = ContentScale.Crop)
    else Box(m, contentAlignment = Alignment.Center) {
        FilesIc(when { e.dir -> "folder"; e.video || isVid(e.name) -> "video"; isPic(e.name) -> "image"; else -> "document" }, T.sub, 24.dp)
    }
}

/** The pictures of the folder, swiped through, pinch to zoom. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoViewer(fs: RemoteFs, c: Conn, pics: List<REntry>, start: Int, onOpen: (REntry) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(start) { pics.size }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { i ->
                val e = pics[i]
                val small = remember(e.path) { RThumbs.cached(c, e) }
                val big by produceState<Bitmap?>(null, e.path) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            if (fs is GPhotosFs) fs.bigPicture(e, 1920)
                            else if (isPic(e.name)) { val out = localCopy(ctx, c, e); if (out.length() == 0L) out.outputStream().use { fs.read(e, it) }; RThumbs.decode(out, 2048) }
                            else null
                        }.getOrNull()
                    }
                }
                var scale by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 6f); offset = if (scale > 1f) offset + pan else Offset.Zero }
                }, contentAlignment = Alignment.Center) {
                    val b = big ?: small
                    if (b != null) Image(b.asImageBitmap(), e.name, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }, contentScale = ContentScale.Fit)
                    if (big == null && !e.video) androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                    if (e.video) Box(Modifier.size(64.dp).background(Color.Black.copy(alpha = .5f), RoundedCornerShape(32.dp)).clickable { onOpen(e) }, contentAlignment = Alignment.Center) { FilesIc("video", Color.White, 30.dp) }
                }
            }
            val cur = pics.getOrNull(pager.currentPage)
            Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .5f)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clickable { onDismiss() }, contentAlignment = Alignment.Center) { FilesIc("close", Color.White, 20.dp) }
                Text(cur?.name.orEmpty() + "  ${pager.currentPage + 1}/${pics.size}", color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (cur != null) Box(Modifier.size(40.dp).clickable { onOpen(cur) }, contentAlignment = Alignment.Center) { FilesIc("open", Color.White, 20.dp) }
            }
        }
    }
}

/** Runs a command on the SSH server in the open folder and shows what it printed. */
@Composable
private fun SshConsole(s: SftpFs, cwd: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var cmd by remember { mutableStateOf("") }
    var out by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun run() {
        val x = cmd.trim(); if (x.isEmpty() || busy) return
        busy = true; out += "$ $x\n"; cmd = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { s.exec(x, cwd) } }
            out += r.fold({ it.first + if (it.second != 0) "[${it.second}]\n" else "" }, { (it.message ?: "error") + "\n" })
            busy = false
        }
    }
    WinAlert(onDismiss, title = { Text("SSH · $cwd") }, iconKey = "code", text = {
        Column {
            Box(Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 360.dp).background(Color.Black, RoundedCornerShape(6.dp)).padding(8.dp)) {
                SelectionContainer { Text(out.takeLast(20_000).ifEmpty { tr("Type a command below.", "Aşağıya bir komut yaz.") }, color = Color(0xFFD0D0D0), fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.verticalScroll(rememberScrollState(), reverseScrolling = true).horizontalScroll(rememberScrollState())) }
            }
            Spacer(Modifier.height(8.dp))
            PField(cmd, { cmd = it }, tr("Command", "Komut"), Modifier.fillMaxWidth(), icon = "code", onDone = { run() })
        }
    }, confirmButton = { PButton(if (busy) tr("Running…", "Çalışıyor…") else tr("Run", "Çalıştır")) { run() } }, dismissButton = { PButton(tr("Close", "Kapat")) { onDismiss() } })
}
