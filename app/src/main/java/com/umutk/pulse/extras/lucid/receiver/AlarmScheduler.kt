package com.umutk.pulse.extras.lucid.receiver

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.umutk.pulse.extras.lucid.MainActivity
import com.umutk.pulse.extras.lucid.data.AlarmEntity
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * "Display over other apps". With it the app may open the ringing screen from the background even while the phone is
     * in use; without it Android only shows the alarm as a banner then.
     */
    fun canDrawOverApps(): Boolean = Settings.canDrawOverlays(context)

    /**
     * With root the app grants its own alarm permissions (display over other apps, full-screen notifications) through appops,
     * so no settings page opens. Returns true when root answered; does nothing when both are already allowed.
     */
    fun grantByRoot(): Boolean {
        if (canDrawOverApps() && canUseFullScreenIntent()) return true
        val uid = runCatching { com.umutk.pulse.Shell.runRoot("id -u").trim() }.getOrDefault("")
        if (uid != "0") return false
        val pkg = context.packageName
        runCatching {
            com.umutk.pulse.Shell.runRoot("appops set $pkg SYSTEM_ALERT_WINDOW allow; appops set $pkg USE_FULL_SCREEN_INTENT allow")
        }
        return true
    }

    fun requestDrawOverAppsIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))

    fun canUseFullScreenIntent(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun requestFullScreenIntentPermissionIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        return intent.takeIf { it.resolveActivity(context.packageManager) != null }
    }

    fun requestExactAlarmPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
    }

    fun calculateTriggerTimeMillis(
        hour24: Int,
        minute: Int,
        daysOfWeek: Set<Int> = emptySet(),
        onDate: Long = 0L
    ): Long {
        val now = Calendar.getInstance()
        if (onDate > 0L && daysOfWeek.isEmpty()) {
            val day = Calendar.getInstance().apply {
                timeInMillis = onDate
                set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23)); set(Calendar.MINUTE, minute.coerceIn(0, 59)); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            if (day.after(now)) return day.timeInMillis
        }
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        if (daysOfWeek.isNotEmpty()) {

            var guard = 0
            while (guard < 8 && !daysOfWeek.contains(target.get(Calendar.DAY_OF_WEEK))) {
                target.add(Calendar.DAY_OF_YEAR, 1)
                guard++
            }
        }

        return target.timeInMillis
    }

    /** When [alarm] rings next: its own time, or the next step of its span. */
    fun nextTrigger(alarm: AlarmEntity): Long = if (AlarmSpan.on(alarm)) AlarmSpan.next(alarm) else calculateTriggerTimeMillis(alarm.hour, alarm.minute, alarm.daysOfWeek, alarm.onDate)

    /** The next ring of [alarm] is skipped when it is switched on again ("Turn back on for Friday"); [clearSkip] forgets that. */
    fun skipNextRing(alarm: AlarmEntity) {
        AlarmSkip.set(context, alarm.id, nextTrigger(alarm))
    }
    fun clearSkip(id: Int) = AlarmSkip.clear(context, id)

    fun scheduleAlarm(alarm: AlarmEntity, upcomingLeadMinutes: Int = 0) {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm.id)
            return
        }

        runCatching {
            val span = AlarmSpan.on(alarm)
            val triggerAtMillis = if (span) AlarmSpan.nextRing(alarm.copy(skipRingAt = AlarmSkip.get(context, alarm.id))) else AlarmSkip.adjust(context, alarm.id, alarm.hour, alarm.minute, alarm.daysOfWeek, calculateTriggerTimeMillis(
                onDate = alarm.onDate,
                hour24 = alarm.hour,
                minute = alarm.minute,
                daysOfWeek = alarm.daysOfWeek
            ))

            if (triggerAtMillis <= 0L) { cancelAlarm(alarm.id); return }

            // the ring carries its own time, not the first one of the span
            val ring = if (!span) alarm else Calendar.getInstance().apply { timeInMillis = triggerAtMillis }.let { alarm.copy(hour = it.get(Calendar.HOUR_OF_DAY), minute = it.get(Calendar.MINUTE)) }
            setAlarmClockExact(
                RETURN_CODE_FIRE_BASE + alarm.id,
                buildFirePendingIntent(ring),
                triggerAtMillis
            )

            // the notice beforehand comes once a day, not before every step of a span
            if (upcomingLeadMinutes > 0 && (!span || AlarmSpan.first(alarm, triggerAtMillis))) {
                scheduleUpcoming(alarm, triggerAtMillis, upcomingLeadMinutes)
            } else {
                cancelUpcoming(alarm.id)
            }
        }.onFailure { e ->
            Log.e(TAG, "Unable to schedule alarm ${alarm.id}", e)
        }
    }

    private fun scheduleUpcoming(
        alarm: AlarmEntity,
        triggerAtMillis: Long,
        leadMinutes: Int
    ) {
        val upcomingAt = triggerAtMillis - leadMinutes * 60_000L
        if (upcomingAt <= System.currentTimeMillis()) {

            cancelUpcoming(alarm.id)
            return
        }
        setExact(
            RETURN_CODE_UPCOMING_BASE + alarm.id,
            buildUpcomingPendingIntent(alarm),
            upcomingAt
        )
    }

    private fun setExact(requestCode: Int, pendingIntent: PendingIntent, triggerAtMillis: Long) {
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {

                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to schedule exact alarm, falling back to inexact.", e)
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun setAlarmClockExact(
        requestCode: Int,
        pendingIntent: PendingIntent,
        triggerAtMillis: Long
    ) {
        if (!canScheduleExactAlarms()) {
            setExact(requestCode, pendingIntent, triggerAtMillis)
            return
        }
        try {
            val showIntent = PendingIntent.getActivity(
                context,
                RETURN_CODE_SHOW_BASE,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "setAlarmClock rejected, falling back to exact set.", e)
            setExact(requestCode, pendingIntent, triggerAtMillis)
        }
    }

    fun cancelAlarm(alarm: AlarmEntity) = cancelAlarm(alarm.id)

    fun cancelAlarm(alarmId: Int) {
        alarmManager.cancel(buildFirePendingIntentForCancel(alarmId))
        cancelUpcoming(alarmId)
    }

    private fun cancelUpcoming(alarmId: Int) {
        alarmManager.cancel(buildUpcomingPendingIntentForCancel(alarmId))
    }

    fun scheduleSnooze(
        alarmId: Int,
        label: String,
        hour: Int,
        minute: Int,
        volumeLevel: Float,
        ringtoneUri: String?,
        vibrate: Boolean,
        snoozeMinutes: Int = SNOOZE_MINUTES,
        vibrationPreset: String = "",
        snoozeCount: Int = 1,
        snoozeLimit: Int = -1
    ) {
        val triggerAtMillis = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val triggerCal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }

        val alarm = AlarmEntity(
            id = alarmId,
            hour = triggerCal.get(Calendar.HOUR_OF_DAY),
            minute = triggerCal.get(Calendar.MINUTE),
            label = label,
            soundUri = ringtoneUri.orEmpty(),
            vibrationEnabled = vibrate,
            vibrationPattern = vibrationPreset.ifBlank { "HEARTBEAT" },
            snoozeLimit = snoozeLimit,
            volumeLevel = volumeLevel
        )

        setAlarmClockExact(
            SNOOZE_REQUEST_BASE + alarmId,
            buildFirePendingIntent(
                alarm,
                requestCode = SNOOZE_REQUEST_BASE + alarmId,
                snoozeCount = snoozeCount
            ),
            triggerAtMillis
        )
    }

    private fun buildFirePendingIntent(
        alarm: AlarmEntity,
        requestCode: Int = RETURN_CODE_FIRE_BASE + alarm.id,
        snoozeCount: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmReceiver.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(AlarmReceiver.EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(AlarmReceiver.EXTRA_ALARM_VOLUME, alarm.volumeLevel)
            putExtra(AlarmReceiver.EXTRA_RINGTONE_URI, alarm.soundUri)
            putExtra(AlarmReceiver.EXTRA_VIBRATE, alarm.vibrationEnabled)
            putExtra(AlarmReceiver.EXTRA_VIBE_PRESET, alarm.vibrationPattern)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_LIMIT, alarm.snoozeLimit)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildFirePendingIntentForCancel(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            RETURN_CODE_FIRE_BASE + alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: PendingIntent.getBroadcast(
            context,
            RETURN_CODE_FIRE_BASE + alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildUpcomingPendingIntent(alarm: AlarmEntity): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_UPCOMING_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmReceiver.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(AlarmReceiver.EXTRA_ALARM_MINUTE, alarm.minute)
        }
        return PendingIntent.getBroadcast(
            context,
            RETURN_CODE_UPCOMING_BASE + alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildUpcomingPendingIntentForCancel(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_UPCOMING_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            RETURN_CODE_UPCOMING_BASE + alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: PendingIntent.getBroadcast(
            context,
            RETURN_CODE_UPCOMING_BASE + alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "AlarmScheduler"

        const val SNOOZE_MINUTES = 9

        private const val RETURN_CODE_FIRE_BASE = 0
        private const val RETURN_CODE_UPCOMING_BASE = 100_000

        const val SNOOZE_REQUEST_BASE = 200_000
        private const val RETURN_CODE_SHOW_BASE = 300_000

        @JvmStatic
        fun scheduleAlarm(context: Context, alarm: AlarmEntity, upcomingLeadMinutes: Int = 0) {
            AlarmScheduler(context).scheduleAlarm(alarm, upcomingLeadMinutes)
        }

        @JvmStatic
        fun cancelAlarm(context: Context, alarmId: Int) {
            AlarmScheduler(context).cancelAlarm(alarmId)
        }
    }
}
