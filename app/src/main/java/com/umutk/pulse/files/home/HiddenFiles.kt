package com.umutk.pulse.files.home

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.T
import com.umutk.pulse.pageGutter
import com.umutk.pulse.tr
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A hidden folder or file (its name starts with a dot) wherever it lies, with everything in it counted. */
internal class HiddenEntry(val path: String, val dir: Boolean, val bytes: Long, val count: Int)

/** Every hidden folder and file of the storage, biggest first; the last list is kept on the phone, so the page opens with it at once. */
internal object HiddenFiles {
    @Volatile private var mem: List<HiddenEntry>? = null
    private fun file(c: Context) = File(c.cacheDir, "hidden_files.tsv")

    fun kept(c: Context): List<HiddenEntry>? = mem ?: runCatching {
        file(c).takeIf { it.isFile }?.readLines()?.mapNotNull { l ->
            val p = l.split('\t'); if (p.size != 4) null else HiddenEntry(p[3], p[0] == "d", p[1].toLong(), p[2].toInt())
        }
    }.getOrNull().also { if (it != null) mem = it }

    fun scan(c: Context, top: File): List<HiddenEntry> {
        val out = ArrayList<HiddenEntry>()
        fun size(d: File, depth: Int, sum: LongArray) {
            if (depth > 16) return
            for (f in d.listFiles() ?: return) {
                if (com.umutk.pulse.Compat.isLink(f)) continue
                if (f.isDirectory) size(f, depth + 1, sum) else if (f.isFile) { sum[0] += f.length(); sum[1]++ }
            }
        }
        fun walk(d: File, depth: Int) {
            if (depth > 16) return
            for (f in d.listFiles() ?: return) {
                if (com.umutk.pulse.Compat.isLink(f)) continue
                val folder = f.isDirectory
                if (f.name.startsWith(".")) {
                    val sum = LongArray(2)
                    if (folder) size(f, depth + 1, sum) else { sum[0] = f.length(); sum[1] = 1 }
                    out += HiddenEntry(f.path, folder, sum[0], sum[1].toInt())
                } else if (folder) walk(f, depth + 1)
            }
        }
        walk(top, 0)
        val l = out.sortedByDescending { it.bytes }
        // an unreadable mount reads as nothing: the last good list stays
        if (l.isEmpty() && !kept(c).isNullOrEmpty() && top.listFiles() == null) return kept(c)!!
        mem = l
        runCatching { file(c).writeText(l.filter { '\t' !in it.path && '\n' !in it.path }.joinToString("\n") { "${if (it.dir) "d" else "f"}\t${it.bytes}\t${it.count}\t${it.path}" }) }
        return l
    }
}

/** "Hidden" of the home page: the folders and files behind its number, wherever they lie on the storage. */
@Composable
internal fun HiddenFilesScreen(top: File, onBack: () -> Unit, onOpenDir: (String) -> Unit, onOpenFile: (File) -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(HiddenFiles.kept(ctx)) }
    LaunchedEffect(Unit) { list = withContext(Dispatchers.IO) { runCatching { HiddenFiles.scan(ctx, top) }.getOrNull() } ?: list.orEmpty() }
    androidx.activity.compose.BackHandler { onBack() }
    val shown = list?.filter { it.bytes > 0L }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable { onBack() }, contentAlignment = Alignment.Center) { PIcon("chevron", T.text, 22.dp, Modifier.rotate(180f)) }
            Text(tr("Hidden", "Gizli") + (shown?.let { " · ${it.size}" } ?: ""), color = T.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            shown?.let { l -> Text(android.text.format.Formatter.formatShortFileSize(ctx, l.sumOf { it.bytes }), color = T.sub, fontSize = 14.sp, modifier = Modifier.padding(end = 10.dp)) }
        }
        if (shown == null) com.umutk.pulse.Center(tr("Measuring…", "Ölçülüyor…"))
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = pageGutter, vertical = 4.dp)) {
            items(shown, key = { it.path }) { h ->
                val f = File(h.path)
                Row(Modifier.fillMaxWidth().clickable { if (h.dir) onOpenDir(h.path) else onOpenFile(f) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    PIcon(if (h.dir) "folder" else "document", if (h.dir) Color(0xFFFACC15) else T.sub, 26.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(f.name, color = T.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val where = f.parent.orEmpty().removePrefix(top.path).trim('/')
                        Text(listOf(where, if (h.dir) "${h.count}" else "").filter { it.isNotEmpty() }.joinToString(" · "), color = T.sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(android.text.format.Formatter.formatShortFileSize(ctx, h.bytes), color = T.text, fontSize = 14.sp)
                }
            }
        }
    }
}
