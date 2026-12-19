package com.umutk.pulse.extras.launcher

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.SyntaxColor
import com.umutk.pulse.features.TermMono
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ---------------------------------------------------------------- text editor (gedit / Xed / Mousepad)

private fun docName(c: Context, u: Uri): String? = runCatching {
    c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
}.getOrNull()

/** The text editor of the Linux desktops: open a file, edit it with its syntax in colour and line numbers, save it back or as a new file. */
@Composable
fun LinuxTextEditor() {
    val k = lxKit()
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("linux_edit", Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(sp.getString("text", "") ?: "") }
    var name by remember { mutableStateOf(sp.getString("name", null)) }
    var uri by remember { mutableStateOf(sp.getString("uri", null)?.let(Uri::parse)) }
    var saved by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(text, name, uri) { delay(600); sp.edit().putString("text", text).putString("name", name).putString("uri", uri?.toString()).apply() }
    val ext = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
    fun write(u: Uri): Boolean = runCatching { ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(text.toByteArray()) }; true }.getOrDefault(false)
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u == null) return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        val t = runCatching { ctx.contentResolver.openInputStream(u)!!.use { s -> String(s.readBytes().let { if (it.size > 2_000_000) it.copyOf(2_000_000) else it }) } }.getOrNull()
        if (t == null) { status = tr("Could not open the file", "Dosya açılamadı"); return@rememberLauncherForActivityResult }
        text = t; uri = u; saved = true
        name = docName(ctx, u) ?: u.lastPathSegment?.substringAfterLast('/')
        status = ""
    }
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { u ->
        if (u == null) return@rememberLauncherForActivityResult
        if (write(u)) { uri = u; saved = true; name = docName(ctx, u) ?: name; status = tr("Saved", "Kaydedildi") }
        else status = tr("Could not save", "Kaydedilemedi")
    }
    val colours = remember(ext) {
        VisualTransformation { s -> TransformedText(if (ext.isEmpty() || !SyntaxColor.supported(ext)) s else SyntaxColor.color(s.text, ext, true), OffsetMapping.Identity) }
    }
    LxBody(k) {
        Row(Modifier.fillMaxWidth().background(k.panel).padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            LxButton(k, tr("Open", "Aç"), icon = "folder") { open.launch(arrayOf("*/*")) }
            LxButton(k, tr("New", "Yeni"), icon = "add") { text = ""; name = null; uri = null; saved = true; status = "" }
            LxButton(k, tr("Save", "Kaydet"), primary = !saved, icon = "save") {
                val u = uri
                if (u != null && write(u)) { saved = true; status = tr("Saved", "Kaydedildi") } else saveAs.launch(name ?: "untitled.txt")
            }
            LxButton(k, tr("Save As", "Farklı kaydet")) { saveAs.launch(name ?: "untitled.txt") }
            Spacer(Modifier.weight(1f))
            Text((if (!saved) "• " else "") + (name ?: tr("Untitled", "Adsız")), color = k.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 6.dp))
        }
        val lines = remember(text) { text.count { it == '\n' } + 1 }
        val v = rememberScrollState()
        Row(Modifier.weight(1f).fillMaxWidth().verticalScroll(v)) {
            Text((1..lines).joinToString("\n"), color = k.sub, fontSize = 13.sp, fontFamily = TermMono, lineHeight = 18.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.background(k.panel.copy(alpha = .5f)).padding(horizontal = 6.dp, vertical = 6.dp).width((10 + 8 * lines.toString().length).dp))
            Box(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                BasicTextField(text, { text = it; saved = false }, visualTransformation = colours,
                    textStyle = TextStyle(color = k.text, fontSize = 13.sp, fontFamily = TermMono, lineHeight = 18.sp), cursorBrush = SolidColor(k.accent),
                    modifier = Modifier.padding(6.dp).width(1400.dp).heightIn(min = 400.dp))
            }
        }
        Row(Modifier.fillMaxWidth().background(k.panel).padding(horizontal = 10.dp, vertical = 3.dp)) {
            Text(status, color = k.sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(tr("$lines lines", "$lines satır") + "  ·  " + (ext.ifEmpty { tr("plain text", "düz metin") }), color = k.sub, fontSize = 11.sp)
        }
    }
}

// ---------------------------------------------------------------- disk usage (Baobab)

private class DuNode(val file: File, val size: Long, val dir: Boolean)

private fun duSize(f: File, stop: () -> Boolean): Long {
    if (stop()) return 0
    if (!f.isDirectory) return f.length()
    var t = 0L
    f.listFiles()?.forEach { c -> if (!java.nio.file.Files.isSymbolicLink(c.toPath())) t += duSize(c, stop) }
    return t
}

/** The disk usage analyzer of the Linux desktops (Baobab): the folders of a place by their size, as rings and as bars; a tap goes into a folder. */
@Composable
fun LinuxDiskUsage() {
    val k = lxKit()
    val ctx = LocalContext.current
    val home = remember {
        val s = Environment.getExternalStorageDirectory()
        if (s.listFiles() != null) s else ctx.getExternalFilesDir(null) ?: ctx.filesDir
    }
    var dir by remember { mutableStateOf(home) }
    var nodes by remember { mutableStateOf<List<DuNode>?>(null) }
    var scanning by remember { mutableStateOf("") }
    var rev by remember { mutableIntStateOf(0) }
    LaunchedEffect(dir, rev) {
        nodes = null
        val here = dir
        val r = withContext(Dispatchers.IO) {
            (here.listFiles() ?: emptyArray()).map { c -> withContext(Dispatchers.Main) { scanning = c.name }; DuNode(c, duSize(c) { !isActive }, c.isDirectory) }.sortedByDescending { it.size }
        }
        nodes = r; scanning = ""
    }
    val colors = listOf(k.accent, Color(0xFF6BE27A), Color(0xFFF6D32D), Color(0xFFFF7B63), Color(0xFFC061CB), Color(0xFF62A0EA), Color(0xFFFFA348), Color(0xFF8FF0A4))
    LxBody(k) {
        Row(Modifier.fillMaxWidth().background(k.panel).padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LxButton(k, tr("Up", "Yukarı"), icon = "back", enabled = dir != home && dir.parentFile != null) { dir.parentFile?.let { dir = it } }
            LxButton(k, tr("Rescan", "Yeniden tara")) { rev++ }
            Text(dir.path, color = k.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        val st = remember(dir) { runCatching { android.os.StatFs(dir.path) }.getOrNull() }
        if (st != null) {
            val tot = st.totalBytes; val used = tot - st.availableBytes
            Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(tr("${lxSize(used)} of ${lxSize(tot)} used", "${lxSize(tot)} alanın ${lxSize(used)} kadarı dolu"), color = k.sub, fontSize = 12.sp)
                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(8.dp).clip(k.shape).background(k.line)) {
                    Box(Modifier.fillMaxWidth(if (tot > 0) used.toFloat() / tot else 0f).fillMaxHeight().background(k.accent))
                }
            }
        }
        val list = nodes
        if (list == null) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("Scanning …", "Taranıyor …"), color = k.text, fontSize = 15.sp)
                Text(scanning, color = k.sub, fontSize = 12.sp, maxLines = 1)
            }
            return@LxBody
        }
        val total = list.sumOf { it.size }.coerceAtLeast(1)
        Row(Modifier.fillMaxSize()) {
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(12.dp)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(Color(0xFF2A2B31), r * .32f, c)
                var a = -90f
                list.take(12).forEachIndexed { i, n ->
                    val sw = 360f * n.size / total
                    if (sw > .5f) drawArc(colors[i % colors.size], a, sw - .6f, false, Offset(c.x - r * .7f, c.y - r * .7f), Size(r * 1.4f, r * 1.4f), style = Stroke(r * .55f))
                    a += sw
                }
            }
            LazyColumn(Modifier.weight(1.3f).fillMaxHeight()) {
                items(list.size) { i -> val n = list[i]
                    Row(Modifier.fillMaxWidth().clickable(enabled = n.dir) { dir = n.file }.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(k.shape).background(if (i < 12) colors[i % colors.size] else k.line))
                        PIcon(if (n.dir) "folder" else "documents", k.text, 16.dp, Modifier.padding(start = 6.dp))
                        Column(Modifier.weight(1f).padding(start = 6.dp)) {
                            Text(n.file.name, color = k.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(k.shape).background(k.line)) {
                                Box(Modifier.fillMaxWidth(n.size.toFloat() / total).fillMaxHeight().background(if (i < 12) colors[i % colors.size] else k.sub))
                            }
                        }
                        Text(lxSize(n.size), color = k.sub, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- screenshot (gnome-screenshot / xfce4-screenshooter)

private tailrec fun Context.lxActivity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.lxActivity(); else -> null }

/** Saves [b] in Pictures/Screenshots; its uri. */
private fun saveShot(c: Context, b: Bitmap): Uri? = runCatching {
    val name = "Screenshot_" + java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date()) + ".png"
    if (Build.VERSION.SDK_INT >= 29) {
        val v = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name); put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Screenshots")
        }
        val u = c.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)!!
        c.contentResolver.openOutputStream(u)!!.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        u
    } else {
        val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots").apply { mkdirs() }
        val f = File(d, name); f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        android.media.MediaScannerConnection.scanFile(c, arrayOf(f.path), arrayOf("image/png"), null)
        Uri.fromFile(f)
    }
}.getOrNull()

/**
 * The screenshot tool of the Linux desktops: the desktop as it is (this window steps aside while the picture is taken), after a delay, saved in
 * Pictures/Screenshots; with root or Shizuku the whole phone screen can be taken too.
 */
@Composable
fun LinuxScreenshot() {
    val k = lxKit()
    val ctx = LocalContext.current
    val win = LocalDesktopWin.current
    val scope = rememberCoroutineScope()
    var wait by remember { mutableIntStateOf(0) }
    var shot by remember { mutableStateOf<Bitmap?>(null) }
    var shotUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("") }
    fun take() {
        val act = ctx.lxActivity() ?: run { status = tr("The screen could not be taken", "Ekran görüntüsü alınamadı"); return }
        scope.launch {
            win?.let { DesktopWindows.minimize(it) }
            delay(400L + wait * 1000L)
            val w = act.window; val v = w.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val ok = if (Build.VERSION.SDK_INT >= 26) kotlinx.coroutines.suspendCancellableCoroutine<Boolean> { cont ->
                runCatching { android.view.PixelCopy.request(w, b, { r -> cont.resumeWith(Result.success(r == android.view.PixelCopy.SUCCESS)) }, android.os.Handler(android.os.Looper.getMainLooper())) }
                    .onFailure { cont.resumeWith(Result.success(false)) }
            } else runCatching { v.draw(android.graphics.Canvas(b)); true }.getOrDefault(false)
            win?.let { it.min = false; DesktopWindows.front(it) }
            if (!ok) { status = tr("The screen could not be taken", "Ekran görüntüsü alınamadı"); return@launch }
            shot = b
            shotUri = withContext(Dispatchers.IO) { saveShot(ctx.applicationContext, b) }
            status = if (shotUri != null) tr("Saved in Pictures/Screenshots", "Resimler/Screenshots klasörüne kaydedildi") else tr("Could not save", "Kaydedilemedi")
        }
    }
    LxBody(k) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Take Screenshot", "Ekran Görüntüsü Al"), color = k.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Delay", "Gecikme"), color = k.sub, fontSize = 13.sp)
                listOf(0, 3, 5, 10).forEach { s -> LxButton(k, if (s == 0) tr("None", "Yok") else "$s s", primary = s == wait) { wait = s } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LxButton(k, tr("Desktop", "Masaüstü"), primary = true, icon = "camera") { take() }
                LxButton(k, tr("Whole phone screen", "Tüm telefon ekranı"), icon = "screenshot") {
                    scope.launch {
                        delay(wait * 1000L)
                        val started = com.umutk.pulse.features.TileActions.screenshot(ctx) { ok -> status = if (ok) tr("Saved in DCIM/Screenshots", "DCIM/Screenshots klasörüne kaydedildi") else tr("The screen could not be taken", "Ekran görüntüsü alınamadı") }
                        if (!started) status = tr("The whole screen needs root or Shizuku", "Tüm ekran için root ya da Shizuku gerekiyor")
                    }
                }
            }
            if (status.isNotEmpty()) Text(status, color = k.sub, fontSize = 12.sp)
        }
        shot?.let { b ->
            Image(b.asImageBitmap(), null, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp).clip(k.shape))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                shotUri?.let { u ->
                    LxButton(k, tr("Open", "Aç")) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, "image/png").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                    LxButton(k, tr("Copy", "Kopyala"), icon = "copy") {
                        runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newUri(ctx.contentResolver, "Screenshot", u)); status = tr("Copied", "Kopyalandı") }
                    }
                    LxButton(k, tr("Share", "Paylaş")) {
                        runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- clipboard history (Clipman / Clipboard Indicator)

/** The clipboard history of the Linux desktops: what was copied (kept by Pulse's keyboard, and the copy in hand now); a tap copies it again. */
@Composable
fun LinuxClipboard() {
    val k = lxKit()
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    var items by remember { mutableStateOf(emptyList<com.umutk.pulse.extras.keyboard.ClipItem>()) }
    var status by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val now = runCatching { cm.primaryClip?.getItemAt(0)?.coerceToText(app)?.toString()?.trim() }.getOrNull().orEmpty()
            val l = com.umutk.pulse.extras.keyboard.ClipStore.load(app)
            if (now.isNotEmpty() && l.none { it.image == null && com.umutk.pulse.extras.keyboard.ClipStore.sameText(it.text, now) }) com.umutk.pulse.extras.keyboard.ClipStore.addText(app, now) else l
        }
    }
    LxBody(k) {
        Row(Modifier.fillMaxWidth().background(k.panel).padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Clipboard", "Pano"), color = k.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            LxButton(k, tr("Clear history", "Geçmişi temizle"), enabled = items.any { !it.pinned }) { items = com.umutk.pulse.extras.keyboard.ClipStore.clear(ctx.applicationContext) }
        }
        if (status.isNotEmpty()) Text(status, color = k.accent, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
        if (items.isEmpty()) Text(tr("Nothing copied yet", "Henüz bir şey kopyalanmadı"), color = k.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(items, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp).clip(k.shape).background(k.panel).clickable {
                    runCatching {
                        if (c.image != null) {
                            val u = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(c.image))
                            cm.setPrimaryClip(ClipData.newUri(ctx.contentResolver, "Pulse", u))
                        } else cm.setPrimaryClip(ClipData.newPlainText("Pulse", c.text))
                        status = tr("Copied", "Kopyalandı")
                    }.onFailure { status = tr("Could not copy", "Kopyalanamadı") }
                }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(if (c.image != null) "gallery" else "clipboard", k.sub, 16.dp)
                    Text(if (c.image != null) (c.text.ifBlank { tr("Picture", "Resim") }) else c.text, color = k.text, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Box(Modifier.size(28.dp).clip(k.shape).clickable { items = com.umutk.pulse.extras.keyboard.ClipStore.togglePin(ctx.applicationContext, c.id) }, contentAlignment = Alignment.Center) {
                        PIcon("pin", if (c.pinned) k.accent else k.sub, 15.dp)
                    }
                    Box(Modifier.size(28.dp).clip(k.shape).clickable { items = com.umutk.pulse.extras.keyboard.ClipStore.delete(ctx.applicationContext, setOf(c.id)) }, contentAlignment = Alignment.Center) {
                        PIcon("close", k.sub, 15.dp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- notifications

/** The notification centre of the Linux desktops: the phone's notifications, newest first, in the distribution's colours; a tap opens the app. */
@Composable
fun LinuxNotifications() {
    val k = lxKit()
    val ctx = LocalContext.current
    val NH = com.umutk.pulse.extras.notifhist.NotifHist
    var on by remember { mutableStateOf(NH.enabled(ctx) && NH.hasAccess(ctx)) }
    LaunchedEffect(Unit) { NH.load(ctx); while (true) { on = NH.enabled(ctx) && NH.hasAccess(ctx); delay(1500) } }
    val entries by NH.entries.collectAsState()
    LxBody(k) {
        Row(Modifier.fillMaxWidth().background(k.panel).padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Notifications", "Bildirimler"), color = k.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (on) LxButton(k, tr("Clear", "Temizle"), enabled = entries.isNotEmpty()) { NH.clear(ctx) }
        }
        if (!on) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Notifications show here once Pulse may keep them.", "Pulse bildirimleri tutabildiğinde burada görünürler."), color = k.text, fontSize = 13.sp)
                LxButton(k, tr("Keep notifications", "Bildirimleri tut"), primary = true) {
                    NH.setEnabled(ctx, true)
                    if (!NH.hasAccess(ctx)) runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
            return@LxBody
        }
        if (entries.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PIcon("bell", k.sub, 42.dp)
            Text(tr("No Notifications", "Bildirim Yok"), color = k.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        val fmt = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(entries.take(150)) { e ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp).clip(k.shape).background(k.panel).clickable {
                    runCatching { ctx.packageManager.getLaunchIntentForPackage(e.pkg)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(e.app, color = k.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(fmt.format(java.util.Date(e.time)), color = k.sub, fontSize = 11.sp)
                    }
                    if (e.title.isNotEmpty()) Text(e.title, color = k.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (e.text.isNotEmpty()) Text(e.text, color = k.text, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
