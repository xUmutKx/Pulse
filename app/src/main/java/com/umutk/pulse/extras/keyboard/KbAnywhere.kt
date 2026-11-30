package com.umutk.pulse.extras.keyboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.umutk.pulse.R
import com.umutk.pulse.tr

/**
 * The keyboard anywhere: a quiet notification whose tap shows Pulse Keyboard over the app in front, even when it has no text box.
 */
object KbAnywhere {
    private const val CH = "kb_anywhere"
    private const val ID = 7411
    private fun prefs(c: Context) = c.getSharedPreferences("pulse_kb_tile", Context.MODE_PRIVATE)
    fun on(c: Context) = prefs(c).getBoolean("anywhere", false)

    fun set(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("anywhere", on).apply()
        if (on) post(c) else c.getSystemService(NotificationManager::class.java)?.cancel(ID)
    }

    private const val PENDING_SHOW = "pending_show"
    fun consumePendingShow(c: Context): Boolean {
        val p = prefs(c)
        val show = p.getBoolean(PENDING_SHOW, false)
        if (show) p.edit().putBoolean(PENDING_SHOW, false).apply()
        return show
    }

    /** Toggles the same overlay from Toolkit, its notification, and Quick Settings. */
    fun show(c: Context) {
        val service = AccessKeyboardService.instance
        if (service != null && AccessKeyboard.serviceEnabled(c)) {
            service.toggleAnywhere()
            return
        }
        AccessKeyboard.setOn(c, true)
        prefs(c).edit().putBoolean(PENDING_SHOW, true).apply()
        Thread {
            if (!AccessKeyboard.serviceEnabled(c) && com.umutk.pulse.BuildConfig.ROOT_ALLOWED) {
                if (com.umutk.pulse.Shell.root != true) com.umutk.pulse.Shell.detectRoot()
                if (com.umutk.pulse.Shell.root == true) enableWithRoot(c)
            }
            repeat(20) {
                if (AccessKeyboardService.instance != null && AccessKeyboard.serviceEnabled(c)) return@Thread
                Thread.sleep(150)
            }
            if (!AccessKeyboard.serviceEnabled(c) || AccessKeyboardService.instance == null) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(c, tr("Enable Pulse Keyboard in Accessibility settings", "Erişilebilirlik ayarlarından Pulse Klavye'yi etkinleştir"), Toast.LENGTH_LONG).show()
                    runCatching { c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }.start()
    }

    private fun enableWithRoot(c: Context) {
        val id = android.content.ComponentName(c, AccessKeyboardService::class.java).flattenToString()
        val script = "ID='$id'; CUR=\"\$(settings get secure enabled_accessibility_services)\"; " +
            "case \":\$CUR:\" in *\":\$ID:\"*) ;; null|\"\") settings put secure enabled_accessibility_services \"\$ID\" ;; " +
            "*) settings put secure enabled_accessibility_services \"\$CUR:\$ID\" ;; esac; " +
            "settings put secure accessibility_enabled 1; settings get secure enabled_accessibility_services"
        runCatching { com.umutk.pulse.Shell.runRoot(script) }
    }

    fun post(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null)
            nm.createNotificationChannel(NotificationChannel(CH, tr("Keyboard anywhere", "Her yerde klavye"), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
        val pi = PendingIntent.getBroadcast(c, ID, Intent(c, KbAnywhereReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, CH)
            .setSmallIcon(R.drawable.ic_float_keyboard)
            .setContentTitle(tr("Keyboard", "Klavye"))
            .setContentText(tr("Tap to show or hide the keyboard", "Klavyeyi açmak veya kapatmak için dokun"))
            .setContentIntent(pi).setOngoing(true).setSilent(true).setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        runCatching { nm.notify(ID, n) }
    }
}

/** The notification's tap: the keyboard floats over the app in front. */
class KbAnywhereReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { KbAnywhere.show(c) }
}
