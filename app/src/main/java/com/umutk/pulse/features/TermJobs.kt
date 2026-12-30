package com.umutk.pulse.features

import android.content.Context
import java.io.File

/**
 * bgrun: long-running commands of the terminal (a local web server such as `dsh web`, a bot, a build) that go on without a terminal tab.
 * Each one is Pulse's own child process, kept alive by the terminal's foreground service, which holds the wake lock while any of them runs,
 * so neither closing the tab nor the phone sleeping stops it. What it prints goes to a log in Pulse's private files (a server's first line
 * can carry its login token, and Download can be read by every app with storage access); the first local address it prints
 * (http://127.0.0.1:…) is kept, for `bgrun open` and the notification's Open button.
 *
 * A command of the Linux environment (node, npm and what npm installed, anything of its pkg) runs there, under PRoot; any other in the
 * phone's own shell with Pulse's packages.
 */
internal object TermJobs {
    class Job(val id: Int, val cmd: String, val cwd: String, val linux: Boolean, val log: File, val proc: Process, val pid: Long, val started: Long) {
        @Volatile var url: String? = null
        @Volatile var exit: Int? = null
    }

    private val jobs = java.util.concurrent.CopyOnWriteArrayList<Job>()
    private val next = java.util.concurrent.atomic.AtomicInteger(1)
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    val running: Boolean get() = jobs.any { it.exit == null }
    fun count(): Int = jobs.count { it.exit == null }
    fun newestUrl(): String? = jobs.lastOrNull { it.exit == null && it.url != null }?.url

    private fun logDir(c: Context) = File(c.noBackupFilesDir, "bgrun").apply { mkdirs() }
    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
    private val ANSI = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]|\u001B\\][^\u0007]*\u0007")
    private val URL = Regex("https?://(?:127\\.0\\.0\\.1|localhost|\\[::1\\])(?::\\d+)?[^\\s\"'<>\u001B]*")

    /** Whether [first] is a program of the Linux environment (node, npm, a command npm installed …) rather than of the phone. */
    fun isLinuxCommand(c: Context, first: String): Boolean {
        if (first.isEmpty() || '/' in first || !LinuxEnv.ready(c)) return false
        if (File("/system/bin/$first").exists()) return false
        return listOf("bin", "opt/node/bin", "opt/npm/bin").any { d -> runCatching { android.system.Os.lstat(File(LinuxEnv.prefix(c), "$d/$first").path); true }.getOrDefault(false) }
    }

    fun start(c: Context, cmd: String, cwd: String, linux: Boolean): Job {
        val app = c.applicationContext
        val id = next.getAndIncrement()
        val log = File(logDir(app), "job-$id.log").apply { delete(); File(path + ".1").delete() }
        val pb = if (linux) {
            ProcessBuilder("/system/bin/sh", "-c", LinuxEnv.line(app, "", cmd, wd = cwd)).also { it.environment()["PATH"] = "/system/bin" }
        } else {
            val home = TermSessionHome.home(app).path
            // the packages' aliases are read on a line of their own, so the command after them is read with them in place
            ProcessBuilder("/system/bin/sh", "-c", "cd ${q(cwd)} 2>/dev/null\n[ -f ${q("$home/.pkg_env.sh")} ] && . ${q("$home/.pkg_env.sh")}\n$cmd")
                .also { it.environment().putAll(PtyTerm.shellEnv(app, home)) }
        }
        pb.redirectErrorStream(true)
        if (File(cwd).isDirectory && !linux) pb.directory(File(cwd))
        val p = pb.start()
        // nothing is typed into a job: its input ends at once
        runCatching { p.outputStream.close() }
        val pid = runCatching { p.javaClass.getDeclaredField("pid").apply { isAccessible = true }.getInt(p).toLong() }
            .recoverCatching { p.javaClass.getDeclaredField("pid").apply { isAccessible = true }.getLong(p) }.getOrDefault(-1L)
        val job = Job(id, cmd, cwd, linux, log, p, pid, System.currentTimeMillis())
        jobs += job
        Thread({ pump(app, job) }, "bgrun-$id").start()
        TermService.refresh(app)
        return job
    }

    /** Copies the job's output into its log (a log past 4 MB starts again, the old part kept as .1) and looks for its local address. */
    private fun pump(c: Context, j: Job) {
        var o = runCatching { j.log.outputStream() }.getOrNull()
        var written = 0L; var tail = ""
        try {
            val b = ByteArray(8192)
            val i = j.proc.inputStream
            while (true) {
                val n = try { i.read(b) } catch (e: Throwable) { -1 }
                if (n < 0) break
                runCatching { o?.write(b, 0, n); o?.flush() }
                written += n
                if (written > 4L * 1024 * 1024) {
                    runCatching { o?.close() }; runCatching { j.log.renameTo(File(j.log.path + ".1")) }
                    o = runCatching { j.log.outputStream() }.getOrNull(); written = 0
                }
                if (j.url == null) {
                    val t = (tail + String(b, 0, n, Charsets.UTF_8)).replace(ANSI, "")
                    URL.find(t)?.let { m -> j.url = m.value.trimEnd('.', ',', ')', ']'); TermService.refresh(c) }
                    tail = t.takeLast(400)
                }
            }
        } finally { runCatching { o?.close() } }
        j.exit = runCatching { j.proc.waitFor() }.getOrDefault(-1)
        TermService.refresh(c)
    }

    /** The job and every process it started (a shell's children, PRoot's programs), ended: TERM first, KILL for what is left. */
    fun stop(j: Job) {
        if (j.exit != null) return
        val all = if (j.pid > 0) descendants(j.pid) + j.pid else emptyList()
        all.forEach { runCatching { android.os.Process.sendSignal(it.toInt(), 15) } }
        runCatching { j.proc.destroy() }
        Thread {
            Thread.sleep(3000)
            all.filter { File("/proc/$it").exists() }.forEach { runCatching { android.os.Process.sendSignal(it.toInt(), 9) } }
        }.start()
    }

    fun stopAll() = jobs.forEach { stop(it) }

    private fun descendants(root: Long): List<Long> {
        val kids = HashMap<Long, MutableList<Long>>()
        File("/proc").listFiles()?.forEach { d ->
            val pid = d.name.toLongOrNull() ?: return@forEach
            val st = runCatching { File(d, "stat").readText() }.getOrNull() ?: return@forEach
            val ppid = st.substringAfterLast(')').trim().split(' ').getOrNull(1)?.toLongOrNull() ?: return@forEach
            kids.getOrPut(ppid) { mutableListOf() } += pid
        }
        val out = ArrayList<Long>(); val todo = ArrayDeque<Long>().apply { add(root) }
        while (todo.isNotEmpty()) { val x = todo.removeLast(); kids[x]?.forEach { if (it !in out) { out += it; todo.add(it) } } }
        return out.reversed()
    }

    fun open(c: Context, url: String) = main.post {
        runCatching { c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun age(ms: Long): String { val s = (System.currentTimeMillis() - ms) / 1000; return if (s < 60) "${s}s" else if (s < 3600) "${s / 60}m" else "${s / 3600}h${(s % 3600) / 60}m" }

    private const val USAGE = "usage: bgrun <command …>        run in the background (survives the tab and the screen going off)\n" +
        "       bgrun                    list the jobs\n" +
        "       bgrun log <id> [lines]   what a job printed\n" +
        "       bgrun open <id>          open the local address it printed\n" +
        "       bgrun stop <id|all>      end a job\n" +
        "       bgrun --linux|--sh <command …>  pick where it runs (default: node, npm and npm's commands run in Linux)\n"

    /** The bgrun command, as the terminal's bridge answers it. */
    fun command(c: Context, args0: List<String>, cwd: String, out: TermBridge.Out): Int {
        val app = c.applicationContext
        // typed in a Linux tab: what it starts runs there too
        val fromLinux = args0.firstOrNull() == "--from-linux"
        val args = if (fromLinux) args0.drop(1) else args0
        fun find(a: String?): Job? = (a?.toIntOrNull() ?: jobs.lastOrNull()?.id)?.let { n -> jobs.firstOrNull { it.id == n } }
        when (args.firstOrNull()) {
            null, "list", "ls", "jobs" -> {
                if (jobs.isEmpty()) { out.line("no background jobs. " + USAGE.lineSequence().first()); return 0 }
                jobs.forEach { j ->
                    val st = j.exit?.let { "exit $it" } ?: "running ${age(j.started)}"
                    out.line("[${j.id}] $st${if (j.linux) " (linux)" else ""}  ${j.cmd}" + (j.url?.let { "\n     $it" } ?: ""))
                }
                return 0
            }
            "help", "-h", "--help" -> { out.raw(USAGE); return 0 }
            "stop", "kill" -> {
                val a = args.getOrNull(1)
                if (a == "all") { stopAll(); out.line("stopping every job"); return 0 }
                val j = find(a) ?: run { out.err("bgrun: no such job"); return 1 }
                stop(j); out.line("[${j.id}] stopping"); return 0
            }
            "log", "logs" -> {
                val j = find(args.getOrNull(1)) ?: run { out.err("bgrun: no such job"); return 1 }
                val n = args.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 5000) ?: 60
                val lines = runCatching { j.log.readLines() }.getOrDefault(emptyList())
                out.raw(lines.takeLast(n).joinToString("\n").let { if (it.isEmpty()) "" else it + "\n" })
                return 0
            }
            "open" -> {
                val j = find(args.getOrNull(1)) ?: run { out.err("bgrun: no such job"); return 1 }
                val u = j.url ?: run { out.err("bgrun: [${j.id}] has printed no local address yet (bgrun log ${j.id})"); return 1 }
                open(app, u); out.line("opening $u"); return 0
            }
            "clear" -> { jobs.removeAll { it.exit != null }; return 0 }
        }
        var words = args
        var where: Boolean? = null
        when (words.firstOrNull()) { "--linux" -> { where = true; words = words.drop(1) }; "--sh" -> { where = false; words = words.drop(1) } }
        if (words.firstOrNull() == "--") words = words.drop(1)
        if (words.isEmpty()) { out.raw(USAGE); return 2 }
        val linux = where ?: (fromLinux || isLinuxCommand(app, words[0]))
        if (linux && !LinuxEnv.ready(app)) { out.err("bgrun: the Linux environment isn't set up yet (pkg install nodejs sets it up)"); return 1 }
        val line = if (words.size == 1) words[0] else words.joinToString(" ") { w -> if (w.isNotEmpty() && w.all { it.isLetterOrDigit() || it in "-_./=:@%+," }) w else q(w) }
        val j = try { start(app, line, cwd, linux) } catch (e: Throwable) { out.err("bgrun: ${e.message ?: e.javaClass.simpleName}"); return 1 }
        out.line("[${j.id}] started${if (linux) " in Linux" else ""}: $line")
        // a server says where it listens within a few seconds: that address is shown here
        val until = System.currentTimeMillis() + 15_000
        while (j.url == null && j.exit == null && System.currentTimeMillis() < until && !out.closed) Thread.sleep(250)
        j.url?.let { out.line("     $it\n     bgrun open ${j.id}  ·  bgrun log ${j.id}  ·  bgrun stop ${j.id}") }
            ?: j.exit?.let { out.line("[${j.id}] ended at once (exit $it):"); runCatching { j.log.readLines().takeLast(20).forEach { l -> out.line(l) } } }
            ?: out.line("     bgrun log ${j.id}  ·  bgrun stop ${j.id}")
        return 0
    }
}
