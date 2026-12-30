package com.umutk.pulse.features

import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.umutk.pulse.extras.blackout.Privilege
import java.util.concurrent.TimeUnit

/**
 * Android marks an accessibility service "Not working" when it crashed or was killed, and leaves it that way until someone switches it off and on again.
 * With the power to write the setting (the one-time WRITE_SECURE_SETTINGS grant, root, or Shizuku) Pulse does that itself: a service that is in the enabled list but
 * is not running is taken out and put back. The first time the power is there, Pulse's own services are switched on (they stay idle until a feature uses them).
 */
object A11yRepair {
    private const val PREFS = "a11y_repair"
    private const val WORK = "a11y-repair"
    private val NAMES = listOf(
        "com.umutk.pulse.extras.ai.AiHands",
        "com.umutk.pulse.features.AutoClickService",
        "com.umutk.pulse.features.CoverAccessibilityService",
        "com.umutk.pulse.applock.LockService",
        "com.umutk.pulse.extras.keyboard.AccessKeyboardService",
        "com.umutk.pulse.extras.blackout.AppWatch",
        "com.umutk.pulse.extras.panels.PanelsService",
        "com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService",
        "com.umutk.pulse.applock.CacheCleanService",
    )

    private fun comp(c: Context, n: String) = "${c.packageName}/$n"
    private fun current(c: Context) = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
    private fun list(s: String) = s.split(':').filter { it.isNotBlank() && it != "null" }

    private fun canWrite(c: Context) = c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Writes the enabled list: directly with the grant, else through root or Shizuku (asked once per run; nothing happens when neither is there). */
    private fun write(c: Context, v: String): Boolean {
        if (canWrite(c)) return runCatching {
            Settings.Secure.putString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, v)
            Settings.Secure.putInt(c.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1); true
        }.getOrDefault(false)
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        if (Privilege.mode == Privilege.Mode.None) return false
        Privilege.run("settings put secure enabled_accessibility_services '${v.ifEmpty { "null" }}'; settings put secure accessibility_enabled 1")
        return true
    }

    private fun hasPower(c: Context): Boolean {
        if (canWrite(c)) return true
        val p = Privilege.mode != Privilege.Mode.None || runCatching { Privilege.detect() != Privilege.Mode.None }.getOrDefault(false)
        if (p) selfGrant(c)
        return p
    }

    /**
     * With root or Shizuku, Pulse gives itself the secure-settings permission once (pm grant): from then on it switches its services on
     * directly, also when root is slow to answer or Shizuku is not running.
     */
    fun selfGrant(c: Context) {
        if (canWrite(c)) return
        runCatching { Privilege.run("pm grant ${c.packageName} android.permission.WRITE_SECURE_SETTINGS") }
    }

    /**
     * What a tap on "turn on" does for one of Pulse's services: it is switched on in the background (the grant, root or Shizuku), and only when
     * that cannot be done, or the service does not come up, the phone's accessibility page opens. [onDone] runs on the main thread once it is on.
     */
    /** Switches the service on and waits until it runs (blocking, off the main thread); false when Pulse has no power or it did not come up. */
    fun tryEnable(c0: Context, cls: String): Boolean {
        val c = c0.applicationContext
        return runCatching {
            if (!setOn(c, cls, true)) false
            else {
                // a service killed by a force stop stays listed but dead: off and on again brings it back
                var up = false
                for (i in 0 until 12) { Thread.sleep(200); if (running(c).any { it.endsWith("/$cls") }) { up = true; break } }
                if (!up) { run(c); Thread.sleep(600); up = running(c).any { it.endsWith("/$cls") } }
                up
            }
        }.getOrDefault(false)
    }

    fun enableOrOpen(c0: Context, cls: String?, onDone: (() -> Unit)? = null) {
        val c = c0.applicationContext
        Thread {
            val ok = cls != null && tryEnable(c, cls)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (ok) onDone?.invoke()
                else runCatching { c.startActivity(android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
        }.start()
    }

    private fun running(c: Context): Set<String> =
        (c.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager)
            ?.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.mapNotNull { it.resolveInfo?.serviceInfo?.let { s -> "${s.packageName}/${s.name}" } }?.toSet().orEmpty()

    /** Turns one of Pulse's accessibility services on or off in the system list (needs the grant, root or Shizuku); false when there is no such power. */
    internal fun setOn(c0: Context, cls: String, on: Boolean): Boolean {
        val c = c0.applicationContext
        if (!hasPower(c)) return false
        val cur = list(current(c)); val id = comp(c, cls)
        val next = if (on) (cur + id).distinct() else cur.filter { it != id }
        if (next == cur) return true
        return write(c, next.joinToString(":"))
    }
    internal fun isOn(c: Context, cls: String) = comp(c, cls) in list(current(c))

    /** One pass: switch the services on the first time, then put back the ones that are listed but not running. Returns how many were repaired. */
    @Synchronized
    fun run(c0: Context): Int {
        val c = c0.applicationContext
        val sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!hasPower(c)) return 0
        var cur = list(current(c))
        // (Pulse's services are no longer all switched on at the first chance: each comes on when its feature is switched on, ServiceJanitor.wake)
        val up = running(c)
        // the ones that are on and running are what the person wants: kept, so that a crash loop that made Android drop them can put them back (restore)
        NAMES.map { comp(c, it) }.filter { it in cur && it in up }.takeIf { it.isNotEmpty() }?.let { sp.edit().putStringSet("wanted", it.toSet()).apply() }
        val dead = NAMES.map { comp(c, it) }.filter { it in cur && it !in up }
        if (dead.isEmpty()) return 0
        // off, a moment, on: that is what the person does in the settings to clear "Not working"
        if (!write(c, cur.filter { it !in dead }.joinToString(":"))) return 0
        Thread.sleep(800)
        write(c, (list(current(c)) + dead).distinct().joinToString(":"))
        return dead.size
    }

    /** After code that did not start (Live.kt went back by itself): Android may have switched off the services that crashed with it, the side panel's too; the wanted ones go back on. */
    fun restore(c0: Context): Int {
        val c = c0.applicationContext
        if (!hasPower(c)) return 0
        val want = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet("wanted", null).orEmpty()
        val cur = list(current(c)); val miss = want.filter { it !in cur }
        if (miss.isEmpty()) return run(c)
        return if (write(c, (cur + miss).distinct().joinToString(":"))) miss.size else 0
    }

    class Worker(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
        override suspend fun doWork(): Result {
        com.umutk.pulse.features.PulseDiag.wake(applicationContext, "Accessibility repair"); runCatching { run(applicationContext) }; runCatching { CpuWatch.check(applicationContext) }; return Result.success() }
    }

    /**
     * Checked at every start of the app; after that inside the service janitor's own pass (one wake-up for both, not two every quarter of an hour).
     * With the janitor off it has its own hourly check.
     */
    fun schedule(c: Context) {
        val wm = WorkManager.getInstance(c)
        if (ServiceJanitor.on(c)) wm.cancelUniqueWork(WORK)
        else wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, PeriodicWorkRequestBuilder<Worker>(60, TimeUnit.MINUTES).build())
        Thread { runCatching { Thread.sleep(4000); run(c) } }.start()
    }
}
