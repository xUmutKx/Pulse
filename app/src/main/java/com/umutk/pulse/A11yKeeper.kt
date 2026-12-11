package com.umutk.pulse

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.umutk.pulse.extras.blackout.Privilege

/**
 * Android often switches accessibility services off again (after an update, a crash, a battery saver). Every Pulse service that was ever
 * switched on is remembered, and when one goes missing it is put back at once: through the secure-settings permission when Pulse has it, else
 * through root or Shizuku. On by default; Settings > Root has the switch.
 */
object A11yKeeper {
    private const val PREFS = "pulse_a11y_keep"
    private const val KEY = "enabled_accessibility_services"
    private var watching = false
    private var lastFix = 0L

    fun on(c: Context) = c.getSharedPreferences(PREFS, 0).getBoolean("on", true)
    fun setOn(c: Context, v: Boolean) { c.getSharedPreferences(PREFS, 0).edit().putBoolean("on", v).apply(); if (v) check(c) }

    /** Every accessibility service this app declares ("pkg/class"). */
    private fun ours(c: Context): List<String> = runCatching {
        val am = c.getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
        am.installedAccessibilityServiceList.mapNotNull { it.resolveInfo?.serviceInfo }.filter { it.packageName == c.packageName }.map { "${it.packageName}/${it.name}" }
    }.getOrDefault(emptyList())

    private fun enabled(c: Context): List<String> = Settings.Secure.getString(c.contentResolver, KEY).orEmpty().split(':').filter { it.isNotBlank() }

    /** Same service, short or long class name. */
    private fun same(a: String, b: String): Boolean {
        fun full(s: String) = s.substringBefore('/') + "/" + s.substringAfter('/').let { if (it.startsWith(".")) s.substringBefore('/') + it else it }
        return full(a).equals(full(b), ignoreCase = true)
    }

    /** Starts watching the setting (main process, once) and checks it now. */
    fun start(c: Context) {
        val app = c.applicationContext
        if (!watching) {
            watching = true
            runCatching {
                app.contentResolver.registerContentObserver(Settings.Secure.getUriFor(KEY), false, object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) { check(app) }
                })
            }
        }
        check(app)
    }

    /** Remembers the Pulse services that are on, and puts back the remembered ones that were switched off. */
    fun check(c: Context) {
        val app = c.applicationContext
        Thread {
            runCatching {
                val sp = app.getSharedPreferences(PREFS, 0)
                val mine = ours(app)
                val now = enabled(app)
                val onNow = mine.filter { m -> now.any { same(it, m) } }
                // a service whose feature is off (the floating keyboard, BlackOut, the covers, the auto clicker) is not kept: the service janitor switches it off and it must not come back
                val wanted = (sp.getStringSet("wanted", emptySet()).orEmpty() + onNow).filter { w -> mine.any { same(it, w) } && com.umutk.pulse.features.ServiceJanitor.needed(app, w) }.toSet()
                if (wanted != sp.getStringSet("wanted", emptySet())) sp.edit().putStringSet("wanted", wanted).apply()
                if (!on(app)) return@runCatching
                val missing = wanted.filter { w -> now.none { same(it, w) } }
                if (missing.isEmpty()) return@runCatching
                val t = android.os.SystemClock.elapsedRealtime()
                if (t - lastFix < 5_000L) return@runCatching
                lastFix = t
                val list = (now + missing).distinct().joinToString(":")
                val direct = app.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
                    runCatching { Settings.Secure.putString(app.contentResolver, KEY, list); Settings.Secure.putInt(app.contentResolver, "accessibility_enabled", 1); true }.getOrDefault(false)
                if (!direct) {
                    if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
                    if (Privilege.mode != Privilege.Mode.None) {
                        Privilege.run("settings put secure $KEY '$list'; settings put secure accessibility_enabled 1")
                        // from now on without root: Pulse gives itself the secure-settings permission once
                        com.umutk.pulse.features.A11yRepair.selfGrant(app)
                    }
                }
            }
        }.start()
    }

    /** The person switched a service off on purpose from Pulse: it is no longer put back. */
    fun forget(c: Context, cls: String) {
        val sp = c.getSharedPreferences(PREFS, 0)
        sp.edit().putStringSet("wanted", sp.getStringSet("wanted", emptySet()).orEmpty().filterNot { it.endsWith(cls) }.toSet()).apply()
    }
}
