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
    fun show(c: Context, r: Route, stepIdx: Int, place: String, me: android.location.Location? = null) {
        runCatching {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("mapnav", com.umutk.pulse.tr("Navigation", "Yol tarifi"), NotificationManager.IMPORTANCE_LOW))
            val st = r.steps.getOrNull(stepIdx) ?: return
            val nx = r.steps.getOrNull(stepIdx + 1)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mapnav") else @Suppress("DEPRECATION") Notification.Builder(c)
            // the Maps window itself (one task): a tap brings it back and does not start a second Maps next to it
            val it = android.content.Intent().setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            val open = android.app.PendingIntent.getActivity(c, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            active = true
            b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle(st.text)
                .setContentText(nx?.let { tr("Then: ", "Sonra: ") + it.text } ?: place).setSubText(place).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
            // where on the route the person is, as 0..1000 (the nearest point of the line; the start of the step when there is no fix)
            val cum = DoubleArray(r.coords.size)
            for (i in 1 until r.coords.size) cum[i] = cum[i - 1] + hav(r.coords[i - 1], r.coords[i])
            val total = cum.last().coerceAtLeast(1.0)
            val near = if (me != null) r.coords.indices.minByOrNull { i -> val q = r.coords[i]; (q[1] - me.latitude) * (q[1] - me.latitude) + (q[0] - me.longitude) * (q[0] - me.longitude) } ?: 0
                else st.idx.coerceIn(0, r.coords.size - 1)
            val frac = (cum[near] / total).coerceIn(0.0, 1.0)
            val prog = (frac * 1000).toInt()
            val left = r.seconds * (1 - frac)
            val mins = (left / 60).toInt().coerceAtLeast(1)
            val short = if (mins >= 60) "${mins / 60}h${mins % 60}" else "$mins" + tr("m", "dk")
            if (Build.VERSION.SDK_INT >= 36) {
                // Android 16 live notification: the route as a bar (jams in red, amber), the progress on it, and the minutes left in the status bar chip
                val segs = ArrayList<Notification.ProgressStyle.Segment>()
                var at = 0
                fun add(to: Int, col: Int) { if (to > at) { segs += Notification.ProgressStyle.Segment(to - at).setColor(col); at = to } }
                fun unit(i: Int) = (cum[i.coerceIn(0, cum.size - 1)] / total * 1000).toInt().coerceIn(0, 1000)
                for (j in r.jams.sortedBy { it[0] }) {
                    val a = unit(j[0]); val e = unit(j[1])
                    add(a, 0xFF1A73E8.toInt())
                    add(e, when (j[2]) { 1 -> 0xFFF2B01E.toInt(); 2 -> 0xFFE8453C.toInt(); else -> 0xFF9B1C1C.toInt() })
                }
                add(1000, 0xFF1A73E8.toInt())
                if (segs.isEmpty()) segs += Notification.ProgressStyle.Segment(1000).setColor(0xFF1A73E8.toInt())
                val style = Notification.ProgressStyle().setStyledByProgress(false).setProgressSegments(segs).setProgress(prog)
                    .setProgressStartIcon(android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_mylocation))
                    .setProgressEndIcon(android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_myplaces))
                b.setStyle(style).setShortCriticalText(short).addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
            } else {
                b.setProgress(1000, prog, false)
            }
            nm.notify(ID, b.build())
        }
    }
    private fun hav(a: DoubleArray, b: DoubleArray): Double {
        val dy = (b[1] - a[1]) * 110540.0; val dx = (b[0] - a[0]) * 111320.0 * Math.cos(Math.toRadians(a[1]))
        return Math.hypot(dx, dy)
    }
    fun cancel(c: Context) { active = false; runCatching { c.getSystemService(NotificationManager::class.java).cancel(ID) } }
}
