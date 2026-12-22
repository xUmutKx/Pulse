package com.umutk.pulse.extras.cts

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.voice.VoiceInteractionSession
import com.umutk.pulse.extras.blackout.Privilege

/**
 * Pulse Circle to Search as the phone's own: holding the home bar (or Home) anywhere opens it.
 *
 * With root or Shizuku, [takeOver] makes Pulse the assistant (the role, the voice-interaction service and the recognizer),
 * switches the phone's own Circle to Search off on the home bar (Pixel, the older long-press-home key, Samsung) so the hold
 * goes to the assistant, keeps the assistant hold on, and turns Pulse's screenshot service on. Every value it changes is kept
 * first; [restore] puts them all back as they were, so nothing is left changed on the phone.
 * Without root or Shizuku the system's own assistant picker is opened instead (the hold then works the same way once Pulse is picked).
 */
object CtsSystem {
    private const val PREFS = "pulse_cts_system"
    private const val BACKUP = "backup"
    private const val ROLE = "android.app.role.ASSISTANT"

    /** The phone's search-on-hold settings (switched off) and the assistant-on-hold ones (switched on). */
    private val SEARCH_KEYS = listOf("search_press_hold_nav_handle_enabled", "search_long_press_home_enabled", "touch_and_hold_to_search")
    private val ASSIST_KEYS = listOf("assist_long_press_home_enabled", "assist_touch_gesture_enabled")
    private val OWN_KEYS = listOf("assistant", "voice_interaction_service", "voice_recognition_service", "enabled_accessibility_services", "accessibility_enabled")

    private fun voice(c: Context) = ComponentName(c, CircleToSearchVoiceService::class.java).flattenToString()
    private fun recognizer(c: Context) = ComponentName(c, CircleToSearchRecognitionService::class.java).flattenToString()
    private fun a11y(c: Context) = ComponentName(c, CircleToSearchAccessibilityService::class.java).flattenToString()

    fun privileged(): Boolean {
        if (Privilege.mode == Privilege.Mode.None) Privilege.detect()
        return Privilege.mode != Privilege.Mode.None
    }

    /** Pulse is the phone's assistant now (the hold of the home bar comes here). */
    fun isAssistant(c: Context): Boolean = runCatching { Settings.Secure.getString(c.contentResolver, "voice_interaction_service") }.getOrNull() == voice(c)

    fun isA11yOn(c: Context): Boolean =
        Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':').any { it.equals(a11y(c), true) }

    /** The phone's speech engine while Pulse is the assistant: Samsung's where there is one (every app's voice typing goes there), else Pulse's own, which hands the work on. */
    private fun listener(c: Context): String = com.umutk.pulse.extras.keyboard.SpeechEngines.samsungEngine(c)?.flattenToString() ?: recognizer(c)

    /** Something was changed by [takeOver] and is still kept to be put back. */
    fun takenOver(c: Context): Boolean = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(BACKUP)

    private fun get(key: String): String = Privilege.run("settings get secure $key").text.trim().lineSequence().lastOrNull().orEmpty()

    /** Root / Shizuku: Pulse takes the hold of the home bar. Returns false without root or Shizuku (or when a command was refused). Call off the main thread. */
    fun takeOver(c: Context): Boolean {
        if (!privileged()) return false
        val sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit().remove("restored").apply()
        // the values as they were before the first take-over are kept; a second take-over does not overwrite them with Pulse's own
        if (!sp.contains(BACKUP)) {
            val keep = (SEARCH_KEYS + ASSIST_KEYS + OWN_KEYS).associateWith { get(it) }
            val roleHolder = Privilege.run("cmd role get-role-holders $ROLE").text.trim().lineSequence().firstOrNull { '.' in it && ' ' !in it }.orEmpty()
            val text = keep.entries.joinToString("\n") { "${it.key}=${it.value}" } + "\n__role=$roleHolder"
            if (!sp.edit().putString(BACKUP, text).commit()) return false
        }
        val pkg = c.packageName
        val services = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(':').filter { it.isNotBlank() && !it.equals(a11y(c), true) } + a11y(c)
        val script = buildList {
            add("cmd role add-role-holder $ROLE $pkg 0 2>/dev/null || cmd role add-role-holder --user 0 $ROLE $pkg")
            add("settings put secure voice_interaction_service ${voice(c)}")
            add("settings put secure assistant ${voice(c)}")
            add("settings put secure voice_recognition_service '${listener(c)}'")
            SEARCH_KEYS.forEach { add("settings put secure $it 0") }
            ASSIST_KEYS.forEach { add("settings put secure $it 1") }
            add("settings put secure enabled_accessibility_services '${services.joinToString(":")}'")
            add("settings put secure accessibility_enabled 1")
        }.joinToString("; ")
        Privilege.run(script)
        return isAssistant(c)
    }

    /** Everything [takeOver] changed goes back to how it was. Call off the main thread. */
    fun restore(c: Context): Boolean {
        val sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val text = sp.getString(BACKUP, null) ?: return true
        if (!privileged()) return false
        val kept = text.lineSequence().mapNotNull { l -> l.substringBefore('=', "").takeIf { it.isNotEmpty() }?.let { it to l.substringAfter('=') } }.toMap()
        val pkg = c.packageName
        val script = buildList {
            add("cmd role remove-role-holder $ROLE $pkg 0 2>/dev/null || cmd role remove-role-holder --user 0 $ROLE $pkg")
            kept["__role"]?.takeIf { it.isNotBlank() && it != pkg }?.let { add("cmd role add-role-holder $ROLE $it 0 2>/dev/null || cmd role add-role-holder --user 0 $ROLE $it") }
            // the accessibility list is not put back as it was (that turned off services switched on since, like the one the launcher's swipe down uses):
            // only Pulse's screenshot service leaves it, when it was not on before
            val before = kept["enabled_accessibility_services"].orEmpty().split(':')
            if (before.none { it.equals(a11y(c), true) }) {
                val now = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(':').filter { it.isNotBlank() && !it.equals(a11y(c), true) }
                add(if (now.isEmpty()) "settings delete secure enabled_accessibility_services" else "settings put secure enabled_accessibility_services '${now.joinToString(":")}'")
            }
            kept.filterKeys { it != "__role" && it != "enabled_accessibility_services" && it != "accessibility_enabled" }.forEach { (k, v) ->
                // "null": the setting did not exist before, so it is taken away again
                add(if (v.isBlank() || v == "null") "settings delete secure $k" else "settings put secure $k '${v.replace("'", "")}'")
            }
        }.joinToString("; ")
        Privilege.run(script)
        sp.edit().remove(BACKUP).putBoolean("restored", true).commit()
        return true
    }

    /** Pulse holds the home bar: taken over with root / Shizuku, or picked as the assistant by hand. */
    fun ownsHold(c: Context): Boolean = takenOver(c) || isAssistant(c)

    /**
     * Pulse is the assistant: the hold of the navigation bar must come to it everywhere, with or without the keyboard. Something that put the phone's own
     * search-on-hold back on (a keyboard guard, an update of the phone's search app) is switched off again and the assistant hold kept on. Root / Shizuku only;
     * call off the main thread.
     */
    @Volatile private var lastHold = 0L

    fun ensureHold(c: Context, force: Boolean = false) {
        // opening Circle to Search itself means the hold is wanted: an earlier "Put the phone back" no longer stops the take-over
        if (force) { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("restored").apply(); lastHold = 0L }
        ensureA11y(c)
        // checked at most once a minute (the keyboard and the service ask often)
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastHold < 60_000L) return
        lastHold = now
        if (!privileged()) return
        // root / Shizuku and Pulse is not the assistant (the phone was reset, an update put its own search back, or the first take-over never ran): it is taken again,
        // unless the person put the phone back by hand ("Put the phone back")
        if (!isAssistant(c)) { if (!c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("restored", false)) takeOver(c); return }
        val pkg = c.packageName
        val holder = Privilege.run("cmd role get-role-holders $ROLE").text
        val fix = buildList {
            // the assistant role went to another app (the hold then opens that one) while the settings still name Pulse
            if (!holder.contains(pkg)) add("cmd role add-role-holder $ROLE $pkg 0 2>/dev/null || cmd role add-role-holder --user 0 $ROLE $pkg")
            if (get("assistant") != voice(c)) add("settings put secure assistant ${voice(c)}")
            val ears = listener(c)
            if (get("voice_recognition_service") != ears) add("settings put secure voice_recognition_service '$ears'")
            SEARCH_KEYS.forEach { k -> if (get(k) == "1") add("settings put secure $k 0") }
            ASSIST_KEYS.forEach { k -> if (get(k) == "0") add("settings put secure $k 1") }
        }
        if (fix.isNotEmpty()) Privilege.run(fix.joinToString("; "))
        fallbacks(c)
    }

    /**
     * Ways in besides the home-bar hold (Samsung's own hold can still win): the accessibility shortcut (both volume keys held) goes to
     * Pulse's service, which opens the search instead of switching itself off, and the hold keys are also set where some phones keep them
     * (the global table). Only where nothing else was chosen; root / Shizuku.
     */
    private fun fallbacks(c: Context) {
        val cmds = buildList {
            val sc = get("accessibility_shortcut_target_service")
            if (sc.isEmpty() || sc == "null") {
                add("settings put secure accessibility_shortcut_target_service ${a11y(c)}")
                add("settings put secure accessibility_shortcut_dialog_shown 1")
            }
            (SEARCH_KEYS).forEach { k -> if (Privilege.run("settings get global $k").text.trim() == "1") add("settings put global $k 0") }
            ASSIST_KEYS.forEach { k -> if (Privilege.run("settings get global $k").text.trim() == "0") add("settings put global $k 1") }
        }
        if (cmds.isNotEmpty()) Privilege.run(cmds.joinToString("; "))
    }

    /**
     * Pulse's screenshot service was switched on once (by hand or by the take-over): when the phone turns it off again (a crash, a battery saver, an update),
     * it is put back with root / Shizuku, without asking. At most once a minute; call off the main thread.
     */
    @Volatile private var lastA11y = 0L
    fun ensureA11y(c: Context) {
        val sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (isA11yOn(c)) { if (!sp.getBoolean("a11y_wanted", false)) sp.edit().putBoolean("a11y_wanted", true).apply(); return }
        if (!sp.getBoolean("a11y_wanted", false) && !takenOver(c)) return
        if (sp.getBoolean("restored", false)) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastA11y < 60_000L) return
        lastA11y = now
        if (!privileged()) return
        val id = a11y(c)
        Privilege.run("ID='$id'; CUR=\"\$(settings get secure enabled_accessibility_services)\"; " +
            "case \":\$CUR:\" in *\":\$ID:\"*) ;; null|\"\") settings put secure enabled_accessibility_services \"\$ID\" ;; " +
            "*) settings put secure enabled_accessibility_services \"\$CUR:\$ID\" ;; esac; settings put secure accessibility_enabled 1")
    }

    /** Pulse's screenshot service is wanted from now on (the screenshot take-over): switched on now and put back when the phone turns it off. */
    fun wantA11y(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("a11y_wanted", true).apply()
        if (isA11yOn(c) || !privileged()) return
        val id = a11y(c)
        Privilege.run("ID='$id'; CUR=\"\$(settings get secure enabled_accessibility_services)\"; " +
            "case \":\$CUR:\" in *\":\$ID:\"*) ;; null|\"\") settings put secure enabled_accessibility_services \"\$ID\" ;; " +
            "*) settings put secure enabled_accessibility_services \"\$CUR:\$ID\" ;; esac; settings put secure accessibility_enabled 1")
    }

    /** Without root: the system's own "Digital assistant app" picker, where Pulse can be chosen. */
    fun openAssistantPicker(c: Context) {
        val tries = listOf(
            Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
            Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (i in tries) if (runCatching { c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    }

    fun openA11ySettings(c: Context) {
        com.umutk.pulse.features.A11yRepair.enableOrOpen(c, "com.umutk.pulse.extras.cts.CircleToSearchAccessibilityService")
    }

    /**
     * Opens Pulse's Circle to Search now (the keyboard's key, a shortcut, a tile): through the screenshot service when it is on,
     * else through the assistant session when Pulse is the assistant. False when neither is set up.
     */
    fun open(c: Context, force: Boolean = false): Boolean {
        CircleToSearchAccessibilityService.instance?.let { CircleToSearchAccessibilityService.triggerCapture(); return true }
        CircleToSearchVoiceService.instance?.let { v ->
            if (runCatching { v.showSession(Bundle().apply { if (force) putBoolean(LauncherCtsGate.FORCE, true) }, VoiceInteractionSession.SHOW_WITH_SCREENSHOT or VoiceInteractionSession.SHOW_WITH_ASSIST) }.isSuccess) return true
        }
        return false
    }
}
