package com.umutk.pulse.extras.lucid.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

object ClockWidgetUpdater {
    const val ACTION_CLOCK_TICK = "com.umutk.pulse.extras.lucid.widget.CLOCK_TICK"
    private const val REQUEST_CLOCK_TICK = 36000

    fun updateClockWidget(context: Context, appWidgetId: Int) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        ClockWidgetProvider.updateAppWidget(context, appWidgetManager, appWidgetId)
        scheduleTickIfNeeded(context)
    }

    fun updateAllClockWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val componentName = ComponentName(context, ClockWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (appWidgetIds.isNotEmpty()) {
            for (id in appWidgetIds) {
                ClockWidgetProvider.updateAppWidget(context, appWidgetManager, id)
            }
            scheduleTickIfNeeded(context)
        }
    }

    private fun scheduleTickIfNeeded(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val componentName = ComponentName(context, ClockWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (appWidgetIds.isEmpty()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ClockWidgetProvider::class.java).apply {
            action = ACTION_CLOCK_TICK
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CLOCK_TICK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // every style is drawn as a picture, so every one of them needs the minute's tick
        val now = System.currentTimeMillis()
        val nextMinute = ((now / 60000L) + 1L) * 60000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setWindow(AlarmManager.RTC, nextMinute, 5000L, pi)
        } else {
            androidx.core.app.AlarmManagerCompat.setExactAndAllowWhileIdle(alarmManager, AlarmManager.RTC, nextMinute, pi)
        }
    }
}
