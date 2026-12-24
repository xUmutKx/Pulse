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
                // the apps the scan names go to Smart hide's suggestions
                SmartHide.takeDuck(results.map { it.text() })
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
        SmartHideCard()
    }
}

@Composable
private fun DuckCard(item: DuckItem) {
    // what is wrong is shown with its details at once
    var open by androidx.compose.runtime.saveable.rememberSaveable(item.id) { mutableStateOf(item.level == DuckLevel.DANGER || item.level == DuckLevel.WARNING) }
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

/** Smart hide (features/SmartHide.kt): pick an app, it is hidden at once, in every user including Secure Folder. No templates or presets. */
@Composable
private fun SmartHideCard() {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var msg by androidx.compose.runtime.remember { mutableStateOf("") }
    var askReboot by androidx.compose.runtime.remember { mutableStateOf(false) }
    var askRecover by androidx.compose.runtime.remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (SmartHide.apps.isEmpty() && !SmartHide.busy) kotlinx.coroutines.withContext(Dispatchers.IO) { SmartHide.scan(ctx) }
    }
    fun work(block: () -> String) {
        if (SmartHide.busy) return
        SmartHide.busy = true
        scope.launch {
            msg = kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching(block).getOrElse { it.message ?: it.javaClass.simpleName } }
            SmartHide.busy = false
        }
    }
    val hma = SmartHide.hmaDir.isNotEmpty()
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PIcon("eyeOff", T.accent, 22.dp)
            Spacer(Modifier.width(10.dp))
            Text(tr("Smart hide", "Akıllı gizleme"), color = T.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (SmartHide.busy) Text("…", color = T.sub, fontSize = 13.sp)
            else androidx.compose.foundation.layout.Box(Modifier.clickable { scope.launch { kotlinx.coroutines.withContext(Dispatchers.IO) { SmartHide.scan(ctx) } } }.padding(4.dp)) { PIcon("refresh", T.sub, 20.dp) }
        }
        val way = when {
            hma && SmartHide.hmaMode == 1 -> "HMA-OSS ✓"
            hma -> "HMA-OSS (" + when (SmartHide.hmaMode) { 2 -> tr("no hooks", "kanca yok"); 3 -> tr("loading", "yükleniyor"); 4 -> tr("crashed", "çöktü"); else -> "?" } + ")"
            com.umutk.pulse.Shell.root == true -> tr("Root: hidden everywhere", "Root: her yerden gizlenir")
            com.umutk.pulse.Shell.shizukuOk() -> tr("Shizuku: suspended", "Shizuku: askıya alınır")
            else -> tr("Needs root or Shizuku", "Root veya Shizuku gerekir")
        }
        Text(way + "  ·  " + SmartHide.userNames.toSortedMap().values.joinToString(", "), color = T.sub, fontSize = 12.sp)
        if (!hma && com.umutk.pulse.Shell.root == true) PButton(tr("Get HMA-OSS", "HMA-OSS indir"), Modifier.fillMaxWidth(), compact = true) {
            runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/frknkrc44/HMA-OSS/releases")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Also remove from the launcher", "Başlatıcıdan da kaldır"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PSwitch(SmartHide.full || !hma, { SmartHide.setFull(ctx, it) }, enabled = hma)
        }
        if (hma) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Hide from Duck Detector too", "Duck Detector'dan da gizle"), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
            com.umutk.pulse.PSwitch(SmartHide.testSelf, { v -> SmartHide.setTestSelf(ctx, v); work { if (SmartHide.refreshHma(ctx)) "" else tr("HMA config could not be written.", "HMA ayarı yazılamadı.") } })
        }
        if (msg.isNotEmpty()) Text(msg, color = T.sub, fontSize = 12.sp)

        // what detectors look for, and what the last Duck Detector scan named
        val sugg = SmartHide.suggestions()
        if (sugg.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PIcon("shieldOk", T.accent, 18.dp)
                Spacer(Modifier.width(8.dp))
                Text(tr("Suggested", "Önerilen") + " · ${sugg.size}" + if (SmartHide.duckFound.isNotEmpty()) "  ·  Duck ${SmartHide.duckFound.count { !SmartHide.isHidden(it) }}" else "", color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (hma) PButton(tr("Hide all", "Hepsini gizle"), compact = true) { work { SmartHide.hideMany(ctx, sugg, allowFull = false) } }
            }
            sugg.forEach { a ->
                Row(Modifier.fillMaxWidth().clickable(enabled = !SmartHide.busy) { work { SmartHide.hide(ctx, a) } }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.umutk.pulse.AppIcon(a.pkg, 28.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(a.label, color = T.text, fontSize = 14.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    if (a.pkg in SmartHide.duckFound) Text("Duck", color = levelColor(DuckLevel.WARNING, T.sub), fontSize = 11.sp, modifier = Modifier.padding(end = 6.dp))
                    PIcon("eyeOff", T.sub, 18.dp)
                }
            }
        }

        if (SmartHide.note.isNotEmpty()) Text(SmartHide.note, color = levelColor(DuckLevel.DANGER, T.sub), fontSize = 12.sp)

        // the hidden apps: tap the row to open the app, a switch for a per-app device id, and Show to bring it back
        if (SmartHide.hidden.isNotEmpty()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Hidden", "Gizli") + " · ${SmartHide.hidden.size}", color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            PButton(tr("Restore all", "Hepsini geri getir"), compact = true) { askRecover = true }
        }
        SmartHide.hidden.toList().forEach { h ->
            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(Modifier.clickable(enabled = !SmartHide.busy) { work { if (SmartHide.openApp(ctx, h.pkg, h.users.firstOrNull() ?: 0)) "" else tr("Could not open it.", "Açılamadı.") } }) { com.umutk.pulse.AppIcon(h.pkg, 32.dp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f).clickable(enabled = !SmartHide.busy) { work { if (SmartHide.openApp(ctx, h.pkg, h.users.firstOrNull() ?: 0)) "" else tr("Could not open it.", "Açılamadı.") } }) {
                        Text(h.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                        Text(listOfNotNull(if (h.hma) "HMA" else null, if (h.full) tr("launcher", "başlatıcı") else null, if (h.spoofId) "ID" else null).joinToString(" + ").ifEmpty { h.pkg } + "  ·  " + h.users.joinToString(", ") { SmartHide.userNames[it] ?: it.toString() }, color = T.sub, fontSize = 11.sp, maxLines = 1)
                    }
                    PButton(tr("Show", "Göster"), compact = true) { work { SmartHide.show(ctx, h) } }
                }
                if (hma) Row(Modifier.fillMaxWidth().padding(start = 42.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Different device ID for this app", "Bu uygulamaya farklı cihaz kimliği"), color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    com.umutk.pulse.PSwitch(h.spoofId, { v -> work { SmartHide.setSpoofId(ctx, h.pkg, v) } })
                }
            }
        }
        if (hma && SmartHide.hidden.any { it.hma }) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Cover new apps", "Yeni uygulamaları kapsa"), Modifier.weight(1f), compact = true) { work { if (SmartHide.refreshHma(ctx)) tr("Applied to every app.", "Tüm uygulamalara uygulandı.") else tr("HMA config could not be written.", "HMA ayarı yazılamadı.") } }
            PButton(tr("Apply now", "Şimdi uygula"), Modifier.weight(1f), compact = true) { work { SmartHide.poke(ctx); tr("Nudged HMA to reload.", "HMA'ya yeniden yükletildi.") } }
        }

        com.umutk.pulse.PField(query, { query = it }, tr("Search apps", "Uygulama ara"), Modifier.fillMaxWidth())
        val q = query.trim().lowercase()
        val list = SmartHide.apps.filter { !SmartHide.isHidden(it.pkg) && (q.isEmpty() || it.label.lowercase().contains(q) || it.pkg.contains(q)) }
        list.take(if (q.isEmpty()) 40 else 120).forEach { a ->
            Row(Modifier.fillMaxWidth().clickable(enabled = !SmartHide.busy) { work { SmartHide.hide(ctx, a) } }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                com.umutk.pulse.AppIcon(a.pkg, 32.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.label, color = T.text, fontSize = 14.sp, maxLines = 1)
                    val others = a.users.filter { it != 0 }
                    Text(a.pkg + if (others.isNotEmpty()) "  ·  " + others.joinToString(", ") { SmartHide.userNames[it] ?: it.toString() } else "", color = T.sub, fontSize = 11.sp, maxLines = 1)
                }
                PIcon("eyeOff", T.sub, 20.dp)
            }
        }
        if (list.size > 40 && q.isEmpty()) Text("+${list.size - 40}", color = T.sub, fontSize = 12.sp)
        Text("frknkrc44/HMA-OSS · AGPL-3.0", color = T.sub, fontSize = 11.sp)
    }
    if (askReboot) com.umutk.pulse.PDialog(
        tr("Soft reboot", "Hızlı yeniden başlat"),
        tr("Android restarts its framework so HMA-OSS reloads the list. Open apps close.", "Android çerçevesi yeniden başlar, HMA-OSS listeyi yeniden yükler. Açık uygulamalar kapanır."),
        tr("Restart", "Yeniden başlat"),
        onConfirm = { askReboot = false; Thread { SmartHide.softReboot() }.start() },
        onDismiss = { askReboot = false },
    )
    if (askRecover) com.umutk.pulse.PDialog(
        tr("Restore all apps", "Tüm uygulamaları geri getir"),
        tr("Every app Pulse hid is brought back: the HMA-OSS config goes back to your own, pm hide/suspend is undone in every user, and the framework restarts so it takes effect right away. Open apps close.", "Pulse'un gizlediği her uygulama geri gelir: HMA-OSS ayarı kendi ayarına döner, pm gizle/askı her kullanıcıda kaldırılır ve hemen etkili olması için çerçeve yeniden başlar. Açık uygulamalar kapanır."),
        tr("Restore and restart", "Geri getir ve başlat"),
        onConfirm = { askRecover = false; work { SmartHide.recoverAll(ctx, reboot = true) } },
        onDismiss = { askRecover = false },
    )
}
