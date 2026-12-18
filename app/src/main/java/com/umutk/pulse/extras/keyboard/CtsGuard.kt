package com.umutk.pulse.extras.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.umutk.pulse.extras.blackout.Privilege

/**
 * "Block Circle to Search": while the keyboard is up, the phone's "hold the home bar to search" settings are turned off (with root or Shizuku,
 * the only way: the keyboard cannot take that touch from the system), and put back as they were when the keyboard goes. Holding the Win key of the
 * keyboard's extra row opens Circle to Search on purpose (the settings are put back for a moment and a long press of Home is sent).
 * Without root or Shizuku nothing is changed (the keys still keep clear of the home bar).
 */
object CtsGuard {
    /** Every job of this guard runs in its own thread; whatever goes wrong there (a setting Android refuses, root going away) never ends the app. */
    private fun thread(name: String, block: () -> Unit): Thread = kotlin.concurrent.thread(name = name) { try { block() } catch (_: Throwable) {} }

    // Pixel (Android 14+), the older "long press home" one, Samsung's
    private val KEYS = listOf("search_press_hold_nav_handle_enabled", "search_long_press_home_enabled", "assist_long_press_home_enabled", "touch_and_hold_to_search", "assist_touch_gesture_enabled")
    private const val PREFS = "pulse_cts_guard"
    private const val BACKUP = "restore_values"
    private val lock = Any()
    @Volatile private var blockRequested = false
    private var saved: Map<String, String>? = null
    private val main = Handler(Looper.getMainLooper())

    private fun preferences(context: Context): android.content.SharedPreferences {
        app = context.applicationContext
        @Suppress("DEPRECATION") val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS)
        return sp
    }
    @Volatile private var app: Context? = null

    /** The permission to change secure settings (given once by adb, the same one as the freeform windows): the settings change without root or Shizuku. */
    private fun granted(): Boolean = app?.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /**
     * Runs [script] with root or Shizuku; without either but with the permission, its "settings get / put secure" parts are done by Pulse itself
     * (the long press of Home that opens Circle to Search on purpose still needs root or Shizuku).
     */
    private fun sh(script: String): Privilege.Out {
        if (Privilege.mode != Privilege.Mode.None || !granted()) return Privilege.run(script)
        val cr = app?.contentResolver ?: return Privilege.run(script)
        val out = StringBuilder()
        for (part in script.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
            val w = part.split(Regex("\\s+"))
            when {
                w.size == 4 && w[0] == "settings" && w[1] == "get" && w[2] == "secure" -> out.append(runCatching { android.provider.Settings.Secure.getString(cr, w[3]) }.getOrNull() ?: "null").append('\n')  // Android 12+ refuses hidden keys to apps: "null", never a crash
                w.size == 5 && w[0] == "settings" && w[1] == "put" && w[2] == "secure" -> runCatching { android.provider.Settings.Secure.putString(cr, w[3], w[4]) }
                else -> return Privilege.run(script)
            }
        }
        return Privilege.Out(0, out.toString().trim())
    }

    private fun ready(): Boolean {
        if (Privilege.mode == Privilege.Mode.None && !granted()) Privilege.detect()
        return Privilege.mode != Privilege.Mode.None || granted()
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
                val now = KEYS.associateWith { sh("settings get secure $it").text.trim() }.filterValues { it == "1" }
                if (!blockRequested || now.isEmpty()) return@synchronized
                // the settings seen on: only these are ever turned on again by ensureOnLocked (never one the phone had off, like "hold Home for the assistant")
                val known = preferences(context).getStringSet("known_on", emptySet()).orEmpty()
                if (!known.containsAll(now.keys)) preferences(context).edit().putStringSet("known_on", known + now.keys).apply()
                if (!preferences(context).edit().putString(BACKUP, now.entries.joinToString("\n") { "${it.key}=${it.value}" }).commit()) return@synchronized
                saved = now
                sh(now.keys.joinToString("; ") { "settings put secure $it 0" })
                if (!blockRequested) restoreLocked(context)
            }
        }
    }

    /** The keyboard went away: the settings come back as they were (tried again a few times: root or Shizuku can answer late, and a failed try left the phone's search off). */
    fun restore(context: Context) {
        // a Windows look of the launcher is still on screen: its taskbar keeps the hold off (it puts the settings back itself when it goes)
        if (com.umutk.pulse.extras.cts.LauncherCtsGate.blocked(context)) return
        blockRequested = false
        thread(name = "cts-restore") {
            for (i in 0 until 4) {
                if (blockRequested) return@thread
                if (synchronized(lock) { restoreLocked(context) && ensureOnLocked(context) }) return@thread
                Thread.sleep(700L * (i + 1))
                Privilege.detect()
            }
        }
    }

    /** Something is still kept to be put back (the keyboard was closed while the values were off, or the app was stopped). */
    fun pending(context: Context) = preferences(context).contains(BACKUP)

    /**
     * "Block" switched off by hand: whatever is kept goes back, and the phone's own hold-to-search that is still off is turned on again
     * (an older version could lose its note and leave it off for good). Not while Pulse's own Circle to Search holds the home bar (it turned them off on purpose).
     */
    fun repair(context: Context) {
        blockRequested = false
        thread(name = "cts-repair") {
            synchronized(lock) {
                if (!ready()) return@synchronized
                restoreLocked(context)
                if (com.umutk.pulse.extras.cts.CtsSystem.ownsHold(context)) return@synchronized
                val off = KEYS.filter { sh("settings get secure $it").text.trim() == "0" }
                if (off.isNotEmpty()) sh(off.joinToString("; ") { "settings put secure $it 1" })
                saved = null
                preferences(context).edit().remove(BACKUP).commit()
            }
        }
    }

    /**
     * With the keyboard gone, the phone's own hold-to-search is on again: a lost note or a race (block and restore crossing) left it off, and then Circle to Search
     * was blocked everywhere, not only over the keyboard. Not while Pulse's own Circle to Search holds the home bar.
     */
    private fun ensureOnLocked(context: Context): Boolean {
        if (blockRequested || !ready()) return true
        if (com.umutk.pulse.extras.cts.CtsSystem.ownsHold(context)) return true
        val known = preferences(context).getStringSet("known_on", emptySet()).orEmpty()
        val off = KEYS.filter { it in known && sh("settings get secure $it").text.trim() == "0" }
        if (off.isNotEmpty() && !blockRequested) sh(off.joinToString("; ") { "settings put secure $it 1" })
        return true
    }

    private fun restoreLocked(context: Context): Boolean {
        val s = saved ?: readBackup(context) ?: return true
        if (!ready()) return false
        sh(s.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
        if (s.all { (key, value) -> sh("settings get secure $key").text.trim().let { it == value || it != "0" } }) {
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
                    sh(current.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
                    if (current.any { (key, value) -> sh("settings get secure $key").text.trim() != value }) {
                        failed = true
                        return@synchronized null
                    }
                }
                val trigger = sh("input keyevent --longpress KEYCODE_HOME; echo __PULSE_CTS_EXIT:$?")
                if (!trigger.text.contains("__PULSE_CTS_EXIT:0")) {
                    failed = true
                    return@synchronized null
                }
                current
            }
            if (failed) {
                val backup = synchronized(lock) { saved }
                if (blockRequested && backup != null) {
                    synchronized(lock) { sh(backup.keys.joinToString("; ") { "settings put secure $it 0" }) }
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
                            if (blockRequested && saved != null) sh(s.keys.joinToString("; ") { "settings put secure $it 0" })
                        }
                    }
                } else restore(context)
            }, 4000)
        }
        return true
    }
}
