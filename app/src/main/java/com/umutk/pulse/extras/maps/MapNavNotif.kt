package com.umutk.pulse.extras.maps

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.umutk.pulse.tr

/** The ongoing notification of a navigation: the step being driven (or the stop to get off at) and the one after it, so the lock screen shows it too. */
object MapNavNotif {
    private const val ID = 7412
    fun show(c: Context, r: Route, stepIdx: Int, place: String) {
        runCatching {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("mapnav", "Navigation", NotificationManager.IMPORTANCE_LOW))
            val st = r.steps.getOrNull(stepIdx) ?: return
            val nx = r.steps.getOrNull(stepIdx + 1)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mapnav") else @Suppress("DEPRECATION") Notification.Builder(c)
            val open = c.packageManager.getLaunchIntentForPackage(c.packageName)?.let { android.app.PendingIntent.getActivity(c, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT) }
            nm.notify(ID, b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle(st.text)
                .setContentText(nx?.let { tr("Then: ", "Sonra: ") + it.text } ?: place).setSubText(place).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open).build())
        }
    }
    fun cancel(c: Context) { runCatching { c.getSystemService(NotificationManager::class.java).cancel(ID) } }
}
