// Punk Store 1.01 (github.com/xUmutKx/PunkStore, GPL-3.0), ported by tools/port_punkstore.py: do not edit by hand.
package com.umutk.pulse.extras.punk

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

/**
 * "Punk Store stopped / is not responding — send a bug report?" Opens at once when the store crashes or freezes. It runs in a process of
 * its own (":crash" in the manifest), so it shows even while the store's own process is being ended or its UI thread is stuck.
 * The report goes to the project's GitHub issues (title and log filled in), or can be shared / copied.
 */
class CrashReportActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(KEY_LABEL).remove(KEY_TEXT).remove(KEY_TR).commit()
        val label = intent.getStringExtra(KEY_LABEL).orEmpty()
        val log = intent.getStringExtra(KEY_TEXT).orEmpty()
        val tr = intent.getBooleanExtra(KEY_TR, false)
        fun tx(a: String, b: String) = if (tr) a else b
        val anr = label.startsWith("ANR")
        val report = buildReport(label, log)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val body = TextView(this).apply {
            text = tx(
                if (anr) "Punk Store yanıt vermiyor. Hata raporunu göndererek sorunun çözülmesine yardım edebilirsin." else "Punk Store bir hatayla karşılaştı. Hata raporunu göndererek sorunun çözülmesine yardım edebilirsin.",
                if (anr) "Punk Store is not responding. Sending the bug report helps get it fixed." else "Punk Store ran into an error. Sending the bug report helps get it fixed.",
            ) + "\n\n" + log.trim().take(4000)
            setTextIsSelectable(true)
            textSize = 12f
            setPadding(pad, pad / 2, pad, 0)
        }
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(tx(if (anr) "Uygulama yanıt vermiyor" else "Uygulama çöktü", if (anr) "App not responding" else "App crashed"))
            .setView(ScrollView(this).apply { addView(body) })
            .setCancelable(false)
            .setPositiveButton(tx("Hata raporu gönder", "Send bug report")) { _, _ -> send(label, report); finish() }
            .setNeutralButton(tx("Paylaş / kopyala", "Share / copy")) { _, _ -> share(report, tx("Paylaş", "Share")); finish() }
            .setNegativeButton(tx("Kapat", "Close")) { _, _ -> finish() }
            .setOnDismissListener { finish() }
            .show()
    }

    private fun buildReport(label: String, log: String): String {
        val version = PunkInfo.VERSION
        return buildString {
            append("**What happened:** ").append(label).append("\n\n")
            append("**App:** Punk Store ").append(version).append("\n")
            append("**Device:** ").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL)
                .append(" · Android ").append(android.os.Build.VERSION.RELEASE).append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\n")
            append("**ABIs:** ").append(android.os.Build.SUPPORTED_ABIS.joinToString()).append("\n\n")
            append("**Steps to reproduce:**\n\n\n")
            append("```\n").append(log.trim()).append("\n```\n")
        }
    }

    /** The project's "new issue" page with the report filled in; the address is kept short enough for browsers (the log's end is kept). */
    private fun send(label: String, report: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Punk Store bug report", report))
        val head = report.substringBefore("```")
        val log = report.substringAfter("```\n").substringBeforeLast("\n```")
        var body = head + "```\n" + log + "\n```\n"
        if (body.length > MAX_BODY) body = head + "```\n…" + log.takeLast((MAX_BODY - head.length - 20).coerceAtLeast(500)) + "\n```\n_(Full log copied to the clipboard)_\n"
        val title = "[Crash] " + (log.lineSequence().firstOrNull { it.contains("Exception") || it.contains("Error") || it.contains("blocked") }?.trim()?.take(100) ?: label)
        val uri = Uri.parse(ISSUES).buildUpon().appendQueryParameter("title", title).appendQueryParameter("body", body).appendQueryParameter("labels", "bug").build()
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { share(report, "Share") }
    }

    private fun share(report: String, title: String) {
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Punk Store bug report", report))
        runCatching {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Punk Store bug report").putExtra(Intent.EXTRA_TEXT, report), title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    companion object {
        private const val ISSUES = "https://github.com/xUmutKx/PunkStore/issues/new"
        private const val MAX_BODY = 6000
        private const val MAX_TEXT = 60_000
        private const val PREFS = "crashreport"
        private const val KEY_LABEL = "label"
        private const val KEY_TEXT = "text"
        private const val KEY_TR = "tr"
        @Volatile private var lastShown = 0L

        /** Opens the report screen now; it is also kept on disk, so when Android does not let it open (the store was in the background)
         *  it opens on the next start. */
        fun show(c: Context, label: String, text: String) {
            if (!com.umutk.pulse.CrashReport.enabled(c)) return
            val now = System.currentTimeMillis()
            if (now - lastShown < 10_000) return // one screen for a burst of errors
            lastShown = now
            val tr = runCatching { I18n.isTr }.getOrDefault(false)
            val t = text.takeLast(MAX_TEXT)
            runCatching { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LABEL, label).putString(KEY_TEXT, t).putBoolean(KEY_TR, tr).commit() }
            runCatching { c.startActivity(intent(c, label, t, tr)) }
        }

        fun showPending(c: Context) {
            if (!com.umutk.pulse.CrashReport.enabled(c)) return
            val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val label = p.getString(KEY_LABEL, null) ?: return
            val text = p.getString(KEY_TEXT, null).orEmpty()
            runCatching { c.startActivity(intent(c, label, text, p.getBoolean(KEY_TR, false))) }
        }

        private fun intent(c: Context, label: String, text: String, tr: Boolean) = Intent(c, CrashReportActivity::class.java)
            .putExtra(KEY_LABEL, label).putExtra(KEY_TEXT, text).putExtra(KEY_TR, tr)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
