package com.umutk.pulse

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.SystemClock
import java.io.File
import java.net.NetworkInterface
import java.util.Calendar

data class UsageRow(val pkg: String, val label: String, val ms: Long, val last: Long)
data class Svc(val pkg: String, val cls: String, val label: String, val enabled: Boolean = true, val exported: Boolean = false)

object Extra {
    private fun read(path: String): String = try { File(path).readText().trim() } catch (e: Exception) { "" }

    fun cpuRows(): List<Pair<String, String>> {
        val info = read("/proc/cpuinfo")
        val hw = info.lineSequence().firstOrNull { it.startsWith("Hardware") }?.substringAfter(':')?.trim().orEmpty()
        val n = Runtime.getRuntime().availableProcessors()
        var max = 0; var min = Int.MAX_VALUE
        for (i in 0 until n) {
            read("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").toIntOrNull()?.let { if (it > max) max = it }
            read("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_min_freq").toIntOrNull()?.let { if (it < min) min = it }
        }
        val gov = read("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
        val rows = ArrayList<Pair<String, String>>()
        rows += "Architecture" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "")
        rows += "Logical processors" to "$n"
        if (max > 0) rows += "Max speed" to "%.2f GHz".format(max / 1e6)
        if (min != Int.MAX_VALUE) rows += "Min speed" to "%.2f GHz".format(min / 1e6)
        if (gov.isNotBlank()) rows += "Governor" to gov
        if (hw.isNotBlank()) rows += "Hardware" to hw
        return rows
    }

    fun cpuName(): String {
        val soc = if (Build.VERSION.SDK_INT >= 31) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim() else ""
        val hw = read("/proc/cpuinfo").lineSequence().firstOrNull { it.startsWith("Hardware") }?.substringAfter(':')?.trim().orEmpty()
        return listOf(soc, hw, Build.HARDWARE).firstOrNull { it.isNotBlank() && it != "unknown unknown" } ?: "CPU"
    }

    fun gpuName(): String {
        val m = read("/sys/class/kgsl/kgsl-3d0/gpu_model")
        if (m.isNotBlank()) return m
        return "GPU"
    }

    fun netRows(): List<Pair<String, String>> = try {
        NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }.flatMap { ni ->
            ni.interfaceAddresses.mapNotNull { a -> a.address.hostAddress?.takeIf { !it.contains(':') }?.let { ni.name to it } }
        }
    } catch (e: Exception) { emptyList() }

    fun uptime(): String {
        val s = SystemClock.elapsedRealtime() / 1000
        return "%d:%02d:%02d:%02d".format(s / 86400, s % 86400 / 3600, s % 3600 / 60, s % 60)
    }

    fun usageGranted(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val m = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return m == AppOpsManager.MODE_ALLOWED
    }

    /** Foreground time per app today (needs the usage-access permission). */
    fun usageToday(ctx: Context, days: Int = 1): List<UsageRow> {
        if (!usageGranted(ctx)) return emptyList()
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        // [days] 1 is today, 7 the last week, 30 the last month (whole days, counted back from today)
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); add(Calendar.DAY_OF_YEAR, -(days - 1)) }
        val pm = ctx.packageManager
        return usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
            .filter { it.totalTimeInForeground > 0 }
            .groupBy { it.packageName }
            .map { (p, l) ->
                val label = try { pm.getApplicationInfo(p, 0).loadLabel(pm).toString() } catch (e: Exception) { p }
                UsageRow(p, label, l.sumOf { it.totalTimeInForeground }, l.maxOf { it.lastTimeUsed })
            }.sortedByDescending { it.ms }
    }

    /** Foreground time per app today counted only while the screen was on (screen-off playback, calls etc. dropped). */
    fun usageScreenOn(ctx: Context, days: Int = 1): List<UsageRow> {
        if (!usageGranted(ctx)) return emptyList()
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_YEAR, -(days - 1)) }
        val start = cal.timeInMillis; val now = System.currentTimeMillis()
        val ev = usm.queryEvents(start, now); val e = UsageEvents.Event()
        // pass 1: collect events
        class Ev(val t: Long, val type: Int, val pkg: String)
        val list = ArrayList<Ev>()
        while (ev.hasNextEvent()) { ev.getNextEvent(e); list.add(Ev(e.timeStamp, e.eventType, e.packageName ?: "")) }
        val on = ArrayList<LongArray>()
        var onSince = if (list.firstOrNull { it.type == UsageEvents.Event.SCREEN_INTERACTIVE || it.type == UsageEvents.Event.SCREEN_NON_INTERACTIVE }?.type == UsageEvents.Event.SCREEN_NON_INTERACTIVE) start else -1L
        val fg = HashMap<String, Long>(); val ms = HashMap<String, Long>(); val last = HashMap<String, Long>()
        fun overlap(a: Long, b: Long): Long { var sum = 0L; for (iv in on) sum += (minOf(b, iv[1]) - maxOf(a, iv[0])).coerceAtLeast(0); if (onSince >= 0) sum += (b - maxOf(a, onSince)).coerceAtLeast(0); return sum }
        fun close(pkg: String, t: Long) { val a = fg.remove(pkg) ?: return; ms[pkg] = (ms[pkg] ?: 0L) + overlap(a, t); last[pkg] = t }
        for (x in list) when (x.type) {
            UsageEvents.Event.SCREEN_INTERACTIVE -> if (onSince < 0) onSince = x.t
            UsageEvents.Event.SCREEN_NON_INTERACTIVE -> if (onSince >= 0) { on.add(longArrayOf(onSince, x.t)); onSince = -1L }
            UsageEvents.Event.ACTIVITY_RESUMED -> fg[x.pkg] = x.t
            UsageEvents.Event.ACTIVITY_PAUSED -> close(x.pkg, x.t)
        }
        for (p in fg.keys.toList()) close(p, now)
        val pm = ctx.packageManager
        return ms.filter { it.value > 0 }.map { (p, v) ->
            val label = try { pm.getApplicationInfo(p, 0).loadLabel(pm).toString() } catch (ex: Exception) { p }
            UsageRow(p, label, v, last[p] ?: 0L)
        }.sortedByDescending { it.ms }
    }

    /** Screen unlocks today: each time the keyguard goes away (needs the usage-access permission). */
    fun unlocksToday(ctx: Context): Int {
        if (!usageGranted(ctx)) return 0
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val events = usm.queryEvents(cal.timeInMillis, System.currentTimeMillis())
        val e = UsageEvents.Event()
        var n = 0
        while (events.hasNextEvent()) { events.getNextEvent(e); if (e.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) n++ }
        return n
    }

    /** Running services, read from dumpsys (root only). */
    fun services(ctx: Context): List<Svc> {
        val pm = ctx.packageManager
        if (Shell.root != true && !Shell.shizukuOk()) {
            // without root or Shizuku Android only reports this app's own services
            @Suppress("DEPRECATION")
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            return am.getRunningServices(100).map { Svc(it.service.packageName, it.service.className, "Pulse") }.sortedBy { it.cls }
        }
        val re = Regex("ServiceRecord\\{\\S+ u\\d+ ([^/\\s]+)/([^}\\s]+)\\}")
        return re.findAll(Shell.run("dumpsys activity services")).map { it.groupValues[1] to it.groupValues[2] }.distinct().map { (p, c) ->
            val label = try { pm.getApplicationInfo(p, 0).loadLabel(pm).toString() } catch (e: Exception) { p }
            Svc(p, c, label)
        }.sortedBy { it.label.lowercase() }.toList()
    }

    /** Every service the installed apps declare, with whether it is enabled; works without root. */
    fun declaredServices(ctx: Context): List<Svc> {
        val pm = ctx.packageManager
        return pm.getInstalledPackages(android.content.pm.PackageManager.GET_SERVICES or android.content.pm.PackageManager.GET_DISABLED_COMPONENTS).flatMap { pi ->
            val label = try { pi.applicationInfo?.loadLabel(pm)?.toString() ?: pi.packageName } catch (e: Exception) { pi.packageName }
            pi.services.orEmpty().map { si ->
                val st = try { pm.getComponentEnabledSetting(android.content.ComponentName(si.packageName, si.name)) } catch (e: Exception) { 0 }
                val on = when (st) { android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER -> false
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true; else -> si.enabled }
                Svc(si.packageName, si.name, label, on, si.exported)
            }
        }.sortedWith(compareBy({ it.label.lowercase() }, { it.cls }))
    }

    fun setServiceEnabled(s: Svc, on: Boolean) { Shell.run("pm ${if (on) "enable" else "disable"} ${s.pkg}/${s.cls}") }

    fun stopService(s: Svc) { Shell.run("am stopservice -n ${s.pkg}/${s.cls}") }

    private val apps = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    fun isApp(ctx: Context, name: String): Boolean {
        val p = name.substringBefore(':')
        return apps.getOrPut(p) { try { ctx.packageManager.getLaunchIntentForPackage(p) != null } catch (e: Exception) { false } }
    }
}
