package com.umutk.pulse.extras.lucid.data

data class AlarmEntity(
    val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    val repeatDays: String = "",
    val groupName: String = DEFAULT_GROUP,
    val soundUri: String = "",
    val soundTitle: String = "Default",
    val vibrationPattern: String = "HEARTBEAT",
    val vibrationEnabled: Boolean = true,
    val snoozeEnabled: Boolean = true,

    val snoozeMinutes: Int = 0,

    val snoozeLimit: Int = -1,

    val areYouAwakeEnabled: Boolean = false,

    val areYouAwakeMinutes: Int = 0,

    val upcomingNotificationEnabled: Boolean = false,

    val upcomingNotificationLeadMinutes: Int = 0,

    val hasCustomAreYouAwake: Boolean = false,

    val hasCustomUpcomingNotification: Boolean = false,

    val customAppearanceEnabled: Boolean = false,

    val customBackgroundUri: String = "",

    val customBackgroundStyle: String = "",

    val customBackgroundSolidColor: Long = 0L,

    val customBackgroundInteractiveColors: String = "",

    val customVideoUri: String = "",

    val customClockColor: Long = 0L,
    val customClockOffsetX: Float = 0f,
    val customClockOffsetY: Float = 0f,
    val customBoxWidth: Float = 0f,
    val customBoxHeight: Float = 0f,

    val customClockBoxEnabled: Boolean = false,

    val customClockBoxColor: Long = 0L,

    val customClockBoxOpacity: Float = 0.35f,

    val customClockStyle: String = "",

    val customClockFont: String = "",

    val customClockFontPath: String = "",

    val customDateFont: String = "",

    val customDateFontPath: String = "",

    val customDateVisible: Boolean = true,
    val customDateOffsetX: Float = 0f,
    val customDateOffsetY: Float = 0f,
    val customDateScale: Float = 1f,

    val customRemoveLeadingZero: Boolean = false,

    val customBlur: Float = -1f,

    val customDim: Float = -1f,

    val customClockColorEnd: Long = 0L,

    val customClockGradient: Boolean = false,

    val customClockGradientDir: String = "",

    val customDateColor: Long = 0L,

    val customDateColorEnd: Long = 0L,

    val customDateGradient: Boolean = false,

    val customDateGradientDir: String = "",

    val customShowAmPm: Boolean? = null,

    val customAmPmFont: String = "",

    val customAmPmFontPath: String = "",

    val customAmPmColor: Long = 0L,

    val customAlarmLabelVisible: Boolean? = null,

    val customAlarmLabelFont: String = "",

    val customAlarmLabelFontPath: String = "",

    val customAlarmLabelColor: Long = 0L,

    val customSnoozeFont: String = "",

    val customSnoozeFontPath: String = "",

    val customSnoozeContainerColor: Long = 0L,

    val customSnoozeTextColor: Long = 0L,

    val customDismissFont: String = "",

    val customDismissFontPath: String = "",

    val customDismissContainerColor: Long = 0L,

    val customDismissTextColor: Long = 0L,
    val weekInterval: Int = 1,
    val anchorWeekStartEpochDay: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val volumeLevel: Float = 0.85f,

    val sortOrder: Int = 0,

    val deletedAt: Long = 0L,

    val trashedGroup: String = "",

    /** The one ring that was switched off on purpose ("Turn back on for Monday"): its moment, 0 when none. Kept with the alarm, so it lives and dies with the alarm's own data. */
    val skipRingAt: Long = 0L,

    /** A one-time alarm set for a chosen day (any moment of that day), 0 for the next time the clock shows it. Ignored when the alarm repeats. */
    val onDate: Long = 0L,

    /** Rings every so many minutes from its time on until [untilMinute] (a minute of the day); 0 for a single ring. */
    val everyMinutes: Int = 0,
    val untilMinute: Int = -1,

    /** Says the label aloud while it rings (the time when there is no label). */
    val speakLabel: Boolean = false
) {
    val daysOfWeek: Set<Int>
        get() = if (repeatDays.isBlank()) {
            emptySet()
        } else {
            repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        }

    val ringtoneUri: String?
        get() = soundUri.ifBlank { null }

    val vibrate: Boolean
        get() = vibrationEnabled

    val isTrashed: Boolean
        get() = deletedAt > 0L

    val clockBoxEnabled: Boolean
        get() = customClockBoxEnabled

    val clockBoxColor: Int
        get() = customClockBoxColor.toInt()

    val clockBoxAlpha: Float
        get() = customClockBoxOpacity

    fun effectiveAreYouAwake(globalEnabled: Boolean): Boolean =
        if (hasCustomAreYouAwake) areYouAwakeEnabled else globalEnabled

    fun effectiveUpcomingNotification(globalEnabled: Boolean): Boolean =
        if (hasCustomUpcomingNotification) upcomingNotificationEnabled else globalEnabled

    companion object {
        const val DEFAULT_GROUP = "General"
        const val RECYCLE_BIN_RETENTION_MILLIS = 3L * 24L * 60L * 60L * 1000L
    }
}
