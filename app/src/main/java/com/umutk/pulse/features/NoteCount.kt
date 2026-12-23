package com.umutk.pulse.features

import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Counts the notifications posted today (not Pulse's own, not ongoing ones). Counts from the moment access is switched on. */
class NoteCounter : NotificationListenerService() {
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = com.umutk.pulse.extras.launcher.LauncherBadges.request(this, sbn)
    override fun onListenerConnected() = com.umutk.pulse.extras.launcher.LauncherBadges.request(this)
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        com.umutk.pulse.extras.launcher.LauncherBadges.request(this, sbn)
        if (sbn == null || sbn.packageName == packageName || sbn.isOngoing) return
        runCatching { val e = sbn.notification.extras; com.umutk.pulse.extras.keyboard.KbOtp.onNotification(this, sbn.packageName, (e.getCharSequence("android.title")?.toString().orEmpty() + " " + e.getCharSequence("android.text")?.toString().orEmpty() + " " + e.getCharSequence("android.bigText")?.toString().orEmpty())) }
        NoteCount.add(this)
    }
}

object NoteCount {
    const val PREFS = "notes"
    fun key(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    fun add(ctx: Context) { val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE); val k = key(); p.edit().putInt(k, p.getInt(k, 0) + 1).apply() }
    fun today(ctx: Context): Int = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(key(), 0)
    fun enabled(ctx: Context): Boolean = com.umutk.pulse.ListenerAccess.granted(ctx)
}
