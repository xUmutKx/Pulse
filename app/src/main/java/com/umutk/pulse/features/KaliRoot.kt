package com.umutk.pulse.features

import android.content.Context
import com.umutk.pulse.tr
import java.io.File

/**
 * Kali Linux itself: the root file system Kali publishes for phones (NetHunter's "minimal", about 130 MB from kali.download, checked against its SHA-256),
 * run with PRoot out of Pulse's files. It is the real distribution: zsh with Kali's prompt, apt with the kali-rolling repository, kali-tweaks, and every tool
 * of Kali's menu from its own package. No root on the phone is needed; inside, the user is root as far as Kali's programs can tell.
 *
 * It is unpacked by the Linux environment's tar and xz ([LinuxEnv]), so that one is set up first.
 */
internal object KaliRoot {
    /** What a command for Kali starts with where commands of both systems pass (the X screen's programs). */
    const val MARK = "kali!"
    private const val FROM = "https://kali.download/nethunter-images/current/rootfs/"

    fun dir(c: Context) = File(LinuxEnv.base(c), "kali")
    private fun mark(c: Context) = File(LinuxEnv.base(c), ".kali")
    private fun arch() = when (TermPkg.arch()) { "aarch64" -> "arm64"; "arm" -> "armhf"; "x86_64" -> "amd64"; "i686" -> "i386"; else -> null }
    fun ready(c: Context) = mark(c).let { it.isFile && it.readText().trim() == arch() } && File(dir(c), "usr/bin/env").exists()

    /** Whether Kali's package [p] is installed there. */
    fun has(c: Context, p: String): Boolean = File(dir(c), "var/lib/dpkg/info").let { d -> File(d, "$p.list").isFile || File(d, "$p:${arch()}.list").isFile }

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    /** The command line that runs [cmd] (Kali's own login shell when null) inside Kali, for /system/bin/sh -c. [work] is seen as ~/Pulse. */
    fun line(c: Context, cmd: String? = null, extra: Map<String, String> = emptyMap(), work: String? = null): String {
        val r = dir(c).path
        val x = File(LinuxEnv.prefix(c), "tmp/.X11-unix").apply { mkdirs() }
        if (work != null) File(dir(c), "root/Pulse").mkdirs()
        val vars = linkedMapOf("HOME" to "/root", "USER" to "root", "LOGNAME" to "root", "SHELL" to "/usr/bin/zsh", "LANG" to "C.UTF-8", "TERM" to "xterm-256color", "COLORTERM" to "truecolor",
            "TMPDIR" to "/tmp", "PATH" to "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/usr/games:/root/.local/bin")
        vars.putAll(extra)
        val p = listOf(LinuxEnv.proot(c).path, "--kill-on-exit", "--link2symlink", "--sysvipc", "-0",
            "--kernel-release=\\Linux\\kali\\6.12.0-kali-pulse\\#1 SMP PREEMPT_DYNAMIC\\${System.getProperty("os.arch") ?: "aarch64"}\\localdomain\\-1\\", "-r", r,
            // the hard links of the packages are kept as links to their place on the phone: that place is seen from inside too
            "-b", "$r:$r", "-b", "/dev", "-b", "/dev/urandom:/dev/random", "-b", "/proc", "-b", "/proc/self/fd:/dev/fd", "-b", "/sys", "-b", "${x.path}:/tmp/.X11-unix") +
            (if (work != null) listOf("-b", "$work:/root/Pulse") else emptyList()) + listOf("-w", "/root", "/usr/bin/env", "-i") + vars.map { "${it.key}=${it.value}" } +
            (if (cmd == null) listOf("/usr/bin/zsh", "-l") else listOf("/bin/bash", "-c", cmd))
        val pv = LinuxEnv.prootVars(c) + mapOf("PROOT_L2S_DIR" to File(r, ".l2s").apply { mkdirs() }.path)
        return "export " + pv.entries.joinToString(" ") { "${it.key}=${q(it.value)}" } + "; exec " + p.joinToString(" ") { q(it) }
    }

    /** Starts [cmd] in Kali out of sight (a program with windows, on the X screen). */
    fun spawn(c: Context, cmd: String, extra: Map<String, String>) {
        val pb = ProcessBuilder("/system/bin/sh", "-c", line(c, cmd, extra)).redirectErrorStream(true)
        pb.environment()["PATH"] = "/system/bin"
        val p = pb.start()
        Thread { runCatching { p.inputStream.use { i -> val b = ByteArray(4096); while (i.read(b) >= 0) {} } } }.start()
    }

    private fun open(url: String) = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 60000; setRequestProperty("User-Agent", "Pulse") }

    /** Downloads Kali, checks it and unpacks it (the Linux environment first, when it isn't there); true when it is ready. */
    fun install(c: Context, out: (String) -> Unit): Boolean {
        if (!LinuxEnv.ready(c) && !LinuxEnv.install(c, out)) return false
        val a = arch() ?: run { out(tr("Kali has no system for this processor.\n", "Kali'nin bu işlemci için sistemi yok.\n")); return false }
        if (LinuxEnv.base(c).usableSpace < 1_300_000_000L) { out(tr("Kali needs 1.3 GB of free space.\n", "Kali için 1,3 GB boş yer gerekiyor.\n")); return false }
        val name = "kali-nethunter-rootfs-minimal-$a.tar.xz"
        val file = File(LinuxEnv.base(c), "kali.tar.xz"); val stage = File(LinuxEnv.base(c), "kali.new")
        LinuxEnv.setBusy(true)
        try {
            val sums = open(FROM + "SHA256SUMS").run { try { inputStream.bufferedReader().readText() } finally { disconnect() } }
            val want = sums.lines().firstOrNull { it.trim().endsWith(name) }?.trim()?.substringBefore(' ')?.takeIf { it.length == 64 } ?: run { out(tr("Kali's checksums could not be read.\n", "Kali'nin sağlama toplamları okunamadı.\n")); return false }
            val md = java.security.MessageDigest.getInstance("SHA-256"); val con = open(FROM + name)
            try {
                if (con.responseCode !in 200..299) { out("HTTP ${con.responseCode}\n"); return false }
                val size = con.getHeaderField("Content-Length")?.toLongOrNull() ?: 0L
                con.inputStream.use { i -> file.outputStream().use { o ->
                    val b = ByteArray(128 * 1024); var n: Int; var got = 0L; var last = -1L
                    while (i.read(b).also { n = it } >= 0) { o.write(b, 0, n); md.update(b, 0, n); got += n
                        val at = if (size > 0) got * 100 / size else got / 1048576
                        if (at != last) { last = at; val pr = if (size > 0) "$at%" else "$at MB"; LinuxEnv.setProgress(pr); if (at % 10 == 0L) out(tr("Downloading Kali", "Kali indiriliyor") + " $pr\n") } }
                } }
            } finally { con.disconnect() }
            if (!md.digest().joinToString("") { "%02x".format(it) }.equals(want, true)) { out(tr("The download did not match its checksum.\n", "İndirilen dosya sağlama toplamıyla uyuşmadı.\n")); return false }
            out(tr("Unpacking …\n", "Açılıyor …\n")); LinuxEnv.setProgress(tr("Unpacking", "Açılıyor"))
            wipe(c, stage); stage.mkdirs()
            val code = LinuxEnv.exec(c, "linux", "command -v xz >/dev/null || yes | pkg install -y xz-utils tar; tar -xJf ${q(file.path)} -C ${q(stage.path)} --strip-components=1 --no-same-owner --exclude='kali-*/dev/*' 2>&1 | tail -5; chmod -R u+rwX ${q(stage.path)} 2>/dev/null; test -e ${q(stage.path + "/usr/bin/zsh")}", out)
            if (code != 0) { out(tr("Kali could not be unpacked.\n", "Kali açılamadı.\n")); return false }
            settle(stage)
            wipe(c, dir(c)); mark(c).delete()
            if (!stage.renameTo(dir(c))) { out(tr("The files could not be moved into place.\n", "Dosyalar yerine taşınamadı.\n")); return false }
            mark(c).writeText(a); out(tr("Kali Linux is ready.\n", "Kali Linux hazır.\n"))
            return true
        } catch (e: Throwable) { out((e.message ?: e.javaClass.simpleName) + "\n"); return false
        } finally { file.delete(); LinuxEnv.setBusy(false); LinuxEnv.setProgress("") }
    }

    /** What Kali needs to know about where it runs: name servers, apt without its sandbox user, and a sudo that needs no setuid. */
    private fun settle(r: File) {
        fun put(path: String, text: String, run: Boolean = false) { val f = File(r, path); f.parentFile?.mkdirs(); f.delete(); f.writeText(text); if (run) f.setExecutable(true, false) }
        put("etc/resolv.conf", "nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        put("etc/apt/apt.conf.d/99pulse", "APT::Sandbox::User \"root\";\nAcquire::Retries \"3\";\n")
        put("usr/local/bin/sudo", "#!/bin/sh\n# already root in here\nwhile [ \$# -gt 0 ]; do case \"\$1\" in -u|-g) shift 2;; -*) shift;; *=*) export \"\$1\"; shift;; *) break;; esac; done\n[ \$# -eq 0 ] && exec /usr/bin/zsh\nexec \"\$@\"\n", true)
        File(r, "tmp").mkdirs(); File(r, "root/.hushlogin").writeText("")
    }

    /** Deletes [f] without following the links in it (rm of the phone's own shell). */
    private fun wipe(c: Context, f: File) { if (f.exists() && f.canonicalPath.startsWith(LinuxEnv.base(c).canonicalPath + "/")) runCatching { ProcessBuilder("/system/bin/sh", "-c", "chmod -R u+rwX ${q(f.path)} 2>/dev/null; rm -rf ${q(f.path)}").start().waitFor() } }

    fun remove(c: Context) { mark(c).delete(); wipe(c, dir(c)) }

    /** The shell line of a menu entry, as Kali's exec-in-shell does it: the package first when it isn't there, the command, then a shell. */
    fun script(name: String, pkg: String, cmd: String, windows: Boolean): String {
        val need = (listOf(pkg) + if ("/usr/share/kali-menu" in cmd) listOf("kali-menu") else emptyList()).filter { it.isNotBlank() && it.all { ch -> ch.isLetterOrDigit() || ch in "+-._" } }.distinct().joinToString(" ")
        val say = "printf '\\033[94m[*]\\033[0m %s\\n'"
        return (if (need.isEmpty()) "" else "if ! dpkg -s $need >/dev/null 2>&1; then $say ${q(tr("Installing $name from Kali …", "$name Kali'den kuruluyor …"))}; apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y $need || printf '\\033[91m[!]\\033[0m %s\\n' ${q(tr("$name could not be installed", "$name kurulamadı"))}; fi; ") +
            (if (windows) "dpkg -s $need >/dev/null 2>&1 && $say ${q(tr("$name is installed", "$name kuruldu"))}; " else "echo; echo ${q("$ $cmd")}; $cmd; echo; ") + "exec /usr/bin/zsh -l"
    }
}
