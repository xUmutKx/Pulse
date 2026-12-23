package com.umutk.pulse.features

import com.umutk.pulse.Shell
import com.umutk.pulse.tr

/** The terminal's "anr" command: the apps that stopped answering in the last hours ("anr 24", one hour by default), with the full dumps in Download/anr.txt. */
internal object AnrLog {
    fun report(arg: String): String {
        val hours = arg.trim().removeSuffix("h").toIntOrNull()?.coerceIn(1, 24 * 14) ?: 1
        if (Shell.root != true) Shell.detectRoot()
        // the system's log is open to root and to Shizuku (the ADB user) only
        val run: (String) -> String = if (Shell.root == true) Shell::runRoot else if (Shell.shizukuOk()) Shell::run else return tr("Root or Shizuku is needed to read the system's log.", "Sistem kaydını okumak için root ya da Shizuku gerekli.")
        val now = System.currentTimeMillis(); val from = now - hours * 3_600_000L
        val stamp = java.text.SimpleDateFormat("MM-dd HH:mm:ss.SSS", java.util.Locale.US)
        val events = runCatching { run("logcat -b events -d -v time -T '${stamp.format(java.util.Date(from))}' 2>/dev/null | grep am_anr") }.getOrDefault("").trim()
        // the dumps the system kept, those of the asked hours only: each one starts with its date
        val all = runCatching { run("dumpsys dropbox --print data_app_anr 2>/dev/null; dumpsys dropbox --print system_app_anr 2>/dev/null") }.getOrDefault("")
        val day = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        val parts = all.split(Regex("(?m)^=+$")).filter { p -> Regex("(?m)^(\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d)").find(p)?.let { m -> runCatching { day.parse(m.groupValues[1])!!.time >= from }.getOrDefault(false) } == true }
        if (events.isEmpty() && parts.isEmpty()) return tr("No ANR in the last $hours h.", "Son $hours saatte ANR yok.")
        val f = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "anr.txt")
        val saved = runCatching { f.writeText(events + "\n\n" + parts.joinToString("\n==========\n") { it.trim() }) }.isSuccess
        val names = parts.mapNotNull { p -> val t = Regex("\\d\\d:\\d\\d:\\d\\d").find(p)?.value; Regex("(?m)^Process: (\\S+)").find(p)?.let { m -> "$t  ${m.groupValues[1]}  " + Regex("(?m)^Subject: (.+)").find(p)?.groupValues?.get(1).orEmpty().take(110) } }
        return (if (names.isNotEmpty()) names.joinToString("\n") else events) + if (saved) "\n\n" + f.path else ""
    }
}
