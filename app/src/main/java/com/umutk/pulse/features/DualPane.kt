package com.umutk.pulse.features

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** A name that is free in [dir]: "a.txt", "a (2).txt", … */
private fun freeName(dir: File, name: String, isDir: Boolean): File {
    var out = File(dir, name)
    val dot = if (isDir) -1 else name.lastIndexOf('.')
    var n = 1
    while (out.exists()) {
        n++
        out = File(dir, if (dot > 0) name.substring(0, dot) + " ($n)" + name.substring(dot) else "$name ($n)")
    }
    return out
}

/** Copies (or moves) [files] into [into]; returns how many made it. A move removes the original only after its copy is complete. */
private fun transfer(files: List<File>, into: File, move: Boolean): Int = files.count { f ->
    runCatching {
        // a folder cannot go into itself
        if (into.canonicalPath == f.canonicalPath || into.canonicalPath.startsWith(f.canonicalPath + "/")) return@runCatching false
        if (move && f.parentFile?.canonicalPath == into.canonicalPath) return@runCatching false
        val to = freeName(into, f.name, f.isDirectory)
        if (move && f.renameTo(to)) { FilesKeep.moved(f, to); return@runCatching true }
        val ok = if (f.isDirectory) f.copyRecursively(to) else { f.copyTo(to); to.length() == f.length() }
        if (!ok) { to.deleteRecursively(); return@runCatching false }
        to.setLastModified(f.lastModified())
        if (move) { f.deleteRecursively(); FilesKeep.moved(f, to) }
        true
    }.getOrDefault(false)
}

/** Two folders side by side (or one above the other): copy, move or delete what is ticked from one to the other. */
@Composable
fun DualPaneScreen(top: File, back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    FilesPrefs.load(ctx); FilesKeep.init(ctx); FilesLock.load(ctx)
    val sp = remember { com.umutk.pulse.filesPrefs(ctx) }
    fun kept(k: String) = sp.getString(k, null)?.takeIf { File(it).isDirectory && it.startsWith(top.path) && FilesLock.gate(it) == null }
    var left by rememberSaveable { mutableStateOf(kept("dual_left") ?: ExNav.lastHere?.takeIf { it.startsWith(top.path) && FilesLock.gate(it) == null } ?: top.path) }
    var right by rememberSaveable { mutableStateOf(kept("dual_right") ?: File(top, "Download").takeIf { it.isDirectory }?.path ?: top.path) }
    var stacked by remember { mutableStateOf(sp.getBoolean("dual_stacked", false)) }
    var active by rememberSaveable { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf(listOf(setOf<String>(), setOf())) }
    var rev by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var askDelete by remember { mutableStateOf(false) }
    fun dirOf(i: Int) = File(if (i == 0) left else right)
    fun go(i: Int, d: File) {
        FilesLock.gate(d.path)?.let { l -> FilesLock.ask(ctx, l) { go(i, d) }; return }
        if (i == 0) left = d.path else right = d.path
        sp.edit().putString(if (i == 0) "dual_left" else "dual_right", d.path).apply()
        picked = picked.toMutableList().also { it[i] = emptySet() }
    }
    BackHandler {
        val d = dirOf(active)
        if (picked[active].isNotEmpty()) picked = picked.toMutableList().also { it[active] = emptySet() }
        else if (d.path != top.path) d.parentFile?.let { go(active, it) }
        else back()
    }
    fun run(move: Boolean) {
        val files = picked[active].map { File(it) }
        val into = dirOf(1 - active)
        if (files.isEmpty() || busy) return
        busy = true; note = tr("Working…", "İşleniyor…")
        scope.launch {
            // a move takes the original away, so what is protected from deleting stays where it is
            val n = withContext(Dispatchers.IO) { val held = if (move) FilesKeep.blocked(files) else emptyList(); transfer(files.filter { it !in held }, into, move) }
            runCatching { android.media.MediaScannerConnection.scanFile(ctx, (files.map { it.path } + into.listFiles().orEmpty().filter { it.isFile }.map { it.path }).toTypedArray(), null, null) }
            note = (if (move) tr("$n moved", "$n öğe taşındı") else tr("$n copied", "$n öğe kopyalandı")) +
                if (n < files.size) tr(", ${files.size - n} failed", ", ${files.size - n} olmadı") else ""
            picked = listOf(emptySet(), emptySet()); busy = false; rev++
        }
    }

    @Composable
    fun Pane(i: Int, modifier: Modifier) {
        val path = if (i == 0) left else right
        val rows by produceState(emptyList<Pair<File, Boolean>>(), path, rev) {
            value = withContext(Dispatchers.IO) {
                File(path).listFiles().orEmpty().filter { (FilesPrefs.hidden || (!it.name.startsWith(".") && it.path !in FilesPrefs.appHidden)) && FilesLock.listed(it.path) }
                    .map { it to it.isDirectory }.sortedWith(compareBy<Pair<File, Boolean>> { !it.second }.thenBy { it.first.name.lowercase() })
            }
        }
        val on = active == i
        val shape = RoundedCornerShape(T.radius)
        Column(modifier.padding(3.dp).clip(shape).background(T.panel).border(if (on) 2.dp else 1.dp, if (on) Look.accent else T.line, shape)) {
            Row(Modifier.fillMaxWidth().clickable { active = i }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ToolButton("up", path != top.path, size = 34) { active = i; File(path).parentFile?.let { go(i, it) } }
                Text(if (path == top.path) tr("Storage", "Depolama") else File(path).name, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (picked[i].isNotEmpty()) Text("${picked[i].size}", color = Look.accent, fontSize = 12.sp, modifier = Modifier.padding(end = 6.dp))
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(rows, key = { it.first.path }) { (f, isDir) ->
                    val sel = f.path in picked[i]
                    fun flip() { active = i; picked = picked.toMutableList().also { it[i] = if (sel) it[i] - f.path else it[i] + f.path } }
                    Row(Modifier.fillMaxWidth().background(if (sel) Look.accent.copy(alpha = .18f) else Color.Transparent)
                        .clickable {
                            active = i
                            if (picked[i].isNotEmpty()) flip() else if (isDir) go(i, f) else com.umutk.pulse.files.home.openFileWithSystem(ctx, f)
                        }.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        // the icon is the tick: it picks the row
                        Box(Modifier.size(34.dp).clickable { flip() }, contentAlignment = Alignment.Center) {
                            FilesIc(if (sel) "check" else if (isDir) "folder" else fileTypeKey(f), if (isDir || sel) Look.accent else T.sub, 18.dp)
                        }
                        Column(Modifier.weight(1f).padding(vertical = 5.dp)) {
                            Text(f.name, color = T.text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!isDir) Text(exSize(f.length()), color = T.sub, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ToolHead(tr("Two folders", "İki klasör"), back) {
            ToolButton(if (stacked) "columns" else "listView") { stacked = !stacked; sp.edit().putBoolean("dual_stacked", stacked).apply() }
            ToolButton("refresh") { rev++ }
        }
        if (note.isNotEmpty()) Text(note, color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp))
        if (stacked) Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp)) {
            Pane(0, Modifier.weight(1f).fillMaxWidth()); Pane(1, Modifier.weight(1f).fillMaxWidth())
        } else Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp)) {
            Pane(0, Modifier.weight(1f)); Pane(1, Modifier.weight(1f))
        }
        val any = picked[active].isNotEmpty() && !busy
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            ToolButton("copy", any) { run(false) }
            ToolButton("move", any) { run(true) }
            // the other pane shows the same folder as this one
            ToolButton("folderLink") { go(1 - active, dirOf(active)) }
            ToolButton("newfolder", !busy) {
                val made = freeName(dirOf(active), tr("New folder", "Yeni klasör"), true)
                note = if (made.mkdirs()) tr("Made ${made.name}", "${made.name} oluşturuldu") else tr("Could not make a folder", "Klasör oluşturulamadı")
                rev++
            }
            ToolButton("delete", any) { askDelete = true }
        }
    }
    if (askDelete) {
        val files = picked[active].map { File(it) }
        com.umutk.pulse.WinAlert(onDismissRequest = { askDelete = false }, title = { Text(tr("Delete ${files.size} items?", "${files.size} öğe silinsin mi?")) },
            text = { Text(if (FilesPrefs.recycle) tr("They go to the recycle bin.", "Geri dönüşüm kutusuna gider.") else tr("This cannot be undone.", "Bu geri alınamaz.")) },
            confirmButton = { com.umutk.pulse.PButton(tr("Delete", "Sil"), danger = true) {
                askDelete = false; busy = true
                scope.launch {
                    val n = withContext(Dispatchers.IO) {
                        val locked = FilesKeep.blocked(files)
                        files.filter { it !in locked }.count { runCatching { if (FilesPrefs.recycle) RecycleBin.trash(it) else it.deleteRecursively() }.getOrDefault(false) }
                    }
                    runCatching { android.media.MediaScannerConnection.scanFile(ctx, files.map { it.path }.toTypedArray(), null, null) }
                    note = tr("$n deleted", "$n öğe silindi") + if (n < files.size) tr(", ${files.size - n} kept", ", ${files.size - n} tanesi kaldı") else ""
                    picked = listOf(emptySet(), emptySet()); busy = false; rev++
                }
            } },
            dismissButton = { com.umutk.pulse.PButton(tr("Cancel", "İptal")) { askDelete = false } })
    }
}
