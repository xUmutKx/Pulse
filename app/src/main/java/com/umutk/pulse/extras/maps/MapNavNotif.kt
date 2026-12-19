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
    /** True while a navigation is running: leaving the app then shrinks Maps into a small floating window, like Google Maps. */
    @Volatile var active = false
    fun show(c: Context, r: Route, stepIdx: Int, place: String) {
        runCatching {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("mapnav", "Navigation", NotificationManager.IMPORTANCE_LOW))
            val st = r.steps.getOrNull(stepIdx) ?: return
            val nx = r.steps.getOrNull(stepIdx + 1)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mapnav") else @Suppress("DEPRECATION") Notification.Builder(c)
            // the Maps window itself (one task): a tap brings it back and does not start a second Maps next to it
            val it = android.content.Intent().setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            val open = android.app.PendingIntent.getActivity(c, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            active = true
            nm.notify(ID, b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle(st.text)
                .setContentText(nx?.let { tr("Then: ", "Sonra: ") + it.text } ?: place).setSubText(place).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open).build())
        }
    }
    fun cancel(c: Context) { active = false; runCatching { c.getSystemService(NotificationManager::class.java).cancel(ID) } }
}
