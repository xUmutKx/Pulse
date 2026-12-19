package com.umutk.pulse.features

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.Graph
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PChip
import com.umutk.pulse.PSwitch
import com.umutk.pulse.Sampler
import com.umutk.pulse.Snap
import com.umutk.pulse.T
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * The long battery and performance record: battery %, current (mA), battery temperature, CPU % and RAM %, one line every 5 minutes, kept 30 days.
 * Off by default. While Pulse samples (app open, monitor running) the line comes from those readings; otherwise a 15-minute job takes one.
 * One small text file, "time bat ma btemp cpu ram" per line.
 */
object PerfLog {
    private fun sp(c: Context) = c.getSharedPreferences("perflog", Context.MODE_PRIVATE)
    private fun file(c: Context) = File(c.filesDir, "perf_log.txt")
    private const val KEEP_MS = 30L * 24 * 3600_000L
    private const val STEP_MS = 5L * 60_000L
    @Volatile private var onCache: Boolean? = null
    private var lastWrite = 0L

    class Row(val t: Long, val bat: Float, val ma: Float, val btemp: Float, val cpu: Float, val ram: Float)

    fun on(c: Context): Boolean = onCache ?: sp(c).getBoolean("on", false).also { onCache = it }

    fun setOn(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("on", v).apply(); onCache = v
        val wm = WorkManager.getInstance(c)
        if (v) wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<PerfLogWorker>(15, TimeUnit.MINUTES).build())
        else wm.cancelUniqueWork(WORK)
    }

    fun clear(c: Context) { runCatching { file(c).delete() } }

    /** Called after every Sampler reading; writes at most one line every 5 minutes and only while the record is on. */
    @Synchronized fun add(c: Context, s: Snap) {
        if (!on(c)) return
        val now = System.currentTimeMillis()
        if (now - lastWrite < STEP_MS - 5_000L) return
        lastWrite = now
        val ram = if (s.ramTotalMb > 0) 100f * s.ramUsedMb / s.ramTotalMb else 0f
        runCatching { file(c).appendText("$now ${s.batPct} ${kotlin.math.abs(s.batMa)} ${s.batTemp} ${s.cpu} ${"%.1f".format(java.util.Locale.US, ram)}\n") }
        // lines older than 30 days go about once a day
        if (now - sp(c).getLong("pruned", 0L) > 24 * 3600_000L) runCatching {
            sp(c).edit().putLong("pruned", now).apply()
            val keep = file(c).readLines().filter { l -> (l.substringBefore(' ').toLongOrNull() ?: 0L) > now - KEEP_MS }
            file(c).writeText(keep.joinToString("") { "$it\n" })
        }
    }

    fun load(c: Context, sinceMs: Long): List<Row> = runCatching {
        val from = System.currentTimeMillis() - sinceMs
        file(c).readLines().mapNotNull { l ->
            val p = l.split(' ')
            if (p.size < 6) return@mapNotNull null
            val t = p[0].toLongOrNull() ?: return@mapNotNull null
            if (t < from) null else Row(t, p[1].toFloat(), p[2].toFloat(), p[3].toFloat(), p[4].toFloat(), p[5].toFloat())
        }
    }.getOrDefault(emptyList())

    const val WORK = "perf_log"
}

/** Takes one reading when Pulse itself is not sampling (two samples a second apart, so the CPU figure is real). */
class PerfLogWorker(private val app: Context, params: WorkerParameters) : CoroutineWorker(app, params) {
    override suspend fun doWork(): Result {
        if (!PerfLog.on(app)) return Result.success()
        runCatching {
            if (System.currentTimeMillis() - Sampler.lastSample > 60_000L) { Sampler.sample(app); delay(1000) }
            Sampler.sample(app)
        }
        return Result.success()
    }
}

/** The card: the switch (off by default), the range (1 day, 7 days, 30 days) and the four graphs with the lowest and highest of the range. */
@Composable
fun PerfLogCard() {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(PerfLog.on(ctx)) }
    var days by remember { mutableIntStateOf(1) }
    var rev by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf<List<PerfLog.Row>>(emptyList()) }
    LaunchedEffect(days, rev, on) { rows = withContext(Dispatchers.IO) { PerfLog.load(ctx, days * 24L * 3600_000L) } }
    LaunchedEffect(on) { while (on) { delay(60_000); rev++ } }
    PCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            com.umutk.pulse.PIcon("history", Look.accent, 20.dp)
            Text(tr("Battery and performance record (30 days)", "Pil ve performans kaydı (30 gün)"), color = T.text, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
            PSwitch(on, { v -> on = v; PerfLog.setOn(ctx, v) })
        }
        if (!on && rows.isEmpty()) return@PCard
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to tr("1 day", "1 gün"), 7 to tr("7 days", "7 gün"), 30 to tr("30 days", "30 gün")).forEach { (d, n) -> PChip(days == d, n) { days = d } }
        }
        if (rows.size < 2) {
            Text(tr("No readings in this range yet (one every 5 minutes).", "Bu aralıkta henüz ölçüm yok (5 dakikada bir)."), color = T.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            return@PCard
        }
        // at most 240 points: each point is the average of its slice of the range; slices with no reading are skipped
        val from = System.currentTimeMillis() - days * 24L * 3600_000L
        val slice = days * 24L * 3600_000L / 240L
        val bins = rows.groupBy { ((it.t - from) / slice).toInt() }.toSortedMap().values
        fun avg(sel: (PerfLog.Row) -> Float) = bins.map { b -> b.map(sel).average().toFloat() }
        val n = maxOf(2, bins.size)
        val accent = Look.accent
        @Composable fun one(title: String, unit: String, v: List<Float>, col: Color, max: Float) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text(title, color = T.sub, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("%.0f – %.0f".format(v.minOrNull() ?: 0f, v.maxOrNull() ?: 0f) + unit, color = T.text, fontSize = 12.sp)
            }
            Graph(listOf(v), listOf(col), max, height = 56.dp, n = n)
        }
        val ma = avg { it.ma }
        one(tr("Battery", "Pil"), " %", avg { it.bat }, accent, 100f)
        one(tr("Current", "Akım"), " mA", ma, Color(0xFFFF8A3D), maxOf(500f, (ma.maxOrNull() ?: 0f) * 1.2f))
        one(tr("Battery temperature", "Pil sıcaklığı"), " °C", avg { it.btemp }, Color(0xFFE5484D), 60f)
        one("CPU", " %", avg { it.cpu }, Color(0xFF3DA5FF), 100f)
        one("RAM", " %", avg { it.ram }, Color(0xFF8E6CFF), 100f)
    }
}
