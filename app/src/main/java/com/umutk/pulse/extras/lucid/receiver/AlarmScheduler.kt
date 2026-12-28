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
import com.umutk.pulse.extras.lucid.service.AlarmAudioService
import com.umutk.pulse.extras.lucid.widget.WidgetUpdater
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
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
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
    }

    fun calculateTriggerTimeMillis(
        hour24: Int,
        minute: Int,
        daysOfWeek: Set<Int> = emptySet(),
        onDate: Long = 0L,
        weekInterval: Int = 1,
        anchorWeekStartEpochDay: Long = 0L
    ): Long {
        if (onDate > 0L && daysOfWeek.isEmpty()) {
            val day = onDay(onDate, hour24, minute)
            if (day > System.currentTimeMillis()) return day
        }
        return calculateTriggerTimeMillisStatic(
            hour24 = hour24,
            minute = minute,
            daysOfWeek = daysOfWeek,
            weekInterval = weekInterval,
            anchorWeekStartEpochDay = anchorWeekStartEpochDay
        )
    }

    /** When [alarm] rings next: its own time, or the next step of its span. A ring that was skipped on purpose is still counted; [nextRing] moves past it. */
    fun nextTrigger(alarm: AlarmEntity): Long = Companion.nextTrigger(alarm)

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
            // the skipped ring is read from the alarm's stored data: the copy in hand may be older
            val skip = AlarmSkip.get(context, alarm.id)
            if (skip in 1L until System.currentTimeMillis()) AlarmSkip.clear(context, alarm.id)
            val triggerAtMillis = nextRing(alarm.copy(skipRingAt = skip))

            if (triggerAtMillis <= 0L) { cancelAlarm(alarm.id); return }

            // the ring carries its own time, not the first one of the span
            val ring = if (!span) alarm else Calendar.getInstance().apply { timeInMillis = triggerAtMillis }.let { alarm.copy(hour = it.get(Calendar.HOUR_OF_DAY), minute = it.get(Calendar.MINUTE)) }
            setAlarmClockExact(
                requestCode = code(alarm.id, OFFSET_RING),
                showRequestCode = code(alarm.id, OFFSET_RING_SHOW),
                pendingIntent = buildRingPendingIntent(ring),
                triggerAtMillis = triggerAtMillis
            )

            cancelOldRing(alarm.id)

            // the notice beforehand comes once a day, not before every step of a span
            if (upcomingLeadMinutes > 0 && (!span || AlarmSpan.first(alarm, triggerAtMillis))) {
                scheduleUpcoming(alarm, triggerAtMillis, upcomingLeadMinutes)
            } else {
                cancelUpcoming(alarm.id)
            }
            WidgetUpdater.updateNextAlarmWidgets(context)
        }.onFailure { e ->
            Log.e(TAG, "Unable to schedule alarm ${alarm.id}", e)
        }
    }

    fun scheduleSnooze(
        alarmId: Int,
        label: String,
        hour: Int,
        minute: Int,
        volumeLevel: Float,
        ringtoneUri: String?,
        vibrate: Boolean,
        snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES,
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
            requestCode = code(alarmId, OFFSET_SNOOZE),
            showRequestCode = code(alarmId, OFFSET_SNOOZE_SHOW),
            pendingIntent = buildSnoozePendingIntent(alarm, snoozeCount),
            triggerAtMillis = triggerAtMillis
        )
        WidgetUpdater.updateNextAlarmWidgets(context)
    }

    fun scheduleAwakeCheckStage1(alarmId: Int, triggerAtMillis: Long) {
        scheduleAwakeCheckTimeout(alarmId, triggerAtMillis)
    }

    fun scheduleAwakeCheck(alarmId: Int, checkDelayMinutes: Int) {
        val triggerAtMillis = System.currentTimeMillis() + checkDelayMinutes.toLong() * 60_000L
        scheduleAwakeCheckTimeout(alarmId, triggerAtMillis)
    }

    fun scheduleAwakeCheckTimeout(alarmId: Int, triggerAtMillis: Long) {
        val pendingIntent = buildAwakeTimeoutPendingIntent(alarmId)
        setExact(code(alarmId, OFFSET_AWAKE_TIMEOUT), pendingIntent, triggerAtMillis)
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
        val pendingIntent = buildUpcomingPendingIntent(alarm)
        setExact(code(alarm.id, OFFSET_UPCOMING), pendingIntent, upcomingAt)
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
        showRequestCode: Int,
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
                showRequestCode,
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

    /** Takes back the coming ring and its notice, and leaves a running snooze and awake check alone. */
    fun cancelRing(alarmId: Int) {
        cancelPendingIntent(code(alarmId, OFFSET_RING), AlarmReceiver.ACTION_FIRE_ALARM)
        cancelPendingIntent(code(alarmId, OFFSET_RING_SHOW))
        cancelUpcoming(alarmId)
        cancelOldRing(alarmId)
        WidgetUpdater.updateNextAlarmWidgets(context)
    }

    /**
     * Up to 2.8.50 an alarm was registered under other request codes, and Android keeps those registrations over an app update: they are taken back when the
     * alarm is set again under its new code, or it would ring twice. The old codes end far below [CODE_BASE], so they never meet a new one.
     */
    private fun cancelOldRing(alarmId: Int) {
        cancelPendingIntent(alarmId, AlarmReceiver.ACTION_FIRE_ALARM)
        cancelPendingIntent(100_000 + alarmId, AlarmReceiver.ACTION_UPCOMING_ALARM)
    }

    private fun cancelOldTimers(alarmId: Int) {
        cancelPendingIntent(200_000 + alarmId, AlarmReceiver.ACTION_FIRE_ALARM)
        cancelPendingIntent(50_000 + alarmId, AlarmReceiver.ACTION_AWAKE_CHECK_TIMEOUT)
    }

    fun cancelAlarm(alarmId: Int) {
        cancelRing(alarmId)
        cancelAllAuxiliaryTimers(alarmId)
    }

    fun cancelAllAuxiliaryTimers(alarmId: Int) {
        cancelPendingIntent(snoozeRequestCode(alarmId), AlarmReceiver.ACTION_FIRE_ALARM)
        cancelPendingIntent(code(alarmId, OFFSET_SNOOZE_SHOW))
        cancelPendingIntent(awakeDelayRequestCode(alarmId), AlarmReceiver.ACTION_AWAKE_STAGE1)
        cancelPendingIntent(awakeTimeoutRequestCode(alarmId), AlarmReceiver.ACTION_AWAKE_TIMEOUT)
        cancelOldTimers(alarmId)

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(AlarmAudioService.awakeCheckNotificationId(alarmId))
        // the snooze notice of another alarm shares this notification: only this alarm's own goes (its service sees that its snooze is gone and closes)
        val snoozed = AlarmAudioService.snoozedAlarmId
        if (snoozed == -1 || snoozed == alarmId) notificationManager.cancel(AlarmAudioService.FOREGROUND_NOTIFICATION_ID)
        if (snoozed == alarmId) AlarmAudioService.snoozedAlarmId = -1

        AlarmAudioService.cancelAuxiliary(context, alarmId)
    }

    fun cancelSnooze(alarmId: Int) {
        cancelPendingIntent(code(alarmId, OFFSET_SNOOZE), AlarmReceiver.ACTION_FIRE_ALARM)
        cancelPendingIntent(code(alarmId, OFFSET_SNOOZE_SHOW))
        cancelPendingIntent(200_000 + alarmId, AlarmReceiver.ACTION_FIRE_ALARM)
    }

    fun cancelUpcoming(alarmId: Int) {
        cancelPendingIntent(code(alarmId, OFFSET_UPCOMING), AlarmReceiver.ACTION_UPCOMING_ALARM)
    }

    fun cancelAwakeCheck(alarmId: Int) {
        cancelPendingIntent(code(alarmId, OFFSET_AWAKE_DELAY), AlarmReceiver.ACTION_AWAKE_STAGE1)
        cancelPendingIntent(code(alarmId, OFFSET_AWAKE_TIMEOUT), AlarmReceiver.ACTION_AWAKE_TIMEOUT)
    }

    fun cancelAwakeTimeout(alarmId: Int) {
        cancelPendingIntent(code(alarmId, OFFSET_AWAKE_TIMEOUT), AlarmReceiver.ACTION_AWAKE_TIMEOUT)
    }

    private fun cancelPendingIntent(requestCode: Int, action: String? = null) {
        val intent = if (action != null) {
            Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        } else {
            Intent(context, MainActivity::class.java)
        }
        val pi = if (action != null) {
            PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        }
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildRingPendingIntent(alarm: AlarmEntity): PendingIntent {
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
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, 0)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_LIMIT, alarm.snoozeLimit)
        }
        return PendingIntent.getBroadcast(
            context,
            code(alarm.id, OFFSET_RING),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSnoozePendingIntent(alarm: AlarmEntity, snoozeCount: Int): PendingIntent {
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
            code(alarm.id, OFFSET_SNOOZE),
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
            code(alarm.id, OFFSET_UPCOMING),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAwakeStage1PendingIntent(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_AWAKE_STAGE1
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            code(alarmId, OFFSET_AWAKE_DELAY),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAwakeTimeoutPendingIntent(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_AWAKE_TIMEOUT
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_AWAKE_CHECK_ACTIVE, true)
        }
        return PendingIntent.getBroadcast(
            context,
            code(alarmId, OFFSET_AWAKE_TIMEOUT),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "AlarmScheduler"

        const val DEFAULT_SNOOZE_MINUTES = 5

        /** Every request code is this plus ten times the alarm's id plus one of the offsets. */
        private const val CODE_BASE = 1_000_000
        fun code(alarmId: Int, offset: Int): Int = CODE_BASE + alarmId * 10 + offset

        const val OFFSET_RING = 1
        const val OFFSET_SNOOZE = 2
        const val OFFSET_UPCOMING = 3
        const val OFFSET_AWAKE_DELAY = 4
        const val OFFSET_AWAKE_TIMEOUT = 5
        const val OFFSET_RING_SHOW = 6
        const val OFFSET_SNOOZE_SHOW = 7

        fun ringRequestCode(alarmId: Int): Int = code(alarmId, OFFSET_RING)
        fun snoozeRequestCode(alarmId: Int): Int = code(alarmId, OFFSET_SNOOZE)
        fun upcomingRequestCode(alarmId: Int): Int = code(alarmId, OFFSET_UPCOMING)
        fun awakeDelayRequestCode(alarmId: Int): Int = code(alarmId, OFFSET_AWAKE_DELAY)
        fun awakeTimeoutRequestCode(alarmId: Int): Int = code(alarmId, OFFSET_AWAKE_TIMEOUT)

        /** [hour24]:[minute] on the day that [day] falls on. */
        fun onDay(day: Long, hour24: Int, minute: Int): Long = Calendar.getInstance().apply {
            timeInMillis = day
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23)); set(Calendar.MINUTE, minute.coerceIn(0, 59)); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        /** The first moment after [after] at which [alarm] would ring: its own time, its chosen day, its weeks, or the next step of its span; 0 when a one-day span is over. */
        fun nextTrigger(alarm: AlarmEntity, after: Long = System.currentTimeMillis()): Long {
            if (AlarmSpan.on(alarm)) return AlarmSpan.next(alarm, after)
            if (alarm.onDate > 0L && alarm.daysOfWeek.isEmpty()) onDay(alarm.onDate, alarm.hour, alarm.minute).let { if (it > after) return it }
            return calculateTriggerTimeMillisStatic(alarm.hour, alarm.minute, alarm.daysOfWeek, alarm.weekInterval, alarm.anchorWeekStartEpochDay, after)
        }

        /** The next ring that sounds: past the one that was skipped on purpose ("Turn back on for Friday"). The list, the countdown, the widgets and the scheduling all ask here. */
        fun nextRing(alarm: AlarmEntity, now: Long = System.currentTimeMillis()): Long {
            val t = nextTrigger(alarm, now)
            val skip = alarm.skipRingAt
            return if (t > 0L && skip >= t && (alarm.daysOfWeek.isNotEmpty() || AlarmSpan.on(alarm))) nextTrigger(alarm, skip) else t
        }

        /** Is the week of [day] one of the weeks of an alarm that comes back every [interval] weeks, counted from the week of [anchorEpochDay]? */
        fun weekActive(day: LocalDate, interval: Int, anchorEpochDay: Long): Boolean {
            if (interval <= 1) return true
            val anchor = (if (anchorEpochDay > 0L) LocalDate.ofEpochDay(anchorEpochDay) else LocalDate.now()).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val weeks = ChronoUnit.WEEKS.between(anchor, day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
            return weeks >= 0L && weeks % interval == 0L
        }

        @JvmStatic
        fun calculateTriggerTimeMillisStatic(
            hour24: Int,
            minute: Int,
            daysOfWeek: Set<Int> = emptySet(),
            weekInterval: Int = 1,
            anchorWeekStartEpochDay: Long = 0L,
            afterMillis: Long = System.currentTimeMillis()
        ): Long {
            val now = Instant.ofEpochMilli(afterMillis).atZone(ZoneId.systemDefault())
            val zone = now.zone

            if (daysOfWeek.isEmpty()) {
                var target = now.with(LocalTime.of(hour24.coerceIn(0, 23), minute.coerceIn(0, 59), 0, 0))
                if (!target.isAfter(now)) {
                    target = target.plusDays(1)
                }
                return target.toInstant().toEpochMilli()
            }

            val effectiveInterval = weekInterval.coerceAtLeast(1)
            val maxSearchDays = (7L * effectiveInterval + 14L)
            val candidateDate = now.toLocalDate()
            val targetTime = LocalTime.of(hour24.coerceIn(0, 23), minute.coerceIn(0, 59), 0, 0)

            val anchorDate = if (anchorWeekStartEpochDay > 0L) {
                LocalDate.ofEpochDay(anchorWeekStartEpochDay)
            } else {
                LocalDate.now()
            }
            val anchorMonday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

            for (dayOffset in 0..maxSearchDays) {
                val dateToCheck = candidateDate.plusDays(dayOffset)
                val candidateZdt = dateToCheck.atTime(targetTime).atZone(zone)

                if (!candidateZdt.isAfter(now)) {
                    continue
                }

                val calendarDay = if (dateToCheck.dayOfWeek == DayOfWeek.SUNDAY) {
                    Calendar.SUNDAY
                } else {
                    dateToCheck.dayOfWeek.value + 1
                }

                if (!daysOfWeek.contains(calendarDay)) {
                    continue
                }

                if (effectiveInterval <= 1) {
                    return candidateZdt.toInstant().toEpochMilli()
                }

                val candidateMonday = dateToCheck.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weeksBetween = ChronoUnit.WEEKS.between(anchorMonday, candidateMonday)
                val isActiveWeek = weeksBetween >= 0L && (weeksBetween % effectiveInterval.toLong() == 0L)

                if (isActiveWeek) {
                    return candidateZdt.toInstant().toEpochMilli()
                }
            }

            val fallback = now.plusDays(1).with(targetTime)
            return fallback.toInstant().toEpochMilli()
        }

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
