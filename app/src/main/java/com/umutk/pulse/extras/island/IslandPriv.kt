/*
 * The island's root / Shizuku features, after the Shizuku features of Expressive Cutout by Evan Koehler (github.com/EvanKoe/expressive-cutout, GPL-3.0):
 * privacy dots for the camera, the microphone and the location, and the status bar's icons, clock and pop-ups taken away while the island shows them.
 * Rewritten for Pulse: the same commands run through Shizuku's shell or through root (one su session kept open, so the root manager does not
 * pop up a note for every look).
 */
package com.umutk.pulse.extras.island

import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.umutk.pulse.BuildConfig
import com.umutk.pulse.Shell
import java.io.BufferedReader
import java.io.Writer
import java.util.concurrent.Executors

internal object IslandPriv {
    private val bg = Executors.newSingleThreadExecutor { r -> Thread(r, "island-priv").apply { isDaemon = true } }

    // ---- running a command with power ------------------------------------------------------------------------------------------------------------
    private var su: Process? = null
    private var suIn: Writer? = null
    private var suOut: BufferedReader? = null

    /** What runs the commands now: "shizuku", "root" or "" (neither). Read on a background thread. */
    @Volatile var via = ""; private set

    private fun closeSu() { runCatching { suIn?.close() }; runCatching { su?.destroy() }; su = null; suIn = null; suOut = null }

    /** One command through Shizuku (as set, or when it is there) or through the open root session; null when neither works. Blocks: call off the main thread. */
    @Synchronized fun exec(cmd: String): String? {
        if (!BuildConfig.ROOT_ALLOWED) { via = ""; return null }
        val prefer = IslandPrefs.priv
        if (prefer != "root" && Shell.shizukuOk()) { via = "shizuku"; return Shell.run(cmd) }
        if (prefer == "shizuku") { via = ""; return null }
        return try {
            if (su?.let { runCatching { it.exitValue(); true }.getOrDefault(false) } != false) {
                closeSu()
                val p = ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
                su = p; suIn = p.outputStream.bufferedWriter(); suOut = p.inputStream.bufferedReader()
            }
            val mark = "__ISLAND_" + System.nanoTime()
            suIn!!.apply { write(cmd); write("\necho $mark\n"); flush() }
            val sb = StringBuilder()
            while (true) {
                val l = suOut!!.readLine() ?: run { closeSu(); via = ""; return null }
                if (l == mark) break
                sb.append(l).append('\n')
            }
            via = "root"; sb.toString()
        } catch (e: Exception) { closeSu(); via = ""; null }
    }

    /** Checks what is there (off the main thread) and hands the answer back on it. */
    fun check(done: (String) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        bg.execute { val r = exec("id")?.let { if (it.contains("uid=0") || via == "shizuku") via else "" } ?: ""; main.post { done(r) } }
    }

    // ---- the status bar ---------------------------------------------------------------------------------------------------------------------------
    @Volatile private var lastBar: String? = null

    /** Takes the status bar's parts away (as set) or gives them all back. */
    fun statusBar(hide: Boolean) {
        val parts = ArrayList<String>()
        if (hide) {
            if (IslandPrefs.sbIcons) parts.add("notification-icons")
            if (IslandPrefs.sbInfo) parts.add("system-icons")
            if (IslandPrefs.sbClock) parts.add("clock")
            if (IslandPrefs.sbAlerts) parts.add("notification-alerts")
        }
        val cmd = ("cmd statusbar send-disable-flag " + parts.joinToString(" ")).trim()
        if (cmd == lastBar) return
        // nothing was taken away and nothing is to be: no command (and no root prompt) at all
        if (lastBar == null && parts.isEmpty()) return
        lastBar = cmd
        if (Build.VERSION.SDK_INT >= 29) bg.execute { exec(cmd) }
    }

    /** Gives the status bar back whatever was set (the island stops). */
    fun restoreBar() { if (lastBar != null && lastBar != "cmd statusbar send-disable-flag") { lastBar = "cmd statusbar send-disable-flag"; bg.execute { exec("cmd statusbar send-disable-flag") } } else lastBar = null }

    // ---- privacy dots -----------------------------------------------------------------------------------------------------------------------------
    private var camCb: CameraManager.AvailabilityCallback? = null
    private var micCb: AudioManager.AudioRecordingCallback? = null
    private val camsBusy = HashSet<String>()
    @Volatile private var cam = false
    @Volatile private var mic = false
    @Volatile private var loc = false
    private var onChange: (Int) -> Unit = {}
    private val main = Handler(Looper.getMainLooper())
    private var self = ""
    private val locPoll = object : Runnable {
        override fun run() {
            if (!IslandPrefs.dots || !IslandPrefs.dotLoc) { if (loc) { loc = false; push() }; return }
            bg.execute { val now = locationInUse(); main.post { if (now != loc) { loc = now; push() } } }
            main.postDelayed(this, 3000)
        }
    }

    private fun push() = onChange((if (cam && IslandPrefs.dotCam) 1 else 0) or (if (mic && IslandPrefs.dotMic) 2 else 0) or (if (loc && IslandPrefs.dotLoc) 4 else 0))

    /** Starts watching the camera, the microphone (no power needed) and the location (root or Shizuku), and reports the dots to [cb]. */
    fun watch(c: Context, cb: (Int) -> Unit) {
        stop(c)
        if (!IslandPrefs.dots) { cb(0); return }
        onChange = cb; self = c.packageName
        runCatching {
            val cm = c.getSystemService(CameraManager::class.java)
            val k = object : CameraManager.AvailabilityCallback() {
                override fun onCameraUnavailable(id: String) { camsBusy.add(id); cam = camsBusy.isNotEmpty(); push() }
                override fun onCameraAvailable(id: String) { camsBusy.remove(id); cam = camsBusy.isNotEmpty(); push() }
            }
            camCb = k; cm.registerAvailabilityCallback(k, main)
        }
        if (Build.VERSION.SDK_INT >= 24) runCatching {
            val am = c.getSystemService(AudioManager::class.java)
            val k = object : AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) { mic = !configs.isNullOrEmpty(); push() }
            }
            micCb = k; am.registerAudioRecordingCallback(k, main)
            mic = am.activeRecordingConfigurations.isNotEmpty()
        }
        main.post(locPoll)
        push()
    }

    fun stop(c: Context) {
        main.removeCallbacks(locPoll)
        camCb?.let { k -> runCatching { c.getSystemService(CameraManager::class.java).unregisterAvailabilityCallback(k) } }; camCb = null
        if (Build.VERSION.SDK_INT >= 24) micCb?.let { k -> runCatching { c.getSystemService(AudioManager::class.java).unregisterAudioRecordingCallback(k) } }; micCb = null
        camsBusy.clear(); cam = false; mic = false; loc = false
    }

    /** Whether an app other than the system's own reads the location now (the app ops it holds open, as the system's own dot reads them). */
    private fun locationInUse(): Boolean {
        val out = exec("dumpsys appops --op 1; dumpsys appops --op 0") ?: return false
        var pkg = ""
        for (raw in out.lineSequence()) {
            val l = raw.trim()
            if (l.startsWith("Package ")) pkg = l.removePrefix("Package ").removeSuffix(":").trim()
            else if ((l.startsWith("Running start") || l.contains("running=true", ignoreCase = true)) && pkg.isNotEmpty() && pkg != "android" && pkg != self && pkg != "com.android.systemui") return true
        }
        return false
    }
}
