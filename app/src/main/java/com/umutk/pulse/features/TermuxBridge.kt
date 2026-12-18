package com.umutk.pulse.features

import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Termux's commands in Pulse's shell:
 *  - the termux-* helpers that need no Termux at all (storage links, open, clipboard, toast, vibrate, share, battery, Wi-Fi) are answered here;
 *  - Termux's packages (pkg, apt, python, git …) run inside Termux: with root the shell moves into Termux's own user (live output),
 *    without root through Termux's RUN_COMMAND service (Termux must allow it: allow-external-apps = true in ~/.termux/termux.properties).
 */
internal object TermuxBridge {
    const val PKG = "com.termux"
    const val PREFIX = "/data/data/com.termux/files/usr"
    const val HOME = "/data/data/com.termux/files/home"
    val TERMUX_CMDS = setOf("pkg", "apt", "apt-get", "dpkg", "python", "python3", "pip", "pip3", "wget", "curl", "git", "node", "npm", "nano", "vim", "nvim", "ssh", "scp",
        "gcc", "clang", "make", "cmake", "rustc", "cargo", "go", "java", "ruby", "perl", "php", "lua", "ffmpeg", "yt-dlp", "htop", "tmux", "zsh", "fish", "openssl", "termux-change-repo", "termux-info")

    fun installed(c: Context) = runCatching { c.packageManager.getPackageInfo(PKG, 0) }.isSuccess

    /** Termux's user id (its files belong to it), read through root. */
    fun uid(): Int? {
        if (com.umutk.pulse.Shell.root != true) return null
        return runCatching { com.umutk.pulse.Shell.runRoot("stat -c %u /data/data/$PKG").trim().lines().last().trim().toInt() }.getOrNull()?.takeIf { it >= 10000 }
    }

    /** The shell line that opens Termux's own bash (its user, its home, its packages) through root, for a real terminal to run; null without root or Termux. */
    fun shellLine(): String? {
        val uid = uid() ?: return null
        return "su $uid -c 'cd $HOME 2>/dev/null; exec /system/bin/env -i HOME=$HOME PREFIX=$PREFIX PATH=$PREFIX/bin:/system/bin TMPDIR=$PREFIX/tmp LANG=en_US.UTF-8 TERM=xterm-256color COLORTERM=truecolor " +
            "ANDROID_DATA=/data ANDROID_ROOT=/system LD_PRELOAD=$PREFIX/lib/libtermux-exec.so $PREFIX/bin/bash -l'"
    }

    fun why(c: Context): String = when {
        !installed(c) -> "Termux is not installed: its packages (pkg, python, git …) come with it. Pulse's shell has the phone's own tools; 'pkg install busybox' adds 300+ commands."
        else -> "Termux did not take the command: open Termux once, put allow-external-apps = true in ~/.termux/termux.properties, and allow Pulse to run commands in Termux (app permissions). With root it runs directly."
    }

    /** Runs [cmd] in Termux through its RUN_COMMAND service; the output comes back into the shell. False when Termux cannot be asked. */
    fun runCommand(c: Context, cmd: String): Boolean {
        if (!installed(c)) return false
        if (androidx.core.content.ContextCompat.checkSelfPermission(c, "com.termux.permission.RUN_COMMAND") != android.content.pm.PackageManager.PERMISSION_GRANTED) return false
        val id = (System.nanoTime() and 0xffff).toInt()
        val back = Intent(c, TermuxResultReceiver::class.java).setAction("com.umutk.pulse.TERMUX_RESULT").putExtra("cmd", cmd)
        val pi = android.app.PendingIntent.getBroadcast(c, id, back, android.app.PendingIntent.FLAG_MUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val i = Intent("com.termux.RUN_COMMAND").setClassName(PKG, "com.termux.app.RunCommandService")
            .putExtra("com.termux.RUN_COMMAND_PATH", "$PREFIX/bin/bash")
            .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", cmd))
            .putExtra("com.termux.RUN_COMMAND_WORKDIR", HOME)
            .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            .putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pi)
        return runCatching { c.startService(i); TermSession.appendOut("(running in Termux …)") }.isSuccess
    }

    /** The termux-* helpers answered by Pulse; true when [line] was one of them. */
    fun builtin(c: Context, line: String, home: String): Boolean {
        val out = builtinOut(c, line, home, TermSession.cwd.ifEmpty { home }) ?: return false
        TermSession.text += "$ $line\n"
        if (out.isNotEmpty()) TermSession.appendOut(out)
        return true
    }

    /** The answer to one of the Termux commands Pulse answers itself (null when [line] is none of them); [cwd] is the folder it was run in. Called on the main thread. */
    fun builtinOut(c: Context, line: String, home: String, cwd: String): String? {
        val w = line.trim().split(Regex("\\s+"))
        val rest = line.trim().substringAfter(' ', "").trim()
        val out: String = when (w[0]) {
            "termux-setup-storage" -> {
                // ~/storage with the usual folders of the phone, as Termux makes them
                val st = File(home, "storage").apply { mkdirs() }
                val sd = android.os.Environment.getExternalStorageDirectory()
                val links = mapOf("shared" to sd, "downloads" to File(sd, "Download"), "dcim" to File(sd, "DCIM"), "pictures" to File(sd, "Pictures"),
                    "music" to File(sd, "Music"), "movies" to File(sd, "Movies"), "documents" to File(sd, "Documents"))
                links.forEach { (n, t) -> val l = File(st, n); if (!l.exists()) runCatching { android.system.Os.symlink(t.path, l.path) } }
                val can = android.os.Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager()
                if (!can) runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, android.net.Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                "~/storage: " + links.keys.joinToString(" ") + if (can) "" else "\nallow all-files access, then run it again"
            }
            "termux-open", "termux-open-url" -> {
                if (rest.isEmpty()) "usage: ${w[0]} <file|url>" else {
                    val f = File(rest).let { if (it.isAbsolute) it else File(cwd, rest) }
                    runCatching {
                        if (f.exists()) Downloads.openFile(c, f)
                        else c.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(rest)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.fold({ "" }, { "cannot open: ${it.message}" })
                }
            }
            "termux-clipboard-get" -> (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString().orEmpty()
            "termux-clipboard-set" -> { (c.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("terminal", rest)); "" }
            "termux-toast" -> { android.widget.Toast.makeText(c, rest, android.widget.Toast.LENGTH_SHORT).show(); "" }
            "termux-vibrate" -> {
                val ms = w.indexOf("-d").takeIf { it > 0 }?.let { w.getOrNull(it + 1)?.toLongOrNull() } ?: 300L
                runCatching { (c.getSystemService(android.os.Vibrator::class.java)).vibrate(android.os.VibrationEffect.createOneShot(ms, android.os.VibrationEffect.DEFAULT_AMPLITUDE)) }; ""
            }
            "termux-share" -> {
                val f = File(rest).let { if (it.isAbsolute) it else File(cwd, rest) }
                runCatching {
                    val send = if (f.isFile) Intent(Intent.ACTION_SEND).setType("*/*").putExtra(Intent.EXTRA_STREAM, androidx.core.content.FileProvider.getUriForFile(c, c.packageName + ".files", f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    else Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, rest)
                    c.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.fold({ "" }, { "cannot share: ${it.message}" })
            }
            "termux-battery-status" -> {
                val b = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val lvl = b?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1; val sc = b?.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100) ?: 100
                val temp = (b?.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
                val plug = (b?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
                "{\n  \"percentage\": ${if (sc > 0) lvl * 100 / sc else lvl},\n  \"plugged\": $plug,\n  \"temperature\": $temp\n}"
            }
            "termux-wifi-connectioninfo" -> {
                @Suppress("DEPRECATION") val wi = (c.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).connectionInfo
                "{\n  \"ssid\": \"${wi?.ssid?.trim('"')}\",\n  \"rssi\": ${wi?.rssi},\n  \"link_speed_mbps\": ${wi?.linkSpeed}\n}"
            }
            else -> return null
        }
        return out
    }
}

/** Termux's answer to a RUN_COMMAND: its output goes into the shell. */
class TermuxResultReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val r = i.getBundleExtra("result") ?: return
        val out = r.getString("stdout").orEmpty() + r.getString("stderr").orEmpty()
        val err = r.getString("errmsg").orEmpty()
        TermSession.appendOut((out + if (err.isNotBlank()) "\n$err" else "").trimEnd() + "\n[exit ${r.getInt("exitCode", 0)}]")
    }
}
