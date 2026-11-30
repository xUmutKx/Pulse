package com.umutk.pulse.extras.keyboard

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
    @Volatile private var saved: Map<String, String>? = null
    private val main = Handler(Looper.getMainLooper())

    private fun ready(): Boolean {
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        return Privilege.mode != Privilege.Mode.None
    }

    /** The keyboard came up: the settings that are on are turned off, their values kept. */
    fun block() = thread(name = "cts-block") {
        if (saved != null || !ready()) return@thread
        val now = KEYS.associateWith { Privilege.run("settings get secure $it").text.trim() }.filterValues { it == "1" }
        if (now.isEmpty()) return@thread
        saved = now
        Privilege.run(now.keys.joinToString("; ") { "settings put secure $it 0" })
    }

    /** The keyboard went away: the settings come back as they were. */
    fun restore() = thread(name = "cts-restore") {
        val s = saved ?: return@thread
        saved = null
        Privilege.run(s.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
    }

    /** The Win key held: Circle to Search opens (the settings back on, a long press of Home), then it is blocked again while the keyboard is still up. */
    fun openNow(keyboardUp: () -> Boolean) = thread(name = "cts-open") {
        if (!ready()) return@thread
        val s = saved
        if (s != null) Privilege.run(s.entries.joinToString("; ") { "settings put secure ${it.key} ${it.value}" })
        Privilege.run("input keyevent --longpress 3")
        main.postDelayed({ if (s != null && keyboardUp()) thread { if (saved != null) Privilege.run(s.keys.joinToString("; ") { "settings put secure $it 0" }) } }, 4000)
    }
}
