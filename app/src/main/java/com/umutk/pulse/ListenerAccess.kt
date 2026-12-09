package com.umutk.pulse

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast

/**
 * Notification access (and usage access) for Pulse's listeners. On low-RAM phones (Android Go, many 32-bit ones) the system turns these settings
 * pages off ("Feature not available … slows down your phone"); the grant itself still works from the shell. So with root or Shizuku the access is
 * given directly (`cmd notification allow_listener`, `appops set`), and without them the settings page opens and the shell command is copied.
 */
object ListenerAccess {
    private fun listeners(c: Context): List<String> = runCatching {
        c.packageManager.queryIntentServices(Intent("android.service.notification.NotificationListenerService").setPackage(c.packageName), 0)
            .map { c.packageName + "/" + it.serviceInfo.name }
    }.getOrDefault(emptyList())

    fun lowRam(c: Context): Boolean = runCatching { c.getSystemService(ActivityManager::class.java).isLowRamDevice }.getOrDefault(false)

    fun script(c: Context): String = (listeners(c).map { "cmd notification allow_listener $it" } +
        "appops set ${c.packageName} GET_USAGE_STATS allow").joinToString("; ")

    /** Gives notification access: by the shell when Pulse has root or Shizuku, else the system page (and on a low-RAM phone the command is copied). */
    fun open(c: Context, action: String = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) {
        val app = c.applicationContext
        Thread {
            val done = runCatching {
                val m = com.umutk.pulse.extras.blackout.Privilege.detect()
                if (m == com.umutk.pulse.extras.blackout.Privilege.Mode.None) false
                else { com.umutk.pulse.extras.blackout.Privilege.run(script(app)); androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(app).contains(app.packageName) }
            }.getOrDefault(false)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (done) { Toast.makeText(app, tr("Notification access on", "Bildirim erişimi açıldı"), Toast.LENGTH_SHORT).show(); return@post }
                runCatching { c.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                if (lowRam(app)) {
                    val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", "adb shell \"" + script(app) + "\""))
                    Toast.makeText(app, tr("This phone hides the page: Shizuku or the copied adb command turns it on", "Bu telefon sayfayı gizliyor: Shizuku ya da kopyalanan adb komutu açar"), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
