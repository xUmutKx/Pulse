package com.umutk.pulse.extras.blackout

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings

/**
 * Android's own force dark for the whole phone ("Override force-dark" in Developer options), kept on.
 *
 * Three ways in, the first that works wins:
 *  1. root or Shizuku: `setprop debug.hwui.force_dark true`, then the same "poke" Developer options sends, so running apps re-read the property
 *     at once instead of only when they start again;
 *  2. Android 16 and newer also have "Make more apps dark" (Settings.Secure accessibility_force_invert_color_enabled); it is written through the
 *     shell or, without root, directly when WRITE_SECURE_SETTINGS was granted once over adb;
 *  3. no power at all: the adb lines to copy.
 *
 * Some phones (MIUI, ColorOS, One UI builds, Android Go) put debug.hwui.force_dark back after a while, on screen off or on a restart.
 * [keep] compares and sets it again; the accessibility watcher calls it on app switches (at most once a minute) and the boot receiver after a restart.
 */
object SysForceDark {
    const val PROP = "debug.hwui.force_dark"
    const val INVERT = "accessibility_force_invert_color_enabled"
    /** IBinder.SYSPROPS_TRANSACTION ('_SPR'): every process re-reads its system properties, as Developer options does after a change. */
    private const val POKE = "for s in \$(service list 2>/dev/null | sed -n 's/^[0-9]*[[:space:]]*\\([^:]*\\):.*/\\1/p'); do service call \$s 1599295570 >/dev/null 2>&1; done"
    /** Only the activity manager: cheaper, enough for apps (each app's renderer listens to it). */
    private const val POKE_AM = "service call activity 1599295570 >/dev/null 2>&1"

    val supported: Boolean get() = Build.VERSION.SDK_INT >= 29
    val hasInvert: Boolean get() = Build.VERSION.SDK_INT >= 36

    fun wanted(sp: SharedPreferences) = sp.getBoolean("fdsys_on", false)
    fun wantedInvert(sp: SharedPreferences) = sp.getBoolean("fdsys_inv", false)

    /** The property as Android has it now ("" when not set). Needs root or Shizuku. */
    fun read(): String = Privilege.run("getprop $PROP").text.trim()

    /** True when Pulse itself may write Settings.Secure (granted over adb, or by Shizuku once). */
    fun canWriteSecure(c: Context): Boolean =
        c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Lets Pulse write Settings.Secure from now on (needs root or Shizuku once). */
    fun grantSecure(c: Context): Privilege.Out = Privilege.run("pm grant ${c.packageName} android.permission.WRITE_SECURE_SETTINGS")

    /**
     * Sets force dark on or off and reads it back. Returns the read-back and whether it took.
     * [deep] pokes every service, not only the activity manager (after a restart or when an app kept the old value).
     */
    fun apply(c: Context?, on: Boolean, deep: Boolean = false): Pair<String, Boolean> {
        val v = if (on) "true" else "false"
        val power = Privilege.mode != Privilege.Mode.None
        var now = ""
        if (power) {
            val out = Privilege.run("setprop $PROP $v; ${if (deep) POKE else POKE_AM}; getprop $PROP")
            now = out.text.lines().lastOrNull { it.isNotBlank() }?.trim().orEmpty()
            if (now != v) { // a second try: some phones refuse the first setprop right after boot
                now = Privilege.run("setprop $PROP $v; $POKE_AM; getprop $PROP").text.lines().lastOrNull { it.isNotBlank() }?.trim().orEmpty()
            }
        }
        return now to (now == v)
    }

    /** Android 16's "Make more apps dark" switch: through the shell, or Pulse's own WRITE_SECURE_SETTINGS. True when it took. */
    fun applyInvert(c: Context, on: Boolean): Boolean {
        if (!hasInvert) return false
        val v = if (on) 1 else 0
        if (canWriteSecure(c)) try { if (Settings.Secure.putInt(c.contentResolver, INVERT, v)) return readInvert(c) == on } catch (_: Throwable) { }
        if (Privilege.mode == Privilege.Mode.None) return false
        Privilege.run("settings put secure $INVERT $v")
        return readInvert(c) == on
    }

    fun readInvert(c: Context): Boolean = try { Settings.Secure.getInt(c.contentResolver, INVERT, 0) == 1 } catch (_: Throwable) { false }

    @Volatile private var lastKeep = 0L

    /**
     * Puts force dark back when the phone reset it. Cheap when nothing changed (one getprop). [force] skips the once-a-minute limit.
     * Call off the main thread.
     */
    fun keep(c: Context, sp: SharedPreferences, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastKeep < 60_000) return
        lastKeep = now
        try {
            if (wanted(sp) && supported && Privilege.mode != Privilege.Mode.None && read() != "true") {
                // only the activity manager is poked here: poking every service on an app switch made all open apps redraw (a black flash) and lagged
                apply(c, true, deep = false)
                sp.edit().putInt("fdsys_resets", sp.getInt("fdsys_resets", 0) + 1).apply()
            }
            if (wantedInvert(sp) && hasInvert && !readInvert(c)) applyInvert(c, true)
        } catch (_: Throwable) { }
    }

    /** The lines to type on a computer when there is no root and no Shizuku. */
    fun adbLines(c: Context, on: Boolean): String = buildString {
        appendLine("adb shell setprop $PROP ${if (on) "true" else "false"}")
        appendLine("adb shell service call activity 1599295570")
        appendLine("adb shell pm grant ${c.packageName} android.permission.WRITE_SECURE_SETTINGS")
        if (hasInvert) append("adb shell settings put secure $INVERT ${if (on) 1 else 0}")
    }.trim()
}
