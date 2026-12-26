@file:Suppress("DEPRECATION")
package com.umutk.pulse.extras.keyboard

import com.umutk.pulse.Shell
import java.util.concurrent.Executors

/**
 * Keys of the floating keyboard sent to the app in front as real key presses (WASD in a game, a remote desktop, a PC game streamed to the phone)
 * when no text field has the focus. Android lets only the shell user inject keys, so this goes through Shizuku or root: one shell kept open,
 * one "input keyevent" line per key, in order, off the main thread. Without either the keys go to the keyboard's own box as before.
 */
object KeyInject {
    private val pool = Executors.newSingleThreadExecutor()
    @Volatile private var proc: Process? = null

    /** Shizuku or root is there to send keys with. */
    fun can(): Boolean = com.umutk.pulse.BuildConfig.ROOT_ALLOWED && (Shell.shizukuOk() || Shell.root == true)

    private fun shell(): Process? {
        proc?.let { p -> if (runCatching { p.exitValue(); false }.getOrDefault(true)) return p }
        proc = runCatching {
            if (Shell.shizukuOk()) rikka.shizuku.Shizuku.newProcess(arrayOf("sh"), null, null)
            else ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
        }.getOrNull()
        // nothing reads its output; drain it so the pipe never fills
        proc?.let { p -> Thread { runCatching { val b = ByteArray(512); val i = p.inputStream; while (i.read(b) >= 0) { } } }.apply { isDaemon = true }.start() }
        return proc
    }

    private fun line(cmd: String) = pool.execute {
        runCatching { shell()?.outputStream?.apply { write((cmd + "\n").toByteArray()); flush() } }.onFailure { proc = null }
    }

    /** Android key code of a typed character, or -1 for one sent as text. */
    private fun code(ch: Char): Int = when (ch) {
        in 'a'..'z' -> 29 + (ch - 'a')
        in '0'..'9' -> 7 + (ch - '0')
        ' ' -> 62; '\n' -> 66; ',' -> 55; '.' -> 56; '-' -> 69; '=' -> 70; '[' -> 71; ']' -> 72; '\\' -> 73; ';' -> 74; '\'' -> 75; '/' -> 76; '`' -> 68
        else -> -1
    }

    fun type(s: String) {
        for (ch in s) {
            val k = code(ch)
            when {
                k >= 0 -> line("input keyevent $k")
                ch in 'A'..'Z' -> line("input keyevent --meta META_SHIFT_ON ${29 + (ch - 'A')} 2>/dev/null || input text '${ch}'")
                else -> line("input text '" + ch.toString().replace("'", "'\\''") + "'")
            }
        }
    }
    fun key(code: Int) = line("input keyevent $code")

    // ---- held keys: a key server of our own (app_process as the shell user) that sends the down and the up apart -------------------------------
    /** The app's own APK, the key server's class path (set when the floating keyboard's service starts). */
    @Volatile var apkPath: String? = null
    @Volatile private var srv: Process? = null
    @Volatile private var srvFailed = false
    private val held = java.util.concurrent.ConcurrentHashMap<Int, Boolean>()

    private fun server(): Process? {
        srv?.let { p -> if (runCatching { p.exitValue(); false }.getOrDefault(true)) return p }
        if (srvFailed) return null
        val apk = apkPath ?: return null.also { srvFailed = true }
        srv = runCatching {
            val p = if (Shell.shizukuOk()) rikka.shizuku.Shizuku.newProcess(arrayOf("sh"), null, null) else ProcessBuilder(com.umutk.pulse.Shell.su).redirectErrorStream(true).start()
            p.outputStream.write("CLASSPATH='$apk' exec app_process /system/bin com.umutk.pulse.extras.keyboard.KeyServer\n".toByteArray()); p.outputStream.flush()
            Thread { runCatching { val b = ByteArray(512); val i = p.inputStream; while (i.read(b) >= 0) { } } }.apply { isDaemon = true }.start()
            p
        }.getOrNull()
        if (srv == null) srvFailed = true
        return srv
    }

    /** A key pressed down (and kept down until [up]); without the server the press repeats about 12 times a second while it is held. */
    fun down(code: Int, meta: Int = 0) {
        if (held.put(code, true) == true) return
        pool.execute {
            val ok = runCatching { server()!!.outputStream.apply { write("d $code $meta\n".toByteArray()); flush() } }.isSuccess
            if (!ok) {
                srv = null; srvFailed = true
                Thread { while (held[code] == true) { line("input keyevent $code"); Thread.sleep(85) } }.apply { isDaemon = true }.start()
            }
        }
    }
    fun up(code: Int, meta: Int = 0) {
        if (held.remove(code) == null) return
        pool.execute { if (!srvFailed) runCatching { server()?.outputStream?.apply { write("u $code $meta\n".toByteArray()); flush() } } }
    }
}
