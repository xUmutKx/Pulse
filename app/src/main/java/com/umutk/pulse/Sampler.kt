package com.umutk.pulse

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.IntentFilter
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import rikka.shizuku.Shizuku
import java.io.File

data class Proc(val pid: Int, val name: String, val rssMb: Int, val cpu: Float = 0f, val user: String = "", val state: String = "", val vszMb: Int = 0, val nice: Int = 0, val ppid: Int = 0)

data class Snap(
    val cpu: Int = 0,
    val cores: List<Core> = emptyList(),
    val cpuTemp: Float = 0f,
    val ramUsedMb: Int = 0,
    val ramTotalMb: Int = 0,
    val down: Long = 0,
    val up: Long = 0,
    val batPct: Int = 0,
    val batMa: Int = 0,
    val batV: Float = 0f,
    val batTemp: Float = 0f,
    val charging: Boolean = false,
    val root: Boolean = false,
    val gpu: Int = -1,
    val ramCachedMb: Int = 0,
    val swapTotalMb: Int = 0,
    val swapUsedMb: Int = 0,
    val rxTotal: Long = 0,
    val txTotal: Long = 0,
    val procs: Int = 0,
    val threads: Int = 0,
)

data class Core(val usage: Int, val mhz: Int)

/** Runs a command through Shizuku (shell uid) when it is running and granted, otherwise as root when available, otherwise as the app user. */
object Shell {
    /** null = not checked yet, false = checked and refused/absent. Compose state so pages redraw; never cached as final: every check re-runs su. */
    var root by mutableStateOf<Boolean?>(null)
    /** 0 not running, 1 running without permission, 2 running and granted. The Installer page shows it. */
    var shizuku by mutableIntStateOf(0)
    /** Raw results of the last root check and the last Shizuku error, shown in Settings > Permissions. */
    var rootLog by mutableStateOf("")
    var shizukuErr by mutableStateOf("")
    /** Result of the last Shizuku button press, shown next to the button. */
    var shizukuMsg by mutableStateOf("")

    fun run(cmd: String): String =
        if (shizukuOk()) exec { Shizuku.newProcess(arrayOf("sh", "-c", "exec 2>&1; $cmd"), null, null) }
        else exec { ProcessBuilder(if (root == true) rootArgs(cmd, 0) else listOf("sh", "-c", cmd)).redirectErrorStream(true).start() }

    private fun q(c: String) = "'" + c.replace("'", "'\\''") + "'"

    /**
     * Always as root, never Shizuku (shell uid cannot read other apps' data). [mode] 0 plain su, 1 su --mount-master (global mount view),
     * 2 nsenter into PID 1's mount namespace. Output includes stderr.
     */
    fun runRoot(cmd: String, mode: Int = 0): String = if (!BuildConfig.ROOT_ALLOWED) "" else exec {
        ProcessBuilder(rootArgs(cmd, mode)).redirectErrorStream(true).start().also { runCatching { it.outputStream.close() } }
    }

    /** The su command line for [cmd] in root view [mode] (see [runRoot]); for callers that read raw bytes from the process. */
    fun rootArgs(cmd: String, mode: Int = 0): List<String> = if (mode == 0 && plainMode != 0) rootArgs(cmd, plainMode) else when (mode) {
        1 -> listOf(su, "--mount-master", "-c", cmd)
        2 -> listOf(su, "-c", "nsenter -t 1 -m -- sh -c " + q(cmd))
        3 -> listOf(su, "-M", "-c", cmd)                                  // Magisk short form of --mount-master
        4 -> listOf(su, "-c", "nsenter --mount=/proc/1/ns/mnt -- sh -c " + q(cmd))
        5 -> listOf(su, "0", "sh", "-c", cmd)                             // su <uid> <cmd> form (some KernelSU/old su builds)
        else -> listOf(su, "-c", cmd)
    }

    const val ROOT_MODES = 6
    /** The su that answered the last check ("su", or its whole path where the app's PATH has none). */
    @Volatile var su = "su"; private set
    /** The form that stands in for the plain "su -c" where that one is not understood. */
    @Volatile private var plainMode = 0
    private val modeNames = listOf("su -c", "su --mount-master", "nsenter -t 1", "su -M", "nsenter --mount", "su 0")
    /** The root mount view that worked last; tried first next time. */
    @Volatile var rootMode = 0

    /**
     * Finds which root view sees one of [paths]. Returns (mode, path) or null; [why] gets a readable list of what failed.
     * Needed because plain `su` can run in an isolated mount namespace (KernelSU / Magisk mount-namespace "isolated"), where other apps' data is invisible.
     */
    fun rootSee(paths: List<String>, why: StringBuilder? = null): Pair<Int, String>? {
        for (m in listOf(rootMode) + (0 until ROOT_MODES).filter { it != rootMode }) {
            for (p in paths) {
                // the folder must list with something in it: an isolated mount view shows an app's data folder as an empty stub, which "exists" but hides every file
                val r = runRoot("[ -d '$p' ] && [ -n \"\$(ls -A '$p' 2>/dev/null | head -n 1)\" ] && echo __YES || { [ -f '$p' ] && echo __YES; }", m)
                if (r.contains("__YES")) { rootMode = m; return m to p }
            }
            why?.append(modeNames[m])?.append(if (runRoot("id -u", m).trim().endsWith("0")) ": folder not visible; " else ": refused; ")
        }
        // a folder that is really empty: the first view that sees it at all
        for (m in listOf(rootMode) + (0 until ROOT_MODES).filter { it != rootMode }) for (p in paths) {
            if (runRoot("[ -e '$p' ] && echo __YES", m).contains("__YES")) return m to p
        }
        return null
    }

    /**
     * The list of every app's data folder as root's own `ls -la` gives it. An isolated mount view shows only a few of them, so every view is asked how many it sees and the fullest one is
     * taken (and kept as [rootMode], so that the folders inside open through it too). Names only; empty when root sees none.
     */
    fun appFolders(): List<String> {
        var best = emptyList<String>(); var mode = rootMode
        for (m in listOf(rootMode) + (0 until ROOT_MODES).filter { it != rootMode }) for (p in listOf("/data/data", "/data/user/0")) {
            val l = runRoot("ls -la $p/ 2>/dev/null", m).lines().mapNotNull { r -> if (!r.startsWith("d")) null else r.trim().split(Regex("\\s+"), 8).getOrNull(7)?.trimEnd('/')?.takeIf { it != "." && it != ".." && it.isNotEmpty() } }
            if (l.size > best.size) { best = l; mode = m }
            if (best.size > 60) { rootMode = mode; return best }
        }
        if (best.isNotEmpty()) rootMode = mode
        return best
    }

    /** Data folder aliases for one package: the same files through the paths a mount view may expose. */
    fun dataPaths(pkg: String) = listOf("/data/user/0/$pkg", "/data/data/$pkg", "/data_mirror/data_ce/null/0/$pkg", "/data/user_de/0/$pkg")

    private fun exec(start: () -> Process): String = try {
        val p = start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    } catch (e: Exception) { "" }

    /** Runs one su attempt with a timeout (the first call waits for the root manager popup). Returns "exit=N out" or the error. */
    private fun suTry(cmd: List<String>): String {
        val sb = StringBuilder()
        return try {
            val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
            runCatching { p.outputStream.close() }
            val t = Thread { runCatching { sb.append(p.inputStream.bufferedReader().readText()) } }.apply { isDaemon = true; start() }
            t.join(25000)
            if (t.isAlive) { p.destroy(); "timeout 25s" } else "exit=${p.waitFor()} ${sb.toString().trim()}"
        } catch (e: Exception) { "error ${e.message}" }
    }

    fun shizukuInstalled(ctx: Context): Boolean = listOf("moe.shizuku.privileged.api", "rikka.shizuku", "dev.rikka.shizuku").any {
        runCatching { ctx.packageManager.getPackageInfo(it, 0); true }.getOrDefault(false)
    }

    fun shizukuOk(): Boolean = BuildConfig.ROOT_ALLOWED && runCatching {
        Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    private var linked = false

    /** A process other than the main one (the launcher's) asks the main one for Shizuku's connection; without it Shizuku looked "not running" there for good. Not on the main thread. */
    fun linkShizuku(ctx: Context) {
        if (!BuildConfig.ROOT_ALLOWED || runCatching { Shizuku.pingBinder() }.getOrDefault(false)) return
        synchronized(this) { if (linked) return; linked = true }
        runCatching { rikka.shizuku.ShizukuProvider.requestBinderForNonProviderProcess(ctx.applicationContext) }
    }

    /** Re-reads the binder and permission; called by the listeners and on resume. */
    fun refreshShizuku() {
        shizuku = runCatching { if (!Shizuku.pingBinder()) 0 else if (shizukuOk()) 2 else 1 }.getOrElse { shizukuErr = it.toString(); 0 }
    }

    private var watching = false

    /** Keeps [shizuku] current; called from MainActivity. Never asks for permission by itself: only the Shizuku button does. */
    fun watchShizuku() {
        if (watching) return
        watching = true
        Shizuku.addBinderReceivedListenerSticky { refreshShizuku() }
        Shizuku.addBinderDeadListener { refreshShizuku() }
        Shizuku.addRequestPermissionResultListener { _, result ->
            shizukuMsg = if (result == PackageManager.PERMISSION_GRANTED) tr("Shizuku permission granted.", "Shizuku izni verildi.") else tr("Shizuku permission denied.", "Shizuku izni reddedildi.")
            refreshShizuku()
        }
        refreshShizuku()
    }

    /** Opens the Shizuku app; false when it is not installed. */
    fun openShizuku(ctx: Context): Boolean {
        val i = listOf("moe.shizuku.privileged.api", "rikka.shizuku", "dev.rikka.shizuku").firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) } ?: return false
        return runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    }

    /** Shizuku button. Not installed: opens the download page. Installed but not started: says so. Running: asks for permission; the answer arrives in [shizukuMsg] through the listener. */
    fun askShizuku(ctx: Context) {
        refreshShizuku()
        shizukuMsg = when {
            shizuku == 2 -> tr("Shizuku is running and allowed.", "Shizuku çalışıyor ve izinli.")
            shizuku == 0 && !shizukuInstalled(ctx) -> {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                tr("Shizuku is not installed. Its download page is open.", "Shizuku yüklü değil. İndirme sayfası açıldı.")
            }
            shizuku == 0 -> tr("Shizuku not started.", "Shizuku başlatılmamış.")
            else -> try {
                when {
                    Shizuku.isPreV11() -> tr("Shizuku is too old. Update it.", "Shizuku çok eski. Güncelle.")
                    // denied before: Shizuku answers "denied" at once and shows no prompt, only its own app can allow Pulse again
                    Shizuku.shouldShowRequestPermissionRationale() -> { openShizuku(ctx); tr("Shizuku blocks Pulse. Allow it in the Shizuku app.", "Shizuku Pulse'u engelliyor. Shizuku uygulamasında izin ver.") }
                    else -> { Shizuku.requestPermission(1); tr("Permission request sent.", "İzin isteği gönderildi.") }
                }
            } catch (e: Throwable) { "requestPermission: $e" }
        }
    }

    /** Tries every common su variant and path; result and raw outputs go to [rootLog]. Always re-runs, a refusal is never remembered. */
    private val rootLock = Any(); @Volatile private var checks = 0; @Volatile private var checkedAt = 0L

    fun detectRoot(): Boolean {
        if (!BuildConfig.ROOT_ALLOWED) { root = false; return false }
        // a check that is already running is waited for and its answer taken: answering "no root" in the meantime left whole pages without root until the app was started again
        val seen = checks
        synchronized(rootLock) { if (checks != seen) return root == true; return try { detectRootNow() } finally { checks++; checkedAt = android.os.SystemClock.uptimeMillis() } }
    }

    /** Root where it is needed now: a "no" is asked again (the grant may have come since), at most once in 15 seconds. */
    fun needRoot(): Boolean = root == true || (if (root == false && android.os.SystemClock.uptimeMillis() - checkedAt < 15_000) false else detectRoot())

    private fun detectRootNow(): Boolean {
        val dirs = listOf("", "/system/bin/", "/system/xbin/", "/sbin/", "/debug_ramdisk/", "/data/adb/ksu/bin/", "/data/adb/ap/bin/", "/data/adb/magisk/", "/vendor/bin/")
        val tries = dirs.map { listOf(it + "su", "-c", "id") } + listOf(listOf("su", "0", "id"), listOf("su", "--mount-master", "-c", "id"))
        val log = StringBuilder()
        var ok = false
        for (c in tries) {
            val r = suTry(c)
            if (r.startsWith("error") && r.contains("No such file")) continue
            log.append(c.joinToString(" ")).append(" -> ").append(r).append('\n')
            if (r.contains("uid=0")) { ok = true; su = c[0]; plainMode = if (c[1] == "0") 5 else if (c[1] == "-c") 0 else 1; break }
        }
        if (log.isEmpty()) log.append("no su binary found")
        rootLog = log.toString().trim()
        root = ok
        return ok
    }
}

object Sampler {
    val snap = MutableStateFlow(Snap())
    /** 60-second series per key: cpu, ram, gpu, bat, ma, down, up, c0, c1, ... */
    val history = MutableStateFlow<Map<String, List<Float>>>(emptyMap())
    @Volatile var interval = 1000L
    /** How many screens show a live graph right now ([NeedFastSamples]): with none, the readings come every few seconds, not every second (less waking, less battery). */
    @Volatile var fast = 0
    /** The wait between two readings: the set interval while a live graph is open, else at least four seconds. */
    fun wait(): Long = if (fast > 0) interval else maxOf(interval, 4000L)
    @Volatile var lastSample = 0L
    private val series = HashMap<String, ArrayList<Float>>()
    private fun push(k: String, v: Float) = synchronized(series) { val l = series.getOrPut(k) { ArrayList() }; l.add(v); if (l.size > 60) l.removeAt(0) }

    /** 30 minutes, one point every 5 s: the long graphs of the guardians (cpu, ram, temp, btemp, bat, ma, w, down, up). */
    val longHistory = MutableStateFlow<Map<String, List<Float>>>(emptyMap())
    private val longSeries = HashMap<String, ArrayList<Float>>()
    private var lastLong = 0L
    private fun pushLong(k: String, v: Float) = synchronized(series) { val l = longSeries.getOrPut(k) { ArrayList() }; l.add(v); if (l.size > 360) l.removeAt(0) }

    private var prevStat: List<LongArray>? = null
    private var prevRx = 0L
    private var prevTx = 0L
    private var prevAt = 0L

    // a file the app cannot read (a GPU counter of another maker) is not asked again through a root shell every second: the empty answer is remembered for a minute
    private val unreadable = HashMap<String, Long>()
    private var detected = false
    private fun readFile(path: String): String = try { File(path).readText() } catch (e: Throwable) {
        val now = System.currentTimeMillis()
        if (now - (unreadable[path] ?: 0L) < 60_000L) "" else {
            // a file the app may not read (/proc/stat since Android 8): root or Shizuku reads it for the app, when either is there
            if (!detected) { detected = true; runCatching { com.umutk.pulse.extras.blackout.Privilege.detect() } }
            val out = if (com.umutk.pulse.extras.blackout.Privilege.mode != com.umutk.pulse.extras.blackout.Privilege.Mode.None) runCatching { com.umutk.pulse.extras.blackout.Privilege.run("cat $path").text }.getOrDefault("")
                else if (Shell.root == true) runCatching { Shell.run("cat $path") }.getOrDefault("") else ""
            if (out.isBlank()) unreadable[path] = now
            out
        }
    }

    /** Without /proc/stat (no root, no Shizuku): how busy each core is, estimated from its clock between its lowest and highest speed (the files of the clock are open to every app). */
    private fun freqLoad(): Pair<Int, List<Core>>? {
        val n = Runtime.getRuntime().availableProcessors()
        val cores = (0 until n).mapNotNull { i ->
            val base = "/sys/devices/system/cpu/cpu$i/cpufreq/"
            val cur = (runCatching { File(base + "scaling_cur_freq").readText().trim().toLongOrNull() }.getOrNull()) ?: return@mapNotNull null
            val lo = runCatching { File(base + "cpuinfo_min_freq").readText().trim().toLongOrNull() }.getOrNull() ?: 0L
            val hi = runCatching { File(base + "cpuinfo_max_freq").readText().trim().toLongOrNull() }.getOrNull() ?: return@mapNotNull null
            if (hi <= lo) return@mapNotNull null
            Core((100 * (cur - lo) / (hi - lo)).toInt().coerceIn(0, 100), (cur / 1000).toInt())
        }
        if (cores.isEmpty()) return null
        return cores.map { it.usage }.average().toInt() to cores
    }

    private fun cpuTimes(): List<LongArray> =
        readFile("/proc/stat").lineSequence().filter { it.startsWith("cpu") }.map { l ->
            val f = l.trim().split(Regex("\\s+")).drop(1).map { it.toLongOrNull() ?: 0L }
            longArrayOf(f.take(8).sum() - f.getOrElse(3) { 0 } - f.getOrElse(4) { 0 }, f.take(8).sum())
        }.toList()

    private fun usage(a: LongArray, b: LongArray): Int {
        val total = b[1] - a[1]
        return if (total <= 0) 0 else (100 * (b[0] - a[0]) / total).toInt().coerceIn(0, 100)
    }

    private fun temp(): Float = Guard.cpuTemp()

    /** The graphics load: the counters of the makers (Adreno, Mali), then an estimate from the clock of the GPU between its lowest and highest speed; -1 when nothing can be read. */
    private fun gpu(): Int {
        val a = readFile("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage").filter { it.isDigit() }
        if (a.isNotEmpty()) return a.toInt()
        // Adreno: "busy total" counters since the last read
        readFile("/sys/class/kgsl/kgsl-3d0/gpubusy").trim().split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }.let { v -> if (v.size >= 2 && v[1] > 0) return (100 * v[0] / v[1]).toInt().coerceIn(0, 100) }
        val b = readFile("/sys/class/misc/mali0/device/utilisation").trim().toIntOrNull()
        if (b != null) return b
        readFile("/sys/devices/platform/mali/utilisation").trim().toIntOrNull()?.let { return it }
        // the clock between its lowest and highest speed (a devfreq node of the GPU)
        for (d in listOf("/sys/class/kgsl/kgsl-3d0/devfreq", "/sys/class/devfreq/gpufreq", "/sys/devices/platform/mali/devfreq/mali", "/sys/class/devfreq/soc:qcom,gpubw")) {
            val cur = readFile("$d/cur_freq").trim().toLongOrNull() ?: continue
            val lo = readFile("$d/min_freq").trim().toLongOrNull() ?: 0L
            val hi = readFile("$d/max_freq").trim().toLongOrNull() ?: continue
            if (hi > lo) return (100 * (cur - lo) / (hi - lo)).toInt().coerceIn(0, 100)
        }
        return -1
    }

    fun sample(ctx: Context) {
        val now = System.currentTimeMillis()
        lastSample = now
        // CPU
        val cur = runCatching { cpuTimes() }.getOrDefault(emptyList())
        val prev = prevStat
        var total = 0
        var cores = emptyList<Core>()
        if (prev != null && prev.size == cur.size && cur.size > 1) {
            total = usage(prev[0], cur[0])
            cores = (1 until cur.size).map { i ->
                val khz = readFile("/sys/devices/system/cpu/cpu${i - 1}/cpufreq/scaling_cur_freq").trim().toIntOrNull() ?: 0
                Core(usage(prev[i], cur[i]), khz / 1000)
            }
        } else if (cur.size <= 1) {
            // nothing could be read (no root, no Shizuku): the estimate from the clocks, so the figure is not stuck at 0
            runCatching { freqLoad() }.getOrNull()?.let { total = it.first; cores = it.second }
        }
        prevStat = cur
        // RAM
        val mem = readFile("/proc/meminfo").lineSequence().associate { l -> l.substringBefore(':') to (l.substringAfter(':').trim().substringBefore(' ').toLongOrNull() ?: 0L) }
        var totalMb = ((mem["MemTotal"] ?: 0) / 1024).toInt()
        var usedMb = totalMb - ((mem["MemAvailable"] ?: 0) / 1024).toInt()
        // /proc/meminfo closed to the app: the system's own figures
        if (totalMb <= 0) runCatching {
            val mi = android.app.ActivityManager.MemoryInfo().also { (ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(it) }
            totalMb = (mi.totalMem / 1048576).toInt(); usedMb = totalMb - (mi.availMem / 1048576).toInt()
        }
        // Network
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val dt = (now - prevAt).coerceAtLeast(1)
        val down = if (prevAt == 0L) 0 else (rx - prevRx) * 1000 / dt
        val up = if (prevAt == 0L) 0 else (tx - prevTx) * 1000 / dt
        prevRx = rx; prevTx = tx; prevAt = now
        // Battery
        val bi = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = (bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, 0) ?: 0

        val cached = ((mem["Cached"] ?: 0) / 1024).toInt()
        val swapT = ((mem["SwapTotal"] ?: 0) / 1024).toInt()
        val swapU = swapT - ((mem["SwapFree"] ?: 0) / 1024).toInt()
        val g = gpu()
        val bpct = level * 100 / scale
        val bma = (if (kotlin.math.abs(ua) > 20000) ua / 1000 else ua)
        val pc = Procs.count
        snap.value = Snap(
            cpu = total, cores = cores, cpuTemp = temp(), ramUsedMb = usedMb, ramTotalMb = totalMb, down = down, up = up,
            batPct = level * 100 / scale,
            batMa = (if (kotlin.math.abs(ua) > 20000) ua / 1000 else ua),
            batV = (bi?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000f,
            batTemp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            root = Shell.root == true,
            gpu = g, ramCachedMb = cached, swapTotalMb = swapT, swapUsedMb = swapU, rxTotal = rx, txTotal = tx, procs = pc.first, threads = pc.second,
        )
        com.umutk.pulse.widgets.WidgetData.save(ctx, snap.value)
        // the 30-day battery and performance record (off by default; one line every 5 minutes)
        runCatching { com.umutk.pulse.features.PerfLog.add(ctx, snap.value) }
        push("cpu", total.toFloat()); push("ram", if (totalMb == 0) 0f else 100f * usedMb / totalMb); push("gpu", g.coerceAtLeast(0).toFloat())
        push("temp", snap.value.cpuTemp); push("bat", bpct.toFloat()); push("ma", kotlin.math.abs(bma).toFloat()); push("down", down.toFloat()); push("up", up.toFloat())
        cores.forEachIndexed { i, cr -> push("c$i", cr.usage.toFloat()) }
        history.value = synchronized(series) { series.mapValues { e -> ArrayList<Float>(e.value.size).also { out -> for (v in e.value as List<Float?>) if (v != null) out.add(v) } } }
        if (now - lastLong >= 5000) {
            lastLong = now
            val sn = snap.value
            pushLong("cpu", sn.cpu.toFloat()); pushLong("ram", if (totalMb == 0) 0f else 100f * usedMb / totalMb); pushLong("temp", sn.cpuTemp)
            pushLong("btemp", sn.batTemp); pushLong("bat", bpct.toFloat()); pushLong("ma", kotlin.math.abs(bma).toFloat()); pushLong("w", kotlin.math.abs(bma) * sn.batV / 1000f)
            pushLong("down", down.toFloat()); pushLong("up", up.toFloat())
            longHistory.value = synchronized(series) { longSeries.mapValues { e -> ArrayList<Float>(e.value.size).also { out -> for (v in e.value as List<Float?>) if (v != null) out.add(v) } } }
        }
    }

    /** Process and thread counts from /proc (everything the app user can see; root sees all). */
    object Procs {
        @Volatile var count = 0 to 0
    }

    // CPU per process the way Task Manager shows it: the change in its own CPU ticks since the last sample, as a share of all cores (0-100%).
    // ps's %CPU is an average since the process started and can read 200% or more on many cores, so it is only a fallback.
    private val lastTicks = HashMap<Int, Long>()
    private var lastWall = 0L
    private fun ticksOf(pid: Int): Long? = try {
        val f = File("/proc/$pid/stat").readText().substringAfterLast(')').trim().split(' ')
        f[11].toLong() + f[12].toLong()   // utime + stime
    } catch (_: Exception) { null }

    fun processes(): List<Proc> {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val dtSec = if (lastWall == 0L) 0.0 else (now - lastWall) / 1000.0
        val seen = HashMap<Int, Long>()
        val psText = Shell.run("ps -A -o PID,RSS,%CPU,USER,S,VSZ,NI,PPID,NAME")
        // another app's /proc/<pid>/stat is closed to the app on most phones, and then ps's %CPU (the average since the process began, not the load now) was shown as if it were
        // the load now. The ticks of every process are read in ONE go through the shell (root or Shizuku) when the app cannot read them itself.
        val blob: Map<Int, Long> = run {
            val probe = psText.lineSequence().drop(1).mapNotNull { it.trim().split(Regex("\\s+"), 9).firstOrNull()?.toIntOrNull() }.take(12).toList()
            if (probe.isEmpty() || probe.count { ticksOf(it) != null } * 2 >= probe.size) emptyMap() else runCatching {
                val m = HashMap<Int, Long>()
                Shell.run("cat /proc/[0-9]*/stat 2>/dev/null").lineSequence().forEach { l ->
                    val pid = l.substringBefore(' ').toIntOrNull() ?: return@forEach
                    val f = l.substringAfterLast(')').trim().split(' ')
                    if (f.size > 12) m[pid] = (f[11].toLongOrNull() ?: 0L) + (f[12].toLongOrNull() ?: 0L)
                }
                m
            }.getOrDefault(emptyMap())
        }
        val list = psText.lineSequence().drop(1).mapNotNull { l ->
            val f = l.trim().split(Regex("\\s+"), 9)
            if (f.size < 9) null else {
                val pid = f[0].toIntOrNull() ?: return@mapNotNull null
                val fallback = (f[2].toFloatOrNull() ?: 0f) / cores
                val t = ticksOf(pid) ?: blob[pid]
                val cpu = if (t != null) { seen[pid] = t; val prev = lastTicks[pid]
                    if (prev != null && dtSec > 0) (((t - prev) / 100.0) / (dtSec * cores) * 100).toFloat().coerceIn(0f, 100f) else 0f
                } else fallback
                Proc(pid, f[8], (f[1].toIntOrNull() ?: 0) / 1024, cpu,
                    f[3], f[4], (f[5].toIntOrNull() ?: 0) / 1024, f[6].toIntOrNull() ?: 0, f[7].toIntOrNull() ?: 0)
            }
        }.filter { it.rssMb > 0 }.toList()
        lastTicks.clear(); lastTicks.putAll(seen); lastWall = now
        Procs.count = list.size to 0
        return list
    }

    fun kill(p: Proc) {
        Shell.run(if (p.name.contains('.')) "am force-stop ${p.name}; kill -9 ${p.pid}" else "kill -9 ${p.pid}")
    }
}

data class Boot(val pkg: String, val receiver: String, val label: String, val enabled: Boolean)

object Startup {
    fun list(ctx: Context): List<Boot> {
        val pm = ctx.packageManager
        val ri = pm.queryBroadcastReceivers(Intent(Intent.ACTION_BOOT_COMPLETED), android.content.pm.PackageManager.GET_DISABLED_COMPONENTS)
        return ri.mapNotNull { r ->
            val ai = r.activityInfo ?: return@mapNotNull null
            if (ai.packageName == ctx.packageName) return@mapNotNull null
            val st = pm.getComponentEnabledSetting(android.content.ComponentName(ai.packageName, ai.name))
            val on = st != android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            Boot(ai.packageName, ai.name, ai.applicationInfo.loadLabel(pm).toString(), on)
        }.sortedBy { it.label.lowercase() }
    }

    fun set(b: Boot, on: Boolean) {
        Shell.run("pm ${if (on) "enable" else "disable"} ${b.pkg}/${b.receiver}")
    }
}
