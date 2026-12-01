package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.umutk.pulse.extras.blackout.Privilege
import kotlin.concurrent.thread

/**
 * "Block Circle to Search": while the keyboard is up, the phone's "hold the home bar to search" settings are turned off (with root or Shizuku,
 * the only way: the keyboard cannot take that touch from the system), and put back as they were when the keyboard goes. Holding the Win key of the
 * keyboard's extra row opens Circle to Search on purpose (the settings are put back for a moment and a long press of Home is sent).
 * Without root or Shizuku nothing is changed (the keys still keep clear of the home bar).
 */
object CtsGuard {
    // Pixel (Android 14+), the older "long press home" one, Samsung's
    private val KEYS = listOf("search_press_hold_nav_handle_enabled", "search_long_press_home_enabled", "assist_long_press_home_enabled", "touch_and_hold_to_search")
    private const val PREFS = "pulse_cts_guard"
    private const val BACKUP = "restore_values"
    private val lock = Any()
    @Volatile private var blockRequested = false
    private var saved: Map<String, String>? = null
    private val main = Handler(Looper.getMainLooper())

    private fun preferences(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ready(): Boolean {
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        return Privilege.mode != Privilege.Mode.None
    }

    private fun readBackup(context: Context): Map<String, String>? =
        preferences(context).getString(BACKUP, null)?.lineSequence()?.mapNotNull { line ->
            val key = line.substringBefore('=', "")
            val value = line.substringAfter('=', "")
            if (key in KEYS && value.isNotBlank()) key to value else null
        }?.toMap()?.takeIf { it.isNotEmpty() }

    /** The keyboard came up: the settings that are on are turned off, their values kept. */
    fun block(context: Context) {
        blockRequested = true
        thread(name = "cts-block") {
            synchronized(lock) {
                if (!blockRequested || !ready()) return@synchronized
                if (saved == null) saved = readBackup(context)
                if (saved != null && !restoreLocked(context)) return@synchronized
                val now = KEYS.associateWith { Privilege.run("settings get secure $it").text.trim() }.filterValues { it == "1" }
                if (!blockRequested || now.isEmpty()) return@synchronized
                if (!preferences(context).edit().putString(BACKUP, now.entries.joinToString("\n") { "${it.key}=${it.value}" }).commit()) return@synchronized
                saved = now
                Privilege.run(now.keys.joinToString("; ") { "settings put secure $it 0" })
                if (!blockRequested) restoreLocked(context)
            }
        }
    }

    /** The keyboard went away: the settings come back as they were. */
    fun restore(context: Context) {
        blockRequested = false
        thread(name = "cts-restore") {
            synchronized(lock) { restoreLocked(context) }
        }
    }

    private fun restoreLocked(context: Context): Boolean {
        val s = saved ?: readBackup(context) ?: return true
        if (!ready()) return false
        Privilege.run(s.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
        if (s.all { (key, value) -> Privilege.run("settings get secure $key").text.trim() == value }) {
            saved = null
            preferences(context).edit().remove(BACKUP).commit()
            return true
        }
        saved = s
        return false
    }

    /** Opens the system search gesture after restoring its secure settings for the gesture. */
    fun openNow(context: Context, keyboardUp: () -> Boolean): Boolean {
        if (!ready()) return false
        thread(name = "cts-open") {
            var failed = false
            val s = synchronized(lock) {
                if (saved == null) saved = readBackup(context)
                val current = saved
                if (current != null) {
                    Privilege.run(current.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
                    if (current.any { (key, value) -> Privilege.run("settings get secure $key").text.trim() != value }) {
                        failed = true
                        return@synchronized null
                    }
                }
                val trigger = Privilege.run("input keyevent --longpress KEYCODE_HOME; echo __PULSE_CTS_EXIT:$?")
                if (!trigger.text.contains("__PULSE_CTS_EXIT:0")) {
                    failed = true
                    return@synchronized null
                }
                current
            }
            if (failed) {
                val backup = synchronized(lock) { saved }
                if (blockRequested && backup != null) {
                    synchronized(lock) { Privilege.run(backup.keys.joinToString("; ") { "settings put secure $it 0" }) }
                }
                main.post {
                    android.widget.Toast.makeText(
                        context,
                        com.umutk.pulse.tr("Could not trigger system Circle to Search. Check root/Shizuku permission and Android gesture settings.", "Sistem Circle to Search başlatılamadı. Root/Shizuku iznini ve Android hareket ayarlarını kontrol edin."),
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
                return@thread
            }
            if (s != null) main.postDelayed({
                if (keyboardUp()) {
                    thread(name = "cts-reblock") {
                        synchronized(lock) {
                            if (blockRequested && saved != null) Privilege.run(s.keys.joinToString("; ") { "settings put secure $it 0" })
                        }
                    }
                } else restore(context)
            }, 4000)
        }
        return true
    }
}
