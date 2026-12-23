package com.umutk.pulse.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import java.io.File

/**
 * The Recycle Bin: deleted files are moved into .pulse_trash at the storage root (when the option is on),
 * and each one's original place is kept in .origins so it can be put back.
 */
object RecycleBin {
    fun dir(): File = com.umutk.pulse.PulseDirs.trash()
    private fun origins() = File(dir(), ".origins")

    /** Original path of every trashed file: trash name to where it came from. */
    fun map(): Map<String, String> = runCatching {
        origins().readLines().mapNotNull { line -> line.split('\t', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
    }.getOrDefault(emptyMap())

    /** Records where a trashed file came from. */
    fun remember(trashed: File, original: File) {
        runCatching { dir().mkdirs(); origins().appendText("${trashed.name}\t${original.absolutePath}\n") }
    }

    /** Records many at once (one write for a whole selection). */
    fun rememberAll(moves: List<Pair<File, File>>) {
        if (moves.isEmpty()) return
        runCatching { dir().mkdirs(); origins().appendText(moves.joinToString("") { (t, f) -> "${t.name}\t${f.absolutePath}\n" }) }
    }

    /** Moves a file or folder into the bin and remembers where it was (a file that cannot be moved is copied there first, so it can still be restored). False when it could not be saved. */
    fun trash(f: File): Boolean = runCatching {
        // locked against deletion: it stays where it is
        if (FilesKeep.blocked(listOf(f)).isNotEmpty()) return@runCatching false
        // the bin is off (the default): the file is deleted for good, nothing piles up in the bin
        if (!FilesPrefs.recycle && !com.umutk.pulse.Opt.recycle) return@runCatching f.deleteRecursively()
        val d = dir().apply { mkdirs() }
        val t = File(d, "${System.currentTimeMillis()}-0-${f.name}")
        if (!f.renameTo(t)) { if (!f.copyRecursively(t, true)) return@runCatching false; f.deleteRecursively() }
        remember(t, f); true
    }.getOrDefault(false)

    /** When a file went into the bin: the time at the front of its bin name (a move keeps the file's own date, so that one cannot be used). */
    fun trashedAt(f: File): Long = f.name.substringBefore('-').toLongOrNull() ?: f.lastModified()

    private const val KEEP_MS = 30L * 24 * 3600 * 1000

    /** What is in the bin, newest first; anything older than 30 days is deleted for good first. */
    fun items(): List<File> {
        val all = dir().listFiles()?.filter { it.name != ".origins" }.orEmpty()
        val now = System.currentTimeMillis()
        val (old, keep) = all.partition { now - trashedAt(it) > KEEP_MS }
        old.forEach { runCatching { it.deleteRecursively() } }
        // one write of the record for all of them (one write per file made a full bin crawl)
        if (old.isNotEmpty()) forget(old.map { it.name }.toSet())
        return keep.sortedByDescending { trashedAt(it) }
    }

    /** Puts a trashed file back where it was; falls back to Downloads/Pulse/restored when that place is taken or gone. */
    fun restore(f: File): String {
        val was = map()[f.name]?.let { File(it) }
        val name = f.name.substringAfter('-').substringAfter('-')
        var target = was ?: File(com.umutk.pulse.PulseDirs.sub("restored"), name)
        // the old place is taken (or unknown): Download/Pulse/restored, with a number when that name is taken there too
        if (was == null || was.exists()) {
            val d = com.umutk.pulse.PulseDirs.sub("restored")
            val base = name.substringBeforeLast('.'); val ext = name.substringAfterLast('.', "").let { if (it.isEmpty() || base.isEmpty()) "" else ".$it" }
            var n = 1
            target = File(d, name)
            while (target.exists()) { n++; target = File(d, if (ext.isEmpty()) "$name ($n)" else "$base ($n)$ext") }
        }
        target.parentFile?.mkdirs()
        var ok = f.renameTo(target)
        // another card or drive: a rename cannot cross it, a copy can
        if (!ok && !target.exists()) ok = runCatching { f.copyRecursively(target) }.getOrDefault(false).also { done -> if (done) f.deleteRecursively() else target.deleteRecursively() }
        if (ok) forget(f.name)
        return if (ok) com.umutk.pulse.tr("Restored ${target.name}", "${target.name} geri yüklendi") else com.umutk.pulse.tr("Could not restore $name", "$name geri yüklenemedi")
    }

    /** Deletes a trashed file for good and drops its record. */
    fun deleteForever(f: File) { f.deleteRecursively(); forget(f.name) }

    /** Deletes everything in the bin; call off the main thread (a big bin takes a while and froze the page when it ran on it). */
    fun empty() { dir().listFiles()?.filter { it.name != ".origins" }?.forEach { runCatching { it.deleteRecursively() } }; origins().delete() }

    private fun forget(name: String) = forget(setOf(name))

    private fun forget(names: Set<String>) {
        val left = map().filterKeys { it !in names }
        runCatching { origins().writeText(left.entries.joinToString("") { "${it.key}\t${it.value}\n" }) }
    }
}

/** The Recycle Bin page: what was deleted, with Restore, Delete for good and Empty. */
@Composable
fun RecycleBinPage() {
    var refresh by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    // read off the main thread: a full bin (or its first move into Download/Pulse) left the page black for a long time
    val files by androidx.compose.runtime.produceState<List<File>?>(null, refresh) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RecycleBin.items() } }
    val origin by androidx.compose.runtime.produceState(emptyMap<String, String>(), refresh) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RecycleBin.map() } }
    // an opaque page: opened as a desktop window of the Windows launcher it showed the wallpaper through its rows
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    // deleting and restoring run off the main thread (emptying a full bin on it froze the app); the list refreshes when they finish
    fun work(done: String? = null, job: () -> String?) {
        if (busy) return
        busy = true
        scope.launch {
            val msg = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { job() }.getOrNull() }
            note = done ?: msg.orEmpty(); busy = false; refresh++
        }
    }
    // a lazy list: only the rows on screen are built (every row of a full bin was built at once and the page stuttered)
    val list = files.orEmpty()
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().background(T.bg).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { PHead(com.umutk.pulse.tr("Recycle bin", "Geri dönüşüm kutusu"), com.umutk.pulse.tr("${list.size} items · kept 30 days", "${list.size} öğe · 30 gün saklanır"), guide = "recycle") }
        if (list.isNotEmpty()) item { Row(verticalAlignment = Alignment.CenterVertically) {
            PButton(if (busy) com.umutk.pulse.tr("Working…", "İşleniyor…") else com.umutk.pulse.tr("Empty now", "Şimdi boşalt"), danger = true) { work(com.umutk.pulse.tr("Bin emptied", "Kutu boşaltıldı")) { RecycleBin.empty(); null } }
        } }
        if (busy) item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth(), color = com.umutk.pulse.Look.accent) }
        if (note.isNotEmpty()) item { Text(note, color = T.sub, fontSize = 12.sp) }
        if (files != null && list.isEmpty()) item { Text(com.umutk.pulse.tr("The bin is empty.", "Kutu boş."), color = T.sub, fontSize = 13.sp) }
        items(list, key = { it.name }) { f ->
            PCard(Modifier.fillMaxWidth().background(T.panel.copy(alpha = 1f), RoundedCornerShape(T.radius))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon("delete", T.sub, 20.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name.substringAfter('-').substringAfter('-'), color = T.text, fontSize = 14.sp, maxLines = 1)
                        val left = ((30L * 24 * 3600 * 1000 - (System.currentTimeMillis() - RecycleBin.trashedAt(f))) / (24L * 3600 * 1000)).coerceAtLeast(0)
                        Text((origin[f.name] ?: "?") + "  ·  " + com.umutk.pulse.tr("$left days left", "$left gün kaldı"), color = T.sub, fontSize = 11.sp, maxLines = 1)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    PButton(com.umutk.pulse.tr("Restore", "Geri yükle")) { work { RecycleBin.restore(f) } }
                    Spacer(Modifier.width(8.dp))
                    PButton(com.umutk.pulse.tr("Delete", "Sil"), danger = true) { work { RecycleBin.deleteForever(f); null } }
                }
            }
        }
    }
}
