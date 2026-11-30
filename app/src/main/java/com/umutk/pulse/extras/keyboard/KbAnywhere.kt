package com.umutk.pulse.extras.keyboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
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

    /** Shows the accessibility keyboard so it also works over apps without an editable field. */
    fun show(c: Context) {
        AccessKeyboard.setOn(c, true)
        if (!AccessKeyboard.serviceEnabled(c)) {
            Toast.makeText(c, tr("Enable Pulse Keyboard in Accessibility settings, then try again", "Erişilebilirlik ayarlarından Pulse Klavye'yi etkinleştirip tekrar dene"), Toast.LENGTH_LONG).show()
            runCatching { c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        val service = AccessKeyboardService.instance
        if (service != null) service.showAnywhere()
        else Toast.makeText(c, tr("Pulse's accessibility keyboard is starting; try again", "Pulse erişilebilirlik klavyesi başlatılıyor; tekrar dene"), Toast.LENGTH_LONG).show()
    }

    fun post(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null)
            nm.createNotificationChannel(NotificationChannel(CH, tr("Keyboard anywhere", "Her yerde klavye"), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) })
        val pi = PendingIntent.getBroadcast(c, ID, Intent(c, KbAnywhereReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, CH)
            .setSmallIcon(R.drawable.ic_float_keyboard)
            .setContentTitle(tr("Keyboard", "Klavye"))
            .setContentText(tr("Tap to show the keyboard here", "Klavyeyi burada göstermek için dokun"))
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
