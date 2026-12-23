package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Pulse's background services stop when nothing uses them, so they do not stay "running" for a whole day:
 * at 01:00, 06:00, 12:00 and 18:00 every unused one is stopped, and at other times one that has been unused for 10 minutes.
 * An accessibility service is taken out of the system list (with the grant, root or Shizuku) or switched off by itself without them;
 * it comes back when its feature is switched on again. The music player ends when it is not playing.
 * Settings > Battery (on at first).
 */
object ServiceJanitor {
    private const val WORK = "service-janitor"
    private const val IDLE_MS = 10 * 60_000L
    private val SWEEP_HOURS = setOf(1, 6, 12, 18)

    class Svc(val cls: String, val label: String, val needed: (Context) -> Boolean, val self: () -> android.accessibilityservice.AccessibilityService?, val night: Boolean = true)

    val SERVICES = listOf(
        Svc("com.umutk.pulse.extras.ai.AiHands", "Pulse AI", { com.umutk.pulse.extras.ai.AiPhone.on(it) }, { com.umutk.pulse.extras.ai.AiHands.live }),
        Svc("com.umutk.pulse.features.AutoClickService", "Auto clicker", { AutoClick.running }, { AutoClickService.instance }),
        Svc("com.umutk.pulse.extras.keyboard.AccessKeyboardService", "Accessibility keyboard", { com.umutk.pulse.extras.keyboard.AccessKeyboard.on(it) }, { com.umutk.pulse.extras.keyboard.AccessKeyboardService.instance }),
        Svc("com.umutk.pulse.extras.blackout.AppWatch", "BlackOut watcher", ::blackoutNeeded, { com.umutk.pulse.extras.blackout.AppWatch.live }),
        Svc("com.umutk.pulse.features.CoverAccessibilityService", "Screen covers", ::coverNeeded, { CoverAccessibilityService.instance }),
        // Panels takes over the gesture bar and the edge panels when One UI Home is gone: the night sweep must not stop it, or the phone wakes with no navigation
        Svc("com.umutk.pulse.extras.panels.PanelsService", "Panels", { com.umutk.pulse.extras.panels.PanelsCfg.load(it); com.umutk.pulse.extras.panels.PanelsCfg.enabled }, { com.umutk.pulse.extras.panels.PanelsService.instance }, night = false),
        // App Lock with no locked app: stopped only where it can be put back without asking (root / Shizuku), and never for the night
        Svc("com.umutk.pulse.applock.LockService", "App Lock", { AppLock.load(it); AppLock.locked.isNotEmpty() || (com.umutk.pulse.Shell.root != true && !com.umutk.pulse.Shell.shizukuOk()) }, { com.umutk.pulse.applock.LockService.instance }, night = false),
    )

    private fun sp(c: Context) = c.getSharedPreferences("svc_janitor", Context.MODE_PRIVATE)
    fun on(c: Context) = sp(c).getBoolean("on", true)
    /** At night (00:00-07:00), with the phone untouched for an hour, even the services in use are stopped; they come back in the morning or when the phone is used. */
    fun night(c: Context) = sp(c).getBoolean("night", true)
    fun setNight(c: Context, v: Boolean) { sp(c).edit().putBoolean("night", v).apply() }
    fun setOn(c: Context, v: Boolean) { sp(c).edit().putBoolean("on", v).apply(); if (v) schedule(c) else WorkManager.getInstance(c).cancelUniqueWork(WORK); A11yRepair.schedule(c) }
    /** When each service was last seen in use (its feature needed it). */
    fun lastUse(c: Context, cls: String) = sp(c).getLong("u_$cls", 0L)
    /** What the last sweep stopped, for the battery page. */
    fun stopped(c: Context): List<String> = sp(c).getString("stopped", "").orEmpty().split('\n').filter { it.isNotBlank() }

    /** Whether the feature behind one of Pulse's accessibility services ("pkg/class" or the class) is switched on; true for a service with no such switch. */
    fun needed(c: Context, cls: String): Boolean {
        val s = SERVICES.firstOrNull { cls == it.cls || cls.endsWith("/" + it.cls) || cls.endsWith("/" + it.cls.removePrefix(c.packageName)) } ?: return true
        return runCatching { s.needed(c) }.getOrDefault(true)
    }

    fun blackoutNeeded(c: Context): Boolean {
        val p = c.getSharedPreferences("blackout", Context.MODE_PRIVATE)
        return p.all.any { (k, v) ->
            (k.startsWith("ly_") || k.startsWith("crush") || k.startsWith("pg_") || k.startsWith("fdsys_") || k in setOf("pages_apps", "inv_apps", "editor_apps", "auto_self")) &&
                (v == true || (v is Set<*> && v.isNotEmpty()))
        }
    }

    private fun coverNeeded(c: Context): Boolean {
        if (CoverService.running || StandBy.showing) return true
        if (runCatching { StandByPrefs.autoCharge(c) }.getOrDefault(false)) return true
        // the idle trigger (cover after N seconds untouched) counts the touches in this service: switching it off restarted the count every sweep
        if (runCatching { StandByPrefs.idleSec(c) > 0 }.getOrDefault(false)) return true
        // Game Hub's in-game menu brings the real cover up when a game sits untouched
        val gh = c.getSharedPreferences("gamehub", Context.MODE_PRIVATE)
        if (gh.getBoolean("menu", false) && gh.getBoolean("coverReal", true) && (gh.getInt("coverIdle2", 0) > 0 || gh.getInt("coverHoldMs", 800) > 0)) return true
        // Pulse's launcher uses it for its swipe down and lock gestures
        val home = runCatching { c.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName }.getOrNull()
        return home == c.packageName
    }

    /** The feature was switched on: its service goes back on the list at once (with power; otherwise the feature asks for it as before). */
    fun wake(c: Context, cls: String) {
        Thread { runCatching { if (!A11yRepair.isOn(c, cls)) A11yRepair.setOn(c, cls, true) } }.start()
        sp(c).edit().putLong("u_$cls", System.currentTimeMillis()).apply()
    }

    /** One pass. [sweep]: every unused one stops now; otherwise only those unused for 10 minutes. Returns the labels stopped. */
    fun run(c0: Context, sweep: Boolean = isSweepHour()): List<String> {
        val c = c0.applicationContext
        // every run also keeps a record of what Pulse used (the battery page lists them)
        runCatching { PulseUsage.record(c) }
        if (!on(c)) return emptyList()
        val now = System.currentTimeMillis()
        val e = sp(c).edit()
        val out = ArrayList<String>()
        val awake = runCatching { (c.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager).isInteractive }.getOrDefault(true)
        if (awake) e.putLong("active", now)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val sleeping = night(c) && !awake && hour < 7 && now - sp(c).getLong("active", now) >= 60 * 60_000L
        val nightOff = sp(c).getStringSet("night_off", emptySet()).orEmpty()
        // morning (or the phone is used again): what the night stopped comes back
        if (!sleeping && nightOff.isNotEmpty()) {
            for (cls in nightOff) runCatching { if (SERVICES.firstOrNull { it.cls == cls }?.needed?.invoke(c) != false) A11yRepair.setOn(c, cls, true) }
            e.putStringSet("night_off", emptySet())
        }
        val nowOff = HashSet<String>()
        for (s in SERVICES) {
            val need = runCatching { s.needed(c) }.getOrDefault(true)
            if (need && sleeping && s.night && runCatching { A11yRepair.isOn(c, s.cls) }.getOrDefault(false)) {
                if (runCatching { A11yRepair.setOn(c, s.cls, false) }.getOrDefault(false)) { nowOff += s.cls; out += s.label }
                continue
            }
            if (need) { e.putLong("u_${s.cls}", now); continue }
            val last = sp(c).getLong("u_${s.cls}", 0L).let { if (it == 0L) { e.putLong("u_${s.cls}", now); now } else it }
            if (!sweep && now - last < IDLE_MS) continue
            val listed = runCatching { A11yRepair.isOn(c, s.cls) }.getOrDefault(false)
            val live = s.self()
            if (!listed && live == null) continue
            val done = runCatching { A11yRepair.setOn(c, s.cls, false) }.getOrDefault(false)
            if (!done && live != null && Build.VERSION.SDK_INT >= 24) runCatching { live.disableSelf() }
            out += s.label
        }
        if (nowOff.isNotEmpty()) e.putStringSet("night_off", nightOff + nowOff)
        runCatching { com.umutk.pulse.extras.music.MusicPlaybackService.sweep() }
        e.putString("stopped", out.joinToString("\n")).putLong("at", now).apply()
        return out
    }

    private fun isSweepHour(): Boolean = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) in SWEEP_HOURS && it.get(Calendar.MINUTE) < 30 }

    class Worker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
        override suspend fun doWork(): Result {
        com.umutk.pulse.features.PulseDiag.wake(applicationContext, "Service janitor"); runCatching { run(applicationContext) }; runCatching { A11yRepair.run(applicationContext) }; runCatching { CpuWatch.check(applicationContext) }; return Result.success() }
    }

    /** Every half hour (it also does the accessibility repair: one wake-up instead of two every quarter); formerly every quarter of an hour (the shortest WorkManager allows); the pass inside a sweep hour's first quarter stops every unused one. */
    fun schedule(c: Context) {
        if (!on(c)) return
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, PeriodicWorkRequestBuilder<Worker>(30, TimeUnit.MINUTES).build())
    }
}
