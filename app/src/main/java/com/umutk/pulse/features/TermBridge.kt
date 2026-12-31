package com.umutk.pulse.features

import android.content.Context
import java.io.InputStream
import java.io.OutputStream

/**
 * The commands Pulse's terminal answers itself, reached from a real shell: neofetch, pkg / apt, adb, shizuku, the termux-* helpers,
 * launcher, busybox-setup, termux. Each is a small script in the terminal's bin folder that runs pulse-cmd (native/termux/pulsecmd.c,
 * shipped as libpulse_cmd.so); pulse-cmd connects to this socket, and what Pulse answers is the program's own output, so pipes,
 * redirections and scripts work with them as with any other command.
 *
 * The socket has an abstract name that changes every time Pulse starts, and only a caller that knows this run's token (given to
 * Pulse's own shells in their environment) is answered.
 */
internal object TermBridge {
    private val rnd = java.security.SecureRandom()
    private fun hex(n: Int) = ByteArray(n).also { rnd.nextBytes(it) }.joinToString("") { "%02x".format(it) }
    val token: String = hex(16)
    val name: String = "pulse.term." + hex(6)
    @Volatile private var server: android.net.LocalServerSocket? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /** Starts the socket once; false when it cannot be opened. */
    @Synchronized fun ensure(ctx: Context): Boolean {
        if (server != null) return true
        val app = ctx.applicationContext
        val s = runCatching { android.net.LocalServerSocket(name) }.getOrNull() ?: return false
        server = s
        Thread({
            while (true) {
                val c = try { s.accept() } catch (e: Throwable) { break }
                Thread({ runCatching { serve(app, c) }; runCatching { c.close() } }, "pulse-cmd").start()
            }
            server = null
        }, "pulse-term-bridge").apply { isDaemon = true }.start()
        return true
    }

    /** One caller's answer: frames of output, then its exit code. */
    class Out(private val o: OutputStream) {
        @Volatile var closed = false
        @Synchronized private fun frame(type: Char, b: ByteArray, off: Int = 0, len: Int = b.size) {
            if (closed) return
            try {
                o.write(byteArrayOf(type.code.toByte(), (len ushr 24).toByte(), (len ushr 16).toByte(), (len ushr 8).toByte(), len.toByte()))
                if (len > 0) o.write(b, off, len)
                o.flush()
            } catch (e: Throwable) { closed = true }
        }
        fun bytes(b: ByteArray, len: Int, err: Boolean = false) = frame(if (err) 'e' else 'o', b, 0, len)
        /** A line (or lines) of text: a missing line end is added, as the old terminal did. */
        fun line(s: String) { if (s.isEmpty()) return; val t = if (s.endsWith("\n")) s else s + "\n"; frame('o', t.toByteArray()) }
        fun raw(s: String) { if (s.isNotEmpty()) frame('o', s.toByteArray()) }
        fun err(s: String) { if (s.isNotEmpty()) frame('e', (if (s.endsWith("\n")) s else s + "\n").toByteArray()) }
        fun wantInput() = frame('i', ByteArray(0))
        fun exit(code: Int) { frame('x', byteArrayOf(code.toByte())); closed = true }
    }

    private fun readStr(i: InputStream): String {
        val b = java.io.ByteArrayOutputStream()
        while (true) { val c = i.read(); if (c < 0) throw java.io.EOFException(); if (c == 0) break; b.write(c); if (b.size() > 65536) throw java.io.IOException("too long") }
        return b.toString("UTF-8")
    }

    private fun serve(ctx: Context, sock: android.net.LocalSocket) {
        val i = sock.inputStream
        val magic = ByteArray(6); var got = 0
        while (got < 6) { val n = i.read(magic, got, 6 - got); if (n < 0) return; got += n }
        if (String(magic) != "PCMD1\n") return
        if (readStr(i) != token) return
        val cwd = readStr(i)
        val cols = readStr(i).toIntOrNull() ?: 0
        readStr(i) // rows
        readStr(i) // stdout is a terminal
        val count = readStr(i).toIntOrNull()?.coerceIn(0, 4096) ?: 0
        val args = List(count) { readStr(i) }
        val out = Out(sock.outputStream)
        val code = try { answer(ctx, args.firstOrNull().orEmpty(), args.drop(1), cwd, cols, i, out) } catch (e: Throwable) { out.err("pulse: ${e.message ?: e.javaClass.simpleName}"); 1 }
        out.exit(code)
    }

    /** Runs [block] on the main thread and waits for its answer (toasts, the clipboard and starting activities need it). */
    private fun <T> onMain(block: () -> T): T {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) return block()
        val latch = java.util.concurrent.CountDownLatch(1)
        var r: Result<T>? = null
        main.post { r = runCatching(block); latch.countDown() }
        latch.await()
        return r!!.getOrThrow()
    }

    /** Waits for work that calls back when done (pkg, busybox). */
    private fun waitFor(start: (done: () -> Unit) -> Unit) {
        val latch = java.util.concurrent.CountDownLatch(1)
        start { latch.countDown() }
        latch.await()
    }

    private fun quote(a: String) = if (a.isNotEmpty() && a.all { it.isLetterOrDigit() || it in "-_./=:@%+," }) a else "'" + a.replace("'", "'\\''") + "'"

    /** [look]: the terminal's look ("win:<id>", "lx:<distro>" or empty). The exit code is the command's. */
    private fun answer(ctx: Context, look: String, args: List<String>, cwd: String, cols: Int, input: InputStream, out: Out): Int {
        val cmd = args.firstOrNull() ?: return 2
        val rest = args.drop(1)
        val line = args.joinToString(" ")
        val home = TermSessionHome.home(ctx).absolutePath
        when (cmd) {
            "neofetch" -> {
                val lx = look.removePrefix("lx:").takeIf { look.startsWith("lx:") }
                val win = look.removePrefix("win:").takeIf { look.startsWith("win:") }
                out.line(neofetchOut(ctx, win, if (cols > 0) cols else 80, neofetchDistro(line) ?: lx, NeofetchText.accent(neofetchDistro(line)?.let { "lx:$it" } ?: look))); return 0
            }
            "color" -> { val (t, ok) = NfAccent.command(ctx, rest); if (t.isNotEmpty()) out.line(t); return if (ok) 0 else 1 }
            "anr" -> { out.line(AnrLog.report(rest.joinToString(" "))); return 0 }
            "pkg", "apt", "apt-get" -> {
                if (rest.getOrNull(0) in setOf("install", "add") && "busybox" in rest.drop(1)) {
                    waitFor { done -> TermBusybox.install(ctx, home, { out.raw(it) }, done) }
                    if (rest.drop(1).none { it != "busybox" && !it.startsWith("-") }) return 0
                }
                var ok = true
                waitFor { done -> if (!TermPkg.handle(ctx, line.replace(Regex("(^|\\s)busybox(\\s|$)"), " "), { out.raw(it) }) { done() }) { ok = false; done() } }
                return if (ok) 0 else 1
            }
            "adb" -> {
                var code = 0
                TermTools.adb(line, { out.line(it) }, { c -> code = priv(c, cwd, out) }) { code = shizukuShell(cwd, input, out) }
                return code
            }
            "shizuku" -> return shizukuShell(cwd, input, out)
            // pm, am, settings, dumpsys … in the ordinary shell: run as the Shizuku shell user (or root); 125 asks the script to run the phone's own
            "priv" -> {
                if (privileged()) return priv(rest.joinToString(" ") { quote(it) }, cwd, out)
                if (rest.firstOrNull() == "logcat") out.err(TermTools.NEEDS)
                return 125
            }
            // su in the Linux tab: the phone's su is not in sight there, so it is run here
            "su" -> {
                val i = rest.indexOfFirst { it == "-c" || it == "--command" }
                val c = if (i >= 0) rest.drop(i + 1).joinToString(" ") else null
                val root = com.umutk.pulse.Shell.root == true || com.umutk.pulse.Shell.detectRoot()
                if (!root) {
                    if (!com.umutk.pulse.Shell.shizukuOk()) { out.err("su: no root on this phone, or it was not given to Pulse"); return 1 }
                    out.err("su: no root; run as the shell user (Shizuku)")
                }
                return if (c != null) priv(c, cwd, out, root) else shizukuShell(cwd, input, out, root)
            }
            "launcher" -> {
                if (rest.firstOrNull() != "look") { out.err("usage: launcher look [id]"); return 2 }
                out.line(com.umutk.pulse.extras.launcher.LauncherPrefs.lookCommand(ctx, rest.drop(1).joinToString(" "))); return 0
            }
            "busybox-setup" -> {
                val l = TermBusybox.setupLine(ctx) ?: run { out.err("busybox is not downloaded yet: pkg install busybox"); return 1 }
                out.raw(l + "\n"); return 0
            }
            // the line that runs a command (or the shell) of the Linux environment from the phone's shell: the shell function 'linux',
            // and node, npm and npm's commands through it; the environment is set up first when it isn't yet
            "linux-line" -> {
                if (!LinuxEnv.supported(ctx)) { out.err("linux: this build has no PRoot, so the Linux environment can't run"); return 1 }
                if (!LinuxEnv.ready(ctx)) {
                    out.err("Setting up the Linux environment (once, about 30 MB) …")
                    if (!LinuxEnv.install(ctx) { out.err(it.trimEnd('\n')) }) return 1
                }
                val cmd = if (rest.isEmpty()) null else rest.joinToString(" ") { quote(it) }
                out.raw(LinuxEnv.line(ctx, look, cmd, wd = cwd.takeIf { java.io.File(it).isDirectory }) + "\n"); return 0
            }
            // distro: Linux systems brought in from an archive, a folder or Termux (Distros); distro-line is what 'distro login' evaluates
            "distro", "proot-distro" -> return Distros.command(ctx, rest, cwd, out)
            "distro-line" -> return Distros.lineCommand(ctx, rest, look, cwd, out)
            // bgrun: a command that goes on in the background, without a tab (TermJobs)
            "bgrun" -> return TermJobs.command(ctx, rest, cwd, out)
            // the line that opens Termux's own bash through root, run by the shell function 'termux'
            "termux-line" -> {
                val l = TermuxBridge.shellLine() ?: run { out.err(TermuxBridge.why(ctx).takeIf { com.umutk.pulse.Shell.root == true } ?: "termux: opening Termux's own shell needs root and Termux"); return 1 }
                out.raw(l + "\n"); return 0
            }
            else -> {
                if (cmd.startsWith("termux-")) {
                    val r = onMain { TermuxBridge.builtinOut(ctx, line, home, cwd) } ?: run { out.err("$cmd: not available"); return 127 }
                    out.line(r); return 0
                }
                out.err("pulse: unknown command $cmd"); return 127
            }
        }
    }

    /** Runs [cmd] as the Shizuku shell user, or as root, with its output streamed back; the exit code is the command's. */
    private fun privileged() = TermTools.privileged() || (com.umutk.pulse.Shell.root == null && com.umutk.pulse.Shell.detectRoot())

    private fun priv(cmd: String, cwd: String, out: Out, asRoot: Boolean = false): Int {
        val line = "cd ${quote(cwd)} 2>/dev/null; $cmd"
        val p = when {
            !asRoot && com.umutk.pulse.Shell.shizukuOk() -> rikka.shizuku.Shizuku.newProcess(arrayOf("sh", "-c", line), null, null)
            com.umutk.pulse.Shell.root == true -> ProcessBuilder(com.umutk.pulse.Shell.su, "-c", line).start()
            else -> { out.err(TermTools.NEEDS); return 1 }
        }
        val t = Thread { pump(p.errorStream, out, true) }.apply { start() }
        pump(p.inputStream, out, false)
        // the caller is gone (Ctrl+C on a log that never ends): the command ends too
        if (out.closed) { runCatching { p.destroy() }; return 130 }
        t.join()
        return runCatching { p.waitFor() }.getOrDefault(1)
    }

    private fun pump(i: InputStream, out: Out, err: Boolean) {
        val b = ByteArray(8192)
        while (true) { val n = try { i.read(b) } catch (e: Throwable) { -1 }; if (n < 0) break; out.bytes(b, n, err); if (out.closed) break }
    }

    /** The Shizuku shell user's own shell (what `adb shell` is), relayed: what is typed goes in, its output comes back, until it ends or the caller goes. */
    private fun shizukuShell(cwd: String, input: InputStream, out: Out, asRoot: Boolean = false): Int {
        val p = when {
            asRoot -> ProcessBuilder(com.umutk.pulse.Shell.su).start()
            com.umutk.pulse.Shell.shizukuOk() -> rikka.shizuku.Shizuku.newProcess(arrayOf("sh", "-i"), null, null)
            com.umutk.pulse.Shell.root == true -> ProcessBuilder(com.umutk.pulse.Shell.su).start().also { out.line("Shizuku is not running; this is the root shell.") }
            else -> { out.err(TermTools.NEEDS); return 1 }
        }
        if (!asRoot) out.line("Shizuku shell (shell user): pm, am, settings, dumpsys, cmd work here. 'exit' comes back.")
        runCatching { p.outputStream.apply { write("cd ${quote(cwd)} 2>/dev/null; ${TermBusybox.pathLine()}\n".toByteArray()); flush() } }
        out.wantInput()
        // what is typed goes to the shell; when the caller goes (Ctrl+C, the tab closed) the shell is ended
        val feeder = Thread {
            val b = ByteArray(4096)
            while (true) {
                val n = try { input.read(b) } catch (e: Throwable) { -1 }
                if (n < 0) { runCatching { p.outputStream.close() }; runCatching { p.destroy() }; break }
                runCatching { p.outputStream.write(b, 0, n); p.outputStream.flush() }
            }
        }.apply { isDaemon = true; start() }
        val t = Thread { pump(p.errorStream, out, true) }.apply { start() }
        pump(p.inputStream, out, false)
        t.join()
        feeder.interrupt()
        return runCatching { p.waitFor() }.getOrDefault(0)
    }
}
