package com.umutk.pulse.features

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PIcon
import com.umutk.pulse.PSwitch
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * What Pulse itself costs: its running services (how long each has been up), and records kept at every service sweep (four times a day and when the
 * battery page opens): the battery level, the CPU time of each Pulse process since the record before, and which services were running.
 */
object PulseUsage {
    class Svc(val cls: String, val name: String, val since: Long, val process: String, val foreground: Boolean)
    class Rec(val at: Long, val battery: Int, val cpu: Map<String, Long>, val services: List<String>)

    private fun sp(c: Context) = c.getSharedPreferences("pulse_usage", Context.MODE_PRIVATE)

    /** Plain names for Pulse's services and processes. */
    fun svcName(cls: String): String {
        val n = cls.substringAfterLast('.')
        return when {
            n.contains("MusicPlayback") -> tr("Music player", "Müzik çalar")
            n.contains("Lyrics") -> tr("Live lyrics", "Canlı sözler")
            n.contains("Video") -> tr("Video player", "Video oynatıcı")
            n.contains("Ambient") -> tr("Ambient sounds", "Ortam sesleri")
            n.contains("Download") -> tr("Downloads", "İndirmeler")
            n.contains("Cover") -> tr("Screen covers", "Ekran kapakları")
            n.contains("CircleToSearch") -> "Circle to Search"
            n.contains("Keyboard") -> tr("Keyboard", "Klavye")
            n.contains("LocalSend") -> "LocalSend"
            n.contains("Notification") -> tr("Notification reader", "Bildirim okuyucu")
            n.contains("Timer") || n.contains("Stopwatch") || n.contains("Alarm") -> tr("Clock", "Saat")
            n.contains("Record") -> tr("Screen recorder", "Ekran kaydedici")
            n.contains("Watchdog") || n.contains("Keep") -> tr("Watchdog", "Bekçi")
            else -> n.removeSuffix("Service").replace(Regex("([a-z])([A-Z])"), "$1 $2")
        }
    }
    fun procName(p: String) = when (p) { "main" -> tr("Main app", "Ana uygulama"); else -> p.replaceFirstChar { it.uppercase() } }

    fun dur(ms: Long): String {
        val s = ms / 1000
        return when { s < 60 -> "${s}s"; s < 3600 -> "${s / 60}m ${s % 60}s"; else -> "${s / 3600}h ${(s % 3600) / 60}m" }
    }

    @Suppress("DEPRECATION")
    fun services(c: Context): List<Svc> {
        val am = c.getSystemService(ActivityManager::class.java) ?: return emptyList()
        val now = android.os.SystemClock.elapsedRealtime()
        return runCatching { am.getRunningServices(200) }.getOrDefault(emptyList())
            .filter { it.service.packageName == c.packageName && it.started }
            .map { Svc(it.service.className, svcName(it.service.className), now - it.activeSince, it.process.removePrefix(c.packageName).removePrefix(":").ifEmpty { "main" }, it.foreground) }
            .sortedByDescending { it.since }
    }

    private fun battery(c: Context) = runCatching { c.getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) }.getOrDefault(-1)

    /** Keeps a record now (the last 60 are kept). */
    fun record(c: Context) {
        val procs = pulseProcesses(c)
        val o = JSONObject().put("at", System.currentTimeMillis()).put("bat", battery(c))
            .put("cpu", JSONObject().apply { procs.forEach { put(it.name, it.cpuMs) } })
            .put("svc", JSONArray(services(c).map { it.name }))
        val a = runCatching { JSONArray(sp(c).getString("recs", "[]")) }.getOrDefault(JSONArray())
        a.put(o)
        val keep = JSONArray(); for (i in maxOf(0, a.length() - 60) until a.length()) keep.put(a.get(i))
        sp(c).edit().putString("recs", keep.toString()).apply()
    }

    fun records(c: Context): List<Rec> = runCatching {
        val a = JSONArray(sp(c).getString("recs", "[]"))
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i); val cpu = o.optJSONObject("cpu")
            Rec(o.optLong("at"), o.optInt("bat", -1), cpu?.keys()?.asSequence()?.associateWith { cpu.optLong(it) }.orEmpty(),
                o.optJSONArray("svc")?.let { s -> (0 until s.length()).map { s.optString(it) } }.orEmpty())
        }
    }.getOrDefault(emptyList())

    fun clear(c: Context) = sp(c).edit().remove("recs").apply()

    /** A share as a thin bar in the accent. */
    @Composable
    fun Bar(f: Float) {
        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(T.line)) {
            Box(Modifier.fillMaxWidth(f.coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Look.accent))
        }
    }
}

/** The services of Pulse running now: how long each has been up, in which process, a stop button; and the switches of the features that run in the background. */
@Composable
internal fun PulseServicesCard(tick: Int, refresh: () -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<PulseUsage.Svc>>(emptyList()) }
    LaunchedEffect(tick) { list = withContext(Dispatchers.IO) { PulseUsage.services(ctx) } }
    PCard {
        Text(tr("Running Pulse services", "Çalışan Pulse servisleri"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        val longest = list.maxOfOrNull { it.since }?.coerceAtLeast(1L) ?: 1L
        list.forEach { s ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PIcon(if (s.foreground) "bell" else "settings", T.sub, 18.dp)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(s.name, color = T.text, fontSize = 14.sp)
                        Text(tr("up ", "açık ") + PulseUsage.dur(s.since) + "  ·  " + PulseUsage.procName(s.process), color = T.sub, fontSize = 12.sp)
                    }
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        runCatching { ctx.stopService(Intent().setClassName(ctx, s.cls)) }; refresh()
                    }.padding(8.dp)) { PIcon("stop", T.sub, 18.dp) }
                }
                PulseUsage.Bar(s.since.toFloat() / longest)
            }
        }
        if (list.isEmpty()) Text(tr("None running", "Çalışan yok"), color = T.sub, fontSize = 13.sp)
        // the features that keep something running in the background, switched here directly
        Text(tr("Background features", "Arka plan özellikleri"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        @Composable fun sw(icon: String, title: String, get: () -> Boolean, set: (Boolean) -> Unit) {
            var on by remember { mutableStateOf(get()) }
            Row(Modifier.fillMaxWidth().clickable { on = !on; set(on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PIcon(icon, T.text, 20.dp)
                Text(title, color = T.text, fontSize = 14.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
                PSwitch(on, { on = it; set(it) })
            }
        }
        val ll = com.umutk.pulse.extras.lyrics.LiveLyrics
        sw("music", tr("Lyrics notification", "Söz bildirimi"), { ll.separate(ctx) }) { ll.set(ctx, "separate", it) }
        sw("lock", tr("Lyrics on the lock screen", "Kilit ekranında sözler"), { ll.lockScreen(ctx) }) { ll.set(ctx, "lock_screen", it) }
        sw("video", tr("Video canvas in the player", "Oynatıcıda video tuvali"), { com.umutk.pulse.extras.music.MusicSettings.videoCanvas(ctx) }) { com.umutk.pulse.extras.music.MusicSettings.setVideoCanvas(ctx, it) }
    }
}

/** The kept records: when, the battery level, Pulse's CPU time since the record before (by process) and the services that were up. */
@Composable
internal fun PulseRecordsCard(tick: Int) {
    val ctx = LocalContext.current
    var recs by remember { mutableStateOf<List<PulseUsage.Rec>>(emptyList()) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(tick) { recs = withContext(Dispatchers.IO) { PulseUsage.record(ctx); PulseUsage.records(ctx) } }
    PCard {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Records", "Kayıtlar"), color = T.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${recs.size}", color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp))
            PIcon(if (open) "up" else "down", T.sub, 18.dp)
        }
        val fmt = remember { java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.getDefault()) }
        val pairs = recs.zipWithNext().reversed().let { if (open) it else it.take(4) }
        pairs.forEach { (a, b) ->
            // CPU used between two records (a process that restarted counts from zero)
            val used = b.cpu.mapValues { (k, v) -> (v - (a.cpu[k] ?: 0L)).let { if (it < 0) v else it } }.filterValues { it > 0 }
            val sum = used.values.sum()
            val hours = (b.at - a.at) / 3_600_000f
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Row {
                    Text(fmt.format(java.util.Date(b.at)), color = T.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    if (a.battery >= 0 && b.battery >= 0) Text("${a.battery}% → ${b.battery}%", color = T.sub, fontSize = 12.sp)
                }
                Text(tr("CPU ", "CPU ") + PulseUsage.dur(sum) + tr(" in ", " / ") + "%.1f h".format(hours) +
                    (used.maxByOrNull { it.value }?.let { "  ·  " + PulseUsage.procName(it.key) } ?: ""), color = T.sub, fontSize = 12.sp)
                if (b.services.isNotEmpty()) Text(b.services.distinct().joinToString(", "), color = T.sub, fontSize = 11.sp, maxLines = 2)
            }
        }
        if (recs.size < 2) Text(tr("The first records come with the next service sweep.", "İlk kayıtlar bir sonraki servis taramasıyla gelir."), color = T.sub, fontSize = 12.sp)
    }
}
