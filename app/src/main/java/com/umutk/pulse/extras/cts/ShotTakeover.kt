package com.umutk.pulse.extras.cts

import android.content.Context
import com.umutk.pulse.Shell
import com.umutk.pulse.tr

/**
 * Pulse's screenshot toolbar in place of Samsung's (root), reversible like the file-picker take-over.
 *
 * Nothing of the phone is removed or turned off: Samsung's own capture keeps taking and saving the picture (keys, palm swipe, the panel),
 * only the switches of its toolbar after a capture are set to off, and Pulse's toolbar (preview, long capture, edit, share, delete, with its
 * capture effect) shows instead. The switches are found on the phone (their names differ between One UI versions), only those that were
 * on or off as plain 1/0 are touched, and their old values are written down, so turning it off puts back exactly what was there.
 */
object ShotTakeover {
    private const val KEY = "shot_takeover"
    private const val SAVED = "shot_takeover_saved"
    /** A setting that switches the toolbar shown after a screenshot. */
    private val NAME = Regex("((screen_?shot|capture).*tool_?bar)|(tool_?bar.*(screen_?shot|capture))", RegexOption.IGNORE_CASE)
    private val SPACES = listOf("system", "secure", "global")

    private fun prefs(c: Context) = c.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    fun on(c: Context): Boolean = prefs(c).getBoolean(KEY, false)

    private fun read(ns: String, k: String) = Shell.runRoot("settings get $ns $k").trim()

    /** The toolbar switches the phone has now: "space|key|value". */
    private fun find(): List<String> = SPACES.flatMap { ns ->
        Shell.runRoot("settings list $ns").lines().mapNotNull { l ->
            val k = l.substringBefore('=').trim()
            val v = l.substringAfter('=', "").trim()
            if (k.isNotEmpty() && k.matches(Regex("[A-Za-z0-9_.]+")) && NAME.containsMatchIn(k) && (v == "0" || v == "1")) "$ns|$k|$v" else null
        }
    }

    private fun restore(list: Collection<String>) {
        if (list.isEmpty()) return
        Shell.runRoot(list.joinToString("; ") { e -> val p = e.split('|'); "settings put ${p[0]} ${p[1]} ${p[2]}" })
    }

    /** Whether it worked, and a line for the user when there is something to say. */
    class Result(val ok: Boolean, val note: String?)

    /** Turns the take-over on or off. Runs root commands: call off the main thread. */
    fun set(c: Context, enable: Boolean): Result {
        if (Shell.root == null) runCatching { Shell.detectRoot() }
        if (Shell.root != true) return Result(false, tr("Needs root", "Root gerekir"))
        val p = prefs(c)
        if (enable) {
            val found = find().filter { it.split('|').getOrNull(2) == "1" }
            if (found.isNotEmpty()) {
                p.edit().putStringSet(SAVED, found.toSet()).apply()
                Shell.runRoot(found.joinToString("; ") { e -> val s = e.split('|'); "settings put ${s[0]} ${s[1]} 0" })
                // half done is worse than not done: everything goes back when one of them did not change
                if (found.any { e -> val s = e.split('|'); read(s[0], s[1]) != "0" }) {
                    restore(found); p.edit().remove(SAVED).apply()
                    return Result(false, tr("The phone did not let it change", "Telefon değiştirmeye izin vermedi"))
                }
            }
            p.edit().putBoolean(KEY, true).putBoolean(ShotBar.PREF, true).apply()
            // the toolbar lives in Pulse's screenshot service: it is switched on (and kept on) with root
            runCatching { CtsSystem.wantA11y(c) }
            return if (found.isEmpty() && find().none { it.split('|').getOrNull(2) == "0" })
                Result(true, tr("Samsung's toolbar switch was not found: turn off \"Show toolbar after capturing\" in its screenshot settings", "Samsung'un araç çubuğu ayarı bulunamadı: ekran görüntüsü ayarlarında \"Yakaladıktan sonra araç çubuğunu göster\"i kapat"))
            else Result(true, null)
        }
        restore(p.getStringSet(SAVED, emptySet()).orEmpty())
        p.edit().putBoolean(KEY, false).remove(SAVED).putBoolean(ShotBar.PREF, !ShotBar.samsungCapture(c)).apply()
        return Result(true, null)
    }
}
