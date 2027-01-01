package com.umutk.pulse

import android.content.Context
import android.os.Environment
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the last crash of Pulse as a text file, so it can be read without a computer: Download/Pulse/crash.txt (or, when that
 * folder cannot be written, the app's own folder). The previous handler still runs, so the normal crash dialog and report stay.
 */
object CrashSaver {
    fun install(app: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            // the crash itself is always written (the log is read to fix it), and the record switches on after it
            runCatching { write(app, t, e) }
            runCatching { com.umutk.pulse.features.PulseDiag.onError(app) }
            prev?.uncaughtException(t, e)
        }
        // the main process also reads, at every start, why the Pulse processes died since last time (a crash while the app was closed, a native crash, a hang, a kill for memory)
        if (processName(app) == app.packageName) Thread { runCatching { recordExits(app) } }.apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    /** Reads the newest ends of the Pulse processes now (a freeze a moment ago shows at once), then the whole log. */
    fun readNow(app: Context): String {
        if (processName(app) == app.packageName) runCatching { recordExits(app) }
        val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Pulse/Crash/crash-log.txt")
        val own = File(app.filesDir, "crash-log.txt"); val ext = File(app.getExternalFilesDir(null) ?: app.filesDir, "crash-log.txt")
        return listOf(pub, own, ext).distinct().filter { runCatching { it.isFile }.getOrDefault(false) }.joinToString("\n") { runCatching { it.readText() }.getOrDefault("") }
    }

    /** The log's entries, newest first by the time on each ("=====" headers; the version lines left out). */
    fun newestFirst(text: String): List<String> = text.split("\n=====").map { it.removePrefix("=====").trim().lines().filterNot { l -> l.startsWith("# Pulse") }.joinToString("\n").trim() }
        .filter { it.isNotBlank() && !it.startsWith("#") && !ordinary(it) }.sortedByDescending { it.take(19) }

    /** A logged process end that is no fault (swiped away, updated, memory taken back, killed by the system with signal 9): older versions wrote these too. */
    private fun ordinary(entry: String): Boolean {
        val reason = entry.lineSequence().first().split("  ").getOrNull(1) ?: return false
        if (reason == "JAVA CRASH" || reason !in REASONS.values) return false
        val status = Regex("status=(-?\\d+)").find(entry)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return !fault(REASONS.entries.first { it.value == reason }.key, status)
    }

    /** Only these ends of a process mean something went wrong: a crash, a native crash, a hang, a failed start, too much CPU or a signal other than SIGKILL. */
    private fun fault(reason: Int, status: Int): Boolean = reason in setOf(4, 5, 6, 7, 9) || (reason == 2 && status != 9)

    /** Empties the log (both places it can be). */
    fun clear(app: Context) {
        runCatching { File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Pulse/Crash/crash-log.txt").writeText("") }
        runCatching { File(app.filesDir, "crash-log.txt").writeText("") }
    }

    private fun processName(app: Context): String =
        if (android.os.Build.VERSION.SDK_INT >= 28) android.app.Application.getProcessName() ?: app.packageName else app.packageName

    /** Download/Pulse/crash-log.txt: every crash and every unusual end of a Pulse process, one after the other (crash.txt keeps only the last crash). */
    private fun logFile(app: Context): File {
        val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Pulse/Crash/crash-log.txt")
        val ok = runCatching { pub.parentFile?.mkdirs(); pub.appendText(""); true }.getOrDefault(false)
        return if (ok) pub else File(app.getExternalFilesDir(null) ?: app.filesDir, "crash-log.txt")
    }

    @Synchronized
    private fun appendLog(app: Context, text: String) {
        // kept only while the analyzer is allowed (the setup asks; on by default in 2.3.1)
        if (!com.umutk.pulse.features.PulseDiag.on(app)) return
        val f = logFile(app)
        // a log that grows past 300 KB loses its older half
        if (f.length() > 300_000) runCatching { val all = f.readText(); f.writeText("=====" + all.substring(all.length / 2).substringAfter("\n=====", "")) }
        f.appendText(text)
    }

    private val REASONS = mapOf(0 to "UNKNOWN", 1 to "EXIT_SELF", 2 to "SIGNALED", 3 to "LOW_MEMORY", 4 to "CRASH", 5 to "CRASH_NATIVE", 6 to "ANR", 7 to "INITIALIZATION_FAILURE",
        8 to "PERMISSION_CHANGE", 9 to "EXCESSIVE_RESOURCE_USAGE", 10 to "USER_REQUESTED", 11 to "USER_STOPPED", 12 to "DEPENDENCY_DIED", 13 to "OTHER", 14 to "FREEZER", 15 to "PACKAGE_STATE_CHANGE", 16 to "PACKAGE_UPDATED")

    /** Reads the new process ends now (the report question asks after a freeze too); safe to call from any thread of the main process. */
    fun syncExits(app: Context) { if (processName(app) == app.packageName) runCatching { recordExits(app) } }

    /** Android keeps the last reasons a process of the app ended (API 30+). Whatever is new since the last start is written to the log, with the process name and the system's own words. */
    @Synchronized
    private fun recordExits(app: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        val sp = app.getSharedPreferences("crash_saver", Context.MODE_PRIVATE)
        val last = sp.getLong("lastExit", 0L)
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val list = am.getHistoricalProcessExitReasons(app.packageName, 0, 25).filter { it.timestamp > last }.sortedBy { it.timestamp }
        if (list.isEmpty()) return
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        // the ordinary ends are not written: they filled the log every day with nothing to fix
        val faults = list.filter { fault(it.reason, it.status) && !it.processName.contains("webview") }
        if (faults.isEmpty()) { sp.edit().putLong("lastExit", list.maxOf { it.timestamp }).apply(); return }
        val out = StringBuilder()
        for (e in faults) {
            val reason = REASONS[e.reason] ?: e.reason.toString()
            out.append("===== ").append(df.format(Date(e.timestamp))).append("  ").append(reason).append("  ").append(e.processName).append('\n')
            out.append("status=").append(e.status).append(" importance=").append(e.importance).append(" pss=").append(e.pss).append("K rss=").append(e.rss).append("K\n")
            if (!e.description.isNullOrBlank()) out.append("description: ").append(e.description).append('\n')
            if (e.reason == 6 || e.reason == 5 || e.reason == 2) {
                // a hang's trace; a native crash has a binary report, of which only the readable part is kept
                val trace = traceOf(e, 4000)
                if (trace.isNotBlank()) out.append(trace).append('\n')
            }
            out.append('\n')
        }
        // a freeze (ANR) or a native crash of a Pulse process asks for a report on the next screen too, like a Java crash does
        list.lastOrNull { (it.reason == 6 || it.reason == 5) && it.processName.startsWith(app.packageName) }?.let { e ->
            runCatching { com.umutk.pulse.features.PulseDiag.onError(app) }
            val trace = traceOf(e, 8000).lines().filter { it.isNotBlank() }.take(30).joinToString("\n")
            runCatching {
                File(app.filesDir, "crash-pending.txt").writeText(
                    "Pulse " + runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrDefault("?") + "\n" +
                        "Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + "), " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\n" +
                        (if (e.reason == 6) "ANR" else "Native crash") + " in " + e.processName + " at " + df.format(Date(e.timestamp)) + "\n" +
                        e.description.orEmpty() + "\n\n" + trace,
                )
            }
        }
        out.insert(0, "# Pulse ${runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrDefault("?")}  Android ${android.os.Build.VERSION.RELEASE}  ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n")
        appendLog(app, out.toString())
        sp.edit().putLong("lastExit", list.maxOf { it.timestamp }).apply()
    }

    /** What the system kept of an end: a hang's own text, or of a native crash the thread that crashed with its call stack. */
    @androidx.annotation.RequiresApi(30)
    private fun traceOf(e: android.app.ApplicationExitInfo, max: Int): String {
        val raw = runCatching { e.traceInputStream?.use { it.readBytes() } }.getOrNull() ?: return ""
        if (e.reason == 5) runCatching { tombstone(raw) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return it.take(max) }
        return String(raw, 0, minOf(raw.size, max * 2), Charsets.ISO_8859_1).filter { it == '\n' || it == '\t' || it in ' '..'~' }.take(max)
    }

    /** One message of the binary report (protobuf): field number to its values, a Long or a slice of the bytes. */
    private class Msg(val b: ByteArray, from: Int, val to: Int) {
        val f = HashMap<Int, ArrayList<Any>>()
        private var i = from
        private fun varint(): Long { var r = 0L; var s = 0; while (i < to) { val x = b[i++].toInt(); r = r or ((x and 0x7f).toLong() shl s); if (x >= 0) break; s += 7 }; return r }
        init {
            while (i < to) {
                val key = varint().toInt()
                val v: Any = when (key and 7) {
                    0 -> varint()
                    1 -> { i += 8; 0L }
                    5 -> { i += 4; 0L }
                    2 -> { val n = varint().toInt(); require(n >= 0 && n <= to - i); val at = i; i += n; intArrayOf(at, at + n) }
                    else -> error("wire type")
                }
                f.getOrPut(key ushr 3) { ArrayList() }.add(v)
            }
        }
        fun num(k: Int) = f[k]?.firstOrNull() as? Long ?: 0L
        fun msgs(k: Int) = f[k].orEmpty().filterIsInstance<IntArray>().map { Msg(b, it[0], it[1]) }
        fun text(k: Int) = (f[k]?.firstOrNull() as? IntArray)?.let { String(b, it[0], it[1] - it[0], Charsets.UTF_8) }.orEmpty()
    }

    /** The system's native crash report in readable lines: signal, message, cause and the stack of the crashed thread. */
    private fun tombstone(raw: ByteArray): String {
        val t = Msg(raw, 0, raw.size)
        val out = StringBuilder()
        t.msgs(10).firstOrNull()?.let { s ->
            out.append("signal ").append(s.num(1)).append(' ').append(s.text(2)).append(' ').append(s.text(4))
            if (s.num(8) != 0L) out.append(" at 0x").append(java.lang.Long.toHexString(s.num(9)))
            out.append('\n')
        }
        t.text(14).takeIf { it.isNotBlank() }?.let { out.append("abort: ").append(it.take(600)).append('\n') }
        t.msgs(15).forEach { out.append("cause: ").append(it.text(1)).append('\n') }
        val tid = t.num(6)
        val th = t.msgs(16).firstOrNull { it.num(1) == tid }?.msgs(2)?.firstOrNull() ?: return out.toString()
        out.append("thread ").append(th.text(2)).append('\n')
        th.msgs(4).take(40).forEachIndexed { n, fr ->
            out.append("\t#").append(n).append(" 0x").append(java.lang.Long.toHexString(fr.num(1))).append(' ')
                .append(fr.text(6).substringAfterLast('/')).append(' ').append(fr.text(4).take(160)).append('\n')
        }
        return out.toString()
    }

    private fun write(app: Context, t: Thread, e: Throwable) {
        val sw = StringWriter(); e.printStackTrace(PrintWriter(sw))
        val text = buildString {
            append(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())).append('\n')
            append("Pulse ").append(runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrDefault("?")).append('\n')
            append("process: ").append(processName(app)).append("  thread: ").append(t.name).append('\n').append('\n')
            append(sw.toString())
        }
        // the report the next start offers to send (see CrashReport): what the error is, on which Pulse and phone, nothing personal
        runCatching {
            File(app.filesDir, "crash-pending.txt").writeText(
                "Pulse " + runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrDefault("?") + "\n" +
                    "Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + "), " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\n" +
                    "process: " + processName(app) + "  thread: " + t.name + "\n\n" + sw.toString().lines().take(30).joinToString("\n"),
            )
        }
        runCatching { appendLog(app, "===== " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()) + "  JAVA CRASH  " + processName(app) + "  thread " + t.name + "\n" + sw.toString().lines().take(40).joinToString("\n") + "\n\n") }
        val pub = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Pulse/Crash/crash.txt")
        val ok = runCatching { pub.parentFile?.mkdirs(); pub.writeText(text); true }.getOrDefault(false)
        if (!ok) { runCatching { File(app.getExternalFilesDir(null) ?: app.filesDir, "crash.txt").writeText(text) }; File(app.filesDir, "crash.txt").writeText(text) }
    }
}
