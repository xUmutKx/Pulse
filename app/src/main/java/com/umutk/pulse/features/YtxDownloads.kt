package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PProgress
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/** YTXTube's songs and videos on Pulse's own Downloads page: read from the copy its process keeps (Downloads.copyOut there). What is finished stays for a day. */
internal object YtxDownloads {
    private class Row1(val name: String, val state: String, val done: Long, val total: Long, val path: String, val error: String)

    private fun read(c: Context): List<Row1> = runCatching {
        val day = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        File(c.filesDir, "ytx_dl.tsv").takeIf { it.exists() }?.readLines().orEmpty().mapNotNull { l ->
            val f = l.split('\t'); if (f.size < 6) null else Row1(f[0], f[1], f[2].toLongOrNull() ?: 0L, f[3].toLongOrNull() ?: -1L, f[4], f[5])
        }.filter { it.state != "Complete" || File(it.path).lastModified() > day }
    }.getOrDefault(emptyList())

    private fun size(b: Long) = if (b >= 1L shl 30) "%.2f GB".format(b / 1073741824.0) else "%.1f MB".format(b.coerceAtLeast(0L) / 1048576.0)

    @Composable fun Rows(alone: Boolean) {
        val ctx = LocalContext.current
        var list by remember { mutableStateOf(emptyList<Row1>()) }
        LaunchedEffect(Unit) { while (true) { list = withContext(Dispatchers.IO) { read(ctx) }; delay(1500) } }
        if (alone && list.isEmpty()) Text(tr("No downloads", "İndirme yok"), color = T.sub, fontSize = 13.sp)
        for (r in list) PCard(Modifier.fillMaxWidth().clickable { runCatching { ctx.startActivity(Intent().setClassName(ctx, "com.umutk.pulse.extras.ytx.YtxActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PIcon(if (r.path.endsWith(".m4a")) "music" else "video", T.text, 24.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(r.name, color = T.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val pct = if (r.total > 0) (r.done * 100 / r.total).coerceIn(0, 100) else 0
                    val said = when (r.state) {
                        "Complete" -> tr("Done", "Bitti") + "  ·  " + size(r.total)
                        "Failed" -> r.error.ifBlank { tr("Failed", "Olmadı") }
                        "Paused" -> tr("Paused", "Duraklatıldı")
                        "Queued" -> tr("Waiting", "Bekliyor")
                        "Processing" -> tr("Finishing", "Bitiriliyor")
                        else -> tr("$pct%", "%$pct") + (if (r.total > 0) "  ·  ${size(r.done)} / ${size(r.total)}" else "")
                    }
                    Text(said, color = T.sub, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (r.state == "Downloading" || r.state == "Processing") PProgress(if (r.state == "Processing" || r.total <= 0) null else pct / 100f, Modifier.padding(top = 5.dp).fillMaxWidth())
                }
            }
        }
    }
}
