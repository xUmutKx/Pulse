package com.umutk.pulse.extras.maps

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.umutk.pulse.tr

/** "My car is here": a reminder before the parking time runs out, as a notification that opens Maps on the parking spot. */
object ParkReminder {
    private const val CH = "maps_parking"
    private const val ACTION = "com.umutk.pulse.maps.PARK_REMIND"

    private fun pi(c: Context, flags: Int) = PendingIntent.getBroadcast(c, 4711, Intent(c, ParkReminderReceiver::class.java).setAction(ACTION), flags or PendingIntent.FLAG_IMMUTABLE)

    fun at(c: Context) = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getLong("park_remind", 0L).takeIf { it > System.currentTimeMillis() }

    fun set(c: Context, minutes: Int) {
        val t = System.currentTimeMillis() + minutes * 60_000L
        c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().putLong("park_remind", t).apply()
        pi(c, PendingIntent.FLAG_UPDATE_CURRENT)?.let { c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, it) }
    }

    fun cancel(c: Context) {
        c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().remove("park_remind").apply()
        pi(c, PendingIntent.FLAG_NO_CREATE)?.let { c.getSystemService(AlarmManager::class.java).cancel(it); it.cancel() }
    }

    fun show(c: Context) {
        c.getSharedPreferences("maps", Context.MODE_PRIVATE).edit().remove("park_remind").apply()
        val nm = c.getSystemService(NotificationManager::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(com.umutk.pulse.QuietChannel(CH, tr("Parking", "Park"), NotificationManager.IMPORTANCE_HIGH))
        val spot = c.getSharedPreferences("maps", Context.MODE_PRIVATE).getString("park_at", "").orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }
        val open = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(if (spot.size >= 2) "geo:${spot[0]},${spot[1]}?q=${spot[0]},${spot[1]}(${tr("My car", "Arabam")})" else "geo:0,0"))
            .setClassName(c.packageName, "com.umutk.pulse.MapsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(tr("Your parking time is nearly up", "Park süren dolmak üzere"))
            .setContentText(tr("Tap to see where your car is", "Arabanın yerini görmek için dokun"))
            .setContentIntent(PendingIntent.getActivity(c, 4712, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true).build()
        try { NotificationManagerCompat.from(c).notify(4711, n) } catch (e: SecurityException) { }
    }
}

class ParkReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { ParkReminder.show(c) }
}
