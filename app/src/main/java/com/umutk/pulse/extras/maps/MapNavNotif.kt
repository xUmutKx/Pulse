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
    private var measured: Pair<Route, DoubleArray>? = null
    /** How far each point of the line is from its start: reckoned once for a route, and not on the thread that draws when asked for beforehand. */
    fun lengths(r: Route): DoubleArray { measured?.let { if (it.first === r) return it.second }; val cum = DoubleArray(r.coords.size); for (i in 1 until r.coords.size) cum[i] = cum[i - 1] + hav(r.coords[i - 1], r.coords[i]); measured = r to cum; return cum }
    fun show(c: Context, r: Route, stepIdx: Int, place: String, me: android.location.Location? = null) {
        runCatching {
            val nm = c.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("mapnav", com.umutk.pulse.tr("Navigation", "Yol tarifi"), NotificationManager.IMPORTANCE_LOW))
            val st = r.steps.getOrNull(stepIdx) ?: return
            val on = RideNow.riding(r, stepIdx, me); val ride = r.legs.getOrNull(on); val nx = r.steps.getOrNull(if (ride != null) RideNow.step(r, on, stepIdx) + 1 else stepIdx + 1)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "mapnav") else @Suppress("DEPRECATION") Notification.Builder(c)
            // the Maps window itself (one task): a tap brings it back and does not start a second Maps next to it
            val it = android.content.Intent().setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            val open = android.app.PendingIntent.getActivity(c, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            active = true; RideAlarm.follow(r)
            b.setSmallIcon(android.R.drawable.ic_menu_directions).setContentTitle(if (ride != null) RideNow.out(ride) else st.text)
                .setContentText(nx?.let { tr("Then: ", "Sonra: ") + it.text } ?: place).setSubText(place).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open)
            // where on the route the person is, as 0..1000 (the nearest point of the line; the start of the step when there is no fix)
            val cum = lengths(r)
            val total = cum.last().coerceAtLeast(1.0)
            val near = if (me != null) MapNav.onWay(me.latitude, me.longitude, r.coords, (r.steps.getOrNull(stepIdx - 1)?.idx ?: 0) - 3)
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
            // end it, or go on with it in the small window, without opening Maps first
            fun act(icon: Int, name: String, p: android.app.PendingIntent) = b.addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c, icon), name, p).build())
            val fixed = android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= 23) {
                act(com.umutk.pulse.R.drawable.ic_notif_close, tr("End", "Bitir"), android.app.PendingIntent.getService(c, 1, android.content.Intent(c, NavKeepService::class.java).setAction(END), fixed))
                if (Build.VERSION.SDK_INT >= 26) act(com.umutk.pulse.R.drawable.cam_pip, tr("Small window", "Küçük pencere"), android.app.PendingIntent.getActivity(c, 2, android.content.Intent(it).putExtra(SMALL, true), fixed))
            }
            val n = b.build()
            last = n
            nm.notify(ID, n)
            NavKeepService.start(c)
        }
    }
    private fun hav(a: DoubleArray, b: DoubleArray): Double {
        val dy = (b[1] - a[1]) * 110540.0; val dx = (b[0] - a[0]) * 111320.0 * Math.cos(Math.toRadians(a[1]))
        return Math.hypot(dx, dy)
    }
    internal const val NOTE = ID
    internal const val END = "com.umutk.pulse.maps.END"; const val SMALL = "smallWindow"
    /** Ends the navigation on the open Maps page; set by that page. */
    @Volatile internal var onEnd: (() -> Unit)? = null
    @Volatile internal var last: Notification? = null
    fun cancel(c: Context) { if (active) RouteKeep.over(c); active = false; RideAlarm.deaf(c); NavKeepService.stop(c); runCatching { c.getSystemService(NotificationManager::class.java).cancel(ID) } }
}

/** Keeps Maps alive with its GPS while a way is being navigated: without it the phone closed Maps soon after it went to the back. */
class NavKeepService : android.app.Service() {
    override fun onBind(i: android.content.Intent?) = null
    override fun onStartCommand(i: android.content.Intent?, flags: Int, id: Int): Int {
        if (i?.action == MapNavNotif.END) { MapNavNotif.onEnd?.invoke(); MapNavNotif.cancel(this); stopSelf(); return START_NOT_STICKY }
        if (i?.action == RideAlarm.AWAKE) { RideAlarm.answer(this); return START_NOT_STICKY }
        val n = MapNavNotif.last
        val ok = n != null && runCatching {
            if (Build.VERSION.SDK_INT >= 29) startForeground(MapNavNotif.NOTE, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) else startForeground(MapNavNotif.NOTE, n)
        }.isSuccess
        if (!ok) { running = false; stopSelf() } else RideAlarm.listen(this)
        return START_NOT_STICKY
    }
    // Maps swiped away from the recent apps: the navigation is over
    override fun onTaskRemoved(rootIntent: android.content.Intent?) { MapNavNotif.cancel(this) }
    override fun onDestroy() { running = false; RideAlarm.deaf(this); super.onDestroy() }

    companion object {
        @Volatile private var running = false
        fun start(c: Context) {
            if (running) return
            val may = listOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                .any { c.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
            if (may) running = runCatching { androidx.core.content.ContextCompat.startForegroundService(c, android.content.Intent(c, NavKeepService::class.java)) }.isSuccess
        }
        fun stop(c: Context) {
            if (!running) return
            running = false
            runCatching { c.stopService(android.content.Intent(c, NavKeepService::class.java)) }
        }
    }
}
