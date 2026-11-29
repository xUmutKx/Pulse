package com.umutk.pulse.extras.keyboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.umutk.pulse.R
import com.umutk.pulse.tr

/**
 * The keyboard anywhere, as Hacker's Keyboard had it: a quiet notification whose tap shows Pulse Keyboard floating over what is in front (a terminal, a game,
 * a page with no text box of its own). The keyboard must be the phone's keyboard; otherwise the tap opens the floating keyboard over a hidden text box.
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

    /** Shows the keyboard now: the keyboard's own service when it is the phone's keyboard, else the floating window. */
    fun show(c: Context) {
        val kb = PulseKeyboardService.live
        if (kb != null) { kb.showAnywhere(); return }
        KeyboardPrefs.load(c); KeyboardPrefs.floatSession = true
        runCatching { c.startActivity(Intent(c, KeyboardFloatActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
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
