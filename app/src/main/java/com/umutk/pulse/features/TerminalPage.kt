package com.umutk.pulse.features

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.composed
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.Look
import com.umutk.pulse.PCard
import com.umutk.pulse.PButton
import com.umutk.pulse.PField
import androidx.compose.ui.platform.LocalContext
import com.umutk.pulse.PHead
import com.umutk.pulse.PIcon
import com.umutk.pulse.Shell
import com.umutk.pulse.T
import kotlinx.coroutines.launch

/** Commands offered while typing, after the favourites and the history (a short list of what is used on a phone shell). */
/** Commands the terminal answers itself. */
private val TERM_BUILTIN = setOf("envinfo", "neofetch", "anr", "clear", "adb", "shizuku", "launcher", "pkg", "apt", "termux", "termux-setup-storage", "termux-open", "termux-open-url", "termux-clipboard-get", "termux-clipboard-set", "termux-toast", "termux-vibrate", "termux-share", "termux-battery-status", "termux-wifi-connectioninfo")

private val TERM_COMMON = listOf("ls", "ls -la", "cd ", "pwd", "cat ", "cp ", "mv ", "rm ", "mkdir ", "echo ", "grep ", "find ", "chmod ", "df -h", "du -sh *", "ps -A", "top -n 1", "ping -c 4 ", "curl -I ",
    "adb devices", "adb shell ", "adb install ", "shizuku", "getprop ", "pm list packages", "dumpsys battery", "dumpsys deviceidle", "dumpsys batterystats", "logcat -d", "settings get ", "am start ", "cmd package ", "wm size", "wm density", "uname -a", "date", "id", "whoami", "neofetch")

/** The last 50 commands, newest first: kept in memory and on the phone (the terminal reads them back after a restart). */
private val termHistory = mutableStateListOf<String>()

/** Persistent shell child process owned by Pulse (no Termux). Output is live; the working directory is read back after every command. */
internal object TermSession {
    var text by mutableStateOf("")
    var cwd by mutableStateOf("")
    var asRoot by mutableStateOf(false)
    /** The shell runs as the Shizuku shell user (what `adb shell` is): pm, am, settings, dumpsys and cmd work as they do over adb. */
    var asShizuku by mutableStateOf(false)
    private var proc: Process? = null
    private var pid = -1L
    /** When the shell was last used (a command sent or output received): a session left alone is ended, so its wake lock never runs all night. */
    @Volatile var lastActive = android.os.SystemClock.elapsedRealtime()
    private val mark = Regex("\u0001([^\u0001]*)\u0001\n?")

    /** The environment every shell gets, as Termux sets one: a home, a terminal type that allows colours, a bin directory of its own first on PATH. */
    private fun envFor(home: String): Map<String, String> {
        val bin = java.io.File(home, "bin").apply { mkdirs() }.absolutePath
        return mapOf("HOME" to home, "TERM" to "xterm-256color", "COLORTERM" to "truecolor", "LANG" to "en_US.UTF-8", "TMPDIR" to home,
            "PATH" to "$bin:/system/bin:/system/xbin:/vendor/bin:/product/bin:/apex/com.android.runtime/bin")
    }

    /** The shell runs as Termux's own user, with Termux's programs (pkg, apt, python, git …) on the PATH: started through root. */
    var asTermux by mutableStateOf(false)

    /** Starts the shell inside Termux (its user, its home and its packages). Needs root and Termux; false when either is missing. */
    @Synchronized fun startTermux(): Boolean {
        val uid = TermuxBridge.uid() ?: return false
        stop(); asRoot = false; asShizuku = false; asTermux = true
        val pre = TermuxBridge.PREFIX; val h = TermuxBridge.HOME
        cwd = h
        val line = "cd $h 2>/dev/null; exec /system/bin/env -i HOME=$h PREFIX=$pre PATH=$pre/bin:/system/bin TMPDIR=$pre/tmp LANG=en_US.UTF-8 TERM=xterm-256color COLORTERM=truecolor " +
            "ANDROID_DATA=/data ANDROID_ROOT=/system LD_PRELOAD=$pre/lib/libtermux-exec.so $pre/bin/bash -l"
        val p = try { ProcessBuilder(com.umutk.pulse.Shell.su, uid.toString(), "-c", line).redirectErrorStream(true).start() } catch (e: Throwable) { text += "Cannot start Termux: ${e.message}\n"; asTermux = false; return false }
        proc = p
        pid = runCatching { p.javaClass.getDeclaredField("pid").apply { isAccessible = true }.getLong(p) }.getOrDefault(-1L)
        Thread {
            val r = p.inputStream.bufferedReader(); val buf = CharArray(4096)
            while (true) { val n = try { r.read(buf) } catch (e: Exception) { -1 }; if (n < 0) break; append(String(buf, 0, n)) }
            append("\n[termux closed]\n"); asTermux = false
        }.start()
        send("cd \"$h\"", echo = false)
        return true
    }

    @Synchronized fun start(home: String, root: Boolean, shizuku: Boolean = false) {
        stop(); asRoot = root && !shizuku; asShizuku = shizuku; asTermux = false; cwd = home; homeDir = home
        val env = envFor(home)
        // shortcut: no pty, so full-screen programs (vim, top) and Ctrl-C of the shell itself are unsupported
        val p = try {
            if (shizuku) rikka.shizuku.Shizuku.newProcess(arrayOf("sh"), env.map { "${it.key}=${it.value}" }.toTypedArray(), null)
            else ProcessBuilder(if (root && com.umutk.pulse.BuildConfig.ROOT_ALLOWED) listOf(com.umutk.pulse.Shell.su) else listOf("/system/bin/sh")).directory(java.io.File(home)).redirectErrorStream(true)
                .apply { environment().putAll(env) }.start()
        } catch (e: Throwable) { text += "Cannot start shell: ${e.message}\n"; asShizuku = false; return }
        proc = p
        pid = if (shizuku) -1L else runCatching { p.javaClass.getDeclaredField("pid").apply { isAccessible = true }.getLong(p) }.getOrDefault(-1L)
        Thread {
            val r = p.inputStream.bufferedReader(); val buf = CharArray(4096)
            // a Shizuku shell has its error stream apart: it is folded into the output
            if (shizuku) Thread { runCatching { val e = p.errorStream.bufferedReader(); val b = CharArray(2048); while (true) { val n = e.read(b); if (n < 0) break; append(String(b, 0, n)) } } }.start()
            while (true) { val n = try { r.read(buf) } catch (e: Exception) { -1 }; if (n < 0) break; append(String(buf, 0, n)) }
            append("\n[shell closed]\n")
        }.start()
        send("cd \"$home\"", echo = false)
        send("ls --color=always / >/dev/null 2>&1 && PULSE_LS=--color=always; echo a | grep --color=always a >/dev/null 2>&1 && PULSE_GREP=--color=always", echo = false)
        // the Termux packages installed with Pulse's pkg: their commands (aliases through the system linker)
        send("[ -f \"$home/.pkg_env.sh\" ] && . \"$home/.pkg_env.sh\"", echo = false)
        // busybox set up for the root / Shizuku shell: its commands are on the PATH again
        if (root || shizuku) send(TermBusybox.pathLine(), echo = false)
    }

    private fun append(s: String) {
        lastActive = android.os.SystemClock.elapsedRealtime()
        var t = text + s
        while (true) { val m = mark.find(t) ?: break; cwd = m.groupValues[1]; t = t.removeRange(m.range) }
        if (t.length > CAP) t = t.takeLast(CAP * 2 / 3).substringAfter('\n')
        text = t
    }
    /** The prompt of the terminal's look with the command after it, in that look's colours: Kali's two lines, user@host on the other Linux looks. */
    fun echo(c: String) {
        val d = termDistro()
        val dir = shortCwd(cwd, homeDir)
        val e = "\u001B["
        text += when {
            d == "kali" -> { val line = if (asRoot) "94" else "32"; "$e${line}m┌──($e${if (asRoot) "1;91" else "1;94"}m${if (asRoot) "root" else "kali"}@kali$e" + "0;${line}m)-[$e" + "0;1m$dir$e" + "0;${line}m]\n└─$e${if (asRoot) "91" else "94"}m${if (asRoot) "#" else "$"}$e" + "0m $c\n" }
            d != null -> "$e" + "1;32m${if (asRoot) "root@" + termHost(d).substringAfter('@') else termHost(d)}$e" + "0m:$e" + "1;34m$dir$e" + "0m${if (asRoot) "#" else "$"} $c\n"
            else -> "$ $c\n"
        }
    }
    private var homeDir = ""

    /** `ls` and `grep` typed on their own are asked for their colours: the shell has no terminal device here, so they would print plain text (the only terminal a 32-bit phone has). */
    private fun coloured(c: String): String = when {
        asTermux || c.any { it in "|<>;&`$()" } -> c
        c == "ls" || c.startsWith("ls ") -> "ls \$PULSE_LS" + c.removePrefix("ls")
        c.startsWith("grep ") -> "grep \$PULSE_GREP" + c.removePrefix("grep")
        else -> c
    }

    /** Output of a command run beside the shell (through Shizuku or root), added to the screen. */
    fun appendOut(s: String) { append(if (s.endsWith("\n") || s.isEmpty()) s else s + "\n") }

    /** Text shown: anything after an unfinished cwd marker is held back. */
    // (at most the last 60 000 characters: a long output laid out whole went past what one text can measure with a large font or display size, and stopped scrolling)
    val shown get() = text.substringBefore('\u0001').let { if (it.length > CAP) it.takeLast(CAP).substringAfter('\n') else it }

    /** How much of the output is kept: a third on a 32-bit phone or one with little memory, where laying out a long text again at every line made the terminal crawl. */
    private val CAP: Int by lazy { if (com.umutk.pulse.BuildConfig.ABI32 || !is64() || Runtime.getRuntime().maxMemory() < 200L * 1024 * 1024) 20_000 else 60_000 }
    private fun is64() = android.os.Build.VERSION.SDK_INT >= 23 && android.os.Process.is64Bit()

    @Synchronized fun send(c: String, echo: Boolean = true) {
        lastActive = android.os.SystemClock.elapsedRealtime()
        val p = proc ?: return
        if (echo) this.echo(c)
        Thread { runCatching { p.outputStream.apply { write("${coloured(c)}\nprintf '\\001%s\\001\\n' \"\$PWD\"\n".toByteArray()); flush() } } }.start()
    }
    /** Ctrl-C: interrupt the shell's running children. */
    fun interrupt() {
        // a Shizuku shell has no process id to signal: it is started again where it was
        if (asShizuku) { val d = cwd; text += "^C\n"; start(d, false, true); return }
        if (pid <= 0) return
        Thread { runCatching { ProcessBuilder(if (asRoot || asTermux) listOf(com.umutk.pulse.Shell.su, "-c", "pkill -2 -P $pid; for c in $(pgrep -P $pid); do pkill -2 -P \$c; done") else listOf("sh", "-c", "pkill -2 -P $pid")).start().waitFor() } }.start()
        text += "^C\n"
    }
    fun stop() { proc?.destroy(); proc = null }
    val alive get() = proc?.let { runCatching { it.exitValue(); false }.getOrDefault(true) } == true
}

/**
 * Commands the terminal answers itself, so a phone without Termux's tools still has them:
 *  - `adb ...`: the phone's own privileged shell stands in for adb (Shizuku's shell user, else root): `adb devices`, `adb shell [cmd]`, `adb install/uninstall`,
 *    `adb logcat`, `adb push/pull` (local copies), `adb reboot`. There is no adb client inside Pulse, so wireless pairing (`adb pair/connect/tcpip`) is not offered:
 *    Shizuku (started once over wireless debugging) is the link, and this uses it.
 *  - `pm`, `am`, `settings`, `cmd`, `dumpsys`, `wm`, `appops`, `svc`, `input`, `content`, `logcat` ...: run through Shizuku (or root) when the shell itself is an ordinary app shell.
 *  - `shizuku`: opens the shell as the Shizuku shell user (what `adb shell` is), where every one of those works natively.
 */
internal object TermTools {
    val TOOLS = setOf("pm", "am", "settings", "cmd", "dumpsys", "wm", "appops", "svc", "input", "content", "monkey", "bmgr", "dpm", "logcat", "getprop", "setprop", "screencap", "screenrecord", "uiautomator")
    fun privileged() = com.umutk.pulse.Shell.shizukuOk() || com.umutk.pulse.Shell.root == true
    val NEEDS = "No privileged shell: start Shizuku (it is started once over wireless debugging) and allow Pulse in it, or use root."

    private fun runAsync(cmd: String) {
        Thread { TermSession.appendOut(runCatching { com.umutk.pulse.Shell.run(cmd).trimEnd('\n') }.getOrElse { "error: ${it.message}" }) }.start()
    }

    /** True when the line was handled here. [home] is where a shell opens. */
    fun handle(c: String, home: String): Boolean {
        val tokens = Regex("\\S+").findAll(c).toList()
        val first = tokens.firstOrNull()?.value ?: return false
        if (first == "shizuku") { TermSession.echo(c); openShizukuShell(home); return true }
        if (first == "adb") { TermSession.echo(c); adb(c, tokens.map { it.value }, tokens.map { it.range }, { TermSession.appendOut(it) }, ::runAsync) { openShizukuShell(home) }; return true }
        if (first in TOOLS && !TermSession.asShizuku && !TermSession.asRoot && com.umutk.pulse.Shell.shizukuOk()) {
            TermSession.echo(c); runAsync(c); return true
        }
        return false
    }

    private fun openShizukuShell(home: String) {
        when {
            com.umutk.pulse.Shell.shizukuOk() -> { TermSession.start(TermSession.cwd.ifEmpty { home }, false, true); TermSession.appendOut("Shizuku shell (shell user): pm, am, settings, dumpsys, cmd work here.") }
            com.umutk.pulse.Shell.root == true -> { TermSession.start(TermSession.cwd.ifEmpty { home }, true); TermSession.appendOut("Shizuku is not running; opened the root shell instead.") }
            else -> TermSession.appendOut(NEEDS)
        }
    }

    /** adb as the terminal answers it, for a real terminal: lines go to [out], a command for the privileged shell to [run], and a shell of its own is opened by [shell]. */
    fun adb(line: String, out: (String) -> Unit, run: (String) -> Unit, shell: () -> Unit) {
        val tokens = Regex("\\S+").findAll(line).toList()
        adb(line, tokens.map { it.value }, tokens.map { it.range }, out, run, shell)
    }

    private fun adb(line: String, words: List<String>, ranges: List<IntRange>, out: (String) -> Unit, run: (String) -> Unit, shell: () -> Unit) {
        // options before the command (-s serial, -d, -e) mean nothing for the one device that is this phone
        var i = 1
        while (i < words.size && words[i].startsWith("-")) { i += if (words[i] == "-s" || words[i] == "-t") 2 else 1 }
        val sub = words.getOrNull(i)
        val rest = if (i + 1 < words.size) line.substring(ranges[i + 1].first) else ""
        val who = if (com.umutk.pulse.Shell.shizukuOk()) "shizuku" else if (com.umutk.pulse.Shell.root == true) "root" else ""
        when (sub) {
            null, "help", "--help", "-h" -> out("adb (Pulse): devices | shell [cmd] | install [-r] <apk> | uninstall <pkg> | logcat [opts] | push/pull <src> <dst> | reboot | version\nIt runs through Shizuku (or root) on this phone; no other device is reachable.")
            "version" -> out("Android Debug Bridge (Pulse bridge) over " + (who.ifEmpty { "no privileged shell" }))
            "devices" -> out("List of devices attached" + if (who.isEmpty()) "\n($NEEDS)" else "\nthis-phone\tdevice  ($who)")
            "start-server", "kill-server", "wait-for-device", "get-state", "usb" -> out(if (who.isEmpty()) NEEDS else if (sub == "get-state") "device" else "")
            "connect", "disconnect", "pair", "tcpip", "forward", "reverse" -> out("adb $sub: Pulse has no adb client of its own. Start wireless debugging in Shizuku once; this terminal then uses it for 'adb shell', 'adb install' and the rest.")
            else -> {
                if (who.isEmpty()) { out(NEEDS); return }
                when (sub) {
                    "shell" -> if (rest.isBlank()) shell() else run(rest)
                    "install", "install-multiple" -> run("pm install $rest")
                    "uninstall" -> run("pm uninstall $rest")
                    "logcat" -> run("logcat " + if (rest.split(Regex("\\s+")).contains("-d")) rest else "-d $rest")
                    "push", "pull" -> run("cp -r $rest")
                    "reboot" -> run("reboot $rest")
                    "root", "unroot", "remount" -> out("adb $sub: not possible here.")
                    else -> out("adb: unknown command $sub")
                }
            }
        }
    }
}

/** Colours of the 16 ANSI codes (the Ubuntu-like palette of a terminal). */
private val ANSI16 = listOf(0xFF2E3436, 0xFFCC0000, 0xFF4E9A06, 0xFFC4A000, 0xFF3465A4, 0xFF75507B, 0xFF06989A, 0xFFD3D7CF,
    0xFF555753, 0xFFEF2929, 0xFF8AE234, 0xFFFCE94F, 0xFF729FCF, 0xFFAD7FA8, 0xFF34E2E2, 0xFFEEEEEC).map { Color(it) }

/** Codes that are not colours and would show as rubbish: window titles, character sets, keypad modes; a line rewritten in place (a progress bar) shows as it ended. */
private val OSC = Regex("\u001B\\][^\u0007\u001B]*(\u0007|\u001B\\\\)?|\u001B[()*+][A-Za-z0-9]|\u001B[=>78cDEHMNOZ]|\u0007")
private fun plainCodes(s: String): String {
    var t = if ('\u001B' in s || '\u0007' in s) s.replace(OSC, "") else s
    if ('\r' in t) t = t.replace("\r\n", "\n").let { x -> if ('\r' in x) x.split('\n').joinToString("\n") { l -> l.trimEnd('\r').substringAfterLast('\r') } else x }
    return t
}
private val SHELL_ERROR = Regex("(?m)^(?:/system/bin/)?(?:sh|su|ls|cat|cd|rm|cp|mv|mkdir|grep|chmod|find|ping|bash)(?:\\[\\d+\\]|: <stdin>\\[\\d+\\])?: .+$")

private fun cube6(x: Int): Int = if (x == 0) 0 else 55 + x * 40

/** The colour of a 256-colour code: 0-15 the ANSI colours, 16-231 the 6x6x6 cube, 232-255 the greys. */
internal fun ansi256Color(n: Int): Color = when {
    n < 0 -> ANSI16[7]
    n < 16 -> ANSI16[n]
    n < 232 -> { val v = n - 16; Color(cube6(v / 36), cube6(v / 6 % 6), cube6(v % 6)) }
    n < 256 -> { val g = 8 + (n - 232) * 10; Color(g, g, g) }
    else -> ANSI16[7]
}

/** The output with its colour codes (ESC [ ... m: the 16 colours of [pal], 256 and true colour, backgrounds, bold, underline, reverse, reset); any other escape code is dropped. */
private fun ansi(src0: String, base: Color, pal: List<Color>, bg: Color): androidx.compose.ui.text.AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
    val src = plainCodes(src0)
    var color: Color? = null; var back: Color? = null; var bold = false; var under = false; var rev = false
    var i = 0
    fun c256(n: Int) = if (n in 0..15) pal[n] else ansi256Color(n)
    val esc = Regex("\u001B\\[([0-9;:?]*)([A-Za-z@])")
    while (i < src.length) {
        val m = esc.find(src, i)
        val end = m?.range?.first ?: src.length
        if (end > i) {
            // a dark colour on a dark page (the scheme's black) is lifted, so no text is invisible
            val ink = (color ?: base).let { c -> if (back == null && !rev && kotlin.math.abs(c.luminance() - bg.luminance()) < .03f) Color(0xFF6B7280) else c }
            val st = androidx.compose.ui.text.SpanStyle(color = if (rev) (back ?: bg) else ink, background = if (rev) (color ?: base) else back ?: Color.Unspecified,
                fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else null, textDecoration = if (under) androidx.compose.ui.text.style.TextDecoration.Underline else null)
            val from = length
            pushStyle(st); append(src.substring(i, end)); pop()
            // what the shell itself complains about is red
            if (color == null && !rev) SHELL_ERROR.findAll(src.substring(i, end)).forEach { addStyle(androidx.compose.ui.text.SpanStyle(color = pal[9]), from + it.range.first, from + it.range.last + 1) }
        }
        if (m == null) break
        if (m.groupValues[2] == "m") {
            // an empty number is 0, as in "ESC[;1m"
            val ps = m.groupValues[1].split(';', ':').map { it.toIntOrNull() ?: 0 }.ifEmpty { listOf(0) }
            var k = 0
            while (k < ps.size) {
                val c = ps[k]
                when {
                    c == 0 -> { color = null; back = null; bold = false; under = false; rev = false }
                    c == 1 -> bold = true
                    c == 4 -> under = true
                    c == 7 -> rev = true
                    c == 22 -> bold = false
                    c == 24 -> under = false
                    c == 27 -> rev = false
                    c in 30..37 -> color = pal[c - 30]
                    c in 90..97 -> color = pal[c - 90 + 8]
                    c == 39 -> color = null
                    c in 40..47 -> back = pal[c - 40]
                    c in 100..107 -> back = pal[c - 100 + 8]
                    c == 49 -> back = null
                    // 256-colour code (38;5;n): what Pulse's own neofetch and most programs print on phones with no true colour (32-bit ARM, old Android)
                    (c == 38 || c == 48) && ps.getOrNull(k + 1) == 5 && k + 2 < ps.size -> { if (c == 38) color = c256(ps[k + 2]) else back = c256(ps[k + 2]); k += 2 }
                    (c == 38 || c == 48) && ps.getOrNull(k + 1) == 2 && k + 4 < ps.size -> {
                        val x = Color(ps[k + 2].coerceIn(0, 255), ps[k + 3].coerceIn(0, 255), ps[k + 4].coerceIn(0, 255)); if (c == 38) color = x else back = x; k += 4
                    }
                }
                k++
            }
        }
        i = m.range.last + 1
    }
}

/** The neofetch card as the terminal prints it: ANSI colour codes around each run. */
/** The distribution neofetch draws: "neofetch --ascii_distro kali" names one, else the launcher's Linux look when one is on (Kali shows Kali's dragon, Debian its swirl). */
internal fun neofetchDistro(cmd: String): String? {
    val want = Regex("--ascii_distro[ =]+(\\S+)").find(cmd)?.groupValues?.get(1)?.lowercase()?.let { if (it == "mint") "linuxmint" else it }
    if (want != null) return want.takeIf { it in com.umutk.pulse.extras.launcher.LINUX_LOOKS }
    return com.umutk.pulse.extras.launcher.LauncherPrefs.look.takeIf { it in com.umutk.pulse.extras.launcher.LINUX_LOOKS }
}

/** The launcher's Linux look when one is on: the terminal then takes that distribution's prompt and colours (Kali's two-line prompt, Ubuntu's aubergine). */
private fun termDistro(): String? = com.umutk.pulse.extras.launcher.LauncherPrefs.look.takeIf { it in com.umutk.pulse.extras.launcher.LINUX_LOOKS }

/** user@host of the distribution's default terminal. */
private fun termHost(d: String) = com.umutk.pulse.extras.launcher.LinuxMix.host(d) ?: when (d) { "kali" -> "kali@kali"; "debian" -> "user@debian"; "ubuntu" -> "user@ubuntu"; else -> "user@mint" }

/** The cwd as the prompt shows it: the home folder as ~. */
private fun shortCwd(cwd: String, home: String) = if (home.isNotEmpty() && cwd.startsWith(home)) "~" + cwd.removePrefix(home) else cwd.ifEmpty { "~" }

/** The nearest of the 256-colour terminal palette (the 6x6x6 cube, or the grey ramp for greys). */
internal fun ansi256(r: Int, g: Int, b: Int): Int {
    if (kotlin.math.abs(r - g) < 10 && kotlin.math.abs(g - b) < 10) { val v = (r + g + b) / 3; return if (v < 8) 16 else if (v > 247) 231 else 232 + (v - 8) * 24 / 247 }
    fun q(v: Int) = ((v.coerceIn(0, 255) * 5f / 255f) + .5f).toInt()
    return 16 + 36 * q(r) + 6 * q(g) + q(b)
}

internal fun neofetchOut(ctx: android.content.Context, windowsLook: String? = null, cols: Int = 0, distro: String? = null, /** The card's own colour, printed with the slot that follows [NfAccent]. */ slot: Int = 0): String = (if (distro != null) NeofetchText.linuxLines(ctx, distro, cols) else if (windowsLook != null) NeofetchText.windowsLines(ctx, windowsLook, cols) else NeofetchText.lines(ctx, cols)).joinToString("\n") { line ->
    line.joinToString("") { s ->
        val c = s.color
        if (c == null && !s.bold) s.text
        // the 256-colour code (38;5;n), which every terminal draws, 32-bit phones and old ones too (the 24-bit code came out black and white there)
        else "\u001B[" + (if (s.bold) "1;" else "") + (if (c != null && slot != 0 && c == Color(slot) && '█' !in s.text) "38;5;${NfAccent.SLOT}" else if (c != null) "38;5;${ansi256((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())}" else "0") + "m" + s.text + "\u001B[0m"
    }
} + "\n"

/**
 * Terminal: an embedded shell session (sh, or su when root is on) running inside Pulse with live output, drawn as a terminal window: black, monospace, a prompt line at the foot.
 * `neofetch` is built in, so the phone answers it as if it were installed; the colour codes of any program are drawn.
 */
/**
 * Lifts the terminal by as much as the keyboard really covers it, so the line being typed stays in sight: on a full page, and also in a desktop
 * window that reaches only partly (or not at all) under the keyboard.
 */
internal fun Modifier.aboveKeyboard(): Modifier = composed {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val ime = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density)
    val view = androidx.compose.ui.platform.LocalView.current
    var under by remember { mutableIntStateOf(0) }   // from this page's bottom edge to the window's
    onGloballyPositioned { c -> under = (view.rootView.height - c.boundsInWindow().bottom.toInt()).coerceAtLeast(0) }
        .padding(bottom = with(density) { (ime - under).coerceAtLeast(0).toDp() })
}

@Composable
fun TerminalPage(windows: Boolean = false) {
    // the real terminal (Termux's emulator on a pseudo terminal); the line-by-line one is only for a phone where its library does not load
    if (PtyTerm.engine) { PtyTerminalPage(windows); return }
    ClassicTerminalPage(windows)
}

@Composable
private fun ClassicTerminalPage(windows: Boolean) {
    val ctx = LocalContext.current
    val home = remember { ctx.filesDir.absolutePath }
    var cmd by remember { mutableStateOf("") }
    // the command line with its cursor (kept with the text it belongs to: a command put in from elsewhere has the cursor at its end)
    var cmdV by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue("")) }
    // Termux's extra keys: Ctrl and Alt wait for the next key
    var tCtrl by remember { mutableStateOf(false) }
    var tAlt by remember { mutableStateOf(false) }
    var outH by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    val tpStart = remember { ctx.getSharedPreferences("terminal", android.content.Context.MODE_PRIVATE) }
    LaunchedEffect(Unit) {
        if (!TermSession.alive) {
            val root = tpStart.getBoolean("startRoot", true) && com.umutk.pulse.BuildConfig.ROOT_ALLOWED && kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Shell.root == true || Shell.detectRoot() }
            if (!TermSession.alive) TermSession.start(home, root)
        }
        // the session goes on in the background, with its notification and wake lock
        runCatching { androidx.core.content.ContextCompat.startForegroundService(ctx, android.content.Intent(ctx, TermService::class.java)) }
    }
    // new output follows the end only while the end is in view: scrolled up to read, the page stays where it is (it was pulled down at every line)
    var follow by remember { mutableStateOf(true) }
    LaunchedEffect(scroll.value, scroll.maxValue, scroll.isScrollInProgress) { if (scroll.isScrollInProgress) follow = scroll.value >= scroll.maxValue - 24 }
    LaunchedEffect(TermSession.text.length, scroll.maxValue) { if (follow) scroll.scrollTo(scroll.maxValue) }
    // the colours of the terminal's look, the same schemes as the real terminal's (Kali: its own palette on black)
    val tp = remember { ctx.getSharedPreferences("terminal", android.content.Context.MODE_PRIVATE) }
    val (schemeInts, bgInt) = remember(windows, termDistro()) { PtyTerm.scheme(PtyTerm.lookNow(windows), tp.getString("ptyScheme", "").orEmpty()) }
    val pal = remember(schemeInts) { (0..15).map { Color(schemeInts[it]) } }
    val fg = Color(schemeInts[256]).let { if (it.luminance() < .5f) Color(0xFFE6E6E6) else it }
    val green = if (termDistro() == "kali") pal[10] else Color(0xFF3DDC84)
    var hi by remember { mutableStateOf(-1) }
    // favourites (a star keeps the command in the line) and a history that survives a restart; both are kept on the phone
    val favs = remember { mutableStateListOf<String>().also { l -> l.addAll(tp.getString("favs", "").orEmpty().split('\n').filter { it.isNotBlank() }) } }
    LaunchedEffect(Unit) { if (termHistory.isEmpty()) termHistory.addAll(tp.getString("hist", "").orEmpty().split('\n').filter { it.isNotBlank() }.take(50)) }
    fun saveFavs() { tp.edit().putString("favs", favs.joinToString("\n")).apply() }
    var xkeys by remember { mutableStateOf(tp.getBoolean("xkeys", true)) }
    // the width of the output in characters (in the app's own monospace font at the chosen size): neofetch lays its card out to it, so no line wraps
    var size by remember { mutableStateOf(12) }
    var outW by remember { mutableIntStateOf(0) }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    fun termCols(): Int {
        if (outW <= 0) return 0
        val w = measurer.measure("M".repeat(40), androidx.compose.ui.text.TextStyle(fontFamily = TermMono, fontSize = size.sp), softWrap = false).size.width / 40f
        return if (w > 0f) (outW / w).toInt() - 1 else 0
    }
    fun runLine(line: String) {
        // a keyboard that still put a capital first ("Neofetch", "Ls"): a known command is taken in lower case
        val c = line.trim().let { t ->
            val w = t.substringBefore(' ')
            val known = TERM_BUILTIN + TERM_COMMON.map { it.substringBefore(' ') }
            if (w != w.lowercase() && w.lowercase() in known) w.lowercase() + t.removePrefix(w) else t
        }
        if (c.isEmpty()) return
        termHistory.remove(c); termHistory.add(0, c); hi = -1
        while (termHistory.size > 50) termHistory.removeAt(termHistory.lastIndex)
        tp.edit().putString("hist", termHistory.joinToString("\n")).apply()
        if (!TermSession.alive) { if (TermSession.asTermux) TermSession.startTermux() else TermSession.start(TermSession.cwd.ifEmpty { home }, TermSession.asRoot, TermSession.asShizuku) }
        // envinfo: where a command really runs (the look and the prompt do not say it)
        if (c == "envinfo") {
            val backend = if (TermSession.asTermux) "Termux app (through root)" else if (TermSession.asShizuku) "Android shell through Shizuku (adb user)" else if (TermSession.asRoot) "Android root shell" else "Android app shell, with Pulse's own packages (pkg)"
            TermSession.echo(c); TermSession.appendOut("backend: $backend")
            TermSession.send("""echo "uid: $(id -u)  arch: $(uname -m)  android: $(getprop ro.build.version.release)"; echo "HOME=@HOME"; echo "PREFIX=@{PREFIX:-none}"; echo "PATH=@PATH"; for x in sh bash pkg apt python git busybox; do p=$(command -v @x 2>/dev/null) && echo "@x: @p"; done""".replace("@", "\$"), echo = false)
            return
        }
        // inside Termux every line is Termux's own (its pkg, its termux-setup-storage)
        if (TermSession.asTermux) { if (c == "exit" || c == "sh") { TermSession.echo(c); TermSession.start(home, false) } else if (c == "clear") TermSession.text = "" else TermSession.send(c); return }
        // the Termux commands Pulse answers itself (storage links, open, clipboard, toast, vibrate, share, battery, Wi-Fi)
        if (TermuxBridge.builtin(ctx, c, home)) return
        // "termux": the shell moves into the Termux app (root), only when asked by that word
        val first = c.substringBefore(' ')
        // pkg, apt and the programs they install are Pulse's own (TermPkg); only the word "termux" asks for the Termux app
        if (c == "termux") {
            TermSession.echo(c)
            if (Shell.root == true && TermSession.startTermux()) { TermSession.appendOut("Termux (root): Termux's own packages and commands; 'exit' comes back."); if (c != "termux") TermSession.send(c) ; return }
            if (c != "termux" && TermuxBridge.runCommand(ctx, c)) return
            TermSession.appendOut(TermuxBridge.why(ctx)); return
        }
        // adb, shizuku and the privileged tools (pm, am, settings ...) are answered by the terminal itself
        if (TermTools.handle(c, home)) { return }
        // neofetch is part of the terminal, as if it were installed
        if (c == "anr" || c.startsWith("anr ")) { TermSession.echo(c); Thread { TermSession.appendOut(runCatching { AnrLog.report(c.substringAfter(' ', "")) }.getOrElse { "error: ${it.message}" }) }.start(); return }
        if (c == "neofetch" || c.startsWith("neofetch ")) { TermSession.echo(c); TermSession.text += neofetchOut(ctx, if (windows) com.umutk.pulse.T.id else null, termCols(), neofetchDistro(c)); return }
        if (c == "color" || c.startsWith("color ")) { TermSession.echo(c); TermSession.text += NfAccent.command(ctx, c.split(Regex("\\s+")).drop(1)).first + "\n"; return }
        if (c == "clear") { TermSession.text = ""; return }
        // pkg / apt: Pulse's shell has no package store of its own; what the terminal answers itself is listed, the rest is said plainly
        // busybox is the one package there is: downloaded from Pulse's release and checked
        val pw = c.split(Regex("\\s+"))
        if ((pw.firstOrNull() == "pkg" || pw.firstOrNull() == "apt") && pw.getOrNull(1) in setOf("install", "add") && "busybox" in pw.drop(2)) {
            TermSession.echo(c); TermBusybox.install(ctx, home, out = { line -> android.os.Handler(android.os.Looper.getMainLooper()).post { TermSession.appendOut(line) } }); return
        }
        if (c == "busybox-setup") { TermSession.echo(c); if (TermSession.asRoot || TermSession.asShizuku) TermBusybox.setupPrivileged(ctx) else TermSession.appendOut("open the root or Shizuku shell first"); return }
        // pkg / apt: Termux's packages, installed into Pulse's own prefix and run through the system linker (TermPkg)
        if (c == "pkg" || c == "apt" || c.startsWith("pkg ") || c.startsWith("apt ") || c.startsWith("apt-get ")) {
            TermSession.echo(c)
            val main = android.os.Handler(android.os.Looper.getMainLooper())
            TermPkg.handle(ctx, c, { line -> main.post { TermSession.appendOut(line) } }) { main.post { TermSession.send(TermPkg.sourceLine(ctx), echo = false) } }
            return
        }
        // the launcher looks the settings no longer list (One UI, ColorOS ...): "launcher look <id>", "launcher look" alone lists them
        if (c == "launcher look" || c.startsWith("launcher look ")) {
            TermSession.echo(c); TermSession.text += com.umutk.pulse.extras.launcher.LauncherPrefs.lookCommand(ctx, c.removePrefix("launcher look").trim()) + "\n"; return
        }
        TermSession.send(c)
    }
    // several lines (pasted or typed): each runs in turn, as a shell runs a script
    fun go() {
        val lines = cmd.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        cmd = ""
        lines.forEach { runLine(it) }
    }
    // ---- Termux's extra keys (ESC / - HOME ↑ END PGUP, TAB CTRL ALT ← ↓ → PGDN) on the command line ----
    val scope = rememberCoroutineScope()
    fun lineV() = if (cmdV.text == cmd) cmdV else androidx.compose.ui.text.input.TextFieldValue(cmd, androidx.compose.ui.text.TextRange(cmd.length))
    fun setCmd(t: String, at: Int) { cmd = t; cmdV = androidx.compose.ui.text.input.TextFieldValue(t, androidx.compose.ui.text.TextRange(at.coerceIn(0, t.length))) }
    fun insert(t: String) { val r = lineV().selection; setCmd(cmd.substring(0, r.min) + t + cmd.substring(r.max), r.min + t.length) }
    fun wordLeft(i: Int): Int { var j = i.coerceIn(0, cmd.length); while (j > 0 && cmd[j - 1] == ' ') j--; while (j > 0 && cmd[j - 1] != ' ') j--; return j }
    fun wordRight(i: Int): Int { var j = i.coerceIn(0, cmd.length); while (j < cmd.length && cmd[j] == ' ') j++; while (j < cmd.length && cmd[j] != ' ') j++; return j }
    fun histStep(d: Int) { if (termHistory.isEmpty()) return; hi = (hi + d).coerceIn(-1, termHistory.lastIndex); val t = if (hi < 0) "" else termHistory[hi]; setCmd(t, t.length) }
    // Tab: the command (favourites, history, the usual ones) or, after a space, a file or folder name in the current folder, as a shell completes it
    fun complete() {
        val sp = cmd.lastIndexOf(' ')
        if (sp < 0) { (favs + termHistory + TERM_COMMON).distinct().firstOrNull { it.startsWith(cmd, true) && !it.equals(cmd, true) }?.let { setCmd(it, it.length) }; return }
        val part = cmd.substring(sp + 1)
        val dirPart = if (part.contains('/')) part.substringBeforeLast('/') + "/" else ""
        val namePart = part.substringAfterLast('/')
        val base = when { dirPart.startsWith("/") -> java.io.File(dirPart); else -> java.io.File(TermSession.cwd.ifEmpty { home }, dirPart) }
        val names = runCatching { base.list()?.filter { it.startsWith(namePart) }?.sorted() }.getOrNull().orEmpty()
        if (names.isEmpty()) return
        fun put(n: String, dir: Boolean) { val t = cmd.substring(0, sp + 1) + dirPart + n + (if (dir) "/" else ""); setCmd(t, t.length) }
        if (names.size == 1) { put(names[0], java.io.File(base, names[0]).isDirectory); return }
        val common = names.reduce { a, b -> a.commonPrefixWith(b) }
        if (common.length > namePart.length) put(common, false) else TermSession.appendOut(names.joinToString("  "))
    }
    // Ctrl+A with an empty line: the whole output is selected and copied at once (in a line it goes to the line's start, as in bash)
    var allSel by remember { mutableIntStateOf(0) }
    fun copyAll() {
        (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("terminal", TermSession.shown))
        android.widget.Toast.makeText(ctx, com.umutk.pulse.tr("Copied", "Kopyalandı"), android.widget.Toast.LENGTH_SHORT).show()
    }
    // Ctrl with a letter, as a terminal reads it
    fun ctrlKey(ch: Char): Boolean {
        val r = lineV().selection
        when (ch.lowercaseChar()) {
            'c' -> { TermSession.interrupt(); setCmd("", 0) }
            'l' -> TermSession.text = ""
            'd' -> if (cmd.isEmpty()) { TermSession.echo("exit"); TermSession.stop() } else if (r.min < cmd.length) setCmd(cmd.removeRange(r.min, r.min + 1), r.min)
            'u' -> setCmd(cmd.substring(r.min), 0)
            'k' -> setCmd(cmd.substring(0, r.min), r.min)
            'w' -> { val st = wordLeft(r.min); setCmd(cmd.removeRange(st, r.min), st) }
            'a' -> if (cmd.isEmpty()) { allSel++; copyAll() } else setCmd(cmd, 0)
            'e' -> setCmd(cmd, cmd.length)
            'p' -> histStep(1)
            'n' -> histStep(-1)
            'v' -> {
                val t = (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trimEnd('\n').orEmpty()
                if (t.isNotEmpty()) setCmd(cmd.replaceRange(r.min, r.max, t), r.min + t.length)
            }
            else -> return false
        }
        return true
    }
    fun xKey(k: String) {
        val r = lineV().selection
        when (k) {
            "ESC" -> setCmd("", 0)
            "TAB" -> complete()
            "CTRL" -> { tCtrl = !tCtrl; return }
            "ALT" -> { tAlt = !tAlt; return }
            "HOME" -> setCmd(cmd, 0)
            "END" -> setCmd(cmd, cmd.length)
            "←" -> setCmd(cmd, if (tAlt) wordLeft(r.min) else r.min - 1)
            "→" -> setCmd(cmd, if (tAlt) wordRight(r.max) else r.max + 1)
            "↑" -> histStep(1)
            "↓" -> histStep(-1)
            "PGUP" -> { follow = false; scope.launch { scroll.animateScrollTo((scroll.value - outH * 9 / 10).coerceAtLeast(0)) } }
            "PGDN" -> scope.launch { scroll.animateScrollTo((scroll.value + outH * 9 / 10).coerceAtMost(scroll.maxValue)) }
            else -> if (!(tCtrl && k.length == 1 && ctrlKey(k[0]))) insert(k)
        }
        tCtrl = false; tAlt = false
    }
    // Windows 11: the terminal window is see-through (the desktop shows behind the text), as Settings is
    val deskWin = com.umutk.pulse.extras.launcher.LocalDesktopWin.current
    // (also as its own app and inside Pulse, not only in a desktop window: the Windows 11 look is the see-through one)
    val glass = com.umutk.pulse.T.id == "win11"
    androidx.compose.runtime.DisposableEffect(deskWin, glass) { if (glass) deskWin?.glass = true; onDispose { if (glass) deskWin?.glass = false } }
    val shownText = TermSession.shown
    val coloured = remember(shownText, pal, fg) { ansi(shownText, fg, pal, Color(bgInt)) }
    var outputValue by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(coloured)) }
    LaunchedEffect(shownText) { outputValue = androidx.compose.ui.text.input.TextFieldValue(coloured) }
    // the page lifts itself above the keyboard (once): the page host does not do it too, which had left an empty band as tall as the keyboard under the input line
    androidx.compose.runtime.DisposableEffect(Unit) { com.umutk.pulse.ImeFree.on = true; onDispose { com.umutk.pulse.ImeFree.on = false } }
    val cm = remember { ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager }
    LaunchedEffect(allSel) { if (allSel > 0) outputValue = outputValue.copy(selection = androidx.compose.ui.text.TextRange(0, coloured.length)) }
    val lx = termDistro()
    Column(Modifier.fillMaxSize().background(if (lx != null) Color(bgInt).copy(alpha = if (glass) .7f else 1f) else Color.Black.copy(alpha = if (glass) .36f else .62f)).aboveKeyboard().padding(horizontal = 10.dp, vertical = 8.dp)) {
        // the window's title line and its few buttons
        // (the buttons scroll sideways: with a large font or display size they went off the edge and pushed the title out)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text((if (TermSession.asTermux) "termux@phone" else if (lx != null) termHost(lx) else "pulse@phone") + if (TermSession.asRoot) " (root)" else if (TermSession.asShizuku) " (shizuku)" else "", color = green, fontSize = 12.sp, fontFamily = TermMono, modifier = Modifier.weight(1f, fill = false).widthIn(max = 140.dp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            // copy the whole output, paste into the command line, and the text size (the output itself can be selected by holding a word)
            Text("copy", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { cm.setPrimaryClip(android.content.ClipData.newPlainText("terminal", TermSession.shown)); android.widget.Toast.makeText(ctx, "Copied", android.widget.Toast.LENGTH_SHORT).show() }.padding(4.dp))
            Text("paste", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { cmd += cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty() }.padding(4.dp))
            Box(Modifier.size(28.dp).clickable {
                outputValue = outputValue.copy(selection = androidx.compose.ui.text.TextRange(0, coloured.length)); copyAll()
            }, contentAlignment = Alignment.Center) {
                PIcon("selectAll", fg, 18.dp)
            }
            Text("A-", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { size = (size - 1).coerceAtLeast(8) }.padding(4.dp))
            Text("A+", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { size = (size + 1).coerceAtMost(24) }.padding(4.dp))
            Text("^C", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { TermSession.interrupt() }.padding(4.dp))
            Text("clear", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { TermSession.text = "" }.padding(4.dp))
            var commands by remember { mutableStateOf(false) }
            Text("cmd", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { commands = true }.padding(4.dp))
            if (commands) TermCommandsDialog(onPick = { cmd = it.lineFor(TermSession.asRoot) }, onDismiss = { commands = false })
            // the Termux key rows under the output, shown or hidden
            Text(if (xkeys) "keys\u2713" else "keys", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { xkeys = !xkeys; tp.edit().putBoolean("xkeys", xkeys).apply() }.padding(4.dp))
            if (com.umutk.pulse.BuildConfig.ROOT_ALLOWED && Shell.shizuku == 2) Text(if (TermSession.asShizuku) "sh" else "shz", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { TermSession.start(TermSession.cwd.ifEmpty { home }, false, !TermSession.asShizuku) }.padding(4.dp))
            if (Shell.root == true) Text(if (TermSession.asRoot) "sh" else "su", color = fg, fontSize = 13.sp, fontFamily = TermMono, modifier = Modifier.clickable { tp.edit().putBoolean("startRoot", !TermSession.asRoot).apply(); TermSession.start(TermSession.cwd.ifEmpty { home }, !TermSession.asRoot) }.padding(4.dp))
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().onSizeChanged { outW = it.width; outH = it.height }.verticalScroll(scroll).padding(top = 6.dp)) {
            androidx.compose.foundation.text.BasicTextField(
                value = outputValue,
                onValueChange = { outputValue = it },
                readOnly = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = size.sp, fontFamily = TermMono, lineHeight = (size + 3).sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(fg),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // a Linux look: Kali's two-line prompt carries the folder in its first line; the others show it inside "user@host:~$"
        if (lx == "kali") Text(androidx.compose.ui.text.buildAnnotatedString {
            val blue = if (TermSession.asRoot) pal[12] else pal[10]
            withStyle(androidx.compose.ui.text.SpanStyle(color = blue)) { append("┌──(") }
            withStyle(androidx.compose.ui.text.SpanStyle(color = if (TermSession.asRoot) pal[9] else pal[12], fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(if (TermSession.asRoot) "root㉿kali" else "kali㉿kali") }
            withStyle(androidx.compose.ui.text.SpanStyle(color = blue)) { append(")-[") }
            withStyle(androidx.compose.ui.text.SpanStyle(color = fg, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(shortCwd(TermSession.cwd, home)) }
            withStyle(androidx.compose.ui.text.SpanStyle(color = blue)) { append("]") }
        }, fontSize = 13.sp, fontFamily = TermMono, maxLines = 1)
        else if (lx == null) Text(TermSession.cwd, color = Color(0xFF729FCF), fontSize = 11.sp, fontFamily = TermMono, maxLines = 1)
        // with nothing typed the favourites are on offer; typing offers the favourites, the history and the usual commands that start the same (a tap puts it in the line; hold a favourite to drop it)
        val kept = if (cmd.trim().length < 3) emptyList() else TermCommands.all.filter { it.matches(cmd.trim()) && (!it.root || com.umutk.pulse.BuildConfig.ROOT_ALLOWED) }.map { it.lineFor(TermSession.asRoot) }.filter { it != cmd }.take(4)
        val sugg = if (cmd.isBlank()) favs.toList() else (kept + (favs + termHistory + TERM_COMMON).filter { it.startsWith(cmd, true) && !it.equals(cmd, true) }).distinct().take(8)
        // sideways with the keyboard up there is room for the line only, not the offers too
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        val tight = androidx.compose.foundation.layout.WindowInsets.isImeVisible && androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (sugg.isNotEmpty() && !tight) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sugg.forEach { sg ->
                Text((if (sg in favs) "\u2605 " else "") + sg, color = fg, fontSize = 12.sp, fontFamily = TermMono, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF))
                        .pointerInput(sg) { detectTapGestures(onLongPress = { if (sg in favs) { favs.remove(sg); saveFavs() } }, onTap = { cmd = sg }) }
                        .padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
        if (xkeys) Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            listOf(listOf("ESC", "/", "-", "HOME", "↑", "END", "PGUP"), listOf("TAB", "CTRL", "ALT", "←", "↓", "→", "PGDN")).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { k ->
                        val on = (k == "CTRL" && tCtrl) || (k == "ALT" && tAlt)
                        Box(Modifier.weight(1f).height(30.dp).padding(1.dp).clip(RoundedCornerShape(4.dp)).background(if (on) green.copy(alpha = .35f) else Color(0x22FFFFFF)).clickable { xKey(k) }, contentAlignment = Alignment.Center) {
                            Text(k, color = if (on) green else fg, fontSize = if (k.length > 2) 11.sp else 15.sp, fontFamily = TermMono, maxLines = 1)
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (lx == "kali") Text("└─" + if (TermSession.asRoot) "# " else "$ ", color = if (TermSession.asRoot) pal[9] else pal[12], fontSize = 14.sp, fontFamily = TermMono)
            else if (lx != null) Text(androidx.compose.ui.text.buildAnnotatedString {
                // user@host:~$ in the distribution's colours (green and blue on Ubuntu, Debian and Mint alike)
                withStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF8AE234), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(if (TermSession.asRoot) "root@" + termHost(lx).substringAfter('@') else termHost(lx)) }
                append(":")
                withStyle(androidx.compose.ui.text.SpanStyle(color = Color(0xFF729FCF), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(shortCwd(TermSession.cwd, home)) }
                append(if (TermSession.asRoot) "# " else "$ ")
            }, color = fg, fontSize = 14.sp, fontFamily = TermMono, maxLines = 1, modifier = Modifier.widthIn(max = 220.dp), overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            else Text("$ ", color = green, fontSize = 14.sp, fontFamily = TermMono)
            // grows to six lines for a long or pasted command (it went on in one line under the keyboard), then scrolls inside itself
            androidx.compose.foundation.text.BasicTextField(lineV(), { v ->
                    // Ctrl waiting: the letter typed next is the Ctrl key (Ctrl+C stops, Ctrl+L clears ...), not a letter in the line
                    val ins = v.text.length == cmd.length + 1 && v.selection.collapsed && v.selection.start > 0
                    if (tCtrl && ins && ctrlKey(v.text[v.selection.start - 1])) { tCtrl = false; tAlt = false; return@BasicTextField }
                    if (ins) { tCtrl = false; tAlt = false }
                    cmd = v.text; cmdV = v
                }, singleLine = false, maxLines = 6,
                textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 14.sp, fontFamily = TermMono), cursorBrush = androidx.compose.ui.graphics.SolidColor(green),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None, imeAction = androidx.compose.ui.text.input.ImeAction.Go, autoCorrect = false, keyboardType = androidx.compose.ui.text.input.KeyboardType.Ascii),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { go() }), modifier = Modifier.weight(1f))
            // the star keeps this command as a favourite (or takes it away)
            Text(if (cmd.trim().isNotEmpty() && cmd.trim() in favs) "\u2605" else "\u2606", color = if (cmd.trim().isNotEmpty() && cmd.trim() in favs) Color(0xFFFFD54F) else fg, fontSize = 18.sp,
                modifier = Modifier.clickable { val c = cmd.trim(); if (c.isNotEmpty()) { if (c in favs) favs.remove(c) else favs.add(0, c); saveFavs() } }.padding(horizontal = 8.dp, vertical = 4.dp))
            // the last commands, one press back each
            Text("\u2191", color = fg, fontSize = 18.sp, modifier = Modifier.clickable { if (termHistory.isNotEmpty()) { hi = (hi + 1).coerceAtMost(termHistory.lastIndex); cmd = termHistory[hi] } }.padding(8.dp))
        }
    }
}

/**
 * Keeps the terminal's shell running while Pulse is in the background, as Termux does: a notification says a session is open, with Exit and Wake lock on it.
 * No wake lock is taken for a tab unless it is asked for there; it goes with the shell (or at Exit). While a bgrun job runs (a local server, a bot),
 * the service stays up without any tab and holds the wake lock by itself, so the job goes on with the screen off; it lets go when the last job ends.
 */
class TermService : android.app.Service() {
    companion object {
        @Volatile private var inst: TermService? = null
        private val main = android.os.Handler(android.os.Looper.getMainLooper())
        /** Draws the notification again (a job started, ended or printed its address); starts the service when it isn't up. */
        fun refresh(c: android.content.Context) = main.post {
            inst?.show() ?: runCatching { androidx.core.content.ContextCompat.startForegroundService(c, android.content.Intent(c, TermService::class.java)) }
        }
    }
    private var wl: android.os.PowerManager.WakeLock? = null
    /** The wake lock was taken for the background jobs, not by the person: it goes when they end. */
    private var wlForJobs = false
    private val h = android.os.Handler(android.os.Looper.getMainLooper())
    private val check: Runnable = object : Runnable {
        override fun run() {
            if (!TermSession.alive && !PtyTerm.running && !TermJobs.running) stopSelf() else { if (wlForJobs && !TermJobs.running) show(); h.postDelayed(this, 5000) }
        }
    }
    override fun onBind(i: android.content.Intent?): android.os.IBinder? = null
    override fun onCreate() { super.onCreate(); inst = this }
    override fun onStartCommand(i: android.content.Intent?, f: Int, id: Int): Int {
        if (i?.action == "stop") { TermJobs.stopAll(); TermSession.stop(); PtyTerm.closeAll(); stopSelf(); return START_NOT_STICKY }
        if (i?.action == "jobs") TermJobs.stopAll()
        if (i?.action == "open") TermJobs.newestUrl()?.let { TermJobs.open(this, it) }
        if (i?.action == "wake") {
            if (wl == null || wlForJobs) { if (wl == null) wl = newLock(); wlForJobs = false }
            else { runCatching { wl?.release() }; wl = null }
        }
        if (!show()) { stopSelf(); return START_NOT_STICKY }
        h.removeCallbacks(check); h.postDelayed(check, 5000)
        return START_NOT_STICKY
    }
    private fun newLock() = (getSystemService(POWER_SERVICE) as android.os.PowerManager).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "pulse:terminal").apply { setReferenceCounted(false); acquire() }

    /** The notification as things are now; false when Android refused the foreground service. */
    fun show(): Boolean {
        val jobs = TermJobs.count()
        // a background job keeps the phone awake by itself; the lock it took goes with the last job
        if (jobs > 0 && wl == null) { wl = newLock(); wlForJobs = true }
        if (jobs == 0 && wlForJobs) { runCatching { wl?.release() }; wl = null; wlForJobs = false }
        val nm = getSystemService(android.app.NotificationManager::class.java)
        val channel = "terminal_silent"
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(channel, "Terminal", android.app.NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false) })
        fun action(name: String, code: Int) = android.app.PendingIntent.getService(this, code, android.content.Intent(this, TermService::class.java).setAction(name), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val held = wl != null
        val title = if (jobs > 0) com.umutk.pulse.tr("$jobs background job" + (if (jobs > 1) "s" else "") + " running", "$jobs arka plan işi çalışıyor")
            else com.umutk.pulse.tr("Terminal session open", "Terminal oturumu açık")
        val b = androidx.core.app.NotificationCompat.Builder(this, channel).setSmallIcon(com.umutk.pulse.R.drawable.ic_notif_terminal)
            .setContentTitle(title).setContentText(if (held) com.umutk.pulse.tr("Wake lock held", "Uyanık tutuluyor") else com.umutk.pulse.tr("No wake lock", "Wake lock yok"))
            .setOngoing(true).setSilent(true).setOnlyAlertOnce(true)
        if (jobs > 0 && TermJobs.newestUrl() != null) b.addAction(0, com.umutk.pulse.tr("Open", "Aç"), action("open", 3))
        if (jobs > 0) b.addAction(0, com.umutk.pulse.tr("Stop jobs", "İşleri durdur"), action("jobs", 2))
        else b.addAction(0, if (held) com.umutk.pulse.tr("Release wake lock", "Wake lock bırak") else com.umutk.pulse.tr("Wake lock", "Wake lock al"), action("wake", 1))
        b.addAction(0, com.umutk.pulse.tr("Exit", "Çıkış"), action("stop", 0))
        val n = b.build()
        // Android may refuse a foreground service (started while Pulse was in the background, or held back by the system): the terminal goes on
        // without it rather than taking Pulse down
        return try {
            if (android.os.Build.VERSION.SDK_INT >= 34) androidx.core.app.ServiceCompat.startForeground(this, 7301, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(7301, n)
            true
        } catch (e: Throwable) { false }
    }
    override fun onDestroy() { if (inst === this) inst = null; h.removeCallbacks(check); runCatching { wl?.release() }; wl = null; super.onDestroy() }
}
