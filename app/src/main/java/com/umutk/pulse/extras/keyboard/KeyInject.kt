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
            else ProcessBuilder("su").redirectErrorStream(true).start()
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
}
