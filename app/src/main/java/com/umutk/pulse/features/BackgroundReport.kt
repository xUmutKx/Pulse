package com.umutk.pulse.features

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.job.JobScheduler
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell

/**
 * What Pulse does when nobody is looking, written as one text to read or to send (Settings > Report > Performance): the services that run and since when, the jobs it has asked the
 * system to run, who keeps the processor awake, how long it ran as a foreground service today, whether the keyboard is the chosen one and the battery state; with root or Shizuku also
 * the system's own account (wake locks, alarms, jobs and the battery statistics of Pulse's user id). Nothing leaves the phone.
 */
object BackgroundReport {
    private fun age(ms: Long): String { val m = ms / 60000; return if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min" }

    /** Why a service is up: the ones the system itself keeps bound (accessibility, keyboard, assistant) are listed as running all day but sleep until they are called. */
    private fun why(cls: String): String = when {
        cls.contains("Accessibility") -> "  · held by the system while its accessibility switch is on; asleep until an event comes"
        cls.contains("KeyboardService") -> "  · the chosen keyboard: the system keeps it bound"
        cls.contains("VoiceService") || cls.contains("VoiceInteraction") -> "  · the chosen assistant (Circle to Search): the system keeps it bound"
        cls.contains("MusicPlaybackService") -> "  · music: ends 2 min after start or 10 min after a pause when nothing plays"
        cls.contains("SystemJobService") -> "  · a queued job running now"
        cls.contains("Listener") -> "  · notification access: the system keeps it bound"
        else -> ""
    }

    fun build(ctx: Context): String {
        val c = ctx.applicationContext
        val out = StringBuilder()
        fun head(t: String) { out.append("\n== ").append(t).append(" ==\n") }
        out.append("Pulse ").append(BuildConfig.VERSION_NAME).append(" · Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(") · ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
        out.append("Phone on for ").append(age(SystemClock.elapsedRealtime())).append(" · ").append(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())).append('\n')

        head("Battery")
        runCatching {
            val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1; val sc = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = b?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            out.append("level ").append(if (lvl >= 0) lvl * 100 / sc else -1).append("% · ")
                .append(if (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL) "charging" else "on battery")
                .append(" · ").append((b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f).append(" C\n")
        }
        runCatching {
            val pm = c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            out.append("power saver ").append(if (pm.isPowerSaveMode) "on" else "off").append(" · ignoring battery optimisation ").append(if (pm.isIgnoringBatteryOptimizations(c.packageName)) "YES (the system does not limit Pulse)" else "no").append('\n')
        }

        runCatching {
            // what the battery gives now: the current (negative while it drains), so a reading with the screen off says how much the phone draws
            val bm = c.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val ua = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            val avg = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
            fun ma(v: Long) = if (v == Long.MIN_VALUE || v == 0L) "?" else (if (kotlin.math.abs(v) > 20_000) v / 1000 else v).toString() + " mA"
            out.append("current now ").append(ma(ua)).append(" · average ").append(ma(avg))
            val cc = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            if (cc > 0) out.append(" · charge left ").append(cc / 1000).append(" mAh")
            out.append('\n')
        }
        runCatching {
            // the day's battery history the app itself may read: the drops per hour while the screen was off, from Pulse's own samples
            val sp = c.getSharedPreferences("bg_report_batt", Context.MODE_PRIVATE)
            val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = (b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1) * 100 / (b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100)
            val lastAt = sp.getLong("at", 0L); val lastLvl = sp.getInt("lvl", -1)
            val now = System.currentTimeMillis()
            if (lastAt > 0 && lastLvl >= 0 && lvl >= 0 && now > lastAt) {
                val h = (now - lastAt) / 3_600_000f
                out.append("since the last report (").append(age(now - lastAt)).append("): ").append(lastLvl).append("% → ").append(lvl).append("%")
                if (h > 0.2f && lastLvl > lvl) out.append(" · ").append("%.1f".format(java.util.Locale.US, (lastLvl - lvl) / h)).append("% per hour")
                out.append('\n')
            }
            sp.edit().putLong("at", now).putInt("lvl", lvl).apply()
        }

        head("Exits and freezes of the last 2 days")
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) {
                val am0 = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val since = System.currentTimeMillis() - 48L * 3600_000L
                val ex = am0.getHistoricalProcessExitReasons(null, 0, 0).filter { it.timestamp >= since }
                fun why(r: Int) = when (r) {
                    android.app.ApplicationExitInfo.REASON_ANR -> "not responding (ANR)"
                    android.app.ApplicationExitInfo.REASON_CRASH, android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "crash"
                    android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "too much processor in the background"
                    android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "low memory"
                    android.app.ApplicationExitInfo.REASON_USER_REQUESTED -> "closed by the user or an update"
                    android.app.ApplicationExitInfo.REASON_SIGNALED -> "killed (signal)"
                    else -> "other"
                }
                if (ex.isEmpty()) out.append("none\n")
                ex.groupBy { it.processName.substringAfter(':', "main") to why(it.reason) }.entries.sortedByDescending { it.value.size }.forEach { (k, v) ->
                    out.append(k.first).append(": ").append(k.second).append(" ×").append(v.size)
                    v.firstOrNull { !it.description.isNullOrBlank() && it.reason != android.app.ApplicationExitInfo.REASON_USER_REQUESTED }?.description?.let { out.append("  (").append(it.take(110)).append(')') }
                    out.append('\n')
                }
            } else out.append("needs Android 11\n")
        }.onFailure { out.append("could not read: ").append(it.message).append('\n') }

        head("Keyboard")
        runCatching {
            val cur = Settings.Secure.getString(c.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
            out.append("chosen keyboard: ").append(cur.substringBefore('/')).append(if (cur.startsWith(c.packageName)) "  (Pulse keyboard is the one in use: its service stays alive all day, so its idle work counts)" else "  (not Pulse)").append('\n')
        }

        head("Services of Pulse that run now")
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        runCatching {
            @Suppress("DEPRECATION")
            val svcs = am.getRunningServices(Int.MAX_VALUE).filter { it.service.packageName == c.packageName }.sortedBy { it.activeSince }
            if (svcs.isEmpty()) out.append("none\n")
            svcs.forEach { r ->
                out.append(r.service.className.removePrefix("com.umutk.pulse.")).append(if (r.foreground) "  [notification]" else "").append(if (r.restarting > 0) "  [restarting]" else "")
                    .append("  running ").append(age(SystemClock.elapsedRealtime() - r.activeSince)).append("  process ").append(r.process.substringAfter(':', "main"))
                    .append(why(r.service.className)).append('\n')
            }
        }.onFailure { out.append("could not read: ").append(it.message).append('\n') }
        runCatching {
            val procs = am.runningAppProcesses.orEmpty().filter { it.processName.startsWith(c.packageName) }
            procs.forEach { out.append("process ").append(it.processName).append(" importance ").append(it.importance).append(if (it.importance <= 125) "  (foreground or visible)" else if (it.importance >= 400) "  (cached)" else "  (background)").append('\n') }
        }

        head("Work Pulse asked the system to run later")
        runCatching {
            val js = (c.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).allPendingJobs
            if (js.isEmpty()) out.append("no pending jobs\n")
            js.forEach { j -> out.append("job ").append(j.id).append(' ').append(j.service.className.substringAfterLast('.')).append(if (j.isPeriodic) "  every ${j.intervalMillis / 60000} min" else "").append(if (j.isRequireDeviceIdle) "  needs idle" else "").append('\n') }
        }
        out.append("watchdog keeps wanted: ").append(c.getSharedPreferences("service_watchdog", Context.MODE_PRIVATE).getStringSet("wanted", emptySet()).orEmpty().joinToString { it.substringAfterLast('.') }.ifEmpty { "nothing" }).append('\n')
        out.append("Game Hub menu service wanted: ").append(c.getSharedPreferences("gamehub", Context.MODE_PRIVATE).getBoolean("menu", true)).append('\n')

        head("Time used today (needs usage access)")
        runCatching {
            val ops = c.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            @Suppress("DEPRECATION")
            val allowed = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
            if (!allowed) { out.append("not allowed: give Pulse usage access to see this\n"); return@runCatching }
            val usm = c.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val st = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 24L * 3600_000L, end).filter { it.packageName == c.packageName }
            val fg = st.sumOf { it.totalTimeInForeground }
            out.append("on the screen ").append(age(fg)).append('\n')
            if (Build.VERSION.SDK_INT >= 29) out.append("as a foreground service ").append(age(st.sumOf { it.totalTimeForegroundServiceUsed })).append("  (the notification time: the battery screen's \"background\")\n")
        }.onFailure { out.append("could not read: ").append(it.message).append('\n') }

        head("The system's own account (root or Shizuku)")
        if (Shell.root == true || Shell.shizukuOk()) {
            fun sh(title: String, cmd: String) { out.append("-- ").append(title).append('\n').append(runCatching { Shell.run(cmd).trim().ifEmpty { "(nothing)" } }.getOrDefault("(failed)")).append('\n') }
            val pkg = c.packageName
            sh("wake locks held by Pulse", "dumpsys power | grep -i -B1 -A2 '$pkg' | head -60")
            sh("alarms of Pulse", "dumpsys alarm | grep -i -A3 '$pkg' | head -80")
            sh("jobs of Pulse", "dumpsys jobscheduler | grep -i -A5 '$pkg' | head -80")
            // the battery statistics name the app by its user id (u0a553), not by its package name
            val app = android.os.Process.myUid() % 100000 - 10000
            val uid = "u0a$app"
            sh("battery use of Pulse since the last charge", "dumpsys batterystats --charged | grep -E '^ +(UID )?$uid[: ]|Uid $uid' | head -20")
            sh("what in Pulse used it", "dumpsys batterystats --charged $pkg | grep -iE 'wake lock|Wakeup alarm|Foreground services|Background for|Cached for|Total cpu time|Proc |Apk|Service ' | head -70")
        } else out.append("not available: with root or Shizuku this part lists the wake locks, alarms, jobs and the battery statistics of Pulse\n")
        return out.toString()
    }
}
