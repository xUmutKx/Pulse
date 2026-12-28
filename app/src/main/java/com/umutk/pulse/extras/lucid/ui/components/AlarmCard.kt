package com.umutk.pulse.extras.lucid.ui.components

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.R
import com.umutk.pulse.extras.lucid.data.AlarmEntity
import com.umutk.pulse.extras.lucid.receiver.AlarmScheduler
import com.umutk.pulse.extras.lucid.ui.amPmSuffix
import com.umutk.pulse.extras.lucid.ui.formatHourMinute
import com.umutk.pulse.extras.lucid.ui.theme.onColorFor
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import com.umutk.pulse.extras.lucid.util.ls
import com.umutk.pulse.extras.lucid.util.lt
import com.umutk.pulse.extras.lucid.util.LucidLang

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlarmRow(
    alarm: AlarmEntity,
    selectionMode: Boolean,
    isSelected: Boolean,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    showReenablePill: Boolean = false,
    onReenable: () -> Unit = {},
    showBottomDivider: Boolean = false,
    showSwitch: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val formattedTime = formatHourMinute(alarm.hour, alarm.minute, is24Hour, removeLeadingZero)
    val daySummary = if (alarm.onDate > 0L && alarm.daysOfWeek.isEmpty()) SimpleDateFormat("EEE, d MMM", LucidLang.locale()).format(Date(alarm.onDate)) else repeatSummary(context, alarm)
    val repeatSummary = if (alarm.everyMinutes <= 0) daySummary else "\u2013 " + formatHourMinute(alarm.untilMinute.coerceAtLeast(0) / 60, alarm.untilMinute.coerceAtLeast(0) % 60, is24Hour, removeLeadingZero) + (if (is24Hour) "" else " " + amPmSuffix(alarm.untilMinute.coerceAtLeast(0) / 60, is24Hour, context)) + " \u00B7 " + everyText(alarm.everyMinutes) + " \u00B7 " + daySummary

    val selectedNow = selectionMode && isSelected
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    val contentColor = when {
        selectedNow -> MaterialTheme.colorScheme.onPrimary
        alarm.isEnabled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.40f)
    }
    val secondaryColor = when {
        selectedNow -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        alarm.isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (alarm.label.isNotBlank()) {
                        Text(
                            text = alarm.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = when {
                                selectedNow -> contentColor
                                alarm.isEnabled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    if (alarm.isEnabled && alarm.daysOfWeek.isNotEmpty() && alarm.skipRingAt > System.currentTimeMillis()) {
                        val dateStr = SimpleDateFormat("EEE, d MMM", LucidLang.locale()).format(Date(AlarmScheduler.nextRing(alarm)))
                        Text(
                            text = ls(R.string.lucid_alarm_will_ring_on, dateStr),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    Row {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp
                            ),
                            color = contentColor,
                            modifier = Modifier.alignByBaseline()
                        )
                        if (!is24Hour) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = amPmSuffix(alarm.hour, is24Hour, context),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                ),
                                color = contentColor,
                                modifier = Modifier.alignByBaseline()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    val groupDisplay = if (alarm.groupName == AlarmEntity.DEFAULT_GROUP) ls(R.string.lucid_group_general) else alarm.groupName
                    val subtitleText = if (alarm.label.isNotBlank()) repeatSummary else "$groupDisplay \u00B7 $repeatSummary"
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selectionMode) {
                    SelectionCheckbox(
                        checked = isSelected,
                        onToggle = { onToggle(!isSelected) }
                    )
                } else if (showSwitch) {
                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = onToggle
                    )
                }
            }

            if (showReenablePill && !alarm.isEnabled && alarm.daysOfWeek.isNotEmpty() && alarm.everyMinutes <= 0) {
                Surface(
                    onClick = onReenable,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = onColorFor(MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = reenableLabel(context, alarm),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                }
            }

            if (showBottomDivider) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 1.dp,
                    color = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.08f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlarmCard(
    alarm: AlarmEntity,
    selectionMode: Boolean,
    isSelected: Boolean,
    is24Hour: Boolean,
    removeLeadingZero: Boolean = false,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    showReenablePill: Boolean = false,
    onReenable: () -> Unit = {},
    cardShape: Shape = RoundedCornerShape(28.dp),
    cardPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    showBottomDivider: Boolean = false,
    connectedIndex: Int = 0,
    totalConnected: Int = 1,
    showSwitch: Boolean = true,
    modifier: Modifier = Modifier
) {
    val selectedNow = selectionMode && isSelected
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val effectiveShape = cardShape
    val effectivePadding = cardPadding

    FrostedBlurBox(
        modifier = modifier
            .fillMaxWidth()
            .padding(effectivePadding),
        shape = effectiveShape,
        tintColor = if (selectedNow) MaterialTheme.colorScheme.primary else null,
        borderColor = null,
        connectedIndex = connectedIndex,
        totalConnected = totalConnected
    ) {
        AlarmRow(
            alarm = alarm,
            selectionMode = selectionMode,
            isSelected = isSelected,
            is24Hour = is24Hour,
            removeLeadingZero = removeLeadingZero,
            onToggle = onToggle,
            onClick = onClick,
            onLongClick = onLongClick,
            showReenablePill = showReenablePill,
            onReenable = onReenable,
            showBottomDivider = if (selectedNow) false else showBottomDivider,
            showSwitch = showSwitch
        )
    }
}

/** The occurrence being turned off is the next one; the alarm comes back for the one after it (Sunday, Monday is off: Tuesday). */
private fun reenableLabel(context: Context, alarm: AlarmEntity): String {
    val o2 = AlarmScheduler.nextTrigger(alarm, AlarmScheduler.nextTrigger(alarm))
    val now = Calendar.getInstance()
    val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    val target = Calendar.getInstance().apply { timeInMillis = o2 }
    val label = when {
        target.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) -> context.ls(R.string.lucid_turn_back_on_today)

        target.get(Calendar.YEAR) == tomorrow.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == tomorrow.get(Calendar.DAY_OF_YEAR) -> context.ls(R.string.lucid_turn_back_on_tomorrow)

        else -> SimpleDateFormat("EEEE", LucidLang.locale()).format(target.time)
    }
    return context.ls(R.string.lucid_turn_back_on_for, label)
}

private val WEEKDAYS = setOf(
    Calendar.MONDAY,
    Calendar.TUESDAY,
    Calendar.WEDNESDAY,
    Calendar.THURSDAY,
    Calendar.FRIDAY
)
private val WEEKENDS = setOf(Calendar.SATURDAY, Calendar.SUNDAY)

/** "30 min", "1 h", "1 h 30 min". */
internal fun everyText(m: Int): String { val h = lt("h", "sa"); val n = lt("min", "dk"); return if (m < 60) "$m $n" else if (m % 60 == 0) "${m / 60} $h" else "${m / 60} $h ${m % 60} $n" }

private fun repeatSummary(context: Context, alarm: AlarmEntity): String {
    val days = alarm.daysOfWeek
    val base = when {
        days.isEmpty() -> context.ls(R.string.lucid_repeat_once)
        days.size == 7 -> context.ls(R.string.lucid_repeat_every_day)
        days == WEEKDAYS -> context.ls(R.string.lucid_repeat_weekdays)
        days == WEEKENDS -> context.ls(R.string.lucid_repeat_weekends)
        else -> days.sorted().joinToString(", ") { dayLabel(it) }
    }
    if (days.isNotEmpty() && alarm.weekInterval > 1) {
        val intervalSuffix = " \u2022 " + context.ls(R.string.lucid_every_x_weeks_short, alarm.weekInterval)
        val isCurrentWeekActive = AlarmScheduler.weekActive(LocalDate.now(), alarm.weekInterval, alarm.anchorWeekStartEpochDay)

        if (alarm.isEnabled && !isCurrentWeekActive) {
            val nextTriggerMillis = AlarmScheduler.nextRing(alarm)
            val triggerDate = Instant.ofEpochMilli(nextTriggerMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            val formatter = DateTimeFormatter.ofPattern(LucidLang.dateOrder("EEEdMMM"), LucidLang.locale())
            return context.ls(R.string.lucid_skips_this_week) + " \u2022 " + context.ls(R.string.lucid_next_trigger_prefix, triggerDate.format(formatter)) + intervalSuffix
        }
        return "$base$intervalSuffix"
    }
    return base
}

private fun dayLabel(dayOfWeek: Int): String {
    val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, dayOfWeek) }
    return SimpleDateFormat("EEE", LucidLang.locale()).format(cal.time)
}
