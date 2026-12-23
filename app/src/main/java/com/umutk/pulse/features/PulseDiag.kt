package com.umutk.pulse.features

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * The battery and performance analyzer: what wakes the phone for Pulse (its background jobs, counted here), how smooth each screen draws
 * (the frame times Android reports for every Pulse window, the keyboard included), the crash log, and with root or Shizuku Android's own
 * battery record of Pulse (wake locks, jobs, alarms, CPU, estimated power). Everything stays on this phone.
 *
 * Off by default; it switches itself on after a crash or a freeze of Pulse (or when the person turns it on in the setup or Settings > Monitor).
 */
object PulseDiag {
    private fun sp(c: Context) = c.getSharedPreferences("pulse_diag", Context.MODE_PRIVATE)
    private fun ver(c: Context): String = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "" }.getOrDefault("")

    @Volatile private var cached: Boolean? = null
    fun on(c: Context): Boolean = cached ?: sp(c).getBoolean("on", false).also { cached = it }
    /** Off by default: a crash or a freeze switches the record on by itself, so what comes after it is written down. */
    fun onError(c: Context) { if (!on(c)) runCatching { cached = true; sp(c).edit().putBoolean("on", true).putBoolean("auto", true).commit() } }
    fun setOn(c: Context, v: Boolean) { cached = v; sp(c).edit().putBoolean("on", v).apply(); if (!v) FrameWatch.clear(c) }
    /** The default the setup's question starts from. */
    fun defaultOn(c: Context): Boolean = on(c)

    // ---- wake-ups: each background job that runs is counted (no root needed) ----

    /** One background run of [what] (a worker, a refresh): counted with the time of the last one. */
    fun wake(c: Context, what: String) {
        if (!on(c)) return
        runCatching {
            val p = sp(c); val k = "w_$what"
            p.edit().putInt(k, p.getInt(k, 0) + 1).putLong("t_$what", System.currentTimeMillis()).apply()
            if (!p.contains("since")) p.edit().putLong("since", System.currentTimeMillis()).apply()
        }
    }
    class Wake(val what: String, val count: Int, val last: Long)
    fun wakes(c: Context): List<Wake> = sp(c).all.filterKeys { it.startsWith("w_") }.map { (k, v) ->
        val w = k.removePrefix("w_"); Wake(w, (v as? Int) ?: 0, sp(c).getLong("t_$w", 0L))
    }.sortedByDescending { it.count }
    fun since(c: Context) = sp(c).getLong("since", 0L)
    fun reset(c: Context) {
        val keep = on(c)
        sp(c).edit().clear().putBoolean("on", keep).putLong("since", System.currentTimeMillis()).apply()
        FrameWatch.clear(c)
    }

    // ---- Android's battery record (root or Shizuku) ----

    class Row2(val name: String, val time: String, val count: Int)
    class Report(val power: String?, val cpu: String?, val wakelocks: List<Row2>, val jobs: List<Row2>, val alarms: List<Row2>, val raw: String)

    private fun shortName(n: String, pkg: String) = n.replace("$pkg/", "").replace(pkg, "").replace("androidx.work.impl.background.systemjob.", "").replace("*job*/", "").replace("*walarm*:", "").trim(':', '/', ' ')

    fun androidReport(c: Context): Report? {
        if (Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
        if (Privilege.mode == Privilege.Mode.None) return null
        val pkg = c.packageName
        val raw = runCatching { Privilege.run("dumpsys batterystats --charged $pkg").text }.getOrNull() ?: return null
        val lines = raw.lines().map { it.trim() }
        // Wake lock <name>: 1m 2s 3ms partial (12 times) ...
        val wl = Regex("^Wake lock (.+?): (.+?) (?:partial|full|window)\\s*\\((\\d+) times\\)")
        val job = Regex("^Job (.+?): (.+?) realtime \\((\\d+) times\\)")
        val alarm = Regex("^Wakeup alarm (.+?): (\\d+) times")
        val wakelocks = lines.mapNotNull { l -> wl.find(l)?.let { Row2(shortName(it.groupValues[1], pkg), it.groupValues[2], it.groupValues[3].toInt()) } }.sortedByDescending { it.count }
        val jobs = lines.mapNotNull { l -> job.find(l)?.let { Row2(shortName(it.groupValues[1], pkg), it.groupValues[2], it.groupValues[3].toInt()) } }.sortedByDescending { it.count }
        val alarms = lines.mapNotNull { l -> alarm.find(l)?.let { Row2(shortName(it.groupValues[1], pkg), "", it.groupValues[2].toInt()) } }.sortedByDescending { it.count }
        val cpu = lines.firstOrNull { it.startsWith("Total cpu time:") || it.startsWith("Cpu:") }
        // this app's line of the "Estimated power use" table (its uid, e.g. u0a123)
        val uid = runCatching { c.packageManager.getApplicationInfo(pkg, 0).uid }.getOrDefault(-1)
        val uName = if (uid >= 10000) "u0a${uid - 10000}" else null
        val power = uName?.let { u -> lines.firstOrNull { it.startsWith("UID $u:") || it.startsWith("Uid $u:") } }
        return Report(power, cpu, wakelocks, jobs, alarms, raw)
    }

    /** The whole analysis as text (copied to share or to read later). */
    fun text(c: Context, r: Report?): String = buildString {
        appendLine("Pulse ${ver(c)} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE}")
        appendLine("\n# Wake-ups since ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(since(c)))}")
        wakes(c).forEach { appendLine("${it.what}: ${it.count}") }
        appendLine("\n# Frames")
        FrameWatch.all(c).forEach { (k, s) -> appendLine("$k: ${s.frames} frames, ${s.slowPct()}% slow, ${s.frozen} frozen, worst ${s.worst} ms") }
        if (r != null) {
            appendLine("\n# Android battery record"); r.power?.let { appendLine(it) }; r.cpu?.let { appendLine(it) }
            appendLine("\n## Wake locks"); r.wakelocks.take(15).forEach { appendLine("${it.name}: ${it.time} (${it.count}×)") }
            appendLine("\n## Jobs"); r.jobs.take(15).forEach { appendLine("${it.name}: ${it.time} (${it.count}×)") }
            appendLine("\n## Wake-up alarms"); r.alarms.take(15).forEach { appendLine("${it.name}: ${it.count}×") }
        }
    }
}

/**
 * The frame times of Pulse's windows (Android's FrameMetrics, API 24+): how many frames each screen drew, how many were slow (over 17 ms, a missed
 * frame at 60 Hz) or frozen (over 700 ms), and the worst one. Only while the analyzer is on.
 */
object FrameWatch {
    class Stat(var frames: Long = 0, var slow: Long = 0, var frozen: Long = 0, var worst: Long = 0) {
        fun slowPct(): Long = if (frames == 0L) 0 else slow * 100 / frames
    }
    private val live = ConcurrentHashMap<String, Stat>()
    private val thread by lazy { android.os.HandlerThread("pulse-frames", android.os.Process.THREAD_PRIORITY_BACKGROUND).apply { start() } }

    /** Starts counting the frames of [w] as [tag]; the returned function stops it (and saves what was counted). */
    fun attach(c: Context, w: android.view.Window?, tag: String): () -> Unit {
        if (w == null || android.os.Build.VERSION.SDK_INT < 24 || !PulseDiag.on(c)) return {}
        val app = c.applicationContext
        val l = android.view.Window.OnFrameMetricsAvailableListener { _, m, _ ->
            val ms = m.getMetric(android.view.FrameMetrics.TOTAL_DURATION) / 1_000_000
            val s = live.getOrPut(tag) { Stat() }
            synchronized(s) { s.frames++; if (ms > 17) s.slow++; if (ms > 700) s.frozen++; if (ms > s.worst) s.worst = ms }
        }
        return runCatching {
            w.addOnFrameMetricsAvailableListener(l, android.os.Handler(thread.looper))
            val stop: () -> Unit = { runCatching { w.removeOnFrameMetricsAvailableListener(l) }; save(app) }
            stop
        }.getOrDefault {}
    }

    private fun sp(c: Context) = c.getSharedPreferences("pulse_frames", Context.MODE_PRIVATE)

    /** Adds what was counted since the last save to the kept numbers. */
    @Synchronized fun save(c: Context) {
        val e = sp(c).edit()
        for ((k, s) in live) {
            val old = runCatching { JSONObject(sp(c).getString(k, "{}") ?: "{}") }.getOrDefault(JSONObject())
            synchronized(s) {
                e.putString(k, JSONObject().put("f", old.optLong("f") + s.frames).put("s", old.optLong("s") + s.slow).put("z", old.optLong("z") + s.frozen)
                    .put("w", maxOf(old.optLong("w"), s.worst)).toString())
                s.frames = 0; s.slow = 0; s.frozen = 0; s.worst = 0
            }
        }
        e.apply()
    }

    fun all(c: Context): List<Pair<String, Stat>> {
        save(c)
        return sp(c).all.mapNotNull { (k, v) -> runCatching { val o = JSONObject(v as String); k to Stat(o.optLong("f"), o.optLong("s"), o.optLong("z"), o.optLong("w")) }.getOrNull() }
            .sortedByDescending { it.second.slow }
    }

    fun clear(c: Context) { live.clear(); sp(c).edit().clear().apply() }
}

/** Settings > Monitor: the analyzer's switch and what it found. */
@Composable
fun PulseDiagCard() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(PulseDiag.on(ctx)) }
    var tick by remember { mutableIntStateOf(0) }
    var report by remember { mutableStateOf<PulseDiag.Report?>(null) }
    var loading by remember { mutableStateOf(false) }
    var wakes by remember { mutableStateOf(emptyList<PulseDiag.Wake>()) }
    var frames by remember { mutableStateOf(emptyList<Pair<String, FrameWatch.Stat>>()) }
    LaunchedEffect(tick, on) {
        wakes = withContext(Dispatchers.IO) { PulseDiag.wakes(ctx) }
        frames = withContext(Dispatchers.IO) { FrameWatch.all(ctx) }
    }
    PCard {
        Row(Modifier.fillMaxWidth().clickable { on = !on; PulseDiag.setOn(ctx, on) }, verticalAlignment = Alignment.CenterVertically) {
            PIcon("battery", T.text, 22.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(tr("Battery and performance analyzer", "Pil ve performans analizcisi"), color = T.text, fontSize = 15.sp)
                Text(tr("Wake-ups, slow frames and crashes, kept on this phone", "Uyanmalar, yavaş kareler ve çökmeler, bu telefonda tutulur"), color = T.sub, fontSize = 12.sp)
            }
            PSwitch(on, { on = it; PulseDiag.setOn(ctx, it) })
        }
        PButton(tr("Lag report", "Kasma raporu"), Modifier.padding(top = 8.dp)) { LagReport.start(ctx) }
        if (!on) return@PCard

        @Composable fun Section(title: String, open0: Boolean = false, body: @Composable () -> Unit) {
            var open by remember { mutableStateOf(open0) }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp).clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = T.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                PIcon("chevron", T.sub, 20.dp, Modifier.rotate(if (open) 180f else 0f))
            }
            if (open) Column(Modifier.padding(top = 4.dp)) { body() }
        }
        @Composable fun Line(a: String, b: String, bar: Float? = null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a, color = T.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(b, color = T.sub, fontSize = 12.sp)
                }
                if (bar != null) PulseUsage.Bar(bar.coerceIn(0f, 1f))
            }
        }

        Section(tr("What wakes the phone", "Telefonu uyandıranlar"), true) {
            val since = PulseDiag.since(ctx)
            if (since > 0) Text(tr("Since ", "Başlangıç: ") + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(since)), color = T.sub, fontSize = 11.sp)
            val top = (wakes.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
            wakes.forEach { w -> Line(w.what, "${w.count}×", w.count.toFloat() / top) }
            if (wakes.isEmpty()) Text("—", color = T.sub, fontSize = 12.sp)
        }
        Section(tr("Smoothness by screen", "Ekranlara göre akıcılık")) {
            frames.forEach { (k, s) -> Line(k, "${s.frames}  ·  ${s.slowPct()}% " + tr("slow", "yavaş") + (if (s.frozen > 0) "  ·  ${s.frozen} " + tr("frozen", "donma") else "") + "  ·  max ${s.worst} ms", s.slowPct() / 100f) }
            if (frames.isEmpty()) Text("—", color = T.sub, fontSize = 12.sp)
        }
        Section(tr("Android's battery record", "Android pil kaydı")) {
            val r = report
            if (r == null) {
                Text(if (loading) tr("Reading…", "Okunuyor…") else tr("Needs root or Shizuku", "Root veya Shizuku gerekir"), color = T.sub, fontSize = 12.sp)
            } else {
                r.power?.let { Text(it, color = T.text, fontSize = 12.sp) }
                r.cpu?.let { Text(it, color = T.sub, fontSize = 12.sp) }
                Text(tr("Wake locks", "Uyanık tutma kilitleri"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                r.wakelocks.take(8).forEach { Line(it.name, "${it.time}  ·  ${it.count}×") }
                Text(tr("Background jobs", "Arka plan görevleri"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                r.jobs.take(8).forEach { Line(it.name, "${it.time}  ·  ${it.count}×") }
                Text(tr("Wake-up alarms", "Uyandıran alarmlar"), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                r.alarms.take(8).forEach { Line(it.name, "${it.count}×") }
            }
            LaunchedEffect(tick) { loading = true; report = withContext(Dispatchers.IO) { runCatching { PulseDiag.androidReport(ctx) }.getOrNull() }; loading = false }
        }
        Section(tr("Crashes", "Çökmeler")) {
            var log by remember { mutableStateOf("") }
            LaunchedEffect(tick) { log = withContext(Dispatchers.IO) { runCatching { com.umutk.pulse.CrashSaver.readNow(ctx.applicationContext) }.getOrDefault("") } }
            val count = Regex("(?m)^=====").findAll(log).count()
            Text(if (log.isBlank()) tr("No crash recorded", "Kayıtlı çökme yok") else tr("$count records, newest last", "$count kayıt, en yenisi sonda"), color = T.sub, fontSize = 12.sp)
            if (log.isNotBlank()) Text(log.takeLast(1500), color = T.sub, fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, modifier = Modifier.padding(top = 4.dp))
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PButton(tr("Refresh", "Yenile")) { tick++ }
            PButton(tr("Copy report", "Raporu kopyala")) {
                val t = PulseDiag.text(ctx, report)
                ctx.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("Pulse", t))
                android.widget.Toast.makeText(ctx, tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
            }
            PButton(tr("Reset", "Sıfırla")) { PulseDiag.reset(ctx); tick++ }
        }
    }
}
