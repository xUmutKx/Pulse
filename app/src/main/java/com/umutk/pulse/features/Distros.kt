package com.umutk.pulse.features

import android.content.Context
import java.io.File

/**
 * Linux systems brought in from elsewhere: a root file system as a tar archive (proot-distro's, Andronix's, a distribution's own
 * "rootfs" or "minirootfs" for arm64 …), a folder, or one of Termux's proot-distro installs (through root), unpacked into Pulse's
 * files and run with PRoot the way Kali is ([KaliRoot]): `distro import`, `distro login`, `distro list`, `distro remove`.
 *
 * It has to be unpacked into Pulse's own files: Android runs no program from Download or any other shared folder, and that storage
 * keeps no links and no file modes, so a system unpacked there has lost them already (a tar archive of it still has them).
 * The Linux environment's tar, xz, gzip and zstd do the unpacking ([LinuxEnv]), so that one is set up first.
 */
internal object Distros {
    private val NAME = Regex("[a-z0-9][a-z0-9._-]{0,31}")
    fun base(c: Context) = File(LinuxEnv.base(c), "distros")
    fun dir(c: Context, n: String) = File(base(c), n)
    private fun mark(r: File) = File(r, ".pulse-distro")
    fun list(c: Context): List<String> = base(c).listFiles()?.filter { it.isDirectory && mark(it).isFile }?.map { it.name }?.sorted().orEmpty()
    fun has(c: Context, n: String) = NAME.matches(n) && mark(dir(c, n)).isFile

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"
    private const val TERMUX_PD = "/data/data/com.termux/files/usr/var/lib/proot-distro/installed-rootfs"

    /** The shell the system has: bash when it is there, else sh. */
    private fun shell(r: File) = listOf("bin/bash", "usr/bin/bash", "bin/zsh", "usr/bin/zsh").firstOrNull { File(r, it).exists() || isLink(File(r, it)) }?.let { "/$it" } ?: "/bin/sh"
    private fun isLink(f: File) = runCatching { android.system.OsConstants.S_ISLNK(android.system.Os.lstat(f.path).st_mode) }.getOrDefault(false)

    /** The command line that runs [cmd] (its login shell when null) in the system [n], for /system/bin/sh -c; [work] is seen as ~/Pulse. */
    fun line(c: Context, n: String, cmd: String? = null, work: String? = null): String {
        val r = dir(c, n).path
        val sh = shell(File(r))
        if (work != null) File(r, "root/Pulse").mkdirs()
        val vars = linkedMapOf("HOME" to "/root", "USER" to "root", "LOGNAME" to "root", "SHELL" to sh, "LANG" to "C.UTF-8", "TERM" to "xterm-256color", "COLORTERM" to "truecolor",
            "TMPDIR" to "/tmp", "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/usr/games:/root/.local/bin",
            "PULSE_SOCK" to TermBridge.name, "PULSE_TOKEN" to TermBridge.token, "UV_USE_IO_URING" to "0")
        val p = listOf(LinuxEnv.proot(c).path, "--kill-on-exit", "--link2symlink", "--sysvipc", "-0",
            "--kernel-release=\\Linux\\$n\\6.12.0-pulse\\#1 SMP PREEMPT_DYNAMIC\\${System.getProperty("os.arch") ?: "aarch64"}\\localdomain\\-1\\", "-r", r,
            "-b", "$r:$r", "-b", "/dev", "-b", "/dev/urandom:/dev/random", "-b", "/proc", "-b", "/proc/self/fd:/dev/fd", "-b", "/sys", "-b", "/sdcard", "-b", "/storage") +
            (if (work != null) listOf("-b", "$work:/root/Pulse") else emptyList()) + listOf("-w", "/root", "/usr/bin/env", "-i") + vars.map { "${it.key}=${it.value}" } +
            (if (cmd == null) listOf(sh, "-l") else listOf("/bin/sh", "-c", cmd))
        val pv = LinuxEnv.prootVars(c) + mapOf("PROOT_L2S_DIR" to File(r, ".l2s").apply { mkdirs() }.path)
        return "export " + pv.entries.joinToString(" ") { "${it.key}=${q(it.value)}" } + "; exec " + p.joinToString(" ") { q(it) }
    }

    /** Termux's proot-distro installs (seen through root; Termux keeps them in its own private folder). */
    fun termuxList(): List<String> {
        if (com.umutk.pulse.Shell.root != true && !com.umutk.pulse.Shell.detectRoot()) return emptyList()
        return runCatching { ProcessBuilder(com.umutk.pulse.Shell.su, "-c", "ls $TERMUX_PD").start().let { p -> p.inputStream.bufferedReader().readLines().also { p.waitFor() } } }
            .getOrDefault(emptyList()).map { it.trim() }.filter { NAME.matches(it) }
    }

    /** The processor an ELF file was made for, as TermPkg.arch names it; null when [f] is no ELF. */
    private fun elfArch(f: File): String? = runCatching {
        f.inputStream().use { i -> val h = ByteArray(20); if (i.read(h) < 20 || h[0] != 0x7f.toByte() || h[1] != 'E'.code.toByte()) return null
            when ((h[18].toInt() and 0xff) or ((h[19].toInt() and 0xff) shl 8)) { 0xB7 -> "aarch64"; 0x3E -> "x86_64"; 0x28 -> "arm"; 0x03 -> "i686"; else -> "other" } }
    }.getOrNull()

    /** The real file of /usr/bin/env (or /bin/sh) in [r], links followed inside the system, not on the phone. */
    private fun program(r: File): File? {
        for (start in listOf("usr/bin/env", "bin/sh", "usr/bin/sh", "bin/busybox")) {
            var rel = start
            repeat(10) {
                val f = File(r, rel)
                val t = runCatching { if (isLink(f)) android.system.Os.readlink(f.path) else null }.getOrNull() ?: return@repeat
                rel = if (t.startsWith("/")) t.removePrefix("/") else File(File(rel).parent ?: "", t).normalize().path
            }
            File(r, rel).takeIf { it.isFile }?.let { return it }
        }
        return null
    }

    /** Where the system's own folders are in [stage]: the stage itself, or the one folder the archive put them in (proot-distro's archives do). */
    private fun root(stage: File): File? {
        fun looks(d: File) = File(d, "etc").isDirectory && (File(d, "usr").isDirectory || File(d, "bin").exists())
        if (looks(stage)) return stage
        val kids = stage.listFiles()?.filter { it.isDirectory } ?: return null
        kids.firstOrNull(::looks)?.let { return it }
        return kids.singleOrNull()?.listFiles()?.filter { it.isDirectory }?.firstOrNull(::looks)
    }

    /** What every system needs here: name servers, apt without its sandbox user, a sudo that needs no setuid, /tmp. */
    private fun settle(r: File) {
        fun put(path: String, text: String, run: Boolean = false) { val f = File(r, path); f.parentFile?.mkdirs(); runCatching { f.delete(); f.writeText(text); if (run) f.setExecutable(true, false) } }
        put("etc/resolv.conf", "nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        if (File(r, "etc/apt").isDirectory) put("etc/apt/apt.conf.d/99pulse", "APT::Sandbox::User \"root\";\nAcquire::Retries \"3\";\n")
        if (!File(r, "usr/bin/sudo").exists() && !isLink(File(r, "usr/bin/sudo")))
            put("usr/local/bin/sudo", "#!/bin/sh\n# already root in here\nwhile [ \$# -gt 0 ]; do case \"\$1\" in -u|-g) shift 2;; -*) shift;; *=*) export \"\$1\"; shift;; *) break;; esac; done\n[ \$# -eq 0 ] && exec \${SHELL:-/bin/sh}\nexec \"\$@\"\n", true)
        File(r, "tmp").mkdirs(); File(r, "root").mkdirs(); runCatching { File(r, "root/.hushlogin").writeText("") }
        // no service may start in here: there is no init to look after it
        if (File(r, "usr/sbin").isDirectory) put("usr/sbin/policy-rc.d", "#!/bin/sh\nexit 101\n", true)
    }

    private fun wipe(c: Context, f: File) { if (f.exists() && f.canonicalPath.startsWith(base(c).canonicalPath + "/")) runCatching { ProcessBuilder("/system/bin/sh", "-c", "chmod -R u+rwX ${q(f.path)} 2>/dev/null; rm -rf ${q(f.path)}").start().waitFor() } }

    fun remove(c: Context, n: String): Boolean { if (!has(c, n)) return false; wipe(c, dir(c, n)); return true }

    private fun nameFor(src: String): String {
        val b = src.substringAfterLast('/').substringAfter("termux:").lowercase()
            .replace(Regex("\\.(tar(\\.(gz|xz|bz2|zst|lz4))?|tgz|txz|tbz2?|tzst)$"), "")
            .replace(Regex("[^a-z0-9._-]+"), "-").trim('-', '.', '_')
        val short = b.split('-').firstOrNull { it.isNotEmpty() && it.first().isLetter() } ?: b
        return short.take(32).ifEmpty { "linux" }
    }

    /** Unpacks [src] (an archive, a folder, or termux:<name>) as the system [name]; [out] gets the progress. True when it can be opened. */
    fun import(c: Context, src: String, name: String?, out: (String) -> Unit): Boolean {
        if (!LinuxEnv.supported(c)) { out("distro: this build has no PRoot\n"); return false }
        if (!LinuxEnv.ready(c)) { out("The Linux environment unpacks it: setting it up once …\n"); if (!LinuxEnv.install(c, out)) return false }
        val n = (name ?: nameFor(src)).lowercase()
        if (!NAME.matches(n)) { out("distro: the name may have a-z, 0-9, . _ - (up to 32)\n"); return false }
        if (has(c, n)) { out("distro: $n is already here (distro remove $n first, or give another name)\n"); return false }
        val termux = src.startsWith("termux:")
        val file = File(src)
        if (!termux && !file.exists()) { out("distro: $src was not found\n"); return false }
        val need = if (file.isFile) file.length() * 4 else 1_500_000_000L
        if (LinuxEnv.base(c).usableSpace < need) { out("distro: not enough free space (about ${need / 1_000_000} MB needed)\n"); return false }
        // unpacked straight into its place: PRoot keeps a hard link of the archive as a link to that very path, so the folder can't be moved after
        val dst = dir(c, n); wipe(c, dst); dst.mkdirs()
        LinuxEnv.setBusy(true)
        try {
            val st = q(dst.path)
            val ex = "--no-same-owner --exclude='dev/*' --exclude='*/dev/*'"
            when {
                termux -> {
                    val pd = src.removePrefix("termux:")
                    if (!NAME.matches(pd)) { out("distro: no such Termux system\n"); wipe(c, dst); return false }
                    if (com.umutk.pulse.Shell.root != true && !com.umutk.pulse.Shell.detectRoot()) { out("distro: Termux keeps its systems in its private folder; reading them needs root\n"); wipe(c, dst); return false }
                    out("Copying $TERMUX_PD/$pd (through root) …\n")
                    val inner = LinuxEnv.line(c, "", "tar -xf - -C $st $ex 2>&1 | tail -5")
                    val pb = ProcessBuilder("/system/bin/sh", "-c", "${q(com.umutk.pulse.Shell.su)} -c ${q("tar -C ${q("$TERMUX_PD/$pd")} -cf - .")} | ( $inner )").redirectErrorStream(true)
                    pb.environment()["PATH"] = "/system/bin"
                    val p = pb.start(); p.outputStream.close(); p.inputStream.bufferedReader().forEachLine { out(it + "\n") }; p.waitFor()
                }
                file.isDirectory -> {
                    out("Copying the folder … (a system unpacked in Download has lost its links: a tar archive of it is the safe way)\n")
                    LinuxEnv.exec(c, "", "cp -a ${q(file.path)}/. $st/ 2>&1 | tail -5; true") { out(it) }
                }
                else -> {
                    val lower = file.name.lowercase()
                    val t = when {
                        lower.endsWith(".zst") || lower.endsWith(".tzst") -> "command -v zstd >/dev/null || pkg install -y zstd >/dev/null; tar --zstd"
                        lower.endsWith(".lz4") -> "command -v lz4 >/dev/null || pkg install -y lz4 >/dev/null; tar -I lz4"
                        else -> "command -v xz >/dev/null || pkg install -y xz-utils >/dev/null; tar"   // tar finds gzip, xz and bzip2 by itself
                    }
                    val f = q(file.path)
                    out("Unpacking ${file.name} (${file.length() / 1_000_000} MB) …\n"); LinuxEnv.setProgress("Unpacking")
                    // how many folders the archive puts around the system (proot-distro's put one): its first entries tell
                    val strip = "top=0; for e in \$($t -tf $f 2>/dev/null | head -n 400 | sed 's|^\\./||'); do case \"\$e\" in etc/*|usr/*|bin|bin/*) top=0; break ;; */etc/*|*/usr/*) top=1 ;; esac; done"
                    LinuxEnv.exec(c, "", "export DEBIAN_FRONTEND=noninteractive; $strip; $t -xf $f -C $st --strip-components=\$top $ex 2>&1 | grep -v 'Cannot mknod\\|Exiting with failure' | tail -5; chmod -R u+rwX $st 2>/dev/null; true") { out(it) }
                }
            }
            val r = root(dst)
            if (r == null || r != dst) { out("distro: this is no Linux root file system (no etc and usr at its top)\n"); wipe(c, dst); return false }
            val prog = program(r)
            if (prog == null) { out("distro: no /usr/bin/env or /bin/sh in it" + (if (file.isDirectory) ": the folder lost its links on the shared storage; import a tar archive of it instead" else "") + "\n"); wipe(c, dst); return false }
            val a = elfArch(prog); val mine = TermPkg.arch()
            if (a != null && a != "other" && mine != null && a != mine && !(mine == "aarch64" && a == "arm")) {
                out("distro: it is made for $a, this phone runs $mine programs: get the $mine (arm64) build of it\n"); wipe(c, dst); return false
            }
            settle(r)
            mark(dst).writeText("from=$src\n")
            out("$n is ready: distro login $n\n")
            return true
        } catch (e: Throwable) { out("distro: ${e.message ?: e.javaClass.simpleName}\n"); wipe(c, dst); return false
        } finally { LinuxEnv.setBusy(false); LinuxEnv.setProgress("") }
    }

    private const val USAGE = "usage: distro list                      the systems brought in\n" +
        "       distro import <file|folder> [name]   a root file system (.tar.xz/.tar.gz/.tar.zst …, arm64)\n" +
        "       distro import termux:<name> [name]   one of Termux's proot-distro systems (needs root)\n" +
        "       distro login <name> [command …]    its shell, or a command in it\n" +
        "       distro remove <name>\n"

    /** distro, as the terminal's bridge answers it (login is the shell function's, through distro-line). */
    fun command(c: Context, args: List<String>, cwd: String, out: TermBridge.Out): Int {
        val app = c.applicationContext
        when (args.firstOrNull()) {
            null, "list", "ls" -> {
                val l = list(app)
                if (l.isEmpty()) out.line("no systems brought in yet.") else l.forEach { n -> out.line("$n  ${runCatching { mark(dir(app, n)).readText().trim().removePrefix("from=") }.getOrDefault("")}") }
                val t = termuxList(); if (t.isNotEmpty()) out.line("Termux has: " + t.joinToString(" ") + "  (distro import termux:<name>)")
                if (args.isEmpty()) out.raw(USAGE)
                return 0
            }
            "import", "add", "install" -> {
                val src0 = args.getOrNull(1) ?: run { out.raw(USAGE); return 2 }
                val src = if (src0.startsWith("termux:") || src0.startsWith("/")) src0 else File(cwd, src0).path
                return if (import(app, src, args.getOrNull(2)) { out.raw(it) }) 0 else 1
            }
            "remove", "rm", "delete", "uninstall" -> {
                val n = args.getOrNull(1) ?: run { out.raw(USAGE); return 2 }
                return if (remove(app, n)) { out.line("$n removed"); 0 } else { out.err("distro: no system named $n"); 1 }
            }
            "login", "run", "shell" -> { out.err("distro: open it from the phone shell tab: distro login ${args.getOrNull(1) ?: "<name>"}"); return 1 }
            else -> { out.raw(USAGE); return 2 }
        }
    }

    /** The line the shell function evaluates for `distro login <name> [command]`. */
    fun lineCommand(c: Context, args: List<String>, look: String, cwd: String, out: TermBridge.Out): Int {
        val n = args.firstOrNull() ?: run { out.err("usage: distro login <name> [command …]"); return 2 }
        if (!has(c, n)) { out.err("distro: no system named $n" + list(c).takeIf { it.isNotEmpty() }?.let { " (here: ${it.joinToString(" ")})" }.orEmpty()); return 1 }
        val cmd = args.drop(1).takeIf { it.isNotEmpty() }?.joinToString(" ") { a -> if (a.isNotEmpty() && a.all { it.isLetterOrDigit() || it in "-_./=:@%+," }) a else q(a) }
        out.raw(line(c, n, cmd, TermSessionHome.work(c)?.path) + "\n"); return 0
    }
}
