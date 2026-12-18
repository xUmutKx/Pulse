package com.umutk.pulse.features

import android.content.Context

/**
 * pkg install busybox: a static busybox (1.36.1) downloaded from Pulse's own release, checked by its SHA-256, and made the terminal's tools.
 * Android 10+ does not let an app run a program it wrote itself; it runs at once where the phone allows that, and in the root or Shizuku shell
 * (copied to /data/local/tmp, where those shells may run programs) everywhere else.
 */
internal object TermBusybox {
    private const val BASE = "https://github.com/xUmutKx/Pulse/releases/download/tools-bb-1/"
    // SHA-256 of the program itself (after gunzip)
    private val SHA = mapOf(
        "aarch64" to "ebd2865edcab0b590c7d0edb70d3e782cbfb541e518a390ced3a3e186509bc7f",
        "armv7" to "3d31efecd4d09625a5d04597ad857f3475d35e6d63a3365912a7edd4c60770a5",
        "x86_64" to "6d4ae568988ee24beb9dac4afdac4df67f90bbaed6ca47628da35ff5eb632a4c",
    )
    private const val PRIV_DIR = "/data/local/tmp/pulse-bin"

    private fun arch(): String? {
        // match the app's own process: the 32-bit build needs the armv7 busybox even on a 64-bit phone
        val abis = (if (android.os.Process.is64Bit()) android.os.Build.SUPPORTED_64_BIT_ABIS else android.os.Build.SUPPORTED_32_BIT_ABIS).toList()
        return when {
            "arm64-v8a" in abis -> "aarch64"
            "x86_64" in abis -> "x86_64"
            abis.any { it.startsWith("armeabi") } -> "armv7"
            else -> null
        }
    }

    fun file(home: String) = java.io.File(java.io.File(home, "bin"), "busybox")
    fun installed(home: String) = file(home).isFile

    /** Downloads, checks and sets busybox up; [out] gets each line for the screen. Runs off the main thread. */
    fun install(c: Context, home: String, out: (String) -> Unit, done: () -> Unit = {}) = Thread { try { installNow(c, home, out) } finally { done() } }.start()

    private fun installNow(c: Context, home: String, out: (String) -> Unit) {
        val a = arch() ?: run { out("busybox: no build for this processor (${android.os.Build.SUPPORTED_ABIS.joinToString()})\n"); return }
        try {
            val f = file(home); f.parentFile?.mkdirs()
            if (!f.isFile || sha(f) != SHA[a]) {
                out("Downloading busybox 1.36.1 ($a)…\n")
                val tmp = java.io.File(f.parentFile, "busybox.part")
                val con = (java.net.URL(BASE + "bb-$a.gz").openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = true }
                if (con.responseCode !in 200..299) { out("busybox: download failed (HTTP ${con.responseCode})\n"); return }
                java.util.zip.GZIPInputStream(con.inputStream).use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                if (sha(tmp) != SHA[a]) { tmp.delete(); out("busybox: the file did not match its checksum, not installed\n"); return }
                f.delete(); tmp.renameTo(f)
            }
            f.setExecutable(true, false); f.setReadable(true, false)
            // where the phone lets the app run it: every applet the phone lacks becomes a command in the terminal's own bin
            val list = runCatching { ProcessBuilder(f.path, "--list").redirectErrorStream(true).start().let { p -> p.inputStream.bufferedReader().readText().also { p.waitFor() } } }.getOrNull()
            if (list != null && list.lines().count { it.isNotBlank() } > 20) {
                var n = 0
                list.lines().map { it.trim() }.filter { it.isNotEmpty() && it != "busybox" }.forEach { ap ->
                    if (!java.io.File("/system/bin/$ap").exists()) runCatching { java.io.File(f.parentFile, ap).let { l -> if (!l.exists()) { android.system.Os.symlink(f.path, l.path); n++ } } }
                }
                out("busybox installed: ${list.lines().count { it.isNotBlank() }} commands, $n new ones added\n")
                return
            }
            // Android keeps the app from running it: a copy the root / Shizuku shell can run (the shell reads it from the app's shared folder)
            val shared = c.getExternalFilesDir(null)?.let { java.io.File(it, "busybox") }
            shared?.let { s -> f.inputStream().use { i -> s.outputStream().use { o -> i.copyTo(o) } } }
            out("busybox downloaded. Android does not let apps run programs they download; it runs in the root or Shizuku shell (tap root / shizuku above), set up there by: busybox-setup\n")
            if (TermSession.asRoot || TermSession.asShizuku) setupPrivileged(c)
        } catch (e: Throwable) { out("busybox: ${e.message ?: e.javaClass.simpleName}\n") }
    }

    /** The shell line that sets busybox up in a root or Shizuku shell (null when it was not downloaded yet). */
    fun setupLine(c: Context): String? {
        val src = c.getExternalFilesDir(null)?.let { java.io.File(it, "busybox") }?.takeIf { it.isFile }?.path ?: return null
        return "mkdir -p $PRIV_DIR && cp '$src' $PRIV_DIR/busybox && chmod 755 $PRIV_DIR/busybox && $PRIV_DIR/busybox --install -s $PRIV_DIR 2>/dev/null; export PATH=\$PATH:$PRIV_DIR; echo busybox ready"
    }

    /** In a root or Shizuku shell: copies busybox where that shell may run programs, links its commands and puts them on the PATH. */
    fun setupPrivileged(c: Context) {
        val src = c.getExternalFilesDir(null)?.let { java.io.File(it, "busybox") }?.takeIf { it.isFile }?.path ?: return
        TermSession.send("mkdir -p $PRIV_DIR && cp '$src' $PRIV_DIR/busybox && chmod 755 $PRIV_DIR/busybox && $PRIV_DIR/busybox --install -s $PRIV_DIR 2>/dev/null; export PATH=\$PATH:$PRIV_DIR; echo busybox ready", echo = false)
    }

    /** The PATH addition each new root / Shizuku shell gets once busybox is set up there. */
    fun pathLine(): String = "[ -x $PRIV_DIR/busybox ] && export PATH=\$PATH:$PRIV_DIR"

    private fun sha(f: java.io.File): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(65536); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
