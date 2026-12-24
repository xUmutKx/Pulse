package com.umutk.pulse.features

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.RootSettings
import com.umutk.pulse.T
import com.umutk.pulse.duck.DuckItem
import com.umutk.pulse.duck.DuckLevel
import com.umutk.pulse.duck.duckEngine
import com.umutk.pulse.duck.duckSupported
import com.umutk.pulse.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The last scan, kept while Pulse runs: closing the tool neither stops it nor loses it. */
private object DuckScan {
    val results = mutableStateListOf<DuckItem>()
    var running by mutableStateOf(false)
    var error by mutableStateOf("")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    fun start(c: Context) {
        val engine = duckEngine ?: return
        if (job?.isActive == true) return
        results.clear(); error = ""; running = true
        val app = c.applicationContext
        job = scope.launch {
            // a detector or a native library that fails to load is shown, never a crash of Pulse
            try {
                engine.scan(app) { results.add(it) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.message ?: e.javaClass.simpleName
            } finally {
                running = false
            }
        }
    }
}

private fun levelColor(l: DuckLevel, other: Color): Color = when (l) {
    DuckLevel.DANGER -> Color(0xFFD13438)
    DuckLevel.WARNING -> Color(0xFFE5A100)
    DuckLevel.CLEAR -> Color(0xFF13A10E)
    DuckLevel.SUPPORT, DuckLevel.ERROR -> other
}

private fun levelName(l: DuckLevel): String = when (l) {
    DuckLevel.DANGER -> tr("Danger", "Tehlike")
    DuckLevel.WARNING -> tr("Warning", "Uyarı")
    DuckLevel.CLEAR -> tr("Clear", "Temiz")
    DuckLevel.SUPPORT -> tr("Not supported", "Desteklenmiyor")
    DuckLevel.ERROR -> tr("Failed", "Hata")
}

private fun DuckItem.text(): String = buildString {
    appendLine("[${levelName(level)}] $title: $verdict")
    facts.forEach { appendLine("  ${it.first}: ${it.second}") }
    blocks.forEach { (title, lines) -> appendLine("  $title"); lines.forEach { appendLine("    $it") } }
}

/** The Root manager: the root and Shizuku state, and the Duck Detector scan with its results. */
@Composable
fun RootManagerTool() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RootSettings()
        PCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PIcon("shieldOk", T.accent, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text("Duck Detector", color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (DuckScan.running) Text("${DuckScan.results.size}/${duckEngine?.total ?: 0}", color = T.sub, fontSize = 13.sp)
            }
            when {
                !duckSupported -> Text(tr("Needs Android 10 or later.", "Android 10 veya üstü gerekir."), color = T.sub, fontSize = 13.sp)
                duckEngine == null -> Text(tr("Not in this build.", "Bu sürümde yok."), color = T.sub, fontSize = 13.sp)
                else -> {
                    if (!DuckScan.running) PButton(tr("Scan", "Tara"), Modifier.fillMaxWidth()) { DuckScan.start(ctx) }
                    if (DuckScan.results.isNotEmpty()) {
                        Text(DuckLevel.values().mapNotNull { l -> DuckScan.results.count { it.level == l }.takeIf { it > 0 }?.let { "${levelName(l)} $it" } }.joinToString("  ·  "), color = T.sub, fontSize = 12.sp)
                        if (!DuckScan.running) PButton(tr("Copy results", "Sonuçları kopyala"), Modifier.fillMaxWidth(), compact = true) {
                            val all = DuckScan.results.sortedBy { it.level }.joinToString("\n") { it.text() }
                            (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Duck Detector", all))
                        }
                    }
                    if (DuckScan.error.isNotEmpty()) Text(DuckScan.error, color = levelColor(DuckLevel.DANGER, T.sub), fontSize = 12.sp)
                }
            }
            Text("eltavine/Duck-Detector-Refactoring · Apache 2.0", color = T.sub, fontSize = 11.sp)
        }
        // the worst findings first
        DuckScan.results.sortedBy { it.level }.forEach { item -> androidx.compose.runtime.key(item.id) { DuckCard(item) } }
    }
}

@Composable
private fun DuckCard(item: DuckItem) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(item.id) { mutableStateOf(false) }
    PCard(Modifier.clickable { open = !open }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(item.title, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(levelName(item.level), color = levelColor(item.level, T.sub), fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
        Text(item.verdict, color = T.sub, fontSize = 12.sp)
        if (open) {
            item.facts.forEach { Text("${it.first}: ${it.second}", color = T.text, fontSize = 12.sp) }
            item.blocks.forEach { (title, lines) ->
                Text(title, color = T.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                lines.forEach { Text(it, color = T.text, fontSize = 12.sp) }
            }
        }
    }
}
