package com.umutk.pulse.extras.gamehub

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PDialog
import com.umutk.pulse.PIcon
import com.umutk.pulse.PulsePick
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The rows that export and import game saves: for one game ([only]), or for all of them (in Game Hub's settings). */
@Composable
internal fun GameSaveRows(pal: Pal, only: String? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // what is waiting to be written lies in a file: the screen may be made anew while the picker is up
    val waiting = remember { File(ctx.cacheDir, "gamesaves-export.json") }
    var ask by remember(only) { mutableStateOf<List<GameSaves.Entry>?>(null) }
    var undoable by rememberSaveable(only) { mutableStateOf(only == null && GameSaves.canUndo(ctx)) }

    val write = rememberLauncherForActivityResult(PulsePick.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri, "wt")!!.use { o -> waiting.inputStream().use { it.copyTo(o) } } }.isSuccess
            }
            toast(ctx, if (ok) tr("Saves exported", "Kayıtlar dışa aktarıldı") else tr("Could not write the file", "Dosya yazılamadı"))
        }
    }
    val pick = rememberLauncherForActivityResult(PulsePick.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val read = withContext(Dispatchers.IO) { readSaves(ctx, uri) }
            read.fold({ all ->
                val mine = if (only == null) all else all.filter { it.id == only }
                if (mine.isEmpty()) { toast(ctx, tr("This file holds no save of this game", "Bu dosyada bu oyunun kaydı yok")) } else { ask = mine }
                Unit
            }, { toast(ctx, it.message ?: tr("The file could not be read", "Dosya okunamadı")) })
        }
    }

    fun ids() = if (only != null) listOf(only) else GameSaves.games(ctx).map { it.first }

    Column(Modifier.fillMaxWidth()) {
        SaveRow(pal, "download", if (only == null) tr("Export all saves", "Tüm kayıtları dışa aktar") else tr("Export save", "Kaydı dışa aktar")) {
            val list = ids()
            GameSaves.gather(ctx, list) {
                scope.launch {
                    val name = withContext(Dispatchers.IO) {
                        val text = GameSaves.export(ctx, list) ?: return@withContext null
                        waiting.writeText(text)
                        val who = if (only == null) tr("game-saves", "oyun-kayitlari") else GameSaves.games(ctx).toMap()[only].orEmpty().replace(Regex("[/\\\\:*?\"<>|]"), "").ifBlank { only }
                        "pulse-$who-${java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())}.json"
                    }
                    if (name == null) toast(ctx, tr("There is no save yet", "Henüz kayıt yok")) else write.launch(name)
                }
            }
        }
        SaveRow(pal, "archive", if (only == null) tr("Import saves", "Kayıtları içe aktar") else tr("Import save", "Kaydı içe aktar")) { pick.launch(arrayOf("*/*")) }
        if (undoable) SaveRow(pal, "history", tr("Undo the last import", "Son içe aktarmayı geri al")) {
            val n = GameSaves.undo(ctx)
            undoable = false
            toast(ctx, if (n > 0) tr("The saves from before are back", "Önceki kayıtlar geri geldi") else tr("Nothing to undo", "Geri alınacak bir şey yok"))
        }
    }

    ask?.let { entries ->
        val names = entries.take(8).joinToString(", ") { it.name } + if (entries.size > 8) "…" else ""
        PDialog(
            tr("Import saves", "Kayıtları içe aktar"),
            tr("$names\n\nThe saves these games have on this phone will be replaced. The old ones are kept, and the import can be undone.", "$names\n\nBu oyunların telefondaki kayıtları değişecek. Eskileri saklanır, içe aktarma geri alınabilir."),
            tr("Replace", "Değiştir"),
            onConfirm = {
                ask = null
                // first make sure what is on the phone now is in a file, so that it can be kept
                GameSaves.gather(ctx, entries.map { it.id }) {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { runCatching { GameSaves.restore(ctx, entries) }.isSuccess }
                        undoable = GameSaves.canUndo(ctx)
                        toast(ctx, if (ok) tr("Saves imported", "Kayıtlar içe aktarıldı") else tr("The import failed", "İçe aktarılamadı"))
                    }
                }
            },
            onDismiss = { ask = null },
        )
    }
}

private fun readSaves(c: Context, uri: Uri): Result<List<GameSaves.Entry>> = runCatching {
    val bytes = c.contentResolver.openInputStream(uri)!!.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(65536)
        while (true) { val n = input.read(buf); if (n < 0) break; out.write(buf, 0, n); require(out.size() <= GameSaves.FILE_MAX) }
        out.toByteArray()
    }
    GameSaves.parse(String(bytes))
}.getOrElse { Result.failure(IllegalStateException(tr("The file could not be read", "Dosya okunamadı"))) }

@Composable
private fun SaveRow(pal: Pal, icon: String, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(pal.radius)).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        PIcon(icon, pal.sub, 20.dp)
        Text(label, color = pal.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 14.dp))
    }
}
