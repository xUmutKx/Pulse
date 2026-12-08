package com.umutk.pulse.watch.apps

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import com.umutk.pulse.watch.link.PhoneLink
import com.umutk.pulse.watch.link.Progress
import com.umutk.pulse.watch.link.copyFromPhone
import com.umutk.pulse.watch.link.sendToPhone
import com.umutk.pulse.watch.link.watchMediaDir
import com.umutk.pulse.watch.ui.Chip
import com.umutk.pulse.watch.ui.Header
import com.umutk.pulse.watch.ui.Page
import com.umutk.pulse.watch.ui.RoundButton
import com.umutk.pulse.watch.ui.T
import com.umutk.pulse.watch.ui.W
import com.umutk.pulse.watch.ui.tick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.DateFormat
import java.util.Date

// ---- Files: an explorer made for the round screen, for the watch's storage and the phone's, with copies both ways ------------------------------
//
// The list curves with the glass (ScalingLazyColumn); the top has the place, the way up and ⋮ (sort, hidden files, new folder, free space); a file opens
// its own round page of actions: send to the phone or copy to the watch, install an APK, play, rename, delete, and its details. A copy shows as a ring
// round the edge with its speed and the way it goes (Wi-Fi is several times faster than Bluetooth, and is used whenever the phone can be reached on it).

/** One entry of a folder, of the watch or of the phone. */
private class Entry(val name: String, val dir: Boolean, val size: Long, val time: Long, val path: String)

private fun human(b: Long): String = when {
    b >= 1L shl 30 -> "%.1f GB".format(b / 1073741824.0)
    b >= 1L shl 20 -> "%.1f MB".format(b / 1048576.0)
    b >= 1024 -> "${b / 1024} KB"
    else -> "$b B"
}

private fun kind(n: String): String = when (n.substringAfterLast('.', "").lowercase()) {
    "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav" -> "🎵"
    "mp4", "mkv", "webm", "3gp", "mov" -> "🎬"
    "jpg", "jpeg", "png", "webp", "gif", "heic" -> "🖼"
    "apk", "apks" -> "📦"
    "zip", "7z", "rar", "tar", "gz" -> "🗜"
    "txt", "md", "json", "log", "csv" -> "📝"
    "pdf" -> "📕"
    else -> "📄"
}

private fun sorted(l: List<Entry>, by: Int): List<Entry> = when (by) {
    1 -> l.sortedWith(compareBy<Entry>({ !it.dir }, { -it.size }))
    2 -> l.sortedWith(compareBy<Entry>({ !it.dir }, { -it.time }))
    else -> l.sortedWith(compareBy<Entry>({ !it.dir }, { it.name.lowercase() }))
}

/** The watch's own files (Received, then the whole storage when the watch allows it). */
@Composable
fun FilesScreen() = Explorer(phone = false)

/** The phone's shared storage, over the link. */
@Composable
fun PhoneFilesScreen() = NeedsLink { Explorer(phone = true) }

@Composable
private fun Explorer(phone: Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val received = remember { watchMediaDir(ctx) }
    // the watch: "" is the list of places; the phone: "" is its storage root
    var path by remember { mutableStateOf(if (phone) "" else received.path) }
    var root by remember { mutableStateOf("") }
    var list by remember { mutableStateOf<List<Entry>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var sortBy by remember { mutableIntStateOf(Prefs.int("files_sort")) }
    var hidden by remember { mutableStateOf(Prefs.int("files_hidden") == 1) }
    var menu by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Entry?>(null) }
    var job by remember { mutableStateOf<Pair<String, Progress>?>(null) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(path, reload, sortBy, hidden) {
        list = null
        list = if (phone) {
            val r = PhoneLink.tryAsk(ctx, "list", JSONObject().put("p", path))
            if (r == null) emptyList() else {
                root = r.optString("root"); if (path.isEmpty()) path = r.optString("p")
                val a = r.optJSONArray("items")
                sorted((0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it) }.map { o ->
                    Entry(o.optString("n"), o.optBoolean("d"), o.optLong("s"), o.optLong("m"), path.trimEnd('/') + "/" + o.optString("n"))
                }, sortBy)
            }
        } else withContext(Dispatchers.IO) {
            val d = File(path)
            sorted((d.listFiles() ?: emptyArray()).filter { hidden || !it.name.startsWith(".") }.map { Entry(it.name, it.isDirectory, if (it.isFile) it.length() else 0L, it.lastModified(), it.path) }, sortBy)
        }
    }

    fun run(title: String, block: suspend ((Progress) -> Unit) -> Boolean) {
        if (job != null) return
        scope.launch {
            job = title to Progress(0f, 0L, false); note = ""
            val ok = runCatching { block { p -> job = title to p } }.getOrDefault(false)
            job = null
            note = if (ok) "✓ $title" else "✕ $title"
            tick(ctx, strong = true); reload++
        }
    }
    fun copyIn(e: Entry, to: File = received) = run(e.name) { p -> copyFromPhone(ctx, e.path, e.size, to.apply { mkdirs() }, p) != null }
    fun send(e: Entry) = run(e.name) { p -> sendToPhone(ctx, File(e.path), p) }

    val atWatchTop = !phone && (path == received.path || path == Environment.getExternalStorageDirectory().path)
    val canUp = if (phone) path.isNotEmpty() && path != root else !atWatchTop
    val title = when {
        phone && (path == root || path.isEmpty()) -> PhoneLink.phoneName.ifEmpty { "Phone" }
        !phone && path == received.path -> "Received"
        !phone && path == Environment.getExternalStorageDirectory().path -> "Watch"
        else -> path.substringAfterLast('/')
    }

    val o = open
    if (o != null) { Actions(o, phone, onClose = { open = null }, onCopy = { copyIn(o); open = null }, onSend = { send(o); open = null }, onChanged = { open = null; reload++ }); return }
    if (menu) {
        Menu(sortBy, hidden, phone, freeOf = if (phone) null else File(path.ifEmpty { received.path }),
            onSort = { sortBy = it; Prefs.putInt("files_sort", it) },
            onHidden = { hidden = it; Prefs.putInt("files_hidden", if (it) 1 else 0) },
            onNewFolder = { File(path, "New folder" + (1..99).first { !File(path, "New folder" + if (it == 1) "" else " $it").exists() }.let { if (it == 1) "" else " $it" }).mkdirs(); reload++ },
            onClose = { menu = false })
        return
    }

    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header(title) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (canUp) RoundButton("↰", size = 36.dp, textSize = 15.sp) { path = path.substringBeforeLast('/').ifEmpty { "/" } }
                    if (!phone) {
                        RoundButton("📥", size = 36.dp, textSize = 14.sp, color = if (path == received.path) W.accent.copy(alpha = .35f) else W.card) { path = received.path }
                        RoundButton("⌚", size = 36.dp, textSize = 14.sp, color = if (path == Environment.getExternalStorageDirectory().path) W.accent.copy(alpha = .35f) else W.card) { path = Environment.getExternalStorageDirectory().path }
                    }
                    RoundButton("⋮", size = 36.dp, textSize = 16.sp) { menu = true }
                }
            }
            if (note.isNotEmpty()) item { T(note, color = W.sub, size = 11.sp, maxLines = 1) }
            if (!phone && path == Environment.getExternalStorageDirectory().path && Environment.getExternalStorageDirectory().listFiles() == null) item {
                Chip("All files", "🔓", "Let Files see the storage") {
                    runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        .onFailure { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                }
            }
            val l = list
            when {
                l == null -> item { T("…", color = W.sub) }
                l.isEmpty() -> item { T(if (phone && PhoneLink.state != PhoneLink.State.ON) "No phone" else "Empty", color = W.sub, size = 13.sp) }
                else -> items(l) { e ->
                    Chip(e.name, if (e.dir) "📁" else kind(e.name), if (e.dir) null else human(e.size)) {
                        if (e.dir) path = e.path else open = e
                    }
                }
            }
        }
        job?.let { (n, p) -> CopyRing(n, p) }
    }
}

/** A copy under way: a ring round the edge, the share, the speed and the way. */
@Composable
private fun CopyRing(name: String, p: Progress) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .78f))) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val sw = 6.dp.toPx()
            drawArc(W.card, -90f, 360f, false, style = Stroke(sw))
            drawArc(W.accent, -90f, 360f * p.done.coerceIn(0f, 1f), false, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(Modifier.align(Alignment.Center).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T("${(p.done * 100).toInt()}%", size = 26.sp, weight = FontWeight.Bold)
            T(name, color = W.sub, size = 11.sp, maxLines = 1, align = TextAlign.Center)
            T((if (p.wifi) "Wi-Fi  " else "Bluetooth  ") + human(p.bps) + "/s", color = W.accent, size = 11.sp)
        }
    }
}

/** ⋮ of a folder: the order, hidden files, a new folder and the free space. */
@Composable
private fun Menu(sortBy: Int, hidden: Boolean, phone: Boolean, freeOf: File?, onSort: (Int) -> Unit, onHidden: (Boolean) -> Unit, onNewFolder: () -> Unit, onClose: () -> Unit) {
    androidx.activity.compose.BackHandler { onClose() }
    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { Header("⋮") }
            listOf("Name", "Size", "Date").forEachIndexed { i, s ->
                item { Chip(s, if (sortBy == i) "●" else "○", color = if (sortBy == i) W.accent.copy(alpha = .25f) else W.card) { onSort(i); onClose() } }
            }
            if (!phone) {
                item { Chip("Hidden files", if (hidden) "👁" else "◌", if (hidden) "Shown" else "Hidden") { onHidden(!hidden); onClose() } }
                item { Chip("New folder", "➕") { onNewFolder(); onClose() } }
                freeOf?.let { f -> item { T("${human(f.usableSpace)} free of ${human(f.totalSpace)}", color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) } }
            }
            item { Chip("Close", "✕") { onClose() } }
        }
    }
}

/** The round page of one file: what can be done with it, and its details. */
@Composable
private fun Actions(e: Entry, phone: Boolean, onClose: () -> Unit, onCopy: () -> Unit, onSend: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler { onClose() }
    val ext = e.name.substringAfterLast('.', "").lowercase()
    Page(showTime = false) {
        ScalingLazyColumn(Modifier.fillMaxSize()) {
            item { T(kind(e.name), size = 26.sp) }
            item { T(e.name, size = 13.sp, weight = FontWeight.SemiBold, maxLines = 2, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            item { T(human(e.size) + "  ·  " + DateFormat.getDateInstance(DateFormat.SHORT).format(Date(e.time)), color = W.sub, size = 11.sp, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            if (phone) item { Chip("Copy to the watch", "⌚", "Received") { onCopy() } }
            else {
                item { Chip("Send to the phone", "📲", "Download/Pulse/Watch") { onSend() } }
                if (ext == "apk") item { Chip("Install", "📦") { ApkInstall.install(ctx, File(e.path)); onClose() } }
                if (kind(e.name) == "🎵" || kind(e.name) == "🎬") item { Chip("Play", "▶") { Apps.open(if (kind(e.name) == "🎵") "music" else "video") } }
                item {
                    Chip("Rename", "✏") {
                        // the watch's own text input (keyboard, voice, handwriting)
                        Rename.ask = e.path; Apps.open("files_rename")
                    }
                }
                item {
                    Chip(if (confirmDelete) "Delete for good?" else "Delete", "🗑", color = if (confirmDelete) W.red.copy(alpha = .4f) else W.card) {
                        if (!confirmDelete) confirmDelete = true else { File(e.path).let { if (it.isDirectory) it.deleteRecursively() else it.delete() }; onChanged() }
                    }
                }
            }
            item { Chip("Close", "✕") { onClose() } }
        }
    }
}

/** The new name of a file, typed with the watch's own input. */
object Rename { var ask = "" }

@Composable
fun RenameScreen() {
    val f = remember { File(Rename.ask) }
    var done by remember { mutableStateOf(false) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val t = r.data?.let { android.app.RemoteInput.getResultsFromIntent(it)?.getCharSequence("name")?.toString() }?.trim()
        if (!t.isNullOrEmpty() && !t.contains('/')) f.renameTo(File(f.parentFile, t))
        done = true
    }
    LaunchedEffect(Unit) {
        val i = androidx.wear.input.RemoteInputIntentHelper.createActionRemoteInputIntent()
        androidx.wear.input.RemoteInputIntentHelper.putRemoteInputsExtra(i, listOf(android.app.RemoteInput.Builder("name").setLabel(f.name).build()))
        runCatching { launcher.launch(i) }.onFailure { done = true }
    }
    Page { Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { T(if (done) "✓" else "…", color = W.sub, size = 20.sp) } }
    val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
    if (done) LaunchedEffect(Unit) { back?.onBackPressedDispatcher?.onBackPressed() }
}

/** Installs an APK on the watch with the system's installer (it asks before it installs; "unknown apps" must be allowed for Pulse Watch once). */
object ApkInstall {
    fun install(c: Context, f: File) {
        runCatching {
            val pi = c.packageManager.packageInstaller
            val id = pi.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
            pi.openSession(id).use { s ->
                s.openWrite("base.apk", 0, f.length()).use { o -> f.inputStream().use { it.copyTo(o) }; s.fsync(o) }
                val cb = PendingIntent.getBroadcast(c, id, Intent(c, InstallResult::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                s.commit(cb.intentSender)
            }
        }.onFailure {
            runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}

/** The installer's answer: when it wants the person to agree, its page is opened. */
class InstallResult : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -99) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION") val confirm = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
            runCatching { c.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
