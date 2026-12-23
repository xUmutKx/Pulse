package com.umutk.pulse.features

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.umutk.pulse.extras.blackout.Privilege
import com.umutk.pulse.tr
import java.io.File
import kotlin.concurrent.thread

/**
 * "What is making it lag": measures for eight seconds which threads of Pulse's own processes use the processor (an app may read its own
 * without root), with what the busy ones of this process were doing, and saves it to Download and the clipboard.
 */
object LagReport {
    @Volatile private var busy = false

    private class T(val pid: Int, val proc: String, val tid: Int, val name: String, val ticks: Long)

    // every process of Pulse's own user that /proc shows: its app processes and what they started (shells, the Linux programs)
    private fun read(): Map<Int, T> {
        val out = HashMap<Int, T>()
        val mine = android.os.Process.myUid()
        for (pid in File("/proc").list().orEmpty().mapNotNull { it.toIntOrNull() }) {
            if (runCatching { android.system.Os.stat("/proc/$pid").st_uid }.getOrNull() != mine) continue
            val proc = runCatching { File("/proc/$pid/cmdline").readText().replace('\u0000', ' ').trim().take(90) }.getOrDefault("").ifEmpty { "pid $pid" }
            File("/proc/$pid/task").list().orEmpty().forEach { id ->
                runCatching {
                    val st = File("/proc/$pid/task/$id/stat").readText()
                    val f = st.substringAfterLast(')').trim().split(' ')
                    out[id.toInt()] = T(pid, proc, id.toInt(), st.substringAfter('(').substringBeforeLast(')'), f[11].toLong() + f[12].toLong())
                }
            }
        }
        return out
    }

    fun start(context: Context) {
        val c = context.applicationContext
        if (busy) return
        busy = true
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        fun toast(s: String) = main.post { Toast.makeText(c, s, Toast.LENGTH_LONG).show() }
        // a few seconds first, to get to where it lags
        toast(tr("Measuring in 6 s", "6 sn sonra ölçülüyor"))
        thread(name = "pulse-lag-report") {
            try {
                Thread.sleep(6000)
                val text = measure(c, true)
                val saved = save(c, text)
                main.post { runCatching { c.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Pulse", text)) } }
                toast(if (saved) "Download/pulse-lag-report.txt" else tr("Report copied", "Rapor kopyalandı"))
            } catch (e: Throwable) {
                toast(tr("Report failed", "Rapor çıkarılamadı") + ": " + e.message)
            } finally {
                busy = false
            }
        }
    }

    /** The same report without anyone asking (CpuWatch): saved to Download, no toast, no clipboard, no root question. Blocking; null when it could not be made. */
    fun auto(c: Context, head: String): String? {
        if (busy) return null
        busy = true
        return try { (head + "\n" + measure(c, false)).also { save(c, it) } } catch (_: Throwable) { null } finally { busy = false }
    }

    private fun save(c: Context, text: String): Boolean =
        runCatching { File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "pulse-lag-report.txt").writeText(text) }.isSuccess

    /** Eight seconds of measuring. [ask]: root may be looked for, for the whole phone's list. */
    private fun measure(c: Context, ask: Boolean): String {
        val a = read(); val t0 = System.nanoTime()
        // the stacks of this process, a few times: what is seen most is what runs
        val stacks = HashMap<String, HashMap<String, Int>>()
        repeat(16) {
            Thread.sleep(500)
            for ((th, st) in Thread.getAllStackTraces()) if (th.state == Thread.State.RUNNABLE && st.isNotEmpty() && th !== Thread.currentThread()) {
                val key = st.take(14).joinToString("\n") { "    at $it" }
                stacks.getOrPut(th.name) { HashMap() }.merge(key, 1, Int::plus)
            }
        }
        val b = read(); val secs = (System.nanoTime() - t0) / 1e9
        val cores = Runtime.getRuntime().availableProcessors()
        val used = b.values.mapNotNull { t -> val d = t.ticks - (a[t.tid]?.ticks ?: 0L); if (d > 0) t to d / 100.0 / secs * 100 else null }.sortedByDescending { it.second }
        val text = buildString {
            appendLine("Pulse ${runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull()} · ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE} · $cores cores")
            appendLine("\n# Processes (% of one core, ${"%.0f".format(secs)} s)")
            used.groupBy { it.first.proc }.map { (p, l) -> p to l.sumOf { it.second } }.sortedByDescending { it.second }.forEach { appendLine("%.1f  %s".format(it.second, it.first)) }
            appendLine("\n# Threads")
            used.take(25).forEach { (t, pct) -> appendLine("%.1f  %s  [%s %d]".format(pct, t.name, t.proc.substringAfter(':', "main"), t.tid)) }
            appendLine("\n# Running code (this process, seen of 16)")
            stacks.entries.sortedByDescending { e -> e.value.values.sum() }.take(8).forEach { (name, m) ->
                val top = m.maxByOrNull { it.value } ?: return@forEach
                if (!top.key.contains("nativePollOnce")) { appendLine("$name (${top.value})"); appendLine(top.key) }
            }
            if (ask && Privilege.mode == Privilege.Mode.None) runCatching { Privilege.detect() }
            if (Privilege.mode != Privilege.Mode.None) { appendLine("\n# Whole phone"); appendLine(runCatching { Privilege.run("top -b -n 1 -m 15").text }.getOrDefault("")) }
        }
        return text
    }
}
