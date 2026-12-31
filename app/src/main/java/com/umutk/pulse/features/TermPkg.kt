package com.umutk.pulse.features

import android.content.Context
import java.io.File

/**
 * Pulse's own pkg / apt (no Termux app needed or used): the open package repository Termux publishes (packages.termux.dev, termux-main)
 * is only the source of the files; Pulse resolves, downloads, checks, unpacks and runs them itself.
 *
 * The .deb files are fetched with their dependencies, checked by the SHA-256 the index gives, and unpacked from
 * data/data/com.termux/files/usr into Pulse's own prefix (files/pkg/usr). Android 10+ does not let an app execve a program it wrote,
 * so every program is started through the phone's own dynamic linker (/system/bin/linker64 <program>), the way termux-exec's
 * "system linker exec" does: each command becomes an alias in ~/.pkg_env.sh, which the shell reads (sourcing is reading, not running).
 * Libraries come from the prefix's lib through LD_LIBRARY_PATH. Programs that hard-code Termux's own paths for their data may not
 * find it; most command-line tools (htop, jq, nano, tree, python, lua, git's basics …) run.
 */
internal object TermPkg {
    private const val REPO = "https://packages-cf.termux.dev/apt/termux-main/"
    private const val TERMUX_USR = "data/data/com.termux/files/usr/"

    class Pkg(val name: String, val version: String, val depends: List<List<String>>, val file: String, val size: Long, val sha: String, val desc: String)

    /** The packages must match the app's own process, not the phone: the 32-bit build (or a phone with a 32-bit Android) runs
     *  32-bit PRoot and linker, so it needs "arm"/"i686" packages even on a 64-bit processor. */
    fun arch(): String? {
        val b64 = android.os.Process.is64Bit()
        val abis = (if (b64) android.os.Build.SUPPORTED_64_BIT_ABIS else android.os.Build.SUPPORTED_32_BIT_ABIS).toList()
        return when {
            "arm64-v8a" in abis -> "aarch64"
            "x86_64" in abis -> "x86_64"
            abis.any { it.startsWith("armeabi") } -> "arm"
            "x86" in abis -> "i686"
            else -> null
        }
    }
    private fun linker() = if (android.os.Process.is64Bit()) "/system/bin/linker64" else "/system/bin/linker"

    private fun base(c: Context) = File(c.filesDir, "pkg")
    fun prefix(c: Context) = File(base(c), "usr")
    private fun lists(c: Context) = File(base(c), "var/lib").apply { mkdirs() }
    private fun indexFile(c: Context) = File(lists(c), "Packages")

    /** name → version of what is installed. */
    fun installed(c: Context): Map<String, String> =
        File(lists(c), "installed").takeIf { it.isFile }?.readLines()?.mapNotNull { l -> l.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }?.toMap().orEmpty()
    private fun saveInstalled(c: Context, m: Map<String, String>) =
        File(lists(c), "installed").writeText(m.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" })

    private var cache: Map<String, Pkg>? = null

    private fun parse(text: String): Map<String, Pkg> {
        val out = HashMap<String, Pkg>()
        text.split("\n\n").forEach { block ->
            val f = HashMap<String, String>()
            block.lines().forEach { l -> val i = l.indexOf(": "); if (i > 0 && !l.startsWith(" ")) f[l.substring(0, i)] = l.substring(i + 2) }
            val n = f["Package"] ?: return@forEach
            val deps = (f["Depends"] ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }
                .map { alt -> alt.split('|').map { it.trim().substringBefore(' ').substringBefore('(').trim() }.filter { it.isNotEmpty() } }
            out[n] = Pkg(n, f["Version"] ?: "", deps, f["Filename"] ?: return@forEach, f["Size"]?.toLongOrNull() ?: 0L, f["SHA256"] ?: "", f["Description"] ?: "")
        }
        return out
    }

    /** pkg update: the list of packages, read again from the repository. */
    fun update(c: Context, out: (String) -> Unit): Boolean {
        val a = arch() ?: run { out("pkg: no packages for this processor\n"); return false }
        return try {
            out("Get: ${REPO}dists/stable/main/binary-$a/Packages\n")
            val t = fetch("${REPO}dists/stable/main/binary-$a/Packages").toString(Charsets.UTF_8)
            indexFile(c).writeText(t); cache = parse(t)
            out("${cache!!.size} packages can be installed.\n"); true
        } catch (e: Throwable) { out("pkg: the list could not be read (${e.message ?: e.javaClass.simpleName})\n"); false }
    }

    /** Packages installed by the other build (64-bit vs 32-bit) can't run in this one: they are cleared once, with the list. */
    private fun sameArch(c: Context) {
        val mark = File(base(c), "arch"); val a = arch() ?: return
        if (mark.isFile && mark.readText().trim() == a) return
        // no mark yet (set up before this check): the first program's ELF class (32/64-bit) tells which build installed it
        val wrong = if (mark.isFile) true else File(prefix(c), "bin").listFiles()?.asSequence()?.filter { it.isFile }
            ?.mapNotNull { f -> runCatching { f.inputStream().use { i -> val h = ByteArray(5); if (i.read(h) == 5 && h[0] == 0x7f.toByte() && h[1] == 'E'.code.toByte()) h[4].toInt() else null } }.getOrNull() }
            ?.firstOrNull()?.let { (it == 2) != android.os.Process.is64Bit() } ?: false
        if (wrong) { prefix(c).deleteRecursively(); indexFile(c).delete(); File(lists(c), "installed").delete(); cache = null }
        base(c).mkdirs(); mark.writeText(a)
    }

    private fun index(c: Context, out: (String) -> Unit): Map<String, Pkg>? {
        sameArch(c)
        cache?.let { return it }
        val f = indexFile(c)
        // a list older than a week is read again
        if (!f.isFile || System.currentTimeMillis() - f.lastModified() > 7L * 86_400_000L) { if (!update(c, out)) return if (f.isFile) parse(f.readText()).also { cache = it } else null }
        return cache ?: parse(f.readText()).also { cache = it }
    }

    private fun fetch(url: String): ByteArray {
        val con = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 60000; instanceFollowRedirects = true }
        try {
            if (con.responseCode !in 200..299) throw java.io.IOException("HTTP ${con.responseCode}")
            return con.inputStream.use { it.readBytes() }
        } finally { con.disconnect() }
    }

    /** The packages [names] need, dependencies first, without the ones already in. */
    private fun resolve(idx: Map<String, Pkg>, names: List<String>, have: Set<String>, out: (String) -> Unit): List<Pkg>? {
        val order = ArrayList<Pkg>(); val seen = HashSet<String>()
        fun visit(n: String): Boolean {
            if (n in seen || n in have) return true
            val p = idx[n] ?: return false
            seen += n
            for (alt in p.depends) { val pick = alt.firstOrNull { it in have || it in seen || it in idx } ?: continue; if (!visit(pick)) return false }
            order += p; return true
        }
        for (n in names) if (!visit(n)) { out("E: Unable to locate package $n\n"); return null }
        return order
    }

    fun install(c: Context, names: List<String>, out: (String) -> Unit) {
        val idx = index(c, out) ?: return
        val have = installed(c).toMutableMap()
        val todo = resolve(idx, names, have.keys, out) ?: return
        if (todo.isEmpty()) { out(names.joinToString("") { "$it is already the newest version (${have[it]}).\n" }); return }
        out("The following NEW packages will be installed:\n  " + todo.joinToString(" ") { it.name } + "\n")
        out("Need to get ${human(todo.sumOf { it.size })}.\n")
        for (p in todo) {
            try {
                out("Get: ${p.name} ${p.version}\n")
                val deb = fetch(REPO + p.file)
                if (p.sha.isNotEmpty() && sha256(deb) != p.sha) { out("E: ${p.name}: the file did not match its checksum, not installed\n"); return }
                val files = unpack(c, deb)
                File(lists(c), "${p.name}.list").writeText(files.joinToString("\n"))
                have[p.name] = p.version; saveInstalled(c, have)
                out("Setting up ${p.name} (${p.version}) …\n")
            } catch (e: Throwable) { out("E: ${p.name}: ${e.message ?: e.javaClass.simpleName}\n"); return }
        }
        writeEnv(c)
    }

    fun remove(c: Context, names: List<String>, out: (String) -> Unit) {
        val have = installed(c).toMutableMap()
        val pre = prefix(c)
        for (n in names) {
            if (n !in have) { out("$n is not installed\n"); continue }
            File(lists(c), "$n.list").takeIf { it.isFile }?.readLines()?.forEach { rel -> File(pre, rel).let { f -> if (!f.isDirectory) f.delete() } }
            File(lists(c), "$n.list").delete(); have.remove(n); out("Removing $n …\n")
        }
        saveInstalled(c, have); writeEnv(c)
    }

    fun search(c: Context, q: String, out: (String) -> Unit) {
        val idx = index(c, out) ?: return
        val hits = idx.values.filter { q.isEmpty() || it.name.contains(q, true) || it.desc.contains(q, true) }.sortedBy { it.name }.take(80)
        val have = installed(c)
        out(hits.joinToString("") { "${it.name}/stable ${it.version}${if (it.name in have) " [installed]" else ""}\n  ${it.desc}\n" }.ifEmpty { "no packages found\n" })
    }

    fun show(c: Context, n: String, out: (String) -> Unit) {
        val p = index(c, out)?.get(n) ?: run { out("E: No packages found\n"); return }
        out("Package: ${p.name}\nVersion: ${p.version}\nDepends: ${p.depends.joinToString(", ") { it.joinToString(" | ") }}\nDownload-Size: ${human(p.size)}\nDescription: ${p.desc}\n")
    }

    /** Unpacks a .deb's data.tar.xz into the prefix; returns the paths it wrote (relative to the prefix). */
    private fun unpack(c: Context, deb: ByteArray): List<String> {
        val pre = prefix(c).apply { mkdirs() }
        val written = ArrayList<String>()
        org.apache.commons.compress.archivers.ar.ArArchiveInputStream(deb.inputStream()).use { ar ->
            while (true) {
                val e = ar.nextArEntry ?: break
                if (!e.name.startsWith("data.tar")) continue
                val raw: java.io.InputStream = when {
                    e.name.endsWith(".xz") -> org.apache.commons.compress.compressors.xz.XZCompressorInputStream(ar)
                    e.name.endsWith(".gz") -> java.util.zip.GZIPInputStream(ar)
                    else -> ar
                }
                org.apache.commons.compress.archivers.tar.TarArchiveInputStream(raw).use { tar ->
                    while (true) {
                        val t = tar.nextTarEntry ?: break
                        val rel = t.name.removePrefix("./").let { if (it.startsWith(TERMUX_USR)) it.removePrefix(TERMUX_USR) else return@let null } ?: continue
                        if (rel.isEmpty()) continue
                        val dst = File(pre, rel)
                        if (!dst.canonicalPath.startsWith(pre.canonicalPath)) continue   // a path that leaves the prefix is skipped
                        when {
                            t.isDirectory -> dst.mkdirs()
                            t.isSymbolicLink -> {
                                dst.parentFile?.mkdirs(); dst.delete()
                                val target = t.linkName.let { if (it.startsWith("/$TERMUX_USR")) File(pre, it.removePrefix("/$TERMUX_USR")).path else it }
                                runCatching { android.system.Os.symlink(target, dst.path) }; written += rel
                            }
                            else -> {
                                dst.parentFile?.mkdirs()
                                dst.outputStream().use { tar.copyTo(it) }
                                if (t.mode and 0b001_001_001 != 0) dst.setExecutable(true, false)
                                written += rel
                            }
                        }
                    }
                }
            }
        }
        return written
    }

    /** ~/.pkg_env.sh: every program of the prefix's bin as an alias that starts it through the system linker. */
    fun writeEnv(c: Context) {
        val pre = prefix(c); val bin = File(pre, "bin"); val lib = File(pre, "lib").path
        val ld = linker()
        val sb = StringBuilder()
        sb.append("# written by Pulse's pkg: Termux packages run through $ld\n")
        sb.append("export PKG_PREFIX='${pre.path}'\n")
        sb.append("export TERMINFO='${pre.path}/share/terminfo'\n")
        sb.append("[ -f '${pre.path}/etc/tls/cert.pem' ] && export SSL_CERT_FILE='${pre.path}/etc/tls/cert.pem'\n")
        sb.append("_pke() { _b=\"\$1\"; shift; LD_LIBRARY_PATH='$lib' $ld \"\$PKG_PREFIX/bin/\$_b\" \"\$@\"; }\n")
        sb.append("_pki() { _i=\"\$1\"; _b=\"\$2\"; shift 2; LD_LIBRARY_PATH='$lib' $ld \"\$PKG_PREFIX/bin/\$_i\" \"\$PKG_PREFIX/bin/\$_b\" \"\$@\"; }\n")
        sb.append("_pks() { _b=\"\$1\"; shift; /system/bin/sh \"\$PKG_PREFIX/bin/\$_b\" \"\$@\"; }\n")
        val names = bin.listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
        val ok = Regex("^[A-Za-z0-9_.+-]+$")
        val lxNode = runCatching { File(LinuxEnv.prefix(c), "bin/node").exists() || File(LinuxEnv.prefix(c), "opt/node/bin/node").exists() }.getOrDefault(false)
        for (f in names) {
            if (!ok.matches(f.name)) continue
            // Node.js runs in the Linux environment when it is there: through the system linker npm can't start node again (its own path is the linker's)
            if (lxNode && f.name in LX_FRONT) continue
            val head = runCatching { f.inputStream().use { i -> val b = ByteArray(128); val n = i.read(b); if (n > 0) b.copyOf(n) else ByteArray(0) } }.getOrDefault(ByteArray(0))
            val line = when {
                head.size >= 4 && head[0] == 0x7f.toByte() && head[1] == 'E'.code.toByte() -> "_pke ${f.name}"
                head.size > 2 && head[0] == '#'.code.toByte() && head[1] == '!'.code.toByte() -> {
                    val shebang = String(head, Charsets.ISO_8859_1).substring(2).substringBefore('\n').trim()
                    val words = shebang.split(Regex("\\s+"))
                    // "#!/usr/bin/env python3" and "#!/data/data/com.termux/files/usr/bin/python3" both name the interpreter
                    val interp = (if (words[0].endsWith("/env")) words.getOrNull(1) else words[0].substringAfterLast('/')).orEmpty()
                    when {
                        interp == "sh" || (interp == "bash" && !File(bin, "bash").isFile) -> "_pks ${f.name}"
                        File(bin, interp).isFile -> "_pki $interp ${f.name}"
                        else -> "_pks ${f.name}"
                    }
                }
                else -> continue
            }
            sb.append("alias ${f.name}='$line'\n")
        }
        sb.append(linuxPart(c))
        File(TermSessionHome.home(c), ".pkg_env.sh").writeText(sb.toString())
    }

    const val ENV_MARK = "# pulse-linux-v4"
    /** The commands that are the Linux environment's whenever it has Node.js. */
    private val LX_FRONT = setOf("node", "npm", "npx", "corepack")

    /**
     * The phone shell's way into the Linux environment: `linux [command …]`, and node, npm, npx and every command npm installs globally
     * (dsh, tsc …) as if they were here. They run under PRoot, where Termux's own paths and the "#!/usr/bin/env node" lines of npm's
     * commands work; the folder they are typed in stays the folder they run in.
     */
    private fun linuxPart(c: Context): String {
        val lxp = LinuxEnv.prefix(c).path.replace("'", "")
        return """
            |$ENV_MARK
            |if [ -n "§PULSE_CMD" ]; then
            |  linux() { _l=§("§PULSE_CMD" "§PULSE_LOOK" linux-line "§@") || return §?; ( eval "§_l" ); }
            |  distro() { case "§1" in login|run|shell) shift; _l=§("§PULSE_CMD" "§PULSE_LOOK" distro-line "§@") || return §?; ( eval "§_l" ) ;; *) "§PULSE_CMD" "§PULSE_LOOK" distro "§@" ;; esac; }
            |  alias proot-distro=distro
            |  node-setup() { linux ${LinuxEnv.T_PREFIX}/libexec/pulse-node "§@"; _r=§?; [ -f "§HOME/.pkg_env.sh" ] && . "§HOME/.pkg_env.sh"; return §_r; }
            |  if [ -e '$lxp/bin/node' ] || [ -e '$lxp/opt/node/bin/node' ]; then
            |    _lxbins() {
            |      for _f in '$lxp'/bin/* '$lxp'/opt/npm/bin/*; do
            |        [ -L "§_f" ] || continue
            |        _n=§{_f##*/}
            |        case "§_n" in node|npm|npx|corepack|linux|*[!A-Za-z0-9_.-]*) continue ;; esac
            |        [ -e "/system/bin/§_n" ] && continue
            |        case "§(readlink "§_f")" in *node_modules/*) alias "§_n=linux §_n" ;; esac
            |      done
            |      unset _f _n
            |    }
            |    unalias node npm npx corepack 2>/dev/null
            |    node() { linux node "§@"; }
            |    npm() { linux ${LinuxEnv.T_PREFIX}/libexec/pulse-npm "§@"; _r=§?; _lxbins; return §_r; }
            |    npx() { linux npx "§@"; }
            |    corepack() { linux corepack "§@"; _r=§?; _lxbins; return §_r; }
            |    _lxbins
            |  fi
            |fi
            |""".trimMargin().replace('§', '$')
    }

    /** What is only right in the Linux environment: Node.js and the tools that build npm's native modules (node-gyp). */
    private val LX_PKGS = setOf("nodejs", "nodejs-lts", "npm", "yarn", "pnpm", "node-gyp", "build-essential")

    /** pkg install of Node.js: done by the Linux environment's own pkg (set up first when it isn't yet). */
    private fun linuxInstall(ctx: Context, sub: String, names: List<String>, out: (String) -> Unit) {
        if (!LinuxEnv.ready(ctx)) {
            out("Node.js runs in Pulse's Linux environment (Termux's packages under PRoot): setting it up once …\n")
            if (!LinuxEnv.install(ctx, out)) return
        }
        val verb = if (sub in setOf("uninstall", "remove", "rm", "purge")) "uninstall" else "install"
        // Node.js itself is nodejs.org's Linux build on glibc (node-setup): Termux's own one says "android" to npm, and npm packages
        // with native parts (dsh's node-pty, koffi, sharp; Claude Code's program) have nothing ready-made for that
        val node = names.filter { it in setOf("nodejs", "nodejs-lts", "npm") }
        val rest = names - node.toSet()
        var code = 0
        if (verb == "install" && node.isNotEmpty())
            code = runCatching { LinuxEnv.exec(ctx, "", "${LinuxEnv.T_PREFIX}/libexec/pulse-node lts") { out(it) } }.getOrElse { out("E: ${it.message}\n"); 1 }
        if (verb == "uninstall" && node.isNotEmpty()) { File(LinuxEnv.prefix(ctx), "opt/node").deleteRecursively(); out("Removed Node.js for Linux (npm's global packages in opt/npm stay)\n") }
        val pk = if (verb == "uninstall") names else rest
        if (code == 0 && pk.isNotEmpty())
            code = runCatching { LinuxEnv.exec(ctx, "", "export DEBIAN_FRONTEND=noninteractive; pkg $verb -y " + pk.joinToString(" ")) { out(it) } }.getOrElse { out("E: ${it.message}\n"); 1 }
        writeEnv(ctx)
        if (code == 0 && verb == "install" && node.isNotEmpty()) out("node, npm and npx work in this shell now; npm i -g <package> adds its commands here too (dsh, claude …).\n" +
            "Termux's own Node.js instead: linux pkg install nodejs\n")
    }

    /** The line that makes the shell read the aliases (each new shell, and after an install). */
    fun sourceLine(c: Context): String = File(TermSessionHome.home(c), ".pkg_env.sh").let { "[ -f '${it.path}' ] && . '${it.path}'" }

    private fun human(n: Long) = if (n > 1_048_576) "%.1f MB".format(n / 1_048_576f) else "${(n / 1024).coerceAtLeast(1)} kB"
    private fun sha256(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /** pkg / apt as Pulse answers them; true when [c] was one. Runs off the main thread, the lines go to [out]. */
    fun handle(ctx: Context, c: String, out: (String) -> Unit, done: () -> Unit): Boolean {
        val w = c.trim().split(Regex("\\s+"))
        if (w.firstOrNull() !in setOf("pkg", "apt", "apt-get")) return false
        val sub = w.getOrNull(1).orEmpty()
        val names = w.drop(2).filter { !it.startsWith("-") }
        val lxWant = sub in setOf("install", "add", "i", "uninstall", "remove", "rm", "purge") && names.any { it in LX_PKGS } && LinuxEnv.supported(ctx)
        if (lxWant && sub !in setOf("install", "add", "i") && !LinuxEnv.ready(ctx)) { out("${names.joinToString(" ")} is not installed\n"); done(); return true }
        Thread {
            if (lxWant) { runCatching { linuxInstall(ctx, sub, names, out) }.onFailure { out("E: ${it.message}\n") }; done(); return@Thread }
            when (sub) {
                "update" -> update(ctx, out)
                "upgrade" -> { update(ctx, out); val idx = cache.orEmpty(); val old = installed(ctx).filter { (n, v) -> idx[n]?.version?.let { it != v } == true }.keys.toList()
                    if (old.isEmpty()) out("All packages are up to date.\n") else { remove(ctx, old) {}; install(ctx, old, out) } }
                "install", "add", "i" -> if (names.isEmpty()) out("usage: pkg install <package>\n") else install(ctx, names, out)
                "uninstall", "remove", "rm", "purge" -> remove(ctx, names, out)
                "search", "s" -> search(ctx, names.joinToString(" "), out)
                "show" -> names.forEach { show(ctx, it, out) }
                "list-installed", "list" -> out(installed(ctx).entries.joinToString("") { "${it.key}/${it.value} [installed]\n" }.ifEmpty { "nothing installed yet: pkg install <package>\n" })
                else -> out("usage: pkg update | upgrade | install <pkg> | remove <pkg> | search <text> | show <pkg> | list-installed\n")
            }
            done()
        }.start()
        return true
    }
}

/** Where the terminal's home is (the same folder the shell starts in). */
internal object TermSessionHome {
    fun home(c: Context): File = c.filesDir

    /**
     * The folder a new terminal starts in: Download/Pulse on the phone's storage, so what is made there can be opened and edited in any file manager
     * (the home, with the shell's own files, stays private). Null when Pulse may not write there; the home is used then.
     */
    fun work(c: Context): File? = runCatching {
        val ok = if (android.os.Build.VERSION.SDK_INT >= 30) android.os.Environment.isExternalStorageManager()
            else androidx.core.content.ContextCompat.checkSelfPermission(c, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!ok) return@runCatching null
        File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Pulse").takeIf { (it.isDirectory || it.mkdirs()) && it.canWrite() }
    }.getOrNull()
}
