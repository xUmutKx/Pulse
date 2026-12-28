package com.umutk.pulse.extras.lucid.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.UserManager
import android.util.Log
import com.umutk.pulse.extras.lucid.AlarmApplication
import com.umutk.pulse.extras.lucid.data.prefs.SettingsDataStore
import com.umutk.pulse.extras.lucid.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Sets every alarm again after the phone starts, Pulse is updated, the clock or the time zone changes, or the right to exact alarms is given. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_USER_UNLOCKED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in validActions) return

        // the alarms are in the storage that opens with the first unlock; the unlock (or the boot message after it) comes here again
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && (context.getSystemService(Context.USER_SERVICE) as? UserManager)?.isUserUnlocked == false) return

        val appCtx = context.applicationContext
        val wakeLock = (appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lucid:BootWakeLock").apply { setReferenceCounted(false) }
        wakeLock.acquire(30_000L)

        // nothing on the main thread: the database (and the app object that opens it) is reached on the IO thread, and the broadcast ends when that is done
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsDataStore(appCtx)
                val scheduler = AlarmScheduler(appCtx)
                val globalUpcomingEnabled = runCatching { settings.upcomingAlarmEnabledFlow.first() }.getOrDefault(false)
                val rawUpcomingMinutes = runCatching { settings.rawUpcomingAlarmMinutesFlow.first() }.getOrDefault(0)

                for (alarm in AlarmApplication.of(appCtx).database.alarmDao().getActiveAlarmsSync()) {
                    val lead = when {
                        !alarm.effectiveUpcomingNotification(globalUpcomingEnabled) -> 0
                        alarm.upcomingNotificationLeadMinutes > 0 -> alarm.upcomingNotificationLeadMinutes
                        else -> rawUpcomingMinutes
                    }
                    runCatching { scheduler.scheduleAlarm(alarm, lead) }
                        .onFailure { e -> Log.e("BootReceiver", "Unable to reschedule alarm ${alarm.id} for $action", e) }
                }
                WidgetUpdater.updateAllWidgets(appCtx)
            } catch (e: Exception) {
                Log.e("BootReceiver", "Rescheduling failed", e)
            } finally {
                pendingResult.finish()
                if (wakeLock.isHeld) wakeLock.release()
            }
        }
    }
}
