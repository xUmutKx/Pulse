package com.umutk.pulse.features

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One of Pulse's processes: its name, memory (PSS) and CPU time since it started. */
internal class PulseProcRow(val name: String, val pid: Int, val pssKb: Int, val cpuMs: Long)

private fun cpuMs(pid: Int): Long = runCatching {
    // utime + stime (fields 14 and 15 of /proc/<pid>/stat, in clock ticks of 10 ms)
    val f = java.io.File("/proc/$pid/stat").readText().substringAfterLast(')').trim().split(' ')
    (f[11].toLong() + f[12].toLong()) * 10L
}.getOrDefault(0L)

internal fun pulseProcesses(c: Context): List<PulseProcRow> {
    val am = c.getSystemService(ActivityManager::class.java) ?: return emptyList()
    val procs = am.runningAppProcesses.orEmpty().filter { it.processName.startsWith(c.packageName) }
    val mem = runCatching { am.getProcessMemoryInfo(procs.map { it.pid }.toIntArray()) }.getOrNull()
    return procs.mapIndexed { i, p -> PulseProcRow(p.processName.removePrefix(c.packageName).ifEmpty { "main" }.removePrefix(":"), p.pid, mem?.getOrNull(i)?.totalPss ?: 0, cpuMs(p.pid)) }
        .sortedByDescending { it.cpuMs }
}

/** The battery lines Android keeps for Pulse since the last full charge (needs root or Shizuku), trimmed to what matters. */
private fun batteryStats(c: Context): String? {
    if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
    if (Privilege.mode == Privilege.Mode.None) return null
    val out = runCatching { Privilege.run("dumpsys batterystats --charged ${c.packageName} | grep -iE 'Estimated power|Uid u0a|Wake lock|Foreground service|Cpu:|Mobile network|Wifi network|Job ' | head -40").text }.getOrNull()
    return out?.lines()?.map { it.trim() }?.filter { it.isNotBlank() }?.joinToString("\n")?.ifBlank { null }
}

/** Settings > Monitor: which background services Pulse keeps, the switch that stops unused ones, and what each Pulse process costs. */
@Composable
fun BatteryUsageCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(ServiceJanitor.on(ctx)) }
    var tick by remember { mutableIntStateOf(0) }
    var procs by remember { mutableStateOf<List<PulseProcRow>>(emptyList()) }
    var stats by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tick) {
        procs = withContext(Dispatchers.IO) { pulseProcesses(ctx) }
        stats = withContext(Dispatchers.IO) { batteryStats(ctx) }
    }
    PCard {
        Row(Modifier.fillMaxWidth().clickable { on = !on; ServiceJanitor.setOn(ctx, on) }, verticalAlignment = Alignment.CenterVertically) {
            PIcon("battery", T.text, 22.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(tr("Stop unused services", "Kullanılmayan servisleri durdur"), color = T.text, fontSize = 15.sp)
                Text(tr("01:00, 06:00, 12:00, 18:00 and after 10 unused minutes", "01:00, 06:00, 12:00, 18:00 ve 10 dk kullanılmayınca"), color = T.sub, fontSize = 12.sp)
            }
            PSwitch(on, { on = it; ServiceJanitor.setOn(ctx, it) })
        }
        if (on) {
            var night by remember { mutableStateOf(ServiceJanitor.night(ctx)) }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).clickable { night = !night; ServiceJanitor.setNight(ctx, night) }, verticalAlignment = Alignment.CenterVertically) {
                PIcon("sleep", T.text, 22.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(tr("Sleep at night", "Gece uyu"), color = T.text, fontSize = 15.sp)
                    Text(tr("00:00-07:00, phone unused for an hour: all stop, back in the morning", "00:00-07:00, telefon bir saat kullanılmazsa: hepsi durur, sabah geri gelir"), color = T.sub, fontSize = 12.sp)
                }
                PSwitch(night, { night = it; ServiceJanitor.setNight(ctx, it) })
            }
        }
        Spacer(Modifier.height(8.dp))
        ServiceJanitor.SERVICES.forEach { s ->
            val live = s.self() != null
            val need = runCatching { s.needed(ctx) }.getOrDefault(true)
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.label, color = T.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(when { live && need -> tr("in use", "kullanılıyor"); live -> tr("idle", "boşta"); else -> tr("stopped", "durdu") },
                    color = if (live && !need) T.accent else T.sub, fontSize = 12.sp)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Stop unused now", "Kullanılmayanları şimdi durdur")) {
                scope.launch { withContext(Dispatchers.IO) { ServiceJanitor.run(ctx, sweep = true) }; tick++ }
            }
            PButton(tr("Refresh", "Yenile")) { tick++ }
        }
    }
    PulseServicesCard(tick) { tick++ }
    PCard {
        Text(tr("Pulse processes", "Pulse işlemleri"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        // each process with its share of Pulse's CPU time as a bar, its memory and its time
        val total = procs.sumOf { it.cpuMs }.coerceAtLeast(1L)
        procs.forEach { p ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(PulseUsage.procName(p.name), color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${p.pssKb / 1024} MB  ·  " + PulseUsage.dur(p.cpuMs) + "  ·  ${p.cpuMs * 100 / total}%", color = T.sub, fontSize = 12.sp)
                }
                PulseUsage.Bar(p.cpuMs.toFloat() / total)
            }
        }
        if (procs.isEmpty()) Text("—", color = T.sub, fontSize = 12.sp)
    }
    PulseRecordsCard(tick)
    PCard {
        // folded by default (the report is long); the chevron opens it, the copy button puts the whole report on the clipboard
        var open by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Battery since the last charge", "Son şarjdan beri pil"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (stats != null) androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 6.dp).clickable {
                val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("battery", stats))
                android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
            }.padding(6.dp)) { PIcon("copy", T.sub, 20.dp) }
            PIcon("chevron", T.sub, 20.dp, Modifier.rotate(if (open) 180f else 0f))
        }
        if (open) Text(stats ?: tr("Needs root or Shizuku", "Root veya Shizuku gerekir"), color = T.sub, fontSize = 11.sp, fontFamily = if (stats != null) FontFamily.Monospace else null)
    }
}
