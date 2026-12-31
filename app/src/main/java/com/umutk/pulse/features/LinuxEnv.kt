package com.umutk.pulse.features

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.umutk.pulse.tr
import java.io.File

/**
 * The Linux environment of the terminals and of the Linux apps: Termux's own bootstrap (bash, coreutils, apt, dpkg ... from termux-packages'
 * bootstrap release, downloaded once, about 30 MB) unpacked into Pulse's files and run under PRoot, which shows Pulse's folder at the path the
 * packages were built for (/data/data/com.termux/files/usr) and starts every program through its loader. So pkg, apt and every Termux package,
 * the x11-repo ones included, work as in Termux, without the Termux app.
 *
 * PRoot, its loader and talloc are in the APK as libproot.so, libproot_loader.so and libtalloc.so (built from Termux's packages in build.yml):
 * Android lets an app run only what came in its APK, and the loader is what PRoot runs for each program.
 */
internal object LinuxEnv {
    const val T_PREFIX = "/data/data/com.termux/files/usr"
    const val T_HOME = "/data/data/com.termux/files/home"

    fun base(c: Context) = File(c.filesDir, "linux")
    fun prefix(c: Context) = File(base(c), "usr")
    fun home(c: Context) = File(base(c), "home").apply { mkdirs() }
    private fun lib(c: Context, n: String) = File(c.applicationInfo.nativeLibraryDir, n)
    fun proot(c: Context) = lib(c, "libproot.so")

    /** Whether this build has PRoot (the APK's native part was built). */
    // Termux's PRoot links libandroid-shmem too: a build without it can't start PRoot at all (the old builds' "terminal error")
    fun supported(c: Context) = proot(c).isFile && lib(c, "libproot_loader.so").isFile && lib(c, "libandroid-shmem.so").isFile
    // a system set up by the other build (64-bit vs 32-bit) can't run here, so it counts as not set up and is installed again
    fun ready(c: Context) = File(base(c), ".ready").let { it.isFile && it.readText().trim().let { a -> a.isEmpty() || a == TermPkg.arch() } } && File(prefix(c), "bin/bash").isFile

    var busy by mutableStateOf(false)
        private set
    var progress by mutableStateOf("")
        private set
    // the setup runs on a thread of its own; Compose's state is only changed on the main thread
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    fun setBusy(b: Boolean) = main.post { busy = b }
    fun setProgress(p: String) = main.post { progress = p }

    private fun q(s: String) = "'" + s.replace("'", "'\\''") + "'"

    /** What PRoot itself needs in its environment. */
    fun prootVars(c: Context): Map<String, String> = buildMap {
        put("PROOT_LOADER", lib(c, "libproot_loader.so").path)
        put("PROOT_TMP_DIR", File(c.cacheDir, "proot").apply { mkdirs() }.path)
        // talloc sits beside PRoot ($ORIGIN in its run path); Android 6 and older don't read $ORIGIN
        if (android.os.Build.VERSION.SDK_INT < 24) put("LD_LIBRARY_PATH", c.applicationInfo.nativeLibraryDir)
        // the old 32-bit phones' kernels often break PRoot's seccomp shortcut (programs hang or die at once); the slow, safe path there
        if (!android.os.Process.is64Bit()) put("PROOT_NO_SECCOMP", "1")
    }

    /**
     * The command line that runs [cmd] (a login shell when null) inside the environment, for /system/bin/sh -c. The terminal's look, Pulse's
     * socket and its own commands (neofetch, adb, termux-* ...) come in with it; Pulse's commands are last on the PATH, so a real package wins.
     */
    fun line(c: Context, look: String, cmd: String? = null, extra: Map<String, String> = emptyMap(), wd: String? = null): String {
        val pulseBin = File(TermSessionHome.home(c), "bin")
        writeRc(c)
        writeNpm(c)
        val vars = linkedMapOf(
            "HOME" to T_HOME, "PREFIX" to T_PREFIX, "TMPDIR" to "$T_PREFIX/tmp", "PATH" to "$T_PREFIX/bin:/pulse/bin:/system/bin",
            "LANG" to "en_US.UTF-8", "TERM" to "xterm-256color", "COLORTERM" to "truecolor", "SHELL" to "$T_PREFIX/bin/bash",
            "ANDROID_ROOT" to "/system", "ANDROID_DATA" to "/data", "ANDROID_ART_ROOT" to (System.getenv("ANDROID_ART_ROOT") ?: "/apex/com.android.art"),
            "ANDROID_I18N_ROOT" to (System.getenv("ANDROID_I18N_ROOT") ?: "/apex/com.android.i18n"), "ANDROID_TZDATA_ROOT" to (System.getenv("ANDROID_TZDATA_ROOT") ?: "/apex/com.android.tzdata"),
            "BOOTCLASSPATH" to (System.getenv("BOOTCLASSPATH") ?: ""), "DEX2OATBOOTCLASSPATH" to (System.getenv("DEX2OATBOOTCLASSPATH") ?: ""),
            "PULSE_SOCK" to TermBridge.name, "PULSE_TOKEN" to TermBridge.token, "PULSE_CMD" to (PtyTerm.cmdPath(c) ?: "/system/bin/false"), "PULSE_LOOK" to look,
        )
        // the caches of npm, pip and yarn go to Download/Pulse/.cache (they grow to hundreds of MB): only what has to run stays in app data
        cacheDir(c)?.let { d ->
            vars["NPM_CONFIG_CACHE"] = File(d, "npm").path; vars["PIP_CACHE_DIR"] = File(d, "pip").path; vars["YARN_CACHE_FOLDER"] = File(d, "yarn").path
        }
        // a program that opens a page (Claude Code's sign-in, dsh's web page) opens it on the phone; Claude Code's self-update can't
        // replace its program here (npm's own path is used), so it is left to npm i -g
        // Node.js for Linux (node-setup) comes first when it is there, with npm's global packages beside it
        if (File(prefix(c), "opt/node/bin/node").exists()) {
            vars["PATH"] = "$T_PREFIX/opt/node/bin:$T_PREFIX/opt/npm/bin:" + vars["PATH"]
            vars["NPM_CONFIG_PREFIX"] = "$T_PREFIX/opt/npm"
        }
        vars["UV_USE_IO_URING"] = "0"
        vars["BROWSER"] = "/pulse/bin/termux-open-url"
        vars["DISABLE_AUTOUPDATER"] = "1"
        vars.putAll(extra)
        tuneApt(c)
        val glibc = glibcPrep(c)
        val pre = prefix(c).path
        val p = listOf(proot(c).path, "--kill-on-exit", "--link2symlink",
            "-b", "$pre:$T_PREFIX", "-b", "${home(c).path}:$T_HOME", "-b", "${pulseBin.path}:/pulse/bin", "-b", "/proc/self/fd:/dev/fd",
            // the paths scripts name in their #! line on a normal Linux (npm's global commands: "#!/usr/bin/env node", node-gyp's
            // "#!/bin/bash"), and /tmp: Android has none of them, so they lead into the environment (termux-exec does the same in Termux)
            "-b", "$pre/bin:/usr/bin", "-b", "$pre/bin/bash:/bin/bash", "-b", "$pre/tmp:/tmp",
            // Termux's glibc (glibc-repo) at the paths glibc programs ask for: Claude Code's Linux program and other ready-made Linux builds run
            "-b", "$pre/glibc/lib:/lib", "-b", "$pre/glibc/etc/resolv.conf:/etc/resolv.conf") + glibc + listOf(
            "-w", wd ?: T_HOME, "$T_PREFIX/bin/env", "-i") + vars.map { "${it.key}=${it.value}" } +
            (if (cmd == null) listOf("$T_PREFIX/bin/bash", "-l") else listOf("$T_PREFIX/bin/sh", "-c", cmd))
        // the variables are exported by the shell, not given to env: the app's folder names carry "==" (/data/app/~~abc==/...), and env takes
        // any word with an "=" for an assignment, so PRoot's own path was eaten and "--kill-on-exit" was run as a command ("env: --kill-on-exit: No such file")
        return "export " + prootVars(c).entries.joinToString(" ") { "${it.key}=${q(it.value)}" } + "; exec " + p.joinToString(" ") { q(it) }
    }

    /** Download/Pulse/.cache when Pulse may write there (caches that hold no programs); null otherwise. */
    fun cacheDir(c: Context): File? = TermSessionHome.work(c)?.let { File(it, ".cache") }?.takeIf { (it.isDirectory || it.mkdirs()) && it.canWrite() }
        ?.also { d -> File(d, ".nomedia").let { if (!it.exists()) runCatching { it.createNewFile() } } }

    /**
     * The folders glibc programs need are made even before glibc is installed, so a tab opened earlier finds it at once; the name
     * servers are written when glibc brought none (Android has no /etc/resolv.conf). The extra binding for x86_64 phones is returned.
     */
    private fun glibcPrep(c: Context): List<String> {
        val g = File(prefix(c), "glibc")
        runCatching {
            File(g, "lib").mkdirs(); File(g, "etc").mkdirs()
            val r = File(g, "etc/resolv.conf")
            if (!r.exists() || r.length() == 0L) r.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        }
        return if (TermPkg.arch() == "x86_64") listOf("-b", "${g.path}/lib:/lib64") else emptyList()
    }

    /**
     * Pulse's two scripts in the environment's libexec: pulse-npm (npm, with Claude Code's Linux program put in place) and pulse-node
     * (node-setup: nodejs.org's Node.js for Linux on Termux's glibc, so npm's native modules are the ready-made Linux ones).
     */
    private fun writeNpm(c: Context) = listOf("pulse-npm", "pulse-node").forEach { n -> runCatching {
        val f = File(prefix(c), "libexec/$n")
        val body = c.assets.open("term/$n").use { it.readBytes() }
        if (!f.isFile || !f.readBytes().contentEquals(body)) { f.parentFile?.mkdirs(); f.writeBytes(body) }
        f.setExecutable(true, false)
    } }

    /** apt keeps no copy of the packages it installed (Termux keeps every .deb in var/cache/apt, inside app data). */
    private fun tuneApt(c: Context) = runCatching {
        val f = File(prefix(c), "etc/apt/apt.conf.d/99pulse")
        val body = "// written by Pulse: no copies of installed packages in app data\nAPT::Keep-Downloaded-Packages \"false\";\nBinary::apt::APT::Keep-Downloaded-Packages \"false\";\n"
        if (f.parentFile?.isDirectory == true && (!f.isFile || f.readText() != body)) f.writeText(body)
        File(prefix(c), "tmp").mkdirs()
    }

    /** A process running [cmd] in the environment, out of sight (the X server, a window manager, an app). */
    fun spawn(c: Context, look: String, cmd: String, extra: Map<String, String> = emptyMap()): Process {
        val pb = ProcessBuilder("/system/bin/sh", "-c", line(c, look, cmd, extra)).redirectErrorStream(true)
        pb.environment()["HOME"] = home(c).path
        pb.environment()["PATH"] = "/system/bin"
        val p = pb.start()
        // its output is read and dropped, so a full pipe never stops it
        Thread { runCatching { p.inputStream.use { i -> val b = ByteArray(4096); while (i.read(b) >= 0) {} } } }.start()
        return p
    }

    /** Runs [cmd] in the environment and hands its output on, line by line; the exit code. */
    fun exec(c: Context, look: String, cmd: String, out: (String) -> Unit): Int {
        val pb = ProcessBuilder("/system/bin/sh", "-c", line(c, look, cmd)).redirectErrorStream(true)
        pb.environment()["PATH"] = "/system/bin"
        val p = pb.start()
        p.inputStream.bufferedReader().forEachLine { out(it + "\n") }
        return p.waitFor()
    }

    /** ~/.bashrc of the environment reads Pulse's prompt: Kali's two-line prompt in the Kali look, user@distro in the others. */
    private fun writeRc(c: Context) {
        val h = home(c)
        val rc = File(h, ".pulse_bashrc")
        val body = """
            |# written by Pulse: the prompt of the launcher's look (edit ~/.bashrc, not this file)
            |case "${'$'}PULSE_LOOK" in
            |  lx:kali)
            |    if [ "${'$'}(id -u)" = 0 ]; then PS1='\[\e[94m\]┌──(\[\e[91m\]root㉿kali\[\e[94m\])-[\[\e[0m\]\w\[\e[94m\]]\n\[\e[94m\]└─\[\e[91m\]#\[\e[0m\] '
            |    else PS1='\[\e[32m\]┌──(\[\e[94m\]kali㉿kali\[\e[32m\])-[\[\e[0m\]\w\[\e[32m\]]\n\[\e[32m\]└─\[\e[94m\]$\[\e[0m\] '; fi ;;
            |  lx:*) PS1='\[\e[1;32m\]user@'"${'$'}{PULSE_LOOK#lx:}"'\[\e[0m\]:\[\e[1;34m\]\w\[\e[0m\]$ ' ;;
            |  win:*) PS1='PS \w> ' ;;
            |esac
            |alias ls='ls --color=auto'
            |# Pulse's own commands as functions: a script with a #! line in the app's folder may not be run by the kernel ("bad interpreter: Operation not permitted"); a real package of the same name wins
            |for _t in neofetch color anr adb shizuku launcher termux-setup-storage termux-open termux-open-url termux-clipboard-get termux-clipboard-set termux-toast termux-vibrate termux-share termux-battery-status termux-wifi-connectioninfo; do
            |  [ -x "${'$'}PREFIX/bin/${'$'}_t" ] || eval "${'$'}_t() { \"\${'$'}PULSE_CMD\" \"\${'$'}PULSE_LOOK\" ${'$'}_t \"\${'$'}@\"; }"
            |done
            |# bgrun: a command that goes on in the background, without this tab (a local server, a bot); 'bgrun' alone lists them
            |bgrun() { "${'$'}PULSE_CMD" "${'$'}PULSE_LOOK" bgrun --from-linux "${'$'}@"; }
            |# npm with Pulse's one fix (Claude Code's program for Linux on glibc): ${'$'}PREFIX/libexec/pulse-npm
            |[ -x "${'$'}PREFIX/libexec/pulse-npm" ] && npm() { "${'$'}PREFIX/libexec/pulse-npm" "${'$'}@"; }
            |# distro: Linux systems brought in (an archive, a folder, Termux's proot-distro); their shell opens from the phone shell tab
            |distro() { "${'$'}PULSE_CMD" "${'$'}PULSE_LOOK" distro "${'$'}@"; }
            |# node-setup: Node.js for Linux (nodejs.org's build on Termux's glibc), for npm packages with native parts (dsh, Claude Code …)
            |node-setup() { "${'$'}PREFIX/libexec/pulse-node" "${'$'}@" || return; case ":${'$'}PATH:" in *":${'$'}PREFIX/opt/node/bin:"*) ;; *) export PATH="${'$'}PREFIX/opt/node/bin:${'$'}PREFIX/opt/npm/bin:${'$'}PATH" NPM_CONFIG_PREFIX="${'$'}PREFIX/opt/npm" ;; esac; hash -r; }
            |# the phone's own su, logcat, pm ... can't be seen or run from in here (the package's su and logcat only look for them): Pulse runs them, through root or Shizuku
            |if [ "${'$'}(id -u)" != 0 ]; then
            |  su() { "${'$'}PULSE_CMD" "${'$'}PULSE_LOOK" su "${'$'}@"; }
            |  for _t in logcat pm am settings cmd dumpsys wm appops svc input content monkey bmgr dpm screencap screenrecord uiautomator; do
            |    eval "${'$'}_t() { \"\${'$'}PULSE_CMD\" \"\${'$'}PULSE_LOOK\" priv ${'$'}_t \"\${'$'}@\"; local r=\${'$'}?; [ \${'$'}r = 125 ] && { command ${'$'}_t \"\${'$'}@\"; r=\${'$'}?; }; return \${'$'}r; }"
            |  done
            |  # what only root can do goes to root at once, with no "su" in front
            |  for _t in magisk resetprop ksud apd setenforce setprop reboot dmesg iptables ip6tables mount umount; do
            |    eval "${'$'}_t() { su -c \"${'$'}_t \${'$'}{*:+\${'$'}(printf '%q ' \"\${'$'}@\")}\"; }"
            |  done
            |fi
            |# the package managers of the other distributions, for hands used to them; an installed one of the same name wins
            |_pk() { local v="${'$'}1"; shift; case "${'$'}v" in
            |  install|in|add|localinstall) pkg install "${'$'}@" ;;
            |  remove|rm|erase|del|autoremove|uninstall) pkg uninstall "${'$'}@" ;;
            |  search|se) pkg search "${'$'}@" ;;
            |  update|upgrade|up|dup|dist-upgrade|refresh|check-update) pkg upgrade "${'$'}@" ;;
            |  list|installed) pkg list-installed ;;
            |  info|show|if) pkg show "${'$'}@" ;;
            |  *) pkg help ;; esac; }
            |_pac() { local v="${'$'}1"; shift; case "${'$'}v" in
            |  -Ss*) _pk search "${'$'}@" ;; -Si*|-Qi*) _pk info "${'$'}@" ;; -Sc*) pkg clean ;;
            |  -S*u*) _pk upgrade ;; -S*) _pk install "${'$'}@" ;; -R*) _pk remove "${'$'}@" ;; -Q*) _pk list ;; *) pkg help ;; esac; }
            |_nix() { case "${'$'}1" in -iA|-i) shift; _pk install "${'$'}{@##*.}" ;; -e) shift; _pk remove "${'$'}@" ;; -u) _pk upgrade ;; -q*) _pk list ;; *) pkg help ;; esac; }
            |_parrot() { _pk upgrade; }
            |for _t in dnf:_pk yum:_pk zypper:_pk apk:_pk nala:_pk pamac:_pk eopkg:_pk pacman:_pac yay:_pac paru:_pac nix-env:_nix parrot-upgrade:_parrot; do
            |  command -v "${'$'}{_t%%:*}" >/dev/null 2>&1 || alias "${'$'}{_t%%:*}=${'$'}{_t##*:}"
            |done
            |unset _t
            |""".trimMargin()
        if (!rc.isFile || rc.readText() != body) rc.writeText(body)
        val b = File(h, ".bashrc")
        val src = "[ -f ~/.pulse_bashrc ] && . ~/.pulse_bashrc"
        if (!b.isFile) b.writeText(src + "\n") else if (src !in b.readText()) b.appendText("\n$src\n")
    }

    private fun get(url: String): java.net.HttpURLConnection =
        (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 60000; instanceFollowRedirects = true; setRequestProperty("User-Agent", "Pulse") }

    /** The newest bootstrap of termux-packages for this processor: its address, size and SHA-256 when GitHub gives one. */
    private fun bootstrapAsset(arch: String): Triple<String, Long, String?>? {
        val con = get("https://api.github.com/repos/termux/termux-packages/releases?per_page=40")
        val json = try { con.inputStream.bufferedReader().readText() } finally { con.disconnect() }
        val rels = org.json.JSONArray(json)
        for (i in 0 until rels.length()) {
            val r = rels.getJSONObject(i)
            if (!r.optString("tag_name").startsWith("bootstrap")) continue
            val assets = r.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val a = assets.getJSONObject(j)
                if (a.optString("name") == "bootstrap-$arch.zip")
                    return Triple(a.getString("browser_download_url"), a.optLong("size"), a.optString("digest").removePrefix("sha256:").takeIf { it.length == 64 })
            }
        }
        return null
    }

    /** Downloads and unpacks the bootstrap, then runs its second stage; [out] gets the progress. True when the environment is ready. */
    fun install(c: Context, out: (String) -> Unit): Boolean {
        if (!supported(c)) { out(tr("This build has no PRoot, so the Linux environment can't run.\n", "Bu sürümde PRoot yok, Linux ortamı çalışamaz.\n")); return false }
        val arch = TermPkg.arch() ?: run { out(tr("No Linux packages for this processor.\n", "Bu işlemci için Linux paketi yok.\n")); return false }
        setBusy(true)
        try {
            out(tr("Looking for Termux's bootstrap …\n", "Termux bootstrap'ı aranıyor …\n"))
            // GitHub's API allows 60 calls an hour without an account; past that the newest release's own download address is used (no checksum then)
            val (url, size, sha) = runCatching { bootstrapAsset(arch) }.getOrNull()
                ?: Triple("https://github.com/termux/termux-packages/releases/latest/download/bootstrap-$arch.zip", 0L, null)
            val zip = File(c.cacheDir, "bootstrap-$arch.zip")
            val con = get(url)
            try {
                if (con.responseCode !in 200..299) { out("HTTP ${con.responseCode}\n"); return false }
                val md = java.security.MessageDigest.getInstance("SHA-256")
                con.inputStream.use { i -> zip.outputStream().use { o ->
                    val b = ByteArray(64 * 1024); var n: Int; var got = 0L; var last = -1L
                    while (i.read(b).also { n = it } >= 0) {
                        o.write(b, 0, n); md.update(b, 0, n); got += n
                        // a line each 5 % (each MB when the size isn't known), so the log stays short
                        val mark = if (size > 0) got * 100 / size else got / 1048576
                        if (mark != last && (size <= 0 || mark % 5 == 0L)) { last = mark; val pr = if (size > 0) "$mark%" else "$mark MB"; setProgress(pr); out(tr("Downloading", "İndiriliyor") + " $pr\n") }
                    }
                } }
                val hex = md.digest().joinToString("") { "%02x".format(it) }
                if (sha != null && !hex.equals(sha, true)) { zip.delete(); out(tr("The download did not match its checksum.\n", "İndirilen dosya sağlama toplamıyla uyuşmadı.\n")); return false }
            } finally { con.disconnect() }
            out(tr("Unpacking …\n", "Açılıyor …\n")); setProgress(tr("Unpacking", "Açılıyor"))
            val stage = File(base(c), "usr.new"); stage.deleteRecursively(); stage.mkdirs()
            val links = ArrayList<Pair<String, String>>()
            java.util.zip.ZipInputStream(zip.inputStream().buffered()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    if (e.name == "SYMLINKS.txt") {
                        String(z.readBytes(), Charsets.UTF_8).lines().forEach { l -> val p = l.split('←'); if (p.size == 2) links += p[0] to p[1] }
                        continue
                    }
                    val f = File(stage, e.name)
                    if (!f.canonicalPath.startsWith(stage.canonicalPath)) continue
                    if (e.isDirectory) { f.mkdirs(); continue }
                    f.parentFile?.mkdirs()
                    f.outputStream().use { z.copyTo(it) }
                    val n = e.name
                    if (n.startsWith("bin/") || n.startsWith("libexec") || n.startsWith("lib/apt/apt-helper") || n.startsWith("lib/apt/methods")) f.setExecutable(true, false)
                }
            }
            links.forEach { (target, path) ->
                val f = File(stage, path)
                if (!f.canonicalPath.startsWith(stage.canonicalPath)) return@forEach
                f.parentFile?.mkdirs(); f.delete()
                runCatching { android.system.Os.symlink(target, f.path) }
            }
            File(stage, "tmp").mkdirs()
            prefix(c).deleteRecursively()
            if (!stage.renameTo(prefix(c))) { out(tr("The files could not be moved into place.\n", "Dosyalar yerine taşınamadı.\n")); return false }
            zip.delete()
            File(base(c), ".ready").writeText(arch)
            // the bootstrap's second stage runs the packages' own setup scripts, as Termux does on its first start
            val second = File(prefix(c), "etc/termux/termux-bootstrap/second-stage/termux-bootstrap-second-stage.sh")
            if (second.isFile) { out(tr("Setting up the packages …\n", "Paketler kuruluyor …\n")); setProgress(tr("Setting up", "Kuruluyor")); runCatching { exec(c, "", "$T_PREFIX/bin/bash ${second.path.replace(prefix(c).path, T_PREFIX)}") { out(it) } } }
            out(tr("The Linux environment is ready.\n", "Linux ortamı hazır.\n"))
            return true
        } catch (e: Throwable) {
            out((e.message ?: e.javaClass.simpleName) + "\n"); return false
        } finally { setBusy(false); setProgress("") }
    }

    /** Removes the environment and everything installed in it (the home folder stays). */
    fun remove(c: Context) { File(base(c), ".ready").delete(); wipe(prefix(c)); wipe(File(base(c), "usr.new")) }
    /** rm of the phone's own shell: links are not followed and folders shut to writing are opened first. */
    private fun wipe(f: File) { if (f.exists()) runCatching { ProcessBuilder("/system/bin/sh", "-c", "chmod -R u+rwX ${q(f.path)} 2>/dev/null; rm -rf ${q(f.path)}").redirectErrorStream(true).start().apply { inputStream.readBytes() }.waitFor() }; if (f.exists()) f.deleteRecursively() }

    /** The size of the environment on the phone, in MB. */
    fun sizeMb(c: Context): Long = prefix(c).walkTopDown().filter { it.isFile }.sumOf { it.length() } / 1048576
}
