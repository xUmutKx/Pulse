package com.umutk.pulse.features.doctor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.umutk.pulse.PulseDirs
import com.umutk.pulse.features.PulseDiag
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun copyText(c: Context, text: String) {
    android.os.Handler(android.os.Looper.getMainLooper()).post {
        runCatching { (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Pulse", text.take(90_000))) }
    }
}

internal fun toast(c: Context, s: String) {
    android.os.Handler(android.os.Looper.getMainLooper()).post { Toast.makeText(c.applicationContext, s, Toast.LENGTH_SHORT).show() }
}

internal fun shareText(c: Context, text: String) {
    start(c, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.takeLast(90_000)), "Pulse"))
}

internal fun openAppNotifications(c: Context, pkg: String) {
    if (Build.VERSION.SDK_INT >= 26) openFirst(c, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg))
    else pkgScreen(c, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
}

/** The phone's state and every quick check as text. Blocking: call off the main thread. */
internal fun buildReport(c: Context): String = buildString {
    val ver = runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "?"
    appendLine("Pulse $ver · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()))
    troubles.filter { it.quick && it.check != null }.forEach { t ->
        val f = runCatching { t.check!!.invoke(c) }.getOrNull() ?: return@forEach
        appendLine("\n# " + tx(t.en, t.tr) + "  [" + f.lv.name + "]")
        appendLine(f.text)
    }
    val crashes = crashEntries(c).take(3)
    if (crashes.isNotEmpty()) { appendLine("\n# Pulse crashes"); crashes.forEach { appendLine(it.take(2000)); appendLine() } }
    if (PulseDiag.on(c)) { appendLine("\n# Analyzer"); appendLine(PulseDiag.text(c, null)) }
}

/** Saves [text] under Download/Pulse/Reports (or the app's own folder); returns where it went, null when it could not be written. */
internal fun saveReport(c: Context, text: String): String? {
    val name = "troubleshoot-" + SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(Date()) + ".txt"
    val pub = File(PulseDirs.sub("Reports"), name)
    if (runCatching { pub.parentFile?.mkdirs(); pub.writeText(text) }.isSuccess) return "Download/Pulse/Reports/$name"
    val own = File(c.getExternalFilesDir(null) ?: c.filesDir, name)
    return if (runCatching { own.writeText(text) }.isSuccess) own.path else null
}
