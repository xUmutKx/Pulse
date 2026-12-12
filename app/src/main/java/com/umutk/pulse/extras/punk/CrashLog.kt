// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object CrashLog {
    private const val FILE_NAME = "crash.log"
    private const val MAX_BYTES = 512 * 1024L
    private val lock = Any()

    fun install(context: Context) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is LoggingHandler) return
        watchMainThread(context.applicationContext)
        recordPastAnrs(context.applicationContext)
        // a report whose screen could not open (the crash came while the store was in the background) opens now
        CrashReportActivity.showPending(context.applicationContext)
        Thread.setDefaultUncaughtExceptionHandler(LoggingHandler(context.applicationContext, current))
    }

    fun record(context: Context, label: String, error: Throwable) {
        val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        val entry = "\n${java.time.Instant.now()} · $label\n$trace\n"
        write(context, entry)
    }

    /** A crash or a freeze: written down and the "Send bug report" screen opens at once (in a process of its own, so it shows even while
     *  this one is dying or its UI thread is stuck). */
    fun report(context: Context, label: String, error: Throwable) {
        val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        val entry = "\n${java.time.Instant.now()} · $label\n$trace\n"
        write(context, entry)
        CrashReportActivity.show(context, label, entry)
    }

    private fun write(context: Context, entry: String) {
        synchronized(lock) {
            runCatching {
                val file = File(context.filesDir, FILE_NAME)
                file.appendText(entry)
                if (file.length() > MAX_BYTES) file.writeText(file.readText().takeLast((MAX_BYTES / 2).toInt()))
            }.onFailure { Log.e("PunkStoreCrashLog", "Could not write crash log", it) }
        }
    }

    /** A thread of its own pings the UI thread; when the UI thread does not answer for 5 seconds, what it is stuck on is written down
     *  (Android's "not responding" never reaches an uncaught-exception handler, so it was missing from this log). */
    private fun watchMainThread(c: Context) {
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        Thread({
            var reported = false
            while (true) {
                val answered = java.util.concurrent.atomic.AtomicBoolean(false)
                main.post { answered.set(true) }
                runCatching { Thread.sleep(5000) }
                if (!answered.get()) {
                    if (!reported) {
                        reported = true
                        val e = Throwable("UI thread blocked for 5+ s").apply { stackTrace = android.os.Looper.getMainLooper().thread.stackTrace }
                        // the bug report screen opens only while the store is on screen (a freeze in the background bothers nobody)
                        if (AppState.foreground) report(c, "ANR (not responding)", e) else record(c, "ANR (not responding)", e)
                    }
                } else reported = false
            }
        }, "anr-watch").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    /** Android 11+: the "not responding" kills of earlier runs, with the system's own trace, added once each. */
    private fun recordPastAnrs(c: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        Thread {
            runCatching {
                val am = c.getSystemService(android.app.ActivityManager::class.java)
                val prefs = c.getSharedPreferences("crashlog", Context.MODE_PRIVATE)
                val seen = prefs.getLong("anrSeen", 0L)
                val anrs = am.getHistoricalProcessExitReasons(c.packageName, 0, 10)
                    .filter { it.reason == android.app.ApplicationExitInfo.REASON_ANR && it.timestamp > seen && it.processName.endsWith(PunkInfo.PROCESS) }
                anrs.sortedBy { it.timestamp }.forEach { x ->
                    val trace = runCatching { x.traceInputStream?.bufferedReader()?.use { r -> r.readText() } }.getOrNull().orEmpty()
                    // the system trace is long: the UI thread's part is what matters
                    val mainPart = trace.substringAfter("\"main\"", "").substringBefore("\n\n").take(6000)
                    val entry = "\n${java.time.Instant.ofEpochMilli(x.timestamp)} · ANR (system)\n${x.description.orEmpty()}\n\"main\"$mainPart\n"
                    synchronized(lock) { runCatching { File(c.filesDir, FILE_NAME).appendText(entry) } }
                }
                anrs.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong("anrSeen", it).apply() }
                // a freeze Android ended the store for last time: the bug report screen opens now with what the system recorded
                if (anrs.isNotEmpty()) CrashReportActivity.show(c, "ANR (system)", anrs.joinToString("\n") { x ->
                    "${java.time.Instant.ofEpochMilli(x.timestamp)} · ${x.description.orEmpty()}"
                } + "\n\n" + read(c).takeLast(20000))
            }
        }.start()
    }

    fun read(context: Context): String = synchronized(lock) {
        runCatching { File(context.filesDir, FILE_NAME).takeIf { it.isFile }?.readText().orEmpty() }
            .getOrElse { "Could not read crash log: ${it.message}" }
    }

    fun clear(context: Context) {
        synchronized(lock) {
            runCatching { File(context.filesDir, FILE_NAME).delete() }
                .onFailure { Log.e("PunkStoreCrashLog", "Could not clear crash log", it) }
        }
    }

    private class LoggingHandler(
        private val context: Context,
        private val previous: Thread.UncaughtExceptionHandler?,
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, error: Throwable) {
            runCatching { report(context, "Uncaught exception on ${thread.name}", error) }
                .onFailure { runCatching { record(context, "Uncaught exception on ${thread.name}", error) } }
            previous?.uncaughtException(thread, error)
        }
    }
}

@Composable
fun CrashLogDialog(open: Boolean, context: Context, onDismiss: () -> Unit) {
    if (!open) return
    var content by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(open) {
        content = withContext(Dispatchers.IO) { CrashLog.read(context) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("Hata kayıtları", "Crash log")) },
        text = {
            SelectionContainer {
                Text(
                    content.ifBlank { t("Henüz hata kaydı yok.", "No crash log recorded yet.") }.takeLast(12000),
                    Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Punk Store crash log", content))
                onDismiss()
            }) { Text(t("Kopyala", "Copy")) }
        },
        dismissButton = {
            TextButton(onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) { CrashLog.clear(context) }
                    content = ""
                }
            }) { Text(t("Temizle", "Clear")) }
        },
    )
}
