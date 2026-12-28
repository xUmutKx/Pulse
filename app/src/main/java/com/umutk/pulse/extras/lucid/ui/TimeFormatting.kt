package com.umutk.pulse.extras.lucid.ui

import android.content.Context
import androidx.compose.runtime.Composable
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.AlarmApplication
import com.umutk.pulse.extras.lucid.data.prefs.AlarmVibrationPolicy
import com.umutk.pulse.extras.lucid.data.prefs.AlarmVibrationPreset
import com.umutk.pulse.extras.lucid.data.prefs.ClockDateFont
import com.umutk.pulse.extras.lucid.data.prefs.GradientDirection
import com.umutk.pulse.extras.lucid.data.prefs.RingingBackgroundStyle
import com.umutk.pulse.extras.lucid.data.prefs.RingingClockFont
import com.umutk.pulse.extras.lucid.data.prefs.RingingClockStyle
import com.umutk.pulse.extras.lucid.data.prefs.TimerVibrationPattern
import com.umutk.pulse.extras.lucid.data.prefs.TimerVibrationPolicy
import java.text.DateFormatSymbols
import java.util.Locale
import com.umutk.pulse.extras.lucid.util.ls
import com.umutk.pulse.extras.lucid.util.LucidLang

fun formatHourMinute(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false
): String {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    return if (is24Hour) {
        String.format(Locale.US, "%02d:%02d", safeHour, safeMinute)
    } else {
        val displayHour = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        val hourText = if (removeLeadingZero) {
            displayHour.toString()
        } else {
            String.format(Locale.US, "%02d", displayHour)
        }
        "$hourText:${String.format(Locale.US, "%02d", safeMinute)}"
    }
}

fun formatHourMinute(
    hour: Int,
    minute: Int,
    second: Int,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false
): String = formatHourMinute(hour, minute, is24Hour, removeLeadingZero)

fun formatHour(hour: Int, is24Hour: Boolean, removeLeadingZero: Boolean = false): String {
    val safeHour = hour.coerceIn(0, 23)
    return if (is24Hour) {
        String.format(Locale.US, "%02d", safeHour)
    } else {
        val displayHour = when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
        if (removeLeadingZero) {
            displayHour.toString()
        } else {
            String.format(Locale.US, "%02d", displayHour)
        }
    }
}

fun amPmSuffix(hour: Int, is24Hour: Boolean, context: Context? = null): String {
    if (is24Hour) return ""
    val isAm = hour.coerceIn(0, 23) < 12
    if (context != null) {
        return context.ls(if (isAm) R.string.lucid_time_am else R.string.lucid_time_pm)
    }
    AlarmApplication.contextOrNull?.let { return it.ls(if (isAm) R.string.lucid_time_am else R.string.lucid_time_pm) }
    return runCatching {
        val symbols = DateFormatSymbols.getInstance(LucidLang.locale())
        val arr = symbols.amPmStrings
        if (arr != null && arr.size >= 2) {
            if (isAm) arr[0] else arr[1]
        } else if (isAm) "AM" else "PM"
    }.getOrDefault(if (isAm) "AM" else "PM")
}

fun formatNotificationTime(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false,
    context: Context? = null
): String {
    val time = formatHourMinute(hour, minute, is24Hour, removeLeadingZero)
    return if (is24Hour) time else "$time ${amPmSuffix(hour, is24Hour, context)}"
}

fun formatClockDigits(
    hour: Int,
    minute: Int,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false
): String {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val displayHour = if (is24Hour) {
        safeHour
    } else {
        when {
            safeHour == 0 -> 12
            safeHour > 12 -> safeHour - 12
            else -> safeHour
        }
    }
    val hourText = if (removeLeadingZero && !is24Hour) {
        displayHour.toString()
    } else {
        String.format(Locale.US, "%02d", displayHour)
    }
    return "$hourText:${String.format(Locale.US, "%02d", safeMinute)}"
}

@Composable
fun AlarmVibrationPreset.localizedName(): String = when (this) {
    AlarmVibrationPreset.HEARTBEAT -> ls(R.string.lucid_vibe_heartbeat)
    AlarmVibrationPreset.TICK_TICK -> ls(R.string.lucid_vibe_tick_tick)
    AlarmVibrationPreset.CONTINUOUS -> ls(R.string.lucid_vibe_continuous)
    AlarmVibrationPreset.URGENT_STACCATO -> ls(R.string.lucid_vibe_urgent_staccato)
}

@Composable
fun TimerVibrationPattern.localizedName(): String = when (this) {
    TimerVibrationPattern.HEARTBEAT -> ls(R.string.lucid_vibe_heartbeat)
    TimerVibrationPattern.TICK_TICK -> ls(R.string.lucid_vibe_tick_tick)
    TimerVibrationPattern.CONTINUOUS_PULSE -> ls(R.string.lucid_vibe_continuous_pulse)
    TimerVibrationPattern.URGENT_BUZZ -> ls(R.string.lucid_vibe_urgent_buzz)
}

@Composable
fun AlarmVibrationPolicy.localizedLabel(): String = when (this) {
    AlarmVibrationPolicy.UNIFIED -> ls(R.string.lucid_vibration_policy_unified)
    AlarmVibrationPolicy.PER_ALARM -> ls(R.string.lucid_vibration_policy_per_alarm)
}

@Composable
fun TimerVibrationPolicy.localizedLabel(): String = when (this) {
    TimerVibrationPolicy.UNIFIED -> ls(R.string.lucid_vibration_policy_unified)
    TimerVibrationPolicy.PER_TIMER -> ls(R.string.lucid_vibration_policy_per_timer)
}

@Composable
fun RingingBackgroundStyle.localizedLabel(): String = when (this) {
    RingingBackgroundStyle.DARK_MIDNIGHT -> ls(R.string.lucid_bg_style_dark_midnight)
    RingingBackgroundStyle.AMOLED_BLACK -> ls(R.string.lucid_bg_style_amoled_black)
    RingingBackgroundStyle.WARM_SUNRISE -> ls(R.string.lucid_bg_style_warm_sunrise)
    RingingBackgroundStyle.DYNAMIC_FLUID -> ls(R.string.lucid_bg_style_dynamic_fluid)
    RingingBackgroundStyle.STARFIELD -> ls(R.string.lucid_bg_style_starfield)
    RingingBackgroundStyle.INTERACTIVE_GRADIENT -> ls(R.string.lucid_bg_style_interactive_gradient)
    RingingBackgroundStyle.AURORA -> ls(R.string.lucid_bg_style_aurora)
    RingingBackgroundStyle.FIREFLIES -> ls(R.string.lucid_bg_style_fireflies)
    RingingBackgroundStyle.SOLID_COLOR -> ls(R.string.lucid_bg_style_solid_color)
    RingingBackgroundStyle.CUSTOM_IMAGE -> ls(R.string.lucid_bg_style_custom_image)
    RingingBackgroundStyle.VIDEO -> ls(R.string.lucid_bg_style_video)
}

@Composable
fun RingingClockStyle.localizedLabel(): String = when (this) {
    RingingClockStyle.HORIZONTAL_DIGITAL -> ls(R.string.lucid_clock_style_horizontal)
    RingingClockStyle.VERTICAL_DIGITAL -> ls(R.string.lucid_clock_style_vertical)
    RingingClockStyle.BOLD_HORIZONTAL -> ls(R.string.lucid_clock_style_bold_horizontal)
    RingingClockStyle.BOLD_VERTICAL -> ls(R.string.lucid_clock_style_bold_vertical)
    RingingClockStyle.COMPACT_ANALOG -> ls(R.string.lucid_clock_style_compact_analog)
    RingingClockStyle.NUMBERED_ANALOG -> ls(R.string.lucid_clock_style_numbered_analog)
    else -> label
}

@Composable
fun RingingClockFont.localizedLabel(): String = when (this) {
    RingingClockFont.SYSTEM_DEFAULT -> ls(R.string.lucid_font_system_default)
    RingingClockFont.SERIF -> ls(R.string.lucid_font_serif)
    RingingClockFont.CURSIVE -> ls(R.string.lucid_font_cursive)
    RingingClockFont.CUSTOM_FILE -> ls(R.string.lucid_font_custom_file)
    else -> label
}

@Composable
fun ClockDateFont.localizedLabel(): String = when (this) {
    ClockDateFont.MATCH_CLOCK -> ls(R.string.lucid_font_match_clock)
    ClockDateFont.SYSTEM_DEFAULT -> ls(R.string.lucid_font_system_default)
    ClockDateFont.SERIF -> ls(R.string.lucid_font_serif)
    ClockDateFont.CURSIVE -> ls(R.string.lucid_font_cursive)
    ClockDateFont.CUSTOM_FILE -> ls(R.string.lucid_font_custom_file)
}

@Composable
fun GradientDirection.localizedLabel(): String = when (this) {
    GradientDirection.HORIZONTAL -> ls(R.string.lucid_gradient_dir_horizontal)
    GradientDirection.VERTICAL -> ls(R.string.lucid_gradient_dir_vertical)
    GradientDirection.DIAGONAL -> ls(R.string.lucid_gradient_dir_diagonal)
    GradientDirection.RADIAL -> ls(R.string.lucid_gradient_dir_radial)
}
